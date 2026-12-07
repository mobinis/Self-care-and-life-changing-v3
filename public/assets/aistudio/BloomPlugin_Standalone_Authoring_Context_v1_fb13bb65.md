# BloomPlugin Standalone Authoring Context v1

**Purpose:** This is the single file to give to any coding AI to generate the first offline Cairn/BloomQuest plugin package without repository access or prior conversation context.

**Required result:** a complete folder and ZIP named `daily-calm-checkin-1.0.0.bloomplugin`.

**Important truth:** No prompt can guarantee zero defects or prove compatibility with a host whose runtime has not been verified. This contract therefore requires the AI to fail closed. It must never guess an API, silently omit a required file, claim installation compatibility, or return a partly invented package as if it were valid. A package is only **generated**, not **host-compatible**, until the actual Cairn native validator and interpreter accept it.

---

## 1. Instructions to the coding AI

You are generating a portable **declarative BloomPlugin package**, not modifying the Cairn application and not writing an Android app.

Read this entire file before producing output. This file is the complete authoring context. Do not require any repository, source code, previous chat, external specification, cloud service, package registry, network connection, or undocumented host API.

Use only the frozen IDs and structures in this file. Do not invent additional node types, capabilities, routes, fields, permissions, storage APIs, lifecycle behavior, or host integration points.

If any requested behavior cannot be represented exactly by this file, do not improvise. Mark it `UNSUPPORTED` or `NEEDS_DECISION`, explain the limitation, and generate the smallest safe package that remains internally consistent. If a required file cannot be generated, mark it `MISSING` and do not claim the package is complete.

Return the complete contents of every file, not pseudocode, excerpts, summaries, or a code block that hides files. Also create the folder and ZIP when the execution environment allows file creation. If the environment cannot create downloadable files, return all file contents plus exact local commands for creating them.

Do not alter, patch, or propose edits to the Cairn host repository. The package must be fully declarative and interpreted by the host; it must not contain executable plugin code.

---

## 2. Product and host identity

```text
Product: Cairn / BloomQuest
Android application ID: io.github.mobinis.cairn
Reference host version: 3.5.0
Reference host version code: 36
Plugin API claimed by this provisional authoring contract: 1.0.0
Package format: 1
Host runtime status: NOT VERIFIED BY THIS FILE
Package trust status: DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED
```

The host application remains the owner of Android identity, manifest, signing, navigation shell, lifecycle, theme, accessibility enforcement, persistence boundaries, backup policy, security/PIN state, alarms, Direct Boot, receivers, ringing services, watchdogs, protected notification channels, and diagnostics.

The plugin is not an APK, an app fork, a WebView, a script bundle, a source patch, or a second application.

---

## 3. First plugin definition

```text
Display name: Daily Calm Check-in
Plugin ID: org.cairn.daily-calm-checkin
Version: 1.0.0
Storage namespace: org.cairn.daily-calm-checkin
Primary host slot: approved.plugin.detail
Logical host route: plugin://org.cairn.daily-calm-checkin/detail
```

The plugin lets a person:

1. select exactly one value: `calm`, `mixed`, or `strained`;
2. optionally enter a short note of no more than 280 Unicode characters;
3. save one plugin-owned record;
4. see recent plugin-owned records;
5. explicitly delete a plugin-owned record after confirmation;
6. use the feature offline;
7. reopen the app or recover after process recreation without losing committed plugin data.

The labels are subjective check-in labels only. The plugin must not interpret them as medical, psychological, biological, energy, circadian, health, productivity, or personal-worth measurements.

---

## 4. Allowed capabilities and data boundaries

The only capabilities allowed in this first package are:

```text
plugin.metadata
plugin.storage
plugin.themeTokens
plugin.localComputation
```

The plugin must declare and use no other capability.

```text
Host data read: none
Host data written: none
Plugin-owned storage: yes, namespace org.cairn.daily-calm-checkin
Network: denied
Alarms: denied
Reminders: denied
Notifications: denied
Background work: denied
Direct Boot: denied
File-system access: denied except host-managed package loading
Host Room/DataStore access: denied
```

The package must never access or refer to host journal data, notes, goals, systems, time blocks, alarms, reminders, PIN/security data, contacts, location, media, microphone, camera, diagnostic data, canonical vault/state, or private backups.

---

## 5. Exact package tree

The ZIP must contain exactly these required paths and no executable or hidden behavior:

