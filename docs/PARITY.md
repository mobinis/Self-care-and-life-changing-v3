# Self-Care Hero (BloomQuest) — Native Rewrite Parity Checklist

**Source of Truth Audited:** `src/` (TypeScript/React v1.9.0 / Schema v23, 201 tests across 29 suites)  
**Target Stack:** Kotlin + Jetpack Compose (Material 3) + Room + DataStore + AlarmManager + WorkManager/SAFs in `native/`  
**Rule:** Tick `[x]` only after a feature/rule is ported to Kotlin and verified with tests or on-device checks.

---

## 1. Navigation & App Shell (`src/App.tsx`, `HeaderBar.tsx`, `BottomNav.tsx`, `ActionSheet.tsx`)

- [ ] **PIN App Lock Gate (`FullAppPinLock`)**: 4-digit keypad, SHA-256 PIN verification (`pinSecurity.ts`), lock on app launch / journal / urges / reviews.
- [ ] **Persistent Top Header (`HeaderBar.tsx`)**:
  - [ ] Level badge (`Lvl N`), Rank title, XP bar (`currentXp / 100`), Carrot Coins balance (`🪙`).
  - [ ] **MVD (Minimum Viable Day) Quick Toggle**: one-tap `MVD` / `MVD ON` toggle filtering Today essentials.
  - [ ] Adaptive Reminder Bell with unread/due badge count.
  - [ ] Settings gear trigger, Light/Dark theme toggle, More Utilities menu (Low Energy Mode, Breath Pacer, Offline AI Copilot, Export/Backup Hub, Variant Switcher).
- [ ] **4+1 Bottom Navigation (`BottomNav.tsx`)**:
  - [ ] `Home` (`today`)
  - [ ] `Time Block` (`timeblocking`)
  - [ ] Center Floating `+` Speed Dial (`ActionSheet.tsx` -> Universal Quick Add, Time Block, Log Workout, Reflect & Journal, Breath Pacer, Urge Surfing, AI Copilot, Reminders, Downloads Hub)
  - [ ] `Growth` (`growth`)
  - [ ] `Insights` (`insights`)
- [ ] **Global Overlays & Snackbars**: Toast banner, Offline Indicator, High-Priority Alarm Full-Screen Modal, Focus Session Timer Modal, Breath Pacer Modal (4-4-4-4 box breathing).
- [ ] **Android Native Ergonomics**: Predictive back handling, IME/keyboard insets, edge-to-edge system bars, haptic feedback (`soundHaptics.ts`), rotation & process-death state survival.

---

## 2. Screens & Features Inventory

### 2.1 Home / Today Screen (`src/screens/TodayScreen.tsx`)
- [ ] Daily Focus Summary Hero Card & Pillar Progress Rings (`learn`, `build`, `body`, `mind`, `care`, `faith`, custom pillars).
- [ ] **MVD Active Banner**: remaining essential count + 1-tap toggle off.
- [ ] **Low-Energy Mode Banner & Rest-Day Shield**: activates minimal essentials list; spend Rest-Day Token (`restDayTokens`) to protect streak.
- [ ] **Comeback Bonus Card**: awards bonus XP/coins after `missedDays` gap.
- [ ] **Daily Habit Checklist**: supports all 4 kinds (`check`, `count`, `quit`, `step` slider), weekday-specific goals (`weekdayGoals`), `routineTime` filter (`morning`, `afternoon`, `evening`, `anytime`), Edit Checklist modal (`EditDailyChecklistModal`), and quick Friction Log trigger (`FrictionLogModal`).
- [ ] **Today's Timeline Preview**: shows today's chronological time blocks with quick-complete & open Time Blocking.
- [ ] **Habit Contracts & Weekly Quests**: stake coins on multi-day contracts (`active`/`won`/`forfeited`); claim weekly quest rewards.
- [ ] **Active Routines Runner (`RoutinePlayerModal`)**: guided multi-step morning/focus/evening timers.
- [ ] **Due Spaced Repetition Cards**: surfaces due `learnedItems` (SM-2) and `rememorize` skill nodes.
- [ ] **Future Horizon Plans**: countdown cards with checklist items & advance reminder ladder.
- [ ] **Virtue Ledger (`VirtueLedgerCard`) & Good Deeds**.

