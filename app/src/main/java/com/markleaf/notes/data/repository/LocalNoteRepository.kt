package com.markleaf.notes.data.repository

import androidx.room.withTransaction
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.toEntity
import com.markleaf.notes.data.local.entity.toDomain
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository
import com.markleaf.notes.util.TagParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalNoteRepository(
    private val database: AppDatabase
) : NoteRepository {

    override fun observeNotes(): Flow<List<Note>> {
        return database.noteDao().observeNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getNote(noteId: String): Note? {
        return database.noteDao().getNoteById(noteId)?.toDomain()
    }

    override fun observeNote(noteId: String): Flow<Note?> {
        return database.noteDao().observeNoteById(noteId).map { it?.toDomain() }
    }

    override suspend fun getAllNotes(): List<Note> {
        return database.noteDao().getAllNotes().map { it.toDomain() }
    }

    override suspend fun createNote(note: Note) {
        database.noteDao().insertNote(note.toEntity())
    }

    override suspend fun updateNote(note: Note) {
        database.noteDao().updateNote(note.toEntity())
    }

    override suspend fun updateDerivedTitle(noteId: String, title: String, excerpt: String) {
        database.noteDao().updateDerivedTitle(noteId, title, excerpt)
    }

    override suspend fun moveToTrash(noteId: String) {
        database.noteDao().moveToTrash(noteId, System.currentTimeMillis())
    }

    override suspend fun moveToTrash(noteIds: Collection<String>) {
        // One timestamp for the batch: they went to the trash together.
        val now = System.currentTimeMillis()
        database.withTransaction { noteIds.forEach { database.noteDao().moveToTrash(it, now) } }
    }

    override suspend fun setPinned(noteIds: Collection<String>, pinned: Boolean) {
        database.withTransaction { noteIds.forEach { database.noteDao().setPinned(it, pinned) } }
    }

    override suspend fun setArchived(noteIds: Collection<String>, archived: Boolean) {
        database.withTransaction { noteIds.forEach { database.noteDao().setArchived(it, archived) } }
    }

    override suspend fun setLocked(noteIds: Collection<String>, locked: Boolean) {
        database.withTransaction { noteIds.forEach { database.noteDao().setLocked(it, locked) } }
    }

    override suspend fun restoreFromTrash(noteIds: Collection<String>) {
        database.withTransaction { noteIds.forEach { database.noteDao().restoreFromTrash(it) } }
    }

    // All or none: a death partway through a batch used to leave some of the
    // picked notes deleted and the rest still in the trash (#262, v2.74.0).
    override suspend fun deleteForever(noteIds: Collection<String>) {
        database.withTransaction { noteIds.forEach { database.noteDao().deleteForever(it) } }
    }

    override suspend fun setPinned(noteId: String, pinned: Boolean) {
        database.noteDao().setPinned(noteId, pinned)
    }

    override suspend fun setArchived(noteId: String, archived: Boolean) {
        database.noteDao().setArchived(noteId, archived)
    }

    override suspend fun restoreFromTrash(noteId: String) {
        database.noteDao().restoreFromTrash(noteId)
    }

    override suspend fun deleteForever(noteId: String) {
        database.noteDao().deleteForever(noteId)
    }

    override fun observeTrashedNotes(): Flow<List<Note>> {
        return database.noteDao().observeTrashedNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeArchivedNotes(): Flow<List<Note>> {
        return database.noteDao().observeArchivedNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeLockedNotes(): Flow<List<Note>> {
        return database.noteDao().observeLockedNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun setLocked(noteId: String, locked: Boolean) {
        database.noteDao().setLocked(noteId, locked)
    }

    override suspend fun unlockAllLocked() {
        database.noteDao().unlockAllLocked()
    }

    override fun searchNotes(query: String): Flow<List<Note>> {
        val trimmedQuery = query.trim()
        val tagName = trimmedQuery
            .takeIf { it.startsWith("#") }
            ?.removePrefix("#")
            ?.takeIf { it.isNotBlank() }
            ?.let(TagParser::normalizeTagName)

        val searchFlow = when {
            tagName != null -> database.noteDao().searchNotesByTag(tagName)
            else -> {
                val ftsQuery = query.toFtsPrefixQuery()
                if (ftsQuery.isBlank()) {
                    database.noteDao().searchNotesLike(query)
                } else {
                    // Word-start matches from the index, and the whole query
                    // anywhere in the note, so the middle of a word and a
                    // Chinese or Japanese run are found too (#744).
                    database.noteDao().searchNotesFtsOrSubstring(
                        ftsQuery = ftsQuery,
                        likePattern = trimmedQuery.escapeLikePattern()
                    )
                }
            }
        }
        return searchFlow.map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun reorderNotes(notes: List<Note>) {
        // One transaction, so the list sees the new order once rather than
        // every row's step on the way to it (#698).
        database.withTransaction {
            notes.forEachIndexed { index, note ->
                database.noteDao().updateSortOrder(note.id, index)
            }
        }
    }

    override fun observeConflictNotes(): Flow<List<Note>> {
        return database.noteDao().observeConflictNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    /** Escapes LIKE's wildcards for `ESCAPE '\\'`, so the text matches as typed. */
    private fun String.escapeLikePattern(): String =
        replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    private fun String.toFtsPrefixQuery(): String {
        return split(Regex("\\s+"))
            .map { token ->
                token.filter { char ->
                    char.isLetterOrDigit() || char == '_' || char == '-'
                }
            }
            .filter { it.isNotBlank() }
            .joinToString(separator = " ") { "$it*" }
    }
}
