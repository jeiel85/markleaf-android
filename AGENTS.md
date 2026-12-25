# AGENTS.md

이 문서는 Markleaf 프로젝트에서 AI 코딩 에이전트가 매번 반드시 읽어야 하는 작업 규칙입니다.

## Project

Markleaf는 Android용 가벼운 로컬 우선 Markdown 메모 앱입니다.

Repository:

```text
https://github.com/jeiel85/markleaf-android.git
```

Source of truth:

```text
docs/AGENT_SPEC.md
```

Application ID:

```text
com.markleaf.notes
```

## Non-Negotiable Rules

다음 규칙은 MVP에서 절대 어기지 않습니다.

- Android `applicationId`는 반드시 `com.markleaf.notes`를 사용한다. 출시되는 모든 빌드(release·benchmark)가 이 id를 그대로 쓴다는 뜻이다. debug 빌드만 `applicationIdSuffix = ".debug"`로 `com.markleaf.notes.debug`가 되며(#319), 이는 설치된 실사용 앱을 지우지 않고 검증하기 위한 것이다 — `defaultConfig.applicationId`는 바뀌지 않는다. 따라서 코드·스크립트는 application id를 문자열로 박지 말고 `BuildConfig.APPLICATION_ID`·`context.packageName`·`${applicationId}`로 파생시킨다.
  - **예외 — 인텐트 action 이름.** 앱이 스스로 만들어 받는 인텐트의 action(`com.markleaf.notes.ACTION_CREATE_NOTE`, `ACTION_OPEN_NOTE`, `ACTION_SEARCH` …)은 코드 네임스페이스로 고정하고 application id에서 파생시키지 않는다. 컴포넌트를 명시한 인텐트라 action은 앱 안의 라우팅 라벨일 뿐이고, 홈 화면에 고정된 위젯·바로가기가 그 문자열을 저장해 두므로 바꾸면 이미 놓인 것들이 조용히 죽는다. Codex가 #489에서 `ACTION_SEARCH`를 "하드코딩된 application id"로 짚었던 것이 이 경우다(#262).
- **스토어 배포 산출물**(F-Droid·Play)에는 `android.permission.INTERNET`을 추가하지 않는다.
  속성 게이트 뒤의 사이드로드 전용 빌드만 예외이며, 그 범위는 `docs/AGENT_SPEC.md` §15.9가
  규정한다(D073·D074, 2026-09-13 승인). 노트·태그·첨부·메타데이터가 기기를 떠나지 않는다는
  원칙은 **어떤 빌드에서도 예외가 없다.**
- MVP에서는 API 연동을 추가하지 않는다.
- MVP에서는 로그인/계정 기능을 추가하지 않는다.
- MVP에서는 분석, 광고, 추적 기능을 추가하지 않는다.
- MVP에서는 Firebase, remote config, proprietary crash reporting SDK, closed SDK를 추가하지 않는다.
- 프로젝트는 F-Droid 친화적으로 유지한다.
- 사용자의 노트, 태그, 메타데이터는 사용자가 직접 export/share 하기 전까지 기기 밖으로 나가지 않는다.
- 기존 메모 앱의 이름, 아이콘, 색상, 화면 구성, 문구, 브랜딩을 복사하지 않는다.
- 기능 수보다 속도, 안정성, 디자인, 데이터 소유권을 우선한다.

## Preferred Stack

- Kotlin
- Jetpack Compose
- Material 3
- Room
- DataStore
- Kotlin Coroutines + Flow
- Gradle Kotlin DSL

## Workflow For Each Ralph Loop

각 루프에서는 다음 순서를 따른다.

1. `AGENTS.md`를 읽는다.
2. `docs/AGENT_SPEC.md`를 읽는다.
3. `.agent/tasks.md`를 읽는다.
4. `.agent/progress.md`를 읽는다.
5. `.agent/decisions.md`를 읽는다.
6. 가장 우선순위가 높은 첫 번째 unchecked task를 하나만 선택한다.
7. 선택한 task 하나만 구현한다.
8. 관련 테스트 또는 빌드를 실행한다.
9. 실패하면 원인을 읽고 수정한 뒤 다시 실행한다.
10. 완료되면 `.agent/tasks.md`를 갱신한다.
11. `.agent/progress.md`에 진행 기록을 남긴다.
12. 중요한 결정은 `.agent/decisions.md`에 기록한다.
13. 체크가 통과하면 commit한다.

## Quality Checks

가능하면 다음 명령을 사용한다.

```bash
./gradlew test
./gradlew assembleDebug
```

CI 또는 릴리즈 검증 시에는 APK 산출물 확인을 반드시 포함한다.

- `app/build/outputs/apk/debug/app-debug.apk` 파일 존재 여부 확인
- GitHub Release에서 APK 다운로드 가능 여부와 크기가 0보다 큰지 확인
- **태그 전 로컬 검증은 없다(D072).** `verify-release-export.ps1`은 `D:\Build`를 보는
  스크립트인데 그 export가 릴리스 경로에서 빠졌다. 릴리스 자산은 태그 런이 만들어
  GitHub Release에 붙이므로, 확인할 곳은 Release 페이지다 — APK와 mapping 두 개.
  Play Alpha에 올리는 서명 AAB도 태그 런이 만든다(`markleaf-release-aab` 아티팩트,
  [GitHub 이슈 대응](#github-이슈-대응) 4단계) — 그래서 이 검증은 여전히 쓰지 않는다.
- **GitLab 쪽 검증은 해당 없음이다 — GitLab은 아무것도 발행·미러하지 않는다(D067·D068).**
  `GITLAB_RELEASE_MIRROR`와 `GITLAB_REF_MIRROR` 둘 다 미설정이라 릴리스 발행 스텝 2개와
  `mirror-push`·`mirror-check`가 전부 skip 된다. GitLab `main`은 v2.32.4 시점에 얼어
  있고 태그도 GitHub에만 민다. 되살리는 절차는 `docs/mirror-runbook.md` "현재 상태" 참조.
- **태그 런의 `release` 잡은 이제 녹색이어야 한다.** 2026-08-05~08-14 사이에는 `Publish
  the GitLab release`가 매 태그마다 403으로 실패해 "빨간 `release` 잡 = 릴리스 실패
  아님"이라는 예외를 두었지만, 그 스텝이 skip 되는 지금은 그 예외가 없다. 지금 `release`
  잡이 빨갛다면 GitLab 문제가 아니므로 스텝 목록을 보고 진짜 원인을 찾을 것.
- **옛 태그의 런을 재실행하면 Latest를 빼앗는다.** 더 새 버전이 나간 뒤 이전 태그의
  `release` 잡을 다시 돌리면 그 Release가 나중에 발행되어 GitHub가 **Latest**를 그쪽으로
  옮긴다. 사이드로드 업데이터가 읽는 `releases/latest/download/update.json`도 따라서 옛
  버전을 가리키게 된다(2026-09-21 v2.50.0 재실행 때 실제로 일어났다, #262 `## v2.51.0`).
  재실행했다면 `gh release edit <가장 새 태그> --latest`로 되돌리고, `gh release list`만이
  아니라 `latest/download/update.json` 리다이렉트가 새 버전을 가리키는지까지 확인한다 —
  그때는 리다이렉트가 API보다 몇 분 늦게 따라왔다.
- **CI의 `./gradlew test`는 첫 실패 직후에 멈춘다.** `build`·`release` 잡의 테스트 스텝은
  `-Pmarkleaf.testFailFast=true`를 넘겨 `failFast`를 켜고(클래스 단위라 이미 진행 중인 클래스
  하나는 더 돌 수 있다. 로컬 실행과 `verifyRoborazziDebug`는 그대로 전부 보여 준다), 실패하면 `unit-test-report-build` / `unit-test-report-release`
  아티팩트(HTML 리포트 + XML, 7일)가 남는다. Compose 테스트 하나가 잘못 실패하면 같은 JVM의
  뒤 테스트가 전부 60초씩 유휴 타임아웃을 기다려 런이 1시간 넘게 도는 알려진 flake(#262
  `## v2.51.0`)가 있어서다 — 그 런이 빨갛다면 첫 실패의 스택을 아티팩트에서 먼저 볼 것.

### Codex 리뷰가 오지 않을 때

PR마다 `chatgpt-codex-connector[bot]`가 리뷰한다. 지적은 인라인 코멘트(`/pulls/N/comments`)로,
지적 0건은 PR 👍 reaction으로 온다. 사용량 한도에 걸리면 리뷰 대신 "usage limits" 안내
**이슈 코멘트**만 남는다 — 그래서 인라인 코멘트가 0건이어도 "지적 없음"이 아닐 수 있다.
#491~#496, #524, #529가 이렇게 지나갔고, 그때마다 같은 질문이 #262에 쌓였다.

- **한도 안내가 왔으면 대체 리뷰 없이 머지하지 않는다.** `/code-review`(high)나 독립
  에이전트 리뷰로 대신하고, PR 본문에 그 사실을 남긴다 — 예:
  `Codex: unavailable (usage limit). Reviewed with /code-review high: 3 findings, all fixed.`
- **머지 전에 한도가 풀리면 `@codex review`로 다시 요청한다.** 이미 머지했으면 소급해
  요청하지 않는다 — 대체 리뷰가 그 커밋을 봤다.
- **Codex는 PR이 열릴 때 리뷰한다.** 그 뒤에 커밋을 더 푸시하면(릴리스 커밋 포함, #531)
  `@codex review`로 다시 요청한다. 리뷰가 아예 오지 않으면 10~15분 뒤 같은 코멘트로 요청한다.

### 순수 코드 이동(pure code motion) 리뷰

파일을 쪼개거나 코드를 옮기기만 한 변경은 diff가 커서 눈으로는 누락을 못 잡는다.
PR #343에서 실제로 `it.isFile &&` 같은 조건이 여섯 군데 조용히 사라졌고, 그때 쓴
주석 단어빈도 비교는 그걸 볼 수 없었다. "옮기기만 했다"고 주장하는 변경은 아래 두
가지를 **직접 실행해 확인한 뒤에** 리뷰를 통과시킨다.

- **정규화 정렬 라인 diff**: 이전 파일과 새 파일들의 코드 라인을 공백·들여쓰기를
  없애고 정렬해 비교한다. 사라지거나 생긴 라인이 곧 옮겨지지 않은 코드다.
- **함수별 문장 순서 비교**: 이동한 함수마다 본문 문장 순서가 같은지 본다. 위 diff는
  라인이 남아 있는 한 순서 뒤바뀜을 보지 못한다.

스크립트로 굳히지 않은 것은 의도적이다 — 매번 비교 대상(어떤 파일이 어디로 갔는지)이
달라서 인자가 검사 자체보다 길어진다. 검사 결과는 PR 본문에 남긴다. (#262)

Android 프로젝트가 아직 초기화되지 않았다면 먼저 표준 Kotlin + Jetpack Compose Android 프로젝트를 생성한다.

## Release Artifact Export

> **이 절차는 릴리스 경로에서 빠져 있다(D072).** 태그 런이 APK와 mapping을 만들어
> GitHub Release에 붙이고, Play Alpha에 올릴 서명 AAB도 태그 런이 만든다
> (`MARKLEAF_PLAY_AAB` 저장소 변수가 `true`, [GitHub 이슈 대응](#github-이슈-대응) 4단계).
> 그래서 태그 전에 할 로컬 작업은 없다. 아래 내용은 CI 아티팩트 없이 손으로 AAB를
> 만들어야 할 때(예: 아티팩트 보관 기간이 지난 뒤)를 위해 그대로 둔다.

사용자가 "새 버전 만들기"를 요청하면 버전 bump, changelog, fastlane changelog, 검증, commit/tag 작업과 함께 실제 산출물 디렉터리인 `D:\Build`에 Play Console 제출용 파일을 내보낸다. 바탕화면의 `Build`는 이 디렉터리를 가리키는 바로가기일 뿐이며, 릴리스 task는 바로가기를 경유하지 않는다. 이 dump는 전용 Gradle task로 자동화되어 있다:

**릴리스는 무엇이 시작했든 Discussions 공지로 끝난다.** 이슈 대응이든, 위처럼 직접
"새 버전 만들기"를 받았든, 문서만 바뀐 릴리스든 마찬가지다 — 태그 런이 녹색이면
[GitHub 이슈 대응](#github-이슈-대응)의 **5단계 공지**를 그대로 진행한다. 카테고리 ID와
본문에 담을 것, 그리고 주 1건으로 묶고 지난 공지를 닫는 규칙은 그 단계에 적혀 있다. 공지만 그 플로 안에 살고 있어서, 이슈에서 출발하지 않은
릴리스가 조용히 빠지는 일을 막기 위해 여기에도 적는다.

```bash
./gradlew :app:exportReleaseToBuildDrive
```

이 task는 `bundleRelease`에 의존하므로 **서명 AAB**도 함께 빌드된다(서명: repo 루트 `release-signing.properties` + `.secrets/markleaf-release.p12` 키스토어; cert는 Play 업로드 키와 동일). 산출물은 모두 `D:\Build\` 평면 배치, 공통 stem `markleaf-v<semver>-vc<versionCode>`:

- `markleaf-v<semver>-vc<versionCode>.aab` — `app/build/outputs/bundle/release/app-release.aab`(서명) 복사본
- `markleaf-v<semver>-vc<versionCode>.mapping.txt` — R8 mapping(Play 크래시 deobfuscation; 있으면 복사). AAB가 없으면 task가 예외를 던지지만 mapping은 warn만 남기고 넘어가므로, AAB가 나왔다고 mapping도 나왔다고 볼 수 없다 — `scripts/verify-release-export.ps1`이 이것까지 확인한다
- `markleaf-v<semver>-vc<versionCode>-release-notes.txt` — **모든 스토어 로케일**(ko-KR / en-US / ja-JP / zh-CN / zh-TW / de-DE / fr-FR / es-ES / hr-HR / ru-RU / vi-VN / sk-SK)의 `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`를 읽어 하나의 파일에 로케일 태그 블록을 연달아 묶음

TXT 파일은 바로 복사/붙여넣기 가능해야 하며, 각 로케일 릴리즈 노트만 아래 태그로 감싼다. 태그 밖에는 어떤 설명이나 문구도 넣지 않는다 (Gradle task가 이 형식을 보장한다).

```text
<ko-KR>
...
</ko-KR>
<en-US>
...
</en-US>
<ja-JP>
...
</ja-JP>
<de-DE>
...
</de-DE>
<fr-FR>
...
</fr-FR>
<es-ES>
...
</es-ES>
```

따라서 cut 전에 **12개 스토어 로케일 fastlane changelog 전부**(BCP 47 region 대문자)가 새 versionCode 파일명으로 작성되어 있어야 task가 통과한다. 하나라도 누락되거나 로케일당 500자를 넘으면 task가 명시적으로 실패한다.

GitLab CI용 산출물은 `-Pmarkleaf.releaseExportDir=<dir>`와 함께
`:app:exportReleaseArtifacts`를 실행한다. 이 task는 위 3개 파일에 서명 APK를 더해 내보내며,
로컬 Play 핸드오프인 `D:\Build`에는 APK를 추가하지 않는다. GitLab의 `v*` 태그는 보호되고,
서명 변수는 masked/hidden/protected로 유지한다. 공개 Release 링크는 만료되는 CI artifact가
아니라 Generic Package Registry 자산을 사용한다.

## GitHub 이슈 대응

메인테이너가 "GitHub 이슈 대응"을 요청하면 다음 순서로 진행하고 완료를 보고한다.
이는 메인테이너 지시 기반의 유인(有人) 플로다 — `scripts/nightly`의 무인 봇이 댓글·PR만
하고 릴리스는 하지 않는 것과 구분된다.

1. **트리아지 + 감사 댓글.** 열린 이슈를 확인하고 보고자를 식별한다. 외부 보고자에게는
   보고자 언어로 감사 댓글을 단다(메인테이너 본인이 연 이슈는 생략). 질문·중복·범위 밖
   이슈는 댓글로만 응대하고 코드 수정 없이 닫을 수 있다.
2. **수정.** 재현 후 고치고, 푸시 전 [Quality Checks](#quality-checks)의 하드 게이트
   (`testDebugUnitTest` + `lintRelease`)를 통과시킨다. 프리뷰/타이포 렌더링을 바꿨으면
   Roborazzi 골든을 Linux CI 러너에서 재기록한다 (`android-build.yml`의 `record_roborazzi`
   workflow_dispatch — 로컬 재기록은 폰트 힌팅 차이로 CI verify와 어긋난다).
   **dispatch가 안 되는 세션(claude.ai/code 클라우드 세션은 GitHub App 토큰이라 403)에서는**
   빨간 `build` 런의 `roborazzi-diff-images` 아티팩트를 받아, 이번 변경이 **움직이려던
   골든의** `app/build/outputs/roborazzi/<name>_actual.png`만
   `app/src/test/snapshots/roborazzi/<name>.png`로 덮어 커밋하고 다시 돌린다. 나머지
   `_actual`은 건드리지 않는다 — 의도하지 않은 골든이 함께 빨갛다면 그것은 재기록할 대상이
   아니라 조사할 회귀다. 커밋 메시지에 출처 런 ID를 적는다(첫 사례: #466의 `2cceedc`,
   런 36218972502). 로컬 `gh` 로그인에 `workflow` 스코프가 있으면 dispatch가 여전히 첫 경로다.
3. **F-Droid — 태그 푸시로 자동 배포.** versionCode/versionName bump + `CHANGELOG.md`(영어,
   릴리즈 노트 원본) + `docs/changelog/CHANGELOG.ko.md`(한국어판) + fastlane changelog 작성 후 main에
   푸시한다. **태그를 밀기 전에 할 로컬 작업은 없다(D072).** 릴리스 산출물은 태그 런이
   전부 만들고 Release에 붙인다 — APK와 mapping 둘 다. `:app:exportReleaseToBuildDrive`와
   `verify-release-export.ps1`은 지우지 않고 남겨 두었지만 릴리스 절차에서 빠졌고, Play
   Alpha에 올리는 AAB도 태그 런이 만들므로(4단계) 되살릴 일이 없다. 로컬 export는 사람이
   기억해야만 도는 단계였기에 v2.27.2부터
   v2.29.0까지 여섯 릴리스가 AAB·mapping 없이 지나갔고(#247), 그 실패 양식을 없애는 것이
   이 변경의 목적이다. `vX.Y.Z` 태그는 **GitHub에만**
   푸시한다 — GitLab 태그 푸시는 D068에서 뺐다(GitLab은 v2.32.4에 얼어붙은 스냅샷이라,
   태그를 밀면 그쪽 `main`에서 도달하지 못하는 커밋을 가리키게 된다).
   **릴리스 자산이 붙는 곳은 GitHub 하나뿐이다** — GitHub Release는 자산 다섯 개를 담고
   (store APK·store mapping·사이드로드 APK·사이드로드 mapping·`update.json`;
   mapping을 자산으로 되돌린 이유는 D072, 사이드로드 세 개가 붙은 이유는 D075,
   AAB 제외는 D062), **GitLab은 아무것도 미러하지 않는다**(D066 → D067·D068).
   **store APK를 먼저 빌드해 옮긴 뒤 사이드로드를 빌드한다** — 둘이 같은 출력 경로를
   쓰므로 순서를 뒤집으면 F-Droid가 대조할 자산이 사이드로드 빌드가 된다(D074).
   <!-- release-assets: markleaf-vX.Y.Z.apk, markleaf-vX.Y.Z.mapping.txt, markleaf-vX.Y.Z-sideload.apk, markleaf-vX.Y.Z-sideload.mapping.txt, update.json -->
   위 마커는 `scripts/verify-release-assets.ps1`이 읽어 워크플로의 실제
   `gh release create` 인자와 대조한다. 목록을 바꾸려면 세 복사본(워크플로,
   스테이징 스텝, 이 마커)을 함께 고쳐야 하며 그렇지 않으면 PR CI가 실패한다.
   GitLab Release 발행 스텝은
   `GITLAB_RELEASE_MIRROR` 저장소 변수가 `true`일 때만 도는데, **2026-08-14에 그 변수를
   내렸다(D068).** 두 스텝이 skip 되므로 태그 런은 녹색이고, GitLab Release는 만들지
   않는다 — `GITLAB_TOKEN`이 `api` 스코프가 아니라 v2.28.0~v2.32.2 열한 릴리스가 이미
   403으로 실패했고(#247, #252), 미러 자체를 끈 마당에 토큰을 재발급할 이유가 없다.
   released mapping의 영구 사본은 이제 GitHub Release 자산이다(D072) — `D:\Build`가
   유일한 사본이던 시절의 서술은 여기서 끝난다. AAB는 Release 자산이 아니라(D062) 태그 런의
   워크플로 아티팩트 `markleaf-release-aab`(14일 보관)로만 남고, 4단계에서 Play Alpha에 올린다.
   GitHub 태그는 F-Droid 자동 픽업도 발동하므로 별도 F-Droid 제출 단계는 없다.
   릴리스 커밋은 `git add -A`로 만들지 않는다 — 변경 파일을 명시적으로 stage하거나 커밋 전
   working tree가 릴리스 대상만 담고 있는지 확인한다(무관한 작업이 태그에 섞여 나가는 것을
   막기 위함, v2.24.0에서 landing-i18n 유입 사고 → #154).
   버전 bump에 딸린 손 편집(CHANGELOG 두 판, fastlane changelog 6개, 랜딩·README 버전 표기)은
   `build` 워크플로가 `scripts/verify-release-notes.ps1`과 `scripts/verify-landing-versions.ps1`로
   검사한다. 기준은 `app/build.gradle.kts`의 versionName/versionCode이므로, bump만 하고 나머지를
   빠뜨리면 태그를 밀기 전에 PR 단계에서 실패한다(#167).
4. **Play Store — Alpha(비공개 테스트) 트랙에만 올린다(D100).** 2026-11-26부터 매 릴리스를
   Play의 Alpha 트랙에 올린다. `MARKLEAF_PLAY_AAB` 저장소 변수가 `true`라 태그 런이 서명
   AAB를 만들어 `markleaf-release-aab` 아티팩트(14일 보관)로 남긴다. 서명 인증서는 GitHub
   Release APK와 같고 Play 업로드 키이기도 하다. 그 AAB를 받아 Play Developer API(서비스
   계정)로 올리며 Play Console 화면은 쓰지 않는다. 출시 노트는 ko-KR·en-US fastlane
   changelog를 그대로 쓴다.

   ```bash
   PUBLISH=~/.claude/skills/play-publish/play-publish.ps1
   pwsh $PUBLISH -PackageName com.markleaf.notes -ShowTracks   # 올리기 전후로 Alpha의 versionCode 확인
   gh run download <태그 런 ID> -n markleaf-release-aab -D <dir>
   pwsh $PUBLISH -PackageName com.markleaf.notes -Track alpha \
     -AabPath <dir>/app-release.aab -VersionName <x.y.z> -ExpectedVersionCode <versionCode> \
     -NotesKoFile fastlane/metadata/android/ko-KR/changelogs/<versionCode>.txt \
     -NotesEnFile fastlane/metadata/android/en-US/changelogs/<versionCode>.txt -DryRun
   ```

   DryRun이 통과하면 `-DryRun`을 빼고 올린 뒤 `-ShowTracks`로 Alpha에 새 versionCode가
   들어갔는지 확인한다. Alpha에 이미 그 versionCode가 있으면 다시 올리지 않는다.

   - **production 트랙에는 올리지 않는다.** 공개 Play 목록은 옛 버전 그대로다.
   - **목요일 주간 릴리스는 메인테이너 서버의 릴리스 잡이 이 단계까지 한다**(그 잡은 이
     저장소 밖에 있다). 누가 릴리스를 냈든 공지 전에 `-ShowTracks`로 Alpha가 새
     versionCode인지 확인하고, 아니면 이 단계를 직접 한다 — 2026-12-24 릴리스(versionCode
     196)는 GitHub에만 나가 Alpha가 195에 머물렀고, 다음 날 손으로 올렸다.
   - 아티팩트가 없으면(변수가 꺼졌거나 14일이 지남) 이 단계를 건너뛰고 보고에 적는다 —
     로컬에서 AAB를 만들어 올릴지는 메인테이너가 정한다(방법은
     [Release Artifact Export](#release-artifact-export)). Play 업로드가 실패해도 GitHub
     릴리스와 공지는 진행한다.
5. **Discussions 공지.** 태그 런의 `release` 잡이 녹색이고 Release 자산(APK·mapping)을
   눈으로 확인한 뒤, Discussions → **Announcements**에 릴리스 공지를 올린다. 그 카테고리는
   환영글 #206이 스스로 "releases and important notices (maintainer posts)"로 정의해 둔 자리다.
   본문은 아래 "GitHub 공개 표면 콘텐츠 — 영어 기본"에 따라 **영어**로 쓴다.

   담을 것: Release 페이지 링크와 versionCode, CHANGELOG 제목 한 줄, 사용자가 실제로
   겪을 변화와 **그 변화의 한계**(예: OS 버전 요구, 새로 고치지 못한 경계 조건),
   외부 보고자 크레딧(`@handle` + 이슈 링크), F-Droid는 자체 일정이라 며칠 걸릴 수 있다는
   안내, 4단계에서 Play Alpha에 올렸다면 "Closed testers get it on Google Play; the public
   Play listing still shows an older version." 한 문장(올리지 못했으면 뒤 절만),
   버그는 Issues·아이디어는 Discussions라는 분기. CHANGELOG를 그대로 붙여넣지
   않는다 — 릴리스 노트는 Release 페이지에 이미 있고, 공지는 그것을 읽혀야 할 이유다.

   ```bash
   QUERY='mutation($repo:ID!,$cat:ID!,$title:String!,$body:String!){ createDiscussion(input:{repositoryId:$repo,categoryId:$cat,title:$title,body:$body}){ discussion{ number url } } }'
   gh api graphql -f query="$QUERY" -f repo=R_kgDOSPZMRw -f cat=DIC_kwDOSPZMR84DBtQR -f title='Markleaf vX.Y.Z — <CHANGELOG title>' -F body=@announcement.md
   ```

   `cat=DIC_kwDOSPZMR84DBtQR`가 Announcements다. **공지 고정(pin)은 웹 UI 전용**이라 API로
   못 한다 — 고정이 필요하면 보고에 적어 메인테이너가 누르게 한다. 첫 사례는
   v2.37.5의 [#379](https://github.com/jeiel85/markleaf-android/discussions/379)이다.

   **공지는 주 1건이다.** 릴리스마다 새 글을 올리던 시절에는 90일에 공지가 31건 쌓여
   Discussions 탭이 공지로 뒤덮였고, 사용자 글(Ideas·Q&A)이 그 아래로 묻혔다
   (2026-10-14 정리). 그래서:

   - 그 주(월~일, KST)에 연 릴리스 공지가 이미 있으면 새 글을 만들지 않고 **그 공지에
     댓글로** 이번 버전을 덧붙인다 — 주중 핫픽스가 이 경우다. 제목은 바꾸지 않는다.
   - 새 주의 첫 공지를 올렸으면 **지난 릴리스 공지를 전부 Outdated로 닫는다.** 닫힌
     글은 기본 목록(`is:open`)에서 빠질 뿐 링크·댓글은 남고 다시 열 수 있다. 삭제는 하지
     않는다. 대상은 제목이 `Markleaf v`로 시작하는 Announcements뿐이라, 환영글 #206과
     아직 유효한 예고(예: #420 "Upcoming: …")는 걸리지 않는다 — 예고는 그 일이 끝나면
     손으로 닫는다.
   - 닫기 전에 댓글에 답하지 않은 질문이 남았는지 본다. 남았으면 답한 뒤 닫는다.

   ```bash
   NEW=<방금 올린 공지 번호>
   gh api graphql -f query='{ repository(owner:"jeiel85",name:"markleaf-android"){ discussions(first:100,states:OPEN,categoryId:"DIC_kwDOSPZMR84DBtQR"){ nodes{ id number title } } } }' \
     --jq ".data.repository.discussions.nodes[] | select(.title|startswith(\"Markleaf v\")) | select(.number!=$NEW) | .id" |
   while read -r id; do
     gh api graphql -f query='mutation($id:ID!){ closeDiscussion(input:{discussionId:$id,reason:OUTDATED}){ discussion{ number } } }' -f id="$id" --jq '.data.closeDiscussion.discussion.number'
   done
   ```

6. **마감 + 보고.** 해결된 이슈에 감사 댓글을 달고 닫되, 사용자측 확인이 남으면 열어 둔다.
   굵직한 변경이면 README·랜딩 페이지의 버전 표기를 12개 언어 모두 갱신하고
   `scripts/verify-landing-versions.ps1`로 검증한다. 마지막으로 무엇이 나갔는지,
   이슈 상태, 릴리스 링크를 보고한다.

코드 수정이 실제로 들어가 릴리스가 나간 경우에만 3·4·5단계(태그·Play Alpha·공지)를
진행한다. 댓글로 끝나는 이슈는 1·6단계만 적용한다.

이 플로에서는 **새 하드닝 후보 이슈를 만들지 않는다.** 남은 이슈를 소진하려는 작업이 매번 새
이슈를 낳으면 백로그가 줄지 않고 끝나지 않는 굴레가 된다. 대응 중 드러난 개선점은 지금 다루는
이슈의 남은 체크리스트에 덧붙이거나 상시 하드닝 트래커에 코멘트로
남기고, 새 이슈는 메인테이너가 명시적으로 요청할 때만 연다. 데이터 손실·보안·크래시처럼
사용자에게 실제 영향이 가는 결함은 예외로 버그 이슈를 바로 연다.

### 하드닝 트래커는 하나로 유지한다

릴리스마다 `Hardening candidates: vX.Y.Z` 이슈를 새로 열지 않는다. 그렇게 일곱 건이 쌓였고,
같은 항목이 셋(스토어 노트 길이, 에뮬레이터 잡)까지 중복되면서 어느 이슈를 봐야 하는지가
사라졌다. 릴리스에서 드러난 하드닝 후보는 **상시 트래커 #262에 `## vX.Y.Z` 섹션을 덧붙이는
방식**으로 기록하고, 릴리스는 그대로 진행한다 — 후보 선정이나 진행 여부를 확인받기 위해 멈추지
않는다는 원칙은 그대로다. 완료된 항목은 체크하고 근거(PR·커밋·측정값)를 한 줄로 남긴다.

## Stop Conditions

다음 상황에서는 임의로 진행하지 말고 중단 후 보고한다.

- task가 API 연동을 요구하는 경우
- task가 네트워크 권한을 요구하는 경우 — 단 `docs/AGENT_SPEC.md` §15.9가 규정한 사이드로드
  업데이트 확인은 이미 승인된 예외다(D073·D074). 그 범위를 넘는 것은 여전히 중단 대상이다.
- task가 proprietary SDK를 요구하는 경우
- task가 `docs/AGENT_SPEC.md`와 충돌하는 경우
- Gradle/Android 설정이 현재 환경에서 확인 불가능한 경우
- F-Droid 방향성과 충돌하는 의존성이 필요한 경우

## Commit Style

Conventional Commits를 사용한다.

예:

```text
chore: initialize android project
chore: add compose navigation skeleton
feat: add notes list placeholder
feat: add note editor autosave
feat: add tag parser
test: add tag parser tests
docs: update project decisions
```

## Documentation And History

공통 템플릿 문서를 이 프로젝트에 통합해 아래 문서를 운영한다.

- `CHANGELOG.md`: 사용자에게 공개 가능한 변경 요약 (**영어** — GitHub 릴리즈 노트의 원본)
- `docs/changelog/CHANGELOG.ko.md`: 같은 변경 요약의 한국어판 (번역판은 루트가 아니라 `docs/changelog/`에 둔다 — 루트에 다시 만들면 `verify-release-notes.ps1`이 실패한다)
- `HISTORY.md`: 작업 과정, 검증, 후속 작업 기록

코드 변경 시 문서 반영 원칙:

- 사용자 영향 변경은 `CHANGELOG.md`에 기록
- 작업 단위 이력은 `HISTORY.md`에 기록
- 중요한 기술 결정은 `.agent/decisions.md`에 기록

### 공개 문서 언어 — 영어 기본

Markleaf 사용자 대부분이 영어를 쓰므로 공개 문서의 기본 언어는 **영어**이고, 다른 언어는 번역판으로 병기한다.

`CHANGELOG.md`는 영어로 작성한다. GitHub Actions가 태그 푸시 때 이 파일에서 해당 버전 섹션을 그대로 잘라 릴리즈 제목·본문으로 쓰므로(`.github/workflows/android-build.yml`의 `Prepare release notes` 스텝), **CHANGELOG의 언어가 곧 GitHub 릴리즈 노트의 언어다.** 별도로 릴리즈 노트를 작성하는 단계는 없다.

- 헤딩은 `## vX.Y.Z - Title - YYYY-MM-DD` 형식을 지킨다. CI awk 파서가 `## v<version>` 접두와 말미 날짜 패턴에 의존하며, 릴리즈 제목은 날짜를 뗀 `vX.Y.Z - Title`이 된다. 이 형식을 벗어나면 릴리즈 job이 `test -s release-title.txt`에서 실패한다.
- 한국어판은 같은 버전 섹션을 `docs/changelog/CHANGELOG.ko.md`에 병기한다. 영어판이 원본이고 한국어판이 번역이다.
- 이슈 번호(`#123`), 코드 식별자, 파일 경로, 제품명은 번역하지 않고 그대로 둔다.
- v2.16.0 이전 항목은 영어화 대상이 아니다. `CHANGELOG.md`의 "Earlier releases (Korean)" 이후 구간과 `docs/changelog/CHANGELOG.ko.md`에 한국어로 보존되어 있으며 소급 번역하지 않는다.

Play/F-Droid용 `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`는 기존대로 **12개 스토어 로케일 전부** 작성한다. 이 지침은 [Release Artifact Export](#release-artifact-export)의 12개 로케일 요구사항을 대체하지 않는다.

README와 GitHub Pages 랜딩도 영어가 기본이며 앱이 지원하는 12개 언어(en · ko · ja · zh · zh-TW · de · es · fr · hr · ru · vi · sk)로 병기한다. 영어판이 canonical이고 `x-default`다. 공개 표면의 버전 표기를 갱신할 때는 12개 언어를 함께 갱신하고 `scripts/verify-landing-versions.ps1`로 검증한다.

#### 언어 목록은 `config/locales.tsv` 한 곳에 있다

언어 목록이 테스트 2개·`app/build.gradle.kts`·검사 스크립트 3개에 복사돼 있었고, 새 언어가 그 중 일부에만 들어가면 **나머지 표면은 아무 게이트도 보지 않은 채 초록으로 출시됐다** — 중국어(#294)와 크로아티아어(#329) 모두 손으로 세어서야 발견했다(#262). 지금은 `config/locales.tsv` 가 목록이고, 위의 여섯 곳이 전부 그 파일을 읽는다.

언어를 추가할 때는 그 파일에 행을 하나 넣고, 헤더에 적힌 표면들(`values-<code>/strings.xml`, `fastlane/metadata/android/<store>/`, `docs/index.<code>.html`, `docs/privacy.<code>.html`, `docs/readme/README.<code>.md`, `docs/assets/markleaf-tablet-<code>.{gif,mp4}` + `-still.webp`)을 채운다. `pwsh scripts/verify-locales.ps1` 이 양방향으로 검사하므로 — 선언했는데 없는 파일, 있는데 선언되지 않은 파일 — 빠뜨린 것이 CI에서 이름으로 나온다. 이 문서·`docs/RELEASE.md`·`docs/assets/README.md` 에 적힌 언어 **개수** 표기도 같은 스크립트가 목록과 대조한다.

### GitHub 공개 표면 콘텐츠 — 영어 기본

Markleaf는 글로벌 유저를 대상으로 하므로, 위 공개 문서와 같은 원칙으로 **GitHub에 공개로 남는 사용자·커뮤니티 대상 콘텐츠는 영어를 기본**으로 작성한다. 대상: Issue·PR 제목/본문, Discussions 글·댓글, 릴리즈 노트, 커밋 메시지. 한국어 등 다른 언어는 필요하면 영어 아래에 번역으로 병기한다.

- **예외 — 외부 보고자 응대**: [GitHub 이슈 대응](#github-이슈-대응)의 감사·응대 댓글은 이 규칙보다 우선해 **보고자 언어**로 단다.
- **대상 아님 — 내부/비공개**: 팀 내부 작업 문서(`HISTORY.md`, `.agent/*`, `AGENTS.md` 등)와 메인테이너와의 채팅 응답은 공개 표면이 아니므로 이 규칙의 대상이 아니다.
