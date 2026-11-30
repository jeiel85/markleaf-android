package com.markleaf.notes.feature.notes

import com.markleaf.notes.data.settings.NotesSortMode
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.util.TagParser

/**
 * One fold of the list grouped by tag (#632): Pinned, Untagged, or the notes
 * under one top-level tag.
 *
 * [key] names the group for the expanded set and the "Open groups" setting:
 * [PINNED_GROUP], [UNTAGGED_GROUP], or [tagGroupKey] of the tag. [tag] is the
 * tag as the notes spell it, null for the two fixed groups.
 */
internal data class TagGroup(val key: String, val tag: String?, val notes: List<Note>)

internal const val PINNED_GROUP = "pinned"
internal const val UNTAGGED_GROUP = "untagged"

/** The [TagGroup.key] of a top-level tag, matched without regard to case. */
internal fun tagGroupKey(tag: String): String = "#" + TagParser.normalizeTagName(tag)

/**
 * The list grouped by tag (#632). Categories are tags here rather than a new
 * kind of folder: a tag is already written in the note, travels with it to a
 * synced folder and other apps, and needs nothing new stored.
 *
 * - **Pinned** comes first and holds every pinned note, as pinning outranks
 *   everything else in the list.
 * - **Untagged** comes next and holds the other notes without a tag.
 * - Then one group per top-level tag — `#work/site` counts under `work` —
 *   in the order the reader set ([order], normalized names), and any tag not
 *   in it after those, alphabetically. A note with two tags is in both.
 *
 * Empty groups are left out. Notes keep the list's sort within each group.
 */
internal fun groupNotesByTag(
    notes: List<Note>,
    mode: NotesSortMode,
    order: List<String> = emptyList()
): List<TagGroup> {
    if (notes.isEmpty()) return emptyList()
    val sorted = sortNotesForDisplay(notes, mode)
    val pinned = sorted.filter { it.pinned }
    val untagged = mutableListOf<Note>()
    // Normalized top-level tag → (first spelling seen, its notes).
    val byTag = LinkedHashMap<String, Pair<String, MutableList<Note>>>()
    for (note in sorted) {
        if (note.pinned) continue
        val tops = topLevelTags(note)
        if (tops.isEmpty()) {
            untagged += note
            continue
        }
        for ((normalized, spelled) in tops) {
            byTag.getOrPut(normalized) { spelled to mutableListOf() }.second += note
        }
    }

    val rank = order.map(TagParser::normalizeTagName).withIndex().associate { (i, name) -> name to i }
    val tagOrder = byTag.keys.sortedWith(
        compareBy<String> { rank[it] ?: Int.MAX_VALUE }.thenBy { it }
    )

    val groups = mutableListOf<TagGroup>()
    if (pinned.isNotEmpty()) groups += TagGroup(PINNED_GROUP, null, pinned)
    if (untagged.isNotEmpty()) groups += TagGroup(UNTAGGED_GROUP, null, untagged)
    for (normalized in tagOrder) {
        val (spelled, groupNotes) = byTag.getValue(normalized)
        groups += TagGroup(tagGroupKey(normalized), spelled, groupNotes)
    }
    return groups
}

/**
 * The top-level tags a note carries, each once: normalized name to the way
 * the note first spells it. Read from the text with the same parser the tag
 * filter uses, so a group and a filter never disagree about a note.
 */
internal fun topLevelTags(note: Note): Map<String, String> {
    val tops = LinkedHashMap<String, String>()
    for (tag in TagParser.parseTags(note.contentMarkdown)) {
        val top = tag.substringBefore('/')
        if (top.isEmpty()) continue
        tops.getOrPut(TagParser.normalizeTagName(top)) { top }
    }
    return tops
}

/**
 * Whether the group [key] is open: what Settings → Notes → Open groups says
 * for it — every group, none, or the one group it names — unless the reader
 * has flipped it by hand since the list opened ([flipped]).
 */
internal fun isTagGroupOpen(open: String, key: String, flipped: Collection<String>): Boolean {
    val byDefault = when (open) {
        TAG_GROUPS_OPEN_ALL -> true
        TAG_GROUPS_OPEN_NONE -> false
        else -> open == key
    }
    return byDefault != (key in flipped)
}

internal const val TAG_GROUPS_OPEN_ALL = "all"
internal const val TAG_GROUPS_OPEN_NONE = "none"
