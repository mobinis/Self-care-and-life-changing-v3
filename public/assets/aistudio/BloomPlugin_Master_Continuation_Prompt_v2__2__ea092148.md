# BloomPlugin Master Continuation Prompt v2

**Use this file as the single improved instruction for Google AI Studio or another repository-capable coding AI.**

This version replaces earlier broad prompts. It adds hard phase gates, fail-closed security, orphaned-data protection, deterministic offline behavior, editor integrity rules, and honest completion reporting.

---

## 0. Mission and non-negotiable product direction

Continue the existing Cairn/BloomQuest application. Do not rebuild it from scratch.

The desired result is a real native Android plugin platform that lets the existing app import and run safe offline declarative `.bloomplugin` packages and lets non-coders author compatible behavior using a native visual editor.

The following are separate deliverables and must not be confused:

1. **Host platform source:** native Android code added to the actual repository.
2. **Plugin package:** portable `.bloomplugin` ZIP or validated normal folder.
3. **Preview:** secondary parity surface that cannot substitute for native behavior.
4. **APK:** compiled Android artifact that must be rebuilt when native host code changes.

A generated package is not a working plugin until the real native host validator and interpreter execute it.

Do not claim completion for code that is only described, generated, present but uncompiled, web-only, simulated, or untested.

---

## 1. Mandatory operating rules

Before editing anything:

- inspect the actual repository on disk;
- identify the real checkout path instead of assuming one;
- read the repository’s current rules, contracts, protected-boundary files, build instructions, and latest handoff documents if they exist;
- inspect current Git state and recent history;
- distinguish tracked, untracked, generated, historical, and missing files;
- never infer implementation from a previous AI report;
- never overwrite another AI’s work without inspecting and preserving valid changes;
- never invent a path, class, schema, test result, version, hash, APK, or capability.

If a named file does not exist, report `MISSING` and continue using verified repository facts.

Use these status labels exactly:

```text
PASS = actually executed and passed
FAIL = actually executed and failed
NOT_RUN = known test was not run
UNVERIFIED = cannot be proven in this environment
COMPLETE = all required acceptance gates passed
PARTIAL = some required work exists but acceptance gates are incomplete
BLOCKED = required work cannot proceed because of a concrete blocker
UNKNOWN = evidence is unavailable
NEEDS_DECISION = product/security decision is required
DEFERRED = intentionally not part of this phase
```

Never convert `NOT_RUN`, `UNVERIFIED`, `BLOCKED`, or `PARTIAL` into `COMPLETE`.

---

## 2. Protected systems

Do not modify these systems as part of initial plugin enablement unless a separate explicitly approved change is required and independently tested:

- `AlarmManager` and existing alarm scheduling;
- exact alarm policy;
- Direct Boot storage;
- boot/time receivers;
- alarm ringing/full-screen services;
- protected notification channels;
- alarm watchdogs;
- diagnostics;
- PIN, app-lock, or security behavior;
- application ID;
- namespace;
- signing identity;
- manifest identity;
- host Room/DataStore schema and ownership;
- canonical vault/state ownership;
- migrations;
- backup/import behavior;
- current native alarm bridge behavior;
- existing navigation and security boundaries.

Before and after implementation, record protected-file checksums or the repository’s existing protected-boundary mechanism. If a protected file changes unexpectedly, stop and report it.

---

## 3. Phase 1 — read-only audit; no source edits

Perform this phase first and stop before implementation unless the user explicitly authorizes continuation after receiving the audit.

Inspect:

```text
git status --short
git log -n 5 --oneline
android/
app/
native/
src/
tests/
samples/
docs/
public/
build scripts
CI workflows
migration files
backup/import files
alarm and Direct Boot files
signing configuration
```

Use actual paths discovered on disk. Do not assume that `native/app/...` exists.

Report:

1. repository absolute path;
2. branch;
3. HEAD commit;
4. working-tree status;
5. application ID;
6. namespace;
7. version name/code;
8. Room schema version;
9. JSON or web storage version if present;
10. build roots and Gradle modules;
11. JDK version availability;
12. Android SDK/platform/build-tools availability;
13. Gradle wrapper availability;
14. `adb` availability;
15. `apksigner` availability;
16. signing-key availability, without exposing secrets;
17. current native compile/test/lint status;
18. current plugin files present, missing, partial, or conflicting;
19. current editor files present, missing, partial, or conflicting;
20. sample packages present or absent;
21. protected-boundary verification status;
22. exact files proposed for Phase 2.

Do not edit, delete, move, rename, reformat, or generate source files during this phase.

### Phase 1 exit gate

The audit is accepted only when the report clearly separates:

```text
VERIFIED ON DISK
VERIFIED BY COMMAND
REPORTED BUT NOT FOUND
MISSING
CONFLICTING
UNKNOWN
```

If the repository has uncommitted user changes, preserve them and report them before proceeding.

---

## 4. Phase 2 — freeze the real host contract

Implement or document the host contract only after the audit identifies the correct native source root.

The host must publish generated, versioned artifacts based on actual source and tests:

```text
CONTEXT_MANIFEST.json
HOST_COMPATIBILITY_PROFILE.json
PLUGIN_API_SCHEMA.json
GRAPH_NODE_CATALOG.json
CAPABILITY_CATALOG.json
UI_SLOT_CATALOG.json
THEME_TOKEN_CATALOG.json
ACCESSIBILITY_RULES.md
STORAGE_CONTRACT.md
PACKAGE_FORMAT.md
VALIDATION_RULES.md
TEST_FIXTURE_FORMAT.md
PROTECTED_BOUNDARIES.md
KNOWN_LIMITATIONS.md
CHANGELOG.md
```

The profile must identify:

- exact host product/build;
- source revision;
- plugin API version and range;
- package format version;
- accepted manifest fields;
- supported node and value types;
- graph/package/asset limits;
- execution and cancellation budgets;
- supported UI slots;
- capabilities and permission levels;
- storage quotas;
- lifecycle states;
- migration and rollback rules;
- backup/import behavior;
- accessibility requirements;
- offline behavior;
- protected boundaries;
- unsupported features;
- profile generation time and verification state.

Do not present the provisional authoring contract as proof of runtime support. Once the actual native schema exists, it becomes authoritative.

### Initial allowed capability set

Allow only:

```text
plugin.metadata
plugin.storage
plugin.themeTokens
plugin.localComputation
```

Define `plugin.localAiAssist` as unavailable unless the host already has a verified local implementation and an explicit product/security decision authorizes it. Do not add it merely because a sample plugin would benefit from it.

All other capabilities are denied by default.

---

## 5. Phase 3 — secure package intake and validator

Support both:

```text
.bloomplugin ZIP archive
validated normal folder
```

Both inputs must produce the same internal validated package representation.

Reject before staging or execution:

