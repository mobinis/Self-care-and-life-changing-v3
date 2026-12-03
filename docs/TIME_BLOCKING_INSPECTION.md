# Time Blocking Source Inspection & Slice 1 Scope (Q1–Q10)

Inspected Date: 2026-12-03  
Official Native App: `native/` (`io.github.mobinis.cairn`, `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`)  
Web Preview Surface: `src/` (`STORAGE_VERSION = 23`, kept strictly in parity with `native/`)

---

## 1. Evidence-Based Answers to Decision Questions (Q1–Q10)

1. **Q1 — What entity types and fields currently store planned time blocks and actual logs?**
   - `TimeBlockTask` in `native/app/src/main/java/com/selfcarehero/nativeapp/domain/Models.kt` (and `src/types/index.ts`) stores `id`, `title`, `category`, `estimatedDurationMinutes`, `actualDurationMinutes`, `scheduledTime`, `plannedEndTime`, `date`, `inTimeline`, `status`, `outcome`, `actualStartTime`, `actualActivity`, `actualNotes`, `contextReason`, `checkInStatus`, `linkedSystemId`, `linkedPracticeId`, `linkedReminderId`, `reminderEnabled`, `hardAlarmEnabled`, `tags`, and `consecutiveGroupId`.
   - `UnplannedTimeLog` stores `id`, `date`, `startTime`, `endTime`, `durationMinutes`, `title`, `category`, `notes`, and `hasConflictWithPlanned`.
   - `TimeBlockingDaySession` stores `date`, `wholeSessionNote`, `journalEntryId`, and `updatedAt`.

2. **Q2 — Where is Time Blocking persisted locally, and is any schema migration needed for Slice 1?**
   - `SanctuaryRepository.kt` persists encrypted `AppState` (JSON) inside Room v4 `state_vault` (`AppDatabase.kt`, `version = 4`, schemas `2.json`–`4.json` under `native/app/schemas/`), plus `SettingsDataStore.kt` for UI/sound/low-energy preferences.
   - **Slice 1 Verdict:** `NO_MIGRATION_REQUIRED`. Slice 1 (`Now | Plan | Review` IA & current-day clarity) operates entirely via pure derivation over existing `TimeBlockTask`, `UnplannedTimeLog`, `TimeBlockingDaySession`, `TimeBlockingSettings`, and `AppState` fields. `Models.kt`, Room v4, `SettingsDataStore.kt`, and `PinSecurityAndBackupEngine.kt` stay 100% untouched.

