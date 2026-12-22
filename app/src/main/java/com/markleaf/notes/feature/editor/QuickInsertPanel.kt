package com.markleaf.notes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.font.SystemFaces

internal data class QuickInsertDisplayItem(
    val command: QuickInsertCommand,
    val label: String,
    val syntax: String
)

@Composable
internal fun quickInsertDisplayItems(
    // What Today's date would insert in the user's Date format (#617).
    dateExample: String = "yyyy-MM-dd"
): List<QuickInsertDisplayItem> = listOf(
    QuickInsertCommand.HEADING_1 to R.string.quick_insert_heading_1,
    QuickInsertCommand.HEADING_2 to R.string.quick_insert_heading_2,
    QuickInsertCommand.HEADING_3 to R.string.quick_insert_heading_3,
    QuickInsertCommand.BULLET_LIST to R.string.quick_insert_bullet_list,
    QuickInsertCommand.NUMBERED_LIST to R.string.quick_insert_numbered_list,
    QuickInsertCommand.CHECKLIST to R.string.quick_insert_checklist,
    QuickInsertCommand.QUOTE to R.string.quick_insert_quote,
    QuickInsertCommand.CODE_BLOCK to R.string.quick_insert_code_block,
    QuickInsertCommand.DIVIDER to R.string.quick_insert_divider,
    QuickInsertCommand.TABLE to R.string.quick_insert_table,
    QuickInsertCommand.CALLOUT to R.string.quick_insert_callout,
    QuickInsertCommand.WIKILINK to R.string.quick_insert_wikilink,
    QuickInsertCommand.IMAGE to R.string.quick_insert_image,
    QuickInsertCommand.FILE to R.string.attach_file,
    QuickInsertCommand.RECORD to R.string.record_audio,
    QuickInsertCommand.DATE to R.string.quick_insert_date,
    QuickInsertCommand.PICK_DATE to R.string.quick_insert_pick_date
).map { (command, label) ->
    QuickInsertDisplayItem(command, stringResource(label), quickInsertSyntax(command, dateExample))
}

/**
 * The short Markdown form drawn beside [command] in the menu. The formatting
 * panel draws the same one beside the row each command names (#667), which
 * `EditorFormattingParityTest` holds it to.
 */
internal fun quickInsertSyntax(command: QuickInsertCommand, dateExample: String): String = when (command) {
    QuickInsertCommand.HEADING_1 -> "#"
    QuickInsertCommand.HEADING_2 -> "##"
    QuickInsertCommand.HEADING_3 -> "###"
    QuickInsertCommand.BULLET_LIST -> "-"
    QuickInsertCommand.NUMBERED_LIST -> "1."
    QuickInsertCommand.CHECKLIST -> "- [ ]"
    QuickInsertCommand.QUOTE -> ">"
    QuickInsertCommand.CODE_BLOCK -> "```"
    QuickInsertCommand.DIVIDER -> "---"
    QuickInsertCommand.TABLE -> "| |"
    QuickInsertCommand.CALLOUT -> "> [!NOTE]"
    QuickInsertCommand.WIKILINK -> "[[ ]]"
    QuickInsertCommand.IMAGE -> "![]()"
    QuickInsertCommand.FILE -> "[]()"
    QuickInsertCommand.RECORD -> "🎙"
    QuickInsertCommand.DATE -> dateExample
    QuickInsertCommand.PICK_DATE -> "…"
}

@Composable
internal fun QuickInsertPanel(
    items: List<QuickInsertDisplayItem>,
    selectedIndex: Int,
    onPick: (QuickInsertCommand) -> Unit,
    // Closes the panel for this `/` without inserting anything (#669); the
    // typed text stays as it is.
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.quick_insert_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                itemsIndexed(items, key = { _, item -> item.command }) { index, item ->
                    QuickInsertRow(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onPick(item.command) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickInsertRow(
    item: QuickInsertDisplayItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { this.selected = selected }
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = iconFor(item.command),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(
                text = item.syntax,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = SystemFaces.monospace),
                color = contentColor
            )
        }
    }
}

private fun iconFor(command: QuickInsertCommand): ImageVector = when (command) {
    QuickInsertCommand.HEADING_1,
    QuickInsertCommand.HEADING_2,
    QuickInsertCommand.HEADING_3 -> Icons.Default.Title
    QuickInsertCommand.BULLET_LIST -> Icons.AutoMirrored.Filled.FormatListBulleted
    QuickInsertCommand.NUMBERED_LIST -> Icons.Default.FormatListNumbered
    QuickInsertCommand.CHECKLIST -> Icons.Default.CheckBox
    QuickInsertCommand.QUOTE -> Icons.Default.FormatQuote
    QuickInsertCommand.CODE_BLOCK -> Icons.Default.DataObject
    QuickInsertCommand.DIVIDER -> Icons.Default.HorizontalRule
    QuickInsertCommand.TABLE -> Icons.Default.TableChart
    QuickInsertCommand.CALLOUT -> Icons.Default.Info
    QuickInsertCommand.WIKILINK -> Icons.Default.Link
    QuickInsertCommand.IMAGE -> Icons.Default.Image
    QuickInsertCommand.FILE -> Icons.Default.AttachFile
    QuickInsertCommand.RECORD -> Icons.Default.Mic
    QuickInsertCommand.DATE -> Icons.Default.CalendarMonth
    QuickInsertCommand.PICK_DATE -> Icons.Default.EditCalendar
}
