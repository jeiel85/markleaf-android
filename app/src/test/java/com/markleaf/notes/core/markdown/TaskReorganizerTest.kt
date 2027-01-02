package com.markleaf.notes.core.markdown

import com.markleaf.notes.core.text.NoteTitleSource
import org.commonmark.node.Heading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskReorganizerTest {

    private fun modifyConfig(
        grouping: CompletedTasksGrouping = CompletedTasksGrouping.PER_HEADING,
        sectionName: String = CompletedTasksConfig.DEFAULT_SECTION_NAME,
        insertOrder: CompletedTasksInsertOrder = CompletedTasksInsertOrder.END,
        localizedAliases: Set<String> = emptySet(),
        titleSource: NoteTitleSource = NoteTitleSource.FIRST_HEADING
    ) = CompletedTasksConfig(
        enabled = true,
        mode = CompletedTasksMode.MODIFY_FILE,
        grouping = grouping,
        sectionName = sectionName,
        insertOrder = insertOrder,
        localizedAliases = localizedAliases,
        titleSource = titleSource
    )

    private fun assertNoOp(
        markdown: String,
        lineIndex: Int,
        config: CompletedTasksConfig = modifyConfig()
    ) {
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, lineIndex, config)
        assertFalse(result.moved)
        assertEquals(markdown, result.markdown)
        assertNull(result.targetSectionHeading)
        assertNull(result.newLineIndex)
    }

    // region Disabled, preview-only, and no-op cases

    @Test
    fun `disabled feature and preview-only mode return byte-for-byte identical markdown`() {
        val markdown = "## Tasks\n- [x] Done\n- [ ] Open\n"
        assertNoOp(markdown, 1, CompletedTasksConfig(enabled = false, mode = CompletedTasksMode.MODIFY_FILE))
        assertNoOp(markdown, 1, CompletedTasksConfig(enabled = true, mode = CompletedTasksMode.PREVIEW_ONLY))
    }

    @Test
    fun `unchecked outside completed, checked inside completed, and invalid indices are no-ops`() {
        val markdown = "## Tasks\n- [ ] Open\n\n### Completed\n- [x] Done\n"
        assertNoOp(markdown, 1)
        assertNoOp(markdown, 4)
        assertNoOp(markdown, -1)
        assertNoOp(markdown, 99)
        assertNoOp("", 0)
    }

    // endregion

    // region Formatting preservation

    @Test
    fun `preserves LF without trailing newline`() {
        val markdown = "## Tasks\n- [x] First\n- [ ] Second"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig())
        assertTrue(result.moved)
        assertEquals("## Tasks\n- [ ] Second\n\n### Completed\n- [x] First", result.markdown)
        assertEquals(4, result.newLineIndex)
    }

    @Test
    fun `preserves LF with trailing newline`() {
        val markdown = "## Tasks\n- [x] First\n- [ ] Second\n"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig())
        assertTrue(result.moved)
        assertEquals("## Tasks\n- [ ] Second\n\n### Completed\n- [x] First\n", result.markdown)
    }

    @Test
    fun `preserves CRLF with and without trailing newline`() {
        val noTrailing = "## Tasks\r\n- [x] First\r\n- [ ] Second"
        val r1 = TaskReorganizer.reorganizeAfterToggle(noTrailing, 1, modifyConfig())
        assertTrue(r1.moved)
        assertEquals("## Tasks\r\n- [ ] Second\r\n\r\n### Completed\r\n- [x] First", r1.markdown)

        val withTrailing = "## Tasks\r\n- [x] First\r\n- [ ] Second\r\n"
        val r2 = TaskReorganizer.reorganizeAfterToggle(withTrailing, 1, modifyConfig())
        assertTrue(r2.moved)
        assertEquals("## Tasks\r\n- [ ] Second\r\n\r\n### Completed\r\n- [x] First\r\n", r2.markdown)
    }

    @Test
    fun `preserves tabs, bullet markers, and uppercase X`() {
        val markdown = "## Tasks\n*\t[X]\tStar task\n\t- [ ] Sub\n+ [ ] Plus task\n- [ ] Dash task\n"
        val r1 = TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig())
        assertTrue(r1.moved)
        assertEquals(
            "## Tasks\n+ [ ] Plus task\n- [ ] Dash task\n\n### Completed\n*\t[X]\tStar task\n\t- [ ] Sub\n",
            r1.markdown
        )

        val toggledPlus = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 1)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(toggledPlus, 1, modifyConfig())
        assertTrue(r2.moved)
        assertEquals(
            "## Tasks\n- [ ] Dash task\n\n### Completed\n*\t[X]\tStar task\n\t- [ ] Sub\n+ [x] Plus task\n",
            r2.markdown
        )
    }

    // endregion

    // region Idempotency

    @Test
    fun `re-running after move or untick is idempotent across grouping and insert orders`() {
        val configs = listOf(
            modifyConfig(CompletedTasksGrouping.PER_HEADING, insertOrder = CompletedTasksInsertOrder.END),
            modifyConfig(CompletedTasksGrouping.PER_HEADING, insertOrder = CompletedTasksInsertOrder.BEGINNING),
            modifyConfig(CompletedTasksGrouping.SINGLE_BLOCK, insertOrder = CompletedTasksInsertOrder.END),
            modifyConfig(CompletedTasksGrouping.SINGLE_BLOCK, insertOrder = CompletedTasksInsertOrder.BEGINNING)
        )
        val initial = "## Tasks\n- [x] Task A\n- [ ] Task B\n"
        for (config in configs) {
            val moved = TaskReorganizer.reorganizeAfterToggle(initial, 1, config)
            assertTrue(moved.moved)
            assertNotNull(moved.newLineIndex)
            assertNoOp(moved.markdown, moved.newLineIndex!!, config)

            val untickedText = MarkdownEditActions.toggleTaskAtLine(moved.markdown, moved.newLineIndex!!)!!
            val restored = TaskReorganizer.reorganizeAfterToggle(untickedText, moved.newLineIndex!!, config)
            assertTrue(restored.moved)
            assertNotNull(restored.newLineIndex)
            assertNoOp(restored.markdown, restored.newLineIndex!!, config)
        }
    }

    // endregion

    // region Frontmatter

    @Test
    fun `keeps YAML frontmatter intact with triple-dash, ellipsis, BOM, and task-like lines`() {
        val dashFm = "---\ntitle: Note\n- [x] fake task\n---\n- [x] real task\n- [ ] open\n"
        assertFalse(TaskReorganizer.isMovableTask(dashFm, 2, NoteTitleSource.FILE_NAME))
        assertNoOp(dashFm, 2, modifyConfig(titleSource = NoteTitleSource.FILE_NAME))

        val rDash = TaskReorganizer.reorganizeAfterToggle(
            dashFm,
            4,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(rDash.moved)
        assertEquals(
            "---\ntitle: Note\n- [x] fake task\n---\n- [ ] open\n\n## Completed\n- [x] real task\n",
            rDash.markdown
        )

        val ellipsisFm = "---\ntitle: Note\n...\n## Tasks\n- [x] real\n"
        val rEllipsis = TaskReorganizer.reorganizeAfterToggle(ellipsisFm, 4, modifyConfig())
        assertTrue(rEllipsis.moved)
        assertEquals(
            "---\ntitle: Note\n...\n## Tasks\n\n### Completed\n- [x] real\n",
            rEllipsis.markdown
        )

        val bomCrlf = "\uFEFF---\r\nmarkleaf_auto_move_completed: true\r\nmarkleaf_completed_mode: file\r\n---\r\n## Tasks\r\n- [x] Done\r\n"
        val rBom = TaskReorganizer.reorganizeAfterToggle(
            bomCrlf,
            5,
            CompletedTasksConfig(enabled = false, mode = CompletedTasksMode.PREVIEW_ONLY)
        )
        assertTrue(rBom.moved)
        assertEquals(
            "\uFEFF---\r\nmarkleaf_auto_move_completed: true\r\nmarkleaf_completed_mode: file\r\n---\r\n## Tasks\r\n\r\n### Completed\r\n- [x] Done\r\n",
            rBom.markdown
        )
    }

    // endregion

    // region Title line protection

    @Test
    fun `protects title line according to NoteTitleSource`() {
        val noHeading = "- [x] First line\n- [ ] Second line\n"
        assertFalse(TaskReorganizer.isMovableTask(noHeading, 0, NoteTitleSource.FIRST_HEADING))
        assertTrue(TaskReorganizer.isMovableTask(noHeading, 1, NoteTitleSource.FIRST_HEADING))
        assertNoOp(noHeading, 0, modifyConfig(titleSource = NoteTitleSource.FIRST_HEADING))

        val headingBelow = "- [x] First line\n# Real heading\n- [ ] Under heading\n"
        assertTrue(TaskReorganizer.isMovableTask(headingBelow, 0, NoteTitleSource.FIRST_HEADING))
        assertFalse(TaskReorganizer.isMovableTask(headingBelow, 0, NoteTitleSource.FIRST_LINE))
        assertTrue(TaskReorganizer.isMovableTask(headingBelow, 2, NoteTitleSource.FIRST_LINE))
        assertTrue(TaskReorganizer.isMovableTask(headingBelow, 0, NoteTitleSource.FILE_NAME))
        assertTrue(TaskReorganizer.isMovableTask(noHeading, 0, NoteTitleSource.FILE_NAME))
    }

    // endregion

    // region Non-movable tasks

    @Test
    fun `refuses ordered lists, subtasks, plain-bullet children, quotes, callouts, code blocks, and tables`() {
        val ordered = "## Tasks\n1. [x] First\n2) [x] Second\n"
        assertFalse(TaskReorganizer.isMovableTask(ordered, 1, NoteTitleSource.FIRST_HEADING))
        assertFalse(TaskReorganizer.isMovableTask(ordered, 2, NoteTitleSource.FIRST_HEADING))
        assertNoOp(ordered, 1)

        val subtask = "## Tasks\n- [ ] Parent\n  - [x] Subtask\n"
        assertFalse(TaskReorganizer.isMovableTask(subtask, 2, NoteTitleSource.FIRST_HEADING))
        assertNoOp(subtask, 2)

        val underPlainBullet = "## Tasks\n- Plain bullet\n  - [x] Nested task\n"
        assertFalse(TaskReorganizer.isMovableTask(underPlainBullet, 2, NoteTitleSource.FIRST_HEADING))
        assertNoOp(underPlainBullet, 2)

        val quoteAndCallout = "## Tasks\n> - [x] Quoted\n\n> [!NOTE]\n> - [x] Callout task\n"
        assertFalse(TaskReorganizer.isMovableTask(quoteAndCallout, 1, NoteTitleSource.FIRST_HEADING))
        assertFalse(TaskReorganizer.isMovableTask(quoteAndCallout, 4, NoteTitleSource.FIRST_HEADING))
        assertNoOp(quoteAndCallout, 1)
        assertNoOp(quoteAndCallout, 4)

        val fenced = "## Tasks\n```md\n- [x] In fence\n```\n"
        assertFalse(TaskReorganizer.isMovableTask(fenced, 2, NoteTitleSource.FIRST_HEADING))
        assertNoOp(fenced, 2)

        val indented = "## Tasks\n\n    - [x] Indented code\n"
        assertFalse(TaskReorganizer.isMovableTask(indented, 2, NoteTitleSource.FIRST_HEADING))
        assertNoOp(indented, 2)

        val table = "## Tasks\n| Col |\n| --- |\n| - [x] Cell |\n"
        assertFalse(TaskReorganizer.isMovableTask(table, 3, NoteTitleSource.FIRST_HEADING))
        assertNoOp(table, 3)
    }

    // endregion

    // region Multi-line parent tasks

    @Test
    fun `moves parent task with mixed subtasks, continuations, nested lists, and internal fenced code block`() {
        val markdown = buildString {
            append("## Tasks\n")
            append("- [x] Parent task\n")
            append("lazy continuation\n")
            append("\n")
            append("  second paragraph\n")
            append("  - [x] Done sub\n")
            append("  - [ ] Open sub\n")
            append("    1. Ordered nested\n")
            append("  ```\n")
            append("  line 1\n")
            append("\n")
            append("  line 2\n")
            append("  ```\n")
            append("- [ ] Sibling task\n")
        }

        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig())
        assertTrue(result.moved)
        val expected = buildString {
            append("## Tasks\n")
            append("- [ ] Sibling task\n")
            append("\n")
            append("### Completed\n")
            append("- [x] Parent task\n")
            append("lazy continuation\n")
            append("\n")
            append("  second paragraph\n")
            append("  - [x] Done sub\n")
            append("  - [ ] Open sub\n")
            append("    1. Ordered nested\n")
            append("  ```\n")
            append("  line 1\n")
            append("\n")
            append("  line 2\n")
            append("  ```\n")
        }
        assertEquals(expected, result.markdown)
    }

    // endregion

    // region PER_HEADING rules

    @Test
    fun `PER_HEADING creates child heading one level deeper and clamps at H6`() {
        val h1 = "# Project\n- [x] Task\n"
        assertEquals(
            "# Project\n\n## Completed\n- [x] Task\n",
            TaskReorganizer.reorganizeAfterToggle(h1, 1, modifyConfig()).markdown
        )

        val h6 = "###### Deep\n- [x] First\n- [ ] Second\n"
        val r1 = TaskReorganizer.reorganizeAfterToggle(h6, 1, modifyConfig())
        assertEquals("###### Deep\n- [ ] Second\n\n###### Completed\n- [x] First\n", r1.markdown)

        val toggledSecond = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 1)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(toggledSecond, 1, modifyConfig())
        assertEquals(
            "###### Deep\n\n###### Completed\n- [x] First\n- [x] Second\n",
            r2.markdown
        )
    }

    @Test
    fun `PER_HEADING handles tasks before the first heading and reuses created section`() {
        val markdown = "- [x] Top A\n- [ ] Top B\n\n# Later\n- [ ] Later task\n"
        val r1 = TaskReorganizer.reorganizeAfterToggle(
            markdown,
            0,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(r1.moved)
        assertEquals(
            "- [ ] Top B\n\n## Completed\n- [x] Top A\n\n# Later\n- [ ] Later task\n",
            r1.markdown
        )

        val toggledB = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 0)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(
            toggledB,
            0,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(r2.moved)
        assertEquals(
            "## Completed\n- [x] Top A\n- [x] Top B\n\n# Later\n- [ ] Later task\n",
            r2.markdown
        )
    }

    @Test
    fun `PER_HEADING recognizes Setext headings, creates ATX section, and reuses Setext Completed`() {
        val createUnderSetext = "Tasks\n=====\n- [x] Done\n- [ ] Open\n"
        assertNoOp(createUnderSetext, 2, modifyConfig())
        assertEquals(
            "Tasks\n=====\n- [ ] Open\n\n## Completed\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(
                createUnderSetext,
                2,
                modifyConfig(titleSource = NoteTitleSource.FIRST_LINE)
            ).markdown
        )

        val reuseSetext = "Tasks\n-----\n- [x] Done\n\nCompleted\n---------\n- [x] Old\n"
        assertEquals(
            "Tasks\n-----\n\nCompleted\n---------\n- [x] Old\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(reuseSetext, 2, modifyConfig()).markdown
        )
    }

    @Test
    fun `PER_HEADING places direct parent content before subheading without stealing grandchild Completed`() {
        val markdown = buildString {
            append("## Parent\n")
            append("- [x] Parent task\n")
            append("\n")
            append("### Child\n")
            append("- [ ] Child task\n")
            append("\n")
            append("#### Completed\n")
            append("- [x] Child done\n")
        }
        val expected = buildString {
            append("## Parent\n")
            append("\n")
            append("### Completed\n")
            append("- [x] Parent task\n")
            append("\n")
            append("### Child\n")
            append("- [ ] Child task\n")
            append("\n")
            append("#### Completed\n")
            append("- [x] Child done\n")
        }
        assertEquals(expected, TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig()).markdown)
    }

    @Test
    fun `PER_HEADING matches deeper immediate subheading level without absorbing subsections`() {
        val withH4AndH6 = buildString {
            append("## Personal\n")
            append("- [x] First task\n")
            append("- [ ] Second task\n")
            append("\n")
            append("#### Sub\n")
            append("- [ ] Open sub task\n")
            append("\n")
            append("###### Profundo\n")
            append("- [ ] Open deep task\n")
        }

        // First move creates `#### Completed` so `#### Sub` and `###### Profundo` are not absorbed.
        val r1 = TaskReorganizer.reorganizeAfterToggle(withH4AndH6, 1, modifyConfig())
        assertTrue(r1.moved)
        val afterFirst = buildString {
            append("## Personal\n")
            append("- [ ] Second task\n")
            append("\n")
            append("#### Completed\n")
            append("- [x] First task\n")
            append("\n")
            append("#### Sub\n")
            append("- [ ] Open sub task\n")
            append("\n")
            append("###### Profundo\n")
            append("- [ ] Open deep task\n")
        }
        assertEquals(afterFirst, r1.markdown)

        // Second move reuses `#### Completed` without creating a duplicate heading.
        val toggledSecond = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 1)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(toggledSecond, 1, modifyConfig())
        assertTrue(r2.moved)
        val afterSecond = buildString {
            append("## Personal\n")
            append("\n")
            append("#### Completed\n")
            append("- [x] First task\n")
            append("- [x] Second task\n")
            append("\n")
            append("#### Sub\n")
            append("- [ ] Open sub task\n")
            append("\n")
            append("###### Profundo\n")
            append("- [ ] Open deep task\n")
        }
        assertEquals(afterSecond, r2.markdown)

        // Unchecking both tasks restores them to `## Personal` and removes the empty `#### Completed`.
        val untickedFirst = MarkdownEditActions.toggleTaskAtLine(r2.markdown, 3)!!
        val r3 = TaskReorganizer.reorganizeAfterToggle(untickedFirst, 3, modifyConfig())
        assertTrue(r3.moved)
        val untickedSecond = MarkdownEditActions.toggleTaskAtLine(r3.markdown, 4)!!
        val r4 = TaskReorganizer.reorganizeAfterToggle(untickedSecond, 4, modifyConfig())
        assertTrue(r4.moved)
        val afterUntickAll = buildString {
            append("## Personal\n")
            append("- [ ] First task\n")
            append("- [ ] Second task\n")
            append("\n")
            append("#### Sub\n")
            append("- [ ] Open sub task\n")
            append("\n")
            append("###### Profundo\n")
            append("- [ ] Open deep task\n")
        }
        assertEquals(afterUntickAll, r4.markdown)

        // Direct jump from `##` to `######` creates and reuses `###### Completed` and removes it on untick.
        val withH6Directly = buildString {
            append("## Personal\n")
            append("- [x] First task\n")
            append("- [ ] Second task\n")
            append("\n")
            append("###### Profundo\n")
            append("- [ ] Open deep task\n")
        }
        val h6First = TaskReorganizer.reorganizeAfterToggle(withH6Directly, 1, modifyConfig())
        assertTrue(h6First.moved)
        assertEquals(
            "## Personal\n- [ ] Second task\n\n###### Completed\n- [x] First task\n\n###### Profundo\n- [ ] Open deep task\n",
            h6First.markdown
        )
        val h6SecondToggle = MarkdownEditActions.toggleTaskAtLine(h6First.markdown, 1)!!
        val h6Second = TaskReorganizer.reorganizeAfterToggle(h6SecondToggle, 1, modifyConfig())
        assertTrue(h6Second.moved)
        assertEquals(
            "## Personal\n\n###### Completed\n- [x] First task\n- [x] Second task\n\n###### Profundo\n- [ ] Open deep task\n",
            h6Second.markdown
        )
        val h6Untick1 = MarkdownEditActions.toggleTaskAtLine(h6Second.markdown, 3)!!
        val h6After1 = TaskReorganizer.reorganizeAfterToggle(h6Untick1, 3, modifyConfig())
        val h6Untick2 = MarkdownEditActions.toggleTaskAtLine(h6After1.markdown, 4)!!
        val h6After2 = TaskReorganizer.reorganizeAfterToggle(h6Untick2, 4, modifyConfig())
        assertTrue(h6After2.moved)
        assertEquals(
            "## Personal\n- [ ] First task\n- [ ] Second task\n\n###### Profundo\n- [ ] Open deep task\n",
            h6After2.markdown
        )
    }

    // endregion

    // region SINGLE_BLOCK rules

    @Test
    fun `SINGLE_BLOCK creates one Completed section before trailing footnotes and reuses it`() {
        val markdown = buildString {
            append("# Work\n")
            append("- [x] Task 1\n")
            append("\n")
            append("# Home\n")
            append("- [ ] Task 2\n")
            append("\n")
            append("[^1]: First footnote\n")
            append("    continued line\n")
            append("[^2]: Second footnote\n")
        }
        val config = modifyConfig(grouping = CompletedTasksGrouping.SINGLE_BLOCK)
        val r1 = TaskReorganizer.reorganizeAfterToggle(markdown, 1, config)
        assertTrue(r1.moved)
        val expected1 = buildString {
            append("# Work\n")
            append("\n")
            append("# Home\n")
            append("- [ ] Task 2\n")
            append("\n")
            append("## Completed\n")
            append("- [x] Task 1\n")
            append("\n")
            append("[^1]: First footnote\n")
            append("    continued line\n")
            append("[^2]: Second footnote\n")
        }
        assertEquals(expected1, r1.markdown)

        val toggled2 = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 3)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(toggled2, 3, config)
        assertTrue(r2.moved)
        val expected2 = buildString {
            append("# Work\n")
            append("\n")
            append("# Home\n")
            append("\n")
            append("## Completed\n")
            append("- [x] Task 1\n")
            append("- [x] Task 2\n")
            append("\n")
            append("[^1]: First footnote\n")
            append("    continued line\n")
            append("[^2]: Second footnote\n")
        }
        assertEquals(expected2, r2.markdown)
    }

    // endregion

    // region Precedence and completed-section semantics

    @Test
    fun `direct child Completed beats immediate sibling Completed`() {
        val markdown = "## Tasks\n- [x] Done\n\n### Completed\n- [x] Child done\n\n## Completed\n- [x] Sibling done\n"
        val expected = "## Tasks\n\n### Completed\n- [x] Child done\n- [x] Done\n\n## Completed\n- [x] Sibling done\n"
        assertEquals(expected, TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig()).markdown)
    }

    @Test
    fun `immediate sibling Completed beats creating a new child, while non-adjacent sibling is ignored`() {
        val immediate = "## Tasks\n- [x] Done\n\n## Completed\n- [x] Old\n"
        assertEquals(
            "## Tasks\n\n## Completed\n- [x] Old\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(immediate, 1, modifyConfig()).markdown
        )

        val nonAdjacent = "## Tasks\n- [x] Done\n\n## Other\n- [ ] Other task\n\n## Completed\n- [x] Old\n"
        assertEquals(
            "## Tasks\n\n### Completed\n- [x] Done\n\n## Other\n- [ ] Other task\n\n## Completed\n- [x] Old\n",
            TaskReorganizer.reorganizeAfterToggle(nonAdjacent, 1, modifyConfig()).markdown
        )
    }

    @Test
    fun `unchecked task already inside Completed counts as inCompletedSection and checking it is a no-op`() {
        val markdown = "## Tasks\n\n### Completed\n- [ ] Unchecked inside completed\n"
        val analysis = TaskReorganizer.analyzeDocument(markdown, modifyConfig())!!
        val task = analysis.tasks.single()
        assertFalse(task.isChecked)
        assertTrue(task.inCompletedSection)

        val checked = MarkdownEditActions.toggleTaskAtLine(markdown, 3)!!
        assertNoOp(checked, 3)
    }

    // endregion

    // region Untick in MODIFY_FILE

    @Test
    fun `untick restores task to parent section and removes empty Completed heading`() {
        val initial = "## Tasks\n- [ ] Open\n- [ ] Target\n"
        val toggledOn = MarkdownEditActions.toggleTaskAtLine(initial, 2)!!
        val moved = TaskReorganizer.reorganizeAfterToggle(toggledOn, 2, modifyConfig())
        assertTrue(moved.moved)
        assertEquals("## Tasks\n- [ ] Open\n\n### Completed\n- [x] Target\n", moved.markdown)

        val toggledOff = MarkdownEditActions.toggleTaskAtLine(moved.markdown, 4)!!
        val restored = TaskReorganizer.reorganizeAfterToggle(toggledOff, 4, modifyConfig())
        assertTrue(restored.moved)
        assertEquals(initial, restored.markdown)
    }

    @Test
    fun `untick keeps non-empty Completed heading when other tasks remain`() {
        val markdown = "## Tasks\n- [ ] Open\n\n### Completed\n- [x] Keep\n- [ ] Restore\n"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 5, modifyConfig())
        assertTrue(result.moved)
        assertEquals(
            "## Tasks\n- [ ] Open\n- [ ] Restore\n\n### Completed\n- [x] Keep\n",
            result.markdown
        )
    }

    @Test
    fun `untick moves task from sibling Completed back to previous section`() {
        val markdown = "## Tasks\n- [ ] Open\n\n## Completed\n- [ ] Restore\n"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 4, modifyConfig())
        assertTrue(result.moved)
        assertEquals("## Tasks\n- [ ] Open\n- [ ] Restore\n", result.markdown)
    }

    @Test
    fun `untick moves task from pre-heading Completed back above following section`() {
        val markdown = "## Completed\n- [ ] Restore\n\n## Other\n- [ ] Stay\n"
        val result = TaskReorganizer.reorganizeAfterToggle(
            markdown,
            1,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(result.moved)
        assertEquals("- [ ] Restore\n\n## Other\n- [ ] Stay\n", result.markdown)
    }

    @Test
    fun `untick in SINGLE_BLOCK returns task to immediately preceding section preserving footnotes`() {
        val markdown = buildString {
            append("## First\n")
            append("- [ ] A\n")
            append("\n")
            append("## Second\n")
            append("- [ ] B\n")
            append("\n")
            append("## Completed\n")
            append("- [ ] Restore\n")
            append("\n")
            append("[^1]: Footnote\n")
        }
        val expected = buildString {
            append("## First\n")
            append("- [ ] A\n")
            append("\n")
            append("## Second\n")
            append("- [ ] B\n")
            append("- [ ] Restore\n")
            append("\n")
            append("[^1]: Footnote\n")
        }
        val result = TaskReorganizer.reorganizeAfterToggle(
            markdown,
            7,
            modifyConfig(grouping = CompletedTasksGrouping.SINGLE_BLOCK)
        )
        assertTrue(result.moved)
        assertEquals(expected, result.markdown)
    }

    @Test
    fun `untick removes both text and underline of empty Setext Completed heading`() {
        val markdown = "Tasks\n=====\n- [ ] Open\n\nCompleted\n---------\n- [ ] Restore\n"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 6, modifyConfig())
        assertTrue(result.moved)
        assertEquals("Tasks\n=====\n- [ ] Open\n- [ ] Restore\n", result.markdown)
    }

    // endregion

    // region Insert order

    @Test
    fun `insertOrder BEGINNING inserts before existing completed tasks and preserves blank line after heading`() {
        val markdown = "## Tasks\n- [x] New\n\n### Completed\n\n- [x] Old\n"
        val result = TaskReorganizer.reorganizeAfterToggle(
            markdown,
            1,
            modifyConfig(insertOrder = CompletedTasksInsertOrder.BEGINNING)
        )
        assertTrue(result.moved)
        assertEquals("## Tasks\n\n### Completed\n\n- [x] New\n- [x] Old\n", result.markdown)
    }

    @Test
    fun `insertOrder BEGINNING keeps an indented completed list as siblings`() {
        val config = modifyConfig(insertOrder = CompletedTasksInsertOrder.BEGINNING)
        val markdown = "## Tasks\n  - [x] New\n    - [x] Sub\n\n### Completed\n\n  - [x] Old\n"
        val result = TaskReorganizer.reorganizeAfterToggle(markdown, 1, config)
        assertTrue(result.moved)
        assertEquals(
            "## Tasks\n\n### Completed\n\n  - [x] New\n    - [x] Sub\n  - [x] Old\n",
            result.markdown
        )
        val oldLine = result.markdown.split('\n').indexOf("  - [x] Old")
        assertTrue(TaskReorganizer.isMovableTask(result.markdown, oldLine, config.titleSource))
    }

    @Test
    fun `insertOrder END appends after existing completed tasks`() {
        val markdown = "## Tasks\n- [x] New\n\n### Completed\n\n- [x] Old\n"
        val result = TaskReorganizer.reorganizeAfterToggle(
            markdown,
            1,
            modifyConfig(insertOrder = CompletedTasksInsertOrder.END)
        )
        assertTrue(result.moved)
        assertEquals("## Tasks\n\n### Completed\n\n- [x] Old\n- [x] New\n", result.markdown)
    }

    // endregion

    // region Heading matching and overrides

    @Test
    fun `matches case-insensitive, whitespace, emphasis, NFD vs NFC, and localized aliases`() {
        val emphasisAndCase = "## Tasks\n- [x] Done\n\n###   **completed**  \n- [x] Old\n"
        assertEquals(
            "## Tasks\n\n###   **completed**  \n- [x] Old\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(emphasisAndCase, 1, modifyConfig()).markdown
        )

        val nfdHeading = "## Tasks\n- [x] Done\n\n### Termin\u0065\u0301\n- [x] Old\n"
        assertEquals(
            "## Tasks\n\n### Termin\u0065\u0301\n- [x] Old\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(
                nfdHeading,
                1,
                modifyConfig(sectionName = "Termin\u00E9")
            ).markdown
        )

        val alias = "## Tasks\n- [x] Done\n\n### Erledigt\n- [x] Old\n"
        assertEquals(
            "## Tasks\n\n### Erledigt\n- [x] Old\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(
                alias,
                1,
                modifyConfig(sectionName = "Completed", localizedAliases = setOf("Completado", "Erledigt"))
            ).markdown
        )

        val createdUsesConfiguredName = "## Tasks\n- [x] Done\n"
        assertEquals(
            "## Tasks\n\n### Finished\n- [x] Done\n",
            TaskReorganizer.reorganizeAfterToggle(
                createdUsesConfiguredName,
                1,
                modifyConfig(sectionName = "Finished", localizedAliases = setOf("Erledigt"))
            ).markdown
        )
    }

    @Test
    fun `applies frontmatter overrides and handles sequential toggles`() {
        val markdown = buildString {
            append("---\n")
            append("markleaf_auto_move_completed: true\n")
            append("markleaf_completed_mode: file\n")
            append("markleaf_completed_heading: \"Done Items\"\n")
            append("---\n")
            append("## Sprint\n")
            append("- [ ] A\n")
            append("- [ ] B\n")
        }
        val globalDisabled = CompletedTasksConfig(enabled = false, mode = CompletedTasksMode.PREVIEW_ONLY)

        val t1 = MarkdownEditActions.toggleTaskAtLine(markdown, 6)!!
        val r1 = TaskReorganizer.reorganizeAfterToggle(t1, 6, globalDisabled)
        assertTrue(r1.moved)
        assertEquals("Done Items", r1.targetSectionHeading)

        val t2 = MarkdownEditActions.toggleTaskAtLine(r1.markdown, 6)!!
        val r2 = TaskReorganizer.reorganizeAfterToggle(t2, 6, globalDisabled)
        assertTrue(r2.moved)
        assertEquals(
            buildString {
                append("---\n")
                append("markleaf_auto_move_completed: true\n")
                append("markleaf_completed_mode: file\n")
                append("markleaf_completed_heading: \"Done Items\"\n")
                append("---\n")
                append("## Sprint\n")
                append("\n")
                append("### Done Items\n")
                append("- [x] A\n")
                append("- [x] B\n")
            },
            r2.markdown
        )

        val forcePreview = "---\nmarkleaf_completed_mode: preview\n---\n## Sprint\n- [x] A\n"
        assertNoOp(forcePreview, 4, modifyConfig())

        val forceOff = "---\nmarkleaf_auto_move_completed: false\n---\n## Sprint\n- [x] A\n"
        assertNoOp(forceOff, 4, modifyConfig())
    }

    // endregion

    // region Regression tests (#262)

    @Test
    fun `normalizes leading indentation when moving into and back out of Completed`() {
        val markdown = buildString {
            append("## Tasks\n")
            append("  - [x] Send\n")
            append("    - [ ] Sub\n")
            append("    continuation\n")
            append("\n")
            append("### Completed\n")
            append("- [x] Old\n")
        }
        val moved = TaskReorganizer.reorganizeAfterToggle(markdown, 1, modifyConfig())
        assertTrue(moved.moved)
        assertEquals(
            buildString {
                append("## Tasks\n")
                append("\n")
                append("### Completed\n")
                append("- [x] Old\n")
                append("- [x] Send\n")
                append("  - [ ] Sub\n")
                append("  continuation\n")
            },
            moved.markdown
        )
        assertEquals(4, moved.newLineIndex)
        assertTrue(TaskReorganizer.isMovableTask(moved.markdown, 4, NoteTitleSource.FIRST_HEADING))

        val unticked = MarkdownEditActions.toggleTaskAtLine(moved.markdown, 4)!!
        val restored = TaskReorganizer.reorganizeAfterToggle(unticked, 4, modifyConfig())
        assertTrue(restored.moved)
        assertEquals(
            buildString {
                append("## Tasks\n")
                append("- [ ] Send\n")
                append("  - [ ] Sub\n")
                append("  continuation\n")
                append("\n")
                append("### Completed\n")
                append("- [x] Old\n")
            },
            restored.markdown
        )

        val indentedInCompleted = "## Tasks\n- [ ] Open\n\n### Completed\n  - [ ] Restore\n"
        val restoredFromIndented = TaskReorganizer.reorganizeAfterToggle(indentedInCompleted, 4, modifyConfig())
        assertTrue(restoredFromIndented.moved)
        assertEquals("## Tasks\n- [ ] Open\n- [ ] Restore\n", restoredFromIndented.markdown)
    }

    @Test
    fun `inserts blank separator when removing a sole task would merge neighboring blocks`() {
        val dashBreak = "## Tasks\n\nPara\n- [x] t\n---\n"
        val rDash = TaskReorganizer.reorganizeAfterToggle(dashBreak, 3, modifyConfig())
        assertTrue(rDash.moved)
        assertEquals("## Tasks\n\nPara\n\n---\n\n### Completed\n- [x] t\n", rDash.markdown)
        assertFalse(hasHeadingNamed(rDash.markdown, "Para"))

        val equalsUnderline = buildString {
            append("## Tasks\n\n")
            append("Para\n")
            append("- [x] t\n")
            append("  ```\n")
            append("  code\n")
            append("  ```\n")
            append("===\n")
        }
        val rEquals = TaskReorganizer.reorganizeAfterToggle(equalsUnderline, 3, modifyConfig())
        assertTrue(rEquals.moved)
        assertEquals(
            buildString {
                append("## Tasks\n\n")
                append("Para\n\n")
                append("===\n\n")
                append("### Completed\n")
                append("- [x] t\n")
                append("  ```\n")
                append("  code\n")
                append("  ```\n")
            },
            rEquals.markdown
        )
        assertFalse(hasHeadingNamed(rEquals.markdown, "Para"))

        val tightList = "## Tasks\n- [ ] a\n- [x] b\n- [ ] c\n"
        val rTight = TaskReorganizer.reorganizeAfterToggle(tightList, 2, modifyConfig())
        assertTrue(rTight.moved)
        assertEquals("## Tasks\n- [ ] a\n- [ ] c\n\n### Completed\n- [x] b\n", rTight.markdown)

        val untickSole = "## Tasks\n\n### Completed\nPara\n- [ ] t\n---\n"
        val rUntick = TaskReorganizer.reorganizeAfterToggle(untickSole, 4, modifyConfig())
        assertTrue(rUntick.moved)
        assertEquals("## Tasks\n- [ ] t\n\n### Completed\nPara\n\n---\n", rUntick.markdown)
        assertFalse(hasHeadingNamed(rUntick.markdown, "Para"))
    }

    @Test
    fun `refuses to create a Completed heading when FIRST_HEADING title would change`() {
        val noHeadings = "Shopping\n\n- [x] Milk\n- [ ] Bread\n"
        assertNoOp(noHeadings, 2, modifyConfig(titleSource = NoteTitleSource.FIRST_HEADING))

        val movedFirstLine = TaskReorganizer.reorganizeAfterToggle(
            noHeadings,
            2,
            modifyConfig(titleSource = NoteTitleSource.FIRST_LINE)
        )
        assertTrue(movedFirstLine.moved)
        assertEquals("Shopping\n\n- [ ] Bread\n\n## Completed\n- [x] Milk\n", movedFirstLine.markdown)

        val movedFileName = TaskReorganizer.reorganizeAfterToggle(
            noHeadings,
            2,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(movedFileName.moved)
        assertEquals("Shopping\n\n- [ ] Bread\n\n## Completed\n- [x] Milk\n", movedFileName.markdown)

        val beforeFirstHeading = "- [x] Early\n- [ ] Open\n\n# Real Title\n"
        assertNoOp(beforeFirstHeading, 0, modifyConfig(titleSource = NoteTitleSource.FIRST_HEADING))

        val movedBeforeHeading = TaskReorganizer.reorganizeAfterToggle(
            beforeFirstHeading,
            0,
            modifyConfig(titleSource = NoteTitleSource.FILE_NAME)
        )
        assertTrue(movedBeforeHeading.moved)
        assertEquals("- [ ] Open\n\n## Completed\n- [x] Early\n\n# Real Title\n", movedBeforeHeading.markdown)
    }

    @Test
    fun `separates moved task from trailing HtmlBlock so CommonMark parses it as a task`() {
        val noBlank = "## Tasks\n- [x] Done\n\n### Completed\n<div>note</div>\n"
        val rNoBlank = TaskReorganizer.reorganizeAfterToggle(noBlank, 1, modifyConfig())
        assertTrue(rNoBlank.moved)
        assertEquals("## Tasks\n\n### Completed\n<div>note</div>\n\n- [x] Done\n", rNoBlank.markdown)
        assertTrue(TaskReorganizer.isMovableTask(rNoBlank.markdown, 5, NoteTitleSource.FIRST_HEADING))

        val trailingBlank = "## Tasks\n- [x] Done\n\n### Completed\n<div>note</div>\n\n"
        val rTrailingBlank = TaskReorganizer.reorganizeAfterToggle(trailingBlank, 1, modifyConfig())
        assertTrue(rTrailingBlank.moved)
        assertEquals("## Tasks\n\n### Completed\n<div>note</div>\n\n- [x] Done\n", rTrailingBlank.markdown)
        assertTrue(TaskReorganizer.isMovableTask(rTrailingBlank.markdown, 5, NoteTitleSource.FIRST_HEADING))

        val beforeNextHeading = "## Tasks\n- [x] Done\n\n### Completed\n<div>note</div>\n\n## Next\n"
        val rNext = TaskReorganizer.reorganizeAfterToggle(beforeNextHeading, 1, modifyConfig())
        assertTrue(rNext.moved)
        assertEquals(
            "## Tasks\n\n### Completed\n<div>note</div>\n\n- [x] Done\n\n## Next\n",
            rNext.markdown
        )
        assertTrue(TaskReorganizer.isMovableTask(rNext.markdown, 5, NoteTitleSource.FIRST_HEADING))

        val untickAfterHtml = "## Tasks\n<div>note</div>\n\n### Completed\n- [ ] Restore\n"
        val rUntick = TaskReorganizer.reorganizeAfterToggle(untickAfterHtml, 4, modifyConfig())
        assertTrue(rUntick.moved)
        assertEquals("## Tasks\n<div>note</div>\n\n- [ ] Restore\n", rUntick.markdown)
        assertTrue(TaskReorganizer.isMovableTask(rUntick.markdown, 3, NoteTitleSource.FIRST_HEADING))
    }

    private fun hasHeadingNamed(markdown: String, title: String): Boolean {
        val doc = CommonMarkPreviewAdapter.parseBlocks(markdown) ?: return false
        var node = doc.firstChild
        while (node != null) {
            if (node is Heading && CommonMarkPreviewAdapter.flatText(node) == title) {
                return true
            }
            node = node.next
        }
        return false
    }

    // endregion
}
