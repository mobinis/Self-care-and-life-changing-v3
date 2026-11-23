# BloomQuest Beta Redesign — Pre-Edit Audit (Phase 0)

Date: 2026-11-22
Status: Phases 1-4 + Phone-First & Enforcement Pass Verified

## 1. Repository & Branch State
- Workspace root: `/app/applet` (no `.git` directory present in container: `NO_GIT`; synced through AI Studio GitHub integration `mobinis/Self-care-and-life-changing-v3`).
- Baseline & Enforcement checks verified:
  - Phase 0 baseline: `npm test`: **239/239 passing** across 32 suites (`0 failed`).
  - Phase 1–4 + Phone Enforcement: protected alarm lock enforced by `npm run verify:alarm-lock` (`scripts/verify-alarm-lock.mjs`) & `.github/workflows/web.yml`; full suite runs `beta-feynman-recall.test.ts`, `beta-phase3-4.test.ts`, and `beta-redesign-enforcement.test.ts`.
  - `npx tsc --noEmit` & `npm run build`: verified cleanly.

## 2. Exact Files Found per Feature
- **Time Blocking**:
  - `src/components/timeblocking/TimeBlockingView.tsx` (5,133 lines; currently defaults to `activeTab = 'hourly'`, `daySubView = 'grid'`)
  - `src/components/timeblocking/GoogleCalendarTimeGrid.tsx`
  - `src/components/timeblocking/FocusSessionModal.tsx`
  - `src/utils/timeBlockingEngine.ts`
  - `src/utils/dayTimelineHelpers.ts`, `src/utils/weekAgendaHelpers.ts`
- **Feynman Recall & Wisdom Learning**:
  - `src/screens/LearnScreen.tsx` (`state.learnStack`, simple 3-rating teach-back modal)
  - `src/components/knowledge/ThingsILearnedView.tsx` (`state.learnedItems`, SM-2 flashcard deck + stray "Test Alarm Pop-Up" button)
  - `src/components/reading/ActiveRecallDeck.tsx`
  - `src/utils/spacedRepetitionEngine.ts`
- **Mind Map**:
  - `src/components/pillars/GlobalMindMapTree.tsx` (1,341 lines; currently defaults to `viewMode = 'canvas'`)
  - `src/components/pillars/VirtualizedOrbitalCanvas.tsx` (434 lines)
  - `src/screens/GrowthScreen.tsx` (manages `outline` / `mindmap` / `systems` / `recall` / `things_learned` tabs)
