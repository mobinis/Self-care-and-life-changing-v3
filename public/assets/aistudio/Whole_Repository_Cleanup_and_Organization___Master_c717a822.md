# Whole Repository Cleanup and Organization — Master Instruction

## Mission

Clean, organize, reconcile, and stabilize the existing BloomQuest/Cairn repository in one controlled cleanup operation before any remodeling or plugin-platform implementation begins.

This is a cleanup and organization task. It is not a plugin implementation task. It is not a full rewrite. It is not permission to redesign app behavior.

The current application must remain the base.

The cleanup must remove proven clutter, organize documentation, identify legacy areas, reconcile contradictions, and establish a reliable clean baseline without breaking alarms, reminders, data, migrations, backups, builds, tests, or current app behavior.

## Repository

```text
https://github.com/mobinis/Self-care-and-life-changing-v3.git
```

Original audited commit:

```text
4acb002a7d874002e47889840411d3874b7ab7e8
```

The original audit is historical evidence only. Before doing anything, inspect the actual current workspace. If the current workspace differs from the original commit, record the difference and review it before cleanup.

## Important permission

This document authorizes one complete cleanup workflow, but not blind deletion.

The AI may perform the safe cleanup actions explicitly defined below after documenting evidence. The AI must not delete or restructure uncertain, protected, or behavior-affecting files merely because they appear old, duplicated, large, or inconvenient.

The AI must complete internal checkpoints after each cleanup category. It does not need to ask for separate approval for every safe category, but it must stop before any `BLOCKED` or `NEEDS DECISION` action.

## Absolute prohibitions

The AI MUST NOT:

- rewrite the application from scratch;
- redesign current features during cleanup;
- implement plugins;
- implement `.bloomplugin` loading;
- implement a graph interpreter;
- implement drag-and-drop behavior creation;
- modify alarm behavior;
- modify direct-boot behavior;
- modify AlarmManager routing;
- modify alarm receivers;
- modify foreground ringing services;
- modify HardAlarmActivity;
- modify notification channels;
- modify exact-alarm permission policy;
- modify watchdog workers;
- modify alarm state machines;
- modify the native reminder bridge;
- modify canonical user-data ownership;
- modify `state.ev` semantics;
- modify Room schema or migrations;
- modify DataStore ownership;
- modify backup/import semantics;
- modify PIN security;
- change package ID, namespace, version identity, or signing policy;
- silently change package manager or lockfile policy;
- delete historical evidence without preserving it in an archive/index;
- delete a file based only on its name, age, size, or apparent duplication;
- commit, push, publish, press Sync, or upload an APK unless explicitly authorized in this instruction or by the user during the task;
- claim tests passed when they were blocked, skipped, or not run;
- claim a release APK is production-ready without required device and signing evidence.

## Required status vocabulary

Use these labels for every important finding:

```text
CONFIRMED — directly proven by current source or command output.
REPORTED — claimed by an older document or previous AI but not independently verified.
DOCUMENTED-CONFLICT — documentation contradicts current source.
BLOCKED — verification could not run because of missing environment or prerequisite.
UNKNOWN — insufficient evidence.
PROPOSED — recommendation, not current fact.
NEEDS DECISION — requires explicit product or release-owner choice.
PROTECTED — must not be changed during this cleanup.
```

Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `PASS` or `CONFIRMED`.

# Part 1 — Capture the starting state

Before changing anything, record:

1. branch;
2. HEAD commit and commit date;
3. remote URL and ahead/behind status;
4. `git status --short`;
5. `git diff --stat`;
6. complete modified/added/deleted/untracked list;
7. whether any changes are already committed or pushed;
8. current application ID;
9. current namespace;
10. current version code and version name;
11. min/compile/target SDK values;
12. maintained web root;
13. maintained Android root;
14. legacy Android roots;
15. package manager and lockfiles;
16. current CI workflows;
17. signing configuration and release keystore location;
18. APKs and ZIPs present locally;
19. current tests and known blockers;
20. current source/build environment.

Save this snapshot before cleanup in:

```text
AI_CLEANUP_START_STATE.md
```

If this file already exists, create a timestamped version instead of silently overwriting it.

# Part 2 — Read the current continuity material

