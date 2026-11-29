package com.markleaf.notes.core.text

/**
 * A note's own background colour (#618, D089), as text: `#RRGGBB`.
 *
 * Text because that is how it is written into the note's file and the sidecar
 * index, and a person reading either should see a colour code they recognise.
 * Opaque on purpose: a translucent background would show the theme through it
 * and look different in light and dark mode, which is not the colour picked.
 */
object NoteColors {

    private val hex = Regex("^#?([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")

    /**
     * [raw] as `#RRGGBB` in capitals, or null when it is not a colour. Takes
     * the forms a person types: with or without `#`, three or six digits.
     */
    fun normalize(raw: String?): String? {
        val digits = hex.find(raw?.trim().orEmpty())?.groupValues?.get(1) ?: return null
        val six = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
        return "#" + six.uppercase()
    }

    /** [color], already normalised, as an opaque ARGB value for Compose's `Color(Long)`. */
    fun argb(color: String): Long = 0xFF000000L or color.removePrefix("#").toLong(16)

    /** An opaque ARGB value as `#RRGGBB`. */
    fun fromArgb(argb: Long): String = "#%06X".format(argb and 0xFFFFFFL)

    /**
     * The swatches the picker offers before the sliders: soft enough that the
     * text on them stays easy to read, in both themes, since the colour is the
     * same in both.
     */
    val presets: List<String> = listOf(
        "#FFF3B0", // yellow
        "#FFD8A8", // orange
        "#FFC9C9", // red
        "#FCC2D7", // pink
        "#E5DBFF", // violet
        "#D0EBFF", // blue
        "#C3FAE8", // teal
        "#D3F9D8", // green
        "#E9ECEF" // grey
    )
}
