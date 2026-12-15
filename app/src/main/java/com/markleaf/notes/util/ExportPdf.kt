package com.markleaf.notes.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.markleaf.notes.R
import com.markleaf.notes.core.font.CustomFontStore
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.EditorFont
import com.markleaf.notes.data.settings.noteBodyFont
import com.markleaf.notes.core.markdown.CalloutHead
import com.markleaf.notes.core.markdown.CalloutKind
import com.markleaf.notes.core.markdown.CommonMarkPreviewAdapter
import com.markleaf.notes.core.markdown.ObsidianInlineExtension
import com.markleaf.notes.core.markdown.WikilinkExtension
import com.markleaf.notes.core.markdown.WikilinkNode
import com.markleaf.notes.core.markdown.preview.headingSlug
import com.markleaf.notes.core.markdown.preview.unresolvedImageText
import com.markleaf.notes.domain.model.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.BlockQuote
import org.commonmark.node.CustomNode
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.Text
import org.commonmark.ext.footnotes.FootnotesExtension
import org.commonmark.ext.front.matter.YamlFrontMatterExtension
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer

/**
 * Renders a [Note] to HTML and hands it to Android's [PrintManager]. The user picks
 * "Save as PDF" from the system print dialog, which writes the file to wherever they
 * want (Drive, Downloads, etc.). We never own the output URI — keeps the no-INTERNET
 * promise intact and avoids storage-permission requests.
 */
object ExportPdf {
    private val extensions = listOf(
        // Front matter is metadata, as it is in the preview (which shows it in
        // its own muted block). Without this extension the PDF parsed it as
        // Markdown: the opening `---` printed as a rule and the YAML under it,
        // closed by the second `---`, as a Setext H2 heading.
        YamlFrontMatterExtension.create(),
        StrikethroughExtension.create(),
        TablesExtension.create(),
        TaskListItemsExtension.create(),
        FootnotesExtension.builder().build(),
        // Ahead of autolinks, as in the preview: an address inside `[[…]]`
        // belongs to the wikilink.
        WikilinkExtension,
        // `==highlight==` prints as <mark>, `%%comment%%` not at all, as in
        // the preview (#608).
        ObsidianInlineExtension,
        // Bare URLs print as links, as the preview shows them (D082).
        AutolinkExtension.create()
    )

    // The preview's block-nesting cap, so a deep outline prints with the
    // structure the preview shows rather than flattening sooner (D082).
    private val parser: Parser = Parser.builder()
        .maxOpenBlockParsers(CommonMarkPreviewAdapter.MAX_PARSER_BLOCK_DEPTH)
        .extensions(extensions)
        .build()

    // `---` that nothing closes is a rule, not front matter: the extension
    // would swallow the rest of the note. Same rule as the preview
    // (CommonMarkPreviewAdapter.opensUnclosedFrontMatter, review of #491).
    private val parserWithoutFrontMatter: Parser = Parser.builder()
        .maxOpenBlockParsers(CommonMarkPreviewAdapter.MAX_PARSER_BLOCK_DEPTH)
        .extensions(extensions.filterNot { it is YamlFrontMatterExtension })
        .build()


    /**
     * Suspends while the note's images are read and encoded on [Dispatchers.IO];
     * the WebView itself is created back on the caller's (main) thread.
     */
    suspend fun export(context: Context, note: Note): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false

        val untitled = context.getString(R.string.untitled)
        val title = note.title.ifBlank { untitled }
        // The PDF is set in the font the note is written in (#568).
        val settings = AppSettingsRepository(context.applicationContext).settings.first()
        // The note's own font when it has one (#692).
        val bodyFont = noteBodyFont(note.fontFamily, settings.editorFont)
        val customFont = withContext(Dispatchers.IO) {
            if (bodyFont == EditorFont.CUSTOM) {
                CustomFontStore.file(context, settings.customFontFile)
            } else {
                null
            }
        }
        val images = PdfImageInliner(context)
        val html = withContext(Dispatchers.IO) {
            renderDocument(
                note,
                untitled,
                bodyFont = bodyFont,
                hasCustomFont = customFont != null,
                calloutLabel = { kind, raw -> calloutLabel(context, kind, raw) },
                imageSource = images::source
            )
        }

