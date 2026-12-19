package com.markleaf.notes.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.markleaf.notes.core.markdown.preview.findOccurrences
import com.markleaf.notes.data.settings.OpenNotesAt
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.util.TagParser
import kotlin.math.ceil
import kotlin.math.max

internal const val MAX_WIKILINK_SUGGESTIONS = 8
internal const val MAX_TAG_SUGGESTIONS = 8

/**
 * How long the note has to sit still before its position is written (#214).
 * Long enough that typing a paragraph costs one write rather than dozens,
 * short enough that putting the phone down mid-note records where you were.
 */
internal const val POSITION_WRITE_DEBOUNCE_MS = 1_000L
internal const val SAVE_DEBOUNCE_MS = 1_000L

/**
 * How long the note-open path waits for DataStore before opening on defaults.
 *
 * Generous rather than tight: the read normally completes in milliseconds, and
 * a device slow enough to need a second is a device where opening on the wrong
 * mode is worse than waiting. This is a stuck-forever guard, not a latency
 * budget (#204).
 */
internal const val SETTINGS_READ_TIMEOUT_MS = 2_000L

/**
 * Whether a note opens in preview: only when the setting is on *and* the note
 * has something to preview.
 *
 * The content check is not a nicety. A brand-new note is created first and then
 * opened with a real id (the FAB path in `MarkleafNavHost`), so the id alone
 * cannot tell a new note from an existing one — without this an empty note
 * would land in preview with no editor and no keyboard, and "new notes still
 * open for editing" would be broken (#200).
 *
 * Extracted so that rule has a test rather than living only in a load effect
 * that needs a device to exercise (#204).
 */
internal fun opensInPreview(openNotesInPreview: Boolean, content: String): Boolean =
    openNotesInPreview && content.isNotEmpty()

/** What "Start new notes with a heading" puts in an empty note (#544). */
internal const val NEW_NOTE_HEADING_SEED = "# "

/**
 * The text an opening note shows in place of [content], or null to show the
 * note as stored.
 *
 * Only an empty note gets the heading, which is how a new note is told apart
 * here: like [opensInPreview], the editor only sees an id. An existing note
 * that is empty has nothing to lose to a heading either, and it is discarded on
 * leaving if nothing is typed. The seed is shown, not saved — the note stays
 * empty in the database until the first keystroke, so opening and leaving
 * changes nothing.
 */
internal fun newNoteSeed(content: String, startWithHeading: Boolean): String? =
    if (startWithHeading && content.isEmpty()) NEW_NOTE_HEADING_SEED else null

/**
 * Whether [note] is one the new-note flow has just made, and so the only kind
 * "Start new notes with a heading" may seed (#547 review). An empty note is not
 * enough: one imported empty from the sync folder (`lastImportedAt` set), or a
 * blank note someone pinned, archived or locked, is a note they kept, and the
 * setting promises existing notes are not changed. A note never saved since it
 * was created still has `createdAt == updatedAt`, which every creation path
 * sets from a single clock read.
 */
internal fun isJustCreated(note: Note): Boolean =
    note.lastImportedAt == null && !note.pinned && !note.archived && !note.locked &&
        note.createdAt == note.updatedAt

/**
 * Whether a save from this editor visit leaves the note's file name as it is.
 *
 * "Keep file names" names a file after the title once (#429). The file is
 * created by the first autosave, though, a second after the first keystroke,
 * so keeping that name froze whatever the first line held at that moment: a
 * pause after "Gro" left a note titled "Groceries" in `Gro.md`. So the visit
 * that created the note ([createdThisVisit], see [isJustCreated]) lets the name
 * follow the title as it is written, and from the next visit on it stays.
 */
internal fun keepsFileName(keepFileNames: Boolean, createdThisVisit: Boolean): Boolean =
    keepFileNames && !createdThisVisit

/**
 * The editor's text as the note it stands for: an untouched seed is the
 * editor's own, not the user's, so it reads as the empty note it was put into.
 * Autosave stores this and the live refresh (#428) weighs it, so the seed is
 * never written — not even after typing and deleting back to it — and an import
 * arriving while it is on screen is not refused as if it were an unsaved edit
 * (#547 review). A `# ` the note already held is text like any other.
 */
internal fun storedText(text: String, seededThisVisit: Boolean): String =
    if (seededThisVisit && text == NEW_NOTE_HEADING_SEED) "" else text

