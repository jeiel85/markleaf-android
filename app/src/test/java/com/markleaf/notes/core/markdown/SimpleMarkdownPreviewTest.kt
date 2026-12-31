package com.markleaf.notes.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleMarkdownPreviewTest {
    @Test
    fun parse_wikilinkAliasDisplaysLabelButKeepsTarget() {
        val link = SimpleMarkdownPreview.parse("[[some-note.md|Some Link]]")
            .flatMap { it.segments }
            .single { it.type == PreviewInlineType.WIKILINK }
        assertEquals("Some Link", link.text)
        assertEquals("some-note.md", link.href)
    }
    @Test
    fun parse_parsesHeadingsAndBody() {
        val markdown = """
            # Title
            ## Subtitle
            ### Section
            plain text
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        // CommonMark collapses adjacent blocks into one PreviewLine each (no
        // synthetic EMPTY between them) — the renderer adds visual spacing.
        val typesInOrder = lines.map { it.type }
        assertEquals(
            listOf(PreviewLineType.H1, PreviewLineType.H2, PreviewLineType.H3, PreviewLineType.BODY),
            typesInOrder
        )
        assertEquals("Title", lines[0].text)
    }

    @Test
    fun parse_parsesBulletsAndCheckboxes() {
        val markdown = """
            - bullet
            - [ ] todo item
            - [x] done item
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        assertEquals(3, lines.size)
        assertEquals(PreviewLineType.BULLET, lines[0].type)
        assertEquals(PreviewLineType.CHECKBOX_TODO, lines[1].type)
        assertEquals(PreviewLineType.CHECKBOX_DONE, lines[2].type)
    }

    @Test
    fun parse_separatesParagraphsByBlankLine() {
        val markdown = "a\n\nb"
        val lines = SimpleMarkdownPreview.parse(markdown)

        // CommonMark consumes the blank line as a paragraph separator —
        // the renderer adds visual spacing without a synthetic EMPTY line.
        assertEquals(2, lines.size)
        assertEquals(PreviewLineType.BODY, lines[0].type)
        assertEquals("a", lines[0].text)
        assertEquals(PreviewLineType.BODY, lines[1].type)
        assertEquals("b", lines[1].text)
    }

    @Test
    fun parse_parsesBoldInline() {
        val lines = SimpleMarkdownPreview.parse("This is **bold** text")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.TEXT, lines.first().segments[0].type)
        assertEquals(PreviewInlineType.BOLD, lines.first().segments[1].type)
        assertEquals("bold", lines.first().segments[1].text)
        assertEquals(PreviewInlineType.TEXT, lines.first().segments[2].type)
    }

    @Test
    fun parse_parsesItalicStarInline() {
        val lines = SimpleMarkdownPreview.parse("This is *italic* text")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.ITALIC, lines.first().segments[1].type)
        assertEquals("italic", lines.first().segments[1].text)
    }

    @Test
    fun parse_parsesItalicUnderscoreInline() {
        val lines = SimpleMarkdownPreview.parse("This is _italic_ text")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.ITALIC, lines.first().segments[1].type)
        assertEquals("italic", lines.first().segments[1].text)
    }

    @Test
    fun parse_parsesStrikethroughInline() {
        val lines = SimpleMarkdownPreview.parse("This is ~~deleted~~ text")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.STRIKETHROUGH, lines.first().segments[1].type)
        assertEquals("deleted", lines.first().segments[1].text)
    }

    @Test
    fun parse_parsesInlineCode() {
        val lines = SimpleMarkdownPreview.parse("Use `code` here")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.INLINE_CODE, lines.first().segments[1].type)
        assertEquals("code", lines.first().segments[1].text)
    }

    @Test
    fun parse_parsesBoldItalicCombined() {
        val lines = SimpleMarkdownPreview.parse("This is ***bold-italic*** text")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        assertEquals(3, lines.first().segments.size)
        assertEquals(PreviewInlineType.BOLD_ITALIC, lines.first().segments[1].type)
        assertEquals("bold-italic", lines.first().segments[1].text)
    }

    @Test
    fun parse_parsesMixedInlineFormats() {
        val lines = SimpleMarkdownPreview.parse("Start **bold** and *italic* and `code` end")

        assertEquals(PreviewLineType.BODY, lines.first().type)
        val segments = lines.first().segments
        assertEquals(7, segments.size)
        assertEquals(PreviewInlineType.BOLD, segments[1].type)
        assertEquals(PreviewInlineType.ITALIC, segments[3].type)
        assertEquals(PreviewInlineType.INLINE_CODE, segments[5].type)
    }

    @Test
    fun parse_parsesBlockquote() {
        val lines = SimpleMarkdownPreview.parse("> This is a quote")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.BLOCKQUOTE, lines[0].type)
        assertEquals("This is a quote", lines[0].text)
    }

    @Test
    fun parse_parsesOrderedList() {
        val lines = SimpleMarkdownPreview.parse("1. First item")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.ORDERED_LIST, lines[0].type)
        assertEquals("First item", lines[0].text)
        assertEquals("1", lines[0].extra)
    }

    @Test
    fun parse_parsesHorizontalRule() {
        val lines = SimpleMarkdownPreview.parse("---")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.HORIZONTAL_RULE, lines[0].type)
    }

    @Test
    fun parse_parsesHorizontalRuleAsterisks() {
        val lines = SimpleMarkdownPreview.parse("***")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.HORIZONTAL_RULE, lines[0].type)
    }

    @Test
    fun parse_parsesFencedCodeBlocks() {
        val markdown = """
            Before
            ```kotlin
            val a = 1
            val b = 2
            ```
            After
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        val typesInOrder = lines.map { it.type }
        assertEquals(
            listOf(PreviewLineType.BODY, PreviewLineType.CODE_BLOCK, PreviewLineType.BODY),
            typesInOrder
        )
        val codeBlock = lines.first { it.type == PreviewLineType.CODE_BLOCK }
        assertEquals("val a = 1\nval b = 2", codeBlock.text)
        assertEquals("kotlin", codeBlock.extra)
    }

    @Test
    fun parse_parsesFencedCodeBlocksWithoutLanguage() {
        val markdown = """
            ```
            plain text
            ```
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.CODE_BLOCK, lines[0].type)
        assertEquals("plain text", lines[0].text)
        assertEquals(null, lines[0].extra)
    }

    @Test
    fun parse_parsesFrontmatter() {
        val markdown = """
            ---
            title: Hello
            tags: draft
            ---
            Body text
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        // CommonMark's YAML front-matter visitor returns key→list shape;
        // the adapter reformats to "key: value" lines for display.
        assertEquals(PreviewLineType.FRONTMATTER, lines[0].type)
        assertTrue("frontmatter contains title", lines[0].text.contains("title: Hello"))
        // First line after the frontmatter should be BODY. No filter: the
        // parser emits no row for a blank line, so there is nothing to skip.
        val firstAfterFrontmatter = lines.drop(1).firstOrNull()
        assertEquals(PreviewLineType.BODY, firstAfterFrontmatter?.type)
        assertEquals("Body text", firstAfterFrontmatter?.text)
    }

    @Test
    fun parse_doesNotTreatMidDocumentDashesAsFrontmatter() {
        // Blank lines around `---` make it a horizontal rule per CommonMark.
        // Without blank lines (`Body\n---`), CommonMark would treat it as a
        // Setext H2 instead — that's the correct spec behavior; v2.3 honors it.
        val markdown = "Body\n\n---\n\nMore body"
        val lines = SimpleMarkdownPreview.parse(markdown)

        val types = lines.map { it.type }
        assertTrue("expected a HORIZONTAL_RULE in the output", PreviewLineType.HORIZONTAL_RULE in types)
        assertTrue("expected at least one BODY line", PreviewLineType.BODY in types)
    }

    @Test
    fun parse_parsesCalloutBlocks() {
        // CommonMark requires a blank line to end a blockquote — without it,
        // following text is lazily folded into the same blockquote. The blank
        // line below is what tells the parser the callout ends.
        val markdown = """
            > [!NOTE]
            > A useful note.
            > Second line.

            After
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        // The header row carries the type; the body is an ordinary row below
        // it, stamped as part of the callout so the box spans both.
        assertEquals(PreviewLineType.CALLOUT, lines[0].type)
        assertEquals("NOTE", lines[0].extra)
        assertEquals(PreviewLineType.BODY, lines[1].type)
        assertEquals("A useful note.\nSecond line.", lines[1].segments.joinToString("") { it.text })
        assertEquals("NOTE", lines[1].callout)
        assertTrue(lines[1].calloutEnd)
        val afterIndex = lines.indexOfFirst { it.type == PreviewLineType.BODY && it.text == "After" }
        assertTrue("expected an 'After' BODY line", afterIndex > 0)
    }

    @Test
    fun parse_calloutKindAcceptsCommonAliases() {
        assertEquals(CalloutKind.WARNING, CalloutKind.parse("warn"))
        assertEquals(CalloutKind.WARNING, CalloutKind.parse("WARNING"))
        assertEquals(CalloutKind.CAUTION, CalloutKind.parse("danger"))
        assertEquals(CalloutKind.TIP, CalloutKind.parse("tip"))
        assertEquals(null, CalloutKind.parse("UNKNOWN"))
    }

    @Test
    fun parse_parsesFootnoteDefinition() {
        val lines = SimpleMarkdownPreview.parse("[^1]: A footnote body.")

        assertEquals(PreviewLineType.FOOTNOTE_DEF, lines[0].type)
        assertEquals("1", lines[0].extra)
        assertEquals("A footnote body.", lines[0].text)
    }

    @Test
    fun parse_parsesGfmTable() {
        val markdown = """
            | Name | Score | Status |
            | :--- | ---: | :---: |
            | Alice | 42 | OK |
            | Bob | 7 | FAIL |
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        val table = lines.firstOrNull { it.type == PreviewLineType.TABLE }
        assertEquals(listOf("Name", "Score", "Status"), table?.tableData?.headers)
        assertEquals(2, table?.tableData?.rows?.size)
        assertEquals(listOf("Alice", "42", "OK"), table?.tableData?.rows?.get(0))
        assertEquals(listOf("Bob", "7", "FAIL"), table?.tableData?.rows?.get(1))
        assertEquals(
            listOf(TableAlignment.LEFT, TableAlignment.RIGHT, TableAlignment.CENTER),
            table?.tableData?.alignments
        )
    }

    @Test
    fun parse_emitsLinkSegmentWithHref() {
        val lines = SimpleMarkdownPreview.parse("see [our site](https://example.com) please")

        val linkSegment = lines.first().segments.firstOrNull { it.type == PreviewInlineType.LINK }
        assertEquals("our site", linkSegment?.text)
        assertEquals("https://example.com", linkSegment?.href)
    }

    @Test
    fun parse_linkDestinationWithARawSpaceNeedsAngleBrackets() {
        // CommonMark: an unescaped space ends a destination early, so the whole
        // construct falls back to plain text rather than becoming a link — not a
        // Markleaf-specific bug (#414). The spec's own escape, wrapping the
        // destination in `<...>`, is what carries the space through untouched.
        val bare = SimpleMarkdownPreview.parse("[note](some note.md)")
        assertNull(bare.first().segments.firstOrNull { it.type == PreviewInlineType.LINK })

        val escaped = SimpleMarkdownPreview.parse("[note](<some note.md>)")
        val link = escaped.first().segments.firstOrNull { it.type == PreviewInlineType.LINK }
        assertEquals("note", link?.text)
        assertEquals("some note.md", link?.href)
    }

    @Test
    fun parse_parsesFootnoteRefAsInlineSegment() {
        // CommonMark only recognises `[^1]` as a footnote reference when a
        // matching definition exists in the same document — that's per spec.
        val markdown = """
            Body with ref[^1] inside

            [^1]: definition
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        val bodyLine = lines.firstOrNull { it.type == PreviewLineType.BODY }
        val ref = bodyLine?.segments?.firstOrNull { it.type == PreviewInlineType.FOOTNOTE_REF }
        assertEquals("1", ref?.text)
    }

    @Test
    fun parse_tableCellsCarryLinkSegmentsWithHref() {
        // Repro from #197 — a link inside a table cell must keep its href so
        // the preview can dispatch it on tap, not collapse to plain text.
        val markdown = """
            | name | link | rating |
            | --- | --- | --- |
            | Restaurant 1 | [address](https://www.restaurant.com) | ***** |
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        val table = lines.firstOrNull { it.type == PreviewLineType.TABLE }?.tableData
        // Plain-string view stays as before (renderer fallback + old assertions).
        assertEquals(listOf("name", "link", "rating"), table?.headers)
        assertEquals(listOf("Restaurant 1", "address", "*****"), table?.rows?.get(0))
        // Segment view mirrors headers/rows cell-for-cell.
        assertEquals(3, table?.headerSegments?.size)
        assertEquals(1, table?.rowSegments?.size)
        assertEquals(3, table?.rowSegments?.get(0)?.size)
        val linkCell = table?.rowSegments?.get(0)?.get(1)
        val link = linkCell?.firstOrNull { it.type == PreviewInlineType.LINK }
        assertEquals("address", link?.text)
        assertEquals("https://www.restaurant.com", link?.href)
    }

    @Test
    fun parse_tableCellsCarryInlineFormattingAndWikilinks() {
        val markdown = """
            | a | b |
            | --- | --- |
            | **bold** | [[Another Note]] |
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)

        val row = lines.firstOrNull { it.type == PreviewLineType.TABLE }
            ?.tableData?.rowSegments?.get(0)
        val bold = row?.get(0)?.firstOrNull { it.type == PreviewInlineType.BOLD }
        assertEquals("bold", bold?.text)
        val wikilink = row?.get(1)?.firstOrNull { it.type == PreviewInlineType.WIKILINK }
        assertEquals("Another Note", wikilink?.text)
    }

    // --- #219: checklist rows carry the source line they came from ---------

    @Test
    fun parse_tagsChecklistRowsWithTheirSourceLine() {
        val markdown = """
            # Plan

            - [ ] first
            - [x] second
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)
        val checks = lines.filter {
            it.type == PreviewLineType.CHECKBOX_TODO || it.type == PreviewLineType.CHECKBOX_DONE
        }

        assertEquals(listOf(2, 3), checks.map { it.sourceLine })
    }

    @Test
    fun parse_leavesPlainBulletsWithoutASourceLine() {
        // Only rows we offer to edit carry one, so a tap can never land on a
        // bullet that has no `[ ]` to flip.
        val lines = SimpleMarkdownPreview.parse("- plain bullet")

        assertEquals(PreviewLineType.BULLET, lines.first().type)
        assertEquals(null, lines.first().sourceLine)
    }

    @Test
    fun parse_sourceLineSurvivesACheckboxInsideAFencedCodeBlock() {
        // The reason we ask the parser instead of counting checkboxes: a
        // `- [ ]` in a code block is not a task, so an index-based mapping
        // would slide by one from here on.
        val markdown = """
            ```
            - [ ] not a task
            ```

            - [ ] real task
        """.trimIndent()

        val lines = SimpleMarkdownPreview.parse(markdown)
        val check = lines.single { it.type == PreviewLineType.CHECKBOX_TODO }

        assertEquals("real task", check.text)
        assertEquals(4, check.sourceLine)
    }

    /**
     * A single newline inside a paragraph is a line break in preview (#394).
     *
     * CommonMark folds it into a space, which is right for a document that is
     * typeset after the fact and wrong here: the editor shows the raw text, so
     * a line the author broke and then sees rejoined reads as the preview
     * losing it. Between CJK characters the inserted space is a visible gap in
     * the middle of a sentence, which is how it was reported.
     */
    @Test
    fun parse_breaksTheLineOnASingleNewline() {
        val lines = SimpleMarkdownPreview.parse("first line\nsecond line")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.BODY, lines[0].type)
        assertEquals("first line\nsecond line", lines[0].segments.joinToString("") { it.text })
    }

    /**
     * The flat `text` is unchanged, and that is the point of it being separate:
     * the outline lists a heading by it and a table cell holds one, both of
     * which a newline would break. `segments` is what the preview draws.
     */
    @Test
    fun parse_flatTextStillJoinsALineBreakWithASpace() {
        val lines = SimpleMarkdownPreview.parse("first line\nsecond line")

        assertEquals("first line second line", lines[0].text)
    }

    /** A list item's own lines break too — it reaches segments by its own path. */
    @Test
    fun parse_breaksTheLineInsideAListItem() {
        val lines = SimpleMarkdownPreview.parse("- first\n  second")

        assertEquals(1, lines.size)
        assertEquals(PreviewLineType.BULLET, lines[0].type)
        assertEquals("first\nsecond", lines[0].segments.joinToString("") { it.text })
    }

    /** The break carries the style around it rather than resetting to plain. */
    @Test
    fun parse_breaksTheLineBetweenStyledRuns() {
        val lines = SimpleMarkdownPreview.parse("**bold line\nstill bold**")

        val bold = lines[0].segments.single { it.type == PreviewInlineType.BOLD }
        assertEquals("bold line\nstill bold", bold.text)
    }

    /**
     * A blank line is still a paragraph break, not the same thing: the renderer
     * spaces two paragraphs further apart than two lines of one (#340).
     */
    @Test
    fun parse_stillSeparatesParagraphsOnABlankLine() {
        val lines = SimpleMarkdownPreview.parse("first line\n\nsecond line")

        assertEquals(2, lines.size)
        assertEquals("first line", lines[0].text)
        assertEquals("second line", lines[1].text)
    }

    @Test
    fun parse_keepsExtraBlankLinesBetweenBlocksAsSpace() {
        // #658: one blank line only separates two paragraphs; each blank line
        // past it is kept as space above the next block.
        val lines = SimpleMarkdownPreview.parse("1\n\n2\n\n\n3\n \n\t\n\n- item")

        assertEquals(listOf("1", "2", "3"), lines.take(3).map { it.text })
        assertEquals(PreviewLineType.BULLET, lines[3].type)
        assertEquals(listOf(0, 0, 1, 2), lines.map { it.blankLinesAbove })
    }

    @Test
    fun parse_doesNotAddSpaceAboveTheFirstBlockOrInsideABlock() {
        // Blank lines at the top of the note have nothing above them, and the
        // blank lines inside a fence are the code block's own text.
        val lines = SimpleMarkdownPreview.parse("\n\n\n```\na\n\n\nb\n```\nafter")

        assertEquals(listOf(0, 0), lines.map { it.blankLinesAbove })
    }

    /** #794: a quote after a table keeps the space a paragraph there does. */
    @Test
    fun extraBlankLinesBetweenATableAndAQuoteAreKept() {
        val table = "| a | b |\n| - | - |\n| 1 | 2 |"

        val quote = SimpleMarkdownPreview.parse("$table\n\n\n\n> quoted")
        val paragraph = SimpleMarkdownPreview.parse("$table\n\n\n\nplain")

        assertEquals(2, quote.last().blankLinesAbove)
        assertEquals(2, paragraph.last().blankLinesAbove)
    }
}
