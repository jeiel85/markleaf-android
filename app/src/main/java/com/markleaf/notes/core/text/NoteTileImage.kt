package com.markleaf.notes.core.text

/**
 * The picture a grid tile shows in place of its excerpt (#754).
 *
 * A note that opens with a photo has nothing to show on its tile but the
 * photo's raw `![](attachments/…)` line, so several such notes look the same.
 * This finds that photo: an image written alone on one of the note's first two
 * non-blank lines (the title line and the one after it). An image further down
 * is left alone — the note's opening words are a better preview there.
 *
 * Only a relative path to a file inside the app counts; a web address or an
 * absolute path is never loaded, so a tile can't reach outside the app's
 * attachments. A code fence ends the search: an image line inside one is code.
 */
object NoteTileImage {

    /** How many non-blank lines from the top are looked at. */
    private const val LINES_LOOKED_AT = 2

    // `![alt](path)` or `![alt](<path>)`, optionally with a "title", alone on
    // the line. Alt text with brackets and paths with spaces are not matched;
    // such a line keeps its text excerpt, as every note did before.
    private val IMAGE_LINE = Regex("""^!\[[^\[\]\n]*]\(\s*<?([^\s<>()]+)>?(?:\s+"[^"\n]*")?\s*\)$""")

    private val FENCE = Regex("""^(```|~~~)""")

    /** The relative path of the note's leading image, or null when it has none. */
    fun leadingImage(content: String): String? {
        var looked = 0
        for (raw in content.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (FENCE.containsMatchIn(line)) return null
            val path = IMAGE_LINE.matchEntire(line)?.groupValues?.get(1)
            if (path != null && isLocalPath(path)) return path
            if (++looked >= LINES_LOOKED_AT) return null
        }
        return null
    }

    private fun isLocalPath(path: String): Boolean =
        !path.contains(':') && !path.startsWith("/") && !path.split('/').contains("..")
}