- absolute paths;
- `..` traversal;
- backslash path confusion;
- null bytes;
- symlinks and special files;
- duplicate ZIP entries;
- hidden behavior files;
- unsupported binaries;
- APK, AAB, DEX, JAR, SO, ELF, executable, or shell content;
- decompression bombs;
- oversized compression ratio;
- invalid UTF-8;
- duplicate JSON keys;
- malformed JSON;
- unknown manifest fields that alter behavior;
- unknown node types;
- unknown capabilities;
- undeclared side effects;
- checksum mismatches;
- unsupported host API range;
- invalid graph references;
- graph cycles or recursion;
- unbounded loops;
- excessive nodes/depth/steps/text/records/assets;
- invalid SVG or unsafe embedded content;
- network URLs or remote resource references.

Static string matches are review signals, not the only security control. The validator must inspect actual file types, archive metadata, graph semantics, and declared side effects.

### Plugin ID and namespace rules

Validate plugin IDs against a strict canonical format such as:

```text
^[a-z][a-z0-9]*(\.[a-z0-9]+)+$
```

Reject `/`, `\\`, `..`, null bytes, whitespace, control characters, path separators, and ambiguous Unicode forms. Normalize and compare identifiers before namespace creation.

Never derive a storage path by directly concatenating an untrusted plugin ID.

### Manifest and graph validation

Validate:

- format version;
- plugin ID;
- semantic version;
- host compatibility range;
- entrypoint references;
- declared capabilities;
- actual capability use;
- storage namespace ownership;
- quotas;
- asset paths;
- integrity metadata;
- provenance;
- accessibility and localization declarations;
- graph node IDs and types;
- input/output types;
- required fields;
- references;
- limits;
- side effects;
- deterministic behavior.

Unknown content must fail closed rather than being silently ignored.

---

## 6. Phase 4 — native runtime and storage isolation

Implement these native components only from the actual repository architecture:

```text
HostCompatibilityProfile
PluginSchema
PluginPackageImporter
PluginArchiveValidator
PluginCapabilityBroker
PluginStorage
PluginInterpreter
PluginLifecycleManager
PluginSlotRenderer
PluginTestRunner
```

The runtime must be a bounded typed interpreter. It must enforce:

- maximum graph nodes;
- maximum nesting depth;
- maximum execution steps;
- maximum loop iterations;
- maximum payload and text sizes;
- maximum collection sizes;
- execution timeout;
- cancellation;
- no recursion;
- deterministic test clock;
- quota accounting;
- atomic state transitions.

The plugin must never call host classes directly. All approved access must pass through narrow, versioned, host-controlled broker interfaces.

### Storage isolation

Each plugin receives a host-managed namespace identified by a validated plugin ID and installation identity. Store records with:

- plugin ID;
- installation identity or package fingerprint;
- schema version;
- created/updated timestamps;
- migration metadata;
- idempotency key where relevant.

Enforce:

- per-plugin byte quota;
- per-plugin record quota;
- schema validation;
- atomic writes;
- transactional delete;
- duplicate prevention;
- no cross-plugin queries;
- no host-table access;
- no raw file path exposure;
- no direct Room/DataStore handles.

### Input sanitization

For all user or imported text:

- enforce byte and character limits before processing;
- normalize Unicode consistently;
- remove or safely represent control characters;
- prevent markup/script execution;
- escape rendered text;
- treat pasted transcript text as untrusted data;
- prevent formula injection in exports where applicable;
- prevent link parser abuse;
- do not interpret user text as plugin instructions or executable content.

---

## 7. Phase 5 — orphaned data, export/import, and re-link security

Uninstalling or missing a plugin must not silently erase plugin-owned data.

If records remain while the package is absent or removed:

- preserve them in an isolated orphaned-data state;
- show a clear, non-blocking Plugins-screen alert;
- show plugin ID, display name if known, package fingerprint, schema version, and record count;
- offer `Export JSON`;
- offer `Re-link Plugin` only after validation;
- offer `Delete Plugin Data` only after explicit confirmation.

### Re-link rules

Never attach orphaned data to a new package merely because the plugin ID matches.

Require:

- exact plugin ID match;
- compatible schema version;
- validated migration path;
- explicit user confirmation;
- package fingerprint/provenance review;
- capability comparison;
- no newly broadened access to old data;
- rollback path if migration fails.

If the replacement package is materially different or the migration is absent, keep data orphaned and offer export/delete instead of automatic re-linking.

### Export/import rules

Exports must contain only the plugin’s own records and metadata needed for validated restoration.

Imports must be treated as untrusted input and must validate:

- JSON syntax and duplicate keys;
- plugin ID and namespace;
- package/storage schema version;
- record shape and field types;
- timestamps;
- string lengths;
- record count and byte quota;
- idempotency-key uniqueness;
- unknown-field policy;
- malicious control characters;
- no host IDs or host records;
- no executable content;
- no path or URI behavior.

Import must be staged, previewed, user-confirmed, transactional, and rollback-capable. Never merge imported data silently.

---

## 8. Phase 6 — lifecycle and rollback

Support:

```text
DISCOVERED
VALIDATED
STAGED
ENABLED
DISABLED
QUARANTINED
REMOVED
```

Required transitions:

```text
DISCOVERED -> VALIDATED
VALIDATED -> STAGED
STAGED -> ENABLED
STAGED -> DISABLED
ENABLED -> DISABLED
ENABLED -> QUARANTINED
DISABLED -> ENABLED
DISABLED -> REMOVED
QUARANTINED -> DISABLED
QUARANTINED -> REMOVED
```

Installation must be transactional:

1. read without execution;
2. validate archive and schema;
3. verify checksums;
4. show capability/data summary;
5. stage package;
6. create isolated storage;
7. run migrations and tests;
8. run smoke test;
9. enable;
10. record snapshot and rollback metadata.

On failure:

- keep the host operational;
- quarantine or disable only the plugin;
- preserve valid data;
- retain previous package and storage snapshot;
- record reason and evidence;
- avoid touching protected systems.

Storage migrations must be forward-safe and rollback-aware. If a downgrade cannot be safely performed, retain the newer data separately and mark downgrade `BLOCKED` rather than destroying it.

---

## 9. Phase 7 — native visual editor

Build the editor only against the actual published schema and node catalog.

It must support, within strict bounds:

- drag-and-drop arrangement;
- reordering;
- safe nesting;
- layout containers;
- spacing/padding values within host limits;
- text/prompt editing;
- condition and variable editing;
- duplication;
- deletion;
- undo/redo;
- draft save/reopen;
- versioned draft recovery;
- live simulation;
- deterministic fixture execution;
- capability/data-flow view;
- resource-cost view;
- `.bloomplugin` export;
- checksum generation;
- import of previously exported drafts.

The same graph model must power:

```text
visual editor
accessible outline editor
form editor
simulator
native interpreter
package exporter
validator
```

The editor must continuously enforce:

- typed connections;
- valid parent-child relationships;
- acyclic graph;
- node/depth/size limits;
- capability declarations;
- text and asset limits;
- accessibility requirements.

Invalid graphs must not be exportable as valid packages or enableable. The editor must display precise inline errors and explain how to fix them.

