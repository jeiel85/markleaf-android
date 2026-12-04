package com.markleaf.notes.feature.editor

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import com.markleaf.notes.R
import com.markleaf.notes.core.text.NoteColors
import com.markleaf.notes.feature.settings.ColorPickerDialog

/**
 * The note's colours with its own background (#618): the page, every surface
 * on it (bars, sheets, dialogs, each a step further from the page; the ⋮ menu
 * keeps the app's colours through [AppColorTheme], #676) and
 * the text on them, accents included. The text is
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
    val base = MaterialTheme.colorScheme
    CompositionLocalProvider(LocalAppColorScheme provides base) {
        MaterialTheme(
            colorScheme = noteColorScheme(base, color),
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content
        )
    }
}

/**
 * The app theme's colours under a [NoteColorTheme], or null outside one. Kept
 * for what opens over the note rather than being part of it (#676).
 */
internal val LocalAppColorScheme = compositionLocalOf<ColorScheme?> { null }

/**
 * [content] in the app theme's colours rather than the note's: the editor's ⋮
 * menu is the app's menu, not part of the note, and a menu tinted with the
 * note's colour read as part of the page (#676). Outside a [NoteColorTheme]
 * it changes nothing.
 */
@Composable
internal fun AppColorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LocalAppColorScheme.current ?: MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

/**
 * Pick the note's background colour (#618): a swatch, the hue, saturation and
 * brightness sliders, or a colour code, as the reporter asked. The same picker
 * as the widget colour, with the note's presets. [current] is the note's
 * colour, or null for the theme's; [onPick] gets the new one, or null when the
 * colour is removed.
 */
@Composable
internal fun NoteColorDialog(
    current: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val start = current ?: NoteColors.presets.first()
    ColorPickerDialog(
        initial = NoteColors.argb(start).toInt(),
        title = stringResource(R.string.note_color),
        previewText = stringResource(R.string.note_color_sample),
        applyLabel = stringResource(R.string.note_color_apply),
        presets = NoteColors.presets.map { NoteColors.argb(it).toInt() },
        removeLabel = stringResource(R.string.note_color_remove),
        onRemove = if (current != null) ({ onPick(null) }) else null,
        onDismiss = onDismiss,
        onConfirm = { argb -> onPick(NoteColors.fromArgb(argb.toLong())) }
    )
}
