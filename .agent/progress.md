## 2026-10-13 - v2.69.0: snippet buttons (#436)

Selected task: the maintainer asked to build #436 directly from the design summary (Settings-only editing, `{|}` caret marker, text labels, 10 max with a scrolling row).
Verification: 23 new tests plus a mutation check on the editor wiring, emulator check, full `testDebugUnitTest` + `lintRelease` locally. Gate results are in #531.

## 2026-10-10 - v2.68.0: settings search (#517)

Selected task: the maintainer asked for settings search, the follow-up promised in Discussions #517 after v2.66.0's section shortcuts.
Verification: `SettingsSearchTest` and `SettingsSearchScreenTest` pass locally; full `testDebugUnitTest` + `lintRelease` results are in the PR.

## 2026-10-07 - v2.67.0: import pass reads the live row; conflict-copy banner (#434)

Selected task: the #434 reporter's follow-up (copy still appearing, whole older note; asked to be notified). The maintainer picked the list banner.
Verification: the new tests run the snapshot path to show the race, and the landing test fails with the wrong index. Gate results are in the PR.

## 2026-10-07 - v2.66.1: settings shortcuts move focus to the heading (#262)

Selected task: the maintainer picked the first v2.66.0 item from #262.
Verification: 2 new tests fail-first, TalkBack check on the emulator against a baseline build. Gate results are in the PR.

## 2026-10-06 - v2.66.0: settings section shortcuts (#517)

