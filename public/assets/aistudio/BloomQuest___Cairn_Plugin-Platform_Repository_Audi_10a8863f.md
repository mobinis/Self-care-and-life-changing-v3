# BloomQuest / Cairn Plugin-Platform Repository Audit

**Audit mode:** read-only evidence review  
**Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3.git`  
**Checked-out commit:** `4acb002a7d874002e47889840411d3874b7ab7e8`  
**Commit date:** `2026-11-28T10:14:08+06:00`  
**Commit message:** `chore: rebrand to Cairn and update to v3.5.0`  
**Audit path:** `/home/ubuntu/bloomquest-source-audit`

## Executive conclusion

The current app can become the base of a long-lived offline add-on platform, but it is **not currently a plugin platform** and cannot safely become one by merely accepting `.bloomplugin` files. The safest path is an additive host-runtime project: preserve the current app, alarms, native data, and static screens; add a versioned declarative plugin interpreter, capability broker, plugin storage namespace, UI slot protocol, package validator, permissions model, rollback/quarantine flow, and test harness.

The first supported plugin class should be a **runtime-safe declarative graph plugin**. A package may contain manifest metadata, declarative screens/cards/forms/commands/queries/workflows, assets, migrations, tests, and documentation. It must not contain arbitrary Kotlin, Java, native code, arbitrary JavaScript, or an unrestricted WebView script and expect the existing APK to execute it. Those require a separate compiled release or app fork.

The native alarm system must remain a host-owned protected subsystem. Plugins may request a constrained alarm capability through a broker only after explicit permission and validation; plugins must never access `AlarmManager`, direct-boot storage, foreground ringing services, notification channels, exact-alarm policy, or alarm state-machine tables directly.

## Evidence confidence labels

- **CONFIRMED:** directly observed in the checked-out source or command output.
- **DOCUMENTED-CONFLICT:** stated in repository documentation but contradicted by current source or newer metadata.
- **BLOCKED:** could not be executed or verified in this sandbox; no source conclusion is inferred.
- **PROPOSED:** architecture required to satisfy the user's plugin-platform goals; not present in the repository.

## Confirmed current architecture

### Web application

- React 19, TypeScript 5.7, Vite 6, Tailwind 4 are declared in `package.json`.
- `src/context/AppContext.tsx` is a large root state/action/persistence/UI coordinator.
- `src/types/index.ts` contains the canonical web `AppState` and domain entities.
- `src/services/storagePersistence.ts` owns IndexedDB primary persistence, Capacitor Preferences/localStorage mirror/fallback behavior, schema migrations, checksum validation, backup/import, and media portability.
- Existing variants are static configuration in `src/config.ts`. The four IDs are `core`, `sprint`, `mind`, and `growth`. Switching stores an active variant ID in localStorage and selects variant configuration; it does not discover code, install UI modules, or add native capabilities.
- `src/services/nativeReminderBridge.ts` is a narrow bridge for permission queries, scheduling, cancellation, snoozing, testing, synchronization, and pending alarm actions. It is not a general extension API.
- `state.ev` is the canonical completion/event history for Life Systems and related progression behavior.

### Current native Android app

- The intended current native app is under `native/`, using Kotlin, Jetpack Compose, Room, DataStore, WorkManager, Biometric, Kotlin serialization, and KSP.
- `native/app/build.gradle.kts` confirms namespace `com.selfcarehero.nativeapp`, application ID `io.github.mobinis.cairn`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, version code `35`, version name `3.5.0`.
- `native/app/src/main/.../MainActivity.kt` defines statically compiled Compose navigation and screen composition. Routes and screens are compiled into the APK.
- `SanctuaryViewModel.kt` owns a very broad action surface and directly coordinates repository, alarms, backups, self-tests, domain engines, and UI state.
- `SanctuaryRepository.kt` persists the canonical state vault and mirrors selected entities into Room tables. Its atomic replacement path clears and rewrites host-owned tables.
- `AppDatabase.kt` is Room version 4 with host-owned migrations 1→2, 2→3, and 3→4. The schema includes state, nodes, events, time blocks, alarms, future plans, learned items, journals, friction logs, alarm instances, and alarm events.
- `SanctuaryDao.kt` exposes host-owned queries and mutation helpers. There is no plugin namespace or extension DAO.
- Native alarm components include AlarmManager scheduling, direct-boot storage, receivers, ringing service, full-screen activity, notification channels, watchdog workers, and alarm diagnostics. These are protected boundaries.
- The native manifest explicitly has alarm/notification/full-screen/foreground-service/wake-lock/boot-related permissions and zero `SYSTEM_ALERT_WINDOW`.
- The Gradle build computes a native source hash and embeds build identity fields, but does not include plugin manifest identity or plugin hashes.

### Historical/build areas

Three Android/build roots exist and must not be conflated:

1. `android/`: legacy Capacitor/WebView project.
2. `app/`: older native Kotlin/WebView host.
3. `native/`: current pure Kotlin/Compose direction.

The repository also contains generated or derived candidates including `build_apk_tmp/`, `dev-dist/`, `public/`, ZIP archives, extracted prompts, screenshots, and staged APK/download assets. No cleanup was performed.

## Baseline verification results

### Web baseline

The sandbox clone had no `node_modules/` and no `package-lock.json`, `npm-shrinkwrap.json`, `pnpm-lock.yaml`, or `yarn.lock`. `npm ci --ignore-scripts --dry-run` failed with npm `EUSAGE` because `npm ci` requires a lockfile. The baseline command therefore cannot distinguish source errors from dependency setup errors in this environment.

The attempted web output is dominated by missing-module and JSX-type errors such as missing `react`, `react-dom`, `lucide-react`, and `JSX.IntrinsicElements`. These are consistent with absent dependencies and are **not valid evidence of a broken checked-out source**. No `npm install` was run because it would create an untracked lockfile and alter the audit environment.

Repository CI expects `npm ci` in `.github/workflows/web.yml`, but the checked-out tree does not contain the lockfile required by that CI command. This is a reproducibility blocker that should be resolved separately from plugin work.

### Native baseline

The corrected command found `native/gradlew` and downloaded Gradle 8.10.2, but Gradle stopped before compilation with:

`SDK location not found. Define a valid SDK location with an ANDROID_HOME environment variable or by setting the sdk.dir path in .../native/local.properties.`

Therefore native unit tests are **BLOCKED by missing Android SDK configuration**, not failed by a confirmed source defect. The command temporarily changed the executable bit on `native/gradlew`; it was restored. Final `git status --short` and `git diff --exit-code` were clean.

## Documentation contradictions

The current source/build metadata says Cairn 3.5.0, version code 35. Several documents retain older claims:

- `TESTING.md` and `RELEASE_CHECKLIST.md` describe a stale 22-test / v1.6.0 baseline.
- `docs/ANDROID_COMPLETENESS.md`, `docs/HARDENING.md`, `docs/FEATURE_AND_IDEA_LEDGER.md`, and session records describe Build #5, version code 5, version name `3.0.0-cairn-research`, and 119 native tests.
- Other records claim 239, 270, 309, or 315+ web tests.
- `AI_HANDOFF.md`, `HANDOFF.md`, and older architecture material contain historical versions, package IDs, and workflow claims.

These documents are useful historical evidence but must not be treated as current release truth until reconciled. The plugin specifications must identify their source-of-truth hierarchy and refuse to generate compatibility claims from stale documents.

## Feasibility classification

| Extension concept | Classification | Current status | Safe conclusion |
|---|---|---|---|
| Static `core/sprint/mind/growth` selection | Existing static variant | Implemented | Keep as compatibility behavior; do not call it a plugin system. |
| Declarative cards, forms, selectors, calculations, workflows | Runtime-safe declarative plugin | Not implemented | Feasible after adding a compiled interpreter and broker. |
| Visual drag-and-drop that emits declarative workflows | Runtime-safe declarative plugin authoring | Not implemented | Feasible only if the editor targets the same versioned graph schema. |
| Arbitrary Kotlin/Java in imported file | Source/build-time plugin | Not supported | Requires compilation, signing, review, and APK release; never load directly from storage. |
| Arbitrary JavaScript in imported file | Source/build-time or sandboxed runtime | Not supported | Do not execute in native app without a separately designed sandbox and threat model. |
| Dynamic Compose screen code | Source/build-time plugin | Not supported | Current routes/screens are compiled; add explicit host UI slots instead. |
| Plugin-owned AlarmManager/direct-boot/service | Forbidden | Not supported | Keep alarm infrastructure host-owned. Broker only. |
| New app identity/fork/package ID | App fork/variation | Existing build/config concept | Maintain as a separate compiled product line, not as a runtime plugin. |
| Legacy Capacitor packaging | Legacy packaging | Present historically | Do not use as the current native extension boundary. |

## Required additive architecture

1. **Plugin package reader:** `.bloomplugin` as a ZIP-based package with a canonical manifest; ZIP and folder imports are adapters, not separate semantic formats.
2. **Canonical manifest/schema version:** immutable `formatVersion`, host compatibility range, plugin ID/version, permissions, declared storage, UI contributions, commands, workflows, assets, migrations, tests, and provenance.
3. **Declarative runtime:** a compiled Kotlin interpreter for a bounded AST/graph. No reflection-based arbitrary code loading.
4. **Capability broker:** explicit, versioned, permission-checked host services for read-only selectors, scoped state writes, notifications, media selection, backup/export, and constrained alarms.
5. **Storage namespace:** plugin-owned records/files keyed by plugin ID and installation scope; never write directly to host Room tables or the canonical state vault.
6. **UI slot protocol:** named host slots such as Today cards, Growth hubs, Settings sections, Quick Actions, and plugin detail routes. The host owns navigation, lifecycle, theming, accessibility, and safe-area behavior.
7. **Import/install transaction:** inspect → validate → show permissions/data effects → stage → run migrations in sandbox → enable → smoke test → commit, with rollback and quarantine.
8. **Test harness:** manifest/schema validation, graph execution tests, migration tests, host capability contract tests, permission denial tests, alarm safety tests, backup round-trip tests, performance/resource limits, and golden UI contract checks.
9. **Export/context pack:** a sanitized, generated compatibility bundle that includes current API schemas, canonical data contracts, host version/build hash, protected-boundary list, known bugs, test commands, and explicit unknowns.

## Cleanup candidates (audit only; no deletion)

- Reconcile or archive stale release/testing/hardening documents with an explicit `historical` label.
- Decide which of `android/`, `app/`, and `native/` is maintained; retain historical roots read-only until a release owner approves deletion.
- Add the missing web lockfile or change CI to a deliberately pinned alternative; do not silently modify dependency policy during plugin work.
- Inventory and likely remove generated APK/ZIP/download/screenshot/prompt artifacts from source control after checking release provenance.
- Separate canonical specifications from session logs and generated deliverables.
- Add a machine-readable source-of-truth file for app identity, schema versions, test counts, and maintained build paths.

## Non-goals for the first implementation

- No arbitrary native code loading.
- No plugin-owned alarms, boot receivers, foreground services, notification channels, or direct-boot storage.
- No direct writes to host Room tables or `state.ev` without a host capability contract.
- No automatic deletion or migration of existing user data.
- No replacement of the current native app shell, alarm code, or static features.
- No claim that the platform is complete until Android SDK-backed tests and device tests pass.
