
# Cairn — OpenCode Execution Prompts

**How to use:** Give OpenCode Prompt 0 first. Review its report. Then give **one prompt at a time** in the order below. Never submit the entire set as one giant coding task. Each prompt is deliberately scoped to a phase with a concrete exit gate.

**Important:** These prompts authorize OpenCode to inspect and modify the local checkout when the phase says so. They do not authorize it to push to GitHub or claim that it did. The owner manages Git synchronization manually.

---

## Persistent instruction to OpenCode — read before every phase

```text
You are rebuilding Cairn as a real, production-usable, native Android app. The owner-approved blueprint is in the files listed below. Read all of them before making changes:

- 00_READ_ME_FIRST.md
- 01_MASTER_PRODUCT_BLUEPRINT.md
- 02_REPOSITORY_TEARDOWN_REBUILD.md
- 03_DATA_MODEL_AND_INTEGRATION.md
- 04_VISUAL_REFERENCE_PROMPTS.md
- 06_ACCEPTANCE_GATES_AND_QA.md
- 07_VISUAL_ARCHITECTURE_DIAGRAMS.md
- 08_SCREEN_INVENTORY_AND_CONTRACTS.md

The owner has explicitly approved the full product scope and requires a controlled teardown/rebuild on the existing native Android skeleton.

NON-NEGOTIABLE:
1. Delete the current React/Vite preview/companion and its preview-only support. Do not keep a parallel web product.
2. Remove obsolete, duplicate, broken, abandoned, experimental, misleading or out-of-scope code, assets and app surfaces. Existing code is not protected just because it exists.
3. Preserve the viable native Android foundation and proven behavior. Do not replace the stack without measured evidence.
4. Preserve all valuable personal data, user-created content, attachments, evidence and history. Back up, map, migrate and verify before destructive deletion.
5. Do not create another prototype. Build real, persisted, tested native Android workflows.
6. Use one canonical owner per data family. Do not add another parallel state store, learning engine, task model, recall queue, reminder engine or progress ledger.
7. Keep Today, Plan, Learn, Vault and You as the only root destinations. Global Capture and Search are available everywhere.
8. Core functionality must work offline and without AI. AI is optional and permissioned.
9. Follow repository AGENTS.md, engineering lessons and existing quality rules. Investigate bugs from root cause. Never weaken/delete tests, fake green, suppress failures, add arbitrary sleeps/retries or silently swallow exceptions.
10. Never mark a phase complete unless all phase exit criteria are genuinely verified. Report PASS, FAIL, NOT RUN and BLOCKED separately.

Work in the local checkout only. Do not claim to push, pull, merge or publish anything unless you actually performed and verified it. Avoid unrelated changes. Keep the working tree understandable and reviewable. Use small, coherent commits only if the owner asks for commits.

Before each phase, inspect the current branch and dirty changes. Never overwrite uncommitted owner work.
```

---

## PROMPT 0 — Full repository discovery and disposition plan (READ-ONLY)

