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
            "Groceries\n- [ ] b\n- [x] a\nend",
            move("Groceries\n- [x] a\n- [ ] b\nend", 1)!!.text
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

    @Test
    fun aBlankLineEndsTheList() {
        assertEquals(
            "- [ ] b\n- [x] a\n\n- [ ] c",
            move("- [x] a\n- [ ] b\n\n- [ ] c", 0)!!.text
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
            "- [ ] b\r\n- [x] a\r\nend",
            move("- [x] a\r\n- [ ] b\r\nend", 0)!!.text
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