/**
 * Whether the note holds nothing worth keeping, for the empty-note discard
 * (#405). A heading marker with no words after it counts as empty only when
 * this editor visit put it there ([seededThisVisit]): that is what a new note
 * left untouched holds with "Start new notes with a heading" on, and it must
 * not stay in the list as a blank row (#544). A `#` the user wrote, or one a
 * note already held when it was opened, is theirs, and the discard deletes
 * for good.
 */
internal fun isEmptyNoteText(text: String, seededThisVisit: Boolean): Boolean =
    text.isBlank() || (seededThisVisit && text.trim() == NEW_NOTE_HEADING_SEED.trim())

/**
 * Whether this screen may record where the note was left.
 *
 * The setting has to be on, and — the part that is easy to miss — the note must
 * not have opened on fallback settings. When the settings read times out the
 * note opens at the top on defaults; DataStore may then emit the real settings
 * a moment later, flipping `openNotesAt` to `LAST_POSITION` and starting the
 * recorder from that fallback state. Its first debounced write would store
 * caret 0 and overwrite the position the user actually left, without them
 * having touched anything (#204).
 *
 * Skipping the write is the conservative answer: we could not read what the
 * user asked for, so we do not overwrite what we already knew. Reopening the
 * note takes the normal path.
 */
internal fun recordsPosition(
    openNotesAt: OpenNotesAt,
    openedOnFallbackSettings: Boolean
): Boolean = openNotesAt == OpenNotesAt.LAST_POSITION && !openedOnFallbackSettings

/**
 * Resolves the caret offset to restore for a note, clamping it to the current
 * content length and reporting whether the saved position was usable as-is
 * (#262).
 *
 * The note can be shorter than when the position was recorded — edited in
 * another app, or a smaller version brought in by sync — so the saved offset
 * is never trusted, only clamped. A null saved offset (no row yet) is a
 * dropped restore. The status lets the caller leave a debug breadcrumb
 * instead of failing silently.
 */
internal enum class RestoreStatus { OK, CLAMPED, DROPPED }

internal fun resolveRestoredCaret(saved: Int?, contentLength: Int): Pair<Int, RestoreStatus> {
    if (saved == null) return 0 to RestoreStatus.DROPPED
    val clamped = saved.coerceIn(0, contentLength)
    return clamped to if (clamped == saved) RestoreStatus.OK else RestoreStatus.CLAMPED
}

/**
 * The same contract for the preview surface: the saved block index is clamped
 * to the rows the note actually renders, and the caller is told whether it had
 * to be (#262).
 *
 * A note opened straight into preview restores through this rather than through
 * the caret, so without it the surface that did the visible restoring is the one
 * that reports nothing. There is no `DROPPED` counterpart here on purpose: no
 * saved row means no scroll request is made at all, and the caret resolver
 * reports that case from the same row.
 */
internal fun resolveRestoredPreviewIndex(saved: Int, lastIndex: Int): Pair<Int, RestoreStatus> {
    val clamped = saved.coerceIn(0, lastIndex)
    return clamped to if (clamped == saved) RestoreStatus.OK else RestoreStatus.CLAMPED
}

/**
 * A preview scroll waiting for the preview to be built. [animate] separates the
 * two callers: restoring where a note was left should already be there when the
 * note appears, while a jump the user asked for reads better as movement.
 * [restore] marks the one caller whose clamp is worth reporting — see the scroll
 * effect.
 */
internal data class PreviewScrollRequest(
    val index: Int,
    val animate: Boolean,
    val restore: Boolean = false
)

/**
 * If the cursor sits inside an *unclosed* `[[…` wikilink (no `]]` between
 * the opening `[[` and the cursor, no newline either), return the partial
 * query text. Returns null when there's nothing to autocomplete.
 */
internal fun detectWikilinkQuery(value: TextFieldValue): String? {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    val before = value.text.substring(0, cursor)
    val openIdx = before.lastIndexOf("[[")
    if (openIdx < 0) return null
    val between = before.substring(openIdx + 2)
    if (between.contains("]]") || between.contains("\n")) return null
    return between
}

/**
 * Replace the open `[[query` segment ending at the cursor with `[[Title]]`
 * and place the cursor just after `]]`. Used when the user picks a wikilink
 * autocomplete suggestion.
 */
