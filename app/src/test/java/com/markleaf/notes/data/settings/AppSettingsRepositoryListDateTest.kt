package com.markleaf.notes.data.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Date in the list (#631), through the repository's own transform. */
class AppSettingsRepositoryListDateTest {

    private val store = InMemoryPreferencesDataStore()
    private val repo = AppSettingsRepository(store)

    @Test
    fun `an untouched store keeps the list's last-edited relative date`() = runTest {
        val settings = repo.settings.first()

        assertEquals(ListDateField.UPDATED, settings.listDateField)
        assertNull(settings.listDateStyle)
        assertEquals("", settings.listDatePattern)
    }

    @Test
    fun `field, style and pattern round-trip, and null goes back to relative`() = runTest {
        repo.setListDateField(ListDateField.CREATED)
        repo.setListDateStyle(DateInsertStyle.CUSTOM)
        repo.setListDatePattern("yyyy-MM-dd EEEE HH:mm")
        val set = repo.settings.first()
        assertEquals(ListDateField.CREATED, set.listDateField)
        assertEquals(DateInsertStyle.CUSTOM, set.listDateStyle)
        assertEquals("yyyy-MM-dd EEEE HH:mm", set.listDatePattern)

        repo.setListDateStyle(null)
        val relative = repo.settings.first()
        assertNull(relative.listDateStyle)
        assertEquals("the pattern is kept for the next time Custom is picked", "yyyy-MM-dd EEEE HH:mm", relative.listDatePattern)
    }

    @Test
    fun `the list date is separate from the date that slash date inserts`() = runTest {
        repo.setListDateStyle(DateInsertStyle.LONG_TIME)

        assertEquals(DateInsertStyle.ISO, repo.settings.first().dateInsertStyle)
    }
}
