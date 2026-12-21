package com.markleaf.notes.feature.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.font.SystemFaces
import com.markleaf.notes.core.text.NoteFonts
import com.markleaf.notes.ui.theme.withFontFamily

/**
 * The family a note's own font (#692, D096) draws with, or null when it has
 * none and the font chosen in Settings applies.
 */
internal fun noteFontFamily(font: String?): FontFamily? = when (NoteFonts.normalize(font)) {
    NoteFonts.SANS -> FontFamily.Default
    NoteFonts.SERIF -> SystemFaces.serif
    NoteFonts.MONOSPACE -> SystemFaces.monospace
    else -> null
}

/**
 * Wraps [content] in the note's own font (#692) when it has one, the app's
 * otherwise — the whole editor screen, as the app font is applied to the whole
 * app, so the page, its preview and what opens over it agree.
 *
 * Always through the same [MaterialTheme] call, with or without a font, for the
 * reason [NoteColorTheme] gives: picking the first font must not dispose the
 * editor under it.
 */
@Composable
internal fun NoteFontTheme(font: String?, content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    val family = noteFontFamily(font)
    val typography = remember(base, family) { if (family == null) base else base.withFontFamily(family) }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

/**
 * Pick the note's own body font (#692): the app's font, or one of the built-in
 * faces. A font file imported in Settings (#510) is not offered — it lives on
 * this device only, so the note would name a font no other device has (D096).
 * [current] is the note's font, or null for the app's; [onPick] gets the new
 * one, or null for the app's.
 */
@Composable
internal fun NoteFontDialog(
    current: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val selected = NoteFonts.normalize(current)
    val options: List<Pair<String?, String>> = listOf(
        null to stringResource(R.string.note_font_app),
        NoteFonts.SANS to stringResource(R.string.font_sans),
        NoteFonts.SERIF to stringResource(R.string.font_serif),
        NoteFonts.MONOSPACE to stringResource(R.string.font_monospace)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.note_font)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.note_font_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Column(Modifier.selectableGroup()) {
                    options.forEach { (font, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = font == selected,
                                    role = Role.RadioButton,
                                    onClick = { onPick(font) }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = font == selected, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            // Each built-in face set in itself, so the choice
                            // shows what it does.
                            val family = noteFontFamily(font)
                            Text(
                                text = label,
                                style = if (family == null) {
                                    MaterialTheme.typography.bodyLarge
                                } else {
                                    MaterialTheme.typography.bodyLarge.copy(fontFamily = family)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
