# COMPREHENSIVE REDO, AUDIT & REFACTOR PROMPT FOR NEXT SESSION

> **Context & Mandate:** This prompt serves as the absolute source of truth for the next agent/session to audit, re-verify, refactor, and harden the Cairn / BloomQuest plugin platform transformation in `/app/applet` (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, version `3.5.0`, versionCode `36`). Because previous turns may have contained lighter model heuristics, implementation shortcuts, or unverified edge cases, you MUST perform a rigorous, line-by-line audit before declaring any phase fully verified.

---

## SECTION 1: MANDATORY AUDIT & RECONCILIATION PROTOCOL

1. **Read-Only Code & State Inspection First:**
   - Do not edit any files until you have inspected the exact state of:
     - `/src/plugins/` (`pluginSchema.ts`, `pluginValidator.ts`, `pluginInterpreter.ts`, `pluginHostContributions.ts`, `pluginAppearanceEngine.ts`, `pluginEditorEngine.ts`)
     - `/native/app/src/main/java/com/selfcarehero/nativeapp/plugins/` (`PluginSchemaAndProfile.kt`, `PluginArchiveAndS2Validator.kt`, `PluginHostContributionsEngine.kt`, `PluginAppearanceAndMediaEngine.kt`, `PluginVisualBuilderContracts.kt`)
     - `/tests/` (`pluginPlatformParity.test.ts`, `pluginPhase6.test.ts`, `pluginPhase7.test.ts`)
     - `/native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt`

2. **Verify Parity Mismatches (TypeScript vs. Kotlin):**
   - Check every `@Serializable` data class in Kotlin against its TypeScript interface counterpart in `src/plugins/pluginSchema.ts`. Ensure optional fields (`?`), default values, list types, and property names match 1:1.
   - Verify JSON serialization/deserialization strictness (`ignoreUnknownKeys = false`, strict UTF-8, duplicate key detection via `PluginJsonStrictScanner` / `PluginJsonParser`).

3. **Verify Protected Boundaries & Alarm Lock:**
   - Run `npm run verify:alarm-lock` immediately. It MUST return `7/7` clean.
   - Verify that all 26 `EXPLICITLY_DENIED_CAPABILITIES` remain strictly blocked and that `hostDataRead`, `hostDataWrite`, `hostSelectors`, `hostCommands`, `network`, `alarms`, `notifications`, and `backgroundWork` are 100% prohibited.

---

## SECTION 2: PHASE-BY-PHASE AUDIT CHECKLIST

### Phase 1 & 2: Contract, Isolated Store & Lifecycle
- [ ] **Thread Safety & File I/O:** Confirm `IsolatedPluginStore` uses `storeLock` synchronization and `limitedParallelism(1)` for all disk operations, writing via `.tmp` files and atomic `renameTo`.
- [ ] **Orphaned Data & Re-link:** Verify `scanOrphanedData()`, JSON data export envelopes (`cairn_plugin_data_v1`), schema version comparison (`backup.schemaVersion <= installed.schemaVersion`), capability superset rejection, and confirmed data restore.
- [ ] **Quarantine & Rollback:** Verify that repeated execution failures or invalid checksums trigger automatic quarantine (`PluginLifecycleState.QUARANTINED.id`), and rollback snapshots preserve previous version state cleanly.

### Phase 3: Visual Builder v1 & AI Draft Import
- [ ] **Guided 3-Step Stepper & Templates:** Verify starter templates (`tpl_daily_calm_checkin`, etc.), automatic field definition synchronization when editing form/state write nodes, and validation pre-export gates (all 10 gates).
- [ ] **AI Draft Import (`PluginDraftImporter`):** Verify strict text-files-only decoding, context version stamping, SHA-256 integrity verification, and unsigned/local development warnings.

### Phase 4: Drag-and-Drop, Outline Operations & History
- [ ] **Hierarchical Drop & Cycle Prevention:** Verify `validateDropPlacement` prevents container-inside-descendant cycles across `before`, `inside`, and `after` placements.
- [ ] **Outline Operations & Safe Deletion:** Verify `indentNode`, `outdentNode`, `wrapInContainer`, `extractComponent`, subtree duplication with unique edge/node IDs, and `deleteNodeSafely` promoting child blocks without orphaned leaves.
- [ ] **Autosave & Version History:** Verify 800ms debounced autosave, recovery session persistence under `cairn_plugins_v1::recovery::active`, and 15-entry FIFO version history capping with deduplication of identical consecutive states.

### Phase 5: Multi-Screen Route Manager & Tier-2 Inline Tools
- [ ] **Multi-Screen Route CRUD:** Verify `routes` array management inside `EditorDraftDocument` (max 16 screens, default `'main'`, safe deletion with fallback route reassignment, and route-scoped block filtering).
- [ ] **Tier-2 Block Configurators:** Verify `navigate_route` target route selector, bounded `timer_countdown` (1–30 min with in-memory state), `search_bar` collection filtering, `distill_note` 9-step deterministic non-AI rule extractor banner, and `wikilink_index` backlink/dangling note creation.

### Phase 6: Safe Host Contributions & Command Broker
- [ ] **Slot Budgets & Redacted Projections:** Verify slot budget enforcement across all 8 Tier-3 slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), and that `TodaySummaryProjection` / `TimeBlockSummaryProjection` expose zero raw Room/Vault/PIN/Keystore/Alarm data.
- [ ] **Federated Search & Command Broker:** Verify local federated search relevance ranking, and that `HostCommandBroker` enforces the strict 3 proposals / 60s rate limit, explicit user confirmation, and permanent keyword blocking for protected subsystems (`alarm`, `directboot`, `room`, `keystore`, `pin_lock`, `backup`, `sql`).

### Phase 7: Declarative Appearance & Media Extensions
- [ ] **WCAG AA Contrast & Rollback:** Verify real relative luminance calculations for theme variant palettes (minimum 4.5:1 text, 3.0:1 UI), automatic rollback to Ink & Ember Classic defaults when unreadable contrast is detected, and `APPEARANCE_PACK_INVALID` validation errors.
- [ ] **Allowlisted Typography & Motion:** Verify allowlisted font stack validation and `0.9x..2.0x` scaling bounds, bounded `<=350ms` motion packs, and automatic collapse to `0ms` under reduced motion.
- [ ] **Audio Packs & Ringtone API:** Verify procedural audio tone synthesis (`AudioTrack` using `USAGE_MEDIA`, strictly avoiding `USAGE_ALARM`), guarded ringtone catalog assignment API requiring user confirmation, and preview-only watch catalog (`PREVIEW_ONLY_NO_WEARABLE_SDK`).

---

## SECTION 3: TEST SUITE & COMPILATION GATES

After performing any necessary refactoring or auditing fixes, run the following command sequence in `/app/applet`:
1. `npm run verify:alarm-lock` (must output `7/7` clean)
2. `npx tsc --noEmit` (must output zero errors)
3. `npm test` (must execute all test suites and pass cleanly)
4. `compile_applet` and `lint_applet` (must both succeed)

## SECTION 4: COMMITMENT TO HONESTY
If any test fails or any requirement is blocked by missing toolchain (e.g. native Gradle/Robolectric execution without Android SDK), explicitly report the exact blocker. Never fabricate test results or claim native compilation verified without container toolchain support.
