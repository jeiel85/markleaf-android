package com.markleaf.notes.core.markdown.preview

import com.markleaf.notes.core.markdown.CommonMarkPreviewAdapter
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.markdown.PreviewLineType
import com.markleaf.notes.core.markdown.SimpleMarkdownPreview
import com.markleaf.notes.core.text.NoteTitleSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewCompletedTasksTransformerTest {

    private val previewOnlyConfig = CompletedTasksConfig(
        enabled = true,
        mode = CompletedTasksMode.PREVIEW_ONLY,
        grouping = CompletedTasksGrouping.PER_HEADING,
        sectionName = "Completed",
        insertOrder = CompletedTasksInsertOrder.END,
        collapseInPreview = true,
        titleSource = NoteTitleSource.FIRST_HEADING
    )

    private fun transform(
        markdown: String,
        config: CompletedTasksConfig = previewOnlyConfig
    ) = PreviewCompletedTasksTransformer.transform(
        markdown = markdown,
        parsedLines = SimpleMarkdownPreview.parse(markdown),
        config = config
    )

    @Test
    fun `disabled config returns parsed lines unchanged`() {
        val md = """
            # Note

            ## Work
            - [x] Done task
            - [ ] Open task
        """.trimIndent()
        val parsed = SimpleMarkdownPreview.parse(md)
        val result = PreviewCompletedTasksTransformer.transform(
            markdown = md,
            parsedLines = parsed,
            config = previewOnlyConfig.copy(enabled = false)
        )
        assertEquals(parsed, result)
    }

    @Test
    fun `preview only groups checked tasks into a virtual collapsible section and preserves sourceLine`() {
        val md = """
            # Project

            ## Work
            - [x] Ship release
            - [ ] Write docs
            - [x] Tag build

            ## Personal
            - [ ] Buy groceries
        """.trimIndent()

        val result = transform(md)

        // Default collapsed: completed tasks are hidden, summary shows count 2.
        val visibleCollapsed = visiblePreviewLines(result, toggledSectionIds = emptySet())
        assertEquals(
            listOf("Project", "Work", "Write docs", "Completed", "Personal", "Buy groceries"),
            visibleCollapsed.map { it.text }
        )

        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals("Completed", summary.text)
        assertEquals(2, summary.completedTaskCount)
        assertTrue(summary.isCompletedSection)
        assertNull(summary.extra)
        assertNotNull(summary.collapsibleId)

        // Expanding reveals the grouped tasks with their exact original sourceLine values.
        val visibleExpanded = visiblePreviewLines(result, toggledSectionIds = setOf(summary.collapsibleId!!))
        assertEquals(
            listOf(
                "Project",
                "Work",
                "Write docs",
                "Completed",
                "Ship release",
                "Tag build",
                "Personal",
                "Buy groceries"
            ),
            visibleExpanded.map { it.text }
        )
        val ship = visibleExpanded.first { it.text == "Ship release" }
        val write = visibleExpanded.first { it.text == "Write docs" }
        val tag = visibleExpanded.first { it.text == "Tag build" }
        assertEquals(3, ship.sourceLine)
        assertEquals(3, ship.startLine)
        assertEquals(4, write.sourceLine)
        assertEquals(5, tag.sourceLine)
        assertEquals(5, tag.startLine)
    }

    @Test
    fun `preview only reuses existing Completed section without creating duplicates`() {
        val md = """
            ## Work
            - [x] Newly finished
            - [ ] Still open

            ### Completed
            - [x] Already finished
        """.trimIndent()

        val resultEnd = transform(md, previewOnlyConfig.copy(insertOrder = CompletedTasksInsertOrder.END))
        val summariesEnd = resultEnd.filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(1, summariesEnd.size)
        assertEquals(2, summariesEnd.single().completedTaskCount)

        val expandedEnd = visiblePreviewLines(resultEnd, setOf(summariesEnd.single().collapsibleId!!))
        assertEquals(
            listOf("Work", "Still open", "Completed", "Already finished", "Newly finished"),
            expandedEnd.map { it.text }
        )
        assertEquals(1, expandedEnd.first { it.text == "Newly finished" }.sourceLine)
        assertEquals(5, expandedEnd.first { it.text == "Already finished" }.sourceLine)

        val resultBeginning = transform(
            md,
            previewOnlyConfig.copy(insertOrder = CompletedTasksInsertOrder.BEGINNING)
        )
        val summaryBeg = resultBeginning.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        val expandedBeg = visiblePreviewLines(resultBeginning, setOf(summaryBeg.collapsibleId!!))
        assertEquals(
            listOf("Work", "Still open", "Completed", "Newly finished", "Already finished"),
            expandedBeg.map { it.text }
        )
    }

    @Test
    fun `unchecking a task in preview only restores its original position and drops empty virtual section`() {
        val checkedMd = """
            ## Work
            - [x] First
            - [ ] Second
        """.trimIndent()
        val uncheckedMd = """
            ## Work
            - [ ] First
            - [ ] Second
        """.trimIndent()

        val checkedResult = transform(checkedMd)
        assertEquals(1, checkedResult.count { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY })

        val uncheckedResult = transform(uncheckedMd)
        assertEquals(0, uncheckedResult.count { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY })
        assertEquals(listOf("Work", "First", "Second"), uncheckedResult.map { it.text })
        assertEquals(1, uncheckedResult.first { it.text == "First" }.sourceLine)
        assertEquals(2, uncheckedResult.first { it.text == "Second" }.sourceLine)
    }

    @Test
    fun `parent task moves with its subtasks and continuation blocks while counting only top-level tasks`() {
        val md = """
            ## Work
            - [x] Parent task
              - [x] Subtask done
              - [ ] Subtask open

              Continuation paragraph
            - [ ] Remaining task
        """.trimIndent()

        val result = transform(md)
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(1, summary.completedTaskCount)

        // When collapsed, parent, subtasks, and continuation paragraph are all hidden.
        val collapsed = visiblePreviewLines(result, emptySet())
        assertEquals(listOf("Work", "Remaining task", "Completed"), collapsed.map { it.text })

        // When expanded, parent + children keep their original sourceLines and depths.
        val expanded = visiblePreviewLines(result, setOf(summary.collapsibleId!!))
        assertEquals(
            listOf("Work", "Remaining task", "Completed", "Parent task", "Subtask done", "Subtask open", "Continuation paragraph"),
            expanded.map { it.text }
        )
        assertEquals(1, expanded.first { it.text == "Parent task" }.sourceLine)
        assertEquals(2, expanded.first { it.text == "Subtask done" }.sourceLine)
        assertEquals(3, expanded.first { it.text == "Subtask open" }.sourceLine)
        assertEquals(1, expanded.first { it.text == "Subtask done" }.depth)
        assertEquals(1, expanded.first { it.text == "Continuation paragraph" }.depth)
    }

    @Test
    fun `collapseInPreview false sets OPEN_MARKER so completed tasks start expanded`() {
        val md = """
            ## Work
            - [x] Done task
            - [ ] Open task
        """.trimIndent()

        val result = transform(md, previewOnlyConfig.copy(collapseInPreview = false))
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(CommonMarkPreviewAdapter.OPEN_MARKER, summary.extra)

        val visibleDefault = visiblePreviewLines(result, emptySet())
        assertEquals(listOf("Work", "Open task", "Completed", "Done task"), visibleDefault.map { it.text })

        // Toggling closes it.
        val visibleToggled = visiblePreviewLines(result, setOf(summary.collapsibleId!!))
        assertEquals(listOf("Work", "Open task", "Completed"), visibleToggled.map { it.text })
    }

    @Test
    fun `single block places virtual Completed section before trailing footnote definitions`() {
        val md = """
            ## Work
            - [x] Task A[^1]
            - [ ] Task B

            ## Personal
            - [x] Task C

            [^1]: Footnote text
        """.trimIndent()

        val result = transform(
            md,
            previewOnlyConfig.copy(grouping = CompletedTasksGrouping.SINGLE_BLOCK)
        )
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(2, summary.completedTaskCount)

        // Footnote definition remains visible at the bottom outside the collapsed section.
        val collapsed = visiblePreviewLines(result, emptySet())
        assertEquals(
            listOf("Work", "Task B", "Personal", "Completed", "Footnote text"),
            collapsed.map { it.text }
        )
        assertEquals(PreviewLineType.FOOTNOTE_DEF, collapsed.last().type)
        assertTrue(collapsed.last().collapsibleIds.isEmpty())
    }

    @Test
    fun `single block reusing an earlier Completed heading keeps tasks from later headings inside it`() {
        val md = """
            ## Completed
            - [x] Earlier done

            ## Later
            - [x] Later done
            - [ ] Later open
        """.trimIndent()

        val result = transform(
            md,
            previewOnlyConfig.copy(grouping = CompletedTasksGrouping.SINGLE_BLOCK)
        )
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(2, summary.completedTaskCount)

        val collapsed = visiblePreviewLines(result, emptySet())
        assertEquals(listOf("Completed", "Later", "Later open"), collapsed.map { it.text })

        val expanded = visiblePreviewLines(result, setOf(summary.collapsibleId!!))
        assertEquals(
            listOf("Completed", "Earlier done", "Later done", "Later", "Later open"),
            expanded.map { it.text }
        )
        assertEquals(4, expanded.first { it.text == "Later done" }.sourceLine)
    }

    @Test
    fun `collapsibleId does not collide with existing details blocks`() {
        val md = """
            <details>
            <summary>Extra info</summary>

            Hidden note
            </details>

            ## Work
            - [x] Done task
            - [ ] Open task
        """.trimIndent()

        val result = transform(md)
        val summaries = result.filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(2, summaries.size)
        val ids = summaries.map { it.collapsibleId!! }
        assertEquals(2, ids.toSet().size)

        val detailsId = summaries.first { it.text == "Extra info" }.collapsibleId!!
        val completedId = summaries.first { it.text == "Completed" }.collapsibleId!!

        // Expanding only Completed keeps details collapsed.
        val onlyCompletedOpen = visiblePreviewLines(result, setOf(completedId))
        assertTrue(onlyCompletedOpen.any { it.text == "Done task" })
        assertFalse(onlyCompletedOpen.any { it.text == "Hidden note" })

        // Expanding only details keeps Completed collapsed.
        val onlyDetailsOpen = visiblePreviewLines(result, setOf(detailsId))
        assertTrue(onlyDetailsOpen.any { it.text == "Hidden note" })
        assertFalse(onlyDetailsOpen.any { it.text == "Done task" })
    }

    @Test
    fun `extractHeadings excludes Completed sections and empty Completed headings`() {
        val md = """
            # Title

            ## Work
            - [x] Done task

            ## Empty Section

            ### Completed

            ## Next
            - [ ] Open
        """.trimIndent()

        val result = transform(md)
        val toc = extractHeadings(result)
        assertEquals(listOf("Title", "Work", "Empty Section", "Next"), toc.map { it.text })
    }

    @Test
    fun `findInPreview finds matches inside collapsed Completed section and expandSectionsFor opens it`() {
        val md = """
            ## Work
            - [x] Secret keyword task
            - [ ] Open task
        """.trimIndent()

        val result = transform(md)
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }

        // Synthetic count "(1)" is not part of previewFindParts.
        assertEquals(listOf("Completed"), previewFindParts(summary))
        assertTrue(findInPreview(result, "(1)").isEmpty())

        // Match inside collapsed Completed section is found and expandable.
        val matches = findInPreview(result, "Secret")
        assertEquals(1, matches.size)
        val matchLineIndex = matches.single().lineIndex

        val expandedToggles = expandSectionsFor(result, emptySet(), matchLineIndex)
        assertEquals(setOf(summary.collapsibleId!!), expandedToggles)
        val visibleAfterExpand = visiblePreviewLines(result, expandedToggles)
        assertTrue(visibleAfterExpand.any { it.text == "Secret keyword task" })
    }

    @Test
    fun `modify file mode wraps existing Completed section without reordering rows`() {
        val md = """
            ## Work
            - [ ] Open task

            ### Completed
            - [x] Done one
            - [ ] Unchecked inside completed
        """.trimIndent()

        val result = transform(
            md,
            previewOnlyConfig.copy(mode = CompletedTasksMode.MODIFY_FILE)
        )
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        // Both tasks inside Completed count toward the top-level count.
        assertEquals(2, summary.completedTaskCount)
        assertTrue(summary.isCompletedSection)

        val collapsed = visiblePreviewLines(result, emptySet())
        assertEquals(listOf("Work", "Open task", "Completed"), collapsed.map { it.text })
    }

    @Test
    fun `frontmatter overrides enable grouping and customize heading name in preview`() {
        val md = """
            ---
            markleaf_auto_move_completed: true
            markleaf_completed_heading: Finished
            markleaf_completed_mode: preview
            ---

            ## Work
            - [x] Done task
            - [ ] Open task
        """.trimIndent()

        val result = transform(md, previewOnlyConfig.copy(enabled = false))
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals("Finished", summary.text)
        assertEquals(1, summary.completedTaskCount)
    }

    @Test
    fun `non-movable tasks stay in place in preview only`() {
        val md = """
            ## Work
            1. [x] Ordered task
            > - [x] Quoted task
            - Plain bullet
              - [x] Nested under bullet
        """.trimIndent()

        val result = transform(md)
        assertEquals(0, result.count { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY })
    }

    @Test
    fun `preview only moves and collapses indented headings inside a task subtree`() {
        val md = """
            ## Work
            - [x] Parent task

              ### Inside heading

              Inside paragraph
            - [ ] Remaining task
        """.trimIndent()

        val result = transform(md)
        val summary = result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(1, summary.completedTaskCount)

        val collapsed = visiblePreviewLines(result, emptySet())
        assertEquals(listOf("Work", "Remaining task", "Completed"), collapsed.map { it.text })

        val expanded = visiblePreviewLines(result, setOf(summary.collapsibleId!!))
        assertEquals(
            listOf("Work", "Remaining task", "Completed", "Parent task", "Inside heading", "Inside paragraph"),
            expanded.map { it.text }
        )
        assertEquals(1, expanded.first { it.text == "Parent task" }.sourceLine)
        assertEquals(3, expanded.first { it.text == "Inside heading" }.sourceLine)
        assertEquals(5, expanded.first { it.text == "Inside paragraph" }.startLine)
    }

    @Test
    fun `heading anchor links resolve collapsed and empty Completed sections in order`() {
        val md = """
            Jump to [first](#completed) or [second](#completed-1).

            ## Work

            ### Completed
            - [x] Done task

            ## Other

            ### Completed
        """.trimIndent()

        val result = transform(md)
        val firstCompletedIdx = result.indexOfFirst {
            it.type == PreviewLineType.COLLAPSIBLE_SUMMARY && it.isCompletedSection
        }
        val secondCompletedIdx = result.indexOfFirst {
            it.type != PreviewLineType.COLLAPSIBLE_SUMMARY && it.isCompletedSection
        }
        assertTrue(firstCompletedIdx >= 0)
        assertTrue(secondCompletedIdx >= 0)

        assertEquals(firstCompletedIdx, findHeadingAnchorIndex(result, "completed"))
        assertEquals(secondCompletedIdx, findHeadingAnchorIndex(result, "completed-1"))
        val jump = resolveCollapsedJump(result, emptySet(), firstCompletedIdx)
        assertNotNull(jump)
        assertTrue(jump!!.visibleIndex >= 0)
        assertEquals(setOf(result[firstCompletedIdx].collapsibleId!!), jump.idsToToggle)
    }

    @Test
    fun `modify file deeper Completed heading does not absorb or count following subsections`() {
        val modifyConfig = previewOnlyConfig.copy(mode = CompletedTasksMode.MODIFY_FILE)

        val h4Md = """
            ## Personal
            - [ ] Second task

            #### Completed
            - [x] First task

            #### Sub
            - [ ] Open sub task

            ###### Profundo
            - [ ] Open deep task
        """.trimIndent()
        val h4Result = transform(h4Md, modifyConfig)
        val h4Summary = h4Result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(1, h4Summary.completedTaskCount)
        assertEquals(
            listOf("Personal", "Second task", "Completed", "Sub", "Open sub task", "Profundo", "Open deep task"),
            visiblePreviewLines(h4Result, emptySet()).map { it.text }
        )
        assertEquals(
            listOf("Personal", "Second task", "Completed", "First task", "Sub", "Open sub task", "Profundo", "Open deep task"),
            visiblePreviewLines(h4Result, setOf(h4Summary.collapsibleId!!)).map { it.text }
        )

        val h6Md = """
            ## Personal
            - [ ] Second task

            ###### Completed
            - [x] First task

            ###### Profundo
            - [ ] Open deep task
        """.trimIndent()
        val h6Result = transform(h6Md, modifyConfig)
        val h6Summary = h6Result.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(1, h6Summary.completedTaskCount)
        assertEquals(
            listOf("Personal", "Second task", "Completed", "Profundo", "Open deep task"),
            visiblePreviewLines(h6Result, emptySet()).map { it.text }
        )
        assertEquals(
            listOf("Personal", "Second task", "Completed", "First task", "Profundo", "Open deep task"),
            visiblePreviewLines(h6Result, setOf(h6Summary.collapsibleId!!)).map { it.text }
        )
    }

    @Test
    fun `completed collapsibleIds stay stable when another section gains a Completed block`() {
        // PREVIEW_ONLY: A has a virtual Completed section, then B gains one too.
        val previewBefore = """
            ## A
            - [x] Done A
            - [ ] Open A

            ## B
            - [ ] Open B
        """.trimIndent()
        val previewAfter = """
            ## A
            - [x] Done A
            - [ ] Open A

            ## B
            - [x] Open B
        """.trimIndent()
        val previewBeforeLines = transform(previewBefore, previewOnlyConfig)
        val idABefore = previewBeforeLines.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }.collapsibleId!!
        val previewAfterLines = transform(previewAfter, previewOnlyConfig)
        val previewAfterSummaries = previewAfterLines.filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(2, previewAfterSummaries.size)
        assertEquals(idABefore, previewAfterSummaries[0].collapsibleId)
        assertTrue(previewAfterSummaries[1].collapsibleId != idABefore)

        // Keeping only idABefore toggled leaves A expanded and B collapsed.
        val previewVisible = visiblePreviewLines(previewAfterLines, setOf(idABefore)).map { it.text }
        assertTrue("Done A" in previewVisible)
        assertFalse("Open B" in previewVisible)

        // MODIFY_FILE: B has an existing Completed section, then A gains one above it (shifting line numbers).
        val modifyConfig = previewOnlyConfig.copy(mode = CompletedTasksMode.MODIFY_FILE)
        val modifyBefore = """
            ## A
            - [ ] Open A

            ## B

            ### Completed
            - [x] Done B
        """.trimIndent()
        val modifyAfter = """
            ## A

            ### Completed
            - [x] Open A

            ## B

            ### Completed
            - [x] Done B
        """.trimIndent()
        val modifyBeforeLines = transform(modifyBefore, modifyConfig)
        val idBBefore = modifyBeforeLines.single { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }.collapsibleId!!
        val modifyAfterLines = transform(modifyAfter, modifyConfig)
        val modifyAfterSummaries = modifyAfterLines.filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
        assertEquals(2, modifyAfterSummaries.size)
        assertEquals(idBBefore, modifyAfterSummaries[1].collapsibleId)
        assertTrue(modifyAfterSummaries[0].collapsibleId != idBBefore)

        val modifyVisible = visiblePreviewLines(modifyAfterLines, setOf(idBBefore)).map { it.text }
        assertTrue("Done B" in modifyVisible)
        assertFalse("Open A" in modifyVisible)
    }

    @Test
    fun `a completed link prefers a written heading over a preview-only section`() {
        val md = """
            ## A
            - [x] Done A

            ## B

            ### Completed
            - [x] Done B
        """.trimIndent()
        val result = transform(md)
        val written = result.indexOfFirst { it.isCompletedSection && it.sourceLine != null }
        assertEquals(written, findHeadingAnchorIndex(result, "completed"))

        val onlySynthetic = transform("## A\n- [x] Done A")
        assertEquals(
            onlySynthetic.indexOfFirst { it.isCompletedSection },
            findHeadingAnchorIndex(onlySynthetic, "completed")
        )
    }
}
