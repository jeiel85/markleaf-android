package com.markleaf.notes.feature.editor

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
 */
internal object EditorPendingSaves {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val inFlight = HashMap<String, Job>()

    fun launch(
        noteId: String,
        targetScope: CoroutineScope = scope,
        block: suspend () -> Unit
    ): Job {
        val job: Job
        synchronized(lock) {
            val previous = inFlight[noteId]
            job = targetScope.launch(start = CoroutineStart.LAZY) {
                previous?.join()
                block()
            }
            inFlight[noteId] = job
        }
        job.invokeOnCompletion {
            synchronized(lock) {
                if (inFlight[noteId] === job) {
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
            pending.join()
        }
    }
}
