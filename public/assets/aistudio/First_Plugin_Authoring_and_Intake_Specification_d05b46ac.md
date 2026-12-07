# First Plugin Authoring and Intake Specification

## Plugin: Daily Calm Check-in

This is the first reference plugin for the Cairn/BloomQuest plugin platform. It is intentionally small so that the package format, visual editor, native interpreter, offline import, isolated storage, validation, rollback, and native/preview parity can be checked before larger plugins are attempted.

The plugin records a short user-entered check-in in plugin-owned storage. It does not create alarms, schedule reminders, access private host records, use the network, execute code, or modify host Room/DataStore tables.

The plugin must be usable when authored by any coding AI that follows this specification. The AI must return the package files and metadata, not silently edit the main application or invent unsupported host APIs.

---

## 1. What an AI must return

Every AI-generated plugin submission must contain a complete package directory with this minimum structure:

```text
daily-calm-checkin/
├── manifest.json
├── graph/
│   ├── screens.json
│   ├── workflows.json
│   ├── selectors.json
│   └── commands.json
├── tests/
│   ├── valid-submit.json
│   ├── empty-submit-rejected.json
│   └── offline-reopen.json
├── docs/
│   ├── README.md
│   ├── CAPABILITIES.md
│   ├── DATA_MODEL.md
│   └── CHANGELOG.md
├── assets/
│   └── icon.svg
└── checksums.sha256
```

A ZIP package may then be created as:

```text
daily-calm-checkin-1.0.0.bloomplugin
```

The AI must also return a human-readable submission report:

```text
SUBMISSION_REPORT.md
```

The report must list the package ID, version, files, hashes, capabilities, storage fields, host data accessed, host data changed, permissions requested, network behavior, alarm behavior, known limitations, test fixtures, and exact commands used to validate the package.

If the AI cannot provide any required file, it must mark that item `MISSING` instead of inventing it.

---

## 2. Required manifest

`manifest.json` must be canonical JSON with stable formatting and no duplicate keys. The first package should use a structure equivalent to:

```json
{
  "formatVersion": 1,
  "pluginId": "org.cairn.daily-calm-checkin",
  "version": "1.0.0",
  "displayName": "Daily Calm Check-in",
  "description": "An optional short offline check-in stored in plugin-owned data.",
  "author": {
    "name": "AI-generated reference plugin",
    "source": "user-provided or AI-generated package",
    "contact": ""
  },
  "hostCompatibility": {
    "pluginApi": ">=1.0.0 <2.0.0",
    "minimumHostVersion": "3.5.0"
  },
  "entrypoints": {
    "screens": ["screen.dailyCalmCheckin"],
    "commands": ["command.submitCheckin"]
  },
  "capabilities": [
    "plugin.metadata",
    "plugin.storage"
  ],
  "storage": {
    "namespace": "org.cairn.daily-calm-checkin",
    "schemaVersion": 1,
    "quotaBytes": 65536,
    "retention": "user-controlled"
  },
  "network": {
    "allowed": false
  },
  "alarms": {
    "allowed": false
  },
  "assets": ["assets/icon.svg"],
  "integrity": {
    "algorithm": "sha256",
    "manifestHashRequired": true,
    "filesHashRequired": true
  },
  "provenance": {
    "generatedBy": "",
    "generatedAt": "",
    "sourcePrompt": "",
    "humanReviewed": false
  }
}
```

The platform may rename fields after the native schema is finalized, but the package must not silently change meaning. The host compatibility profile is authoritative.

Unsigned AI-generated packages are development artifacts until the trust/signing policy is decided. A SHA-256 checksum proves integrity of the copied file; it does not prove author identity or trust.

---

## 3. Allowed behavior

The first plugin may:

- show a host-owned card or plugin detail screen;
- show a form with one optional check-in value;
- accept one of `calm`, `mixed`, or `strained` as a user-selected state;
- accept an optional short note with a strict length limit;
- optionally accept a duration or simple numeric value if the schema supports it;
- store the submitted record only in the plugin namespace;
- show the user’s own recent plugin records;
- allow the user to delete plugin-owned records through an explicit confirmation;
- export and import plugin-owned data through the approved plugin data path;
- work offline;
- restore committed data after process death;
- show empty, validation-error, saved, offline, and storage-limit states;
- use host theme tokens and accessibility semantics.

The first plugin must not:

- schedule alarms or reminders;
- call `AlarmManager`;
- access Direct Boot storage;
- register receivers, services, workers, notification channels, or full-screen activities;
- read journal text, PIN data, exact alarm data, contacts, location, media, microphone, camera, or private host notes;
- write to host Room, DataStore, canonical-vault, alarm, journal, security, or identity tables;
- access arbitrary files or filesystem paths;
- use network, WebView, JavaScript, reflection, native libraries, APK/JAR/DEX loading, or shell commands;
- infer energy, mood, illness, circadian state, health, productivity, or personal worth;
- create a hidden background process;
- modify the host navigation shell, application identity, signing, manifest, or protected code.

