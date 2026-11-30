package com.markleaf.notes.data.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Group notes by tag (#632), through the repository's own transform. */
class AppSettingsRepositoryTagGroupsTest {

    private val store = InMemoryPreferencesDataStore()
    private val repo = AppSettingsRepository(store)

    @Test
    fun `an untouched store keeps the list ungrouped, with Untagged to open`() = runTest {
        val settings = repo.settings.first()

        assertFalse(settings.notesGroupByTag)
        assertEquals(emptyList<String>(), settings.tagGroupOrder)
        assertEquals("untagged", settings.tagGroupsOpen)
    }

    @Test
    fun `grouping, order and open groups round-trip`() = runTest {
        repo.setNotesGroupByTag(true)
        repo.setTagGroupOrder(listOf("Work", " journal ", "", "work"))
        repo.setTagGroupsOpen("#work")

        val settings = repo.settings.first()
        assertTrue(settings.notesGroupByTag)
        assertEquals(listOf("work", "journal"), settings.tagGroupOrder)
        assertEquals("#work", settings.tagGroupsOpen)

        repo.setTagGroupOrder(emptyList())
        assertEquals(emptyList<String>(), repo.settings.first().tagGroupOrder)
    }
}
