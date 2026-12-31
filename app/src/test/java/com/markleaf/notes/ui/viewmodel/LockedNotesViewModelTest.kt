package com.markleaf.notes.ui.viewmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What a batch unlock (#799) writes to the sync folder. The notes are written
 * one after another, so each can have changed since it was unlocked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LockedNotesViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: LocalNoteRepository
    private val savedAt: Instant = Instant.parse("2026-12-31T12:00:00Z")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), AppDatabase::class.java
        ).build()
        repository = LocalNoteRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun locked(id: String): Note {
        val note = Note(
            id = id,
            title = id,
            contentMarkdown = id,
            excerpt = "",
            createdAt = savedAt,
            updatedAt = savedAt,
            locked = true
        )
        repository.createNote(note)
        return note
    }

    @Test
    fun `an unlocked note may be written, one locked again or trashed may not`() = runTest {
        listOf("open", "relocked", "trashed").forEach { locked(it) }
        val viewModel = LockedNotesViewModel(repository)

        viewModel.removeLock(listOf("open", "relocked", "trashed"))
        repository.setLocked("relocked", true)
        repository.moveToTrash("trashed")

        assertEquals("open", viewModel.unlockedNote("open")?.id)
        assertNull(viewModel.unlockedNote("relocked"))
        assertNull(viewModel.unlockedNote("trashed"))
    }

    @Test
    fun `the stamp keeps what changed beside it and skips an edited note`() = runTest {
        val written = locked("a")
        val viewModel = LockedNotesViewModel(repository)
        viewModel.removeLock(listOf("a"))
        repository.setPinned("a", true)

        viewModel.stampMirrored(written.copy(locked = false, lastImportedAt = savedAt))
        val stamped = repository.getNote("a")!!
        assertEquals(savedAt, stamped.lastImportedAt)
        assertEquals(true, stamped.pinned)

        val edited = stamped.copy(
            contentMarkdown = "newer", updatedAt = savedAt.plusSeconds(5), lastImportedAt = null
        )
        repository.updateNote(edited)
        viewModel.stampMirrored(written.copy(locked = false, lastImportedAt = savedAt))
        assertEquals("newer", repository.getNote("a")!!.contentMarkdown)
        assertNull(repository.getNote("a")!!.lastImportedAt)
    }
}
