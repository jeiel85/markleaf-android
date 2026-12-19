package com.markleaf.notes.ui.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth

/**
 * A grid tile's title or excerpt: up to [lines] lines of [text], in a box that
 * is always exactly as tall as [lines] blank lines of [style], whatever the
 * text says (#756).
 *
 * `Text(minLines = n, maxLines = n)` looks like it does the same, and for most
 * notes it does. But `minLines` is only a floor, worked out from Latin letters,
 * and Compose leaves the first line of a text as tall as its font. A title
 * that really wraps onto two lines and is drawn by a taller fallback font
 * (Korean, Chinese, Japanese) therefore came out a few dp taller than the
 * floor, and its tile taller than its neighbours: 10px in the trash on a
 * tablet at density 2.5. The notes grid and Locked notes built their tiles
 * the same way.
 *
 * So the height comes from a blank text instead, the same way the photo tile
 * keeps its height (#754), and the real text is measured with no height limit
 * and laid over it. It must not be given the box's height as a limit: with an
 * ellipsis, a text that is taller than its limit gives up a whole line to fit.
 * What sticks out, a few pixels of line spacing, lands in the gap under the
 * text.
 *
 * The box is as wide as the text, as a plain `Text` would be, so a
 * right-to-left title still starts where it did.
 */
@Composable
fun GridTileText(
    text: String,
    style: TextStyle,
    lines: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    GridTileText(AnnotatedString(text), style, lines, modifier, color)
}

/** [GridTileText] for text that carries its own spans. */
@Composable
fun GridTileText(
    text: AnnotatedString,
    style: TextStyle,
    lines: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    Layout(
        content = {
            // Only here for its height. Blank, so it says nothing to TalkBack
            // either way; the cleared semantics keep it out of the tile's
            // merged text as well.
            Text(
                text = "",
                style = style,
                minLines = lines,
                maxLines = lines,
                modifier = Modifier.clearAndSetSemantics { }
            )
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val sizer = measurables[0].measure(loose)
        val label = measurables[1].measure(loose.copy(maxHeight = Constraints.Infinity))
        layout(
            width = constraints.constrainWidth(label.width),
            height = constraints.constrainHeight(sizer.height)
        ) {
            label.placeRelative(0, 0)
        }
    }
}
