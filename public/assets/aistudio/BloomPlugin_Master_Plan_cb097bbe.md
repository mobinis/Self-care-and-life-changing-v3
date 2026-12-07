# Cairn BloomPlugin: Master Build Plan (6 phases)

Prepared 2026-12-07. This file replaces every earlier BloomPlugin prompt and handoff.

## How to use this file (for the AI)

1. Read Part 1 completely, every session.
2. In Part 2, read your current phase and step.
3. In Part 3, read the specifications (S1–S15) that your phase lists, plus any spec a step names.
4. If you could not read something, say so before working.
5. Quoted examples and templates in this file are never the owner's approval. Only the owner's own message approves a step.

---

# Part 1: Rules for every session

## 1.1 Mission

Continue the existing Cairn/BloomQuest application. Do not rebuild it from scratch.

The desired result is a real native Android plugin platform that lets the existing app import and run safe offline declarative `.bloomplugin` packages and lets non-coders author compatible behavior using a native visual editor.

The following are separate deliverables and must not be confused:

1. **Host platform source:** native Android code added to the actual repository.
2. **Plugin package:** portable `.bloomplugin` ZIP or validated normal folder.
3. **Preview:** secondary parity surface that cannot substitute for native behavior.
4. **APK:** compiled Android artifact that must be rebuilt when native host code changes.
5. **AI context file:** the Markdown file the app exports for any AI that is making plugins (S9). It is not this handoff.

The platform must work toward every feature in the wanted-features table through the plugin builder and must include the Export Context feature in S9.

A generated package is not a working plugin until the real native host validator and interpreter execute it.

Do not claim completion for code that is only described, generated, present but uncompiled, web-only, simulated, or untested.

## 1.2 How to work

1. Do one step (for example 2b) per approval. Never start the next one on your own.
2. Before editing, say which files you will change. Afterwards, list them with one line on why.
3. Prove it: show each command you ran and its real output. No run, no PASS.
4. Never present placeholders, mock data or stubs as features. Mark unfinished work NOT_IMPLEMENTED.
5. Never delete working code, switch off a test or loosen a safety check to make an error disappear.
6. If the same error survives two attempts, stop, show it and ask.
7. If no APK can be built, report BLOCKED and ask before building more on top of untested code.
8. If you are running low on time or context, stop at a safe, compiling point and record the next action.
9. Explain results to the owner in plain English and give one next action.

### Progress file

From Phase 2 on, update `docs/BLOOMPLUGIN_PROGRESS.md` after every step. At the start of a session, check it against the real code.

```text
Current phase and step:
Done and proven (command and result):
Written but untested:
Blocked (why):
Owner decisions:
Next action:
```

## 1.3 Truth and status rules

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

## 1.4 Protected systems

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

Also protect the checksum folders `public/downloads/` and `docs/archive/release-checksums/`.

## 1.5 Project facts (reported by an earlier AI handoff: verify on disk)

- Product: Cairn / BloomQuest. Application ID: `io.github.mobinis.cairn`.
- Target reference version: 3.5.0 (version code 36).
- Storage versions given as examples: Room v4, JSON `STORAGE_VERSION` v25.
- Build: `scripts/build_native_signed_apk.sh`, `.github/workflows/`, signing folder `.local-signing/`.
- Protected checksum folders: `public/downloads/`, `docs/archive/release-checksums/`.
- Parity ledger: `docs/UI_PARITY_LEDGER.md`. Sample plugins: `samples/plugins/`.
- Toolchain named: JDK 17, Android SDK 36, Gradle, `apksigner`. If missing, mark the build BLOCKED. Never return an older APK as a new build.

## 1.6 Standing instruction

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

---

# Part 2: The 6-phase plan

| Phase | Name | The owner gets |
|---|---|---|
| 1 | Check the app | An honest report, and whether an APK can be built |
| 2 | Safe plugin engine | Daily Calm importing and working offline |
| 3 | Make plugins | Export Context, Import AI Draft, first visual builder |
| 4 | Big hubs | Psycho-Cybernetics, Second Brain, journal hub |
| 5 | Inside the app | Home cards, Quick Actions, Growth/Systems hubs, Insights and Time Blocking tools |
| 6 | Looks, sounds, finish | Themes, fonts, animations, audio, ringtone, watch dials, full builder, release testing |

