package com.markleaf.notes.util

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.viewmodel.UntouchedNewNotes
import java.io.File
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * #768: the note an editor was holding empty when the process was killed is
 * removed on the next start — and nothing else is.
 *
 * The record is only where to look, so most of these are about what is kept:
 * every way the row can say "this is not, or no longer, an abandoned blank".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteLeftEmptyTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: LocalNoteRepository
    private lateinit var settings: AppSettingsRepository

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val savedAt: Instant = Instant.parse("2026-12-19T12:00:00Z")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = LocalNoteRepository(db)
        settings = AppSettingsRepository(InMemoryPreferencesDataStore())
    }

    @After
    fun tearDown() {
        UntouchedNewNotes.clearForTest()
        db.close()
    }

    /** What the autosave leaves of a note typed into and cleared again. */
    private fun cleared(id: String) = Note(
        id = id,
        title = "Untitled",
        contentMarkdown = "",
        excerpt = "",
        createdAt = savedAt.minusSeconds(60),
        updatedAt = savedAt
    )

    private suspend fun heldEmpty(note: Note) {
        repository.createNote(note)
        settings.setNoteHeldEmpty(note.id)
    }

    private suspend fun discard(opening: String? = null): Boolean =
        NoteLeftEmpty.discard(context, repository, settings, opening)

    /**
     * What the notes list drew at each step of a start: the recorded note's
     * blank row must not be in any of them (#782). The last list the view model
     * read is filtered again, as it is on every tick, because the delete
     * reaches the list after [NoteLeftEmpty.discard] returns.
     */
    @Test
    fun `the abandoned note is not listed before or right after the delete`() = runTest {
        heldEmpty(cleared("cut"))
        val firstRead = listOf(cleared("cut"), cleared("other"))

        NoteLeftEmpty.hideUntilDiscard(settings)
        assertEquals(listOf("other"), UntouchedNewNotes.withoutUntouched(firstRead).map { it.id })

        assertTrue(discard())
        assertEquals(listOf("other"), UntouchedNewNotes.withoutUntouched(firstRead).map { it.id })
    }

    @Test
    fun `a note the start keeps is listed again`() = runTest {
        heldEmpty(cleared("pinned").copy(pinned = true))
        val rows = listOf(cleared("pinned"))

        NoteLeftEmpty.hideUntilDiscard(settings)
        assertEquals(emptyList<Note>(), UntouchedNewNotes.withoutUntouched(rows))
        assertFalse(discard())

        assertEquals(rows, UntouchedNewNotes.withoutUntouched(rows))
    }

    /** Rotated behind the app lock: the host that decides was never composed. */
    @Test
    fun `an activity recreated before the check lists the note again`() = runTest {
        NoteLeftEmpty.claimFirstActivity()
        heldEmpty(cleared("cut"))
        val rows = listOf(cleared("cut"))
        NoteLeftEmpty.hideUntilDiscard(settings)
        assertEquals(emptyList<Note>(), UntouchedNewNotes.withoutUntouched(rows))

        assertFalse(NoteLeftEmpty.claimFirstActivity())

        assertEquals(rows, UntouchedNewNotes.withoutUntouched(rows))
    }

    /** Killed inside the autosave's debounce, the row still holds its text. */
    @Test
    fun `a recorded note that holds text is listed from the first draw`() = runTest {
        val written = cleared("written").copy(contentMarkdown = "3", title = "3")
        heldEmpty(written)

        NoteLeftEmpty.hideUntilDiscard(settings)

        assertEquals(listOf(written), UntouchedNewNotes.withoutUntouched(listOf(written)))
    }

    @Test
    fun `the note a killed editor was holding empty is deleted and forgotten`() = runTest {
        heldEmpty(cleared("cut"))

        assertTrue(discard())

        assertNull(repository.getNote("cut"))
        assertNull(settings.noteHeldEmpty())
    }

    @Test
    fun `a note that was never written into is deleted too`() = runTest {
        // What "+" inserts: no title yet, because nothing has been saved.
        heldEmpty(cleared("untouched").copy(title = ""))

        assertTrue(discard())

        assertNull(repository.getNote("untouched"))
    }

    @Test
    fun `its attachment files go with it`() = runTest {
        val file = File(File(File(context.filesDir, "attachments"), "cut"), "image.png").apply {
            parentFile!!.mkdirs()
            writeText("png")
        }
        heldEmpty(cleared("cut"))

        discard()

        assertFalse(file.exists())
    }

    @Test
    fun `a note killed before its cleared text was saved keeps what it holds`() = runTest {
        // Inside the autosave's debounce the row still has the last saved text.
        heldEmpty(cleared("in-debounce").copy(title = "draft", contentMarkdown = "draft"))

        assertFalse(discard())

        assertEquals("draft", repository.getNote("in-debounce")?.contentMarkdown)
        assertNull("looked at once, then off the record", settings.noteHeldEmpty())
    }

    @Test
    fun `an empty note with a name of its own is kept`() = runTest {
        heldEmpty(cleared("named").copy(title = "Shopping"))

        assertFalse(discard())

        assertNotNull(repository.getNote("named"))
    }

    @Test
    fun `an empty note the user put somewhere is kept`() = runTest {
        val placed = listOf(
            cleared("pinned").copy(pinned = true),
            cleared("archived").copy(archived = true),
            cleared("locked").copy(locked = true),
            cleared("trashed").copy(trashed = true, deletedAt = savedAt)
        )
        placed.forEach { note ->
            heldEmpty(note)

            assertFalse(note.id, discard())

            assertNotNull(note.id, repository.getNote(note.id))
        }
    }

    @Test
    fun `an empty note the sync folder confirmed is kept`() = runTest {
        heldEmpty(cleared("mirrored").copy(lastImportedAt = savedAt))

        assertFalse(discard())

        assertNotNull(repository.getNote("mirrored"))
    }

    @Test
    fun `an empty note whose last write never reached the folder would go`() {
        // The other side of the rule above: only an equal stamp confirms it.
        val behind = cleared("behind").copy(lastImportedAt = savedAt.minusSeconds(5))

        assertTrue(NoteLeftEmpty.isStillEmpty(behind))
    }

    @Test
    fun `nothing is deleted while a sync folder is linked`() = runTest {
        settings.setSyncFolderUri("content://com.android.externalstorage.documents/tree/primary%3ANotes")
        heldEmpty(cleared("synced"))

        assertFalse(discard())

        assertNotNull(repository.getNote("synced"))
        assertNull(settings.noteHeldEmpty())
    }

    @Test
    fun `the note this launch is opening is left to its editor`() = runTest {
        heldEmpty(cleared("widget"))

        assertFalse(discard(opening = "widget"))

        assertNotNull(repository.getNote("widget"))
        assertEquals("the editor takes the record over", "widget", settings.noteHeldEmpty())
    }

    @Test
    fun `an empty note nobody recorded is not touched`() = runTest {
        repository.createNote(cleared("old-blank"))
        heldEmpty(cleared("cut"))

        discard()

        assertNotNull(repository.getNote("old-blank"))
        assertNull(repository.getNote("cut"))
    }

    @Test
    fun `with nothing on record nothing happens`() = runTest {
        repository.createNote(cleared("old-blank"))

        assertFalse(discard())

        assertNotNull(repository.getNote("old-blank"))
    }

    @Test
    fun `a record of a note that is gone is just forgotten`() = runTest {
        settings.setNoteHeldEmpty("deleted-meanwhile")

        assertFalse(discard())

        assertNull(settings.noteHeldEmpty())
    }

    @Test
    fun `forgetting one note leaves the record of another alone`() = runTest {
        settings.setNoteHeldEmpty("newer")

        settings.clearNoteHeldEmpty("older")
        assertEquals("newer", settings.noteHeldEmpty())

        settings.clearNoteHeldEmpty("newer")
        assertNull(settings.noteHeldEmpty())
    }

    @Test
    fun `the record stays on this device`() = runTest {
        settings.setNoteHeldEmpty("cut")

        assertFalse(settings.backupSettings(includePasscode = false).has("note_held_empty_id"))
    }

    @Test
    fun `only the first activity of a process may run it`() {
        // Another test in this JVM may have taken the first claim already;
        // what holds either way is that there is never a second one.
        NoteLeftEmpty.claimFirstActivity()

        assertFalse(NoteLeftEmpty.claimFirstActivity())
    }
}
