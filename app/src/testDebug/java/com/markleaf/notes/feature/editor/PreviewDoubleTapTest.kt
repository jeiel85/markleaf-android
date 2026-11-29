package com.markleaf.notes.feature.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** "Double-tap the preview to edit" (#622): the gesture, apart from the editor. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class PreviewDoubleTapTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var doubleTaps = 0
    private var childClicks = 0

    private fun render(enabled: Boolean = true) {
        composeRule.setContent {
            Box(
                Modifier
                    .size(300.dp)
                    .testTag("preview")
                    .onPreviewDoubleTap(enabled) { doubleTaps++ }
            ) {
                // Selectable text and a clickable row, as in the preview: they
                // take taps first, which is why the gesture only watches.
                SelectionContainer {
                    Text(
                        "Some selectable text in the preview",
                        Modifier.size(300.dp).clickable { childClicks++ }
                    )
                }
            }
        }
    }

    @Test
    fun aDoubleTapOnTextThatTakesTapsStillCounts() {
        render()

        composeRule.onNodeWithTag("preview").performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals(1, doubleTaps)
    }

    @Test
    fun aSingleTapIsLeftToTheText() {
        render()

        composeRule.onNodeWithTag("preview").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()

        assertEquals(0, doubleTaps)
        assertEquals(1, childClicks)
    }

    @Test
    fun aScrollIsNotATap() {
        render()

        composeRule.onNodeWithTag("preview").performTouchInput {
            swipeUp()
            swipeUp()
        }
        composeRule.waitForIdle()

        assertEquals(0, doubleTaps)
    }

    @Test
    fun offMeansNothingIsWatched() {
        render(enabled = false)

        composeRule.onNodeWithTag("preview").performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals(0, doubleTaps)
    }
}
