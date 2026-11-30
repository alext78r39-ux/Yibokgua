# AGENTS.md

易經卜卦 Android app (易卜卦 / Yibokgua). Kotlin + Jetpack Compose, 4-module Gradle build (`:app`, `:core`, `:engine`, `:data`). No CI.

## Build & verify
- Toolchain: Gradle 8.13 wrapper, AGP 8.2.2, Kotlin 2.1.0, JDK 17; compileSdk/targetSdk 35, minSdk 26. `settings.gradle.kts` uses the foojay toolchain resolver.
- Android SDK path comes from the gitignored `local.properties` (`sdk.dir=/opt/android_sdk`); recreate it if a fresh clone lacks it.
- `gradle.properties` sets `android.aapt2FromMavenOverride=/usr/bin/aapt2`. Builds fail without this system aapt2 — do not remove it.
- Commands:
  - `./gradlew :app:compileDebugKotlin` — fastest compile check
  - `./gradlew :app:testDebugUnitTest` — all unit tests
  - `./gradlew :app:testDebugUnitTest --tests "com.masteryi.yibokgua.DivinationEngineTest"` — one class
  - `./gradlew :app:assembleDebug` — debug APK
- No lint / detekt / ktlint / spotless configured. Verify with compile + unit tests; do not invent tooling.
- Unit tests live only in `app/src/test` (JUnit 4). `:core`, `:engine`, `:data` have no test sources — engine/domain logic is exercised from the app module.
- Test method names contain CJK (e.g. `fun of_2025春節()`); keep sources UTF-8 (`-Dfile.encoding=UTF-8` is set in `gradle.properties`).

## Module boundaries
One-way deps; keep domain logic in its module, not in `:app`:
- `:core` — pure models only (`Hexagram`, `Trigram`, `Yao`, `DivinationResult`, `LunarDate`, `TiYongAnalysis`, `EightPalace`). No project deps.
- `:engine` — algorithms (`DivinationEngine`, `TiYongAnalyzer`, `ChineseStrokeCounter`, `NinePalaceCalculator` / `NinePalaceInterpreter`). Depends on `:core`.
- `:data` — repositories (`HexagramRepository` = 64 hexagrams, `TrigramInfoRepository`). Depends on `:core`.
- `:app` — Compose UI, ViewModels, settings, export. Depends on all three.
- No DI framework: repositories are plain classes instantiated directly inside ViewModels.
- `DivinationEngine` / `TiYongAnalyzer` take a `findHexagramByBinary: (String) -> Hexagram`; callers inject `HexagramRepository::getHexagramByBinary`. This is what keeps `:engine` free of `:data`.

## Domain conventions (easy to get wrong)
- `Hexagram.binaryCode` = 6 chars, `1`=陽 `0`=陰, ordered **lower trigram (3 bits) first, then upper** (下卦在前).
- Trigram numbers are 先天八卦: 乾1 兌2 離3 震4 巽5 坎6 艮7 坤8.
- Modulo is zero→max: `mod8` maps 0→8 (坤), `mod6` maps 0→6 (上爻).
- 時間起卦有兩版：`calculateTimeDivination`（國曆：年+月+日 / 時+分，非傳統）與 `calculateLunarTimeDivination`（農曆：年支+月+日[+時支]，傳統梅花）。`LunarDate.yearBranchNumber` 與 `hourBranchNumber(hour)` 提供 1–12 地支序（子1…亥12）。
- `rollSingleYao` 為傳統三錢法：每枚銅錢 3/2，三枚和 6/7/8/9 → 老陰/少陽/少陰/老陽，精確機率 1/8、3/8、3/8、1/8（12.5/37.5/37.5/12.5%）；`DivinationEngineTest` 以固定種子斷言。
- `ChineseStrokeCounter` 以 Unihan `kTotalStrokes`（來源 unicode-org/unicodetools，內建於 `engine/src/main/resources/unihan_stroke_counts.txt`）為準，**逐碼位採該字本身之繁體筆畫**（「請」U+8ACB=15 vs「请」U+8BF7=10）。涵蓋 BMP 漢字近 100%；未涵蓋之罕用字（多為擴充 B 區以上）回傳 `FALLBACK_STROKES = 6`，`hasData(cp)` 可判別；非漢字回傳 0。改動資料後以 `ChineseStrokeCounterTest` 驗證。
- 互卦 (`HexagramRepository`) 以「下互 + 上互」組成，須與 `binaryCode` 的下卦在前慣例一致（曾誤為上互在前，`HexagramDataTest` 有斷言）。
- Tests assume `HexagramRepository` holds exactly 64 unique hexagrams.
- 解讀體系由起卦方法決定：手動/快速搖卦僅用《周易》卦爻辭（`ReadingSystem.ZHOU_YI_TEXT`），類象/日期/字占沿用梅花易數（`ReadingSystem.MEI_HUA`）；六爻納甲（`LIU_YAO`）為保留規則層/AI 模式，不得與周易經文斷卦或梅花易數混用。
- 周易經文斷卦規則：0動取本卦卦辭；1動取該變爻爻辭；2動取兩變爻且以上爻為主；3動取本卦卦辭+變卦卦辭綜合、不另取爻辭；4動取變卦對應兩靜爻且以下爻為主；5動取變卦對應唯一靜爻；6動乾坤用九/用六，其他取變卦卦辭。錯卦/互卦/綜卦僅術語解釋與局面輔助，非斷卦依據；僅用戶要求時列出並標示。
- 規則引擎順序固定：`QuestionClassifier` → `YongShenTable` → `GanZhiCalculator` → `EightPalaceBuilder` + `LiuYaoInstaller` → `InteractionGraphBuilder` → `SpecialPatternAnalyzer` → `StructuredResultAssembler` → `ZhouYiJudgementResolver`/`StructuredNarrator` → `PromptBuilder` → gateway → `OutputValidator`。AI 只能引用 `StructuredDivinationResult`，不得重算或補值。
- `DivinationResult.movingYaoPositions` 為完整 1-based 動爻清單；`isSelfReversingZong` 由自綜卦明確標記。爻象不可做陰陽相反、不可倒置變爻時序。
- `InteractionGraphBuilder` 先標失效爻（沖空：旬空＋日沖；沖脫：動爻＋日沖），其後所有關係跳過失效節點。方向：動爻→旁爻、變爻→本爻（有回頭作用時）或→旁爻（無回頭作用時）、月/日→爻、出伏爻→爻；禁止變爻→變爻、爻→月、變爻→旁爻沖合。
- 流派衝突寫入 `SchoolNote`（四動二靜、回頭作用範圍、五行絕處、沖空日條件、六動七卦合參），`OutputValidator` 要求 AI 輸出保留標題；驗證失敗回退 `StructuredNarrator` 草稿。
- `RemoteInterpretationGateway` 為選用 OpenAI 相容 HTTP gateway，需 `INTERNET` permission；API key 存 DataStore 明文，README 已標風險。