```text
Execute Phase 0: READ-ONLY REPOSITORY AND PRODUCT AUDIT. Do not modify code, delete files, reformat the repo, update dependencies or run auto-fix commands.

Read the entire Cairn blueprint bundle and repository AGENTS.md. Then inspect the whole repository and the actual native app.

Required work:
1. Record current branch, commit SHA, clean/dirty status and uncommitted file list.
2. Build a complete path inventory and identify all app modules, screens, routes, dialogs, overlays, ViewModels, engines, repositories, data stores, Room entities/DAOs/migrations, DataStore keys, files, attachments, media, scripts, tests, GitHub workflows, root artifacts and dependency manifests.
3. Inspect every navigation destination and map current routes/hubs to Today, Plan, Learn, Vault or You.
4. Identify the current React/Vite preview and all files/config/scripts/tests/workflows used only by it.
5. Identify all current data sources and duplicate write/read paths. Resolve what actually exists for Money, Venture, People, Finance, Learning, Journal, TimeBlock, Goals, Recall and alarms by examining code and tests—not proposals alone.
6. Run or inspect current build/test workflows without modifying them. Record exact environment blockers and actual results.
7. Inspect screens on emulator/device if available. Audit hierarchy, misplacement, visual inconsistencies, dead controls, navigation, empty/error/offline/locked states, accessibility, narrow layouts, large text, performance, ANRs and persistence.
8. Inspect old archives, generated directories, fake resources/media, sample/demo content, duplicate screens and developer-only UI.
9. Identify valuable unique web-only content (including Fieldbook/playbook content) that must be ported before preview deletion.
10. Identify user data that must be preserved, and where it lives.
11. Inspect docs/engineering/ENGINEERING_LESSONS.md, BUG_REGISTER.md, TEST_GAPS.md, migrations, regression tests and prior fixes.

Create reports only (no application code changes):
- docs/rebuild/BASELINE_REPORT.md
- docs/rebuild/REPOSITORY_DISPOSITION_LEDGER.md
- docs/rebuild/NAVIGATION_AND_SCREEN_AUDIT.md
- docs/rebuild/DATA_OWNERSHIP_AND_MIGRATION_MATRIX.md
- docs/rebuild/BUG_AND_TEST_BASELINE.md
- docs/rebuild/UNIQUE_CONTENT_MIGRATION_LIST.md

For every important file/folder classify KEEP, FIX, MERGE, REPLACE, MIGRATE-THEN-DELETE, DELETE, ARCHIVE-TEMPORARILY or INVESTIGATE. Include exact path, dependencies, user purpose, target destination, data/content migration and verification evidence.

Do not stop at broad statements like “the app is complex.” Identify concrete defects, duplicate sources, broken workflows, unused code and root causes. Flag contradictory repository documentation. Provide a proposed phase sequence and deletion order.

Exit gate: complete inventory and actionable, evidence-backed disposition/migration plan. No product code or repository files outside docs/rebuild may be changed.
```

## PROMPT 1 — Protect data and establish an honest native baseline

```text
Execute Phase 1: DATA SAFETY, BASELINE AND RELEASE FOUNDATION. Use the Phase 0 audit as the plan. Do not start adding new product features.

1. Re-check current branch, commit and dirty changes. Do not overwrite owner work.
2. Identify every persistent store and user-content location: Room, serialized AppState/state_vault, companion stores, DataStore, encrypted Journal, Direct Boot alarm files, user media, SAF URIs, curriculum/user imports, attachments and local backups.
3. Create a verified encrypted backup/export using the existing app's real format where possible. Record checksum, version, item counts by family and restore evidence. Protect private values from logs.
4. Preserve authentic Room v5 and AppState v23 fixtures if those are still the live versions. Document their distinct version numbers.
5. Restore the backup into a clean test profile/device or test harness and compare data counts, IDs, links and attachments. A backup that has not been restored is not proven.
6. Establish reproducible JDK 17/Android SDK/Gradle environment and baseline native tasks. Run build, unit tests, lint and instrumentation as resources allow. Report failures precisely; distinguish app defects from environment/dependency provisioning.
7. Fix only blockers that prevent reliable baseline verification, and only with root-cause evidence and regression tests. Do not begin product redesign.
8. Verify release signing configuration is fail-closed and no signing secrets are committed. Verify debug/release build behavior without exposing secrets.
9. Update docs/rebuild/VERIFICATION_LEDGER.md with PASS/FAIL/NOT RUN/BLOCKED and artifact locations.

Required safeguards: no test deletion/weakening, no catch-and-ignore, no arbitrary sleep/retry, no disabling CI/lint/security checks, no silent seed fallback when the vault is locked/corrupt.

Exit gate: data backup verified by restore; baseline and blockers documented; existing native behavior is measurable. Do not delete legacy stores yet.
```

