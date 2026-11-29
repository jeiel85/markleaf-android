package com.markleaf.notes.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.AttachmentEntity
import com.markleaf.notes.data.local.entity.toDomain
import com.markleaf.notes.data.local.entity.toEntity
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.InMemoryPreferencesDataStore
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.domain.model.Note
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Backing up and restoring everything (#623, D090), between two "phones":
 * two databases and two settings stores sharing this test's files directory.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class BackupManagerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var phoneA: AppDatabase
    private lateinit var phoneB: AppDatabase
    private val settingsA = AppSettingsRepository(InMemoryPreferencesDataStore())
    private val settingsB = AppSettingsRepository(InMemoryPreferencesDataStore())

    @Before
    fun setUp() {
        phoneA = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        phoneB = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        File(context.filesDir, "attachments").deleteRecursively()
    }

    @After
    fun tearDown() {
        phoneA.close()
        phoneB.close()
        File(context.filesDir, "attachments").deleteRecursively()
    }

    private fun note(id: String, body: String, updated: Long = 1_000, locked: Boolean = false) = Note(
        id = id,
        title = body.lineSequence().first(),
        contentMarkdown = body,
        excerpt = body,
        createdAt = Instant.ofEpochMilli(500),
        updatedAt = Instant.ofEpochMilli(updated),
        locked = locked
    )

    private suspend fun backupOf(password: String? = null, includeLocked: Boolean = false): ByteArray {
        val out = ByteArrayOutputStream()
        BackupManager(context, phoneA, settingsA).backup(out, password?.toCharArray(), includeLocked)
        return out.toByteArray()
    }

    private suspend fun restoreInto(bytes: ByteArray, password: String? = null) =
        BackupManager(context, phoneB, settingsB).restore(ByteArrayInputStream(bytes), password?.toCharArray())

    @Test
    fun everythingComesBackOnAnotherPhone() = runTest {
        phoneA.noteDao().insertNote(note("a", "# Groceries\n#shopping milk").toEntity())
        phoneA.noteDao().insertNote(note("b", "Old idea").toEntity().copy(trashed = true, deletedAt = 900))
        phoneA.noteDao().insertNote(note("c", "Pink").toEntity().copy(archived = true, backgroundColor = "#FFC0CB"))
        val dir = File(context.filesDir, "attachments/a").apply { mkdirs() }
        File(dir, "f1.pdf").writeBytes(byteArrayOf(1, 2, 3))
        phoneA.attachmentDao().insert(AttachmentEntity("f1", "a", "f1.pdf", "application/pdf", 700))
        settingsA.setNotesLayout(NotesLayout.GRID)
        settingsA.setSyncFolderUri("content://phone-a/folder")

        val bytes = backupOf()
        File(context.filesDir, "attachments").deleteRecursively()
        val result = restoreInto(bytes)

        assertEquals(BackupManager.RestoreResult(added = 3, replaced = 0, kept = 0, files = 1), result)
        val restored = phoneB.noteDao().getAllNotes().associateBy { it.id }
        assertEquals("# Groceries\n#shopping milk", restored.getValue("a").contentMarkdown)
        assertTrue(restored.getValue("b").trashed)
        assertEquals("#FFC0CB", restored.getValue("c").backgroundColor)
        // Tags are rebuilt from the text, attachments come back with their row.
        assertEquals(listOf("shopping"), phoneB.tagDao().getAllTagsList().map { it.name })
        assertTrue(File(context.filesDir, "attachments/a/f1.pdf").readBytes().contentEquals(byteArrayOf(1, 2, 3)))
        assertEquals("application/pdf", phoneB.attachmentDao().forNote("a").single().mimeType)
        // Settings travel; the synced folder belongs to phone A.
        assertEquals(NotesLayout.GRID, settingsB.settings.first().notesLayout)
        assertNull(settingsB.settings.first().syncFolderUri)
    }

    @Test
    fun aRestoreMergesAndNeverDeletes() = runTest {
        phoneA.noteDao().insertNote(note("same-old", "backup is older", updated = 1_000).toEntity())
        phoneA.noteDao().insertNote(note("same-new", "backup is newer", updated = 5_000).toEntity())
        phoneA.noteDao().insertNote(note("new", "only in the backup").toEntity())
        phoneB.noteDao().insertNote(note("same-old", "phone is newer", updated = 3_000).toEntity())
        phoneB.noteDao().insertNote(note("same-new", "phone is older", updated = 2_000).toEntity())
        phoneB.noteDao().insertNote(note("mine", "only on the phone").toEntity())

        val result = restoreInto(backupOf())

        assertEquals(BackupManager.RestoreResult(added = 1, replaced = 1, kept = 1, files = 0), result)
        val after = phoneB.noteDao().getAllNotes().associate { it.id to it.contentMarkdown }
        assertEquals(
            mapOf(
                "same-old" to "phone is newer",
                "same-new" to "backup is newer",
                "new" to "only in the backup",
                "mine" to "only on the phone"
            ),
            after
        )
    }

    @Test
    fun withoutAPasswordLockedNotesStayHome() = runTest {
        phoneA.noteDao().insertNote(note("open", "visible").toEntity())
        phoneA.noteDao().insertNote(note("secret", "diary", locked = true).toEntity())
        settingsA.setLockPasscode("1234")

        val bytes = backupOf()

        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("diary"))
        restoreInto(bytes)
        assertEquals(listOf("open"), phoneB.noteDao().getAllNotes().map { it.id })
        assertFalse(settingsB.settings.first().lockPasscodeSet)
    }

    @Test
    fun withAPasswordEverythingIsSealedAndLockedNotesComeWithTheirPasscode() = runTest {
        phoneA.noteDao().insertNote(note("secret", "diary entry", locked = true).toEntity())
        settingsA.setLockPasscode("1234")

        val bytes = backupOf(password = "pass word", includeLocked = true)

        assertTrue(BackupCrypto.isEncrypted(bytes))
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("diary"))
        try {
            restoreInto(bytes)
            fail("restored without a password")
        } catch (expected: BackupManager.PasswordNeeded) {
        }
        try {
            restoreInto(bytes, password = "password")
            fail("restored with a wrong password")
        } catch (expected: BackupCrypto.WrongPasswordOrDamaged) {
        }
        assertTrue(phoneB.noteDao().getAllNotes().isEmpty())

        restoreInto(bytes, password = "pass word")

        val secret = phoneB.noteDao().getNoteById("secret")!!.toDomain()
        assertTrue(secret.locked)
        assertEquals("diary entry", secret.contentMarkdown)
        assertTrue(settingsB.settings.first().lockPasscodeSet)
    }

    /** Codex on #630: a backup password the person picks proves nothing about the lock. */
    @Test
    fun aPasswordAloneDoesNotTakeLockedNotesAlong() = runTest {
        phoneA.noteDao().insertNote(note("open", "visible").toEntity())
        phoneA.noteDao().insertNote(note("secret", "diary", locked = true).toEntity())
        settingsA.setLockPasscode("1234")

        restoreInto(backupOf(password = "mine"), password = "mine")

        assertEquals(listOf("open"), phoneB.noteDao().getAllNotes().map { it.id })
        assertFalse(settingsB.settings.first().lockPasscodeSet)
    }

    @Test
    fun anEntryThatPointsOutsideTheAttachmentsIsIgnored() = runTest {
        phoneA.noteDao().insertNote(note("a", "text").toEntity())
        val plain = backupOf()
        // Rebuild the archive with two hostile entries after the real ones.
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            java.util.zip.ZipInputStream(ByteArrayInputStream(plain)).use { source ->
                while (true) {
                    val entry = source.nextEntry ?: break
                    zip.putNextEntry(ZipEntry(entry.name))
                    source.copyTo(zip)
                    zip.closeEntry()
                }
            }
            for (name in listOf("files/attachments/a/../../evil.txt", "files/attachments/other/x.bin")) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(byteArrayOf(9))
                zip.closeEntry()
            }
        }

        val result = restoreInto(out.toByteArray())

        assertEquals(0, result.files)
        assertFalse(File(context.filesDir, "evil.txt").exists())
        assertFalse(File(context.filesDir, "attachments/other").exists())
    }

    /** Codex on #630: a zip cut between entries reads to a clean end. */
    @Test
    fun aBackupMissingAnAttachmentIsRefusedAndChangesNothing() = runTest {
        phoneA.noteDao().insertNote(note("a", "with a file").toEntity())
        File(context.filesDir, "attachments/a").apply { mkdirs() }.resolve("f.bin").writeBytes(byteArrayOf(1))
        val full = backupOf()
        File(context.filesDir, "attachments").deleteRecursively()
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            java.util.zip.ZipInputStream(ByteArrayInputStream(full)).use { source ->
                while (true) {
                    val entry = source.nextEntry ?: break
                    if (entry.name.startsWith("files/")) continue
                    zip.putNextEntry(ZipEntry(entry.name))
                    source.copyTo(zip)
                    zip.closeEntry()
                }
            }
        }

        try {
            restoreInto(out.toByteArray())
            fail("restored")
        } catch (expected: BackupArchive.Unreadable.Incomplete) {
        }
        assertTrue(phoneB.noteDao().getAllNotes().isEmpty())
    }

    /** Codex on #630: a value's type comes from the app, not from the file. */
    @Test
    fun aSettingOfTheWrongTypeIsSkipped() = runTest {
        settingsB.setNotesLayout(NotesLayout.GRID)
        val json = org.json.JSONObject()
            .put("screenshot_protection", org.json.JSONObject().put("type", "string").put("value", "yes"))
            .put("notes_layout", org.json.JSONObject().put("type", "boolean").put("value", true))
            .put("notes_show_preview", org.json.JSONObject().put("type", "boolean").put("value", false))

        settingsB.restoreBackupSettings(json)

        val after = settingsB.settings.first()
        assertFalse(after.screenshotProtection)
        assertEquals(NotesLayout.GRID, after.notesLayout)
        assertFalse(after.notesShowPreview)
    }

    /** Codex on #630: a setting left at its default isn't stored, yet it is the backup's choice too. */
    @Test
    fun aSettingAtItsDefaultInTheBackupResetsTheOneHere() = runTest {
        settingsB.setNotesLayout(NotesLayout.GRID)
        settingsB.setSyncFolderUri("content://phone-b/folder")

        restoreInto(backupOf())

        assertEquals(NotesLayout.LIST, settingsB.settings.first().notesLayout)
        assertEquals("content://phone-b/folder", settingsB.settings.first().syncFolderUri)
    }

    /** Codex on #630: a different title rule re-derives the titles, as choosing it in Settings does. */
    @Test
    fun aDifferentTitleRuleStartsARetitlePass() = runTest {
        settingsA.beginRetitle(com.markleaf.notes.core.text.NoteTitleSource.FIRST_LINE)
        settingsA.setRetitlePending(false)

        restoreInto(backupOf())

        val after = settingsB.settings.first()
        assertEquals(com.markleaf.notes.core.text.NoteTitleSource.FIRST_LINE, after.noteTitleSource)
        assertTrue(after.retitlePending)

        settingsB.setRetitlePending(false)
        restoreInto(backupOf())
        assertFalse(settingsB.settings.first().retitlePending)
    }

    /** Codex on #630: the trash asks for no passcode, so a note kept locked stays out of it. */
    @Test
    fun aNoteKeptLockedIsNotPutInTheTrash() = runTest {
        phoneA.noteDao().insertNote(
            note("x", "trashed later", updated = 5_000).toEntity().copy(trashed = true, deletedAt = 5_000)
        )
        settingsB.setLockPasscode("1234")
        phoneB.noteDao().insertNote(note("x", "locked here", updated = 1_000, locked = true).toEntity())

        restoreInto(backupOf())

        val x = phoneB.noteDao().getNoteById("x")!!
        assertEquals("trashed later", x.contentMarkdown)
        assertTrue(x.locked)
        assertFalse(x.trashed)
        assertNull(x.deletedAt)
    }

    @Test
    fun aFileThatIsNotABackupChangesNothing() = runTest {
        phoneB.noteDao().insertNote(note("mine", "keep me").toEntity())
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("readme.txt"))
            zip.write("hello".toByteArray())
            zip.closeEntry()
        }
        try {
            restoreInto(out.toByteArray())
            fail("restored")
        } catch (expected: BackupArchive.Unreadable.NotABackup) {
        }
        assertEquals(listOf("mine"), phoneB.noteDao().getAllNotes().map { it.id })
    }

    @Test
    fun aBackupFromANewerFormatSaysSo() = runTest {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write("""{"app":"Markleaf","formatVersion":99,"appVersion":"9.0.0"}""".toByteArray())
            zip.closeEntry()
        }
        try {
            restoreInto(out.toByteArray())
            fail("restored")
        } catch (expected: BackupArchive.Unreadable.Newer) {
            assertEquals("9.0.0", expected.appVersion)
        }
    }

    @Test
    fun theFileNameSaysAppVersionAndTime() {
        val name = BackupManager.fileName(java.time.LocalDateTime.of(2026, 11, 29, 8, 19))
        assertTrue(name, name.startsWith("Markleaf Backup_v"))
        assertTrue(name, name.endsWith("_2026-11-29_08-19.markleaf"))
    }
}
