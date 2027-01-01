package com.markleaf.notes.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.markleaf.notes.data.settings.CustomTheme
import com.markleaf.notes.data.settings.CustomThemeCodec
import com.markleaf.notes.data.settings.EditorFont
import com.markleaf.notes.data.settings.EditorFontSize
import com.markleaf.notes.data.settings.EditorLineSpacing

/**
 * The colour scheme an imported theme draws in one mode (#679, D095):
 * Markleaf green's scheme with each role the file sets replaced. Material You
 * is never the base, so wallpaper colours can't leak into a custom theme.
 */
fun customColorScheme(theme: CustomTheme, darkTheme: Boolean): ColorScheme {
    val base = if (darkTheme) DarkColorScheme else LightColorScheme
    val colors = if (darkTheme) theme.dark else theme.light
    return colors.entries.fold(base) { scheme, (role, argb) -> scheme.withRole(role, Color(argb)) }
}

/**
 * Every role of [scheme] as opaque ARGB, keyed by [CustomThemeCodec.ROLES] —
 * what Export writes, so the file holds the colours the app draws.
 */
fun themeFileColors(scheme: ColorScheme): Map<String, Int> =
    CustomThemeCodec.ROLES.associateWith { role -> scheme.role(role).copy(alpha = 1f).toArgb() }

/**
 * The file Export writes: the imported [theme] with every role filled in, or
 * — with none imported — Markleaf green's colours under [fallbackName], a
 * complete template to edit. [font], [fontSize] and [lineSpacing] are the
 * current Settings, written alongside so the file restores them too (#801).
 */
fun themeFileText(
    theme: CustomTheme?,
    fallbackName: String,
    font: EditorFont? = null,
    fontSize: EditorFontSize? = null,
    lineSpacing: EditorLineSpacing? = null
): String {
    val light = theme?.let { customColorScheme(it, darkTheme = false) } ?: LightColorScheme
    val dark = theme?.let { customColorScheme(it, darkTheme = true) } ?: DarkColorScheme
    val name = theme?.name?.takeIf { it.isNotEmpty() } ?: fallbackName
    return CustomThemeCodec.export(
        name, themeFileColors(light), themeFileColors(dark), font, fontSize, lineSpacing
    )
}

/** [this] with [role] (a [CustomThemeCodec.ROLES] name) set to [color]; an unknown name changes nothing. */
internal fun ColorScheme.withRole(role: String, color: Color): ColorScheme = when (role) {
    "primary" -> copy(primary = color)
    "onPrimary" -> copy(onPrimary = color)
    "primaryContainer" -> copy(primaryContainer = color)
    "onPrimaryContainer" -> copy(onPrimaryContainer = color)
    "inversePrimary" -> copy(inversePrimary = color)
    "secondary" -> copy(secondary = color)
    "onSecondary" -> copy(onSecondary = color)
    "secondaryContainer" -> copy(secondaryContainer = color)
    "onSecondaryContainer" -> copy(onSecondaryContainer = color)
    "tertiary" -> copy(tertiary = color)
    "onTertiary" -> copy(onTertiary = color)
    "tertiaryContainer" -> copy(tertiaryContainer = color)
    "onTertiaryContainer" -> copy(onTertiaryContainer = color)
    "background" -> copy(background = color)
    "onBackground" -> copy(onBackground = color)
    "surface" -> copy(surface = color)
    "onSurface" -> copy(onSurface = color)
    "surfaceVariant" -> copy(surfaceVariant = color)
    "onSurfaceVariant" -> copy(onSurfaceVariant = color)
    "surfaceTint" -> copy(surfaceTint = color)
    "inverseSurface" -> copy(inverseSurface = color)
    "inverseOnSurface" -> copy(inverseOnSurface = color)
    "error" -> copy(error = color)
    "onError" -> copy(onError = color)
    "errorContainer" -> copy(errorContainer = color)
    "onErrorContainer" -> copy(onErrorContainer = color)
    "outline" -> copy(outline = color)
    "outlineVariant" -> copy(outlineVariant = color)
    "scrim" -> copy(scrim = color)
    "surfaceBright" -> copy(surfaceBright = color)
    "surfaceDim" -> copy(surfaceDim = color)
    "surfaceContainer" -> copy(surfaceContainer = color)
    "surfaceContainerHigh" -> copy(surfaceContainerHigh = color)
    "surfaceContainerHighest" -> copy(surfaceContainerHighest = color)
    "surfaceContainerLow" -> copy(surfaceContainerLow = color)
    "surfaceContainerLowest" -> copy(surfaceContainerLowest = color)
    else -> this
}

/** The colour [this] draws for [role] (a [CustomThemeCodec.ROLES] name); [Color.Unspecified] for an unknown name. */
internal fun ColorScheme.role(role: String): Color = when (role) {
    "primary" -> primary
    "onPrimary" -> onPrimary
    "primaryContainer" -> primaryContainer
    "onPrimaryContainer" -> onPrimaryContainer
    "inversePrimary" -> inversePrimary
    "secondary" -> secondary
    "onSecondary" -> onSecondary
    "secondaryContainer" -> secondaryContainer
    "onSecondaryContainer" -> onSecondaryContainer
    "tertiary" -> tertiary
    "onTertiary" -> onTertiary
    "tertiaryContainer" -> tertiaryContainer
    "onTertiaryContainer" -> onTertiaryContainer
    "background" -> background
    "onBackground" -> onBackground
    "surface" -> surface
    "onSurface" -> onSurface
    "surfaceVariant" -> surfaceVariant
    "onSurfaceVariant" -> onSurfaceVariant
    "surfaceTint" -> surfaceTint
    "inverseSurface" -> inverseSurface
    "inverseOnSurface" -> inverseOnSurface
    "error" -> error
    "onError" -> onError
    "errorContainer" -> errorContainer
    "onErrorContainer" -> onErrorContainer
    "outline" -> outline
    "outlineVariant" -> outlineVariant
    "scrim" -> scrim
    "surfaceBright" -> surfaceBright
    "surfaceDim" -> surfaceDim
    "surfaceContainer" -> surfaceContainer
    "surfaceContainerHigh" -> surfaceContainerHigh
    "surfaceContainerHighest" -> surfaceContainerHighest
    "surfaceContainerLow" -> surfaceContainerLow
    "surfaceContainerLowest" -> surfaceContainerLowest
    else -> Color.Unspecified
}