internal fun completeWikilink(value: TextFieldValue, title: String): TextFieldValue {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    val before = value.text.substring(0, cursor)
    val openIdx = before.lastIndexOf("[[")
    if (openIdx < 0) return value
    val replacement = "[[$title]]"
    val newText = value.text.substring(0, openIdx) + replacement + value.text.substring(cursor)
    val newCursor = openIdx + replacement.length
    return value.copy(text = newText, selection = TextRange(newCursor))
}

// A tag body may contain letters/digits (any script), `_`, `/` (hierarchy), and
// `-`; a tag must *start* with a letter, a digit, or `_` (#761). These mirror
// TagParser's regex so the autocomplete trigger and the persisted tag index
// agree on what a tag is.
private fun isTagBodyChar(c: Char): Boolean =
    c.isLetterOrDigit() || c == '_' || c == '/' || c == '-'

private fun isTagStartChar(c: Char): Boolean =
    c.isLetterOrDigit() || c == '_'

/**
 * If the cursor sits inside an *in-progress* `#tag` (a `#` that starts the
 * content or follows whitespace, with only valid tag characters between it and
 * the cursor), return the partial tag text (possibly empty right after `#`).
 * Returns null otherwise. Mirrors [com.markleaf.notes.util.TagParser]'s rules so
 * URL fragments (`…com#frag`), `##`, and mid-word `a#b` never autocomplete.
 */
internal fun detectTagQuery(value: TextFieldValue): String? {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    val before = value.text.substring(0, cursor)
    val hashIdx = before.lastIndexOf('#')
    if (hashIdx < 0) return null
    if (hashIdx > 0 && !before[hashIdx - 1].isWhitespace()) return null
    val query = before.substring(hashIdx + 1)
    // Whitespace or punctuation between the `#` and the cursor means the tag
    // already closed — there is nothing to complete.
    if (query.any { !isTagBodyChar(it) }) return null
    // A tag cannot start with `/` or `-`.
    if (query.isNotEmpty() && !isTagStartChar(query[0])) return null
    return query
}

/**
 * Replace the open `#query` segment ending at the cursor with `#tag ` (a
 * trailing space closes the tag so the dropdown dismisses and the writer keeps
 * typing). Used when the user picks a tag autocomplete suggestion.
 */
internal fun completeTag(value: TextFieldValue, tag: String): TextFieldValue {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    val before = value.text.substring(0, cursor)
    val hashIdx = before.lastIndexOf('#')
    if (hashIdx < 0) return value
    val after = value.text.substring(cursor)
    // Close the tag with a trailing space so the dropdown dismisses, unless the
    // next character is already whitespace (avoids a doubled space mid-line).
    val trailing = if (after.firstOrNull()?.isWhitespace() == true) "" else " "
    val replacement = "#$tag$trailing"
    val newText = value.text.substring(0, hashIdx) + replacement + after
    val newCursor = hashIdx + replacement.length
    return value.copy(text = newText, selection = TextRange(newCursor))
}

/**
 * Insert [tags] as `#tag #tag` at the caret, for the tag picker (#681).
 *
 * Tags the note already has (by [TagParser]'s rules, case-insensitively) and
 * repeats in [tags] are left out, so picking a tag twice never writes it twice.
 * Nothing in the note is replaced: with a selection, the tags go after it.
 * A space is added before the run when the caret touches a word, so the `#`
 * starts a tag, and after it unless whitespace already follows. The caret ends
 * after the inserted run. Returns [value] unchanged when nothing is left to add.
 */
internal fun insertTags(value: TextFieldValue, tags: List<String>): TextFieldValue {
    val present = TagParser.parseTags(value.text).mapTo(HashSet()) { TagParser.normalizeTagName(it) }
    val toInsert = tags
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { TagParser.normalizeTagName(it) }
        .filterNot { TagParser.normalizeTagName(it) in present }
    if (toInsert.isEmpty()) return value
    val at = value.selection.max.coerceIn(0, value.text.length)
    val before = value.text.substring(0, at)
    val after = value.text.substring(at)
    val leading = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
    val trailing = if (after.firstOrNull()?.isWhitespace() == true) "" else " "
    val inserted = leading + toInsert.joinToString(" ") { "#$it" } + trailing
    return value.copy(
        text = before + inserted + after,
        selection = TextRange(at + inserted.length)
    )
}

