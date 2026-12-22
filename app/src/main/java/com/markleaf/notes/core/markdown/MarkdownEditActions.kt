package com.markleaf.notes.core.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.time.LocalDate

object MarkdownEditActions {
    /**
     * The words a new table's two header cells start with. The editor passes
     * the app language's "Column 1" and "Column 2"; this default is the English
     * the skeleton held before it was translated, and what tests that are not
     * about the language rely on.
     *
     * Translated because it is text the app writes into a note, like the
     * starter notes, rather than part of the Markdown structure (#262).
     */
    data class TableHeaders(val first: String, val second: String) {
        companion object {
            val ENGLISH = TableHeaders("Column 1", "Column 2")
        }
    }

    /**
     * The two-column GFM table skeleton with [headers] in its header row.
     * [TABLE_CARET_OFFSET] lands inside its first header cell (right after `| `).
     *
     * Shared with the `/table` quick-insert command rather than written twice:
     * the panel row and the slash command are two doors onto the same
     * construct, and a user who learns the shape through one and then uses the
     * other must not get a different table.
     */
    fun tableTemplate(headers: TableHeaders = TableHeaders.ENGLISH): String =
        "| ${tableCell(headers.first)} | ${tableCell(headers.second)} |\n| --- | --- |\n|  |  |"

    const val TABLE_CARET_OFFSET = 2

    /**
     * A header label as table cell text: a `|` would end the cell and a line
     * break would end the row, so a translation holding either can't take the
     * table apart.
     */
    private fun tableCell(label: String): String =
        label.replace(Regex("""\s*[\r\n]+\s*"""), " ").trim().replace("|", "\\|")

    /** The callout head, and the head plus an empty body line for insertion. */
    const val CALLOUT_HEAD = "> [!NOTE]"
    const val CALLOUT_TEMPLATE = CALLOUT_HEAD + "\n> "

    /**
     * The empty wikilink, and the caret offset that lands between its brackets.
     *
     * Shared with `/wiki` for the same reason the table skeleton is, and #424 is
     * what the gap costs when a construct has only one door: the slash menu has
     * carried wikilinks since v2.22.0, the panel never did, and a user hunting
     * the panel for a way to link a note gave up and filed a request for it.
     */
    const val WIKILINK_TEMPLATE = "[[]]"
    const val WIKILINK_CARET_OFFSET = 2

    private val headingPattern = Regex("""^(#{1,6})\s+""")
    private val bulletPattern = Regex("""^([-*+])\s+""")
    private val orderedPattern = Regex("""^(\d+)\.\s+""")
    private val blockquotePattern = Regex("""^(>+)\s+""")
    // A task item as the preview draws one (M3 of docs/MARKDOWN_SYNTAX_PLAN.md):
    // a bullet or a numbered item (`1.` or `1)`), at any indent, and inside
    // any number of `>` quotes. The preview gives each of these a checkbox, so
    // a tap on it must find the `[ ]` to flip — before this, `1. [ ]` and
    // `> - [ ]` drew boxes that a tap could not change.
    private val checkboxPattern = Regex("""^((?:[ \t]*>)*[ \t]*(?:[-*+]|\d{1,9}[.)])) \[([ xX])]""")

    /** A `> [!NOTE]` head on its own line — see [callout]. */
    private val calloutHeadPattern = Regex("""^\s*>\s*\[![A-Za-z]+]""", RegexOption.MULTILINE)

    fun bold(value: TextFieldValue): TextFieldValue =
        wrapSelection(value, "**", "**", "bold")

    fun italic(value: TextFieldValue): TextFieldValue =
        wrapSelection(value, "*", "*", "italic")

    fun strikethrough(value: TextFieldValue): TextFieldValue =
        wrapSelection(value, "~~", "~~", "text")

    /** `==text==`, the highlight the preview and editor already draw (#608). */
    fun highlight(value: TextFieldValue): TextFieldValue =
        wrapSelection(value, "==", "==", "text")

    fun inlineCode(value: TextFieldValue): TextFieldValue =
        wrapSelection(value, "`", "`", "code")

    /**
     * On a line that is already a checklist item, toggle it between TODO `[ ]` and
     * DONE `[x]` (#145). Otherwise turn the current line into a new `- [ ] ` item.
     * Toggling swaps a single character, so the caret stays put.
     *
     * A selection spanning more than one line (#446) applies that per-line rule
     * to every line in the block instead: a plain line becomes a new `- [ ] `
     * item, an already-checked one toggles, and a blank line is left alone
     * rather than becoming an empty item. This is what turns a pasted list —
     * grocery items from a text message, one per line — into a checklist in one
     * tap, without hand-prefixing each line first.
     */
    fun checkbox(value: TextFieldValue): TextFieldValue {
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = value.text.substring(blockStart, blockEnd)
        if (!value.selection.collapsed && block.contains('\n')) {
            val transformed = block.split("\n").joinToString("\n") { line -> toggleOrPrefixChecklist(line) }
            val updated = value.text.substring(0, blockStart) + transformed + value.text.substring(blockEnd)
            return value.copy(
                text = updated,
                selection = TextRange(blockStart, blockStart + transformed.length)
            )
        }

        val (lineStart, line) = currentLine(value)
        val match = checkboxPattern.find(line) ?: return insertAtLineStart(value, "- [ ] ")
        val markerOffset = lineStart + match.value.indexOf('[') + 1
        val newMarker = if (value.text[markerOffset] == ' ') 'x' else ' '
        val updated = value.text.substring(0, markerOffset) + newMarker + value.text.substring(markerOffset + 1)
        return value.copy(text = updated, selection = value.selection)
    }

    private fun toggleOrPrefixChecklist(line: String): String {
        if (line.isBlank()) return line
        val match = checkboxPattern.find(line) ?: return "- [ ] $line"
        val markerIndex = match.value.indexOf('[') + 1
        val newMarker = if (line[markerIndex] == ' ') 'x' else ' '
        return line.substring(0, markerIndex) + newMarker + line.substring(markerIndex + 1)
    }

