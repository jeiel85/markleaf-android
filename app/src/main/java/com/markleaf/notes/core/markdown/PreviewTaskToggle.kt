package com.markleaf.notes.core.markdown

import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node

/**
 * A checkbox tapped in the preview (#219), with the two options that may
 * change more than the tapped character:
 *
 * - "Check a parent task with its sub-tasks" (#727): once every sub-task
 *   directly under a task is checked, that task is checked too, and
 *   unchecking one of them unchecks it. It climbs as long as the parent is a
 *   task and its state changes, so a sub-sub-task can complete two levels.
 * - "Move checked items to the bottom" (#616): the tapped item, and any
 *   parent this checked, goes to the end of its list ([CheckedItemOrder]).
 *
 * Everything lands in the one text the editor takes, so one undo puts it all
 * back (D070).
 *
 * Only the preview's tap does this, not typing `x` in the editor: rewriting a
 * line above the caret while someone types would be a surprise, and a half
 * typed list has no settled structure to follow.
 *
 * Which item sits under which is the preview's own parse
 * ([CommonMarkPreviewAdapter.parseBlocks]), as for [CheckedItemOrder], so a
 * `- [ ]` inside a code block or a table cell is never taken for a task, and
 * the nesting is exactly the one the preview draws.
 */
object PreviewTaskToggle {

    /**
     * The text after tapping the checkbox on [lineIndex] (0-based) of
     * [markdown], or null when that line is not a task — a preview built from
     * older text can point at a line that has since changed, and the tap is
     * dropped rather than guessed at.
     */
    fun toggle(
        markdown: String,
        lineIndex: Int,
        syncParentTasks: Boolean,
        moveCheckedToBottom: Boolean,
    ): String? {
        val toggled = MarkdownEditActions.toggleTaskAtLine(markdown, lineIndex) ?: return null
        val synced = if (syncParentTasks) syncParents(toggled, lineIndex) else Synced(toggled, emptyList())
        if (!moveCheckedToBottom) return synced.text
        // Each parent starts above everything under it, so moving the tapped
        // item (or a nearer parent) never shifts the line a farther parent is
        // on: the indices taken before any move stay right. A move only takes
        // a checked line, so an unchecked parent stays where it is.
        var text = CheckedItemOrder.moveToListEnd(synced.text, lineIndex)?.text ?: synced.text
        for (parentLine in synced.changedLines) {
            text = CheckedItemOrder.moveToListEnd(text, parentLine)?.text ?: text
        }
        return text
    }

    /** The synced text, and the parent lines it flipped, nearest first. */
    internal data class Synced(val text: String, val changedLines: List<Int>)

    /**
     * Bring the tasks above [lineIndex] in line with their sub-tasks: a task
     * is checked exactly when every task directly under it is. Only task
     * children count, so a plain bullet or a paragraph under a task is
     * ignored; a parent with no task children, or a parent that is not a task
     * itself, stops the climb. Each flip changes one character, so line
     * endings and everything else in the file stay as they were.
     */
    internal fun syncParents(markdown: String, lineIndex: Int): Synced {
        val unchanged = Synced(markdown, emptyList())
        val document = CommonMarkPreviewAdapter.parseBlocks(markdown) ?: return unchanged
        var item = itemStartingAt(document, lineIndex) ?: return unchanged
        var text = markdown
        val changed = mutableListOf<Int>()
        while (true) {
            val parent = (item.parent as? ListBlock)?.parent as? ListItem ?: break
            val parentLine = firstLine(parent)
            // Whether an item is a task, and whether it is checked, is the
            // parser's task marker: the preview draws a box for `-  [ ]` too,
            // and a stricter pattern here would skip that child and complete
            // the parent under it (Codex on #742). The parse is of the text
            // before any parent was flipped, so a flipped line reads inverted.
            val parentChecked = checkedState(parent, changed) ?: break
            val childStates = childItems(parent).mapNotNull { child -> checkedState(child, changed) }
            if (childStates.isEmpty()) break
            val shouldBeChecked = childStates.all { it }
            if (parentChecked == shouldBeChecked) break
            text = MarkdownEditActions.toggleTaskAtLine(text, parentLine) ?: break
            changed += parentLine
            item = parent
        }
        return Synced(text, changed)
    }

    /**
     * True when [item] is a checked task, false when an open one, null when it
     * is no task. [flipped] holds the lines changed since the parse.
     */
    private fun checkedState(item: ListItem, flipped: List<Int>): Boolean? {
        val marker = item.firstChild as? TaskListItemMarker ?: return null
        return marker.isChecked != (firstLine(item) in flipped)
    }

    /** The items of the lists directly inside [item], not deeper ones. */
    private fun childItems(item: ListItem): List<ListItem> =
        generateSequence(item.firstChild) { it.next }
            .filterIsInstance<ListBlock>()
            .flatMap { list -> generateSequence(list.firstChild) { it.next }.filterIsInstance<ListItem>() }
            .toList()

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
}
