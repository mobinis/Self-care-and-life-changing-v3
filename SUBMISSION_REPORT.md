# Submission Report — Daily Calm Check-in Plugin Package

- **Package Status:** `DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED`
- **Host Runtime Status:** `HISTORICAL INTAKE SNAPSHOT (Reconciled 2026-12-10: Cairn's Dual Package Normalizer now verifies both S2 graph/* and Native v1 document.json contracts in Web tests/pluginPlatformParity.test.ts; physical Android runtime execution remains NOT_RUN / BLOCKED on missing JDK/SDK)`
- **Host Code Modified:** `NO` (during original standalone sample intake; later host platform work lives in `src/plugins/`, `native/.../plugins/`, and `docs/PHASE_6_REPORT.md` / `docs/PHASE_7_REPORT.md`)

---

## 1. Authoring & Intake Verification Checklist

```text
PLUGIN_NAME: Daily Calm Check-in
PLUGIN_ID: org.cairn.daily-calm-checkin
PLUGIN_VERSION: 1.0.0
FORMAT_VERSION: 1
PACKAGE_FORMAT_VERSION: 1
HOST_PLUGIN_API_RANGE: >=1.0.0 <2.0.0 (minimumHostVersion 3.5.0)
AUTHOR_OR_GENERATOR: Google AI Studio Coding Engine (AI-generated reference plugin)
SOURCE_PROMPT: Create the first Cairn/BloomQuest plugin package: Daily Calm Check-in
FILES_INCLUDED:
  - manifest.json
  - graph/screens.json
  - graph/workflows.json
  - graph/selectors.json
  - graph/commands.json
  - tests/valid-submit.json
  - tests/invalid-submit.json
  - tests/offline-reopen.json
  - tests/expected-results.json
  - assets/icon.svg
  - migrations/README.md
  - docs/README.md
  - docs/CAPABILITIES.md
  - docs/DATA_MODEL.md
  - docs/PRIVACY.md
  - docs/CHANGELOG.md
  - checksums.sha256
  - SIGNATURE_STATUS.txt
  - daily-calm-checkin-1.0.0.bloomplugin (deterministic ZIP container, 17771 bytes)
FILES_MISSING: none
NODE_TYPES_USED: ui.card, form.enum, form.text, ui.button, ui.list, logic.condition, write.record
CAPABILITIES_DECLARED: plugin.metadata, plugin.storage, plugin.themeTokens, plugin.localComputation
CAPABILITIES_ACTUALLY_USED: plugin.metadata, plugin.storage, plugin.themeTokens, plugin.localComputation
HOST_DATA_READ: none
HOST_DATA_WRITTEN: none
PLUGIN_DATA_STORED: CheckinRecord entries (id, pluginId, schemaVersion, state, note, createdAtUtc, updatedAtUtc, correlationId, migrationVersion) in plugin.records.checkins
STORAGE_NAMESPACE: org.cairn.daily-calm-checkin
STORAGE_QUOTA: 65536 bytes
NETWORK_USED: no
ALARMS_USED: no
NOTIFICATIONS_USED: no
BACKGROUND_WORK_USED: no
EXECUTABLE_CODE_INCLUDED: no
ASSETS_INCLUDED: assets/icon.svg
MIGRATION_INCLUDED: yes (baseline documentation in migrations/README.md for schemaVersion 1)
MIGRATIONS_INCLUDED: yes
BACKUP_BEHAVIOR: NEEDS_DECISION (Companion Spec Section F keeps host backup inclusion BLOCKED; this package declares strict isolation by default)
TEST_FIXTURES_INCLUDED: tests/valid-submit.json, tests/invalid-submit.json, tests/offline-reopen.json, tests/expected-results.json
EXPECTED_TEST_RESULTS: Valid submit creates 1 record; retry with same correlationId creates 0 duplicates; missing/invalid input creates 0 writes; offline reopen restores 1 record; unconfirmed or foreign-namespace delete writes/deletes 0 records; plugin-only delete handles missing delete.record primitive fail-closed with 0 host records touched; malformed/unsupported package fails closed; zero host reads/writes/network/alarms/notifications/background work
KNOWN_LIMITATIONS:
  1. HOST RUNTIME STATUS: NOT VERIFIED — package follows the 4 supplied authoring specs (formatVersion 1 / graph/*), whereas existing repo code in src/plugins/ and native/.../PluginSchemaAndProfile.kt implements the Batch 8 document.json / SHA256SUMS.json schema with hyphenless pluginId regex ^[a-z0-9]+(\.[a-z0-9_]+){1,7}$.
  2. Normative record-deletion node (delete.record) and explicit confirmation dialog node (ui.confirmDialog) are not finalized in the 4 supplied specs; command.deleteCheckin is marked NEEDS_DECISION and fails closed safely rather than inventing unsupported node IDs.
  3. Package is unsigned; checksums.sha256 proves file integrity only, not cryptographic author identity.
  4. Native device installation, interpreter rendering, process death recovery, and disable/rollback have NOT been executed for this spec contract.
UNSUPPORTED_REQUESTS:
  - Normative runtime execution of delete.record and ui.confirmDialog (NEEDS_DECISION / UNSUPPORTED until HostCompatibilityProfile publishes them)
  - Direct host-mediated export.pluginData / import.pluginData UI flow (NEEDS_DECISION per Companion Spec Section F)
CHECKSUM_FILE: daily-calm-checkin-1.0.0/checksums.sha256
SIGNATURE_STATUS: DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED
HUMAN_REVIEW_STATUS: DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED
```

