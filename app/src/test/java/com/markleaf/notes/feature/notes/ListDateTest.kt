package com.markleaf.notes.feature.notes

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.data.settings.DateInsertStyle
import com.markleaf.notes.data.settings.ListDateField
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The date under a row of the notes list (#631). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class ListDateTest {

    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val context: Context =
        app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.US) })

    // Created on a Monday morning, last edited years earlier than any "today",
    // so the relative form falls through to its plain date.
    private val note = Note(
        id = "n",
        title = "Plan",
        contentMarkdown = "# Plan",
        excerpt = "",
        createdAt = Instant.parse("2026-11-30T10:24:00Z"),
        updatedAt = Instant.parse("2020-01-02T08:05:00Z")
    )

    @Before
    fun useTwentyFourHourClock() {
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, "24")
    }

    private fun format(field: ListDateField, style: DateInsertStyle?, pattern: String = "") =
        formatListDate(context, note, field, style, pattern, ZoneOffset.UTC)

    @Test
    fun `by default the list shows when the note was last edited, in the short form`() {
        assertEquals("2020.01.02", format(ListDateField.UPDATED, null))
    }

    @Test
    fun `created picks the creation date`() {
        assertEquals("2026-11-30 10:24", format(ListDateField.CREATED, DateInsertStyle.ISO_TIME))
        assertEquals("2020-01-02 08:05", format(ListDateField.UPDATED, DateInsertStyle.ISO_TIME))
    }

    /** The reporter's two examples. */
    @Test
    fun `the full date, weekday and time can be shown`() {
        assertEquals("Monday, November 30, 2026 10:24", format(ListDateField.CREATED, DateInsertStyle.LONG_TIME))
        assertEquals(
            "2026-11-30 Monday 10:24",
            format(ListDateField.CREATED, DateInsertStyle.CUSTOM, "yyyy-MM-dd EEEE HH:mm")
        )
    }

    @Test
    fun `a custom pattern that can't format shows the date rather than nothing`() {
        assertEquals("2026-11-30", format(ListDateField.CREATED, DateInsertStyle.CUSTOM, "yyyy-'MM"))
    }
}
