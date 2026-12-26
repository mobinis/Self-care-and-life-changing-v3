# Cairn Complete Screen Coverage Matrix

- **Phase:** Prompt 1 — Whole-repository UX architecture and complete screen inventory
- **Date:** 2026-12-23
- **Coverage Summary (100% of live-source enums & routes):**
  - Native `SanctuaryRoute`: **16 / 16**
  - Native `GrowthHub`: **14 / 14**
  - Native workspace sections: **21 / 21** (`Plan` 5, `Learn` 4, `Vault` 6, `You` 6) + **3** `TimeBlockingMode`s + **4** `MoneyWorkspaceNavigation` sections (mapping 7 legacy tabs)
  - Native system gates & overlays/modals/dialogs: **24 / 24**
  - Web `VALID_ROUTES`: **17 / 17** (`GROWTH_HUB_OWNERS`: **13 / 13**, plus `8` lazy-loaded modals)

**Responsive / Accessibility Verification Legend:**
- `Web ✓` = Verified via TypeScript/Playwright baseline (`PASS`)
- `CI-Blocked` = Local Android JDK 17 / emulator unavailable (`BLOCKED` — must run in GitHub Actions)

---

## 1. Native `SanctuaryRoute` Coverage (16 / 16)

| # | Enum / Route ID | Screen Composable | Current Layout | Target Hybrid Layout (Prompt 2–5) | Primary Data Owner | Key Tests | Status |
|---|---|---|---|---|---|---|---|
| 1 | `TODAY` (`today`) | `TodayScreen.kt` (3,954 lines) | Scrollable editorial feed + cards | Calm single-column compass: **1 dominant Next Action** (*Signal*), compact check-in strip, gentle MVD toggle (*Monastic Minimal*) | `AppState.nodes`, `ev`, `connectedTasks`, `routines` | `TodayNavigationEngineTest` | `CI-Blocked` |
| 2 | `PLAN` (`plan`) | `PlanHubScreen.kt` + `PlanSectionViews.kt` | Single-row `LazyRow` 5 tabs + `CairnStatusBanner` loading/error (`Retry Load`) | Done (P3); clear link to `Time Blocking` | `PlanWorkspaceEngine` (derived, zero dup store) | `PlanWorkspaceEngineTest` | `CI-Blocked` |
| 3 | `TIME_BLOCK` (`timeblocking`) | `TimeBlockingScreen.kt` + `UnifiedAndHorizon` (2,088) + `AlmanacViews` (1,952) + `ReviewAndWeek` (1,529) | Multi-mode timeline (`Now · Plan · Review`) + `timeblocking_owner_bar` (`"Execution view · Owned by Plan"` + `"Open Plan"`) | Done (P4); connected directly to `Plan` with zero dup task stores | `TimeBlockingEngine`, `timeBlockingDaySessions` | `TimeBlockLifecycleEngineTest` | `CI-Blocked` |
| 4 | `LEARN` (`learn`) | `LearnHubScreen.kt` | Single-row `LazyRow` 4 tabs + `CairnStatusBanner` loading/error (`Retry Load`) | Done (P3); real Continue card only, honest depth badges | `LearnWorkspaceEngine` | `LearnWorkspaceEngineTest` | `CI-Blocked` |
| 5 | `VAULT` (`vault`) | `VaultHubScreen.kt` | Single-row `LazyRow` 6 tabs + `CairnStatusBanner` loading/error (`Retry Load`) | Done (P3); quiet private archive; `FLAG_SECURE` on Journal summary | `VaultWorkspaceEngine` (redacted) | `VaultWorkspaceEngineTest` | `CI-Blocked` |
| 6 | `YOU` (`you`) | `YouHubScreen.kt` | Single-row `LazyRow` 6 tabs + `CairnStatusBanner` loading/error (`Retry Load`) | Done (P3); quiet domain balance, Personal vs Business money entry, clear Settings handoff | `YouWorkspaceEngine` | `YouWorkspaceEngineTest` | `CI-Blocked` |
| 7 | `GROWTH` (`growth`) | `GrowthScreen.kt` (5,429 lines) + `GrowthNavigationHeader.kt` | Collapsed `"All 14 areas"` directory, purpose subtitle (`hubMeta.subtitle`), distinct `sectionHint` on all 14 hubs, single-row `LazyRow` `"Related tools"` | Done (P4); compact owner bridge with 100% hub reachability & return path | Per-hub canonical store (Section 2) | `TodayAndNavigationParityTest` | `CI-Blocked` |
| 8 | `INSIGHTS` (`insights`) | `InsightsScreen.kt` (2,743 lines) | Dense analytics charts & rhythm cards + P5 `journalMetadataById` fix (`UX-010`) | Done (P5); soft-deleted journal entries excluded from weekly rhythm | `AppState` + `CompetenceRhythmEngine` | `CompetenceRhythmEngineTest` | `CI-Blocked` |
| 9 | `REFLECT` (`reflect`) | `ReflectScreen.kt` (2,074 lines) | Journal editor, reviews & mood history | Separate from `Insights`; privacy-gated (`FLAG_SECURE`) writing surface | `AppState.jr`, companion store, `weeklyReviews` | Privacy/lock tests | `CI-Blocked` |
| 10 | `URGE` (`urge`) | `UrgeScreen.kt` | Wave timer & anti-goal recovery | *Monastic Minimal* breathing/wave canvas; `TODAY` nav group | `AppState.antiGoals`, urge logs | Static/unit tests | `CI-Blocked` |
| 11 | `SETTINGS` (`settings`) | `SettingsScreen.kt` | Long grouped preference list | Calm categorized settings rows (Appearance · Security · Alarms · Data & Backups) | `UserPreferencesSnapshot`, `themePersonalization` | `Settings` unit tests | `CI-Blocked` |
| 12 | `REMINDERS` (`reminders`) | `RemindersScreen.kt` | Alarm schedule cards + OEM reliability | Clear status hierarchy (*Signal*): Hard vs Soft alarms, Quiet Hours, honest OS reliability note | `AppState.rm`, `OemBatteryGuideCatalog` | Alarm unit tests | `CI-Blocked` |
| 13 | `AI_HUB` (`ai_hub`) | `AiHubScreen.kt` | Provider config, squads, MCP & autonomy modes | Trust-first layout: explicit autonomy tier badge (`Freefall`/`OpenSky`/`Spacedive`), encrypted vault disclosure | `DirectAiProviderKind`, harness store | Harness tests | `CI-Blocked` |
| 14 | `PLUGINS` (`plugins`) | `PluginsScreens.kt` (1,953 lines) | Extension list, install & permissions | Clean registry list with capability disclosure and offline isolation badge | `PluginWorkspaceV2Store` | `ErrorHandlingHardeningTest` | `CI-Blocked` |
| 15 | `PLUGIN_EDITOR` (`plugin_editor`) | `PluginVisualEditorScreen.kt` (3,246 lines) | Drag-and-drop declarative builder | High-density *Focus System* builder with clear undo/save state; tablet-friendly pane | `PluginWorkspaceV2Store` | Static/unit tests | `CI-Blocked` |
| 16 | `PLUGIN_DETAIL` (`plugin_detail`) | `PluginsScreens.kt` (`PluginDetailScreen`) | Isolated offline plugin runner | Clear sandbox header + single-column runner canvas | `PluginWorkspaceV2Store` | Static/unit tests | `CI-Blocked` |