## PROMPT 2 — Delete the current preview and repository junk

```text
Execute Phase 2: PREVIEW REMOVAL AND REPOSITORY CLEANUP. The owner has explicitly instructed that the current preview be deleted and that repository junk be removed.

Use Phase 0's exact disposition ledger and Phase 1's verified backup. First migrate unique useful web-only content. Then remove the React/Vite preview/companion and every support file used only by it.

Required actions:
1. Port unique useful playbook/content data from src/ (including src/data/lifeSkillsPlaybook.ts if present) into the canonical native Vault/Playbooks or curriculum source. Add tests proving the content is available in native Cairn.
2. Delete the React/Vite app directory and preview-only components, web tests, web config, JS package manifests, lockfiles, build scripts and preview-only dependencies.
3. Remove web-only CI jobs and deployment steps. Inspect docs/site and GitHub Pages separately; remove them if they exist only to showcase/preview the obsolete prototype, after migrating any useful documentation into docs/.
4. Update README and documentation so they no longer claim Cairn has a React/web companion or preview.
5. Remove fake cartoon MP4 sample resources and misleading demo seeds. Do not replace them with another fake URL. Provide an honest empty-state/resource setup.
6. Inspect and remove obsolete ZIP archives, stale root app/ directories, checkpoints and generated outputs listed in the disposition ledger, only after checking whether they contain the only recoverable data/source/fixture.
7. Remove duplicate modals, duplicate AI screens, consumer-facing self-test/developer panels and dead/inert UI only when dependencies and migration are understood.
8. Remove unused dependencies and stale assets; do not change toolchain versions without compatibility checks.
9. Keep AGENTS.md, engineering lessons, useful regression tests, native source, data fixtures and user content.
10. Create docs/rebuild/DELETION_LOG.md with every removed path, reason, migration target and verification.

Do not leave the preview under a renamed path, hidden route, separate package or dormant deployment. This is an Android-native product. Do not delete large legacy native subsystems that still own user data before their migration/replacement plan is ready; mark them for later phase.

Verification:
- Native Gradle build, tests and lint still run.
- No React/Vite app remains.
- No root JS scripts/lockfiles remain solely for preview.
- No web preview CI remains.
- No live references/imports point to deleted paths.
- Unique content migrated and verified.

Exit gate: preview is removed completely, repository clutter is materially reduced and native app remains buildable.
```

## PROMPT 3 — Establish canonical ownership and migrate the data architecture

```text
Execute Phase 3: CANONICAL DATA OWNERSHIP AND SAFE MIGRATION.

Read 03_DATA_MODEL_AND_INTEGRATION.md and the exact Phase 0 data ownership matrix. Do not blindly implement an old proposal or perform a large schema rewrite without verifying current code.

1. Confirm the actual current data stores, schemas and versions. Room version and serialized AppState version are distinct.
2. For each data family define one canonical write owner and typed repository boundary.
3. Resolve the duplicate task, goal, project, milestone, time-block, habit, course, learning progress, exercise attempt, recall, resource, profile, journal, contact, finance, venture and reminder records.
4. Decide which existing structures are canonical, which are projections, and which are migration-only snapshots.
5. Define deterministic relationship types, referential integrity, cascade/detach/archive rules and cycle validation for prerequisite graphs.
6. Design any Room migration (including any proposed v5→v6 transition) using authentic fixtures. Prove row, relation, attachment, encrypted data, reminder and backup parity before cutting over.
7. Preserve journal encryption/lock isolation, Direct Boot alarm minimality, user-controlled backups and corrupted-vault recovery behavior.
8. DataStore must not shadow goals, learning progress, journal or finance records; use it only for lightweight UI preferences.
9. Remove duplicate SM-2 APIs only after the unified scheduler passes historical queue parity tests.
10. Ensure event ledger, current-state projections and evidence remain distinct. Add idempotency and duplicate-event protections.
11. Resolve finance/venture doc contradictions by examining real models, repositories, screens, migrations and tests.
12. Update canonical ownership, migration map, architecture diagrams, lessons and test coverage.

Implement in small increments. Keep legacy read-only snapshots only for a defined, encrypted migration window. Do not delete old stores until migration parity and restore are verified.

Exit gate: one documented write owner per family; migrations tested against real fixtures; no silent data loss; no duplicate mutable sources remain for migrated families.
```