    /**
     * Flip the task marker on [lineIndex] (0-based) of [markdown] and return the
     * new text, or null when that line is not a checklist item (#219).
     *
     * Used by the preview, where the tap carries a line number rather than a
     * caret. Returning null instead of guessing matters: a preview built from
     * slightly older text could point at a line that has since become something
     * else, and silently rewriting it would corrupt the note. Exactly one
     * character changes, so line endings, indentation and everything else in the
     * document are left byte-for-byte alone.
     */
    fun toggleTaskAtLine(markdown: String, lineIndex: Int): String? {
        val start = offsetOfLine(markdown, lineIndex) ?: return null
        val end = markdown.indexOf('\n', start).takeIf { it >= 0 } ?: markdown.length
        val match = checkboxPattern.find(markdown.substring(start, end)) ?: return null
        val box = start + match.value.indexOf('[') + 1
        val flipped = if (markdown[box] == ' ') 'x' else ' '
        return markdown.substring(0, box) + flipped + markdown.substring(box + 1)
    }

    /**
     * Character offset where 0-based [lineIndex] begins in [markdown], or null
     * when the text has no such line.
     *
     * The bridge from a preview row back to the source: both the checkbox
     * toggle (#219) and the outline's jump-to-heading (#215) arrive holding a
     * line number and need a caret position. Returning null rather than
     * clamping to the end matters — a preview built from slightly older text
     * can name a line that no longer exists, and dropping the tap is better
     * than moving the caret somewhere the user did not point at.
     */
    fun offsetOfLine(markdown: String, lineIndex: Int): Int? {
        if (lineIndex < 0) return null
        var start = 0
        repeat(lineIndex) {
            val newline = markdown.indexOf('\n', start)
            if (newline < 0) return null
            start = newline + 1
        }
        return start
    }

    fun markdownLink(value: TextFieldValue): TextFieldValue {
        val selected = selectedText(value)
        return if (selected.isBlank()) {
            replaceSelection(value, "[label](target)", cursorOffset = 1)
        } else {
            replaceSelection(value, "[$selected]($selected)")
        }
    }

    /**
     * An empty `[[]]`, or the selection wrapped as `[[note title]]`.
     *
     * Wrapping rather than replacing matters because with "Show formatting
     * button" off (#331) a selection is the only way the panel opens at all —
     * overwriting it would eat the very words the user meant to link.
     */
    fun wikilink(value: TextFieldValue): TextFieldValue {
        val selected = selectedText(value)
        return if (selected.isBlank()) {
            replaceSelection(value, WIKILINK_TEMPLATE, cursorOffset = WIKILINK_CARET_OFFSET)
        } else {
            replaceSelection(value, "[[$selected]]")
        }
    }

    /**
     * Today's date, ISO form, at the caret.
     *
     * [today] is a parameter rather than a `LocalDate.now()` read inside so the
     * panel row and `/date` can be pinned to the same output by a test instead
     * of being trusted to agree.
     */
    fun date(value: TextFieldValue, today: LocalDate): TextFieldValue = insertDate(value, today.toString())

    /** [text], a date already written in the user's Date format (#617), at the caret. */
    fun insertDate(value: TextFieldValue, text: String): TextFieldValue = replaceSelection(value, text)

    /** Cycle current line through `# ` -> `## ` -> `### ` -> none -> `# `. */
    fun heading(value: TextFieldValue): TextFieldValue {
        val (lineStart, line) = currentLine(value)
        val match = headingPattern.find(line)
        val (newPrefix, removed) = if (match != null) {
            val level = match.groupValues[1].length
            when (level) {
                1 -> "## " to match.value.length
                2 -> "### " to match.value.length
                else -> "" to match.value.length
            }
        } else {
            "# " to 0
        }
        val updated = value.text.substring(0, lineStart) +
            newPrefix +
            value.text.substring(lineStart + removed)
        val delta = newPrefix.length - removed
        val newCursor = (value.selection.max + delta).coerceAtLeast(lineStart)
        return value.copy(text = updated, selection = TextRange(newCursor))
    }

    /** Toggle `- ` at the start of the current line. */
    fun bulletList(value: TextFieldValue): TextFieldValue =
        toggleLinePrefix(value, bulletPattern, "- ")

    /** Toggle `1. ` at the start of the current line. */
    fun orderedList(value: TextFieldValue): TextFieldValue =
        toggleLinePrefix(value, orderedPattern, "1. ")

    /** Toggle `> ` at the start of the current line. */
    fun blockquote(value: TextFieldValue): TextFieldValue =
        toggleLinePrefix(value, blockquotePattern, "> ")

    /**
     * Indent the line under the caret (or every line touched by a multi-line selection)
     * by two spaces. Used as the Tab-key handler in the editor.
     */
    fun indent(value: TextFieldValue): TextFieldValue {
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = value.text.substring(blockStart, blockEnd)
        val transformed = block.split("\n").joinToString("\n") { "  $it" }
        val text = value.text.substring(0, blockStart) + transformed + value.text.substring(blockEnd)
        val delta = transformed.length - block.length
        val newSelection = TextRange(
            (value.selection.min + 2).coerceAtMost(text.length),
            (value.selection.max + delta).coerceAtMost(text.length)
        )
        return value.copy(text = text, selection = newSelection)
    }

    /**
     * Remove up to two leading spaces (or one tab) from every line touched by the
     * selection. Used as the Shift+Tab handler.
     */
    fun outdent(value: TextFieldValue): TextFieldValue {
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = value.text.substring(blockStart, blockEnd)
        var firstRemoved = 0
        var totalRemoved = 0
        val transformed = block.split("\n").mapIndexed { i, line ->
            val trimmed = when {
                line.startsWith("  ") -> line.removePrefix("  ").also {
                    if (i == 0) firstRemoved = 2
                    totalRemoved += 2
                }
                line.startsWith("\t") -> line.removePrefix("\t").also {
                    if (i == 0) firstRemoved = 1
                    totalRemoved += 1
                }
                line.startsWith(" ") -> line.removePrefix(" ").also {
                    if (i == 0) firstRemoved = 1
                    totalRemoved += 1
                }
                else -> line
            }
            trimmed
        }.joinToString("\n")
        val text = value.text.substring(0, blockStart) + transformed + value.text.substring(blockEnd)
        val newMin = (value.selection.min - firstRemoved).coerceAtLeast(blockStart)
        val newMax = (value.selection.max - totalRemoved).coerceAtLeast(newMin)
        return value.copy(text = text, selection = TextRange(newMin, newMax))
    }