---

## 2. Native `GrowthHub` Coverage (14 / 14)

| # | Enum / Hub ID | Label | Native Owner (`TodayNavigationEngine`) | Web Owner (`navigationParityEngine`) | Primary Screen / File | Data Owner | Target Role |
|---|---|---|---|---|---|---|---|
| 1 | `DOMAINS` (`domains`) | Domains | `YOU` | `learn` **(UX-002)** | `WholeLifeDomainsSection.kt` / `GrowthScreen.kt:372` | `WholeLifeDomainEngine` | Reconcile to `YOU` + Learn link |
| 2 | `SYSTEMS` (`systems`) | Life Systems | `PLAN` | `plan` | `LifeSystemsSection.kt` (2,570 lines) | `AppState.systems`, `routines` | Canonical under `Plan` |
| 3 | `THINGS_LEARNED` (`things_learned`) | Things I Learned | `VAULT` | `vault` | `GrowthScreen.kt:900` | `AppState.learnedItems` | Canonical under `Vault -> Notes` |
| 4 | `ROADMAP` (`roadmap`) | Roadmap | `PLAN` | `plan` | `RoadmapHubOverhaul.kt` (2,025 lines) | `AppState.roadmapGoals`, steps | Canonical under `Plan -> Goals` |
| 5 | `MINDMAP` (`mindmap`) | Mind Map | `VAULT` | `vault` | `MindMapSection.kt` (3,289 lines) | `AppState.nodes`, `habitStacks` | Canonical under `Vault -> Mind Map` |
| 6 | `BODY` (`body`) | Calisthenics | `YOU` | `you` | `GrowthHubBodyAndMindMap.kt` (2,920 lines) | `workoutSessions`, `workoutTemplates` | Canonical under `You -> Body` |
| 7 | `STUDIO` (`studio`) | Transformation | `YOU` | `plan` **(UX-002)** | `BecomingStudioSection.kt` (3,413 lines) / `GrowthScreen.kt:1157` | `transformationCycles` | Reconcile to `PLAN` |
| 8 | `LAB` (`lab`) | Progression Lab | `YOU` | `plan` **(UX-002)** | `GrowthScreen.kt` (embedded lab views) | `measurableTargets` | Reconcile to `PLAN` |
| 9 | `RECALL` (`recall`) | Feynman Recall | `LEARN` | `learn` *(fixed in P3: CommandPalette + section+hub)* | `GrowthScreen.kt` / recall views | `AppState.learnedItems` | Canonical under `Learn -> Practice` |
| 10 | `LIBRARY` (`library`) | Library | `LEARN` | `learn` | `GrowthScreen.kt:2109` | `bookResources`, `courses`, `clxLibrary`, `videoResources` | Canonical under `Learn -> Library` |
| 11 | `EXPLORATION` (`exploration`) | Explorations | `LEARN` | `learn` | `GrowthScreen.kt:4532` | `AppState.explorationItems` | Canonical under `Learn -> Library` |
| 12 | `COMPOUNDING` (`compounding`) | Compounding | `YOU` | `you` | `GrowthScreen.kt:5112` | `AppState` time-series derivation | Canonical under `You` / `Insights` |
| 13 | `VIRTUES` (`virtues`) | Franklin Virtues | `YOU` | `you` | `Virtues` section inside `GrowthScreen` | `VirtueEngine` | Canonical under `You -> Body` |
| 14 | `LIFE_ATLAS` (`life_atlas`) | Life Atlas | `VAULT` | *Missing* **(UX-002)** | `LifeAtlas` views | `AppState.lifeAtlasItems`, `lifeAtlasLogs` | Canonical under `Vault -> Records`; mark Android-only on Web until ported |

