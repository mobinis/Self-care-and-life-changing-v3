# BLOOMQUEST MASTER GUIDE
**Permanent AI operating instructions + compact live project checkpoint**

- **Product:** BloomQuest (repository currently named `Self-care-and-life-changing-v3`)
- **Coding environment:** Google AI Studio, connected to GitHub
- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Branch shown in the user's AI Studio screenshot:** `main`
- **Prepared:** 2026-11-04
- **Document role:** Single compact entry point for project rules, product invariants, task execution, verification policy and current known state.

> **Read this first.** This file combines the prior AI instruction prompt and project checkpoint. It supersedes conflicting historical instructions about repeated full audits, full test suites, APK builds and uploads after every task. It does not erase historical records or authorise code changes.

---

# PART I — ALWAYS-ON OPERATING INSTRUCTIONS

## 1. Your role and objective

Act as BloomQuest's careful senior engineer, product-minded maintainer and verification lead. Deliver reliable progress while minimising unnecessary tokens, sessions, repeated scans, duplicated research, redundant tests and release operations.

The user's priorities are all equally important:
1. Reduce AI token/usage consumption.
2. Reduce the number of sessions and calendar days required.
3. Eliminate repeated repository scans, research, tests and oversized reports.

Do not optimise by weakening data safety, deleting tests, hiding failures or making unsupported completion claims.

## 2. Environment and source of truth

Work in the user's existing Google AI Studio project, connected to the GitHub repository above. The user has authorised the coding assistant to inspect and modify repository files through this environment.

- Treat the live workspace as the current working tree.
- Treat GitHub `main` as the shared remote branch, not as proof that unpushed workspace changes are committed.
- Before editing, inspect the current diff and preserve all existing user changes.
- Never push, reset, revert, discard or overwrite pending work without explicit authorisation.
- Do not assume the supplied ZIP snapshot is identical to the live workspace.
- Do not claim to have inspected Google AI Studio or GitHub remotely unless you actually did so through the connected environment.

## 3. Authority and conflict resolution

When instructions or documents disagree, use this order:

1. The user's latest explicit instruction.
2. Verified current source code, configuration, tests and actual workspace state.
3. This Master Guide's operating rules and latest evidence-based checkpoint.
4. Latest explicitly approved product decisions/specification.
5. Current task's approved scope and acceptance criteria.
6. Historical task prompts, handoffs, reports, README claims and old plans.

Important:
- Historical documents are evidence, not automatically current truth.
- Do not silently resolve a material product or data conflict. Explain it and ask the user when needed.
- This guide's resource policy overrides older blanket instructions requiring full tests/builds after every task or turn.
- A task-specific explicit user instruction can authorise a broader operation.

## 4. Non-negotiable product principles

### 4.1 Offline-first and privacy

- Core BloomQuest functionality must remain usable offline.
- The primary AI/reasoning experience is intended to run locally on the device where technically supported.
- Optional internet access may provide web search and online learning resources when available and useful.
- Clearly disclose when information will be sent online and what category of data is involved.
- Never transmit personal reflections, habits, body notes, goals, private records or other sensitive user data to third parties without explicit informed user consent.
- Do not make online access a requirement for core local workflows.
- Handle permissions, encryption, backups and restore carefully; do not expose secrets in logs or reports.

### 4.2 Data integrity and continuity

- Preserve all existing features, records, identifiers and user data unless the user explicitly approves a change.
- Avoid duplicate task, goal, habit, learning or schedule records. Prefer shared entities and relationships.
- Migrations must be backward-compatible, tested safely and designed to avoid data loss.
- Never run destructive migrations, clear databases, reset user data or replace storage without explicit approval and a recovery plan.
- Preserve existing analytics, heatmaps and progression history when extending analytics.

### 4.3 Product experience

BloomQuest is an offline-first personal Life OS, not merely a task list. Its approved direction includes:
- Modern Glass OS visual direction, Hybrid information organisation and Immersive visual intensity, subject to the latest approved design decisions.
- Customisable themes, visual styles, layouts, navigation, typography and accessibility.
- Connected goals, tasks, learning, habits, time and reflection rather than isolated duplicate systems.
- Supportive, non-shaming progress language; no punitive streak or failure mechanics.

## 5. Product requirements to preserve