    /**
     * Swap the line the caret is on, or every line the selection touches, with
     * the line above ([up]) or below. Returns null when there is no line on
     * that side, so a tap at the top or bottom of the note changes nothing.
     *
     * The moved lines keep the selection exactly as it was within them, so
     * tapping again moves them one more line, and a selected block moves as a
     * block (#588). Markdown is not interpreted: a numbered item keeps its
     * number, the way it would after a cut and paste.
     */
    fun moveLines(value: TextFieldValue, up: Boolean): TextFieldValue? {
        val text = value.text
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = text.substring(blockStart, blockEnd)
        // A note imported from Windows keeps its `\r\n` line breaks. The `\r`
        // belongs to the break, not to the line, so it stays where the break
        // is: otherwise moving the first line of `a\r\nb` down gave `b\na\r`,
        // and a lone `\r` reads as one more line break (Codex on #590).
        val (blockBody, blockCr) = splitTrailingCr(block)
        val (updated, shift) = if (up) {
            if (blockStart == 0) return null
            // blockStart - 1 is the newline that ends the line above.
            val aboveStart = text.lastIndexOf('\n', blockStart - 2).let { if (it == -1) 0 else it + 1 }
            val (aboveBody, aboveCr) = splitTrailingCr(text.substring(aboveStart, blockStart - 1))
            (text.substring(0, aboveStart) + blockBody + aboveCr + "\n" + aboveBody + blockCr + text.substring(blockEnd)) to
                -(aboveBody.length + aboveCr.length + 1)
        } else {
            if (blockEnd == text.length) return null
            // blockEnd is the newline that ends the block.
            val belowEnd = text.indexOf('\n', blockEnd + 1).let { if (it == -1) text.length else it }
            val (belowBody, belowCr) = splitTrailingCr(text.substring(blockEnd + 1, belowEnd))
            (text.substring(0, blockStart) + belowBody + blockCr + "\n" + blockBody + belowCr + text.substring(belowEnd)) to
                (belowBody.length + blockCr.length + 1)
        }
        // A selection that took the block's own line break ends one past the
        // block. Moved to the bottom, the block has no line break after it,
        // so that end would point past the text.
        return TextFieldValue(
            text = updated,
            selection = TextRange(
                (value.selection.start + shift).coerceIn(0, updated.length),
                (value.selection.end + shift).coerceIn(0, updated.length)
            )
        )
    }

    /** A line split into its text and the `\r` of a `\r\n` break after it, if any. */
    private fun splitTrailingCr(line: String): Pair<String, String> =
        if (line.endsWith('\r')) line.dropLast(1) to "\r" else line to ""

    /** Whether [moveLines] in that direction would change anything. */
    fun canMoveLines(value: TextFieldValue, up: Boolean): Boolean {
        val (blockStart, blockEnd) = selectionLineRange(value)
        return if (up) blockStart > 0 else blockEnd < value.text.length
    }

    /** Insert a horizontal rule on its own line. */
    fun horizontalRule(value: TextFieldValue): TextFieldValue {
        val (lineStart, line) = currentLine(value)
        val before = if (lineStart == 0 || value.text.getOrNull(lineStart - 1) == '\n') "" else "\n"
        val after = "\n"
        val insertion = if (line.isBlank()) "${before}---$after" else "\n---$after"
        val cursor = value.selection.max
        val updated = value.text.substring(0, cursor) + insertion + value.text.substring(cursor)
        return value.copy(text = updated, selection = TextRange(cursor + insertion.length))
    }

    /**
     * Insert a two-column GFM table below the line the caret is on.
     *
     * Input: the field value, caret anywhere, and the header labels. Output:
     * the value with [tableTemplate] inserted as its own block, caret inside
     * the first header cell so the first thing typed names a column.
     *
     * Why its own block, with a blank line: a GFM table cannot interrupt a
     * paragraph, so a skeleton appended straight under a line of prose renders
     * as literal pipes — the exact failure a beginner reaching for this button
     * has no way to diagnose. `/table` never met it because that command always
     * runs on a line holding nothing but the query; a panel tap can land
     * mid-sentence, so the insertion point is the end of the caret's line
     * rather than the caret itself, and the separating newlines are computed
     * from what is actually there.
     */
    fun table(value: TextFieldValue, headers: TableHeaders = TableHeaders.ENGLISH): TextFieldValue {
        val at = blockInsertPoint(value)
        val leading = blockLeading(value.text, at)
        val trailing = blockTrailing(value.text, at)
        val insertion = leading + tableTemplate(headers) + trailing
        val updated = value.text.substring(0, at) + insertion + value.text.substring(at)
        return value.copy(
            text = updated,
            selection = TextRange(at + leading.length + TABLE_CARET_OFFSET)
        )
    }

    /**
     * Whether [callout] would refuse [value]: the selection's lines already
     * hold a callout, and wrapping them would nest one in another. The editor
     * asks first so the refusal can be said rather than look like a dropped
     * tap (#262).
     */
    fun calloutWouldNest(value: TextFieldValue): Boolean {
        if (value.selection.collapsed) return false
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = value.text.substring(blockStart, blockEnd)
        return block.isNotBlank() && calloutHeadPattern.containsMatchIn(block)
    }

    /**
     * Insert a `> [!NOTE]` callout, or turn the selected lines into one.
     *
     * Input: the field value. Output: with a selection, the selected lines
     * wrapped in a callout and left selected; without one, an empty callout as
     * its own block with the caret on its body line.
     *
     * Why the selection case exists at all: "I wrote this paragraph, make it a
     * note" is the way the construct is reached in practice, and the
     * alternative — dropping an empty callout after the selection and leaving
     * the user to re-type the text — is worse than doing nothing. The block
     * separation is the same rule [table] uses and for the same reason: a
     * blockquote glued to the line above is swallowed into that paragraph.
     */
    fun callout(value: TextFieldValue): TextFieldValue {
        val (blockStart, blockEnd) = selectionLineRange(value)
        val block = value.text.substring(blockStart, blockEnd)
        if (!value.selection.collapsed && block.isNotBlank()) {
            // Wrapping a callout in a callout is a mis-tap every time, and the
            // `> > [!NOTE]` it would produce is exactly the broken syntax a
            // beginner cannot unpick. Leave the text alone instead; the editor
            // says why through [calloutWouldNest].
            if (calloutHeadPattern.containsMatchIn(block)) return value
            val quoted = block.split("\n").joinToString("\n") { line -> "> $line" }
            val leading = blockLeading(value.text, blockStart)
            val trailing = blockTrailing(value.text, blockEnd)
            val body = CALLOUT_HEAD + "\n" + quoted
            val updated = value.text.substring(0, blockStart) +
                leading + body + trailing +
                value.text.substring(blockEnd)
            val start = blockStart + leading.length
            return value.copy(text = updated, selection = TextRange(start, start + body.length))
        }

        val at = blockInsertPoint(value)
        val leading = blockLeading(value.text, at)
        val trailing = blockTrailing(value.text, at)
        val insertion = leading + CALLOUT_TEMPLATE + trailing
        val updated = value.text.substring(0, at) + insertion + value.text.substring(at)
        return value.copy(
            text = updated,
            selection = TextRange(at + leading.length + CALLOUT_TEMPLATE.length)
        )
    }