Rules for all phases:

- A later phase cannot be marked COMPLETE if an earlier phase is incomplete.
- From Phase 3 on, a phase is not complete until Export Context describes what it added and the S9.8 automated tests pass.
- Anything not actually run is NOT_RUN or UNVERIFIED.

## Wanted-features table

The owner wants to make and use all of these with the plugin builder. The table is that list as read from the handoff material. Wanted is not the same as supported: each stays NOT SUPPORTED until its host contract exists and passes tests.

| Wanted | Tier | Needs from the app | Phase |
|---|---|---|---|
| Export Context and Import AI Draft | Host feature | Registries and validator | 3 |
| Visual builder | Host feature | Published schema; every workspace in S8 | 3, then 6 |
| Journaling hubs | 2 | Multi-screen local-domain model | 4 |
| Second-brain and knowledge hubs | 2 | Local search, links, backlinks | 4 |
| Growth/Systems specialist hubs | 2 and 3 | GROWTH_HUB, SYSTEMS_SPECIALIST_HUB | 5 |
| Home/Today cards | 3 | HOME_CARD and projections | 5 |
| Quick Actions | 3 | QUICK_ACTION registry | 5 |
| Insights tools | 3 | INSIGHTS_TOOL and metric projections | 5 |
| Time Blocking companion tools | 3 | TIME_BLOCK_COMPANION | 5 |
| Theme variants and theme editor | 4 | Semantic tokens, contrast checks | 6 |
| Font packs and font editor | 4 | Font validator and fallback | 6 |
| Animation styles and editor | 4 | Bounded presets, reduced motion | 6 |
| In-app audio packs | 4 | Playback broker | 6 |
| Ringtone selection | 4/5 | Native module and user confirmation | 6 |
| Watch-style dial catalogs | 4/5 | Preview first; sync needs a chosen watch | 6 |

Plugins never gain control of alarms, Direct Boot, PIN/security, app identity, signing, the host database or host backups.

## Phase 1: Check the app (no changes)

**Read:** Part 1 and S15.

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
22. exact files proposed for Phase 2;
23. whether an installable APK can be produced here; if not, whether the repository’s CI workflows can build one, and the simplest route for the owner.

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

**Stop here** and wait for approval.

## Phase 2: Safe plugin engine

**Goal:** the Daily Calm plugin imports and works in the real app.

**Read:** S1–S5, S10 (Daily Calm), S14, S15.

- **2a** Protected-boundary baseline, progress file, host contracts (S1), parity record for observed differences (S13).
- **2b** Package importer and validator, with rejection tests (S2).
- **2c** Isolated storage, capability broker, orphaned data, export/import (S3, S4).
- **2d** Bounded interpreter and one UI slot (S3; shared state machine in S12).
- **2e** Lifecycle: staging, quarantine, uninstall, rollback (S5).
- **2f** Daily Calm package and full native tests (S10, S14).

**Done when:**

- Daily Calm imports, saves, survives a restart and works in airplane mode.
- Bad packages are rejected with clear errors.
- Removing a plugin keeps its data and offers Export, Re-link and confirmed Delete.
- Protected systems are unchanged.
- All of this was checked in a newly built APK on a device or emulator.

## Phase 3: Make plugins

**Goal:** any AI, or the owner, can make a plugin the app accepts.

**Read:** S2, S8, S9, S14.

- **3a** Export Context button (S9.1–S9.5, S9.7).
- **3b** Import AI Draft (S9.6).
- **3c** First visual builder, drag-and-drop plus outline/form editing, for what the engine already supports (S8).

**Done when:**

- The S9.8 automated tests pass.
- The fresh-AI test has been run, or is marked UNVERIFIED.
- A plugin made in the builder exports, imports and runs.

## Phase 4: Big hubs

**Goal:** full multi-screen plugins.

**Owner decides first:**

