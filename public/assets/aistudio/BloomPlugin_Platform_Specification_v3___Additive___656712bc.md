# BloomPlugin Platform Specification v3 — Additive, Offline, Native-Hosted

**Purpose:** define the platform to extend the existing BloomQuest/Cairn app without rebuilding the current base or weakening alarm/data safety.  
**Implementation state:** specification only. Nothing in the repository has been modified by this audit.  
**Normative words:** MUST, MUST NOT, SHOULD, MAY have engineering meaning.

## 1. Product contract

The platform is an offline package-and-runtime system. A `.bloomplugin` package is a portable artifact that can be copied by USB, file manager, Android Storage Access Framework, or another coding AI. The package is inspected and executed by the host app only when its declarative contents are compatible and its requested capabilities are approved.

The platform is not an APK loader. An APK, Kotlin/Java library, native `.so`, arbitrary executable, unrestricted JavaScript bundle, or arbitrary WebView page is not a runtime plugin. Such artifacts belong to a signed source/build-time release or a separate app fork.

## 2. Compatibility and source of truth

The host MUST publish a machine-readable `HostCompatibilityProfile` containing:

- host product ID and build identity;
- plugin API major/minor version;
- supported package format versions;
- supported graph node types and limits;
- available UI slots;
- available capabilities and permission levels;
- storage quota and execution budgets;
- protected boundaries;
- migration and rollback rules;
- sanitized known issues and blocked decisions.

The current repository does not publish this profile. It is a required new artifact.

Source-of-truth order MUST be: current compiled source and build configuration, current generated compatibility profile, executable tests, then maintained specifications, then historical/session documents. Historical documents MUST NOT override source facts.

## 3. Package container

`.bloomplugin` SHOULD be a ZIP container with a required canonical manifest at `manifest.json`. A normal ZIP or folder import is an input adapter that must produce the same validated internal package model.

Minimum layout:

```text
example.bloomplugin
├── manifest.json
├── graph/
│   ├── screens.json
│   ├── commands.json
│   ├── workflows.json
│   └── selectors.json
├── assets/
├── migrations/
├── tests/
├── docs/
└── signatures/
```

The package MUST be deterministic enough for hashing. The host MUST record package hash, signer/provenance if present, installation time, host version, granted permissions, and lifecycle state.

### Manifest minimum

```json
{
  "formatVersion": 1,
  "pluginId": "org.example.daily-review",
  "version": "1.0.0",
  "displayName": "Daily Review",
  "entrypoints": {"screens": ["screen.todayCard"], "commands": ["command.review"]},
  "hostCompatibility": {"api": ">=1.0.0 <2.0.0"},
  "permissions": [],
  "storage": {"namespace": "org.example.daily-review", "quotaBytes": 262144},
  "assets": [],
  "integrity": {"manifestSha256": "...", "files": []},
  "provenance": {"author": "", "source": "", "buildTool": ""}
}
```

The exact schema is `BLOCKED` until product decisions establish signing, package size limits, localization, licensing, and whether package authors can be trusted.

## 4. Declarative runtime

The first runtime MUST interpret a bounded, typed graph/AST. A node has an ID, type, input schema, output schema, validation rules, and resource cost. Examples:

- `read.selector` — obtain approved host data through a read-only selector;
- `write.record` — write only to plugin namespace;
- `form.input`, `form.submit`, `list`, `card`, `detail`, `navigation.slot`;
- `logic.condition`, `logic.switch`, `logic.map`, `logic.reduce` with bounded collection sizes;
- `time.now`, `date.local`, `duration`; no arbitrary reflection;
- `notification.request` under permission;
- `alarm.request` only through the broker and host policy;
- `export.pluginData` and `import.pluginData` within plugin namespace.

The interpreter MUST enforce maximum graph depth, node count, loop iterations, payload size, execution time, recursion prohibition, and cancellation. It MUST reject unknown node types rather than silently interpreting them.

The visual editor MUST emit the same graph schema consumed by the runtime. There must be no editor-only hidden behavior.

## 5. Capability broker

Plugins MUST call a versioned broker, never host classes directly. The broker should expose narrow interfaces such as:

```kotlin
interface PluginCapabilityBroker {
    suspend fun query(request: PluginQuery): PluginResult
    suspend fun mutate(request: PluginMutation): PluginResult
    suspend fun notify(request: PluginNotification): PluginResult
    suspend fun requestAlarm(request: PluginAlarmRequest): PluginResult
    suspend fun exportData(request: PluginExportRequest): PluginResult
}
```

This is illustrative API shape, not a drop-in implementation. Every request MUST include plugin ID, installation ID, capability version, and correlation ID. The broker MUST validate ownership, permission, quotas, input schema, and host state before dispatch.

### Initial capability tiers

