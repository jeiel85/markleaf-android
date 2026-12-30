package com.markleaf.notes.util

import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.markleaf.notes.data.settings.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * What currently asks for `FLAG_SECURE` on one activity's window.
 *
 * The setting and the screens share the one flag, so whichever cleared it last
 * used to win. Both record what they want here, and [apply] is the only place
 * that touches the flag.
 */
internal class ScreenshotProtection : ViewModel() {
    var enabledInSettings = false
    var secureScreens = 0

    fun apply(activity: ComponentActivity) {
        if (enabledInSettings || secureScreens > 0) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private val ComponentActivity.screenshotProtection: ScreenshotProtection
    get() = ViewModelProvider(this)[ScreenshotProtection::class.java]

/**
 * Keeps this activity's `FLAG_SECURE` in step with the stored screenshot setting.
 *
 * Input: the repository's settings flow. Output: the flag on this window.
 *
 * The flag belongs to a window, not to the app, so every activity that shows
 * notes has to call this from `onCreate`. It follows the setting rather than
 * reading it once so that a change in Settings takes effect immediately.
 */
fun ComponentActivity.followScreenshotProtection(settings: Flow<AppSettings>) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            settings
                .map { it.screenshotProtection }
                .distinctUntilChanged()
                .collect { enabled ->
                    screenshotProtection.enabledInSettings = enabled
                    screenshotProtection.apply(this@followScreenshotProtection)
                }
        }
    }
}

/**
 * Keeps `FLAG_SECURE` on for as long as this is composed, whatever the setting.
 *
 * Counted, not a boolean: during a transition the screen being left and the one
 * being entered are both composed, and the first to go must not clear the flag
 * for the other.
 */
@Composable
fun SecureScreen() {
    val activity = LocalContext.current.findComponentActivity() ?: return
    DisposableEffect(activity) {
        val protection = activity.screenshotProtection
        protection.secureScreens++
        protection.apply(activity)
        onDispose {
            protection.secureScreens--
            protection.apply(activity)
        }
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
