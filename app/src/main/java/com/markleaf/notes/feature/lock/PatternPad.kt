package com.markleaf.notes.feature.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.security.LockPattern

/**
 * The 3x4 dot grid an unlock pattern is drawn on (#643). The dots drawn so far
 * are the caller's state ([dots]): the pad reports each new dot through
 * [onDotsChange] and the whole pattern through [onFinished] when the finger
 * lifts. The caller decides what a finished pattern means and when to clear it.
 */
@Composable
internal fun PatternPad(
    dots: List<Int>,
    onDotsChange: (List<Int>) -> Unit,
    onFinished: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val currentDots by rememberUpdatedState(dots)
    val currentOnDotsChange by rememberUpdatedState(onDotsChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    // Where the finger is while drawing, for the line from the last dot to it.
    var pointer by remember { mutableStateOf<Offset?>(null) }

    val idleColor = MaterialTheme.colorScheme.onSurfaceVariant
    val drawnColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.locked_pattern_pad_description, LockPattern.MIN_DOTS)

    Canvas(
        modifier = modifier
            .widthIn(max = 260.dp)
            .fillMaxWidth()
            .aspectRatio(LockPattern.COLUMNS.toFloat() / LockPattern.ROWS)
            .semantics { contentDescription = description }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                // Every dot the finger passed over between two pointer events,
                // in the order it passed them: a quick stroke can cross a dot
                // with neither event landing on it (Codex).
                fun addDotsAlong(from: Offset, to: Offset, drawn: List<Int>): List<Int> {
                    val crossed = dotsAlong(from, to, Size(size.width.toFloat(), size.height.toFloat()))
                        .filter { it !in drawn }
                    if (crossed.isEmpty()) return drawn
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    return (drawn + crossed).also { currentOnDotsChange(it) }
                }
                // From the finger-down point, not from where a drag would pass
                // its touch slop: a quick stroke can leave the first dot before
                // the slop is crossed, and the pattern would lose it (Codex).
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var drawn = addDotsAlong(down.position, down.position, emptyList())
                    if (drawn.isEmpty()) currentOnDotsChange(drawn)
                    pointer = down.position
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            // The gesture was taken away: nothing was drawn.
                            pointer = null
                            currentOnDotsChange(emptyList())
                            break
                        }
                        if (!change.pressed) {
                            // The lift can land past the last move event, on
                            // the stroke's last dot (Codex).
                            drawn = addDotsAlong(pointer ?: change.position, change.position, drawn)
                            pointer = null
                            currentOnFinished(drawn)
                            break
                        }
                        // Consumed, so a scrolling dialog around the pad
                        // doesn't scroll while a pattern is drawn.
                        change.consume()
                        drawn = addDotsAlong(pointer ?: change.position, change.position, drawn)
                        pointer = change.position
                    }
                }
            }
    ) {
        val cellWidth = size.width / LockPattern.COLUMNS
        val cellHeight = size.height / LockPattern.ROWS
        val unit = minOf(cellWidth, cellHeight)
        val drawnDots = currentDots
        val stroke = unit * 0.08f
        drawnDots.zipWithNext().forEach { (from, to) ->
            drawLine(drawnColor, dotCenter(from, size), dotCenter(to, size), stroke, StrokeCap.Round)
        }
        val tip = pointer
        if (tip != null && drawnDots.isNotEmpty()) {
            drawLine(drawnColor, dotCenter(drawnDots.last(), size), tip, stroke, StrokeCap.Round)
        }
        for (dot in 0 until LockPattern.DOT_COUNT) {
            val center = dotCenter(dot, size)
            if (dot in drawnDots) {
                drawCircle(drawnColor.copy(alpha = 0.24f), radius = unit * 0.26f, center = center)
                drawCircle(drawnColor, radius = unit * 0.1f, center = center)
            } else {
                drawCircle(idleColor, radius = unit * 0.07f, center = center)
            }
        }
    }
}

private fun dotCenter(dot: Int, size: Size): Offset {
    val cellWidth = size.width / LockPattern.COLUMNS
    val cellHeight = size.height / LockPattern.ROWS
    return Offset(
        x = (dot % LockPattern.COLUMNS + 0.5f) * cellWidth,
        y = (dot / LockPattern.COLUMNS + 0.5f) * cellHeight
    )
}

/**
 * The dots within reach of the segment [from]..[to], ordered by how far along
 * it each one comes. A single point when the two are the same.
 */
internal fun dotsAlong(from: Offset, to: Offset, size: Size): List<Int> {
    val radius = minOf(size.width / LockPattern.COLUMNS, size.height / LockPattern.ROWS) * 0.32f
    val segment = to - from
    val lengthSquared = segment.x * segment.x + segment.y * segment.y
    return (0 until LockPattern.DOT_COUNT).mapNotNull { dot ->
        val center = dotCenter(dot, size)
        val t = if (lengthSquared == 0f) {
            0f
        } else {
            (((center.x - from.x) * segment.x + (center.y - from.y) * segment.y) / lengthSquared).coerceIn(0f, 1f)
        }
        val closest = Offset(from.x + segment.x * t, from.y + segment.y * t)
        if ((center - closest).getDistance() <= radius) dot to t else null
    }.sortedBy { it.second }.map { it.first }
}
