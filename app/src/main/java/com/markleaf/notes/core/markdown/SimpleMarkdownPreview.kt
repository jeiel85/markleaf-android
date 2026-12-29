package com.markleaf.notes.core.markdown

enum class PreviewLineType {
    H1,
    H2,
    H3,
    // H4–H6 used to collapse into H3, which was invisible while the preview was
    // the only consumer — three sizes read as "a heading" either way. The
    // outline screen made it visible: indentation is its only level cue, so a
    // note nesting past three levels rendered as a flat list (#255).
    H4,
    H5,
    H6,
    BULLET,
    CHECKBOX_DONE,
    CHECKBOX_TODO,
    BLOCKQUOTE,
    CALLOUT,
    ORDERED_LIST,
    HORIZONTAL_RULE,
    BODY,
    CODE_BLOCK,
    FRONTMATTER,
    FOOTNOTE_DEF,
    IMAGE,
    TABLE,
    /** The tappable `<summary>` row of a `<details>` block (#403). */
    COLLAPSIBLE_SUMMARY,
    /**
     * Internal bookkeeping only, produced while walking a `</details>` sibling
     * and consumed by [CommonMarkPreviewAdapter.applyCollapsibleRanges] before
     * [CommonMarkPreviewAdapter.parse] returns — a row of this type never
     * reaches the renderer. It exists as its own [PreviewLineType] rather than
     * a side channel because the rows in between are already ordinary
     * [PreviewLine]s produced by the same per-node walk everything else goes
     * through; marking the close the same way was the smallest way to find it
     * again in a flat list.
     */
    COLLAPSIBLE_END
}

/** Per-column alignment hint from the GFM table header separator `|:---|---:|`. */
enum class TableAlignment { LEFT, CENTER, RIGHT }

/** Parsed GFM table structure carried on [PreviewLine.tableData] when type == TABLE. */
data class TableData(
    val headers: List<String>,
    val rows: List<List<String>>,
    val alignments: List<TableAlignment>,
    /**
     * Per-cell inline segments mirroring [headers] / [rows], so links and inline
     * styles survive into table cells (#197). An empty list for a cell means
     * "render the plain string" — kept as a fallback so hand-built instances
     * (tests, legacy paths) keep working without segment data.
     */
    val headerSegments: List<List<PreviewInlineSegment>> = emptyList(),
    val rowSegments: List<List<List<PreviewInlineSegment>>> = emptyList()
)

enum class PreviewInlineType {
    TEXT,
    BOLD,
    ITALIC,
    BOLD_ITALIC,
    STRIKETHROUGH,
    /** `==text==`, the Obsidian highlight (#608). */
    HIGHLIGHT,
    INLINE_CODE,
    FOOTNOTE_REF,
    WIKILINK,
    LINK
}

enum class CalloutKind {
    NOTE,
    TIP,
    IMPORTANT,
    WARNING,
    CAUTION;

    companion object {
        fun parse(raw: String): CalloutKind? = when (raw.trim().uppercase()) {
            "NOTE" -> NOTE
            "TIP" -> TIP
            "IMPORTANT" -> IMPORTANT
            "WARNING", "WARN" -> WARNING
            "CAUTION", "DANGER" -> CAUTION
            else -> null
        }
    }
}

data class PreviewInlineSegment(
    val text: String,
    val type: PreviewInlineType,
    /** Only meaningful for [PreviewInlineType.LINK] — the URL the user tapped. */
    val href: String? = null,
    /**
     * Only meaningful for [PreviewInlineType.HIGHLIGHT]: the highlight's own
     * colour as ARGB (#608), or null for the theme's highlight.
     */
    val highlightColor: Long? = null
)