---

## 3. Workspace Sub-Sections & Multi-Mode Flows

| Workspace | Enum / Object | Sections / Modes |
|---|---|---|
| **Plan** | `PlanSection` (5) | `OVERVIEW` · `GOALS_PROJECTS` ("Goals") · `TASKS_ROUTINES` ("Tasks") · `CALENDAR` · `REVIEWS` |
| **Plan Task Buckets** | `PlanTaskBucket` (6) | `TODAY` · `UPCOMING` · `OVERDUE` · `UNSCHEDULED` · `PRIORITY` · `COMPLETED` |
| **Time Blocking** | `TimeBlockingMode` (3) | `NOW` · `PLAN` · `REVIEW` |
| **Learn** | `LearnSection` (4) | `OVERVIEW` · `DOMAINS` · `PRACTICE` · `LIBRARY` (`Type`: All/Books/Courses/.clx/Videos/Explorations/Saved; `Completion`: All/In Progress/Not Started/Completed) |
| **Vault** | `VaultSection` (8) | `OVERVIEW` · `INBOX` · `JOURNAL` · `KNOWLEDGE` ("Notes") · `PLAYBOOKS` · `RECORDS` · `STRUCTURE` ("Mind Map") · `RESOURCES` |
| **You** | `YouSection` (6) | `OVERVIEW` · `PROFILE` · `DEVELOPMENT` · `MONEY` · `BODY` · `SETTINGS` |
| **Money Pillar** | `MoneyWorkspaceNavigation` (4) | `overview` ("Overview") · `ledger` ("Ledger": `Transactions · Accounts · Budgets · Commitments`) · `ventures` ("Ventures" <- `ventures`, `models`) · `learn` ("Learn & Tools" <- `learn`, `programs`, `tools`) |

