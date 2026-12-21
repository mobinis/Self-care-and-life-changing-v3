# Cairn — Existing Product Audit (Web & Native Android)

**Document Status:** Read-only teardown deliverable (Part B)  
**Scope:** Independent inventories of **Web (`src/`)** and **Native Android (`native/`)**, verified directly against repository source files.  
**Verification Limitation:** This container has **Node 22 / `npm` / `tsc` / `python3`**, and does **NOT** have **JDK 17, Android SDK, `adb`, or an emulator**. Therefore Native runtime compilation, instrumentation execution, visual rendering, and alarm delivery on hardware are honestly marked `UNVERIFIABLE` / `PARTIALLY VERIFIED` where applicable.

### Status Enum
`VERIFIED` | `PARTIALLY VERIFIED` | `BROKEN` | `INCONSISTENT` | `MISSING` | `UNVERIFIABLE` | `OBSOLETE` | `DUPLICATED`

---

## 1. Repository Footprint Snapshot

**`OBSERVED FACT`:**

| Surface | Files | Total LOC | Dominant Files |
|---|---:|---:|---|
| **Web (`src/`)** | 34 TS/TSX files | **25,418 LOC** | `GrowthView.tsx` (2,895), `AppStore.tsx` (2,855), `agentHarnessEngine.ts` (1,629), `InsightsReflectSettings.tsx` (1,510), `AiHubView.tsx` (1,428), `seedState.ts` (1,408) |
| **Native Android (`native/app/src/main/java/`)** | **182 `.kt` files** | **176,629 LOC** | `GrowthScreen.kt` (5,584), `SanctuaryViewModel.kt` (4,680; 13,834 across 12 VM files), `PluginSchemaAndProfile.kt` (4,267), `TodayScreen.kt` (3,881), `BecomingStudioSection.kt` (3,413), `MindMapSection.kt` (3,289), `PluginVisualEditorScreen.kt` (3,237), `FieldbookSection.kt` (2,967) |
| **Native Package Breakdown** | `ui/screens` (39 / 69,285 LOC) · `domain` (63 / 44,934 LOC) · `plugins` (13 / 17,260 LOC) · `ui/components` (20 / 16,144 LOC) · `ui` root/VMs (12 / 13,834 LOC) · `alarms` (12 / 6,591 LOC) · `domain/harness` (8 / 3,024 LOC) · `data` (7 / 1,880 LOC) · `ui/theme` (4 / 1,529 LOC) · root (2 / 1,383 LOC) · `importexport` (1 / 664 LOC) · `widget` (1 / 101 LOC) | **176,629 LOC** | `plugins/` alone is **68% the size of the entire Web app** |
| **Root Non-Source Artifacts** | `BloomQuest-Restored-Checkpoint-Android.zip` (24 MB), `bloomquest-release.zip` (24 MB), `checkpoints/`, `app/applet/docs/quality`, `AI_SESSION_LOGS/`, `walkthrough.md` | ~48 MB binary zips | `OBSOLETE` clutter in repository root |

---

## 2. Navigation & Shell Audit (CRITICAL Inconsistencies)

