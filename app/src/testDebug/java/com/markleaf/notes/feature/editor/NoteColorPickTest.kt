package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #618: picking a note's background colour from the editor stores it on the
 * note and leaves the editor as it was.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class NoteColorPickTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }

    /**
     * The first colour must not rebuild what is under the theme: a wrapper
     * that only wraps when there is a colour moved the editor to another place
     * in the composition, which disposes it and resets its text, caret and Undo.
     */
    /** The picker on its own: a swatch, then Apply, gives that colour back. */
    @Test
    fun a_theDialogGivesBackThePickedSwatch() {
        var picked: String? = "unset"
        composeRule.setContent {
            NoteColorDialog(current = null, onPick = { picked = it }, onDismiss = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("#D0EBFF").performClick()
        composeRule.onNodeWithText(context.getString(R.string.note_color_apply)).performClick()
        composeRule.waitForIdle()

        assertEquals("#D0EBFF", picked)
    }

    @Test
    fun a_theDialogRemovesTheColour() {
        var picked: String? = "unset"
        composeRule.setContent {
            NoteColorDialog(current = "#FFF3B0", onPick = { picked = it }, onDismiss = {})
        }
        composeRule.onNodeWithText(context.getString(R.string.note_color_remove)).performClick()
        composeRule.waitForIdle()

        assertEquals(null, picked)
    }

    @Test
    fun theFirstColourKeepsWhatIsUnderTheTheme() {
        var color by mutableStateOf<String?>(null)
        val seen = mutableListOf<Any>()
        composeRule.setContent {
            NoteColorTheme(color) {
                val identity = remember { Any() }
                seen += identity
            }
        }
        composeRule.waitForIdle()
        color = "#FFF3B0"
        composeRule.waitForIdle()
        color = null
        composeRule.waitForIdle()

        assertSame(seen.first(), seen.last())
        assertEquals(1, seen.distinct().size)
    }

    @Test
    fun b_aSwatchPickedInTheEditorIsStoredOnTheNote() {
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Groceries",
                    contentMarkdown = "Groceries\nmilk",
                    excerpt = "",
                    createdAt = Instant.ofEpochMilli(1_000),
                    updatedAt = Instant.ofEpochMilli(1_000)
                )
            )
        }
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())
        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("milk", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        // Typed text that the debounced save has not stored yet must survive the colour.
        val field = composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
        field.performTextInputSelection(TextRange("Groceries\nmilk".length))
        field.performTextInput(" and eggs")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.note_color)).performClick()
        composeRule.onNodeWithContentDescription("#D0EBFF").performClick()
        composeRule.onNodeWithText(context.getString(R.string.note_color_apply)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { repo.getNote(noteId)?.backgroundColor } == "#D0EBFF"
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("milk and eggs", substring = true).fetchSemanticsNodes().let {
            assertEquals("the text typed before picking the colour is still there", true, it.isNotEmpty())
        }
        val stored = runBlocking { repo.getNote(noteId)!! }
        assertEquals("a colour change is an edit", true, stored.updatedAt.isAfter(Instant.ofEpochMilli(1_000)))
    }
}
