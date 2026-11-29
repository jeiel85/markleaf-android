package com.markleaf.notes.feature.editor

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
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
import com.markleaf.notes.data.settings.DateInsertStyle
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #617: `/pick` opens a date picker and inserts the picked date in the user's
 * Date format; a format with a time asks for the time after the date.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class EditorPickDateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }

    private fun show(style: DateInsertStyle) {
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Log",
                    contentMarkdown = "Log\n",
                    excerpt = "",
                    createdAt = Instant.now(),
                    updatedAt = Instant.now()
                )
            )
        }
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore()).also {
            runBlocking { it.setDateInsertStyle(style) }
        }
        composeRule.setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Log", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        field().performTextInputSelection(TextRange(4))
        field().performTextInput("/pick")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.quick_insert_pick_date)).performClick()
        composeRule.waitForIdle()
    }

    private fun field() = composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
    private fun text() = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test
    fun withADateOnlyFormatTheDateIsInsertedAtOnce() {
        show(DateInsertStyle.ISO)

        composeRule.onNodeWithText(context.getString(R.string.pick_date_insert)).performClick()
        composeRule.waitForIdle()

        assertEquals("Log\n" + LocalDate.now(), text())
    }

    @Test
    fun withATimeInTheFormatTheTimeIsAskedForNext() {
        show(DateInsertStyle.ISO_TIME)

        composeRule.onNodeWithText(context.getString(R.string.pick_date_next)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.pick_date_insert)).performClick()
        composeRule.waitForIdle()

        val inserted = text().removePrefix("Log\n")
        assertTrue(inserted, inserted.matches(Regex("""${LocalDate.now()} \d{2}:\d{2}""")))
    }
}
