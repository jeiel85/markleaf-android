package com.markleaf.notes.util

import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.editor.isJustCreated
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class NoteDuplicateTest {

    private val then = Instant.parse("2026-01-01T00:00:00Z")
    private val now = Instant.parse("2026-12-02T06:00:00Z")

    private val source = Note(
        id = "old-id",
        title = "Template",
        contentMarkdown = "# Template\n\n![](attachments/old-id/a.png)\n[report](attachments/old-id/b.pdf)\n#work",
        excerpt = "excerpt",
        createdAt = then,
        updatedAt = then,
        pinned = true,
        archived = true,
        lastImportedAt = then,
        remoteSeenAt = then,
        locked = true,
        isConflictCopy = true,
        backgroundColor = "#FFE0B2",
        fontFamily = "serif"
    )

    @Test
    fun copyKeepsTextTitleAndColourWithANewIdAndTimes() {
        val copy = NoteDuplicate.copyOf(source, "new-id", now)

        assertEquals("new-id", copy.id)
        assertEquals("Template", copy.title)
        assertEquals("excerpt", copy.excerpt)
        assertEquals("#FFE0B2", copy.backgroundColor)
        assertEquals("serif", copy.fontFamily)
        assertEquals(now, copy.createdAt)
        assertEquals(now.plusMillis(1), copy.updatedAt)
    }

    @Test
    fun copyIsNotTakenForANoteTheNewNoteFlowJustMade() {
        // Otherwise the editor would rename it from its body under File name
        // and could discard it when left empty (Codex on #652).
        assertFalse(isJustCreated(NoteDuplicate.copyOf(source, "new-id", now)))
    }

    @Test
    fun copyStartsAsAnOrdinaryNoteNeverWrittenToTheFolder() {
        val copy = NoteDuplicate.copyOf(source, "new-id", now)

        assertFalse(copy.pinned)
        assertFalse(copy.archived)
        assertFalse(copy.trashed)
        assertFalse(copy.locked)
        assertFalse(copy.isConflictCopy)
        assertNull(copy.lastImportedAt)
        assertNull(copy.remoteSeenAt)
    }

    @Test
    fun copyLinksPointAtItsOwnAttachmentFolder() {
        val copy = NoteDuplicate.copyOf(source, "new-id", now)

        assertEquals(
            "# Template\n\n![](attachments/new-id/a.png)\n[report](attachments/new-id/b.pdf)\n#work",
            copy.contentMarkdown
        )
    }

    @Test
    fun linksIntoOtherNotesFoldersAreLeftAlone() {
        val markdown = "![](attachments/other/a.png) ![](attachments/old-id/b.png) attachments/old-idx/c.png"

        assertEquals(
            "![](attachments/other/a.png) ![](attachments/new-id/b.png) attachments/old-idx/c.png",
            NoteDuplicate.moveAttachmentLinks(markdown, "old-id", "new-id")
        )
    }
}
