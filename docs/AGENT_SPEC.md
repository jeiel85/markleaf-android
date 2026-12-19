# Markleaf Android - 에이전트 코딩 설계서

> 코드명: **Markleaf**  
> 대상: Android 네이티브 Markdown 메모 앱  
> 포지셔닝: 가볍고, 로컬 우선이며, 태그 기반으로 정리하는 Android 글쓰기 앱  
> GitHub Repository: `https://github.com/jeiel85/markleaf-android.git`  
> Android Application ID / Package Name: `com.markleaf.notes`

> **이 문서의 §3–§14는 MVP era (v0.x → v1.7) 합의입니다.** MVP는 v1.7.0에서 마감됐고, post-MVP 방향(v2.x: 다중 기기 sync, Bear-class 라이브 프리뷰, 위키링크/이미지 부활)은 §15 *post-MVP 방향* 에 별도 정리. 새 사이클 시작 시 §15 먼저 읽고 §1–§14는 *역사적 맥락* 으로 참고.

---

## 0. 프로젝트 한 줄 정의

**Markleaf는 빠르게 쓰고, 태그로 정리하고, 즉시 검색하며, Markdown 파일로 안전하게 보관할 수 있는 Android용 로컬 우선 메모 앱이다.**

---

## 1. 핵심 방향

Markleaf는 Bear 같은 현대적인 Markdown 메모 앱의 장점에서 영감을 받지만, 특정 앱을 복제하지 않는다.

이 프로젝트의 목표는 기존 앱의 이름, 아이콘, 로고, 색상, 화면 구성, 문구, 브랜드 정체성을 따라 하는 것이 아니다.  
핵심은 다음과 같은 일반적인 제품 경험을 Android 환경에 맞게 독립적으로 구현하는 것이다.

- 빠르게 열리는 메모 앱
- Markdown 기반 글쓰기
- 태그 중심 정리
- 로컬 우선 저장
- 데이터 소유권 보장
- 단순하고 아름다운 UI
- F-Droid 친화적인 오픈소스 방향성
- API 연동 없는 개인정보 보호 중심 MVP

---

## 2. 제품 원칙

### 2.1 빠름 우선

- 앱 실행은 즉각적이어야 한다.
- 새 메모 작성까지의 단계는 최소화한다.
- 정리 기능보다 쓰기 경험이 먼저다.
- 무거운 기능보다 반응성을 우선한다.

### 2.2 로컬 우선

- MVP에서는 모든 노트를 기기 내부에 저장한다.
- 계정 가입이나 로그인 없이 사용할 수 있어야 한다.
- 사용자가 직접 내보내기 전까지 데이터가 외부로 나가지 않아야 한다.
- 클라우드 동기화는 MVP 범위에서 제외한다.

### 2.3 Plain Text / Markdown 친화

- Markdown을 노트 본문의 기본 저장 형식으로 사용한다.
- 사용자의 노트는 특정 앱에 갇히지 않아야 한다.
- `.md` 파일로 내보내기 쉬워야 한다.
- 나중에 다른 Markdown 도구로 옮겨도 이해 가능한 구조를 유지한다.

### 2.4 태그 기반 정리

- 폴더보다 태그를 중심으로 정리한다.
- 사용자는 노트 본문 안에 `#태그`를 입력할 수 있다.
- 하나의 노트는 여러 태그에 속할 수 있다.
- 태그는 검색과 필터링의 핵심 축이 된다.

### 2.5 단순하지만 허전하지 않게

- UI는 조용하고 깔끔해야 한다.
- 기능 수를 늘리는 것보다 핵심 사용 흐름을 다듬는 것이 중요하다.
- 복잡한 기능은 숨기고, 자주 쓰는 기능은 쉽게 접근 가능해야 한다.

### 2.6 안전 기본값

- 삭제 같은 파괴적 작업은 가능한 한 복구 가능해야 한다.
- 실수로 데이터가 날아가는 상황을 피해야 한다.
- 영리한 UX보다 데이터 안정성이 우선이다.

### 2.7 오픈소스 우선

