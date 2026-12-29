package com.markleaf.notes.widget

import android.content.Context

/**
 * Which note each placed [SingleNoteWidget] shows, and at what text size (#351).
 *
 * SharedPreferences rather than the app's DataStore: an `onUpdate` runs on the
 * receiver's main thread and has to answer immediately, and DataStore would mean
 * blocking a coroutine there for a value this small. Nothing outside the widget
 * reads it — it is placement state belonging to an id the launcher owns, not a
 * user setting, which is also why it is a separate file from `markleaf_settings`.
 *
 * Entries are keyed by `appWidgetId` and removed in [forget] when the launcher
 * reports the widget deleted, so removing a widget does not leave its note id
 * behind.
 */
object SingleNoteWidgetStore {

    private const val PREFS_NAME = "single_note_widget"
    private const val KEY_NOTE_PREFIX = "note_"
    private const val KEY_TEXT_SIZE_PREFIX = "text_size_"

    /** Text size of the widget's body, in sp, before [WidgetTextSize] scaling. */
    const val BASE_TEXT_SIZE_SP = 14f

    fun noteId(context: Context, appWidgetId: Int): String? =
        prefs(context).getString(KEY_NOTE_PREFIX + appWidgetId, null)

    fun textSize(context: Context, appWidgetId: Int): WidgetTextSize {
        val stored = prefs(context).getString(KEY_TEXT_SIZE_PREFIX + appWidgetId, null)
            ?: return WidgetTextSize.MEDIUM
        return WidgetTextSize.entries.firstOrNull { it.name == stored } ?: WidgetTextSize.MEDIUM
    }

    fun save(context: Context, appWidgetId: Int, noteId: String, textSize: WidgetTextSize) {
        prefs(context).edit()
            .putString(KEY_NOTE_PREFIX + appWidgetId, noteId)
            .putString(KEY_TEXT_SIZE_PREFIX + appWidgetId, textSize.name)
            .apply()
    }

    /** Drops every stored value for [appWidgetIds]. Called from `onDeleted`. */
    fun forget(context: Context, appWidgetIds: IntArray) {
        val editor = prefs(context).edit()
        for (appWidgetId in appWidgetIds) {
            editor.remove(KEY_NOTE_PREFIX + appWidgetId)
            editor.remove(KEY_TEXT_SIZE_PREFIX + appWidgetId)
        }
        editor.apply()
    }

    /** Body text size in sp for a widget configured at [textSize]. */
    fun bodySizeSp(textSize: WidgetTextSize): Float = BASE_TEXT_SIZE_SP * textSize.scale

    /**
     * Size in sp of the "nothing to show" message at [textSize].
     *
     * Stops at Extra large: unlike the body rows, this message cannot scroll, so
     * at the larger sizes a small widget would cut it off (#783).
     */
    fun messageSizeSp(textSize: WidgetTextSize): Float =
        minOf(bodySizeSp(textSize), bodySizeSp(WidgetTextSize.EXTRA_LARGE))

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
