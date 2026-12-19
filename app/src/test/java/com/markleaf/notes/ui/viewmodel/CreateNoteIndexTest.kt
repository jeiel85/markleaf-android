package com.markleaf.notes.ui.viewmodel

import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * #755: a note shared in from another app kept its `#tags` in the text, but
 * they never reached the tag pane. Only the editor's save indexed a note's
 * tags and links, and a shared note is not saved again until it is edited.
 * A note created with text in it is now indexed when it is created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CreateNoteIndexTest {

    private val repository = ListRepository()
    private val indexed = mutableListOf<Note>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        UntouchedNewNotes.clearForTest()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        UntouchedNewNotes.clearForTest()
    }

    private fun viewModel() = NotesViewModel(repository) { note ->
        // The row is there before it is indexed: the tag rows point at it.
        assertEquals(note, repository.getNote(note.id))
        indexed += note
    }

    @Test
    fun `a note created with text is indexed once, as it was saved`() = runTest {
        val created = viewModel().createNote(initialContent = "# Title\n\nbody #sharetag")

        assertEquals(listOf(created), indexed)
        assertEquals("# Title\n\nbody #sharetag", indexed.single().contentMarkdown)
    }

    @Test
    fun `a blank note is left to the editor's first save`() = runTest {
        viewModel().createNote(draft = true)
        viewModel().createNote()

        assertTrue(indexed.isEmpty())
    }

    @Test
    fun `a view model with no index still creates the note`() = runTest {
        val created = NotesViewModel(repository).createNote(initialContent = "body #tag")

        assertEquals(created, repository.getNote(created.id))
    }

    private class ListRepository : NoteRepository {
        private val rows = MutableStateFlow<List<Note>>(emptyList())

        fun put(note: Note) = rows.update { list -> list.filterNot { it.id == note.id } + note }
        fun remove(id: String) = rows.update { list -> list.filterNot { it.id == id } }

        override fun observeNotes(): Flow<List<Note>> = rows
        override suspend fun getNote(noteId: String): Note? = rows.value.find { it.id == noteId }
        override fun observeNote(noteId: String): Flow<Note?> = flowOf(null)
        override suspend fun getAllNotes(): List<Note> = rows.value
        override suspend fun createNote(note: Note) = put(note)
        override suspend fun updateNote(note: Note) = put(note)
        override suspend fun updateDerivedTitle(noteId: String, title: String, excerpt: String) = Unit
        override suspend fun moveToTrash(noteId: String) = Unit
        override suspend fun setPinned(noteId: String, pinned: Boolean) = Unit
        override suspend fun setArchived(noteId: String, archived: Boolean) = Unit
        override suspend fun restoreFromTrash(noteId: String) = Unit
        override suspend fun deleteForever(noteId: String) = remove(noteId)
        override suspend fun reorderNotes(notes: List<Note>) = Unit
        override fun observeTrashedNotes(): Flow<List<Note>> = flowOf(emptyList())
        override fun observeArchivedNotes(): Flow<List<Note>> = flowOf(emptyList())
        override fun observeLockedNotes(): Flow<List<Note>> = flowOf(emptyList())
        override suspend fun setLocked(noteId: String, locked: Boolean) = Unit
        override suspend fun unlockAllLocked() = Unit
        override fun searchNotes(query: String): Flow<List<Note>> = flowOf(emptyList())
        override fun observeConflictNotes(): Flow<List<Note>> = flowOf(emptyList())
    }
}
