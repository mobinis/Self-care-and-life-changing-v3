export * from './relationships';
export * from './systems';
import type {
  TransformationDomain,
  ConnectedGoal,
  ConnectedTask,
  ConnectedTimeBlock,
  TransformationCycle,
  ProgressEventRecord,
  TaskPillar,
} from './relationships';
import type { LifeSystem } from './systems';

export interface RememorizeConfig {
  enabled: boolean;
  intervalDays: number;
  lastReviewed: number;
  nextDue: number;
  reviewCount: number;
}

export interface NodeItem {
  id: string;
  p: string; // parent id ("0" for root skills e.g. "learn", "build", "body", "mind", "care", "faith")
  e: string; // emoji icon
  n: string; // name
  k: 'check' | 'count' | 'quit' | 'step';
  g: number; // default goal
  weekdayGoals?: number[] | null;
  u?: string; // unit e.g. "glasses", "pages"
  sliderSteps?: string[] | null;
  sliderLevel?: number;
  nature: 'skill' | 'technique' | 'concept' | 'course' | 'habit';
  importance: 'critical' | 'high' | 'medium' | 'low';
  rememorize?: RememorizeConfig | null;
  ifThenAnchor?: string | null;
  routineTime?: 'morning' | 'afternoon' | 'evening' | 'anytime' | null;
  note?: string;
  lock?: boolean;
  isOpen?: boolean;
  color?: string;
  description?: string;
  isCustom?: boolean;
  isArchived?: boolean;
  order?: number;
  priority?: 'low' | 'medium' | 'high' | 'critical';
  masteryLevel?: number; // 0 to 10 interactive level slider
  targetDeadline?: string; // YYYY-MM-DD for red-line deadline tracking
  whyLearn?: string; // "Why I Want to Learn This"
  lifeBenefits?: string; // "Key Life Benefits & Core Value"
  linkedTimeBlockId?: string; // Habit Stacking Anchor to time block
  collapsed?: boolean;
  linkedEntityId?: string;
  linkedEntityType?: 'system' | 'practice' | 'recall' | 'goal';
}

export interface EventRecord {
  t: number; // timestamp
  d: string; // YYYY-MM-DD
  n: string; // node ID or internal metric
  c: number; // count delta
  x: number; // XP delta
}

export interface LearnItem {
  id: string;
  title: string;
  category: 'bias' | 'communication' | 'selfhelp' | 'affirmation' | 'islamic' | 'custom';
  summary: string;
  whyNote: string;
  learnedDate: string;
  favorite?: boolean;
  teachBackNote?: string;
  reviewCount?: number;
  lastReviewed?: number;
  userExplanation?: string | null;
  masteryRating?: number | null; // 1: Struggled, 2: Solid, 3: Mastered
  teachBackCount?: number;
  lastTeachBackDate?: string | null;
  nextReviewDue?: string | null; // YYYY-MM-DD
}

export interface GoodDeedEntry {
  id: string;
  d: string;
  tm: string;
  target: 'self' | 'others';
  text: string;
}

export interface RewardItem {
  id: string;
  title: string;
  cost: number;
  icon: string;
  redeemedCount?: number;
}

export interface JournalEntry {
  id: string;
  d: string; // YYYY-MM-DD
  m: number; // 0..4 (Sad, Low, Neutral, Good, Great)
  t: string; // text
  g: string[]; // tags
  timeBlockingSessionDate?: string; // Stable backlink to Time Blocking session date
}

export interface StudyTopic {
  id: string;
  n: string;
  ph: number; // phase (0..3)
  s: number; // spaced repetition step
  due: number; // timestamp due
}

export interface UrgeItem {
  id: string;
  d: string;
  tm: string;
  trigger: string;
  level: number; // 1..10
  want: string;
  choice: string;
  note: string;
  preIntensity: number;
  postIntensity?: number | null;
  somaticSensations: string[];
  contextTags: string[];
  outcomeStatus: 'SURFED' | 'RESISTED' | 'PARTIAL_LAPSE' | 'FULL_LAPSE';
  durationSeconds: number;
  coinsEarned: number;
  xpEarned: number;
}

export interface AlertItem {
  id: string;
  n: string;
  icon?: string;
  type?: 'custom' | 'medicine' | 'prayer' | 'skill';
  active?: boolean;
  tm: string;
  times?: string[];
  chainedOffsetMinutes?: number | null;
  skillId?: string | null;
  skillName?: string | null;
  days?: number[];
  repeatRule?: string;
  pillsCount?: number | null;
  pillsLowThreshold?: number | null;
  medNote?: string | null;
}

export interface DailyThreeStreakInfo {
  cur: number;
  best: number;
  lastCompletedDate: string;
}

export interface BackupSnapshot {
  id: string;
  timestamp: number;
  label: string;
  level: number;
  xp: number;
  skillsCount: number;
  stateJson: string;
}

export type ReviewPeriodType = 'weekly' | 'monthly';

export interface ReviewPeriodSummary {
  periodType: ReviewPeriodType;
  startDate: string; // YYYY-MM-DD
  endDate: string;   // YYYY-MM-DD
  focusMinutesPlanned: number;
  focusMinutesCompleted: number;
  focusCompletionRate: number; // percentage (0-100)
  tasksCompletedCount: number;
  goalsCompletedCount: number;
  domainMilestonesHit: { domainKey: string; domainName: string; count: number }[];
  habitsTrackedDays: number;
  habitConsistencyPercent: number;
  bestHabitStreak: number;
  workoutSessionsCount: number;
  workoutVolumeKg?: number;
  readingPagesCount: number;
  screenTimeMinutesTotal: number;
  intentionalScreenTimePercent: number;
  averageMoodScore: number; // 0-4
}

export interface WeeklyReviewEntry {
  id: string;
  periodType?: ReviewPeriodType;
  weekStartDate: string;
  weekEndDate: string;
  completedAt: number;
  winsText: string;
  frictionTags: string[];
  frictionNotes: string;
  focusSkillId?: string | null;
  focusSkillName?: string | null;
  xpAwarded: number;
  // BQ-020 Enhanced review properties
  summary?: ReviewPeriodSummary;
  nextPeriodCommitments?: string;
  vitalityRating?: number; // 1-5
  focusDomainId?: string | null;
  focusDomainName?: string | null;
  coinsAwarded?: number;
}