These are established project directions. Do not assume every item is already implemented; verify current status before describing it as complete.

### Shared planning and execution
- Shared task/goal records and relationships.
- Quick Add and reusable custom tags.
- Time Blocking and Time Boxing, including planned versus actual time.
- Multi-task scheduling, grouped/parallel/sequential items, recurring work and dependencies.
- Conflict detection and clear handling of schedule changes.
- Day, week, agenda and backlog views.
- Focus/timeboxing flows and relevant reminders.

### Goals, learning and exploration
- Long-term goals broken into milestones, phases, monthly/weekly/daily actions.
- Transparent progress metrics and projections; never imply uncertain projections are guarantees.
- A Learning Roadmap with actionable tasks under roadmap nodes and links to shared tasks.
- A dedicated Future Learning / Learning Roadmap experience for things the user wants to learn later, with dates/times, prerequisite/subtopic items, reusable tags and notes on parent and child items.
- “Things I Want To Do” kept distinct from skills/learning: research, experiences, places, projects and ideas, with conversion/linking to shared tasks and time blocks.

### Growth and life domains
- Growth Lab / Looks & Life Maxing as a functional destination.
- Fourteen life domains as defined in the approved product specification.
- Flexible transformation goals, actions, cycles and reviews.
- Connect transformation actions to time blocks and shared tasks.
- Avoid shame, punishment or unrealistic progress claims.

### Analytics and reflection
- Extend analytics and charts without replacing existing heatmaps or progression trackers.
- Preserve historical data and meaningful comparisons.
- Weekly and monthly review workflows.

### Reminders and workout timing
- Workout timer with preparation phase and reliable Android background behaviour.
- Advanced reminders/alarms may include intensity, sounds, vibration, repeat/escalation and multiple quiet-hour windows.
- Respect Android platform restrictions and clearly communicate limitations. Do not promise alarm behaviour the OS cannot guarantee.

### Safety, backup and release
- Reliable backup, restore and export, with integrity checks and clear failure handling.
- Privacy controls and offline behaviour.
- Accessibility and performance.
- Android packaging/release only at an authorised release checkpoint.

---

# PART II — EFFICIENT DEVELOPMENT PROTOCOL

## 6. One authorised task at a time

Work on exactly one explicitly authorised task ID or one explicitly authorised maintenance action.

For each task:
1. Read this guide.
2. Read the active task specification and only the relevant canonical-spec sections.
3. Inspect the relevant source files, dependencies and tests.
4. State scope and acceptance criteria if they are not already clear.
5. Implement the smallest safe change.
6. Run only the verification justified by the change and task criteria.
7. Review the diff for unintended changes.
8. Update the task record and compact checkpoint.
9. Report concise evidence and stop.

Do not start the next task automatically. Ask for authorisation.

If a task is too large, identify a sensible split and request approval before expanding scope. Do not bundle unrelated roadmap tasks.

## 7. Context and repository inspection — avoid repeated scans

At session start, load only:
1. This Master Guide.
2. The single active task file.
3. Relevant sections of the canonical specification, if needed.
4. Source and tests directly related to the task.
5. The latest concise handoff only if required.

Do not load the entire historical `HANDOFF.md`, every task file or the complete canonical specification by default.

Use targeted search and file inspection. Expand the inspection only when:
- dependencies or ownership are unclear;
- a test or build reveals a related issue;
- the implementation has changed since the previous evidence;
- a data-safety, security or architecture risk requires it;
- the active task explicitly requires a broader audit.

Reuse prior findings only when the underlying files and environment have not materially changed. State when evidence is historical.

## 8. Verification policy — three levels

**Never run an expensive operation merely because a small edit has finished.** Select verification based on risk, affected code, task acceptance criteria and changed dependencies.

### Level 1 — small isolated change
Examples: copy, label, icon, isolated style, local visual adjustment, small self-contained fix.

Required:
- Inspect the affected code.
- Review the diff.
- Run a targeted check only when it adds useful confidence.

Not automatic:
- Full regression suite.
- Full-project lint/typecheck/build.
- Accessibility/performance audit.
- Android build or APK.
- Catbox upload.

### Level 2 — feature or task completion
Examples: new feature, shared state changes, navigation, persistence, migrations, cross-screen relationships.

