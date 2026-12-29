package com.markleaf.notes.feature.settings

import android.content.res.Resources
import android.os.Build
import java.util.Locale

/**
 * The phone a bug happens on, shown on the About page so it can be copied into
 * a report in one tap (#781).
 *
 * Read from [Build] and the display metrics only: no permission, and nothing
 * leaves the phone unless the user pastes it somewhere.
 */
internal data class DeviceInfo(
    val device: String,
    val androidRelease: String,
    val apiLevel: Int,
    val widthPx: Int,
    val heightPx: Int,
    val widthDp: Int,
    val heightDp: Int,
    val densityDpi: Int
) {
    companion object {
        fun read(resources: Resources): DeviceInfo {
            val metrics = resources.displayMetrics
            val configuration = resources.configuration
            return DeviceInfo(
                device = deviceName(Build.MANUFACTURER, Build.MODEL),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                apiLevel = Build.VERSION.SDK_INT,
                widthPx = metrics.widthPixels,
                heightPx = metrics.heightPixels,
                widthDp = configuration.screenWidthDp,
                heightDp = configuration.screenHeightDp,
                densityDpi = metrics.densityDpi
            )
        }

        /**
         * "Samsung SM-S921B" from manufacturer and model. Many models already
         * start with the maker's name ("Nokia 7.2", "motorola edge 40"), and
         * those are shown as the model alone instead of "Nokia Nokia 7.2".
         */
        fun deviceName(manufacturer: String?, model: String?): String {
            val maker = manufacturer.orEmpty().trim()
            val name = model.orEmpty().trim()
            if (maker.isEmpty()) return name
            if (name.isEmpty()) return maker.capitalized()
            if (name.startsWith(maker, ignoreCase = true)) return name
            return "${maker.capitalized()} $name"
        }

        private fun String.capitalized(): String =
            replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }
}
