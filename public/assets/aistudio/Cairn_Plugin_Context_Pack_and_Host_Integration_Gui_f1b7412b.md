# Cairn Plugin Context Pack and Host Integration Guide

## 1. Purpose

This guide defines how an AI should receive enough context to create a Cairn/BloomQuest plugin safely, how the plugin should blend into the existing native Android app, what belongs inside a plugin package, what remains host-owned, and how every package is checked before installation.

A plugin is not a second application and not a collection of arbitrary source files copied into the Cairn repository. The preferred plugin is a portable, offline, declarative package that the native Cairn host validates and interprets.

The host application remains responsible for identity, navigation, lifecycle, persistence boundaries, security, accessibility enforcement, theme tokens, backup policy, and protected alarms. The plugin contributes approved content, typed data, and bounded actions inside host-controlled slots.

---

## 2. Two different things must not be confused

There are two valid deliverables, and they have different formats.

### A. Plugin package

This is what a user obtains from any coding AI and imports into Cairn. It should normally contain JSON, Markdown, SVG/assets, test fixtures, and checksums. It must not contain executable Android code.

Example:

```text
daily-calm-checkin-1.0.0.bloomplugin
```

### B. Host platform source change

This is a change to the Cairn repository that implements or extends the plugin platform itself: schema models, parser, validator, isolated storage, interpreter, host UI slots, editor, capability broker, and tests.

Only the host platform source may contain Kotlin/Compose/TypeScript code, and it must be reviewed as a normal application change. A plugin AI must not silently edit these host files.

A coding AI generating a plugin returns package files. A coding AI implementing the platform returns a reviewed source patch plus tests. These are separate workflows.

---

## 3. What context an AI must receive

Do not send the entire repository blindly to every AI. Provide a versioned, sanitized plugin context pack containing only the information needed to author against the current host contract.

The context pack must contain:

```text
cairn-plugin-context-v1/
├── CONTEXT_MANIFEST.json
├── HOST_COMPATIBILITY_PROFILE.json
├── PLUGIN_API_SCHEMA.json
├── GRAPH_NODE_CATALOG.json
├── CAPABILITY_CATALOG.json
├── UI_SLOT_CATALOG.json
├── THEME_TOKEN_CATALOG.json
├── ACCESSIBILITY_RULES.md
├── STORAGE_CONTRACT.md
├── PACKAGE_FORMAT.md
├── VALIDATION_RULES.md
├── TEST_FIXTURE_FORMAT.md
├── SAMPLE_PLUGIN/
│   ├── manifest.json
│   ├── graph/
│   ├── tests/
│   └── docs/
├── PROTECTED_BOUNDARIES.md
├── KNOWN_LIMITATIONS.md
└── CHANGELOG.md
```

The context pack must be generated from the current host source/build configuration. Historical documents may be included only in a clearly marked `historical/` section and must never override the current compatibility profile.

### Context manifest

`CONTEXT_MANIFEST.json` must identify:

```json
{
  "contextFormatVersion": 1,
  "hostProductId": "io.github.mobinis.cairn",
  "hostVersionName": "3.5.0",
  "hostVersionCode": 36,
  "pluginApiVersion": "1.0.0",
  "packageFormatVersion": 1,
  "generatedFromSourceRevision": "unknown-or-verified-revision",
  "generatedAt": "2026-12-07T00:00:00Z",
  "sourceStatus": "VERIFIED|UNKNOWN",
  "signingStatus": "DEBUG|RELEASE|UNKNOWN",
  "warning": "Use the current host profile, not historical claims."
}
```

If the source revision or signing status cannot be verified, use `UNKNOWN`. Never invent a Git commit or release identity.

### Host compatibility profile

`HOST_COMPATIBILITY_PROFILE.json` must publish:

- host product ID and version;
- plugin API version and compatibility range;
- package format version;
- supported graph node types;
- supported value types;
- maximum graph nodes and depth;
- maximum text, list, asset, and package sizes;
- execution timeout and cancellation rules;
- available UI slots;
- available capability IDs;
- capability permission levels;
- plugin storage quota;
- lifecycle states;
- migration and rollback rules;
- backup/import behavior;
- accessibility requirements;
- theme-token requirements;
- offline behavior;
- protected boundaries;
- known unsupported features.

