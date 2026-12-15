package com.markleaf.notes.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #727: a parent task follows its sub-tasks when the preview toggles one. */
class PreviewTaskToggleTest {

    private fun tap(markdown: String, line: Int, move: Boolean = false): String? =
        PreviewTaskToggle.toggle(markdown, line, syncParentTasks = true, moveCheckedToBottom = move)

    @Test
    fun checkingTheLastOpenSubTaskChecksTheParent() {
        val markdown = """
            - [ ] text
                - [x] sub from text
                - [ ] another sub
        """.trimIndent()

        assertEquals(
            """
                - [x] text
                    - [x] sub from text
                    - [x] another sub
            """.trimIndent(),
            tap(markdown, 2)
        )
    }

    @Test
    fun checkingOneOfSeveralOpenSubTasksLeavesTheParentOpen() {
        val markdown = """
            - [ ] text
                - [ ] sub from text
                - [ ] another sub
        """.trimIndent()

        assertEquals(
            """
                - [ ] text
                    - [x] sub from text
                    - [ ] another sub
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun uncheckingASubTaskUnchecksTheParent() {
        val markdown = """
            - [x] text
                - [x] sub from text
                - [x] another sub
        """.trimIndent()

        assertEquals(
            """
                - [ ] text
                    - [ ] sub from text
                    - [x] another sub
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun theOptionOffChangesOnlyTheTappedLine() {
        val markdown = """
            - [ ] text
                - [x] sub from text
                - [ ] another sub
        """.trimIndent()

        assertEquals(
            """
                - [ ] text
                    - [x] sub from text
                    - [x] another sub
            """.trimIndent(),
            PreviewTaskToggle.toggle(markdown, 2, syncParentTasks = false, moveCheckedToBottom = false)
        )
    }

    @Test
    fun tappingTheParentChangesOnlyTheParent() {
        // Checking a parent does not check its sub-tasks: that was not asked for,
        // and it would rewrite lines the user may not have meant to finish.
        val markdown = """
            - [ ] text
                - [ ] sub
        """.trimIndent()

        assertEquals(
            """
                - [x] text
                    - [ ] sub
            """.trimIndent(),
            tap(markdown, 0)
        )
    }

    @Test
    fun completionClimbsThroughEveryTaskLevel() {
        val markdown = """
            - [ ] project
              - [x] done part
              - [ ] open part
                - [ ] last step
        """.trimIndent()

        assertEquals(
            """
                - [x] project
                  - [x] done part
                  - [x] open part
                    - [x] last step
            """.trimIndent(),
            tap(markdown, 3)
        )
    }

    @Test
    fun theClimbStopsAtAParentThatStaysTheSame() {
        val markdown = """
            - [ ] project
              - [ ] other part
              - [ ] part
                - [ ] step
        """.trimIndent()

        // "part" completes, "project" still has "other part" open.
        assertEquals(
            """
                - [ ] project
                  - [ ] other part
                  - [x] part
                    - [x] step
            """.trimIndent(),
            tap(markdown, 3)
        )
    }

    @Test
    fun aPlainBulletParentIsLeftAlone() {
        val markdown = """
            - outer
              - [ ] only task
        """.trimIndent()

        assertEquals(
            """
                - outer
                  - [x] only task
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun plainBulletChildrenDoNotCountAgainstTheParent() {
        val markdown = """
            - [ ] trip
              - a note about it
              - [ ] book train
        """.trimIndent()

        assertEquals(
            """
                - [x] trip
                  - a note about it
                  - [x] book train
            """.trimIndent(),
            tap(markdown, 2)
        )
    }

    @Test
    fun deeperSubTasksDoNotCountForTheGrandparentDirectly() {
        // Only the tasks directly under a parent decide it: "b" is open, so
        // "top" stays open even though the tapped grandchild is checked.
        val markdown = """
            - [ ] top
              - [ ] b
                - [ ] c
                - [ ] d
        """.trimIndent()

        assertEquals(
            """
                - [ ] top
                  - [ ] b
                    - [x] c
                    - [ ] d
            """.trimIndent(),
            tap(markdown, 2)
        )
    }

    @Test
    fun orderedListsAndQuotesWork() {
        val markdown = """
            > 1. [ ] release
            >    1. [ ] tag
        """.trimIndent()

        assertEquals(
            """
                > 1. [x] release
                >    1. [x] tag
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun aTaskInsideACodeBlockIsNeverAParent() {
        val markdown = """
            ```
            - [ ] not a task
            ```
            - [ ] real
        """.trimIndent()

        assertEquals(
            """
                ```
                - [ ] not a task
                ```
                - [x] real
            """.trimIndent(),
            tap(markdown, 3)
        )
    }

    @Test
    fun onlyTheTaskBoxesChange() {
        // The note is mirrored to a file: Windows line endings and trailing
        // spaces must survive, so the change is exactly the two box characters.
        val markdown = "- [ ] parent  \r\n  - [ ] child\r\n"

        val result = tap(markdown, 1)!!

        assertEquals("- [x] parent  \r\n  - [x] child\r\n", result)
        assertEquals(2, markdown.indices.count { markdown[it] != result[it] })
    }

    @Test
    fun aSubTaskWithTwoSpacesAfterItsMarkerStillCounts() {
        // The preview draws `-  [ ]` as a task too (Codex on #742): it is still
        // open, so checking the other sub-task must not complete the parent.
        val markdown = """
            - [ ] parent
              - [ ] normal
              -  [ ] still open
        """.trimIndent()

        assertEquals(
            """
                - [ ] parent
                  - [x] normal
                  -  [ ] still open
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun aParentTheToggleCannotRewriteIsLeftAsItIs() {
        // `-  [ ]` is a task to the preview, but the tap's one-space pattern
        // cannot flip it, so the climb stops there instead of guessing.
        val markdown = """
            -  [ ] parent
              - [ ] only child
        """.trimIndent()

        assertEquals(
            """
                -  [ ] parent
                  - [x] only child
            """.trimIndent(),
            tap(markdown, 1)
        )
    }

    @Test
    fun aLineThatIsNoTaskIsDropped() {
        assertNull(tap("just text\n- [ ] task", 0))
    }

    @Test
    fun withMoveToBottomTheCheckedParentMovesToo() {
        val markdown = """
            - [ ] trip
              - [ ] pack
            - [ ] errands
        """.trimIndent()

        assertEquals(
            """
                - [ ] errands
                - [x] trip
                  - [x] pack
            """.trimIndent(),
            tap(markdown, 1, move = true)
        )
    }

    @Test
    fun withMoveToBottomTheTappedSubTaskMovesWithinItsParent() {
        val markdown = """
            - [ ] trip
              - [ ] pack
              - [ ] book
        """.trimIndent()

        assertEquals(
            """
                - [ ] trip
                  - [ ] book
                  - [x] pack
            """.trimIndent(),
            tap(markdown, 1, move = true)
        )
    }
}
