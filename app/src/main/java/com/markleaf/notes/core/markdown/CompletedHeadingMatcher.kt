package com.markleaf.notes.core.markdown

import java.text.Normalizer
import java.util.Locale
import org.commonmark.node.Heading
import org.commonmark.node.Paragraph

/**
 * Normalizes and matches headings representing the completed-tasks section.
 *
 * Matching is Unicode NFC-normalized, trimmed, stripped of inline Markdown
 * emphasis/strikethrough delimiters, case-insensitive, and checks both the
 * configured section name and any localized aliases.
 */
object CompletedHeadingMatcher {

    /**
     * Returns the display name to use when creating a new `Completed` section,
     * falling back to [CompletedTasksConfig.DEFAULT_SECTION_NAME] if blank.
     */
    fun displaySectionName(config: CompletedTasksConfig): String =
        config.sectionName.trim().ifEmpty { CompletedTasksConfig.DEFAULT_SECTION_NAME }

    /**
     * Normalizes [raw] heading text for comparison.
     */
    fun normalizeHeadingName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val plain = stripInlineMarkdown(trimmed).trim()
        return Normalizer.normalize(plain, Normalizer.Form.NFC).lowercase(Locale.ROOT)
    }

    /**
     * Returns `true` if [headingText] matches [config]'s section name or any of
     * its [CompletedTasksConfig.localizedAliases].
     */
    fun matches(headingText: String, config: CompletedTasksConfig): Boolean {
        val candidate = normalizeHeadingName(headingText)
        if (candidate.isEmpty()) return false
        return candidate in acceptedNames(config)
    }

    /**
     * Returns `true` if the AST [heading]'s flat text matches [config].
     */
    fun matches(heading: Heading, config: CompletedTasksConfig): Boolean =
        matches(CommonMarkPreviewAdapter.flatText(heading), config)

    /**
     * Normalized set of heading names accepted for [config].
     */
    fun acceptedNames(config: CompletedTasksConfig): Set<String> {
        val names = LinkedHashSet<String>()
        val primary = normalizeHeadingName(displaySectionName(config))
        if (primary.isNotEmpty()) names.add(primary)
        for (alias in config.localizedAliases) {
            val normalized = normalizeHeadingName(alias)
            if (normalized.isNotEmpty()) names.add(normalized)
        }
        return names
    }

    private fun stripInlineMarkdown(text: String): String {
        val document = CommonMarkPreviewAdapter.parseBlocks(text) ?: return text
        val onlyChild = document.firstChild
        return if (onlyChild is Paragraph && onlyChild.next == null) {
            CommonMarkPreviewAdapter.flatText(onlyChild)
        } else {
            text
        }
    }
}
