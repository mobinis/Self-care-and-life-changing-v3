# Phase 0 Report — Authoritative Project State, GitHub Comparison & Gap Inventory

**Date:** 2026-12-09 21:45 PST  
**Phase / Chunk:** Phase 0, Chunk 0.1 (`COMPLETE` — Read-Only Inventory & Context Baseline)  
**Authoritative Repo:** `https://github.com/mobinis/Self-care-and-life-changing-v3.git`  
**Workspace:** `/app/applet` (no `.git` directory in container; no `native/local.properties`)  
**App Identity:** Cairn (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionName = "3.5.0"`, `versionCode = 36`, Room `v4`, Vault `STORAGE_VERSION = 25`)

---

## 1. Prompt Provenance & Context Metadata (Anti-Hallucination Anchor)

- **Prior Work Before Reset/Snapshot:**
  - `2026-12-08`–`2026-12-09 06:50 PST` (GitHub commits `af851b6` -> `b7896ec` -> `f800987` -> `f0245e0` -> `973c142`): Completed Ink & Ember UI parity across Areas 1–3 (`Today`, `Systems`, `Time Blocking`, `Insights`, `Settings`), Web zero-floor analytics fix (`src/utils/analytics.ts`, `VisualAnalyticsView.tsx`), and native plugin concurrency/contract fixes (`PluginPlatformContractTest` & `PluginHostRobolectricTest` were reported `247/247 PASS` on that container, but that container's installed JDK/SDK/APK did not persist across container reset).
- **Current Authoritative User Directive (`2026-12-09 21:44 PST`):**
  - Transform the existing Cairn / BloomQuest application into a real, safe, offline, native Android plugin platform with a complete visual builder, preserving all existing app features and protected subsystems.
  - Work strictly in **Phases 0–9** divided into small, verifiable chunks:
    - **Phase 0:** Inspect & establish real state, GitHub vs workspace comparison, complete gap list, and prompt/context preservation (**this report**).
    - **Phase 1:** Create **one shared plugin contract** across Native Android, Web preview, visual builder, simulator, importer, exporter, validator, sample plugins, tests, and docs (starting from the restrictive safe Native contract: `plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`, slot `approved.plugin.detail`, rejecting unapproved `host.*` capabilities).
    - **Phase 2:** Harden & verify the offline declarative Native plugin runtime (zero executable code, bounded execution, cancellation, idempotency, isolated storage, lifecycle, rollback, orphan handling, process-death recovery).
    - **Phase 3:** Accessible, beginner-friendly plain-English guided Visual Builder (templates, live preview, hiding raw technical JSON/capabilities behind Advanced).
    - **Phase 4:** Real visible Drag-and-Drop + full Outline/Form non-drag parity + Undo/Redo/Autosave/Version history.
    - **Phase 5:** Complete multi-screen nested hubs (routes, collections, links, search, timers, workflows, migrations, exports, test runner).
    - **Phase 6:** Safe Host Contributions (`HOME_CARD`, `QUICK_ACTION`, `GROWTH_HUB`, `SYSTEMS_SPECIALIST_HUB`, `INSIGHTS_TOOL`, `TIME_BLOCK_COMPANION`, etc.) ONLY after Phases 1–5 are verified.
    - **Phase 7:** Declarative Appearance & Media Extensions (theme/font/animation/audio packs, safe native ringtone API, watch/dial catalog).
    - **Phase 8:** Full 1:1 Web Preview & Native behavioral parity verification.
    - **Phase 9:** Full end-to-end verification, APK assembly, signing/badging verification, device/TalkBack/accessibility evidence.

---

## 2. GitHub (`main`) vs `/app/applet` Exact Comparison (`CONFIRMED`)

Checked against fresh clone of `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`HEAD = 973c142`, which is 4 commits ahead of `f0245e0`):