### 2.2 Time Blocking (`src/components/timeblocking/TimeBlockingView.tsx`, `GoogleCalendarTimeGrid.tsx`, `FocusSessionModal.tsx`)
- [ ] Views: **Day Grid**, **Phone Stream**, **Phone Stack**, **Cards**, **Google Calendar Multi-Day Grid** (`day`, `3day`, `week`, `month`, `schedule`), **Heatmap**.
- [ ] **Strict Chronological Sorting**: sort by planned start timestamp (`scheduledTime` in minutes) everywhere, regardless of creation order (e.g. `12:30` before `12:45`).
- [ ] **Exact Time Picker Input**: fast single start-time selection + duration (instead of forcing range re-edits) + auto-fit next free slot (`findNextFreeSlot`).
- [ ] **System / Network Clock Sync Toggle**: live clock indicator + force re-sort.
- [ ] **Unscheduled Backlog Task Pool** + Ideas Drawer (pull from videos/books/journals).
- [ ] **Planned vs. Actual Separation (BQ-024)**:
  - [ ] Immutable planned schedule (`scheduledTime`, `plannedEndTime`, `estimatedDurationMinutes`, `notes`).
  - [ ] Independent actual record (`actualStartTime`, `actualEndTime`, `actualDurationMinutes`, `actualActivity`, `actualCategory`, `actualNotes`).
  - [ ] Computed variance (`actual - planned`).
- [ ] **Consecutive Block Range Split**: split a time range (e.g. `22:10–22:40`) into chained blocks (`10m` + `20m`), auto-recalculate when durations change.
- [ ] **Mandatory End-of-Block Accountability Check-in**: queued pending check-ins for finished blocks supporting outcomes (`completed`, `overran`, `partly_done`, `replaced`, `blocked`, `postponed`, `abandoned`, `not_started`, `skipped`, `interrupted`, `rescheduled`) + context reasons.
- [ ] **Per-Block Alarm Controls**: independent notification reminder toggle vs. Hard Alarm (`hardAlarmEnabled`) toggle.
- [ ] **Retrospective Unplanned Time Log**: log unplanned intervals with planned-block overlap detection (`checkUnplannedTimeOverlap`).
- [ ] **Custom Categories**: create custom category tags (`icon`, `name`, `hexColor`), rename, archive, and filter timeline by category.
- [ ] **Whole-Session Day Note -> Journal Sync**: bidirectional idempotent sync to `JournalEntry` (`timeBlockingSessionDate`).
- [ ] **Daily Shutdown Ritual**: summary focus score + rollover unfinished timeline tasks to tomorrow's pool.
- [ ] **Focus Session Timer (`FocusSessionModal`)**: live countdown/pomodoro session linked to block.