- Storage limit for journals and notes. The starting 64 KB is too small; the AI proposes a limit with reasons.
- On-device AI: off by default (rule-based only). It needs a verified local implementation and explicit approval.

**Read:** S3, S6, S7, S10, S12 (journal behavior), S14.

- **4a** Multi-screen local-domain model: routes, collections, search, drafts, history, migrations, quotas.
- **4b** Psycho-Cybernetics.
- **4c** Second Brain Notes (separate approval after 4b).
- **4d** Journal hub.

**Done when:** each imports and passes its fixtures, and its data survives update and uninstall.

## Phase 5: Inside the app

**Goal:** plugins can add to the app’s own screens.

**Owner decides first:** Growth or Systems for the fourth tab, and which Home layout is right. Until decided, keep what the native app does.

**Read:** S6, S7, S12, S13, S14.

- **5a** Typed host projections and commands.
- **5b** Contribution registry: HOME_CARD, QUICK_ACTION, SYSTEMS_SPECIALIST_HUB, GROWTH_HUB, INSIGHTS_TOOL, TIME_BLOCK_COMPANION, SETTINGS_SECTION, SEARCH_PROVIDER.
- **5c** One full-feature hub that uses them.

**Done when:** each contribution works, a broken plugin leaves the host screen usable, and no host metric is made up.

## Phase 6: Looks, sounds and finish

**Goal:** design and media packs, the full builder, and a releasable app.

**Owner decides first:** whether to add ringtone selection, and which watch, if any.

**Read:** S8, S11, S13, S14, S15.

- **6a** Themes, fonts and animations, with their editors.
- **6b** In-app audio packs.
- **6c** Ringtone selection (native work: separate approval).
- **6d** Watch/dial catalog preview; real sync only after a watch is chosen (separate approval).
- **6e** Full builder: every workspace.
- **6f** Final tests: device, process death, backup, migration, rollback, preview parity, capability review, release hardening.

If 6c or 6d is declined or blocked, record why and continue only with the owner’s OK.

**Done when:** every wanted feature works with evidence, or is listed as unsupported with the reason.

## When is the platform finished?

Do not call the whole-app platform complete after Daily Calm. Full-feature extensibility needs at least one substantial Tier-2 domain, one Tier-3 contribution, one constrained Tier-4 extension and their native tests. Report every wanted feature that is not yet supported.

## Report format

After each **step**, give this short report:

```text
STEP:
STATUS:
FILES_CHANGED:
COMMANDS_AND_RESULTS:
NOT_DONE:
NEXT_STEP:
```

At the end of each **phase**, also give the full report:

```text
STATUS:
PHASE:
PLAIN_ENGLISH_SUMMARY:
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
WANTED_SCOPE_STATUS:
EXPORT_CONTEXT:
AI_DRAFT_IMPORT:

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

# Part 3: Specifications

## S1. Host contract

Implement or document the host contract only after the audit identifies the correct native source root.

The host must publish generated, versioned artifacts based on actual source and tests. These are also the source for Export Context (S9):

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

## S2. Package format and validator

Support both:

```text
.bloomplugin ZIP archive
validated normal folder
```

Both inputs must produce the same internal validated package representation.

A third input, the single-file AI draft (S9.6), is converted into that same representation. A draft arrives without checksums: the app validates it fully and then generates them. A ZIP or folder that carries checksums must still match them.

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
^[a-z][a-z0-9]*(\.[a-z0-9]+(-[a-z0-9]+)*)+$
```

Match the whole string. Hyphens are allowed only between letters or digits, after the first segment.

Test cases that must pass: `org.cairn.daily-calm-checkin`, `org.cairn.psycho-cybernetics`, `org.cairn.second-brain`.
Test cases that must be rejected: `org.cairn.-notes`, `org.cairn.notes-`, `org.cairn..notes`, `org/cairn/notes`.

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

### Package layout

