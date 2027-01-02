package com.markleaf.notes.util

import android.content.Context
import android.content.res.Configuration
import com.markleaf.notes.R
import java.util.Locale

/**
 * Resolves and caches the localized default "Completed" section heading name
 * across all languages declared in `config/locales.tsv`.
 *
 * Loading names through [Context.createConfigurationContext] keeps translations
 * in a single source of truth (`strings.xml`) with no hardcoded non-English
 * literals in Kotlin source.
 */
object CompletedHeadingAliases {

    /**
     * Exact BCP 47 locale tags declared in `config/locales.tsv` (verified by
     * unit test against `LocaleManifest`).
     */
    internal val SUPPORTED_LOCALE_TAGS: List<String> = listOf(
        "ko",
        "en",
        "ja",
        "zh",
        "zh-TW",
        "de",
        "fr",
        "es",
        "hr",
        "ru",
        "vi",
        "sk"
    )

    @Volatile
    private var cached: Set<String>? = null

    /**
     * Returns the cached set of localized default completed-section headings.
     * Uses the application context when available so callers never retain an
     * Activity reference.
     */
    fun get(context: Context): Set<String> {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: resolveAliases(context.applicationContext ?: context).also {
                cached = it
            }
        }
    }

    /** Resolves aliases without touching the cache. */
    internal fun resolveAliases(context: Context): Set<String> = buildSet {
        val baseConfig = context.resources.configuration
        for (tag in SUPPORTED_LOCALE_TAGS) {
            val localizedConfig = Configuration(baseConfig).apply {
                setLocale(Locale.forLanguageTag(tag))
            }
            val localizedName = context.createConfigurationContext(localizedConfig)
                .getString(R.string.completed_section_default_name)
                .trim()
            if (localizedName.isNotEmpty()) {
                add(localizedName)
            }
        }
    }
}
