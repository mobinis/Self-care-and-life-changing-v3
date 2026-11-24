# BloomQuest Beta Redesign — Pre-Edit Audit (Phase 0)

Date: 2026-11-23
Status: Phases 1-4 + Phone-First + Forensic Defect Remediation + Time Blocking Overhaul Verified

## 1. Repository & Branch State
- Workspace root: `/app/applet` (no `.git` directory present in container: `NO_GIT`; synced through AI Studio GitHub integration `mobinis/Self-care-and-life-changing-v3`).
- Baseline & Enforcement checks verified:
  - Phase 0 baseline: `npm test`: **239/239 passing** across 32 suites (`0 failed`).
  - Current full suite (`npm run verify:alarm-lock && npm test`): **270/270 passing** across 38 suites (`0 failed`), `7/7` protected alarm/native files verified intact.
  - `compile_applet` (`vite build`) & `lint_applet`: verified cleanly.

## 2. Exact Files Found per Feature
- **Time Blocking**:
  - `src/components/timeblocking/BetaTimeBlockAgenda.tsx` (Primary `Today` tab: command header, 7-day strip, Time Budget Strip, Ask Mins/Auto/Timer mode switcher, inline Ask Mins popover, single & split consecutive block composer, collapsible `Later Today & Pulled Ideas` tray)
  - `src/components/timeblocking/GoogleCalendarTimeGrid.tsx` (Primary `Timeline` tab: 24h vertical hour grid rendering scheduled blocks + dashed purple retrospective `unplannedTimeLogs`, zero `animate-ping`/`Test Alarm`, 44px+ targets)
  - `src/components/timeblocking/TimeBlockingReviewAndWeek.tsx` (Primary `Review` & `Week` tabs: 24h Day Rhythm Strip, Planned vs Actual comparison bars, SVG Category Donut + share bars, Block-by-Block Log, Custom Category Manager, Day Reflection Journal sync, 7-Day Chart + 28-Day Heatmap)
  - `src/components/timeblocking/TimeBlockingView.tsx` (Modular 4-tab coordinator: `'today' | 'timeline' | 'review' | 'week'`, real `FocusSessionModal` elapsed minutes wiring, overlap-safe Unplanned Time sheet, Detailed Check-In sheet, Evening Shutdown summary, Schedule Settings + JSON Import/Export)
  - `src/components/timeblocking/FocusSessionModal.tsx` (Live elapsed-seconds timer with editable Finish actual minutes)
  - `src/utils/timeBlockingEngine.ts` (Includes `AppState.userSettings.timeBlockingSettings` bidirectional persistence)
  - `src/utils/timeBlockingAnalytics.ts` (Pure unit-tested analytics engine for Planned vs Actual, overlap-safe unplanned subtraction, waking-hour segments, weekly/28-day rollups, and cross-app Idea Pull)
  - `src/utils/dayTimelineHelpers.ts`, `src/utils/weekAgendaHelpers.ts`
- **Feynman Recall & Wisdom Learning**:
  - `src/screens/LearnScreen.tsx` & `src/components/recall/BetaFeynmanLoop.tsx` (with text + spoken/Web Speech recall modality)
  - `src/components/knowledge/ThingsILearnedView.tsx` (stray `"Test Alarm Pop-Up"` removed, semantic `<button>` flashcard, 44px controls, `"Feynman Loop"` jump)
  - `src/components/reading/ActiveRecallDeck.tsx`
  - `src/utils/spacedRepetitionEngine.ts`
- **Mind Map**:
  - `src/components/pillars/GlobalMindMapTree.tsx` (`collapsedNodeIds` seeded from `node.collapsed`, `O(1)` coordinate map, keyboard pan/zoom, `>= 44px` controls, zero `animate-pulse`)
  - `src/components/pillars/VirtualizedOrbitalCanvas.tsx` (render-loop `setRenderedCount` eliminated via ref DOM telemetry, zero `animate-pulse`)
  - `src/screens/GrowthScreen.tsx` (`'systems' | 'outline' | 'mindmap' | 'recall' | 'things_learned'`, live `doneToday/total` count replacing fake `78%`, inline delete confirm replacing `window.confirm`, dead pillar filter removed)
- **Today Screen**:
  - `src/screens/TodayScreen.tsx` (`selectTodayLayers` `stateHeadline`/`stateSubcopy`, synchronized `systemCondition` with `TodaysSystemCard`, explicit Layer 1 empty-state CTA, semantic `<button>` reminder cues, 44px Exit MVD, Layer 3 Mind Map shortcut)
  - `src/components/systems/TodaysSystemCard.tsx`
  - `src/utils/systemSelectors.ts`
- **Layout System**:
  - `src/App.tsx` (responsive `max-w-5xl`, `animate-fade-in` toast)
  - `src/styles/designTokens.ts` (`DENSITY_SETTINGS.compact.minTouchSize` >= 44px)
  - `src/components/HeaderBar.tsx`, `src/components/BottomNav.tsx` (highlights Systems across `systems`, `mindmap`, `things_learned`), `src/index.css`

