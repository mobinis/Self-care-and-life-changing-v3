# Cairn — Permanent Product Roadmap & Phase Progression

**Governance Rule:** Never skip a phase or begin implementation without clearing entry criteria and obtaining explicit owner authorization at the prior phase gate.

---

## 1. Macro Phase Progression (`Phase 0` -> `Phase 3`)

| Phase | Objective | Entry Criteria | Exit Criteria / Gate | Status | Key Deliverables |
|---|---|---|---|---|---|
| **Phase 0: Real Baseline** | Establish empirical truth of code, builds, CI, tests, and doc accuracy with zero product edits. | Repo snapshot available. | 4 audit docs verified against live files. | **`VERIFIED`** *(Complete)* | `docs/quality/PHASE_0_BASELINE.md`, `VERIFICATION_EVIDENCE.md`, `UNVERIFIED_FEATURES.md`, `TEST_TRUST_AUDIT.md` |
| **Phase 1: Product Strategy** | Define product identity, outcomes, principles, and register blocking decisions (`OD-01`–`OD-11`). | Phase 0 baseline reviewed. | Owner explicitly answers `OD-01`–`OD-11`. | **`APPROVED`** *(Complete)* | `docs/product/PHASE_1_*.md`, `PHASE_1_OPEN_DECISIONS.md` |
| **Phase 2: Provisional Architecture** | Explore IA, journeys, and data model without deciding `OD-*` silently. | Phase 1 deliverables complete. | Design package ready for decision reconciliation. | **`IMPLEMENTED`** *(Doc Phase Complete)* | `docs/product/PHASE_2_ARCHITECTURE.md` (+ 9 specs) |
| **Phase 2.5: Decision Reconciliation & Readiness** | Reconcile `OD-01`–`OD-11`, challenge assumptions against source reality (`Fieldbook`/`LifeAtlas`/`plugins`/AI/`Voice`), establish permanent governance (`docs/governance/`), and define Phase 3 entry gates. | `OD-01`–`OD-11` approved by owner. | All 14 Phase 2.5 specs + 6 governance docs written, linked, and verified intact with zero unauthorized code edits. | **`UNDER REVIEW`** *(Docs Authored — Current Phase)* | `docs/product/phase_2_5/*.md` (14 files) + `docs/governance/*.md` (6 files) |
| **Phase 3: Controlled Implementation** | Execute Stages 0–5 sequentially on Native Android (`io.github.mobinis.cairn`). | **All 5 Gate Criteria below cleared + explicit Owner Stage Authorization.** | Each stage verified on JDK 17 + API 35/34/26 emulator + process-death checks. | **`BLOCKED / NOT AUTHORIZED`** | Stage 0–5 builds & verified releases |

---

## 2. Mandatory Phase 3 Entry Gates (`P3-GATE-01`–`P3-GATE-05`, `CONDITIONALLY READY` Verdict)

Phase 2.5 concluded **`CONDITIONALLY READY`** (`IMPLEMENTATION_ROADMAP_AND_PHASE_3_READINESS.md`). Application feature & architecture rewrites (`Stages 1–5`) **must NOT start** until these 5 gates pass:

| Gate ID | Gate Name | Exact Evidence Requirement | Owner Approval Requirement | Current Status |
|---|---|---|---|---|
| **`P3-GATE-01`** | **Explicit Owner Stage Authorization** | Owner explicitly authorizes Stage 0 (completed 2026-12-21) vs. separate authorization for Stages 1–5 | **REQUIRED (Owner Sign-Off)** | **`PASS (Stage 0 Only)` / `PENDING (Stages 1–5 NOT Authorized)`** |
| **`P3-GATE-02`** | **Toolchain, Compilation & Emulator CI Green** | Green CI logs + JUnit XML for `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:compileDebugAndroidTestKotlin`, and API 35 emulator run | Stage 0 authorization first | **`FAIL / BLOCKED`** *(Runs `#13`/`#18` failed; fixes on disk uncompiled; local JDK/SDK absent)* |
| **`P3-GATE-03`** | **Canonical Sideload Release Keystore Secured (`TD-02`, `OD-07`)** | Owner confirms deterministic `RELEASE_KEYSTORE_*` continuity & release build fails cleanly if unset | **REQUIRED (Owner Sign-Off)** | **`FAIL / PARTIALLY VERIFIED`** *(Fail-closed Gradle/CI gate implemented locally; owner `RELEASE_KEYSTORE_*` secrets & live CI verification pending)* |
| **`P3-GATE-04`** | **Golden Room v5 Backup Fixture Captured (`TD-01`)** | Verified `.scb` backup + anonymized Room v5 DB fixture ready for `MigrationTestHelper` | Owner provides/approves fixture | **`FAIL / PENDING`** *(Synthetic 13-table `v2->v5` check added in `RoomMigrationContractTest`; authentic owner `.scb`/DB snapshot still pending)* |
| **`P3-GATE-05`** | **Theme Decoupling Plan Ready (`Stage 1` Pre-Step)** | Verified import-cut plan severing `Theme.kt`/`ThemePresets.kt` from `plugins/` (`25` external `plugins.*` callers) before deleting `plugins/` | Stage 1 sign-off | **`DOCUMENTED ONLY` (`Execution NOT Verified`)** |

