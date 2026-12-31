package com.markleaf.notes.navigation

import android.content.Context
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.ComponentActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.Lifecycle
import com.markleaf.notes.core.text.NoteTitleSource
import com.markleaf.notes.feature.editor.NOTE_NAME_FIELD_TAG
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.lock.ProcessSession
import com.markleaf.notes.ui.theme.MarkleafTheme
import com.markleaf.notes.ui.viewmodel.MarkleafViewModelFactory
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * How long Locked notes stays open, through the real [MarkleafNavHost].
 *
 * Restoring the saved state alone is a rotation; restoring it after
 * [ProcessSession.startNew] is a restart of the process.
 *
 * On a wide window, where the list has no shared-element transition into the
 * editor. The test dispatcher lets a Room thread notify Compose's transition code
 * while the main thread is changing it, which crashed one run in a few and left
 * later tests in the same process unable to become idle.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h800dp-mdpi")
class LockedNotesSessionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val restoration by lazy { StateRestorationTester(composeRule) }
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val repo by lazy { LocalNoteRepository(AppDatabase.getInstance(context)) }
    private val settings by lazy { AppSettingsRepository(context) }
    private val lockedId = UUID.randomUUID().toString()
    private val openId = UUID.randomUUID().toString()
    // The database outlives a test, so a fixed title would match earlier notes too.
    private val hidden = "Hidden ${lockedId.take(8)}"
    private lateinit var navController: NavHostController

    @Before
    fun setUp() = runBlocking {
        settings.setLockPasscode(PASSCODE)
        repo.createNote(note(lockedId, hidden, locked = true))
        repo.createNote(note(openId, "Visible", locked = false))
    }

    @After
    fun tearDown() {
        ProcessSession.startNew()
        runBlocking {
            settings.clearLockPasscode()
            settings.beginRetitle(NoteTitleSource.FIRST_HEADING)
            settings.setRetitlePending(false)
        }
    }

    private fun note(id: String, title: String, locked: Boolean) = Note(
        id = id,
        title = title,
        contentMarkdown = "# $title\n$title body",
        excerpt = "$title excerpt",
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        locked = locked
    )

    private fun showHost() {
        restoration.setContent {
            navController = rememberNavController()
            MarkleafTheme(darkTheme = false, dynamicColor = false) {
                MarkleafNavHost(
                    navController = navController,
                    windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(1280.dp, 800.dp)),
                    viewModelFactory = MarkleafViewModelFactory(repo),
                    dispatchLaunchRequest = false
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun goTo(route: String) = composeRule.runOnUiThread { navController.navigate(route) }

    private fun waitForText(text: String) = composeRule.waitUntil(TIMEOUT_MS) { isShown(text) }

    private fun isShown(text: String) =
        composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForPasscodePrompt() = waitForText(context.getString(R.string.locked_unlock_hint))

    private fun waitForRoute(route: String) = composeRule.waitUntil(TIMEOUT_MS) {
        // Reading the back stack does not run the main looper, unlike a query of the
        // screen, so work posted there by a Room read would never happen.
        composeRule.waitForIdle()
        composeRule.runOnUiThread { navController.currentBackStackEntry?.destination?.route } == route
    }

    private fun openLockedNotes() {
        goTo(NavRoutes.LOCKED)
        waitForPasscodePrompt()
        composeRule.onNode(hasSetTextAction()).performTextInput(PASSCODE)
        composeRule.onNode(hasSetTextAction()).performImeAction()
        waitForText(hidden)
    }

    private fun openLockedNote() {
        openLockedNotes()
        composeRule.onNodeWithText(hidden).performClick()
        waitForText("$hidden body")
    }

    private fun restartProcess() {
        ProcessSession.startNew()
        restoration.emulateSavedInstanceStateRestore()
    }

    private fun secureFlag() = composeRule.runOnUiThread {
        composeRule.activity.window.attributes.flags and FLAG_SECURE
    }

    @Test
    fun theListStaysOpenAcrossARotation() {
        showHost()
        openLockedNotes()
        restoration.emulateSavedInstanceStateRestore()

        waitForText(hidden)
    }

    @Test
    fun theListAsksAgainAfterARestart() {
        showHost()
        openLockedNotes()
        restartProcess()

        waitForPasscodePrompt()
        assertEquals(false, isShown(hidden))
    }

    @Test
    fun aLockedNoteStaysOpenAcrossARotation() {
        showHost()
        openLockedNote()
        restoration.emulateSavedInstanceStateRestore()

        waitForText("$hidden body")
    }

    @Test
    fun aLockedNoteReturnsToThePasscodeAfterARestart() {
        showHost()
        openLockedNote()
        restartProcess()

        waitForRoute(NavRoutes.LOCKED)
        waitForPasscodePrompt()
        assertEquals(false, isShown(hidden))
    }

    private fun lockAnother(): Pair<String, String> {
        val id = UUID.randomUUID().toString()
        val title = "Second ${id.take(8)}"
        runBlocking { repo.createNote(note(id, title, locked = true)) }
        return id to title
    }

    private fun pickBoth(second: String) {
        composeRule.onNodeWithText(hidden).performTouchInput { longClick() }
        composeRule.onNodeWithText(context.getString(R.string.select)).performClick()
        composeRule.onNodeWithText(second).performClick()
        waitForText(context.resources.getQuantityString(R.plurals.notes_selected, 2, 2))
    }

    /** #799: picking opens nothing, and one tap takes every picked note out. */
    @Test
    fun pickedNotesLeaveLockedTogether() {
        val (secondId, second) = lockAnother()
        showHost()
        openLockedNotes()
        pickBoth(second)
        assertEquals(false, isShown("$second body"))

        composeRule.onNodeWithContentDescription(context.getString(R.string.remove_from_locked)).performClick()

        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.waitForIdle()
            runBlocking { listOf(lockedId, secondId).all { repo.getNote(it)?.locked == false } }
        }
        waitForText(context.getString(R.string.locked_notes_title))
    }

    @Test
    fun pickedNotesGoToTheTrashTogether() {
        val (secondId, second) = lockAnother()
        showHost()
        openLockedNotes()
        pickBoth(second)

        composeRule.onNodeWithContentDescription(context.getString(R.string.move_to_trash)).performClick()

        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.waitForIdle()
            runBlocking { listOf(lockedId, secondId).all { repo.getNote(it)?.trashed == true } }
        }
    }

    /** The selection is saved state; its bar must not come back over the prompt. */
    @Test
    fun aSelectionIsNotShownBeforeThePasscode() {
        val (_, second) = lockAnother()
        showHost()
        openLockedNotes()
        pickBoth(second)
        restartProcess()

        waitForPasscodePrompt()
        assertEquals(false, isShown(context.resources.getQuantityString(R.plurals.notes_selected, 2, 2)))
        waitForText(context.getString(R.string.locked_notes_title))
    }

    /** Saved state from an earlier version of the app looks like a fresh visit. */
    @Test
    fun aLockedNoteDoesNotOpenBeforeThePasscode() {
        showHost()
        goTo(NavRoutes.editorRoute(lockedId))

        waitForRoute(NavRoutes.NOTES)
        assertEquals(false, isShown("$hidden body"))
    }

    @Test
    fun aNameBeingTypedIsKeptWhenTheAppStops() {
        runBlocking {
            settings.beginRetitle(NoteTitleSource.FILE_NAME)
            settings.setRetitlePending(false)
        }
        showHost()
        openLockedNote()
        val name = "Renamed ${lockedId.take(8)}"
        composeRule.onNodeWithTag(NOTE_NAME_FIELD_TAG).performTextReplacement(name)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        composeRule.waitUntil(TIMEOUT_MS) { runBlocking { repo.getNote(lockedId) }?.title == name }
    }

    @Test
    fun anOrdinaryNoteStaysOpenAfterARestart() {
        showHost()
        goTo(NavRoutes.editorRoute(openId))
        waitForText("Visible body")
        restartProcess()

        waitForText("Visible body")
        waitForRoute(NavRoutes.EDITOR)
    }

    @Test
    fun aLockedNoteKeepsTheWindowSecureUntilItIsLeft() {
        showHost()
        assertEquals(0, secureFlag())
        openLockedNote()
        composeRule.waitForIdle()
        assertEquals(FLAG_SECURE, secureFlag())

        composeRule.runOnUiThread { navController.popBackStack(NavRoutes.NOTES, inclusive = false) }
        waitForRoute(NavRoutes.NOTES)
        composeRule.waitForIdle()
        assertEquals(0, secureFlag())
    }

    private companion object {
        const val PASSCODE = "2468"
        const val TIMEOUT_MS = 10_000L
    }
}