- 공개 저장소에서 개발 가능한 구조를 유지한다.
- 다른 개발자가 코드를 읽고, 빌드하고, 검증할 수 있어야 한다.
- 폐쇄형 SDK, 숨겨진 서비스, 알 수 없는 바이너리 의존성을 피한다.
- 라이선스가 명확한 오픈소스 라이브러리를 우선 사용한다.

### 2.8 개인정보 보호 중심

- MVP에서는 로그인, 계정, 분석, 광고, 추적, 원격 설정, API 연동을 넣지 않는다.
- 노트, 태그, 메타데이터, 사용 패턴을 외부 서버로 보내지 않는다.
- 네트워크 기능은 향후 별도 설계 검토 후 결정한다.

### 2.9 기능 수보다 속도와 디자인

- 앱은 빠르고, 단순하고, 보기 좋아야 한다.
- 다른 앱에 있는 기능이라고 해서 무조건 추가하지 않는다.
- 모든 기능은 `열기 → 쓰기 → 정리 → 찾기 → 내보내기` 흐름을 강화해야 한다.

---

## 3. 저장소 정보

최종 GitHub 저장소:

```text
https://github.com/jeiel85/markleaf-android.git
```

권장 기본 브랜치:

```text
main
```

권장 저장소 설명:

```text
A lightweight, local-first Markdown note app for Android.
```

---

## 4. 패키지명 정책

최종 Android Application ID:

```text
com.markleaf.notes
```

주의사항:

Play Store에 한 번 배포한 뒤 Application ID를 바꾸면 기존 앱의 업데이트가 아니라 별도 앱으로 인식된다.  
따라서 첫 배포 전에 반드시 Application ID를 확정해야 한다.

---

## 5. F-Droid 및 오픈소스 배포 방향

Markleaf는 향후 F-Droid 배포가 가능할 정도의 오픈소스 친화성을 유지해야 한다.

### 5.1 목표

- 전체 앱이 공개 소스만으로 빌드 가능해야 한다.
- 초기 버전에서는 독점 서비스에 의존하지 않는다.
- 폐쇄형 SDK를 사용하지 않는다.
- 필수 네트워크 접근을 요구하지 않는다.
- 분석, 광고, 추적, 크래시 리포팅 SDK를 MVP에 넣지 않는다.
- 의존성은 최소화하고, 라이선스를 명확히 관리한다.
- 릴리스 과정도 가능한 한 투명하게 유지한다.

### 5.2 의존성 정책

우선 사용 가능:

- AndroidX
- Jetpack Compose
- Kotlin Coroutines
- Room
- DataStore
- Material 3
- 라이선스가 명확한 성숙한 오픈소스 라이브러리

MVP에서 피해야 할 것:

- Firebase
- Google Analytics
- AdMob 또는 광고 SDK
- 원격 설정 서비스
- 독점 크래시 리포팅 SDK
- 로그인/Auth SDK
- 클라우드 스토리지 SDK
- AI API
- 백엔드 API 클라이언트
- 폐쇄형 바이너리 의존성

---

## 6. 개인정보 보호 및 No-API MVP 정책

초기 버전은 오프라인 중심 앱으로 설계한다.  
MVP에서는 API 의존성을 만들지 않는다.

### 6.1 MVP에서 금지

- 로그인
- 계정 시스템
- 분석 도구
- 광고
- 추적
- 클라우드 동기화
- 원격 DB
- 외부 API 연동
- 서버 사이드 처리
- 노트, 태그, 파일명, 메타데이터 자동 업로드
- 백그라운드 네트워크 통신

### 6.2 MVP에서 허용되는 데이터 이동

사용자가 직접 실행한 경우에만 데이터가 앱 밖으로 나갈 수 있다.

- 단일 노트를 Markdown으로 내보내기
- 전체 노트를 Markdown 파일로 내보내기
- Android 공유 시트를 통해 노트 텍스트 공유
- 클립보드로 복사

### 6.3 Android 권한 정책

MVP는 가능한 한 권한을 요청하지 않는다.

