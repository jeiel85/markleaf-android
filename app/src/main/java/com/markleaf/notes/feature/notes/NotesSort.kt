package com.markleaf.notes.feature.notes

import com.markleaf.notes.data.settings.NotesSortMode
import com.markleaf.notes.domain.model.Note

/**
 * The order a sort mode stands for, on its own. Title comparisons ignore case;
 * untitled notes group together at the start of A→Z (and the end of Z→A) rather
 * than being special-cased.
 */
internal fun NotesSortMode.comparator(): Comparator<Note> = when (this) {
    NotesSortMode.UPDATED_DESC -> compareByDescending { it.updatedAt }
    NotesSortMode.UPDATED_ASC -> compareBy { it.updatedAt }
    NotesSortMode.CREATED_DESC -> compareByDescending { it.createdAt }
    NotesSortMode.CREATED_ASC -> compareBy { it.createdAt }
    NotesSortMode.TITLE_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    NotesSortMode.TITLE_DESC -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }
    // Every note starts at sortOrder 0, so until the user moves one the
    // custom order is newest-edited first, and a new note (also 0) appears at
    // the top rather than below everything arranged so far.
    NotesSortMode.MANUAL -> compareBy<Note> { it.sortOrder }.thenByDescending { it.updatedAt }
}

/**
 * Orders the notes list for the top-bar sort menu (#191). Pinned notes always
 * come first — pinning is an explicit user intent that outranks any sort — and
 * the chosen order is applied within the pinned and unpinned groups alike.
 */
internal fun sortNotesForDisplay(notes: List<Note>, mode: NotesSortMode): List<Note> =
    notes.sortedWith(compareByDescending<Note> { it.pinned }.then(mode.comparator()))

/**
 * Orders the archive for its own sort menu (#592). Unlike the notes list, a
 * pinned note gets no head start: the archive shows no pin, so a note that was
 * pinned before it was archived would sit at the top for no visible reason.
 */
internal fun sortArchivedNotes(notes: List<Note>, mode: NotesSortMode): List<Note> =
    notes.sortedWith(mode.comparator())

/**
 * The custom order after moving [noteId] one place up or down (#698), or null
 * when it has no neighbour that way. The neighbour is the note next to it in
 * [visible] — the section the user sees, which may be a tag group or a
 * filtered list — and the move is made in the order of [all] active notes, so
 * notes hidden by a filter keep their places. Returns [all] in its new order,
 * each note's `sortOrder` set to its position.
 */
internal fun moveInManualOrder(
    all: List<Note>,
    visible: List<Note>,
    noteId: String,
    up: Boolean
): List<Note>? {
    val at = visible.indexOfFirst { it.id == noteId }
    if (at < 0) return null
    val neighbour = visible.getOrNull(if (up) at - 1 else at + 1) ?: return null
    val ordered = sortNotesForDisplay(all, NotesSortMode.MANUAL).toMutableList()
    val moving = ordered.firstOrNull { it.id == noteId } ?: return null
    ordered.remove(moving)
    val target = ordered.indexOfFirst { it.id == neighbour.id }
    if (target < 0) return null
    ordered.add(if (up) target else target + 1, moving)
    return ordered.mapIndexed { index, note -> note.copy(sortOrder = index) }
}