The plugin may display the user’s chosen check-in label, but it must not present the label as a medical, psychological, biological, or productivity measurement.

---

## 4. Required graph/document model

`graph/screens.json` must declare the screen and its accessible UI structure. `graph/workflows.json` must declare the submit and delete flows. `graph/selectors.json` must remain empty or declare only plugin-local selectors. `graph/commands.json` must contain only plugin-local commands.

A conceptual screen entry may look like:

```json
{
  "schemaVersion": 1,
  "screens": [
    {
      "id": "screen.dailyCalmCheckin",
      "slot": "approved.plugin.detail",
      "title": "Daily Calm Check-in",
      "nodes": [
        {
          "id": "stateField",
          "type": "form.enum",
          "label": "How does the moment feel?",
          "options": ["calm", "mixed", "strained"],
          "required": true,
          "accessibilityLabel": "Choose one check-in state"
        },
        {
          "id": "noteField",
          "type": "form.text",
          "label": "Optional note",
          "maxLength": 280,
          "required": false,
          "accessibilityLabel": "Optional short note"
        },
        {
          "id": "submit",
          "type": "ui.button",
          "label": "Save check-in",
          "command": "command.submitCheckin"
        },
        {
          "id": "recentList",
          "type": "ui.list",
          "source": "plugin.records.checkins"
        }
      ]
    }
  ]
}
```

The exact node names must match the host’s supported node registry. If the host does not support a node, the AI must not invent a substitute. It must mark the node `UNSUPPORTED` and stop package generation or provide a simpler supported version.

---

## 5. Required test fixtures

Each plugin package must include tests that run offline and use a deterministic clock fixture.

`tests/valid-submit.json` must prove that a valid state and optional note create exactly one plugin-owned record.

`tests/empty-submit-rejected.json` must prove that a missing required state is rejected without a write.

`tests/offline-reopen.json` must prove that a committed record remains after offline reopen or simulated process recreation.

The AI must also provide expected results in each fixture, including:

- input values;
- initial plugin storage;
- expected output/state;
- expected records created or not created;
- required capabilities;
- whether host data may change;
- whether network is required;
- whether an alarm or notification is allowed.

For this first plugin, every test must state:

```text
hostDataRead: none
hostDataWritten: none
networkRequired: false
alarmAccess: denied
storageScope: org.cairn.daily-calm-checkin
```

---

## 6. Intake process before installation

Never install an AI-generated plugin directly into a personal app. Use this sequence.

### Intake 1 — File completeness

Confirm that every required file exists, no unexpected executable file is present, all paths stay within the package directory, there are no symlinks, no hidden binaries, and no nested APK/JAR/DEX/SO/JS/WebView payloads.

### Intake 2 — Human-readable review

Read `manifest.json`, `README.md`, `CAPABILITIES.md`, `DATA_MODEL.md`, all graph files, and all test fixtures. Compare the declared behavior with the actual graph. The manifest, graph, documentation, and tests must agree.

### Intake 3 — Capability review

Create a table with:

| Capability | Declared | Actually used | Allowed for v1 | Decision |
|---|---:|---:|---:|---|
| plugin metadata | yes/no | yes/no | yes | allow/deny |
| plugin storage | yes/no | yes/no | yes | allow/deny |
| host read selectors | yes/no | yes/no | no for first plugin | deny |
| host writes | yes/no | yes/no | no for first plugin | deny |
| notifications | yes/no | yes/no | no | deny |
| alarms | yes/no | yes/no | no | deny |
| network | yes/no | yes/no | no | deny |
| files/media/location/etc. | yes/no | yes/no | no | deny |

Any undeclared capability is a validation failure.

### Intake 4 — Static safety checks

Reject the package if any file contains or references:

```text
AlarmManager
Direct Boot
BroadcastReceiver
Service
Worker
NotificationChannel
Context
Activity
ClassLoader
DexClassLoader
Runtime.exec
ProcessBuilder
WebView
JavaScript
reflection
loadLibrary
.so
.apk
.jar
.dex
http://
https://
file://
../
```

A text match is not automatically proof of malicious behavior, but it requires manual review. The first plugin should have none of these references.

### Intake 5 — Schema and graph validation

Validate JSON syntax, canonical manifest keys, schema version, plugin ID, semantic version, host compatibility, node types, input/output types, required fields, graph cycles, node count, nesting depth, text length, collection size, and execution budget.

Unknown node types and unknown capabilities must fail closed. The validator must not silently ignore unsupported fields that change behavior.

### Intake 6 — Package integrity