## State & persistence
- DataStore only, never SharedPreferences. Three stores: `yibokgua_settings` (`SettingsRepository`), `yibokgua_reader` (`ReaderSettingsRepository`), and `yibokgua_library` (`BookLibraryRepository`, key `books`).
- `DivinationViewModel.historyList` is **in-memory only** — lost on process death; capped at `MAX_HISTORY = 200`. (README overstates this as persisted history.)
- ViewModels via `by viewModels()`: `DivinationViewModel` / `SettingsViewModel` / `ReaderViewModel` 皆為 `AndroidViewModel`。
- Reader (`ui/screen/reader/`): supports PDF, DOC/DOCX, MD, TXT. Batch import via SAF `OpenMultipleDocuments`; imported files are **copied** to `filesDir/books/<id>.<ext>` (`BookLibraryRepository.import`), metadata serialized into the `yibokgua_library` DataStore via `Book.encode/decode`. Reading positions stored as `Book.progress` (0..1).
- Reader format parsing (kept in `:app`, no third-party libs): `TextDecoder` (BOM / UTF-8 strict / UTF-16 / GB18030), `MarkdownParser`, `DocxExtractor` (`java.util.zip` + regex on `word/document.xml`), `DocExtractor` (best-effort binary `.doc`), `PdfHelper` (Android `PdfRenderer`, per-page lazy render), orchestrated by `DocumentParser`. Pure logic in these classes is unit-tested from `app/src/test`.
- 九宮六壬 (`engine/ninepalace/`)：`NinePalaceCalculator` 只做「月→日→時」1–9 循環取數（月定基、日續推、時定局，時宮為主卦），`NinePalaceInterpreter` 只拼接三層關聯提示，不自動斷吉凶。UI 在 `ui/screen/ninepalace/NinePalaceScreen.kt`（自動帶入當下農曆月／日／時支，可手動改）。

## UI conventions
- All user-facing strings and code comments are Traditional Chinese (zh-TW). Match it; do not add English UI strings.
- Compose only — no XML layouts. XML is limited to the theme (`AppTheme`), manifest, drawables, and `res/xml/file_paths.xml`.
- Global UI knobs via CompositionLocals in `ui/theme/CompositionLocals.kt`: `LocalBorderWidth`, `LocalKeyboardScale`, driven by settings.
- `MainActivity` tab indices: 0 首頁, 1 書籍, 2 64卦庫, 3 歷史, 4 設定, 5 九宮六壬, 6 起卦 (reached from Home only, no nav item). Keep indices contiguous — `ZenPageTransition` uses them for slide direction.
- Tabs are defined twice: `NavigationBarItems` (phone) and `NavigationRailItems` (wide). Update both, and wrap pages in `AdaptiveScreen` for large-screen width capping.
- Only `material-icons-core` is on the classpath (not `-extended`). Custom vectors (e.g. `BookIcon` in `ui/components/AppIcons.kt`) are built with `ImageVector.Builder` + `PathParser`; do not reference non-core `Icons.*`.
- 全域字體統一為 `YiType.fontFamily`（`FontFamily.Default`，系統字型），不內嵌字型檔；避免子集字型缺字，並確保罕用中文字與卦象符號（䷀ U+4DC0 起、☰ U+2630 起）可顯示。`YibokguaTheme` 的 `MaterialTheme.typography` 與 `YiType.*` 皆使用同一字族；新增文字樣式或覆寫 `fontFamily` 時一律用 `YiType.fontFamily`，不要再引入 `FontFamily.Serif` / `Monospace` 或其他字體。
- 以 `collectAsStateWithLifecycle()` 收集 ViewModel 狀態，勿用 `collectAsState()`。

## Gotchas
- `app/release-keystore.jks` is committed but not referenced by any `signingConfig`; release builds are currently unsigned.
- Default branch is `master`. No CI, no branch protection.
- `ui/export/DetailCardExport.kt`：Compose 需先附加至視窗才能建立 composition。現行做法是將透明 `ComposeView` 掛到 `android.R.id.content`，待首帧 (`OnPreDrawListener`) 後量測、繪製再移除；勿改回 detached 寫法（會丟 `IllegalStateException`）。
- Material3 `DatePicker` 以 UTC 表示日期；轉 `LocalDate` 須用 `ZoneOffset.UTC`，用 `systemDefault()` 會位移一天。
