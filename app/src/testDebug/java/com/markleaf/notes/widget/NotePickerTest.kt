package com.markleaf.notes.widget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.theme.MarkleafTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class NotePickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Picking a note is the only way to finish placing the widget. In a split
     * screen at the largest font the size chips alone are taller than the
     * window, so the notes must be reachable by scrolling past them (#783).
     */
    @Test
    fun aNoteCanBePickedWhenTheSizeChipsFillTheWindow() {
        var picked: String? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                MarkleafTheme {
                    Box(Modifier.size(width = 360.dp, height = 200.dp)) {
                        NotePicker(
                            notes = listOf(note("a", "Groceries"), note("b", "Packing list")),
                            textSize = WidgetTextSize.GIANT,
                            onTextSize = {},
                            onPick = { picked = it.id }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag(NOTE_PICKER_TAG).performScrollToNode(hasText("Packing list"))
        composeRule.onNodeWithText("Packing list").performClick()

        composeRule.runOnIdle { assertEquals("b", picked) }
    }

    private fun note(id: String, title: String) = Note(
        id = id,
        title = title,
        contentMarkdown = title,
        excerpt = "",
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH
    )
}