Generate `checksums.sha256` only after review. Recompute the hashes independently before install. Treat checksums as integrity evidence, not as trust signatures.

If package signing is not implemented, label the package:

```text
DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED
```

### Intake 7 — Safe install

Install only into a staging area. Validate first, display the capability/data-effect summary, create isolated plugin storage, run package tests, then activate. Keep the previous package and storage snapshot for rollback.

The host must remain usable if validation fails, the plugin crashes, the editor produces an invalid graph, or the package is removed.

### Intake 8 — Native verification

Before calling the plugin working, prove:

- native route is reachable;
- plugin screen renders from the native interpreter;
- form submit writes only plugin-owned storage;
- process death restores committed plugin data;
- disable prevents plugin UI/actions;
- invalid package is rejected;
- rollback restores the previous package;
- alarm-lock remains green;
- protected boundary hashes remain unchanged;
- no host alarm, security, identity, or persistence behavior changed.

Preview verification is secondary and cannot replace native verification.

---

## 7. What the AI must provide before asking for integration

The AI that creates a plugin must return this checklist filled in:

```text
PLUGIN_NAME:
PLUGIN_ID:
PLUGIN_VERSION:
FORMAT_VERSION:
HOST_PLUGIN_API_RANGE:
AUTHOR_OR_GENERATOR:
SOURCE_PROMPT:
FILES_INCLUDED:
FILES_MISSING:
CAPABILITIES_DECLARED:
CAPABILITIES_USED:
HOST_DATA_READ:
HOST_DATA_WRITTEN:
PLUGIN_DATA_STORED:
STORAGE_QUOTA:
NETWORK_USED: yes/no
ALARMS_USED: yes/no
NOTIFICATIONS_USED: yes/no
BACKGROUND_WORK_USED: yes/no
EXECUTABLE_CODE_INCLUDED: yes/no
ASSETS_INCLUDED:
MIGRATION_INCLUDED: yes/no
BACKUP_BEHAVIOR:
TEST_FIXTURES_INCLUDED:
EXPECTED_TEST_RESULTS:
KNOWN_LIMITATIONS:
UNSUPPORTED_REQUESTS:
CHECKSUM_FILE:
SIGNATURE_STATUS:
HUMAN_REVIEW_STATUS:
```

The answer must not say “safe” without showing the capability list, files, tests, and validation results.

---

## 8. Prompt to give any coding AI

```text
Create a Cairn/BloomQuest declarative plugin package named “Daily Calm Check-in” using FIRST_PLUGIN_AUTHORING_AND_INTAKE_SPEC.md.

Do not edit the host application. Do not invent host APIs. Do not use arbitrary executable code, Kotlin, Java, JavaScript, WebView, reflection, native libraries, APK/JAR/DEX/SO files, network access, filesystem traversal, background services, notifications, alarms, AlarmManager, Direct Boot, host Room/DataStore, canonical-vault, journal, PIN, security, identity, or manifest access.

Generate only a portable offline package that the host can validate and interpret:

- manifest.json;
- graph/screens.json;
- graph/workflows.json;
- graph/selectors.json;
- graph/commands.json;
- tests/valid-submit.json;
- tests/empty-submit-rejected.json;
- tests/offline-reopen.json;
- docs/README.md;
- docs/CAPABILITIES.md;
- docs/DATA_MODEL.md;
- docs/CHANGELOG.md;
- assets/icon.svg;
- checksums.sha256;
- SUBMISSION_REPORT.md.

The plugin may show a check-in form with calm, mixed, or strained; accept an optional short note; save only to plugin-owned storage; show recent plugin-owned records; and support delete with confirmation. It must work offline and use no host data.

Use only node types and capabilities explicitly supported by the host compatibility profile. If a required node or capability is unsupported, stop and report UNSUPPORTED instead of inventing one.

Return the complete directory tree, every file’s complete contents, exact validation commands, expected test results, SHA-256 checksums, capability/data-effect table, known limitations, and a human-review checklist. Mark the package DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED unless the host trust system explicitly signs it.
```

---

## 9. Current project-specific warning

The synced repository inspected on 2026-12-07 did not contain the reported plugin files. The plugin platform implementation must therefore be synchronized into the actual Git repository before this package can be installed or claimed to work natively.

The current first-plugin package is a **specification and authoring contract**, not an already-installed plugin. Do not ask an AI to generate a plugin against an unknown schema and then put it directly into the app.

The safe order is:

1. Sync or implement the host plugin schema and validator.
2. Publish the generated `HostCompatibilityProfile`.
3. Confirm supported node and capability names.
4. Generate the Daily Calm Check-in package using this specification.
5. Run intake checks.
6. Install to staging.
7. Test native interpreter and isolated storage.
8. Test disable/rollback/remove.
9. Only then allow larger plugins or host-mediated actions.
