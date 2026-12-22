# Cairn — Data Migration & Privacy Reconciliation

**Status:** `PROPOSED` (Current baseline = `OBSERVED` Room `v5` + `AppState.v = 23`; **zero** Room v6 edits authorized or performed in this reconciliation pass)  
**Protected Invariants Preserved Untouched:** `AppDatabase` version `5` (`5.json`), `AndroidKeystoreJournalCipher`, `PinSecurityAndBackupEngine`, `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, Direct Boot alarm files.

---

## 1. Current Persistence Lineage (`OBSERVED` on Disk `2026-12-22`)

Cairn currently stores data across **four** overlapping layers (with explicit version separation):

| Layer | File / Store | Version / Scope | Encryption & Backup Posture |
|---|---|---|---|
| **1. `state_vault` Singleton Blob** | `AppDatabase.kt` table `state_vault` (`singletonKey = "primary"`) | **`AppState.v = 23`** (`117` fields; `schemaVersion = migrated.v`) | AES-GCM encrypted via `AndroidKeystoreJournalCipher` (`enc_v1:`); excluded from Android Auto Backup (`allowBackup="false"`). |
| **2. `9` Mirrored + `3` Operational Room Tables** | `AppDatabase.kt` (`13` tables total, **Room `v5`**, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) | Mirrored & atomically replaced in `persistFullState`: `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `ecosystem_feed`. Operational (not cleared on save): `alarm_instances`, `alarm_events`, `companion_stores`. | `journal_entries` field-encrypted w/ 1024-entry LRU cache; others store JSON/columns inside private app DB (`allowBackup="false"`). |
| **3. `companion_stores` (`5` Live Keys)** | `SanctuaryRepository.kt`, `PinSecurityAndBackupEngine.kt` (`CompanionStorageContract`) | `4` declared keys (`journal_hub_json`, `video_progress_json`, `cloud_ai_hub_json`, `manual_ai_handoff_json`) **PLUS `1` unlisted key**: `"cairn_ai_agent_vault_json"` | Encrypted via `AndroidKeystoreJournalCipher`; malformed-JSON decrypt-block guard added in `N-BUG-42` (CI pending). |
| **4. `SettingsDataStore` + Direct Boot Mirror** | `SettingsDataStore.kt` (`selfcare_hero_settings`), `direct_boot_alarm_*.json` | Fast-boot theme, MVD/low-energy, coins, streaks, PIN/lock flags/hash/rate-limit, alarm defaults, quiet hours, user name/avatar | Excluded from Auto Backup via `backup_rules.xml` & `data_extraction_rules.xml`; Direct Boot JSON stores **minimal non-PII schedule only**. |
| *(Separate Web `src/`)* | Browser `localStorage` | `9` `cairn_*` keys (`cairn_unified_state_v27/v28`, etc.) | **Plaintext** — never treated as authoritative Android data (`OD-05`). |

**Unmirrored `AppState` Fields Living ONLY Inside `state_vault.fullStateJson` (`OBSERVED`):**
`lifeAtlasItems`, `lifeAtlasLogs`, `fieldbookGuides`, `fieldbookCollections`, `fieldbookUseLogs`, `fieldbookPreferences`, `becomingPathways`, `becomingLogs`, `becomingPreferences`, `courses`, `courseSessions`, `relationshipContacts`, `identityCompass`, `connectedDomains`, `connectedGoals`, `connectedTasks`, `connectedTimeBlocks`, `systems`, `videoResources`, `bookResources`, `englishPracticeStudio`, `learningEcosystem`.

**Observed Persistence Defects / Hazards:**
1. **`SanctuaryRepository.kt:157-162`:** `mapVaultLoadStateToAppState` still falls back to `SeedDataFactory.createInitialState()` on `VaultLoadState.LockedOrCorrupt` if `lastValidAppState == null` (while `SanctuaryViewModel.kt:1040` observes `LockedOrCorrupt`). Must transition to fail-closed Recovery UI (`IA-09`).
2. **Unlisted 5th `companion_stores` Key (`"cairn_ai_agent_vault_json"`):** Missing from `CompanionStorageContract.ALL_COMPANION_KEYS` (`IA-10`).
3. **3-Way Journal Duplication:** `state_vault.jr`, `journal_entries`, and `companion_stores["journal_hub_json"]`.
4. **Factory-Reset & Malformed-Store Guards (`N-BUG-42`, `N-BUG-43`):** Fixed locally on disk; still **`CI_PENDING`** on JDK 17 Gradle & emulator!

---

## 2. Privacy Classification, Search & AI Exclusion Matrix

