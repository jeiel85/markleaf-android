# <img src="../assets/logo.svg" width="48" height="48" align="center" /> Markleaf

<p align="center">
  <img src="../assets/logo.svg" width="160" height="160" alt="Markleaf Logo" />
</p>

<p align="center">
  <strong>輕輕堆疊的想法，整齊有序的 Markdown 筆記</strong><br />
  一款專為 Android 打造的本機優先、極簡 Markdown 筆記應用程式
</p>

<p align="center">
  <a href="https://trendshift.io/repositories/58116?utm_source=trendshift-badge&utm_medium=badge&utm_campaign=badge-trendshift-58116"><img src="https://trendshift.io/api/badge/trendshift/repositories/58116/daily?language=Kotlin" width="250" height="55" alt="Markleaf — Trendshift 當日 Kotlin 儲存庫第 1 名" /></a>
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
  <a href="../../README.md">English</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.zh.md">简体中文</a> ·
  <strong>繁體中文</strong> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.hr.md">Hrvatski</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.vi.md">Tiếng Việt</a> ·
  <a href="README.sk.md">Slovenčina</a>
</p>

<p align="center">
  <a href="https://github.com/jeiel85/markleaf-android">GitHub 儲存庫</a> ·
  <a href="https://github.com/jeiel85/markleaf-android/discussions">Discussions（意見回饋）</a> ·
  <a href="https://gitlab.com/jeiel85/markleaf-android">GitLab 鏡像（封存）</a>
</p>

<p align="center">
  <a href="https://youtu.be/cyzwcgg3v4k"><img src="../assets/markleaf-film-en-1280.webp" width="760" alt="在 YouTube 觀看 Markleaf 介紹影片" /></a>
</p>

<p align="center">
  <sub><a href="https://youtu.be/cyzwcgg3v4k">▶ 在 YouTube 觀看一分鐘介紹影片（英文字幕）</a></sub>
</p>

<p align="center">
  <img src="../assets/markleaf-demo.gif" width="300" alt="在 Markleaf 編輯器中輸入 / 會開啟快速插入面板；選擇任務列表後插入的是純 Markdown，預覽會直接呈現出來" />
</p>

<p align="center">
  <sub><code>/</code> 快速插入 → 純 Markdown → 即時預覽</sub>
</p>

<p align="center">
  <img src="../assets/markleaf-tablet-zh-TW.gif" width="760" alt="平板上的 Markleaf：標籤欄、筆記列表與編輯器同時顯示在一個畫面上，輸入 Markdown 表格、任務列表和提示塊後，預覽會呈現出來" />
</p>

<p align="center">
  <sub>平板三欄版面 — 標籤欄 · 筆記列表 · 編輯器同處一個畫面</sub>
</p>

---

## 🍃 Markleaf 是什麼？

**Markleaf** 是一款 Android Markdown 筆記應用程式，它刻意拿掉多餘的東西，讓你只專注於兩件事：記錄和整理。資料只保存在你的裝置上，標準 Markdown 格式則確保了完整的所有權與可攜性。就連同步也只透過 *你自己選擇的資料夾* 進行 — Markleaf 本身從不進行同步或上傳。