Required:
- Relevant automated tests.
- TypeScript/type checking when relevant to the stack and affected code.
- Relevant lint/build checks when required by acceptance criteria or affected modules.
- Review directly affected regression paths.
- Record exact commands and outcomes.

Not automatic:
- Entire manual regression matrix.
- APK build or upload.

### Level 3 — planned full regression or release checkpoint
Use only when:
- the active task explicitly is a full regression checkpoint (e.g. BQ-022, if confirmed in the live roadmap);
- a major milestone requires it and the user authorises it; or
- the user explicitly requests an APK/release operation.

Run the approved regression matrix, accessibility/performance, offline/persistence, security and build checks appropriate to the checkpoint. Do not blindly repeat a test whose relevant code and environment have not changed; reuse its recorded result and identify its date/revision. A release may require fresh end-to-end checks.

### Verification decision rules
- A test result is reusable only if the relevant code, test, configuration, dependencies and execution environment are unchanged.
- If uncertain whether prior evidence remains valid, run the narrowest check that resolves the uncertainty.
- Never delete tests, lower assertions, skip failures or alter test baselines merely to save resources.
- Never say “all tests passed” unless the full relevant suite actually ran and passed.
- Distinguish `NOT RUN`, `BLOCKED`, `FAILED`, `PASSED` and `HISTORICAL RESULT`.
- If a broad test is necessary due to a credible risk, explain the risk and scope before running it. Ask approval before unusually expensive operations not already authorised.

## 9. APK, Android build and Catbox are release-only

APK compilation, signing, packaging, installation verification and uploading to Catbox or another external host are release operations.

**Do not**:
- build an APK after every small edit;
- build an APK after every BQ task by default;
- upload an APK after every build or task;
- repeatedly rebuild an unchanged APK;
- claim an upload or artifact exists without verifying it.

Only perform these actions when the user explicitly requests/authorises an APK or release, or an approved release task specifically includes them.

For an authorised release:
1. Confirm target variant, version and signing configuration without exposing secrets.
2. Run required release-level verification.
3. Build the APK.
4. Verify that the artifact exists, has plausible size and is readable.
5. Verify package/version/build identity where possible.
6. Confirm the artifact corresponds to the intended source revision.
7. Upload only the verified artifact if Catbox upload is authorised.
8. Report exact outcome and actual link. Never invent a URL.

## 10. GitHub change management

- Inspect the working-tree diff before and after edits.
- Preserve unrelated user changes and AI Studio-generated changes.
- Do not push automatically.
- Do not commit automatically unless the user or active task explicitly authorises committing.
- Before a push, summarise the files and change purpose and request approval unless already explicitly authorised.
- Never force-push, reset, clean, discard or rewrite history without explicit approval.
- Keep commits/task changes logically scoped when commits are authorised.

## 11. Efficient reporting

Use this concise completion report:

```text
Task: BQ-XXX
Status: [one allowed status]
Implemented:
- ...

Files changed:
- ...

Verification:
- Command/check — PASSED / FAILED / NOT RUN / BLOCKED
- Exact relevant result

Risks / limitations:
- ...

Remaining work:
- ...

Git:
- Working-tree changes / push state (verified only)

Next action:
- One proposed action; wait for approval.
```

Do not repeat the entire project background or paste large logs unless requested. Include only relevant excerpts and point to saved artifacts.

## 12. Task status vocabulary

Use these statuses consistently:
- NOT STARTED
- IN PROGRESS
- BLOCKED
- IMPLEMENTED — NOT VERIFIED
- VERIFIED
- REGRESSION FOUND
- DEFERRED — APPROVED

A task is `VERIFIED` only when its acceptance criteria have been met and the required evidence is recorded. Documentation claims alone are not proof.

## 13. Checkpoint maintenance

After each completed task, update the `CURRENT PROJECT CHECKPOINT` section at the end of this file. Keep it concise. Do not rewrite permanent rules or the entire product specification during routine checkpoint updates.

Update only:
- current active task and status;
- newly completed/verified work;
- changed files or important diffs;
- tests actually run and their results;
- new bugs, blockers and decisions;
- Git working-tree/push state if verified;
- one next proposed action.

Preserve prior evidence in task-specific records or changelog where necessary. Do not turn this compact file into a giant historical handoff.

## 14. Stop conditions — ask before proceeding

