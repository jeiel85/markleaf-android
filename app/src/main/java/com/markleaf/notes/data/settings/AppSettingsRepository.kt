package com.markleaf.notes.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.security.PasscodeBackoff
import com.markleaf.notes.core.security.PasscodeHasher
import com.markleaf.notes.core.text.NoteColors
import com.markleaf.notes.core.text.NoteTitleSource
import java.util.UUID
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.markleafSettingsDataStore by preferencesDataStore(name = "markleaf_settings")

/** Outcome of an unlock attempt against the "Locked notes" passcode (#156). */
sealed interface LockPasscodeAttempt {
    data object Success : LockPasscodeAttempt

    /** Wrong passcode. [retryAtMillis] is 0 while attempts are still free. */
    data class Wrong(val retryAtMillis: Long) : LockPasscodeAttempt

    /** Refused without checking — a backoff from earlier failures is still running. */
    data class LockedOut(val retryAtMillis: Long) : LockPasscodeAttempt
}

class AppSettingsRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    /** Production entry point — the process-wide DataStore singleton. The
     *  internal constructor exists so tests can hand in their own instance,
     *  which is what makes [attemptLockPasscode] testable at all: the
     *  `preferencesDataStore` delegate caches one instance per JVM, so
     *  Robolectric-per-method data dirs can never work with it (#158). */
    constructor(context: Context) : this(context.markleafSettingsDataStore)

    val settings: Flow<AppSettings> = dataStore.data.map { preferences -> read(preferences) }

    /** The settings a set of stored preferences means. A value of the wrong type throws. */
    private fun read(preferences: Preferences): AppSettings =
        AppSettings(
            markdownSyntaxVisibility = preferences[MARKDOWN_SYNTAX_VISIBILITY]
                ?.let { value -> enumValueOrDefault(value, MarkdownSyntaxVisibility.SHOW) }
                ?: MarkdownSyntaxVisibility.SHOW,
            faintMarkdownMarkers = preferences[FAINT_MARKDOWN_MARKERS] ?: false,
            lineWidth = preferences[LINE_WIDTH]
                ?.let { value -> enumValueOrDefault(value, EditorLineWidth.COMFORTABLE) }
                ?: EditorLineWidth.COMFORTABLE,
            editorFont = preferences[EDITOR_FONT]
                ?.let { value -> enumValueOrDefault(value, EditorFont.SANS) }
                ?: EditorFont.SANS,
            customFontFile = preferences[CUSTOM_FONT_FILE],
            customFontName = preferences[CUSTOM_FONT_NAME],
            screenshotProtection = preferences[SCREENSHOT_PROTECTION] ?: false,
            syncFolderUri = preferences[SYNC_FOLDER_URI],
            syncLastSyncedAt = preferences[SYNC_LAST_SYNCED_AT],
            syncFileExtension = preferences[SYNC_FILE_EXTENSION]
                ?.let { value -> enumValueOrDefault(value, SyncFileExtension.MD) }
                ?: SyncFileExtension.MD,
            colorPalette = preferences[COLOR_PALETTE]
                ?.let { value -> enumValueOrDefault(value, ColorPalette.MARKLEAF_GREEN) }
                ?: ColorPalette.MARKLEAF_GREEN,
            customTheme = CustomThemeCodec.decode(preferences[CUSTOM_THEME]),
            themeMode = preferences[THEME_MODE]
                ?.let { value -> enumValueOrDefault(value, ThemeMode.SYSTEM) }
                ?: ThemeMode.SYSTEM,
            widgetOpacity = preferences[WIDGET_OPACITY]
                ?.let { value -> enumValueOrDefault(value, WidgetOpacity.OPAQUE) }
                ?: WidgetOpacity.OPAQUE,
            widgetCustomColor = preferences[WIDGET_CUSTOM_COLOR],
            defaultNoteColor = NoteColors.normalize(preferences[DEFAULT_NOTE_COLOR]),
            editorFontSize = preferences[EDITOR_FONT_SIZE]
                ?.let { value -> enumValueOrDefault(value, EditorFontSize.MEDIUM) }
                ?: EditorFontSize.MEDIUM,
            editorLineSpacing = preferences[EDITOR_LINE_SPACING]
                ?.let { value -> enumValueOrDefault(value, EditorLineSpacing.NORMAL) }
                ?: EditorLineSpacing.NORMAL,
            onboardingCompleted = preferences[ONBOARDING_COMPLETED] ?: false,
            biometricLockEnabled = preferences[BIOMETRIC_LOCK_ENABLED] ?: false,
            lockPasscodeSet = !preferences[LOCK_PASSCODE_HASH].isNullOrBlank(),
            lockPasscodeKind = preferences[LOCK_PASSCODE_KIND]
                ?.let { value -> enumValueOrDefault(value, LockPasscodeKind.PASSWORD) }
                ?: LockPasscodeKind.PASSWORD,
            notesShowPreview = preferences[NOTES_SHOW_PREVIEW] ?: true,
            notesSectionHeadings = preferences[NOTES_SECTION_HEADINGS] ?: true,
            notesGroupByTag = preferences[NOTES_GROUP_BY_TAG] ?: false,
            tagGroupOrder = preferences[TAG_GROUP_ORDER]
                ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()
                .orEmpty(),
            tagGroupsOpen = preferences[TAG_GROUPS_OPEN]?.takeIf { it.isNotBlank() } ?: "untagged",
            showFormattingButton = preferences[SHOW_FORMATTING_BUTTON] ?: true,
            showMoveLineButtons = preferences[SHOW_MOVE_LINE_BUTTONS] ?: false,
            showPreviewButtonInRow = preferences[SHOW_PREVIEW_BUTTON_IN_ROW] ?: false,
            rowFormattingActions = preferences[ROW_FORMATTING_ACTIONS]
                ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()
                .orEmpty(),
            formattingHints = preferences[FORMATTING_HINTS] ?: false,
            doubleTapPreviewToEdit = preferences[DOUBLE_TAP_PREVIEW_TO_EDIT] ?: false,
            snippetButtons = SnippetButtonsCodec.decode(preferences[SNIPPET_BUTTONS]),
            snippetButtonsUnreadable = SnippetButtonsCodec.isUnreadable(preferences[SNIPPET_BUTTONS]),
            reopenLastNote = preferences[REOPEN_LAST_NOTE] ?: false,
            recentNotesInShortcuts = preferences[RECENT_NOTES_IN_SHORTCUTS] ?: false,
            notesSortMode = preferences[NOTES_SORT_MODE]
                ?.let { value -> enumValueOrDefault(value, NotesSortMode.UPDATED_DESC) }
                ?: NotesSortMode.UPDATED_DESC,
            archiveSortMode = preferences[ARCHIVE_SORT_MODE]
                ?.let { value -> enumValueOrDefault(value, NotesSortMode.UPDATED_DESC) }
                ?: NotesSortMode.UPDATED_DESC,
            notesLayout = preferences[NOTES_LAYOUT]
                ?.let { value -> enumValueOrDefault(value, NotesLayout.LIST) }
                ?: NotesLayout.LIST,
            noteTitleSource = preferences[NOTE_TITLE_SOURCE]
                ?.let { value -> enumValueOrDefault(value, NoteTitleSource.FIRST_HEADING) }
                ?: NoteTitleSource.FIRST_HEADING,
            newNotesStartWithHeading = preferences[NEW_NOTES_START_WITH_HEADING] ?: false,
            trashRetention = preferences[TRASH_RETENTION]
                ?.let { value -> enumValueOrDefault(value, TrashRetention.NEVER) }
                ?: TrashRetention.NEVER,
            indentParagraphs = preferences[INDENT_PARAGRAPHS] ?: false,
            strikeCheckedItems = preferences[STRIKE_CHECKED_ITEMS] ?: false,
            moveCheckedItemsToBottom = preferences[MOVE_CHECKED_ITEMS_TO_BOTTOM] ?: false,
            syncParentTasks = preferences[SYNC_PARENT_TASKS] ?: false,
            autoMoveCompletedTasks = preferences[AUTO_MOVE_COMPLETED_TASKS] ?: false,
            completedTasksMode = preferences[COMPLETED_TASKS_MODE]
                ?.let { value -> enumValueOrDefault(value, CompletedTasksMode.PREVIEW_ONLY) }
                ?: CompletedTasksMode.PREVIEW_ONLY,
            completedTasksGrouping = preferences[COMPLETED_TASKS_GROUPING]
                ?.let { value -> enumValueOrDefault(value, CompletedTasksGrouping.PER_HEADING) }
                ?: CompletedTasksGrouping.PER_HEADING,
            completedTasksHeading = preferences[COMPLETED_TASKS_HEADING]?.takeIf { it.isNotBlank() },
            completedTasksInsertOrder = preferences[COMPLETED_TASKS_INSERT_ORDER]
                ?.let { value -> enumValueOrDefault(value, CompletedTasksInsertOrder.END) }
                ?: CompletedTasksInsertOrder.END,
            collapseCompletedSection = preferences[COLLAPSE_COMPLETED_SECTION] ?: true,
            dateInsertStyle = DateInsertStyle.fromStored(preferences[DATE_INSERT_STYLE]),
            dateInsertPattern = preferences[DATE_INSERT_PATTERN] ?: "",
            listDateField = ListDateField.fromStored(preferences[LIST_DATE_FIELD]),
            listDateStyle = preferences[LIST_DATE_STYLE]?.let { stored ->
                DateInsertStyle.entries.firstOrNull { it.name == stored }
            },
            listDatePattern = preferences[LIST_DATE_PATTERN] ?: "",
            retitlePending = preferences[RETITLE_PENDING] ?: false,
            searchTitlesOnly = preferences[SEARCH_TITLES_ONLY] ?: false,
            lastOpenedNoteId = preferences[LAST_OPENED_NOTE_ID],
            openListOnTag = preferences[OPEN_LIST_ON_TAG]?.takeIf { it.isNotBlank() },
            openNotesInPreview = preferences[OPEN_NOTES_IN_PREVIEW] ?: false,
            openNotesAt = preferences[OPEN_NOTES_AT]
                ?.let { value -> enumValueOrDefault(value, OpenNotesAt.TOP) }
                ?: OpenNotesAt.TOP,
            newNoteShortcut = preferences[NEW_NOTE_SHORTCUT]
                ?.let { value -> enumValueOrDefault(value, NewNoteShortcut.NEW_NOTE) }
                ?: NewNoteShortcut.NEW_NOTE,
            syncMetadataMode = preferences[SYNC_METADATA_MODE]
                ?.let { value -> enumValueOrDefault(value, SyncMetadataMode.FRONTMATTER) }
                ?: SyncMetadataMode.FRONTMATTER,
            sidecarMigrationPending = preferences[SIDECAR_MIGRATION_PENDING] ?: false,
            syncKeepFileNames = preferences[SYNC_KEEP_FILE_NAMES] ?: false,
            syncDeviceId = preferences[SYNC_DEVICE_ID]
        )

    suspend fun setOnboardingCompleted(completed: Boolean) {
        persist { preferences ->
            preferences[ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        persist { preferences ->
            preferences[BIOMETRIC_LOCK_ENABLED] = enabled
        }
    }

    /**
     * Set (or replace) the "Locked notes" passcode (#155). A fresh salt is drawn
     * per call and the PBKDF2 digest — never the passcode — is persisted. Hashing
     * runs off the main thread. [kind] only says how the passcode is entered: a
     * pattern arrives here already encoded by `LockPattern.encode` (#643).
     */
    suspend fun setLockPasscode(passcode: String, kind: LockPasscodeKind = LockPasscodeKind.PASSWORD) {
        val salt = PasscodeHasher.newSaltBase64()
        val hash = withContext(Dispatchers.Default) { PasscodeHasher.hash(passcode, salt) }
        persist { preferences ->
            preferences[LOCK_PASSCODE_SALT] = salt
            preferences[LOCK_PASSCODE_HASH] = hash
            if (kind == LockPasscodeKind.PASSWORD) {
                preferences.remove(LOCK_PASSCODE_KIND)
            } else {
                preferences[LOCK_PASSCODE_KIND] = kind.name
            }
            // A new passcode starts a clean streak; the owner just proved intent.
            preferences.remove(LOCK_FAILED_ATTEMPTS)
            preferences.remove(LOCK_RETRY_AT)
        }
    }

    /** Remove the Locked-notes passcode. Callers should also unlock any locked
     *  notes so they aren't stranded behind a gate with no key. */
    suspend fun clearLockPasscode() {
        persist { preferences ->
            preferences.remove(LOCK_PASSCODE_HASH)
            preferences.remove(LOCK_PASSCODE_SALT)
            preferences.remove(LOCK_PASSCODE_KIND)
            preferences.remove(LOCK_FAILED_ATTEMPTS)
            preferences.remove(LOCK_RETRY_AT)
        }
    }

    /** True iff [passcode] matches the stored digest. False when no passcode is
     *  set. Hashing runs off the main thread. */
    suspend fun verifyLockPasscode(passcode: String): Boolean {
        val preferences = dataStore.data.first()
        val salt = preferences[LOCK_PASSCODE_SALT] ?: return false
        val hash = preferences[LOCK_PASSCODE_HASH] ?: return false
        return withContext(Dispatchers.Default) {
            PasscodeHasher.verify(passcode, salt, hash)
        }
    }

    /**
     * Wall-clock instant before which unlock attempts are refused, or 0 when no
     * backoff is active. Read on gate entry so a persisted lockout survives an
     * app restart (#156).
     */
    suspend fun lockPasscodeRetryAtMillis(): Long =
        dataStore.data.first()[LOCK_RETRY_AT] ?: 0L

    /**
     * Verify [passcode], applying and maintaining the [PasscodeBackoff] policy.
     * This is the only unlock entry point, so the lockout cannot be bypassed by
     * calling [verifyLockPasscode] directly from a new caller.
     */
    suspend fun attemptLockPasscode(
        passcode: String,
        now: Long = System.currentTimeMillis()
    ): LockPasscodeAttempt {
        val preferences = dataStore.data.first()
        val retryAt = preferences[LOCK_RETRY_AT] ?: 0L
        if (PasscodeBackoff.isLockedOut(retryAt, now)) return LockPasscodeAttempt.LockedOut(retryAt)

        if (verifyLockPasscode(passcode)) {
            resetLockPasscodeBackoff()
            return LockPasscodeAttempt.Success
        }

        val previousFailures = preferences[LOCK_FAILED_ATTEMPTS] ?: 0
        val nextRetryAt = PasscodeBackoff.retryAtAfterFailure(previousFailures, now)
        persist { edited ->
            edited[LOCK_FAILED_ATTEMPTS] = previousFailures + 1
            if (nextRetryAt > 0L) edited[LOCK_RETRY_AT] = nextRetryAt else edited.remove(LOCK_RETRY_AT)
        }
        return LockPasscodeAttempt.Wrong(nextRetryAt)
    }

    /** Clear the failure streak — on success, and whenever the passcode changes. */
    suspend fun resetLockPasscodeBackoff() {
        persist { preferences ->
            preferences.remove(LOCK_FAILED_ATTEMPTS)
            preferences.remove(LOCK_RETRY_AT)
        }
    }

    suspend fun setColorPalette(palette: ColorPalette) {
        persist { preferences ->
            preferences[COLOR_PALETTE] = palette.name
        }
    }

    /**
     * Stores an imported theme and switches the app to it in the same write:
     * importing a file is the reader asking for those colours (#679). One
     * theme at a time — a new import replaces the old.
     */
    suspend fun setCustomTheme(theme: CustomTheme) {
        persist { preferences ->
            preferences[CUSTOM_THEME] = CustomThemeCodec.encode(theme)
            preferences[COLOR_PALETTE] = ColorPalette.CUSTOM.name
        }
    }

    /** Forgets the imported theme; if it was in use, the app goes back to Markleaf green. */
    suspend fun removeCustomTheme() {
        persist { preferences ->
            preferences.remove(CUSTOM_THEME)
            if (preferences[COLOR_PALETTE] == ColorPalette.CUSTOM.name) {
                preferences[COLOR_PALETTE] = ColorPalette.MARKLEAF_GREEN.name
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        persist { preferences ->
            preferences[THEME_MODE] = mode.name
        }
    }

    suspend fun setWidgetOpacity(opacity: WidgetOpacity) {
        persist { preferences ->
            preferences[WIDGET_OPACITY] = opacity.name
        }
    }

    /** Null clears the custom colour, putting the widgets back on the palette. */
    suspend fun setWidgetCustomColor(color: Int?) {
        persist { preferences ->
            if (color == null) {
                preferences.remove(WIDGET_CUSTOM_COLOR)
            } else {
                preferences[WIDGET_CUSTOM_COLOR] = color
            }
        }
    }

    /** Null takes the default note colour away, putting notes without their
     *  own colour back on the theme (#699). */
    suspend fun setDefaultNoteColor(color: String?) {
        val normalized = NoteColors.normalize(color)
        persist { preferences ->
            if (normalized == null) {
                preferences.remove(DEFAULT_NOTE_COLOR)
            } else {
                preferences[DEFAULT_NOTE_COLOR] = normalized
            }
        }
    }

    suspend fun setEditorFontSize(size: EditorFontSize) {
        persist { preferences ->
            preferences[EDITOR_FONT_SIZE] = size.name
        }
    }

    suspend fun setEditorLineSpacing(spacing: EditorLineSpacing) {
        persist { preferences ->
            preferences[EDITOR_LINE_SPACING] = spacing.name
        }
    }

    suspend fun setMarkdownSyntaxVisibility(visibility: MarkdownSyntaxVisibility) {
        persist { preferences ->
            preferences[MARKDOWN_SYNTAX_VISIBILITY] = visibility.name
        }
    }

    suspend fun setFaintMarkdownMarkers(enabled: Boolean) {
        persist { preferences ->
            preferences[FAINT_MARKDOWN_MARKERS] = enabled
        }
    }

    suspend fun setLineWidth(lineWidth: EditorLineWidth) {
        persist { preferences ->
            preferences[LINE_WIDTH] = lineWidth.name
        }
    }

    suspend fun setEditorFont(font: EditorFont) {
        persist { preferences ->
            preferences[EDITOR_FONT] = font.name
        }
    }

    /**
     * Records a newly imported font file and, with [select], switches the
     * writing surface to it in the same write, so the theme never sees
     * [EditorFont.CUSTOM] pointing at the previous file (#510). Without
     * [select] the file is only recorded: a built-in font the reader chose
     * while the import was still running stays chosen (#513 review).
     */
    suspend fun setCustomFont(fileName: String, displayName: String, select: Boolean = true) {
        persist { preferences ->
            preferences[CUSTOM_FONT_FILE] = fileName
            preferences[CUSTOM_FONT_NAME] = displayName
            if (select) preferences[EDITOR_FONT] = EditorFont.CUSTOM.name
        }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        persist { preferences ->
            preferences[SCREENSHOT_PROTECTION] = enabled
        }
    }

    suspend fun setSyncFolderUri(uri: String?) {
        persist { preferences ->
            if (uri.isNullOrBlank()) {
                preferences.remove(SYNC_FOLDER_URI)
                preferences.remove(SYNC_LAST_SYNCED_AT)
            } else {
                preferences[SYNC_FOLDER_URI] = uri
            }
        }
    }

    suspend fun setSyncLastSyncedAt(epochMillis: Long) {
        persist { preferences ->
            preferences[SYNC_LAST_SYNCED_AT] = epochMillis
        }
    }

    suspend fun setSyncFileExtension(extension: SyncFileExtension) {
        persist { preferences ->
            preferences[SYNC_FILE_EXTENSION] = extension.name
        }
    }

    suspend fun setNotesShowPreview(show: Boolean) {
        persist { preferences ->
            preferences[NOTES_SHOW_PREVIEW] = show
        }
    }

    suspend fun setNotesSectionHeadings(show: Boolean) {
        persist { preferences ->
            preferences[NOTES_SECTION_HEADINGS] = show
        }
    }

    suspend fun setNotesGroupByTag(enabled: Boolean) {
        persist { preferences ->
            preferences[NOTES_GROUP_BY_TAG] = enabled
        }
    }

    /** Tag names can't hold a comma (see TagParser), so a comma joins them. */
    suspend fun setTagGroupOrder(tags: List<String>) {
        persist { preferences ->
            val names = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
            if (names.isEmpty()) {
                preferences.remove(TAG_GROUP_ORDER)
            } else {
                preferences[TAG_GROUP_ORDER] = names.joinToString(",")
            }
        }
    }

    suspend fun setTagGroupsOpen(open: String) {
        persist { preferences ->
            preferences[TAG_GROUPS_OPEN] = open
        }
    }

    suspend fun setShowFormattingButton(show: Boolean) {
        persist { preferences ->
            preferences[SHOW_FORMATTING_BUTTON] = show
        }
    }

    suspend fun setShowMoveLineButtons(show: Boolean) {
        persist { preferences ->
            preferences[SHOW_MOVE_LINE_BUTTONS] = show
        }
    }

    /** Replaces the whole list; an empty one removes the key, back to the default (#624). */
    suspend fun setRowFormattingActions(actions: List<String>) {
        persist { preferences ->
            val names = actions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (names.isEmpty()) {
                preferences.remove(ROW_FORMATTING_ACTIONS)
            } else {
                preferences[ROW_FORMATTING_ACTIONS] = names.joinToString(",")
            }
        }
    }

    suspend fun setFormattingHints(enabled: Boolean) {
        persist { preferences ->
            preferences[FORMATTING_HINTS] = enabled
        }
    }

    suspend fun setDoubleTapPreviewToEdit(enabled: Boolean) {
        persist { preferences ->
            preferences[DOUBLE_TAP_PREVIEW_TO_EDIT] = enabled
        }
    }

    suspend fun setShowPreviewButtonInRow(show: Boolean) {
        persist { preferences ->
            preferences[SHOW_PREVIEW_BUTTON_IN_ROW] = show
        }
    }

    /** Replaces the whole list; an empty one removes the key, back to the default (#436). */
    suspend fun setSnippetButtons(buttons: List<SnippetButton>) {
        persist { preferences ->
            if (buttons.isEmpty()) {
                preferences.remove(SNIPPET_BUTTONS)
            } else {
                preferences[SNIPPET_BUTTONS] = SnippetButtonsCodec.encode(buttons.take(SnippetButton.MAX_COUNT))
            }
        }
    }

    suspend fun setReopenLastNote(enabled: Boolean) {
        persist { preferences ->
            preferences[REOPEN_LAST_NOTE] = enabled
        }
    }

    suspend fun setRecentNotesInShortcuts(enabled: Boolean) {
        persist { preferences ->
            preferences[RECENT_NOTES_IN_SHORTCUTS] = enabled
        }
    }

    suspend fun setNotesSortMode(mode: NotesSortMode) {
        persist { preferences ->
            preferences[NOTES_SORT_MODE] = mode.name
        }
    }

    suspend fun setArchiveSortMode(mode: NotesSortMode) {
        persist { preferences ->
            preferences[ARCHIVE_SORT_MODE] = mode.name
        }
    }

    suspend fun setNotesLayout(layout: NotesLayout) {
        persist { preferences ->
            preferences[NOTES_LAYOUT] = layout.name
        }
    }

    /**
     * Change which line becomes a note's title, and mark the retitle pass it
     * needs as in flight — in one write (#280, #262).
     *
     * Only preferences are written here; stored titles are recomputed by the
     * caller, because the notes database is not this repository's to touch.
     * The two keys go into a single edit on purpose: written separately, a
     * process death between them leaves the new rule selected with the pending
     * flag still false, so nothing resumes the pass and the list keeps titles
     * from two rules. That is precisely the window the flag exists to close,
     * and DataStore's `edit` is what makes the pair land or not land together.
     */
    suspend fun beginRetitle(source: NoteTitleSource) {
        persist { preferences ->
            preferences[NOTE_TITLE_SOURCE] = source.name
            preferences[RETITLE_PENDING] = true
        }
    }

    /** Marks whether a retitle pass is in flight, so a process death mid-pass
     *  can be resumed instead of leaving titles from two rules (#262). */
    suspend fun setRetitlePending(pending: Boolean) {
        persist { preferences ->
            preferences[RETITLE_PENDING] = pending
        }
    }

    suspend fun setNewNotesStartWithHeading(enabled: Boolean) {
        persist { preferences ->
            preferences[NEW_NOTES_START_WITH_HEADING] = enabled
        }
    }

    suspend fun setTrashRetention(retention: TrashRetention) {
        persist { preferences ->
            preferences[TRASH_RETENTION] = retention.name
        }
    }

    suspend fun setIndentParagraphs(enabled: Boolean) {
        persist { preferences ->
            preferences[INDENT_PARAGRAPHS] = enabled
        }
    }

    suspend fun setStrikeCheckedItems(enabled: Boolean) {
        persist { preferences ->
            preferences[STRIKE_CHECKED_ITEMS] = enabled
        }
    }

    suspend fun setMoveCheckedItemsToBottom(enabled: Boolean) {
        persist { preferences ->
            preferences[MOVE_CHECKED_ITEMS_TO_BOTTOM] = enabled
        }
    }

    suspend fun setSyncParentTasks(enabled: Boolean) {
        persist { preferences ->
            preferences[SYNC_PARENT_TASKS] = enabled
        }
    }

    /**
     * Enables or disables automatic grouping of completed tasks. When enabling
     * for the first time (no heading saved yet), [defaultHeading] is persisted
     * in the same edit so a later app-language change cannot split notes across
     * differently named sections.
     */
    suspend fun setAutoMoveCompletedTasks(enabled: Boolean, defaultHeading: String? = null) {
        val trimmedDefault = defaultHeading?.trim()?.takeIf { it.isNotEmpty() }
        persist { preferences ->
            preferences[AUTO_MOVE_COMPLETED_TASKS] = enabled
            if (enabled && preferences[COMPLETED_TASKS_HEADING].isNullOrBlank() && trimmedDefault != null) {
                preferences[COMPLETED_TASKS_HEADING] = trimmedDefault
            }
        }
    }

    suspend fun setCompletedTasksMode(mode: CompletedTasksMode) {
        persist { preferences ->
            preferences[COMPLETED_TASKS_MODE] = mode.name
        }
    }

    suspend fun setCompletedTasksGrouping(grouping: CompletedTasksGrouping) {
        persist { preferences ->
            preferences[COMPLETED_TASKS_GROUPING] = grouping.name
        }
    }

    suspend fun setCompletedTasksHeading(heading: String?) {
        val trimmed = heading?.trim()?.takeIf { it.isNotEmpty() }
        persist { preferences ->
            if (trimmed == null) {
                preferences.remove(COMPLETED_TASKS_HEADING)
            } else {
                preferences[COMPLETED_TASKS_HEADING] = trimmed
            }
        }
    }

    suspend fun setCompletedTasksInsertOrder(order: CompletedTasksInsertOrder) {
        persist { preferences ->
            preferences[COMPLETED_TASKS_INSERT_ORDER] = order.name
        }
    }

    suspend fun setCollapseCompletedSection(collapse: Boolean) {
        persist { preferences ->
            preferences[COLLAPSE_COMPLETED_SECTION] = collapse
        }
    }

    suspend fun setDateInsertStyle(style: DateInsertStyle) {
        persist { preferences ->
            preferences[DATE_INSERT_STYLE] = style.name
        }
    }

    suspend fun setDateInsertPattern(pattern: String) {
        persist { preferences ->
            preferences[DATE_INSERT_PATTERN] = pattern
        }
    }

    suspend fun setListDateField(field: ListDateField) {
        persist { preferences ->
            preferences[LIST_DATE_FIELD] = field.name
        }
    }

    /** Null goes back to the short relative form, by removing the key. */
    suspend fun setListDateStyle(style: DateInsertStyle?) {
        persist { preferences ->
            if (style == null) preferences.remove(LIST_DATE_STYLE) else preferences[LIST_DATE_STYLE] = style.name
        }
    }

    suspend fun setListDatePattern(pattern: String) {
        persist { preferences ->
            preferences[LIST_DATE_PATTERN] = pattern
        }
    }

    suspend fun setSearchTitlesOnly(titlesOnly: Boolean) {
        persist { preferences ->
            preferences[SEARCH_TITLES_ONLY] = titlesOnly
        }
    }

    suspend fun setOpenListOnTag(tag: String?) {
        persist { preferences ->
            if (tag.isNullOrBlank()) {
                preferences.remove(OPEN_LIST_ON_TAG)
            } else {
                preferences[OPEN_LIST_ON_TAG] = tag
            }
        }
    }

    suspend fun setLastOpenedNoteId(noteId: String?) {
        persist { preferences ->
            if (noteId.isNullOrBlank()) {
                preferences.remove(LAST_OPENED_NOTE_ID)
            } else {
                preferences[LAST_OPENED_NOTE_ID] = noteId
            }
        }
    }

    /**
     * The note an open editor is holding with nothing in it — the one it would
     * discard on the way out (#405) — or null (#768).
     *
     * That discard runs when the editor closes, and a process killed with the
     * editor still open never gets there: the blank note was listed on the next
     * start. This is the note left for that next start to look at again; see
     * [com.markleaf.notes.util.NoteLeftEmpty]. One id, not a set: one editor is
     * open at a time, and a second one writing over the first costs a blank
     * row, which is what there was before. Not part of [AppSettings], so
     * nothing that collects the settings redraws when the editor writes it.
     */
    suspend fun noteHeldEmpty(): String? = dataStore.data.first()[NOTE_HELD_EMPTY_ID]

    suspend fun setNoteHeldEmpty(noteId: String) {
        persist { preferences -> preferences[NOTE_HELD_EMPTY_ID] = noteId }
    }

    /** Forgets [noteId], and only that one: a newer editor's note stays recorded. */
    suspend fun clearNoteHeldEmpty(noteId: String) {
        persist { preferences ->
            if (preferences[NOTE_HELD_EMPTY_ID] == noteId) preferences.remove(NOTE_HELD_EMPTY_ID)
        }
    }

    suspend fun setOpenNotesInPreview(enabled: Boolean) {
        persist { preferences ->
            preferences[OPEN_NOTES_IN_PREVIEW] = enabled
        }
    }

    suspend fun setOpenNotesAt(where: OpenNotesAt) {
        persist { preferences ->
            preferences[OPEN_NOTES_AT] = where.name
        }
    }

    suspend fun setNewNoteShortcut(target: NewNoteShortcut) {
        persist { preferences ->
            preferences[NEW_NOTE_SHORTCUT] = target.name
        }
    }

    suspend fun setSyncMetadataMode(mode: SyncMetadataMode) {
        persist { preferences ->
            preferences[SYNC_METADATA_MODE] = mode.name
        }
    }

    /**
     * Select sidecar mode and mark its folder conversion as owed, in one write
     * (#262).
     *
     * The mode is selected *before* the conversion runs, because a half-done
     * folder holds files with no header, and only sidecar mode can identify
     * those — see `SidecarMigration.toSidecar`. That ordering needs a companion:
     * with the mode already switched, the settings screen's own "you are already
     * in this mode" guard would refuse to run the conversion again, so a pass
     * that died would never be finished. The flag is what the screen resumes
     * from, and it goes in the same edit as the mode for the reason
     * [beginRetitle] does: written separately, a death between the two leaves
     * the mode switched with nothing recording that the folder is unconverted.
     */
    suspend fun beginSidecarMigration() {
        persist { preferences ->
            preferences[SYNC_METADATA_MODE] = SyncMetadataMode.SIDECAR.name
            preferences[SIDECAR_MIGRATION_PENDING] = true
        }
    }

    /** Clears the flag [beginSidecarMigration] set, once the pass has finished. */
    suspend fun setSidecarMigrationPending(pending: Boolean) {
        persist { preferences ->
            preferences[SIDECAR_MIGRATION_PENDING] = pending
        }
    }

    suspend fun setSyncKeepFileNames(keep: Boolean) {
        persist { preferences ->
            preferences[SYNC_KEEP_FILE_NAMES] = keep
        }
    }

    /**
     * This install's device id, generating and persisting one on first call.
     *
     * Only ever used to name the sidecar index file this device owns (#216), so
     * that two devices syncing one folder never write the same file. A random
     * UUID's first segment is short enough to keep the filename readable and
     * far more than enough to keep a handful of devices apart.
     */
    suspend fun getOrCreateSyncDeviceId(): String {
        val existing = settings.first().syncDeviceId
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString().substringBefore('-')
        persist { preferences ->
            // Re-check inside the edit: two callers racing must agree on one id,
            // or the folder collects an orphan index per loser.
            if (preferences[SYNC_DEVICE_ID].isNullOrBlank()) {
                preferences[SYNC_DEVICE_ID] = generated
            }
        }
        return settings.first().syncDeviceId ?: generated
    }

    /**
     * Every write funnels through here inside [NonCancellable]. Settings writes
     * are typically launched from a screen's `rememberCoroutineScope`, and a
     * rotation cancelling that scope mid-write must not silently drop a toggle
     * the user just flipped (#195). Ordering is preserved — this stays a
     * suspend call on the caller's dispatcher, only shielded from cancellation.
     */
    /**
     * The settings that go into a backup (#623, D090): every stored preference
     * but those that belong to this device — the synced folder and its state,
     * the lock's attempt counter, biometrics, onboarding, the last opened note,
     * the note an editor is holding empty and a custom font, whose file isn't in
     * the backup. The passcode goes
     * along only when [includePasscode], which the backup sets when it is
     * encrypted and carries locked notes: without it they couldn't be opened.
     *
     * Values are written with their type, so a restore rebuilds the same keys.
     */
    suspend fun backupSettings(includePasscode: Boolean): JSONObject {
        val preferences = dataStore.data.first()
        val json = JSONObject()
        for ((key, value) in preferences.asMap()) {
            if (key.name in DEVICE_ONLY_KEYS) continue
            if (!includePasscode && key.name in PASSCODE_KEYS) continue
            if (key.name == EDITOR_FONT.name && value == EditorFont.CUSTOM.name) continue
            val type = when (value) {
                is Boolean -> "boolean"
                is Int -> "int"
                is Long -> "long"
                is Float -> "float"
                is Double -> "double"
                is String -> "string"
                else -> continue
            }
            json.put(key.name, JSONObject().put("type", type).put("value", value))
        }
        return json
    }

    /**
     * Writes the settings of a backup over these, in one edit. Device-only keys
     * are skipped even if a file carries them. The passcode is taken only when
     * this device has none, so a restore never changes how the locked notes
     * already here are opened.
     *
     * The backup says each value's type, but a key's type is this app's, not
     * the file's: a `"string"` under a key the app reads as a Boolean would
     * throw on every read from then on (Codex on #630). So a value is kept only
     * if its type matches what this device already stores under that name, and
     * the settings still read with it.
     */
    /** Whether a backup's settings carry a lock passcode. */
    fun backupHasPasscode(json: JSONObject): Boolean =
        json.has(LOCK_PASSCODE_HASH.name) && json.has(LOCK_PASSCODE_SALT.name)

    suspend fun restoreBackupSettings(json: JSONObject) {
        persist { preferences ->
            val hasPasscode = preferences[LOCK_PASSCODE_HASH] != null
            val titleRuleBefore = preferences[NOTE_TITLE_SOURCE] ?: NoteTitleSource.FIRST_HEADING.name
            // A setting the backed-up phone never changed isn't stored there,
            // so it isn't in the file either. "Replace these settings" means
            // that one goes back to its default here too (Codex on #630). A
            // custom font stays: its file is on this phone, not in the backup.
            val inBackup = json.keys().asSequence().toSet()
            preferences.asMap().keys
                .filter { key ->
                    key.name !in inBackup && key.name !in DEVICE_ONLY_KEYS && key.name !in PASSCODE_KEYS &&
                        !(key.name == EDITOR_FONT.name && preferences[EDITOR_FONT] == EditorFont.CUSTOM.name)
                }
                .forEach { preferences.remove(it) }
            for (name in json.keys()) {
                if (name in DEVICE_ONLY_KEYS) continue
                if (name in PASSCODE_KEYS && hasPasscode) continue
                val entry = json.optJSONObject(name) ?: continue
                if (!entry.has("value")) continue
                val raw = entry.opt("value")
                val (key, value) = when (entry.optString("type")) {
                    "boolean" -> booleanPreferencesKey(name) to (raw as? Boolean)
                    "int" -> intPreferencesKey(name) to (raw as? Number)?.toInt()
                    "long" -> longPreferencesKey(name) to (raw as? Number)?.toLong()
                    "float" -> floatPreferencesKey(name) to (raw as? Number)?.toFloat()
                    "double" -> doublePreferencesKey(name) to (raw as? Number)?.toDouble()
                    "string" -> stringPreferencesKey(name) to (raw as? String)
                    else -> continue
                }
                if (value == null) continue
                val stored = preferences.asMap().entries.firstOrNull { it.key.name == name }
                if (stored != null && stored.value::class != value::class) continue
                @Suppress("UNCHECKED_CAST")
                val typedKey = key as Preferences.Key<Any>
                val before = stored?.value
                preferences[typedKey] = value
                // A key this device has never stored has nothing to compare
                // against; reading the settings with it is the check.
                if (runCatching { read(preferences) }.isFailure) {
                    if (before == null) preferences.remove(typedKey) else preferences[typedKey] = before
                }
            }
            // A different title rule needs the titles re-derived, as choosing
            // it in Settings does; the pending flag starts that pass and
            // resumes it after a process death (Codex on #630).
            if ((preferences[NOTE_TITLE_SOURCE] ?: NoteTitleSource.FIRST_HEADING.name) != titleRuleBefore) {
                preferences[RETITLE_PENDING] = true
            }
            // A backup's passcode only makes sense as a pair, and how it is
            // entered only with a passcode to enter.
            if (!hasPasscode && (preferences[LOCK_PASSCODE_HASH] == null) != (preferences[LOCK_PASSCODE_SALT] == null)) {
                preferences.remove(LOCK_PASSCODE_HASH)
                preferences.remove(LOCK_PASSCODE_SALT)
            }
            if (preferences[LOCK_PASSCODE_HASH] == null) preferences.remove(LOCK_PASSCODE_KIND)
        }
    }

    private suspend fun persist(transform: suspend (MutablePreferences) -> Unit) {
        withContext(NonCancellable) {
            dataStore.edit(transform)
        }
    }

    private fun <T : Enum<T>> enumValueOrDefault(value: String, default: T): T {
        return runCatching {
            java.lang.Enum.valueOf(default.declaringJavaClass, value)
        }.getOrDefault(default)
    }

    private companion object {
        val MARKDOWN_SYNTAX_VISIBILITY = stringPreferencesKey("markdown_syntax_visibility")
        val FAINT_MARKDOWN_MARKERS = booleanPreferencesKey("faint_markdown_markers")
        val LINE_WIDTH = stringPreferencesKey("line_width")
        val EDITOR_FONT = stringPreferencesKey("editor_font")
        val CUSTOM_FONT_FILE = stringPreferencesKey("custom_font_file")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
        val SYNC_FOLDER_URI = stringPreferencesKey("sync_folder_uri")
        val SYNC_LAST_SYNCED_AT = longPreferencesKey("sync_last_synced_at")
        val SYNC_FILE_EXTENSION = stringPreferencesKey("sync_file_extension")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val CUSTOM_THEME = stringPreferencesKey("custom_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WIDGET_OPACITY = stringPreferencesKey("widget_opacity")
        val WIDGET_CUSTOM_COLOR = intPreferencesKey("widget_custom_color")
        val DEFAULT_NOTE_COLOR = stringPreferencesKey("default_note_color")
        val EDITOR_FONT_SIZE = stringPreferencesKey("editor_font_size")
        val EDITOR_LINE_SPACING = stringPreferencesKey("editor_line_spacing")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val LOCK_PASSCODE_HASH = stringPreferencesKey("lock_passcode_hash")
        val LOCK_PASSCODE_SALT = stringPreferencesKey("lock_passcode_salt")
        val LOCK_PASSCODE_KIND = stringPreferencesKey("lock_passcode_kind")
        val LOCK_FAILED_ATTEMPTS = intPreferencesKey("lock_failed_attempts")
        val LOCK_RETRY_AT = longPreferencesKey("lock_retry_at")
        val NOTES_SHOW_PREVIEW = booleanPreferencesKey("notes_show_preview")
        val NOTES_SECTION_HEADINGS = booleanPreferencesKey("notes_section_headings")
        val NOTES_GROUP_BY_TAG = booleanPreferencesKey("notes_group_by_tag")
        val TAG_GROUP_ORDER = stringPreferencesKey("tag_group_order")
        val TAG_GROUPS_OPEN = stringPreferencesKey("tag_groups_open")
        val SHOW_FORMATTING_BUTTON = booleanPreferencesKey("show_formatting_button")
        val SHOW_MOVE_LINE_BUTTONS = booleanPreferencesKey("show_move_line_buttons")
        val SHOW_PREVIEW_BUTTON_IN_ROW = booleanPreferencesKey("show_preview_button_in_row")
        val ROW_FORMATTING_ACTIONS = stringPreferencesKey("row_formatting_actions")
        val FORMATTING_HINTS = booleanPreferencesKey("formatting_hints")
        val DOUBLE_TAP_PREVIEW_TO_EDIT = booleanPreferencesKey("double_tap_preview_to_edit")
        val SNIPPET_BUTTONS = stringPreferencesKey("snippet_buttons")
        val REOPEN_LAST_NOTE = booleanPreferencesKey("reopen_last_note")
        val RECENT_NOTES_IN_SHORTCUTS = booleanPreferencesKey("recent_notes_in_shortcuts")
        val NOTES_SORT_MODE = stringPreferencesKey("notes_sort_mode")
        val ARCHIVE_SORT_MODE = stringPreferencesKey("archive_sort_mode")
        val NOTES_LAYOUT = stringPreferencesKey("notes_layout")
        val NOTE_TITLE_SOURCE = stringPreferencesKey("note_title_source")
        val NEW_NOTES_START_WITH_HEADING = booleanPreferencesKey("new_notes_start_with_heading")
        val TRASH_RETENTION = stringPreferencesKey("trash_retention")
        val INDENT_PARAGRAPHS = booleanPreferencesKey("indent_paragraphs")
        val STRIKE_CHECKED_ITEMS = booleanPreferencesKey("strike_checked_items")
        val MOVE_CHECKED_ITEMS_TO_BOTTOM = booleanPreferencesKey("move_checked_items_to_bottom")
        val SYNC_PARENT_TASKS = booleanPreferencesKey("sync_parent_tasks")
        val AUTO_MOVE_COMPLETED_TASKS = booleanPreferencesKey("auto_move_completed_tasks")
        val COMPLETED_TASKS_MODE = stringPreferencesKey("completed_tasks_mode")
        val COMPLETED_TASKS_GROUPING = stringPreferencesKey("completed_tasks_grouping")
        val COMPLETED_TASKS_HEADING = stringPreferencesKey("completed_tasks_heading")
        val COMPLETED_TASKS_INSERT_ORDER = stringPreferencesKey("completed_tasks_insert_order")
        val COLLAPSE_COMPLETED_SECTION = booleanPreferencesKey("collapse_completed_section")
        val DATE_INSERT_STYLE = stringPreferencesKey("date_insert_style")
        val DATE_INSERT_PATTERN = stringPreferencesKey("date_insert_pattern")
        val LIST_DATE_FIELD = stringPreferencesKey("list_date_field")
        val LIST_DATE_STYLE = stringPreferencesKey("list_date_style")
        val LIST_DATE_PATTERN = stringPreferencesKey("list_date_pattern")
        val RETITLE_PENDING = booleanPreferencesKey("retitle_pending")
        val SEARCH_TITLES_ONLY = booleanPreferencesKey("search_titles_only")
        val LAST_OPENED_NOTE_ID = stringPreferencesKey("last_opened_note_id")
        val NOTE_HELD_EMPTY_ID = stringPreferencesKey("note_held_empty_id")
        val OPEN_LIST_ON_TAG = stringPreferencesKey("open_list_on_tag")
        val OPEN_NOTES_IN_PREVIEW = booleanPreferencesKey("open_notes_in_preview")
        val OPEN_NOTES_AT = stringPreferencesKey("open_notes_at")
        val NEW_NOTE_SHORTCUT = stringPreferencesKey("new_note_shortcut")
        val SYNC_METADATA_MODE = stringPreferencesKey("sync_metadata_mode")
        val SIDECAR_MIGRATION_PENDING = booleanPreferencesKey("sidecar_migration_pending")
        val SYNC_KEEP_FILE_NAMES = booleanPreferencesKey("sync_keep_file_names")
        val SYNC_DEVICE_ID = stringPreferencesKey("sync_device_id")

        /** Keys a backup leaves out and a restore never writes (#623, D090). */
        internal val DEVICE_ONLY_KEYS = setOf(
            SYNC_FOLDER_URI, SYNC_LAST_SYNCED_AT, SYNC_DEVICE_ID, SYNC_METADATA_MODE, SIDECAR_MIGRATION_PENDING,
            LOCK_FAILED_ATTEMPTS, LOCK_RETRY_AT, BIOMETRIC_LOCK_ENABLED, ONBOARDING_COMPLETED, RETITLE_PENDING,
            LAST_OPENED_NOTE_ID, NOTE_HELD_EMPTY_ID, CUSTOM_FONT_FILE, CUSTOM_FONT_NAME
        ).map { it.name }.toSet()

        internal val PASSCODE_KEYS = setOf(LOCK_PASSCODE_HASH.name, LOCK_PASSCODE_SALT.name, LOCK_PASSCODE_KIND.name)
    }
}
