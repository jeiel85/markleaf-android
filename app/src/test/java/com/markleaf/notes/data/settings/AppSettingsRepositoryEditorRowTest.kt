package com.markleaf.notes.data.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The three options added for #622, #624 and #627, through the repository's own transform. */
class AppSettingsRepositoryEditorRowTest {

    private val store = InMemoryPreferencesDataStore()
    private val repo = AppSettingsRepository(store)

    @Test
    fun `an untouched store keeps the editor as it was`() = runTest {
        val settings = repo.settings.first()

        assertEquals(emptyList<String>(), settings.rowFormattingActions)
        assertFalse(settings.formattingHints)
        assertFalse(settings.doubleTapPreviewToEdit)
    }

    @Test
    fun `row formatting actions keep their order and drop blanks and repeats`() = runTest {
        repo.setRowFormattingActions(listOf("BOLD", " LINK ", "", "BOLD", "FUTURE_ACTION"))
        assertEquals(listOf("BOLD", "LINK", "FUTURE_ACTION"), repo.settings.first().rowFormattingActions)

        repo.setRowFormattingActions(emptyList())
        assertEquals(emptyList<String>(), repo.settings.first().rowFormattingActions)
    }

    @Test
    fun `formatting hints and double tap round-trip`() = runTest {
        repo.setFormattingHints(true)
        repo.setDoubleTapPreviewToEdit(true)
        assertTrue(repo.settings.first().formattingHints)
        assertTrue(repo.settings.first().doubleTapPreviewToEdit)

        repo.setFormattingHints(false)
        repo.setDoubleTapPreviewToEdit(false)
        assertFalse(repo.settings.first().formattingHints)
        assertFalse(repo.settings.first().doubleTapPreviewToEdit)
    }
}