### 2.3 Growth Lab (`src/screens/GrowthScreen.tsx` + 10 All-Visible Hubs)
- [ ] **10-Hub Direct Grid** (all 10 tabs visible at once, no horizontal hiding):
  1. [ ] **Domains (`AllPillarsOverview` / `SkillsScreen`)**: root pillars, expand/collapse sub-skills/habits, reorder, archive, edit (`PillarEditorModal`, `SkillEditorModal`), Why Learn / Life Benefits / Target Deadline / Mastery Slider (0–10) / If-Then Anchor.
  2. [ ] **Roadmap (`FutureLearningView`)**: `RoadmapGoal` (planned/in_progress/paused/completed/archived, priorities) + hierarchical `RoadmapStep` checklists, tags, resource links, deadlines.
  3. [ ] **Mind Map (`GlobalMindMapTree` + `VirtualizedOrbitalCanvas`)**: lightweight 2D canvas radial/orbital map of pillars & skills with pan/zoom, viewport culling, and metadata drawer.
  4. [ ] **Calisthenics / Workout (`WorkoutHubView`, `WorkoutPlayerModal`, `BodyMuscleHeatmap`, `CustomExerciseModal`, `WorkoutTemplateModal`)**: exercise library, muscle pattern tags (`push`/`pull`/`legs`/`core`/`cardio`/`mobility`), interval pacer (`prep` -> `work` -> `rest` -> `complete`), sets/reps/kg logging, personal best tracking, SVG muscle heatmap.
  5. [ ] **Transformation Studio (`TransformationStudioView`, `DomainDetailModal`, `TransformationCycleModal`)**: 14 canonical domains (Appearance, Fitness, Posture, Nutrition, Sleep, Communication, Social Confidence, Emotional Wellbeing, Knowledge, Career, Finance, Lifestyle, Digital Presence, Values), baseline tracking (`measured` / `not_measured`), vision, linked goals/habits/skills/tasks, transformation cycles.
  6. [ ] **Progression Lab (`ProgressionLabView`, `TargetEditorModal`, `LogProgressModal`)**: measurable targets (`quantity`, `duration`, `frequency`, `reduction`, `milestone`, `consistency`), milestones, `ActivityRecord` unified logging, shared tags (`SharedTag`).
  7. [ ] **Feynman Recall (`LearnScreen`, `ThingsILearnedView`, `EditLearnedItemModal`, `ActiveRecallDeck`)**: `LearnItem` quick insights + `LearnedItem` knowledge cards with SM-2 spaced repetition grading (0–5) & mastery levels (`seedling` -> `mastered`).
  8. [ ] **Library (`BookLibraryScreen`, `VideoLibraryScreen`, `ReadingHubView`, `ReadingSessionModal`, `CustomBookModal`, `AddMasterclassModal`)**: books (`want_to_read`..`completed`, chapters, reading sessions, page speed PPM, quotes, ratings) & masterclass videos (favorites, play count, notes, linked domains/skills).
  9. [ ] **Explorations (`ExplorationHubView`)**: bucket list / "Things I Want To Do" (`idea`..`converted_to_goal`), research Q&A, checklists, cost/time estimates, 1-tap convert to task/goal.
  10. [ ] **Compounding (`LongTermCompoundingGoalsView`)**: `CompoundingMetric` cumulative history & hierarchical milestones.
- [ ] **Additional Integrated Hubs**:
  - [ ] **Digital Wellbeing (`DigitalWellbeingHubView`)**: monitored apps (`dailyCeilingMinutes`, `isDoomscrollRisk`), intentional vs unintentional `ScreenTimeSessionRecord`.
  - [ ] **Daily Impact & Relationships (`ImpactHubView`, `RelationshipContactModal`, `ImpactDeedModal`)**: kindness deeds, relationship check-in cadence tracking (`targetCadenceDays`).

### 2.4 Reflect & Journal (`src/screens/ReflectScreen.tsx`, `JournalScreen.tsx`)
- [ ] Daily Mood Check-in (0–4 scale: Sad, Low, Neutral, Good, Great), text entry, tags, Time-Blocking backlinks.
- [ ] **Weekly & Monthly Review Wizard (`ReviewWizardModal`, `ReviewHistoryList`)**: computed period summary (`ReviewPeriodSummary`: focus completion, habit consistency %, workouts, reading pages, screen time intentional %, avg mood), wins, friction tags, vitality rating (1–5), next period commitments, awards XP & coins.
- [ ] Optional PIN lock protection for Journal & Reviews.

### 2.5 Insights & Analytics (`src/screens/StatsScreen.tsx`, `VisualAnalyticsView.tsx`, `AnalyticsCharts.tsx`, `MultiHeatMapMatrix.tsx`, `PillarBalanceRadarChart.tsx`)
- [ ] Multi-horizon filtering (`7d`, `14d`, `30d`, `90d`, `all`).
- [ ] Weekly Insights (total XP, completions, Daily Three days, top skills hybrid score, dominant mood).
- [ ] Habit-to-Mood Correlations (`avgMoodDone` vs `avgMoodNotDone`, delta %).
- [ ] Pillar Balance Radar Chart & Energy Allocation breakdown (`high`, `medium`, `low`, `recovery`).
- [ ] Activity Heatmaps & Friction Pattern Analysis (`analyzeFrictionPatterns`).
- [ ] Planned vs. Actual Time Blocking execution analytics.

