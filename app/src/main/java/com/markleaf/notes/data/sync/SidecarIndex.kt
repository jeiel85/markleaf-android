package com.markleaf.notes.data.sync

import com.markleaf.notes.core.text.NoteColors
import com.markleaf.notes.core.text.NoteFonts
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

/**
 * The mapping between notes and their mirror files, kept *beside* the notes
 * instead of inside them (#216).
 *
 * Markleaf's default is a `---` frontmatter block at the top of every file,
 * carrying the note's id and a few flags. It is robust — it survives renames,
 * and a folder of such files can be reconstructed anywhere — but it is also
 * text the user never wrote sitting in their notes. This is the opt-in
 * alternative: the `.md` files hold nothing but what was typed, and the
 * bookkeeping lives in a hidden index file.
 *
 * ## Why there is no timestamp here
 *
 * The obvious design keeps an id map and lets the existing reconcile decide
 * what is newer. It cannot: with no frontmatter there is no `updated_at`, so
 * [NoteFolderMirror.effectiveFileTimestamp] falls back to the filesystem mtime
 * — and a sync client that re-downloads a file bumps its mtime without changing
 * a byte. Every file would look newer than its note on every pass, which is a
 * conflict storm rather than a sync, and it would hit hardest on exactly the
 * setups this mode is for.
 *
 * So the index stores [SidecarEntry.contentHash] — a digest of what Markleaf
 * last wrote to that file — and the question becomes "is this file still what
 * we wrote", which needs no clock at all.
 *
 * ## Why one file per device
 *
 * A single shared index would be written by every device, and a sync client
 * resolving that as a conflict would leave one device's view of the folder
 * silently wrong — reintroducing the duplicate-note bug (#140) in a new place.
 * Each device therefore writes only [fileNameFor] its own id and never touches
 * another's; [merge] reads them all, so a second device still learns the first
 * device's mapping rather than starting blind.
 */
object SidecarIndex {

    /** Current on-disk schema. Bumped only if the entry shape changes. */
    const val SCHEMA_VERSION = 1

    private const val PREFIX = ".markleaf-index-"
    private const val SUFFIX = ".json"

    /** The index file this device owns. Never write to any other. */
    fun fileNameFor(deviceId: String): String = "$PREFIX$deviceId$SUFFIX"

    /** Whether [name] is an index file — ours or another device's. */
    fun isIndexFile(name: String?): Boolean {
        val n = name ?: return false
        return n.startsWith(PREFIX) && n.endsWith(SUFFIX) && n.length > PREFIX.length + SUFFIX.length
    }

    /** The device id inside an index filename, or null if [name] is not one. */
    fun deviceIdOf(name: String?): String? {
        if (!isIndexFile(name)) return null
        return name!!.substring(PREFIX.length, name.length - SUFFIX.length)
    }

