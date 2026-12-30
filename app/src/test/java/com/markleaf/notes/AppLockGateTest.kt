package com.markleaf.notes

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every activity a launcher or another app can start, and that can put a note's
 * text on screen, has to sit behind `BiometricLockGate`.
 *
 * `MainActivity` always did. `SingleNoteWidgetConfigureActivity` did not when it
 * was written: the launcher starts it directly when a widget is dropped, so with
 * app lock on it listed every note's title and excerpt without authentication,
 * and choosing one published that note's body to the home screen — a way past
 * the lock that did not involve the lock at all.
 *
 * Nothing else catches this. The gate is a composition, so leaving it out
 * compiles and renders perfectly well; the only signal is that it is missing.
 * Same shape as [PendingIntentFlagsTest] and [HardcodedStringTest], and for the
 * same reason.
 */
class AppLockGateTest {

    @Test
    fun everyExportedNoteShowingActivityIsGated() {
        val ungated = GATED_ACTIVITIES.filterNot { path ->
            File("src/main/java/$path").readText().callsGate()
        }.sorted()

        assertTrue(
            buildString {
                appendLine("These activities can show note content but do not wrap it in $GATE.")
                appendLine("An activity another app can start is a way around app lock unless it")
                appendLine("asks for authentication itself:")
                ungated.forEach { appendLine("  - $it") }
            },
            ungated.isEmpty()
        )
    }

    /**
     * The gate's answer is only as good as the settings it is asked with, so
     * these activities compose nothing until the stored ones have been read.
     * Defaults in their place compile and look right in every other test.
     */
    @Test
    fun gatedActivitiesWaitForTheStoredSettings() {
        val notWaiting = GATED_ACTIVITIES.filterNot { path ->
            val source = File("src/main/java/$path").readText()
            source.contains("$STORED_SETTINGS(settingsRepository.settings) ?: return@setContent") &&
                !source.contains("initial = AppSettings()")
        }

        assertTrue(
            "These activities must read their settings through $STORED_SETTINGS: $notWaiting",
            notWaiting.isEmpty()
        )
    }

    /** `FLAG_SECURE` is per window, so one activity setting it does nothing for the other. */
    @Test
    fun gatedActivitiesFollowTheScreenshotSetting() {
        val notFollowing = GATED_ACTIVITIES.filterNot { path ->
            File("src/main/java/$path").readText()
                .contains("followScreenshotProtection(settingsRepository.settings)")
        }

        assertTrue(
            "These activities show notes but ignore the screenshot setting: $notFollowing",
            notFollowing.isEmpty()
        )
    }

    @Test
    fun theListItselfStillPointsAtRealFiles() {
        val missing = GATED_ACTIVITIES.filterNot { File("src/main/java/$it").isFile }

        assertTrue(
            "Renamed or moved — update GATED_ACTIVITIES: $missing",
            missing.isEmpty()
        )
    }

    /**
     * The gate has to be *called*, not merely imported. Written the obvious way
     * first, this test passed with the call deleted, because the leftover
     * `import …BiometricLockGate` still carried the name — so import lines are
     * dropped before looking, and the open paren is required.
     */
    private fun String.callsGate(): Boolean = lineSequence()
        .filterNot { it.trimStart().startsWith("import ") }
        .any { it.contains("$GATE(") }

    private companion object {
        const val GATE = "BiometricLockGate"
        const val STORED_SETTINGS = "storedSettingsOrNull"

        /**
         * Kept by hand rather than discovered, because "can show note content"
         * is not something a scan can decide. Adding an activity that renders
         * notes means adding it here.
         */
        val GATED_ACTIVITIES = listOf(
            "com/markleaf/notes/MainActivity.kt",
            "com/markleaf/notes/widget/SingleNoteWidgetConfigureActivity.kt"
        )
    }
}
