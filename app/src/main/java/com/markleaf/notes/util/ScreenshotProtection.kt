package com.markleaf.notes.util

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.markleaf.notes.data.settings.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
                    if (enabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }
    }
}
