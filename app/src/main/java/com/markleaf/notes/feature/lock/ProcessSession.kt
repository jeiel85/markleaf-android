package com.markleaf.notes.feature.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.markleaf.notes.domain.repository.NoteRepository
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Names the running process, so that saved state can tell whether it was written
 * by this process or by an earlier one.
 *
 * Saving this id beside a piece of state, rather than keeping the state out of
 * `rememberSaveable`, is what lets it survive a rotation and a trip to another
 * destination while still ending with the process.
 */
internal object ProcessSession {
    var id: String = UUID.randomUUID().toString()
        private set

    /**
     * Whether the Locked notes passcode has been accepted in this process.
     *
     * The editor refuses a locked note without it. [RestoredEditorGate] relies on a
     * saved id, and state saved by an earlier version of the app does not have one.
     */
    var passcodeAccepted = false

    /** Stands in for a process restart, which a test cannot perform. */
    @VisibleForTesting
    fun startNew() {
        id = UUID.randomUUID().toString()
        passcodeAccepted = false
    }
}

/**
 * Shows an editor that was restored from an earlier process only once its note is
 * known not to be locked.
 *
 * Input: the note's id, where to read it, and how to leave. Output: [content], or
 * nothing followed by [onLocked].
 *
 * A wrapper rather than a check inside the editor because the editor loads the
 * note, registers its autosave and draws as soon as it is composed. Leaving is
 * enough for a locked note: the screen underneath is Locked notes, which asks for
 * the passcode again. An editor opened in this process composes at once.
 */
@Composable
internal fun RestoredEditorGate(
    noteId: String?,
    noteRepository: NoteRepository,
    onLocked: () -> Unit,
    content: @Composable () -> Unit
) {
    var checkedIn by rememberSaveable(noteId) { mutableStateOf(ProcessSession.id) }
    val leave by rememberUpdatedState(onLocked)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (checkedIn == ProcessSession.id) {
        content()
        return
    }
    LaunchedEffect(noteId) {
        val locked = noteId?.let { noteRepository.getNote(it) }?.locked == true
        // Room may resume on its own thread, and leaving drives the NavController.
        withContext(Dispatchers.Main.immediate) {
            if (locked) {
                // During a back gesture this is composed while the screen above it is
                // still the current one, and leaving would then do nothing for good.
                lifecycle.withResumed { leave() }
            } else {
                checkedIn = ProcessSession.id
            }
        }
    }
}
