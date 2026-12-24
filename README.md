# <img src="docs/assets/logo.svg" width="48" height="48" align="center" /> Markleaf

<p align="center">
  <img src="docs/assets/logo.svg" width="160" height="160" alt="Markleaf Logo" />
</p>

<p align="center">
  <strong>Thoughts that pile up lightly, tidy Markdown notes</strong><br />
  A local-first, minimal Markdown note app for Android
</p>

<p align="center">
  <a href="https://trendshift.io/repositories/58116?utm_source=trendshift-badge&utm_medium=badge&utm_campaign=badge-trendshift-58116"><img src="https://trendshift.io/api/badge/trendshift/repositories/58116/daily?language=Kotlin" width="250" height="55" alt="Markleaf — #1 Kotlin repository of the day on Trendshift" /></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Platform" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Language" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="UI" />
  <img src="https://img.shields.io/badge/License-Apache%202.0-D22128" alt="License" />
  <img src="https://img.shields.io/badge/F--Droid-Available-1976D2?logo=fdroid&logoColor=white" alt="F-Droid" />
  <img src="https://img.shields.io/badge/Google%20Play-Updates%20paused-9E9E9E?logo=googleplay&logoColor=white" alt="Google Play" />
  <a href="https://github.com/jeiel85/markleaf-android/stargazers"><img src="https://img.shields.io/github/stars/jeiel85/markleaf-android?style=flat&logo=github&label=Stars" alt="GitHub stars" /></a>
  <a href="https://github.com/jeiel85/markleaf-android/forks"><img src="https://img.shields.io/github/forks/jeiel85/markleaf-android?style=flat&logo=github&label=Forks" alt="GitHub forks" /></a>
</p>

<p align="center">
  <strong>English</strong> ·
  <a href="docs/readme/README.ko.md">한국어</a> ·
  <a href="docs/readme/README.ja.md">日本語</a> ·
  <a href="docs/readme/README.zh.md">简体中文</a> ·
  <a href="docs/readme/README.zh-TW.md">繁體中文</a> ·
  <a href="docs/readme/README.de.md">Deutsch</a> ·
  <a href="docs/readme/README.es.md">Español</a> ·
  <a href="docs/readme/README.fr.md">Français</a> ·
  <a href="docs/readme/README.hr.md">Hrvatski</a> ·
  <a href="docs/readme/README.ru.md">Русский</a> ·
  <a href="docs/readme/README.vi.md">Tiếng Việt</a> ·
  <a href="docs/readme/README.sk.md">Slovenčina</a>
</p>

<p align="center">
  <a href="https://github.com/jeiel85/markleaf-android">GitHub repository</a> ·
  <a href="https://github.com/jeiel85/markleaf-android/discussions">Discussions (feedback)</a> ·
  <a href="https://gitlab.com/jeiel85/markleaf-android">GitLab mirror (archived)</a>
</p>

<p align="center">
  <a href="https://youtu.be/cyzwcgg3v4k"><img src="docs/assets/markleaf-film-en-1280.webp" width="760" alt="Watch the Markleaf film on YouTube" /></a>
</p>

<p align="center">
  <sub><a href="https://youtu.be/cyzwcgg3v4k">▶ Watch the one-minute film on YouTube</a></sub>
</p>

<p align="center">
  <img src="docs/assets/markleaf-demo.gif" width="300" alt="Typing / in the Markleaf editor opens the quick-insert palette; choosing Checklist inserts plain Markdown, and the preview renders it" />
</p>

<p align="center">
  <sub><code>/</code> quick insert → plain Markdown → live preview</sub>
</p>

<p align="center">
  <img src="docs/assets/markleaf-tablet-en.gif" width="760" alt="Markleaf on a tablet: the tag rail, note list and editor share one screen while a Markdown table, checklist and callout are typed, and the preview renders them" />
</p>

<p align="center">
  <sub>Tablet 3-pane — tag rail · note list · editor on one screen</sub>
</p>

---

## 🍃 What is Markleaf?

**Markleaf** is an Android Markdown note app designed to strip away the clutter so you can focus on just two things: capturing and organizing. Your data is stored only on your device, and standard Markdown guarantees full ownership and portability. Even sync happens only through *a folder you choose* — Markleaf never syncs or uploads anything itself.

