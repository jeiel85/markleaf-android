package com.markleaf.notes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.font.SystemFaces
import com.markleaf.notes.data.settings.SnippetButton

/**
 * The row above the keyboard. It started as the formatting controls and now
 * also carries undo/redo (#360): those belong beside the caret rather than in
 * the top bar, which has no room left, and putting them here means one strip
 * rather than two competing for the space above the keyboard.
 *
 * [showFormattingEntry] is what "Show formatting button" turns off (#331). With
 * it off and nothing selected the `Aa` handle goes. An editor that autosaves
 * has to keep a way back reachable, so undo stays — but when it would be the
 * only thing on the row (no `Aa`, no snippets), a 48dp strip for two buttons
 * costs two lines of a small phone's note. Then undo and redo move to the top
 * bar, in the outline and information slots, and [showUndo] is false (#542).
 *
 * [snippets] are the user's own insert buttons after `Aa` (#436). They show
 * only while nothing is selected — a selection swaps the row for the selection
 * actions — and the caller passes none while something else owns the row.
 *
 * [showMoveLine] puts move-up and move-down beside undo, opted into in the
 * settings (#588). Unlike the snippets they stay when text is selected, since
 * moving several lines at once is done by selecting them, and they sit in the
 * same place on both rows so a run of taps doesn't chase them.
 *
 * [showPreview] puts a Preview button right after `Aa`, opted into in the
 * settings for people who switch to the preview while typing and find the top
 * bar a long reach (#614). It rides on the entry row only: with text selected
 * the row is for acting on the selection.
 */
internal data class EditorFormattingUiState(
    val selectionActive: Boolean = false,
    val expanded: Boolean = false,
    val enabled: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showFormattingEntry: Boolean = true,
    val snippets: List<SnippetButton> = emptyList(),
    val showUndo: Boolean = true,
    val showMoveLine: Boolean = false,
    val canMoveLineUp: Boolean = false,
    val canMoveLineDown: Boolean = false,
    val showPreview: Boolean = false,
    // Whether a recorder app takes the hand-off (#619); without one the row is left out.
    val canRecordAudio: Boolean = false,
    // Panel actions the user put on the entry row, in order (#624). Like the
    // snippets they ride on the entry row only.
    val rowActions: List<EditorFormattingAction> = emptyList(),
    // What the date row inserts in the user's Date format, shown beside it as
    // the `/` menu shows it (#667).
    val dateExample: String = "yyyy-MM-dd"
)

private data class FormattingItem(
    val action: EditorFormattingAction,
    val label: String,
    val icon: ImageVector,
    // The Markdown the row writes, drawn at its end like the `/` menu's (#667).
    val syntax: String
)

private data class FormattingGroup(
    val label: String,
    val items: List<FormattingItem>
)

/**
 * The same two shapes before their labels are resolved.
 *
 * Splitting the panel's contents out of composition is what lets
 * [EditorFormattingParityTest] read the list of actions the panel offers and
 * compare it against the slash menu. Kept private; [formattingPanelActions] is
 * the part the test needs.
 */
private data class FormattingItemSpec(
    val action: EditorFormattingAction,
    val labelRes: Int,
    val icon: ImageVector
)

private data class FormattingGroupSpec(
    val labelRes: Int,
    val items: List<FormattingItemSpec>
)

