# BloomQuest Beta Redesign — Architectural Decisions

1. **Compatibility Adapters & Additive Optional Schema Fields**:
   - Keep `STORAGE_VERSION = 23` intact with sequential migrations (`v20..v23`) untouched and extend `ensureCompleteSchema` deterministically to initialize `state.recallAttempts = state.recallAttempts || []` and tolerate optional Beta fields on `TimeBlockTask` (`energy`, `linkedReminderId`, `linkedSystemId`, `status`) and `NodeItem` (`collapsed`, `linkedEntityId`).
   - Why: Old backups and existing 239 unit tests remain 100% compatible with zero destructive schema rewrites.

2. **Agenda-First Time Blocking Over `state.timeBlocks` + `timeBlockingEngine.ts`**:
   - Introduce `BetaAgendaView` as the default `daySubView` (`'agenda'`) inside `TimeBlockingView.tsx`, keeping existing `grid` (Timeline), `phone-stream`, `phone-stack`, `cards`, `calendar` (Week), `heatmap`, and `categories` accessible as secondary tabs.
   - Non-cascading missed-block handling: Rescheduling a missed block later today or tomorrow updates only that block (`date` / `scheduledTime` / `outcome`), never shifting later blocks or deleting completion history.

3. **Pure View Models (`src/utils/betaViewModels.ts`)**:
   - `buildTimeBlockAgendaViewModel`, `selectTodayLayers`, and Mind Map pure tree selectors (`buildMindMapTree`, `searchMindMapNodes`, `countSubtreeDescendants`, `reorderMindMapSibling`) take `AppState` and explicit local calendar date (`YYYY-MM-DD`) + current minute-of-day without mutating state, localStorage, or reminders.
   - `TodayScreen` stops inventing `block_sample_*` or `rem_sample` fake items when real records are absent; empty states guide cleanly to real actions.

4. **Feynman Recall Loop (`src/utils/feynmanEngine.ts` & `RecallAttempt`)**:
   - Provide 6 recommended modes first (`definition`, `explain_simply`, `why`, `how`, `example`, `non_example`) and 12 additional modes behind a "More modes" disclosure (18 total modes).
   - Separate Confidence (`1..5`) strictly from correctness; never compute fake mastery percentages; label topics without a saved reference as `"Reflection prompt (no reference saved)"`.
   - Offer 5 humane adjustable review intervals (`soon`, `tomorrow`, `few_days`, `next_week`, `later`) computed in local calendar dates (`DateUtils.addDays`), never touching alarms/notifications.

5. **Mind Map Outline-First + Bug-Free Map View**:
   - `state.nodes` remains the canonical tree (`p === '0'` pillars and their descendants).
   - Outline mode is the default editable tree (especially on mobile) with create root/branch, add child, inline rename, note editing, Up/Down sibling reorder, collapse/expand, search & focus, subtree delete count warning, undo/redo history, and non-duplicating links to Life Systems / Feynman items.
   - Fix `VirtualizedOrbitalCanvas.tsx` by removing `setRenderedCount` from inside `renderCanvas()`, updating DOM telemetry via ref cleanly without React re-render churn, and adding `Fit to view`, `Center selection`, and keyboard pan/zoom controls in `GlobalMindMapTree.tsx`.

6. **Calm Editorial Layout & Zero-Slop Rules**:
   - Enforce `>= 44px` minimum touch targets even in `DENSITY_SETTINGS.compact`.
   - Expand main container (`max-w-5xl`) for tablet/desktop breathing room while keeping inner reading/editing columns focused (`max-w-3xl` / optional split columns) and ensuring 320px single-column safety with zero horizontal overflow.
   - Remove decorative pulsing status dots (`animate-pulse` / `animate-ping`) and competing duplicate Today hero cards; remove the stray `Test Alarm Pop-Up` button from `ThingsILearnedView.tsx` (alarm tests stay strictly inside Reminders/Settings).
