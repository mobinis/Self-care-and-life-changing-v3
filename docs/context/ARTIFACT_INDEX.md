# Cairn — Artifact Index

> Index of every tracked artifact relevant to the Cairn product, the Blueprint Bundle, the execution prompts, the context-recovery system, and the verification tooling. Keep this index updated whenever a tracked path is added, moved, or removed.

---

## 1. Context-Recovery System (`docs/context/`)

| Path | Role |
|---|---|
| `docs/context/START_HERE.md` | Mandatory entrypoint + read order for any new coding agent |
| `docs/context/CURRENT_STATE.md` | Live phase / commit / CI truth snapshot |
| `docs/context/project-state.json` | Machine-readable form of `CURRENT_STATE.md` |
| `docs/context/MASTER_REQUIREMENTS.md` | Complete union of the original prompt + Blueprint Bundle (authoritative product spec) |
| `docs/context/DECISIONS.md` | Decision log: active / superseded / rejected / open owner decisions |
| `docs/context/ARCHITECTURE.md` | Current code reality vs approved target architecture |
| `docs/context/DATA_AND_MIGRATIONS.md` | Room v5 vs AppState v23, record families, migration rules |
| `docs/context/BUGS_AND_QA.md` | Truthful CI baseline, root causes, open defects, test gaps |
| `docs/context/ARTIFACT_INDEX.md` | This index |
| `docs/context/RECOVERY_GUIDE.md` | Clean-clone setup, backup/restore rules, checkpoint triggers, secret handling |
| `docs/context/RECOVERY_ACCEPTANCE.md` | Clean-clone acceptance checklist |
| `docs/context/SESSION_LOG.md` | Append-only session history |
| `docs/rebuild/` | Phase deletion log, unique-content migration list, verification ledger |

## 2. Prompt Archive (`CAIRN_BLUEPRINT/`)

Blueprint Bundle originals (extracted verbatim from the owner-supplied bundle):

| File | Content |
|---|---|
| `00_READ_ME_FIRST.md` | Blueprint handoff: scope, decisions, usage |
| `01_MASTER_PRODUCT_BLUEPRINT.md` | Complete product definition (domains, learning/progress OS, visual identity, AI, workflows) |
| `02_REPOSITORY_TEARDOWN_REBUILD.md` | What to inspect, preserve, consolidate, replace and delete |
| `03_DATA_MODEL_AND_INTEGRATION.md` | Canonical records, ownership, events, relationships, privacy |
| `04_VISUAL_REFERENCE_PROMPTS.md` | Visual reference prompts (37 references) |
| `05_OPENCODE_EXECUTION_PROMPTS.md` | Staged execution prompts (PROMPT 0..10) + final owner review prompt |
| `06_ACCEPTANCE_GATES_AND_QA.md` | Acceptance gates and end-to-end workflows |
| `07_VISUAL_ARCHITECTURE_DIAGRAMS.md` | Ecosystem / IA / learning / progress / data / privacy / rebuild diagrams |
| `08_SCREEN_INVENTORY_AND_CONTRACTS.md` | Screen inventory and interaction contracts |
| `MANIFEST.txt` | Bundle manifest |
| `README.md` | Bundle README (handoff instructions) |

Original foundational prompt (recovered from session history):

| File | Content |
|---|---|
| `PROMPT-SRC-001_foundational_whole_life_prompt.md` | Original foundational whole-life prompt. **Provenance:** recovered from the session database (2026-12-26); not guaranteed byte-identical to the owner's original text (see provenance note in the file). |

## 3. Phase 0 Audit

| Path | Content |
|---|---|
| `docs/audit/PHASE_0_AUDIT_REPORT.md` | Phase 0 read-only repository audit (432 lines) |

## 4. Repository Top Level