[**查看品牌頁面**](https://jeiel85.github.io/markleaf-android/index.zh-TW.html) · [目前版本：v2.79.0](https://github.com/jeiel85/markleaf-android/releases/tag/v2.79.0) · [隱私權政策](https://jeiel85.github.io/markleaf-android/privacy.zh-TW.html) · [F-Droid](https://f-droid.org/packages/com.markleaf.notes/) · [Google Play](https://play.google.com/store/apps/details?id=com.markleaf.notes)

---

## ✨ 主要功能

### 書寫與預覽
- **`/` 快速插入** — 在行首搜尋指令，即可用標準 Markdown 插入標題、列表、表格、提示塊、Wiki 連結、圖片等
- **即時 Markdown 預覽** — 在編輯與預覽之間即時切換，或開啟 *顯示 Markdown 語法* 選項取得即時語法著色
- **GFM 表格 / 核取方塊 / 引用 / 提示塊（`> [!NOTE]` …）** — 全部支援預覽呈現
- **程式碼區塊語法醒目顯示** — 支援 10 種語言的著色：Kotlin、Java、Python、JavaScript/TypeScript、Bash、JSON、YAML、XML、SQL
- **註腳（`[^N]`）引用 ↔ 定義跳轉** — 點按上標即可平滑捲動到定義處
- **圖片附件 + 替代文字編輯** — 以獨立副本保存在應用程式內部儲存空間中（不需要媒體權限）
- **智慧 Markdown 格式切換** — 為選取範圍或游標所在的單字加上粗體 / 斜體 / 刪除線 / 行內程式碼，再點一次即可乾淨地移除既有標記
- **鍵盤快速鍵** — 連接實體鍵盤時，可用 Ctrl/Cmd+B、I、K、Shift+S 分別對應粗體、斜體、連結和刪除線
- **目錄（TOC）** — 在預覽模式下跳轉到 H1–H3 標題，方便瀏覽長篇筆記
- **字型選擇** — 無襯線、襯線、等寬，或你自己選擇的 `.ttf`/`.otf` 字型檔案（只保存在裝置上）；程式碼區塊始終維持等寬字型
- **專注模式 / 字數、字元數與閱讀時間統計 / 筆記內尋找取代**

### 整理與導覽
- **以標籤分類 + 自動完成** — 只需在正文中寫 `#標籤` 即可自動建立索引，不需要資料夾；輸入 `#` 時會自動完成既有標籤
- **Wiki 連結（`[[標題]]`）+ 反向連結面板** — 支援自動完成，一眼看清哪些筆記指向了目前這篇
- **快速切換（Ctrl+K）** — Obsidian 風格的標題子字串跳轉
- **SQLite FTS 全文搜尋** — 快速，而且能搜尋到正文內容
- **置頂 / 歸檔 / 回收站** — 永久刪除前，回收站會再確認一次

### 同步與匯出（No-Cloud 原則）
- **資料夾鏡像同步** — 把每篇筆記以 **標題命名** 的 `.md` / `.txt` 檔案鏡像到你透過 SAF 選擇的資料夾（Drive/Dropbox/Syncthing/OneDrive/NAS 等）；重新命名筆記後檔名也會跟著變。Markleaf 本身從不進行同步，同步交給 *負責同步那個資料夾的外部應用程式*
- **開啟 `.md` / `.txt` 檔案閱讀** — 使用 ⋮ 選單中的 *開啟檔案…*，或在檔案管理員中點按檔案，即以呈現後的唯讀方式開啟；在你點按 *儲存為筆記* 之前不會建立任何筆記（儲存時若沒有標題，則以檔名作為標題）。從其他應用程式分享過來的檔案仍會立即匯入。同步進來的筆記中的標籤會立即被識別
- **將單篇 / 全部筆記匯出為 `.md`**
- **透過系統分享面板傳送**

### 設計與無障礙
- **Markleaf 綠主題 + Material You 切換** — 可選擇跟隨 Android 12 以上的系統桌布配色
- **自動深色模式** — 跟隨系統設定
- **平板三欄版面** — 標籤側欄 · 筆記列表 · 編輯器；點按側欄中的標籤即可就地篩選筆記列表（筆記列表仍可收合）
- **12 種語言介面** — 韓語 / 英語 / 西班牙語 / 日語 / 法語 / 德語 / 簡體中文 / 繁體中文 / 克羅埃西亞語 / 俄語 / 越南語 / 斯洛伐克語資源
- **禁止截圖 / 最近任務預覽選項** — 適用於敏感筆記

---

## 🔗 可以直接使用你現有的 Markdown 資料夾

Markleaf 沒有自己的知識庫格式。把它指向某個資料夾 — 包括 Obsidian、Logseq 或你的文字編輯器已經在用的那個 — 它就直接在裡面既有的檔案上工作。

- **純檔案，本來就屬於你。** 一篇筆記就是一個 `.md`（或 `.txt`）檔案。把既有檔案放進該資料夾，Markleaf 下次回到前景時就會把它們識別為筆記 — 不需要匯入步驟。
- **你的 frontmatter 不會被破壞。** Markleaf 會加上一小段 YAML 標頭（`markleaf_id`、時間戳記、置頂/歸檔狀態），以便在多台裝置之間把檔案與筆記對應起來，而 **它不認得的內容都會逐位元組原樣寫回** — 包括 Obsidian 用來寫標籤的縮排區塊列表、巢狀對應、註解和引號寫法。它加上的這段標頭是 Obsidian、GitHub 和 VS Code 都能解析的嚴格 YAML 子集。
- **還是你已經在寫的那套語法。** 帶有反向連結面板的 `[[Wiki 連結]]`、正文內嵌 `#標籤`、GFM 表格與核取方塊、`> [!NOTE]` 提示塊，以及 Obsidian 風格的 `Ctrl+K` 快速切換。
- **自動比對，而且足夠謹慎。** 在其他地方所做的修改，會在 Markleaf 回到前景時拉取進來（限制為每分鐘一次）。即使其他編輯器完全沒有碰 Markleaf 的 frontmatter，它的修改也能被發現 — 比對的是正文，而不只是時間戳記。只有檔案確實比較新時才會勝出；如果兩邊都改過，遠端版本會作為一篇 *獨立* 的筆記出現，而不會覆寫你的編輯，而且任何內容都不會被自動刪除。

> [!IMPORTANT]
> **把 Markleaf 指向真實知識庫之前，有兩件事需要知道。**
> - **只讀取一層資料夾，不含子資料夾。** Markleaf 只讀取你所選資料夾底下的直接檔案，不會遞迴進入子資料夾。以巢狀資料夾組織的知識庫，Markleaf 只會在最上層與它相遇 — 這是刻意的設計，Markleaf 用標籤而不是資料夾來整理。
> - **編輯筆記會重新命名它的檔案。** 鏡像檔名會跟隨筆記標題，因此檔名與標題不一致的檔案，在你第一次於 Markleaf 中儲存時就會被重新命名。如果你知識庫中的 `[[連結]]` 指向的是舊檔名，這些連結就會失效。
>
> 如果你的知識庫層級很深或連結很密集，請把 Markleaf 指向一個 *另外的* 資料夾，把它當作之後可以合併回去的行動收件匣，而不是知識庫上的第二個編輯器。

---

## 🛠 技術堆疊

Markleaf 遵循當前的 Android 開發標準，採用現代且易於維護的技術堆疊。

- **UI**：[Jetpack Compose](https://developer.android.com/jetpack/compose) + Material 3 + Material You 動態配色
- **架構**：簡潔的分層劃分（core / data / domain / feature / ui）+ Repository 模式
- **資料庫**：[Room](https://developer.android.com/training/data-storage/room) — 以 SQLite 為基礎的本機持久化，使用 FTS4 虛擬資料表實作全文搜尋
- **Markdown 剖析器**：[commonmark-java](https://github.com/commonmark/commonmark-java)（CommonMark 0.30 + GFM 擴充：表格、刪除線、任務列表、註腳、YAML frontmatter；預覽會把單一換行顯示為換行而非空格）
- **非同步**：[Kotlin 協程](https://kotlinlang.org/docs/coroutines-overview.html) 與 [Flow](https://kotlinlang.org/docs/flow.html)
- **Storage Access Framework（SAF）** — 資料夾鏡像同步與圖片附件
- **圖片載入**：[Coil](https://coil-kt.github.io/coil/) — 對 F-Droid 友善的 Apache 2.0 授權
- **DataStore Preferences** — 應用程式設定
- **Profile Installer 1.4.0 + Macrobenchmark** — 冷啟動基準設定檔測量（在 TB320FC 上為 326ms）
- **測試**：JUnit + Robolectric + [Roborazzi](https://github.com/takahirom/roborazzi) 視覺回歸測試（Linux 基準圖，閾值 0.005）
- **CI**：GitHub Actions — build 與 instrumented tests 為必要檢查，另有 launch-smoke、record-roborazzi，以及推送標記時的簽署發布

---

## 🏗 架構

為了分離關注點並便於測試，Markleaf 採用如下的分層結構。

```text
com.markleaf.notes
├── core          # 共用核心邏輯：Markdown 處理、附件、同步
├── data          # Room 資料庫、實體、Repository 實作（資料來源）
├── domain        # 模型、Repository 介面（業務邏輯）
├── feature       # 各畫面的 UI 與 ViewModel（展示層）
│   ├── editor    # 編輯器、尋找/取代、Wiki 連結自動完成、提示塊、表格
│   ├── notes     # 筆記列表、快速切換、歸檔
│   ├── search    # FTS 全文搜尋
│   ├── tags      # 標籤索引
│   ├── trash     # 回收站 / 永久刪除
│   └── settings  # 主題、同步資料夾、禁止截圖等
├── navigation    # Jetpack Compose Navigation 設定
└── ui            # 主題（Markleaf 綠 / Material You）、共用元件
```

---

## 🚀 開始使用

### 安裝

> [!NOTE]
> **Google Play 更新目前暫停中。** 在個人開發者的韓國營業登記政策要求解決之前，新版本不會推送到 Play 商店。要取得目前版本，請使用 **GitHub Releases**。等 F-Droid 的建置跟上後，它仍是推薦的更新管道。（如果你已經從 Play 商店安裝，應用程式會繼續正常運作。）

- **F-Droid** *（推薦，可自動更新）*：[F-Droid 上的 Markleaf](https://f-droid.org/packages/com.markleaf.notes/) — 在 F-Droid 用戶端中搜尋，或透過上面的連結安裝。它的目錄可能會晚於 GitHub 發布；如果暫時還沒有顯示目前版本，請使用下面的 GitHub Releases。它使用相同的簽署金鑰（SHA-256 `0be97352…f91a`），因此即使你先側載了 GitHub 的 APK，之後的更新也能無縫銜接。
- **直接安裝 APK**：[GitHub v2.79.0 發布頁面](https://github.com/jeiel85/markleaf-android/releases/tag/v2.79.0) 附有兩個 APK——`markleaf-v2.79.0.apk` 與 F-Droid/Play 上的版本相同（沒有自動更新、沒有額外權限），`markleaf-v2.79.0-sideload.apk` 則開啟了應用程式內更新檢查（新增 `INTERNET` 和 `REQUEST_INSTALL_PACKAGES` 權限）。想要應用程式內更新就下載 sideload 版，然後在你的 Android 裝置上執行安裝——兩者使用相同的簽署金鑰，之後互相切換會被視為一般更新，而不是重新安裝。
- **Google Play**：[Google Play 上的 Markleaf](https://play.google.com/store/apps/details?id=com.markleaf.notes) — **更新已暫停**（見上方說明）。如果你已經安裝，它會繼續可用；目前版本請使用 GitHub Releases，或等 F-Droid 上架後使用 F-Droid。

### 從原始碼建置
如果你想建置或參與貢獻，請依照以下步驟操作。

```bash
# 複製儲存庫
git clone https://github.com/jeiel85/markleaf-android.git

# 進入專案目錄
cd markleaf-android

# 建置並安裝
./gradlew installDebug
```

Markleaf 的錯誤修正大多始於別人的一份回報。寫下這些回報的人都記錄在 [THANKS.md](../../THANKS.md) 中。

---

## 🔒 No-Cloud by design

Markleaf 沒有自己的後端，你的筆記也不會自行離開裝置。你的資料是否離開裝置，*完全由你決定*。

- ✅ 商店版本（F-Droid、Google Play）**沒有** 宣告 `android.permission.INTERNET` — 它們不會送出任何網路請求
- ✅ **沒有** Markleaf 伺服器 / 後端
- ✅ **沒有** 分析 / 廣告 / 追蹤 / 閉源 SDK
- ✅ `android:allowBackup="false"` — Markleaf 的資料被排除在 Android 自動備份 / 裝置轉移之外
- ✅ 只有當 *你* 匯出、分享、開啟外部連結或選擇 SAF 資料夾時，資料才會經由系統路徑移動
- ✅ 完全開源，任何人都可以依據 Apache 2.0 審查

**只有一個例外。** [GitHub Releases](https://github.com/jeiel85/markleaf-android/releases/latest) 上的 APK 宣告了兩個權限 —— `INTERNET` 用於**預設關閉、需要你主動開啟**的更新檢查，`REQUEST_INSTALL_PACKAGES` 用於在核對 SHA-256 之後安裝你選擇的更新。F-Droid 和 Google Play 版本兩者皆無，也沒有對應的程式碼 —— 不是被停用，而是**根本不存在**。**任何版本、這些請求中的任何一個，都不會傳送筆記、標籤、附件、中繼資料、識別碼或使用紀錄。** 這條界線寫在 [`docs/AGENT_SPEC.md` §15.9](../AGENT_SPEC.md)。

「絕不離開你的裝置」具體是如何做到的，記錄在 [隱私權政策](../PRIVACY.md) 和 [No-Cloud 認證](../NOCLOUD_CERTIFICATION.md) 中。

---

## 🗺 開發藍圖

### v1.x — MVP
- [x] 基本的 Markdown 編輯與儲存
- [x] 以標籤為基礎的篩選與搜尋
- [x] 新的應用程式圖示與品牌形象
- [x] 即時 Markdown 預覽與深色模式
- [x] 高效能 SQLite FTS 搜尋
- [x] 平板雙欄版面最佳化
- [x] 單篇 / 全部筆記的 Markdown 匯出
- [x] v1.0.0 穩定版發布

### v2.x — Bear 等級的擴充（進行中）
- [x] **v2.3** CommonMark 剖析器 — 提示塊、GFM 刪除線、任務列表、註腳、YAML frontmatter
- [x] **v2.4–2.5** Wiki 連結（`[[標題]]`）+ 自動完成 + 反向連結面板
- [x] **v2.6** 圖片附件 + 替代文字 + 燈箱
- [x] **v2.7** SAF 資料夾鏡像同步（委由 Drive/Dropbox/Syncthing 處理，仍然不需要 INTERNET）
- [x] **v2.8** Material You 切換 + 恢復 Markleaf 綠主題
- [x] **v2.9** 禁止截圖選項，建立視覺回歸測試（Roborazzi）
- [x] **v2.10** 程式碼區塊語法醒目顯示（10 種語言）
- [x] **v2.11** 恢復 GFM 表格預覽
- [x] **v2.12** 快速切換（Ctrl+K）
- [x] **v2.13** 筆記內尋找 / 取代
- [x] **v2.14** 註腳引用 ↔ 定義的點按跳轉
- [x] **v2.15** F-Droid 提交穩定化與 no-cloud 文件
- [x] **v2.16** 主畫面小工具、生物辨識鎖、開源透明度、智慧 Markdown 格式化
- [x] **v2.17** 支援以開啟 / 分享方式匯入外部 `.md`/`.txt` 檔案，修正資料夾同步的重複筆記與標籤識別問題
- [x] **v2.18** 資料夾同步的檔案以筆記標題命名（重新命名會跟隨）+ 可選 `.md`/`.txt`
- [x] **v2.19** 首次啟動時提供六篇範例筆記 + PDF/Markdown 匯出不再重複標題
- [x] **v2.20** 鍵盤快速鍵、`#標籤` 自動完成、目錄、襯線字型、平板三欄（標籤側欄 + 就地篩選）版面
- [x] **v2.21** 預測返回、更精緻的轉場動畫、列表/卡片動態效果、摺疊裝置的標籤欄、任務列表勾選
- [x] **v2.22** `/` 快速插入指令，支援觸控與實體鍵盤選擇，並提供六種語言的在地化選單
- [x] **Google Play 公開上架** — 任何人都可以從 Play 商店安裝

---

## 🌐 協助翻譯

Markleaf 的大部分譯文還沒有經過母語人士審閱。如果你在自己的語言中看到錯誤、生硬或被截斷的文字，不需要修改程式碼也能告訴我們。

- [回報翻譯問題](https://github.com/jeiel85/markleaf-android/issues/new?template=translation-fix.yml)
- [請求或新增語言](https://github.com/jeiel85/markleaf-android/issues/new?template=new-language.yml)

想直接修改檔案嗎？[CONTRIBUTING.md](../../CONTRIBUTING.md#translations)（英文）說明了要修改哪些檔案，以及建置會檢查什麼。

---

## 📜 授權條款

本專案以 **Apache License 2.0** 授權。詳情請參閱 `LICENSE` 檔案。

---

<p align="center">
  Made with ❤️ by <strong>Markleaf Team</strong>
</p>