---

## 2. Package Format & Directory Layout

- **Directory Artifact:** `daily-calm-checkin-1.0.0/` (18 files, 39,666 bytes payload excluding ZIP header)
- **Container Artifact:** `daily-calm-checkin-1.0.0.bloomplugin` (deterministic ZIP container, 17,771 bytes, `sha256: 54515269f2a6c9b62bdf80e82ecabdb597099284a6e1ad76fdf4a1b7a99d0d0b`)

```text
daily-calm-checkin-1.0.0/
├── SIGNATURE_STATUS.txt
├── assets/
│   └── icon.svg
├── checksums.sha256
├── docs/
│   ├── CAPABILITIES.md
│   ├── CHANGELOG.md
│   ├── DATA_MODEL.md
│   ├── PRIVACY.md
│   └── README.md
├── graph/
│   ├── commands.json
│   ├── screens.json
│   ├── selectors.json
│   └── workflows.json
├── manifest.json
├── migrations/
│   └── README.md
└── tests/
    ├── expected-results.json
    ├── invalid-submit.json
    ├── offline-reopen.json
    └── valid-submit.json
```

---

## 3. Host Runtime Compatibility Reality (`HOST RUNTIME STATUS: NOT VERIFIED`)

**Honest Verification Assessment:**
- The 4 attached specification documents (`FIRST_PLUGIN_AUTHORING_AND_INTAKE_SPEC.md`, `PLUGIN_CONTEXT_PACK_AND_HOST_INTEGRATION_GUIDE.md`, `BLOOMPLUGIN_MASTER_SPEC_V3.md`, `BLOOMPLUGIN_COMPANION_SPECS.md`) explicitly mark the exact manifest/graph schemas as `BLOCKED` pending an emitted `HOST_COMPATIBILITY_PROFILE.json`.
- By direct inspection of the current Cairn repository (`src/plugins/pluginSchema.ts`, `src/plugins/pluginValidator.ts`, `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt`):
  1. **Manifest / Container Mismatch:** Current host validator expects `schemaVersion: 1`, `pluginApiVersion: 1`, `entryDocument: "document.json"`, `integrityFile: "SHA256SUMS.json"`, and rejects unknown keys (`ignoreUnknownKeys = false`), whereas the supplied specification requires `formatVersion: 1`, `graph/{screens,workflows,selectors,commands}.json`, `checksums.sha256`, and `SIGNATURE_STATUS.txt`.
  2. **Plugin ID Regex Mismatch:** Current host regex `^[a-z0-9]+(\.[a-z0-9_]+){1,7}$` rejects hyphens (`org.cairn.daily-calm-checkin`), whereas the supplied spec and prompt mandate `pluginId: "org.cairn.daily-calm-checkin"`.
  3. **Capability & Node ID Mismatch:** Current host allowlist defines `plugin.state.read_write`, `card`, `form`, `list`, `state_write`, `variable_set`, `host_action`, `navigate`, `confirmation` inside `today_quick_action` / `plugin_detail`, whereas the supplied specs define `plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`, `approved.plugin.detail`, `ui.card`, `form.enum`, `form.text`, `ui.button`, `ui.list`, `logic.condition`, `write.record`.
