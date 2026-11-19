# Session 2026-11-19 06:00 hardening-parts2-3-and-part4-start (reconstructed from workspace files)
Tool/account tag: ai-studio (reconstructed by next session from pre-checkpoint workspace files)
Chunk: 4 (Hardening Parts 2.2–2.9, 3.1–3.4, and partial Part 4)  Last commit: (AI Studio mode — synced by user to main)
## Done
- **Part 2 (Steps 2.2–2.9 Alarm Hardening):**
  - Wired `AlarmInstanceEntity` (`alarm_instances` Room v3) and `AlarmEventEntity` (`alarm_events` Room v4, capped at 2,000 rows, `MIGRATION_3_4`) with exported Room schemas `3.json` and `4.json`.
  - Implemented `DeviceProtectedAlarmStore.kt` JSON snapshot in device-protected storage for `LOCKED_BOOT_COMPLETED` Direct Boot rescheduling before first unlock, alongside `AlarmWatchdogWorker.kt` (15m WorkManager periodic reconciliation + app-open `getNextAlarmClock()` check).
  - Implemented `AlarmPermissionPolicy.kt`, `AlarmRingingPolicy.kt`, `AlarmEventDiagnosticPolicy.kt`, and `AlarmWatchdogPolicy.kt` pure JVM policy engines; expanded `AlarmHealthCheckSection.kt` (10 diagnostics + Copy Log + Events viewer + 7-brand battery guide); created `docs/PHONE_TEST_LIST.md` (14 real-phone scenarios).
- **Part 3 (Steps 3.1–3.4 Data Safety):**
  - Upgraded `.scb` backup archives to 600,000-iteration PBKDF2-HMAC-SHA256 + AES-256-GCM ZIP compression (`25 MiB` cap, header AAD, zip-slip/bomb bounds) and encrypted pre-import restore points via `BackupSafManager.kt`.
  - Added `backup_rules.xml` & `data_extraction_rules.xml` (`allowBackup="false"`, DB/prefs/device store excluded), plus `AndroidKeystoreJournalCipher.kt` field-level AEAD encryption on Room journal & state vault records.
  - Documented multi-device E2EE sync architecture in `docs/ARCHITECTURE.md` §10 (SAF synced folder & Drive `drive.appdata` design only).
- **Part 4 (Partial OWASP MASVS Foundations):**
  - Added `network_security_config.xml` (`cleartextTrafficPermitted="false"`, zero `INTERNET` permission), `PinAttemptLimiter` exponential cooldown, `PinSecurity` 210k-iteration PBKDF2-HMAC-SHA256 PIN hashing, `BiometricAuthHelper.kt`, `ScreenSecurityEffect.kt` (`FLAG_SECURE` + `setRecentsScreenshotEnabled`), `proguard-rules.pro` (`Log.v/d/i` strip + R8 rules), and zero `android.util.Log` calls across `native/app/src/main/java`.
  - Added tests expanding the suite to 16 test files (`PinSecurityBackupMigrationTest`, `EncryptedBackupAndGrowthLabTest`, `AlarmInstanceStateMachineTest`, `AlarmRingingPolicyTest`, `AlarmPermissionPolicyTest`, `AlarmWatchdogPolicyTest`, `AlarmEventAndDiagnosticTest`, `DeviceProtectedAlarmStoreTest`).
## Tested
- Reconstructed from workspace files prior to session end (`docs/HARDENING.md` recorded `67/67` JVM tests across 16 suites during Part 2/3; Part 4 remained `pending`). Fresh JDK 17 + SDK 35/36 baseline build (`task-676`) launched at start of next session to verify exact current compile/test/lint state.
- On a real phone: **no**.
## Not done / next steps (in order)
1. Confirm baseline `testDebugUnitTest assembleDebug lintDebug` result in the current session.
2. Complete remaining Part 4 hardening fixes (`clearPassword()`, hidden passphrase/reset PIN inputs, SAF copy size/path bounds) and record the full OWASP MASVS checklist in `docs/HARDENING.md`.
3. Execute Parts 5, 6, and 7 in order.
## Broken or risky
- `docs/HARDENING.md` (Parts 4–7 pending) and `docs/PARITY.md` (older `45/45` / `100k` / `SHA-256` summary lines) had not yet been updated to match Parts 2–4 changes on disk.
- Minor Part 4/5/6 items remaining to audit and fix in next session (`AlarmChannelManager.isChannelUsable()` missing-channel return, main-thread `StrictMode` & PIN/health dispatch, `<48.dp` touch targets, `PasswordVisualTransformation` on passphrase/reset PIN).
## Decisions made
- Used Android Keystore AEAD field-level encryption for private journal/vault text (`JournalTextCipher`) instead of SQLCipher to avoid native binary bloat while preserving Room schema migrations.
- Upgraded PIN storage to `v2$210000$<salt>$<hash>` PBKDF2-HMAC-SHA256 with transparent legacy v1 SHA-256 upgrade on successful unlock.
## Questions for the user
- Same open Part 1 decisions: confirm final `applicationId`, create external release keystore, and register for Android Developer Verification if needed in your region.
## APK (if any)
- None uploaded (`No APK until I say`).