| Data Category | At-Rest Encryption | Android Auto Backup | `.scb` Export Default | Global Search | Automatic AI Context | `.cxext` Extensions |
|---|---|---|---|---|---|---|
| **Private Journal (`JournalEntry`)** | Android Keystore AES-GCM | **Excluded** | Included **encrypted** (checkbox ON) | **Hard-Excluded** while locked | **Hard-Denied** (explicit single-entry preview only) | **Never-Grant** |
| **Voice Recordings (future `OD-11`)** | AES-GCM `.m4a` (`TD-05`) | **Excluded** (`voice_recordings/`) | **Opt-in checkbox OFF** (size) | **Hard-Excluded** while locked | **Hard-Denied** (separate STT/AI consent) | **Never-Grant** |
| **Self-Profile (`identityCompass`)** | Inside encrypted vault | **Excluded** | Included encrypted | Excluded while locked | Explicit opt-in per prompt | **Never-Grant** |
| **Finance Ledger (`Vault -> Money`)** | Inside encrypted DB/vault | **Excluded** | Included encrypted (checkbox ON) | **Totals masked** while locked | Denied by default (explicit preview only) | **Never-Grant** raw ledger |
| **Personal Contacts (`Vault -> People`)** | Inside encrypted DB/vault | **Excluded** | Included encrypted | Isolated section; masked while locked | Denied by default | **Never-Grant** private notes |
| **Venture / Content / Offers / Portfolio** | Inside encrypted DB/vault | **Excluded** | Included encrypted | Visible when unlocked | Explicit user selection only | Scoped tag read if granted |
| **API Keys / OAuth Tokens** | Android Keystore AES-GCM | **Excluded** | **Opt-in checkbox OFF** | **Never indexed** | Never injected in prompt | **Never-Grant** |
| **Courses (`.clx`), Playbooks, Tasks, Blocks** | Private app storage | **Excluded** | Included encrypted | Visible when unlocked | Explicit user selection only | Scoped capability grant |

*Logging invariant:* Never emit decrypted Journal text, Voice transcripts, Finance amounts, Contact details, API keys, or PIN hashes into `Logcat`, `CrashLog`, `alarm_events`, or `SelfTest` diagnostics (`P3-BATCH-01`, `P3-DATA-01`).

---

## 3. Non-Destructive Room `v5 -> v6` Migration & Rollback Plan (`TD-01` — Future Gate `G2`)

**Pre-Condition:** Owner supplies anonymized authentic **golden Room v5 `.scb`/DB fixture** (`P3-GATE-04`) AND authorizes `G2` (`P3-ARCH-01`).

1. **Step 1 — Read-Only Drift Report First:** Run existing `VaultDriftDiagnostics.inspectReadOnly()` (`P3-DATA-01`) to quantify mismatches between `state_vault.fullStateJson` and mirrored tables before writing migration code.
2. **Step 2 — Mandatory Pre-Migration Checkpoint:** Auto-export a SHA-256-verified `.scb` backup snapshot to `filesDir/restore_points/` **before** touching schema `v6`. Keep raw `state_vault` row untouched inside read-only `legacy_state_vault_snapshot` table.
3. **Step 3 — Deterministic Field-Level Merge (`TD-01` Option B):**
   - Decode `legacy_state_vault_snapshot` (`AppState.v = 23`), all `9` mirrored tables, and all `5` `companion_stores` rows.
   - Prefer newer `updatedAt` timestamp and non-empty collections; never drop unmirrored collections (`lifeAtlas*`, `fieldbook*`, `becomingPathways`, `courses`, `englishPracticeStudio`, `learningEcosystem`, `relationshipContacts`, `identityCompass`).
   - Reconcile `Journal` chronologically by `id`; preserve `Today` pinned cues and `alarm_reminders` IDs (`mda:*`, `rm:*`) + Direct Boot mirror intact.
   - Export any user-created legacy v1/v2 custom plugins into a readable JSON archive in `Vault -> Notes` before retiring `plugins/` (`G6`).
4. **Step 4 — Additive Only for New V4 Workspaces (`G4`/`G5`/`G8`):**
   - `.clx` packages (`G4`), `Money` & `Venture` tables (`G5`), and `Voice` recordings metadata (`G8`) ship as **additive** tables/migrations with `exportSchema = true` and `MigrationTestHelper` tests — zero destructive fallback (`fallbackToDestructiveMigration` banned!).
5. **Step 5 — Fail-Closed Quarantine & Rollback:**
   - If decryption, JSON decode, checksum, or row-count parity fails: **halt cutover**, keep `v5` DB + `.scb` snapshot untouched, route directly to dedicated **Vault Recovery Screen** (never `SeedDataFactory`!).
   - Keep `legacy_state_vault_snapshot` intact for at least one full verified release cycle before proposing retirement (requires separate owner approval).

---

## 4. Import / Export Security Boundaries (`.scb`, `.clx`, `.cxext`)

- Canonical ZIP-slip path verification, bounded entry count (`maxEntries = 500`), total uncompressed cap (`maxTotalBytes = 100 MB`), decompression-ratio bomb guard.
- Strict `kotlinx.serialization` schema checks + `TextSanitizer` stripping unsafe URI schemes (`javascript:`, `file:`, malformed `plugin://`).
- Re-importing `.clx` or `.scb` shows a **dry-run diff preview** before committing; `.scb` uses strong KDF + AES-GCM + checksum verification (`VaultImportSafeguardTest.kt`).
