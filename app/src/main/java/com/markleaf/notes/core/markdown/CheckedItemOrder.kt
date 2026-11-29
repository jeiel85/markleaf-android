package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.BlockQuote
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList

/**
 * "Move checked items to the bottom" (#616): when a task is checked, its item
 * goes to the end of its list.
 *
 * A note is a plain Markdown file, so this really reorders the lines of the
 * file. That is why it is an option, and why it never guesses where an item
 * ends: the note goes through the preview's own parse
 * ([CommonMarkPreviewAdapter.parseBlocks]: same extensions, tables included),
 * and an item's lines are exactly the lines that parser gave it. Nested items,
 * indented or blank-separated content and lazy continuation lines go with
 * their item; an HTML block, a heading or a paragraph after the list stays
 * outside it. Review on #621 found four such boundaries one at a time before
 * the hand-written rules gave way to this.
 *
 * - "Its list" is the rest of the list the parser puts the item in. Items
 *   before it stay where they are, and the blank lines between items stay
 *   between items.
 * - In a numbered list the numbers stay where they were and the items move
 *   past them, so `1. 2. 3.` still reads `1. 2. 3.` in the file. When an item's
 *   number gets wider or narrower (`9.` to `10.`), its indented lines shift by
 *   the same amount, so they stay inside it.
 * - A list whose markers aren't all at the same indent is left in place:
 *   reordering it would change which item is nested under which.
 * - A task inside a block quote or a callout is left in place: its lines carry
 *   a `>` prefix that this would have to rebuild. A `- [x]` line inside a code
 *   block is not a task at all, and is left alone too.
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
        if (!checkedTask.containsMatchIn(lines[lineIndex])) return null

        // The preview's own parse, so a table row, a code block or front matter
        // is what the preview says it is (Codex on #621: a table row that
        // starts with `- [ ]` is a cell, not a task).
        val document = CommonMarkPreviewAdapter.parseBlocks(markdown) ?: return null
        val item = itemStartingAt(document, lineIndex) ?: return null
        if (generateSequence(item.parent) { it.parent }.any { it is BlockQuote }) return null
        val items = generateSequence<Node>(item) { it.next }.filterIsInstance<ListItem>().toList()
        if (items.size < 2) return null

        val units = items.map { firstLine(it)..lastLine(it) }
        // Siblings whose markers sit at different indents (`  - a` then `- b`)
        // are one list only in this order: swapped, `  - a` would land under
        // `- b` as its child (Codex on #621). Such a list is left as it is.
        val markerIndent = listItem.find(lines[lineIndex])?.groupValues?.get(1) ?: return null
        if (units.any { listItem.find(lines[it.first])?.groupValues?.get(1) != markerIndent }) return null
        // The lines between one item and the next (blank lines in a loose list).
        val gaps = units.zipWithNext { a, b -> lines.subList(a.last + 1, b.first) }
        val ordered = item.parent is OrderedList
        val indentWidth = leadingWidth(listItem.find(lines[lineIndex])?.groupValues?.get(1).orEmpty())
        // The numbers by position before the move, so they stay where they were.
        val numbers = units.map { listItem.find(lines[it.first])?.groupValues?.get(3).orEmpty() }

        // listOf: an IntRange is itself an Iterable, so `+ units.first()` would add its numbers.
        val newOrder = units.drop(1) + listOf(units.first())
        val reordered = buildList {
            newOrder.forEachIndexed { position, range ->
                val unitLines = lines.subList(range.first, range.last + 1)
                addAll(
                    if (ordered && numbers[position].isNotEmpty()) {
                        renumber(unitLines, numbers[position], indentWidth)
                    } else {
                        unitLines
                    }
                )
                gaps.getOrNull(position)?.let(::addAll)
            }
        }

        val runEnd = units.last().last + 1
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

    /** The innermost list item whose first line is [lineIndex]. */
    private fun itemStartingAt(document: Node, lineIndex: Int): ListItem? {
        var found: ListItem? = null
        document.accept(object : AbstractVisitor() {
            override fun visit(listItem: ListItem) {
                if (listItem.sourceSpans.firstOrNull()?.lineIndex == lineIndex) found = listItem
                visitChildren(listItem)
            }
        })
        return found
    }

    private fun firstLine(node: Node): Int = node.sourceSpans.first().lineIndex

    /** The last line of [node] or of anything inside it. */
    private fun lastLine(node: Node): Int {
        var last = node.sourceSpans.maxOfOrNull { it.lineIndex } ?: firstLine(node)
        var child = node.firstChild
        while (child != null) {
            if (child.sourceSpans.isNotEmpty()) last = maxOf(last, lastLine(child))
            child = child.next
        }
        return last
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
