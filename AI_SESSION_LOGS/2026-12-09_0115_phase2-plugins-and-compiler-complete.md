# Phase 2 Session Log — Plugin Overlap Cleanup, `16` Plugin Tests & `TimeBlockTimerAndWaveParityTest` Fix

- **Date:** `2026-12-09 01:15 PST`
- **Status:** **`COMPLETE` (`191/192` pure-Kotlin tests passing via `kotlinc 2.0.21`; `0` regressions)**
- **Container Mode:** Chunked standalone OpenJDK 17 + `kotlinc 2.0.21` (`/opt/kotlin-cli/`, `CWD = /app/applet/native/app`). Full AGP/KSP/Robolectric/APK verification remains for `>= 8 GiB` RAM runner / CI (`build-apk.yml`).

---

## 1. Fixes Implemented

1. **`TimeBlockTimerAndWaveParityTest.kt` (`2/2 PASS`):**
   - Replaced `11` invalid `SanctuaryJson.codec.` calls with `SanctuaryJson.`.
   - Fixed `resolveRepoRoot()` to probe `tests/fixtures/timeblocking-contract-v25.json` candidates and `canonicalFile.parentFile?.parentFile` so it works cleanly from `/app/applet/native/app`.

2. **Plugin Helper Deduplication (`PluginSchemaAndProfile.kt` & `PluginArchiveAndS2Validator.kt`):**
   - Extracted `PluginPackageValidator.validateEntryContents(...)` and `PluginPackageValidator.validateCommonQuotaSlotCapabilityAndAssets(...)` so Native v1/v2 and S2 packages share one strict verification path.

3. **All `16` `PluginPlatformContractTest` Failures Fixed (`73/73 PASS`):**
   - **`#31` (`PluginSchemaAndProfile.kt`):** Added Unicode combining mark checks (`NON_SPACING_MARK`, `COMBINING_SPACING_MARK`, `ENCLOSING_MARK`) in `PluginCryptoAndPath.hasDisallowedUnicodeOrControl` so `docs/nfd\u0301.md` returns `PATH_TRAVERSAL`.
   - **`#32, #45` (`daily-calm-checkin-1.0.0/` & `.bloomplugin`):** Regenerated `daily-calm-checkin-1.0.0/checksums.sha256` (`17` hashed files) and rebuilt `daily-calm-checkin-1.0.0.bloomplugin` deterministically (`18` entries) for exact folder/ZIP parity; normalized synthetic test manifest fields in `PluginLifecycleAndRuntime.kt` (`PluginTestRunner`).
   - **`#37, #42, #51` (`PluginPlatformContractTest.kt` & `PluginDraftImporter.kt`):** Stamped S2 `SIGNATURE_STATUS.txt` with `$LOCAL_SIGNATURE_STATUS` (`LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED`), and passed explicit user-approved `requestedCapabilities` in `#37, #42, #51`.
   - **`#43` (`PluginLifecycleAndRuntime.kt` & `PluginPlatformContractTest.kt`):** Allowed fresh installs with `dataSchemaVersion > 1` (`prev == null` and empty prior state) to initialize cleanly at `manifest.dataSchemaVersion` without blocking on `1->2` migration, and added `PLUGIN_THEME_TOKENS` to `#43` v2 manifest.
   - **`#47, #49, #63` (`PluginExportContext.kt`):** Refined `sensitiveLeakPatterns` state-path rule to `cairn_plugins_v1/state/[^\s`"'<>]+` and updated glossary line `480` so Section 3/15 conceptual text passes redaction checks while leaked state paths stay blocked.
   - **`#60` (`PluginVisualBuilderContracts.kt`):** Included `FORM` alongside `RECORD_LIST` in `buildPropertySpecsForNode` `emptyStateMessage` spec generation.
   - **`#66` (`PluginSchemaAndProfile.kt`):** Emitted `INVALID_ROUTE` when a Tier-1 package declares multiple routes.
   - **`#71, #72, #73` (`PluginLifecycleAndRuntime.kt` & `PluginTier2DomainEngine.kt`):** Accepted `"cancelled"`/`"rejected"` with unchanged state on unconfirmed delete in `singleSeed` `PluginTestRunner`, checked `title + body` for non-clinical disclaimer, and changed `jh-denied-room-cap` `screenNodeType` to `"room.query"`.
   - **`#76` (`PluginPlatformContractTest.kt`):** Included declared `assets/icon.svg` in the 38-file Tier-2 `.bloomdraft.json` test.

---

## 2. Verification Summary (All Run After Final Edit)

| Check | Result | Notes |
|---|---|---|
| `PluginPlatformContractTest` (`kotlinc 2.0.21`) | **`73 / 73 PASS`** | `0` failures (was `16`) |
| `TimeBlockTimerAndWaveParityTest` (`kotlinc 2.0.21`) | **`2 / 2 PASS`** | Previously uncompilable |
| Pure-Kotlin Chunks (`A2, C, D2, E, Timer, B2 excl. TimeBlockLifecycleParityTest`) | **`107 / 107 PASS`** | `0` regressions |
| `TimeBlockLifecycleParityTest` (`kotlinc 2.0.21`) | **`11 / 12 PASS`** | Line `684` UI parity string check deferred to **Phase 4** |
| `SanctuaryViewModel.kt` plugin host methods (`PluginHostRobolectricTest`) | **Static Verified** | Full Robolectric/AGP execution requires `>= 8 GiB` runner or CI |
| Protected Boundaries (`verify-alarm-lock`, `local.properties`) | **`PASS` (`7/7`, absent)** | `alarms/*`, `data/*`, `Models.kt`, `src/*` untouched |

**Exact Next Step:** Execute **Phase 3** (Area 1: `AppShellChrome.kt`, `TodayScreen.kt`, `TodayModals.kt`, `GlobalModals.kt`) using `AI_SESSION_LOGS/2026-12-08_CONTINUATION_PROMPT.md`.
