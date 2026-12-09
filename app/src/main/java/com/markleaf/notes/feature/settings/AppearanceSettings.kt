package com.markleaf.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.text.NoteColors
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.ColorPalette
import com.markleaf.notes.data.settings.CustomTheme
import com.markleaf.notes.data.settings.ThemeMode
import com.markleaf.notes.data.settings.WidgetOpacity
import com.markleaf.notes.feature.editor.NoteColorDialog
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope

/** The Appearance page: theme, colour palette and the home-screen widget's look. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettings(
    appSettings: AppSettings,
    settingsRepository: AppSettingsRepository,
    scope: CoroutineScope,
    anchors: SectionAnchors,
    onImportTheme: () -> Unit = {},
    onExportTheme: () -> Unit = {}
) {
    Text(
        text = stringResource(R.string.theme_label),
        modifier = anchors.item(SettingsItem.THEME),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
            val selected = appSettings.themeMode == mode
            if (selected) {
                Button(onClick = {}) {
                    Text(mode.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch { settingsRepository.setThemeMode(mode) }
                    }
                ) {
                    Text(mode.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.theme_mode_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.color_palette_label),
        modifier = anchors.item(SettingsItem.COLOR_PALETTE),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    // Three choices once a theme is imported don't fit one row on a narrow
    // phone, so they wrap like the widget opacities below.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorPalette.entries.forEach { palette ->
            // Custom is offered once there is a theme to draw (#679).
            if (palette == ColorPalette.CUSTOM && appSettings.customTheme == null) return@forEach
            val selected = appSettings.effectiveColorPalette == palette
            if (selected) {
                Button(onClick = {}) {
                    Text(palette.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch { settingsRepository.setColorPalette(palette) }
                    }
                ) {
                    Text(palette.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.theme_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    CustomThemeSetting(
        theme = appSettings.customTheme,
        titleModifier = anchors.item(SettingsItem.CUSTOM_THEME),
        onImport = onImportTheme,
        onExport = onExportTheme,
        onRemove = { scope.launch { settingsRepository.removeCustomTheme() } }
    )
    Spacer(Modifier.height(12.dp))
    DefaultNoteColorSetting(
        color = appSettings.defaultNoteColor,
        titleModifier = anchors.item(SettingsItem.DEFAULT_NOTE_COLOR),
        onChange = { color ->
            scope.launch { settingsRepository.setDefaultNoteColor(color) }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsGroupHeading(stringResource(R.string.settings_group_widget), first = false)
    Text(
        text = stringResource(R.string.widget_opacity_label),
        modifier = anchors.item(SettingsItem.WIDGET_OPACITY),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    // Five percentages don't fit one row on a narrow phone,
    // so they wrap like the font sizes below.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WidgetOpacity.entries.forEach { opacity ->
            val selected = appSettings.widgetOpacity == opacity
            if (selected) {
                Button(onClick = {}) {
                    Text(opacity.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch { settingsRepository.setWidgetOpacity(opacity) }
                    }
                ) {
                    Text(opacity.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.widget_opacity_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    WidgetColorSetting(
        customColor = appSettings.widgetCustomColor,
        titleModifier = anchors.item(SettingsItem.WIDGET_COLOR),
        onChange = { color ->
            scope.launch { settingsRepository.setWidgetCustomColor(color) }
        }
    )
}

/**
 * Settings → Appearance → Default note color (#699): the background of every
 * note without a colour of its own, picked with the same dialog as a note's
 * colour. [color] is `#RRGGBB` or null for the theme; [onChange] gets the new
 * one, or null to go back to the theme.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DefaultNoteColorSetting(
    color: String?,
    onChange: (String?) -> Unit,
    titleModifier: Modifier = Modifier
) {
    var picking by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.default_note_color_label),
        modifier = titleModifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (color == null) {
            Button(onClick = {}) { Text(stringResource(R.string.default_note_color_app)) }
            OutlinedButton(onClick = { picking = true }) {
                Text(stringResource(R.string.default_note_color_custom))
            }
        } else {
            OutlinedButton(onClick = { onChange(null) }) {
                Text(stringResource(R.string.default_note_color_app))
            }
            // Selected, but still tappable: it is how the colour gets changed.
            Button(onClick = { picking = true }) {
                Swatch(NoteColors.argb(color).toInt(), Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.default_note_color_custom))
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.default_note_color_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (picking) {
        NoteColorDialog(
            current = color,
            onPick = { picked ->
                picking = false
                onChange(picked)
            },
            onDismiss = { picking = false }
        )
    }
}

/**
 * Settings → Appearance → Theme file (#679, D095): bring a colour theme in as
 * a JSON file, take the current one out — or Markleaf's own colours, as a
 * template to edit — and forget an imported one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomThemeSetting(
    theme: CustomTheme?,
    titleModifier: Modifier,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onRemove: () -> Unit
) {
    Text(
        text = stringResource(R.string.custom_theme_label),
        modifier = titleModifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onImport) {
            Text(stringResource(R.string.custom_theme_import))
        }
        OutlinedButton(onClick = onExport) {
            Text(stringResource(R.string.custom_theme_export))
        }
        if (theme != null) {
            OutlinedButton(onClick = onRemove) {
                Text(stringResource(R.string.custom_theme_remove))
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    if (theme != null) {
        Text(
            text = stringResource(
                R.string.custom_theme_imported_format,
                theme.name.ifEmpty { stringResource(R.string.theme_custom) }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
    }
    Text(
        text = stringResource(R.string.custom_theme_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