```text
<plugin-slug>-<version>/
├── manifest.json
├── graph/        screens.json, workflows.json, selectors.json, commands.json
├── tests/        valid-submit.json, invalid-submit.json, offline-reopen.json, expected-results.json
├── assets/       icon.svg
├── migrations/   README.md
├── docs/         README.md, CAPABILITIES.md, DATA_MODEL.md, PRIVACY.md, CHANGELOG.md
├── checksums.sha256
└── SIGNATURE_STATUS.txt
```

### Also denied

Arbitrary Kotlin, Java or JavaScript, WebView or HTML runtimes, reflection and class loaders, process execution and arbitrary Android Intents.

## S3. Runtime and storage isolation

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

### Starting limits

- Up to 100 nodes per graph, nesting depth 10, no cycles or recursion.
- Default storage: 500 records / 64 KB, configurable per tier.
- NEEDS_DECISION: a larger quota for journals, notes and transcripts.

## S4. Orphaned data, export/import and re-link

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

## S5. Lifecycle and rollback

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

## S6. Plugin tiers and extension registry

### Tiers

The platform has five different extension levels. They must not be confused:

```text
Tier 1: bounded local applet
Tier 2: substantial local domain plugin
Tier 3: host-surface contributor
Tier 4: host-mediated device/media/design extension
Tier 5: privileged native host module
```

A plugin is not required to be a tiny card. It may become a substantial feature or hub when the host exposes the correct typed contracts. However, the host must not pretend that a generic graph alone can safely express every feature.

#### Tier 1 — Bounded local applet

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

#### Tier 2 — Substantial local domain plugin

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

#### Tier 3 — Host-surface contributor

Examples:

- Home/Today card;
- Quick Action;
- Growth/Systems specialist hub;
- Insights tool;
- Settings section;
- search result provider;
- Time Blocking companion panel.

A Tier-3 plugin contributes to an approved host surface through a versioned projection and host-controlled placement. It does not directly edit host tables or replace host navigation.

#### Tier 4 — Host-mediated design/media extension

Examples:

- theme variant;
- theme editor within semantic limits;
- font pack;
- animation style pack;
- in-app audio pack;
- ringtone preview and selection request;
- watch/dial catalog preview.

These require dedicated host APIs, asset validation, performance budgets, licensing/provenance metadata, accessibility checks, and explicit capability review. They are not automatically available to arbitrary packages.

#### Tier 5 — Privileged/native host module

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

### What full-feature plugins can do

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

### Extension registry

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

### What the host and plugin each own

#### Host-owned invariants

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

#### Plugin-owned freedom within contracts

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

#### Shared contract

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

### Feasibility matrix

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

## S7. Host data, commands and domain packages

### Projections and commands

A complete whole-app plugin platform cannot keep every host read/write permanently all-or-nothing. It must expose narrow, versioned projections instead of raw entities.

#### Projection definition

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

#### Host command definition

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

### Domain packages

A generic graph is not enough for every substantial feature. Add domain schemas that compile into the same validated runtime.

#### Journal domain package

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

#### Local knowledge/second-brain package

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

#### Life-system/hub package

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

#### Time Blocking extension package

A plugin may define:

- block templates;
- focus modes;
- review tools;
- local block annotations;
- companion panels;
- recovery prompts;
- visualization variants.

The host remains authoritative for alarms, canonical block records, recurrence, conflict policy, and persistence migrations. A plugin cannot create a second scheduling engine.

## S8. Visual builder

### Core editor rules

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

### Authoring workspaces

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

#### App outline

Shows hubs, routes, screens, modals, sheets, and host-surface contributions.

#### Component library

Reusable, versioned components with typed slots and accessibility behavior.

#### Data model

Defines plugin-owned records, relationships, indexes, constraints, migrations, quotas, and export/import behavior.

#### Workflows

Defines state machines and typed commands, not arbitrary code.

#### Host contributions

Defines Home cards, Quick Actions, specialist hub entries, Insights tools, Settings sections, and projections/commands requested.

#### Theme and assets

Defines semantic tokens, fonts, audio, icons, images, animation presets, licenses, budgets, and fallbacks.

#### Accessibility

Runs contrast, labels, focus order, touch target, large text, reduced motion, and non-drag checks.

#### Tests and simulator

