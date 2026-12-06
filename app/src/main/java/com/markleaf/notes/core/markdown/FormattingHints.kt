package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle

/**
 * Example words drawn into an empty pair of markers without being part of the
 * note (#627). With "Formatting hints" on, Bold at a caret with no word around
 * it writes `****` and shows `**bold**`; typing replaces the grey word because
 * there was never a word to replace.
 *
 * A hint is tied to the markers around it, [before] and [after]. It lives as
 * long as the slot between them is empty: typing into it, or deleting a
 * marker, ends it. Nothing here reaches the saved text, search or export —
 * only [HintVisualTransformation] ever sees a hint.
 */
data class FormattingHint(
    val offset: Int,
    val text: String,
    val before: String,
    val after: String
)

/**
 * The hints made for [base], and how to carry them to a later text.
 *
 * Only the region that changed between [base] and the current text is looked
 * at: a hint before it keeps its offset, a hint after it moves by the change in
 * length, and a hint inside it is gone. That keeps a link's target hint alive
 * while its label is typed, and every hint alive while something else in the
 * note changes. The markers are checked again at the new place, so an edit the
 * diff reads ambiguously can only drop a hint, never misplace one.
 */
class FormattingHints(private val base: String, private val hints: List<FormattingHint>) {

    fun at(current: String): List<FormattingHint> {
        if (current == base) return hints.filter { it.fits(current) }
        val limit = minOf(base.length, current.length)
        var prefix = 0
        while (prefix < limit && base[prefix] == current[prefix]) prefix++
        var suffix = 0
        while (suffix < limit - prefix && base[base.length - 1 - suffix] == current[current.length - 1 - suffix]) {
            suffix++
        }
        val changedEnd = base.length - suffix
        val delta = current.length - base.length
        return hints.mapNotNull { hint ->
            when {
                hint.offset < prefix -> hint
                hint.offset > changedEnd -> hint.copy(offset = hint.offset + delta)
                else -> null
            }
        }.filter { it.fits(current) }
    }

    /**
     * The hints that survive [current], now measured from it; null when none
     * do. The editor rebases after every change, so each diff covers one edit:
     * measured from the first text instead, typing a link's label and then
     * writing after its `)` read as one change spanning the target's slot and
     * dropped that hint (Codex on #629).
     */
    fun rebasedTo(current: String): FormattingHints? {
        if (current == base) return this
        return at(current).takeIf { it.isNotEmpty() }?.let { FormattingHints(current, it) }
    }

    private fun FormattingHint.fits(text: String): Boolean =
        offset >= before.length && offset <= text.length &&
            text.regionMatches(offset - before.length, before, 0, before.length) &&
            text.startsWith(after, offset)

    companion object {
        private data class Wrap(val marker: String, val placeholder: String)

        private val wraps = listOf(
            Wrap("**", "bold"),
            Wrap("*", "italic"),
            Wrap("~~", "text"),
            // Highlight (#608) — without it the example word was written into the note.
            Wrap("==", "text"),
            Wrap("`", "code")
        )

        private const val LINK_TEMPLATE = "[label](target)"

        /**
         * Turns an edit that inserted an example word into one that inserted
         * the markers alone, plus the hints that stand in for the words.
         *
         * Input: the value before a formatting action and the value the action
         * returned. Output: null unless the action took its example path — a
         * Bold that wrapped a word, a link around a selection, or anything
         * else is left as it was. Matching the exact text rather than asking
         * the action keeps [MarkdownEditActions] unchanged for everyone with
         * the option off.
         */
        fun fromPlaceholderEdit(before: TextFieldValue, after: TextFieldValue): Pair<TextFieldValue, FormattingHints>? {
            val start = before.selection.min
            val end = before.selection.max
            if (before.selection.collapsed) {
                for (wrap in wraps) {
                    val inserted = wrap.marker + wrap.placeholder + wrap.marker
                    val caret = start + wrap.marker.length
                    if (after.selection == TextRange(caret) &&
                        after.text == before.text.replaceRange(start, start, inserted)
                    ) {
                        val text = before.text.replaceRange(start, start, wrap.marker + wrap.marker)
                        val hint = FormattingHint(caret, wrap.placeholder, wrap.marker, wrap.marker)
                        return TextFieldValue(text, TextRange(caret)) to FormattingHints(text, listOf(hint))
                    }
                }
            }
            if (after.selection == TextRange(start + 1) &&
                after.text == before.text.replaceRange(start, end, LINK_TEMPLATE)
            ) {
                val text = before.text.replaceRange(start, end, "[]()")
                val hints = listOf(
                    FormattingHint(start + 1, "label", "[", "]("),
                    FormattingHint(start + 3, "target", "](", ")")
                )
                return TextFieldValue(text, TextRange(start + 1)) to FormattingHints(text, hints)
            }
            return null
        }
    }
}

/**
 * Draws [hints] into whatever [inner] produces, in [style], and maps offsets
 * around them: the caret sits before a hint, and a tap on one lands where it
 * was drawn, in the empty slot.
 */
class HintVisualTransformation(
    private val inner: VisualTransformation,
    private val hints: List<FormattingHint>,
    private val style: SpanStyle
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val base = inner.filter(text)
        val placed = hints.filter { it.offset in 0..text.length }.sortedBy { it.offset }
        if (placed.isEmpty()) return base
        // Where each hint goes in [base]'s text, and how long it is.
        val inserts = placed.map { base.offsetMapping.originalToTransformed(it.offset) to it.text }
        val drawn = AnnotatedString.Builder().apply {
            var from = 0
            for ((at, hint) in inserts) {
                append(base.text.subSequence(from, at))
                withStyle(style) { append(hint) }
                from = at
            }
            append(base.text.subSequence(from, base.text.length))
        }.toAnnotatedString()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val at = base.offsetMapping.originalToTransformed(offset)
                return at + inserts.filter { it.first < at }.sumOf { it.second.length }
            }

            override fun transformedToOriginal(offset: Int): Int {
                var shift = 0
                var inBase = -1
                for ((at, hint) in inserts) {
                    val start = at + shift
                    if (offset <= start) {
                        inBase = offset - shift
                        break
                    }
                    if (offset < start + hint.length) {
                        inBase = at
                        break
                    }
                    shift += hint.length
                }
                if (inBase == -1) inBase = offset - shift
                return base.offsetMapping.transformedToOriginal(inBase)
            }
        }
        return TransformedText(drawn, mapping)
    }

    override fun equals(other: Any?): Boolean =
        other is HintVisualTransformation && other.inner == inner && other.hints == hints && other.style == style

    override fun hashCode(): Int = (inner.hashCode() * 31 + hints.hashCode()) * 31 + style.hashCode()
}
