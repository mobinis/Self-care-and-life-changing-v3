# Cairn / BloomQuest — Complete Prompt & Action History Record

**Last Updated:** 2026-12-11  
**Authoritative Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main` @ `973c142`, ahead of `f0245e0`)  
**Workspace:** `/app/applet` (`NO_GIT` in container, `native/local.properties` absent)  
**Protected App Identity:**
- **Web App (`metadata.json` — preserved untouched):** `"name": "BloomQuest"`, `"description": "Offline mindful companion for habit mastery, deep focus, skill progression, and personal growth."`, `"requestFramePermissions": []`, `"majorCapabilities": []`
- **Official Native Android (`native/`):** Application ID `io.github.mobinis.cairn`, Namespace `com.selfcarehero.nativeapp`, Version `3.5.0` (`versionCode = 36`), `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Room `version = 4` (`schemas/{2,3,4}.json`), Vault `STORAGE_VERSION = 25`, Plugin Sandbox `cairn_plugins_v1` / `cairn_plugins_v1::`
- **Legacy Frozen Roots (`DO NOT USE FOR RELEASE`):** `app/`, `android/`, `build_apk_tmp/` (removed)

---

## 1. Metadata & Protected Subsystem Integrity Verification

All non-negotiable project identifiers, manifests, schemas, security rules, and lockfiles remain verified intact and unmodified:

