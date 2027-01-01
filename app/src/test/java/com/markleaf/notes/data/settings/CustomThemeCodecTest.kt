package com.markleaf.notes.data.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The theme file format (#679, D095). Robolectric for the platform's org.json,
 * which is what reads the files on a device.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class CustomThemeCodecTest {

    private fun valid(text: String): CustomTheme {
        val result = CustomThemeCodec.parse(text)
        assertTrue("expected a theme, got $result", result is CustomThemeCodec.ParseResult.Valid)
        return (result as CustomThemeCodec.ParseResult.Valid).theme
    }

    @Test
    fun `a small file reads with only the roles it sets`() {
        val theme = valid(
            """{"markleafTheme": 1, "name": "Morandi blue",
               "light": {"primary": "#4f6d8a", "background": "#F4F6F8"},
               "dark": {"primary": "#A9C2DA"}}"""
        )
        assertEquals("Morandi blue", theme.name)
        assertEquals(mapOf("primary" to 0xFF4F6D8A.toInt(), "background" to 0xFFF4F6F8.toInt()), theme.light)
        assertEquals(mapOf("primary" to 0xFFA9C2DA.toInt()), theme.dark)
    }

    @Test
    fun `either mode and the name may be left out, and other top-level keys are ignored`() {
        val theme = valid("""{"markleafTheme": 1, "description": "soft", "dark": {"surface": "#101010"}}""")
        assertEquals("", theme.name)
        assertTrue(theme.light.isEmpty())
        assertEquals(mapOf("surface" to 0xFF101010.toInt()), theme.dark)
    }

    @Test
    fun `text that is not a JSON object is not json`() {
        assertEquals(CustomThemeCodec.ParseResult.NotJson, CustomThemeCodec.parse("primary: green"))
        assertEquals(CustomThemeCodec.ParseResult.NotJson, CustomThemeCodec.parse("[1, 2]"))
        assertEquals(CustomThemeCodec.ParseResult.NotJson, CustomThemeCodec.parse(""))
    }

    @Test
    fun `json without the format key is some other file`() {
        assertEquals(
            CustomThemeCodec.ParseResult.NotATheme,
            CustomThemeCodec.parse("""{"light": {"primary": "#000000"}}""")
        )
    }

    @Test
    fun `a later format version is refused as newer`() {
        assertEquals(
            CustomThemeCodec.ParseResult.Newer,
            CustomThemeCodec.parse("""{"markleafTheme": 2, "light": {"primary": "#000000"}}""")
        )
    }

    @Test
    fun `a version that is not a whole number from 1 names the key`() {
        listOf("\"1\"", "0", "1.5", "-1").forEach { version ->
            assertEquals(
                version,
                CustomThemeCodec.ParseResult.Invalid("markleafTheme"),
                CustomThemeCodec.parse("""{"markleafTheme": $version, "light": {"primary": "#000000"}}""")
            )
        }
    }

    @Test
    fun `a misspelt role is named rather than ignored`() {
        assertEquals(
            CustomThemeCodec.ParseResult.Invalid("light.onSurfce"),
            CustomThemeCodec.parse("""{"markleafTheme": 1, "light": {"primary": "#000000", "onSurfce": "#FFFFFF"}}""")
        )
    }

    @Test
    fun `a colour that is not #RRGGBB is named`() {
        listOf("\"blue\"", "\"#FFF\"", "\"#80FFFFFF\"", "\"#GG0000\"", "16777215", "null").forEach { value ->
            assertEquals(
                value,
                CustomThemeCodec.ParseResult.Invalid("dark.primary"),
                CustomThemeCodec.parse("""{"markleafTheme": 1, "dark": {"primary": $value}}""")
            )
        }
    }

    @Test
    fun `a mode that is not an object, or a file setting no colour, is invalid`() {
        assertEquals(
            CustomThemeCodec.ParseResult.Invalid("light"),
            CustomThemeCodec.parse("""{"markleafTheme": 1, "light": "#000000"}""")
        )
        assertEquals(
            CustomThemeCodec.ParseResult.Invalid("light"),
            CustomThemeCodec.parse("""{"markleafTheme": 1, "light": {}, "dark": {}}""")
        )
        assertEquals(
            CustomThemeCodec.ParseResult.Invalid("name"),
            CustomThemeCodec.parse("""{"markleafTheme": 1, "name": 3, "light": {"primary": "#000000"}}""")
        )
    }

    @Test
    fun `the name is one line and at most forty characters`() {
        val theme = valid(
            """{"markleafTheme": 1, "name": "  Soft\n\tblue  ${"x".repeat(60)}", "light": {"primary": "#000000"}}"""
        )
        assertEquals(("Soft blue " + "x".repeat(60)).take(CustomThemeCodec.MAX_NAME_LENGTH), theme.name)
    }

    @Test
    fun `the stored form reads back as the same theme`() {
        val theme = CustomTheme(
            name = "Night",
            light = mapOf("primary" to 0xFF112233.toInt()),
            dark = mapOf("background" to 0xFF000000.toInt(), "onBackground" to 0xFFEEEEEE.toInt())
        )
        assertEquals(theme, CustomThemeCodec.decode(CustomThemeCodec.encode(theme)))
    }

    @Test
    fun `a stored value that no longer reads is no theme`() {
        assertNull(CustomThemeCodec.decode(null))
        assertNull(CustomThemeCodec.decode("not json"))
    }

    @Test
    fun `an export lists every role in both modes and imports again`() {
        val colors = CustomThemeCodec.ROLES.associateWith { 0xFF336699.toInt() }
        val text = CustomThemeCodec.export("Template", colors, colors)

        val json = JSONObject(text)
        assertEquals(1, json.getInt("markleafTheme"))
        assertEquals(CustomThemeCodec.ROLES, json.getJSONObject("light").keys().asSequence().toList())
        assertEquals("#336699", json.getJSONObject("dark").getString("surfaceContainerLowest"))
        assertEquals(CustomTheme("Template", colors, colors), valid(text))
    }

    @Test
    fun `a file may set the font, text size and line spacing by their names`() {
        val theme = valid(
            """{"markleafTheme": 1, "light": {"primary": "#000000"},
               "font": "serif", "fontSize": "extraLarge", "lineSpacing": " relaxed "}"""
        )
        assertEquals(EditorFont.SERIF, theme.font)
        assertEquals(EditorFontSize.EXTRA_LARGE, theme.fontSize)
        assertEquals(EditorLineSpacing.RELAXED, theme.lineSpacing)

        val colorsOnly = valid("""{"markleafTheme": 1, "light": {"primary": "#000000"}, "font": null}""")
        assertNull(colorsOnly.font)
        assertNull(colorsOnly.fontSize)
        assertNull(colorsOnly.lineSpacing)
    }

    @Test
    fun `a font, size or spacing Markleaf does not offer is named rather than ignored`() {
        listOf(
            "font" to "\"Roboto\"",
            "font" to "\"custom\"",
            "fontSize" to "18",
            "fontSize" to "\"huge\"",
            "lineSpacing" to "1.5"
        ).forEach { (key, value) ->
            assertEquals(
                "$key: $value",
                CustomThemeCodec.ParseResult.Invalid(key),
                CustomThemeCodec.parse("""{"markleafTheme": 1, "light": {"primary": "#000000"}, "$key": $value}""")
            )
        }
    }

    @Test
    fun `an export carries the writing settings except a picked font file`() {
        val colors = CustomThemeCodec.ROLES.associateWith { 0xFF336699.toInt() }
        val text = CustomThemeCodec.export(
            "Template", colors, colors, EditorFont.MONOSPACE, EditorFontSize.SMALL, EditorLineSpacing.COMPACT
        )
        val json = JSONObject(text)
        assertEquals("monospace", json.getString("font"))
        assertEquals("small", json.getString("fontSize"))
        assertEquals("compact", json.getString("lineSpacing"))
        assertEquals(
            CustomTheme("Template", colors, colors, EditorFont.MONOSPACE, EditorFontSize.SMALL, EditorLineSpacing.COMPACT),
            valid(text)
        )

        val custom = JSONObject(CustomThemeCodec.export("T", colors, colors, EditorFont.CUSTOM, null, null))
        assertTrue(!custom.has("font") && !custom.has("fontSize") && !custom.has("lineSpacing"))
    }

    @Test
    fun `importing applies the writing settings a file names and keeps the rest`() = runTest {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        repo.setEditorFont(EditorFont.MONOSPACE)
        repo.setEditorLineSpacing(EditorLineSpacing.COMPACT)

        repo.setCustomTheme(
            CustomTheme(
                "Soft", mapOf("primary" to 0xFF445566.toInt()), emptyMap(),
                font = EditorFont.SERIF, fontSize = EditorFontSize.LARGE
            )
        )
        val settings = repo.settings.first()
        assertEquals(EditorFont.SERIF, settings.editorFont)
        assertEquals(EditorFontSize.LARGE, settings.editorFontSize)
        assertEquals(EditorLineSpacing.COMPACT, settings.editorLineSpacing)
        // The stored theme is its colours; the settings above now hold the rest.
        assertEquals(CustomTheme("Soft", mapOf("primary" to 0xFF445566.toInt()), emptyMap()), settings.customTheme)
    }

    @Test
    fun `importing a theme switches to it and removing it goes back to green`() = runTest {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        val theme = CustomTheme("Soft", mapOf("primary" to 0xFF445566.toInt()), emptyMap())

        repo.setCustomTheme(theme)
        val imported = repo.settings.first()
        assertEquals(theme, imported.customTheme)
        assertEquals(ColorPalette.CUSTOM, imported.colorPalette)
        assertEquals(theme, imported.activeCustomTheme)

        repo.setColorPalette(ColorPalette.MATERIAL_YOU)
        assertNull(repo.settings.first().activeCustomTheme)
        repo.setColorPalette(ColorPalette.CUSTOM)

        repo.removeCustomTheme()
        val removed = repo.settings.first()
        assertNull(removed.customTheme)
        assertEquals(ColorPalette.MARKLEAF_GREEN, removed.colorPalette)
    }

    @Test
    fun `removing a theme that is not in use keeps the chosen palette`() = runTest {
        val repo = AppSettingsRepository(InMemoryPreferencesDataStore())
        repo.setCustomTheme(CustomTheme("", mapOf("primary" to 0xFF445566.toInt()), emptyMap()))
        repo.setColorPalette(ColorPalette.MATERIAL_YOU)

        repo.removeCustomTheme()
        assertEquals(ColorPalette.MATERIAL_YOU, repo.settings.first().colorPalette)
    }

    @Test
    fun `custom chosen with no readable theme draws as green`() {
        val settings = AppSettings(colorPalette = ColorPalette.CUSTOM, customTheme = null)
        assertEquals(ColorPalette.MARKLEAF_GREEN, settings.effectiveColorPalette)
        assertNull(settings.activeCustomTheme)
    }
}
