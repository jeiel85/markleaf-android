package com.markleaf.notes.data.sync

import com.markleaf.notes.core.text.NoteFonts
import com.markleaf.notes.data.backup.BackupArchive
import com.markleaf.notes.data.settings.EditorFont
import com.markleaf.notes.data.settings.noteBodyFont
import com.markleaf.notes.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/**
 * A note's own font (#692, D096) is written and read like its colour (D089):
 * `markleaf_font` in the frontmatter, a `font` field on the sidecar entry, and a
 * `fontFamily` field in a full backup — each only when the note has one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteFontFormatTest {

    private fun note(font: String? = null) = Note(
        id = "note-1",
        title = "Groceries",
        contentMarkdown = "# Groceries\n\nmilk",
        excerpt = "",
        createdAt = Instant.ofEpochMilli(1_000),
        updatedAt = Instant.ofEpochMilli(2_000),
        fontFamily = font
    )

    @Test
    fun normalizeTakesTheThreeBuiltInFacesOnly() {
        assertEquals(NoteFonts.SERIF, NoteFonts.normalize(" Serif "))
        assertEquals(NoteFonts.MONOSPACE, NoteFonts.normalize("mono"))
        assertEquals(NoteFonts.SANS, NoteFonts.normalize("SANS"))
        assertNull(NoteFonts.normalize("Comic Sans"))
        assertNull(NoteFonts.normalize("custom"))
        assertNull(NoteFonts.normalize(""))
        assertNull(NoteFonts.normalize(null))
    }

    @Test
    fun theNotesFontWinsOverTheAppsAndNoneLeavesTheAppsAlone() {
        assertEquals(EditorFont.SERIF, noteBodyFont("serif", EditorFont.CUSTOM))
        assertEquals(EditorFont.SANS, noteBodyFont("sans", EditorFont.MONOSPACE))
        assertEquals(EditorFont.CUSTOM, noteBodyFont(null, EditorFont.CUSTOM))
        assertEquals(EditorFont.SERIF, noteBodyFont("not a font", EditorFont.SERIF))
    }

    @Test
    fun frontmatterCarriesTheFontOnlyWhenSet() {
        val withFont = SyncFrontmatter.encode(note(NoteFonts.SERIF))
        assertTrue(withFont.lines().contains("markleaf_font: serif"))
        assertEquals(NoteFonts.SERIF, SyncFrontmatter.decode(withFont).font)

        val without = SyncFrontmatter.encode(note())
        assertFalse(without.contains("markleaf_font"))
        assertNull(SyncFrontmatter.decode(without).font)
    }

    @Test
    fun anUnreadableFontIsDroppedNotKeptAsSomeoneElsesKey() {
        val file = "---\nmarkleaf_id: note-1\nmarkleaf_font: Papyrus\n---\n\nbody"
        val parsed = SyncFrontmatter.decode(file)
        assertNull(parsed.font)
        assertTrue(parsed.unknownEntries.none { it.startsWith("markleaf_font") })
    }

    @Test
    fun sidecarEntryRoundTripsTheFontAndOmitsItWhenUnset() {
        val entries = listOf(
            SidecarEntry("a", "a.md", "h1", 1_000, pinned = false, archived = false, font = NoteFonts.MONOSPACE),
            SidecarEntry("b", "b.md", "h2", 1_000, pinned = false, archived = false)
        )
        val raw = SidecarIndex.encode("device", entries)
        val decoded = SidecarIndex.decode(raw)!!.entries.associateBy { it.noteId }
        assertEquals(NoteFonts.MONOSPACE, decoded.getValue("a").font)
        assertNull(decoded.getValue("b").font)
        assertEquals(1, Regex("\"font\"").findAll(raw).count())
    }

    @Test
    fun backupKeepsTheFontAndAnOlderBackupReadsAsNone() {
        val json = BackupArchive.noteJson(note(NoteFonts.SERIF))
        assertEquals(NoteFonts.SERIF, BackupArchive.parseNote(json).fontFamily)

        json.remove("fontFamily")
        assertNull(BackupArchive.parseNote(json).fontFamily)
    }
}