    /** Wrap selection in a fenced code block, or insert an empty one. */
    fun codeBlock(value: TextFieldValue): TextFieldValue {
        val selected = selectedText(value)
        val cursor = value.selection.max
        val prefix = if (cursor == 0 || value.text.getOrNull(cursor - 1) == '\n') "" else "\n"
        return if (selected.isBlank()) {
            val insertion = "${prefix}```\n\n```\n"
            val newCursor = value.selection.min + prefix.length + 4 // after "```\n"
            val updated = value.text.replaceRange(value.selection.min, value.selection.max, insertion)
            value.copy(text = updated, selection = TextRange(newCursor))
        } else {
            val replacement = "${prefix}```\n$selected\n```\n"
            replaceSelection(value, replacement)
        }
    }

    /**
     * [value] to show, and — when it differs from what the keyboard actually sent
     * — [staleEcho], the exact value a keyboard resending its own now-stale
     * pre-continuation copy on a later callback would reproduce (#447), confirmed
     * against a real device. See [applyAutoContinuation].
     *
     * The caller round-trips a whole [AutoContinuationResult] back in as the next
     * call's `pendingGuard`: [value] doubles as the `old` a later call must see,
     * and [staleEcho] as the `new` it must see, for that later callback to be
     * recognized as the same echo rather than a real edit. That symmetry is
     * deliberate — [value] is guaranteed to equal what this function returns as
     * `value` at the moment [staleEcho] is set alongside it, so there is nothing
     * for a separate "expected current" field to say that [value] does not
     * already say.
     *
     * The `old`-side check is what guards the other direction: if the field has
     * since changed through anything other than that one callback (undo, a
     * formatting shortcut, switching notes), the caller's `old` on the next call
     * no longer matches [value], and the echo stops being recognized. Without
     * that check, a later, unrelated edit that happened to reproduce [staleEcho]'s
     * text by coincidence would be swallowed instead of applied.
     */
    data class AutoContinuationResult(val value: TextFieldValue, val staleEcho: TextFieldValue?)

    /**
     * Text and cursor position, ignoring [TextFieldValue.composition] — which
     * `TextFieldValue.equals` otherwise compares too. Composition is set by the
     * platform/IME, not by Markleaf, and can legitimately differ between two
     * callbacks that describe the same logical content and caret (a keyboard's
     * delayed echo re-opening a composing region the original edit didn't have,
     * for instance) — comparing it here would make [applyAutoContinuation]'s echo
     * check fail to recognize a real echo and reproduce #447 for that keyboard.
     */
    private fun TextFieldValue.sameContentAs(other: TextFieldValue) =
        text == other.text && selection == other.selection

    /**
     * If [old] -> [new] looks like a single Enter key press at the end of a list /
     * checklist / blockquote / ordered-list line, continue the prefix on the new
     * line, or remove a stale empty prefix from the previous line. Returns [new]
     * unchanged (with no pending echo) when no continuation rule applies.
     *
     * Some IMEs — SwiftKey, confirmed against a real device via `adb logcat` (#447)
     * — resend their own pre-continuation copy of the text in a *second* callback,
     * one step behind Markleaf's own edit: [old] arrives as the continuation this
     * function just produced, and [new] arrives as the plain-newline text that led
     * to it, as if the continuation had never been added. Content alone can't tell
     * that apart from a deliberate matching edit, so [pendingGuard] — round-tripped
     * through the caller's own state across calls — does instead: a keyboard's echo
     * reproduces a value this function itself handed back as `new` on the
     * immediately preceding call; a real edit is the keyboard reacting to text the
     * keyboard has not seen yet, and normally can't.
     *
     * "Normally" is doing real work in that sentence: a single edit that happens
     * to delete exactly an auto-inserted prefix in one keyboard-batched callback
     * (a swipe-to-delete gesture, say, rather than one backspace per character)
     * is indistinguishable from the echo by content alone, and is swallowed the
     * same way. Accepted rather than chased further — it is narrow (needs an
     * exact byte-for-byte, cursor-for-cursor match against a guard that is only
     * ever live for one callback at a time), and self-corrects on the very next
     * keystroke, which will not reproduce the same stale pair and so drops the
     * guard normally.
     *
     * [indentParagraphs] is the "Indent new paragraphs" setting (#543): Enter on
     * a line of plain text starts the next line with [PARAGRAPH_INDENT], and
     * Enter on a line holding only that indent takes it away again, the way an
     * empty list item ends the list. It is the last rule, so lists and quotes
     * keep their own; see [isParagraphLine] for what else it leaves alone.
     */
    fun applyAutoContinuation(
        old: TextFieldValue,
        new: TextFieldValue,
        pendingGuard: AutoContinuationResult?,
        indentParagraphs: Boolean = false
    ): AutoContinuationResult {
        val staleEcho = pendingGuard?.staleEcho
        if (staleEcho != null && old.sameContentAs(pendingGuard.value) && new.sameContentAs(staleEcho)) {
            // The keyboard is replaying the pre-continuation text it sent last
            // time, unaware Markleaf already turned that into `old`. Keep `old`
            // and keep guarding it — the same stale echo can arrive more than once.
            return AutoContinuationResult(old, staleEcho)
        }

        if (new.text.length != old.text.length + 1) return AutoContinuationResult(new, null)
        val cursor = new.selection.start
        if (cursor < 1 || cursor > new.text.length) return AutoContinuationResult(new, null)
        if (new.text[cursor - 1] != '\n') return AutoContinuationResult(new, null)

        val prevLineStart = new.text.lastIndexOf('\n', cursor - 2).let { if (it == -1) 0 else it + 1 }
        val prevLine = new.text.substring(prevLineStart, cursor - 1)

        tableRowEnter(new, prevLineStart, cursor)?.let { return AutoContinuationResult(it, new) }

        val continuation = continuationFor(prevLine)
            // Gated before the call: it scans the note for fences, which a user
            // with the setting off should not pay for on every Enter (#556 review).
            ?: (if (indentParagraphs) paragraphContinuation(new.text, prevLineStart, prevLine) else null)
            ?: return AutoContinuationResult(new, null)

        val result = if (continuation.bodyEmpty) {
            // Remove the bare prefix from the previous line, keep the newline.
            val updated = new.text.substring(0, prevLineStart) + new.text.substring(cursor - 1)
            val delta = (cursor - 1) - prevLineStart // chars removed
            val newCursor = (cursor - delta).coerceAtLeast(0)
            new.copy(text = updated, selection = TextRange(newCursor))
        } else {
            val insertion = continuation.nextPrefix
            val updated = new.text.substring(0, cursor) + insertion + new.text.substring(cursor)
            new.copy(text = updated, selection = TextRange(cursor + insertion.length))
        }
        return AutoContinuationResult(result, new)
    }

