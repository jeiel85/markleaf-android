package com.markleaf.notes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markleaf.notes.core.text.NoteTitleSource
import com.markleaf.notes.core.text.TitleExtractor
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository
import com.markleaf.notes.util.NoteLeftEmpty
import com.markleaf.notes.util.TagParser
import com.markleaf.notes.util.TrashPurge
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.UUID

class NotesViewModel(
    private val noteRepository: NoteRepository,
    /**
     * Indexes what a note's body holds, its `#tags` and `[[wikilinks]]`, for a
     * note created with text already in it (#755). The editor does this on
     * each save, but a note shared in from another app is not saved again
     * until it is edited, so without this its tags never reached the tag pane.
     * The default does nothing, for callers with no index to keep.
     */
    private val indexNote: suspend (Note) -> Unit = {}
) : ViewModel() {

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    /** The full, unfiltered note list. Used by the quick switcher so it can
     *  always reach every note regardless of the active tag filter. */
    val notes: StateFlow<List<Note>> = _notes

    // Tablet tag-rail filter. Null means "all notes". The rail passes a
    // normalized tag name; selecting a parent tag also matches its children.
    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag

    /** The note list actually shown in the list pane: [notes] filtered by
     *  [selectedTag]. Equals [notes] whenever no tag is selected (always the
     *  case on phones, which have no tag rail). */
    val displayedNotes: StateFlow<List<Note>> =
        combine(_notes, _selectedTag) { notes, tag ->
            if (tag == null) notes else notes.filter { noteMatchesTag(it, tag) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun selectTag(tag: String?) {
        _selectedTag.value = tag
    }

    private var startupTagApplied = false

    /**
     * Filters the list to the "Open the list on" tag (#545), once per list:
     * this view model lives as long as the list does, so coming back from a
     * note keeps whatever tag the reader switched to, and only reopening the
     * app starts on the setting again. [resolve] reads the setting; it runs
     * again if it is cancelled before it answers (a rotation mid-read), and a
     * tag the reader picked in the meantime wins over it.
     */
    suspend fun applyStartupTag(resolve: suspend () -> String?) {
        if (startupTagApplied) return
        val tag = resolve()
        startupTagApplied = true
        if (tag != null && _selectedTag.value == null) _selectedTag.value = tag
    }

    /**
     * How many conflict copies are waiting — the Conflict Center's own list,
     * counted. The list screen shows a banner while this is above zero, so a
     * copy the folder reconcile took in the background is seen the next time
     * the list is, rather than found by chance (#434).
     */
    val conflictCopyCount: StateFlow<Int> =
        noteRepository.observeConflictNotes()
            .map { it.size }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** One note's row, or null once it no longer exists. */
    fun observeNote(noteId: String): Flow<Note?> = noteRepository.observeNote(noteId)

    init {
        observeNotes()
    }

    private fun observeNotes() {
        viewModelScope.launch {
            // Re-filtered when the editor releases a note it keeps (#262), which
            // may not change the row at all: a name typed as "Untitled".
            combine(noteRepository.observeNotes(), UntouchedNewNotes.releases) { noteList, _ ->
                UntouchedNewNotes.withoutUntouched(noteList)
            }.collect { _notes.value = it }
        }
    }

    /**
     * Create a note, optionally seeded with [initialContent] (shared text, a
     * widget quick note). [titleSource] is the user's title rule (#280) — the
     * default matters only for a caller with no settings to hand, since an
     * empty note has no title to derive either way.
     *
     * [draft] marks a blank note started by "+" or the new-note shortcut,
     * which the editor deletes again if it is left empty: the list leaves it
     * out until it holds something (#633). Every other caller saves a note
     * on purpose — "Save as note" from the viewer may save an empty file, and
     * that one is listed at once (Codex on #635).
     */
    suspend fun createNote(
        initialContent: String = "",
        titleSource: NoteTitleSource = NoteTitleSource.FIRST_HEADING,
        createdAt: Instant? = null,
        updatedAt: Instant? = null,
        draft: Boolean = false
    ): Note {
        val now = Instant.now()
        val newNote = Note(
            id = UUID.randomUUID().toString(),
            title = if (initialContent.isBlank()) {
                ""
            } else {
                TitleExtractor.extractTitle(initialContent, titleSource)
            },
            contentMarkdown = initialContent,
            excerpt = if (initialContent.isBlank()) {
                ""
            } else {
                TitleExtractor.generateExcerpt(initialContent, titleSource)
            },
            createdAt = createdAt ?: updatedAt ?: now,
            updatedAt = updatedAt ?: createdAt ?: now
        )
        // Before the insert, so the list never draws the blank row (#633).
        if (draft && initialContent.isBlank()) UntouchedNewNotes.add(newNote.id)
        noteRepository.createNote(newNote)
        // A blank note has nothing to index, and the editor indexes it at its
        // first save. A seeded one may never be saved again (#755).
        if (initialContent.isNotBlank()) indexNote(newNote)
        return newNote
    }

    fun moveToTrash(noteId: String) {
        viewModelScope.launch {
            noteRepository.moveToTrash(noteId)
        }
    }

    fun setPinned(noteId: String, pinned: Boolean) {
        viewModelScope.launch {
            noteRepository.setPinned(noteId, pinned)
        }
    }

    fun setArchived(noteId: String, archived: Boolean) {
        viewModelScope.launch {
            noteRepository.setArchived(noteId, archived)
        }
    }

    /** Move a note into the passcode-gated "Locked notes" space (#155). It drops
     *  out of this list immediately because observeNotes filters `locked = 0`. */
    fun setLocked(noteId: String, locked: Boolean) {
        viewModelScope.launch {
            noteRepository.setLocked(noteId, locked)
        }
    }

    // A selection's actions (#596): the calls above, for several notes at once.

    fun moveToTrash(noteIds: Collection<String>) {
        viewModelScope.launch { noteRepository.moveToTrash(noteIds) }
    }

    /** The Undo for the last move to the trash, kept across navigation (#262). */
    val trashUndo = PendingTrashUndo()

    /** Moves [noteIds] to the trash and offers to undo it. */
    fun moveToTrashWithUndo(noteIds: List<String>) {
        moveToTrash(noteIds)
        trashUndo.offer(noteIds)
    }

    /** The snackbar for [move] finished; [undo] when its action was tapped. */
    fun settleTrashUndo(move: PendingTrashUndo.Move, undo: Boolean) {
        if (trashUndo.settle(move) && undo) restoreFromTrash(move.noteIds)
    }

    fun setPinned(noteIds: Collection<String>, pinned: Boolean) {
        viewModelScope.launch { noteRepository.setPinned(noteIds, pinned) }
    }

    fun setArchived(noteIds: Collection<String>, archived: Boolean) {
        viewModelScope.launch { noteRepository.setArchived(noteIds, archived) }
    }

    fun setLocked(noteIds: Collection<String>, locked: Boolean) {
        viewModelScope.launch { noteRepository.setLocked(noteIds, locked) }
    }

    /** Undo for a move to the trash. Under the retention sweep's lock, as the
     *  Trash screen's Restore is, so the sweep never deletes a note restored
     *  under it (#566). */
    fun restoreFromTrash(noteIds: Collection<String>) {
        viewModelScope.launch {
            TrashPurge.lock.withLock { noteRepository.restoreFromTrash(noteIds) }
        }
    }

    fun reorderNotes(reorderedNotes: List<Note>) {
        viewModelScope.launch {
            _notes.value = reorderedNotes
            noteRepository.reorderNotes(reorderedNotes)
        }
    }
}

/**
 * Whether [note] carries [tag] (or a child of it). Tags are parsed from the note
 * body via [TagParser] and normalized, so this matches the same hashtags the tag
 * index and the rail show. Selecting a parent tag (`#project`) also matches its
 * descendants (`#project/site`), mirroring Bear's nested-tag behaviour.
 */
/**
 * The tag the list opens on (#545): the "Open the list on" setting, or null for
 * all notes when it is unset or no visible tag is it or under it any more — a
 * tag renamed or deleted since it was picked, or one whose notes are all in
 * the trash. A parent with only child tags still counts, as on the tag rail.
 */
internal fun startupTag(setting: String?, visibleTagNames: List<String>): String? {
    val needle = setting?.let(TagParser::normalizeTagName)?.takeIf { it.isNotEmpty() } ?: return null
    val exists = visibleTagNames.any { name ->
        val normalized = TagParser.normalizeTagName(name)
        normalized == needle || normalized.startsWith("$needle/")
    }
    return needle.takeIf { exists }
}

internal fun noteMatchesTag(note: Note, tag: String): Boolean {
    val needle = TagParser.normalizeTagName(tag)
    if (needle.isEmpty()) return false
    val noteTags = TagParser.parseTags(note.contentMarkdown).map { TagParser.normalizeTagName(it) }
    return noteTags.any { it == needle || it.startsWith("$needle/") }
}

/**
 * Notes made by "+" that nothing has been written into yet, kept out of the
 * list (#633).
 *
 * "+" inserts the note before the editor opens, and leaving it empty deletes
 * it again. In between, the list drew a blank row twice: while the editor slid
 * in, and while it slid out before the delete landed. A note is listed from
 * the first emission in which it holds anything — text, or a name given by
 * hand — and from then on stays listed whatever it holds, so a note emptied
 * later is not hidden.
 *
 * One exception, until its first visit ends: a new note typed into and cleared
 * again is one the editor deletes on leaving, so the editor says while it holds
 * the note that way ([heldEmpty], [notHeldEmpty]) and the list leaves it out
 * (#782). Without that its blank "Untitled" row showed for a moment on the way
 * back, until the delete landed.
 *
 * Process-wide rather than per view model: the widget's and the shortcut's
 * new note come from another [NotesViewModel] than the list's. The set only
 * grows by one id per untouched note, and a process restart clears it, which
 * at worst lists a blank note as before.
 */
internal object UntouchedNewNotes {
    private val ids: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // New notes whose first visit has not ended. Apart from [ids], which drops
    // a note as soon as its row holds anything.
    private val firstVisit: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // Those of [firstVisit] the editor would delete if it were left right now.
    // Hidden whatever the row says: inside the autosave's debounce it still
    // holds the text that was just cleared.
    private val heldEmpty: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // The note the last process was killed holding empty, until the start has
    // decided about it. See [awaitStartCheck].
    @Volatile
    private var awaitingStartCheck: String? = null
    private val released = MutableStateFlow(0)

    /** Ticks when a note is hidden or listed here, so a list re-filters without a new row. */
    val releases: StateFlow<Int> = released

    fun add(id: String) {
        ids += id
        firstVisit += id
    }

    /**
     * The editor holds [id] with nothing in it and would delete it on leaving.
     * Only a new note on its first visit is hidden for that; any other note
     * stays in the list, which on a tablet is open beside the editor.
     */
    fun heldEmpty(id: String) {
        if (id in firstVisit && heldEmpty.add(id)) released.update { it + 1 }
    }

    /** The editor would keep [id] again: something was typed, or it was named. */
    fun notHeldEmpty(id: String) {
        if (heldEmpty.remove(id)) released.update { it + 1 }
    }

    /**
     * Lists [id] from now on, whatever it holds. The editor calls this when it
     * leaves a note it keeps: one with a name given by hand, or pinned, locked
     * or archived while open. Without it a note kept empty under a name typed
     * as exactly the default stayed out of the list until a restart (#262).
     */
    fun release(id: String) {
        firstVisit -= id
        val wasHeldEmpty = heldEmpty.remove(id)
        if (ids.remove(id) || wasHeldEmpty) released.update { it + 1 }
    }

    /**
     * [id] is the note a killed process was holding empty, which this start is
     * about to look at and usually delete ([NoteLeftEmpty]). Its blank row is
     * left out from the list's first draw on, or it showed for a moment before
     * the delete landed (#782). Only while the row is blank: anything written
     * in it is listed whether or not the check ever runs.
     */
    fun awaitStartCheck(id: String) {
        awaitingStartCheck = id
        released.update { it + 1 }
    }

    /** The start keeps the note it looked at, so its row is listed as before. */
    fun keptByStartCheck() {
        if (awaitingStartCheck == null) return
        awaitingStartCheck = null
        released.update { it + 1 }
    }

    fun withoutUntouched(notes: List<Note>): List<Note> {
        val awaiting = awaitingStartCheck
        if (ids.isEmpty() && heldEmpty.isEmpty() && awaiting == null) return notes
        return notes.filter { note ->
            if (note.id == awaiting && NoteLeftEmpty.isStillEmpty(note)) return@filter false
            if (note.id in heldEmpty) return@filter false
            if (note.id !in ids) return@filter true
            if (!isUntouched(note)) {
                ids -= note.id
                true
            } else {
                false
            }
        }
    }

    // "# " is what "Start new notes with a heading" puts in an empty note,
    // and an autosave of it stores the title an empty body gets. A name typed
    // by hand is anything else; one typed as exactly that default can't be
    // told apart here, so the editor [release]s the note when it keeps it.
    private fun isUntouched(note: Note): Boolean {
        val text = note.contentMarkdown
        val emptyBody = text.isBlank() || text.trim() == "#"
        val defaultName = note.title.isBlank() || note.title == TitleExtractor.extractTitle("")
        return emptyBody && defaultName
    }

    // [released] is a tick, not a count anyone reads, so it is not reset: a
    // view model a previous test left collecting would wake on it.
    internal fun clearForTest() {
        ids.clear()
        firstVisit.clear()
        heldEmpty.clear()
        awaitingStartCheck = null
    }
}
