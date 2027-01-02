package com.markleaf.notes.feature.editor

import com.markleaf.notes.domain.model.Note
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The check that lets a finished folder write stamp its note as in sync (#803). */
class IsSameSaveTest {

    private fun note(updatedAt: Instant) = Note(
        id = "n",
        title = "t",
        contentMarkdown = "body",
        excerpt = "",
        createdAt = Instant.EPOCH,
        updatedAt = updatedAt
    )

    @Test
    fun `a row read back in milliseconds is still the save that wrote it`() {
        val now = Instant.ofEpochSecond(1_800_000_000, 123_456_789)
        val stored = Instant.ofEpochMilli(now.toEpochMilli())
        assertTrue(isSameSave(note(stored), note(now)))
    }

    @Test
    fun `a later save is not the same one`() {
        val now = Instant.ofEpochSecond(1_800_000_000, 123_456_789)
        assertFalse(isSameSave(note(now.plusMillis(1)), note(now)))
    }
}
