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
}
