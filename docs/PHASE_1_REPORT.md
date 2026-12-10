# Phase 1 Report — Shared Plugin Contract & Web/Sample Alignment

**Date:** 2026-12-09 22:25 PST  
**Phase / Chunks:** Phase 1, Chunks 1.1–1.3 (`COMPLETE` on Web & Disk Contract; `BLOCKED` / `NOT_RUN` for Native Compilation & Device Checks)  
**App Identity:** Cairn (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionName = "3.5.0"`, `versionCode = 36`, Room `v4`, Vault `STORAGE_VERSION = 25`, Plugin Storage `cairn_plugins_v1`)

---

## 1. Phase 1 Summary & Honest Status Tags

| Area / Deliverable | Status | Notes |
|---|---|---|
| Duplicate Native Renderer Cleanup (`Chunk 1.1`) | `COMPLETE` | Deleted stale `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (`PluginsScreens.kt` holds the canonical renderer). |
| Shared Plugin Contract & Validator (`Chunk 1.1`) | `COMPLETE` | Aligned Web `pluginSchema.ts`, `pluginValidator.ts`, `pluginZip.ts` 1:1 with Native `HOST_COMPATIBILITY_PROFILE.json`. |
| Isolated Runtime, Interpreter & Visual Builder (`Chunk 1.2`) | `COMPLETE` | Aligned `pluginStorage.ts`, `pluginTier2Engine.ts`, `pluginHostBridge.ts`, `pluginInterpreter.ts`, `pluginEditorEngine.ts`, and React views with Tier-1/Tier-2 routes, confirmation deletes, quotas, and Ink & Ember tokens. |
| Sample Archives, Fixtures & Parity Tests (`Chunk 1.3`) | `COMPLETE` | Synced `daily-calm-checkin.bloomplugin` (`eb17c602...`) and unpacked fixture; verified all 4 `.bloomplugin` ZIPs identical across `native/`, `public/`, `samples/`; rewrote `plugin-contract-v1.json` & `pluginPlatformParity.test.ts` (`8/8 PASS`). |
| Web Verification & Browser Audit (`Chunk 1.3`) | `COMPLETE` | `npm test` `355/355`, `tsc --noEmit` `0` errors, `verify:alarm-lock` `7/7`, Vite build + lint `PASS`, Playwright Round 2 (`1440x900` & `390x844`) `0` console errors/warnings. |
| Native Kotlin Compilation, Unit Tests & APK (`Phase 1 Native Gate`) | `BLOCKED` / `NOT_RUN` | `java`, `javac`, `gradle`, `adb`, `apksigner` are absent on container (`NONE_FOUND`); JDK/Android SDK intentionally **NOT installed** per user instruction (`"don't install sdk and jdk now do it when i say"`). |
| Native Runtime Hardening (`Phase 2`) & Hardware QA (`Phase 9`) | `NOT_RUN` / `UNVERIFIED` | Scheduled in Phases 2–9 after Phase 1 closeout. |

---

## 2. Exact Files Changed in Phase 1 (Chunks 1.1–1.3)

### Deleted (Duplicate Drift Cleanup)
- `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (deleted stale collision with canonical `PluginsScreens.kt`)

### Modified — Web Plugin Engine, UI & Home Integration (`10` files)
1. `src/plugins/pluginSchema.ts` — Canonical contract matching `HOST_COMPATIBILITY_PROFILE.json` (`pluginApiVersion = 1`, `>=1.0.0 <2.0.0`, slot `approved.plugin.detail`, 4 allowed `plugin.*` capabilities, 26 denied `host.*` patterns, 13 node types, 7 value types, Tier-1 & Tier-2 quotas).
2. `src/plugins/pluginValidator.ts` — Dual Native v1/v2 & S2 normalization (`graph/screens.json`, `graph/workflows.json`, `graph/selectors.json`, `graph/commands.json`, `SIGNATURE_STATUS.txt`, `checksums.sha256`), security corpus checks, semver host compatibility checks, touch target `>= 48dp` validation.
3. `src/plugins/pluginZip.ts` — ZIP traversal, symlink, duplicate path, compression ratio (`<= 25x`), and asset/package byte limits.
4. `src/plugins/pluginStorage.ts` — Isolated `cairn_plugins_v1::` storage, S4/S5 lifecycle states, quarantine/recovery, rollback snapshot restore, downgrade protection, orphan data lifecycle (`export`, `relink`, `delete`), and `cairn_plugin_data_v1` export/import.
5. `src/plugins/pluginTier2Engine.ts` — Offline Tier-2 keyword/PARA/tag search, `[[WikiLink]]` indexer + dangling note creation, bounded 1–30m in-memory countdown, and 9-step deterministic non-AI Rule Distiller.
6. `src/plugins/pluginHostBridge.ts` — Host bridge constrained strictly to `approved.plugin.detail` slot projections without raw host database/alarm mutations.
7. `src/plugins/pluginInterpreter.ts` — Enforces capability redaction, multi-route `__nav_route__` navigation gated on `plugin.localComputation` + declared routes, confirmed delete, cancellation, and idempotency.
8. `src/plugins/pluginEditorEngine.ts` — Tier-1 & Tier-2 Visual Builder drafts, 5 starter templates, 12 palette blocks, reorder/duplicate/undo/redo, `accessibilityLabel` fallback in compilation, default bounded `note` field (`maxLength: 280`) for newly added `form`/`state_write` blocks, preference for populated forms in `simulatePluginDraft`, and `.bloomplugin` ZIP roundtrip.
9. `src/components/plugins/PluginDeclarativeRenderer.tsx` — Added `prevPluginIdRef` form state reset when switching plugins, multi-route `nav[aria-label="Plugin sub-screens"]` wiring, accessible >= 44px controls, and Ink & Ember tokens.
10. `src/components/plugins/PluginsWorkspaceView.tsx` — Bottom padding `pb-28` across `plugins`, `plugin_detail`, and `plugin_editor` to clear fixed `BottomNav`; styled `'warning'` validation messages with `--ember` / `--ember-text` rather than `--danger`.
11. `src/screens/TodayScreen.tsx` — Updated Home plugin section to query `getActiveSlotPluginRenders(pluginStore, 'approved.plugin.detail')` and expose clean launch/builder links.

### Synced Sample Archives & Fixtures
- `samples/plugins/daily-calm-checkin.bloomplugin` (`sha256: eb17c602235ee2a16863583f028c3de53df5e70f2ca085f3f3eaeb2ef9f495bd`)
- `public/assets/sample_plugins/daily-calm-checkin.bloomplugin` (`sha256: eb17c602235ee2a16863583f028c3de53df5e70f2ca085f3f3eaeb2ef9f495bd`)
- `samples/plugins/daily-calm-checkin/*` (unpacked canonical v1 structure matching `org.cairn.daily-calm-checkin`, removing stale pre-overhaul package files)

### Rewritten Tests & Fixtures
- `tests/fixtures/plugin-contract-v1.json` (`contractVersion: 2`, mirrors `HOST_COMPATIBILITY_PROFILE.json` and `DAILY_CALM_CHECKIN_PACKAGE/manifest.json`)
- `tests/pluginPlatformParity.test.ts` (8 comprehensive parity suites replacing legacy Web-only assertions)

### Documentation Added / Updated (Current Closeout Step)
- `docs/PHASE_1_REPORT.md` (this report)
- `AI_CURRENT_STATE.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_SESSION_LOGS/2026-12-09_2225_phase1-shared-contract-complete.md`

---

## 3. What Was Already Present vs Missing vs Repaired

### Already Present
- Canonical Native plugin contract & runtime in `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/` (`7` files), `PluginsScreens.kt`, `docs/plugin-context/` (`15` context files including `HOST_COMPATIBILITY_PROFILE.json`), Tier-2 bundles (`psycho-cybernetics`, `second-brain`, `journal-hub`), `daily-calm-checkin-1.0.0/` S2 layout sample, and `PluginPlatformContractTest.kt` / `PluginHostRobolectricTest.kt`.
- All 21 protected native files (`alarms/*`, `data/*`, `schemas/*`, `AndroidManifest.xml`, `build.gradle.kts`, `libs.versions.toml`, `debug-only.keystore`) and all 7 Web `verify:alarm-lock` files.

### Missing / Incompatible Before Phase 1
- Legacy Web plugin modules used `org.cairn.sample.daily_calm_checkin`, `today_quick_action`, unapproved `host.*` capabilities, 8 node types, 4 value types, and flat `listVariable`, causing mutual rejection with Native `.bloomplugin` packages.
- `samples/plugins/daily-calm-checkin*` and `public/assets/sample_plugins/daily-calm-checkin.bloomplugin` held stale pre-overhaul manifests.
- Duplicate `native/.../ui/components/PluginDeclarativeRenderer.kt` collided with `PluginsScreens.kt`.

### Repaired During Phase 1 & Browser Verification
- Unified contract across Web, fixtures, tests, and sample archives so all 4 Tier-1/Tier-2 `.bloomplugin` packages validate identically across Web and Native contract rules.
- Fixed Round 1 Playwright findings: `BottomNav` overlapping plugin buttons (`pb-12` -> `pb-28`), warning alerts mis-styled with `var(--danger)` instead of `var(--ember)`, missing `accessibilityLabel` fallback in Visual Builder compilation, and empty newly dropped form blocks interfering with draft simulation (`addNodeFromPalette` & `simulatePluginDraft`).
- Fixed `PluginDeclarativeRenderer` form state persistence leak when switching plugins (`prevPluginIdRef`) and multi-route sub-screen navigation from any sub-screen (`__nav_route__`).

---

## 4. Verification Executed & Exact Results

| Check | Result | Scope / Evidence |
|---|---|---|
| `npx --yes tsx --test tests/pluginPlatformParity.test.ts` | `COMPLETE` (`8 / 8 PASS`) | Host profile parity, all 4 `.bloomplugin` ZIPs, S2 normalization, negative security corpus, interpreter/Tier-2 engine, S5 lifecycle/quarantine/rollback/export-import, Visual Builder, Ink & Ember UI rules |
| `npm run verify:alarm-lock` | `COMPLETE` (`7 / 7 PASS`) | All 7 protected Web alarm/bridge files match baseline SHA-256 |
| `npx tsc --noEmit` | `COMPLETE` (`0` errors) | Full TypeScript type-check clean |
| `npm test` | `COMPLETE` (`355 / 355 PASS`, `47` suites) | Full Web test suite (`0` failed, `0` skipped) |
| `compile_applet` (Vite production build) | `COMPLETE` (`PASS`) | Applet compiled cleanly |
| `lint_applet` (`npm run lint`) | `COMPLETE` (`PASS`) | Zero syntax/import/lint issues |
| `sha256sum` on sample `.bloomplugin` bundles | `COMPLETE` (`12 / 12` match) | `daily-calm-checkin` (`eb17c602...`), `journal-hub` (`3bf6a987...`), `psycho-cybernetics` (`49fc63d6...`), `second-brain` (`ffe7a03e...`) byte-identical across `native/app/src/main/assets/sample_plugins/`, `public/assets/sample_plugins/`, and `samples/plugins/` |
| `playwright-cli` Round 2 (`1440x900` & `390x844`) | `COMPLETE` (`0` console errors/warnings) | Daily Calm execution + `reload()` persistence + 2-step delete; Second Brain Tier-2 route switch + 9-step deterministic Rule Distiller; Visual Builder (`Psycho-Cybernetics`, zero false warning boxes, `Saved Record` sim); `390x844` mobile Today screen (`scrollWidth <= innerWidth`, `Plugins & Builder (3)` rendered) |
| Native toolchain check (`command -v java javac gradle adb apksigner`) | `BLOCKED` (`NONE_FOUND`) | No JDK 17 or Android SDK 36 installed (intentionally deferred until user requests installation) |
| Native `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug` | `NOT_RUN` / `BLOCKED` | Blocked by missing JDK/Android SDK on container |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | `NOT_RUN` | Requires emulator/physical Android device |

---

## 5. Native vs Preview Parity & Remaining Work

- **Native vs. Preview Behavior Match:** **Contract-aligned on disk (`MATCH` across schemas, slots, capabilities, node/value types, quotas, S2/v1 dual archive rules, Tier-2 operations, and `.bloomplugin` samples)**; **runtime execution on Android remains `UNVERIFIED` / `BLOCKED`** in this container until JDK 17 & Android SDK 36 are provisioned when directed by the user. Note also one minor Phase 0 resource discrepancy (`native/app/src/main/res/drawable/ic_launcher_background.xml` absent locally while `res/values/ic_launcher_background.xml` defines `#F6F5F2`) and any overlapping/broken native `plugins/*.kt` tests to audit in Phase 2.
- **What Remains Unfinished (Phases 2–9):**
  - **Phase 2 (Native Runtime Hardening):** Audit & harden `native/.../plugins/*.kt` & `PluginPlatformContractTest.kt` / `PluginHostRobolectricTest.kt` (cancellation, idempotency, isolated storage, rollback, orphan handling, process-death recovery, resource consistency).
  - **Phases 3–5:** Beginner-friendly builder flow polish, real visible Drag-and-Drop + Outline parity + Undo/Redo/Autosave, multi-screen nested hubs.
  - **Phases 6–7:** Safe Host Contributions (`HOME_CARD`, `QUICK_ACTION`, `SYSTEMS_SPECIALIST_HUB`, etc.) + Declarative Theme/Font/Animation/Audio packs + Native UI layout alignment (`Today`, `Systems`, `Time Blocking`, `Insights`, `Settings` + multi-font customization) per user visual references.
  - **Phases 8–9:** Final 1:1 behavioral parity, Native APK compilation/signing, badging, and device/TalkBack/accessibility QA.
- **Exact Next Chunk:** **Phase 2, Chunk 2.1** — Audit `native/.../plugins/*.kt`, `PluginsScreens.kt`, `SanctuaryViewModel.kt`, `PluginPlatformContractTest.kt`, and `PluginHostRobolectricTest.kt` against the finalized Phase 1 shared contract (checking overlaps, broken/drifted contract tests, process-death/concurrency/cancellation safety, and `ic_launcher_background` resource consistency).
