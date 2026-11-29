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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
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
    suspend fun backup(out: OutputStream, password: CharArray?): BackupResult =
        withContext(Dispatchers.IO + NonCancellable) {
            val encrypted = password != null && password.isNotEmpty()
            val all = database.noteDao().getAllNotes().map { it.toDomain() }
            val notes = if (encrypted) all else all.filter { !it.locked }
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
     * reads. Settings and notes are applied only once the backup's notes have
     * been read in full, so a wrong file changes nothing.
     */
    suspend fun restore(input: InputStream, password: CharArray?): RestoreResult =
        withContext(Dispatchers.IO + NonCancellable) {
            BufferedInputStream(input).use { buffered ->
                val source = if (isEncrypted(buffered)) {
                    if (password == null || password.isEmpty()) throw PasswordNeeded()
                    BackupCrypto.decrypting(buffered, password)
                } else {
                    buffered
                }
                var added = 0
                var replaced = 0
                var kept = 0
                var files = 0
                var rows: List<BackupArchive.AttachmentRow> = emptyList()
                val restoredIds = mutableSetOf<String>()
                val toMirror = mutableListOf<String>()
                BackupArchive.read(
                    source,
                    onContents = { contents ->
                        settings.restoreBackupSettings(contents.settings)
                        val canLock = settings.settings.first().lockPasscodeSet
                        val importer = NoteImporter(database)
                        for (incoming in contents.notes) {
                            // A locked note with no passcode to open it would be
                            // out of reach; it arrives unlocked instead.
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
                                    importer.update(
                                        note.copy(
                                            lastImportedAt = existing!!.lastImportedAt,
                                            remoteSeenAt = existing.remoteSeenAt,
                                            locked = existing.locked || note.locked
                                        )
                                    )
                                    keptRows.forEach { database.attachmentDao().insert(it) }
                                    replaced++
                                    toMirror += note.id
                                }
                                Merge.KEEP -> kept++
                            }
                            restoredIds += note.id
                        }
                        rows = contents.attachments
                    },
                    onFile = { relativePath, bytes ->
                        if (writeAttachment(relativePath, bytes, restoredIds)) files++
                    }
                )
                rows.filter { it.noteId in restoredIds }.forEach { row ->
                    val file = File(File(File(context.filesDir, AttachmentManager.BASE_DIR), row.noteId), row.fileName)
                    if (file.isFile && database.noteDao().getNoteById(row.noteId) != null) {
                        database.attachmentDao().insert(
                            AttachmentEntity(row.id, row.noteId, row.fileName, row.mimeType, row.addedAt)
                        )
                    }
                }
                mirror(toMirror)
                RestoreResult(added, replaced, kept, files)
            }
        }

    /**
     * Puts one attachment from the backup in place, unless the note isn't in
     * the backup or the file is already there: an attachment's name is its id,
     * so a file of the same name is the same attachment. Paths are checked the
     * way note links are, which keeps an entry from writing outside the
     * attachments folder.
     */
    private fun writeAttachment(relativePath: String, bytes: InputStream, noteIds: Set<String>): Boolean {
        val path = AttachmentManager.relativePathOf(relativePath) ?: return false
        val (_, noteId, fileName) = path.split('/')
        if (noteId !in noteIds) return false
        val dir = File(File(context.filesDir, AttachmentManager.BASE_DIR), noteId)
        val target = File(dir, fileName)
        if (target.exists()) return false
        dir.mkdirs()
        val partial = File(dir, "$fileName.part")
        partial.outputStream().use { bytes.copyTo(it) }
        if (!partial.renameTo(target)) {
            partial.delete()
            return false
        }
        return true
    }

    /**
     * With a folder linked, restored notes are written to it at once, as
     * linking the folder writes every note. Without this they would reach the
     * folder only when next edited, and another device would never see them.
     */
    private suspend fun mirror(noteIds: List<String>) {
        if (noteIds.isEmpty()) return
        val current = settings.settings.first()
        val folder = current.syncFolderUriOrNull() ?: return
        val notes = LocalNoteRepository(database)
        for (id in noteIds) {
            val note = database.noteDao().getNoteById(id)?.toDomain() ?: continue
            if (note.trashed || note.archived || note.locked) continue
            NoteFolderMirror.writeNoteAndStamp(
                context,
                folder,
                note,
                current.syncFileExtension,
                current.mirrorMetadata(),
                current.keepsFileNames
            ) { stamped -> notes.updateNote(stamped) }
        }
    }

    companion object {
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