data class PreviewLine(
    val text: String,
    val type: PreviewLineType,
    val extra: String? = null,
    val segments: List<PreviewInlineSegment> = emptyList(),
    /** Only set when [type] is [PreviewLineType.TABLE]. */
    val tableData: TableData? = null,
    /**
     * 0-based index of the source line this row came from, when we can say for
     * certain. Set by the rows that have to point back at the note's text:
     * checklist items, because tapping a checkbox has to flip the `[ ]` on
     * exactly one line and counting checkboxes would drift the moment a
     * `- [ ]` appeared inside a fenced code block (#219); and headings, because
     * the outline scrolls the editor to one and a rendered-list index cannot
     * locate a caret (#215). Null means "this row cannot point back".
     */
    val sourceLine: Int? = null,
    /**
     * How deeply a list row is nested: 0 for a top-level item, 1 for an item
     * written underneath it, and so on. Set by [CommonMarkPreviewAdapter] as it
     * descends into a nested list or into the blocks a list item carries, and
     * used by the renderer to indent the row. Rows that are not part of a list
     * leave it at 0.
     */
    val depth: Int = 0,
    /**
     * True when this row belongs to a *loose* list — one whose items are
     * separated by blank lines in the source. CommonMark makes the
     * distinction and so should the rendering: a loose list is prose the
     * author spaced out on purpose, a tight one is a compact enumeration.
     */
    val looseList: Boolean = false,
    /**
     * Blank lines written above this row beyond the one that separates two
     * blocks (#658). Markdown folds any run of blank lines into one break, so
     * `a`, two blank lines, `b` would draw exactly like one blank line between
     * them; the preview adds a body line of space for each extra one instead,
     * as the editor shows it. Only set on the first row of a top-level block;
     * the note's text and every export are untouched.
     */
    val blankLinesAbove: Int = 0,
    /**
     * Text-size multiplier for this row (#346), stamped by
     * `MarkdownPreviewList` from the user's setting. Defaults to 1f so the
     * parser, tests, and every existing call site render exactly as before.
     */
    val fontScale: Float = 1f,
    /**
     * Line-spacing multiplier for this row (#561), stamped beside [fontScale]
     * and from the same place. Defaults to 1f for the same reason.
     */
    val lineSpacing: Float = 1f,
    /**
     * Only set when [type] is [PreviewLineType.COLLAPSIBLE_SUMMARY]: this
     * section's own identity, assigned in document order by
     * [CommonMarkPreviewAdapter.applyCollapsibleRanges]. What the renderer
     * toggles and looks up in [PreviewLineType.COLLAPSIBLE_SUMMARY]'s own
     * `extra` ("open" or null) to decide the default state.
     */
    val collapsibleId: Int? = null,
    /**
     * The [collapsibleId]s of every `<details>` section this row is nested
     * inside, outermost first — empty for a row that is not inside one. A row
     * is hidden when any id in this list is currently collapsed. A row can
     * carry more than one when sections nest, which is why this is a list
     * rather than a single nullable id.
     */
    val collapsibleIds: List<Int> = emptyList(),
    /**
     * 0-based line of the note's text where the block this row was drawn from
     * begins (#464). Set on every row the parser draws from the text, and
     * unlike [sourceLine] it makes no promise of being *this row's own* line:
     * rows that share a block (a quote's paragraphs, a callout) share its first
     * line, and a row a parser synthesizes has none.
     *
     * That looseness is why this is a separate field. [sourceLine] is exact
     * because a checkbox tap must flip one particular `[ ]`, and it is
     * deliberately null for a row that cannot promise that. This one only ever
     * places a caret, where "the start of the block you were reading" is the
     * right answer and a row it cannot place simply leaves the caret alone.
     */
    val startLine: Int? = null,
    /**
     * How many plain `>` quotes this row sits inside. Every block a quote holds
     * — a paragraph, but also a list, a code block, a heading, another quote —
     * becomes its own row carrying this, and the renderer draws one bar per
     * level down the left of each. Folding a quote's children into flat text
     * instead was how `> - a` / `> - b` rendered as `ab` and a fenced block
     * inside a quote rendered as nothing at all.
     */
    val quoteDepth: Int = 0,
    /**
     * The raw type (`NOTE`, `tip`, …) of the innermost GitHub-style callout
     * this row belongs to, or null. Set on the [PreviewLineType.CALLOUT] header
     * and on every row of its body, so the renderer can draw one box across
     * rows that are laid out separately.
     */
    val callout: String? = null,
    /** True on the last row of a callout's box — where its bottom edge is drawn. */
    val calloutEnd: Boolean = false,
    /**
     * The list [depth] at which the outermost quote or callout around this row
     * begins. The quote bars and callout box are drawn at this indent; only the
     * rest of [depth] indents the row's content inside them. Without it a list
     * inside a callout would indent the box itself and leave it jagged.
     */
    val containerDepth: Int = 0,
    /**
     * Visual-only count of top-level tasks inside a collapsible `Completed`
     * section header, rendered as `" ($completedTaskCount)"` without altering
     * the note's Markdown or find-in-note text. Null for all other rows.
     */
    val completedTaskCount: Int? = null,
    /**
     * True on a `Completed` section header row (collapsible or empty) so the
     * table of contents excludes it regardless of its [PreviewLineType].
     */
    val isCompletedSection: Boolean = false
)