### Node catalog

`GRAPH_NODE_CATALOG.json` must describe every node the editor or runtime accepts. Each node requires:

- stable node type ID;
- schema version;
- input names and types;
- output names and types;
- required fields;
- validation rules;
- execution cost;
- side effects;
- allowed host slots;
- accessibility requirements;
- offline behavior;
- test fixtures;
- whether it is available to third-party packages.

Unknown nodes fail closed. The editor must not offer nodes that the native interpreter does not support.

### Capability catalog

`CAPABILITY_CATALOG.json` must describe:

- capability ID;
- version;
- read/write classification;
- privacy classification;
- permission prompt behavior;
- input/output schema;
- quota;
- failure states;
- offline behavior;
- audit fields;
- whether it is enabled for third-party plugins.

The initial first-plugin catalog should allow only:

```text
plugin.metadata
plugin.storage
plugin.themeTokens
plugin.localComputation
```

Host read selectors, host writes, notifications, media, contacts, location, microphone, camera, network, and alarms should remain unavailable until separately reviewed.

### UI slot catalog

`UI_SLOT_CATALOG.json` must define where plugins may appear. A slot requires:

- stable slot ID;
- screen/location;
- maximum cards/nodes;
- maximum height or layout budget;
- supported node types;
- navigation behavior;
- lifecycle behavior;
- privacy/lock-screen behavior;
- accessibility semantics;
- empty/loading/error behavior;
- whether the slot is available in large text and reduced-motion modes.

Initial safe slots may include:

```text
approved.plugin.quickAction
approved.plugin.detail
approved.plugin.settings
```

A plugin must not replace the host bottom navigation, top-level navigation, alarm UI, lock-screen alarm activity, or security screens.

---

## 4. How a plugin blends with the rest of Cairn

A plugin should feel like a native Cairn feature without pretending to own the application shell.

### Visual blending

The host supplies:

- typography;
- colors and semantic status tokens;
- spacing;
- corner radii;
- elevation and borders;
- dark-theme behavior;
- high-contrast behavior;
- reduced-motion behavior;
- safe-area insets;
- minimum touch targets;
- accessibility semantics;
- loading/error/empty patterns.

The plugin supplies content and structure, not arbitrary styling. It should request theme tokens by semantic name such as `surfacePrimary`, `textPrimary`, `statusWarning`, or `accentFocus`, rather than inserting raw colors.

A plugin may provide an icon or illustration only within host size, contrast, and asset rules. It must not introduce a competing brand, full-screen visual language, tiny controls, or a desktop-style canvas.

### Interaction blending

Every plugin action must have:

- a readable label;
- a visible state;
- an accessible description;
- a validation result;
- a disabled or unavailable explanation;
- an error/recovery path;
- a non-drag alternative where spatial interaction is offered;
- a minimum 48dp native touch target;
- deterministic behavior after retry or process recreation.

A plugin may use drag-and-drop inside the editor, but installed plugin users must never need to drag precisely to use the plugin. The editor requires a list/outline fallback, keyboard navigation where applicable, and form-based editing.

### Navigation blending

The host opens a plugin through a host-owned route. A plugin cannot add arbitrary Android activities or navigation destinations. The host controls back behavior, deep links, lifecycle, title treatment, lock-screen privacy, and restoration.

The plugin receives a stable route or slot context such as:

```text
plugin://org.cairn.daily-calm-checkin/detail
```

This is a logical host route, not permission to register an Android Activity.

### Data blending

Plugin-owned records remain visibly plugin-owned. The host may display a plugin card in Today or another approved slot, but the plugin does not replace or rewrite host records.

The first plugin should have:

```text
plugin ID: org.cairn.daily-calm-checkin
storage namespace: org.cairn.daily-calm-checkin
host data read: none
host data write: none
network: denied
alarms: denied
notifications: denied
```

If a later plugin needs host data, it must use a versioned, redacted selector. If it needs to change host data, it must use a narrow idempotent host command. It must never receive raw Room entities, DataStore handles, canonical event logs, alarm records, or security objects.

### Failure blending