3. **Q3 — What domain engines already exist for lifecycle and analytics?**
   - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/TimeBlockLifecycleEngine.kt` (pure Kotlin, 0 Android imports) already computes 6 `CanonicalBlockState` values (`SCHEDULED`, `ACTIVE`, `COMPLETED`, `SKIPPED`, `MISSED`, `UNSCHEDULED`), hierarchical day timeline (`focalBlock`, `upNextAfterFocal`, `recoveryBlocks`, `timelinePeriods`, `unscheduledBlocks`, `archiveBlocks`), non-cascading transitions (`startTimeBlock`, `pauseTimeBlock`, `resumeTimeBlock`, `completeOrReopenTimeBlock`, `skipTimeBlock`, `rescheduleTimeBlock`), and next free slots.
   - `TimeBlockingEngine.kt` and `TimeBlockingAnalytics.kt` compute overlap-safe `DayTimeSpentOverview`, 24h `AllocationSegment`s, `WeeklyTimeOverview`, `CognitiveLoad`, and `CrossAppBlockIdea`s.

4. **Q4 — What ViewModel actions already mutate Time Blocking state safely?**
   - `SanctuaryViewModel.kt` already exposes `quickCreateTimeBlock`, `saveTimeBlock`, `deleteTimeBlock`, `startTimeBlock`, `pauseTimeBlock`, `resumeTimeBlock`, `toggleCompleteTimeBlock`, `skipTimeBlock`, `rescheduleTimeBlock`, `completeTimeBlockWithCheckIn`, `logUnplannedTime`, `splitConsecutiveRange`, `performDailyShutdown`, `syncWholeSessionDayNote`, `updateTimeBlockingSettings`, and category mutations (`addCustomCategory`, `renameCustomCategory`, `archiveCustomCategory`). No new ViewModel/persistence signatures are needed for Slice 1.

5. **Q5 — How does the existing UI organize Time Blocking on Native Android and Web?**
   - Previously, both `TimeBlockingScreen.kt` and `src/components/timeblocking/TimeBlockingView.tsx` exposed **4** top-level tabs (`Today | Timeline | Review | Week`) plus a dense header card containing 4 metric pills, 6 action buttons in a `FlowRow`, and a permanently visible horizontal category chip strip.
   - In `TimeBlockingReviewAndWeek.kt`, the focal card surfaced up to 6 competing buttons (`Start/Complete`, `Pause`, `Timer`, `Skip`, `+30m`, `Edit`), and `CanonicalStatePill` rendered `MISSED` in `CairnTimeAlertRed`.

6. **Q6 — How does Slice 1 reorganize the Information Architecture without breaking existing features?**
   - Consolidate into **`Now | Plan | Review`** (`TimeBlockingMode` in `TimeBlockLifecycleEngine.kt`):
     - **`Now`**: Current-day execution — calm focal status card (`state` -> `planned vs elapsed` readout -> `title` -> **ONE primary action** -> quiet secondary actions + `"Details & options"` disclosure -> `"Log past time"`), calm 3-choice warm-amber recovery shelf, compact upcoming agenda, and low-friction quick add.
     - **`Plan`**: Structured day schedule (`Morning` / `Afternoon` / `Evening` + clickable open gaps), `Flexible & Unscheduled` pool, collapsible Completed/Skipped Archive, `"Calendar Grid"` toggle (`GoogleCalendarGridCompose` + 3-Day / Month / Stream / Schedule), and Cross-App Pulled Ideas.
     - **`Review`**: Unified `"Day Summary" | "Week & 28-Day Patterns"` segmented toggle inside `Review`, starting with `"What Actually Happened"` (`Log past time` CTA + pending check-ins), 24h allocation strip, Planned vs Actual comparison, Category Donut + Block Variance, Tracking/Category settings, Day Reflection & Shutdown, and Weekly/28-day heatmap (`"Open Day in Now"`).

7. **Q7 — How are alarms, Direct Boot, notification channels, and foreground services protected?**
   - All alarm logic (`alarms/*`, `BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `NotificationChannels`, `SanctuaryRepository` alarm scheduling hooks) lives outside `TimeBlockingScreen.kt` / `TimeBlockingReviewAndWeek.kt` and receives zero edits in Slice 1. `CreateOrEditTimeBlockDialog` (`TimeBlockingModals.kt`) keeps existing optional notification and hard-alarm toggles untouched.

8. **Q8 — What visual and accessibility contracts apply to native Kotlin UI?**
   - Verified in `WholeAppPolishContractTest.kt`:
     - Zero `Color.White`, `Color.Black`, `Color(0x...)`, or `FontWeight.Black` outside `ui/theme/`.
     - `TimeBlockingScreen.kt` must preserve `MaterialTheme.colorScheme.onPrimary`, `luminance()`, and `48.dp` touch targets.
     - Mode tabs must expose `Role.Tab` and `selected` semantics; headings expose `heading()`; `MISSED` uses warm `CairnStatusWarn` instead of punitive `CairnTimeAlertRed`.

9. **Q9 — How is Web preview parity maintained without leaking deferred capabilities?**
   - `src/components/timeblocking/TimeBlockingView.tsx` aligns its tabs strictly to `'now' | 'plan' | 'review'` (moving `'week'` under `'review'` via `Day Summary` | `Week & 28-Day Patterns`, moving grid views under `'plan'`, and exposing `'Log past time'` on `'now'` using existing `UnplannedTimeLog` modal) — surfacing **zero** Slice 2–5 or Batch 8 features absent from `native/`.

10. **Q10 — Which features remain explicitly DEFERRED after Slice 1?**
    - **Time Blocking Slice 2** (dedicated Past-time logging sheet enhancements & overlap editor) — `DEFERRED`.
    - **Time Blocking Slice 3** (Future multi-day planning & flexible-window scheduling overhaul) — `DEFERRED`.
    - **Time Blocking Slice 4** (Live foreground work/rest timer with interruption & recovery counters) — `DEFERRED`.
    - **Time Blocking Slice 5** (Deep friction/outcome analytics & Growth loop integration) — `DEFERRED`.
    - **Batch 8** (`Transformation`, `Challenge`, `Learning`, `Exploration`, advanced multi-reminders, `.bloomplugin`) — `DEFERRED`.
