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
 * - The item takes its own lines with it: nested items and indented lines,
 *   also after a blank line, and an unindented line that CommonMark reads as
 *   part of the item's paragraph (a "lazy" continuation). A checked parent
 *   never leaves its children behind, and no item ends up with a neighbour's.
 * - "Its list" is the run of items at the same indent and of the same kind
 *   (bullets with bullets, numbers with numbers) that follow it without a blank
 *   line. Items before it stay where they are.
 * - In a numbered list the numbers stay where they were and the items move
 *   past them, so `1. 2. 3.` still reads `1. 2. 3.` in the file. When an item's
 *   number gets wider or narrower (`9.` to `10.`), its nested lines move with
 *   the text after the marker, so they stay inside it.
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

    /** A line that starts a block of its own, so it can't continue a paragraph lazily. */
    private val blockStart = Regex("""^ {0,3}(?:#{1,6}(?:[ \t]|$)|>|```|~~~)""")
    private val thematicBreak = Regex("""^ {0,3}([-*_])(?:[ \t]*\1){2,}[ \t]*$""")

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
        val indentWidth = leadingWidth(indent)
        val ordered = item.groupValues[3].isNotEmpty()

        fun isSibling(index: Int): Boolean {
            val match = listItem.find(lines[index]) ?: return false
            return match.groupValues[1] == indent && match.groupValues[3].isNotEmpty() == ordered
        }

        // The lines that belong to the item starting at [start].
        fun unitOf(start: Int): IntRange {
            var end = start + 1
            while (end < lines.size) {
                val next = lines[end]
                if (next.isBlank()) {
                    // Blank lines stay inside the item when indented content
                    // follows them: a blank-separated child or paragraph still
                    // belongs to it (Codex on #621). Anything else after a blank
                    // line ends the item, and with it the list.
                    var after = end
                    while (after < lines.size && lines[after].isBlank()) after++
                    if (after < lines.size && leadingWidth(lines[after]) > indentWidth) {
                        end = after + 1
                        continue
                    }
                    break
                }
                if (leadingWidth(next) <= indentWidth &&
                    (listItem.containsMatchIn(next) || blockStart.containsMatchIn(next) || thematicBreak.matches(next))
                ) {
                    break
                }
                end++
            }
            return start until end
        }

        val units = mutableListOf(unitOf(lineIndex))
        while (units.last().last + 1 < lines.size && isSibling(units.last().last + 1)) {
            units += unitOf(units.last().last + 1)
        }
        if (units.size == 1) return null
        val runEnd = units.last().last + 1

        // The numbers by position before the move, so they stay where they were.
        val numbers = units.map { listItem.find(lines[it.first])!!.groupValues[3] }
        // listOf: an IntRange is itself an Iterable, so `+ units.first()` would add its numbers.
        val reordered = (units.drop(1) + listOf(units.first())).flatMapIndexed { position, range ->
            val unitLines = lines.subList(range.first, range.last + 1)
            if (ordered) renumber(unitLines, numbers[position], indentWidth) else unitLines
        }

        val region = reordered.mapIndexed { offset, text ->
            if (hadCr[lineIndex + offset]) "$text\r" else text
        }
        val before = rawLines.subList(0, lineIndex)
        val after = rawLines.subList(runEnd, rawLines.size)
        return Moved(
            text = (before + region + after).joinToString("\n"),
            lineIndex = runEnd - units.first().count()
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

    /**
     * [unit] with its marker number set to [number]. If that changes the
     * number's width, the item's indented lines shift by the same amount so
     * they stay under its text; an unindented lazy line is left as it is.
     */
    private fun renumber(unit: List<String>, number: String, indentWidth: Int): List<String> {
        val first = unit.first()
        val digits = listItem.find(first)?.groups?.get(3) ?: return unit
        val delta = number.length - digits.value.length
        val head = first.replaceRange(digits.range, number)
        if (delta == 0) return listOf(head) + unit.drop(1)
        return listOf(head) + unit.drop(1).map { line ->
            when {
                leadingWidth(line) <= indentWidth -> line
                delta > 0 -> " ".repeat(delta) + line
                else -> line.drop(minOf(-delta, line.takeWhile { it == ' ' }.length))
            }
        }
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