### 2.6 Urge Surfing & Recovery (`src/screens/UrgeSurfingScreen.tsx`, `BreathPacerModal.tsx`)
- [ ] Guided Urge Wave Logger: trigger, pre-intensity (1–10), somatic sensations multi-select, context tags, breath pacer / pause timer (`durationSeconds`), post-intensity, outcome (`SURFED`, `RESISTED`, `PARTIAL_LAPSE`, `FULL_LAPSE`), XP & coins reward.
- [ ] Anti-Goals Tracker (`cleanStreakDays`, slip logging, replacement action).
- [ ] Urge Analytics (`avgIntensityDrop`, `successRate`, top triggers & sensations).

### 2.7 Reminders, Alarms & Resilience (`AdaptiveReminderCenterModal.tsx`, `MultiDayAlarmManager.tsx`, `HighPriorityAlarmModal.tsx`, `FutureHorizonPlanningModal.tsx`, `FrictionLogModal.tsx`)
- [ ] **Delivery Modes**: `normal` (high-importance notification) vs. `hard` / `intrusive` (AlarmManager exact alarm + full-screen intent lockscreen `HardAlarmActivity`).
- [ ] Global Default Intensity (`defaultDeliveryMode`) + `allowHardAlarms` safety toggle + per-reminder override.
- [ ] **Multi-Day Alarms (`MultiDayAlarm`)**: multiple times per day, `intervalDays`, `daysOfWeek`, presets (`daily`/`weekdays`/`weekends`/`custom`), custom sound URI, vibration pattern (`none`/`subtle`/`pulse`/`sos`/`continuous`), snooze duration.
- [ ] **Legacy / Quick Alerts (`AlertItem`)**: `custom`, `medicine` (pill count & low threshold alert), `prayer`, `skill`, chained offsets.
- [ ] **Adaptive Reminders Engine**: scans due routines, targets, relationship check-ins, circadian screen curfew & caffeine cutoff, learning items, roadmap steps; respects **Quiet Hours** (`quietHoursStart`–`quietHoursEnd` & `QuietHourSchedule` by day/alert level).
- [ ] **Future Horizon Planning (`FutureHorizonPlan`)**: multi-tier advance reminder offsets (`months`, `weeks`, `days`, `hours`), checklists, notes.
- [ ] **Friction Log (`FrictionLogEntry`)**: zero-judgment capture of why a task/alarm was missed or snoozed (11 structured `FrictionReason` values + notes).
- [ ] **Permission & Diagnostic Cockpit**: live status + 1-tap Settings deep links for Notifications (`POST_NOTIFICATIONS`), Exact Alarms (`SCHEDULE_EXACT_ALARM`), Full-Screen Intent (`USE_FULL_SCREEN_INTENT`), Battery optimization guidance.

### 2.8 Settings, Theme, Gamification & Backup (`src/screens/SettingsScreen.tsx`, `ThemePersonalizationManager.tsx`, `DataSafeguardsHub.tsx`, `RewardShop`)
- [ ] Profile & Identity Compass editor (`userSettings.name`, `identityCompass.coreStatement`, `sprintGoal.title`, `circadianConfig`).
- [ ] MVD Essentials Checklist selector.
- [ ] Light/Dark theme + 5 style presets (`modern_glass`, `clean_minimal`, `material_sanctuary`, `deep_editorial`, `compact_productivity`), layout density, custom accent color, border radius factor, reduced motion, sound tune, haptics toggle.
- [ ] PIN Lock configuration (enable/change/disable PIN + per-module locks: app launch, journal, urges, reviews).
- [ ] Reward Shop (spend Carrot Coins on rewards & Rest-Day Shield Tokens).
- [ ] Clear Demo/Placeholder Time Blocks action & safe Factory Reset (`"RESET"` confirmation + pre-reset safety backup).
- [ ] JSON Backup Export & Import with deterministic checksum verification & side-by-side entity inventory diff (`backupRestore.ts`).
- [ ] Home Screen Widget (`SelfCareWidgetProvider` -> native daily habit toggle & progress).
- [ ] Universal Quick Add (`UniversalQuickAddModal`): 1-tap create Task, Time Block (with custom category), Goal, Habit, Skill, or Exploration.

