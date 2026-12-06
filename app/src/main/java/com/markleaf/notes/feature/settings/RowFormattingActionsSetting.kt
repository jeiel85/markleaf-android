package com.markleaf.notes.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.markleaf.notes.R
import com.markleaf.notes.feature.editor.EditorFormattingAction
import com.markleaf.notes.feature.editor.formattingActionIcon
import com.markleaf.notes.feature.editor.formattingActionLabelRes
import com.markleaf.notes.feature.editor.formattingPanelActions

/**
 * Settings → Markdown → Formatting buttons on the row (#624).
 *
 * Input: the chosen actions by name, in row order. Output: [onChange] with the
 * whole new list after any add, move or removal.
 *
 * The choices are the formatting panel's own actions, with its labels and
 * icons, so a button means the same thing on the row as in the panel. Names
 * this version doesn't know (a newer version's action, say) aren't listed and
 * are kept as they are, after the known ones.
 *
 * A button moves with its arrows or by a long press and a drag (#671). The
 * arrows stay: they are what TalkBack and switch access can reach.
 */
@Composable
internal fun RowFormattingActionsSetting(
    actions: List<String>,
    onChange: (List<String>) -> Unit,
    titleModifier: Modifier = Modifier
) {
    var adding by remember { mutableStateOf(false) }
    val known = actions.mapNotNull { name -> formattingPanelActions.firstOrNull { it.name == name } }
    val unknown = actions.filter { name -> formattingPanelActions.none { it.name == name } }
    val change: (List<EditorFormattingAction>) -> Unit = { list -> onChange(list.map { it.name } + unknown) }

    // The order while a drag is under way, and after a drop until the saved
    // list comes back — the store writes asynchronously, and dropping the
    // local order at once would flick the row back to its old place for a frame.
    var dragOrder by remember { mutableStateOf<List<EditorFormattingAction>?>(null) }
    var dragged by remember { mutableStateOf<EditorFormattingAction?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeights = remember { mutableMapOf<String, Int>() }
    val currentKnown by rememberUpdatedState(known)
    val currentChange by rememberUpdatedState(change)
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(known) { if (dragged == null) dragOrder = null }
    val shown = dragOrder ?: known

    Text(
        text = stringResource(R.string.row_formatting_actions_label),
        modifier = titleModifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.row_formatting_actions_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(4.dp))
    shown.forEachIndexed { index, action ->
        val labelRes = formattingActionLabelRes(action) ?: return@forEachIndexed
        val label = stringResource(labelRes)
        val isDragged = dragged == action
        key(action.name) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Measured with its padding: a row that moves one place moves
                    // by exactly its neighbour's height.
                    .onSizeChanged { rowHeights[action.name] = it.height }
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragged) dragOffset else 0f }
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (isDragged) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                    )
                    .pointerInput(action) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragOrder = currentKnown
                                dragged = action
                                dragOffset = 0f
                            },
                            onDrag = { pointer, amount ->
                                pointer.consume()
                                dragOffset += amount.y
                                // Past half of a neighbour's height, the two trade
                                // places. A fast move can cross several rows in one
                                // event, so keep trading until the rest of the
                                // offset is short of the next neighbour — otherwise
                                // a drop right after would save fewer moves than
                                // the row showed.
                                while (true) {
                                    val order = dragOrder ?: break
                                    val at = order.indexOf(action)
                                    if (dragOffset > 0f && at < order.lastIndex) {
                                        val next = rowHeights[order[at + 1].name]?.takeIf { it > 0 } ?: break
                                        if (dragOffset <= next / 2f) break
                                        dragOrder = order.swapped(at, at + 1)
                                        dragOffset -= next
                                    } else if (dragOffset < 0f && at > 0) {
                                        val previous = rowHeights[order[at - 1].name]?.takeIf { it > 0 } ?: break
                                        if (-dragOffset <= previous / 2f) break
                                        dragOrder = order.swapped(at, at - 1)
                                        dragOffset += previous
                                    } else {
                                        break
                                    }
                                }
                            },
                            onDragEnd = {
                                val order = dragOrder
                                dragged = null
                                dragOffset = 0f
                                if (order == null || order == currentKnown) {
                                    dragOrder = null
                                } else {
                                    currentChange(order)
                                }
                            },
                            onDragCancel = {
                                dragged = null
                                dragOffset = 0f
                                dragOrder = null
                            }
                        )
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                formattingActionIcon(action)?.let { icon ->
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                IconButton(onClick = { change(shown.swapped(index, index - 1)) }, enabled = index > 0) {
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.row_formatting_actions_move_up, label)
                    )
                }
                IconButton(onClick = { change(shown.swapped(index, index + 1)) }, enabled = index < shown.lastIndex) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.row_formatting_actions_move_down, label)
                    )
                }
                IconButton(onClick = { change(shown.filterIndexed { i, _ -> i != index }) }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.row_formatting_actions_remove, label)
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    val available = formattingPanelActions.filter { it !in known }
    OutlinedButton(onClick = { adding = true }, enabled = available.isNotEmpty()) {
        Text(stringResource(R.string.row_formatting_actions_add))
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.row_formatting_actions_add)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    available.forEach { action ->
                        val labelRes = formattingActionLabelRes(action) ?: return@forEach
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    adding = false
                                    change(known + action)
                                }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            formattingActionIcon(action)?.let { icon ->
                                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { adding = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun <T> List<T>.swapped(from: Int, to: Int): List<T> =
    toMutableList().also { list ->
        val moved = list[from]
        list[from] = list[to]
        list[to] = moved
    }
