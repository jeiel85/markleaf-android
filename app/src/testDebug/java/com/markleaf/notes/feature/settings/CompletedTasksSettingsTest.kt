package com.markleaf.notes.feature.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.ui.theme.MarkleafTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * UI coverage for Settings → Notes → Completed tasks (#776): secondary controls
 * stay hidden while the main toggle is off, appear and persist once enabled,
 * and Settings search locates the option on the Notes page.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class CompletedTasksSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun renderCompletedTasksSettings(repo: AppSettingsRepository) {
        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                val appSettings by repo.settings.collectAsState(initial = AppSettings())
                val scope = rememberCoroutineScope()
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CompletedTasksSettings(
                        appSettings = appSettings,
                        settingsRepository = repo,
                        scope = scope
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun secondaryLabels(): List<String> = listOf(
        context.getString(R.string.completed_tasks_mode_label),
        context.getString(R.string.completed_tasks_grouping_label),
        context.getString(R.string.completed_tasks_heading_label),
        context.getString(R.string.completed_tasks_insert_order_label),
        context.getString(R.string.collapse_completed_section)
    )

    @Test
    fun secondaryControlsAreHiddenWhileMainToggleIsOff() {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        renderCompletedTasksSettings(repo)

        composeRule.onNodeWithText(context.getString(R.string.auto_move_completed_tasks)).assertExists()
        secondaryLabels().forEach { label ->
            composeRule.onNodeWithText(label).assertDoesNotExist()
        }
    }

    @Test
    fun enablingMainToggleRevealsSecondaryControlsAndPinsDefaultHeading() {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        renderCompletedTasksSettings(repo)

        composeRule.onNode(isToggleable()).performClick()
        composeRule.waitForIdle()

        secondaryLabels().forEach { label ->
            composeRule.onNodeWithText(label).performScrollTo().assertExists()
        }

        val persisted = runBlocking { repo.settings.first() }
        assertTrue(persisted.autoMoveCompletedTasks)
        assertEquals(
            context.getString(R.string.completed_section_default_name),
            persisted.completedTasksHeading
        )
    }

    @Test
    fun secondaryControlsPersistModeGroupingHeadingOrderAndCollapse() {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore()).also {
            runBlocking {
                it.setAutoMoveCompletedTasks(
                    enabled = true,
                    defaultHeading = context.getString(R.string.completed_section_default_name)
                )
            }
        }
        renderCompletedTasksSettings(repo)

        composeRule.onNodeWithText(context.getString(R.string.completed_tasks_mode_modify_file))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.completed_tasks_grouping_single_block))
            .performScrollTo()
            .performClick()
        composeRule.onNode(hasSetTextAction())
            .performScrollTo()
            .performTextReplacement("Finished")
        composeRule.onNodeWithText(context.getString(R.string.completed_tasks_insert_order_beginning))
            .performScrollTo()
            .performClick()
        // Two switches are mounted when enabled: main toggle (0) and collapse toggle (1).
        composeRule.onAllNodes(isToggleable())[1]
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val persisted = runBlocking { repo.settings.first() }
        assertEquals(CompletedTasksMode.MODIFY_FILE, persisted.completedTasksMode)
        assertEquals(CompletedTasksGrouping.SINGLE_BLOCK, persisted.completedTasksGrouping)
        assertEquals("Finished", persisted.completedTasksHeading)
        assertEquals(CompletedTasksInsertOrder.BEGINNING, persisted.completedTasksInsertOrder)
        assertFalse(persisted.collapseCompletedSection)
    }

    @Test
    fun disablingMainToggleHidesSecondaryControlsAgain() {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore()).also {
            runBlocking {
                it.setAutoMoveCompletedTasks(
                    enabled = true,
                    defaultHeading = context.getString(R.string.completed_section_default_name)
                )
            }
        }
        renderCompletedTasksSettings(repo)

        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.waitForIdle()

        secondaryLabels().forEach { label ->
            composeRule.onNodeWithText(label).assertDoesNotExist()
        }
        assertFalse(runBlocking { repo.settings.first().autoMoveCompletedTasks })
    }

    @Test
    fun settingsSearchFindsCompletedTasksSettingOnNotesPage() {
        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) { SettingsScreen(onBack = {}) }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).performTextInput("completed")
        composeRule.waitForIdle()

        val title = context.getString(R.string.auto_move_completed_tasks)
        composeRule.onNode(
            hasClickAction() and SemanticsMatcher("result titled $title") {
                it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text == title
            }
        ).assertIsDisplayed()
    }

    @Test
    fun aLateStoredHeadingDoesNotUndoNewerTyping() {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        var appSettings by mutableStateOf(
            AppSettings(autoMoveCompletedTasks = true, completedTasksHeading = "Completed")
        )
        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CompletedTasksSettings(appSettings, repo, rememberCoroutineScope())
                }
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Done")

        // The value stored two keystrokes ago arrives now.
        appSettings = appSettings.copy(completedTasksHeading = "Do")
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction() and hasText("Done")).assertExists()
    }
}
