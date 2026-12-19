package com.markleaf.notes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository

class MarkleafViewModelFactory(
    private val noteRepository: NoteRepository,
    /** Passed to [NotesViewModel]: indexes the tags and links of a note created with text (#755). */
    private val indexNote: suspend (Note) -> Unit = {}
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(NotesViewModel::class.java) ->
                NotesViewModel(noteRepository, indexNote) as T
            modelClass.isAssignableFrom(SearchViewModel::class.java) ->
                SearchViewModel(noteRepository) as T
            modelClass.isAssignableFrom(TrashViewModel::class.java) ->
                TrashViewModel(noteRepository) as T
            modelClass.isAssignableFrom(ArchiveViewModel::class.java) ->
                ArchiveViewModel(noteRepository) as T
            modelClass.isAssignableFrom(LockedNotesViewModel::class.java) ->
                LockedNotesViewModel(noteRepository) as T
            modelClass.isAssignableFrom(SyncCenterViewModel::class.java) ->
                SyncCenterViewModel(noteRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