- **Today Screen**:
  - `src/screens/TodayScreen.tsx` (1,215 lines; includes `TodaysSystemCard`, orange Daily Focus hero, Quick Access, Today's Agenda with hardcoded `block_sample_1..4` fallback, Next Up with `rem_sample` fallback, Future Horizons, Daily Habits, Growth Snapshot, Daily Wisdom, Progression Lab, Ritual button)
  - `src/components/systems/TodaysSystemCard.tsx`
  - `src/utils/systemSelectors.ts`
- **Layout System**:
  - `src/App.tsx` (wraps `<main>` in `max-w-2xl`)
  - `src/styles/designTokens.ts` (`DENSITY_SETTINGS.compact.minTouchSize` currently `min-h-[40px] min-w-[40px]`)
  - `src/components/HeaderBar.tsx`, `src/components/BottomNav.tsx`, `src/index.css`

## 3. Canonical Sources of Truth
- **Habits / Skills / Mind Map Hierarchy / Practices**: `state.nodes` (`NodeItem[]`, root pillars have `p === '0'`).
- **Habit / Practice Completions**: `state.ev` (`EventRecord[]`: `{ t, d, n, c, x }`). Never duplicate when displaying inside Systems, Today, or Time Blocking.
- **Time Blocks**: `state.timeBlocks` (`TimeBlockTask[]`) synchronized bidirectionally with `state.connectedTimeBlocks` (`ConnectedTimeBlock[]`) via `syncTimeBlockingToAppState` / `syncTimeBlockingFromAppState`.
- **Recall / Learning Items**: `state.learnStack` (`LearnItem[]`), `state.learnedItems` (`LearnedItem[]`), plus additive optional `state.recallAttempts` (`RecallAttempt[]`) for the guided Feynman Recall history.
- **Life Systems**: `state.systems` (`LifeSystem[]`) normalized via `normalizeLifeSystem`.
- **Reminders & Alarms**: `state.rm`, `state.advancedReminders`, `state.multiDayAlarms` — **READ-ONLY** outside reminder settings/modals.

## 4. Persistence & Migration Version
- `STORAGE_VERSION = 23` in `src/services/storagePersistence.ts`.
- Dual-layer hardware persistence: Layer 1 IndexedDB (`SelfCareHeroHardwareDB`) + Layer 2 Capacitor Preferences / `localStorage` mirror with >3.5MB base64 data-URI stripping and `exportBackup`/`importBackup` integrity checksum.
- `ensureCompleteSchema` runs sequential idempotent migrations `migrateToV20` -> `migrateToV21` -> `migrateToV22` -> `migrateToV23`, then normalizes extensions (`systems`).

## 5. Protected Alarm & Native Files (Checksummed Baseline)
- `src/services/nativeReminderBridge.ts` (`sha256: a2793791...`) — **UNTOUCHED**
- `src/services/NativeAlarmBridge.ts` (`sha256: e7036344...`) — **UNTOUCHED**
- `src/utils/adaptiveReminderEngine.ts` (`sha256: fa8f073a...`) — **UNTOUCHED**
- `src/services/mediaStore.ts` (`sha256: 1b58c1ab...`) — **UNTOUCHED**
- `src/components/reminders/AdaptiveReminderCenterModal.tsx` (`sha256: 7b35affb...`) — **UNTOUCHED**
- `src/components/reminders/HighPriorityAlarmModal.tsx` (`sha256: 37f07bee...`) — **UNTOUCHED**
- `src/components/reminders/MultiDayAlarmManager.tsx` (`sha256: 969aba5b...`) — **UNTOUCHED**
- `native/` (all Kotlin/Android files) — **UNTOUCHED**

## 6. Performance & UX Hotspots Identified
1. `VirtualizedOrbitalCanvas.tsx:240` calls `setRenderedCount(rendered)` inside `renderCanvas()`, causing an extra React re-render on every canvas draw!
2. `GlobalMindMapTree.tsx` performs `.find()` inside radial layout loops and defaults mobile users into a fixed `650px` canvas (`viewMode = 'canvas'`) rather than an outline editor.
3. `TodayScreen.tsx` substitutes fake hardcoded data (`block_sample_1..4`, `rem_sample`) when real blocks/reminders are absent, shows two competing hero blocks (orange Daily Focus + `TodaysSystemCard`), uses `animate-pulse`/`animate-ping` dots, and crowds 10+ equal-weight cards.
4. `App.tsx:222` locks desktop viewports (`1440px`) into `max-w-2xl`.
5. `DENSITY_SETTINGS.compact` sets `min-h-[40px] min-w-[40px]` (< 44px touch target floor).
6. `TimeBlockingView.tsx` defaults to a dense calendar grid rather than a calm Today Agenda with 5/15/25/45/60m quick-add and non-cascading missed-block choices.

## 7. Implementation Sequence & Alarm Guarantee
- Phase 1 (Relief): Pure Beta view models (`betaViewModels.ts`), backward-compatible optional fields, Layout container/44px touch fix, Agenda-first Time Blocking (`BetaAgendaView.tsx`), Mind Map Outline (`MindMapOutlineView.tsx`), Layered Today (`TodayScreen.tsx`).
- Phase 2 (Feynman Recall Loop): Pure `feynmanEngine.ts` (18 prompt modes, confidence vs correctness separation, honest reference/reflection feedback, 5 simple spaced review choices), `FeynmanGuidedLoop.tsx`, wired into `LearnScreen` + Today Layer 2 + `ThingsILearnedView`.
- Phase 3 (Visual Depth): Secondary Day Timeline improvements & fixed/accessible auto-laid-out Mind Map canvas (`Fit to view`, `Center selection`, keyboard pan/zoom, zero `setState` in render).
- Phase 4 (Hardening): Comprehensive unit tests (`tests/beta-redesign.test.ts`), real Chromium Playwright verification (Desktop 1440, Tablet 768, Phone 390 & 320, Light & Dark modes, workflows), protected file checksum verification, final build + lint + test.
- **Alarm Impact: NONE.**
