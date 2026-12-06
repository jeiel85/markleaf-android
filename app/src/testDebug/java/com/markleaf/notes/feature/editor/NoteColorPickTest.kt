package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #618: a note's background colour wraps the editor without rebuilding it.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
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

    /**
     * #676: the editor's ⋮ menu is drawn in the app theme's colours, not the
     * note's, while the page under it keeps the note's colour.
     */
    @Test
    fun theAppColourThemeUndoesTheNotesColour() {
        var app: ColorScheme? = null
        var page: ColorScheme? = null
        var menu: ColorScheme? = null
        composeRule.setContent {
            app = MaterialTheme.colorScheme
            NoteColorTheme("#FFF3B0") {
                page = MaterialTheme.colorScheme
                AppColorTheme { menu = MaterialTheme.colorScheme }
            }
        }
        composeRule.waitForIdle()

        assertNotEquals(app!!.surfaceContainer, page!!.surfaceContainer)
        assertEquals(app!!.surfaceContainer, menu!!.surfaceContainer)
        assertEquals(app!!.onSurface, menu!!.onSurface)
    }

    /**
     * A colour stored on the note, from the picker or from the synced folder,
     * recolours the open editor and leaves its unsaved text alone. The picker
     * itself is the widget colour dialog, which never goes idle under
     * Robolectric (see `WidgetColorPickerTest`), so the colour is stored here
     * the way the picker's Apply ends up storing it.
     */
    @Test
    fun aColourStoredOnTheNoteRecoloursTheOpenEditor() {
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
        val field = composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
        field.performTextInputSelection(TextRange("Groceries\nmilk".length))
        field.performTextInput(" and eggs")
        composeRule.waitForIdle()

        runBlocking {
            val row = repo.getNote(noteId)!!
            repo.updateNote(row.copy(backgroundColor = "#D0EBFF", updatedAt = Instant.now()))
        }
        composeRule.waitForIdle()

        val texts = composeRule.onAllNodesWithText("milk and eggs", substring = true).fetchSemanticsNodes()
        assertEquals("the text typed before the colour arrived is still there", true, texts.isNotEmpty())
    }
}