Read all available continuity and audit material before cleanup, including:

- `AI_PROJECT_CONTRACT.md`;
- `AI_CURRENT_STATE.md`;
- `AI_CHANGE_LEDGER.md`;
- `AI_DECISION_LOG.md`;
- `AI_BLOCKERS_AND_UNKNOWNs.md`;
- `AI_PROTECTED_BOUNDARIES.md`;
- `AI_TEST_EVIDENCE.md`;
- `AI_FILE_OWNERSHIP_MAP.md`;
- `AI_CLEANUP_INVENTORY.md`;
- `AI_PLUGIN_PLATFORM_SPEC.md`;
- the latest session handoff;
- current architecture documents;
- current testing and release documents.

If these files do not exist, state that fact and use the repository source as the current evidence. Do not invent missing continuity files.

# Part 3 — Build the complete inventory

Inspect all of the following:

```text
android/
app/
native/
src/
tests/
scripts/
docs/
public/
build_apk_tmp/
dev-dist/
root ZIP files
APK files
screenshots
extracted prompts
assets
Firebase/configuration files
old handoffs
stale architecture documents
stale testing documents
stale release documents
session logs
old build scripts
CI workflows
migration files
backup/import files
alarm and direct-boot files
package manifests
lockfiles
```

Search all references before changing any candidate:

- source imports;
- script references;
- CI references;
- Gradle references;
- npm/Bun/Vite references;
- documentation links;
- release links;
- download manifests;
- migration references;
- backup/import references;
- archive/package scripts;
- GitHub workflow references.

For every candidate file or directory, record:

- path;
- tracked/untracked status;
- size;
- classification;
- current purpose;
- source references;
- test references;
- CI references;
- build-script references;
- release references;
- migration relevance;
- backup/import relevance;
- alarm/data relevance;
- historical evidence;
- duplicate relationship;
- proposed action;
- risk;
- rollback method;
- confidence;
- exact evidence.

Use only these action classifications:

```text
PRESERVE
RECONCILE
CONSOLIDATE
ARCHIVE
REMOVE
BLOCKED
NEEDS DECISION
```

Save the completed inventory as:

```text
AI_CLEANUP_INVENTORY.md
```

# Part 4 — Protected areas

The following are protected during this cleanup unless a separate explicit source-change approval is given:

## Native alarm protection

```text
native/app/src/main/java/com/selfcarehero/nativeapp/alarms/
native/app/src/main/AndroidManifest.xml
src/services/nativeReminderBridge.ts
scripts/verify-alarm-lock.mjs
```

Also protect all files that implement:

- AlarmManager scheduling;
- direct-boot storage;
- boot receivers;
- alarm receivers;
- foreground ringing;
- full-screen alarm UI;
- notification channels;
- watchdog workers;
- alarm event diagnostics;
- permission policy;
- alarm instance state transitions.

## Data and persistence protection

Protect:

```text
src/types/index.ts
src/services/storagePersistence.ts
native/app/src/main/java/com/selfcarehero/nativeapp/data/
native/app/src/main/java/com/selfcarehero/nativeapp/domain/
```

Also protect:

- Room entities and DAOs;
- Room migrations;
- schemas;
- DataStore;
- encrypted journal/data code;
- backup/import code;
- `state.ev` semantics;
- canonical AppState migrations;
- PIN and biometric security;
- user-data conversion logic.

## Build/test protection

Protect current CI, tests, build identity, package IDs, namespaces, Gradle configuration, and release configuration unless the inventory proves a documentation-only or generated-artifact correction.

# Part 5 — Allowed cleanup actions

The AI may perform the following actions when evidence is confirmed.

## A. Documentation reconciliation

Create or update a small set of canonical current documents, such as:

```text
docs/CURRENT_ARCHITECTURE.md
docs/CURRENT_TESTING.md
docs/CURRENT_ANDROID_RELEASE.md
docs/CURRENT_ALARM_SAFETY.md
docs/CURRENT_DATA_AND_MIGRATIONS.md
docs/CURRENT_REPOSITORY_STRUCTURE.md
docs/CURRENT_KNOWN_LIMITATIONS.md
```

Use the actual current source and command output as truth.

