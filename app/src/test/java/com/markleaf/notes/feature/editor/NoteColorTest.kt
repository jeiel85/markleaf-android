package com.markleaf.notes.feature.editor

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.markleaf.notes.core.text.NoteColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** A note's own background colour (#618): the code, the picker's maths and the theme it makes. */
class NoteColorTest {

    @Test
    fun aColourIsReadInTheFormsPeopleType() {
        assertEquals("#FFF3B0", NoteColors.normalize("#fff3b0"))
        assertEquals("#FFF3B0", NoteColors.normalize("FFF3B0"))
        assertEquals("#AABBCC", NoteColors.normalize(" #abc "))
        for (raw in listOf(null, "", "#ff", "#fff3b0aa", "red", "#GGGGGG", "rgb(1,2,3)")) {
            assertNull(raw, NoteColors.normalize(raw))
        }
    }

    @Test
    fun aColourRoundTripsThroughItsArgbValue() {
        assertEquals(0xFFFFF3B0L, NoteColors.argb("#FFF3B0"))
        assertEquals("#FFF3B0", NoteColors.fromArgb(0xFFFFF3B0L))
        for (preset in NoteColors.presets) assertEquals(preset, NoteColors.fromArgb(NoteColors.argb(preset)))
    }

    @Test
    fun theSlidersGiveBackTheColourTheyWereSetFrom() {
        for (color in NoteColors.presets + listOf("#000000", "#FFFFFF", "#FF0000", "#00FF00", "#0000FF", "#123456")) {
            val hsv = hsvOf(color)
            assertEquals(color, colorOfHsv(hsv[0], hsv[1], hsv[2]))
        }
    }

    @Test
    fun aNoteWithoutAColourKeepsTheTheme() {
        val base = lightColorScheme()
        assertSame(base, noteColorScheme(base, null))
        assertSame(base, noteColorScheme(base, "not a colour"))
    }

    @Test
    fun theTextOnEverySurfaceOfAColouredNoteIsReadable() {
        // #81C784: the dark theme's green link vanished on it (Codex on #628).
        val colors = NoteColors.presets + listOf("#000000", "#FFFFFF", "#808080", "#3F51B5", "#FFEB3B", "#7A7A7A", "#81C784")
        for (base in listOf(lightColorScheme(), darkColorScheme())) {
            for (color in colors) {
                val scheme = noteColorScheme(base, color)
                assertEquals(Color(NoteColors.argb(color)), scheme.background)
                for ((name, surface) in listOf(
                    "background" to scheme.background,
                    "surfaceContainer" to scheme.surfaceContainer,
                    "surfaceContainerHigh" to scheme.surfaceContainerHigh,
                    "surfaceContainerHighest" to scheme.surfaceContainerHighest
                )) {
                    val ratio = contrast(surface, scheme.onSurface)
                    assertTrue("$color $name: $ratio", ratio >= 4.5)
                }
                assertTrue("$color secondary text", contrast(scheme.background, scheme.onSurfaceVariant) >= 3.0)
                // Headings, links, checkboxes and code are drawn in the accents.
                for ((name, accent) in listOf(
                    "primary" to scheme.primary,
                    "secondary" to scheme.secondary,
                    "tertiary" to scheme.tertiary,
                    "error" to scheme.error
                )) {
                    val ratio = contrast(scheme.background, accent)
                    assertTrue("$color $name: $ratio", ratio >= 4.49)
                }
            }
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }
}
