package com.markleaf.notes.data.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.LockPattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * How a drawn pattern (#643) travels in a backup's settings. Robolectric only
 * for `org.json`, which the plain JVM's android.jar leaves unimplemented.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class AppSettingsRepositoryLockBackupTest {

    private val now = 1_000_000L
    private val repo = AppSettingsRepository(InMemoryPreferencesDataStore())

    @Test
    fun aBackupCarriesThePatternKindOnlyWithThePasscode() = runTest {
        val pattern = LockPattern.encode(listOf(3, 4, 5, 8, 11))
        repo.setLockPasscode(pattern, LockPasscodeKind.PATTERN)

        assertFalse(repo.backupSettings(includePasscode = false).has("lock_passcode_kind"))

        val other = AppSettingsRepository(InMemoryPreferencesDataStore())
        other.restoreBackupSettings(repo.backupSettings(includePasscode = true))

        assertEquals(LockPasscodeKind.PATTERN, other.settings.first().lockPasscodeKind)
        assertEquals(LockPasscodeAttempt.Success, other.attemptLockPasscode(pattern, now = now))
    }

    @Test
    fun aRestoreKeepsHowThisPhonesOwnPasscodeIsEntered() = runTest {
        repo.setLockPasscode(LockPattern.encode(listOf(3, 4, 5, 8)), LockPasscodeKind.PATTERN)
        val other = AppSettingsRepository(InMemoryPreferencesDataStore())
        other.setLockPasscode("4711")

        other.restoreBackupSettings(repo.backupSettings(includePasscode = true))

        assertEquals(LockPasscodeKind.PASSWORD, other.settings.first().lockPasscodeKind)
        assertEquals(LockPasscodeAttempt.Success, other.attemptLockPasscode("4711", now = now))
    }

    @Test
    fun removingThePasscodeLeavesNoKindForABackup() = runTest {
        repo.setLockPasscode(LockPattern.encode(listOf(0, 1, 2, 5)), LockPasscodeKind.PATTERN)
        repo.clearLockPasscode()

        assertFalse(repo.backupSettings(includePasscode = true).has("lock_passcode_kind"))
    }
}
