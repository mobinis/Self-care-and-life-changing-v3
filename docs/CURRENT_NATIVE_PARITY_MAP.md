# Current Native Android Parity Map — Cairn (`native/`)

Updated: 2026-12-03 (Time Blocking Redesign Slice 1 — Hybrid Visual Direction: `Now-first Practice Rail`, `Active Session Focus`, `Flexible Day Rail`, `Honest Review Ledger`, `163/163` Unit Tests, `lintDebug` `0` Errors, Debug APK `2ef632fb...` Verified; Release Signing & Device QA `BLOCKED`; Slices 2–5 & Batch 8 `DEFERRED`)  
Official Android App: `native/` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Reference Surface: `src/` (`STORAGE_VERSION = 23`, Batches 1–3 + Time Blocking Slice 1 hybrid IA alignment)  

> **Toolchain Truth Statement (`AI_CORE_OPERATING_RULES.md` Rule 9):**
> OpenJDK 17 (`17.0.21.1`) and Android SDK 36 (`platforms;android-36`, `build-tools;36.0.0`, `35.0.0`, `34.0.0`, `platform-tools`) are provisioned in this container and ran live Gradle verification on `native/`: `:app:testDebugUnitTest` **`163/163` PASS** across `30` suites, `:app:lintDebug` **`0` errors / `85` warnings**, and `:app:assembleDebug` built **`native/app/build/outputs/apk/debug/app-debug.apk`** (`24,767,847` bytes, SHA-256 `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`, verified via `apksigner` & `aapt2`). However, **full release sign-off remains `PARTIAL`** because **release APK signing** (`.local-signing/cairn-release.keystore` absent) and **emulator / physical-device runtime verification** (`adb` absent / `0` devices, `/dev/kvm` absent, `androidTest/` absent) remain **`BLOCKED`** locally.

---

## 1. Parity Matrix Summary

| Surface / Batch | Web (`src/`) Status | Native (`native/`) Status | Verification Status (`native/`) |
|---|---|---|---|
| **Time Blocking — Slice 1 (`Now / Plan / Review` Hybrid IA)** (`TimeBlockLifecycleEngine.kt`, `TimeBlockingScreen.kt`, `TimeBlockingReviewAndWeek.kt`) | `COMPLETE` (Aligned to `Now \| Plan \| Review`, `Now-first Practice Rail`, `Active Session Focus`, `Flexible Day Rail`, `Honest Review Ledger`, `Finish`, `Recover 15m`, `Move slot`, `Let go`, `Log past time`) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `TimeBlockLifecycleParityTest` (`10/10`), `TimeBlockingEngineTest` (`5/5`), `TimeBlockingOverhaulAndCircadianTest` (`5/5`), pure Kotlin (`0` `android.*`/`androidx.*`), `lintDebug` (`0` errors / `85` warnings), debug APK `2ef632fb...` verified; device runtime **`BLOCKED`** |
| **Time Blocking — Slices 2–5** (`Past-time logging` overhaul, `Future planning & flexible blocks`, `Live work/rest timer`, `Review/friction/Growth loop`) | `DEFERRED` (no future-slice UI exposed) | **`DEFERRED`** | Intentionally stopped after Slice 1 per slice discipline |
| **Today & Primary Navigation** (`TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayNavigationEngine.kt`) | `COMPLETE` (Batch 2) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `TodayAndNavigationParityTest` (`5/5`), `lintDebug` (`0` errors), debug APK built & verified; device runtime / Back / TalkBack **`BLOCKED`** |
| **Feynman Recall** (`FeynmanRecallSection.kt`, `GrowthScreen.kt`, `FeynmanEngine.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` (Batch 3) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `FeynmanRecallParityTest` (`7/7`), `ScienceEnginesParityTest` (`9/9`), `DEC-013`, `lintDebug` (`0` errors), debug APK verified; device runtime **`BLOCKED`** |
| **Mind Map** (`MindMapEngine.kt`, `MindMapSection.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `MindMapParityTest` (`8/8`), pure Kotlin (`0` `android.*`), `lintDebug` (`0` errors), debug APK verified; touch pan/zoom & runtime **`BLOCKED`** |
| **Life Systems** (`LifeSystemEngine.kt`, `LifeSystemsSection.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `LifeSystemsParityTest` (`6/6`), `LifeSystemPolicyTest` (`6/6`), pure Kotlin (`0` `android.*`), `lintDebug` (`0` errors), debug APK verified; device runtime **`BLOCKED`** |
| **Whole-App Polish** (Shell, Modals & All Screen Surfaces + `WholeAppPolishContractTest.kt`) | Reference / N/A (`src/` frozen) | `PARTIAL` (`COMPILE / UNIT-TEST / LINT / DEBUG-APK VERIFIED`; device runtime `BLOCKED`) | Compiled, `WholeAppPolishContractTest` (`5/5`), `lintDebug` (`0` errors), debug APK verified; TalkBack & physical dark/light contrast audit **`BLOCKED`** |
| **Batch 7 — Integration, Native Build & Regression** | Verified (`335/335` unit tests, `0` TS errors, `vite build` PASS, `7/7` alarm-lock) | **`PARTIAL`** (`163/163` unit tests, `lintDebug` `0 errors / 85 warnings`, debug APK `2ef632fb...` verified; release signing & device runtime `BLOCKED`) | Re-verified live on Slice 1 hybrid build: `testDebugUnitTest` (`163/163`), `lintDebug` (`0` errors, `85` warnings), `assembleDebug` (`app-debug.apk` `24,767,847` bytes verified via `apksigner` & `aapt2`), and full Web regression; `assembleRelease` & device QA **`BLOCKED`** |
| **Batch 8 Slice A — Practice Loop, Transformation Experiment, CapacityMode & Today** | `NOT_STARTED` (must match native after gate approval) | **`DEFERRED` / `NEEDS_DECISION`** (`OPEN-008` — stopped at `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`, paused during Time Blocking Redesign) | Decision Gates `Q1–Q10` answered from source; awaiting approval of Option A vs Option B after Time Blocking slices |
| **Batch 8 Slices B–E (`Challenge`, `Learning`, `Exploration`, `Focus Timer / Multi-Reminder`) & Plugins** | `NOT_STARTED` | **`DEFERRED`** | Unmodified (out of scope) |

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
- **Batch 8 Gate Decision Required (`OPEN-008` `NEEDS_DECISION`):** Review `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` and approve **Option A (`AppState` v25 + `SettingsDataStore` `capacity_mode` + Backup v25)** vs **Option B (Room v5 DDL + `MIGRATION_4_5` + `AppState` v25)** before implementing **Slice A** (and keep Slices B–E / `.bloomplugin` / visual builder `DEFERRED`).