    /**
     * SHA-256 of [content], hex-encoded.
     *
     * Taken over the exact text written to (or read from) the file, so the
     * comparison is byte-for-byte honest. Truncating it would save a few
     * kilobytes across a large folder and buy a collision risk that is not
     * worth reasoning about.
     */
    fun hashOf(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) append("%02x".format(byte))
        }
    }

    /**
     * Serialize [entries] as the index [deviceId] owns.
     *
     * Written one entry per line rather than minified: this file lands in the
     * user's own folder, and a person who opens it to see what Markleaf put
     * there deserves to be able to read it.
     */
    fun encode(deviceId: String, entries: Collection<SidecarEntry>): String {
        val array = JSONArray()
        // Sorted so a run that changes nothing produces a byte-identical file —
        // otherwise every save would look like a change to whatever syncs the
        // folder, which is the opposite of what this mode is for.
        for (entry in entries.sortedBy { it.noteId }) {
            array.put(
                JSONObject().apply {
                    put(KEY_ID, entry.noteId)
                    put(KEY_FILE, entry.fileName)
                    put(KEY_HASH, entry.contentHash)
                    put(KEY_CREATED, entry.createdAtMillis)
                    put(KEY_PINNED, entry.pinned)
                    put(KEY_ARCHIVED, entry.archived)
                    // Only when set, so an index for notes without colours is
                    // byte-for-byte what it was before (#618).
                    entry.color?.let { put(KEY_COLOR, it) }
                    // Likewise only when set (#692).
                    entry.font?.let { put(KEY_FONT, it) }
                }
            )
        }
        return buildString {
            append("{\n")
            append("  \"$KEY_VERSION\": $SCHEMA_VERSION,\n")
            append("  \"$KEY_DEVICE\": ${JSONObject.quote(deviceId)},\n")
            append("  \"$KEY_ENTRIES\": [\n")
            for (i in 0 until array.length()) {
                append("    ").append(array.getJSONObject(i).toString())
                if (i < array.length() - 1) append(",")
                append("\n")
            }
            append("  ]\n")
            append("}\n")
        }
    }

    /**
     * Parse an index file. Returns null when [raw] is not one we can read —
     * malformed, truncated mid-sync, or written by a schema we do not know.
     *
     * Null is deliberately not an error the caller has to handle specially: an
     * unreadable index means "we know nothing about these files", which falls
     * back to matching by filename. Guessing at a half-parsed index is how a
     * note would get attached to the wrong file.
     */
    fun decode(raw: String): ParsedIndex? = runCatching {
        val root = JSONObject(raw)
        val version = root.optInt(KEY_VERSION, 0)
        // A newer schema may mean anything; refuse rather than misread it.
        if (version <= 0 || version > SCHEMA_VERSION) return@runCatching null
        val deviceId = root.optString(KEY_DEVICE).takeIf { it.isNotEmpty() }
            ?: return@runCatching null
        val array = root.optJSONArray(KEY_ENTRIES) ?: JSONArray()
        val entries = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString(KEY_ID).takeIf { it.isNotEmpty() } ?: continue
                val file = obj.optString(KEY_FILE).takeIf { it.isNotEmpty() } ?: continue
                val hash = obj.optString(KEY_HASH).takeIf { it.isNotEmpty() } ?: continue
                add(
                    SidecarEntry(
                        noteId = id,
                        fileName = file,
                        contentHash = hash,
                        createdAtMillis = obj.optLong(KEY_CREATED, 0L),
                        pinned = obj.optBoolean(KEY_PINNED, false),
                        archived = obj.optBoolean(KEY_ARCHIVED, false),
                        color = NoteColors.normalize(obj.optString(KEY_COLOR)),
                        font = NoteFonts.normalize(obj.optString(KEY_FONT))
                    )
                )
            }
        }
        ParsedIndex(deviceId = deviceId, entries = entries)
    }.getOrNull()

    /**
     * Combine every index in the folder into one view, keyed by note id.
     *
     * [ownDeviceId]'s entries win outright. The hash answers "is this file still
     * what *we* wrote", so another device's hash cannot stand in for ours —
     * it describes what that device wrote, which is a different question. Other
     * devices' entries are used only where we have none, which is exactly the
     * case that matters: a note this device has never seen, whose id would
     * otherwise be unknowable and which would import as a brand-new duplicate.
     */
    fun merge(ownDeviceId: String, indexes: List<ParsedIndex>): Map<String, SidecarEntry> {
        val merged = LinkedHashMap<String, SidecarEntry>()
        for (index in indexes.filter { it.deviceId != ownDeviceId }) {
            for (entry in index.entries) merged[entry.noteId] = entry
        }
        for (index in indexes.filter { it.deviceId == ownDeviceId }) {
            for (entry in index.entries) merged[entry.noteId] = entry
        }
        return merged
    }

    /**
     * The merged view addressable by filename, for walking the folder — where a
     * filename is what we hold and the note id is what we need.
     *
     * Two notes cannot share a name in one folder (the mirror's collision guard
     * sees to that), but two *devices* can disagree about one note's name after
     * a rename. Later wins, and [merge] has already put our own entries last.
     */
    fun byFileName(merged: Map<String, SidecarEntry>): FileNameIndex {
        val exact = LinkedHashMap<String, SidecarEntry>(merged.size)
        val folded = LinkedHashMap<String, SidecarEntry>(merged.size)
        for (entry in merged.values) {
            exact[entry.fileName] = entry
            folded[entry.fileName.lowercase()] = entry
        }
        return FileNameIndex(exact, folded)
    }

    private const val KEY_VERSION = "version"
    private const val KEY_DEVICE = "device"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_ID = "id"
    private const val KEY_FILE = "file"
    private const val KEY_HASH = "hash"
    private const val KEY_CREATED = "created"
    private const val KEY_PINNED = "pinned"
    private const val KEY_ARCHIVED = "archived"
    private const val KEY_COLOR = "color"
    private const val KEY_FONT = "font"
}

/**
 * Entries addressable by the filename they name, exactly first and only then
 * ignoring case.
 *
 * The case-insensitive pass is what makes the mode work on the filesystems it
 * is aimed at — exFAT and a Windows share treat `Notes.md` and `notes.md` as
 * one file, and something outside Markleaf changing a name's case must not
 * orphan the note. The exact pass in front of it is what stops that fallback
 * answering for the wrong note on ext4, where the two names are two files
 * belonging to two notes (#262).
 *
 * Look up by the filename as the folder spells it, not a folded copy of it.
 */
