package com.markleaf.notes.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.AttachmentEntity
import java.io.File
import java.util.UUID

/**
 * Copies a SAF-picked file (an image, or since #620 any file) into Markleaf's
 * private files dir under a stable `attachments/<noteId>/<id>.<ext>` layout. Returns the relative path the
 * markdown body should reference, e.g.
 *   `attachments/abc-123/xyz.png`
 *
 * No INTERNET permission, no media permission — SAF authorizes the read,
 * we copy bytes immediately and the source URI is never persisted.
 */
object AttachmentManager {

    internal const val BASE_DIR = "attachments"

    /**
     * [relativePath] is what the note references; [displayName] is the
     * file's own name as the picker or the recorder gave it (#620), for the
     * link text, and [mimeType] what it was stored as.
     */
    data class Result(
        val relativePath: String,
        val attachmentId: String,
        val displayName: String = "",
        val mimeType: String = "application/octet-stream"
    ) {
        val isImage: Boolean get() = mimeType.startsWith("image/", ignoreCase = true)
    }

    suspend fun copyIntoStorage(
        context: Context,
        noteId: String,
        sourceUri: Uri
    ): Result? {
        val resolver = context.contentResolver
        val displayName = displayName(context, sourceUri)
        var mime = resolver.getType(sourceUri)
        if (mime == null || mime == "application/octet-stream") {
            val extension = extensionOf(displayName) ?: extensionOf(sourceUri.path.orEmpty())
            if (!extension.isNullOrBlank()) {
                mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                if (mime == null) {
                    mime = when (extension) {
                        "jpg", "jpeg" -> "image/jpeg"
                        "png" -> "image/png"
                        "webp" -> "image/webp"
                        "gif" -> "image/gif"
                        "bmp" -> "image/bmp"
                        else -> null
                    }
                }
            }
        }
        if (mime == null) {
            mime = "application/octet-stream"
        }
        val ext = storedExtension(mime, displayName)

        val attachmentsRoot = File(context.filesDir, BASE_DIR).apply { mkdirs() }
        val noteDir = File(attachmentsRoot, noteId).apply { mkdirs() }

        val attachmentId = UUID.randomUUID().toString()
        val target = File(noteDir, "$attachmentId.$ext")

        val ok = runCatching {
            resolver.openInputStream(sourceUri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)
        if (!ok) return null

        if (mime.startsWith("image/", ignoreCase = true)) {
            stripExifMetadata(target)
        }

        // Best-effort metadata insert. If DB write fails (rare), the file is
        // still on disk and renderable — we accept the orphan over a missing
        // image.
        runCatching {
            AppDatabase.getInstance(context).attachmentDao().insert(
                AttachmentEntity(
                    id = attachmentId,
                    noteId = noteId,
                    fileName = target.name,
                    mimeType = mime,
                    addedAt = System.currentTimeMillis()
                )
            )
        }

        val relative = "$BASE_DIR/$noteId/${target.name}"
        return Result(
            relativePath = relative,
            attachmentId = attachmentId,
            displayName = displayName.ifBlank { target.name },
            mimeType = mime
        )
    }

    /**
     * The extension the copy is stored under. Images keep the rule they
     * always had, from the MIME subtype (`image/png` → `png`). Anything else
     * takes its own name's extension, so `report.docx` stays a `.docx` that
     * the app opening it recognises, rather than `.bin` — the subtype of an
     * Office type is a long `vnd.openxmlformats-…`, and `audio/mpeg` is an
     * `.mp3`, not a `.mpeg` (#620). Failing both, the platform's extension
     * for the type, and failing that `bin`.
     */
    internal fun storedExtension(mime: String, displayName: String): String {
        if (mime.startsWith("image/", ignoreCase = true)) {
            mime.substringAfter('/').takeIf { it.isNotEmpty() && it.length <= 6 }?.let { return it }
        }
        return extensionOf(displayName)
            ?: android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?.lowercase()?.takeIf { SAFE_EXTENSION.matches(it) }
            ?: "bin"
    }

    /** The lower-cased extension of a file name, or null if it has none worth keeping. */
    internal fun extensionOf(name: String): String? =
        name.substringAfterLast('/').substringAfterLast('.', "").lowercase()
            .takeIf { SAFE_EXTENSION.matches(it) }

    // Letters and digits only, so a provider's display name can't put a
    // path, a space or a second dot into the stored file's name.
    private val SAFE_EXTENSION = Regex("[a-z0-9]{1,8}")

    /** The picked file's name as its provider reports it, or the URI's last segment. */
    private fun displayName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return (queried ?: uri.lastPathSegment.orEmpty()).substringAfterLast('/').trim()
    }