A plugin failure must degrade locally. The host must remain usable. If a plugin is invalid, crashes, times out, exceeds quota, or fails migration:

- disable or quarantine that plugin;
- show a readable error;
- keep host screens available;
- preserve valid neighboring plugin data;
- retain rollback information;
- avoid changing alarms or host persistence.

---

## 5. Recommended plugin package structure

The canonical package is a `.bloomplugin` ZIP with this internal structure:

```text
org.cairn.daily-calm-checkin-1.0.0.bloomplugin
├── manifest.json
├── graph/
│   ├── screens.json
│   ├── workflows.json
│   ├── selectors.json
│   └── commands.json
├── tests/
│   ├── valid-submit.json
│   ├── invalid-submit.json
│   ├── offline-reopen.json
│   └── expected-results.json
├── assets/
│   └── icon.svg
├── migrations/
│   └── README.md
├── docs/
│   ├── README.md
│   ├── CAPABILITIES.md
│   ├── DATA_MODEL.md
│   ├── PRIVACY.md
│   └── CHANGELOG.md
├── checksums.sha256
└── SIGNATURE_STATUS.txt
```

A normal folder with the same internal structure may be accepted for development import. The folder importer and ZIP importer must produce the same validated internal representation.

### What must not be inside the package

Do not include:

- APK, AAB, DEX, JAR, native `.so`, executable, shell script, or arbitrary binary;
- Kotlin, Java, unrestricted TypeScript/JavaScript, or WebView source intended for execution;
- Android manifest, Gradle files, Activities, Services, Receivers, Workers, or notification-channel declarations;
- raw host database exports;
- credentials, API keys, tokens, PIN data, private journals, alarm details, or personal backups;
- files that attempt path traversal or symlink escape;
- hidden files that alter behavior outside the declared schema.

Source code may be included as human-readable documentation or an editor-side generator artifact only if the host ignores it and the package remains fully defined by the validated declarative files. The runtime must never execute it.

---

## 6. Plugin manifest requirements

Every manifest must declare:

- `formatVersion`;
- `pluginId`;
- semantic `version`;
- display name and description;
- author/provenance;
- host compatibility range;
- entrypoints;
- capabilities;
- storage namespace and quota;
- network policy;
- alarm/notification policy;
- assets;
- integrity hashes;
- migration version;
- accessibility/localization status;
- human review status.

Example first-plugin capability declaration:

```json
{
  "capabilities": [
    "plugin.metadata",
    "plugin.storage",
    "plugin.themeTokens",
    "plugin.localComputation"
  ],
  "hostDataRead": [],
  "hostDataWrite": [],
  "network": {"allowed": false},
  "alarms": {"allowed": false},
  "notifications": {"allowed": false}
}
```

---

## 7. How any AI should create a plugin

The AI should not receive a vague request such as “make a Cairn plugin.” Give it:

1. This context pack.
2. The current `HOST_COMPATIBILITY_PROFILE.json`.
3. The current node catalog.
4. The current capability catalog.
5. The current UI slot catalog.
6. The user-facing plugin idea.
7. The required offline and accessibility rules.
8. The requirement to return files, tests, hashes, and an integration report.

Use this authoring prompt:

```text
Create a Cairn declarative plugin package using the attached plugin context pack and current HOST_COMPATIBILITY_PROFILE.json.

Do not edit the Cairn host application. Do not invent nodes, capabilities, routes, storage APIs, or host selectors. Use only IDs present in the supplied catalogs. If a required capability or node is unavailable, return NEEDS_DECISION or UNSUPPORTED instead of guessing.

Return a complete .bloomplugin package directory, a human-readable submission report, all test fixtures, expected results, checksums, capability/data-effect table, privacy statement, known limitations, and exact validation commands.

The package must be offline, deterministic, accessible, theme-compatible, and isolated to plugin-owned data. Do not include APK, AAB, DEX, JAR, SO, executable, arbitrary Kotlin/Java, unrestricted JavaScript, WebView, network code, credentials, host database data, alarms, reminders, notifications, background services, or security/identity changes.

The package is not accepted until the host validator passes it and the native host can install, render, persist, disable, quarantine, uninstall, and roll it back safely.
```

---

## 8. Complete validation process

