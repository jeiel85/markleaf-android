package com.markleaf.notes.feature.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.LockPattern
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.LockPasscodeAttempt
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.data.sync.NoteFolderMirror
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.data.sync.mirrorMetadata
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.ui.component.EmptyState
import com.markleaf.notes.ui.component.GridTileText
import com.markleaf.notes.ui.component.IconTooltip
import com.markleaf.notes.ui.component.NoteSelection
import com.markleaf.notes.ui.component.SelectionMark
import com.markleaf.notes.ui.component.SelectionTopAppBar
import com.markleaf.notes.ui.component.rememberNoteSelection
import com.markleaf.notes.ui.viewmodel.LockedNotesViewModel
import com.markleaf.notes.util.SecureScreen
import com.markleaf.notes.feature.notes.NotesGridCells
import androidx.compose.runtime.collectAsState
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The passcode-gated "Locked notes" space (#155).
 *
 * Security posture — this is a *UI-visibility* gate, matching [BiometricLockGate].
 * The note bodies are the same Room rows as any other note; the passcode only
 * decides whether this screen reveals them. It is not encryption at rest. The
 * unlocked state is saved with the [ProcessSession] it belongs to, so it survives a
 * config change but resets when the destination leaves the back stack or the app
 * restarts — re-entry always asks for the passcode again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockedNotesScreen(
    viewModel: LockedNotesViewModel,
    onBack: () -> Unit = {},
    onNoteClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    // Where unlocked notes are written back to the sync folder. The host passes
    // one that outlives this screen, so leaving partway through a batch does
    // not leave the rest missing from the folder.
    mirrorScope: CoroutineScope = rememberCoroutineScope()
) {
    val context = LocalContext.current
    val settingsRepository = remember { AppSettingsRepository(context.applicationContext) }
    val appSettings by settingsRepository.settings.collectAsState(initial = AppSettings())
    var unlockedIn by rememberSaveable { mutableStateOf<String?>(null) }
    val unlocked = unlockedIn == ProcessSession.id
    val open = appSettings.lockPasscodeSet && unlocked

    // Several locked notes at once (#799), as in the archive.
    val lockedNotes by viewModel.lockedNotes.collectAsState()
    val haptics = LocalHapticFeedback.current
    val selection = rememberNoteSelection()
    LaunchedEffect(lockedNotes) {
        // Not while the list is still loading, as in the notes list.
        if (lockedNotes.isNotEmpty()) selection.retain(lockedNotes.mapTo(HashSet()) { it.id })
    }
    val picked = remember(lockedNotes, selection.ids) { selection.of(lockedNotes) }
    // Never over the passcode prompt: the bar would say how many were picked.
    val selecting = open && selection.active
    BackHandler(enabled = selecting) { selection.clear() }

    // The row's menu and the selection bar both end in these two.
    fun removeLock(noteIds: List<String>) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val settings = appSettings
        val appContext = context.applicationContext
        mirrorScope.launch {
            viewModel.removeLock(noteIds)
            // Locking deleted the notes' mirror files, so unlocking has to put
            // them back, otherwise a note would stay missing from the sync
            // folder until its next edit (#156).
            val uri = settings.syncFolderUriOrNull() ?: return@launch
            withContext(Dispatchers.IO) {
                noteIds.forEach { id ->
                    val note = viewModel.unlockedNote(id) ?: return@forEach
                    // With the user's chosen extension, not writeNote's .md
                    // default (#181), and stamped, so the note does not stay
                    // "locally edited since last import" and turn the next
                    // remote edit into a conflict copy (#217).
                    NoteFolderMirror.writeNoteAndStamp(
                        appContext,
                        uri,
                        note,
                        settings.syncFileExtension,
                        settings.mirrorMetadata(),
                        settings.keepsFileNames
                    ) { stamped -> viewModel.stampMirrored(stamped) }
                }
            }
        }
    }
    fun moveToTrash(noteIds: List<String>) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.moveToTrash(noteIds)
    }

    // Locked notes are private by definition, so this screen raises FLAG_SECURE
    // regardless of the global screenshot-protection setting — otherwise their
    // titles and bodies leak through screenshots and the Recents thumbnail
    // (#156).
    SecureScreen()

    Scaffold(
        topBar = {
            if (selecting) {
                val pickedIds = picked.map { it.id }
                SelectionTopAppBar(
                    count = picked.size,
                    onClose = { selection.clear() },
                    actions = {
                        IconTooltip(stringResource(R.string.select_all)) {
                            IconButton(
                                enabled = picked.size < lockedNotes.size,
                                onClick = { selection.selectAll(lockedNotes.map { it.id }) }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.select_all))
                            }
                        }
                        IconTooltip(stringResource(R.string.remove_from_locked)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = {
                                    removeLock(pickedIds)
                                    selection.clear()
                                }
                            ) {
                                Icon(Icons.Filled.LockOpen, contentDescription = stringResource(R.string.remove_from_locked))
                            }
                        }
                        IconTooltip(stringResource(R.string.move_to_trash)) {
                            IconButton(
                                enabled = picked.isNotEmpty(),
                                onClick = {
                                    moveToTrash(pickedIds)
                                    selection.clear()
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.move_to_trash))
                            }
                        }
                    }
                )
            } else TopAppBar(
                title = { Text(stringResource(R.string.locked_notes_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back)
                        )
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
                .padding(paddingValues)
                // So the unlock gate's imePadding() below counts only the part of
                // the keyboard that is not already under the navigation-bar inset
                // the Scaffold padded for (#642).
                .consumeWindowInsets(paddingValues),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                !appSettings.lockPasscodeSet -> NoPasscodeState(onOpenSettings = onOpenSettings)
                !unlocked -> UnlockGate(
                    pattern = appSettings.lockPasscodeKind == LockPasscodeKind.PATTERN,
                    attempt = { settingsRepository.attemptLockPasscode(it) },
                    retryAtMillis = { settingsRepository.lockPasscodeRetryAtMillis() },
                    onUnlocked = {
                        unlockedIn = ProcessSession.id
                        ProcessSession.passcodeAccepted = true
                    }
                )
                else -> LockedNotesList(
                    lockedNotes = lockedNotes,
                    layout = appSettings.notesLayout,
                    selection = selection,
                    onNoteClick = onNoteClick,
                    onRemoveLock = { removeLock(listOf(it)) },
                    onMoveToTrash = { moveToTrash(listOf(it)) }
                )
            }
        }
    }
}