    /**
     * The attachment a link in a note points at (#620): `attachments/<note>/<file>`,
     * optionally after `./`, or null for any other link. A link that climbs
     * out (`..`) or names a deeper path is not one.
     */
    fun relativePathOf(href: String): String? {
        val path = href.trim().removePrefix("./")
        val parts = path.split('/')
        if (parts.size != 3 || parts[0] != BASE_DIR) return null
        if (parts.drop(1).any { it.isBlank() || it == "." || it == ".." || '\\' in it }) return null
        return path
    }

    /**
     * Hand the attachment at [relativePath] to another app (#620). The system
     * asks which app should open it, as the reporter asked, and that app gets
     * read access to this one file only. False when the file is missing or
     * no installed app opens its type.
     */
    fun open(context: Context, relativePath: String): Boolean {
        val file = resolveFile(context, relativePath) ?: return false
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return false
        val mime = extensionOf(file.name)
            ?.let { android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
            ?: "application/octet-stream"
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(view, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(chooser) }.isSuccess
    }

    /** Resolve a relative attachment path against [Context.getFilesDir]. */
    fun resolveFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val sanitized = relativePath.removePrefix("./")
        val file = File(context.filesDir, sanitized)
        return file.takeIf { it.exists() && it.isFile }
    }

    /**
     * Convert a relative path into a content:// Uri the FileProvider can serve.
     * (Useful for sharing or for renderers that prefer Uri input.) Falls back
     * to file:// if the FileProvider authority is misconfigured.
     */
    fun resolveUri(context: Context, relativePath: String): Uri? {
        val file = resolveFile(context, relativePath) ?: return null
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrElse { Uri.fromFile(file) }
    }

    /**
     * Every attachment file currently on disk for [noteId]. Used by the
     * folder-mirror flow to copy them alongside the note's `.md`.
     */
    fun filesForNote(context: Context, noteId: String): List<File> {
        val dir = File(File(context.filesDir, BASE_DIR), noteId)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.filter { it.isFile }.orEmpty()
    }

    /**
     * Remove the on-disk attachment directory for [noteId]. Called from the
     * permanent-delete flow so removing a note frees its image bytes — the
     * Room CASCADE drops the metadata row but the underlying files would
     * otherwise linger forever in app-private storage.
     */
    fun deleteAllForNote(context: Context, noteId: String): Boolean {
        val dir = File(File(context.filesDir, BASE_DIR), noteId)
        if (!dir.exists()) return false
        return dir.deleteRecursively()
    }

    private fun stripExifMetadata(file: File) {
        try {
            val exif = androidx.exifinterface.media.ExifInterface(file.absolutePath)
            val tagsToClear = listOf(
                // GPS Coordinates & details
                androidx.exifinterface.media.ExifInterface.TAG_GPS_LATITUDE,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_LATITUDE_REF,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_LONGITUDE,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_LONGITUDE_REF,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_ALTITUDE,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_ALTITUDE_REF,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_TIMESTAMP,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_DATESTAMP,
                androidx.exifinterface.media.ExifInterface.TAG_GPS_PROCESSING_METHOD,
                
                // Device Details
                androidx.exifinterface.media.ExifInterface.TAG_MAKE,
                androidx.exifinterface.media.ExifInterface.TAG_MODEL,
                androidx.exifinterface.media.ExifInterface.TAG_SOFTWARE,
                
                // Date & Time details
                androidx.exifinterface.media.ExifInterface.TAG_DATETIME,
                androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL,
                androidx.exifinterface.media.ExifInterface.TAG_DATETIME_DIGITIZED,
                androidx.exifinterface.media.ExifInterface.TAG_SUBSEC_TIME,
                androidx.exifinterface.media.ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
                androidx.exifinterface.media.ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
                androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME,
                androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
                androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME_DIGITIZED
            )
            for (tag in tagsToClear) {
                exif.setAttribute(tag, null)
            }
            exif.saveAttributes()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
