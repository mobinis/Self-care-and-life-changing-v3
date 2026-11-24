# BloomQuest Beta Redesign — Architectural Decisions

1. **Compatibility Adapters & Additive Optional Schema Fields**:
   - Keep `STORAGE_VERSION = 23` intact with sequential migrations (`v20..v23`) untouched and extend `ensureCompleteSchema` deterministically to initialize `state.recallAttempts = state.recallAttempts || []` and tolerate optional Beta fields on `TimeBlockTask` (`energy`, `linkedReminderId`, `linkedSystemId`, `status`) and `NodeItem` (`collapsed`, `linkedEntityId`).
   - Why: Old backups and existing 239 unit tests remain 100% compatible with zero destructive schema rewrites.

2. **4-Tab Time Blocking Overhaul (`Today`, `Timeline`, `Review`, `Week`) Over `state.timeBlocks` + `timeBlockingEngine.ts`**:
   - Consolidated 10+ overlapping sub-views (`phone-stream`, `phone-stack`, `cards`, `calendar`, standalone `heatmap`, `categories`, nested calendar modes) into **4 clear tabs**: `Today`, `Timeline`, `Review`, and `Week`.
   - Three user-selectable completion time-tracking modes (`'ask_minutes' | 'auto_planned' | 'timer'`) persisted inside `AppState.userSettings.timeBlockingSettings` via `syncTimeBlockingFromAppState` / `syncTimeBlockingToAppState` (since `sch_timeblocking_v1` in `localStorage` is cleared after sync).
   - Fixed live elapsed minute persistence from `FocusSessionModal` (`onSessionComplete` now forwards `(linkedBlockId, outcome, notes, finalMinutes)`), fixed completed-block `actualDurationMinutes` preservation when editing metadata, and restored Split Consecutive Block Builder, Custom Category Manager, Cross-App Idea Pull (`collectCrossAppBlockIdeas`), and overlap-safe Unplanned Time logging (`computeDayTimeSpentOverview`).
   - Removed the stray `"Test Alarm"` trigger from `TimeBlockingView` & `GoogleCalendarTimeGrid` to strictly enforce the alarm/reminder lock.
   - Non-cascading missed-block handling: Rescheduling a missed block later today or tomorrow updates only that block (`date` / `scheduledTime` / `outcome`), never shifting later blocks or deleting completion history.

3. **Pure View Models (`src/utils/betaViewModels.ts`)**:
   - `buildTimeBlockAgendaViewModel`, `selectTodayLayers`, and Mind Map pure tree selectors (`buildMindMapTree`, `findMatchingNodeIds`, `countNodeDescendants`, `reorderSiblingNodes`) take `AppState` and explicit local calendar date (`YYYY-MM-DD`) + current minute-of-day without mutating state, localStorage, or reminders.
   - `TodayScreen` synchronizes `systemCondition` with `selectTodayLayers`, surfaces explicit `stateHeadline`/`stateSubcopy` + Layer 1 empty state, and stops inventing `block_sample_*` or `rem_sample` fake items when real records are absent.

4. **Feynman Recall Loop (`src/utils/feynmanEngine.ts` & `RecallAttempt`)**:
   - Provide 6 recommended modes first (`definition`, `explain_simply`, `why`, `how`, `example`, `non_example`) and 12 additional modes behind a "More modes" disclosure (18 total modes), plus explicit `"Write brief note"` vs `"Spoke aloud"` (`'text' | 'voice'`) modality & optional browser speech dictation.
   - Separate Confidence (`1..5`) strictly from correctness; never compute fake mastery percentages; label topics without a saved reference as `"Reflection prompt (no reference saved)"`.
   - Offer 5 humane adjustable review intervals (`soon`, `tomorrow`, `few_days`, `next_week`, `later`) computed in local calendar dates (`DateUtils.addDays`), never touching alarms/notifications.

5. **Mind Map Outline-First + Bug-Free Map View**:
   - `state.nodes` remains the canonical tree (`p === '0'` pillars and their descendants).
   - Outline mode is the default editable tree (especially on mobile) with create root/branch, add child, inline rename, note editing, Up/Down sibling reorder, collapse/expand seeded from `node.collapsed`, search & focus, subtree delete count warning, undo/redo history, and non-duplicating links to Life Systems / Feynman items.
   - Fix `VirtualizedOrbitalCanvas.tsx` by removing `setRenderedCount` from inside `renderCanvas()` (DOM ref telemetry instead of React `setState` churn) and fix `GlobalMindMapTree.tsx` with `O(1)` coordinate lookup, keyboard pan/zoom (`Arrows`, `+`/`-`, `0`), and `>= 44px` controls.

6. **Calm Editorial Layout & Zero-Slop Rules**:
   - Enforce `>= 44px` minimum touch targets even in `DENSITY_SETTINGS.compact` and across `TodayScreen`, `GrowthScreen`, `ThingsILearnedView`, `GoogleCalendarTimeGrid`, and `GlobalMindMapTree`.
   - Expand main container (`max-w-5xl`) for tablet/desktop breathing room while keeping inner reading/editing columns focused (`max-w-3xl` / optional split columns) and ensuring 320px single-column safety with zero horizontal overflow.
   - Remove decorative pulsing status dots (`animate-pulse` / `animate-ping`), replace hardcoded `"78% Balanced"` in `GrowthScreen` with live computed practice counts, replace `window.confirm` with inline confirmation, remove dead pillar filters, and remove the stray `Test Alarm Pop-Up` button from `ThingsILearnedView.tsx`.

7. **Backup Integrity Verification & Portable `media://` Bundling Without Touching `mediaStore.ts`**:
   - Keep protected `src/services/mediaStore.ts` byte-for-byte untouched.
   - Implement `src/utils/backupMediaPortability.ts` to collect referenced `media://` assets during export (`createExportPayloadWithMedia` / `storagePersistence.exportBackupWithMedia`) and restore them back into `BloomQuestMediaDB` (or memory cache + ref remap in headless Node tests) during import.
   - Upgrade `validateBackupPayload` and `storagePersistence.importBackup` to verify `chk_*` full-state integrity checksums while retaining legacy `computeChecksum` compatibility for older exports.

8. **Automated Alarm Lock Guardrail & Phone-First Ergonomics**:
   - Enforce all 7 protected alarm/reminder/media SHA-256 checksums via `scripts/verify-alarm-lock.mjs` (`npm run verify:alarm-lock` and `.github/workflows/web.yml`).
   - Treat phone viewports (`320px` and `390px`) as first-class: bottom-sheet modals (`items-end sm:items-center`), single-row scrollable condition/date strips, collapsible `"More for today"` disclosure in `TodayScreen`, block editing + undo-delete + optional system/practice/read-only cue links in `BetaTimeBlockAgenda`, and `>= 44px` tap targets everywhere.