export type PeriodReviewEntry = WeeklyReviewEntry;

export interface ComebackBonusInfo {
  pending: boolean;
  missedDays: number;
  bonusXp: number;
  bonusCoins: number;
  welcomeMessage: string;
}

export interface HabitStackLink {
  triggerHabitId: string;
  followUpHabitId: string;
  momentumBonusXp: number;
  promptMessage: string;
}

export interface AntiGoalItem {
  id: string;
  name: string;
  icon: string;
  category: 'digital' | 'health' | 'mindset';
  triggerCue: string;
  replacementAction: string;
  cleanStreakDays: number;
  lastCleanDate: string;
  slipsCountToday: number;
}

export interface LifeSprintGoal {
  id: string;
  title: string;
  identityStatement: string;
  startDateStr: string;
  totalDays: number;
  keyMilestones: string[];
  currentMilestoneIdx: number;
}

export interface CircadianConfig {
  wakeTimeStr: string;
  bedTimeStr: string;
  caffeineCutoffHoursBeforeSleep: number;
  screenCurfewHoursBeforeSleep: number;
  enabled: boolean;
}

export interface HabitContract {
  id: string;
  targetHabitId: string;
  targetHabitName: string;
  stakedCoins: number;
  startDateStr: string;
  targetDays: number;
  status: 'active' | 'won' | 'forfeited';
  multiplierReward: number;
  daysCompleted: number;
  lastLoggedDate: string;
  protectedDates: string[];
  completedDates: string[];
}

export interface RoutineStep {
  id: string;
  name: string;
  durationSeconds: number;
  linkedHabitId?: string | null;
  icon: string;
  guidanceNote: string;
}

export interface RoutineFlow {
  id: string;
  name: string;
  icon: string;
  targetTime: 'morning' | 'focus' | 'evening';
  description: string;
  steps: RoutineStep[];
}

export interface CopilotToolItem {
  id: string;
  type: string;
  label: string;
  payload: string;
  emoji: string;
}

export interface AiChatMessage {
  id: string;
  isUser: boolean;
  text: string;
  timestamp: number;
  actionSuggestion?: string | null;
  actionPayload?: string | null;
  toolItems?: CopilotToolItem[];
}

export interface WeeklyQuest {
  id: string;
  title: string;
  description: string;
  icon: string;
  category: 'vitality' | 'mindfulness' | 'wisdom' | 'consistency';
  targetCount: number;
  currentProgress: number;
  rewardCoins: number;
  rewardXp: number;
  isCompleted: boolean;
  isClaimed: boolean;
  weekStartDate: string;
  questType: 'habit_any' | 'vitality' | 'wisdom' | 'consistency';
  linkedSkillIds?: string[];
}

export interface VideoResourceItem {
  id: string;
  title: string;
  url: string;
  category: string;
  durationLabel: string;
  description: string;
  thumbnailEmoji: string;
  tags: string[];
  isFavorite: boolean;
  lastPlayedTimestamp?: number;
  playCount?: number;
  userNotes?: string;
  lastNotesTimestamp?: number;
  isCustom?: boolean;
  platform?: string;
  instructor?: string;
  embedUrl?: string;
  linkedDomainId?: string;
  linkedSkillId?: string;
}

export interface BookChapter {
  id: string;
  title: string;
  summary: string;
  keyTakeaways: string[];
  practicalExercise: string;
  read: boolean;
}

export interface BookResourceItem {
  id: string;
  title: string;
  author: string;
  category: string;
  coverEmoji: string;
  subtitle: string;
  description: string;
  keyConcepts: string[];
  coreFramework: string;
  fullGuideContent: string;
  chapters: BookChapter[];
  readingProgressPercent: number;
  status: 'want_to_read' | 'reading' | 'paused' | 'completed' | 'abandoned';
  format?: 'physical' | 'ebook' | 'audiobook';
  userNotes: string;
  externalUrl: string;
  videoLinks?: string[];
  isFavorite: boolean;
  lastReadTimestamp?: number;
  pagesRead: number;
  totalPages: number;
  startDate?: string;
  completedDate?: string;
  userRating?: number; // 1-5 stars
  favoriteQuotes?: string[];
  keyTakeawaysReflections?: string;
  isCustom?: boolean;
  linkedDomainId?: string;
  linkedSkillId?: string;
}

export interface RoadmapTag {
  id: string;
  name: string;
  color: string;
}

export type RoadmapGoalStatus = 'planned' | 'in_progress' | 'paused' | 'completed' | 'archived';
export type RoadmapGoalPriority = 'low' | 'medium' | 'high' | 'urgent';

export interface RoadmapStep {
  id: string;
  parentId?: string | null;
  goalId: string;
  title: string;
  description?: string;
  plannedDate?: string | null;
  sessionTime?: string | null;
  durationMinutes?: number | null;
  tagIds: string[];
  notes: string;
  isCompleted: boolean;
  isArchived?: boolean;
  order: number;
  createdAt: number;
  updatedAt: number;
  reminderEnabled?: boolean;
  resourceLinks?: { title: string; url: string }[];
}

export interface RoadmapGoal {
  id: string;
  title: string;
  description: string;
  plannedStartDate?: string | null;
  targetCompletionDate?: string | null;
  sessionTime?: string | null;
  estimatedDurationMinutes?: number | null;
  priority: RoadmapGoalPriority;
  status: RoadmapGoalStatus;
  tagIds: string[];
  notes: string;
  createdAt: number;
  updatedAt: number;
  linkedSkillId?: string | null;
  domainId?: string | null;
  reminderEnabled?: boolean;
  resourceLinks?: { title: string; url: string }[];
}

