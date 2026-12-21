# Cairn — Data, Privacy, Security, and Migration Plan

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-01`, `OD-07` (Sideloaded APK), `OD-02`, `OD-03`, `OD-10`, `OD-11`  
**Date:** 2026-12-21  
**Baseline Evidence (`VERIFIED FACT`):** `AndroidManifest.xml` (`allowBackup="false"`, `usesCleartextTraffic="false"`), `network_security_config.xml` (loopback-only cleartext), `backup_rules.xml`, `data_extraction_rules.xml` (excludes DB, prefs, `datastore`, `restore_points`, `imported_media`, `direct_boot_alarm_*.json`, `cairn_plugins_v1/v2`, `icons`, `crash_log_last.txt`), `build.gradle.kts:63-110` (`debug-only.keystore` vs optional `RELEASE_KEYSTORE_*`), Room schema v5 (`13` entities + `state_vault` + `companion_stores`).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Sideloaded APK Distribution Realities (`OD-07`)

Sideloading gives distribution independence **without** exempting the app from Android's security model or user upgrade risks:

| Reality / Hazard | Technical Detail (`VERIFIED FACT` / Android Rule) | Mandatory Phase 3 Safeguard |
|---|---|---|
| **Signing Key Continuity (`CRITICAL`)** | `build.gradle.kts:63-110` configures `debugOnly` (`native/debug-only.keystore`) alongside env-driven `release` signing (`RELEASE_KEYSTORE_PATH`). Android **refuses** to install an APK update if the signing certificate differs (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). | Lock one canonical release keystore (backed up offline by owner); build scripts must **fail release assembly** if `RELEASE_KEYSTORE_*` is missing rather than silently signing with debug keys. |
| **Downgrade & Schema Protection** | Sideloading older APKs or broken Room migrations causes `SQLiteException` / crash loops. | Strictly export Room schemas (`native/app/schemas/`), pre-flight `.scb` auto-snapshot before DB migration, and never ship destructive fallback (`fallbackToDestructiveMigration`). |
| **Android Permissions Still Apply** | Sideloading still enforces runtime `POST_NOTIFICATIONS` (API 33+), `RECORD_AUDIO` (`OD-11`), battery optimization exemptions, and Play Protect unknown-source warnings (`INSTALL_PACKAGES` not needed unless self-updating). | Every permission has a graceful denied state; zero blocking permission gates on startup. |
| **APK Verification & Integrity** | Sideloaded APKs outside Play lack store integrity verification. | Publish SHA-256 checksum + signing cert fingerprint in release checklist (`apksigner verify` already used in `.github/workflows/native.yml`). |
| **Future Play Store Compatibility** | `OD-01` & `OD-07` require keeping Play viability intact. | Zero `DexClassLoader`, zero `WebView`, zero `MANAGE_EXTERNAL_STORAGE`; keep `SCHEDULE_EXACT_ALARM` fallback ready if Play ever replaces `USE_EXACT_ALARM`. |

---

## 2. Privacy, Encryption & Secret Boundaries (`OD-01`–`OD-11`)

1. **Private Data Encrypted at Rest:**
   - Journal entries (`JournalEntryEntity.text`), sensitive Vault items, OAuth/API keys, and optional encrypted Voice recordings use Android `Keystore` AES-GCM (`atRestCipher`).
   - **Never** log decrypted journal text, voice transcripts, API keys, or OAuth tokens in `CrashLog`, `Logcat`, `ReportEngine`, or telemetry.
2. **Android Auto Backup Exclusion (`VERIFIED FACT` preserved):**
   - Keep `allowBackup="false"` and explicit exclusions in `backup_rules.xml` & `data_extraction_rules.xml`, adding `voice_recordings/` and `extensions_v2/` to the exclusion list so unencrypted cloud device backups never siphon private voice clips.
3. **Password-Protected Portable Backups (`.scb`):**
   - `.scb` exports use strong key derivation (e.g., Argon2id or PBKDF2-HMAC-SHA256 with high iteration count + per-archive random salt) + AES-GCM authenticated encryption.
   - Explicit export checkboxes:
     - `[x] Core Plans, Learning Progress, Vault & Playbooks`
     - `[x] Private Journal` (included encrypted)
     - `[ ] Voice Recordings` (opt-in due to file size)
     - `[ ] AI Provider API Keys` (default OFF for safety)
4. **Inbound Import Sanitization (`.clx`, `.cxext`, `.scb`):**
   - Strict ZIP-slip canonical-path verification, decompression ratio/bomb limits (`maxTotalBytes = 100 MB`, `maxEntries = 500`), strict MIME + JSON schema validation (`kotlinx-serialization`), and `TextSanitizer` neutralizing URI schemes (`javascript:`, `file:`, malformed `plugin://`).

---

## 3. Staged, Reversible Migration Plan (v5 -> v6+ Without Data Loss)

**Core Rule:** Never break existing owner data inside Room v5 (`state_vault`, `companion_stores`, `Fieldbook`, `Life Atlas`, `time_blocks`, `learned_items`, `alarm_reminders`).

### Stage 0 — Pre-Migration Safety Net (Zero Behavior Change)
- Restore CI APK compilation + Room migration tests first (`PHASE_0_BASELINE.md`).
- Export a verified v5 `.scb` pre-migration checkpoint automatically before running v6 schema upgrades; keep raw `state_vault` row read-only as `legacy_state_vault_snapshot` until verified.

### Stage 1 — Theme & Core Decoupling
- Extract `ThemePack` / `FontPack` value classes out of `plugins/` into `:core:designsystem` (`25` external imports reduced cleanly) with zero schema changes.

### Stage 2 — Unified Normalized Schema Cutover (Room v5 -> v6)
1. **Reconcile `state_vault` + Normalized Tables:** Deterministic migration reads `state_vault.fullStateJson` + `companion_stores` (`KEY_JOURNAL_HUB`, `KEY_VIDEO_PROGRESS`, etc.) and populates canonical normalized tables for:
   - `Fieldbook` (`AppState.fieldbookGuides`, `fieldbookUseLogs`, `fieldbookPreferences`) -> `VaultItemEntity(kind = PLAYBOOK, ...)` + `VaultLogEntity` (preserving every `Today` pin and `TimeBlock` link!).
   - `Life Atlas` (`AppState.lifeAtlas*`) -> `VaultItemEntity(kind = LIFE_COMMITMENT, ...)` linked cleanly to `Plan -> Horizon`.
   - `VideoPlaybackProgress` (`companion_stores`) -> `VideoResourceEntity` & `VideoTimestampNoteEntity`.
   - `Journal` -> `JournalEntryEntity` (encrypted).
   - `Alarms` -> preserved intact (`Direct Boot` storage synchronized post-migration).
2. **Legacy Plugin Preservation (`OD-02`):** Export existing user v1/v2 custom plugins to a readable JSON archive in `Vault -> Notes` or Extension Migration Report before retiring `plugins/` code, so zero user creativity is silently vaporized.
3. **Quarantine Corrupt/Unreadable Vaults:** If any migration fails checksum/validation, **halt cutover**, preserve raw DB + snapshot untouched, and show Recovery UI allowing `.scb` restore or raw diagnostic export.
