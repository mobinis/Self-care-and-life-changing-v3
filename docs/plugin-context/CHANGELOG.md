# Plugin Platform Changelog

## v1.9.0-phase7-tier4-appearance-media (Phase 7 — Host v3.5.0 / versionCode 36)
- Added Tier-4 Declarative Appearance & Media Extensions (`PluginAppearanceAndMediaEngine`): WCAG AA contrast auditor with automatic Ink & Ember rollback (`APPEARANCE_PACK_INVALID`), allowlisted local Font Packs + `0.9x..2.0x` scale, bounded `<=350ms` & reduced-motion animation engine, offline non-alarm procedural chimes, guarded Ringtone Catalog API, and preview-only Watch/Dial catalog.

## v1.8.0-phase6-tier3-host-contributions (Phase 6 — Host v3.5.0 / versionCode 36)
- Added Tier-3 Safe Host Contributions (`PluginHostContributionsEngine`): 8 opt-in host UI slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), redacted `TodaySummaryProjection` & `TimeBlockSummaryProjection`, local Federated Search, and user-confirmed 3/60s rate-limited `HostCommandBroker`.

## v1.7.0-phase4-tier2-big-hubs (Phase 4a-4d — Host v3.5.0 / versionCode 36)
- Added Tier-2 Multi-Screen Local-Domain runtime (`PluginTier2DomainEngine`): isolated `routeId`/`routeStack` navigation inside `approved.plugin.detail`, Tier-2 isolated storage quotas (2 MiB state / 5,000 records per collection), offline filtered search (`SEARCH_BAR`), deterministic `[[WikiLink]]` backlink indexing & dangling note creation (`WIKILINK_INDEX`), bounded 1-30 min in-memory countdown (`TIMER_COUNTDOWN`), and 9-step deterministic non-AI `DISTILL_NOTE`.
- Added 3 bundled Tier-2 reference hubs (`org.cairn.psycho-cybernetics`, `org.cairn.second-brain`, `org.cairn.journal-hub`), Tier-2 Visual Builder templates & palette blocks, while keeping `plugin.localAiAssist = UNAVAILABLE_NEEDS_DECISION` and Phases 5-6 deferred.

## v1.6.0-phase3c-visual-builder-v1 (Phase 3c — Host v3.5.0 / versionCode 36)
- Upgraded Visual Builder v1 (`PluginVisualBuilderContracts` + `PluginVisualEditorScreen`) with Section Container nesting (`container`), pre-commit drag/drop & connection validation, live compatibility checklist, schema-driven property forms, `.bloomdraft.json` bidirectional load/export, SavedStateHandle/disk process-death recovery, and 10-gate pre-export verification.

## v1.5.0-phase3b-import-ai-draft (Phase 3b — Host v3.5.0 / versionCode 36)
- Added S9.6 `Import AI Draft` (`PluginDraftImporter` + `ImportAiDraftDialog`) accepting `.bloomdraft.json` files or pasted JSON, enforcing text-files-only & S2/v1 validation, flagging older export `contextVersion` stamps, computing SHA-256 checksums only after validation, marking packages local/unsigned, displaying pre-stage capability & data summaries, and providing `Copy errors` on rejection.

## v1.4.0-phase3a-export-context (Phase 3a — Host v3.5.0 / versionCode 36)
- Added offline S9 `Export Context` generator (`PluginExportContextGenerator`) producing `cairn-ai-context_v<appVersion>_<YYYY-MM-DD>.md` with live registry specs, availability table, validation catalog, working Tier-1 example, S9.5 AI workflow, and redaction self-check.
- Added `Export Context` button & preview/CreateDocument flow in `PluginsManagerScreen` and `PluginVisualEditorScreen`.

## v1.3.0-phase2-engine (Phase 2c-2f — Host v3.5.0 / versionCode 36)
- Added S4 orphaned-data scanner, orphan JSON export, validated capability/schema Re-link gate, confirmed orphan deletion, and staged strict import preview (`PluginDataTransferManager`).
- Added S12 `PluginSlotRenderer` shared screen state machine (`UNINITIALIZED`, `LOADING`, `READY`, `EMPTY`, `VALIDATION_ERROR`, `STORAGE_QUOTA_REACHED`, `DISABLED`, `QUARANTINED`, `REMOVED`), S3 text/formula sanitization, and cooperative interpreter cancellation.
- Added S5 `PluginLifecycleManager` enforcing lifecycle transitions (including `DISCOVERED`/`REMOVED`), transactional activation with pre-enable install smoke test, forward-safe migration / downgrade `BLOCKED` retention, full package+storage rollback snapshots, and repeated-failure quarantine.
- Added S10 `PluginTestRunner` executing `tests/*.json` conformance fixtures against the native interpreter and isolated store.

## v1.2.0-s2-validator (Phase 2b — Host v3.5.0 / versionCode 36)
- Added explicit `PluginArchiveValidator` and `PluginPackageImporter` with ZIP central-directory & filesystem special-file (`FIFO`/`CHR`/`BLK`/`SOCK`) rejection, compression-ratio bomb checks, NFC Unicode ID/path validation, and per-asset byte limits.
- Added strict S2 package layout validation & normalization (`graph/{screens,workflows,selectors,commands}.json`, `checksums.sha256`, `SIGNATURE_STATUS.txt`, >=48dp touch checks, `allowRecursion = false`) alongside Native v1 packages.

## v1.1.0-contract (Phase 2a — Host v3.5.0 / versionCode 36)
- Aligned `HostCompatibilityProfile` with S1 contract fields, Tier 1 active vs Tiers 2-4 deferred boundaries, and `unsupportedFeatures` list.
- Tightened canonical `pluginId` regex per S2 (`^[a-z][a-z0-9]*(\.[a-z0-9]+(-[a-z0-9]+)*)+$`) and updated default `maxNodeCount` to 100 / `maxEdgeCount` to 128.
- Expanded S1 published context artifacts to 15 files (added `ACCESSIBILITY_RULES.md` and `TEST_FIXTURE_FORMAT.md`).

## v1.0.0 (Host v3.5.0 / versionCode 36)
- Enforced strict 4-capability allowlist and deny-by-default `PluginCapabilityBroker`.
- Added ZIP central-directory & filesystem symlink rejection, JSON duplicate-key scanner, and DAG depth limit enforcement.
- Added structured plugin-owned `PluginRecordItem` storage with deterministic idempotency and confirmed isolated deletion.
- Consolidated native plugin rendering into single host-owned slot `approved.plugin.detail`.