// === PROGRESSION LAB & ACTIVITY LOG TYPES ===
export type TargetType = 'quantity' | 'duration' | 'frequency' | 'reduction' | 'milestone' | 'consistency';
export type TrackingPeriod = 'daily' | 'weekly' | 'monthly' | 'custom';
export type TargetStatus = 'active' | 'paused' | 'completed' | 'archived';
export type TargetCategory = 'fitness' | 'reading' | 'learning' | 'wellbeing' | 'digital' | 'impact' | 'work' | 'general';
export type TagScope = 'universal' | 'fitness' | 'reading' | 'learning' | 'wellbeing' | 'impact' | 'work';

export interface SharedTag {
  id: string;
  name: string;
  color: string;
  scope?: TagScope | string;
  category?: string;
  icon?: string;
  usageCount?: number;
  description?: string;
  createdAt?: number;
}

export interface TargetMilestone {
  id: string;
  title: string;
  targetValue?: number;
  targetDate?: string;
  isCompleted: boolean;
  completedAt?: number;
}

export interface MeasurableTarget {
  id: string;
  title: string;
  description: string;
  category: TargetCategory;
  icon: string;
  type: TargetType;
  status: TargetStatus;
  unit: string;
  baselineValue: number;
  targetValue: number;
  currentProgress: number;
  isReductionTarget?: boolean;
  trackingPeriod: TrackingPeriod;
  customPeriodDays?: number;
  startDate: string;
  targetDate?: string | null;
  recurrence?: 'none' | 'daily' | 'weekly' | 'monthly';
  linkedSkillId?: string | null;
  linkedRoadmapGoalId?: string | null;
  tagIds: string[];
  milestones: TargetMilestone[];
  reminderEnabled?: boolean;
  reminderTime?: string;
  completionAction?: string;
  notes: string;
  createdAt: number;
  updatedAt: number;
  lastLoggedAt?: number;
  isFavorite?: boolean;
}

export type ActivityDomain = 'workout' | 'reading' | 'screentime' | 'learning' | 'impact' | 'target' | 'skill';

export interface ActivityRecord {
  id: string;
  date: string;
  timestamp: number;
  title: string;
  domain: ActivityDomain;
  targetId?: string | null;
  skillId?: string | null;
  roadmapGoalId?: string | null;
  value: number;
  unit: string;
  durationMinutes?: number;
  notes?: string;
  tagIds: string[];
  isPlanned?: boolean;
  metadata?: Record<string, any>;
  xpEarned?: number;
  coinsEarned?: number;
}

export interface AppState {
  v: number;
  nodes: NodeItem[];
  ev: EventRecord[];
  jr: JournalEntry[];
  rm: AlertItem[];
  st: StudyTopic[];
  urges: UrgeItem[];
  learnStack: LearnItem[];
  goodDeeds: GoodDeedEntry[];
  rewardShop: RewardItem[];
  weeklyReviews: WeeklyReviewEntry[];
  dailyThreeStreak: DailyThreeStreakInfo;
  snapshots: BackupSnapshot[];
  lowEnergyMode: boolean;
  lowEnergyEssentialIds: string[];
  restDayTokens: number;
  usedRestDays: string[];
  lastVisitDate: string;
  comebackBonus: ComebackBonusInfo | null;
  coins: number;
  routines: RoutineFlow[];
  habitStacks: HabitStackLink[];
  activeMomentumHabitId: string | null;
  aiChatHistory: AiChatMessage[];
  antiGoals: AntiGoalItem[];
  activeSprint: LifeSprintGoal | null;
  circadianConfig: CircadianConfig;
  habitContracts: HabitContract[];
  penaltyVaultCoins: number;
  weeklyQuests: WeeklyQuest[];
  isDarkMode: boolean;
  videoResources: VideoResourceItem[];
  bookResources: BookResourceItem[];
  pinLockEnabled: boolean;
  pinHash: string;
  lockJournal: boolean;
  lockUrges: boolean;
  lockAppLaunch: boolean;
  lockReviews?: boolean;
  roadmapGoals: RoadmapGoal[];
  roadmapSteps: RoadmapStep[];
  roadmapTags: RoadmapTag[];
  measurableTargets: MeasurableTarget[];
  activityRecords: ActivityRecord[];
  sharedTags: SharedTag[];
  exerciseLibrary: ExerciseItem[];
  workoutTemplates: WorkoutRoutineTemplate[];
  workoutSessions: WorkoutSessionRecord[];
  readingSessions: ReadingSessionRecord[];
  screenTimeSessions: ScreenTimeSessionRecord[];
  screenTimeApps: ScreenTimeAppUsage[];
  impactDeeds: ImpactDeedRecord[];
  relationshipContacts: RelationshipContact[];
  adaptiveReminderSettings?: AdaptiveReminderSettings;
  virtueRecords?: VirtueRecord[];
  multiDayAlarms?: MultiDayAlarm[];
  activeRecallPrompts?: ActiveRecallPrompt[];
  autoBackupLogs?: AutoBackupLogEntry[];
  selectedAiModelId?: string;
  downloadedAiModelIds?: string[];
  lastAutoBackupCheck?: number;
  // === BQ-005: INTERCONNECTED ENTITIES & TRANSFORMATION STUDIO ===
  connectedDomains?: TransformationDomain[];
  connectedGoals?: ConnectedGoal[];
  connectedTasks?: ConnectedTask[];
  connectedTimeBlocks?: ConnectedTimeBlock[];
  transformationCycles?: TransformationCycle[];
  progressEvents?: ProgressEventRecord[];
  // === NEXT-PHASE MASTER EXTENSIONS (SCHEMA v21) ===
  quietHourSchedules?: QuietHourSchedule[];
  advancedReminders?: AdvancedReminder[];
  explorationItems?: ExplorationItem[];
  themePersonalization?: ThemePersonalizationSettings;
  workoutTimerConfig?: WorkoutTimerConfig;
  compoundingMetrics?: CompoundingMetric[];
  hierarchicalMilestones?: HierarchicalMilestone[];
  unplannedTimeLogs?: UnplannedTimeLog[];
  timeBlockingDaySessions?: Record<string, TimeBlockingDaySession>;
  customCategories?: CategoryTag[];
  activeTimeBlockingViewStyle?: 'grid' | 'phone-stream' | 'phone-stack' | 'cards';
  // === SCHEMA v22 EXTENSIONS (UNIFIED TIMEBLOCKS, RESILIENCE & PROFILE) ===
  timeBlocks?: TimeBlockTask[];
  frictionLogs?: FrictionLogEntry[];
  mvdModeEnabled?: boolean;
  mvdEssentialTaskIds?: string[];
  userSettings?: {
    name?: string;
    timeBlockingSettings?: TimeBlockingSettings;
    autoBufferEnabled?: boolean;
    checkpointAlertsEnabled?: boolean;
    shutdownReports?: DayShutdownReport[];
    [key: string]: any;
  };
  identityCompass?: {
    coreStatement?: string;
    [key: string]: any;
  };
  sprintGoal?: {
    title?: string;
    [key: string]: any;
  };
  // === SCHEMA v23 EXTENSIONS (THINGS I LEARNED KNOWLEDGE ARCHIVE) ===
  learnedItems?: LearnedItem[];
  // === SCHEMA v24 EXTENSIONS (FUTURE HORIZON PLANNING & TRIPS) ===
  futureHorizonPlans?: FutureHorizonPlan[];
  // === LIFE SYSTEMS EXTENSION ===
  systems?: LifeSystem[];
  // === BETA REDESIGN EXTENSIONS ===
  recallAttempts?: RecallAttempt[];
  // === BATCH 8 TIME BLOCKING PARITY EXTENSIONS ===
  activeTimeBlockTimer?: ActiveTimeBlockTimerSession | null;
}