    private data class Continuation(val nextPrefix: String, val bodyEmpty: Boolean)

    private val tableRowStart = Regex("""^ {0,3}\|""")
    private val tableRowLine = Regex("""^( {0,3})\|.*\|\s*$""")
    private val tableRowClose = Regex("""^\s*\|?\s*$""")
    private val tableDelimiterCell = Regex("""^\s*:?-+:?\s*$""")

    /**
     * What [new] becomes when its last typed character is an Enter at the end
     * of a table body row (or of the delimiter row): an empty row with as many
     * cells, the way Enter carries a list on (#770). `null` when no table rule
     * applies. The caret lands in the new row's first cell, as it does in the
     * skeleton `/table` inserts.
     *
     * The end of a row starts inside its last cell, after the cell's text:
     * that is where the caret is when the cell has just been typed, with the
     * closing `|` still ahead of it. Asking for the caret to be moved past the
     * `|` first would leave the rule out of reach while filling in a table.
     *
     * An empty row counts as a whole, wherever in it the caret is. This rule
     * itself puts the caret in the first cell, so a second Enter comes from
     * there, and splitting the row at that point takes the table apart. As the
     * last row it ends the table, like an empty list item ends the list. With
     * rows below, another empty row is added instead, since taking the row out
     * would split the table in two.
     *
     * Left alone: Enter further inside a row with text, which splits that
     * text; the header row, where a new row would sit between the header and
     * the delimiter; and a table inside a fenced code block.
     */
    private fun tableRowEnter(new: TextFieldValue, rowStart: Int, cursor: Int): TextFieldValue? {
        val beforeCaret = new.text.substring(rowStart, cursor - 1)
        // Checked first: what follows copies the note and scans it for fences,
        // which Enter on an ordinary line should not pay for.
        if (!tableRowStart.containsMatchIn(beforeCaret)) return null

        // The note as it was before the Enter, so the row is read in one piece.
        val text = new.text.removeRange(cursor - 1, cursor)
        val rowEnd = text.indexOf('\n', rowStart).let { if (it < 0) text.length else it }
        val row = text.substring(rowStart, rowEnd)
        val indent = tableRowLine.matchEntire(row)?.groupValues?.get(1) ?: return null
        if (row.trimEnd().endsWith("\\|")) return null

        val cells = tableCells(row)
        val empty = cells.all { it.isBlank() }
        if (!empty && !tableRowClose.matches(text.substring(cursor - 1, rowEnd))) return null
        if (!isBelowDelimiterRow(text, rowStart)) return null
        if (FencedCodeBlocks.ranges(text).any { rowStart in it }) return null

        if (empty && !hasTableRowAt(text, rowEnd + 1)) {
            return new.copy(
                text = text.substring(0, rowStart) + "\n" + text.substring(rowEnd),
                selection = TextRange(rowStart + 1)
            )
        }
        val newRow = indent + "|" + "  |".repeat(cells.size)
        return new.copy(
            text = text.substring(0, rowEnd) + "\n" + newRow + text.substring(rowEnd),
            selection = TextRange(rowEnd + 1 + indent.length + TABLE_CARET_OFFSET)
        )
    }

    /**
     * Whether the table goes on in the line starting at [start]. Any `|` counts,
     * not only [tableRowLine]: a body row may leave out its outer pipes, and
     * taking such a line for the end of the table cuts it off from the rest.
     */
    private fun hasTableRowAt(text: String, start: Int): Boolean {
        if (start > text.length) return false
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        return '|' in text.substring(start, end)
    }

    /**
     * Whether the table row starting at [lineStart] is the delimiter row or
     * one below it: walking up through the unbroken run of `|` lines meets a
     * delimiter row before it runs out.
     */
    private fun isBelowDelimiterRow(text: String, lineStart: Int): Boolean {
        var start = lineStart
        while (true) {
            val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
            val row = text.substring(start, end)
            if (!tableRowLine.matches(row)) return false
            val cells = tableCells(row)
            if (cells.isNotEmpty() && cells.all { tableDelimiterCell.matches(it) }) return true
            if (start == 0) return false
            start = text.lastIndexOf('\n', start - 2).let { if (it < 0) 0 else it + 1 }
        }
    }

    /** The cells of a `| a | b |` row, split on the pipes a `\` does not escape. */
    private fun tableCells(row: String): List<String> {
        val inner = row.trim().removePrefix("|").removeSuffix("|")
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var i = 0
        while (i < inner.length) {
            val c = inner[i]
            if (c == '\\' && i + 1 < inner.length) {
                cell.append(c).append(inner[i + 1])
                i += 2
                continue
            }
            if (c == '|') {
                cells += cell.toString()
                cell.clear()
            } else {
                cell.append(c)
            }
            i++
        }
        cells += cell.toString()
        return cells
    }

