package com.markleaf.notes.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Covers [insertTags], the tag picker's insertion (#681). */
class InsertTagsTest {

    private fun field(text: String, cursor: Int = text.length) =
        TextFieldValue(text = text, selection = TextRange(cursor))

    @Test
    fun `tags go in at the caret separated by spaces`() {
        val result = insertTags(field("Plan\n"), listOf("work", "ideas"))
        assertEquals("Plan\n#work #ideas ", result.text)
        assertEquals(TextRange(result.text.length), result.selection)
    }

    @Test
    fun `a space is added before the run when the caret touches a word`() {
        val result = insertTags(field("Plan"), listOf("work"))
        assertEquals("Plan #work ", result.text)
    }

    @Test
    fun `no trailing space is added when whitespace already follows`() {
        val result = insertTags(field("Plan \nnext", cursor = 5), listOf("work"))
        assertEquals("Plan #work\nnext", result.text)
        assertEquals(TextRange(10), result.selection)
    }

    @Test
    fun `inserting mid-word keeps both halves of the word`() {
        val result = insertTags(field("abcd", cursor = 2), listOf("work"))
        assertEquals("ab #work cd", result.text)
        assertEquals(TextRange(9), result.selection)
    }

    @Test
    fun `tags the note already has are left out case-insensitively`() {
        val result = insertTags(field("Plan #Work\n"), listOf("work", "ideas"))
        assertEquals("Plan #Work\n#ideas ", result.text)
    }

    @Test
    fun `repeated picks are written once`() {
        val result = insertTags(field(""), listOf("work", "Work", " work "))
        assertEquals("#work ", result.text)
    }

    @Test
    fun `nothing to add leaves the value as it was`() {
        val value = field("Plan #work")
        assertSame(value, insertTags(value, listOf("work")))
        assertSame(value, insertTags(value, emptyList()))
    }

    @Test
    fun `a tag inside a code span does not count as present`() {
        val result = insertTags(field("`#work`\n"), listOf("work"))
        assertEquals("`#work`\n#work ", result.text)
    }

    @Test
    fun `a selection is kept and the tags go after it`() {
        val value = TextFieldValue("one two", selection = TextRange(0, 3))
        val result = insertTags(value, listOf("work"))
        assertEquals("one #work two", result.text)
        assertEquals(TextRange(9), result.selection)
    }

    @Test
    fun `hierarchical and non-latin tags are inserted as given`() {
        val result = insertTags(field(""), listOf("project/site", "한글"))
        assertEquals("#project/site #한글 ", result.text)
    }
}
