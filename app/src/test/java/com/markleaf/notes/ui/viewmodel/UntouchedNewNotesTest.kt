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
import org.junit.Before
import org.junit.Test

/**
 * #633: "+" inserts the note before the editor opens and leaving it empty
 * deletes it, so the list drew a blank row while the editor slid in and again
 * while it slid out. A new note stays out of the list until it holds anything.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UntouchedNewNotesTest {

    private val repository = ListRepository()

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

    private fun NotesViewModel.ids() = notes.value.map { it.id }

    @Test
    fun `a note made by plus is not listed while it is empty`() = runTest {
        repository.put(note("old", "# Old"))
        val viewModel = NotesViewModel(repository)

        val created = viewModel.createNote(draft = true)

        assertEquals(listOf("old"), viewModel.ids())
        assertEquals(listOf("old"), viewModel.displayedNotes.value.map { it.id })
        // Left empty: the editor deletes it, and nothing was ever drawn.
        repository.remove(created.id)
        assertEquals(listOf("old"), viewModel.ids())
    }

    @Test
    fun `the note is listed once it holds text, and stays listed when emptied`() = runTest {
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)

        repository.put(created.copy(contentMarkdown = "Milk", title = "Milk"))
        assertEquals(listOf(created.id), viewModel.ids())

        repository.put(created.copy(contentMarkdown = "", title = ""))
        assertEquals("emptied by hand later, it is the reader's to see", listOf(created.id), viewModel.ids())
    }

    /** #782: typed into, cleared, Back. The blank row flashed until the delete landed. */
    @Test
    fun `a new note cleared again is not listed while the editor would delete it`() = runTest {
        repository.put(note("old", "# Old"))
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)
        repository.put(created.copy(contentMarkdown = "Milk", title = "Milk"))
        assertEquals(listOf("old", created.id), viewModel.ids())

        // Cleared inside the autosave's debounce: the row still says "Milk".
        UntouchedNewNotes.heldEmpty(created.id)
        assertEquals(listOf("old"), viewModel.ids())
        repository.put(created.copy(contentMarkdown = "", title = "Untitled"))
        assertEquals(listOf("old"), viewModel.ids())

        repository.remove(created.id)
        assertEquals(listOf("old"), viewModel.ids())
    }

    @Test
    fun `a new note cleared and typed into again is listed`() = runTest {
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)
        repository.put(created.copy(contentMarkdown = "Milk", title = "Milk"))
        UntouchedNewNotes.heldEmpty(created.id)

        UntouchedNewNotes.notHeldEmpty(created.id)

        assertEquals(listOf(created.id), viewModel.ids())
    }

    @Test
    fun `a cleared new note the editor keeps is listed`() = runTest {
        // Pinned or locked while open, or the delete failed.
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)
        repository.put(created.copy(contentMarkdown = "Milk", title = "Milk"))
        UntouchedNewNotes.heldEmpty(created.id)

        UntouchedNewNotes.release(created.id)

        assertEquals(listOf(created.id), viewModel.ids())
    }

    @Test
    fun `an older note being cleared stays in the list`() = runTest {
        val viewModel = NotesViewModel(repository)
        repository.put(note("old", "# Old"))
        val created = viewModel.createNote(draft = true)
        repository.put(created.copy(contentMarkdown = "Milk", title = "Milk"))
        UntouchedNewNotes.release(created.id) // its first visit ended

        UntouchedNewNotes.heldEmpty("old")
        UntouchedNewNotes.heldEmpty(created.id)

        assertEquals(listOf("old", created.id), viewModel.ids())
    }

    @Test
    fun `a note the editor keeps is listed even when it looks untouched`() = runTest {
        // Named "Untitled" by hand with nothing in it: the row says the same
        // as an untouched note, so the list can't tell; the editor can (#262).
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)
        repository.put(created.copy(title = "Untitled"))
        assertEquals(emptyList<String>(), viewModel.ids())

        UntouchedNewNotes.release(created.id)

        assertEquals("listed without another write to the row", listOf(created.id), viewModel.ids())
    }

    @Test
    fun `the heading a new note starts with does not count as text`() = runTest {
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)

        repository.put(created.copy(contentMarkdown = "# ", title = "Untitled"))
        assertEquals(emptyList<String>(), viewModel.ids())

        repository.put(created.copy(contentMarkdown = "# Plan", title = "Plan"))
        assertEquals(listOf(created.id), viewModel.ids())
    }

    /** Under File name a named empty note is a note (D088). */
    @Test
    fun `a name given by hand lists the note with an empty body`() = runTest {
        val viewModel = NotesViewModel(repository)
        val created = viewModel.createNote(draft = true)

        repository.put(created.copy(title = "Groceries"))

        assertEquals(listOf(created.id), viewModel.ids())
    }

    /** Shared text and widget quick notes arrive with content: listed at once. */
    @Test
    fun `a note made with content is listed at once`() = runTest {
        val viewModel = NotesViewModel(repository)

        val created = viewModel.createNote(initialContent = "Shared text")

        assertEquals(listOf(created.id), viewModel.ids())
    }

    /** The widget's new note comes from another view model than the list's. */
    @Test
    fun `a note made by another view model is hidden from the list too`() = runTest {
        val list = NotesViewModel(repository)
        val intentEntry = NotesViewModel(repository)

        intentEntry.createNote(draft = true)

        assertEquals(emptyList<String>(), list.ids())
    }

    /** "Save as note" from the viewer saves an empty file on purpose (Codex on #635). */
    @Test
    fun `an empty note saved on purpose is listed at once`() = runTest {
        val viewModel = NotesViewModel(repository)

        val saved = viewModel.createNote(initialContent = "")

        assertEquals(listOf(saved.id), viewModel.ids())
    }

    @Test
    fun `an empty note that was already in the list stays listed`() = runTest {
        repository.put(note("blank", ""))
        val viewModel = NotesViewModel(repository)

        assertEquals(listOf("blank"), viewModel.ids())
    }

    private fun note(id: String, content: String) = Note(
        id = id,
        title = content.removePrefix("# "),
        contentMarkdown = content,
        excerpt = "",
        createdAt = java.time.Instant.EPOCH,
        updatedAt = java.time.Instant.EPOCH
    )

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
