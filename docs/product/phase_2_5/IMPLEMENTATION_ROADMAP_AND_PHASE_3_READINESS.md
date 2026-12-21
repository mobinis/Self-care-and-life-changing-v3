# Cairn — Implementation Roadmap, Vertical Slice, Architecture Challenge & Phase 3 Readiness

**Phase:** 2.5 — Final Architecture Challenge & Phase 3 Readiness Gate  
**Date:** 2026-12-21  
**Mode:** Planning & Readiness Evaluation Only (**Phase 3 Implementation NOT Authorized**)  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Realistic Solo-Developer + AI-Assisted Staged Roadmap

Attempting a big-bang rewrite of `176,629` LOC guarantees broken builds and data loss. Execution must proceed in **strict gated stages**:

| Stage | Scope & Deliverable | Hard Exit Gate |
|---|---|---|
| **Stage 0: Baseline CI & Build Repair** | Fix failing `:app:compileDebugAndroidTestKotlin` (Run `#13`), enforce release keystore guardrails (`OD-07`), freeze `src/` Web app feature expansion (`OD-05`). | Green `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and emulator instrumentation pass in CI. |
| **Stage 1: Decoupling & Data Integrity Foundation** | Extract `:core:designsystem` (`Theme.kt` out of `plugins/`), unify `Sm2SpacedRepetitionEngine` to 1 API, build `.scb` pre-migration snapshot & **Room v5 -> v6** `MigrationTestHelper` suite merging `Fieldbook`+`Life Atlas` & cutting over `state_vault` dual-write. | `100%` v5->v6 migration fidelity verified on real fixture; `plugins/` has `0` inbound imports from `Theme`. |
| **Stage 2: Core 5-Tab App & Vertical Slice** | Ship clean 5-tab shell (`Today / Plan / Learn / Vault / You`), redesigned Competence engine (`OD-08`), rebuilt `Plan` (`OD-09`), merged `Vault` (`OD-10`), and **Universal Learning (`.clx`) + Video (`OD-04`, `OD-06`)** with **1 Complete Real End-to-End Vertical Slice**. | Vertical slice verified on API 35 emulator + process death + `2.0×` font scale. |
| **Stage 3: Clean Extension Platform & Studio (`OD-02`)** | Ship pure-Kotlin Declarative Extension Interpreter + Guided Template Studio + migrate/export legacy user v1/v2 plugins + retire old `28.6k` LOC `plugins/` & `PluginVisualEditorScreen`. | Legacy plugin package removed; 3 composable extension workflows pass sandbox/quota tests. |
| **Stage 4: AI Platform Replacement (`OD-03`)** | Retire `11.4k` LOC `McpProtocolKernel`/`MultiAgentSwarmEngine`/`WholeAppControlRegistry`/`OpenRouterOAuthHelper`; ship clean AI Gateway + Proposal Diff UI + Journal isolation + Offline Prompt Packager. | Zero legacy harness/MCP code left; threat-model tests (`T1`–`T6`) pass. |
| **Stage 5: Optional Voice Practice (`OD-11`) & Personal Content Packs** | Ship local `AudioRecord`/`MediaRecorder` + DSP signal analyzer + optional consent-gated STT/AI review + starter `.clx` packs (Wellbeing, Psychology/Manipulation Defense, Communication/English). | Mic permission denial/interruption/deletion verified on real device/emulator. |

---

## 2. Recommended First End-to-End Vertical Slice (Stage 2 Proof)

Instead of building a toy habit checkbox, the first vertical slice proves **the entire Cairn thesis in one connected flow**:
- **Scenario:** *Personal Communication & Manipulation Defense + Daily Execution*
  1. User imports a portable `.clx` mini-course (`Assertive Boundaries under False Urgency`) containing 1 offline concept guide + 1 curated external video link (`OD-04`, `OD-06`).
  2. Watches video / reads offline summary -> adds a clickable `04:15` timestamp note -> 1-tap promotes insight into a **Merged Vault `Playbook`** (`OD-10`) and pins a 1-line cue to **`Today`**.
  3. Schedules a 25-minute **Practice `TimeBlock`** (`OD-09`) on `Plan -> Day` with `MODERATE` energy -> completes drill -> logs structured reflection & real-world transfer note -> updates **Competence Stage** (`OD-08`) cleanly without XP farming.
  4. Kills app process, exports `.scb` backup, restores -> entire chain survives intact (`OD-07`).

**Explicit Non-Goals for This Vertical Slice:** No AI Gateway calls yet, no custom Extension Studio editor yet, no live Voice DSP/STT yet (timed silent drill proves the practice loop first).

---

## 3. Section 18 — Mandatory Architecture Challenge Review

Acting as an adversarial review board trying to **disprove** our own Phase 2.5 design:

| # | Strongest Adversarial Objection Against Our Design | Honest Evaluation & Mitigation (No Weaknesses Hidden) |
|---|---|---|
| **1** | **"Isn't merging `Today + Plan + Learn + Vault + You` + `.clx` + Extensions + AI + Voice still too huge for one solo owner + AI—risking the exact bloat you're tearing down?"** | **Legitimate risk (`HIGH`).** If built simultaneously, yes—it recreates a 176k LOC sprawl. *Mitigation:* Strict staged roadmap (Stages 0–5), strict deletion of `~40k` LOC legacy AI/Plugin/Dial bloat *before* adding Stage 3–5 features, and making Stage 2 ship a complete, usable daily product **without** waiting for Extensions, AI, or Voice. |
| **2** | **"Does a 5-tab bar (`Today / Plan / Learn / Vault / You`) crowd small phones or hide what matters?"** | **Plausible UI risk.** At `2.0×` font scale or 320dp width, 5 text labels can wrap. *Mitigation:* Keep strict 1-word short labels (`Today`, `Plan`, `Learn`, `Vault`, `You`) with concise Material 3 icon+label sizing (`maxLines = 1`, tooltip fallback), and verify visually at `2.0×` font scale in Stage 2. |
| **3** | **"Will a pure Declarative JSON + AST Extension Platform (`OD-02`) feel too weak when the owner wants custom interactive tools?"** | **Real trade-off.** Without JS/Kotlin execution, extensions cannot render arbitrary custom shaders, WebSockets, or raw audio processing. *Honest response:* `95%` of personal-development trackers, checklists, timers, drills, calculators, and scorecards need only forms, timers, lists, sparks, and expressions—and gaining Play-safety, zero crashes, and easy AI authoring outweighs arbitrary code. If complex logic is ever proven necessary later, a sandboxed QuickJS engine can be prototyped cleanly behind the same capability broker (`TD-04`). |
| **4** | **"Can Room v5 -> v6 migration cleanly rescue `state_vault` + `companion_stores` + `Fieldbook` (`8.8k` LOC) + `Life Atlas` (`3.6k` LOC) without corrupting owner data?"** | **Highest technical risk in the codebase.** Because `SanctuaryRepository.kt` currently duplicates data across `state_vault.fullStateJson` and 12 tables, differences could exist on an owner's live device! *Mitigation:* Must build deterministic conflict-resolution rules (preferring newer timestamp / non-empty records), auto-export `.scb` before cutover, keep `legacy_state_vault_snapshot` read-only, and prototype migration on real anonymized v5 DB dumps before shipping (`TD-01`). |
| **5** | **"Won't Android `SpeechRecognizer` fail offline or differ wildly across Samsung/Pixel/Xiaomi OEMs (`OD-11`)?"** | **Guaranteed failure if treated as core.** `SpeechRecognizer` availability and offline language packs vary unpredictably across Android devices. *Honest response:* That is **why** Tier 1 (pure local DSP: duration, pause ratio, loudness floor) + Tier 3 (playback + self-rubric) are the dependable core, while `SpeechRecognizer` & Cloud STT remain explicitly labeled optional Tier 2 enhancements (`TD-05`). |
| **6** | **"Is freezing the React Web app (`OD-05`) wasteful when `src/` already has `30.5k` LOC and passing TS tests?"** | **Sunk-cost trap avoided.** `src/` uses plaintext `localStorage` across 5+ keys, has zero alarms/mic/Keystore parity, and maintaining two UI codebases slowed every change. Freezing product expansion while keeping `src/` solely as an optional desktop `.clx`/Extension authoring tool later yields far higher quality on Android. |
| **7** | **"Are we sure `.clx` covers programming & photography without feeling awkward compared to dedicated IDE/photo apps?"** | **Scope boundary needed.** Cairn's `.clx` should **not** pretend to compile Rust or edit RAW photos! For programming/photography, Cairn orchestrates *concepts, curated/personal videos, timestamped takeaways, structured practice briefs, recall, rubrics, and real-world transfer* while external IDEs/cameras do the execution. |

---

## 4. Section 19 — Final Decision & Phase 3 Readiness Report

### A. Summary of the 11 Approved Owner Decisions
All 11 decisions (`OD-01` through `OD-11`) are reconciled into concrete architectural contracts across `docs/product/phase_2_5/`—requiring zero re-litigation of product direction (`Personal-first public-ready`, `Replace Plugins`, `Replace AI`, `Curated+Personal Video`, `Android First`, `Personal Dev + Universal Learning`, `Sideloaded APK`, `Redesigned Gamification`, `Redesigned Time Blocking`, `Merged Fieldbook+Life Atlas`, `Optional Local Voice Practice`).

### B. Unresolved Technical Decisions
Logged cleanly in `OPEN_TECHNICAL_DECISIONS_AND_RISKS.md` (`TD-01` through `TD-07`): v5->v6 conflict precedence rule, `.clx` vs `.cxext` packaging boundary details, BYOK/OAuth retention check, AST expression grammar size, DSP silence-threshold calibration, Web desktop-authoring timeline, and exact Compose navigation library minor upgrades.

### C. What Must Be Prototyped Before Full Phase 3 Build
1. **CI Build & Emulator Recovery Prototype (Stage 0):** Unblock `:app:compileDebugAndroidTestKotlin` and run 1 real Android emulator test suite cleanly.
2. **Room v5 -> v6 Dual-Truth Migration Spike (`TD-01`):** Prove lossless extraction of `state_vault` + `Fieldbook` + `Life Atlas` + `companion_stores` via `MigrationTestHelper`.
3. **Theme Decoupling Spike (`TD-02`):** Extract `ThemePack`/`FontPack` from `plugins/` cleanly to prove `plugins/` can be isolated without breaking Compose theming.
4. **Voice DSP & `SpeechRecognizer` Device Spike (`TD-05`):** Measure M4A + PCM pause-ratio accuracy and OEM `SpeechRecognizer` offline behavior on real hardware.

### D. What Must NOT Be Built Yet
- **Do NOT** build multi-agent swarms, MCP servers, JS/DEX plugin runtimes, social feeds, cloud sync servers, automatic voice emotion scoring, clinical therapy claims, or React Web feature parity.

### E. Final Readiness Verdict

> **VERDICT: `CONDITIONALLY READY` for Phase 3**

Phase 2.5's product strategy, architecture, safety boundaries, and consolidation plans are coherent and reconciled against live code—**however, Phase 3 implementation MUST NOT launch feature rewrites unconditionally** until these **5 objective Entry Criteria** are satisfied:
1. **Toolchain & CI Unblocked:** Fix `:app:compileDebugAndroidTestKotlin` (Run `#13`) and establish a verified green Android build + unit + emulator run (cannot verify safely while local/CI builds remain broken).
2. **Canonical Sideload Release Keystore Secured (`OD-07`):** Owner confirms deterministic `RELEASE_KEYSTORE_*` continuity so sideloaded Phase 3 APKs never break upgrade signatures.
3. **Golden v5 Vault Backup Captured:** An intact `.scb` backup + anonymized Room v5 fixture exists for `MigrationTestHelper` verification.
4. **`Theme.kt` -> `plugins/` Coupling Broken (`Stage 1`):** `25` external `plugins.*` dependencies cleanly severed before deleting/replacing `plugins/`.
5. **Prototype Spikes Resolved (`TD-01`, `TD-05`):** Migration conflict-precedence rule and minimal Voice DSP spike validated before building dependent UI.