| Path / Subsystem | GitHub `973c142` | Local `/app/applet` | Authoritative Decision |
|---|---|---|---|
| `src/` (Web PWA & Preview) | Present | **Byte-identical (`0` diffs)** | Equal |
| `samples/` (Sample plugins & bundles) | Present | **Byte-identical (`0` diffs)** | Equal |
| `tests/` (Node test suite & fixtures) | Present | **Byte-identical (`0` diffs)** | Equal |
| `native/.../ui/components/PluginDeclarativeRenderer.kt` | **Deleted** in `973c142` (canonical definition lives in `PluginsScreens.kt`) | **Still present (`19,635` B)** | **FIX IN CHUNK 1.1:** Delete duplicate `ui/components/PluginDeclarativeRenderer.kt` (it collides with `PluginsScreens.kt` and fails `:app:compileDebugKotlin`). |
| `native/.../res/drawable/ic_launcher_background.xml` | Present (`330` B) | Absent locally (`res/values/ic_launcher_background.xml` already defines `#F6F5F2`) | Inspect in Chunk 1.1; keep consistent with `ic_launcher.xml` (`@color/ic_launcher_background`). |
| `daily-calm-checkin-1.0.0/` | Has `docs/{CAPABILITIES,CHANGELOG,DATA_MODEL}.md`, `migrations/` | Missing those 4 files; has `manifest.json`, `checksums.sha256`, `graph/`, `tests/`, `assets/` | Reconcile in Phase 1 under unified contract. |
| Root legacy/bloat (`AI_WORKFLOW.md`, `BETA_*.md`, `build_apk_tmp/`, `dev-dist/`, `extracted_prompt/`, old root ZIPs) | Present on GitHub | Cleaned/archived to `docs/archive/` in `/app/applet` | **KEEP `/app/applet` CLEANUP** — do not restore deleted legacy staging clutter. |
| Container Toolchain (`OpenJDK 17`, `Android SDK 36`, local `app-debug.apk`) | N/A | **Absent (`TOOLCHAIN_MISSING`, `NO_LOCAL_APK`)** | **BLOCKED** for native verification until JDK 17 + Android SDK are re-provisioned. |

**Authoritative Base:** Keep `/app/applet` (which already contains all Phases 1–5 Ink & Ember UI parity work from `973c142` plus clean `docs/archive/`), removing the stale duplicate `ui/components/PluginDeclarativeRenderer.kt` in Chunk 1.1.

---

## 3. Complete Component & Contract Inventory (Honest Status)

### A. Real Working & Verified Code (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native)
- **Web App (`src/`):** Verified right now (`2026-12-09 21:44 PST`):
  - `npm run verify:alarm-lock` -> **PASS (`7/7` protected files intact)**
  - `npx tsc --noEmit` -> **PASS (`0` errors)**
  - `npm test` -> **PASS (`354/354` across `47` suites)**
