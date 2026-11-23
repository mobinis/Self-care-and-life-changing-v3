# Self-Care Hero / BloomQuest — Ink & Ember UI/UX Audit & Cohesion Redesign Plan

This plan removes generic "AI-generated" styling (gradients, blurs, colored glows, rainbow badges, emoji chrome, hype copy, and inconsistent card nesting) and unifies the web application under the **Ink and Ember** design system (`docs/DESIGN_TOKENS.md`) while keeping every existing feature, Life System rule, and alarm/native safeguard intact.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> **Confirmed Design & Product Choices (Phase 1 Answers)**
> - **Design System (`Ink & Ember`)**: Almost monochrome paper & ink with a single `#E4572E` / `#FF7A45` Ember accent reserved strictly for what matters *now*. Flat surfaces + 1px `--line` borders only; zero gradients, zero blur, zero colored shadows. Documented in `docs/DESIGN_TOKENS.md`.
> - **User Data Emojis vs. UI Icons + Simpler Custom Media**: All hardcoded UI chrome, tab, heading, and status emojis are replaced with uniform Lucide outline icons (`stroke-[1.75]`). User-saved emojis inside habits/systems/goals remain rendered via `EntityIcon`, with one-tap custom image upload AND a simplified, friction-free custom audio upload + inline play/stop preview flow.
> - **Theme Presets (`STYLE_PRESETS`)**: Merged from 5 split/dark-only presets into **3 Light+Dark presets** (`Ink & Ember Default`, `Editorial Paper`, `Compact Grid`) with automatic legacy ID migration so saved settings remain valid.
> - **Calm 3-Zone Header**: Top `HeaderBar` removes the stacked Rank, Level, Coins, Streak, and gradient XP bar—moving Level, XP, and Coins into **Insights**—reclaiming vertical phone space above the fold.
> - **Phone-First Primary Posture**: Designed primarily for `360x800`–`430px` phone viewports (`48dp` minimum touch targets, flat `56dp` ink center `+` action), while offering an optional wide-screen 2-column layout mode (`>= 1024px`) in Settings.

> [!WARNING]
> **Alarm & Reminder Lock Preservation Decision**
> Under the project's **Non-Negotiable Alarm and Reminder Lock** (`scripts/verify-alarm-lock.mjs`), the 7 protected alarm/reminder/native files (`nativeReminderBridge.ts`, `NativeAlarmBridge.ts`, `adaptiveReminderEngine.ts`, `mediaStore.ts`, `AdaptiveReminderCenterModal.tsx`, `HighPriorityAlarmModal.tsx`, `MultiDayAlarmManager.tsx`) and `native/` **must remain 100% unmodified** in this task.
> - **This rollout applies Ink & Ember across the full unlocked web codebase** (`docs/DESIGN_TOKENS.md`, `index.html`, `src/index.css`, `src/styles/designTokens.ts`, all screens, modals, hubs, and media pickers) and verifies `npm run verify:alarm-lock` passes `7/7`.
> - **Deferred**: Porting the Kotlin `InkEmber.kt` palette inside `native/` and restyling the locked alarm modals (`HighPriorityAlarmModal`, `MultiDayAlarmManager`, `AdaptiveReminderCenterModal`) are explicitly held back for a separate, separately authorized native/alarm cohesion pass unless you instruct otherwise before proceeding.

---

## 1. Anti-AI-Slop Audit Findings & What Gets Removed

