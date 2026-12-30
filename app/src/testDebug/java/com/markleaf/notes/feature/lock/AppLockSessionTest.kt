package com.markleaf.notes.feature.lock

import android.content.Context
import android.hardware.biometrics.BiometricManager
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.ui.theme.MarkleafTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager

/**
 * How long an unlock lasts. Restoring saved state with the same ViewModelStore is
 * a rotation; restoring it with a new one is a new process.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class AppLockSessionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var owner = newOwner()
    private var lockEnabled by mutableStateOf(true)

    private fun newOwner() = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private fun setBiometricEnrolled(enrolled: Boolean) {
        Shadow.extract<ShadowBiometricManager>(
            context.getSystemService(BiometricManager::class.java)
        ).setCanAuthenticate(enrolled)
    }

    /** Unlocked through the no-biometric path, the one a test can take without a prompt. */
    private fun unlockedGate(): StateRestorationTester {
        setBiometricEnrolled(false)
        val tester = StateRestorationTester(composeRule)
        tester.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                MarkleafTheme { BiometricLockGate(enabled = lockEnabled) { Text(CONTENT) } }
            }
        }
        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
        setBiometricEnrolled(true)
        return tester
    }

    @Test
    fun anUnlockSurvivesRotation() {
        unlockedGate().emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
    }

    @Test
    fun anUnlockEndsWithTheProcess() {
        val tester = unlockedGate()
        owner = newOwner()
        tester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(CONTENT).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.biometric_lock_retry))
            .assertIsDisplayed()
    }

    @Test
    fun turningTheLockOffAndOnAsksAgain() {
        unlockedGate()
        lockEnabled = false
        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
        lockEnabled = true

        composeRule.onNodeWithText(CONTENT).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.biometric_lock_retry))
            .assertIsDisplayed()
    }

    @Test
    fun theLockHoldsUntilACheckIsImpossible() {
        var check = AppLockCheck.BIOMETRIC_OR_DEVICE_CREDENTIAL
        composeRule.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                MarkleafTheme { BiometricLockGate(enabled = true, check = { check }) { Text(CONTENT) } }
            }
        }
        composeRule.onNodeWithText(CONTENT).assertDoesNotExist()

        check = AppLockCheck.NOT_POSSIBLE
        composeRule.onNodeWithText(context.getString(R.string.biometric_lock_retry)).performClick()
        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
    }

    private companion object {
        const val CONTENT = "Groceries"
    }
}
