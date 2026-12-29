package com.markleaf.notes.feature.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardCommandKey
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.data.settings.NotesSortMode
import com.markleaf.notes.update.UpdateSurface
import com.markleaf.notes.core.text.NoteNames
import com.markleaf.notes.core.text.NoteTileImage
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.sync.NoteFolderMirror
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.data.sync.mirrorMetadata
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.editor.NoteColorTheme
import com.markleaf.notes.navigation.NoteSource
import com.markleaf.notes.navigation.fabSharedBounds
import com.markleaf.notes.navigation.noteSharedBounds
import com.markleaf.notes.ui.component.IconTooltip
import com.markleaf.notes.ui.component.NotesSortMenuButton
import com.markleaf.notes.ui.component.GridTileText
import com.markleaf.notes.ui.component.SelectionMark
import com.markleaf.notes.ui.component.SelectionTopAppBar
import com.markleaf.notes.ui.component.rememberNoteSelection
import com.markleaf.notes.ui.component.pressScale
import com.markleaf.notes.ui.viewmodel.NotesViewModel
import com.markleaf.notes.util.AttachmentManager
import com.markleaf.notes.util.NoteDuplicate
import com.markleaf.notes.widget.WidgetRefresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import android.widget.Toast
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The narrowest a grid tile gets, here and in Locked notes. With the grid's
 * 12dp side padding and 8dp gaps, two tiles need 2 x 156 + 8 + 24 = 344dp, so
 * a 360dp phone shows two columns. At 180dp they needed 392dp, and most phones
 * (360 to 384dp wide) showed the "grid" as one column of cards (#641).
 */
internal val NOTES_GRID_MIN_TILE = 156.dp

/**
 * How narrow a tile may get so a narrow screen still shows two columns: two
 * need 2 x 128 + 8 = 264dp inside the padding, so a 320dp phone (296dp) gets
 * two 144dp tiles where [NOTES_GRID_MIN_TILE] alone gave it one wide column
 * (#262). A tablet's list pane beside the editor follows the same rule: it
 * is about 304dp wide on a 1024dp tablet with the tag pane shown (280dp
 * inside the padding), so it shows two 136dp tiles (#757). Only a pane under
 * 288dp keeps a single column.
 */
internal val NOTES_GRID_NARROW_TILE = 128.dp

/**
 * The grid's columns, here, in Locked notes and in the trash: as many
 * [NOTES_GRID_MIN_TILE] tiles as fit, but two rather than one whenever two
 * [NOTES_GRID_NARROW_TILE] tiles do. Widths are shared out as
 * [GridCells.Adaptive] does, the remainder a pixel each from the left.
 */
internal object NotesGridCells : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> =
        notesGridCellSizes(availableSize, spacing, NOTES_GRID_MIN_TILE.roundToPx(), NOTES_GRID_NARROW_TILE.roundToPx())
}

