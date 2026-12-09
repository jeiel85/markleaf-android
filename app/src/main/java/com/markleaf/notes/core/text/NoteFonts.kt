package com.markleaf.notes.core.text

/**
 * A note's own body font (#692, D096), as text: `sans`, `serif` or
 * `monospace`.
 *
 * Only the built-in faces. A font file the reader imported (#510) lives on one
 * device under a generated name, so naming it in a note would mean nothing on
 * the next device or in another app; a note that wants it keeps the app's font.
 * Lower-case words rather than the Settings enum's names because the value is written
 * into the note's file, where a person reads it.
 */
object NoteFonts {

    const val SANS = "sans"
    const val SERIF = "serif"
    const val MONOSPACE = "monospace"

    /** The values a note can carry, in the order the picker offers them. */
    val all: List<String> = listOf(SANS, SERIF, MONOSPACE)

    /**
     * [raw] as one of [all], or null when it names none of them. Case and
     * surrounding spaces are ignored, and `mono` is read as [MONOSPACE].
     */
    fun normalize(raw: String?): String? = when (raw?.trim()?.lowercase()) {
        SANS -> SANS
        SERIF -> SERIF
        MONOSPACE, "mono" -> MONOSPACE
        else -> null
    }
}
