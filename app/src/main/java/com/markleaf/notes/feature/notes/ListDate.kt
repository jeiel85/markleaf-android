package com.markleaf.notes.feature.notes

import android.content.Context
import android.text.format.DateFormat
import com.markleaf.notes.data.settings.DateInsertStyle
import com.markleaf.notes.data.settings.ListDateField
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.editor.formatInsertedDate
import com.markleaf.notes.ui.component.formatUpdatedTime
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The date under a row of the notes list (#631): the date [field] names, in
 * [style] — the short "Today 14:05" / "3 days ago" form when it is null,
 * which is what the list always showed, or one of the Date format styles
 * `/date` uses, so the same choices and the same custom pattern carry over.
 */
internal fun formatListDate(
    context: Context,
    note: Note,
    field: ListDateField,
    style: DateInsertStyle?,
    pattern: String,
    zone: ZoneId = ZoneId.systemDefault()
): String {
    val instant = if (field == ListDateField.CREATED) note.createdAt else note.updatedAt
    if (style == null) return formatUpdatedTime(context, instant, zone)
    return formatInsertedDate(
        LocalDateTime.ofInstant(instant, zone),
        style,
        pattern,
        context.resources.configuration.locales[0],
        DateFormat.is24HourFormat(context)
    )
}
