package com.markleaf.notes.feature.editor

import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorPendingSavesTest {

    @Test
    fun awaitWaitsForInFlightSaveBeforeReturning() = runBlocking {
        val noteId = UUID.randomUUID().toString()
        val saveStarted = CompletableDeferred<Unit>()
        val allowFinish = CompletableDeferred<Unit>()
        val persisted = AtomicReference("before")

        EditorPendingSaves.launch(noteId) {
            saveStarted.complete(Unit)
            allowFinish.await()
            persisted.set("after")
        }
        saveStarted.await()

        val reader = async(Dispatchers.Default) {
            EditorPendingSaves.await(noteId)
            persisted.get()
        }
        assertFalse(reader.isCompleted)

        allowFinish.complete(Unit)
        assertEquals("after", reader.await())
    }

    @Test
    fun chainedSavesForSameNoteRunInOrderAndAwaitWaitsForAll() = runBlocking {
        val noteId = UUID.randomUUID().toString()
        val firstStarted = CompletableDeferred<Unit>()
        val allowFirstFinish = CompletableDeferred<Unit>()
        val events = CopyOnWriteArrayList<String>()

        EditorPendingSaves.launch(noteId) {
            firstStarted.complete(Unit)
            events += "first-start"
            allowFirstFinish.await()
            events += "first-end"
        }
        firstStarted.await()

        EditorPendingSaves.launch(noteId) {
            events += "second"
        }

        val reader = async(Dispatchers.Default) {
            EditorPendingSaves.await(noteId)
            events += "read"
        }

        allowFirstFinish.complete(Unit)
        reader.await()

        assertEquals(listOf("first-start", "first-end", "second", "read"), events.toList())
    }

    @Test
    fun defaultScopeSurvivesCancelledCallerScope() = runBlocking {
        val noteId = UUID.randomUUID().toString()
        val saveStarted = CompletableDeferred<Unit>()
        val allowFinish = CompletableDeferred<Unit>()
        val completed = CompletableDeferred<Boolean>()
        val callerScope = CoroutineScope(Job() + Dispatchers.Default)
        val launched = CompletableDeferred<Job>()

        callerScope.launch {
            val saveJob = EditorPendingSaves.launch(noteId) {
                saveStarted.complete(Unit)
                allowFinish.await()
                completed.complete(true)
            }
            launched.complete(saveJob)
        }
        val saveJob = launched.await()
        saveStarted.await()
        callerScope.cancel()

        assertTrue(saveJob.isActive)
        allowFinish.complete(Unit)
        EditorPendingSaves.await(noteId)
        assertTrue(completed.await())
    }

    @Test
    fun savesForDifferentNotesDoNotBlockEachOther() = runBlocking {
        val noteA = UUID.randomUUID().toString()
        val noteB = UUID.randomUUID().toString()
        val startedA = CompletableDeferred<Unit>()
        val releaseA = CompletableDeferred<Unit>()

        EditorPendingSaves.launch(noteA) {
            startedA.complete(Unit)
            releaseA.await()
        }
        startedA.await()

        // Must return immediately without waiting on noteA.
        EditorPendingSaves.await(noteB)

        releaseA.complete(Unit)
        EditorPendingSaves.await(noteA)
    }

    @Test
    fun awaitReturnsOnceTheRowIsSavedWithoutWaitingForTheRestOfTheJob() = runBlocking {
        val noteId = "row-saved-${System.nanoTime()}"
        val folderWritten = CompletableDeferred<Unit>()

        val job = EditorPendingSaves.launch(noteId) { rowSaved ->
            rowSaved()
            // A sync folder write on a slow provider.
            folderWritten.await()
        }

        withTimeout(5_000) { EditorPendingSaves.await(noteId) }
        assertTrue(job.isActive)

        folderWritten.complete(Unit)
        job.join()
    }

    @Test
    fun aSecondSaveWritesItsRowWithoutWaitingForTheFirstFolderWrite() = runBlocking {
        val noteId = UUID.randomUUID().toString()
        val firstFolderWrite = CompletableDeferred<Unit>()
        val events = CopyOnWriteArrayList<String>()

        EditorPendingSaves.launch(noteId) { rowSaved ->
            events += "row 1"
            rowSaved()
            firstFolderWrite.await()
            events += "folder 1"
        }
        val second = EditorPendingSaves.launch(noteId) { rowSaved ->
            events += "row 2"
            rowSaved()
            events += "folder 2"
        }

        withTimeout(5_000) { EditorPendingSaves.await(noteId) }
        assertEquals(listOf("row 1", "row 2"), events.toList())

        firstFolderWrite.complete(Unit)
        second.join()
        assertEquals(listOf("row 1", "row 2", "folder 1", "folder 2"), events.toList())
    }
}