export type EnergyCheckInLevel = 'low' | 'steady' | 'high' | 'prefer_not_to_say';

export interface ActiveTimeBlockTimerSession {
  sessionId: string;
  linkedBlockId?: string | null;
  title: string;
  category: string;
  phase: 'work' | 'short_rest' | 'long_rest' | 'custom_rest' | 'paused' | 'ended';
  prePausePhase: 'work' | 'short_rest' | 'long_rest' | 'custom_rest';
  targetWorkSeconds: number;
  targetRestSeconds: number;
  accumulatedWorkSeconds: number;
  accumulatedPausedSeconds: number;
  accumulatedRestSeconds: number;
  phaseStartedAtEpochMs: number;
  startedAtEpochMs: number;
  extensionMinutesTotal: number;
  interruptionsCount: number;
  interruptionLog: string[];
  activeVariant: 'minimum' | 'standard' | 'stretch';
  notes?: string | null;
  recoveredFromRestart?: boolean;
}

export type TimerPhase = ActiveTimeBlockTimerSession['phase'];

export interface TimerSessionSnapshot {
  phase: TimerPhase;
  phaseLabel: string;
  workSeconds: number;
  pausedSeconds: number;
  restSeconds: number;
  totalElapsedSeconds: number;
  phaseElapsedSeconds: number;
  phaseTargetSeconds: number;
  remainingSeconds: number;
  isOvertime: boolean;
  overtimeSeconds: number;
  formattedRemaining: string;
  formattedWork: string;
  formattedPaused: string;
  formattedRest: string;
  formattedTotal: string;
}

export interface TimerFinalizedSummary {
  linkedBlockId: string | null;
  title: string;
  actualWorkMinutes: number;
  plannedWorkMinutes: number;
  workSeconds: number;
  pausedSeconds: number;
  restSeconds: number;
  totalElapsedSeconds: number;
  extensionMinutesTotal: number;
  interruptionsCount: number;
  activeVariant: 'minimum' | 'standard' | 'stretch';
  outcome: 'completed' | 'partly_done' | 'interrupted' | 'overran' | 'cancelled';
  notes: string | null;
}

export type FeynmanReviewChoice = 'soon' | 'tomorrow' | 'few_days' | 'next_week' | 'later';

export interface RecallAttempt {
  id: string;
  topicId: string;
  promptType: string;
  promptText?: string;
  answer?: string;
  modality?: 'text' | 'voice' | 'drawing';
  confidence?: 1 | 2 | 3 | 4 | 5;
  difficulty?: 'easy' | 'okay' | 'hard';
  feedbackViewed?: boolean;
  feedbackSummary?: string;
  missingPieceNote?: string;
  nextReviewChoice?: FeynmanReviewChoice;
  nextReviewAt?: string;
  frictionNote?: string;
  createdAt: string;
}


export interface LearnedItem {
  id: string;
  title: string;
  pillarId: string;
  category?: string;
  domain?: string;
  takeaway: string;
  keyTakeaway?: string;
  sourceTitle?: string;
  sourceContext?: string;
  sourceType?: 'book' | 'video' | 'article' | 'experience' | 'other';
  tags: string[];
  emoji?: string;
  recallPrompt?: string;
  recallAnswer?: string;
  repetitions: number;
  easeFactor: number;
  intervalDays: number;
  nextReviewDate: string; // YYYY-MM-DD
  lastReviewedAt?: number;
  lastReviewedDate?: string;
  reviewCount?: number;
  masteryLevel: 'seedling' | 'familiar' | 'retained' | 'deep' | 'mastered';
  isFavorite: boolean;
  createdAt: number;
  updatedAt: number;
}

// === NEXT-PHASE MASTER ENTITY DEFINITIONS ===

export type AlertLevel = 'quiet' | 'normal' | 'noticeable' | 'strong' | 'persistent' | 'high_priority';

export interface QuietHourSchedule {
  id: string;
  name: string;
  daysOfWeek: number[]; // 0=Sun .. 6=Sat
  startTime: string; // "23:00"
  endTime: string; // "07:00"
  enabled: boolean;
  allowedAlertLevels: AlertLevel[];
  allowedCategories: string[];
}

export type ReminderDeliveryMode = 'normal' | 'hard' | 'intrusive';

