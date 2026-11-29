package com.markleaf.notes.data.backup

import android.content.Context
import com.markleaf.notes.BuildConfig
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.AttachmentEntity
import com.markleaf.notes.data.local.entity.toDomain
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.sync.NoteFolderMirror
import com.markleaf.notes.data.sync.NoteImporter
import com.markleaf.notes.data.sync.mirrorMetadata
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.util.AttachmentManager
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/**
 * Backing up everything to one file and restoring it (#623, D090).
 *
 * A backup holds every note (trashed and archived ones too), their attachment
 * files and the settings that aren't tied to this device. Locked notes go in
 * only when the backup has a password, because a backup without one is a file
 * anyone holding it can read.
 *
 * A restore merges and never deletes: a note the device doesn't have is added,
 * a note it has is replaced only by a copy from the backup that was edited
 * later, and everything else on the device stays as it is. See [decide].
 */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase = AppDatabase.getInstance(context),
    private val settings: AppSettingsRepository = AppSettingsRepository(context)
) {
    data class BackupResult(val notes: Int, val attachments: Int, val lockedLeftOut: Int)

    data class RestoreResult(val added: Int, val replaced: Int, val kept: Int, val files: Int)

    /** The file holds an encrypted backup and no password was given. */
    class PasswordNeeded : Exception("password needed")

    enum class Merge { ADD, REPLACE, KEEP }

    /**
     * Writes a backup of everything into [out], encrypted when [password] is
     * not empty, and closes [out]. Runs on the IO dispatcher and isn't
     * cancelled halfway: a half-written backup is no backup.
     */
    suspend fun backup(out: OutputStream, password: CharArray?, includeLocked: Boolean = false): BackupResult =
        withContext(Dispatchers.IO + NonCancellable) {
            val encrypted = password != null && password.isNotEmpty()
            val all = database.noteDao().getAllNotes().map { it.toDomain() }
            // Locked notes only with a password, and only once the caller has
            // checked the lock passcode: a backup password the person picks
            // themselves proves nothing about the lock (Codex on #630).
            val notes = if (encrypted && includeLocked) all else all.filter { !it.locked }
            val files = notes.flatMap { note ->
                AttachmentManager.filesForNote(context, note.id).map { file ->
                    BackupArchive.FileSource("${AttachmentManager.BASE_DIR}/${note.id}/${file.name}", file)
                }
            }
            val rows = notes.flatMap { note ->
                database.attachmentDao().forNote(note.id).map {
                    BackupArchive.AttachmentRow(it.id, it.noteId, it.fileName, it.mimeType, it.addedAt)
                }
            }
            val manifest = BackupArchive.Manifest(
                formatVersion = BackupArchive.FORMAT_VERSION,
                appVersion = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                createdAt = Instant.now(),
                noteCount = notes.size,
                attachmentCount = files.size,
                includesLockedNotes = notes.any { it.locked }
            )
            val settingsJson = settings.backupSettings(includePasscode = manifest.includesLockedNotes)
            val sink = if (encrypted) BackupCrypto.encrypting(out, password!!) else out
            sink.use { BackupArchive.write(it, manifest, settingsJson, notes, rows, files) }
            BackupResult(notes.size, files.size, lockedLeftOut = all.size - notes.size)
        }

    /** Whether [input] starts like an encrypted backup. Reads and puts back its first bytes. */
    fun isEncrypted(input: BufferedInputStream): Boolean {
        input.mark(BackupCrypto.MAGIC.size)
        val head = ByteArray(BackupCrypto.MAGIC.size)
        val read = input.readNBytesCompat(head)
        input.reset()
        return read == head.size && BackupCrypto.isEncrypted(head)
    }

    /**
     * Restores the backup in [input] into this device and closes it.
     *
     * Throws [PasswordNeeded] for an encrypted backup without [password],
     * [BackupCrypto.WrongPasswordOrDamaged] when it doesn't open, and
     * [BackupArchive.Unreadable] for a file that isn't a backup this version
     * reads, or one that is incomplete.
     *
     * Nothing is applied until the whole file has been read: attachment files
     * are staged first and counted against the manifest. A file cut short
     * between two zip entries reads to a clean end, and used to restore its
     * notes without their attachments (Codex on #630); now it is refused and
     * the device is left as it was.
     */
    suspend fun restore(input: InputStream, password: CharArray?): RestoreResult =
        withContext(Dispatchers.IO + NonCancellable) {
            val staging = File(context.cacheDir, "$STAGING_DIR/${UUID.randomUUID()}")
            restoreLock.lock()
            try {
                BufferedInputStream(input).use { buffered ->
                    val source = if (isEncrypted(buffered)) {
                        if (password == null || password.isEmpty()) throw PasswordNeeded()
                        BackupCrypto.decrypting(buffered, password)
                    } else {
                        buffered
                    }
                    var contents: BackupArchive.Contents? = null
                    var noteIds: Set<String> = emptySet()
                    var staged = 0
                    BackupArchive.read(
                        source,
                        onContents = { read ->
                            contents = read
                            noteIds = read.notes.mapTo(HashSet()) { it.id }
                        },
                        onFile = { relativePath, bytes ->
                            if (stageAttachment(staging, relativePath, bytes, noteIds)) staged++
                        }
                    )
                    val read = contents ?: throw BackupArchive.Unreadable.NotABackup()
                    if (staged != read.manifest.attachmentCount || read.notes.size != read.manifest.noteCount) {
                        throw BackupArchive.Unreadable.Incomplete()
                    }
                    apply(read, staging)
                }
            } finally {
                staging.deleteRecursively()
                restoreLock.unlock()
            }
        }

    private suspend fun apply(contents: BackupArchive.Contents, staging: File): RestoreResult {
        // Notes go in before the settings: a different title rule in the
        // backup starts a retitle pass, which must see every restored note
        // rather than race the import. The passcode that the settings will
        // bring counts already for whether a locked note can stay locked.
        val canLock = settings.settings.first().lockPasscodeSet ||
            settings.backupHasPasscode(contents.settings)
        val importer = NoteImporter(database)
        // With a folder linked, read it first, as linking a folder does. An
        // edit made in the folder and not yet imported is then a row here with
        // its own time, which the merge weighs against the backup, instead of
        // a file the restore would overwrite unread (Codex on #630).
        val beforeRestore = settings.settings.first()
        // A folder that can't be read (grant gone, card removed) isn't written
        // either: the notes reach it on their next edit, after an import.
        val folderRead = beforeRestore.syncFolderUriOrNull()?.let { folder ->
            runCatching {
                NoteFolderMirror.importChanges(
                    context = context,
                    folderUri = folder,
                    existing = LocalNoteRepository(database).getAllNotes(),
                    applyUpdate = { updated -> importer.update(updated) },
                    applyCreate = { created -> importer.create(created) },
                    currentNote = { id -> importer.current(id) },
                    metadata = beforeRestore.mirrorMetadata(),
                    titleSource = beforeRestore.noteTitleSource
                )
            }.getOrNull()
                // No folder object at all comes back as one error and nothing else.
                ?.takeUnless { it.updated == 0 && it.created == 0 && it.skipped == 0 && it.errors > 0 }
        } != null
        // Attachment files go in first. A file with no note yet is harmless,
        // and a failure here stops the restore before any note has changed,
        // rather than reporting success with attachments missing (Codex on #630).
        var files = 0
        val attachmentsRoot = File(context.filesDir, AttachmentManager.BASE_DIR)
        staging.listFiles()?.forEach { noteDir ->
            noteDir.listFiles()?.forEach { file ->
                // An attachment's name is its id: a file of the same name
                // already here is the same attachment.
                val target = File(File(attachmentsRoot, noteDir.name), file.name)
                if (!target.exists()) {
                    target.parentFile?.mkdirs()
                    if (!file.renameTo(target)) install(file, target)
                    files++
                }
            }
        }
        var added = 0
        var replaced = 0
        var kept = 0
        val toMirror = mutableListOf<String>()
        val newlyLocked = mutableListOf<String>()
        for (incoming in contents.notes) {
            // A locked note with no passcode to open it would be out of reach;
            // it arrives unlocked instead.
            val note = if (incoming.locked && !canLock) incoming.copy(locked = false) else incoming
            val existing = database.noteDao().getNoteById(note.id)?.toDomain()
            when (decide(existing, note)) {
                Merge.ADD -> {
                    importer.create(note)
                    added++
                    toMirror += note.id
                }
                Merge.REPLACE -> {
                    val keptRows = database.attachmentDao().forNote(note.id)
                    val locked = existing!!.locked || note.locked
                    // A locked note is never in the trash, whose screen asks
                    // for no passcode (moveToTrash clears the lock for that
                    // reason). Kept locked, the copy stays out of it (Codex on #630).
                    val trashed = note.trashed && !locked
                    importer.update(
                        note.copy(
                            lastImportedAt = existing.lastImportedAt,
                            remoteSeenAt = existing.remoteSeenAt,
                            locked = locked,
                            trashed = trashed,
                            deletedAt = if (trashed) note.deletedAt else null
                        )
                    )
                    keptRows.forEach { database.attachmentDao().insert(it) }
                    if (locked && !existing.locked) newlyLocked += note.id
                    replaced++
                    toMirror += note.id
                }
                Merge.KEEP -> kept++
            }
        }

        val restoredIds = contents.notes.mapTo(HashSet()) { it.id }
        contents.attachments.filter { it.noteId in restoredIds }.forEach { row ->
            val file = File(File(attachmentsRoot, row.noteId), row.fileName)
            if (file.isFile && database.noteDao().getNoteById(row.noteId) != null) {
                database.attachmentDao().insert(
                    AttachmentEntity(row.id, row.noteId, row.fileName, row.mimeType, row.addedAt)
                )
            }
        }
        settings.restoreBackupSettings(contents.settings)
        if (folderRead) mirror(toMirror, newlyLocked)
        return RestoreResult(added, replaced, kept, files)
    }

    /**
     * Puts one attachment from the backup in [staging], unless its note isn't
     * in the backup. Paths are checked the way note links are, which keeps an
     * entry from writing outside the staging folder.
     */
    private fun stageAttachment(staging: File, relativePath: String, bytes: InputStream, noteIds: Set<String>): Boolean {
        val path = AttachmentManager.relativePathOf(relativePath) ?: return false
        val (_, noteId, fileName) = path.split('/')
        if (noteId !in noteIds) return false
        val target = File(File(staging, noteId).apply { mkdirs() }, fileName)
        if (target.exists()) return false
        target.outputStream().use { bytes.copyTo(it) }
        return true
    }

    /** Copies [from] to [to] when a rename can't; a failed copy leaves no partial file and throws. */
    private fun install(from: File, to: File) {
        try {
            from.copyTo(to)
        } catch (e: Exception) {
            to.delete()
            throw java.io.IOException("could not install attachment ${to.name}", e)
        }
        from.delete()
    }

    /**
     * With a folder linked, restored notes are written to it at once, as
     * linking the folder writes every note. Without this they would reach the
     * folder only when next edited, and another device would never see them.
     * A note the restore locked loses its plain-text file instead, as locking
     * it by hand does (Codex on #630).
     */
    private suspend fun mirror(noteIds: List<String>, newlyLocked: List<String>) {
        if (noteIds.isEmpty()) return
        val current = settings.settings.first()
        val folder = current.syncFolderUriOrNull() ?: return
        val metadata = current.mirrorMetadata()
        newlyLocked.forEach { NoteFolderMirror.deleteNote(context, folder, it, metadata) }
        val notes = LocalNoteRepository(database)
        for (id in noteIds) {
            val note = database.noteDao().getNoteById(id)?.toDomain() ?: continue
            if (note.trashed || note.archived || note.locked) continue
            val wrote = NoteFolderMirror.writeNoteAndStamp(
                context,
                folder,
                note,
                current.syncFileExtension,
                metadata,
                current.keepsFileNames
            ) { stamped -> notes.updateNote(stamped) }
            // Its attachments too, as the editor's save does, or another
            // device would get the note with broken links (Codex on #630).
            if (wrote) {
                val attachments = AttachmentManager.filesForNote(context, id)
                if (attachments.isNotEmpty()) NoteFolderMirror.mirrorAttachments(context, folder, id, attachments)
            }
        }
    }

    companion object {
        private const val STAGING_DIR = "backup-restore"

        // One restore at a time across screens: a rotation leaves the first
        // running (it is not cancellable) while the new screen can start
        // another, and two merges at once would race on the same rows. Each
        // also stages in a folder of its own (Codex on #630).
        private val restoreLock = Mutex()

        /**
         * What a restore does with one note. A copy from the backup replaces
         * the device's only when it was edited later; on a tie, or when the
         * device's copy is newer, the device keeps its own.
         */
        fun decide(existing: Note?, incoming: Note): Merge = when {
            existing == null -> Merge.ADD
            incoming.updatedAt.isAfter(existing.updatedAt) -> Merge.REPLACE
            else -> Merge.KEEP
        }

        /** `Markleaf Backup_v2.76.0_2026-11-30_08-19.markleaf`: app, version, when. */
        fun fileName(now: LocalDateTime = LocalDateTime.now()): String =
            "Markleaf Backup_v${BuildConfig.VERSION_NAME}_" +
                now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")) +
                ".${BackupArchive.EXTENSION}"
    }
}

/** [InputStream.readNBytes] arrived in API 33; this reads until [buffer] is full or the stream ends. */
private fun InputStream.readNBytesCompat(buffer: ByteArray): Int {
    var total = 0
    while (total < buffer.size) {
        val n = read(buffer, total, buffer.size - total)
        if (n < 0) break
        total += n
    }
    return total
}
