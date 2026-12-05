# Current Native Android Parity Map — Cairn (`native/`)

Updated: 2026-12-05 (Batches 1–7 + **Time Blocking Complete Parity** + **Batch 8 Plugin Platform & Visual Drag-and-Drop Builder** Web Preview + shared contracts `COMPLETE` & live verified (`348/348` unit/parity tests, `7/7` alarm-lock, `23/23` reality audit, `0` TS errors, `vite build` PASS, Headless Chromium QA PASS); Native Kotlin sources complete on disk (`PARTIAL`), while ALL Native compilation, Gradle unit tests, Android Lint, APK builds, and device QA are **`BLOCKED`** in the current container)  
Official Android App: `native/` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Reference Surface: `src/` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`, Batches 1–8 Time Blocking + Plugin Platform aligned)  

> **Toolchain Truth Statement (`AI_CORE_OPERATING_RULES.md` Rule 9):**
> Current workspace inspection confirms `java`, `javac`, `gradle`, `adb`, `aapt2`, `apksigner`, `/opt/android-sdk`, `/dev/kvm`, `.local-signing/`, and `native/app/build/outputs/apk/debug/app-debug.apk` are ALL **absent** in this container mount. Earlier historical runs (`2026-12-03`) executed on a provisioned SDK container (`165/165` unit tests, `app-debug.apk` `47ad128d...`), which is not present on disk now. Therefore all post-2026-12-03 native Kotlin changes (Time Blocking `FocusSessionEngine`, `WaveHorizon`/`RadialDial`, and Batch 8 `PluginSchemaAndProfile.kt`, `PluginsScreens.kt`, `PluginPlatformContractTest.kt`) remain **`BLOCKED`** for compilation, JUnit execution, lint, APK packaging, release signing, and physical-device QA until run with JDK 17 + Android SDK 36.

---

## 1. Parity Matrix Summary

| Surface / Batch | Web (`src/`) Status | Native (`native/`) Status | Verification Status (`native/`) |
|---|---|---|---|
| **Time Blocking — Complete Parity (`Now / Plan / Review`, Wave Horizon, 24h Radial Dial, Epoch Timer, Future Horizon, Buffers, Scope Variants, Recovery Adaptation, Past-Time Logging `v25`, Review Insights)** | **`COMPLETE`** (Aligned 1:1 with `timeblocking-contract-v25.json` & `timeBlockTimerEngine.ts`) | **`PARTIAL`** (Pure Kotlin engines `FocusSessionEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingAnalytics.kt` + Compose `TimeBlockingWaveAndDial.kt`, `TimeBlockingModals.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingScreen.kt` on disk) | Web & contract parity `5/5` + `348/348` live verified (`2026-12-05`); Native `TimeBlockLifecycleParityTest` & `TimeBlockTimerAndWaveParityTest` on disk (`BLOCKED` in container) |
| **Batch 8 — Plugin Platform & Visual Drag-and-Drop Builder (`.bloomplugin`, `plugin-contract-v1.json`, `cairn_plugins_v1`, Deny-by-Default Consent, Bounded Interpreter, `Today` Slot, 4-Preset Simulator)** | **`COMPLETE`** (`src/plugins/*`, `src/components/plugins/*`, `TodayScreen.tsx`, `ActionSheet.tsx`, `SettingsScreen.tsx`, Chromium QA verified) | **`PARTIAL`** (`PluginSchemaAndProfile.kt`, `PluginsScreens.kt`, `TodayNavigationEngine.kt`, `SanctuaryViewModel.kt`, `MainActivity.kt`, `GlobalModals.kt`, `SettingsScreen.kt`, `TodayScreen.kt`, `assets/sample_plugins/daily-calm-checkin.bloomplugin` on disk; `rememberSaveable` form resilience applied `2026-12-05`) | Shared contract `tests/pluginPlatformParity.test.ts` (`7/7` PASS) & sample `.bloomplugin` SHA-256 verified byte-identical (`5,104` B); Native `PluginPlatformContractTest.kt` on disk (**`BLOCKED`** in container) |
| **Today & Primary Navigation** (`TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayNavigationEngine.kt`) | `COMPLETE` (Batch 2 + `plugins` route + slot) | `PARTIAL` (Code complete on disk; post-Batch-8 compile & device runtime `BLOCKED`) | `TodayNavigationEngine` updated for `SanctuaryRoute.PLUGINS`; Gradle/device **`BLOCKED`** |
| **Feynman Recall** (`FeynmanRecallSection.kt`, `GrowthScreen.kt`, `FeynmanEngine.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` (Batch 3) | `PARTIAL` (Unchanged cleanly; container Gradle/device **`BLOCKED`**) | Unexecuted in current container (**`BLOCKED`**) |
| **Mind Map** (`MindMapEngine.kt`, `MindMapSection.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` / N/A | `PARTIAL` (Pure Kotlin + Compose on disk) | Unexecuted in current container (**`BLOCKED`**) |
| **Life Systems** (`LifeSystemEngine.kt`, `LifeSystemsSection.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | `COMPLETE` / N/A | `PARTIAL` (Pure Kotlin + Compose on disk) | Unexecuted in current container (**`BLOCKED`**) |
| **Whole-App Polish** (Shell, Modals & All Screen Surfaces + `WholeAppPolishContractTest.kt`) | `COMPLETE` (Ink & Ember verified on desktop & `390x844` mobile) | `PARTIAL` (Zero raw `Color.White`/`Color.Black`/`Color(0x`/`FontWeight.Black` violations verified statically across all Kotlin plugin/UI files `2026-12-05`) | Static AST/regex & delimiter checks (`121` Kotlin files, `0` errors) PASS; TalkBack & physical Android contrast QA **`BLOCKED`** |
| **Shared Relational Model Expansion (`OPEN-008`: `PracticeRecord`, `TransformationExperiment`, `CapacityMode`, `v25 -> v26` / Room `v4 -> v5`)** | `DEFERRED` (`NEEDS_DECISION`) | **`DEFERRED` / `NEEDS_DECISION`** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`) | Intentionally untouched; Room stays `v4` and JSON stays `STORAGE_VERSION = 25` |

---

## 2. Workstream A — Native Mind Map Breakdown (`PARTIAL`)

| Capability | Native UI Owner | Native Engine / State Owner | Persistence Owner | Verification | Status |
|---|---|---|---|---|---|
| Interactive 2D Orbital Mind Map Canvas (pan + clamped zoom, node hit-testing, hierarchy edges, progress halos, Low-Energy focus dimming) | `MindMapSection.kt` (`MindMapOrbitalCanvasSection`) | `MindMapEngine.buildGraphLayout`, `MindMapEngine.fitZoom` / clamp, `remember { Paint() }` | Derived from Room v4 `NodeItem`, `ev`, `timeBlocks`, `futureHorizons`, `customJournal` | `MindMapParityTest` on disk; Gradle/device **`BLOCKED`** | `PARTIAL` |
| Search, Domain & Focus Filters, Low-Energy Mode filter (`rememberSaveable` state across config changes) | `MindMapSection.kt` (`MindMapFilterBar`) | `MindMapEngine.filterNodes` | Room v4 `lowEnergyMode` / `mvdModeEnabled` | Same | `PARTIAL` |
| Phone Bottom/Inspector Sheet for Selected Node (`TodayScreen` habit toggle, `editNode`, `archiveNodeItem`, `addSkillForPillar`, inline `Schedule 15m Block`) | `MindMapSection.kt` (`SelectedNodeInspectorSheet`) | `SanctuaryViewModel` (`toggleHabit`, `upsertNodeItem`, `archiveNodeItem`, `quickCreateTimeBlock`) | Room v4 (`SanctuaryRepository.persistFullState`) | Static symbol & delimiter checks (`CONFIRMED`); runtime **`BLOCKED`** | `PARTIAL` |

---

## 3. Workstream B — Native Life Systems Breakdown (`PARTIAL`)

| Capability | Native UI Owner | Native Engine / State Owner | Persistence Owner | Verification | Status |
|---|---|---|---|---|---|
| Multi-system overview (`ACTIVE`, `PAUSED`, `ARCHIVED` filter tabs, `primarySystemId` badge & pinning, health ring & weekly adherence insights) | `LifeSystemsSection.kt` (`LifeSystemsHubSection`) | `LifeSystemEngine.evaluateSystemHealth`, `sortAndFilterSystems`, `computeWeeklySummary` | Room v4 (`lifeSystems`, `primaryLifeSystemId`, `ev`) | `LifeSystemsParityTest` on disk; Gradle/device **`BLOCKED`** | `PARTIAL` |
| Phone-first 3-step System Creation & Editor Wizard + Inline Validation + `rememberSaveable` draft persistence | `LifeSystemsSection.kt` (`LifeSystemEditorDialog`) | `LifeSystemEngine.validateSystemDraft`, `SanctuaryViewModel.upsertLifeSystem`, `setPrimaryLifeSystem`, `setLifeSystemStatus`, `deleteLifeSystem` | Room v4 (`SanctuaryRepository.persistFullState`) | Same | `PARTIAL` |
| Cue -> Routine -> Reward Daily Check-In, Linked Habits, Daily Condition Adaptations & Deep Link to `TIME_BLOCK` | `LifeSystemsSection.kt` (`SystemDetailCard`, `DailyAdaptationBanner`) + `TodayScreen.kt` (`TodaysPrimaryLifeSystemCard` `onOpenTimeBlocking`) | `LifeSystemEngine.toggleStepCompletion`, `applyDailyAdaptation`, `SanctuaryViewModel` mutations | Room v4 (`lifeSystems`, `ev`, `timeBlocks`) | Static symbol & delimiter checks (`CONFIRMED`); runtime **`BLOCKED`** | `PARTIAL` |

---

## 4. Workstream C — Native Whole-App Phone, Accessibility & Visual Polish Breakdown (`PARTIAL`)

| Scope | Concrete Fixes Applied | Static Contract / Test Owner | Status |
|---|---|---|---|
| **Ink & Ember Dark-Mode Contrast & Zero Raw Colors** | Zero `Color(0x...)`, `Color.White`, `Color.Black`, or `FontWeight.Black` violations outside `ui/theme/` (verified across `PluginSchemaAndProfile.kt`, `PluginsScreens.kt`, `TimeBlockingScreen.kt`, etc.). | `WholeAppPolishContractTest` + `PluginPlatformContractTest` | `PARTIAL` |
| **TalkBack Semantics, Touch Targets & Reduced Motion** | `heading()`, `Role.Tab` + `selected`, `Role.RadioButton`, `LiveRegionMode.Polite`, Canvas `contentDescription` + `remember { Path() }`, `48.dp` minimum targets (`sizeIn`/`heightIn`), and `LocalSanctuaryStyle.current.reducedMotion` across shell & screens. | `WholeAppPolishContractTest` | `PARTIAL` |
| **Keyboard IME, Scrollable Modals, Inline Validation & State Survival** | `.imePadding()`, `.verticalScroll(rememberScrollState())`, inline error states, and `rememberSaveable` form/selection preservation (upgraded across `PluginsScreens.kt` on `2026-12-05`). | Static AST/delimiter checks (`121` Kotlin files, `0` errors); runtime **`BLOCKED`** | `PARTIAL` |

---

## 5. Preserved Protected Boundaries (`CONFIRMED`)
- **Protected Boundaries Untouched:** All 12 files under `alarms/`, Direct Boot/channels/foreground services/watchdog, Room v4 schema/migrations/DAOs/Repository (`data/*`, `AppDatabase`), `SettingsDataStore.kt`, `.scb` backup/import codecs & PIN security (`PinSecurityAndBackupEngine.kt`, `PinLockScreen.kt`, `EncryptedBackupAndCopilotEngine.kt`, `BackupEngine`), `SelfTestSection.kt`, `AlarmHealthCheckSection.kt`, `OemBatteryGuideDialog.kt`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, and the 7 web `verify:alarm-lock` files (`7/7` PASS).

---

## 6. Exact Next Step
1. **Native Verification (`BLOCKED` -> JDK 17 + Android SDK 36 Environment):** Run `./native/gradlew -p native compileDebugKotlin testDebugUnitTest lintDebug assembleDebug` to execute all `32` JUnit suites (including `PluginPlatformContractTest`, `TimeBlockTimerAndWaveParityTest`, `TimeBlockLifecycleParityTest`, `PinSecurityBackupMigrationTest`) and produce `app-debug.apk`.
2. **Release Keystore Restoration (`OPEN-001` Option B):** Restore `.local-signing/cairn-release.keystore` + `.local-signing/.env.release-signing` offline before running `./native/gradlew -p native assembleRelease` or `scripts/build_native_signed_apk.sh`.
3. **Physical Device QA (`C1–C18`, `GD1–GD20`):** Install & verify Direct Boot, alarms, Doze/DND, plugin ZIP import/sandbox, focus timer process-death survival, and TalkBack on physical Android hardware.
4. **Future Scope Gate (`OPEN-008` `NEEDS_DECISION`):** Obtain explicit approval before introducing `v25 -> v26` / Room `MIGRATION_4_5` relational models (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
