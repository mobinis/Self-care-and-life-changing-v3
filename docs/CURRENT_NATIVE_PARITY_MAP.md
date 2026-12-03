# Current Native Android Parity Map — Cairn (`native/`)

Updated: 2026-12-02 (Batch 7 — Native Integration, Compile, 158/158 Unit Tests, Lint, Debug APK & Web Regression Complete; Release Signing & Device QA `BLOCKED`)  
Official Android App: `native/` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Reference Surface: `src/` (`STORAGE_VERSION = 23`, Batches 1–3 only)  

> **Toolchain Truth Statement (`AI_CORE_OPERATING_RULES.md` Rule 9):**
> OpenJDK 17 (`17.0.21.1`) and Android SDK 36 (`platforms;android-36`, `build-tools;36.0.0`) were installed in this container and ran live Gradle verification on `native/`: `:app:compileDebugKotlin` **PASS**, `:app:testDebugUnitTest` **`158/158` PASS** across `30` suites, `:app:lintDebug` **`0` errors / `85` warnings**, and `:app:assembleDebug` built **`native/app/build/outputs/apk/debug/app-debug.apk`** (`22M`, SHA-256 `7cda45d6b4fadf5d5c503ef7b91e3e0f338d437d39ad048f8efe9f5988bd731b`, verified via `apksigner` & `aapt2`). However, **Batches 1–7 remain `PARTIAL`** for full shipping sign-off because **release APK signing** (`.local-signing/cairn-release.keystore` absent) and **emulator / physical-device runtime verification** (`0` ADB devices, `/dev/kvm` absent, `androidTest/` absent) remain **`BLOCKED`** locally.

---

## 1. Parity Matrix Summary

