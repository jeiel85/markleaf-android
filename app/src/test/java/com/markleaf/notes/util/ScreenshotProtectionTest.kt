package com.markleaf.notes.util

import android.os.Looper
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.markleaf.notes.data.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScreenshotProtectionTest {

    @Test
    fun theWindowFlagFollowsTheSetting() {
        val settings = MutableStateFlow(AppSettings(screenshotProtection = true))
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
        val activity = controller.get()
        activity.followScreenshotProtection(settings)
        controller.start()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(FLAG_SECURE, activity.window.attributes.flags and FLAG_SECURE)

        settings.value = AppSettings(screenshotProtection = false)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, activity.window.attributes.flags and FLAG_SECURE)
        controller.stop().destroy()
    }

    /** Leaving the app and coming back restarts the settings collection. */
    @Test
    fun aSecureScreenKeepsTheFlagWhenTheAppComesBack() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
        val activity = controller.get()
        activity.followScreenshotProtection(MutableStateFlow(AppSettings(screenshotProtection = false)))
        var shown by mutableStateOf(true)
        activity.setContent { if (shown) SecureScreen() }
        controller.start().resume().visible()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(FLAG_SECURE, activity.window.attributes.flags and FLAG_SECURE)

        controller.pause().stop().start().resume()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(FLAG_SECURE, activity.window.attributes.flags and FLAG_SECURE)

        shown = false
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, activity.window.attributes.flags and FLAG_SECURE)
        controller.pause().stop().destroy()
    }
}
