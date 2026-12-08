# Next-Session Coordination Prompt — Visual Builder Phase 3c and Full Builder Roadmap

Read this entire prompt before doing anything.

The task is continuing Cairn/BloomQuest plugin-platform and visual-builder work across sessions and AI accounts. Do not restart the project, rebuild the app from scratch, or assume previous AI claims are true.

The existing Cairn app remains the base. The target is a real native Android application with a full visual builder that supports both:

1. phone-friendly drag-and-drop editing; and
2. complete non-drag outline/list/form editing.

Both editing modes must use one authoritative model shared by validation, simulation, native interpretation, preview parity, AI draft import, and `.bloomplugin` export.

The long-term builder must support more than small check-in cards. It must eventually support substantial multi-screen local hubs, journals, Second Brain notes, host-surface contributions, themes, fonts, animations, audio packs, and carefully controlled host-mediated features such as ringtone selection or watch/dial previews. Do not claim those later capabilities exist until their native host contracts are implemented and tested.

---

## 1. Read these files and repository rules first

Inspect the actual repository before editing. Read the current versions of these files if they exist:

```text
AI_CORE_OPERATING_RULES.md
AI_PROJECT_CONTRACT.md
AI_PROTECTED_BOUNDARIES.md
docs/BLOOMPLUGIN_PROGRESS.md
docs/UI_PARITY_LEDGER.md
docs/plugin-context/CONTEXT_MANIFEST.json
docs/plugin-context/HOST_COMPATIBILITY_PROFILE.json
docs/plugin-context/STORAGE_CONTRACT.md
docs/plugin-context/TEST_FIXTURE_FORMAT.md
docs/plugin-context/KNOWN_LIMITATIONS.md
docs/plugin-context/CHANGELOG.md
BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md
FULL_VISUAL_BUILDER_ARCHITECTURAL_BLUEPRINT.md
```

If a file is missing, report `MISSING`; do not invent it.

Inspect the actual checkout path, branch, HEAD, working tree, native source roots, Gradle modules, tests, samples, docs, and build scripts. Do not assume that a path from a prior report is correct.

---

## 2. Current reported status — verify before trusting

The previous report claimed the following was written on disk:

### Reported Phase 2c — storage isolation and orphan data

- `PluginTextSanitizer` with NFC normalization, control/NUL/zero-width stripping, and CSV formula-prefix neutralization;
- `PluginDataTransferManager` with strict schema validation, duplicate-key rejection, host-ID rejection, duplicate-idempotency rejection, quota checks, staged preview/commit restore, and re-link gating;
- `IsolatedPluginStore` snapshots, retained data, orphan scanning, export, confirmed orphan deletion, and validated re-link;
- Plugins UI and `SanctuaryViewModel` wiring for orphaned-data alerts, export, re-link preview, and delete confirmation.

### Reported Phase 2d — state machine and cooperative interpreter

- `PluginScreenPhase` states;
- `PluginScreenStateMachine`;
- `PluginSlotRenderer` for `approved.plugin.detail`;
- cooperative cancellation;
- text sanitization;
- disabled-plugin skip behavior;
- execution error tracking and quarantine state.

### Reported Phase 2e — lifecycle and rollback

- lifecycle states and transitions;
- transactional activation;
- smoke-test gate;
- forward-safe migration;
- downgrade-blocked retention;
- package/storage rollback snapshots;
- repeated-failure auto-quarantine;
- quarantine recovery after re-validation.

### Reported Phase 2f — offline conformance runner

- package test runner;
- Daily Calm fixtures;
- tests #36–#46;
- context-pack synchronization.

### Reported Phase 3a — context export

- native context generator;
- redaction checks;
- 19 context sections;
- live registries and validator error catalog;
- wanted-feature availability table;
- export preview and SAF save;
- optional prompt box;
- optional installed metadata and single-plugin package attachments;
- tests #47–#50.

### Reported Phase 3b — AI draft import

