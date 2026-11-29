package com.markleaf.notes.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.markleaf.notes.data.settings.DateInsertStyle
import java.time.LocalDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #617: the date format `/date`, Today's date and Pick a date write with. */
class DateInsertFormatTest {

    private val moment = LocalDateTime.of(2026, 11, 28, 13, 12)

    private fun format(style: DateInsertStyle, pattern: String = "", locale: Locale = Locale.US, is24Hour: Boolean = true) =
        formatInsertedDate(moment, style, pattern, locale, is24Hour)

    @Test
    fun theDefaultIsTheIsoDateItAlwaysWas() {
        assertEquals("2026-11-28", format(DateInsertStyle.ISO))
        assertEquals(DateInsertStyle.ISO, DateInsertStyle.fromStored(null))
        assertEquals(DateInsertStyle.ISO, DateInsertStyle.fromStored("NOT_A_STYLE"))
    }

    @Test
    fun isoWithTimeStaysOnTheTwentyFourHourClock() {
        assertEquals("2026-11-28 13:12", format(DateInsertStyle.ISO_TIME, is24Hour = false))
    }

    @Test
    fun theLongFormIsSpelledInTheAppLanguage() {
        assertEquals("Saturday, November 28, 2026", format(DateInsertStyle.LONG))
        assertTrue(format(DateInsertStyle.LONG, locale = Locale.SIMPLIFIED_CHINESE).contains("星期六"))
    }

    @Test
    fun theLongFormsTimeFollowsTheDeviceClock() {
        assertEquals("Saturday, November 28, 2026 13:12", format(DateInsertStyle.LONG_TIME))
        assertEquals("Saturday, November 28, 2026 1:12 PM", format(DateInsertStyle.LONG_TIME, is24Hour = false))
    }

    @Test
    fun aCustomPatternWritesTheReportersExample() {
        assertEquals(
            "November 28, 2026, Saturday, 13:12",
            format(DateInsertStyle.CUSTOM, "MMMM d, yyyy, EEEE, HH:mm")
        )
        assertEquals("Note of 28.11.2026", format(DateInsertStyle.CUSTOM, "'Note of' dd.MM.yyyy"))
    }

    @Test
    fun aCustomPatternThatCantFormatFallsBackToTheIsoDate() {
        assertEquals("2026-11-28", format(DateInsertStyle.CUSTOM, ""))
        assertEquals("2026-11-28", format(DateInsertStyle.CUSTOM, "yyyy-MM-dd {"))
        // A time zone: a picked date has none, so java.time throws at format time.
        assertEquals("2026-11-28", format(DateInsertStyle.CUSTOM, "yyyy-MM-dd z"))
        assertNull(formatCustom(moment, "'unclosed", Locale.US))
    }

    @Test
    fun pickADateAsksForATimeOnlyWhenTheFormatWritesOne() {
        assertFalse(DateInsertStyle.ISO.writesTime(""))
        assertFalse(DateInsertStyle.LONG.writesTime(""))
        assertTrue(DateInsertStyle.ISO_TIME.writesTime(""))
        assertTrue(DateInsertStyle.LONG_TIME.writesTime(""))
        assertTrue(DateInsertStyle.CUSTOM.writesTime("d MMM HH:mm"))
        assertTrue(DateInsertStyle.CUSTOM.writesTime("h a"))
        assertFalse(DateInsertStyle.CUSTOM.writesTime("EEEE d MMMM yyyy"))
        // Letters inside quotes are text, not fields: "at" has an `a` and a `t`.
        assertFalse(DateInsertStyle.CUSTOM.writesTime("d MMM 'at home'"))
    }

    @Test
    fun slashDateAndTheRowInsertTheFormattedText() {
        val typed = "/date"
        val value = TextFieldValue(typed, TextRange(typed.length))
        val query = detectQuickInsertQuery(value)!!

        val slash = applyQuickInsertCommand(value, query, QuickInsertCommand.DATE, dateText = "28.11.2026")
        val row = EditorFormattingAction.DATE.applyTo(TextFieldValue(""), dateText = "28.11.2026")

        assertEquals("28.11.2026", slash.text)
        assertEquals("28.11.2026", (row as EditorFormattingResult.Edited).value.text)
    }

    @Test
    fun pickADateClearsTheSlashQueryAndAsksForThePicker() {
        val typed = "Due /pick"
        val value = TextFieldValue(typed, TextRange(typed.length))
        val query = detectQuickInsertQuery(value)

        assertNull("a slash in the middle of a line is not a query", query)

        val atStart = TextFieldValue("/pick", TextRange(5))
        val applied = applyQuickInsertCommand(atStart, detectQuickInsertQuery(atStart)!!, QuickInsertCommand.PICK_DATE)
        assertEquals("", applied.text)
        assertEquals(EditorFormattingResult.PickDate, EditorFormattingAction.PICK_DATE.applyTo(atStart))
    }
}
