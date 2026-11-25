# Full Recovery Batches 1–7 Engineering & Verification Handoff

Date: 2026-11-25  
Native Kotlin/Compose App: `/native/` (`com.aistudio.selfcarehero.kzpvqw.native`, 20 domain files, 15 UI screen files, 19 JVM test suites)  
Capacitor Android App: `/android/` (`com.bloomquest.app`, 7 Java classes under `com.bloomquest.app`)  
Related Doc: `/HANDOFF.md`

---

## 1. Completed Batches Inventory (Batches 1–7)

### Batch 1 — Single-Source-of-Truth Native Cleanup (`/native/`)
- Normalized `native/gradle/libs.versions.toml` and removed 11 stale duplicate domain/test files left from an earlier partial edit.
- Audited and aligned `SanctuaryDao.kt`, `AlarmInstanceStateMachine.kt`, `AlarmWatchdogPolicy.kt`, `NativeAlarmScheduler.kt`, and `DeviceProtectedAlarmStore.kt`.

### Batch 2 — Notification Icon, Custom Audio/Icon Validation & Safe Preview (`/native/`)
- Created monochrome status-bar vector icon `native/app/src/main/res/drawable/ic_stat_sanctuary.xml` (`#FFFFFF`) and wired it across alarm/reminder notification builders.
- Created `MediaAndSoundPolicy.kt`: `BuiltInSoundPreset`, offline 22,050 Hz PCM16 WAV synthesizer (`soft_chime`, `gentle_bell`, `focus_pulse`, `urgent_beacon`), strict file size/MIME/decode bounds for custom audio and images, and Direct Boot safe audio cache validation.
- Updated `AlarmKlaxonPlayer.kt`, `HardAlarmActivity.kt`, `AlarmRingingService.kt`, `AlarmReceiver.kt`, `NativeAlarmScheduler.kt`, `DeviceSelfTestRunner.kt`, `BackupSafManager.kt`, `SanctuaryViewModel.kt`, `RemindersScreen.kt`, `SettingsScreen.kt` with sound preset playback, preview/stop, missing-media fallback warnings, and unit coverage in `MediaAndSoundPolicyTest.kt`.

### Batch 3 — Capacitor Android Production Alarm Engine & Bridge (`/android/`)
- Removed stale duplicate `android/app/src/main/java/com/selfcare/hero/core/MainActivity.java`.
- Updated `android/app/src/main/AndroidManifest.xml`: removed `SYSTEM_ALERT_WINDOW`, added `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, declared `AlarmRingingService` (`directBootAware="true"`, `foregroundServiceType="mediaPlayback"`), and marked `AlarmReceiver` / `AlarmActivity` `directBootAware="true"` with `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, and `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
- Added `android/app/src/main/res/drawable/ic_stat_bloomquest.xml` (`#FFFFFF`) and upgraded `android/app/src/main/res/layout/activity_alarm.xml` with `48dp` minimum touch targets (Complete +20 XP, Mute toggle, inline friction radio options, Snooze, Dismiss).
- Implemented/upgraded all 7 Java classes under `android/app/src/main/java/com/bloomquest/app/`:
  - `AlarmStorage.java` (CE-to-DE Direct Boot migration, exact `setAlarmClock` / `setExactAndAllowWhileIdle` / inexact fallback, 65s recurring lead guard, queued `NativeAlarmActionEvent` persistence)
  - `AlarmRingingService.java` (`FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`, partial `WakeLock`, `HandlerThread` `MediaPlayer` `USAGE_ALARM` crescendo + fallback chain, `USAGE_ALARM` vibration, `CHANNEL_HARD_ALARMS` FSI ongoing notification, 5-minute auto-timeout to missed channel)
  - `AlarmReceiver.java`, `AlarmActivity.java`, `BloomQuestNativeBridge.java` (`window.BloomQuestNative`), `MainActivity.java`, and `AlarmSchedulerPlugin.java` (`@CapacitorPlugin(name = "AlarmScheduler")`).

