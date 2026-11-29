package com.markleaf.notes.data.settings

/**
 * How `/date`, the Today's date row and Pick a date write a date (#617).
 *
 * [ISO] is what both always inserted (`2026-11-28`), so it stays the default.
 * The long forms are spelled in the app's language; [CUSTOM] uses the user's
 * own `java.time` pattern, kept in [AppSettings.dateInsertPattern].
 */
enum class DateInsertStyle {
    ISO,
    ISO_TIME,
    LONG,
    LONG_TIME,
    CUSTOM;

    companion object {
        fun fromStored(value: String?): DateInsertStyle =
            entries.firstOrNull { it.name == value } ?: ISO
    }
}
