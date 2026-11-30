package com.markleaf.notes.feature.notes

import com.markleaf.notes.data.settings.NotesSortMode
import com.markleaf.notes.domain.model.Note
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The list grouped by tag (#632). */
class TagGroupsTest {

    private var clock = 0L

    private fun note(id: String, content: String, pinned: Boolean = false): Note {
        clock += 1
        return Note(
            id = id,
            title = id,
            contentMarkdown = content,
            excerpt = "",
            createdAt = Instant.ofEpochSecond(clock),
            updatedAt = Instant.ofEpochSecond(clock),
            pinned = pinned
        )
    }

    private fun List<TagGroup>.shape() = map { group -> group.key to group.notes.map { it.id } }

    @Test
    fun `pinned and untagged lead, then one group per tag`() {
        val notes = listOf(
            note("plain", "Groceries"),
            note("work1", "Standup #work"),
            note("pin", "Keys #home", pinned = true),
            note("journal", "Today #journal")
        )

        val groups = groupNotesByTag(notes, NotesSortMode.UPDATED_DESC)

        assertEquals(
            listOf(
                PINNED_GROUP to listOf("pin"),
                UNTAGGED_GROUP to listOf("plain"),
                "#journal" to listOf("journal"),
                "#work" to listOf("work1")
            ),
            groups.shape()
        )
    }

    @Test
    fun `a nested tag counts under its top-level tag, and case doesn't split a group`() {
        val notes = listOf(
            note("a", "#Work/site visit"),
            note("b", "#work meeting"),
            note("c", "#WORK/plans")
        )

        val groups = groupNotesByTag(notes, NotesSortMode.UPDATED_DESC)

        assertEquals(1, groups.size)
        assertEquals("#work", groups.single().key)
        assertEquals(3, groups.single().notes.size)
        assertEquals("the group is named as a note first spells it", "WORK", groups.single().tag)
    }

    @Test
    fun `a note with two tags is in both groups`() {
        val groups = groupNotesByTag(listOf(note("both", "#work #journal")), NotesSortMode.UPDATED_DESC)

        assertEquals(listOf("#journal" to listOf("both"), "#work" to listOf("both")), groups.shape())
    }

    @Test
    fun `a pinned note is only under Pinned`() {
        val groups = groupNotesByTag(listOf(note("p", "#work", pinned = true)), NotesSortMode.UPDATED_DESC)

        assertEquals(listOf(PINNED_GROUP to listOf("p")), groups.shape())
    }

    @Test
    fun `the reader's order comes first, the rest alphabetically`() {
        val notes = listOf(note("a", "#alpha"), note("b", "#beta"), note("g", "#gamma"), note("d", "#delta"))

        val groups = groupNotesByTag(notes, NotesSortMode.UPDATED_DESC, order = listOf("Gamma", "beta", "gone"))

        assertEquals(listOf("#gamma", "#beta", "#alpha", "#delta"), groups.map { it.key })
    }

    @Test
    fun `notes keep the list's sort within a group`() {
        val notes = listOf(note("older", "#work"), note("newer", "#work"))

        assertEquals(
            listOf("newer", "older"),
            groupNotesByTag(notes, NotesSortMode.UPDATED_DESC).single().notes.map { it.id }
        )
        assertEquals(
            listOf("older", "newer"),
            groupNotesByTag(notes, NotesSortMode.UPDATED_ASC).single().notes.map { it.id }
        )
    }

    @Test
    fun `a tag inside code is not a group, as it is not a tag for the filter`() {
        val groups = groupNotesByTag(listOf(note("c", "`#notatag` text")), NotesSortMode.UPDATED_DESC)

        assertEquals(listOf(UNTAGGED_GROUP to listOf("c")), groups.shape())
    }

    @Test
    fun `empty groups are left out, and no notes means no groups`() {
        assertEquals(emptyList<TagGroup>(), groupNotesByTag(emptyList(), NotesSortMode.UPDATED_DESC))
        val groups = groupNotesByTag(listOf(note("w", "#work")), NotesSortMode.UPDATED_DESC)
        assertEquals(listOf("#work"), groups.map { it.key })
    }

    @Test
    fun `open groups follow the setting until flipped by hand`() {
        assertTrue(isTagGroupOpen(UNTAGGED_GROUP, UNTAGGED_GROUP, emptyList()))
        assertFalse(isTagGroupOpen(UNTAGGED_GROUP, "#work", emptyList()))
        assertTrue(isTagGroupOpen(TAG_GROUPS_OPEN_ALL, "#work", emptyList()))
        assertFalse(isTagGroupOpen(TAG_GROUPS_OPEN_NONE, PINNED_GROUP, emptyList()))

        assertFalse("closed by hand", isTagGroupOpen(TAG_GROUPS_OPEN_ALL, "#work", listOf("#work")))
        assertTrue("opened by hand", isTagGroupOpen(UNTAGGED_GROUP, "#work", listOf("#work")))
    }
}
