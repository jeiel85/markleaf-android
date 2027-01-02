package com.markleaf.notes.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The record of a save handed off when the app stops (#803 review). */
class StopFlushTest {

    @Test
    fun undoingAFlushedCheckIsNotOverwrittenWhenItsRowArrives() {
        val before = "- [ ] a"
        val checked = "- [x] a"
        // Without the record, the late row reads as news from the folder.
        assertEquals(checked, editorLiveRefreshText(before, before, checked))

        val flush = StopFlush().apply { onFlushed(checked) }
        val agreed = if (flush.isOwnWrite(checked)) checked else before
        assertNull(editorLiveRefreshText(before, agreed, checked))
    }

    @Test
    fun aRowIsTheFlushComingBackOnlyOnceAndOnlyWithItsText() {
        val flush = StopFlush()
        assertFalse(flush.isOwnWrite("text"))
        flush.onFlushed("text")
        assertFalse(flush.isOwnWrite("other"))
        assertTrue(flush.isOwnWrite("text"))
        assertFalse(flush.isOwnWrite("text"))
    }

    @Test
    fun closingWhileStoppedDoesNotQueueTheSameTextAgain() {
        val flush = StopFlush().apply { onFlushed("text") }
        assertTrue(flush.alreadySaves("text"))
        assertFalse(flush.alreadySaves("newer"))
        flush.onStarted()
        assertFalse(flush.alreadySaves("text"))
    }
}