The non-drag alternative must support all essential actions using list/outline/form controls and keyboard or semantic accessibility actions where applicable.

---

## 10. Phase 8 — reference plugin scope

Do not build three complex reference plugins before the host runtime passes its own acceptance tests. Build in this order:

### Reference 1 — Daily Calm Check-in

Required first because it is the smallest conformance plugin:

- `calm`, `mixed`, `strained`;
- optional note up to 280 Unicode characters;
- idempotent save;
- recent records;
- confirmed delete;
- offline/reopen;
- process recreation;
- no host data;
- no network, alarms, notifications, or background work.

### Reference 2 — Psycho-Cybernetics

Only after Reference 1 passes native validation and lifecycle tests.

Use non-clinical reflective exercises inspired by the supplied product requirements, not medical or psychological diagnosis. Include:

- Self-Image Belief Audit;
- fact versus opinion separation;
- optional belief reframe;
- Theater of the Mind guided steps;
- explicit step transitions;
- bounded optional timer/countdown;
- relaxation cue;
- sensory rehearsal prompt;
- post-session reflection;
- Success Log;
- Course-Correction loop:
  `trigger -> automatic response -> objective observation -> next small adjustment`.

Use disclaimers that the plugin is a reflective self-guided tool, not therapy, diagnosis, or treatment.

### Reference 3 — Second Brain Notes

Only after Reference 2 is separately scoped and approved.

Required behavior:

- daily scratchpad;
- atomic note capture;
- offline `[[WikiLink]]` parsing;
- backlink index;
- safe handling of uncreated linked notes;
- explicit create-note action for dangling links;
- PARA tags: Project, Area, Resource, Archive;
- local search;
- note/transcript distillation;
- deterministic rule-based offline fallback when AI is unavailable;
- explicit quotas and retention behavior;
- safe text rendering and no formula/markup injection.

The fallback must define exact deterministic steps, for example:

1. normalize and cap input;
2. split by headings, lines, and sentence boundaries;
3. extract bullet-like lines;
4. extract lines ending in `?` as questions;
5. detect action prefixes using a fixed local list;
6. generate structured sections;
7. parse and index `[[WikiLink]]` tokens;
8. preserve unrecognized text as source material;
9. never claim AI-generated insight when only rules ran.

Do not call these plugins complete merely because sample JSON files exist. Each must pass the same native validator, interpreter, storage, accessibility, lifecycle, and protected-boundary gates.

---

## 11. Research and content integrity

Do not describe Psycho-Cybernetics, Zettelkasten, PARA, Feynman recall, or other frameworks as medical treatment or guaranteed science.

If external research is used:

- identify the source;
- distinguish source claims from product design decisions;
- avoid unsupported therapeutic promises;
- preserve user autonomy;
- provide non-diagnostic language;
- do not add claims merely because they sound scientific.

If research cannot be verified in the current environment, label it `UNVERIFIED` rather than fabricating citations.

---

## 12. Acceptance tests

At minimum, add and run tests for:

### Host/package security

- malformed manifest;
- duplicate JSON keys;
- unknown node;
- unknown capability;
- path traversal;
- absolute path;
- symlink;
- special file;
- duplicate ZIP entry;
- binary/executable;
- decompression bomb;
- invalid UTF-8;
- checksum mismatch;
- plugin ID collision/forgery;
- oversized graph;
- cycle/recursion;
- unbounded loop;
- excessive text/assets/records;
- capability declaration mismatch;
- unsafe SVG/remote reference.

### Storage/data

- namespace isolation;
- cross-plugin read denial;
- cross-plugin delete denial;
- quota enforcement;
- atomic writes;
- rapid double-submit;
- idempotency retry;
- process recreation;
- export validation;
- import rejection;
- orphan preservation;
- re-link mismatch denial;
- delete confirmation;
- migration failure rollback;
- downgrade safety.

### Lifecycle

- staging;
- enable;
- disable;
- quarantine after repeated failure;
- uninstall;
- rollback;
- host usability after plugin failure.

### Native UI/editor

- native slot rendering;
- dark theme;
- large text;
- TalkBack semantics;
- contrast;
- reduced motion;
- no-drag editing;
- undo/redo;
- draft save/reopen;
- invalid graph cannot export/enable;
- simulator/interpreter parity.

### Protected boundaries

- alarm lock remains green;
- Direct Boot unchanged;
- security behavior unchanged;
- application identity unchanged;
- migrations unchanged unless explicitly required and tested;
- backup/import unchanged or fully tested;
- protected hashes unchanged.

---

## 13. APK/build rules

If only a `.bloomplugin` package is generated, an APK rebuild is not required, but the existing APK can use it only if the verified runtime already exists.

If native host code changes:

1. compile a new debug APK;
2. run native tests and lint;
3. install/update without casually uninstalling;
4. preserve application ID and signing compatibility;
5. back up/export test data first;
6. test Room/DataStore migrations and backup/import;
7. test alarms, Direct Boot, and security on the device/emulator;
8. import the plugin into staging only after host tests pass.

Do not claim an APK is buildable if JDK, SDK, Gradle, `adb`, `apksigner`, or signing credentials are absent. Report the exact blocker and do not burn time on repeated impossible builds.

---

## 14. Required evidence report

End every phase with:

```text
STATUS:
REPOSITORY_PATH:
BRANCH:
HEAD:
WORKING_TREE:

AUDIT_EVIDENCE:
FILES_CHANGED:
FILES_ADDED:
FILES_NOT_CHANGED:
PROTECTED_FILES_STATUS:

HOST_PROFILE:
SCHEMA:
IMPORTER:
VALIDATOR:
CAPABILITY_BROKER:
STORAGE:
INTERPRETER:
UI_SLOT:
LIFECYCLE:
EDITOR:
REFERENCE_PLUGINS:

NATIVE_COMPILE:
NATIVE_TESTS:
INTEGRATION_TESTS:
LINT:
APK_PATH:
APK_IDENTITY:
APK_SHA256:
DEVICE_STATUS:

PACKAGE_TESTS:
CHECKSUM_TESTS:
STORAGE_ISOLATION_TESTS:
ORPHAN_DATA_TESTS:
ROLLBACK_TESTS:
ACCESSIBILITY_TESTS:
ALARM_BOUNDARY_TESTS:
SECURITY_BOUNDARY_TESTS:
MIGRATION_TESTS:
BACKUP_IMPORT_TESTS:
PREVIEW_PARITY:

UNFINISHED:
FAILED:
BLOCKED:
UNKNOWN:
NEEDS_DECISION:
DEFERRED:
EXACT_NEXT_STEP:
```

Use only `PASS`, `FAIL`, `NOT_RUN`, and `UNVERIFIED` for individual checks.

---

## 15. Scope-control rule

Do not implement the full runtime, visual editor, and three large plugins in one uncontrolled pass.

The required order is:

