package com.markleaf.notes.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.local.entity.toDomain
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.notes.sortNotesForDisplay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * RemoteViewsService that backs the recent-notes list inside [QuickNoteWidget].
 *
 * Why runBlocking is OK here: RemoteViewsFactory.onDataSetChanged() is called on a
 * background thread by the AppWidgetManager precisely so we can do synchronous I/O.
 * Only the top 10 are kept for the rows.
 */
class QuickNoteWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        QuickNoteWidgetFactory(applicationContext)
}

private class QuickNoteWidgetFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var notes: List<Note> = emptyList()

    /**
     * The palette the rows are drawn in (#375), re-read with the notes.
     *
     * Read in `onDataSetChanged` rather than per row: that is the background
     * pass, and `getViewAt` runs once per visible row.
     */
    private var colors: WidgetColors? = null

    override fun onCreate() {}

    override fun onDataSetChanged() {
        // This thread is the only place in the widget stack that may read
        // DataStore, so it is where the appearance mirror is kept honest — see
        // WidgetPaletteStore.syncFromSettings. When the mirror moved, the
        // container the provider drew is a repaint behind these rows, so ask for
        // one; that update ends in another notifyAppWidgetViewDataChanged, which
        // lands here with the mirror already matching and stops.
        if (WidgetPaletteStore.syncFromSettings(context)) {
            QuickNoteWidget.refreshAll(context)
        }
        colors = WidgetPalette.colors(context)
        notes = runBlocking {
            val db = AppDatabase.getInstance(context)
            // In the notes list's order (#262): the query sorts by pinned →
            // sortOrder → updatedAt, which is the custom order and only right
            // while the list uses it. The list has no limit, so this sorts
            // everything before taking the top 10.
            val mode = AppSettingsRepository(context).settings.first().notesSortMode
            sortNotesForDisplay(db.noteDao().observeNotes().first().map { it.toDomain() }, mode).take(10)
        }
    }

    override fun onDestroy() {
        notes = emptyList()
        colors = null
    }

    override fun getCount(): Int = notes.size

    override fun getViewAt(position: Int): RemoteViews {
        val note = notes[position]
        val view = RemoteViews(context.packageName, R.layout.widget_quick_note_item)
        view.setTextViewText(
            R.id.widget_item_title,
            note.title.ifBlank { context.getString(R.string.untitled_parenthesized) }
        )
        view.setTextViewText(R.id.widget_item_excerpt, note.excerpt)
        // Null means Markleaf Green; it is written back rather than skipped
        // because the host re-applies rows onto recycled views (#469).
        view.setWidgetTextColor(R.id.widget_item_title, colors)
        view.setWidgetSecondaryTextColor(R.id.widget_item_excerpt, colors)

        val fillIn = Intent().apply {
            putExtra(QuickNoteWidget.EXTRA_NOTE_ID, note.id)
        }
        view.setOnClickFillInIntent(R.id.widget_item_root, fillIn)
        return view
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long =
        notes.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
