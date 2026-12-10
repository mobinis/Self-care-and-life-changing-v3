# BloomPlugin Platform Progress & Continuity Ledger

**Authority:** `public/assets/aistudio/BloomPlugin_Master_Plan_cb097bbe.md` (supersedes all earlier BloomPlugin prompts and handoffs).
**Workspace path:** `/app/applet`
**App identity:** Cairn (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `v3.5.0`, `versionCode = 36`, Room `v4`, Vault `STORAGE_VERSION = 25`).

```text
Current phase and step: Transformation Track Phase 5 (Multi-Screen Route Manager & Tier-2 Visual Authoring UI) — COMPLETE ON WEB / COMPLETE ON DISK ON NATIVE (`367/367` Web tests across `50` suites, Playwright Chromium `1440x900` & `390x844` PASS, Contract Tests `#83–#85` written; native Gradle compile/unit-test/lint/APK/device checks remain NOT_RUN / BLOCKED because JDK 17 & Android SDK 36 are absent in container)
Done and proven (command and result):
  - Transformation Phase 5 Web + Native-on-disk (2026-12-10): Multi-Screen Route Manager, route-scoped block filtering & insertion, and inline Tier-2 visual authoring UI (`navigate_route`, `timer_countdown` with `autoPause`/`soundHook`, `search_bar` debounce, `distill_note` non-AI rule banner, `wikilink_index` toggles), plus `tests/pluginPhase5.test.ts` (`3/3`) and Contract Tests `#83–#85` (`docs/PHASE_5_REPORT.md`).
  - Phase 1 read-only audit completed cleanly.
  - Phase 2a–2f (S1–S5, S10, S12, S14 Tier-1 core engine, archive/S2/v1 dual validator, isolated storage, orphan/re-link/staged-import, slot state machine, lifecycle/smoke-test/rollback/quarantine, S10 runner, tests #01–#46) completed on disk.
  - Phase 3a (`PluginExportContext.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `PluginSchemaAndProfile.kt`, synced `docs/plugin-context/*`, tests #47–#50) completed on disk.
  - Phase 3b (`PluginDraftImporter.kt`, `PluginArchiveAndS2Validator.kt`, `PluginSchemaAndProfile.kt`, `PluginExportContext.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, synced `docs/plugin-context/*`, tests #51–#55) completed on disk.
  - Phase 3c (`PluginVisualBuilderContracts.kt`, `PluginSchemaAndProfile.kt`, `PluginExportContext.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, synced `docs/plugin-context/*` + updated `DAILY_CALM_CHECKIN_PACKAGE` & `daily-calm-checkin.bloomplugin`, expanded 34-surface `docs/UI_PARITY_LEDGER.md`, tests #46/#56–#64) completed on disk.
  - Phase 4a–4d (`PluginTier2DomainEngine.kt`, `PluginSchemaAndProfile.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, deterministic ZIPs for `psycho-cybernetics`, `second-brain`, `journal-hub`, 15-file context pack regenerated, contract tests #65–#76 & Robolectric test #77) completed on disk.
  - `npm run verify:alarm-lock` -> PASS (7/7 protected web/bridge files match baseline SHA-256).
  - `sha256sum` across all 21 protected native files -> PASS (21/21 byte-identical to Phase 1 baseline).
  - Python check of all 3 .bloomplugin ZIP packages -> PASS (all 8 checksum entries match in each package; deterministic timestamp 1980-01-01).
  - Static alarm-safety grep across all plugin source -> PASS (0 AlarmManager/DirectBoot/BroadcastReceiver/Ringtone imports).
Written but untested at JVM/Android runtime (`NOT_RUN` / `UNVERIFIED` here):
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginTier2DomainEngine.kt` (new: `PluginTier2SearchEngine`, `PluginWikiLinkEngine`, `DeterministicRuleDistiller` with 9 non-AI steps, and `Tier2ReferencePluginFactory`).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt` (Tier-2 quota caps: 2MB state, 5,000 records, 64 files; 5 new node types: `NAVIGATE_ROUTE`, `SEARCH_BAR`, `TIMER_COUNTDOWN`, `DISTILL_NOTE`, `WIKILINK_INDEX`; visual builder palette & starter templates; context pack generator).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt` (`navigatePluginRoute`, `navigatePluginBack`, `createNoteFromDanglingWikiLink`, `togglePluginRecordFlag`, `runRuleBasedDistillation`, Tier 2 builder metadata and draft import caps).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt` (Tier-2 multi-screen sub-routing, back navigation bar, in-memory timer UI with pause/start, keyword + PARA + tag search, wiki backlink index with dangling note creation, 9-step rule distiller with non-AI notice, builder Tier 1 vs Tier 2 draft selector).
  - `native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt` (tests #65–#76) and `PluginHostRobolectricTest.kt` (test #77).
Blocked (`BLOCKED` — missing container toolchain):
  - Container has NO `.git`, NO `java`/`javac`/`keytool`, NO Android SDK (`/opt/android-sdk` absent), NO `adb`/`apksigner`, NO compiled APKs, and NO `.local-signing/` release keystore.
  - `./gradlew :app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, live device/TalkBack checks, and external AI validation remain `NOT_RUN` / `UNVERIFIED` here.
Owner decisions (NEEDS_DECISION / Doubts & Open Questions):
  - [D-001 BUILD ROUTE] Run native tests (#01–#77) & APK build via `.github/workflows/native.yml` (CI) OR provision OpenJDK 17 + Android SDK 36 locally via `scripts/build_native_signed_apk.sh`.
  - [D-003 MISSING S13 PDF] Zero `.pdf` files exist on disk (`NO_PDF_FOUND`), and `BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md` / `FULL_VISUAL_BUILDER_ARCHITECTURAL_BLUEPRINT.md` are absent (`MISSING`). Attach if needed for Phase 5c parity.
  - [D-004 PHASE 4 QUOTA & AI] Confirmed 2 MiB / 5,000 records quota for Tier 2 in isolated storage; `plugin.localAiAssist` set to `UNAVAILABLE_NEEDS_DECISION`.
  - [D-005 PHASE 5 FOURTH TAB & LAYOUT] Confirm canonical 4th bottom-nav tab (`Growth` vs `Systems`), Home section hierarchy, Time Blocking layout, and Insights radar axes (4 vs 5).
  - [D-006 PHASE 6 MEDIA/WATCH] Confirm whether OS ringtone assignment and a specific wearable/watch target are wanted later.
Next action:
  - Run web build & lint check, alarm-lock security verify, and prepare for Phase 5 (Host Extension Surfaces & S13 UI Parity).
```

---

## 1. Problems, Blockers & Conflicts Encountered (Resume Audit Trail)

1. **Missing Container Toolchain (`BLOCKED`):**
   - `java`, `javac`, `keytool`, `adb`, `apksigner`, `gradle`, `zipalign` are all missing in `/app/applet`.
   - **Impact:** `:app:testDebugUnitTest` (tests `#01`–`#50`), `PluginHostRobolectricTest`, `:app:lintDebug`, and `:app:assembleDebug` are `NOT_RUN` / `BLOCKED`.
2. **S9.8 External Fresh-AI Test (`UNVERIFIED`):**
   - Master Plan S9.8 requires handing the exported `cairn-ai-context_v3.5.0_*.md` to two separate fresh AIs (small plugin + unsupported feature request) and confirming behavior. Cannot execute external live AI sessions from inside offline build container.
3. **Rule 1.2 Continuity Note:**
   - Phase 3a explicitly reports `Tier 2` (Phase 4), `Tier 3` (Phase 5), `Tier 4/5` (Phase 6), and `Import AI Draft` (Phase 3b) as `NOT SUPPORTED` in its Availability Table so no fresh AI can mistakenly assume unbuilt host APIs exist.
4. **S9.2 Save Cancellation & Privacy Safety:**
   - `ExportContextDialog` triggers `ActivityResultContracts.CreateDocument("text/markdown")` and ignores `uri == null` cancellation without reporting success; `SanctuaryViewModel.saveExportContextToUri` reports success only after flushing non-empty UTF-8 bytes.
   - Redaction guard scans against `/data/user/`, `/data/data/com.selfcarehero`, `cairn_plugins_v1/state/`, private key headers, active `pinHash`, and plugin record summaries before exposing preview.

---

## 2. Protected-Boundary Baseline SHA-256 Digests

Verified on disk after Phase 3a edits (2026-12-07). Zero protected files touched:

### Web / Alarm Lock (`npm run verify:alarm-lock` -> 7/7 PASS)
- Verified via `node scripts/verify-alarm-lock.mjs` (`exit 0`).

### Protected Native Files (21/21 Byte-Identical to Baseline)
```text
61302e5e1c1ec37fa7ff18db82dcd38e1f0ac3b3aa7311b316e78d755133f885  native/app/build.gradle.kts
8aa21333b34c6813422bd5157b997ad00a906ffc55caa686de27b3390e12d31f  native/app/src/main/AndroidManifest.xml
c06a2d51a8f0c523d109ac612f1b62eac5ddf7ad7de8509c60e0961b1bccca61  native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt
02b35d9fe3af5a5af0198dd11f646a70a7781d341331c2c87f7b49fb517bfb26  native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryDao.kt
e08cd4be29f73b25d2878f2d77ba5f5f50b0cdd9ae47cffec86dd1db9be237ac  native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt
46904e1578c0deeb331a68c295b07a234b37571c59cbad3e702cb28f608da52e  native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt
f9a70949ada1b834fbab6b956e6cd66a927d00caf843935c0a693f51296aa0b7  native/app/src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt
5a9d370d30ad0a90945ea6de9c0b6f8718f3bd2afd145079cdb80592f29f2389  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmChannelManager.kt
76ac6503eacd2da3ff5bf604c3a10b0082104b11e1198e5ff82b763a3276d81a  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmReceiver.kt
e8e79977a06345d0bd6e294a9813228f1b4b71dc49b7521599fd13e940e316a3  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmRingingService.kt
96db47aab23a66a5f841cbebd8c968d37c8a27aab9afe0aa169fa6cc99062cf2  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmScheduleGateway.kt
444ac1fade5af6a55a396d8555b7d1934e18566671538255594a8d3bdbb62f79  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmWatchdogWorker.kt
5f45ac593d7ca98cbb845342d7fe71a75e62d57638cfbfb267713bac6e93db62  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/BootReceiver.kt
d69e0758a7df7213bad5f69452bb23425cce62c9e6a8ed0c8cc4da0c8e7691c0  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceProtectedAlarmStore.kt
3672cd57d6ba03c727c7d0a866f1d303ec178ec1dba4c49d783b748da016c650  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt
443e1409afd2c7d2929d4270079c2b039e6ca9f3189551ed05f6bb50879e0a27  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/HardAlarmActivity.kt
79b3d14b3eb030c30642d59cef23cd9cf86d92a031ff0dbd6c9358eef56303f7  native/app/src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt
42cdc87ba58b24c88de8f6bbb2ee139250db21d68704c8d53d813761e8923f9e  native/app/src/main/java/com/selfcarehero/nativeapp/domain/DirectBootAlarmCodec.kt
9a2fdec1348a7998c1e3442c9614a2018bec7849ee5ffd879323ffd7d6bb7f2a  native/app/src/main/java/com/selfcarehero/nativeapp/domain/PinSecurityAndBackupEngine.kt
b19eeac0030aa66f0d7fda82071a3e5b826ddd871963d1b3ccbc2bcc7877d690  native/app/src/main/java/com/selfcarehero/nativeapp/importexport/BackupSafManager.kt
5fe0104fa6352f984b94e491288fca9dbc760f743e0db6525627bc3f0e1487e8  native/gradle/libs.versions.toml
```

---

## 3. Complete Step History & Remaining Roadmap Details

### Completed On Disk (Gradle/Device Execution Pending `[D-001]`)
- **Phase 1 — App Audit:** `COMPLETE`
- **Phase 2a — Contracts & Baselines:** `COMPLETE ON DISK` (`HostCompatibilityProfile`, `UI_PARITY_LEDGER`, 15-file context pack)
- **Phase 2b — Archive & S2/v1 Dual Validator:** `COMPLETE ON DISK` (`PluginArchiveValidator`, `S2PluginPackageNormalizer`, tests `#31`–`#35`)
- **Phase 2c — Isolated Storage, Orphan Alert & Re-link:** `COMPLETE ON DISK` (`PluginTextSanitizer`, `PluginDataTransferManager`, S4 orphan UI & tests `#36`–`#38`)
- **Phase 2d — Interpreter & S12 Slot State Machine:** `COMPLETE ON DISK` (`PluginSlotRenderer`, `PluginScreenStateMachine`, cooperative cancellation & tests `#39`–`#40`)
- **Phase 2e — Lifecycle Manager, Smoke Test & Rollback:** `COMPLETE ON DISK` (`PluginLifecycleManager`, downgrade `BLOCKED` retention, rollback snapshot, quarantine & tests `#41`–`#44`)
- **Phase 2f — S10 Offline Conformance Runner:** `COMPLETE ON DISK` (`PluginTestRunner` & tests `#45`–`#46`) — **Phase 2 APK/device gate stays `BLOCKED` on `[D-001]`**
- **Phase 3a — Export Context (S9.1–S9.5, S9.7, S9.8):** `COMPLETE ON DISK` (`PluginExportContextGenerator`, UI triggers + modal + `CreateDocument` save flow, tests `#47`–`#50`; **Fresh-AI live test & Gradle execution `NOT_RUN`**)
- **Phase 3b — Import AI Draft (S9.6 & S9.8):** `COMPLETE ON DISK` (`PluginDraftImporter`, `ImportAiDraftDialog`, `.bloomdraft.json` / pasted text validation, pre-checksum validation & forced `local_unsigned` stamping, tests `#51`–`#55`; **Fresh-AI live test & Gradle execution `NOT_RUN`**)
- **Phase 3c — Visual Builder v1 Upgrades (S8 / S9):** `COMPLETE ON DISK` (`PluginVisualBuilderContracts.kt`, `PluginNodeType.CONTAINER`, live 12-metric compatibility checker, Canvas + Accessible Outline parity, catalog Property Form inspector, `.bloomdraft.json` bidirectional load/export, `SavedStateHandle`/disk recovery preserving invalid drafts, 10-gate pre-export ZIP/stage pipeline, synchronized 15-file context pack + updated `daily-calm-checkin.bloomplugin`, 34-row `UI_PARITY_LEDGER.md`, tests `#46` & `#56`–`#64`; **Gradle compile/unit-test/lint/APK/device/TalkBack & Fresh-AI verification `NOT_RUN` / `BLOCKED` on `[D-001]`**)

### Remaining Detailed Phases
- **Phase 3 Exit Verification:** Run all S9.8 & Phase 3c Gradle unit/Robolectric tests (`#01`–`#64`), `:app:lintDebug`, `:app:assembleDebug`, Fresh-AI test (external AIs on Context + `.bloomdraft.json` + unsupported request) & live device/TalkBack check `[D-001]`.
- **Phase 4 (4a–4d — Multi-Screen Tier-2 Local Plugins):**
  - **Phase 4a (`Tier-2 Local-Domain Runtime Schema`):** Multi-screen internal navigation graph routes (`routes`, `route` arguments, back stack inside `approved.plugin.detail`), typed multi-collection storage, indexed local query/filter/search, drafts/tags, forward-safe schema migrations, per-tier quota decision `[D-004]`, and updated Export Context.
  - **Phase 4b (`Psycho-Cybernetics Reference Plugin` — S10 Reference 2):** Non-clinical Self-Image Belief Audit, fact vs opinion split, optional reframe, Theater of the Mind guided steps, bounded optional timer/countdown, relaxation cue, sensory rehearsal, plus full offline test fixtures.
  - **Phase 4c (`Second Brain / Knowledge Notes`):** Multi-screen notes, tags, local full-text search, wiki-style internal links & backlinks inside plugin storage.
  - **Phase 4d (`Dedicated Journal Hub`):** Multi-screen structured journal templates, date/tag index filters, drafts, private plugin-only JSON export/re-link.
- **Phase 5 (5a–5c — Host Extension Surfaces & S13 UI Parity):**
  - **Phase 5a (`Redacted Projections & Command Broker`):** Strictly read-only, non-sensitive summary projections (`TodaySummaryProjection`, `TimeBlockSummaryProjection`, etc.) + typed host command broker respecting explicit confirmation & rate limits (no raw Room/Vault/PIN/alarm mutation).
  - **Phase 5b (`Contribution Registry & Error-Isolated Slots`):** `HOME_CARD`, `QUICK_ACTION`, `SYSTEMS_SPECIALIST_HUB`, `GROWTH_HUB`, `INSIGHTS_TOOL`, `TIME_BLOCK_COMPANION`, `SETTINGS_SECTION`, `SEARCH_PROVIDER` with per-slot budget caps and isolated fallback cards on failure.
  - **Phase 5c (`Host Surface Parity` — S13):** Reconcile `[D-005]` (`Growth` vs `Systems` 4th tab, Home card hierarchy, Time Blocking circadian/mode strip, Quick Actions grid, Insights 4 vs 5 radar axes, and S13 PDF review `[D-003]`).
- **Phase 6 (6a–6f — Visual/Audio Packs, Dials & Final Release Hardening):**
  - **6a:** Theme packs & theme editor (semantic token overrides, WCAG contrast check, automatic dark/light rollback on unreadable pairs).
  - **6b:** Font packs & font editor (bundle validation, dynamic system scaling & fallback safety).
  - **6c:** Animation style packs & editor (bounded duration/easing presets enforcing `AccessibilityManager` reduced-motion overrides).
  - **6d:** Offline non-alarm Audio packs (bounded local playback broker) + optional OS ringtone selection `[D-006]` (separate native module requiring explicit user confirmation; alarm audio channels stay untouched/protected).
  - **6e:** Watch / Dial catalog chooser (`[D-006]`: preview-only watch faces/app-dial layout first; hardware sync gated on concrete wearable SDK choice).
  - **6f:** Complete all 10 S8 builder workspaces (`Overview`, `Screen Layout`, `Flow Logic`, `Data Schema`, `Appearance`, `Permissions`, `Tests & Simulator`, `Export Context`, `Package Review`, `Conflicts & Rollback`) + S14/S15 full host regression & release APK verification.
