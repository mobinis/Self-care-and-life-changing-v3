# Cairn Information Architecture (IA)

- **Phase:** Prompt 1 — Whole-repository UX architecture and complete screen inventory
- **Date:** 2026-12-23
- **Design Direction:** **Editorial Calm** (hybrid language uniting *Editorial Calm*, *Canopy*, *Signal*, *Focus System*, *Nocturne*, and *Monastic Minimal*)
- **Scope:** Canonical route tree, primary-destination ownership, global shell actions, overlay hierarchy, cross-platform Native/Web contracts, and back-navigation rules. Zero duplicate stores introduced.
- **Protected Invariants:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, and `AndroidManifest.xml` remain untouched.

---

## 1. Five Primary Destinations (Canonical Top-Level Tree)

Both Native Android (`SanctuaryBottomBar`, `AppShellChrome.kt:939`) and Web (`PRIMARY_DESTINATIONS`, `src/App.tsx:493,861`) expose the same five calm top-level destinations:

```text
Cairn Root Shell (Post-Hydration & Post-PIN Gate)
├── 1. Today (`today`)                  — Daily compass, next action, habits, focus & calm check-in
│      └── Child: Urge Surfing (`urge`) [Native: TODAY nav group; Web: YOU nav group — see UX-003]
├── 2. Plan (`plan`)                    — Horizons, goals, derived initiatives, tasks, routines & reviews
│      ├── Sections (`PlanSection`): Overview · Goals · Tasks · Calendar · Reviews
│      ├── Task Buckets (`PlanTaskBucket`): Today · Upcoming · Overdue · Unscheduled · Priority · Completed
│      ├── Child: Time Blocking (`timeblocking`) — Modes (`TimeBlockingMode`): Now · Plan · Review
│      └── Legacy Growth Owners (Native): `systems` · `roadmap`
│            (Web also routes `studio` and `lab` here — see UX-002)
├── 3. Learn (`learn`)                  — Personal development, languages, curriculum, practice & discovery
│      ├── Sections (`LearnSection`): Overview · Domains · Practice · Library
│      ├── Full-Screen Overlays (Native): English Practice Studio · Personal Dev Ecosystem · Money Learn tab
│      └── Legacy Growth Owners: `recall` · `library` · `exploration`
│            (Web also routes `domains` here — see UX-002)
├── 4. Vault (`vault`)                  — Private journal summary, notes, life records, mind map & saved resources
│      ├── Sections (`VaultSection`): Overview · Inbox · Journal · Notes · Playbooks · Records · Mind Map · Resources
│      ├── Child: Reflect & Journal (`reflect`) [Native route; Web redirects `reflect` -> `vault?section=journal`]
│      ├── Full-Screen Overlay (Native): Fieldbook (`fieldbookOpen`)
│      └── Legacy Growth Owners: `things_learned` · `mindmap` · `life_atlas` (Native only — see UX-002)
└── 5. You (`you`)                      — Identity, preferences, whole-life domains, money, body & app controls
       ├── Sections (`YouSection`): Overview · Profile · Development · Money · Body · Settings
       ├── Money Workspace:
       │     Native: full-screen overlay (`moneyPillarOpen`) -> 4 sections (`Overview` · `Ledger` · `Ventures` · `Learn & Tools`)
       │     Web: first-class route (`money`) — see UX-004
       ├── Child: Insights (`insights`) [Native route -> YOU; Web redirects to You/Compounding]
       └── Legacy Growth Owners (Native): `domains` · `body` · `studio` · `lab` · `compounding` · `virtues`
             (Web routes `body`, `virtues`, `compounding` here)
```

---

## 2. Utility & Extensibility Routes (Outside Primary Bottom-Nav Groups)

On Native Android, `TodayNavigationEngine.resolveBottomNavGroup(...)` (`TodayNavigationEngine.kt:420-441`) intentionally returns **`null`** for these 6 routes so no primary bottom-nav tab falsely stays highlighted while browsing utility or developer tools:

