# Public assets

What each file here is for, and — for the ones recorded from a running build —
which version they show. Two things went unrecorded before this file existed:
why unreferenced files are kept, and how anyone would notice a clip has gone
stale (#258).

## Demo clips

| File | Surface | Recorded on |
|---|---|---|
| `markleaf-tablet-<lang>.mp4` (12) | Landing story 01, one per language | v2.30.0 |
| `markleaf-tablet-<lang>-still.webp` (12) | Poster frame for the above | v2.30.0 |
| `markleaf-tablet-<lang>.gif` (12) | README hero, one per language | v2.30.0 |
| `markleaf-demo.gif` | Older single-language demo | v2.23.0 |

`scripts/verify-landing-versions.ps1` asserts that each language surface points
at its **own** clip and that the file exists — a page referencing another
language's clip renders fine and would otherwise ship silently. It also knows
that the two surfaces expect different formats, below.

### Why the landing pages use mp4 and the READMEs keep the GIF

The landing clip was an autoplaying GIF. Two problems, one change (#262):
`prefers-reduced-motion` cannot pause a GIF — CSS has no way to stop an
animated image, and no way to cancel `autoplay` on a video either — and each
clip is ~930 KB that every visitor pulled on scroll. It is now a click-to-play
`<video>` with a poster: **nothing moves until a visitor asks**, which is what
the preference is actually about, and a visit costs ~18 KB instead of ~930 KB,
with the 115 KB clip fetched only on play (`preload="none"`).

The READMEs keep the GIF because GitHub renders markdown as-is and strips
`<video>`; there is no equivalent there.

Animated WebP was measured and rejected, against the expectation recorded when
this was filed. On this content — 238 frames of flat UI at 960×540 — it came
out **four times larger than the GIF**, not a third of it (3,730 KB at q55,
4,202 KB at q70, 9,354 KB lossless); GIF's palette plus frame differencing
suits a screencast of flat colour better than a lossy photographic codec does.
h264 at crf 28 is 115 KB, vp9 at crf 36 is 110 KB.

### The film

`markleaf-film-<ko|en>-{720,1280}.webp` are the posters for the one-minute
film, with the play button drawn in. The landing pages and READMEs link them to
YouTube: the Korean pages to the Korean cut (`pW_TPaJ2VDo`), every other
language to the English one (`cyzwcgg3v4k`). The player is not embedded — a
YouTube iframe would have every visitor's browser contact a third party, on the
page that says Markleaf does not phone home. The app footage was recorded on a
real tablet in December 2026.

### Making a new language's clip

Don't re-shoot. Every clip is the same English recording with a translated
caption band: the app occupies `y=13..933` of the 1920×1080 master and the
captions sit below it, so `crop=1920:934:0:0,pad=1920:1080:0:0:black` on any
language's master gives a clean base to draw the new captions on (52pt white at
`y=946`, 36pt `#9FC7AC` at `y=1016`, one pair per scene). Re-shooting shifts the
clock, the timing and the app version out of step with the other clips.

Then the GIF, with the dither **pinned**:

```
ffmpeg -i markleaf-tablet-demo-<lang>.mp4 -filter_complex \
  "[0:v]setpts=PTS/1.6,fps=10,scale=960:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5" \
  -loop 0 markleaf-tablet-<lang>.gif
```

Leaving `paletteuse` at its default made the Slovak GIF 1.26 MB against ~1.0 MB
for its siblings with the same command under ffmpeg 8.1.2. Bayer at scale 5 came
out at 1.01 MB **and** closer to the source (PSNR 43.96 dB against the default's
43.01; the committed Russian clip measures 44.23), so it is not a
size-for-quality trade (#262).

The mp4 and poster are then derived from the GIF:

```
ffmpeg -i markleaf-tablet-<lang>.gif -c:v libx264 -pix_fmt yuv420p -crf 28 \
  -preset slow -movflags +faststart -an markleaf-tablet-<lang>.mp4
ffmpeg -i markleaf-tablet-<lang>.gif -frames:v 1 -vcodec libwebp -lossless 0 \
  -q:v 82 markleaf-tablet-<lang>-still.webp
```

Nothing asserts that a clip still matches the current UI. That is a judgement
call, not a check: re-record when a change would make the clip misleading, and
update the version above when you do. A clip showing an older layout is only a
problem once the layout it shows is gone.

## Screenshots

`markleaf-editor-*.webp`, `markleaf-privacy-*.webp`, `markleaf-tags-*.webp` —
the landing page screenshots, in 720px and 1280px variants. The version they
show is carried in each page's `<figcaption>`, which
`verify-landing-versions.ps1` requires to agree across all the languages.

Recorded on **v2.74.0** (the release store APK, English, the six starter notes
on a fresh install). The earlier set was from v2.23.0 and showed a two-pane
layout without the tag rail. To reshoot the same way on the phone AVD:
`adb shell wm size 2560x1600` and `wm density 320` give a 1280×800 dp landscape
window, which takes the three-pane layout; System UI demo mode
(`sysui_demo_allowed`, then the `com.android.systemui.demo` broadcasts) keeps
the status bar clean. Capture with `screencap` at 2560×1600 and scale to
1280×800 and 720×450 WebP (quality ~82). Undo `wm size`/`wm density` with
`reset` afterwards. The shots are English on every language's page.

### `markleaf-preview-720.webp` / `markleaf-preview-1280.webp` — kept deliberately

**Nothing in this repository references these two.** They are kept anyway, and
this is the record of that decision so a future cleanup does not have to guess.

They were served from GitHub Pages under stable URLs
(`https://jeiel85.github.io/markleaf-android/assets/markleaf-preview-1280.webp`)
while they were in use, and those URLs may be linked from places outside this
repository — a store listing draft, a forum post, a bookmark. Deleting the
files breaks those links for no benefit: together they are ~93 KB and cost
nothing to keep.

Remove them only if the Pages site itself moves or is retired, which breaks the
URLs regardless.

## Store and brand

| File | Use |
|---|---|
| `markleaf-feature-graphic-1024x500.png` | Play Console feature graphic |
| `markleaf-playstore-icon-512.png` | Play Console app icon |
| `logo.svg` | Landing header |

## Badges

| File | Use |
|---|---|
| `trendshift-daily-kotlin.svg` | Landing hero award badge, all languages |

### Why a local copy and not Trendshift's live badge URL

Trendshift serves this badge from `trendshift.io/api/badge/…`, and that is what
the READMEs embed: GitHub proxies README images through camo, so a reader
never contacts Trendshift. GitHub Pages proxies nothing. Embedding the live URL
here would have every visitor's browser hit a third party, on the page whose
whole argument is that Markleaf does not phone home — so the landing pages serve
this checked-in copy instead.

The cost is that the file no longer follows the live badge. That is acceptable
because it records a dated achievement — #1 Kotlin repository of the day, first
reached 23 Jul 2026 — and not a current standing. Re-download it only if the
award itself changes:

```
curl -L "https://trendshift.io/api/badge/trendshift/repositories/58116/daily?language=Kotlin" -o docs/assets/trendshift-daily-kotlin.svg
```