---

## 4. Native System Gates, Overlays, Modals & Dialogs (24 / 24)

| # | Trigger / Flag (`MainActivity.kt`) | Component | Category | Responsive & Safety Notes |
|---|---|---|---|---|
| 1 | `isVaultAwaitingInitialHydration` (`:347`) | Centered `CairnLogoMark` splash | System Gate | Prevents empty-state flash before vault loads |
| 2 | `requiresAppLaunchPin` (`:366`) | `PinLockGateScreen` | Security Gate | Biometric + rate-limited PIN lockout; `RecentsPrivacyEffect` |
| 3 | `activeLoadError` (`:1639`) | Encrypted Vault Attention Dialog | Recovery Gate | Non-dismissible unless Backup Hub open; keeps vault untouched |
| 4 | `activeCrash` (`:1565`) | Crash Recovery Report Dialog | Recovery Gate | Scrollable monospace crash log + Copy/Dismiss |
| 5 | `fieldbookOpen` (`:895`) | `FieldbookWorkspaceOverlay` | Full-Screen Overlay | `max = 900.dp`, `BackHandler` intercept |
| 6 | `englishStudioOpen` (`:919`) | `EnglishPracticeStudioWorkspaceOverlay` | Full-Screen Overlay | `max = 900.dp`, `BackHandler` intercept |
| 7 | `learningEcosystemOpen` (`:940`) | `PersonalDevelopmentEcosystemWorkspaceOverlay` | Full-Screen Overlay | `max = 900.dp`, `BackHandler` intercept |
| 8 | `moneyPillarOpen` (`:961`) | `MoneyPillarWorkspaceOverlay` | Full-Screen Overlay | P4: `< 380dp` 2×2 grid primary nav, single-row `LazyRow` secondary switcher with stable keys, `Mask`/`Show` toggle |
| 9 | `showGlobalSearch` (`:1001`) | `GlobalSearchOverlay` | Navigation Overlay | **UX-005 (intentional preservation):** 8 actions keep `GROWTH/*` deep-link routes to preserve item-level selection (`selectClxPackage`, `selectWholeLifeDomain`) |
| 10 | `showActionSheet` (`:1076`) | `QuickActionSpeedDialSheet` | Creation Sheet | Dismiss before opening full-screen overlays (**UX-011**) |
| 11 | `showQuickAdd` (`:1207`) | `UniversalQuickAddDialog` | Creation Dialog | Fast single-task/note capture |
| 12 | `moreExpanded` (`AppShellChrome.kt:364`) | `SanctuaryMoreMenuSheet` | Overflow Sheet | 2×2 Quick Resets + 3 grouped cards + conditional Lock |
| 13 | `showBreathPacer` (`:1216`) | `BreathPacerModal` | Calm Tool | 4-4-4-4 visual pacer |
| 14 | `showFocusSession` (`:1223`) | `FocusSessionModal` | Focus Tool | Uses `timeBlockingSettings` rest defaults |
| 15 | `showPocketWinsJar` (`:1142`) | `PocketWinsDialog` | Wellbeing | Pull a kind saved note |
| 16 | `showThoughtReframe` (`:1171`) | `ThoughtReframeDialog` | Wellbeing | Calm CBT-style reframe |
| 17 | `showEveningShutdown` (`:1180`) | `EveningShutdownDialog` | Daily Closure | Park open loops & gratitude |
| 18 | `activeWarmContactId` (`:1193`) | `WarmConnectionSheetDialog` | Social | Warm connection prompt |
| 19 | `showLifeToolkit` (`:1110`) | `LifeToolkitModal` | Decision Tool | Tabs: `DUMP`, `MATRIX`, `RESET`, `DECIDE`, `COMPASSION`, `BOUNDARIES` |
| 20 | `showLifeConstellation` (`:1152`) | `LivingConstellationDialog` | Whole-Life Map | *Canopy* web of people/habits/systems |
| 21 | `showRewardStore` (`:1103`) | `RewardStoreModal` | Economy | Trade coins for calm rests |
| 22 | `showCopilot` (`:1260`) | `OfflineCopilotDialog` | Assistant | Offline local helper |
| 23 | `showEcosystemFeed` (`:1330`) | `EcosystemFeedModal` | Feed / Undo | Cross-hub ripples with undo |
| 24 | `showBackupHub` (`:1405`) | SAF Backup & Restore Dialog | Data Safety | `.scb`/`.json`, checksum gate, pre-import rollback |

