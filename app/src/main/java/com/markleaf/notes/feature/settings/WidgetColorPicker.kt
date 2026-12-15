package com.markleaf.notes.feature.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.widget.readableTextColorOn

/**
 * Settings → Appearance → Widget color (#469).
 *
 * Input: the stored custom colour, or null for "follow the Colors palette".
 * Output: [onChange] with the new colour, or null to go back to the palette.
 *
 * The custom choice is Android 12+ only, like Material You: tinting the
 * widgets' rounded card from a `RemoteViews` needs `setColorStateList`, which
 * is API 31. Below that the chip is shown disabled with the reason, rather
 * than accepting a choice the widgets would silently ignore.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetColorSetting(
    customColor: Int?,
    onChange: (Int?) -> Unit,
    supported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    titleModifier: Modifier = Modifier
) {
    var picking by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.widget_color_label),
        modifier = titleModifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (customColor == null) {
            Button(onClick = {}) { Text(stringResource(R.string.widget_color_app)) }
            OutlinedButton(onClick = { picking = true }, enabled = supported) {
                Text(stringResource(R.string.widget_color_custom))
            }
        } else {
            OutlinedButton(onClick = { onChange(null) }) {
                Text(stringResource(R.string.widget_color_app))
            }
            // Selected, but still tappable: it is how the colour gets changed.
            Button(onClick = { picking = true }, enabled = supported) {
                Swatch(customColor, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.widget_color_custom))
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(
            if (supported) R.string.widget_color_description
            else R.string.widget_color_requires_android_12
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (picking) {
        ColorPickerDialog(
            initial = customColor ?: DEFAULT_PICKER_COLOR,
            title = stringResource(R.string.widget_color_label),
            previewText = stringResource(R.string.widget_color_preview),
            applyLabel = stringResource(R.string.widget_color_apply),
            onDismiss = { picking = false },
            onConfirm = { color ->
                picking = false
                onChange(color)
            }
        )
    }
}

/**
 * Hue / saturation / brightness sliders, a hex field and a few presets, with a
 * preview card drawn in the colour — including the text colour
 * [readableTextColorOn] will choose, so what you confirm is what the home
 * screen or the note shows. Shared by the widget colour (#469) and a note's
 * background colour (#618); [onRemove], when given, adds a button that takes
 * the colour away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorPickerDialog(
    initial: Int,
    title: String,
    previewText: String,
    applyLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    presets: List<Int> = PRESETS,
    removeLabel: String? = null,
    onRemove: (() -> Unit)? = null
) {
    val start = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }
    var hexText by remember { mutableStateOf(formatHexColor(initial)) }

    // The typed or slider-mirrored code when it parses, so the preview is exactly
    // what Apply saves; the HSV colour only while the field is mid-edit.
    val color = parseHexColor(hexText)
        ?: android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
    fun setFrom(picked: Int) {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(picked, it) }
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        hexText = formatHexColor(picked)
    }
    fun onSlider() {
        hexText = formatHexColor(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // The code field sits above the scrolling part rather than at its
            // bottom (#664). At the bottom, focusing it under a keyboard that
            // covers half the screen asked the scroll to bring it into view while
            // the dialog itself was being resized for the keyboard, and on
            // Android 11 the dialog jumped up and down until a key was typed,
            // then once per key. Outside the scroll there is nothing to bring
            // into view: the field stays where it is and the rest scrolls below.
            Column {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { typed ->
                        hexText = typed
                        parseHexColor(typed)?.let { parsed ->
                            val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(parsed, it) }
                            hue = hsv[0]
                            saturation = hsv[1]
                            brightness = hsv[2]
                        }
                    },
                    label = { Text(stringResource(R.string.widget_color_hex)) },
                    singleLine = true,
                    isError = parseHexColor(hexText) == null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(Color(color), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(readableTextColorOn(color))
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PresetSwatches(selectedColor = color, onPick = ::setFrom, presets = presets)
                    Spacer(Modifier.height(12.dp))
                    LabeledSlider(R.string.widget_color_hue, hue, 0f..360f) { hue = it; onSlider() }
                    LabeledSlider(R.string.widget_color_saturation, saturation, 0f..1f) {
                        saturation = it; onSlider()
                    }
                    LabeledSlider(R.string.widget_color_brightness, brightness, 0f..1f) {
                        brightness = it; onSlider()
                    }
                }
            }
        },
        confirmButton = {
            // The hex field always mirrors the sliders, so its value is what the
            // user sees; confirming it (not the HSV floats) keeps a typed code
            // exact, and an incomplete one can't silently apply the last valid
            // colour instead.
            val confirmed = parseHexColor(hexText)
            TextButton(
                onClick = { confirmed?.let(onConfirm) },
                enabled = confirmed != null
            ) {
                Text(applyLabel)
            }
        },
        dismissButton = {
            Row {
                if (onRemove != null && removeLabel != null) {
                    TextButton(onClick = onRemove) { Text(removeLabel) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    )
}

@Composable
private fun LabeledSlider(
    labelRes: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Slider(value = value, onValueChange = onValueChange, valueRange = range)
}

/**
 * The preset colours as a radio group, so TalkBack says what a swatch does and
 * which one is the current colour — not just its hex code (#262). A colour
 * typed in that is no preset leaves none selected.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PresetSwatches(selectedColor: Int, onPick: (Int) -> Unit, presets: List<Int> = PRESETS) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { preset ->
            val label = formatHexColor(preset)
            val selected = preset == selectedColor
            Swatch(
                preset,
                Modifier
                    .size(32.dp)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onPick(preset) }
                    )
                    .semantics { contentDescription = label },
                selected = selected
            )
        }
    }
}

@Composable
internal fun Swatch(color: Int, modifier: Modifier, selected: Boolean = false) {
    Box(
        modifier
            .background(Color(color), CircleShape)
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                CircleShape
            )
    )
}

/**
 * `#RRGGBB` or `RRGGBB`, any case, surrounding spaces ignored → opaque ARGB.
 * Anything else — including a 3-digit or alpha form — is null, because the
 * widget background is always opaque and the opacity is its own setting.
 */
internal fun parseHexColor(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != 6 || !digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return (0xFF000000 or digits.toLong(16)).toInt()
}

/** Opaque ARGB → `#RRGGBB`, the form [parseHexColor] reads back. */
internal fun formatHexColor(color: Int): String = "#%06X".format(color and 0xFFFFFF)

/** Markleaf green — the widgets' own colour — so "Custom" starts from what is on screen. */
private const val DEFAULT_PICKER_COLOR = 0xFF4CAF50.toInt()

private val PRESETS = listOf(
    0xFF4CAF50, 0xFF1E88E5, 0xFF8E24AA, 0xFFD81B60,
    0xFFF4511E, 0xFFFDD835, 0xFF546E7A, 0xFF212121, 0xFFFAFAFA
).map { it.toInt() }
