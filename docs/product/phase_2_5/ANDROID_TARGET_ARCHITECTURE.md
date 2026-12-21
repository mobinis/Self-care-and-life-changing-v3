# Cairn — Android Target Architecture

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-05` (Android First & Web Role), `OD-07` (Sideloaded APK), `OD-01`–`OD-11`  
**Date:** 2026-12-21  
**Baseline Verified Facts (`native/app/build.gradle.kts`, `libs.versions.toml`):** `io.github.mobinis.cairn`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Kotlin `2.0.21`, AGP `8.7.3`, Compose BOM `2024.12.01`, Navigation Compose `2.8.4`, Room `2.6.1` (schema v5), DataStore `1.1.1`, WorkManager `2.10.0`, Biometric `1.1.0`, `kotlinx-serialization-json` `1.7.3`.  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Android-First vs. React Web Companion Decision (`OD-05`)

### 1.1 Honest Audit of React Web (`src/`, `VERIFIED FACT`)
- `51` TS/TSX files (`30,565` LOC), Vite + React, `64/64` TS pure-engine tests passing (`PHASE_0_BASELINE.md`).
- Persists state in **plaintext `localStorage`** across **`5+` fragmented keys** (`cairn_unified_state_v28`, `v27`, `cairn_toolkit_matrix_v1`, `cairn_toolkit_decision_v1`, `SOUND_PREF_KEY`, `cairn_ai_hub_v3`, plus `_corrupt_backup_*`).
- Has divergent design tokens (`#f6f5f2` / `#e4572e` vs Native `#F7F4EC` / `#A5583E`) and **no** Room parity, **no** Keystore encryption, **no** Direct Boot alarms, and **no** mic/offline parity.

### 1.2 Web Options Evaluated & Recommendation (`ARCHITECTURAL PROPOSAL`)

| Option | Description | Consequences | Recommendation |
|---|---|---|---|
| **Option 1: Full Parity Dual-Platform App** | Keep building every new feature (`Plan`, `Vault`, `.clx`, `Extensions`, `Voice`) in both Kotlin & TypeScript | Doubles engineering/testing burden; preserves plaintext `localStorage` security gap; slows Android stabilization | **REJECT** |
| **Option 2: Immediate Deletion of `src/`** | Delete React web workspace completely in Phase 3 | Loses desktop `.clx`/Extension preview utility and `lifeSkillsPlaybook.ts` content before porting | **REJECT** |
| **Option 3: Freeze Web Product + Thin Desktop Authoring/Inspection Companion** | Stop feature development in `src/` immediately after porting remaining unique content (e.g., `lifeSkillsPlaybook.ts` -> `.clx`/Playbooks). Optionally keep Web strictly as a **stateless desktop `.clx` / `.cxext` Builder & JSON Validator** exporting bundles to Android | 100% of execution focus goes to Android reliability, security, and UX; zero false promise of cloud sync; clean optional desktop authoring later | **RECOMMENDED** |

*(Per Phase 2.5 rules, **zero** `src/` files are modified or deleted now.)*

---

## 2. Target Single-APK Modular Kotlin Architecture

Cairn stays a **single Android APK** (`io.github.mobinis.cairn`) for sideload simplicity (`OD-07`), refactored gradually from one giant `176,629` LOC monolith (`182` Kotlin files in flat packages) into **clear Gradle/package boundaries with strict acyclic dependencies**:

```text
:app                        (Application shell, Navigation 5-tab host, DI graph, Lock/Pin gate)
├── :core:model             (Pure Kotlin domain models, Result types, zero Android deps)
├── :core:designsystem      (Extracted Theme/Colors/Typography/ThemePacks — NO plugin imports!)
├── :core:security          (Android Keystore AES-GCM, Biometric/PIN gate, .scb archive crypto)
├── :core:data              (Room DB, DAOs, Migrations, DataStore, Single-Source Repositories)
├── :core:alarms            (Direct Boot AlarmReceiver, BootReceiver, Scheduler, HealthCheck)
├── :core:learning          (.clx parser/validator, single SM-2 engine, Competence stage engine)
├── :core:extensions        (Declarative Extension schema, PermissionBroker, AST interpreter)
├── :core:ai                (AI Gateway, BYOK Keystore adapter, WorkManager tasks, Consent gate)
├── :core:voice             (AudioRecord/MediaRecorder, DSP analyzer, Optional STT interface)
└── :feature:*              (:feature:today, :feature:plan, :feature:learn, :feature:vault, :feature:you)
```