Preserve useful historical information, but label old claims clearly:

```text
HISTORICAL — not current source of truth
DOCUMENTED-CONFLICT — differs from current source
UNVERIFIED — reported but not reproduced
```

Do not silently delete information while consolidating.

Create a documentation index:

```text
docs/README.md
```

The index must identify:

- canonical current documents;
- historical documents;
- session logs;
- generated release artifacts;
- protected source areas;
- known blockers.

## B. Historical archiving

Historical documents may be moved only when:

- the inventory identifies them as historical;
- their content is preserved exactly;
- references are updated where appropriate;
- an archive index records the original path;
- the move does not affect source, tests, CI, migrations, or build scripts.

Use an archive area such as:

```text
docs/archive/
```

Create:

```text
docs/archive/INDEX.md
```

The index must include:

- original path;
- archived path;
- historical version/date;
- purpose;
- reason it is not canonical;
- replacement document if one exists.

## C. Generated-artifact cleanup

Generated or reproducible artifacts may be removed only when all of these are confirmed:

- not required by CI;
- not referenced by build scripts;
- not required by runtime;
- not required for migration;
- not required for backup/import;
- not the only copy of release evidence;
- not needed to reproduce a documented release;
- not a user-provided asset;
- not historical evidence that must be preserved.

Before removal, record:

- exact path;
- hash;
- size;
- why reproducible;
- how to recreate;
- rollback source or archive location.

## D. Duplicate documentation consolidation

When two documents overlap, consolidate only into an identified canonical document. Preserve unique facts. Mark conflicting facts instead of choosing silently.

Produce a before/after map:

| Previous file | Canonical destination | Unique content preserved | Historical content preserved | Action |
|---|---|---|---|---|

Do not consolidate source code merely because two files look similar.

## E. Legacy-root organization

The audit identified these roots as potentially different generations:

```text
android/ — legacy Capacitor/WebView area
app/ — older Kotlin/Compose/WebView-host area
native/ — current pure Kotlin/Compose direction
```

Do not automatically merge or delete these roots.

For each root, prove:

- whether CI references it;
- whether release scripts reference it;
- whether source imports it;
- whether documentation references it;
- whether it contains migration/release evidence;
- whether it can be archived safely;
- whether removing it changes any current workflow.

If uncertain, classify `NEEDS DECISION` and preserve it.

# Part 6 — One-go cleanup execution order

Execute the cleanup in this order, recording an internal checkpoint after each phase.

## Cleanup Phase 1 — Documentation source of truth

- create/update canonical current documentation;
- label stale claims;
- add documentation index;
- do not delete historical files yet.

Checkpoint:

- show changed documentation files;
- run link/reference checks;
- verify no source files changed;
- verify no protected files changed.

## Cleanup Phase 2 — Historical archive

- move only inventory-approved historical documents;
- preserve content exactly;
- create archive index;
- update safe documentation links only.

Checkpoint:

- show every moved file;
- verify content hashes before/after;
- verify source/build/test references;
- verify no protected files changed.

## Cleanup Phase 3 — Generated artifact removal

- remove only inventory-approved reproducible junk;
- preserve release evidence;
- preserve user assets;
- preserve required public downloads.

Checkpoint:

- show every deleted file;
- show recreation instructions;
- search all references;
- run affected tests/build checks.

## Cleanup Phase 4 — Legacy-root status organization

Do not physically move or delete `android/`, `app/`, or `native/` unless the inventory proves the action is safe and no decision is required.

Safe actions may include documentation labels or root README files that do not change build behavior.

Physical root archival or removal is `NEEDS DECISION` unless all dependency and provenance evidence is conclusive.

## Cleanup Phase 5 — Final organization report

Create or update:

```text
AI_CURRENT_STATE.md
AI_FILE_OWNERSHIP_MAP.md
AI_TEST_EVIDENCE.md
AI_CHANGE_LEDGER.md
AI_BLOCKERS_AND_UNKNOWNs.md
AI_CLEANUP_FINAL_REPORT.md
```

The final report must include:

- starting commit;
- ending commit;
- all changed paths;
- all moved paths;
- all deleted paths;
- documentation map;
- archive map;
- maintained roots;
- legacy roots;
- generated artifacts removed;
- protected files unchanged;
- tests run;
- tests passed;
- tests failed;
- tests blocked;
- remaining contradictions;
- remaining decisions;
- rollback plan.