    /** Two ideographic spaces (U+3000), the first-line indent of Chinese prose (#543). */
    const val PARAGRAPH_INDENT = "\u3000\u3000"

    private val headingLine = Regex("""^ {0,3}#{1,6}(\s|$)""")
    private val thematicBreak = Regex("""^ {0,3}([-*_])( *\1){2,} *$""")

    /**
     * The paragraph rule for [line], starting at [lineStart] in [text]. Nothing
     * in a fenced block is touched — the fence lines, the code, and even a
     * line that is exactly the indent, which there is code to keep rather than
     * an indent to take back. Which lines are code is [FencedCodeBlocks]'s
     * answer, the one the editor's highlighting already shows; counting fence
     * lines here instead got a ``` inside a ~~~ block and an inline ```code```
     * line wrong (#556 review).
     */
    private fun paragraphContinuation(text: String, lineStart: Int, line: String): Continuation? {
        if (FencedCodeBlocks.ranges(text).any { lineStart in it }) return null
        if (line == PARAGRAPH_INDENT) return Continuation(PARAGRAPH_INDENT, bodyEmpty = true)
        if (!isParagraphLine(line)) return null
        return Continuation(PARAGRAPH_INDENT, bodyEmpty = false)
    }

    /**
     * Whether [line], outside any fenced block, is plain paragraph text the
     * next line should be indented after. Not a blank line, a heading, a table
     * row or a thematic break, and not a line starting with an ASCII space or
     * tab: that is indented code, or the inside of a list item — including a
     * code block fenced inside one (`- ```), which [FencedCodeBlocks] does not
     * look for. Prose this rule is for starts with the indent itself or a
     * character. Lists and quotes never get here: their own rules match first.
     */
    private fun isParagraphLine(line: String): Boolean {
        if (line.isBlank()) return false
        if (line[0] == ' ' || line[0] == '\t') return false
        if (headingLine.containsMatchIn(line)) return false
        if (line.startsWith("|")) return false
        return !thematicBreak.matches(line)
    }

    private fun continuationFor(line: String): Continuation? {
        // Checklist: `- [ ] body` / `- [x] body`
        val checklist = Regex("""^(\s*)([-*+])\s\[[ xX]]\s(.*)$""").matchEntire(line)
        if (checklist != null) {
            val indent = checklist.groupValues[1]
            val marker = checklist.groupValues[2]
            val body = checklist.groupValues[3]
            return Continuation(
                nextPrefix = "$indent$marker [ ] ",
                bodyEmpty = body.isEmpty()
            )
        }
        // Bullet: `- body` / `* body` / `+ body`
        val bullet = Regex("""^(\s*)([-*+])\s(.*)$""").matchEntire(line)
        if (bullet != null) {
            val indent = bullet.groupValues[1]
            val marker = bullet.groupValues[2]
            val body = bullet.groupValues[3]
            return Continuation(
                nextPrefix = "$indent$marker ",
                bodyEmpty = body.isEmpty()
            )
        }
        // Numbered checklist: `1. [ ] body` -> `2. [ ] `. Without this the
        // ordered branch below continued it as `2. `, dropping the box the
        // preview draws for a numbered task (review of #494).
        val orderedChecklist = Regex("""^(\s*)(\d+)\.\s\[[ xX]]\s(.*)$""").matchEntire(line)
        if (orderedChecklist != null) {
            val indent = orderedChecklist.groupValues[1]
            val n = orderedChecklist.groupValues[2].toIntOrNull() ?: 1
            return Continuation(
                nextPrefix = "$indent${n + 1}. [ ] ",
                bodyEmpty = orderedChecklist.groupValues[3].isEmpty()
            )
        }
        // Ordered: `1. body` -> `2. body`
        val ordered = Regex("""^(\s*)(\d+)\.\s(.*)$""").matchEntire(line)
        if (ordered != null) {
            val indent = ordered.groupValues[1]
            val n = ordered.groupValues[2].toIntOrNull() ?: 1
            val body = ordered.groupValues[3]
            return Continuation(
                nextPrefix = "$indent${n + 1}. ",
                bodyEmpty = body.isEmpty()
            )
        }
        // Blockquote: `> body`
        val quote = Regex("""^(\s*)(>+)\s(.*)$""").matchEntire(line)
        if (quote != null) {
            val indent = quote.groupValues[1]
            val markers = quote.groupValues[2]
            val body = quote.groupValues[3]
            return Continuation(
                nextPrefix = "$indent$markers ",
                bodyEmpty = body.isEmpty()
            )
        }
        return null
    }

    private fun toggleLinePrefix(
        value: TextFieldValue,
        existing: Regex,
        prefix: String
    ): TextFieldValue {
        val (lineStart, line) = currentLine(value)
        val match = existing.find(line)
        return if (match != null) {
            val removeLen = match.value.length
            val updated = value.text.substring(0, lineStart) + value.text.substring(lineStart + removeLen)
            val newCursor = (value.selection.max - removeLen).coerceAtLeast(lineStart)
            value.copy(text = updated, selection = TextRange(newCursor))
        } else {
            insertAtLineStart(value, prefix)
        }
    }

    private fun currentLine(value: TextFieldValue): Pair<Int, String> {
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        // Not `(cursor - 1).coerceAtLeast(0)`: with the caret at 0 of a note
        // that starts with a blank line, that looked at the `\n` at 0 and put
        // the line start after the caret. Bold/italic/strike/code then took
        // `substring(0, -1)` and crashed (#626), and Checkbox or Heading acted
        // on the second line. A negative start finds nothing, which is line 0.
        val lineStart = value.text.lastIndexOf('\n', cursor - 1)
            .let { if (it == -1) 0 else it + 1 }
        val nextNewline = value.text.indexOf('\n', lineStart)
        val lineEnd = if (nextNewline == -1) value.text.length else nextNewline
        return lineStart to value.text.substring(lineStart, lineEnd)
    }

