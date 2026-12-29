package com.markleaf.notes.data.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.Flow

/**
 * The settings as stored on the device, or null until they have been read.
 *
 * Input: the repository's settings flow. Output: the latest stored value.
 *
 * An activity's root must use this instead of
 * `collectAsState(initial = AppSettings())`. DataStore answers a moment after
 * the first composition, and the defaults are not a neutral stand-in for that
 * moment: they are one particular set of choices, and the root decides from
 * them what may be composed at all. Composing nothing leaves the window
 * background up until the real answer is known.
 */
@Composable
fun storedSettingsOrNull(settings: Flow<AppSettings>): AppSettings? {
    val stored by settings.collectAsState(initial = null)
    return stored
}
