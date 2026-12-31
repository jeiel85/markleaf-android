# CHANGELOG

All notable changes to Markleaf are documented in this file. This English edition is the source for GitHub release notes; the Korean edition is kept at [docs/changelog/CHANGELOG.ko.md](docs/changelog/CHANGELOG.ko.md).

> 💬 **Questions or feedback?** Start a thread in [GitHub Discussions](https://github.com/jeiel85/markleaf-android/discussions). Bug reports still belong in [Issues](https://github.com/jeiel85/markleaf-android/issues).

## v2.80.0 - Archive grid, device info and larger widget text - 2026-12-31

This week: the Archive follows the grid layout, Settings → About shows your device details with a copy button for bug reports, the Single Note widget has two larger text sizes, and long-pressing an icon button in the top bars or on the "+" button shows its name. Fixed: an "Untitled" tile flashed in the list after a new note was cleared, the app drew its first moment with default settings, and the app lock, Locked notes and screenshot protection were tightened. No new permissions, and notes are stored as before.

### Added
- **The Archive as a grid.** In grid layout the Archive shows tiles like the notes list, the Locked notes and the Trash. Tap, long-press, selection and sort work as in the list. In list layout nothing changes. Thanks to @nichousha123 for the idea. (#787)
- **Device info on the About page.** Settings → About has a Device group with the phone's maker and model, Android version, screen resolution and screen size. **Copy device info** copies those lines and the app version as plain text, ready to paste into a bug report. It reads only what the phone reports about itself and sends nothing anywhere. Thanks to @nichousha123 for the idea. (#781)
- **Two larger text sizes for the Single Note widget.** Huge (1.5×) and Giant (1.75×) come after Extra large. The size choices on the widget's setup screen now scroll with the note list. Existing widgets keep their size, and the editor's text size is unchanged. Thanks to @gab-cab for the idea. (#783)
- **Button names on long press.** Long-pressing an icon-only button in the notes list, Archive, Trash and editor top bars, the selection bars, or the "+" and tag-drawer buttons shows its name. The editor's Preview / Edit button is left out, because its long press already locks the view mode. Thanks to @nichousha123 for the idea. (#786)

### Fixed
- **No "Untitled" tile flashes after a new note is cleared.** Typing in a new note, deleting the text and going back no longer shows an empty tile in the list for a moment. Thanks to @nichousha123 for the report. (#782)
- **The app opens with your saved settings.** The main screen and the widget setup screen no longer show the default settings for a moment before your own. (#793)
- **App lock, Locked notes and screenshot protection.** Unlocked Locked notes lock again when the app restarts. An editor open on a locked note always blocks screenshots, and the widget setup screen follows the screenshot protection setting. The app lock accepts the phone's screen lock (PIN, pattern or password) when the fingerprint or face sensor does not answer, and keeps its state across a rotation. A name being typed for a locked note is saved when the app goes to the background. (#795, #796)

## v2.79.0 - Photo tiles, table rows on Enter and tags that start with a digit - 2026-12-24

This week: a note that opens with a photo shows it on its grid tile, Enter at the end of a table row adds the next row, tags such as `#2024-plan` work, and the Trash shows how many notes it holds. Fixed: Serif and Monospace did nothing on phones with a changed system font style, an empty "Untitled" note could stay behind after the app was closed from the recent apps, tags in a note shared from another app did not show up, and three smaller display problems. No new permissions, and notes are stored as before.

### Added
- **A note's opening photo on its grid tile.** In the notes grid with previews on, a note whose first or second non-blank line is an attached image shows that photo in place of the text excerpt. Tiles keep their size. Only images stored in the app are shown, never web addresses. List rows, the Archive, the Trash, Locked notes and search are unchanged, and a photo on the very first line still leaves its path as the tile's title. Thanks to @uszymyszy for the idea. (#754)
- **Enter adds a table row.** Enter at the end of a table row adds an empty row with the same number of cells and puts the cursor in its first cell. Enter on an empty last row ends the table, as it does for lists. Enter on the header row or in the middle of a row's text is a plain line break, as before. Setting a table's size when inserting it is not part of this. Thanks to @AndhikaWB for the idea. (#770)
- **The number of notes in the Trash.** It shows under the title as soon as the Trash opens. Thanks to @nichousha123 for the idea. (#774)

### Changed
- **Tags can start with a digit.** `#2hello`, `#2024-plan` and `#3d/models` are tags now. A tag still needs at least one letter or `_`, so `#1`, `#42` and `#2024` stay plain text. Words like `#1st`, and a colour code such as `#00ff00` outside code, become tags too. In notes you already have, such a tag appears in the tag pane once the note is next edited. Thanks to @nichousha123 for the report. (#761)

### Fixed
- **Serif and Monospace work on phones with a changed system font style.** With a font style other than Default picked in a Samsung phone's settings, the phone answered every font name with that font, so the setting changed nothing. Markleaf now notices this and uses the phone's own serif and monospace font files. Restart Markleaf after changing the phone's font style. This has not been confirmed on a Samsung phone yet, so please report if it still happens. Thanks to @gaelanlloyd for the report. (#772)
- **A note left empty is removed after the app is closed from the recent apps.** Clearing a new note and then closing the app left an empty "Untitled" note in the list; it is now removed at the next start. With a sync folder linked, nothing is deleted at start and the empty note stays. Thanks to @nichousha123 for the report. (#768)
- **Tags and links in a note made from shared text show up at once.** A note created from another app's share sheet, or with **Save as note**, was missing from the tag pane and from backlinks until it was edited. Notes shared in before this update still need one edit. (#755)
- **Grid tiles keep the same height when a title wraps in Korean or Chinese.** This applies to the notes grid, Locked notes and the Trash. (#756)
- **The selection count stays in view with a large font.** When "5 selected" does not fit beside the buttons, the bar shows the number alone. Thanks to @nichousha123 for the report. (#750)
- **The strip behind the navigation bar keeps the app's colour on a coloured note.** Thanks to @nichousha123 for the report. (#749)

**Correction to the v2.78.0 notes:** they said the tablet's list pane beside an open note keeps one grid column. It shows two when it is wide enough, and that is intended. (#757)

## v2.78.0 - Note fonts, parent tasks and search inside words - 2026-12-17

This week: a note can have its own font, a parent task can check itself once all its sub-tasks are done, and search finds text in the middle of a word and inside Chinese text. The phone's tag drawer shows how many notes you have and opens Locked notes and Trash, a second button above "+" opens it, and the trash follows the list's grid layout. Markdown symbols in the editor can be made faint, and the formatting panel shows what each inline mark does. Fixed: Settings crashed on opening on Android 9, and five smaller problems in exports, the grid, the widget and search. No new permissions; a note without a font of its own is stored exactly as before.

### Added
- **A font for one note.** In the editor, ⋮ → **Note font** sets Sans, Serif or Monospace for that note alone; **App font**, the default, follows Settings → Editor. The whole editor screen and the note's HTML and PDF exports use it. Like the background colour, it travels with the note: a `markleaf_font` line in a synced folder's file, and it is kept in a full backup and by Duplicate. A font file imported in Settings can't be chosen per note, because it exists on one device only. Thanks to @malekairmaroc7 for the idea. (#692)
- **Check a parent task with its sub-tasks.** Settings → Editor → **Check a parent task with its sub-tasks**, off by default. With it on, ticking the last open sub-task in the preview ticks the task above it, unticking one unticks it, and this carries up through every level of tasks. Ticking a parent does not tick its sub-tasks, and typing `x` in the editor does not trigger it. Thanks to @wegonnbeokay for the idea. (#727)
- **Faint Markdown symbols.** Settings → Editor → **Faint Markdown symbols**, off by default, draws `#`, `**`, `_`, backticks, `~~` and link brackets smaller and paler in the editor, so a note reads closer to its preview. The symbols stay in the text and the cursor moves through them as before. It needs Show Markdown syntax to be on. Thanks to @uszymyszy for the idea. (#734)
- **The number of notes beside "All notes".** The tag drawer on phones and the tag pane on tablets show how many notes the list holds, and the number follows as notes are added, trashed, archived or locked. Thanks to @nichousha123 for the idea. (#714)
- **Locked notes and Trash in the phone's drawer.** Both sit at the bottom of the tag drawer, below the tags, and stay in the ⋮ menu too. Thanks to @nichousha123 for the idea. (#716)
- **A button above "+" that opens the tag drawer.** A small ☰ button on the notes list does what the button at the top left does, within thumb reach. On a tablet it shows only while the tag pane is hidden. Thanks to @nichousha123 for the idea. (#715)
- **The trash as a grid.** When the notes list is a grid, the trash is one too, with tiles of the same size. A tile has no buttons of its own: tap it to read the note, with Restore and Delete forever at the top, or long-press to select several. The list layout is unchanged. Thanks to @nichousha123 for the idea. (#713)

### Changed
- **The formatting panel shows what each inline mark does.** The Bold, Italic, Strikethrough, Highlight and Inline code rows now show their marks around a sample drawn with the effect, such as `~~Aa~~` struck through. Thanks to @nichousha123 for the suggestion. (#709)
- **The editor's top bar and keyboard row keep the app's colours on a coloured note.** The note's colour now fills the page, the formatting panel and the dialogs opened from the editor; the top bar and the row above the keyboard stay in the app's theme. Thanks to @nichousha123 for the suggestion. (#678)
- **The line after pinned notes is easier to see.** It is thicker and drawn in a stronger theme colour. Thanks to @nichousha123 for the report. (#735)
- **The Quick Note widget can be made smaller.** It can be resized down to two columns by one row; at one row only its header and the "+" button show. Widgets already on the home screen keep their size until you resize them. Thanks to @sobjey9 for the request. (#731)

### Fixed
- **Settings opens on Android 9.** Since v2.68.0, opening Settings closed the app on Android 9, which rejects a text pattern the settings search used. Thanks to @torostools for the report and the log. (#721)
- **Search finds text in the middle of a word and inside Chinese text.** Searching "ok" now finds "book", and 州 finds 广州; before, search matched only from the start of a word, and a run of Chinese or Japanese characters counted as one word. Searches for several words and tag searches work as before. Thanks to @nichousha123 for the report. (#744)
- **The colour code field stays put while you type.** On some phones the colour picker jumped up and down when its colour code field was tapped and at every key. The field now sits above the part that scrolls. This could not be reproduced here, so please report if it still happens. Thanks to @nichousha123 for the report. (#664)
- **Images written as HTML are kept in HTML and PDF exports.** An `<img src="attachments/…">` tag, which notes brought over from Obsidian often use, showed in the preview but was a broken image in the exported file. It is now embedded like a Markdown image. (#262)
- **A new note you keep empty under a name you typed shows up in the list.** A note named exactly "Untitled" with nothing in it stayed out of the notes list until the app restarted. (#262)
- **Phones 320dp wide show the notes grid in two columns.** The grid fell back to one wide column on small phones and at large display sizes; it now keeps two narrower columns down to about 290dp. The tablet's list pane beside an open note keeps one. This applies to the notes list, Locked notes and the trash. (#262)
- **Locked notes grid tiles are all the same height**, as in the notes grid. (#262)
- **The widget and search follow the notes list's sort.** After notes had been moved in Custom order, the home-screen widget and search results stayed in that order even when the list was sorted another way. Both now use the order the notes list uses. (#262)

## v2.77.0 - Custom note order, theme files and Traditional Chinese - 2026-12-10

This week: Markleaf speaks Traditional Chinese, notes can be put in an order of your own, and the app's colours can come from a theme file you import, export and edit. Export a note as one HTML file, unlock Locked notes with a pattern, give every note without a colour of its own a default one, read a trashed note in full before restoring it, and see each note's colour in the notes list. The formatting panel gains a Highlight button and shows the Markdown each row writes, row buttons can be dragged into place, and tags you already use can be inserted from a list. Fixed: a crash when selecting text in the preview, and text typed just before leaving a note could be lost. No new permissions; notes and their files are stored as before.

### Added
- **Traditional Chinese.** Markleaf, its first-launch notes, store listing, website and README are now in Traditional Chinese (繁體中文), the twelfth language. Devices set to Traditional Chinese (Taiwan, Hong Kong, Macau) get it; a mainland Chinese device keeps Simplified Chinese. A few of the newest strings were added after the translation and await a native speaker's check. Thanks to @AcideFluorhydrique for the translation. (#690, #691)
- **Your own note order.** The notes list's sort menu has **Custom order**. While it is on, long-press a note and tap **Move up** or **Move down** to move it past its neighbour, in the list and the grid, inside a tag group too. Pinned notes still come first. The first time you pick it, the order is the same as Newest first. The order is kept on this phone and in a full backup, not in a synced folder. Once you have moved notes, the home-screen widget and search follow that order too. Thanks to @uszymyszy for the idea. (#698)
- **A default colour for notes.** Settings → Appearance → **Default note color** gives every note without a colour of its own a background colour, in the editor and the notes list. A note's own colour still comes first, and removing it brings back the default. App colors, the default, changes nothing. The default stays on this phone; it is not written into the notes. Thanks to @uszymyszy for the idea. (#699)
- **Theme files.** Settings → Appearance → **Theme file** imports a small JSON file of Material 3 colours for light and dark mode, and **Colors** then offers **Custom theme**. **Export** writes the theme in use, or Markleaf green's own colours as a complete template to edit. A file with a misspelt colour name or a colour that isn't `#RRGGBB` is refused, with the place named. One theme at a time; a note's own colour still wins, and home-screen widgets keep their own colours. The format is described in `docs/THEME_FORMAT.md`. Thanks to @nichousha123 for the idea. (#679)
- **Export a note as HTML.** ⋮ → **Export as HTML…** saves the note as one `.html` file that opens in any browser and looks like the PDF export, with its images inside the file. A note with very many large images keeps the ones past the size limit as text, and a custom font isn't included. Thanks to @nichousha123 for the idea. (#657)
- **Unlock Locked notes with a pattern.** When you set or change the Locked notes passcode you can now choose **Pattern** and draw at least 4 dots on a 3×4 grid instead of typing a password. It is checked and limited exactly like a typed passcode. With TalkBack, a typed password is still the easier choice. Thanks to @nichousha123 for the idea. (#643)
- **Read a note in the trash.** Tap a note in the Trash to read all of it, with **Restore** and **Delete forever** at the top. Long-press still selects notes. Thanks to @nichousha123 for the idea. (#703)
- **A Highlight button.** The formatting panel has **Highlight** after Strikethrough. It wraps the selection or word in `==…==`, or removes the marks when it is already highlighted, and it can be put on the row above the keyboard too. It writes the theme's highlight colour; coloured highlights are still typed by hand. Thanks to @iJahangard for asking. (#608)
- **Insert tags you already use.** ⋮ → **Insert tags** in the editor lists the tags in your notes. Tick several and they are inserted at the cursor as `#a #b`; tags the note already has are ticked and greyed out, and nothing else in the note changes. Thanks to @nichousha123 for the idea. (#681)
- **Switch between list and grid from the notes list.** The ⋮ menu has **Show as grid** or **Show as list**, the same choice as Settings → Notes. Thanks to @nichousha123 for the idea. (#680)
- **See the Markdown each formatting row writes.** Every row of the formatting panel shows its syntax at the end, as the `/` menu already did: `#`, `- [ ]`, `** **`, `== ==`, and today's date in your date format. Thanks to @nichousha123 for the suggestion. (#667)
- **Drag the row's formatting buttons into place.** In the setting for formatting buttons on the row, long-press a button and drag it up or down. The arrows stay for TalkBack and switch access. Thanks to @nichousha123 for the idea. (#671)
- **A close button on the `/` menu.** The `/` quick insert panel has a × that closes it without inserting anything; the `/` you typed stays. It opens again at the next `/`. Thanks to @nichousha123 for asking. (#669)

### Changed
- **Note colours show in the notes list.** A note with a background colour fills its row or grid tile with that colour, with readable text. Selected and checked notes still show the selection colour. Thanks to @nichousha123 for the report. (#677)
- **Grid tiles are all the same height.** Each tile keeps room for two title lines and, with previews on, four lines of text, so tiles line up at any font size. Short notes leave some space empty. Thanks to @nichousha123 for the suggestion. (#674)
- **A line between pinned notes and the rest.** When the notes after the pinned ones have no heading of their own (Section headings off, or a sort other than Newest edits), a thin line separates them, and in the grid the other notes start on a new row. Thanks to @nichousha123 for the suggestion. (#665)
- **Extra blank lines show as space in the preview.** Each blank line past the first between two paragraphs or blocks adds a line of space, so sections you space out in the editor stay apart. The note's text and the exports are unchanged. Thanks to @nichousha123 for the report. (#658)
- **Duplicate keeps you on the list.** Duplicating a note no longer opens the copy. It appears in the list, and a message with **Open** takes you to it. Thanks to @nichousha123 for the suggestion. (#672)
- **The editor's ⋮ menu keeps the app's colours on a coloured note.** The page and its bars still take the note's colour. Thanks to @nichousha123 for the report. (#676)

### Fixed
- **Selecting text in the preview no longer crashes the app.** Dragging a selection handle past the edge of the screen while the note scrolled could close the app. A selection now stays inside one paragraph, list item or other block, so it can no longer span two. Thanks to @nichousha123 for the report. (#696)
- **Text typed just before leaving a note is saved.** Leaving the editor within a second of the last keystroke could drop those last characters. They are now saved on the way out; an empty new note is still removed. (#655)
- **The backup password fields keep their size under a tall keyboard.** The Back up everything dialog now scrolls instead of squeezing its password fields. Thanks to @nichousha123 for the report. (#675)

## v2.76.0 - Backups, tag groups and coloured notes - 2026-12-03

This week: back up every note, attachment and setting to one file (encrypted if you like) and restore it, fold the notes list into groups by tag, give a note its own background colour, and name notes yourself with a File name title rule that follows the file in a synced folder. Attach any file or record audio into a note, see Obsidian-style highlights (coloured ones too), comments and heading links, duplicate a note, lock it from the editor, pick dates with a date format of your own, and switch tags from a drawer on phones. Many editor options arrive, all off by default. Fixed: two crashes (formatting at the very start of a note, PDF export with many images), a blank row flickering when you start a note, the passcode field behind the keyboard, and a one-column grid on phones. No new permissions; a note without a colour or a name of its own is stored exactly as before.

### Added
- **Name notes yourself, and use the file name as the title.** Settings → Notes → Note title has a third choice, **File name**. Each note then gets a name field above its text, and the name shows at the top of Preview too. The name is not taken from the note's first line. In a synced folder that name is the file's name: rename the note and its file is renamed, rename the file on your computer and the note takes the new name, and a file you add is titled by its name, as Obsidian does. Characters a file name can't hold are left out as you type, and two notes can't share a name. A note you start on the phone keeps its first line as a name until you give it one. First heading stays the default, and switching back from File name retitles every note from its text, so the app asks before it does. Thanks to @ajmhp and @Jackson-Nickk for asking. (#429, #611)
- **Highlights and hidden comments, as in Obsidian.** `==text==` now shows as highlighted text in the preview, and the editor marks it the same way. `%%comment%%` is hidden in the preview, inside a line or as a paragraph of its own over several lines; the editor shows it greyed out, and PDF export leaves it out too. A backslash keeps them literal (`\=\=`, `\%\%`). A comment with a blank line inside it isn't hidden yet. Thanks to @iJahangard for the suggestion. (#608)
- **Wikilinks to a heading.** `[[Note#Heading]]` and `[[Note#^block-id]]` open "Note" instead of creating a new note with the whole link as its title, and count as a link to "Note" under Linked from. `[[#Heading]]` scrolls to that heading in the same note. A note whose title itself contains `#` still opens as before. Opening another note doesn't yet scroll to the heading. (#608)
- **A Preview button above the keyboard.** Turn on Settings → Editor → Show preview button above the keyboard, and Preview sits on the row with Undo, Redo and Aa, within reach of your thumb. The top bar keeps its button too. Off by default. Thanks to @nichousha123 for the idea. (#614)
- **Checked items can be struck through and moved to the bottom.** Two options under Settings → Editor, both off by default. *Strike through checked items* draws a line through a checked item's text in the preview. *Move checked items to the bottom* moves an item, with anything nested under it, to the end of its list when you check it in the preview or with the checkbox button; one Undo puts it back. This really changes the order of the lines in the note's file. A numbered list keeps its numbers in place, and items in a quote or callout stay where they are. (#616)
- **Choose how dates are written, and pick any date and time.** Settings → Editor → Date format sets what Today's date and `/date` insert: `2026-11-28` as before, with the time, the long form in the app's language (*Saturday, November 28, 2026*) with or without the time, or your own pattern such as `MMMM d, yyyy, EEEE, HH:mm`. A new **Pick a date** item, in `/` quick insert and the formatting panel, opens a date picker for any past or future day, and a time picker after it when the format has a time. (#617)
- **Coloured highlights.** A highlight can have its own colour in the preview, written either of the two ways Obsidian notes use: start it with a coloured circle, `==🔴 urgent==` (🔴 🟠 🟡 🟢 🔵 🟣 🟤), or use the HTML that Obsidian's highlighter plugins write, `<mark style="background: #FFB8EBA6;">text</mark>`. Before, the text between `<mark>` tags showed without any highlight. A plain `==text==` keeps the theme's highlight colour, which follows Material You. The text on a coloured band is black or white, whichever reads better. PDF export prints the colours too. The editor still shows every highlight in one colour. Thanks to @iJahangard for the idea. (#608)
- **Attach any file.** **Attach file**, in `/` quick insert and the formatting panel, takes any file, not only images: audio, video, PDFs, Word, Excel and PowerPoint documents. It is copied next to the note like an image and appears as a link with the file's name. Tapping the link in the preview asks which app should open it. An image picked this way still shows as an image. Attachments are copied to a synced folder with the note, and deleting a note forever deletes them. Thanks to @nichousha123 for the idea. (#620)
- **Record audio into a note.** **Record audio**, in `/` quick insert and the formatting panel, opens your phone's recorder app; when you stop, the clip is attached to the note so you can write the details underneath. Markleaf still doesn't ask for the microphone permission, so the recording is made by the recorder app and stays in it too. Markleaf keeps its own copy, which is deleted with the note. The item only appears when a recorder app on the phone accepts the request. Thanks to @nichousha123 for the idea. (#619)
- **A background colour for each note.** ⋮ → **Background colour** in a note picks its own colour: a swatch, sliders for hue, saturation and brightness, or a colour code such as `#FFF3B0`. The whole note takes it, its bars and menus included, with black or white text, whichever reads better. **Remove colour** puts the theme back. The colour is part of the note: in a synced folder it is a `markleaf_color` line in the note's header (or in the index beside the files), so it reaches your other devices, and notes without a colour are written exactly as before. The notes list doesn't show the colours yet. Thanks to @nichousha123 for the idea. (#618)
- **Formatting buttons of your own on the row above the keyboard.** Settings → Editor → Formatting buttons on the row puts buttons from the formatting panel, such as Checkbox, Heading or Strikethrough, after Aa, in the order you choose. They scroll along with your snippet buttons. None by default. Thanks to @nichousha123 for the idea. (#624)
- **Example words as hints.** With Settings → Editor → Show example words as hints on, Bold, Italic, Strikethrough, Inline code and Link with nothing selected insert only their marks, and the example word (*bold*, *label*, *target*…) is drawn in grey where you'll type. Typing replaces it, so there's nothing to delete, and the grey word is never part of the note, its search or its export. Off by default, which keeps the example words as text as before. Thanks to @nichousha123 for the idea. (#627)
- **Double-tap the preview to edit.** Settings → Notes → Double-tap the preview to edit switches a note from the preview to editing with a double tap anywhere on it. Off by default, because a double tap on text in the preview also selects a word. Thanks to @nichousha123 for the idea. (#622)
- **A close button on the formatting panel.** The panel that Aa opens has an ✕ in its top corner, for when you open it and decide not to insert anything. Tapping the note or Aa still closes it too. Thanks to @nichousha123 for asking. (#625)
- **Back up everything to one file, and restore it.** Settings → Sync & export → **Back up everything…** saves every note (archived and trashed ones too), its attachments and your settings in a single `.markleaf` file wherever you choose, such as your Downloads or a USB stick. Set a password and the whole file is encrypted (AES-256). Locked notes go in only with a password and once you enter your Locked notes passcode too; otherwise they are left out. **Restore from backup…** brings a backup back on this phone or a new one. It only adds: a note you already have keeps whichever copy was edited last, and nothing on the phone is deleted. Settings tied to this phone, such as the synced folder, stay as they are. If you forget a backup's password, it can't be opened. Thanks to @nichousha123 for the idea. (#623)
- **Choose the date under each note in the list.** Settings → Notes → Date in the list picks which date a row shows, **Last edited** as before or **Created**, and how it is written: the short *Today 10:24* / *3 days ago* form as before, `2026-11-30 10:24`, the long form with the weekday (*Monday, November 30, 2026 10:24*), or your own pattern such as `yyyy-MM-dd EEEE HH:mm`. Each choice shows how it would read now. The grid of note cards follows it too. Thanks to @nichousha123 for the idea. (#631)
- **Fold the notes list into groups by tag.** Turn on Settings → Notes → Group notes by tag, and the list becomes Pinned, Untagged, then one group for each tag, such as #work or #journal, each with its number of notes. Tap a group's arrow to open or close it. A tag's sub-tags (`#work/site`) count under it, and a note with two tags appears in both groups. To move a note to another group, change its #tag. You choose which groups are open when the list opens (Untagged by default) and the order of the tag groups; Pinned and Untagged always come first. Off by default. Thanks to @nichousha123 for the idea. (#632)
- **Switch tags from the list on a phone.** The **>** button left of "Notes" opens a drawer with All notes and your tags, the same list a tablet shows beside the notes. Tap a tag to filter the list; the drawer closes and the tag shows in the chip under the title. The drawer opens from the button only, because swiping in from the left edge is Android's Back gesture; Back closes it. Thanks to [@PriscillaOvO](https://github.com/PriscillaOvO) for the request. (#545)
- **Duplicate a note.** Long-press a note in the list and tap **Duplicate** to get a copy with the same text, tags, colour and attachments, opened and ready to edit. The copy has its own files, so deleting the original later doesn't break its images. Useful for a note you keep as a template. Thanks to @nichousha123 for the idea. (#645)
- **Locked notes as a grid.** With Settings → Notes → Notes list layout set to Grid, Locked notes shows its notes as cards too, in the same columns as the notes list. Thanks to @nichousha123 for the idea. (#644)
- **Lock a note from the editor.** ⋮ → **Move to Locked** in a note moves it to Locked notes without going back to the list. The note closes, and you open it again from Locked notes with your passcode. A note opened from there now shows a small padlock in the top bar. Thanks to @nichousha123 for the ideas. (#648, #646)

### Changed
- **Lines between the editor's bars and your text.** A thin line now sits under the editor's top bar and above the row over the keyboard, so they no longer run into the note, in light, dark and on a coloured note. Thanks to @nichousha123 for the suggestion. (#647)

### Fixed
- **Wrapped list items line up with their text.** In the preview, the second line of a long bullet, numbered or checklist item started under the bullet. It now starts under the item's first letter. Thanks to @mscheidemann for the report. (#606)
- **Formatting at the very start of a note no longer crashes the app.** In a note whose first line is empty, Bold, Italic, Strikethrough or Inline code with the cursor at the very start closed the app, and Heading or Checkbox changed the second line instead of the first. Thanks to @nichousha123 for the report and the crash log. (#626)
- **Exporting a note with many images to PDF no longer crashes the app.** The PDF page carried a full copy of an image for every place the note showed it, so twenty copies of one screenshot ran the app out of memory. Each image is now held once, however often it appears. Thanks to @nichousha123 for the report and the crash log. (#634)
- **No blank row flickers in the notes list when you start a note.** Tapping + showed an empty note in the list for a moment, and leaving it empty showed it again before it went away. A new note now appears in the list once you've written something in it, or given it a name. Thanks to @nichousha123 for the report and the recordings. (#633)
- **The Locked notes passcode field stays above the keyboard.** With a tall keyboard, the field and the Unlock button were hidden behind it. The unlock screen now sits in the space above the keyboard and scrolls when that space is short. Thanks to @nichousha123 for the report and the recording. (#642)
- **The notes grid shows two columns on phones.** On most phones the Grid layout showed one column of wide cards, because two cards didn't fit the minimum width. Cards can now be a little narrower, so a phone gets two columns. Thanks to @nichousha123 for the report. (#641)

## v2.75.0 - A notes list without section headings - 2026-11-26

This week: the notes list can drop its Pinned, Today, Yesterday and older headings and show one continuous list, and a wikilink opens its note even when the capitals differ. Undo after moving notes to the trash survives a quick visit to a note or Settings, the list writes times in your phone's 12- or 24-hour style, adding a table or callout inside a table no longer splits it, and deleting several notes forever from the trash happens all at once. No new permissions; notes are stored exactly as before.

### Added
- **A notes list without section headings.** Turn off Settings → Notes → Show section headings, and the list no longer splits into Pinned, Today, Yesterday, Past 7 days and Older: it's one continuous list in the order you sorted it. Pinned notes still come first and keep their pin. The headings are on by default, so the list looks as it always has unless you turn them off. Thanks to @bigasooo for the idea. (#600)

### Fixed
- **A wikilink opens its note even when the capitals differ.** Tapping `[[project brief]]` created a new, empty "project brief" note next to "Project Brief", although Linked from already counted the link as pointing to "Project Brief". It now opens that note. A title that matches exactly still comes first, and a link to a locked note still only says where the note is. (#602)
- **Undo after moving notes to the trash is still there when you come back.** Opening a note or Settings within the few seconds the Undo bar shows used to drop it for good. The notes list and the archive now show it again when you return, until it has run its course or you move other notes to the trash. (#262)
- **The notes list writes the time in your phone's 12- or 24-hour style.** A note edited today showed "Today 15:02" in the list but "3:02 PM" in Note information. Both now follow the phone's clock setting. (#262)
- **Adding a table or a callout with the cursor inside a table no longer splits that table.** With the cursor in a table's header row, the new block landed between the header and its `| --- |` row, and neither table showed as before. Inside a table, a quote or a code block, the new block now goes below that whole block. In ordinary text it still goes right below the line you're on. (#262)
- **Deleting several notes forever from the trash happens all at once.** Before, each note was deleted on its own, so if the app was closed partway, some of the picked notes were gone and the rest were still in the trash. (#262)

## v2.74.0 - Select several notes at once - 2026-11-19

This week: pick several notes and pin, archive, move to the trash, restore or delete them together, and get Undo after moving notes to the trash. Buttons on the row above the keyboard can move a line up or down, the archive can be sorted, and Note information shows when a note was created and last edited. The editor now follows your keyboard's auto-capitalization, a crash at the start of a note beginning with an empty line is fixed, and Markleaf targets Android 16. No new permissions; notes are stored exactly as before.

### Added
- **Move a line up or down with one tap.** Turn on Settings → Editor → Show move line buttons, and the row above the keyboard gets ↑ and ↓ beside Undo and Redo. Each tap swaps the line the cursor is on with the line above or below, so tapping ↓ three times moves it three lines down. Select several lines first and they move together. Each tap is its own Undo step. The buttons are off by default, so the row stays as it is unless you turn them on. Thanks to @uszymyszy for the idea. (#588)
- **Act on several notes at once.** Long-press a note and choose **Select**, or pick **Select notes** from the ⋮ menu, then tap the other notes you want. The bar at the top pins or unpins them, archives them, moves them to the trash or, under ⋮, selects every note shown or moves them to Locked notes. Pin pins them all if any of them is unpinned. Moving notes to the trash now shows **Undo** for a few seconds, also for a single note. The archive works the same way (Unarchive, Move to trash), and in the trash a long press starts the selection, so you can restore or permanently delete several notes in one go; deleting still asks first and says how many. Back or ✕ ends the selection without doing anything. Thanks to @jardrog for the idea. (#596)
- **Sort the archive.** The archive now has the same sort button as the notes list: newest or oldest edits first, title A to Z or Z to A, newest or oldest created first. It keeps its own choice, so sorting the archive doesn't change the order of your notes list. Each archived note also shows when it was last edited, as in the notes list. Thanks to @travelalpaca for the idea. (#592)
- **See when a note was created and last edited without leaving it.** Note information now starts with the note's dates, written out in full, for example "Created: Apr 2, 2025, 09:30". The time follows your phone's 12- or 24-hour setting. Thanks to @travelalpaca for the idea. (#593)

### Changed
- **Markleaf is now built for Android 16.** It targets API level 36, the level Google Play requires for app updates. It still installs on Android 8.0 and newer, nothing about your notes changes, and no permission is added. (#262)

### Fixed
- **Tab, Shift+Tab, Checklist and Callout no longer close the app at the very start of a note that begins with an empty line.** With the cursor before everything else in such a note, these four worked out the wrong line and the app closed. They now act on that empty first line. (#589)
- **The editor follows your keyboard's auto-capitalization.** The editor never asked the keyboard to capitalize, so a sentence's first letter stayed lowercase even with auto-capitalization turned on in the keyboard (seen with FUTO Keyboard, among others). The keyboard's own setting now decides: turn auto-capitalization off there if you don't want it in your notes. Thanks to [@gubacsiaronmate](https://github.com/gubacsiaronmate) for the report and the fix. (#580)

### Limits
- Adding or removing a tag on several notes at once isn't part of this. A tag is text inside each note, so it would mean rewriting every picked note and its file in your sync folder; it is left for later. (#596)
- Moving lines doesn't renumber a numbered list: an item keeps its number, as it would after a cut and paste. With the move buttons on, the row that appears when you select text may not fit link, italic and bold on a phone. They give way in that order so More options always fits, and all three are under More options. On a 360 dp phone the row keeps bold. (#588)

## v2.73.0 - Undo in the top bar and an Android 10 keyboard fix - 2026-11-12

This week: on a small screen with the formatting button off, Undo and Redo can move into the top bar and give back two lines of the note. On Android 10 and older, the editor now makes room for the keyboard and fills the screen again once it closes. Links to headings work in exported PDFs, and a new table's header cells come in your language. Smaller fixes cover inline code under the Monospace font, the callout button, TalkBack on sections with the same title, and named characters in HTML. No new permissions; notes are stored exactly as before.

### Added
- **Links to a heading work in exported PDFs.** A link like `[see Setup](#setup)` jumps to that heading in Preview, and now does the same in a PDF from Export as PDF…. Headings are named the way Preview and GitHub name them, so the same links work in all three. (#262)

### Changed
- **With the Monospace font, inline code has a light background.** When the body text is monospace, code no longer stands out by its typeface, only by its colour. Inline code in the editor and Preview now gets the same light background that code blocks have. With the other fonts, nothing changes. (#262)
- **Undo and Redo can move to the top bar.** If you turned off Show formatting button and have no snippet buttons, the row above the keyboard held only Undo and Redo, and on a small phone it hid two lines of your note. In that setup, Undo and Redo now sit in the top bar, the row is gone until you select text, and Table of contents and Note information move to the ⋮ menu. With the formatting button on, or with snippet buttons, nothing changes. Thanks to @uszymyszy for the idea. (#542)
- **A new table's header cells are in your language.** The table button and `/table` wrote `| Column 1 | Column 2 |` into the note whatever language the app was in. The header cells now use the app's language, for example `| Spalte 1 | Spalte 2 |` in German. Tables already in your notes are not changed. (#262)

### Fixed
- **On Android 10 and older, the editor makes room for the keyboard.** The keyboard covered the last lines of a note and the row with Undo, Redo and Aa, and on some phones the editor kept that space after the keyboard closed, so the note filled only the top half of the screen. The editor now shrinks when the keyboard opens and returns to full height when it closes. Android 11 and newer are unchanged. Thanks to [@memesflawless-sudo](https://github.com/memesflawless-sudo) for the report. (#578)
- **The callout button says why it does nothing.** Making a callout from a selection that already has one is refused, because nesting one callout inside another gives broken Markdown. The button used to do nothing visible; it now shows a short message saying the selection already has a callout. (#262)
- **TalkBack can tell apart collapsible sections with the same title.** Two `<details>` sections with the same summary, or two with none (both read as "Details"), were announced identically. Each is now also announced by its place among them, for example "Collapsed, 2 of 3". (#262)
- **HTML in a note shows any named character.** Inside raw HTML, such as a `<div>` block, Preview decoded only about a dozen names like `&amp;` and `&nbsp;`, and showed others like `&rarr;`, `&euro;` or `&frac12;` as typed. It now knows every HTML5 name, the same ones it already decoded in ordinary Markdown text. A name that isn't an HTML5 character still shows as written. (#262)

## v2.72.0 - Line spacing and Empty trash - 2026-11-04

This week's requests: a line spacing setting for the editor and Preview, an Empty trash button, an optional automatic clean-up of the trash, and PDF exports in the font you chose. The caret no longer flicks when the keyboard comes up, a new note's file name now follows the title you finish writing when Keep file names is on, and `#` inside code is no longer read as a tag. No new permissions; notes are stored exactly as before.

### Added
- **Line spacing.** A new setting under Settings → Editor: Compact, Normal (the default) or Relaxed. It sets how far apart lines sit in the editor and in Preview, together with Text size. Compact puts lines about 1.4 times the text size apart and fits more of a note on the screen; Relaxed puts them about twice the text size apart. In Preview, list items and paragraphs move closer together or further apart along with the lines inside them. Nothing changes until you pick an option. Thanks to [@uszymyszy](https://github.com/uszymyszy) for the request. (#561)
- **Empty trash.** The Trash screen has an **Empty trash** button at the top. It asks first and says how many notes will go, then permanently deletes every note in the trash, along with their attachments and, if a sync folder is linked, their files there. Thanks to [@stardomains3](https://github.com/stardomains3) for the request. (#566)
- **Delete notes from the trash automatically.** A new setting, Settings → Notes → **Delete from trash after**: Never (the default), 1 day, 7 days or 30 days. A note is deleted forever once it has been in the trash that long, with its attachments and its file in a sync folder. While a period is set, the Trash screen says so above the notes. (#566)

### Changed
- **Exported PDFs use your font.** Export as PDF… now sets the note in the font chosen under Settings → Editor → Font: Serif, Monospace, or your own font file. Sans prints as before. Code keeps its monospace font. Thanks to [@malekairmaroc7](https://github.com/malekairmaroc7) for the request. (#568)

### Fixed
- **The caret no longer jumps when the keyboard comes up.** To scroll a tapped line above the keyboard, the editor moves the caret one character and back, and that move showed: the caret flicked forward and back each time the keyboard opened. It is now hidden for that moment, so only the line moving into view is seen. Thanks to [@uszymyszy](https://github.com/uszymyszy) for spotting it. (#542)
- **With Keep file names on, a new note's file is named after the title you finished writing.** The file is created about a second after you start typing, and Markleaf used to keep the name it got at that moment, so a pause after "Gro" left a note titled "Groceries" in `Gro.md`. While you write a new note for the first time, its file name now follows the title. From the next time you open the note, the name stays as it is. (#429)
- **`#` inside code is no longer a tag.** A line like `#include <stdio.h>` in a code block, or `` `#fff` `` in inline code, used to add a tag called `include` or `fff` to the note. Code blocks (fenced with ``` or ~~~) and inline code are now skipped when tags are read, as they are when the editor colours code. (#262)
- **TalkBack reads the widget colour presets as choices.** In Settings → Appearance → Widget color → Custom, each preset swatch was announced only by its hex code. It is now a radio button that says whether it is the current colour, and the current one has a thicker ring on screen too. (#262)
- **Exporting a note with a very large image no longer fails.** A small image file can still be huge in pixels: a plain 10,000 × 10,000 PNG compresses to a few kilobytes. Export as PDF… used to put such a file into the page as it was, and printing could fail while drawing it. Images wider or taller than 2048 pixels are now scaled down first, like large photos already were. (#262)
- **Settings says when your snippet buttons couldn't be read.** If the stored list is damaged, or was saved by a newer version of Markleaf, the row above the keyboard shows no snippets. Settings → Editor → Snippet buttons used to show an empty list as if you had none, and the next snippet you added replaced the old ones without a word. It now says the saved list couldn't be read before you change anything. (#262)

### Limits
- Automatic deletion is checked when you open Markleaf or return to it, at most once a minute, not in the background, so a note can stay in the trash past its period until the app is next opened. A note in the trash with no recorded deletion time is never deleted automatically.
- Line spacing leaves code blocks, tables and the space around headings as they are. Like Text size, it doesn't apply to home-screen widgets or to files opened with Open file….
- A tag that appeared only inside code leaves a note when that note is next saved or imported. Until then it can still show in the tag list, and picking it lists no notes.

## v2.71.0 - Settings in six categories - 2026-10-29

Settings is reorganized into six categories, and this release gathers two weeks of requests: new notes that start with a heading, a copy button on code blocks, opening a search result on its match, a tag to open the list on, paragraph indents, and file names that stay as you set them. A line you tap near the bottom of a note no longer hides behind the keyboard. No new permissions; notes are stored exactly as before.

### Added
- **Start new notes with a heading.** A new switch, Settings → Notes → **Start new notes with a heading**, off by default. With it on, a new note opens with `# ` already typed, so the first line you write is a heading and becomes the note's title. The `# ` is not saved until you type, so a new note you leave untouched is still discarded, and existing notes are not changed. Thanks to [@PriscillaOvO](https://github.com/PriscillaOvO) for the request. (#544)
- **Copy button on code blocks.** Every code block in Preview, and in files opened from outside Markleaf, now has a header with its language (when the block names one) and a copy button. The button copies only the code, without the fences or the language label. Thanks to [@LILITHNCL](https://github.com/LILITHNCL) for contributing this. (#541)
- **Open the list on a tag.** Settings → Notes → **Open the list on** picks the notes the list shows each time you open Markleaf: All notes (the default), or one tag, such as #journal. If you switch to another tag while using the app, the next time you open Markleaf it starts on your chosen tag again. If that tag is renamed or deleted, the list shows all notes. On a phone, a filtered list shows the tag in a chip under the title; tap its ✕ to see all notes. Thanks to [@PriscillaOvO](https://github.com/PriscillaOvO) for the request. (#545)
- **Indent new paragraphs.** A new setting under Settings → Editor, off by default, for writing where each paragraph starts with an indent, as in Chinese. When it's on, pressing Enter on a line of text starts the next line with two full-width spaces (`　　`), and pressing Enter on a line that holds only that indent removes it. Headings, lists, quotes, tables and code blocks keep their usual behavior. Thanks to [@PriscillaOvO](https://github.com/PriscillaOvO) for the request. (#543)
- **Opening a search result jumps to the match.** Tap a note in Search and it opens with Find in note already holding your search term, on the first match, so you no longer type the term twice. The arrows in the Find bar step through the other matches, in the editor or in Preview, whichever the note opens in. If you searched for several words and the note doesn't contain them together, Find starts with the first of them that it does contain. Thanks to [@dr-donnerknispel](https://github.com/dr-donnerknispel) for the request. (#553)
- **Keep file names.** A new switch in the Sync Center, off by default. With it on, Markleaf names a note's file after its title once, when the file is created, and never renames it after that. A name you give the file yourself, in another app or with `mv` in a shell, stays as it is, and Markleaf keeps saving into that file. **Rename files to note titles** is hidden while the switch is on, since it would undo those names. A new [folder sync guide](docs/FOLDER_SYNC_GUIDE.md) explains how to use the same files from a computer with Syncthing and any Markdown editor. Thanks to [@jcesarap](https://github.com/jcesarap) for opening the request, and to [@Jackson-Nickk](https://github.com/Jackson-Nickk) for explaining the shell workflow behind it. (#429)

### Changed
- **Settings is a list of six categories, each with its own page.** Settings used to be one long scroll with a row of shortcuts above it, and on a phone most of those shortcuts were off the edge of the screen. It now opens on a search field and six rows: Appearance, Editor, Notes, Privacy & security, Sync & export, and About. Under each row is a short summary of its current settings, such as your theme or whether a sync folder is set. Tap a row to open its page, where related settings sit together under headings: fonts, text size and line width are now under Editor, and export is on the same page as sync. Press Back to return to the list. Search works as before, and a heading name such as "Lock" also finds its page. Picking a result opens the page that holds the setting, with that setting at the top. On a wide screen, such as a tablet in landscape, the list and the open page show side by side. The prompts that ask you to set a passcode for locked notes now open the passcode setting directly, and Back returns you to where you were. The settings themselves, and where they are stored, are unchanged.

### Fixed
- **A line you tap near the bottom of a note stays above the keyboard.** Tapping a line in the lower half of a note used to raise the keyboard over that line, and the view only caught up once you typed. The editor now scrolls the tapped line into view as soon as the keyboard is up. Thanks to [@uszymyszy](https://github.com/uszymyszy) for the report. (#542)
- **A file renamed outside Markleaf no longer becomes a second note when Note metadata is set to Beside the files.** Renaming a note's file in a shell (`mv`), a desktop editor or a file manager used to make the next sync import it as a new note, and the next save of the original wrote its old file back, leaving two notes and two files. Markleaf now recognizes a renamed file by its content and keeps it attached to the same note. (#429)

### Limits
- After you leave a page, TalkBack starts again from the top of the list, not from the row you opened.
- On a phone, the only way to filter the list by tag is still **Open the list on**; the Tags screen opens a search, as before. A tag drawer for phones is planned separately (#545).
- With **Indent new paragraphs** on, a list, heading or quote typed straight after an automatic indent stays indented and is shown as plain text. Delete the indent first to start one.
- Markleaf's preview shows each line on its own, but other Markdown apps may join lines that have no blank line between them.
- Search still lists each note once. Every match inside a note is reached through Find, not shown in the results.
- Find opened from a search closes when the screen rotates, like Find opened by hand.
- With **Beside the files**, a file renamed outside Markleaf is recognized only if its content is unchanged. A file renamed *and* edited before Markleaf next syncs, or renamed while you are editing that note in Markleaf, still arrives as a separate note. Renaming is always safe when metadata is kept **In the file**, the default. Unless **Keep file names** is on, the next save in Markleaf renames the file back to the note's title.

## v2.70.0 - Sort by creation date - 2026-10-15

Sort the notes list by when a note was first created, requested in #537. No new permissions; notes are stored exactly as before.

### Added
- **Sort by creation date.** The sort menu in the notes list now has **Newest created first** and **Oldest created first**. They use each note's original creation time, so editing an old note never moves it, which suits journals and other chronological notes. Pinned notes still stay on top, and like the other non-default sorts the list is flat, without Today/Yesterday sections. The default is unchanged (newest edits first). Thanks to [@PriscillaOvO](https://github.com/PriscillaOvO) for the request. (#537)

### Limits
- The list rows still show the last-edited time, not the creation time.
- Notes imported from a folder keep the creation time Markleaf recorded for them, which is not necessarily the file's own creation date.

## v2.69.0 - Snippet buttons - 2026-10-13

Your own insert buttons on the row above the keyboard, proposed in #424 and tracked in #436. No new permissions; notes are stored exactly as before.

### Added
- **Snippet buttons.** Settings → Markdown → Snippet buttons adds up to 10 buttons after `Aa` on the row above the keyboard. Each one inserts the Markdown you gave it where the cursor is. Write `{|}` where the cursor should land: `[[{|}]]` inserts `[[]]` with the cursor between the brackets, and without `{|}` the cursor goes to the end. A button shows the label you choose (up to 6 characters) or, left empty, the start of its snippet; TalkBack reads what it inserts. Reorder or delete them in the same place. There are none until you add one, so the row looks as it always has, and they appear whether or not "Show formatting button" is on. Settings search finds them under "snippet". Thanks to [@6r4f](https://github.com/6r4f) for the idea and the design worked out in #424. (#436)

### Limits
- The buttons show only while no text is selected, and a snippet replaces nothing: it doesn't wrap a selection.
- Snippets aren't in the `/` menu and have no keyboard shortcut.
- They are part of the app's settings, so they don't travel with exported notes or to another device.

## v2.68.0 - Search settings - 2026-10-13

A follow-up to the section shortcuts from v2.66.0, asked for in Discussions #517. No permission or storage-format changes.

### Added
- **Settings has a search button.** Tap the magnifier in the top bar and type: the results list every setting whose name, description or option labels hold all the words you typed, with the section each one is in. Settings named after the query come first. Tap a result and the page scrolls that setting to the top and moves focus to it, so TalkBack carries on from there. Section names work too ("Sync" lands on the sync heading). Case and Latin accents are ignored, so "theme" finds "Thème". Back or the close button ends the search and brings the shortcut row back. (#517)

### Limits
- Search reads the words already on the page in your language; there are no extra keywords. A setting is found by what it says, not by every word you might call it.
- The informational lines that aren't settings (the privacy statements, the version and app ID under App) are not results of their own; their section heading is.

### Fixed
- **Find in note keeps the keyboard where you left it.** Switching between Edit and Preview with Find open no longer flickers the keyboard, and coming back from Focus mode with Find open leaves the cursor in the note instead of moving it to the search field. (#262)
- **The update banner in the GitHub (sideload) build shows up at the top of the note list.** In the list layout it landed above the visible part of the list and only appeared if you scrolled up. It now sits under the app bar, like the conflict-copies banner. Store builds have no such banner. (#262)

## v2.67.0 - Conflict copies get a banner, and fewer false ones - 2026-10-07

A sync fix and a small addition, both from #434. No permission or storage-format changes.

### Fixed
- **Typing while Markleaf checks the sync folder no longer turns your own text into a "(copy from another device …)" note.** When the app comes back to the foreground it reads every file in the sync folder, which takes a while on a slow cloud provider. Each file was judged against your notes as they were when that check *started*, so a save you made in the meantime looked like another device's edit: the check copied in a version you had just written, and could put the note's earlier text back over your newer save. Each file is now judged against the note as it is when the check reaches it. (#434)

### Added
- **A banner on the note list while conflict copies are waiting.** It says how many there are and opens the Sync Center at the Conflict Center. It doesn't open anything by itself, and it goes away when the copies are deleted. (#434)

### Limits
- Copies made before this release stay until you delete them.
- A copy can still appear when a write to the folder is cut off partway, or when the note's file was last written before v2.51.0 and the write that replaces it doesn't finish. Both are the limits named in #434; neither loses text — the copy holds the older version.

## v2.66.1 - Settings shortcuts move TalkBack focus too - 2026-10-07

An accessibility fix for the section shortcuts added in v2.66.0. No permission or storage-format changes.

### Fixed
- **A settings section shortcut now takes TalkBack to the section.** The page scrolled to the section, but TalkBack focus stayed behind (on a device it went back to the top bar), so you had to swipe through the page to reach what you asked for. Focus now lands on the section's heading once the scroll ends, and a keyboard's focus follows the same way.

## v2.66.0 - Jump to a settings section - 2026-10-06

Settings is one long page, so it now has a row of shortcuts at the top. No permission or storage-format changes.

### Added
- **Section shortcuts in Settings.** A row of chips above the page (Appearance, Markdown, Notes & search, Privacy, Data, Sync, Open source, App) stays in place while you scroll, and tapping one brings that section's heading to the top. On a phone the row scrolls sideways. Every option stays where it was. Suggested in Discussions (#517).

## v2.65.1 - Find is ready to type, and comparisons stay in sections - 2026-10-06

Two small fixes from the hardening tracker (#262). No permission or storage-format changes.

### Fixed
- **Find in note puts the caret in its search field.** Opening Find, in the editor or in Preview, used to leave the field unfocused, so you had to tap it before typing. It now takes focus and brings up the keyboard straight away.
- **Text like `1 < 2 > 0` inside a collapsible section no longer loses its middle.** In Preview, a `<details>` section's text was cleaned of HTML by deleting everything from any `<` to the next `>`, so a comparison read "1  0". The same cleanup cut a tag short when an attribute held a `>`, and the rest showed on screen. Only real tags and comments are removed now; a bare `<` or `>` in your text stays.

## v2.65.0 - Today's note - 2026-10-06

One addition from Discussions. No permission or storage-format changes.

### Added
- **The new-note shortcuts can open today's note instead of a new one.** Settings → Notes & search → **New-note shortcuts open** now offers **Today's note**. It applies to the home-screen widget's + button, the New Note app shortcut and Android's Notes shortcuts (a stylus button, a Quick Settings or lock-screen shortcut). Each opens the day's note, titled with the date (for example `2026-10-06`), in the editor with the caret at its end and the keyboard up, so you can add a line straight away. The note is created the first time you use it each day, and a new day starts at local midnight. The default is unchanged: a fresh note every time. ([#481](https://github.com/jeiel85/markleaf-android/discussions/481), thanks @abinjoyal and @PaxonF)
  - A note counts as the day's note by its title. Renaming it, archiving it or moving it to the Trash means the next use starts a new one.
  - If the day's note is locked, the shortcut asks for the passcode first and then opens the note as usual, not at its end.
  - Markleaf still doesn't open over the lock screen; Android asks you to unlock first.
  - With folder sync, if another device's note for the day arrives after you started one here, you'll have two; the shortcut adds to the one edited most recently.

## v2.64.0 - Your own font - 2026-10-06

One addition from Issues. No permission or storage-format changes.

### Added
- **Write and read in a font of your own.** Settings → Markdown → Font now has a fourth choice, **Your font**. Tap it and pick a `.ttf` or `.otf` file with Android's file picker. Markleaf keeps its own copy inside the app and uses it for the whole app, editor and Preview included. Code blocks and inline code stay monospaced. Choose another file at any time with **Choose a font file**; the previous copy is removed. Nothing leaves your device, and no storage permission is needed. ([#510](https://github.com/jeiel85/markleaf-android/issues/510), thanks @ClockGen)
  - It takes one font file. Bold and italic are drawn from that file by thickening and slanting it, so a font that has its own bold or italic file will look rougher than in apps that load those files.
  - A file that isn't a TrueType/OpenType font, or one over 32 MB, is refused with a message, and your current font stays as it was.

## v2.63.5 - Zoomed Preview glides at full speed with animations reduced - 2026-10-06

No permission or storage-format changes.

### Fixed
- **On a phone with animations reduced or turned off, a flick on a zoomed-in Preview now glides at the speed you threw it.** The glide followed Android's animation speed setting (Developer options, "Remove animations" in Accessibility, and some battery-saving modes). At half speed it played twice as fast; with animations off it jumped to where it would stop in a single frame, so a flick looked like a sudden jump. Scrolling a note that isn't zoomed ignores that setting, which is why only the zoomed Preview felt wrong. The glide now does the same. (#500, thanks @kise82)

## v2.63.4 - Zoomed Preview glides the way you threw it - 2026-10-05

No permission or storage-format changes.

### Fixed
- **A flick on a zoomed-in Preview now glides along the line you threw it, the way a zoomed page in a browser does.** The glide slowed the up-down and sideways parts of a throw separately. A faster throw carries disproportionately farther, so the smaller part died early: a mostly upward flick with a slight sideways lean bent into a straight-up glide, and a diagonal flick covered less than half the sideways distance it should have. The glide now slows the whole throw at once and keeps its direction; when it reaches the side of the magnified note, it carries on up or down. How far and how fast a straight up-down glide runs is unchanged — it is Android's standard fling, the same one the unzoomed note uses. (#500, thanks @kise82)

## v2.63.3 - Zoomed Preview glides as far as the list does - 2026-10-04

No permission or storage-format changes.

### Fixed
- **A flick on a zoomed-in Preview now carries as far as the same flick on an unzoomed note.** The glide added in v2.63.0 measured how fast your finger was moving differently from the way Android's own scrolling does: it counted the moment you lifted as a sample, which reads a fast flick as a finger that was braking. A quick vertical flick glided about half as far as it should, and a sideways one often barely moved at all. It now measures the throw exactly the way the unzoomed list does. Sideways glides still stop at the edge of the magnified note, which is close by at low zoom levels. A finger that stops before lifting still stops the note where it is. (#500, thanks @kise82)

## v2.63.2 - The tablet keeps the note you had open - 2026-10-03

No permission or storage-format changes.

### Fixed
- **On a tablet, the note open beside the list stays open.** Rotating the tablet, opening Settings and coming back, or turning the tablet upright used to close it and leave "Select a note to view". Upright, most tablets are too narrow for the side-by-side layout, so the note now opens full-screen there instead; Back returns to the list. Going the other way — from upright back to landscape with a note open full-screen — still shows it full-screen, as before. Locking or trashing that note from the list now closes it in the side pane too, so a locked note never stays on screen past the passcode.
- **A `#` comment inside a code block no longer becomes a note's title.** A note that starts with a code block such as ```` ```bash ```` holding `# install the tools` was titled "install the tools"; the first heading outside the code block is used now. A note with no heading at all is still titled by its first line, which can be the code block's opening line. Existing titles update the next time the note is saved.

## v2.63.1 - Rotating keeps Preview for notes opened from the list too - 2026-10-02

No permission or storage-format changes.

### Fixed
- **A note opened from the list or from search now keeps its mode when you rotate the phone.** v2.63.0 was meant to stop a rotation from throwing you out of Preview, but a note you had just opened by tapping it still came back in the editor the first time the screen rotated, and Preview forgot its place. It now stays in the mode you were in, at the same place, including any `<details>` sections you had opened. (#499, thanks @kise82)

## v2.63.0 - Rotating keeps your place, and zoomed Preview glides - 2026-10-02

No permission or storage-format changes.

### Fixed
- **Rotating the phone no longer throws you out of Preview.** A note you were reading in Preview came back in the editor when the screen rotated, and Preview forgot how far you had scrolled. The note now stays in the mode you were in, at the same place, including any `<details>` sections you had opened. The reverse holds too: with "Open notes in preview" on, a note you had switched to Edit stays in Edit. The zoom level is not carried across a rotation. (#499, thanks @kise82)
- **Every second tap on a zoomed-in Preview was lost.** A tap on a link or checkbox worked, and the next one straight after it did nothing. Found while fixing #500.

### Added
- **Panning a zoomed-in Preview has momentum.** A quick swipe now keeps the note gliding and slows it to a stop, instead of halting the instant your finger lifts. It ends at the edge of the note, and touching the screen stops it. (#500, thanks @kise82)

## v2.62.0 - The editor highlights what Preview shows - 2026-10-01

No permission or storage-format changes. This completes the Markdown series started in v2.59.1.

### Changed
- **Live highlighting while you type now matches Preview.** Every task Preview draws a checkbox for is coloured in the editor too — indented sub-tasks, `* [ ]`, `1. [ ]` and tasks inside a quote, not only `- [ ]` at the start of a line. Code blocks fenced with `~~~` are styled as code, and so is a block whose closing fence you have not typed yet, as Preview reads it. `__bold__`, `***bold italic***`, `[[wikilinks]]` and bare web or email addresses are styled as well.

### Fixed
- **Text inside code is no longer styled as Markdown.** A `# comment` in a shell snippet came out heading-sized, and `**` or `_` inside a code block or an inline code span turned the text bold or italic. Inside code everything now stays plain code.

## v2.61.0 - Numbered tasks and links to headings - 2026-10-01

No permission or storage-format changes.

### Added
- **Numbered task lists.** `1. [ ] task` now shows a checkbox with its number, just as `- [ ] task` shows a plain one, and a tap in Preview ticks it in your note. Pressing Enter at the end of a numbered task starts the next one as `2. [ ] `; Enter on an empty one ends the list.
- **Links to headings in the same note.** A link like `[Setup](#setup)` scrolls Preview to the heading it names, using the same anchor names GitHub gives headings (lower-case, punctuation removed, spaces as `-`; a repeated heading becomes `setup-1`). It used to be handed to the browser, which could not open it. A heading inside a collapsed section is not scrolled to.

### Fixed
- **A task inside a quote can be ticked.** Preview drew a checkbox for `> - [ ] task`, but tapping it did nothing. The editor's checklist button now recognises numbered and quoted tasks as well.

## v2.60.0 - Links you can tap, and callout titles - 2026-10-01

No permission or storage-format changes. The Markdown library Markleaf uses (commonmark-java) moves from 0.24 to 0.30.

### Added
- **Bare addresses are links.** A web address (`https://…` or `www.…`) or an email address written straight into a note is now a link in Preview and in PDF export, as on GitHub. Tapping it opens it the way a written link does. An address inside code stays code, and punctuation at the end of a sentence stays out of the link. An address inside a wikilink (`[[www.example.com notes]]`) stays part of the wikilink.
- **Callout titles.** Words after the type on a callout's first line become its title, as in Obsidian: `> [!TIP] Before you start` shows *Before you start* where *Tip* would be. Find-in-note finds it.

### Fixed
- **Obsidian's fold marker no longer leaks into the callout.** `> [!NOTE]-` showed a stray `-` as the first line of the body. The marker is now ignored; the callout shows open, since Markleaf does not fold callouts.

### Changed
- **PDF export prints callouts as callouts.** They used to print as a quote starting with the literal `[!NOTE]`; they now print as a tinted box under their title (or the type's name), and `[[wikilinks]]` print as their words rather than in brackets.
- **Two library changes you may notice in existing notes.** A table no longer needs a blank line above it, which matches GitHub. And a table of more than a million cells is shown as plain text rather than parsed.

## v2.59.1 - Nothing in a note goes missing in Preview - 2026-10-01

Fixes only. No permission or storage-format changes.

### Fixed
- **A code block inside a quote or a callout now shows in Preview.** It used to render as nothing at all. Lists, headings and nested quotes inside a quote also keep their shape instead of running together (a quote holding `- a` and `- b` read as "ab"). A quote is now drawn with a bar down its left side, so everything it holds reads as one block.
- **Callouts show what is inside them.** A link in a callout is tappable again, and bold text, lists and code blocks keep their formatting. Inside the box, headings, links and checkmarks take the callout's own text colour, so they stay readable in every theme.
- **HTML in a note is shown as its text.** A `<div>`, a `<p align="center">` or a similar block used to vanish from Preview. Its text now shows (the tags themselves are not rendered), an `<img>` shows as the image, and `<br>` breaks the line, including inside a table cell, where `l1<br>l2` read as "l1l2". Comments, `<script>` and `<style>` stay hidden.
- **An image in the middle of a sentence is shown.** `see ![chart](a.png) below` showed only the word "chart"; the paragraph now splits around the image. The same goes for an image in a list item.
- **PDF export no longer prints front matter as a big heading.** The YAML block at the top of a note is left out of the PDF, as it is set apart in Preview.
- **A note that opens with `---` and never closes it keeps its text.** It is a horizontal rule followed by your text, in Preview and in PDF; it used to be read as unfinished front matter, and the text after it disappeared.

## v2.59.0 - Shortcuts on the Markleaf icon - 2026-10-01

One addition. No permission or storage-format changes.

### Added
- **Long-press the Markleaf icon for a new note or search.** Your launcher's menu on Markleaf's icon now offers **New Note**, which opens a blank note like the widget's + button, and **Search**, which opens straight on the Search screen. Like any app shortcut, either can be dragged onto the home screen. The menu appears once Markleaf has been opened after installing or updating it; how it looks, and whether you can drag entries out, depends on your launcher.
- **Optionally, your two most recent notes as well.** Turn on *Recent notes in app shortcuts* in Settings → Privacy to add the two notes you edited last. It is off by default, because a shortcut shows the note's title on the home screen and some launchers also include shortcuts in their search. Locked notes and notes in the Trash are never listed. If you dragged a note's shortcut onto the home screen and later lock it, move it to the Trash or delete it, the shortcut is greyed out, renamed *Unavailable* so its title is no longer shown, and opens nothing until the note is back. That happens the next time Markleaf is open, since that is where a note gets locked or deleted.

## v2.58.0 - Open the app right after it updates - 2026-09-30

This only changes the sideload APK from GitHub Releases. The store and F-Droid builds carry no new code and no new permission.

### Changed
- **An in-app update now ends on Android's "App updated — Done / Open" screen.** Until now, confirming an update from inside Markleaf closed the app the moment the new version was installed, and nothing came back: you had to find the icon again to reopen it. Markleaf now hands the verified APK to Android's own package installer the same way a downloaded APK is opened, so the installer stays on screen through the install and finishes with **Open**, which starts the new version. Nothing else changes — the download is still checked against the release's SHA-256 before the installer sees it, and only your tap on Android's own screen installs anything. The screen's wording and extra warnings (Play Protect, or a manufacturer's "unknown source" prompt) are the system's, and vary by device. One limit: the update *to* this version is still carried out by the previous version's code, so it closes the app the old way — **Open** appears from the next update on.

## v2.57.0 - Editing where you were reading - 2026-09-30

Two additions from Discussions, and a fix for something they shared with the widget and with sharing. No permission or storage-format changes.

### Added
- **Leaving Preview puts the caret where you were reading ([#464](https://github.com/jeiel85/markleaf-android/discussions/464)).** Switching from Preview to the editor used to open at the caret you left before you started scrolling, so finding a sentence to change in a long note meant scrolling to it a second time. If you scrolled the preview, the editor now opens with the caret at the start of the block at the top of the screen — a paragraph, list item, heading, table or code block — and keeps it in view when the keyboard comes up. If you haven't scrolled since you last left Preview (a short note, or a quick glance), the caret stays exactly where it was, so what you were typing isn't moved. The caret goes to the start of the block, not to a word inside it. Requested by [@sakakigaranko-sketch](https://github.com/sakakigaranko-sketch).
- **Markleaf can be your device's Notes app on Android 14 and later ([#481](https://github.com/jeiel85/markleaf-android/discussions/481)).** Android has a system-wide *Notes* role: the app it hands to the shortcuts that start a note, such as a stylus button or a Quick Settings tile. Markleaf now declares what that role asks for, so on a device that offers the role you can choose Markleaf in the system's default-apps settings, and those shortcuts open a new, empty note — the same one the widget's + button opens. It adds no permission and needs no network. Two limits. Not every device offers the role. And Markleaf does not open over the lock screen: from a locked device Android asks you to unlock first, because what would open is the whole app, notes list included. Requested by [@PaxonF](https://github.com/PaxonF).

### Fixed
- **Rotating the screen no longer repeats the request that opened Markleaf ([#483](https://github.com/jeiel85/markleaf-android/pull/483)).** Text shared into Markleaf was imported a second time each time the screen rotated, and a new-note shortcut — the widget's + button, and now the Notes-app action — sent you from the note you were writing to another blank one. A request that opens Markleaf is now acted on once. A rotation, a theme change, or Android restoring the app after closing it no longer repeats it — and with *Reopen last note on launch* on, no longer pushes the last note onto the screen you are on — while a new share that arrives with Markleaf already open is still imported. If App lock is on, a request that arrives while the app is still locked waits for you to unlock instead of being dropped when the screen rotates. Found in review of the Notes-app change.

## v2.56.0 - Images in PDF export - 2026-09-29

One export improvement. No permission or storage-format changes.

### Added
- **PDF export now includes a note's images ([#474](https://github.com/jeiel85/markleaf-android/issues/474)).** Images attached to a note were left out of *Export as PDF*. They are now embedded in the PDF, the same images the preview shows. Large photos are scaled down to print size, so a note full of camera photos still exports. The PDF has a memory limit, though: once the images reach about 24 MB in total (each repeat of an image counts again), the remaining ones print as their `![alt](path)` text, so a note with very many photos may not export complete. As in the preview, an image that isn't stored in Markleaf (a web address, for example) prints as its `![alt](link)` text, and nothing is downloaded to make the PDF. Requested by [@ClockGen](https://github.com/ClockGen).

## v2.55.0 - Widget colours of your own - 2026-09-29

A widget colour setting, a readability fix for callouts, and one widget repaint fix. No permission or storage-format changes.

### Added
- **Home-screen widgets can take a colour you pick ([#469](https://github.com/jeiel85/markleaf-android/issues/469)).** Settings → Appearance → Widget color now has *Custom* next to *App colors* (the default, which follows the Colors setting as before). Custom opens a picker with presets, hue / saturation / brightness sliders and a hex code field, and shows a preview. Both the Quick Note and Single Note widgets paint that colour in light and dark mode alike. The text switches between white and black, whichever reads better on your colour, and the Widget background opacity steps still apply on top. Custom colours need Android 12 or later; on older versions the option is shown but disabled. Requested by [@Violet-RM](https://github.com/Violet-RM).

### Fixed
- **Callout text is readable in Material You's monochrome palette ([#473](https://github.com/jeiel85/markleaf-android/issues/473)).** With a monochrome wallpaper palette, a *Note* callout in the preview had a dark fill in light mode and a light fill in dark mode, but its text stayed in the page's text colour, so it read dark-on-dark or light-on-light. Every callout type now draws its icon, label and text in the colour that belongs to its own fill. In Markleaf green the label is a slightly darker green than before. A link inside a callout keeps the app's link colour, so in the monochrome palette it can still be hard to see. Reported by [@blend0matik](https://github.com/blend0matik).
- **Switching widget colours back now repaints widgets that are already placed ([#469](https://github.com/jeiel85/markleaf-android/issues/469)).** Going from Material You (or, now, a custom colour) back to Markleaf green could leave a placed widget in the old colours until the launcher redrew it from scratch. The widgets now write their default colours back on every update.

## v2.54.0 - Widgets that let the wallpaper through - 2026-09-28

A widget setting, Markleaf in Android's per-app language list, and one sync fix. No permission or storage-format changes.

### Added
- **Markleaf now appears in Android's per-app language setting ([#470](https://github.com/jeiel85/markleaf-android/pull/470)).** On Android 13 and later, the system's *App languages* setting lists Markleaf with its 11 languages, so you can use Markleaf in one language while the rest of the phone stays in another. Before, the only way to change Markleaf's language was to change the whole phone's. Older Android versions are unchanged.
- **Home-screen widgets can let the wallpaper show through ([#469](https://github.com/jeiel85/markleaf-android/issues/469)).** Settings → Appearance → Widget background sets how opaque the Quick Note and Single Note widgets' card is: 100% (the solid card, and the default), 75%, 50%, 25% or 0%. It works with both Markleaf green and Material You, on every Android version Markleaf supports. The text keeps its colour at every step, so at low values it is up to your wallpaper whether it stays readable. The setting applies to all placed widgets at once, not per widget. Requested by [@Violet-RM](https://github.com/Violet-RM).

### Fixed
- **Notes with Windows line endings now get the protection against half-finished sync writes ([#470](https://github.com/jeiel85/markleaf-android/pull/470)).** The checksum v2.51.0 added to each file's header ([#434](https://github.com/jeiel85/markleaf-android/issues/434)) could never match a note whose text holds Windows-style (CRLF) line breaks, typically one imported from a file made on Windows. For those notes the fix did not apply, and a slow sync could still leave a spurious "(copy from another device …)" note. The checksum now ignores the line-ending style. Checksums already written for other notes keep their value.

## v2.53.2 - Saying what "Line width" does - 2026-09-26

A settings-text update. No behaviour, permission or storage-format changes.

### Fixed
- **Settings → Markdown → Line width now says what it does ([#465](https://github.com/jeiel85/markleaf-android/issues/465), [#466](https://github.com/jeiel85/markleaf-android/pull/466)).** The setting caps how wide the text column can grow (Narrow, Comfortable and Wide are 640, 800 and 960 dp). It applies to the editor in the tablet side-by-side layout and to the file viewer. An upright phone is narrower than every option, so on a phone all three looked the same, and the name alone read like line spacing. A short description under the options now says so in all 11 languages: it keeps lines from stretching on wide screens, nothing changes on an upright phone, and it doesn't change the spacing between lines. Thanks to [@ray4423](https://github.com/ray4423) for the report.

## v2.53.1 - Slovak, reviewed by a native speaker - 2026-09-24

A translation-only update. No behaviour, permission or storage-format changes.

### Fixed
- **The Slovak translation has been reviewed and corrected by a native speaker ([#458](https://github.com/jeiel85/markleaf-android/pull/458), [#461](https://github.com/jeiel85/markleaf-android/pull/461)).** [@padi-sk](https://github.com/padi-sk), who contributed Slovak in v2.53.0, went through the interface and the first-launch notes. Among the fixes: the text-size options now agree grammatically, the line-width setting is named correctly, several settings descriptions read more naturally, and the privacy screen's "100 percent local" line is worded properly. The palette keeps its name, *Markleaf green*, in both the chip and its description. First-launch notes are created only once, so an existing install keeps the notes it already has; everything else updates.

## v2.53.0 - Markleaf in Slovak - 2026-09-23

A new language and one editor fix. No permission or storage-format changes.

### Added
- **Slovak ([#453](https://github.com/jeiel85/markleaf-android/pull/453)).** The app interface and the first-launch starter notes were translated by [@padi-sk](https://github.com/padi-sk); the store descriptions, the README, the website and its privacy page followed, and the tablet demo clip has Slovak captions — bringing Markleaf to 11 languages. Markleaf follows your device language. Corrections from native speakers are welcome in [Issues](https://github.com/jeiel85/markleaf-android/issues).

### Fixed
- **Pressing Enter in a list no longer loses the new bullet or number with SwiftKey ([#447](https://github.com/jeiel85/markleaf-android/issues/447)).** After Enter continued a list, Microsoft SwiftKey could send its own earlier copy of the text a moment later, silently undoing the `- ` or `2. ` Markleaf had just added. Markleaf now recognises that stale copy and ignores it; ordinary typing and backspacing are unaffected. One narrow edge: removing the just-added marker in a single gesture right after Enter (a swipe-delete, for example) looks identical to that stale copy and is ignored the same way — deleting it again works. Confirmed with SwiftKey on a Galaxy S24; if another keyboard still drops the continuation, please report it. Reported by [@Akshaythorat376](https://github.com/Akshaythorat376).

## v2.52.0 - Turn a pasted list into a checklist - 2026-09-22

Two fixes from an issue-response pass: an editor convenience, and a data-safety fix for anyone syncing notes to a folder. No permission or storage-format changes.

### Added
- **Selecting several lines and tapping the checklist button now turns every line into its own item ([#446](https://github.com/jeiel85/markleaf-android/issues/446)).** A plain line becomes `- [ ] line`, an already-checked line toggles, and a blank line is left alone rather than becoming an empty item — so a list pasted in from elsewhere (a grocery list from a text message, one item per line) becomes a checklist in one tap. Previously only the first line of the selection was touched. Requested by [@Kamul-PL](https://github.com/Kamul-PL).

### Fixed
- **A note whose sync folder file was emptied elsewhere no longer gets permanently deleted just for being opened and closed ([#443](https://github.com/jeiel85/markleaf-android/issues/443)).** Leaving the editor on a blank note discards it — meant for a note you created and never typed into. An existing note whose file was cleared on another device or truncated by a sync client looked exactly the same from inside the editor, so it was discarded too: the note, its attachments and its file in the sync folder, with no trash step to undo it. Markleaf now checks whether the row's last confirmed write was an import rather than something typed during this visit before discarding it. A note that has never synced is unaffected. Found while working on [#428](https://github.com/jeiel85/markleaf-android/issues/428) and [#434](https://github.com/jeiel85/markleaf-android/issues/434).

## v2.51.0 - Synced changes reach the open note - 2026-09-20

Three fixes from one issue pass, all of them about long notes and the sync folder. **One storage-format change:** note files in a sync folder now carry a `body_sha256` line in their frontmatter header — see *Changed*. No permission changes.

### Added
- **A note you have open now picks up a version that arrives from the sync folder ([#428](https://github.com/jeiel85/markleaf-android/issues/428)).** The editor used to read its note once, so a change imported while you were looking at it only showed up after leaving the note and coming back. Two things it will not do: it never replaces what is on screen while you have unsaved typing — your edit wins and is saved as usual — and it never adopts a version that *empties* the note. Found by [@jcesarap](https://github.com/jcesarap), who tested the existing sync behaviour and correctly re-identified this as the real problem behind a request for sync-at-startup.

### Fixed
- **Pasting a very large Markdown note no longer freezes the editor ([#437](https://github.com/jeiel85/markleaf-android/issues/437)).** Live syntax styling now switches itself off for a note that would need more than 1,500 individually styled pieces of text, or that is longer than 100,000 characters. On the reporter's phone a 200,000-character Markdown paste took around 30 seconds and ended in "Markleaf isn't responding"; the same paste with styling turned off was instant. Plain prose keeps its styling at any length, because prose produces nothing to style. Reported and then measured across four file sizes by [@angelblackcoat](https://github.com/angelblackcoat). Scrolling inside a very long note is still slower than it should be — that is a separate limitation and is not fixed here.
- **An interrupted sync write no longer leaves a spurious "(copy from another device …)" note behind ([#434](https://github.com/jeiel85/markleaf-android/issues/434)).** When a write to a slow sync folder did not finish, the next sync pass could read Markleaf's own older file as though another device had edited it, and file a conflict copy next to your note. Markleaf can now tell its own unfinished write apart from a real outside edit, so that copy is not created. An edit made by another app is still imported exactly as before. Reported by [@ray4423](https://github.com/ray4423), syncing through rclone/RSAF over a slow link.

### Changed
- **Note files in a sync folder now carry a `body_sha256` line in their frontmatter header ([#434](https://github.com/jeiel85/markleaf-android/issues/434)).** It is a checksum of the note's own text, and it is what makes the fix above possible: without it, Markleaf's half-finished write and another app's edit are indistinguishable. Existing files gain the line the next time Markleaf saves that note — nothing is rewritten in bulk — and a file without it is read exactly as before. Other tools ignore frontmatter keys they do not recognise.

## v2.50.0 - Link notes and dates from the toolbar - 2026-09-20

Requested by [@6r4f](https://github.com/6r4f), who went looking for a way to link a note from the formatting toolbar and came up empty. No permission or storage-format changes.

### Added
- **Link to note and today's date in the formatting toolbar ([#424](https://github.com/jeiel85/markleaf-android/issues/424)).** The `Aa` panel now has rows for both, next to Markdown link — the same insertions `/wiki` and `/date` already made, now reachable without knowing to type `/` first.

### Fixed
- **The Single Note widget now renders bold, italic, strikethrough and inline code ([#438](https://github.com/jeiel85/markleaf-android/issues/438)), instead of showing the literal `**`, `*`, `~~` and `` ` `` markers.** Headings, lists, tables, images and fenced code still show exactly as typed — a home-screen widget can style characters within a line but can't lay out a real heading or table. Reported by [@Violet-RM](https://github.com/Violet-RM).

## v2.49.0 - Type in a monospace font - 2026-09-19

Body text can now use a monospace font, which keeps table columns and indent levels lined up. No permission or storage-format changes.

### Added
- **Monospace font option ([#432](https://github.com/jeiel85/markleaf-android/issues/432)).** Settings → Markdown → Font now offers Monospace next to Sans and Serif. It uses the system monospace font, so nothing is bundled, and it applies to the app's text as a whole — the editor, the preview and the screens around them — not only to notes. Sans stays the default, so nothing changes until you choose it. Code blocks were always monospaced and still are, which means they no longer stand out from the surrounding text while this is on.

## v2.48.0 - Take one project with you - 2026-09-19

You can now export notes for one tag without exporting your whole library. No permission or storage-format changes.

### Added
- **Export by tag ([#424](https://github.com/jeiel85/markleaf-android/issues/424)).** In Settings → Data, choose a tag and a destination folder. Markleaf writes each matching note as a separate Markdown file, including notes carrying a child tag such as `#project/alpha` when you choose `#project`. This does not create subfolders or export attachments. Requested by [@6r4f](https://github.com/6r4f).

### Fixed
- Bulk export now leaves Locked notes out ([#430](https://github.com/jeiel85/markleaf-android/issues/430)), matching the Locked space's privacy boundary. Archived notes remain eligible; Trash stays excluded.

## v2.47.0 - Pinch the preview in for a closer look - 2026-09-18

Requested by a low-vision reader who can see the screen but not comfortably at the existing text-size ceiling. No permission or storage-format changes.

### Added
- **Pinch-to-magnify on the preview ([#423](https://github.com/jeiel85/markleaf-android/issues/423)).** Two fingers now zoom the rendered note the way a browser or PDF viewer does — the exact layout you already have, magnified up to 5x, with no reflow: headings keep their size relative to body text, a table keeps its columns, line breaks don't move. Pan with one finger once zoomed in; pinch back out to return to normal size. This is separate from the Text size setting, which still controls the *unzoomed* size and reflows text to fit the screen width — pinch is for a closer look at the exact page, not a permanent size change. Links, checkboxes and text selection all keep working while zoomed, since the magnification is a visual transform over the same layout rather than a different one. Requested by [@kise82](https://github.com/kise82).

## v2.46.2 - The file viewer's links open your notes too - 2026-09-18

A follow-up to #414: the read-only file viewer left relative Markdown links unhandled. No permission or storage-format changes.

### Fixed
- **A relative `.md`/`.txt` link in the read-only file viewer now opens the note it names, instead of leaving Markleaf for a browser ([#414](https://github.com/jeiel85/markleaf-android/issues/414)).** `Open file…` and other ways of reading a file outside the app both reach this fix — the same lookup the editor preview already used (frontmatter id or sidecar entry, whichever sync mode is active) is now wired into the viewer too. A link naming a file with no matching note, a trashed or archived one, or one kept in Locked notes reports that rather than guessing. Verified against both sync metadata modes and on a device. A destination containing a space needs the standard `<...>` Markdown escape, for example `[link](<some note.md>)` — this is CommonMark's own rule for a bare, unescaped space in a link destination, not something specific to Markleaf. Reported by [@Jackson-Nickk](https://github.com/Jackson-Nickk).

## v2.46.1 - Find lands on the right letters - 2026-09-18

A fix for find and replace while editing. No permission or storage-format changes.

### Fixed
- **Find and replace in edit mode selected the wrong text in some languages.** The editor searched a lowercased copy of the note and used positions from that copy, but lowercasing can make text longer — the Turkish dotted capital `İ` becomes two characters. Every such letter before a match pushed the selection one character late, so Replace changed the wrong text, and a match near the end could reach past it. Matches now use the same comparison as find in preview, which never changes the note's length. Found while reviewing v2.46.0.

## v2.46.0 - Find what you are reading - 2026-09-17

Find in note is no longer limited to edit mode. No permission or storage-format changes.

### Added
- **Find in note in preview ([#417](https://github.com/jeiel85/markleaf-android/issues/417)).** The ⋮ menu offers Find in note in preview too. There it searches the text as the preview shows it, so a word written in bold matches without its asterisks and a link matches its label rather than its address. Every match is highlighted, the current one more strongly, and the previous/next buttons scroll to each one, including matches further down a long paragraph, table or code block. A match inside a collapsed `<details>` section is counted, and stepping to it opens that section. Replace stays in edit mode, because a replacement changes the Markdown source rather than the rendered text; switching between edit and preview closes an open search. Requested by [@ray4423](https://github.com/ray4423).

## v2.45.0 - Markleaf in Russian and Vietnamese - 2026-09-17

Google Play ratings started arriving from Russia and Vietnam, so Markleaf now ships in both languages. No permission, feature, or storage-format changes.

### Added
- **Russian and Vietnamese ([#418](https://github.com/jeiel85/markleaf-android/pull/418)).** The app interface, the first-launch starter notes, the store descriptions, the README, the website and its privacy page are all translated, bringing Markleaf to 10 languages. Markleaf follows your device language. The tablet demo clip on the website and README has Russian and Vietnamese captions too. These translations are new and not yet reviewed by native speakers — corrections are welcome in [Issues](https://github.com/jeiel85/markleaf-android/issues).

## v2.44.0 - Links between notes read the way you wrote them - 2026-09-17

Notes linked through the selected sync folder can now use readable labels. No new permissions or storage-format changes.

### Added
- **Named wikilinks and relative Markdown note links ([#414](https://github.com/jeiel85/markleaf-android/issues/414)).** `[[some-note.md|Some Link]]` displays “Some Link” and opens the note held by `some-note.md`. Standard `[Some Link](some-note.md)` links now open the same local note in preview. Both `.md` and `.txt` files work; external URLs keep opening in another app. Local paths resolve only to files directly in the selected notes folder. A missing file or unlinked folder does not create a note. Backlinks for filename-based links are not indexed. Reported by [@Jackson-Nickk](https://github.com/Jackson-Nickk).

## v2.43.1 - The timestamp follows your writing - 2026-09-16

Opening the keyboard and moving the caret should not make an untouched note look edited. No permission or storage-format changes.

### Fixed
- **A note's modification time now changes only when its text changes ([#410](https://github.com/jeiel85/markleaf-android/issues/410)).** Tapping into the editor can still trigger autosave, but an unchanged body no longer rewrites the note. If you edit and then undo all the way back to the text that was there when you opened it, the original modification time returns, even if the intermediate edit was already saved. Undo history lasts only while that editor is open, so this does not restore timestamps after closing and reopening the note. Reported by [@ray4423](https://github.com/ray4423).

## v2.43.0 - Collapsible sections, and empty notes clean up after themselves - 2026-09-15

Two independent changes, both reported by the same person. No permission or storage-format changes.

### Added
- **GitHub-style collapsible `<details>`/`<summary>` sections now render in Preview ([#403](https://github.com/jeiel85/markleaf-android/issues/403)).** They used to be silently dropped; now they appear as a tappable row that expands and collapses its body, matching GitHub's own two source forms — the blank-line form its docs recommend, and the compact no-blank-line form from the issue's own example. A `<details>` with no `<summary>` falls back to a localized "Details" label (8 languages). Collapsed sections still print and export to PDF in full, since paper has no tap. Nested sections and several sections back to back both work. An unclosed `<details>` runs to the end of the note instead of crashing it — everything after becomes part of that one section — and a stray closing tag with no matching `<details>` is dropped rather than shown as text. Reported by [@stacsk](https://github.com/stacsk).

### Changed
- **A note left with nothing in it is discarded instead of kept ([#405](https://github.com/jeiel85/markleaf-android/issues/405)).** Leaving the editor — back icon, system back, or switching to a different note — now removes a note that was never written into, or was typed into and then cleared back out completely. This only applies to a note in its ordinary state: explicitly moving a blank note to Trash, archiving it, locking it, or pinning it all still leave it exactly where you put it. Reported by [@stacsk](https://github.com/stacsk).

## v2.42.0 - The sideload build can update itself now - 2026-09-14

This only changes the sideload APK. Store and F-Droid builds carry no new code and no new permission — nothing about them changes with this release.

### Added
- **The sideload build can check for, download, and install updates without leaving the app (#397).** Turn it on in Settings → App — off by default. When a newer sideload release exists, a banner appears above your notes; tap it, then tap to download, and the app fetches the APK, checks its SHA-256 against the value published with the release, and hands off to Android's own install-confirmation screen. Markleaf never installs anything itself — that screen, and your tap on it, is the only thing that ever installs a new version. If the download or the check fails, you can retry or fall back to opening the release in your browser, same as before this release. This adds two permissions to the sideload APK only, `INTERNET` and `REQUEST_INSTALL_PACKAGES`; the store and F-Droid builds have neither, and this feature does not exist in their code at all.

## v2.41.1 - The keyboard sits under the note again - 2026-09-14

A band of empty screen stood between the keyboard and the note while you were editing. No permission or storage-format changes.

### Fixed
- **The keyboard no longer leaves a gap above the note in edit mode ([#398](https://github.com/jeiel85/markleaf-android/issues/398)).** The strip of dead space was exactly as tall as your navigation bar, and that was the bug: the editor reserved room for the navigation bar and then again for the full height of the keyboard, when the keyboard already covers the navigation bar. Android's own rule is to take the larger of the two, never the sum. The body now sits directly above the keyboard, the caret still stays above it while you type, and nothing changes with the keyboard closed. Preview was never affected. Reported by [@stacsk](https://github.com/stacsk).

## v2.41.0 - The lines you typed stay where you put them - 2026-09-12

Preview rejoined lines you had broken by hand, and the Material You widget read the Theme setting backwards. Both came from one report. No permission or storage-format changes.

### Changed
- **A line break you typed stays a line break in Preview ([#394](https://github.com/jeiel85/markleaf-android/issues/394)).** Markdown's own rule is that a single newline inside a paragraph is only a space, so a note written as several short lines came back as one flowing paragraph the moment you opened Preview. That rule is written for documents that get typeset afterwards; here the editor beside Preview shows exactly what you typed, so the line you broke was visibly gone. It is worst in Korean, Japanese and Chinese, where no space belongs between the characters at all and the join arrived as a gap in the middle of a sentence. A blank line still starts a new paragraph, with the wider gap it has always had, and headings still appear on one line in the outline. Reported by [@ray4423](https://github.com/ray4423).

### Fixed
- **The Material You widget no longer reads the Theme setting backwards ([#394](https://github.com/jeiel85/markleaf-android/issues/394), follow-up to [#375](https://github.com/jeiel85/markleaf-android/issues/375)).** Setting Theme to **Light** painted the widget darker than **Dark** did. The night colour came from the wrong end of the wallpaper palette — a pale accent where a deep one belonged — so the two swapped places on the home screen. Light is unchanged, and dark is now the darker of the two, as the setting says. Markleaf Green widgets are unaffected, and Material You still needs Android 12. Reported by [@ray4423](https://github.com/ray4423).

## v2.40.0 - Tables and callouts without typing the syntax - 2026-09-11

Two formats the app already understood were reachable only by a slash command. They are in the formatting panel now. No permission or storage-format changes.

### Added
- **Tables and callouts in the formatting panel ([#390](https://github.com/jeiel85/markleaf-android/issues/390)).** The sample notes show tables and `> [!NOTE]` callouts, and Preview has always rendered both — but the panel above the keyboard stopped at code blocks, dividers and images, so inserting either meant typing the Markdown by hand or knowing that typing `/` opens a quick-insert menu. Both now sit in the panel's **Blocks and media** group. A table goes in as its own block, so it renders as a table even when you tap the button in the middle of a paragraph, and tapping **Callout** with text selected turns that text into the callout instead of inserting an empty one. Reported by [@hawk1335](https://github.com/hawk1335).

## v2.39.0 - Copying out of the page you are reading - 2026-09-11

Preview mode was a dead end for anything you wanted to keep. Both halves of this came from one report. No permission or storage-format changes.

### Added
- **Preview text selects and copies ([#386](https://github.com/jeiel85/markleaf-android/issues/386)).** The rendered view used to be untouchable, so copying a sentence out of a note meant switching back to the editor and putting the keyboard up for it. Long-press any text in Preview to select it, then use the usual Copy toolbar. Reported by [@Bedz01](https://github.com/Bedz01).
- **Long-press a link to copy its address ([#386](https://github.com/jeiel85/markleaf-android/issues/386)).** Preview shows a link's label and never its target, so the address was reachable only by going back and reading the raw Markdown. A long press on a link now puts its address on the clipboard. Tapping still opens the link, and a drag that starts on one still scrolls the note. Reported by [@Bedz01](https://github.com/Bedz01).

## v2.38.0 - Linking a folder reads it - 2026-09-10

Choosing a sync folder now takes in the files that are already in it, instead of only writing your notes out.

### Fixed
- **Choosing a sync folder imports what is already there ([#372](https://github.com/jeiel85/markleaf-android/issues/372), reported in [#370](https://github.com/jeiel85/markleaf-android/issues/370)).** Linking a folder ran one direction: your notes were written out, the screen said how many, and the files already sitting in the folder waited for the next sync pass — **Sync now**, or leaving and reopening the app — with nothing on screen saying so. Point sync at a folder you already keep notes in and the visible result was a message about writing notes out and a list that did not contain your files. Linking now reads the folder as part of the same step and reports both directions.
- **A deeply nested note no longer closes the app ([#262](https://github.com/jeiel85/markleaf-android/issues/262)).** Opening a note in preview walked its structure one nesting level at a time with nothing stopping it, so a note with lists nested deeply enough — the kind a generator or another app can produce, well past anything typed by hand — ran the app out of room and closed it on the spot. The preview now renders as deep as it can and marks the cut with a `…` row, and a note deeper still is shown as plain text rather than not at all. Ordinary notes render exactly as before.
- **The home-screen widgets follow a folder sync ([#262](https://github.com/jeiel85/markleaf-android/issues/262)).** A note changed on another device and pulled in by folder sync reached Markleaf without the widgets hearing about it, so a widget could show the old text until Markleaf was next opened and left again. Both widgets now refresh as soon as a sync actually brings something in — and the same refresh follows an edit in the editor, which the recent-notes widget was missing.

### Changed
- **Markleaf asks before it adopts a folder full of files.** Reading a folder is also the moment its files become notes, and in the default metadata mode a small `---` header is written into each of them. When the folder holds files no note owns, you are told how many and asked first, with a pointer to the **Note metadata** setting — that setting is on the same screen, and linking is the last moment it can be changed without rewriting every file twice. A folder with nothing new in it asks nothing. Choosing **Beside the files** first leaves your files as plain text, and the dialog does not claim otherwise in that mode.

## v2.37.5 - Widgets follow your colours - 2026-09-09

The home-screen widgets are painted in the palette chosen in Settings instead of always being Markleaf Green.

### Fixed
- **The Colors setting reaches the widgets ([#375](https://github.com/jeiel85/markleaf-android/issues/375)).** Settings → Appearance → Colors chose the app's palette and nothing else: both widgets painted a hardcoded green, so a widget added while Material You was selected still came out Markleaf Green. They now take the wallpaper accent — the same colours the app itself uses, so a widget and the screen it opens match — and the text on them moves with the background instead of being decided by the launcher's theme. Choosing Markleaf Green leaves the widgets exactly as they looked before. Material You needs Android 12; below that the widgets stay green, as the app does. A widget already on the home screen repaints when the setting changes, with no need to remove and re-add it.

## v2.37.4 - The widget scrolls - 2026-09-08

The Single Note widget shows a whole note on the home screen instead of stopping where the widget does.

### Fixed
- **The Single Note widget scrolls ([#371](https://github.com/jeiel85/markleaf-android/issues/371)).** The note's body used to be drawn as a single block of text that was clipped at the widget's height, with no way to reach the rest. It is now a scrolling list, one row per line, so a long note can be read in place. Blank lines keep their spacing, a long line still wraps rather than being cut, and a note too long to hand over ends in a `…` row so a cut is visible rather than silent. Tapping the widget still opens the note — including the parts of the widget that are not rows, which a note with a blank body is made entirely of.

## v2.37.3 - Widgets ready on first launch - 2026-09-07

The note picker is ready even when you add a widget before opening Markleaf.

### Fixed
- **Starter notes are available from the widget picker ([#262](https://github.com/jeiel85/markleaf-android/issues/262)).** The first-run sample notes are now seeded when the launcher opens the single-note widget configuration screen, not only when `MainActivity` starts. Concurrent startup paths are serialized so the same notes cannot be inserted twice.

## v2.37.2 - Sync keeps up - 2026-09-06

Saving an external Markdown file as a note now mirrors it immediately when folder sync is enabled.

### Fixed
- **Save as note mirrors immediately ([#366](https://github.com/jeiel85/markleaf-android/issues/366)).** Notes created from the read-only file viewer are now written to the configured sync folder at the moment you choose **Save as note**. The mirror records its imported snapshot only after the write succeeds, so a later edit can retry if the provider is unavailable.

## v2.37.1 - Timestamps that stay put - 2026-09-06

External Markdown files remain read-only until you explicitly save them as notes.

### Fixed
- **External file timestamps are preserved on import ([#363](https://github.com/jeiel85/markleaf-android/issues/363)).** `Open file…` and shared Markdown files now capture the provider's original modification time before reading. Markleaf files retain their `created_at` and `updated_at` frontmatter; providers that expose only a modification time use it for both note timestamps. Markleaf never writes to the source file while viewing it.

## v2.37.0 - Take it back - 2026-09-05

The editor gets an undo. No permission or storage-format changes.

### Added
- **Undo and redo in the editor ([#360](https://github.com/jeiel85/markleaf-android/issues/360)).** Markleaf saves as you write, which until now meant a mistake was saved too: select everything, hit a key, and the note was gone with nothing to go back to. There are now **undo** and **redo** buttons in the row above the keyboard, next to the formatting control, and **Ctrl+Z** / **Ctrl+Shift+Z** (or **Ctrl+Y**) if you have a hardware keyboard. A destructive change — typing or pasting over a selection, a replace-all, deleting the lot — is a single undo step, so that case comes back in one tap. Ordinary typing collapses into runs and breaks at line ends, so undo walks back in sensible chunks rather than one character at a time. Whatever you restore is saved, the same as any other edit. The history covers the note you have open and is dropped when you leave it — Markleaf still keeps no version history on disk. Requested by [@iamgitcat](https://github.com/iamgitcat).

### Changed
- **The row above the keyboard now appears for undo alone.** With **Settings → Markdown → Show formatting button** off, the row used to be mounted only while text was selected. It now also mounts once there is something to undo, because otherwise turning that setting off would have left no way to reach undo by touch. With nothing typed yet, the row stays away exactly as before. The same applies while **Find in note** is open: the formatting controls still stand down there, but undo stays — a replace-all is the change most worth taking back.

## v2.36.1 - The splash catches up - 2026-09-02

A follow-up to the theme fix in v2.36.0, for the one place it could not reach. No permission or storage-format changes.

### Fixed
- **The splash screen follows your Theme setting ([#354](https://github.com/jeiel85/markleaf-android/issues/354)).** v2.36.0 stopped Markleaf flashing the wrong colour between the notes list and a note, but opening the app still showed a splash in the system's colour rather than yours — a white one on a light phone even with Markleaf set to Dark. It now matches from the first frame. If your Theme is **System**, nothing changes. Android 12 and later; below that the splash keeps following the system as before. Reported by [@gamersat678](https://github.com/gamersat678).

## v2.36.0 - A note on the home screen - 2026-09-02

A widget that shows one note's text, and a theme fix for anyone whose Markleaf disagrees with their system. No permission or storage-format changes.

### Added
- **Put one note on your home screen ([#351](https://github.com/jeiel85/markleaf-android/issues/351)).** A second widget, **Single Note**: you pick a note when you place it, and the widget shows that note's text. Tapping it opens the note. It sits alongside the widget you already have — the recent-notes list is untouched, and you can place either or both. The text is shown as you typed it, Markdown and all, because a home-screen widget can only draw plain text. Notes in the **Locked** space are never offered, and a note moved into Locked after you chose it stops showing its text. Requested by [@ray4423](https://github.com/ray4423).
- **Each widget picks its own text size ([#351](https://github.com/jeiel85/markleaf-android/issues/351)).** Placing a Single Note widget offers Small, Medium, Large and Extra Large for that widget alone, so two widgets on the same home screen can be sized differently. The editor's own **Text size** setting is unaffected. Requested by [@ray4423](https://github.com/ray4423).

### Fixed
- **The Theme setting no longer flashes the wrong colour ([#354](https://github.com/jeiel85/markleaf-android/issues/354)).** With **Settings → Appearance → Theme** set against your system's dark-mode setting — a dark Markleaf on a light phone, or the reverse — moving between the notes list and a note flashed the system's background colour for the length of the animation. The theme reached the app's own screens but not the window underneath them. Both now change together. Reported by [@gamersat678](https://github.com/gamersat678).

## v2.35.0 - Make it yours - 2026-08-31

Two appearance settings, both requested from outside the project. No permission or storage-format changes.

### Added
- **Choose how Markleaf looks in the dark ([#345](https://github.com/jeiel85/markleaf-android/issues/345)).** Markleaf used to follow your system's dark-mode setting and nothing else. **Settings → Appearance → Theme** now lets you pick **System** (the old behaviour), **Light**, or **Dark**, so you can keep the app light while the rest of your phone is dark, or the other way round. Requested by [@gamersat678](https://github.com/gamersat678).
- **Make the text bigger or smaller ([#346](https://github.com/jeiel85/markleaf-android/issues/346)).** The editor and the Markdown preview now honour a text-size setting of their own: **Settings → Markdown → Text size** offers Small, Medium, Large, and Extra Large. It scales the body text, the headings, and the footnote references, and because the checkbox glyphs and the link tap targets ride on the text, they grow with it too. The default is Medium, so nothing moves unless you ask. Requested by [@gamersat678](https://github.com/gamersat678).

## v2.34.1 - The two big files, taken apart - 2026-08-28

A housekeeping release. The two largest source files in Markleaf were split into the parts they were already made of, so that changing them from here is safer than it was. Nothing you can see is different from v2.34.0 — the same screens, the same behaviour, the same files on disk. No feature, permission, or storage-format changes.

### Internal
- **The folder-sync file and the editor screen were split along seams they already had ([#343](https://github.com/jeiel85/markleaf-android/pull/343)).** `NoteFolderMirror.kt` (1,232 lines) became five files — writing to the folder, importing from it, finding a note's file, deciding which side wins, and the metadata mode — behind a facade that keeps every existing name and signature, so nothing that calls it had to change. `EditorScreen.kt` (1,651 lines) gave up 515 lines of text helpers, the find bar, the suggestion rows and its two dialogs. The code moved; none of it was rewritten.
- **The move was checked line by line rather than by eye, and that is how one lost guard was caught.** Comparing every function against the old file turned up six folder listings that had quietly dropped their "this is a file, not a directory" check along the way. A *directory* named `Plan.md` — the kind an external sync client leaves behind — would have been read as a note, and in metadata-free mode deleted along with everything inside it. The check now lives in one place where it cannot be separated from the filename rule again, and a test fails without it. This never reached a released version: the defect was introduced and repaired inside the same change.

## v2.34.0 - Nested lists, and the space between things - 2026-08-28

Everything here came out of one question asked in Discussions: is it by design that the preview renders quite flat? It was not. No permission or storage-format changes.

### Fixed
- **Nested list items are rows of their own again ([#339](https://github.com/jeiel85/markleaf-android/issues/339)).** The preview built each list row out of the whole item, including everything nested underneath it, and ran the text together with no separator — so a `- top item` with a nested `- nested item` rendered as the single bullet `top itemnested item`. Checklists had it worst: a nested `- [ ] task` never became a row at all, so it had no checkbox of its own, no visible done state and nothing to tap. Every item is now its own row at its own indent, with its own marker, at any depth, and tapping a nested checkbox flips exactly the line it came from. A second paragraph, a quote, a table or a rule written underneath an item becomes its own row too. Reported in [discussion #338](https://github.com/jeiel85/markleaf-android/discussions/338) by [@Stephane-30](https://github.com/Stephane-30).

### Changed
- **The preview has a vertical rhythm ([#340](https://github.com/jeiel85/markleaf-android/issues/340)).** A blank line in your Markdown used to render as nothing at all, which left two paragraphs sitting closer together than two lines of the same paragraph — the reason the preview read as squashed rather than merely plain. Paragraphs now stand clearly apart, headings have real space above them (suppressed at the very top, so a note that opens with a heading does not open with a gap), and list rows indent by how deeply they are nested. A list whose items you separated with blank lines is spaced out now as well, the way every other Markdown renderer treats it, instead of being drawn exactly like a compact one.

## v2.33.0 - A language, and a row you can take back - 2026-08-23

Both changes arrived from outside the project: a complete Croatian translation, and a discussion about what sits above the keyboard while you write. No permission or storage-format changes.

### Added
- **Markleaf speaks Croatian ([#329](https://github.com/jeiel85/markleaf-android/pull/329)).** The interface, the six starter notes and the store listing are all translated, which makes Croatian the eighth language and the first outside contribution complete enough that nothing falls back to English. The README and the landing page are translated too. Contributed by [@anotherus3r](https://github.com/anotherus3r).
- **The formatting button can be turned off ([#331](https://github.com/jeiel85/markleaf-android/issues/331)).** With nothing selected, the `Aa` button sits on an otherwise empty row above the keyboard — a handle for the formatting panel, and for anyone who writes Markdown by typing it, a strip of screen that never does anything. **Settings → Markdown → Show formatting button** turns it off and the row goes with it. It stays on by default, so nothing moves unless you ask. What does not go away: select some text and bold, italic and link appear exactly as before, because selecting is how you ask for them, and `/` quick insert and the hardware-keyboard shortcuts are untouched either way. Requested in [discussion #328](https://github.com/jeiel85/markleaf-android/discussions/328) by [@NatJoe64](https://github.com/NatJoe64).

## v2.32.6 - The whole leaf - 2026-08-15

One fix, and it came from outside the project. No feature, permission, or storage-format changes.

### Fixed
- **The launcher icon is no longer clipped by your launcher ([#318](https://github.com/jeiel85/markleaf-android/pull/318)).** Android composes the app icon from layers and then cuts them to whatever shape your launcher uses — a circle, a rounded square, a squircle — which means the artwork has to stay inside a smaller area than the canvas it is drawn on. Markleaf's leaf had been running past that area since the icon was drawn, so launchers had been quietly cutting the tip off. The leaf is now scaled to sit inside it, and the markdown `#` veins keep the weight they have in the themed (monochrome) version, so turning themed icons on no longer changes how heavy the mark looks. Contributed by [@ThatOneCalculator](https://github.com/ThatOneCalculator).

## v2.32.5 - Notes that stay one note - 2026-08-14

Five fixes from auditing the parts of sync and the editor that had never been tested, and one of them was losing data. No feature, permission, or storage-format changes.

### Fixed
- **An interrupted folder conversion no longer duplicates your notes (#262).** Switching a synced folder to metadata-free mode rewrites every file, and if that pass was interrupted — the app killed, the phone out of battery — the files it had already converted carried nothing that identified them, so the next sync brought them back as second copies of themselves. The conversion now records what each file is *before* it touches it, and stops rather than starting if it cannot.
- **Saving to a metadata-free folder no longer scans the whole folder twice (#262).** Every autosave walked the folder to find the note's file and again to find the index, so a folder of a thousand notes paid for both once a second while you typed. It now goes straight to the file it wrote last time, re-checks that it is still the right one, and falls back to the scan when anything has moved.
- **The jump control appears for notes that are long on screen (#262).** A note earned the jump-to-end control by the number of lines in its source text, so forty short lines got it while five paragraphs that wrap into sixty screen lines did not. It now takes whichever is larger — the source lines, or an estimate of the lines the note actually fills — so both kinds of long note get it and short notes still get neither.
- **"Where I left off" clears its saved positions when you turn it off (#262).** The positions it recorded stayed in the database until each note was deleted. They were never shown or synced, but keeping them for a setting no longer in use was not the promise; turning the setting off now removes them.
- **Changing which line becomes a note's title always finishes (#262).** Switching the title rule rewrites every stored title, and if that pass was interrupted — the app killed while it ran — the new rule was already selected while part of the list still carried titles from the old one, with no way to finish it but toggling the setting away and back. The switch now records that a pass is owed in the same write that selects the rule, and resumes it the next time Settings opens. A pass that has just finished can also no longer be started a second time.

## v2.32.4 - A tidier trash bin - 2026-08-13

Two trash-screen refinements, both found while reviewing the previous release's fix. No feature, permission, or storage-format changes.

### Fixed
- **Trash rows keep their place (#262).** The trash list was the last list in the app whose rows had no stable key, so the list tracked them by position — restoring or deleting a note could leave the wrong row briefly visible or animate oddly. Rows are now keyed by note id, the same treatment every other list already gets.
- **Restore and Delete are slimmer (#262).** The two actions were filled buttons, which on a narrow phone with a long localized label (German "Wiederherstellen", for instance) left the title almost no room. They are now text buttons — the standard Material 3 shape for list-row actions — so the title keeps more space while both actions stay fully visible and tappable.

## v2.32.3 - Trash actions that stay within reach - 2026-08-13

One trash-screen layout fix, reported with screenshots against an F-Droid install. No feature, permission, or storage-format changes.

### Fixed
- **Recover and Delete stay visible for long titles (#298).** In the trash bin, a note's title shared a row with the Recover and Delete buttons but had no width limit, so a long title measured across the whole row and pushed both buttons past the right edge of the screen — reported as buttons that "are either not present at all or are elongated", hard to hit without recovering a note by mistake. The title now takes only the room the buttons leave and ellipsizes when it runs out, the same treatment every other list in the app already gives its titles.

## v2.32.2 - Quoted lines and rules you can actually read - 2026-08-05

Two editor colour fixes, both found by measuring rather than by report. No feature, permission, or storage-format changes.

### Fixed
- **Blockquotes and horizontal rules follow your theme (#262).** Both were drawn in a fixed grey that could not know which theme was on. Against the light page that measured 3.4:1, under the 4.5:1 contrast text needs to stay comfortably readable — a quoted line or a `---` rule faded into the paper instead of receding from it. They now take the same muted tone the editor already gives its other structural marks: 8.9:1 on light, 10.1:1 on dark. A quoted paragraph still sits back from body text; it just no longer disappears.
- **The locked view-mode badge reads on a light top bar (#262).** Long-pressing the view toggle locks a note into preview and turns that icon amber. The amber measured 2.6:1 against the light top bar, under the 3:1 an icon needs to register as a signal. Light backgrounds now get a deeper amber and dark ones are unchanged, and the choice is made from the bar's own brightness rather than a theme setting — so it also holds under *Material You*, where the background comes from your wallpaper.

## v2.32.1 - A caret you can see in the dark - 2026-07-27

One editor fix, reported against an F-Droid install. No feature, permission, or storage-format changes.

### Fixed
- **The text cursor follows your theme instead of staying black (#283).** The note editor is the one field in Markleaf that draws its own caret, and it never named a colour, so it kept the framework default: opaque black. On a dark background that put a black bar on a near-black page — hard to find in both *Markleaf Green* and *Material You*, and at odds with the drag handle right beside it, which was themed all along. The caret now takes the theme's accent colour, the same one the search field and the dialogs use: the light green under dark *Markleaf Green*, and your wallpaper's tone under *Material You*. Light themes keep a dark caret, and nothing else about the editor changed.

## v2.32.0 - Two ways to arrange your notes - 2026-07-25

Both additions came from the same reporter, and both are choices rather than replacements: your list keeps its shape and your notes keep their titles until you say otherwise. No permission or storage-format changes.

### Added
- **See your notes as a grid (#279).** **Settings → Notes & search → Notes list layout** now offers *Grid* alongside the one-column *List*, which stays the default. Grid lays the same notes out as cards, in as many columns as the screen fits — two on a phone, more on a tablet, and it narrows correctly in the tablet's list pane beside the editor. Everything else about the list is unchanged: the Today / Yesterday / Pinned sections still group your notes, long-pressing a card still opens pin / archive / lock / trash, and *Show note previews* still governs whether the excerpt and edit time appear.
- **Choose which line becomes a note's title (#280).** Markleaf took the title from the first Markdown heading *anywhere* in a note, so a note that opened with a paragraph and had a heading further down was titled by that heading — the same note, retitled by an edit ten lines below the top. **Settings → Notes & search → Note title** now offers *First line*, which always uses the first non-empty line and strips the `#` markers if that line happens to be a heading. *First heading* remains the default, so nothing is renamed unless you switch. Switching retitles the notes you already have — leaving their edit times, and therefore their order, untouched — and *Sync Center → Rename files to note titles* brings a sync folder's filenames along.

## v2.31.0 - Your notes, without Markleaf's bookkeeping in them - 2026-07-24

One opt-in change to how sync stores its bookkeeping, and one fix for text that was Korean in every language. No permission changes, and the storage format is unchanged unless you turn the new option on.

### Added
- **Keep note metadata beside your files instead of inside them (#216).** Markleaf writes a small `---` header at the top of each synced file, holding the id that links the file to its note. **Settings → Multi-device sync → Note metadata** now offers to keep that in a hidden index file instead, so your `.md` files contain only what you wrote. Switching converts the whole folder in one go, and switching back restores every header exactly as it was — your note text is never altered either way. Two things to weigh before turning it on: renaming a file outside Markleaf can break its link to the note, and a folder copied without its index loses each note's created date and pinned state. The header remains the default.

### Fixed
- **The sync "last synced" time is no longer Korean for everyone (#255).** Settings and the Sync Center both built that label out of hardcoded Korean, so a German, English, Spanish, French or Japanese device read "Last synced: 3시간 전". The Conflict Center's "Updated:" prefix had the same problem in English. All of it now comes from the translations, and Korean output is unchanged.

## v2.30.0 - Finding your place in a long note - 2026-07-23

Three additions, all from one conversation about notes that have grown long. No permission or storage-format changes.

### Added
- **The heading outline has a screen of its own (#215).** The list of a note's headings was a section inside the "Note information" sheet, sharing one scroll with the statistics and the backlinks — so on the long notes that actually need an outline, it got whatever height was left. It is now a full screen, reached from its own button in the editor's top bar rather than from under "information". Every entry is drawn at the same size, with indentation as the only thing showing the level: the old list varied both, which made it read as noise rather than structure. Tapping a heading while you are editing now moves the cursor to it and leaves you in the editor — it used to flip the note into reading view to scroll there, discarding whatever you were in the middle of.
- **Choose where a note opens (#214).** **Settings → Notes & search → Open notes at** offers *Top*, *Bottom*, or *Where I left off*. Top stays the default, so nothing changes unless you ask it to. Bottom suits a note you only ever add to. *Where I left off* remembers each note's position separately — in the app's own database, never written into your files, and only recorded while that option is selected.
- **A jump to the other end of a long note (#214).** On notes past about forty lines, a small button appears at the bottom right that takes you to whichever end you are further from, in both the editor and reading view. It is not tied to the setting above.

## v2.29.1 - A rule inside a metadata header stays put - 2026-07-23

One sync fix. No feature, permission, or storage-format changes.

### Fixed
- **A metadata header holding an indented `---` no longer spills into the note (#234).** Markleaf ended the header at the first line reading `---`, even one indented inside a multi-line value — the shape Obsidian and similar tools use for a long description. Everything below it, up to and including the real closing line, was read as note text: entries that came after, such as `tags`, never registered as metadata at all, and a stray `---` was pasted into the note. The next sync wrote that arrangement to the file and the pass after read the mangled result back, so it worsened with every save. Markleaf now ends the header only on a line that starts at the left margin, and a header written with a trailing space still closes as before.

## v2.29.0 - Check things off from reading view - 2026-07-23

One feature and three fixes, two of them for text that could go missing. No permission or storage-format changes.

### Added
- **Tap a checkbox in reading view (#219).** A checklist shown in Preview drew a checkbox that did nothing — ticking an item meant going back to the editor and changing the `[ ]` by hand. The checkbox is now the control: tap it and the note changes underneath. Only the box responds, so pressing and holding the item text to select it still works. Paired with the "open notes in preview" setting from v2.28.0, this is the difference between a checklist you can use and one you can only read.

### Fixed
- **A note that opens with a horizontal rule keeps its text (#222).** `---` starts a Markdown rule as readily as it starts a metadata header. A note whose body began with a rule and carried a second one further down had everything between them read as a header and dropped on the next sync, with nothing to warn you. Markleaf now checks whether what sits between the two lines actually looks like metadata, and leaves it as text when it does not.
- **Frontmatter written by other tools survives (#226).** Markleaf keeps metadata it does not recognize, so tags and aliases from Obsidian and similar apps come back out unchanged. That only held for entries that fit on one line: the indented list Obsidian writes tags in by default was read as an empty key, and its items were erased on the first save. Everything Markleaf does not recognize is now carried back out exactly as it was found — nested entries, comments and quoting included.
- **Settling a sync conflict no longer moves a note you never edited (#222).** When a note and its file had both changed, Markleaf recorded the resolution by bumping the note's edit time, which pushed it to the top of the recently-updated list as though you had just worked on it. The resolution is now recorded separately, and the note keeps the time you last actually edited it.

### Performance
- **Saving no longer gets slower the more notes you keep (#222).** Every auto-save looked for the note's file by opening each file in the sync folder in turn to read its header. At a few hundred notes that search was most of what a save cost. Markleaf now remembers which file belongs to which note and goes straight to it.

## v2.28.3 - Long note headers are left alone - 2026-07-23

A follow-up to v2.28.2, for a case that release made worse. No feature, permission, or storage-format changes.

### Fixed
- **A note file with a long metadata header is no longer overwritten (#222).** Markleaf reads the beginning of each file in your sync folder to work out which note it belongs to. A file whose metadata header ran past that point looked exactly like a file with no header at all — and the "adopt the file that already carries this note's name" behaviour added in v2.28.2 could then claim it and rewrite it, discarding a header Markleaf had never read. Markleaf now keeps reading while a header is still open, and if it still cannot find the end it leaves the file alone rather than claiming it — writing a separate file, as it did before v2.28.2. Headers of the size Markleaf writes were never affected; this only mattered for files carrying a large header from another tool.

## v2.28.2 - Sync stops duplicating your files - 2026-07-23

A bug-fix release for a reader report (#213) and the four related sync defects it turned up (#217). No feature or permission changes. The notes database gains one internal column; your notes and files are untouched.

### Fixed
- **Sync no longer forks a new file when a note's id goes missing (#213, #217).** Reported by [@Cwpute](https://github.com/Cwpute). A note's mirror file is found by the `markleaf_id` in its frontmatter; if another app rewrote the file without keeping that block — or simply wrote a byte-order mark in front of it — the link broke, and every auto-save from then on created another `<title> (2).md`, `(3).md`, and so on. Markleaf now reads past a byte-order mark, and when no file carries the id it adopts the existing file that already has the note's name instead of forking a copy. Frontmatter keys written by other tools survive the rewrite.
- **A sync conflict is resolved once instead of every minute (#217).** When a note and its file had both changed, Markleaf kept the remote version as a separate note — but left both sides untouched, so the next reconcile reached the same verdict and made another copy, once a minute, indefinitely. The conflict is now recorded as handled, and the pair stays quiet until one side actually moves again.
- **Conflict copies are labelled in your language (#217).** The "copy from another device" suffix was hardcoded Korean for every user, because the Sync Center detected those copies by matching that exact Korean text. Detection now uses a stored flag, so the label is translated like everything else. Copies created by older versions keep showing up in the Sync Center.
- **Edits made in another app are picked up (#217).** Markleaf compared the file's frontmatter timestamp only, so an app that changed the body but left the frontmatter alone looked unchanged forever. The file's modification time is now used when the content genuinely differs — and deliberately ignored when it doesn't, so a sync client re-downloading a file can't trigger a storm of conflict copies.
- **Seeding the sync folder no longer marks every note as locally edited (#217).** Mirroring notes from Settings, the Sync Center, or unlocking a note skipped a bookkeeping step that only the editor performed, which left those notes permanently looking edited-since-last-sync and turned the next incoming change into a conflict copy instead of a clean update.

## v2.28.1 - Unlock keeps your file extension - 2026-07-22

A small bug-fix release. No feature, permission, or storage-format changes.

### Fixed
- **Unlocking a note keeps your chosen file extension (#181).** Locking a note removes its mirror file and unlocking re-writes it, but that re-write ignored your `.txt` / `.md` setting and always used `.md` — so a note kept in a `.txt` sync folder came back as `.md` after every unlock. It now re-mirrors with the extension you selected, like every other write path.

## v2.28.0 - Preview lock and right-to-left notes - 2026-07-22

A small feature plus a fix for a reader report. The new setting defaults to the previous behaviour, so nothing changes until you opt in. No permission or storage changes.

### Added
- **Open notes in preview (#200).** A new opt-in switch in Settings → Notes & search. With it on, opening a note lands you in the rendered preview and keeps you there as you move from note to note, instead of starting in the edit view each time. A just-created note still opens in edit so you can start typing. You can also long-press the preview/edit icon in any note to toggle the lock in place — the icon turns amber while it is on.

### Fixed
- **Right-to-left note content lays out correctly (#146).** A note written in Arabic, Hebrew, or Persian now reads right-to-left in both the editor and the preview, with punctuation on the correct side. Before, the text inherited the app's left-to-right direction and was left-aligned; now each paragraph follows the direction of what you actually typed, while Latin text is unchanged.

## v2.27.2 - Tappable links in tables - 2026-07-21

A bug-fix release for a reader report (#197). No feature, permission, or storage changes.

### Fixed
- **Links inside tables work in reading view (#197).** A link in a Markdown table cell is now tappable in the preview, exactly like a link in body text — before, it rendered as plain text and did nothing when tapped, because the table renderer dropped the link's destination at parse time and drew every cell as a non-clickable string. Inline styles (bold, italic, code, strikethrough) and `[[wiki-links]]` inside table cells now render and behave the same as elsewhere too. A parser unit test, a Compose click-interaction test, and a new visual golden cover the table-cell link path that previously had none.

## v2.27.1 - Hardening sweep - 2026-07-21

A patch release that works through the open hardening-candidate backlog (#154, #158, #184, #195). No feature, permission, or storage changes.

### Fixed
- **Settings writes survive rotation.** Every settings write now runs shielded from coroutine cancellation, so rotating the screen at the wrong moment can no longer silently drop a toggle, sort order, or sync timestamp you just changed.
- **Reopen-last-note tidies up after itself.** The remembered note id is only recorded when the note actually loads, and a stale id (note deleted or trashed since) is cleared at launch instead of being re-validated forever — with a debug-build breadcrumb, so a silently skipped reopen is diagnosable.
- **Search stays smooth at large libraries.** The titles-only matching and the recent-notes list now compute off the main thread instead of per keystroke on it.

### Added
- **The Locked-notes lockout is finally under test.** The settings repository takes an injectable DataStore, and seven new cases pin the passcode backoff's persistence glue: the free-attempt window, refusal during a lockout, the streak reset on success, survival across a repository recreation, and set/clear removing the backoff. This was the one security control verified only by hand (#158).
- **Visual goldens for surfaces that shipped without them (#154).** The shared empty-state layout (three variants) and the 640dp-centered tablet Settings and Tags screens are now under Roborazzi. The Settings golden captures the viewport only, so the version string at the bottom of the screen cannot break the image on every release.
- **Store-note headroom warning (#184).** The release-notes check now warns from 90% of Play's 500-character limit while still failing only above it, so a near-limit note is flagged before the next edit pushes it over.
- **GitLab runs the release-doc checks too (#184).** A `verify_release_docs` job runs the version-string and release-notes checks on GitLab, wired into the signed-package job's dependencies — a GitLab-driven release can no longer skip them.

## v2.27.0 - List and search options - 2026-07-21

A feature release built from user requests (#188, #190–#193). Five quality-of-life options for the notes list and search — every one of them defaults to the previous behaviour, so nothing changes until you opt in. No permission or storage changes.

### Added
- **Title-only list (#188).** A new "Show note previews" switch in Settings → Notes & search. Turning it off collapses every row in the notes list and in search results to just the title, so far more notes fit on one screen. On by default.
- **Sort menu (#191).** A sort button in the notes list top bar offers newest edits first (the previous and default order), oldest edits first, and title A→Z / Z→A. The choice is remembered across restarts. Pinned notes stay on top in every order, and the Today/Yesterday date sections only appear in the default order, where they are truthful.
- **Reopen last note on launch (#192).** An opt-in switch that starts the app inside the note you last edited instead of the notes list. A note that has since been deleted falls back to the list, and a locked note still lands on the passcode gate first.
- **Quick Access inside Search (#193).** Opening Search now shows your most recently edited notes as a tap-to-open list before you type anything, and a "Titles only / Everything" switch flips between quick title matching and full-text search at any point. The mode you used last is remembered, so title-first searchers get title search by default. The Ctrl+K quick switcher is unchanged.

### Fixed
- **Search opens ready to type (#190).** The search screen now focuses its input field and raises the keyboard as soon as it opens — except when it was opened from a tag, where the results are the point.

### Declined
- **Mirroring to two folders at once (#189)** stays out by design: the sync mirror keeps a single source of truth. Pointing the sync folder at a folder replicated by Syncthing or a cloud client achieves the same result without split-brain conflicts.

## v2.26.2 - Terminology consistency - 2026-07-20

A patch release that settles wording drift across the five translated languages, and adds release checks that run before a version can ship. No feature, permission, or storage changes.

### Changed
- **Consistent terminology in Korean, French, German, Japanese, and Spanish.** Twenty-four strings named one concept two different ways inside a single screen, or broke a convention the rest of the file kept. Korean called the Conflict Center an "archive" — the word already used for the Archive screen — and headed the Appearance section with the same word as the Theme row inside it. German used a word for "unpin" that shares no stem with "pin" and reads as "solve". Japanese mixed half- and full-width question marks and named analytics two ways. French left a determiner disagreeing with the nouns after it. Spanish called headings "titles", which is what it calls note titles elsewhere.

### Added
- **Release checks that run before the tag, not after.** Two scripts now run in CI on every push and pull request. The first compares the version shown on the six landing pages and six READMEs against the app's own `versionName`; the previous check only compared the languages to each other, so a release where all six were equally out of date passed — which is how two consecutive releases shipped with stale version strings. The second asserts that all six store changelogs exist for the current build and fit the 500-character store limit, and that the English and Korean changelogs carry the same versions in the same order with the same dates.

### Documentation
- **What the Locked space protects, and what it does not.** The security notes now separate the two locks the app has, and state plainly that locked note bodies are not encrypted and that the passcode retry delay is cleared by moving the device clock forward. Both were already true; neither was written down. The reasoning for leaving the delay as it is — every alternative trades one bypass for another, and the delay was never the boundary — is recorded as a decision.

### Internal
- **One helper for reading the sync folder.** Nine call sites each re-implemented the same "is sync configured, and does the stored value still parse" pair of checks, in three different shapes. Consolidating them made visible the one call site that carries an extra condition: the editor also refuses to mirror a locked note.

## v2.26.1 - Localization accuracy - 2026-07-19

A patch release that repairs localization defects across the six shipped languages. Some strings still held their English source text, Spanish had lost its accents, and a few translations had drifted from what the app actually does — including one privacy claim. No feature, permission, or storage changes.

### Fixed
- **Untranslated strings on shipped locales.** `sync_title`, `sync_recommended_locations`, and `application_id_format` still rendered in English on French, Japanese, and Korean devices. Android lint cannot catch this — `MissingTranslation` only fires when a string is *absent*, not when a present one was never translated.
- **Spanish accents.** Around sixty Spanish strings had lost their diacritics (`Mas`, `aqui`, `descripcion`, `Aun`), which read as typos to native speakers.
- **"Remove from lock" mistranslation (ja, ko).** The action read as "unlock", suggesting it cleared the passcode, when it actually moves a note back out of the locked space.
- **Korean object particle.** The trash confirmation built its prompt directly from the note title, producing the wrong particle whenever the title ended in a consonant. It now names the object explicitly so the particle is always correct.
- **Quotes stripped at build time.** Unescaped quotes in the sync explainer were removed by the resource compiler, so "Sync now" lost its quotation marks on every locale.
- **Archive: destination vs action.** One string served both the Archive screen title and the per-note archive action. Most locales need a distinct noun and verb, and the archive empty-state hint names the menu entry to look for — so the hint could describe an entry that did not exist under that name.
- **Three claims restored (de, fr, ko).** German `expanded`/`collapsed` used words meaning "extended"/"reduced"; the French privacy line claimed no data *download* where the English claims none is *sent*; the Korean editor hint had dropped the fact that autosave writes to the device.

### Added
- **Build-time guard for untranslated strings.** A test compares every locale value with the English source and fails the build when they match, with an allowlist for values that are legitimately identical (brand names, URLs, format-only strings). A second test fails once an allowlist entry stops being needed, so the list cannot decay into a blanket exemption.

### Documentation
- **English-first public docs.** `CHANGELOG.md` is now written in English and is the file the release job extracts GitHub release notes from; the Korean edition lives in `CHANGELOG.ko.md`. Releases from v2.16.0 onward were retranslated.
- **Six-language README and landing pages.** Spanish and French joined the existing four, matching the locales the app ships, with a unified language switcher and hreflang metadata.

## v2.26.0 - Locked notes hardening - 2026-07-18

A hardening release that closes the remaining gaps in the locked notes space added in v2.25.0. The lock is still a UI gate that hides notes from view and is not encryption at rest. The storage format and the local-first, no-INTERNET principle are unchanged.

### Fixed
- **Sync folder copies removed on lock (#156).** A note already exported to a folder before being locked stayed there as a plain text file. Moving a note into the lock now deletes the matching file in the sync folder, and unlocking exports it again.
- **Locked notes hidden from backlinks (#156).** When a locked note pointed at an ordinary note with a `[[link]]`, the locked note's title was still visible in that ordinary note's note info sheet.
- **Locked notes excluded from tag counts (#156).** A tag used only by locked notes stayed in the tag list with a count but showed an empty list when tapped. Such tags no longer appear.
- **Wikilinks pointing at locked notes (#156).** When `[[Title]]` pointed at a locked note, a new empty note with the same title was created instead. It now reports that the note is in Locked notes, without opening it without the passcode and without creating a duplicate.

### Security
- **Backoff after repeated passcode failures (#156).** Repeatedly entering the wrong passcode now introduces a wait. The first four attempts retry immediately; after that the wait starts at 30 seconds and doubles with each failure, up to five minutes. The backoff state is stored on the device, so force quitting the app does not reset it.
- **Screen capture blocked on locked notes (#156).** The locked notes screens always block screenshots and recent-apps previews, regardless of the global "block screen capture" setting. Leaving those screens restores the configured value.

### Changed
- **Unified editor shortcut handling (#150).** External keyboard shortcuts (`Ctrl/Cmd+B`, `I`, `K`, and `Shift+S`) are resolved from one shared table by both the editing surface and the style panel. Shortcuts pressed in the editing surface now give the same haptics and take the same save path as the panel.

### Internal
- Compose UI and Roborazzi tests moved to the debug-only `src/testDebug` source set so they drop out of the release and benchmark variants automatically. The per-class exclusion list in `app/build.gradle.kts` is gone, and a dedicated guard test fails immediately if a new Compose test is placed in `src/test` (#152).
- The GitHub↔GitLab mirror recovery procedure for diverged history on protected branches is documented in `docs/mirror-runbook.md` (#154).
- Cleaned up indentation that drifted while centering the tablet settings screen (#154).

## v2.25.0 - Locked notes - 2026-07-18

A feature release that adds a "Locked notes" space for keeping selected notes behind an app passcode. The lock is a UI gate that hides notes from view; note bodies stay in the same on-device local database as before (this is not encryption at rest). The local-first, no-INTERNET principle and the storage format are unchanged.

### Added
- **Locked notes + app passcode (#155).** "Move to lock" in the note menu hides a note in a separate locked space, reachable only through "Locked notes" in the overflow menu with the app passcode. Locked notes are excluded from the note list, search, tags, archive, the home screen widget, and folder sync export. The passcode is set in Settings and stored on the device only as a salt + PBKDF2 hash — never in plain text. Removing the passcode returns locked notes to the normal note list. This lock hides notes from view and is not encryption at rest — available in six languages.

### Fixed
- **Type immediately in an empty note.** Opening a newly saved empty note now focuses the editor right away, so you can start typing at once on both tablets and phones.

### Changed
- **Editor empty state icon.** Replaced the emoji, whose shape varied by device and font, with a Material vector icon consistent with the app's other empty states.

### Accessibility
- **Note info sheet action hints (#152).** Outline entries and backlink rows are announced as buttons with "jump to section" and "open note" action labels, making tap behavior clear in TalkBack.

## v2.24.0 - Note info sheet and polish - 2026-07-16

### Changed
- **Cleaner note list excerpts.** The first line, already used as the title, is no longer repeated in the preview, making the list, search, archive, and trash tidier.
- **Grammatically correct counts (plurals).** Per-tag note counts and the result text for find, export, and sync now use correct singular and plural forms (six languages).
- **Consistent empty states.** Empty screens for tags, search, archive, and trash now share one component, each with its own icon.
- **Tablet margins.** On wide screens, tag and settings content is centered at 640dp instead of stretching across the full width.
- **Quiet top app bar and note info sheet.** The editor's top bar is now Back · title · preview/edit · note info · overflow, with find, focus mode, share, export, and trash collected into the overflow menu. Character statistics, the outline, and backlinks — previously scattered — are unified into a single note info sheet, and the always-on statistics text was removed from the formatting area to give the body more room. Tapping an outline entry switches to preview and scrolls to that position. While editing, outline computation is deferred to when the preview or info sheet needs it, so Markdown is no longer parsed on every keystroke.
- **GitHub Pages landing redesign.** The public page was rebuilt around actual Markleaf editor, preview, and tag screens, showing the write → organize → own your files flow and the no-INTERNET privacy model at a glance. F-Droid is now clearly the recommended install path, with the latest GitHub APK, the paused Google Play update status, and the source code each stated accurately.
- **Public page accessibility and privacy.** Added 375/768/1280px responsive layouts, a skip to content link, strong keyboard focus, 48px actions, reduced motion support, and social/search metadata. Google Fonts requests were removed from the landing page, so every font and visual asset renders from local or same-origin sources.

## v2.23.0 - Quiet formatting - 2026-07-15

A feature release that restructures the formatting UI so it covers less of the writing surface while keeping every existing Markdown tool. Selection context, touch, external keyboards, and accessibility focus were refined together; the storage format and local-first principle are unchanged.

### Changed
- **Quiet `Aa` entry point.** The always-visible horizontal scrolling format toolbar was replaced with a small `Aa` button and compact character and word statistics, giving more space back to the body.
- **Selection context actions.** Selecting text brings bold, italic, link, and more actions close at hand, while Android's cut, copy, and paste menu is preserved.
- **Full style panel.** The expanded panel offers all 13 existing Markdown actions, using the editor width on phones and a calm surface of up to 360dp on tablets.
- **Public GitLab release mirror.** Provides independently built, production-signed APK and AAB files with permanent package-based download links, separate from GitHub.

### Accessibility
- Added 48dp touch targets, localized labels and expansion states, keyboard first focus and cyclic navigation, visible focus indicators, and Back/Escape/canvas-tap dismissal.

### Compatibility
- Preserved all 13 formatting commands, `Ctrl/Cmd+B`, `I`, `K`, `Shift+S`, Tab indentation, `/` quick insert, tag and wikilink autocomplete, autosave, and the SAF image picker flow.
- No new permissions, network access, accounts, analytics, ads, database changes, or external dependencies.

### Tests
- Tested format actions, disabled states, focus cycling, Escape, shortcuts, context action dismissal, and real editor integration.
- Added nine Roborazzi goldens covering phone and tablet, light and dark, large text, Korean, and selected, disabled, and keyboard focus states.

## v2.22.0 - Quick insert commands - 2026-07-13

A feature release that inserts common Markdown structures instantly by typing `/` at the start of a line in the editor. Every command produces standard Markdown, and the local-first, no-cloud principle and the existing toolbar are unchanged.

### Added
- **Quick insert commands.** Typing a command name after `/` lets you search for and insert headings (H1–H3), bullet, numbered, and checklists, quotes, code blocks, dividers, tables, callouts, wikilinks, images, and today's date.
- **Touch and keyboard selection.** Commands can be chosen by tap or with the up and down arrow keys and Enter on an external keyboard, and the cursor returns naturally to the writing surface after insertion.
- **Command names in six languages.** The quick insert menu is localized in Korean, English, Spanish, Japanese, French, and German.

### Privacy
- Command handling and search happen entirely on the device. No new permissions, network access, accounts, analytics, ads, database changes, or external dependencies.

### Tests
- Unit tested `/` trigger boundaries, exclusion of URLs and mid-line slashes, command filter ordering, and the Markdown output and cursor position of all 14 commands.
- Added Compose tests for the quick insert panel's selection and touch behavior and for the real editor insertion path.

## v2.21.1 - Folder sync: deleted-note resurrection fix - 2026-07-10

A patch release fixing an issue (#148) where deleted notes came back after an app restart when folder sync was in use. Local-only; notes and highlights are unchanged.

### Fixed
- **Deleted-note resurrection (#148).** With folder sync, deleting a note (moving it to trash) leaves the mirrored `.md` file in place. On restart, folder reconciliation considered only active notes, so it mistook that file for a new note and restored it — the same defect also returned archived notes to active. Reconciliation now considers all notes (active, archived, and trashed) and skips files belonging to deleted notes. Permanent deletion (emptying the trash) is unaffected.

### Tests
- Extracted the folder reconciliation decision into a pure `reconcileAction` function and added unit tests for trash skipping, correct archive reconciliation, re-sync after restore, and `getAllNotes`. `./gradlew testDebugUnitTest` passes.

## v2.21.0 - Interactive motion & foldable sidebar - 2026-06-25

A feature release that raises the app's distinctly Android interactive feel. It adds predictive back, screen and list transition animations, and a card to editor expansion, plus note switch fading and a collapsible tag sidebar on tablets. As groundwork, the toolchain was brought up to Kotlin 2.0 and Compose 1.7. Everything is local-only; notes and highlights are unchanged.

### Added
- **Predictive back.** Screen transitions gained shared-axis-X motion, so the edge back gesture previews the previous screen (`enableOnBackInvokedCallback` + Navigation 2.8 seekable pop).
- **Note list animations.** The list reflows smoothly with `Modifier.animateItem` when notes are pinned, added, or deleted.
- **Card to editor shared element transition.** On phones, tapping a note expands the card into the editor (`SharedTransitionLayout` container transform).
- **Tablet note switch fade.** In the 3-column layout, the editor panel cross-fades smoothly when a different note is selected.
- **Collapsible tablet tag sidebar.** The tag rail can be hidden entirely to widen the writing space (the "<" button) and reopened with the ">" button in the note list header — the same idea as Bear's sidebar collapse.

### Fixed
- **Checkbox toggle (#145).** The toolbar checkbox button now toggles `- [ ]`↔`- [x]` on lines that are already checklist items (previously it always inserted a new item). On regular lines it still creates a new `- [ ]` item.

### Changed
- **Toolchain update.** Kotlin 1.9.22 → 2.0.21 (switching to the Compose compiler Gradle plugin), Compose BOM 2024.02.02 → 2024.12.01 (Compose 1.7.6), AGP 8.3.0 → 8.7.3, Gradle 8.5 → 8.9, Navigation 2.8 / Activity 1.9 / Lifecycle 2.8, Robolectric 4.14.1, Roborazzi 1.29.0. The interaction features above require Compose 1.7+. compileSdk and targetSdk remain 35.
- **Editor input performance.** Live Markdown highlighting is memoized and the VisualTransformation stabilized, so large notes no longer re-scan the whole document with regular expressions on every keystroke.
- **Markdown preview links.** Replaced `ClickableText`, deprecated in Compose 1.7, with `LinkAnnotation` (better accessibility, identical rendering).

### Tests
- Added checkbox toggle unit tests (TODO↔DONE, indentation, caret preservation). `./gradlew test lintRelease` passes.

## v2.20.0 - Editor writing upgrades & tablet 3-column - 2026-06-23

A feature release that moves another step closer to Bear on iPad. It refines the writing experience with keyboard shortcuts, tag autocomplete, an outline, and serif typography, and introduces a "tags · note list · editor" 3-column layout on tablets. All local-only, with no new dependencies.

### Added
- **Keyboard shortcuts.** On a hardware keyboard, `Ctrl/Cmd+B` (bold), `I` (italic), `K` (link), and `Shift+S` (strikethrough) apply formatting. `Ctrl+S` alone is deliberately left unbound so that autosaved writing is not accidentally struck through.
- **Inline `#tag` autocomplete.** Typing `#` in the body autocompletes existing tags, just like `[[wikilinks]]`. URL fragments (`…com#frag`) and `##` do not trigger it, and hierarchical tags (`#parent/child`) are supported.
- **Outline (table of contents).** In preview mode, open an outline of headings (H1–H3) to jump straight to that position in a long note.
- **Serif and sans-serif typeface choice.** Settings > Markdown can switch the editor and preview to a serif face for a book-like feel. It uses system fonts, so no assets are bundled, and code blocks always stay monospaced.
- **Tablet 3-column layout.** Wide screens expand into "tag sidebar · note list · editor". Tapping a tag in the sidebar filters the adjacent note list in place (a parent tag includes notes from its child tags), and "All notes" or tapping the same tag again clears the filter. The phone layout is unchanged.

### Changed
- Preview note list scroll state is now host controlled, and that control is reused for outline navigation.

### Tests
- Added unit tests for `#tag` autocomplete detection and completion (`TagAutocompleteTest`), outline extraction (`TocHeadingsTest`), and tag filter hierarchy, normalization, and Unicode matching (`NoteTagFilterTest`). `./gradlew test lintRelease` passes.

## v2.19.1 - Dash tag filter fix - 2026-06-22

A patch release fixing an issue (#144) where tapping a tag containing a dash in the tag list returned no notes.

### Fixed
- **Dash tag filter (#144).** Markleaf indexed dashed tags such as `#old-notes` correctly, but tapping one in the tag list and moving to the search screen routed through the full-text search (FTS) query path, where `-` could be interpreted as search syntax. `#tag` filters now bypass FTS and find active notes directly from the stored tag index (`tags` + `note_tag_cross_ref`), so tags containing dashes or slashes open reliably.

### Tests
- Added an `#old-notes` tag filter regression test to `LocalNoteRepositoryTest`, verifying that only the correct active notes are returned even when a similar `#oldnotes` tag and archived notes are mixed in.

## v2.19.0 - Sample notebook & PDF title fix - 2026-06-18

A release that broadens the first-install experience into a real six-note sample notebook and fixes an issue (#143) where the title appeared twice when exporting a note to PDF or Markdown.

### Added
- **Beautiful sample notebook onboarding.** First-install starter notes grew from four instructional notes into a real six-note sample notebook — a Markdown showcase, a journal-style note, a project brief, tags, search, and backlinks, and a local folder mirror guide, all as ordinary notes.
- **Sample note with a local image.** Bundled Markleaf graphics are copied into the app's internal attachments so real images render in the sample note preview.

### Changed
- **Editor tactile polish.** New notes take focus so you can type immediately, and the cursor returns naturally to the editing surface after leaving preview or using the toolbar, wikilinks, or find and replace.
- **Preview transitions and canvas alignment.** Edit and preview switching is smoother, and preview side margins now match the editing canvas, reinforcing the sense of one shared note surface.
- **Toolbar density.** Slightly reduced the toolbar's top padding and group divider spacing while keeping button touch targets, so the writing surface feels lighter.
- **Better starter note indexing.** Sample note creation now indexes wikilinks as well as tags, so the backlink and local link examples work from the start.

### Fixed
- **Duplicated title in PDF and Markdown export (#143).** Markleaf uses a note's first line as its title (there is no separate title field), but PDF export inserted that first line again as a title heading above the body, showing the title twice — including forcing it in as a title even when the first line was not a heading. Export no longer injects a synthetic title and instead renders the note exactly as the in-app preview does, so the first line (the title) appears exactly once. Single `.md` file export (`ExportUtil`), which duplicated for the same reason, was fixed alongside it, so every export path (PDF, `.md`, share, and full export) now outputs note content as-is.

### Tests
- Extracted `ExportPdf.renderDocument` into a pure function and added regression unit tests (`ExportPdfTest`) verifying that the title is not duplicated in the body for heading first lines, plain first lines, and empty notes. Removed `ExportUtil.generateMarkdownContent`, which appended the title, and cleaned up its tests.

## v2.18.1 - Open-file reopen loop - 2026-06-18

A release fixing an issue (#142) where, after opening or sharing in a `.md` or `.txt` file, pressing back reopened the editor endlessly with no way out, saving a duplicate note with identical content each time.

### Fixed
- **File open and share import reopen loop plus duplicate saves (#142).** The cause was handling the one-shot external file open and share import (#139) inside a `LaunchedEffect` within `MarkleafNavHost`'s NOTES destination. Entering the editor and returning to the NOTES destination via back restarted that destination's composition, re-running the `LaunchedEffect` — so with the intent never consumed, each pass called `createNote(sharedText)` to create a duplicate note with a new UUID and immediately reopened the editor, trapping back navigation and app exit in a loop. The one-shot import was lifted to a single host-scoped `LaunchedEffect(Unit)` that lives as long as the activity instance, so it no longer re-fires on internal navigation re-entry and imports only on a new intent (`onNewIntent` → `recreate`). The widget new note and widget recent note paths are resolved by the same change.

### Tests
- Verified the regression manually — reverting to the pre-fix code reproduces the duplicate notes and editor reopen loop when pressing back after a file import, and after the fix the import happens exactly once and the loop is gone. An automated Robolectric Compose test for this behavior was attempted but excluded: global idle state pollution between Compose tests in the unit test suite caused intermittent, execution-order-dependent `AppNotIdleException` failures in CI, making the gate unreliable. This lifecycle regression is better covered by an instrumented test in future.

## v2.18.0 - Title-named sync files - 2026-06-16

With folder sync, each file is now saved under its **note title**, and renaming a note renames the file in the folder automatically (#134). You can also choose between `.md` and `.txt` extensions.

### Added
- **Filename equals note title (#134).** Folder sync saves notes as `Title.md` instead of the internal `slug-id…` name. Renaming a note renames the file in the folder in place — no need to go into the folder and rename it yourself. Duplicate titles get a ` (2)` suffix, and characters not allowed in filenames are cleaned up automatically.
- **`.md` and `.txt` choice.** Pick the sync file format in the sync center. New files use the chosen format, existing files keep theirs, and import recognizes both.
- **"Rename files to note titles" button.** Converts existing files created under the old naming scheme (`slug-id…`) to title names in one pass.

### Changed
- Notes and folder files are now matched by the frontmatter `markleaf_id` rather than the filename, so matching survives any rename. Renames always write content first and rename second, so data is never lost on failure.

### Tests
- Added unit tests for filename sanitization and collision handling (`MirrorFileNames`).

## v2.17.1 - List inline formatting - 2026-06-16

A release fixing an issue (#141) where formatting such as bold, italic, wikilinks, and inline code was not applied inside bullet, numbered, and checkbox list items, showing the raw markers instead.

### Fixed
- **Inline formatting not applied inside list items (#141).** Bold, italic, `[[wikilinks]]`, inline code, and links written inside bullet, numbered, or checkbox items — such as `- **bold**` or `- [[note]]` — appeared unformatted in preview with raw markers (`**`, `[[ ]]`). List rows took a different render path than body paragraphs and discarded the parsed inline spans. Formatting is now applied identically to body text, and `[[wikilinks]]` inside lists can be tapped to navigate.

### Tests
- Added a `list_inline_formatting` snapshot test covering bold, italic, wikilink, and inline code rendering inside list items, and re-recorded existing goldens that contain lists.

## v2.17.0 - File import & sync - 2026-06-15

A release that adds opening `.md` and text files from a file manager or importing them as notes via share (#139), along with fixes for duplicate notes and unrecognized tags in folder sync and for search and tag list bugs (#140, #138).

### Added
- **Open and share import external Markdown and text files (#139).** Tapping a `.md` or `.txt` file in a file manager (`ACTION_VIEW`) or sharing a file from another app (`ACTION_SEND` file stream) imports it into Markleaf as a new note. If the body has no title line, the filename becomes the note title. Previously only plain text sharing was supported.

### Fixed
- **Duplicate search results (#140).** The `JOIN` in full-text search (`searchNotesFts`) listed a note once per posting when the FTS index held several postings for it; changing to a `rowid IN (...)` form returns each note exactly once.
- **Leftover zero-count tags (#138).** Tags removed from every note remained in the tag list with a count of 0; adding `HAVING COUNT(notes.id) > 0` to `observeTagsWithCounts` shows only tags with at least one active note.
- **Duplicate notes in folder sync (#140 root cause).** `.md` files created by other apps, without a frontmatter `markleaf_id`, were recreated as new notes on every sync; the id is now written to the file on first import, preserving existing frontmatter keys, so later syncs match and update instead. Duplicates already created are not merged automatically, so a single cleanup is enough to stop them recurring.
- **Unrecognized tags and links in sync-imported notes (#138 related).** `#tags` and `[[wikilinks]]` in notes imported from a folder were not indexed until the note was saved again in the editor; the three sync paths were unified into `NoteImporter` so they are indexed at import time.

### Tests
- Added unit tests for hiding zero-count tags, returning a single search result for duplicate FTS postings, frontmatter encoding that preserves unknown keys, and tag and wikilink indexing on import.

## v2.16.5 - i18n & screenshots - 2026-06-11

A release that localizes relative date labels in the note list and adds F-Droid screenshots as requested in GitHub issue #132.

### Fixed
- **Removed hardcoded Korean from note list dates.** Unlike the section headers, `formatUpdatedTime` hardcoded row timestamps as Korean literals for "today", "yesterday", and "n days ago". Users whose device language was not Korean (English, Japanese, German, and so on) saw Korean dates inside an otherwise English UI. These moved to string resources (`relative_today`, `relative_yesterday`, `relative_days_ago`) with translations for all six locales (en, ko, ja, de, es, fr).

### Distribution
- **Added F-Droid phone screenshots (#132).** Four real-device captures (TB320FC, Android 15) were added to `fastlane/metadata/android/en-US/images/phoneScreenshots/` — the live Markdown editor, the code-highlighted preview, the tag screen, and the local-first guide. Per-locale duplicate icon cleanup was completed in an earlier release, so only `en-US/images/icon.png` remains.

## v2.16.4 - Tags in lists - 2026-06-11

A patch release resolving GitHub issue #137, where tags inside bullet list items did not appear in the tag view.

### Fixed
- **Tags in lists (#137).** `TagParser` matched a tag body as "everything up to the next whitespace", so a period or comma at the end of a list item (`#shopping.`, `#work,`) was absorbed into the tag name, failed validation, and dropped the tag entirely. Tag bodies are now matched directly against the set of valid characters (`\p{L}` and `\p{N}`), which naturally excludes trailing punctuation.
- **Multilingual tag support.** The segment character set was limited to Latin and Hangul, rejecting German umlauts and Japanese and Chinese tags; it was widened to Unicode character categories.
- **Removed unnecessary heading and URL exclusion logic.** The `(^|\s)#` prefix condition already filters out URL fragments and leading heading markers, so the previous exclusion pass had no effect other than the side effect of blocking a tag across the whole note if it appeared once in a heading.

### Tests
- Added unit tests for list items, trailing punctuation, comma separation, headings, and German, Japanese, and Chinese tags.
- Added an instrumented test verifying that the Unicode class regular expression works on the Android ICU engine as well as the host JVM.

## v2.16.3 - Stability - 2026-06-10

A stability patch resolving a launch crash on some devices and the keyboard covering text while editing.

### Fixed
- **Launch crash on some devices.** The app failed to start on devices without the `unicode61` FTS tokenizer; it now falls back to the default tokenizer, with a migration added. Existing notes are unaffected.
- **Keyboard covering long notes.** The keyboard covered the current line when typing in long notes; `imePadding` now keeps the cursor visible above the keyboard.

### Added
- **Monochrome (themed) launcher icon.** On Android 13 and later, the icon adapts its color to the home screen theme.

## v2.16.2 - Play production readiness - 2026-05-27

A distribution release preparing the first production submission after Play production access was granted.

### Distribution
- **Version bump for Play Console submission.** `versionCode 90 → 91` and `versionName 2.16.1 → 2.16.2`, so a new AAB can be submitted to the production track without upload conflicts.
- **Public surfaces brought up to date.** GitHub Pages, the README, the privacy page, F-Droid metadata, and repository metadata were aligned with current v2.16.x features and the no-cloud policy, and that state is included in this patch release.
- **Play release notes packaging.** `ko-KR` and `en-US` fastlane changelogs were written against versionCode 91 so the desktop export TXT is generated in a form that can be pasted directly into Play Console.

## v2.16.1 - Smart formatting toggle & word wrapping - 2026-05-21

A release bundling Bear-class smart text formatting improvements for bold, italic, strikethrough, and inline code.

### Added
- **Smart word wrapping.** When there is no drag selection and only a cursor (collapsed), applying a formatting shortcut or toolbar action analyzes Korean, English, and symbol boundaries to identify and wrap the surrounding word precisely.
- **Smart toggle and unwrap.** Applying a formatting button again from inside or just outside text already wrapped in formatting markers (`**`, `*`, `~~`, `` ` ``) intelligently removes the markers.
- **Selection preserved through formatting.** Toggling formatting on dragged text keeps the entire formatted range block-selected instead of clearing the selection, for a smooth continuous editing flow.

### Distribution
- **F-Droid catalog icon metadata.** Added 512x512 PNG icons at `fastlane/metadata/android/*/images/icon.png` so the F-Droid web and client show the Markleaf launcher icon instead of a placeholder.
- **Public surfaces aligned to v2.16.1.** The GitHub Pages landing, privacy page, README, F-Droid metadata, and GitHub repository description and topics were aligned with current features and the no-cloud policy.

## v2.16.0 - Nine Bear-class finishing touches - 2026-05-21

A feature bundle release that handled nine remaining GitHub issues at once against the project's OSS philosophy of local-first, privacy, and open source transparency. Play marketing issues (#52, #53, #54) were triaged separately and closed; only issues aligned with the core values were turned into code.

### Added
- **French (fr-FR) UI translation and onboarding assets.** Added `res/values-fr/strings.xml` and French starter note assets (`starter_notes.md`), substantially widening resource coverage and reaching parity for the French-speaking European market.
- **Automatic EXIF metadata stripping for images.** Private information inside image headers — GPS coordinates, device make and model, time offsets — is removed completely when attachments are inserted or mirrored, protecting local privacy.
- **Multi-device sync center and conflict center UI.** Added a local conflict management hub that collects the "copy from another device" conflict notes produced during SAF folder mirroring into one intuitive view, where they can be deleted individually and merged or cleaned up by hand. Wired into the Settings menu.
- **PDF output layout tuning.** Markdown HTML rendering gained A4 margins (20mm x 18mm), a page-break-inside avoid policy, and the JetBrains Mono font for print-quality output.
- **Four-step first-run guide sheet (#57).** `WelcomeOnboardingSheet` appears exactly once, in `Welcome → Markdown → #tags → local-first` order, without hovering. The DataStore `onboardingCompleted` flag hides it from the second launch onward.
- **Biometric app lock (#37).** `BiometricLockGate` requires fingerprint or face authentication via `androidx.biometric` (AOSP). Toggled in settings, off by default. Authentication completes entirely on-device and notes stay in the same Room DB — the lock is a UI gate and does not affect data. `MainActivity` was promoted to `FragmentActivity` to host `BiometricPrompt`.
- **Note to PDF export (#38).** Added `Export as PDF…` to the editor share menu. The pipeline is `commonmark HtmlRenderer → hidden WebView → PrintManager`. The system print dialog owns the resulting file, so Markleaf never owns the output URI and adds no INTERNET or storage permissions. A4, 18mm and 16mm margins, Markleaf green accent inline styles.
- **Home screen widget as a recent note list (#39).** The previous single-button widget was rewritten as a `ListView`-based collection widget: a `+` button at the top, retaining legacy quick compose, plus the 10 most recent non-trashed, non-archived notes. Tapping a row goes straight to the editor through `ACTION_OPEN_NOTE` → the new `openNoteId` route in `MarkleafNavHost`. `MainActivity.onPause()` refreshes widget data so returning to the launcher shows current state.
- **Japanese (ja) UI translation (#51).** New `res/values-ja/strings.xml` covering every key across notes, editor, settings, privacy dashboard, sync, open source, onboarding, biometrics, and PDF. Japanese was prioritized as the largest Bear user pool identified in the roadmap.
- **Open source section in settings (#55).** Four links — the license (Apache 2.0), the GitHub repo, the full license text, and the F-Droid package page — are collected under `Settings → Open source`, showing the OSS difference from Bear in-product.

### Changed
- **Search uses the unicode61 tokenizer (#65).** `notes_fts` was rebuilt from the `simple` tokenizer to `unicode61 remove_diacritics=2`, ending the regression where Korean, Japanese, and Chinese notes were only searchable through the LIKE fallback. DB v12 → v13; `MIGRATION_12_13` destructively recreates `notes_fts`, a derived index, so no user data is lost. The reason Room does not support `@Fts5` and the trade-off of staying on FTS4 are documented in the `NoteFtsEntity.kt` KDoc.
- **Predictive back gesture (#27).** `android:enableOnBackInvokedCallback="true"` was already active in `AndroidManifest`, and no `BackHandler` intercepts anywhere in the code, so the Android 13+ predictive back animation already worked. Explicitly closed out in this release.
- **TalkBack heading semantics (#76, partial).** Added `heading()` semantics to `SettingsSection` titles and the section headers in `NotesListScreen` (`Pinned / Today / Yesterday / Past 7 days / Older`), so TalkBack swipe up and down skips between sections. `NoteRow` is grouped with `semantics(mergeDescendants = true)` so each note reads as a single focus stop.

### Build
- versionCode 88 → 89, versionName 2.15.3 → 2.16.0.
- Added `androidx.biometric:biometric:1.1.0` (Apache 2.0, F-Droid friendly).
- Added `androidx.exifinterface:exifinterface:1.3.7` (Apache 2.0, F-Droid friendly).
- `MainActivity`: `ComponentActivity` → `FragmentActivity`.
- DB schema 12 → 13, including a new `13.json` schema export.
- Added the `QuickNoteWidgetService` service and widget intents to `app/src/main/AndroidManifest.xml`.

### Issues closed
- #27 #37 #38 #39 #51 #55 #57 #65 #76 [Commercial P1-1] [Commercial P1-3] [Commercial P2-1]

## Earlier releases (Korean)

Entries below predate the move to English-first release notes and are preserved in Korean. The complete Korean changelog, including every entry above, is kept at [docs/changelog/CHANGELOG.ko.md](docs/changelog/CHANGELOG.ko.md).

## 2026-05-20 - 랜딩페이지 다운로드 링크 줄바꿈 수정 및 모바일 반응형 개선 (Hotfix)

### Fixed
- **깃허브 IO 랜딩페이지(GitHub Pages)의 다운로드 링크 버튼 레이아웃 고도화.** 
  - F-Droid 링크 버튼이 추가되며 버튼 4개가 가로 배치될 때 텍스트가 개행되는 증상을 원천 방지하기 위해 `.btn` 가로 패딩 축소(`2rem` → `1.5rem`), 버튼 간의 간격 축소(`1rem` → `0.8rem`), 그리고 폰트 크기 미세 축소(`0.95rem`)를 통해 텍스트 줄바꿈을 완벽히 방지하고 가로 공간을 극대화했습니다.
  - 가로 너비가 극단적으로 좁아지는 소형 모바일 기기(576px 이하) 환경에서는 버튼들이 자연스러운 터치 영역을 형성하도록 가로 100% 비율의 세로 스택(`flex-direction: column`) 배치 규칙을 적용하여 프리미엄 반응형 레이아웃으로 다듬었습니다.

## v2.15.3 - 코드블록 미리보기 크래시 수정 - 2026-05-20

### Fixed
- **코드블록을 포함한 노트의 미리보기 진입 시 앱이 종료되던 문제 수정.** `SyntaxHighlighter`의 SHELL_RULES 정규식에서 닫는 `}`가 escape되지 않은 한 곳이 있었는데, JVM `java.util.regex`는 이걸 허용해도 Android ICU regex는 거부합니다. 정적 초기화가 실패하면서 어떤 언어의 코드블록이든 미리보기 렌더링 시점에 `ExceptionInInitializerError`로 죽었습니다. JVM 단위 테스트와 Robolectric 스냅샷 테스트는 호스트 JVM regex를 쓰기 때문에 전부 통과했고, 실기기/에뮬레이터에서만 재현되는 회귀였습니다. ([fdroiddata !38659](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/38659)에서 community tester @dking08가 발견)

### Improved
- **에디터 상단 타이틀이 너비를 넘어가면 자동으로 글자 크기를 줄입니다.** "노트 편집" 등 헤드라인이 줄바꿈되지 않고 한 줄로 들어가도록 0.7배까지 점진적으로 축소.

### Tests
- `SyntaxHighlighterAndroidTest` (instrumented): 모든 언어 rule을 실제 Android runtime에서 한 번씩 tokenize해서 ICU regex 호환성을 검증합니다. 같은 종류의 회귀가 다시 들어오면 instrumented test가 잡습니다.

### Build
- versionCode 87 → 88, versionName 2.15.2 → 2.15.3.

## v2.15.2 - F-Droid reproducible-build 가능성 정리 - 2026-05-19

F-Droid `fdroiddata` MR(!38659) 리뷰 후속. APK 자체 동작 변화는 없습니다.

### Build / F-Droid readiness
- **AGP의 "Dependency metadata" APK 서명 블록 비활성화.** `dependenciesInfo { includeInApk = false; includeInBundle = false }` 적용. AGP 8.x는 기본적으로 release APK/AAB에 의존성 메타데이터 서명 블록을 삽입하는데, F-Droid `scanner`가 이를 "extra signing block"으로 잡아 `check apk` 잡이 실패합니다. 우리는 어차피 이 메타데이터를 사용하지 않으므로 출력에서 제거 → F-Droid가 upstream 서명된 APK를 그대로 받아들일 수 있게 합니다 (Binaries + AllowedAPKSigningKeys 경로).
- `versionCode 86 → 87`, `versionName 2.15.1 → 2.15.2`.

## v2.15.1 - F-Droid 빌드 준비와 Room 마이그레이션 안전망 - 2026-05-18

### Build / F-Droid readiness
- **Room schema export 활성화.** `AppDatabase`가 `exportSchema = true`를 사용하고, KSP가 schema JSON을 `app/schemas`에 생성합니다.
- **마이그레이션 회귀 테스트 추가.** v4 레거시 DB를 현재 v12 schema까지 올리며 노트/태그 보존, FTS rebuild, 재도입된 `note_links` / `attachments` 테이블을 확인합니다.
- **재현 가능한 소스 빌드 정리.** Apache 2.0 `LICENSE` 파일을 추가하고, 빌드 서버가 로컬 Windows SDK 경로에 묶이지 않도록 추적 중이던 `local.properties`를 제거했습니다.
- **Fastlane 메타데이터 보강.** F-Droid/store metadata에 재사용할 수 있는 영어/한국어 short/full description을 추가했습니다.
- **compileSdk 35 경고 정리.** 현재 AGP baseline에서 API 35를 의도적으로 타깃한다는 점을 Gradle 설정에 명시했습니다.

## v2.15.0 - Play 정식 출시 준비: 자동 백업 제외 + 빌드 최적화 - 2026-05-14

상용 출시 게이트(Phase 22 Commercial P0-1 / P0-2 / P0-4)를 한 번에 닫는 chore 릴리즈. 사용자 입장에서 보이는 변화는 두 가지:

1. **Markleaf 데이터가 Android 자동 백업 / 기기 간 전송에서 제외됩니다.** 새 기기로 옮기려면 직접 `.md` 내보내기 / 공유 시트 / SAF 폴더 미러 중 하나를 사용해야 합니다.
2. **앱 크기가 ~12 MB → ~1.7 MB 로 줄었습니다** (R8 + 리소스 슈링킹).

신기능 추가 없음. v2.14.x 사용자가 *손에 잡힐 만큼* 체감할 변화는 다운로드 크기와 시스템 백업 동작뿐입니다.

### 정책 변경 — Android Auto Backup 제외 (Commercial P0-1, D046)
- **`AndroidManifest.xml` 의 `<application>` 요소에 `android:allowBackup="false"`.** Android 6+ 의 Google 드라이브 Auto Backup 과 Android 12+ 의 Device-to-Device transfer 모두에서 Markleaf 노트/태그/첨부/설정이 제외됩니다.
- **사용자 영향:** Markleaf 데이터를 새 기기로 옮기려면 명시적인 경로(Markdown export, 시스템 공유 시트, SAF 폴더 미러) 를 직접 사용. OS 차원의 보이지 않는 클라우드 백업이 "사용자가 직접 export/share 하기 전까지 데이터가 기기 밖으로 나가지 않는다" 약속과 충돌하지 않도록 보수적 기본값.
- `dataExtractionRules` 미도입 — 전체 제외 케이스에는 `allowBackup="false"` 가 더 단순/명시적. minSdk=26 환경에서 legacy + new 메커니즘을 동시에 관리하는 표면적 회피.
- 벤치마크 변형의 `tools:replace="android:allowBackup"` 오버라이드 제거 — main manifest 의 `false` 값을 상속.

### 빌드 최적화 — R8 + Resource Shrink (Commercial P0-2, D047)
- **R8 활성화 + 리소스 슈링킹.** `release` 빌드 타입에 `isMinifyEnabled = true` + `isShrinkResources = true` 적용. AGP의 `proguard-android-optimize.txt` 와 함께 minimal `app/proguard-rules.pro` 사용.
  - 결과: 서명된 release APK ~1.7 MB (이전 ~12 MB 대비 87% 감소), AAB ~4.0 MB. 단일 dex.
- **`app/proguard-rules.pro` 신규.** Room entity 클래스/멤버, `AppSettings`, `SyncFrontmatter`/`NoteFolderMirror`, `QuickNoteWidget`, kotlinx.coroutines volatile 필드 keep. `android.util.Log.{d,v,i}` 는 release 에서 R8 가 fold. 각 keep rule 에 *왜* 주석 — 미래에 의존성 업그레이드로 coupling 이 사라지면 제거 가능.
- **벤치마크 변형도 R8 상속.** `benchmark { initWith(release) }` 가 minify/shrink 도 상속 → Macrobenchmark 가 더 release-like 한 APK 측정.

### CI 게이트 강화 (Commercial P0-2)
- 모든 push/PR 빌드 잡에 새 hard-fail 게이트:
  - `./gradlew :app:lintRelease` — release variant 에서 Error 등급 lint 이슈가 하나라도 있으면 빌드 실패. 실패 시 `lint-results-release.html` artifact 업로드.
  - `./gradlew :app:assembleRelease` — R8 가 valid APK 를 만들어내는지 매 빌드 검증. APK 존재 + 크기 > 0 확인.
  - `mapping.txt` 를 `markleaf-r8-mapping` artifact 로 업로드.
- Tag 릴리즈 잡에 `markleaf-vX.Y.Z.mapping.txt` 추가 — 운영 환경 크래시 deobfuscation 가능.
- `launch-smoke` 는 기존대로 debug APK + `continue-on-error: true` 유지.

### 문서 정밀화 (Commercial P0-4)
- **`docs/PRIVACY.md`** — MVP draft 폐기. v2.x 기능(이미지 첨부, SAF 폴더 미러, 외부 링크 열기, 공유) 기준으로 *Markleaf 자체에는 INTERNET 권한이 없다* 와 *사용자가 명시적으로 선택한 OS 경로로 데이터가 이동할 수 있다* 를 구분.
- **`docs/SECURITY.md`** — v2.x 기준 보호 범위 + `allowBackup="false"` 결정 근거 + 외부 링크 `ACTION_VIEW` 위임 포함 사용자 주도 이동 경로.
- **`docs/NOCLOUD_CERTIFICATION.md`** — 시스템 백업 제외 섹션 신설. *What Can Leave the Device* 를 명시적 사용자 행동 기준으로 재서술.
- **`README.md`** — "100% No-Cloud" 카피를 "Markleaf 자체는 네트워크에 나가지 않음 + 사용자 선택 경로로만 이동" 정밀 표현으로 교체.
- **`docs/RELEASE.md`** — R8/mapping/CI gate 섹션 추가. R8 strip 대응 원칙(`-keep` 추가, R8 비활성화 금지) 명시.

### 테스트 픽스
- `EditorLiveSnapshotTest.kt` — `remember(scheme) { MarkdownSyntaxVisualTransformation(...) }` 호출의 lint `RememberReturnType` false positive 를 `@Suppress` 로 한 줄에만 침묵 (lint 가 test 소스 셋 경계 너머 생성자 반환 타입을 해석 못 하는 알려진 케이스).

### 검증
- `./gradlew :app:test` → BUILD SUCCESSFUL (debug + release unit test 모두)
- `./gradlew :app:lintRelease` → BUILD SUCCESSFUL (warning만, error 0)
- `./gradlew :app:assembleRelease` → 1.7 MB APK + 32 MB mapping.txt
- `./gradlew :app:bundleRelease` → 4.0 MB AAB
- `rg "android.permission.INTERNET" -n app/src` → no matches (정책 유지)

### 알려진 후속 작업
- v2.15.0 가 closed test 에 올라가는 것이 R8-shrunk APK 의 첫 실기기 smoke. Compose, Room, Coil, commonmark, SAF, FileProvider, AppWidget, ActivityResult 흐름의 *manual* 실기기 smoke 는 정식 공개 출시 전 수동 수행.
- Commercial P0-3 (Room schema export + migration regression test) 는 별도 cycle.

## v2.14.0 - 각주 점프 (Footnote ref ↔ def click jump) - 2026-05-11

### 새로운 기능
- **미리보기에서 `[^N]` 위첨자를 탭하면 같은 노트의 `[^N]: …` 정의 행으로 자동 스크롤.** 각주가 많은 노트에서 본문↔정의를 손가락 한 번에 왕복할 수 있습니다. 일치하는 정의가 없으면 silent no-op (오류 다이얼로그 X).
- 작동 방식: `MarkdownPreviewList` 가 자기 `LazyListState` 를 들고 있다가, 각주 ref 클릭 콜백을 받으면 `findFootnoteDefIndex` 로 매칭 정의의 라인 인덱스를 찾아 `animateScrollToItem` 으로 부드럽게 점프.
- 콜아웃, 인용문 등 nested 컨텍스트의 각주 ref도 동일하게 작동.

### 디자인 결정
- 정의 → ref 역방향 점프는 v2.14.0 범위에서 *의도적으로 미포함* — 각주 def가 보통 노트 맨 아래에 모이기 때문에 보통은 정의→ref가 아니라 ref→정의 흐름이 필요. 백링크 패널처럼 더 큰 디자인이 필요하다고 판단되면 별도 cycle에서.
- 위첨자 자체에는 underline을 *추가하지 않음* — superscript baseline shift + primary color 만으로 이미 클릭 가능 어포던스가 충분.

### 검증
- `FootnoteJumpTest` — `findFootnoteDefIndex` 의 (1) 매칭 없음 (2) 매칭 있음 (3) 중복 정의의 첫 번째 picking 동작을 단위 테스트로 잠금.

## v2.13.0 - 노트 안에서 바꾸기 (Find & Replace) - 2026-05-11

### 새로운 기능
- **에디터 Find 바에 "바꾸기" 행 추가.** 상단 검색 아이콘으로 열리는 Find 바가 이제 두 줄. 위에는 기존 *찾기 + 결과 카운터 + 이전/다음/닫기*, 아래에는 *바꾸기 텍스트 입력칸 + "바꾸기" / "모두 바꾸기"* 버튼.
- **"바꾸기"**: 현재 하이라이트된 매치 하나만 치환. 다음 매치로는 안 넘김 (그건 ▼ 버튼이 명확히 함).
- **"모두 바꾸기"**: 모든 매치를 단일 패스로 치환 — 길이가 달라져도 인덱스 시프트 없이 안전. 완료 후 Toast로 *N개를 바꿨습니다* 알림.

### 디자인 결정
- §2.5 chrome 누적 회피: 새 상단바 아이콘 *추가 없음*. 검색이 켜져 있을 때만 하나의 Find/Replace 바가 두 줄로 펼쳐짐. 검색이 꺼지면 같이 사라짐.
- 매칭 자체는 기존 `findAllRanges` 의 *대소문자 무시 substring* 정책 그대로 유지 — 정규식이나 case-sensitive 토글은 의도적으로 *지금은 미도입* (UI 복잡도 / 안전 동작 우선).
- 빈 바꾸기 텍스트로 "모두 바꾸기" 하면 *지우기* 효과 (의도된 동작).

### 검증
- `ReplaceRangesTest` — `replaceRange`/`replaceAllRanges` 동작을 단위 테스트로 잠금: 단일 치환, 빈 치환(삭제), 다중 치환, 빈 매치 목록, 더 긴 치환에서도 인덱스 시프트 안전, 대소문자 무시.

## v2.12.0 - 빠른 이동 (Quick switcher / Cmd+K) - 2026-05-09

### 새로운 기능
- **Obsidian 스타일 빠른 노트 점프.** 노트 목록 ⋮ 오버플로의 첫 항목 "빠른 이동", 또는 *하드웨어 키보드의 Ctrl+K* (macOS/iPad-스타일 키보드는 Cmd+K) 로 호출. 화면 위에 떠 있는 다이얼로그에 노트 제목으로 substring 매칭하면서 최대 20개 결과 표시. 탭하면 해당 노트로 이동.
- **빈 쿼리** 일 때는 *최근 수정 순* 으로 정렬된 후보 (마지막에 만지던 노트로 빠르게 돌아가는 흐름).
- *기존 전체 검색* (Search 화면, FTS로 본문까지 매칭) 은 그대로 유지 — 빠른 이동은 *제목만 보는 빠른 점프* 용도. 둘은 의도적으로 다른 도구.

### 디자인 결정
- §2.5 chrome 누적 회피: 새 상단바 아이콘 *추가 없음*. 기존 ⋮ overflow 메뉴 첫 항목 + 하드웨어 키 단축키만으로 surface 확보.
- 키보드 단축키는 *터치 사용자에게 영향 없음* — `onPreviewKeyEvent` 가 키보드 입력이 없으면 no-op.

## v2.11.0 - GFM 테이블 부활 (Tables) - 2026-05-09

### 새로운 기능
- **GFM 표 문법 미리보기 렌더링 부활.** `| 열 | 열 |` + `| :--- | ---: |` 정렬 행이 미리보기에서 진짜 표로 그려집니다. 헤더 행은 굵게 + 약간 어두운 배경, 본문은 alternate row 줄무늬, 행 사이 1dp divider.
- **열 정렬 (`:---` / `---:` / `:---:`)** 그대로 반영 — 좌/우/중앙 정렬.
- **셀 내용에 인라인 마크다운**: 현재는 plain text로 표시 (v2.x.x 백로그). 굵게/기울임/링크는 추후 cycle.

### v1.2 결정 의식적 reversal
- v1.2.0에서 *MVP simplicity* 명목으로 제거했던 표/수식 렌더링 중 표만 부활. 사용자 합의 후 post-MVP에서 *확장으로 분류*. 수식은 §2.7 가치관 마찰 검토 후 결정.

### 데이터 모델
- `PreviewLineType.TABLE` + `TableData(headers, rows, alignments)` + `TableAlignment { LEFT, CENTER, RIGHT }`. 기존 PreviewLine에 nullable `tableData` 필드 추가.
- `commonmark-ext-gfm-tables:0.24.0` 의존성 (이미 등록된 commonmark BSD-2 라이센스 모듈군과 동일).

### 검증
- 단위 테스트 `parse_parsesGfmTable` — 헤더/본문/정렬 모두 정확히 추출.
- Roborazzi 골든 `table_light` — 헤더 굵게, zebra row, 정렬, divider 모두 시각 회귀 락.

## v2.10.0 - 코드 블록 syntax highlighting - 2026-05-09

### 새로운 기능
- **펜스 코드 블록의 언어별 syntax highlighting.** ` ```kotlin ` 처럼 언어 힌트를 적으면 미리보기에서 키워드 / 문자열 / 숫자 / 주석 / 함수명이 각자 다른 색으로 표시됩니다.
- **지원 언어 10개**: Kotlin, Java, Python, JavaScript, TypeScript, Bash/Shell, JSON, YAML, XML/HTML, SQL. 그 외 언어 또는 언어 힌트 없는 블록은 기존대로 모노스페이스 단색 폴백 (변경 없음).

### 디자인 결정
- **자체 regex 기반 토크나이저**, 외부 라이브러리 0. Apache 2 라이선스의 Prism4j 등 후보를 검토했지만 *§2.7 lightweight bias + APK 크기* 정신에서 직접 구현. 10개 언어 룰셋 = 약 350 LOC, 의존성 추가 0.
- **색상은 Material 3 컬러스킴 재활용**. 라이트/다크/Material You 모두 자동으로 일관된 톤. 별도 코드 테마 설정 없음.
- **충돌 해결**: 코멘트/문자열이 키워드보다 우선. `"fun day"` 안의 `fun` 은 Kotlin 키워드로 잘못 색칠되지 않음.

### 검증
- 단위 테스트 12개 — round-trip (text preserved), 키워드/문자열/주석/숫자 인식, 스트링 안의 키워드 무시, decorator/annotation, YAML key, XML tag/attr 등.
- Roborazzi 골든 신규 2개: Kotlin (함수 + 문자열 + 주석) / Python (decorator + 함수).

## v2.9.2 - 표준 마크다운 링크 클릭 동작 (Markdown link click) - 2026-05-09

### 수정
- **`[라벨](URL)` 형식의 표준 마크다운 링크가 미리보기에서 클릭되지 않던 누락 수정.** 사용자가 온보딩 노트 "Markdown 으로 예쁘게 쓰기"에 있는 "링크 버튼은 `[라벨](대상)` 템플릿을 넣어줍니다" 설명을 보고 *링크가 작동하지 않는다* 고 보고. 원인: `CommonMarkPreviewAdapter` 가 `is Link` 분기에서 URL을 그냥 버리고 텍스트만 inline으로 emit하던 것 (`URL ignored in preview` 코멘트가 증거).
- 이제 표준 마크다운 링크가 primary 색 + 밑줄로 렌더되고, 탭하면 `Intent.ACTION_VIEW` 로 시스템 브라우저 / 메일 / 전화 앱이 URL을 받아 처리합니다.
- *Markleaf 자체는 여전히 INTERNET 권한 없음.* URL을 *다른 앱에게 넘기는 것* 일 뿐이라 §2.2 로컬 우선 유지.

### 데이터 모델
- `PreviewInlineSegment` 에 `href: String? = null` 추가, 새 `PreviewInlineType.LINK`.
- 두 인접 LINK 세그먼트가 *서로 다른 URL* 일 때 잘못 병합되지 않도록 `coalesce()` 가 href까지 비교.

### 검증
- 단위 테스트 `parse_emitsLinkSegmentWithHref` — 라벨 + href 정확히 추출.
- Roborazzi `markdown_link_light` 골든 신규 (primary 그린 + 밑줄 시각 회귀 차단).

## v2.9.1 - 시각 회귀 그물망 정밀화 (Roborazzi tight threshold) - 2026-05-09

### 인프라
- **CI Linux 런너에서 Roborazzi 골든 18장 재기록.** v2.1.1에서 깐 `workflow_dispatch` 훅을 처음 실행 (run 25600591611). Ubuntu에서 record한 골든을 다운로드해 로컬 `app/src/test/snapshots/roborazzi/` 에 commit.
- **`changeThreshold` 0.05f → 0.005f 타이트닝** (10배 정밀). 이전엔 Windows record/Linux verify 사이의 폰트 hint 차이를 흡수하느라 느슨한 임계치였는데, 동일 OS record/verify가 되니 *진짜 시각 회귀* 만 잡도록 조였음.
- 결과: 라이브 프리뷰 + 에디터 미리보기 18개 시나리오의 1픽셀 단위 회귀가 PR 빌드에서 즉시 빨간불.

### 사용자 화면 변화 0.

## v2.9.0 - 동기화 충돌 시 사본 보존 (Sync conflict → keep both) - 2026-05-09

### 새로운 기능
- **양 기기에서 동시 수정한 노트는 더 이상 silent overwrite 되지 않습니다.** "지금 동기화" 가 reconcile 도중 *file이 newer* 이면서 *동시에 local 도 마지막 sync 이후 수정* 됐을 때, 기존 local 노트는 그대로 두고 file 본문을 *별도 사본 노트* 로 가져옵니다. 사본 제목에 `(다른 기기 사본 0509 12:34)` suffix가 붙어 사용자가 직접 비교/병합 가능.
- **충돌 카운트가 sync 결과 toast에 표시.** "동기화 완료 — 업데이트 N, 신규 N, **충돌 사본 N**, 변화 없음 N" — 이전 silent 모드와 달리 무엇이 어떻게 처리됐는지 투명.

### 데이터
- **DB v11 → v12 migration:** `notes` 테이블에 `lastImportedAt INTEGER` 컬럼 추가 (nullable). v2.6 이전 노트는 null로 시작 → 첫 reconcile 때 *file newer + lastImportedAt null* 면 충돌로 분류 (안전쪽 fail).
- **자동 저장 시 lastImportedAt 업데이트.** EditorScreen이 mirror 폴더에 write 성공한 직후 `lastImportedAt = updatedAt` 으로 stamp. 다음 reconcile 이 *remote echo* (방금 우리가 쓴 것) 와 *foreign edit* (다른 기기에서 온 것) 를 구분 가능.

### 의도된 안전 마진 (계속)
- 파일→DB 삭제 sync는 v2.1 이후로 여전히 미구현 (silent data loss 회피).
- 충돌 시 인앱 머지 UI는 v2.9.0 범위 외 — 사본을 두 개 보여주고 사용자가 직접 정리. 머지 도구는 v2.x.x 백로그.

## v2.8.1 - 한국어 어법 다듬기 (Korean copy polish) - 2026-05-09

사용자가 "볼 노트를 선택하세요" 같은 영어 직역체를 지적해서, 한국어 strings 14개 항목을 자연스럽게 다듬음. 영어/스페인어는 그대로.

| 키 | Before | After |
|---|---|---|
| `select_note_to_view` | 볼 노트를 선택하세요 | 노트를 선택하세요 |
| `editor_empty_title` | 조용한 빈 페이지가 준비되었습니다 | 새 노트가 준비됐어요 |
| `editor_empty_hint` | …사용할 수 있습니다. 작성하는 동안 로컬에 저장됩니다. | …쓸 수 있고, 작성하는 동안 자동으로 저장됩니다. |
| `tag_note_count_format` | %1$d개 노트 | 노트 %1$d개 |
| `move_to_trash_message` 외 | …휴지통에서 다시 복원할 수 있습니다. | …나중에 다시 꺼낼 수 있습니다. |
| `show_markdown_syntax_description` | …하이라이팅합니다. | …색으로 강조합니다. |
| `theme_description` | 시스템 월페이퍼 | 시스템 배경화면 |
| `privacy_no_internet` | MVP에서는 INTERNET 권한을 선언하지 않습니다. | 이 앱은 INTERNET 권한을 사용하지 않습니다. |
| `sync_status_unset` | 폴더가 아직 선택되지 않았습니다. | 아직 동기화 폴더를 정하지 않았습니다. |
| `sync_behavior_summary` | 변경분 / 충돌 시 / 따로 관리 | 변경 내용 / 양쪽에서 바뀌면 / 따로 정리 |
| `quick_note_widget_description` | 탭하여 새 노트를 빠르게 생성합니다 | 탭해서 새 노트 바로 만들기 |
| `image_alt_dialog_description` | 화면 낭독기 / 로드되지 않을 때 | 스크린 리더 / 보이지 않을 때 |
| `archive_empty_hint` | 메인 목록에서 | 노트 목록에서 |
| `privacy_no_tracking_desc` 외 | 그것이 우리가 원하는 방식입니다 / 엄격한 …표준 | 그게 좋다고 생각합니다 / 원칙을 엄격히 지킵니다 |

## v2.8.0 - 이미지 alt 편집 다이얼로그 (Image alt edit) - 2026-05-09

### 새로운 기능
- **미리보기 모드에서 이미지 길게 누르기 → alt 편집 다이얼로그.** TextField로 새 alt를 입력하고 "저장" 누르면 본문의 `![oldAlt](path)` 가 `![newAlt](path)` 로 자동 치환. 경로는 그대로 유지되어 첨부 파일 reference 불변.
- 다이얼로그 본문에 alt 의 용도(*screen reader 도움 + 이미지 로드 실패 시 표시*) 한 줄 카피.
- 같은 path가 본문에 여러 번 나타나면 *첫 번째* 만 치환 (UUID 파일명이라 거의 충돌 없음).

### 보류 — 사용자 결정 시 진행
다음 항목들은 *제품 결정* 또는 *외부 트리거* 가 필요해 자동 진행 안 함:
- 충돌 시 양 버전 보존 UI (제품 결정: "two-version" 폴더 vs 인앱 머지 화면)
- 인라인 이미지 (paragraph 안 텍스트 섞인 케이스 — 파서 리팩터, 저가치)
- CI Linux 골든 재기록 (사용자가 GitHub Actions에서 1회 `workflow_dispatch` 트리거)
- ScrollBenchmark 재실행 (노트 50+ 시드된 빌드에서)

## v2.7.0 - 위키링크 자동완성 (Wikilink autocomplete) - 2026-05-09

### 새로운 기능
- **`[[` 입력 시 자동완성 드롭다운.** 본문에 `[[` 를 치는 순간 (또는 `[[hel` 처럼 부분 입력 후) 에디터 하단 — toolbar 위 — 에 매칭되는 노트 제목 최대 8개가 표시됩니다. 탭하면 `[[Title]]` 로 자동 완성되고 커서가 닫는 `]]` 뒤로 이동.
- **검색 알고리즘**: 활성 노트(휴지통/보관함 제외) 중 제목이 쿼리를 *포함* 하는 것 (대소문자 무시). 쿼리가 비어있으면(`[[` 직후) 모든 후보 노트의 알파벳 순.
- **닫는 조건**: 사용자가 `]]` 를 입력하거나 줄바꿈하면 드롭다운이 자동 사라짐.

### 단위 테스트
- `detectWikilinkQuery` 4개 (열림 후 부분 입력 / 빈 쿼리 / 닫힌 후 / 줄바꿈 후)
- `completeWikilink` 1개 (replace + cursor 위치)

## v2.6.0 - 동기화 완성 (Sync completion) - 2026-05-09

### 새로운 기능
- **노트 영구 삭제 시 폴더 mirror에서도 제거.** 휴지통에서 "영구 삭제" 누르면 DB 삭제 + (sync 폴더가 설정돼 있으면) 폴더의 `.md` 파일과 `attachments/<noteId>/` 디렉터리도 함께 삭제. 다른 기기에서 다음 reconcile 때까지 자동 회수됨 (단, 다른 기기가 그동안 재편집하면 v2.1.0의 *file이 strictly newer일 때만 update* 규칙이 보호).
- **첨부 파일이 폴더 mirror에 함께 동기화.** 기존엔 `.md` 만 폴더에 갔고 이미지는 app-private 저장소에만 있어서 다른 기기에서 *broken image* 였음. 이제 노트 자동 저장 시 `<filesDir>/attachments/<noteId>/*` 파일들이 폴더의 `attachments/<noteId>/` 로 자동 복사. UUID 파일명 기반 dedup으로 동일 파일 재복사 회피.
- **노트 영구 삭제 시 disk attachment 파일 cleanup.** Room CASCADE가 `attachments` 테이블 row만 지우고 실제 파일은 남기던 누수 수정. `AttachmentManager.deleteAllForNote(context, noteId)` 가 `<filesDir>/attachments/<noteId>/` 디렉터리 통째로 삭제.

### 의도된 안전 마진 (계속)
- **파일→DB 삭제 sync는 여전히 *미구현*.** 외부 sync 클라이언트가 mid-flight일 때 silent data loss 우려가 있어 보류. *DB→파일 삭제만 자동.*

### 데이터
- 데이터베이스 스키마 변경 없음.

## v2.5.3 - 문서 정리 (Spec + backlog cleanup) - 2026-05-09

### 문서
- **AGENT_SPEC.md §15 *Post-MVP 방향* 추가** — v2.x 합의(다중 기기 sync / Bear-class 라이브 프리뷰 / 위키링크·이미지 부활)를 명시. §1–§14는 *MVP era 한정* 으로 라벨링되어, 새 컨트리뷰터가 spec 보고 v2.x 작업과 혼란 없도록.
- **`.agent/tasks.md` Phase 10 정식 close** — Roborazzi가 대체했으므로 Lenovo TB320FC Compose UI test 호스트 이슈는 *추적 중지*.
- **Phase 8 backlog WebDAV/Drive sync 항목 close** — v2.1 SAF 폴더 mirror가 *우리 백엔드 없이* 두 기능 모두 subsume.

### 코드 변경 없음

## v2.5.2 - 태블릿 UX 다듬기 (Tablet polish bundle) - 2026-05-09

### 수정
- **펼친 노트 리스트가 status bar 영역까지 surfaceVariant 색을 침범하던 문제** — `Modifier.systemBarsPadding() + consumeWindowInsets(WindowInsets.systemBars)` 로 v1.4.2 collapsed-rail 패턴과 일치시킴.
- **검색/태그/휴지통/보관함 진입 시 status bar가 흰색으로 뚫리며 흰 아이콘이 안 보이던 문제** — 두 갈래 원인 모두 수정:
  1. `Theme.Markleaf` 가 `Light.NoActionBar` 만 정의돼 있어 다크 모드에서도 액티비티 윈도우 배경이 흰색이었음 → `values-night/styles.xml` 에 다크 부모 추가
  2. `enableEdgeToEdge()` 가 액티비티 시작 시점에만 status bar 아이콘 색을 결정 → `MarkleafTheme` 안에서 `WindowCompat.isAppearanceLightStatusBars` 를 매 컴포지션마다 동기화
- **태그/검색/휴지통/보관함 화면에 뒤로가기 버튼 없던 UX** — 4개 화면 모두 `Scaffold + TopAppBar + 뒤로 화살표` 추가, NavHost가 `popBackStack` 와이어링.

### 인프라
- **Macrobenchmark 첫 실 디바이스 실측 (Lenovo TB320FC, Android 15)**: cold median 326ms, warm 113ms, hot 57ms — §2.1 *빠름 우선* 을 *증거 기반* 으로 확정.
- profileinstaller 1.3.1 → 1.4.0, benchmark-macro-junit4 1.2.4 → 1.3.0 (API 35 지원). benchmark build type을 non-debuggable + `<profileable shell="true" />` 로 정상화.
- `/benchmark/build` `.gitignore` 추가.

## v2.5.1 - 테마 선택 (Theme picker, green default restored) - 2026-05-08

### 변경
- **기본 테마를 Markleaf 그린으로 되돌림.** v1.5에서 Material You가 기본값이 되며 Android 12+ 기기에서는 사용자 월페이퍼 색을 따라가 그린이 사라졌었음. 사용자 명시 의견("leaf와 비슷한 그린이 좋다")에 따라 *원래 정체성으로 복귀*.
- **설정에서 테마 선택 가능:** 설정 → "테마" 섹션에 두 옵션:
  - **Markleaf 그린** (기본) — 앱 이름의 leaf와 어울리는 원래 정적 팔레트
  - **Material You** — Android 12+ 시스템 월페이퍼 기반 동적 색상 (이전 기본값)
- 변경 즉시 반영 — `MainActivity` 가 settings flow를 collect해 ColorPalette 변경마다 `MarkleafTheme` 가 새 색상으로 리컴포즈.

## v2.5.0 - 이미지 첨부 부활 (Image Attachments Restored) - 2026-05-08

### 새로운 기능 (v1.2.0 결정 의식적 reversal)
- **이미지 첨부 부활:** 에디터 툴바에 이미지 아이콘이 추가되어 SAF 파일 피커로 이미지를 고르면 앱 private 디렉터리(`<filesDir>/attachments/<noteId>/<id>.<ext>`)로 자동 복사되고, 본문에 표준 마크다운 `![](attachments/...)` 가 삽입됩니다. 미리보기 모드에서 Coil 로 inline 렌더.
- **권한 0:** SAF 가 파일 접근을 책임지므로 `READ_MEDIA_IMAGES` 같은 미디어 권한 *추가하지 않음*. INTERNET 권한도 그대로 0.
- **마크다운 round-trip:** 본문에 표준 `![alt](path)` 만 들어가므로 다른 마크다운 도구에서도 그대로 읽힘. v2.1 폴더 sync 와도 호환 — `.md` 파일에 같이 동기화됨 (단, 첨부 파일 자체는 별도 폴더에 있어 sync 대상 외 — v2.5.x로 보류).

### 데이터
- **DB 스키마 v10 → v11:** `attachments` 테이블 재도입. `(id PK, noteId FK CASCADE, fileName, mimeType, addedAt)`. 메타데이터 전용 — 실제 파일은 디스크. 노트 영구 삭제 시 cascade로 row 삭제 (파일 삭제 cleanup 은 v2.5.x).

### 새 의존성
- `io.coil-kt:coil-compose:2.6.0` (Apache 2, F-Droid 친화). 이미지 로딩만 담당, 네트워크 요청 0.

### 보류 (v2.5.x)
- 첨부 파일 자체의 v2.1 폴더 sync 동기화
- 노트 삭제 시 disk 파일 cleanup
- 인라인 이미지 (paragraph 안에 텍스트와 섞인 경우) 렌더링
- 이미지 크기 조절 / 캡션 / alt 편집 UI

## v2.4.0 - 위키링크 부활 (Wikilinks Restored) - 2026-05-08

### 새로운 기능 (v1.2.0 결정 의식적 reversal)
- **`[[Title]]` 위키링크 부활:** 본문에 `[[다른 노트 제목]]` 을 입력하면 미리보기에서 클릭 가능한 링크로 렌더됩니다 (primary 색 + 밑줄). 클릭하면 해당 제목의 노트로 이동, 없으면 새 노트가 자동 생성됩니다 (Bear/Obsidian 동일 컨벤션).
- **Backlinks panel:** 미리보기 모드 하단에 *이 노트를 참조한 다른 노트* 섹션이 자동 표시됩니다. 다른 노트가 `[[현재 노트 제목]]` 으로 링크하면 그 노트가 backlinks 목록에 나타나고, 클릭해서 이동 가능.
- **저장 시 자동 인덱싱:** 노트 1초 디바운스 자동 저장 안에 위키링크 추출이 추가되어, 새 링크/제거된 링크가 즉시 backlinks 그래프에 반영됨. 태그 인덱싱과 동일 패턴.

### 데이터
- **DB 스키마 v9 → v10:** `note_links` 테이블 재도입. `(sourceNoteId, targetTitle, normalizedTitle, position)` PK + `notes` cascade. v1.x의 동일 이름 테이블이 v9 마이그레이션에서 dropped됐었기 때문에 fresh 생성. 기존 노트는 다음 자동 저장 시 인덱싱됨.

### 이력 정합성
v1.2.0에서 *명시적으로 제거*된 기능을 사용자의 의식적 결정 (post-MVP, "확장에 가깝다") 으로 부활. 기존 제거 사유였던 "두 번째 두뇌 스타일은 가치관 어긋남" 논거는 MVP-era에 한정됐음을 메모리(`feedback_lightweight_bias`)에 기록.

## v2.3.0 - 공개 마크다운 파서 (CommonMark library swap) - 2026-05-08

### 내부 변경 (사용자 화면 영향 미세)
- **`SimpleMarkdownPreview` 손파서 → `commonmark-java 0.24.0` 로 교체.** v2.0에서 보류했던 Phase B. 이제 위키링크/이미지/하이라이트 등 *실제 확장 도입* (v2.4+) 의 기반.
- **확장 패키지:** `commonmark-ext-yaml-front-matter` (frontmatter), `commonmark-ext-footnotes` (각주), `commonmark-ext-gfm-strikethrough` (취소선), `commonmark-ext-task-list-items` (체크박스). 모두 BSD-2-clause, F-Droid 친화.
- **`CommonMarkPreviewAdapter`** — AST → 기존 `PreviewLine`/`PreviewInlineSegment` 모델 변환. 렌더러(`MarkdownPreviewList`)는 변경 없음.
- **GitHub callout 처리** — `> [!NOTE]` 패턴은 CommonMark 표준이 아니라 우리가 BlockQuote 본문 prefix 매칭으로 인식.

### Spec 정합성으로 인한 미세 동작 변화
- *Setext 헤딩* 인식: `Body\n---` 은 이제 *H2 헤딩* 으로 처리 (기존 손파서는 BODY+HR로 잘못 처리). 가로선을 원하면 `---` 앞뒤에 빈 줄.
- *각주 참조*는 *해당 정의가 같은 문서에 있을 때만* 인식 (CommonMark spec). 참조만 있고 정의가 없으면 일반 텍스트.
- *블록 사이 빈 줄*은 더 이상 `EMPTY` PreviewLine 으로 표면화되지 않음 — 렌더러가 padding으로 시각 간격 처리. 미리보기가 v2.2 이전 대비 약간 더 빽빽.

### 검증
- 단위 테스트 expectation 7개 업데이트 (CommonMark 스펙 동작 반영). 테스트 의도 동일하게 유지하되 실제 파서 출력에 맞게 조정.
- Roborazzi 골든 14개 + 4개 (preview + editor live) 모두 재기록.

### 보류 (빌드 정리)
- `:benchmark` 모듈 빌드 산출물 495개가 v2.2.0 commit에 잘못 포함. v2.3에서 `.gitignore`에 `/benchmark/build` 추가하고 캐시 untrack. v2.2.0 태그 자체는 immutable이라 그대로 둠.

## v2.2.0 - 성능 측정 인프라 (Macrobenchmark) - 2026-05-08

### 새로운 인프라
- **`:benchmark` 모듈 신설** — Macrobenchmark 1.2.4 기반의 성능 측정 전용 Gradle 모듈. APK에는 영향 0 (벤치마크 의존성은 별도 모듈, app은 `androidx.profileinstaller:1.3.1` 만 추가).
- **StartupBenchmark** — 콜드/웜/핫 시작 시간 측정 (5회 반복). §2.1 *빠름 우선* 을 *증거 기반*으로 검증.
- **ScrollBenchmark** — 노트 목록 fling 스크롤 jank 측정 (`FrameTimingMetric`). 90th-percentile 프레임 duration이 회귀 시 빨간불.
- **`benchmark` build type** — 앱 빌드의 release-mirror + debuggable. `:benchmark:connectedBenchmarkAndroidTest` 가 이 빌드 위에서 측정 (실제 디바이스 또는 에뮬레이터 필요. Robolectric 위에선 작동 안함 — 의도된 한계).

### 의도적 비포함
- CI 자동 실행 — Macrobenchmark는 실 디바이스/에뮬레이터 필요라 매 PR마다 돌리는 건 비싸다. 필요 시 `workflow_dispatch` 로 추후 추가 가능.
- 베이스라인 프로파일 자동 생성 — v2.2.x로.

## v2.1.1 - 동기화 마감 (Auto-reconcile + CI golden re-record) - 2026-05-08

### 새로운 기능
- **앱 포그라운드 복귀 시 자동 reconcile:** 동기화 폴더가 설정돼 있으면 앱이 RESUMED 상태로 돌아올 때 폴더의 `.md` 변경분을 자동으로 가져옵니다. 60초 throttle로 폴더 IO 폭주 방지. 충돌 규칙은 v2.1.0 그대로 — *file이 strictly newer일 때만* DB 업데이트, silent overwrite 위험 0.
- **CI에서 골든 재기록 워크플로:** GitHub Actions에 `workflow_dispatch` 트리거 + `record_roborazzi: true` 입력 추가. Linux 런너에서 `recordRoborazziDebug` 돌려 새 골든을 artifact로 업로드. 사용자가 다운받아 commit하면 Windows record와 Linux verify 사이의 폰트 hint 차이가 사라져 `changeThreshold` 를 0.05f → 0.005f로 타이트하게 조일 수 있음.

### 의도적 안전 마진 (v2.1.0과 동일)
- 노트 *삭제* 동기화 여전히 미구현
- 충돌 시 양 버전 보존 UI 미구현 (현재: 최근 win)

## v2.1.0 - 다중 기기 동기화 (Folder Mirror Sync) - 2026-05-08

### 새로운 기능
- **다중 기기 동기화 — 우리 서버 0, INTERNET 권한 0:** 사용자가 SAF로 폴더 한 곳을 지정하면, 노트가 저장될 때마다 약 1초 후 그 폴더에 `.md` 파일로 자동 미러링됩니다. 그 폴더가 Dropbox / Drive / Syncthing / OneDrive / NAS 마운트 등으로 동기화되고 있다면, *Markleaf 자체는 네트워크 호출 없이* 다중 기기 작동. CloudKit 같은 잠금형 백엔드 대신 사용자가 자기 데이터의 위치를 정함.
- **노트 ↔ 파일 라운드트립 가능한 frontmatter:** 각 `.md`에 `markleaf_id`, `created_at`, `updated_at`, `pinned`, `archived` 가 표준 YAML frontmatter로 저장됩니다. Obsidian / VSCode / GitHub 등에서 그대로 열림. 외부 도구가 추가한 임의 키(`obsidian_tag` 등)는 round-trip 시 그대로 보존.
- **수동 "지금 동기화" 버튼:** 다른 기기에서 수정된 `.md` 변경분을 가져와 DB에 반영합니다. 충돌 시 *최근 수정본 우선* (file `lastModified` vs `updatedAt`, 2초 슬랙).

### 의도된 안전 마진
- **삭제는 동기화하지 않습니다.** v2.1.0은 *생성·수정만* 양방향 sync. DB→파일 자동 삭제, 파일→DB 자동 삭제는 가장 위험한 작업이라 보류 (가장 나쁜 시나리오 = "다른 기기에 안 지운 사본이 남음" — 회복 가능). 휴지통은 각 기기에서 따로 관리.
- **앱 시작 시 자동 reconcile 없음.** 다른 기기 변경분을 가져오는 건 사용자가 명시적으로 "지금 동기화" 버튼을 눌러야 작동. 백그라운드에서 silent overwrite 위험 0.
- **충돌은 최근 우선.** 두 기기 동시 수정 시 가장 최근 `updated_at`이 win. 양 버전 보존 UI는 v2.1.x로 보류.

### 설정 화면
- 새 "다중 기기 동기화 (폴더 미러)" 섹션 — *동작 원리* 가 명시적으로 설명됨 (3-4줄 카피 + 권장 폴더 위치 예시 + 행동 요약 4줄). 사용자가 세팅 후 어떻게 작동하는지 명확하게 알 수 있도록 의도적으로 carrying.
- 폴더 선택 / 변경 / 끄기 / 지금 동기화 4개 액션. persistent URI permission 자동 처리.

### §2 가치관 정렬
- §2.2 *로컬 우선* — INTERNET 권한 추가 0, 우리 서버 0. *spirit 유지*: 사용자가 데이터 위치를 직접 정하고, sync 인프라는 사용자가 신뢰하는 외부 도구가 담당.
- §2.3 *Plain Text/Markdown* — 노트가 표준 `.md` 파일로 사용자 파일시스템에 그대로. lock-in 0.
- §2.6 *안전 기본값* — 자동 삭제 sync 의도적 회피, last-write-wins 충돌 규칙 명시.

## v2.0.0 - 라이브 프리뷰 Bear-급 (Inline Rich Rendering) - 2026-05-08

### 새로운 기능
- **헤딩이 입력하는 즉시 *진짜로* 큽니다.** `# 제목` 을 치는 순간 그 줄이 H1 사이즈(24sp Bold), `## 부제` 는 H2 (20sp), `### 섹션` 은 H3 (18sp) 로 인라인 렌더링됩니다. 별도 미리보기 모드로 가지 않아도 됨.
- **굵게가 *진짜로* 굵습니다.** `**bold**` 가 SemiBold → Bold (FontWeight.Bold) 로 강화. 이탤릭·취소선·인라인 코드는 기존 의도된 스타일 유지.
- **마크다운 마커가 시각적으로 retreat 합니다.** `#`, `**`, `_`, `~~`, 백틱, `[`, `](`, `)` 등 마커 문자들이 muted color + Normal weight + Normal style로 재설정되어, 옆의 rich-styled 콘텐츠와 시각적 위계가 분명해집니다. Bear의 핵심 체감 차이.

### 동기
- §2.5 *단순하지만 허전하지 않게* + §2.9 *기능 수보다 속도와 디자인* 정신에서, 새 기능을 더하지 않고 기존 *글쓰기 흐름의 깊이* 를 강화. v1.9에서 깐 Roborazzi 시각 회귀망 위에 자신감 있게 진행됨.

### 검증
- `MarkdownSyntaxHighlighterTest` 에 fontSize/fontWeight 기대값 검증 5개 추가.
- 라이브 에디터 모드 시각 골든 4개 신규 (헤딩 라이트/다크, 인라인 emphasis, 혼합 문서) — 향후 회귀를 PR diff에서 즉시 잡음.

### 보류
- 손파서 → CommonMark 라이브러리 교체는 *실제로 위키링크/하이라이트 같은 마크다운 확장을 도입할 때* 까지 보류. 추측 기반 인프라 리팩터를 §2.9에 맞춰 회피.

## v1.9.0 - 시각 회귀 그물망 (Roborazzi Snapshot Tests) - 2026-05-08

### 개발 인프라 (사용자 화면 변화 없음)
- **Roborazzi 시각 스냅샷 테스트 도입:** 라이브 프리뷰 렌더링이 의도하지 않게 바뀌면 CI에서 빨간불이 들어옵니다. 14개 골든 이미지로 시작 — 헤딩, 리스트, 체크박스, 인라인 스타일, blockquote, code block, 콜아웃 5종 (NOTE/TIP/IMPORTANT/WARNING/CAUTION 중 대표 셋), frontmatter, 각주, 통합 문서 — 라이트/다크 양쪽 변형 포함. JVM에서 Robolectric으로 돌아 에뮬레이터 불필요.
- **GitHub Actions 통합:** `./gradlew verifyRoborazziDebug` 가 main push / PR 빌드에 추가. 회귀 발생 시 diff 이미지가 artifact로 업로드되어 PR에서 다운받아 확인 가능.
- **MarkdownPreviewList 컴포저블 추출:** `EditorScreen.kt`에 인라인으로 있던 미리보기 렌더링 코드를 새 `core/markdown/preview/MarkdownPreviewList.kt` 로 분리. 같은 렌더러를 에디터와 테스트가 공유 → 갈라지지 않음.

### 동기
- v1.7 직후 §2 가치관 점검에서 "라이브 프리뷰는 Bear의 강점인데 우리는 화면을 사람 눈으로만 검증하고 있다" 가 드러남. 다음 사이클 (v2.0의 인라인 rich rendering, v2.1의 sync) 에서 *진짜* 큰 변경이 들어오기 전에 그물망부터 두는 것.

### 의존성
- `io.github.takahirom.roborazzi:1.20.0` (Apache 2.0) — testImplementation 전용. APK에 포함 0.
- `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` — 동일하게 testImplementation.

## v1.8.0 - 표면 정리 (Chrome Consolidation) - 2026-05-08

### 정리 (기능 추가 0, 시각 밀도 ↓)
- **노트 목록 상단바 5 → 3 (+overflow):** 검색·태그·보관함·휴지통·설정 5개가 나란히 있던 것을 검색·태그 두 개만 primary로 두고, 보관함·휴지통·설정을 새 ⋮ 오버플로 메뉴로 묶었습니다.
- **에디터 상단바 5 → 3 (+overflow):** 검색·집중·미리보기·공유·휴지통 5개를 검색·미리보기·공유 셋 primary + ⋮ 오버플로(집중 모드 / 휴지통으로 이동)로 재구성했습니다. 자주 쓰는 액션(미리보기, 공유)은 한 탭으로 유지.
- **설정 섹션 5 → 4:** v1.5에서 추가됐던 단일 스위치 "화면 보안" 섹션을 *개인정보* 섹션으로 흡수했습니다. 스위치 자체는 그대로 동작.

### 동기
- v1.5–1.7 세 사이클이 각자 한두 개씩 상단바·설정에 항목을 추가하면서 *AGENT_SPEC §2.5 "단순하지만 허전하지 않게"* 의 임계점에 다가가고 있었습니다. 새 기능 0의 정리 사이클로 다시 호흡 확보.
- 모든 항목은 그대로 접근 가능합니다 — 위치만 이동.

### 데이터
- 데이터베이스 스키마 변경 없음.

## v1.7.0 - 보관함 + 접근성 마감 (Archive UI + Spec Closure) - 2026-05-08

### 새로운 기능
- **보관함 (Archive UI):** 노트 목록에서 길게 누르면 표시되는 메뉴에 "보관" 항목이 추가되었습니다. 보관된 노트는 메인 목록·검색 결과에서 제외되며, 노트 목록 상단바의 새 보관함 아이콘(혹은 태블릿 동일 위치)으로 별도 화면을 열어 조회할 수 있습니다. 보관함 화면에서 길게 눌러 "보관 해제" 또는 "휴지통으로 이동"을 선택할 수 있습니다. *`Note.archived` 필드는 v1.0부터 존재했지만 진입점이 없어 사실상 dead field였던 상태를 정식으로 닫습니다 (AGENT_SPEC §7 *있으면 좋은*의 마지막 미완 항목).*

### 접근성 검증 (#76)
- **TalkBack/contentDescription:** 모든 IconButton과 클릭 가능한 의미 단위 노드가 명시적 라벨을 가짐을 확인. 데코레이티브 아이콘(DropdownMenu leadingIcon, 대시보드 카드 그래픽)은 `contentDescription = null`로 두어 텍스트와 중복 발화되지 않도록 의도적으로 유지.
- **터치 타겟:** Material 3 `IconButton` 기본 48dp 영역, `DropdownMenuItem` 기본 48dp 높이, 노트 행/보관 행 전체 클릭 영역(>=56dp)이 WCAG 2.5.5 AA를 충족.
- **색상 대비:** 라이트/다크 모두 surfaceVariant↔onSurfaceVariant 약 11:1 / 6:1, primary↔primaryContainer 약 5.5:1 / 5:1 — 모두 WCAG AA 4.5:1 이상.

### 데이터
- 데이터베이스 스키마 변경 없음. `archived` 컬럼은 v1.0부터 존재했고 메인 쿼리/검색 쿼리에 `AND archived = 0` 만 추가되었습니다.

### 마감
- AGENT_SPEC §7 *반드시 포함* 16/16, *있으면 좋은* 7/7 모두 충족 — MVP 완료 기준이 정식으로 닫혔습니다.

## v1.6.0 - 마크다운 표현력 + MVP 내보내기 복구 (Markdown Expressiveness + Export Restored) - 2026-05-08

### 새로운 기능 (마크다운)
- **GitHub식 콜아웃 `> [!NOTE]`:** 인용 블록 첫 줄을 `[!NOTE]`, `[!TIP]`, `[!IMPORTANT]`, `[!WARNING]`, `[!CAUTION]` 중 하나로 선언하면 미리보기에서 해당 종류에 맞는 색상 박스로 렌더링됩니다 (`WARN`/`DANGER` 별칭도 인식).
- **YAML 프론트매터 인식:** 문서 상단의 `---` ... `---` 블록을 메타데이터 영역으로 분리해 미리보기에서 작은 모노스페이스 박스로 표시합니다. 본문 중간의 `---`는 기존대로 가로선으로 처리됩니다.
- **각주 `[^1]` / `[^1]: ...`:** 본문의 각주 참조는 위첨자로, 정의 라인은 미리보기 하단에 별도 행으로 표시됩니다. 각주 사이의 클릭 점프는 v1.7+로 미룹니다.
- **Tab/Shift+Tab 들여쓰기:** 에디터에서 Tab 키를 누르면 현재 줄 시작에 2칸 공백이 추가되고, Shift+Tab은 제거합니다. 여러 줄을 선택한 상태에서는 모든 선택 줄에 일괄 적용됩니다 (블루투스 키보드·태블릿 사용자 대상).

### 새로운 기능 (MVP 내보내기 복구)
- **단일 노트 .md 파일 저장:** 에디터 상단바 공유 버튼이 "공유 시트로 보내기" / "**`.md` 파일로 저장**" 두 항목 메뉴로 확장되었습니다. SAF `ACTION_CREATE_DOCUMENT` 로 사용자가 직접 위치/이름을 정해 저장합니다.
- **전체 노트 일괄 내보내기:** 설정 화면에 "데이터" 섹션이 추가되었습니다. SAF `ACTION_OPEN_DOCUMENT_TREE` 로 폴더를 선택하면 휴지통을 제외한 모든 노트가 각각의 `.md` 파일로 저장됩니다. *AGENT_SPEC §7 반드시 포함의 마지막 두 항목으로, ExportUtil/ExportAllNotes 코드는 v0.x부터 존재했지만 UI에 wired되지 않아 사실상 기능이 없던 상태였습니다 — v1.6에서 정식으로 복구.*

### 데이터
- 데이터베이스 스키마 변경 없음. 새 마크다운 문법은 모두 본문 텍스트 안에서 동작합니다.

## v1.5.0 - 플랫폼 마감 (Platform Polish) - 2026-05-08

### 새로운 기능
- **Material You 다이내믹 컬러 (#59):** Android 12 이상 기기에서 시스템 월페이퍼 색을 따라 앱 테마가 자동으로 맞춰집니다. Android 11 이하는 기존 그린 색상을 폴백으로 유지합니다.
- **예측 뒤로가기 제스처 (#27):** `enableOnBackInvokedCallback`을 켜 Android 13+의 새 백 제스처 미리보기 애니메이션이 동작합니다. NavHost가 자동으로 새 dispatcher와 연동되어 추가 코드 없이 뒤로 가기 동작 자체는 그대로 유지됩니다.
- **단일 노트 공유:** 에디터 상단바에 공유 아이콘이 추가되어 시스템 공유 시트로 노트를 .md 파일로 보낼 수 있습니다 (Markor, Telegram, Drive 등). 본문이 EXTRA_TEXT에도 동봉되어 텍스트만 받는 앱에도 폴백.
- **공유 시트로 받은 텍스트 → 새 노트:** 다른 앱에서 "Markleaf로 공유"를 선택하면 본문(필요 시 제목 포함)이 채워진 새 노트가 즉시 열립니다. `text/plain` MIME 만 받습니다.
- **스크린샷·최근 앱 차단 (#47):** 설정 화면에 "화면 보안" 섹션을 추가했습니다. 켜두면 `FLAG_SECURE`가 적용되어 노트 본문이 시스템 스크린샷과 최근 앱 미리보기에 표시되지 않습니다 (기본값: 꺼짐).

### 데이터
- 데이터베이스 스키마 변경 없음. 새 설정값 `screenshot_protection`은 DataStore에 저장됩니다.

## v1.4.2 - 접힌 노트 리스트 레일 인셋 보강 (Collapsed Rail Inset Fix) - 2026-05-08

### 수정
- **태블릿 접힌 노트 리스트 레일이 상태바와 겹치던 문제 해결:** v1.4.1에서 `systemBarsPadding`을 안쪽 Box에 적용해 아이콘은 상태바 밑으로 내려왔지만, 바깥 `Surface`의 회색 배경(`surfaceVariant`)은 여전히 상태바 영역까지 올라가 시계와 겹치는 잔여 문제가 있었습니다. 이번엔 `Surface` 자체에 `systemBarsPadding`을 적용해 회색 배경이 상태바 아래에서만 그려지도록 했습니다. 그 위 영역에는 부모 Row의 배경색(에디터 페인과 동일)이 보여 시각적으로 깔끔히 통일됩니다.

## v1.4.1 - 시스템 바 인셋 통일 (Unified System-Bar Insets) - 2026-05-08

### 수정
- **노치/펀치홀 없는 기기에서 상단 알림바 겹침 문제 해결:** Galaxy S24 같은 노치 있는 기기에서는 정상이지만 Lenovo Y700 2세대 같은 노치 없는 태블릿에서 노트 본문이 알림 영역 밑으로 들어가던 문제를 해결했습니다. `MainActivity.onCreate()` 첫 줄에서 `enableEdgeToEdge()`를 호출해 안드로이드 버전과 기기에 상관없이 동일한 edge-to-edge 동작을 보장하고, Scaffold가 없는 태그·검색·휴지통 화면과 태블릿 접힌 노트 리스트 레일에는 `Modifier.systemBarsPadding()`을 추가했습니다. Material 3 Scaffold + TopAppBar를 쓰는 화면(노트 목록, 에디터, 설정, 개인정보 대시보드)은 추가 작업 없이 자동으로 정확한 인셋이 들어갑니다.

## v1.4.0 - 정리와 글쓰기 습관 (Organization And Writing Habits) - 2026-05-08

### 새로운 기능
- **태그 계층화 (`#parent/child`):** 본문에 `#project/site`, `#meeting/team-a`처럼 슬래시로 태그를 중첩할 수 있습니다. 태그 화면은 자동으로 부모-자식 트리로 표시되며, 자식 태그는 들여쓰기와 함께 부드러운 보조 색상으로 그려집니다. 한글 태그도 똑같이 동작합니다 (`#프로젝트/현장`).
- **집중 모드 (Focus Mode):** 에디터 상단바의 집중 아이콘을 누르면 툴바, 통계 footer, Markdown 라이브 하이라이팅, 미리보기/휴지통 버튼이 모두 숨겨집니다. 본문만 남는 조용한 글쓰기 환경. 다시 누르면 되돌아옵니다.
- **노트 안에서 찾기 (Find in Note):** 에디터 상단바의 돋보기 아이콘으로 검색 바를 열어 현재 노트 안에서 텍스트를 빠르게 탐색할 수 있습니다. 대소문자 무시 매칭, 이전/다음 결과 이동, `현재/전체` 카운트 표시.

### 데이터
- 데이터베이스 스키마 변경 없음. 태그 정규식만 수정되어 기존 태그는 그대로, 새로 입력한 슬래시 태그도 인식됩니다.

## v1.3.1 - 온보딩 노트와 구현 동기화 (Starter Notes Aligned With Implementation) - 2026-05-08

### 수정
- **샘플 노트 재작성:** v1.2.0에서 제거한 위키 링크(`[[Title]]`)와 ZIP 백업을 여전히 안내하던 기본 4개의 시작 노트를, 현재 앱과 일치하도록 영어/한국어/스페인어 모두 다시 썼습니다. 새 시작 노트는 v1.3.0의 12개 툴바 버튼, 스마트 Enter 자동 이어쓰기, 길게 누르기 핀/휴지통 메뉴, 날짜별 그룹화, 그리고 `.md` 단일/전체 내보내기와 휴지통 안전망을 안내합니다.

## v1.3.0 - 글쓰기 도구로의 진화 (Writing Tool Evolution) - 2026-05-08

### 새로운 기능
- **에디터 툴바 대폭 확장:** 제목 순환(`#` → `##` → `###` → 평문), 글머리 기호, 번호 매기기, 인용, 코드 블록, 구분선, 취소선, 인라인 코드 버튼을 추가했습니다. 기존 4개에서 12개로 늘려 Bear급 빠른 마크다운 작성 경험을 제공합니다.
- **스마트 자동 이어쓰기:** `- ` `1. ` `> ` `- [ ] ` 등의 prefix가 있는 줄에서 Enter를 누르면 다음 줄에 같은 prefix가 자동 삽입됩니다. 번호 매기기는 자동으로 증가하며, 빈 prefix 줄에서 Enter를 누르면 prefix가 자동으로 제거되어 리스트를 종료할 수 있습니다.
- **노트 핀 토글 UI:** 노트 목록에서 길게 누르면 드롭다운 메뉴가 열리며, "고정"/"고정 해제"와 "휴지통으로 이동"을 선택할 수 있습니다. 고정된 노트는 핀 아이콘과 함께 목록 최상단의 "고정됨" 섹션에 표시됩니다.
- **노트 목록 날짜 그룹화:** 노트가 "고정됨 / 오늘 / 어제 / 지난 7일 / 이전" 섹션으로 자동 그룹화되어 시간 흐름을 파악하기 쉬워졌습니다 (Bear의 핵심 무드).
- **에디터 통계 표시:** 본문 하단에 단어 수 / 글자 수 / 예상 읽기 시간을 실시간으로 표시합니다 (스펙 §7 *있으면 좋은 기능* 반영).

### 데이터
- 기존 데이터베이스 스키마 변경 없음 (v9 유지). `pinned` 컬럼은 v1.0 시절부터 존재했으며 이제 UI에서 토글 가능합니다.

## v1.2.0 - 가벼움으로 회귀 (Lightweight Realignment) - 2026-05-08

### 새로운 기능
- **노트 삭제 진입점 복구:** 에디터 상단바에 휴지통 버튼을 추가하고, 노트 목록에서 길게 누르면 확인 다이얼로그를 거쳐 휴지통으로 보낼 수 있도록 했습니다. 그동안 휴지통 화면은 있지만 거기로 가는 길이 없던 치명적인 사용성 결함을 수정했습니다.

### 정리 (가벼운 마크다운 앱 가치관 복원)
- **노트 목록 상단 대시보드 제거:** 총 노트 / 고정 / 태그 카운트 카드를 없애 목록 본연의 화면을 차지하지 않도록 했습니다.
- **위키 링크 / 백링크 제거:** 두 번째 두뇌(second-brain) 스타일의 `[[Title]]` 링크 인덱스, 백링크 패널, Quick Open Links 검색 섹션을 모두 걷어냈습니다. 일반 Markdown 링크는 그대로 사용 가능합니다.
- **이미지 첨부 제거:** 첨부 테이블, 이미지 피커, Coil 의존성, 그리고 미디어 저장소 권한(`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_EXTERNAL_STORAGE`)을 모두 삭제했습니다.
- **버전 히스토리(스냅샷) 제거:** 자동 스냅샷 테이블/DAO와 복원 다이얼로그를 제거했습니다. 자동 저장과 휴지통이 이미 되돌리기 안전망 역할을 합니다.
- **테이블 / 수식 미리보기 제거:** 스펙 §7에서 MVP 제외로 명시한 표·수식 블록 렌더링을 제거했습니다(평문 입력 자체는 자유).
- **ZIP 백업/복원 제거:** 무거운 사이드카(첨부·링크·스냅샷) 동봉 형식이라 *데이터가 특정 앱에 갇히지 않아야* 한다는 원칙과 어긋나 폐기했습니다. 단일/전체 `.md` 내보내기는 그대로 유지됩니다.
- **툴바 토글 설정 제거:** 굵게/기울임/체크박스/링크 4개 버튼이 항상 보이도록 단순화하고, 7개의 ON/OFF 스위치 메타 설정을 걷어냈습니다.
- **알림 권한 제거:** 실제로 알림을 보내지 않으면서 선언만 되어 있던 `POST_NOTIFICATIONS`와 권한 요청 화면을 삭제했습니다.
- **체크리스트 진행률 인디케이터 제거:** 에디터 하단 진행률 바와 헬퍼 컴포저블을 정리했습니다.
- **드래그 앤 드롭 재정렬 제거:** 길게 누르기를 휴지통 동작에 양보했습니다(기존 구현은 long-press와 충돌해 삭제 동작 자체가 동작하지 않던 버그의 원인이었습니다).

### 데이터
- **DB 스키마 v9 마이그레이션:** `note_snapshots`, `note_links`, `attachments` 세 테이블을 드롭합니다. 노트/태그/검색 인덱스는 그대로 유지됩니다.

### 의존성
- `io.coil-kt:coil-compose:2.5.0` 의존성을 제거했습니다.

## v1.1.21 - 플레이 콘솔 제출 마감 정리 (Play Console Submission Finalization) - 2026-05-07

### 개선
- **릴리즈 버전 상향:** 최종 제출 마감본으로 `versionCode`를 `51`, `versionName`을 `1.1.21`로 상향했습니다.
- **릴리즈 파이프라인 보강:** 태그 릴리즈 CI에서 signed AAB artifact(`markleaf-release-aab`)를 수집할 수 있도록 워크플로우를 정리했습니다.
- **스토어 등록정보 준비:** Play Console 제출용 아이콘/피처 그래픽 리소스를 추가했습니다.
- **이슈 가독성 정리:** 깨진 인코딩으로 읽기 어려웠던 GitHub 이슈 제목/본문을 정리했습니다.

## v1.1.20 - 플레이 스토어 API 레벨 대응 (Play Target API Compliance) - 2026-05-07

### 수정
- **Play 제출 기준 대응:** `compileSdk`와 `targetSdk`를 `35`로 상향해 2025-08-31 이후 Google Play target API 정책 기준을 충족하도록 맞췄습니다.
- **릴리즈 버전 상향:** Play 제출용 빌드 계보를 유지하기 위해 `versionCode`를 `50`, `versionName`을 `1.1.20`으로 상향했습니다.

## v1.1.19 - 릴리즈 모니터링 버전업 (Release Monitoring Version Bump) - 2026-05-06

### 개선
- **릴리즈 버전 상향:** GitHub 태그 릴리즈 재실행 및 이력 분리를 위해 `versionCode`를 `49`, `versionName`을 `1.1.19`로 상향했습니다.
- **릴리즈 모니터링 루프 실행:** 태그 푸시 후 GitHub Actions 빌드/테스트/릴리즈 워크플로우 완료 상태를 추적하는 운영 루프를 적용했습니다.

## v1.1.18 - 릴리즈 권한 복구 및 대규모 기능 업데이트 (Release Permissions Recovery & Major Feature Update) - 2026-05-06

### 새로운 기능
- **No-Cloud 인증 보증:** 앱이 네트워크 권한 없이 동작하며 데이터를 외부로 전송하지 않음을 증명하는 No-Cloud 인증 문서(`docs/NOCLOUD_CERTIFICATION.md`)를 추가했습니다.
- **인앱 개인정보 대시보드:** 설정에서 앱의 개인정보 보호 원칙과 로컬 데이터 저장 현황을 한눈에 확인할 수 있는 대시보드를 추가했습니다.
- **체크리스트 진행률 시각화:** 노트 목록과 에디터에서 체크리스트의 완료 상태를 진행 바와 퍼센트로 표시합니다.
- **홈 화면 위젯 (빠른 작성):** 홈 화면에서 한 번의 탭으로 즉시 새 노트를 작성할 수 있는 위젯을 추가했습니다.
- **드래그 앤 드롭 노트 재정렬:** 노트 목록에서 롱 프레스 후 드래그하여 수동으로 노트 순서를 변경할 수 있습니다.

### 개선
- **이슈 백로그 고도화:** 기존 53건의 이슈를 기술적으로 구체화하고 50건의 신규 제안을 추가하여 총 103건의 상세 기술 명세(`docs/ISSUE_BACKLOG_DETAIL.md`)를 작성했습니다.
- **GitHub Issues 일괄 등록:** 작성된 103건의 명세를 GitHub Issues에 자동 등록하여 프로젝트 로드맵 가시성을 확보했습니다.
- **릴리즈 워크플로우 권한 수정:** GitHub Actions의 `GITHUB_TOKEN` 권한을 `contents: write`로 수정하여 자동 릴리즈 생성이 실패하던 문제를 해결했습니다.

### 수정
- **마크다운 미리보기 파서 안정화:** 테이블, 수식, 인라인 요소 파싱 중 발생하던 비정상 종료 문제를 수정했습니다.

## v1.1.17 - 이슈 백로그 상세화 및 일괄 등록 (Issue Backlog Refinement & Batch Registration) - 2026-05-06 (Release Failed)
*(이 버전은 GITHUB_TOKEN 권한 부족으로 인해 v1.1.18로 대체되었습니다.)*

## v1.1.16 - CI 컴파일 복구 완료 (CI Compile Recovery Complete) - 2026-05-05

### 수정
- **Notes list 컴파일 복구:** `NotesListScreen.kt`에 섞여 있던 미완성 참조와 잘못된 의존을 정리해 GitHub Actions `assembleDebug` 및 `test`가 다시 통과하도록 복구했습니다.
- **새 복구 버전 발행:** 실패한 빌드 이후 복구 상태를 명확히 하기 위해 `versionCode`를 `46`, `versionName`을 `1.1.16`으로 올렸습니다.

## v1.1.15 - 편집기 링크 툴바 명확화 (Editor Link Toolbar Clarification) - 2026-05-02

### 개선
- **편집기 링크 툴바 명확화:** Markdown 링크와 위키 링크 버튼이 같은 체인 아이콘으로 연속 표시되지 않도록 위키 링크 버튼을 `[[ ]]` 문법 표시로 바꾸고, 편집 툴바 아이콘에 길게 누르기/hover 설명을 추가했습니다.

## v1.1.14 - 릴리즈 인증서 파싱 복구 완료 (Release Certificate Parsing Recovery Complete) - 2026-05-02

### 수정
- **인증서 digest 파싱 수정:** GitHub Actions release job이 `apksigner verify --print-certs` 출력에서 실제 SHA-256 digest 값(`$3`)을 읽도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.13` 태그를 재사용하지 않고 `versionCode`를 `44`, `versionName`을 `1.1.14`로 올려 새 자동 릴리즈 태그를 발행합니다.
- **자동 release 마무리 정합성 보강:** release APK 생성, 선택, 서명 검증, asset 업로드가 모두 동일한 production certificate 기준으로 이어지도록 정리했습니다.

## v1.1.13 - 릴리즈 인증서 진단 출력 추가 (Release Certificate Diagnostics) - 2026-05-02

### 수정
- **서명 진단 로그 추가:** GitHub Actions release job이 `signing-report.txt`, actual digest, expected digest를 로그에 직접 출력하도록 수정해 인증서 불일치 여부를 즉시 확인할 수 있게 했습니다.
- **새 진단 버전 발행:** 실패한 `v1.1.12` 태그를 재사용하지 않고 `versionCode`를 `43`, `versionName`을 `1.1.13`으로 올려 새 자동 진단 태그를 발행합니다.
- **release 검증 가시성 강화:** release signing step이 실패해도 원인을 로그만으로 판별할 수 있도록 했습니다.

## v1.1.12 - 릴리즈 APK 고정 경로 우선 복구 완료 (Release APK Fixed Path Priority Recovery Complete) - 2026-05-02

### 수정
- **고정 release 경로 우선 사용:** GitHub Actions release job이 먼저 `app/build/outputs/apk/release/app-release.apk`를 사용하고, 없을 때만 fallback 탐색을 하도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.11` 태그를 재사용하지 않고 `versionCode`를 `42`, `versionName`을 `1.1.12`로 올려 새 자동 릴리즈 태그를 발행합니다.
- **release 검증 안정성 보강:** 일반적인 AGP release APK 경로를 우선 사용해 debug/release 선택 혼선을 줄였습니다.

## v1.1.11 - 릴리즈 APK 선택 복구 완료 (Release APK Selection Recovery Complete) - 2026-05-02

### 수정
- **release APK 선택 보정:** GitHub Actions release job이 `app/build/**/*.apk` 중 debug APK가 아니라 `release` 경로 또는 이름을 가진 APK만 선택하도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.10` 태그를 재사용하지 않고 `versionCode`를 `41`, `versionName`을 `1.1.11`로 올려 새 자동 릴리즈 태그를 발행합니다.
- **서명 검증 정확성 강화:** release asset 준비와 서명 확인이 동일한 release APK 선택 규칙을 사용하도록 맞췄습니다.

## v1.1.10 - 릴리즈 Gradle 환경변수 복구 완료 (Release Gradle Environment Recovery Complete) - 2026-05-02

### 수정
- **Gradle property 전달 방식 교체:** GitHub Actions release job이 bash 인자 해석에 의존하지 않도록 `ORG_GRADLE_PROJECT_markleaf.requireReleaseSigning=true` 환경변수로 release signing 필수 플래그를 전달하도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.9` 태그를 재사용하지 않고 `versionCode`를 `40`, `versionName`을 `1.1.10`으로 올려 새 자동 릴리즈 태그를 발행합니다.
- **자동 release 안정성 강화:** release task 실행, APK 탐색, 서명 검증, GitHub Release asset 업로드가 모두 shell 인자 파싱 영향 없이 이어지도록 정리했습니다.

## v1.1.9 - 릴리즈 Gradle 실행 복구 완료 (Release Gradle Execution Recovery Complete) - 2026-05-02

### 수정
- **release Gradle 실행 복구:** GitHub Actions release job이 `-Pmarkleaf.requireReleaseSigning=true`를 올바른 Gradle project property로 해석하도록 실행 구문을 `./gradlew -Pmarkleaf.requireReleaseSigning=true :app:assembleRelease`로 바로잡았습니다.
- **새 복구 버전 발행:** 기존 `v1.1.8` 수동 릴리즈는 유지하고, 자동 릴리즈 녹색 복구용으로 `versionCode`를 `39`, `versionName`을 `1.1.9`로 올렸습니다.
- **자동 릴리즈 경로 정합성 보강:** 이제 tag release job은 실제 release task를 수행한 뒤 APK 탐색/서명 확인/asset 업로드 단계로 이어지도록 정합성을 맞췄습니다.

## v1.1.8 - 릴리즈 APK 전체 경로 탐색 복구 완료 (Release APK Full Build Tree Discovery Complete) - 2026-05-02

### 수정
- **빌드 트리 전체 APK 탐색:** GitHub Actions release job이 `app/build/**/*.apk` 전체를 재귀 탐색해 CI 환경별로 달라질 수 있는 실제 release APK 위치를 찾도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.7` 태그를 재사용하지 않고 `versionCode`를 `38`, `versionName`을 `1.1.8`로 올려 새 태그 릴리즈를 발행합니다.
- **release 자동화 탄력성 강화:** 서명 검증과 release asset 준비가 동일한 전체 빌드 트리 APK 탐색 로직을 공유하도록 맞췄습니다.

## v1.1.7 - 릴리즈 APK 재귀 탐색 복구 완료 (Release APK Recursive Discovery Recovery Complete) - 2026-05-02

### 수정
- **재귀 APK 탐색:** GitHub Actions release job이 `app/build/outputs/apk/release/**/*.apk`를 재귀 탐색해 하위 디렉터리에 생성되는 release APK까지 찾도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.6` 태그를 재사용하지 않고 `versionCode`를 `37`, `versionName`을 `1.1.7`로 올려 새 태그 릴리즈를 발행합니다.
- **release 검증 경로 보강:** 서명 검증과 release asset 준비가 동일한 재귀 탐색 결과를 사용하도록 맞췄습니다.

## v1.1.6 - 릴리즈 APK 탐색 복구 완료 (Release APK Discovery Recovery Complete) - 2026-05-02

### 수정
- **APK 탐색 방식 보강:** GitHub Actions release job이 metadata 파일 존재를 가정하지 않고, `app/build/outputs/apk/release/*.apk`에서 실제 생성된 release APK를 직접 찾아 사용하도록 수정했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.5` 태그를 재사용하지 않고 `versionCode`를 `36`, `versionName`을 `1.1.6`으로 올려 새 태그 릴리즈를 발행합니다.
- **릴리즈 경로 단순화:** 서명 검증과 release asset 준비가 동일한 실제 APK 파일 탐색 로직을 공유하도록 맞췄습니다.

## v1.1.5 - 릴리즈 산출물 경로 복구 완료 (Release Artifact Path Recovery Complete) - 2026-05-02

### 수정
- **산출물 경로 동적 해석:** GitHub Actions release job이 `output-metadata.json`에서 실제 release APK 파일명을 읽도록 바꿔, 고정된 `app-release.apk` 경로 가정 때문에 실패하던 서명 확인 단계를 복구했습니다.
- **새 복구 버전 발행:** 실패한 `v1.1.4` 태그를 재사용하지 않고 `versionCode`를 `35`, `versionName`을 `1.1.5`로 올려 새 태그 릴리즈를 발행합니다.
- **릴리즈 파이프라인 정합성 강화:** 서명 검증과 GitHub Release asset 준비가 동일한 metadata 기반 APK 경로를 공유하도록 맞췄습니다.

## v1.1.4 - 릴리즈 태그 복구 완료 (Release Tag Recovery Complete) - 2026-05-02

### 수정
- **bash 인자 순서 보정:** GitHub Actions의 Ubuntu runner에서 Gradle project property가 task 이름에 흡수되지 않도록 `-Pmarkleaf.requireReleaseSigning=true`를 release task 앞에 배치했습니다.
- **재복구 버전 발행:** 실패한 `v1.1.3` 태그를 재사용하지 않고 `versionCode`를 `34`, `versionName`을 `1.1.4`로 올려 새 복구 릴리즈를 발행합니다.
- **복구 기록 정리:** `v1.1.3` 실패 시도와 `v1.1.4` 성공 경로를 구분할 수 있도록 작업 이력과 릴리즈 문서를 갱신했습니다.

## v1.1.3 - 릴리즈 워크플로우 복구 완료 (Release Workflow Recovery Complete) - 2026-05-02

### 수정
- **태그 릴리즈 복구:** GitHub Actions release job에서 `-Pmarkleaf.requireReleaseSigning=true` 인자를 안전하게 전달하도록 수정해 `v1.1.0`~`v1.1.2` 태그 릴리즈 실패 원인을 제거했습니다.
- **새 복구 버전 발행:** Android 업데이트 계보를 안전하게 이어가기 위해 `versionCode`를 `33`으로 올리고 `versionName`을 `1.1.3`으로 상향했습니다.
- **릴리즈 이력 정리:** 실패한 기존 태그를 재사용하지 않고 새 태그 릴리즈로 복구하도록 문서와 작업 기록을 정리했습니다.

## v1.1.2 - 버전 불일치 및 워크플로우 복구 (Version Sync and Workflow Recovery) - 2026-05-02

### 수정
- **릴리즈 워크플로우 복구:** `v1.1.1`에서 퇴행된 상세 릴리즈 제목 추출 로직과 잘못된 빌드 태스크 경로(`:app:assembleRelease`)를 복원했습니다.
- **버전 코드 보정:** 이전 버전과의 충돌 방지를 위해 `versionCode`를 `32`로 상향 조정했습니다.
- **문서 동기화:** 누락된 `v1.1.0` 및 `v1.1.1` 작업 내역을 `progress.md`에 반영하여 문서 정합성을 맞췄습니다.

## v1.1.1 - CI 릴리즈 안정화 (CI Release Stability) - 2026-05-02

### 개선
- **CI 워크플로우 수정:** GitHub Actions에서의 서명 빌드 및 릴리즈 프로세스 오류를 수정했습니다.
- **테스트 안정화:** CI 환경에서 간헐적으로 실패하던 성능 테스트 항목을 제거하여 빌드 안정성을 높였습니다.

## v1.1.0 - 릴리즈 및 대규모 기능 개선 (Comprehensive Release) - 2026-05-02

### 새로운 기능
- **백링크 컨텍스트 스니펫:** 노트 미리보기 및 편집 하단에 해당 노트를 참조하는 백링크들의 문맥 스니펫을 표시합니다.
- **태그별 노트 개수 표시:** 태그 목록 화면에서 각 태그가 몇 개의 노트에서 사용되었는지 숫자로 표시합니다.
- **포괄적 테스트 스위트:** 앱의 모든 기능을 검증하는 50개 항목의 자동화 통합 테스트를 구축했습니다.

### 개선
- **다국어 테스트 지원:** 자동화 테스트 코드가 한국어 등 다국어 환경의 기기에서도 정상 동작하도록 리소스 참조 방식으로 개선했습니다.
- **백업 상태 메시지 상세화:** ZIP 백업 및 복원 시 처리된 데이터 개수를 구체적으로 안내합니다.
- **테마 대비 개선:** 가독성을 높이기 위해 테마의 색상 대비를 조정했습니다.

### 검증
- 기기(SM-S921N, TB320FC) 상에서 50개 시나리오의 통합 테스트 수행 완료
- `./gradlew.bat test` (Unit Tests)
- `./gradlew.bat lintDebug`
- `apksigner verify`

## v1.0.27 - 백업 상태 메시지 개선 (Backup Status Messages) - 2026-05-02

### 개선
- Settings의 ZIP 백업/복원 결과 메시지에 처리된 노트, 첨부, 링크 개수를 표시합니다.
- 백업/복원 실패 시 사용자가 다음에 확인할 수 있는 구체적인 안내 문구를 표시합니다.
- 실패 메시지는 error 색상으로 표시해 성공 상태와 구분합니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest`
- `./gradlew.bat compileDebugKotlin`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.27` release APK 설치 및 실행 확인

## v1.0.26 - 백링크 문맥 표시 (Backlink Context Snippets) - 2026-05-02

### 개선
- 에디터 백링크 목록에서 링크가 등장한 주변 문맥을 함께 표시합니다.
- Preview/Edit 화면의 백링크 항목을 제목 + snippet 구조로 정리했습니다.
- 기존 백링크 제목 탭 이동은 유지했습니다.

### 테스트
- wiki link 주변 문맥이 backlink snippet에 포함되는지 검증하는 repository 테스트를 추가했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.26` release APK 설치 및 실행 확인

## v1.0.25 - 태그 화면 개선 (Tag Counts and Navigation) - 2026-05-02

### 개선
- Tags 화면에서 각 태그가 연결된 활성 노트 수를 함께 표시합니다.
- 태그 행을 누르면 기존처럼 `#태그` 검색으로 이동해 해당 태그의 노트를 바로 탐색할 수 있습니다.
- 휴지통으로 이동한 노트는 태그 카운트에서 제외합니다.

### 테스트
- 태그별 활성 노트 수 집계를 검증하는 repository 테스트를 추가했습니다.
- 기본/한국어/Spanish string resource parity를 유지했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalTagRepositoryTest --tests com.markleaf.notes.res.ResourceParityTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.25` release APK 설치 및 실행 확인

## v1.0.24 - 테마 대비 점검 (Theme Contrast Audit) - 2026-05-02

### 수정
- 노트 목록 제목 색상을 앱 테마의 primary/onPrimaryContainer 색상으로 명시해 목록에서 더 잘 보이도록 개선했습니다.
- 태블릿 2-pane에서 선택된 노트가 없을 때 표시되는 안내 문구가 어두운 배경에서도 보이도록 색상을 명시했습니다.
- 태블릿 2-pane 목록 영역이 `surfaceVariant`와 `onSurfaceVariant`를 일관되게 사용하도록 조정했습니다.
- 앱 고유 색상 체계가 기기 동적 색상에 덮이지 않도록 기본 테마 설정을 고정했습니다.
- Typography letter spacing을 0으로 정리해 화면 전반의 텍스트 렌더링을 일관화했습니다.

### 테스트
- 10k 노트 검색 성능 테스트의 시간 임계값을 로컬/CI 부하에 덜 흔들리는 회귀 방지 기준으로 조정했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.24` release APK 설치 및 실행 확인

## v1.0.23 - 빠른 열기 검색 (Quick Open Search) - 2026-05-02

### 추가
- Search 화면에서 노트, 태그, 위키 링크 라벨을 함께 표시하는 quick-open 결과를 추가했습니다.
- 태그 결과를 누르면 `#태그` 검색으로 바로 전환됩니다.
- 해결된 위키 링크는 대상 노트로 바로 열고, 미해결 링크는 해당 라벨 검색으로 전환합니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.23` release APK 설치 및 실행 확인

## v1.0.22 - 빈 상태 개선 (Empty State Polish) - 2026-05-02

### 개선
- 노트 목록 빈 상태에 명시적인 노트 만들기 버튼을 추가했습니다.
- 에디터 빈 상태에 Markdown, 태그, 링크, 체크박스, 이미지 사용 힌트를 추가했습니다.
- 새 빈 상태 문구를 영어, 한국어, Spanish 리소스에 반영했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.22` release APK 설치 및 실행 확인

## v1.0.21 - 다국어 지원 확장 (Expanded i18n) - 2026-05-02

### 추가
- Spanish UI string resources를 추가했습니다.
- Spanish starter notes raw resource를 추가했습니다.
- 기본/한국어/Spanish 문자열 리소스 key parity를 검증하는 테스트를 추가했습니다.

### 개선
- Markdown preview 지원 설명에 표와 수식 표기 지원을 반영했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.21` release APK 설치 및 실행 확인

## v1.0.20 - 10k 노트 성능 최적화 (10k Notes Performance) - 2026-05-02

### 개선
- 노트 목록, 휴지통, 제목 조회에 사용하는 SQLite index를 추가했습니다.
- 검색이 기존 LIKE 전체 스캔 대신 local FTS rowid join 경로를 사용하도록 정리했습니다.
- 검색 결과를 최대 200개로 제한해 큰 데이터셋에서도 화면 렌더링 부담을 줄였습니다.

### 테스트
- 10,000개 노트 데이터셋에서 FTS 검색 결과를 검증하는 repository 테스트를 추가했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.20` release APK 설치 및 실행 확인

## v1.0.19 - 노트 버전 기록 (Note Version History) - 2026-05-02

### 추가
- 노트 수정 전 이전 본문을 로컬 snapshot으로 저장합니다.
- 에디터 상단의 version history 버튼에서 최근 snapshot 목록을 볼 수 있습니다.
- 선택한 snapshot을 현재 노트로 복원할 수 있습니다.

### 개선
- 자동 저장이 너무 많은 버전을 만들지 않도록 snapshot 생성을 5분 단위로 제한하고 노트당 최근 50개만 유지합니다.
- snapshot 복원 전에 현재 버전을 다시 snapshot으로 보존합니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.19` release APK 설치 및 실행 확인

## v1.0.18 - 고급 Markdown 미리보기 (Advanced Markdown Preview) - 2026-05-02

### 추가
- Preview 모드에서 Markdown table을 header와 row로 렌더링합니다.
- Inline 수식 표기 `$...$`를 본문 안에서 구분해 표시합니다.
- Display 수식 표기 `$$...$$`를 별도 block으로 표시합니다.

### 결정
- 네트워크, WebView 기반 원격 리소스, 폐쇄 SDK 없이 동작하도록 전체 KaTeX 엔진 대신 로컬 수식 표기 preview로 구현했습니다.

### 검증
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.core.markdown.SimpleMarkdownPreviewTest`
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `rg "android.permission.INTERNET" -n app\src`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`

## v1.0.17 - 릴리즈 서명 인증서 고정 (Fixed Release Signing Certificate) - 2026-05-02

### 수정
- 태그 릴리즈에서 release signing 값이 누락되면 빌드가 실패하도록 강제했습니다.
- GitHub Release 생성 전에 APK 서명 인증서 SHA-256이 고정 production 인증서와 일치하는지 검증합니다.
- 잘못된 키스토어로 빌드된 APK가 배포되어 기존 설치 앱과 업데이트 충돌을 일으키는 위험을 줄였습니다.

### 문서
- production release 인증서 SHA-256과 키스토어 교체 금지 기준을 `docs/RELEASE.md`에 기록했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'`
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`

## v1.0.16 - 노트 목록/편집기 빈 상태 개선 (Improve Empty States) - 2026-05-02

### 추가
- 노트 목록 빈 상태에 📝 아이콘과 안내 문구 개선
- 편집기 빈 상태에 ✏️ 아이콘과 안내 문구 추가
- 빈 상태 레이아웃에 중앙 정렬 및 여백 개선

### 검증
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug assembleRelease`
- `rg "android.permission.INTERNET" -n app\src`

## v1.0.15 - 태블릿 2패널 시각 구분 개선 (Tablet Two-Pane Visual Polish) - 2026-05-01

### 개선
- 태블릿 expanded 화면에서 노트 목록 pane과 에디터 pane의 배경 톤을 분리했습니다.
- 두 pane 사이에 얇은 divider를 추가해 편집 상태에서도 영역 경계가 더 명확하게 보이도록 했습니다.
- 선택된 노트 row에 subtle highlight를 추가했습니다.
- 접힌 목록 rail에도 별도 표면 톤을 적용했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `rg "android.permission.INTERNET" -n app\src`

## v1.0.14 - 한국어 다국어 지원 (Korean Localization) - 2026-05-01

### 추가
- Android string resource 기반 다국어 구조를 추가했습니다.
- 기본 언어는 영어로 유지하고, 한국어 기기에서는 한국어 UI 문구가 표시되도록 `values-ko` 리소스를 추가했습니다.
- 첫 실행 샘플 노트도 영어 기본/한국어 로케일별 본문으로 분리했습니다.

### 개선
- 주요 화면의 제목, 버튼, 빈 상태, 설정 설명, 접근성 문구를 리소스 기반으로 전환했습니다.
- 설정의 line width 선택지도 한국어 환경에서 한국어로 표시되도록 했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `rg "android.permission.INTERNET" -n app\src`

## v1.0.13 - 라이브 Markdown 하이라이팅 (Live Markdown Highlighting) - 2026-05-01

### 추가
- Edit 화면에서 Markdown 원문을 유지한 채 heading, bold, italic, link, checkbox 문법을 실시간으로 하이라이팅합니다.
- Preview 토글은 그대로 유지하고, 편집 중인 원문 저장 구조는 변경하지 않았습니다.

### 개선
- 설정의 Markdown syntax 표시 옵션이 Edit 화면 하이라이팅에 반영되도록 연결했습니다.
- 하이라이팅은 문자 변환 없이 동일 offset을 유지해 커서와 선택 흐름이 깨지지 않도록 했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.13` release APK 설치 및 실행 확인

## v1.0.12 - 설정 옵션 기반 추가 (Settings Foundation) - 2026-05-01

### 추가
- DataStore Preferences 기반 앱 설정 저장 구조를 추가했습니다.
- 설정 화면에 Markdown syntax 표시/숨김 옵션을 추가했습니다.
- 설정 화면에 Line width 옵션을 추가했습니다: Narrow, Comfortable, Wide.

### 개선
- 태블릿 에디터 최대 폭이 Line width 설정값을 따르도록 연결했습니다.
- 기본 line width는 Comfortable 800dp로 유지합니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.12` release APK 설치 및 실행 확인

## v1.0.11 - 태블릿 노트 목록 접기 (Collapsible Tablet Note List) - 2026-05-01

### 추가
- 태블릿 two-pane 화면에서 왼쪽 노트 목록을 접고 펼칠 수 있는 버튼을 추가했습니다.
- 목록을 접은 상태에서도 다시 펼칠 수 있는 좁은 rail 버튼을 제공합니다.

### 개선
- 목록 접힘 상태에서도 선택된 노트를 유지합니다.
- 넓은 화면에서 에디터가 과도하게 넓어지지 않도록 본문 영역을 최대 800dp 폭으로 중앙 정렬했습니다.
- 폰 화면의 단일 pane 흐름은 변경하지 않았습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.11` release APK 설치 및 실행 확인

## v1.0.10 - Markdown 편집 툴바 추가 (Markdown Editing Toolbar) - 2026-05-01

### 추가
- Edit 화면 하단에 Markdown 편집 툴바를 추가했습니다.
- Bold, Italic, Checkbox, Markdown Link, Wiki Link, Image 삽입 액션을 제공합니다.
- 선택 영역이 있으면 해당 텍스트를 Markdown 문법으로 감싸고, 선택 영역이 없으면 기본 placeholder를 삽입합니다.

### 개선
- 에디터 입력 상태를 선택 영역까지 추적하도록 `TextFieldValue` 기반으로 전환했습니다.
- 이미지 삽입 액션을 편집 툴바로 통합했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.10` release APK 설치 및 실행 확인

## v1.0.9 - Markdown 링크 및 설정 화면 개선 (Markdown Links and Settings Polish) - 2026-05-01

### 수정
- Preview 모드에서 문장 중간의 `[[노트 링크]]`를 링크처럼 표시하도록 개선했습니다.
- 일반 Markdown 링크 `[label](target)`도 Preview 모드에서 링크처럼 표시하도록 개선했습니다.
- 로컬 노트 링크 대상은 기존 검색 흐름으로 연결하고, 외부 URL은 MVP 개인정보/네트워크 원칙에 따라 자동으로 열지 않도록 했습니다.

### 개선
- 설정 화면에 상단 뒤로가기 버튼을 추가했습니다.
- 설정 화면을 데이터 관리, Markdown 안내, 개인정보, 앱 정보 섹션으로 재구성했습니다.
- 백업/복원 실행 후 간단한 결과 메시지를 표시합니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.9` release APK 설치 및 실행 확인

## v1.0.8 - 첫 실행 샘플 노트 온보딩 (Starter Notes Onboarding) - 2026-05-01

### 추가
- 새 설치에서 Markleaf의 핵심 기능을 바로 이해할 수 있도록 샘플 노트 4개를 자동 생성합니다.
- 샘플 노트는 Markdown 작성, 태그, 위키 링크, 백업/내보내기, 로컬 우선 개인정보 원칙을 안내합니다.
- 사용자가 샘플 노트를 삭제한 뒤 앱을 다시 실행해도 자동으로 다시 생성되지 않도록 재시드 방지 플래그를 추가했습니다.

### 문서
- Bear급 Android Markdown 경험을 목표로 하는 갭 리뷰와 Phase 9 제품 개선 계획을 추가했습니다.
- 기능적 유사성은 허용하되, 이름/아이콘/색상/화면 구성/문구/브랜딩은 복제하지 않는 기준을 명확히 했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.8` release APK 설치 및 실행 확인

## v1.0.7 - 안정성 및 MVP 스펙 보강 (Stability and MVP Spec Hardening) - 2026-05-01

### 수정
- 노트 저장 시 제목, 요약, 태그 인덱스가 함께 갱신되도록 수정했습니다.
- 태그와 노트의 관계 테이블이 실제 문자열 노트 ID를 사용하도록 정리했습니다.
- 검색, 태그, 휴지통, 설정 화면으로 이동할 수 있는 상단 액션을 추가했습니다.
- 휴대폰 레이아웃에서 에디터 route가 잘못 생성되던 문제를 수정했습니다.
- DB 스키마 변경 시 사용자 데이터를 삭제할 수 있는 destructive migration을 제거하고 v4에서 v5로 명시 migration을 추가했습니다.
- 위키 링크 저장 시 backlink 인덱스가 갱신되도록 보강했습니다.
- 태블릿 에디터 상단의 Preview/Edit 액션이 잘리는 문제를 줄였습니다.
- 설정 화면 버전 표시가 실제 앱 버전을 따르도록 수정했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat connectedDebugAndroidTest`
- Lenovo TB320FC Android 15 실기기에서 `v1.0.7` release APK 실행 확인

## v1.0.6 - 앱 시작 크래시 수정 (Startup Crash Fix) - 2026-05-01

### 수정
- 첫 화면에서 repository 인자가 필요한 ViewModel을 기본 factory로 생성하던 문제를 수정했습니다.
- 앱 시작 시 `NotesViewModel` 생성 실패로 즉시 종료될 수 있던 경로를 명시적인 `MarkleafViewModelFactory`로 교체했습니다.
- Notes, Search, Trash 화면이 동일한 repository 주입 경로를 사용하도록 정리했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

## v1.0.5 - 릴리즈 제목 규칙 보정 (Release Title Rule Fix) - 2026-04-30

### 수정
- GitHub Release 제목이 `v1.0.0 - 정식 출시 (First Major Release)`와 같은 changelog heading 형식을 따르도록 수정했습니다.
- 릴리즈 workflow가 changelog heading에서 끝의 날짜만 제거해 GitHub Release 제목으로 사용하도록 변경했습니다.
- `v1.0.2` 이후 기존 릴리즈 제목을 같은 형식으로 보정했습니다.
- 릴리즈 노트 본문은 한글로 작성하는 규칙을 명문화했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

## v1.0.4 - 릴리즈 노트 규칙 보정 (Release Notes Rule Fix) - 2026-04-30

### 수정
- GitHub 자동 생성 노트 대신 `CHANGELOG.md`의 해당 버전 섹션을 GitHub Release 본문으로 사용하도록 수정했습니다.
- 기존 `v1.0.2`, `v1.0.3` 릴리즈 노트를 문서화된 릴리즈 이력에 맞게 보정했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

## v1.0.3 - 릴리즈 자산 규칙 보정 (Release Asset Rule Fix) - 2026-04-30

### 수정
- GitHub Release에는 signed release APK만 첨부되도록 수정했습니다.
- 릴리즈 APK 파일명을 `markleaf-vX.Y.Z.apk` 형식으로 정규화했습니다.
- 태그 릴리즈에서 debug APK를 중복 업로드하던 별도 workflow를 제거했습니다.

### 검증
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

## v1.0.2 - 릴리즈 서명 자동화 (Release Signing Automation) - 2026-04-30

### 변경
- GitHub 태그 릴리즈에서 release APK를 자동 서명하도록 구성했습니다.
- 커밋되지 않는 signing properties를 통해 로컬 release 서명을 선택적으로 사용할 수 있게 했습니다.
- 릴리즈 서명 및 GitHub Secrets 설정 문서를 추가했습니다.

## v1.0.0 - 정식 출시 (First Major Release) - 2026-04-30

### Added
- **정식 출시 (First Major Release)**
- **Tablet Two-Pane Layout**: 큰 화면에서 목록과 에디터를 동시에 볼 수 있는 최적화된 레이아웃 지원.
- **Backlinks**: 현재 노트를 참조하는 다른 노트들의 목록을 에디터에서 바로 확인 및 이동 가능.
- **Backup & Restore**: 모든 노트와 이미지 에셋을 포함한 ZIP 파일 백업 및 전체 복구 기능.
- **Material You**: Android 12 이상 기기에서 시스템 배경화면에 맞춘 다이내믹 컬러 테마 지원.
- **Search & Performance**: SQLite FTS4 기반의 초고속 전문 검색 엔진 완성.
- **Media Support**: 이미지 첨부 및 에디터 내 실시간 미리보기 기능 안정화.

### Changed
- 전반적인 UI/UX 폴리싱 및 간격 조정.
- 데이터베이스 스키마 최종 안정화 (v4).


### Changed
- Integrated reusable agent operation templates into this repository's documentation structure.

### Verification
- `./gradlew test`
- `./gradlew assembleDebug`
