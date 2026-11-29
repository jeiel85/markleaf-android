package com.markleaf.notes.core.markdown

import org.commonmark.node.AbstractVisitor
import org.commonmark.node.CustomNode
import org.commonmark.node.HardLineBreak
import org.commonmark.node.HtmlInline
import org.commonmark.node.Node
import org.commonmark.node.Nodes
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text
import org.commonmark.parser.Parser
import org.commonmark.parser.PostProcessor
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.InlineParserState
import org.commonmark.parser.beta.ParsedInline
import org.commonmark.parser.delimiter.DelimiterProcessor
import org.commonmark.parser.delimiter.DelimiterRun
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlNodeRendererContext
import org.commonmark.renderer.html.HtmlRenderer

/**
 * `==highlighted text==` (#608, the Obsidian form), or `<mark>text</mark>`.
 * Its children are the highlighted inlines. [color] is the highlight's own
 * colour as ARGB, from [HighlightColors], or null for the theme's highlight.
 */
internal class HighlightNode(var color: Long? = null) : CustomNode()

/** A `%%comment%%` (#608). Removed again before the tree leaves the parser. */
private class CommentNode : CustomNode()

/**
 * Two pieces of Obsidian syntax, read the way Obsidian reads them (#608):
 *
 * - `==text==` becomes a [HighlightNode], through a delimiter processor — the
 *   same machinery as `~~strikethrough~~` — so `\=\=` stays literal, emphasis
 *   inside it still works, and unmatched `==` costs nothing extra.
 * - `%%comment%%` is hidden, inside a line or as a whole paragraph over
 *   several lines. It is parsed as inline content, after backslash escapes, so
 *   `\%\%` stays literal text. A paragraph left with nothing but the comment
 *   is dropped. A comment with a blank line inside is two paragraphs by then
 *   and is not recognised.
 *
 * Code spans and code blocks are untouched: neither is inline content.
 *
 * Also an [HtmlRenderer.HtmlRendererExtension], so the PDF export — which
 * renders HTML from its own parser — draws highlights as `<mark>` and, sharing
 * this parser extension, leaves comments out as the preview does.
 */
internal object ObsidianInlineExtension : Parser.ParserExtension, HtmlRenderer.HtmlRendererExtension {
    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customDelimiterProcessor(HighlightDelimiterProcessor)
        parserBuilder.customInlineContentParserFactory(CommentParserFactory)
        parserBuilder.postProcessor(CommentRemover)
        parserBuilder.postProcessor(ColoredHighlights)
    }

    override fun extend(rendererBuilder: HtmlRenderer.Builder) {
        rendererBuilder.nodeRendererFactory { context -> HighlightHtmlRenderer(context) }
    }
}

private object HighlightDelimiterProcessor : DelimiterProcessor {
    override fun getOpeningCharacter(): Char = '='
    override fun getClosingCharacter(): Char = '='
    override fun getMinLength(): Int = 2

    override fun process(openingRun: DelimiterRun, closingRun: DelimiterRun): Int {
        // Exactly `==` on both sides, as `~~` is for strikethrough: `===` is
        // more likely an arrow or a rule of text than a highlight.
        if (openingRun.length() != 2 || closingRun.length() != 2) return 0
        val opener = openingRun.opener
        val highlight = HighlightNode()
        for (node in Nodes.between(opener, closingRun.closer)) highlight.appendChild(node)
        opener.insertAfter(highlight)
        return 2
    }
}

private object CommentParserFactory : InlineContentParserFactory {
    override fun getTriggerCharacters(): Set<Char> = setOf('%')
    override fun create(): InlineContentParser = CommentParser
}

private object CommentParser : InlineContentParser {
    override fun tryParse(inlineParserState: InlineParserState): ParsedInline? {
        val scanner = inlineParserState.scanner()
        if (!scanner.next("%%")) return ParsedInline.none()
        // To the next `%%`, across the paragraph's lines. Each `%%` closes the
        // one before it, so only a final unmatched opener scans to the end.
        while (scanner.find('%') != -1) {
            if (scanner.next("%%")) return ParsedInline.of(CommentNode(), scanner.position())
            scanner.next()
        }
        return ParsedInline.none()
    }
}