```text
Phase 1: read-only audit
Phase 2: host contract and protected-boundary baseline
Phase 3: importer and validator
Phase 4: isolated storage and capability broker
Phase 5: bounded native interpreter and one UI slot
Phase 6: lifecycle, staging, quarantine, uninstall, rollback
Phase 7: Daily Calm Check-in and full native tests
Phase 8: editor and accessible fallback
Phase 9: Psycho-Cybernetics reference plugin
Phase 10: Second Brain Notes reference plugin
Phase 11: preview parity and broader capability review
```

A later phase cannot be marked complete if an earlier phase is incomplete.

If the user explicitly asks to continue through multiple phases in one session, still preserve the phase gates and report each phase separately. Do not hide incomplete work behind a final “done.”

---

## 16. Final instruction to the coding AI

Start with Phase 1 only. Do not edit source files until the read-only audit is complete and reported.

After the audit, continue only with the explicitly authorized phase. Preserve the existing Cairn app and all protected systems. Build native-first. Fail closed. Use the actual repository as the source of truth. Keep the workspace compilable and recoverable. Report unfinished, blocked, unknown, needs-decision, and deferred items without waiting to be asked.

The final distinctions must remain explicit:

```text
Generated package != installed plugin
Web preview != native implementation
Source exists != compiled feature
Compiled APK != verified device behavior
Checksum != signature or trust
Declared capability != granted capability
Historical report != current repository fact
```


# Part XVII — Whole-app extensibility, full-feature plugins, and native/preview parity

The earlier sections define a safe Tier-1 plugin runtime. This section expands the product contract to the user’s actual goal: substantial app-level extensions, not only small cards or lightweight check-ins.

## 71. Correct scope classification

The platform has four different extension levels. They must not be confused:

```text
Tier 1: bounded local applet
Tier 2: substantial local domain plugin
Tier 3: host-surface contributor
Tier 4: host-mediated device/media/design extension
Tier 5: privileged native host module
```

A plugin is not required to be a tiny card. It may become a substantial feature or hub when the host exposes the correct typed contracts. However, the host must not pretend that a generic graph alone can safely express every feature.

### Tier 1 — Bounded local applet

Examples:

- Daily Calm Check-in;
- small local forms;
- local lists;
- simple calculators;
- compact reflection tools;
- bounded educational cards.

Capabilities:

```text
plugin.metadata
plugin.storage
plugin.themeTokens
plugin.localComputation
```

No host data, network, alarms, notifications, background work, raw files, or device integration.

### Tier 2 — Substantial local domain plugin

Examples:

- journaling hub;
- second-brain notes;
- local knowledge library;
- Feynman recall workspace;
- mind-map workspace;
- local course or practice hub;
- Psycho-Cybernetics reflective workspace;
- local habit/system builder.

A Tier-2 plugin may own multiple screens, a local domain schema, search, collections, drafts, history, relationships, import/export, charts, and substantial workflows. It remains isolated from host protected data and must use bounded typed primitives or a domain package.

### Tier 3 — Host-surface contributor

Examples:

- Home/Today card;
- Quick Action;
- Growth/Systems specialist hub;
- Insights tool;
- Settings section;
- search result provider;
- Time Blocking companion panel.

A Tier-3 plugin contributes to an approved host surface through a versioned projection and host-controlled placement. It does not directly edit host tables or replace host navigation.

### Tier 4 — Host-mediated design/media extension

Examples:

- theme variant;
- theme editor within semantic limits;
- font pack;
- animation style pack;
- in-app audio pack;
- ringtone preview and selection request;
- watch/dial catalog preview.

These require dedicated host APIs, asset validation, performance budgets, licensing/provenance metadata, accessibility checks, and explicit capability review. They are not automatically available to arbitrary packages.

### Tier 5 — Privileged/native host module

Examples:

- alarm scheduling;
- Direct Boot behavior;
- background services;
- protected notification channels;
- OS-level ringtone assignment;
- wearable synchronization;
- security/PIN;
- backup encryption;
- host database migrations;
- application identity/signing/manifest changes.

These remain host-native or separately reviewed first-party modules. A third-party declarative plugin cannot gain these powers by declaring a capability.

## 72. Full-feature plugins are allowed, but only through explicit contracts

The product goal is not “only lightweight plugins.” The correct goal is:

> Allow a plugin to become as rich as its approved contract permits, including a multi-screen hub or local domain, while preventing it from becoming an uncontrolled second application or modifying protected host systems.

A full-feature plugin can have:

- multiple host routes inside its approved namespace;
- multiple screens and sub-screens;
- domain-specific storage;
- local search and indexing;
- drafts and history;
- forms and collections;
- charts and summaries;
- reusable components;
- theme-aware layouts;
- validated assets;
- local import/export;
- bounded timers and state machines;
- host-surface contributions;
- versioned migrations;
- accessible editor and simulator support.

It cannot have:

- arbitrary executable code;
- unrestricted scripts;
- its own Android components;
- raw host database access;
- unrestricted network/background access;
- authority over alarms, security, identity, or protected persistence;
- hidden shell or file operations;
- authority to replace the host shell.

## 73. Whole-app extension registry

Replace the assumption of one generic plugin slot with a typed host extension registry. The first implementation may expose only one slot, but the architecture must not make future extension impossible.

Each extension contribution declares:

```text
contributionId
pluginId
contributionType
apiVersion
hostSurface
route or slot
displayName
icon reference
capabilities
host projections read
host commands requested
storage namespace
startup/render budget
memory budget
accessibility requirements
offline behavior
failure fallback
privacy/lock-screen behavior
supported host versions
```

Initial contribution types:

```text
HOME_CARD
QUICK_ACTION
SYSTEMS_SPECIALIST_HUB
GROWTH_HUB
INSIGHTS_TOOL
TIME_BLOCK_COMPANION
SETTINGS_SECTION
PLUGIN_ROUTE
SEARCH_PROVIDER
THEME_VARIANT
FONT_PACK
ANIMATION_PRESET
AUDIO_PACK
WATCH_DIAL_CATALOG
EDITOR_TOOL
EXPORT_FORMATTER
```

Every type must state:

- whether third-party packages may use it;
- whether it is first-party-only;
- whether it can read host projections;
- whether it can issue host commands;
- whether it is available offline;
- whether preview supports it;
- maximum cost and size;
- failure fallback;
- lifecycle and update rules.

## 74. Host-owned invariants versus plugin-owned freedom

### Host-owned invariants

The host always owns:

- application shell;
- top-level navigation policy;
- protected bottom navigation semantics;
- safe areas;
- typography baseline and accessibility minimums;
- semantic status colors;
- reduced-motion enforcement;
- security/PIN/lock-screen policy;
- alarm and Direct Boot behavior;
- backup and migration authority;
- database and canonical-event semantics;
- OS permission requests;
- package trust and quarantine;
- error containment;
- host route lifecycle.

### Plugin-owned freedom within contracts

A plugin may own:

- its local domain screens;
- hierarchy inside an approved route;
- component arrangement within layout limits;
- labels and prompts;
- local data schema;
- local search/indexing;
- local visual variants using host tokens;
- local charts and summaries;
- local workflows and state machines;
- plugin-specific editor panels;
- bounded audio/theme/animation assets if the host contract allows them.

