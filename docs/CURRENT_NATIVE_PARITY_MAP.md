# Current Native Android Parity Map — Cairn (`native/`)

Updated: 2026-12-02 (Post-Native Feynman Recall Recovery & Parity Completion — Uncompiled in Container)  
Official Android App: `native/` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Reference Surface: `src/` (`STORAGE_VERSION = 23`)  

> **Toolchain Truth Statement (`AI_CORE_OPERATING_RULES.md` Rule 9):**
> Native Time Blocking, Native Today & Primary Navigation, and Native Feynman Recall Kotlin/Compose code and JVM unit tests (`TimeBlockLifecycleParityTest.kt`, `TodayAndNavigationParityTest.kt`, `FeynmanRecallParityTest.kt`) were written cleanly against the existing Room v4 / `SanctuaryViewModel` / `TimeBlockLifecycleEngine` / `TodayNavigationEngine` / `FeynmanEngine` / Ink & Ember architecture, **but live compilation, unit tests, Android Lint, APK assembly, emulator tests, and device verification remain `BLOCKED` in this workspace** because JDK 17, Android SDK 36, Gradle toolchain binaries, emulator/device, and `.local-signing/` keystore are absent locally.

---

## 1. Parity Matrix Summary

| Surface / Batch | Web (`src/`) Status | Native (`native/`) Status | Verification Status (`native/`) |
|---|---|---|---|
| **Time Blocking** (`TimeBlockingScreen.kt` + Domain) | `COMPLETE` (Batch 1) | `PARTIAL` (`CODE COMPLETE` locally; uncompiled) | Static symbol, Ink & Ember token, identity contract & syntax checks `CONFIRMED`; Gradle `testDebugUnitTest` / `lintDebug` / `assembleDebug` / device **`BLOCKED`** |
| **Today & Primary Navigation** (`TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayNavigationEngine.kt`) | `COMPLETE` (Batch 2) | `PARTIAL` (`CODE COMPLETE` locally; uncompiled) | Static symbol, Ink & Ember token, identity contract & delimiter checks `CONFIRMED`; Gradle `testDebugUnitTest` (`TodayAndNavigationParityTest.kt`) / `lintDebug` / `assembleDebug` / device **`BLOCKED`** |
| **Feynman Recall** (`FeynmanRecallSection.kt`, `GrowthScreen.kt`, `FeynmanEngine.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` (Batch 3) | `PARTIAL` (`CODE COMPLETE` locally; recovered & repaired; uncompiled) | Static symbol (`FeynmanEngine.*`, `viewModel.*`), Ink & Ember light/dark token, `DEC-013`, brand & delimiter checks `CONFIRMED`; Gradle `testDebugUnitTest` (`FeynmanRecallParityTest.kt`, `ScienceEnginesParityTest.kt`) / `lintDebug` / `assembleDebug` / device **`BLOCKED`** |
| **Mind Map** | `NOT_STARTED` | **`MISSING`** | Unmodified |
| **Life Systems** | `NOT_STARTED` | **`MISSING`** | Unmodified |
| **Whole-App Polish** | `NOT_STARTED` | **`MISSING`** | Unmodified |
| **Plugins / `.bloomplugin` / Visual Builder** | `NOT_STARTED` | **`DEFERRED`** | Unmodified |

---

## 2. Feynman Recall Parity Breakdown (Allowed Labels Only)

| Web behavior | Native screen/component | Native state/action owner | Persistence owner | Test | Status |
|---|---|---|---|---|---|
| Quick capture with minimal friction (`title` only required; optional prompt & reference) | `FeynmanRecallSection.kt` (`QuickCaptureRecallCard`) | `FeynmanEngine.validateQuickCaptureInput` + `buildQuickCaptureLearnedItem` + `SanctuaryViewModel.quickCaptureFeynmanTopic` | Room v4 (`learnedItems` via `SanctuaryRepository.persistFullState`) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Supported recall categories / item types (`Concept`, `Bias`, `Communication`, `Habits & Craft`, `Book / Article`, `Video / Talk`, plus all `LearnItem` categories in edit) | `FeynmanRecallSection.kt` (`RecallCaptureCategoryId`, filter & edit chips) | `FeynmanEngine.normalizeRecallCategoryInfo` + `RecallCategoryFilter` | Room v4 (`LearnedItem`: `pillarId`, `category`, `domain`, `sourceType`, `emoji`; `LearnItem.category`) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Explicit 6-state lifecycle (`newly_captured`, `due`, `needs_review`, `learning`, `recalled`, `completed` / Mastered; `isArchived` `DEFERRED` per `DEC-013`) | `FeynmanRecallSection.kt` (lifecycle filter tabs + status badges) | `FeynmanEngine.classifyRecallTopicStatus` + `getRecallStatusCounts` | Derived from Room v4 `LearnedItem` / `LearnItem` / `RecallAttempt` (zero schema changes) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Explain-in-own-words & 1-tap `Teach-back` flow (18 modes: core recommended + 1-tap `TEACH_BACK` + expandable extra modes, pre-reveal confidence `1–5`, reference vs reflection feedback, calibration notice) | `FeynmanRecallSection.kt` (Studio workspace card) | `FeynmanEngine.evaluateFeynmanAttempt` + `computeMetacognitiveCalibration` + `SanctuaryViewModel.recordFeynmanRecallAttempt` | Room v4 (`recallAttempts`, `learnedItems`, `learnStack`, `ev`) | `FeynmanRecallParityTest`, `ScienceEnginesParityTest` (uncompiled) | `PARTIAL` |
| Teach-back gap refinement & synced SM-2 / `Soon` mastery progression (`hard` / `ok` / `easy`, blank note keeps prior `teachBackNote`) | `FeynmanRecallSection.kt` (post-reveal teach-back & toggleable difficulty/schedule controls) | `FeynmanEngine.computeUpdatedLearnedItemFromRecall` + `computeUpdatedLearnStackFromRecall` + `SanctuaryViewModel.recordFeynmanRecallAttempt` | Room v4 (`LearnItem.teachBackNote`, `userExplanation`, `masteryRating`, `LearnedItem.repetitions`, `masteryLevel`) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| In-place topic editing (`editingTopicId` via `rememberSaveable` across rotation/process death) & explicit `Mark Mastered` | `FeynmanRecallSection.kt` (`EditRecallTopicDialog` + `Mastered` button) | `FeynmanEngine.applyLearnedItemEdit` / `applyLearnStackTopicEdit` / `buildMasteredLearnedItem` / `buildMasteredLearnItem` + `SanctuaryViewModel.updateFeynmanTopic` / `markFeynmanTopicMastered` | Room v4 (`SanctuaryRepository.persistFullState`) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Clear next-action guidance & 1-tap `Next due` jump + optional 15m recall block (`reminderEnabled = false`) | `FeynmanRecallSection.kt` (Next-Action callout + `Next due` + `Add 15m Recall Block Today`) | `FeynmanEngine.getRecallNextActionGuidance` + `suggestNextRecallStartTime` + `SanctuaryViewModel.quickCreateTimeBlock` | Room v4 (`timeBlocks` via `SanctuaryRepository`, alarms untouched) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Low-Energy / MVD calm priority queue (`<= 3` urgent items, dynamic priority banner, clean `Full Mode` exit clearing both flags) | `FeynmanRecallSection.kt` (`isLowEnergy` banner + `More controls` + `Full Mode`) | `FeynmanEngine.getLowEnergyRecallDeck` + `SanctuaryViewModel.exitLowEnergyMode` | Room v4 (`lowEnergyMode`, `mvdModeEnabled`) | `FeynmanRecallParityTest` (uncompiled) | `PARTIAL` |
| Loading, Empty, Filtered-Empty, Validation, Vault Error + `Retry` / `Open Backups`, `updateState` disk-write `runCatching` toast, and deck `runCatching` Recovery | `FeynmanRecallSection.kt` + `GrowthScreen.kt` + `SanctuaryViewModel.kt` | `SanctuaryViewModel.isStateLoading`, `stateLoadError`, `retryLoadState()`, `setBackupHubOpen(true)`, `updateState`, `recoveryEpoch` | Room v4 / `Bundle` `rememberSaveable` | Static symbol check (`CONFIRMED`); device runtime **`BLOCKED`** | `PARTIAL` |
| Accessibility (`>= 48.dp` targets, TalkBack roles/headings/`liveRegion`) & Light/Dark Ink & Ember compliance (`0` raw `Color(0x...)` literals) | `FeynmanRecallSection.kt` | Compose `semantics`, luminance-aware `InkEmberDark*` / `CairnStatus*` tokens | N/A | Static token/brand/UI contract check (`CONFIRMED`); TalkBack runtime **`BLOCKED`** | `PARTIAL` |
| Non-destructive soft-archive `isArchived` field on `LearnedItem` / `LearnItem` (`DEC-013`) | Not added (`Models.kt` preserved unchanged) | Deferred per schema protection | Room v4 preserved unchanged | `FeynmanRecallParityTest.dec013AndNativeUiContractsStayCompliantAcrossFeynmanFiles` | `DEFERRED` |
| Native Gradle unit test, Lint, Debug/Release APK, rotation & process-death runtime verification | `native/` Gradle wrapper + Android SDK 36 + JDK 17 + emulator/phone | `./native/gradlew -p native testDebugUnitTest lintDebug assembleDebug` | Room v4 + `rememberSaveable` + DataStore | `./native/gradlew -p native testDebugUnitTest` / `lintDebug` / `assembleDebug` | `BLOCKED` |

---

## 3. Preserved Time Blocking & Today/Navigation Summaries

- **Native Time Blocking (`PARTIAL` — code complete, uncompiled):** `domain/TimeBlockLifecycleEngine.kt`, `TimeBlockLifecycleParityTest.kt`, `ui/SanctuaryViewModel.kt`, `ui/screens/TimeBlocking{Modals,ReviewAndWeek,Screen}.kt`.
- **Native Today & Primary Navigation (`PARTIAL` — code complete, uncompiled):** `domain/TodayNavigationEngine.kt`, `TodayAndNavigationParityTest.kt`, `ui/components/{AppShellChrome,GlobalModals}.kt`, `MainActivity.kt`, `ui/screens/TodayScreen.kt`.

---

## 4. Protected Boundaries Preserved (`CONFIRMED`)
- **Zero modifications** to: Room database schema v4 (`Models.kt`, `Entities.kt`, `AppDatabase.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`, `SettingsDataStore.kt`, `schemas/*.json`), `.scb` backup/import codecs & PIN security (`PinSecurityAndBackupEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`, `BackupEngine.kt`), all 12 files under `alarms/`, `LifeSystemsSection.kt`, `SettingsScreen.kt`, Mind Map composables, `TimeBlocking*.kt`, `TimeBlockLifecycleEngine.kt`, `TodayNavigationEngine.kt`, `TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, and `src/*`.

---

## 5. Exact Next Step
- **`combined native Mind Map, Life Systems, and whole-app phone polish`** (`GrowthHubBodyAndMindMap.kt`, `LifeSystemsSection.kt`, whole-app `native/` phone polish).
