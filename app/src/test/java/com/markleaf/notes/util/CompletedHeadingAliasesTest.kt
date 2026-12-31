package com.markleaf.notes.util

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.LocaleManifest
import com.markleaf.notes.core.markdown.CompletedHeadingMatcher
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompletedHeadingAliasesTest {

    @Test
    fun `supported locale tags match config locales manifest exactly`() {
        val manifestCodes = LocaleManifest.entries.map { it.code }
        assertEquals(manifestCodes.size, CompletedHeadingAliases.SUPPORTED_LOCALE_TAGS.size)
        assertEquals(manifestCodes.toSet(), CompletedHeadingAliases.SUPPORTED_LOCALE_TAGS.toSet())
    }

    @Test
    fun `resolves localized default section names across all manifest resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expected = LocaleManifest.entries
            .map { readCompletedSectionName("src/main/res/${it.resDir}/strings.xml") }
            .filter { it.isNotEmpty() }
            .toSet()

        val resolved = CompletedHeadingAliases.resolveAliases(context)

        assertEquals(expected, resolved)
        assertTrue(CompletedTasksConfig.DEFAULT_SECTION_NAME in resolved)
        assertTrue(resolved.none { it.isBlank() })
    }

    @Test
    fun `resolves all locales even when base context uses a non-English locale`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val nonEnglishConfig = Configuration(appContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ko"))
        }
        val nonEnglishContext = appContext.createConfigurationContext(nonEnglishConfig)

        val fromDefault = CompletedHeadingAliases.resolveAliases(appContext)
        val fromKorean = CompletedHeadingAliases.resolveAliases(nonEnglishContext)

        assertEquals(fromDefault, fromKorean)
        assertTrue(CompletedTasksConfig.DEFAULT_SECTION_NAME in fromKorean)
    }

    @Test
    fun `get caches and returns the same alias set instance`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val first = CompletedHeadingAliases.get(context)
        val second = CompletedHeadingAliases.get(context)

        assertSame(first, second)
        assertEquals(CompletedHeadingAliases.resolveAliases(context), first)
    }

    @Test
    fun `resolved aliases match through CompletedHeadingMatcher`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val aliases = CompletedHeadingAliases.get(context)
        val config = CompletedTasksConfig(
            sectionName = "Custom",
            localizedAliases = aliases
        )

        for (alias in aliases) {
            assertTrue("Expected alias to match: $alias", CompletedHeadingMatcher.matches(alias, config))
        }
    }

    private fun readCompletedSectionName(path: String): String {
        val file = File(path)
        assertTrue("Expected strings file at ${file.absolutePath}", file.isFile)
        val strings = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
            .documentElement
            .getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val element = strings.item(i) as? Element ?: continue
            if (element.getAttribute("name") == "completed_section_default_name") {
                return element.textContent.trim()
            }
        }
        throw AssertionError("Missing completed_section_default_name in $path")
    }
}
