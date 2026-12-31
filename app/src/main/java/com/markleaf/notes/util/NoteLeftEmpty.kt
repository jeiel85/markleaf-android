package com.markleaf.notes.util

import android.content.Context
import android.util.Log
import com.markleaf.notes.BuildConfig
import com.markleaf.notes.core.text.TitleExtractor
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.sync.syncFolderUriOrNull
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.domain.repository.NoteRepository
import com.markleaf.notes.ui.viewmodel.UntouchedNewNotes
import com.markleaf.notes.widget.WidgetRefresh
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Finishes the empty-note discard (#405) for a note whose editor never got to
 * close (#768).
 *
 * The editor removes a note left with nothing in it when it closes. A process
 * killed with the editor still open — force-stopped, or swiped out of the
 * recent apps — never closes it, so a note typed into and cleared again came
 * back on the next start as a blank "Untitled" row. The editor therefore
 * records the note it is holding empty
 * ([AppSettingsRepository.setNoteHeldEmpty]), and the next start of the app
 * looks at that one note again.
 *
 * The record only says where to look. What is deleted is decided here, from the
 * row as it is now, and every doubt keeps the note.
 */
internal object NoteLeftEmpty {
    private val noActivityYet = AtomicBoolean(true)

    /**
     * True for the first activity this process creates, false from then on.
     *
     * [discard] is safe only while no editor can be open, and a recorded note
     * may be the one an editor in this same process is showing right now: a
     * second activity started by a share while the first sits on the note, or
     * an activity recreated on top of its restored editor. The first activity
     * of a process, started without saved state, has neither behind it. Called
     * on every creation, restored ones included, so that a process whose first
     * activity was a restored one never qualifies later.
     *
     * A later activity also ends a check the first one never got to: rotated
     * behind the app lock, it is recreated before the host that runs [discard]
     * was ever composed. Its note is kept until the next start, so it must not
     * stay hidden from the list ([hideUntilDiscard], #782).
     */
    fun claimFirstActivity(): Boolean {
        val first = noActivityYet.getAndSet(false)
        if (!first) UntouchedNewNotes.keptByStartCheck()
        return first
    }

    /**
     * Whether [note] still holds nothing and nothing has been decided about it.
     *
     * The second half is the editor's own two reasons for keeping an empty
     * note it leaves: one that was pinned, archived, locked or trashed is where
     * the user put it, and one whose emptiness the sync folder confirmed
     * (`lastImportedAt == updatedAt`) is empty there too, not only here (#443).
     * The first half is stricter than the editor, which trusts what is on its
     * screen: only the row is left to go by, so the body has to be blank and
     * the name the one an empty note gets. A note killed inside the autosave's
     * debounce still holds its last saved text, and is kept.
     */
    fun isStillEmpty(note: Note): Boolean {
        val defaultName = note.title.isBlank() || note.title == TitleExtractor.extractTitle("")
        val placedSomewhere = note.trashed || note.archived || note.locked || note.pinned
        val emptinessConfirmed = note.lastImportedAt != null && note.lastImportedAt == note.updatedAt
        return note.contentMarkdown.isBlank() && defaultName && !placedSomewhere && !emptinessConfirmed
    }

    /**
     * Keeps the recorded note's blank row out of the notes list until [discard]
     * has decided about it (#782). Runs before anything is composed, so the
     * list's first draw already leaves it out; hiding it from [discard] itself
     * would race the list's own first query.
     */
    suspend fun hideUntilDiscard(settingsRepository: AppSettingsRepository) {
        try {
            settingsRepository.noteHeldEmpty()?.let(UntouchedNewNotes::awaitStartCheck)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // Only the look of the first moment is at stake; the start goes on.
            if (BuildConfig.DEBUG) Log.d("NoteLeftEmpty", "could not read the record", error)
        }
    }

    /**
     * Deletes the recorded note if it [isStillEmpty], and forgets the record.
     * Returns whether a note was deleted.
     *
     * [opening] is a note this launch is about to open by request (a widget
     * tap): that one is left alone, record and all, because its editor takes
     * over both the moment it opens.
     *
     * With a sync folder linked nothing is deleted. Removing a row whose file
     * is still in the folder lets the next reconcile read that file back as a
     * note it has never seen (see [TrashPurge.purgeExpired]), and this runs
     * beside the reconcile the activity starts on resume. The blank row stays
     * listed there, as it did before.
     */
    suspend fun discard(
        context: Context,
        repository: NoteRepository,
        settingsRepository: AppSettingsRepository,
        opening: String? = null
    ): Boolean {
        var deleted = false
        return try {
            val id = settingsRepository.noteHeldEmpty() ?: return false
            if (id == opening) return false
            val syncing = settingsRepository.settings.first().syncFolderUriOrNull() != null
            val note = repository.getNote(id)
            val deleting = note != null && !syncing && isStillEmpty(note)
            // Not left half done by an activity that is recreated meanwhile: a
            // row gone with its attachments still on disk has nothing left to
            // find them by.
            withContext(NonCancellable) {
                if (deleting) {
                    repository.deleteForever(id)
                    deleted = true
                    withContext(Dispatchers.IO) { AttachmentManager.deleteAllForNote(context, id) }
                    WidgetRefresh.notesChanged(context)
                }
                settingsRepository.clearNoteHeldEmpty(id)
            }
            deleting
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // Best effort, like the editor's own discard: a failure here must
            // not stop the launch over a note nobody was trying to keep.
            if (BuildConfig.DEBUG) Log.d("NoteLeftEmpty", "discard failed", error)
            false
        } finally {
            // Not after a delete: the list may still hold the row it read
            // before, and listing that again is the flash this avoids.
            if (!deleted) UntouchedNewNotes.keptByStartCheck()
        }
    }
}
