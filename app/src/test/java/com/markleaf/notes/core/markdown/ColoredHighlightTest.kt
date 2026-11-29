package com.markleaf.notes.core.markdown

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.markleaf.notes.core.markdown.preview.highlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coloured highlights (#608): `<mark style="background: …">` from Obsidian's
 * highlighter plugins, and `==🔴 …==`.
 *
 * Before: the `<mark>` tags were raw HTML, left out with the text between
 * them drawn plain, and every `==…==` was the theme's one highlight.
 */
class ColoredHighlightTest {

    private fun highlights(markdown: String) =
        SimpleMarkdownPreview.parse(markdown).flatMap { it.segments }.filter { it.type == PreviewInlineType.HIGHLIGHT }

    @Test
    fun aMarkTagWithABackgroundIsAHighlightInThatColour() {
        val segment = highlights("""Read <mark style="background: #FFB8EBA6;">this</mark> first""").single()

        assertEquals("this", segment.text)
        assertEquals(0xA6FFB8EBL, segment.highlightColor)
    }

    @Test
    fun theTextAroundAMarkTagStaysAndTheTagsDoNot() {
        val text = SimpleMarkdownPreview.parse("""a <mark style="background-color: rgb(255, 0, 0)">b</mark> c""")
            .single().segments.joinToString("") { it.text }

        assertEquals("a b c", text)
    }

    @Test
    fun aMarkTagWithoutAColourIsTheThemesHighlight() {
        val segment = highlights("<mark>plain</mark> and <mark class=\"x\">classed</mark>")

        assertEquals(listOf("plain", "classed"), segment.map { it.text })
        assertTrue(segment.all { it.highlightColor == null })
    }

    @Test
    fun emphasisInsideAMarkTagKeepsItsText() {
        val text = SimpleMarkdownPreview.parse("""<mark style="background: #ff0">a **b** c</mark>""")
            .single().segments.joinToString("") { it.text }

        assertEquals("a b c", text)
    }

    @Test
    fun anUnclosedMarkTagStaysRawHtml() {
        assertTrue(highlights("""<mark style="background: red">never closed""").isEmpty())
    }

    @Test
    fun aMarkTagInsideCodeIsLeftAlone() {
        assertTrue(highlights("""`<mark style="background: #f00">x</mark>`""").isEmpty())
    }

    @Test
    fun aHighlightThatStartsWithAColouredCircleTakesItsColour() {
        val red = highlights("==🔴 urgent==").single()
        val blue = highlights("==🔵 later==").single()

        assertEquals("🔴 urgent", red.text)
        assertEquals(0x66E53935L, red.highlightColor)
        assertEquals(0x661E88E5L, blue.highlightColor)
        assertNull(highlights("==plain==").single().highlightColor)
        // Only at the start: a circle further in is just text.
        assertNull(highlights("==see 🔴 here==").single().highlightColor)
    }

    @Test
    fun twoHighlightsInDifferentColoursStayApart() {
        val segments = highlights("""==🔴 a==<mark style="background: #00ff00">b</mark>""")

        assertEquals(listOf("🔴 a", "b"), segments.map { it.text })
    }

    @Test
    fun theColourFormsThePluginsWriteAreRead() {
        val cases = mapOf(
            "background: #FFB8EBA6" to 0xA6FFB8EBL,
            "background:#f00" to 0xFFFF0000L,
            "background: #f008" to 0x88FF0000L,
            "background-color: #00FF00 !important;" to 0xFF00FF00L,
            "color: white; background: rgba(0, 0, 255, 0.5)" to 0x800000FFL,
            "background: rgb(100% 0% 0% / 25%)" to 0x40FF0000L
        )
        for ((style, argb) in cases) assertEquals(style, argb, HighlightColors.fromStyle(style))
        for (style in listOf("background: red", "color: #f00", "background: #12", "background: rgb(1, 2)")) {
            assertNull(style, HighlightColors.fromStyle(style))
        }
    }

    @Test
    fun theTextOnAColouredBandStaysReadableInBothThemes() {
        for (scheme in listOf(lightColorScheme(), darkColorScheme())) {
            for (argb in listOf(0xA6FFB8EBL, 0x66E53935L, 0x661E88E5L, 0xFF000080L, 0xFFFFFF00L)) {
                val style = highlightStyle(argb, scheme)
                val ratio = contrast(style.background, style.color)
                assertTrue("$argb on ${scheme.background}: $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun thePdfDrawsTheColourAsParsedAndNothingElseFromTheTag() {
        val html = org.commonmark.renderer.html.HtmlRenderer.builder()
            .extensions(listOf(ObsidianInlineExtension))
            .build()
            .render(
                org.commonmark.parser.Parser.builder().extensions(listOf(ObsidianInlineExtension)).build()
                    .parse("""<mark style="background: #FF000080" onclick="x()">a</mark> ==🔵 b== ==c==""")
            )

        assertTrue(html, html.contains("""<mark style="background: rgba(255, 0, 0, 0.502); color: #000000">a</mark>"""))
        assertTrue(html, html.contains("""<mark style="background: rgba(30, 136, 229, 0.400); color: #000000">🔵 b</mark>"""))
        assertTrue(html, html.contains("<mark>c</mark>"))
        assertTrue(html, !html.contains("onclick"))
    }

    /** Codex on #628: every unclosed opener used to scan the rest of the paragraph. */
    @Test
    fun manyUnclosedMarkTagsParseQuickly() {
        val text = "word <mark> ".repeat(20_000)
        val started = System.nanoTime()
        SimpleMarkdownPreview.parse(text)
        val millis = (System.nanoTime() - started) / 1_000_000

        assertTrue("took $millis ms", millis < 3_000)
    }

    @Test
    fun aMarkTagInsideAPairStaysInsideItAndTheRestStillPairs() {
        val segments = highlights("<mark>a <mark>b</mark> c <mark>d</mark>")

        assertEquals(listOf("a b", "d"), segments.map { it.text })
    }

    /** Codex on #628: a dark band kept `<mark>`'s black text in the PDF. */
    @Test
    fun thePdfTextOnADarkBandIsWhite() {
        assertEquals("#FFFFFF", HighlightColors.textCssOnWhitePage(0xFF000080L))
        assertEquals("#000000", HighlightColors.textCssOnWhitePage(0xFFFFFF00L))
        // Translucent black is mostly page: the text stays black.
        assertEquals("#000000", HighlightColors.textCssOnWhitePage(0x20000000L))
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }
}
