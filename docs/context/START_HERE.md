# Cairn — START HERE (Canonical Context Recovery Entrypoint)

> **Any new coding agent, on any device, with zero prior conversation history: read this file first and follow the read order below before making any change.**

## 1. What Cairn Is (One Sentence)

Cairn (`io.github.mobinis.cairn`) is a private, offline-first **native Android** (Kotlin + Jetpack Compose) personal life-management, fundamentals-first learning, capability-development, and progress-evidence ecosystem — built around **Life OS + Learning OS + Progress OS** sharing canonical records.

## 2. Core Principle

> Nothing important should disappear, nothing meaningful should go unrecorded, and nothing should be considered learned or improved without an appropriate level of evidence.

## 3. Mandatory Read Order (Do Not Skip)

1. `docs/context/START_HERE.md` (this file)
2. `docs/context/CURRENT_STATE.md` + `docs/context/project-state.json` (live phase, commit SHA, CI truth, blockers, next authorized action)
3. `docs/context/DECISIONS.md` (approved, superseded, rejected, and open owner decisions)
4. `docs/context/MASTER_REQUIREMENTS.md` (complete approved product specification — union of original foundational prompt **AND** Cairn Blueprint Bundle, including every nuance)
5. `docs/context/ARCHITECTURE.md` (current code reality vs approved target architecture)
6. `docs/context/DATA_AND_MIGRATIONS.md` (Room v5 vs AppState v23, 18 record families, browser localStorage blocker, migration rules)
7. `docs/context/BUGS_AND_QA.md` (truthful CI baseline, root causes, unresolved defects, test gaps)
8. `docs/context/ARTIFACT_INDEX.md` (where every blueprint file, prompt archive, visual reference, audit report, and script lives)
9. `docs/context/RECOVERY_GUIDE.md` (clean-clone setup, backup/restore rules, checkpoint triggers, secret handling)
10. `docs/context/RECOVERY_ACCEPTANCE.md` (clean-clone acceptance checklist) and `docs/context/SESSION_LOG.md` (append-only session history)
11. `AGENTS.md`, `docs/engineering/ENGINEERING_LESSONS.md`, `docs/quality/BUG_REGISTER.md`, and `docs/quality/TEST_GAPS.md` (before modifying code)

## 4. Authority Hierarchy (When Documents Conflict)

1. **Owner-approved latest explicit instructions** (see `docs/context/DECISIONS.md` & `CAIRN_BLUEPRINT/`).
2. **Union of Original Foundational Prompt + Cairn Blueprint Bundle** (`docs/context/MASTER_REQUIREMENTS.md`, archived in `CAIRN_BLUEPRINT/`).
3. **Verified current source code, schemas, and data contracts** (never trust stale README/governance claims over live code).
4. **Protected engineering & security invariants** (Room v5 schema until approved migration, Keystore/PIN/biometrics, Direct Boot alarms, `io.github.mobinis.cairn` identity, fail-closed release signing).
5. **Older repository proposal/audit docs** (`docs/product/phase_2_5/`, `docs/product/integration_v4/`, `docs/governance/`, `docs/redesign/`) — preserved as historical evidence, **not** overriding newer owner decisions.
6. **README / walkthrough status claims** — never proof of runtime behavior.

## 5. Non-Negotiable Safety & Honesty Rules

- **Do not reintroduce a web preview/companion or root JS package.** The React/Vite preview (`src/`, root JS manifests/lockfiles, `docs/site/`, `pages.yml`, preview CI) was deleted in Blueprint Phase 2 after porting unique playbook content natively (`LifeSkillsPlaybookParityTest`). `OPEN-001` remains an owner-side data-recovery note: any real browser `localStorage` data from the old preview must be exported by the owner from the original browser profile; never recreate `src/` to do so.
- **Never weaken/delete/skip failing tests**, add silent `catch` blocks, insert arbitrary sleeps, suppress lint/compiler/CI gates, or fabricate progress/media/citations/test results.
- **Never claim `VERIFIED` / `FIXED` / `COMPLETE`** for Android code changes without real JDK 17 Gradle + emulator/device evidence. Report `PASS`, `FAIL`, `NOT RUN`, and `BLOCKED` separately.
- **Never commit secrets**, API keys, passwords, signing keystores (other than the existing deterministic `native/debug-only.keystore`), OAuth tokens, or private journal content.
- **Always mark local-only checkpoints as `PENDING_OWNER_SYNC`** until committed, pushed, and verified on `origin/main`.
- **Update context on every trigger** defined in `docs/context/RECOVERY_GUIDE.md` (before substantial sessions, after decisions, after prompts, before/after destructive ops or migrations, every 30 min of active work, and at session end/interruption).

## 6. Hard-Stop Condition for Context Conflicts

If `CURRENT_STATE.md`, `project-state.json`, `git log`, and live code disagree on commit SHA, active phase, or protected invariants: **stop**, inspect Git history and live code, reconcile explicitly in `SESSION_LOG.md`, and do **not** perform destructive edits until the discrepancy is understood.