- **Tier 0:** plugin metadata, local graph computation, theme tokens, plugin storage.
- **Tier 1:** approved read-only selectors for today, systems, time blocks, recall due items, and non-sensitive summaries.
- **Tier 2:** scoped plugin records, user-confirmed writes through host commands, file export/import.
- **Tier 3:** notifications and media picker, separately granted.
- **Tier 4:** constrained alarm request, host-scheduled and host-owned.
- **Never granted to runtime plugins:** direct Room access, direct DataStore access, direct-boot store, arbitrary intents, package installation, reflection, filesystem traversal, network by default, microphone/camera/location/contacts unless a future broker and privacy review explicitly define them.

## 6. Alarm safety contract

Alarm code is a protected subsystem. The plugin platform MUST NOT alter existing alarm scheduling, direct-boot storage, receivers, ringing service, full-screen activity, watchdog, channel policy, exact-alarm policy, or native bridge semantics as part of initial plugin enablement.

A future `alarm.request` capability, if approved, MUST:

- accept only a constrained declarative request;
- use a host-generated ID with plugin provenance;
- enforce minimum/maximum timing, recurrence, title, sound, vibration, and count limits;
- reject direct-boot or service requests;
- route through the existing host scheduler;
- provide cancellation and audit records;
- remain disabled by default;
- be covered by regression tests proving existing alarm behavior is unchanged.

## 7. Storage and data ownership

Plugins MUST receive an isolated namespace. The preferred initial implementation is a separate plugin database or a dedicated namespaced store, not new columns in host tables. Each record MUST include plugin ID, schema version, created/updated timestamps, and migration metadata.

Plugins MUST NOT mutate:

- the canonical web `AppState` wholesale;
- native `StateVaultEntity` directly;
- `state.ev` directly;
- host alarm, journal, PIN, or diagnostic tables;
- host Room schema without a host release migration.

Host-mediated domain actions may append canonical events when a specific, versioned capability allows it. The host remains the owner of event semantics.

## 8. UI and interaction

The host MUST expose explicit slots rather than allowing plugins to replace the shell:

- Today card/list;
- Growth hub tile/detail;
- Time-block companion panel;
- Recall companion panel;
- Settings section;
- Quick Action entry;
- plugin-owned detail route inside a host-owned container.

The host controls navigation, back behavior, theme, typography, accessibility semantics, safe areas, state restoration, lock-screen privacy, and low-energy/MVD modes. A plugin contributes a declarative view tree and event handlers within its slot budget.

The current static `NavHost` and Compose screens remain unchanged until the slot protocol is implemented and tested.

## 9. Lifecycle

States: `DISCOVERED → VALIDATED → STAGED → ENABLED → DISABLED → QUARANTINED → REMOVED`.

Installation MUST be transactional:

1. Read package without executing it.
2. Validate container, manifest, hashes, schema, compatibility, permissions, quotas, and assets.
3. Display human-readable behavior/data/permission summary.
4. Stage package and create isolated storage.
5. Run migrations and package tests in a transaction.
6. Enable only after a smoke test succeeds.
7. Record an installation snapshot and rollback metadata.

Any crash, timeout, invalid output, storage violation, repeated error, or incompatible host change MUST be able to disable/quarantine the plugin without disabling the host app.

## 10. Visual builder

The builder is a host feature or separate companion editor that produces:

- graph nodes and typed connections;
- data selectors chosen from a safe catalog;
- forms and UI slot placement;
- conditions and bounded loops;
- test cases and expected outputs;
- declared permissions and data effects;
- exportable `.bloomplugin` package.

The builder MUST show a live permission/data-flow diagram, invalid connections, estimated resource cost, and generated package manifest. It MUST not offer controls that the runtime cannot execute.

## 11. Testing and release gates

Every plugin package MUST include or be accompanied by:

- manifest/schema validation tests;
- graph determinism tests;
- permission denial tests;
- storage quota/isolation tests;
- migration up/down or rollback tests;
- host API compatibility tests;
- UI slot rendering tests;
- backup/export/import tests;
- alarm request rejection and host-scheduler tests if alarm capability is requested;
- performance and cancellation tests;
- malformed package/fuzz corpus cases.

The host CI MUST run a compatibility matrix against supported plugin API versions. Device tests MUST cover cold start, app lock, process death, reboot/direct boot, storage pressure, backup restore, package removal, and alarm behavior.

## 12. Blocked decisions

The following MUST remain `BLOCKED` until explicitly decided and documented:

- signing/trust model and whether unsigned packages are allowed;
- package maximum size and asset quotas;
- exact manifest and graph schema;
- network policy;
- plugin update/downgrade policy;
- localization and accessibility minimums;
- user/account identity model across forks;
- encrypted plugin storage requirements;
- whether plugin data is included in host backups by default;
- whether plugins may request host-domain writes;
- app fork compatibility guarantees;
- whether the visual builder is in-app, web, desktop, or all three;
- legal/licensing/provenance rules;
- release ownership for the three Android roots.

No implementation prompt may silently choose these values.