export interface AdvancedReminder {
  id: string;
  linkedEntityId: string;
  linkedEntityType: 'task' | 'goal' | 'timeblock' | 'exploration' | 'habit' | 'custom';
  title: string;
  reason?: string;
  scheduledTime: number; // UTC timestamp
  alertLevel: AlertLevel;
  deliveryMode?: ReminderDeliveryMode; // 'normal' standard notification or 'hard' / 'intrusive' full-screen alarm
  soundPreset: string;
  customAudioKey?: string;
  customAudioUrl?: string;
  customIcon?: string | null;
  vibrationPattern: 'none' | 'subtle' | 'pulse' | 'sos' | 'continuous';
  repeatIntervalMinutes?: number;
  maxRepetitions?: number;
  escalateLevel?: boolean;
  snoozeCount: number;
  snoozeDurationMinutes?: number;
  status: 'pending' | 'triggered' | 'snoozed' | 'acknowledged' | 'missed';
  dismissedAt?: number;
  isAcknowledged?: boolean;
  acknowledgedAt?: number;
  snoozedUntil?: number;
  createdAt?: number;
  updatedAt?: number;
}

export interface ExplorationItem {
  id: string;
  title: string;
  description: string;
  type: 'visit_place' | 'activity' | 'event' | 'idea' | 'challenge' | 'project' | 'opportunity';
  tagIds: string[];
  motivation: string;
  notes: string;
  researchNotes?: string;
  pillar?: TaskPillar;
  researchQuestions: { id: string; question: string; answer?: string; resolved: boolean }[];
  savedResources: { title: string; url?: string; notes?: string }[];
  location?: string;
  estimatedCost?: number;
  budgetCurrency?: string;
  timeEstimateMinutes?: number;
  preparationNotes?: string;
  desiredDate?: string;
  deadline?: string;
  priority: 'low' | 'medium' | 'high' | 'critical';
  status: 'idea' | 'researching' | 'decided_proceed' | 'in_progress' | 'completed' | 'abandoned' | 'converted_to_task' | 'converted_to_goal';
  linkedGoalId?: string;
  createdTaskIds: string[];
  subtasks: { id: string; title: string; completed: boolean }[];
  checklist?: { id: string; title: string; isCompleted: boolean }[];
  createdAt: number;
  updatedAt: number;
}

export type CanonicalStylePresetId = 'ink_ember_default' | 'editorial_paper' | 'compact_grid';
export type LegacyInterfaceStylePreset =
  | 'modern_glass'
  | 'clean_minimal'
  | 'material_sanctuary'
  | 'deep_editorial'
  | 'compact_productivity';
export type InterfaceStylePreset = CanonicalStylePresetId | LegacyInterfaceStylePreset;
export type LayoutDensity = 'spacious' | 'comfortable' | 'compact';

export interface ThemePersonalizationSettings {
  activePreset?: InterfaceStylePreset;
  preset?: InterfaceStylePreset;
  layoutDensity?: LayoutDensity;
  density?: LayoutDensity;
  desktopLayoutMode?: 'phone' | 'wide';
  accentColor?: string;
  customAccentColor?: string | null;
  borderRadiusFactor?: number;
  reducedMotion?: boolean;
  soundTunePreference?: string;
  enableHaptics?: boolean;
  enablePersistentAlarmOverlay?: boolean;
  screenOverrides?: Record<string, { preset?: InterfaceStylePreset; density?: LayoutDensity }>;
}

export interface WorkoutTimerConfig {
  preparationSeconds: number;
  warmupSeconds?: number;
  workSeconds?: number;
  restSeconds: number;
  setsCount?: number;
  roundsCount?: number;
  cooldownSeconds?: number;
  defaultPrepSeconds?: number;
  defaultRestSeconds?: number;
  chimeOnCountdown?: boolean;
  vibrateOnTransition?: boolean;
  soundTune?: string;
  voicePromptEnabled?: boolean;
  audioCues?: {
    prepStart: string;
    prepEnd: string;
    countdownThreeTwoOne: boolean;
    workStartWhistle: boolean;
    restChime: boolean;
  };
}

export interface CompoundingMetric {
  id: string;
  goalId: string;
  unit: string;
  baselineValue: number;
  targetValue: number;
  currentValue: number;
  cumulativeHistory: { date: string; delta: number; value: number }[];
}

export interface HierarchicalMilestone {
  id: string;
  goalId: string;
  phaseId?: string;
  title: string;
  targetDate: string;
  completed: boolean;
  childTaskIds: string[];
  order: number;
}

export interface AiModelOption {
  id: string;
  name: string;
  family: 'Heuristic' | 'SmolLM' | 'Llama' | 'Gemma' | 'Phi';
  sizeMb: number;
  sizeLabel: string;
  quantization: 'Rule-Engine' | 'INT4' | 'INT8' | 'FP16';
  engine: 'instant' | 'wasm' | 'webgpu';
  description: string;
  contextWindow: string;
  huggingFaceUrl: string;
  weightsUrl?: string;
  recommendedFor: string;
  downloaded: boolean;
  active: boolean;
}

export interface AiSuggestedDownloadResource {
  id: string;
  title: string;
  category: 'calisthenics' | 'habits' | 'virtue' | 'timeline' | 'copilot_session';
  format: 'markdown' | 'json' | 'csv' | 'txt';
  sizeLabel: string;
  description: string;
  fileName: string;
  tags: string[];
  externalGuideUrl?: string;
}

export interface VirtueRecord {
  date: string; // YYYY-MM-DD
  virtues: Record<string, boolean>; // virtueKey -> true
  eveningReflection?: string;
  timestamp: number;
}

export interface MultiDayAlarm {
  id: string;
  label: string;
  times: string[]; // e.g. ["07:30", "14:00", "20:00"]
  intervalDays: number; // 1 = daily, 2 = every 2 days, 3 = every 3 days, etc.
  startDate: string; // YYYY-MM-DD
  targetDate?: string; // targeted future date
  enabled: boolean;
  soundChime?: boolean;
  vibrate?: boolean;
  customMessage?: string;
  category?: 'health' | 'focus' | 'virtue' | 'fitness' | 'general';
  daysOfWeek?: number[]; // [0 = Sun, 1 = Mon, ..., 6 = Sat]
  presetType?: 'weekdays' | 'weekends' | 'daily' | 'custom';
  deliveryMode?: ReminderDeliveryMode;
  snoozeDurationMinutes?: number;
  soundPreset?: string;
  customAudioUrl?: string;
  customIcon?: string | null;
  vibrationPattern?: 'none' | 'subtle' | 'pulse' | 'sos' | 'continuous';
}

