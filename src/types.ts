export type ThemePresetId =
  | 'ink_ember_default'
  | 'editorial_paper'
  | 'nordic_slate'
  | 'solaris_warmth'
  | 'compact_grid';

export type LayoutDensityId = 'compact' | 'comfortable' | 'spacious';

export type SanctuaryRouteId =
  | 'today'
  | 'timeblocking'
  | 'growth'
  | 'insights'
  | 'reflect'
  | 'urge'
  | 'settings'
  | 'reminders'
  | 'plugins'
  | 'plugin_editor'
  | 'plugin_detail';

export type GrowthHubId =
  | 'domains'
  | 'systems'
  | 'things_learned'
  | 'roadmap'
  | 'mindmap'
  | 'body'
  | 'studio'
  | 'lab'
  | 'recall'
  | 'library'
  | 'exploration'
  | 'compounding'
  | 'virtues';

export type TimeBlockingModeId = 'now' | 'plan' | 'review';
export type PlanCanvasModeId = 'sky_stream' | 'solar_dial' | 'week';

export type TimeBlockEnergy = 'deep' | 'steady' | 'calm';
export type BlockScopeVariant = 'minimum' | 'standard' | 'stretch';
export type BlockStatus = 'planned' | 'inProgress' | 'paused' | 'completed' | 'skipped';

export interface NodeItem {
  id: string;
  n: string; // name
  e: string; // emoji or short icon marker
  p: string; // parent id ('0'=root, 'body','mind','work','learn','rest','care' or nested parent node id)
  g: number; // daily goal count
  nature: 'pillar' | 'habit' | 'skill';
  masteryStage?: 'novice' | 'practitioner' | 'adept';
  anchorCue?: string;
  isEssentialMvd?: boolean;
  archived?: boolean;
}

export interface EventRecord {
  t: number;
  d: string; // YYYY-MM-DD
  n: string; // entity/habit id
  c: number;
  x: number; // XP
}

export interface HabitStackLink {
  id: string;
  anchorLabel: string;
  newBehavior: string;
  cueTime?: string;
  domainId?: string;
  createdAt: number;
}

export interface CircadianConfig {
  enabled: boolean;
  wakeTimeStr: string;
  bedTimeStr: string;
  caffeineCutoffHoursBeforeSleep: number;
  screenCurfewHoursBeforeSleep: number;
}

export type CircadianPhaseId =
  | 'dawn_wake'
  | 'cortisol_peak'
  | 'flow_band'
  | 'thermal_dip'
  | 'caffeine_cutoff'
  | 'melatonin_gate'
  | 'sleep_rest';

export interface SkyHorizonBand {
  id: CircadianPhaseId;
  label: string;
  shortLabel: string;
  startMinute: number;
  endMinute: number;
  startTime: string;
  endTime: string;
  recommendedEnergy: TimeBlockEnergy;
  scienceCue: string;
}

export interface TimeBlockTask {
  id: string;
  title: string;
  category: string;
  estimatedDurationMinutes: number;
  actualDurationMinutes: number;
  scheduledTime: string; // HH:mm
  plannedEndTime?: string;
  date: string; // YYYY-MM-DD
  completed: boolean;
  status: BlockStatus;
  inTimeline: boolean;
  energy: TimeBlockEnergy;
  scopeVariant: BlockScopeVariant;
  minimumMinutes?: number;
  standardMinutes?: number;
  stretchMinutes?: number;
  bufferMinutes?: number;
  isProtectedRecovery?: boolean;
  checklist: { id: string; text: string; done: boolean }[];
  woopObstacle?: string;
  woopPlan?: string;
  notes?: string;
  outcome?: 'completed' | 'partly_done' | 'interrupted';
  linkedEntityType?: 'habit' | 'domain' | 'cycle' | 'target' | 'exploration' | 'system' | 'recall' | 'roadmap';
  linkedEntityId?: string;
  reminderEnabled?: boolean;
  updatedAt?: number;
}

export interface ActiveTimerSession {
  sessionId: string;
  blockId: string;
  title: string;
  category: string;
  plannedMinutes: number;
  remainingSeconds: number;
  elapsedSeconds: number;
  phase: 'work' | 'rest' | 'paused';
  startedAtMs: number;
  woopObstacle?: string;
  woopPlan?: string;
}

export interface UnplannedTimeLog {
  id: string;
  date: string;
  title: string;
  startTime: string;
  durationMinutes: number;
  category: string;
  outcome: 'productive' | 'recovery' | 'interruption';
  notes?: string;
}

export interface FutureHorizonPlan {
  id: string;
  title: string;
  startDate: string;
  endDate?: string;
  startTime?: string;
  location?: string;
  done: boolean;
}

export interface DomainBaseline {
  status: 'not_measured' | 'measured';
  currentScore: number; // 0..10
  targetScore: number; // 0..10
  ifThenCue: string;
  woopObstacle: string;
  qualitativeNotes: string;
  lastAssessedDate?: string;
}

export interface TransformationDomain {
  id: string;
  key: string;
  name: string;
  category: 'vitality' | 'competence' | 'relatedness';
  vision: string;
  desiredOutcome: string;
  whyItMatters: string;
  baseline: DomainBaseline;
  linkedHabitIds: string[];
  linkedTargetIds: string[];
  linkedBlockIds: string[];
  updatedAt: number;
}

export interface TransformationCycle {
  id: string;
  title: string;
  domainIds: string[];
  durationDays: 7 | 30 | 60 | 90;
  startDate: string;
  endDate: string;
  status: 'active' | 'completed';
  weeklyFocusCue: string;
  reflectionNotes?: string;
  createdAt: number;
}