## 3. Canonical Sources of Truth
- **Habits / Skills / Mind Map Hierarchy / Practices**: `state.nodes` (`NodeItem[]`, root pillars have `p === '0'`).
- **Habit / Practice Completions**: `state.ev` (`EventRecord[]`: `{ t, d, n, c, x }`). Never duplicate when displaying inside Systems, Today, or Time Blocking.
- **Time Blocks**: `state.timeBlocks` (`TimeBlockTask[]`) synchronized bidirectionally with `state.connectedTimeBlocks` (`ConnectedTimeBlock[]`) via `syncTimeBlockingToAppState` / `syncTimeBlockingFromAppState`.
- **Recall / Learning Items**: `state.learnStack` (`LearnItem[]`), `state.learnedItems` (`LearnedItem[]`), plus additive optional `state.recallAttempts` (`RecallAttempt[]`) for the guided Feynman Recall history.
- **Life Systems**: `state.systems` (`LifeSystem[]`) normalized via `normalizeLifeSystem`.
- **Reminders & Alarms**: `state.rm`, `state.advancedReminders`, `state.multiDayAlarms` — **READ-ONLY** outside reminder settings/modals.

## 4. Persistence & Migration Version
- `STORAGE_VERSION = 23` in `src/services/storagePersistence.ts`.
- Dual-layer hardware persistence: Layer 1 IndexedDB (`SelfCareHeroHardwareDB`) + Layer 2 Capacitor Preferences / `localStorage` mirror with >3.5MB base64 data-URI stripping and `exportBackup`/`importBackup` full-state `chk_*` checksum + `media://` portability (`backupMediaPortability.ts`).
- `ensureCompleteSchema` runs sequential idempotent migrations `migrateToV20` -> `migrateToV21` -> `migrateToV22` -> `migrateToV23`, then normalizes extensions (`systems`, `recallAttempts`).

## 5. Protected Alarm & Native Files (Checksummed Baseline)
- `src/services/nativeReminderBridge.ts` — **UNTOUCHED**
- `src/services/NativeAlarmBridge.ts` — **UNTOUCHED**
- `src/utils/adaptiveReminderEngine.ts` — **UNTOUCHED**
- `src/services/mediaStore.ts` — **UNTOUCHED**
- `src/components/reminders/AdaptiveReminderCenterModal.tsx` — **UNTOUCHED**
- `src/components/reminders/HighPriorityAlarmModal.tsx` — **UNTOUCHED**
- `src/components/reminders/MultiDayAlarmManager.tsx` — **UNTOUCHED**
- `native/` (all Kotlin/Android files) — **UNTOUCHED**

## 6. Performance & UX Hotspots Remediated
1. Deleted orphaned 814-line `BetaAgendaView.tsx`; only `BetaTimeBlockAgenda.tsx` remains.
2. `VirtualizedOrbitalCanvas.tsx` no longer calls `setRenderedCount` inside `renderCanvas()` (uses DOM ref cleanly).
3. `GlobalMindMapTree.tsx` uses `O(1)` coordinate lookup Map, seeds `collapsedNodeIds` from `node.collapsed`, supports keyboard pan/zoom (`Arrows`, `+`/`-`, `0`), removes `animate-pulse`, and maintains `>= 44px` touch targets.
4. `TodayScreen.tsx` wires live `stateHeadline`/`stateSubcopy`, synchronizes `systemCondition` with `TodaysSystemCard`, exposes explicit empty-state CTA, fixes clickable `<div>` reminder cues, includes Mind Map in Layer 3 Quick Access, and removes fake `block_sample_*`/`rem_sample` placeholders.
5. `GrowthScreen.tsx` replaces hardcoded `"78%"` / `"Balanced"` with real practice counts, replaces `window.confirm` with inline two-step confirmation, removes broken dead pillar filter buttons above `<GlobalMindMapTree />`, and uses semantic CSS design tokens instead of hardcoded dark hex styles.
6. `ThingsILearnedView.tsx` removes `"Test Alarm Pop-Up"`, adds a `"Feynman Loop"` jump, converts flashcard cards to `<button type="button">`, and meets `>= 44px` targets.
7. `TimeBlockingView.tsx` & `GoogleCalendarTimeGrid.tsx` remove all leftover `animate-ping`/`animate-pulse` dots and meet `>= 44px` targets.
8. `BetaFeynmanLoop.tsx` adds explicit `"Write brief note"` vs `"Spoke aloud"` (`'text' | 'voice'`) modality plus optional browser Web Speech dictation.

## 7. Implementation Sequence & Alarm Guarantee
- **Alarm Impact: NONE.** Verified by `npm run verify:alarm-lock` and headless Chromium Playwright QA (`1440x900`, `768x1024`, `390x844`, `320x568` across Light & Dark modes, 0 console/page errors).
