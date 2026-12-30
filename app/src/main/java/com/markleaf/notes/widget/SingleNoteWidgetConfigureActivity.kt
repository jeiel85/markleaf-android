package com.markleaf.notes.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.markleaf.notes.R
import com.markleaf.notes.data.local.AppDatabase
import com.markleaf.notes.data.onboarding.StarterNotesSeeder
import com.markleaf.notes.data.repository.LocalNoteRepository
import com.markleaf.notes.data.settings.AppSettingsRepository
import com.markleaf.notes.data.settings.ColorPalette
import com.markleaf.notes.data.settings.ThemeMode
import com.markleaf.notes.data.settings.storedSettingsOrNull
import com.markleaf.notes.domain.model.Note
import com.markleaf.notes.feature.lock.BiometricLockGate
import com.markleaf.notes.ui.theme.MarkleafTheme
import com.markleaf.notes.ui.theme.rememberBodyFontFamily
import com.markleaf.notes.util.followScreenshotProtection
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Placement screen for [SingleNoteWidget] (#351): choose the note the widget
 * shows and the size its text is drawn at.
 *
 * Reached when the widget is dropped on the home screen, and again from the
 * launcher's own reconfigure action on Android 12+, where the current choices
 * arrive preselected.
 *
 * The list comes from `observeNotes`, which filters `locked = 0` along with
 * trashed and archived notes — so the passcode-gated space is never offered to
 * something drawn on an unlocked home screen. [SingleNoteWidget] guards the
 * render path as well, for a note locked after it was chosen here.
 */
class SingleNoteWidgetConfigureActivity : FragmentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Backing out without choosing must leave no widget behind, so the
        // cancelled result stands until a note is actually picked.
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val database = AppDatabase.getInstance(applicationContext)
        val noteRepository = LocalNoteRepository(database)
        val settingsRepository = AppSettingsRepository(applicationContext)
        followScreenshotProtection(settingsRepository.settings)
        val initialTextSize = SingleNoteWidgetStore.textSize(applicationContext, appWidgetId)

        // The launcher can start this activity before MainActivity has ever
        // run, so first-run starter notes must be seeded here as well. The
        // observeNotes Flow below will emit again after the background insert,
        // replacing the temporary empty state with the real choices.
        lifecycleScope.launch(Dispatchers.IO) {
            StarterNotesSeeder.seedIfNeeded(applicationContext, database)
        }

        setContent {
            // Nothing is composed until the stored settings are known.
            val appSettings = storedSettingsOrNull(settingsRepository.settings) ?: return@setContent
            val systemDark = isSystemInDarkTheme()
            MarkleafTheme(
                darkTheme = when (appSettings.themeMode) {
                    ThemeMode.SYSTEM -> systemDark
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                },
                dynamicColor = appSettings.colorPalette == ColorPalette.MATERIAL_YOU,
                customTheme = appSettings.activeCustomTheme,
                bodyFontFamily = rememberBodyFontFamily(appSettings)
            ) {
                // The launcher starts this activity directly, so app lock has to
                // be honoured here as it is in MainActivity — otherwise placing a
                // widget is a way to read every note's title and excerpt, and to
                // publish one note's body to the home screen, without ever
                // passing the lock.
                BiometricLockGate(enabled = appSettings.biometricLockEnabled) {
                    val notes by remember { noteRepository.observeNotes() }
                        .collectAsState(initial = emptyList())
                    var textSize by rememberSaveable { mutableStateOf(initialTextSize) }
                    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(
                        rememberTopAppBarState()
                    )

                    Scaffold(
                        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(stringResource(R.string.single_note_widget_configure_title))
                                },
                                scrollBehavior = scrollBehavior
                            )
                        }
                    ) { padding ->
                        NotePicker(
                            notes = notes,
                            textSize = textSize,
                            onTextSize = { textSize = it },
                            onPick = { note -> complete(appWidgetId, note.id, textSize) },
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }

    /** Stores the choice, paints the widget with it, and hands the id back. */
    private fun complete(appWidgetId: Int, noteId: String, textSize: WidgetTextSize) {
        SingleNoteWidgetStore.save(applicationContext, appWidgetId, noteId, textSize)
        SingleNoteWidget.updateAppWidget(
            applicationContext,
            AppWidgetManager.getInstance(applicationContext),
            appWidgetId
        )
        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
        finish()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextSizeRow(
    selected: WidgetTextSize,
    onSelect: (WidgetTextSize) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(R.string.font_size_label),
            style = MaterialTheme.typography.titleSmall
        )
        // FlowRow rather than Row: six chips carrying labels like "Extra
        // grande" or "Vrlo velika" run past the right edge of a narrow phone,
        // and a chip that is off-screen in a fixed Row cannot be tapped at all.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetTextSize.entries.forEach { size ->
                FilterChip(
                    selected = size == selected,
                    onClick = { onSelect(size) },
                    label = { Text(stringResource(size.label)) }
                )
            }
        }
        Text(
            text = stringResource(R.string.single_note_widget_size_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * The size chips and the notes as one scrolling list.
 *
 * The chips are the list's first item rather than a fixed block above it:
 * picking a note is the only way to finish this screen, and at a large system
 * font in a short window six wrapped chips can take the whole height, which
 * would leave a fixed-header list with no room to show a note (#783).
 */
@Composable
internal fun NotePicker(
    notes: List<Note>,
    textSize: WidgetTextSize,
    onTextSize: (WidgetTextSize) -> Unit,
    onPick: (Note) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier.fillMaxSize().testTag(NOTE_PICKER_TAG)) {
        item(key = "text_size") {
            TextSizeRow(selected = textSize, onSelect = onTextSize)
            HorizontalDivider()
        }
        if (notes.isEmpty()) {
            item(key = "no_notes") {
                Text(
                    text = stringResource(R.string.no_notes_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                )
            }
        }
        items(notes, key = { it.id }) { note ->
            ListItem(
                headlineContent = {
                    Text(note.title.ifBlank { stringResource(R.string.untitled_parenthesized) })
                },
                supportingContent = {
                    if (note.excerpt.isNotBlank()) {
                        Text(note.excerpt, maxLines = 1)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(note) }
            )
        }
    }
}

internal const val NOTE_PICKER_TAG = "single_note_widget_picker"