### Batch 4 — In-App Testing Mode & Diagnostics Lab (`/native/`)
- Added `EXTRA_PLANNED_TRIGGER_MS` and `driftMs = nowMs - plannedMs` logging across `AlarmScheduleGateway.kt`, `NudgeAlarmWorker.kt`, and `AlarmReceiver.kt`.
- Added `EXTRA_PREVIEW_ONLY` in `HardAlarmActivity.kt` for safe, muted lockscreen visual/contrast testing without starting `AlarmRingingService` or altering real alarms.
- Added `SelfTestInspectorSnapshot`, `summarizeRecentTriggerDrift(...)`, `formatMarkdownReport(...)`, and `formatJsonReport(...)` (zero-PII, capped at 100 events) in `SelfTestEngine.kt`, live probes in `DeviceSelfTestRunner.kt`, SAF JSON/Markdown export actions in `SanctuaryViewModel.kt` + `SelfTestSection.kt`, and unit tests in `SelfTestEngineAndReportTest.kt`.

### Batch 5 — Life Systems Parity (`/native/`)
- **`native/.../domain/Models.kt`:** Added `@Serializable data class SystemActionLevel` and `LifeSystem` plus backward-compatible `AppState.systems: List<LifeSystem>? = null`.
- **`native/.../domain/LifeSystemEngine.kt`:** Full port of `src/utils/systemSelectors.ts` (`SystemComputedStatus`, 8-mode `SystemConditionMode`, `normalizeLifeSystem`, local-date weekly active days, 14-day friction counting, `selectTodaysSystem`, `selectTodaysSystemWithPausedFallback`, `suggestSystemAdjustment`, `computeWeeklySystemsOverview`, pure read-only `resolveLinkedEntitiesSummary` that never mutates alarms, `getWeeklySystemReflectionQuestions`).
- **`native/.../domain/PinSecurityAndBackupEngine.kt`:** Added `systemsCount` inventory & import summary diffing, backward-compatible `migrateToLatest()` preservation/normalization (`emptyList()` default for legacy backups), and `SeedDataFactory.initialLifeSystems(...)` (`sys_seed_movement`, `sys_seed_learning`).
- **`native/.../ui/SanctuaryViewModel.kt` & Screens:** Added `GrowthHub.SYSTEMS`, Life Systems CRUD + pause/resume/archive/execute handlers delegating completion to linked `NodeItem` without duplicating `EventRecord`s or modifying alarms; created `LifeSystemsSection.kt` (`TodaysPrimaryLifeSystemCard`, `LifeSystemsHubSection`, `LifeSystemComposerDialog`) and wired into `TodayScreen.kt` and `GrowthScreen.kt`.
- **Unit Tests:** Added `LifeSystemPolicyTest.kt` (6 tests covering legacy backup loading, normalization determinism, status transitions, all 8 condition modes, read-only reminder resolution, weekly friction overview) and updated `Chunk3UiAndWidgetContractTest.kt` for `12` `GrowthHub` entries including `GrowthHub.SYSTEMS`.

### Batch 6 — Packaging, Stale Asset Cleanup & CI Alignment
- **Shadowing Config Fix:** Discovered and deleted stale `/src/config.js` (`com.selfcare.hero.core` / `SelfCare Hero - Core`) which was shadowing `/src/config.ts` (`com.bloomquest.app` / `BloomQuest`) during `npx cap copy` / `npx cap sync`.
- **Clean Capacitor Assets:** Ran `npm run cap:build`, stripped `downloads/`, `assets/aistudio/`, `*.zip`, and `*.apk` from `android/app/src/main/assets/public/`, and verified `android/app/src/main/assets/capacitor.config.json` now generates `"appId": "com.bloomquest.app"`, `"appName": "BloomQuest"`.
- **Removed Stale Build Leftovers:** Deleted temporary `build_apk_tmp/` and `tmp/` directories from workspace root.
- **Updated Build & CI Scripts:**
  - `.github/workflows/native.yml`: Added `android-actions/setup-android@v3` + SDK 36 (`platforms;android-36`, `build-tools;36.0.0`), `local.properties` absence check, `./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon`, and clean `SelfCareHero-Native-debug.apk` artifact output.
  - `.github/workflows/build-apk.yml`: Strips `downloads/`, `assets/aistudio/`, `*.zip`, and `*.apk` bloat from `android/app/src/main/assets/public` after `npm run cap:sync`, and fails fast if `android/local.properties` exists.
  - `scripts/build_real_apk.sh`: Replaced legacy `android-23` / `dx` WebView stub assembly with genuine Gradle builds (`native`, `capacitor`, `all`) and explicit JDK + `ANDROID_HOME` prerequisite validation (no `local.properties` creation, no stub APK synthesis).
  - `scripts/package_deliverables.py`: Added `native` alongside `app`, `gradle`, `.github` in `include_dirs`.
  - `native/app/proguard-rules.pro`: Added `-keep` rule for `NudgeAlarmWorker`.