- `android.permission.INTERNET` 사용하지 않음 (post-MVP 범위는 §15.1·§15.9 참조 — 스토어
  배포 산출물에서는 이 금지가 계속 유효하고, 사이드로드 전용 빌드만 예외다)
- 연락처 권한 사용하지 않음
- 위치 권한 사용하지 않음
- 마이크 권한 사용하지 않음
- 카메라 권한 사용하지 않음
- 계정 권한 사용하지 않음

파일 내보내기는 Android Storage Access Framework를 사용하여 사용자가 직접 선택한 위치에만 저장한다.

---

## 7. MVP 범위

### 반드시 포함

- 노트 생성
- 노트 수정
- 휴지통 이동
- 휴지통에서 복원
- 휴지통에서 영구 삭제
- 전체 노트 목록
- 노트 고정/고정 해제
- 노트 검색
- Markdown 텍스트 작성
- 첫 번째 제목 또는 첫 번째 유효 라인에서 제목 자동 추출
- 본문 내 `#태그` 감지
- 태그별 필터링
- 라이트 모드 / 다크 모드
- Room 기반 로컬 저장
- 단일 노트 Markdown 내보내기
- 전체 노트 Markdown 내보내기

### 있으면 좋은 기능

- 기본 Markdown 미리보기
- 체크리스트 문법 지원: `- [ ]`, `- [x]`
- 글자 수 / 단어 수 표시
- 아카이브
- 노트 텍스트 공유
- Android 공유 시트로 받은 텍스트 저장
- 기본 태블릿 레이아웃

### MVP 명시적 제외 범위

- 실시간 클라우드 동기화
- API 연동
- 네트워크 의존 기능
- 로그인/계정 시스템
- 분석/텔레메트리
- 광고/추적 SDK
- 협업 기능
- 웹 앱
- 데스크톱 앱
- 복잡한 데이터베이스/테이블 블록
- 칸반 보드
- 캘린더 연동
- AI 글쓰기 도우미
- 종단 간 암호화
- WYSIWYG 블록 에디터

---

## 8. 권장 기술 스택

- 언어: Kotlin
- UI: Jetpack Compose
- 디자인 시스템: Material 3
- 아키텍처: MVVM 또는 가벼운 MVI
- 로컬 DB: Room
- 설정 저장: DataStore
- 의존성 주입: Hilt, Koin 또는 수동 DI
- 비동기 처리: Kotlin Coroutines + Flow
- 화면 이동: Jetpack Navigation Compose
- 빌드 시스템: Gradle Kotlin DSL
- Minimum SDK: 26 이상 권장
- Target SDK: 최신 안정 Android SDK

### MVP 기술 제약

- `android.permission.INTERNET`을 추가하지 않는다. (MVP era 기준. post-MVP에서 이 제약이
  어느 산출물에 적용되는지는 §15.1·§15.9가 규정한다.)
- 독점 SDK를 추가하지 않는다.
- 분석, 광고, 크래시 리포팅, 원격 설정, API 클라이언트를 추가하지 않는다.
- 공개 저장소만으로 빌드 가능한 Android 프로젝트를 유지한다.
- 의존성 선택 시 F-Droid 호환성을 고려한다.

---

## 9. 아키텍처

간결한 레이어드 아키텍처를 사용한다.

```text
app/
  ui/
    screen/
    component/
    theme/
    navigation/
  feature/
    notes/
    tags/
    search/
    settings/
    export/
  domain/
    model/
    repository/
    usecase/
  data/
    local/
      db/
      dao/
      entity/
      mapper/
    repository/
    export/
  core/
    time/
    text/
    markdown/
    result/
```

### 레이어 규칙

- UI는 Room DAO에 직접 접근하지 않는다.
- UI는 ViewModel과 통신한다.
- ViewModel은 UseCase 또는 Repository를 호출한다.
- Repository는 데이터 소스를 조정한다.
- Domain model은 Room entity를 노출하지 않는다.
- Entity와 Domain model 변환은 data layer에서 처리한다.

---

## 10. 핵심 데이터 모델

### Domain Model: Note