export interface ActiveRecallPrompt {
  id: string;
  question: string;
  category?: string;
  isPreset?: boolean;
}

export interface AutoBackupLogEntry {
  id: string;
  date: string;
  timestamp: number;
  sizeBytes: number;
  status: 'success' | 'failed';
}

// === DAILY IMPACT & MEANINGFUL ACTIONS TYPES ===
export type ImpactDeedCategory =
  | 'kindness_other'
  | 'kindness_self'
  | 'community_service'
  | 'gratitude_expression'
  | 'mentorship_help';

export type RelationshipType = 'family' | 'friend' | 'mentor' | 'colleague' | 'partner';

export type ContactChannel = 'call' | 'text' | 'in_person' | 'coffee' | 'letter';

export interface ImpactDeedRecord {
  id: string;
  title: string;
  category: ImpactDeedCategory;
  recipientType: 'family' | 'friend' | 'partner' | 'colleague' | 'stranger' | 'community' | 'self';
  recipientName?: string;
  linkedContactId?: string;
  date: string;
  timestamp: number;
  notes?: string;
  impactRating: number; // 1 (small smile) to 5 (life-changing / profound impact)
  activityRecordId?: string;
  xpEarned: number;
  coinsEarned: number;
}

export interface RelationshipContact {
  id: string;
  name: string;
  relationshipType: RelationshipType;
  avatarEmoji: string;
  targetCadenceDays: number; // e.g. 7, 14, 30
  lastCheckInDate: string; // YYYY-MM-DD
  preferredChannel: ContactChannel;
  notes?: string;
  totalCheckIns: number;
  isFavorite?: boolean;
}

// === ENERGY-AWARE TIME-BLOCKING & INTEGRATED TASK ENGINE TYPES ===
export type TimeBlockExecutionOutcome =
  | 'completed'
  | 'overran'
  | 'partly_done'
  | 'replaced'
  | 'blocked'
  | 'postponed'
  | 'abandoned'
  | 'not_started'
  | 'skipped'
  | 'interrupted'
  | 'rescheduled'
  | 'recovered';

export interface TimeBlockTask {
  id: string;
  title: string;
  category: string; // e.g. "deep-work", "admin", "recovery", "personal", "urgent", "creative", "fitness", "social", "buffer", or custom tag id
  estimatedDurationMinutes: number; // Planned duration in minutes
  actualDurationMinutes: number;    // Actual duration in minutes (strictly separate from planned)
  scheduledTime: string;            // Planned start time e.g. "09:00" or "22:10"
  plannedEndTime?: string;          // Planned end time e.g. "10:00" or "22:20"
  actualStartTime?: string;         // Actual start time e.g. "09:00"
  actualEndTime?: string;           // Actual end time e.g. "09:45"
  date: string;                     // Planned date "YYYY-MM-DD"
  completed: boolean;
  completedAt?: string | null;
  inTimeline: boolean;              // true if placed on hourly timeline, false if in unscheduled task pool
  notes?: string;                   // Planned notes / block-specific note
  actualNotes?: string;             // Actual execution notes (optional, block-specific)
  outcome?: TimeBlockExecutionOutcome; // Execution outcome
  replacedByActivity?: string;      // If outcome === 'replaced', title of what was done instead
  blockedBy?: string;               // If outcome === 'blocked', cause of blockage
  contextReason?: string;           // Reason/context for incomplete/interrupted block
  isBuffer?: boolean;
  linkedEntityType?: string;
  linkedEntityId?: string;
  // BQ Master Specification: Consecutive Blocks, Mandatory Check-In & Hard Alarm
  parentRangeId?: string;           // Group ID if part of a split consecutive time range
  orderInSeries?: number;           // Index in the consecutive block series (0, 1, 2...)
  seriesTotalBlocks?: number;       // Total blocks in series
  reminderEnabled?: boolean;        // Default notification reminder toggle
  normalCheckInRequired?: boolean;  // Mandatory end-of-block accountability check-in (always true)
  hardAlarmEnabled?: boolean;       // Individual optional toggle for stronger/harder alarm
  actualActivity?: string;          // What was actually done during this block
  actualCategory?: string;          // Actual category if different from planned category
  timezone?: string;                // Timezone string
  checkInStatus?: 'pending' | 'completed' | 'snoozed' | 'resolved';
  checkInCompletedAt?: string;
  tags?: string[];                  // Category tags / idea labels
  color?: string;                   // Custom block color
  // Beta Redesign optional backward-compatible fields (read-only links never alter reminders)
  kind?: 'task' | 'practice' | 'routine' | 'break' | 'buffer' | 'review';
  status?: 'planned' | 'inProgress' | 'done' | 'moved' | 'skipped' | 'paused' | 'cancelled' | 'retired';
  energy?: 'low' | 'medium' | 'high';
  linkedReminderId?: string;
  linkedSystemId?: string;
  // Batch 8 Complete Time Blocking parity fields
  origin?: 'planned' | 'recovery' | 'unscheduled' | 'existing_task';
  isFlexible?: boolean;
  windowStart?: string;
  windowEnd?: string;
  bufferMinutes?: number;
  bufferMeaning?: 'protected' | 'flexible' | 'optional';
  isProtectedRecovery?: boolean;
  minimumTitle?: string;
  minimumDurationMinutes?: number;
  standardTitle?: string;
  standardDurationMinutes?: number;
  stretchTitle?: string;
  stretchDurationMinutes?: number;
  activeScopeVariant?: 'minimum' | 'standard' | 'stretch';
  adaptedFromBlockId?: string;
  pausedReason?: string;
  retiredAt?: string;
  createdAt?: string;
  updatedAt?: string;
}

export type PastTimePrecision = 'exact' | 'approximate';
export type PastTimePeriod = 'morning' | 'afternoon' | 'evening' | 'night' | 'anytime';
export type PastTimeOrigin = 'planned' | 'unscheduled' | 'existing_task';
export type PastTimeOutcome =
  | 'completed'
  | 'partly_done'
  | 'interrupted'
  | 'overran'
  | 'blocked'
  | 'replaced'
  | 'abandoned';

