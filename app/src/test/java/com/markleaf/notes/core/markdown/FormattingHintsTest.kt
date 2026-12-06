package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Show example words as hints" (#627): the example word of Bold, Italic,
 * Strikethrough, Code and Link is drawn, not written.
 */
class FormattingHintsTest {

    private fun hinted(text: String, caret: Int, action: (TextFieldValue) -> TextFieldValue) =
        TextFieldValue(text, TextRange(caret)).let { before ->
            FormattingHints.fromPlaceholderEdit(before, action(before))
        }

    @Test
    fun boldWithNothingToWrapWritesOnlyTheMarksAndHintsTheWord() {
        val (value, hints) = hinted("Hi ", 3, MarkdownEditActions::bold)!!

        assertEquals("Hi ****", value.text)
        assertEquals(TextRange(5), value.selection)
        assertEquals(listOf(FormattingHint(5, "bold", "**", "**")), hints.at(value.text))
    }

    @Test
    fun everyWrappingActionHasItsOwnWord() {
        val cases = mapOf<(TextFieldValue) -> TextFieldValue, Pair<String, String>>(
            MarkdownEditActions::italic to ("**" to "italic"),
            MarkdownEditActions::strikethrough to ("~~~~" to "text"),
            MarkdownEditActions::highlight to ("====" to "text"),
            MarkdownEditActions::inlineCode to ("``" to "code")
        )
        for ((action, expected) in cases) {
            val (value, hints) = hinted("", 0, action)!!
            assertEquals(expected.first, value.text)
            assertEquals(expected.second, hints.at(value.text).single().text)
        }
    }

    @Test
    fun typingFillsTheSlotAndTheHintGoes() {
        val (value, hints) = hinted("", 0, MarkdownEditActions::bold)!!
        val typed = value.text.replaceRange(2, 2, "Hello")

        assertEquals("**Hello**", typed)
        assertTrue(hints.at(typed).isEmpty())
        // Deleting the word again brings the hint back, like a field's placeholder.
        assertEquals(1, hints.at(value.text).size)
    }

    @Test
    fun aLinkHintsBothItsLabelAndItsTargetAndTheTargetSurvivesTheLabel() {
        val (value, hints) = hinted("See ", 4, MarkdownEditActions::markdownLink)!!

        assertEquals("See []()", value.text)
        assertEquals(TextRange(5), value.selection)
        assertEquals(listOf("label", "target"), hints.at(value.text).map { it.text })

        val labelled = "See [Docs]()"
        assertEquals(listOf(FormattingHint(11, "target", "](", ")")), hints.at(labelled))
        assertTrue(hints.at("See [Docs](https://x)").isEmpty())
    }

    /** Codex on #629: two edits on either side of the target's slot. */
    @Test
    fun rebasedAfterEachEditTheTargetHintOutlivesTheLabelAndTextAfterTheLink() {
        val (value, hints) = hinted("", 0, MarkdownEditActions::markdownLink)!!
        var live: FormattingHints? = hints
        for (text in listOf("[D]()", "[Docs]()", "[Docs]() ", "[Docs]() more")) {
            live = live?.rebasedTo(text)
        }

        assertEquals("[]()", value.text)
        assertEquals(listOf(FormattingHint(7, "target", "](", ")")), live!!.at("[Docs]() more"))
        assertNull(live.rebasedTo("[Docs](x) more"))
    }

    @Test
    fun anEditElsewhereMovesTheHintWithItsMarks() {
        val (value, hints) = hinted("a b ", 4, MarkdownEditActions::bold)!!
        assertEquals("a b ****", value.text)

        assertEquals(10, hints.at("new a b ****").single().offset)
        assertEquals(6, hints.at("a b ****!").single().offset)
    }

    @Test
    fun deletingAMarkEndsTheHint() {
        val (value, hints) = hinted("", 0, MarkdownEditActions::bold)!!
        assertEquals("****", value.text)

        assertTrue(hints.at("***").isEmpty())
        assertTrue(hints.at("").isEmpty())
    }

    @Test
    fun anActionThatWrappedRealTextIsLeftAsItWas() {
        assertNull(hinted("word", 2, MarkdownEditActions::bold))
        val selected = TextFieldValue("pick me", TextRange(0, 4))
        assertNull(FormattingHints.fromPlaceholderEdit(selected, MarkdownEditActions.bold(selected)))
        assertNull(FormattingHints.fromPlaceholderEdit(selected, MarkdownEditActions.markdownLink(selected)))
        assertNull(hinted("x", 1, MarkdownEditActions::heading))
    }

    @Test
    fun theHintIsDrawnAndTheCaretMapsAroundIt() {
        val hint = FormattingHint(2, "bold", "**", "**")
        val transformed = HintVisualTransformation(VisualTransformation.None, listOf(hint), SpanStyle())
            .filter(AnnotatedString("****x"))
        val mapping = transformed.offsetMapping

        assertEquals("**bold**x", transformed.text.text)
        // The caret in the slot sits before the hint; offsets after it skip it.
        assertEquals(2, mapping.originalToTransformed(2))
        assertEquals(7, mapping.originalToTransformed(3))
        assertEquals(9, mapping.originalToTransformed(5))
        // A tap anywhere on the hint lands in the slot.
        for (offset in 2..6) assertEquals(2, mapping.transformedToOriginal(offset))
        assertEquals(3, mapping.transformedToOriginal(7))
        assertEquals(5, mapping.transformedToOriginal(9))
    }

    @Test
    fun twoHintsMapEachOffsetBackInsideTheText() {
        val hints = listOf(FormattingHint(1, "label", "[", "]("), FormattingHint(3, "target", "](", ")"))
        val transformed = HintVisualTransformation(VisualTransformation.None, hints, SpanStyle())
            .filter(AnnotatedString("[]()"))

        assertEquals("[label](target)", transformed.text.text)
        for (offset in 0..transformed.text.length) {
            assertTrue(transformed.offsetMapping.transformedToOriginal(offset) in 0..4)
        }
        for (offset in 0..4) {
            assertTrue(transformed.offsetMapping.originalToTransformed(offset) in 0..transformed.text.length)
        }
        assertEquals(8, transformed.offsetMapping.originalToTransformed(3))
    }
}
