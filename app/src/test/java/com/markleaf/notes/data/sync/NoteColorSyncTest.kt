package com.markleaf.notes.data.sync

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.core.text.NoteTitleSource
import com.markleaf.notes.data.settings.SyncFileExtension
import com.markleaf.notes.domain.model.Note
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant

/**
 * A note's background colour (#618, D089) travels with the note through the
 * sync folder: in its frontmatter as `markleaf_color`, or in the sidecar
 * index. Real [DocumentFile] trees over a temp directory, as in
 * [FileNameTitleImportTest], so the writes and the import are the production
 * ones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteColorSyncTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var dir: File
    private lateinit var folder: DocumentFile

    @Before
    fun setUp() {
        dir = temporaryFolder.newFolder("note-color-test")
        folder = DocumentFile.fromFile(dir)
        SidecarStore.forget()
    }

    @After
    fun tearDown() {
        SidecarStore.forget()
    }

    private fun note(color: String? = null, updatedAt: Long = 2_000) = Note(
        id = "note-1",
        title = "Groceries",
        contentMarkdown = "# Groceries\n\nmilk",
        excerpt = "",
        createdAt = Instant.ofEpochMilli(1_000),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        lastImportedAt = Instant.ofEpochMilli(updatedAt),
        remoteSeenAt = Instant.ofEpochMilli(updatedAt),
        backgroundColor = color
    )

    private fun save(n: Note, metadata: MirrorMetadata = MirrorMetadata.Frontmatter) =
        assertTrue(NoteFolderMirror.writeNoteInto(context, folder, n, SyncFileExtension.MD, metadata, keepFileName = true))

    private class Imported(val updated: List<Note>, val created: List<Note>)

    private fun import(existing: List<Note>, metadata: MirrorMetadata = MirrorMetadata.Frontmatter) = runBlocking {
        val updated = mutableListOf<Note>()
        val created = mutableListOf<Note>()
        NoteFolderMirror.importChangesFrom(
            context = context,
            folder = folder,
            existing = existing,
            applyUpdate = { updated.add(it) },
            applyCreate = { created.add(it) },
            metadata = metadata,
            titleSource = NoteTitleSource.FIRST_HEADING
        )
        Imported(updated, created)
    }

    private fun file() = File(dir, "Groceries.md").readText()

    @Test
    fun aColouredNoteCarriesItsColourInItsHeader() {
        save(note(color = "#FFF3B0"))
        assertTrue(file(), file().contains("markleaf_color: \"#FFF3B0\"\n"))
    }

    @Test
    fun aNoteWithoutAColourIsWrittenAsBefore() {
        save(note())
        assertFalse(file(), file().contains("markleaf_color"))
    }

    @Test
    fun anotherDeviceTakesTheColourWithTheNote() {
        save(note(color = "#D0EBFF"))
        assertEquals("#D0EBFF", import(emptyList()).created.single().backgroundColor)
    }

    @Test
    fun aNewerColourReplacesTheOldOne() {
        save(note(color = "#D0EBFF", updatedAt = 10_000))
        val updated = import(listOf(note(color = "#FFF3B0"))).updated.single()
        assertEquals("#D0EBFF", updated.backgroundColor)
    }

    @Test
    fun removingTheColourOnOneDeviceRemovesItOnTheNext() {
        save(note(color = null, updatedAt = 10_000))
        val updated = import(listOf(note(color = "#FFF3B0"))).updated.single()
        assertNull(updated.backgroundColor)
    }

    @Test
    fun someoneElsesColourKeyIsTheirsAndStaysInTheFile() {
        val parsed = SyncFrontmatter.decode("---\ncolor: red\nmarkleaf_id: note-1\n---\n\nbody")

        assertNull(parsed.color)
        assertEquals(listOf("color: red"), parsed.unknownEntries)
        val rewritten = SyncFrontmatter.encode(note(color = "#FFF3B0"), parsed.unknownEntries)
        assertTrue(rewritten, rewritten.contains("color: red\n"))
        assertTrue(rewritten, rewritten.contains("markleaf_color: \"#FFF3B0\"\n"))
    }

    @Test
    fun aColourThatIsNotOneIsDroppedNotGuessed() {
        assertNull(SyncFrontmatter.decode("---\nmarkleaf_id: a\nmarkleaf_color: teal\n---\n\nx").color)
        assertEquals("#AABBCC", SyncFrontmatter.decode("---\nmarkleaf_id: a\nmarkleaf_color: '#abc'\n---\n\nx").color)
        assertEquals("#FFF3B0", SyncFrontmatter.decode("---\nmarkleaf_id: a\nmarkleaf_color: #fff3b0\n---\n\nx").color)
    }

    @Test
    fun theSidecarIndexWritesTheColourOnlyWhenThereIsOne() {
        val entry = SidecarEntry("n", "n.md", "h", 1L, pinned = false, archived = false)
        val plain = SidecarIndex.encode("d", listOf(entry))
        val coloured = SidecarIndex.encode("d", listOf(entry.copy(color = "#E5DBFF")))

        assertFalse(plain, plain.contains("color"))
        assertEquals("#E5DBFF", SidecarIndex.decode(coloured)!!.entries.single().color)
        assertNull(SidecarIndex.decode(plain)!!.entries.single().color)
    }

    @Test
    fun theSidecarIndexCarriesTheColourForANewDevice() {
        val sidecar = MirrorMetadata.Sidecar("device-a")
        save(note(color = "#C3FAE8"), sidecar)
        assertFalse("sidecar mode writes no header", file().startsWith("---"))
        SidecarStore.forget()

        val created = import(emptyList(), MirrorMetadata.Sidecar("device-b")).created.single()
        assertEquals("#C3FAE8", created.backgroundColor)
    }
}
