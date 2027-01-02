package com.markleaf.notes.data.settings

import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.security.LockPasscodeKind
import com.markleaf.notes.core.text.NoteFonts
import com.markleaf.notes.core.text.NoteTitleSource

data class AppSettings(
    val markdownSyntaxVisibility: MarkdownSyntaxVisibility = MarkdownSyntaxVisibility.SHOW,
    /** With syntax highlighting on, Markdown markers fade and shrink so the
     *  text reads closer to the preview. Off by default (#734). */
    val faintMarkdownMarkers: Boolean = false,
    val lineWidth: EditorLineWidth = EditorLineWidth.COMFORTABLE,
    val editorFont: EditorFont = EditorFont.SANS,
    val screenshotProtection: Boolean = false,
    val syncFolderUri: String? = null,
    val syncLastSyncedAt: Long? = null,
    val syncFileExtension: SyncFileExtension = SyncFileExtension.MD,
    val colorPalette: ColorPalette = ColorPalette.MARKLEAF_GREEN,
    /** Light/dark override for the whole app. Defaults to [ThemeMode.SYSTEM],
     *  which is the pre-existing behaviour of following the system dark-mode
     *  setting, so an update changes nothing until opted into (#345). */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** The theme file the reader imported, drawn while [colorPalette] is
     *  [ColorPalette.CUSTOM]; null until one is imported (#679, D095). */
    val customTheme: CustomTheme? = null,
    /** How opaque the home-screen widgets' background is. Defaults to
     *  [WidgetOpacity.OPAQUE], the solid card the widgets have always drawn,
     *  so an update changes nothing until opted into (#469). */
    val widgetOpacity: WidgetOpacity = WidgetOpacity.OPAQUE,
    /** A colour the home-screen widgets paint instead of the Colors palette,
     *  as opaque ARGB. Null — the default — keeps them on the app's palette,
     *  which is what they have always drawn (#469). */
    val widgetCustomColor: Int? = null,
    /** The background of every note without a colour of its own, as `#RRGGBB`
     *  (#699). A note's own colour (D089) still wins over it. Null — the
     *  default — leaves those notes on the theme, as they have always been. */
    val defaultNoteColor: String? = null,
    /** Editor and preview text scale. Defaults to [EditorFontSize.MEDIUM]
     *  (scale 1.0), which renders exactly as before (#346). */
    val editorFontSize: EditorFontSize = EditorFontSize.MEDIUM,
    /** Space between lines in the editor and preview. Defaults to
     *  [EditorLineSpacing.NORMAL] (factor 1.0), which renders exactly as
     *  before (#561). */
    val editorLineSpacing: EditorLineSpacing = EditorLineSpacing.NORMAL,
    /** The stored font file [EditorFont.CUSTOM] draws with, by its name inside
     *  `CustomFontStore.directory`; null until one is picked (#510). */
    val customFontFile: String? = null,
    /** What the picker called that file, shown in Settings. */
    val customFontName: String? = null,
    val onboardingCompleted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    /** True when a "Locked notes" passcode has been set (#155). The passcode
     *  hash/salt themselves stay inside [AppSettingsRepository]; only this
     *  derived flag is exposed so UI can decide whether to offer locking and
     *  whether to prompt for setup. */
    val lockPasscodeSet: Boolean = false,
    /** How the Locked-notes passcode is entered: typed, or drawn as a pattern
     *  on a 3x4 grid (#643). Meaningful only while [lockPasscodeSet]. */
    val lockPasscodeKind: LockPasscodeKind = LockPasscodeKind.PASSWORD,
    /** Show the excerpt and edit-time lines under each title in the notes list
     *  and search results. Off collapses rows to title-only so more notes fit
     *  on screen (#188). */
    val notesShowPreview: Boolean = true,
    /** Split the notes list under Pinned / Today / Yesterday / Past 7 days /
     *  Older headings. Off shows one continuous list in the chosen order, with
     *  pinned notes still first and marked by their pin (#600). */
    val notesSectionHeadings: Boolean = true,
    /** Fold the notes list into Pinned, Untagged and one group per top-level
     *  tag, each with its count, opened and closed by its arrow (#632). Off by
     *  default; while on it takes the place of the date headings. */
    val notesGroupByTag: Boolean = false,
    /** Top-level tags, normalized, in the order their groups come; tags not
     *  named here follow alphabetically (#632). */
    val tagGroupOrder: List<String> = emptyList(),
    /** Which groups are open when the list opens: "all", "none", or one
     *  group's key ("pinned", "untagged", "#tag"). Untagged by default (#632). */
    val tagGroupsOpen: String = "untagged",
    /** Keep the standing `Aa` formatting button on the row above the keyboard
     *  while editing. Off removes that row for people who format by typing
     *  Markdown, for whom it is chrome that never pays for itself; the actions
     *  that appear *while text is selected* are unaffected, because selecting
     *  is how you ask for them (#331). */
    val showFormattingButton: Boolean = true,
    /** Up and down buttons on that row that move the caret's line, or the
     *  selected lines, past the line above or below. Off by default: the row
     *  costs lines of the note on a small phone, so it grows only for people
     *  who ask for it (#588). */
    val showMoveLineButtons: Boolean = false,
    /** A Preview button on that row, after `Aa`, so switching to the preview
     *  doesn't mean reaching for the top bar. Off by default; the top bar keeps
     *  its button either way (#614). */
    val showPreviewButtonInRow: Boolean = false,
    /** Formatting actions the user put on that row themselves, in order, by
     *  [com.markleaf.notes.feature.editor.EditorFormattingAction] name. Empty by
     *  default, which leaves the row as it was; a name this version doesn't know
     *  is skipped on the row and kept here (#624). */
    val rowFormattingActions: List<String> = emptyList(),
    /** Bold, italic, strikethrough, code and link with nothing to wrap insert
     *  bare markers and draw the example word as a grey hint that typing
     *  replaces, instead of writing the word into the note. Off by default (#627). */
    val formattingHints: Boolean = false,
    /** A double tap in the preview switches to editing. Off by default: the
     *  preview's text can be selected, and a double tap there selects a word (#622). */
    val doubleTapPreviewToEdit: Boolean = false,
    /** The user's own insert buttons on that row, in order. Empty by default,
     *  which leaves the row exactly as it was (#436). */
    val snippetButtons: List<SnippetButton> = emptyList(),
    /** A stored snippet list exists but couldn't be read, so [snippetButtons]
     *  is empty for that reason rather than because there are none (#262). */
    val snippetButtonsUnreadable: Boolean = false,
    /** Reopen the last-edited note on a plain launch instead of landing on the
     *  notes list. Opt-in (#192). */
    val reopenLastNote: Boolean = false,
    /** Add the two most recently edited notes to the launcher's long-press menu
     *  on Markleaf's icon. Off by default: a shortcut's label is the note's title,
     *  shown on the home screen and, by some launchers, in their search
     *  (`docs/ANDROID_PLATFORM_PLAN.md` Q1). */
    val recentNotesInShortcuts: Boolean = false,
    /** Sort order of the notes list, driven by the top-bar sort menu (#191). */
    val notesSortMode: NotesSortMode = NotesSortMode.UPDATED_DESC,
    /** Sort order of the archive, from its own top-bar sort menu (#592). Kept
     *  apart from [notesSortMode] so sorting one list does not reorder the
     *  other. The default is the order the archive always had. */
    val archiveSortMode: NotesSortMode = NotesSortMode.UPDATED_DESC,
    /** How the notes list arranges its rows. Defaults to [NotesLayout.LIST],
     *  the one-column list Markleaf has always shown (#279). */
    val notesLayout: NotesLayout = NotesLayout.LIST,
    /** Which line of a note becomes its title. Defaults to
     *  [NoteTitleSource.FIRST_HEADING], the original rule (#280). */
    val noteTitleSource: NoteTitleSource = NoteTitleSource.FIRST_HEADING,
    /** Open an empty new note on `# `, so its first line is a heading and
     *  becomes the title. Off by default; existing notes are never changed (#544). */
    val newNotesStartWithHeading: Boolean = false,
    /** How long a note stays in the trash before it is deleted forever.
     *  [TrashRetention.NEVER] by default: notes stay until the user deletes
     *  them, as they always have (#566). */
    val trashRetention: TrashRetention = TrashRetention.NEVER,
    /** Enter on a line of plain text starts the next line with two full-width
     *  spaces, the paragraph indent of Chinese prose. Off by default; only new
     *  lines typed while it is on get the indent (#543). */
    val indentParagraphs: Boolean = false,
    /** A checked task's text is struck through in the preview, on top of the
     *  muted colour it always gets. Off by default (#616). */
    val strikeCheckedItems: Boolean = false,
    /** Checking a task moves its line to the end of its list, which reorders
     *  the note's file; see [com.markleaf.notes.core.markdown.CheckedItemOrder].
     *  Off by default (#616). */
    val moveCheckedItemsToBottom: Boolean = false,
    /** Tapping a checkbox in the preview checks the task above it once all of
     *  its sub-tasks are checked, and unchecks it when one is unchecked; see
     *  [com.markleaf.notes.core.markdown.PreviewTaskToggle]. Off by default (#727). */
    val syncParentTasks: Boolean = false,
    /** Move completed top-level tasks into a Completed section when toggled from
     *  the preview. Off by default (#776). */
    val autoMoveCompletedTasks: Boolean = false,
    /** Whether completed tasks are grouped only in Preview or moved inside the
     *  Markdown file. Defaults to [CompletedTasksMode.PREVIEW_ONLY] (#776). */
    val completedTasksMode: CompletedTasksMode = CompletedTasksMode.PREVIEW_ONLY,
    /** Whether completed tasks are grouped per heading or in a single block at
     *  the end of the note. Defaults to [CompletedTasksGrouping.PER_HEADING] (#776). */
    val completedTasksGrouping: CompletedTasksGrouping = CompletedTasksGrouping.PER_HEADING,
    /** Heading text used when creating a Completed section; null until pinned
     *  with the active locale's default name on first enable (#776). */
    val completedTasksHeading: String? = null,
    /** Where newly completed tasks are inserted inside the Completed section.
     *  Defaults to [CompletedTasksInsertOrder.END] (#776). */
    val completedTasksInsertOrder: CompletedTasksInsertOrder = CompletedTasksInsertOrder.END,
    /** Start Completed sections collapsed in the preview with a task count.
     *  Defaults to true (#776). */
    val collapseCompletedSection: Boolean = true,
    /** How `/date`, Today's date and Pick a date write a date. [DateInsertStyle.ISO]
     *  by default, which is what they always inserted (#617). */
    val dateInsertStyle: DateInsertStyle = DateInsertStyle.ISO,
    /** The java.time pattern [DateInsertStyle.CUSTOM] uses; kept when another
     *  style is picked, so switching back finds it again (#617). */
    val dateInsertPattern: String = "",
    /** Which date the notes list shows under each row (#631). */
    val listDateField: ListDateField = ListDateField.UPDATED,
    /** How the notes list writes that date: null for the short "Today 14:05"
     *  form it always used, or one of the Date format styles (#631). */
    val listDateStyle: DateInsertStyle? = null,
    /** The pattern [listDateStyle] uses when it is [DateInsertStyle.CUSTOM]. */
    val listDatePattern: String = "",
    /** True while a [NoteRetitler] pass for a new title rule is in flight. Set
     *  before the pass starts and cleared when it finishes; a process death
     *  mid-pass leaves it set so the Settings screen can resume the pass rather
     *  than showing titles from two rules (#262). */
    val retitlePending: Boolean = false,
    /** When true the Search screen matches note titles only (the Quick Access
     *  behaviour); full-text search is one toggle away (#193). Persisted so
     *  whichever mode was used last becomes that user's default. */
    val searchTitlesOnly: Boolean = false,
    /** Id of the note most recently opened in the editor. Only consulted when
     *  [reopenLastNote] is on; stale ids (deleted/trashed notes) are ignored at
     *  launch rather than eagerly cleared. */
    val lastOpenedNoteId: String? = null,
    /** The tag the notes list is filtered to each time the app opens, as a
     *  normalized tag name; null means all notes (#545). Only read when the
     *  list is first shown, so switching tags while using the app leaves it
     *  alone, and a tag that no longer exists falls back to all notes. */
    val openListOnTag: String? = null,
    /** Open existing notes in preview mode instead of the edit surface, so
     *  browsing note to note keeps showing the rendered view without toggling
     *  the eye icon each time. Off by default (notes open in edit). Toggled from
     *  Settings or by long-pressing the editor's view-toggle icon; a note with
     *  no content yet (a just-created note) still opens in edit so you can start
     *  typing (#200). */
    val openNotesInPreview: Boolean = false,
    /** Where a note is positioned when it opens. Defaults to [OpenNotesAt.TOP],
     *  which is how Markleaf has always behaved (#214). */
    val openNotesAt: OpenNotesAt = OpenNotesAt.TOP,
    /** What the new-note shortcuts open. Defaults to [NewNoteShortcut.NEW_NOTE],
     *  a fresh note each time, which is what they have always done (#481). */
    val newNoteShortcut: NewNoteShortcut = NewNoteShortcut.NEW_NOTE,
    /** Where the note↔file mapping is kept. Defaults to
     *  [SyncMetadataMode.FRONTMATTER], the original behaviour (#216). */
    val syncMetadataMode: SyncMetadataMode = SyncMetadataMode.FRONTMATTER,
    /** A sidecar folder conversion was started and has not reported finishing (#262). */
    val sidecarMigrationPending: Boolean = false,
    /**
     * Leave a mirror file's name alone once it exists, instead of renaming it
     * to follow the note's title on every save. For people who name their
     * files themselves — in a shell or another editor — and want that name to
     * stay. Defaults to false, the original title-follows behaviour (#429).
     */
    val syncKeepFileNames: Boolean = false,
    /**
     * This install's id, used to name the sidecar index it owns so two devices
     * writing the same folder never write the same file. Generated on first use
     * and never sent anywhere — it exists only to keep filenames apart.
     */
    val syncDeviceId: String? = null
) {
    /**
     * Whether a save leaves an existing mirror file's name alone: the Keep file
     * names switch, or always under the File name title rule (D088). There the
     * file name *is* the note's name, so the only rename is the one the person
     * asks for — an ordinary save that renamed the file would undo a rename
     * made on the computer before the folder was read back.
     */
    val keepsFileNames: Boolean
        get() = syncKeepFileNames || noteTitleSource.isNamedByHand

    /**
     * The palette the app actually draws: [ColorPalette.CUSTOM] with no theme
     * to draw (a restore that carried the choice but not a readable file) is
     * Markleaf green, and Settings shows it as such.
     */
    val effectiveColorPalette: ColorPalette
        get() = if (colorPalette == ColorPalette.CUSTOM && customTheme == null) ColorPalette.MARKLEAF_GREEN else colorPalette

    /** The imported theme while it is the chosen palette, else null. */
    val activeCustomTheme: CustomTheme?
        get() = customTheme.takeIf { colorPalette == ColorPalette.CUSTOM }
}

/**
 * Where Markleaf keeps the link between a note and its mirror file (#216).
 *
 * Requested by someone whose notes are edited in another app and synced by
 * Nextcloud, for whom the `---` block at the top of every file is text they did
 * not write sitting in their notes.
 */
enum class SyncMetadataMode {
    /**
     * A `---` header at the top of each file. The original behaviour and the
     * default: the id survives a rename by any tool, and a folder of these
     * files can be reconstructed anywhere without help.
     */
    FRONTMATTER,

    /**
     * A hidden per-device index beside the notes; the `.md` files hold only
     * what was typed. Costs the rename resilience and leaves the folder unable
     * to describe itself without the index — see [SidecarIndex].
     */
    SIDECAR
}

/**
 * Where the editor and preview land when a note opens (#214).
 *
 * Requested by someone keeping long append-style notes, for whom the top is the
 * one part of the note they never want to see. [LAST_POSITION] is the third
 * value they asked to try: append-style notes want the bottom, but reading-style
 * ones usually want wherever you stopped.
 */
enum class OpenNotesAt {
    /** The start of the note — the original behaviour, and the default. */
    TOP,

    /** The end of the note, for notes you only ever add to. */
    BOTTOM,

    /**
     * Wherever this note was left last time. The position lives in the app's
     * own database, never in the note's file, and is only recorded while this
     * value is selected — turning the setting off stops Markleaf remembering.
     */
    LAST_POSITION
}

/**
 * What the new-note shortcuts open (#481): the home-screen widget's + button,
 * the "New note" app shortcut, and Android's Notes role (a stylus button, a
 * Quick Settings or lock-screen shortcut).
 */
enum class NewNoteShortcut {
    /** A fresh, empty note every time — the original behaviour, and the default. */
    NEW_NOTE,

    /**
     * Today's note, titled with the date (`2026-10-06`) and opened at its end
     * for adding to; created on the first use of the day. The day turns at
     * local midnight. See [com.markleaf.notes.core.text.DailyNote].
     */
    TODAYS_NOTE
}

/**
 * How the notes list arranges its rows (#279).
 *
 * Requested by someone who wanted to see more notes at once, so it is a choice
 * rather than a replacement: [LIST] is what everyone already has, and the
 * "Show note previews" setting keeps applying to both.
 */
enum class NotesLayout {
    /** One note per row, full width — the original behaviour and the default. */
    LIST,

    /** Cards in as many columns as the screen width allows. */
    GRID
}

/** Notes-list sort orders offered by the top-bar sort menu (#191). */
enum class NotesSortMode {
    /** Most recently edited first — the original behaviour and the only mode
     *  that keeps the Today/Yesterday date sections. */
    UPDATED_DESC,
    UPDATED_ASC,
    TITLE_ASC,
    TITLE_DESC,

    /** Original creation time, unaffected by later edits (#537). */
    CREATED_DESC,
    CREATED_ASC,

    /** The order the user arranged by hand with Move up / Move down (#698),
     *  kept in each note's `sortOrder`. Notes list only, not the archive. */
    MANUAL
}

/**
 * File extension Markleaf writes mirrored notes with. The body is always
 * Markdown text with our YAML frontmatter regardless of extension — only the
 * suffix differs — and the importer reads both, so flipping this never orphans
 * already-mirrored files.
 */
enum class SyncFileExtension(val value: String) {
    MD("md"),
    TXT("txt")
}

enum class ColorPalette {
    /** Static green palette evoking the leaf in the app name. The original v0.x identity. */
    MARKLEAF_GREEN,

    /** System wallpaper-derived dynamic colors on Android 12+; falls back to green below S. */
    MATERIAL_YOU,

    /**
     * The imported [AppSettings.customTheme] (#679, D095); Markleaf green
     * where it sets no colour, and wholly green when there is none.
     */
    CUSTOM
}

/**
 * Light/dark override for the whole app (#345).
 *
 * Requested by a user whose system is set to light but wants Markleaf dark.
 * [SYSTEM] is the default and matches what the app has always done — follow
 * the system dark-mode setting — so nobody's app flips on update.
 */
enum class ThemeMode {
    /** Follow the system dark-mode setting — the original behaviour and the default. */
    SYSTEM,

    /** Always light, regardless of the system setting. */
    LIGHT,

    /** Always dark, regardless of the system setting. */
    DARK
}

/**
 * How much of the wallpaper shows through the home-screen widgets (#469).
 *
 * Input: the user's pick in Settings → Appearance.
 * Output: [percent], the background's opacity; the widget text is not affected.
 *
 * Why fixed steps rather than a slider: a widget's background is a shape
 * drawable baked into its layout, and a `RemoteViews` tree can only swap that
 * drawable for another resource — it cannot set an arbitrary alpha on it below
 * Android 12. One drawable per step works on every supported version, and five
 * steps cover the range without asking for a precision nobody can see on a
 * home screen.
 */
enum class WidgetOpacity(val percent: Int) {
    /** The solid card the widgets have always drawn — the default. */
    OPAQUE(100),
    HIGH(75),
    HALF(50),
    LOW(25),

    /** No background at all; the text sits directly on the wallpaper. */
    NONE(0)
}

/**
 * Text scale for the editor and the Markdown preview (#346).
 *
 * Requested because the 16sp body text runs small next to other note apps and
 * the preview checkboxes (text glyphs) are hard to tap next to links. Scaling
 * the writing surface scales those glyphs and the link tap targets with it.
 * [MEDIUM] is scale 1.0 — exactly what the app has always rendered — so
 * existing users and golden images are unaffected until they opt in.
 */
enum class EditorFontSize(val scale: Float) {
    SMALL(0.875f),

    /** The size the app has always rendered at — the default. */
    MEDIUM(1.0f),

    LARGE(1.125f),

    EXTRA_LARGE(1.25f)
}

/**
 * Space between lines in the editor and the Markdown preview (#561).
 *
 * Input: the user's pick in Settings → Editor.
 * Output: [factor], multiplied into the body line height on top of the
 * [EditorFontSize] scale, so the spacing stays in proportion to the text.
 *
 * Requested to fit more of a note on the screen, and because some fonts read
 * better set tighter or looser. The theme's body line height is 26sp on 16sp
 * text, about 1.6 times the text size; [COMPACT] sets lines about 1.4 times
 * apart and [RELAXED] about 2. [COMPACT] stops there rather than lower because
 * a heading in the editor is a larger span inside the same fixed line height,
 * so its wrapped lines are the first to crowd together; at this factor they
 * still clear each other. [NORMAL] is factor 1.0, so existing users and golden
 * images are unaffected until they opt in.
 */
enum class EditorLineSpacing(val factor: Float) {
    COMPACT(0.85f),

    /** The spacing the app has always rendered — the default. */
    NORMAL(1.0f),

    RELAXED(1.25f)
}

/**
 * How long a note stays in the trash before Markleaf deletes it forever (#566).
 *
 * Input: the user's pick in Settings → Notes. Output: [days], or null for
 * [NEVER]. A note goes once its `deletedAt` is at least [days] old; the sweep
 * runs when the app comes to the foreground, so on a phone left alone it runs
 * the next time Markleaf is opened rather than on the hour.
 *
 * The periods are the ones the reporter named (a day, a week, a month). The
 * default is [NEVER] because the sweep deletes notes, with their attachments
 * and sync-folder files, while the user is doing something else.
 */
enum class TrashRetention(val days: Int?) {
    NEVER(null),
    ONE_DAY(1),
    ONE_WEEK(7),
    ONE_MONTH(30)
}

enum class MarkdownSyntaxVisibility {
    SHOW,
    HIDE
}

/**
 * Typeface for the editor and preview writing surface. The built-in options use
 * the platform's generic font families and [CUSTOM] uses a file the reader
 * picks, so nothing is bundled with the app — it stays F-Droid-reproducible
 * and works fully offline.
 */
enum class EditorFont {
    /** The system sans-serif (FontFamily.Default) — Markleaf's original look. */
    SANS,

    /** The system serif (Noto Serif on most devices) for an editorial feel. */
    SERIF,

    /**
     * The system monospace, for the whole writing surface rather than only
     * code (#432) — it keeps table columns and indent levels aligned.
     */
    MONOSPACE,

    /**
     * A `.ttf`/`.otf` file the reader picked (#510), stored by
     * [com.markleaf.notes.core.font.CustomFontStore] and named by
     * [AppSettings.customFontFile]. With no such file it draws as [SANS].
     */
    CUSTOM
}

/**
 * The font a note is drawn and exported in (#692, D096): its own [noteFont]
 * (`sans`, `serif` or `monospace`, see [NoteFonts]) when it has one, otherwise
 * [appFont], the font chosen in Settings.
 */
fun noteBodyFont(noteFont: String?, appFont: EditorFont): EditorFont = when (NoteFonts.normalize(noteFont)) {
    NoteFonts.SANS -> EditorFont.SANS
    NoteFonts.SERIF -> EditorFont.SERIF
    NoteFonts.MONOSPACE -> EditorFont.MONOSPACE
    else -> appFont
}

enum class EditorLineWidth(
    val label: String,
    val maxWidthDp: Int
) {
    NARROW("Narrow", 640),
    COMFORTABLE("Comfortable", 800),
    WIDE("Wide", 960)
}
