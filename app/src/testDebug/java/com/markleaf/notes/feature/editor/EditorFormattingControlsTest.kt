package com.markleaf.notes.feature.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.data.settings.SnippetButton
import com.markleaf.notes.ui.theme.MarkleafTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
@OptIn(ExperimentalTestApi::class)
class EditorFormattingControlsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun collapsedEntryOpensCompletePanel() {
        val expanded = mutableStateOf(false)
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .assertIsDisplayed()
            .assertIsEnabled()
            .assert(hasStateDescription("Collapsed"))
            .performClick()

        composeRule.onNodeWithContentDescription("Formatting")
            .assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithText("Inline").assertIsDisplayed()
        composeRule.onNodeWithText("Bold").assertIsDisplayed()
        composeRule.onNodeWithText("Insert image").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun selectedTextShowsContextActionsAndInvokesBold() {
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(selectionActive = true) },
            onAction = { picked = it }
        )

        composeRule.onNodeWithContentDescription("Bold").assertIsDisplayed().performClick()

        assertEquals(EditorFormattingAction.BOLD, picked)
        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()
    }

    @Test
    fun panelActionClosesPanelAndInvokesAction() {
        val expanded = mutableStateOf(true)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithText("Code block").performScrollTo().performClick()

        assertEquals(EditorFormattingAction.CODE_BLOCK, picked)
        assertEquals(false, expanded.value)
    }

    /**
     * Input: the expanded panel. Output: the table and callout rows are there
     * and dispatch their actions.
     *
     * Before #390 both were reachable only by typing `/`, which is a shape a
     * beginner has to already know to look for — the panel is where someone who
     * does not know the syntax goes.
     */
    @Test
    fun panelOffersTableAndCallout() {
        val expanded = mutableStateOf(true)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithText("Callout").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Table").performScrollTo().performClick()

        assertEquals(EditorFormattingAction.TABLE, picked)
        assertEquals(false, expanded.value)
    }

    /**
     * Input: the expanded panel. Output: the wikilink and date rows are there,
     * under the labels the slash menu already uses, and dispatch their actions.
     *
     * The same omission as [panelOffersTableAndCallout], found from the other
     * end: #424 is a user who searched this panel for a way to link a note,
     * did not find one, and filed a request for something `/wiki` had done
     * since v2.22.0.
     */
    @Test
    fun panelOffersWikilinkAndDate() {
        val expanded = mutableStateOf(true)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        // Curly apostrophe on purpose — this asserts the shipped string, not a
        // lookalike typed into the test.
        composeRule.onNodeWithText("Today\u2019s date").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Link to note").performScrollTo().performClick()

        assertEquals(EditorFormattingAction.WIKILINK, picked)
        assertEquals(false, expanded.value)
    }

    @Test
    fun keyboardOpenMovesFocusToFirstPanelAction() {
        val expanded = mutableStateOf(false)
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .performSemanticsAction(SemanticsActions.RequestFocus)
            .assertIsFocused()
            .performKeyInput {
            pressKey(Key.Enter)
        }

        assertEquals(true, expanded.value)
        composeRule.onNodeWithText("Bold").assertIsFocused()
    }

    @Test
    fun keyboardCanInvokeFocusedPanelAction() {
        val expanded = mutableStateOf(false)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .performSemanticsAction(SemanticsActions.RequestFocus)
            .performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithText("Bold")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.Enter) }

        assertEquals(EditorFormattingAction.BOLD, picked)
        assertEquals(false, expanded.value)
    }

    @Test
    fun formattingShortcutWorksWhilePanelHasKeyboardFocus() {
        val expanded = mutableStateOf(false)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .performSemanticsAction(SemanticsActions.RequestFocus)
            .performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithText("Bold")
            .assertIsFocused()
            .performKeyInput {
                keyDown(Key.CtrlLeft)
                pressKey(Key.I)
                keyUp(Key.CtrlLeft)
            }

        assertEquals(EditorFormattingAction.ITALIC, picked)
        assertEquals(false, expanded.value)
    }

    @Test
    fun keyboardNavigationWrapsInsideExpandedPanel() {
        val expanded = mutableStateOf(false)
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .performSemanticsAction(SemanticsActions.RequestFocus)
            .performKeyInput { pressKey(Key.Enter) }
        composeRule.onNodeWithText("Bold")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionUp) }

        // The last row: Attach file since #620 (Record audio is left out with no recorder).
        composeRule.onNodeWithText("Attach file").assertIsFocused()
    }

    @Test
    fun escapeDismissesExpandedPanel() {
        val expanded = mutableStateOf(true)
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it }
        )

        composeRule.onNodeWithText("Bold")
            .performSemanticsAction(SemanticsActions.RequestFocus)
            .performKeyInput { pressKey(Key.Escape) }

        assertEquals(false, expanded.value)
    }

    @Test
    fun selectedContextActionClosesAnOpenPanel() {
        val expanded = mutableStateOf(true)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(selectionActive = true, expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithContentDescription("Bold").performClick()

        assertEquals(EditorFormattingAction.BOLD, picked)
        assertEquals(false, expanded.value)
    }

    @Test
    fun disabledEntryCannotOpenPanel() {
        val expanded = mutableStateOf(false)
        render(
            state = { EditorFormattingUiState(expanded = expanded.value, enabled = false) },
            onExpandedChange = { expanded.value = it }
        )

        composeRule.onNodeWithContentDescription("Formatting")
            .assertIsNotEnabled()
            .performClick()

        assertEquals(false, expanded.value)
    }

    @Test
    fun undoAndRedoAreDisabledUntilThereIsSomethingToStepTo() {
        var undone = 0
        render(state = { EditorFormattingUiState() }, onUndo = { undone++ })

        composeRule.onNodeWithContentDescription("Undo")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()
        composeRule.onNodeWithContentDescription("Redo").assertIsNotEnabled()

        assertEquals(0, undone)
    }

    @Test
    fun undoAndRedoInvokeTheirCallbacks() {
        var undone = 0
        var redone = 0
        render(
            state = { EditorFormattingUiState(canUndo = true, canRedo = true) },
            onUndo = { undone++ },
            onRedo = { redone++ }
        )

        composeRule.onNodeWithContentDescription("Undo").assertIsEnabled().performClick()
        composeRule.onNodeWithContentDescription("Redo").assertIsEnabled().performClick()

        assertEquals(1, undone)
        assertEquals(1, redone)
    }

    @Test
    fun undoStaysAvailableWhileTextIsSelected() {
        render(state = { EditorFormattingUiState(selectionActive = true, canUndo = true) })

        composeRule.onNodeWithContentDescription("Undo").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithContentDescription("Bold").assertIsDisplayed()
    }

    /** The row mounted for undo alone: "Show formatting button" is off (#331). */
    @Test
    fun theRowCanCarryUndoWithoutTheFormattingEntry() {
        render(
            state = {
                EditorFormattingUiState(canUndo = true, showFormattingEntry = false)
            }
        )

        composeRule.onNodeWithContentDescription("Undo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Redo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Formatting").assertDoesNotExist()
    }

    @Test
    fun undoIsDisabledWhileTheNoteIsStillLoading() {
        render(state = { EditorFormattingUiState(enabled = false, canUndo = true) })

        composeRule.onNodeWithContentDescription("Undo").assertIsNotEnabled()
    }

    @Test
    fun snippetsSitAfterTheFormattingButtonAndCloseThePanelWhenTapped() {
        val expanded = mutableStateOf(true)
        val snippets = listOf(
            SnippetButton(label = "NG", text = "[[Nei Gong]]"),
            SnippetButton(label = "", text = "[[{|}]]")
        )
        var picked: SnippetButton? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value, snippets = snippets) },
            onExpandedChange = { expanded.value = it },
            onSnippet = { picked = it }
        )

        composeRule.onNodeWithText("[[]]").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Insert snippet: [[Nei Gong]]")
            .assertIsDisplayed()
            .performClick()

        assertEquals(snippets[0], picked)
        assertEquals(false, expanded.value)
        composeRule.onNodeWithContentDescription("Formatting").assertIsDisplayed()
    }

    @Test
    fun aSelectionShowsNoSnippets() {
        render(
            state = {
                EditorFormattingUiState(
                    selectionActive = true,
                    snippets = listOf(SnippetButton(label = "NG", text = "[[Nei Gong]]"))
                )
            }
        )

        composeRule.onNodeWithText("NG").assertDoesNotExist()
    }

    /** #625: the panel has its own way out, for when nothing in it was wanted. */
    @Test
    fun thePanelsCloseButtonClosesItWithoutAnAction() {
        val expanded = mutableStateOf(true)
        var picked: EditorFormattingAction? = null
        render(
            state = { EditorFormattingUiState(expanded = expanded.value) },
            onExpandedChange = { expanded.value = it },
            onAction = { picked = it }
        )

        composeRule.onNodeWithText("Inline").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed().performClick()

        assertEquals(false, expanded.value)
        assertEquals(null, picked)
        composeRule.onNodeWithText("Inline").assertDoesNotExist()
    }

    /** #624: panel actions the user put on the row, in their order, beside `Aa`. */
    @Test
    fun rowActionsShowOnTheEntryRowAndRunTheirAction() {
        val picked = mutableListOf<EditorFormattingAction>()
        render(
            state = {
                EditorFormattingUiState(
                    rowActions = listOf(EditorFormattingAction.CHECKLIST, EditorFormattingAction.HEADING)
                )
            },
            onAction = { picked += it }
        )

        composeRule.onNodeWithContentDescription("Checkbox").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Heading").assertIsDisplayed().performClick()

        assertEquals(listOf(EditorFormattingAction.CHECKLIST, EditorFormattingAction.HEADING), picked)
    }

    @Test
    fun aRecordRowActionStaysHiddenWithoutARecorder() {
        render(
            state = {
                EditorFormattingUiState(
                    rowActions = listOf(EditorFormattingAction.RECORD_AUDIO, EditorFormattingAction.HEADING),
                    canRecordAudio = false
                )
            }
        )

        composeRule.onNodeWithContentDescription("Heading").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Record audio").assertDoesNotExist()
    }

    private fun render(
        state: () -> EditorFormattingUiState,
        onExpandedChange: (Boolean) -> Unit = {},
        onAction: (EditorFormattingAction) -> Unit = {},
        onUndo: () -> Unit = {},
        onRedo: () -> Unit = {},
        onSnippet: (SnippetButton) -> Unit = {}
    ) {
        composeRule.setContent {
            MarkleafTheme(dynamicColor = false) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.BottomStart
                ) {
                    EditorFormattingControls(
                        state = state(),
                        onExpandedChange = onExpandedChange,
                        onAction = onAction,
                        modifier = Modifier,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onSnippet = onSnippet
                    )
                }
            }
        }
    }
}
