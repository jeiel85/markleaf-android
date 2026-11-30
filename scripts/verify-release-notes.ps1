<#
.SYNOPSIS
  릴리스 노트 자산(fastlane changelog, CHANGELOG 두 판)의 정합성을 검증한다.
.DESCRIPTION
  기대 버전은 `app/build.gradle.kts` 의 versionName / versionCode 다. 검사는 여섯 가지다.

  1. fastlane changelog 존재 — `$StoreLocales` 의 스토어 로케일 전부에
     `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` 가 있어야 한다.
  2. fastlane changelog 길이 — 로케일당 Play Console 상한인 500자 이하여야 한다.
     같은 불변식이 `:app:exportReleaseToBuildDrive` 에도 있지만 그건 릴리스 커밋이
     이미 만들어진 뒤 릴리스 시점에 돈다. de-DE / fr-FR 이 526 / 525자로 작성된 것을
     손으로 세어서야 발견한 적이 있어(#167), 같은 검사를 CI 로 앞당긴다.
  3. 스토어 설명문 존재 + 길이 — 로케일당 short_description 80자, full_description
     4000자가 Play Console 상한이다. 체인지로그와 달리 이 두 파일은 릴리스마다 바뀌지
     않아서 아무도 다시 세지 않는데, 새 로케일이 들어올 때는 처음 세는 값이다 — hr-HR
     기여분(#329)이 83자로 들어왔고 어떤 검사도 그걸 보지 않았다.
  4. CHANGELOG.md ↔ docs/changelog/CHANGELOG.ko.md 동기화 — 영어판이 GitHub 릴리즈 노트의 원본이고
     한국어판은 번역이라, 한쪽에만 있는 버전 섹션은 아무 것도 실패시키지 않은 채
     남는다(#167). 버전 섹션의 순서와 날짜가 두 파일에서 같은지, 그리고 이번 버전
     섹션이 양쪽에 있는지 확인한다. 제목은 번역이므로 비교하지 않는다.
  5. 태그된 버전의 섹션 보존 — 4번은 두 판을 서로 비교하므로, 같은 섹션이 양쪽에서
     함께 사라지면 통과한다. v2.63.2 섹션이 두 판 모두에서 v2.63.1 헤딩을 덮어쓴 채
     통과한 적이 있다(#504 Codex, #262). 그래서 `vX.Y.Z` git 태그마다 두 판에 섹션이
     있는지 본다. CHANGELOG 의 가장 오래된 섹션보다 앞선 태그(v0.1.0)는 CHANGELOG 가
     생기기 전 것이라 대상에서 뺀다. 태그는 체크아웃한 커밋에서 도달할 수 있는 것만
     본다(`--merged HEAD`) — 더 새 태그가 생긴 뒤 옛 리비전을 다시 빌드하면, 그 리비전의
     CHANGELOG 에는 아직 없는 게 맞는 섹션을 요구하게 되기 때문이다(#571 Codex).
     태그를 하나도 못 읽으면 통과시키지 않고 실패한다 — 얕은 체크아웃이 태그 없이 받아 와
     검사가 조용히 빈 손으로 끝나는 것을 막기 위함이다.
  6. HISTORY.md 항목 순서 — 항목(`## YYYY-MM-DD …`)은 새것이 위다. v2.37.3 항목이
     파일 맨 끝, 로드맵 목록 뒤에 붙은 채 한 릴리스를 그대로 지나갔고(#262), 같은
     식으로 끝에 쌓인 항목이 2026-09~10월에 여섯 개 더 있었다. 그래서 각 항목의 날짜가
     바로 위 항목보다 늦지 않은지 본다. 날짜로 시작하지 않는 `## ` 제목도 실패다 —
     순서를 잴 수 없으니까. 같은 날짜끼리의 순서는 보지 않는다.

  길이는 `writeReleaseArtifacts` 와 같은 방식으로 센다(trim 후 문자 수).
.EXAMPLE
  pwsh scripts/verify-release-notes.ps1
.EXAMPLE
  pwsh scripts/verify-release-notes.ps1 -ExpectedVersion 2.27.0 -ExpectedVersionCode 110
#>
[CmdletBinding()]
param(
    [string]$RepoRoot = (Split-Path -Parent $PSScriptRoot),
    [string]$ExpectedVersion = "",
    [int]$ExpectedVersionCode = 0
)

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

# Play Console 은 릴리스 노트를 로케일당 500자로 제한한다.
# app/build.gradle.kts 의 playLimit 과 같은 값이어야 한다.
$PlayNoteLimit = 500

# 상한의 90%부터는 경고를 낸다(통과는 시킨다). v2.26.2 가 494/492자로 통과한 뒤
# 다음 릴리스의 한 단어 수정이 예고 없이 FAIL 로 뒤집힐 뻔했다(#184) — 여유가
# 얼마 안 남았다는 신호를 상한에 닿기 전에 주기 위한 것이다.
$PlayNoteWarnAt = [int][math]::Floor($PlayNoteLimit * 0.9)

# 스토어 등록정보 상한(Play Console). 체인지로그와 달리 경고 구간을 두지 않는다 —
# 릴리스마다 바뀌는 값이 아니라 상한에 조금씩 다가가는 일이 없다.
$StoreDescriptionLimits = [ordered]@{
    'short_description.txt' = 80
    'full_description.txt'  = 4000
}

# 목록은 config/locales.tsv 한 곳에 있고, app/build.gradle.kts 의 noteLocales 도
# 같은 파일을 읽는다. 목록을 복사해 두었더니 #294·#329 가 각각 절반만 갱신한 채
# 통과했다(#262).
. (Join-Path $PSScriptRoot 'locales.ps1')
$StoreLocales = @((Get-MarkleafLocales -RepoRoot $RepoRoot) | ForEach-Object { $_.Store })

function Resolve-UnderRoot([string]$Path) {
    if ([System.IO.Path]::IsPathRooted($Path)) { return $Path }
    return (Join-Path $RepoRoot $Path)
}

$fail = 0
function Add-Failure([string]$Message) {
    Write-Host $Message -ForegroundColor Red
    $script:fail++
}

# ---- 기대 버전: app/build.gradle.kts ----
if (-not $ExpectedVersion -or $ExpectedVersionCode -le 0) {
    $gradlePath = Resolve-UnderRoot "app/build.gradle.kts"
    if (-not (Test-Path -LiteralPath $gradlePath)) {
        Write-Error "기대 버전을 읽을 app/build.gradle.kts 를 찾지 못했습니다: $gradlePath"
        exit 1
    }
    $gradleText = Get-Content -Raw -Encoding utf8 -LiteralPath $gradlePath

    if (-not $ExpectedVersion) {
        $nameMatch = [regex]::Match($gradleText, 'versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"')
        if (-not $nameMatch.Success) {
            Write-Error "app/build.gradle.kts 에서 versionName 을 찾지 못했습니다."
            exit 1
        }
        $ExpectedVersion = $nameMatch.Groups[1].Value
    }
    if ($ExpectedVersionCode -le 0) {
        $codeMatch = [regex]::Match($gradleText, 'versionCode\s*=\s*([0-9]+)')
        if (-not $codeMatch.Success) {
            Write-Error "app/build.gradle.kts 에서 versionCode 를 찾지 못했습니다."
            exit 1
        }
        $ExpectedVersionCode = [int]$codeMatch.Groups[1].Value
    }
}

Write-Host "기대 버전: v$ExpectedVersion (versionCode $ExpectedVersionCode)"

# ---- 1·2. fastlane changelog: 존재 + 500자 상한 ----
Write-Host "`nfastlane changelog ($($StoreLocales.Count)개 로케일, ${ExpectedVersionCode}.txt)"
foreach ($locale in $StoreLocales) {
    $relative = "fastlane/metadata/android/$locale/changelogs/$ExpectedVersionCode.txt"
    $path = Resolve-UnderRoot $relative
    if (-not (Test-Path -LiteralPath $path)) {
        Add-Failure ("  FAIL  {0,-6} {1} 이(가) 없습니다." -f $locale, $relative)
        continue
    }

    $length = (Get-Content -Raw -Encoding utf8 -LiteralPath $path).Trim().Length
    if ($length -gt $PlayNoteLimit) {
        Add-Failure ("  FAIL  {0,-6} {1,4}자 — Play 상한 {2}자를 {3}자 초과" -f $locale, $length, $PlayNoteLimit, ($length - $PlayNoteLimit))
    } elseif ($length -ge $PlayNoteWarnAt) {
        Write-Host ("  WARN  {0,-6} {1,4}자 / {2} — 여유 {3}자뿐, 다음 수정에서 넘칠 수 있습니다" -f $locale, $length, $PlayNoteLimit, ($PlayNoteLimit - $length)) -ForegroundColor Yellow
    } else {
        Write-Host ("  OK    {0,-6} {1,4}자 / {2}" -f $locale, $length, $PlayNoteLimit) -ForegroundColor Green
    }
}

# ---- 3. 스토어 설명문: 존재 + Play 상한 ----
Write-Host "`n스토어 설명문 ($($StoreLocales.Count)개 로케일)"
foreach ($locale in $StoreLocales) {
    foreach ($file in $StoreDescriptionLimits.Keys) {
        $limit = $StoreDescriptionLimits[$file]
        $relative = "fastlane/metadata/android/$locale/$file"
        $path = Resolve-UnderRoot $relative
        if (-not (Test-Path -LiteralPath $path)) {
            Add-Failure ("  FAIL  {0,-6} {1} 이(가) 없습니다." -f $locale, $relative)
            continue
        }

        $length = (Get-Content -Raw -Encoding utf8 -LiteralPath $path).Trim().Length
        if ($length -gt $limit) {
            Add-Failure ("  FAIL  {0,-6} {1,-22} {2,4}자 — Play 상한 {3}자를 {4}자 초과" -f $locale, $file, $length, $limit, ($length - $limit))
        } else {
            Write-Host ("  OK    {0,-6} {1,-22} {2,4}자 / {3}" -f $locale, $file, $length, $limit) -ForegroundColor Green
        }
    }
}

# ---- 4. CHANGELOG.md ↔ docs/changelog/CHANGELOG.ko.md ----
Write-Host "`nCHANGELOG 동기화"
$changelogPaths = [ordered]@{
    'CHANGELOG.md'    = Resolve-UnderRoot "CHANGELOG.md"
    'CHANGELOG.ko.md' = Resolve-UnderRoot "docs/changelog/CHANGELOG.ko.md"
}

# 번역판은 루트가 아니라 docs/changelog/ 에 둔다 — 영어판만 루트다(릴리스 job 이
# 읽는 원본). 루트에 다시 생긴 CHANGELOG.<code>.md 는 이 검사가 보지 않는 사본이 된다.
$rootChangelogs = @(Get-ChildItem -LiteralPath (Resolve-UnderRoot ".") -File |
    Where-Object { $_.Name -match '^CHANGELOG\.[a-z]{2}\.md$' } | ForEach-Object { $_.Name })
if ($rootChangelogs.Count -gt 0) {
    Add-Failure "  FAIL  번역 CHANGELOG 는 docs/changelog/ 에 둡니다: $($rootChangelogs -join ', ')"
}

$sections = [ordered]@{}
$readable = $true
foreach ($name in $changelogPaths.Keys) {
    $path = $changelogPaths[$name]
    if (-not (Test-Path -LiteralPath $path)) {
        Add-Failure "  FAIL  $name 이(가) 없습니다."
        $readable = $false
        continue
    }
    # 헤딩 형식은 '## vX.Y.Z - 제목 - YYYY-MM-DD' 다(docs/RELEASE.md).
    # 제목은 번역이라 비교하지 않고 버전과 날짜만 뽑는다. 날짜 뒤에 '(Release Failed)'
    # 같은 꼬리표가 붙은 항목이 있어 줄 끝에 앵커를 걸지 않는다.
    $sections[$name] = @(
        @(Get-Content -Encoding utf8 -LiteralPath $path) |
            Where-Object { $_ -match '^## v[0-9]+\.[0-9]+\.[0-9]+' } |
            ForEach-Object {
                [pscustomobject]@{
                    Version = [regex]::Match($_, '^## v([0-9]+\.[0-9]+\.[0-9]+)').Groups[1].Value
                    Date    = $(
                        $dateMatch = [regex]::Match($_, '([0-9]{4}-[0-9]{2}-[0-9]{2})')
                        if ($dateMatch.Success) { $dateMatch.Groups[1].Value } else { "" }
                    )
                }
            }
    )
}

if ($readable) {
    $en = $sections['CHANGELOG.md']
    $ko = $sections['CHANGELOG.ko.md']

    if ($en.Count -ne $ko.Count) {
        $enVersions = @($en | ForEach-Object { $_.Version })
        $koVersions = @($ko | ForEach-Object { $_.Version })
        $enOnly = @($enVersions | Where-Object { $koVersions -notcontains $_ })
        $koOnly = @($koVersions | Where-Object { $enVersions -notcontains $_ })
        Add-Failure "  FAIL  버전 섹션 수가 다릅니다 — CHANGELOG.md $($en.Count)개, CHANGELOG.ko.md $($ko.Count)개."
        if ($enOnly.Count -gt 0) { Add-Failure "        영어판에만: $($enOnly -join ', ')" }
        if ($koOnly.Count -gt 0) { Add-Failure "        한국어판에만: $($koOnly -join ', ')" }
    } else {
        $drift = @()
        for ($i = 0; $i -lt $en.Count; $i++) {
            if ($en[$i].Version -ne $ko[$i].Version) {
                $drift += "#$($i + 1): 영어판 v$($en[$i].Version) / 한국어판 v$($ko[$i].Version)"
            } elseif ($en[$i].Date -ne $ko[$i].Date) {
                $drift += "v$($en[$i].Version): 날짜 영어판 $($en[$i].Date) / 한국어판 $($ko[$i].Date)"
            }
        }
        if ($drift.Count -gt 0) {
            Add-Failure "  FAIL  버전 섹션이 어긋납니다:"
            foreach ($item in $drift) { Add-Failure "        $item" }
        } else {
            Write-Host ("  OK    두 판의 버전 섹션 {0}개가 순서·날짜까지 일치합니다." -f $en.Count) -ForegroundColor Green
        }
    }

    foreach ($name in $changelogPaths.Keys) {
        if (@($sections[$name] | Where-Object { $_.Version -eq $ExpectedVersion }).Count -eq 0) {
            Add-Failure "  FAIL  $name 에 이번 버전(v$ExpectedVersion) 섹션이 없습니다."
        }
    }

    # ---- 5. 태그된 버전마다 섹션이 남아 있는지 ----
    Write-Host "`n태그된 버전의 CHANGELOG 섹션"
    $tagOutput = @(& git -C $RepoRoot tag --list 'v*' --merged HEAD 2>$null)
    if ($LASTEXITCODE -ne 0) {
        Add-Failure "  FAIL  git 태그를 읽지 못했습니다 (git -C $RepoRoot tag --merged HEAD)."
    } else {
        $tagged = @(
            $tagOutput |
                Where-Object { $_ -match '^v[0-9]+\.[0-9]+\.[0-9]+$' } |
                ForEach-Object { [version]$_.Substring(1) }
        )
        if ($tagged.Count -eq 0) {
            Add-Failure "  FAIL  vX.Y.Z 태그가 하나도 없습니다 — 체크아웃이 전체 이력과 태그를 받아 왔는지 확인하세요 (actions/checkout 의 fetch-depth: 0)."
        } else {
            $missingTotal = 0
            foreach ($name in $changelogPaths.Keys) {
                $present = @($sections[$name] | ForEach-Object { [version]$_.Version })
                if ($present.Count -eq 0) { continue }
                $oldest = ($present | Measure-Object -Minimum).Minimum
                $missing = @(
                    $tagged |
                        Where-Object { $_ -ge $oldest -and $present -notcontains $_ } |
                        Sort-Object |
                        ForEach-Object { "v$_" }
                )
                if ($missing.Count -gt 0) {
                    Add-Failure "  FAIL  $name 에서 태그된 버전의 섹션이 사라졌습니다: $($missing -join ', ')"
                    $missingTotal += $missing.Count
                }
            }
            if ($missingTotal -eq 0) {
                Write-Host ("  OK    태그 {0}개의 섹션이 두 판에 모두 있습니다." -f $tagged.Count) -ForegroundColor Green
            }
        }
    }
}

# ---- 6. HISTORY.md: 새 항목이 위 ----
Write-Host "`nHISTORY.md 항목 순서"
$historyPath = Join-Path $RepoRoot 'HISTORY.md'
if (-not (Test-Path -LiteralPath $historyPath)) {
    Add-Failure "  FAIL  HISTORY.md 가 없습니다: $historyPath"
} else {
    $headings = @(
        Get-Content -LiteralPath $historyPath -Encoding utf8 |
            ForEach-Object -Begin { $n = 0 } -Process { $n++; if ($_ -like '## *') { [pscustomobject]@{ Line = $n; Text = $_ } } }
    )
    $problems = @()
    $previous = $null
    foreach ($heading in $headings) {
        if ($heading.Text -notmatch '^## (\d{4}-\d{2}-\d{2})') {
            $problems += "${historyPath}:$($heading.Line): 날짜로 시작하지 않는 항목 — $($heading.Text)"
            continue
        }
        $date = $Matches[1]
        if ($null -ne $previous -and [string]::CompareOrdinal($date, $previous.Date) -gt 0) {
            $problems += "${historyPath}:$($heading.Line): $date 항목이 더 오래된 $($previous.Date) 항목(줄 $($previous.Line)) 아래에 있습니다 — 새 항목은 맨 위에 둡니다."
        }
        $previous = [pscustomobject]@{ Date = $date; Line = $heading.Line }
    }
    if ($problems.Count -gt 0) {
        Add-Failure "  FAIL  HISTORY.md 항목 순서가 어긋납니다:"
        foreach ($item in $problems) { Add-Failure "        $item" }
    } else {
        Write-Host ("  OK    항목 {0}개가 새것부터 차례로 있습니다." -f $headings.Count) -ForegroundColor Green
    }
}

if ($fail -ne 0) {
    Write-Host "`n실패 $fail 건. 릴리스 노트를 갱신하세요 — 검사를 고치지 마세요." -ForegroundColor Red
    exit 2
}
Write-Host "`n모든 릴리스 노트 검사를 통과했습니다 (v$ExpectedVersion / vc$ExpectedVersionCode)." -ForegroundColor Green