---

## 3. Core Business Rules & Equations (Must Port Exact Math)

- [ ] **XP & Leveling (`src/context/AppContext.tsx:872`)**:
  - `totalXp = sum(ev[].x)`
  - `level = floor(totalXp / 100) + 1`
  - `currentXp = totalXp % 100`
  - `neededXp = 100`
  - Level-up chime + toast when crossing a 100-XP boundary.
- [ ] **Rank Titles**: rank lookup array indexed by `min(level - 1, rankTitles.length - 1)`.
- [ ] **Daily Three Streak (`dailyThreeStreak`)**: increments when >= 3 distinct habits/skills completed in a day; Rest-Day tokens (`usedRestDays`) preserve streak across missed days.
- [ ] **SM-2 Spaced Repetition (`src/utils/sm2Algorithm.ts`, `spacedRepetitionEngine.ts`)**:
  - Recall grade `< 3`: `repetitions = 0`, `intervalDays = 1`.
  - Recall grade `>= 3`: `repetitions == 0 -> intervalDays = 1`, `repetitions == 1 -> intervalDays = 6`, else `round(intervalDays * easeFactor)`.
  - Ease factor: `max(1.3, ef + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))`.
  - Covered by: `tests/regression-baseline.test.ts`, `tests/bq-032-things-i-learned-sm2.test.ts`.
- [ ] **Time Blocking Math (`src/utils/timeBlockingEngine.ts`)**:
  - Minute parsing (`HH:mm` -> `h * 60 + m`) & strict chronological sort (`sortTimeBlockTasksChronologically`).
  - Planned vs Actual delta: `actualMinutes - plannedMinutes`.
  - Unplanned overlap check (`checkUnplannedTimeOverlap`).
  - Consecutive block series chaining & cascade recalculation (`createConsecutiveBlockSeries`, `recalculateConsecutiveBlockSeries`).
  - Covered by: `tests/bq-024`, `tests/bq-026`, `tests/bq-027`, `tests/bq-031`.
- [ ] **Adaptive Reminders & Advance Horizon Math (`adaptiveReminderEngine.ts`, `horizonPlanningEngine.ts`)**:
  - Overnight & daytime quiet-hours evaluation (`isWithinQuietHours`).
  - Exact local date/time parsing without UTC drift (`parseLocalDateTime`).
  - Advance offset subtraction preserving month-end boundaries (`calculateAdvanceReminderTimestamp`).
  - Covered by: `tests/bq-029`, `tests/bq-v5-future-planning-friction.test.ts`, `tests/bq-v5-hard-reminders-security.test.ts`.
- [ ] **Backup Integrity & Inventory Diff (`backupRestore.ts`, `storagePersistence.ts`)**:
  - Deterministic FNV-1a checksum (`computeDeterministicChecksum`, `'chk_' + unsignedHex`).
  - Covered by: `tests/bq-020-021`, `tests/bq-milestones-13-14.test.ts`, `tests/bq-028`, `tests/bq-032`.
- [ ] **PIN Security (`pinSecurity.ts`)**:
  - Web Crypto / SHA-256 salted or hashed PIN verification (`verifyPin`).

---

## 4. Complete Stored Schema Fields (`AppState`, Schema v23)

