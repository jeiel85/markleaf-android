package com.markleaf.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.core.text.NoteTitleSource
import com.markleaf.notes.data.settings.AppSettings
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.ListDateField
import com.markleaf.notes.data.settings.NotesLayout
import com.markleaf.notes.data.settings.NewNoteShortcut
import com.markleaf.notes.data.settings.OpenNotesAt
import com.markleaf.notes.data.settings.TrashRetention
import com.markleaf.notes.ui.component.formatUpdatedTime
import com.markleaf.notes.util.HapticFeedback
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope

/**
 * The Notes page: the list, how notes open, and how new notes start.
 *
 * The title rule is changed through [onNoteTitleSourceChange] because the
 * retitle pass it starts is shared with the screen's resume effect (#262):
 * both read [retitleBusy], so it lives with the screen, not the page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NotesSettings(
    appSettings: AppSettings,
    settingsRepository: AppSettingsRepository,
    scope: CoroutineScope,
    db: AppDatabase,
    retitleBusy: Boolean,
    onNoteTitleSourceChange: (NoteTitleSource) -> Unit,
    anchors: SectionAnchors
) {
    val context = LocalContext.current
    SettingsGroupHeading(stringResource(R.string.settings_group_list), first = true)
    SettingsSwitchRow(
        title = stringResource(R.string.show_note_previews),
        titleModifier = anchors.item(SettingsItem.NOTE_PREVIEWS),
        description = stringResource(R.string.show_note_previews_description),
        checked = appSettings.notesShowPreview,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setNotesShowPreview(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.show_section_headings),
        titleModifier = anchors.item(SettingsItem.SECTION_HEADINGS),
        description = stringResource(R.string.show_section_headings_description),
        checked = appSettings.notesSectionHeadings,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setNotesSectionHeadings(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.group_notes_by_tag),
        titleModifier = anchors.item(SettingsItem.GROUP_BY_TAG),
        description = stringResource(R.string.group_notes_by_tag_description),
        checked = appSettings.notesGroupByTag,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setNotesGroupByTag(checked)
            }
        }
    )
    if (appSettings.notesGroupByTag) {
        Spacer(Modifier.height(12.dp))
        TagGroupsSetting(
            open = appSettings.tagGroupsOpen,
            order = appSettings.tagGroupOrder,
            db = db,
            onOpenChange = { open -> scope.launch { settingsRepository.setTagGroupsOpen(open) } },
            onOrderChange = { order -> scope.launch { settingsRepository.setTagGroupOrder(order) } }
        )
    }
    Spacer(Modifier.height(12.dp))
    ListDateSetting(appSettings, settingsRepository, scope, anchors.item(SettingsItem.LIST_DATE))
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.notes_layout),
        modifier = anchors.item(SettingsItem.NOTES_LAYOUT),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NotesLayout.entries.forEach { layout ->
            val selected = appSettings.notesLayout == layout
            if (selected) {
                Button(onClick = {}) {
                    Text(layout.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            settingsRepository.setNotesLayout(layout)
                        }
                    }
                ) {
                    Text(layout.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.notes_layout_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.note_title_source),
        modifier = anchors.item(SettingsItem.NOTE_TITLE_SOURCE),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    // Three choices no longer fit one row on a phone in every language.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteTitleSource.entries.forEach { source ->
            val selected = appSettings.noteTitleSource == source
            if (selected) {
                Button(onClick = {}, enabled = !retitleBusy) {
                    Text(source.localizedLabel())
                }
            } else {
                OutlinedButton(
                    enabled = !retitleBusy,
                    onClick = {
                        onNoteTitleSourceChange(source)
                    }
                ) {
                    Text(source.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.note_title_source_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.note_title_source_file_name_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    OpenListOnSetting(
        tag = appSettings.openListOnTag,
        db = db,
        onTagChange = { tag -> scope.launch { settingsRepository.setOpenListOnTag(tag) } },
        titleModifier = anchors.item(SettingsItem.OPEN_LIST_ON)
    )
    Spacer(Modifier.height(12.dp))
    SettingsGroupHeading(stringResource(R.string.settings_group_opening), first = false)
    SettingsSwitchRow(
        title = stringResource(R.string.reopen_last_note),
        titleModifier = anchors.item(SettingsItem.REOPEN_LAST_NOTE),
        description = stringResource(R.string.reopen_last_note_description),
        checked = appSettings.reopenLastNote,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setReopenLastNote(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.open_notes_in_preview),
        titleModifier = anchors.item(SettingsItem.OPEN_IN_PREVIEW),
        description = stringResource(R.string.open_notes_in_preview_description),
        checked = appSettings.openNotesInPreview,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setOpenNotesInPreview(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.double_tap_preview_to_edit),
        titleModifier = anchors.item(SettingsItem.DOUBLE_TAP_PREVIEW),
        description = stringResource(R.string.double_tap_preview_to_edit_description),
        checked = appSettings.doubleTapPreviewToEdit,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setDoubleTapPreviewToEdit(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.open_notes_at),
        modifier = anchors.item(SettingsItem.OPEN_NOTES_AT),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OpenNotesAt.entries.forEach { where ->
            val selected = appSettings.openNotesAt == where
            if (selected) {
                Button(onClick = {}) {
                    Text(where.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            settingsRepository.setOpenNotesAt(where)
                            // Switching away from "where I left off"
                            // orphans every recorded position — the
                            // setting no longer reads them, but the
                            // rows would sit there forever, and
                            // turning the setting back on later would
                            // restore stale positions for notes that
                            // moved in the meantime (#262).
                            if (where != OpenNotesAt.LAST_POSITION) {
                                withContext(Dispatchers.IO) {
                                    db.noteViewStateDao().clearAll()
                                }
                            }
                        }
                    }
                ) {
                    Text(where.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.open_notes_at_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    SettingsGroupHeading(stringResource(R.string.settings_group_new_notes), first = false)
    // #481: what the widget's +, the "New note" app shortcut
    // and Android's Notes shortcuts open. Wraps: "Today's note"
    // runs long in several languages.
    Text(
        text = stringResource(R.string.new_note_shortcut),
        modifier = anchors.item(SettingsItem.NEW_NOTE_SHORTCUT),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NewNoteShortcut.entries.forEach { target ->
            if (appSettings.newNoteShortcut == target) {
                Button(onClick = {}) {
                    Text(target.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch { settingsRepository.setNewNoteShortcut(target) }
                    }
                ) {
                    Text(target.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.new_note_shortcut_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.new_note_heading),
        titleModifier = anchors.item(SettingsItem.NEW_NOTE_HEADING),
        description = stringResource(R.string.new_note_heading_description),
        checked = appSettings.newNotesStartWithHeading,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setNewNotesStartWithHeading(checked)
            }
        }
    )
    Spacer(Modifier.height(12.dp))
    SettingsGroupHeading(stringResource(R.string.trash), first = false)
    // #566. Wraps: the day counts run long in Slovak and German.
    Text(
        text = stringResource(R.string.trash_retention),
        modifier = anchors.item(SettingsItem.TRASH_RETENTION),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TrashRetention.entries.forEach { retention ->
            if (appSettings.trashRetention == retention) {
                Button(onClick = {}) {
                    Text(retention.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        scope.launch { settingsRepository.setTrashRetention(retention) }
                    }
                ) {
                    Text(retention.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.trash_retention_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    SettingsGroupHeading(stringResource(R.string.settings_group_completed_tasks), first = false)
    CompletedTasksSettings(
        appSettings = appSettings,
        settingsRepository = settingsRepository,
        scope = scope,
        titleModifier = anchors.item(SettingsItem.AUTO_MOVE_COMPLETED_TASKS)
    )
}

/**
 * Settings → Notes → Completed tasks (#776): opt-in automatic grouping of
 * checked top-level tasks from Preview, with the five secondary options kept
 * hidden while the main switch is off.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletedTasksSettings(
    appSettings: AppSettings,
    settingsRepository: AppSettingsRepository,
    scope: CoroutineScope,
    titleModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val defaultHeading = stringResource(R.string.completed_section_default_name)

    SettingsSwitchRow(
        title = stringResource(R.string.auto_move_completed_tasks),
        titleModifier = titleModifier,
        description = stringResource(R.string.auto_move_completed_tasks_description),
        checked = appSettings.autoMoveCompletedTasks,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch {
                settingsRepository.setAutoMoveCompletedTasks(checked, defaultHeading)
            }
        }
    )

    if (!appSettings.autoMoveCompletedTasks) return

    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.completed_tasks_mode_label),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompletedTasksMode.entries.forEach { mode ->
            if (appSettings.completedTasksMode == mode) {
                Button(onClick = {}) {
                    Text(mode.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        HapticFeedback.light(context)
                        scope.launch { settingsRepository.setCompletedTasksMode(mode) }
                    }
                ) {
                    Text(mode.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.completed_tasks_mode_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.completed_tasks_grouping_label),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompletedTasksGrouping.entries.forEach { grouping ->
            if (appSettings.completedTasksGrouping == grouping) {
                Button(onClick = {}) {
                    Text(grouping.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        HapticFeedback.light(context)
                        scope.launch { settingsRepository.setCompletedTasksGrouping(grouping) }
                    }
                ) {
                    Text(grouping.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.completed_tasks_grouping_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.completed_tasks_heading_label),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    var headingDraft by rememberSaveable {
        mutableStateOf(appSettings.completedTasksHeading ?: defaultHeading)
    }
    LaunchedEffect(appSettings.completedTasksHeading) {
        val stored = appSettings.completedTasksHeading
        if (stored != null && stored != headingDraft.trim()) {
            headingDraft = stored
        }
    }
    OutlinedTextField(
        value = headingDraft,
        onValueChange = { typed ->
            headingDraft = typed
            scope.launch { settingsRepository.setCompletedTasksHeading(typed) }
        },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(defaultHeading) },
        singleLine = true
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.completed_tasks_heading_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.completed_tasks_insert_order_label),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompletedTasksInsertOrder.entries.forEach { order ->
            if (appSettings.completedTasksInsertOrder == order) {
                Button(onClick = {}) {
                    Text(order.localizedLabel())
                }
            } else {
                OutlinedButton(
                    onClick = {
                        HapticFeedback.light(context)
                        scope.launch { settingsRepository.setCompletedTasksInsertOrder(order) }
                    }
                ) {
                    Text(order.localizedLabel())
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.completed_tasks_insert_order_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = stringResource(R.string.collapse_completed_section),
        description = stringResource(R.string.collapse_completed_section_description),
        checked = appSettings.collapseCompletedSection,
        onCheckedChange = { checked ->
            HapticFeedback.light(context)
            scope.launch { settingsRepository.setCollapseCompletedSection(checked) }
        }
    )
}

/**
 * Settings → Notes → Date in the list (#631): which date each row shows, and
 * how it is written — the short relative form by default, or any Date format
 * style, the custom pattern included, previewed as it would read now.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListDateSetting(
    appSettings: AppSettings,
    settingsRepository: AppSettingsRepository,
    scope: CoroutineScope,
    titleModifier: Modifier
) {
    val context = LocalContext.current
    DateFormatSetting(
        style = appSettings.listDateStyle,
        pattern = appSettings.listDatePattern,
        titleModifier = titleModifier,
        onStyleChange = { style ->
            HapticFeedback.light(context)
            scope.launch { settingsRepository.setListDateStyle(style) }
        },
        onPatternChange = { pattern ->
            scope.launch { settingsRepository.setListDatePattern(pattern) }
        },
        label = stringResource(R.string.list_date_label),
        description = stringResource(R.string.list_date_description),
        relativeExample = { now ->
            formatUpdatedTime(context, now.atZone(ZoneId.systemDefault()).toInstant())
        }
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ListDateField.entries.forEach { field ->
            val label = stringResource(
                when (field) {
                    ListDateField.UPDATED -> R.string.list_date_field_updated
                    ListDateField.CREATED -> R.string.list_date_field_created
                }
            )
            if (field == appSettings.listDateField) {
                Button(onClick = {}) { Text(label) }
            } else {
                OutlinedButton(onClick = {
                    HapticFeedback.light(context)
                    scope.launch { settingsRepository.setListDateField(field) }
                }) { Text(label) }
            }
        }
    }
}
