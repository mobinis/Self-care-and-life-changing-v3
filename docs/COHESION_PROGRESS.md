# Ink & Ember Cohesion Progress Ledger

Tracks implementation progress, automated audit counts, safety checks, and Chromium browser QA across chunks for the **Ink & Ember** UI/UX redesign (`implementation_plan (2).md`, canonical tokens in `docs/DESIGN_TOKENS.md`).

---

## 1. Non-Negotiable Safety & Alarm Lock Status

- **Protected files (`scripts/verify-alarm-lock.mjs`)**: `7/7` baseline SHA-256 checksums intact — **zero edits**:
  - `src/services/nativeReminderBridge.ts`
  - `src/services/NativeAlarmBridge.ts`
  - `src/utils/adaptiveReminderEngine.ts`
  - `src/services/mediaStore.ts`
  - `src/components/reminders/AdaptiveReminderCenterModal.tsx`
  - `src/components/reminders/HighPriorityAlarmModal.tsx`
  - `src/components/reminders/MultiDayAlarmManager.tsx`
- **`native/` directory**: Unchanged.
- **Persistence & completion history**: `STORAGE_VERSION` remains `23`; canonical `state.ev` events and backup export/import behavior preserved cleanly.

---

## 2. Automated Source Audit Metrics (`src/**/*.{ts,tsx,css}`)

| Metric | Baseline (Pre-Chunk 0) | Post Chunk 1 | Post Chunk 2 | Post Chunk 3 | Notes |
|---|---:|---:|---:|---:|---|
| Source files scanned | 133 | 132 | 132 | 132 | Orphaned `FeynmanGuidedLoop.tsx` removed in Chunk 0 |
| Gradient declarations (`bg-gradient-*` / `linear-gradient`) | 25 | 25 | 22 | 21 | Removed gradients across all 11 Chunk 3 screens |
| Blur overlays (`backdrop-blur` / `backdrop-filter`) | 73 | 71 | 69 | 52 | Removed 17 `backdrop-blur` instances across Chunk 3 screens & modals |
| Colored shadows (`shadow-{color}-*`) | 9 | 9 | 7 | 7 | Remaining 7 are in Chunk 4 specialist hubs/modals |
| Pulse/Bounce/Ping animations | 17 | 17 | 16 | 16 | Remaining 16 are in Chunk 4 components |
| Hardcoded hex literals (`#...`) | 9,443 | 9,306 | 9,298 | 8,169 | Removed 1,129 theme hex literals across Chunk 3 screens & `TimeBlockingView` |
| Heavy weight classes (`font-black`) | 555 | 550 | 529 | 416 | Replaced 113 `font-black` utilities across Chunk 3 screens & `TimeBlockingView` |
| Left accent stripes (`border-l-2`) | 2 | 2 | 2 | 2 | Scheduled for Chunk 4 (`AllPillarsOverview.tsx`, `FutureLearningView.tsx`) |

---

## 3. Chunk Status Ledger

### Chunk 0 — Defect Cleanup on Latest Changes (`COMPLETED & VERIFIED`)
- Deleted orphaned duplicate `src/components/knowledge/FeynmanGuidedLoop.tsx` (0 remaining imports).
- `src/screens/TodayScreen.tsx`: Removed unused `subGreeting`, added inline two-step `Confirm`/`Cancel` (`min-h-[44px]`) deletion for Horizons, renamed `"Daily Habits"` heading/aria-label to `"Today's Practices"`.
- `src/screens/GrowthScreen.tsx`: Removed unused imports and upgraded Outline Tree / Library buttons to `>=44px` touch targets.
- `src/screens/ReflectScreen.tsx`: Upgraded sub-tabs and action controls to `min-h-[44px]`.
- `src/components/knowledge/ThingsILearnedView.tsx` & `src/components/pillars/GlobalMindMapTree.tsx`: Added inline two-step delete confirmations and `>=44px` button/swatch targets.

