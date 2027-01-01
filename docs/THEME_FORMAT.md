# Markleaf theme files

Settings → Appearance → **Theme file** imports a colour theme from a JSON file and exports one.
**Export** with no theme imported saves Markleaf green's own colours: a complete template to edit by
hand or to give to an AI tool ("make this a soft Morandi blue theme, keep the text readable").
The format is decision D095 in `.agent/decisions.md` (#679).

```json
{
  "markleafTheme": 1,
  "name": "Morandi blue",
  "light": {
    "primary": "#4F6D8A",
    "background": "#F4F6F8",
    "onBackground": "#1C2024"
  },
  "dark": {
    "primary": "#A9C2DA",
    "background": "#1B1F24",
    "onBackground": "#E2E6EA"
  }
}
```

## Rules

- `markleafTheme` is required and is the format version. This version of Markleaf reads `1`.
- `name` is optional: one line, up to 40 characters, shown in Settings.
- `light` and `dark` are the colours for the light and dark appearance (Settings → Theme). Either
  may be left out, and so may any role: what a file doesn't set keeps Markleaf green's colour.
- Every colour is `#RRGGBB` — opaque, six hex digits. Transparency is not accepted.
- A role name Markleaf doesn't know (for example a typo, `onSurfce`) rejects the file, and the
  message names where the problem is. Other top-level keys, such as a `description`, are ignored.
- Files over 64 KB are refused.
- A note's own background colour (Edit note → Background colour) still wins over the theme for
  that note. Home-screen widgets keep their own colour setting.

## Font, text size and line spacing

A theme file may also carry the writing-surface settings (#801), so importing it on another device
restores the same look. All three are optional top-level keys:

```json
{
  "markleafTheme": 1,
  "light": { "primary": "#4F6D8A" },
  "font": "serif",
  "fontSize": "large",
  "lineSpacing": "relaxed"
}
```

| Key | Values (Settings → Editor) |
|---|---|
| `font` | `sans`, `serif`, `monospace` |
| `fontSize` | `small`, `medium`, `large`, `extraLarge` |
| `lineSpacing` | `compact`, `normal`, `relaxed` |

- Importing sets the ones the file names; what it leaves out stays as you had it. You can change
  them in Settings afterwards as usual.
- A value outside these lists (a font name such as `Roboto`, a number) rejects the file and names
  the key, like a misspelt colour role.
- Export writes your current settings. A font file you picked yourself stays on the device it was
  picked on, so while it is in use Export leaves `font` out.
- A theme still needs at least one colour.

## Roles

The names are Material 3's colour roles. Each `onX` colour is drawn on top of `X`, so keep the pair
readable together.

| Role | What it colours in Markleaf |
|---|---|
| `primary` / `onPrimary` | Filled buttons, the selected option, links and checkboxes, the cursor and accents |
| `primaryContainer` / `onPrimaryContainer` | The new-note (+) button and other tonal accents |
| `inversePrimary` | Accents on inverse surfaces; few screens use it |
| `secondary` / `onSecondary` | Secondary accents (tags, parts of the Markdown preview) |
| `secondaryContainer` / `onSecondaryContainer` | Selected drawer items, the editor's formatting and quick-insert controls |
| `tertiary` / `onTertiary` | A third accent in the Markdown preview |
| `tertiaryContainer` / `onTertiaryContainer` | The banner about sync conflict copies |
| `background` / `onBackground` | The page behind every screen, and its text |
| `surface` / `onSurface` | Top bars, lists, sheets, and their text and icons |
| `surfaceVariant` / `onSurfaceVariant` | Search field and quieter surfaces; hints, descriptions and secondary text |
| `surfaceTint` | The tint mixed into raised surfaces |
| `inverseSurface` / `inverseOnSurface` | Snackbars and tooltips |
| `error` / `onError` | Errors and destructive actions |
| `errorContainer` / `onErrorContainer` | Error banners |
| `outline` | Borders of outlined buttons and text fields |
| `outlineVariant` | Dividers and subtle borders |
| `scrim` | The dimming behind dialogs and sheets |
| `surfaceDim` / `surfaceBright` | The dimmest and brightest surface tones |
| `surfaceContainerLowest` … `surfaceContainerHighest` | Cards, menus, dialogs and sheets, from lowest to highest (`surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`) |
