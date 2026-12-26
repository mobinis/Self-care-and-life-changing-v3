# Cairn — Data Ownership, Persistence & Migration Register

> **CRITICAL RULE:** Room schema version and serialized `AppState.v` are **two completely different version numbers**. Never confuse them and never perform destructive schema changes without verified backups and `MigrationTestHelper` parity tests on authentic fixtures.

## 1. Current Storage Layers

| Layer | Current Implementation | Version | Notes / Risks |
|---|---|---|---|
| **Room Database** | `data/AppDatabase.kt` (`selfcare_hero_sanctuary.db`) | **schema v5** (13 tables; migrations `1→2..4→5` exist; `2.json..5.json` tracked) | No v6 migration in code yet. Protected invariant until approved cutover. |
| **Encrypted AppState Vault** | `state_vault.fullStateJson` (`Entities.kt:145-151`) | **AppState `v = 23`** (`Models.kt:1570-1571`) | Holds most domain records inside one encrypted JSON blob (`AndroidKeystoreJournalCipher`). |
| **Mirrored Room Tables** | `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `alarm_instances`, `alarm_events`, `ecosystem_feed` | v5 | Dual-written by `SanctuaryRepository.persistFullState()`; drift diagnostic exists in `VaultDriftDiagnostics.kt`. |
| **Companion Stores** | `companion_stores` (`storeKey`, `payloadJson`) | v5 | JSON blobs for journal hub, video progress, AI agent vault (`cairn_ai_agent_vault_json`), etc. |
| **DataStore Preferences** | `SettingsDataStore.kt` (`selfcare_hero_settings`) | — | Holds UI prefs + overlapping PIN/lock/darkMode/userName fields. |
| **Direct Boot Files** | `direct_boot_alarm_snapshot.json`, `direct_boot_alarm_events.json` | — | Minimal DE-storage alarm mirror. Backup-excluded. Never store journal/PII here. |
| **Local Plugin Stores** | `cairn_plugins_v1`, `cairn_plugins_v2` | — | Backup-excluded. Must inventory & export user data before retiring `plugins/`. |
| **Browser `localStorage` (retired Web Preview)** | `src/store/AppStore.tsx` — **deleted in Phase 2** | `cairn_unified_state_v28` (legacy `v27` + `*_corrupt_backup_*`) | **Plaintext, external to Git.** Source preview deleted per owner Prompt 2; owner must still export any real data from the original browser profile if needed (`OPEN-001`). Never recreate the preview to recover it. |

## 2. Corrupt/Locked Vault Safety Finding

In `SanctuaryRepository.kt:157-162`:
- `ensureInitialized()` throws on undecryptable non-null vault (good — prevents silent Room wipe).
- `SanctuaryViewModel.updateStateLocked()` blocks writes when `vaultLoadState is VaultLoadState.LockedOrCorrupt` (good).
- **Remaining gap:** `mapVaultLoadStateToAppState()` still returns `lastValidAppState ?: SeedDataFactory.createInitialState()` on `LockedOrCorrupt`/`Loading`, which could display seeded defaults to downstream UI consumers if they ignore `vaultLoadState`. Target: explicit fail-closed Recovery UI only (`F-06`, owner-gated).

## 3. Canonical Target Ownership (18 Record Families)

| # | Family | Current Duplicate Sources | Target Single Owner | Privacy Tier |
|---:|---|---|---|---|
| 1 | Tasks | `connectedTasks` vs unscheduled `timeBlocks` | `PlanTask` (`Plan`) | `PERSONAL` |
| 2 | Goals / Projects / Milestones | `connectedGoals`, `roadmapGoals`, `futureHorizonPlans` | `Goal` / `Project` / `Milestone` (`Plan`) | `PERSONAL` |
| 3 | Time blocks & timers | `timeBlocks`, `connectedTimeBlocks`, `time_blocks`, timer state | `TimeBlock` (`Plan`) | `PERSONAL` |
| 4 | Habits / routines / systems | `nodes`, stacks, systems, contracts, routines | `HabitSystem` + `HabitLog` (`Plan`) | `PERSONAL` |
| 5 | Learning paths / courses | courses, becoming, English, Personal Dev, `.clx` | `LearningPackage` / `LearningPath` / `LearningUnit` (`Learn`) | `GENERAL`/`PERSONAL` |
| 6 | Exercises / attempts | English attempts, PD assessments, recall attempts | `PracticeExercise` / `PracticeAttempt` (`Learn`) | `PERSONAL` |
| 7 | Recall / SM-2 | `learned_items` + 2 public SM-2 APIs (`SM2Algorithm`, `SpacedRepetitionEngine`) | `RecallItem` / `RecallAttempt` + 1 scheduler (`Learn`) | `PERSONAL` |
| 8 | Competence / evidence / XP | XP events, coins, ecosystem feed, mastery ledger | `Capability` / `CompetenceState` / `EvidenceArtifact` (`You`) | `PERSONAL` |
| 9 | Resources / video notes | `videoResources`, `bookResources`, `companion_stores` progress | `Resource` / `VideoBookmark` / `TimestampNote` (`Vault`/`Learn`) | `GENERAL`/`PERSONAL` |
| 10 | Notes / concepts / Fieldbook / MindMap | `fieldbook*`, `MindMap` nodes, quick notes | `VaultItem` / `Playbook` / `Concept` (`Vault`) | `PERSONAL` |
| 11 | Journal / reflection / reviews | `AppState.jr`, encrypted `journal_entries`, `journal_hub_json`, `weeklyReviews`, `urges` | `JournalEntry` + `Review` (`Vault`) | `PRIVATE_VAULT` |
| 12 | Contacts / People | `relationshipContacts`, `LifeRealm.PEOPLE_FAMILY` *(distinct from `RelationshipEngine`!)* | `Contact` / `ContactInteraction` (`Vault -> People`) | `PRIVATE_PEOPLE` |
| 13 | Life Ledger / Life Atlas | `lifeAtlasItems`, `lifeAtlasLogs` (12 realms / 120 blueprints) | `AssetRecord` / `LifeCommitment` / `LifeMetricLog` (`Vault`) | `PERSONAL` |
| 14 | Profile / identity / prefs | `AppState.identityCompass` + `userSettings` + `SettingsDataStore` | `UserProfile` (`You`); `DataStore` UI prefs only | `PERSONAL` |
| 15 | Venture / leads / offers / delivery | `AppState.moneyPillar` (real native code!) | `Venture` family (`Vault -> Venture`) | `SENSITIVE_FINANCE`/`PERSONAL` |
| 16 | Money / accounts / tx / budgets | `AppState.moneyPillar` (integer minor units, BDT + multi-currency) | `Finance*` family (`Vault -> Money`) | `SENSITIVE_FINANCE` |
| 17 | Content production | Partially inside `moneyPillar` (`MoneyContentStage`) | `ContentItem` (`Vault -> Venture/Content`) | `PERSONAL` |
| 18 | Reminders / alarms | `rm`, `multiDayAlarms`, `alarm_reminders`, `alarm_instances`, `alarm_events`, Direct Boot | `Reminder` / `AlarmInstance` / `AlarmEvent` + minimal DE mirror | `GENERAL` (no PII on lockscreen) |
| 19 | Global Capture Inbox | `AppState.captureInbox` (single owner; conversions write to `connectedTasks` / `connectedGoals` / `learnedItems`) | `CaptureRecord` (`Vault -> Inbox` via `CaptureInboxEngine`) | `PERSONAL` (not journal-encrypted; Journal remains separate `PRIVATE_VAULT`) |

## 4. Mandatory Migration Gate (Room v5 → v6 & Legacy Store Retirement)

Preview deletion was executed under Blueprint Prompt 2 on `2026-12-26`; unique playbook content (8 categories / 16 guides) is ported natively with `LifeSkillsPlaybookParityTest`. Before **any** Room `v5 → v6` cutover or legacy native store retirement:
1. Owner exports any real browser `localStorage` data (`v28`, `v27`, `*_corrupt_backup_*`) from the original browser profile if needed (`OPEN-001` remains an owner-side data-recovery note; preview source is already removed by owner instruction).
2. Native playbook/curriculum parity is already locked by `LifeSkillsPlaybookParityTest`; keep it passing.
3. Capture verified encrypted `.scb` native backup + anonymized Room v5 fixture (`P3-GATE-04`), and prove restore parity in a clean profile.
4. Run read-only `VaultDriftDiagnostics.inspectReadOnly()` and approve field-level conflict precedence (`TD-01`).
5. Preserve read-only legacy `state_vault` snapshot during migration window; verify counts, IDs, links, currency invariants, journal encryption, and alarms before deleting old stores.
6. Verify `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` continue excluding DB/prefs/DataStore/restore/DE/plugin/media paths from unencrypted Android Auto Backup.