## PROMPT 4 — Rebuild the navigation shell and design system

```text
Execute Phase 4: NATIVE INFORMATION ARCHITECTURE AND DESIGN SYSTEM.

Use 01_MASTER_PRODUCT_BLUEPRINT.md and 04_VISUAL_REFERENCE_PROMPTS.md.

1. Implement exactly five root destinations: Today, Plan, Learn, Vault, You. No additional root tab for domains.
2. Map every existing route/hub to its canonical destination and preserve valid deep links or provide safe redirects during transition.
3. Remove the old 12-route/14-hub sprawl, duplicate navigation surfaces, dead navigation paths and misleading labels after target routes work.
4. Build the Cairn design system in the existing Compose stack: warm neutral foundation, dark theme, restrained domain accents, typography, spacing, shapes, elevation, iconography, cards, buttons, fields, progress, charts, empty states and status chips.
5. Define Simple/Balanced/Detailed information density and key accessibility preferences as presentation settings.
6. Establish adaptive layouts for narrow Android phones, large font scale (including 2.0×), TalkBack, reduced motion, high contrast and touch targets.
7. Use reusable Compose components, not five independent design systems.
8. Create the five root screen shells with real navigation and meaningful empty states; do not fill them with fake data or inert controls.
9. Provide Global Capture and Global Search entry points consistently.
10. Verify system bars, edge-to-edge, Back stack, process recreation, state restoration and navigation accessibility.

Use the visual prompts as functional guidance, not literal copying. Keep visual design calm and not crowded. Do not implement all detailed domain features in this phase.

Exit gate: coherent native five-area shell, design tokens/components and tested navigation/accessibility foundation; all existing data still reachable or migration-mapped.
```

## PROMPT 5 — Build the shared Life OS foundations and daily execution

```text
Execute Phase 5: SHARED LIFE OS CORE AND DAILY MANAGEMENT.

Implement the shared flows required by Today, Plan, Vault and You, using canonical data owners.

Scope:
1. Global Capture: fast, auto-saved, durable inbox with optional type classification and later triage.
2. Global Search: offline, privacy-aware search with related canonical records and correct locked/sensitive behavior.
3. Today: daily overview, next action, priorities, schedule preview, tasks, learning resume placeholder backed by Learn records, routines, optional wellbeing check-in, quick capture, progress/evidence summary, Low-Energy and Recovery modes, pinned playbooks.
4. Plan: Day/Week/Horizon/Projects, Goal→Project→Milestone→Task relationships, flexible calendar/time blocks, routines, reviews and reminders.
5. Life map and assessments: configurable domains/subdomains, known/estimated/uncertain/not assessed states, historical comparison, no forced rating.
6. Vault: Inbox, Notes/Concepts, Resources, Playbooks, Life Ledger, Journal privacy boundary and optional Money/Venture/People entry points according to verified availability.
7. You: profile/values/identity, assessments, competence placeholder based on canonical capability data, insights placeholder based on real events, settings/privacy/backup entry points.
8. Interruption recovery: exact resume point and small manageable restart, no guilt/backlog dump.
9. Notifications/reminders: one scheduling service; retain required Android alarm/Direct Boot invariants.
10. All user data persists across process death and device restart.

Do not duplicate Plan tasks in Today, resources in Learn, or personal profile in DataStore and Room. Today is a projection of shared data.

Test complete workflows: capture→inbox→task→Plan→Today completion→activity timeline; goal→project→task; assessment→goal; resource→Vault; playbook→pin to Today; reminder→delivery; lock→unlock; backup→restore.

Exit gate: working, persisted, integrated Life OS workflows, not placeholder screens.
```