@Composable
private fun NoPasscodeState(onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.height(48.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.locked_no_passcode_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.locked_no_passcode_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onOpenSettings) {
            Text(stringResource(R.string.locked_open_settings))
        }
    }
}

/**
 * Remaining backoff as `m:ss`, rounded up so a fresh 30s wait never reads "0:29".
 * Digits follow the device locale.
 */
internal fun formatLockoutWait(millis: Long): String {
    val totalSeconds = ((millis + 999L) / 1_000L).toInt()
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}

@Composable
private fun UnlockGate(
    pattern: Boolean,
    attempt: suspend (String) -> LockPasscodeAttempt,
    retryAtMillis: suspend () -> Long,
    onUnlocked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var passcode by rememberSaveable { mutableStateOf("") }
    // The dots of a pattern being drawn (#643); a finished one goes in as its
    // encoded passcode.
    var patternDots by remember { mutableStateOf(emptyList<Int>()) }
    var error by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    // Millis remaining on the persisted brute-force backoff, 0 when attempts are
    // allowed. Ticked down once a second so the gate re-enables itself (#156).
    var lockoutRemaining by remember { mutableStateOf(0L) }

    fun applyRetryAt(retryAt: Long) {
        lockoutRemaining = (retryAt - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    // A backoff started in an earlier session is still in force on re-entry.
    LaunchedEffect(Unit) { applyRetryAt(retryAtMillis()) }

    LaunchedEffect(lockoutRemaining > 0L) {
        while (lockoutRemaining > 0L) {
            delay(1_000L)
            lockoutRemaining = (lockoutRemaining - 1_000L).coerceAtLeast(0L)
        }
    }

    fun submit() {
        if (checking || passcode.isEmpty() || lockoutRemaining > 0L) return
        checking = true
        scope.launch {
            when (val result = attempt(passcode)) {
                is LockPasscodeAttempt.Success -> {
                    checking = false
                    onUnlocked()
                }
                is LockPasscodeAttempt.Wrong -> {
                    checking = false
                    error = true
                    passcode = ""
                    patternDots = emptyList()
                    applyRetryAt(result.retryAtMillis)
                }
                is LockPasscodeAttempt.LockedOut -> {
                    checking = false
                    passcode = ""
                    patternDots = emptyList()
                    applyRetryAt(result.retryAtMillis)
                }
            }
        }
    }

    // The gate centres itself in the space *above* the keyboard and scrolls when
    // that space is shorter than the gate (#642). Without this the column was
    // centred in the whole screen, so a keyboard taller than half of it covered
    // the passcode field and the Unlock button.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(48.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(
                    if (pattern) R.string.locked_pattern_unlock_hint else R.string.locked_unlock_hint
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            if (pattern) {
                PatternPad(
                    dots = patternDots,
                    onDotsChange = {
                        patternDots = it
                        error = false
                    },
                    onFinished = { dots ->
                        if (dots.size < LockPattern.MIN_DOTS) {
                            // Too short to be any saved pattern: not an attempt.
                            patternDots = emptyList()
                        } else {
                            passcode = LockPattern.encode(dots)
                            submit()
                        }
                    },
                    enabled = !checking && lockoutRemaining == 0L,
                    isError = error || lockoutRemaining > 0L
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        lockoutRemaining > 0L -> stringResource(
                            R.string.locked_too_many_attempts,
                            formatLockoutWait(lockoutRemaining)
                        )
                        error -> stringResource(R.string.locked_wrong_pattern)
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            } else {
                OutlinedTextField(
                    value = passcode,
                    onValueChange = {
                        passcode = it
                        error = false
                    },
                    label = { Text(stringResource(R.string.locked_passcode_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    enabled = lockoutRemaining == 0L,
                    isError = error || lockoutRemaining > 0L,
                    supportingText = when {
                        lockoutRemaining > 0L -> {
                            {
                                Text(
                                    stringResource(
                                        R.string.locked_too_many_attempts,
                                        formatLockoutWait(lockoutRemaining)
                                    )
                                )
                            }
                        }
                        error -> {
                            { Text(stringResource(R.string.locked_wrong_passcode)) }
                        }
                        else -> null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { submit() },
                    enabled = passcode.isNotEmpty() && !checking && lockoutRemaining == 0L,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.locked_unlock_button))
                }
            }
        }
    }
}

@Composable
private fun LockedNotesList(
    lockedNotes: List<Note>,
    layout: NotesLayout,
    selection: NoteSelection,
    onNoteClick: (String) -> Unit,
    onRemoveLock: (String) -> Unit,
    onMoveToTrash: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current

    if (lockedNotes.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.Lock,
            title = stringResource(R.string.locked_notes_empty),
            hint = stringResource(R.string.locked_notes_empty_hint)
        )
    } else {
        // One row or tile, whichever layout the Notes list uses (#644): the
        // "Notes list layout" setting applies here too, so the two lists never
        // look like different apps and there is no second toggle to keep in step.
        val noteItem: @Composable (Note, Boolean) -> Unit = { note, tile ->
            LockedNoteRow(
                note = note,
                tile = tile,
                checked = if (selection.active) note.id in selection.ids else null,
                onToggle = { selection.toggle(note.id) },
                onSelect = { selection.start(note.id) },
                onClick = { onNoteClick(note.id) },
                onRemoveLock = { onRemoveLock(note.id) },
                onMoveToTrash = { onMoveToTrash(note.id) },
                onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )
        }
        when (layout) {
            NotesLayout.LIST -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(lockedNotes, key = { it.id }) { note -> noteItem(note, false) }
            }
            // The same adaptive columns and spacing as the Notes list grid.
            NotesLayout.GRID -> LazyVerticalGrid(
                columns = NotesGridCells,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gridItems(lockedNotes, key = { it.id }) { note -> noteItem(note, true) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LockedNoteRow(
    note: Note,
    // A grid tile (#644) rather than a full-width row: a filled card like the
    // Notes list's grid, with room for a second title line and more excerpt.
    tile: Boolean,
    // Null outside a selection; otherwise whether this note is picked (#799).
    checked: Boolean?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onClick: () -> Unit,
    onRemoveLock: () -> Unit,
    onMoveToTrash: () -> Unit,
    onLongPress: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (tile) {
                        // The grid pads and spaces its tiles itself; their
                        // height comes from the fixed line counts below.
                        Modifier
                    } else {
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    }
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
                    onClick = { if (checked != null) onToggle() else onClick() },
                    onLongClick = {
                        onLongPress()
                        // While selecting, a long press picks like a tap does.
                        if (checked != null) onToggle() else menuExpanded = true
                    }
                )
                .padding(12.dp)
                .semantics(mergeDescendants = true) {
                    if (checked != null) selected = checked
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (checked != null) SelectionMark(checked, size = if (tile) 18.dp else 20.dp)
                val title = note.title.ifEmpty { stringResource(R.string.untitled) }
                if (tile) {
                    // Every tile the same height, as in the notes grid (#674):
                    // two title lines and four excerpt lines, blank or not,
                    // and in any script (#756). Lines rather than a dp keep
                    // them even at any font size.
                    GridTileText(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        lines = 2,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (tile) {
                Spacer(Modifier.height(4.dp))
                GridTileText(
                    text = note.excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    lines = 4,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (note.excerpt.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
                leadingIcon = { Icon(Icons.Filled.LockOpen, contentDescription = null) },
                text = { Text(stringResource(R.string.remove_from_locked)) },
                onClick = {
                    menuExpanded = false
                    onRemoveLock()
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