object SimpleMarkdownPreview {
    private data class InlineMatch(
        val start: Int,
        val end: Int,
        val type: PreviewInlineType,
        val displayText: String
    )

    private val boldItalicRegex = Regex("""\*\*\*(.+?)\*\*\*""")
    private val boldRegex = Regex("""\*\*(.+?)\*\*""")
    private val italicStarRegex = Regex("""(?<!\*)\*([^*\n]+?)\*(?!\*)""")
    private val italicUnderscoreRegex = Regex("""(?<!\w)_([^_\n]+?)_(?!\w)""")
    private val strikethroughRegex = Regex("""~~(.+?)~~""")
    private val inlineCodeRegex = Regex("""`([^`\n]+?)`""")
    private val footnoteRefRegex = Regex("""\[\^([A-Za-z0-9_-]+)](?!:)""")

    /**
     * Parses a markdown string into [PreviewLine]s.
     *
     * Delegates to [CommonMarkPreviewAdapter] (commonmark-java + extensions),
     * unconditionally and since v2.3.0. The hand-rolled parser this file
     * carried from v0.x to v2.2.x was kept beside it "for parity tests and
     * fallback debugging" and was called by neither — it had no callers at all,
     * and it was the only thing still producing `PreviewLineType.EMPTY`, which
     * kept a blank-line branch alive in the renderer and cost real time during
     * the #340 diagnosis by making the preview look like it handled blank lines
     * when it had not since v2.3.0. Both are gone (#262).
     */
    fun parse(markdown: String): List<PreviewLine> = CommonMarkPreviewAdapter.parse(markdown)

    fun parseInlineSegments(text: String): List<PreviewInlineSegment> {
        val allMatches = mutableListOf<InlineMatch>()

        boldItalicRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.BOLD_ITALIC, match.groupValues[1])
        }

        boldRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.BOLD, match.groupValues[1])
        }

        italicStarRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.ITALIC, match.groupValues[1])
        }

        italicUnderscoreRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.ITALIC, match.groupValues[1])
        }

        strikethroughRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.STRIKETHROUGH, match.groupValues[1])
        }

        inlineCodeRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.INLINE_CODE, match.groupValues[1])
        }

        footnoteRefRegex.findAll(text).forEach { match ->
            allMatches += InlineMatch(match.range.first, match.range.last, PreviewInlineType.FOOTNOTE_REF, match.groupValues[1])
        }

        allMatches.sortWith(compareBy({ it.start }, { -(it.end - it.start) }))

        val resolvedMatches = mutableListOf<InlineMatch>()
        var lastEnd = -1
        for (match in allMatches) {
            if (match.start > lastEnd) {
                resolvedMatches += match
                lastEnd = match.end
            }
        }

        val segments = mutableListOf<PreviewInlineSegment>()
        var cursor = 0

        for (match in resolvedMatches) {
            if (match.start > cursor) {
                segments += PreviewInlineSegment(text.substring(cursor, match.start), PreviewInlineType.TEXT)
            }
            segments += PreviewInlineSegment(text = match.displayText, type = match.type)
            cursor = match.end + 1
        }

        if (cursor < text.length) {
            segments += PreviewInlineSegment(text.substring(cursor), PreviewInlineType.TEXT)
        }

        return if (segments.isEmpty()) {
            listOf(PreviewInlineSegment(text, PreviewInlineType.TEXT))
        } else {
            segments
        }
    }
}