Runs deterministic fixtures against the same graph/domain model used by the native interpreter.

#### Package review

Shows final capability/data/asset/performance summary and blocks export until all errors are resolved.

### Workspace rules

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

### Phone layout

- Touch targets at least 48dp; no desktop layout squeezed onto a phone.
- Layout containers: column, row, card, grid, spacer, tabs.

## S9. Export Context and Import AI Draft

### S9.1 Purpose

One button produces one Markdown file that gives an AI with no repository access and no earlier chat everything it needs to design, write, check and hand back a plugin for this exact app build.

### S9.2 Button and flow

- Button label: `Export Context`.
- Location: the Plugins hub, and also the builder's Package review/export workspace once the builder exists.
- Flow: tap, read what is included and excluded, preview, save with the Android system create-document picker.
- File name: `cairn-ai-context_v<appVersion>_<YYYY-MM-DD>.md`.
- Show the file size before saving.
- Works offline, with no network, new permission or manifest change. A share option that needs a manifest change is NEEDS_DECISION.
- A cancelled or failed save is never reported as success.
- Optional text box: “What do you want to make?”
- Optional: attach one plugin’s package files, never its stored records, so an AI can update it.

### S9.3 Source of truth

- Generate versions, manifest fields, node types, capabilities, limits, routes, slots, tokens, contribution types, projections, commands and error codes from the same registries the validator, interpreter and host use.
- Ship written guidance as a versioned template inside the app.
- Write UNKNOWN for anything that cannot be generated. Never guess.
- Mark every feature AVAILABLE, PLANNED or NOT SUPPORTED. AVAILABLE comes from a build-time list of features whose tests passed.
- Describe the native app only. Web-preview behavior is never presented as available.
- Never truncate silently. A smaller single-tier export is DEFERRED; if added, it must list what it leaves out.

### S9.4 Required contents of the exported file

Start with a table of contents and a one-page summary of the rules that must not be broken. Use stable section numbers.

1. **Instructions to the AI:** its role; this file is its only source of truth about the app; never invent fields, nodes, capabilities or checksums; ask when unclear.
2. **Stamp:** app name, application ID, version name and code, plugin API version, package format version, generation date.
3. **The app:** purpose, every screen and route, navigation, back behavior, what each area does, glossary, host shell rules.
4. **Availability table:** every item in the wanted-features table with its current status.
5. **Plugin system:** tiers, capabilities, denied content, protected systems, lifecycle states, trust and quarantine.
6. **Package format:** folder layout; every manifest field with type, required or optional, limits and example; ID rule; versioning; host compatibility range.
7. **Building blocks:** every node type with inputs, outputs, properties, limits and an example; workflows/state machines, selectors, commands.
8. **Data:** schemas, field types, quotas, indexes, migrations, export/import, orphaned data, re-linking.
9. **Screens and design:** slots, layout rules, theme tokens, typography, touch targets, accessibility, required states (loading, empty, error, offline, quota, quarantined), non-diagnostic copy rules.
10. **Host contributions:** each type, its projections and commands with input and output schemas, budgets, failure fallback.
11. **Design and media packs:** theme, font, animation, audio, ringtone request and watch-dial rules.
12. **Validation:** every rejection rule and stable error code, with cause and fix.
13. **Tests:** fixture format, required fixtures, simulator behavior.
14. **AI workflow:** S9.5 in full.
15. **Working examples:** at least one complete plugin with every file in full, one per AVAILABLE tier, taken from bundled samples that pass the build’s own tests.
16. **Plugin roadmap and guidelines:** building a large plugin in working slices, naming, versioning, updating without losing data, performance, privacy.
17. **Delivery and report:** the draft format in S9.6 and a report template.
18. **Known limitations and changelog.**
19. **Plugin request:** the user’s words, or blank. If blank, the AI asks.

### S9.5 AI workflow the exported file must teach

