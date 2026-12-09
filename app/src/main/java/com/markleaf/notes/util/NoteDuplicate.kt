package com.markleaf.notes.util

import android.content.Context
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.sync.NoteImporter
import com.markleaf.notes.domain.model.Note
import java.io.File
import java.time.Instant
import java.util.UUID

/**
 * "Duplicate" on a note's long-press menu (#645): a new note with the same text,
 * for keeping one note as a template and editing copies of it.
 *
 * Attachments live in a folder per note (`attachments/<noteId>/`), so a copy that
 * only repeated the text would point into the original's folder and lose its
 * images and files the day the original is deleted for good. The copy gets its
 * own copies of the files, under the same names, and its links are moved to its
 * own folder.
 */
object NoteDuplicate {

    /**
     * The copy's row, before it is saved. Same title, text, excerpt, colour and font;
     * new id and times; not pinned, archived, trashed, locked or a conflict copy;
     * no sync stamps, since the copy has never been written to the folder.
     *
     * Saved one millisecond after it is created, the smallest step the database
     * keeps. `createdAt == updatedAt` is how the editor recognises a note the
     * new-note flow has just made ([com.markleaf.notes.feature.editor.isJustCreated]):
     * under File name it would rename that note from its body and could discard
     * it when left empty. A copy holds a note the user kept, so it must not look
     * like one (Codex on #652).
     */
    internal fun copyOf(source: Note, newId: String, now: Instant): Note = Note(
        id = newId,
        title = source.title,
        contentMarkdown = moveAttachmentLinks(source.contentMarkdown, source.id, newId),
        excerpt = source.excerpt,
        createdAt = now,
        updatedAt = now.plusMillis(1),
        backgroundColor = source.backgroundColor,
        fontFamily = source.fontFamily
    )

    /**
     * [markdown] with every `attachments/<fromId>/` path pointing at `toId`'s
     * folder instead. Paths into other notes' folders are left alone: a note can
     * link to another note's attachment, and that file is not being copied.
     */
    internal fun moveAttachmentLinks(markdown: String, fromId: String, toId: String): String =
        markdown.replace(
            "${AttachmentManager.BASE_DIR}/$fromId/",
            "${AttachmentManager.BASE_DIR}/$toId/"
        )

    /**
     * Saves a copy of the note [sourceId] with its attachments and returns it, or
     * null when the note is gone or its files could not be copied (then nothing
     * is left behind). Tags and links are indexed as for an imported note. Writing
     * the copy to a synced folder is the caller's, which holds the settings.
     * Runs on the caller's dispatcher; call it off the main thread.
     */
    suspend fun duplicate(context: Context, sourceId: String): Note? {
        val database = AppDatabase.getInstance(context)
        val source = LocalNoteRepository(database).getNote(sourceId) ?: return null
        val copy = copyOf(source, UUID.randomUUID().toString(), Instant.now())

        // Files first, so the copy never shows a broken link, and so a failed
        // copy can be abandoned before any row exists.
        val files = AttachmentManager.filesForNote(context, source.id)
        if (files.isNotEmpty()) {
            val dir = File(File(context.filesDir, AttachmentManager.BASE_DIR), copy.id)
            val copied = runCatching {
                dir.mkdirs()
                files.forEach { it.copyTo(File(dir, it.name), overwrite = true) }
            }.isSuccess
            if (!copied) {
                dir.deleteRecursively()
                return null
            }
        }

        NoteImporter(database).create(copy)

        // The rows only carry metadata (backup, cleanup); the files above are
        // what the note shows. Each row needs an id of its own: the DAO
        // replaces on conflict, and reusing the original's id would move its
        // row to the copy. Best effort, as in [AttachmentManager.copyIntoStorage].
        runCatching {
            val dao = database.attachmentDao()
            dao.forNote(source.id).forEach { row ->
                dao.insert(row.copy(id = UUID.randomUUID().toString(), noteId = copy.id))
            }
        }
        return copy
    }
}
