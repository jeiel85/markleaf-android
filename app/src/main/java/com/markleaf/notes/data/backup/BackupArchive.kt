package com.markleaf.notes.data.backup

import com.markleaf.notes.core.text.NoteFonts
import com.markleaf.notes.domain.model.Note
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * The backup file (#623, D090): one zip, optionally sealed by [BackupCrypto].
 *
 * Entries, in this order so a restore can read the small parts before the
 * files: `manifest.json` (format version, app version, counts), `settings.json`
 * (see `AppSettingsRepository.backupSettings`), `notes.json` (every note row
 * that goes along, trashed and archived ones included), `attachments.json`
 * (the attachment rows), then each attachment file under
 * `files/attachments/<noteId>/<file>`.
 *
 * What a row means on this device and nowhere else stays out: the folder sync
 * stamps (`lastImportedAt`, `remoteSeenAt`), tag and link rows (rebuilt from the
 * text) and scroll positions.
 */
object BackupArchive {
    const val FORMAT_VERSION = 1
    const val EXTENSION = "markleaf"
    const val MIME_TYPE = "application/octet-stream"
    internal const val FILES_PREFIX = "files/"
    private const val MANIFEST = "manifest.json"
    private const val SETTINGS = "settings.json"
    private const val NOTES = "notes.json"
    private const val ATTACHMENTS = "attachments.json"

    data class Manifest(
        val formatVersion: Int,
        val appVersion: String,
        val appVersionCode: Int,
        val createdAt: Instant,
        val noteCount: Int,
        val attachmentCount: Int,
        val includesLockedNotes: Boolean
    )

    data class AttachmentRow(
        val id: String,
        val noteId: String,
        val fileName: String,
        val mimeType: String,
        val addedAt: Long
    )

    /** A file to put in the archive, at `files/` + [relativePath]. */
    data class FileSource(val relativePath: String, val file: File)

    /** The JSON parts of a backup, read before any file is touched. */
    data class Contents(
        val manifest: Manifest,
        val settings: JSONObject,
        val notes: List<Note>,
        val attachments: List<AttachmentRow>
    )

    /** A backup this version can't read, and why. */
    sealed class Unreadable(message: String) : IOException(message) {
        class NotABackup : Unreadable("not a Markleaf backup")
        class Newer(val formatVersion: Int, val appVersion: String) : Unreadable("made by a newer version")

        /** Fewer notes or attachment files than its manifest lists: cut short or changed. */
        class Incomplete : Unreadable("incomplete backup")
    }

    fun write(
        out: OutputStream,
        manifest: Manifest,
        settings: JSONObject,
        notes: List<Note>,
        attachments: List<AttachmentRow>,
        files: List<FileSource>
    ) {
        val zip = ZipOutputStream(out)
        fun text(name: String, value: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(value.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        text(MANIFEST, manifestJson(manifest).toString(2))
        text(SETTINGS, settings.toString())
        text(NOTES, JSONArray().apply { notes.forEach { put(noteJson(it)) } }.toString())
        text(ATTACHMENTS, JSONArray().apply { attachments.forEach { put(attachmentJson(it)) } }.toString())
        for (source in files) {
            zip.putNextEntry(ZipEntry(FILES_PREFIX + source.relativePath))
            source.file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    }

    /**
     * Reads a backup from [input]: the JSON parts go to [onContents] as soon
     * as they have all been read, then each file to [onFile] with its path
     * under `files/` and a stream of its bytes, which it must read before
     * returning. Throws [Unreadable] for something that isn't a backup this
     * version can read; a file damaged further in throws from the zip reader.
     */
    suspend fun read(
        input: InputStream,
        onContents: suspend (Contents) -> Unit,
        onFile: suspend (relativePath: String, bytes: InputStream) -> Unit
    ) {
        val zip = ZipInputStream(BufferedInputStream(input))
        var manifest: Manifest? = null
        var settings: JSONObject? = null
        var notes: List<Note>? = null
        var attachments: List<AttachmentRow>? = null
        var delivered = false
        while (true) {
            val entry = zip.nextEntry ?: break
            val name = entry.name
            if (name.startsWith(FILES_PREFIX)) {
                if (!delivered) throw Unreadable.NotABackup()
                if (!entry.isDirectory) onFile(name.removePrefix(FILES_PREFIX), NonClosing(zip))
            } else {
                val text = zip.readBytes().toString(Charsets.UTF_8)
                try {
                    when (name) {
                        MANIFEST -> manifest = parseManifest(JSONObject(text))
                        SETTINGS -> settings = JSONObject(text)
                        NOTES -> notes = JSONArray(text).let { array -> List(array.length()) { parseNote(array.getJSONObject(it)) } }
                        ATTACHMENTS -> attachments = JSONArray(text).let { array ->
                            List(array.length()) { parseAttachment(array.getJSONObject(it)) }
                        }
                    }
                } catch (e: org.json.JSONException) {
                    throw Unreadable.NotABackup()
                }
            }
            if (!delivered && manifest != null && settings != null && notes != null && attachments != null) {
                onContents(Contents(manifest!!, settings!!, notes!!, attachments!!))
                delivered = true
            }
            zip.closeEntry()
        }
        if (!delivered) throw Unreadable.NotABackup()
    }

    private fun manifestJson(manifest: Manifest) = JSONObject()
        .put("app", "Markleaf")
        .put("formatVersion", manifest.formatVersion)
        .put("appVersion", manifest.appVersion)
        .put("appVersionCode", manifest.appVersionCode)
        .put("createdAt", manifest.createdAt.toString())
        .put("noteCount", manifest.noteCount)
        .put("attachmentCount", manifest.attachmentCount)
        .put("includesLockedNotes", manifest.includesLockedNotes)

    private fun parseManifest(json: JSONObject): Manifest {
        if (json.optString("app") != "Markleaf") throw Unreadable.NotABackup()
        val format = json.optInt("formatVersion", -1)
        val appVersion = json.optString("appVersion")
        if (format < 1) throw Unreadable.NotABackup()
        if (format > FORMAT_VERSION) throw Unreadable.Newer(format, appVersion)
        return Manifest(
            formatVersion = format,
            appVersion = appVersion,
            appVersionCode = json.optInt("appVersionCode"),
            createdAt = runCatching { Instant.parse(json.optString("createdAt")) }.getOrDefault(Instant.EPOCH),
            noteCount = json.optInt("noteCount"),
            attachmentCount = json.optInt("attachmentCount"),
            includesLockedNotes = json.optBoolean("includesLockedNotes")
        )
    }

    internal fun noteJson(note: Note) = JSONObject()
        .put("id", note.id)
        .put("title", note.title)
        .put("contentMarkdown", note.contentMarkdown)
        .put("excerpt", note.excerpt)
        .put("createdAt", note.createdAt.toEpochMilli())
        .put("updatedAt", note.updatedAt.toEpochMilli())
        .put("pinned", note.pinned)
        .put("archived", note.archived)
        .put("trashed", note.trashed)
        .put("deletedAt", note.deletedAt?.toEpochMilli() ?: JSONObject.NULL)
        .put("sortOrder", note.sortOrder)
        .put("locked", note.locked)
        .put("isConflictCopy", note.isConflictCopy)
        .put("backgroundColor", note.backgroundColor ?: JSONObject.NULL)
        .put("fontFamily", note.fontFamily ?: JSONObject.NULL)

    internal fun parseNote(json: JSONObject): Note {
        val id = json.optString("id")
        if (id.isBlank() || id.contains('/') || id.contains('\\') || id.contains("..")) throw Unreadable.NotABackup()
        fun instant(key: String): Instant? =
            if (json.isNull(key) || !json.has(key)) null else Instant.ofEpochMilli(json.getLong(key))
        return Note(
            id = id,
            title = json.optString("title"),
            contentMarkdown = json.optString("contentMarkdown"),
            excerpt = json.optString("excerpt"),
            createdAt = instant("createdAt") ?: Instant.EPOCH,
            updatedAt = instant("updatedAt") ?: Instant.EPOCH,
            pinned = json.optBoolean("pinned"),
            archived = json.optBoolean("archived"),
            trashed = json.optBoolean("trashed"),
            deletedAt = instant("deletedAt"),
            sortOrder = json.optInt("sortOrder"),
            locked = json.optBoolean("locked"),
            isConflictCopy = json.optBoolean("isConflictCopy"),
            backgroundColor = if (json.isNull("backgroundColor")) null else json.optString("backgroundColor").ifBlank { null },
            // Absent in a backup made before #692: `isNull` is true for a
            // missing key too, so such a note keeps the app's font.
            fontFamily = if (json.isNull("fontFamily")) null else NoteFonts.normalize(json.optString("fontFamily"))
        )
    }

    private fun attachmentJson(row: AttachmentRow) = JSONObject()
        .put("id", row.id)
        .put("noteId", row.noteId)
        .put("fileName", row.fileName)
        .put("mimeType", row.mimeType)
        .put("addedAt", row.addedAt)

    private fun parseAttachment(json: JSONObject) = AttachmentRow(
        id = json.optString("id"),
        noteId = json.optString("noteId"),
        fileName = json.optString("fileName"),
        mimeType = json.optString("mimeType", "application/octet-stream"),
        addedAt = json.optLong("addedAt")
    )

    /** Lets [onFile] read one entry without closing the whole archive. */
    private class NonClosing(private val zip: ZipInputStream) : InputStream() {
        override fun read(): Int = zip.read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = zip.read(b, off, len)
        override fun close() {}
    }
}
