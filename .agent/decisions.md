# Markleaf Decisions

이 파일은 프로젝트의 중요한 결정 사항을 기록합니다.  
에이전트는 구현 중 새로운 구조적 결정이 생기면 이 파일에 추가합니다.

---

## Confirmed Decisions

### D070 - Undo Is In Memory, Per Open Note, And Watches One Value

The editor's undo/redo history lives in `EditorUndoHistory`, held by the open
note's composition and dropped when the screen leaves. It records by observing
`editorState` rather than by being pushed to from each edit site.

Why:
- Markleaf autosaves, so a destructive edit was permanent as soon as the
  debounce fired — there was no earlier version anywhere (#360). What was
  missing is a way back from the edit you just made, which is not the same
  problem as keeping versions.
- An on-disk version store is a different feature with a different cost:
  storage growth, a retention policy, a UI to browse it, and a second copy of
  every note's history inside a folder the user may be syncing. Markleaf's
  identity is one file per note in a folder the user owns; shadow copies of
  earlier text would sit beside them.
- `EditorScreen` writes to `editorState` from fifteen places (typing, every
  formatting action, replace-all, quick insert, wikilink and tag completion,
  the image insert, the preview checkbox). Pushing a step from each would be
  fifteen chances to forget, and the sixteenth path added later would be
  silently non-undoable.

Decision:
- The history is in memory only. Nothing is written to disk, to the database,
  or to the sync folder. Leaving the note ends it, and that is documented to
  users rather than hidden.
- One funnel: the screen hands every `TextFieldValue` the field takes to
  `record`, which decides what is a step. Values carrying no text change are
  ignored, so the value a restore feeds back is not itself a step.
- What counts as one step is a policy in that class, not in the screen: a run
  of ordinary typing coalesces while it stays small, one kind (all inserting or
  all deleting), unbroken by a newline, at the caret the last change left, and
  inside a short window; everything else — paste, replace-all, formatting,
  typing over a selection — is its own step.
- Bounded by both a step count and a retained-character budget, oldest dropped
  first, never below two. A long note must not let the stack grow without
  limit, and trimming must never leave nothing to undo to.
- Restores go through the same autosave gate as any edit. An undo the note is
  not saved with would not answer #360 at all.

### D069 - VIEW Reads, SEND Imports

A `.md`/`.txt` file arriving from outside the app opens in a read-only viewer
when it comes as `ACTION_VIEW`, and becomes a note when it comes as
`ACTION_SEND`. The viewer writes nothing; keeping the file is an explicit
**Save as note**, which runs the same import as before.

Why:
- `ACTION_VIEW` used to import too, so every file merely looked at left two
  artifacts behind: a note in the database and — with folder sync on — a
  second copy of the file in the user's sync folder. The app had no way to
  read a file at all, which is what #326 was filed about.
- The two intents already carry different intent. Tapping a file in a file
  manager asks to see it; sharing a file *into* a note app says "take this".
  Splitting on that needs no setting and no explanation in the UI.
- The cost of the change is one extra tap for anyone who used the file-manager
  tap as an import shortcut, and that tap is the first control in the viewer's
  bar. The cost of the old behaviour was notes and files the user never asked
  for, which is the harder one to undo.

Decision:
- `ACTION_VIEW` navigates to the viewer; `ACTION_SEND` (stream or text) keeps
  creating a note straight away.
- The viewer stays a single-file surface: no recents, no directory browsing,
  no persisted URI permissions, no editing in place. Markleaf keeps one place
  where notes live, and gains a way to read a file that is not one.
- File reading (the size cap, the "file name seeds the title" rule) lives in
  `util/ExternalFile`, shared by both paths, so the two cannot drift.

### D068 - GitLab Is A Frozen Snapshot, And GitHub Is The Only Release Path

GitLab has no operational role. It publishes nothing, mirrors nothing, and
receives nothing — not `main` (D067), not tags, not Releases. It is a snapshot
of the source frozen at the v2.32.4 commit, linked from the READMEs as an
archive and nothing more. GitHub is the sole release path: tag, Release, APK,
and F-Droid pickup.

Why:
- The three GitLab mechanisms had already failed independently, each for its
  own reason, and each was being kept alive by documentation rather than by
  use. CI: off behind `SKIP_GITLAB_CI` since the monthly minutes ran out.
  Releases: eleven consecutive tags red on a 403, waiting on a token nobody
  re-issued. Refs: diverged and unrepairable without a manual protection dance
  (D067). Naming one identity is cheaper than tracking three half-states.
- The READMEs were making claims that were simply false. Seven of them said
  "**CI**: GitHub Actions + GitLab CI — independent builds and signed
  releases", which had not been true for months, and offered a "GitLab source
  mirror" link to a repository that stops at v2.32.4.
- Keeping `GITLAB_RELEASE_MIRROR=true` costs a red step on every future tag
  for a publication that cannot succeed, which is the "red check that carries
  no information" #262 filed against `launch-smoke`. D066's own "Back out"
  exit was written for exactly this moment.
- The GitLab tag push had become incoherent: with `main` frozen, a new `v*`
  tag pushed to GitLab points at a commit that GitLab's `main` cannot reach.
  D067 left this open for the next release; deciding it now is what makes the
  release ritual one path instead of two.

Decision:
- `GITLAB_RELEASE_MIRROR` is unset. Both tag steps skip and the tag run is
  green.
- The release ritual pushes tags to GitHub only. `docs/RELEASE.md` and
  `AGENTS.md` drop the GitLab-first ordering.
- All seven READMEs describe GitHub Actions as the CI, and label the GitLab
  link an archive. No version number goes in that label — README version
  strings are gated by `scripts/verify-landing-versions.ps1`, and a hardcoded
  one would fail the next bump.
- Nothing is deleted: `.gitlab-ci.yml`, `mirror-push`, `mirror-check`,
  `mirror-release-to-gitlab.sh` and `verify-mirror.ps1` stay, parked behind
  their switches, on the #211/#212 precedent. Reviving GitLab means re-issuing
  the token, setting both variables, re-aligning `main`, and revisiting this
  entry — deliberately more than flipping one switch, because the half-states
  above are what this decision exists to end.
- `D:\Build` is now the only backup of any kind in the release path (D066), and
  `scripts/verify-release-export.ps1` is the only thing that checks it. If that
  gate is ever removed, this entry and D066 both have to be revisited first.

### D067 - The GitLab Ref Mirror Is Switched Off

`mirror-push` and `mirror-check` are gated behind the repository variable
`GITLAB_REF_MIRROR`, which is unset, so both skip. GitLab stops at `1bcc9c8`
(the v2.32.4 release commit) and no longer receives `main`. This ends what D066
narrowed: GitLab carried refs and only refs, and now it does not carry those
either. **There is no longer an off-GitHub copy of the git history** beyond
local clones — that is the cost of this decision, and it is why this is recorded
rather than treated as a workflow tweak.

Why:
- The break is not a flake and does not self-heal. The v2.32.4 release commit
  was pushed to GitLab directly, then entered GitHub `main` as PR #301's squash
  — the same tree under a different SHA (`1bcc9c8` vs `27024a3`). From that
  moment the two histories diverged, and `mirror-push` failed seven consecutive
  times with `non-fast-forward`. Every future merge fails the same way.
- Re-aligning is not a git problem, it is a permissions ritual. GitLab `main`
  is protected with `allow_force_push=false`, so the fix is: open force-push in
  the GitLab UI, force-push, close it again. The push was attempted and refused
  ("You are not allowed to force push code to a protected branch"). Nothing in
  the repository can do it, and it has to be repeated by hand every time this
  shape recurs — which is the *normal* release shape here, since tags go to
  GitLab first while `main` arrives via GitHub PR.
- What the mirror still bought was already small. D066 had narrowed it to refs:
  no Release objects, no AAB, no mapping, ten releases without one. Weighing a
  recurring manual protection dance against a copy of commits that are also in
  every local clone and on GitHub, the dance loses.
- Leaving it on and red was the worst of the three. A job that fails on every
  merge by design is the "red check that carries no information" #262 filed
  against `launch-smoke`, and `mirror-check` would have repeated the same
  verdict daily.

Decision:
- Both workflows keep their logic and gain one `if: vars.GITLAB_REF_MIRROR ==
  'true'`. Deleting them was rejected on the #211/#212 precedent — that PR
  deleted `.gitlab-ci.yml` and the next restored it behind a switch, because a
  deleted mechanism cannot be turned back on by someone who does not know it
  existed.
- Turning it back on is a sequence, not a variable: align GitLab to GitHub
  `main` by force-push (opening and re-closing protection), then set
  `GITLAB_REF_MIRROR=true`. Setting the variable first reddens the first run.
- `GITLAB_RELEASE_MIRROR` (D066) is a separate switch and is untouched.
- Tags are out of scope: `mirror-push` never carried them (its header says why),
  and the "GitLab tag first, GitHub second" order in `docs/RELEASE.md` and
  `AGENTS.md` is unchanged. One consequence is left for the next release rather
  than decided here: with GitLab `main` frozen at `1bcc9c8`, a new `v*` tag
  pushed there points at a commit GitLab's `main` does not reach. The tag and
  its objects are still complete and no release step reads GitLab, so this is
  odd rather than broken — but whoever cuts the next release should either
  re-align first or drop the GitLab tag push, and record which. **(Decided by
  D068 the same day: the tag push was dropped, so "the order is unchanged" above
  has expired. v2.32.5 was the first release cut GitHub-only.)**

### D066 - GitLab Mirrors Refs, Not Release Artifacts

GitLab carries `main` and every `v*` tag. It does not carry Release objects or
the AAB/mapping attached to them, and the documentation no longer claims it
does. The permanent copy of a released version's AAB, mapping, and six-locale
notes is `D:\Build`, written by `:app:exportReleaseToBuildDrive` and gated
before the tag by `scripts/verify-release-export.ps1`. This narrows D064, whose
"GitLab publishes it to the Generic Package Registry" bullet described an
intent, and D057, which set that up.

Why:
- Measured, not assumed. GitLab's newest Release is `v2.27.2 (2026-07-21)`. Ten
  releases shipped without one — v2.28.0 through v2.32.1 — first because the
  free CI minutes ran out mid-month, then because the token could not publish.
  Refs were never affected: `mirror-push` carried every tag and the daily
  `mirror-check` has been green throughout (#247, #252).
- The remaining blocker is one credential, not a design problem. #275 moved
  publication onto the GitHub runner, where the Packages and Releases APIs cost
  no CI minutes, and it fails with the exact cause: `GITLAB_TOKEN` carries
  `write_repository`, which cannot write packages or releases. Re-issuing it
  with the `api` scope is a maintainer action that has been deferred twice.
- A step that fails on every tag by design stops being a signal. Both v2.32.0
  and v2.32.1 ended red on it after the GitHub Release had already published
  its APK. That is the "red check that carries no information" #262 filed
  against `launch-smoke`, one job over.
- Nothing is lost while it is off. The GitHub Release still carries the APK
  (D062, D064); `D:\Build` still carries AAB and mapping under a pre-tag gate;
  the git history still has an off-machine copy on GitLab. **(That last clause
  expired with D067 — the ref mirror is off too. The rest of this bullet
  stands.)**

Decision:
- The tag job's `Export versioned release artifacts` and `Publish the GitLab
  release` steps run only when the repository variable
  `GITLAB_RELEASE_MIRROR` is `true`.
- Turning it back on is one variable, once `GITLAB_TOKEN` is re-issued with the
  `api` scope. `.github/scripts/mirror-release-to-gitlab.sh` and the GitLab-side
  `GITLAB_RELEASE_FROM_CI` path are kept unchanged for that day.

Amended 2026-08-05 (v2.32.2): the variable is now `true` while the token is
still `write_repository`-scoped — the maintainer's call, taken to see the
failure first-hand rather than infer it. It reproduced exactly as this entry
predicted: `Publish the GitLab release` returned HTTP 403 with the script's own
message naming the missing `api` scope, and it did so *after* `Create GitHub
release` had published `markleaf-v2.32.2.apk`. So the accepted state is now the
one this entry argued against — a step that fails on every tag — held
deliberately rather than by oversight, and the "nothing is lost" reasoning above
is unchanged: it is the job's colour that is wrong, not the release. The two
exits stay as written: re-issue the token, or unset the variable. Whoever acts
on this should update this amendment rather than leave the repository and its
decision record disagreeing again.
- Documentation states the narrower claim: README/landing already call GitLab a
  source mirror (D065); `docs/RELEASE.md` and `AGENTS.md` now say the same about
  release assets.
- If `D:\Build` is ever dropped, this entry and D064 both have to be revisited
  first — it is now the only permanent copy, not one of two.

### D065 - Distribution Guidance Separates Current Release From Update Channels

GitHub Releases is the public source of the current signed APK. F-Droid remains the
recommended route for automatic updates once its catalog has published that version.
GitLab remains a source mirror, but its release assets are not an installation promise.

Why:
- Google Play updates are currently paused, so the public documentation must name one
  unambiguous current-release source.
- F-Droid publication is valuable for trusted updates but can lag a GitHub release.
- The GitLab release publication step has had quota and availability failures; presenting
  it as interchangeable with GitHub can direct a user to an older or missing asset.

Decision:
- All six READMEs describe the same channel hierarchy.
- `docs/ROADMAP.md` treats distribution reliability and real-user evidence as the next
  gate, ahead of new broad features.
- This changes documentation and operations only; it does not add network access,
  analytics, accounts, or any new runtime dependency.

### D064 - The R8 Mapping Is Not A GitHub Release Asset Either

> Narrowed by D066: GitLab does not publish the mapping or the AAB, and has not
> since v2.27.2. `D:\Build` is the only permanent copy, not one of two. The
> asset list below is unchanged.

The GitHub Release carries exactly one asset, the signed APK. The R8 mapping is
still built, verified, and kept — as a 30-day workflow artifact — but it is no
longer attached to the Release. This narrows the asset list D062 defined.

Why:
- Nobody was taking it. The mapping is ~41 MB on every tag and the download
  count is 0 — checked on both v2.29.0 and v2.28.1, whose APKs pulled 6 and 43
  downloads over the same window. It is the AAB problem from D062 in a second
  form: a large file nobody installs, sitting next to a 2.7 MB APK that is the
  only thing a Releases visitor actually wants.
- Permanent copies already exist, which is what made the AAB omission safe and
  makes this one safe too. `:app:exportReleaseToBuildDrive` writes the mapping
  to `D:\Build` next to the AAB, and GitLab publishes it to the Generic Package
  Registry (D057).
- Play Console holds its own deobfuscation copy for anything installed from
  Play, so the GitHub asset only ever mattered for sideloaded crash reports —
  and those are handled from `D:\Build` by the same maintainer who has the file.

Decision:
- `gh release create` attaches `markleaf-vX.Y.Z.apk` only.
- Retention is set per artifact and reflects how long each one can still be
  useful: `markleaf-r8-mapping` 7 days (regenerated on every PR and push, no
  post-hoc value), `markleaf-release-aab` 14 days (dead once uploaded to Play),
  `markleaf-release-mapping` 30 days (the only GitHub-side copy of a released
  version's mapping).
- CI verification is unchanged. The release job still fails if the APK, AAB, or
  mapping is missing from the build outputs — `Verify R8 mapping exists` kept
  the check when the release-asset copy step was removed.
- `D:\Build` is now the primary permanent copy, not a redundant one. GitLab is
  a real mirror but not a guaranteed one: its CI minutes have run out mid-month
  before (v2.28.0/v2.28.1 shipped without GitLab Releases) and `SKIP_GITLAB_CI`
  can disable it outright. If the local export is ever dropped, this entry has
  to be revisited before it is.

### D063 - Passcode Backoff Uses Wall-Clock And Does Not Resist Clock Tampering

`PasscodeBackoff`'s retry deadline is an absolute `System.currentTimeMillis`
timestamp persisted in DataStore, so moving the device clock forward clears an
in-progress wait. That is accepted, and the limit is now written down instead of
being left implied by the changelog's "force quitting the app does not reset it"
(#158).

Why:
- Every alternative trades one bypass for another. `SystemClock.elapsedRealtime`
  is monotonic and survives a clock change, but resets on reboot — and rebooting
  is cheaper than opening Settings to change the date, so that swap makes the
  gate weaker, not stronger. Persisting both and taking the longer remaining wait
  closes each one individually but still falls to reboot *plus* clock change, and
  doubles the state that has to stay consistent.
- Closing it properly needs a time source the device owner cannot move: a server,
  or a TEE-backed monotonic counter. Markleaf has no INTERNET permission
  (`AGENTS.md` non-negotiables), so a server is out, and a TEE counter is real
  work for a gate that is not the security boundary.
- The backoff exists to slow someone guessing at the keypad — a shoulder-surfer,
  or a borrowed unlocked phone. Against an attacker who can open Settings and
  change the system date, the Locked space was never the obstacle: note bodies
  are unencrypted in the app database (D061, `docs/ROADMAP.md`), so the same
  access already reads them without a passcode at all.

Decision:
- Keep the wall-clock deadline. Do not add `elapsedRealtime` tracking.
- `docs/SECURITY.md` states what the Locked space does and does not protect
  against, naming the clock-tampering limit. A rate limit whose strength is
  overstated is worse than one whose ceiling is written down.
- Revisit only if the Locked space stops being a visibility gate — that is, if
  per-note encryption lands and makes the passcode the actual boundary.

### D062 - The AAB Is Not A GitHub Release Asset

> Narrowed by D064: the Release now carries one asset, not two — the mapping was
> dropped from the list as well. Everything below about the AAB still holds,
> except the GitLab bullet: D066 records that the registry copy stopped at
> v2.27.2, so `D:\Build` is what makes the omission safe.

The GitHub Release carries exactly two assets — the signed APK and the R8
mapping. The signed AAB is built and verified in the same tag job, but it is
published everywhere except the GitHub Release.

Why:
- The AAB exists for one consumer, Play Console, and that hand-off is local:
  `:app:exportReleaseToBuildDrive` writes it to `D:\Build` and the maintainer
  uploads it by hand. A GitHub copy would be a third artifact nobody installs —
  an `.aab` cannot be sideloaded, so offering it to the people who download from
  GitHub Releases invites the wrong file.
- A permanent download link already exists for anyone who needs one: GitLab
  publishes the AAB to its Generic Package Registry and links it from the GitLab
  Release (D057). The mirror is what makes the omission safe.
- CI still verifies the AAB — it is uploaded as the `markleaf-release-aab`
  workflow artifact, and the release job fails if the APK, AAB, or mapping is
  missing from the build outputs. Not attaching it is a distribution choice, not
  a gap in verification.

Decision:
- `gh release create` attaches `markleaf-vX.Y.Z.apk` and
  `markleaf-vX.Y.Z.mapping.txt` only. Do not add the AAB.
- Docs describing the release state the two-asset reality and say where the AAB
  actually goes. This drifted twice — `docs/RELEASE.md` claimed "all three
  assets" for two releases (#158, fixed in #168) and `AGENTS.md` claimed both
  providers publish "APK/AAB 릴리스" until this entry — so treat the asset list
  as a documented interface, not incidental prose.

### D061 - Locked Notes Stay Hidden From Every Derived Read Path

The Locked space is a UI-visibility gate, so every surface that derives text
from note rows — not just the note list — must apply the `locked = 0` filter.

Why:
- v2.25.0 filtered the primary list, search, tags drill-down, widget, and sync
  export, but backlinks and tag counts still read locked rows. A locked note's
  title appeared in the note-information sheet of any note it linked to, and a
  tag used only by locked notes showed a non-zero count that drilled down to an
  empty list.
- A note mirrored to the sync folder *before* being locked kept its readable
  plaintext file, because the export guard only stops future saves.
- `[[Title]]` pointing at a locked note fell through to the "create a new note"
  branch, silently producing a second note under the same title.

Decision:
- `NoteLinkDao.observeBacklinks` and `TagDao.observeTagsWithCounts` filter
  `locked = 0`, matching the queries that already did.
- Locking a note deletes its mirror file when a sync folder is configured, and
  unlocking rewrites it. Delete-on-lock without restore-on-unlock would make the
  note permanently absent from the user's folder.
- Wikilink resolution asks `countLockedNotesWithTitle` after a miss and reports
  "That note is in Locked notes." It does not open the note (that would bypass
  the passcode) and does not create a duplicate. Naming the whereabouts leaks
  nothing new, because the link text is already visible in the current body.
- The Locked screen raises `FLAG_SECURE` for as long as it is composed,
  independent of the global screenshot-protection setting, and restores the
  setting's value on exit.
- Wrong passcodes are rate-limited by `PasscodeBackoff`: four free attempts,
  then a 30s wait doubling per failure to a 5-minute cap. The counter and
  deadline live in DataStore so force-stopping the app cannot clear an
  in-progress backoff. `attemptLockPasscode` is the only unlock entry point so
  the policy cannot be bypassed by a new caller.

Not decided here:
- Encryption at rest for locked notes stays out of scope per `docs/ROADMAP.md`
  ("명시적 비범위와 보류"), which reserves per-note encryption until a separate
  threat model and migration design covering search, attachments, and folder
  mirror is approved.
- Biometric unlock of the Locked space is deferred: it would let anyone who can
  pass the device biometric read notes gated on a *separate* secret, which is a
  product decision about what the passcode promises rather than a hardening fix.

### D060 - Public Landing Uses Quiet Proof And Real Product Evidence

The GitHub Pages landing page prioritizes verifiable product behavior and data
ownership over a decorative feature graphic or repeated marketing cards.

Why:
- The previous hero repeated the Markleaf wordmark inside both the background
  graphic and heading, while no real app screen appeared on the page.
- Equal feature and download cards flattened the product story and made a
  paused Google Play channel look as current as F-Droid.
- A privacy-first app should not require a third-party font request merely to
  explain that promise.

Decision:
- Use the Quiet proof direction: product-aligned green-neutral tokens, large
  plain-spoken Korean copy, real store screenshots, and one DOM-rendered `.md`
  receipt as the signature visual.
- Structure the page as hero -> trust ledger -> write/organize/own stories ->
  privacy flow -> install hand-off.
- Recommend F-Droid, link GitHub to `releases/latest`, label Google Play as
  update-paused, and keep source/license visible.
- Ship static semantic HTML and token-driven CSS with no analytics, runtime API,
  font CDN, or decorative JavaScript. Motion is limited to interactive feedback
  and respects reduced-motion preferences.
- Derive only responsive WebP renditions from the existing fastlane screenshots
  so the landing shows real UI rather than an invented interface while avoiding
  oversized image transfers.

### D059 - Quiet Editor Uses Three Progressive Formatting Surfaces

The Phase 29 editor replaces permanent formatting chrome with progressive
disclosure while preserving the full Markdown action inventory.

Why:
- A permanently visible horizontal toolbar competes with the document and uses
  scarce phone viewport height even when formatting is not needed.
- Selection has a smaller, more predictable action set than general block and
  structure formatting.
- Android's platform selection menu, IME, accessibility focus, and Storage
  Access Framework picker must keep their established ownership boundaries.

Decision:
- Use a compact, footer-anchored `Aa` entry for normal editing.
- Replace that entry with Bold, Italic, Link, and More actions while source text
  is selected; keep Android Cut/Copy/Paste platform-owned.
- Put the complete existing action inventory in a non-modal expanded style
  panel anchored to the editor column. Use a content-width surface on phones
  and a bounded popover on expanded layouts without restoring a permanent
  tablet toolbar.
- Preserve the editor focus/selection and IME for touch entry. Keyboard or
  assistive-technology entry moves navigation focus into the panel and returns
  it on Back/Escape dismissal.
- Quick Insert, autocomplete, find/replace, preview, focus mode, and external
  pickers preempt formatting surfaces. Existing shortcuts and formatting
  transformations remain authoritative.
- Require a component-state showcase or Roborazzi harness before integrating
  the new primitives into `EditorScreen.kt`.

Implementation:
- Keep the 13 formatting transformations behind one `EditorFormattingAction`
  inventory, while retaining the editor's existing hardware shortcut handling
  and Quick Insert transformation path.
- Hide formatting whenever Quick Insert, autocomplete, find/replace, preview,
  focus mode, top-bar menus, dialogs, or the SAF picker owns the interaction.
- Use 48dp actions in a vertically scrolling panel. On phones it follows the
  editor content width; at expanded width it is capped at 360dp.
- Touch actions restore the editor caret/selection, keyboard opening focuses
  Bold first, and Back/Escape dismiss before leaving the editor.

### D058 - Bear-Class Roadmap Prioritizes Product Cohesion Over More Feature Breadth

After v2.22.0, Markleaf already covers the main local Markdown feature set. The
next roadmap prioritizes how existing capabilities appear, connect, and recede
over copying additional Bear checklist items.

Why:
- The remaining daily friction is concentrated in editor chrome, raw syntax
  presentation, fragmented navigation, and capture entry points.
- Bear is useful as an interaction-quality benchmark, but Markleaf must keep its
  own visual identity, Android conventions, and local-first product contract.
- OCR, sketching, broad document export, and dozens of themes have lower value
  than improving the open -> write -> organize -> find -> export loop.

Decision:
- Execute the sequence Quiet Editor -> Living Markdown -> Smart Library ->
  Capture Everywhere -> Personal Writing.
- Keep Markdown text as the database, export, and folder-mirror source of truth.
  Active-context marker hiding is a reversible presentation layer, not a block
  document model or full WYSIWYG editor.
- Preserve no-INTERNET, no-account, no-analytics, F-Droid-friendly constraints
  in every phase.
- Do not schedule per-note encryption/E2EE until a separate threat model covers
  search, attachments, folder mirror, migration, and recovery behavior.
- Treat `docs/ROADMAP.md` v2.23+ as the current execution contract and
  `docs/BEAR_BENCHMARK_GAP.md` as a historical MVP-era assessment.

### D057 - GitLab Is A Public, Independently Built Release Mirror

> Superseded in part by D066: the binary half has published nothing since
> v2.27.2. As of 2026-08-05 the tag steps are switched back on but fail on every
> tag, because `GITLAB_TOKEN` still lacks the `api` scope — so GitLab remains a
> source mirror in practice, refs only. The pipeline and the registry
> coordinates below are kept for the day the token is re-issued.

GitLab is a public source and binary mirror with its own signed tag pipeline,
not merely a private Git ref backup or a link back to GitHub artifacts.

Why:
- Users need a second place to download a release when GitHub is unavailable.
- Expiring CI artifacts are unsuitable as public release files.
- Rebuilding on GitLab verifies that the mirrored source can produce the same
  update-compatible binaries without depending on GitHub Actions.

Implementation:
- Branches and merge requests run non-secret test, lint, and debug APK gates.
- Protected `vX.Y.Z` tags can access hidden/protected signing variables, build
  signed APK/AAB files, and verify the fixed production certificate digest.
- The APK, AAB, R8 mapping, and six-locale notes are uploaded to the GitLab
  Generic Package Registry and linked from a GitLab Release.
- The Play Console export remains `D:\Build` with AAB, mapping, and notes only;
  GitLab-specific APK export uses an explicit CI output directory.
- GitHub tags remain the F-Droid update source, so GitLab redundancy does not
  alter the F-Droid pickup path.
- Repository updates use ordered dual push from one local history (GitLab,
  then GitHub). Automatic bidirectional provider mirroring is intentionally
  disabled to avoid conflicts, propagation loops, and duplicate tag releases.

### D056 - Release Artifacts Export To The Canonical Build Drive

Play submission artifacts are written directly to `D:\Build`.

Why:
- The Desktop `Build` item is a shortcut, while OneDrive can also expose a different directory with the same visible name.
- Resolving the Desktop first can silently place signed artifacts in the wrong directory even though the expected shortcut exists.
- A canonical destination makes release verification deterministic and keeps large AAB/mapping files out of OneDrive.

Implementation:
- `:app:exportReleaseToBuildDrive` creates or reuses `D:\Build` and writes the flat, versioned artifact set there.
- `:app:exportReleaseToDesktop` remains only as a compatibility alias and delegates to the canonical task.
- Release verification checks the files under `D:\Build`, not the Desktop path.

### D055 - Quick Insert Emits Plain Markdown And Keeps Existing Editor Chrome

Quick Insert is a local editor accelerator, not a new block model or stored command language.

Why:
- Markleaf's portability promise requires inserted content to remain ordinary Markdown in Room, exports, shares, and mirrored files.
- A line-scoped `/query` avoids false positives in URLs and prose while making common structures reachable without adding more toolbar buttons.
- Keeping the existing toolbar in the first release makes Quick Insert additive and reversible while its real-world usefulness is established.

Implementation:
- The current line must contain only optional indentation followed by `/query` at a collapsed caret.
- Fourteen commands insert headings, lists, quote/code/divider/table/callout structures, wikilink/image affordances, or an ISO local date.
- Filtering, selection, and Markdown transformation run entirely on-device with no permission, dependency, schema, or network change.
- The panel reuses the editor's Material suggestion-surface language and supports touch plus external-keyboard Up/Down/Enter selection.

### D054 - Tag Filters Use The Stored Tag Index, Not FTS Query Parsing

Tag-filter searches that start with `#` should resolve through the `tags` and `note_tag_cross_ref` tables instead of the general full-text search path.

Why:
- Markleaf's tag grammar allows characters such as `-`, `_`, and `/`.
- SQLite FTS query parsing can treat punctuation such as `-` as syntax or token boundaries, so a valid tag like `#old-notes` can be indexed correctly but fail when routed through `MATCH`.
- A tag tap is an exact local filter, not fuzzy body search, so the cross-ref table is the more accurate source of truth.

Implementation:
- `LocalNoteRepository.searchNotes` detects non-empty `#tag` queries, normalizes the tag name with `TagParser.normalizeTagName`, and calls a dedicated DAO query.
- `NoteDao.searchNotesByTag` joins active notes through `note_tag_cross_ref` and `tags`, preserving the existing pinned/sort/updated ordering.

### D053 - Starter Notes Should Teach By Being A Beautiful Sample Notebook

Markleaf's first-run notes should be a useful sample notebook rather than a thin feature checklist.

Why:
- The best onboarding for a writing app is a small set of notes that users can read, preview, edit, search, link, export, and delete like their own notes.
- A sample notebook can show the real product surface: Markdown styling, images, callouts, tables, code, footnotes, checklists, tags, wikilinks, backlinks, and folder mirror behavior.
- This matches the product direction of clearer proof and first-3-minute flow validation without adding network, account, analytics, or API behavior.

Implementation:
- First-run starter notes now seed six regular notes: Welcome, Markdown showcase, daily journal, project brief, tags/search/backlinks, and local folder mirror.
- The showcase note references a bundled Markleaf feature graphic copied into app-private `attachments/starter-note-2/`, so Preview renders a real local image.
- Starter seeding indexes both tags and wikilinks so the sample notebook's organization and backlink behavior are live immediately.
- All supported starter-note raw resources keep the same six-note separator structure.

### D052 - Final Writing Feel Polish Keeps Focus, Preview, and Toolbar Changes Small

Markleaf treats the final editor polish pass as a tactile interaction pass rather than a feature pass.

Why:
- The editor already has the larger Bear-class canvas work from D051; the next value is removing small breaks in flow rather than adding more chrome.
- Returning from Preview, tapping formatting controls, accepting wikilink suggestions, or closing Find/Replace should not leave the user hunting for the cursor again.
- Preview should feel like the same writing canvas rendered differently, so its left/right rhythm should align with Edit mode.
- Toolbar density can be made calmer without reducing the Material touch target size.

Implementation:
- Added an editor `FocusRequester` and a scoped focus flag so new notes, Preview -> Edit, toolbar actions, wikilink completion, and Find/Replace edits return focus to the text field.
- Wrapped Edit/Preview body swapping in `Crossfade` for a softer transition without changing navigation or persistence behavior.
- Matched preview content padding to the editor canvas (`20.dp` horizontal) and trimmed toolbar group spacing while keeping `IconButton` touch targets intact.

### D051 - Bear-class Editor Canvas, Typography, Empty States, and Notes List Spacing/Metadata Polish (Phase 24)

Markleaf refines the core visual identity and typography canvas to deliver a highly polished, serene, and premium writing and browsing experience, aligning with the Bear-class Android Markdown application guidelines.

Why:
- Premium note-taking apps depend heavily on spacing, grids, and typographical rhythm (the final 10% details) to alleviate eye strain during long writing sessions.
- Default system text settings and tight borders make standard text fields look cluttered and basic. Adding breathing room through a 1.6x line-height ratio (`26.sp` for `16.sp` font) transforms readability.
- BasicTextField's decorationBox empty-state placeholders must not block click events or hide the underlying editor field, which causes focus/cursor bugs. Rendering the inner text field unconditionally beneath the beautiful brand-emerald tinted placeholder ensures UX safety.
- The notes list visual density is enhanced by shifting minor layout controls (dates/times) to natural, clean row metadata and grouping lists cleanly via customized, toned-down section header gaps.

Implementation:
- **Typography and Canvas Spacing**: Updated `Theme.kt` bodyLarge typography lineHeight to `26.sp`. Adjusted `EditorScreen.kt` main Column pad to `horizontal = 20.dp, vertical = 12.dp` and mapped the bodyLarge typography to the `BasicTextField` explicitly.
- **Robust Empty States**: Modified `EditorScreen.kt`'s empty state to always render `innerTextField()` inside a parent Box, avoiding focus blocks, while painting the stylized brand-green emoji placeholder. Refined `NotesListScreen.kt`'s empty state with a bold header, M3-large rounded button incorporating an icon, and balanced paddings.
- **Notes List Metadata and Rhythm**: Added last modified relative dates to note items in `NotesListScreen.kt` using a custom `formatUpdatedTime` helper. Tuned `NoteRow` margins to `horizontal = 16.dp` and row interior pad to `16.dp/12.dp`. Redesigned `SectionHeader` with `labelMedium` SemiBold styling and comfortable top-weighted paddings.

### D050 - Bear-class Smart Text Formatting Toggle, Selection Retention & Word Wrapping (Phase 23)

Markleaf implements highly advanced, premium Markdown formatting actions (Bold, Italic, Strikethrough, Inline Code) inspired by the Bear editor, resolving smart toggling, unwrapping, and multi-lingual word wrapping directly on-device.

Why:
- Standard markdown editors often force users to manually select exact word boundaries or suffer empty placeholders.
- A premium, state-of-the-art writing experience requires wrapping the surrounding word seamlessly at a collapsed cursor, distinguishing Korean, English, and markdown boundaries.
- Re-triggering a formatting command within active markers must intelligently unwrap (toggle off) rather than nesting or breaking the document.
- Preserving the drag selection range even after applying markdown markers enables fluid, non-disruptive continuous editing.

Implementation:
- Modified `MarkdownEditActions.findWordAtCursor` to strictly respect whitespaces and markdown characters (`*`, `~`, `` ` ``, `_`) as boundaries, returning collapsed range when cursor is placed on a space unless at the end of the text.
- Overhauled `MarkdownEditActions.wrapSelection` to retain drag selection boundaries, identify already-wrapped texts (Case 1-A/1-B) and collapsed active formatted areas (Case 2-A) to perform seamless "Unwrap" toggles.
- Wired 12 unit tests in `MarkdownEditActionsTest.kt` verifying word-wrapping bounds, selection ranges, multi-marker boundaries, Korean/English inputs, and fallback structures.

### D049 - Offline-First Sync/Conflict Center, Attachment Privacy, and French Localization supporting Commercial Readiness

Markleaf integrates multi-device offline-first sync conflict resolution, stripes sensitive metadata from image attachments, adopts high-quality PDF print configurations, and expands European locale readiness via fr-FR translations.

Why:
- Play Store commercial launch requires robust local privacy (no accidental coordinate or metadata leaks inside attachment files).
- Multi-device sync using the folder-mirror flow generates local conflicts (other device copies) which must be manageable directly in-app.
- Providing high-fidelity PDF layouts ensures standard-compliant note exporting without network delegation.
- France and other French-speaking European locales are prime audiences for lightweight offline Markdown note applications.

Implementation:
- **Attachment EXIF Stripping**: `AttachmentManager` copies SAF-picked files to app-private storage, then immediately wipes coordinate (`TAG_GPS_LATITUDE`), device maker (`TAG_MAKE`), software, and timestamp markers from image headers.
- **Sync/Conflict Center**: `SyncCenterScreen` displays persistent sync folder configuration details, last synced timestamps, and registers the `observeConflictNotes` room flow query which detects notes matching the mirror conflict schema `%(다른 기기 사본%`. Users can inspect and delete duplicate copies permanently.
- **fr-FR Translations**: `res/values-fr/strings.xml` maps all 200+ localized string resources, matching English and Korean resource parity, coupled with raw-fr starter notes.
- **PDF Styling**: `ExportPdf` renders high-quality A4 document flows with 20mm vertical / 18mm horizontal margins, page-break safeguards on headers/lists/tables, and custom JetBrains Mono code rendering.

### D048 - Room Schema Export And Migration Regression Are Release Gates

Markleaf commits Room schema JSON from database version 12 onward and keeps migration regression coverage for the oldest supported public migration path.

Why:

- A local-first notes app cannot treat database migration as an implementation detail. User notes, tags, links, attachments, and sync metadata must survive app updates.
- F-Droid/source builds benefit from committed schema metadata because generated database structure is explicit and reviewable.

Implementation:

- `AppDatabase` uses `exportSchema = true`.
- KSP writes Room schemas to `app/schemas`.
- Android tests include `AppDatabaseMigrationTest`, which creates a representative v4 SQLite database and opens it with the production migration chain through v12.
- `AppDatabase.ALL_MIGRATIONS` is internal so tests and production share the exact migration list.

Legacy schema note:

- Historical v4-v11 Room JSON files were not committed before this decision, so they cannot be reconstructed with perfect Room identity hashes. Instead, the regression test builds the legacy v4 tables directly and validates the real migration behavior: notes, tags, cross refs, FTS rebuild, removed/reintroduced tables, and the v12 `lastImportedAt` column.

Implications:

- Future schema changes must update `app/schemas` and add or extend migration tests in the same change.
- `fallbackToDestructiveMigration()` remains forbidden for release paths.

### D047 - Release Builds Use R8 + Resource Shrinking With A Minimal proguard-rules.pro

Markleaf release builds run R8 with `isMinifyEnabled = true` and `isShrinkResources = true`. Custom keep rules live in `app/proguard-rules.pro` alongside the AGP-supplied `proguard-android-optimize.txt`. The R8 mapping file is attached to every CI build as an artifact and to every tag release as a downloadable asset (`markleaf-vX.Y.Z.mapping.txt`).

Why now:

- Phase 22 commercial readiness requires that the release build pass through a production gate rather than ship as a debug-quality APK. R8 catches a class of bugs (unused-code paths that survive minification, reflection couplings that need an explicit keep rule, lint Errors that only matter in release) that the debug-only CI never exercised.
- The size win is significant — APK 12 MB → 1.7 MB, AAB 4.0 MB — but the more important benefit is that we now have a real production gate.

Why a minimal proguard-rules.pro:

- AGP's default `proguard-android-optimize.txt` plus the consumer ProGuard rules shipped with Compose, Room, DataStore, Coil, kotlinx.coroutines, and commonmark-java already cover almost all of Markleaf's surface. Adding broad `-keep class **` style rules would defeat the purpose of R8.
- The only rules we add are ones that document an undocumented coupling: Room entity field names (used by generated SQL + the SAF folder mirror frontmatter codec), `AppSettings` (legible in user-supplied stack traces), `SyncFrontmatter` / `NoteFolderMirror` (debugging round-trip of user-supplied `.md` files), `QuickNoteWidget` (manifest entry redundancy), kotlinx.coroutines volatile fields, and `assumenosideeffects` for `android.util.Log` calls.
- Every rule has a comment explaining *why* it exists, so a future maintainer can remove rules whose underlying coupling has gone away.

Mapping artifact:

- The R8 mapping file is uploaded as `markleaf-r8-mapping` on every CI build for short-term debugging, and as `markleaf-vX.Y.Z.mapping.txt` attached to the GitHub Release for long-term archival.
- This lets Play Console crash reports and any external bug report referencing a stack trace be deobfuscated against the exact mapping that shipped.

CI gates added:

- `./gradlew :app:lintRelease` runs on every push/PR; failure uploads `lint-results-release.html` for triage.
- `./gradlew :app:assembleRelease` runs on every push/PR and verifies the APK exists and is non-empty. This is a hard gate so R8 regressions cannot land on `main` undetected.
- The `launch-smoke` job stays `continue-on-error: true` against the debug APK — its emulator-flakiness predates this change and is out of scope here. A release-APK runtime smoke (against the R8-shrunk + debug-signed `benchmark` variant) is a planned follow-up.

Implications when R8 strips something at runtime:

- The fix is always to add a precise `-keep` rule in `app/proguard-rules.pro` with a comment explaining the coupling. Disabling R8 entirely or adding overly broad keep rules is not acceptable.

### D046 - Disable Android Auto Backup Entirely Via allowBackup="false"

Markleaf excludes its app data from Android Auto Backup and Device-to-Device transfer by setting `android:allowBackup="false"` on the `<application>` element of the main `AndroidManifest.xml`. No `android:dataExtractionRules` resource is introduced.

Why:

- Markleaf's user-facing promise is that data does not leave the device until the user explicitly exports, shares, opens an external link, or points the SAF folder mirror at a folder. An OS-level Auto Backup to the user's Google Drive happening silently in the background would conflict with that promise, even though it is technically a Google Account-bound copy.
- The conservative default for a local-first privacy app is to opt out of system backup entirely, then re-introduce a partial backup only if a clear product reason emerges.

Why allowBackup="false" instead of dataExtractionRules:

- `android:dataExtractionRules` (Android 12+) shines when you need to back up *some* paths and exclude others. Markleaf wants to exclude *everything*. In the all-or-nothing case, `allowBackup="false"` is shorter, applies uniformly across API 26..latest, and removes the legacy `fullBackupContent` vs new-rules duality.
- Managing both `dataExtractionRules` and `allowBackup` on minSdk=26 doubles the policy surface area (legacy device behaviour vs Android 12+ behaviour) for no extra precision in this case.
- If a future change demands fine-grained policy (e.g. back up user settings but never the note DB), `dataExtractionRules` can be reintroduced at that time.

Implications:

- Android 6 through 11 Google Drive Auto Backup never receives Markleaf data.
- Android 12+ Device-to-Device transfer also excludes Markleaf data (since `allowBackup="false"` opts out of both backup paths in those versions).
- Multi-device users move data via Markdown export, share sheet, or the v2.1 SAF folder mirror — all explicit OS dialogs.
- The `benchmark` build variant no longer overrides `allowBackup`; it inherits the main manifest's `false`. The `<profileable>` element stays since it is what Macrobenchmark actually needs.
- Privacy / Security / No-Cloud documents and the README all reflect this policy and the precise distinction between "Markleaf itself has no INTERNET permission" and "the user can move data via OS-mediated paths."

### D045 - Play Distribution Baseline Targets API 35

Markleaf Play Store distributions should target Android 15 (API level 35) or higher.

Implications:

- `compileSdk` and `targetSdk` are set to 35 for release submissions.
- Version progression continues monotonically for Play upload compatibility.
- Release validation includes signed AAB generation in addition to APK checks.

### D044 - Compose UI Tests Use An Isolated Debug Test Host

Device Compose UI tests should not depend on production `MainActivity` state or the persistent Room database.

Implications:

- UI test scenarios can mount the real `MarkleafNavHost` in a debug-only `TestHostActivity`.
- Activity-based UI tests use an in-memory Room database per test so notes, tags, and trash state do not leak between cases.
- AndroidX test runtime dependencies stay aligned with the tracing runtime used by the test runner.
- Production release behavior remains unchanged because the test host exists only in the debug source set.

### D043 - Editor Toolbar Icons Must Explain Ambiguous Actions

Ambiguous editor toolbar actions should combine distinct visual affordances with Material tooltips.

Implications:

- Markdown link keeps the common chain icon because it represents inline link insertion.
- Wiki link uses the local `[[ ]]` syntax as its visible affordance instead of reusing the same chain icon.
- Icon-only editor toolbar actions expose plain tooltips for long press and hover without adding network, account, or external service behavior.

### D042 - Release Automation Prefers Canonical APK Output Path

GitHub release automation should prefer the canonical AGP release APK path before falling back to broader discovery heuristics.

Implications:

- The common `app/build/outputs/apk/release/app-release.apk` path is treated as the first-class source for signing verification and asset upload.
- Fallback discovery remains available only for unexpected AGP layout differences.
- Release automation minimizes ambiguity between debug, release, and nested APK outputs.

### D041 - Release Verification Must Exclude Debug APKs

GitHub release automation should never let debug APKs participate in release signing verification or release asset upload.

Implications:

- APK selection in CI filters for release-specific filenames or directory segments.
- Release signing checks validate the production-signed artifact only.
- GitHub Release assets cannot accidentally ship a debug-signed build.

### D040 - Tag Release Gradle Flags Use Environment Properties

GitHub Actions tag release automation should pass required Gradle project properties through `ORG_GRADLE_PROJECT_*` environment variables when shell argument parsing proves unreliable.

Implications:

- Required release flags no longer depend on bash quoting or task/option ordering.
- The release job executes the intended task graph consistently across CI runners.
- Signing verification and asset upload can rely on the release task having actually run.

### D039 - Tag Release Gradle Invocation Must Use Native CLI Ordering

GitHub Actions tag release steps must pass Gradle project properties using the normal CLI ordering instead of quoted pseudo-task forms.

Implications:

- `-P...` flags appear before the target task path in release automation.
- The release job must execute the real `:app:assembleRelease` task rather than silently falling back to `:help` or malformed task parsing.
- Subsequent signing verification and asset upload only make sense after the real release task has run.

### D038 - Release Automation Searches The Full App Build Tree

GitHub release automation should search the full app build tree for APK outputs when narrower output directory assumptions fail in CI.

Implications:

- Release verification survives AGP output layout differences across runners and plugin behaviors.
- Release asset upload uses the same full-build-tree APK discovery as signing verification.
- The release workflow prefers a real produced APK over any directory-layout assumption.

### D037 - Release Automation Recursively Discovers APK Outputs

GitHub release automation should search the full release output tree for APK files instead of assuming the final APK sits directly in the top-level release directory.

Implications:

- Release verification tolerates AGP layouts that place the final APK in nested subdirectories.
- Asset upload uses the same recursively discovered APK path as certificate verification.
- Release automation remains resilient to output layout changes across CI environments.

### D036 - Release Automation Discovers The Built APK Directly

GitHub release automation should be able to find the produced release APK even when AGP does not emit auxiliary metadata files in CI.

Implications:

- Release signing verification and asset upload discover the first real `*.apk` inside the release output directory.
- Tag release automation no longer depends on `output-metadata.json` being present in the CI workspace.
- Release publication remains tied to the actual built APK file, not to a guessed filename or optional metadata sidecar.

### D035 - Release APK Path Comes From Output Metadata

GitHub release automation should resolve the produced APK path from Gradle output metadata instead of assuming a fixed filename.

Implications:

- Certificate verification and release asset upload both use the same metadata-derived APK path.
- AGP output filename changes do not silently break tag release publication.
- Release workflow validation remains tied to the actual built artifact, not a guessed path.

### D034 - Failed Public Releases Recover With A New Monotonic Version

When a public tag release fails before publishing correctly, Markleaf should recover with a new app version and tag instead of rewriting or reusing the failed tag.

Implications:

- Android `versionCode` remains strictly increasing even if a failed build artifact was shared or cached externally.
- Git tags and GitHub Releases preserve an auditable history of failed versus successful release attempts.
- Release workflow fixes should be validated on the next fresh tag release, not bypassed by a manual-only publication path.

### D033 - Backup Status Should Report Local Operation Counts

Backup and restore feedback should describe what happened locally, not only success or failure.

Implications:

- Settings shows note, attachment, and link counts after ZIP backup/restore.
- Failed backup/restore attempts use error styling and actionable copy.
- Status feedback remains local and does not add telemetry or network reporting.

### D032 - Backlinks Show Local Context

Backlinks should show the source note title and a short local snippet around the link occurrence.

Implications:

- The editor can explain why a note links here without opening the source note first.
- Snippets are generated from local Markdown content and do not require search indexing or network services.
- Existing backlink navigation stays unchanged: tapping a backlink opens the source note.

### D031 - Tag Counts Include Active Notes Only

Tag list counts should describe currently visible, active notes.

Implications:

- Trashed notes do not contribute to tag counts.
- Tag rows navigate to the existing local `#tag` search instead of introducing a separate tag detail route.
- The tag screen remains a lightweight index over local Room data.

### D030 - Markleaf Uses A Stable App Color Scheme By Default

Markleaf should use its own theme colors by default instead of letting Android dynamic color replace the core palette.

Implications:

- Note list titles and prominent navigation text can use predictable theme contrast across devices.
- Dynamic color can still be reintroduced later as an explicit setting if it is tested against all key surfaces.
- Pane backgrounds should pair a `colorScheme` surface role with the matching content role instead of alpha-blending unrelated surfaces.

### D029 - Search Screen As Quick Open

The existing Search screen is the quick-open surface for local navigation.

Implications:

- A single query can surface notes, tags, and wiki-link labels.
- Tags refine the current query to `#tag`.
- Resolved wiki links open the target note directly; unresolved labels refine the query.
- Quick-open remains fully local and uses existing Room/Flow sources.

### D028 - Empty States Should Offer Direct Next Actions

Empty states should guide the next useful local action instead of only describing absence.

Implications:

- The empty note list includes a direct create-note action in addition to the floating action button.
- The empty editor explains the local Markdown writing affordances without sending users to external help.
- Empty-state copy is covered by locale resource parity checks.

### D027 - Locale Resource Parity

Every supported UI locale must keep the same string resource keys as the default locale.

Implications:

- Default English, Korean, and Spanish resources are maintained through Android resource qualifiers.
- Starter notes are localized through raw resource qualifiers where a locale-specific file exists.
- A unit test verifies localized string key parity and starter note file availability.

### D026 - Indexed Search Path For Large Local Datasets

Markleaf should use indexed local database paths for large note collections.

Implications:

- Notes list/trash/title lookup paths have explicit SQLite indexes.
- Search uses the local FTS table with rowid-based joins instead of title-based joins or full LIKE scans.
- Search results are capped to 200 rows to keep UI rendering predictable on large local datasets.
- Large dataset regressions are covered by a 10,000 note repository search test.

### D025 - Bounded Local Note Snapshots

Note version history is stored locally in Room as bounded note snapshots.

Implications:

- Markleaf snapshots the previous note body before meaningful title/content/excerpt updates.
- Autosave does not create unlimited versions; snapshots are rate-limited to about one per five minutes and pruned to the latest 50 per note.
- Restoring a snapshot stores the current version first, then restores the selected local snapshot.
- Snapshots are deleted with their parent note through Room cascade behavior.

### D024 - Local Advanced Markdown Preview Scope

Advanced Markdown preview should stay local and dependency-light.

Implications:

- Tables are parsed and rendered directly in Compose.
- ~~Inline `$...$` and display `$$...$$` math notation are shown as readable local math blocks/segments.~~
  **Corrected 2026-10-01 (D081):** no math handling exists. Whatever the hand-rolled parser did, it
  left with it in v2.3.0 (commonmark-java); `$…$` renders as the text it is. Math stays unsupported
  rather than half-styled, because a `$` pattern also matches prices (`$5 and $10`).
- A full KaTeX-compatible rendering engine is deferred until it can be added without network access, proprietary SDKs, or F-Droid compatibility risk.

### D023 - Fixed Production Signing Certificate

Release APKs must continue to use the same production signing certificate.

Certificate SHA-256 digest:

```text
0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a
```

Implications:

- Tag release builds require release signing values through `-Pmarkleaf.requireReleaseSigning=true`.
- GitHub Actions verifies the signed APK certificate digest before creating a GitHub Release.
- Replacing the production keystore is not allowed for normal releases because Android users would hit update conflicts.

### D022 - External Markdown Links Are Display-Only In MVP

Preview can recognize external Markdown links, but it must not automatically open web URLs in the MVP.

Implications:

- `[[Note Title]]` and `[label](Note Title)` are treated as local note navigation through the existing search flow.
- `http://` and `https://` targets are visually marked as links but do not launch a browser.
- Adding browser launching or remote content behavior requires a separate network/privacy review.

### D020 - Bear-Class Experience Without Brand Copying

Markleaf can intentionally pursue feature-level parity with high-quality Markdown note apps when the feature is a common product expectation.

Implications:

- Markdown editing, tags, wiki links, backlinks, search, export, backup, and polished phone/tablet flows are valid product goals.
- Bear's name, icon, brand identity, color system, exact layout, marketing copy, and distinctive visual expression must not be copied.
- The product bar is "Bear-class Android local Markdown experience," while the implementation and visual identity remain independent.
- MVP privacy constraints remain active: no INTERNET permission, no API, no login, no analytics, no ads, no proprietary crash reporting.

### D021 - First-Run Starter Notes

New empty installs should start with local starter notes instead of a blank note list.

Implications:

- Starter notes demonstrate Markdown, tags, wiki links, backup/export, and local-first privacy.
- Starter notes are seeded only when the local database is empty and the starter-notes flag has not been set.
- If a user deletes starter notes, app restart must not recreate them.
- Starter notes are regular local notes and can be edited, exported, backed up, or deleted by the user.

### D001 - Repository

Final repository:

```text
https://github.com/jeiel85/markleaf-android.git
```

### D002 - Application ID

Final Android application ID:

```text
com.markleaf.notes
```

Reason:

- `io.github.*`는 샘플 프로젝트처럼 보일 수 있다.
- `dev.*`는 개발용 빌드처럼 보일 수 있다.
- `com.markleaf.notes`는 운영 배포 앱에 적합하고 앱의 성격을 명확히 보여준다.

### D003 - Distribution Direction

Markleaf는 향후 F-Droid 배포가 가능할 정도의 오픈소스 친화성을 유지한다.

Implications:

- 공개 소스만으로 빌드 가능해야 한다.
- closed SDK를 피한다.
- private token이나 secret file 없이 빌드 가능해야 한다.
- 의존성 라이선스를 명확히 관리한다.

### D004 - MVP No-API Policy

MVP에서는 API 연동을 하지 않는다.

금지:

- 로그인
- 계정 시스템
- 클라우드 동기화
- 분석
- 광고
- 추적
- Firebase
- remote config
- proprietary crash reporting SDK
- backend API client
- `android.permission.INTERNET`

### D005 - Product Focus

Markleaf는 기능 많은 생산성 도구가 아니라 빠르고 예쁜 Markdown 메모 앱이다.

Priority:

1. 속도
2. 안정성
3. 디자인
4. 로컬 저장
5. 데이터 소유권
6. 태그 기반 정리

### D006 - Release Signing Secrets

릴리즈 키스토어와 서명 비밀번호는 저장소에 커밋하지 않는다.

Implications:

- 로컬 서명은 `release-signing.properties` 또는 환경변수로만 활성화한다.
- GitHub Actions는 `MARKLEAF_RELEASE_KEYSTORE_BASE64` 시크릿을 복원해 태그 릴리즈에서만 signed APK를 생성한다.
- 일반 PR/main 빌드는 debug 빌드와 테스트만 수행해 공개 소스 빌드 가능성을 유지한다.

### D072 - The Release Is Built Entirely By CI, And Carries The Mapping Again

Play 업로드가 보류된 동안 릴리스 경로에서 로컬 단계를 없앤다. 태그 런이 서명 APK와
R8 mapping을 만들어 **둘 다** GitHub Release에 붙이고, AAB는 만들지 않는다. 태그를
밀기 전에 사람이 할 일은 없다.

Why:
- **D064가 이 재검토를 명시적으로 요구했다.** "If the local export is ever dropped,
  this entry has to be revisited before it is." D064가 mapping을 Release 자산에서
  뺀 근거는 "영구 사본이 이미 있다"(`D:\Build`)였고, 그 export를 릴리스 경로에서
  빼면 근거가 사라진다. 남는 것은 30일 아티팩트뿐이고, 그건 영구 사본이 아니다.
  결정을 그대로 두고 전제만 무너뜨리는 것이 최악이므로 되돌린다.
- **AAB는 소비자가 하나뿐인데 그 하나가 멈춰 있다.** Play Console 전용이고 Play
  업데이트는 보류 중이다(README 8개 언어). `.aab`는 사이드로드가 불가능해 Release
  자산도 아니었다(D062). 태그마다 몇 분과 산출물 하나를 아무도 쓰지 않는 데 쓴다.
- **사람이 기억해야만 도는 단계는 실제로 잊힌다.** `D:\Build`는 CI가 볼 수 없는
  로컬 경로라 건너뛰어도 아무것도 빨개지지 않았고, v2.27.2부터 v2.29.0까지 여섯
  릴리스가 AAB·mapping 없이 지나갔다(#247). `verify-release-export.ps1`은 그 뒤에
  추가된 보정이지만, 그것 역시 사람이 실행해야 돈다. 산출물을 태그 런으로 옮기면
  이 실패 양식 자체가 사라진다.
- mapping이 Release에 다시 붙는 대가는 D064가 적은 그대로다: 41 MB 파일이 2.7 MB
  APK 옆에 놓인다. 다운로드 0회라는 관찰도 유효하다. 다만 그건 **필요할 때 없는 것**
  보다 나은 문제이고, 사이드로드 크래시 역난독화는 이 파일이 유일한 수단이다.

Implications:

- `gh release create`는 `markleaf-vX.Y.Z.apk`와 `markleaf-vX.Y.Z.mapping.txt` 둘을
  붙인다. 목록의 세 복사본(워크플로 인자, 스테이징 스텝, 문서 마커 3곳)은
  `scripts/verify-release-assets.ps1`이 계속 대조하므로 함께 고쳐야 한다.
- AAB 3개 스텝(빌드·검증·아티팩트)은 저장소 변수 `MARKLEAF_PLAY_AAB` 뒤로 들어간다.
  변수는 미설정이라 전부 skip 된다. **삭제가 아니라 게이트인 이유**는 #211/#212
  선례(D067이 인용)다 — 지워진 메커니즘은 그것이 있었는지 모르는 사람이 되살릴 수
  없고, Play는 포기가 아니라 보류다. 재개 시 변수를 `true`로 두면 그대로 돌아온다.
- `:app:exportReleaseToBuildDrive`와 `scripts/verify-release-export.ps1`은 지우지
  않는다. 같은 이유로 남겨 두되 `AGENTS.md`의 릴리스 절차에서는 빠진다. 되살릴 때는
  `MARKLEAF_PLAY_AAB`와 함께 켠다.
- **D066을 다시 건드리지는 않는다.** GitLab은 여전히 아무것도 미러하지 않는다.
  이 결정은 "영구 사본이 어디인가"를 `D:\Build`에서 GitHub Release로 옮기는 것이지,
  미러를 되살리는 것이 아니다.
- `markleaf-release-mapping` 아티팩트(30일)는 남긴다. 이제 유일한 GitHub 사본이
  아니라 태그 런에서 바로 집기 위한 편의다.

### D071 - The Widgets Read The Colors Setting From A SharedPreferences Mirror

홈 화면 위젯은 Settings → Appearance → Colors 값을 DataStore가 아니라
`WidgetPaletteStore`(SharedPreferences)에서 읽는다. `MainActivity`가 설정이 바뀔
때마다 이 사본을 쓰고, 값이 실제로 바뀐 경우에만 두 위젯을 다시 그린다.

Why:
- 위젯은 리시버의 메인 스레드에서 그려진다. DataStore 읽기는 코루틴이고, 거기서
  블로킹하는 것은 `SingleNoteWidgetStore`가 SharedPreferences를 쓰는 이유와 같은
  이유로 받아들일 수 없다.
- 레이아웃 리소스로는 표현할 수 없다. `@color/widget_background`는 고정된
  `#FF4CAF50`이고, Material You 색은 런타임에만 존재하며 "사용자가 고른 팔레트"는
  device configuration이 아니라 설정값이다(#375).
- 미러가 낡을 수 있는 구간은 "설정 변경 ~ 그 직후의 쓰기" 하나뿐이고, 그 쓰기가
  곧 위젯 갱신을 발동하므로 실사용에서는 즉시 닫힌다.

Implications:

- 위젯이 쓰는 색은 앱의 dynamic scheme과 같은 역할(primary / onPrimary)에서
  가져온다. 배경만 고르면 대비를 보장할 수 없고, 레이아웃의
  `?android:attr/textColorPrimaryInverse`는 런처 테마 기준이라 배경색을 모른다.
- Markleaf Green은 override 없음(`null`)으로 표현한다. 레이아웃이 이미 그 색이며,
  코드에 다시 적으면 서로 어긋날 수 있는 사본이 하나 더 생긴다.
- API 31 미만에서는 `system_accent1_*`가 없으므로 override를 하지 않는다.
  `MarkleafTheme`가 같은 조건으로 green scheme에 fallback 하는 것과 맞춘다.

### D073 - The Sideload Update Channel Is A Flavor, Never The Store Build

앱 내 업데이트 확인·안내는 productFlavor `github`에만 들어간다. `store` 플레이버(F-Droid,
Play, 재현 빌드 대상)에는 `android.permission.INTERNET`도 업데이터 코드도 들어가지 않는다.
1차 범위는 확인 + 배너/모달 + 브라우저 위임이고, 앱 내 다운로드와 `PackageInstaller`는 그
다음이다. 설계는 `docs/UPDATE_STRATEGY_EVALUATION.md`에 있고 구현은 Phase 34로 보류한다.

Why:
- **"INTERNET 권한 없음"은 문서 한 줄이 아니라 세 곳에 있는 제품 약속이다.** README 8개
  언어, `docs/privacy.*.html` 8개, 그리고 앱이 첫 실행에 심는 `starter_notes.md` 8개
  로케일이 같은 문장을 말한다. 단일 빌드에 권한을 넣으면 이 전부가 한꺼번에 거짓이 된다.
  플레이버 분리는 편의가 아니라 그 약속을 지키는 최소 조건이다.
- **F-Droid 재현 빌드가 설계를 결정했다.** `Binaries:` + `AllowedAPKSigningKeys` 구성에서
  F-Droid가 사용자에게 주는 파일은 우리가 Release에 올린 그 APK 자체이고, 소스 재빌드와
  일치하지 않으면 그 버전은 발행되지 않는다. 즉 두 채널이 같은 파일 하나를 공유하므로
  "GitHub APK에만 업데이터"는 자산 이름을 나누지 않는 한 성립하지 않는다. 이걸 모른 채
  플레이버만 추가하면 F-Droid 업데이트가 조용히 멈춘다.
- **Play는 포기가 아니라 보류다(D072).** Play 정책은 "may not modify, replace, or update
  itself using any method other than Google Play's update mechanism"이라고 적는다. 업로드가
  재개되는 시점에 위반 상태인 산출물을 만들어 두지 않는다.
- **F-Droid 포함 정책은 옵트인이면 허용한다** — 금지가 아니라 조건이다. 그래도 F-Droid
  배포본에 넣지 않는 쪽을 택한 이유는 정책이 아니라 위 첫 번째 근거다.
- Play Core In-App Updates(`AppUpdateManager`)는 후보가 아니다. 비공개 SDK 금지 규칙에
  걸리고, Play 경로 자체가 멈춰 있어 얻을 것이 없다.

Implications:

- **fdroiddata 레시피 MR이 선행 조건이다.** F-Droid 문서는 `gradle:`의 `yes`가 "모든
  플레이버를 각각 빌드한다"고 적는다 — 조용히 실패하는 것이 아니라 `INTERNET`을 선언하는
  `github`까지 빌드하라는 뜻이 된다. 해당 버전 항목이 `gradle: - store`가 되어야 한다.
  **정정(2026-09-13): 이 MR을 태그보다 먼저 머지시킬 수는 없다.** Builds 항목이
  `commit: vX.Y.Z`를 요구하고 `check apk`가 Release 자산을 내려받으므로 태그 전에는 MR의
  CI가 돌지 않는다. 릴리스와 MR을 한 작업으로 묶고, 머지 전까지 F-Droid가 새 버전을 발행하지
  않는 지연을 감수한다 — 재현 빌드에서 불일치의 결과는 미발행이지 사이드로드 빌드의 배포가
  아니다. 절차와 MR 초안은 `docs/FDROID_SUBMISSION.md`의 "Phase 34" 절. 이 저장소의 `metadata/com.markleaf.notes.yml`은
  v2.23.0에서 멈춘 참고 사본이라 여기만 고쳐도 효과가 없다.
- Release 자산은 `markleaf-vX.Y.Z.apk`(store, F-Droid 검증 대상)와
  `markleaf-vX.Y.Z-sideload.apk`(github)로 나뉜다. 자산 목록 세 곳의 복사본은
  `scripts/verify-release-assets.ps1`이 계속 대조하므로 함께 고친다(D072).
- 업데이터 본체는 `main`이 아니라 `app/src/github/`에 둔다. `main`에 두고 플래그로 끄면
  R8이 지워도 소스 감사에서는 보이고, F-Droid 리뷰어와 privacy 문서를 읽는 사람이 확인하는
  것은 소스다.
- 변형이 생기면 Gradle 작업 이름과 출력 경로가 바뀐다. 변형 없는 이름(`app-release.apk`,
  `assembleDebug`, `verifyRoborazziDebug`, `lintRelease` 등)은 2026-09-13 기준 18개 파일
  167줄이 참조한다. **추측으로 일괄 치환하지 않고** 플레이버 추가 후 `./gradlew tasks`로
  실제 생성되는 이름을 확인해서 고친다.
- 업데이트 정보는 `api.github.com`이 아니라 GitHub Pages의 정적 JSON에서 읽는다. 비인증
  REST 요청 한도는 시간당 60건이고 그 한도는 앱이 아니라 **IP에** 붙으므로, 통신사 NAT 뒤에서는
  남이 소모한 한도에 우리 확인이 막힌다.
- 새 버전 판정은 `BuildConfig.VERSION_CODE` 정수 비교다. `versionName` 문자열 비교는
  `2.9.0` > `2.10.0`을 만든다.
- 토글은 기본 OFF이고, 켤 때 F-Droid의 검사를 우회하는 경로라는 점을 같은 화면에서 설명한다.
  알림 채널은 쓰지 않는다 — `POST_NOTIFICATIONS`를 추가할 이유가 없다.
- **`docs/AGENT_SPEC.md`가 관문이다.** `AGENTS.md`가 그 문서를 source of truth로 지정하고,
  §15.6은 "INTERNET 권한 영구 금지", §15.1은 "우리 백엔드 0, INTERNET 권한 0"이라고 적는다.
  게다가 `AGENTS.md` Stop Conditions는 "네트워크 권한을 요구하는 task"와 "AGENT_SPEC과
  충돌하는 task" 둘 다에서 중단 후 보고를 요구한다. 이 결정이 확정됐다는 사실만으로는
  Phase 34가 시작되지 않는다 — §15.1·§15.6을 "스토어 배포 산출물에 영구 금지 /
  사이드로드 플레이버는 명시적 예외"로 개정하고 그 개정이 사람에게 명시적으로 승인되어야
  한다. 이 결정은 그 승인을 대신하지 않는다.
  **2026-09-13에 승인되어 관문이 열렸다.** §15.1의 한 줄을 "백엔드 0·데이터 전송 0(모든 빌드)"과
  "INTERNET 권한 0(스토어 배포 산출물)"으로 분리하고, §15.6 표를 같은 기준으로 고치고,
  §15.9를 신설해 예외 범위를 못박았다(산출물 분리 / 나가는 데이터 0 / 기본 꺼짐 /
  재현 빌드·Play 정책 보호 / 확장 금지). MVP era 문장인 §6.3과 §8에는 오독 방지 포인터만
  달았다. **남은 선행 조건은 fdroiddata 레시피 MR(P0)이다.**
- **`AGENTS.md`의 INTERNET 금지 규칙은 코드보다 먼저 개정한다.** 규칙과 코드가 어긋난 상태로
  커밋이 들어가면 다음 루프가 어느 쪽을 믿어야 할지 알 수 없다. `NOCLOUD_CERTIFICATION.md`와
  `NETWORK_FEATURE_NECESSITY_EVALUATION.md`(재검토 조건 4번이 바로 이 경로다)도 같은 커밋에서
  갱신한다.
- 플레이버 도입 비용이 실제로 커지면 Gradle 속성 게이트로 후퇴할 수 있다. 그쪽은 fdroiddata
  무수정에 작업 이름도 그대로지만 같은 변형 이름이 내용이 다른 두 결과물을 만든다.
  `docs/UPDATE_STRATEGY_EVALUATION.md`의 "더 싼 대안"에 남겨 두었다.

### D074 - The Sideload Split Is A Gradle Property, Not A Product Flavour

D073의 채널 분리 **수단**을 productFlavor에서 Gradle 속성 게이트로 바꾼다. 분리가 보장하는
내용(스토어 산출물에 INTERNET 권한도 업데이터 코드도 없음)은 D073 그대로이고, 그것을 만드는
방법만 바뀐다.

```kotlin
val sideloadUpdater = providers.gradleProperty("markleaf.updater")
    .map(String::toBoolean).orElse(false).get()

if (sideloadUpdater) {
    sourceSets.getByName("main").manifest.srcFile("src/main/AndroidManifest-sideload.xml")
    sourceSets.getByName("main").java.srcDir("src/sideload/java")
}
```

Why:
- **fdroiddata 조율이 통째로 사라진다.** 플레이버를 쓰면 F-Droid 문서대로 `gradle:`의 `yes`가
  "모든 플레이버를 각각 빌드"하므로 레시피를 `gradle: - store`로 고치는 MR이 P0가 된다.
  게다가 그 MR은 태그보다 먼저 머지될 수 없다 — Builds 항목이 `commit: vX.Y.Z`를 요구하고
  `check apk`가 Release 자산을 내려받기 때문이다. 즉 릴리스마다 업스트림 조율과 미발행
  지연이 붙는다. 속성 게이트는 F-Droid가 속성 없이 빌드하므로 `gradle: - yes`가 계속 맞고,
  업스트림을 한 줄도 건드리지 않는다.
- **작업 이름 167줄이 움직이지 않는다.** 플레이버는 `assembleRelease` 같은 이름을 변형 한정
  이름으로 바꾸고, 이 저장소는 변형 없는 이름을 18개 파일 167줄에서 참조한다(2026-09-13 기준).
  속성 게이트는 변형을 만들지 않는다.
- **실제로 되는지 확인하고 채택했다.** `:app:processDebugMainManifest`를 두 번 돌려 병합된
  매니페스트를 대조했다 — 속성 없이 `INTERNET` 0건, `-Pmarkleaf.updater=true`로 1건
  (출처 `AndroidManifest-sideload.xml`). 비표준 기법이라 문서로만 정하지 않았다.
- 플레이버가 나은 점은 AGP 표준 기법이라는 것 하나뿐이고, 위 두 비용보다 크지 않다고 봤다.

Implications:

- **매니페스트 사본 두 개가 이 방식의 유일한 실패 양식이다.** `srcFile`은 소스 세트당
  매니페스트 하나를 교체하므로 전체 사본이 필요하고, 사본이 조용히 낡으면 사이드로드 빌드가
  본 빌드와 다른 매니페스트로 나간다. **두 파일이 `INTERNET` 한 줄만 다르다는 것을 검사로
  고정한 뒤에** 기능 코드를 올린다 — `ResourceParityTest`·`verify-locales.ps1`이 같은 종류의
  표류를 막는 방식과 형식을 맞춘다.
- **릴리스 워크플로는 store를 먼저 빌드해 옮긴 뒤 사이드로드를 빌드해야 한다.** 플레이버와
  달리 두 빌드가 같은 `app/build/outputs/apk/release/app-release.apk`에 쓰므로 나중 것이
  먼저 것을 덮는다. 순서를 뒤집으면 F-Droid가 검증할 자산이 사이드로드 빌드가 된다.
- 업데이터 구현은 `app/src/sideload/java/`에만 둔다. `main`에 두고 런타임 플래그로 끄면 R8이
  지워도 소스 감사에서는 보인다 — 리뷰어와 privacy 문서 독자가 확인하는 것은 소스다.
- **그래서 소스 디렉터리 게이트는 추가가 아니라 배타다.** 설정 화면은 `main`에 있고 `main`은
  게이트 뒤의 클래스를 참조할 수 없으므로, 같은 FQN의 `UpdateSurface`를 양쪽이 제공한다 —
  `src/storeStub/java`는 아무것도 그리지 않는 빈 함수, `src/sideload/java`는 실제 구현.
  스토어 빌드가 얻는 것은 그 빈 함수뿐이고, 업데이터 코드도 INTERNET 권한도 들어가지 않는다.
  스텁은 업데이터가 아니라 이음매이므로 §15.9가 말하는 "게이트 뒤의 소스"에 어긋나지 않는다.
- 사용자에게 보이는 문자열은 게이트가 아니라 `main`의 `res`에 둔다. 스토어 빌드가 쓰이지 않는
  문자열 두 개를 지니게 되지만, 그 대가로 `ResourceParityTest`와 `UntranslatedStringTest`라는
  기존 번역 게이트가 그대로 적용된다. 권한도 코드도 아닌 문자열이므로 §15.9의 관심사가 아니다.
- `sourceSets.main.java.srcDir` 게이트가 컴파일까지 되는지는 아직 확인하지 않았다. 매니페스트
  쪽만 실측했으므로, 구현의 첫 항목은 이 확인이다.
- D073은 **폐기되지 않는다.** 왜 분리가 필요한지(제품 약속 세 곳, Play 정책, F-Droid 재현
  빌드)와 AGENT_SPEC 관문은 그대로 유효하다. 이 결정은 그 중 수단 한 가지만 대체한다.

> **갱신(2026-09-14, C단계 구현·D076).** `sourceSets.main.java.srcDir` 게이트는 컴파일까지
> 정상 동작함을 CI가 확인했다(위 "아직 확인하지 않았다" 항목 해소). 매니페스트 사본의 차이도
> 이제 `INTERNET` 한 줄이 아니다 — `REQUEST_INSTALL_PACKAGES` 권한과 `UpdateInstallReceiver`
> 선언이 더해졌다. `SideloadManifestParityTest`는 "한 줄만 다르다"는 단언에서 "알려진 블록만
> 빼면 완전히 같다"는 단언으로 일반화됐고, 원칙(차이를 검사로 고정한다)은 그대로다.

### D075 - The Update Manifest Ships As A Release Asset, Not On GitHub Pages

사이드로드 업데이트 확인이 읽는 JSON은 `docs/update.json`(GitHub Pages)이 아니라 태그 런이
GitHub Release에 붙이는 `update.json` 자산이다. 앱이 읽는 주소는 버전이 올라가도 바뀌지 않는
`https://github.com/jeiel85/markleaf-android/releases/latest/download/update.json` 하나다.

`docs/UPDATE_STRATEGY_EVALUATION.md`가 적었던 Pages 경로를 **대체한다.** 그 설계가 틀렸다기보다
성립 조건을 하나 빠뜨렸다.

Why:
- **`main`이 보호 브랜치라 태그 런이 `docs/`에 커밋을 밀 수 없다.** Pages는 `main`의 `docs/`를
  서빙하므로(`docs/privacy.html` → `jeiel85.github.io/markleaf-android/privacy.html`),
  Pages 경로는 릴리스마다 워크플로가 `main`에 커밋을 하나 얹어야 성립한다. 이 저장소는
  모든 변경이 PR 머지로 들어오고(`AGENTS.md`), 2026-09-14 기준 `main`은 protected 다
  (GitHub API 확인). 남는 선택은 릴리스마다 사람이 PR 하나를 머지하는 것인데, 그것은
  **D072가 없애려던 바로 그 실패 양식**이다 — "사람이 기억해야만 도는 단계는 실제로 잊힌다"
  (v2.27.2~v2.29.0 여섯 릴리스, #247). 그동안 사이드로드 사용자는 새 버전을 보지 못한다.
- **한 번의 `gh release create`로 원자적으로 끝난다.** APK·매핑·manifest가 같은 명령으로
  올라가므로 "자산은 있는데 manifest가 아직 안 갔다" 또는 그 반대인 창이 없다. Pages 경로는
  두 시스템의 발행 시점이 다르므로 그 창이 항상 존재한다.
- **`api.github.com`을 쓰지 않는다는 원래 근거는 그대로다.** 비인증 REST 한도 60건/시간은
  `api.github.com` 요청에 대한 것이고 그 한도가 IP에 붙는다는 것이 Pages를 고른 이유였는데,
  `releases/latest/download/`는 REST API 경로가 아니라 브라우저가 쓰는 것과 같은 다운로드
  경로다. 정적 JSON이고 스키마를 우리가 통제한다는 점도 같다.
- **동작을 실측했다(2026-09-14).** `releases/latest/download/markleaf-v2.41.0.apk`가 302로
  `releases/download/v2.41.0/...`을 가리키고, 리다이렉트 2회 뒤 200/206으로 끝난다. 전 구간
  https 이므로 `HttpURLConnection`의 기본 리다이렉트 추적이 그대로 동작한다.

Implications:

- 자산이 2개에서 **5개**가 된다: store APK, store mapping, 사이드로드 APK, 사이드로드 mapping,
  `update.json`. 목록의 세 복사본(`gh release create` 인자, `Prepare release asset`의 `cp`
  대상, 문서 마커 3곳)은 `scripts/verify-release-assets.ps1`이 계속 대조한다(D062·D064·D072).
- **사이드로드 mapping을 붙이는 것은 D072 자신의 근거를 따른 것이다.** D072는 mapping을 자산으로
  되돌리며 "사이드로드 크래시 역난독화는 이 파일이 유일한 수단"이라고 적었다. 채널이 갈라진
  뒤로 store mapping은 사이드로드 사용자가 실행하는 코드를 역난독화하지 못한다 — 틀린 심볼을
  조용히 내놓는다. 대가는 태그마다 ~47 MB 파일이 하나 더 붙는 것이다(v2.41.0 기준 mapping
  46.7 MB, APK 3.06 MB).
- `update.json`의 값은 **전부 방금 만든 산출물에서 뽑는다.** 버전은 APK의 `aapt2 dump badging`,
  크기와 SHA-256은 실제로 붙일 파일. 같은 값을 빌드 스크립트나 태그 이름에서 다시 적으면 그
  사본이 언젠가 어긋나고, 어긋난 manifest는 "업데이트가 있다는데 설치가 안 된다"로 나타난다.
  태그와 APK의 `versionName`이 다르면 워크플로가 발행 전에 멈춘다.
- 게이트가 실제로 갈라졌는지는 **나가는 파일에서** 확인한다. `aapt2 dump permissions`로 store
  APK에 `INTERNET` 0건, 사이드로드 APK에 1건. 빌드 스크립트를 읽는 것은 의도의 확인이고,
  여기서 필요한 것은 사실의 확인이다.
- 두 APK는 **같은 인증서**여야 하며 워크플로가 대조한다. 다르면 사이드로드 APK는 기존 설치를
  업데이트하지 못한다 — 업데이트를 위해 만든 산출물이 업데이트를 막는 결과가 된다.
- F-Droid는 영향을 받지 않는다. `metadata/com.markleaf.notes.yml`의 `Binaries:`가
  `markleaf-v%v.apk`라는 **정확한 이름**을 가리키므로 새 자산 4개는 그 대조 대상이 아니고,
  `gradle: - yes`도 그대로다(D074).
- `docs/update.json`은 만들지 않는다. 만들어 두면 Pages에 낡은 사본이 남아, 앱이 읽지 않는
  파일이 릴리스마다 조용히 뒤처진다.

### D076 - The Sideload Update Downloads And Installs Itself, Verified By Hash Before The OS Signature Check

Phase 34의 C단계. B단계(확인 → 배너·모달 → 브라우저 위임)에 이어, 사용자가 모달에서
"다운로드 및 설치"를 탭하면 앱이 직접 APK를 받아 SHA-256을 대조하고 `PackageInstaller`
세션에 넘긴다. 그 뒤 나오는 설치 확인 팝업은 Android 자체 화면이다 — 애초 요청("다운로드에서
실행까지 해주면 안드로이드 자체에서 팝업으로 업데이트 여부를 선택")이 요구한 지점이 정확히
여기다.

이 절이 여는 새 권한은 `android.permission.REQUEST_INSTALL_PACKAGES` 하나이고, 사이드로드
빌드에만 있다. §15.9의 "확장 금지" 문단은 처음부터 "사이드로드 빌드의 APK 다운로드·설치
위임까지" 허용한다고 적어 두었으므로, 새 AGENT_SPEC 승인 관문은 필요 없었다.

Why:
- **`PackageInstaller` 세션, `ACTION_INSTALL_PACKAGE`가 아니다.** 후자는 API 29에서
  deprecated고, 전자는 `STATUS_PENDING_USER_ACTION` 콜백으로 "지금 시스템 팝업을 띄워도
  좋다"는 신호를 명시적으로 준다. 그 콜백을 받는 `UpdateInstallReceiver`는 intent-filter가
  없다 — `UpdateInstaller`가 이 컴포넌트를 명시적 `Intent`로만 가리키므로 시스템 액션
  문자열로 불릴 일이 없어서다.
- **서명 사전 검증은 하지 않는다.** 다른 키로 서명된 APK는 결국 OS가
  `INSTALL_FAILED_UPDATE_INCOMPATIBLE`로 거부한다(`docs/RELEASE.md`의 동일 인증서 설명).
  `getPackageArchiveInfo`로 `signingInfo`를 미리 읽는 것도 가능하지만, 그 동작이
  API 26~35에서 어떻게 채워지는지 이 환경(Android SDK 없음)에서 확인할 방법이 없었다.
  잘못 구현한 사전 검증이 정상적인 키 교체 업데이트까지 막는 쪽이, 실패 지점이 조금
  늦어지는 것보다 나쁘다고 봤다. SHA-256 대조를 1차 방어로 둔다.
- **다운로드는 앱 캐시로 받는다.** 외부 저장소 권한을 요구할 이유가 없다. 하위 디렉터리를
  두지 않고 그냥 캐시 파일로 다루는 이유는, Android의 "캐시 지우기"가 이 파일만 특별
  취급할 이유가 없어서다.
- **재시도 상한은 3회, 새로고침마다 처음부터 다시 받는다(이어받기 없음).** APK가 몇 MB뿐이라
  이어받기의 복잡도(범위 요청, 부분 파일 검증)를 들일 값어치가 없었다. 실패가 3회를 넘기면
  사용자에게 보여주고, "다시 시도"와 "브라우저에서 열기"(B단계와 같은 경로) 중 고르게 한다.
- **진행률은 부정형 스피너로만 보여준다.** 퍼센트 숫자를 넣는 안도 검토했지만, 이 BOM의
  Material3가 `LinearProgressIndicator`의 어느 오버로드(구식 `Float` 파라미터 vs 최신
  람다 파라미터)를 제공하는지 이 환경에서 확인할 수 없었다. 이미 이 코드베이스에서 쓰이는
  것으로 확인된(`FileViewerScreen.kt`) `CircularProgressIndicator()`만 써서 컴파일
  실패 위험을 없앴다 — 의도적으로 낮춘 범위다.

Implications:

- **매니페스트 사본의 차이가 한 줄에서 두 블록으로 늘었다.** `REQUEST_INSTALL_PACKAGES`
  권한 한 줄과 `UpdateInstallReceiver` 선언(주석 포함 7줄)이다. `SideloadManifestParityTest`를
  "본 매니페스트 + INTERNET 한 줄"이라는 단언에서 "알려진 블록만 빼면 본 매니페스트와 완전히
  같다"는 단언으로 일반화했다 — 블록이 없거나 두 번 나오면 실패하므로 빠뜨림과 중복 모두 여전히
  잡는다.
- **사이드로드 빌드의 네트워크 동작이 하나에서 둘로 늘었다.** 하루 1회 자동 GET(매니페스트
  확인)과, 사용자가 설치를 탭했을 때만 도는 GET(업데이트 파일 자체). "정적 JSON 하나를 GET
  한다"고 적었던 문서들이 전부 이 사실을 반영하도록 고쳤다 — `AGENT_SPEC.md` §15.9,
  `docs/SECURITY.md`, `docs/PRIVACY.md`, `docs/privacy.*.html` 8개, `README*.md` 8개,
  `docs/NOCLOUD_CERTIFICATION.md`, `UpdateChecker.kt`의 KDoc. 노트 데이터가 나가지 않는다는
  원칙은 두 GET 모두에서 예외 없이 유지된다 — 바뀐 것은 "무엇을 받는가"이지 "무엇을 보내는가"가
  아니다.
- **B단계가 실사용 검증을 거치기 전에 같은 PR에서 이어 구현했다.** `docs/UPDATE_STRATEGY_EVALUATION.md`의
  원래 계획은 "C단계는 B가 안정된 뒤 같은 게이트 안에서 확장한다"였다. 이 PR은 아직 머지되지
  않았고, 사용자가 8번에 이어 C단계 착수를 직접 지시해 그 순서를 건너뛰었다. §15.9의 승인
  범위 안에서 진행했지만, "실사용 후 확장"이라는 원래 신중책은 지켜지지 않았다는 사실을
  남겨 둔다.
- **이 세션의 컨테이너에는 Android SDK가 없어 `PackageInstaller` 세션·커밋·`PendingIntent`
  콜백 시퀀스, `Intent.getParcelableExtra`의 API 33 분기, Compose 컴파일 자체를 실행해
  확인할 방법이 없었다.** 공개 문서와 이 생태계에서 통용되는 예제 패턴을 따랐지만, 첫 실제
  검증은 CI와 실기기다.
- 새 순수 로직(`Sha256`)은 단위 테스트가 있다(`Sha256Test`, JDK `MessageDigest`만 써서
  Robolectric 불필요). `UpdateDownloader`·`UpdateInstaller`·`UpdateInstallReceiver`는
  `UpdateChecker`와 같은 이유로 단위 테스트가 없다 — Android 프레임워크·네트워크 I/O를
  이 환경에서 흉내 내 검증할 방법이 마땅치 않다.

> **갱신(2026-09-14, 머지 전 리뷰).** CI가 잡을 수 없는 종류의 버그를 코드 리뷰로 발견해
> 머지 전에 고쳤다. `UpdateDialog`의 `LaunchedEffect(downloadEpoch)`는
> `UpdateDownloader.download()`/`UpdateInstaller.install()`이라는 취소 체크포인트 없는
> 순수 블로킹 함수를 `withContext(Dispatchers.IO)` 안에서 부른다 — 코루틴 취소는 협조적이라,
> Downloading 상태에서 "닫기"를 눌러 다이얼로그가 컴포지션을 벗어나도 이미 시작한 네트워크
> 읽기나 `session.commit()`은 실제로 멈추지 않고 끝까지 실행됐다. 원래 주석은 "닫기 = 취소"라고
> 적었지만 사실이 아니었다. 더 나쁜 파생: 그 상태로 사용자가 배너를 다시 눌러 재시도하면,
> 같은 캐시 파일 경로(`cacheDir/updates/update.apk`)를 겨냥한 두 번째 흐름이 동시에 돌면서
> 첫 흐름의 SHA-256 검증과 `UpdateInstaller.install()`의 파일 읽기 사이에 내용이 바뀌는
> TOCTOU 경합이 이론상 가능했다 — 이 절 자신이 "1차 방어"라고 부르는 바로 그 검증을 흔드는
> 결함이었다.
>
> 고친 방식은 재시도가 아니라 **재진입 자체를 없애는 것**이다: `Downloading` 상태에서는
> `AlertDialog`의 `DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)`로
> 뒤로가기·바깥 탭을 막고, `dismissButton`도 그 상태에서는 그리지 않는다 — 닫을 방법이 하나도
> 남지 않으므로 "닫았는데 팝업이 뜬다"는 혼란도, 두 흐름이 겹칠 창도 원천적으로 없다. 그 위에
> `UpdateSurface` 객체 수준의 `AtomicBoolean` 재진입 가드(`downloadInProgress`)를 두 번째
> 방어선으로 얹었다 — 위 UI 차단에만 기대지 않는다. `PackageInstaller`/`UpdateDownloader` 쪽을
> "진짜로 취소 가능하게" 만드는 방법(주기적 `ensureActive()` 체크, 취소 시 `connection.disconnect()`
> 호출)도 검토했지만, 블로킹 I/O 구조 자체를 바꾸는 더 큰 수술이라 이 환경(Android SDK 없음)에서
> 컴파일 확인 없이 손대기엔 위험이 크다고 판단해 최소 변경을 골랐다.

---

### D077 - The Note → Editor Transition Is One Container Motion, Only When There Is A Tapped Source

폰에서 노트를 열 때 카드가 에디터로 펼쳐지는 전환(`sharedBounds`, HISTORY.md 2026-06-25 항목, #145)이
이미 있었지만, 같은 이동에 NavHost의 가로 슬라이드+페이드가 **함께** 돌았고, 컨테이너는 각진 사각형에
투명했다. 사용자 요청("iOS처럼 부드럽게 펼쳐지는 느낌")에 따라 이 전환을 한 동작으로 다듬고, 출발점을
검색·보관함·새 노트 버튼으로 넓히고, 노트 카드에 눌림 반응을 더했다.

Why:
- **두 모션을 겹치지 않는다.** 컨테이너 전환이 도는 이동(`NoteOrigin`과 맞는 출발 화면 ↔ 그 노트의
  에디터)에서는 NavHost의 enter/exit/popEnter/popExit를 전부 `None`으로 둔다. 그 밖의 이동(설정, 태그,
  위키링크, 위젯·공유 인텐트)은 기존 슬라이드를 그대로 쓴다. 판정은 순수 함수 `isContainerHop`이고
  `NoteTransitionTest`가 고정한다. 라이브러리 문서(Navigation 페이지)는 NavHost 전환과 shared element의
  상호작용을 설명하지 않는다 — 겹치면 실제로 어떻게 보이는지는 확인하지 못했고, "겹치지 않게"가 안전한
  쪽이라는 판단이다.
- **출발점은 호스트가 기억한다.** 클릭 핸들러가 `navigate` 직전에 `NoteOrigin(noteId, source)`를
  기록한다. 경로 이름만 보면 "출발점이 화면에 없는" 이동(위젯이 여는 노트)에서도 슬라이드가 꺼져
  에디터가 아무 데서나 나타난다. 기록하지 않은 이동은 정확히 예전 동작으로 남는다. 액티비티가 재생성되면
  기록이 사라져 슬라이드로 돌아가는데, 예쁘지 않을 뿐 올바른 동작이라 저장하지 않았다.
- **키는 화면별이다.** 리스트·검색·보관함이 같은 노트를 그리고 NavHost가 나가는 화면과 들어오는
  화면을 함께 컴포즈하므로, `note-<id>` 하나를 공유하면 리스트에서 검색을 열 때 각 행이 검색 결과의
  같은 노트와 짝지어져 아무도 요청하지 않은 shared bounds가 돈다. FAB은 노트가 생기기 전에 그려지므로
  고정 키(`note-fab`)를 갖는다.
- **불투명 서피스 + 콘텐츠만 페이드.** 컨테이너 자체에는 enter/exit를 주지 않아 배경이 첫 프레임부터
  불투명하고, 에디터 콘텐츠만 90ms 뒤에 210ms 동안 나타난다(출발 콘텐츠는 90ms에 사라진다 — Material
  container transform의 fade-through 배분). 컨테이너 전체를 페이드하면 목록이 에디터를 비쳐 두 화면이
  겹쳐 보인다. 출발 콘텐츠는 `zIndexInOverlay = 1`로 에디터 위에 그려 교차 페이드가 된다.
- **출발점이 사라진 복귀는 에디터 전체 페이드로 떨어진다.** 훅은 출발점이 "탭됐다"는 것만 알고, 에디터를 닫을
  때 그 행이 아직 화면에 있는지는 모른다. 편집으로 노트가 검색 결과에서 빠지거나 긴 목록의 복원된
  뷰포트 밖으로 재정렬되면(최신순 정렬에서는 편집한 노트가 맨 위로 간다) 줄어들 곳이 없다. 그때 NavHost
  전환까지 꺼 두면 에디터가 콘텐츠만 잃고 목록이 툭 나타난다(Codex 리뷰가 지적, #484). 짝이 없으면
  (`isMatchFound == false`) 에디터 전체가 목록 위에서 200ms 페이드로 나가고(48ms 지연: 복귀 첫 프레임에는
  존재하는 출발 행도 아직 등록 전이다), 콘텐츠·색은 그대로 둔다. 같은 분기가 위키링크에서 원점 노트로
  돌아오는 경우도 처리한다 — 그때는 NavHost 슬라이드가 그대로 돌고 초록색 서피스나 지연 페이드가 얹히지
  않는다.
- **에디터 콘텐츠는 나갈 때 더 천천히 사라진다(180ms).** 닫을 때 컨테이너는 90ms 페이드가 끝난 시점에도
  거의 줄어들지 않아, 다음 ~80ms가 페이지 색 빈 화면이었다(렌더링한 프레임에서 확인). 180ms로 늘려 목록이
  드러나기 시작하는 시점까지 글자를 잇는다. 공백은 ~50ms로 줄었고 완전히 없애지는 못했다.
- **컨테이너는 출발점의 색으로 시작한다.** 출발 콘텐츠와 에디터는 너비 기준으로 스케일되므로 두
  종횡비는 양 끝에서만 일치한다. 그 사이에서 불투명 에디터 서피스는 그 위 카드와 다른 모양이 되어, 그리드
  타일이 줄어드는 프레임에 이색(二色) 조각이 옆 타일을 잠깐 덮었다(Robolectric 프레임으로 확인). 컨테이너
  색을 카드 색(타일: `surfaceVariant` 35% 위에 배경, FAB: `primaryContainer`, 행: 배경)에서 페이지
  색으로 `AnimatedVisibilityScope.transition`에 맞춰 바꾸면 하나의 카드가 페이지가 되는 모양이 된다. 색은
  `drawBehind`로 그려 프레임마다 에디터 래퍼를 리컴포즈하지 않는다.
- **코너는 경계에서 계산한다.** 공식 문서가 "shape 간 자동 애니메이션은 내장 지원이 없다"고 적었고,
  별도 애니메이션은 bounds spring과 박자를 맞춰야 한다. `OverlayClip`이 프레임마다 현재 bounds를
  받으므로, 코너 반경 = 카드 반경 × (1 − 창 대비 두 축 중 작은 점유율)로 상태 없이 구한다. 창이 가득 차면
  정확히 0이다.
- **눌림은 그리기 전용이다.** `graphicsLayer` 스케일은 hit region도 줄여, 카드를 누르고 있는 동안
  가장자리 띠가 반응하지 않는다. `PressScaleTest`가 눌림을 붙든 채 가장자리를 탭해 이를 재현했다 —
  `graphicsLayer` 변이는 `expected:<1> but was:<0>`로 실패하고 그리기 변환은 통과한다. 처음에는
  "눌리는 사이 영역 밖으로 밀려 클릭을 잃는다"고 적으려 했으나 그 시나리오(누른 뒤 스케일이 바뀌는
  경우)는 테스트 환경에서 재현되지 않아 적지 않았다. `drawWithContent` 변환은 레이아웃·hit test를
  건드리지 않고, 정지 상태(스케일 1)에서는 변환을 아예 그리지 않는다. 범위는 노트 행·타일·보관함 행으로
  한정했다(DESIGN.md §6).
- **에디터 로딩 경로는 건드리지 않았다.** `EditorScreen`은 전환이 시작된 뒤에 DataStore와 노트를
  읽는다(`isLoaded`). 본문이 늦게 보이는지는 측정하지 못했고, 그 경로는 빈 노트 정리·캐럿/미리보기
  복원(#195, #200, #214)이 `isLoaded`에 걸려 있어 측정 없이 옮기기엔 위험하다. 콘텐츠 페이드 지연
  (90ms)이 그 틈을 조금 가릴 뿐이다.

확인한 방법과 한계: 이 환경에는 실기기·에뮬레이터가 없어, Robolectric 네이티브 그래픽 모드로 전환을
16~400ms 프레임 단위로 렌더링해 확인했다(짝 맞음/어긋남, 열기/닫기, 목록·타일·FAB). 이는 배치와 타이밍의
증거이지 손끝 체감의 증거가 아니다.

Not verified (이 환경에는 실기기·에뮬레이터가 없다):
- 실제 프레임의 모양과 체감 속도. 스프링 강성(320)과 페이드 배분은 조정 가능한 상수(`NoteTransition`)로
  뽑아 두었다.
- predictive back 제스처 중 shared bounds가 손가락을 따라가는지. 공식 문서는 Navigation 2.8.0-alpha02
  이상과 매니페스트 플래그만 요구한다고 적을 뿐, 이 조합의 한계는 적지 않았다.
- Compose가 눌림 스프링에 시스템 애니메이션 배율을 적용한다는 점(알고 있는 동작이지만 확인하지 않았다).

---

## Resolved (Pending → Confirmed)

- **Hilt vs Koin vs manual DI**: 수동 의존성 주입 사용. 코드베이스 단순성 유지.
- **Minimum SDK**: API 26 (Android 8.0).
- **Markdown preview library**: commonmark-java 0.24.0 도입 완료 (v2.3.0). CommonMark 0.30 + GFM 확장.
- **SQLite FTS 도입 시점**: FTS4/FTS5 도입 완료 (v0.3.0, 검증은 Phase 8).
- **이미지 첨부 지원 여부**: Coil 기반 이미지 첨부 부활 (v2.5.0). SAF로 권한 없이 동작.
- **tablet two-pane layout 도입 시점**: 2-Pane 레이아웃 도입 완료 (v1.0.x).
- **Play Store / F-Droid flavor 분리**: 단일 flavor로 양쪽 대응. F-Droid 호환 의존성 정책 유지.

### D078 - The Notes Role Is Answered By The Whole App, So It Never Shows Over The Lock Screen

Markleaf declares `android.intent.action.CREATE_NOTE` on `MainActivity` so Android 14+ can
offer it as the device's Notes app (#481). The declaration opens a new empty note through the
same path as the widget's "+" (`requestsNewNote()`), and nothing else.

`MainActivity` never gets `android:showWhenLocked` or `android:turnScreenOn`. The Notes role's
documentation asks for them to make the app reachable from the lock screen, but this activity is
the whole app — notes list, search, every note — so showing it there shows all of it to whoever
is holding a locked phone. App lock and Locked notes do not change that: the notes list is
visible before either is asked. From a locked device Android asks to unlock first, and the
blank note is waiting after.

Why:
- **The asymmetry is the point.** Not opening over the lock screen costs one unlock. Opening over
  it costs the privacy of every note the phone holds, and this app's one promise is that notes
  stay where their owner put them.
- **Pinned, not remembered.** `NotesRoleIntentTest` reads both manifests and fails if either
  gives `MainActivity` the attributes, so a later "make the lock-screen shortcut work" change
  meets a red test that points here instead of a silent regression.

Implications:

- Lock-screen capture, if it is ever wanted, is a **separate activity** that can create one
  note and show nothing else. It needs its own decision: how it treats App lock, Locked notes,
  and a note that is left empty. It is not a flag on this one.
- Not verified end to end: choosing Markleaf as the Notes app in system settings. The
  `markleaf-phone-api36` emulator image reports `Role is unavailable: android.app.role.NOTES`
  and both physical devices were unreachable, so what was checked is that the system resolves
  the action to `MainActivity`, that the action opens a blank editor, and that a PIN-locked
  device keeps the keyguard up instead of showing the app.
- No permission, network access, or schema change. The sideload manifest copy carries the same
  filter (`SideloadManifestParityTest`).

### D080 - Recent Notes Join The Launcher Menu Only When Asked, And A Pinned Copy Loses Its Title With The Note

The launcher's long-press menu on Markleaf's icon always offers New Note and Search. The two
most recently edited notes join it only when *Recent notes in app shortcuts* (Settings →
Privacy) is on, which it is not by default. Everything is published from code
(`LauncherShortcuts`), never from a static `shortcuts.xml`.

Why:
- **A shortcut's label is the note's title, and the launcher is not Markleaf.** It is drawn on
  the home screen, seen by anyone who sees the unlocked phone, and some launchers index
  shortcuts into their own search. Nothing leaves the device, but the title leaves the app's
  own surfaces, where App lock and Locked notes apply. That is a choice for the user to make,
  so the default keeps today's behaviour (the plan's Q1; the issue routine's "option, existing
  behaviour as default").
- **A dragged-out copy outlives the menu.** A dynamic shortcut dropped on the home screen
  becomes a pinned one that `setDynamicShortcuts` no longer controls (review of #488). Each
  change re-checks pinned note shortcuts against the note: while it is locked, trashed or
  deleted the shortcut is relabelled *Unavailable* and then disabled, because a disabled
  shortcut is only greyed out and would otherwise keep showing the title. When the note comes
  back it is enabled again under its current title. Pinned shortcuts are reconciled before the
  dynamic set is republished, since the platform refuses a dynamic shortcut under a disabled id.
- **No static XML.** `shortcuts.xml` needs a literal `targetPackage`, and the debug build is
  `com.markleaf.notes.debug` (#319). The cost is that the menu exists only after the app has
  been opened once since install or update.

Implications:
- Updates run while `MainActivity` is started, from `observeNotes()` and the setting, debounced
  by a second. Every note change happens inside the app, so there is nothing to catch while it
  is stopped. Stopping cancels a pending debounced update, so `onStop` also starts one full pass
  in a scope that outlives the activity (`syncWhenLeaving`, review of #489): a note locked or
  trashed just before Home is off the launcher by the time the home screen shows.
- Robolectric's `ShortcutManager` keeps disabled pinned shortcuts in a separate map without
  flagging them, so the disable decision is tested as a pure function (`pinnedChanges`) and the
  platform behaviour on a device.
- No permission, network, schema or dependency change (`androidx.core` was already on the
  classpath).

### D081 - The Preview Never Drops What A Note Says; Quotes And Callouts Are Rows

Date: 2026-10-01. Plan: `docs/MARKDOWN_SYNTAX_PLAN.md` (M1). The maintainer took every
recommendation: no non-standard syntax (`==highlight==`, math, Mermaid), an image beside text splits
its paragraph, callout types stay as they are (GFM five, their aliases, and any other word shown
under its own label), math only gets this record corrected (D024).

Decision:
- A quote's children are rendered by the same block renderer as the document and stamped with
  `quoteDepth`; the renderer draws one bar per level down every such row. A callout is a header row
  plus its body as ordinary rows stamped with `callout`, and the renderer draws one box across them.
  Flattening children to text is what lost a fenced block (no text node), a list (`ab`) and every
  link inside a callout.
- An HTML block that is not `<details>` is shown as its text: tags removed, `<br>` and block-level
  closing tags as line breaks, a few entities decoded, `<img>` as an image row; comments, `<script>`
  and `<style>` stay hidden. HTML is not rendered. Inline `<br>` is a line break.
- A paragraph is split at each direct-child image (Markdown or `<img>`), so the image is drawn
  instead of leaving only its alt text. An image inside a link stays the link.
- PDF export parses front matter as front matter, as the preview does.

Implications:
- Rows nest without indenting inside a quote, so the depth ceiling counts containers (`nesting`)
  rather than list `depth`.
- `containerDepth` keeps a list inside a callout from indenting the box itself.
- The callout box spans several `LazyColumn` items; a long callout scrolls like any text.
- Callout parsing stays in the adapter rather than commonmark's `gfm-alerts` extension (0.28+): that
  extension needs every accepted type listed up front, and today any `[!word]` is a callout.
- Review of #491 added two rules: inside a callout every accent (headings, done tasks, links,
  inline code, footnote labels, summaries, a missing image's text) takes the box's content colour
  (`previewAccent`), and `---` that nothing closes is a thematic break, not front matter, in the
  preview and the PDF (`opensUnclosedFrontMatter`).

### D082 - commonmark-java 0.30 With GFM Autolink; Callout Heads Carry A Title

Date: 2026-10-01. Plan: `docs/MARKDOWN_SYNTAX_PLAN.md` (M2).

Decision:
- commonmark-java 0.24.0 → 0.30.0, adding `commonmark-ext-autolink` (pulls `org.nibor.autolink`
  0.11.0, MIT, ~20 KB, no further dependencies). Bare `https://…`, `www.…` and email addresses
  become links in the preview and the PDF, as on GitHub. Code spans and written links are untouched.
- `maxOpenBlockParsers` is set to `MAX_BLOCK_DEPTH * 2 + 16`, not left at 0.30's default 100: a list
  level opens two parsers, so the default flattened lists deeper than ~50 levels into text, below
  the preview's own visible cut at 64. The `StackOverflowError` catch stays.
- 0.30 aborts a table past a million cells with `IllegalArgumentException`. Only the parse call
  is guarded; the preview falls back to the note's lines and the PDF prints the text in `<pre>`.
- A callout head (`CalloutHead`, shared by preview and PDF) takes the rest of its line as the title,
  as Obsidian does, and drops a fold marker (`-`/`+`). Folding is not offered.
- The PDF prints a callout as a tinted box under its title (localized type label when untitled) and
  a wikilink as its label.
- Wikilinks become `WikilinkNode`s in a parser post-processor registered before autolink, so an
  address inside `[[…]]` stays part of the wikilink (self-review of #492).

Alternatives considered:
- `gfm-alerts` (0.28+) instead of `CalloutHead`: rejected in D081 — it needs the types listed.
- Keeping 0.24 and matching URLs with a regex: the autolink library already handles trailing
  punctuation, brackets and email rules that a regex would get wrong.

Implications:
- Java 11 bytecode as before (0.24 was already Java 11); minSdk 26 relies on D8 backports, as now.
- Existing notes can render differently: a bare URL becomes a link, and a table no longer needs a
  blank line above it (0.25, matching GitHub).

### D006 - Documentation Baseline Integration

템플릿 기반 운영 문서를 프로젝트 루트에 통합한다.

Implications:

- `CHANGELOG.md`를 사용자 영향 변경의 공식 요약 문서로 사용
- `HISTORY.md`를 작업/검증 이력 문서로 사용
- 기존 Markleaf 전용 정책(`AGENTS.md`, `docs/AGENT_SPEC.md`)을 우선 적용

### D007 - CI APK Verification Policy

CI 성공 판정에 APK 산출물 존재 및 다운로드 가능 여부를 포함한다.

Implications:

- `assembleDebug` 이후 `app-debug.apk` 파일 존재를 워크플로우에서 강제 검증
- Actions artifact 업로드 실패 시 CI 실패 처리
- 릴리즈 전 artifact 다운로드 가능 여부를 확인 가능하게 유지

### D008 - Actions Runtime Baseline

GitHub Actions 워크플로우는 Node 24 지원 버전을 기본으로 유지한다.

Implications:

- 공식 액션은 Node 24 지원 메이저를 우선 사용
- 전환기 동안 `FORCE_JAVASCRIPT_ACTIONS_TO_NODE24=true`를 설정해 런타임 경고를 선제 대응

### D009 - Tablet UX Priority and Adaptive Two-Pane Direction

태블릿 경험을 Later Versions의 최우선(P0)으로 지정한다.

Implications:

- `Medium/Expanded` 폭에서 리스트+에디터 2-pane 레이아웃을 우선 도입
- `Compact`는 기존 phone 네비게이션 UX를 유지
- 초기 도입은 최소 침습(기존 route 구조 보존) 방식으로 진행

### D010 - Basic Local Markdown Preview Adoption

Editor에 외부 네트워크/SDK 없이 동작하는 기본 Markdown Preview 모드를 도입한다.

Implications:

- 초기 범위는 heading, bullet, checkbox 중심의 lightweight preview
- 복잡한 markdown spec 전체 지원은 후속 이슈로 확장
- 로컬 우선/F-Droid 친화 원칙 유지

### D011 - SQLite FTS Phased Adoption

검색 품질/성능 향상을 위해 FTS를 단계적으로 도입한다.

Implications:

- 기존 LIKE 경로를 즉시 제거하지 않고 fallback 유지
- 스키마 변경은 additive migration으로 진행
- 실제 데이터셋 성능 측정 후 기본 경로 전환

### D012 - Local-First Image Attachment Scope

이미지 첨부는 로컬 저장 기반의 최소 범위로 도입한다.

Implications:

- 원격 업로드/동기화 없이 메타데이터+로컬 URI 참조 모델 사용
- 내보내기 시 markdown과 자산 파일 구조를 함께 정의
- 고급 미디어 편집은 후속 단계로 연기

### D013 - Wiki Links with ID-backed Resolution

`[[note links]]`는 표시 텍스트와 내부 식별자를 분리한 ID 기반으로 도입한다.

Implications:

- 제목 변경 시 링크 무결성 유지 가능
- 저장 시 링크 인덱스 재생성 필요
- 미해결/중복 제목 케이스에 대한 UX 제공 필요

### D014 - Manual Local Backup Strategy

백업은 사용자 주도형 로컬 백업/복원으로 시작한다.

Implications:

- 자동 원격 전송 없이 zip 패키지 기반 백업 제공
- 복원 전 dry-run/conflict preview 필요
- 포맷 버전 관리로 향후 호환성 유지

### D015 - Network Features Deferred

현재 제품 단계에서는 네트워크 기능 도입이 필요하지 않다.

Implications:

- `android.permission.INTERNET` 미사용 정책 유지
- 계정/원격 동기화/API 연동은 후속 재평가 전까지 보류
- 도입 재검토 시 개인정보/운영/배포 가드레일 선충족 필요

### D016 - Release Asset Policy

태그 릴리즈(`v*`) 시 signed release APK만 GitHub Release 자산에 자동 첨부한다.

Implications:

- Debug APK는 CI artifact로만 보관하고 GitHub Release 자산에는 올리지 않는다.
- Release page에서는 `markleaf-vX.Y.Z.apk` 파일명으로 signed APK를 직접 다운로드 가능하게 유지한다.

### D017 - Release Notes Source

GitHub Release 본문은 해당 버전의 `CHANGELOG.md` 섹션을 기준으로 작성한다.

Implications:

- 태그 릴리즈 workflow는 `--generate-notes`를 사용하지 않는다.
- `vX.Y.Z` 태그를 만들기 전에 `CHANGELOG.md`에 `## vX.Y.Z` 섹션이 있어야 한다.
- 릴리즈 본문이 비어 있거나 changelog 섹션을 찾지 못하면 workflow가 실패해야 한다.
- GitHub Release 본문에 들어가는 changelog 섹션은 한글로 작성한다.

### D018 - Release Title Source

GitHub Release 제목은 `CHANGELOG.md`의 해당 버전 heading에서 가져온다.

Format:

```text
## vX.Y.Z - 한국어 제목 (English Title) - YYYY-MM-DD
```

Implications:

- GitHub Release 제목은 trailing date를 제거한 `vX.Y.Z - 한국어 제목 (English Title)` 형식을 사용한다.
- Workflow에서 `Markleaf vX.Y.Z` 같은 고정 title을 사용하지 않는다.
- `v1.0.0 - 정식 출시 (First Major Release)` 형식을 이후 릴리즈에도 유지한다.

### D019 - No Destructive Migration After Release

릴리즈 이후 앱 DB는 `fallbackToDestructiveMigration()`을 사용하지 않는다.

Implications:

- 스키마 변경은 명시적 Room migration으로 처리한다.
- 메모 앱의 핵심 데이터인 노트, 태그, 링크는 앱 업데이트 때문에 삭제되면 안 된다.
- 오래된 개발 빌드와 호환이 불가능한 경우에도 정식 릴리즈 경로는 데이터 보존을 우선한다.

### D020 - Preserve External File Time at Import

When an external Markdown file is explicitly kept as a Markleaf note, preserve
its source time without writing back to the file.

Implications:

- Capture the provider's last-modified value before opening the input stream.
- If Markleaf frontmatter contains `created_at` or `updated_at`, those explicit
  values take precedence for the corresponding note fields.
- For ordinary providers that expose only a modification time, use that value
  for both note timestamps; SAF has no portable creation-time column.
- Read-only viewing never writes to the source URI.

### D021 - Mirror an External Note at Save Time

When the read-only file viewer creates a note, treat that action as a complete
note creation path and write the new note to the configured sync folder
immediately.

Implications:

- Use the same `writeNoteAndStamp` path as other seeded notes so the mirror file
  is created before the user edits the new note.
- Keep the note local if the mirror provider is unavailable; a later edit can
  retry through the normal editor autosave path.
- Record `lastImportedAt` only after the mirror write succeeds, preventing a
  failed first write from being treated as synchronized.

---

### D079 - The Sideload Update Is Handed To The System Installer By Intent, So It Can End On "Open"

D076의 설치 경로를 `PackageInstaller` 세션에서 `ACTION_INSTALL_PACKAGE` 인텐트(+ `FileProvider`
URI)로 바꾼다. 메인테이너 요청: 앱 안에서 업데이트하면 앱이 닫히고 끝나는데, 텔레그램은 OS가
업데이트 뒤 "완료 / 열기"를 보여 준다 — 우리도 그래야 다시 열기가 쉽다.

Why:
- **세션 API로 자기 자신을 업데이트하면 "열기"가 나올 자리가 없다.** 시스템은 확인 팝업만 띄우고,
  설치가 끝나면 우리 프로세스가 교체되며 사라진다. 결과 콜백(`STATUS_SUCCESS`)을 받아 알림으로
  "열기"를 주는 안은 `POST_NOTIFICATIONS` 권한이 필요하고(어느 빌드에도 알림 권한이 없다는 것이
  공개 문서의 약속이다), 새 버전이 백그라운드에서 스스로 액티비티를 띄우는 것은 API 29+의
  백그라운드 실행 제한에 막힌다.
- **인텐트로 넘기면 확인 → 진행 → "앱이 업데이트됨 — 완료 / 열기"를 시스템 설치 앱이 자기
  프로세스에서 그린다.** 우리 프로세스가 교체돼도 그 화면은 남는다. 텔레그램 등 스토어 밖 배포
  앱이 쓰는 방식이다.
- **`ACTION_VIEW`가 아니라 `ACTION_INSTALL_PACKAGE`.** API 29에서 deprecated지만 API 36의 시스템
  설치 앱이 그대로 처리한다(아래 실기기 확인). `ACTION_VIEW` + APK MIME은 파일 관리자·서드파티
  설치 앱이 선택지에 끼어들 수 있어 "Android 자체 화면만이 설치한다"는 문서의 약속이 약해진다.
- **SHA-256 대조는 그대로 1차 방어다.** 대조를 통과한 파일만 URI로 넘기고, 읽기 권한은 그 URI
  하나에만 붙는다(`FileProvider`는 exported=false 그대로).

Implications:
- `UpdateInstallReceiver`와 그 매니페스트 블록을 지웠다 — 세션 콜백이 없으니 받을 것도 없다.
  `SideloadManifestParityTest`의 알려진 추가 블록은 다시 권한 블록 하나다.
- `file_paths.xml`에 `cache-path updates/` 한 줄이 생겼다. 이 파일은 두 매니페스트가 공유하므로
  스토어 빌드에도 들어가지만, 스토어 빌드에는 그 폴더에 쓰는 코드가 없는 빈 경로 선언일 뿐이다.
  사이드로드 전용 리소스 디렉터리를 새로 두는 안은 매니페스트 사본에 교체 줄을 만들어 패리티
  검사를 더 복잡하게 하므로 택하지 않았다.
- 설치 앱은 호출이 돌아온 뒤에 URI를 읽으므로 APK를 넘긴 직후 지울 수 없다. 배너가 컴포즈될 때
  (`downloadInProgress`가 아닐 때) `cache/updates/`를 비운다 — 새 버전으로 다시 시작했든 설치를
  취소했든 그 파일은 더 쓸 데가 없다.
- **실기기 확인(2026-09-30, S24 SM-S921N, API 36, One UI).** 디버그 사이드로드 빌드
  vc166 → vc167(같은 디버그 키)로 이 코드 경로(`UpdateInstaller.install`)를 두 번 탔다.
  "앱을 업데이트하시겠습니까?" → Samsung "앱 설치가 권장되지 않음"(무시하고 설치) → Play 프로텍트
  "앱 검사 권장됨"(검사 없이 설치) → "업데이트 중…" → **"앱이 업데이트됨 — 완료 / 열기"**, "열기"로
  vc167의 `MainActivity`가 떴다. 두 번째 실행 때 `cache/updates/`는 비어 있었다(남은 파일 정리 확인).
  Samsung·Play 프로텍트 경고는 세션 API 때도 기기 설정에 따라 나오는 시스템 몫이다. 다운로드 +
  SHA-256 대조 구간은 바뀌지 않아 이번에 다시 타지 않았다(훅으로 대조된 파일 자리에 직접 넣었다).

### D083 - A Recreated Editor Keeps Its Mode And Place Through Saved Instance State, Not The Database

Date: 2026-10-02. Issues: #499, #500.

Decision:
- `EditorScreen` keeps `isPreviewMode`, the `openingModeDecided` flag and the toggled `<details>` ids in
  `rememberSaveable`. The load that follows a recreation skips the setting-driven mode and scroll once the
  flag is set; the preview list's own scroll comes back with `rememberLazyListState`.
- Not `NoteViewStateEntity`: that row is written only while "Open notes at: where I left off" is selected,
  and the promise to users is that with it off Markleaf records nothing about where anyone was. A saved
  instance state bundle lives for the activity (and process-death restore), never in the app's database.
- A zoomed pan's momentum runs inside `listState.scroll {}` as one 2-D `splineBasedDecay`, converting
  screen pixels the way a drag does (`x` clamped translation, `y` as `-dy / scale` list pixels). A later
  drag, find jump or outline jump interrupts it like any other scroll.

Implications:
- `shouldPreparePreview` waits for `isLoaded`, so a screen restored already in Preview does not compare
  its toggle set against the empty text it holds before the load.
- Zoom level, an open find bar and the editor caret are not part of the saved state. Adding them is a
  separate choice; the zoom would also need to be reconciled with the new viewport width.

### D084 - The Note Origin Is Saved Across Recreation, Because It Shapes The Editor's Composition Path

Date: 2026-10-02. Issue: #499 (v2.63.1). Reverses the "not saved on purpose" clause of D077.

Decision:
- `MarkleafNavHost` keeps the tapped row's origin with `rememberNoteOrigin()`: `rememberSaveable` plus
  `NoteOriginSaver`, an `ArrayList<String>` of the note id and the source's name. A pair that no longer
  parses restores as no origin.
- The branch that composes the editor inside `NoteContainerTarget` (origin names this note) or plainly
  (anything else) is one function, `NoteEditorDestination`, called by the host and by
  `NoteOriginRestorationTest`, so the test exercises the code the app runs rather than a copy of it.

Why:
- D077 left the origin unsaved because losing it only costs the container motion, and that holds for the
  animation. It does not hold for state: `rememberSaveable` keys what it stores by the composition path,
  and the wrapper is part of that path. A note opened from a row was saved wrapped and rebuilt unwrapped
  after a rotation, so the editor looked for its mode and scroll under a key it never wrote to and found
  nothing. On a device, list -> open -> Preview -> rotate returned Edit in 3 of 3 cold starts; an editor
  that had already been through one rotation (rebuilt unwrapped, saved unwrapped) kept Preview.
- v2.63.0 tested the editor screen alone, which cannot see where its host puts it. The release was tagged
  before that was known; it was found by running the release APK on an emulator.

Implications:
- After a rotation, closing the editor morphs back into its row as it would have without one, instead of
  the plain slide. If the row is no longer composed, the existing unpaired fade applies.
- The same mechanism still applies whenever the origin changes while an editor sits under another
  destination (an editor, then Search, then a different note, then back): the first editor is rebuilt with
  a different wrapper decision and can lose its saved state. Not part of #499; recorded in the hardening
  tracker. The structural cure is an editor path that does not depend on the origin at all.
- `StateRestorationTester` does nothing while `mainClock.autoAdvance` is false: its dispose-then-restore
  needs a frame between the two steps. A restoration test on a paused clock passes vacuously.

### D085 - Snippet Buttons Store Their Text As Typed, With `{|}` Marking The Caret

Date: 2026-10-13. Issue: #436.

Decision:
- A snippet button is `SnippetButton(label, text)`. The list is one DataStore string,
  `snippet_buttons`, holding a JSON array of `{"label", "text"}` in row order (`SnippetButtonsCodec`).
  An empty list removes the key. At most 10 buttons, labels up to 6 code points, text up to 2000 chars.
- The caret position is written into the snippet as the literal token `{|}`. The text is stored with the
  token in it and resolved only at insertion (`insertedText`, `caretOffset`). One token at most; none
  means the caret goes to the end. Settings refuses to save a snippet with two.
- Snippets are edited only in Settings → Markdown. They show on the entry row after `Aa`, scroll among
  themselves, and are absent while text is selected or another control owns the row (find bar,
  autocomplete). They do not depend on "Show formatting button".

Why:
- The token is the one part users type, so it is the part that can't change after release without
  breaking their snippets. `{|}` reads as a caret, needs no translation, and has no meaning in Markdown;
  a bare `|` collides with tables, and words like `$CURSOR` would need translating or look like code.
- Storing the token rather than an offset keeps the text editable as written: an offset beside the text
  would go stale the moment the text is edited.
- JSON because a snippet is free text, so any separator could appear inside it. `org.json` is already
  used by `SidecarIndex`; no new dependency.
- Editing on the row itself was the alternative. A `+` there adds chrome for everyone who never uses
  snippets, and long-press on the row already shows tooltips. Settings search (v2.68.0) finds the setting
  by name, which answers the discoverability concern.

Implications:
- Settings are not part of note export or backup, so snippets don't travel with exported notes.
- Snippets are not offered in the `/` menu or bound to keys. Both are possible later without touching
  the stored format.
- A damaged stored value reads as no snippets; the next change in Settings writes a clean list.

### D086 - Words The App Writes Into A Note Come In The App's Language

Date: 2026-11-12. Issue: #262 (v2.40.0 entry, the table skeleton).

Decision:
- Placeholder words that an editor action writes into the note are translated like UI strings. The
  first case is the table skeleton's header cells: `table_column_header` ("Column %1$d") in all 11
  languages, passed to `MarkdownEditActions.tableTemplate` as `TableHeaders` by the editor for both the
  panel row and `/table`.
- Markdown syntax is not translated: `> [!NOTE]`, `| --- |`, `{|}` and the like stay as they are,
  because other apps read them.
- Text already in a note is never rewritten when the app language changes.

Why:
- The starter notes are already translated per locale, so a note's text is not English by default.
  The skeleton was the one place a German user tapping a toolbar button got English words in their
  note.
- The argument for leaving it literal was that it is note content, not UI chrome. It is content the
  user did not write, though, and they will overwrite it; English there only makes the first edit
  longer.

Implications:
- A note created in one language and edited in another can hold header words from both. That is the
  same as any text the user typed.
- A label is escaped for its cell (`|` to `\|`, line breaks to a space), so no translation can break
  the table.

### D088 - "File Name" Is A Third Title Rule Under Which The Stored Title Is Never Re-derived

Date: 2026-11-27. Requests: #429, Discussion #611. (D087 was taken by the withdrawn PR #607.)

Decision:
- `NoteTitleSource.FILE_NAME` joins First heading / First line. Under it the stored `title` is the
  note's name: saves, imports of an edited body and the retitle pass leave it alone, and it is
  changed only by renaming the note (a name field at the top of the editor) or by renaming its file
  in the synced folder.
- The file name still comes from the title (`sanitizeBase(title)`); the direction is not reversed.
  On import a file's name (without extension) becomes the title of a new note, and a name that no
  longer matches the title of an existing note replaces it — so a rename on the computer reaches the
  app, matched by `markleaf_id` or the sidecar entry as before.
- Ordinary saves never rename the file in this mode (Keep file names is forced on). Only an in-app
  rename does, and a new note's file follows its first line while it is first written and has not
  been named — the same exemption as #562.
- No database column and no frontmatter key. The mode is a preference; the name lives in the
  existing `title` column and, for a synced note, in the file name.
- A name typed in the app is held to file-name rules (no `\ / : * ? " < > |`, no trailing dot or
  space, no reserved device name, at most 120 characters) and must not match another note's name
  ignoring case. Otherwise the folder would hand back a different name than the one typed.
- The default stays First heading. Nothing changes for anyone who does not pick the new rule.

Why:
- A per-note "named by hand" flag would survive switching rules back, but it is a Room migration
  and a new field on every note-creation path, for a choice both requesters want globally.
- Writing the title into frontmatter would be a second copy of the name to keep in step with the
  file name, and a format change other apps would see.

Implications:
- Switching from File name to another rule re-derives every title from the body, so names given to
  notes that are not in a synced folder are lost; the settings page warns before switching.
- Renaming a note does not rewrite `[[old name]]` links pointing at it, as editing a heading does
  not today.
- A name that collides with another file in the folder still gets ` (2)` from `uniqueName`, and
  that suffixed name then becomes the title on import.

### D089 - A Note's Background Colour Is A Row Column And A `markleaf_color` Frontmatter Key

Date: 2026-11-29. Request: #618.

Decision:
- A note may have its own background colour, stored as text `#RRGGBB` (opaque, capitals) in a new
  nullable `notes.backgroundColor` column (Room v18 → v19, no backfill). Null is the theme's
  background, which is what every existing note keeps.
- In the synced folder it travels with the note: frontmatter key `markleaf_color: "#RRGGBB"`, and in
  sidecar mode a `color` field on the note's index entry. Both are written only when the note has a
  colour, so the files and index of notes without one are byte-for-byte what they were.
- Reading: a header of ours (one with `markleaf_id`) without the key means "no colour", so removing
  the colour on one device reaches the next. A file without our header says nothing and leaves the
  local colour as it is. A value that is not a colour is dropped, not kept as an unknown entry.
- Changing the colour is an edit: it moves `updatedAt`, and the editor's existing mirror retry (row
  newer than its last write) writes the file, so the other device takes it as the newer version.
- The colour is applied around the whole editor screen: page, bars, menus, sheets and dialogs get
  the colour or a step away from it, text is black or white by contrast, accents keep the theme.
- Amended 2026-12-04 (#676): the editor's ⋮ menu keeps the app theme's colours. It is the app's
  menu rather than part of the note, and tinted with the note's colour it read as part of the page.
- Amended 2026-12-11 (#678, proposed by the issue bot; accepted and merged in #719): the
  editor's top bar (edit, preview, focus and outline alike) and the row above the keyboard keep the
  app theme's colours too, the row on an app-coloured strip to the screen edges. The page itself,
  the `Aa` panel, and the sheets and dialogs opened from the editor keep the note's colours.
- Amended 2026-12-17 (#749, proposed by the issue bot in a Draft PR, pending the maintainer's
  decision): the strip under the system navigation bar at the bottom of the editor keeps the app
  theme's background. The page is drawn edge to edge, so the note's colour showed through the bar.

Why:
- `markleaf_`-prefixed rather than `color`: a bare `color` is a key people and other tools already
  use. Claiming it would read their value as a background and delete it when the colour is removed.
- Text rather than an ARGB integer: it is what a person reading the frontmatter or the index
  recognises, and what the picker's colour-code field shows.
- Opaque only: a translucent colour would look different over the light and the dark theme, which
  is not the colour picked.
- Written only when set: a format change no one opted into should not touch every file in a folder.

Implications:
- In sidecar mode, as with pinned and archived, the colour is read when a note first arrives on a
  device; later changes travel with the next body change only, because sidecar reconcile is by
  content hash. Frontmatter mode carries every change.
- A device on an older version does not show the colour, but keeps the key: to it `markleaf_color`
  is someone else's entry, which it writes back out unchanged (#226). The colour survives its edits.
- The notes list does not show the colour yet; only the opened note does. (#677 proposes filling the
  list row and grid tile with it, through the same `NoteColorTheme`; the long-press menu keeps the
  app's colours, and a checked or selected row shows that state instead.)

### D090 - A Full Backup Is One Zip, Optionally Sealed In 64 KiB AES-GCM Chunks, And A Restore Only Merges

Date: 2026-11-30. Request: #623.

Decision:
- Settings → Sync & export → Backup writes everything to one file the user saves through the
  document picker: a zip with `manifest.json` (format version 1, app version, counts),
  `settings.json`, `notes.json` (every note row, trashed and archived included), `attachments.json`
  and the attachment files under `files/attachments/<noteId>/<file>`. Tag and link rows, scroll
  positions and the folder-sync stamps stay out; tags and links are rebuilt from the text.
- A password is optional. With one, the whole zip is encrypted: PBKDF2-HMAC-SHA256 (salt 16 B,
  310,000 iterations, the count stored in the header) gives an AES-256 key, and the zip is cut into
  64 KiB chunks each sealed with AES-GCM. A chunk's nonce is a random 7-byte prefix, the chunk index
  and a last-chunk flag, and the header is every chunk's associated data. Locked notes and the
  passcode go in only with a password and after the Locked notes passcode has been entered and
  checked (`attemptLockPasscode`, same backoff); a backup password alone proves nothing about the lock.
- Restoring merges and never deletes (maintainer's choice, 2026-11-30). A note the device lacks is
  added, a note it has is replaced only by a backup copy edited later, and anything else stays.
  A replaced note keeps its lock if either copy is locked. Settings from the backup are written over
  the device's, except device-only keys (synced folder and its state, lock attempt counter,
  biometrics, onboarding, last opened note, custom font). The passcode is taken only when the device
  has none, and a locked note with no passcode to open it arrives unlocked.
- With a folder linked, restored notes are written to it at once, as linking a folder does.

Why:
- One file, because the request was to move everything to a new phone in one step; Android's own
  backup stays off (D046), so this is the only way across that the user controls.
- Chunked GCM rather than one GCM pass: Android's GCM decryption buffers the whole ciphertext before
  it releases any plaintext, and a backup with videos in it would not fit in memory. The flagged last
  chunk and the header as associated data make reordering, truncation and appending fail rather than
  produce a shorter archive.
- Optional password: a backup the user keeps on their own computer shouldn't be locked behind a
  password they may forget. Leaving locked notes out of an unencrypted file keeps the lock meaning
  something.
- Merge rather than replace: a replace could delete newer notes, and with a synced folder linked
  could take the folder's files with them. A merge loses nothing; the cost is that a note deleted
  since the backup comes back.
- `org.json` and `java.util.zip` are in the platform, so the feature adds no dependency.

Implications:
- `manifest.json`'s `formatVersion` is the compatibility switch: a reader refuses a newer one with
  a message that names the app version that made it, and must keep reading every older one.
- Raising the PBKDF2 count needs no format change; older files carry their own count.
- A wrong password and a damaged file look the same to the reader.
- A backup made before a note was deleted brings that note back on restore.

### D091 - Note Categories Are Tag Groups In The List, Not A New Kind Of Folder

Date: 2026-11-30. Request: #632. Chosen by the maintainer.

Decision:
- "Categories" are the notes list folded by top-level tag, behind Settings → Notes → Group notes
  by tag (off by default). Nothing new is stored per note: a note's category is the `#tag` it
  already carries, so categories reach a synced folder, Obsidian and every export as they are.
- Groups: Pinned first (every pinned note, and only there), Untagged next, then one group per
  top-level tag (`#work/site` under `work`, case-insensitive). A note with two tags is in both
  groups. Each header has an arrow, the name and the count; tapping it opens or closes the group.
- The order of the tag groups is a setting (normalized names, comma-joined); tags not in it follow
  alphabetically. Pinned and Untagged are fixed at the top.
- Which groups start open is a setting: all, none, or one group (Untagged by default). Groups the
  reader flips by hand stay flipped while the list lives; reopening the app starts from the setting.
- While grouping is on, it replaces the date headings.

Rejected:
- A category column on the note, exclusive per note. It would be a second way to file notes next to
  tags, invisible to the synced folder unless written into each file, and the request's "move to
  category" is already what changing a tag does.

Not done:
- Changing a note's category from the list's long-press menu, and picking a category for a new
  note: today a note moves by editing its `#tag`. Bulk tagging is tracked in #596.

### D092 - A Locale Code May Carry A Region, Written In BCP 47 Form In `config/locales.tsv`

Date: 2026-12-07. Request: #690 (contribution #691). Chosen by the maintainer session.

Decision:
- Traditional Chinese ships as `zh-TW`: resources in `values-zh-rTW/` and `raw-zh-rTW/`, store
  locale `zh-TW`, and public files `docs/index.zh-TW.html`, `docs/privacy.zh-TW.html`,
  `docs/readme/README.zh-TW.md`, `docs/assets/markleaf-tablet-zh-TW.*`.
- `config/locales.tsv` writes the code once, in BCP 47 form (`zh-TW`). `scripts/locales.ps1` and
  `LocaleManifest` derive the Android qualifier (`zh-rTW`) from it; nothing else spells it.
- Simplified Chinese stays `zh` (`values-zh/`), so existing files, links and the `zh-Hans`
  hreflang keep their names. On Android 7+ a Traditional-script device (Taiwan, Hong Kong, Macau)
  matches `values-zh-rTW` by script; a mainland device keeps `values-zh`.

Rejected:
- `values-b+zh+Hant` with a `zh-Hant` code: the contributor chose `zh-rTW`, the store locale is
  `zh-TW` either way, and the translation uses Taiwanese vocabulary.
- An Android-form code (`zh-rTW`) in the manifest: it would leak the resource spelling into page
  file names and hreflang links.

### D093 - A Custom Note Order Is A Sort Mode Over The Existing `sortOrder` Column, Arranged From The Long-Press Menu

Date: 2026-12-08. Request: #698. Proposed by the issue bot; accepted and merged in #701.

Decision:
- The notes list's sort menu gains Custom order (`NotesSortMode.MANUAL`). It orders by each note's
  `sortOrder` (the column has been in the schema since database version 8 and was never set from the UI), ties broken
  by newest edit. Every note starts at 0, so choosing it first shows newest-edited first.
- Under Custom order, a note's long-press menu offers Move up and Move down. A move passes the note
  next to it in the section on screen (a tag group, or the list filtered to a tag), and renumbers
  every active note 0..n-1 in one transaction. Pinned notes still lead, as in every mode.
- The archive's sort menu does not offer it; the archive has nothing to arrange with.

Why:
- No schema change: the column, its index and the repository's `reorderNotes` were already there.
- The long-press menu over drag and drop: a long press already opens the menu and starts a selection,
  so a drag would have to share or replace that gesture in two lazy layouts.

Implications:
- The order stays on the device: it is in a full backup (D090) but not in the synced folder's files.
- A new note (sortOrder 0) appears at the top of the custom order.
- The home-screen widget and search already order by `pinned, sortOrder, updatedAt` in SQL, so once
  notes have been moved they follow the custom order there too, even while the list itself is sorted
  another way.

### D094 - A Default Note Colour Is An App Setting, Not Written Into Notes

Date: 2026-12-08. Request: #699. Proposed by the issue bot; accepted by the maintainer on 2026-12-09.
(Numbered after D093, proposed the same day in #701.)

Decision:
- Settings → Appearance → Default note color: App colors (the default, nothing changes) or Custom,
  picked with the note colour dialog (D089's presets, sliders, code). Stored as `#RRGGBB` in the
  DataStore key `default_note_color`.
- A note without its own colour is drawn with it, in the editor and in the notes list (#677's row
  and tile fill), through the same `NoteColorTheme`. A note's own colour still wins, and removing it
  brings the note back to the default.
- Nothing is written to the notes: `notes.backgroundColor`, the `markleaf_color` key and the sidecar
  index stay as D089 left them.

Why:
- A setting rather than stamping the colour onto every note: changing or removing it reaches every
  note at once, and the synced folder's files are untouched.
- The note colour dialog rather than a full theme editor: #679 (custom theme import/export) is the
  larger request and still waits on the maintainer.

Implications:
- Another device, or Obsidian, shows notes without their own colour in its own default: the
  default is in a full backup's settings (D090) but not in the folder.
- The light and dark themes share the one colour, as a note's own colour does.

### D095 - A Custom Theme Is A Versioned JSON File Of Material 3 Role Colours, One At A Time

Date: 2026-12-09. Request: #679. Direction chosen by the maintainer (option 1 of the bot's review:
"a small schema with M3 role names and a version field, recorded before it is built"). Numbered
after D094, proposed the same week in #702.

Decision:
- A theme file is a JSON object: `"markleafTheme": 1` (the format version), an optional `"name"`,
  and `"light"` / `"dark"` objects mapping Material 3 colour role names, spelt as Compose names them
  (`primary`, `onSurface`, `surfaceContainerHigh`, …, 36 roles — `CustomThemeCodec.ROLES`), to
  `#RRGGBB`. The field reference is `docs/THEME_FORMAT.md`.
- A role a file leaves out keeps Markleaf green's colour for that mode; either mode may be left out.
  The base is always Markleaf green, never Material You, so wallpaper colours can't leak in.
- Strict where a mistake would go unnoticed: an unknown role name, a colour that isn't `#RRGGBB`
  (translucent included), a version that isn't a whole number from 1, or a file setting no colour
  rejects the import, naming the place (`light.onSurfce`). A higher version is refused as "for a newer
  Markleaf". Keys outside `light` / `dark` are ignored, so a file can carry a description.
- Colors gains a third choice, *Custom theme*, offered once a theme is imported. Importing stores the
  theme and switches to it; Remove forgets it and, if it was in use, goes back to Markleaf green.
  One theme at a time — a new import replaces the old.
- Export writes the imported theme with every role filled in, or — with none imported — Markleaf
  green's colours, as the template to edit or hand to an AI tool.
- Stored inline as the same JSON in the DataStore key `custom_theme`, so a full backup (D090)
  carries it; a value that no longer reads is no theme and the app draws green.
- A note's own background colour (D089) still comes first: `NoteColorTheme` layers it over whatever
  scheme the app draws, custom included. Home-screen widgets keep their own colour setting (#469)
  and do not follow a custom theme.
- Files come and go through the system picker only: no storage permission, no network, no new
  dependency (the platform's `org.json` reads them). A file over 64 KB is refused unread.

Why:
- Material 3 roles are what every screen already draws with, so a theme reaches the whole app
  without per-screen fields, and AI tools and Material Theme Builder already know the names.
- The version field is the one thing that can't be added later: files outlive the app version that
  wrote them.

Not done (from #679, left for later if asked):
- Several saved themes with names to switch between (#679 asked for three), rename, and a preview
  before applying. Per-component colours (drawer, toolbar, FAB …) beyond the M3 roles.

### D096 - A Note's Font Is A Row Column And A `markleaf_font` Frontmatter Key, Built-In Faces Only

Date: 2026-12-09. Request: #692. Proposed by the issue bot; the direction (D089's pattern, built-in
faces only) was chosen by the maintainer on 2026-12-09. (Numbered after D094 and D095, proposed in
#702 and #705.)

Decision:
- A note may have its own body font: `sans`, `serif` or `monospace`, stored as that text in a new
  nullable `notes.fontFamily` column (Room v19 → v20, no backfill). Null is the font chosen in
  Settings → Editor, which is what every existing note keeps.
- It travels exactly like the background colour (D089): frontmatter `markleaf_font: serif`, a `font`
  field on the sidecar entry, a `fontFamily` field in a full backup (D090), copied by Duplicate. Each
  is written only when the note has a font. A header of ours without the key means "no font"; a file
  without our header leaves the local font alone; a value that is no font we offer is dropped.
- Changing it is an edit that moves `updatedAt`, as for the colour.
- Picked from the editor's ⋮ → Note font. It is applied around the whole editor screen, inside the
  note's colour, as the app font is applied around the whole app, and used by the HTML and PDF
  export of that note.

Why:
- The font file a reader imports (#510) is stored on one device under a generated name. A note naming
  it would name nothing on the next device or in Obsidian, so it is not offered; such a note keeps the
  app font, which may be that file.
- Lower-case words rather than the Settings enum's names, because a person reads them in the file.

Implications:
- In sidecar mode a later change travels with the next body change only, as for the colour (D089).
- A device on an older version shows the app font, and keeps `markleaf_font` as someone else's key.
- The Room schema snapshot `app/schemas/.../20.json` needs a local KSP compile, as v19's did (#618).

### D097 - Faint Markdown Markers Are An Opt-In Switch With Fixed Values, Not A New Default

Date: 2026-12-15. Request: #734. Proposed by the issue bot in #736; accepted and merged by the
maintainer on 2026-12-15.

Decision:
- Settings → Editor gains *Faint Markdown symbols*, off by default, right under *Show Markdown
  syntax* and disabled while that is off. It is one boolean, `faint_markdown_markers` in DataStore.
- When on, the markers the live editor already mutes (`#`, `**`, `_`, backticks, `~~`, link
  brackets) are drawn in `onSurfaceVariant` at 35% alpha and at 0.8em of the text around them
  (`FAINT_MARKER_ALPHA`, `FAINT_MARKER_SIZE`). The values are fixed, not user-adjustable.
- Span styles only: the markers stay in the note's text, and offsets, the cursor and selection move
  through them as before.

Why:
- `EditorColorContrastTest` pins the syntax colour the markers use at the 4.5:1 text floor. Fading
  them for everyone would undo that, so the faint look is something a user chooses for themselves.
- Fixed values over the slider the reporter suggested: two knobs for a small visual preference is
  more setting than the request needs, and one switch can be replaced later without migrating more
  than a boolean.

Rejected:
- Faint markers as the new default, with no setting: below the contrast floor for everyone, and it
  would move every editor golden.
- Adjustable opacity and size sliders.
- Hiding markers outside the cursor's line, as `docs/ROADMAP.md` Phase 30 "Living Markdown" plans:
  closest to what was asked, but it needs that phase's IME and selection feasibility harness first.
  This switch does not block it; it can replace the switch.

Implications:
- Easy to reverse: removing the setting leaves an unread key in DataStore and nothing else.
- Only the editor's highlighter reads it. Preview, export and the synced file are unchanged.

### D098 - A Parent Task Follows Its Sub-Tasks Only On A Preview Tap, And Only When Turned On

Date: 2026-12-15. Request: #727 (from discussion #725). Direction chosen by the maintainer on
2026-12-15.

Decision:
- Settings → Editor → "Check a parent task with its sub-tasks", off by default. With it on, tapping a
  checkbox in the preview checks a task once every task directly under it is checked, and unchecks
  it when one of them is unchecked. It climbs while each parent is a task and its state changes.
- Only task children decide a parent; a plain bullet or paragraph under it is ignored. A parent with
  no task children, or one that is not a task, stops the climb. Checking a parent does not check its
  sub-tasks.
- Typing `x` in the editor and the checkbox formatting button do not do it.
- Nesting is the preview's own parse, as for "Move checked items to the bottom" (#616), so a task in
  a code block or a table cell is never a parent. Each flip changes one character in place.
- With "Move checked items to the bottom" also on, a parent this checks moves to the end of its list
  as the tapped item does. Everything is one edit, so one undo puts it all back (D070).

Why:
- The note is a plain Markdown file in a folder the user may open elsewhere. Markdown has no rule
  that a parent completes with its children, so changing a line the user did not tap has to be
  something they asked for, not the default.
- Rewriting a line above the caret while someone types would be a surprise, and a half-typed list
  has no settled structure to follow.

### D099 - A Note Left Empty By A Killed Editor Is Removed On The Next Start, From A Record Of One Id

Date: 2026-12-19. Request: #768.

Decision:
- While the editor holds a note it would discard on the way out (#405), the note's id is kept in
  the settings store (`note_held_empty_id`). One id, device-only, left out of backups (D090), and
  not part of `AppSettings`.
- The first activity a process creates, when it starts with nothing restored, looks at that note
  once before the launch request is dispatched (`NoteLeftEmpty`). It is deleted only if its row is
  still blank under the default name, is not pinned, archived, locked or trashed, and its emptiness
  was not confirmed by the sync folder. Anything else keeps the note and drops the record.
- With a sync folder linked nothing is deleted on start. The blank row stays, as before.
- The editor's own discard on leaving is unchanged; it only takes the note off the record when it
  has run.
- The row that shows for a moment when leaving a note cleared in the editor (the report's 3.2) is
  not changed here. A note emptied later stays listed on purpose (#633).

Why:
- The discard runs when the editor closes. A force stop never closes it, so nothing in the process
  can do the work; it has to be picked up later, and the only thing that survives is what was
  written down first.
- A blank row alone does not say it was abandoned: an old empty note, or one emptied on another
  device, looks the same. The record is what tells them apart, and the row is read again because
  the record can be stale.
- An editor may be open on the recorded note in the same process: a second activity started by a
  share, or one recreated over its restored editor. Only the first activity of a process, started
  fresh, has no editor behind it.
- Deleting a row whose file is still in the sync folder lets the next reconcile bring it back as a
  new note (see the trash purge, #566), and this runs beside the reconcile that starts on resume.

### D100 - Play Uploads Resume On The Alpha Track Only, From The Tag Run's AAB

Date: 2026-11-26, recorded 2026-12-25. First drafted as D087 in the withdrawn PR #607.

Decision:
- Every release is uploaded to Google Play's Alpha (closed testing) track. Production is not
  uploaded, so the public listing keeps serving the old build.
- The bundle is the one the tag run builds. `MARKLEAF_PLAY_AAB` is `true`, and the signed AAB is
  kept as the `markleaf-release-aab` workflow artifact for 14 days. It carries the same certificate
  as the GitHub Release APK, which is also the Play upload key.
- The upload goes through the Play Developer API once the tag run is green, with the ko-KR and
  en-US fastlane changelogs as release notes. The weekly release job does it; whoever cuts a
  release checks the Alpha track before announcing and uploads by hand if it is behind
  (`AGENTS.md`, release flow step 4).
- The local `D:\Build` export (`exportReleaseToBuildDrive`, `verify-release-export.ps1`) stays out
  of the release path, as D072 left it.
- This replaces "Play is on hold" in D072 and in the notes that repeat it.

Why:
- Closed testers only get a release once it is on the Alpha track. Production stays blocked for
  the reason the README gives, so Alpha is the only Play channel that can move.
- D072 dropped the local export because a step someone has to remember gets skipped. The tag run
  already builds the same bundle with the same key, so nothing local is needed to resume.
- The decision was not written down here when it was made: #607 was closed when the upload
  automation moved out of this repository, and the docs kept saying "on hold". On 2026-12-24 a
  release reached GitHub but not Play, and Alpha stayed at versionCode 195 until the bundle was
  uploaded by hand the next day.

### D101 - A New Note Cleared Again Leaves The List While The Editor Holds It Empty

Date: 2026-12-28. Request: #782, and the reporter's follow-up on #768.

Decision:
- While the editor holds a new note it would discard on leaving, the notes list leaves the note out.
  The signal is the one D099 records from (`leavingWouldDiscard()`), so the two cannot disagree.
- Only for a note made by "+" or the new-note shortcut, and only until its first visit ends. An
  older note being cleared stays in the list, as #633 decided; it can still show for a moment before
  the discard deletes it.
- Typing again, naming the note, or the editor keeping it (pinned, locked, a failed delete) lists it.

Why:
- The discard runs when the editor closes, which is after the way back has been drawn, so the row
  was on screen until the delete landed. The list has to know before Back, not after.
- Not for every note: on a tablet the list is open beside the editor, and a note that vanishes while
  its text is being replaced looks deleted.

### D102 - The Abandoned Empty Note Is Left Out Of The List From The First Draw

Date: 2026-12-31. Request: #782, second report (video on a vivo V2046A, Android 11).

Decision:
- On the one start where D099 may delete the recorded note, its id is read before anything is
  composed, and the notes list leaves its row out until the start has decided.
- Only while the row is blank by D099's own rule (`NoteLeftEmpty.isStillEmpty`). If the start keeps
  the note (pinned, a sync folder linked, opened by a widget), it is listed again.
- After a delete the id stays hidden for the life of the process.

Why:
- D101 covered leaving with Back. The same row also showed at start: the list drew first and the
  delete landed about 0.2 s later.
- Reading the id inside the delete itself would race the list's first query.
- The delete reaches the list after the call returns, so un-hiding right away would show the row
  the list had read before.

### D103 - Locked Notes Can Be Picked Together; Each One Is Checked Again Before It Reaches The Folder

Date: 2026-12-31. Request: #799.

Decision:
- Locked notes uses the archive's selection (#596): Select in the long-press menu, then
  Select all, Remove from Locked and Move to trash in the bar. No confirmation and no Undo, as for
  one locked note.
- The bar is not drawn while the passcode prompt is up.
- After a batch unlock the notes are written back to the sync folder one by one, on the host's
  scope. Each is read again just before its write and skipped if it is locked, trashed or gone.

Why:
- Locked notes are kept out of the folder on purpose (#156). In a batch, a note can be locked again
  before its turn, and writing the copy held from before would put it there in plain text.
- A scope tied to the screen stopped writing when the user left partway.
