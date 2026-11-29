# Cross-Session AI Handoff Protocol

## Purpose

This document is the continuity contract for every AI session working on the BloomQuest/Cairn repository. It is designed for work across multiple sessions, accounts, models, and Google AI Studio conversations.

A single prompt cannot guarantee perfect memory across accounts. The reliable method is to keep the project state in durable files, require every session to read them, require every session to update them, and require every change to be proven by Git, tests, hashes, and explicit status labels.

This protocol is more important than any individual AI's memory.

## Canonical repository

Repository:

```text
https://github.com/mobinis/Self-care-and-life-changing-v3.git
```

The AI MUST inspect the actual current repository state. It MUST NOT assume that the original audited commit is still the current state.

Original read-only audit commit:

```text
4acb002a7d874002e47889840411d3874b7ab7e8
```

The current commit, branch, status, diff, and remote state MUST be captured at the beginning of every session.

## Required canonical continuity files

The following files should be kept in the repository or in a separately preserved project-context folder:

```text
AI_PROJECT_CONTRACT.md
AI_CURRENT_STATE.md
AI_CHANGE_LEDGER.md
AI_DECISION_LOG.md
AI_BLOCKERS_AND_UNKNOWNs.md
AI_PROTECTED_BOUNDARIES.md
AI_TEST_EVIDENCE.md
AI_FILE_OWNERSHIP_MAP.md
AI_CLEANUP_INVENTORY.md
AI_PLUGIN_PLATFORM_SPEC.md
AI_SESSION_LOGS/
```

If these files do not exist yet, the AI must create a proposal for them but must not silently create or modify them during a read-only audit.

The files have different roles:

- `AI_PROJECT_CONTRACT.md`: permanent user requirements and non-negotiable safety rules.
- `AI_CURRENT_STATE.md`: the latest verified snapshot of branch, commit, versions, build paths, and repository condition.
- `AI_CHANGE_LEDGER.md`: every edit, command, file change, build, APK, hash, and rollback action.
- `AI_DECISION_LOG.md`: decisions explicitly approved by the user, with date and scope.
- `AI_BLOCKERS_AND_UNKNOWNs.md`: unresolved matters that must not be guessed.
- `AI_PROTECTED_BOUNDARIES.md`: alarms, data, persistence, backup, migrations, identity, signing, and other protected areas.
- `AI_TEST_EVIDENCE.md`: exact commands, environment, outputs, hashes, and what was not tested.
- `AI_FILE_OWNERSHIP_MAP.md`: canonical, historical, generated, legacy, and unknown files.
- `AI_CLEANUP_INVENTORY.md`: cleanup candidates and evidence before any deletion.
- `AI_PLUGIN_PLATFORM_SPEC.md`: the approved plugin architecture and its blocked decisions.
- `AI_SESSION_LOGS/`: one append-only report per AI session.

## Permanent project contract

Every AI must follow these rules:

1. Preserve the current app as the base.
2. Do not rewrite the app from scratch.
3. Do not claim a feature exists without source or test evidence.
4. Do not guess. Use `UNKNOWN` or `BLOCKED`.
5. Do not confuse documentation claims with current source facts.
6. Do not call static variants plugins.
7. Do not execute arbitrary imported Kotlin, Java, JavaScript, APK, DEX, JAR, native library, or unrestricted WebView code inside the APK.
8. Offline plugins must be treated as data packages until a reviewed declarative runtime exists.
9. Do not casually alter alarms, reminders, AlarmManager, direct-boot storage, receivers, foreground ringing services, full-screen alarm activities, notification channels, exact-alarm policy, watchdogs, or alarm state machines.
10. Do not directly expose Room, DataStore, the canonical state vault, `state.ev`, PIN data, journal data, or host alarm tables to plugins.
11. Do not delete, move, rename, archive, or consolidate files without an approved inventory and explicit approval.
12. Do not press Sync, commit, push, publish, or distribute an APK without explicit approval for that action.
13. Do not call an APK production-ready when phone tests, release-runtime tests, signing continuity, or download verification are missing.
14. Do not report a test as passed if it was blocked by missing dependencies, Android SDK, device, credentials, network, or timeout.
15. Every session must leave a durable handoff report.

## Current recovery situation

A previous AI session appears to have made edits after a read-only audit. The pasted action history reported edits to native source, Gradle/build configuration, tests, APK/download metadata, and documentation. It also reported a new build number and APKs.

This situation is NOT yet accepted as correct.

The next action is a forensic review, not cleanup and not plugin implementation.