- `.bloomdraft.json` and pasted JSON import;
- text-only normalization;
- duplicate-key/path/size/security validation;
- local SHA-256 calculation;
- `LOCAL_UNSIGNED` status;
- stale-context warning;
- pre-stage capability/data summary;
- copyable errors;
- tests #51–#55.

### Reported protected-boundary status

The previous report claimed:

```text
npm run verify:alarm-lock: PASS, 7/7
21/21 protected native files byte-identical to baseline
```

It also claimed that native tests, lint, APK assembly, APK verification, device/emulator checks, alarm checks, Direct Boot checks, and Fresh-AI verification were still `NOT_RUN` or `BLOCKED` because JDK 17, Android SDK 36, Gradle, adb, apksigner, Git/signing files, and `.local-signing/` were absent.

Verify all of this. Do not repeat it as fact without checking the current checkout and command output.

---

## 3. Phase 1 of this session — read-only verification

Before source edits, report:

```text
Repository path:
Branch:
HEAD:
Working tree:
Application ID:
Namespace:
Version name/code:
Room schema version:
JSON/web STORAGE_VERSION if present:

JDK:
Android SDK:
Gradle wrapper:
adb:
apksigner:
signing configuration:

Phase 2c files:
Phase 2d files:
Phase 2e files:
Phase 2f files:
Phase 3a files:
Phase 3b files:
Phase 3c files already present:

Native tests:
Lint:
APK build:
Device/emulator:
Fresh-AI verification:
Protected alarm hashes:
Protected native hashes:
```

Classify every statement as:

```text
VERIFIED ON DISK
VERIFIED BY COMMAND
REPORTED BUT NOT FOUND
MISSING
PARTIAL
UNKNOWN
BLOCKED
```

Do not edit source during this audit.

If user changes are uncommitted, preserve them. Do not reset, clean, stash, delete, move, or overwrite them.

---

## 4. Protected boundaries

Do not modify the following as part of Visual Builder Phase 3c:

```text
alarms/
Direct Boot code
boot/time receivers
ringing/full-screen services
protected notification channels
watchdogs
diagnostics
PinSecurityAndBackupEngine
BackupSafManager
AndroidManifest.xml
application ID
signing identity
native/app/build.gradle.kts
native/gradle/libs.versions.toml
host Room/DataStore tables
canonical vault/state
migration files
backup/import behavior
```

Do not create a second alarm system, second scheduling engine, second security system, or second host persistence system.

Run the repository’s protected-boundary check before and after edits. If it fails, stop and report it.

---

## 5. The immediate authorized work — Phase 3c Visual Builder v1

Do not jump to theme packs, ringtone APIs, wearables, or three large reference plugins yet.

Implement and verify Phase 3c in the actual native Android app:

### 5.1 Live compatibility checker

The builder must continuously show:

```text
Valid
Warnings
Blocking errors
Required capabilities
Host projections requested
Host commands requested
Storage quota
Asset size
Graph node count/depth
Accessibility status
Preview support
Native support
```

The checker must use the actual host registries and compatibility profile, not a duplicated editor-only list.

Unknown node types, capabilities, slots, routes, fields, or commands must fail closed.

### 5.2 One authoritative draft model

Ensure the builder has one authoritative draft model for:

```text
manifest
routes
screens
layout trees
components
node IDs
properties
workflows/state machines
data schemas
collections
queries
host contributions
assets
capabilities
tests
editor metadata
```

Editor-only selection/zoom/panel state must not become runtime behavior and must be stripped from plugin export.

### 5.3 Canvas editor

Implement phone-first drag-and-drop for supported schema nodes:

- add node;
- insert before/after/inside;
- reorder;
- safe nesting;
- duplicate;
- delete;
- select;
- edit properties;
- show valid/invalid drop targets;
- show insertion markers;
- undo/redo;
- save/reopen draft;
- run validation.

A drop must be rejected before commit when it creates:

- a cycle;
- invalid parent-child relationship;
- orphaned node;
- missing required field;
- invalid typed connection;
- inaccessible control;
- undeclared capability;
- unsupported slot;
- graph limit violation.

Do not make tiny drag handles the only way to edit.

### 5.4 Outline editor parity