    /**
     * The whole-line span a selection (or caret) touches.
     *
     * Input: the field value. Output: (start of the first line touched, end of
     * the last).
     *
     * An exclusive endpoint sitting at column 0 belongs to the line that just
     * ended, not the one starting there: selecting `one\n` in `one\ntwo` used to
     * expand to cover `two`, which the user never selected, so Callout quoted a
     * line that was not in the selection and Tab indented it. Found by the
     * Codex review on #390.
     */
    private fun selectionLineRange(value: TextFieldValue): Pair<Int, Int> {
        val text = value.text
        val selStart = value.selection.min.coerceIn(0, text.length)
        var selEnd = value.selection.max.coerceIn(0, text.length)
        if (selEnd > selStart && text.getOrNull(selEnd - 1) == '\n') selEnd--
        // At offset 0 there is nothing before the caret to search. Searching
        // from 0 anyway found a newline *at* 0 in a note that opens with an
        // empty line, put the block's start after its end, and Tab threw on
        // the substring (#589).
        val blockStart = if (selStart == 0) {
            0
        } else {
            text.lastIndexOf('\n', selStart - 1).let { if (it == -1) 0 else it + 1 }
        }
        val nextNewline = text.indexOf('\n', selEnd)
        val blockEnd = if (nextNewline == -1) text.length else nextNewline
        return blockStart to blockEnd
    }

    /**
     * Where a block-level construct should be inserted for the current caret:
     * the end of the line it sits on, or the end of the selection's last line.
     *
     * Inserting at the caret would split a word in half; a block belongs after
     * the line, not inside it.
     *
     * The exception is a line holding nothing but spaces or tabs. [blockLeading]
     * reads through that whitespace to decide the separator, so inserting after
     * it would leave the indentation in front of the template — and four spaces
     * or one tab turn the table or callout into an indented code block, which
     * is not the construct the button promises. Insert where the indentation
     * starts instead, and it ends up harmlessly after the block. Found by the
     * Codex review on #390.
     *
     * The other exception is a line inside a construct that a blank line would
     * cut in two: a table, a blockquote or callout, a fenced code block. With
     * the caret in a table's header row, inserting after that line put the new
     * skeleton between the header and its `| --- |` row, and neither table
     * rendered as before (#262, v2.73.0). There the insertion moves to the end
     * of the construct. Prose keeps the line rule on purpose: a note written
     * with single line breaks is one long paragraph to Markdown, and moving the
     * table to its end could put it a screen away from where the user tapped.
     */
    private fun blockInsertPoint(value: TextFieldValue): Int {
        val text = value.text
        val end = selectionLineRange(value).second
        // `end == 0` means the caret is on an empty first line of a note that
        // opens with a newline. Deriving lineStart from `end - 1` there lands
        // past `end` and the substring below throws, so short-circuit it.
        val lineStart = if (end == 0) {
            0
        } else {
            text.lastIndexOf('\n', end - 1).let { if (it == -1) 0 else it + 1 }
        }
        if (text.substring(lineStart, end).isBlank()) return lineStart
        return endOfEnclosingConstruct(text, lineStart, end)
    }

    /**
     * Where the table, quote or code fence holding the line [lineStart] until
     * [lineEnd] ends, or [lineEnd] itself when the line is prose.
     */
    private fun endOfEnclosingConstruct(text: String, lineStart: Int, lineEnd: Int): Int {
        // A fence holds blank lines of its own, so it ends at its closing fence
        // (or at the end of the note when nothing closes it), not at a blank line.
        FencedCodeBlocks.ranges(text).firstOrNull { lineStart in it }?.let { return it.last + 1 }

        // The run of non-blank lines around the caret's line: one block to Markdown.
        var runStart = lineStart
        while (runStart > 0) {
            val previousStart = text.lastIndexOf('\n', runStart - 2).let { if (it == -1) 0 else it + 1 }
            if (text.substring(previousStart, runStart - 1).isBlank()) break
            runStart = previousStart
        }
        var runEnd = lineEnd
        while (runEnd < text.length) {
            val nextEnd = text.indexOf('\n', runEnd + 1).let { if (it == -1) text.length else it }
            if (text.substring(runEnd + 1, nextEnd).isBlank()) break
            runEnd = nextEnd
        }
        val run = text.substring(runStart, runEnd)
        val isQuote = quoteLine.containsMatchIn(text.substring(lineStart, lineEnd))
        // A table cannot interrupt a paragraph, so a run holding a delimiter
        // row is a table from its first line — a plain line under the rows is
        // read as one more row, which is why the whole run counts.
        // The pipe check keeps a setext underline or a `---` rule out of it.
        val isTable = run.lineSequence().any { '|' in it && tableDelimiterRow.matches(it) }
        return if (isQuote || isTable) runEnd else lineEnd
    }

    private val quoteLine = Regex("""^ {0,3}>""")
    private val tableDelimiterRow = Regex("""^ {0,3}\|?\s*:?-+:?\s*(\|\s*:?-+:?\s*)*\|?\s*$""")

