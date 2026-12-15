package com.markleaf.notes.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.domain.model.Note
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalNoteRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: LocalNoteRepository
    private lateinit var tagRepository: LocalTagRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
        repository = LocalNoteRepository(db)
        tagRepository = LocalTagRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `createNote then getNote returns inserted note`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "Hello",
            contentMarkdown = "# Hello",
            excerpt = "Hello",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)

        val loaded = repository.getNote("n1")
        assertEquals("Hello", loaded?.title)
        assertEquals("# Hello", loaded?.contentMarkdown)
    }

    @Test
    fun `a selection's batch calls change exactly the notes they name`() = runTest {
        // #596: the batch overloads write in one transaction; each must do to
        // every id what the one-note call does, and leave the rest alone.
        val now = Instant.ofEpochMilli(1L)
        listOf("a", "b", "c").forEach {
            repository.createNote(Note(id = it, title = it, contentMarkdown = it, excerpt = it, createdAt = now, updatedAt = now))
        }

        repository.setPinned(listOf("a", "b"), true)
        assertEquals(setOf("a", "b"), repository.observeNotes().first().filter { it.pinned }.map { it.id }.toSet())

        repository.moveToTrash(listOf("a", "c"))
        val trashed = repository.observeTrashedNotes().first()
        assertEquals(setOf("a", "c"), trashed.map { it.id }.toSet())
        // Together, so one deletedAt: the retention sweep treats them alike.
        assertEquals(1, trashed.map { it.deletedAt }.toSet().size)
        assertEquals(listOf("b"), repository.observeNotes().first().map { it.id })

        repository.restoreFromTrash(listOf("a", "c"))
        assertTrue(repository.observeTrashedNotes().first().isEmpty())

        repository.setArchived(listOf("b", "c"), true)
        assertEquals(setOf("b", "c"), repository.observeArchivedNotes().first().map { it.id }.toSet())
        repository.setArchived(listOf("b", "c"), false)

        repository.setLocked(listOf("a"), true)
        assertEquals(listOf("a"), repository.observeLockedNotes().first().map { it.id })
        assertEquals(setOf("b", "c"), repository.observeNotes().first().map { it.id }.toSet())
    }

    @Test
    fun `moveToTrash hides note from active list and exposes it in trash`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "T",
            contentMarkdown = "T",
            excerpt = "T",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)
        repository.moveToTrash("n1")

        assertTrue(repository.observeNotes().first().isEmpty())
        assertEquals(listOf("n1"), repository.observeTrashedNotes().first().map { it.id })
    }

    @Test
    fun `restoreFromTrash brings note back to active list`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "T",
            contentMarkdown = "T",
            excerpt = "T",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)
        repository.moveToTrash("n1")
        repository.restoreFromTrash("n1")

        assertEquals(listOf("n1"), repository.observeNotes().first().map { it.id })
        assertTrue(repository.observeTrashedNotes().first().isEmpty())
    }

    @Test
    fun `deleteForever removes note completely`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "T",
            contentMarkdown = "T",
            excerpt = "T",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)
        repository.moveToTrash("n1")
        repository.deleteForever("n1")

        assertNull(repository.getNote("n1"))
    }

    @Test
    fun `deleteForever on a selection removes exactly those notes`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        fun note(id: String) = Note(
            id = id, title = id, contentMarkdown = id, excerpt = id,
            createdAt = now, updatedAt = now
        )
        listOf("a", "b", "c").forEach { repository.createNote(note(it)) }
        repository.moveToTrash(listOf("a", "b", "c"))

        repository.deleteForever(listOf("a", "c"))

        assertNull(repository.getNote("a"))
        assertNull(repository.getNote("c"))
        assertEquals(listOf("b"), repository.observeTrashedNotes().first().map { it.id })
    }

    @Test
    fun `getAllNotes returns active, archived and trashed so sync can match hidden notes`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        fun note(id: String) = Note(
            id = id, title = id, contentMarkdown = id, excerpt = id,
            createdAt = now, updatedAt = now
        )
        repository.createNote(note("active"))
        repository.createNote(note("archived"))
        repository.createNote(note("trashed"))
        repository.setArchived("archived", true)
        repository.moveToTrash("trashed")

        val all = repository.getAllNotes()
        assertEquals(setOf("active", "archived", "trashed"), all.map { it.id }.toSet())
        // The trashed flag must round-trip so the importer can skip it (#148).
        assertTrue(all.first { it.id == "trashed" }.trashed)
    }

    @Test
    fun `restoreFromTrash re-activates a note so folder sync stops skipping it`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1", title = "T", contentMarkdown = "T", excerpt = "T",
            createdAt = now, updatedAt = now
        )
        repository.createNote(note)
        repository.moveToTrash("n1")
        // While trashed, getAllNotes surfaces it flagged so the importer skips it.
        assertTrue(repository.getAllNotes().first { it.id == "n1" }.trashed)

        repository.restoreFromTrash("n1")

        // After restore it's active again (trashed = false) → reconciled as usual.
        assertFalse(repository.getAllNotes().first { it.id == "n1" }.trashed)
        assertEquals(listOf("n1"), repository.observeNotes().first().map { it.id })
    }

    @Test
    fun `setArchived hides note from active list and surfaces it in archive`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "Old",
            contentMarkdown = "Old",
            excerpt = "Old",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)
        repository.setArchived("n1", true)

        assertTrue(repository.observeNotes().first().isEmpty())
        assertEquals(listOf("n1"), repository.observeArchivedNotes().first().map { it.id })
        assertTrue(repository.observeTrashedNotes().first().isEmpty())
    }

    @Test
    fun `setArchived false brings note back to active list`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val note = Note(
            id = "n1",
            title = "Old",
            contentMarkdown = "Old",
            excerpt = "Old",
            createdAt = now,
            updatedAt = now
        )

        repository.createNote(note)
        repository.setArchived("n1", true)
        repository.setArchived("n1", false)

        assertEquals(listOf("n1"), repository.observeNotes().first().map { it.id })
        assertTrue(repository.observeArchivedNotes().first().isEmpty())
    }

    @Test
    fun `searchNotes excludes archived notes`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val active = Note(
            id = "active", title = "Hello", contentMarkdown = "Hello there",
            excerpt = "Hello there", createdAt = now, updatedAt = now
        )
        val archived = Note(
            id = "archived", title = "Hello two", contentMarkdown = "Hello again",
            excerpt = "Hello again", createdAt = now, updatedAt = now
        )

        repository.createNote(active)
        repository.createNote(archived)
        repository.setArchived("archived", true)

        val results = repository.searchNotes("Hello").first()
        assertEquals(listOf("active"), results.map { it.id })
    }

    @Test
    fun `searchNotes orders by recent edits, not the list's custom order`() = runTest {
        // The search screen sorts the results into the list's order itself
        // (#262); the query's order only picks which 200 come back, so a
        // custom order (#698) no longer chosen must not decide that.
        val older = note("older", "Hello old", Instant.ofEpochMilli(1L))
        val newer = note("newer", "Hello new", Instant.ofEpochMilli(2L))
        repository.createNote(older)
        repository.createNote(newer)
        repository.reorderNotes(listOf(older.copy(sortOrder = 0), newer.copy(sortOrder = 1)))

        val results = repository.searchNotes("Hello").first()
        assertEquals(listOf("newer", "older"), results.map { it.id })
    }

    @Test
    fun `searchNotes returns each note once even with duplicate fts postings`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        repository.createNote(
            Note(
                id = "n1", title = "Apple", contentMarkdown = "Apple pie recipe",
                excerpt = "Apple pie", createdAt = now, updatedAt = now
            )
        )

        // Reproduce the #140 failure mode: a second FTS posting for the same
        // note rowid, as an out-of-sync index can accumulate. The old JOIN query
        // listed the note once per posting; the fixed `rowid IN (...)` query must
        // still return it exactly once.
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO notes_fts(docid, title, contentMarkdown, excerpt) " +
                "SELECT rowid, title, contentMarkdown, excerpt FROM notes WHERE id = 'n1'"
        )

        val results = repository.searchNotes("Apple").first()
        assertEquals(listOf("n1"), results.map { it.id })
    }

    @Test
    fun `searchNotes finds text in the middle of a word`() = runTest {
        // #744: the index matches words from their start only, so "ok" missed "book".
        repository.createNote(note("book", "A good book"))
        repository.createNote(note("other", "Obsidian notes"))

        assertEquals(listOf("book"), repository.searchNotes("ok").first().map { it.id })
        assertEquals(listOf("other"), repository.searchNotes("ob").first().map { it.id })
    }

    @Test
    fun `searchNotes finds a Chinese character inside a run`() = runTest {
        // #744: with the simple tokenizer 「广州市」 is one token, so 「州」 never
        // matched from the index.
        repository.createNote(note("cn", "我住在广州市"))
        repository.createNote(note("en", "Hello"))

        assertEquals(listOf("cn"), repository.searchNotes("州").first().map { it.id })
        assertEquals(listOf("cn"), repository.searchNotes("广州").first().map { it.id })
    }

    @Test
    fun `searchNotes with two words still needs both`() = runTest {
        // The substring half must not widen a two-word search: "50 c" is either
        // both words from their start or the exact text, and only one note has them.
        repository.createNote(note("pct", "Save 50% today"))
        repository.createNote(note("plain", "Save 50 coins"))

        assertEquals(listOf("plain"), repository.searchNotes("50 c").first().map { it.id })
    }

    @Test
    fun `searchNotes with tag query finds dash tag through tag index`() = runTest {
        val now = Instant.ofEpochMilli(1L)
        val tagged = Note(
            id = "tagged",
            title = "Tagged",
            contentMarkdown = "Moved from #old-notes",
            excerpt = "Moved from old notes",
            createdAt = now,
            updatedAt = now
        )
        val similar = Note(
            id = "similar",
            title = "Similar",
            contentMarkdown = "Moved from #oldnotes",
            excerpt = "Moved from oldnotes",
            createdAt = now,
            updatedAt = now.plusMillis(1L)
        )
        val archived = Note(
            id = "archived",
            title = "Archived",
            contentMarkdown = "Archived #old-notes",
            excerpt = "Archived old notes",
            createdAt = now,
            updatedAt = now.plusMillis(2L),
            archived = true
        )

        repository.createNote(tagged)
        repository.createNote(similar)
        repository.createNote(archived)
        tagRepository.reindexTagsForNote(tagged.id, tagged.contentMarkdown)
        tagRepository.reindexTagsForNote(similar.id, similar.contentMarkdown)
        tagRepository.reindexTagsForNote(archived.id, archived.contentMarkdown)

        val results = repository.searchNotes("#old-notes").first()

        assertEquals(listOf("tagged"), results.map { it.id })
    }

    // --- Locked notes (#155) ---

    private fun note(id: String, title: String = id, now: Instant = Instant.ofEpochMilli(1L)) =
        Note(
            id = id, title = title, contentMarkdown = title, excerpt = title,
            createdAt = now, updatedAt = now
        )

    @Test
    fun `setLocked hides note from active list and exposes it in locked list`() = runTest {
        repository.createNote(note("n1", "Secret"))
        repository.setLocked("n1", true)

        assertTrue(repository.observeNotes().first().isEmpty())
        assertEquals(listOf("n1"), repository.observeLockedNotes().first().map { it.id })
        assertTrue(repository.observeArchivedNotes().first().isEmpty())
        assertTrue(repository.observeTrashedNotes().first().isEmpty())
    }

    @Test
    fun `setLocked false brings note back to active list`() = runTest {
        repository.createNote(note("n1"))
        repository.setLocked("n1", true)
        repository.setLocked("n1", false)

        assertEquals(listOf("n1"), repository.observeNotes().first().map { it.id })
        assertTrue(repository.observeLockedNotes().first().isEmpty())
    }

    @Test
    fun `searchNotes excludes locked notes`() = runTest {
        repository.createNote(note("active", "Hello there"))
        repository.createNote(note("secret", "Hello secret"))
        repository.setLocked("secret", true)

        val results = repository.searchNotes("Hello").first()
        assertEquals(listOf("active"), results.map { it.id })
    }

    @Test
    fun `moveToTrash clears the locked flag`() = runTest {
        repository.createNote(note("n1"))
        repository.setLocked("n1", true)
        repository.moveToTrash("n1")

        // A trashed note is never still locked: it shows in Trash, not in the
        // Locked space, so it can't become an unreachable locked+trashed orphan.
        assertTrue(repository.observeLockedNotes().first().isEmpty())
        assertEquals(listOf("n1"), repository.observeTrashedNotes().first().map { it.id })
        assertFalse(repository.getNote("n1")!!.locked)
    }

    @Test
    fun `unlockAllLocked returns every locked note to the active list`() = runTest {
        repository.createNote(note("a"))
        repository.createNote(note("b"))
        repository.setLocked("a", true)
        repository.setLocked("b", true)

        repository.unlockAllLocked()

        assertTrue(repository.observeLockedNotes().first().isEmpty())
        assertEquals(setOf("a", "b"), repository.observeNotes().first().map { it.id }.toSet())
    }
}