| Path | Content |
|---|---|
| `AGENTS.md` | Repository engineering & check-in rules (authoritative for agents) |
| `README.md` | Project overview (status claims are not proof of runtime behavior) |
| ~~`bun.lock`, `package.json`, `index.html`, `tsconfig.json`, `vite.config.ts`, `src/`, `docs/site/`, `walkthrough.md`~~ | **Removed in Phase 2** (`2026-12-26`, `docs/rebuild/DELETION_LOG.md`); unique playbooks migrated natively |
| `native/` | Native Android app (single Gradle module `:app`) |
| `scripts/` | QA / verification tooling (`scripts/quality/`) |
| `.github/workflows/` | `repo-checks.yml`, `native.yml`, `cairn-qa-emulator.yml` (`pages.yml` removed in Phase 2) |
| `docs/rebuild/` | `DELETION_LOG.md`, `UNIQUE_CONTENT_MIGRATION_LIST.md`, `VERIFICATION_LEDGER.md` |
| `.github/scripts/` | `verify_agent_skills.py`, `report_gradle_errors.py` |
| `.agents/skills/` | Installed AI skill directory |
| `AI_SESSION_LOGS/` | Archived AI session logs (historical evidence) |

## 5. Native Android (`native/`)

| Path | Content |
|---|---|
| `native/build.gradle.kts`, `native/settings.gradle.kts`, `native/gradle/libs.versions.toml` | Gradle build (AGP 8.7.3, Kotlin 2.0.21, KSP) and version catalog |
| `native/app/build.gradle.kts` | App build config; `robolectricSdk` configuration (sdk34 runtime + sdk35 compile jar) |
| `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json` | Room schema v5 (protected invariant) |
| `native/debug-only.keystore` | Deterministic debug keystore (the only keystore allowed in Git) |
| `native/scripts/` | `check_kotlin_syntax.py`, `check_static_quality.py`, `prune_legacy_files.sh`, `summarize_android_tests.py`, `generate_qa_report.py` |
| `native/app/src/main/java/com/selfcarehero/nativeapp/` | 247 main Kotlin files (data/, domain/, ui/, alarms/, plugins/, importexport/, widget/) |
| `native/app/src/test/java/com/selfcarehero/nativeapp/` | 130 unit test files (1,265 `@Test`, incl. `LifeSkillsPlaybookParityTest`) |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/` | 15 instrumentation test files (~93 `@Test`) |

## 6. QA Tooling (`scripts/quality/`)

| Script | Purpose |
|---|---|
| `run-qa.sh` | Tiered local QA runner (static/syntax/inventory/web checks) |
| `visual_qa_lab.py` | Compose visual QA analyzer (self-tests) |
| `state_aware_explorer.py` | Logcat/state-aware UI explorer (self-tests) |
| `agent_guardrails.py`, `check_kotlin_syntax.py`, `check_static_quality.py`, `validate-test-inventory.py` | Static policy / syntax / inventory checks |
| `run-android-instrumentation-fast.py`, `summarize_android_tests.py`, `generate-bug-report.py`, `collect-android-diagnostics.sh`, `run-cairn-emulator-exploration.sh`, `run-cairn-emulator-instrumentation.sh`, `run-aggressive-emulator-chaos.sh`, `verify_uiautomator_screen.py`, `wait-for-android-emulator.sh`, `fetch_latest_qa_report.py`, `upsert-pr-comment.js`, `sync-bugs-to-github-issues.js` | Emulator / instrumentation / chaos / bug-report tooling |

## 7. Docs (historical, preserved as evidence)

| Directory | Content |
|---|---|
| `docs/design/` | CAIRN design principles, information architecture, screen coverage matrix, UX audit |
| `docs/engineering/` | ENGINEERING_LESSONS.md, audits, dependency/compatibility reports, coverage matrix |
| `docs/quality/` | BUG_REGISTER.md, TEST_GAPS.md, QA catalogues, failure registers, pipeline reports |
| `docs/governance/` | CAIRN_MASTER_CONTEXT.md, decision register, verification ledger |
| `docs/product/` | Product specs, feature registers, roadmaps, audits (historical proposals) |
| `docs/redesign/`, `docs/implementation/` | Implementation handoffs and status (historical) |