The prior audit was based on commit `4acb002a7d874002e47889840411d3874b7ab7e8`, where the current native source metadata was:

```text
applicationId = io.github.mobinis.cairn
namespace = com.selfcarehero.nativeapp
versionCode = 35
versionName = 3.5.0
minSdk = 26
compileSdk = 36
targetSdk = 36
```

The pasted response claimed a later build with `versionCode = 36`. This must be verified from the current repository, not trusted from the response.

The pasted response also reported the following issues, which require independent verification:

- release signing key generated under `/tmp`;
- release APK built with R8 but not runtime-tested on a device;
- no physical phone tests;
- Gofile download-back not verified;
- stale ZIP archives and duplicate APKs in `public/downloads/`;
- truncated download mirror labels;
- stale or incomplete cohesion metrics;
- failing or blocked device-reality audit;
- packaging script writing into legacy `app/src/main/assets/web`;
- missing `native/app/schemas/1.json`;
- lint warnings despite a claim of zero lint errors;
- no Android instrumentation tests.

These are `REPORTED`, not automatically confirmed.

## Session-start protocol

Every AI session MUST begin by sending or following this exact instruction:

```text
You are continuing a multi-session repository task. Do not rely on conversation memory.

First read every available continuity file:
- AI_PROJECT_CONTRACT.md
- AI_CURRENT_STATE.md
- AI_CHANGE_LEDGER.md
- AI_DECISION_LOG.md
- AI_BLOCKERS_AND_UNKNOWNs.md
- AI_PROTECTED_BOUNDARIES.md
- AI_TEST_EVIDENCE.md
- AI_FILE_OWNERSHIP_MAP.md
- AI_CLEANUP_INVENTORY.md
- AI_PLUGIN_PLATFORM_SPEC.md
- the latest files in AI_SESSION_LOGS/

Then inspect the actual repository before making any claim.

Before any edit, report:
1. current branch;
2. current commit;
3. remote and whether the workspace is ahead/behind;
4. git status --short;
5. git diff --stat;
6. untracked files;
7. current app identity and version;
8. current build and signing state;
9. current known blockers;
10. the exact task stage.

Do not modify anything until the current state is reconciled with the continuity files.
If the files and source disagree, source and command output win for current facts, while the disagreement must be logged.
```

## Stage gate protocol

The AI MUST identify exactly one current stage:

```text
S0 — Context loading and state reconciliation
S1 — Read-only repository audit
S2 — Requirements traceability verification
S3 — Plugin specification feasibility review
S4 — Forensic review of already-made changes
S5 — Cleanup inventory, read-only
S6 — Cleanup implementation, approved batch only
S7 — Cleanup regression verification
S8 — Plugin Phase 0 planning
S9 — Plugin Phase 0 implementation
S10 — Plugin runtime implementation
S11 — Visual builder implementation
S12 — Release/device verification
```

The AI MUST NOT jump stages because a previous message requested a final APK or a quick fix. The current stage is determined by verified repository state and explicit user approval.

Current required stage after the pasted response:

```text
S4 — Forensic review of already-made changes
```

The AI must not proceed to S5 cleanup until S4 is complete and accepted.

## Forensic review protocol

Before accepting any previous AI edits, the AI must inspect:

```text
git status --short
git diff --stat
git diff --name-status
git diff -- native/app/build.gradle.kts
 git diff -- native/app/src/main
 git diff -- native/app/src/test
 git diff -- scripts
 git diff -- public/downloads
 git diff -- docs
```

It must identify whether changes are:

- requested and safe;
- unrequested but harmless;
- behavior-changing;
- alarm-sensitive;
- data-sensitive;
- release-sensitive;
- documentation-only;
- generated artifacts;
- stale or misleading claims;
- impossible to verify in the current environment.

No file may be called unnecessary solely because it is old, large, duplicated by name, or not recently edited.

## Cleanup protocol

Cleanup has two separate stages:

### S5 — Inventory only

Produce `AI_CLEANUP_INVENTORY.md`. Do not modify files.

For each candidate record:

- path;
- tracked/untracked status;
- category;
- all references;
- CI/build usage;
- release provenance;
- migration relevance;
- duplicate relationship;
- risk if removed;
- rollback method;
- proposed action;
- confidence;
- required approval.

Allowed proposed actions:

```text
PRESERVE
RECONCILE
CONSOLIDATE
ARCHIVE
REMOVE
BLOCKED
```

### S6 — Approved batch only

The user must approve an exact list or category. The AI must show the exact paths immediately before acting. One batch should contain only one type of operation, such as generated temporary files or historical documentation archival.