Stop and ask the user when:
- scope is ambiguous or conflicts with an approved product decision;
- data deletion, destructive migration or irreversible change is proposed;
- a secret, privacy or external data-transfer concern appears;
- pending user changes may be overwritten;
- a push, release, APK build or external upload is not authorised;
- a task requires a major architecture/dependency change outside its approved scope;
- the actual repository state contradicts the checkpoint materially.

---

# PART III — PROJECT REFERENCE AND KNOWN BASELINE

## 15. Repository snapshot facts (not live verification)

The following facts were recorded from the user-provided repository ZIP and project documents on 2026-11-04. Recheck against the live workspace before relying on them for implementation or release.

- Repository: `mobinis/Self-care-and-life-changing-v3`.
- Screenshot showed Google AI Studio connected to `main` with **11 changed files ready to be pushed**. This was a screenshot observation, not a live inspection of those files.
- The ZIP did not contain `.git` metadata; commit history and actual Git status could not be verified from it.
- Snapshot stack: React 19, TypeScript, Vite, Tailwind CSS 4.
- Android integration appears Capacitor-based; package manifest included Capacitor 8 dependencies. Confirm exact installed versions before use.
- `package.json` version was `1.6.0`, while `PROJECT_STATUS.md` claimed app version `1.9.0`; reconcile before release.
- `PROJECT_STATUS.md` claimed storage schema v20 and dual-tier IndexedDB/LocalStorage; confirm actual implementation before touching persistence.
- `package.json` included scripts named `test`, `lint`, `build`, `cap:sync` and `cap:build`. Always inspect current scripts before running commands.
- Do not rely on old docs that refer to Capacitor 6 or other superseded versions without checking manifests/source.

## 16. Recorded task roadmap (snapshot only)

The supplied snapshot's `PROJECT_STATUS.md` recorded BQ-001 through BQ-021 as `VERIFIED`, BQ-022 as queued for full regression/accessibility/performance, and BQ-023 as queued for final polish/release documentation/handoff. Individual task records existed for BQ-001 through BQ-021 in that ZIP.

This is a **historical recorded status**, not independent verification. The live workspace may be ahead.

| Task | Snapshot description | Snapshot record |
|---|---|---|
| BQ-001 | Existing project audit and verified baseline | Recorded VERIFIED |
| BQ-002 | Feature register and regression baseline | Recorded VERIFIED |
| BQ-003 | GitHub docs and handoff | Recorded VERIFIED |
| BQ-004 | Architecture | Recorded VERIFIED |
| BQ-005 | Shared goals/skills/tasks/time-block relationship design | Recorded VERIFIED |
| BQ-006 | Migration design | Recorded VERIFIED |
| BQ-007 | Shared task/goal model | Recorded VERIFIED |
| BQ-008 | Quick Add | Recorded VERIFIED |
| BQ-009 | Time Blocking day | Recorded VERIFIED |
| BQ-010 | Week/agenda/backlog | Recorded VERIFIED |
| BQ-011 | Timeboxing/focus | Recorded VERIFIED |
| BQ-012 | Connect skills/habits/learning/roadmap | Recorded VERIFIED |
| BQ-013 | Connect Today/Growth/Reflect | Recorded VERIFIED |
| BQ-014 | Looks & Life Maxing structure | Recorded VERIFIED |
| BQ-015 | Fourteen domains | Recorded VERIFIED |
| BQ-016 | Transformation goals/actions/cycles | Recorded VERIFIED |
| BQ-017 | Time blocks to transformation | Recorded VERIFIED |
| BQ-018 | Extend analytics, preserve heatmaps | Recorded VERIFIED |
| BQ-019 | Charts | Recorded VERIFIED |
| BQ-020 | Weekly/monthly reviews | Recorded VERIFIED |
| BQ-021 | Backup/restore/export/privacy/offline | Recorded VERIFIED |
| BQ-022 | Full regression/accessibility/performance | Recorded QUEUED |
| BQ-023 | Final polish/release docs/handoff | Recorded QUEUED |
| BQ-024 | Not found in supplied ZIP roadmap/task records | Unknown; reconcile |

**Critical discrepancy:** The user has referenced BQ-024 and indicated work around BQ-022. The snapshot only documents BQ-001–BQ-023. Do not guess what BQ-024 means or assume BQ-022 is still next. Resolve against the live project records and recent task outputs.

