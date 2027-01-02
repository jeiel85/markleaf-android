package com.markleaf.notes.core.markdown

import java.util.Locale

/**
 * Parses per-note YAML frontmatter overrides for completed-tasks grouping.
 *
 * Only the leading frontmatter block closed by `---` or `...` is inspected;
 * unclosed blocks are ignored so notes starting with a thematic break remain
 * untouched.
 */
object CompletedTasksFrontmatter {

    const val KEY_AUTO_MOVE_COMPLETED = "markleaf_auto_move_completed"
    const val KEY_COMPLETED_HEADING = "markleaf_completed_heading"
    const val KEY_COMPLETED_MODE = "markleaf_completed_mode"

    private const val BOM = '\uFEFF'

    /** Parsed valid override values; `null` means inherit the global setting. */
    data class Overrides(
        val enabled: Boolean? = null,
        val sectionName: String? = null,
        val mode: CompletedTasksMode? = null
    ) {
        companion object {
            val EMPTY = Overrides()
        }
    }

    /**
     * Returns the 0-based inclusive line range of the leading YAML frontmatter
     * block (including opening and closing delimiters), or `null` if [markdown]
     * does not start with a properly closed frontmatter block.
     */
    fun frontmatterLineRange(markdown: String): IntRange? {
        if (markdown.isEmpty()) return null
        val lines = markdown.split('\n')
        val firstLine = lines[0].removePrefix(BOM.toString()).trimEnd('\r').trimEnd()
        if (firstLine != "---") return null

        for (index in 1 until lines.size) {
            val candidate = lines[index].trimEnd('\r').trimEnd()
            if (candidate == "---" || candidate == "...") {
                return 0..index
            }
        }
        return null
    }

    /**
     * Extracts valid completed-tasks overrides from [markdown]'s leading YAML
     * frontmatter block. Missing keys and invalid values are ignored.
     */
    fun parseOverrides(markdown: String): Overrides {
        val range = frontmatterLineRange(markdown) ?: return Overrides.EMPTY
        if (range.last <= range.first + 1) return Overrides.EMPTY

        val lines = markdown.split('\n')
        var enabled: Boolean? = null
        var sectionName: String? = null
        var mode: CompletedTasksMode? = null

        for (index in (range.first + 1) until range.last) {
            val rawLine = lines[index].trimEnd('\r')
            // Ignore blank lines, comments, and indented/nested YAML entries.
            if (rawLine.isEmpty() || rawLine[0].isWhitespace() || rawLine.startsWith('#')) {
                continue
            }
            val colonIndex = rawLine.indexOf(':')
            if (colonIndex <= 0) continue

            val key = rawLine.substring(0, colonIndex).trim()
            val rawValue = stripYamlComment(rawLine.substring(colonIndex + 1).trim())
            if (rawValue.isEmpty()) continue

            when (key) {
                KEY_AUTO_MOVE_COMPLETED -> parseBoolean(rawValue)?.let { enabled = it }
                KEY_COMPLETED_HEADING -> unquoteYamlString(rawValue).trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let { sectionName = it }
                KEY_COMPLETED_MODE -> parseMode(rawValue)?.let { mode = it }
            }
        }

        return Overrides(
            enabled = enabled,
            sectionName = sectionName,
            mode = mode
        )
    }

    /**
     * Resolves the effective [CompletedTasksConfig] for [markdown] by applying
     * valid frontmatter overrides over [global].
     */
    fun resolveEffectiveConfig(
        markdown: String,
        global: CompletedTasksConfig
    ): CompletedTasksConfig {
        val overrides = parseOverrides(markdown)
        if (overrides == Overrides.EMPTY) return global
        return global.copy(
            enabled = overrides.enabled ?: global.enabled,
            sectionName = overrides.sectionName ?: global.sectionName,
            mode = overrides.mode ?: global.mode
        )
    }

    private fun parseBoolean(rawValue: String): Boolean? =
        when (unquoteYamlString(rawValue).trim().lowercase(Locale.ROOT)) {
            "true" -> true
            "false" -> false
            else -> null
        }

    private fun parseMode(rawValue: String): CompletedTasksMode? =
        when (unquoteYamlString(rawValue).trim().lowercase(Locale.ROOT)) {
            "preview" -> CompletedTasksMode.PREVIEW_ONLY
            "file" -> CompletedTasksMode.MODIFY_FILE
            else -> null
        }

    private fun stripYamlComment(rawValue: String): String {
        var inSingleQuote = false
        var inDoubleQuote = false
        var i = 0
        while (i < rawValue.length) {
            val ch = rawValue[i]
            when {
                inDoubleQuote -> {
                    if (ch == '\\' && i + 1 < rawValue.length) {
                        i += 2
                        continue
                    }
                    if (ch == '"') {
                        inDoubleQuote = false
                    }
                }

                inSingleQuote -> {
                    if (ch == '\'' && i + 1 < rawValue.length && rawValue[i + 1] == '\'') {
                        i += 2
                        continue
                    }
                    if (ch == '\'') {
                        inSingleQuote = false
                    }
                }

                ch == '"' -> inDoubleQuote = true
                ch == '\'' -> inSingleQuote = true
                ch == '#' && (i == 0 || rawValue[i - 1] == ' ' || rawValue[i - 1] == '\t') -> {
                    return rawValue.substring(0, i).trimEnd()
                }
            }
            i++
        }
        return rawValue.trimEnd()
    }

    private fun unquoteYamlString(value: String): String {
        if (value.length < 2) return value
        val first = value.first()
        val last = value.last()
        if (first == '"' && last == '"') {
            return value.substring(1, value.length - 1)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        }
        if (first == '\'' && last == '\'') {
            return value.substring(1, value.length - 1)
                .replace("''", "'")
        }
        return value
    }
}
