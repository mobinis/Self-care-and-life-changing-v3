# COMPREHENSIVE REDO, AUDIT & REFACTOR PROMPT FOR NEXT SESSION

> **Context & Mandate:** This prompt serves as the absolute source of truth for the next agent/session to audit, re-verify, refactor, and harden the Cairn / BloomQuest plugin platform transformation in `/app/applet` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, version `3.5.0`, versionCode `36`). Because previous turns may have contained lighter model heuristics, implementation shortcuts, or unverified edge cases, you MUST perform a rigorous, line-by-line audit before declaring any phase fully verified.

---

## SECTION 1: MANDATORY AUDIT & RECONCILIATION PROTOCOL

1. **Read-Only Code & State Inspection First:**
   - Do not edit any files until you have inspected the exact state of:
     - `/src/plugins/` (`pluginSchema.ts`, `pluginValidator.ts`, `pluginInterpreter.ts`, `pluginHostContributions.ts`, `pluginAppearanceEngine.ts`, `pluginEditorEngine.ts`)
     - `/native/app/src/main/java/com/selfcarehero/nativeapp/plugins/` (`PluginSchemaAndProfile.kt`, `PluginArchiveAndS2Validator.kt`, `PluginHostContributionsEngine.kt`, `PluginAppearanceAndMediaEngine.kt`, `PluginVisualBuilderContracts.kt`)
     - `/tests/` (`pluginPlatformParity.test.ts`, `pluginPhase2Phase3.test.ts`, `pluginPhase4.test.ts`, `pluginPhase5.test.ts`, `pluginPhase6Phase7.test.ts`)
     - `/native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt`

2. **Verify Parity Mismatches (TypeScript vs. Kotlin):**
   - Check every `@Serializable` data class in Kotlin against its TypeScript interface counterpart in `src/plugins/pluginSchema.ts`. Ensure optional fields (`?`), default values, list types, and property names match 1:1.
   - Verify JSON serialization/deserialization strictness (`ignoreUnknownKeys = false`, strict UTF-8, duplicate key detection via `PluginJsonStrictScanner` / `PluginJsonParser`).

3. **Verify Protected Boundaries & Alarm Lock:**
   - Run `npm run verify:alarm-lock` immediately. It MUST return `7/7` clean.
   - Verify that all 26 `EXPLICITLY_DENIED_CAPABILITIES` remain strictly blocked and that `hostDataRead`, `hostDataWrite`, `hostSelectors`, `hostCommands`, `network`, `alarms`, `notifications`, and `backgroundWork` are 100% prohibited.

---

## SECTION 2: PHASE-BY-PHASE AUDIT CHECKLIST (`2026-12-10` RECONCILED)

> **Status Note:** All items checked `[x]` below are **VERIFIED on Web/TypeScript (`373/373` tests + `23/23` reality audit + `7/7` alarm lock)** and **IMPLEMENTED ON DISK + statically audited on Native Kotlin**. Native Android runtime execution (`:app:testDebugUnitTest`, `:app:lintDebug`, APK assembly) remains **`BLOCKED / NOT_RUN`** here because JDK 17 and Android SDK 36 are absent and must NOT be installed without explicit permission.

### Phase 1 & 2: Contract, Isolated Store & Lifecycle
- [x] **Thread Safety & File I/O:** `IsolatedPluginStore` uses `storeLock` synchronization and `limitedParallelism(1)` (`pluginIoDispatcher`) for disk operations, writing via `.tmp` files and atomic `renameTo` (static Kotlin audit PASS; JVM runtime `NOT_RUN`).
- [x] **Orphaned Data & Re-link:** `scanOrphanedData()`, JSON data export envelopes (`cairn_plugin_data_v1`), schema version comparison (`backup.schemaVersion <= installed.schemaVersion`), capability superset rejection, and confirmed data restore verified on Web and written cleanly on Native.
- [x] **Quarantine & Rollback:** Repeated execution failures or invalid checksums trigger automatic quarantine (`quarantined`), and rollback snapshots preserve previous version state cleanly.

### Phase 3: Visual Builder v1 & AI Draft Import
- [x] **Guided 3-Step Stepper & Templates:** Starter templates (`tpl_daily_calm_checkin`, etc.), automatic field definition synchronization when editing form/state write nodes, and all 10 validation pre-export gates verified (`pluginPhase2Phase3.test.ts`).
- [x] **AI Draft Import (`PluginDraftImporter`):** Strict text-files-only decoding, context version stamping, SHA-256 integrity verification, and unsigned/local development warnings verified.