export interface PastTimeEditEntry {
  editedAt: string;
  summary: string;
  previousDurationMinutes?: number;
  previousOutcome?: string;
}

export interface UnplannedTimeLog {
  id: string;
  date: string;                     // YYYY-MM-DD
  startTime: string;                // e.g. "14:00"; strictly "" when timePrecision === 'approximate'
  endTime: string;                  // e.g. "17:00"; strictly "" when timePrecision === 'approximate'
  durationMinutes: number;          // e.g. 180 (3 hours)
  title: string;                    // Activity description of what was actually done
  category: string;                 // Category or tag
  notes?: string;                   // Dedicated note for this unplanned period
  createdAt: string;
  hasConflictWithPlanned?: boolean; // True if overlaps any planned blocks
  conflictDetails?: string;         // Explanatory note of overlap
  timePrecision?: PastTimePrecision;
  timePeriod?: PastTimePeriod;
  origin?: PastTimeOrigin;
  linkedBlockId?: string;
  linkedTaskId?: string;
  whatWasDone?: string;
  outcome?: PastTimeOutcome;
  partialCompletionPercent?: number;
  interrupted?: boolean;
  frictionTags?: string[];
  frictionReason?: string;
  nextAdjustment?: string;
  energyBefore?: EnergyCheckInLevel;
  energyAfter?: EnergyCheckInLevel;
  updatedAt?: string;
  editHistory?: PastTimeEditEntry[];
}

export interface TimeBlockingDaySession {
  date: string;                     // YYYY-MM-DD
  wholeSessionNote?: string;        // Dedicated Whole-Session / Day Reflection Note
  linkedJournalEntryId?: string;    // Stable reciprocal link to JournalEntry
  updatedAt: string;
}

export interface CategoryTag {
  id: string;
  name: string;
  colorClass: string;
  icon: string;
  isCustom?: boolean;
  isArchived?: boolean;
  hexColor?: string;
}

export interface DayShutdownReport {
  date: string;
  completedHours: number;
  estimatedHours: number;
  focusScore: number; // 0..100
  completedTaskCount: number;
  totalTaskCount: number;
  rolledOverCount: number;
  notes?: string;
  completedAt: string;
}

export type TimeTrackingPreference = 'timer' | 'ask_minutes' | 'auto_planned';

export interface TimeBlockingSettings {
  startHour: number; // e.g. 6 (6 AM)
  endHour: number;   // e.g. 23 (11 PM)
  slotInterval: 30 | 60; // 30 or 60 minute increments
  trackingPreference?: TimeTrackingPreference;
  chapterLabels?: {
    morning?: string;
    afternoon?: string;
    evening?: string;
    [key: string]: string | undefined;
  };
  preferredCanvasMode?: 'wave' | 'dial' | 'grid';
  ambientGradientEnabled?: boolean;
  shortRestMinutes?: number;
  longRestMinutes?: number;
}

export interface TimeBlockingState {
  tasks: TimeBlockTask[];
  categories: CategoryTag[];
  shutdownReports: DayShutdownReport[];
  autoBufferEnabled: boolean;
  checkpointAlertsEnabled: boolean;
  settings?: TimeBlockingSettings;
  unplannedTimeLogs?: UnplannedTimeLog[];
  daySessions?: Record<string, TimeBlockingDaySession>;
}
// === DIGITAL WELLBEING & SCREEN-TIME TYPES ===
export type ScreenTimeCategory = 'social_media' | 'short_video' | 'gaming' | 'news' | 'entertainment' | 'productive';

export interface ScreenTimeAppUsage {
  id: string;
  name: string;
  category: ScreenTimeCategory;
  icon: string;
  dailyCeilingMinutes: number;
  isDoomscrollRisk: boolean;
}

export interface ScreenTimeSessionRecord {
  id: string;
  appId?: string;
  appName: string;
  category: ScreenTimeCategory;
  date: string;
  timestamp: number;
  durationMinutes: number;
  isIntentional: boolean;
  notes?: string;
  triggerCue?: string;
  activityRecordId?: string;
}

// === READING & KNOWLEDGE PROGRESSION TYPES ===
export interface ReadingSessionRecord {
  id: string;
  bookId?: string | null;
  bookTitle: string;
  author?: string;
  date: string;
  timestamp: number;
  startPage: number;
  endPage: number;
  pagesRead: number;
  durationMinutes: number;
  notes?: string;
  favoriteQuote?: string;
  readingSpeedPpm?: number; // pages per hour
  activityRecordId?: string;
  xpEarned: number;
  coinsEarned: number;
}

// === WORKOUT & PHYSICAL TRAINING TYPES ===
export type ExerciseMovementPattern = 'push' | 'pull' | 'legs' | 'core' | 'cardio' | 'mobility';
export type ExerciseCategory = 'calisthenics' | 'weighted' | 'cardio' | 'mobility';

export interface ExerciseItem {
  id: string;
  name: string;
  pattern: ExerciseMovementPattern;
  category: ExerciseCategory;
  primaryMuscle: string;
  secondaryMuscles?: string[];
  equipment: string;
  icon: string;
  formCues: string[];
  defaultSets: number;
  defaultReps: number;
  defaultWeightKg?: number;
  defaultRestSeconds: number;
  personalBest?: {
    maxReps?: number;
    maxWeightKg?: number;
    bestVolumeKg?: number;
    lastPerformedDate?: string;
  };
  isCustom?: boolean;
}

export interface WorkoutSet {
  setNumber: number;
  reps: number;
  weightKg: number;
  isCompleted: boolean;
  rpe?: number;
  completedAt?: number;
}

export interface WorkoutExerciseLog {
  exerciseId: string;
  exerciseName: string;
  pattern: ExerciseMovementPattern;
  icon: string;
  sets: WorkoutSet[];
  notes?: string;
}

export interface WorkoutRoutineExercise {
  exerciseId: string;
  sets: number;
  targetReps: number;
  targetWeightKg?: number;
  restSeconds: number;
  notes?: string;
}