### S7 — Verification

After each batch, the AI must report:

- Git diff and status;
- every deleted/moved/modified file;
- changed tree;
- reference search results;
- web test/typecheck/build status;
- alarm-lock status;
- native test/lint/build status;
- device-test status;
- signing and APK status;
- rollback procedure.

## Plugin platform stage gates

The plugin platform must be implemented in this order:

1. Host compatibility profile and source-of-truth metadata.
2. Package parser and `.bloomplugin` manifest validator.
3. Plugin registry and lifecycle state machine.
4. Isolated plugin storage.
5. Pure declarative graph interpreter with no host writes.
6. Resource quotas, cancellation, quarantine, and rollback.
7. One host-owned UI slot.
8. Read-only host selectors.
9. Narrow, idempotent host commands.
10. Optional notification/media capabilities.
11. Separate alarm capability security review.
12. Visual drag-and-drop editor using the same graph schema.
13. Sanitized AI context export.

No visual builder should be implemented before the graph schema and interpreter are tested. No alarm capability should be implemented as part of the first runtime milestone.

## Status vocabulary

Every factual statement must use one of these labels:

```text
CONFIRMED — directly proven by current source or command output.
REPORTED — claimed by a previous AI but not independently verified.
DOCUMENTED-CONFLICT — documentation disagrees with current source.
BLOCKED — verification could not run because of environment or missing prerequisite.
UNKNOWN — insufficient evidence.
PROPOSED — design suggestion, not current functionality.
FORBIDDEN — disallowed by the project contract.
```

Never replace `BLOCKED`, `UNKNOWN`, or `REPORTED` with `PASS` or `CONFIRMED` to make a report look complete.

## Session-close protocol

Before ending a session, the AI must create or update a session report at:

```text
AI_SESSION_LOGS/YYYY-MM-DD_HHMM_<short-purpose>.md
```

The report must contain:

```markdown
# Session report

## Identity
- AI/model:
- account/session label:
- date/time/timezone:
- repository URL:
- branch:
- starting commit:
- ending commit:

## Stage
- stage at start:
- stage at end:
- user approval received:

## Actions taken
- commands run:
- files read:
- files modified:
- files added:
- files deleted:
- files moved:
- commits created:
- pushes performed:
- external uploads:

## Evidence
- tests passed:
- tests failed:
- tests blocked:
- build results:
- APK paths, sizes, hashes:
- signing certificate fingerprint:
- device results:

## Decisions
- decisions made:
- decisions not made:
- user decisions needed:

## Risks and mistakes
- mistakes:
- incomplete work:
- possible regressions:
- rollback method:

## Exact next action
- one next action only:
- prohibited actions until then:
```

The AI must not end with a vague statement such as “continue later.” It must name the exact next action and the exact files another AI must read.

## Cross-account transfer message

When starting a new Google AI Studio account, paste this compact message first, then attach the continuity files:

```text
This is a multi-session continuation. Do not rely on prior chat memory.

The attached continuity files are the source of truth for project history, decisions, blockers, protected boundaries, tests, and current state. Read them all before acting.

The repository is an existing BloomQuest/Cairn app. Preserve it as the base. Do not rewrite it. Do not guess. Do not delete, modify, commit, push, sync, publish, or build a distributable APK until the current stage and approval gate are confirmed.

Use the status vocabulary CONFIRMED, REPORTED, DOCUMENTED-CONFLICT, BLOCKED, UNKNOWN, PROPOSED, and FORBIDDEN exactly.

First reconcile the continuity files with the actual repository and report branch, commit, status, diff, current version, signing state, tests, blockers, and stage. If anything differs, stop and report the difference.
```

## AI mistakes that must be recorded

Every mistake must be added to `AI_CHANGE_LEDGER.md`, even if corrected immediately. Examples:

- edited during a read-only stage;
- changed executable mode on a tracked file;
- built from the wrong working directory;
- ran tests without dependencies;
- claimed source failure when dependencies were absent;
- claimed native success without Android SDK;
- generated a temporary signing key;
- uploaded an APK without download-back verification;
- changed version identity without approval;
- modified alarm code without alarm-lock evidence;
- deleted artifacts without provenance review;
- treated stale documentation as current truth;
- failed to update the handoff report.

## Absolute final rule

Continuity is not established by the AI saying it remembers. Continuity is established only when the next AI:

1. reads the durable files;
2. confirms the actual repository state;
3. reproduces the current facts;
4. identifies differences;
5. obeys the stage gate;
6. records its work;
7. leaves a complete handoff for the next session.