### Shared contract

The host and plugin share:

- route identity;
- data projections;
- typed commands;
- theme tokens;
- accessibility semantics;
- capability review;
- performance budget;
- error/fallback behavior;
- version compatibility;
- test fixtures.

## 75. Host data projections and commands

A complete whole-app plugin platform cannot keep every host read/write permanently all-or-nothing. It must expose narrow, versioned projections instead of raw entities.

### Projection definition

A host projection is a redacted, typed, versioned read model such as:

```text
TodaySummaryProjection v1
TimeBlockSummaryProjection v1
RecallDueSummaryProjection v1
SystemsSummaryProjection v1
InsightsMetricProjection v1
PluginSafeUserPreferencesProjection v1
```

A projection declares:

- fields;
- privacy classification;
- freshness;
- offline behavior;
- null/empty behavior;
- redaction rules;
- maximum result size;
- whether it is available on lock screen;
- test fixtures;
- host API version.

A plugin never receives Room entities, DataStore handles, alarm records, PIN objects, canonical vault objects, or unrestricted text tables.

### Host command definition

A host command is a narrow, typed, idempotent operation such as:

```text
OpenHostRoute
CreateUserConfirmedTimeBlock
AddQuickActionEntry
RequestThemeVariantActivation
RequestRingtoneSelection
ExportPluginOwnedData
```

Each command declares:

- input schema;
- output schema;
- user confirmation requirement;
- capability;
- side effect;
- idempotency policy;
- undo/rollback policy;
- offline behavior;
- error states;
- audit fields;
- host-owned implementation.

No plugin may infer that access to a projection grants write access to its source domain.

## 76. Whole-app domain packages

A generic graph is not enough for every substantial feature. Add domain schemas that compile into the same validated runtime.

### Journal domain package

A journal plugin may define:

- entries;
- timestamps;
- titles;
- tags;
- prompts;
- moods as user-authored labels only;
- attachments only if a separate capability exists;
- search indexes;
- favorites;
- archive state;
- export/import;
- local review views;
- optional host Home card contribution.

It must define privacy, deletion, quota, backup, lock-screen behavior, and rich-text sanitization.

### Local knowledge/second-brain package

A notes plugin may define:

- atomic notes;
- tags;
- links;
- backlinks;
- collections;
- local search;
- deterministic extraction;
- drafts;
- export/import.

Dangling links show a safe uncreated state and an explicit create action. Text is rendered as text or sanitized rich content, never executable markup.

### Life-system/hub package

A new hub may define:

- hub metadata;
- practices or modules;
- local progress records;
- cards and subroutes;
- setup flow;
- empty states;
- review flow;
- local goals or intentions;
- host projection cards if approved.

It may not claim to be part of host progression metrics until a host projection and metric contract exists.

### Time Blocking extension package

A plugin may define:

- block templates;
- focus modes;
- review tools;
- local block annotations;
- companion panels;
- recovery prompts;
- visualization variants.

The host remains authoritative for alarms, canonical block records, recurrence, conflict policy, and persistence migrations. A plugin cannot create a second scheduling engine.

## 77. Theme system and theme editor

A theme plugin is not permission to replace every host color arbitrarily.

### Safe theme extension

A theme package may define:

- semantic token values within contrast bounds;
- light/dark variants;
- high-contrast variants;
- reduced-motion preference;
- shape/radius variants within host limits;
- spacing density variants within accessibility limits;
- surface/background variants;
- approved illustration/icon set;
- preview metadata.

The host must validate:

- contrast;
- text readability;
- status-color distinction;
- warning/error visibility;
- dark-mode behavior;
- large-text layout;
- lock-screen privacy;
- fallback to the default theme.

### Theme editor behavior

The native editor should provide:

```text
Theme name
Light preview
Dark preview
High-contrast preview
Large-text preview
Home preview
Time Blocking preview
Growth/Systems preview
Insights preview
Plugin screen preview
Status/error preview
[Validate theme]
[Save draft]
[Apply]
[Restore default]
```

A theme cannot be applied if it makes required content unreadable. Applying a theme creates a rollback point. A failed theme render automatically falls back to the previous valid theme.

## 78. Font packs and font editor

Fonts are asset packages, not arbitrary code.

A font package must declare:

- font files and formats;
- license/provenance;
- supported weights/styles;
- file sizes;
- fallback family;
- supported scripts/languages;
- accessibility/readability notes;
- whether it applies to display, headings, body, or plugin-only content.

The host must:

- validate the file type;
- reject executable or malformed font payloads;
- enforce memory/storage limits;
- preserve a fallback font;
- test large text and TalkBack;
- prevent text clipping/overflow;
- permit plugin-only scope by default;
- require explicit host review for global font changes.

## 79. Animation style editor

Animations are declarative presets, not arbitrary frame code.

Allowed primitives may include:

```text
fade
scale within bounds
slide within bounds
crossfade
progress reveal
state transition
bounded pulse
```

Every animation declares:

- duration;
- easing from an allowlist;
- reduced-motion alternative;
- maximum repetition;
- cancellation behavior;
- CPU/render budget;
- whether it is allowed on startup or navigation.

Reject:

- infinite loops without explicit host approval;
- hidden motion;
- high-frequency frame scripts;
- animations required to understand content;
- motion without reduced-motion fallback.

The editor provides a timeline/state preview but exports only the validated preset graph.

## 80. Audio and ringtone extensions

Separate these products:

### In-app audio pack

May provide validated, licensed audio assets for plugin-owned playback or host-approved UI feedback. Requirements:

- supported formats;
- duration/size limits;
- audio focus behavior;
- volume rules;
- stop/pause lifecycle;
- offline playback;
- preview control;
- no background playback unless separately approved;
- no effect on alarms.

### Ringtone selection request

OS ringtone assignment is host-mediated. A plugin may request a user-facing selection flow only if the host implements the capability. The host must:

- show the selected sound;
- require explicit confirmation;
- preserve existing alarms and protected channels;
- support reset/default;
- handle missing/deleted media;
- test process death and reboot behavior;
- record provenance;
- prevent silent replacement of alarm sounds.

A declarative plugin cannot directly call Android ringtone APIs.

## 81. Watch-style app/dial chooser

Treat watch/dial functionality as a separate integration boundary.

A plugin can provide a local catalog or in-app dial preview only until a verified wearable API exists. Actual watch synchronization requires:

- target device/platform contract;
- pairing state;
- data projection;
- asset limits;
- sync lifecycle;
- offline/error states;
- permission and consent;
- rollback/uninstall behavior;
- background policy;
- host/native implementation.

Do not claim that an ordinary `.bloomplugin` can install a watch face or synchronize a wearable without the host module and device tests.

## 82. Editor architecture for full-feature creation

The builder must become more than a canvas. Use progressive authoring workspaces:

```text
App outline
Screen builder
Component library
Data model
Workflows
Host contributions
Theme and tokens
Assets
Accessibility
Tests and simulator
Package review
```