**Why Gradle subprojects / strict package boundaries first:** Pure logic modules (`:core:learning`, `:core:extensions`, `:core:model`) become fast JVM unit-testable without Robolectric/Android SDK overhead, while `SanctuaryViewModel*` (`8+` split ViewModel files mutating shared monolith state) is decomposed into **one screen/feature ViewModel per feature** observing reactive Room/Repository `Flow`s.

---

## 3. Resolving the `state_vault` vs. Normalized Tables Split (`VERIFIED FACT` -> `ARCHITECTURAL PROPOSAL`)

### 3.1 Current Persistence Defect (`VERIFIED FACT`)
In `SanctuaryRepository.kt:160-280` & `Entities.kt:145-151`:
- Cairn writes the **entire serialized `AppState` JSON blob** into `state_vault.fullStateJson` **AND** mirrors 12 tables (`time_blocks`, `future_plans`, `learned_items`, `journal_entries`, etc.) **AND** stores 4 blobs in `companion_stores`.
- On `VaultLoadState.LockedOrCorrupt`, `appStateFlow` falls back to `lastValidAppState ?: SeedDataFactory.createInitialState()`—risking split-brain drift between `state_vault` and normalized tables and huge serialization overhead on every tiny tap.

### 3.2 Target Single-Truth Persistence Model
- **Normalized Encrypted/Structured Room Entities become the Single Source of Truth** per domain (`TimeBlockEntity`, `GoalEntity`, `ProjectEntity`, `LearningCourseEntity`, `RecallItemEntity`, `VaultItemEntity`, `JournalEntryEntity` [field-encrypted], `VoiceRecordingEntity`, `ExtensionStateEntity`, `AlarmReminderEntity`, `PracticeEvidenceEntity`).
- **`state_vault.fullStateJson` becomes strictly a Legacy Migration Input (v5 -> v6)**—retained read-only in backup/quarantine until v6 migration is 100% verified, then retired.
- **No silent Seed fallback on Corrupt Vault:** If Keystore/DB unlock fails, launch directly into a dedicated **Locked / Corrupt Recovery Screen** (showing `.scb` restore & diagnostic export—never silently overwriting user data with `SeedDataFactory`!).

---

## 4. Background Work, Alarms, Performance & Accessibility

1. **Direct Boot & Exact Alarms (`OD-07`):** Preserve `direct_boot_alarm_*.json` encrypted/minimal schedule mirror in Credential/Device-Protected storage boundary appropriately without leaking private journal text onto lock screens; honor `USE_EXACT_ALARM` (sideload/clock) and graceful `SCHEDULE_EXACT_ALARM` fallback banner if revoked.
2. **WorkManager (`2.10.0`):** Handles long-running AI `.clx`/Extension generation, scheduled backup integrity checks, delayed SM-2 / notification rollups, and voice retention auto-pruning.
3. **Compose Performance & Accessibility (`AGENTS.md` / Compose Stability):**
   - Flat `LazyColumn` scroll per tab (avoid nested vertically scrollable lists).
   - Strict `48dp` minimum touch targets (`Plan` time blocks, `Today` toggles, `Learn` recall actions).
   - `2.0×` font scaling & TalkBack semantic descriptions tested without clipped buttons.
   - Edge-to-edge `targetSdk = 36` safe `imePadding()` / `navigationBarsPadding()` without double insets.
4. **Sideload APK Build Discipline (`OD-07`):** Enforce deterministic release keystore presence (fail loudly in release builds instead of falling back to `debug-only.keystore`), keep `isMinifyEnabled = true` + verified R8 keep rules for `@Serializable` `.clx`/`.cxext` models, and zero `WebView` dependencies.
