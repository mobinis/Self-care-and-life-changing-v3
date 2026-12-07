# BloomPlugin Platform Progress & Continuity Ledger

**Authority:** `public/assets/aistudio/BloomPlugin_Master_Plan_cb097bbe.md` (supersedes all earlier BloomPlugin prompts and handoffs).
**Workspace path:** `/app/applet`
**App identity:** Cairn (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `v3.5.0`, `versionCode = 36`, Room `v4`, Vault `STORAGE_VERSION = 25`).

```text
Current phase and step: Phase 3b (Import AI Draft — S9.6 & S9.8 tests) — COMPLETE ON DISK (written & statically verified; native Gradle compile/unit-test/lint/APK/device checks remain NOT_RUN / BLOCKED because JDK 17 & Android SDK 36 are absent in container)
Done and proven (command and result):
  - Phase 1 read-only audit completed cleanly.
  - Phase 2a–2f (S1–S5, S10, S12, S14 Tier-1 core engine, archive/S2/v1 dual validator, isolated storage, orphan/re-link/staged-import, slot state machine, lifecycle/smoke-test/rollback/quarantine, S10 runner, tests #01–#46) completed on disk.
  - Phase 3a (`PluginExportContext.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `PluginSchemaAndProfile.kt`, synced `docs/plugin-context/*`, tests #47–#50) completed on disk.
  - Phase 3b (`PluginDraftImporter.kt`, `PluginArchiveAndS2Validator.kt`, `PluginSchemaAndProfile.kt`, `PluginExportContext.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, synced `docs/plugin-context/*`, tests #51–#55) completed on disk.
  - `npm run verify:alarm-lock` -> PASS (7/7 protected web/bridge files match baseline SHA-256).
  - `sha256sum` across all 21 protected native files -> PASS (21/21 byte-identical to Phase 1 baseline).
  - Kotlin brace/paren/bracket & unused import static check -> PASS across `PluginDraftImporter.kt`, `PluginExportContext.kt`, `PluginLifecycleAndRuntime.kt`, `PluginSchemaAndProfile.kt`, `PluginArchiveAndS2Validator.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `PluginPlatformContractTest.kt` (0 unclosed delimiters).
  - `docs/plugin-context/*` -> PASS (15/15 files valid JSON/Markdown, byte-for-byte synced to `HostCompatibilityProfile` & `PluginContextPackGenerator`).
Written but untested at JVM/Android runtime (`NOT_RUN` / `UNVERIFIED` here):
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginDraftImporter.kt` (new: `AiDraftFileEntry`, `AiDraftEnvelope`, `AiDraftValidationPreview`, `PluginDraftImporter` accepting `.bloomdraft.json` file or pasted text, enforcing strict JSON + duplicate-key check + text-files-only `.json/.md/.txt/.svg`, discarding AI-supplied checksums, running full S2/v1 validation BEFORE computing SHA-256 checksums, stamping forced `local_unsigned` provenance/signature labels, warning on older/missing `contextVersion`, formatting `Copy errors`, and providing capability/data summary).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginArchiveAndS2Validator.kt` (`S2PluginPackageNormalizer.validateAndNormalize(..., skipIntegrityCheck)` added so pre-checksum draft validation checks full S2 graph rules while strict ZIP/folder imports keep integrity checks mandatory).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt` (`PluginPackageValidator.validateEntries(..., skipIntegrityCheck)`, `HostCompatibilityProfile.verificationState` -> `PHASE_3B_IMPORT_AI_DRAFT_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER`, updated `unsupportedFeatures`, and `PluginContextPackGenerator.generateFilesMap()`).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginExportContext.kt` (`Import AI Draft` updated to `AVAILABLE (ON DISK — GRADLE/DEVICE VERIFICATION PENDING)` in Section 4 & Section 17 with `.bloomdraft.json` schema, 6 draft error codes in Section 12, and Phase 3b Changelog).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt` (`pendingAiDraftPreview`, `importAiDraftFromUri`, `validateAiDraftText`, `stageValidatedAiDraft`, `dismissAiDraftPreview`).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt` (`Import AI Draft` button + `ImportAiDraftDialog` with `.bloomdraft.json` file picker, paste field, `OLDER_CONTEXT_VERSION` banner, `Copy errors` clipboard action, `LOCAL & UNSIGNED` pre-stage capability/data card, and Stage handoff).
  - `native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt` (updated `#46` + new S9.6/S9.8 contract tests `#51`–`#55`).
  - `docs/plugin-context/{CONTEXT_MANIFEST.json,HOST_COMPATIBILITY_PROFILE.json,KNOWN_LIMITATIONS.md,CHANGELOG.md}` (synced 1:1 with `PluginContextPackGenerator`).
Blocked (`BLOCKED` — missing container toolchain):
  - Container has NO `.git`, NO `java`/`javac`/`keytool`, NO Android SDK (`/opt/android-sdk` absent), NO `adb`/`apksigner`, NO compiled APKs, and NO `.local-signing/` release keystore.
  - `./gradlew :app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, live device checks, and the **S9.8 Fresh-AI external test** remain `NOT_RUN` / `UNVERIFIED` here.
Owner decisions (NEEDS_DECISION / Doubts & Open Questions):
  - [D-001 BUILD ROUTE] Run native tests (#01–#55) & APK build via `.github/workflows/native.yml` (CI) OR install OpenJDK 17 + Android SDK 36 locally via `scripts/build_native_signed_apk.sh`?
  - [D-003 MISSING S13 PDF] Zero `.pdf` files exist on disk (`NO_PDF_FOUND`). Attach the 9-screen PDF if full parity diffing beyond Master Plan S13 summary is needed.
  - [D-004 PHASE 4 QUOTA & AI] Phase 4 needs owner decision on storage quota above 64 KB for Tier-2 multi-screen plugins, and `plugin.localAiAssist` remains `UNAVAILABLE_NEEDS_DECISION`.
  - [D-005 PHASE 5 FOURTH TAB & LAYOUT] Confirm canonical 4th bottom-nav tab (`Growth` vs `Systems`), Home section hierarchy, and Insights radar axes (4 vs 5).
  - [D-006 PHASE 6 MEDIA/WATCH] Confirm whether OS ringtone assignment and a specific wearable/watch target are wanted later.
Next action:
  - Proceed to **Phase 3c (`Visual Builder v1 Upgrades` — live pre-export compatibility/accessibility checklist, full outline parity, `.bloomdraft` load-into-builder flow)** OR run **Phase 2–3b Gradle test + debug APK verification** `[D-001]`.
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

### Remaining Detailed Phases
- **Phase 3 (Remaining: 3c & Exit Verification — Make Plugins):**
  - **Phase 3c (`Visual Builder v1 Upgrades` — S8 / S9):** Add live pre-export compatibility & accessibility checklist panel inside `PluginVisualEditorScreen`, ensure full non-drag outline parity, direct `.bloomdraft.json` load-into-builder flow, and update Export Context.
  - **Phase 3 Exit Verification:** All S9.8 automated tests + Fresh-AI test (tested with two AIs on a small plugin + unsupported request) + live device check `[D-001]`.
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
