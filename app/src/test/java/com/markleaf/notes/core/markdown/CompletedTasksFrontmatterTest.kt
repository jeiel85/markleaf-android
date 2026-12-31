package com.markleaf.notes.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletedTasksFrontmatterTest {

    @Test
    fun `frontmatterLineRange returns null without leading frontmatter`() {
        assertNull(CompletedTasksFrontmatter.frontmatterLineRange(""))
        assertNull(CompletedTasksFrontmatter.frontmatterLineRange("# Title\n- [ ] Task"))
        assertNull(CompletedTasksFrontmatter.frontmatterLineRange("\n---\ntitle: Test\n---"))
    }

    @Test
    fun `frontmatterLineRange returns null for unclosed frontmatter`() {
        assertNull(CompletedTasksFrontmatter.frontmatterLineRange("---\nmarkleaf_auto_move_completed: true"))
        assertNull(CompletedTasksFrontmatter.frontmatterLineRange("---"))
    }

    @Test
    fun `frontmatterLineRange supports triple-dash and ellipsis closing delimiters`() {
        val dash = "---\ntitle: Note\n---\nBody"
        assertEquals(0..2, CompletedTasksFrontmatter.frontmatterLineRange(dash))

        val ellipsis = "---\ntitle: Note\n...\nBody"
        assertEquals(0..2, CompletedTasksFrontmatter.frontmatterLineRange(ellipsis))
    }

    @Test
    fun `frontmatterLineRange supports BOM and CRLF`() {
        val markdown = "\uFEFF---\r\nmarkleaf_auto_move_completed: true\r\n---\r\n- [ ] Task\r\n"
        assertEquals(0..2, CompletedTasksFrontmatter.frontmatterLineRange(markdown))

        val overrides = CompletedTasksFrontmatter.parseOverrides(markdown)
        assertEquals(true, overrides.enabled)
    }

    @Test
    fun `parseOverrides reads all supported keys including quoted heading`() {
        val markdown = """
            ---
            markleaf_auto_move_completed: TRUE
            markleaf_completed_heading: "Done Tasks"
            markleaf_completed_mode: FILE
            ---
            - [ ] Task
        """.trimIndent()

        val overrides = CompletedTasksFrontmatter.parseOverrides(markdown)
        assertEquals(true, overrides.enabled)
        assertEquals("Done Tasks", overrides.sectionName)
        assertEquals(CompletedTasksMode.MODIFY_FILE, overrides.mode)
    }

    @Test
    fun `parseOverrides unquotes single-quoted heading with escaped quote`() {
        val markdown = """
            ---
            markleaf_completed_heading: 'Today''s Done'
            markleaf_completed_mode: preview
            ---
            Body
        """.trimIndent()

        val overrides = CompletedTasksFrontmatter.parseOverrides(markdown)
        assertNull(overrides.enabled)
        assertEquals("Today's Done", overrides.sectionName)
        assertEquals(CompletedTasksMode.PREVIEW_ONLY, overrides.mode)
    }

    @Test
    fun `parseOverrides ignores invalid values and nested keys`() {
        val markdown = """
            ---
            markleaf_auto_move_completed: maybe
            markleaf_completed_heading: "   "
            markleaf_completed_mode: invalid
            nested:
              markleaf_auto_move_completed: true
              markleaf_completed_heading: Nested
              markleaf_completed_mode: file
            # markleaf_auto_move_completed: true
            ---
            Body
        """.trimIndent()

        val overrides = CompletedTasksFrontmatter.parseOverrides(markdown)
        assertEquals(CompletedTasksFrontmatter.Overrides.EMPTY, overrides)
    }

    @Test
    fun `resolveEffectiveConfig applies overrides over global and inherits missing keys`() {
        val global = CompletedTasksConfig(
            enabled = false,
            mode = CompletedTasksMode.PREVIEW_ONLY,
            grouping = CompletedTasksGrouping.SINGLE_BLOCK,
            sectionName = "Completed",
            insertOrder = CompletedTasksInsertOrder.BEGINNING
        )
        val markdown = """
            ---
            markleaf_auto_move_completed: true
            markleaf_completed_heading: Finished
            ---
            - [ ] Task
        """.trimIndent()

        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(markdown, global)
        assertTrue(effective.enabled)
        assertEquals(CompletedTasksMode.PREVIEW_ONLY, effective.mode)
        assertEquals("Finished", effective.sectionName)
        assertEquals(CompletedTasksGrouping.SINGLE_BLOCK, effective.grouping)
        assertEquals(CompletedTasksInsertOrder.BEGINNING, effective.insertOrder)
    }

    @Test
    fun `resolveEffectiveConfig allows disabling globally enabled feature per note`() {
        val global = CompletedTasksConfig(
            enabled = true,
            mode = CompletedTasksMode.MODIFY_FILE
        )
        val markdown = """
            ---
            markleaf_auto_move_completed: false
            ---
            - [ ] Task
        """.trimIndent()

        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(markdown, global)
        assertFalse(effective.enabled)
        assertEquals(CompletedTasksMode.MODIFY_FILE, effective.mode)
    }
}
