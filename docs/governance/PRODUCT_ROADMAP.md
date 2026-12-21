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

## 2. Mandatory Phase 3 Entry Criteria (`CONDITIONALLY READY` Gate)

Phase 3 implementation **must NOT start** until:
1. **Owner Authorization:** Owner reviews Phase 2.5 specs and explicitly authorizes Stage 0 (and subsequent stages).
2. **Stage 0 Build/CI Restoration (`TD` Pre-Condition):** Resolve Run `#13` `:app:compileDebugAndroidTestKotlin` errors (`N-BUG-19`..`N-BUG-21`) in a real Git + JDK 17 + Android SDK 36 CI environment and confirm green `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and emulator execution.
3. **Canonical Sideload Keystore Secured (`OD-07`, `TD-02`):** Owner locks one release keystore (`RELEASE_KEYSTORE_*`) so sideloaded Phase 3 builds never fail with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
4. **Golden Room v5 Backup Fixture Captured (`TD-01`):** Export verified `.scb` backup + anonymized v5 DB fixture for `MigrationTestHelper`.
5. **Theme Decoupling Plan Approved:** Extract `ThemePack`/`FontPack` out of `plugins/` (`25` external imports) before touching `plugins/`.

---

## 3. Phase 3 Controlled Implementation Stages (Future — `NOT AUTHORIZED` Yet)

| Stage | Objectives | Dependencies | Exit Criteria | Status |
|---|---|---|---|---|
| **Stage 0: CI, Toolchain & Web Freeze** | Restore green Android compilation & emulator CI (`N-BUG-11`, `N-BUG-12`, `N-BUG-19`..`N-BUG-21`); enforce release signing rule (`TD-02`); freeze `src/` Web expansion (`OD-05`). | Real Git repo + JDK 17 + Android SDK 36 CI + Owner Sign-off | Green CI APK + unit + lint + API 35 emulator pass; `0` source-scanning test metrics counted as behavior checks. | **`BLOCKED`** *(Awaiting Authorization & Toolchain)* |
| **Stage 1: Decoupling & v5->v6 Data Foundation** | Extract `:core:designsystem` (`Theme.kt` out of `plugins/`); unify `Sm2SpacedRepetitionEngine`; build `.scb` auto-checkpoint & **Room v5 -> v6** migration merging `Fieldbook`+`Life Atlas` & retiring `state_vault` dual-write (`TD-01`). | Stage 0 green; `TD-01` spike verified | `MigrationTestHelper` passes on real `5.json` fixture; `0` `Theme` -> `plugins/` imports; existing data 100% preserved. | **`PROPOSED`** |
| **Stage 2: Core 5-Tab App & Vertical Slice** | Ship `Today / Plan / Learn / Vault / You` shell, Competence Engine (`OD-08`), redesigned `Plan` (`OD-09`), merged `Vault` (`OD-10`), `.clx` + Video learning (`OD-04`, `OD-06`), and end-to-end Vertical Slice (*Assertive Boundaries* `.clx` -> Video Note -> Vault Playbook -> Scheduled TimeBlock -> Competence -> `.scb`/Process Death). | Stage 1 green | API 35/34/26 emulator verification, real `am kill` process-death survival, `2.0×` font scale & TalkBack check. | **`PROPOSED`** |
| **Stage 3: Declarative Extension Platform & Studio (`OD-02`)** | Ship pure-Kotlin Declarative Schema + Bounded AST interpreter + Guided Template Studio; export legacy user v1/v2 plugins; delete old `28.6k` LOC `plugins/` & `PluginVisualEditorScreen`. | Stage 2 green | `0` legacy `plugins/` files remain; 3 composable multi-extension workflows & sandbox/quota tests pass on device. | **`PROPOSED`** |
| **Stage 4: AI Gateway Replacement (`OD-03`)** | Retire `11.4k` LOC Harness/Swarm/MCP/`WholeAppControlRegistry`/`OpenRouterOAuthHelper`; ship scoped BYOK/local AI Gateway, Journal isolation, structured JSON outputs, Proposal Diff UI, Offline Prompt Packager. | Stage 2 green (`Stage 3` Studio co-author optional) | Threat-model tests (`T1`–`T6`) pass; zero legacy MCP/Swarm code remains. | **`PROPOSED`** |
| **Stage 5: Optional Voice Practice (`OD-11`) & Personal Packs** | Ship on-demand local M4A/PCM voice recorder (`backup_rules.xml` excluded), Tier 1 DSP metrics, optional consent-gated STT/AI (`TD-05`), Tier 3 A/B self-rubrics, plus curated `.clx` starter packs (Wellbeing, Psychology/Manipulation Defense, Communication/English). | Stage 2/4 green; real-device DSP spike | Permission denial, audio focus interruption, physical file deletion, and API 34–36 mic lifecycle verified on hardware/emulator. | **`PROPOSED`** |
