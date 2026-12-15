package com.markleaf.notes.data.sync

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.core.text.NoteFonts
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
 * A note's own font (#692) travels with the note through the sync folder the
 * way its colour does in [NoteColorSyncTest]: in the frontmatter as
 * `markleaf_font`, or in the sidecar index. [NoteFontFormatTest] covers the
 * encoders; these tests run the production write and import over a real
 * folder, so a font dropped between the file and the note is caught.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteFontSyncTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var dir: File
    private lateinit var folder: DocumentFile

    @Before
    fun setUp() {
        dir = temporaryFolder.newFolder("note-font-test")
        folder = DocumentFile.fromFile(dir)
        SidecarStore.forget()
    }

    @After
    fun tearDown() {
        SidecarStore.forget()
    }

    private fun note(font: String? = null, updatedAt: Long = 2_000) = Note(
        id = "note-1",
        title = "Groceries",
        contentMarkdown = "# Groceries\n\nmilk",
        excerpt = "",
        createdAt = Instant.ofEpochMilli(1_000),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        lastImportedAt = Instant.ofEpochMilli(updatedAt),
        remoteSeenAt = Instant.ofEpochMilli(updatedAt),
        fontFamily = font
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
    fun anotherDeviceTakesTheFontWithTheNote() {
        save(note(font = NoteFonts.SERIF))
        assertTrue(file(), file().contains("markleaf_font: serif\n"))
        assertEquals(NoteFonts.SERIF, import(emptyList()).created.single().fontFamily)
    }

    @Test
    fun removingTheFontOnOneDeviceRemovesItOnTheNext() {
        // A newer save without a font is what the other device wrote after
        // "App font" was picked; the older local font must not survive it.
        save(note(font = null, updatedAt = 10_000))
        assertFalse(file(), file().contains("markleaf_font"))
        val updated = import(listOf(note(font = NoteFonts.MONOSPACE))).updated.single()
        assertNull(updated.fontFamily)
    }

    @Test
    fun theSidecarIndexCarriesTheFontForANewDevice() {
        val sidecar = MirrorMetadata.Sidecar("device-a")
        save(note(font = NoteFonts.MONOSPACE), sidecar)
        assertFalse("sidecar mode writes no header", file().startsWith("---"))
        SidecarStore.forget()

        val created = import(emptyList(), MirrorMetadata.Sidecar("device-b")).created.single()
        assertEquals(NoteFonts.MONOSPACE, created.fontFamily)
    }
}