### 2.1 How `CONDITIONALLY READY` Reconciles With `Stage 0`
- **What CAN happen next (once Owner approves `P3-GATE-01` for Stage 0 ONLY):** Stage 0 executes strictly non-architectural stabilization: syncing/committing workspace state to Git, verifying the already-written Run `#13`/`#18` compile patches (`N-BUG-19`..`N-BUG-21`, `N-BUG-23`, `N-BUG-24`) in CI (`P3-GATE-02`), locking canonical keystore config (`P3-GATE-03` / `TD-02`), capturing a golden Room v5 `.scb` fixture (`P3-GATE-04`), and formally freezing `src/` Web feature expansion (`OD-05`). **No UI redesign, `.clx`, Extension runtime, AI rewrite, Voice code, or Room v5->v6 schema change happens in Stage 0.**
- **What waits for Stages 1–5:** All application architecture changes wait until Stage 0 satisfies `P3-GATE-01`..`P3-GATE-04` and the owner grants Stage-by-Stage authorization.

---

## 3. Phase 3 Controlled Implementation Stages (Future — `NOT AUTHORIZED` Yet)

| Stage | Objectives | Dependencies | Exit Criteria | Status |
|---|---|---|---|---|
| **Stage 0: CI, Toolchain & Web Freeze** | Execute local readiness verification (`STAGE_0_READINESS_REPORT.md`); recover unit-test compile errors & fail-closed release signing (`ANDROID_QUALITY_RECOVERY_REPORT.md`, `N-BUG-25`); sync Git repo; verify green Android compilation & emulator CI (`N-BUG-11`, `N-BUG-12`, `N-BUG-19`..`N-BUG-21`, `N-BUG-23`, `N-BUG-24`); enforce release signing rule (`TD-02`); capture `.scb` fixture; freeze `src/` Web expansion (`OD-05`). | Real Git repo + JDK 17 + Android SDK 36 CI + Owner Sign-off (`P3-GATE-01`) | Clears `P3-GATE-02`, `P3-GATE-03`, `P3-GATE-04` cleanly (`0` source-scanning tests counted as behavioral passes). | **`VERIFIED WITH BLOCKERS`** *(Local QA + `TD-02` gate code + synthetic v2->v5 test + Docs on disk; `10/10` Gradle `BLOCKED`, `B-S0-01`..`B-S0-04` Open)* |
| **Stage 1: Decoupling & v5->v6 Data Foundation** | Extract `:core:designsystem` (`Theme.kt` out of `plugins/`); unify `Sm2SpacedRepetitionEngine`; build `.scb` auto-checkpoint & **Room v5 -> v6** migration merging `Fieldbook`+`Life Atlas` & retiring `state_vault` dual-write (`TD-01`). | `P3-GATE-01`–`05` cleared; `TD-01` spike verified | `MigrationTestHelper` passes on real `5.json` fixture; `0` `Theme` -> `plugins/` imports; existing data 100% preserved. | **`PROPOSED`** |
| **Stage 2: Core 5-Tab App & Vertical Slice** | Ship `Today / Plan / Learn / Vault / You` shell, Competence Engine (`OD-08`), redesigned `Plan` (`OD-09`), merged `Vault` (`OD-10`), `.clx` + Video learning (`OD-04`, `OD-06`, `TD-03`), and end-to-end Vertical Slice (*Assertive Boundaries* `.clx` -> Video Note -> Vault Playbook -> Scheduled TimeBlock -> Competence -> `.scb`/Process Death). | Stage 1 green | API 35/34/26 emulator verification, real `am kill` process-death survival, `2.0×` font scale & TalkBack check. | **`PROPOSED`** |
| **Stage 3: Declarative Extension Platform & Studio (`OD-02`)** | Ship pure-Kotlin Declarative Schema + Bounded AST interpreter (`TD-04`) + Guided Template Studio; export legacy user v1/v2 plugins; retire old `28,600`/`30,330` LOC `plugins/` & plugin UI/VM stack. | Stage 2 green | `0` legacy `plugins/` files remain; 3 composable multi-extension workflows & sandbox/quota tests pass on device. | **`PROPOSED`** |
| **Stage 4: AI Gateway Replacement (`OD-03`)** | Retire `14,274` LOC (20 files) legacy AI/Harness/Swarm/MCP/`WholeAppControlRegistry`/`OpenRouterOAuthHelper` (`TD-06`); ship scoped BYOK/local AI Gateway, Journal isolation, structured JSON outputs, Proposal Diff UI, Offline Prompt Packager. | Stage 2 green | Threat-model tests (`T1`–`T6`) pass; zero legacy MCP/Swarm code remains. | **`PROPOSED`** |
| **Stage 5: Optional Voice Practice (`OD-11`) & Personal Packs** | Ship on-demand local M4A/PCM voice recorder (`backup_rules.xml` excluded), Tier 1 DSP metrics, optional consent-gated STT/AI (`TD-05`), Tier 3 A/B self-rubrics, plus curated `.clx` starter packs (Wellbeing, Psychology/Manipulation Defense, Communication/English). | Stage 2/4 green; real-device `TD-05` DSP spike | Permission denial, audio focus interruption, physical file deletion, and API 34–36 mic lifecycle verified on hardware/emulator. | **`PROPOSED`** |
