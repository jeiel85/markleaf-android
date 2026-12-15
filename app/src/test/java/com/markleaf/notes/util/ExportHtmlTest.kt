package com.markleaf.notes.util

import com.markleaf.notes.core.text.TitleExtractor
import com.markleaf.notes.data.settings.EditorFont
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportHtmlTest {

    private fun note(content: String) = Note(
        id = "1",
        title = TitleExtractor.extractTitle(content),
        contentMarkdown = content,
        excerpt = "",
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH
    )

    private val png = PdfImageInliner.EncodedImage("image/png", byteArrayOf(1, 2, 3))

    @Test
    fun renderDocument_embedsImagesAsDataUris() {
        val html = ExportHtml.renderDocument(
            note("# Trip\n\n![photo](attachments/a.png)"),
            "Untitled",
            EditorFont.SANS
        ) { destination -> png.takeIf { destination == "attachments/a.png" } }

        assertTrue(html.contains("<img src=\"data:image/png;base64,AQID\" alt=\"photo\""))
        assertTrue(html.contains("<h1"))
    }

    @Test
    fun renderDocument_embedsAnImageWrittenAsRawHtml() {
        // Notes brought over from Obsidian often carry <img> tags (#262).
        val html = ExportHtml.renderDocument(
            note("# Trip\n\n<img src=\"attachments/a.png\" width=\"200\">\n\nText <img alt='b' src='attachments/a.png'> more"),
            "Untitled",
            EditorFont.SANS
        ) { destination -> png.takeIf { destination == "attachments/a.png" } }

        assertEquals(2, Regex("""<img [^>]*src="data:image/png;base64,AQID"""").findAll(html).count())
        assertFalse(html.contains("attachments/a.png"))
    }

    @Test
    fun renderDocument_leavesARawHtmlImageItCannotServeAsWritten() {
        val html = ExportHtml.renderDocument(
            note("<img data-src=\"attachments/a.png\" src=\"https://example.com/x.png\">"),
            "Untitled",
            EditorFont.SANS
        ) { destination -> png.takeIf { destination == "attachments/a.png" } }

        assertTrue(html.contains("data-src=\"attachments/a.png\" src=\"https://example.com/x.png\""))
        assertFalse(html.contains("base64,AQID"))
    }

    @Test
    fun renderDocument_writesAnImagePastTheBudgetAsText() {
        // One copy fits ("data:image/png;base64," + 4 characters), the second doesn't.
        val oneCopy = "data:image/png;base64,AQID".length.toLong()
        val html = ExportHtml.renderDocument(
            note("![a](attachments/a.png)\n\n![b](attachments/a.png)"),
            "Untitled",
            EditorFont.SANS,
            budgetChars = oneCopy
        ) { png }

        assertEquals(1, Regex("data:image/png").findAll(html).count())
        assertTrue(html.contains("![b](attachments/a.png)"))
    }

    @Test
    fun renderDocument_neverPointsAtTheCustomFontAddress() {
        // The custom font isn't embedded; a file opened in a browser later
        // must not refer to an address only the print WebView answers.
        val html = ExportHtml.renderDocument(note("Hello"), "Untitled", EditorFont.CUSTOM) { null }

        assertFalse(html.contains("markleaf.invalid"))
    }

    @Test
    fun fileName_usesTheHtmlExtension() {
        val name = ExportHtml.fileName(note("Shopping list\n\nMilk"))

        assertTrue(name.endsWith(".html"))
        assertFalse(name.endsWith(".md.html"))
    }

    @Test
    fun renderDocument_forbidsScriptsAndRemoteLoadsBeforeTheBody() {
        // A note's raw HTML is kept as written; the policy is what keeps a
        // <script> or onerror from running when the file is opened later.
        val html = ExportHtml.renderDocument(
            note("Hi\n\n<script>alert(1)</script>\n\n<img src=x onerror=alert(1)>"),
            "Untitled",
            EditorFont.SANS
        ) { null }

        val policy = html.indexOf("Content-Security-Policy")
        assertTrue(policy in 0 until html.indexOf("<body>"))
        assertTrue(html.contains("content=\"${ExportHtml.CONTENT_POLICY}\""))
        assertTrue(ExportHtml.CONTENT_POLICY.startsWith("default-src 'none';"))
        assertFalse(ExportHtml.CONTENT_POLICY.contains("script-src"))
    }
}