| Audit Category | Current Codebase Findings (Verified Across 135 Source Files) | Planned Fix / Removal |
|---|---|---|
| **Gradients, Glows & Blur** | **37 gradient declarations** + **50+ `backdrop-blur`** overlays (`BottomNav` glowing orange gradient FAB `shadow-orange-500/35`, `ActionSheet` orange-gradient banner, `HeaderBar` gradient XP bar, `relationshipEngine.ts` 14 rainbow `from-indigo/purple/violet/fuchsia/pink` badges, `TransformationCycleModal` cyan-emerald gradient, `BodyMuscleHeatmap` cyan glow, `.glass-card:hover` scale-up bounce). | Remove **100%** of `bg-gradient-*`, `backdrop-blur*`, colored shadows (`shadow-orange-*`, `shadow-purple-*`, `shadow-emerald-*`), and hover bounce transforms. Replace depth with 3 tonal steps (`--bg` -> `--surface` -> `--surface-raised`) and `1px solid var(--line)`. |
| **Clashing Palettes & Hardcoded Hexes** | **Thousands of hardcoded dark hexes** (`#859A90` 1,143x, `#384A41` 939x, `#E5E3DA` 704x, `#3D7D62` 699x, `#1C221E` 502x, `#FF7A30` orange, `#87A96B` sage, `#6B4E71` purple) colliding across components. | Expose all **Ink & Ember** CSS variables in `src/index.css` + Tailwind `@theme` utilities so components reference semantic tokens (`bg-surface`, `text-text-2`, `border-line`) with **zero** hex literals in screen UI code. |
| **Emojis as UI Chrome** | **96 files** use hardcoded emojis inside headers (`🪷`, `⚙️`, `🪞`, `📊`), sub-tabs (`🧭 Radar`, `⏰ Alarms`, `✍️ Journal`), button labels, empty states, and section headings. | Replace every UI chrome/nav/heading emoji with **Lucide outline icons** (`20px–24px`, consistent `stroke-[1.75]`). Keep emojis **only** where user-saved entity content (`NodeItem.e`, `LifeSystem.icon`) holds an emoji. |
| **Card Nesting, Cramped Padding & Radius Soup** | Nested `rounded-3xl` inside `rounded-[1.75rem]` inside `rounded-2xl`; inconsistent spacing (`p-2`, `p-3`, `p-3.5`, `p-4`, `p-5`, `rounded-full` pills everywhere); `ActionSheet` 8 colorful pastel icon boxes; `TodayScreen` competing top banners. | Enforce **Ink & Ember shape & spacing**: `8px` chips, `10px` controls, `12px` cards, `16px` sheets; `4/8/12/16/24/32` spacing rhythm; flat section dividers instead of cards inside cards. |
| **Generic Marketing / Hype Copy** | **23 files** containing `"Mastery"`, `"Unlock"`, `"Level Up"`, `"Seamless"`, `"Sanctuary Seeker"`, `"Pursuing intentional equilibrium and micro-wins"`. | Rewrite UI copy to plain, concrete behavioral language (`"Open Reflections"`, `"Practice depth"`, `"Direct sync"`, `"Completed"`, `"Not done yet"`). Never color missed days red—use `text-2`. |

---

## 2. Cohesive Design Direction & Deep UI/UX Theory Rationale

### A. Visual Tokens (`docs/DESIGN_TOKENS.md` — Ink & Ember)
- **Light Mode (Warm Paper & Ink)**: Canvas `--bg: #F6F5F2`, Cards `--surface: #FFFFFF`, Sunken tracks `--surface-sunken: #EFEDE8`, Borders `--line: #E2E0DA`, Inputs `--outline: #8A8882`, Primary ink text `--text: #111111`, Secondary `--text-2: #605E59`, Ink CTA `--primary: #151515` (`--on-primary: #FFFFFF`), Ember marker `--ember: #E4572E` (`--ember-text: #B33F1C`).
- **Dark Mode (True Ink & Warm Charcoal, Not Inversion)**: Canvas `--bg: #0C0C0C`, Cards `--surface: #161616`, Raised dialogs/sheets `--surface-raised: #1F1F1F`, Sunken `--surface-sunken: #111111`, Borders `--line: #262626`, Text `--text: #F1F0EC`, Secondary `--text-2: #9A9893`, Ink CTA `--primary: #F1F0EC` (`--on-primary: #111111`), Ember marker `--ember: #FF7A45`.
- **Category & Heatmap Discipline**: Categories (`Body`, `Mind`, `Work`, `Learn`, `Rest`, `People`) use the 6 muted semantic tokens (`--cat-body` through `--cat-people`) as a 3px indicator dot/bar paired with text labels. Heatmaps use the 5-step ember ramp (`--heat-0` to `--heat-4`).
- **Typography & Numbers**: System sans-serif (`-apple-system, Roboto, sans-serif`) without external display/serif font bloat (`Plus Jakarta Sans` & `Georgia` overrides removed), weights **`400` (regular) and `500` (medium)** only (eliminating heavy `font-black` `900` shouting), sizes `12 / 14 / 16 / 20 / 24 / 32px`, and **`font-variant-numeric: tabular-nums`** on every clock, timer, XP count, and duration.