## PROMPT 6 — Build the universal Learning OS

```text
Execute Phase 6: UNIVERSAL FUNDAMENTALS-FIRST LEARNING ENGINE.

Use the complete learning specification in the master blueprint and 03_DATA_MODEL_AND_INTEGRATION.md.

Build one reusable learning engine across all subjects. Keep English distinct as a subject/path, but use the same engine.

Required:
1. Subject, branch, concept, capability, learning path, lesson, exercise, practice attempt, resource, recall and assessment records.
2. Prerequisite graph with cycle detection, multiple prerequisites, alternative paths, free exploration and visible missing-foundation states.
3. Hybrid behavior: guided foundations by default; skip demonstrated knowledge; never silently mark skipped material mastered.
4. Lesson template: why, objectives, prerequisites, simple explanation, first principles, diagram, examples, counterexamples, misconceptions, guided practice, independent practice, application, recall, teach-back and mastery check.
5. Multiple learning modes: text, diagrams, walkthroughs, examples, video/audio, interactive exercises, scenarios, flashcards, Q&A and projects.
6. Contextual explanation actions: simplify, start from zero, analogy, diagram, why it works, example, test understanding, missing prerequisite and counterexample.
7. Provenance/source-quality/uncertainty metadata and user correction.
8. Unified recall queue and one scheduler. Default manageable daily queue; configurable and pausable.
9. Video/resource bookmarks and timestamp notes with honest source/offline state.
10. Portable `.clx` learning package import/export with schema validation, archive safety, non-destructive diff re-import and preservation of user progress/notes.
11. Convert existing English and Personal Development content into the shared format without losing IDs, progress, exercise/attempt data or source context.
12. Make custom subjects possible through data packages; no new Kotlin feature module required for each subject.

Create starter content packs for the existing useful curricula and ensure the foundational education, digital/AI literacy, health, career, finance, relationships, creative and practical-life areas have a visible content-gap/roadmap state. Do not fill gaps with fabricated content.

Test multiple unrelated subjects (e.g. psychology, English, mathematics/programming, photography) to prove the engine is subject-independent.

Exit gate: at least two substantially different subjects work end-to-end through the same engine, existing content is preserved, prerequisite validation works, and recall/practice evidence persists.
```

## PROMPT 7 — Build Progress OS, competence and evidence

```text
Execute Phase 7: PROGRESS OS AND EVIDENCE-GATED COMPETENCE.

Implement the six progress dimensions as separate, queryable records/projections:
- Activity: what happened.
- Completion: what finished.
- Knowledge: what can be recalled/explained.
- Skill: what can be performed.
- Outcomes: what changed.
- Consistency: how regularly activity occurred.

Required:
1. Personal activity timeline from real domain events.
2. Evidence artifacts with provenance, date, privacy, capability links and rubric snapshots.
3. Capability registry and visual skill tree.
4. Development states: Not started, Discovered, Understood, Practised, Applied, Demonstrated, Maintained; adapt criteria by skill type.
5. Assessments and reassessments with transparent criteria and uncertainty.
6. Personal achievement archive with work, notes, solved exercises, projects, recordings, reflections, decisions, applications and milestones.
7. Progress dashboard with date ranges, real activity, learning/practice, skills, project/goal milestones, historical comparison and meaningful output.
8. Gentle configurable gamification: milestone celebrations, badges, collections, quests/challenges, optional streaks/XP, visual maps and custom rewards. XP must not be mastery; default reward mechanics must not punish interruption.
9. No fabricated events, time, assessments or competence. A lesson completion cannot imply mastery.
10. Explain what each metric means and why it appears.

Test the difference between an activity event, an assessment and an evidence artifact. Test repeated events, deleted linked records, changed rubrics, privacy boundaries and historical display.

Exit gate: progress is evidence-backed and integrated with Learn, Plan, Vault and You; no vanity XP or one-score dashboard is the source of truth.
```

