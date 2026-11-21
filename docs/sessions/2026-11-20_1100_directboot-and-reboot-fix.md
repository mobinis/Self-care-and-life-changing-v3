# Session 2026-11-20 11:00 directboot-and-reboot-fix
Tool/account tag: ai-studio (AI Studio mode, no git)
Chunk: 4 (Real-Device Self-Test Diagnosis & Build #4 C1/C2 Fix)

## User Report Triaged (Samsung SM-M315F, Android 12 / API 31, Build #3 v3.0.0)
- Passed on real device: **A1–A13 Automatic Checks (13/13 PASS)**, **B1–B6 Guided Live Tests (6/6 PASS)**, and **C3 (DND), C4 (Battery saver), C5 (Airplane mode), C9 (Notifications off), C10 (Exact alarm permission off)**.
- Failed on real device: **C1 (Reboot before unlock)** and **C2 (Reboot after unlock, 3-min probe — showed `TIME_SET` without fired event)**.

## Done
- **Fixed C1 Pre-Unlock Direct Boot FBE Crash (`NativeAlarmScheduler.kt`, `HardAlarmActivity.kt`, `AlarmKlaxonPlayer.kt`):**
  - Removed eager Credential-Encrypted `appContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)` from `NativeAlarmScheduler`'s constructor and replaced it with `cePrefsOrNull()` guarded by `UserManagerCompat.isUserUnlocked(appContext)` plus lazy device-protected prefs (`selfcare_direct_boot_prefs`).
  - Removed eager `SanctuaryRepository(applicationContext)` initialization from `HardAlarmActivity.onCreate()` and guarded `logAlarmActionAndFriction()` behind `isUserUnlocked` so tapping Dismiss/Snooze/Complete before first unlock succeeds cleanly.
  - Wrapped `RingtoneManager.getDefaultUri(...)` calls in `AlarmKlaxonPlayer` with `runCatching` for locked-boot safety.
- **Added Pre-Unlock Event Ring Buffer & 15m Cold-Boot Catch-Up (`DeviceProtectedAlarmStore.kt`, `AlarmInstanceStateMachine.kt`):**
  - Added `DirectBootEventEntry` and file-backed `appendEvent()` / `drainEvents()` (`direct_boot_alarm_events.json`, max 40 zero-PII events in `noBackupFilesDir`) flushed automatically into Room once unlocked (`flushDirectBootEventsToRoom()`).
  - Updated `DirectBootAlarmCodec.upcomingForReschedule()` and `NativeAlarmScheduler` (`catchUpLeadMs = 8_000L`) so alarms overdue up to 15 minutes across slow cold boots reschedule safely `+8s` instead of expiring or racing.
- **Serialized BootReceiver & Direct-Boot First Scheduling (`BootReceiver.kt`, `AlarmReceiver.kt`, `AlarmRingingService.kt`):**
  - Added `bootMutex` in `BootReceiver` so rapid boot broadcasts (`LOCKED_BOOT_COMPLETED`, `BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `TIME_SET`) never interleave or cancel each other.
  - Executed `scheduleFromDeviceProtectedStore()` first (fast ~15ms path prior to Room/Keystore initialization), recorded pre-unlock boot & ringing/missed events safely to `DeviceProtectedAlarmStore`, and removed fired `"test"` keys from the Direct Boot snapshot in `AlarmReceiver`.
- **Improved 3-Min Reboot Probe Evaluation (`SelfTestEngine.kt`, `SanctuaryViewModel.kt`):**
  - Updated `evaluateReboot3MinLog()` so genuine boot events (`LOCKED_BOOT_COMPLETED`, `BOOT_COMPLETED`, `QUICKBOOT_POWERON`) take precedence over subsequent `TIME_SET` broadcasts, and surface `LockedBoot=<bool>;Boot=<bool>`.
  - Flushed buffered Direct Boot events into Room before refreshing reboot probe status in `SanctuaryViewModel`.
- **In-Place Upgrade Versioning (`native/app/build.gradle.kts`):**
  - Bumped `versionCode = 4`, `versionName = "3.0.0-rebootfix"` with the same `applicationId` and `native/debug-only.keystore` so Build #4 installs right over Build #3 (also testing C12!).

## Tested
- Unit tests (`compiled and tested here`): `testDebugUnitTest` -> **80 / 80 tests passed across 17 suites** (`0 failures, 0 errors, 0 skipped`), including updated `DeviceProtectedAlarmStoreTest` (3 tests) and `SelfTestEngineAndReportTest` (6 tests).
- Android Lint (`compiled and tested here`): `lintDebug` -> **0 errors, 67 warnings**.
- Static checks (`compiled and tested here`): 0 `android.util.Log` calls, 0 `onBackPressed()` overrides, 0 `SYSTEM_ALERT_WINDOW` manifest permissions, 0 deleted files outside/inside repo.
- On a real phone: **needs phone test** for C1, C2, C6, C7, C8, C11, and C12 (installing Build #4 in-place over Build #3).

## APK (Tester Debug Build #4)
- File: `SelfCareHero-v3.0.0-rebootfix-b4-tester-debug.apk` (`native/app/build/outputs/apk/debug/app-debug.apk`)
- Package / Version: `com.aistudio.selfcarehero.kzpvqw.native`, `versionCode = 4`, `versionName = 3.0.0-rebootfix`, `minSdk = 26`, `targetSdk = 36`, minify OFF
- Exact Size: **21,408,541 bytes**
- SHA-256: `98a00c16c4603bb7b776c857a3f662d6b0b5380af04bf02d506c002ef2b9c6b1`
- Verification (`compiled and tested here`): `apksigner verify` PASS (v2+v3, cert `CN=SelfCareHero Debug, O=SelfCareHero, C=US`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`); `aapt2 dump badging` PASS; `zipalign -c -P 16 -v 4` PASS.
- Download links:
  - https://gofile.io/d/kwZZYj4f
  - https://buzzheavier.com/yhmkd8oe3i9o
  - https://tmpfiles.org/wQAKb1Kh5R1K/selfcarehero-v3.0.0-rebootfix-b4-tester-debug.apk