### Check 1 — Context compatibility

Verify that the plugin was authored against the current host profile, plugin API, package format, node catalog, capability catalog, and slot catalog. Reject stale context packs unless compatibility is explicitly allowed.

### Check 2 — File and archive safety

Reject path traversal, symlinks, duplicate paths, unsupported binary payloads, oversized files, decompression bombs, invalid UTF-8, duplicate manifest keys, and hidden executable content.

### Check 3 — Schema validation

Validate manifest, graph, types, required fields, references, node IDs, capability IDs, host compatibility, depth, node count, text length, asset limits, and execution budget.

### Check 4 — Behavior validation

Run deterministic fixtures for valid input, invalid input, empty state, offline state, storage quota, process recreation, disable, quarantine, rollback, and removal. The package must produce the expected results without network or wall-clock dependence unless a clock fixture is supplied.

### Check 5 — Capability review

Compare declared capabilities against actual graph usage. Any undeclared capability fails validation. Any capability outside the current allowlist fails validation.

### Check 6 — Host boundary review

Prove that no plugin path reaches:

- deep alarms;
- `AlarmManager`;
- Direct Boot;
- alarm receivers/services/watchdogs;
- protected notification channels;
- host Room/DataStore/canonical-vault tables;
- PIN/security state;
- application identity/signing/manifest;
- arbitrary filesystem or network access.

### Check 7 — Native integration

Install only into staging. Validate before execution. Display the capability and data-effect summary. Create isolated storage. Render through a native host-owned slot. Test save/reopen, process death, offline behavior, disable, quarantine, uninstall, and rollback.

### Check 8 — Preview parity

Only after native behavior exists, use the same package fixtures in the preview. The preview cannot claim a capability the native host does not support. Browser limitations must appear as unavailable states, not fake success.

### Check 9 — Artifact and continuity evidence

Record package hash, plugin ID/version, host API, host build, validator version, test results, install state, storage namespace, and exact files changed. Mark the package `DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED` until trust/signing is implemented.

---

## 9. What the AI must return before integration

Every AI plugin response must contain:

```text
PLUGIN_NAME:
PLUGIN_ID:
PLUGIN_VERSION:
PACKAGE_FORMAT_VERSION:
HOST_PLUGIN_API_RANGE:
FILES_INCLUDED:
FILES_MISSING:
NODE_TYPES_USED:
CAPABILITIES_DECLARED:
CAPABILITIES_ACTUALLY_USED:
HOST_DATA_READ:
HOST_DATA_WRITTEN:
PLUGIN_DATA_STORED:
STORAGE_NAMESPACE:
STORAGE_QUOTA:
NETWORK_USED: yes/no
ALARMS_USED: yes/no
NOTIFICATIONS_USED: yes/no
BACKGROUND_WORK_USED: yes/no
EXECUTABLE_CODE_INCLUDED: yes/no
MIGRATIONS_INCLUDED: yes/no
BACKUP_BEHAVIOR:
TEST_FIXTURES_INCLUDED:
EXPECTED_TEST_RESULTS:
KNOWN_LIMITATIONS:
UNSUPPORTED_REQUESTS:
CHECKSUM_FILE:
SIGNATURE_STATUS:
HUMAN_REVIEW_STATUS:
```

An AI must not say “safe” or “compatible” without returning this information.

---

## 10. Current implementation status warning

The synced repository inspected during the current audit does not contain the new plugin runtime or editor files described in another AI session. The architecture is specified, but the host implementation must be synchronized into the actual Git repository before any generated plugin can be installed.

The first safe development sequence is therefore:

1. Implement and test the host profile and schema.
2. Implement package validation.
3. Implement isolated plugin storage.
4. Implement the native interpreter for plugin-local data only.
5. Implement one host-owned UI slot.
6. Implement the native first-plugin screen.
7. Implement install/disable/quarantine/rollback.
8. Implement the visual editor against the same schema.
9. Generate and validate Daily Calm Check-in.
10. Test native behavior and protected boundaries.
11. Add preview parity.
12. Expand capabilities only after the first plugin passes all gates.

Do not start with arbitrary host writes, notifications, alarms, cloud sync, or marketplace features.
