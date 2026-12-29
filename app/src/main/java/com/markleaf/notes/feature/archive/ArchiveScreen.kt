package com.markleaf.notes.feature.archive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.markleaf.notes.R
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.data.settings.NotesSortMode
import com.markleaf.notes.feature.notes.NotesGridCells
import com.markleaf.notes.ui.component.GridTileText
import com.markleaf.notes.feature.notes.sortArchivedNotes
import com.markleaf.notes.ui.component.NotesSortMenuButton
import com.markleaf.notes.ui.component.SelectionMark
import com.markleaf.notes.ui.component.SelectionTopAppBar
import com.markleaf.notes.ui.component.rememberNoteSelection
import com.markleaf.notes.ui.component.formatUpdatedTime
import com.markleaf.notes.ui.component.EmptyState
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.viewmodel.ArchiveViewModel
import com.markleaf.notes.navigation.NoteSource
import com.markleaf.notes.navigation.noteSharedBounds
import com.markleaf.notes.ui.component.pressScale
import com.markleaf.notes.ui.component.IconTooltip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit = {},
    onNoteClick: (String) -> Unit = {},
    // The archive's own sort, kept in settings apart from the notes list's
    // (#592). Passed in rather than read here so the host owns the setting.
    sortMode: NotesSortMode = NotesSortMode.UPDATED_DESC,
    onSortModeChange: (NotesSortMode) -> Unit = {},
    // The notes list's layout setting, so the archive looks like the list its
    // notes came from (#787), as the trash and Locked notes do (#713, #644).
    layout: NotesLayout = NotesLayout.LIST
) {
    val notesState = remember { mutableStateOf<List<Note>>(emptyList()) }
    LaunchedEffect(Unit) {
        viewModel.archivedNotes.collect { notesState.value = it }
    }
    val notes = remember(notesState.value, sortMode) {
        sortArchivedNotes(notesState.value, sortMode)
    }
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    // A new order starts at the top. Rows are keyed by note id, so left alone
    // the list would keep whichever note was at the top and follow it to its
    // new place — sorting A to Z from the top would land at the bottom. Saved,
    // so coming back from a note is not a change and keeps the scroll.
    var scrolledForSort by rememberSaveable { mutableStateOf(sortMode) }
    LaunchedEffect(sortMode) {
        if (sortMode == scrolledForSort) return@LaunchedEffect
        scrolledForSort = sortMode
        // Apart, because a layout that is not on screen waits for its first
        // layout before it scrolls: in sequence, the unshown list would hold
        // the grid's reset back (as in the notes list, #555 review).
        launch { listState.scrollToItem(0) }
        launch { gridState.scrollToItem(0) }
    }

    // Several archived notes at once (#596), as in the notes list.
    val selection = rememberNoteSelection()
    LaunchedEffect(notes) {
        if (notes.isNotEmpty()) selection.retain(notes.mapTo(HashSet()) { it.id })
    }
    val picked = remember(notes, selection.ids) { selection.of(notes) }
    BackHandler(enabled = selection.active) { selection.clear() }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.undo)

    // The row's menu and the selection bar both end here, so both offer Undo.
    fun trashNotes(noteIds: List<String>) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.moveToTrashWithUndo(noteIds)
    }
    // Held by the view model so it survives leaving the screen, as in the
    // notes list (#262).
    val pendingTrashUndo by viewModel.trashUndo.move.collectAsState()
    LaunchedEffect(pendingTrashUndo) {
        val move = pendingTrashUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = context.resources.getQuantityString(
                R.plurals.notes_moved_to_trash, move.noteIds.size, move.noteIds.size
            ),
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )
        viewModel.settleTrashUndo(move, undo = result == SnackbarResult.ActionPerformed)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selection.active) {
                val pickedIds = picked.map { it.id }
                SelectionTopAppBar(
                    count = picked.size,
                    onClose = { selection.clear() },
                    actions = {
                        IconTooltip(stringResource(R.string.select_all)) {
                            IconButton(
                                enabled = picked.size < notes.size,
                                onClick = { selection.selectAll(notes.map { it.id }) }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.select_all))
                            }
                        }
                        IconTooltip(stringResource(R.string.unarchive)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.unarchive(pickedIds)
                                    selection.clear()
                                }
                            ) {
                                Icon(Icons.Default.Unarchive, contentDescription = stringResource(R.string.unarchive))
                            }
                        }
                        IconTooltip(stringResource(R.string.move_to_trash)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = {
                                    trashNotes(pickedIds)
                                    selection.clear()
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.move_to_trash))
                            }
                        }
                    }
                )
            } else TopAppBar(
                title = { Text(stringResource(R.string.archive)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    NotesSortMenuButton(
                        sortMode = sortMode,
                        onSortModeChange = onSortModeChange
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = MaterialTheme.colorScheme.background
        ) {
            if (notes.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Archive,
                    title = stringResource(R.string.archive_empty),
                    hint = stringResource(R.string.archive_empty_hint)
                )
            } else {
                val noteItem: @Composable (Note, Boolean) -> Unit = { note, tile ->
                    ArchiveRow(
                        note = note,
                        tile = tile,
                        checked = if (selection.active) note.id in selection.ids else null,
                        onToggle = { selection.toggle(note.id) },
                        onSelect = { selection.start(note.id) },
                        onClick = { onNoteClick(note.id) },
                        onUnarchive = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.unarchive(note.id)
                        },
                        onMoveToTrash = { trashNotes(listOf(note.id)) },
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
                when (layout) {
                    NotesLayout.LIST -> LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
                        items(notes, key = { it.id }) { note -> noteItem(note, false) }
                    }
                    // The same adaptive columns and spacing as the Notes list grid.
                    NotesLayout.GRID -> LazyVerticalGrid(
                        state = gridState,
                        columns = NotesGridCells,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gridItems(notes, key = { it.id }) { note -> noteItem(note, true) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArchiveRow(
    note: Note,
    // A grid tile (#787) rather than a full-width row: a filled card like the
    // Notes list's grid, with room for a second title line and more excerpt.
    tile: Boolean,
    // Null outside a selection; otherwise whether this note is picked (#596).
    checked: Boolean?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onClick: () -> Unit,
    onUnarchive: () -> Unit,
    onMoveToTrash: () -> Unit,
    onLongPress: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    // A tile has a fill of its own that the opening note has to start as.
    val source = if (tile) NoteSource.ARCHIVE_TILE else NoteSource.ARCHIVE
    Box(Modifier.noteSharedBounds(note.id, source)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource)
                .then(
                    // The grid pads and spaces its tiles itself; their height
                    // comes from the fixed line counts below.
                    if (tile) Modifier else Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                .clip(MaterialTheme.shapes.medium)
                .background(
                    when {
                        checked == true -> MaterialTheme.colorScheme.secondaryContainer
                        tile -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else -> Color.Transparent
                    }
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = { if (checked != null) onToggle() else onClick() },
                    onLongClick = {
                        onLongPress()
                        if (checked != null) onToggle() else menuExpanded = true
                    }
                )
                .padding(12.dp)
                .semantics(mergeDescendants = true) {
                    if (checked != null) selected = checked
                }
        ) {
            val title = note.title.ifEmpty { stringResource(R.string.untitled) }
            if (tile) {
                // Two title lines and four excerpt lines of room, kept even
                // when shorter, so tiles line up as in the Notes grid (#756).
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    if (checked != null) SelectionMark(checked, size = 18.dp)
                    GridTileText(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        lines = 2,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                GridTileText(
                    text = note.excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    lines = 4,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (checked != null) SelectionMark(checked)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!tile && note.excerpt.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // The same date the notes list shows under each row (#592).
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatUpdatedTime(LocalContext.current, note.updatedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                text = { Text(stringResource(R.string.select)) },
                onClick = {
                    menuExpanded = false
                    onSelect()
                }
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                text = { Text(stringResource(R.string.unarchive)) },
                onClick = {
                    menuExpanded = false
                    onUnarchive()
                }
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                text = { Text(stringResource(R.string.move_to_trash)) },
                onClick = {
                    menuExpanded = false
                    onMoveToTrash()
                }
            )
        }
    }
}
