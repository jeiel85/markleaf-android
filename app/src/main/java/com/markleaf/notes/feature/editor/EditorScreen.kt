package com.markleaf.notes.feature.editor

import android.content.Context
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import android.view.View
import android.widget.Toast
import com.markleaf.notes.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.markleaf.notes.R
import com.markleaf.notes.core.font.SystemFaces
import com.markleaf.notes.core.markdown.CheckedItemOrder
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.FormattingHints
import com.markleaf.notes.core.markdown.HintVisualTransformation
import com.markleaf.notes.core.markdown.MarkdownEditActions
import com.markleaf.notes.core.markdown.MarkdownSyntaxVisualTransformation
import com.markleaf.notes.core.markdown.PreviewLineType
import com.markleaf.notes.core.markdown.SimpleMarkdownPreview
import com.markleaf.notes.core.markdown.markdownSyntaxColors
import com.markleaf.notes.core.markdown.preview.LocalPreviewStrikeCheckedTasks
import com.markleaf.notes.core.markdown.preview.MarkdownPreviewList
import com.markleaf.notes.core.markdown.preview.PreviewCompletedTasksTransformer
import com.markleaf.notes.core.markdown.preview.TocHeading
import com.markleaf.notes.core.markdown.preview.expandSectionsFor
import com.markleaf.notes.core.markdown.preview.extractHeadings
import com.markleaf.notes.core.markdown.preview.findInPreview
import com.markleaf.notes.core.markdown.preview.resolveCollapsedJump
import com.markleaf.notes.core.markdown.preview.visiblePreviewLineIndices
import com.markleaf.notes.core.markdown.preview.visiblePreviewLines
import com.markleaf.notes.core.text.NoteNames
import com.markleaf.notes.core.text.NoteTitles
import com.markleaf.notes.core.text.TitleExtractor
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.NoteViewStateEntity
import com.markleaf.notes.data.repository.LocalNoteLinkRepository
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.repository.LocalTagRepository
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.MarkdownSyntaxVisibility
import com.markleaf.notes.data.settings.OpenNotesAt
import com.markleaf.notes.data.settings.SnippetButton
import com.markleaf.notes.data.sync.LocalNoteLinkResult
import com.markleaf.notes.data.sync.NoteFolderMirror
import com.markleaf.notes.data.sync.localNoteLinkVerdict
import com.markleaf.notes.data.sync.wikilinkTitleMatch
import com.markleaf.notes.data.sync.wikilinkNoteTarget
import com.markleaf.notes.data.sync.resolveLocalNoteLink
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.data.sync.mirrorMetadata
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.lock.ProcessSession
import com.markleaf.notes.util.AttachmentManager
import com.markleaf.notes.util.CompletedHeadingAliases
import com.markleaf.notes.util.SecureScreen
import com.markleaf.notes.util.ExportUtil
import com.markleaf.notes.util.HapticFeedback
import com.markleaf.notes.ui.viewmodel.UntouchedNewNotes
import com.markleaf.notes.util.LocalMarkdownLink
import com.markleaf.notes.util.ExportPdf
import com.markleaf.notes.util.ExportHtml
import com.markleaf.notes.util.ShareNoteUtil
import com.markleaf.notes.widget.WidgetRefresh
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime

internal fun editorSaveTime(
    persistedContent: String,
    content: String,
    openedContent: String?,
    openedUpdatedAt: Instant?,
    now: Instant
): Instant? = when {
    persistedContent == content -> null
    content == openedContent -> openedUpdatedAt ?: now
    else -> now
}

internal fun editorNeedsMirrorRetry(
    syncFolderConfigured: Boolean,
    locked: Boolean,
    lastImportedAt: Instant?,
    updatedAt: Instant
): Boolean = syncFolderConfigured && !locked && lastImportedAt != updatedAt

/**
 * Whether [row], read back from Room, is still the save that wrote [written].
 * Room keeps milliseconds and `Instant.now()` carries more, so the two are
 * never equal as they stand.
 */
internal fun isSameSave(row: Note, written: Note): Boolean =
    row.updatedAt.toEpochMilli() == written.updatedAt.toEpochMilli()

/**
 * In: the text on screen, the text the editor and the database last *agreed*
 * on (loaded, last saved, or last adopted), and the text the note's row holds
 * now. Out: the text to put on screen, or null to leave it alone (#428).
 *
 * The whole decision is [onScreen] != [agreed]: that is the window where the
 * user has typed and the save debounce hasn't fired yet, and adopting there
 * would delete keystrokes they can still see. Their edit wins and is written on
 * the next save exactly as it would have been — at the cost of not showing the
 * imported version until they leave the note, which is what happens today for
 * every case, typing or not.
 *
 * Pure, and separate from the effect that runs it, for the same reason
 * [editorSaveTime] is: the ordering contract is the part worth testing, and it
 * needs neither a database nor a composition to state.
 */
internal fun editorLiveRefreshText(
    onScreen: String,
    agreed: String?,
    incoming: String?
): String? = when {
    // The note is gone (deleted forever elsewhere). Blanking the screen is not
    // this function's call to make; leaving is handled where navigation is.
    incoming == null -> null
    // An import that *empties* the note is not adopted, and this is the one
    // rule here that isn't about typing. #405 discards a note left blank when
    // the editor closes — `repo.deleteForever`, plus its attachments and its
    // file in the sync folder. That rule can't tell "the user cleared this"
    // from "the folder said it was empty", so adopting an empty version would
    // turn one emptied file into a permanent delete of the note on the way out.
    // Leaving the text on screen is exactly what happens today for every
    // import, so this is never worse than the behaviour it replaces.
    incoming.isEmpty() -> null
    // Already on screen: our own save coming back, or a change to something
    // other than the text — a `lastImportedAt` stamp, a retitle, a pin.
    incoming == onScreen -> null
    // Nothing has been loaded yet, so there is nothing to compare against.
    agreed == null -> null
    // Unsaved local edit in progress.
    onScreen != agreed -> null
    else -> incoming
}

/**
 * Input: the `<details>` ids toggled away from their parsed default. Output: an
 * `ArrayList<Int>` the saved-instance-state bundle accepts, and back.
 *
 * Spelled out instead of relying on the automatic saver because that one accepts
 * a `Set` only when its runtime class happens to be `Serializable`, and a class
 * that is not would fail at the first rotation instead of here (#499).
 */
private val toggledSectionIdsSaver: Saver<Set<Int>, ArrayList<Int>> = Saver(
    save = { ArrayList(it) },
    restore = { it.toSet() }
)

/** The production settings repository — the process-wide DataStore singleton. */
@Composable
private fun rememberAppSettingsRepository(): AppSettingsRepository {
    val context = LocalContext.current
    return remember(context) { AppSettingsRepository(context.applicationContext) }
}

/**
 * The editor, in the note's own background colour when it has one (#618).
 *
 * The colour is applied here, around the whole screen, rather than inside it:
 * the screen's own menus, sheets and dialogs then take the same colours as the
 * page they open over, instead of the app's text colour on the note's page or
 * the other way round. It is read from the row, so a colour set in the screen
 * or arriving from the folder shows as soon as it is stored. The note's own
 * font (#692) is applied the same way, inside the colour.
 */
