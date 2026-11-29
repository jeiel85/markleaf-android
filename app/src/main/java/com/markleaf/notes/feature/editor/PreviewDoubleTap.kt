package com.markleaf.notes.feature.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Calls [onDoubleTap] for a double tap anywhere in this element (#622),
 * including on the preview's text, links and checkboxes.
 *
 * It only watches: the events are read in the initial pass and never
 * consumed, so the text's selection, a link's tap and the list's scroll work
 * as they did. A `detectTapGestures` here would see nothing over text, where
 * the selection container takes the taps first, and that is most of a note.
 * A press that moves past touch slop is a scroll and not a tap, and so is a
 * second finger.
 */
internal fun Modifier.onPreviewDoubleTap(enabled: Boolean, onDoubleTap: () -> Unit): Modifier =
    if (!enabled) this else composed {
        val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
        pointerInput(Unit) {
            awaitEachGesture {
                val firstDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val firstUp = awaitTapUp(firstDown.position, viewConfiguration.touchSlop)
                    ?: return@awaitEachGesture
                val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                } ?: return@awaitEachGesture
                // The second tap belongs to the first only near it; Android's own
                // double-tap allows about this much more than the tap slop.
                if ((secondDown.position - firstUp.position).getDistance() > viewConfiguration.touchSlop * 4) {
                    return@awaitEachGesture
                }
                awaitTapUp(secondDown.position, viewConfiguration.touchSlop) ?: return@awaitEachGesture
                currentOnDoubleTap()
            }
        }
    }

/** The lift that ends a tap begun at [start], or null when it turned into a drag or a pinch. */
private suspend fun AwaitPointerEventScope.awaitTapUp(start: Offset, slop: Float): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        if (event.changes.size > 1) return null
        val change = event.changes.firstOrNull() ?: return null
        if ((change.position - start).getDistance() > slop) return null
        if (!change.pressed) return change
    }
}
