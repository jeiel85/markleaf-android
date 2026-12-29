package com.markleaf.notes.feature.lock

import android.content.Context
import android.hardware.biometrics.BiometricManager
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.markleaf.notes.R
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.storedSettingsOrNull
import com.markleaf.notes.ui.theme.MarkleafTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager

/**
 * The root of both gated activities, before and after the stored settings arrive.
 *
 * The flow is held open by hand because DataStore usually answers too quickly
 * for a test to look at the moment in between.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class StoredSettingsGateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val stored = MutableSharedFlow<AppSettings>(replay = 1)
    private var contentCompositions = 0

    private fun setRoot() {
        composeRule.setContent {
            val appSettings = storedSettingsOrNull(stored) ?: return@setContent
            MarkleafTheme {
                BiometricLockGate(enabled = appSettings.biometricLockEnabled) {
                    contentCompositions++
                    Text(CONTENT)
                }
            }
        }
    }

    @Test
    fun withTheLockOnContentIsNeverComposed() {
        // Without an enrolled biometric the gate opens by design.
        Shadow.extract<ShadowBiometricManager>(
            context.getSystemService(BiometricManager::class.java)
        ).setCanAuthenticate(true)
        setRoot()
        composeRule.runOnIdle { assertEquals(0, contentCompositions) }

        assertTrue(stored.tryEmit(AppSettings(biometricLockEnabled = true)))

        composeRule.onNodeWithText(context.getString(R.string.biometric_lock_retry))
            .assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(0, contentCompositions) }
    }

    @Test
    fun withTheLockOffContentFollowsTheStoredSettings() {
        setRoot()
        composeRule.runOnIdle { assertEquals(0, contentCompositions) }

        assertTrue(stored.tryEmit(AppSettings()))

        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
    }

    private companion object {
        const val CONTENT = "Groceries"
    }
}
