# AI Protected Boundaries — BloomQuest / Cairn

Status: **Protected Boundaries Register** (`PROTECTED` — untouched during repository cleanup)

---

## 1. Protected Alarm & Direct-Boot Subsystem

| Surface | Files / Identifiers | Protection Reason |
|---|---|---|
| **Web Alarm-Lock Files (7/7 SHA-256 locked)** | `src/services/nativeReminderBridge.ts`, `src/services/NativeAlarmBridge.ts`, `src/utils/adaptiveReminderEngine.ts`, `src/services/mediaStore.ts`, `src/components/reminders/AdaptiveReminderCenterModal.tsx`, `src/components/reminders/HighPriorityAlarmModal.tsx`, `src/components/reminders/MultiDayAlarmManager.tsx`, plus `scripts/verify-alarm-lock.mjs` | Checked on every verification run (`npm run verify:alarm-lock`). Any modification breaks hash integrity and native bridge invariants. |
| **Native Manifest & Receivers** | `native/app/src/main/AndroidManifest.xml`, `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, `AlarmKlaxonPlayer`, `HardAlarmActivity`, `NativeAlarmScheduler`, `AlarmScheduleGateway`, `DeviceProtectedAlarmStore`, `AlarmChannelManager`, `AlarmWatchdogWorker`, `NudgeAlarmWorker`, `DeviceSelfTestRunner`) | Governs `LOCKED_BOOT_COMPLETED` Direct Boot rescheduling, `setAlarmClock()`, `mediaPlayback` FGS, lock-screen `showWhenLocked`/`turnScreenOn`, DND channels (`selfcare_hard_alarms_v2`, `selfcare_normal_reminders_v1`, `selfcare_missed_alarms_v1`), and 15m Watchdog. Zero `SYSTEM_ALERT_WINDOW`, zero `INTERNET`. |
| **Native Alarm Domain State & Math** | `AlarmInstanceStateMachine.kt`, `AlarmPermissionPolicy.kt`, `AlarmRingingPolicy.kt`, `AlarmWatchdogPolicy.kt`, `AlarmEventDiagnosticPolicy.kt`, `DirectBootAlarmCodec.kt`, `AdaptiveReminderEngine.kt` | Pure Kotlin alarm state machine, permission evaluators (API 26–37), and trigger calculators. |

---

## 2. Protected Persistence, Migrations, Security & User Data

- **Web Canonical Types & Dual-Layer Persistence:** `src/types/index.ts` (`AppState`), `src/services/storagePersistence.ts` (`STORAGE_VERSION = 23`, IndexedDB `SelfCareHeroHardwareDB` + Capacitor/LocalStorage mirror), `src/utils/cloudCryptoBackup.ts`.
- **Canonical Progress Event Log (`state.ev`):** `EventRecord[]` ownership on `AppState.ev` must never be bypassed or altered.
- **Native Room Database & Migrations:** `native/app/src/main/java/com/selfcarehero/nativeapp/data/*` (`AppDatabase` v4 `selfcare_hero_sanctuary.db`, `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `SanctuaryDao`, `SanctuaryRepository`, `Entities.kt`, `AlarmInstanceMapper.kt`), `native/app/schemas/*` (`2.json`, `3.json`, `4.json`).
- **Encrypted Storage, PIN & Backups:** `AndroidKeystoreJournalCipher.kt` (alias `selfcare_hero_journal_aes_v1`), `SettingsDataStore.kt` (`selfcare_hero_settings`), `PinSecurityAndBackupEngine.kt` (`PBKDF2WithHmacSHA256` 210k PIN + `PinAttemptLimiter`, `BackupEngine.STORAGE_VERSION = 24`), `EncryptedBackupAndCopilotEngine.kt` (`.scb` AES-256-GCM 600k PBKDF2), `BackupSafManager.kt`, `backup_rules.xml`, `data_extraction_rules.xml`.

---

## 3. Protected Build Identity, Tests, CI & Frozen Legacy Roots

- **App Identity (`native/app/build.gradle.kts`):** `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionCode = 36`, `versionName = "3.5.0"`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `native/debug-only.keystore`.
- **Tests, Scripts & CI:** `tests/*.test.ts`, `tests/audit/expensive-device-reality-audit.test.ts`, `native/app/src/test/**`, `.github/workflows/{web,native,build-apk}.yml`, `scripts/verify-alarm-lock.mjs`. (`scripts/package_deliverables.py` stopped writing to `app/` under `OPEN-002`; `scripts/build_native_signed_apk.sh` enforces `.local-signing/cairn-release.keystore` without auto-regeneration under `OPEN-001` Option B.)
- **Frozen / Local-Only Paths:** `app/` skeleton + local `app/google-services.json`, `android/`, root Gradle/Capacitor config (`OPEN-003`), `.local-signing/` permanent keystore & credentials (gitignored, never commit), active `public/downloads/` v3.5.0 ZIPs + `.sha256` + Build-36 checksums, `public/assets/aistudio/**`.

---

## 4. Verification of Boundary Integrity

- Cleanup & approved `OPEN-001`–`OPEN-005` resolutions modified **0** files inside `src/`, `native/app/`, `tests/`, `.github/`, `android/`, or protected alarm/persistence/migration/backup/signing-config source files (`CONFIRMED` via `diff -rq` against upstream `cdbb6f95` and `npm run verify:alarm-lock`).