@Composable
internal fun EditorFormattingControls(
    state: EditorFormattingUiState,
    onExpandedChange: (Boolean) -> Unit,
    onAction: (EditorFormattingAction) -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSnippet: (SnippetButton) -> Unit = {},
    onMoveLine: (up: Boolean) -> Unit = {},
    onPreview: () -> Unit = {},
    // Around the row only, not the `Aa` panel above it: the row is drawn in
    // the app theme's colours over a coloured note (#678), so this is where the
    // caller paints the strip behind it.
    rowModifier: Modifier = Modifier
) {
    val triggerFocusRequester = remember { FocusRequester() }
    val firstActionFocusRequester = remember { FocusRequester() }
    var openedFromKeyboard by remember { mutableStateOf(false) }
    // Whichever control owns [triggerFocusRequester] this frame. With the
    // formatting entry hidden and nothing selected the row is undo-only, so
    // there is no trigger to hand focus back to.
    val hasFocusTrigger = state.selectionActive || state.showFormattingEntry

    LaunchedEffect(state.expanded, hasFocusTrigger) {
        if (!hasFocusTrigger) {
            openedFromKeyboard = false
            return@LaunchedEffect
        }
        if (state.expanded && openedFromKeyboard) {
            withFrameNanos { }
            firstActionFocusRequester.requestFocus()
        } else if (!state.expanded && openedFromKeyboard) {
            triggerFocusRequester.requestFocus()
            openedFromKeyboard = false
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availableWidth = maxWidth
        Column(modifier = Modifier.fillMaxWidth()) {
            if (state.expanded) {
                FormattingPanel(
                    groups = formattingGroups(state.canRecordAudio, state.dateExample),
                    onAction = { action ->
                        onExpandedChange(false)
                        onAction(action)
                    },
                    onDismiss = { onExpandedChange(false) },
                    firstActionFocusRequester = firstActionFocusRequester,
                    modifier = if (availableWidth >= 600.dp) {
                        Modifier.widthIn(max = 360.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
            }

            // The row is the app's toolbar, not part of the note: it keeps the
            // app theme's colours over a note's own background colour (#678).
            // The `Aa` panel above stays in the note's colours, as before.
            // The content colour too, under a note colour only: the Scaffold
            // provided the note's, and the row's icon buttons tint with it by
            // default (Codex on #719). Elsewhere it stays what it was.
            val appContentColor = LocalAppColorScheme.current?.onBackground ?: LocalContentColor.current
            AppColorTheme { CompositionLocalProvider(LocalContentColor provides appContentColor) {
            Box(modifier = rowModifier.fillMaxWidth()) {
            if (state.selectionActive) {
                SelectionFormattingActions(
                    // Undo and redo take two of the slots a 360dp phone has,
                    // and the move buttons two more when they are on (#588),
                    // so the shortcuts give way before "More options" can be
                    // pushed off the edge: it holds every one of them.
                    shortcuts = selectionShortcutCount(
                        availableWidth = availableWidth,
                        showUndo = state.showUndo,
                        showMoveLine = state.showMoveLine
                    ),
                    expanded = state.expanded,
                    enabled = state.enabled,
                    triggerFocusRequester = triggerFocusRequester,
                    onKeyboardOpen = {
                        openedFromKeyboard = true
                        onExpandedChange(true)
                    },
                    onExpandedChange = onExpandedChange,
                    onAction = { action ->
                        if (state.expanded) onExpandedChange(false)
                        onAction(action)
                    },
                    undoActions = {
                        UndoActions(state = state, onUndo = onUndo, onRedo = onRedo)
                        MoveLineActions(state = state, onMoveLine = onMoveLine)
                    }
                )
            } else {
                FormattingEntryRow(
                    state = state,
                    backgroundColor = backgroundColor,
                    triggerFocusRequester = triggerFocusRequester,
                    onKeyboardOpen = {
                        openedFromKeyboard = true
                        onExpandedChange(true)
                    },
                    onExpandedChange = onExpandedChange,
                    onSnippet = { snippet ->
                        if (state.expanded) onExpandedChange(false)
                        onSnippet(snippet)
                    },
                    onPreview = {
                        if (state.expanded) onExpandedChange(false)
                        onPreview()
                    },
                    onAction = { action ->
                        if (state.expanded) onExpandedChange(false)
                        onAction(action)
                    },
                    undoActions = {
                        UndoActions(state = state, onUndo = onUndo, onRedo = onRedo)
                        MoveLineActions(state = state, onMoveLine = onMoveLine)
                    }
                )
            }
            } } }
        }
    }
}

@Composable
private fun FormattingEntryRow(
    state: EditorFormattingUiState,
    backgroundColor: Color,
    triggerFocusRequester: FocusRequester,
    onKeyboardOpen: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onSnippet: (SnippetButton) -> Unit,
    onPreview: () -> Unit,
    onAction: (EditorFormattingAction) -> Unit,
    undoActions: @Composable () -> Unit
) {
    val label = stringResource(R.string.formatting)
    val stateLabel = stringResource(if (state.expanded) R.string.expanded else R.string.collapsed)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        undoActions()
        if (state.showFormattingEntry) {
            FormattingTooltip(label = label) {
                Surface(
                    color = if (state.expanded) MaterialTheme.colorScheme.secondaryContainer else backgroundColor,
                    contentColor = if (state.expanded) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    IconButton(
                        onClick = { onExpandedChange(!state.expanded) },
                        enabled = state.enabled,
                        modifier = Modifier
                            .size(48.dp)
                            .focusRequester(triggerFocusRequester)
                            .openPanelFromKeyboard(state.enabled, onKeyboardOpen)
                            .semantics {
                                contentDescription = label
                                stateDescription = stateLabel
                            }
                            .focusable(state.enabled)
                    ) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        if (state.showPreview) {
            UndoActionButton(
                icon = Icons.Filled.Visibility,
                labelRes = R.string.preview,
                enabled = state.enabled,
                onClick = onPreview
            )
        }
        val rowActions = state.rowActions.filter {
            state.canRecordAudio || it != EditorFormattingAction.RECORD_AUDIO
        }
        if (state.snippets.isNotEmpty() || rowActions.isNotEmpty()) {
            // The snippets scroll among themselves so undo, redo and `Aa` stay
            // put however many there are — the same reason undo disables
            // rather than disappears. The user's own formatting buttons (#624)
            // come first and scroll with them.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowActions.forEach { action ->
                    val spec = formattingItemSpec(action) ?: return@forEach
                    UndoActionButton(
                        icon = spec.icon,
                        labelRes = spec.labelRes,
                        enabled = state.enabled,
                        onClick = { onAction(action) }
                    )
                }
                state.snippets.forEach { snippet ->
                    SnippetRowButton(
                        snippet = snippet,
                        enabled = state.enabled,
                        onClick = { onSnippet(snippet) }
                    )
                }
            }
        }
    }
}

/**
 * One of the user's snippet buttons (#436). The label is whatever they chose,
 * often punctuation like `[[`, so TalkBack and the tooltip say what it inserts
 * instead.
 */
@Composable
private fun SnippetRowButton(
    snippet: SnippetButton,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val description = stringResource(R.string.snippet_button_insert, snippet.preview)
    FormattingTooltip(label = snippet.preview) {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .semantics { contentDescription = description },
            contentPadding = PaddingValues(horizontal = 10.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(
                text = snippet.displayLabel,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
        }
    }
}

/**
 * Undo and redo, at the left edge of the row. Both stay mounted and simply
 * disable when there is nothing to step to, so their position never shifts the
 * controls beside them — a button that moves under the thumb between taps is
 * worse than one that is greyed out.
 */
@Composable
private fun UndoActions(
    state: EditorFormattingUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    if (!state.showUndo) return
    UndoActionButton(
        icon = Icons.AutoMirrored.Filled.Undo,
        labelRes = R.string.undo,
        enabled = state.enabled && state.canUndo,
        onClick = onUndo
    )
    UndoActionButton(
        icon = Icons.AutoMirrored.Filled.Redo,
        labelRes = R.string.redo,
        enabled = state.enabled && state.canRedo,
        onClick = onRedo
    )
}

/**
 * How many of bold, italic and link (in that order) fit on the selection row
 * beside the buttons that always stay: "More options", plus undo/redo and the
 * move buttons when they are on. Each button is 48dp.
 *
 * With the move buttons on, a 360dp phone's row (about 320dp inside the
 * editor's padding) has six slots for seven buttons, and "More options" went
 * off the edge, taking every other formatting action with it (Codex on #590).
 * The shortcuts are also in the panel, so they are the ones to give way.
 */
internal fun selectionShortcutCount(availableWidth: Dp, showUndo: Boolean, showMoveLine: Boolean): Int {
    val slots = (availableWidth / 48.dp).toInt()
    val fixed = 1 + (if (showUndo) 2 else 0) + (if (showMoveLine) 2 else 0)
    return (slots - fixed).coerceIn(0, 3)
}

/**
 * Move up and move down (#588), right after undo and redo. Like those, both
 * stay mounted and disable at the top or bottom of the note rather than
 * vanishing, so the button under the thumb doesn't change between taps.
 */
@Composable
private fun MoveLineActions(
    state: EditorFormattingUiState,
    onMoveLine: (up: Boolean) -> Unit
) {
    if (!state.showMoveLine) return
    UndoActionButton(
        icon = Icons.Filled.ArrowUpward,
        labelRes = R.string.move_line_up,
        enabled = state.enabled && state.canMoveLineUp,
        onClick = { onMoveLine(true) }
    )
    UndoActionButton(
        icon = Icons.Filled.ArrowDownward,
        labelRes = R.string.move_line_down,
        enabled = state.enabled && state.canMoveLineDown,
        onClick = { onMoveLine(false) }
    )
}

@Composable
private fun UndoActionButton(
    icon: ImageVector,
    labelRes: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val label = stringResource(labelRes)
    FormattingTooltip(label = label) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = label }
        ) {
            Icon(icon, contentDescription = null)
        }
    }
}

@Composable
private fun SelectionFormattingActions(
    shortcuts: Int,
    expanded: Boolean,
    enabled: Boolean,
    triggerFocusRequester: FocusRequester,
    onKeyboardOpen: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onAction: (EditorFormattingAction) -> Unit,
    undoActions: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        undoActions()
        if (shortcuts >= 1) {
            ContextAction(EditorFormattingAction.BOLD, Icons.Default.FormatBold, R.string.bold, enabled, onAction)
        }
        if (shortcuts >= 2) {
            ContextAction(EditorFormattingAction.ITALIC, Icons.Default.FormatItalic, R.string.italic, enabled, onAction)
        }
        if (shortcuts >= 3) {
            ContextAction(EditorFormattingAction.LINK, Icons.Default.Link, R.string.markdown_link, enabled, onAction)
        }
        val moreLabel = stringResource(R.string.more_options)
        val moreStateLabel = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
        FormattingTooltip(label = moreLabel) {
            IconButton(
                onClick = { onExpandedChange(!expanded) },
                enabled = enabled,
                modifier = Modifier
                    .size(48.dp)
                    .focusRequester(triggerFocusRequester)
                    .openPanelFromKeyboard(enabled, onKeyboardOpen)
                    .semantics {
                        contentDescription = moreLabel
                        stateDescription = moreStateLabel
                    }
                    .focusable(enabled)
            ) {
                Icon(Icons.Default.MoreHoriz, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ContextAction(
    action: EditorFormattingAction,
    icon: ImageVector,
    labelRes: Int,
    enabled: Boolean,
    onAction: (EditorFormattingAction) -> Unit
) {
    val label = stringResource(labelRes)
    FormattingTooltip(label = label) {
        IconButton(
            onClick = { onAction(action) },
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = label }
        ) {
            Icon(icon, contentDescription = null)
        }
    }
}

@Composable
private fun FormattingPanel(
    groups: List<FormattingGroup>,
    onAction: (EditorFormattingAction) -> Unit,
    onDismiss: () -> Unit,
    firstActionFocusRequester: FocusRequester,
    modifier: Modifier
) {
    val actionCount = groups.sumOf { it.items.size }
    val actionFocusRequesters = remember(actionCount, firstActionFocusRequester) {
        List(actionCount) { index ->
            if (index == 0) firstActionFocusRequester else FocusRequester()
        }
    }
    var focusedIndex by remember { mutableStateOf(0) }

    Surface(
        modifier = modifier
            .padding(bottom = 4.dp)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                if (event.key == Key.Escape) {
                    onDismiss()
                    return@onPreviewKeyEvent true
                }
                val focusDelta = when (event.key) {
                    Key.Tab -> if (event.isShiftPressed) -1 else 1
                    Key.DirectionDown, Key.DirectionRight -> 1
                    Key.DirectionUp, Key.DirectionLeft -> -1
                    else -> null
                }
                if (focusDelta != null) {
                    focusedIndex = (focusedIndex + focusDelta + actionCount) % actionCount
                    actionFocusRequesters[focusedIndex].requestFocus()
                    return@onPreviewKeyEvent true
                }
                val shortcut = event.toFormattingAction()
                if (shortcut == null) false else {
                    onAction(shortcut)
                    true
                }
            },
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.small,
        tonalElevation = 1.dp
    ) {
        // The close button sits over the first group's heading, whose right
        // side is empty, so it costs the list no height and doesn't scroll
        // away (#625). Tapping the note or `Aa` again also closes the panel.
        Box {
            Column(
                modifier = Modifier
                    .heightIn(max = 268.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                var actionIndex = 0
                groups.forEach { group ->
                    Text(
                        text = group.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .semantics { heading() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    group.items.forEach { item ->
                        val currentIndex = actionIndex
                        FormattingActionRow(
                            item = item,
                            onClick = { onAction(item.action) },
                            onFocused = { focusedIndex = currentIndex },
                            modifier = Modifier.focusRequester(actionFocusRequesters[currentIndex])
                        )
                        actionIndex++
                    }
                }
            }
            val closeLabel = stringResource(R.string.close)
            Box(Modifier.align(Alignment.TopEnd)) {
                FormattingTooltip(label = closeLabel) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = closeLabel }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FormattingActionRow(
    item: FormattingItem,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusedBackground = if (isFocused) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = if (isFocused) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(focusedBackground, MaterialTheme.shapes.extraSmall)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) onFocused()
            }
            .onPreviewKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Enter || event.key == Key.Spacebar)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            item.icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = contentColor
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        // Capped and kept to one line: the date row's example follows the
        // user's Date format, and a long one at a large font would otherwise
        // take the whole row and leave its label no width (Codex on #686).
        Text(
            text = styledFormattingSyntax(item.syntax, formattingSampleStyle(item.action)),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SystemFaces.monospace),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = FORMATTING_SYNTAX_MAX_WIDTH)
        )
    }
}

/**
 * What the panel offers, in the order it is drawn.
 *
 * Every construct the `/` menu can insert has to appear here too. Tables and
 * callouts were slash-only until #390 and that cost a user the feature; the
 * same was still true of wikilinks and the date until #424 reported it from the
 * other end — someone searched this panel for a way to link a note, did not
 * find one, and asked for a feature the app already had. The rule is now a
 * gate: see [QuickInsertCommand.panelEquivalent] and the parity test.
 */
private val formattingPanelSpec: List<FormattingGroupSpec> = listOf(
    FormattingGroupSpec(
        R.string.formatting_inline,
        listOf(
            FormattingItemSpec(EditorFormattingAction.BOLD, R.string.bold, Icons.Default.FormatBold),
            FormattingItemSpec(EditorFormattingAction.ITALIC, R.string.italic, Icons.Default.FormatItalic),
            FormattingItemSpec(
                EditorFormattingAction.STRIKETHROUGH,
                R.string.strikethrough,
                Icons.Default.FormatStrikethrough
            ),
            FormattingItemSpec(EditorFormattingAction.HIGHLIGHT, R.string.highlight, Icons.Default.Highlight),
            FormattingItemSpec(EditorFormattingAction.INLINE_CODE, R.string.inline_code, Icons.Default.Code),
            FormattingItemSpec(EditorFormattingAction.LINK, R.string.markdown_link, Icons.Default.Link),
            // Reuse the quick-insert labels, as #390 established for tables and
            // callouts: one construct must not have two names depending on
            // which door you came through.
            FormattingItemSpec(EditorFormattingAction.WIKILINK, R.string.quick_insert_wikilink, Icons.Default.AddLink),
            FormattingItemSpec(EditorFormattingAction.DATE, R.string.quick_insert_date, Icons.Default.CalendarToday),
            FormattingItemSpec(EditorFormattingAction.PICK_DATE, R.string.quick_insert_pick_date, Icons.Default.EditCalendar)
        )
    ),
    FormattingGroupSpec(
        R.string.formatting_structure,
        listOf(
            FormattingItemSpec(EditorFormattingAction.HEADING, R.string.heading, Icons.Default.Title),
            FormattingItemSpec(
                EditorFormattingAction.BULLET_LIST,
                R.string.bullet_list,
                Icons.AutoMirrored.Filled.FormatListBulleted
            ),
            FormattingItemSpec(
                EditorFormattingAction.ORDERED_LIST,
                R.string.ordered_list,
                Icons.Default.FormatListNumbered
            ),
            FormattingItemSpec(EditorFormattingAction.CHECKLIST, R.string.checkbox, Icons.Default.CheckBox),
            FormattingItemSpec(EditorFormattingAction.QUOTE, R.string.blockquote, Icons.Default.FormatQuote)
        )
    ),
    FormattingGroupSpec(
        R.string.formatting_block_media,
        listOf(
            FormattingItemSpec(EditorFormattingAction.CODE_BLOCK, R.string.code_block, Icons.Default.DataObject),
            FormattingItemSpec(EditorFormattingAction.TABLE, R.string.quick_insert_table, Icons.Default.TableChart),
            FormattingItemSpec(EditorFormattingAction.CALLOUT, R.string.quick_insert_callout, Icons.Default.Info),
            FormattingItemSpec(EditorFormattingAction.DIVIDER, R.string.horizontal_rule, Icons.Default.HorizontalRule),
            FormattingItemSpec(EditorFormattingAction.IMAGE, R.string.insert_image, Icons.Default.Image),
            FormattingItemSpec(EditorFormattingAction.ATTACH_FILE, R.string.attach_file, Icons.Default.AttachFile),
            FormattingItemSpec(EditorFormattingAction.RECORD_AUDIO, R.string.record_audio, Icons.Default.Mic)
        )
    )
)

/** An action's label and icon as the panel draws them, or null for one it doesn't offer. */
private fun formattingItemSpec(action: EditorFormattingAction): FormattingItemSpec? =
    formattingPanelSpec.firstNotNullOfOrNull { group -> group.items.firstOrNull { it.action == action } }

/** The label for [action], for the settings list of row buttons (#624). */
internal fun formattingActionLabelRes(action: EditorFormattingAction): Int? = formattingItemSpec(action)?.labelRes

/** The icon for [action], for the settings list of row buttons (#624). */
internal fun formattingActionIcon(action: EditorFormattingAction): ImageVector? = formattingItemSpec(action)?.icon

/** Every action the panel can reach, for the parity gate. */
internal val formattingPanelActions: List<EditorFormattingAction>
    get() = formattingPanelSpec.flatMap { group -> group.items.map { it.action } }

/** The widest the syntax at the end of a panel row gets, so its label always keeps room (#686). */
private val FORMATTING_SYNTAX_MAX_WIDTH = 144.dp

/**
 * The word an inline row shows between its marks (#709), drawn with the effect
 * the marks give it (see [formattingSampleStyle]): `~~Aa~~` with "Aa" struck
 * through. Letters rather than a word so it reads the same in every language,
 * and it echoes the panel's "Aa" button.
 */
internal const val FORMATTING_INLINE_SAMPLE = "Aa"

/**
 * The Markdown [action] writes, in the `/` menu's short form (#667). The rows
 * that also have a `/` command use exactly what the menu shows beside it (see
 * `quickInsertDisplayItems`); the inline ones wrap a selection, so they show
 * the pair of marks they put around [FORMATTING_INLINE_SAMPLE] (#709).
 */
internal fun formattingActionSyntax(action: EditorFormattingAction, dateExample: String): String = when (action) {
    EditorFormattingAction.BOLD -> "**$FORMATTING_INLINE_SAMPLE**"
    EditorFormattingAction.ITALIC -> "*$FORMATTING_INLINE_SAMPLE*"
    EditorFormattingAction.STRIKETHROUGH -> "~~$FORMATTING_INLINE_SAMPLE~~"
    EditorFormattingAction.HIGHLIGHT -> "==$FORMATTING_INLINE_SAMPLE=="
    EditorFormattingAction.INLINE_CODE -> "`$FORMATTING_INLINE_SAMPLE`"
    EditorFormattingAction.LINK -> "[]()"
    EditorFormattingAction.WIKILINK -> "[[ ]]"
    EditorFormattingAction.HEADING -> "#"
    EditorFormattingAction.BULLET_LIST -> "-"
    EditorFormattingAction.ORDERED_LIST -> "1."
    EditorFormattingAction.CHECKLIST -> "- [ ]"
    EditorFormattingAction.QUOTE -> ">"
    EditorFormattingAction.CODE_BLOCK -> "```"
    EditorFormattingAction.TABLE -> "| |"
    EditorFormattingAction.CALLOUT -> "> [!NOTE]"
    EditorFormattingAction.DIVIDER -> "---"
    EditorFormattingAction.IMAGE -> "![]()"
    EditorFormattingAction.ATTACH_FILE -> "[]()"
    EditorFormattingAction.RECORD_AUDIO -> "🎙"
    EditorFormattingAction.DATE -> dateExample
    EditorFormattingAction.PICK_DATE -> "…"
}

/**
 * What an inline row's sample looks like once its marks apply (#709), as the
 * editor draws it: bold, italic, struck through, on the highlight band, or on
 * the inline-code tint. Null for the rows that are not an inline wrap.
 */
@Composable
private fun formattingSampleStyle(action: EditorFormattingAction): SpanStyle? = when (action) {
    EditorFormattingAction.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
    EditorFormattingAction.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
    EditorFormattingAction.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
    EditorFormattingAction.HIGHLIGHT -> SpanStyle(background = MaterialTheme.colorScheme.tertiaryContainer)
    EditorFormattingAction.INLINE_CODE ->
        SpanStyle(background = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
    else -> null
}

/** [syntax] with [sampleStyle] on its [FORMATTING_INLINE_SAMPLE], or plain when either is missing. */
internal fun styledFormattingSyntax(syntax: String, sampleStyle: SpanStyle?): AnnotatedString {
    val start = syntax.indexOf(FORMATTING_INLINE_SAMPLE)
    if (sampleStyle == null || start < 0) return AnnotatedString(syntax)
    return buildAnnotatedString {
        append(syntax)
        addStyle(sampleStyle, start, start + FORMATTING_INLINE_SAMPLE.length)
    }
}

@Composable
private fun formattingGroups(canRecordAudio: Boolean, dateExample: String): List<FormattingGroup> =
    formattingPanelSpec.map { group ->
        FormattingGroup(
            label = stringResource(group.labelRes),
            items = group.items.filter { canRecordAudio || it.action != EditorFormattingAction.RECORD_AUDIO }.map { item ->
                FormattingItem(
                    action = item.action,
                    label = stringResource(item.labelRes),
                    icon = item.icon,
                    syntax = formattingActionSyntax(item.action, dateExample)
                )
            }
        )
    }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun FormattingTooltip(label: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content
    )
}

private fun Modifier.openPanelFromKeyboard(enabled: Boolean, onOpen: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (
            enabled &&
            event.type == KeyEventType.KeyDown &&
            (event.key == Key.Enter || event.key == Key.Spacebar)
        ) {
            onOpen()
            true
        } else {
            false
        }
    }