    /**
     * Newlines needed before [at] so a block starting there begins a new block.
     *
     * Trailing spaces and tabs are ignored when looking backwards, because a
     * line of nothing but whitespace is a blank line to Markdown and should not
     * earn an extra one.
     */
    private fun blockLeading(text: String, at: Int): String {
        val before = text.substring(0, at.coerceIn(0, text.length)).trimEnd(' ', '\t')
        return when {
            before.isEmpty() -> ""
            before.endsWith("\n\n") -> ""
            before.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
    }

    /**
     * Newlines needed after [at] so whatever follows is not absorbed by the
     * block just inserted — a plain line under a table row is read as another
     * row, and under a blockquote as more of the quote.
     */
    private fun blockTrailing(text: String, at: Int): String {
        val after = text.substring(at.coerceIn(0, text.length))
        return when {
            after.isEmpty() -> ""
            after.startsWith("\n\n") -> ""
            after.startsWith("\n") -> "\n"
            else -> "\n\n"
        }
    }

    fun findWordAtCursor(text: String, cursor: Int): TextRange {
        if (text.isEmpty() || cursor < 0 || cursor > text.length) return TextRange(cursor)

        // 단어 경계로 삼지 않을 문자(알파벳, 숫자, 한글 등 다국어 지원)
        // 공백, 줄바꿈, 마크다운 제어 문자(*, ~, `, _) 등은 단어 경계로 취급
        val isWordChar = { char: Char ->
            char.isLetterOrDigit() && char != '*' && char != '~' && char != '`' && char != '_'
        }

        // 1. 커서 오른쪽 문자가 단어 문자인 경우 -> 그 단어를 탐색
        if (cursor < text.length && isWordChar(text[cursor])) {
            var start = cursor
            while (start > 0 && isWordChar(text[start - 1])) {
                start--
            }
            var end = cursor
            while (end < text.length && isWordChar(text[end])) {
                end++
            }
            return TextRange(start, end)
        }

        // 2. 커서가 맨 끝이고 왼쪽 문자가 단어 문자인 경우 -> 그 단어를 탐색
        if (cursor == text.length && cursor > 0 && isWordChar(text[cursor - 1])) {
            var start = cursor - 1
            while (start > 0 && isWordChar(text[start - 1])) {
                start--
            }
            return TextRange(start, cursor)
        }

        // 3. 그 외의 경우 (공백 위이거나 단어 문자가 아닌 곳) -> collapsed
        return TextRange(cursor)
    }

    private fun wrapSelection(
        value: TextFieldValue,
        before: String,
        after: String,
        placeholder: String
    ): TextFieldValue {
        val text = value.text
        val start = value.selection.min
        val end = value.selection.max
        val isCollapsed = value.selection.collapsed

        // Case 1: 선택 범위가 존재하는 경우
        if (!isCollapsed) {
            val selected = text.substring(start, end)

            // Case 1-A: 선택 텍스트 자체가 이미 마커로 감싸인 경우 (예: **hello**) -> Unwrap
            if (selected.length >= (before.length + after.length) &&
                selected.startsWith(before) && selected.endsWith(after)
            ) {
                val unwrapped = selected.substring(before.length, selected.length - after.length)
                val updatedText = text.replaceRange(start, end, unwrapped)
                return value.copy(
                    text = updatedText,
                    selection = TextRange(start, start + unwrapped.length)
                )
            }

            // Case 1-B: 선택 영역 바로 바깥에 마커가 감싸고 있는 경우 (예: **[hello]**) -> Unwrap
            if (start >= before.length && end <= text.length - after.length) {
                val prefix = text.substring(start - before.length, start)
                val suffix = text.substring(end, end + after.length)
                if (prefix == before && suffix == after) {
                    val updatedText = text.removeRange(end, end + after.length)
                                          .removeRange(start - before.length, start)
                    val newStart = start - before.length
                    val newEnd = end - before.length
                    return value.copy(
                        text = updatedText,
                        selection = TextRange(newStart, newEnd)
                    )
                }
            }

            // Case 1-C: 감싸여 있지 않음 -> Wrap
            val replacement = "$before$selected$after"
            val updatedText = text.replaceRange(start, end, replacement)
            return value.copy(
                text = updatedText,
                selection = TextRange(start, start + replacement.length)
            )
        }

        // Case 2: 선택 범위가 없고 커서만 있는 경우 (Collapsed)
        val (lineStart, lineText) = currentLine(value)
        val relativeCursor = start - lineStart

        // Case 2-A: 커서 주변이 이미 마커로 감싸여 있는지 체크 (예: **hel|lo**) -> Unwrap
        val prefixCount = countOccurrences(lineText.substring(0, relativeCursor), before)
        val isInsideMarker = prefixCount % 2 != 0

        if (isInsideMarker) {
            val prefixIndex = lineText.lastIndexOf(before, relativeCursor - 1)
            val suffixIndex = lineText.indexOf(after, relativeCursor)

            if (prefixIndex != -1 && suffixIndex != -1 && prefixIndex < suffixIndex) {
                val innerText = lineText.substring(prefixIndex + before.length, suffixIndex)
                if (!innerText.contains(before) && !innerText.contains(after)) {
                    val absolutePrefix = lineStart + prefixIndex
                    val absoluteSuffix = lineStart + suffixIndex

                    val updatedText = text.removeRange(absoluteSuffix, absoluteSuffix + after.length)
                                          .removeRange(absolutePrefix, absolutePrefix + before.length)

                    val newCursor = if (start < absoluteSuffix) {
                        start - before.length
                    } else {
                        start - before.length - after.length
                    }.coerceAtLeast(0)

                    return value.copy(
                        text = updatedText,
                        selection = TextRange(newCursor)
                    )
                }
            }
        }

        // Case 2-B: 언랩 대상이 아님 -> 스마트 주변 단어 탐색 및 Wrap
        val wordRange = findWordAtCursor(text, start)
        if (!wordRange.collapsed) {
            val word = text.substring(wordRange.min, wordRange.max)
            val replacement = "$before$word$after"
            val updatedText = text.replaceRange(wordRange.min, wordRange.max, replacement)

            val relativeOffset = start - wordRange.min
            val newCursor = wordRange.min + before.length + relativeOffset
            return value.copy(
                text = updatedText,
                selection = TextRange(newCursor)
            )
        }

        // Case 2-C: 주변에 유효한 단어도 없음 -> 기존 Fallback
        val body = placeholder
        val replacement = "$before$body$after"
        val updatedText = text.replaceRange(start, start, replacement)
        val newCursor = start + before.length
        return value.copy(
            text = updatedText,
            selection = TextRange(newCursor)
        )
    }

    private fun countOccurrences(text: String, sub: String): Int {
        if (sub.isEmpty()) return 0
        var count = 0
        var idx = 0
        while (true) {
            idx = text.indexOf(sub, idx)
            if (idx == -1) break
            count++
            idx += sub.length
        }
        return count
    }

    private fun insertAtLineStart(value: TextFieldValue, prefix: String): TextFieldValue {
        val start = value.selection.min
        val lineStart = value.text.lastIndexOf('\n', start.coerceAtMost(value.text.length) - 1)
            .let { if (it == -1) 0 else it + 1 }
        val updated = value.text.substring(0, lineStart) + prefix + value.text.substring(lineStart)
        val cursor = value.selection.max + prefix.length
        return value.copy(text = updated, selection = TextRange(cursor))
    }

    private fun replaceSelection(
        value: TextFieldValue,
        replacement: String,
        cursorOffset: Int = replacement.length
    ): TextFieldValue {
        val start = value.selection.min
        val end = value.selection.max
        val updated = value.text.replaceRange(start, end, replacement)
        return value.copy(
            text = updated,
            selection = TextRange(start + cursorOffset)
        )
    }

    private fun selectedText(value: TextFieldValue): String {
        val start = value.selection.min
        val end = value.selection.max
        return value.text.substring(start, end)
    }
}
