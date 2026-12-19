package com.markleaf.notes.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A grid tile's title and excerpt take the same room whatever they say (#756).
 * On a tablet a title that wrapped onto a second line in Korean and Chinese
 * made its tile 10px taller than the one beside it: the fallback font's lines
 * are taller than the Latin ones `minLines` is worked out from.
 *
 * The test fonts have no Korean, so the taller first line is made here with a
 * larger first word instead. That reaches the same place in Compose, a first
 * line taller than the floor allows for, and the last assertion of the first
 * test checks that it really does: the plain `Text` the tiles used before comes
 * out taller with the very same text.
 *
 * mdpi, so a dp is a pixel.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-mdpi")
class GridTileTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aTitleWithATallerFirstLineTakesTheSameRoomAsAShortOne() {
        val style = Typography.titleSmall
        composeRule.setContent {
            Column(Modifier.width(140.dp)) {
                // An ordinary tile before the change: a short title on its
                // two-line floor.
                Text("Floor", style = style, minLines = 2, maxLines = 2, modifier = Modifier.testTag("floor"))
                GridTileText("Short", style, lines = 2, modifier = Modifier.testTag("short"))
                GridTileText(tallFirstLine("Wrapped", 28.sp), style, lines = 2, modifier = Modifier.testTag("wrapped"))
                Text(
                    text = tallFirstLine("Before", 28.sp),
                    style = style,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("before")
                )
            }
        }

        val floor = height("floor")
        assertEquals("a short title keeps the height it had", floor, height("short"), 0.01f)
        assertEquals("a wrapped title with a taller first line is no taller", floor, height("wrapped"), 0.01f)
        assertEquals("and it still shows both of its lines", 2, lineCount("Wrapped"))
        assertTrue(
            "the plain Text is expected to grow with this text, or the test proves nothing " +
                "(floor $floor, before ${height("before")})",
            height("before") > floor
        )
    }

    @Test
    fun anExcerptWithATallerFirstLineKeepsItsFourLines() {
        val style = Typography.bodySmall
        composeRule.setContent {
            Column(Modifier.width(140.dp)) {
                Text("Floor", style = style, minLines = 4, maxLines = 4, modifier = Modifier.testTag("floor"))
                GridTileText(tallFirstLine("Excerpt", 24.sp), style, lines = 4, modifier = Modifier.testTag("excerpt"))
            }
        }

        assertEquals(height("floor"), height("excerpt"), 0.01f)
        // Not three: the text is measured without the box's height as a limit,
        // which would have cost it its last line.
        assertEquals(4, lineCount("Excerpt"))
    }

    private fun height(tag: String): Float {
        val bounds = composeRule.onNodeWithTag(tag).getBoundsInRoot()
        return (bounds.bottom - bounds.top).value
    }

    private fun lineCount(firstWord: String): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(firstWord, substring = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single().lineCount
    }

    /** [firstWord] in a larger size, then enough ordinary words to run past four lines. */
    private fun tallFirstLine(firstWord: String, size: TextUnit): AnnotatedString = buildAnnotatedString {
        withStyle(SpanStyle(fontSize = size)) { append(firstWord) }
        append(" and then enough ordinary words to run well past the fourth line of a narrow grid tile")
        append(" so that the last line it is allowed ends in an ellipsis")
    }
}
