package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Find in note from preview (#417): the overflow menu offers it there, it
 * counts matches in the rendered text, offers no replace row, and stepping to a
 * match inside a collapsed `<details>` section opens that section.
 *
 * Each test waits for the note's text before its first tap. The editor reads
 * the note off the main thread, which `waitForIdle` does not wait for, and the
 * step that finishes loading also sets the mode the note opens in. A tap on
 * Preview that got in first was undone by it: Find then opened over the editor,
 * with its replace row, and the test failed in a full run now and then while
 * passing alone.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class EditorPreviewFindTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }

    @Test
    fun findInPreviewCountsRenderedMatchesAndOpensCollapsedSections() {
        val content = "# Pears\n\n**pear** tart\n\n<details>\n<summary>More</summary>\n\nhidden pear\n</details>"
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Pears",
                    contentMarkdown = content,
                    excerpt = "",
                    createdAt = Instant.now(),
                    updatedAt = Instant.now()
                )
            )
        }
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())

        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitForIdle()
        awaitNoteText("tart")

        composeRule.onNodeWithContentDescription(context.getString(R.string.preview)).performClick()
        composeRule.onNodeWithText("hidden pear").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.find_in_note)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("pear")

        // "Pears" heading, the bold "pear", and the one in the collapsed section.
        // "**pear**" in the source would not match "pear tart" as rendered text.
        composeRule.onNodeWithText("1/3").assertExists()
        composeRule.onNodeWithText(context.getString(R.string.replace_all_matches)).assertDoesNotExist()

        val next = context.getString(R.string.find_next_match)
        composeRule.onNodeWithContentDescription(next).performClick()
        composeRule.onNodeWithContentDescription(next).performClick()
        composeRule.onNodeWithText("3/3").assertExists()
        composeRule.onNodeWithText("hidden pear").assertExists()
    }

    @Test
    fun switchingToPreviewWithEditorFindOpenDoesNotActOnTheOldQuery() {
        // A Codex review finding: find closes on a mode switch one frame late,
        // and that frame used to expand the section holding the first match.
        val noteId = createNote("# Pears\n\n<details>\n<summary>More</summary>\n\nhidden pear\n</details>")
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())

        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitForIdle()
        awaitNoteText("hidden pear")

        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.find_in_note)).performClick()
        // The find field is the first of the bar's two text fields (find, replace).
        composeRule.onAllNodes(
            hasSetTextAction() and !hasContentDescription(context.getString(R.string.note_content))
        )[0].performTextInput("hidden")

        composeRule.onNodeWithContentDescription(context.getString(R.string.preview)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("hidden pear").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.find_next_match)).assertDoesNotExist()
    }

    @Test
    fun steppingToAMatchDeepInsideATallRowScrollsWithinThatRow() {
        // A Codex review finding: every occurrence in one row maps to the same
        // LazyColumn item, so scrolling to the item alone left a match further
        // down a long paragraph (or table, or code block) off screen.
        val paragraph = "needle start " + "filler words ".repeat(600) + "needle end"
        val noteId = createNote("# Tall\n\n$paragraph")
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())

        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitForIdle()
        awaitNoteText("needle start")

        composeRule.onNodeWithContentDescription(context.getString(R.string.preview)).performClick()
        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.find_in_note)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("needle")
        composeRule.onNodeWithText("1/2").assertExists()
        val paragraphNode = composeRule.onNodeWithText("needle start", substring = true)
        val topAtFirstMatch = paragraphNode.getUnclippedBoundsInRoot().top

        composeRule.onNodeWithContentDescription(context.getString(R.string.find_next_match)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("2/2").assertExists()
        // The paragraph is several screens tall; its last words are only on
        // screen once the row has moved well above where it started.
        val screenHeight = composeRule.onRoot().getUnclippedBoundsInRoot().let { it.bottom - it.top }
        val moved = topAtFirstMatch - paragraphNode.getUnclippedBoundsInRoot().top
        assertTrue("paragraph moved only $moved; expected more than a screen ($screenHeight)", moved > screenHeight)
    }

    @Test
    fun rowsRecomposingWithFindOpenDoNotPullTheViewBackToTheMatch() {
        // A review finding: revealing the current match fired whenever its row
        // was recomposed into a new slot, not only when the user stepped. With
        // find left open, scrolling back up and opening a section above the
        // match shifted the rows and yanked the view down to the match again.
        val paragraph = "needle start " + "filler words ".repeat(600) + "needle end"
        val noteId = createNote("<details>\n<summary>More</summary>\n\nhidden body\n</details>\n\n$paragraph")
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore())

        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitForIdle()
        awaitNoteText("needle start")

        composeRule.onNodeWithContentDescription(context.getString(R.string.preview)).performClick()
        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.find_in_note)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("needle")
        composeRule.onNodeWithContentDescription(context.getString(R.string.find_next_match)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2/2").assertExists()

        // Back to the top by hand, then open the section above the match.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("More").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("hidden body").assertIsDisplayed()
    }

    /**
     * Waits until the editor has loaded the note and shows [text]. A substring
     * match: in Edit the whole note is one text field.
     */
    private fun awaitNoteText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun createNote(content: String): String {
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Pears",
                    contentMarkdown = content,
                    excerpt = "",
                    createdAt = Instant.now(),
                    updatedAt = Instant.now()
                )
            )
        }
        return noteId
    }
}