/**
 * Rewrite the alt text of `![oldAlt](path)` (or `![](path)`) to use [newAlt]
 * while keeping [path] intact. If the same path appears multiple times in the
 * body, only the first occurrence is updated — rare in practice because every
 * inserted attachment uses a UUID filename.
 */
internal fun replaceImageAlt(value: TextFieldValue, path: String, newAlt: String): TextFieldValue {
    val pattern = Regex("""!\[[^\[\]\n]*]\(${Regex.escape(path)}\)""")
    val match = pattern.find(value.text) ?: return value
    val replacement = "![${newAlt}](${path})"
    val newText = value.text.substring(0, match.range.first) +
        replacement +
        value.text.substring(match.range.last + 1)
    val delta = replacement.length - match.value.length
    val newCursor = value.selection.start + delta
    return value.copy(
        text = newText,
        selection = TextRange(newCursor.coerceIn(0, newText.length))
    )
}

/**
 * Every non-overlapping, case-insensitive match of [query] in [text], as ranges
 * into [text] itself — the selection and the replace target.
 *
 * Matching goes through [findOccurrences], the same comparison preview find
 * uses, rather than searching a lowercased copy: lowercasing can change a
 * string's length (`İ` becomes two chars), and offsets from the copy then land
 * late on the original, so replace edited the wrong text or ran past its end.
 */
internal fun findAllRanges(text: String, query: String): List<IntRange> =
    findOccurrences(text, query).map { start -> start until start + query.length }

/**
 * What Find opens with when a note is opened from a search result (#553), or
 * null to open the note without Find.
 *
 * The search screen matches words separately — `pear tart` finds a note that
 * has both words anywhere — so the whole query is not always in the note. Then
 * the first of its words that is takes over. A query none of whose words
 * appear in the text opens the note as usual rather than on a Find bar that
 * says 0 matches.
 *
 * [hasMatch] is the Find the note opens in: the source while editing, the
 * rendered rows in Preview, where a word only in a link's address is not
 * there to find (#554 review).
 */
internal fun initialFindTerm(searchQuery: String, hasMatch: (String) -> Boolean): String? {
    val whole = searchQuery.trim()
    if (whole.isEmpty()) return null
    if (hasMatch(whole)) return whole
    return whole.split(Regex("\\s+")).firstOrNull(hasMatch)
}

/** [initialFindTerm] for Find over the source [text], as while editing. */
internal fun initialFindTerm(text: String, searchQuery: String): String? =
    initialFindTerm(searchQuery) { findOccurrences(text, it).isNotEmpty() }

internal fun replaceRange(
    state: TextFieldValue,
    range: IntRange,
    replacement: String
): TextFieldValue {
    val text = state.text
    val start = range.first.coerceIn(0, text.length)
    val endExclusive = (range.last + 1).coerceIn(start, text.length)
    val newText = text.substring(0, start) + replacement + text.substring(endExclusive)
    val caret = (start + replacement.length).coerceIn(0, newText.length)
    return TextFieldValue(text = newText, selection = TextRange(caret))
}

internal fun replaceAllRanges(
    state: TextFieldValue,
    ranges: List<IntRange>,
    replacement: String
): TextFieldValue {
    if (ranges.isEmpty()) return state
    val text = state.text
    val sorted = ranges.sortedBy { it.first }
    val builder = StringBuilder()
    var cursor = 0
    for (range in sorted) {
        val start = range.first.coerceIn(0, text.length)
        val endExclusive = (range.last + 1).coerceIn(start, text.length)
        if (start > cursor) {
            builder.append(text, cursor, start)
        }
        builder.append(replacement)
        cursor = endExclusive
    }
    if (cursor < text.length) {
        builder.append(text, cursor, text.length)
    }
    val newText = builder.toString()
    return TextFieldValue(text = newText, selection = TextRange(newText.length.coerceAtLeast(0)))
}

internal data class EditorStats(val words: Int, val chars: Int, val readMinutes: Int)

internal fun computeStats(text: String): EditorStats {
    val chars = text.length
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    // Mixed-language heuristic: 200 wpm OR 500 chars/min, whichever is larger.
    val wordMinutes = words / 200.0
    val charMinutes = chars / 500.0
    val minutes = max(1, ceil(max(wordMinutes, charMinutes)).toInt())
    val finalMinutes = if (chars == 0) 0 else minutes
    return EditorStats(words = words, chars = chars, readMinutes = finalMinutes)
}
