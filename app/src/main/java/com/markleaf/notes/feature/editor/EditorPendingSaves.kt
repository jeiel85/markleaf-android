package com.markleaf.notes.feature.editor

import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-scoped persistence queue for editor saves triggered while an
 * `Activity` or composition is tearing down — for example flushing a pending
 * Preview checkbox move on `ON_STOP` or saving unsaved text in
 * `DisposableEffect.onDispose` during a configuration change.
 *
 * Because [scope] outlives the `Activity` and `MarkleafNavHost`'s
 * `rememberCoroutineScope()`, an in-flight save is not cancelled by rotation.
 * Chaining jobs per `noteId` and calling [await] before the recreated
 * `EditorScreen` reads Room ensures strict happens-before ordering: the new
 * instance neither loads stale pre-flush text nor overwrites the flushed write.
 *
 * [await] waits for the Room row only, not for the sync folder write that may
 * follow it in the same job: that one can take seconds on a cloud provider, and
 * the editor would stay blank for as long. For the same reason a save waits for
 * the row of the one before it, and for its folder write only when it is about
 * to start its own, so the file still ends up with the newest text.
 */
internal object EditorPendingSaves {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private class Pending(val job: Job, val rowSaved: CompletableJob)

    private val inFlight = HashMap<String, Pending>()

    /**
     * Runs [block] after the rows already queued for [noteId] are written. The
     * block calls its `rowSaved` argument once its own Room row is written,
     * which suspends until the previous save has finished altogether; a block
     * that never calls it counts as saved when it ends.
     */
    fun launch(
        noteId: String,
        targetScope: CoroutineScope = scope,
        block: suspend (rowSaved: suspend () -> Unit) -> Unit
    ): Job {
        val rowSaved = Job()
        val job: Job
        synchronized(lock) {
            val previous = inFlight[noteId]
            job = targetScope.launch(start = CoroutineStart.LAZY) {
                previous?.rowSaved?.join()
                block {
                    rowSaved.complete()
                    previous?.job?.join()
                }
            }
            inFlight[noteId] = Pending(job, rowSaved)
        }
        job.invokeOnCompletion {
            rowSaved.complete()
            synchronized(lock) {
                if (inFlight[noteId]?.job === job) {
                    inFlight.remove(noteId)
                }
            }
        }
        job.start()
        return job
    }

    suspend fun await(noteId: String) {
        while (true) {
            val pending = synchronized(lock) { inFlight[noteId] } ?: return
            pending.rowSaved.join()
            // A save queued while this one was awaited has its own row to write.
            if (synchronized(lock) { inFlight[noteId].let { it == null || it === pending } }) return
        }
    }
}