### Phase 4: Drag-and-Drop, Outline Operations & History
- [x] **Hierarchical Drop & Cycle Prevention:** `validateDropPlacement` prevents container-inside-descendant cycles across `before`, `inside`, and `after` placements (`pluginPhase4.test.ts`).
- [x] **Outline Operations & Safe Deletion:** `indentNode`, `outdentNode`, `wrapInContainer`, `extractComponent`, subtree duplication with unique edge/node IDs, and `deleteNodeSafely` promoting child blocks without orphaned leaves verified.
- [x] **Autosave & Version History:** 800ms debounced autosave, recovery session persistence under `cairn_plugins_v1::recovery::active`, and 15-entry FIFO version history capping with deduplication of identical consecutive states verified.

### Phase 5: Multi-Screen Route Manager & Tier-2 Inline Tools
- [x] **Multi-Screen Route CRUD:** `routes` array management inside `EditorDraftDocument` (max 16 screens, default `'main'`, safe deletion with fallback route reassignment, route-scoped block filtering & active-route placement) verified (`pluginPhase5.test.ts`).
- [x] **Tier-2 Block Configurators:** `navigate_route` target route selector, bounded `timer_countdown` (1–30 min with in-memory state & `autoPause`/`soundHook`), `search_bar` collection filtering, `distill_note` 9-step deterministic non-AI rule extractor with `"Deterministic Non-AI Extraction"` disclosure banner restored across modular Web views & Native `PluginsScreens.kt`, and `wikilink_index` backlink/dangling note toggles verified.

### Phase 6: Safe Host Contributions & Command Broker
- [x] **Slot Budgets & Redacted Projections:** Slot budget enforcement across all 8 Tier-3 slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), preserved `{{host.*}}` safe summary interpolation, error-isolated boundary wrappers on Web & Native (`TodayScreen`, `TimeBlockingScreen`, `GrowthScreen`, `StatsScreen`, `SettingsScreen`), and zero raw Room/Vault/PIN/Keystore/Alarm data verified (`pluginPhase6Phase7.test.ts`).
- [x] **Federated Search & Command Broker:** Local federated search relevance ranking and `HostCommandBroker` 3 proposals / 60s rate limit, explicit Approve/Decline UI, and permanent keyword blocking for protected subsystems (`alarm`, `directboot`, `room`, `keystore`, `pin_lock`, `backup`, `sql`) verified.

### Phase 7: Declarative Appearance & Media Extensions
- [x] **WCAG AA Contrast & Rollback:** Relative luminance verification for theme variant palettes (minimum 4.5:1 text, 3.0:1 UI), automatic rollback to Ink & Ember Classic defaults on unreadable contrast, and `APPEARANCE_PACK_INVALID` validation errors verified (`pluginPhase6Phase7.test.ts`).
- [x] **Allowlisted Typography & Motion:** Allowlisted local font stack validation, `0.9x..2.0x` scaling bounds, bounded `<=350ms` motion packs, and automatic collapse to `0ms` under reduced motion verified across modular `AppearanceMediaStudioPanel.tsx`, `PluginBuilderAppearanceTab.tsx`, and Native `PluginAppearanceAndMediaEngine.kt` + `PluginsScreens.kt`.
- [x] **Audio Packs & Ringtone API:** Procedural audio tone synthesis (Web Audio API on Web; `AudioTrack` using `USAGE_MEDIA` & `CONTENT_TYPE_SONIFICATION` on Native, strictly avoiding `USAGE_ALARM`), guarded ringtone catalog assignment API requiring user confirmation, and preview-only Watch/Dial catalog (`PREVIEW_ONLY_NO_WEARABLE_SDK`) verified.

---

## SECTION 3: TEST SUITE & COMPILATION GATES (2026-12-10 RUN)

1. `npm run verify:alarm-lock` -> **`7 / 7 PASS`**
2. `npx tsc --noEmit` -> **`0` errors**
3. `npm test` -> **`373 / 373 PASS` across `51` suites (`0` failed)**
4. `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` -> **`23 / 23 PASS` across `4` suites (`0` failed)**
5. `compile_applet` and `lint_applet` -> **`PASS`**
6. Native `:app:testDebugUnitTest` / `:app:lintDebug` / `:app:assembleDebug` / `:app:assembleRelease` -> **`BLOCKED / NOT_RUN`** (JDK 17 & Android SDK 36 absent; do not install without explicit permission)

## SECTION 4: COMMITMENT TO HONESTY
If any test fails or any requirement is blocked by missing toolchain (e.g. native Gradle/Robolectric execution without Android SDK), explicitly report the exact blocker. Never fabricate test results or claim native compilation verified without container toolchain support.