1. Read the whole file. If it cannot, say which parts were not read.
2. Restate the request in plain language.
3. Pick the tier and check every needed part against the availability table.
4. For anything unavailable, report `HOST API REQUIRED / NOT CURRENTLY SUPPORTED` before building. Offer the closest supported version, and write a short host change request the user can give to the coding AI. Never fake the feature.
5. Ask only questions that change the design.
6. Propose screens, data, capabilities and tests, then wait for the user’s OK.
7. Build one working slice, then extend it.
8. Check the result against every validation rule.
9. Write the test fixtures.
10. Deliver the draft with an honest report: checked by reading, actually run, and untested.
11. When the user pastes app error codes, fix the causes and return the whole corrected draft.

### S9.6 Import AI Draft (the way back into the app)

Many chat AIs cannot create a ZIP or compute real checksums. Add `Import AI Draft`:

- Accept one JSON file or pasted text (suggested name `<plugin>.bloomdraft.json`).
- Text files only. Fonts, audio and other binary assets are added later through the builder.
- Apply the same path, size, duplicate-key, schema, graph and capability checks as any package (S2).
- Generate checksums after validation. The AI never writes them.
- Mark the result local and unsigned.
- Show the capability and data summary before staging.
- Warn if the draft was written from an older export.
- On failure, show error codes with a `Copy errors` button.

Starting shape (the real schema is frozen with the host contract):

```json
{
  "draftFormat": 1,
  "contextVersion": "<stamp from the export>",
  "files": [
    { "path": "manifest.json", "content": "..." },
    { "path": "graph/screens.json", "content": "..." }
  ]
}
```

### S9.7 Privacy and safety

- Never include journal entries, notes, check-ins or any stored records; PIN or security data; keys or signing details; backups; device or account identifiers; file system paths; app source code.
- Installed plugin IDs and versions are included only if the user turns that on.
- Put user-typed text in clearly marked data blocks, not in the instructions.
- Remind the user that sending the file to an outside AI shares its contents.

### S9.8 Acceptance tests

- **Completeness (automated):** everything the validator knows appears in the export, and the export names nothing the validator rejects.
- **Examples (automated):** every example imports and passes its fixtures.
- **Privacy (automated):** with seeded records and a test PIN, none of it appears in the export.
- **Offline and failure:** export works in airplane mode; a cancelled save reports no success.
- **Repeatable:** the same build and options give the same content apart from the date.
- **Fresh-AI test:** give only the exported file to an AI with no other context. Ask for a small plugin, a multi-screen journal (once Tier 2 is AVAILABLE) and something unsupported. The first two must import and pass fixtures without extra explanation; the third must be reported as unsupported. Try at least two different AIs. UNVERIFIED until actually run.

## S10. Reference plugins and content integrity

### Reference plugins

Do not build three complex reference plugins before the host runtime passes its own acceptance tests. Build in this order:

#### Reference 1 — Daily Calm Check-in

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

#### Reference 2 — Psycho-Cybernetics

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

#### Reference 3 — Second Brain Notes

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

### Plugin IDs and sources

- `org.cairn.daily-calm-checkin` (Tier 1).
- `org.cairn.psycho-cybernetics` (Tier 2), based on Maxwell Maltz’s *Psycho-Cybernetics*; reflection, not therapy.
- `org.cairn.second-brain` (Tier 2), based on Zettelkasten notes and the PARA method.

### Research and content integrity

Do not describe Psycho-Cybernetics, Zettelkasten, PARA, Feynman recall, or other frameworks as medical treatment or guaranteed science.

If external research is used:

- identify the source;
- distinguish source claims from product design decisions;
- avoid unsupported therapeutic promises;
- preserve user autonomy;
- provide non-diagnostic language;
- do not add claims merely because they sound scientific.

If research cannot be verified in the current environment, label it `UNVERIFIED` rather than fabricating citations.

## S11. Themes, fonts, animation, audio and watch dials

### Themes

A theme plugin is not permission to replace every host color arbitrarily.

#### Safe theme extension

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

#### Theme editor behavior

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

### Fonts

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

### Animation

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

### Audio and ringtone

Separate these products:

#### In-app audio pack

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

#### Ringtone selection request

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

### Watch/dial chooser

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

### Editor behavior

These are separate editor domains sharing one host asset pipeline.

