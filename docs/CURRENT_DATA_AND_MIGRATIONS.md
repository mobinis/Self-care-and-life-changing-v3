# Current Data, Persistence & Migrations — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from source on 2026-12-03; `STORAGE_VERSION = 25` under `DEC-020` / Time Blocking Slice 2 Option A; Room `v4` untouched)

---

## 1. Web Client Persistence (`src/` — `STORAGE_VERSION = 25`)

- **Canonical Root Type:** `AppState` in `src/types/index.ts` (including `PastTimeEditEntry` and extended `UnplannedTimeLog`).
- **Canonical Version:** `STORAGE_VERSION = 25` (`src/services/storagePersistence.ts`, `src/data/seedData.ts`, idempotent non-destructive `v20..v24 -> v25` migration via `migrateToV25`).
- **Dual-Layer Persistence Engine (`src/services/storagePersistence.ts`):**
  - **Layer 1 (Primary Authority):** IndexedDB database `SelfCareHeroHardwareDB` (DB version `1`, object store `hardware_persistence`, keyPath `variantId`).
  - **Layer 2 (Mirror / Fallback):** Capacitor `Preferences` + `window.localStorage` under key `selfcare_hero_${variantId}_hardware_state` (with legacy key read fallback for `bloomquest_state_v22` .. `v19`).
  - **Cross-Healing:** If either layer is empty, `loadState()` heals the missing layer from the intact layer before invoking `ensureCompleteSchema()`.
- **Canonical Progress History (`state.ev`):**
  - `EventRecord[]` (`{ t, d, n, c, x }`) on `AppState.ev` is the single canonical source of truth for habit completions, Life Systems counts, XP deltas, streaks, Lally automaticity curves, and analytics (`src/types/index.ts:57-63`).
- **Optional Cloud Encrypted Backup (`src/utils/cloudCryptoBackup.ts`, `src/services/googleDriveService.ts`):**
  - Client-side `PBKDF2-SHA256` (`100,000` rounds) + `AES-GCM-256` encryption (`firebase` 13.2.0 via `firebase-applet-config.json`).

---

## 2. Native Android Persistence (`native/` — Room v4 + Schema `v25` + DataStore)

| Component | Identifier / Location | Details | Status |
|---|---|---|---|
| **Room Database** | `selfcare_hero_sanctuary.db` (`native/.../data/AppDatabase.kt:31`) | `version = 4`, `exportSchema = true`; test DB `selfcare_hero_selftest_ns.db` (`AppDatabase.kt:83`) — **100% untouched in Slice 2** | `PROTECTED` / `CONFIRMED` |
| **Room Entities (11 tables)** | `native/.../data/Entities.kt` | `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events` | `PROTECTED` / `CONFIRMED` |
| **Room Migrations** | `AppDatabase.kt:36-68` | `MIGRATION_1_2` (`alarm_reminders.lastTriggerStatus`, `future_plans.priorityIndex`), `MIGRATION_2_3` (`alarm_instances` + 4 indexes), `MIGRATION_3_4` (`alarm_events` + 3 indexes) | `PROTECTED` / `CONFIRMED` |
| **Room Exported Schemas** | `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/` | **`2.json`, `3.json`, `4.json` exist**; **`1.json` is absent** (`DOCUMENTED-CONFLICT` with `v1` baseline claim) | `CONFIRMED` / `BLOCKED` |
| **State Vault & Backup Codec** | `StateVaultEntity` (`singletonKey = "primary"`), `BackupEngine.STORAGE_VERSION = 25` (`PinSecurityAndBackupEngine.kt`) | Stores full `AppState` JSON (incl. `UnplannedTimeLog` + `PastTimeEditEntry`) encrypted via `AndroidKeystoreJournalCipher` (`enc_v1:` AES-256-GCM, Keystore alias `selfcare_hero_journal_aes_v1`), idempotent `v20..v24 -> v25` migration via `normalizePastTimeLogs`; also projects normalized rows into Room tables atomically via `SanctuaryRepository` | `CONFIRMED` |
| **Web vs Native Schema Version Sync** | Both `src/` and `native/` now use **`STORAGE_VERSION = 25`** | Both platforms import/upgrade portable JSON `v20..v25` idempotently and keep parity fields (`UnplannedTimeLog` exact/approximate precision, origin/linkage, friction, edit history, `systems`, `futureHorizonPlans`) symmetric | `CONFIRMED` |
| **Settings & Security Prefs** | `SettingsDataStore` (`selfcare_hero_settings`, `SettingsDataStore.kt:21`) | Theme preset, MVD/low-energy toggles, coins, rest tokens, PIN lock (`PBKDF2WithHmacSHA256` `210,000` iterations + rate limiter in `PinAttemptLimiter`), biometric flag, quiet hours, user profile | `PROTECTED` / `CONFIRMED` |
| **Direct Boot & Alarm Reliability Prefs** | `DeviceProtectedAlarmStore.kt` (`direct_boot_alarm_events.json`), `NativeAlarmScheduler.kt` (`selfcare_alarm_reliability_prefs`, `selfcare_direct_boot_prefs`) | Device-encrypted storage survives pre-unlock boot for alarms without exposing Room/journal vault data | `PROTECTED` / `CONFIRMED` |
| **Encrypted `.scb` Backup Archives** | `EncryptedBackupAndCopilotEngine.kt` + `BackupSafManager.kt` | Zipped `.scb` archive encrypted with `PBKDF2WithHmacSHA256` (`600,000` rounds) + `AES/GCM/NoPadding` (256-bit key, 96-bit IV, 128-bit auth tag, header AAD, 25 MiB cap, pre-import restore point). Note web `cloudCryptoBackup.ts` uses `100,000` PBKDF2 rounds. | `PROTECTED` / `CONFIRMED` |
| **OS Auto-Backup Exclusions** | `AndroidManifest.xml` (`android:allowBackup="false"`), `backup_rules.xml`, `data_extraction_rules.xml` | Prevents unencrypted OS cloud sync from copying Room DB, DataStore, or Direct Boot files | `PROTECTED` / `CONFIRMED` |

---

## 3. Non-Negotiable Data & Future Plugin Rules

- Do **not** rename Room DB (`selfcare_hero_sanctuary.db`), DataStore (`selfcare_hero_settings`), Keystore alias (`selfcare_hero_journal_aes_v1`), or Direct Boot prefs (`BRAND_CAIRN.md`).
- Do **not** change `state.ev` semantics, `STORAGE_VERSION` migration behavior (`25`), PIN PBKDF2/lockout behavior, or `.scb` import/export rules without explicit `OPEN-008` approval.
- `.bloomplugin` runtimes (`src/plugins/pluginStorage.ts` and `native/.../plugins/PluginSchemaAndProfile.kt` — `cairn_plugins_v1`) store packages, consent grants, records, and quarantined payloads strictly in isolated storage (`cairn_plugins_v1::` prefix on Web, `filesDir/cairn_plugins_v1` on Android), and **never** receive direct access to Room (`AppDatabase` / `SanctuaryDao`), `SettingsDataStore`, `StateVaultEntity`, `state.ev`, journal ciphertext/plaintext, PIN hashes, or `.scb` backups. (`Updated 2026-12-05`)