| Protected Boundary | Exact Anchor / Path | Status |
|---|---|---|
| `metadata.json` | `"name": "BloomQuest"`, `"description": "Offline mindful companion..."`, `[]`, `[]` | `INTACT` |
| Official Native Gradle Config | `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`, `native/app/src/main/AndroidManifest.xml` | `INTACT` |
| Signing Identity & Keystore | `native/debug-only.keystore`, `.gitignore` (`.local-signing/`, `*.keystore`, `.env*`) | `INTACT` |
| Native Alarms & Direct Boot (`12` files) | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`NativeAlarmScheduler`, `AlarmReceiver`, `BootReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `AlarmChannelManager`, `AlarmWatchdogWorker`, `DeviceSelfTestRunner`, `DirectBootAlarmCodec`, etc.) | `INTACT` |
| Native Room v4 & Vault Storage | `native/app/src/main/java/com/selfcarehero/nativeapp/data/*` & `native/app/schemas/{2,3,4}.json` | `INTACT` |
| Web Protected Alarm Lock (`7` files) | Verified via `npm run verify:alarm-lock` (`7 / 7 PASS`) | `INTACT` |
| Web Canonical Types & Persistence | `src/types/index.ts`, `src/services/storagePersistence.ts` (`STORAGE_VERSION = 25`) | `INTACT` |

---

## 2. Chronological User Prompts & Scope Directives

This log records every user instruction driving the current project state, UI overhaul, and plugin-platform roadmap so cross-session continuity never loses intent or context:

1. **Repo Cleanup & Control Gates (`2026-11-29` – `OPEN-001`..`OPEN-005`):**
   - Inventory and clean repository bloat, consolidate canonical `npm` (`package-lock.json`, removing `bun.lock`), stage `.local-signing/` safely outside Git, preserve `app/` skeleton & frozen `android/` without breaking `verify:alarm-lock`, and write `docs/CURRENT_*.md` + root `AI_*` continuity files.
2. **Feature Parities (`2026-11-30` – `2026-12-03`, Batches 1–8 & Time Blocking Slices 1–2):**
   - Implement phone-first Web + Native parity across **Time Blocking** (`Now | Plan | Review`, Hybrid Visual Direction, `DEC-020` Past-Time Logging in `v25`), **Today & Navigation** (6-slot Today hierarchy, bottom bar, quick capture), **Feynman Recall** (`FeynmanEngine`, 18 prompt modes, calibration), **Mind Map** (orbital interactive canvas), **Life Systems** (3-step wizard, Cue -> Routine -> Reward), **Whole-App Polish** (`48.dp` targets, TalkBack semantics, Ink & Ember tokens), and **Batch 8 Decision Gates** (`OPEN-008`).
3. **Full Native UI Preview Alignment + Visual Screenshots (`2026-12-08` – `2026-12-09`, Prompt #1–#3):**
   - User attached Chrome Preview screenshots (`public/assets/aistudio/Screenshot_20261209-061124_Chrome_*.png` through `061705`) showing Insights matrices/heatmaps, Adaptive Reminders quiet-hour dropdowns & channels, Body Map muscle heatmap, Life Systems cards, Today card ordering, and Settings.
   - User instructed:
     - Delete the old Native UI look/theme/layout and match Preview 1:1 **without making a hollow shell** — keep it a full real native Android app.
     - Keep all 6 Insights analytics tabs and match visual analytics charts without overlapping, contradicting, or mismatching.
     - Keep Alarms / Themes / Backups restyled inside Reminders & Settings.
     - Delete the old `"Growth Lab · Equilibrium"` header + permanent 12-chip wall and replace 1:1 with Preview's **Life Systems** layout (`Specialist Hubs (11)` collapsed toggle + System cards with Smallest Useful Action + `Do minimum` / `Open`).
     - Match Today screen's exact card order (`Cairn header -> Greeting/Streak -> Focus Stone -> Today's Primary Life System -> Immediate Context + Recall/Next Cue -> 2x3 Quick Access -> Plugins & Builder -> More for today`).
     - Keep all font choices and add multi-font customization in Settings.
     - Clean up overlapping `plugins/*.kt` files, fix broken plugin contract tests, and keep Plugins/Visual Builder working natively alongside the UI overhaul.
     - **Hard Toolchain Constraint:** **"don't install sdk and jdk now do it when i say"**.
4. **Redo/Polish Areas 1–3 & Continuation Requests (`Prompt #3`–`#6`):**
   - Properly complete Today/Chrome, Systems/Time Blocking, and Insights/Settings Areas 1–3 (`AppShellChrome.kt`, `TodayScreen.kt`, `GlobalModals.kt`, `LifeSystemsSection.kt`, `GrowthHubBodyAndMindMap.kt`, `TimeBlocking*.kt`, `RemindersScreen.kt`, `InsightsScreen.kt`, `AnalyticsAndReviewEngine.kt`, `SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`), save continuation state, and reconcile `/app/applet` with upstream `main` (`f0245e0` -> `973c142`) without discarding valid local work.
5. **Master Plugin Platform & Visual Builder Phases 0–9 Directive (`2026-12-09`, Prompt #7):**
   - Transform Cairn / BloomQuest into a **real, safe, offline, native Android plugin platform with a complete Visual Builder** in small, strictly ordered **Phases 0–9**, keeping existing features and protected subsystems intact, never rebuilding from scratch, and always reporting honest status labels (`COMPLETE`, `COMPLETE_ON_DISK`, `PARTIAL`, `BLOCKED`, `UNVERIFIED`, `NOT_RUN`, `UNKNOWN`, `NEEDS_DECISION`, `DEFERRED`, `FAIL`):
     - **Phase 0:** Authoritative repo/workspace/contract audit (`COMPLETE`).
     - **Phase 1:** Shared plugin contract 1:1 across Native, Web, Builder, Importer, Exporter, Samples, Fixtures, Tests (`COMPLETE` Web / `COMPLETE_ON_DISK` Native).
     - **Phase 2:** Offline declarative Native runtime hardening (`COMPLETE_ON_DISK` / Native JVM `NOT_RUN`).
     - **Phase 3:** Accessible beginner-friendly guided Visual Builder (`COMPLETE` Web / `COMPLETE_ON_DISK` Native).
     - **Phase 4:** Complete Drag-and-Drop + Accessible Outline Non-Drag Parity + Undo/Redo/Autosave & Version History.
     - **Phase 5:** Multi-screen nested hubs (routes, collections, links, search, timers, workflows, migrations, exports, test runner).
     - **Phase 6:** Safe Host Contributions (`HOME_CARD`, `QUICK_ACTION`, `SYSTEMS_SPECIALIST_HUB`, etc.) after Phases 1–5 are verified.
     - **Phase 7:** Declarative Appearance & Media Extensions (theme/font/animation/audio packs, ringtone picker, watch/dial catalog).
     - **Phase 8:** Full Web Preview & Native behavioral parity verification.
     - **Phase 9:** Full end-to-end native compilation, APK signing/badging, accessibility & device verification.
6. **Check Remaining Phases (`Prompt #8`):**
   - User asked for all remaining phases (`Phases 2–9` listed clearly with honest blockers).
7. **Execute Phase 2 & Phase 3 Together Without Skipping (`Prompt #9`):**
   - Completed Phase 2 native hardening & contract test alignment (`#35` fixed + `#77–#79` added) and Phase 3 3-step guided builder (`1. Pick Template & Name`, `2. Design & Preview`, `3. Check & Install`) across Web and Native without installing JDK/SDK.
8. **Complete Historical Documentation, Preserve Metadata & Complete Phase 4 (`2026-12-10`, Prompt #10):**
   - Document everything completed across all prompts and phases without omitting details, verify `metadata.json` & protected schemas/manifests stay intact, and implement **Phase 4** completely across Web and Native with full Web + browser verification (while keeping JDK/Android SDK uninstalled until requested).
9. **Phases 5–7 Redo & Phase 5 Audit / Bounded Repair Continuation (`2026-12-10` – `2026-12-11`, Prompt #11 — Current Turn):**
   - Execute Phases 5–7 across Web and Native disk, then run a strict audit-and-repair workflow with a recoverable checkpoint (`/tmp/cairn-checkpoints/cairn-baseline-2026-12-11.tar.gz`), repair Phase 5 & Progressive Disclosure parity gaps, expand behavioral tests, verify live Chromium flows, and reconcile status reports honestly (including exact `22/23 FAIL` on `expensive-device-reality-audit.test.ts` and `BLOCKED` Native toolchain).

---

## 3. Complete Chronological Action Ledger

### A. Pre-Plugin Overhaul & UI Parity (`2026-11-29` – `2026-12-09`)
- **Whole-Repo Cleanup & Documentation Source of Truth (`AI_CHANGE_LEDGER.md` Parts 1–3):** Archived 56 legacy docs/checksums/screenshots into `docs/archive/`, removed `build_apk_tmp/` & `dev-dist/` & `bun.lock` (`OPEN-004`), created `package-lock.json`, reconciled `public/downloads/mirrors.json` (`OPEN-005`), and authored `docs/CURRENT_*.md` + root `AI_*` files.
- **Batches 1–8 Feature & Native Integration (`AI_CHANGE_LEDGER.md` Parts 4–29):** Implemented Time Blocking `Now | Plan | Review` + `DEC-020` Past-Time Logging, Today 6-tile Quick Access & Focus Stone, Feynman Recall 18-mode calibration, Mind Map orbital canvas, Life Systems Cue -> Routine -> Reward 3-step wizard, and Whole-App accessibility/Ink & Ember polish.
- **Areas 1–3 Full Native Ink & Ember Parity (`AI_CHANGE_LEDGER.md` Parts 30–34, commit `973c142`):**
  - *Plugin Overlap & Compiler Cleanup:* Consolidated overlapping validators in `PluginSchemaAndProfile.kt` & `PluginArchiveAndS2Validator.kt`, fixed `SanctuaryJson` calls in `TimeBlockTimerAndWaveParityTest.kt`, fixed 16 plugin tests (`73/73`).
  - *Area 1 (`AppShellChrome.kt`, `GlobalModals.kt`, `TodayScreen.kt`, `TodayModals.kt`):* Restyled active ember bar & center `+` FAB, Universal Quick Add presets & validation, exact Preview Today card hierarchy (`Cairn -> Greeting/Streak -> Focus Stone -> Primary System -> Immediate Context + Stacked Recall/Next Cue -> 2x3 Quick Access -> Plugins & Builder -> More for today` with Wisdom Archive).
  - *Area 2 (`LifeSystemsSection.kt`, `GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `TimeBlocking*.kt`, `RemindersScreen.kt`):* Collapsed `Specialist Hubs (11)` under Life Systems, built interactive anterior/posterior Calisthenics Muscle Heatmap Canvas (`Front | Back | Both`), added `Split` block, `Buffer Cushion` summary, `Copy -> Tomorrow/+2d`, `"24H TIME GRID (SECONDARY)"`, and `QuietHourDropdownField` 30m selectors.
  - *Area 3 (`AnalyticsAndReviewEngine.kt`, `InsightsScreen.kt`, `SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`):* Fixed empty-state 80% radial bug (`-> 0%`), added `70% benchmark` dashed rings & vertex labels on 4-axis/5-axis radars, domain icons & `Max:` badges on 28-day matrices, 9-card Deep Analytics (98-day unified heatmap, comparative 7d/30d, Planned vs Actual, Category/Energy donuts, Habit/Mood trend, Velocity projections), MVD selectable `48.dp` rows, friction notes, placeholder counter, multi-font selector, and 12-lesson `Life Systems Field Guide`.

### B. Phase 0 — Authoritative Audit (`2026-12-09`, `COMPLETE`, `docs/PHASE_0_REPORT.md`)
- Audited GitHub `main` (`973c142`, ahead of `f0245e0`) against `/app/applet`.
- Identified 3 conflicting plugin schema dialects (Native canonical `org.cairn.daily-calm-checkin`, old Web `org.cairn.sample.daily_calm_checkin` + disallowed `host.*`, and S2 `daily-calm-checkin-1.0.0`), plus stale duplicate `native/.../ui/components/PluginDeclarativeRenderer.kt`.
- Verified Web baseline: `verify:alarm-lock` `7/7`, `tsc --noEmit` `0` errors, `npm test` `354/354`.

### C. Phase 1 — Shared Plugin Contract & Sample Alignment (`2026-12-09`, `COMPLETE` Web / `BLOCKED` Native Build, `docs/PHASE_1_REPORT.md`)
- Deleted duplicate `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt`.
- Aligned `src/plugins/{pluginSchema,pluginValidator,pluginZip,pluginStorage,pluginTier2Engine,pluginHostBridge,pluginInterpreter,pluginEditorEngine}.ts`, `src/components/plugins/{PluginDeclarativeRenderer,PluginsWorkspaceView}.tsx`, and `src/screens/TodayScreen.tsx` 1:1 with `docs/plugin-context/HOST_COMPATIBILITY_PROFILE.json` (`pluginApiVersion = 1`, `>=1.0.0 <2.0.0`, slot `approved.plugin.detail`, 4 safe `plugin.*` capabilities, 26 denied `host.*` capabilities, 13 node types, 7 value types, dual S2/Native v1 validation, `cairn_plugins_v1::` isolated storage, `pb-28` nav clearance).
- Synced `daily-calm-checkin.bloomplugin` (`sha256: eb17c602...`) and all 4 `.bloomplugin` ZIPs identically across `native/`, `public/`, and `samples/`; rewrote `tests/fixtures/plugin-contract-v1.json` (`contractVersion: 2`) and `tests/pluginPlatformParity.test.ts` (`8/8 PASS`); Web tests reached `355/355`.

### D. Phase 2 — Native Runtime Hardening & Test Repair (`2026-12-10`, `COMPLETE_ON_DISK`, `docs/PHASE_2_REPORT.md`)
- **`PluginSchemaAndProfile.kt`:** Added `storeLock` synchronization and crash-safe `.tmp` + `renameTo` atomic writes to `IsolatedPluginStore`; scoped `WIKILINK_INDEX` duplicate target detection strictly to active (`!it.isArchived`) normalized target keys.
- **`SanctuaryViewModel.kt`:** Audited and serialized all plugin/builder coroutines (`fun refreshPlugins()` through EOF) on `pluginIoDispatcher` (`Dispatchers.IO.limitedParallelism(1)`) and kept `savedStateHandle["selectedPluginId"]` synchronized.
- **`PluginPlatformContractTest.kt`:** Repaired drifted Test `#35` (canonical `samples/plugins/daily-calm-checkin` passes + synthetic pre-Phase-1 legacy manifest with underscore ID / `host.*` / legacy slot rejects) and added hardening Tests `#77`, `#78`, and `#79`.

### E. Phase 3 — Guided 3-Step Visual Builder (`2026-12-10`, `COMPLETE` Web / `COMPLETE_ON_DISK` Native, `docs/PHASE_3_REPORT.md`)
- **`pluginEditorEngine.ts` & `PluginVisualBuilderContracts.kt`:** Auto-synced starter `PluginFieldDef` and `note` (`text`, `maxLength: 280`) variable on `form` / `state_write` block insert so newly added blocks validate cleanly; implemented shared `BuilderIssueExplanation`, `describeTemplateGoal`, `describeBlockInPlainEnglish`, `describePermissionInPlainEnglish`, and `explainIssueInPlainEnglish`; preserved `UNAVAILABLE IN PREVIEW` and `PluginExportContext.kt` `NOT SUPPORTED` guards.
- **`PluginsWorkspaceView.tsx` & `PluginsScreens.kt`:** Rebuilt `PluginVisualEditorScreen` into the 3-step guided builder (`1. Pick Template & Name`, `2. Design & Preview`, `3. Check & Install`) with interactive Live Preview (`renderPluginDocument`/`executePluginNodeAction`), plain-English card/permission/fix explanations, `Install & Open Add-On`, and default-collapsed `Show Advanced Controls` (`false`).
- **`tests/pluginPhase2Phase3.test.ts`:** Added `5` tests (total Web `360/360 PASS`), plus Playwright E2E `1440x900` & `390x844` verification (`0` console errors/warnings).

### F. Phase 4 — Drag-and-Drop + Accessible Outline Parity + Autosave & Version History (`2026-12-10`, `COMPLETE` Web / `COMPLETE_ON_DISK` Native, `docs/PHASE_4_REPORT.md`)
- **Web (`src/plugins/` + `src/components/plugins/`):**
  - Schema & Engine: Added `BuilderDropPlacement`, `BuilderOutlineOp`, `BuilderComponentDef`, `DeleteImpactReport`, `DraftHistoryCheckpoint`. Implemented relative palette insertion (`insertNodeFromPaletteRelative`), strict placement guardrails (`validateDropPlacement` rejecting non-container nesting, self-drops, ancestor-inside-descendant cycles across all placements, touch targets < 48dp, quota ceilings), relative move (`moveNodeRelative`, sibling `moveNodeByStep`), outline operations (`canPerformOutlineOp`, `indentNode`, `outdentNode`, `wrapInContainer`, `extractComponent`, `duplicateNodeWithUniqueIds`), safe child-promoting deletion (`analyzeDeleteImpact`, `deleteNodeSafely`), and live diff computation (`summarizeDraftDiff`).
  - Storage & Workspace UI: Implemented crash recovery snapshots under `cairn_plugins_v1::recovery::active` and 15-entry FIFO version history with repeat deduplication under `cairn_plugins_v1::history::<draftId>`; promoted `Drag & Drop` / `Outline List` mode switch, placement target chips, and Outline Actions Toolbar (`Nest Inside`, `Move Out`, `Wrap in Group`, `Add Child`, `Extract Preset`) into Step 2; added recovery banner (`Autosave recovered (HH:MM)`), 800ms debounced autosave (`Autosaved · HH:MM`), HTML5 drag indicators, depth indentation (`L1 ·`, `L2 ·`, `Inside <Container>`), `Add Child inside Container` modal, `Confirm Delete` dialog, and `Version History` modal with live diffs and Undo-preserving restore.
  - Test Suite (`tests/pluginPhase4.test.ts`): Added 4-part suite covering hierarchical placement, drop guardrails, cycle rejection, outline operations, subtree duplication, safe delete child promotion, recovery session isolation, 15-entry FIFO history capping, diff summaries, and static Kotlin hygiene / contract tests #80–#82 (`364/364 PASS`).
- **Native Android (`native/`):**
  - Contracts & Storage: Added `DraftHistoryCheckpoint`, `PluginVisualBuilderEngine.summarizeDraftDiff`, all-placement cycle rejection in `validateDropPlacement`, atomic `saveDraftCheckpoint` (15-entry FIFO cap + deduplication under `storeLock` in `history/` directory), `clearRecoveryEditorSession`, `listDraftCheckpoints`, and `deleteDraftCheckpoints`.
  - UI & ViewModel: Added `draftHistory`, `lastAutosaveEpochMs`, `pendingRecoveryPrompt`, debounced 800ms autosave, startup recovery prompt detection, `refreshDraftHistoryForCurrentDraft`, `saveManualDraftCheckpoint`, `restoreDraftCheckpoint`, `dismissRecoveryPrompt`, `revertToLastSavedDraft`, recovery banner, `History (${draftHistory.size})` button, `VersionHistoryDialog`, outline toolbar (`Nest Inside Container`, `Move Out to Parent Level`, `Wrap in Container`, `Add Child`), drag gestures, depth indicators, and `Confirm Delete: <Title>` impact dialog.
  - Tests: Added Contract Tests `#80`, `#81`, `#82` in `PluginPlatformContractTest.kt`.

### G. Phases 5–7 & `2026-12-11` Phase 5 Audit / Bounded Repairs (`docs/PHASE_5_REPORT.md`, `PHASE_6_REPORT.md`, `PHASE_7_REPORT.md`)
- **Phases 5–7 (`COMPLETE` Web / `COMPLETE_ON_DISK` Native):** Multi-screen route manager & Tier-2 visual authoring controls (`navigate_route`, `timer_countdown`, `search_bar`, `distill_note`, `wikilink_index`), redacted read-only host projections (`{{host.*}}`), 8 error-isolated host slots, federated offline search, confirmed 3/60s host command broker, WCAG AA theme pack auditor, font/motion/non-alarm audio packs, and watch dial catalog.
- **2026-12-11 Phase 5 Audit & Bounded Repairs (`AI_CHANGE_LEDGER.md` Part 42):**
  - Preserved runtime `distill_output`/`distill_notice`/timer/search keys in `renderPluginDocument` (`pluginInterpreter.ts`) & `PluginInterpreter.render` (`PluginSchemaAndProfile.kt`) and wired `distillOutput` rendering fallback in `PluginDeclarativeRenderer.tsx`.
  - Added `soundManager.playPluginTimerCue` (`soundHaptics.ts`) + Native `previewAudioToneSafe` (`SanctuaryViewModel.kt`) for `'none' | 'calm_bell' | 'soft_chime' | 'gentle_gong'`, fixed honest `'none'` UI default & `showAdvanced` gating for `Accessibility Label` (`PluginBuilderView.tsx`), refactored `timer_countdown` completion effect & `search_bar` debounce/reset sync (`PluginDeclarativeRenderer.tsx` & `PluginsScreens.kt`), removed duplicate `NAVIGATE_ROUTE` click call, and expanded `tests/pluginPhase5.test.ts` (`4/4`) + Native `#85`.
  - Documented exact retained files (`app/src/main/assets/web/{bloomquest-release.zip, downloads}` and unused `ui/components/PluginDeclarativeRenderer.kt`) without silent deletion.
- **2026-12-11 Phase 8 Full Parity, Accessibility, Recovery & Fresh-AI Context Export (`AI_CHANGE_LEDGER.md` Part 43, `docs/PHASE_8_REPORT.md`):**
  - Built 19-section Fresh-AI export spec engine (`generatePluginExportContext`, `ExportContextModal.tsx`, redaction self-test banner, 0 private state keys, Studio & Builder entry points).
  - Ensured Tier-4 appearance CSS variable dominance on both `documentElement.style` and `body.style` with persistent `reducedMotionEnabled`; wired `AppContext.tsx` theme bootloader to preserve theme pack, font scale (`0.9x..2.0x`), and reduced motion across dark mode toggles and reloads; added Light vs Dark palette authoring tabs in `PluginBuilderAppearanceTab.tsx`.
  - Scoped `HostCommandBroker` proposals strictly by slot/plugin ID; wired Native `ThemePresets.kt`, `Theme.kt`, `Type.kt` (`0.85f..2.0f` scale, `mapTier4FontPackToPresetId`, zero raw `Color.White`), `MainActivity.kt`, and `PluginPlatformContractTest.kt` (Test `#90`).
  - Added `tests/pluginPhase8Parity.test.ts` (`5/5 PASS`) bringing total tests to `379/379 PASS` across 51 suites. Verified E2E in Playwright browser on desktop and mobile (`390x844`, `overflowPx === 0`).

---

## 4. Current Honest Verification Matrix (`2026-12-11`)

| Check | Scope | Current Status |
|---|---|---|
| `npm run verify:alarm-lock` | 7 protected Web alarm files | `PASS` (7/7 files verified untouched) |
| `npx tsc --noEmit` | Full Web TypeScript typecheck | `PASS` (0 errors) |
| `npm test` (`tests/*.test.ts`) | All 51 Web unit test suites (Phases 1–8, Time Blocking, Alarms, Systems) | `PASS` (379/379 tests passing across 51 suites) |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Claim vs Reality + Asset Bundle Hygiene (`4` suites) | **`FAIL` (`22/23`)** — Subtest `2.3` (`app/src/main/assets/web` ZIP bloat: `bloomquest-release.zip` 5.8M + `downloads/` 12M still on disk) |
| `compile_applet` & `lint_applet` | Vite build & ESLint/tsc validation | `PASS` (Clean compilation & zero lint errors) |
| `playwright-cli` (`1440x900` & `390x844`) | Live headless Chromium Desktop & Mobile UX | `PASS` (19-section export spec preview & redaction banner, Theme Pack CSS variable dominance on `documentElement` + `body`, contrast auto-rollback & AA restore, `2.00x` text scaling, reduced-motion lock, post-reload theme/font/motion persistence in Dark Mode, mobile `390x844` responsive layout with `overflowPx === 0`, `0` console errors/warnings) |
| Native `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`#1–#90`), `:app:assembleDebug` | Native Kotlin compilation, JUnit/Robolectric & APK | `BLOCKED` / `NOT_RUN` (JDK 17 & Android SDK deferred until explicitly authorized) |