#### Theme editor

Provides live previews of Home, Time Blocking, Growth/Systems, Insights, plugin detail, errors, dark mode, large text, high contrast, and reduced motion. Invalid contrast blocks apply. Every apply creates rollback metadata.

#### Font editor

Provides font family, weight, role scope, language support, fallback, large-text preview, and readability warning. Global application requires host approval; plugin-only font scope is safer default.

#### Animation editor

Provides finite state transitions, duration, easing, preview, reduced-motion alternative, and performance warning. It cannot export arbitrary frame code or infinite loops.

#### Audio editor

Provides asset list, format/length/size validation, preview, volume/focus behavior, scope, license/provenance, and delete/reset behavior. Alarm audio is outside ordinary plugin authority.

### Watch/dial chooser screen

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

## S12. App screen and behavior contracts

### Information architecture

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

### Global shell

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

### Shared state machine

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

### Home / Today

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

### Time Blocking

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

### Growth / Systems / hubs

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

### Quick Actions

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

### Insights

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

### Journal and large hubs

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

### Extension failure handling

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

## S13. Native and preview parity

Record decisions in `docs/UI_PARITY_LEDGER.md`. The PDF mentioned below is available only if the owner attaches it.

### Parity contract

The supplied PDF is an evidence record of observed differences between the native Android app and the AI Studio web preview. It documents nine captured screens and states that more than 100 additional UI, copy, modal, interaction, and feature differences remain unuploaded. Therefore, the PDF is not a complete app inventory, but every documented difference must be tracked rather than ignored.

#### Global shell parity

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

#### Home/Today parity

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

#### Time Blocking parity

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

#### Quick Actions parity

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

#### Growth/Systems parity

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

#### Insights parity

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

#### Omitted-surface parity backlog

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

### Parity decision record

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

### Observed differences

| Area | Native app | Web preview |
|---|---|---|
| Style | Script display font, capsule buttons | Sans-serif, 12–16px rounded rectangles |
| Fourth tab | Growth, with 12 Growth Lab hubs | Systems, with a Specialist Hubs (11) drawer |
| Header | No separate shield icon | Shield icon beside the bell on Home |
| Home | Daily Focus Stone, split Recall due and Next cue tiles, “Plugins & Visual Builder (0 active)” card | Life Systems onboarding, Immediate Context group, “Plugins & Builder (0)” card |
| Time Blocking | Now/Plan/Review below date card; Quick Add at bottom | Mode bar, Log past time and Tools on top; 7-day strip; Adenosine Clearance Window indicator; Quick Add above timeline with 15/25/45m and Next gap/Now/Unscheduled chips |
| Quick Actions | 12-tile grid | 8 tiles plus two full-width rows |
| Insights | 5-axis radar | Progression card, tool grid, 4-axis radar (Learn, Build, Body, Mind) |

For each item, record canonical behavior, evidence, native status, preview status, shared fixture, and unresolved decision. A visual screenshot match is insufficient if click behavior, data ownership, persistence, or accessibility differs.

## S14. Tests and acceptance

### Acceptance tests

At minimum, add and run the tests below, plus the Export Context and AI draft tests in S9.8:

#### Host/package security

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

#### Storage/data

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

#### Lifecycle

- staging;
- enable;
- disable;
- quarantine after repeated failure;
- uninstall;
- rollback;
- host usability after plugin failure.

#### Native UI/editor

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

#### Protected boundaries

- alarm lock remains green;
- Direct Boot unchanged;
- security behavior unchanged;
- application identity unchanged;
- migrations unchanged unless explicitly required and tested;
- backup/import unchanged or fully tested;
- protected hashes unchanged.

### Whole-app acceptance questions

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
Can a fresh AI with only the exported context file make a plugin that imports and passes?
Are alarms, security, identity, migrations, and backup/import protected?
```

Also confirm that the editor authors supported features without raw code. Any NO, UNKNOWN, UNVERIFIED or NEEDS_DECISION must appear in the report. It must not be hidden by calling the platform “fully extensible.”

## S15. APK and build rules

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
