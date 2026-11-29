package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #616: "Move checked items to the bottom". */
class CheckedItemOrderTest {

    private fun move(text: String, line: Int) = CheckedItemOrder.moveToListEnd(text, line)

    @Test
    fun aCheckedItemGoesToTheEndOfItsList() {
        val moved = move("- [x] a\n- [ ] b\n- [ ] c", 0)!!

        assertEquals("- [ ] b\n- [ ] c\n- [x] a", moved.text)
        assertEquals(2, moved.lineIndex)
    }

    @Test
    fun linesAroundTheListStayWhereTheyAre() {
        assertEquals(
            "Groceries\n- [ ] b\n- [x] a\n\nend",
            move("Groceries\n- [x] a\n- [ ] b\n\nend", 1)!!.text
        )
        assertEquals(
            "- [ ] b\n- [x] a\n# Next",
            move("- [x] a\n- [ ] b\n# Next", 0)!!.text
        )
    }

    /** Codex on #621: an unindented line right after an item is part of it in CommonMark. */
    @Test
    fun aLazyContinuationLineStaysWithItsItem() {
        assertEquals(
            "- [ ] b\ncontinuation of b\n- [x] a",
            move("- [x] a\n- [ ] b\ncontinuation of b", 0)!!.text
        )
        assertEquals(
            "- [ ] b\n- [x] a\ncontinuation of a",
            move("- [x] a\ncontinuation of a\n- [ ] b", 0)!!.text
        )
    }

    /** Codex on #621: a child after a blank line still belongs to its item. */
    @Test
    fun aBlankSeparatedChildStaysWithItsItem() {
        assertEquals(
            "- [ ] b\n\n  - child of b\n- [x] a",
            move("- [x] a\n- [ ] b\n\n  - child of b", 0)!!.text
        )
        assertEquals(
            "- [ ] b\n- [x] a\n\n  more about a",
            move("- [x] a\n\n  more about a\n- [ ] b", 0)!!.text
        )
        // An unindented paragraph after a blank line is not part of the list.
        assertEquals(
            "- [ ] b\n- [x] a\n\nAfter the list",
            move("- [x] a\n- [ ] b\n\nAfter the list", 0)!!.text
        )
    }

    /** Codex on #621: `9.` becoming `10.` must not leave the nested item outside it. */
    @Test
    fun nestedLinesFollowANumberThatChangesWidth() {
        assertEquals(
            "9. [ ] next\n10. [x] parent\n    - child",
            move("9. [x] parent\n   - child\n10. [ ] next", 0)!!.text
        )
        assertEquals(
            "9. [ ] next\n   - its child\n10. [x] parent",
            move("9. [x] parent\n10. [ ] next\n    - its child", 0)!!.text
        )
    }

    @Test
    fun theLastItemAnUncheckedItemAndPlainTextDoNotMove() {
        assertNull(move("- [ ] b\n- [x] a", 1))
        assertNull(move("- [ ] a\n- [ ] b", 0))
        assertNull(move("plain\n- [ ] b", 0))
        assertNull(move("- [x] a", 5))
    }

    @Test
    fun nestedLinesTravelWithTheirItem() {
        assertEquals(
            "- [ ] b\n- [x] a\n  - sub\n    more",
            move("- [x] a\n  - sub\n    more\n- [ ] b", 0)!!.text
        )
    }

    @Test
    fun aSubItemStaysInsideItsParent() {
        assertEquals(
            "- [ ] p\n  - [ ] s2\n  - [x] s1\n- [ ] q",
            move("- [ ] p\n  - [x] s1\n  - [ ] s2\n- [ ] q", 1)!!.text
        )
    }

    /**
     * A blank line between items doesn't end a CommonMark list, it makes it
     * loose; the blank lines stay between the same positions.
     */
    @Test
    fun blankLinesBetweenItemsStayBetweenItems() {
        assertEquals(
            "- [ ] b\n- [ ] c\n\n- [x] a",
            move("- [x] a\n- [ ] b\n\n- [ ] c", 0)!!.text
        )
    }

    /** Codex on #621: an HTML block after a list ends it; the item mustn't land inside it. */
    @Test
    fun anHtmlBlockAfterTheListStaysAfterIt() {
        assertEquals(
            "- [ ] b\n- [x] a\n<div>outside</div>",
            move("- [x] a\n- [ ] b\n<div>outside</div>", 0)!!.text
        )
    }

    /** Codex on #621: swapping `  - a` and `- b` would make a a child of b. */
    @Test
    fun aListWithMarkersAtDifferentIndentsIsLeftAlone() {
        assertNull(move("  - [x] a\n- [ ] b", 0))
        assertNull(move("- [x] a\n - [ ] b", 0))
    }

    /** Codex on #621: in a table, `- [ ] a | 1` is a cell, and the rows mustn't swap. */
    @Test
    fun aTableRowThatLooksLikeATaskIsNotMoved() {
        assertNull(move("col | col\n--- | ---\n- [x] a | 1\n- [ ] b | 2", 2))
    }

    @Test
    fun aTaskLineInsideACodeBlockIsNotMoved() {
        assertNull(move("```\n- [x] a\n- [ ] b\n```", 1))
    }

    @Test
    fun frontMatterIsNotMistakenForTheList() {
        assertEquals(
            "---\ntags: [x]\n---\n- [ ] b\n- [x] a",
            move("---\ntags: [x]\n---\n- [x] a\n- [ ] b", 3)!!.text
        )
    }

    @Test
    fun plainItemsOfTheSameKindCountAsTheList() {
        assertEquals("- b\n- [x] a", move("- [x] a\n- b", 0)!!.text)
    }

    @Test
    fun bulletsAndNumbersAreDifferentLists() {
        assertNull(move("- [x] a\n1. [ ] b", 0))
    }

    @Test
    fun numberedItemsKeepTheirNumbersInPlace() {
        assertEquals(
            "1. [ ] b\n2. [ ] c\n3. [x] a",
            move("1. [x] a\n2. [ ] b\n3. [ ] c", 0)!!.text
        )
        assertEquals(
            "4) [ ] b\n5) [x] a\n   note",
            move("4) [x] a\n   note\n5) [ ] b", 0)!!.text
        )
    }

    @Test
    fun aTaskInAQuoteIsLeftAlone() {
        assertNull(move("> - [x] a\n> - [ ] b", 0))
    }

    @Test
    fun windowsLineBreaksStayOnTheirPositions() {
        assertEquals(
            "- [ ] b\r\n- [ ] c\r\n- [x] a",
            move("- [x] a\r\n- [ ] b\r\n- [ ] c", 0)!!.text
        )
        assertEquals(
            "- [ ] b\r\n- [x] a\r\n\r\nend",
            move("- [x] a\r\n- [ ] b\r\n\r\nend", 0)!!.text
        )
    }

    @Test
    fun theCaretGoesWithTheItemAtTheSameColumn() {
        val text = "- [x] apples\n- [ ] eggs"
        val caret = text.indexOf("pples")

        val moved = CheckedItemOrder.moveCaretItemToListEnd(TextFieldValue(text, TextRange(caret)))!!

        assertEquals("- [ ] eggs\n- [x] apples", moved.text)
        assertEquals(moved.text.indexOf("pples"), moved.selection.start)
    }

    @Test
    fun aSelectionIsNotMoved() {
        assertNull(CheckedItemOrder.moveCaretItemToListEnd(TextFieldValue("- [x] a\n- [ ] b", TextRange(0, 3))))
    }
}
