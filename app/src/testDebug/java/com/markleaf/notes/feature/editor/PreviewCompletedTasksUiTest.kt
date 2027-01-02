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
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.markdown.SimpleMarkdownPreview
import com.markleaf.notes.core.markdown.preview.MarkdownPreviewList
import com.markleaf.notes.core.markdown.preview.PreviewCompletedTasksTransformer
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.theme.MarkleafTheme
import java.time.Instant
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
 * End-to-end Preview UI tests for completed-tasks grouping (#776):
 * - Collapsible `Completed (N)` section with accessible `stateDescription`
 * - Expanded state preserved when another task moves into the same section
 * - Exclusion from the Table of Contents outline
 * - Auto-expansion when tapping an internal `#completed` anchor link
 * - ~1 s cancellation window and single-Undo commit in `EditorScreen`
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class PreviewCompletedTasksUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }

    private fun openEditorInPreview(
        markdown: String,
        mode: CompletedTasksMode = CompletedTasksMode.PREVIEW_ONLY,
        collapseInPreview: Boolean = true,
        waitForText: String = "Work"
    ): String {
        val noteId = UUID.randomUUID().toString()
        runBlocking {
            repo.createNote(
                Note(
                    id = noteId,
                    title = "Tasks",
                    contentMarkdown = markdown,
                    excerpt = "",
                    createdAt = Instant.now(),
                    updatedAt = Instant.now()
                )
            )
        }
        val settings = AppSettingsRepository(InMemoryPreferencesDataStore()).also {
            runBlocking {
                it.setOpenNotesInPreview(true)
                it.setAutoMoveCompletedTasks(true, defaultHeading = "Completed")
                it.setCompletedTasksMode(mode)
                it.setCollapseCompletedSection(collapseInPreview)
            }
        }
        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    EditorScreen(noteId = noteId, onBack = {}, settingsRepository = settings)
                }
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(waitForText, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        return noteId
    }

    @Test
    fun completedSectionStartsCollapsedWithCountAndAccessibleStateDescription() {
        val markdown = """
            ## Work
            - [x] Ship release
            - [ ] Write docs
            - [x] Tag build
        """.trimIndent()
        val config = CompletedTasksConfig(
            enabled = true,
            mode = CompletedTasksMode.PREVIEW_ONLY,
            collapseInPreview = true
        )

        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                var toggled by remember { mutableStateOf<Set<Int>>(emptySet()) }
                val lines = remember {
                    PreviewCompletedTasksTransformer.transform(
                        markdown = markdown,
                        parsedLines = SimpleMarkdownPreview.parse(markdown),
                        config = config
                    )
                }
                MarkdownPreviewList(
                    lines = lines,
                    toggledSectionIds = toggled,
                    onToggleSection = { id ->
                        toggled = if (id in toggled) toggled - id else toggled + id
                    }
                )
            }
        }

        val collapsedLabel = context.getString(R.string.collapsed)
        val expandedLabel = context.getString(R.string.expanded)

        composeRule.onNodeWithText("Write docs", substring = true).assertExists()
        composeRule.onNodeWithText("Ship release", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(" (2)").assertExists()
        composeRule.onNodeWithText("Completed")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, collapsedLabel))

        composeRule.onNodeWithText("Completed").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Completed")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, expandedLabel))
        composeRule.onNodeWithText("Ship release", substring = true).assertExists()
        composeRule.onNodeWithText("Tag build", substring = true).assertExists()
    }

    @Test
    fun expandedCompletedSectionStaysExpandedWhenAnotherTaskMovesIntoIt() {
        val markdown = """
            # Tasks

            ## Work
            - [ ] Second task
            - [x] First task
        """.trimIndent()
        openEditorInPreview(markdown, mode = CompletedTasksMode.PREVIEW_ONLY)

        // Expand the Completed (1) section.
        composeRule.onNodeWithText("First task", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("First task", substring = true).assertExists()

        // Check Second task and advance past the ~1 s window.
        composeRule.onNodeWithText("☐ Second task").performTouchInput {
            click(centerLeft.copy(x = 4f))
        }
        composeRule.mainClock.advanceTimeBy(1_200L)
        composeRule.waitForIdle()

        // Section count updates to (2) while remaining expanded.
        composeRule.onNodeWithText(" (2)").assertExists()
        composeRule.onNodeWithText("First task", substring = true).assertExists()
        composeRule.onNodeWithText("Second task", substring = true).assertExists()
    }

    @Test
    fun completedSectionIsExcludedFromTableOfContents() {
        val markdown = """
            # Project

            ## Work
            - [x] Done task
            - [ ] Open task

            ## Notes
            Body text
        """.trimIndent()
        openEditorInPreview(markdown, mode = CompletedTasksMode.PREVIEW_ONLY)

        composeRule.onNodeWithText("Completed").assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.table_of_contents)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Project").assertExists()
        composeRule.onNodeWithText("Work").assertExists()
        composeRule.onNodeWithText("Notes").assertExists()
        composeRule.onNodeWithText("Completed").assertDoesNotExist()
    }

    @Test
    fun tappingCompletedAnchorLinkExpandsCollapsedCompletedSection() {
        val markdown = """
            [Jump completed](#completed)

            ## Work
            - [x] Shipped item
            - [ ] Open item
        """.trimIndent()
        val config = CompletedTasksConfig(
            enabled = true,
            mode = CompletedTasksMode.PREVIEW_ONLY,
            collapseInPreview = true
        )

        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                var toggled by remember { mutableStateOf<Set<Int>>(emptySet()) }
                val lines = remember {
                    PreviewCompletedTasksTransformer.transform(
                        markdown = markdown,
                        parsedLines = SimpleMarkdownPreview.parse(markdown),
                        config = config
                    )
                }
                MarkdownPreviewList(
                    lines = lines,
                    toggledSectionIds = toggled,
                    onToggleSection = { id ->
                        toggled = if (id in toggled) toggled - id else toggled + id
                    }
                )
            }
        }

        composeRule.onNodeWithText("Shipped item", substring = true).assertDoesNotExist()

        composeRule.onNodeWithText("Jump completed").performTouchInput {
            click(centerLeft.copy(x = 12f))
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Shipped item", substring = true).assertExists()
        composeRule.onNodeWithText("Completed").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                context.getString(R.string.expanded)
            )
        )
    }

    @Test
    fun tappingTaskInModifyFileCanBeCancelledWithinWindowAndCommitsInOneUndoStep() {
        val original = """
            # Plan

            ## Work
            - [ ] Alpha
            - [ ] Beta
        """.trimIndent()
        openEditorInPreview(original, mode = CompletedTasksMode.MODIFY_FILE)

        composeRule.mainClock.autoAdvance = false
        try {
            // First tap enters the ~1 s pending window (marker flips to ☑, no Completed yet).
            composeRule.onNodeWithText("☐ Alpha").performTouchInput {
                click(centerLeft.copy(x = 4f))
            }
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.onNodeWithText("☑ Alpha").assertExists()
            composeRule.onNodeWithText("Completed").assertDoesNotExist()

            // Second tap within 1 s cancels without touching the note.
            composeRule.onNodeWithText("☑ Alpha").performTouchInput {
                click(centerLeft.copy(x = 4f))
            }
            composeRule.mainClock.advanceTimeBy(1_500L)
            composeRule.onNodeWithText("☐ Alpha").assertExists()
            composeRule.onNodeWithText("Completed").assertDoesNotExist()

            // Tap again and let the 1 s window complete.
            composeRule.onNodeWithText("☐ Alpha").performTouchInput {
                click(centerLeft.copy(x = 4f))
            }
            composeRule.mainClock.advanceTimeBy(1_100L)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Completed").assertExists()
        composeRule.onNodeWithText(" (1)").assertExists()

        // Switch to Edit mode, verify the moved Markdown, and revert in a single Undo step.
        composeRule.onNodeWithContentDescription(context.getString(R.string.edit)).performClick()
        composeRule.waitForIdle()

        val field = composeRule.onNodeWithContentDescription(context.getString(R.string.note_content))
        val movedText = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue(
            "expected moved Completed heading in editor text, got:\n$movedText",
            movedText.contains("### Completed\n- [x] Alpha")
        )

        composeRule.onNodeWithContentDescription(context.getString(R.string.undo)).performClick()
        composeRule.waitForIdle()

        val undoneText = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals(original, undoneText)
    }

    @Test
    fun creatingCompletedUnderAnotherHeadingKeepsExpandedSectionOpenInPreviewOnly() {
        val markdown = """
            # Tasks

            ## A
            - [x] Done A
            - [ ] Open A

            ## B
            - [ ] Open B
        """.trimIndent()
        openEditorInPreview(markdown, mode = CompletedTasksMode.PREVIEW_ONLY, waitForText = "Open B")

        // Expand Completed under ## A.
        composeRule.onNodeWithText("Done A", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Done A", substring = true).assertExists()

        // Complete the first task under ## B so a second virtual Completed section appears.
        composeRule.onNodeWithText("☐ Open B").performTouchInput {
            click(centerLeft.copy(x = 4f))
        }
        composeRule.mainClock.advanceTimeBy(1_200L)
        composeRule.waitForIdle()

        // ## A's Completed stays expanded while ## B's newly created Completed starts collapsed.
        assertEquals(2, composeRule.onAllNodesWithText("Completed").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Done A", substring = true).assertExists()
        composeRule.onNodeWithText("Open B", substring = true).assertDoesNotExist()
    }

    @Test
    fun creatingCompletedUnderAnotherHeadingKeepsExpandedSectionOpenInModifyFile() {
        val markdown = """
            # Tasks

            ## A
            - [ ] Open A

            ### Completed
            - [x] Done A

            ## B
            - [ ] Open B
        """.trimIndent()
        openEditorInPreview(markdown, mode = CompletedTasksMode.MODIFY_FILE, waitForText = "Open B")

        // Expand Completed under ## A.
        composeRule.onNodeWithText("Done A", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Done A", substring = true).assertExists()

        // Complete the first task under ## B so ### Completed is created under ## B.
        composeRule.onNodeWithText("☐ Open B").performTouchInput {
            click(centerLeft.copy(x = 4f))
        }
        composeRule.mainClock.advanceTimeBy(1_200L)
        composeRule.waitForIdle()

        // ## A's Completed stays expanded while ## B's newly created Completed starts collapsed.
        assertEquals(2, composeRule.onAllNodesWithText("Completed").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Done A", substring = true).assertExists()
        composeRule.onNodeWithText("Open B", substring = true).assertDoesNotExist()
    }
}
