package com.markleaf.notes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.text.NoteColors

/**
 * The note's colours with its own background (#618): the page, every surface
 * on it (bars, menus, sheets, dialogs, each a step further from the page) and
 * the text on them. Accents and buttons keep the theme's colours. The text is
 * black or white, whichever reads better on the colour, so a note stays
 * readable whatever was picked and whichever theme the app is in; a menu in
 * the app's dark grey with that black text is what replacing only the page
 * would have given.
 */
internal fun noteColorScheme(base: ColorScheme, color: String?): ColorScheme {
    val background = color?.let { NoteColors.normalize(it) }?.let { Color(NoteColors.argb(it)) } ?: return base
    val text = contentColorOn(background)
    // A surface a few percent away from the text colour: visibly a layer above
    // the page, and never closer to the text than the page is, so what is
    // readable on the page is readable on a menu or a dialog over it.
    val away = if (text == Color.Black) Color.White else Color.Black
    fun layer(amount: Float) = away.copy(alpha = amount).compositeOver(background)
    // Accents are text too (headings, links, checkboxes and code in the editor
    // and the preview), so each is moved towards the text colour until it reads
    // on the page: the dark theme's light green link on a light green note was
    // invisible (Codex on #628). An accent that already reads is left as it is.
    val primary = readableOn(base.primary, background, text)
    val secondary = readableOn(base.secondary, background, text)
    val tertiary = readableOn(base.tertiary, background, text)
    val error = readableOn(base.error, background, text)
    return base.copy(
        primary = primary,
        onPrimary = contentColorOn(primary),
        secondary = secondary,
        onSecondary = contentColorOn(secondary),
        tertiary = tertiary,
        onTertiary = contentColorOn(tertiary),
        error = error,
        onError = contentColorOn(error),
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = layer(0.10f),
        onSurfaceVariant = text.copy(alpha = 0.72f).compositeOver(background),
        surfaceTint = text,
        surfaceBright = background,
        surfaceDim = layer(0.08f),
        surfaceContainerLowest = background,
        surfaceContainerLow = layer(0.03f),
        surfaceContainer = layer(0.05f),
        surfaceContainerHigh = layer(0.08f),
        surfaceContainerHighest = layer(0.11f),
        outline = text.copy(alpha = 0.45f).compositeOver(background),
        outlineVariant = text.copy(alpha = 0.18f).compositeOver(background)
    )
}

/**
 * [accent], or the nearest step from it towards [text] that reaches 4.5:1 on
 * [background]. [text] itself reaches it (see [contentColorOn]), so this
 * always ends readable, and keeps as much of the accent's hue as it can.
 */
internal fun readableOn(accent: Color, background: Color, text: Color): Color {
    for (step in 0..20) {
        val candidate = lerp(accent, text, step / 20f)
        if (contrastRatio(candidate, background) >= 4.5f) return candidate
    }
    return text
}

/** WCAG contrast ratio of two opaque colours. */
internal fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

/** Black or white, whichever contrasts more with [background]: one always clears 4.5:1. */
internal fun contentColorOn(background: Color): Color {
    // Black's contrast is (L + 0.05) / 0.05 and white's 1.05 / (L + 0.05);
    // they are equal where (L + 0.05)² = 0.0525.
    val l = background.luminance() + 0.05f
    return if (l * l > 0.0525f) Color.Black else Color.White
}

/**
 * Wraps [content] in [noteColorScheme]: the note's colours when it has its
 * own, the theme's otherwise.
 *
 * Always through the same [MaterialTheme] call, with or without a colour.
 * Calling [content] directly when there is none would put it at a different
 * place in the composition, so picking the first colour would dispose the
 * editor under it and build a new one: the text field, Undo and the screen's
 * leave handling all reset by choosing a colour.
 */
@Composable
internal fun NoteColorTheme(color: String?, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = noteColorScheme(MaterialTheme.colorScheme, color),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

/** Hue (0–360), saturation and brightness (0–1) of an opaque `#RRGGBB`. */
internal fun hsvOf(color: String): FloatArray {
    val argb = NoteColors.argb(color)
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val delta = max - minOf(r, g, b)
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return floatArrayOf(hue, if (max == 0f) 0f else delta / max, max)
}

/** `#RRGGBB` for a hue (0–360), saturation and brightness (0–1). */
internal fun colorOfHsv(hue: Float, saturation: Float, brightness: Float): String {
    val c = Color.hsv(hue.coerceIn(0f, 360f) % 360f, saturation.coerceIn(0f, 1f), brightness.coerceIn(0f, 1f))
    fun channel(v: Float) = Math.round(v * 255f).toLong()
    return NoteColors.fromArgb((channel(c.red) shl 16) or (channel(c.green) shl 8) or channel(c.blue))
}

/**
 * Pick the note's background colour (#618): a swatch, three sliders (hue,
 * saturation, brightness) or a colour code, as the reporter asked. [current]
 * is the note's colour, or null for the theme's; [onPick] gets the new one,
 * or null when the colour is removed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteColorDialog(
    current: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val start = current ?: NoteColors.presets.first()
    var picked by rememberSaveable { mutableStateOf(start) }
    var code by rememberSaveable { mutableStateOf(start) }
    val startHsv = hsvOf(start)
    var hue by rememberSaveable { mutableFloatStateOf(startHsv[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(startHsv[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(startHsv[2]) }

    fun takeColor(color: String, fromCode: Boolean = false) {
        picked = color
        if (!fromCode) code = color
        val hsv = hsvOf(color)
        // A grey has no hue of its own; keep the slider where it was.
        if (hsv[1] > 0f) hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
    }

    fun fromSliders() {
        picked = colorOfHsv(hue, saturation, brightness)
        code = picked
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.note_color)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val swatch = Color(NoteColors.argb(picked))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(swatch, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .testTag("note_color_sample")
                ) {
                    Text(stringResource(R.string.note_color_sample), color = contentColorOn(swatch))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    NoteColors.presets.forEach { preset ->
                        val selected = preset == picked
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(Color(NoteColors.argb(preset)), CircleShape)
                                .border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable { takeColor(preset) }
                                .semantics { contentDescription = preset }
                        )
                    }
                }
                SliderRow(stringResource(R.string.note_color_hue), hue, 0f..360f, "note_color_hue") {
                    hue = it
                    fromSliders()
                }
                SliderRow(stringResource(R.string.note_color_saturation), saturation, 0f..1f, "note_color_saturation") {
                    saturation = it
                    fromSliders()
                }
                SliderRow(stringResource(R.string.note_color_brightness), brightness, 0f..1f, "note_color_brightness") {
                    brightness = it
                    fromSliders()
                }
                val codeValid = NoteColors.normalize(code) != null
                OutlinedTextField(
                    value = code,
                    onValueChange = { typed ->
                        code = typed
                        NoteColors.normalize(typed)?.let { takeColor(it, fromCode = true) }
                    },
                    label = { Text(stringResource(R.string.note_color_code)) },
                    singleLine = true,
                    isError = !codeValid,
                    supportingText = if (codeValid) null else {
                        { Text(stringResource(R.string.note_color_code_invalid)) }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("note_color_code")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(picked) }) { Text(stringResource(R.string.note_color_apply)) }
        },
        dismissButton = {
            Row {
                if (current != null) {
                    TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.note_color_remove)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    )
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onChange: (Float) -> Unit
) {
    Text(label, style = MaterialTheme.typography.labelMedium)
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        modifier = Modifier
            .testTag(tag)
            .semantics { contentDescription = label }
    )
}
