# Current Native Android Parity Map — Cairn (`native/`)

Updated: 2026-12-08 (Batches 1–7 + **Time Blocking Complete Parity** + **Batch 8 Plugin Platform & Visual Drag-and-Drop Builder** + **Native Compose UI/Theme Alignment with Preview**: Web `348/348` PASS, `7/7` alarm-lock, `0` TS errors, `vite build` PASS, Chromium Playwright QA PASS; **Native UI (`native/`):** Typography enforced with `FontFamily.SansSerif` (overriding device cursive fonts), Ink & Ember Preview tokens (`#F8F7F4`, `#1E201E`, `#E05D38`), 14.dp/10.dp corner shapes, redesigned Quick Actions bottom sheet (Universal Quick Add + 8 dual-column cards + 2 utility cards), "Systems" bottom nav tab, and Insights focus donut gauge fully wired; `:app:testDebugUnitTest` **`176/176` PASS (`32` suites)**, `:app:lintDebug` **`0` errors**, `:app:assembleDebug` **PASS** (`Cairn-v3.5.0-debug.apk` `23,356,465` B, `apksigner` v2+v3 verified, zero-WebView); Release signing **`BLOCKED`** pending `.local-signing/cairn-release.keystore` (`DEC-006`) & physical device QA **`needs phone test`**)  
Official Android App: `native/` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Reference Surface: `src/` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`, Batches 1–8 Time Blocking + Plugin Platform aligned)  

> **Toolchain Truth Statement (`AI_CORE_OPERATING_RULES.md` Rule 9):**
> OpenJDK 17 (`/opt/jdk-17`) and Android SDK 35/36 (`/opt/android-sdk`) were provisioned cleanly without creating `native/local.properties`. `:app:testDebugUnitTest` (`176/176`), `:app:lintDebug` (`0` errors), `:app:assembleDebug` (`Cairn-v3.5.0-debug.apk`), and `:app:assembleRelease` R8 compilation (`app-release-unsigned.apk`) all succeeded on 2026-12-05. Signed Release APK distribution remains **`BLOCKED`** (`.local-signing/cairn-release.keystore` absent per `DEC-006`) and physical-phone QA remains **`BLOCKED` (`needs phone test`)**.

---

## 1. Parity Matrix Summary

| Surface / Batch | Web (`src/`) Status | Native (`native/`) Status | Verification Status (`native/`) |
|---|---|---|---|
| **Time Blocking — Complete Parity (`Now / Plan / Review`, Wave Horizon, 24h Radial Dial, Epoch Timer, Future Horizon, Buffers, Scope Variants, Recovery Adaptation, Past-Time Logging `v25`, Review Insights)** | **`COMPLETE`** (`timeblocking-contract-v25.json` & `timeBlockTimerEngine.ts`) | **`compiled and tested here`** (UI/timer/lifecycle/review parity + malformed-slot fix) | `TimeBlockLifecycleParityTest` & `TimeBlockTimerAndWaveParityTest` **PASS** (`176/176` total); device runtime **`needs phone test`** |
| **Batch 8 — Plugin Platform & Visual Drag-and-Drop Builder (`.bloomplugin`, `plugin-contract-v1.json`, `cairn_plugins_v1`, Deny-by-Default Consent, Bounded Interpreter, `Today` Slot, 4-Preset Simulator)** | **`COMPLETE`** (`src/plugins/*`, `src/components/plugins/*`, Chromium QA verified) | **`compiled and tested here`** (`PluginSchemaAndProfile.kt`, `PluginsScreens.kt`, `assets/sample_plugins/daily-calm-checkin.bloomplugin`) | `PluginPlatformContractTest` **PASS** (`176/176` total) + `.bloomplugin` asset confirmed inside `app-debug.apk`; device runtime **`needs phone test`** |
| **Today & Primary Navigation** (`TodayScreen.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayNavigationEngine.kt`) | `COMPLETE` | **`compiled and tested here`** (`SanctuaryRoute` 11 routes, `Chunk3UiAndWidgetContractTest` PASS) | Compiled & unit-tested; device UI **`needs phone test`** |
| **Feynman Recall, Mind Map, Life Systems & Whole-App Polish** (`FeynmanRecallSection.kt`, `MindMapSection.kt`, `LifeSystemsSection.kt`, `WholeAppPolishContractTest.kt`) | `COMPLETE` | **`compiled and tested here`** | All unit & lint checks **PASS**; TalkBack / dark-light phone contrast **`needs phone test`** |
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
