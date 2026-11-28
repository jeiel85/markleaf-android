package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #614: a Preview button on the row above the keyboard, after `Aa`, off unless
 * the user turns it on. The top bar keeps its own button either way, so with
 * the option on there are two Preview buttons while the editor is open.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class EditorRowPreviewButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }
    private val content = "Groceries\n- [ ] milk\n- [ ] eggs"

    private fun show(rowPreview: Boolean, showFormattingButton: Boolean = true) {
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Groceries",
                    contentMarkdown = content,
                    excerpt = "",
                    createdAt = Instant.now(),
                    updatedAt = Instant.now()
                )
            )
        }
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore()).also {
            runBlocking {
                it.setShowPreviewButtonInRow(rowPreview)
                it.setShowFormattingButton(showFormattingButton)
            }
        }
        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Groceries", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun field() = composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
    private fun previewButtons() =
        composeRule.onAllNodesWithContentDescription(context.getString(R.string.preview))

    private fun select(range: TextRange) {
        field().performTextInputSelection(range)
        composeRule.waitForIdle()
    }

    @Test
    fun offByDefaultOnlyTheTopBarHasAPreviewButton() {
        show(rowPreview = false)
        select(TextRange(content.indexOf("milk")))

        previewButtons().assertCountEquals(1)
    }

    @Test
    fun onTheRowButtonOpensThePreview() {
        show(rowPreview = true)
        select(TextRange(content.indexOf("milk")))
        previewButtons().assertCountEquals(2)

        // The top bar's is first in the tree; the row's comes after the editor.
        previewButtons()[1].performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithContentDescription(context.getString(R.string.note_content))
            .assertCountEquals(0)
        // In the preview the top bar offers Edit, and the row has gone with the editor.
        previewButtons().assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription(context.getString(R.string.edit)).assertCountEquals(1)
    }

    @Test
    fun theRowButtonStandsDownWhileTextIsSelected() {
        show(rowPreview = true)
        select(TextRange(content.indexOf("milk"), content.indexOf("milk") + 4))

        previewButtons().assertCountEquals(1)
    }

    @Test
    fun itKeepsTheRowWhenAaIsOffSoUndoStaysThereToo() {
        show(rowPreview = true, showFormattingButton = false)
        select(TextRange(content.indexOf("milk")))

        previewButtons().assertCountEquals(2)
    }
}
