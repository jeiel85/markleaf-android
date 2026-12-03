package com.markleaf.notes.data.settings

import androidx.datastore.core.DataStore
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.LockPattern
import com.markleaf.notes.core.security.PasscodeBackoff
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Covers the repository glue around [PasscodeBackoff] — persisting and
 * clearing the failure streak and the retry deadline, which used to be
 * verified only by hand on a device (#158).
 *
 * Why an in-memory [DataStore]: the production `preferencesDataStore` delegate
 * caches one instance per JVM (so Robolectric's per-method data dirs can never
 * work with it), and DataStore 1.0's file writes replace the target via
 * `File.renameTo`, which fails on Windows for every write after the first —
 * even with a fresh file per test. The repository therefore takes an
 * injectable [DataStore], and these tests exercise the real transform logic
 * over [InMemoryPreferencesDataStore]. Durability of the file itself is the
 * library's guarantee, not this repository's; what is ours — which keys are
 * written, cleared, and consulted, and in what order — is exactly what runs
 * here, identically on Windows and Linux.
 */
class AppSettingsRepositoryLockTest {

    private val store = InMemoryPreferencesDataStore()
    private val repo = AppSettingsRepository(store)

    private val now = 1_000_000L
    private val lockoutDeadline = now + PasscodeBackoff.BASE_LOCKOUT_MILLIS

    private suspend fun failUntilLockedOut(repository: AppSettingsRepository) {
        repeat(PasscodeBackoff.FREE_ATTEMPTS + 1) {
            repository.attemptLockPasscode("wrong", now = now)
        }
    }

    @Test
    fun freeAttemptsStayFreeAndTheNextFailureStartsLockout() = runTest {
        repo.setLockPasscode("4711")

        repeat(PasscodeBackoff.FREE_ATTEMPTS) { attempt ->
            assertEquals(
                "attempt ${attempt + 1} should still be free",
                LockPasscodeAttempt.Wrong(retryAtMillis = 0L),
                repo.attemptLockPasscode("wrong", now = now)
            )
        }

        assertEquals(
            LockPasscodeAttempt.Wrong(retryAtMillis = lockoutDeadline),
            repo.attemptLockPasscode("wrong", now = now)
        )
        assertEquals(lockoutDeadline, repo.lockPasscodeRetryAtMillis())
    }

    @Test
    fun activeLockoutRefusesWithoutCheckingEvenTheCorrectPasscode() = runTest {
        repo.setLockPasscode("4711")
        failUntilLockedOut(repo)

        assertEquals(
            LockPasscodeAttempt.LockedOut(lockoutDeadline),
            repo.attemptLockPasscode("4711", now = lockoutDeadline - 1)
        )
        assertEquals(
            LockPasscodeAttempt.Success,
            repo.attemptLockPasscode("4711", now = lockoutDeadline + 1)
        )
    }

    @Test
    fun successClearsTheStreakSoTheNextFailureIsFreeAgain() = runTest {
        repo.setLockPasscode("4711")
        failUntilLockedOut(repo)

        val afterLockout = lockoutDeadline + 1
        assertEquals(
            LockPasscodeAttempt.Success,
            repo.attemptLockPasscode("4711", now = afterLockout)
        )

        // A fresh failure after success must be free — the streak was reset.
        assertEquals(
            LockPasscodeAttempt.Wrong(retryAtMillis = 0L),
            repo.attemptLockPasscode("wrong", now = afterLockout)
        )
        assertEquals(0L, repo.lockPasscodeRetryAtMillis())
    }

    @Test
    fun lockoutSurvivesARepositoryRecreationOverTheSameStore() = runTest {
        repo.setLockPasscode("4711")
        failUntilLockedOut(repo)

        // A new repository over the same store — the glue must read the
        // persisted deadline back rather than track it in memory.
        val second = AppSettingsRepository(store)
        assertEquals(lockoutDeadline, second.lockPasscodeRetryAtMillis())
        assertEquals(
            LockPasscodeAttempt.LockedOut(lockoutDeadline),
            second.attemptLockPasscode("4711", now = lockoutDeadline - 1)
        )
    }

    @Test
    fun settingANewPasscodeClearsTheBackoff() = runTest {
        repo.setLockPasscode("4711")
        failUntilLockedOut(repo)

        repo.setLockPasscode("8090")

        // Still inside what would have been the lockout window — but setting a
        // passcode proves owner intent and starts a clean streak.
        assertEquals(0L, repo.lockPasscodeRetryAtMillis())
        assertEquals(
            LockPasscodeAttempt.Success,
            repo.attemptLockPasscode("8090", now = now + 1)
        )
    }

    @Test
    fun clearingThePasscodeRemovesHashAndBackoffTogether() = runTest {
        repo.setLockPasscode("4711")
        failUntilLockedOut(repo)

        repo.clearLockPasscode()

        assertFalse(repo.verifyLockPasscode("4711"))
        assertEquals(0L, repo.lockPasscodeRetryAtMillis())
        assertFalse(repo.settings.first().lockPasscodeSet)
    }

    @Test
    fun verifyReturnsFalseWhenNoPasscodeWasEverSet() = runTest {
        assertFalse(repo.verifyLockPasscode("anything"))
        assertEquals(0L, repo.lockPasscodeRetryAtMillis())
    }

    @Test
    fun aPatternIsCheckedLikeAPasscodeAndRemembersItIsAPattern() = runTest {
        val pattern = LockPattern.encode(listOf(0, 1, 2, 5, 8))
        repo.setLockPasscode(pattern, LockPasscodeKind.PATTERN)

        assertEquals(LockPasscodeKind.PATTERN, repo.settings.first().lockPasscodeKind)
        assertEquals(LockPasscodeAttempt.Success, repo.attemptLockPasscode(pattern, now = now))
        assertEquals(
            LockPasscodeAttempt.Wrong(retryAtMillis = 0L),
            repo.attemptLockPasscode(LockPattern.encode(listOf(0, 1, 2, 5)), now = now)
        )
    }

    @Test
    fun aPatternCountsTowardsTheSameAttemptLimit() = runTest {
        repo.setLockPasscode(LockPattern.encode(listOf(0, 1, 2, 5)), LockPasscodeKind.PATTERN)
        failUntilLockedOut(repo)

        assertEquals(lockoutDeadline, repo.lockPasscodeRetryAtMillis())
    }

    @Test
    fun aTypedPasscodeReplacingAPatternIsTypedAgain() = runTest {
        repo.setLockPasscode(LockPattern.encode(listOf(0, 1, 2, 5)), LockPasscodeKind.PATTERN)
        repo.setLockPasscode("4711")

        assertEquals(LockPasscodeKind.PASSWORD, repo.settings.first().lockPasscodeKind)
    }

    @Test
    fun removingThePasscodeForgetsItWasAPattern() = runTest {
        repo.setLockPasscode(LockPattern.encode(listOf(0, 1, 2, 5)), LockPasscodeKind.PATTERN)
        repo.clearLockPasscode()

        assertEquals(LockPasscodeKind.PASSWORD, repo.settings.first().lockPasscodeKind)
    }
}