- **Protected Native Boundaries (Untouched & Preserved):**
  - `native/.../alarms/*` (`12` files: `AlarmManager`, Direct Boot, `AlarmReceiver`, `BootReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `AlarmChannelManager`, `AlarmWatchdogWorker`, `DeviceSelfTestRunner`, `NativeAlarmScheduler`, etc.)
  - `native/.../data/*` (Room `AppDatabase` v4 + `schemas/2.json, 3.json, 4.json`, `SanctuaryRepository`, `SettingsDataStore`, `AndroidKeystoreJournalCipher`)
  - `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `com.selfcarehero.nativeapp`, `versionCode 36`, `3.5.0`), `native/debug-only.keystore`, `src/types/index.ts`.
- **Native Declarative Plugin Platform & Visual Builder (`native/.../plugins/`, `COMPLETE_ON_DISK` / `UNVERIFIED` in current container):**
  - `PluginSchemaAndProfile.kt` (`179 KB`), `PluginArchiveAndS2Validator.kt` (`63 KB`), `PluginLifecycleAndRuntime.kt` (`73 KB`), `PluginTier2DomainEngine.kt` (`72 KB`), `PluginVisualBuilderContracts.kt` (`75 KB`), `PluginDraftImporter.kt` (`21 KB`), `PluginExportContext.kt` (`61 KB`).
  - Wired into `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `MainActivity.kt`, and `PluginPlatformContractTest.kt` + `PluginHostRobolectricTest.kt`.

### B. Broken / Contradictory Cross-Platform Contract (`PARTIAL` — Primary Phase 1 Target)
There are currently **THREE incompatible plugin contracts** across the repo:
1. **Canonical Native Contract (`PluginSchemaAndProfile.kt` + `HOST_COMPATIBILITY_PROFILE.json` + Tier-2 samples `journal-hub`, `psycho-cybernetics`, `second-brain` + `native/.../assets/sample_plugins/daily-calm-checkin.bloomplugin`):**
   - `pluginId` (Daily Calm): `org.cairn.daily-calm-checkin`
   - `targetSlots`: `["approved.plugin.detail"]` ONLY
   - `requestedCapabilities`: `["plugin.metadata", "plugin.storage", "plugin.themeTokens", "plugin.localComputation"]` (explicitly denies all `host.*` capabilities)
   - `nodeTypes` (`13`): `card`, `form`, `record_list`, `state_write`, `delete_record`, `variable_set`, `confirmation`, `container`, `navigate_route`, `search_bar`, `timer_countdown`, `distill_note`, `wikilink_index`
   - `valueTypes` (`7`): `text`, `enum`, `boolean`, `number`, `duration_minutes`, `utc_timestamp`, `record_list`
   - `storage`: structured `PluginRecordItem[]` via `recordCollection` + `routes` / `collections` / `minTouchTargetDp >= 48`.
2. **Incompatible Legacy Web Contract (`src/plugins/*.ts`, `src/components/plugins/*.tsx`, `samples/plugins/daily-calm-checkin/*`, `public/assets/sample_plugins/daily-calm-checkin.bloomplugin`, `tests/fixtures/plugin-contract-v1.json`, `tests/pluginPlatformParity.test.ts`):**
   - `pluginId`: `org.cairn.sample.daily_calm_checkin`
   - `targetSlots`: `["today_quick_action", "plugin_detail"]`
   - `requestedCapabilities`: `["plugin.state.read_write", "host.read.today_summary", "host.write.practice_checkin", "host.navigate.approved_slot"]` (**all rejected by Native**)
   - `nodeTypes` (`8`): includes `list`, `host_action`, `navigate` (**rejected by Native**); rejects Tier-2/native types `record_list`, `container`, `navigate_route`, `search_bar`, `timer_countdown`, `distill_note`, `wikilink_index`, `delete_record`
   - `valueTypes` (`4`): rejects `enum`, `utc_timestamp`, `record_list`
   - `storage`: flat `string[]` `lists` via `listVariable` instead of `recordCollection` + `PluginRecordItem[]`.
   - **Real Impact:** Web currently rejects `journal-hub.bloomplugin`, `psycho-cybernetics.bloomplugin`, `second-brain.bloomplugin`, and Native `daily-calm-checkin.bloomplugin` (`eb17c602...`), while Native rejects Web `daily-calm-checkin.bloomplugin` (`b83b11b4...`).
3. **Incompatible Standalone Package (`daily-calm-checkin-1.0.0/` & `daily-calm-checkin-1.0.0.bloomplugin`):**
   - Uses `formatVersion`, object `author`, `slots`, `capabilities`, `integrity.checksumsFile: "checksums.sha256"`, `graph/` files (needs dual-normalizer parity or canonical alignment so both formats don't drift).

### C. Container & Verification Gaps (`BLOCKED` / `NOT_RUN` / `UNVERIFIED`)
- **Native Build & APK (`BLOCKED` until toolchain installed):** OpenJDK 17 and Android SDK (`platforms;android-36`, `build-tools;36.0.0`) are absent in this fresh container, and `native/app/build/outputs/apk/debug/app-debug.apk` does not exist yet on disk (`NO_LOCAL_APK`).
- **Stale Duplicate File (`FAIL` until Chunk 1.1):** `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` collides with `PluginsScreens.kt`.
- **Missing Web Parity Coverage (`NOT_RUN`):** `tests/pluginPlatformParity.test.ts` currently asserts the old Web-only format and does not validate `org.cairn.daily-calm-checkin`, `journal-hub.bloomplugin`, `psycho-cybernetics.bloomplugin`, or `second-brain.bloomplugin`.
- **Hardware / Accessibility Evidence (`NOT_RUN` / `UNVERIFIED`):** Emulator/physical device tests, TalkBack traversal, 2.0x font scale, hardware dark-theme, reduced-motion, offline/reboot phone checklist (`GD1-GD20`, `C1-C18`).

---

## 4. Phase 0 Exit Verdict & Next Chunk
- **Phase 0 Status:** `COMPLETE` (read-only audit, GitHub comparison, Web baseline `354/354` verified, context preserved).
- **Exact Next Chunk:** **Phase 1, Chunk 1.1** — Reconcile local workspace drift (`PluginDeclarativeRenderer.kt`) and establish the unified Shared Plugin Contract v1 in `src/plugins/pluginSchema.ts` & `src/plugins/pluginValidator.ts` (matching Native's `HOST_COMPATIBILITY_PROFILE.json` restrictive safe capabilities, `approved.plugin.detail` slot, 13 node types, 7 value types, quotas, and security rules).
