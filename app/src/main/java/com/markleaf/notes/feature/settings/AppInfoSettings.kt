package com.markleaf.notes.feature.settings

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.markleaf.notes.BuildConfig
import com.markleaf.notes.R
import com.markleaf.notes.update.UpdateSurface

/** The App group on the About page: version, application id and, in sideload builds, update checks. */
@Composable
internal fun AppInfoSettings(
    anchors: SectionAnchors
) {
    SettingLine(stringResource(R.string.version_format, BuildConfig.VERSION_NAME))
    SettingLine(stringResource(R.string.application_id_format, BuildConfig.APPLICATION_ID))
    // 사이드로드 빌드에서만 행이 생긴다. 스토어 빌드가 얻는 구현은
    // 아무것도 그리지 않는 스텁이다(D074, docs/AGENT_SPEC.md §15.9).
    UpdateSurface.SettingsRows(
        titleModifier = anchors.item(SettingsItem.UPDATE_CHECK)
    )
}

/**
 * The Device group on the About page (#781): the phone, its Android version and
 * its screen, with one button that copies them together with the app version
 * for a bug report. Nothing is sent anywhere; the copy only goes where the user
 * pastes it.
 */
@Composable
internal fun DeviceInfoSettings(anchors: SectionAnchors) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    // Keyed on the configuration so rotating or resizing the window shows the
    // screen as it is now.
    val configuration = LocalConfiguration.current
    val info = remember(configuration) { DeviceInfo.read(context.resources) }
    val lines = listOf(
        stringResource(R.string.device_model_format, info.device),
        stringResource(R.string.device_android_format, info.androidRelease, info.apiLevel),
        stringResource(R.string.device_screen_format, info.widthPx, info.heightPx),
        stringResource(R.string.device_screen_size_format, info.widthDp, info.heightDp, info.densityDpi)
    )
    lines.forEach { SettingLine(it) }
    val report = (listOf(stringResource(R.string.version_format, BuildConfig.VERSION_NAME)) + lines)
        .joinToString("\n")
    val copiedMessage = stringResource(R.string.device_info_copied)
    Spacer(Modifier.height(6.dp))
    OutlinedButton(
        modifier = anchors.item(SettingsItem.COPY_DEVICE_INFO, focusable = false),
        onClick = {
            clipboard.setText(AnnotatedString(report))
            // Android 13 and later confirm a copy on their own.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    ) {
        Text(stringResource(R.string.copy_device_info))
    }
}
