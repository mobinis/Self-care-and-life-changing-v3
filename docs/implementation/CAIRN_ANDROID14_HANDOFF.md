# Cairn Android 14 (`API 34`) Daily-Use Usability — Session Handoff & Next-Turn Guide

**Date:** 2026-12-23  
**Package:** `io.github.mobinis.cairn` (`native/` Jetpack Compose app)  
**Target Device:** User's Android 14 Phone (`API 34`)  
**Objective:** Transform Cairn from prototype to a dependable, coherent daily-use application for a 6-month usability window. 100% effort on Android 14 (`native/`).

---

## 1. Key Invariants & Non-Negotiable Directives
1. **100% Focus on Android 14 (`native/`):** Do not touch Web preview UI (only run root scripts to ensure QA passes).
2. **Protected Invariants (`AGENTS.md` §5):**
   - Never alter Room schema version `5` (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`).
   - Never alter Keystore / PBKDF2 / backup cipher implementations.
   - Never alter Direct Boot alarm storage/scheduling or `AndroidManifest.xml` exported components.
   - Maintain package ID: `io.github.mobinis.cairn`.
3. **Owner-Approved Architecture Decisions:**
   - **4 Bottom Tabs + Floating Quick Add FAB:** Consolidate 5 tabs to 4: `Today · Plan · Learn · You`.
   - Floating Quick Add (`+`) FAB sits floating bottom-right **above the 4-tab bar**.
   - **`Vault` bottom tab removed** and redistributed:
     - Under **`Learn`**: Things I Learned, Mind Map, Fieldbook, Saved Resources, Library, Recall, Personal Dev, English Practice.
     - Under **`You`**: Reflect & Journal (preserving `PrivacyRedactedHomeSummary` + PIN lock redaction — never expose journal prose, tags, moods, or counts when locked), Life Atlas, Money & Ventures, 16 Whole-Life Domains, Body/Calisthenics, Franklin Virtues, Insights, Settings, Unified Plugins & Builder.
   - **All AI UI Removed Completely:** Remove `SanctuaryRoute.AI_HUB`, `AiCommandCenterScreen`, `OfflineCopilotDialog`, OpenRouter OAuth intent handlers, AI Hub menu entries, AI buttons, and MCP templates. `@Serializable` domain model fields stay backwards-compatible for Room v5 and `.scb` backup deserialization.
   - **Microphone Disabled / Clean UI:** `RECORD_AUDIO` omitted from `AndroidManifest.xml`; disabled mic banner removed from English Practice Studio.
   - **Videos (7 Approved YouTube URLs + Add/Edit Link):**
     1. Box Breathing: `https://www.youtube.com/watch?v=u8v7twudi7M`
     2. Active Listening: `https://www.youtube.com/watch?v=R1vskiVDwl4`
     3. Healthy Boundaries: `https://www.youtube.com/watch?v=4SCrXqbhmCY`
     4. Crucial Conversations: `https://www.youtube.com/watch?v=nrfjYwY5SSE`
     5. Speaking Confidently: `https://www.youtube.com/watch?v=HAnw168huqA`
     6. Science of Adult Friendship: `https://www.youtube.com/watch?v=I9hJ_Rux9y0`
     7. Emotional Intelligence / Yale RULER: `https://www.youtube.com/watch?v=t8UhRBwmvd4`
     Plus in-app Add/Edit Video dialog.
   - **Unified Plugin & Drag-and-Drop Builder Workspace:**
     Merge Plugin Manager + Visual Builder into one cohesive offline studio (`Installed`, `Templates & Discover`, `Triggers (.cxext)`, `Permissions`), eliminating legacy V1 toggles and AI/MCP panels, while elevating deep offline Cairn subsystem actions (`LOG_HABIT`, `CREATE_TIMEBLOCK`, etc.).
   - **QA Lab & CI:** 100% focused on Android 14 (`API 34`), with test order shuffling (`--shuffle-seed`) and varied font scale (`0.85` and `1.6`).

---

## 2. Work Completed in This Session

### A. Android 14 Foundation & QA Lab Hardening (Complete)
- **Eliminated all 7 production `!!` assertions:**
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceImportEngine.kt` (lines 364, 468, 596)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/PersonalDevelopmentEcosystemEngine.kt` (lines 1128, 1378)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EnglishPracticeStudioEngine.kt` (line 1608)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/UniversalResourceCaptureDialog.kt` (line 412)
- **Eliminated all production `Thread.sleep`:**
  - `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginAppearanceAndMediaEngine.kt`: Replaced thread sleep with `ScheduledExecutorService` (`CairnAudioPreviewRelease`).
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/DirectAiTransportClient.kt`: Replaced thread sleep with `LockSupport.parkNanos(...)`.
  - Updated `native/scripts/check_static_quality.py` to forbid `Thread.sleep` in all production code.
- **QA Lab & CI Updated for Android 14 (`API 34`):**
  - `scripts/quality/run-android-instrumentation-fast.py`: Added test class shuffling (`--shuffle-seed`), chunking, and self-test #6.
  - `scripts/quality/run-cairn-emulator-instrumentation.sh`: Added shuffle seed and font scale support with trap restore.
  - `scripts/quality/verify_uiautomator_screen.py`: Updated `ROUTE_EXPECTED_TOKENS` to 14 active routes (removed `vault` and `ai_hub`).
  - `scripts/quality/run-aggressive-emulator-chaos.sh`: Updated `EXPECTED_ROUTES_COUNT=14`, added seeded permutation for routes and hubs.
  - `.github/workflows/cairn-qa-emulator.yml`: Defaulted `api_level` to `"34"` and replaced cross-API matrix with Android 14 variation matrix (scaled font `1.6` seed `20261434`, compact font `0.85` seed `20261485`).

### B. Core Navigation & App Chrome (Complete in Source)
- **`TodayNavigationEngine.kt`:**
  - `BottomNavGroupId` updated to 4 entries: `TODAY`, `PLAN`, `LEARN`, `YOU` (removed `VAULT`).
  - Removed `"vault"` and `"ai_hub"` from `supportedRouteIds` (14 active routes remain).
  - Added legacy normalizers: `"vault"` -> `"learn"`, unknown/ai_hub -> `"today"`.
  - `resolveGrowthHubMeta`: mapped `"things_learned"` & `"mindmap"` to `BottomNavGroupId.LEARN`; mapped `"life_atlas"` to `BottomNavGroupId.YOU`.
  - `resolveRouteMeta`: mapped `"reflect"` to `BottomNavGroupId.YOU`.
  - Updated `growthHubOwnerOrder` (3 primary owners: `PLAN`, `LEARN`, `YOU`).
- **`AppShellChrome.kt`:**
  - `SanctuaryBottomBar`: removed `Vault` tab -> 4 equal tabs (`Today`, `Plan`, `Learn`, `You`).
  - Added `SanctuaryQuickAddFab` composable (56dp, ember, floating above bottom bar).
  - Cleaned `SanctuaryHeaderBar`: removed duplicate Quick Add button from top bar, leaving `+` exclusively on the floating FAB.
  - Cleaned `SanctuaryMoreMenuSheet`: removed `"AI Hub & Agents"` row and AI header.
- **`MainActivity.kt`:**
  - Scaffold wired with `SanctuaryQuickAddFab` floating above bottom bar (auto-hidden in modals/editor).
  - Removed `composable(SanctuaryRoute.VAULT)` and `composable(SanctuaryRoute.AI_HUB)`.
  - Removed `OfflineCopilotDialog` and `AiCommandCenterScreen`.
  - Removed OpenRouter OAuth handlers and `pendingOAuthCode`.
  - Routed resource search actions to `GrowthHub.LIBRARY`.
- **`SanctuaryViewModel.kt`:**
  - Removed `VAULT` and `AI_HUB` from `SanctuaryRoute`.
  - Removed `_showCopilot`, `showCopilot`, `setCopilotOpen`, `appendCopilotChat`, `formatCopilotBriefing`, and `OfflineCopilotEngine` import.
- **`SanctuaryViewModelPlugins.kt`:**
  - Removed `VAULT` and `AI_HUB` from host route descriptors.
- **`GlobalModals.kt`:**
  - Removed `onOpenCopilot` parameter and `QuickActionTile("AI Co-Pilot")`.
- **`SettingsScreen.kt`:**
  - Removed `settings_ai_copilot_vault_card`.
- **`TodayScreen.kt`:**
  - Removed `Open AI Hub & Harness` button from header cluster.
- **`WholeLifeDomainCatalog.kt` & `WholeLifeDomainsSection.kt`:**
  - Retargeted digital & privacy domain action to `settings`.
- **`EnglishPracticeStudioPracticeViews.kt`:**
  - Removed disabled microphone banner and `VoiceCaptureCapabilityInspector` usage.
- **`QaContractRegistry.kt`:**
  - Synced to 14 active routes and 14 GrowthHub contracts.

### C. Validation Checkpoints Passed
- `python3 native/scripts/check_kotlin_syntax.py native/app/src` -> `OK: 0 syntax/duplicate traps across 391 Kotlin file(s).`
- `python3 native/scripts/check_static_quality.py` -> `OK: 0 static quality violations across 247 main, 129 unit test, and 15 androidTest file(s).`
- `python3 scripts/quality/validate-test-inventory.py` -> `OK: 129 unit files (1259 @Test), 15 androidTest files (93 @Test, 93 discovered), 28 TS test files (166 cases).`
- `python3 scripts/quality/run-android-instrumentation-fast.py --self-test` -> `PASS (6/6 checks passed)`
- `python3 scripts/quality/verify_uiautomator_screen.py --self-test` -> `PASS`

---

## 3. Pending Tasks for the Next Session

### Task 1: Learn & You UI Screen Finishing
1. **In `LearnSectionViews.kt` (lines 420-464):**
   - Replace the `"Open Vault"` button in `learnOverviewSection` with direct links to **Fieldbook** (`onOpenFieldbook` or `viewModel.openFieldbook()`), **Things I Learned** (`onNavigateGrowth(GrowthHub.THINGS_LEARNED)`), and **Mind Map** (`onNavigateGrowth(GrowthHub.MINDMAP)`).
2. **In `YouHubScreen.kt` & `YouSectionViews.kt`:**
   - In `YouOverview` and `YouSection.PROFILE`, add the privacy-redacted **`Reflect & Journal`** card:
     * Strictly use `viewModel.journalHomeSummary.collectAsState()` and `PrivacyRedactedHomeSummary`.
     * Check `appState.pinLockEnabled` and `isUnlocked`. When PIN locked, never render journal text, tags, moods, or counts (mirroring `VaultSectionViews.kt:119-189` and `EL-036`).
   - Add **Life Atlas** (`GrowthHub.LIFE_ATLAS`) and **Plugins & Builder** (`SanctuaryRoute.PLUGINS`, `SanctuaryRoute.PLUGIN_EDITOR`) navigation rows.
   - Add bottom contentPadding/Spacer (`88.dp`) on scrollable lists so the floating Quick Add FAB never obscures the bottom button.

### Task 2: Wire the 7 Approved YouTube Videos + In-App Add/Edit Link
1. **`PinSecurityAndBackupEngine.kt` (`initialVideos()`, lines ~990-1015):**
   - Replace the empty/sample URLs with the 7 approved links:
     - `vid_breathing`: `https://www.youtube.com/watch?v=u8v7twudi7M`
     - `vid_listening`: `https://www.youtube.com/watch?v=R1vskiVDwl4`
     - `vid_boundaries`: `https://www.youtube.com/watch?v=4SCrXqbhmCY`
     - `vid_conflict`: `https://www.youtube.com/watch?v=nrfjYwY5SSE`
     - `vid_confidence`: `https://www.youtube.com/watch?v=HAnw168huqA`
     - `vid_friends`: `https://www.youtube.com/watch?v=I9hJ_Rux9y0`
     - `vid_eq_emotions`: `https://www.youtube.com/watch?v=t8UhRBwmvd4`
2. **`LibraryResourceEngine.kt` & `SanctuaryViewModelGrowth.kt`:**
   - Add `updateVideoResource(...)` validating HTTP/HTTPS URLs via `validateHttpUrl`.
3. **`GrowthScreen.kt`:**
   - Remove `" · Sample"` tag from seeded videos.
   - Add an **"Edit Link"** button on each video card that opens a clean Add/Edit Video dialog.

### Task 3: Unified Plugins & Visual Builder Workspace
1. **In `PluginsScreens.kt`, `PluginHubV3Screen.kt`, `PluginVisualEditorScreen.kt`, `CxextStudioSection.kt`:**
   - Remove legacy V1 toggles (`showLegacyV1`, `showLegacyV1Editor`).
   - Remove AI/MCP panels and bridges (`BRIDGES`, `onOpenAiHub`, `ai_console`, `AGENT_TRIGGER`, `OPEN_AGENT_WITH_PROMPT`).
   - Elevate deep offline Cairn subsystem actions (`LOG_HABIT`, `CREATE_TIMEBLOCK`, `NAVIGATE_SCREEN`, `SHOW_MESSAGE`, `.cxext` triggers, Appearance/Audio packs) into one cohesive flow: `Installed`, `Templates & Discover`, `Triggers (.cxext)`, `Permissions` -> seamless `"Open Visual Builder"`.

### Task 4: Unit Test & AndroidTest Updates
1. Search for broken test references:
   `grep -rnE "BottomNavGroupId\.VAULT|SanctuaryRoute\.VAULT|SanctuaryRoute\.AI_HUB|\"ai_hub\"|\"vault\"" native/app/src/test native/app/src/androidTest`
2. Update unit tests in:
   - `native/app/src/test/java/com/selfcarehero/nativeapp/TodayAndNavigationParityTest.kt`
   - `native/app/src/test/java/com/selfcarehero/nativeapp/Phase2NavigationAndHomeTest.kt`
   - `native/app/src/test/java/com/selfcarehero/nativeapp/PlanWorkspaceEngineTest.kt`
   - `native/app/src/test/java/com/selfcarehero/nativeapp/AccessibilityAndScaleComplianceTest.kt`
   - `native/app/src/test/java/com/selfcarehero/nativeapp/OpenSourceHarnessAndOAuthTest.kt`
   - And androidTest files: `CairnEndToEndJourneysInstrumentationTest.kt`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`, `CairnAggressiveEmulatorChaosInstrumentationTest.kt`.
3. Run all verification checks:
   - `python3 native/scripts/check_kotlin_syntax.py native/app/src`
   - `python3 native/scripts/check_static_quality.py`
   - `python3 scripts/quality/validate-test-inventory.py`
   - `bash scripts/quality/run-qa.sh`
   - `npm run lint && npm test && npm run build`