export interface CompoundingPoint {
  date: string;
  delta: number;
  value: number;
}

export interface CompoundingMetric {
  id: string;
  title: string;
  unit: string;
  baselineValue: number;
  targetValue: number;
  currentValue: number;
  linkedHabitId?: string;
  linkedCategory?: string;
  autoCreditEnabled: boolean;
  cumulativeHistory: CompoundingPoint[];
}

export interface ExplorationItem {
  id: string;
  title: string;
  description: string;
  domainKey: string;
  status: 'idea' | 'researching' | 'testing' | 'committed' | 'archived';
  priority: 'low' | 'medium' | 'high';
  estimatedMinutes: number;
  researchQuestions: { id: string; question: string; answer: string; resolved: boolean }[];
  microPilotStartDate?: string;
  linkedBlockId?: string;
  linkedGoalId?: string;
}

export interface TargetMilestone {
  id: string;
  title: string;
  completed: boolean;
}

export interface MeasurableTarget {
  id: string;
  title: string;
  domainKey: string;
  unit: string;
  currentValue: number;
  targetValue: number;
  status: 'active' | 'completed';
  milestones: TargetMilestone[];
}

export interface RoadmapMilestone {
  id: string;
  title: string;
  done: boolean;
}

export interface RoadmapGoal {
  id: string;
  title: string;
  domainId: string;
  horizon: '30d' | '90d' | '1y';
  why: string;
  status: 'active' | 'paused' | 'completed';
  milestones: RoadmapMilestone[];
}

export interface BookResource {
  id: string;
  title: string;
  author: string;
  totalPages: number;
  currentPage: number;
  domainKey: string;
  status: 'reading' | 'queued' | 'finished';
  keyTakeaway: string;
}

export interface CalisthenicsExercise {
  id: string;
  name: string;
  pattern: 'push' | 'pull' | 'legs' | 'core' | 'mobility';
  currentLevel: number;
  targetReps: string;
  sessionsCompleted: number;
  lastLoggedDate?: string;
}

export interface ScreenTimeSession {
  id: string;
  date: string;
  appCategory: string;
  minutes: number;
  intentional: boolean;
}

export interface RelationshipContact {
  id: string;
  name: string;
  circle: 'family' | 'close_friend' | 'mentor' | 'community';
  cadenceDays: number;
  lastContactDate: string;
  note: string;
}

export interface LearnedItem {
  id: string;
  title: string;
  takeaway: string;
  prompt: string;
  answer: string;
  pillarId: string;
  easeFactor: number;
  intervalDays: number;
  repetitions: number;
  nextReviewDate: string;
}

export interface LifeSystem {
  id: string;
  name: string;
  domainKey: string;
  cadence: 'daily' | 'weekdays' | 'weekly';
  anchorCue: string;
  minimumAction: string;
  standardAction: string;
  stretchAction: string;
  recoveryFallback: string;
  lastLoggedDate?: string;
  lastLoggedLevel?: BlockScopeVariant;
  streakDays: number;
}

export interface VirtueRecord {
  date: string;
  virtues: Record<string, boolean>;
  eveningReflection: string;
}

export interface JournalEntry {
  id: string;
  d: string;
  m: number; // mood 1..5
  type: 'daily_reflection' | 'cbt_reframe' | 'stoic_evening' | 'gratitude';
  t: string;
  tags: string[];
  linkedEntityLabels: string[];
  timestamp: number;
}

export interface UrgeRecord {
  id: string;
  d: string;
  trigger: string;
  preIntensity: number;
  postIntensity: number;
  strategy: string;
  sensations: string[];
  timestamp: number;
}

export interface ReminderItem {
  id: string;
  title: string;
  time: string;
  days: number[];
  enabled: boolean;
  hardAlarm: boolean;
  category: string;
}

export interface OfflinePluginItem {
  id: string;
  name: string;
  summary: string;
  slot: 'today' | 'timeblocking' | 'insights';
  enabled: boolean;
  steps: string[];
  runsCount: number;
}

export interface ThemePersonalization {
  presetId: ThemePresetId;
  density: LayoutDensityId;
  isDarkMode: boolean;
}

export interface AppState {
  v: number;
  profileName: string;
  coreStatement: string;
  sprintTitle: string;
  coins: number;
  lowEnergyMode: boolean;
  mvdModeEnabled: boolean;
  pinLockEnabled: boolean;
  circadianConfig: CircadianConfig;
  themePersonalization: ThemePersonalization;
  nodes: NodeItem[];
  ev: EventRecord[];
  habitStacks: HabitStackLink[];
  timeBlocks: TimeBlockTask[];
  activeTimer: ActiveTimerSession | null;
  unplannedTimeLogs: UnplannedTimeLog[];
  futureHorizonPlans: FutureHorizonPlan[];
  connectedDomains: TransformationDomain[];
  transformationCycles: TransformationCycle[];
  compoundingMetrics: CompoundingMetric[];
  explorationItems: ExplorationItem[];
  measurableTargets: MeasurableTarget[];
  roadmapGoals: RoadmapGoal[];
  bookResources: BookResource[];
  calisthenicsExercises: CalisthenicsExercise[];
  screenTimeSessions: ScreenTimeSession[];
  relationshipContacts: RelationshipContact[];
  learnedItems: LearnedItem[];
  systems: LifeSystem[];
  virtueRecords: VirtueRecord[];
  jr: JournalEntry[];
  urges: UrgeRecord[];
  reminders: ReminderItem[];
  plugins: OfflinePluginItem[];
  dayNotes: Record<string, string>;
}
