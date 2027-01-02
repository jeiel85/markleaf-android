package com.markleaf.notes.data.settings

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Completed-tasks preferences persisted through [AppSettingsRepository]. */
class AppSettingsRepositoryCompletedTasksTest {

    private val store = InMemoryPreferencesDataStore()
    private val repo = AppSettingsRepository(store)

    @Test
    fun `an untouched store keeps completed-tasks grouping off with documented defaults`() = runTest {
        val settings = repo.settings.first()

        assertFalse(settings.autoMoveCompletedTasks)
        assertEquals(CompletedTasksMode.PREVIEW_ONLY, settings.completedTasksMode)
        assertEquals(CompletedTasksGrouping.PER_HEADING, settings.completedTasksGrouping)
        assertNull(settings.completedTasksHeading)
        assertEquals(CompletedTasksInsertOrder.END, settings.completedTasksInsertOrder)
        assertTrue(settings.collapseCompletedSection)
    }

    @Test
    fun `all six completed-tasks preferences round-trip`() = runTest {
        repo.setAutoMoveCompletedTasks(true, defaultHeading = "Done")
        repo.setCompletedTasksMode(CompletedTasksMode.MODIFY_FILE)
        repo.setCompletedTasksGrouping(CompletedTasksGrouping.SINGLE_BLOCK)
        repo.setCompletedTasksHeading("  Finished  ")
        repo.setCompletedTasksInsertOrder(CompletedTasksInsertOrder.BEGINNING)
        repo.setCollapseCompletedSection(false)

        val settings = repo.settings.first()
        assertTrue(settings.autoMoveCompletedTasks)
        assertEquals(CompletedTasksMode.MODIFY_FILE, settings.completedTasksMode)
        assertEquals(CompletedTasksGrouping.SINGLE_BLOCK, settings.completedTasksGrouping)
        assertEquals("Finished", settings.completedTasksHeading)
        assertEquals(CompletedTasksInsertOrder.BEGINNING, settings.completedTasksInsertOrder)
        assertFalse(settings.collapseCompletedSection)
    }

    @Test
    fun `enabling pins defaultHeading only when no heading is stored yet`() = runTest {
        repo.setAutoMoveCompletedTasks(true, defaultHeading = "  Completed  ")
        assertEquals("Completed", repo.settings.first().completedTasksHeading)

        repo.setAutoMoveCompletedTasks(false)
        repo.setAutoMoveCompletedTasks(true, defaultHeading = "Different")
        assertEquals("Completed", repo.settings.first().completedTasksHeading)

        repo.setCompletedTasksHeading("Custom")
        repo.setAutoMoveCompletedTasks(true, defaultHeading = "Another")
        assertEquals("Custom", repo.settings.first().completedTasksHeading)
    }

    @Test
    fun `enabling with a blank defaultHeading leaves heading unset`() = runTest {
        repo.setAutoMoveCompletedTasks(true, defaultHeading = "   ")

        assertTrue(repo.settings.first().autoMoveCompletedTasks)
        assertNull(repo.settings.first().completedTasksHeading)
    }

    @Test
    fun `clearing heading with null or blank removes the stored value`() = runTest {
        repo.setCompletedTasksHeading("Done")
        assertEquals("Done", repo.settings.first().completedTasksHeading)

        repo.setCompletedTasksHeading("   ")
        assertNull(repo.settings.first().completedTasksHeading)

        repo.setCompletedTasksHeading("Archive")
        repo.setCompletedTasksHeading(null)
        assertNull(repo.settings.first().completedTasksHeading)
    }

    @Test
    fun `unknown stored enum values fall back to defaults`() = runTest {
        store.edit { preferences ->
            preferences[stringPreferencesKey("completed_tasks_mode")] = "UNKNOWN_MODE"
            preferences[stringPreferencesKey("completed_tasks_grouping")] = "UNKNOWN_GROUPING"
            preferences[stringPreferencesKey("completed_tasks_insert_order")] = "UNKNOWN_ORDER"
        }

        val settings = repo.settings.first()
        assertEquals(CompletedTasksMode.PREVIEW_ONLY, settings.completedTasksMode)
        assertEquals(CompletedTasksGrouping.PER_HEADING, settings.completedTasksGrouping)
        assertEquals(CompletedTasksInsertOrder.END, settings.completedTasksInsertOrder)
    }
}
