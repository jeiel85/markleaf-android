package com.markleaf.notes.feature.editor

import com.markleaf.notes.data.settings.DateInsertStyle
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The text `/date`, Today's date and Pick a date insert for [dateTime] (#617).
 *
 * Plain java.time, so a test can pin every style without a device. [locale]
 * is the app's language; [is24Hour] the device's clock, which the long form's
 * time follows the way the notes list does. [DateInsertStyle.ISO_TIME] stays
 * on the 24-hour clock whatever the device says: it is the sortable form.
 *
 * A custom pattern that can't format falls back to the ISO date rather than
 * inserting nothing, so a typo in Settings never makes the button look broken.
 */
internal fun formatInsertedDate(
    dateTime: LocalDateTime,
    style: DateInsertStyle,
    customPattern: String,
    locale: Locale,
    is24Hour: Boolean
): String = when (style) {
    DateInsertStyle.ISO -> dateTime.toLocalDate().toString()
    DateInsertStyle.ISO_TIME -> dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT))
    DateInsertStyle.LONG -> longDate(dateTime, locale)
    DateInsertStyle.LONG_TIME -> longDate(dateTime, locale) + " " + clockTime(dateTime, locale, is24Hour)
    DateInsertStyle.CUSTOM -> formatCustom(dateTime, customPattern, locale) ?: dateTime.toLocalDate().toString()
}

/**
 * [pattern] formatted for [dateTime], or null when it isn't a pattern java.time
 * can use for a local date and time: a syntax error, an empty pattern, or a
 * field such as a time zone that a date picked in the editor doesn't have.
 */
internal fun formatCustom(dateTime: LocalDateTime, pattern: String, locale: Locale): String? {
    if (pattern.isBlank()) return null
    return try {
        DateTimeFormatter.ofPattern(pattern, locale).format(dateTime)
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: DateTimeException) {
        null
    }
}

/**
 * Whether this style writes a time, so Pick a date should ask for one after
 * the date. For a custom pattern, any hour, minute, second or AM/PM letter
 * outside quotes counts.
 */
internal fun DateInsertStyle.writesTime(customPattern: String): Boolean = when (this) {
    DateInsertStyle.ISO, DateInsertStyle.LONG -> false
    DateInsertStyle.ISO_TIME, DateInsertStyle.LONG_TIME -> true
    DateInsertStyle.CUSTOM -> customPatternWritesTime(customPattern)
}

private fun customPatternWritesTime(pattern: String): Boolean {
    var quoted = false
    for (c in pattern) {
        when {
            c == '\'' -> quoted = !quoted
            !quoted && c in TIME_LETTERS -> return true
        }
    }
    return false
}

private const val TIME_LETTERS = "HhKkmsSaBnN"

private fun longDate(dateTime: LocalDateTime, locale: Locale): String =
    dateTime.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

private fun clockTime(dateTime: LocalDateTime, locale: Locale, is24Hour: Boolean): String =
    dateTime.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))
