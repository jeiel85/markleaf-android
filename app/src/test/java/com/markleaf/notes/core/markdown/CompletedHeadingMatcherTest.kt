package com.markleaf.notes.core.markdown

import org.commonmark.node.Heading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletedHeadingMatcherTest {

    @Test
    fun `matches ignores case and surrounding whitespace`() {
        val config = CompletedTasksConfig(sectionName = "Completed")

        assertTrue(CompletedHeadingMatcher.matches("Completed", config))
        assertTrue(CompletedHeadingMatcher.matches("  completed  ", config))
        assertTrue(CompletedHeadingMatcher.matches("COMPLETED", config))
        assertFalse(CompletedHeadingMatcher.matches("Tasks", config))
        assertFalse(CompletedHeadingMatcher.matches("   ", config))
    }

    @Test
    fun `matches strips inline markdown emphasis and strikethrough`() {
        val config = CompletedTasksConfig(sectionName = "Completed")

        assertTrue(CompletedHeadingMatcher.matches("**Completed**", config))
        assertTrue(CompletedHeadingMatcher.matches("*Completed*", config))
        assertTrue(CompletedHeadingMatcher.matches("__Completed__", config))
        assertTrue(CompletedHeadingMatcher.matches("_Completed_", config))
        assertTrue(CompletedHeadingMatcher.matches("~~Completed~~", config))
    }

    @Test
    fun `matches normalizes Unicode NFD and NFC equally`() {
        val nfc = "Complet\u00E9"
        val nfd = "Complete\u0301"
        val config = CompletedTasksConfig(sectionName = nfc)

        assertEquals(
            CompletedHeadingMatcher.normalizeHeadingName(nfc),
            CompletedHeadingMatcher.normalizeHeadingName(nfd)
        )
        assertTrue(CompletedHeadingMatcher.matches(nfd, config))
    }

    @Test
    fun `matches recognizes localized aliases`() {
        val config = CompletedTasksConfig(
            sectionName = "Completed",
            localizedAliases = setOf("Completadas", "Termin\u00E9es", "Erledigt")
        )

        assertTrue(CompletedHeadingMatcher.matches("Completed", config))
        assertTrue(CompletedHeadingMatcher.matches("completadas", config))
        assertTrue(CompletedHeadingMatcher.matches("**Erledigt**", config))
        assertTrue(CompletedHeadingMatcher.matches("Termine\u0301es", config))
        assertFalse(CompletedHeadingMatcher.matches("Backlog", config))
    }

    @Test
    fun `matches Heading AST node`() {
        val config = CompletedTasksConfig(sectionName = "Completed")
        val document = CommonMarkPreviewAdapter.parseBlocks("## **Completed**\n\n- [x] Done")!!
        val heading = document.firstChild as Heading

        assertTrue(CompletedHeadingMatcher.matches(heading, config))
    }

    @Test
    fun `displaySectionName falls back to default when configured name is blank`() {
        val config = CompletedTasksConfig(sectionName = "   ")
        assertEquals("Completed", CompletedHeadingMatcher.displaySectionName(config))
        assertTrue(CompletedHeadingMatcher.matches("Completed", config))
    }
}
