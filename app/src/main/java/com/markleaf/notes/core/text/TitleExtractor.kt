package com.markleaf.notes.core.text

import com.markleaf.notes.core.markdown.FencedCodeBlocks

/**
 * Which line of a note becomes its title (#280).
 *
 * Kept here rather than beside the other settings enums because [TitleExtractor]
 * is what has to understand it, and `core` must not depend on `data`.
 */
enum class NoteTitleSource {
    /**
     * The first Markdown heading anywhere in the note, falling back to the first
     * non-empty line when there is no heading at all. The original behaviour and
     * the default — which also means a note whose heading sits *below* a
     * paragraph is titled by that heading, the inconsistency #280 reported.
     */
    FIRST_HEADING,

    /**
     * The first non-empty line, heading or not — its `#` markers are stripped
     * when that line happens to be a heading. Predictable at the price of
     * ignoring a heading further down.
     */
    FIRST_LINE,

    /**
     * The note's name, set by hand and also its file name in a synced folder
     * (#429, #611, D088). The body is never read for it, except to give a new
     * note a first name until it is named (see [NoteTitles]); that first name is
     * taken as [FIRST_HEADING] would and made safe as a file name.
     */
    FILE_NAME;

    /** Whether the stored title is the note's own name rather than derived from its body. */
    val isNamedByHand: Boolean get() = this == FILE_NAME
}

/**
 * Which title a save should store (D088). Under the derived rules that is
 * always the body's; under [NoteTitleSource.FILE_NAME] it is the stored name,
 * except while [followsBody] — a new note being written for the first time and
 * not yet named — or when there is no name yet at all.
 */
object NoteTitles {
    fun forSave(
        storedTitle: String,
        content: String,
        source: NoteTitleSource,
        followsBody: Boolean
    ): String =
        if (!source.isNamedByHand || followsBody || storedTitle.isBlank()) {
            TitleExtractor.extractTitle(content, source)
        } else {
            storedTitle
        }
}

object TitleExtractor {

    private val HEADING_MARKER = Regex("#+\\s*")
    private val INLINE_MARKERS = Regex("\\*+|__|~~|`+")

    private fun isHeadingLine(trimmed: String): Boolean =
        trimmed.startsWith("#") && trimmed.length > 1 && (trimmed[1] == ' ' || trimmed[1] == '#')

    /**
     * 0-based index of the line that title extraction consumes for [content],
     * or -1 when [content] is blank or [source] names the note by hand
     * ([NoteTitleSource.FILE_NAME]).
     */
    fun titleLineIndex(content: String, source: NoteTitleSource): Int {
        if (content.isBlank() || source.isNamedByHand) return -1
        return titleLineIndex(content.lines(), source)
    }

    /**
     * Index of the line that title extraction consumes, or -1 when there is
     * none. Shared by [extractTitle] and [generateExcerpt] so the excerpt never
     * repeats the line already shown as the note title — under either [source].
     */
    private fun titleLineIndex(lines: List<String>, source: NoteTitleSource): Int {
        if (source != NoteTitleSource.FIRST_LINE) {
            // A `# comment` inside a fenced block is code, not a heading — the
            // preview draws it as code, so it must not name the note either.
            val fenced = fencedLines(lines)
            val headingIndex = lines.indices.firstOrNull { !fenced[it] && isHeadingLine(lines[it].trim()) }
            if (headingIndex != null) return headingIndex
        }
        return lines.indexOfFirst { it.trim().isNotEmpty() }
    }

    /** For each line, whether it lies inside (or is a fence of) a fenced code block. */
    private fun fencedLines(lines: List<String>): BooleanArray {
        val inFence = BooleanArray(lines.size)
        val ranges = FencedCodeBlocks.ranges(lines.joinToString("\n"))
        if (ranges.isEmpty()) return inFence
        // The ranges come in text order, so one pointer walks them alongside the
        // lines: this runs on every edit, and a code-heavy note has many blocks.
        var range = 0
        var lineStart = 0
        for (index in lines.indices) {
            while (range < ranges.size && ranges[range].last < lineStart) range++
            inFence[index] = range < ranges.size && lineStart >= ranges[range].first
            lineStart += lines[index].length + 1
        }
        return inFence
    }

    /**
     * Extract a title from markdown content, following [source]:
     * [NoteTitleSource.FIRST_HEADING] takes the first heading and only falls
     * back to the first non-empty line, [NoteTitleSource.FIRST_LINE] always
     * takes the first non-empty line. Either way heading markers are stripped,
     * the result is capped at 80 characters, and an empty one becomes
     * "Untitled".
     *
     * [source] defaults to the historical rule so a caller with no user setting
     * to hand — a starter note, an export preview — behaves as it always did.
     */
    fun extractTitle(
        content: String,
        source: NoteTitleSource = NoteTitleSource.FIRST_HEADING
    ): String {
        if (content.isBlank()) return "Untitled"

        val lines = content.lines()
        val index = titleLineIndex(lines, source)
        if (index < 0) return "Untitled"

        val line = lines[index].trim()
        val title = if (isHeadingLine(line)) {
            line.replace(HEADING_MARKER, "").trim().take(80).ifEmpty { "Untitled" }
        } else {
            line.take(80)
        }
        // Under File name this becomes a file name as it is, so it has to be one
        // already — or the folder hands back a different name on the next import.
        return if (source.isNamedByHand) NoteNames.clean(title).ifEmpty { "Untitled" } else title
    }

    /**
     * Generate an excerpt from markdown content (first [maxLength] chars),
     * skipping the line used as the title so a list row never repeats the
     * title in its preview.
     */
    fun generateExcerpt(
        content: String,
        source: NoteTitleSource = NoteTitleSource.FIRST_HEADING,
        maxLength: Int = 100
    ): String {
        if (content.isBlank()) return ""

        val lines = content.lines()
        // Under File name the title is not a line of the body, so no line is
        // skipped: the first line is the start of what the person wrote.
        val titleIndex = if (source.isNamedByHand) -1 else titleLineIndex(lines, source)
        val bodyLines = if (titleIndex >= 0) {
            lines.filterIndexed { index, _ -> index != titleIndex }
        } else {
            lines
        }

        val clean = bodyLines.joinToString("\n")
            .replace(HEADING_MARKER, "") // Remove headings
            .replace(INLINE_MARKERS, "") // Remove bold, italic, strikethrough, code
            .trim()

        return if (clean.length <= maxLength) clean else clean.take(maxLength) + "..."
    }
}