| Route ID | Enum Entry | Title (`TodayNavigationEngine.kt`) | Fallback Back | Web `navGroup` (`navigationParityEngine.ts`) |
|---|---|---|---|---|
| `settings` | `SanctuaryRoute.SETTINGS` | Settings | `you` | `you` (`isChildRoute: true`) |
| `reminders` | `SanctuaryRoute.REMINDERS` | Alarms & Reminders | `you` | `you` (`isChildRoute: true`) |
| `ai_hub` | `SanctuaryRoute.AI_HUB` | AI Co-Pilot | `you` | `you` (`isChildRoute: true`) |
| `plugins` | `SanctuaryRoute.PLUGINS` | Plugins & Add-ons | `you` | `you` (`isChildRoute: true`) |
| `plugin_editor` | `SanctuaryRoute.PLUGIN_EDITOR` | Visual Plugin Builder | `plugins` | `you` (`isChildRoute: true`) |
| `plugin_detail` | `SanctuaryRoute.PLUGIN_DETAIL` | Plugin Runner | `plugins` | `you` (`isChildRoute: true`) |

**Target Normalization Decision (Prompt 2–3):** Adopt the Native rule on both platforms — utility routes (`settings`, `reminders`, `ai_hub`, `plugins`, `plugin_editor`, `plugin_detail`) should visually emphasize their **Back** button and breadcrumb/subtitle rather than falsely marking `You` as active, OR keep `You` marked as parent only when navigated from `You -> Settings`. Decide once in Prompt 2 shared shell and align both platforms.

---

## 3. Canonical Data Ownership (Single Source of Truth)

Every workspace is a **pure derivation layer** over Cairn's existing canonical stores (zero duplicate databases):

| Domain / Entity | Canonical Store (`AppState` / Companion) | Primary Owner Route | Secondary Read-Only Consumers |
|---|---|---|---|
| Daily check-ins, habits & routines | `AppState.nodes`, `AppState.ev`, `AppState.routines`, `AppState.systems` | `today` / `plan` | `insights`, `vault` (structure), `you` |
| Goals, milestones & anti-goals | `AppState.connectedGoals`, `AppState.roadmapGoals`, `AppState.measurableTargets`, `AppState.activeSprint`, `AppState.antiGoals` | `plan` | `today`, `you` (profile summary), `insights` |
| Derived projects / initiatives | Read-only derivation in `PlanWorkspaceEngine` (no Project table in Room v5) | `plan` | Global Search |
| Tasks (`status = "done"` canonical) | `AppState.connectedTasks` | `plan` | `today`, `timeblocking` |
| Time blocks & focus day sessions | `TimeBlockingEngine.syncTimeBlockingFromAppState` + `AppState.timeBlockingDaySessions` | `timeblocking` | `today`, `plan` (`Calendar` & `Reviews`) |
| Personal development & psychology | `AppState.learningEcosystem` + `PersonalDevelopmentCurriculumCatalog` | `learn` (+ overlay) | `you` (`Development` summary) |
| English Practice Studio | `AppState.englishPracticeStudio` + `EnglishFlagshipCurriculumCatalog` | `learn` (+ overlay) | `today` (continue CTA if active) |
| Financial literacy curriculum | `AppState.moneyPillar` (`lessonProgress` only) + `MoneyPillarCurriculumCatalog` | `learn` (discovery) | Money overlay `Learn & Tools` tab |
| Money ledger, accounts, budgets & ventures | `AppState.moneyPillar` (strict Personal vs Business separation) | `you` -> Money overlay / `money` | `insights`, `you` (`Overview`) |
| Books, courses, videos & `.clx` packs | `AppState.bookResources`, `AppState.courses`, `AppState.clxLibrary`, `AppState.videoResources` | `learn` (`Library`) | `vault` (`Resources` — same records) |
| Explorations | `AppState.explorationItems` | `learn` (`Library`) | `vault` (`Resources` links) |
| Spaced recall & Feynman | `AppState.learnedItems` (nullable `List<LearnedItem>?`) | `learn` (`Practice`) | `vault` (`Notes` — one record) |
| Journal & encrypted companion | `AppState.jr` + companion store (`PrivacyRedactedHomeSummary` outside `reflect`) | `reflect` (inside `vault` IA) | `vault` (`Journal` counts only; `FLAG_SECURE`) |
| Weekly reviews | `AppState.weeklyReviews` | `reflect` / `plan` (`Reviews`) | `vault` (count only), `you` (count only) |
| Fieldbook guides & collections | `AppState.fieldbookGuides`, `fieldbookCollections`, `fieldbookUseLogs` | `vault` (overlay) | Global Search |
| Life Atlas records | `AppState.lifeAtlasItems`, `lifeAtlasLogs` (`LifeAtlasEngine`) | `vault` (`Records` / `GROWTH/LIFE_ATLAS`) | `MoneyPillarEngine` (realm resolution) |
| Mind Map & habit stacks | `AppState.nodes`, `AppState.habitStacks` (`MindMapEngine`) | `vault` (`Mind Map`) | `plan`, `you` |
| Body workouts & Franklin Virtues | `AppState.workoutSessions`, `workoutTemplates`, `VirtueEngine` | `you` (`Body`) | `today`, `insights` |
| Whole-Life Domains (16) | `WholeLifeDomainEngine` + `AppState` domain states | `you` (Native) / `learn` (Web) **[Drift: UX-002]** | `today`, `insights` |
| Theme, lock, quiet hours & alarms | `UserPreferencesSnapshot`, `AppState.themePersonalization`, `AppState.rm`, lock flags | `settings` / `reminders` | `you` (`Profile` & `Settings` summary) |