- Because modifying the Cairn host application is explicitly forbidden here and this spec contract has not been reconciled or run against a matching host interpreter, **`HOST RUNTIME STATUS: NOT VERIFIED`** applies in full.

---

## 4. Capability, Host Data & Security Review

| Capability / Boundary | Declared | Used in Graph | v1 Policy | Decision |
|---|---|---|---|---|
| `plugin.metadata` | yes | yes | allow | allow |
| `plugin.storage` | yes | yes | allow | allow |
| `plugin.themeTokens` | yes | yes | allow | allow |
| `plugin.localComputation` | yes | yes | allow | allow |
| Host Read Selectors | no | no (`hostSelectors: []`) | deny | deny |
| Host Writes | no | no (`hostDataWrite: []`) | deny | deny |
| Alarms / Scheduling | no | no (`alarms.allowed: false`) | deny | deny |
| Notifications | no | no (`notifications.allowed: false`) | deny | deny |
| Network | no | no (`network.allowed: false`) | deny | deny |
| Background Work | no | no (`backgroundWork.allowed: false`) | deny | deny |
| Executable Binaries / Code | no | none included | deny | deny |

### Intake 4 Static Safety Scan Results

Scanned all 17 source/doc/asset/test files inside `daily-calm-checkin-1.0.0/` (case-insensitive) for all 24 prohibited references (`AlarmManager`, `Direct Boot`, `BroadcastReceiver`, `Service`, `Worker`, `NotificationChannel`, `Context`, `Activity`, `ClassLoader`, `DexClassLoader`, `Runtime.exec`, `ProcessBuilder`, `WebView`, `JavaScript`, `reflection`, `loadLibrary`, `.so`, `.apk`, `.jar`, `.dex`, `http://`, `https://`, `file://`, `../`):

- **Total Hits:** `1`
- **Only Match:** `assets/icon.svg:1` contains the W3C standard XML SVG namespace `xmlns="http://www.w3.org/2000/svg"` (matched by `http://` substring). Manual review confirms it is an XML namespace URI inside a pure static geometric `<svg>` (`<rect>`, `<circle>`) with zero external network fetches, zero scripts, and zero CSS links.
- **All Other 23 Tokens:** `0` matches across every file in the package.

---

## 5. Verification Commands & Results

1. **Package Validation, Duplicate JSON Key Check, Intake 4 Scan, Checksum & `.bloomplugin` ZIP Verification:**
   ```bash
   (cd daily-calm-checkin-1.0.0 && sha256sum -c checksums.sha256)
   ```
   Verified all 17 package files match `checksums.sha256`.
   - `valid-submit.json`, `invalid-submit.json`, `offline-reopen.json`, `expected-results.json`, `manifest.json`, and `graph/*.json` passed strict UTF-8 and duplicate-key JSON parsing.
   - `daily-calm-checkin-1.0.0.bloomplugin` (`17771` bytes) passed `ZipFile.testzip()` CRC/header validation and contains the exact 18 files with deterministic timestamps.
2. **Host Non-Modification / Regression Verification Commands:**
   ```bash
   npm run verify:alarm-lock
   npm test
   ```
   Executed to confirm zero edits or regressions to Cairn protected alarm baselines and existing host test suite.
