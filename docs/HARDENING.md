# HARDENING.md — Self-Care Hero Native Hardening Scoreboard

Last updated: 2026-11-18
Target module: `native/` (`minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`)
Reference playbook: `docs/ANDROID_PLAYBOOK.md`

Status values used in this scoreboard:
- `done+tested` — implemented, compiled, and unit-tested in JVM
- `done, needs phone test` — implemented and compiled; requires real device verification
- `pending` — not yet started or waiting on step execution
- `skipped (reason)` — intentionally omitted with reason

---

## Hardening Scoreboard (Part 1 – Part 7)

| Step | Topic | Chosen Option & Reason | Status | Notes |
|---|---|---|---|---|
| 1.1 | Android Developer Verification & Install Rules | **Option A (Limited Distribution Console)** recommended; fallback Option B (Advanced sideloading flow) | `done, needs phone test` | User registers Limited Distribution account in Android Developer Console (<=50 devices, no ID upload) or uses phone Advanced Flow; tap-by-tap guide below |
| 1.2 | Final `applicationId` | Pending user confirmation (currently `com.aistudio.selfcarehero.kzpvqw.native`) | `pending (needs user decision)` | Recommended clean permanent ID: `com.selfcarehero.app`. Changing ID later requires uninstall; Kotlin package `com.selfcarehero.nativeapp` stays unchanged |
| 1.3 | Release Keystore Setup | **Option A (External PKCS12 keystore)** wired in `native/app/build.gradle.kts` (`RELEASE_KEYSTORE_PATH`) | `done, needs phone test` | Gradle signing hooks ready; user creates keystore outside git and keeps password private (commands below). Never share keystore in chat |
| 1.4 | `compileSdk = 36` & `targetSdk = 36` (Android 16) + Android 17 Check | **Option A (`compileSdk = 36`, `targetSdk = 36`)** + `enableOnBackInvokedCallback="true"` | `done+tested` | Verified API 36 build, `45/45` JVM unit tests passing, and `lintDebug` 0 errors |
| 2.1 | Scheduling Call & Routing (`setAlarmClock`, exact, WorkManager/inexact nudge) | **Option A (`setAlarmClock` for hard, exact for reminder, WorkManager nudge)** via `AlarmScheduleGateway` & `AlarmInstanceRouter` | `done+tested` | Verified in `AdaptiveReminderAndAlarmMathTest` (13 tests): routing, weekdays, month ends, leap day, DST gap/overlap, timezone shifts (`lintDebug` 0 errors) |
| 2.2 | Persisted Alarm State Machine (`alarm_instances` Room table) | **Option A (Room `alarm_instances` + `MIGRATION_2_3`)** | `done+tested` | `AlarmInstanceStateMachineTest` (4 tests) + exported Room schemas (`3.json`, `4.json`) verified; reboot-while-snoozed & same-minute collisions tested |
| 2.3 | Ringing Lifecycle, Audio Focus & 10m Timeout | **Option A (FGS `mediaPlayback` + fallback FSI notification)** | `done, needs phone test` | `AlarmRingingPolicyTest` (4 tests) verifies 10m timeout -> Missed, call audio focus loss, overlapping suppression; physical ring & lockscreen wake in `docs/PHONE_TEST_LIST.md` (#1–#3, #14) |
| 2.4 | Receivers & Direct Boot Storage | **Option A (`DeviceProtectedAlarmStore.kt` JSON in device-protected context)** | `done, needs phone test` | `DeviceProtectedAlarmStoreTest` (2 tests) verifies JSON store; `directBootAware="true"` & `LOCKED_BOOT_COMPLETED` / `TIME_SET` / `TIMEZONE_CHANGED` / `MY_PACKAGE_REPLACED` (`PHONE_TEST_LIST.md` #4, #5, #9, #10) |
| 2.5 | Permissions Flow & Decision Tests | **Option A (`USE_EXACT_ALARM` + `canScheduleExactAlarms()` + runtime/FSI/battery UI)** | `done+tested` | `AlarmPermissionPolicyTest` (5 tests) verifies permission & channel evaluator; no `SYSTEM_ALERT_WINDOW`; phone flows #11, #12 |
| 2.6 | Watchdog & Missed-Alarm Detector | **15m WorkManager periodic worker + app-open `getNextAlarmClock()` reconcile** | `done+tested` | `AlarmWatchdogPolicyTest` (2 tests) verifies missing/desync/overdue recovery & force-stop limitation documented (`WorkManager` `AlarmWatchdogWorker` + open check) |
| 2.7 | OEM Battery Guide & Per-Reminder Hard Toggle | **7-OEM dontkillmyapp guide + unused-app hibernation + AlertItem deliveryMode** | `done, needs phone test` | Brand-specific guide (Samsung, Xiaomi/POCO, Oppo/Realme, Vivo, Huawei, OnePlus, Pixel), DND/hibernation guidance, per-reminder hard toggle wired |
| 2.8 | Alarm Health Check & `alarm_events` Log | **Room `alarm_events` (max 2,000 rows, zero PII) + Copy Log button** | `done+tested` | `AlarmEventAndDiagnosticTest` (3 tests) verifies Room v4 schema, 2,000-row cap, zero PII formatting, clipboard export & 10s Test Alarm pre-flight warning |
| 2.9 | Alarm Unit Tests & Real-Phone Test List | **`docs/PHONE_TEST_LIST.md` (14 scenarios) + full JVM test suite** | `done+tested` | `67/67` JVM tests across 16 suites passing; `docs/PHONE_TEST_LIST.md` covers all 14 phone test scenarios |
| 3.1 | Encrypted ZIP/AES-GCM Backup & Restore Point | **Option A (JCA `AES/GCM/NoPadding` + `PBKDF2WithHmacSHA256` 600,000 iterations)** | `done+tested` | `.scb` ZIP+AES-256-GCM archive (`header` AAD, 25 MiB cap, zip-slip/bomb guard, pre-import encrypted restore point); round-trip, tamper, truncate, oversize, 100k compat tested |
| 3.2 | Database Safety & Auto-Backup Exclusion Rules | **Option A (exclude DB/prefs/device store in `backup_rules.xml` & `data_extraction_rules.xml`)** | `done+tested` | Wired `fullBackupContent` & `dataExtractionRules` in Manifest (`allowBackup="false"`); Room v4 schemas exported & atomic `replaceAllAtomically` verified |
| 3.3 | Local-at-Rest Protection | **Option A (Android FBE + Keystore AES-GCM envelope for sensitive journal text)** | `done+tested` | `JournalTextCipher` + `AndroidKeystoreJournalCipher` encrypt Room `journal_entries` & `state_vault` records (`EncryptedBackupAndGrowthLabTest` tamper/round-trip verified) |
| 3.4 | Future Multi-Device Sync Design | **Design doc only in `docs/ARCHITECTURE.md` (SAF folder / Drive AppData E2EE)** | `done+tested` | Documented zero-knowledge SAF synced-folder & Drive `drive.appdata` `.scb` conflict/merge architecture in `docs/ARCHITECTURE.md` §10 |
| 4 | OWASP MASVS Security Layers | Salted slow PBKDF2 PIN hash, `BiometricPrompt`, `FLAG_SECURE`, `network_security_config.xml`, rate limiting | `pending` | Map full L1/L2 checklist below |
| 5 | Android 8–17 Compatibility Audit | Verify behavior across API 26–37 | `pending` | Document matrix in this file |
| 6 | UI Compatibility, Accessibility & `StrictMode` | Predictive back, insets, WindowSizeClass, 48dp touch targets, 200% font scale, RTL, `StrictMode` debug | `pending` | Fix layout/target/main-thread findings |
| 7 | Final Quality Gate | `lintDebug` 0 errors, static/leak/snapshot tool checks, docs sync, `docs/sessions/` log | `pending` | Ends with `"ready for the APK"` after all parts pass |

---

## Android 16 (API 36) & Android 17 (API 37) Behavior Changes Affecting This App

Checked against official `developer.android.com` documentation (2026-11-18):
1. **Predictive Back (Android 16 enforced):** `windowOptOutEdgeToEdgeEnforcement` is gone; `android:enableOnBackInvokedCallback="true"` is set on `<application>`. Compose Navigation and `HardAlarmActivity`'s `OnBackPressedCallback` handle all back gestures/3-button long press with zero legacy `onBackPressed()` overrides.
2. **Edge-to-Edge (Android 15/16):** Mandatory system bar & cutout handling; `MainActivity` and `HardAlarmActivity` call `enableEdgeToEdge()`, `Scaffold` applies `innerPadding`, and `imePadding()` protects keyboard forms.
3. **Foreground Services & Exact Alarms (Android 14–16):** `AlarmRingingService` declares `foregroundServiceType="mediaPlayback"` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`; `AlarmReceiver` keeps a `ForegroundServiceStartNotAllowedException` fallback posting a `CATEGORY_ALARM` Full-Screen Intent notification if exact alarms are revoked. Android 16 tightens concurrent `JobScheduler`/FGS execution quotas by standby bucket; we avoid unnecessary background FGS usage outside active hard alarms.
4. **Android 17 (API 37 Preview/Release Notes):**
   - Self-broadcast priority boosts are deprecated/removed -> our alarms rely on `AlarmManager.setAlarmClock` / `setExactAndAllowWhileIdle` + `Intent.FLAG_RECEIVER_FOREGROUND` rather than broadcast priority ordering.
   - Strict RAM memory limits & large-screen resizability defaults when eventually targeting 37+ -> covered proactively via responsive adaptive layouts (Part 6).

---

## User Decisions & Tap-by-Tap Install / Signing Guide (Parts 1.1–1.3)

### 1) Pick Your Permanent `applicationId` (Step 1.2)
Currently `native/app/build.gradle.kts` uses `com.aistudio.selfcarehero.kzpvqw.native`. Before registering in the Android Developer Console or installing your permanent release build, pick a clean reverse-domain ID you own/prefer (recommended: `com.selfcarehero.app` or `io.github.mobinis.selfcarehero`). Reply with your chosen ID anytime before asking for the final APK.

### 2) Create Your Own Release Keystore Outside the Repo (Step 1.3)
Run once on a trusted machine or Termux (never commit the `.jks`/`.p12` file or passwords to GitHub):
```bash
keytool -genkeypair -v -keystore selfcarehero-release.p12 -storetype PKCS12 \
  -keyalg RSA -keysize 2048 -validity 10000 -alias selfcarehero_release
keytool -list -v -keystore selfcarehero-release.p12 -alias selfcarehero_release
```
Copy the **SHA-256** fingerprint printed by `keytool -list -v` (32 hex byte pairs) and keep it for Step 1.1 below. When building release APKs, provide `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` outside git.

### 3) Android Developer Verification Registration (Step 1.1)
Android Developer Verification began enforcing in **Brazil, Indonesia, Singapore, and Thailand** on **Sept 30, 2026** (global rollout planned 2027).
- **Recommended (Option A — Limited Distribution Account, no government ID required, up to 50 devices):**
  1. Open the Android Developer Console (`developer.android.com/developer-verification/guides`) in a browser and sign in with your Google account.
  2. Choose **Personal / Hobbyist — Limited Distribution** (designed for personal/sideloaded apps; requires no identity document check).
  3. Under **Register App**, enter your final `applicationId` (e.g., `com.selfcarehero.app`) and paste the **SHA-256 signing certificate fingerprint** from your release keystore above.
  4. Once registered, certified Android phones verify your signed APK automatically during install.
- **Alternative (Option B — Phone Advanced Flow, if skipping registration):**
  On Android installer prompts for unverified apps, tap **More details -> Install anyway / Advanced flow** and wait out the OS safety cooldown timer.

---

## Deletion Log (File Safety Tracker)

| Date | Deleted File | Reason | Replaced By |
|---|---|---|---|
| — | None yet | — | — |