## PROMPT 8 — Build deep domain experiences without creating new mini-apps

```text
Execute Phase 8: WHOLE-LIFE DOMAIN DEPTH.

Use the 12 top-level domains and 17 curriculum areas in 01_MASTER_PRODUCT_BLUEPRINT.md. Ensure each is represented in the domain registry and user can capture/organize records even if its full curriculum is not yet authored.

Implement the domain experiences through shared engines and templates, not new root tabs or parallel task/resource/progress systems.

Required domain work:
1. Mind, psychology and self-understanding: self-awareness, cognitive/behavioral foundations, emotional literacy/regulation, biases, resilience, stress, decisions and personal patterns; non-clinical boundaries.
2. Communication and social intelligence: listening, speaking, questions, nonverbal uncertainty, empathy, assertiveness, boundaries, conflict, negotiation, ethical influence, public speaking and coercion defense.
3. English: grammar, vocabulary, phonetics/pronunciation, listening, speaking, reading, writing, scenarios, error notebook, recall and TTS/permission-gated optional recordings.
4. Physical wellbeing: fitness baseline, strength/cardio/mobility, exercise templates/logs, sleep/energy, nutrition literacy, hydration, recovery, limitations and PRs; non-medical boundaries.
5. Appearance/presentation: hygiene, skincare/haircare routines, wardrobe, outfit boards, grooming, posture, presence, occasion prep and shopping gaps.
6. Learning/intellect: reading, research, notes, concept maps, reasoning, logic, scientific/quantitative literacy, source evaluation and recall.
7. Career/business: professional skills, portfolio, opportunities, customer discovery, AI automation/SaaS/software agency/digital products/content/e-commerce/affiliate, offers, leads, ethical sales/marketing, delivery and reviews.
8. Money: personal/business finance, budgets, transactions, savings, emergency fund, debt, obligations, net worth, assets/liabilities, cash flow, investment literacy and BDT/multi-currency invariants.
9. Life management: admin, home, documents, renewals, maintenance, errands, shopping, travel, responsibilities, waiting-for and recurring routines.
10. Identity/direction: values, aspirations, principles, standards, boundaries, experiences, milestones and decision journal.
11. Creativity/hobbies: art/design, photography, music, writing, creative projects, practice, experiments and portfolio.
12. Safety/resilience: document inventory, emergency plans, digital security, backup/recovery, device/account security without plain-text secrets and personal risk register.

Preserve existing useful content. Port web-only playbooks. Keep general Communication and English as distinct learning paths. Use custom domain packs rather than hardcoding each curriculum.

For each domain prove at least one complete workflow that connects the domain to Vault/Learn/Plan/You as appropriate. Do not claim a curriculum is complete when only a menu card exists.

Exit gate: all domains are discoverable and capturable, priority domains have working deep workflows, and no domain creates a duplicate system.
```

## PROMPT 9 — Replace legacy AI with bounded optional assistance

