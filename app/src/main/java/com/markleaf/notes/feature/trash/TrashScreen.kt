package com.markleaf.notes.feature.trash

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.SimpleMarkdownPreview
import com.markleaf.notes.core.markdown.preview.LocalPreviewStrikeCheckedTasks
import com.markleaf.notes.core.markdown.preview.MarkdownPreviewList
import com.markleaf.notes.ui.component.IconTooltip
import com.markleaf.notes.ui.component.EmptyState
import com.markleaf.notes.ui.component.GridTileText
import com.markleaf.notes.ui.component.SelectionMark
import com.markleaf.notes.ui.component.SelectionTopAppBar
import com.markleaf.notes.ui.component.rememberNoteSelection
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.data.sync.NoteFolderMirror
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.data.sync.mirrorMetadata
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.notes.NotesGridCells
import com.markleaf.notes.ui.viewmodel.TrashViewModel
import com.markleaf.notes.util.AttachmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    viewModel: TrashViewModel,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepository = remember { AppSettingsRepository(context.applicationContext) }
    val appSettings by settingsRepository.settings.collectAsState(initial = AppSettings())

    val trashedNotesState = remember { mutableStateOf<List<Note>>(emptyList()) }
    LaunchedEffect(Unit) {
        viewModel.trashedNotes.collect { notes ->
            trashedNotesState.value = notes
        }
    }
    val trashedNotes = trashedNotesState.value

    var noteToDelete by remember { mutableStateOf<Note?>(null) }
    val showDeleteConfirm = remember { mutableStateOf(false) }
    // The notes the user saw when they asked to empty the trash. Confirming
    // deletes exactly these, so a note trashed while the dialog is open is
    // not deleted without having been on the screen (#566).
    var notesToEmpty by remember { mutableStateOf<List<Note>?>(null) }

    // Several trashed notes at once (#596). A row has no menu here, so a long
    // press starts the selection directly.
    val selection = rememberNoteSelection()
    LaunchedEffect(trashedNotes) {
        if (trashedNotes.isNotEmpty()) selection.retain(trashedNotes.mapTo(HashSet()) { it.id })
    }
    val picked = remember(trashedNotes, selection.ids) { selection.of(trashedNotes) }
    BackHandler(enabled = selection.active) { selection.clear() }
    // The picked notes, as they were when Delete forever was tapped: the
    // dialog deletes exactly what it counted, as Empty trash does (#566).
    var pickedToDelete by remember { mutableStateOf<List<Note>?>(null) }
    val selectLabel = stringResource(R.string.select)
    val previewLabel = stringResource(R.string.preview)

    // The note opened from its row to read in full before restoring or
    // deleting it (#703). Kept by id so the screen follows the list: once the
    // note leaves the trash — restored, deleted, or purged by the retention
    // sweep — there is nothing to show and the list comes back.
    var previewNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    val previewNote = previewNoteId?.let { id -> trashedNotes.firstOrNull { it.id == id } }
    LaunchedEffect(trashedNotes) {
        if (trashedNotes.isNotEmpty() && previewNote == null) previewNoteId = null
    }
    // Held here rather than inside the list, which leaves composition while a
    // note is open: Back returns to where the reader was, not to the top.
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    // Deleting forever drops the Room row; the attachment bytes and the
    // sync-folder file are cleaned up here, where the context and settings are.
    fun deleteForever(notes: List<Note>) {
        viewModel.deleteForever(notes.map { it.id })
        // Disk cleanup of attachment files (Room CASCADE drops
        // the attachments table rows but the bytes would linger).
        scope.launch(Dispatchers.IO) {
            notes.forEach { AttachmentManager.deleteAllForNote(context, it.id) }
        }
        // Mirror DB-side delete to the sync folder if configured.
        appSettings.syncFolderUriOrNull()?.let { uri ->
            scope.launch {
                withContext(Dispatchers.IO) {
                    notes.forEach {
                        NoteFolderMirror.deleteNote(
                            context, uri, it.id, appSettings.mirrorMetadata()
                        )
                    }
                }
            }
        }
    }

    val shownPreview = previewNote
    if (shownPreview != null) {
        BackHandler { previewNoteId = null }
        TrashNotePreview(
            note = shownPreview,
            strikeCheckedItems = appSettings.strikeCheckedItems,
            contentMaxWidth = appSettings.lineWidth.maxWidthDp.dp,
            onBack = { previewNoteId = null },
            onRestore = {
                viewModel.restoreFromTrash(shownPreview.id)
                previewNoteId = null
            },
            // The same confirmation as the row's Delete.
            onDelete = {
                noteToDelete = shownPreview
                showDeleteConfirm.value = true
            }
        )
    } else Scaffold(
        topBar = {
            if (selection.active) {
                SelectionTopAppBar(
                    count = picked.size,
                    onClose = { selection.clear() },
                    actions = {
                        IconTooltip(stringResource(R.string.select_all)) {
                            IconButton(
                                enabled = picked.size < trashedNotes.size,
                                onClick = { selection.selectAll(trashedNotes.map { it.id }) }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.select_all))
                            }
                        }
                        IconTooltip(stringResource(R.string.restore)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = {
                                    viewModel.restoreFromTrash(picked.map { it.id })
                                    selection.clear()
                                }
                            ) {
                                Icon(Icons.Default.RestoreFromTrash, contentDescription = stringResource(R.string.restore))
                            }
                        }
                        IconTooltip(stringResource(R.string.delete_forever)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = { pickedToDelete = picked }
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.delete_forever))
                            }
                        }
                    }
                )
            } else TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.trash))
                        // How many notes are here, as soon as the screen
                        // opens; the count used to show only in selection
                        // and the Empty trash dialog (#774).
                        if (trashedNotes.isNotEmpty()) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.tag_note_count_format,
                                    trashedNotes.size,
                                    trashedNotes.size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    if (trashedNotes.isNotEmpty()) {
                        TextButton(onClick = { notesToEmpty = trashedNotes }) {
                            Text(stringResource(R.string.empty_trash))
                        }
                    }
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
            if (trashedNotes.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.DeleteOutline,
                    title = stringResource(R.string.trash_empty),
                    hint = stringResource(R.string.trash_empty_hint)
                )
            } else if (appSettings.notesLayout == NotesLayout.GRID) {
                // The notes list's layout setting, so the trash looks like the
                // list it came from (#713). A tile has no Restore or Delete of its
                // own: a tap opens the note, whose bar has both, and a long press
                // selects, as in the list.
                LazyVerticalGrid(
                    state = gridState,
                    columns = NotesGridCells,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    appSettings.trashRetention.days?.let { days ->
                        item(key = "retention-notice", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = pluralStringResource(R.plurals.trash_retention_notice, days, days),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }
                    }
                    items(trashedNotes.size, key = { trashedNotes[it].id }) { index ->
                        val note = trashedNotes[index]
                        TrashNoteTile(
                            note = note,
                            checked = if (selection.active) note.id in selection.ids else null,
                            previewLabel = previewLabel,
                            selectLabel = selectLabel,
                            onOpen = { previewNoteId = note.id },
                            onToggle = { selection.toggle(note.id) },
                            onSelect = { selection.start(note.id) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState
                ) {
                    // With a retention set, say so where the notes wait (#566):
                    // nothing else on this screen hints they will go by themselves.
                    appSettings.trashRetention.days?.let { days ->
                        item(key = "retention-notice") {
                            Text(
                                text = pluralStringResource(R.plurals.trash_retention_notice, days, days),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                    items(trashedNotes, key = { it.id }) { note ->
                        val checked = if (selection.active) note.id in selection.ids else null
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (checked == true) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    }
                                )
                                .then(
                                    if (checked != null) {
                                        // While selecting the whole row is one
                                        // target, read with its selected state.
                                        Modifier.combinedClickable(
                                            onClick = { selection.toggle(note.id) },
                                            onLongClick = { selection.toggle(note.id) }
                                        ).semantics(mergeDescendants = true) { selected = checked }
                                    } else {
                                        // Otherwise a tap opens the note to read in
                                        // full (#703) and a long press starts a
                                        // selection. Gestures plus semantics actions
                                        // rather than a clickable, so the row's own
                                        // buttons and title stay separate targets
                                        // (#298); the labels are what TalkBack reads
                                        // for "double-tap" and "double-tap and hold".
                                        Modifier
                                            .pointerInput(note.id) {
                                                detectTapGestures(
                                                    onTap = { previewNoteId = note.id },
                                                    onLongPress = { selection.start(note.id) }
                                                )
                                            }
                                            .semantics {
                                                onClick(label = previewLabel) {
                                                    previewNoteId = note.id
                                                    true
                                                }
                                                onLongClick(label = selectLabel) {
                                                    selection.start(note.id)
                                                    true
                                                }
                                            }
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (checked != null) SelectionMark(checked)
                                Text(
                                    text = if (note.title.isBlank()) stringResource(R.string.untitled_parenthesized) else note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                // Hidden while selecting: the bar acts on the picked
                                // notes, and a row's own Delete beside it would act
                                // on that row alone.
                                if (checked == null) Row {
                                    TextButton(onClick = { viewModel.restoreFromTrash(note.id) }) {
                                        Text(stringResource(R.string.restore))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(onClick = {
                                        noteToDelete = note
                                        showDeleteConfirm.value = true
                                    }) {
                                        Text(stringResource(R.string.delete))
                                    }
                                }
                            }
                            if (note.excerpt.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = note.excerpt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm.value) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm.value = false },
            title = { Text(stringResource(R.string.delete_forever_title)) },
            text = { Text(stringResource(R.string.delete_forever_message)) },
            confirmButton = {
                Button(onClick = {
                    val note = noteToDelete
                    showDeleteConfirm.value = false
                    if (note != null) {
                        if (note.id == previewNoteId) previewNoteId = null
                        deleteForever(listOf(note))
                    }
                }) {
                    Text(stringResource(R.string.delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm.value = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    pickedToDelete?.let { notes ->
        AlertDialog(
            onDismissRequest = { pickedToDelete = null },
            title = { Text(stringResource(R.string.delete_forever_title)) },
            text = {
                Text(pluralStringResource(R.plurals.delete_notes_forever_message, notes.size, notes.size))
            },
            confirmButton = {
                Button(onClick = {
                    pickedToDelete = null
                    selection.clear()
                    deleteForever(notes)
                }) {
                    Text(stringResource(R.string.delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickedToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    notesToEmpty?.let { notes ->
        AlertDialog(
            onDismissRequest = { notesToEmpty = null },
            title = { Text(stringResource(R.string.empty_trash_title)) },
            text = {
                Text(pluralStringResource(R.plurals.empty_trash_message, notes.size, notes.size))
            },
            confirmButton = {
                Button(onClick = {
                    notesToEmpty = null
                    deleteForever(notes)
                }) {
                    Text(stringResource(R.string.empty_trash))
                }
            },
            dismissButton = {
                TextButton(onClick = { notesToEmpty = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

/**
 * A trashed note as a grid tile (#713), the same height as the notes list's
 * tiles: two lines of title and four of the note, kept even when shorter.
 * [checked] is null outside a selection; then a tap opens the note and a long
 * press starts a selection. While selecting, both pick or unpick it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrashNoteTile(
    note: Note,
    checked: Boolean?,
    previewLabel: String,
    selectLabel: String,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onSelect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (checked == true) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
            )
            .combinedClickable(
                onClickLabel = if (checked == null) previewLabel else null,
                onLongClickLabel = if (checked == null) selectLabel else null,
                onClick = { if (checked != null) onToggle() else onOpen() },
                onLongClick = { if (checked != null) onToggle() else onSelect() }
            )
            .semantics(mergeDescendants = true) {
                if (checked != null) selected = checked
            }
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (checked != null) SelectionMark(checked, size = 18.dp)
            GridTileText(
                text = if (note.title.isBlank()) stringResource(R.string.untitled_parenthesized) else note.title,
                style = MaterialTheme.typography.titleSmall,
                lines = 2
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        GridTileText(
            text = note.excerpt,
            style = MaterialTheme.typography.bodySmall,
            lines = 4,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * A trashed note read in full (#703): the list shows two lines of it, which is
 * often not enough to tell whether it is worth keeping. Rendered like the
 * editor's preview but read-only — no checkbox toggling, no links followed —
 * since a trashed note is not edited in place; Restore brings it back to edit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrashNotePreview(
    note: Note,
    onBack: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    strikeCheckedItems: Boolean = false,
    /** The reading measure the editor honours on wide screens; unconstrained on a phone. */
    contentMaxWidth: Dp = Dp.Unspecified
) {
    val lines = remember(note.contentMarkdown) { SimpleMarkdownPreview.parse(note.contentMarkdown) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (note.title.isBlank()) stringResource(R.string.untitled_parenthesized) else note.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Says where the note is: nothing else on this screen
                        // tells the reader it cannot be edited from here.
                        Text(
                            text = stringResource(R.string.trash),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconTooltip(stringResource(R.string.restore)) {
                        IconButton(onClick = onRestore) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = stringResource(R.string.restore))
                        }
                    }
                    IconTooltip(stringResource(R.string.delete_forever)) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.delete_forever))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            // Opening a `<details>` section writes nothing back (#403), so it
            // is offered here as in the file viewer.
            var toggledSectionIds by remember(note.id) { mutableStateOf<Set<Int>>(emptySet()) }
            CompositionLocalProvider(LocalPreviewStrikeCheckedTasks provides strikeCheckedItems) {
                MarkdownPreviewList(
                    lines = lines,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = contentMaxWidth),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    toggledSectionIds = toggledSectionIds,
                    onToggleSection = { id ->
                        toggledSectionIds = if (id in toggledSectionIds) {
                            toggledSectionIds - id
                        } else {
                            toggledSectionIds + id
                        }
                    }
                )
            }
        }
    }
}
