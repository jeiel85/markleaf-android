package com.markleaf.notes.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The selection bar's title keeps the count in view (#750). With a large system
 * font and four actions beside it, "5 selected" was cut to "Selected…" and the
 * number was the part that disappeared.
 *
 * Native graphics, so text is measured with real font widths: the legacy mode's
 * widths say "12 selected" fits in 40dp.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class SelectionCountTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun wideTitleShowsTheWholePhrase() {
        composeRule.setContent {
            Box(Modifier.width(300.dp)) { SelectionCount(5) }
        }
        composeRule.onNodeWithText("5 selected").assertIsDisplayed()
    }

    @Test
    fun narrowTitleKeepsTheNumberAndReadsTheWholePhrase() {
        // Wide enough for "12", too narrow for "12 selected".
        composeRule.setContent {
            Box(Modifier.width(40.dp)) { SelectionCount(12) }
        }
        composeRule.onNodeWithText("12").assertExists()
        composeRule.onNodeWithText("12 selected").assertDoesNotExist()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("12 selected"))
        ).assertExists()
    }

    @Test
    fun nothingPickedStaysAPhrase() {
        composeRule.setContent {
            Box(Modifier.width(24.dp)) { SelectionCount(0) }
        }
        composeRule.onNodeWithText("Select notes").assertExists()
    }
}