### Chunk 1 — Ink & Ember Token Foundation & 3-Preset Migration (`COMPLETED & VERIFIED`)
- Created `docs/DESIGN_TOKENS.md`, updated `index.html`, `src/index.css`, `src/types/index.ts`, `src/styles/designTokens.ts`, `src/data/seedData.ts`, `src/services/storagePersistence.ts`, `src/context/AppContext.tsx`, `src/components/settings/ThemePersonalizationManager.tsx`, `tests/bq-next-phase-milestone-9.test.ts`, and `tests/ink-ember-foundation.test.ts`.
- Consolidated 5 legacy presets into 3 Light+Dark Ink & Ember presets (`ink_ember_default`, `editorial_paper`, `compact_grid`) with idempotent schema normalization and `data-theme="light"|"dark"` synchronization.

### Chunk 2 — Shell, Navigation, Progression Card & Simplified Custom Media (`COMPLETED & VERIFIED`)
- `src/components/HeaderBar.tsx`: Simplified to calm 3-zone Ink & Ember top bar (`BloomQuest` / contextual Back + Title | MVD, Notification Bell w/ Ember count badge, Theme toggle, Settings, More Options); removed `🪷`/screen emojis, Level/Rank/Coins/Streak text, gradient XP bar, and green APK banner styling.
- `src/components/BottomNav.tsx`: Converted to flat `--surface` bar with `1px solid var(--line)` top border, `--ember` active tab marker, `--text-2` inactive tabs, and flat `56dp` `--primary` ink center `+` button (zero gradient/blur/orange shadow).
- `src/components/ActionSheet.tsx`: Converted to flat `--surface-raised` bottom sheet (`rounded-t-[16px]`), flat `--primary` Universal Quick Add CTA, monochrome Lucide outline action tiles (zero pastel boxes, zero `animate-pulse` dot, zero blur).
- `src/screens/StatsScreen.tsx`: Added **Practice Progression** card (Rank, Level, Rhythm, Coins, tabular XP progress bar) moved out of `HeaderBar`, plus flat segmented Lucide tabs (`Radar Balance`, `28-Day Matrix`, `Deep Analytics`, `Multi-Day Alarms`, `Themes & UI`, `Backups`) without emojis.
- `src/App.tsx` & `src/components/settings/ThemePersonalizationManager.tsx`: Wired phone-first (`max-w-2xl`) vs optional opt-in wide (`max-w-6xl`) `desktopLayoutMode` container toggle cleanly, flattened PIN lock & global toast (`bg-[var(--surface-raised)]`), and cleaned UI emojis/jargon.
- `src/context/AppContext.tsx`: Removed decorative emojis and `"Level Up!"` hype copy from toast messages while preserving XP/coin awards and events.
- `src/components/common/EntityIcon.tsx`, `CustomIconField.tsx`, `CustomSoundField.tsx`, `CustomMediaPicker.tsx`: Replaced `'🎯'` default fallback with monochrome Lucide `Target`, simplified 1-tap `Upload image` + optional `Pick emoji` drawer and 1-tap `Upload audio` + inline `Play`/`Stop` + `Remove custom sound` + `Select sound` presets with `>=44px` touch targets and Ink & Ember tokens.
- Added `tests/ink-ember-chunk2.test.ts`.

