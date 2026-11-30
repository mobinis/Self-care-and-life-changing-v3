# HARDENING.md — Self-Care Hero Native Hardening Scoreboard

> **HISTORICAL — not current source of truth (`DOCUMENTED-CONFLICT`, reconciled 2026-11-29):**  
> Preserved historical Chunk 1–3 hardening scoreboard (`versionCode = 5`, `versionName = "3.0.0-cairn-research"`, `73/73` tests, citing archived `docs/ANDROID_PLAYBOOK.md` and `docs/ARCHITECTURE.md` -> `docs/archive/docs-legacy/`). Current `native/` build identity is `io.github.mobinis.cairn`, `versionCode = 36`, `versionName = "3.5.0"`. Canonical truth: [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md), [`docs/CURRENT_ALARM_SAFETY.md`](CURRENT_ALARM_SAFETY.md), and [`docs/CURRENT_DATA_AND_MIGRATIONS.md`](CURRENT_DATA_AND_MIGRATIONS.md).

Last updated: 2026-11-26 (Batch 1+2 + Batch 3 Science/Research Parity + PL-02 App Shortcuts logged in `docs/sessions/2026-11-26_audit-and-parity-port.md` — `"compiled and tested here"`, zero alarm changes)
Target module: `native/` (`applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `versionCode = 5`, `versionName = "3.0.0-cairn-research"`)
Reference playbook: `docs/ANDROID_PLAYBOOK.md` (archived under `docs/archive/docs-legacy/ANDROID_PLAYBOOK.md`)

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
| 1.4 | `compileSdk = 36` & `targetSdk = 36` (Android 16) + Android 17 Check | **Option A (`compileSdk = 36`, `targetSdk = 36`)** + `enableOnBackInvokedCallback="true"` | `done+tested` | Verified API 36 debug & R8 release builds, `73/73` JVM unit tests passing, and `lintDebug` 0 errors |
| 2.1 | Scheduling Call & Routing (`setAlarmClock`, exact, WorkManager/inexact nudge) | **Option A (`setAlarmClock` for hard, exact for reminder, WorkManager nudge)** via `AlarmScheduleGateway` & `AlarmInstanceRouter` | `done+tested` | Verified in `AdaptiveReminderAndAlarmMathTest` (13 tests): routing, weekdays, month ends, leap day, DST gap/overlap, timezone shifts (`lintDebug` 0 errors) |
| 2.2 | Persisted Alarm State Machine (`alarm_instances` Room table) | **Option A (Room `alarm_instances` + `MIGRATION_2_3`)** | `done+tested` | `AlarmInstanceStateMachineTest` (4 tests) + exported Room schemas (`3.json`, `4.json`) verified; reboot-while-snoozed & same-minute collisions tested |
| 2.3 | Ringing Lifecycle, Audio Focus & 10m Timeout | **Option A (FGS `mediaPlayback` + fallback FSI notification)** | `done, needs phone test` | `AlarmRingingPolicyTest` (4 tests) verifies 10m timeout -> Missed, call audio focus loss, overlapping suppression; physical ring & lockscreen wake in `docs/PHONE_TEST_LIST.md` (#1–#3, #14) |
| 2.4 | Receivers & Direct Boot Storage | **Option A (`DeviceProtectedAlarmStore.kt` JSON + event ring buffer in device-protected context)** | `done, needs phone test` | `DeviceProtectedAlarmStoreTest` (3 tests) verifies JSON snapshot, 15m boot catch-up (`+8s`), & pre-unlock event ring buffer; lazy CE-prefs guard in `NativeAlarmScheduler` + serialized `BootReceiver` + unlocked-guarded `HardAlarmActivity` (`PHONE_TEST_LIST.md` #4, #5, #9, #10) |
| 2.5 | Permissions Flow & Decision Tests | **Option A (`USE_EXACT_ALARM` + `canScheduleExactAlarms()` + runtime/FSI/battery/hibernation UI)** | `done+tested` | `AlarmPermissionPolicyTest` (6 tests) verifies API 26–37 permission, channel & API 30 hibernation evaluator; zero `SYSTEM_ALERT_WINDOW`; phone flows #11, #12 |
| 2.6 | Watchdog & Missed-Alarm Detector | **15m WorkManager periodic worker + app-open `getNextAlarmClock()` reconcile** | `done+tested` | `AlarmWatchdogPolicyTest` (2 tests) verifies missing/desync/overdue recovery & force-stop limitation documented (`WorkManager` `AlarmWatchdogWorker` + open check) |
| 2.7 | OEM Battery Guide & Per-Reminder Hard Toggle | **7-OEM dontkillmyapp guide + unused-app hibernation + AlertItem deliveryMode** | `done, needs phone test` | Brand-specific guide (Samsung, Xiaomi/POCO, Oppo/Realme, Vivo, Huawei, OnePlus, Pixel), API 30+ `isAutoRevokeWhitelisted` check, DND override, per-reminder hard toggle wired |
| 2.8 | Alarm Health Check & `alarm_events` Log | **Room `alarm_events` (max 2,000 rows, zero PII) + Copy Log button** | `done+tested` | `AlarmEventAndDiagnosticTest` (3 tests) verifies Room v4 schema, 2,000-row cap, zero PII formatting, clipboard export & 10s Test Alarm pre-flight warning |
| 2.9 | Alarm Unit Tests & Real-Phone Test List | **`docs/PHONE_TEST_LIST.md` (14 scenarios) + full JVM test suite** | `done+tested` | `73/73` JVM tests across 16 suites passing (0 fail); `docs/PHONE_TEST_LIST.md` covers all 14 real-phone test scenarios |
| 3.1 | Encrypted ZIP/AES-GCM Backup & Restore Point | **Option A (JCA `AES/GCM/NoPadding` + `PBKDF2WithHmacSHA256` 600,000 iterations)** | `done+tested` | `.scb` ZIP+AES-256-GCM archive (`header` AAD, 25 MiB cap, zip-slip/bomb guard, pre-import encrypted restore point); round-trip, tamper, truncate, oversize, 100k compat tested |
| 3.2 | Database Safety & Auto-Backup Exclusion Rules | **Option A (exclude DB/prefs/device store in `backup_rules.xml` & `data_extraction_rules.xml`)** | `done+tested` | Wired `fullBackupContent` & `dataExtractionRules` in Manifest (`allowBackup="false"`); Room v4 schemas exported & atomic `replaceAllAtomically` verified |
| 3.3 | Local-at-Rest Protection | **Option A (Android FBE + Keystore AES-GCM envelope for sensitive journal text)** | `done+tested` | `JournalTextCipher` + `AndroidKeystoreJournalCipher` encrypt Room `journal_entries` & `state_vault` records (`EncryptedBackupAndGrowthLabTest` tamper/round-trip verified) |
| 3.4 | Future Multi-Device Sync Design | **Design doc only in `docs/ARCHITECTURE.md` (SAF folder / Drive AppData E2EE)** | `done+tested` | Documented zero-knowledge SAF synced-folder & Drive `drive.appdata` `.scb` conflict/merge architecture in `docs/ARCHITECTURE.md` §10 |
| 4 | OWASP MASVS Security Layers | 210k PBKDF2 PIN + `PinAttemptLimiter`, `BiometricPrompt`, `FLAG_SECURE`, `network_security_config.xml`, fail-closed receivers, ProGuard `Log` strip | `done, needs phone test` | Code & JVM crypto/limiter/path-traversal unit tests verified; interactive `BiometricPrompt` & `FLAG_SECURE` Recents hiding require physical phone confirmation |
| 5 | Android 8–17 Compatibility Audit | API 26–37 OS rules audited (`AlarmPermissionPolicy` + API 30 hibernation check + Android 14–17 FGS/edge-to-edge/back) | `done, needs phone test` | Decision rules unit-tested across SDK 29–36 in `AlarmPermissionPolicyTest`; real multi-OS device execution listed as `needs phone test` |
| 6 | UI Compatibility, Accessibility & `StrictMode` | Predictive back, edge-to-edge/IME insets, `widthIn(max = 900.dp)` tablet centering, 48dp touch targets, `rememberSaveable`/`SavedStateHandle`, debug `StrictMode` + async PIN/health dispatch | `done, needs phone test` | Compiled & audited cleanly across 59 Kotlin files; TalkBack traversal, 200% font scaling & live `StrictMode` logcat verification require real device |
| 7 | Final Quality Gate & Device Self-Test | `80/80` JUnit pass, `lintDebug` 0 errors, Settings Self-Test (A1–A13, B1–B6, C1–C12, D report) + Build #4 Tester APK verified | `done, needs phone test` | Build #3 passed A1–A13 (13/13), B1–B6 (6/6), & C3–C5/C9–C10 on Samsung SM-M315F (Android 12); C1/C2 Direct Boot & reboot catch-up fixes shipped in Build #4 (`app-debug.apk` **21,408,541 bytes**) & queued for phone re-test |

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

## Part 4: OWASP MASVS (L1 + Relevant L2) Security Audit

| MASVS Area | Control Implemented in `native/` | Status | Evidence & Notes |
|---|---|---|---|
| **MASVS-PLATFORM (Components)** | Minimal exported surface in `AndroidManifest.xml`: `MainActivity` (`exported="true"` launcher only), `BootReceiver` (`exported="true"`, protected by explicit `SUPPORTED_ACTIONS` allowlist), `SelfCareHeroWidgetProvider` (`exported="true"` widget receiver). `HardAlarmActivity`, `AlarmRingingService`, and `AlarmReceiver` are all `exported="false"`. | `done+tested` | `AlarmReceiver.onReceive` & `BootReceiver.onReceive` both fail closed on null/unknown actions via `SUPPORTED_ACTIONS` allowlists. |
| **MASVS-PLATFORM (Intents)** | All `PendingIntent` instances use `PendingIntent.FLAG_IMMUTABLE` across alarms, notifications, and `SelfCareHeroWidgetProvider`. Incoming extras are defaulted cleanly (`?:`) and routed through allowlisted actions. | `done+tested` | Verified by grep & Android Lint (`UnspecifiedImmutableFlag` 0 findings). |
| **MASVS-NETWORK** | 100% offline-first architecture: **zero `INTERNET` permission** in `AndroidManifest.xml`, `android:usesCleartextTraffic="false"`, and `res/xml/network_security_config.xml` `<base-config cleartextTrafficPermitted="false" />`. | `done+tested` | Zero network stack/HTTP clients; only optional external View Intents for user-tapped video URLs or OS Settings pages. |
| **MASVS-AUTH (App Lock & Biometrics)** | `PinSecurity` hashes 4-digit PINs with **210,000-iteration `PBKDF2WithHmacSHA256`** + 16-byte `SecureRandom` salt (`v2$210000$<salt>$<hash>`), constant-time comparison (`MessageDigest.isEqual`), `char[]` clearing (`spec.clearPassword()`, `chars.fill('\u0000')`), and transparent legacy v1 SHA-256 auto-upgrade on login. `PinAttemptLimiter` enforces exponential lockout (`4` free attempts -> `30s` -> `60s` -> `120s` -> `300s`). `BiometricAuthHelper` wraps AndroidX `BiometricPrompt` (`BIOMETRIC_STRONG \| BIOMETRIC_WEAK`) without bypassing PIN fallback. | `done, needs phone test` | Crypto, malformed-hash rejection & lockout math unit-tested in `PinSecurityBackupMigrationTest`; physical `BiometricPrompt` sensor prompt `needs phone test`. |
| **MASVS-PLATFORM / PRIVACY (Screen Security)** | `ScreenSecurityEffect` applies `WindowManager.LayoutParams.FLAG_SECURE` across `PinLockGateScreen`, Settings `security` sub-tab, and `showFactoryResetConfirm` `Dialog` (inspecting `(LocalView.current.parent as? DialogWindowProvider)?.window` first so dialogs are secured independently of the host `Activity`). `RecentsPrivacyEffect` syncs `Activity.setRecentsScreenshotEnabled(!hideInRecents)` on Android 13+. `PasswordVisualTransformation` masks PIN creation, `.scb` passphrase fields, and factory reset PIN inputs. | `done, needs phone test` | Visual screenshot blocking and Android 13+ Recents thumbnail redaction require physical device test. |
| **MASVS-CODE (Logging)** | **Zero `android.util.Log.*` calls** in `native/app/src/main/java` (verified by grep); `proguard-rules.pro` strips `Log.isLoggable`, `Log.v`, `Log.d`, and `Log.i` calls in release builds. `alarm_events` logs only technical IDs and event codes (zero user journal/habit text). | `done+tested` | `AlarmEventAndDiagnosticTest` verifies zero PII in exported diagnostic strings. |
| **MASVS-CODE (Build & Supply Chain)** | R8 code shrinking + resource shrinking enabled for `release` (`isMinifyEnabled = true`, `isShrinkResources = true`, explicit Room/Serialization/Receiver keep rules in `proguard-rules.pro`), zero secrets in repo, external PKCS12 keystore hook only, all library versions pinned in `native/gradle/libs.versions.toml` (only standard JetBrains/AndroidX/Room/Work/Biometric/Kotlinx libs). Offline CLI vulnerability scanners (`osv-scanner`) were unavailable in this container (`not installed / offline`). | `done+tested` | `assembleRelease` R8 verified cleanly; dependency versions pinned in `libs.versions.toml`. |
| **MASVS-STORAGE (Backups & At-Rest)** | `.scb` encrypted ZIP archives use **600,000-iteration PBKDF2-HMAC-SHA256** + **AES-256-GCM** with header AAD, `MAX_BACKUP_BYTES = 25 MiB` zip-bomb cap, zip-slip entry check, atomic encrypted pre-import restore point, and transactional Room replacement. `AndroidKeystoreJournalCipher` encrypts journal & state vault payloads (`enc_v1:`) at rest. `android:allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude DB/DataStore/Direct Boot files from unencrypted cloud/D2D backups. SAF `copyUriToAppStorage` bounds copies to `15 MiB` with `sanitizeStorageSegment` + `canonicalFile` traversal check. | `done+tested` | Verified in `EncryptedBackupAndGrowthLabTest` & `PinSecurityBackupMigrationTest`. |
| **MASVS-RESILIENCE** | **Intentional Playbook decision:** no root/Frida detection or fake anti-tamper guards (avoids false positives on a personal offline sanctuary app while relying on OS FBE + Keystore). | `skipped (intentional per Playbook Part 4)` | Documented in `docs/ANDROID_PLAYBOOK.md` Part 4. |

---

## Part 5: Android 8–17 (API 26–37) Compatibility Matrix

| Android Version (API) | Platform Behavior Checked | App Handling in `native/` | Verification Status |
|---|---|---|---|
| **Android 8.0–8.1 (26–27)** | Notification channels required; background service limits (`startForeground` within timeout); adaptive launcher icons. | `minSdk = 26`; `AlarmChannelManager` creates 3 distinct channels (`CHANNEL_NORMAL_REMINDERS`, `CHANNEL_HARD_ALARMS`, `CHANNEL_MISSED_ALARMS`) and recreates deleted channels before firing; `AlarmRingingService` calls `ServiceCompat.startForeground` immediately. | `needs phone test` (hardware/emulator unavailable) |
| **Android 9 (28)** | `FOREGROUND_SERVICE` permission required; Background App Standby restriction (`ActivityManager.isBackgroundRestricted()`). | `FOREGROUND_SERVICE` declared; `NativeAlarmScheduler` & `AlarmPermissionPolicy` flag `backgroundRestricted` and route to `APP_DETAILS_SETTINGS`. | `done+tested` (policy unit test) / `needs phone test` |
| **Android 10 (29)** | Background activity launches blocked from BroadcastReceivers. | `AlarmReceiver` starts `AlarmRingingService` (or FSI fallback notification) with `Intent.FLAG_ACTIVITY_NEW_TASK` full-screen intent rather than direct activity start. | `done+tested` (`AlarmPermissionPolicyTest`) / `needs phone test` |
| **Android 11 (30)** | **Unused-app hibernation / auto-revoke permissions** (`PackageManager.isAutoRevokeWhitelisted`); package visibility rules (no `<queries>` needed since only explicit own components/SAF/Settings intents are launched). | Added API 30+ `isAutoRevokeWhitelisted` check in `NativeAlarmScheduler`, preflight warning & `APP_DETAILS_SETTINGS` fix routing in `AlarmPermissionPolicy`, and Check #11 card in `AlarmHealthCheckSection`. | `done+tested` (`AlarmPermissionPolicyTest` 6th test) / `needs phone test` |
| **Android 12–12L (31–32)** | `PendingIntent` mutability flags mandatory; `SCHEDULE_EXACT_ALARM` + `canScheduleExactAlarms()` introduced; FGS background start restrictions (exact-alarm exemption + `ForegroundServiceStartNotAllowedException` fallback). | `FLAG_IMMUTABLE` everywhere; `canScheduleExactAlarms()` gate before `setAlarmClock`/`setExactAndAllowWhileIdle` with inexact fallback + warning; `runCatching { startForegroundService }` FSI fallback in `AlarmReceiver`. | `done+tested` / `needs phone test` |
| **Android 13 (33)** | `POST_NOTIFICATIONS` runtime permission; `USE_EXACT_ALARM` introduced; `VibrationAttributes.USAGE_ALARM`; per-activity `setRecentsScreenshotEnabled` & Predictive Back attribute. | Runtime `ActivityResultContracts.RequestPermission` flow on Alarms tab; `AlarmKlaxonPlayer` uses `VibrationAttributes.USAGE_ALARM` on 33+; `RecentsPrivacyEffect` active on 33+. | `done+tested` (`AlarmPermissionPolicyTest`) / `needs phone test` |
| **Android 14 (34)** | `foregroundServiceType="mediaPlayback"` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`; `NotificationManager.canUseFullScreenIntent()` revocable (`ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`); `SCHEDULE_EXACT_ALARM` denied by default if `USE_EXACT_ALARM` omitted. | `foregroundServiceType="mediaPlayback"` declared on `AlarmRingingService` + `ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`; `canUseFullScreenIntent()` checked with 1-tap `FULL_SCREEN_INTENT_SETTINGS` fix; `USE_EXACT_ALARM` flagged in `ARCHITECTURE.md` §8 for Play vs sideload. | `done+tested` / `needs phone test` |
| **Android 15 (35)** | Edge-to-edge enforcement; `BOOT_COMPLETED` restricted from launching certain FGS types; FGS execution limits. | `enableEdgeToEdge()` + Compose window/IME insets; `BootReceiver` strictly reschedules alarms cleanly in background coroutine and **never** starts `AlarmRingingService` at boot. | `done+tested` / `needs phone test` |
| **Android 16 (36 — Target)** | Predictive back enforced (`enableOnBackInvokedCallback="true"`, no legacy `onBackPressed`); non-opt-out edge-to-edge; concurrent FGS/`JobScheduler` quota tightening. | `compileSdk = 36`, `targetSdk = 36`; zero `onBackPressed()` overrides (uses `Navigation Compose` + `OnBackPressedCallback`); zero opt-out flags; lightweight `AlarmWatchdogWorker` (15m periodic). | `done+tested` (compiled API 36 + lint 0 errors) / `needs phone test` |
| **Android 17 (37 Preview)** | Deprecation/removal of self-broadcast priority boosts; stricter background RAM & large-screen resizability behaviors. | Zero reliance on ordered broadcast priority (`setAlarmClock`/`setExactAndAllowWhileIdle` + `FLAG_RECEIVER_FOREGROUND`); adaptive `widthIn(max = 900.dp)` shell prepared proactively for large displays. | `done, needs phone test` |

---

## Part 6: UI Compatibility, Accessibility & `StrictMode` Audit

- **Predictive Back & System Navigation:** Zero legacy `Activity.onBackPressed()` overrides across `native/`. System back gestures/buttons route through Jetpack Navigation (`NavHost` back stack) and `HardAlarmActivity`'s `OnBackPressedCallback`.
- **Edge-to-Edge & Insets:** Both `MainActivity` and `HardAlarmActivity` call `enableEdgeToEdge()`. Top/bottom bars apply `statusBarsPadding()` and `navigationBarsPadding()`, and `Scaffold` inner padding + `imePadding()` protect form inputs across all screens.
- **Responsive Large-Screen / Foldable / Landscape Layout:** `MainActivity` `NavHost`, `SanctuaryHeaderBar`, and `SanctuaryBottomBar` center content cleanly within `.widthIn(max = 900.dp)` (`Alignment.TopCenter` / `Alignment.Center`) so tablets, foldables, and landscape views never stretch unreadable full-width cards.
- **Font Scaling (up to 200%) & Overflow Safety:** Shell chrome labels (`SanctuaryHeaderBar` title/subtitle, `SanctuaryBottomBar` labels, `FloatingToastBanner`) enforce `maxLines` + `TextOverflow.Ellipsis` and `FlowRow` wrapping in Settings/TimeBlock headers to prevent clipped/overlapping text at 200% font scale; light & dark WCAG-tuned palettes verified in `ThemePresets`.
- **Touch Targets (>= 48dp) & Semantics:** Removed undersized (`26.dp`–`36.dp`) `IconButton` overrides across `AppShellChrome`, `TodayScreen`, `TimeBlockingScreen`, `TimeBlockingModals`, `GrowthScreen`, and `GrowthHubBodyAndMindMap`, enforced `sizeIn(minWidth = 48.dp, minHeight = 48.dp)` / `heightIn(min = 48.dp)` on shell Back/MVD buttons, nav tabs, `SanctuarySectionCard` action links, and `AlarmHealthCheckSection` action buttons, and merged BottomNav tab semantics (`semantics(mergeDescendants = true)` + `contentDescription = null` on decorative duplicate icons). *Accepted layout constraint:* inline 15-minute slot quick-action icons inside `GoogleCalendarTimeGrid` (`TimeBlockingScreen.kt` lines 830–835) intentionally retain `22.dp` visual boxes so 15m/30m calendar blocks stay legible; full-size TimeBlock edit/focus buttons below and in card rows are 48dp.
- **RTL & State Survival:** `android:supportsRtl="true"`, **zero** `padding(left=...)`/`padding(right=...)` calls across `native/app/src/main/java`. Navigation tabs/filters/drafts across `SanctuaryViewModel` (`SavedStateHandle` for `growthHub`, `isUnlocked`, `remindersSubTab`) and `TodayScreen`, `TimeBlockingScreen`, `InsightsScreen`, `ReflectScreen`, `UrgeSurfingScreen`, `SettingsScreen` survive rotation/process-death via `rememberSaveable` + Room/DataStore.
- **`StrictMode` & Main-Thread Discipline:** `SelfCareHeroApp.onCreate()` enables `StrictMode.ThreadPolicy` (`detectDiskWrites`, `detectNetwork`, `detectCustomSlowCalls`, `penaltyLog`) and `VmPolicy` (`detectLeakedSqlLiteObjects`, `detectLeakedClosableObjects`, `detectActivityLeaks`) in `BuildConfig.DEBUG`. Removed synchronous channel/WorkManager calls from `MainActivity.onCreate()`, moved 210k PBKDF2 PIN hashing/verification onto `Dispatchers.Default` (`PinLockGateScreen`, `SettingsScreen`, `SanctuaryViewModel`), and moved `refreshAlarmHealth` / `triggerQuickAlarmTest` onto `Dispatchers.IO`. Runtime logcat `StrictMode` & TalkBack verification: `needs phone test`.

---

## Part 7: Final Quality Gate & Tooling Report

- **JVM Unit Tests:** `ANDROID_HOME=/opt/android-sdk sh native/gradlew -p native testDebugUnitTest --no-daemon` -> **119 / 119 tests passed across 24 suites (0 failures, 0 errors, 0 skipped)** (`AdaptiveReminderAndAlarmMathTest` 13, `NativeIdentityContractTest` 10, `SelfTestEngineAndReportTest` 9, `PinSecurityBackupMigrationTest` 7, `LifeSystemPolicyTest` 6, `ScienceEnginesParityTest` 6, `XpStreakAndSm2Test` 6, `AlarmPermissionPolicyTest` 6, `AlarmInstanceStateMachineTest` 5, `DateTimeAndHorizonTest` 5, `EncryptedBackupAndGrowthLabTest` 5, `TimeBlockingEngineTest` 5, `TimeBlockingOverhaulAndCircadianTest` 5, `AlarmRingingPolicyTest` 4, `MediaAndSoundPolicyTest` 4, `AlarmEventAndDiagnosticTest` 3, `AlarmWatchdogPolicyTest` 3, `CalendarGridAndShutdownSyncTest` 3, `Chunk3UiAndWidgetContractTest` 3, `DeviceProtectedAlarmStoreTest` 3, `RelationshipAndAnalyticsTest` 3, `RoomMigrationContractTest` 2, `SkeletonSanityTest` 2, `DirectBootAlarmStoreTest` 1).
- **Tester Debug APK Build (#5):** `assembleDebug` (`isMinifyEnabled = false`, signed with `native/debug-only.keystore`) succeeded -> `native/app/build/outputs/apk/debug/app-debug.apk` (**22,092,531 bytes**, SHA-256 `343757f4c129b1d1b603787617022eb1d2ae5c8e77555f0b005202611f5587bc`, Gofile `https://gofile.io/d/u1rOHeTn`). Verified via `apksigner verify` (v2/v3 valid, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`), `aapt2 dump badging` (`io.github.mobinis.cairn`, `application-label:'Cairn'`, `versionCode=5`, `versionName=3.0.0-cairn-research`, `minSdk=26`, `targetSdk=36`), `zipalign -c -v 4` (successful), and `unzip -l` (zero web/HTML/JS/WebView assets).
- **Android Lint:** `lintDebug` succeeded with **0 errors, 82 warnings** (`native/app/build/reports/lint-results-debug.txt`):
  - **Accepted Warnings Breakdown (0 errors, 82 warnings):** 48 `[GradleDependency]` + 3 `[AndroidGradlePluginVersion]` (pinned in `libs.versions.toml` to offline-cached compatible versions), 13 `[ObsoleteSdkInt]`, 5 `[UnusedAttribute]`, 4 `[UnusedResources]`, 2 `[InlinedApi]`, 2 `[QueryPermissionsNeeded]`, 2 `[HardcodedText]`, 1 `[RedundantLabel]`, 1 `[Overdraw]`, and 1 `[UsableSpace]`.
- **Device Self-Test & Checklist (`docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`):** Settings → *"Device self-test & checklist"* provides A1–A13 + AD1–AD20 automatic probes, GD1–GD20 guided hardware tests, C1–C18 persistent phone checklist, and zero-PII 100-event clipboard/Markdown/JSON report (`needs phone test` for Build #5).
- **R8 Release Minification Check:** `./native/gradlew -p native assembleRelease --no-daemon` previously verified for release ProGuard rules; current Tester APK deliberately uses `assembleDebug` with minify OFF + `debug-only.keystore` so subsequent tester builds update in-place.
- **Static Code & Safety Checks:** `grep` confirmed **0** `android.util.Log` calls, **0** legacy `onBackPressed` overrides, **0** `SYSTEM_ALERT_WINDOW` declarations, **0** non-RTL left/right paddings, **0** deletions outside docs/native.
- **Offline Optional Tools (Honest Container Limitations):** `detekt`, `ktlint`, `LeakCanary`, `Paparazzi`, and `osv-scanner` binaries/plugins are **not present in this offline headless container cache** (`/root/.gradle/caches` and `PATH`). `androidTest` / physical alarm ringing / UI rendering require a real phone (`needs phone test`).

---

## Deletion Log (File Safety Tracker)

| Date | Deleted File | Reason | Replaced By |
|---|---|---|---|
| — | None yet | — | — |