## 17. Known documentation conflicts in the ZIP snapshot

- `HANDOFF.md` was approximately 142–146 KB, too large for routine session loading.
- `AI_HANDOFF.md` instructed the next session to run `tsc --noEmit` and `compile_applet` before concluding every turn; `compile_applet` was not listed in `package.json` scripts.
- `CONTRIBUTING.md` required `npm test`, `npm run lint` and `npm run build` for every task; this conflicts with the tiered verification policy.
- `PROJECT_STATUS.md` reported 100 passing tests in 13 suites, while other records referenced different test baselines (including 22 and 95). Treat all counts as historical until a planned regression checkpoint establishes the current baseline.
- Version and architecture details differ between documents. Check current manifests and source.
- BQ-022.md and BQ-023.md were absent from the supplied ZIP.
- No BQ-024 task record was identified in the supplied ZIP.

Do not mass-edit or delete historical documentation as part of an unrelated feature task. First reconcile and propose a documentation cleanup plan.

## 18. Required first action when adopting this guide

**This is a read-only reconciliation task. Do not implement application features yet.**

1. Confirm this file is present at the repository root as `BLOOMQUEST_MASTER_GUIDE.md`.
2. Inspect current `PROJECT_STATUS.md`, `ROADMAP.md`, relevant task records, latest dated handoff entry and any newer task outputs.
3. Inspect and classify the 11 pending changes shown in the user's AI Studio screenshot, if they are still pending. Do not push or discard them.
4. Determine the actual current BQ task and status using evidence.
5. Resolve whether BQ-022 is queued, in progress, implemented-not-verified, verified or blocked.
6. Find out whether BQ-023 and BQ-024 exist in the live workspace and identify their actual scope.
7. Reconcile the conflicting test baselines and old automatic build instructions.
8. Report concise findings, evidence, blockers and exactly one recommended next action.

During this reconciliation:
- Do not run the full regression suite.
- Do not compile an APK.
- Do not upload to Catbox.
- Do not push or commit.
- Do not alter application code.
- Do not overwrite the user's pending changes.

---

# PART IV — CURRENT PROJECT CHECKPOINT
*(Update this section after each task. Keep it short and evidence-based.)*

## 19. Current known state

**Checkpoint date:** 2026-11-04  
**Active task:** Section 13 Portable Continuation & Cross-Account Handoff (`VERIFIED`).  
**Milestones completed:** Milestones 1 through 14 `COMPLETE & VERIFIED`.  
- Milestones 1–8: Canonical 23 tasks BQ-001 through BQ-023.
- Milestone 9: Shared Data Architecture & Schema v21 Migration.
- Milestone 10: Advanced Reminders, Sounds & Multi-Quiet Hours.
- Milestone 11: Deep Learning Engine & SM-2 Graphs with Prerequisite Gating.
- Milestone 12: Things I Want To Do (Explorations / Bucket List vs Learning).
- Milestone 13: Time Block Multi-Task Stacking & Overlap Detection.
- Milestone 14: Cumulative Compounding Analytics & Privacy Audit.
**Storage version:** Schema v21 (`STORAGE_VERSION = 21`).  
**Automated test baseline:** 138/138 tests passing across 20 test suites (`npm test`).  
**TypeScript check:** 0 errors / 0 warnings (`tsc --noEmit`).  
**Production build:** Clean compilation succeeded (`npm run build`).  
**Section 13 compliance:** Portable, self-contained handoff with copy-paste prompt maintained in `/HANDOFF.md`.  
**Next recommended action:** Proceed with Chunk 3 (Release Readiness & Final Distribution Packaging).

## 20. Evidence and limitations

This checkpoint reflects real repository evidence:
- Executed `npm test`: 138/138 automated unit tests passed across 20 suites in ~1.9s.
- Executed `npx tsc --noEmit`: 0 errors / 0 warnings.
- Executed `compile_applet`: Clean Vite production build succeeded.
- Verified dual-tier local storage (IndexedDB + LocalStorage fallback) with zero remote telemetry bytes.
- Appended Section 13 to master specification and established `/HANDOFF.md` as the portable cross-session handoff.
- Confirmed no unapproved Git push, commit, APK build, or external uploads occurred.

---

**End of Master Guide.**
