# Session 2026-11-19 14:30 device-selftest-and-tester-apk
Tool/account tag: ai-studio (AI Studio mode, no git)
Chunk: 4 (Device Self-Test & Checklist + Tester APK)

## Done
- Created `docs/SELFTEST_SPEC.md` and `docs/PHONE_TEST_CHECKLIST.md` matching all A1–A13 automatic checks, B1–B6 guided live tests, C1–C12 checklist items, and D report requirements.
- Implemented Settings → **"Device self-test & checklist"** (`SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `SelfTestSection.kt`, `SanctuaryViewModel.kt`, `SettingsScreen.kt`):
  - **A1–A13 automatic non-destructive probes** (`Run all automatic tests`): app/device info, `__selftest_*` Room row write/read/delete + schema v4, DataStore write/read/delete, in-memory 600k AES-256-GCM tamper/wrong-password `.scb` round trip, ephemeral PBKDF2 PIN round trip never touching real PIN, device alarm math across weekdays/month-end/DST/TZ, real 1h `AlarmManager.getNextAlarmClock()` + `alarm_instances` + `DeviceProtectedAlarmStore` probe + cleanup, permissions/channels/volume/DND/battery checks, WorkManager periodic watchdog inspection (`AlarmWatchdogWorker.UNIQUE_WORK_NAME`), PackageManager receiver + `directBootAware` verification, default alarm sound prepare probe, `alarm_events` write/delete probe, and usable space + file round trip.
  - **B1–B6 guided live tests**: real 10s screen-on (4 Yes/No/Skip questions: loud ring, alarm screen, Dismiss, Snooze), 30s locked-screen alarm, 60s swipe-away alarm, vibration test, reminder notification test, and 12s short-timeout Missed-alarm test (`EXTRA_RING_TIMEOUT_MS` scoped strictly to `sourceType = "test"`).
  - **C1–C12 saved phone checklist**: persisted `Not tried` / `Pass` / `Fail` + note + interactive 3-minute reboot probe (`__selftest_reboot_3m` preserved across `BootReceiver` and evaluated from `alarm_events`).
  - **D Summary & Copy report**: summary counts banner + zero-PII 100-event clipboard export.
- Fixed small Settings gap: persisted `customAvatarPath` through `SettingsDataStore`, `SanctuaryViewModel.saveProfile`, and `SettingsScreen`.

## Tested
- Unit tests (`compiled and tested here`): `testDebugUnitTest` -> **79 / 79 tests passed across 17 suites** (`0 skipped, 0 failures, 0 errors`), including 6 new tests in `SelfTestEngineAndReportTest`.
- Android Lint (`compiled and tested here`): `lintDebug` -> **0 errors, 67 warnings**.
- Static checks (`compiled and tested here`): 0 `android.util.Log` calls; 0 deletions outside docs/native.
- On a real phone: **no (needs phone test)** — physical ringing, lockscreen wake, reboot before/after unlock, DND/battery/call interruption, and Guided B1–B6 / Checklist C1–C12 await real-device execution.

## Not done / next steps (in order)
1. User uninstalls any older v2.5.0 or Chunk 1 / Chunk 2 APK, installs Tester APK (`app-debug.apk`), opens **Settings → Device self-test & checklist**, runs A1–A13 + B1–B6 + C1–C12 (or copies report if anything fails).
2. Confirm permanent `applicationId` (currently `com.aistudio.selfcarehero.kzpvqw.native`, recommended `com.selfcarehero.app`) and external release keystore (`RELEASE_KEYSTORE_PATH`) for final signed release APK.
3. Keep `app/`, `android/`, `src/`, `public/`, `build_apk_tmp/` untouched until user confirms native build passes all phone tests.

## Broken or risky
- None in automated JVM checks; physical OEM battery killers (Samsung One UI / Xiaomi MIUI / ColorOS) and Android 14–16 FSI/DND behaviors can only be proven on a real phone (`needs phone test`).

## Decisions made
- Preserved `__selftest_reboot_3m` across `NativeAlarmScheduler.scheduleAllFromRoom()` catch-up / watchdog passes instead of deleting all `sourceType = "test"` instances on boot, so reboot checklist #1/#2 can verify real `BootReceiver` rescheduling.
- Used `assembleDebug` with `isMinifyEnabled = false` and `native/debug-only.keystore` for the Tester APK per user request so subsequent tester builds install seamlessly over this build.

## Questions for the user
- Let me know your permanent `applicationId` choice before final release APK, and share the **Copy report** output if any check shows `FAIL` or `NEEDS ATTENTION` on your phone.

## APK (Tester Debug Build)
- File: `SelfCareHero-v3.0.0-tester-debug.apk` (`native/app/build/outputs/apk/debug/app-debug.apk`)
- Package / Version: `com.aistudio.selfcarehero.kzpvqw.native`, `versionCode = 3`, `versionName = 3.0.0`, `minSdk = 26`, `targetSdk = 36`, minify OFF
- Exact Size: **21,392,161 bytes**
- SHA-256: `b86600c135f3710ac5987573a542de52d577b1894533fc51ce70c20248511637`
- Verification (`compiled and tested here`): `apksigner verify` PASS (v2+v3, cert `CN=SelfCareHero Debug, O=SelfCareHero, C=US`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`); `aapt2 dump badging` PASS; `zipalign -c -P 16 -v 4` PASS.
- Tested download links:
  - https://gofile.io/d/lfCHRtvT
  - https://temp.sh/nUUie/SelfCareHero-v3.0.0-tester-debug.apk
  - Backup mirror: https://buzzheavier.com/fqccftf6vv38
- Tested on phone: no (`needs phone test`)