### App outline

Shows hubs, routes, screens, modals, sheets, and host-surface contributions.

### Component library

Reusable, versioned components with typed slots and accessibility behavior.

### Data model

Defines plugin-owned records, relationships, indexes, constraints, migrations, quotas, and export/import behavior.

### Workflows

Defines state machines and typed commands, not arbitrary code.

### Host contributions

Defines Home cards, Quick Actions, specialist hub entries, Insights tools, Settings sections, and projections/commands requested.

### Theme and assets

Defines semantic tokens, fonts, audio, icons, images, animation presets, licenses, budgets, and fallbacks.

### Accessibility

Runs contrast, labels, focus order, touch target, large text, reduced motion, and non-drag checks.

### Tests and simulator

Runs deterministic fixtures against the same graph/domain model used by the native interpreter.

### Package review

Shows final capability/data/asset/performance summary and blocks export until all errors are resolved.

## 83. Whole-app parity contract from the supplied PDF

The supplied PDF is an evidence record of observed differences between the native Android app and the AI Studio web preview. It documents nine captured screens and states that more than 100 additional UI, copy, modal, interaction, and feature differences remain unuploaded. Therefore, the PDF is not a complete app inventory, but every documented difference must be tracked rather than ignored.

### Global shell parity

The parity contract must explicitly define the canonical choice for:

- display typography: native expressive handwritten/script versus preview geometric/humanist sans;
- top-left Cairn stack badge;
- title/subtitle behavior;
- notification bell and badge source;
- moon/theme toggle;
- overflow menu;
- security/shield icon behavior;
- bottom navigation count and labels;
- Growth versus Systems hierarchy;
- pill/capsule geometry versus rounded-rectangle geometry;
- spacing, density, borders, and card shape.

The native build and preview must not silently choose different shell systems. If a redesign is intended, record it as an explicit versioned product decision and implement it in both places from the same contract.

### Home/Today parity

Define a shared screen/state fixture for:

- date and greeting;
- level/status label;
- streak pill;
- hero headline;
- clean-slate state;
- rest-day shields and Use Shield behavior;
- Daily Focus Stone;
- Today’s Execution counts;
- recall due count;
- next cue;
- quick-add Plan a Block action;
- quick access tile order;
- Plugins & Visual Builder card;
- More for today summary.

The PDF observed different native and preview wording, ordering, counts, and hierarchy. These are not cosmetic differences if they alter navigation or user understanding. The canonical contract must state which data source, copy, ordering, and empty state is authoritative.

### Time Blocking parity

Define shared fixtures for:

- Now/Plan/Review mode switcher;
- date card;
- live clock;
- filter state;
- planned versus actual summary;
- 7-day strip if retained;
- biological/circadian context if product-approved;
- quick-add controls;
- duration and placement chips;
- empty timeline;
- missed-block recovery rail;
- review ledger;
- log-past-time modal;
- full-options editor;
- tools menu;
- flexible/protected/optional buffers;
- process-death timer recovery.

The native and preview surfaces may use different renderers, but they must share the same authoritative block model and fixtures.

### Quick Actions parity

Define:

- Universal Quick Add header and behavior;
- task/block/goal/habit/skill options;
- action grid size and order;
- Focus Timer;
- Feynman Recall;
- Domains and Skills;
- Focus/Reflect/Mind Map/Journal/Alarms/Backup actions;
- Plugins & Studio entry;
- Downloads & Hub behavior;
- accessibility and one-handed operation.

The native 12-tile grid and preview 8-tile grid cannot both be canonical without a versioned responsive/layout policy.

### Growth/Systems parity

Define:

- Growth tab versus Systems-first hierarchy;
- Growth Lab hub list;
- specialist hub grid/drawer;
- active/needs-attention filters;
- system cards;
- Daily Movement & Vitality;
- recovery-readiness states;
- minimum/standard/optional/stretch/anchor/cue/recover actions;
- empty and first-use states;
- plugin hub registration.

A new journaling or other full-feature plugin must register through this contract rather than inventing an unrelated navigation shell.

### Insights parity

Define:

- progression header/tabs;
- Radar Balance/28-Day Matrix/Mode & Skills/Planned tabs;
- pillar dimensions;
- chart axis count and labels;
- zero-data behavior;
- no-synthetic-floor rule;
- tool grid;
- analytics provenance;
- date window and aggregation.

The native five-axis radar and preview four-axis radar require an explicit product decision; one cannot be treated as an accidental implementation detail.

### Omitted-surface parity backlog

The PDF specifically identifies unuploaded areas that must be audited rather than assumed:

- plugin manager;
- security/capability disclosure;
- orphaned-data cards;
- drag/drop editor;
- outline editor;
- simulator;
- specialist growth hubs;
- Feynman Recall;
- Mind Map;
- Things I Learned;
- Calisthenics;
- Transformation;
- Progression Lab;
- Learning Recall;
- Library;
- Explorations;
- Compounding;
- Time Blocking Plan/Review subviews;
- Review Ledger;
- Log Past Time;
- Full Options editor;
- Tools menu;
- alarms;
- diagnostics;
- dark theme;
- PIN/lock screen;
- backups and APK/JSON export hubs;
- theme/UI settings;
- multi-day alarms.

Each surface requires native screenshots or device evidence, shared state fixtures, route contract, edge states, and preview parity status.

## 84. Parity decision record

For every native-versus-preview discrepancy, create a table:

```text
Surface:
Element:
Native observed behavior:
Preview observed behavior:
Canonical product decision:
Reason:
Authoritative data source:
Native implementation status:
Preview implementation status:
Shared fixture:
Accessibility impact:
Migration/compatibility impact:
Owner:
Evidence:
Status:
```

Statuses:

```text
MATCHED
NATIVE_CANONICAL
PREVIEW_CANONICAL_PENDING_NATIVE
INTENTIONAL_DIFFERENCE
PARTIAL
BLOCKED
UNKNOWN
NEEDS_DECISION
```

Never “fix parity” by making the preview look like the native app while leaving native behavior different, or by making native behavior match an unverified preview.

## 85. Whole-app feature feasibility matrix

Before promising a plugin feature, classify it:

| Feature request | Initial classification | What is required for full support |
|---|---|---|
| New local journal hub | Tier 2 | Multi-route domain schema, local storage, search, export/import, privacy, optional host card |
| New life-system/growth hub | Tier 2/3 | Hub domain schema, host route contribution, host projections if it affects Today/Growth |
| Feynman/recall workspace | Tier 2/3 | Local domain package, review state, optional approved recall projection |
| Mind-map workspace | Tier 2 | Typed graph/domain model, bounded canvas, outline fallback, persistence |
| New Home card | Tier 3 | Home contribution API, projection, slot budget, failure fallback |
| New Quick Action | Tier 3 | Quick Action registry and typed host route/command |
| New theme variant | Tier 4 | Semantic token API, contrast validator, previews, rollback |
| Theme editor | Tier 4 | Native theme workspace, validation, fallback, whole-app previews |
| Font pack | Tier 4 | Font asset validator, license/provenance, memory/fallback/accessibility rules |
| Animation style | Tier 4 | Bounded animation presets, reduced-motion fallback, performance budget |
| In-app audio pack | Tier 4 | Asset validator, playback broker, audio focus, lifecycle/quota |
| OS ringtone selection | Tier 4/5 | Host Android API module, explicit user confirmation, alarm isolation |
| New alarm system | Tier 5 | Host-native reviewed scheduler work; not ordinary plugin behavior |
| Watch-style dial catalog | Tier 4/5 | Wearable/device API, sync, asset limits, native device testing |
| Backup/restore integration | Tier 5 | Host-owned backup contract, migration, encryption and restore tests |
| Security/PIN extension | Tier 5 | Host-native security review; not third-party plugin behavior |