export interface WorkoutRoutineTemplate {
  id: string;
  name: string;
  description: string;
  icon: string;
  movementPatterns: ExerciseMovementPattern[];
  estimatedMinutes: number;
  exercises: WorkoutRoutineExercise[];
  linkedSkillId?: string | null;
  linkedTargetId?: string | null;
  warmupNotes?: string;
  cooldownNotes?: string;
  isCustom?: boolean;
  createdAt?: number;
}

export interface WorkoutSessionRecord {
  id: string;
  date: string;
  timestamp: number;
  routineName: string;
  routineId?: string | null;
  durationMinutes: number;
  totalVolumeReps: number;
  totalVolumeKg: number;
  exercises: WorkoutExerciseLog[];
  overallRpe?: number;
  notes?: string;
  activityRecordId?: string;
  xpEarned: number;
  coinsEarned: number;
  newPersonalBests?: string[];
}

export interface HabitMoodCorrelation {
  habitName: string;
  habitEmoji: string;
  avgMoodDone: number;
  avgMoodNotDone: number;
  deltaPercent: number;
  totalDoneDays: number;
}

export interface PillarBalance {
  learnPercent: number;
  buildPercent: number;
  bodyPercent: number;
  dominantPillar: string;
}

export interface UrgeAnalytics {
  totalUrges: number;
  avgIntensity: number;
  delayedCount: number;
  successRate: number;
  topTriggers: [string, number][];
  avgIntensityDrop: number;
  surfedCount: number;
  topSomaticSensations: [string, number][];
}

export interface WeeklyTopSkill {
  id: string;
  name: string;
  emoji: string;
  nature: string;
  importance: string;
  xpEarned: number;
  completionCount: number;
  activeDays: number;
  hybridScore: number;
  momentumTag: string;
}

export interface WeeklyInsightsData {
  startDate: string;
  endDate: string;
  totalXp: number;
  totalCompletions: number;
  dailyThreeDays: number;
  topSkills: WeeklyTopSkill[];
  moodCounts: number[];
  dominantMoodIndex: number;
  dominantMoodEmoji: string;
  dominantMoodLabel: string;
  averageMood: number;
  gratitudeEntries: GoodDeedEntry[];
}

export interface AdvancedAnalyticsData {
  correlations: HabitMoodCorrelation[];
  pillarBalance: PillarBalance;
  urgeAnalytics: UrgeAnalytics;
}

// === UNIFIED CROSS-DOMAIN ADAPTIVE REMINDER SYSTEM TYPES ===
export type AdaptiveReminderCategory =
  | 'routine'
  | 'target_milestone'
  | 'relationship'
  | 'screen_curfew'
  | 'caffeine_cutoff'
  | 'skill_anchor'
  | 'roadmap_step'
  | 'screentime_limit';

export type AdaptiveUrgency = 'critical' | 'urgent' | 'due_now' | 'upcoming' | 'gentle';

export interface AdaptiveReminderItem {
  id: string;
  title: string;
  message: string;
  category: AdaptiveReminderCategory;
  urgency: AdaptiveUrgency;
  deliveryMode?: ReminderDeliveryMode;
  icon: string;
  domainBadge: string;
  dueTimeLabel: string;
  timestamp: number;
  actionType?: 'toggle_habit' | 'open_routine' | 'log_deed' | 'open_target' | 'wind_down' | 'custom';
  actionPayload?: string | null;
  actionLabel?: string;
}

export interface AdaptiveReminderSettings {
  enabled: boolean;
  webNotificationsEnabled: boolean;
  soundEnabled: boolean;
  defaultDeliveryMode?: ReminderDeliveryMode;
  allowHardAlarms?: boolean;
  quietHoursStart: string; // e.g. "22:30"
  quietHoursEnd: string;   // e.g. "07:00"
  channels: {
    routines: boolean;
    targets: boolean;
    relationships: boolean;
    screenCurfew: boolean;
    caffeineCutoff: boolean;
    learning: boolean;
  };
  snoozedUntil: Record<string, number>; // id -> snoozedUntil timestamp
  dismissedToday: Record<string, string>; // id -> dateStr
}

export type FrictionReason =
  | 'low_energy'
  | 'lack_of_focus'
  | 'unclear_steps'
  | 'hormonal_shift'
  | 'unexpected_emergency'
  | 'environment_distraction'
  | 'overwhelmed'
  | 'forgot'
  | 'need_more_time'
  | 'muscle_memory_autopilot'
  | 'other';

export interface FrictionLogEntry {
  id: string;
  taskId: string;
  taskTitle?: string;
  timeBlockId?: string;
  reason: FrictionReason;
  customNote?: string;
  note?: string;
  scheduledTime?: string;
  timestamp: number;
  actionTaken?: 'snooze' | 'miss' | 'dismiss';
  snoozeDurationMinutes?: number;
}

export type FrictionLog = FrictionLogEntry;

export type AdvanceOffsetUnit = 'months' | 'weeks' | 'days' | 'hours';

export interface AdvanceReminderOffset {
  id: string;
  offsetUnit: AdvanceOffsetUnit;
  offsetValue: number;
  enabled: boolean;
  intensity: 'normal' | 'hard';
  customSoundUri?: string;
  triggered?: boolean;
}

export interface FutureHorizonPlan {
  id: string;
  title: string;
  description: string;
  category: 'trip_travel' | 'learning_skill' | 'event_milestone' | 'habit_routine' | 'wellness_walk' | 'other';
  startDate: string; // ISO date or "YYYY-MM-DD" or timestamp
  endDate?: string;   // optional range end date "YYYY-MM-DD"
  startTime?: string; // "HH:mm"
  endTime?: string;   // "HH:mm"
  isRange: boolean;
  status: 'planned' | 'in_progress' | 'completed' | 'cancelled';
  customLogoUrl?: string; // Data URL or icon identifier
  customAudioUrl?: string; // Data URL or custom audio file name
  advanceReminders: AdvanceReminderOffset[];
  checklistItems: { id: string; text: string; completed: boolean }[];
  location?: string;
  notes?: string;
  woopOutcome?: string;
  woopObstacle?: string;
  woopPlan?: string;
  createdAt: number;
  updatedAt: number;
}