### B. Deep UI/UX Principles Driving Every Change
1. **Pre-attentive Processing & Von Restorff Isolation Effect**: When 95% of the screen is quiet paper (`#F6F5F2`/`#0C0C0C`) and ink (`#111111`/`#F1F0EC`), the single Ember signal on the **Now timeline bar**, **active running timer**, **active bottom-nav tab**, and **one key metric per screen** guides the eye in under 200ms without fighting rainbow badges or glowing buttons.
2. **Cognitive Load Theory (Extraneous Load Elimination)**: Removing the Level, Rank, Coins, Streak, and gradient XP bar from `HeaderBar` reduces working-memory clutter on `Today` and reclaims vertical viewport space so the user immediately sees *what matters right now* and *their smallest useful step*.
3. **Hick's Law & Progressive Disclosure**: Instead of presenting 9 header buttons + 5 colorful Quick Access tiles + nested context cards + 12 Growth hubs upfront, every primary screen surfaces **one clear next action**, collapses secondary rituals cleanly, and flattens `Growth` / `Time Blocking` / `Insights` navigation into uniform segmented controls (`--surface-sunken` track + `--primary` active segment).
4. **Fitts's Law & Phone Thumb-Zone Ergonomics**: Primary navigation and the flat `56dp` ink `+` Quick-Action button sit comfortably in the bottom thumb arc; interactive rows and controls maintain `>= 48dp` height (`44–48px` web targets).
5. **Gestalt Figure-Ground & Boundary Clarity**: Replacing blurry translucent cards (`backdrop-blur`, floating shadows, scale-on-hover) with crisp tonal surface steps and `1px` `--line` borders creates immediate scanability under both bright outdoor sunlight (light paper) and night use (true `#0C0C0C` dark).
6. **Non-Punitive Behavioral Framing (Fogg Behavior Model & Self-Compassion)**: Missed practices or missed time blocks are never shown in red (`--danger` is strictly for real errors and delete confirmations). They appear in calm `--text-2` (`"Not done yet"`, `"Recovery available"`) paired with a low-friction `Do minimum` ink button.

---

## 3. Visual Layout Blueprints

### Concept Layout Boards (Generated Schematics)