Implement a non-drag outline/list editor using the same draft model and commands.

It must support every essential canvas operation:

```text
select
add child
move up
move down
indent
outdent
duplicate
delete
wrap in container
extract component
edit properties
open validation error
undo
redo
```

If an operation is invalid, disable it and explain why.

### 5.5 Form/property editor

Generate property forms from the node catalog and schema.

Each property must show:

- label;
- current value;
- allowed values/range;
- required/optional state;
- accessibility meaning;
- capability impact;
- validation result;
- reset action;
- apply/cancel behavior.

Do not make users edit raw JSON for normal builder operations.

### 5.6 Draft load and save

Support:

```text
load valid .bloomdraft.json
reject invalid draft before editing
warn on stale contextVersion
save draft locally
recover latest valid draft after process death
preserve invalid drafts for correction
export draft for another AI
```

A draft is not an installable plugin. It must remain labeled:

```text
LOCAL DRAFT / UNSIGNED / NOT YET VERIFIED
```

### 5.7 Package export

Export a `.bloomplugin` only after:

1. structural validation;
2. type validation;
3. capability validation;
4. slot/route validation;
5. storage/schema validation;
6. accessibility validation;
7. resource/performance validation;
8. deterministic fixture execution;
9. capability/data-effect review;
10. checksum generation.

Invalid drafts may be saved but must not export as valid installable packages.

### 5.8 Context export synchronization

The exported AI context must include the actual current builder contract. It must not advertise Phase 4–6 features as available if they remain planned.

When Phase 3c adds builder nodes or slots, update:

```text
CONTEXT_MANIFEST.json
HOST_COMPATIBILITY_PROFILE.json
PLUGIN_API_SCHEMA.json
GRAPH_NODE_CATALOG.json
CAPABILITY_CATALOG.json
UI_SLOT_CATALOG.json
THEME_TOKEN_CATALOG.json
KNOWN_LIMITATIONS.md
CHANGELOG.md
```

All updates must be generated or synchronized from the same native registries where the project architecture requires it.

---

## 6. Full-builder architecture that Phase 3c must not block

Do not implement unsafe future features now, but structure the model so later phases can add them through typed contracts.

Future workspaces:

```text
Overview
App Outline
Screen Layout
Flow Logic
Data Schema
Host Contributions
Appearance
Fonts/Assets/Audio/Animation
Permissions/Capabilities
Accessibility
Tests & Simulator
Export Context
Package Review
Conflicts & Rollback
```

Future extension types:

```text
HOME_CARD
QUICK_ACTION
SYSTEMS_SPECIALIST_HUB
GROWTH_HUB
INSIGHTS_TOOL
TIME_BLOCK_COMPANION
SETTINGS_SECTION
SEARCH_PROVIDER
THEME_VARIANT
FONT_PACK
ANIMATION_PRESET
AUDIO_PACK
WATCH_DIAL_CATALOG
```

Do not expose these in the editor until their native host API, validator, fallback behavior, accessibility requirements, and tests exist.

---

## 7. Native versus preview behavior

Native Android is the source of truth.

The preview may use the same draft/schema fixtures only after equivalent native behavior exists. If preview lacks a native capability, show:

```text
UNAVAILABLE IN PREVIEW
```

Do not fake success.

Use `docs/UI_PARITY_LEDGER.md` to track at least:

```text
Global typography
Cairn badge
Notification bell/badge
Moon/theme toggle
Overflow menu
Security/shield state
Bottom navigation labels/order
Growth versus Systems hierarchy
Home greeting/level/streak
Focus Stone
Today’s Execution
Recall/Next Cue
Quick-access ordering
Plugins & Visual Builder card
Time Blocking mode/date/live clock/filter
7-day strip/circadian context
Quick-add placement
Missed-block recovery
Quick Actions inventory/layout
Growth/Systems hubs
Insights tabs/radar dimensions
Plugin manager
Capability/security disclosure
Orphaned-data UI
Drag/drop editor
Outline editor
Simulator
Time Blocking modals
Alarms/diagnostics
Dark theme
PIN/lock screen
Backup/APK/JSON hubs
Theme/UI settings
Multi-day alarms
```