private object CommentRemover : PostProcessor {
    override fun process(node: Node): Node {
        val comments = mutableListOf<CommentNode>()
        node.accept(object : AbstractVisitor() {
            override fun visit(customNode: CustomNode) {
                if (customNode is CommentNode) comments += customNode else visitChildren(customNode)
            }
        })
        // Each paragraph is checked once, after all its comments are gone:
        // checking after every removal rescanned the blank text each one left
        // behind, quadratic for a paragraph of many comments (Codex on #612).
        val touched = LinkedHashSet<Paragraph>()
        for (comment in comments) {
            (comment.parent as? Paragraph)?.let(touched::add)
            comment.unlink()
        }
        for (paragraph in touched) if (paragraph.isBlank()) paragraph.unlink()
        return node
    }

    private fun Paragraph.isBlank(): Boolean {
        var child = firstChild
        while (child != null) {
            when (child) {
                is Text -> if (child.literal.isNotBlank()) return false
                is SoftLineBreak, is HardLineBreak -> Unit
                else -> return false
            }
            child = child.next
        }
        return true
    }
}

private class HighlightHtmlRenderer(private val context: HtmlNodeRendererContext) : NodeRenderer {
    override fun getNodeTypes(): Set<Class<out Node>> = setOf(HighlightNode::class.java)

    override fun render(node: Node) {
        val html = context.writer
        // The colour as parsed, never the attribute as written: a pasted
        // `<mark onclick=…>` reaches the PDF as a plain highlight.
        val color = (node as HighlightNode).color
        // With the text colour the preview would pick, against the white PDF
        // page: a dark band otherwise kept `<mark>`'s black text (Codex on #628).
        if (color == null) {
            html.tag("mark")
        } else {
            val style = "background: ${HighlightColors.css(color)}; color: ${HighlightColors.textCssOnWhitePage(color)}"
            html.tag("mark", mapOf("style" to style))
        }
        var child = node.firstChild
        while (child != null) {
            val next = child.next
            context.render(child)
            child = next
        }
        html.tag("/mark")
    }
}

/**
 * Coloured highlights (#608). Obsidian itself has one highlight colour; notes
 * written with its plugins and themes carry a colour in one of two ways, and
 * both are read here:
 *
 * - `<mark style="background: #FFB8EBA6;">text</mark>`, the HTML that the
 *   highlighter plugins write. The pair of tags becomes a [HighlightNode], so
 *   the text inside is drawn, as it was before, now with its colour. Only the
 *   tags' colour is kept; other attributes are dropped, and a `<mark>` without
 *   an opener and a closer in the same paragraph stays raw HTML (not drawn).
 * - `==🔴 text==`, a highlight that starts with a coloured circle. The circle
 *   is the note's text and stays visible; it only picks the colour.
 */
private object ColoredHighlights : PostProcessor {
    private val markOpen = Regex("""^<mark(?:\s[^>]*)?>$""", RegexOption.IGNORE_CASE)
    private val markClose = Regex("""^</mark\s*>$""", RegexOption.IGNORE_CASE)
    private val styleAttribute = Regex("""\sstyle\s*=\s*(?:"([^"]*)"|'([^']*)')""", RegexOption.IGNORE_CASE)

    override fun process(node: Node): Node {
        val openers = mutableListOf<HtmlInline>()
        val highlights = mutableListOf<HighlightNode>()
        node.accept(object : AbstractVisitor() {
            override fun visit(htmlInline: HtmlInline) {
                if (markOpen.matches(htmlInline.literal.trim())) openers += htmlInline
            }

            override fun visit(customNode: CustomNode) {
                if (customNode is HighlightNode) highlights += customNode
                visitChildren(customNode)
            }
        })
        // One walk over each paragraph (or other parent) that holds an opener:
        // an opener takes the next closer after it, and an opener met while
        // one is waiting for its closer is just inside that pair. Scanning
        // ahead from every opener instead was quadratic for a paragraph of
        // many unclosed `<mark>`s (Codex on #628).
        val parents = LinkedHashSet<Node>()
        for (opener in openers) opener.parent?.let(parents::add)
        for (parent in parents) {
            val pairs = mutableListOf<Pair<HtmlInline, Node>>()
            var waiting: HtmlInline? = null
            var child = parent.firstChild
            while (child != null) {
                if (child is HtmlInline) {
                    val literal = child.literal.trim()
                    if (waiting == null && markOpen.matches(literal)) {
                        waiting = child
                    } else if (waiting != null && markClose.matches(literal)) {
                        pairs += waiting to child
                        waiting = null
                    }
                }
                child = child.next
            }
            for ((opener, closer) in pairs) {
                val style = styleAttribute.find(opener.literal)?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
                val highlight = HighlightNode(style?.let(HighlightColors::fromStyle))
                for (inner in Nodes.between(opener, closer)) highlight.appendChild(inner)
                opener.insertAfter(highlight)
                opener.unlink()
                closer.unlink()
                highlights += highlight
            }
        }
        for (highlight in highlights) {
            if (highlight.color != null) continue
            val first = highlight.firstChild as? Text ?: continue
            highlight.color = HighlightColors.fromEmoji(first.literal)
        }
        return node
    }
}