| Surface / Batch | Web (`src/`) Status | Native (`native/`) Status | Verification Status (`native/`) |
|---|---|---|---|
| **Time Blocking** (`TimeBlockingScreen.kt` + Domain) | `COMPLETE` (Batch 1) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `TimeBlockLifecycleParityTest` (`5/5`), `TimeBlockingEngineTest` (`5/5`), `TimeBlockingOverhaulAndCircadianTest` (`5/5`), `lintDebug` (`0` errors), debug APK built & verified; device runtime **`BLOCKED`** |
| **Today & Primary Navigation** (`TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayNavigationEngine.kt`) | `COMPLETE` (Batch 2) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `TodayAndNavigationParityTest` (`5/5`), `lintDebug` (`0` errors), debug APK built & verified; device runtime / Back / TalkBack **`BLOCKED`** |
| **Feynman Recall** (`FeynmanRecallSection.kt`, `GrowthScreen.kt`, `FeynmanEngine.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` (Batch 3) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `FeynmanRecallParityTest` (`7/7`), `ScienceEnginesParityTest` (`9/9`), `DEC-013`, `lintDebug` (`0` errors), debug APK verified; device runtime **`BLOCKED`** |
| **Mind Map** (`MindMapEngine.kt`, `MindMapSection.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `MindMapParityTest` (`8/8`), pure Kotlin (`0` `android.*`), `lintDebug` (`0` errors), debug APK verified; touch pan/zoom & runtime **`BLOCKED`** |
| **Life Systems** (`LifeSystemEngine.kt`, `LifeSystemsSection.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `LifeSystemsParityTest` (`6/6`), `LifeSystemPolicyTest` (`6/6`), pure Kotlin (`0` `android.*`), `lintDebug` (`0` errors), debug APK verified; device runtime **`BLOCKED`** |
| **Whole-App Polish** (Shell, Modals & All Screen Surfaces + `WholeAppPolishContractTest.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `WholeAppPolishContractTest` (`5/5`), `lintDebug` (`0` errors), debug APK verified; TalkBack & physical dark/light contrast audit **`BLOCKED`** |
| **Batch 7 — Integration, Native Build & Regression** | Verified (`334/334` unit tests, `0` TS errors, `vite build` PASS, `7/7` alarm-lock, `23/23` reality audit) | **`PARTIAL`** (`158/158` unit tests, `lintDebug` `0 errors / 85 warnings`, debug APK `7cda45d6...` verified; release signing & device runtime `BLOCKED`) | Resolved 10 cross-batch integration/test mismatches (`QuickPlacement.SPECIFIC_TIME`, `LifeSystem.status`, `IconButton` import, `getBlockDurationMinutes`, `isError = formError`, and test fixture/path alignment); `assembleRelease` & device QA **`BLOCKED`** |
| **Plugins / `.bloomplugin` / Visual Builder** | `NOT_STARTED` | **`DEFERRED`** | Unmodified (out of scope) |

---

## 2. Workstream A — Native Mind Map Breakdown (`PARTIAL`, Uncompiled)

| Capability | Native UI Owner | Native Engine / State Owner | Persistence Owner | Verification | Status |
|---|---|---|---|---|---|
| Interactive 2D Orbital Mind Map Canvas (pan + clamped zoom, node hit-testing, hierarchy edges, progress halos, Low-Energy focus dimming) | `MindMapSection.kt` (`MindMapOrbitalCanvasSection`) | `MindMapEngine.buildGraphLayout`, `MindMapEngine.fitZoom` / clamp, `remember { Paint() }` | Derived from Room v4 `NodeItem`, `ev`, `timeBlocks`, `futureHorizons`, `customJournal` | `MindMapParityTest`, delimiter/import checks (`CONFIRMED` static); Gradle/device **`BLOCKED`** | `PARTIAL` |
| Search, Domain & Focus Filters, Low-Energy Mode filter (`rememberSaveable` state across config changes) | `MindMapSection.kt` (`MindMapFilterBar`) | `MindMapEngine.filterNodes` | Room v4 `lowEnergyMode` / `mvdModeEnabled` | `MindMapParityTest` (uncompiled) | `PARTIAL` |
| Phone Bottom/Inspector Sheet for Selected Node (`TodayScreen` habit toggle, `editNode`, `archiveNodeItem`, `addSkillForPillar`, inline `Schedule 15m Block`) | `MindMapSection.kt` (`SelectedNodeInspectorSheet`) | `SanctuaryViewModel` (`toggleHabit`, `upsertNodeItem`, `archiveNodeItem`, `quickCreateTimeBlock`) | Room v4 (`SanctuaryRepository.persistFullState`) | Static symbol & delimiter checks; runtime **`BLOCKED`** | `PARTIAL` |
| Clean removal of superseded orbital stubs in `GrowthHubBodyAndMindMap.kt` | `GrowthScreen.kt` -> `MindMapOrbitalCanvasSection` | Zero duplicated dead MindMap composables | N/A | Static symbol check (`CONFIRMED`) | `PARTIAL` |

---

## 3. Workstream B — Native Life Systems Breakdown (`PARTIAL`, Uncompiled)

| Capability | Native UI Owner | Native Engine / State Owner | Persistence Owner | Verification | Status |
|---|---|---|---|---|---|
| Multi-system overview (`ACTIVE`, `PAUSED`, `ARCHIVED` filter tabs, `primarySystemId` badge & pinning, health ring & weekly adherence insights) | `LifeSystemsSection.kt` (`LifeSystemsHubSection`) | `LifeSystemEngine.evaluateSystemHealth`, `sortAndFilterSystems`, `computeWeeklySummary` | Room v4 (`lifeSystems`, `primaryLifeSystemId`, `ev`) | `LifeSystemsParityTest` (uncompiled) | `PARTIAL` |
| Phone-first 3-step System Creation & Editor Wizard + Inline Validation + `rememberSaveable` draft persistence | `LifeSystemsSection.kt` (`LifeSystemEditorDialog`) | `LifeSystemEngine.validateSystemDraft`, `SanctuaryViewModel.upsertLifeSystem`, `setPrimaryLifeSystem`, `setLifeSystemStatus`, `deleteLifeSystem` | Room v4 (`SanctuaryRepository.persistFullState`) | `LifeSystemsParityTest` (uncompiled) | `PARTIAL` |
| Cue -> Routine -> Reward Daily Check-In, Linked Habits, Daily Condition Adaptations & Deep Link to `TIME_BLOCK` | `LifeSystemsSection.kt` (`SystemDetailCard`, `DailyAdaptationBanner`) + `TodayScreen.kt` (`TodaysPrimaryLifeSystemCard` `onOpenTimeBlocking`) | `LifeSystemEngine.toggleStepCompletion`, `applyDailyAdaptation`, `SanctuaryViewModel` mutations | Room v4 (`lifeSystems`, `ev`, `timeBlocks`) | `LifeSystemsParityTest` + Today/TimeBlock wiring checks (`CONFIRMED` static); runtime **`BLOCKED`** | `PARTIAL` |

---

## 4. Workstream C — Native Whole-App Phone, Accessibility & Visual Polish Breakdown (`PARTIAL`, Uncompiled)

| Scope | Concrete Fixes Applied | Static Contract / Test Owner | Status |
|---|---|---|---|
| **Ink & Ember Dark-Mode Contrast & Zero Raw Colors** | Eliminated all 8 `Color.White` occurrences in `TimeBlockingScreen.kt` (fixing illegible white text on Ink & Ember dark `#F1F0EC` primary surfaces via `MaterialTheme.colorScheme.onPrimary`, luminance-checked block text `CairnInkLight`/`CairnPaperDarkInk`, and `InkEmberDarkWarn` in `GrowthHubBodyAndMindMap.kt` Stimulus Zones). Verified `0` `Color(0x...)`, `0` `Color.White`, `0` `Color.Black`, and `0` `FontWeight.Black` outside `ui/theme/`. | `WholeAppPolishContractTest.noRawHardcodedWhiteBlackHexOrBlackWeightOutsideTheme` + `.darkModeContrastAndReducedMotionContractsAreRespected` | `PARTIAL` |
| **TalkBack Semantics, Touch Targets & Reduced Motion** | Added `heading()`, `Role.Tab` + `selected`, `Role.RadioButton`, `LiveRegionMode.Polite` (on toast banner & breath pacer), Canvas `contentDescription` + `remember { Path() }` reuse, `48.dp` minimum targets (`sizeIn`/`heightIn`), and `LocalSanctuaryStyle.current.reducedMotion` (`snap()`) in `AppShellChrome.kt`, `GlobalModals.kt`, `TimeBlockingScreen.kt`, `InsightsScreen.kt`, `UrgeSurfingScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `GrowthScreen.kt`, `ReflectScreen.kt`, `RemindersScreen.kt`. | `WholeAppPolishContractTest.shellAndPrimaryScreensExposeHeadingSemanticsTabRolesTouchTargetsAndTouchTargets` / `customCanvasChartsReusePathAndExposeTalkBackDescriptions` | `PARTIAL` |
| **Keyboard IME, Scrollable Modals, Inline Validation & State Survival** | Added `.imePadding()`, `.verticalScroll(rememberScrollState())`, inline error states (`isError = ...`), and `rememberSaveable` form/selection preservation across `MainActivity.kt` dialogs, `TodayModals.kt`, `GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `UrgeSurfingScreen.kt`, and `RemindersScreen.kt`; added explicit empty states (`InsightsScreen`, `GrowthHubBodyAndMindMap`, `LibraryBooksAndVideosHubSection`). | `WholeAppPolishContractTest.dialogFormsUseImePaddingScrollAndInlineValidation` | `PARTIAL` |

---

## 5. Preserved Batch 1–3 & Protected Boundaries (`CONFIRMED`)
- **Preserved Complete Parity Code (Uncompiled):** Native Time Blocking (`TimeBlockLifecycleEngine.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlockingModals.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingScreen.kt` w/ dark-contrast & target polish), Native Today & Nav (`TodayNavigationEngine.kt`, `TodayAndNavigationParityTest.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayScreen.kt`), Native Feynman Recall (`FeynmanEngine.kt`, `FeynmanRecallParityTest.kt`, `FeynmanRecallSection.kt`, routing preserved in `GrowthScreen.kt`, `DEC-013`).
- **Protected Boundaries Untouched (`stat` timestamp verified):** All 12 files under `alarms/`, Direct Boot/channels/foreground services/watchdog, Room v4 schema/migrations/DAOs/Repository (`data/*`, `Models.kt`), `SettingsDataStore.kt`, `.scb` backup/import codecs & PIN security (`PinSecurityAndBackupEngine.kt`, `PinLockScreen.kt`, `EncryptedBackupAndCopilotEngine.kt`, `BackupEngine.kt`), `SettingsScreen.kt` (anchors `"selftest" to "Device self-test & checklist"`, `"about" to "About"`, `CairnMark(`, `"Small stones, steady days."`, `BuildConfig.*`), `SelfTestSection.kt`, `AlarmHealthCheckSection.kt`, `OemBatteryGuideDialog.kt`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, and Web `src/`.

---

## 6. Exact Next Step
- **Remaining Blocked Batch 7 Items:** Release APK assembly/signing (`.local-signing/cairn-release.keystore` absent) and physical device / emulator runtime QA (`C1–C18`, `GD1–GD20`, TalkBack, Direct Boot pre-unlock reboot, Doze, rotation/process-death checks — `0` ADB devices & `/dev/kvm` absent).
- **Next Proposed Feature Batch:** **`Batch 8 — Native Work/Rest Timer and Visual/Feature Debt Review`** (do not start `.bloomplugin` or visual drag-and-drop builder).