All fields in `src/types/index.ts` -> Room tables + DataStore / JSON export adapter:
- [ ] Metadata & Identity: `v` (23), `lastVisitDate`, `userSettings`, `identityCompass`, `sprintGoal`, `activeSprint`, `isDarkMode`, `themePersonalization`
- [ ] Habits & Skills Graph: `nodes[]` (`NodeItem`), `ev[]` (`EventRecord`), `habitStacks[]`, `activeMomentumHabitId`, `routines[]`, `habitContracts[]`, `antiGoals[]`, `virtueRecords[]`
- [ ] Resilience & Gamification: `coins`, `penaltyVaultCoins`, `dailyThreeStreak`, `restDayTokens`, `usedRestDays[]`, `comebackBonus`, `lowEnergyMode`, `lowEnergyEssentialIds[]`, `mvdModeEnabled`, `mvdEssentialTaskIds[]`, `rewardShop[]`, `weeklyQuests[]`, `frictionLogs[]`
- [ ] Time Blocking & Planning: `timeBlocks[]`, `unplannedTimeLogs[]`, `timeBlockingDaySessions`, `customCategories[]`, `activeTimeBlockingViewStyle`, `futureHorizonPlans[]`
- [ ] Interconnected Growth Graph: `connectedDomains[]`, `connectedGoals[]`, `connectedTasks[]`, `connectedTimeBlocks[]`, `transformationCycles[]`, `progressEvents[]`
- [ ] Roadmaps, Targets & Logs: `roadmapGoals[]`, `roadmapSteps[]`, `roadmapTags[]`, `measurableTargets[]`, `activityRecords[]`, `sharedTags[]`, `compoundingMetrics[]`, `hierarchicalMilestones[]`, `explorationItems[]`
- [ ] Knowledge, Books, Videos & Workouts: `learnStack[]`, `learnedItems[]`, `st[]`, `activeRecallPrompts[]`, `videoResources[]`, `bookResources[]`, `readingSessions[]`, `exerciseLibrary[]`, `workoutTemplates[]`, `workoutSessions[]`, `workoutTimerConfig`
- [ ] Reflection, Urges, Wellbeing & Impact: `jr[]`, `goodDeeds[]`, `urges[]`, `weeklyReviews[]`, `screenTimeSessions[]`, `screenTimeApps[]`, `impactDeeds[]`, `relationshipContacts[]`
- [ ] Reminders & Alarms: `rm[]`, `multiDayAlarms[]`, `advancedReminders[]`, `quietHourSchedules[]`, `adaptiveReminderSettings`, `circadianConfig`
- [ ] Security, Backups & AI History: `pinLockEnabled`, `pinHash`, `lockJournal`, `lockUrges`, `lockAppLaunch`, `lockReviews`, `snapshots[]`, `autoBackupLogs[]`, `lastAutoBackupCheck`, `aiChatHistory[]`, `selectedAiModelId`, `downloadedAiModelIds[]`

---

## 5. Existing Automated Test Baseline (201 Tests / 29 Suites)

Port to Kotlin `native/app/src/test/` in Chunk 2:
- [ ] `regression-baseline.test.ts` (SM-2, Time Blocking, Analytics, Adaptive Reminders, Seed Data)
- [ ] `relationship-design.test.ts` (14 Transformation Domains, entity linkage, goal progress, adapters)
- [ ] `migration-v20.test.ts` -> v23 (`bq-028`, `bq-032`)
- [ ] `bq-007` through `bq-022` (Tasks, Quick Add, Day View, Week Agenda, Focus Session, Cross-Screen Sync, Charts, Reviews, Safeguards, Performance REG-01..REG-15)
- [ ] `bq-024`, `bq-025`, `bq-026`, `bq-027`, `bq-031` (Planned vs Actual, Consecutive Series, Check-in, Chronological Sorting, Unplanned Time, Unified Store)
- [ ] `bq-029`, `bq-v5-future-planning-friction`, `bq-v5-hard-reminders-security` (Alarm Scheduling math, Horizon offsets, Friction pattern analysis, Security hardening)
- [ ] `bq-milestones-10-11-12`, `bq-milestones-13-14`, `bq-next-phase-milestone-9`
