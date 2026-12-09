package com.markleaf.notes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.markleaf.notes.data.settings.CustomTheme
import com.markleaf.notes.data.settings.CustomThemeCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** How an imported theme becomes the app's colours (#679, D095). */
class CustomThemeColorsTest {

    /** A role the file format names but the scheme mapping forgot would be silently ignored. */
    @Test
    fun everyRoleOfTheFormatReachesTheColourScheme() {
        val marker = Color(0xFF123456)
        CustomThemeCodec.ROLES.forEach { role ->
            assertNotEquals(role, marker, LightColorScheme.role(role))
            assertEquals(role, marker, LightColorScheme.withRole(role, marker).role(role))
        }
    }

    @Test
    fun eachModeTakesItsOwnRolesAndKeepsMarkleafGreenForTheRest() {
        val theme = CustomTheme(
            name = "Blue",
            light = mapOf("primary" to 0xFF4F6D8A.toInt()),
            dark = mapOf("background" to 0xFF1B1F24.toInt())
        )

        val light = customColorScheme(theme, darkTheme = false)
        assertEquals(Color(0xFF4F6D8A), light.primary)
        assertEquals(LightColorScheme.background, light.background)

        val dark = customColorScheme(theme, darkTheme = true)
        assertEquals(Color(0xFF1B1F24), dark.background)
        assertEquals(DarkColorScheme.primary, dark.primary)
    }

    @Test
    fun theFileColoursOfASchemeCoverEveryRoleAsOpaqueColours() {
        val colors = themeFileColors(DarkColorScheme)
        assertEquals(CustomThemeCodec.ROLES, colors.keys.toList())
        assertEquals(DarkColorScheme.surface.toArgb(), colors.getValue("surface"))
        colors.values.forEach { assertEquals(0xFF, it ushr 24) }
    }
}
