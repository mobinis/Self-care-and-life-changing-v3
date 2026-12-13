# Session Log — OpenJDK 17 + `kotlinc 2.0.21` Native Batch Verification & Defect Fixes

- **Date:** `2026-12-13 04:00 PST`
- **Baseline:** `io.github.mobinis.cairn` (`v3.5.0`, `versionCode 36`, `com.selfcarehero.nativeapp`, `STORAGE_VERSION = 25`)
- **Status:** **`COMPLETE` — Web `461/461 PASS` (`56` suites) + Audit `35/35 PASS` (`5` suites) + Native Pure-Kotlin `kotlinc 2.0.21` `239/239 PASS` (`28/37` suites); Full AGP/KSP/Room/Robolectric (`9` suites) & Signed Release APK remain CI/keystore-gated (`BLOCKED`)**

---

## 1. Toolchain Installed (Bounded Low-RAM Mode)
- Installed **OpenJDK `17.0.21.1`** + **`kotlinc 2.0.21`** (`/opt/kotlin-cli`, symlinked in `/usr/local/bin/`) + Android SDK `platform-34-ext12` (`android.jar`), Compose Desktop JVM JARs (`1.7.0`, `collection-jvm-1.4.5`, `ui-util-desktop-1.7.0`), `kotlinx-serialization-*-jvm-1.7.3.jar`, `kotlinx-coroutines-core-jvm-1.9.0.jar`, `junit-4.13.2.jar` in `/opt/kotlinc_deps`.
- Kept all `kotlinc`/`java` heaps bounded (`-Xmx768m`) in this `4,096 MiB / 0 swap` container with zero AGP/Gradle daemon pressure.

---

## 2. Real Bugs Caught & Fixed in Native Kotlin Source & Tests

1. **`native/app/src/main/java/com/selfcarehero/nativeapp/domain/CloudAiHubEngine.kt`:**
   - Fixed type/nullability/property mismatches against `Models.kt`: made `GoalRoadmapUndoSnapshot.connectedGoals` nullable (`List<ConnectedGoal>? = null`), switched `buildPreflightContextDiff` habits/skills section from non-existent `state.hb`/`state.lr` to `state.nodes`, switched `ConnectedTimeBlock` summary from `b.status` to `b.outcome`, and added null-safe handling on `state.connectedGoals` and `state.connectedTimeBlocks`.
   - Fixed `buildAndValidatePluginDraft` capability/schema generation bugs that caused every generated draft to fail `PluginDraftImporter.validateDraftJson`: aligned `ALLOWED_PLUGIN_CAPABILITIES` with `PluginCapability.entries`, checked `CapabilityRegistry.isExplicitlyDenied`, and emitted strict `PluginPlatformJson.json`-serialized `manifest.json` + `document.json` (`routes`, `collections`, `PluginNodeDef` with `timerMinutes`, `storage.namespace = resolvedPluginId`).

2. **`native/app/src/main/java/com/selfcarehero/nativeapp/domain/JournalHubEngine.kt`:**
   - Fixed `hydrateJournalHubRecords` ordering bug where existing `JournalHubMetadata` with default `createdAtMs = 0L` / `updatedAtMs = 0L` sorted behind unannotated entries from the same day by falling back to the entry ID's inferred timestamp when timestamps are `0L`.

3. **Native JUnit Tests Updated for Strict Schema & Multi-CWD Discovery:**
   - Updated `CloudAiHubEngineTest.kt`: nullable `connectedGoals` safe calls (`?.firstOrNull()?.title`), opt-in `includeGoalsAndRoadmap = true` redaction test after default exclusion check, and real `"plugin.storage"` capability assertion.
   - Updated `JournalAndLibraryEngineTest.kt`: constructed `ConnectedGoal` (instead of `RoadmapGoal`) for `AppState.connectedGoals`.
   - Updated `resolveNativeAppDir()` / `findProjectRoot()` in `PluginPlatformContractTest.kt`, `NativeIdentityContractTest.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlockTimerAndWaveParityTest.kt`, `WholeAppPolishContractTest.kt`, `LifeSystemsParityTest.kt`, `MindMapParityTest.kt`, and `ScienceEnginesParityTest.kt` so they check for `MainActivity.kt` and skip legacy WebView `app/` when executed from workspace root.

---

## 3. Verification Results (All Run After Final Edit)

| Gate | Command / Scope | Result |
|---|---|---|
| Native Domain, Plugins & Theme Sources | `kotlinc 2.0.21` (`-Xmx768m`, `domain/*`, `plugins/*`, `ui/theme/{Color,Type,ThemePresets}`) | **`COMPILE PASS` (`0` errors)** |
| Native Plugin Platform Contract Suite | `JUnitCore` `PluginPlatformContractTest` | **`87 / 87 PASS`** (`2.988s`) |
| Native Domain, Hub, Virtue, Science & Parity Suites (`26` suites batch) | `JUnitCore` across `26` pure-Kotlin suites (incl. `CloudAiHubEngineTest`, `JournalAndLibraryEngineTest`, `LifeSystemsParityTest`, `MindMapParityTest`, `ScienceEnginesParityTest`) | **`235 / 235 PASS`** (`7.770s`) |
| Native DirectBoot & Device-Protected Alarm Storage (`2` suites) | `JUnitCore` `DirectBootAlarmStoreTest` + `DeviceProtectedAlarmStoreTest` | **`4 / 4 PASS`** (`1 + 3`) |
| **Total Native Pure-Kotlin Verified** | **`28 / 37` suites** | **`239 / 239 PASS`** (`0` fail) |
| Protected Alarm Lock Integrity | `npm run verify:alarm-lock` | **`7 / 7 PASS`** |
| TypeScript & Build | `npx tsc --noEmit`, `lint_applet`, `compile_applet` | **`PASS` (`0` errors)** |
| Web Unit & Parity Suites (`56` suites) | `npm test` | **`461 / 461 PASS`** |
| Reality, Security & Kotlin Audit (`5` suites) | `npx tsx --test tests/audit/*.test.ts` | **`35 / 35 PASS`** |
| Release Bundles & Manifest | `npm run build && python3 scripts/package_deliverables.py` + `mirrors.json` sync | **`PASS`** (`Web-and-Docs` 4,001,284 B; `Source-and-AndroidCI` 16,939,644 B) |
| Remaining Android/Room/Robolectric/BuildConfig (`9` suites), Compose Screens & Release Signing (`DEC-006`) | `PluginHostRobolectricTest`, `AlarmInstanceStateMachineTest`, `AlarmEventAndDiagnosticTest`, `RoomMigrationContractTest`, `Chunk3UiAndWidgetContractTest`, `PinSecurityBackupMigrationTest`, `AdaptiveReminderAndAlarmMathTest`, `SkeletonSanityTest`, `NativeIdentityContractTest` | **`BLOCKED / CI-GATED`** |
