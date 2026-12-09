package com.markleaf.notes.data.settings

import java.util.Locale
import org.json.JSONException
import org.json.JSONObject

/**
 * A colour theme the reader brought as a file (#679, D095).
 *
 * [light] and [dark] map Material 3 colour role names ([CustomThemeCodec.ROLES])
 * to opaque ARGB. A role a file leaves out is not here: the app draws
 * Markleaf green's colour for it. [name] is what the file calls the theme,
 * empty when it doesn't say.
 */
data class CustomTheme(
    val name: String,
    val light: Map<String, Int>,
    val dark: Map<String, Int>
)

/**
 * The theme file format, version 1 (D095):
 *
 * ```json
 * {
 *   "markleafTheme": 1,
 *   "name": "Morandi blue",
 *   "light": { "primary": "#4F6D8A", "background": "#F4F6F8" },
 *   "dark":  { "primary": "#A9C2DA", "background": "#1B1F24" }
 * }
 * ```
 *
 * Input: the text of a file someone made, often by asking an AI tool, so
 * nothing in it is trusted. Output: a [CustomTheme], or the first thing that
 * keeps it from being one, named by where it is in the file.
 *
 * Strict where a mistake would otherwise go unnoticed: an unknown role name
 * (a typo like `onSurfce`) or a colour that isn't `#RRGGBB` rejects the file
 * rather than quietly drawing Markleaf's colour there. Lenient where nothing is
 * lost: keys outside `light` and `dark` (a description, an author) are ignored,
 * and either mode may be left out.
 *
 * The same format is what Settings stores and what Export writes, so a theme
 * goes out exactly as it came in.
 */
object CustomThemeCodec {
    const val FORMAT_KEY = "markleafTheme"
    const val VERSION = 1

    /** A full file with every role in both modes is about 3 KB; this is plenty. */
    const val MAX_BYTES = 64 * 1024

    const val MAX_NAME_LENGTH = 40

    private const val NAME = "name"
    private const val LIGHT = "light"
    private const val DARK = "dark"

    /**
     * The Material 3 colour roles a file may set, by their Compose names and
     * in the order Export writes them.
     */
    val ROLES: List<String> = listOf(
        "primary", "onPrimary", "primaryContainer", "onPrimaryContainer", "inversePrimary",
        "secondary", "onSecondary", "secondaryContainer", "onSecondaryContainer",
        "tertiary", "onTertiary", "tertiaryContainer", "onTertiaryContainer",
        "background", "onBackground",
        "surface", "onSurface", "surfaceVariant", "onSurfaceVariant", "surfaceTint",
        "inverseSurface", "inverseOnSurface",
        "error", "onError", "errorContainer", "onErrorContainer",
        "outline", "outlineVariant", "scrim",
        "surfaceBright", "surfaceDim",
        "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest",
        "surfaceContainerLow", "surfaceContainerLowest"
    )

    sealed interface ParseResult {
        data class Valid(val theme: CustomTheme) : ParseResult

        /** Not JSON at all, or not a JSON object. */
        data object NotJson : ParseResult

        /** JSON, but without [FORMAT_KEY]: some other file. */
        data object NotATheme : ParseResult

        /** Written for a later version of the format than this app reads. */
        data object Newer : ParseResult

        /** A theme file with a mistake at [at], e.g. `light.primary`. */
        data class Invalid(val at: String) : ParseResult
    }

    fun parse(text: String): ParseResult {
        val json = try {
            JSONObject(text)
        } catch (_: JSONException) {
            return ParseResult.NotJson
        }
        if (!json.has(FORMAT_KEY)) return ParseResult.NotATheme
        val version = json.opt(FORMAT_KEY) as? Number ?: return ParseResult.Invalid(FORMAT_KEY)
        val whole = version.toDouble()
        if (whole != Math.floor(whole) || whole < 1) return ParseResult.Invalid(FORMAT_KEY)
        if (whole > VERSION) return ParseResult.Newer

        val name = when (val raw = json.opt(NAME)) {
            null, JSONObject.NULL -> ""
            is String -> cleanName(raw)
            else -> return ParseResult.Invalid(NAME)
        }
        val light = roles(json, LIGHT) ?: return ParseResult.Invalid(firstProblem(json, LIGHT))
        val dark = roles(json, DARK) ?: return ParseResult.Invalid(firstProblem(json, DARK))
        if (light.isEmpty() && dark.isEmpty()) return ParseResult.Invalid(LIGHT)
        return ParseResult.Valid(CustomTheme(name, light, dark))
    }

    /** The stored theme, or null when there is none or it no longer reads. */
    fun decode(raw: String?): CustomTheme? {
        if (raw.isNullOrBlank()) return null
        return (parse(raw) as? ParseResult.Valid)?.theme
    }

    /** The form Settings stores: the file format, without the roles it left out. */
    fun encode(theme: CustomTheme): String = toJson(theme.name, theme.light, theme.dark).toString()

    /**
     * A file to save or share, indented for reading and with every role in
     * both modes — the colours the app actually draws — so it doubles as the
     * template the issue asked for.
     */
    fun export(name: String, light: Map<String, Int>, dark: Map<String, Int>): String =
        toJson(cleanName(name), light, dark).toString(2) + "\n"

    fun formatColor(argb: Int): String = String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)

    /** `#RRGGBB` (either case) as opaque ARGB; anything else, transparency included, is null. */
    fun parseColor(value: String): Int? {
        if (value.length != 7 || value[0] != '#') return null
        if (!value.substring(1).all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return (0xFF000000L or value.substring(1).toLong(16)).toInt()
    }

    private fun toJson(name: String, light: Map<String, Int>, dark: Map<String, Int>): JSONObject {
        fun mode(colors: Map<String, Int>) = JSONObject().apply {
            ROLES.forEach { role -> colors[role]?.let { put(role, formatColor(it)) } }
        }
        return JSONObject()
            .put(FORMAT_KEY, VERSION)
            .put(NAME, name)
            .put(LIGHT, mode(light))
            .put(DARK, mode(dark))
    }

    /** One mode's roles; empty when the file leaves the mode out, null when it is wrong. */
    private fun roles(json: JSONObject, mode: String): Map<String, Int>? {
        val raw = json.opt(mode)
        if (raw == null || raw == JSONObject.NULL) return emptyMap()
        val obj = raw as? JSONObject ?: return null
        val colors = LinkedHashMap<String, Int>()
        for (role in obj.keys()) {
            if (role !in ROLES) return null
            val color = (obj.opt(role) as? String)?.let { parseColor(it.trim()) } ?: return null
            colors[role] = color
        }
        return colors
    }

    /** Where [roles] stopped for [mode]: the mode itself, or its first bad role. */
    private fun firstProblem(json: JSONObject, mode: String): String {
        val obj = json.opt(mode) as? JSONObject ?: return mode
        for (role in obj.keys()) {
            if (role !in ROLES) return "$mode.$role"
            if ((obj.opt(role) as? String)?.let { parseColor(it.trim()) } == null) return "$mode.$role"
        }
        return mode
    }

    /** One line, no control characters, at most [MAX_NAME_LENGTH] characters. */
    private fun cleanName(raw: String): String {
        val name = raw.replace(Regex("[\\p{Cntrl}\\s]+"), " ").trim().take(MAX_NAME_LENGTH)
        // Cutting at the limit can split an emoji's surrogate pair.
        return name.dropLastWhile { it.isHighSurrogate() }.trim()
    }
}
