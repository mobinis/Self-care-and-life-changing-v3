# Phase 1 Chunked Native Test Diagnosis & Readiness — 2026-12-09 00:28 PST

**Baseline:** `io.github.mobinis.cairn` (`v3.5.0`, `versionCode 36`, `com.selfcarehero.nativeapp`, `STORAGE_VERSION = 25`)

---

## 1. Why Gradle Failed & How Chunked `kotlinc` Solves Pure-Kotlin Testing Here
- This runtime container has **`4,096 MiB` RAM / `0` swap** on an in-RAM `overlay` `/` filesystem plus `~600 MiB` RSS for Vite dev server (`control-plane-api` respawns Vite if stopped). Full AGP + KSP + Gradle caches (`1.1 GiB+`) trigger container OOM reboots at `:app:kspDebugKotlin`.
- Switching to **`kotlinc 2.0.21` + JUnit `4.13.2` + `kotlinx-serialization 1.7.3` + `kotlinx-coroutines 1.9.0` (`/opt/kotlin-cli/`)** compiles and runs pure-Kotlin domain, plugin, and parity suites in **small chunks** (`<45s` per chunk, leaving `~2,578 MiB` RAM available).

---

## 2. Complete Native Test Audit (`33` Suites Accounted For)

### Executed via Chunked `kotlinc 2.0.21` (`CWD = /app/applet/native/app`, `22` Suites / `190` Tests)
1. **Main Pure Sources Compiled Cleanly:**
   - `native/.../domain/*.kt` (`33/34` files, excluding Android-Context `LocalCrashReporter.kt`): **COMPILE PASS** (`0` errors)
   - `native/.../plugins/*.kt` (`7/7` files): **COMPILE PASS** (`0` errors)
2. **Plugin Chunk (`PluginPlatformContractTest`):** **`73` run: `57 PASS`, `16 FAIL`**
   - Note: `#01`, `#28`, and `#29` pass cleanly when executed with `Cwd = /app/applet/native/app` (running from repo root hits legacy `app/src/main/AndroidManifest.xml`).
   - Exact `16` real failures (targets for **Phase 2**):
     - S2 Checksum/Asset parity: `#32`, `#45` (`UNHASHED_FILE: docs/CAPABILITIES.md` in `daily-calm-checkin-1.0.0`), `#76` (`MISSING_DECLARED_ASSET: assets/icon.svg`)
     - S10 / Tier-2 packages: `#71` (`psycho-cybernetics`: `unconfirmed_delete_rejected` cancelled + `globalInvariantsAndProofMatrix` `disclaimerOk=false`), `#72` (`second-brain`: `unconfirmed_delete_rejected` cancelled), `#73` (`journal-hub`: `jh-denied-room-cap` issues mismatch + `unconfirmed_delete_rejected` cancelled)
     - Archive & Lifecycle/Rollback/Drafts: `#31` (archive validator edge cases), `#37` (`PRESERVE_DATA` orphan delete `rejected` vs `applied`), `#42` (upgrade/rollback `expected:<2> but was:<null>`), `#43` (incompatible downgrade `FAILED` vs `ENABLED`), `#51` (`LOCAL_DRAFT_UNSIGNED` vs `LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED`)
     - Export Context & Visual Builder/Navigation: `#47`, `#49`, `#60`, `#63`, `#66`
3. **Chunk A2 (`WholeAppPolishContractTest`, `EncryptedBackupAndGrowthLabTest`, `DirectBootAlarmStoreTest`):** **`11 / 11 PASS`** (`6.27s`)
4. **Chunk B2 (`TodayAndNavigationParityTest`, `TimeBlockLifecycleParityTest`, `TimeBlockingEngineTest`, `TimeBlockingOverhaulAndCircadianTest`, `DateTimeAndHorizonTest`):** **`32` run: `31 PASS`, `1 FAIL`**
   - Single failure: `TimeBlockLifecycleParityTest.kt:684` (`splitTimeBlockAndBufferProjectionAndCopyDayPlanMaintainParityContracts`) — `TimeBlockingWaveAndDial.kt`, `TimeBlockingScreen.kt`, and `TimeBlockingReviewAndWeek.kt` currently lack `"Buffer Cushion"`, `"onSplitBlock"`, `"Copy -> Tomorrow"`, `"Copy -> +2d"`, and `"24H TIME GRID (SECONDARY)"` after the prior overhaul (targets **Phase 4 / Area 2**).
5. **Chunk C (`LifeSystemsParityTest`, `LifeSystemPolicyTest`, `FeynmanRecallParityTest`, `MindMapParityTest`, `ScienceEnginesParityTest`, `RelationshipAndAnalyticsTest`, `XpStreakAndSm2Test`, `CalendarGridAndShutdownSyncTest`):** **`48 / 48 PASS`** (`0.70s`)
6. **Chunk D2 (`AlarmPermissionPolicyTest`, `AlarmRingingPolicyTest`, `AlarmWatchdogPolicyTest`, `MediaAndSoundPolicyTest`):** **`17 / 17 PASS`** (`0.21s`)
7. **Chunk E (`SelfTestEngineAndReportTest`):** **`9 / 9 PASS`** (`1.54s`)

### Remaining `11` Native Test Files Diagnosed (`NOT EXECUTED` via Standalone `kotlinc`)
- **Real Compiler Bug Found (`1`):** `TimeBlockTimerAndWaveParityTest.kt` (lines `125..221`) calls `SanctuaryJson.codec.decodeFromString(...)`, whereas `Models.kt:21` defines `val SanctuaryJson: Json` directly (**fix in Phase 2**).
- **Android / Room / Compose / Robolectric / `BuildConfig` Dependent (`10`):**
  - `AdaptiveReminderAndAlarmMathTest.kt` (references `alarms.AlarmScheduleGateway`/`AlarmInstanceRouter`, co-located with Android `AlarmManager` class `AndroidAlarmScheduleGateway.kt`)
  - `NativeIdentityContractTest.kt` & `SkeletonSanityTest.kt` (need AGP `BuildConfig`; note `NativeCoreMetadata` lives in `MainActivity.kt:92`)
  - `DeviceProtectedAlarmStoreTest.kt`, `PinSecurityBackupMigrationTest.kt`, `AlarmEventAndDiagnosticTest.kt`, `AlarmInstanceStateMachineTest.kt`, `Chunk3UiAndWidgetContractTest.kt`, `PluginHostRobolectricTest.kt`, `RoomMigrationContractTest.kt` (require Android/SQLite/Room/Compose/Robolectric on a `>= 8 GiB` RAM runner or CI `.github/workflows/build-apk.yml`).

---

## 3. Readiness for Phase 2
- **Can Phase 2 run next in this container?** **Yes — in chunked `kotlinc` mode!**
  - Phase 2 fixes in `native/.../plugins/*.kt`, `PluginPlatformContractTest.kt`, and `TimeBlockTimerAndWaveParityTest.kt` (`SanctuaryJson.codec` -> `SanctuaryJson`) can be compiled and re-tested directly here in seconds per chunk.
  - Note: Phase 3–5 Compose UI code edits (`Areas 1–3`) can also be written cleanly and audited via contract tests here, while final `:app:compileDebugKotlin`, Robolectric (`PluginHostRobolectricTest`, `RoomMigrationContractTest`), `:app:lintDebug`, and `:app:assembleDebug` APK packaging require a `>= 8 GiB` RAM runner / CI (`build-apk.yml`).