| Aspect | Web (`src/App.tsx`) | Native Android (`AppShellChrome.kt`, `TodayNavigationEngine.kt`, `MainActivity.kt`) | Status |
|---|---|---|---|
| Desktop / Top Nav | 5 links: `Today`, `Time Block`, `Growth`, `Insights`, `Reflect` | N/A (single mobile-first header + max-width `900.dp`) | `VERIFIED` |
| Mobile Bottom Nav | `Home`, `Schedule`, **`+`**, `Growth`, `Insights` (**Journal/Reflect is completely omitted!**) | `Home`, `Plan`, **`+`**, `Grow`, **`Reflect`** | `INCONSISTENT` |
| **4th Tab Destination Bug** | `Insights` routes to `insights` | Bottom tab labeled **`"Reflect"`** (`AppShellChrome.kt:931-938`) has `selected = activeNavGroup == BottomNavGroupId.INSIGHTS` and calls **`onSelectRoute(SanctuaryRoute.INSIGHTS)`** — **NOT** `SanctuaryRoute.REFLECT`! `BottomNavGroupId` (`TodayNavigationEngine.kt:9-14`) has **no `REFLECT` group at all**. | **`BROKEN`** |
| Top Header Utility Buttons | Search (`⌘K`), Ripple Feed (`sm+`), MVD Shield, Light/Dark, Quick Add (`md+`), More (`⋯`) | MVD Shield, Bell (active count badge), Light/Dark, More (`⋯`) — **NO Search / Command Palette button** | `INCONSISTENT` |
| More Menu Items | **12 flat items** (`Settings`, `Alarms`, `Real-Life Playbook`, `Life Toolkit`, `Reward Store`, `Ecosystem Ripple Feed`, `Low-Energy / MVD`, `Breath Pacer`, `AI Hub & Harness V3`, `Quick Offline Lookup`, `Plugins & Add-ons`, `Export & Backups`) | Modal bottom sheet (`SanctuaryMoreMenuSheet`) with **4 quick tiles** (`Low-Energy Mode`, `Breath Pacer`, `Pocket Wins`, `Thought Reframe`) + **3 groups** (`Life Toolkit`, `Evening Closure`, `Living Life Web`, `AI Hub & Agents`, `Settings`, `Export & Backups`, conditional `Lock App Now`) — **NO Plugins link, NO Reward Store link, NO Ripple Feed link directly in More sheet** | `INCONSISTENT` |
| Visual Palette Default | `src/index.css`: old **Ink & Ember** (`#f6f5f2`, `#ffffff`, `#111111`, `#e4572e`, `#0c0c0c` near-black dark mode) | `Color.kt`: migrated **Warm Organic Editorial** (`#F7F4EC`, `#EEE9DD`, `#302F29`, `#A5583E`, `#1D1B18` warm charcoal dark) | `INCONSISTENT` |

---

## 3. Complete Web Inventory (`src/`)

**Persistence:** Browser `localStorage` only (`cairn_unified_state_v27` legacy key migrated in `AppStore.tsx:301-302`; per-component keys in `RealLifeToolkit.tsx:49`, `TimeBlockingView.tsx:95,127`, `AiHubView.tsx:181`). Zero backend, zero accounts, zero encryption at rest, zero cross-device sync, zero real alarms.

