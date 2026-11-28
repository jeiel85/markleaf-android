package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * "Move checked items to the bottom" (#616): when a task is checked, its line
 * goes to the end of its list.
 *
 * A note is a plain Markdown file, so this really reorders the lines of the
 * file. That is why it is an option, and why the rules are kept narrow:
 *
 * - The item takes its nested lines with it (sub-items and indented
 *   continuation lines), so a checked parent never leaves its children behind.
 * - "Its list" is the run of items at the same indent and of the same kind
 *   (bullets with bullets, numbers with numbers) that follow it without a blank
 *   line. Items before it stay where they are.
 * - In a numbered list the numbers stay where they were and the items move
 *   past them, so `1. 2. 3.` still reads `1. 2. 3.` in the file.
 * - A task inside a block quote or a callout is left in place: its lines carry
 *   a `>` prefix that this would have to rebuild, and a misplaced `>` changes
 *   which block a line belongs to.
 * - `\r\n` breaks stay on the positions they were on, as [MarkdownEditActions.moveLines]
 *   keeps them, so a Windows file doesn't come back with a stray `\r`.
 */
object CheckedItemOrder {

    /** The moved text, and the 0-based line the item now starts on. */
    data class Moved(val text: String, val lineIndex: Int)

    private val listItem = Regex("""^([ \t]*)([-*+]|(\d{1,9})([.)]))[ \t]""")
    private val checkedTask = Regex("""^[ \t]*(?:[-*+]|\d{1,9}[.)]) \[[xX]]""")

    /**
     * Move the checked task on [lineIndex] of [markdown] to the end of its
     * list, or null when the line isn't a checked task outside a quote, or it
     * is already the last item of its list.
     */
    fun moveToListEnd(markdown: String, lineIndex: Int): Moved? {
        val rawLines = markdown.split('\n')
        if (lineIndex !in rawLines.indices) return null
        val hadCr = rawLines.map { it.endsWith('\r') }
        val lines = rawLines.map { it.removeSuffix("\r") }

        val line = lines[lineIndex]
        if (!checkedTask.containsMatchIn(line)) return null
        val item = listItem.find(line) ?: return null
        val indent = item.groupValues[1]
        val ordered = item.groupValues[3].isNotEmpty()

        fun isSibling(index: Int): Boolean {
            val match = listItem.find(lines[index]) ?: return false
            return match.groupValues[1] == indent && match.groupValues[3].isNotEmpty() == ordered
        }

        fun unitEnd(start: Int): Int {
            var end = start + 1
            while (end < lines.size && lines[end].isNotBlank() && leadingWidth(lines[end]) > leadingWidth(indent)) {
                end++
            }
            return end
        }

        val itemEnd = unitEnd(lineIndex)
        var runEnd = itemEnd
        // Start lines of the siblings after the item, so a numbered list can
        // keep its numbers in place.
        val siblingStarts = mutableListOf<Int>()
        while (runEnd < lines.size && isSibling(runEnd)) {
            siblingStarts += runEnd
            runEnd = unitEnd(runEnd)
        }
        if (siblingStarts.isEmpty()) return null

        val itemLines = lines.subList(lineIndex, itemEnd)
        val rest = lines.subList(itemEnd, runEnd)
        val reordered = (rest + itemLines).toMutableList()

        if (ordered) {
            // The numbers by position before the move: the item's, then each sibling's.
            val numbers = (listOf(lineIndex) + siblingStarts).map { listItem.find(lines[it])!!.groupValues[3] }
            // Where each list item's first line sits in the reordered region.
            val starts = siblingStarts.map { it - itemEnd } + (rest.size)
            starts.forEachIndexed { position, at ->
                reordered[at] = renumber(reordered[at], numbers[position])
            }
        }

        val region = reordered.mapIndexed { offset, text ->
            if (hadCr[lineIndex + offset]) "$text\r" else text
        }
        val before = rawLines.subList(0, lineIndex)
        val after = rawLines.subList(runEnd, rawLines.size)
        return Moved(
            text = (before + region + after).joinToString("\n"),
            lineIndex = lineIndex + rest.size
        )
    }

    /**
     * The editor's version: the caret's line, when it is a checked task, moves
     * to the end of its list and the caret goes with it, at the same column.
     * Null when nothing moves, including when text is selected.
     */
    fun moveCaretItemToListEnd(value: TextFieldValue): TextFieldValue? {
        if (!value.selection.collapsed) return null
        val caret = value.selection.start
        val lineIndex = value.text.substring(0, caret).count { it == '\n' }
        val lineStart = value.text.lastIndexOf('\n', caret - 1) + 1
        val moved = moveToListEnd(value.text, lineIndex) ?: return null
        val newLineStart = MarkdownEditActions.offsetOfLine(moved.text, moved.lineIndex) ?: return null
        val newCaret = (newLineStart + (caret - lineStart)).coerceIn(0, moved.text.length)
        return TextFieldValue(text = moved.text, selection = TextRange(newCaret))
    }

    private fun renumber(line: String, number: String): String {
        val match = listItem.find(line) ?: return line
        val digits = match.groups[3] ?: return line
        return line.replaceRange(digits.range, number)
    }

    /** Leading whitespace width, a tab counting as four columns. */
    private fun leadingWidth(text: String): Int {
        var width = 0
        for (c in text) {
            when (c) {
                ' ' -> width++
                '\t' -> width += 4
                else -> return width
            }
        }
        return width
    }
}
