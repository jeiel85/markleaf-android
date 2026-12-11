package com.markleaf.notes.feature.settings

import java.text.Normalizer
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The matching behind Settings search (#517), on hand-built entries so each
 * rule is checked against strings chosen for it rather than whatever the
 * translations say this week.
 */
class SettingsSearchTest {
    private fun entry(title: String, vararg more: String, item: SettingsItem? = SettingsItem.THEME) =
        SettingsSearchEntry(SettingsCategory.APPEARANCE, item, title, listOf(title) + more)

    private fun titles(query: String, entries: List<SettingsSearchEntry>) =
        SettingsSearch.search(query, entries).map { it.title }

    @Test
    fun aBlankQueryFindsNothing() {
        val entries = listOf(entry("Theme"))
        assertTrue(SettingsSearch.search("", entries).isEmpty())
        assertTrue(SettingsSearch.search("   ", entries).isEmpty())
    }

    @Test
    fun caseDoesNotMatter() {
        assertEquals(listOf("Theme"), titles("THEME", listOf(entry("Theme"))))
    }

    @Test
    fun anOptionLabelFindsItsSetting() {
        val entries = listOf(entry("Theme", "Follow the system", "Light", "Dark"), entry("Font"))
        assertEquals(listOf("Theme"), titles("dark", entries))
    }

    @Test
    fun everyWordHasToBeThereButNotInOneString() {
        val entries = listOf(
            entry("Font size", "How large the writing is"),
            entry("Font", "Which typeface the writing uses")
        )
        assertEquals(listOf("Font size"), titles("font large", entries))
        assertEquals(listOf("Font size", "Font"), titles("writing font", entries))
    }

    @Test
    fun settingsNamedForTheQueryComeBeforeOnesThatOnlyMentionIt() {
        val entries = listOf(
            entry("Show note previews", "Under each title, a line of the note"),
            entry("Note title", "Where a note's title comes from")
        )
        assertEquals(listOf("Note title", "Show note previews"), titles("title", entries))
    }

    @Test
    fun latinAccentsAreIgnoredBothWays() {
        assertEquals(listOf("Thème"), titles("theme", listOf(entry("Thème"))))
        assertEquals(listOf("Theme"), titles("thème", listOf(entry("Theme"))))
        assertEquals(listOf("Cỡ chữ"), titles("co chu", listOf(entry("Cỡ chữ"))))
    }

    @Test
    fun kanaVoicingMarksStillCount() {
        // が and か are different words; dropping the mark would merge them.
        assertTrue(titles("か", listOf(entry("がいど"))).isEmpty())
        assertEquals(listOf("がいど"), titles("が", listOf(entry("がいど"))))
    }

    @Test
    fun aHangulSyllableStillBeingTypedMatches() {
        // Mid-composition the field holds "서" on the way to "설".
        assertEquals(listOf("설정"), titles("서", listOf(entry("설정"))))
    }

    @Test
    fun theCatalogueHasEverySectionAndEverySettingInPageOrder() {
        val entries = SettingsSearch.entries(text = { "s$it" })
        val sections = entries.filter { it.item == null }.map { it.section }
        val items = entries.mapNotNull { it.item }
        assertEquals(SettingsCategory.entries, sections)
        assertEquals(SettingsItem.entries, items)
        // A setting's section only moves forward down the page.
        assertEquals(items.map { it.section.ordinal }.sorted(), items.map { it.section.ordinal })
    }

    @Test
    fun aCategoryIsFoundByAGroupHeadingOnItsPage() {
        val lock = SettingsCategory.PRIVACY.groups.first()
        val entries = SettingsSearch.entries(
            text = {
                when (it) {
                    SettingsCategory.PRIVACY.label -> "Privacy & security"
                    lock -> "Lock"
                    else -> "x$it"
                }
            }
        )
        val hit = SettingsSearch.search("lock", entries).first()
        assertEquals(SettingsCategory.PRIVACY, hit.section)
        assertEquals(null, hit.item)
        assertEquals("Privacy & security", hit.title)
    }

    @Test
    fun accentStrippingMatchesTheRegexItReplaced() {
        // #721: the old regex threw on Android 9, so it was replaced by a
        // per-code-point check. The JVM still compiles the regex, so it serves
        // as the reference here for what "drop Latin accents" meant.
        val reference = Regex("(?<=\\p{IsLatin})[\\u0300-\\u036F]+")
        fun old(text: String): String {
            // The pre-#721 normalize(), verbatim apart from the regex.
            val stripped = Normalizer.normalize(text, Normalizer.Form.NFD).replace(reference, "")
            val composed = Normalizer.normalize(stripped, Normalizer.Form.NFC).lowercase(Locale.ROOT)
            return buildString {
                composed.forEach { c ->
                    if (c in '\uAC00'..'\uD7A3') append(Normalizer.normalize(c.toString(), Normalizer.Form.NFD))
                    else append(c)
                }
            }
        }
        listOf(
            "Thème", "tiếng Việt", "Cỡ chữ", "ÅÇÑØ", "Мой", "がいど", "설정",
            "e\u0301\u0302x", "1\u0301a", "\u0301start", "и\u0306e\u0301", "𝔄\u0301", "",
        ).forEach { assertEquals(it, old(it), SettingsSearch.normalize(it)) }
    }

    @Test
    fun cyrillicLettersWithMarksStayDistinct() {
        // й decomposes to и + breve; it is a letter of its own, not an accented и.
        assertTrue(titles("и", listOf(entry("Мой"))).isEmpty())
        assertEquals(listOf("Мой"), titles("й", listOf(entry("Мой"))))
    }

    @Test
    fun extraTextsAreSearchedAndExcludedSettingsAreNotListed() {
        val entries = SettingsSearch.entries(
            text = { "label" },
            include = { it != SettingsItem.UPDATE_CHECK },
            extraTexts = { if (it == SettingsItem.WIDGET_OPACITY) listOf("75 %") else emptyList() }
        )
        assertEquals(null, entries.find { it.item == SettingsItem.UPDATE_CHECK })
        assertEquals(SettingsItem.WIDGET_OPACITY, SettingsSearch.search("75", entries).single().item)
    }
}