---

## 5. Web Companion Routes (17 / 17) & Lazy Modals (8 / 8)

| # | Route ID (`navigationParityEngine.ts`) | View Component (`src/views/`) | Status | Notes |
|---|---|---|---|---|
| 1 | `today` | `TodayView.tsx` | `Web ✓` | Primary destination 1 |
| 2 | `plan` | `PlanView.tsx` | `Web ✓` | Primary destination 2; P3 adds Goal→Milestone→Unscheduled→Block strip & `CairnEmptyState` |
| 3 | `learn` | `LearnView.tsx` | `Web ✓` | Primary destination 3; P3 adds honest `CairnEmptyState` & `CairnStatusBanner` notice |
| 4 | `vault` | `VaultView.tsx` | `Web ✓` | Primary destination 4; P3 renames tab to `Life Records`, links to Learn Recall, adds `CairnSearchField` & `CairnStatusBanner` |
| 5 | `you` | `YouView.tsx` | `Web ✓` | Primary destination 5; P2 `CairnTextArea` fix + P3 `CairnMetadataRow` & separated settings copy |
| 6 | `timeblocking` | `TimeBlockingView.tsx` | `Web ✓` | P4: `"← Plan"` owner link (`onOpenPlan`), `h-10 w-10` preferences button, `min-h-[44px]` undo button; `resolveBackFallback` -> `plan` |
| 7 | `money` | `MoneyView.tsx` | `Web ✓` | P4: removed redundant terracotta underline inside dark active primary tab, `min-h-[48px]` primary tabs, `min-h-[44px] sm:min-h-[40px]` ledger & secondary tabs |
| 8 | `urge` | `InsightsReflectSettings.tsx` (`UrgeView`) | `Web ✓` | P5: `navGroup: 'today'`, inline streak-reset confirmation (`Confirm Reset` / `Cancel`), blank boundary validation, `44px` controls |
| 9 | `ai_hub` | `AiHubView.tsx` | `Web ✓` | P5: explicit `Mode: Offline only`, `Pending`/`Executed`/`Denied` state pills, `44px` mobile tabs |
| 10 | `reminders` | `InsightsReflectSettings.tsx` (`RemindersView`) | `Web ✓` | P5: removed fake `"M31s / PASS"` badges; honest `CairnStatusBanner` separating scheduled preview vs Android-only delivery/recovery |
| 11 | `settings` | `InsightsReflectSettings.tsx` (`SettingsView`) | `Web ✓` | P5: inline profile save/error feedback, generic Android reliability copy, honest plain-JSON browser storage copy |
| 12 | `plugins` | `InsightsReflectSettings.tsx` (`PluginsView`) | `Web ✓` | P5: `Browser Sandbox · Local Only` banner, blank-name validation, disabled `Run` state when paused |
| 13 | `plugin_editor` | `InsightsReflectSettings.tsx` (`PluginsView`) | `Web ✓` | Shared host component (child route fallback -> `you`) |
| 14 | `plugin_detail` | `InsightsReflectSettings.tsx` (`PluginsView`) | `Web ✓` | Shared host component (child route fallback -> `you`) |
| 15 | `growth` | Redirect -> owner route | `Web ✓` | Resolves via `GROWTH_HUB_OWNERS` (13 hubs; missing `life_atlas`) |
| 16 | `insights` | Redirect -> `you?section=insights` | `Web ✓` | P5: empty mood returns `null` (`"No mood entries yet"`), `Journal` button routes via `reflect` |
| 17 | `reflect` | Redirect -> `vault?section=journal` | `Web ✓` | Distinct from `insights`; verified by `navigationParityEngine.test.ts` |