```kotlin
data class Note(
    val id: String,
    val title: String,
    val contentMarkdown: String,
    val excerpt: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val pinned: Boolean,
    val archived: Boolean,
    val trashed: Boolean,
    val deletedAt: Instant?,
    val tags: List<Tag>
)
```

### Domain Model: Tag

```kotlin
data class Tag(
    val id: String,
    val name: String,
    val normalizedName: String,
    val createdAt: Instant
)
```

---

## 11. 태그 파싱 규칙

유효한 태그는 `#`으로 시작하고 영문, 숫자, 한글, `_`, `-`를 포함할 수 있다.

숫자로 시작해도 되지만(`#2hello`, `#2024-plan`) 글자나 `_`가 하나는 있어야 한다 — `#1`, `#42`, `#2024` 같은 숫자만으로 된 것은 태그가 아니다(#761).

예:

```text
#idea
#work
#sermon
#주일학교
#project-alpha
#family_notes
```

Markdown heading은 태그로 처리하지 않는다.

```text
# Heading 1
## Heading 2
### Heading 3
```

URL fragment도 태그로 처리하지 않는다.

```text
https://example.com/page#section
```

후보 정규식:

```kotlin
val tagRegex = Regex("""(?<![\\w/])#([A-Za-z0-9가-힣_-]+)""")
```

정규식만 믿지 말고 parser 함수에서 context check를 수행한다.

---

## 12. 제목 추출 규칙

우선순위:

1. 첫 번째 Markdown heading
2. 첫 번째 비어 있지 않은 줄
3. fallback: `Untitled`

정리 규칙:

- Markdown heading marker 제거
- 앞뒤 공백 제거
- 표시 제목은 80자 내외로 제한
- 원본 본문은 별도로 보존

사용자가 고르는 제목 규칙(설정 → 노트 제목, 기본값은 1번 우선순위인 "첫 제목 줄"):

- **첫 제목 줄**: 위 우선순위 그대로.
- **첫 줄**: heading 여부와 상관없이 첫 번째 비어 있지 않은 줄(#280).
- **파일 이름**(D088, #429·#611): 제목을 본문에서 뽑지 않는다. 저장된 제목이 곧 노트 이름이며,
  편집기 맨 위의 이름 칸에서 바꾸거나 동기화 폴더에서 파일 이름을 바꿔서만 바뀐다. 파일 이름은
  여전히 제목에서 만든다. 이름은 파일 이름 규칙(금지 문자 `\ / : * ? " < > |`, 끝의 점·공백,
  예약 이름, 120자)을 지키고 다른 노트와 대소문자 무시로 겹치지 않아야 한다. 아직 이름을
  짓지 않은 새 노트는 처음 쓰는 동안 첫 제목 줄 규칙으로 임시 이름을 받는다. 이 규칙에서는
  저장이 파일 이름을 바꾸지 않으며(Keep file names 항상 켜짐), 앱 안에서 이름을 바꿀 때만
  파일 이름이 바뀐다.

---

## 13. 개발 단계

### Phase 1: 프로젝트 기반

- Android 프로젝트 생성
- Kotlin, Compose, Room, DataStore 설정
- 패키지 구조 구성
- 앱 테마 추가
- navigation skeleton 추가
- GitHub Actions CI 추가
- ktlint 또는 detekt 추가

### Phase 2: 로컬 노트

- Room database 추가
- Note entity와 DAO 추가
- Repository 추가
- 노트 목록 화면 추가
- 편집기 화면 추가
- 자동 저장 구현

### Phase 3: 태그

- Tag entity 추가
- note-tag cross ref 추가
- tag parser 추가
- 저장 시 태그 재색인
- 태그 목록/필터 UI 추가

### Phase 4: 검색과 휴지통

- 검색 화면 추가
- 휴지통 동작 추가
- 복원/영구 삭제 추가
- 아카이브 검토

### Phase 5: 내보내기와 마감

- Markdown 단일 노트 내보내기
- 전체 노트 내보내기
- 공유 기능
- 설정 화면
- 빈 상태 화면
- 타이포그래피 개선

---

## 14. MVP 완료 기준

- 사용자가 노트를 안정적으로 생성/수정할 수 있다.
- 앱 재시작 후에도 노트가 유지된다.
- 본문에서 태그가 파싱된다.
- 태그별 필터링이 가능하다.
- 노트 검색이 가능하다.
- 노트 삭제와 복원이 가능하다.
- 최소한 단일 노트 Markdown 내보내기가 가능하다.
- 시스템 다크 모드를 지원한다.
- MVP에서 인터넷 권한을 요청하지 않는다.
- MVP에 분석, 광고, 추적, 독점 백엔드 SDK가 없다.
- 공개 소스만으로 빌드 가능하다.
- 기본 생성/수정/삭제 흐름에서 알려진 크래시가 없다.
- 기존 메모앱과 혼동될 정도로 유사한 브랜딩 또는 UI 자산이 없다.

---

## 15. Post-MVP 방향 (v2.x, 2026-05-08 합의)

MVP는 v1.7.0에서 마감됐다. 사용자가 *가치관 점검* 후 명시적으로 *확장*(가치관 reversal 아님) 으로 합의한 v2.x 방향을 기록한다. §1–§14의 lightweight bias는 **MVP era에 한정**된다.

### 15.1 다중 기기 지원 (v2.1.0–v2.1.x)

원칙은 §2.2 *로컬 우선* 그대로 유지하면서 다중 기기 *확장*:

- **우리 백엔드 0.** Markleaf는 자체 서버를 운영하지 않고, 노트·태그·첨부·메타데이터를 어떤
  서버로도 보내지 않는다. 이 문장은 모든 빌드에 예외 없이 적용된다.
- **스토어 배포 산출물은 INTERNET 권한 0.** F-Droid·Play로 나가는 빌드는 권한을 선언하지
  않으므로 네트워크 호출이 불가능하다. 유일한 예외는 사이드로드 전용 빌드의 업데이트
  확인이며 §15.9가 그 범위를 규정한다.
- 사용자가 SAF로 폴더 한 곳을 지정 → 노트 저장 시 그 폴더에 `.md` + YAML frontmatter 자동 mirror.
- 폴더 동기화는 *외부 도구* 가 담당 (Dropbox / Drive / Syncthing / OneDrive / NAS WebDAV 마운트 등 사용자 선택).
- 충돌은 *file `lastModified` vs `Note.updatedAt`* 비교, 최근 수정본 win (2초 슬랙).
- *CloudKit식 lock-in 백엔드는 명시적 거부.*
- 노트 *삭제* sync는 데이터 손실 위험 가장 큼 → 신중하게 단계적 도입.

### 15.2 Bear-class 라이브 프리뷰 (v2.0.0)

`MarkdownSyntaxVisualTransformation` 가 색상만이 아니라 *fontSize + fontWeight* 도 인라인 변형:
- `# Heading` 입력 즉시 24sp Bold, `## ` 20sp, `### ` 18sp
- `**bold**` 콘텐츠가 진짜 `FontWeight.Bold`
- 마커(`#`, `**`, `_`, `~~`, 백틱 등)는 `muteMarkerStyle()` 로 retreat (color=syntax + Normal weight + Normal style + no decoration)

### 15.3 마크다운 확장 부활 (v2.4–v2.5)

v1.2.0에서 *명시적으로 제거*했던 두 기능을 사용자 결정으로 부활. v1.2의 제거 사유 ("두 번째 두뇌 스타일은 가치관 어긋남") 는 *MVP era 한정*.
- **위키링크 `[[Title]]`** (v2.4) — 클릭 시 같은 제목 노트로 navigate, 없으면 자동 생성. Backlinks 패널이 미리보기 하단에 *이 노트를 참조한 노트* 표시. DB v10에 `note_links` 재도입.
- **이미지 첨부** (v2.5) — SAF picker로 이미지 고르면 app-private `<filesDir>/attachments/<noteId>/` 로 복사. 표준 `![]()` 마크다운 syntax 사용. 권한 추가 0 (SAF가 처리). Coil로 미리보기 inline 렌더. DB v11에 `attachments` 재도입.
- **파일 첨부·녹음** (#620·#619, 2026-11-29) — 같은 경로·같은 SAF 복사로 이미지 외 아무 파일이나 첨부한다. 노트에는 `[파일 이름](attachments/<noteId>/<id>.<ext>)` 링크로 들어가고, 미리보기에서 누르면 FileProvider `content://` URI를 그 파일 하나의 읽기 권한과 함께 앱 선택창에 넘긴다. 녹음은 앱이 하지 않는다(§6.3 마이크 권한 없음): `MediaStore.Audio.Media.RECORD_SOUND_ACTION`으로 녹음 앱에 맡기고 돌려받은 클립을 같은 경로로 복사한다. 매니페스트에 그 인텐트 하나의 `<queries>`를 둔다 — 권한이 아니라 녹음 앱이 있는지 보기 위한 가시성 선언이다.

### 15.4 인프라

- **Roborazzi 시각 회귀** (v1.9) — 18+ 골든 이미지로 라이브 프리뷰 회귀 차단. PR마다 자동.
- **Macrobenchmark** (v2.2) — `:benchmark` 모듈, cold/warm/hot startup + scroll jank. §2.1 *빠름 우선* 을 *증거 기반* 으로.
- **commonmark-java 0.24.0** (v2.3, 0.30.0부터 autolink 확장 포함 — D082) — 손파서 `SimpleMarkdownPreview` 를 표준 라이브러리로 교체. CommonMark spec compliance 확보, 위키링크/이미지 같은 확장의 안정적 토대.

### 15.5 이미 폐기된 §7 *명시적 제외* 항목

v2.x에서 가치관 합의가 바뀐 항목 (스펙 §7의 *MVP 명시적 제외* 라인은 **MVP era 한정**):
- **클라우드 동기화** — v2.1 SAF 폴더 mirror로 *우리 백엔드 없이* 달성
- **WebDAV / Drive 백업 (Phase 8 backlog)** — v2.1 SAF 폴더 mirror가 자연스럽게 subsume

여전히 유효한 §7 제외 라인 (post-MVP에도 *추가 안 함* 합의):
- 실시간 협업, AI 글쓰기 도우미, 종단간 암호화, WYSIWYG 블록 에디터, 칸반 보드, 캘린더 연동, 데스크톱/웹 앱

### 15.6 §2 가치관 — post-MVP 적용 가이드

| 원칙 | post-MVP 적용 |
|---|---|
| §2.1 빠름 우선 | Macrobenchmark로 측정 가능하게 됨. 주기적으로 cold start 확인. |
| §2.2 로컬 우선 | **스토어 배포 산출물**(F-Droid·Play)은 INTERNET 권한 영구 금지. sync는 SAF + 외부 도구. 예외는 §15.9의 사이드로드 업데이트 확인·설치 하나뿐이며, 노트 데이터가 기기를 떠나지 않는다는 원칙은 어떤 빌드에서도 예외가 없다. |
| §2.3 Plain Text/Markdown | 모든 새 기능이 표준 `.md` 라운드트립 가능해야. (callout/footnote/wikilink 모두 호환 syntax 사용) |
| §2.7 오픈소스 우선 | 새 의존성은 BSD/MIT/Apache. 폐쇄 SDK 영구 금지. |
| §2.8 개인정보 보호 | 분석/광고/추적/원격설정 영구 0. 사용자 명시 행동 시에만 데이터 이동. |
| §2.5 단순하지만 허전하지 않게 | 새 기능마다 chrome density 점검. 누적되면 v1.8 같은 consolidation 사이클로 정리. |
| §2.9 기능 수보다 속도와 디자인 | "Bear가 한다고 무조건" 거부. 5단계 흐름(열기→쓰기→정리→찾기→내보내기)에 직결되는지 매번 검토. |

### 15.7 로컬 Quick Insert (v2.22.0)

에디터의 줄 시작에서 `/`를 입력하면 기존 Markdown 기능을 검색해 즉시 삽입한다.

- 명령 결과는 항상 표준 Markdown 텍스트이며 별도 블록 데이터나 영구 명령 문법을 저장하지 않는다.
- URL·본문 중간 슬래시는 트리거하지 않고, 현재 줄의 첫 비공백 문자가 `/`일 때만 열린다.
- 기존 포맷팅 툴바는 유지하며 터치와 외장 키보드 선택을 함께 지원한다.
- 새 권한, 네트워크, 계정, 분석, 데이터베이스 변경, 외부 의존성을 추가하지 않는다.

### 15.8 파일 열람 뷰어 (#326)

앱 밖의 `.md` / `.txt` 파일 하나를 노트로 가져오지 않고 그대로 읽는 읽기 전용 화면을 둔다.

- 진입은 두 곳이다. 노트 목록 ⋮ 메뉴의 *파일 열기…*(SAF picker)와 파일 관리자에서 온 `ACTION_VIEW`.
- 뷰어는 아무것도 쓰지 않는다. 노트는 상단바의 *노트로 저장* 을 눌렀을 때만 만들어지며, 그 경로는 기존 공유 가져오기와 같다(제목 머리말이 없으면 파일 이름이 제목).
- `ACTION_SEND`(다른 앱에서 공유)는 예전대로 곧바로 노트로 가져온다. → D069
- 파일 브라우저가 아니다. 최근 목록, 디렉터리 탐색, URI 권한 영속화, 제자리 편집을 넣지 않는다. 노트가 사는 곳은 여전히 한 군데다.
- 새 권한, 네트워크, 계정, 분석, DB 스키마 변경, 외부 의존성을 추가하지 않는다.

### 15.9 사이드로드 빌드의 업데이트 확인 (Phase 34, D073)

직접 APK를 받아 쓰는 사용자가 새 버전을 놓치지 않도록, **사이드로드 전용 빌드에만**
업데이트 확인을 넣는다. 설계는 `docs/UPDATE_STRATEGY_EVALUATION.md`, 결정은 D073이다.

이 절은 §2.2의 예외를 하나 만들지만, 그 예외의 범위를 다음으로 **좁게 한정**한다.

- **산출물 분리.** Gradle 속성 게이트로 나눈다. 속성 없이 빌드하면 스토어 배포 산출물이고,
  `-Pmarkleaf.updater=true`로 빌드해야만 사이드로드 산출물이 된다. F-Droid와 Play는 속성을
  주지 않으므로 자동으로 전자를 만든다. `android.permission.INTERNET`과 업데이터 코드는
  게이트 뒤의 소스(사이드로드 전용 매니페스트와 소스 디렉터리)에만 존재하며, 스토어 빌드의
  권한 목록은 이 절이 도입되기 전과 동일하다. (2026-09-13 D074 — productFlavor에서 전환.
  분리의 보장 내용은 그대로이고 수단만 바뀌었다.)
- **나가는 데이터 0.** 네트워크 동작은 두 가지뿐이다 — 하루 1회 정적 JSON을 읽는 GET,
  그리고 사용자가 설치를 탭했을 때만 일어나는 업데이트 파일 자체의 GET(C단계). 둘 다
  받기만 하는 요청이고, 노트·태그·첨부·메타데이터·식별자·사용 기록은 어떤 빌드에서도
  전송하지 않는다. 분석·원격 설정·크래시 리포팅 금지는 그대로 영구 유지된다.
- **기본 꺼짐.** 사용자가 설정에서 직접 켜야 동작하고, 켤 때 F-Droid의 검증을 우회하는
  경로임을 같은 화면에서 설명한다(F-Droid 포함 정책 요구).
- **F-Droid 재현 빌드 보호.** `Binaries:` + `AllowedAPKSigningKeys` 검증 대상은 스토어
  산출물이며, 그 자산은 반드시 속성 없이 빌드한 것이어야 한다. 두 빌드가 같은 출력 경로를
  쓰므로 릴리스 워크플로는 스토어 APK를 먼저 만들어 옮긴 뒤 사이드로드 APK를 빌드한다.
  순서를 뒤집으면 F-Droid가 검증할 자산이 사이드로드 빌드가 된다. 업스트림 fdroiddata
  레시피는 고치지 않는다 — F-Droid는 속성 없이 빌드하므로 `gradle: - yes`가 계속 맞다.
- **Play 정책 보호.** Play로 올라가는 산출물에는 업데이터가 들어가지 않는다. Play의 자체
  업데이트 금지 조항에 걸리는 빌드를 만들지 않는다.

확장 금지: 이 절은 업데이트 확인·안내와, 사이드로드 빌드의 APK 다운로드·설치 위임까지만
허용한다(다운로드·설치는 2026-09-14에 구현됨). 노트 동기화, 계정, 원격 백업, API 연동으로의
확장 근거로 인용할 수 없다 — 그것들은 `docs/NETWORK_FEATURE_NECESSITY_EVALUATION.md`에서
여전히 보류 상태다.

### 15.10 시스템 Notes 역할 (#481)

Android 14+의 Notes 역할(`android.app.role.NOTES`)을 Markleaf가 받을 수 있게 한다. 스타일러스
버튼이나 빠른 설정처럼 시스템이 정한 "메모 시작" 진입점이 Markleaf의 새 노트로 이어진다.

- `MainActivity`에 `android.intent.action.CREATE_NOTE` + `DEFAULT` 인텐트 필터를 둔다. 이것이
  역할 자격의 전부이며, 그 이상의 선언은 없다.
- 받으면 위젯의 "+"와 같은 경로다 — 빈 노트를 새로 만들어 편집기로 연다. 두 진입점은
  `requestsNewNote()` 한 곳에서 판별한다. 아무것도 쓰지 않고 닫으면 비어 있는 노트를
  정리하는 기존 규칙(#405)이 그대로 적용된다.
- **`showWhenLocked`·`turnScreenOn`은 `MainActivity`에 절대 달지 않는다.** 이 액티비티는 앱
  전체(노트 목록·검색·모든 노트)라서, 잠금 화면 위에 띄우면 잠긴 기기를 든 누구에게나 노트가
  보인다. 잠긴 기기에서 시작되면 Android가 먼저 잠금 해제를 요구한다. 잠금 화면에서 바로 쓰는
  캡처가 필요해지면 노트 하나만 만들고 그 밖에는 아무것도 보여주지 않는 **별도 액티비티**로
  설계한다(앱 잠금·잠긴 노트와의 관계까지 포함해 새 결정으로 다룬다). `NotesRoleIntentTest`가
  두 매니페스트에서 이 속성이 없음을 고정한다.
- 새 권한, 네트워크, 계정, 분석, DB 스키마 변경, 외부 의존성을 추가하지 않는다. 사이드로드
  매니페스트 사본에도 같은 필터를 둔다(`SideloadManifestParityTest`).

### 15.11 스니펫 버튼 (#436, D085)

키보드 위 줄의 `Aa` 뒤에 사용자가 직접 만든 삽입 버튼을 둔다. 버튼 하나는 정해 둔 Markdown을
커서 위치에 넣는다.

- **기본값은 없음.** Settings → Markdown → Snippet buttons에서 추가하기 전에는 줄이 바뀌지 않는다
  (§2.5). 최대 10개, 넘치면 스니펫 영역만 가로로 스크롤하고 undo·redo·`Aa`는 움직이지 않는다.
- 스니펫 안의 `{|}`가 삽입 후 커서 위치다. 없으면 끝, 둘 이상은 저장할 수 없다. 이 토큰은 사용자가
  직접 쓰는 문법이라 출시 후 바꾸지 않는다(D085).
- 삽입 결과는 항상 일반 Markdown 텍스트다(§2.3). 별도 블록 데이터나 스니펫 참조를 노트에 남기지 않는다.
- 텍스트를 선택한 동안이나 찾기 막대·자동완성이 줄을 차지한 동안에는 보이지 않는다.
  "Show formatting button"과는 독립이다.
- 저장은 DataStore 문자열 하나(JSON 배열). 새 권한, 네트워크, 계정, 분석, DB 스키마 변경, 외부
  의존성을 추가하지 않는다.