| Route / Modal | Source File (LOC) | Sub-tabs / Major Controls | Persistence / Services | Status | Notes |
|---|---|---|---|---|---|
| `today` | `src/views/TodayView.tsx` (1,339) | Daily overview, habits/nodes, MVD toggle, toolkit/breath/reward launchers | `AppStore.tsx` | `PARTIALLY VERIFIED` | Builds & unit-tested engines; no real visual usability validation with learners |
| `timeblocking` | `src/views/TimeBlockingView.tsx` (590) + `components/almanac/*` | 7 modes: `today`, `week`, `month`, `inbox`, `review`, `now`, `plan`; `sky_stream`/`solar_dial`/`week` canvases; Web Audio chime (`almanacAudio.ts`) | `AppStore` + `localStorage` | `PARTIALLY VERIFIED` | Over-featured for a beginner learner; competes with learning focus |
| `growth` | `src/views/GrowthView.tsx` (2,895) + `MindMapWorkspace.tsx` (1,282) + `FeynmanStudio.tsx` (391) | **13 hubs:** `systems`, `domains`, `things_learned`, `roadmap`, `mindmap`, `body`, `studio`, `lab`, `recall`, `library`, `exploration`, `compounding`, `virtues` *(missing Native's 14th: `life_atlas`)* | `AppStore` + `scienceAndSky.ts` + `feynmanAndSm2Engine.ts` + `mindMapEngine.ts` | `INCONSISTENT` | Monolithic 2,895 LOC view; missing `LIFE_ATLAS` parity with Native; `applySm2Review` was duplicated across `feynmanAndSm2Engine.ts` & `scienceAndSky.ts` (`DUPLICATED`, patched in prior turn) |
| `insights` | `src/views/InsightsReflectSettings.tsx:47` | Life wheel radar, compounding charts, heatmap (`SvgVisuals.tsx`), reward/backup launchers | `AppStore` | `PARTIALLY VERIFIED` | Heavy analytics surface with shallow behavioral guidance |
| `reflect` | `src/views/InsightsReflectSettings.tsx:344` | Affect labeling, CBT, folders, journal entries | `AppStore` (`localStorage`, unencrypted!) | `INCONSISTENT` | Unreachable from mobile bottom bar (`App.tsx:565-571`) |
| `urge` | `src/views/InsightsReflectSettings.tsx:763` | Wave canvas timer (`UrgeWaveCanvas`), anti-goals, breath pacer launch | `AppStore` | `PARTIALLY VERIFIED` | Helpful utility buried inside `insights` nav group |
| `ai_hub` | `src/views/AiHubView.tsx` (1,428) + `agentHarnessEngine.ts` (1,629) | **5 tabs:** `agent`, `squads`, `connect`, `tools`, `queue` | `localStorage` (`AiHubView.tsx:181`) | `INCONSISTENT` | Huge developer-oriented harness surface (MCP, squads, PKCE) inside a static SPA preview |
| `reminders` | `src/views/InsightsReflectSettings.tsx:974` | Alarm/quiet-hour CRUD UI | `AppStore` (no OS alarm engine!) | `BROKEN` (functional expectation) | Cannot deliver reliable background/lockscreen alarms in a browser SPA |
| `settings` | `src/views/InsightsReflectSettings.tsx:1182` | Theme presets (`editorial_paper`, `nordic_slate`, `solaris_warmth`, `compact_grid`), density, MVD, backups | `AppStore` | `INCONSISTENT` | Theme tokens diverge from Native `Color.kt` |
| `plugins` / `plugin_editor` / `plugin_detail` | `src/views/InsightsReflectSettings.tsx:1387` | Offline declarative bundles UI | `AppStore` | `INCONSISTENT` | Far simpler than Native's 17,260 LOC plugin platform — false parity label |
| Modal: Command Palette | `components/CommandPalette.tsx` (247) | `⌘K` search & jump | `commandPaletteEngine.ts` | `VERIFIED` | Good pattern; **missing on Native** |
| Modal: Real-Life Toolkit | `components/RealLifeToolkit.tsx` (1,026) + `data/lifeSkillsPlaybook.ts` (514) | 16 practical playbooks/scripts, brain dump, 2×2 matrix, decision draft | `localStorage` | `PARTIALLY VERIFIED` | **Strongest practical self-care content in entire repo**, yet buried in a modal on Web and not mirrored 1:1 in Native's front door |
| Modal: Speed Dial / Capture | `components/NativeModals.tsx:26` | Quick capture modal | `AppStore` | `VERIFIED` | Clean entry point |
| Modal: Breath Pacer | `components/NativeModals.tsx:273` | 4-4-4-4 breathing pacer | local state | `VERIFIED` | Clean utility |
| Modal: Offline Assistant | `components/NativeModals.tsx:392` | Local schedule/note lookup | `AppStore` | `DUPLICATED` | Overlaps with Command Palette (`⌘K`) and AI Hub |
| Modal: Backup Hub | `components/NativeModals.tsx:514` | JSON export/import | `stateSanitizer.ts` | `PARTIALLY VERIFIED` | Unencrypted JSON only (no `.scb` encrypted parity with Native) |
| Modal: Reward Store | `components/RewardAndFeedModals.tsx:18` | Coin store | `gamificationEngine.ts` | `VERIFIED` | Gamification overhead; questionable intrinsic-motivation value |
| Modal: Ecosystem Feed | `components/RewardAndFeedModals.tsx:353` | Ripple feed + undo | `ecosystemCascadeEngine.ts` | `VERIFIED` | Clever engineering, low beginner comprehension |
| Modal: Workout Player | `components/WorkoutPlayerModal.tsx` (405) | Guided calisthenics timer | `AppStore` | `PARTIALLY VERIFIED` | Useful for body pillar, isolated from posture/mobility learning paths |

**Web Test Baseline (`OBSERVED FACT`):** 13 test files, `64/64` tests pass via `npm test`; `tsc --noEmit` and `vite build` pass. Zero Playwright E2E/UX journey tests run in CI for actual learner workflows.

---

## 4. Complete Native Android Inventory (`native/`)

**Identity & Build (`OBSERVED FACT`):**
- `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionName = "3.6.0"`, `versionCode = 37`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `isMinifyEnabled = true`, `isShrinkResources = true` (release).
- **Zero WebView** in manifest/build (good security posture).
- **Persistence:** Room DB (`AppDatabase.kt`, **version = 5**, migrations `1→2`, `2→3`, `3→4`, `4→5`, 13 entities in `Entities.kt`: `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events`, `companion_stores`, `ecosystem_feed`), DataStore Preferences (`SettingsDataStore.kt`), Android Keystore cipher (`AndroidKeystoreJournalCipher.kt`), encrypted `.scb` backup (`EncryptedBackupAndCopilotEngine.kt` / `PinSecurityAndBackupEngine.kt`), Direct Boot encrypted alarm store (`DeviceProtectedAlarmStore.kt`).
- **Permissions (`AndroidManifest.xml`):** `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM` *(Play Store policy warning in line 7 comment!)*, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`. `allowBackup="false"`, `usesCleartextTraffic="false"`.
- **Android Components (`AndroidManifest.xml`):** `MainActivity` (exported, `cairn://auth/callback` browsable deep link for OpenRouter OAuth), `HardAlarmActivity` (non-exported, `directBootAware`, `showWhenLocked`), `AlarmRingingService` (foreground `mediaPlayback`, `directBootAware`), `AlarmReceiver` (non-exported, `directBootAware`), `BootReceiver` (exported, `directBootAware`, 9 boot/time/timezone/locale/alarm-permission actions), `SelfCareHeroWidgetProvider` (exported app widget).
- **Background Workers (`alarms/`):** `AlarmWatchdogWorker.kt`, `NudgeAlarmWorker.kt` (WorkManager).

### 4.1 Native Routes (`SanctuaryRoute`, 12 routes in `SanctuaryViewModel.kt:192-205`)

| Route | Screen File (LOC) | Sub-tabs / Scope | Key Dependencies | Status |
|---|---|---|---|---|
| `today` | `TodayScreen.kt` (3,881) + `TodayModals.kt` (618+) | `TodayHomeTab`: `NOW`, `AGENDA`, `PULSE`, `HUBS`; modals: `TodayQuickAddDialog`, `FrictionLogDialog`, `HorizonPlanDialog`, `BreathPacerDialog`, `RoutinePlayerDialog` | `SanctuaryViewModel`, `Plugins`, `TodayNavigationEngine` | `UNVERIFIABLE` (runtime) / `INCONSISTENT` (duplicated dialogs vs `GlobalModals.kt`) |
| `timeblocking` | `TimeBlockingScreen.kt` (1,243) + 5 companion files (~8,500 LOC) | Timeline default + `Square24HourDayGrid` + Wave/Dial + Unified/Horizon + Review/Week + Almanac Inbox + 5 modals | `TimeBlockLifecycleEngine` (2,367 LOC), `TimeBlockingEngine`, `TimeBlockingAnalytics`, `TimeBlockingAlmanacEngine` | `UNVERIFIABLE` (runtime) / `PARTIALLY VERIFIED` (static) |
| `growth` | `GrowthScreen.kt` (5,584) + 9 companion files (~19,000 LOC) | **14 `GrowthHub`s:** `DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS` | `BecomingEngine` (1,940), `CrossHubSynergyEngine` (1,862), `SelfTestEngine` (1,853), `FieldbookEngine` (1,738), `CourseAndLearningProgressionEngine` (1,335), `FeynmanEngine` (1,251), `MindMapEngine` (1,214), `LifeSystemEngine` (935), `SkillMasteryLedgerEngine` (856), `RelationshipEngine` (834), `LifeAtlasEngine` (652) | `UNVERIFIABLE` (runtime) / **`BROKEN` content honesty** (BigBuckBunny placeholder videos!) |
| `insights` | `InsightsScreen.kt` (2,507) + `ElevatedWellbeingAndImpactHubs.kt` | Multi-tab analytics, radar, wellbeing ceilings, impact hubs, compounding | `AnalyticsAndReviewEngine` (1,347), `GrowthScienceEngine` | `BROKEN` (bottom nav labels this tab `"Reflect"`!) |
| `reflect` | `ReflectScreen.kt` (2,074) | Journal folders (`JournalFolder.entries`), mood filter, search, PIN/lock, CBT thought record | `AndroidKeystoreJournalCipher`, `SanctuaryRepository` | `INCONSISTENT` (hidden behind mislabeled nav tab / header flows) |
| `urge` | `UrgeSurfingScreen.kt` | 3 sections: `wave`, `log`, `history`; somatic/context chips, anti-goals, pattern pause | `SanctuaryViewModel` | `UNVERIFIABLE` (runtime) |
| `settings` | `SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt` (1,555) + `AlarmHealthCheckSection.kt` + `SelfTestSection.kt` | Multi-tab appearance, privacy/PIN, backups, alarm health check, built-in **self-test runner** (1,853 LOC engine!), OEM battery guide, plugin manager link | `PinSecurityAndBackupEngine` (1,136), `DeviceSelfTestRunner` (1,800), `FeatureTestRegistryEngine` (595), `OemBatteryGuide` | `PARTIALLY VERIFIED` / `INCONSISTENT` (exposes dev self-test diagnostics inside consumer settings) |
| `reminders` | `RemindersScreen.kt` (1,458) | Normal/hard lockscreen alarms, quiet hours, medicine/prayer/custom alerts, multi-day alarms, channel health | `NativeAlarmScheduler`, `AlarmWatchdogWorker`, `DeviceProtectedAlarmStore`, `AlarmChannelManager` | `UNVERIFIABLE` (hardware delivery) |
| `ai_hub` | `AiCommandCenterScreen.kt` (wrapper) → `studio/AiHubV3Screen.kt` (1,505) | **5 tabs:** `AGENT`, `SQUADS`, `BRIDGES` (`Connect`), `TOOLS` (`MCP Tools`), `QUEUE`; `WholeAppControlRegistry` (**34 tools**: 13 READ_ONLY, 16 LOW_RISK, 5 CONSEQUENTIAL); OpenRouter OAuth PKCE; OpenCode CLI bridge; Keyless External Bridge; Multi-Agent Swarm | `domain/harness/*` (8 files, 3,024 LOC), `CloudAiHubEngine` (1,852), `ManualAiHandoffEngine` (1,670), `CairnAgentHarnessEngine` (705), `DirectAiTransportClient` (633), `AiContextGraphBuilder` (514) | `INCONSISTENT` / **massive scope misalignment** |
| `plugins` | `PluginsScreens.kt` (1,953) → `studio/PluginHubV3Screen.kt` | Plugin manager, import/export, S2 validation | `plugins/` (13 files, **17,260 LOC**), imported by **25 files outside `plugins/`** | `OBSOLETE` candidate (**dependency warning!**) |
| `plugin_editor` | `PluginVisualEditorScreen.kt` (3,237) → `studio/StudioCanvasV3Screen.kt` (1,333) | Full visual node/schema plugin builder IDE | `StudioBlueprintEngine`, `PluginVisualBuilderContracts` (2,123 LOC) | `OBSOLETE` candidate (**dependency warning!**) |
| `plugin_detail` | `PluginWorkspaceV2Screens.kt` (1,632) + `PluginEditorDialogs.kt` | Plugin runner & workspace V2 | `PluginWorkspaceV2Engine` (2,063 LOC), `PluginTier2DomainEngine` (1,527 LOC) | `OBSOLETE` candidate (**dependency warning!**) |

### 4.2 Native Duplicated Modals & Wrapper Shells (`OBSERVED FACT`)
- `BreathPacerModal` (`GlobalModals.kt:500`) **vs** `BreathPacerDialog` (`TodayModals.kt:504`) — `DUPLICATED`.
- `UniversalQuickAddDialog` (`GlobalModals.kt:1086`) **vs** `TodayQuickAddDialog` (`TodayModals.kt:57`) — `DUPLICATED`.
- `OfflineCopilotDialog` (`GlobalModals.kt:1325`) **vs** `CloudAiHubDialogContent.kt` **vs** `ManualAiHandoffContent.kt` **vs** `AiHubV3Screen.kt` — `DUPLICATED` (4 overlapping AI surfaces!).
- `AiCommandCenterScreen.kt`, `PluginsScreens.kt`, `PluginVisualEditorScreen.kt` act as delegation wrappers to `studio/AiHubV3Screen.kt`, `studio/PluginHubV3Screen.kt`, `studio/StudioCanvasV3Screen.kt` — **indirection layer** obscuring true screen size and ownership.
- `SM2Algorithm` & `SpacedRepetitionEngine` coexist inside `Sm2SpacedRepetitionEngine.kt` — `DUPLICATED` internal API (previously had divergent clamping; patched in prior turn).
- `FieldbookModals.kt` alone contains **10 separate dialogs** (2,596 LOC) for one sub-feature (`Fieldbook`).

### 4.3 Seed Data Audit — What a Brand-New User Actually Sees (`OBSERVED FACT`)
From `SeedDataFactory` (`PinSecurityAndBackupEngine.kt:643-1060`):
- **6 Root Pillars:** `Learn`, `Build`, `Body`, `Mind`, `Care`, **`Faith` (`🕌`)** — hardcoded globally.
- **16 Leaf Nodes:** includes `Daily Prayer (Namaz)` (`critical`, 5/day), `Quran recitation` (`high`), `Martial arts drills`, `Creative sketching`, `Vocal practice` (`low`). **Zero English speaking, zero pronunciation, zero fashion/wardrobe, zero social confidence/conversation drills, zero posture practice node.**
- **4 Alerts:** `Daily Learn Insight`, `Stay Hydrated`, `Morning Multivitamin` (`medicine`), `Daily Prayer Call` (`prayer`).
- **2 Learned Items:** *2-Minute Habit Rule* (`Atomic Habits`), *Attention Residue* (`Deep Work`).
- **4 Books:** *How to Win Friends*, *Set Boundaries, Find Peace*, *Crucial Conversations*, *Permission to Feel* — actually **well-chosen** for social confidence & EQ, though links point to Wikipedia/marketing pages and chapters are brief static cards.
- **7 Videos:** **CRITICAL DEFECT** — URLs point to `commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`, `ForBiggerBlazes.mp4` (generic sample videos / animated shorts unrelated to titles!).
- **1 Exploration:** *"Hike Pacific Crest Trail Section"* ($180 USD, ultralight shelter) — random hobby stub unrelated to core goals.
- **2 Life Systems:** *Daily Movement & Vitality* and *Daily Deep Reading & Reflection* — actually **excellent structural quality** (Minimum / Standard / Stretch + trigger + low-energy/bad-mood/travel/illness fallbacks!).

### 4.4 Test Suite Reality Check (`OBSERVED FACT`)
- **Native unit tests (`native/app/src/test`):** 100 `.kt` files, **1,034 `@Test`** annotations (static heuristic found 27 without obvious `assert*`/`verify` call directly in method body — needs manual review before asserting defect; could be helper-delegated or exception-driven).
- **Native instrumentation tests (`native/app/src/androidTest`):** 13 `.kt` files, **84 `@Test`** annotations (static heuristic found **23** without obvious `assert*` in body — largely smoke/fuzz "did not crash" checks across routes/hubs/chaos matrices).
- **Critical honesty gap:** Neither suite could be executed in this container (no JDK 17 / Android SDK / emulator). All Native runtime statuses remain **`UNVERIFIABLE`**.