class FileNameIndex internal constructor(
    private val exact: Map<String, SidecarEntry>,
    private val folded: Map<String, SidecarEntry>
) {
    operator fun get(fileName: String): SidecarEntry? =
        exact[fileName] ?: folded[fileName.lowercase()]
}

/**
 * Index entries whose file has left the folder, findable by what that file
 * last held — how a file renamed outside Markleaf (`mv` in a shell, a desktop
 * editor, a file manager) is still recognised as the note it was (#429).
 *
 * A sidecar file has no header, so its name is the only link to its note, and
 * a rename cuts it: the renamed file reads as a hand-dropped one and imports as
 * a second note, and the next save of the original finds nothing under the
 * indexed name and writes a second file as well. What survives a plain rename
 * is the content, and [SidecarEntry.contentHash] records exactly that. A file
 * no entry names, holding precisely what a missing entry's file held, is that
 * file under a new name.
 *
 * What it does **not** catch, and cannot:
 * - A file renamed *and* edited before the next import. Nothing is left to
 *   match on, so it imports as a new note — the behaviour before this existed.
 * - A rename this device's own save gets to first. The save finds nothing
 *   under the indexed name and writes a fresh file there (it never writes into
 *   a file it cannot identify), after which the entry is no longer missing and
 *   the renamed file is, again, a new note.
 *
 * Two guards keep a match from being a guess:
 * - A hash held by more than one missing entry matches none of them. Two notes
 *   with identical text — two empty templates — give no way to tell which one a
 *   renamed file was, and picking one could swap them.
 * - Each entry is claimed at most once, so of two identical files only the
 *   first walked takes the note over and the second imports as a copy.
 *
 * Other devices' entries take part: a note this device has only ever read
 * has no entry of its own, and leaving those out would fork exactly the notes
 * that arrived from elsewhere. The claimed entry is recorded in this device's
 * index only — another device's file is never written — and that device fixes
 * its own entry when its import sees the same rename.
 *
 * "Missing" compares names ignoring case, the same fold [FileNameIndex] uses,
 * so a case-only rename is left to the lookup that already follows it.
 */
internal class RenamedFileMatcher(
    entries: Collection<SidecarEntry>,
    fileNames: Collection<String>
) {
    private val missingByHash: MutableMap<String, SidecarEntry> = run {
        val present = fileNames.mapTo(HashSet(fileNames.size)) { it.lowercase() }
        entries
            .filter { it.fileName.lowercase() !in present }
            .groupBy { it.contentHash }
            .filterValues { it.size == 1 }
            .mapValuesTo(HashMap()) { it.value.single() }
    }

    /** True when no entry is missing its file, so no file needs hashing. */
    val isEmpty: Boolean get() = missingByHash.isEmpty()

    /**
     * The entry [fileName] was renamed from, now naming [fileName] — or null.
     *
     * [contentHash] is [SidecarIndex.hashOf] the file's text with any leftover
     * header stripped, the same text the import hashes. [headerId] is that
     * header's `markleaf_id`, if it had one; a file whose header names a
     * different note is not taken from that note.
     */
    fun claim(fileName: String, contentHash: String, headerId: String?): SidecarEntry? {
        val entry = missingByHash[contentHash] ?: return null
        if (headerId != null && headerId != entry.noteId) return null
        missingByHash.remove(contentHash)
        return entry.copy(fileName = fileName)
    }
}

/**
 * One note's bookkeeping: which file holds it, what we last wrote there, and
 * the flags that used to travel in the frontmatter.
 *
 * [createdAtMillis], [pinned] and [archived] live here because they have
 * nowhere else to go once the block is gone. That is the honest cost of this
 * mode: a folder read without its index yields notes dated today and unpinned.
 */
data class SidecarEntry(
    val noteId: String,
    val fileName: String,
    val contentHash: String,
    val createdAtMillis: Long,
    val pinned: Boolean,
    val archived: Boolean,
    /** The note's background colour, `#RRGGBB` (#618). Like [pinned], read when
     *  the note first arrives on a device; see D089. */
    val color: String? = null,
    /** The note's body font, `sans`, `serif` or `monospace` (#692). Read like
     *  [color]; see D096. */
    val font: String? = null
)

/** One index file's contents. */
data class ParsedIndex(
    val deviceId: String,
    val entries: List<SidecarEntry>
)