# Part 7 — Required verification

After cleanup, run the approved package-manager workflow. Do not silently switch package managers.

Run and report separately:

## Repository

```text
git status --short
git diff --stat
git diff --name-status
git diff --check
```

## Reference checks

Search for:

- references to archived paths;
- references to removed generated files;
- references to old build roots;
- references to stale version claims;
- references to disabled workflows;
- broken documentation links;
- package manager commands inconsistent with the chosen lockfile.

## Web

Run the repository-approved commands for:

- dependency installation;
- tests;
- typecheck/lint;
- build;
- alarm-lock verification.

If dependencies or lockfiles prevent execution, report `BLOCKED`.

## Native

Run the repository-approved commands for:

- unit tests;
- lint;
- debug build;
- release build if signing is valid;
- Room schema/migration tests;
- backup/import tests.

If JDK, Android SDK, device, or signing prerequisites are absent, report `BLOCKED`.

## Device/release

Do not claim device verification unless a real device was used. Clearly separate:

- JVM/Robolectric tests;
- instrumentation tests;
- emulator tests;
- physical-device tests;
- release-runtime tests;
- debug-runtime tests.

Do not claim an APK update is safe unless signing continuity and upgrade installation were tested.

# Part 8 — Rollback

Before cleanup, preserve a recovery point using the repository's approved workflow. Do not rewrite public history or force-push.

For every cleanup phase, record:

- starting commit;
- exact changed paths;
- exact moved paths;
- exact deleted paths;
- restoration command or source;
- expected verification after restoration.

If any test, reference check, build, migration, alarm-lock check, or documentation check regresses:

1. stop;
2. report the first failure;
3. do not perform unrelated fixes;
4. restore the affected cleanup batch;
5. rerun the affected checks;
6. record the incident in `AI_CHANGE_LEDGER.md`.

# Part 9 — Completion criteria

The cleanup is complete only when:

- current canonical documents are identified;
- stale documents are labeled or archived;
- generated junk is removed only with evidence;
- legacy roots are classified;
- all protected areas are unchanged;
- references to moved/removed files are handled;
- current package-manager policy is documented;
- test/build blockers are honestly listed;
- no alarm behavior was changed;
- no user-data behavior was changed;
- no migration behavior was changed;
- no backup/import behavior was changed;
- no app identity/signing behavior was changed;
- final Git state is recorded;
- rollback is documented;
- a clean baseline report exists.

A clean repository does not mean every historical file must be deleted. It means the repository clearly distinguishes current source, protected source, historical evidence, generated artifacts, legacy roots, and unresolved decisions.

# Part 10 — What happens after cleanup

Do not start remodeling in the same cleanup operation.

After cleanup, stop and produce a clean-baseline report. Remodeling begins only in a separate stage after the user reviews that report.

The future order is:

```text
CLEANUP COMPLETE
        ↓
Clean baseline review
        ↓
Remodeling requirements and information architecture
        ↓
Time Blocking redesign
        ↓
Today/navigation redesign
        ↓
Feynman Recall improvements
        ↓
Mind Map redesign
        ↓
Life Systems refinement
        ↓
UI cohesion/accessibility/parity
        ↓
Regression and device verification
        ↓
Plugin Phase 0
        ↓
Plugin runtime phases
```

Do not use cleanup as an excuse to redesign features.
Do not use remodeling as an excuse to introduce plugins.
Do not use plugin work as an excuse to rewrite the host app.

# Final session report requirement

At the end of the operation, create:

```text
AI_SESSION_LOGS/YYYY-MM-DD_HHMM_repository-cleanup.md
```

It must record:

- AI/model/account;
- start and end times;
- starting and ending commit;
- branch;
- every command used;
- every file read;
- every file modified;
- every file moved;
- every file deleted;
- every test result;
- every blocker;
- every contradiction;
- every mistake;
- every rollback concern;
- exact clean-baseline status;
- exact next action.

The next action after this document is completed is **not plugin implementation**. It is clean-baseline review followed by a separate remodeling plan.