@Composable
fun EditorScreen(
    noteId: String? = null,
    onBack: () -> Unit,
    onNavigateToNote: (String) -> Unit = {},
    settingsRepository: AppSettingsRepository = rememberAppSettingsRepository(),
    hostScope: CoroutineScope = rememberCoroutineScope(),
    openForAppend: Boolean = false,
    initialFindQuery: String = ""
) {
    val context = LocalContext.current
    val lookFlow = remember(noteId) {
        noteId?.let { id ->
            LocalNoteRepository(AppDatabase.getInstance(context)).observeNote(id)
                .map { it?.backgroundColor to it?.fontFamily }
        } ?: flowOf(null to null)
    }
    val look by lookFlow.collectAsState(initial = null to null)
    // A note without its own colour takes the default one, if set (#699).
    val defaultColor by remember(settingsRepository) {
        settingsRepository.settings.map { it.defaultNoteColor }
    }.collectAsState(initial = null)
    NoteColorTheme(look.first ?: defaultColor) {
        NoteFontTheme(look.second) {
            EditorScreenContent(
                noteId = noteId,
                onBack = onBack,
                onNavigateToNote = onNavigateToNote,
                settingsRepository = settingsRepository,
                hostScope = hostScope,
                openForAppend = openForAppend,
                initialFindQuery = initialFindQuery
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreenContent(
    noteId: String? = null,
    onBack: () -> Unit,
    onNavigateToNote: (String) -> Unit = {},
    // Injectable for the same reason [AppSettingsRepository] takes a DataStore
    // (#158): the production `preferencesDataStore` delegate caches one instance
    // per JVM, so a Robolectric test cannot put the real store into a chosen
    // state. Composing this screen with a setting turned off is what the golden
    // for "Show formatting button" needs (#331) — the row is *not mounted* when
    // it is off, so nothing below screen level can show that it left no gap.
    settingsRepository: AppSettingsRepository = rememberAppSettingsRepository(),
    // Where the empty-note cleanup below launches its delete from. It has to be
    // a scope that outlives *this* composable, not the `rememberCoroutineScope()`
    // declared further down — that one is cancelled as part of the same teardown
    // that fires the DisposableEffect's onDispose, which races the delete against
    // its own cancellation. The caller passes down a scope tied to an ancestor
    // (the NavHost); the default here only covers tests and previews that never
    // exercise disposal.
    hostScope: CoroutineScope = rememberCoroutineScope(),
    // Opened by the "Today's note" shortcut (#481): the note is for adding to,
    // so it opens in edit mode with the caret at its end and the keyboard up,
    // whatever "Open notes at" and "Open notes in preview" say. Only the first
    // load reads it; a recreation keeps the mode and caret it came back with.
    openForAppend: Boolean = false,
    // The search term a note opened from Search starts Find with (#553), as if
    // the reader had opened Find and typed it. Only the first load reads it,
    // like the opening mode; see initialFindTerm for what it narrows to.
    initialFindQuery: String = ""
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val db = remember { AppDatabase.getInstance(context) }
    val viewStateDao = remember { db.noteViewStateDao() }
    // Last-known position of the surface that is not on screen, kept in memory
    // instead of reading the row back on every debounced save (#262). Seeded
    // from the persisted row when the note loads, so the first write still
    // preserves the other surface's value.
    var lastCaretOffset by remember(noteId) { mutableStateOf<Int?>(null) }
    var lastPreviewIndex by remember(noteId) { mutableStateOf<Int?>(null) }
    val repo = remember { LocalNoteRepository(db) }
    val tagRepo = remember { LocalTagRepository(db) }
    val linkRepo = remember { LocalNoteLinkRepository(db) }
    val appSettings by settingsRepository.settings.collectAsState(initial = AppSettings())
    val coroutineScope = rememberCoroutineScope()

    var editorState by remember(noteId) { mutableStateOf(TextFieldValue("")) }
    var openedContent by remember(noteId) { mutableStateOf<String?>(null) }
    var openedUpdatedAt by remember(noteId) { mutableStateOf<Instant?>(null) }
    // The text the editor and the database last agreed on — what was loaded,
    // what was last saved from here, or the last version adopted from the sync
    // folder. It is the only thing that tells "the row changed under me" apart
    // from "I changed it", which is what the live refresh below turns on (#428).
    var syncedContent by remember(noteId) { mutableStateOf<String?>(null) }
    // Guards the next onValueChange against a keyboard resending its own
    // pre-continuation copy of the text one callback behind Markleaf's own edit
    // (#447) — see MarkdownEditActions.applyAutoContinuation.
    var autoContinuationGuard by remember(noteId) {
        mutableStateOf<MarkdownEditActions.AutoContinuationResult?>(null)
    }
    // Per open note, and dropped when the screen leaves: Markleaf keeps no
    // on-disk edit history, so this is a way back from the edit you just made,
    // not a version store (#360).
    val undoHistory = remember(noteId) { EditorUndoHistory() }
    val titleSource = appSettings.noteTitleSource
    // Whether this visit opened the note the new-note flow had just made, so its
    // file name may still follow the title under "Keep file names" (#429, see
    // keepsFileName). Saveable and only ever set, never cleared, by the load:
    // after a rotation the reload sees a note that has been saved, and must not
    // freeze the name halfway through the first line. Coming back to this screen
    // with Back, from a linked note or another app, is the same visit and keeps
    // the exemption on purpose; it ends once the screen is closed. Ending it on
    // ON_STOP instead would also end it when the app is merely backgrounded,
    // and a pause like that is the half-typed title this is here to avoid.
    var createdThisVisit by rememberSaveable(noteId) { mutableStateOf(false) }
    // Under the File name title rule (D088): the note's stored name, kept in step
    // with the row so a rename that arrived from the folder shows here, and
    // whether it was named on this visit — from then on the name stops following
    // the first line, even on the visit that created the note.
    var storedName by rememberSaveable(noteId) { mutableStateOf("") }
    var namedThisVisit by rememberSaveable(noteId) { mutableStateOf(false) }
    // The note's own background colour (#618), kept in step with the row so a
    // colour that arrived from the folder is what the picker opens on.
    var noteColor by rememberSaveable(noteId) { mutableStateOf<String?>(null) }
    var isPickingColor by rememberSaveable(noteId) { mutableStateOf(false) }
    // The note's own font (#692), kept in step with the row like the colour.
    var noteFont by rememberSaveable(noteId) { mutableStateOf<String?>(null) }
    var isPickingFont by rememberSaveable(noteId) { mutableStateOf(false) }
    var isPickingTags by rememberSaveable(noteId) { mutableStateOf(false) }
    // Whether the note lives in Locked notes, for the padlock in the top bar
    // (#646) and for leaving "Move to Locked" out of the menu (#648). Follows
    // the row, like the colour above. Saveable so that SecureScreen is there from
    // the first frame after a rotation, which already shows the saved name.
    var noteLocked by rememberSaveable(noteId) { mutableStateOf(false) }
    if (noteLocked) SecureScreen()
    var showSetPasscodePrompt by remember { mutableStateOf(false) }
    // Whether the note was outside Locked notes when this editor first showed
    // it; null until its row has been read. Saveable, because it has to outlive
    // this editor leaving the screen: after A -> [[B]] -> [[A]], the first A
    // waits under B, and a lock made in the second A must still close it.
    var openedUnlocked by rememberSaveable(noteId) { mutableStateOf<Boolean?>(null) }
    val closeEditor by rememberUpdatedState(onBack)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // An editor that opened a note as an ordinary one closes when the note is
    // locked: by Move to Locked here (#648), by another editor of the same note
    // further up the back stack, or by the list pane beside it. A locked note
    // is reached through Locked notes, behind the passcode (#158). An editor
    // opened from there read the note as locked from the start and stays.
    // Not gated on the load, so an editor returned to by Back leaves at once.
    LaunchedEffect(noteId) {
        if (noteId == null) return@LaunchedEffect
        repo.observeNote(noteId).map { it?.locked }.distinctUntilChanged().collect { locked ->
            if (locked == null) return@collect
            noteLocked = locked
            val unlockedAtOpen = openedUnlocked
            if (unlockedAtOpen == null) {
                openedUnlocked = !locked
            } else if (unlockedAtOpen && locked) {
                closeEditor()
            }
        }
    }
    // Renaming and the body's autosave each read the row and write it back
    // whole, so one running in the other's suspension (a slow SAF write, a
    // duplicate-name check) would write back a stale copy — the rename undoing
    // keystrokes just saved, or a save undoing the rename. One at a time (D088).
    val renameOrSaveLock = remember(noteId) { Mutex() }
    // A function, not a value: the debounced saver and the leave handler below
    // keep the lambdas of the composition that made them, and a captured value
    // would stay what it was before the load set createdThisVisit.
    fun nameFollowsBody() = createdThisVisit && !namedThisVisit
    // The persistence behind the debounce gate: reads the note fresh from the
    // DB so a save never clobbers a newer row, then updates the sync mirror
    // when one is configured (#262).
    suspend fun autosave(
        content: String,
        openedContentSnapshot: String? = openedContent,
        openedUpdatedAtSnapshot: Instant? = openedUpdatedAt,
        settingsSnapshot: AppSettings = appSettings,
        updateSyncedState: Boolean = true,
        onRowSaved: suspend () -> Unit = {}
    ) { renameOrSaveLock.withLock {
        val id = noteId ?: return
        // Asked under the lock: a rename that held it until now has just
        // stopped the name from following the body.
        val followsBody = nameFollowsBody()
        val currentNote = repo.getNote(id)
        if (currentNote != null) {
            val saveTime = editorSaveTime(
                currentNote.contentMarkdown,
                content,
                openedContentSnapshot,
                openedUpdatedAtSnapshot,
                Instant.now()
            )
            val syncUri = settingsSnapshot.syncFolderUriOrNull()
            if (saveTime == null && !editorNeedsMirrorRetry(
                    syncUri != null, currentNote.locked, currentNote.lastImportedAt, currentNote.updatedAt
                )) return
            val updatedNote = if (saveTime != null) {
                currentNote.copy(
                    title = NoteTitles.forSave(
                        currentNote.title, content, settingsSnapshot.noteTitleSource, followsBody
                    ),
                    contentMarkdown = content,
                    excerpt = TitleExtractor.generateExcerpt(content, settingsSnapshot.noteTitleSource),
                    updatedAt = saveTime
                )
            } else currentNote
            if (saveTime != null) {
                repo.updateNote(updatedNote)
                // The row now holds what is on screen, so the next emission
                // carrying this text is this write coming back, not news from
                // the folder (#428). Skip when running off-main on
                // EditorPendingSaves during stop/dispose so a tearing-down
                // composition never writes Compose snapshot state from IO;
                // [stopFlush] recognises the stop save when its row arrives.
                if (updateSyncedState) syncedContent = content
                tagRepo.reindexTagsForNote(id, content)
                linkRepo.reindexLinksForNote(id, content)
            }
            onRowSaved()
            syncUri?.let { uri ->
                // Never mirror a locked note to the sync folder — the Locked
                // space is meant to stay on-device, and the mirror writes plain
                // text (#155). Removing the lock re-includes it on the next save.
                if (!updatedNote.locked) {
                    val namedByHand = settingsSnapshot.noteTitleSource.isNamedByHand
                    // Under File name a save keeps the file's name — except when
                    // the note's last write never reached the folder, which may
                    // have been a rename (an unwritable folder, a dropped grant):
                    // that one is redone here, or the old name would be stamped
                    // as in sync and the next import would undo it (D088).
                    val lastWriteMissedFolder = currentNote.lastImportedAt
                        ?.isBefore(currentNote.updatedAt) ?: true
                    var fileName: String? = null
                    val ok = withContext(Dispatchers.IO) {
                        val wrote = NoteFolderMirror.writeNote(
                            appContext,
                            uri,
                            updatedNote,
                            settingsSnapshot.syncFileExtension,
                            settingsSnapshot.mirrorMetadata(),
                            keepsFileName(settingsSnapshot.keepsFileNames, followsBody) &&
                                !(namedByHand && lastWriteMissedFolder)
                        ) { fileName = it }
                        if (wrote) {
                            val attachments = AttachmentManager.filesForNote(appContext, id)
                            if (attachments.isNotEmpty()) {
                                NoteFolderMirror.mirrorAttachments(appContext, uri, id, attachments)
                            }
                        }
                        wrote
                    }
                    if (ok) {
                        // Stamp the synced snapshot so the next reconcile
                        // can distinguish "remote echo" from "remote edit
                        // by another device since this snapshot."
                        // Under File name the note is called what its file is.
                        val kept = if (namedByHand) {
                            fileName?.let { NoteNames.nameTheFolderKept(updatedNote.title, it) }
                        } else null
                        // Re-read: the note may have been reopened and saved
                        // again while the file was written (a leave save no
                        // longer holds up the reload), and writing
                        // `updatedNote` back would undo that save. It stamps
                        // its own write, so this one is skipped then.
                        val fresh = repo.getNote(id)
                        if (fresh != null && isSameSave(fresh, updatedNote)) {
                            repo.updateNote(
                                fresh.copy(
                                    title = kept ?: fresh.title,
                                    lastImportedAt = updatedNote.updatedAt
                                )
                            )
                        }
                    }
                }
            }
            // A single-note widget draws this note's body, so it goes stale the
            // moment the row changes. MainActivity.onPause also refreshes, but
            // pressing Home inside the one-second debounce window runs that
            // refresh *before* this save lands — leaving the old text on the
            // home screen until the next pause. Refreshing here means the widget
            // follows the write rather than racing it (#351).
            //
            // Both kinds, not just the single-note one: this save also moves the
            // note to the top of the recent list the other widget draws, and it
            // loses the same race (#262).
            if (saveTime != null) WidgetRefresh.notesChanged(appContext)
        }
    } }
    // The name being typed into the name field (D088), or null when the field is
    // not being edited. Held here rather than in the field so leaving the screen
    // mid-name still commits it (see the DisposableEffect below).
    var nameDraft by rememberSaveable(noteId) { mutableStateOf<String?>(null) }
    var nameProblem by remember(noteId) { mutableStateOf<NoteNames.Problem?>(null) }
    // Renames the note under the File name rule — the one write in that mode
    // that renames its file. Returns why the name was refused, or null when it
    // was taken (or there was nothing to change).
    suspend fun renameNote(typed: String): NoteNames.Problem? { renameOrSaveLock.withLock {
        val id = noteId ?: return null
        val name = NoteNames.clean(typed)
        val current = repo.getNote(id) ?: return null
        if (name.isEmpty()) return null
        if (name == current.title) {
            // Committing the name the note already has still names it: from
            // here on it stops following the first line.
            namedThisVisit = true
            storedName = name
            return null
        }
        val others = repo.getAllNotes().filter { it.id != id }.map { it.title }
        NoteNames.problemWith(name, others)?.let { return it }
        val renamed = current.copy(title = name, updatedAt = Instant.now())
        repo.updateNote(renamed)
        namedThisVisit = true
        storedName = name
        val syncUri = appSettings.syncFolderUriOrNull()
        // A locked note never reaches the folder (#155), so it has no file to rename.
        if (syncUri != null && !renamed.locked) {
            var fileName: String? = null
            val ok = withContext(Dispatchers.IO) {
                NoteFolderMirror.writeNote(
                    context,
                    syncUri,
                    renamed,
                    appSettings.syncFileExtension,
                    appSettings.mirrorMetadata(),
                    keepFileName = false
                ) { fileName = it }
            }
            if (ok) {
                val kept = fileName?.let { NoteNames.nameTheFolderKept(name, it) }
                // Re-read: an autosave may have stored newer text while the file
                // was written, and writing `renamed` back would undo it. Only the
                // name moves, and the note is stamped in sync only if nothing
                // was saved since — otherwise that save's own write stamps it.
                val fresh = repo.getNote(id) ?: return null
                repo.updateNote(
                    fresh.copy(
                        title = kept ?: name,
                        lastImportedAt = if (fresh.updatedAt == renamed.updatedAt) {
                            renamed.updatedAt
                        } else fresh.lastImportedAt
                    )
                )
                if (kept != null) {
                    storedName = kept
                    WidgetRefresh.notesChanged(context)
                    return NoteNames.Problem.FOLDER_KEPT_ANOTHER
                }
            }
        }
        WidgetRefresh.notesChanged(context)
        return null
    } }
    // Debounced autosave gate: every edit and formatting action bumps it, and
    // it coalesces a burst into one save of the latest text (#262). The save
    // body lives in [autosave] so the timing/ordering contract is testable.
    // Whether the `# ` on screen is the seed this visit put there (#544), rather
    // than text the note held or the folder sent. While it is, the seed stands
    // for the empty note it was put into: autosave stores "", the live refresh
    // weighs "", and the discard treats it as empty (see storedText). Cleared
    // when the live refresh adopts a stored version. Saveable, so a rotation's
    // reload of a still-untouched note does not forget it.
    var seededThisVisit by rememberSaveable(noteId) { mutableStateOf(false) }
    val saver = remember(noteId) {
        DebouncedSaver(
            debounceMillis = SAVE_DEBOUNCE_MS,
            readContent = { storedText(editorState.text, seededThisVisit) },
            save = { content -> autosave(content) }
        )
    }
    var isLoaded by remember(noteId) { mutableStateOf(noteId == null) }
    val view = LocalView.current
    val defaultCompletedHeading = stringResource(R.string.completed_section_default_name)
    val completedHeadingAliases = remember(context) { CompletedHeadingAliases.get(context) }
    val globalCompletedConfig = remember(
        appSettings.autoMoveCompletedTasks,
        appSettings.completedTasksMode,
        appSettings.completedTasksGrouping,
        appSettings.completedTasksHeading,
        appSettings.completedTasksInsertOrder,
        appSettings.collapseCompletedSection,
        defaultCompletedHeading,
        completedHeadingAliases,
        titleSource
    ) {
        CompletedTasksConfig(
            enabled = appSettings.autoMoveCompletedTasks,
            mode = appSettings.completedTasksMode,
            grouping = appSettings.completedTasksGrouping,
            sectionName = appSettings.completedTasksHeading
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: defaultCompletedHeading,
            insertOrder = appSettings.completedTasksInsertOrder,
            collapseInPreview = appSettings.collapseCompletedSection,
            localizedAliases = completedHeadingAliases,
            titleSource = titleSource
        )
    }
    val latestCompletedConfig by rememberUpdatedState(globalCompletedConfig)
    val latestAppSettings by rememberUpdatedState(appSettings)
    val latestIsLoaded by rememberUpdatedState(isLoaded)
    var pendingStrikeAnimated by remember(context) { mutableStateOf(isSystemAnimatorEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        pendingStrikeAnimated = isSystemAnimatorEnabled(context)
    }
    val pendingTaskController = remember(noteId) {
        PendingTaskMoveController(
            scope = coroutineScope,
            readMarkdown = { editorState.text },
            readConfig = { latestCompletedConfig },
            readSyncParentTasks = { latestAppSettings.syncParentTasks },
            readMoveCheckedToBottom = { latestAppSettings.moveCheckedItemsToBottom },
            commitText = { next ->
                undoHistory.beginNewStep()
                editorState = editorState.copy(text = next)
                if (latestIsLoaded) saver.requestSave()
            },
            onTaskMoved = { targetHeading ->
                announceCompletedTaskMove(
                    view,
                    context.getString(R.string.completed_task_moved_announcement, targetHeading)
                )
            }
        )
    }
    val stopFlush = remember(noteId) { StopFlush() }
    // Whether leaving this note right now would discard it (#405): loaded, with
    // nothing in it, and never given a name. A function for the same reason as
    // nameFollowsBody above, and one function so that the leave handler below
    // and the record for a killed process (#768) cannot come to disagree.
    fun leavingWouldDiscard(): Boolean {
        val pendingName = nameDraft?.let(NoteNames::clean)?.takeIf { it.isNotEmpty() }
        // A note given a name is kept even with nothing in it: under File
        // name an empty file with a name is a note (D088). Named on this
        // visit, or on an earlier one — then the stored name is no longer
        // following the body, and is not the "Untitled" an empty body gives.
        val namedBefore = appSettings.noteTitleSource.isNamedByHand && !nameFollowsBody() &&
            storedName.isNotBlank() &&
            storedName != TitleExtractor.extractTitle("", appSettings.noteTitleSource)
        val named = namedThisVisit || pendingName != null || namedBefore
        return noteId != null && isLoaded && !named && isEmptyNoteText(editorState.text, seededThisVisit)
    }
    // A locked note's editor is not restored after the process ends, and a name
    // still being typed would go with it. An ordinary note's draft is restored, so
    // it is left alone rather than naming the file halfway through.
    // Pending Preview task moves are always flushed on ON_STOP so backgrounding
    // never drops a checked task still in its 1 s cancellation window (#776).
    LifecycleEventEffect(Lifecycle.Event.ON_START) { stopFlush.onStarted() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        val flushed = pendingTaskController.flushAll()
        val id = noteId
        if (flushed && id != null && isLoaded && !leavingWouldDiscard()) {
            val textToSave = storedText(editorState.text, seededThisVisit)
            stopFlush.onFlushed(textToSave)
            val openedContentSnap = openedContent
            val openedUpdatedAtSnap = openedUpdatedAt
            val settingsSnap = appSettings
            EditorPendingSaves.launch(id) { rowSaved ->
                try {
                    val current = repo.getNote(id) ?: return@launch
                    if (!current.trashed) {
                        autosave(
                            content = textToSave,
                            openedContentSnapshot = openedContentSnap,
                            openedUpdatedAtSnapshot = openedUpdatedAtSnap,
                            settingsSnapshot = settingsSnap,
                            updateSyncedState = false,
                            onRowSaved = rowSaved
                        )
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Log.w("EditorScreen", "flush save on stop failed", error)
                }
            }
        }
        val pendingName = nameDraft?.let(NoteNames::clean)?.takeIf { it.isNotEmpty() }
        if (noteLocked && isLoaded && pendingName != null) hostScope.launch { renameNote(pendingName) }
    }
    // #768: the discard below runs when this screen closes, and a process killed
    // with it open — force-stopped from the recent apps — never closes it. A
    // note typed into and cleared again then came back as a blank "Untitled"
    // row on the next start. So while this screen holds a note it would
    // discard, the note is on record, and the next start of the app looks at it
    // again (NoteLeftEmpty). Off the record as soon as there is something to
    // keep, so a note with text in it is never the one looked at.
    LaunchedEffect(noteId) {
        val id = noteId ?: return@LaunchedEffect
        snapshotFlow { leavingWouldDiscard() }
            .distinctUntilChanged()
            .collect { heldEmpty ->
                // The list's half of it (#782), before the settings write: Back
                // may come right after the last character is cleared.
                if (heldEmpty) UntouchedNewNotes.heldEmpty(id) else UntouchedNewNotes.notHeldEmpty(id)
                if (heldEmpty) {
                    settingsRepository.setNoteHeldEmpty(id)
                } else {
                    settingsRepository.clearNoteHeldEmpty(id)
                }
            }
    }
    // #405: a note that is left with nothing in it -- never typed into, or
    // typed into and then cleared back out -- has nothing worth keeping, so
    // it is removed instead of sitting in the list as a blank row. Gated on
    // isLoaded so a note whose real content has not finished loading yet is
    // never mistaken for an empty one. DisposableEffect(noteId) reruns only
    // when noteId itself changes, which for this screen means this note's
    // visit is actually ending -- the back icon, system back, and switching
    // to a different note all remove this composable from composition.
    //
    // The row is re-read fresh rather than trusted to a flag this screen set
    // earlier: a first version gated this on a `wasSentToTrash` boolean set
    // only by this file's own delete-confirm dialog, which a review caught
    // missing every OTHER way a note's disposition can change out from under
    // an open editor -- archiving, locking, or trashing the same note from
    // the tablet's list pane, which sits open beside this one in the
    // two-pane layout and reaches NotesViewModel directly, never touching
    // this screen at all. Checking the note's own persisted flags instead
    // covers every such surface by construction, present and future, rather
    // than one flag per action that happens to also navigate away.
    DisposableEffect(noteId) {
        onDispose {
            // Flush any queued Preview checkbox moves before reading
            // saver.hasPendingSave and editorState.text on exit (#776).
            pendingTaskController.flushAll()
            val id = noteId
            // A name still being typed is committed on the way out, like the body.
            val pendingName = nameDraft?.let(NoteNames::clean)?.takeIf { it.isNotEmpty() }
            val renameJob = if (id != null && isLoaded && pendingName != null) {
                hostScope.launch {
                    try {
                        renameNote(pendingName)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Log.w("EditorScreen", "rename on leave failed", error)
                    }
                }
            } else {
                null
            }
            // Text typed inside the autosave's debounce is saved on the way
            // out: leaving cancels the debounced save that would have stored
            // it (#655). On EditorPendingSaves, after the rename launched
            // above, so it is the same save the debounce would have made.
            // Not into a note that went to the trash meanwhile —
            // that would write its file back to a synced folder.
            val unsavedText = if (id != null && isLoaded && saver.hasPendingSave) {
                // A rotation stops the app first, and that save may hold this
                // very text; queued twice, the reload would wait for both.
                storedText(editorState.text, seededThisVisit)
                    .takeUnless { stopFlush.alreadySaves(it) }
            } else {
                null
            }
            val openedContentSnap = openedContent
            val openedUpdatedAtSnap = openedUpdatedAt
            val settingsSnap = appSettings
            suspend fun saveOnLeave(leftId: String, text: String, onRowSaved: suspend () -> Unit = {}) {
                // Whether the name still follows the body is only known once
                // the rename has run: asked before it, the save would put the
                // first line back over the name just typed.
                renameJob?.join()
                val current = repo.getNote(leftId) ?: return
                if (!current.trashed) {
                    autosave(
                        content = text,
                        openedContentSnapshot = openedContentSnap,
                        openedUpdatedAtSnapshot = openedUpdatedAtSnap,
                        settingsSnapshot = settingsSnap,
                        updateSyncedState = false,
                        onRowSaved = onRowSaved
                    )
                }
            }
            val discarding = leavingWouldDiscard()
            // A note this visit keeps is listed now, even if what it holds
            // looks like an untouched "+" note — a name typed as "Untitled".
            if (id != null && isLoaded && !discarding) UntouchedNewNotes.release(id)
            if (id != null && unsavedText != null && !discarding) {
                EditorPendingSaves.launch(id) { rowSaved ->
                    try {
                        saveOnLeave(id, unsavedText, rowSaved)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Log.w("EditorScreen", "save on leave failed", error)
                    }
                }
            }
            if (id != null && discarding) {
                hostScope.launch {
                    // Best-effort cleanup: a failure here (a revoked SAF grant
                    // on the sync folder, a disk error) must not crash the
                    // app over a note the user was not even trying to save.
                    // CancellationException is rethrown rather than swallowed
                    // -- that one is how structured concurrency itself works,
                    // not a failure to log.
                    try {
                        val current = repo.getNote(id)
                        val hasDeliberateDisposition = current != null && (
                            current.trashed || current.archived || current.locked || current.pinned
                        )
                        // current.lastImportedAt lands equal to current.updatedAt in
                        // exactly two places: MirrorImport, when a file's body is
                        // copied in over this note, and this screen's own autosave,
                        // once a mirrored-out write is confirmed. Either way, the
                        // last thing to touch this row's content was a confirmed
                        // state, not this visit typing and clearing it -- so a blank
                        // result here is not this visit's doing to discard (#443).
                        // An emptied import looks identical to a never-touched or
                        // hand-cleared note from inside the editor; this is the one
                        // signal that tells them apart without trusting a clock.
                        val blanknessIsConfirmedElsewhere = current != null &&
                            current.lastImportedAt != null &&
                            current.lastImportedAt == current.updatedAt
                        if (current != null && !hasDeliberateDisposition && !blanknessIsConfirmedElsewhere) {
                            // Sequential, deliberately: an earlier version ran
                            // these three concurrently via a nested
                            // `coroutineScope { launch {...} }` to match
                            // TrashScreen's own delete-forever flow, and that
                            // made EditorDiscardsBlankNoteTest /
                            // EditorDiscardsClearedNoteTest genuinely flaky
                            // (reproduced locally: 2 of 5 runs failed,
                            // alternating which one) -- composeRule.waitForIdle()
                            // does not reliably wait out a child launch nested
                            // inside another launch the way it does hostScope's
                            // own direct suspension points. Correctness over a
                            // minor latency win.
                            repo.deleteForever(id)
                            withContext(Dispatchers.IO) {
                                AttachmentManager.deleteAllForNote(context, id)
                            }
                            appSettings.syncFolderUriOrNull()?.let { uri ->
                                withContext(Dispatchers.IO) {
                                    NoteFolderMirror.deleteNote(context, uri, id, appSettings.mirrorMetadata())
                                }
                            }
                            WidgetRefresh.notesChanged(context)
                        } else {
                            // Kept after all (pinned, locked, ...): listed.
                            UntouchedNewNotes.release(id)
                            if (unsavedText != null) {
                                // A blank note that is kept is still saved as
                                // cleared, as the debounce would have done. The
                                // row was read before this save, so a save can
                                // never make a discarded note look kept.
                                saveOnLeave(id, unsavedText)
                            }
                        }
                        // Deleted or kept, the note has been dealt with, so it
                        // comes off the record for a killed process (#768).
                        // Only here: a discard that never ran, or failed part
                        // way, leaves the note for the next start to look at.
                        settingsRepository.clearNoteHeldEmpty(id)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        // Still there after all: not hidden until a restart.
                        UntouchedNewNotes.release(id)
                        if (BuildConfig.DEBUG) {
                            Log.d("EditorScreen", "empty-note discard failed for $id", error)
                        }
                    }
                }
            }
        }
    }
    var shouldRequestEditorFocus by remember(noteId) { mutableStateOf(noteId == null) }
    // Every edit path in this screen writes to [editorState], so the history
    // watches that one value rather than being pushed to from each call site —
    // an edit path added later is undoable without being wired up by hand.
    // [EditorUndoHistory.record] ignores values that carry no text change, so
    // the step a restore puts back does not become a step of its own.
    LaunchedEffect(noteId) {
        snapshotFlow { editorState }.collect { undoHistory.record(it) }
    }
    val restoreFromHistory: (TextFieldValue?) -> Unit = { restored ->
        if (restored != null) {
            pendingTaskController.cancelAll()
            HapticFeedback.light(context)
            editorState = restored
            shouldRequestEditorFocus = true
            // The autosave gate reads the live text when it fires, so the
            // restored version is what reaches the row — an undo the note is
            // not saved with would be no undo at all.
            if (isLoaded) saver.requestSave()
        }
    }
    val performUndo = { restoreFromHistory(undoHistory.undo()) }
    val performRedo = { restoreFromHistory(undoHistory.redo()) }
    // Every edit the app makes on the user's behalf — a formatting action, a
    // completion, a replace, a checkbox tap — goes through here rather than
    // assigning [editorState] directly. From the value stream alone a two-
    // character insertion is indistinguishable from two keystrokes, so without
    // the marker the next keystroke merges into the action and one undo takes
    // back both (#360).
    val applyEdit: (TextFieldValue) -> Unit = { next ->
        undoHistory.beginNewStep()
        editorState = next
    }
    // Grey example words in empty markers (#627); see [FormattingHints]. They
    // follow the text on their own, so no edit path has to clear them.
    var formattingHints by remember(noteId) { mutableStateOf<FormattingHints?>(null) }
    LaunchedEffect(noteId) {
        snapshotFlow { editorState.text }.collect { text ->
            formattingHints = formattingHints?.rebasedTo(text)
        }
    }
    val editorFocusRequester = remember(noteId) { FocusRequester() }
    // Saveable, unlike the rest of this screen's transient state: rotating the
    // phone recreates the activity, and a note that was in Preview came back in
    // Edit because the load below decided the mode afresh (#499).
    var isPreviewMode by rememberSaveable(noteId) { mutableStateOf(false) }
    // Whether the load below has already chosen how this note opens — the
    // setting-driven mode and the "open notes at" scroll. It is what tells a
    // first open apart from a recreation: after a rotation the load runs again
    // from the database, and letting it choose again would overwrite the mode
    // and the preview position the reader was actually in (#499).
    var openingModeDecided by rememberSaveable(noteId) { mutableStateOf(false) }
    // Where the caret was in an editor opened for appending (#481), kept across
    // a recreation. Without it the reload after a rotation put the caret back
    // at the end and the keyboard back up, over wherever the reader had moved
    // it (#516 review). Other notes reload at their "Open notes at" position,
    // as they always have; only this one opens somewhere the settings don't say.
    var appendCaret by rememberSaveable(noteId) { mutableStateOf<Int?>(null) }
    // True when the settings read timed out and the note opened on defaults.
    // The position recorder consults it — see [recordsPosition] (#204).
    var openedOnFallbackSettings by remember(noteId) { mutableStateOf(false) }
    var isFocusMode by remember(noteId) { mutableStateOf(false) }
    var isFormattingExpanded by remember(noteId) { mutableStateOf(false) }
    var showDeleteConfirm by remember(noteId) { mutableStateOf(false) }

    val previewListState = rememberLazyListState()
    // Where the preview was scrolled the last time it was left for the editor.
    // The list keeps its position between visits, so "the reader scrolled" can
    // only mean "differently from this" (#464) — see caretOffsetForPreviewPosition.
    var lastLeftPreviewAt by remember(noteId) { mutableStateOf(PreviewScroll.Top) }
    // A caret move asked for on leaving Preview, until the effect below has acted on it (#464).
    var pendingPreviewCaret by remember(noteId) { mutableStateOf<PendingCaret?>(null) }
    val imeInsets = WindowInsets.ime
    val imeDensity = LocalDensity.current
    // Read by the keyboard-follow effect below (#542): only a keyboard raised
    // for the note body should move its caret, not one for find or a dialog.
    var isEditorFocused by remember(noteId) { mutableStateOf(false) }
    // True for the few frames stepCaretAwayAndBack takes: the caret and its handle
    // are drawn transparent, so the step a character away and back is not seen.
    var isCaretStepping by remember(noteId) { mutableStateOf(false) }
    var showInfo by remember(noteId) { mutableStateOf(false) }
    var showOutline by remember(noteId) { mutableStateOf(false) }
    var pendingPreviewScroll by remember(noteId) { mutableStateOf<PreviewScrollRequest?>(null) }
    // Not before the note has loaded: a recreated screen can come back already
    // in Preview (#499), and parsing the still-empty text then would record "no
    // `<details>` sections" as the baseline the toggle set below is compared
    // with, wiping the restored toggles the moment the real text arrived.
    val shouldPreparePreview = isLoaded && (isPreviewMode || showOutline)
    val previewLines = remember(editorState.text, shouldPreparePreview, globalCompletedConfig) {
        if (shouldPreparePreview) {
            PreviewCompletedTasksTransformer.transform(
                markdown = editorState.text,
                parsedLines = SimpleMarkdownPreview.parse(editorState.text),
                config = globalCompletedConfig
            )
        } else {
            emptyList()
        }
    }
    // `<details>` sections toggled away from their parsed default (#403) —
    // see `visiblePreviewLines`'s own doc for why this is a delta rather than
    // the absolute collapsed set. Reset per note like the rest of this
    // screen's transient UI state.
    //
    // Saveable because the preview scroll position is: the list index kept
    // across a rotation (#499) counts the rows that are *visible*, so restoring
    // it against a different set of open sections would land on another row.
    var toggledSectionIds by rememberSaveable(noteId, stateSaver = toggledSectionIdsSaver) {
        mutableStateOf<Set<Int>>(emptySet())
    }
    // Non-completed `<details>` blocks receive positional ids (0, 1, ...) on
    // every reparse, so inserting, removing, or reordering a `<details>` block
    // reassigns neighbours' ids out from under the toggle set (#407). Completed
    // sections carry stable ids derived from their owning heading, so creating
    // or removing a Completed section elsewhere keeps already-expanded Completed
    // sections open while pruning any stale ids.
    val currentDetailsSignature = remember(previewLines) {
        previewLines
            .filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY && !it.isCompletedSection }
            .map { it.text to it.extra }
    }
    val currentCompletedDefaults = remember(previewLines) {
        previewLines
            .filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY && it.isCompletedSection }
            .mapNotNull { line -> line.collapsibleId?.let { id -> id to line.extra } }
            .toMap()
    }
    var lastSeenDetailsSignature by remember(noteId) {
        mutableStateOf<List<Pair<String, String?>>?>(null)
    }
    var lastSeenCompletedDefaults by remember(noteId) {
        mutableStateOf<Map<Int, String?>?>(null)
    }
    if (shouldPreparePreview) {
        var nextToggled = toggledSectionIds
        if (currentDetailsSignature != lastSeenDetailsSignature) {
            if (lastSeenDetailsSignature != null) {
                nextToggled = nextToggled.filterTo(LinkedHashSet()) { it in currentCompletedDefaults }
            }
            lastSeenDetailsSignature = currentDetailsSignature
        }
        if (currentCompletedDefaults != lastSeenCompletedDefaults) {
            val previousCompleted = lastSeenCompletedDefaults
            if (previousCompleted != null) {
                nextToggled = nextToggled.filterTo(LinkedHashSet()) { id ->
                    if (id in previousCompleted || id in currentCompletedDefaults) {
                        id in currentCompletedDefaults && previousCompleted[id] == currentCompletedDefaults[id]
                    } else {
                        true
                    }
                }
            }
            lastSeenCompletedDefaults = currentCompletedDefaults
        }
        if (nextToggled != toggledSectionIds) {
            toggledSectionIds = nextToggled
        }
    }
    // What is actually on screen with that toggle state applied. The outline
    // and the jump-to-end button both compute a LazyColumn item index, and
    // MarkdownPreviewList lays out this same filtered list (recomputed there
    // from the same inputs) — a heading or the note's last row inside a
    // currently-collapsed section is not a jump target until it is expanded.
    val visibleLines = remember(previewLines, toggledSectionIds) {
        visiblePreviewLines(previewLines, toggledSectionIds)
    }
    val tocHeadings = remember(visibleLines) { extractHeadings(visibleLines) }
    // Which line becomes the title is a user setting (#280); it keys every
    // derivation below so flipping it re-titles the open note straight away.
    // Under File name it is the stored name instead, except while a new note's
    // name still follows its first line (D088).
    val followsBodyNow = nameFollowsBody()
    val currentTitle = remember(editorState.text, noteId, titleSource, storedName, followsBodyNow) {
        if (noteId == null) "" else NoteTitles.forSave(storedName, editorState.text, titleSource, followsBodyNow)
    }
    val backlinksFlow = remember(currentTitle, noteId) {
        linkRepo.observeBacklinks(currentTitle, noteId.orEmpty())
    }
    val backlinks by backlinksFlow.collectAsState(initial = emptyList())
    val editorStats = remember(editorState.text) { computeStats(editorState.text) }
    val editorStatsText = stringResource(
        R.string.editor_stats_format,
        editorStats.words,
        editorStats.chars,
        editorStats.readMinutes
    )

    var isFindOpen by remember(noteId) { mutableStateOf(false) }
    /** Which mode the find bar was opened in; see the find match lists (#417). */
    var findOpenedInPreview by remember(noteId) { mutableStateOf(false) }
    /** Set when Find opens, cleared once the bar has taken focus; see FindBar's focusOnShow. */
    var findFocusPending by remember(noteId) { mutableStateOf(false) }
    /** Bumped after each preview find step; see the preview find effect (#417). */
    var findRevealKey by remember(noteId) { mutableIntStateOf(0) }
    var findQuery by remember(noteId) { mutableStateOf("") }
    var findIndex by remember(noteId) { mutableStateOf(0) }
    var replaceQuery by remember(noteId) { mutableStateOf("") }

    // Wikilink autocomplete: when the user has typed `[[query` without
    // closing it on the same line, surface matching note titles.
    val allNotes by repo.observeNotes().collectAsState(initial = emptyList())
    val wikilinkQuery by remember {
        derivedStateOf { detectWikilinkQuery(editorState) }
    }
    val wikilinkSuggestions = remember(wikilinkQuery, allNotes, noteId) {
        val q = wikilinkQuery ?: return@remember emptyList()
        val needle = q.lowercase()
        allNotes
            .filter { it.id != noteId && it.title.isNotBlank() }
            .filter { needle.isEmpty() || it.title.lowercase().contains(needle) }
            .take(MAX_WIKILINK_SUGGESTIONS)
    }

    // Tag autocomplete: when the cursor sits inside an in-progress `#tag`,
    // surface existing tags. Mirrors the wikilink dropdown but keyed off `#`
    // with TagParser's rules (see detectTagQuery) so URL fragments and `##`
    // never trigger it.
    val allTags by tagRepo.observeVisibleTags().collectAsState(initial = emptyList())
    val tagQuery by remember {
        derivedStateOf { detectTagQuery(editorState) }
    }
    val tagSuggestions = remember(tagQuery, allTags) {
        val q = tagQuery ?: return@remember emptyList()
        val needle = q.lowercase()
        val names = allTags.map { it.name }.distinct()
        val matches = names.filter { needle.isEmpty() || it.contains(needle) }
        // Prefix matches first, then substring matches; never re-suggest the
        // exact tag the user has already finished typing.
        (matches.filter { it.startsWith(needle) } + matches.filterNot { it.startsWith(needle) })
            .filter { it != needle }
            .take(MAX_TAG_SUGGESTIONS)
    }
    val quickInsertQuery by remember {
        derivedStateOf { detectQuickInsertQuery(editorState) }
    }
    // The date as the user's Date format writes it (#617), read at the moment of
    // inserting so a note kept open past midnight gets the new day.
    val appLocale = LocalConfiguration.current.locales[0]
    val formatDate: (LocalDateTime) -> String = { dateTime ->
        formatInsertedDate(
            dateTime = dateTime,
            style = appSettings.dateInsertStyle,
            customPattern = appSettings.dateInsertPattern,
            locale = appLocale,
            is24Hour = DateFormat.is24HourFormat(context)
        )
    }
    // Whether a recorder app takes the hand-off (#619); read once per screen.
    val canRecordAudio = remember { RecordAudioContract.isAvailable(context) }
    // What Today's date inserts, shown beside it in the `/` menu and the panel (#667).
    val dateExample = formatDate(LocalDateTime.now())
    val allQuickInsertItems = quickInsertDisplayItems(dateExample = dateExample)
        .filter { canRecordAudio || it.command != QuickInsertCommand.RECORD }
    // Where the `/` sat when the user closed the panel with its close button
    // (#669). The panel stays closed while the same `/` is being typed after,
    // and comes back for the next one; it is not a setting.
    var quickInsertDismissedAt by remember(noteId) { mutableStateOf<Int?>(null) }
    LaunchedEffect(quickInsertQuery?.start) {
        if (quickInsertQuery?.start != quickInsertDismissedAt) quickInsertDismissedAt = null
    }
    val quickInsertItems = remember(quickInsertQuery, allQuickInsertItems, quickInsertDismissedAt) {
        val query = quickInsertQuery ?: return@remember emptyList()
        if (query.start == quickInsertDismissedAt) return@remember emptyList()
        val filtered = filterQuickInsertCommands(
            allQuickInsertItems.map { item ->
                QuickInsertSearchItem(item.command, item.label)
            },
            query.text
        )
        filtered.map { searchItem ->
            allQuickInsertItems.first { it.command == searchItem.command }
        }
    }
    var quickInsertSelectedIndex by remember(noteId) { mutableStateOf(0) }
    LaunchedEffect(quickInsertQuery?.text, quickInsertItems.size) {
        quickInsertSelectedIndex = 0
    }
    var overflowExpanded by remember(noteId) { mutableStateOf(false) }
    var pendingExport by remember(noteId) { mutableStateOf<Note?>(null) }
    var pendingHtmlExport by remember(noteId) { mutableStateOf<Note?>(null) }
    var imageAltEditing by remember(noteId) { mutableStateOf<Pair<String, String>?>(null) }
    var isPickingDate by rememberSaveable(noteId) { mutableStateOf(false) }
    // An image, a picked file (#620) or a recording (#619): copied next to the
    // note and referenced from the caret, an image as `![](…)`, anything else
    // as a link named after the file.
    val insertAttachment: (android.net.Uri?) -> Unit = { uri ->
        shouldRequestEditorFocus = true
        val nid = noteId
        if (uri != null && nid != null) {
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    AttachmentManager.copyIntoStorage(context, nid, uri)
                }
                if (result != null) {
                    val insertion = attachmentInsertion(result)
                    val cursor = editorState.selection.max
                    val updatedText = editorState.text.substring(0, cursor) +
                        insertion +
                        editorState.text.substring(cursor)
                    applyEdit(
                        editorState.copy(
                            text = updatedText,
                            selection = TextRange(cursor + insertion.length)
                        )
                    )
                    saver.requestSave()
                } else {
                    Toast.makeText(context, R.string.attachment_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        insertAttachment
    )
    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        insertAttachment
    )
    val recorderLauncher = rememberLauncherForActivityResult(RecordAudioContract) { uri ->
        if (uri != null) insertAttachment(uri) else shouldRequestEditorFocus = true
    }
    // Single dispatch path for every formatting action, whether it arrives from
    // a panel tap, a selection action, or a hardware-keyboard shortcut. Keeping
    // one handler means haptics, focus restore, and autosave cannot diverge
    // between the touch and keyboard paths.
    //
    // A new table's header cells, in the app's language: they are text this
    // screen writes into the note, like the starter notes (#262). Read here
    // once for both doors, the panel row and `/table`.
    val tableHeaders = MarkdownEditActions.TableHeaders(
        stringResource(R.string.table_column_header, 1),
        stringResource(R.string.table_column_header, 2)
    )
    val applyFormattingAction: (EditorFormattingAction) -> Unit = { action ->
        HapticFeedback.light(context)
        when (val result = action.applyTo(editorState, tableHeaders = tableHeaders, dateText = formatDate(LocalDateTime.now()))) {
            is EditorFormattingResult.Edited -> {
                // Checking the caret's task with "Move checked items to the
                // bottom" on sends it to the end of its list, caret and all (#616).
                val moved = if (action == EditorFormattingAction.CHECKLIST && appSettings.moveCheckedItemsToBottom) {
                    CheckedItemOrder.moveCaretItemToListEnd(result.value)
                } else {
                    null
                }
                // "Formatting hints" (#627): an example word becomes a grey hint
                // drawn between empty markers, so there is nothing to delete.
                val hinted = if (moved == null && appSettings.formattingHints) {
                    FormattingHints.fromPlaceholderEdit(editorState, result.value)
                } else {
                    null
                }
                applyEdit(hinted?.first ?: moved ?: result.value)
                if (hinted != null) formattingHints = hinted.second
                shouldRequestEditorFocus = true
                if (isLoaded) saver.requestSave()
            }
            EditorFormattingResult.PickImage -> {
                imagePickerLauncher.launch(arrayOf("image/*"))
            }
            EditorFormattingResult.PickFile -> {
                filePickerLauncher.launch(arrayOf("*/*"))
            }
            EditorFormattingResult.RecordAudio -> {
                launchRecorder(recorderLauncher, context)
            }
            EditorFormattingResult.PickDate -> {
                isPickingDate = true
            }
            is EditorFormattingResult.Refused -> {
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val applySnippet: (SnippetButton) -> Unit = { snippet ->
        HapticFeedback.light(context)
        applyEdit(insertSnippet(editorState, snippet))
        shouldRequestEditorFocus = true
        if (isLoaded) saver.requestSave()
    }
    // Each tap is its own undo step, like any other button on the row (#588).
    val moveLine: (Boolean) -> Unit = { up ->
        MarkdownEditActions.moveLines(editorState, up)?.let { moved ->
            HapticFeedback.light(context)
            applyEdit(moved)
            shouldRequestEditorFocus = true
            if (isLoaded) saver.requestSave()
        }
    }
    val exportSingleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val note = pendingExport
        pendingExport = null
        if (uri != null && note != null) {
            coroutineScope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        // The note's first line is already its title (Markleaf has
                        // no separate title field), so write the Markdown as-is —
                        // prepending a heading would duplicate the title (#143).
                        os.write(note.contentMarkdown.toByteArray())
                    }
                    Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // The same page the PDF prints, saved as one .html file wherever the user
    // picks (#657). Rendered on IO: images are read and encoded into the page.
    val exportHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val note = pendingHtmlExport
        pendingHtmlExport = null
        if (uri != null && note != null) {
            coroutineScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val html = ExportHtml.render(context, note)
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(html.toByteArray())
                        } ?: error("No output stream for $uri")
                    }
                    Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // Find runs over the source while editing and over the rendered rows in
    // preview (#417). A query only counts in the mode the bar was opened in:
    // the effect below that closes find on a mode switch lands a frame late,
    // and without this gate that frame would still scroll or expand the new
    // preview, or select a match in the editor, with the old query.
    val isEditorSearchActive = isFindOpen && !findOpenedInPreview && !isPreviewMode
    val isPreviewSearchActive =
        isFindOpen && findOpenedInPreview && isPreviewMode && findQuery.isNotEmpty()
    val findMatches = remember(editorState.text, findQuery, isEditorSearchActive) {
        if (isEditorSearchActive) findAllRanges(editorState.text, findQuery) else emptyList()
    }
    // A missing attachment renders its `![alt](path)` source, which find has to
    // search too. Checked only while a preview search is actually running —
    // opening preview or the outline must not touch every image on disk — and
    // then once per rebuilt preview rather than per keystroke.
    val unresolvedImagePaths = remember(previewLines, isPreviewSearchActive) {
        if (!isPreviewSearchActive) {
            emptySet()
        } else {
            previewLines
                .filter { it.type == PreviewLineType.IMAGE }
                .mapNotNull { it.extra }
                .filter { AttachmentManager.resolveFile(context, it) == null }
                .toSet()
        }
    }
    val previewFindMatches = remember(previewLines, findQuery, isPreviewSearchActive, unresolvedImagePaths) {
        if (isPreviewSearchActive) {
            findInPreview(previewLines, findQuery) { path -> path !in unresolvedImagePaths }
        } else {
            emptyList()
        }
    }
    val activeFindMatchCount = if (isPreviewMode) previewFindMatches.size else findMatches.size
    LaunchedEffect(activeFindMatchCount) {
        if (findIndex >= activeFindMatchCount) findIndex = 0
    }
    // Switching between editing and preview changes what the matches are
    // counted over, so a find left open would point at the wrong thing. A find
    // already open in the mode now showing stays: that is the one the load
    // opens for a note tapped in Search (#553), in the same step that sets the
    // opening mode, and this effect runs after it.
    LaunchedEffect(isPreviewMode) {
        if (isFindOpen && findOpenedInPreview == isPreviewMode) return@LaunchedEffect
        isFindOpen = false
        findQuery = ""
        replaceQuery = ""
        findIndex = 0
    }
    // Keyed on the query rather than the match list: ticking a checkbox in
    // preview rebuilds the rows, and that should not pull the view back to the
    // current match.
    //
    // Two stages: bring the match's row on screen if it is not already, then
    // bump findRevealKey so the row scrolls the match itself into view. The
    // second stage is what reaches a match deep inside a row taller than the
    // screen (a long table or code block), where every occurrence maps to the
    // same LazyColumn item; the first is only needed when that item is not
    // composed at all.
    LaunchedEffect(findIndex, findQuery, isPreviewSearchActive) {
        if (!isPreviewSearchActive || previewFindMatches.isEmpty()) return@LaunchedEffect
        val match = previewFindMatches[findIndex.coerceIn(previewFindMatches.indices)]
        val expanded = expandSectionsFor(previewLines, toggledSectionIds, match.lineIndex)
        val visibleIndices = visiblePreviewLineIndices(previewLines, expanded)
        val visibleIndex = visibleIndices.indexOf(match.lineIndex)
        if (visibleIndex < 0) return@LaunchedEffect
        if (expanded != toggledSectionIds) {
            toggledSectionIds = expanded
            // Wait for the list to lay out the rows the expansion adds before
            // scrolling to an index among them.
            withTimeoutOrNull(1_000) {
                snapshotFlow { previewListState.layoutInfo.totalItemsCount }
                    .first { it == visibleIndices.size }
            }
        }
        val onScreen = previewListState.layoutInfo.visibleItemsInfo.any { it.index == visibleIndex }
        if (!onScreen) previewListState.animateScrollToItem(visibleIndex)
        findRevealKey++
    }
    LaunchedEffect(findIndex, findMatches) {
        if (findMatches.isNotEmpty()) {
            val range = findMatches[findIndex.coerceIn(findMatches.indices)]
            editorState = editorState.copy(
                selection = TextRange(range.first, range.last + 1)
            )
        }
    }

    LaunchedEffect(noteId) {
        if (noteId == null) {
            undoHistory.reset(editorState)
            isLoaded = true
        } else {
            // Read the persisted setting directly (not the collectAsState
            // snapshot, which starts on the default before DataStore emits) so
            // an existing note honours "open notes in preview" on its very first
            // frame instead of flashing edit (#200). New notes stay in edit.
            //
            // Bounded, because this suspends before the note is shown at all: a
            // DataStore read that never returns would hang note-open with no
            // way out, and the whole point of reading it here is a detail of
            // which mode the note opens in (#204). Falling back to the defaults
            // opens in edit at the top, which is the safe answer — it shows the
            // note and puts the caret somewhere harmless.
            val readSettings =
                withTimeoutOrNull(SETTINGS_READ_TIMEOUT_MS) { settingsRepository.settings.first() }
            openedOnFallbackSettings = readSettings == null
            val persistedSettings = readSettings ?: AppSettings()
            val openInPreview = persistedSettings.openNotesInPreview
            EditorPendingSaves.await(noteId)
            val loadedNote = repo.getNote(noteId)
            if (loadedNote?.locked == true && !ProcessSession.passcodeAccepted) {
                // Room may resume on its own thread, and closing pops whatever is
                // current, so wait on the main thread until that is this editor.
                lifecycle.withResumed { closeEditor() }
                return@LaunchedEffect
            }
            // With the text, not when the observer above gets to it, so the text of a
            // locked note is never drawn ahead of SecureScreen.
            if (loadedNote?.locked == true) noteLocked = true
            val content = loadedNote?.contentMarkdown.orEmpty()
            openedContent = loadedNote?.contentMarkdown
            openedUpdatedAt = loadedNote?.updatedAt
            syncedContent = content
            if (loadedNote != null && isJustCreated(loadedNote)) createdThisVisit = true
            storedName = loadedNote?.title.orEmpty()
            noteColor = loadedNote?.backgroundColor
            noteFont = loadedNote?.fontFamily
            // Where the note opens (#214). Read from the same persisted
            // snapshot as the preview setting above, for the same reason: the
            // collected state starts on the default, so using it here would
            // land at the top and then jump.
            val lastPosition = if (persistedSettings.openNotesAt == OpenNotesAt.LAST_POSITION) {
                viewStateDao.getForNote(noteId)
            } else {
                null
            }
            lastCaretOffset = lastPosition?.caretOffset
            lastPreviewIndex = lastPosition?.previewIndex
            val firstOpen = !openingModeDecided
            val caret = if (openForAppend) {
                (if (firstOpen) null else appendCaret) ?: content.length
            } else when (persistedSettings.openNotesAt) {
                OpenNotesAt.TOP -> 0
                OpenNotesAt.BOTTOM -> content.length
                OpenNotesAt.LAST_POSITION -> {
                    val (resolved, status) = resolveRestoredCaret(
                        lastPosition?.caretOffset, content.length
                    )
                    // A dropped or clamped restore is silent to the user but
                    // explains "it forgot where I was" — leave a debug
                    // breadcrumb, like the reopen-last-note guard (#195).
                    if (BuildConfig.DEBUG && status != RestoreStatus.OK) {
                        Log.d(
                            "EditorScreen",
                            "position restore $status for note $noteId" +
                                (if (status == RestoreStatus.CLAMPED)
                                    ": saved ${lastPosition?.caretOffset} but note is ${content.length} chars"
                                else "")
                        )
                    }
                    resolved
                }
            }
            // Clamped, never trusted: the note can be shorter than when the
            // position was recorded — edited in another app, or a smaller
            // version brought in by sync.
            // "Start new notes with a heading" (#544): an empty note opens on
            // `# ` with the caret after it. Shown, not saved — see newNoteSeed.
            val seed = newNoteSeed(
                content,
                persistedSettings.newNotesStartWithHeading && !openForAppend &&
                    loadedNote != null && isJustCreated(loadedNote)
            )
            editorState = if (seed != null) {
                seededThisVisit = true
                TextFieldValue(seed, TextRange(seed.length))
            } else {
                TextFieldValue(content, TextRange(caret.coerceIn(0, content.length)))
            }
            // The loaded note is the floor: undo must not walk back past it
            // into the empty text the field held while the row was being read.
            undoHistory.reset(editorState)
            // Only the first load of this screen decides how the note opens.
            // A load that follows a recreation (rotation, #499) keeps the mode
            // and the list position that came back with the saved state — the
            // list's own scroll is restored by `rememberLazyListState` — rather
            // than reading the settings as if the note had just been tapped.
            if (!openingModeDecided) {
                pendingPreviewScroll = if (openForAppend) null else when (persistedSettings.openNotesAt) {
                    OpenNotesAt.TOP -> null
                    // Clamped against the rendered list when the scroll runs, so
                    // "as far as it goes" is all this has to say.
                    OpenNotesAt.BOTTOM -> PreviewScrollRequest(Int.MAX_VALUE, animate = false)
                    OpenNotesAt.LAST_POSITION ->
                        lastPosition?.let {
                            PreviewScrollRequest(it.previewIndex, animate = false, restore = true)
                        }
                }
                isPreviewMode = !openForAppend && opensInPreview(openInPreview, content)
                val findTerm = when {
                    initialFindQuery.isBlank() -> null
                    isPreviewMode -> {
                        val rendered = SimpleMarkdownPreview.parse(content)
                        initialFindTerm(initialFindQuery) { findInPreview(rendered, it).isNotEmpty() }
                    }
                    else -> initialFindTerm(content, initialFindQuery)
                }
                findTerm?.let { term ->
                    isFindOpen = true
                    findOpenedInPreview = isPreviewMode
                    findFocusPending = true
                    findQuery = term
                    findIndex = 0
                    // The match is where this note opens, not "Open notes at":
                    // that scroll lands a frame later and would cancel Find's
                    // own scroll to the match (#554 review).
                    pendingPreviewScroll = null
                }
                if (openForAppend) {
                    // The keyboard arrives after the caret is placed, and a text
                    // field only scrolls to its caret when the caret moves: the
                    // same step #464 takes keeps the end of a long note in view.
                    pendingPreviewCaret = PendingCaret(content.length, content)
                }
                openingModeDecided = true
            }
            shouldRequestEditorFocus = content.isEmpty() || (openForAppend && firstOpen)
            isLoaded = true
            // Remember this note as the launch target for the opt-in
            // "Reopen last note on launch" setting (#192) — but only when the
            // note actually exists. A stale deep link must not overwrite a
            // valid last-note id with a dangling one (#195).
            if (loadedNote != null) {
                settingsRepository.setLastOpenedNoteId(noteId)
            }
        }
    }

    // #428: the editor reads its note once, keyed by `noteId`, and then stops
    // listening — so a newer version the folder reconcile imports while the note
    // is open stays invisible until you leave the screen and come back. This
    // listens to the row instead.
    //
    // A stream rather than a timer, deliberately. The reconcile already reruns
    // on every app resume and lands its result in the database, so the row is
    // where the news arrives; Room tells us when it changes for free. Polling
    // would spend battery asking a question that is already answered, and a
    // filesystem watcher is not available for a SAF-picked folder another app
    // writes to — which is why this is scoped to the row and not to the folder.
    LaunchedEffect(noteId, isLoaded) {
        if (noteId == null || !isLoaded) return@LaunchedEffect
        repo.observeNote(noteId).distinctUntilChanged().collect { row ->
            // The name moves on its own row field: a rename made on the computer
            // arrives here without the body changing (D088).
            if (row != null) {
                storedName = row.title
                noteColor = row.backgroundColor
                noteFont = row.fontFamily
                if (stopFlush.isOwnWrite(row.contentMarkdown)) syncedContent = row.contentMarkdown
            }
            val incoming = editorLiveRefreshText(
                storedText(editorState.text, seededThisVisit),
                syncedContent,
                row?.contentMarkdown
            )
            if (incoming == null) {
                // Not news, but if the row now matches the screen, that is the
                // new agreement point — our own save, or an import that happened
                // to write what is already here.
                if (row != null && row.contentMarkdown == editorState.text) {
                    syncedContent = row.contentMarkdown
                }
                return@collect
            }
            // Clamped, never trusted, for the same reason the load path clamps a
            // restored caret: the version that arrived can be shorter than what
            // is on screen.
            val adopted = TextFieldValue(
                incoming,
                TextRange(editorState.selection.start.coerceIn(0, incoming.length))
            )
            editorState = adopted
            syncedContent = incoming
            // What is on screen is now the stored version, not the seed — even
            // when the folder sent exactly `# ` (#547 review).
            seededThisVisit = false
            // The adopted version is the new floor for undo. Recording it
            // instead would leave the pre-import text one undo away, and undoing
            // to it would save it straight back over what just arrived.
            undoHistory.reset(adopted)
            // The session's baseline moves with it: `editorSaveTime` dates an
            // edit that lands back on the opened text at the opened timestamp,
            // and after this, "what this session started from" is this version.
            openedContent = incoming
            openedUpdatedAt = row?.updatedAt
        }
    }

    LaunchedEffect(noteId, isLoaded) {
        if (noteId != null && isLoaded) saver.run()
    }

    // See appendCaret: what a recreation of this append editor restores.
    LaunchedEffect(noteId, isLoaded, openForAppend) {
        if (!openForAppend || !isLoaded) return@LaunchedEffect
        snapshotFlow { editorState.selection.start }.collect { appendCaret = it }
    }

    LaunchedEffect(shouldRequestEditorFocus, isLoaded, isPreviewMode) {
        if (shouldRequestEditorFocus && isLoaded && !isPreviewMode) {
            withFrameNanos { }
            editorFocusRequester.requestFocus()
            shouldRequestEditorFocus = false
        }
    }

    // Steps the caret one character away from [caret] and back, which makes the
    // field scroll it into the view as it is now (see nudgeOffset). Does nothing
    // once the note is no longer [text] with the caret at [caret]: a keystroke or
    // a tap since then has put the caret where the user wants it.
    //
    // The caret is hidden for the step (isCaretStepping). Drawn, it visibly jumped
    // a character forward and back each time the keyboard came up (#542 follow-up):
    // the hide and the move land in the same frame, and so do the move back and
    // the show, so no frame draws it anywhere but where it was put.
    suspend fun stepCaretAwayAndBack(text: String, caret: TextRange) {
        if (editorState.text != text || editorState.selection != caret) return
        val away = TextRange(nudgeOffset(caret.start, text.length) ?: return)
        isCaretStepping = true
        editorState = editorState.copy(selection = away)
        try {
            withFrameNanos { }
            withFrameNanos { }
        } finally {
            if (editorState.text == text && editorState.selection == away) {
                editorState = editorState.copy(selection = caret)
            }
            isCaretStepping = false
        }
    }

    // Puts the caret where the reader was in Preview and keeps it in view as the
    // keyboard arrives (#464). The caret is placed at once, which is right when
    // no keyboard follows. When one does, the field would leave the caret
    // underneath it: a text field scrolls to its caret when the caret moves, not
    // when the room around it shrinks, so the caret ends up at the bottom edge
    // of the full-height view and the keyboard then covers that edge. Once the
    // keyboard is up and still, the caret is stepped away and back (see
    // nudgeOffset), which is a move in the view that is there.
    //
    // It waits for the keyboard, not for a timer: how long a keyboard takes to
    // appear is the phone's business, and a fixed wait either delays the caret on
    // a fast one or gives up before a slow one. FOLLOW_KEYBOARD_MS only ends the
    // wait when none comes. It does nothing if the note is no longer as it was
    // left — a tap moved the caret, a keystroke or an import changed the text —
    // because the place the user chose beats the place they were reading.
    LaunchedEffect(noteId, pendingPreviewCaret, isPreviewMode) {
        val pending = pendingPreviewCaret ?: return@LaunchedEffect
        // Whichever way this ends — finished, the note changed, or the reader went
        // back to Preview and cancelled it — the request is spent. Left behind, it
        // would move the caret on the next visit to the editor, to a place that
        // was only right for the visit before.
        try {
            if (isPreviewMode || editorState.text != pending.text) return@LaunchedEffect
            val target = TextRange(pending.offset.coerceIn(0, pending.text.length))
            editorState = editorState.copy(selection = target)
            withTimeoutOrNull(FOLLOW_KEYBOARD_MS) {
                awaitKeyboardSettled(keyboardHeight = { imeInsets.getBottom(imeDensity) })
                stepCaretAwayAndBack(pending.text, target)
            }
        } finally {
            if (pendingPreviewCaret === pending) pendingPreviewCaret = null
        }
    }

    // The same keyboard, raised by the commonest gesture of all (#542): a tap on
    // a line in the lower half of the note. The tap places the caret while the
    // view is still full height, so the field judges it visible and does not
    // scroll; the keyboard then slides over that line and it stays hidden until
    // the first keystroke. So whenever the keyboard comes up for the note body,
    // the caret gets the step that the Preview case above gets once the keyboard
    // is still. A caret that was already in view stays where it is — the step
    // lands on the same line. Left to the effect above while it has a caret of
    // its own to place, and skipped for a selection, which a step would collapse.
    LaunchedEffect(noteId, isLoaded, isPreviewMode) {
        if (!isLoaded || isPreviewMode) return@LaunchedEffect
        snapshotFlow { imeInsets.getBottom(imeDensity) > 0 }
            .distinctUntilChanged()
            .collectLatest { keyboardUp ->
                if (!keyboardUp || !isEditorFocused || pendingPreviewCaret != null) return@collectLatest
                val text = editorState.text
                val caret = editorState.selection
                if (!caret.collapsed) return@collectLatest
                withTimeoutOrNull(FOLLOW_KEYBOARD_MS) {
                    awaitKeyboardSettled(keyboardHeight = { imeInsets.getBottom(imeDensity) })
                    stepCaretAwayAndBack(text, caret)
                }
            }
    }

    // Preview scrolls that have to wait for the preview to exist: the outline's
    // jump-to-heading, and restoring where the note was left (#214). Held until
    // the list actually has rows, and clamped against them — the request can name
    // a block that a shorter note no longer has. Restores are instant; a jump the
    // user asked for animates, so it reads as movement rather than a cut.
    LaunchedEffect(isPreviewMode, visibleLines.size, pendingPreviewScroll) {
        val request = pendingPreviewScroll ?: return@LaunchedEffect
        if (!isPreviewMode || visibleLines.isEmpty()) return@LaunchedEffect
        withFrameNanos { }
        val (target, status) = resolveRestoredPreviewIndex(request.index, visibleLines.lastIndex)
        // Only a restore reports. `BOTTOM` asks for `Int.MAX_VALUE` on purpose
        // and the outline names a row it just read off this same list, so
        // neither clamp means anything went missing — but a note that opens
        // straight into preview restores here rather than through the caret,
        // and that is the case the caret breadcrumb cannot see (#262). A
        // collapsed `<details>` section also clamps here now: the saved index
        // pointed at a row that a shorter, collapsed rendering no longer has,
        // which reads the same as the note itself having gotten shorter.
        if (BuildConfig.DEBUG && request.restore && status != RestoreStatus.OK) {
            Log.d(
                "EditorScreen",
                "preview position restore $status for note $noteId: saved block " +
                    "${request.index} but the note renders ${visibleLines.size}"
            )
        }
        if (request.animate) {
            previewListState.animateScrollToItem(target)
        } else {
            previewListState.scrollToItem(target)
        }
        pendingPreviewScroll = null
    }

    // Record where the note was left, for "Open notes at: where I left off".
    // Only while that value is selected — with the setting off, Markleaf keeps
    // no record of where anyone was. Debounced, so typing a paragraph is one
    // write at the end of it rather than one per keystroke, and written while
    // the screen is still composed so it survives the process being killed
    // rather than depending on a tidy exit.
    LaunchedEffect(noteId, isLoaded, appSettings.openNotesAt, openedOnFallbackSettings) {
        if (noteId == null || !isLoaded) return@LaunchedEffect
        if (!recordsPosition(appSettings.openNotesAt, openedOnFallbackSettings)) return@LaunchedEffect
        snapshotFlow {
            Triple(
                isPreviewMode,
                editorState.selection.start,
                previewListState.firstVisibleItemIndex
            )
        }
            .distinctUntilChanged()
            // collectLatest + delay rather than debounce(): the operator is
            // still a preview API, and this is the same behaviour — a new
            // position cancels the pending write and restarts the wait.
            .collectLatest { (inPreview, caretOffset, previewIndex) ->
                delay(POSITION_WRITE_DEBOUNCE_MS)
                // Only the surface on screen knows anything. While you are
                // editing, the preview list is not composed and reports 0;
                // while you are reading, the caret has not moved since you
                // left the editor. Writing both would have each surface blank
                // the other's position every time you switched.
                val effectiveCaret = if (inPreview) lastCaretOffset ?: caretOffset else caretOffset
                val effectiveIndex = if (inPreview) previewIndex else lastPreviewIndex ?: previewIndex
                lastCaretOffset = effectiveCaret
                lastPreviewIndex = effectiveIndex
                viewStateDao.upsert(
                    NoteViewStateEntity(
                        noteId = noteId,
                        caretOffset = effectiveCaret,
                        previewIndex = effectiveIndex
                    )
                )
            }
    }

    // What takes the row above the keyboard away altogether: another surface is
    // in front of it, or something else is already occupying that slot.
    val isEditorRowPreempted =
        isFocusMode ||
            isPreviewMode ||
            showInfo ||
            showOutline ||
            overflowExpanded ||
            showDeleteConfirm ||
            imageAltEditing != null ||
            (quickInsertQuery != null && quickInsertItems.isNotEmpty()) ||
            (wikilinkQuery != null && wikilinkSuggestions.isNotEmpty()) ||
            (tagQuery != null && tagSuggestions.isNotEmpty())
    // The find bar stands the formatting controls down but not undo: while it is
    // open the editor's selection is the current match rather than something the
    // user chose, so bold / italic / link would be aimed at the wrong thing —
    // and a replace-all is exactly the change you may want back (#360).
    val isFormattingPreempted = isEditorRowPreempted || isFindOpen
    // With "Show formatting button" off, the row is only worth mounting while
    // text is selected (#331). The standing `Aa` handle is what the setting
    // removes; bold / italic / link stay, because selecting is how you ask for
    // them. Unmounting rather than hiding keeps the row from leaving an empty
    // 48dp strip above the keyboard, which is the whole complaint.
    val isFormattingIdle =
        !appSettings.showFormattingButton && editorState.selection.collapsed
    val showsFormattingEntry = !isFormattingPreempted && !isFormattingIdle
    val showsSelectionActions = !isFormattingPreempted && !editorState.selection.collapsed
    // The user's snippet buttons (#436) ride on the entry row, so they follow
    // it: gone while something else owns the row or text is selected. They
    // don't depend on "Show formatting button" — someone who hid `Aa` and then
    // added snippets wants the snippets.
    val rowSnippets =
        if (isFormattingPreempted || !editorState.selection.collapsed) emptyList() else appSettings.snippetButtons
    // The panel actions the user put on the row (#624) follow the snippets.
    // A name this version doesn't know is skipped, not dropped from the setting.
    val configuredRowActions = remember(appSettings.rowFormattingActions) {
        appSettings.rowFormattingActions.mapNotNull { name ->
            EditorFormattingAction.entries.firstOrNull { it.name == name }
        }.filter { canRecordAudio || it != EditorFormattingAction.RECORD_AUDIO }
    }
    val rowActions =
        if (isFormattingPreempted || !editorState.selection.collapsed) emptyList() else configuredRowActions
    // The move buttons (#588) stand down with the formatting controls: with
    // Find open the selection is the current match, not lines the user chose.
    val showsMoveLine = appSettings.showMoveLineButtons && !isFormattingPreempted
    // With `Aa` off and no snippets, undo and redo would be all the row ever
    // holds until text is selected — two buttons for a strip that hides two
    // lines of a Pixel 4a's note (#542). They go to the top bar instead, in
    // the outline and information slots; those two move to the overflow menu.
    // Keyed on the settings, not on the keyboard, so the buttons don't jump
    // between the bars as it opens and closes.
    val undoInTopBar = !isPreviewMode && !isFocusMode &&
        !appSettings.showFormattingButton && appSettings.snippetButtons.isEmpty() &&
        !appSettings.showMoveLineButtons && !appSettings.showPreviewButtonInRow &&
        configuredRowActions.isEmpty()
    // The Preview button on the row (#614) rides on the entry row like the
    // snippets: gone while something else owns the row or text is selected.
    val showsRowPreview = appSettings.showPreviewButtonInRow &&
        !isFormattingPreempted && editorState.selection.collapsed
    LaunchedEffect(isFormattingPreempted, isFormattingIdle) {
        if (isFormattingPreempted || isFormattingIdle) isFormattingExpanded = false
    }
    BackHandler(enabled = isFormattingExpanded) {
        isFormattingExpanded = false
        shouldRequestEditorFocus = true
    }

    // The outline is a screen, not a sheet: it takes over the bar and the body
    // rather than floating above them, so a long one gets the full height (#215).
    // The outline replaces the whole editor body, so whatever held focus is gone
    // when it closes. With Find still open, its search field is the one to give
    // it back to — unlike Focus mode, there is no caret in the editor to keep.
    val dismissOutline = {
        showOutline = false
        if (isFindOpen) findFocusPending = true
    }
    BackHandler(enabled = showOutline) { dismissOutline() }

    // Where a tapped outline entry lands. In preview the rendered index is what
    // scrolls the list. While editing it has to move the caret instead —
    // flipping the note into preview to answer "take me to this section" threw
    // away the edit the user was in the middle of. Setting the selection is the
    // whole mechanism; the text field brings the caret into view on its own,
    // which is what the find bar already relies on.
    //
    // A heading the parser could not attribute to a line, or one whose line has
    // since gone, falls back to the preview jump rather than putting the caret
    // somewhere the user did not point at.
    val jumpToHeading: (TocHeading) -> Unit = { heading ->
        val offset = heading.sourceLine
            ?.let { MarkdownEditActions.offsetOfLine(editorState.text, it) }
        if (isPreviewMode || offset == null) {
            val targetIndex = heading.sourceLine
                ?.let { src -> previewLines.indexOfFirst { it.sourceLine == src } }
                ?.takeIf { it >= 0 }
                ?.let { lineIdx ->
                    resolveCollapsedJump(previewLines, toggledSectionIds, lineIdx)?.also { jump ->
                        if (jump.idsToToggle.isNotEmpty()) {
                            toggledSectionIds = jump.idsToToggle.fold(toggledSectionIds) { acc, id ->
                                if (id in acc) acc - id else acc + id
                            }
                        }
                    }?.visibleIndex
                }
                ?: heading.index
            pendingPreviewScroll = PreviewScrollRequest(targetIndex, animate = true)
            if (!isPreviewMode) isPreviewMode = true
        } else {
            editorState = editorState.copy(selection = TextRange(offset))
            shouldRequestEditorFocus = true
        }
    }

    // Every way out of Preview into the editor goes through here — the toggle, and
    // the long press that unlocks the persistent preview mode — so the caret lands
    // where the reader was however they left, not where it was before they scrolled
    // away (#464). A null from caretOffsetForPreviewPosition leaves the caret alone.
    val leavePreview: () -> Unit = {
        val leavingAt = PreviewScroll(
            previewListState.firstVisibleItemIndex,
            previewListState.firstVisibleItemScrollOffset
        )
        // Found in the text the rows were rendered from, then followed through
        // the task moves that leaving commits.
        val renderedText = editorState.text
        val renderedOffset = caretOffsetForPreviewPosition(
            text = renderedText,
            rows = visibleLines,
            now = leavingAt,
            lastLeftAt = lastLeftPreviewAt
        )
        pendingTaskController.flushAll()
        renderedOffset?.let {
            val offset = offsetAfterTaskMove(renderedText, editorState.text, it)
            // Handed to the effect above, which places it and keeps it in view as
            // the keyboard the focus request raises arrives.
            pendingPreviewCaret = PendingCaret(offset, editorState.text)
        }
        lastLeftPreviewAt = leavingAt
    }

    // A colour change is an edit of the note (#618, D089): it moves `updatedAt`,
    // so the mirror write that the autosave retries for a row newer than its
    // last write carries the colour to the folder, and another device takes it
    // as the newer version. Under the same lock as rename and autosave, which
    // also read the row and write it back whole.
    val setNoteColor: (String?) -> Unit = { color ->
        val id = noteId
        if (id != null) {
            noteColor = color
            coroutineScope.launch {
                val changed = renameOrSaveLock.withLock {
                    val row = repo.getNote(id) ?: return@withLock false
                    if (row.backgroundColor == color) return@withLock false
                    repo.updateNote(row.copy(backgroundColor = color, updatedAt = Instant.now()))
                    true
                }
                if (changed) saver.requestSave()
            }
        }
    }

    // A font change is an edit of the note too (#692, D096), for the same
    // reasons and under the same lock as the colour above.
    val setNoteFont: (String?) -> Unit = { font ->
        val id = noteId
        if (id != null) {
            noteFont = font
            coroutineScope.launch {
                val changed = renameOrSaveLock.withLock {
                    val row = repo.getNote(id) ?: return@withLock false
                    if (row.fontFamily == font) return@withLock false
                    repo.updateNote(row.copy(fontFamily = font, updatedAt = Instant.now()))
                    true
                }
                if (changed) saver.requestSave()
            }
        }
    }

    // "Move to Locked" from the editor's menu (#648), so a note can be locked
    // without going back to the list and long-pressing it. The editor closes
    // once the row reads as locked (see openedUnlocked), not from here: one
    // way out, so Back is never called twice for one lock.
    //
    // On hostScope, which outlives this screen, so leaving cannot cancel any
    // of it. In this order:
    // 1. The row is locked, under the autosave's lock: a save that is already
    //    writing the note's file to a synced folder finishes first, and every
    //    later save reads the row as locked and writes nothing there (#155).
    // 2. The text on screen is saved. Closing the editor cancels the debounced
    //    save, so anything typed in its last second would be left out of the
    //    locked note (Codex on #654).
    // 3. The file is removed from the folder (#156), and the widgets are told:
    //    a single-note widget must stop showing a note that is now locked.
    val moveToLocked: () -> Unit = {
        val id = noteId
        if (id != null) {
            if (!appSettings.lockPasscodeSet) {
                showSetPasscodePrompt = true
            } else {
                val syncUri = appSettings.syncFolderUriOrNull()
                val metadata = appSettings.mirrorMetadata()
                val appContext = context.applicationContext
                val typed = if (isLoaded) storedText(editorState.text, seededThisVisit) else null
                hostScope.launch {
                    try {
                        renameOrSaveLock.withLock { repo.setLocked(id, true) }
                        if (typed != null) autosave(typed)
                        if (syncUri != null) {
                            renameOrSaveLock.withLock {
                                withContext(Dispatchers.IO) {
                                    NoteFolderMirror.deleteNote(appContext, syncUri, id, metadata)
                                }
                            }
                        }
                        WidgetRefresh.notesChanged(appContext)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Log.w("EditorScreen", "move to Locked failed", error)
                    }
                }
            }
        }
    }

    // The top bar's Preview / Edit button, and the row's Preview button (#614).
    val togglePreview: () -> Unit = {
        val returningToEdit = isPreviewMode
        if (returningToEdit) leavePreview()
        isPreviewMode = !isPreviewMode
        if (returningToEdit) shouldRequestEditorFocus = true
    }

    // The navigation bar is the system's, not part of the note (#749). The page
    // is drawn edge to edge, so without this the note's colour showed through
    // the bar at the bottom of the screen. Only the bottom edge: in the tablet
    // panes the editor does not reach the side of the screen, so a side inset
    // would paint a strip beside the note list instead of under the bar.
    val navigationBarColor = (LocalAppColorScheme.current ?: MaterialTheme.colorScheme).background
    val navigationBarInsets = WindowInsets.navigationBars
    Scaffold(
        modifier = Modifier.drawWithContent {
            drawContent()
            val bottom = navigationBarInsets.getBottom(this).toFloat()
            if (bottom > 0f) {
                drawRect(
                    color = navigationBarColor,
                    topLeft = Offset(0f, size.height - bottom),
                    size = Size(size.width, bottom)
                )
            }
        },
        // The top bar is the app's, not part of the note: it keeps the app
        // theme's colours over a note with its own background colour (#678).
        topBar = { AppColorTheme topBar@{
            if (showOutline) {
                NoteOutlineTopBar(onClose = dismissOutline)
                return@topBar
            }
            EditorTopAppBar(
                title = when {
                    isFocusMode -> stringResource(R.string.focus_mode)
                    isPreviewMode -> stringResource(R.string.preview)
                    noteId != null -> stringResource(R.string.edit_note)
                    else -> stringResource(R.string.new_note)
                },
                isPreviewMode = isPreviewMode,
                isFocusMode = isFocusMode,
                showMore = !isPreviewMode || noteId != null,
                moreExpanded = overflowExpanded,
                onBack = onBack,
                onTogglePreview = togglePreview,
                isViewModeLocked = appSettings.openNotesInPreview,
                isNoteLocked = noteLocked,
                onToggleLock = {
                    // Long-press flips the persistent lock and mirrors it onto
                    // this note straight away: locking jumps to preview and makes
                    // it stick across notes; unlocking drops back to edit (#200).
                    val nowLocked = !appSettings.openNotesInPreview
                    coroutineScope.launch {
                        settingsRepository.setOpenNotesInPreview(nowLocked)
                    }
                    // Unlocking leaves Preview like the tap does, so it takes the
                    // reader's place with it (#464).
                    if (!nowLocked && isPreviewMode) leavePreview()
                    isPreviewMode = nowLocked
                    if (!nowLocked) shouldRequestEditorFocus = true
                    HapticFeedback.light(context)
                    Toast.makeText(
                        context,
                        if (nowLocked) R.string.view_mode_locked else R.string.view_mode_unlocked,
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onExitFocusMode = { isFocusMode = false },
                // Keeps the bar from running into the text below (#647).
                modifier = Modifier.hairline(MaterialTheme.colorScheme.outlineVariant, atTop = false),
                undo = if (undoInTopBar) {
                    TopBarUndo(
                        canUndo = undoHistory.canUndo,
                        canRedo = undoHistory.canRedo,
                        enabled = isLoaded,
                        onUndo = performUndo,
                        onRedo = performRedo
                    )
                } else {
                    null
                },
                onOpenOutline = {
                    overflowExpanded = false
                    showOutline = true
                },
                onOpenInfo = {
                    overflowExpanded = false
                    showInfo = true
                },
                onOpenMore = { overflowExpanded = true },
                onDismissMore = { overflowExpanded = false },
                moreMenuContent = {
                    if (undoInTopBar) {
                        // Their top-bar slots went to undo and redo (#542).
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Toc, contentDescription = null) },
                            text = { Text(stringResource(R.string.table_of_contents)) },
                            onClick = {
                                overflowExpanded = false
                                showOutline = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            text = { Text(stringResource(R.string.note_information)) },
                            onClick = {
                                overflowExpanded = false
                                showInfo = true
                            }
                        )
                    }
                    // Offered in preview too (#417), where it searches the rendered text.
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        text = { Text(stringResource(R.string.find_in_note)) },
                        onClick = {
                            overflowExpanded = false
                            isFindOpen = !isFindOpen
                            if (isFindOpen) {
                                findOpenedInPreview = isPreviewMode
                                findFocusPending = true
                                findQuery = ""
                                replaceQuery = ""
                            }
                        }
                    )
                    if (!isPreviewMode) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                            },
                            text = { Text(stringResource(R.string.focus_mode)) },
                            onClick = {
                                overflowExpanded = false
                                isFocusMode = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Sell, contentDescription = null) },
                            text = { Text(stringResource(R.string.insert_tags)) },
                            onClick = {
                                overflowExpanded = false
                                isPickingTags = true
                            }
                        )
                    }
                    if (noteId != null) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            text = { Text(stringResource(R.string.share_via_system)) },
                            onClick = {
                                overflowExpanded = false
                                coroutineScope.launch {
                                    val current = repo.getNote(noteId) ?: return@launch
                                    val live = current.copy(
                                        title = currentTitle,
                                        contentMarkdown = editorState.text,
                                        excerpt = TitleExtractor.generateExcerpt(editorState.text, titleSource)
                                    )
                                    ShareNoteUtil.shareNote(context, live)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_as_file)) },
                            onClick = {
                                overflowExpanded = false
                                coroutineScope.launch {
                                    val current = repo.getNote(noteId) ?: return@launch
                                    val live = current.copy(
                                        title = currentTitle,
                                        contentMarkdown = editorState.text,
                                        excerpt = TitleExtractor.generateExcerpt(editorState.text, titleSource)
                                    )
                                    pendingExport = live
                                    exportSingleLauncher.launch(ExportUtil.generateFileName(live))
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_pdf)) },
                            onClick = {
                                overflowExpanded = false
                                coroutineScope.launch {
                                    val current = repo.getNote(noteId) ?: return@launch
                                    val live = current.copy(
                                        title = currentTitle,
                                        contentMarkdown = editorState.text,
                                        excerpt = TitleExtractor.generateExcerpt(editorState.text, titleSource)
                                    )
                                    ExportPdf.export(context, live)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_html)) },
                            onClick = {
                                overflowExpanded = false
                                coroutineScope.launch {
                                    val current = repo.getNote(noteId) ?: return@launch
                                    val live = current.copy(
                                        title = currentTitle,
                                        contentMarkdown = editorState.text,
                                        excerpt = TitleExtractor.generateExcerpt(editorState.text, titleSource)
                                    )
                                    pendingHtmlExport = live
                                    exportHtmlLauncher.launch(ExportHtml.fileName(live))
                                }
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                            text = { Text(stringResource(R.string.note_color)) },
                            onClick = {
                                overflowExpanded = false
                                isPickingColor = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.TextFields, contentDescription = null) },
                            text = { Text(stringResource(R.string.note_font)) },
                            onClick = {
                                overflowExpanded = false
                                isPickingFont = true
                            }
                        )
                        // Unlocking stays in Locked notes, which also puts the
                        // note's file back in a synced folder (#156).
                        if (!noteLocked) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                text = { Text(stringResource(R.string.move_to_locked)) },
                                onClick = {
                                    overflowExpanded = false
                                    moveToLocked()
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                            text = { Text(stringResource(R.string.move_to_trash)) },
                            onClick = {
                                overflowExpanded = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            )
        } }
    ) { paddingValues ->
        if (showOutline) {
            NoteOutlineContent(
                headings = tocHeadings,
                onHeadingClick = { heading ->
                    showOutline = false
                    jumpToHeading(heading)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
            return@Scaffold
        }
        Crossfade(
            targetState = isPreviewMode,
            label = "Editor preview mode"
        ) { previewMode ->
            if (previewMode) {
                // The same inset handling as the editor branch below (#136,
                // #398): with preview find's keyboard up (#417), the list has to
                // end above the IME or a match near the end stays hidden under it.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .consumeWindowInsets(paddingValues)
                        .imePadding()
                ) {
                    // Only in the mode Find was opened in: Crossfade composes both
                    // branches during a switch, and the effect that closes Find runs
                    // a frame later, so without the gate the incoming branch would
                    // compose its own bar for that frame and pull the keyboard to it.
                    if (isFindOpen && findOpenedInPreview) {
                        // Above the list rather than over it, so the row a match
                        // scrolls to is never under the bar. No replace row: a
                        // replacement edits the source, not the rendered text (#417).
                        FindBar(
                            focusOnShow = findFocusPending,
                            onFocusRequested = { findFocusPending = false },
                            query = findQuery,
                            onQueryChange = {
                                findQuery = it
                                findIndex = 0
                            },
                            currentIndex = findIndex,
                            totalMatches = previewFindMatches.size,
                            onPrev = {
                                if (previewFindMatches.isNotEmpty()) {
                                    findIndex = (findIndex - 1 + previewFindMatches.size) % previewFindMatches.size
                                }
                            },
                            onNext = {
                                if (previewFindMatches.isNotEmpty()) {
                                    findIndex = (findIndex + 1) % previewFindMatches.size
                                }
                            },
                            onClose = {
                                isFindOpen = false
                                findQuery = ""
                            },
                            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp),
                            showReplace = false
                        )
                    }
                    if (titleSource.isNamedByHand && noteId != null) {
                        NoteNameHeader(
                            name = currentTitle,
                            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            // "Double-tap the preview to edit" (#622): the same
                            // switch as the top bar's Edit button.
                            .onPreviewDoubleTap(appSettings.doubleTapPreviewToEdit && isPreviewMode) {
                                if (isPreviewMode) togglePreview()
                            }
                    ) {
                        CompositionLocalProvider(
                            LocalPreviewStrikeCheckedTasks provides appSettings.strikeCheckedItems
                        ) {
                            MarkdownPreviewList(
                                lines = previewLines,
                                modifier = Modifier.fillMaxSize(),
                                findQuery = if (isPreviewSearchActive) findQuery else "",
                                currentFindMatch = previewFindMatches.getOrNull(findIndex),
                                findRevealKey = findRevealKey,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                listState = previewListState,
                                // Tapping a checkbox in the preview flips it in the
                                // source (#219). Completed-tasks grouping (#776) runs
                                // through [PendingTaskMoveController] for its ~1 s
                                // cancel window, FIFO queue, and single-Undo commit.
                                onToggleTask = { sourceLine ->
                                    pendingTaskController.onToggleTask(sourceLine)
                                },
                                pendingCompletedLines = pendingTaskController.pendingLines,
                                pendingStrikeAnimated = pendingStrikeAnimated,
                                onWikilinkClick = { linkTarget ->
                                    coroutineScope.launch {
                                        // `[[Note#Heading]]` opens "Note" (#608) — unless a note
                                        // is titled with the `#` in it ("C# basics"), which the
                                        // whole target still reaches first.
                                        val title = wikilinkNoteTarget(linkTarget) { candidate ->
                                            db.noteDao().getNoteByTitle(candidate) != null ||
                                                db.noteDao().countLockedNotesWithTitle(candidate) > 0 ||
                                                wikilinkTitleMatch(candidate, db.noteDao().getLinkableNoteTitles()) != null
                                        }
                                        if (title.isEmpty()) return@launch
                                        val localName = LocalMarkdownLink.fileName(title)
                                        val mirroredId = if (localName != null) {
                                            appSettings.syncFolderUriOrNull()?.let { uri ->
                                                withContext(Dispatchers.IO) {
                                                    NoteFolderMirror.noteIdForFileName(
                                                        context, uri, localName, appSettings.mirrorMetadata()
                                                    )
                                                }
                                            }
                                        } else null
                                        val existing = mirroredId?.let { db.noteDao().getNoteById(it) }
                                            ?: db.noteDao().getNoteByTitle(title)
                                        if (existing != null) {
                                            // The same verdict a `[text](file.md)` tap gets, so the two
                                            // link kinds cannot disagree about one note: trashed or
                                            // archived reads as "not found" before locked is asked,
                                            // as countLockedNotesWithTitle below already assumes (#262).
                                            when (val verdict = localNoteLinkVerdict(existing)) {
                                                is LocalNoteLinkResult.Open -> onNavigateToNote(verdict.noteId)
                                                LocalNoteLinkResult.Locked ->
                                                    Toast.makeText(context, R.string.wikilink_target_locked, Toast.LENGTH_SHORT).show()
                                                LocalNoteLinkResult.NotFound ->
                                                    Toast.makeText(context, R.string.quick_switcher_no_results, Toast.LENGTH_SHORT).show()
                                            }
                                        } else if (db.noteDao().countLockedNotesWithTitle(title) > 0) {
                                            // The note exists but lives in the Locked space.
                                            // Opening it here would bypass the passcode, and
                                            // creating a new one would leave two notes sharing
                                            // a title, so say where it is instead (#156). The
                                            // title is already visible in this note's body, so
                                            // naming its whereabouts leaks nothing new.
                                            Toast.makeText(
                                                context,
                                                R.string.wikilink_target_locked,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else if (localName != null) {
                                            Toast.makeText(context, R.string.quick_switcher_no_results, Toast.LENGTH_SHORT).show()
                                        } else {
                                            // No exact title: compare the way backlinks do, so
                                            // `[[project brief]]` opens "Project Brief" — the note
                                            // already listing this one under Linked from — rather
                                            // than creating a second note beside it (#602).
                                            val match = wikilinkTitleMatch(title, db.noteDao().getLinkableNoteTitles())
                                            if (match != null) {
                                                if (match.locked) {
                                                    Toast.makeText(context, R.string.wikilink_target_locked, Toast.LENGTH_SHORT).show()
                                                } else {
                                                    onNavigateToNote(match.id)
                                                }
                                                return@launch
                                            }

                                            val seed = "# $title\n\n"
                                            val newNote = com.markleaf.notes.domain.model.Note(
                                                id = java.util.UUID.randomUUID().toString(),
                                                title = title,
                                                contentMarkdown = seed,
                                                excerpt = "",
                                                createdAt = java.time.Instant.now(),
                                                updatedAt = java.time.Instant.now()
                                            )
                                            repo.createNote(newNote)
                                            onNavigateToNote(newNote.id)
                                        }
                                    }
                                },
                                onLocalLinkClick = { fileName ->
                                    coroutineScope.launch {
                                        val result = resolveLocalNoteLink(context, db, appSettings, fileName)
                                        // resolveLocalNoteLink suspends into Room, which resumes
                                        // its continuation on its own executor rather than
                                        // hopping back to Main (see MarkleafNavHost's
                                        // navigateOnMain doc and #235) — onNavigateToNote may be
                                        // a NavController.navigate call, which requires Main.
                                        withContext(Dispatchers.Main.immediate) {
                                            when (result) {
                                                is LocalNoteLinkResult.Open -> onNavigateToNote(result.noteId)
                                                LocalNoteLinkResult.Locked ->
                                                    Toast.makeText(context, R.string.wikilink_target_locked, Toast.LENGTH_SHORT).show()
                                                LocalNoteLinkResult.NotFound ->
                                                    Toast.makeText(context, R.string.quick_switcher_no_results, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                },
                                onImageLongPress = { path, currentAlt ->
                                    imageAltEditing = path to currentAlt
                                },
                                // Same scale as the editor (#346): the preview is the
                                // rendered form of the same text, and growing it grows
                                // the checkbox glyphs and link tap targets too.
                                fontScale = appSettings.editorFontSize.scale,
                                lineSpacing = appSettings.editorLineSpacing.factor,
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
    
                        // The same jump control as the editor (#214). Here the
                        // scroll position is known outright, so the direction is
                        // the honest one rather than inferred from a caret. Uses
                        // visibleLines, not previewLines: the LazyColumn this
                        // scrolls is the one MarkdownPreviewList actually laid
                        // out, which is shorter whenever a section is collapsed.
                        if (isLongEnoughToJump(editorState.text) && visibleLines.isNotEmpty()) {
                            val toBottom =
                                previewListState.firstVisibleItemIndex < visibleLines.size / 2
                            JumpToEndButton(
                                jumpsToBottom = toBottom,
                                onClick = {
                                    coroutineScope.launch {
                                        previewListState.animateScrollToItem(
                                            if (toBottom) visibleLines.lastIndex else 0
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 20.dp, bottom = 20.dp)
                            )
                        }
                    }
                }
            } else {
                // imePadding() shrinks the editor body when the soft keyboard is up so
                // BasicTextField's built-in cursor bring-into-view can keep the caret
                // above the keyboard. Without it, enableEdgeToEdge() lets the IME draw
                // over the last lines and they stay hidden (#136).
                //
                // consumeWindowInsets(paddingValues) is what stops that from becoming a
                // gap (#398). Insets are distances from the window edge, so two bottom
                // insets overlap rather than stack — which is why the framework's own
                // safeDrawing unions systemBars with ime and takes the *larger* of the
                // two. Scaffold hands us the navigation-bar inset in paddingValues but
                // does not mark it consumed, and plain Modifier.padding does not mark
                // it either, so imePadding() below would add the whole IME height on
                // top of it: navBar + ime instead of max(navBar, ime), leaving exactly
                // one navigation bar of dead space above the keyboard. Consuming it
                // here means imePadding() adds only (ime - navBar), so the sum is the
                // max the framework intends. With the keyboard down ime is 0 and the
                // navigation-bar padding from paddingValues stands on its own.
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .consumeWindowInsets(paddingValues)
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        // Undo is bound here rather than on the text field so it
                        // works wherever focus is inside the editor body — the
                        // find and replace fields included. Undoing a
                        // replace-all is the case that needs it most, and that
                        // is exactly when the Replace All button still has
                        // focus (#360). Nothing below this claims Ctrl+Z, so
                        // taking it on the preview pass costs nothing.
                        .onPreviewKeyEvent { event ->
                            val shortcut =
                                if (event.type == KeyEventType.KeyDown) event.toUndoAction() else null
                            when (shortcut) {
                                UndoAction.UNDO -> performUndo()
                                UndoAction.REDO -> performRedo()
                                null -> {}
                            }
                            shortcut != null
                        }
                ) {
                    // Gated on the mode it was opened in, as in the preview branch.
                    if (isFindOpen && !findOpenedInPreview && !isFocusMode) {
                        FindBar(
                            focusOnShow = findFocusPending,
                            onFocusRequested = { findFocusPending = false },
                            query = findQuery,
                            onQueryChange = {
                                findQuery = it
                                findIndex = 0
                            },
                            currentIndex = findIndex,
                            totalMatches = findMatches.size,
                            onPrev = {
                                if (findMatches.isNotEmpty()) {
                                    findIndex = (findIndex - 1 + findMatches.size) % findMatches.size
                                }
                            },
                            onNext = {
                                if (findMatches.isNotEmpty()) {
                                    findIndex = (findIndex + 1) % findMatches.size
                                }
                            },
                            onClose = {
                                isFindOpen = false
                                findQuery = ""
                                replaceQuery = ""
                                shouldRequestEditorFocus = true
                            },
                            replaceQuery = replaceQuery,
                            onReplaceQueryChange = { replaceQuery = it },
                            onReplaceOne = {
                                if (findMatches.isNotEmpty()) {
                                    val safeIndex = findIndex.coerceIn(findMatches.indices)
                                    val target = findMatches[safeIndex]
                                    applyEdit(replaceRange(editorState, target, replaceQuery))
                                    shouldRequestEditorFocus = true
                                    if (isLoaded) saver.requestSave()
                                }
                            },
                            onReplaceAll = {
                                if (findMatches.isNotEmpty()) {
                                    val count = findMatches.size
                                    applyEdit(replaceAllRanges(editorState, findMatches, replaceQuery))
                                    shouldRequestEditorFocus = true
                                    if (isLoaded) saver.requestSave()
                                    Toast.makeText(
                                        context,
                                        context.resources.getQuantityString(R.plurals.replace_all_done_format, count, count),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }

                    val colorScheme = MaterialTheme.colorScheme
                    val editorFontScale = appSettings.editorFontSize.scale
                    val editorLineSpacing = appSettings.editorLineSpacing.factor
                    val markdownSyntaxVisible =
                        appSettings.markdownSyntaxVisibility == MarkdownSyntaxVisibility.SHOW && !isFocusMode
                    // Stabilise the transformation instance: without `remember` a
                    // fresh MarkdownSyntaxVisualTransformation is allocated on every
                    // recomposition (i.e. every keystroke), which forces Compose to
                    // re-run the syntax filter over the whole document each time.
                    // Re-key only when the colours, body face, visibility, or text
                    // scale actually change.
                    val monospaceBody = MaterialTheme.typography.bodyLarge.fontFamily == SystemFaces.monospace
                    val faintMarkers = appSettings.faintMarkdownMarkers
                    val syntaxVisualTransformation =
                        remember(colorScheme, monospaceBody, faintMarkers, markdownSyntaxVisible, editorFontScale) {
                            if (markdownSyntaxVisible) {
                                MarkdownSyntaxVisualTransformation(
                                    markdownSyntaxColors(colorScheme, monospaceBody, faintMarkers),
                                    editorFontScale
                                )
                            } else {
                                VisualTransformation.None
                            }
                        }
                    val liveHints = remember(editorState.text, formattingHints) {
                        formattingHints?.at(editorState.text).orEmpty()
                    }
                    val markdownVisualTransformation = remember(syntaxVisualTransformation, liveHints, colorScheme) {
                        if (liveHints.isEmpty()) {
                            syntaxVisualTransformation
                        } else {
                            HintVisualTransformation(
                                syntaxVisualTransformation,
                                liveHints,
                                SpanStyle(color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                            )
                        }
                    }
                    val onQuickInsertPick: (QuickInsertCommand) -> Unit = pick@{ command ->
                        val query = detectQuickInsertQuery(editorState) ?: return@pick
                        HapticFeedback.light(context)
                        applyEdit(
                            applyQuickInsertCommand(
                                editorState,
                                query,
                                command,
                                tableHeaders = tableHeaders,
                                dateText = formatDate(LocalDateTime.now())
                            )
                        )
                        quickInsertSelectedIndex = 0
                        shouldRequestEditorFocus = true
                        if (isLoaded) saver.requestSave()
                        if (command == QuickInsertCommand.IMAGE) {
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        }
                        if (command == QuickInsertCommand.FILE) {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        }
                        if (command == QuickInsertCommand.RECORD) {
                            launchRecorder(recorderLauncher, context)
                        }
                        if (command == QuickInsertCommand.PICK_DATE) {
                            isPickingDate = true
                        }
                    }
                    if (titleSource.isNamedByHand && noteId != null && !isFocusMode) {
                        NoteNameField(
                            // A note with no name and no text has nothing to
                            // show but the hint — "Untitled" is a fallback for
                            // the list, not text to type after.
                            value = nameDraft
                                ?: if (storedName.isBlank() && editorState.text.isBlank()) "" else currentTitle,
                            onValueChange = { typed ->
                                nameDraft = typed
                                nameProblem = null
                            },
                            onCommit = {
                                val draft = nameDraft
                                if (draft != null) {
                                    coroutineScope.launch {
                                        val problem = renameNote(draft)
                                        // A slow folder write can finish after the field
                                        // was edited again; that newer text is not this
                                        // rename's to clear or judge.
                                        if (nameDraft == draft) {
                                            nameProblem = problem
                                            // Refused names stay in the field to be fixed;
                                            // the name the folder kept is shown as it is.
                                            if (problem == null || problem == NoteNames.Problem.FOLDER_KEPT_ANOTHER) {
                                                nameDraft = null
                                            }
                                        }
                                    }
                                }
                            },
                            problem = nameProblem,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .pointerInput(isFormattingExpanded) {
                                if (isFormattingExpanded) {
                                    awaitEachGesture {
                                        awaitFirstDown(pass = PointerEventPass.Initial)
                                        isFormattingExpanded = false
                                    }
                                }
                            },
                        contentAlignment = Alignment.TopStart
                    ) {
                        BasicTextField(
                            value = editorState,
                            onValueChange = { incoming ->
                                isFormattingExpanded = false
                                val result = MarkdownEditActions.applyAutoContinuation(
                                    editorState,
                                    incoming,
                                    autoContinuationGuard,
                                    indentParagraphs = appSettings.indentParagraphs
                                )
                                editorState = result.value
                                autoContinuationGuard = result
                                if (isLoaded) saver.requestSave()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(editorFocusRequester)
                                .onFocusChanged { isEditorFocused = it.isFocused }
                                .semantics { contentDescription = context.getString(R.string.note_content) }
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) {
                                        false
                                    } else {
                                        val quickInsertHandled =
                                            !isFocusMode && quickInsertQuery != null && quickInsertItems.isNotEmpty() &&
                                                when (event.key) {
                                                    Key.DirectionDown -> {
                                                        quickInsertSelectedIndex =
                                                            (quickInsertSelectedIndex + 1) % quickInsertItems.size
                                                        true
                                                    }
                                                    Key.DirectionUp -> {
                                                        quickInsertSelectedIndex =
                                                            (quickInsertSelectedIndex - 1 + quickInsertItems.size) %
                                                                quickInsertItems.size
                                                        true
                                                    }
                                                    Key.Enter -> {
                                                        val safeIndex =
                                                            safeQuickInsertIndex(
                                                                quickInsertSelectedIndex,
                                                                quickInsertItems.size
                                                            )
                                                        onQuickInsertPick(quickInsertItems[safeIndex].command)
                                                        true
                                                    }
                                                    else -> false
                                                }
                                        if (quickInsertHandled) {
                                            true
                                        } else if (event.key == Key.Tab) {
                                            applyEdit(
                                                if (event.isShiftPressed) {
                                                    MarkdownEditActions.outdent(editorState)
                                                } else {
                                                    MarkdownEditActions.indent(editorState)
                                                }
                                            )
                                            if (isLoaded) saver.requestSave()
                                            true
                                        } else {
                                            // Hardware-keyboard formatting shortcuts resolve through
                                            // the shared keymap in EditorFormattingAction.kt, the same
                                            // one the expanded panel uses.
                                            val shortcut = event.toFormattingAction()
                                            if (shortcut != null) {
                                                applyFormattingAction(shortcut)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    }
                                },
                            // Body text honours the text-size (#346) and line-spacing
                            // (#561) settings; at 1f each this is the untouched
                            // theme style.
                            textStyle = run {
                                val base = MaterialTheme.typography.bodyLarge
                                (if (editorFontScale == 1f && editorLineSpacing == 1f) base else base.copy(
                                    fontSize = base.fontSize * editorFontScale,
                                    lineHeight = base.lineHeight * editorFontScale * editorLineSpacing
                                )).copy(color = MaterialTheme.colorScheme.onBackground)
                            },
                            visualTransformation = markdownVisualTransformation,
                            // `BasicTextField` defaults its caret to opaque black, and
                            // this is the only field in the app that draws its own —
                            // every Material text field takes the colour from the theme.
                            // On a dark background the default was all but invisible
                            // while the drag handle beside it was themed, in both
                            // Markleaf Green and Material You (#283). `primary` is what
                            // the Material fields use, so the caret now matches them.
                            // Transparent only while stepCaretAwayAndBack runs.
                            cursorBrush = SolidColor(
                                if (isCaretStepping) Color.Transparent else colorScheme.primary
                            ),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxSize()) {
                                    innerTextField()
                                    if (editorState.text.isEmpty()) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize().padding(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.EditNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = stringResource(R.string.editor_empty_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = stringResource(R.string.editor_empty_hint),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(top = 6.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            )
                        )

                        // Jump to the far end of a long note (#214). Which end
                        // that is follows the caret: after a jump the caret is
                        // at the other end, so the button flips and the same
                        // spot takes you back. Hidden in focus mode, which
                        // exists to remove exactly this kind of furniture.
                        if (!isFocusMode && isLongEnoughToJump(editorState.text)) {
                            val toBottom =
                                editorState.selection.start < editorState.text.length / 2
                            JumpToEndButton(
                                jumpsToBottom = toBottom,
                                onClick = {
                                    editorState = editorState.copy(
                                        selection = TextRange(
                                            if (toBottom) editorState.text.length else 0
                                        )
                                    )
                                    shouldRequestEditorFocus = true
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }

                    if (quickInsertQuery != null && quickInsertItems.isNotEmpty() && !isFocusMode) {
                        QuickInsertPanel(
                            items = quickInsertItems,
                            selectedIndex = quickInsertSelectedIndex.coerceIn(quickInsertItems.indices),
                            onPick = onQuickInsertPick,
                            onDismiss = { quickInsertDismissedAt = quickInsertQuery?.start }
                        )
                    } else if (wikilinkQuery != null && wikilinkSuggestions.isNotEmpty() && !isFocusMode) {
                        WikilinkSuggestionsRow(
                            suggestions = wikilinkSuggestions,
                            onPick = { title ->
                                applyEdit(completeWikilink(editorState, title))
                                shouldRequestEditorFocus = true
                                if (isLoaded) saver.requestSave()
                            }
                        )
                    } else if (tagQuery != null && tagSuggestions.isNotEmpty() && !isFocusMode) {
                        TagSuggestionsRow(
                            suggestions = tagSuggestions,
                            onPick = { tag ->
                                applyEdit(completeTag(editorState, tag))
                                shouldRequestEditorFocus = true
                                if (isLoaded) saver.requestSave()
                            }
                        )
                    }

                    // The row now also carries undo, so "nothing to format" is
                    // no longer the only thing it could be showing: with the
                    // formatting button off, or with the find bar standing the
                    // formatting controls down, it still mounts once there is a
                    // step to go back to (#360).
                    val undoAvailable = !undoInTopBar && (undoHistory.canUndo || undoHistory.canRedo)
                    if (
                        !isEditorRowPreempted &&
                        (
                            showsFormattingEntry || showsSelectionActions || undoAvailable ||
                                rowSnippets.isNotEmpty() || rowActions.isNotEmpty() || showsMoveLine || showsRowPreview
                            )
                    ) {
                        val appBackground = (LocalAppColorScheme.current ?: MaterialTheme.colorScheme).background
                        EditorFormattingControls(
                            state = EditorFormattingUiState(
                                selectionActive = showsSelectionActions,
                                expanded = isFormattingExpanded,
                                enabled = isLoaded,
                                canUndo = undoHistory.canUndo,
                                canRedo = undoHistory.canRedo,
                                showFormattingEntry = showsFormattingEntry,
                                snippets = rowSnippets,
                                showUndo = !undoInTopBar,
                                showMoveLine = showsMoveLine,
                                canMoveLineUp = showsMoveLine &&
                                    MarkdownEditActions.canMoveLines(editorState, up = true),
                                canMoveLineDown = showsMoveLine &&
                                    MarkdownEditActions.canMoveLines(editorState, up = false),
                                showPreview = showsRowPreview,
                                canRecordAudio = canRecordAudio,
                                rowActions = rowActions,
                                dateExample = dateExample
                            ),
                            onExpandedChange = { expanded ->
                                isFormattingExpanded = expanded
                                if (!expanded) shouldRequestEditorFocus = true
                            },
                            onAction = applyFormattingAction,
                            // The row is in the app theme's colours (#678); the
                            // note's own colour is not its background.
                            backgroundColor = appBackground,
                            onUndo = performUndo,
                            onRedo = performRedo,
                            onSnippet = applySnippet,
                            onMoveLine = moveLine,
                            onPreview = togglePreview,
                            // The same line over the row as under the top bar, drawn
                            // across the body's 20dp side padding to the screen edges (#647).
                            modifier = Modifier.hairline(
                                MaterialTheme.colorScheme.outlineVariant,
                                atTop = true,
                                extend = 20.dp
                            ),
                            // The app's colour behind the row, across the body's
                            // 20dp side padding and its 12dp bottom padding, so
                            // the strip reaches the screen edges and the keyboard
                            // rather than floating on the note's colour (#678).
                            rowModifier = Modifier.drawBehind {
                                val side = 20.dp.toPx()
                                drawRect(
                                    color = appBackground,
                                    topLeft = Offset(-side, 0f),
                                    size = Size(size.width + 2 * side, size.height + 12.dp.toPx())
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (isPickingDate) {
        DateTimePickDialog(
            withTime = appSettings.dateInsertStyle.writesTime(appSettings.dateInsertPattern),
            onDismiss = {
                isPickingDate = false
                shouldRequestEditorFocus = true
            },
            onPick = { picked ->
                isPickingDate = false
                applyEdit(MarkdownEditActions.insertDate(editorState, formatDate(picked)))
                shouldRequestEditorFocus = true
                if (isLoaded) saver.requestSave()
            }
        )
    }

    imageAltEditing?.let { (path, currentAlt) ->
        ImageAltTextDialog(
            path = path,
            currentAlt = currentAlt,
            onConfirm = { newAlt ->
                applyEdit(replaceImageAlt(editorState, path, newAlt))
                if (isLoaded) saver.requestSave()
                imageAltEditing = null
            },
            onDismiss = { imageAltEditing = null }
        )
    }

    if (showDeleteConfirm && noteId != null) {
        DeleteConfirmDialog(
            onConfirm = {
                showDeleteConfirm = false
                coroutineScope.launch {
                    repo.moveToTrash(noteId)
                    onBack()
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showSetPasscodePrompt) {
        // The list's prompt (#155) without its "Open Settings" button: the
        // editor has no route to Settings of its own.
        AlertDialog(
            onDismissRequest = { showSetPasscodePrompt = false },
            icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            title = { Text(stringResource(R.string.locked_need_passcode_title)) },
            text = { Text(stringResource(R.string.locked_need_passcode_message)) },
            confirmButton = {
                TextButton(onClick = { showSetPasscodePrompt = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (isPickingTags) {
        TagPickerDialog(
            tags = allTags.map { it.name }.distinct(),
            noteText = editorState.text,
            onInsert = { picked ->
                isPickingTags = false
                applyEdit(insertTags(editorState, picked))
                shouldRequestEditorFocus = true
                if (isLoaded) saver.requestSave()
            },
            onDismiss = {
                isPickingTags = false
                shouldRequestEditorFocus = true
            }
        )
    }

    if (isPickingColor) {
        NoteColorDialog(
            current = noteColor,
            onPick = { color ->
                isPickingColor = false
                setNoteColor(color)
            },
            onDismiss = { isPickingColor = false }
        )
    }

    if (isPickingFont) {
        NoteFontDialog(
            current = noteFont,
            onPick = { font ->
                isPickingFont = false
                setNoteFont(font)
            },
            onDismiss = { isPickingFont = false }
        )
    }

    if (showInfo) {
        // The saved row, observed while the sheet is up so "Last edited" moves
        // when an autosave lands under it (#593). The text being typed is ahead
        // of it by at most the save delay.
        val infoNoteFlow = remember(noteId) {
            noteId?.let { repo.observeNote(it) } ?: flowOf(null)
        }
        val infoNote by infoNoteFlow.collectAsState(initial = null)
        EditorInfoSheet(
            state = EditorInfoUiState(
                statsText = editorStatsText,
                backlinks = backlinks,
                createdAt = infoNote?.createdAt,
                updatedAt = infoNote?.updatedAt
            ),
            onBacklinkClick = { id ->
                showInfo = false
                onNavigateToNote(id)
            },
            onDismiss = { showInfo = false }
        )
    }
}

/**
 * A 1dp line along the top or bottom edge, the editor's divider between its bars
 * and the text (#647). [extend] reaches past each side, for a row that sits inside
 * the body's horizontal padding but should divide the whole width. [color] is
 * the scheme's outlineVariant, which the note colour also sets (D089).
 */
private fun Modifier.hairline(color: Color, atTop: Boolean, extend: Dp = 0.dp): Modifier =
    // Over the content, not behind it: the top bar paints its own container
    // colour, which would cover a line drawn behind it.
    drawWithContent {
        drawContent()
        val stroke = 1.dp.toPx()
        val y = if (atTop) stroke / 2 else size.height - stroke / 2
        val reach = extend.toPx()
        drawLine(color, Offset(-reach, y), Offset(size.width + reach, y), strokeWidth = stroke)
    }

private fun isSystemAnimatorEnabled(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f) > 0f

@Suppress("DEPRECATION")
private fun announceCompletedTaskMove(view: View, message: String) {
    view.announceForAccessibility(message)
}