### Batch 7 — Final Verification & Audit Summary

#### Checks Actually Executed & Passed in This Workspace
1. **`npm run verify:all`** (exited 0):
   - `npm run verify:alarm-lock`: All **7** protected alarm/media/native bridge files in `src/` matched baseline SHA-256 checksums (`nativeReminderBridge.ts`, `NativeAlarmBridge.ts`, `adaptiveReminderEngine.ts`, `mediaStore.ts`, `AdaptiveReminderCenterModal.tsx`, `HighPriorityAlarmModal.tsx`, `MultiDayAlarmManager.tsx`).
   - `npm test`: **309/309** tests passed across **42** suites (`0` failed).
   - `npm run lint` (`npx tsc --noEmit`): **0** TypeScript errors.
   - `npm run build` (`tsc && vite build`): Production bundle + PWA precache built cleanly.
2. **Capacitor Asset & Config Verification:**
   - `npx cap copy android` generated `android/app/src/main/assets/capacitor.config.json` with `"appId": "com.bloomquest.app"` and `"appName": "BloomQuest"`.
   - Verified `android/app/src/main/assets/public` contains zero `.zip`, `.apk`, `downloads/`, or `assets/aistudio/` bloat.
3. **Static Android Verification:**
   - Confirmed zero `local.properties` under `native/` or `android/`.
   - Confirmed zero `TODO` / `FIXME` / `NotImplementedError` in `native/app/src` and `android/app/src/main/java/com/bloomquest`.
   - XML-parsed both `native/app/src/main/AndroidManifest.xml` and `android/app/src/main/AndroidManifest.xml` and verified every declared Activity, Receiver, Service, Application, and referenced icon/layout file exists on disk (`ALL_MANIFEST_CLASSES_AND_RESOURCES_VERIFIED`).

#### Honest Environment Boundary (Requires GitHub Actions / Android SDK)
- This sandbox does **not** have a JDK, `kotlinc`, `gradle`, Android SDK (`ANDROID_HOME`), or `adb` device runtime.
- Therefore, the following could **not** be executed locally and must run in CI (`.github/workflows/native.yml` and `.github/workflows/build-apk.yml`) or a local Android SDK environment:
  - `./gradlew testDebugUnitTest lintDebug assembleDebug` inside `/native/` (compiling Kotlin 2.0.21 + Compose BOM 2024.12.01 + KSP/Room and running the 19 JUnit 4 test suites).
  - `./gradlew testDebugUnitTest assembleDebug` (or `assembleRelease`) inside `/android/` (compiling Java sources against SDK 34 and producing the signed Capacitor APK).
  - Physical Android device verification (lockscreen FSI alarms, Direct Boot before first unlock, Doze timing, custom SAF sound persistence across reboot).

---

## 2. Recommended Next Steps in CI / On Device
1. Sync to GitHub (`main`) and trigger **Native Android CI** (`.github/workflows/native.yml`) and **Build Signed Android APK** (`.github/workflows/build-apk.yml`) via GitHub Actions to verify Kotlin/Java compilation, JVM tests, lint, and signed APK outputs.
2. Run on-device tests on Android 12–15 covering exact alarm delivery (screen on, locked screen, swiped away, after reboot prior to unlock), custom SAF ringtone fallback, Diagnostics Lab muted lockscreen preview + JSON/Markdown report export, and Today/Growth Life Systems minimum/standard/recovery flows.