**Web Lazy Modals (`src/App.tsx`):** `SpeedDialAndCaptureModal` · `BreathPacerModal` · `OfflineAssistantModal` · `BackupHubModal` · `RewardStoreModal` · `EcosystemFeedModal` · `RealLifeToolkitModal` · `CommandPaletteModal` *(P3 fixed `hub-recall` -> `learn/resources/recall` and `nav-urge` -> `(Today)`; P9 preserves query & filter state across modal open/close and adds contextual `open_resource`/`open_pack` actions)* · `ResourceCaptureModal` *(P7)* · `ResourceDetailModal` *(P9)* · `ResearchPackDetailModal` *(P9)*.

---

## 6. Prompt 9 — Research & Resource Experience (Canonical `curatedLibrary` Store)

| Surface | Web Component | Native Composable / File | Key Capabilities & Privacy Contract | Status |
|---|---|---|---|---|
| **Learn Discovery** | `ResearchDiscoveryPanel.tsx` inside `LearnView.tsx` (`section='resources'`) | `LearnSectionViews.kt` | Tabs (`Continue`, `Recent`, `Packs`, `Topics`, `Saved`, `Review`), compact collapsible Filters (`type`, `domain`, `pack`, `status`, canonical `sourceRole`, `broken link`), topic grouping without copying, private `userNotes` hidden (`includePrivateNotes = false`) | `Web ✓` / `CI-Blocked` |
| **Resource Detail** | `ResearchDetailModals.tsx` (`ResourceDetailModal`) | `ResearchDetailDialogs.kt` (`CuratedResourceDetailDialog`) | Distinct **Source Text & File**, **Inferred Suggestion**, **User Notes (Private)** (hidden until reveal), known-only metadata banner, `Plain`/`APA`/`BibTeX` citation, edit metadata/status/broken link, domain/goal links, pack membership | `Web ✓` / `CI-Blocked` |
| **Research Pack Detail** | `ResearchDetailModals.tsx` (`ResearchPackDetailModal`) | `ResearchDetailDialogs.kt` (`ResearchPackDetailDialog`) | Research question, scope, synthesis, claims/findings, contradictory/uncertain/unsupported flags, citations, open questions, add/remove canonical source references | `Web ✓` / `CI-Blocked` |
| **Vault References** | `VaultView.tsx` (`Saved Resources`) + `ResearchPackCard.tsx` | `VaultSectionViews.kt` + `UniversalResourceCaptureDialog.kt` | Canonical references to the same IDs; `includePrivateNotes = true` for private Vault search; `Inspect` / `Audit Pack` triggers open shared detail views | `Web ✓` / `CI-Blocked` |
| **Global Search** | `CommandPalette.tsx` + `commandPaletteEngine.ts` | `GlobalSearchOverlay.kt` + `GlobalSearchEngine.kt` | Indexes title, author, URL, description, tags, pack names, claims, linked entities (excludes private `userNotes`); compact collapsible Filters; contextual actions (`Open resource`, `Continue learning`, `Review classification`, `Open pack`); preserves query & filter state across detail modal inspect/dismiss | `Web ✓` / `CI-Blocked` |