internal fun notesGridCellSizes(availableSize: Int, spacing: Int, minTile: Int, narrowTile: Int): List<Int> {
    var count = maxOf((availableSize + spacing) / (minTile + spacing), 1)
    if (count == 1 && availableSize - spacing >= 2 * narrowTile) count = 2
    val usable = availableSize - spacing * (count - 1)
    val base = usable / count
    val remainder = usable % count
    return List(count) { index -> base + if (index < remainder) 1 else 0 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    viewModel: NotesViewModel,
    onNoteClick: (String?) -> Unit,
    // A tap on a row, with the tag group it was in (#632), for a host whose
    // transition grows from the tapped row. Falls back to [onNoteClick].
    onNoteClickInGroup: ((noteId: String, group: String?) -> Unit)? = null,
    onFabClick: () -> Unit,
    onSearchClick: () -> Unit = {},
    onTagsClick: () -> Unit = {},
    onArchiveClick: () -> Unit = {},
    onLockedClick: () -> Unit = {},
    onTrashClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onOpenFileClick: () -> Unit = {},
    onConflictCopiesClick: () -> Unit = {},
    lockPasscodeSet: Boolean = false,
    onRequestSetPasscode: () -> Unit = {},
    onCollapseClick: (() -> Unit)? = null,
    onShowTagRail: (() -> Unit)? = null,
    selectedNoteId: String? = null,
    selectedTag: String? = null,
    // Clears [selectedTag] from a chip under the app bar. Passed where nothing
    // else shows the filter: on phones, whose tag rail is a closed drawer, and
    // on a tablet whose rail is hidden. A list opened on a tag by "Open the list on" (#545)
    // would otherwise be filtered with no sign of it and no way back.
    onClearTag: (() -> Unit)? = null,
    // Injectable like EditorScreen's (#158): the production DataStore is one
    // instance per JVM, so a test that needs the grid layout passes its own.
    settingsRepository: AppSettingsRepository? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = MaterialTheme.colorScheme.onBackground
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepository = settingsRepository ?: remember { AppSettingsRepository(context.applicationContext) }
    val appSettings by settingsRepository.settings.collectAsState(initial = AppSettings())
    val notesState = remember { mutableStateOf<List<Note>>(emptyList()) }
    val displayedState = remember { mutableStateOf<List<Note>>(emptyList()) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showQuickSwitcher by remember { mutableStateOf(false) }
    // Shown when the user taps "Move to Locked" but hasn't set a passcode yet —
    // locking a note is only meaningful once there's a passcode to gate it (#155).
    var showSetPasscodePrompt by remember { mutableStateOf(false) }
    val conflictCopyCount by viewModel.conflictCopyCount.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.notes.collect { noteList ->
            notesState.value = noteList
        }
    }
    LaunchedEffect(Unit) {
        viewModel.displayedNotes.collect { noteList ->
            displayedState.value = noteList
        }
    }
    // The quick switcher and the "create your first note" state consider every
    // note; the list itself shows the tag-filtered subset (the full list until
    // a tag is picked in the rail, the phone tag drawer, or "Open the list on").
    val notes = notesState.value
    val displayed = displayedState.value
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    // A new tag filter starts at the top. Left alone, the list keeps the row it
    // had at the top (its key is stable), so clearing #journal with "Older" at
    // the top left the pinned notes above it, off screen (#545). Saved, so
    // coming back from a note — which recomposes this from scratch on a phone —
    // is not a change and keeps where the reader had scrolled.
    var scrolledForTag by rememberSaveable { mutableStateOf(selectedTag) }
    LaunchedEffect(selectedTag) {
        if (selectedTag == scrolledForTag) return@LaunchedEffect
        scrolledForTag = selectedTag
        // Apart, because a layout that is not on screen waits for its first
        // layout before it scrolls: in sequence, an unshown list held the
        // grid's reset back (#555 review).
        launch { listState.scrollToItem(0) }
        launch { gridState.scrollToItem(0) }
    }
    val sortMode = appSettings.notesSortMode
    val listDate: (Note) -> String = { note ->
        formatListDate(
            context,
            note,
            appSettings.listDateField,
            appSettings.listDateStyle,
            appSettings.listDatePattern
        )
    }
    val sectionHeadings = appSettings.notesSectionHeadings
    val groupByTag = appSettings.notesGroupByTag
    val tagGroupOrder = appSettings.tagGroupOrder
    // Groups the reader opened or closed by hand since the list opened (#632);
    // the rest follow Settings → Notes → Open groups. Kept as flips rather
    // than as the open set, so a group that appears later starts the way the
    // setting says. The first entry is the setting the flips were made under:
    // they count only while it still holds, and they survive the defaults the
    // settings flow shows for a moment when the list comes back from a note.
    var flipState by rememberSaveable { mutableStateOf(listOf<String>()) }
    val tagGroupsOpen = appSettings.tagGroupsOpen
    val flippedGroups = if (flipState.firstOrNull() == tagGroupsOpen) flipState.drop(1) else emptyList()
    // Apart from the open state, so opening or closing a group doesn't
    // re-read every note's tags (Codex on #636).
    val tagGroups = remember(displayed, sortMode, groupByTag, tagGroupOrder) {
        if (groupByTag) groupNotesByTag(displayed, sortMode, tagGroupOrder) else emptyList()
    }
    val sections = remember(displayed, sortMode, sectionHeadings, groupByTag, tagGroups, tagGroupsOpen, flippedGroups) {
        if (groupByTag) {
            tagGroups.map { group ->
                val open = isTagGroupOpen(tagGroupsOpen, group.key, flippedGroups)
                NoteSection(
                    titleResId = null,
                    notes = if (open) group.notes else emptyList(),
                    group = TagGroupHeading(group.key, group.tag, group.notes.size, open)
                )
            }
        } else {
            groupNotesForDisplay(displayed, sortMode, sectionHeadings)
        }
    }
    val openNote: (String, String?) -> Unit = { id, group ->
        if (onNoteClickInGroup != null) onNoteClickInGroup(id, group) else onNoteClick(id)
    }
    val toggleGroup: (String) -> Unit = { key ->
        val next = if (key in flippedGroups) flippedGroups - key else flippedGroups + key
        flipState = listOf(tagGroupsOpen) + next
    }

    // Several notes at once (#596). Started from a note's long-press menu or
    // from the overflow menu; while it is up a tap picks a note instead of
    // opening it.
    val selection = rememberNoteSelection()
    LaunchedEffect(displayed) {
        // Not while the list is still loading: a selection restored after a
        // rotation would be emptied before its notes arrive.
        if (displayed.isNotEmpty()) selection.retain(displayed.mapTo(HashSet()) { it.id })
    }
    val picked = remember(displayed, selection.ids) { selection.of(displayed) }
    BackHandler(enabled = selection.active) { selection.clear() }
    var selectionMenuExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.undo)

    // Both layouts, the long-press menu and the selection bar drive these
    // (#279, #596), so none of them can drift apart - in particular locking,
    // which has to clean up the mirror file as well.
    fun trashNotes(noteIds: List<String>) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.moveToTrashWithUndo(noteIds)
    }
    // The Undo lives in the view model, so leaving for a note or Settings
    // before the snackbar times out shows it again on the way back (#262).
    // A second move replaces the first one's Undo rather than queueing behind
    // it: the key changes, and cancelling the old effect takes its snackbar down.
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

    /** Moves [notesToLock] into the Locked space; false when there is no passcode yet. */
    fun lockNotes(notesToLock: List<Note>): Boolean {
        if (!lockPasscodeSet) {
            showSetPasscodePrompt = true
            return false
        }
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.setLocked(notesToLock.map { it.id }, true)
        // The export guard only stops *future* saves, so a note mirrored
        // before it was locked would leave a readable plaintext copy in the
        // sync folder. Remove it now, or the Locked space's privacy promise is
        // only skin deep. LockedNotesScreen re-mirrors on unlock (#156).
        appSettings.syncFolderUriOrNull()?.let { uri ->
            val metadata = appSettings.mirrorMetadata()
            scope.launch {
                withContext(Dispatchers.IO) {
                    notesToLock.forEach { NoteFolderMirror.deleteNote(context, uri, it.id, metadata) }
                }
            }
        }
        return true
    }

    /**
     * Saves a copy of [note] with its attachments (#645) and stays on the list
     * (#672): the copy shows up there, and the snackbar's Open takes you into
     * it, so a note kept as a template is still copied and edited in two taps.
     * With a folder linked the copy is written there at once, as a restored
     * note is; otherwise it would reach the folder only when next edited.
     */
    fun duplicateNote(note: Note) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        val settingsNow = appSettings
        scope.launch {
            val copy = withContext(Dispatchers.IO) {
                val saved = NoteDuplicate.duplicate(context, note.id) ?: return@withContext null
                settingsNow.syncFolderUriOrNull()?.let { uri ->
                    var fileName: String? = null
                    val wrote = NoteFolderMirror.writeNote(
                        context,
                        uri,
                        saved,
                        settingsNow.syncFileExtension,
                        settingsNow.mirrorMetadata(),
                        settingsNow.keepsFileNames
                    ) { fileName = it }
                    if (wrote) {
                        // Stamped as in sync, as the editor's save does. Under
                        // File name the copy is called what its file is: a copy
                        // of "Template" lands as "Template (2)", and stamped
                        // under the old name the next import would take that
                        // for a rename made in the folder (D088, Codex on #652).
                        val kept = if (settingsNow.noteTitleSource.isNamedByHand) {
                            fileName?.let { NoteNames.nameTheFolderKept(saved.title, it) }
                        } else null
                        LocalNoteRepository(AppDatabase.getInstance(context)).updateNote(
                            saved.copy(title = kept ?: saved.title, lastImportedAt = saved.updatedAt)
                        )
                        val attachments = AttachmentManager.filesForNote(context, saved.id)
                        if (attachments.isNotEmpty()) {
                            NoteFolderMirror.mirrorAttachments(context, uri, saved.id, attachments)
                        }
                    }
                }
                saved
            }
            if (copy == null) {
                Toast.makeText(context, R.string.duplicate_note_failed, Toast.LENGTH_SHORT).show()
            } else {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.note_duplicated),
                    actionLabel = context.getString(R.string.open_duplicated_note),
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    // The copy may have been locked or trashed while the
                    // snackbar was up; Open must not get past the Locked
                    // passcode (Codex on #685), so read it again first.
                    val current = withContext(Dispatchers.IO) {
                        LocalNoteRepository(AppDatabase.getInstance(context)).getNote(copy.id)
                    }
                    if (current != null && !current.locked && !current.trashed) onNoteClick(copy.id)
                }
            }
        }
    }

    if (showQuickSwitcher) {
        QuickSwitcherDialog(
            notes = notes,
            onSelect = { id ->
                showQuickSwitcher = false
                onNoteClick(id)
            },
            onDismiss = { showQuickSwitcher = false }
        )
    }

    if (showSetPasscodePrompt) {
        AlertDialog(
            onDismissRequest = { showSetPasscodePrompt = false },
            icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            title = { Text(stringResource(R.string.locked_need_passcode_title)) },
            text = { Text(stringResource(R.string.locked_need_passcode_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showSetPasscodePrompt = false
                    onRequestSetPasscode()
                }) {
                    Text(stringResource(R.string.locked_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPasscodePrompt = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.onPreviewKeyEvent { event ->
            // Ctrl+K (or Cmd+K on physical Mac/iPad keyboards) opens the
            // quick switcher. No-op when no hardware keyboard is attached —
            // touch users reach the same dialog via the ⋮ overflow menu.
            if (event.type == KeyEventType.KeyDown &&
                event.key == Key.K &&
                (event.isCtrlPressed || event.isMetaPressed)
            ) {
                showQuickSwitcher = true
                true
            } else {
                false
            }
        },
        containerColor = containerColor,
        contentColor = contentColor,
        topBar = {
            Column {
                if (selection.active) {
                    val pickedIds = picked.map { it.id }
                    // Pin when any picked note is unpinned, so a mixed
                    // selection ends up all pinned; Unpin only when all are.
                    val pinAll = picked.any { !it.pinned }
                    SelectionTopAppBar(
                        count = picked.size,
                        onClose = { selection.clear() },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = containerColor,
                            titleContentColor = contentColor,
                            actionIconContentColor = contentColor,
                            navigationIconContentColor = contentColor
                        ),
                        actions = {
                            IconTooltip(stringResource(if (pinAll) R.string.pin else R.string.unpin)) {
                                IconButton(
                                    enabled = picked.isNotEmpty(),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setPinned(pickedIds, pinAll)
                                        selection.clear()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (pinAll) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = stringResource(if (pinAll) R.string.pin else R.string.unpin)
                                    )
                                }
                            }
                            IconTooltip(stringResource(R.string.archive_action)) {
                                IconButton(
                                    enabled = picked.isNotEmpty(),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.setArchived(pickedIds, true)
                                        selection.clear()
                                    }
                                ) {
                                    Icon(Icons.Default.Archive, contentDescription = stringResource(R.string.archive_action))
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
                            Box {
                                IconTooltip(stringResource(R.string.more_options)) {
                                    IconButton(onClick = { selectionMenuExpanded = true }) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = stringResource(R.string.more_options)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = selectionMenuExpanded,
                                    onDismissRequest = { selectionMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                                        text = { Text(stringResource(R.string.select_all)) },
                                        enabled = picked.size < displayed.size,
                                        onClick = {
                                            selectionMenuExpanded = false
                                            selection.selectAll(displayed.map { it.id })
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                        text = { Text(stringResource(R.string.move_to_locked)) },
                                        enabled = picked.isNotEmpty(),
                                        onClick = {
                                            selectionMenuExpanded = false
                                            if (lockNotes(picked)) selection.clear()
                                        }
                                    )
                                }
                            }
                        }
                    )
                } else TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.notes_title),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    },
                    navigationIcon = {
                        // Re-show the tag rail: on a tablet after it was hidden (the
                        // host passes this just when the rail is collapsed, paired with
                        // the rail's own "<" hide button); on a phone it opens the tag
                        // drawer (#545).
                        if (onShowTagRail != null) {
                            IconButton(onClick = onShowTagRail) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.show_tags)
                                )
                            }
                        }
                    },
                    actions = {
                        if (onCollapseClick != null) {
                            IconTooltip(stringResource(R.string.collapse_note_list)) {
                                IconButton(onClick = onCollapseClick) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.collapse_note_list))
                                }
                            }
                        }
                        NotesSortMenuButton(
                            sortMode = sortMode,
                            onSortModeChange = { mode ->
                                scope.launch {
                                    settingsRepository.setNotesSortMode(mode)
                                    // The widget lists notes in this order too (#262).
                                    WidgetRefresh.notesChanged(context)
                                }
                            },
                            includeManual = true
                        )
                        IconTooltip(stringResource(R.string.search)) {
                            IconButton(onClick = onSearchClick) {
                                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                            }
                        }
                        IconTooltip(stringResource(R.string.tags)) {
                            IconButton(onClick = onTagsClick) {
                                Icon(Icons.AutoMirrored.Filled.Label, contentDescription = stringResource(R.string.tags))
                            }
                        }
                        Box {
                            IconTooltip(stringResource(R.string.more_options)) {
                                IconButton(onClick = { overflowExpanded = true }) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.more_options)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.KeyboardCommandKey, contentDescription = null) },
                                    text = { Text(stringResource(R.string.quick_switcher_title)) },
                                    onClick = {
                                        overflowExpanded = false
                                        showQuickSwitcher = true
                                    }
                                )
                                if (displayed.isNotEmpty()) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                                        text = { Text(stringResource(R.string.select_notes)) },
                                        onClick = {
                                            overflowExpanded = false
                                            selection.start()
                                        }
                                    )
                                }
                                // Switch list ⇄ grid without a trip to Settings (#680).
                                // It writes the same setting Settings → Notes does, so
                                // the two can't disagree; the entry names the layout
                                // a tap gives, not the one on screen.
                                val nextLayout = if (appSettings.notesLayout == NotesLayout.GRID) {
                                    NotesLayout.LIST
                                } else {
                                    NotesLayout.GRID
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            if (nextLayout == NotesLayout.GRID) {
                                                Icons.Default.GridView
                                            } else {
                                                Icons.AutoMirrored.Filled.ViewList
                                            },
                                            contentDescription = null
                                        )
                                    },
                                    text = {
                                        Text(
                                            stringResource(
                                                if (nextLayout == NotesLayout.GRID) {
                                                    R.string.notes_layout_show_grid
                                                } else {
                                                    R.string.notes_layout_show_list
                                                }
                                            )
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        scope.launch { settingsRepository.setNotesLayout(nextLayout) }
                                    }
                                )
                                // Reading a file that is not a note (#326). It sits
                                // above the note destinations because it is the one
                                // entry here that leaves the note library alone.
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.FileOpen, contentDescription = null) },
                                    text = { Text(stringResource(R.string.open_file)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onOpenFileClick()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                                    text = { Text(stringResource(R.string.archive)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onArchiveClick()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                    text = { Text(stringResource(R.string.locked_notes_title)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onLockedClick()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                    text = { Text(stringResource(R.string.trash)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onTrashClick()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    text = { Text(stringResource(R.string.settings)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onSettingsClick()
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = containerColor,
                        titleContentColor = contentColor,
                        actionIconContentColor = contentColor,
                        navigationIconContentColor = contentColor
                    )
                )
                // Under the app bar rather than an item in the list: it appears
                // once the conflict count arrives, after the list has laid out,
                // and an item inserted above the first visible row is scrolled
                // out of view by the list keeping that row where it was (#434).
                if (selectedTag != null && onClearTag != null) {
                    SelectedTagChip(
                        tag = selectedTag,
                        onClear = onClearTag,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                ConflictCopiesBanner(
                    count = conflictCopyCount,
                    onClick = onConflictCopiesClick,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                // 사이드로드 빌드에서 새 버전이 있을 때만 한 줄이 생긴다. 스토어 빌드가 얻는
                // 구현은 아무것도 그리지 않는 스텁이다(D074, docs/AGENT_SPEC.md §15.9).
                // 위 배너와 같은 이유로 목록 밖에 둔다: 확인 결과는 목록이 그려진 뒤에
                // 오고, 그 전까지 높이가 0인 첫 항목은 목록이 화면 밖으로 셈해 버려서
                // 나중에 생긴 배너가 뷰포트 위에 숨었다(#262).
                UpdateSurface.Banner(Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Hidden while selecting: a new note mid-selection would open the
            // editor over a bar of actions waiting for the picked notes.
            if (!selection.active) Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // The tag drawer within thumb reach, above "+" (#715): the
                // same action as the app bar's button at the top left, which
                // is the only other way in, since an edge swipe is the system
                // Back gesture and the drawer takes no swipe to open (#545).
                if (onShowTagRail != null) {
                    IconTooltip(stringResource(R.string.show_tags)) {
                        SmallFloatingActionButton(
                            onClick = onShowTagRail,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = stringResource(R.string.show_tags)
                            )
                        }
                    }
                }
                IconTooltip(stringResource(R.string.add_note)) {
                    FloatingActionButton(
                        modifier = Modifier.fabSharedBounds(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFabClick()
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add_note)
                        )
                    }
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text(
                        text = "📝",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_notes_yet),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.create_first_note_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 6.dp),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onFabClick,
                        modifier = Modifier
                            .padding(top = 24.dp)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = stringResource(R.string.create_note),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else if (displayed.isEmpty() && selectedTag != null) {
            // A tag filter is active but matches nothing — don't show the
            // "create your first note" onboarding, which would be misleading.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_notes_for_tag),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp)
                )
            }
        } else {
            val togglePin: (Note) -> Unit = { note ->
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setPinned(note.id, !note.pinned)
            }
            val archive: (Note) -> Unit = { note ->
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.setArchived(note.id, true)
            }
            val lock: (Note) -> Unit = { note -> lockNotes(listOf(note)) }
            val duplicate: (Note) -> Unit = { note -> duplicateNote(note) }
            val moveToTrash: (Note) -> Unit = { note -> trashNotes(listOf(note.id)) }
            val longPress: () -> Unit = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            // Move up / Move down in the long-press menu, under the custom
            // order only (#698). Null for a note at that end of its section,
            // so the menu leaves the item out. The new order is worked out on
            // the tap, not for every row the list draws.
            val manualMove: (List<Note>, Int, Boolean) -> (() -> Unit)? = move@{ visible, at, up ->
                val neighbour = if (up) at - 1 else at + 1
                if (sortMode != NotesSortMode.MANUAL || neighbour !in visible.indices) return@move null
                val action: () -> Unit = {
                    moveInManualOrder(notes, visible, visible[at].id, up)
                        ?.let { viewModel.reorderNotes(it) }
                }
                action
            }

            when (appSettings.notesLayout) {
                NotesLayout.LIST -> LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    sections.forEachIndexed { index, section ->
                        val group = section.group
                        if (group != null) {
                            item(key = "group-${group.key}") {
                                TagGroupHeader(
                                    group,
                                    onToggle = { toggleGroup(group.key) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        } else if (section.titleResId != null) {
                            item(key = "header-${section.titleResId}") {
                                SectionHeader(
                                    stringResource(section.titleResId),
                                    modifier = Modifier.animateItem()
                                )
                            }
                        } else if (index > 0) {
                            // A section with no heading under another one: the
                            // notes after the pinned ones (#665).
                            item(key = "divider-$index") {
                                SectionDivider(
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 24.dp, vertical = 8.dp)
                                )
                            }
                        }
                        // A note with two tags is in two groups, so a grouped
                        // row's key names its group too.
                        itemsIndexed(section.notes, key = { _, note -> section.itemKey(note) }) { at, note ->
                            NoteRow(
                                note = note,
                                selected = note.id == selectedNoteId,
                                checked = if (selection.active) note.id in selection.ids else null,
                                onToggle = { selection.toggle(note.id) },
                                onSelect = { selection.start(note.id) },
                                showPreview = appSettings.notesShowPreview,
                                defaultColor = appSettings.defaultNoteColor,
                                date = listDate(note),
                                occurrence = group?.key,
                                modifier = Modifier.animateItem(),
                                onClick = { openNote(note.id, group?.key) },
                                onTogglePin = { togglePin(note) },
                                onArchive = { archive(note) },
                                onLock = { lock(note) },
                                onDuplicate = { duplicate(note) },
                                onMoveToTrash = { moveToTrash(note) },
                                onMoveUp = manualMove(section.notes, at, true),
                                onMoveDown = manualMove(section.notes, at, false),
                                onLongPress = longPress
                            )
                        }
                    }
                }

                NotesLayout.GRID -> LazyVerticalGrid(
                    state = gridState,
                    // Adaptive, not a fixed column count: this screen is also the
                    // tablet's narrow list pane beside the editor, where a fixed
                    // two columns would leave nothing readable in either.
                    columns = NotesGridCells,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEachIndexed { index, section ->
                        val group = section.group
                        if (group != null) {
                            item(
                                key = "group-${group.key}",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                TagGroupHeader(
                                    group,
                                    onToggle = { toggleGroup(group.key) },
                                    modifier = Modifier.animateItem(),
                                    horizontalPadding = 4.dp
                                )
                            }
                        } else if (section.titleResId != null) {
                            item(
                                key = "header-${section.titleResId}",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                SectionHeader(
                                    stringResource(section.titleResId),
                                    modifier = Modifier.animateItem(),
                                    // The grid already pads its content by 12dp;
                                    // the list's 24 would double up here.
                                    horizontalPadding = 12.dp
                                )
                            }
                        } else if (index > 0) {
                            // Full width, so the notes after the pinned ones
                            // start on a row of their own (#665).
                            item(
                                key = "divider-$index",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                SectionDivider(
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 4.dp)
                                )
                            }
                        }
                        itemsIndexed(section.notes, key = { _, note -> section.itemKey(note) }) { at, note ->
                            NoteCard(
                                note = note,
                                selected = note.id == selectedNoteId,
                                checked = if (selection.active) note.id in selection.ids else null,
                                onToggle = { selection.toggle(note.id) },
                                onSelect = { selection.start(note.id) },
                                showPreview = appSettings.notesShowPreview,
                                defaultColor = appSettings.defaultNoteColor,
                                date = listDate(note),
                                occurrence = group?.key,
                                modifier = Modifier.animateItem(),
                                onClick = { openNote(note.id, group?.key) },
                                onTogglePin = { togglePin(note) },
                                onArchive = { archive(note) },
                                onLock = { lock(note) },
                                onDuplicate = { duplicate(note) },
                                onMoveToTrash = { moveToTrash(note) },
                                onMoveUp = manualMove(section.notes, at, true),
                                onMoveDown = manualMove(section.notes, at, false),
                                onLongPress = longPress
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The line between two sections that have no heading: pinned notes and the rest (#665).
 * It is the only thing marking where the pinned notes end, so it uses the stronger
 * outline role at 2dp; the 1dp outlineVariant hairline was hard to see (#735).
 */
@Composable
private fun SectionDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 24.dp
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = modifier
            .padding(start = horizontalPadding, top = 20.dp, end = horizontalPadding, bottom = 6.dp)
            .semantics { heading() }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteRow(
    note: Note,
    selected: Boolean,
    // Null outside a selection; otherwise whether this note is picked (#596).
    checked: Boolean?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    showPreview: Boolean,
    // The default note colour (#699), for a note without its own.
    defaultColor: String?,
    date: String,
    // The tag group this row is in, when a note can be in two (#632).
    occurrence: String?,
    onClick: (String) -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onLock: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveToTrash: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    // The note's own colour (#677), or null for the theme's.
    val noteColor = listNoteColor(note, defaultColor, selected, checked)

    Box(modifier.noteSharedBounds(note.id, occurrence = occurrence)) {
        NoteColorTheme(noteColor) {
            val itemBackground = when {
                checked == true -> MaterialTheme.colorScheme.secondaryContainer
                selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                noteColor != null -> MaterialTheme.colorScheme.background
                else -> Color.Transparent
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(interactionSource)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(itemBackground)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { if (checked != null) onToggle() else onClick(note.id) },
                        onLongClick = {
                            onLongPress()
                            // While selecting, a long press picks like a tap does
                            // rather than opening one note's menu over the bar.
                            if (checked != null) onToggle() else menuExpanded = true
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics(mergeDescendants = true) {
                        if (checked != null) this.selected = checked
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (checked != null) SelectionMark(checked)
                    if (note.pinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = stringResource(R.string.pinned),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .height(14.dp)
                        )
                    }
                    Text(
                        text = note.title.ifEmpty { stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showPreview) {
                    if (note.excerpt.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.excerpt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = secondaryTextAlpha(noteColor, 0.8f)),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = secondaryTextAlpha(noteColor, 0.6f))
                    )
                }
            }
        }

        NoteContextMenu(
            note = note,
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            onSelect = onSelect,
            onTogglePin = onTogglePin,
            onArchive = onArchive,
            onLock = onLock,
            onDuplicate = onDuplicate,
            onMoveToTrash = onMoveToTrash,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown
        )
    }
}

/**
 * The colour a row or tile takes from its note (#677): the note's own
 * background, drawn with the same colours the editor uses for it
 * ([NoteColorTheme]), so a note looks the same in the list as when it is open.
 * A note without its own colour takes the default note colour (#699).
 * Null while the row is checked or selected, so those states still show, and
 * when neither is set.
 */
private fun listNoteColor(note: Note, defaultColor: String?, selected: Boolean, checked: Boolean?): String? =
    (note.backgroundColor ?: defaultColor).takeIf { checked != true && !selected }

/**
 * The alpha for a row's or tile's excerpt and date. On the theme's colours they
 * are faded to sit behind the title; on a note's own colour [NoteColorTheme]
 * has already faded its secondary text (72% of the text colour over the note),
 * so fading it again made the date about 2.1:1 on a mid-grey note (Codex on
 * #687).
 */
private fun secondaryTextAlpha(noteColor: String?, themeAlpha: Float): Float =
    if (noteColor != null) 1f else themeAlpha

/**
 * A note as a grid tile (#279) — the same content and the same long-press menu
 * as [NoteRow], laid out for a column narrower than the screen: the title gets
 * two lines instead of one and the excerpt four instead of two, because a tile
 * has height to spare and width it does not.
 *
 * Every tile is the same height (#674): the title always takes its two lines
 * and, with previews on, the excerpt always takes its four, blank or not. Lines
 * rather than a fixed dp keep the tiles even at any font size.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: Note,
    selected: Boolean,
    // Null outside a selection; otherwise whether this note is picked (#596).
    checked: Boolean?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    showPreview: Boolean,
    // The default note colour (#699), for a note without its own.
    defaultColor: String?,
    date: String,
    // The tag group this row is in, when a note can be in two (#632).
    occurrence: String?,
    onClick: (String) -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onLock: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveToTrash: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    // The note's own colour (#677), or null for the theme's.
    val noteColor = listNoteColor(note, defaultColor, selected, checked)

    Box(modifier.noteSharedBounds(note.id, NoteSource.TILE, occurrence)) {
        NoteColorTheme(noteColor) {
            val itemBackground = when {
                checked == true -> MaterialTheme.colorScheme.secondaryContainer
                selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                noteColor != null -> MaterialTheme.colorScheme.background
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(interactionSource)
                    .clip(MaterialTheme.shapes.medium)
                    .background(itemBackground)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { if (checked != null) onToggle() else onClick(note.id) },
                        onLongClick = {
                            onLongPress()
                            // While selecting, a long press picks like a tap does
                            // rather than opening one note's menu over the bar.
                            if (checked != null) onToggle() else menuExpanded = true
                        }
                    )
                    .padding(12.dp)
                    .semantics(mergeDescendants = true) {
                        if (checked != null) this.selected = checked
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    if (checked != null) SelectionMark(checked, size = 18.dp)
                    if (note.pinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = stringResource(R.string.pinned),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 6.dp, top = 2.dp)
                                .height(14.dp)
                        )
                    }
                    // Two title lines and four excerpt lines of room, whatever
                    // script they are in (#756).
                    GridTileText(
                        text = note.title.ifEmpty { stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.titleSmall,
                        lines = 2,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                if (showPreview) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val tileImage = rememberTileImage(note.contentMarkdown)
                    if (tileImage != null) {
                        // A note that opens with a photo shows the photo where its
                        // excerpt would be (#754) — the excerpt was only the photo's
                        // raw path. The blank four lines underneath keep the tile
                        // exactly as tall as its neighbours (#674). The box takes
                        // the tile's width: the blank text has none, and the photo
                        // only fills what its parent measured (Codex on #758).
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "",
                                style = MaterialTheme.typography.bodySmall,
                                minLines = 4,
                                maxLines = 4,
                                modifier = Modifier.alpha(0f)
                            )
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current).data(tileImage).build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                    } else {
                        GridTileText(
                            text = note.excerpt,
                            style = MaterialTheme.typography.bodySmall,
                            lines = 4,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = secondaryTextAlpha(noteColor, 0.8f))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = secondaryTextAlpha(noteColor, 0.6f))
                    )
                }
            }
        }

        NoteContextMenu(
            note = note,
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            onSelect = onSelect,
            onTogglePin = onTogglePin,
            onArchive = onArchive,
            onLock = onLock,
            onDuplicate = onDuplicate,
            onMoveToTrash = onMoveToTrash,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown
        )
    }
}

/**
 * The file of the photo [content] opens with (#754), or null when it opens with
 * none or the file is not there. Only a grid tile asks: a row has a line of
 * excerpt, too little room for a picture to tell notes apart.
 */
@Composable
private fun rememberTileImage(content: String): java.io.File? {
    val context = LocalContext.current
    return remember(content) {
        NoteTileImage.leadingImage(content)?.let { AttachmentManager.resolveFile(context, it) }
    }
}

/** The long-press menu shared by [NoteRow] and [NoteCard]. */
@Composable
private fun NoteContextMenu(
    note: Note,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onArchive: () -> Unit,
    onLock: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveToTrash: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        // First, because it is the way to every other action here for several
        // notes at once (#596).
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
            text = { Text(stringResource(R.string.select)) },
            onClick = {
                onDismiss()
                onSelect()
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = if (note.pinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    if (note.pinned) stringResource(R.string.unpin)
                    else stringResource(R.string.pin)
                )
            },
            onClick = {
                onDismiss()
                onTogglePin()
            }
        )
        // Only under the custom order, and only where there is a note to
        // pass (#698).
        if (onMoveUp != null) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.KeyboardArrowUp, contentDescription = null) },
                text = { Text(stringResource(R.string.move_note_up)) },
                onClick = {
                    onDismiss()
                    onMoveUp()
                }
            )
        }
        if (onMoveDown != null) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
                text = { Text(stringResource(R.string.move_note_down)) },
                onClick = {
                    onDismiss()
                    onMoveDown()
                }
            )
        }
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
            text = { Text(stringResource(R.string.archive_action)) },
            onClick = {
                onDismiss()
                onArchive()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            text = { Text(stringResource(R.string.move_to_locked)) },
            onClick = {
                onDismiss()
                onLock()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            text = { Text(stringResource(R.string.duplicate_note)) },
            onClick = {
                onDismiss()
                onDuplicate()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
            text = { Text(stringResource(R.string.move_to_trash)) },
            onClick = {
                onDismiss()
                onMoveToTrash()
            }
        )
    }
}

internal data class NoteSection(
    val titleResId: Int?,
    val notes: List<Note>,
    /** Set when the list is grouped by tag (#632); [notes] is empty while closed. */
    val group: TagGroupHeading? = null
) {
    fun itemKey(note: Note): String = if (group != null) "${group.key}/${note.id}" else note.id
}

/** A tag group's header: its key, its tag (null for Pinned and Untagged), how many notes it holds. */
internal data class TagGroupHeading(val key: String, val tag: String?, val count: Int, val open: Boolean)

/**
 * A tag group's header (#632): an arrow that points down while the group is
 * open and to the side while it is closed, the group's name, and its count.
 * The whole row toggles it, and says so to TalkBack.
 */
@Composable
private fun TagGroupHeader(
    group: TagGroupHeading,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp
) {
    val name = when (group.key) {
        PINNED_GROUP -> stringResource(R.string.section_pinned)
        UNTAGGED_GROUP -> stringResource(R.string.tag_group_untagged)
        else -> "#${group.tag}"
    }
    val state = stringResource(if (group.open) R.string.tag_group_expanded else R.string.tag_group_collapsed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics(mergeDescendants = true) {
                heading()
                stateDescription = state
            }
            .padding(start = horizontalPadding, top = 14.dp, end = horizontalPadding, bottom = 6.dp)
    ) {
        Icon(
            imageVector = if (group.open) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.tag_group_count, group.count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Sections for the list under the active sort mode (#191). The default
 * newest-first mode keeps the Today/Yesterday date buckets; every other mode
 * renders a Pinned section (pinning outranks any sort) followed by one flat,
 * header-less section in the chosen order — date buckets would be misleading
 * when the list isn't date-ordered.
 *
 * With [headings] off there are no headings in any mode (#600): pinned notes
 * still lead, each one carrying its own pin icon, as a header-less section of
 * their own. The rest follow in a second one, which the list starts below a
 * line, so the two are told apart at a glance (#665).
 */
internal fun groupNotesForDisplay(
    notes: List<Note>,
    mode: NotesSortMode,
    headings: Boolean = true
): List<NoteSection> {
    if (notes.isEmpty()) return emptyList()
    // Sorted here rather than taken in the order the notes arrive: the query
    // orders by sortOrder first, so after a custom order (#698) the date
    // buckets would keep the hand-made order inside them (Codex on #701).
    if (headings && mode == NotesSortMode.UPDATED_DESC) return groupNotes(sortNotesForDisplay(notes, mode))

    val sorted = sortNotesForDisplay(notes, mode)
    val pinned = sorted.filter { it.pinned }
    val rest = sorted.filter { !it.pinned }
    val sections = mutableListOf<NoteSection>()
    if (pinned.isNotEmpty()) sections += NoteSection(R.string.section_pinned.takeIf { headings }, pinned)
    if (rest.isNotEmpty()) sections += NoteSection(null, rest)
    return sections
}

private fun groupNotes(notes: List<Note>): List<NoteSection> {
    if (notes.isEmpty()) return emptyList()

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)

    val pinned = notes.filter { it.pinned }
    val rest = notes.filter { !it.pinned }

    val byBucket = linkedMapOf<Int, MutableList<Note>>()
    for (note in rest) {
        val date = note.updatedAt.atZone(zone).toLocalDate()
        val daysFromToday = ChronoUnit.DAYS.between(date, today)
        val bucket = when {
            daysFromToday <= 0L -> R.string.section_today
            daysFromToday == 1L -> R.string.section_yesterday
            daysFromToday in 2..7 -> R.string.section_past_week
            else -> R.string.section_older
        }
        byBucket.getOrPut(bucket) { mutableListOf() }.add(note)
    }

    val sections = mutableListOf<NoteSection>()
    if (pinned.isNotEmpty()) sections += NoteSection(R.string.section_pinned, pinned)
    val ordered = listOf(
        R.string.section_today,
        R.string.section_yesterday,
        R.string.section_past_week,
        R.string.section_older
    )
    for (bucket in ordered) {
        byBucket[bucket]?.takeIf { it.isNotEmpty() }?.let {
            sections += NoteSection(bucket, it)
        }
    }
    return sections
}

/** The tag the list is filtered to, and the way back to all notes (#545). */
@Composable
private fun SelectedTagChip(tag: String, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val clearLabel = stringResource(R.string.show_all_notes)
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text("#$tag") },
        trailingIcon = { Icon(Icons.Default.Close, contentDescription = clearLabel) },
        modifier = modifier
    )
}