### Chunk 3 — Primary Screens Ink & Ember Surface/Copy Sweep (`COMPLETED & VERIFIED`)
- Migrated all 11 Chunk 3 primary screens & views to semantic Ink & Ember CSS tokens (`--bg`, `--surface`, `--surface-raised`, `--surface-sunken`, `--line`, `--line-strong`, `--text`, `--text-2`, `--primary`, `--on-primary`, `--ember`, `--ember-soft`, `--ember-text`, `--ok`, `--warn`, `--danger`), flat `1px solid var(--line)` cards, zero gradients, zero blur overlays, zero shadows, zero `font-black`, monochrome Lucide icons, `.tabular-nums` numerals, real `<button type="button">` elements, and `>=44px` touch targets:
  - `src/screens/TodayScreen.tsx`, `src/screens/GrowthScreen.tsx`, `src/screens/LearnScreen.tsx`, `src/screens/JournalScreen.tsx`, `src/screens/ReflectScreen.tsx` (fixed `EntityIcon` prop typing), `src/screens/SettingsScreen.tsx`
  - `src/screens/BookLibraryScreen.tsx` & `src/screens/VideoLibraryScreen.tsx`: Replaced hardcoded hexes/emojis with `EntityIcon`, `tabular-nums`, inline two-step deletes, and `>=44px` chapter/action targets.
  - `src/screens/SkillsScreen.tsx`: Migrated to Ink & Ember tokens, replaced UTC date slicing with `DateUtils.todayStr()`, added inline two-step `confirmDeleteSkillId` (`Confirm`/`Cancel`), Lucide `Target`/`Anchor` + `EntityIcon`.
  - `src/screens/UrgeSurfingScreen.tsx`: Migrated to Ink & Ember tokens, updated wave canvas stroke to read `--ember` from `getComputedStyle` while honoring `prefers-reduced-motion`, removed `font-serif`/`font-black`/emojis, upgraded somatic/context chips to `min-h-[44px]`.
  - `src/components/timeblocking/TimeBlockingView.tsx`: Swept view switchers, drawers, Phone Stream/Stack/Cards views, Multi-Day Calendar (`day`, `3day`, `week`, `month`, `schedule`), 28-day Heatmap tab, Utility Footbar, and all 9 modals (Custom Time, Add Block, Assign Slot, Daily Shutdown, Custom Category, Execution Inspector, Consecutive Block Splitter, End-of-Block Check-In, Unplanned Time Log) to Ink & Ember tokens, semantic `<button>` day/month cells, `>=44px` targets, Lucide icons, `showToast` instead of `alert()`, and preserved all alarm/reminder references untouched.
- Added `tests/ink-ember-chunk3.test.ts`.

### Pending Chunks
- **Chunk 4**: Specialist Hubs (including `src/components/systems/` `TodaysSystemCard`, `LifeSystemCard`, `SystemsOverviewView`, `src/components/timeblocking/BetaTimeBlockAgenda.tsx`, `GoogleCalendarTimeGrid.tsx`), Analytics Heatmaps (`--heat-0..4`), Category Tokens (`relationshipEngine.ts` / `timeBlockingEngine.ts` `--cat-*`), and Modals sweep.
- **Chunk 5**: Final full-codebase regex audit, multi-viewport visual regression sweep, and completion signoff.

---

## 4. Verification Summary (Latest Run)

- `npm run verify:alarm-lock`: Passed (`7/7` protected files unchanged).
- `npx tsc --noEmit`: Passed (`0` errors).
- `npm test`: Passed (`282/282` tests across `39` suites).
- `compile_applet` & `lint_applet`: Executed cleanly after final edit.
- **Headless Chromium Browser QA (`390x844` Light + Dark)**:
  - `.playwright-cli/c3-today-light.png` & `.playwright-cli/c3-today-dark-v3.png`: Today screen verified in Light and Dark modes (`scrollW=390, innerW=390`, `0` errors).
  - `.playwright-cli/c3-tb-light.png`, `.playwright-cli/c3-tb-dark.png`, `.playwright-cli/c3-tb-grid-v3.png`: Time Blocking Agenda & Grid verified in Light & Dark modes (`scrollW=390, innerW=390`, `0` errors).
  - `.playwright-cli/c3-sys-light.png`, `.playwright-cli/c3-systems-dark-v3.png`, `.playwright-cli/c3-library-v2.png`: Life Systems (`GrowthScreen`) & Specialist Hubs (`Library`) verified in Light & Dark modes (`scrollW=390, innerW=390`, `0` errors).
  - `.playwright-cli/c3-reflect-light.png` & `.playwright-cli/c3-urge-light.png`: Reflect & Journal and Urge Surfing protocol verified (`scrollW=390, innerW=390`, `0` errors).
  - `.playwright-cli/c3-settings-light.png` & `.playwright-cli/c3-settings-dark-v3.png`: Settings screen verified in Light & Dark modes (`scrollW=390, innerW=390`, `0` errors).
