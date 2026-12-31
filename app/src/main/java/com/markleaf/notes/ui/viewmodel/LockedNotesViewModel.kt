package com.markleaf.notes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Backs the passcode-gated "Locked notes" screen (#155). Structurally a sibling
 * of [ArchiveViewModel]: it observes the locked subset and offers the two moves
 * that make sense there — take a note back out of the Locked space, or send it
 * to Trash (which also clears the lock, in the DAO).
 */
class LockedNotesViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val _lockedNotes = MutableStateFlow<List<Note>>(emptyList())
    val lockedNotes: StateFlow<List<Note>> = _lockedNotes

    init {
        viewModelScope.launch {
            noteRepository.observeLockedNotes().collect { notes ->
                _lockedNotes.value = notes
            }
        }
    }

    /**
     * Takes [noteIds] back out of the Locked space, into the normal notes list.
     * Suspends until they are out, so a caller that then writes them to the
     * sync folder reads them unlocked.
     */
    suspend fun removeLock(noteIds: Collection<String>) = noteRepository.setLocked(noteIds, false)

    /**
     * The note as it is now, or null when it must not be written to the sync
     * folder: locked again, in the trash, or gone. Asked for each note of a
     * batch just before its write, which can be a while after it was unlocked.
     */
    suspend fun unlockedNote(noteId: String): Note? =
        noteRepository.getNote(noteId)?.takeIf { !it.locked && !it.trashed }

    fun moveToTrash(noteIds: Collection<String>) {
        viewModelScope.launch {
            noteRepository.moveToTrash(noteIds)
        }
    }

    /**
     * Persist a note the sync mirror has just written, so its `lastImportedAt`
     * stamp lands. Without the stamp the note reads as "edited locally since the
     * last import" for ever and the next newer file from another device becomes
     * a conflict copy instead of a clean overwrite (#217).
     *
     * Only the stamp is taken from [note]; the rest of the row is read again.
     * A note edited since the write is left unstamped, because the folder does
     * not hold that version.
     */
    suspend fun stampMirrored(note: Note) {
        val current = noteRepository.getNote(note.id) ?: return
        if (current.updatedAt != note.updatedAt) return
        noteRepository.updateNote(current.copy(lastImportedAt = note.lastImportedAt))
    }
}
