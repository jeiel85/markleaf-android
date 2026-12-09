package com.markleaf.notes.util

import android.content.Context
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.CalloutKind
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.EditorFont
import com.markleaf.notes.data.settings.noteBodyFont
import com.markleaf.notes.domain.model.Note
import kotlinx.coroutines.flow.first
import java.util.Base64

/**
 * A note as one self-contained `.html` file (#657).
 *
 * The page is the one [ExportPdf] prints — same Markdown rendering, callouts,
 * heading anchors and styles — so the two exports agree. What differs is what
 * a file opened later in any browser can reach:
 * - images travel inside the page as `data:` URIs, since the note's
 *   `attachments/` folder does not go with the file;
 * - a custom font from Settings is not embedded (one can run to 16 MB); the
 *   page falls back to the sans-serif stack, as the PDF does without the file.
 */
object ExportHtml {
    /**
     * Base64 characters all images together may add to the page. A `data:`
     * URI repeats the file for every place the note shows it, which is how
     * #634 ran the PDF export out of memory, so every occurrence counts. An
     * image past the budget is written as the preview's `![alt](path)` text.
     */
    internal const val IMAGE_BUDGET_CHARS = 8L * 1024 * 1024

    suspend fun render(context: Context, note: Note): String {
        val settings = AppSettingsRepository(context.applicationContext).settings.first()
        val images = PdfImageInliner(context)
        return renderDocument(
            note,
            untitled = context.getString(R.string.untitled),
            bodyFont = noteBodyFont(note.fontFamily, settings.editorFont),
            calloutLabel = { kind, raw -> ExportPdf.calloutLabel(context, kind, raw) },
            image = { destination -> images.source(destination)?.let(images::image) }
        )
    }

    internal fun renderDocument(
        note: Note,
        untitled: String,
        bodyFont: EditorFont,
        calloutLabel: (kind: CalloutKind?, raw: String) -> String = { _, raw -> raw },
        budgetChars: Long = IMAGE_BUDGET_CHARS,
        image: (destination: String) -> PdfImageInliner.EncodedImage?
    ): String {
        val dataUris = HashMap<PdfImageInliner.EncodedImage, String>()
        var usedChars = 0L
        val page = ExportPdf.renderDocument(
            note,
            untitled,
            bodyFont = bodyFont,
            hasCustomFont = false,
            calloutLabel = calloutLabel,
            imageSource = imageSource@{ destination ->
                val encoded = image(destination) ?: return@imageSource null
                val prefix = "data:${encoded.mime};base64,"
                // Measured before encoding, so an image that doesn't fit is
                // never turned into a string at all.
                val length = prefix.length + 4L * ((encoded.bytes.size + 2) / 3)
                if (usedChars + length > budgetChars) return@imageSource null
                usedChars += length
                dataUris.getOrPut(encoded) {
                    prefix + Base64.getEncoder().encodeToString(encoded.bytes)
                }
            }
        )
        // The page carries a note's raw HTML as written, and the PDF's print
        // WebView is what keeps that inert (no JavaScript, no network). A file
        // opened in a browser has neither, so the page says so itself: no
        // scripts or event handlers run, and nothing is fetched — images come
        // only from the data: URIs above (review of #657).
        return page.replaceFirst(CHARSET_META, "$CHARSET_META\n<meta http-equiv=\"Content-Security-Policy\" content=\"$CONTENT_POLICY\">")
    }

    private const val CHARSET_META = "<meta charset=\"UTF-8\">"
    internal const val CONTENT_POLICY =
        "default-src 'none'; img-src data:; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'"

    fun fileName(note: Note): String = ExportUtil.generateFileName(note).removeSuffix(".md") + ".html"
}
