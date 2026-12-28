package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.viewmodel.UntouchedNewNotes
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #768: while the editor holds a note it would discard on the way out, that
 * note is on record for a start that follows a killed process — and off it
 * again as soon as there is something to keep, or the discard has run.
 *
 * What the next start does with the record is NoteLeftEmptyTest's; this is the
 * editor's half, the record following what is on screen. One scenario, in a
 * file of its own, for the reason given in [EditorDiscardsBlankNoteTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class EditorRecordsNoteHeldEmptyTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }

    @After
    fun tearDown() = UntouchedNewNotes.clearForTest()

    @Test
    fun aNoteClearedInTheEditorIsOnRecordUntilItHoldsSomethingOrIsDiscarded() {
        val noteId = UUID.randomUUID().toString()
        val note = Note(
            id = noteId,
            title = "typed and cut",
            contentMarkdown = "typed and cut",
            excerpt = "typed and cut",
            createdAt = Instant.now(),
            updatedAt = Instant.now()
        )
        runBlocking { repo.createNote(note) }
        // As "+" marks it, so the list's half of the same signal shows (#782).
        UntouchedNewNotes.add(noteId)
        fun listed() = UntouchedNewNotes.withoutUntouched(listOf(note)).isNotEmpty()
        var showEditor by mutableStateOf(true)
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())
        fun recorded(): String? = runBlocking { settings.noteHeldEmpty() }
        fun type(text: String) {
            composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
                .performTextReplacement(text)
        }

        composeRule.setContent {
            val hostScope = rememberCoroutineScope()
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (showEditor) {
                    EditorScreen(
                        noteId = noteId,
                        onBack = {},
                        settingsRepository = settings,
                        hostScope = hostScope
                    )
                }
            }
        }
        // The note loads on another thread; typing before it has would be
        // typing into the empty field the load then replaces.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("typed and cut", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        assertNull("a note with text in it is not on record", recorded())
        assertTrue("a note with text in it is listed", listed())

        // Select all and cut: the step in the report.
        type("")
        composeRule.waitUntil(timeoutMillis = 5_000) { recorded() == noteId }
        assertFalse("the list leaves out a new note that Back would delete", listed())

        type("kept after all")
        composeRule.waitUntil(timeoutMillis = 5_000) { recorded() == null }
        assertTrue("listed again once it holds something", listed())

        type("")
        composeRule.waitUntil(timeoutMillis = 5_000) { recorded() == noteId }

        // Leaving runs the discard, which takes the note off the record itself.
        showEditor = false
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { repo.getNote(noteId) } == null && recorded() == null
        }
    }
}
