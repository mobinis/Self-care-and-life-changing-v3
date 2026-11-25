# Session Log — Step 3: Complete Device Self-Test & Checklist (`native/`)

Date: 2026-11-25
Package: `/native/` (`com.aistudio.selfcarehero.kzpvqw.native`)
Status: **written, not compiled** (container lacks JDK, Gradle runtime, and Android SDK; GitHub Actions CI compiles & tests after Sync)

## What Changed in Step 3
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmRingingService.kt`: Added missing `MainActivity` import for the silent `mediaPlayback` FGS probe.
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/SelfTestEngine.kt`:
  - Added **AD1–AD20** (`defaultDeepAlarmCatalog`), 9-case `runExtendedAlarmMathCasesOnDevice`, and `hasExactAlarmStateChanged` check in `ReceiverManifestSignals`.
  - Expanded Guided Tests to **GD1–GD20**, Manual Checklist to **C1–C18**, added 8-route `defaultScreenTourCatalog`, extended `PersistedSelfTestState` with backward-compatible fields (`deepAlarmResults`, `featureCoverage`, `screenTourResults`, `lastCrashSummary`), and updated `formatCopyReport` / `formatMarkdownReport` / `formatJsonReport` to start with `resolvedBuildInfoLine()` and flag `NOT COVERED` / failing items near the top.
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt`:
  - Implemented **AD1–AD20** real OS/isolated-namespace probes with timeouts and `finally` cleanup.
  - Added `runFeatureRegistryChecks()` running all 32 `docs/PARITY.md` features via an isolated Room namespace (`__selftest_features_ns.db`) + `BackupEngine` round-trip.
  - Upgraded `postSelfTestReminderNotificationWithActions()` for **GD19** (`Complete (+20 XP)` and `Snooze 5m`).
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/FeatureTestRegistryEngine.kt` & `LocalCrashReporter.kt`: Added 32-feature parity test registry, meter/gap detector (`NOT COVERED`), global uncaught crash recorder, and screen-tour route tracker.
- `native/app/src/main/java/com/selfcarehero/nativeapp/SelfCareHeroApp.kt`, `SanctuaryViewModel.kt`, `MainActivity.kt`, `SelfTestSection.kt`, `SettingsScreen.kt`:
  - Wired **"Run everything"** (A1–A13 -> AD1–AD20 -> 32-feature Registry -> 8-route programmatic Screen Tour), **"Share"** (`Intent.ACTION_SEND`), **"Copy report"**, **Feature Coverage meter + red `NOT COVERED` badges**, **Crash Recovery Dialog & Card**, **AD1–AD20**, **GD1–GD20**, and **C1–C18**.
- `native/app/src/test/java/com/selfcarehero/nativeapp/SelfTestEngineAndReportTest.kt` & `NativeIdentityContractTest.kt`:
  - Added tests for 13/20/32/8/20/18 catalog counts, legacy JSON merge compatibility, 9-case extended alarm math, 32-feature coverage & simulated `NOT COVERED` detection, zero-PII reports, and UI/MainActivity Step 3 contracts.

## Integrity & Protected Files
- `npm run verify:alarm-lock`: Passed (all 7 protected `src/` files match baseline SHA-256 checksums).
- Static checks across `native/app/src/main`: Zero `WebView` references, zero bundled web assets, balanced delimiters across all touched files, zero references to `src/`, `android/`, or `app/` modified.

## Next Step (Step 4)
1. User presses **Sync** to push to GitHub.
2. Run Gradle `./gradlew testDebugUnitTest lintDebug assembleDebug` on `native/` and verify the APK with Checklist §1 commands before delivering the first tester APK.