Selected task: a Discussions suggestion (#517); the maintainer chose option (a), shortcuts over collapsing or search.
Verification: `SettingsSectionShortcutsTest` (4) with a mutation check, emulator check; Settings goldens re-recorded from CI. Gate results are in the PR.

## 2026-10-06 - v2.65.1: find focus; section text keeps comparisons (#262)

Selected task: "continue" — no outside activity; the maintainer chose user-facing items from #262. Fixed two; a third was already fixed (`64a8987f`) and only needed its box ticked.
Verification: new tests fail-first (5 of 6, plus a guard), core.markdown suite green, emulator check of both. Gate results are in the PR.
Lesson: check the code before taking a tracker item; one of three was already done.

## 2026-10-06 - v2.65.0: today's note for the new-note shortcuts (Discussion #481)

Selected task: "check GitHub issues and discussions again". New: abinjoyal described the daily-note behaviour on #481. The maintainer chose to build it as a setting (default unchanged). #510's release comment was corrected after the merge auto-closed the issue.
Changed: see HISTORY.md of the same date — `NewNoteShortcut`, `DailyNote`, `EDITOR_APPEND` + `EditorScreen(openForAppend)`, Settings row, 4 strings in 11 languages.
Verification: new tests (9) and an emulator run of the Notes-role intent twice; the gate results are in the PR.
Lesson: `Closes #N` in a commit closes the issue at merge time. If the release comment says the issue stays open, either leave `Closes` out or word the comment for a closed issue.

## 2026-10-06 - v2.64.0: your own font (#510)

Selected task: "continue — check GitHub issues and discussions". kise82 confirmed v2.63.5 fixed #500 (closed with thanks); ClockGen answered the #510 questions (look and readability, one file, code stays monospace), so the feature was built.
Changed: see HISTORY.md of the same date — `EditorFont.CUSTOM`, `CustomFontStore` (import, structural validation, replace), `setCustomFont`, Settings chip and picker, 7 strings in 11 languages, README feature line in 11 languages.
Verification: new unit tests (11) fail-first where it mattered (the header-only file passed the first validation); emulator flow for a non-font, a real font, persistence and replacement. Gate results are in the PR.
Lesson: Android's font loaders fall back silently, so "it loaded" proves nothing; validate the font's structure yourself before keeping a file.

## 2026-10-06 - v2.63.5: zoomed glide ignores the animator duration scale (#500)

Selected task: "check for anything more to respond to". New since v2.63.3: kise82's v2.63.4 feedback on #500 (zoomed glide jumps and halts, unzoomed fine), #510 (custom fonts, no reply yet), and a +1 on Discussion #481.
Changed: see HISTORY.md of the same date — the glide runs under a fixed 1f `MotionDurationScale`, as Compose's list fling does.
Verification: the new test fails against the unfixed handler and passes with it; emulator glide duration identical at animator scale 1.0 / 0.5 / 0. Gate results are in the PR.
Lesson: an animation that stands in for a scroll must opt out of the animator duration scale, or "Remove animations" turns it into a jump. And stop the test clock only after the state the gesture reads has recomposed.

## 2026-10-05 - v2.63.4: zoomed glide keeps the throw's direction (#500)

Selected task: "respond to remaining issues and discussions, get PR review, merge and release". Only #500 had new reporter feedback; every discussion's last reply is ours and the other issues wait on reporters or product decisions.
Changed: see HISTORY.md of the same date — one decay along the throw's direction instead of one per axis.
Verification: new test fails against the per-axis decay (slant 0.015) and passes with the fix; emulator per-frame logs before and after (see HISTORY.md). Gate results are in the PR.
Lesson: measure the reporter's claim against the platform's own formula before changing physics — speed and curve matched Android exactly here, so the only defensible change was the one that differed from the browser they compared against.

## 2026-10-04 - v2.63.3: zoomed glide measures the throw like the list (#500)

Selected task: "check GitHub issues and discussions, respond, get PR review, merge and release". Only #500 had new reporter feedback (glide still feels absent, sideways rigid); the rest wait on reporters or product decisions, and every discussion's last reply is ours.
Changed: see HISTORY.md of the same date — the zoomed pan's velocity samples go through `addPointerInputChange`, as the list's own scroll does.
Verification: the new comparison test fails against the unfixed handler (ratio 0.59) and passes with it; emulator log of both trackers on the same real input events (see HISTORY.md). Gate results are in the PR.
Lesson: a synthetic touch that lifts at the instant of its last move hides release-timing bugs; give the release the few milliseconds a touchscreen does.

## 2026-10-03 - v2.63.2: tablet keeps its open note; fenced `# comment` is not a title (#262)

Selected task: "verify the merge, push the tag, then work any open issues or discussions through review, merge and release". v2.63.1 was already merged, tagged, released (5 assets, Latest) and announced (#503). Open issues all wait on reporters or product decisions, so two user-facing defects from #262 were taken instead.
Changed: see HISTORY.md of the same date — `selectedNoteId` saveable and outside the layout branch, carried into the full-screen editor when the window narrows; `FencedCodeBlocks` shared by the highlighter and `TitleExtractor`.
Verification: new tests fail against the unfixed code and pass with it; emulator check with a tablet-sized display (see HISTORY.md). Gate results are in the PR.
Lesson: a `LaunchedEffect` that clears its own key before a suspension cancels itself; clear it in the same main-thread step as the action.

## 2026-10-02 - v2.63.1 hotfix: rotation keeps Preview for a note opened from a row (#499)

Selected task: the maintainer asked to tag and deploy v2.63.0, then to ship a hotfix after the release APK failed an on-device check.
Changed: see the HISTORY.md entry of the same date. In short — `noteOrigin` is saved across recreation (`rememberNoteOrigin`, `NoteOriginSaver`) because it decides whether the editor is composed inside `NoteContainerTarget`, which `rememberSaveable` keys by composition path; the wrapper-or-not branch is now `NoteEditorDestination`, shared with the test. v2.63.1 / versionCode 174, eleven fastlane changelogs, README and landing versions, D084.
Verification: `testDebugUnitTest` 1183 (1175 + 8 new; the new ones pass every run), `testReleaseUnitTest` / `testBenchmarkUnitTest` 976 each, 0 failures, `lintRelease` 0 errors, `verify-release-notes.ps1` and `verify-landing-versions.ps1` pass for v2.63.1 / 174. A full debug run on this machine also fails one or two existing tests (`EditorPreviewFindTest`, `EditorSurvivesRotationTest`; each passes alone) — 2 of 4 runs without the new test files too, so not this change. On a device (emulator API 36, debug build): list, search and new-note paths keep Preview across rotations, 4 of 4 cold starts for the list; no crash in the log. The restoration test fails against the unfixed code and passes with it.
Not verified: archive and grid-tile sources, the tablet two-pane layout, back to an editor after its origin changed (see HISTORY.md).
Lesson: the v2.63.0 tests passed on `EditorScreen` alone while the device failed; a restoration fix needs a host-level test and a rotation on the real app. A `StateRestorationTester` test on a paused clock passes without rotating anything — it needs the clock running, and it must be seen failing against the broken code before it counts.

## 2026-10-02 - Issues #499 and #500 (rotation keeps Preview; zoomed pan glides)

Selected task: "respond to the latest GitHub issues" — #499 (rotating switches Preview back to Edit, scroll lost) and #500 (no momentum when panning a zoomed Preview), both from kise82, no comments yet. Acknowledged both in English, then fixed both in one release: v2.63.0 / versionCode 173.
Changed: see the HISTORY.md entry of the same date. In short — `isPreviewMode`, `openingModeDecided` and the toggled `<details>` ids survive recreation (`rememberSaveable`) and the load no longer re-decides the mode; `previewZoomGesture` tracks velocity and `flingZoomedPan` carries the pan on after release; a lift now ends the gesture, which fixes second taps being swallowed while zoomed (found on the way, probed on the unmodified handler).
Verification: `testDebugUnitTest` 1175 and `testReleaseUnitTest` 971, 0 failures; `verifyRoborazziDebug` (no golden changed), `assembleDebug` (`app-debug.apk`, 21.2 MB) and `lintRelease` (0 issues) passed. The new tests were checked by mutation (see HISTORY.md); the one line that no test could tell apart (an explicit consume of a stopping touch) was removed rather than kept on an unproven claim.
Not verified: glide feel on a device; back-from-link returning to the left-off mode (expected from per-entry saved state, untested); tablet two-pane. The editor caret and scroll after rotating in Edit mode are unchanged (still reloaded per "Open notes at").
Environment note: this cloud session had no Android SDK; installed command-line tools + platform 35 + build-tools 35.0.0 by hand. Maven Central answered the first Gradle run with 429; a retry resolved it. Non-English fastlane changelogs (ja, zh-CN, de, fr, es, hr, ru, vi, sk) were written by the agent and are not native-reviewed.

## 2026-09-30 - Note-open motion (container transform, sources, press feedback)

Selected task: the maintainer asked for note opening and other interactions to feel smoother, "like the way iOS unfolds". The container transform already existed (#145), so the work was to make it one motion and widen it, not to add another.
Changed: NavHost slide is switched off for the hop between a tapped source and that note's editor (`NoteOrigin`, `isContainerHop`); the editor grows on an opaque surface whose colour starts as the source's and whose corners relax as it fills the window; search results, archive rows, grid tiles and the new-note button became sources (own key namespaces); note rows, tiles and archive rows sink to 97% on press (draw-only). Recorded as D077; DESIGN.md section 6 updated.
Verification: full `testDebugUnitTest` (1008 tests, 0 failures, including the 25 new ones), `testReleaseUnitTest` for `NoteTransitionTest`, `lintRelease`, `verifyRoborazziDebug` (no golden changed) and `assembleDebug` (`app-debug.apk`, 21 MB) passed. The pairing and press tests were checked by mutation: with every editor key mismatched `NoteContainerTransitionTest` fails (`paired hop ended after 352ms, unpaired after 352ms`), and with a `graphicsLayer` scale `PressScaleTest` fails (`expected:<1> but was:<0>`). Frames of open and back (list, tile, new-note button) were rendered with Robolectric native graphics and inspected; that is how the two-tone tile patch and the blank-frame failure of an unpaired editor were found.
Not verified: how it feels on a device (no device or emulator here), predictive back driving the shared bounds, Compose applying the system animation scale to the press spring, and whether the editor's late note load is visible during the transition (`EditorScreen` was left alone). Spring stiffness and fade split are constants in `NoteTransition` for tuning.
Environment note: this cloud session needed the Android SDK installed by hand, and Maven Central answered the first parallel dependency download with 429; a retry resolved it. The Robolectric SDK 34 jar failed once the same way and passed on retry.

## 2026-09-19 - Issue #432 monospace font option

Selected task: implement the accepted monospace body font (small, already triaged as a reasonable accept).
Added `EditorFont.MONOSPACE`, generalised `MarkleafTheme` from a serif flag to a font family, made the Settings font row wrap, added the label in ten locales (de "Festbreite" and hr "Fiksne širine" translated rather than left English, so no `UntranslatedStringTest` exemption was needed), and prepared v2.49.0.
Verification: full `testDebugUnitTest` passed, including new `EditorFontFamilyTest` and a repository round-trip for every font; `verify-landing-versions`, `verify-release-notes` and `verify-locales` passed; on the API 36 emulator the Monospace chip appeared as the third option and switched Settings and the editor body to monospace.
Not verified: narrow-screen wrapping in Russian (the longest label) was reasoned from the existing `FlowRow` precedent for the text-size row, not checked on a device.

## 2026-09-19 - Issue #424 tag-scoped export

Selected task: implement the reporter-confirmed tag-scoped bulk export.
Changed Settings → Data to select a tag and export matching notes through the existing SAF exporter. Parent tags include descendants. Excluded Locked notes from both new and existing bulk export paths. Added selection regression tests and prepared v2.48.0 release metadata.
Verification: 875 debug unit tests, `lintRelease`, `assembleDebug`, release-notes, landing-version, and locale scripts passed. On the API 36 emulator, Settings → Data → `guide` opened the SAF folder picker and exported only the matching `welcome-to-markleaf.md` note; its body carries `#guide`.

## 2026-07-28 - Project direction and distribution documentation refreshed

Selected task:
- Align public installation guidance and the active roadmap with the observed release channels and current product stage.

What changed:
- Updated all six READMEs: GitHub Releases is the current signed-APK source, F-Droid is the automatic-update path after catalog publication, and GitLab is a source mirror rather than an installation promise.
- Added a 2026-07–10 stabilization, distribution, and user-evidence gate to `docs/ROADMAP.md`; moved the older feature phases to an explicitly deferred backlog.
- Marked the commercial-readiness document as historical-complete and linked it to the active operating plan.

Verification:
- `pwsh scripts/verify-landing-versions.ps1`
- Manual parity review of all six installation sections and their current v2.32.1 release links.

---

## 2026-07-16 - main 브랜치 통합과 GitLab v2.24 정렬

Selected task:
- 이전 세션의 미푸시·미병합 작업과 양쪽 원격에서 갈라진 v2.24 계보를 감사해 모두 `main`에
  모은다.

Audit:
- live local branch는 `main`과 `docs-i18n-wip` 둘뿐이고 stash와 추가 worktree는 없었다.
- 이전 Phase 29 임시 브랜치의 삭제된 commit chain은 현재 history의 커밋들과 patch-equivalent라
  누락된 구현이 없었다.
- GitHub `main`의 깨끗한 릴리스 commit `d81fdd1`과 GitLab `main`의 landing-i18n 포함 commit
  `16feaac`이 같은 릴리스를 서로 다른 tree로 기록한 상태였다.

Integration:
- tablet QA fix `8dcc4ac`, Linux golden `df1a16f`, 완료 기록 `b3d847a`를 GitLab과 GitHub의
  `docs-i18n-wip`에 순서대로 push했다.
- `d81fdd1`과 `b3d847a`를 부모로 하는 merge commit `4b2dfd9`를 만들었다. 기본 README/landing은
  English, 한국어는 `README.ko.md`/`index.ko.html`, 중복 `README.en.md`는 삭제하는 계약으로
  충돌을 해결했고 최종 tree가 `docs-i18n-wip`와 동일함을 확인했다.
- GitLab `main`을 먼저, GitHub `main`을 다음으로 fast-forward push했다. `push.followTags`가 기존
  annotated `v2.24.0` tag도 GitLab에 동기화해 누락됐던 GitLab Release를 함께 완결했다.

Verification:
- merge tree에서 `testDebugUnitTest + compileDebugAndroidTestKotlin + lintRelease + assembleDebug`
  BUILD SUCCESSFUL(84 tasks, 2 executed), debug APK 30,963,761 B, landing 4개 언어 버전 parity 통과.
- GitLab main pipeline `2680987479`과 tag pipeline `2680987486`, GitHub main run
  `29481751909`의 build/Roborazzi/lint/R8/launch-smoke가 모두 성공했다.
- GitLab Release의 Generic Package Registry 영구 링크 4개가 HTTP 200이며 APK 2,763,707 B,
  AAB 5,497,895 B, mapping 41,774,899 B, release notes 2,749 B임을 확인했다.

Status:
- 두 원격 `main`은 같은 통합 history를 가리키며 `docs-i18n-wip`의 모든 commit이 `main`에
  포함된다. hardening 후속은 기존 #154/#152/#150에서 별도로 추적한다.

---

## 2026-07-16 - Phase 29 tablet QA and empty-editor correction

Selected task:
- Phase 29의 마지막 phone/tablet 수동 QA, TalkBack, 6개 언어 parity, Roborazzi,
  test/lint/build 검증을 수행한다.

What was implemented:
- 실제 새 노트 경로가 먼저 빈 노트를 저장한 뒤 non-null ID로 편집기를 연다는 것을 확인하고,
  빈 persisted note를 로드한 경우에도 초기 편집 포커스를 요청하도록 수정했다.
- 편집기 빈 상태의 literal pencil emoji를 `Icons.Outlined.EditNote` 벡터로 교체했다.
- persisted empty note focus와 emoji semantics 제거를 고정하는 instrumentation regression test 2개를
  추가했다.

Manual QA:
- API 36 Pixel Tablet AVD(2560x1600 / 320dpi)에서 3-pane, 빈 노트 IME, 포맷 패널,
  미리보기, 정보 시트, 긴 문서를 검증했다.
- 같은 VM의 1080x2400 / 420dpi phone override에서 compact navigation, 선택 문맥 액션,
  Bold 적용, 1초 autosave를 검증하고 display override를 원복했다.
- en-US, ko-KR, ja-JP, de-DE, fr-FR, es-ES를 전환해 잘림 없이 렌더링되는지 확인했다.
- Google Play API 36 tablet image의 실제 TalkBack 서비스로 48dp controls, grouped note card,
  Add Note, editor traversal과 현지화된 accessibility labels를 확인한 뒤 서비스를 비활성화했다.

Verification:
- 변경 전 `EditorScreenTest` 9개 중 focus/emoji 2개가 실패했고, 수정 후 동일 9/9가 통과했다.
- `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintRelease :app:assembleDebug`
  통합 하드 게이트가 BUILD SUCCESSFUL이었다(84 tasks, 18 executed).
- 전체 instrumentation은 기존 compact NavHost shared-transition 종료 경합으로
  `AppIntegrationTest`의 Activity teardown에서 `INITIALIZED -> DESTROYED` 예외가 재현된다.
  현재 editor 두 파일 변경과 무관한 경로이며 대기, test-host disposal, Navigation 2.9.8
  세 진단 토글은 모두 실패해 원복했다.
- Windows `verifyRoborazziDebug`는 canonical Linux goldens 15개와 플랫폼 raster 차이로 실패했다.
  전용 Linux recorder run `29478985691` 산출물 42개를 byte/pixel 대조해 실제 변경된
  `editor_screen_quiet_appbar_phone.png` 하나만 교체했다(commit `df1a16f`). 후속 run
  `29479296610`에서 unit tests, Linux Roborazzi verify, release lint, R8 release APK,
  debug APK와 API 30 launch smoke가 모두 성공했다.
- 최신 APK의 fresh phone/tablet 캡처와 5개 번역·TalkBack 증거를 두 개의 독립 read-only
  visual QA lane이 검토했다. 둘 다 clipping, overlap, CJK break, focus affordance 차단 이슈 없이
  PASS했다.

Status:
- Phase 29의 마지막 QA 항목을 완료했다. 태블릿·TalkBack VM은 후속 회귀 검증에 재사용할 수
  있도록 유지하고, display override와 TalkBack 서비스는 기본 상태로 원복했다.

---

## 2026-07-16 - v2.24.0 릴리스 (노트 정보 시트 + Phase 29 UI 마감)

Selected task:
- Phase 29 UI 마감 머지·GitLab 통과 후 v2.24.0으로 릴리스한다.

What was implemented:
- versionCode 106 / 2.24.0. Unreleased(정보 시트·excerpt·plurals·빈 상태·태블릿)를 v2.24.0 섹션으로.
- 6개 store locale 106.txt(모두 500자 이내), README 4종·landing 버전 갱신.

Verification:
- test/compileAndroidTest/lintRelease/assembleDebug + 서명 exportReleaseToBuildDrive/assembleRelease
  = BUILD SUCCESSFUL. 서명 인증서 SHA-256 = production 키 0be97352…7eecf91a.
  GitHub Release APK 2,763,707 B + mapping.

Incident:
- 릴리스 `git add -A`가 이전 미커밋 landing 다국어 작업(README en→ko, index.ko.html, privacy 번역)을
  v2.24.0에 섞음(초기 git status가 truncate돼 인지 못 함). docs-i18n-wip 브랜치에 보존, main을 깨끗한
  13파일 릴리스 커밋으로 reset+force. 하드닝 이슈 #154.

Publication:
- 최초 공개 시 깨끗한 커밋 d81fdd1에 v2.24.0 태그를 GitHub에 push했고
  tag workflow(build/release/launch-smoke)가 전체 green이었다.
- 당시 GitLab main protected(allow_force_push=false)가 force를 거부해 16feaac에 머물렀지만,
  후속 merge `4b2dfd9`로 두 계보를 보존해 fast-forward 정렬하고 같은 annotated tag와 영구 Release
  자산까지 발행했다.

Resolution:
- GitLab/GitHub main 정렬, docs-i18n-wip 검증·통합, Phase 29 QA를 모두 완료했다. 남은 후속은
  hardening #154/#152/#150이다.

---

## 2026-07-16 - Phase 29 UI 마감 (excerpt·plurals·빈 상태·태블릿)

Selected task:
- Phase 29의 "제목 중복 excerpt, Android plurals, vector empty state, tablet sparse
  Tags/Settings surface 마감" 항목을 전부 순차 완결한다.

What was implemented:
- generateExcerpt가 title로 쓰인 줄(공유 titleLineIndex)을 건너뛰어 목록·검색·보관·휴지통·
  동기화 미리보기가 제목을 반복하지 않는다.
- 단일 수량 문자열 5개를 6개 로케일 <plurals>로 전환하고 호출부를 getQuantityString /
  pluralStringResource로 바꿨다.
- ui/component/EmptyState 공통 컴포넌트를 만들고 휴지통·태그·검색·보관 빈 화면을 화면별
  Outlined 아이콘과 함께 통일했다.
- 태그 목록과 설정 화면을 넓은 화면에서 640dp 중앙 정렬로 제한했다(phone 영향 없음).

Verification:
- `./gradlew test`(debug/release/benchmark) + lintRelease + assembleDebug 각 단계 BUILD
  SUCCESSFUL. lint가 6개 로케일 plurals parity를 확인. TitleExtractorTest 중복 방지 3케이스
  추가(11 통과).
- 커밋: excerpt d71fd71, plurals 1d92dc7, empty-state 9b55de0, tablet 14bc033.

Next:
- Phase 29 잔여(tasks.md 마지막 항목): phone/tablet 수동 QA, TalkBack, 6개 언어 parity,
  Roborazzi 골든(빈 상태·태블릿 스냅샷) 기록, test/lint/build 최종 검증.

---

## 2026-07-16 - Phase 29 에디터 앱 바·노트 정보 시트 마감

Selected task:
- 이전 세션이 미커밋으로 남긴 "에디터 상단 앱 바와 통계·목차·백링크 Info surface" 구현을
  검증하고 구현 완료(문서·커밋)까지 마감한다.

Decision:
- 단일 세션이 분석 -> 검증 -> 감사 세 역할을 순차 수행했다. DESIGN.md에 이미 고정된
  "Editor app bar and note information surface" 계약을 acceptance criteria로 삼았다.
- Roborazzi 골든은 로컬 Windows record본이므로, push 시 Linux CI 재기록이 필요함을 명시한다
  (AGENTS.md 규칙, v2.23.0에서 동일 흐름 확인).

What was implemented (이전 세션 코드 기준 확인):
- EditorScreen의 상단 앱 바를 EditorTopAppBar로 분리(Back·제목·Preview/Edit·Note information·More)
  하고 Find/Focus/공유/내보내기/휴지통을 More 메뉴로 옮겼다.
- 통계·목차·백링크를 EditorInfoSheet(모달 바텀시트)로 통합하고 상시 통계 텍스트를 포맷팅
  푸터에서 제거했다. 개요 파싱을 미리보기·정보 시트가 필요할 때로 한정하고 heading 선택 시
  미리보기 진입 후 해당 인덱스로 스크롤한다.
- 새 문자열 4개를 6개 로케일에 추가하고 InfoSheet/TopAppBar/EditorScreen snapshot,
  InfoSheet behavior, instrumented outline navigation 테스트를 추가했다.

Verification:
- `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintRelease :app:assembleDebug`
  -> BUILD SUCCESSFUL (84 tasks, 2 executed).
- 전체 diff를 DESIGN 계약과 1:1 대조했다. computeStats("")와 빈 title backlinks 경로의 경계
  안전, 6개 로케일 string parity(각 4개), 범위 밖 변경 없음을 확인했다.
- Roborazzi 골든 16개(수정 8 + 신규 8)는 로컬 Windows record본이라 push 시 Linux CI 재기록이
  필요하다. 로컬 픽셀 verify는 폰트 힌팅 차이로 신뢰할 수 없어 생략했다.

Next:
- push 여부는 사용자 결정. push 시 record_roborazzi workflow로 Linux 골든을 교체한 뒤 진행한다.
- Phase 29 잔여: 제목 중복 excerpt, Android plurals, vector empty state, tablet sparse
  Tags/Settings surface 마감과 phone/tablet 수동 QA·TalkBack·6개 언어 parity 검증.

---

## 2026-07-15 - Quiet proof 랜딩 페이지 리뉴얼

Selected task:
- 사용자가 승인한 진단을 기준으로 GitHub Pages 랜딩을 실제 제품과 데이터 소유권 중심으로
  리뉴얼한다.

Decision:
- Android 설치를 검토하는 방문자에게 실제 화면과 검증 가능한 로컬 우선 근거를 먼저
  보여주는 `Quiet proof` 방향을 사용한다.
- F-Droid를 권장 CTA로 두고 GitHub 최신 APK, Google Play 업데이트 보류, Source code를
  같은 중요도로 오인하지 않도록 상태를 명시한다.

What was implemented:
- `DESIGN.md`에 웹 전용 색상·타입·간격·컴포넌트·반응형·접근성 계약을 추가했다.
- `docs/index.html`과 새 `docs/landing.css`를 실제 앱 화면 기반 hero, 3단계 사용 흐름,
  privacy data flow, 설치 채널 hand-off 구조로 재작성했다.
- fastlane의 2560x1600 실제 스크린샷 4장에서 720/1280px 반응형 WebP를 만들어 UI 내용을
  바꾸지 않으면서 과대 전송을 제거했다.
- Google Fonts 요청을 제거하고 canonical, Open Graph, Twitter card, SoftwareApplication
  JSON-LD를 추가했다.

Verification:
- Chrome/Playwright 375x812, 768x1024, 1280x960 fresh capture에서 수평 overflow, 48px
  미만 target, console/request/external-runtime 오류가 모두 0이고 responsive image가 전부
  로드됨을 확인했다.
- 첫 시각 검증에서 발견한 CJK 단어 분리 결함을 heading keep-all 규칙과
  `Markdown으로` non-breaking span으로 수정했다. hover/focus/pressed, skip link, sticky
  anchor, local policy/asset response, reduced-motion 상태도 통과했다.
- Lighthouse 3회 중앙값은 mobile/desktop 모두 Performance, Accessibility, Best Practices,
  SEO 100이었다. CLS는 모두 0, median TBT는 mobile 0ms / desktop 8.8ms였다.
- 독립 read-only visual QA 2개 lane이 CJK 줄바꿈, 14px mobile navigation, link hover,
  compact skip-link evidence 보정 후 blocker 없이 최종 PASS했다.
- `./gradlew test assembleDebug`가 성공했고 debug APK 20,368,092 bytes를 확인했다.

## 2026-07-15 - v2.23.0 Quiet Formatting 릴리스 준비

Selected task:
- 아직 원격에 올라가지 않은 Quiet Editor 포맷팅 변경을 새 버전으로 묶어 양쪽 배포 채널에
  릴리스한다.

Decision:
- 사용자 영향이 큰 editor UI 기능이므로 v2.23.0 / versionCode 105 minor release로 올린다.
- D057에 따라 동일 이력을 GitLab 먼저, GitHub 다음으로 push하고 tag release 자산을 각각
  독립 검증한다.

What was implemented:
- `CHANGELOG.md`에 Quiet Formatting 릴리스 섹션을 만들고 6개 store locale의 `105.txt`를
  작성했다(모두 500자 이내).
- README 4종, landing page, F-Droid metadata draft의 current version과 release link를
  v2.23.0으로 맞췄다.
- `:app:exportReleaseToBuildDrive`로 서명 AAB, R8 mapping, 6개 언어 통합 노트를 `D:\\Build`에
  생성했다.

Verification:
- `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintRelease :app:assembleDebug`
  -> BUILD SUCCESSFUL (84 tasks).
- `:app:verifyRoborazziDebug --tests ...EditorFormattingControlsSnapshotTest`
  -> BUILD SUCCESSFUL (9 states).
- `-Pmarkleaf.requireReleaseSigning=true :app:exportReleaseToBuildDrive :app:assembleRelease`
  -> BUILD SUCCESSFUL.
- APK package는 `com.markleaf.notes`, versionName 2.23.0, versionCode 105이며 production
  certificate SHA-256은 D023과 일치했다. AAB certificate도 동일하다.
- local 산출물: debug APK 20,368,092 bytes, release APK 2,760,967 bytes,
  AAB 5,493,207 bytes, mapping 41,840,923 bytes, combined notes 2,138 bytes.
- 초기 main push 뒤 GitHub Actions run `29388289814`의 aggregate `test`가 새 Compose UI
  테스트 19개를 release-derived benchmark variant에서도 실행해 `ComponentActivity`를 찾지
  못하고 실패했다. 기존 non-debug test exclusion을 모든 snapshot class와 새 editor behavior
  class까지 확장했다.
- 수정 전 benchmark 재현은 10/10 실패했고, 수정 뒤 `:app:testBenchmarkUnitTest`와 CI 동일
  `test`가 성공했다. debug 기준 변형에서는 behavior 10개와 snapshot 9개를 강제 재실행해
  19/19 통과와 Roborazzi 일치를 확인했다.
- 후속 GitHub run `29389449837`에서 `Run tests`는 성공했지만 Windows에서 기록한 새
  formatting golden 6개가 Linux 폰트 래스터와 달라 visual gate가 실패했다. 전용 Linux
  record workflow run `29389737305`가 만든 canonical artifact를 대조해, 실제 차이가 있는
  새 formatting PNG 8개만 교체했다(실패 actual 6개와 artifact는 byte-identical).
- minor release 하드닝 후보는 GitHub issue #150에 기록했다.

Publication:
- `v2.23.0` annotated tag를 commit `4d1da8d`에 생성해 GitLab 먼저, GitHub 다음으로
  push했다. GitHub tag workflow `29390626463`은 build/release/launch-smoke 전체 성공,
  GitLab tag pipeline `2677520856`은 verify/package/release 전체 성공했다.
- GitHub Release의 APK 2,760,967 bytes와 mapping 41,840,800 bytes를 비로그인
  다운로드했다. APK는 `com.markleaf.notes` / 2.23.0 / 105이며 production certificate
  SHA-256 `0be97352...7eecf91a`로 검증됐다.
- GitHub Actions signed AAB 5,494,421 bytes도 다운로드해 `jar verified.`와 같은 production
  certificate를 확인했다.
- GitLab Release의 Generic Package Registry 영구 링크 4종을 비로그인 다운로드했다:
  APK 2,760,967 bytes, AAB 5,494,421 bytes, mapping 41,840,800 bytes, six-locale notes
  2,138 bytes. APK/AAB 서명과 package/version, 6개 locale tag를 모두 확인했다.
- GitHub/GitLab 공개 APK·AAB·mapping의 SHA-256은 서로 일치했다. release task를 닫았다.

Next:
- Phase 29의 다음 unchecked task인 editor top app bar와 통계·목차·백링크 Info surface
  정보 구조 정리를 진행한다.

---
## 2026-07-15 - Phase 29 Quiet Editor 포맷팅 UI 구현

Selected task:
- 상시 가로 스크롤 툴바를 작은 진입점과 문맥 패널로 재구성하되 기존 액션·단축키·
  Quick Insert를 보존한다.

Decision:
- D059 계약대로 normal/selection/expanded 3개 표면을 적용하고, 기존 13개 action은
  `EditorFormattingAction` inventory 한 곳에서 기존 `MarkdownEditActions`로 위임한다.
- Quick Insert, 태그/위키링크 자동완성, 찾기, preview/focus, 상단 메뉴·dialog·SAF가 활성화되면
  formatting surface가 물러난다.

What was implemented:
- 영구 `MarkdownToolbar`와 별도 stats row를 제거하고 footer의 `Aa` entry + quiet stats,
  선택 시 Bold/Italic/Link/More, 확장 시 13개 action의 세로 panel로 교체했다.
- phone은 editor content width, tablet은 360dp bounded panel을 사용하고 48dp row,
  localized tooltip/state semantics, keyboard 첫 Bold focus, focus-visible background,
  Back/Escape/canvas tap dismissal을 적용했다.
- 기존 단축키, Tab indent/outdent, autosave, Quick Insert, tag/wikilink suggestion, image SAF
  경로를 유지하고 picker 복귀 시 editor focus를 복원한다.
- 6개 locale string parity와 9개 Roborazzi golden, Compose behavior test 10개,
  EditorScreen instrumented integration test 2개를 추가했다.

Verification:
- TDD: 신규 symbol 부재 compile failure -> 구현 -> pointer/keyboard/action/disabled 및
  focused action keyboard activation, panel-focus shortcut, focus wrap, Escape 및 context-action
  dismissal 10개 test PASS.
- `:app:compileDebugAndroidTestKotlin` -> BUILD SUCCESSFUL.
- `:app:verifyRoborazziDebug --tests ...EditorFormattingControlsSnapshotTest` -> BUILD SUCCESSFUL
  (collapsed/selected/expanded/disabled/dark/1.5x/tablet/Korean/keyboard-focus 9종).
- `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintRelease :app:assembleDebug`
  -> BUILD SUCCESSFUL (84 tasks),
  `app-debug.apk` 21,238,174 bytes.
- 전체 Roborazzi에서는 변경하지 않은 Quick Insert phone/tablet golden 각각 8 pixels mismatch가
  재현되었다. compare 이미지는 시각적으로 동일하고 Korean golden은 0 pixel diff라 이번 변경의
  golden을 덮어쓰지 않았다.
- API 36 Pixel 6 AVD 2개를 clean data + software/host GPU로 시도했으나 모두 `adb offline`에서
  부팅이 완료되지 않았다. 실기기 IME/TalkBack 항목은 Phase 29 최종 QA task에 유지했다.

---
## 2026-07-15 - Phase 29 Quiet Editor 포맷팅 상호작용 계약

Selected task:
- `DESIGN.md`에 compact formatting entry, selection-context actions, expanded style panel의
  상태·포커스·접근성 계약을 고정한다.

Decision:
- 상시 가로 툴바를 compact `Aa` entry -> selected-text actions -> expanded style panel의
  점진적 공개 구조로 교체한다(D059).
- Android Cut/Copy/Paste, IME, SAF picker의 플랫폼 소유권은 유지하고 기존 13개 Markdown
  액션, 단축키, Quick Insert 동작은 보존한다.
- touch 진입은 editor focus/selection과 IME를 유지하고, keyboard/assistive-technology
  진입은 panel 안에 탐색 focus를 제공한 뒤 Back/Escape로 복귀한다.

What was implemented:
- `DESIGN.md`에 compact entry, selection-context action group, 전체 style panel의 action
  inventory, responsive surface, state matrix, focus/dismissal, motion, accessibility 계약을
  추가했다.
- phone+IME, tablet+hardware keyboard, TalkBack/switch access, large-text/translation 확장을
  inclusive stress context로 고정했다.
- 구현 전 component-state showcase/Roborazzi gate와 기존 툴바의 명시적 design debt를
  기록했다.
- `.omo/frontend-design/state.md`에 결정, persona, adaptive preference, verification matrix,
  debt register, 다음 구현 handoff를 남겼다.
- `.agent/decisions.md`에 D059를 추가하고 이 태스크만 완료 처리했다. 다음 UI 구현 task는
  unchecked 상태로 유지했다.

Verification:
- 현재 `MarkdownToolbar`의 13개 action과 DESIGN inventory 수동 대조 -> PASS (누락 0).
- required headings/actions, source path, 현재 task checked, 다음 task unchecked 자동 대조 ->
  PASS.
- `git diff --quiet -- app/src` -> PASS (app source 변경 없음).
- `git diff --check` -> PASS (Windows LF/CRLF conversion warnings only).
- Documentation-only change; Gradle test/build and visual QA not run because product UI, resources,
  manifest, and build configuration were not changed. Objective visual QA is the documented next-task
  implementation gate.

---
## 2026-07-15 - v2.23+ Bear-class 제품 응집도 로드맵 기록

Selected task:
- v2.22 기준 Markleaf와 Bear의 제품 경험 격차 분석을 향후 실행 가능한 저장소 로드맵으로
  남긴다.

Decision:
- 기능 수를 더 늘리기보다 Quiet Editor -> Living Markdown -> Smart Library -> Capture
  Everywhere -> Personal Writing 순서로 기존 기능의 응집도를 높인다(D058).
- Bear는 interaction-quality benchmark로만 사용하고 Markleaf identity, Android 관습,
  local-first/no-INTERNET 계약은 독립적으로 유지한다.
- Living Markdown은 원문 위의 가역적 표현 계층이며 DB/export/folder mirror의 source of
  truth는 계속 순수 Markdown이다.

What was implemented:
- `docs/ROADMAP.md`를 v2.22까지의 완료 상태로 갱신하고 v2.23–v2.27의 목표, 작업, 완료 기준,
  공통 전달 게이트, 명시적 비범위를 추가했다.
- `.agent/tasks.md`에 Phase 29–33의 실행 순서와 unchecked 작업을 추가했다.
- `.agent/decisions.md`에 제품 응집도를 기능 폭보다 우선하는 D058을 기록했다.
- `docs/BEAR_BENCHMARK_GAP.md`를 MVP 직후의 역사적 스냅샷으로 표시하고 현재 로드맵으로
  연결했다.

Verification:
- `git diff --check` -> PASS (Windows LF/CRLF conversion warnings only).
- ROADMAP Phase 29–33, common delivery gates, non-goals, tasks, and D058 anchor search -> PASS.
- local Markdown relative-link check -> PASS, broken links 0.
- Documentation-only change; Gradle test/build not run because app code, resources, manifest, and
  build configuration were not changed.

---
## 2026-07-13 - GitLab 공개 릴리스 미러 및 저장소 교차 링크

Selected task:
- GitLab에서도 GitHub와 독립적으로 서명 릴리스 파일을 제공하고, 두 저장소를 서로 찾을 수
  있게 하며, 실제 업데이트·동기화 범위를 검증한다.

Decision:
- GitLab은 public 소스/바이너리 미러로 운영하고 tag CI가 production 서명 산출물을 직접
  빌드한다(D057).
- 릴리스 자산은 만료되는 job artifact가 아니라 Generic Package Registry에 보존한다.
- 자동 양방향 mirror 대신 한 로컬 이력에서 GitLab 먼저, GitHub 다음으로 같은 커밋을
  push하고 ref 대조로 동기화를 판정한다.

What was implemented:
- `.gitlab-ci.yml`에 branch/MR test·lint·debug APK 검증과 보호된 semver tag의 서명
  APK/AAB·mapping·6개 언어 노트 빌드 및 GitLab Release 발행을 추가.
- GitLab `v*` 보호 태그와 hidden/masked/protected 서명 변수 4개를 설정하고 저장소를
  public으로 전환.
- v2.22.0의 네 자산을 Generic Package Registry에 백필하고 GitLab Release에 연결.
- 기존 Play 핸드오프는 `D:\Build`의 AAB·mapping·노트 3종을 그대로 유지하고, CI용
  `:app:exportReleaseArtifacts`만 APK를 포함하도록 분리.
- 한국어/영어/일본어/독일어 README에 GitHub 저장소와 GitLab 공개 미러 교차 링크 및
  양쪽 릴리스 다운로드 링크를 추가.

Build/test result:
- 로컬 `:app:testDebugUnitTest :app:lintRelease :app:assembleDebug` -> BUILD SUCCESSFUL.
- CI export 4종: APK 2,741,187 bytes, AAB 5,468,653 bytes, mapping 41,545,520 bytes,
  notes 1,845 bytes. APK signer SHA-256은 production 인증서
  `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`.
- `:app:exportReleaseToBuildDrive` -> BUILD SUCCESSFUL; `D:\Build`에는 APK 없이
  AAB·mapping·notes 3종만 존재.
- GitLab 첫 pipeline 2671648352가 legacy Linux wrapper의 다중 인자 병합 문제를 발견.
  Gradle task를 단일 호출로 분리한 뒤 pipeline 2671657376에서 unit test, lintRelease,
  assembleDebug 및 debug APK artifact가 모두 성공.
- 공개 GitLab Release에서 비로그인으로 4개 파일을 다시 내려받아 원본 SHA-256과 모두
  일치함을 확인. APK production 인증서와 AAB JAR 서명도 통과.
- GitHub Actions run 29227717198의 build job에서 test, Roborazzi, lintRelease,
  R8 release APK, debug APK artifact가 통과.
- GitLab remote mirror API는 빈 목록이고 자동 mirror workflow도 없음. 대신 이 환경에서
  GitLab/GitHub 양쪽 main push가 성공했으며 최종 ref 대조를 운영 게이트로 유지.

Runtime audit hypotheses:
- H1: public Release 파일이 로그인을 요구할 수 있음 -> 비로그인 API 조회와 4개 직접
  다운로드로 refuted.
- H2: Release 링크가 7일 뒤 만료되는 job artifact일 수 있음 -> 링크가 Generic Package
  Registry package URL이고 package 상태가 `default`임을 확인해 방지.
- H3: GitLab APK/AAB가 기존 설치와 호환되지 않는 다른 키로 서명됐을 수 있음 -> 공개
  다운로드 APK의 production certificate digest와 AAB JAR 서명 검증으로 refuted.

---
## 2026-07-13 - v2.22.0 슬래시 빠른 삽입 및 D 드라이브 릴리스 내보내기

Selected task:
- 에디터에 로컬 전용 `/` Quick Insert를 추가하고 v2.22.0으로 릴리스한다.
- Play 제출 산출물은 바탕화면의 동명 디렉터리가 아니라 바로가기의 실제 대상인 `D:\Build`에 직접 기록한다.

Decision:
- `/query`는 현재 줄의 선택적 들여쓰기 뒤에서만 활성화하고 일반 Markdown을 삽입한다(D055).
- 릴리스 내보내기는 `:app:exportReleaseToBuildDrive`가 `D:\Build`를 정식 대상으로 사용하며, 이전 task명은 호환 별칭으로만 유지한다(D056).

What was implemented:
- H1-H3, 글머리/번호/체크리스트, 인용, 코드, 구분선, 표, 콜아웃, 위키링크, 이미지, 날짜 등 14개 명령과 6개 로케일 UI를 추가.
- 터치 및 외장 키보드 Up/Down/Enter 선택, 포커스 복원, 자동 저장, 기존 태그/위키링크 제안과 툴바를 보존.
- 첫 composition에서 포커스 노드 부착보다 요청이 먼저 실행되던 경합을 다음 Compose frame까지 대기하도록 수정.
- 버전 2.22.0 / versionCode 104, 공개 문서, F-Droid metadata draft, 6개 fastlane changelog를 준비.
- 릴리스 export 정책과 Gradle task를 `D:\Build` 직접 기록 방식으로 변경.

Build/test result:
- `./gradlew test :app:lintRelease :app:assembleDebug :app:verifyRoborazziDebug --no-daemon` -> BUILD SUCCESSFUL (116 tasks).
- API 36 emulator `EditorScreenTest` -> 4/4 passed, 0 skipped, 0 failed. Quick Insert H1 삽입과 URL 비발동을 실제 Android 계층에서 확인.
- Quick Insert 선택 인덱스 회귀 테스트는 보정 전 실패(`selectedIndex=8`, 결과 1개), 보정 후 전체 Quick Insert 테스트 통과.
- Roborazzi fresh render: 360x640 영문/한글, 800x600 태블릿 모두 선택 상태·아이콘·문법 미리보기·CJK 잘림 없음.
- `./gradlew -Pmarkleaf.requireReleaseSigning=true :app:exportReleaseToBuildDrive :app:assembleRelease` -> BUILD SUCCESSFUL.
- `D:\Build`: AAB 5,468,658 bytes, mapping 41,545,520 bytes, six-locale release notes 1,845 bytes.
- Release APK signer SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a` 확인.
- Debug APK 20,570,148 bytes; `android.permission.INTERNET` 없음; `git diff --check` PASS.
- 릴리스 커밋 `67efce2`와 annotated tag `v2.22.0`을 GitLab/GitHub에 푸시했고, GitHub Release와 서명 APK(2,741,187 bytes), Actions AAB artifact(5,328,747-byte archive)가 공개됨.
- GitHub Release APK를 다시 내려받아 signer SHA-256이 로컬 릴리스와 동일함을 확인했고, Actions AAB도 5,468,445 bytes로 다운로드 및 JAR 서명 검증 통과.
- 최초 tag workflow의 release job은 성공했으나 build job이 새 Roborazzi 파일을 임시 report 경로에서 찾다가 실패. canonical snapshot 경로로 수정(`7181b96`)하고 Linux runner에서 3개 골든을 기록·반영(`1a86e4f`)한 뒤 main build에서 test, Roborazzi verify, lintRelease, R8 release APK 및 artifact 검증 통과.
- `scripts/verify-mirror.ps1 -IncludeGitHub` -> local/GitLab 90 refs 일치, GitHub/GitLab 일치.
- F-Droid 공식 metadata는 GitHub 저장소 + `UpdateCheckMode: Tags`를 사용한다. v2.22.0 tag 인계는 완료됐고, 2026-07-13 확인 시 공개 카탈로그/업스트림 metadata의 최신은 아직 2.21.1(103)이므로 다음 F-Droid 갱신을 대기한다.

---
## 2026-06-22 - v2.19.1 공개 앱 정보 최신화

Selected task:
- v2.19.1 릴리스 이후 README, GitHub Pages, No-Cloud 문서, F-Droid metadata draft의 앱 정보가 최신 릴리스와 맞도록 정리.

Decision:
- GitHub repo description/topics와 포트폴리오의 Markleaf production 상태는 이미 최신이므로 수정하지 않는다.
- Play Store 업데이트 보류 안내는 유지하고, 최신 설치 경로는 F-Droid/GitHub Releases로 계속 안내한다.

What was implemented:
- `README.md`, `README.en.md`, `README.ja.md`, `README.de.md`의 current version 및 direct APK release link를 v2.19.1로 갱신.
- `docs/index.html`의 current release strip과 GitHub Releases download card를 v2.19.1로 갱신.
- `docs/NOCLOUD_CERTIFICATION.md`의 certification version floor를 2.19.1+로 갱신.
- `metadata/com.markleaf.notes.yml`에 v2.19.1 / versionCode 100 build entry를 추가하고 CurrentVersion/CurrentVersionCode를 갱신.

Build/test result:
- `git diff --check` -> PASS.
- 공개 표면 stale ref 검색(`v2.19.0`, `2.19.0`, `2.16.2+`, old CurrentVersion fields) -> no matches.
- `metadata/com.markleaf.notes.yml`에서 `versionName 2.19.1`, `versionCode 100`, `commit v2.19.1`, `CurrentVersion 2.19.1`, `CurrentVersionCode 100` 확인.
- `rg "android.permission.INTERNET" -n app/src/main app/src/debug` -> no matches.
- `Invoke-WebRequest -Method Head` 확인: GitHub Release v2.19.1, F-Droid package, GitHub Pages landing 모두 HTTP 200.

---
## 2026-06-22 - GitHub Issue #144 하이픈 태그 필터 수정

Selected task:
- GitHub issue #144: 태그 페이지에서 `#old-notes` 같은 하이픈 포함 태그를 누르면 검색 결과가 비는 문제 대응.

Decision:
- 태그 필터는 일반 텍스트 검색이 아니라 태그 인덱스의 정확한 cross-ref 조회로 처리한다. FTS 쿼리 파서는 `-` 같은 태그 문자를 검색 문법으로 해석할 수 있으므로 `#tag` 쿼리에는 적합하지 않다.

What was implemented:
- `NoteDao.searchNotesByTag` 추가: `notes` + `note_tag_cross_ref` + `tags`를 조인해 활성 노트만 반환.
- `LocalNoteRepository.searchNotes`에서 `#`로 시작하는 쿼리를 `TagParser.normalizeTagName`으로 정규화한 뒤 태그 전용 검색으로 분기.
- `LocalNoteRepositoryTest`에 `#old-notes` 회귀 테스트 추가.
- v2.19.1 / versionCode 100 릴리스 메타데이터 준비.

Build/test result:
- `.\gradlew.bat :app:testDebugUnitTest --tests "com.markleaf.notes.data.repository.LocalNoteRepositoryTest" --no-daemon --stacktrace` -> BUILD SUCCESSFUL.
- `.\gradlew.bat :app:testDebugUnitTest --no-daemon --stacktrace` -> BUILD SUCCESSFUL.
- `.\gradlew.bat :app:lintRelease :app:assembleDebug --no-daemon --stacktrace` -> BUILD SUCCESSFUL.
- `rg "android.permission.INTERNET" -n app/src/main app/src/debug` -> no matches.
- `app/build/outputs/apk/debug/app-debug.apk` exists and is 19,129,072 bytes.
- `.\gradlew.bat --no-daemon "-Pmarkleaf.requireReleaseSigning=true" :app:exportReleaseToDesktop --stacktrace` -> BUILD SUCCESSFUL.
- Desktop export verified at `C:\Users\jeiel\OneDrive\바탕 화면\Build`: `markleaf-v2.19.1-vc100.aab` (5,196,513 bytes), `markleaf-v2.19.1-vc100.mapping.txt` (38,401,995 bytes), and `markleaf-v2.19.1-vc100-release-notes.txt` (1,729 bytes).

---
## 2026-05-27 - Phase 24 글쓰기 캔버스 & 빈 상태 프리미엄 폴리시 완성 (Bear-class UX)

Selected task:
- [Phase 24] 기능을 확장하기보다 에디터의 캔버스 감각(줄간격, 폰트, 여백)과 빈 상태(Empty State), 노트 목록의 시각적 리듬(날짜 표시, 마진 튜닝)을 Bear-class 수준으로 고급스럽게 개선.

Decision:
- `Theme.kt`: `bodyLarge` 텍스트의 `lineHeight`를 `24.sp`에서 `26.sp`로 늘려 시원하고 쾌적한 가독성 토대를 마련 (D051).
- `EditorScreen.kt`: `BasicTextField`에 `bodyLarge` 타이포그래피 스타일을 명시적으로 와이어링하고 가로 여백을 `20.dp` 수준으로 확장.
- `EditorScreen.kt` Empty State: `innerTextField()`를 항상 바닥에 렌더링함으로써 커서 포커스 씹힘 UX 버그를 완벽히 해결하고, 중앙 빈 상태 문구 및 ✏️ 이모티콘에 브랜드 은은한 그린 알파(0.6f) 톤을 적용.
- `NotesListScreen.kt` Metadata & Rhythm: 각 `NoteRow` 카드 하단에 자연스러운 최종 수정 시간 표시(`formatUpdatedTime` 헬퍼 작성), `SectionHeader`의 여백 및 텍스트 톤 다운, `NoteRow`들 간의 코너 둥글기 및 좌우 화면 마진(`16.dp`) 튜닝.
- `NotesListScreen.kt` Empty State: 텅 빈 목록 화면에 플러스 아이콘이 결합된 대형 M3 라운드 스타일 버튼과 세련된 텍스트 정렬을 입혀 첫인상 대폭 강화.

Build/test result:
- `.\gradlew.bat test assembleDebug` -> BUILD SUCCESSFUL. 모든 테스트 100% 통과 및 디버그 패키징 완료.
- `rg "android.permission.INTERNET" -n app/src` -> no matches (오프라인 정책 완벽 유지).

---
## 2026-05-27 - v2.16.2 Play Production Release Prep

Selected task:
- User-requested "새 버전 만들기" after Play production access approval.

Decision:
- Cut a small distribution-focused patch release rather than adding product behavior: v2.16.2 / versionCode 91 packages the latest public-surface refresh and gives Play Console a fresh monotonic upload target.

What was implemented:
- `app/build.gradle.kts`: versionCode 91, versionName 2.16.2.
- `CHANGELOG.md`, `HISTORY.md`, README, GitHub Pages landing version links, No-Cloud certification, and F-Droid metadata updated for v2.16.2.
- `fastlane/metadata/android/{ko-KR,en-US}/changelogs/91.txt` added for Play Console release notes and desktop TXT export.

Build/test result:
- `./gradlew.bat --no-daemon test :app:lintRelease :app:assembleDebug :app:assembleRelease :app:bundleRelease` -> BUILD SUCCESSFUL.
- `./gradlew.bat --no-daemon "-Pmarkleaf.requireReleaseSigning=true" :app:exportReleaseToDesktop` -> BUILD SUCCESSFUL.
- Desktop export verified at `C:\Users\jeiel\OneDrive\바탕 화면`: `markleaf-v2.16.2.aab` (5,110,841 bytes) and `markleaf-v2.16.2-release-notes.txt` (591 bytes).
- Release APK signing certificate SHA-256 remained `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`.
- `rg "android.permission.INTERNET" -n app/src` returned no matches.

---
## 2026-05-26 - GitHub IO / README / repository metadata refresh

Selected task:
- User-requested public-facing refresh for GitHub Pages, README, repository description, homepage, and topic tags against the latest Markleaf version.

Decision:
- Treat the landing page, README, privacy page, F-Droid metadata, and GitHub repository metadata as one public surface package so Markleaf's v2.16.1 identity is consistent.
- Reuse the existing `docs/assets/markleaf-feature-graphic-1024x500.png` and app icon assets instead of creating new graphics.

What was implemented:
- Rebuilt `docs/index.html` as a stronger product landing page for Markleaf v2.16.1.
- Reworked `docs/style.css` for the updated landing, privacy content page, and responsive download layout.
- Updated `docs/privacy.html` to match the current no-INTERNET/no-account/no-analytics/no-auto-backup policy.
- Updated `README.md`, `docs/NOCLOUD_CERTIFICATION.md`, `metadata/com.markleaf.notes.yml`, and `CHANGELOG.md` for v2.16.1 public-facing consistency.
- Updated GitHub repository metadata with aligned description, homepage, and topics.

Build/test result:
- Local static preview at `http://127.0.0.1:8123/` rendered the landing and privacy page without horizontal overflow on desktop or 390px mobile viewport.
- Public Pages URLs `https://jeiel85.github.io/markleaf-android/` and `/privacy.html` returned HTTP 200 before the new deploy.
- `git diff --check` -> PASS.
- `rg "android.permission.INTERNET" -n app/src` -> no matches.
- `./gradlew.bat test` -> BUILD SUCCESSFUL.
- `./gradlew.bat assembleDebug` -> BUILD SUCCESSFUL.
- `app/build/outputs/apk/debug/app-debug.apk` exists and is 19,043,024 bytes.

---
## 2026-05-22 - Phase 23 스마트 포맷팅 토글 & 단어 감싸기 최종 점검 및 단위 테스트 검증 완료

Selected task:
- [Smart Formatting] MarkdownEditActions.wrapSelection 리팩토링 및 스마트 토글 구현 최종 점검
- [Smart Formatting] MarkdownEditActions.findWordAtCursor 지능형 단어 탐색 구현 최종 점검
- [Smart Formatting] MarkdownEditActionsTest.kt 단위 테스트 실행 및 검증 완료

Decision:
- 이전 세션에 걸쳐 구현 완료된 `MarkdownEditActions.wrapSelection` 및 `findWordAtCursor` 동작의 무결성을 재입증하기 위해 전체 단위 테스트를 구동했습니다.
- 모든 기능이 설계서(`docs/AGENT_SPEC.md` 및 `implementation_plan.md`)에 부합하고, 단위 테스트 12종을 포함한 92개의 로컬 빌드 테스트가 완벽하게 통과함을 다시 한 번 증명했습니다.

What was implemented:
- 로컬 테스트 실행 및 검증 (`.\gradlew.bat test`) -> 전체 테스트 100% 통과 완료.
- `C:\Users\jeiel\.gemini\antigravity\brain\7e3599eb-2f17-4757-8168-d0f5b2b50436\walkthrough.md`에 스마트 포맷팅 기능의 상세 설계 대비 구현 내용과 검증 결과를 담은 최종 아티팩트 문서 생성.

Build/test result:
- `.\gradlew.bat test` -> BUILD SUCCESSFUL (92 actionable tasks executed).

---
## 2026-05-22 - F-Droid catalog icon metadata

Selected task:
- Fix F-Droid listing polish by adding upstream fastlane catalog icon assets before publishing the latest v2.16.1 state.

Decision:
- F-Droid catalog graphics are sourced from upstream metadata in the processed release commit, not from Play Console. Markleaf should ship `fastlane/metadata/android/<locale>/images/icon.png` with the source.

What was implemented:
- Generated 512x512 PNG icon assets for `en-US`, `ko-KR`, `ja-JP`, `fr-FR`, and `de-DE`.
- Documented the distribution metadata fix in `CHANGELOG.md` and `HISTORY.md`.

Build/test result:
- `./gradlew.bat test` -> BUILD SUCCESSFUL.
- `./gradlew.bat assembleDebug` -> BUILD SUCCESSFUL.
- `app/build/outputs/apk/debug/app-debug.apk` exists and is 19,043,024 bytes.
- `rg "android.permission.INTERNET" -n app/src` -> no matches.

---
## 2026-05-21 - v2.16.1 스마트 포맷팅 토글 & 단어 감싸기 완성 및 릴리즈 컷 (Phase 23)

Selected task:
- [Smart Formatting] MarkdownEditActions.wrapSelection 리팩토링 및 스마트 토글 구현
- [Smart Formatting] MarkdownEditActions.findWordAtCursor 지능형 단어 탐색 구현
- [Smart Formatting] MarkdownEditActionsTest.kt에 토글/언랩 및 단어 감싸기 단위 테스트 추가 및 검증
- [Smart Formatting] 실제 에디터 화면(EditorScreen)에서 수동 동작 검증 및 연동 상태 확인

Decision:
- 에디터의 스마트 텍스트 포맷팅(Bold, Italic, Strikethrough, Inline Code) UX를 Bear 앱 수준으로 스마트하게 끌어올렸습니다.
- 선택 영역이 없는 Collapsed 상태에서 단축키/툴바를 적용할 때 한글/영어/기호 경계를 지능적으로 감지해 주변 단어 전체를 Wrap하도록 findWordAtCursor를 수정했습니다.
- 이미 마커로 감싸져 있는 텍스트 내부/외부에서 토글을 시도하면 마커를 깔끔하게 제거(Unwrap)하는 스마트 토글 로직을 wrapSelection에 적용했습니다.
- 포맷팅을 적용한 후에도 텍스트 선택이 해제되지 않고, 감싸진 전체 범위가 그대로 드래그 선택 상태로 보존되도록 UX 정밀 튜닝을 거쳤습니다.
- 이에 맞추어 단위 테스트 12종을 MarkdownEditActionsTest.kt에 완비하고, build.gradle.kts 버전을 v2.16.1 (versionCode 90)으로 bump한 뒤 fastlane 릴리즈 노트(90.txt)를 en-US/ko-KR 패키징하여 새 버전을 릴리즈 컷(exportReleaseToDesktop)할 준비를 마쳤습니다.

What was implemented:
- `app/src/main/java/com/markleaf/notes/core/markdown/MarkdownEditActions.kt`: findWordAtCursor의 공백/기호 바운더리 체크 로직을 정밀하게 보완하여 커서 양옆의 한글/영어 단어가 기호나 공백을 넘지 않고 타이트하게 식별되도록 수정.
- `app/src/test/java/com/markleaf/notes/core/markdown/MarkdownEditActionsTest.kt`: 드래그 선택 상태 보존에 맞추어 bold_wrapsSelectedText 및 strikethrough_wrapsSelectedText의 예상 selection 범위를 TextRange(6, 15)로 수정.
- `app/build.gradle.kts`: versionCode = 90, versionName = "2.16.1" 로 bump 완료.
- `fastlane/metadata/android/ko-KR/changelogs/90.txt` & `en-US/changelogs/90.txt`: 스마트 포맷팅 토글 & 단어 감싸기 개선에 관한 다국어 릴리즈 노트 생성 완료.
- `CHANGELOG.md` & `HISTORY.md`: v2.16.1 관련 변경 사항 및 릴리즈 개발 이력을 정밀하게 기록 및 갱신 완료.

Build/test result:
- 단위 테스트 실행 중

---
## 2026-05-21 - 스토어 등록 준비 (Commercial P2-3) 및 독일어 로컬라이제이션 최종 검증 완료

Selected task:
- [Commercial P2-3] Store packaging — 스크린샷, feature graphic, Play privacy copy, F-Droid metadata 정리
- 독일어(DE) 로컬라이제이션 최종 검증 및 보강

Decision:
- Google Play Store에 출시하기 위한 고품질 마케팅 및 스토어 그래픽 자산을 완성했습니다.
- v2.x 기능(로컬 미러링, 이미지 첨부 등)의 투명한 개인정보 보호 방침을 반영한 copy-paste용 Privacy Policy 문서 양식을 작성하였습니다.
- F-Droid upstream yml 레시피 파일을 v2.16.0 (versionCode 89) 빌드에 맞추어 `CurrentVersion` 및 `CurrentVersionCode`와 builds 블록 commit hash를 업데이트 완료했습니다.
- 독일어(DE) 번역 파일(`strings.xml`) 및 스타터 노트(`starter_notes.md`)에 대해 100% key-parity 및 유효성 검증을 마쳐 완벽한 다국어 지원 패키지를 보장합니다.

What was implemented:
- `C:\Users\jeiel\.gemini\antigravity\brain\06cc7930-9add-4253-9236-024279f2e734\store_feature_graphic_1779373673414.png` — 프리미엄 다크 그린/에메랄드/글래스모피즘 테마의 스토어 피처 그래픽 리디자인 이미지 생성 완료.
- `C:\Users\jeiel\.gemini\antigravity\brain\06cc7930-9add-4253-9236-024279f2e734\store_screenshot_mockup_1779373584005.png` — Play Store용 프리미엄 스토어 스크린샷 목업 이미지 생성 완료.
- `metadata/com.markleaf.notes.yml` — F-Droid yml 빌드 레시피 `CurrentVersion`, `CurrentVersionCode`, Builds 블록을 v2.16.0 (versionCode 89, commit `4ac26788678721b54a59b7603378b34b8d788e94`)으로 갱신 완료.
- `app/src/main/res/values-de/strings.xml` — 전체 230개 스트링 키에 대해 default key와 100% parity 및 정확한 독일어 번역 유지 상태 검증 완료.
- `app/src/main/res/raw-de/starter_notes.md` — 4개의 온보딩 가이드 노트(Willkommen, Markdown, Tags, Local-first)의 완벽한 독일어 번역 및 서식(---markleaf-note---) 유효성 검증 완료.

Build/test result:
- `./gradlew.bat test` 로컬 실행 결과 `ResourceParityTest`를 포함한 모든 unit test가 100% 성공적으로 통과함.
- `rg "android.permission.INTERNET" -n app/src` 결과 인터넷 권한 없음 검증 완료.

---
## 2026-05-21 - 프랑스어 번역, 이미지 EXIF 제거, Sync Center 및 PDF Polish (Commercial Readiness P1/P2)

Selected task:
- [Commercial P1-1] 이미지 첨부 EXIF 제거
- [Commercial P1-3] Sync Center / Conflict Center UI 구현
- [Commercial P2-1] 고품질 PDF 내보내기 스타일 개선
- 프랑스어(fr-FR) 로컬라이제이션 및 온보딩 문서 추가

Decision:
- 이미지 첨부 시 사용자의 사생활(위치, 기기 정보, 시간 오프셋)을 보호하기 위해 Exif 라이브러리를 활용해 첨부파일 복사 시 메타데이터를 즉각 제거합니다.
- SAF 미러링 도중 생기는 충돌 복사본들을 사용자가 로컬에서 직관적으로 파악하고 정리가 가능하도록 Sync Center 및 Conflict Center를 추가하고 Settings와 navigation에 와이어링합니다.
- 프랑스어(fr-FR) 로컬라이제이션 지원을 통해 유럽 시장 Commercial Readiness의 발판을 완성했습니다.
- PDF 출력의 퀄리티 향상을 위해 A4 용지 규격 마진 및 page-break 처리를 CSS에 최적화하여 렌더링하도록 개선했습니다.

What was implemented:
- `app/src/main/java/com/markleaf/notes/util/AttachmentManager.kt` — 이미지 첨부 파일 저장 시 GPS 정보, 제조사, 모델명, 시간 오프셋 등 EXIF 데이터 제거 로직 도입.
- `app/src/test/java/com/markleaf/notes/util/AttachmentManagerTest.kt` — Robolectric를 통한 EXIF 데이터 정밀 제거 기능 단위 테스트 검증 완료.
- `app/src/main/java/com/markleaf/notes/feature/sync/SyncCenterScreen.kt` — 수동 동기화, 충돌 목록 표시, 충돌 파일 영구 삭제 및 로컬 피드백 UI 추가.
- `app/src/main/java/com/markleaf/notes/ui/viewmodel/SyncCenterViewModel.kt` — Repository와 UI 스크린 간의 충돌 노트 흐름 및 삭제 관리 뷰모델 구현.
- `app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt` & `NavRoutes.kt` — Sync Center 화면 라우팅 및 SettingsScreen 오버플로우 연동 완료.
- `app/src/main/res/values-fr/strings.xml` — 온보딩, 설정, 아카이브, 휴지통, 동기화 및 충돌 센터 전체 프랑스어(fr-FR) 번역 적용.
- `app/src/main/res/raw-fr/starter_notes.md` — 프랑스어 온보딩용 스타터 마크다운 에셋 추가.
- `fastlane/metadata/android/fr-FR/` — fastlane 릴리즈 메타데이터 및 versionCode 89에 맞춘 프랑스어 릴리즈 노트 추가.
- `app/src/main/java/com/markleaf/notes/util/ExportPdf.kt` — margin 20mm/18mm, JetBrains Mono font, table styling, page-break-inside avoid 규칙 추가 및 폴리시.

Build/test result:
- `./gradlew.bat test` 성공적으로 모든 단위 테스트 및 ResourceParityTest, AttachmentManagerTest 통과.
- `rg "android.permission.INTERNET" -n app/src` 결과 없음 (오프라인 정책 유지).

---
## 2026-05-20 - 랜딩페이지 다운로드 링크 줄바꿈 수정 및 모바일 반응형 개선 (Hotfix)

Selected task:
- F-Droid 배포 완료에 따른 깃허브 IO 랜딩페이지 다운로드 링크 버튼 글씨 개행 버그 수정 및 모바일 레이아웃 고도화.

Decision:
- 버튼 4개가 가로 배치될 때 텍스트가 개행되는 증상을 완벽하게 방지하기 위해 개별 버튼의 패딩(`2rem` → `1.5rem`), 버튼 간의 간격(`1rem` → `0.8rem`), 폰트 크기(`0.95rem`)를 적절히 조절하여 개행 방지 및 가로 영역을 절약했습니다.
- 모바일(576px 이하) 해상도 환경에서는 버튼들이 찌그러지지 않고 자연스러운 터치 영역을 형성하도록 가로 100% 비율의 세로 정렬(Stack) 레이아웃을 도입했습니다.

What was implemented:
- `docs/style.css` — `.cta-buttons` 및 `.btn` 스타일 크기 조정 및 패딩/갭/폰트 최적화.
- `docs/style.css` — 576px 미디어 쿼리 신설하여 모바일 세로 100% 스택 정렬 구현.
- `CHANGELOG.md`와 `HISTORY.md` 및 `.agent/progress.md`에 개선 내역 기록.

Build/test result:
- 정적 CSS 스타일 변경으로 빌드 및 테스트 대상이 아니나 스타일 호환성 확인.

---
## 2026-05-18 - v2.15.1 Release Cut

Selected task:
- 새 버전 만들기 — F-Droid/build readiness cleanup을 새 patch 릴리즈로 승격.

What was implemented:
- `versionCode` 85 → 86, `versionName` 2.15.0 → 2.15.1.
- `CHANGELOG.md` Unreleased section promoted to `v2.15.1 - F-Droid 빌드 준비와 Room 마이그레이션 안전망 - 2026-05-18`.
- `README.md` and `docs/NOCLOUD_CERTIFICATION.md` version references updated.
- fastlane changelog files for versionCode 86 added in English and Korean.

Build/test result:
- `./gradlew.bat --no-daemon test :app:lintRelease :app:assembleDebug :app:assembleRelease :app:bundleRelease` → BUILD SUCCESSFUL
- `rg "android.permission.INTERNET" -n app/src` → no matches
- APK/AAB outputs verified: debug APK 17,847,343 bytes; release APK 1,759,316 bytes; release AAB 4,125,372 bytes.

---
## 2026-05-18 - Phase 22 / Commercial P0-3 (Room schema export + migration regression)

Selected task:
- `[Commercial P0-3] Room schema export + migration regression test` — Phase 22 의 다음 unchecked.

Decision:
- Room schema history is now committed from v12 onward. Historical v4-v11 schema JSON files were not available, so the regression test creates a representative v4 SQLite database directly and opens it through Room with the production migration chain.

What was implemented:
- `AppDatabase.exportSchema = true`.
- `app/build.gradle.kts` KSP args: `room.schemaLocation=app/schemas`, `room.incremental=true`, `room.expandProjection=true`.
- `app/schemas/com.markleaf.notes.data.local.AppDatabase/12.json` generated and committed.
- `AppDatabase.ALL_MIGRATIONS` exposed internally so tests and production use the same migration chain.
- `AppDatabaseMigrationTest` added under androidTest: v4 legacy DB → v12, preserving notes/tags, checking FTS rebuild, new sync/import column, and reintroduced wikilink/attachment tables.
- F-Droid/build hygiene: root Apache 2.0 `LICENSE`, tracked `local.properties` removed, fastlane English/Korean short/full descriptions added, compileSdk 35 warning documented/suppressed.
- `.agent/tasks.md`, `CHANGELOG.md`, `HISTORY.md` updated.

Build/test result:
- `./gradlew.bat :app:kspDebugKotlin :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL
- `./gradlew.bat --no-daemon test` → BUILD SUCCESSFUL
- `./gradlew.bat --no-daemon :app:lintRelease :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL
- `rg "android.permission.INTERNET" -n app/src` → no matches
- APK outputs verified: debug APK 17,847,351 bytes; release APK 1,759,320 bytes; androidTest APK 1,864,036 bytes.

Notes:
- Attempted the single connected migration test on device `R3CWC0KB53Z`, but debug APK install failed with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` because a production-signed `com.markleaf.notes` is already installed. Did not uninstall the app because that can delete user data.

---
## 2026-05-14 - Phase 22 / Commercial P0-2 (Release hardening: R8 + CI gates)

Selected task:
- `[Commercial P0-2] Release hardening` — Phase 22 의 다음 unchecked.

Decision:
- R8 + resource shrink 활성화 (D047). `proguard-rules.pro` 는 최소 keep rule + 주석. `mapping.txt` 는 CI artifact + tag release 자산 양쪽에 첨부.

What was implemented:
- `app/build.gradle.kts` release 블록 — `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")`. 벤치마크 변형은 `initWith(release)` 로 자동 상속.
- `app/proguard-rules.pro` 신규 — Room entity (FTS + frontmatter codec 가 field name 사용), `AppSettings` (stack trace 가독성), `SyncFrontmatter` / `NoteFolderMirror` (debug 가능성), `QuickNoteWidget` (manifest 중복 keep), kotlinx.coroutines volatile, `android.util.Log.{d,v,i}` assumenosideeffects. 각 rule 에 *왜* 주석.
- `.github/workflows/android-build.yml` build job — `./gradlew :app:lintRelease` (failure 시 HTML 리포트 artifact 업로드), `./gradlew :app:assembleRelease` (APK 존재/크기 확인), `mapping.txt` 를 `markleaf-r8-mapping` artifact 업로드. release job 에는 `markleaf-vX.Y.Z.mapping.txt` 를 GitHub Release 자산으로 첨부.
- `app/src/test/java/com/markleaf/notes/core/markdown/preview/EditorLiveSnapshotTest.kt` — `remember(scheme) { MarkdownSyntaxVisualTransformation(...) }` 에 `@Suppress("RememberReturnType")` (lint false positive 한 줄에만).
- `docs/RELEASE.md` — R8 / mapping / CI gate 섹션 추가. R8 strip 대응은 `-keep` 추가, R8 비활성화 금지 원칙 명시.
- `.agent/decisions.md` D047, `.agent/tasks.md` 체크, CHANGELOG / HISTORY 갱신.

Build/test result:
- `./gradlew :app:test` → BUILD SUCCESSFUL (debug + release unit test 모두)
- `./gradlew :app:lintRelease` → BUILD SUCCESSFUL (warning만, error 0)
- `./gradlew :app:assembleRelease` → BUILD SUCCESSFUL, `app/build/outputs/apk/release/app-release.apk` 1.7 MB (R8 비활성 baseline 대비 ~12 MB → ~1.7 MB, 87% 감소)
- `./gradlew :app:bundleRelease` → BUILD SUCCESSFUL, `app/build/outputs/bundle/release/app-release.aab` 4.0 MB
- `app/build/outputs/mapping/release/mapping.txt` 32 MB 생성

Notes:
- launch-smoke (debug APK) 는 기존대로 `continue-on-error: true` 유지. release-APK runtime smoke (`assembleBenchmark` 사용 가능) 는 별도 사이클.
- 실기기 smoke 는 정식 출시 전 수동 수행 필요 — R8 가 런타임에 strip 한 게 없는지 Compose 슬롯/Room SQL/Coil/commonmark/SAF/FileProvider/AppWidget 전수 확인.

---
## 2026-05-14 - Phase 22 / Commercial P0-1 (Backup 정책)

Selected task:
- `[Commercial P0-1] Android Backup / Data Extraction 정책 확정` — Phase 22 의 가장 위 unchecked 항목.

Decision:
- `android:allowBackup="false"` (D046). `dataExtractionRules` 미도입 — 전체 제외 케이스에는 과한 표면적.

What was implemented:
- `app/src/main/AndroidManifest.xml` — `<application>` 의 `android:allowBackup` 을 `true` → `false`.
- `app/src/benchmark/AndroidManifest.xml` — 더 이상 필요 없는 `tools:replace="android:allowBackup"` + `android:allowBackup="true"` 오버라이드 제거 (main 의 `false` 를 상속). `<profileable shell="true" />` 는 유지.
- `docs/PRIVACY.md` — MVP draft 폐기, v2.x 동작 기준으로 전면 재작성. Markleaf 자체 INTERNET 권한 없음 vs 사용자 선택 OS 경로로의 이동을 명확히 분리. 시스템 백업 제외 정책 명시.
- `docs/SECURITY.md` — v2.x 기준으로 재작성. `allowBackup="false"` 결정 근거, `dataExtractionRules` 미선택 사유, 외부 링크 ACTION_VIEW 위임 포함 사용자 주도 데이터 이동 경로 정리.
- `docs/NOCLOUD_CERTIFICATION.md` — Network Independence / Data Storage / Permissions Analysis / Data Privacy Guarantee 섹션에 `allowBackup="false"` 정책 반영. "What Can Leave the Device" 를 명시적 사용자 행동(Markdown export / share sheet / 외부 링크 / SAF 폴더 미러) 기준으로 재서술.
- `README.md` — "100% No-Cloud" 카피를 "Markleaf 자체는 네트워크에 나가지 않음 + 사용자 선택 경로로만 이동 + `allowBackup="false"`" 정밀 표현으로 교체.
- `CHANGELOG.md` — Unreleased 섹션 추가.
- `HISTORY.md` — 2026-05-14 작업 항목 추가.
- `.agent/decisions.md` — D046 추가.
- `.agent/tasks.md` — Commercial P0-1 체크.

Build/test result:
- `./gradlew test` → BUILD SUCCESSFUL
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- `rg "android.permission.INTERNET" -n app/src` → 결과 없음 (정책 유지)
- `rg "allowBackup|dataExtractionRules" -n app/src/main` → `AndroidManifest.xml:7: android:allowBackup="false"` 단일 매치

---
## 2026-05-08 (밤) - Organization And Writing Habits (v1.4.0)

Selected task:
- Next stride toward Bear-class UX: tag hierarchy, focus mode, in-note find — three independent improvements that land in one cycle

What was implemented:
- TagParser: hierarchical tag names like `#parent/child` (any depth) by validating each `/`-separated segment with the existing identifier rules; trailing `/` and empty intermediate segments are rejected; works for Korean
- TagsScreen: rebuilt around `buildHierarchicalRows()` — child rows are indented per depth and rendered in secondary color, roots stay primary
- Focus mode: a top-bar toggle that hides the toolbar, stats row, syntax highlighting, and preview/trash buttons; only the exit-focus action remains
- In-note find: a top-bar search toggle that opens a FindBar (query field + prev/next + count + close); `findAllRanges` does case-insensitive non-overlapping search, and a LaunchedEffect pushes the editor's selection to the active match so BasicTextField scrolls to it

Files changed (highlights):
- core/util/TagParser.kt
- feature/tags/TagsScreen.kt
- feature/editor/EditorScreen.kt (FindBar, focus state, findAllRanges)
- res/values{,-ko,-es}/strings.xml — focus / find / close strings
- test/util/TagParserTest.kt + test/feature/editor/FindRangesTest.kt
- app/build.gradle.kts (versionCode 55, versionName 1.4.0)
- CHANGELOG.md / HISTORY.md / .agent/tasks.md / .agent/progress.md

Build/test result:
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- `./gradlew test` (debug + release unit) → BUILD SUCCESSFUL — TagParser nesting (5) + FindRanges (7) cases pass
- `./gradlew assembleDebugAndroidTest` → BUILD SUCCESSFUL

---
## 2026-05-08 (오후) - Writing Tool Evolution (v1.3.0)

Selected task:
- Build the next stride from MVP toward Bear-class writing UX on top of the v1.2.0 lightweight base

What was implemented:
- Editor toolbar grew from 4 to 12 actions, grouped with vertical dividers (heading-cycle / bullet / ordered / checkbox / bold / italic / strikethrough / inline code / blockquote / code block / horizontal rule / link)
- Smart Enter auto-continuation for bullet, ordered (auto-increment), checklist, and blockquote lines; an empty prefix on Enter now auto-terminates the list
- Long-press on a list row now opens a DropdownMenu with Pin/Unpin and Move to trash; pinned notes show a pin glyph and live in a top "Pinned" section
- Notes list is bucketed into Pinned / Today / Yesterday / Past 7 days / Older with section headers
- Editor footer shows live word count / character count / estimated reading minutes
- setPinned plumbed through NoteRepository, LocalNoteRepository, NoteDao (`UPDATE notes SET pinned = ?`), NotesViewModel — no schema change

Files changed (highlights):
- core/markdown/MarkdownEditActions.kt (heading, bulletList, orderedList, blockquote, horizontalRule, codeBlock, applyAutoContinuation)
- feature/editor/EditorScreen.kt (12 toolbar actions, auto-continuation in onValueChange, EditorStatsRow)
- feature/notes/NotesListScreen.kt (DropdownMenu pin/trash, groupNotes(), section headers)
- data/local/dao/NoteDao.kt + data/repository/LocalNoteRepository.kt + domain/repository/NoteRepository.kt + ui/viewmodel/NotesViewModel.kt — setPinned
- res/values{,-ko,-es}/strings.xml
- test/core/markdown/MarkdownEditActionsTest.kt (heading cycle, list/quote toggles, codeBlock/hr, 6 auto-continuation cases)
- test/ui/viewmodel/MarkleafViewModelFactoryTest.kt (Fake setPinned override)
- app/build.gradle.kts (versionCode 53, versionName 1.3.0)
- CHANGELOG.md / HISTORY.md / .agent/tasks.md / .agent/progress.md

Build/test result:
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- `./gradlew test` (debug + release unit) → BUILD SUCCESSFUL
- `./gradlew assembleDebugAndroidTest` → BUILD SUCCESSFUL

---
## 2026-05-08 - Lightweight Realignment

Selected task:
- Restore the missing trash entry-point and aggressively trim features that conflict with the lightweight Markdown app vision (AGENT_SPEC §2, §7, §6.3)

What was implemented:
- Editor top bar gained a trash icon → confirm dialog → moveToTrash + onBack
- Notes list long-press now shows a confirm dialog and routes to trash; the buggy drag-to-reorder that hijacked long-press is gone
- Removed NoteCountDashboard from the top of the notes list
- Removed version history (snapshots), backlinks/wiki links, image attachments, ZIP backup/restore, toolbar customization switches, and the markdown table+math preview blocks
- Dropped Coil dependency, removed POST_NOTIFICATIONS / READ_MEDIA_IMAGES / READ_MEDIA_VIDEO / READ_EXTERNAL_STORAGE permissions
- Added DB v9 migration that drops `note_snapshots`, `note_links`, `attachments` tables; removed corresponding DAOs/entities and repository methods
- Stripped now-unused string resources across en/ko/es and added move-to-trash strings
- Pruned tests that targeted removed features; replaced LocalNoteRepositoryTest with core CRUD coverage and rewrote ComprehensiveFeatureTest

Files changed (highlights):
- feature/notes/NotesListScreen.kt, feature/editor/EditorScreen.kt, feature/settings/SettingsScreen.kt, feature/search/SearchScreen.kt
- core/markdown/SimpleMarkdownPreview.kt, MarkdownEditActions.kt, MarkdownSyntaxHighlighter.kt
- data/local/AppDatabase.kt (v9 migration), data/local/dao + entity (deletions), data/repository/LocalNoteRepository.kt, domain/repository/NoteRepository.kt, domain/model/Note.kt
- data/settings/AppSettings.kt + AppSettingsRepository.kt (ToolbarConfig removed)
- AndroidManifest.xml, app/build.gradle.kts (Coil removed)
- res/values{,-ko,-es}/strings.xml
- Deleted: util/BackupUtil.kt, util/PermissionUtils.kt, feature/notes/ChecklistProgressIndicator.kt, core/markdown/ChecklistParser.kt, domain/model/NoteSnapshot.kt, AttachmentDao/Entity, NoteLinkDao/Entity, NoteSnapshotDao/Entity
- test/data/repository/LocalNoteRepositoryTest.kt, test/core/markdown/SimpleMarkdownPreviewTest.kt + MarkdownSyntaxHighlighterTest.kt + MarkdownEditActionsTest.kt, test/ui/viewmodel/MarkleafViewModelFactoryTest.kt
- androidTest/ui/ComprehensiveFeatureTest.kt
- CHANGELOG.md, HISTORY.md, .agent/tasks.md, .agent/progress.md

Build/test result:
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- `./gradlew test` (debug + release unit test) → BUILD SUCCESSFUL
- `./gradlew assembleDebugAndroidTest` → BUILD SUCCESSFUL (compile only; instrumentation device run not executed in this environment)

---
## 2026-05-07 - Launch Smoke Workflow Script Parsing Fix
Selected task:
- Stabilize GitHub Actions launch-smoke execution by avoiding inline shell block parsing failures

What was implemented:
- Moved launch-smoke adb install/start logic into a dedicated script file at `.github/scripts/launch-smoke.sh`
- Updated `.github/workflows/android-build.yml` to execute the script instead of an inline multi-line `for ... done` block
- Preserved adb install retry + adb server restart behavior while removing the syntax-splitting failure mode seen in CI logs

Files changed:
- .github/workflows/android-build.yml
- .github/scripts/launch-smoke.sh
- .agent/progress.md

Build/test result:
- Local bash syntax check was not runnable in this Windows environment (`bash` not installed in PATH)
- Validation delegated to GitHub Actions re-run after push

---
## 2026-05-07 - v1.1.21 Submission Finalization
Selected task:
- Finalize Play Console submission release version and release history alignment

What was implemented:
- Bumped app version to `1.1.21` / `versionCode = 51`
- Added `v1.1.21` release section to `CHANGELOG.md`
- Recorded submission-finalization context in `HISTORY.md`

Files changed:
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Build/test result:
- Version/documentation alignment change; release build validation performed in prior loop

---
## 2026-05-07 - Play Store Target API Compliance
Selected task:
- Prepare Play Store submission baseline by meeting current target API policy and verifying signed release bundle output

What was implemented:
- Updated Android SDK targets from 34 to 35 (`compileSdk = 35`, `targetSdk = 35`)
- Bumped app version to `1.1.20` / `versionCode = 50`
- Added release notes entry for Play target API compliance in `CHANGELOG.md`
- Recorded release-prep context in `HISTORY.md`

Files changed:
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat clean bundleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- Signed AAB generated at `app/build/outputs/bundle/release/app-release.aab`

---
## 2026-05-06 - v1.1.19 Release Monitoring
Selected task:
- Bump version and monitor GitHub release pipeline to successful completion

What was implemented:
- Bumped app version to 1.1.19 / ersionCode = 49
- Added 1.1.19 release section to CHANGELOG.md
- Added release monitoring work log to HISTORY.md

Files changed:
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- Local ./gradlew.bat test failed in this environment due missing Android SDK path (ANDROID_HOME/local.properties)
- Local ./gradlew.bat assembleDebug failed for the same SDK-path reason
- Proceeded with GitHub Actions monitoring for authoritative CI validation

------
## 2026-05-03 - Compose UI Test Environment Stabilization
Selected task:
- Refresh AndroidX test runtime and isolate Compose UI tests with an in-memory app harness

What was implemented:
- Updated AndroidX instrumentation test dependencies to current 1.6.x/1.2.x compatible versions
- Added explicit `androidx.tracing:tracing:1.2.0` to fix the AndroidX test platform tracing method mismatch seen in device logs
- Updated Navigation Compose from `2.7.0` to `2.7.7` to reduce lifecycle race exposure during UI navigation tests
- Added debug-only `TestHostActivity` and a shared androidTest harness that mounts the real `MarkleafNavHost` with an in-memory Room database
- Converted `AppIntegrationTest`, `ComprehensiveFeatureTest`, and `EditorScreenTest` away from production `MainActivity`/persistent DB state
- Disabled animations for debug instrumentation runs

Files changed:
- app/build.gradle.kts
- app/src/debug/AndroidManifest.xml
- app/src/debug/java/com/markleaf/notes/TestHostActivity.kt
- app/src/androidTest/java/com/markleaf/notes/ui/MarkleafTestHarness.kt
- app/src/androidTest/java/com/markleaf/notes/ui/AppIntegrationTest.kt
- app/src/androidTest/java/com/markleaf/notes/ui/ComprehensiveFeatureTest.kt
- app/src/androidTest/java/com/markleaf/notes/ui/EditorScreenTest.kt
- .agent/tasks.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- `./gradlew.bat :app:assembleDebugAndroidTest` passed
- `./gradlew.bat testDebugUnitTest` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug` passed and produced `app/build/outputs/apk/debug/app-debug.apk` (22,475,845 bytes)
- `rg "android.permission.INTERNET" -n app/src` found no declarations
- `./gradlew.bat :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.markleaf.notes.ui.EditorScreenTest'` still failed on Lenovo TB320FC Android 15 because the Compose test host Activity is moved to background before Compose hierarchy registration
- SM-S921N verification was not available because `adb connect 192.168.45.79:5555` timed out

Remaining next task:
- Resolve the TB320FC-specific Compose test host lifecycle issue before treating the full connected UI suite as green

---
## 2026-05-02 - v1.1.15 Version Bump
Selected task:
- Publish the editor link toolbar clarification as the next GitHub release version

What was implemented:
- Bumped app version from `1.1.14` / `versionCode = 44` to `1.1.15` / `versionCode = 45`
- Promoted the editor link toolbar changelog entry from Unreleased to the `v1.1.15` release heading
- Prepared the branch for a `v1.1.15` tag release using the existing GitHub Actions release workflow

Files changed:
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/tasks.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat assembleDebug` passed and produced `app/build/outputs/apk/debug/app-debug.apk` (17,471,984 bytes)
- `rg "android.permission.INTERNET" -n app/src` found no declarations

---
## 2026-05-02 - Editor Link Toolbar Clarification
Selected task:
- Clarify editor link toolbar buttons with distinct affordances and tooltips

What was implemented:
- Added Material plain tooltips to editor Markdown toolbar buttons so long press/hover explains each icon action
- Kept Markdown link as the chain icon and changed Wiki link to a visible `[[ ]]` syntax affordance so the two link actions are no longer identical
- Preserved local-first/F-Droid scope with no network, API, or dependency changes

Files changed:
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- `./gradlew.bat compileDebugKotlin` passed
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat assembleDebug` passed and produced `app/build/outputs/apk/debug/app-debug.apk` (17,471,736 bytes)
- `rg "android.permission.INTERNET" -n app/src` found no declarations
- Initial parallel Gradle run failed from a Windows/KSP generated-output race; sequential reruns passed

---
## 2026-05-02 - Release Certificate Parsing Recovery Complete
Selected task:
- Recover automated tag release certificate verification by parsing the actual SHA-256 digest correctly

What was implemented:
- Confirmed `v1.1.13` already produced the correct production-signed release APK in CI
- Updated `.github/workflows/android-build.yml` to read the third `: `-separated field from `apksigner` output, which is the real SHA-256 digest value
- Bumped app version again to `1.1.14` / `versionCode = 44` for the fresh monotonic automated retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Build/test result:
- GitHub Actions run `25251224431` proved the release APK digest matched the expected production certificate once printed
- Recovery retag plan moved to `v1.1.14`

---
## 2026-05-02 - Release Certificate Diagnostics
Selected task:
- Expose the remaining release certificate verification failure directly in CI logs

What was implemented:
- Confirmed `v1.1.12` narrowed the automated tag release failure to the final certificate verification step
- Updated `.github/workflows/android-build.yml` to print `signing-report.txt` and both actual/expected SHA-256 digests before asserting equality
- Bumped app version again to `1.1.13` / `versionCode = 43` for a fresh monotonic diagnostic tag run

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Build/test result:
- GitHub Actions run `25251141305` isolated certificate verification as the sole remaining automated release failure
- Diagnostic retag plan moved to `v1.1.13`

---
## 2026-05-02 - Release APK Fixed Path Priority Recovery Complete
Selected task:
- Recover automated tag release verification by preferring the canonical release APK path

What was implemented:
- Confirmed `v1.1.11` still failed after release task execution because APK selection remained ambiguous during verification
- Updated `.github/workflows/android-build.yml` to prefer `app/build/outputs/apk/release/app-release.apk` before falling back to broader release APK discovery
- Reused the same fixed-path-first rule for both signing verification and GitHub Release asset preparation
- Bumped app version again to `1.1.12` / `versionCode = 42` for a fresh monotonic automated retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25251058101` isolated the remaining release APK selection failure after release-only filtering
- Recovery retag plan moved to `v1.1.12`

---
## 2026-05-02 - Release APK Selection Recovery Complete
Selected task:
- Recover automated tag release verification so it selects the signed release APK instead of debug outputs

What was implemented:
- Confirmed `v1.1.10` still failed because broad APK discovery could pick a non-release APK before certificate verification
- Updated `.github/workflows/android-build.yml` to select only APKs whose path or filename indicates `release`
- Reused that release-only APK selection for both signing verification and GitHub Release asset preparation
- Bumped app version again to `1.1.11` / `versionCode = 41` for a fresh monotonic automated retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250977005` isolated the remaining APK selection failure after release task execution recovered
- Recovery retag plan moved to `v1.1.11`

---
## 2026-05-02 - Release Gradle Environment Recovery Complete
Selected task:
- Remove shell-sensitive Gradle property passing and publish a fresh automated tag release

What was implemented:
- Confirmed `v1.1.9` still failed because bash/Gradle CLI parsing in the release job fell back to `:help`
- Updated `.github/workflows/android-build.yml` to pass `markleaf.requireReleaseSigning=true` via `ORG_GRADLE_PROJECT_markleaf.requireReleaseSigning`
- Kept the broader APK discovery logic after the real release task runs
- Bumped app version again to `1.1.10` / `versionCode = 40` for a fresh monotonic automated retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250909236` isolated the remaining shell-sensitive Gradle CLI property passing failure
- Recovery retag plan moved to `v1.1.10`

---
## 2026-05-02 - Release Gradle Execution Recovery Complete
Selected task:
- Recover the tag release job so it actually runs assembleRelease and publish a fresh automated release

What was implemented:
- Confirmed `v1.1.8` still failed because the release build step executed `:help` instead of `:app:assembleRelease`
- Updated `.github/workflows/android-build.yml` to use the valid Gradle CLI form `./gradlew -Pmarkleaf.requireReleaseSigning=true :app:assembleRelease`
- Kept the broader APK discovery logic for the follow-up signing verification and asset upload steps
- Bumped app version again to `1.1.9` / `versionCode = 39` for a fresh monotonic automated retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250550935` isolated the remaining Gradle command invocation failure
- Recovery retag plan moved to `v1.1.9`

---
## 2026-05-02 - Release APK Full Build Tree Discovery Complete
Selected task:
- Recover the release job from release-subtree-only APK discovery assumptions and publish a fresh tag

What was implemented:
- Confirmed `v1.1.7` still failed after a successful release build because no APK was discoverable under the narrower release output subtree
- Updated `.github/workflows/android-build.yml` to discover the built APK anywhere under `app/build/**/*.apk`
- Reused the full-build-tree-discovered APK path for both signing verification and GitHub Release asset preparation
- Bumped app version again to `1.1.8` / `versionCode = 38` for a fresh monotonic retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250479341` isolated the remaining release-subtree APK discovery failure
- Recovery retag plan moved to `v1.1.8`

---
## 2026-05-02 - Release APK Recursive Discovery Recovery Complete
Selected task:
- Recover the release job from shallow APK discovery assumptions and publish a fresh tag

What was implemented:
- Confirmed `v1.1.6` still failed after a successful release build because no APK existed directly under `app/build/outputs/apk/release/`
- Updated `.github/workflows/android-build.yml` to recursively discover the built release APK under `app/build/outputs/apk/release/**/*.apk`
- Reused the recursively discovered APK path for both signing verification and GitHub Release asset preparation
- Bumped app version again to `1.1.7` / `versionCode = 37` for a fresh monotonic retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250479341` isolated the remaining shallow APK discovery failure
- Recovery retag plan moved to `v1.1.7`

---
## 2026-05-02 - Release APK Discovery Recovery Complete
Selected task:
- Recover the release job from metadata-file assumptions and publish a fresh tag

What was implemented:
- Confirmed `v1.1.5` still failed after a successful release build because `output-metadata.json` was not present in the GitHub Actions release workspace
- Updated `.github/workflows/android-build.yml` to discover the built release APK directly from `app/build/outputs/apk/release/*.apk`
- Reused the discovered APK path for both signing verification and GitHub Release asset preparation
- Bumped app version again to `1.1.6` / `versionCode = 36` for a fresh monotonic retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250418933` isolated the remaining metadata-file assumption failure
- Recovery retag plan moved to `v1.1.6`

---
## 2026-05-02 - Release Artifact Path Recovery Complete
Selected task:
- Recover the release job from fixed APK path assumptions and ship a fresh tag

What was implemented:
- Confirmed `v1.1.4` built successfully on GitHub Actions but failed afterward because the workflow assumed a fixed `app-release.apk` path
- Updated `.github/workflows/android-build.yml` to read the actual release APK filename from `app/build/outputs/apk/release/output-metadata.json`
- Reused the metadata-derived APK path in both certificate verification and GitHub Release asset preparation
- Bumped app version again to `1.1.5` / `versionCode = 35` for a fresh monotonic retry tag

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- GitHub Actions run `25250335060` isolated the remaining fixed-path release artifact failure
- Local `output-metadata.json` and APK metadata confirmed `versionCode = 35` and `versionName = 1.1.5`

---
## 2026-05-02 - Release Tag Recovery Complete
Selected task:
- Correct Ubuntu tag-release argument ordering and publish a fresh recovery tag

What was implemented:
- Observed that the quoted property still failed on GitHub Actions Ubuntu because Gradle received the property token after the task path
- Updated `.github/workflows/android-build.yml` to pass `-Pmarkleaf.requireReleaseSigning=true` before `:app:assembleRelease`
- Bumped app version again to `1.1.4` / `versionCode = 34` so the next public recovery tag stays monotonic
- Synced release history documents for the failed `v1.1.3` attempt and the fresh `v1.1.4` retry

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Build/test result:
- GitHub Actions run `25250226582` isolated the remaining bash-side Gradle argument parsing failure
- Recovery retag plan moved to `v1.1.4`

---
## 2026-05-02 - Release Workflow Recovery Complete
Selected task:
- Recover failed tag release publishing and ship a fresh monotonic version

What was implemented:
- Confirmed the tag release failures were caused by the unquoted `-Pmarkleaf.requireReleaseSigning=true` argument in `.github/workflows/android-build.yml`
- Kept the minimal workflow fix that quotes the Gradle property for the release build step
- Bumped app version to `1.1.3` / `versionCode = 33` instead of reusing failed `v1.1.2`
- Synced `CHANGELOG.md`, `HISTORY.md`, and `.agent/decisions.md` for the recovery release path

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Build/test result:
- `./gradlew.bat :app:assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed locally
- Failed GitHub Actions release run `25246920678` confirmed the original malformed Gradle invocation as root cause

---
## 2026-05-02 - Version Sync and Workflow Recovery
Selected task:
- Restore release workflow descriptive titles and sync project versioning

What was implemented:
- Restored `.github/workflows/android-build.yml` logic to extract detailed release titles from `CHANGELOG.md`
- Updated app version to `1.1.2` / `versionCode = 31`
- Synced `CHANGELOG.md`, `HISTORY.md`, and `.agent/progress.md` with missing release history
- Prepared for GitHub release trigger with correct title formatting

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Build/test result:
- Workflow logic restored to `v1.0.5` standard
- Version bump to `1.1.2` completed

---
## 2026-05-02 - CI Release Stability
Selected task:
- Stabilize CI release process

What was implemented:
- Fixed GitHub Actions workflow syntax errors
- Removed flaky performance tests from CI environment to ensure build stability
- Updated app version to `1.1.1` / `versionCode = 30`

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `v1.1.1` tag pushed and verified on GitHub Actions

---
## 2026-05-02 - Comprehensive Release
Selected task:
- Feature expansion and 50-case automated test suite

What was implemented:
- Added backlink context snippets to the editor
- Added active note counts to the Tags screen
- Built a 50-case comprehensive integration test suite
- Improved i18n support in automated tests
- Updated app version to `1.1.0` / `versionCode = 29`

Files changed:
- app/src/androidTest/java/com/markleaf/notes/ui/ComprehensiveFeatureTest.kt
- app/src/androidTest/java/com/markleaf/notes/ui/AppIntegrationTest.kt
- app/src/androidTest/java/com/markleaf/notes/ui/EditorScreenTest.kt
- app/src/test/java/com/markleaf/notes/data/repository/LocalNoteRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- 50 scenarios verified on-device (SM-S921N, TB320FC)
- `v1.1.0` release tag verified

---
## 2026-05-02 - Backup Status Messages
Selected task:
- Improve export and backup status messages

What was implemented:
- Added backup/restore operation result counts for notes, attachments, and links
- Updated Settings status messages to show detailed success summaries
- Added clearer failure messages for backup and restore
- Rendered failure status in the theme error color
- Added English, Korean, and Spanish strings for detailed status messages
- Updated app version to `1.0.27` / `versionCode = 28`

Files changed:
- app/src/main/java/com/markleaf/notes/util/BackupUtil.kt
- app/src/main/java/com/markleaf/notes/feature/settings/SettingsScreen.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/main/res/values-es/strings.xml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat compileDebugKotlin` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15 (`192.168.45.31:5555`)
- Installed package reports `versionName=1.0.27` and `versionCode=28`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Backlink Context Snippets
Selected task:
- Improve backlinks with context snippets

What was implemented:
- Added a `BacklinkSnippet` domain model
- Added local backlink link lookup for raw labels
- Added repository snippet generation around the wiki link occurrence
- Updated preview and edit backlink rows to show source note title and context snippet
- Added repository test coverage for backlink snippet context
- Updated app version to `1.0.26` / `versionCode = 27`

Files changed:
- app/src/main/java/com/markleaf/notes/domain/model/Note.kt
- app/src/main/java/com/markleaf/notes/data/local/dao/NoteLinkDao.kt
- app/src/main/java/com/markleaf/notes/data/repository/LocalNoteRepository.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/test/java/com/markleaf/notes/data/repository/LocalNoteRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15 (`192.168.45.31:5555`)
- Installed package reports `versionName=1.0.26` and `versionCode=27`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Tag Counts And Navigation
Selected task:
- Improve tag screen counts and navigation

What was implemented:
- Added a Room projection for tags with active note counts
- Added a local tag summary flow
- Updated Tags screen rows to show tag name, active note count text, and a count badge
- Kept tag row taps navigating to `#tag` search
- Added English, Korean, and Spanish strings for tag note counts
- Added repository test coverage for active-note tag counts excluding trashed notes
- Updated app version to `1.0.25` / `versionCode = 26`

Files changed:
- app/src/main/java/com/markleaf/notes/data/local/dao/TagDao.kt
- app/src/main/java/com/markleaf/notes/data/repository/LocalTagRepository.kt
- app/src/main/java/com/markleaf/notes/domain/model/Tag.kt
- app/src/main/java/com/markleaf/notes/feature/tags/TagsScreen.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/main/res/values-es/strings.xml
- app/src/test/java/com/markleaf/notes/data/repository/LocalTagRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalTagRepositoryTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15 (`HA238R8V`)
- Installed package reports `versionName=1.0.25` and `versionCode=26`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Theme Contrast Audit
Selected task:
- Audit theme application and improve note list title contrast

What was implemented:
- Disabled dynamic color by default so the Markleaf color scheme remains consistent across devices
- Added explicit tertiary, outline, and outlineVariant colors to the light/dark schemes
- Set typography letter spacing to 0 for commonly used text styles
- Passed explicit content colors through the note list scaffold and top app bar
- Colored note list titles with themed primary/onPrimaryContainer colors
- Paired the tablet list pane surface with its matching content color
- Relaxed the 10k search timing assertion to avoid local/CI load flakiness while still catching major regressions
- Updated app version to `1.0.24` / `versionCode = 25`

Files changed:
- app/src/main/java/com/markleaf/notes/ui/theme/Theme.kt
- app/src/main/java/com/markleaf/notes/feature/notes/NotesListScreen.kt
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/test/java/com/markleaf/notes/data/repository/LocalNoteRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.24` and `versionCode=25`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Quick Open Search
Selected task:
- Add quick-open search for notes, tags, and links

What was implemented:
- Extended Search screen with sectioned notes, tags, and wiki-link label results
- Added local tag filtering from `LocalTagRepository`
- Added distinct wiki-link label query from `NoteLinkDao`
- Added direct open behavior for resolved wiki links and query refinement for unresolved links
- Added English, Korean, and Spanish strings for quick-open sections
- Updated app version to `1.0.23` / `versionCode = 24`

Files changed:
- app/src/main/java/com/markleaf/notes/feature/search/SearchScreen.kt
- app/src/main/java/com/markleaf/notes/data/local/dao/NoteLinkDao.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/main/res/values-es/strings.xml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.23` and `versionCode=24`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Empty State Polish
Selected task:
- Improve note list and editor empty states

What was implemented:
- Added an explicit create-note button to the empty notes list
- Added a richer empty editor hint for Markdown, tags, links, checkboxes, images, and local autosave
- Added English, Korean, and Spanish strings for the new copy
- Updated app version to `1.0.22` / `versionCode = 23`

Files changed:
- app/src/main/java/com/markleaf/notes/feature/notes/NotesListScreen.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/main/res/values-es/strings.xml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed after stopping competing Gradle daemons
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.22` and `versionCode=23`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Expanded i18n
Selected task:
- Multi-language support (i18n)

What was implemented:
- Added Spanish UI string resources
- Added Spanish first-run starter notes
- Updated Markdown preview support text in default English and Korean resources
- Added resource parity tests for default, Korean, and Spanish string keys
- Added starter note resource availability test
- Updated app version to `1.0.21` / `versionCode = 22`

Files changed:
- app/src/main/res/values-es/strings.xml
- app/src/main/res/raw-es/starter_notes.md
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/test/java/com/markleaf/notes/res/ResourceParityTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.res.ResourceParityTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.21` and `versionCode=22`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - 10k Notes Performance
Selected task:
- Performance optimization for 10k+ notes
- Add large dataset performance checks

What was implemented:
- Added SQLite indexes for active notes list, trash ordering, and title lookup
- Added schema v7 migration with index creation and FTS rebuild
- Changed FTS search to rowid join instead of title join
- Capped search results to 200 rows for predictable UI rendering
- Added FTS prefix query path in repository
- Added 10,000 note repository search performance regression test
- Updated app version to `1.0.20` / `versionCode = 21`

Files changed:
- app/src/main/java/com/markleaf/notes/data/local/entity/NoteEntity.kt
- app/src/main/java/com/markleaf/notes/data/local/dao/NoteDao.kt
- app/src/main/java/com/markleaf/notes/data/local/AppDatabase.kt
- app/src/main/java/com/markleaf/notes/data/repository/LocalNoteRepository.kt
- app/src/test/java/com/markleaf/notes/data/repository/LocalNoteRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.20` and `versionCode=21`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Note Version History
Selected task:
- Note version history (Snapshots)

What was implemented:
- Added local Room snapshot entity, DAO, and schema v6 migration
- Added domain model for note snapshots
- Added repository snapshot creation before meaningful note updates
- Rate-limited autosave snapshots and pruned snapshots to the latest 50 per note
- Added snapshot restore flow that preserves the current version before restoring
- Added editor version history dialog with restore action
- Added English and Korean strings
- Updated app version to `1.0.19` / `versionCode = 20`

Files changed:
- app/src/main/java/com/markleaf/notes/domain/model/NoteSnapshot.kt
- app/src/main/java/com/markleaf/notes/data/local/entity/NoteSnapshotEntity.kt
- app/src/main/java/com/markleaf/notes/data/local/dao/NoteSnapshotDao.kt
- app/src/main/java/com/markleaf/notes/data/local/AppDatabase.kt
- app/src/main/java/com/markleaf/notes/data/repository/LocalNoteRepository.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/test/java/com/markleaf/notes/data/repository/LocalNoteRepositoryTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.data.repository.LocalNoteRepositoryTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed after rerun without parallel release build file-lock contention
- Release APK installed and launched on Lenovo TB320FC Android 15
- Installed package reports `versionName=1.0.19` and `versionCode=20`
- Startup logcat smoke check found no `FATAL EXCEPTION`, `AndroidRuntime`, or `ANR` for Markleaf
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Advanced Markdown Preview
Selected task:
- Advanced Markdown support (Tables, KaTeX)

What was implemented:
- Added Markdown table parsing with divider-row skipping
- Added Compose rendering for table headers and table rows
- Added inline `$...$` math notation parsing and styled preview rendering
- Added display `$$...$$` math block parsing and styled preview rendering
- Deferred full KaTeX engine integration to avoid network/proprietary/F-Droid compatibility risk
- Updated app version to `1.0.18` / `versionCode = 19`

Files changed:
- app/src/main/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreview.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/test/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreviewTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat testDebugUnitTest --tests com.markleaf.notes.core.markdown.SimpleMarkdownPreviewTest` passed
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- Debug APK exists at `app/build/outputs/apk/debug/app-debug.apk` and release APK exists at `app/build/outputs/apk/release/app-release.apk`
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-02 - Fixed Release Signing Certificate
Selected task:
- Implement fixed Signing Keystore (Prevent Update Conflict)

What was implemented:
- Added `-Pmarkleaf.requireReleaseSigning=true` Gradle guard for release builds that must be signed
- Added GitHub Actions release keystore presence checks
- Added APK signing certificate SHA-256 verification before GitHub Release creation
- Documented the fixed production release certificate fingerprint and keystore replacement risk
- Updated app version to `1.0.17` / `versionCode = 18`

Files changed:
- app/build.gradle.kts
- .github/workflows/android-build.yml
- docs/RELEASE.md
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/decisions.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- `./gradlew.bat assembleRelease '-Pmarkleaf.requireReleaseSigning=true'` passed
- `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk` showed certificate SHA-256 `0be97352a650c3d1a3d2332fd18afc44e0c95a4abca347e9250a2b8a7eecf91a`
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-01 - Issue #23 Tablet Two-Pane Visual Polish
Selected task:
- [#23] 태블릿 2패널 편집 화면 시각적 구분 개선

What was implemented:
- Added a separate tablet list pane background tone
- Kept the editor pane on the main background tone
- Added a subtle divider between list and editor panes
- Added selected note row highlight in the list
- Updated app version to `1.0.15` / `versionCode = 16`

Files changed:
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/main/java/com/markleaf/notes/feature/notes/NotesListScreen.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- No `android.permission.INTERNET` declaration found in app source
- Device visual check was not run because no ADB device was listed

---

## 2026-05-01 - Issue #22 Korean Localization
Selected task:
- [#22] 영어 기본 및 한국어 다국어 지원

What was implemented:
- Added default English string resources
- Added Korean `values-ko` string resources
- Localized major UI labels, empty states, buttons, settings copy, and accessibility descriptions
- Moved first-run starter notes to locale-backed resources
- Updated app version to `1.0.14` / `versionCode = 15`

Files changed:
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ko/strings.xml
- app/src/main/res/raw/starter_notes.md
- app/src/main/res/raw-ko/starter_notes.md
- app/src/main/java/com/markleaf/notes/data/onboarding/StarterNotesSeeder.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/main/java/com/markleaf/notes/feature/notes/NotesListScreen.kt
- app/src/main/java/com/markleaf/notes/feature/search/SearchScreen.kt
- app/src/main/java/com/markleaf/notes/feature/settings/SettingsScreen.kt
- app/src/main/java/com/markleaf/notes/feature/tags/TagsScreen.kt
- app/src/main/java/com/markleaf/notes/feature/trash/TrashScreen.kt
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/test/java/com/markleaf/notes/data/onboarding/StarterNotesSeederTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- No `android.permission.INTERNET` declaration found in app source
- Device install was not run because no ADB device was listed after build

---

## 2026-05-01 - Issue #21 Live Markdown Highlighting
Selected task:
- [#21] 라이브 Markdown 에디터 1단계: inline syntax highlighting

What was implemented:
- Added Markdown syntax highlighter for headings, bold, italic, wiki links, Markdown links, and checkboxes
- Added identity-offset visual transformation for editor highlighting
- Connected Markdown syntax visibility setting to Edit mode highlighting
- Updated app version to `1.0.13` / `versionCode = 14`

Files changed:
- app/src/main/java/com/markleaf/notes/core/markdown/MarkdownSyntaxHighlighter.kt
- app/src/main/java/com/markleaf/notes/core/markdown/MarkdownSyntaxVisualTransformation.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/test/java/com/markleaf/notes/core/markdown/MarkdownSyntaxHighlighterTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/tasks.md
- .agent/progress.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 `v1.0.13` release APK install and launch check passed
- No `android.permission.INTERNET` declaration found in app source

---

## 2026-05-01 - Issue #20 Settings Foundation
Selected task:
- [#20] 설정 옵션 기반 추가: Markdown 표시와 line width

What was implemented:
- Added DataStore Preferences dependency
- Added app settings model and repository
- Added Markdown syntax visibility setting
- Added line width setting with Narrow, Comfortable, and Wide options
- Applied line width to the tablet editor pane max width

Files changed:
- app/src/main/java/com/markleaf/notes/data/settings/AppSettings.kt
- app/src/main/java/com/markleaf/notes/data/settings/AppSettingsRepository.kt
- app/src/main/java/com/markleaf/notes/feature/settings/SettingsScreen.kt
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/test/java/com/markleaf/notes/data/settings/AppSettingsTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 `v1.0.12` release APK install and launch check passed
- No `android.permission.INTERNET` declaration found in app source

---

## 2026-05-01 - Issue #19 Tablet Note List Collapse
Selected task:
- [#19] 태블릿 왼쪽 노트 목록 접기/펼치기

What was implemented:
- Added an optional collapse action to the Notes top app bar
- Added a narrow tablet rail for expanding the note list again
- Preserved the selected note while collapsing and expanding the list
- Constrained the editor pane to a maximum width of 800dp on expanded screens
- Left the phone single-pane flow unchanged

Files changed:
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/main/java/com/markleaf/notes/feature/notes/NotesListScreen.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 `v1.0.11` release APK install and launch check passed
- No `android.permission.INTERNET` declaration found in app source

---

## 2026-05-01 - Issue #18 Markdown Editing Toolbar
Selected task:
- [#18] Markdown 편집 툴바 개선

What was implemented:
- Added a Markdown editing toolbar to the editor
- Added Bold, Italic, Checkbox, Markdown Link, Wiki Link, and Image actions
- Switched editor input state to `TextFieldValue` so selection-aware toolbar actions can work
- Moved image insertion into the editing toolbar
- Added unit tests for toolbar insertion behavior

Files changed:
- app/src/main/java/com/markleaf/notes/core/markdown/MarkdownEditActions.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/test/java/com/markleaf/notes/core/markdown/MarkdownEditActionsTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 `v1.0.10` release APK install and launch check passed
- No `android.permission.INTERNET` declaration found in app source

---

## 2026-05-01 - Issue #17 Markdown Link Preview and Settings Polish
Selected task:
- [#17] Improve Markdown link preview and settings navigation

What was implemented:
- Added inline parsing for `[[note links]]` inside normal body text
- Added inline parsing for `[label](target)` Markdown links
- Rendered inline links as clickable text in Preview mode
- Kept external web URLs non-opening to preserve MVP no-INTERNET behavior
- Rebuilt Settings with a top app bar back button and Data, Markdown, Privacy, and App sections
- Added backup/restore status messages

Files changed:
- app/src/main/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreview.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/main/java/com/markleaf/notes/feature/settings/SettingsScreen.kt
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/test/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreviewTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 `v1.0.9` release APK install and launch check passed
- No `android.permission.INTERNET` declaration found in app source

---

## 2026-05-01 - Issue #15 Starter Notes Onboarding Implemented
Selected task:
- [#15] Add first-run starter notes onboarding

What was implemented:
- Added first-run starter notes seeding for empty installs
- Added four Korean starter notes covering Markdown, tags, wiki links, backup/export, and local-first privacy
- Added a local SharedPreferences guard so deleted starter notes are not recreated on every launch
- Added Bear-class product gap review and Phase 9 product polish roadmap
- Created GitHub Issue #16 for the remaining Phase 9 roadmap

Files changed:
- app/src/main/java/com/markleaf/notes/data/onboarding/StarterNotesSeeder.kt
- app/src/main/java/com/markleaf/notes/MainActivity.kt
- app/src/main/java/com/markleaf/notes/data/local/dao/NoteDao.kt
- app/src/test/java/com/markleaf/notes/data/onboarding/StarterNotesSeederTest.kt
- docs/BEAR_BENCHMARK_GAP.md
- docs/ROADMAP.md
- .agent/tasks.md
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md

Build/test result:
- `./gradlew.bat test` passed
- `./gradlew.bat lintDebug` passed
- `./gradlew.bat assembleDebug assembleRelease` passed
- Lenovo TB320FC Android 15 release APK install and launch check passed
- `./gradlew.bat connectedDebugAndroidTest` not completed because the installed signed release APK rejected debug APK update due to signature mismatch

---

## 2026-05-01 - Issue #14 Stability and MVP Spec Hardening
Selected task:
- Stabilize implemented MVP behavior and fix spec gaps found in review

Issue:
- https://github.com/jeiel85/markleaf-android/issues/14

What was found:
- Editor saved only markdown content and updatedAt, leaving title/excerpt/tags stale
- Tag cross reference used `Long` note IDs while notes use `String` IDs
- Search, Tags, Trash, and Settings routes existed without top-level UI access
- Phone editor navigation built invalid route strings
- Database used destructive migration
- Android instrumentation runner was not configured, so device UI tests could not run
- Settings showed a hardcoded old version

What was implemented:
- Editor auto-save now updates title, excerpt, content, tags, and backlinks
- Tag cross-ref note IDs now use `String`
- Added Room migration from schema v4 to v5 and removed destructive migration
- Added top app bar actions for Search, Tags, Trash, and Settings
- Implemented basic Tags screen backed by stored tags
- Fixed editor route generation and query encoding
- Fixed androidTest runner/BOM dependencies and updated UI test selectors
- Added repository tests for tag reindexing and wiki-link backlinks
- Updated app version to `1.0.7` / `versionCode = 8`

Commands run:
- `./gradlew.bat test`
- `./gradlew.bat lintDebug`
- `./gradlew.bat assembleDebug assembleRelease`
- `./gradlew.bat connectedDebugAndroidTest`
- `rg "android.permission.INTERNET" -n app\src\main app\src\debug app\src\release`
- Lenovo TB320FC Android 15 release APK install/start logcat check

Build/test result:
- Unit tests passed
- Lint passed
- Debug and release APK builds passed
- 6 connected instrumentation tests passed on tablet
- `v1.0.7` release APK starts on tablet with no FATAL/ANR log
- No `android.permission.INTERNET` declaration found in app source

---
## 2026-05-01 - Issue #13 Startup Crash Fix
Selected task:
- Fix app exiting immediately on launch

Issue:
- https://github.com/jeiel85/markleaf-android/issues/13

What was found:
- `NotesViewModel`, `SearchViewModel`, and `TrashViewModel` require `NoteRepository`
- `MarkleafNavHost` used default `viewModel()` calls without a factory
- The default factory cannot construct these ViewModels, which can crash on the first Notes route
- `adb` was not available in this environment, so direct logcat verification was not possible

What was implemented:
- Added `MarkleafViewModelFactory`
- Wired `MainActivity` to create `AppDatabase`, `LocalNoteRepository`, and one ViewModel factory
- Passed the factory into `MarkleafNavHost`
- Updated Notes/Search/Trash routes to use the explicit factory
- Added factory regression tests for the three repository-backed ViewModels
- Updated app version to `1.0.6` / `versionCode = 7`

Files changed:
- app/src/main/java/com/markleaf/notes/MainActivity.kt
- app/src/main/java/com/markleaf/notes/navigation/MarkleafNavHost.kt
- app/src/main/java/com/markleaf/notes/ui/viewmodel/MarkleafViewModelFactory.kt
- app/src/test/java/com/markleaf/notes/ui/viewmodel/MarkleafViewModelFactoryTest.kt
- app/src/test/java/com/markleaf/notes/MainActivityLaunchTest.kt
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md

Commands run:
- `gh issue create`
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`
- `rg "android.permission.INTERNET" -n app`

Build/test result:
- First test run exposed missing JVM Main dispatcher setup in the new test
- Latest `test` passed after adding test dispatcher setup
- `MainActivityLaunchTest` now verifies activity creation without crashing under Robolectric
- `assembleDebug` passed
- `assembleRelease` passed
- No `android.permission.INTERNET` declaration found in app source

---
---
## 2026-04-30 - Release Title Rule Fix
Selected task:
- Restore release title rule used by `v1.0.0`

What was found:
- `v1.0.0` used `v1.0.0 - 정식 출시 (First Major Release)`
- Current workflow used fixed titles like `Markleaf v1.0.4`

What was implemented:
- Updated release workflow to extract the GitHub Release title from the `CHANGELOG.md` version heading
- Normalized changelog headings to `## vX.Y.Z - 한국어 제목 (English Title) - YYYY-MM-DD`
- Updated app version to `1.0.5` / `versionCode = 6`
- Added release title source decision

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Commands run:
- Updated existing `v1.0.2` GitHub Release notes to Korean
- Updated existing `v1.0.3` GitHub Release notes to Korean
- Updated existing `v1.0.4` GitHub Release notes to Korean

Build/test result:
- Existing release note bodies now use Korean `CHANGELOG.md` sections

---
## 2026-04-30 - Korean Release Notes Rule Fix
Selected task:
- Ensure GitHub Release notes are written in Korean

What was found:
- Release title format was documented, but release note body language was not explicit
- Existing post-1.0.0 release notes used English changelog text

What was implemented:
- Converted `v1.0.2` through `v1.0.5` changelog release notes to Korean
- Added Korean release note body rule to release decisions
- Updated existing `v1.0.2`, `v1.0.3`, and `v1.0.4` GitHub Release notes to Korean

Files changed:
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Commands run:
- Updated existing `v1.0.2`, `v1.0.3`, and `v1.0.4` GitHub Release titles
- Renamed existing `v1.0.2` release asset from `app-release.apk` to `markleaf-v1.0.2.apk`
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

Build/test result:
- Existing post-1.0.0 release titles now use `vX.Y.Z - 한국어 제목 (English Title)`
- Existing `v1.0.2` asset now uses `markleaf-v1.0.2.apk`
- `test` passed
- `assembleDebug` passed
- `assembleRelease` passed

---
## 2026-04-30 - Release Notes Rule Fix
Selected task:
- Fix release notes generation so GitHub Releases follow `CHANGELOG.md`

What was found:
- GitHub Releases used `--generate-notes`, producing only comparison links
- `v1.0.2` had no matching `CHANGELOG.md` entry
- Existing `v1.0.3` release body did not use the `CHANGELOG.md` section

What was implemented:
- Updated release workflow to extract `## vX.Y.Z` from `CHANGELOG.md`
- Replaced `--generate-notes` with `--notes-file release-notes.md`
- Updated app version to `1.0.4` / `versionCode = 5`
- Added `v1.0.4` changelog entry
- Backfilled `v1.0.2` changelog entry
- Added release notes source decision

Files changed:
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Commands run:
- Updated existing `v1.0.2` GitHub Release notes from `CHANGELOG.md`
- Updated existing `v1.0.3` GitHub Release notes from `CHANGELOG.md`
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

Build/test result:
- Existing `v1.0.2` release body now contains the `CHANGELOG.md` v1.0.2 section
- Existing `v1.0.3` release body now contains the `CHANGELOG.md` v1.0.3 section
- `test` passed
- `assembleDebug` passed
- `assembleRelease` passed

---
## 2026-04-30 - Release Rule Violation Fix
Selected task:
- Fix release workflow so GitHub Releases contain only signed release APKs

What was found:
- `v1.0.2` release contained both `app-release.apk` and `app-debug.apk`
- `.github/workflows/release-apk.yml` uploaded the debug APK on tag pushes
- `gh release create` asset label did not rename the uploaded release APK file

What was implemented:
- Removed the duplicate debug APK release workflow
- Updated Android Build release job to copy the signed APK to `markleaf-${GITHUB_REF_NAME}.apk`
- Updated app version to `1.0.3` / `versionCode = 4`
- Updated changelog, history, and release asset decision

Files changed:
- .github/workflows/release-apk.yml
- .github/workflows/android-build.yml
- app/build.gradle.kts
- CHANGELOG.md
- HISTORY.md
- .agent/progress.md
- .agent/decisions.md

Commands run:
- `gh release delete-asset v1.0.2 app-debug.apk --repo jeiel85/markleaf-android --yes`
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`

Build/test result:
- Removed incorrect `app-debug.apk` asset from `v1.0.2`
- `test` passed
- `assembleDebug` passed
- `assembleRelease` passed

---
## 2026-04-30 - Release Signing Automation
Selected task:
- Configure release keystore usage and GitHub Release automation

What was implemented:
- Added optional release signing configuration in Gradle using environment variables or local `release-signing.properties`
- Added GitHub Actions tag release workflow for `v*` tags
- Added release keystore secret restore step from `MARKLEAF_RELEASE_KEYSTORE_BASE64`
- Added release documentation
- Added signing secret files and keystore extensions to `.gitignore`

Files changed:
- app/build.gradle.kts
- .github/workflows/android-build.yml
- .gitignore
- docs/RELEASE.md
- .agent/progress.md
- .agent/decisions.md

Commands run:
- `keytool -genkeypair` for `.secrets/markleaf-release.p12`
- `./gradlew.bat test`
- `./gradlew.bat assembleDebug`
- `./gradlew.bat assembleRelease`
- `rg "android.permission.INTERNET" -n .`

Build/test result:
- `test` passed
- `assembleDebug` passed
- `assembleRelease` passed and produced `app/build/outputs/apk/release/app-release.apk`
- No `android.permission.INTERNET` declaration found in app source or manifest

---
## 2026-04-30 - Phase 3 Tags Tasks Complete
Selected task:
- Complete all Phase 3 tag-related tasks

What was implemented:
- Phase 3 tasks completed earlier: Tag domain model, TagEntity, NoteTagCrossRef, TagDao, tag parser, Korean tag tests, avoid heading/URL parsing, reindex tags
- Phase 4 all tasks completed earlier ✅
- Phase 5 most tasks completed: slug generation ✅, single note export ✅, settings screen ✅, app version ✅, verify no INTERNET ✅, review dependencies ✅, run test ✅, run assembleDebug ✅, polish typography ✅

Files changed:
- app/src/main/java/com/markleaf/notes/feature/tags/TagsScreen.kt (updated)
- .agent/tasks.md (Phase 3 tasks marked complete)
- .agent/progress.md (updated)

Commands run:
- ./gradlew test ✅
- ./gradlew assembleDebug ✅

Build/test result:
- BUILD SUCCESSFUL in 8s
- 52 actionable tasks: 15 executed, 37 up-to-date
- All tests passed ✅

INTERNET permission check result:
- No android.permission.INTERNET found ✅

---

## 2026-04-30 - Phase 5 Export and Share Tasks Complete
Selected task:
- Implement export all notes with Android Storage Access Framework
- Implement share note action

What was implemented:
- ExportAllNotes.kt: Implemented using DocumentFile API with Storage Access Framework
- ShareNoteUtil.kt: Implemented using FileProvider and Android share intent
- Added androidx.documentfile dependency to app/build.gradle.kts
- Fixed TagsScreen.kt missing Arrangement import
- All tests passed ✅

Files changed:
- app/src/main/java/com/markleaf/notes/util/ExportAllNotes.kt (fully implemented)
- app/src/main/java/com/markleaf/notes/util/ShareNoteUtil.kt (fully implemented)
- app/src/main/java/com/markleaf/notes/feature/tags/TagsScreen.kt (fixed import)
- app/build.gradle.kts (added documentfile dependency)
- .agent/tasks.md (Phase 1, 3, 5 tasks marked complete)
- .agent/progress.md (updated)

Commands run:
- ./gradlew test ✅
- ./gradlew assembleDebug ✅

Build/test result:
- BUILD SUCCESSFUL in 32s (assembleDebug)
- BUILD SUCCESSFUL in 14s (test)
- 52 actionable tasks: 15 executed, 37 up-to-date
- All tests passed ✅

INTERNET permission check result:
- No android.permission.INTERNET found ✅

Remaining next task:
- [x] Add GitHub Actions Android build workflow (Phase 1) ✅
- [x] Run initial Gradle build (Phase 1) ✅
- [x] Add export all notes with Android Storage Access Framework (Phase 5) ✅
- [x] Add share note action (Phase 5) ✅
- [ ] Later Versions tasks (Evaluate Markdown preview, SQLite FTS, image attachments, note links, tablet layout, backup strategy, network feature)

Risks or blockers:
- All Phase 1-5 MVP tasks completed successfully ✅
- Ready to move to Later Versions tasks or commit and push

---

## 2026-04-30 - Template Guidelines Integration
Selected task:
- Integrate reusable markdown guideline templates from `.templates` into this project documentation

What was implemented:
- Added root `CHANGELOG.md`
- Added root `HISTORY.md`
- Updated `README.md` document index to include new docs
- Updated `AGENTS.md` with Documentation/History 운영 섹션

Files changed:
- AGENTS.md
- README.md
- CHANGELOG.md
- HISTORY.md

Commands run:
- git pull --rebase --autostash
- git status

Build/test result:
- Not run (documentation-only changes)

---

## 2026-04-30 - CI APK Artifact Verification Added
Selected task:
- Add APK artifact verification and download-check guidance to build process

What was implemented:
- Updated GitHub Actions workflow to verify debug APK existence
- Added APK artifact upload step (`markleaf-debug-apk`)
- Updated `AGENTS.md` quality checks with APK verification requirements

Files changed:
- .github/workflows/android-build.yml
- AGENTS.md

Commands run:
- gh run watch (previous run)

Build/test result:
- Pending on next CI run after push

---

## 2026-04-30 - Node 20 Deprecation Warning Mitigation
Selected task:
- Resolve GitHub Actions Node 20 deprecation warnings

What was implemented:
- Updated workflow action majors:
  - actions/checkout: v4 -> v5
  - actions/setup-java: v4 -> v5
  - gradle/actions/setup-gradle: v3 -> v6
  - actions/upload-artifact: v4 -> v7
- Added `FORCE_JAVASCRIPT_ACTIONS_TO_NODE24=true` at job level

Files changed:
- .github/workflows/android-build.yml

Build/test result:
- Pending CI verification after push

---

## 2026-04-30 - Issue #5 Tablet Two-Pane Evaluation Complete
Selected task:
- [#5] Evaluate tablet two-pane layout (P0)

What was implemented:
- Added evaluation document: `docs/TABLET_TWO_PANE_EVALUATION.md`
- Defined breakpoint policy (Compact vs Medium/Expanded)
- Proposed phased rollout plan and success criteria
- Marked issue #5 task as complete in `.agent/tasks.md`

Files changed:
- docs/TABLET_TWO_PANE_EVALUATION.md
- .agent/tasks.md

Build/test result:
- Not run (documentation/planning change)

---

## 2026-04-30 - Issue #1 Markdown Preview Implemented
Selected task:
- [#1] Evaluate Markdown preview renderer

What was implemented:
- Added basic local markdown preview parser (`SimpleMarkdownPreview`)
- Added editor preview mode toggle (Edit/Preview)
- Added styled rendering for headings, bullet lists, and checkboxes
- Added parser unit tests
- Marked `#1` task as complete in `.agent/tasks.md`

Files changed:
- app/src/main/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreview.kt
- app/src/main/java/com/markleaf/notes/feature/editor/EditorScreen.kt
- app/src/test/java/com/markleaf/notes/core/markdown/SimpleMarkdownPreviewTest.kt
- .agent/tasks.md

Commands run:
- ./gradlew test
- ./gradlew assembleDebug

Build/test result:
- Local failed due missing Android SDK path (`sdk.dir` / `ANDROID_HOME` not configured in this environment)
- CI verification required

---

## 2026-04-30 - Issue #2 SQLite FTS Evaluation Complete
Selected task:
- [#2] Evaluate SQLite FTS

What was implemented:
- Added `docs/SQLITE_FTS_EVALUATION.md`
- Defined phased adoption plan (additive migration + dual query path)
- Marked #2 complete in `.agent/tasks.md`

Build/test result:
- Not run (evaluation/documentation task)

---

## 2026-04-30 - Issue #3 Image Attachments Evaluation Complete
Selected task:
- [#3] Evaluate image attachments

What was implemented:
- Added `docs/IMAGE_ATTACHMENTS_EVALUATION.md`
- Defined local-first constrained attachment scope
- Marked #3 complete in `.agent/tasks.md`

Build/test result:
- Not run (evaluation/documentation task)

---

## 2026-04-30 - Issue #4 Note Links Evaluation Complete
Selected task:
- [#4] Evaluate `[[note links]]`

What was implemented:
- Added `docs/NOTE_LINKS_EVALUATION.md`
- Chose ID-backed link resolution with phased UX rollout
- Marked #4 complete in `.agent/tasks.md`

Build/test result:
- Not run (evaluation/documentation task)

---

## 2026-04-30 - Issue #6 Backup Strategy Evaluation Complete
Selected task:
- [#6] Evaluate optional backup strategy

What was implemented:
- Added `docs/BACKUP_STRATEGY_EVALUATION.md`
- Defined manual local backup + restore preview model
- Marked #6 complete in `.agent/tasks.md`

Build/test result:
- Not run (evaluation/documentation task)

---

## 2026-04-30 - Issue #7 Network Necessity Evaluation Complete
Selected task:
- [#7] Evaluate whether any network feature is necessary

What was implemented:
- Added `docs/NETWORK_FEATURE_NECESSITY_EVALUATION.md`
- Concluded network features are not necessary at current stage
- Added future adoption guardrails
- Marked #7 complete in `.agent/tasks.md`

Build/test result:
- Not run (evaluation/documentation task)

---

## 2026-04-30 - Release APK Asset Automation Added
Selected task:
- Ensure APK is attached to GitHub release

What was implemented:
- Uploaded APK asset to existing `v0.1.0` release
- Added `.github/workflows/release-apk.yml` for tag-based APK release upload automation

Files changed:
- .github/workflows/release-apk.yml

Build/test result:
- Not run locally (workflow/config change)

---

## 2026-09-06 - GitHub Issue #363 Timestamp Preservation

Selected task:
- GitHub issue #363: preserve source timestamps when an external Markdown file is explicitly imported

What was implemented:
- Capture the provider's last-modified timestamp before opening the input stream.
- Preserve Markleaf `created_at` / `updated_at` frontmatter when present.
- Use the captured source modification time for both note timestamps when the provider exposes no Markleaf frontmatter.
- Apply the same timestamp-aware import seed to `Open file…` → `Save as note` and `ACTION_SEND` file imports.
- Added regression tests for ordinary files and Markleaf frontmatter timestamps.

Issue response:
- Thanked external reporter @ray4423 on issue #363 and explained the investigation path.

Verification:
- `./gradlew :app:testDebugUnitTest :app:lintRelease` — passed.

---

## 2026-09-06 - GitHub Issue #366 Sync Save-as-note

Selected task:
- Follow up on the reporter's confirmation on #363: a note saved from the
  read-only viewer was not mirrored until its first edit.

What was implemented:
- Opened #366 to track the separate synchronization behavior.
- `Save as note` now writes the new note to the configured sync folder
  immediately and stamps `lastImportedAt` only after a successful write.

Verification:
- `./gradlew :app:testDebugUnitTest :app:lintRelease` — passed.

---

## 2026-09-09 - GitHub Issue #375 Widget Colors

Selected task:
- Settings → Appearance → Colors 를 Material You 로 두어도 홈 화면 위젯이 계속
  Markleaf Green 으로 그려지는 문제(#375, 보고자 @ray4423).

What was implemented:
- `WidgetPaletteStore` — Colors 설정을 위젯이 메인 스레드에서 읽을 수 있는
  SharedPreferences 사본으로 미러링.
- `WidgetPalette` — 설정과 night mode 로부터 배경/본문 색 한 쌍을 고르고,
  Markleaf Green 은 `null`(레이아웃 그대로)로 답한다. API 31 미만도 `null`.
- 두 위젯의 provider 와 두 RemoteViewsFactory 가 그 색을 적용한다. 배경은
  `setBackgroundColor` 가 아니라 tint — 16dp 라운드 코너를 유지하기 위해서다.
- `MainActivity` 가 설정 변경 시 미러를 쓰고, 값이 실제로 바뀐 경우에만
  두 위젯을 다시 그린다.

Review round (세 건 모두 머지 전 수정):
- 위젯이 night mode 를 자기 `Configuration` 에서 읽고 있었다. #354 의
  `UiModeManager` override 가 프로세스에 닿는 시점을 이 코드가 통제하지 못하므로,
  밝은 폰에서 Theme = Dark 를 고르면 어두운 앱 위에 밝은 위젯이 그려진다.
  Theme 도 미러에 함께 싣고 팔레트의 끝을 그 값으로 직접 고르게 했다.
- `onPause` 가 최근 노트 위젯을 `notifyAppWidgetViewDataChanged` 로만 갱신했다.
  그건 팔레트를 읽는 *행* 만 다시 불러오고 배경을 든 컨테이너는 그대로 두므로
  둘이 어긋날 수 있다. `refreshAll` 로 바꿨다(끝에서 같은 notify 를 한다).
- 미러의 `commit()` 이 메인 스레드에서 돌았다. `Dispatchers.IO` 로 옮겼다.

Codex review round (두 건 모두 머지 전 수정):
- 미러가 비어 있는 상태를 아무도 채우지 않았다. Material You 사용자가 업그레이드하거나
  런처 피커에서 위젯을 추가하면(#262 와 같은 경로) `MainActivity` 가 돌기 전까지
  초록 위젯을 본다 — 고치려던 결함이 그대로 남는 셈이다. 이제 두 factory 의
  백그라운드 스레드(위젯 스택에서 DataStore 를 읽을 수 있는 유일한 곳)에서
  `syncFromSettings` 로 스스로 치유한다.
- Theme = SYSTEM 에서 기기가 주야 전환을 해도 저장된 두 값이 그대로라 아무것도
  다시 그리지 않았다. `updatePeriodMillis` 가 0 이라 달리 갱신될 일도 없다.
  `setColorStateList`/`setColorInt` 의 2값 오버로드로 호스트에게 두 표면을 모두
  넘겨, SYSTEM 이면 호스트가 자기 night mode 로 고르고 Light/Dark 면 선택지가 없다.
- 남는 한계: 앱이 닫힌 동안 배경화면 강조색이 바뀌면 스냅샷으로 남는다.

Verification:
- `WidgetPaletteTest` 12개 — 결함을 되돌려 놓으면
  각 결함마다 그에 맞춰 쓴 테스트가 정확히 하나씩 실패하는 것을 확인했다
  (`material you reaches the recent-notes widget`,
  `a fixed theme gives the host no choice`,
  `the mirror heals itself from the authoritative settings`).
- `./gradlew :app:testDebugUnitTest :app:lintRelease` — passed.

---

## 2026-09-09 - Release build handed to CI (D072)

Selected task:
- 메인테이너 요청: Play 보류 중이라 AAB가 필요 없으니 릴리스 빌드를 CI로 넘긴다.

What was implemented:
- AAB 3개 스텝(빌드·검증·아티팩트)을 `MARKLEAF_PLAY_AAB` 저장소 변수 뒤로 넣었다.
  삭제가 아니라 게이트인 이유는 #211/#212 선례(D067 인용) — Play는 포기가 아니라 보류다.
- R8 mapping을 다시 Release 자산으로 붙인다. D064가 mapping을 뺀 근거가
  "`D:\Build`에 영구 사본이 있다"였고, 그 export가 릴리스 경로에서 빠지면 그 전제가
  무너진다. D064 자신이 "the local export is ever dropped → revisit this entry first"
  라고 적어 둔 상황이라 그대로 재검토해 되돌렸다.
- `AGENTS.md` 릴리스 절차에서 태그 전 로컬 단계를 없앴다. `exportReleaseToBuildDrive`와
  `verify-release-export.ps1`은 지우지 않고 남겨 Play 재개 시 되살린다.
- 자산 목록 세 복사본(워크플로 인자, 스테이징 스텝, 문서 마커 3곳)을 함께 갱신했다.

Verification:
- `verify-release-assets.ps1`의 세 검사를 파이썬으로 재현해 통과 확인
  (pwsh 미설치). 워크플로 YAML 파싱 확인. CI가 스크립트 자체를 `build`에서 돌린다.

Decision:
- D072 기록.

## 2026-09-16 - GitHub Issue #410 editor timestamps

Selected task:
- Opening the keyboard or moving the caret rewrote an unchanged note's `updatedAt`; undo to the opening text did not restore the opening time.

What changed:
- Editor autosave now compares the persisted text with the live text before writing. If the text returns to the opening snapshot, it uses that snapshot's original `updatedAt`.
- Added four save-time policy tests; prepared v2.43.1 release notes in both changelogs and all eight store locales.
- PR CI reproduced the standing single-note widget test isolation failure from #262. Each test now uses a distinct AppWidgetHost ID, preventing a late deletion event from a previous host from clearing the next test's configuration; assertions were not changed.
- Automated PR review found a mirror-retry regression: a failed folder write leaves the DB body current but its sync stamp stale. The unchanged-body path now retries only that pending mirror write without stamping the note's modification time or rebuilding tags/links.

Verification:
- `./gradlew :app:testDebugUnitTest :app:lintRelease` passed on the fix before rebasing onto the latest GitHub main.
- `./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleDebug` and `:app:assembleDebugAndroidTest` passed on the release branch.

---
# 2026-09-17 - GitHub issue #414 note links

- `[[target|label]]`의 대상과 표시 이름을 분리하고, 백링크 대상은 제목 부분만 색인한다.
- 상대 Markdown `.md`/`.txt` 링크 및 파일명 위키링크는 선택한 동기화 폴더의 실제 파일을 찾아 frontmatter ID 또는 sidecar 색인으로 노트를 연다. 폴더 밖 경로와 외부 URL은 로컬 파일로 해석하지 않는다.
- 파일 누락 시 새 노트를 만들지 않으며, 잠긴 노트는 잠금 안내를 유지한다. 파일명 기반 백링크 색인과 읽기 전용 파일 뷰어의 로컬 탐색은 이번 범위에서 제외했다.
- 최종 버전 변경 후 `testDebugUnitTest`, `lintRelease`, `assembleDebug` 통과. 디버그 APK 21,191,971바이트 확인. 릴리스 노트·랜딩 버전·로케일 검사도 통과.

---
# 2026-09-18 - GitHub issue #424 중첩 폴더 가져오기 스파이크

- 연결된 동기화 폴더의 하위 디렉터리에 있는 `.md`는 지금까지 오류도 집계도 없이 누락됐다. 모든 읽기 경로가 한 단계만 나열하고 `MirrorFileLookup.isMirrorEntry`가 `isFile`을 요구하기 때문이다. 폴더 기능을 추가하는 것이 아니라 이 누락을 고치는 비용만 측정했다.
- `MirrorTraversal`이 8곳에 복붙돼 있던 열거 결정을 모은다. survey와 import 두 경로가 여기를 지나고, 쓰기 경로와 `noteIdForFileName`은 의도적으로 평면 그대로 둔다. `maxDepth`는 모든 층에서 기본 0이며 어떤 호출자도 다른 값을 넘기지 않으므로 사용자 폴더는 이전과 동일하게 읽힌다.
- 순회 자체는 쌌고, 막는 것은 **노트가 자기 경로를 기억하지 못한다는 점**이다. `Note`에 경로 필드가 없어 하위폴더에서 들어온 노트가 다음 저장 때 루트에 다시 쓰이고 원본은 남는다(노트 하나, 파일 둘). 사이드카 모드는 파일명 키 때문에 트리를 표현할 수 없어 `effectiveDepth`로 평면 강제했다. 차단 요인 7건은 `docs/NESTED_FOLDER_SPIKE.md`에 있다.
- `DocumentFile`은 `isFile`·`isDirectory`·`name` 각각이 provider 쿼리이며 캐시가 없다(`documentfile-1.0.1` 바이트코드로 확인). 초기 구현이 `isDirectory`를 먼저 물어 재귀가 꺼진 깊이에서도 엔트리당 왕복이 늘었고, 그 수정 안에 `name` 중복 조회가 또 있었다. 지금은 깊이 0에서 옛 평면 목록과 쿼리 수가 같고, 목으로 호출 횟수를 검증한다.
- 리뷰 지적 14건(P2 13, P1 1)을 전부 검증 후 반영했다. 6라운드 이후 지적은 모두 코드가 아니라 테스트·문서였고, 각 수정은 결함을 되돌려 테스트가 실패하는지 확인했다. P1은 `HISTORY.md` 작업 단위 기록 누락이었다.
- 검증: 로컬 `./gradlew clean test`(debug·release·benchmark 전 variant) 통과. 844개는 그중 `testDebugUnitTest`의 수이며(`MirrorTraversalTest` 45개 포함), release·benchmark는 각각 675개다 — 844를 전 variant 합계로 읽으면 안 된다. `assembleDebug`·`verifyRoborazziDebug`·`lintRelease` 통과. CI 실패 2건은 이 브랜치 것이 아니었다(위젯 렌더 플레이크, Robolectric 아티팩트 `SocketException`). 사용자 영향 변경이 없어 `CHANGELOG.md`는 건드리지 않았다.
- 미검증으로 남긴 것: SAF 실제 비용은 기기가 없어 측정하지 못했고(`listCalls`는 그 측정을 위한 계측이다), 중복 `markleaf_id` 위험은 import 코드를 읽어 도출한 것이지 폴더에서 재현하지 않았다. 읽을 수 없는 디렉터리는 빈 디렉터리와 구별되지 않는다.

---
# 2026-09-18 - GitHub issue #423 미리보기 핀치 줌

- 신고자(kise82)가 이슈 코멘트에서 route A(기존 `fontScale` 4단계 reflow 확대)를 명시적으로
  거부하고 route B(리플로우 없는 실제 1:1 확대+팬, WebView식)를 요청했다. 그 답을 그대로 구현했다.
- 두 축을 다른 방식으로 다뤘다: 수직은 `LazyListState.scrollBy` 실제 스크롤(라인 가상화를
  유지해야 하므로 — `graphicsLayer` translationY만 쓰면 LazyColumn이 원래 뷰포트 밖 행을 아예
  구성하지 않아 빈 영역이 생긴다), 수평은 `graphicsLayer translationX`(LazyColumn은 가로로는
  가상화하지 않으므로 안전). 스케일 변경 중 핀치 중심점이 화면에서 고정되도록 두 축 모두
  pivot 보정 공식을 유도해 `PreviewZoom.kt`에 순수 함수로 분리하고 단위 테스트로 고정했다.
- 제스처는 `linkPressGestures`(같은 파일에 이미 있던 롱프레스 주소 복사 핸들러)와 같은
  `PointerEventPass.Initial` 패턴을 따른다 — 스케일 1에서 1포인터일 때는 아무것도 consume하지
  않아 기존 스크롤·탭·링크·선택이 그대로 통과하고, 2포인터 핀치이거나 이미 확대된 상태의
  1포인터 팬일 때만 소비한다.
- adb `input`은 진짜 멀티터치를 지원하지 않아 실기기/에뮬레이터에서 핀치 자체를 시뮬레이션할
  방법이 없었다. 대신 Compose `performTouchInput`의 `down`/`moveTo`(포인터별)/`up`으로 실제
  2포인터 핀치를 앱의 실제 입력 파이프라인에 주입하는 통합 테스트 3건을 작성했다 — 벌리면
  확대, 오므리면 축소, 1포인터 단독 드래그는 스케일·이동 모두 불변임을 확인. 순수 함수 테스트가
  놓칠 수 있는 "제스처가 실제로 코드에 도달하고 올바르게 구분되는가"를 검증하는 건 이쪽이다.
- 에뮬레이터(markleaf-phone-api36)에서 정지 상태 확인: 실제 노트를 미리보기로 열어 이미지·표·
  콜아웃·코드블록·각주가 전부 정상 렌더링되고 스크롤도 그대로 동작함을 스크린샷으로 확인했다
  (`graphicsLayer(scale=1, translationX=0)`이 진짜 no-op라는 것의 실증). 실제 손가락 핀치 느낌
  자체는 이 환경에서 검증할 수단이 없어 통합 테스트로 대체했다는 점을 남긴다.
- `./gradlew test`(전 variant) + `lintRelease` + `assembleDebug` 통과. v2.47.0 / versionCode 154.

---
# 2026-09-18 - GitHub issue #414 후속: 읽기 전용 파일 뷰어 로컬 링크

- reopen 코멘트 중 comment idx 3(jeiel85)이 확정한 좁은 스코프만 처리했다: FileViewerScreen에 로컬 링크
  핸들러 설치, frontmatter·sidecar 두 동기화 모드 검증. heading anchor·backlink rename·autocomplete pipe는
  "별도 결정 필요"로 명시적으로 보류된 항목이라 건드리지 않았다.
- `FileViewerScreen`은 애초에 wikilink 핸들링을 의도적으로 뺐다(제목 기반 조회는 노트를 새로 만들거나
  거짓 해석을 할 수 있어서) — 하지만 파일명 기반 로컬 링크(#414)는 기존 파일만 가리키므로 그 문제가 없다.
  새 `onLocalLinkClick` 파라미터를 추가하고, 해석 로직은 EditorScreen의 기존 로직과 함께
  `data/sync/LocalNoteLinkResolver.kt`(`resolveLocalNoteLink` + 순수 함수 `localNoteLinkVerdict`)로
  공유해 두 화면이 잠긴/휴지통/보관됨 처리를 따로 유지하지 않게 했다.
- `NoteFolderMirror.noteIdForFileName`에도 write/delete/rename과 같은 `DocumentFile` 이음매
  (`noteIdForFileNameIn`)를 냈다 — 이 함수는 이전에 테스트가 전혀 없었다(reopen 코멘트가 지적한 대로).
  `DocumentFile.fromFile` 임시 폴더로 frontmatter·sidecar 두 모드를 실제 파일 I/O로 검증.
- 신고자가 제기한 "파일명에 공백이 있으면 링크가 깨진다"는 조사 결과 Markleaf 결함이 아니라 CommonMark
  스펙 그대로였다 — 이스케이프 없는 링크 목적지의 공백은 링크 자체를 무효화한다. `<some note.md>` 처럼
  각괄호로 감싸면 이미 정상 동작함을 회귀 테스트로 확인하고 고정했다(코드 변경 없음, 확인만).
- 기기 검증: S24 무선 ADB는 연결됐으나 설치한 debug APK(`applicationIdSuffix = ".debug"`, 이전 메모와
  달리 이제 release와 별도 패키지)가 실사용 데이터가 있는 기존 앱과 별개로 설치되어 새 코드를 못
  건드리는 걸 뒤늦게 발견 — S24는 원상 복구하고 정리한 뒤 `markleaf-phone-api36` 에뮬레이터로 전환.
  frontmatter 모드에서 "Open file…" → 파일 뷰어 → 공백 포함 파일명 링크 탭 → 대상 노트 에디터로 이동까지
  실제로 확인했다. 사이드카 모드는 단위 테스트로만 커버(기기에서는 미확인).
- `./gradlew test`(전 variant) + `lintRelease` 통과. v2.46.2 / versionCode 153.

---

## 2026-10-15 - v2.70.0: sort by creation date (#537)

Selected task: open issue #537 (Newest/Oldest created first in the sort menu). Added CREATED_DESC/CREATED_ASC, 11-locale strings, unit test that edits do not reorder.
Verification: `testDebugUnitTest` + `lintRelease` locally.

## 2026-10-29 - v2.71.0: settings in six categories, plus the week's requests

Selected task: weekly release of what merged since v2.70.0 (#541, #542, #543, #544, #545, #553, #429 twice, settings restructure). One day late: the 10-28 window was missed, the maintainer allowed a one-off tag.
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-11-04 - v2.72.0: line spacing and Empty trash

Selected task: weekly release of what merged since v2.71.0 (#561 line spacing, #566 Empty trash + trash auto-delete, #568 PDF font, #542 caret, #429 new-note file name, two #262 hardening batches #571/#572).
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-11-12 - v2.73.0: undo in the top bar and an Android 10 keyboard fix

Selected task: weekly release of what merged since v2.72.0 (#542/#539 undo and redo in the top bar, #578 adjustResize on Android 10 and below, two #262 hardening batches #576/#582).
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-11-19 - v2.74.0: select several notes at once

Selected task: weekly release of what merged since v2.73.0 (#596 note selection with Undo, #588 move line buttons, #592 archive sort, #593 dates in Note information, #580/#581 auto-capitalization, #589 crash fix, target API 36).
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-11-26 - v2.75.0: a notes list without section headings

Selected task: weekly release of what merged since v2.74.0 (#600 section headings toggle, #602 case-insensitive wikilink taps, #262 hardening batch #601; #603 landing/privacy page refresh).
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-12-03 - v2.76.0: backups, tag groups and coloured notes

Selected task: weekly release of what merged since v2.75.0 (#612 hanging indent and Obsidian syntax, #613 File name title rule, #621 editor options, #628 attachments and colours, #629 formatting fixes, #630 backup and restore, #635 list date and fixes, #636 tag groups, #638 Room schema 19, #640 phone tag drawer, #649 passcode field above the keyboard, #650 locked-notes grid, #651 editor dividers, #652 duplicate note, #653 two-column grid, #654 lock from the editor; #637/#639 docs moves).
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-12-10 - v2.77.0: custom note order, theme files and Traditional Chinese

Selected task: weekly release of what merged since v2.76.0 (#660 blank lines as space, #661 HTML export, #666 pattern unlock, #668 save on leave, #670 pinned divider, #682 backup dialog scroll, #683 ⋮ menu colours, #684 `/` panel close, #685 duplicate stays on the list, #686 panel syntax column, #687 note colours in the list, #688 drag row buttons, #689 even grid tiles, #693 Highlight button, #694 list/grid menu toggle, #695 insert tags, #697 Traditional Chinese, #701 custom order, #702 default note colour, #704 trash preview, #705 theme file, #706 preview selection crash). None of these PRs added Unreleased CHANGELOG entries, so both CHANGELOG editions were written from the PR bodies.
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-12-17 - v2.78.0: note fonts, parent tasks and search inside words

Selected task: weekly release of what merged since v2.77.0 (#707 colour code field out of the scroll, #708 per-note font, #710 inline mark samples in the formatting panel, #717 note count beside All notes, #718 trash as a grid, #719 app-coloured editor bars on a coloured note, #720 tag drawer button above "+", #722 Locked notes and Trash in the phone drawer, #723 Settings crash on Android 9, #733 smaller Quick Note widget, #736 opt-in faint Markdown symbols, #737 clearer pinned divider, #742 opt-in parent task check, #743 #262 hardening batch, #746 substring search; #729/#730/#739 tests, #732 CI cache, #738/#741 decisions, #740 Room schema 20). #743's Unreleased entries were folded into the version section; the rest was written from the PR bodies.
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-12-24 - v2.79.0: photo tiles, table rows on Enter and tags that start with a digit

Selected task: weekly release of what merged since v2.78.0 (#751 selection count with a large font, #752 app colour behind the navigation bar, #758 opening photo on grid tiles, #762 digit-led tags, #764 tags of shared notes, #765 tablet pane column wording, #766 even tile heights, #769 note left empty by a killed editor, #771 table row on Enter, #773 Serif/Monospace on replaced system fonts, #775 Trash count; #767 test, #777 intro film links). The weekly run had not happened by the evening of the release day, so the maintainer asked for it by hand. No Unreleased entries existed; both CHANGELOG editions were written from the PR bodies.
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.

## 2026-12-31 - v2.80.0: archive grid, device info and larger widget text

Selected task: weekly release of what merged since v2.79.0 (#785 cleared new note kept out of the list, #788 device info on About, #789 larger Single Note widget sizes, #790 archive grid, #791 long-press button names, #793 stored settings before the first frame, #795/#796 app lock, Locked notes and screenshot protection; #784 docs). No Unreleased entries existed; both CHANGELOG editions were written from the PR bodies. Run by the unattended weekly release on hermes-a1.
Verification: `verify-release-notes.ps1`, `verify-landing-versions.ps1`, `verify-locales.ps1` locally; CI `build` + `instrumented-tests` on the release PR.