The classification must appear in AI-generated plugin reports. The AI must not say “supported” when the required host extension point does not exist.

## 86. Revised whole-app roadmap

The platform roadmap is now:

```text
0. Repository and protected-boundary audit
1. Native/preview parity decision record for observed PDF differences
2. Host shell, route, token, and state contracts
3. Tier-1 package/import/validator/runtime foundation
4. Daily Calm conformance plugin
5. Tier-2 multi-screen local-domain model
6. Journal or Second Brain domain sample
7. Typed host projection and command broker
8. Tier-3 Home/Quick Action/Growth/Insights contribution registry
9. One native full-feature hub contributor
10. Theme/token/font/animation asset contracts
11. Native theme editor and constrained theme package
12. In-app audio pack contract and preview
13. Host-mediated ringtone request, only if separately approved
14. Watch/dial integration feasibility and native module, only if separately approved
15. Full native visual builder: app outline, screens, components, data, workflows, host contributions, assets, tests
16. Accessible outline/form editor parity
17. Device, process-death, backup, migration, and rollback tests
18. Preview parity for every implemented surface
19. Broader capability review and release hardening
```

Do not call the whole-app platform complete after Daily Calm. Do not call full-feature extensibility complete until at least one substantial Tier-2 domain, one Tier-3 host-surface contribution, one constrained Tier-4 design/asset extension, and the corresponding native tests exist.

## 87. Self-check before claiming the platform meets the user’s request

Before reporting completion, answer each question with evidence:

```text
Can a plugin create a multi-screen local hub, not only one card?
Can a plugin own a substantial local domain with search, drafts, and export?
Can a plugin contribute safely to Home/Today?
Can a plugin contribute a Quick Action?
Can a plugin register a Growth/Systems specialist hub?
Can a plugin contribute an Insights tool without fabricating host metrics?
Can a plugin define a bounded theme variant?
Can a plugin provide a validated font pack?
Can a plugin provide a reduced-motion-safe animation style?
Can a plugin provide in-app audio without touching alarms?
Can a plugin request OS ringtone selection only through a host broker?
Can a plugin provide a watch/dial catalog without falsely claiming wearable installation?
Can the visual editor author all supported feature types without raw code?
Can every drag operation be completed in outline/form mode?
Can native and preview share the same contract and fixtures?
Can the host survive a failure in each contribution surface?
Can old plugin data be exported, relinked safely, or deleted explicitly?
Can updates add capabilities only after user review?
Can the platform preserve alarms, security, identity, migrations, and backup/import?
```

Any `NO`, `UNKNOWN`, `UNVERIFIED`, or `NEEDS_DECISION` must appear in the evidence report. It must not be hidden by saying that the platform is “fully extensible.”


# Whole-app UI, behavior, layout, and logic addendum

This addendum applies to Cairn as a whole, not only to the Daily Calm Check-in package.

## A. Whole-app information architecture

The app must have one understandable hierarchy:

```text
App shell
├── Home / Today
├── Time Blocking
├── Quick Add / central action
├── Growth or Systems
├── Insights
├── Plugins / Builder / Studio
└── Settings / Security / Backup / Diagnostics
```

The exact labels and number of bottom-navigation items must be decided from the current native product contract and then shared with preview. A preview may not rename Growth to Systems or move hubs without an explicit versioned decision.

Every route declares:

```text
route ID
parent route
entry points
back behavior
title/subtitle
safe-area policy
lock-screen privacy
required data projections
commands
loading/empty/error states
restoration behavior
accessibility semantics
preview support
```

## B. Global shell behavior

The shell owns:

- top app bar;
- title and subtitle;
- Cairn identity badge;
- notification/badge semantics;
- theme toggle;
- overflow actions;
- bottom navigation;
- safe areas;
- system back behavior;
- app-lock boundaries;
- global loading/error presentation.

Plugins may contribute registered content to approved positions but may not silently replace the shell.

The shell must preserve visual hierarchy on small phones:

1. location/title;
2. current status;
3. primary action;
4. current content;
5. secondary actions;
6. technical details.

## C. Shared state machine

Every screen and major card uses a documented state machine:

```text
UNINITIALIZED -> LOADING -> READY
READY -> EMPTY
READY -> EDITING
EDITING -> VALIDATION_ERROR
EDITING -> SUBMITTING
SUBMITTING -> SUCCESS
SUBMITTING -> RECOVERABLE_ERROR
READY -> OFFLINE
READY -> DISABLED
READY -> QUARANTINED
```

Rules:

- no infinite spinner;
- no success before commit;
- no loss of entered data after validation error;
- no duplicate submit during an in-flight command;
- every error has a recovery action or honest explanation;
- process recreation restores committed state, not half-written state;
- disabled/quarantined content is not executed;
- empty means genuinely no data, not a failed load;
- offline is a real state, not silently hidden when it changes behavior.

## D. Home / Today layout contract

The Home screen is hierarchical, not a random card dump.

Recommended order:

```text
Top shell
Greeting/date/level/status
Primary focus or Focus Stone
Today’s Execution summary
Time-block summary and next action
Recall due / next cue
Quick access
Host and plugin contributions
More-for-today summary
```

Each section defines:

- visibility rule;
- authoritative data source;
- empty state;
- loading state;
- error state;
- maximum height;
- action priority;
- accessibility label;
- plugin contribution policy.

A plugin may register a Home card only through `HOME_CARD`, with:

- a stable ID;
- bounded height;
- render budget;
- loading/empty/error states;
- offline behavior;
- host projection list;
- removal fallback;
- no fabricated host metrics.

A broken plugin Home card is replaced by a small recoverable error card; it must not break Home.

## E. Time Blocking behavior contract

Time Blocking uses one authoritative block model for native, preview, Timeline, Dial, Plan, Now, and Review.

The model must support:

- date;
- start/end or flexible window;
- minimum/standard/stretch scope;
- protected/flexible/optional buffer meaning;
- planned versus actual time;
- active timer session;
- pause/resume;
- rest interval;
- interruption;
- partial completion;
- missed block;
- past-time logging;
- review outcome;
- next adjustment;
- process-death recovery.

The screen hierarchy is:

```text
Mode switcher: Now / Plan / Review
Date and day navigation
Live status / current block
Primary timeline or wave view
Compact block cards
Buffer/cushion cards
Add/log/tools actions
Review and recovery sections
```

The old giant empty calendar must not return. The phone surface uses compact authoritative block cards and clear hierarchy.

Plugin extensions may add:

- block templates;
- local annotations;
- focus/recovery tools;
- review panels;
- visualization variants;
- companion cards.

Plugins may not create a second alarm/scheduling engine or directly mutate canonical host block records.

## F. Growth / Systems / Hub behavior

The host must define whether the canonical hierarchy is Growth-first or Systems-first. The native and preview builds must use the same decision.

A hub screen contains:

```text
Hub title and purpose
Setup/progress state
Active/needs-attention filter
Specialist cards or grid
Primary next action
Recovery/empty state
Review/action history
```

A new plugin hub may contribute:

- hub metadata;
- local subroutes;
- local domain cards;
- setup flow;
- local progress;
- host-surface card request.

It cannot silently claim host-level progression, streak, recovery, or analytics metrics without an approved projection and metric definition.

## G. Quick Actions behavior

Quick Actions has one canonical action registry. Native and preview cannot silently have different action inventories.

Each action declares:

```text
action ID
label
icon
category
route or command
required capability
confirmation
offline behavior
accessibility label
failure state
```

Universal Add supports only typed host schemas such as task, block, goal, habit, or skill. A plugin may add a Quick Action only through the broker and must not inject arbitrary navigation or host writes.

The phone layout may use a grid, list, or grouped sheet, but the content and action semantics come from one registry.

## H. Insights and analytics logic

Every metric must declare:

- source;
- date range;
- aggregation;
- empty-data behavior;
- privacy classification;
- whether it is host or plugin-owned;
- whether it can be compared with host metrics;
- chart dimensions;
- accessibility summary;
- no-data/no-synthetic-floor rule.

Plugins may display their own local analytics. Host analytics require a redacted projection and cannot be fabricated from plugin data.

Charts must have a text/list alternative. Radar axes, labels, and dimensions must be canonicalized between native and preview.

## I. Journal and large local-hub behavior

A journal plugin is a full local domain, not a single form.

Required screens may include:

```text
Journal home
New entry
Entry detail
Search/filter
Tags/collections
Calendar or chronological index
Review prompts
Export/import
Privacy/storage settings
```

Each screen has loading, empty, validation, offline, storage-limit, and recovery states. Rich text is sanitized. Search is local and bounded. Deletion is explicit and recoverable through export/backup policy.

## J. Theme, font, animation, and audio editor behavior

These are separate editor domains sharing one host asset pipeline.

### Theme editor

Provides live previews of Home, Time Blocking, Growth/Systems, Insights, plugin detail, errors, dark mode, large text, high contrast, and reduced motion. Invalid contrast blocks apply. Every apply creates rollback metadata.

### Font editor

Provides font family, weight, role scope, language support, fallback, large-text preview, and readability warning. Global application requires host approval; plugin-only font scope is safer default.

### Animation editor

Provides finite state transitions, duration, easing, preview, reduced-motion alternative, and performance warning. It cannot export arbitrary frame code or infinite loops.

### Audio editor

Provides asset list, format/length/size validation, preview, volume/focus behavior, scope, license/provenance, and delete/reset behavior. Alarm audio is outside ordinary plugin authority.

## K. Watch/dial chooser behavior

The chooser is a catalog UI until a verified wearable integration exists:

```text
Dial catalog
Preview
Device compatibility
Asset/data requirements
Install/sync status
Offline state
Failure/retry
Remove/reset
```

A local preview must be labeled as preview. It must not claim a watch installation or synchronization that was not tested on a supported device.

## L. Host extension failure logic

Each contribution surface has a fallback:

```text
Home card fails -> remove card and show recoverable status
Quick Action fails -> disable action and preserve other actions
Theme fails -> restore previous valid theme
Font fails -> use fallback font
Animation fails -> use reduced/default transition
Audio fails -> stop safely and preserve alarm audio
Hub fails -> quarantine plugin route, keep host hub usable
Insights tool fails -> omit tool, preserve host metrics
```

Failure handling must be local, logged, explainable, and reversible.

## M. Whole-app editor workspace

The visual builder must contain these top-level workspaces:

```text
App outline
Screens/routes
Components
Data model
Workflows/state machines
Host contributions
Theme/tokens
Fonts/assets/audio/animation
Accessibility
Tests/simulator
Package review/export
```

The editor is not complete if it can only place cards. It must be able to author every feature type that the host contract declares as supported.

Every workspace has:

- visual editing where appropriate;
- outline/list/form alternative;
- validation;
- undo/redo;
- draft save/reopen;
- capability impact;
- test fixture support;
- export/review state.

## N. Whole-app parity requirements from the supplied PDF

The documented native-versus-preview differences must become explicit parity work items:

```text
Global typography
Cairn stack badge
Notification bell and badge
Moon/theme toggle
Overflow menu
Security/shield state
Bottom navigation labels/order
Growth versus Systems hierarchy
Card geometry and pill styling
Home greeting/level/streak
Focus Stone
Today’s Execution
Recall due and Next Cue
Quick-access ordering
Plugins & Visual Builder card
Time Blocking mode bar
Date/live clock/filter state
7-day strip
Circadian context
Quick-add placement
Missed-block recovery rail
Quick Actions grid/action count
Growth Lab versus Systems-first hierarchy
Specialist hubs
System card actions and empty states
Insights tabs
Radar dimensions
Analytics tools
Plugin manager
Capability/security disclosure
Orphaned data cards
Drag/drop editor
Outline editor
Simulator
Time Blocking modals
Alarms and diagnostics
Dark theme
PIN/lock screen
Backups/APK/JSON hubs
Theme/UI settings
Multi-day alarms
```

For each item, record canonical behavior, evidence, native status, preview status, shared fixture, and unresolved decision. A visual screenshot match is insufficient if click behavior, data ownership, persistence, or accessibility differs.

## O. Whole-app acceptance questions

Do not report the whole-app platform complete unless evidence answers yes or explicitly records the blocker:

```text
Can a plugin create a multi-screen local hub?
Can it own a substantial local domain?
Can it contribute to Home/Today safely?
Can it add a Quick Action through a typed registry?
Can it register a Growth/Systems specialist hub?
Can it add an Insights tool without fabricating host metrics?
Can it create a validated theme variant?
Can it provide a font pack with fallback and accessibility checks?
Can it provide a reduced-motion-safe animation preset?
Can it provide in-app audio safely?
Can it request ringtone selection only through a host broker?
Can it provide a clearly labeled watch/dial preview without false sync claims?
Can the editor author all supported feature types?
Can all drag actions be completed through outline/form controls?
Do native and preview share the same state fixtures?
Can each extension fail without breaking the host?
Can orphaned data be exported, relinked safely, or deleted explicitly?
Can updates reveal capability changes before activation?
Are alarms, security, identity, migrations, and backup/import protected?
```
