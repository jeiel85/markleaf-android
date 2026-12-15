package com.markleaf.notes.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.markleaf.notes.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

/** Just enough of a note to match a wikilink's title against (#602). */
data class NoteTitleRow(
    val id: String,
    val title: String,
    val locked: Boolean,
    val updatedAt: Long
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND locked = 0 ORDER BY pinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    /**
     * Notes in the passcode-gated "Locked notes" space (#155). Shown only inside
     * the unlocked LockedNotesScreen; every other list/search/export path filters
     * `locked = 0` so these stay hidden. A trashed note is never locked
     * (moveToTrash clears the flag), so the `trashed = 0` guard is belt-and-braces.
     */
    @Query("SELECT * FROM notes WHERE trashed = 0 AND locked = 1 ORDER BY pinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeLockedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: String): NoteEntity?

    /**
     * The same row as [getNoteById], but as a stream: emits again whenever the
     * row changes, including when the change came from the folder reconcile
     * rather than from this screen (#428). The open editor reads its note once
     * and had no way to hear about a newer version arriving underneath it.
     *
     * Null when the note is gone (deleted forever), which a caller must not
     * confuse with "unchanged".
     */
    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeNoteById(id: String): Flow<NoteEntity?>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun countAllNotes(): Int

    @Query("SELECT * FROM notes WHERE title = :title AND trashed = 0 AND archived = 0 AND locked = 0 LIMIT 1")
    suspend fun getNoteByTitle(title: String): NoteEntity?

    /**
     * Whether a *locked* note claims [title]. Wikilink resolution asks this after
     * [getNoteByTitle] misses, so following `[[Title]]` into the Locked space
     * reports where the note lives instead of silently creating a second note
     * under the same title (#156).
     */
    @Query(
        "SELECT COUNT(*) FROM notes WHERE title = :title AND trashed = 0 AND archived = 0 AND locked = 1"
    )
    suspend fun countLockedNotesWithTitle(title: String): Int

    /**
     * Titles of every note a wikilink may name — active and locked, not trashed
     * or archived. Asked only after the exact-title lookups above miss, so a
     * link whose capitals differ from the title still finds its note instead of
     * creating a second one (#602). SQLite's own case folding is ASCII-only,
     * which is why the matching happens in Kotlin rather than here.
     */
    @Query("SELECT id, title, locked, updatedAt FROM notes WHERE trashed = 0 AND archived = 0")
    suspend fun getLinkableNoteTitles(): List<NoteTitleRow>

    /**
     * Every note regardless of state — active, archived, or trashed. The folder
     * reconcile needs the complete id set so a mirror file whose note is only
     * hidden (in Trash or Archive) is recognised as already-existing instead of
     * being re-imported as a brand-new active note (#148).
     */
    @Query("SELECT * FROM notes")
    suspend fun getAllNotes(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Update
    suspend fun updateNote(note: NoteEntity)

    /**
     * Rewrite only the two columns derived from the note body, used by the
     * retitle pass behind the "Note title" setting (#280).
     *
     * Deliberately not `updateNote`: that pass reads every note, computes, and
     * writes back — and a whole-row write would restore the body it read at the
     * start of the pass, silently undoing an edit or an import that landed in
     * between. Room's FTS content triggers fire on this UPDATE the same way.
     */
    @Query("UPDATE notes SET title = :title, excerpt = :excerpt WHERE id = :noteId")
    suspend fun updateDerivedTitle(noteId: String, title: String, excerpt: String)

    // Trashing also clears `locked`: a deleted note leaves the Locked space so it
    // shows normally in Trash (no leak of a still-locked title) and can never
    // become an unreachable locked+trashed orphan (#155).
    @Query("UPDATE notes SET trashed = 1, deletedAt = :timestamp, locked = 0 WHERE id = :noteId")
    suspend fun moveToTrash(noteId: String, timestamp: Long)

    @Query("UPDATE notes SET locked = :locked WHERE id = :noteId")
    suspend fun setLocked(noteId: String, locked: Boolean)

    /** Clear the lock on every locked note — used when the passcode is removed so
     *  the notes return to the normal list instead of being stranded (#155). */
    @Query("UPDATE notes SET locked = 0 WHERE locked = 1")
    suspend fun unlockAllLocked()

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :noteId")
    suspend fun setPinned(noteId: String, pinned: Boolean)

    @Query("UPDATE notes SET archived = :archived WHERE id = :noteId")
    suspend fun setArchived(noteId: String, archived: Boolean)

    @Query("UPDATE notes SET trashed = 0, deletedAt = NULL WHERE id = :noteId")
    suspend fun restoreFromTrash(noteId: String)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteForever(noteId: String)

    @Query("SELECT * FROM notes WHERE trashed = 1 ORDER BY deletedAt DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 1 AND locked = 0 ORDER BY updatedAt DESC")
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    // A plain JOIN on notes_fts can list the same note once per FTS posting:
    // if the index ever holds duplicate postings for a note's rowid the result
    // multiplies (#140 "search shows the same note multiple times"). Matching
    // by `rowid IN (...)` collapses that to one row per note regardless of how
    // many postings exist.
    // The search queries order by pinned, then most recently edited: the
    // screen re-sorts what they return into the notes list's order (#262),
    // so this only decides which 200 come back, and the newest are the ones
    // to keep — not those first in a custom order (#698) no longer chosen.
    @Query("""
        SELECT * FROM notes
        WHERE trashed = 0 AND archived = 0 AND locked = 0
          AND rowid IN (SELECT rowid FROM notes_fts WHERE notes_fts MATCH :query)
        ORDER BY pinned DESC, updatedAt DESC
        LIMIT 200
    """)
    fun searchNotesFts(query: String): Flow<List<NoteEntity>>

    /**
     * [searchNotesFts], plus every note whose title, text or excerpt contains
     * [likePattern] anywhere (#744). The `simple` tokenizer only matches a word
     * from its start, so "ok" missed "book" and 「州」 missed 「广州」, where a
     * run of Chinese is one token. [likePattern] is the query with `\`, `%`
     * and `_` escaped by the caller, so a `%` in a search is a `%`, not
     * "anything". LIKE is case-insensitive for ASCII only, as before.
     */
    @Query("""
        SELECT * FROM notes
        WHERE trashed = 0 AND archived = 0 AND locked = 0
          AND (
            rowid IN (SELECT rowid FROM notes_fts WHERE notes_fts MATCH :ftsQuery)
            OR title LIKE '%' || :likePattern || '%' ESCAPE '\'
            OR contentMarkdown LIKE '%' || :likePattern || '%' ESCAPE '\'
            OR excerpt LIKE '%' || :likePattern || '%' ESCAPE '\'
          )
        ORDER BY pinned DESC, updatedAt DESC
        LIMIT 200
    """)
    fun searchNotesFtsOrSubstring(ftsQuery: String, likePattern: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND locked = 0 AND (title LIKE '%' || :query || '%' OR contentMarkdown LIKE '%' || :query || '%' OR excerpt LIKE '%' || :query || '%') ORDER BY pinned DESC, updatedAt DESC LIMIT 200")
    fun searchNotesLike(query: String): Flow<List<NoteEntity>>

    @Query("""
        SELECT notes.* FROM notes
        INNER JOIN note_tag_cross_ref ON notes.id = note_tag_cross_ref.noteId
        INNER JOIN tags ON tags.id = note_tag_cross_ref.tagId
        WHERE notes.trashed = 0 AND notes.archived = 0 AND notes.locked = 0 AND tags.name = :tagName
        ORDER BY notes.pinned DESC, notes.updatedAt DESC
        LIMIT 200
    """)
    fun searchNotesByTag(tagName: String): Flow<List<NoteEntity>>

    @Query("UPDATE notes SET sortOrder = :sortOrder WHERE id = :noteId")
    suspend fun updateSortOrder(noteId: String, sortOrder: Int)

    @Query("SELECT MAX(sortOrder) FROM notes WHERE trashed = 0 AND archived = 0 AND locked = 0")
    suspend fun getMaxSortOrder(): Int?

    /**
     * Conflict copies kept for manual merge, newest first. Matched on the
     * `isConflictCopy` flag: this used to be `title LIKE '%(다른 기기 사본%'`,
     * which meant the label could never be translated — the Korean literal *was*
     * the detection mechanism, so every language saw a Korean title.
     */
    @Query("SELECT * FROM notes WHERE trashed = 0 AND locked = 0 AND isConflictCopy = 1 ORDER BY updatedAt DESC")
    fun observeConflictNotes(): Flow<List<NoteEntity>>
}