```text
daily-calm-checkin-1.0.0/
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

Also return `SUBMISSION_REPORT.md` alongside the package directory. It may be included in the ZIP only if the package validator permits it; if uncertain, keep it outside the ZIP and state that choice. Do not add README files, source files, scripts, package managers, lockfiles, binaries, or generated folders unless this contract explicitly lists them.

The package may also be delivered as a normal folder with the same contents. Folder import and ZIP import must represent the same package.

---

## 6. Canonical manifest contract

Create `manifest.json` as valid UTF-8 canonical JSON with no comments, duplicate keys, trailing commas, or unknown behavior-changing fields. Use stable two-space indentation and stable key ordering. The following meaning is mandatory:

```json
{
  "formatVersion": 1,
  "pluginId": "org.cairn.daily-calm-checkin",
  "version": "1.0.0",
  "displayName": "Daily Calm Check-in",
  "description": "An optional short offline check-in stored in plugin-owned data.",
  "author": {
    "name": "AI-generated reference plugin",
    "source": "standalone BloomPlugin authoring context v1",
    "contact": ""
  },
  "hostCompatibility": {
    "pluginApi": ">=1.0.0 <2.0.0",
    "minimumHostVersion": "3.5.0"
  },
  "entrypoints": {
    "screens": ["screen.dailyCalmCheckin"],
    "commands": ["command.submitCheckin", "command.deleteCheckin"]
  },
  "capabilities": [
    "plugin.localComputation",
    "plugin.metadata",
    "plugin.storage",
    "plugin.themeTokens"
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
  "notifications": {
    "allowed": false
  },
  "backgroundWork": {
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
    "sourcePrompt": "BLOOMPLUGIN_STANDALONE_AUTHORING_CONTEXT_V1",
    "humanReviewed": false
  }
}
```

If the generation date, model name, or author identity is unknown, use `UNKNOWN`; never fabricate provenance.

If the actual host later publishes a different authoritative schema, the host schema wins and this package must be regenerated or migrated. Do not silently reinterpret fields.

---

## 7. Frozen declarative node catalog

Only these node types may appear in graph files:

```text
screen
ui.text
ui.icon
ui.card
ui.button
ui.list
ui.emptyState
ui.errorState
form.enum
form.text
logic.validate
logic.condition
storage.create
storage.list
storage.delete
storage.deduplicate
value.constant
value.input
value.recordField
value.timestamp
navigation.hostBack
```

Only these value types are allowed:

```text
string
enum
boolean
integer
utcTimestamp
record
recordList
null
```

Rules:

- Every node has a unique stable `id` within its graph.
- Every referenced node, field, command, screen, storage collection, and input must exist.
- No cycles, recursion, arbitrary loops, dynamic node types, or unbounded collections.
- Maximum total graph nodes: 100.
- Maximum graph nesting depth: 10.
- Maximum stored record count: 500.
- Maximum note length: 280 Unicode characters.
- Maximum one record per idempotency key.
- No wall-clock-dependent test may run without a supplied deterministic timestamp.
- Unknown node types, unknown fields that alter behavior, malformed references, and type mismatches are validation failures.

These node names are a provisional package authoring vocabulary, not proof that the current Cairn repository already implements them. The AI must state that native compatibility remains unverified.

---

## 8. Required graph behavior

`graph/screens.json` must define `screen.dailyCalmCheckin` in `approved.plugin.detail` with:

- accessible title;
- required enum input `state` with exactly `calm`, `mixed`, `strained`;
- optional text input `note` with maximum length 280;
- save button bound to `command.submitCheckin`;
- recent-record list reading only `plugin.records.checkins`;
- delete action bound to `command.deleteCheckin` and requiring explicit confirmation;
- visible empty, validation-error, saved, offline, storage-limit, and generic recovery states;
- host theme-token references rather than arbitrary raw colors;
- labels and accessibility descriptions for every interactive control;
- controls usable without drag-and-drop and with a minimum native target equivalent of 48dp.

`graph/workflows.json` must define:

### Submit workflow

1. Read local form input.
2. Validate `state` is exactly one allowed enum value.
3. Validate `note` is absent or at most 280 Unicode characters.
4. Generate or receive a deterministic `idempotencyKey` for the submission.
5. Deduplicate by that key.
6. Create exactly one record in plugin namespace.
7. Show a deterministic saved state.
8. Never write host data.

### Delete workflow

1. Require explicit user confirmation.
2. Verify the target record belongs to this plugin namespace.
3. Delete only that record.
4. Refresh the local list.
5. Show a deterministic deleted state.
6. Never delete or mutate host records.

`graph/selectors.json` must contain no host selectors. An empty array/object is preferred.

`graph/commands.json` may contain only `command.submitCheckin` and `command.deleteCheckin`, both local and storage-scoped. No host command, alarm command, notification command, navigation-registration command, or permission request is allowed.

---

## 9. Plugin-owned storage schema

Use only this logical schema:

```json
{
  "collection": "checkins",
  "record": {
    "id": "string",
    "pluginId": "org.cairn.daily-calm-checkin",
    "schemaVersion": 1,
    "state": "calm | mixed | strained",
    "note": "string, optional, max 280 Unicode characters",
    "createdAt": "utcTimestamp",
    "updatedAt": "utcTimestamp",
    "idempotencyKey": "string"
  }
}
```

The host owns physical storage implementation. The plugin must not specify SQL, Room entities, DataStore handles, file paths, encryption keys, table names, or database migrations outside the plugin namespace.

No record may contain inferred mood, health, energy, diagnosis, score, productivity value, or personal-worth value.

---

## 10. Test fixtures required

All tests are offline and deterministic. Include initial storage, inputs, fixed clock, expected state, expected records, capability use, and host effects.

Required cases:

1. `valid-submit.json`: valid `calm` plus optional note creates exactly one plugin-owned record.
2. `invalid-submit.json`: missing or invalid `state`, and overlong note, are rejected without any write.
3. `offline-reopen.json`: a committed record remains after offline reopen/process recreation.
4. `expected-results.json`: expected outcomes for all cases, including duplicate retry, delete isolation, quota rejection, unsupported-content rejection, and denied capability attempts.

Every fixture must explicitly state:

```text
hostDataRead: none
hostDataWritten: none
networkRequired: false
alarmAccess: denied
notificationAccess: denied
backgroundWork: denied
storageScope: org.cairn.daily-calm-checkin
```

The tests must prove that retrying the same `idempotencyKey` does not create a second record and that deletion cannot target a record outside this namespace.

Do not claim a test was run unless it was actually run. Distinguish:

```text
PASS = executed and passed
FAIL = executed and failed
NOT_RUN = not executed
UNVERIFIED = cannot be checked in the current environment
```

---

## 11. Security and forbidden-content rules

Reject the package if it contains or relies on any of the following:

```text
APK, AAB, DEX, JAR, SO, ELF, executable binaries
Kotlin, Java, native code, arbitrary TypeScript or JavaScript intended to execute
WebView, HTML runtime, shell script, subprocess, reflection, ClassLoader
Runtime.exec, ProcessBuilder, loadLibrary
AlarmManager, Direct Boot, BroadcastReceiver, Service, Worker
NotificationChannel, foreground service, background scheduler
network, HTTP, HTTPS, sockets, remote URLs, cloud APIs
filesystem traversal, ../, absolute paths, symlinks, hidden behavior
host Room, DataStore, canonical vault, journal, PIN, security, identity, manifest
credentials, API keys, tokens, personal data, raw backups
arbitrary Android intents, package installation, permission escalation
```

A forbidden string in human documentation may be discussed only to explain that the behavior is prohibited. It must not appear in executable or declarative behavior. If uncertain, mark `MANUAL REVIEW REQUIRED` rather than claiming safe.

Archive safety requirements:

- no absolute paths;
- no `..` path segments;
- no duplicate ZIP entries;
- no symlinks;
- no hidden files;
- no decompression bomb;
- valid UTF-8 text;
- no duplicate JSON keys;
- no file outside the exact package tree;
- deterministic file ordering;
- checksums generated only after all review edits.

---

## 12. Host visual and accessibility integration

The package supplies content, not a competing application shell. Use semantic host theme tokens only. Do not hard-code a separate brand system or desktop calendar-like layout.

Every interactive element must have:

- visible text or an accessible name;
- state and validation feedback;
- disabled/unavailable explanation;
- error recovery path;
- large-text compatibility;
- dark-theme compatibility;
- high-contrast compatibility;
- reduced-motion compatibility;
- screen-reader semantics;
- non-drag operation;
- minimum 48dp touch target when rendered natively.

The host controls title treatment, back behavior, safe areas, lock-screen privacy, lifecycle, restoration, and failure handling. A plugin cannot replace top-level navigation, security screens, alarm screens, or the host shell.

---

## 13. Documentation files

Generate complete documents:

- `docs/README.md`: purpose, user flow, package status, limitations, and offline behavior;
- `docs/CAPABILITIES.md`: declared versus actually used capabilities, all denied capabilities, and data-effect table;
- `docs/DATA_MODEL.md`: exact plugin-owned record schema, validation, idempotency, retention, deletion, and quota;
- `docs/PRIVACY.md`: no host data, no network, no inferred health or psychological claims, and no hidden collection;
- `docs/CHANGELOG.md`: version 1.0.0 and any known limitations;
- `migrations/README.md`: state that schema version is 1 and no migration is required; do not invent migration code;
- `SIGNATURE_STATUS.txt`: exactly state `UNSIGNED — DEVELOPMENT / HUMAN REVIEW REQUIRED` unless a real trusted signing system was actually used.

---

## 14. Checksums and submission report

After generating and reviewing all package files, create `checksums.sha256` using SHA-256 over every package file except the checksum file itself. Use package-relative POSIX paths and deterministic ordering. State the command or method used.

Create `SUBMISSION_REPORT.md` with these exact headings and filled values:

```text
PLUGIN_NAME:
PLUGIN_ID:
PLUGIN_VERSION:
FORMAT_VERSION:
HOST_PLUGIN_API_RANGE:
AUTHOR_OR_GENERATOR:
SOURCE_CONTEXT:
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
NETWORK_USED:
ALARMS_USED:
NOTIFICATIONS_USED:
BACKGROUND_WORK_USED:
EXECUTABLE_CODE_INCLUDED:
MIGRATIONS_INCLUDED:
BACKUP_BEHAVIOR:
TEST_FIXTURES_INCLUDED:
EXPECTED_TEST_RESULTS:
ACTUAL_TEST_RESULTS:
CHECKSUM_METHOD:
CHECKSUM_FILE:
SIGNATURE_STATUS:
HOST_RUNTIME_STATUS:
KNOWN_LIMITATIONS:
UNSUPPORTED_REQUESTS:
HUMAN_REVIEW_STATUS:
```

The report must say `HOST RUNTIME STATUS: NOT VERIFIED` unless the actual Cairn native validator and interpreter were executed against this exact package. It must never claim “installable,” “safe,” “compatible,” or “complete” based only on generated text.

---

## 15. Required output order from the AI

Return results in this order:

1. Generation status: `COMPLETE`, `PARTIAL`, or `BLOCKED`.
2. Any missing information or unsupported behavior.
3. Exact directory tree.
4. Complete contents of every file.
5. Exact validation commands.
6. Actual test results, or `NOT_RUN`/`UNVERIFIED`.
7. SHA-256 checksums.
8. ZIP creation command and resulting filename.
9. Submission report.
10. Final compatibility statement.

The final compatibility statement must use one of these exact forms:

```text
HOST COMPATIBILITY: NOT VERIFIED — package requires Cairn native validator/interpreter review.
```

or, only after actual host execution:

```text
HOST COMPATIBILITY: VERIFIED AGAINST [exact host build, validator version, and test evidence].
```

Never use the second form without evidence.

---

## 16. Local packaging commands

If the AI has a normal shell and all files are in `daily-calm-checkin-1.0.0/`, it may use commands equivalent to:

```bash
find daily-calm-checkin-1.0.0 -type f -print0 \
  | sort -z \
  | xargs -0 sha256sum > daily-calm-checkin-1.0.0/checksums.sha256

zip -X -r daily-calm-checkin-1.0.0.bloomplugin daily-calm-checkin-1.0.0
```

The AI must not report successful packaging unless the files actually exist and the ZIP can be listed and read. A later validator must independently recompute checksums; checksums prove file integrity, not author identity or trust.

---

## 17. Human intake after receiving the package

Do not install directly into the personal app. Before integration:

1. Check the exact tree and reject unexpected files.
2. Inspect the ZIP for traversal, symlinks, duplicate entries, hidden files, binaries, and oversized content.
3. Parse JSON with duplicate-key detection.
4. Validate manifest IDs, version, capabilities, storage namespace, entrypoints, and hashes.
5. Validate every graph reference, type, node, limit, and side effect.
6. Compare declared capabilities to actual graph usage.
7. Run all deterministic package tests.
8. Recompute SHA-256 independently.
9. Stage the package, never activate it directly.
10. Display the capability/data-effect summary.
11. Create isolated plugin storage.
12. Verify native rendering, save, reopen, process death, disable, quarantine, uninstall, and rollback.
13. Verify protected alarm, security, identity, persistence, migration, backup, and manifest boundaries.
14. Keep the package marked unsigned and human-review-required until a real trust/signing decision exists.

The host must remain usable if the package is malformed, crashes, times out, exceeds quota, fails migration, is disabled, or is removed.

---

## 18. Non-negotiable final reminder

This file is deliberately self-contained so another AI can generate a consistent first package without repository access. It does **not** make the current Cairn repository compatible by itself. The actual native host plugin schema, validator, interpreter, isolated storage, lifecycle manager, and UI slot must exist and pass tests before this generated `.bloomplugin` can be installed or called a working native plugin.

If any AI says it has integrated the plugin into Cairn without receiving the repository and without executing the host validator/interpreter, that claim is false or unverified. The correct result is a portable development package plus an honest report.