For each item record:

```text
native observed
preview observed
canonical decision
authoritative data source
native status
preview status
shared fixture
accessibility impact
status: MATCHED / INTENTIONAL DIFFERENCE / PARTIAL / BLOCKED / UNKNOWN / NEEDS_DECISION
```

Do not change native or preview behavior merely to make a screenshot look similar without deciding the underlying product behavior.

---

## 8. Testing requirements for Phase 3c

Add or update tests for:

### Model parity

```text
canvas transaction equals outline transaction
outline transaction equals form transaction
undo restores previous model
redo restores next model
duplicate rewrites IDs and internal references
delete warns about external references
```

### Validation

```text
unknown node rejected
unknown capability rejected
unknown slot rejected
invalid parent rejected
cycle rejected
missing field rejected
invalid type connection rejected
excessive depth/node count rejected
inaccessible screen rejected
```

### Draft import/export

```text
valid draft loads
malformed draft rejected
stale context warns
unsafe path rejected
duplicate JSON keys rejected
binary/executable content rejected
checksums generated after final package content
exported package re-imports to the same validated model
```

### State and recovery

```text
draft save/reopen
process recreation
invalid draft remains recoverable
export cancellation has no false success
validation error copy is deterministic
```

### Accessibility

```text
outline usable without drag
form editor usable with TalkBack
minimum touch targets
focus order
large text
dark theme
high contrast
reduced motion
error announcements
```

### Native verification

When the toolchain is available, run:

```text
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

Then verify APK identity, checksum, install/update behavior, process recreation, protected alarms, Direct Boot, security, and editor behavior on an emulator or physical device.

If the toolchain is unavailable, mark these `NOT_RUN` or `BLOCKED`. Do not substitute Node/static checks for native evidence.

---

## 9. Scope boundaries for this session

Complete Phase 3c only unless an explicit new authorization is given.

Do not silently start:

- Tier-2 multi-screen runtime;
- Psycho-Cybernetics;
- Second Brain Notes;
- Journal Hub;
- Home/Quick Actions/Growth/Insights contribution registry;
- theme editor;
- font editor;
- animation editor;
- audio/ringtone module;
- watch/dial integration;
- full host-surface parity redesign.

You may create compatible interfaces, registries, and clearly marked extension points needed for future phases, but do not claim the future feature is implemented.

---

## 10. Required final report

End with this exact evidence structure:

```text
STATUS: COMPLETE / PARTIAL / FAILED / BLOCKED / UNKNOWN

REPOSITORY PATH:
BRANCH:
HEAD:
WORKING TREE:

AUDIT:
Verified on disk:
Verified by command:
Reported but not found:
Missing:
Conflicting:

PHASE 2c STATUS:
PHASE 2d STATUS:
PHASE 2e STATUS:
PHASE 2f STATUS:
PHASE 3a STATUS:
PHASE 3b STATUS:
PHASE 3c STATUS:

FILES CHANGED:
FILES ADDED:
FILES NOT CHANGED:
PROTECTED FILE STATUS:

BUILDER MODEL:
Canvas:
Outline:
Form editor:
Draft save/reopen:
AI draft load:
Validator:
Simulator:
Package export:
Context export sync:

TESTS:
Static checks:
Contract tests:
Gradle tests:
Lint:
APK build:
Device/emulator:
Accessibility:
Preview parity:
Fresh-AI verification:

UNFINISHED:
FAILED:
BLOCKED:
UNKNOWN:
NEEDS_DECISION:
DEFERRED:

EXACT NEXT STEP:
```

Individual checks must use only:

```text
PASS
FAIL
NOT_RUN
UNVERIFIED
```

Do not report `COMPLETE` if native compilation, native tests, APK/device checks, or required builder behavior remain unverified.

---

## 11. Start command

Start now with the read-only verification in Sections 1–3. Do not edit source files until the audit is reported. After the audit, implement only the missing and verified Phase 3c work. Preserve all existing changes and protected systems.