---

## 4. Global Shell Actions & App Chrome Contract

### Native Android (`AppShellChrome.kt`)
- **Top Header Bar (`SanctuaryHeaderBar`):**
  - Left zone: On `today` -> `CairnLogoMark` + `"Cairn"`. On all other routes -> Back chevron (`HeaderSquareButton`, 48×48dp) + `CategoryIconTile` + title/subtitle (`heading()` semantics).
  - Right utility cluster (5 × 48dp square buttons = ~248dp min width): `Quick Add (+)` · `MVD / Low-Energy (Shield)` · `Notifications (Bell + badge)` · `Light/Dark (Sun/Moon)` · `More Options (⋯)`.
- **Persistent Global Search Bar (`AppShellChrome.kt:303-360`):**
  - Shown below the header bar on all 5 primary destinations (`today`, `plan`, `learn`, `vault`, `you`). Opens `GlobalSearchOverlay`.
- **Overflow Sheet (`SanctuaryMoreMenuSheet`, `AppShellChrome.kt:427-725`):**
  1. *Quick resets (2×2 tiles):* Low-Energy Mode · Breath Pacer · Pocket Wins · Thought Reframe
  2. *Mind & reflection:* Life Toolkit · Evening Closure · Living Life Web · Insights & Analytics
  3. *AI & workspace:* Global Search · AI Hub & Agents
  4. *App & safety:* Settings & Controls · Export & Backups · Lock App Now (conditional on `pinLockEnabled`)
- **Bottom Bar (`SanctuaryBottomBar`, `AppShellChrome.kt:939`):**
  - `Today` · `Plan` · `Learn` · `Vault` · `You` (single row, `max = 900.dp`, `navigationBarsPadding()`).

### Web Companion (`src/App.tsx:460-890`)
- **Desktop Header (3-zone contract, `>= 768px`):** Brand/Back | Single-line 5-tab `<nav>` | Search (`⌘K`), Quick Add, Ecosystem Ripple Feed (`lg`), Low-Energy (`lg`), Theme Toggle (`lg`), More menu.
- **Mobile Bottom Bar (`< 768px`):** 5-tab grid (`Today · Plan · Learn · Vault · You`), `min-h-[44px]` (note: Android uses `48dp` minimum; target `48px` on Web touch parity where feasible).
- **Hash Routing:** `serializeLocationHash` / `parseLocationHash` (`src/engines/navigationParityEngine.ts:402-481`) preserves route, section, `tbMode`, `libTab`, `resMode`, `bodyMode`, and `hub=studio`.

---

## 5. Overlay, Modal & System-Gate Hierarchy (Native `MainActivity.kt`)

Ordered from highest priority (blocking launch) to transient utility sheets:

1. **System Blocking Gates (render before `NavHost`):**
   - `isVaultAwaitingInitialHydration` (`MainActivity.kt:347-358`): Centered `CairnLogoMark` on `style.bg` while vault hydrates.
   - `PinLockGateScreen` (`MainActivity.kt:366-380`): Blocks all routes when `pinLockEnabled && lockAppLaunch && !isUnlocked` (supports biometric + rate-limited PIN lockout).
   - `activeLoadError` Encrypted Vault Recovery Dialog (`MainActivity.kt:1639-1684`): Non-dismissible unless `showBackupHub` is open; offers *Open Backups* / *Retry Restore*.
2. **Full-Screen Workspace Overlays (`fillMaxSize`, `widthIn(max = 900.dp)`):**
   - `fieldbookOpen` -> `FieldbookWorkspaceOverlay` (`MainActivity.kt:895`)
   - `englishStudioOpen` -> `EnglishPracticeStudioWorkspaceOverlay` (`MainActivity.kt:919`)
   - `learningEcosystemOpen` -> `PersonalDevelopmentEcosystemWorkspaceOverlay` (`MainActivity.kt:940`)
   - `moneyPillarOpen` -> `MoneyPillarWorkspaceOverlay` (`MainActivity.kt:961`) — 4 sections: `Overview`, `Ledger` (`Transactions · Accounts · Budgets · Commitments`), `Ventures`, `Learn & Tools`.
3. **Global Navigation & Creation Overlays:**
   - `showGlobalSearch` -> `GlobalSearchOverlay` (`MainActivity.kt:1001`)
   - `showActionSheet` -> `QuickActionSpeedDialSheet` (`MainActivity.kt:1076`)
   - `showQuickAdd` -> `UniversalQuickAddDialog` (`MainActivity.kt:1207`)
4. **Wellbeing, Reflection & Social Modals:**
   - `showBreathPacer` (`1216`) · `showFocusSession` (`1223`) · `showPocketWinsJar` (`1142`) · `showThoughtReframe` (`1171`) · `showEveningShutdown` (`1180`) · `activeWarmContactId` (`1193`) · `showLifeToolkit` (`1110`) · `showLifeConstellation` (`1152`)
5. **Economy, AI, Feed & Recovery Modals:**
   - `showRewardStore` (`1103`) · `showCopilot` (`1260`) · `showEcosystemFeed` (`1330`) · `showBackupHub` (`1405` — SAF `.scb`/`.json` export/import + checksum preview + pre-import rollback) · `activeCrash` Crash Recovery Report (`1565`)
6. **Non-blocking Feedback:**
   - `FloatingToastBanner` (`MainActivity.kt:983`) with optional *Undo* for ecosystem ripple actions.

---

## 6. Target Navigation Contracts (Alignment Roadmap for Prompts 2–5)

1. **Zero legacy detour from Search:** Global Search should land directly on canonical workspace sections (`Plan`, `Learn`, `Vault`, `You`) instead of detouring through `GROWTH/*` wrapper screens unless the user explicitly chooses *"Open full hub"*.
2. **One owner per `GrowthHub` across Native & Web:** Reconcile `domains`, `studio`, `lab`, `urge`, and add `life_atlas` awareness on Web (tracked in `CAIRN_UX_AUDIT.md` as `UX-002` and `UX-003`).
3. **One canonical Recall landing point:** Align Web `CommandPalette` (`hub-recall`) with `Learn -> Practice / Recall` instead of splitting between `vault/records` and `learn/resources/recall` (`UX-005`).
4. **Single workspace header band:** Eliminate triple stacked header chrome (`SanctuaryHeaderBar` + persistent Search Bar + redundant workspace `titleLarge` header) on narrow screens (`UX-001`, `UX-006`).
5. **Consistent `BackHandler` precedence:** Full-screen overlays and `showGlobalSearch` dismiss before `NavHost` pops; `Today` exits cleanly without loops (`MainActivity.kt:513`).

---

## 7. Related Documents
- [CAIRN_UX_AUDIT.md](./CAIRN_UX_AUDIT.md)
- [CAIRN_SCREEN_COVERAGE_MATRIX.md](./CAIRN_SCREEN_COVERAGE_MATRIX.md)
- [CAIRN_DESIGN_PRINCIPLES.md](./CAIRN_DESIGN_PRINCIPLES.md)
- [CAIRN_IMPLEMENTATION_STATUS.md](../implementation/CAIRN_IMPLEMENTATION_STATUS.md)