        // WebView must outlive this call until the print adapter is created.
        // PrintManager keeps a reference to it via the adapter, so a local val
        // is enough — once printing finishes the WebView is GC'd.
        val webView = WebView(context)
        // Images and the custom font are answered by shouldInterceptRequest
        // below, so the page needs nothing from outside. Blocking the network
        // makes that a guarantee rather than an accident of the store build
        // having no INTERNET permission: in the sideload build, a remote image
        // URL in a note must not be fetched just because the user printed it.
        webView.settings.blockNetworkLoads = true
        webView.webViewClient = object : WebViewClient() {
            // The custom font is handed over here rather than as a data: URI:
            // a CJK font runs to 16 MB, which would ride along inside the page
            // string, and file access would open every app file to the page.
            // The answer comes from this function, so blockNetworkLoads
            // still holds — nothing is fetched.
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                // Images come the same way, so the page string holds an
                // address per image instead of the file in base64 each time
                // the note shows it (#634).
                val url = request.url.toString()
                images.image(url)?.let { return imageResponse(it) }
                if (url != CUSTOM_FONT_URL || customFont == null) return null
                return fontResponse(customFont)
            }

            override fun onPageFinished(view: WebView, url: String) {
                val jobName = context.getString(R.string.export_pdf_job_name, title)
                val adapter = view.createPrintDocumentAdapter(jobName)
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, adapter, attributes)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        return true
    }

    /**
     * Builds the full printable HTML document for [note]. A note's title is the
     * first line of its Markdown — Markleaf has no separate title field, so the
     * body already contains it. We render the Markdown as-is and never inject a
     * synthetic heading on top, otherwise the first line would print twice: once
     * as the injected title and again as part of the body (#143). [untitled] is
     * the fallback used only for the document/tab `<title>` of a blank note.
     */
    internal fun renderDocument(
        note: Note,
        untitled: String,
        bodyFont: EditorFont = EditorFont.SANS,
        // Whether [CUSTOM_FONT_URL] will answer; without a file, CUSTOM prints
        // in sans, as the editor draws it.
        hasCustomFont: Boolean = false,
        // Before imageSource so a trailing lambda still means the image source.
        calloutLabel: (kind: CalloutKind?, raw: String) -> String = { _, raw -> raw },
        imageSource: (destination: String) -> String? = { null }
    ): String {
        val markdown = note.contentMarkdown
        val title = note.title.ifBlank { untitled }
        val document = try {
            (if (CommonMarkPreviewAdapter.opensUnclosedFrontMatter(markdown)) parserWithoutFrontMatter else parser)
                .parse(markdown)
        } catch (tooManyCells: IllegalArgumentException) {
            // commonmark 0.30 aborts a table past a million cells; print the
            // note as its text rather than fail the export (D082).
            return wrapHtml(title, "<pre>${escape(markdown)}</pre>", bodyFont, hasCustomFont)
        }
        // First, before any rewrite: the preview names a heading from the text
        // as written — an image by its alt text, a wikilink brackets included —
        // and the rewrites below turn a missing image into `![alt](path)` text
        // and a wikilink into its label.
        val headingIds = headingAnchors(document)
        inlineImages(document, imageSource)
        markCallouts(document, calloutLabel)
        flattenWikilinks(document)
        val bodyHtml = HtmlRenderer.builder()
            .extensions(extensions)
            .attributeProviderFactory {
                AttributeProvider { node, _, attributes ->
                    if (node is Heading) headingIds[node]?.let { attributes["id"] = it }
                }
            }
            .build()
            .render(document)
        return wrapHtml(title, bodyHtml, bodyFont, hasCustomFont)
    }

    /**
     * Prints a callout as the preview draws it — a tinted box under its own
     * title — instead of a quote that starts with the literal `[!NOTE]`.
     *
     * The head line is read by [CalloutHead.take], the same code the preview
     * uses, so the two agree on what is a callout and what its title is. The
     * box is a `<div>` around the quote, written as raw HTML blocks beside it,
     * because the wrapper and the title are markup the tree has no node for.
     */
    private fun markCallouts(
        document: org.commonmark.node.Node,
        calloutLabel: (CalloutKind?, String) -> String
    ) {
        val quotes = mutableListOf<BlockQuote>()
        document.accept(object : AbstractVisitor() {
            override fun visit(blockQuote: BlockQuote) {
                quotes += blockQuote
                visitChildren(blockQuote)
            }
        })
        for (quote in quotes) {
            val head = CalloutHead.take(quote) ?: continue
            val kind = CalloutKind.parse(head.type)
            val css = kind?.name?.lowercase() ?: "other"
            val title = head.title.ifBlank { calloutLabel(kind, head.type) }
            quote.insertBefore(htmlBlock("<div class=\"callout callout-$css\">"))
            quote.insertAfter(htmlBlock("</div>"))
            quote.prependChild(htmlBlock("<p class=\"callout-title\">${escape(title)}</p>"))
        }
    }

    /**
     * An `id` for each heading, so a `[see below](#setup)` link jumps within
     * the PDF as it does in the preview (#262).
     *
     * Named exactly as the preview finds them ([headingSlug] over the same
     * flat text, repeats numbered `-1`, `-2`, … in document order), which is
     * also how GitHub names them. A heading whose name comes out empty gets
     * no id rather than an empty one.
     */
    private fun headingAnchors(document: org.commonmark.node.Node): Map<Heading, String> {
        val ids = LinkedHashMap<Heading, String>()
        val seen = HashMap<String, Int>()
        document.accept(object : AbstractVisitor() {
            override fun visit(heading: Heading) {
                val base = headingSlug(CommonMarkPreviewAdapter.flatText(heading))
                if (base.isEmpty()) return
                val count = seen[base] ?: 0
                seen[base] = count + 1
                ids[heading] = if (count == 0) base else "$base-$count"
            }
        })
        return ids
    }

    private fun htmlBlock(html: String) = HtmlBlock().apply { literal = html }

    /**
     * `[[Target]]` and `[[Target|Label]]` print as the words the preview shows
     * (the label), not the brackets — a PDF has nothing to link them to.
     * Code spans are separate nodes and keep their brackets.
     */
    private fun flattenWikilinks(document: org.commonmark.node.Node) {
        val links = mutableListOf<WikilinkNode>()
        document.accept(object : AbstractVisitor() {
            override fun visit(customNode: CustomNode) {
                if (customNode is WikilinkNode) links += customNode else visitChildren(customNode)
            }
        })
        for (link in links) {
            link.insertBefore(Text(link.label))
            link.unlink()
        }
    }

    internal fun calloutLabel(context: Context, kind: CalloutKind?, raw: String): String = when (kind) {
        CalloutKind.NOTE -> context.getString(R.string.callout_note)
        CalloutKind.TIP -> context.getString(R.string.callout_tip)
        CalloutKind.IMPORTANT -> context.getString(R.string.callout_important)
        CalloutKind.WARNING -> context.getString(R.string.callout_warning)
        CalloutKind.CAUTION -> context.getString(R.string.callout_caution)
        null -> raw
    }

    /**
     * Points every image at what [imageSource] returns for its destination,
     * or — when it returns null — replaces the image with the same
     * `![alt](path)` text the in-app preview shows for an image it can't
     * resolve (#474).
     *
     * Why the images must be rewritten at all: the page is loaded from a
     * string with no base URL, so a relative `attachments/…` path resolves to
     * nothing, and WebView file access is off by default from Android 11. An
     * address the print WebView answers itself needs neither, and keeps the
     * export self-contained.
     */
    private fun inlineImages(document: org.commonmark.node.Node, imageSource: (String) -> String?) {
        val images = mutableListOf<Image>()
        val htmlBlocks = mutableListOf<HtmlBlock>()
        val htmlInlines = mutableListOf<HtmlInline>()
        document.accept(object : AbstractVisitor() {
            override fun visit(image: Image) {
                images += image
            }

            override fun visit(htmlBlock: HtmlBlock) {
                htmlBlocks += htmlBlock
            }

            override fun visit(htmlInline: HtmlInline) {
                htmlInlines += htmlInline
            }
        })
        // An `<img>` written as raw HTML — what notes brought over from
        // Obsidian often carry — gets the same address a Markdown image does.
        // One the source can't serve is left as written (#262).
        for (block in htmlBlocks) block.literal = rewriteHtmlImageSources(block.literal, imageSource)
        for (inline in htmlInlines) inline.literal = rewriteHtmlImageSources(inline.literal, imageSource)
        for (image in images) {
            val source = imageSource(image.destination)
            if (source != null) {
                image.destination = source
            } else {
                val alt = buildString {
                    var child = image.firstChild
                    while (child != null) {
                        if (child is Text) append(child.literal)
                        child = child.next
                    }
                }
                image.insertAfter(Text(unresolvedImageText(alt, image.destination)))
                image.unlink()
            }
        }
    }

    /**
     * [html] with the `src` of each `<img>` tag pointed at what [imageSource]
     * returns for it, read as the preview reads it (entities decoded). A tag
     * whose source returns null, or that has no `src`, is left as it was.
     * `data-src` and other attributes ending in `src` are not touched.
     */
    internal fun rewriteHtmlImageSources(html: String, imageSource: (String) -> String?): String {
        if (!html.contains("<img", ignoreCase = true)) return html
        return HTML_IMG_TAG.replace(html) { tag ->
            val attribute = HTML_SRC_ATTRIBUTE.find(tag.value) ?: return@replace tag.value
            val raw = attribute.groupValues.drop(2).firstOrNull { it.isNotEmpty() } ?: return@replace tag.value
            val source = imageSource(CommonMarkPreviewAdapter.decodeHtmlEntities(raw))
                ?: return@replace tag.value
            tag.value.replaceRange(attribute.range, "${attribute.groupValues[1]}\"${escape(source)}\"")
        }
    }

    private val HTML_IMG_TAG = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val HTML_SRC_ATTRIBUTE =
        Regex("""(\ssrc\s*=\s*)(?:"([^"]*)"|'([^']*)'|([^\s>"']+))""", RegexOption.IGNORE_CASE)

    /**
     * The `font-family` for the page's text, and the `@font-face` it needs, for
     * the font chosen in Settings → Editor (#568).
     *
     * The built-in choices name the generic families, which WebView resolves to
     * the same system fonts Compose draws them with. Code keeps its monospace
     * stack whichever is chosen, as it does in the editor.
     */
    internal fun bodyFontCss(font: EditorFont, hasCustomFont: Boolean): Pair<String, String> = when {
        font == EditorFont.SERIF -> "" to "serif"
        font == EditorFont.MONOSPACE -> "" to "monospace"
        font == EditorFont.CUSTOM && hasCustomFont ->
            "@font-face { font-family: \"$CUSTOM_FONT_FAMILY\"; src: url(\"$CUSTOM_FONT_URL\"); }" to
                "\"$CUSTOM_FONT_FAMILY\", $SANS_STACK"
        else -> "" to SANS_STACK
    }

    /** The custom font file as the answer to [CUSTOM_FONT_URL]. */
    private fun fontResponse(file: File): WebResourceResponse? = runCatching {
        WebResourceResponse(
            "font/${if (file.name.endsWith(".otf", ignoreCase = true)) "otf" else "ttf"}",
            null,
            200,
            "OK",
            // The page is loaded from a string, so its origin is opaque and a
            // font load is a cross-origin (CORS) request.
            mapOf("Access-Control-Allow-Origin" to "*"),
            file.inputStream()
        )
    }.getOrNull()

    /** An image [PdfImageInliner] holds, as the answer to its address. */
    private fun imageResponse(image: PdfImageInliner.EncodedImage) =
        WebResourceResponse(image.mime, null, image.bytes.inputStream())

    /** Answered by the print WebView itself; `.invalid` never resolves anywhere. */
    private const val CUSTOM_FONT_URL = "https://markleaf.invalid/custom-font"
    private const val CUSTOM_FONT_FAMILY = "Markleaf Custom"
    private const val SANS_STACK =
        "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"

    private fun wrapHtml(title: String, body: String, font: EditorFont, hasCustomFont: Boolean): String {
        val (fontFace, fontFamily) = bodyFontCss(font, hasCustomFont)
        // Inline styles only — WebView loads data with no base URL, so external
        // CSS would fail. Keeps the rendered PDF visually consistent with the
        // in-app preview (Markleaf green accent, comfortable line width).
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="UTF-8">
            <title>${escape(title)}</title>
            <style>
              $fontFace
              @page { margin: 20mm 18mm; }
              body {
                font-family: $fontFamily;
                font-size: 11pt;
                line-height: 1.6;
                color: #2c3531;
                max-width: 720px;
                margin: 0 auto;
                padding: 0;
              }
              h1, h2, h3, h4, h5, h6 {
                color: #1a2521;
                line-height: 1.3;
                margin-top: 1.6em;
                margin-bottom: 0.5em;
                font-weight: 700;
                page-break-after: avoid;
              }
              h1 {
                font-size: 1.8em;
                border-bottom: 2px solid #3d6b49;
                padding-bottom: 0.3em;
                color: #1a2521;
              }
              h2 {
                font-size: 1.4em;
                border-bottom: 1px solid #d6dcd5;
                padding-bottom: 0.2em;
                margin-top: 1.4em;
              }
              h3 { font-size: 1.2em; }
              p { margin: 0.8em 0; }
              a {
                color: #3d6b49;
                text-decoration: none;
                font-weight: 500;
              }
              a:hover {
                text-decoration: underline;
              }
              code {
                background: #f3f6f3;
                border-radius: 4px;
                padding: 0.15em 0.35em;
                font-family: "JetBrains Mono", "SFMono-Regular", Menlo, Consolas, monospace;
                font-size: 0.88em;
                color: #2e5939;
              }
              pre {
                background: #f7faf7;
                border: 1px solid #e1e7e1;
                border-radius: 8px;
                padding: 14px 16px;
                overflow-x: auto;
                font-size: 0.85em;
                line-height: 1.5;
                margin: 1em 0;
                page-break-inside: avoid;
              }
              pre code {
                background: transparent;
                padding: 0;
                color: inherit;
                font-size: inherit;
              }
              blockquote {
                margin: 1.2em 0;
                padding: 0.4em 1.2em;
                border-left: 4px solid #3d6b49;
                background: #f8faf8;
                color: #4a544f;
                border-radius: 0 6px 6px 0;
                page-break-inside: avoid;
              }
              .callout > blockquote {
                border-left-color: var(--callout-accent);
                background: var(--callout-fill);
                color: #2c3531;
              }
              .callout-title {
                font-weight: 700;
                color: var(--callout-accent);
                margin: 0.3em 0 0.4em;
              }
              .callout-note { --callout-accent: #3d6b49; --callout-fill: #eef5ef; }
              .callout-tip { --callout-accent: #3f6a85; --callout-fill: #edf3f7; }
              .callout-important { --callout-accent: #6a4f86; --callout-fill: #f3eff7; }
              .callout-warning { --callout-accent: #9a6514; --callout-fill: #fbf4e6; }
              .callout-caution { --callout-accent: #a63a2c; --callout-fill: #fbecea; }
              .callout-other { --callout-accent: #5d6762; --callout-fill: #f2f4f2; }
              details {
                display: block;
                margin: 1.2em 0;
              }
              details > summary {
                font-weight: 600;
                color: #1a2521;
                margin-bottom: 0.5em;
                list-style: none;
              }
              details > summary::-webkit-details-marker {
                display: none;
              }
              /* A PDF has no way to tap anything open, so a collapsible
                 section's content prints regardless of whether the note
                 shows it collapsed in the app -- the reader would otherwise
                 lose real, saved content with no indication it exists. */
              details > :not(summary) {
                display: block !important;
              }
              ul, ol {
                padding-left: 1.8em;
                margin: 0.8em 0;
              }
              li {
                margin: 0.35em 0;
                page-break-inside: avoid;
              }
              li.task-list-item, .task-list-item {
                list-style-type: none;
                margin-left: -1.2em;
                page-break-inside: avoid;
              }
              input[type=checkbox] {
                margin-right: 0.45em;
                vertical-align: middle;
              }
              table {
                border-collapse: collapse;
                width: 100%;
                margin: 1.2em 0;
                font-size: 0.92em;
                page-break-inside: avoid;
              }
              th, td {
                border: 1px solid #d6dcd5;
                padding: 8px 12px;
                text-align: left;
              }
              th {
                background: #eaf0eb;
                color: #2c3531;
                font-weight: 600;
              }
              tr {
                page-break-inside: avoid;
              }
              tr:nth-child(even) {
                background: #fcfdfc;
              }
              hr {
                border: none;
                border-top: 1px solid #d6dcd5;
                margin: 1.8em 0;
              }
              img {
                max-width: 100%;
                height: auto;
                border-radius: 6px;
                page-break-inside: avoid;
              }
            </style>
            </head>
            <body>
            $body
            </body>
            </html>
        """.trimIndent()
    }

    private fun escape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
