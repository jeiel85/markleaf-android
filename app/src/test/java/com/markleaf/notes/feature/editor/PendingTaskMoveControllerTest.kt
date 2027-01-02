package com.markleaf.notes.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.text.NoteTitleSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PendingTaskMoveControllerTest {

    private class Harness(
        scope: TestScope,
        initialMarkdown: String,
        var config: CompletedTasksConfig = CompletedTasksConfig(
            enabled = true,
            mode = CompletedTasksMode.MODIFY_FILE,
            grouping = CompletedTasksGrouping.PER_HEADING,
            sectionName = "Completed",
            insertOrder = CompletedTasksInsertOrder.END,
            titleSource = NoteTitleSource.FIRST_HEADING
        ),
        var syncParentTasks: Boolean = false,
        var moveCheckedToBottom: Boolean = false
    ) {
        var markdown: String = initialMarkdown
        val history = EditorUndoHistory().apply {
            reset(TextFieldValue(initialMarkdown, TextRange.Zero))
        }
        val commitCount: Int get() = commits.size
        val commits = mutableListOf<String>()
        val announcements = mutableListOf<String>()

        val controller = PendingTaskMoveController(
            scope = scope,
            delayMillis = PendingTaskMoveController.DEFAULT_DELAY_MILLIS,
            readMarkdown = { markdown },
            readConfig = { config },
            readSyncParentTasks = { syncParentTasks },
            readMoveCheckedToBottom = { moveCheckedToBottom },
            commitText = { next ->
                history.beginNewStep()
                markdown = next
                commits += next
                history.record(TextFieldValue(next, TextRange.Zero))
            },
            onTaskMoved = { announcements += it }
        )
    }

    @Test
    fun `tapping a movable task twice within 1s cancels without modifying text`() = runTest {
        val original = """
            ## Work
            - [ ] First
            - [ ] Second
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(1)
        assertEquals(setOf(1), h.controller.pendingLines)
        assertEquals(0, h.commitCount)
        assertEquals(original, h.markdown)

        advanceTimeBy(500L)
        runCurrent()
        assertEquals(setOf(1), h.controller.pendingLines)
        assertEquals(0, h.commitCount)

        // Second tap cancels before the window expires.
        h.controller.onToggleTask(1)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertFalse(h.controller.hasPending)

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(0, h.commitCount)
        assertEquals(original, h.markdown)
        assertTrue(h.announcements.isEmpty())
    }

    @Test
    fun `movable task commits toggle and move in a single Undo step after 1s`() = runTest {
        val original = """
            ## Work
            - [ ] First
            - [ ] Second
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(1)
        assertEquals(setOf(1), h.controller.pendingLines)

        advanceTimeBy(999L)
        runCurrent()
        assertEquals(0, h.commitCount)

        advanceTimeBy(1L)
        runCurrent()
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertEquals(listOf("Completed"), h.announcements)

        val expected = """
            ## Work
            - [ ] Second

            ### Completed
            - [x] First
        """.trimIndent()
        assertEquals(expected, h.markdown)

        // Single Undo step restores both the move and the checkbox state.
        val undone = h.history.undo()
        assertEquals(original, undone?.text)
        assertFalse(h.history.canUndo)
    }

    @Test
    fun `multiple rapid taps commit in FIFO order even as MODIFY_FILE shifts lines`() = runTest {
        val original = """
            ## Work
            - [ ] First
            - [ ] Second
            - [ ] Third
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(1)
        advanceTimeBy(300L)
        runCurrent()
        h.controller.onToggleTask(2)
        assertEquals(setOf(1, 2), h.controller.pendingLines)

        // At t = 1000ms First commits and shifts Second from line 2 to line 1.
        advanceTimeBy(700L)
        runCurrent()
        assertEquals(1, h.commitCount)
        assertEquals(setOf(1), h.controller.pendingLines)
        assertEquals(
            """
                ## Work
                - [ ] Second
                - [ ] Third

                ### Completed
                - [x] First
            """.trimIndent(),
            h.markdown
        )

        // At t = 1300ms Second commits into the same Completed section after First.
        advanceTimeBy(300L)
        runCurrent()
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(2, h.commitCount)
        assertEquals(listOf("Completed", "Completed"), h.announcements)
        assertEquals(
            """
                ## Work
                - [ ] Third

                ### Completed
                - [x] First
                - [x] Second
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `duplicate task lines remap accurately when an earlier task moves`() = runTest {
        val original = """
            ## Work
            - [ ] Alpha
            - [ ] Buy milk
            - [ ] Buy milk
        """.trimIndent()
        val h = Harness(this, original)

        // Queue Alpha (line 1) and the SECOND "Buy milk" (line 3).
        h.controller.onToggleTask(1)
        advanceTimeBy(200L)
        runCurrent()
        h.controller.onToggleTask(3)
        assertEquals(setOf(1, 3), h.controller.pendingLines)

        // Alpha commits; second "Buy milk" shifts from line 3 to line 2.
        advanceTimeBy(800L)
        runCurrent()
        assertEquals(setOf(2), h.controller.pendingLines)

        advanceTimeBy(200L)
        runCurrent()
        assertEquals(
            """
                ## Work
                - [ ] Buy milk

                ### Completed
                - [x] Alpha
                - [x] Buy milk
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `flushAll immediately commits all queued tasks in FIFO order`() = runTest {
        val original = """
            ## Work
            - [ ] One
            - [ ] Two
            - [ ] Three
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(1)
        h.controller.onToggleTask(2)
        assertEquals(setOf(1, 2), h.controller.pendingLines)

        val flushed = h.controller.flushAll()
        assertTrue(flushed)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertFalse(h.controller.hasPending)
        assertEquals(
            """
                ## Work
                - [ ] Three

                ### Completed
                - [x] One
                - [x] Two
            """.trimIndent(),
            h.markdown
        )

        // Advancing time later does not double-commit anything.
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(2, h.commitCount)
    }

    @Test
    fun `unchecking a task in Completed executes immediately without waiting 1s`() = runTest {
        val original = """
            ## Work
            - [ ] Open

            ### Completed
            - [x] Done
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(4)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertTrue(h.announcements.isEmpty())
        assertEquals(
            """
                ## Work
                - [ ] Open
                - [ ] Done
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `preview only mode delays 1s, toggles checkbox without reordering file, and announces section`() = runTest {
        val original = """
            ## Work
            - [ ] First
            - [ ] Second
        """.trimIndent()
        val h = Harness(
            this,
            original,
            config = CompletedTasksConfig(
                enabled = true,
                mode = CompletedTasksMode.PREVIEW_ONLY,
                sectionName = "Completed"
            ),
            moveCheckedToBottom = true
        )

        h.controller.onToggleTask(1)
        assertEquals(setOf(1), h.controller.pendingLines)
        assertEquals(0, h.commitCount)

        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertEquals(listOf("Completed"), h.announcements)
        // File order stays untouched even when moveCheckedToBottom is enabled.
        assertEquals(
            """
                ## Work
                - [x] First
                - [ ] Second
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `syncParentTasks completing a top-level parent delays 1s, supports cancel, and moves in one step`() = runTest {
        val original = """
            ## Work
            - [ ] Parent
              - [x] Sub 1
              - [ ] Sub 2
            - [ ] Other
        """.trimIndent()
        val h = Harness(
            this,
            original,
            syncParentTasks = true,
            moveCheckedToBottom = true
        )

        // Checking the last open subtask will complete movable top-level Parent,
        // so it enters the 1 s cancellation window first.
        h.controller.onToggleTask(3)
        assertEquals(setOf(3), h.controller.pendingLines)
        assertEquals(0, h.commitCount)
        assertEquals(original, h.markdown)

        // A second tap within 1 s cancels cleanly without modifying the note.
        advanceTimeBy(400L)
        runCurrent()
        h.controller.onToggleTask(3)
        assertTrue(h.controller.pendingLines.isEmpty())
        advanceTimeBy(1_500L)
        runCurrent()
        assertEquals(0, h.commitCount)
        assertEquals(original, h.markdown)

        // Tapping again and letting the 1 s window complete moves the whole block.
        h.controller.onToggleTask(3)
        assertEquals(setOf(3), h.controller.pendingLines)
        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertEquals(listOf("Completed"), h.announcements)
        assertEquals(
            """
                ## Work
                - [ ] Other

                ### Completed
                - [x] Parent
                  - [x] Sub 1
                  - [x] Sub 2
            """.trimIndent(),
            h.markdown
        )

        // One Undo step reverts subtask tick, parent sync, and block move.
        assertEquals(original, h.history.undo()?.text)
    }

    @Test
    fun `syncParentTasks executes immediately when checking a subtask that leaves parent open`() = runTest {
        val original = """
            ## Work
            - [ ] Parent
              - [ ] Sub 1
              - [ ] Sub 2
        """.trimIndent()
        val h = Harness(
            this,
            original,
            syncParentTasks = true
        )

        h.controller.onToggleTask(2)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertTrue(h.announcements.isEmpty())
        assertEquals(
            """
                ## Work
                - [ ] Parent
                  - [x] Sub 1
                  - [ ] Sub 2
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `disabled feature delegates immediately to PreviewTaskToggle without delay`() = runTest {
        val original = """
            ## Work
            - [ ] First
            - [ ] Second
        """.trimIndent()
        val h = Harness(
            this,
            original,
            config = CompletedTasksConfig(enabled = false),
            moveCheckedToBottom = true
        )

        h.controller.onToggleTask(1)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertTrue(h.announcements.isEmpty())
        assertEquals(
            """
                ## Work
                - [ ] Second
                - [x] First
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `headingless note protected by FIRST_HEADING title guard toggles immediately without moving`() = runTest {
        val original = """
            Shopping

            - [ ] Milk
        """.trimIndent()
        val h = Harness(
            this,
            original,
            config = CompletedTasksConfig(
                enabled = true,
                mode = CompletedTasksMode.MODIFY_FILE,
                titleSource = NoteTitleSource.FIRST_HEADING
            )
        )

        h.controller.onToggleTask(2)
        assertTrue(h.controller.pendingLines.isEmpty())
        assertEquals(1, h.commitCount)
        assertTrue(h.announcements.isEmpty())
        assertEquals(
            """
                Shopping

                - [x] Milk
            """.trimIndent(),
            h.markdown
        )
    }

    @Test
    fun `cancelAll clears pending entries without changing markdown`() = runTest {
        val original = """
            ## Work
            - [ ] First
        """.trimIndent()
        val h = Harness(this, original)

        h.controller.onToggleTask(1)
        assertEquals(setOf(1), h.controller.pendingLines)

        h.controller.cancelAll()
        assertTrue(h.controller.pendingLines.isEmpty())

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(0, h.commitCount)
        assertEquals(original, h.markdown)
    }

    @Test
    fun `a subtask tapped while its parent is pending is still checked after the parent commits`() = runTest {
        val original = """
            ## Work
              - [ ] Parent
                - [ ] Sub
              - [ ] Other
        """.trimIndent()
        for (mode in CompletedTasksMode.entries) {
            val h = Harness(this, original, syncParentTasks = true)
            h.config = h.config.copy(mode = mode)

            h.controller.onToggleTask(1)
            advanceTimeBy(300L)
            runCurrent()
            h.controller.onToggleTask(2)
            assertEquals(setOf(1, 2), h.controller.pendingLines)

            advanceTimeBy(2_000L)
            runCurrent()
            assertTrue(h.controller.pendingLines.isEmpty())
            assertTrue("$mode:\n${h.markdown}", h.markdown.contains("- [x] Parent"))
            assertTrue("$mode:\n${h.markdown}", h.markdown.contains("- [x] Sub"))
        }
    }
}