[**View the branding page**](https://jeiel85.github.io/markleaf-android/) · [Current version: v2.79.0](https://github.com/jeiel85/markleaf-android/releases/tag/v2.79.0) · [Privacy Policy](https://jeiel85.github.io/markleaf-android/privacy.html) · [F-Droid](https://f-droid.org/packages/com.markleaf.notes/) · [Google Play](https://play.google.com/store/apps/details?id=com.markleaf.notes)

---

## ✨ Key Features

### Writing & Preview
- **`/` Quick Insert** — search commands at the start of a line to insert headings, lists, tables, callouts, wikilinks, images, and more as standard Markdown
- **Live Markdown preview** — toggle instantly between editing and preview, or use the *Show Markdown syntax* option for live syntax coloring
- **GFM tables / checkboxes / blockquotes / callouts (`> [!NOTE]` …)** — all rendered in preview
- **Code block syntax highlighting** — token coloring for 10 languages: Kotlin, Java, Python, JavaScript/TypeScript, Bash, JSON, YAML, XML, SQL
- **Footnote (`[^N]`) ref ↔ def jump** — tap the superscript to scroll smoothly to the definition
- **Image attachments + alt-text editing** — kept as isolated copies in the app's internal storage (no media permission required)
- **Smart Markdown formatting toggle** — wrap the selection or the word around the cursor in Bold/Italic/Strikethrough/Inline Code, and tap again to cleanly unwrap text that's already wrapped
- **Keyboard shortcuts** — Ctrl/Cmd+B, I, K, Shift+S for bold, italic, link and strikethrough on a hardware keyboard
- **Table of contents (TOC)** — in preview mode, jump to H1–H3 headings to navigate long notes
- **Font choice** — Sans, Serif or Monospace, or a `.ttf`/`.otf` font file of your own (kept on the device); code blocks always stay monospaced
- **Focus mode / word, character & reading-time stats / find & replace within a note**

### Organizing & Navigating
- **Tag-based classification + autocomplete** — just write `#tags` in the body for automatic indexing, no folders; existing tags autocomplete as you type `#`
- **Wikilinks (`[[Title]]`) + backlinks panel** — autocomplete, and see at a glance what points to this note
- **Quick switcher (Ctrl+K)** — Obsidian-style title substring jump
- **SQLite FTS full-text search** — fast, down to the body text
- **Pin / archive / trash** — trash asks once more before permanent deletion

### Sync & Export (No-Cloud principle)
- **Folder mirror sync** — mirrors each note as a **title-named** `.md` / `.txt` file to a folder you pick via SAF (Drive/Dropbox/Syncthing/OneDrive/NAS, etc.); rename a note and its file follows, or turn on **Keep file names** to keep names you set yourself. Markleaf never syncs anything itself; it is delegated to *whatever external app syncs that folder*. To work on the same files from a computer, see the [folder sync guide](docs/FOLDER_SYNC_GUIDE.md)
- **Open a `.md` / `.txt` file to read it** — *Open file…* in the ⋮ menu, or a tap in your file manager, opens the file rendered and read-only; nothing joins your notes until you tap *Save as note* (the file name becomes the title when there's no heading). Sharing a file into Markleaf from another app still imports it straight away. Tags in synced-in notes are recognized right away
- **Export individual / all notes as `.md`**
- **Send via the system share sheet**

### Design & Accessibility
- **Markleaf green theme + Material You toggle** — Android 12+ system wallpaper colors optional
- **Automatic dark mode** — follows the system setting
- **Tablet 3-pane layout** — tag sidebar · note list · editor; tap a tag in the sidebar to filter the note list in place (note list still collapsible)
- **UI in 12 languages** — Korean / English / Spanish / Japanese / French / German / Simplified Chinese / Traditional Chinese / Croatian / Russian / Vietnamese / Slovak resources
- **Block screenshots / recent-apps preview option** — for sensitive notes

---

## 🔗 Works with the Markdown folder you already have

Markleaf has no vault format of its own. Point it at a folder — including one that Obsidian, Logseq, or your text editor already opens — and it works on the files that are there.

- **Plain files, already yours.** One note is one `.md` (or `.txt`) file. Drop existing files into the folder and Markleaf picks them up as notes the next time it comes to the foreground — no import step.
- **Your frontmatter survives.** Markleaf adds a small YAML header (`markleaf_id`, timestamps, pinned/archived) so it can match a file to a note across devices, and **everything it does not recognize is carried back out byte-for-byte** — the indented block lists Obsidian writes tags in, nested maps, comments and quoting all included. The header it adds is a strict subset of YAML that Obsidian, GitHub and VS Code all parse.
- **The same syntax you already write.** `[[Wikilinks]]` with a backlinks panel, inline `#tags`, GFM tables and checkboxes, `> [!NOTE]` callouts, and an Obsidian-style `Ctrl+K` quick switcher.
- **Reconciles by itself, carefully.** Changes made elsewhere are pulled in when Markleaf returns to the foreground (throttled to once a minute). An edit from another editor is seen even if that editor never touches Markleaf's frontmatter — the reconcile compares the body, not just the timestamp. A file only wins when it is genuinely newer; if both sides moved, the remote arrives as a *separate* note rather than overwriting your edits, and nothing is ever deleted automatically.

> [!IMPORTANT]
> **Two things to know before you point Markleaf at a real vault.**
> - **One folder, no subfolders.** Markleaf reads the files directly inside the folder you pick and does not descend into subdirectories. A vault organized into nested folders will only meet Markleaf at its top level — by design, Markleaf organizes by tags instead of folders.
> - **Editing a note renames its file.** Mirror filenames track the note title, so a file whose name differs from its heading gets renamed the first time you save it in Markleaf. Where `[[links]]` in your vault point at the old filename, they will break.
>
> If your vault is deeply foldered or link-heavy, point Markleaf at a *separate* folder and treat it as a mobile inbox you merge from, rather than as a second editor on the vault itself.

---

## 🛠 Tech Stack

Markleaf follows current Android development standards with a modern, maintainable stack.

- **UI**: [Jetpack Compose](https://developer.android.com/jetpack/compose) + Material 3 + Material You dynamic color
- **Architecture**: simple layered separation (core / data / domain / feature / ui) + Repository pattern
- **Database**: [Room](https://developer.android.com/training/data-storage/room) — SQLite-backed local persistence, FTS4 virtual tables for full-text search
- **Markdown parser**: [commonmark-java](https://github.com/commonmark/commonmark-java) (CommonMark 0.30 + GFM extensions: tables, strikethrough, task lists, footnotes, YAML frontmatter; preview renders a single newline as a line break rather than a space)
- **Asynchronous**: [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) & [Flow](https://kotlinlang.org/docs/flow.html)
- **Storage Access Framework (SAF)** — folder mirror sync + image attachments
- **Image loading**: [Coil](https://coil-kt.github.io/coil/) — F-Droid-friendly Apache 2.0
- **DataStore Preferences** — app settings
- **Profile Installer 1.4.0 + Macrobenchmark** — cold-start baseline profile measurement (326ms on a TB320FC)
- **Testing**: JUnit + Robolectric + [Roborazzi](https://github.com/takahirom/roborazzi) visual regression tests (Linux goldens, threshold 0.005)
- **CI**: GitHub Actions — build and instrumented tests are required checks, plus launch-smoke, record-roborazzi, and the signed release on a tag

---

## 🏗 Architecture

Markleaf uses the following layered structure for separation of concerns and testability.

```text
com.markleaf.notes
├── core          # shared core logic: markdown processing, attachments, sync
├── data          # Room DB, entities, repository implementations (data source)
├── domain        # models, repository interfaces (business logic)
├── feature       # per-screen UI and ViewModels (presentation)
│   ├── editor    # editor, find/replace, wikilink autocomplete, callouts, tables
│   ├── notes     # note list, quick switcher, archive
│   ├── search    # FTS full-text search
│   ├── tags      # tag index
│   ├── trash     # trash / permanent delete
│   └── settings  # theme, sync folder, screenshot blocking, etc.
├── navigation    # Jetpack Compose Navigation setup
└── ui            # theme (Markleaf green / Material You), shared components
```

---

## 🚀 Getting Started

### Installation

> [!NOTE]
> **Google Play updates are currently on hold.** New versions won't be pushed to the Play Store until a Korean business-registration policy requirement for the solo developer is resolved. For the current release, use **GitHub Releases**. F-Droid remains the recommended update path when its build has caught up. (If you already installed it from the Play Store, it keeps working.)

- **F-Droid** *(recommended for automatic updates)*: [Markleaf on F-Droid](https://f-droid.org/packages/com.markleaf.notes/) — search in the F-Droid client or install via the link above. Its catalog may publish after GitHub; if it does not yet show the current version, use GitHub Releases below. It uses the same signing key (SHA-256 `0be97352…f91a`), so updates continue seamlessly even if you first sideload a GitHub APK.
- **Direct APK install**: the [GitHub v2.79.0 release](https://github.com/jeiel85/markleaf-android/releases/tag/v2.79.0) carries two APKs — `markleaf-v2.79.0.apk` matches the F-Droid/Play build (no auto-update, no extra permission), and `markleaf-v2.79.0-sideload.apk` adds an opt-in in-app update check (`INTERNET`, `REQUEST_INSTALL_PACKAGES`). Pick the sideload one for in-app updates, download it, then run it on your Android device — both share the same signing key, so switching between them later is a normal update, not a reinstall.
- **Google Play**: [Markleaf on Google Play](https://play.google.com/store/apps/details?id=com.markleaf.notes) — **updates are paused** (see the note above). If you already have it, it keeps working; use GitHub Releases for the current version or F-Droid once it is available there.

### Building from source
If you'd like to build or contribute, follow these steps.

```bash
# Clone the repository
git clone https://github.com/jeiel85/markleaf-android.git

# Enter the project folder
cd markleaf-android

# Build and install
./gradlew installDebug
```

Markleaf's bug fixes mostly begin as somebody else's report. The people who wrote them are listed in [THANKS.md](THANKS.md).

---

## 🔒 No-Cloud by design

Markleaf has no backend, and none of your notes ever leave the device on their own. Whether your data leaves the device is *entirely your choice*.

- ✅ **No** `android.permission.INTERNET` in the store builds (F-Droid, Google Play) — they make no network requests at all
- ✅ **No** Markleaf server / backend
- ✅ **No** analytics / ads / tracking / closed-source SDKs
- ✅ `android:allowBackup="false"` — Markleaf data is excluded from Android auto-backup / device transfer
- ✅ Data only ever moves through OS paths when *you* export, share, open an external link, or pick a SAF folder
- ✅ Fully open source, auditable by anyone under Apache 2.0

**One exception, and only one.** The APK on [GitHub Releases](https://github.com/jeiel85/markleaf-android/releases/latest) declares `INTERNET` (for an **opt-in, off-by-default** update check) and `REQUEST_INSTALL_PACKAGES` (so it can install the update you choose to download, after verifying its SHA-256). The F-Droid and Google Play builds contain neither permission nor that code — not disabled, absent. **No notes, tags, attachments, metadata, identifiers or usage data are ever sent, in any build or by either request.** The boundary is written down in [`docs/AGENT_SPEC.md` §15.9](docs/AGENT_SPEC.md).

How "never leaves your device" works exactly is documented in the [Privacy Policy](docs/PRIVACY.md) and the [No-Cloud Certification](docs/NOCLOUD_CERTIFICATION.md).

---

## 🗺 Roadmap

### v1.x — MVP
- [x] Basic Markdown editing and saving
- [x] Tag-based filtering and search
- [x] New app icon and branding
- [x] Live Markdown preview and dark mode
- [x] High-performance SQLite FTS search
- [x] Tablet 2-pane layout optimization
- [x] Single / all-note Markdown export
- [x] v1.0.0 stable release

### v2.x — Bear-class expansion (current)
- [x] **v2.3** CommonMark parser — callouts, GFM strikethrough, task lists, footnotes, YAML frontmatter
- [x] **v2.4–2.5** Wikilinks (`[[Title]]`) + autocomplete + backlinks panel
- [x] **v2.6** Image attachments + alt text + lightbox
- [x] **v2.7** SAF folder mirror sync (Drive/Dropbox/Syncthing delegation, still no INTERNET)
- [x] **v2.8** Material You toggle + Markleaf green theme restored
- [x] **v2.9** Screenshot blocking option, visual regression testing (Roborazzi) established
- [x] **v2.10** Code block syntax highlighting (10 languages)
- [x] **v2.11** GFM table preview revived
- [x] **v2.12** Quick switcher (Ctrl+K)
- [x] **v2.13** Find / replace within a note
- [x] **v2.14** Footnote ref ↔ def click jump
- [x] **v2.15** F-Droid submission stabilization and no-cloud documentation
- [x] **v2.16** Home screen widget, biometric lock, open-source transparency, smart Markdown formatting
- [x] **v2.17** Open/share import of external `.md`/`.txt` files, folder-sync duplicate-note and tag recognition fixes
- [x] **v2.18** Folder-sync files named after the note title (rename follows) + `.md`/`.txt` choice
- [x] **v2.19** Six sample notes on first launch + PDF/Markdown export no longer duplicates the title
- [x] **v2.20** Keyboard shortcuts, `#tag` autocomplete, table of contents, serif font, tablet 3-pane (tag sidebar + in-place filter) layout
- [x] **v2.21** Predictive back, polished transitions, list/card motion, foldable tablet tag rail, checklist toggles
- [x] **v2.22** `/` Quick Insert commands with touch, hardware-keyboard selection, and six localized menus
- [x] **Google Play public launch** — anyone can install it from the Play Store

---

## 🌐 Help translate

Most of Markleaf's translations have never been read by a native speaker. If something in your language reads wrong, awkward, or is cut off, you can tell us without touching any code.

- [Report a translation fix](https://github.com/jeiel85/markleaf-android/issues/new?template=translation-fix.yml)
- [Request or add a language](https://github.com/jeiel85/markleaf-android/issues/new?template=new-language.yml)

Want to edit the files yourself? [CONTRIBUTING.md](CONTRIBUTING.md#translations) explains which ones and what the build checks.

---

## 📜 License

This project is licensed under the **Apache License 2.0**. See the `LICENSE` file for details.

---

<p align="center">
  Made with ❤️ by <strong>Markleaf Team</strong>
</p>