```text
Execute Phase 9: OPTIONAL AI GATEWAY AND USER-CONTROLLED INTELLIGENCE.

Audit existing AI code. Retire developer harness, swarm, MCP kernel, whole-app control registry, duplicate AI dialogs and embedded developer CLI. Do not preserve complexity simply because it exists. Preserve useful BYOK providers/transport only when they can be safely isolated and tested.

Build a bounded AI Gateway only for useful user-facing tasks:
- Tutor and simpler explanations.
- Foundation/prerequisite help.
- Socratic questions.
- Practice/scenario generation.
- Feedback on user-submitted work.
- Resource and research assistance with sources.
- Reflection assistance only with explicit record-level consent.
- Planning breakdown and review assistance.
- Pattern hypotheses with uncertainty labels.
- Capture classification suggestions.

Rules:
1. Core app works without AI configuration, network or key.
2. User explicitly chooses provider/model and data permissions.
3. Journal, recordings, finance, private People and security secrets are excluded by default.
4. Task-bounded context; no whole-app automatic reads.
5. AI output is labeled, sourced where factual and uncertainty-aware.
6. AI never fabricates progress, evidence, metrics or citations.
7. Consequential changes use a reviewable proposal/diff and user confirmation.
8. Provide cancellation, timeout, error state and privacy-safe logs.
9. Remove credentials securely on user request and do not log them.
10. No autonomous modification of goals, assessment or schedule without approval.

Test permission denial, revoked permission, offline mode, invalid key, provider error, canceled task, malicious content, hallucinated claim labeling, journal exclusion and user approval flows.

Exit gate: useful, secure, permissioned AI features are optional; legacy developer AI complexity is gone; no privacy bypass exists.
```

## PROMPT 10 — Production hardening, comprehensive QA and final cleanup

```text
Execute Phase 10: PRODUCTION HARDENING AND END-TO-END VERIFICATION.

Do not add new features. Test the product as an actual daily-use Android app and fix root causes.

Required verification:
1. Clean native debug build and release build (where signing setup allows).
2. Full JVM unit tests and Android instrumentation tests on supported API levels available in CI/local environment.
3. Android Lint and static quality checks.
4. Real device checks for notification permission, exact alarms, Doze, Direct Boot reboot, PIN/biometric lifecycle, SAF, encryption/lock and backup/restore.
5. Full workflow tests for all journeys in the master blueprint.
6. Process death and device restart persistence.
7. Room migration tests with authentic historical fixtures and backup restoration parity.
8. Search privacy tests: locked Journal, restricted Finance, People, Recordings and AI context.
9. Accessibility tests: TalkBack, 48dp touch targets where appropriate, 2.0× font scale, contrast, color-blind status, reduced motion and alternative views for charts/maps.
10. Visual QA for every screen state: empty, loading, populated, error, offline, locked, permission denied, partial, interrupted and destructive-confirmation.
11. Narrow-device layout, orientation/window resize where relevant, keyboard/focus behavior and edge-to-edge system bars.
12. Performance: launch, scrolling, recomposition, database query, memory, ANR and large dataset stress.
13. Security: exported components/deep links, input validation, archive import, backup, logs, secrets and privacy boundaries.
14. Remove stale assets, dead code, duplicate dependencies, preview references, temporary diagnostics and test scaffolding not intended for production.
15. Update README, AGENTS.md, architecture docs, feature register, deletion log, migration log and verification ledger to match reality.

For every bug use the repository's 11-point root-cause report and add regression tests and reusable engineering lessons. Do not disable or weaken tests to turn CI green.

Final report must separately state:
- Tests genuinely passed.
- Tests genuinely failed.
- Tests not executed and exact blockers.
- Tests skipped/quarantined and reason.
- Known unresolved defects.
- Temporary workarounds and their owner/action/expiry.
- Remaining security, data, compatibility and UX risks.
- Features actually verified vs implemented/integrated only.

Exit gate: no blanket completion claim. Mark the app production-ready only if every mandatory release gate is satisfied with evidence; otherwise mark PARTIALLY VERIFIED and list blockers precisely.
```

---

## Final owner review prompt — do not use until the phases are implemented

```text
Perform an adversarial owner-readiness review of Cairn against the full approved blueprint. Do not add features. Inspect the actual code, screens, data and tests. Challenge whether the app genuinely supports the user's whole-life workflows or only exposes menus. Attempt to break persistence, relationships, backup, privacy, search, learning prerequisites, evidence, scheduling, process recovery and accessibility. Inspect whether any legacy junk or preview code remains. Compare the visual implementation against every reference prompt. Produce a ranked defect report with root causes and exact reproduction/verification. Do not declare production-ready unless evidence supports it.
```