![Today Ink and Ember Phone Layout Concept](file:///app/applet/src/assets/images/ink_ember_today_layout_1795438367861.jpg)

![Time Blocking, Insights, and Simplified Media Upload Concept](file:///app/applet/src/assets/images/ink_ember_sheets_layout_1795438367171.jpg)

### Screen-by-Screen Structural Blueprint

```text
+--------------------------------------------------+
| HEADER (48-56px, flat --surface + 1px --line)    |
|  BloomQuest / < Back  |  [MVD]  [Bell•]  [Gear]  |
+--------------------------------------------------+
|                                                  |
|  TODAY (Phone-First Single Column)               |
|  Thu, Nov 23              12-day rhythm (text-2) |
|  Focus: Morning Strength                         |
|                                                  |
|  +--------------------------------------------+  |
|  | TODAY'S SYSTEM · Morning Strength          |  |
|  | Condition: [Normal][Low][Mood][Short][...] |  |
|  |   (tracked inside --surface-sunken)        |  |
|  | ------------------------------------------ |  |
|  | Smallest action: 5 push-ups by desk        |  |
|  | Anchor: After morning water  | Bell 08:00  |  |
|  | [ Do minimum ] (--primary ink)  [Friction] |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | NEXT UP (flat --surface, 1px --line)       |  |
|  | • (ember dot) Now · 09:00–09:45 Deep Work  |  |
|  |   Body / Work stripe · [Done] [Friction]   |  |
|  +--------------------------------------------+  |
|                                                  |
|  > More for today (Habits 2/6 · Horizons 1)      |
+--------------------------------------------------+
| [Home*]   [Time]   [ + ]   [Systems]  [Insights] |
| (ember)            (56dp flat ink)               |
+--------------------------------------------------+
```

### Simplified Custom Icon & Audio Upload UX Flow

```text
+--------------------------------------------------+
| CUSTOM ICON & SOUND PICKER (Flat Sheet)          |
|                                                  |
|  Icon                                            |
|  +------+  Morning Strength                      |
|  | IMG/ |  [ Upload Image ]   [ Pick Emoji ]     |
|  | ICON |  (Instant validation + Remove/Reset)   |
|  +------+                                        |
|                                                  |
|  Sound                                           |
|  [ Upload Audio ] (MP3/WAV/M4A/OGG/AAC)          |
|  ----------------------------------------------  |
|  Active: custom_bell.mp3     [ > Play ] [Reset]  |
|  Built-in tones (tap row to select, > to test):  |
|  (*) Zen Bell                         [ > ]      |
|  ( ) Crystal Chime                    [ > ]      |
|  ( ) Gentle Harp                      [ > ]      |
+--------------------------------------------------+
```

### Insights Progression Card (Moved Out of Header) + 3-Preset Settings

```text
+--------------------------------------------------+
| INSIGHTS (Tab 4)                                 |
|  +--------------------------------------------+  |
|  | PROGRESSION · Practitioner                 |  |
|  | Level 4        340 / 500 XP      42 coins  |  |
|  | [================-----------] (primary)    |  |
|  +--------------------------------------------+  |
|  [Radar] [28d Heatmap] [Analytics] [Alarms]      |
+--------------------------------------------------+

+--------------------------------------------------+
| SETTINGS · Appearance & Layout                   |
|  Mode:       (Light) (Dark) (Auto)               |
|  Style:      [Ink & Ember] [Editorial] [Compact] |
|  Density:    [Spacious] [Balanced] [Compact]     |
|  Wide View:  [ Phone-First (Default) | 2-Col ]   |
+--------------------------------------------------+
```

---

## 4. Technical Architecture, State Safety & Complete File-Touch Plan

### A. Architecture & Data Flow
```text
docs/DESIGN_TOKENS.md (Single Source of Truth)
        │
        ▼
src/index.css (:root / [data-theme="dark"] / @theme Tailwind utilities)
        │
        ├──▶ src/styles/designTokens.ts (3 Light+Dark presets + legacy ID migration)
        ├──▶ src/services/storagePersistence.ts (migrates saved presets safely; v23 kept)
        └──▶ 92 Unlocked UI Files (Screens, Components, Modals, Helpers)
                ├── HeaderBar + BottomNav + ActionSheet (3-zone header, flat 56dp ink +)
                ├── CustomMediaPicker / CustomIconField / CustomSoundField (1-tap upload & play)
                └── Category Chips & Charts (--cat-* dots/stripes, --heat-* heatmap)

LOCKED / ZERO DIFF GUARANTEED (verify:alarm-lock = 7/7):
  ✕ src/services/nativeReminderBridge.ts
  ✕ src/services/NativeAlarmBridge.ts
  ✕ src/utils/adaptiveReminderEngine.ts
  ✕ src/services/mediaStore.ts
  ✕ src/components/reminders/AdaptiveReminderCenterModal.tsx
  ✕ src/components/reminders/HighPriorityAlarmModal.tsx
  ✕ src/components/reminders/MultiDayAlarmManager.tsx
  ✕ native/
```

### B. Data-Model & Migration Safety
- **Theme Preset Legacy Compatibility (`src/types/index.ts`, `src/styles/designTokens.ts`, `src/services/storagePersistence.ts`)**: Keep `InterfaceStylePreset` backward-compatible when parsing old exports/storage by normalizing legacy preset strings (`modern_glass` / `material_sanctuary` -> `ink_ember_default`, `clean_minimal` / `deep_editorial` -> `editorial_paper`, `compact_productivity` -> `compact_grid`).
- **Optional Wide Layout Toggle (`ThemePersonalizationSettings.desktopLayoutMode`)**: Optional `'phone' | 'wide'` defaulting to `'phone'`, ensuring zero disruption on mobile phones while enabling an opt-in 2-column layout at `>= 1024px`.
- **Category Color Mapping (`src/services/relationshipEngine.ts`, `src/utils/timeBlockingEngine.ts`)**: Map categories cleanly to semantic `--cat-body`, `--cat-mind`, `--cat-work`, `--cat-learn`, `--cat-rest`, `--cat-people` CSS variable references + flat border/dot classes instead of Tailwind gradient strings.
- **Zero Completion History / Alarm Impact**: `state.ev`, `DateUtils`, `media://` persistence keys, and all 7 locked alarm/native files remain completely untouched.

### C. Complete Explicit List of Every File Planned to Touch

#### New & Root Configuration / Documentation Files (4)
- `docs/DESIGN_TOKENS.md` — Canonical **Ink & Ember** token specification (sections 1–10).
- `docs/COHESION_PROGRESS.md` — Verification ledger tracking token compliance, gradient/emoji/hex audit checks, and screen QA results.
- `index.html` — Update `<meta name="theme-color">` to `#F6F5F2` / Ink, clean font loading (use system sans), remove `#FF7A30` selection/theme-color mismatch, fix marketing copy in `<meta name="description">`.
- `src/index.css` — Full **Ink & Ember** `:root` / `[data-theme="dark"]` / `prefers-color-scheme` CSS tokens, Tailwind `@theme` mappings (`bg`, `surface`, `surface-raised`, `surface-sunken`, `line`, `line-strong`, `outline`, `text`, `text-2`, `primary`, `on-primary`, `ember`, `ember-text`, status & category/heatmap vars), flat radii/motion/tabular-numeral utilities, removing `.glass-card` bounce & `#87A96B` hardcoded overrides.

#### Core Style Tokens, Data, State & Pure Helpers (10)
- `src/styles/designTokens.ts` — Replace dark-only `STYLE_PRESETS` with 3 Light+Dark Ink & Ember presets + legacy ID normalizer (`modern_glass`, `clean_minimal`, etc.) and 4/8/12/16/24/32 density rules.
- `src/types/index.ts` — Extend `InterfaceStylePreset` cleanly (supporting legacy migration) and optional `desktopLayoutMode?: 'phone' | 'wide'`.
- `src/context/AppContext.tsx` — Sync `data-theme="light" | "dark"` on `document.documentElement`, remove hardcoded toast emojis & "Level Up"/"mastery" hype strings, keep XP/coins intact for Insights.
- `src/services/storagePersistence.ts` — Normalize legacy preset IDs cleanly on hydrate/import without breaking backups.
- `src/services/relationshipEngine.ts` — Remove all 14 rainbow gradient strings (`from-indigo-500/20 to-purple-500/20`, etc.), replace with flat `--cat-*` semantic colors and labels.
- `src/data/seedData.ts` — Keep user-facing entity starter icons clean, replace "Mastery" hype copy with concrete wording, preserve existing seed IDs/compatibility.
- `src/utils/betaViewModels.ts` — Replace UI badge emojis (`🌿🌱🪷`) with clean icon keys / labels.
- `src/utils/copilotEngine.ts` — Remove UI emojis and "level up"/"mastery" hype strings from local copilot prompt/card text.
- `src/utils/timeBlockingEngine.ts` — Map category color helpers to flat `--cat-*` tokens & icon names instead of colored circle emojis (`🟢🔵🟣`).
- `src/utils/mediaValidation.ts` — Clean preset helper copy and streamline instant audio/image validation feedback for `CustomSoundField` & `CustomIconField`.

#### App Shell & Global Navigation Components (4)
- `src/App.tsx` — Root phone-first layout shell + optional `wide` desktop rail/2-column support (`lg:` when enabled), flat toast styling (`bg-surface-raised border-line`), remove emoji/gradient remnants.
- `src/components/HeaderBar.tsx` — Minimal 3-zone bar (Title/Back | MVD indicator | Notification Bell w/ small Ember dot, Theme toggle, Settings/More); remove `Lotus`/tab emojis, Level, Rank, Coins, Streak, gradient XP bar, and duplicate menu hub clutter.
- `src/components/BottomNav.tsx` — Flat `--surface` bar with 1px top `--line`, `--ember` active icon/label, `--text-2` inactive, flat `56dp` `--primary` (near-black/near-white) center `+` button (`rounded-full` or `rounded-[14px]`, zero gradient/glow), responsive adaptation in wide mode.
- `src/components/ActionSheet.tsx` — Flat `--surface-raised` bottom sheet (`rounded-t-[16px]`), `1px` `--line` borders, ink `--primary` Quick Add CTA (replacing orange gradient + `animate-pulse` dot + `"Fast"` pill), calm 2-column flat action buttons with monochrome Lucide icons.

#### Simplified Custom Media Pickers (4)
- `src/components/common/EntityIcon.tsx` — Monochrome Lucide fallback when missing/default icon instead of `🎯` emoji; preserves user-saved emojis & `media://` images safely.
- `src/components/common/CustomIconField.tsx` — Simplified direct upload (`Upload image` + optional `Choose emoji` drawer) with instant `Reset` and `Ink & Ember` tokens.
- `src/components/common/CustomSoundField.tsx` — Simplified 1-tap `Upload audio` flow + clean inline `Play / Stop` preview + `Reset` + accessible built-in preset list with instant token styling.
- `src/components/common/CustomMediaPicker.tsx` — Unified flat sheet/container layout with `Ink & Ember` labels and tokens.

#### Primary Screens (11)
- `src/screens/TodayScreen.tsx` — Phone-first command hierarchy, flat surface cards (`rounded-xl`, `1px --line`), remove rainbow Quick Access icon boxes, remove `🛡️`/`⚙️`/celebration emojis, unify padding/spacing.
- `src/screens/GrowthScreen.tsx` — Flat Life Systems header + uniform segmented Specialist Hubs bar (replacing `⚙️`/`🌐`/11-emoji tiles), clean token usage.
- `src/screens/ReflectScreen.tsx` — Clean Lucide tab icons (replacing `✍️`/`🪞`/`⚖️`/`🧠` tab emojis), replace `"Unlock Reflections"` hype/purple/hardcoded hexes, keep non-punitive mood selector clean.
- `src/screens/StatsScreen.tsx` — Add clean **Insights Progression Card** (Level, tabular XP progress bar, Rank, Coins moved from HeaderBar) + flat segmented sub-tabs without emojis (`🧭`/`📊`/`⏰`).
- `src/screens/SettingsScreen.tsx` — Clean Lucide tabs, Ink & Ember surfaces, remove hardcoded emojis (`✨🧹⚠✅`) and "Sanctuary Seeker" filler copy.
- `src/screens/BookLibraryScreen.tsx` — Replace gradients, emojis, hardcoded hexes, and `"mastery"` copy.
- `src/screens/VideoLibraryScreen.tsx` — Replace blur/backdrop/hardcoded hexes and UI emojis.
- `src/screens/SkillsScreen.tsx` — Replace backdrop-blur, hardcoded hexes, and UI emojis.
- `src/screens/LearnScreen.tsx` — Apply Ink & Ember surface/border/typography tokens.
- `src/screens/JournalScreen.tsx` — Replace UI emojis and `"Unlock"` hype copy with clean tokens & Lucide icons.
- `src/screens/UrgeSurfingScreen.tsx` — Calm flat Ink & Ember wave timer, zero glow/emojis, tabular countdown figures.

#### Feature Modules, Analytics, Time Blocking, Systems & Modals (63)
- **Life Systems (6)**: `src/components/systems/TodaysSystemCard.tsx`, `src/components/systems/SystemCard.tsx`, `src/components/systems/SystemComposerModal.tsx`, `src/components/systems/SystemDetailModal.tsx`, `src/components/systems/SystemsOverviewView.tsx`, `src/components/systems/WeeklySystemReviewCard.tsx` (remove `indigo` badge/button, colored glows, pill sandwiches, UI emojis; align `Do minimum` to `--primary` ink and active markers to `--ember`).
- **Time Blocking (5)**: `src/components/timeblocking/TimeBlockingView.tsx`, `src/components/timeblocking/BetaTimeBlockAgenda.tsx`, `src/components/timeblocking/GoogleCalendarTimeGrid.tsx`, `src/components/timeblocking/FocusSessionModal.tsx`, `src/components/timeblocking/TimeBlockingReviewAndWeek.tsx` (enforce `--ember` "Now" line & running focus timer bar, `--cat-*` block stripes with text/icon labels, tabular time numerals, zero blur/emojis).
- **Analytics (4)**: `src/components/analytics/AnalyticsCharts.tsx`, `src/components/analytics/MultiHeatMapMatrix.tsx` (enforce 5-step `--heat-0..4` ramp, zero purple/emerald glow), `src/components/analytics/PillarBalanceRadarChart.tsx` (flat SVG strokes, zero `drop-shadow` or emojis), `src/components/analytics/VisualAnalyticsView.tsx`.
- **Settings & Tags (3)**: `src/components/settings/ThemePersonalizationManager.tsx` (3 Light+Dark presets, Light/Dark/Auto switcher, Phone/Wide toggle, zero emojis/glow), `src/components/settings/DataSafeguardsHub.tsx`, `src/components/tags/UniversalTagPicker.tsx`.
- **Pillars & Mind Map (5)**: `src/components/pillars/AllPillarsOverview.tsx` (remove `border-l-2`, emojis, `"mastery"`), `src/components/pillars/GlobalMindMapTree.tsx`, `src/components/pillars/PillarEditorModal.tsx`, `src/components/pillars/SkillEditorModal.tsx`, `src/components/pillars/VirtualizedOrbitalCanvas.tsx`.
- **Habits, Progression & Goals (8)**: `src/components/habits/EditDailyChecklistModal.tsx`, `src/components/habits/FrictionGateModal.tsx` (remove `animate-pulse`), `src/components/habits/FrictionLogModal.tsx`, `src/components/habits/VirtueLedgerCard.tsx`, `src/components/progression/LogProgressModal.tsx`, `src/components/progression/ProgressionLabView.tsx`, `src/components/progression/TargetEditorModal.tsx`, `src/components/progression/TodayProgressCard.tsx`, `src/components/goals/LongTermCompoundingGoalsView.tsx`.
- **Knowledge, Reading, Recall, Reviews, Roadmap, Video, Impact, Digital, Exploration, Transformation, Workout (24)**:
  `src/components/knowledge/EditLearnedItemModal.tsx`, `src/components/knowledge/FeynmanGuidedLoop.tsx`, `src/components/knowledge/ThingsILearnedView.tsx`, `src/components/reading/ActiveRecallDeck.tsx`, `src/components/reading/CustomBookModal.tsx`, `src/components/reading/ReadingHubView.tsx`, `src/components/reading/ReadingSessionModal.tsx`, `src/components/recall/BetaFeynmanLoop.tsx`, `src/components/reviews/ReviewHistoryList.tsx`, `src/components/reviews/ReviewWizardModal.tsx`, `src/components/roadmap/FutureLearningView.tsx` (remove `border-l-2`, `animate-pulse`, gradient), `src/components/video/AddMasterclassModal.tsx`, `src/components/impact/ImpactDeedModal.tsx`, `src/components/impact/ImpactHubView.tsx`, `src/components/impact/RelationshipContactModal.tsx`, `src/components/digital/AddMonitoredAppModal.tsx`, `src/components/digital/DigitalWellbeingHubView.tsx`, `src/components/digital/ScreenTimeSessionModal.tsx`, `src/components/exploration/ExplorationHubView.tsx`, `src/components/transformation/DomainDetailModal.tsx`, `src/components/transformation/TransformationCycleModal.tsx` (remove cyan-emerald gradient), `src/components/transformation/TransformationStudioView.tsx`, `src/components/workout/BodyMuscleHeatmap.tsx` (remove cyan gradient, `animate-pulse`, `drop-shadow`), `src/components/workout/CustomExerciseModal.tsx`, `src/components/workout/WorkoutHubView.tsx` (remove `animate-ping`), `src/components/workout/WorkoutPlayerModal.tsx` (remove `animate-pulse`), `src/components/workout/WorkoutTemplateModal.tsx`.
- **Modals, Copilot, Planning & PWA (8)**: `src/components/copilot/OfflineAiCopilotModal.tsx` (remove `animate-bounce`, gradients, `"Level up"`), `src/components/modals/ApkExportModal.tsx` (remove `animate-pulse`, gradients), `src/components/modals/BreathPacerModal.tsx`, `src/components/modals/PinVerificationModal.tsx`, `src/components/modals/RoutinePlayerModal.tsx`, `src/components/modals/UniversalQuickAddModal.tsx`, `src/components/modals/VariantSwitcherModal.tsx`, `src/components/planning/FutureHorizonPlanningModal.tsx`, `src/components/pwa/OfflineIndicator.tsx` (remove `animate-pulse`), `src/components/pwa/PWAInstallButton.tsx`.

*(Excluded & Untouched — Protected by Alarm & Reminder Lock: `src/services/nativeReminderBridge.ts`, `src/services/NativeAlarmBridge.ts`, `src/utils/adaptiveReminderEngine.ts`, `src/services/mediaStore.ts`, `src/components/reminders/AdaptiveReminderCenterModal.tsx`, `src/components/reminders/HighPriorityAlarmModal.tsx`, `src/components/reminders/MultiDayAlarmManager.tsx`, and `native/`.)*

---

## 5. Phased Execution & Verification Plan

1. **Step 1 — Design Token Foundation & Theme Migration**: Add `docs/DESIGN_TOKENS.md`, update `index.html`, `src/index.css`, `src/styles/designTokens.ts`, `src/types/index.ts`, and `storagePersistence.ts` preset migration; verify existing tests stay green.
2. **Step 2 — Shell, Navigation, Header, ActionSheet & Simplified Custom Media**: Refactor `App.tsx`, `HeaderBar.tsx`, `BottomNav.tsx`, `ActionSheet.tsx`, `EntityIcon.tsx`, `CustomIconField.tsx`, `CustomSoundField.tsx`, `CustomMediaPicker.tsx`, and move Level/XP/Coins cleanly to `StatsScreen`.
3. **Step 3 — Primary Screens (`Today`, `Time Blocking`, `Life Systems`, `Insights`, `Reflect`, `Settings`)**: Strip all gradients, glows, emoji chrome, hype copy, and card nesting; apply `--ember` strictly to "Now"/active/today markers and `--primary` ink to primary CTAs; update `ThemePersonalizationManager` to 3 Light+Dark presets + Phone/Wide layout option.
4. **Step 4 — Specialist Hubs, Charts, Modals & Seed/Helpers**: Sweep the remaining ~60 component/utility files for gradients, hex literals, `animate-pulse/bounce/ping`, `border-l-2`, emoji chrome, and rainbow gradients (`relationshipEngine.ts`).
5. **Step 5 — Automated Cohesion Checks & Visual QA**:
   - Run automated regex checks (`gradient`, `backdrop-blur`, `#` hex literals outside theme files, UI chrome emojis) and record in `docs/COHESION_PROGRESS.md`.
   - Run `npm run verify:alarm-lock` (must pass `7/7`), `npx tsc --noEmit`, `npm test` (plus unit tests for legacy theme preset migration & category token mapping), `compile_applet`, and `lint_applet`.
   - Capture headless Chromium screenshots at `360x800` phone viewport in Light & Dark modes across Today, Time Blocking, Insights, and Settings, plus `2.0x` font scaling / compact density checks and custom audio/icon upload interaction checks.