/** The colours a highlight can carry (#608), as ARGB. */
internal object HighlightColors {

    /**
     * `==🔴 text==`. Each is the circle's own hue at 40 %, so the band reads as
     * that colour over a light or a dark note and the text stays legible.
     */
    private val byEmoji = linkedMapOf(
        "🔴" to 0x66E53935L,
        "🟠" to 0x66FB8C00L,
        "🟡" to 0x66FDD835L,
        "🟢" to 0x6643A047L,
        "🔵" to 0x661E88E5L,
        "🟣" to 0x668E24AAL,
        "🟤" to 0x66795548L
    )

    private val backgroundDeclaration =
        Regex("""(?:^|;)\s*background(?:-color)?\s*:\s*([^;]+)""", RegexOption.IGNORE_CASE)
    private val hex = Regex("""^#([0-9a-f]{3,4}|[0-9a-f]{6}|[0-9a-f]{8})$""", RegexOption.IGNORE_CASE)
    private val rgb = Regex("""^rgba?\(([^)]*)\)$""", RegexOption.IGNORE_CASE)

    fun fromEmoji(text: String): Long? =
        byEmoji.entries.firstOrNull { text.startsWith(it.key) }?.value

    /**
     * The background colour in a `style` attribute: `#RGB`, `#RGBA`,
     * `#RRGGBB`, `#RRGGBBAA`, `rgb(…)` or `rgba(…)`. Null for anything else,
     * a colour name included, which then shows as the theme's highlight.
     */
    fun fromStyle(style: String): Long? {
        val value = backgroundDeclaration.find(style)?.groupValues?.get(1)
            ?.replace("!important", "", ignoreCase = true)?.trim()
            ?: return null
        hex.find(value)?.let { return fromHex(it.groupValues[1]) }
        rgb.find(value)?.let { return fromRgb(it.groupValues[1]) }
        return null
    }

    /**
     * Black or white, whichever contrasts more with [argb] laid over a white
     * page, as the PDF prints it: the same rule the preview uses over its own
     * background.
     */
    fun textCssOnWhitePage(argb: Long): String {
        val alpha = ((argb shr 24) and 0xFF) / 255.0
        fun linear(shift: Int): Double {
            val over = alpha * (((argb shr shift) and 0xFF) / 255.0) + (1 - alpha)
            return if (over <= 0.04045) over / 12.92 else Math.pow((over + 0.055) / 1.055, 2.4)
        }
        val l = 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0) + 0.05
        return if (l * l > 0.0525) "#000000" else "#FFFFFF"
    }

    /** [argb] as a CSS colour, for the PDF export. */
    fun css(argb: Long): String {
        val alpha = ((argb shr 24) and 0xFF) / 255.0
        return "rgba(${(argb shr 16) and 0xFF}, ${(argb shr 8) and 0xFF}, ${argb and 0xFF}, ${"%.3f".format(java.util.Locale.ROOT, alpha)})"
    }

    private fun fromHex(digits: String): Long {
        val full = if (digits.length <= 4) digits.map { "$it$it" }.joinToString("") else digits
        val rgbPart = full.substring(0, 6).toLong(16)
        val alpha = if (full.length == 8) full.substring(6, 8).toLong(16) else 0xFFL
        return (alpha shl 24) or rgbPart
    }

    private fun fromRgb(arguments: String): Long? {
        val parts = arguments.split(',', '/', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size !in 3..4) return null
        val channels = parts.take(3).map { channel(it, 255.0) ?: return null }
        val alpha = parts.getOrNull(3)?.let { channel(it, 1.0) ?: return null } ?: 255L
        return (alpha shl 24) or (channels[0] shl 16) or (channels[1] shl 8) or channels[2]
    }

    /** One `rgb()` argument, 0..[scale] or a percentage, as 0..255. */
    private fun channel(text: String, scale: Double): Long? {
        val number = if (text.endsWith('%')) {
            text.dropLast(1).toDoubleOrNull()?.div(100.0)
        } else {
            text.toDoubleOrNull()?.div(scale)
        } ?: return null
        return Math.round(number.coerceIn(0.0, 1.0) * 255.0)
    }
}
