export type ThemePresetId =
  | 'ink_ember_default'
  | 'editorial_paper'
  | 'nordic_slate'
  | 'solaris_warmth'
  | 'compact_grid';

export type LayoutDensityId = 'compact' | 'comfortable' | 'spacious';

export type PrimaryDestinationId = 'today' | 'plan' | 'learn' | 'vault' | 'you';

export type PlanSectionId = 'overview' | 'timeblocking' | 'roadmap' | 'systems' | 'targets';
export type LearnSectionId = 'continue' | 'domains' | 'courses' | 'finance' | 'resources';
export type VaultSectionId = 'journal' | 'knowledge' | 'resources' | 'records' | 'mindmap';
export type YouSectionId = 'overview' | 'insights' | 'money' | 'body' | 'settings';

export type SanctuaryRouteId =
  | 'today'
  | 'plan'
  | 'learn'
  | 'vault'
  | 'you'
  | 'timeblocking'
  | 'growth'
  | 'insights'
  | 'reflect'
  | 'money'
  | 'urge'
  | 'ai_hub'
  | 'settings'
  | 'reminders'
  | 'plugins'
  | 'plugin_editor'
  | 'plugin_detail';

export type GrowthHubId =
  | 'systems'
  | 'domains'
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

export type TimeBlockingModeId = 'today' | 'week' | 'month' | 'inbox' | 'review' | 'now' | 'plan';
export type PlanCanvasModeId = 'sky_stream' | 'solar_dial' | 'week';

export type TimeBlockEnergy = 'deep' | 'steady' | 'calm';
export type BlockScopeVariant = 'minimum' | 'standard' | 'stretch';
export type BlockStatus = 'planned' | 'inProgress' | 'paused' | 'completed' | 'skipped';

export interface NodeItem {
  id: string;
  n: string; // name
  e: string; // emoji or short marker
  p: string; // parent id ('0' = root pillar, or parent node id)
  g: number; // daily goal count
  nature: 'pillar' | 'habit' | 'skill' | 'technique' | 'concept' | 'course';
  masteryStage?: 'novice' | 'practitioner' | 'adept';
  masteryLevel?: number; // 0..10
  importance?: 'critical' | 'high' | 'medium' | 'low';
  routineTime?: 'morning' | 'afternoon' | 'evening' | 'anytime';
  anchorCue?: string;
  ifThenAnchor?: string;
  whyLearn?: string;
  lifeBenefits?: string;
  note?: string;
  targetDeadline?: string;
  color?: string;
  order?: number;
  isEssentialMvd?: boolean;
  archived?: boolean;
  isArchived?: boolean;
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
  // Mind Map integrative cross-link fields (synced with Native)
  triggerHabitId?: string;
  followUpHabitId?: string;
  promptMessage?: string;
  momentumBonusXp?: number;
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

export type BlockLinkedEntityType =
  | 'habit'
  | 'domain'
  | 'cycle'
  | 'target'
  | 'exploration'
  | 'system'
  | 'recall'
  | 'roadmap'
  | 'reading'
  | 'workout'
  | 'relationship'
  | 'virtue'
  | 'node'
  | 'money_pillar';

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
  linkedEntityType?: BlockLinkedEntityType;
  linkedEntityId?: string;
  linkedSystemId?: string;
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
  status: 'not_measured' | 'measured' | 'reassessed';
  currentScore: number; // 0..10 (subjective self-rating only valid when measured/reassessed)
  targetScore: number; // 0..10
  ifThenCue: string;
  woopObstacle: string;
  qualitativeNotes: string;
  lastAssessedDate?: string;
  assessmentCount?: number;
  previousScore?: number | null;
  previousAssessedDate?: string | null;
}

export interface TransformationDomain {
  id: string; // canonical `domain_${key}`
  key: string;
  name: string;
  icon: string;
  accentHex: string;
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
  subtasks?: { id: string; title: string; done: boolean }[];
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
  direction?: 'increase' | 'decrease'; // support reduction ceilings cleanly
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
  notes?: { id: string; date: string; text: string }[];
}

export interface BookChapter {
  id: string;
  title: string;
  summary: string;
  read: boolean;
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
  chapters: BookChapter[];
  favorite?: boolean;
  quotes?: string[];
  userNotes?: string;
}

export interface VideoCourseItem {
  id: string;
  title: string;
  instructor: string;
  platform: string;
  durationSeconds: number;
  watchedSeconds: number;
  completed: boolean;
  favorite?: boolean;
  userNotes?: string;
  domainKey: string;
}

export interface ExercisePersonalBest {
  maxReps?: number;
  maxWeightKg?: number;
  bestVolumeKg?: number;
  lastPerformedDate?: string;
}

export interface CalisthenicsExercise {
  id: string;
  name: string;
  pattern: 'push' | 'pull' | 'legs' | 'core' | 'mobility';
  equipment: string;
  currentLevel: number;
  targetReps: string;
  defaultSets: number;
  defaultReps: number;
  defaultWeightKg?: number;
  defaultRestSeconds: number;
  formCues: string[];
  sessionsCompleted: number;
  lastLoggedDate?: string;
  personalBest?: ExercisePersonalBest;
}

export interface WorkoutSetLog {
  setNumber: number;
  reps: number;
  weightKg: number;
  rpe?: number;
  isCompleted: boolean;
}

export interface WorkoutExerciseLog {
  exerciseId: string;
  exerciseName: string;
  pattern: CalisthenicsExercise['pattern'];
  sets: WorkoutSetLog[];
}

export interface WorkoutRoutineTemplate {
  id: string;
  name: string;
  description: string;
  movementPatterns: CalisthenicsExercise['pattern'][];
  estimatedMinutes: number;
  exercises: {
    exerciseId: string;
    sets: number;
    targetReps: number;
    targetWeightKg?: number;
    restSeconds: number;
  }[];
}

export interface WorkoutSessionRecord {
  id: string;
  date: string;
  timestamp: number;
  routineName: string;
  routineId?: string;
  durationMinutes: number;
  totalVolumeReps: number;
  totalVolumeKg: number;
  overallRpe: number;
  exercises: WorkoutExerciseLog[];
  newPersonalBests: string[];
  notes?: string;
}

export interface ScreenTimeSession {
  id: string;
  date: string;
  appCategory: string;
  minutes: number;
  dailyCeilingMinutes?: number;
  intentional: boolean;
}

export interface RelationshipContact {
  id: string;
  name: string;
  circle: 'family' | 'close_friend' | 'mentor' | 'community';
  cadenceDays: number;
  lastContactDate: string;
  preferredChannel?: 'call' | 'message' | 'in_person';
  note: string;
  totalCheckIns?: number;
}

export interface GoodDeedRecord {
  id: string;
  date: string;
  title: string;
  recipient: string;
  notes?: string;
}

export interface LearnedItem {
  id: string;
  title: string;
  takeaway: string;
  prompt: string;
  answer: string;
  pillarId: string;
  category?: string;
  sourceType?: 'concept' | 'bias' | 'communication' | 'selfhelp' | 'reading' | 'video' | 'experience';
  easeFactor: number;
  intervalDays: number;
  repetitions: number;
  nextReviewDate: string;
  teachBackNote?: string;
}

export interface FeynmanAttempt {
  id: string;
  topicId: string;
  topicTitle: string;
  modeId: string;
  explanationText: string;
  confidence1to5: number;
  difficulty: 'hard' | 'fuzzy' | 'good' | 'easy';
  missingPieceNote: string;
  date: string;
  nextReviewDate: string;
  timestamp: number;
}

export interface SystemReviewRecord {
  date: string;
  effectiveness1to5: number;
  note: string;
}

export interface LifeSystem {
  id: string;
  name: string;
  icon: string;
  domainKey: string;
  cadence: 'daily' | 'weekdays' | 'weekly';
  anchorCue: string;
  purpose: string;
  minimumAction: string;
  standardAction: string;
  stretchAction: string;
  recoveryFallback: string;
  lowEnergyPlan?: string;
  badMoodPlan?: string;
  timePressurePlan?: string;
  travelFallback?: string;
  interruptionPlan?: string;
  status: 'active' | 'paused' | 'archived';
  pausedReason?: string;
  pausedNote?: string;
  linkedHabitIds?: string[];
  linkedTargetIds?: string[];
  lastLoggedDate?: string;
  lastLoggedLevel?: BlockScopeVariant;
  streakDays: number;
  missCountWeek?: number;
  reviewLogs?: SystemReviewRecord[];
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
  emotionLabels?: string[];
  linkedEntityLabels: string[];
  folder?: 'active' | 'archived' | 'trash';
  timestamp: number;
}

export type JournalEntryTypeId = JournalEntry['type'];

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

export interface AntiGoalItem {
  id: string;
  name: string;
  category: 'digital' | 'nutrition' | 'sleep' | 'spend' | 'focus';
  triggerCue: string;
  replacementAction: string;
  cleanStreakDays: number;
  lastCleanDate: string;
  slipsToday: number;
}

export interface ReminderItem {
  id: string;
  title: string;
  time: string;
  days: number[];
  enabled: boolean;
  hardAlarm: boolean;
  category: string;
  intervalDays?: number;
  deliveryMode?: 'normal' | 'hard' | 'gentle';
  snoozeMinutes?: number;
}

export interface QuietHoursConfig {
  enabled: boolean;
  startTime: string;
  endTime: string;
  channels: {
    routines: boolean;
    targets: boolean;
    relationships: boolean;
    screenCurfew: boolean;
    caffeineCutoff: boolean;
    learning: boolean;
  };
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

export interface RewardStoreItem {
  id: string;
  title: string;
  description: string;
  costCoins: number;
  category: 'treat' | 'leisure' | 'rest_shield' | 'custom';
  isShield?: boolean;
  cooldownHours: number;
  lastRedeemedAt?: number;
}

export interface RewardRedemptionEntry {
  id: string;
  rewardId: string;
  rewardTitle: string;
  costCoins: number;
  date: string;
  timestamp: number;
}

export interface WeeklyQuestItem {
  id: string;
  title: string;
  description: string;
  category: 'vitality' | 'focus' | 'learning' | 'resilience';
  targetCount: number;
  currentProgress: number;
  rewardCoins: number;
  rewardXp: number;
  isCompleted: boolean;
  isClaimed: boolean;
  weekStartDate: string;
}

export interface HabitContract {
  id: string;
  targetHabitId: string;
  targetHabitName: string;
  stakedCoins: number;
  startDate: string;
  targetDays: number;
  status: 'active' | 'won' | 'forfeited';
  multiplierReward: number;
  completedDates: string[];
  protectedDates: string[];
}

export interface DailyXpPaceDay {
  dateStr: string;
  rawXpEarned: number;
  awardedXp: number;
  coinsEarned: number;
  actionCounts: Record<string, number>;
}

export interface EcosystemRippleEvent {
  id: string;
  dateStr: string;
  timestampMs: number;
  sourceHub: string;
  actionTitle: string;
  summary: string;
  affectedHubs: string[];
  xpDelta: number;
  coinsDelta: number;
  isUndone: boolean;
}

export interface ThemePersonalization {
  presetId: ThemePresetId;
  density: LayoutDensityId;
  isDarkMode: boolean;
}

export interface MorningRoutinePlayerConfig {
  id: string;
  name: string;
  lastCompletedDate?: string;
  steps: { id: string; name: string; durationSeconds: number; linkedHabitId?: string }[];
}

export interface AppState {
  v: number;
  profileName: string;
  coreStatement: string;
  sprintTitle: string;
  coins: number;
  restDayShields: number;
  dailyXpSoftCap: number;
  dailyXpHardCap: number;
  lowEnergyMode: boolean;
  mvdModeEnabled: boolean;
  pinLockEnabled: boolean;
  lockReviews?: boolean;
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
  videoResources: VideoCourseItem[];
  calisthenicsExercises: CalisthenicsExercise[];
  workoutTemplates: WorkoutRoutineTemplate[];
  workoutSessions: WorkoutSessionRecord[];
  screenTimeSessions: ScreenTimeSession[];
  relationshipContacts: RelationshipContact[];
  goodDeeds: GoodDeedRecord[];
  learnedItems: LearnedItem[];
  feynmanAttempts: FeynmanAttempt[];
  systems: LifeSystem[];
  virtueRecords: VirtueRecord[];
  jr: JournalEntry[];
  urges: UrgeRecord[];
  antiGoals: AntiGoalItem[];
  reminders: ReminderItem[];
  quietHours: QuietHoursConfig;
  plugins: OfflinePluginItem[];
  rewardCatalog: RewardStoreItem[];
  rewardHistory: RewardRedemptionEntry[];
  weeklyQuests: WeeklyQuestItem[];
  habitContracts: HabitContract[];
  xpLimiterLedger: Record<string, DailyXpPaceDay>;
  ecosystemFeed: EcosystemRippleEvent[];
  morningRoutine: MorningRoutinePlayerConfig;
  dayNotes: Record<string, string>;
  moneyPillar?: MoneyPillarState;
  wholeLifeProgress?: WholeLifeProgressState;
  clxLibrary?: ClxLibraryState;
  cxextState?: CxextPlatformState;
  curatedLibrary?: CuratedLibraryState;
}

// ============================================================================
// Money & Venture Pillar Types (parity with Native MoneyPillarModels.kt)
// Integer minor units (e.g. poisha/cents) for zero floating-point drift.
// ============================================================================

export type MoneyTabId =
  | 'overview'
  | 'ledger'
  | 'learn'
  | 'models'
  | 'programs'
  | 'ventures'
  | 'tools';

export type MoneyFinanceScope = 'personal' | 'business';

export type MoneyAccountKind =
  | 'cash'
  | 'bank'
  | 'mobile_wallet'
  | 'card'
  | 'asset'
  | 'liability';

export type MoneyTxDirection =
  | 'income'
  | 'expense'
  | 'owner_draw'
  | 'owner_contribution'
  | 'transfer';

export type MoneyTxStatus =
  | 'received'
  | 'expected'
  | 'invoiced'
  | 'paid'
  | 'committed'
  | 'recurring_due'
  | 'cancelled';

export type MoneyVentureModelKind =
  | 'employment_career'
  | 'freelancing_services'
  | 'ai_automation_agency'
  | 'software_dev_agency'
  | 'saas_subscription'
  | 'ai_product_startup'
  | 'digital_products'
  | 'affiliate_marketing'
  | 'ecommerce'
  | 'content_media'
  | 'investing_education';

export type MoneyVentureStatus =
  | 'evaluating'
  | 'validating'
  | 'active'
  | 'paused'
  | 'retired';

export type MoneyLeadStage =
  | 'discovered'
  | 'contacted'
  | 'replied'
  | 'call'
  | 'proposal_sent'
  | 'won'
  | 'lost'
  | 'paused';

export type MoneyDeliveryStatus =
  | 'scoped'
  | 'in_progress'
  | 'in_review'
  | 'revisions'
  | 'delivered'
  | 'completed'
  | 'cancelled';

export type MoneyContentStage =
  | 'idea'
  | 'research'
  | 'script'
  | 'record'
  | 'edit'
  | 'review'
  | 'scheduled'
  | 'published'
  | 'retro';

export type MoneyExerciseKind =
  | 'multiple_choice'
  | 'unit_economics_calc'
  | 'decision_check'
  | 'reflection';

export interface MoneyCurrencySpec {
  code: string;
  symbol: string;
  label: string;
  minorDigits: number;
}

export interface MoneyFxReferenceRate {
  id: string;
  fromCurrency: string;
  toCurrency: string;
  rate: number;
  asOfDate: string;
  note: string;
}

export interface MoneyAccount {
  id: string;
  name: string;
  scope: MoneyFinanceScope;
  kind: MoneyAccountKind;
  currencyCode: string;
  openingBalanceMinor: number;
  notes: string;
  archived: boolean;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyTransaction {
  id: string;
  dateStr: string;
  scope: MoneyFinanceScope;
  direction: MoneyTxDirection;
  status: MoneyTxStatus;
  amountMinor: number;
  currencyCode: string;
  category: string;
  accountId: string | null;
  toAccountId: string | null;
  ventureId: string | null;
  deliveryId: string | null;
  counterparty: string;
  note: string;
  isEssential: boolean;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyCommitment {
  id: string;
  title: string;
  scope: MoneyFinanceScope;
  direction: MoneyTxDirection;
  amountMinor: number;
  currencyCode: string;
  cadenceDays: number;
  nextDueDateStr: string;
  category: string;
  isEssential: boolean;
  active: boolean;
  ventureId: string | null;
  note: string;
  createdAtMs: number;
}

export interface MoneyBudgetCap {
  id: string;
  scope: MoneyFinanceScope;
  category: string;
  currencyCode: string;
  monthlyCapMinor: number;
  note: string;
}

export type MoneyEvidenceStrength =
  | 'unverified'
  | 'weak'
  | 'moderate'
  | 'strong'
  | 'operational';

export type MoneyEvidenceType =
  | 'legacy_note'
  | 'desk_research'
  | 'social_engagement'
  | 'verbal_interest'
  | 'customer_interview'
  | 'direct_feedback'
  | 'qualified_lead'
  | 'waitlist_signup'
  | 'letter_of_intent'
  | 'existing_commitment'
  | 'pre_order'
  | 'paid_pilot'
  | 'actual_sale'
  | 'repeat_purchase'
  | 'retention_usage';

export type MoneyEvidenceOutcome = 'positive' | 'mixed' | 'negative' | 'inconclusive';

export type MoneyValidationStage =
  | 'hypothesis'
  | 'researching'
  | 'evidence_collected'
  | 'testing'
  | 'validated_for_limited_test'
  | 'operationally_demonstrated';

/**
 * Structured, privacy-minimal validation evidence linked to a MoneyVenture opportunity.
 * Avoid storing third-party personal data (emails, phone numbers, home addresses, full names).
 */
export interface MoneyOpportunityEvidence {
  id: string;
  opportunityId: string;
  type: MoneyEvidenceType;
  observedDateStr: string;
  sourceChannel: string;
  observationCount: number;
  outcome: MoneyEvidenceOutcome;
  note: string;
  /** Always re-derived from `type` on sanitize/evaluation to prevent tampering. */
  strength: MoneyEvidenceStrength;
  supportingLink?: string;
  isExperiment?: boolean;
  experimentTitle?: string;
  experimentCriteria?: string;
  linkedTransactionId?: string | null;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyOpportunityScorecard {
  /** Self-rated 1..5 attractiveness rating (does NOT validate market demand alone). */
  problemClarity: number;
  /** Self-rated 1..5 estimate (does NOT validate market demand alone). */
  demandEvidence: number;
  skillFit: number;
  timeFeasibility: number;
  capitalRiskSafety: number;
  marginPotential: number;
  /** Legacy unstructured note preserved as unverified history; never advances stage. */
  evidenceNote: string;
  biggestRisk: string;
  nextValidationTest: string;
  evaluatedDateStr: string;
}

export interface MoneyVenture {
  id: string;
  name: string;
  modelKind: MoneyVentureModelKind;
  status: MoneyVentureStatus;
  currencyCode: string;
  problemStatement: string;
  targetAudience: string;
  distributionChannel: string;
  weeklyHoursBudget: number;
  monthlyBudgetMinor: number;
  systemsAndSopNote: string;
  delegationNote: string;
  pauseOrOverrideReason: string;
  scorecard: MoneyOpportunityScorecard;
  linkedGoalId: string | null;
  linkedRoadmapGoalId: string | null;
  linkedSkillId: string | null;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyOffer {
  id: string;
  ventureId: string;
  title: string;
  targetCustomer: string;
  deliverables: string;
  turnaroundDays: number;
  revisionLimit: number;
  priceMinor: number;
  currencyCode: string;
  estimatedCostMinor: number;
  active: boolean;
  note: string;
  createdAtMs: number;
}

export interface MoneyLead {
  id: string;
  ventureId: string;
  name: string;
  channel: string;
  stage: MoneyLeadStage;
  offerId: string | null;
  estimatedValueMinor: number;
  currencyCode: string;
  nextFollowUpDateStr: string;
  lastContactDateStr: string;
  note: string;
  linkedContactId: string | null;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyClientDelivery {
  id: string;
  ventureId: string;
  clientName: string;
  projectTitle: string;
  status: MoneyDeliveryStatus;
  agreedFeeMinor: number;
  currencyCode: string;
  deadlineDateStr: string;
  deliverablesSummary: string;
  revisionNotes: string;
  leadId: string | null;
  linkedTimeBlockId: string | null;
  completedDateStr: string;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyPortfolioItem {
  id: string;
  ventureId: string | null;
  title: string;
  kind: 'sample' | 'case_study' | 'prototype' | 'template';
  formatOrStack: string;
  urlOrRef: string;
  outcomeNote: string;
  createdDateStr: string;
}

export interface MoneyContentItem {
  id: string;
  ventureId: string | null;
  title: string;
  platform: string;
  stage: MoneyContentStage;
  hookOrAngle: string;
  ctaGoal: string;
  targetDateStr: string;
  metricNote: string;
  linkedTimeBlockId: string | null;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface MoneyMilestone {
  id: string;
  title: string;
  category: 'resilience' | 'income' | 'venture' | 'wealth' | 'learning';
  targetAmountMinor: number | null;
  currentAmountMinor: number | null;
  currencyCode: string;
  targetDateStr: string;
  achieved: boolean;
  achievedDateStr: string;
  note: string;
  ventureId: string | null;
  linkedGoalId: string | null;
  linkedRoadmapGoalId: string | null;
  createdAtMs: number;
}

export interface MoneySelfAssessment {
  awarenessLevel: number;
  budgetingConfidence: number;
  earningClarity: number;
  riskAwareness: number;
  emergencyRunwayTargetMonths: number;
  targetSavingsRatePercent: number;
  monthlyEssentialExpenseMinor: number;
  currencyCode: string;
  moneyMindsetNote: string;
  checkedBiases: string[];
  updatedDateStr: string;
}

export interface MoneyLessonProgress {
  lessonId: string;
  explored: boolean;
  exercisePassed: boolean;
  reflectionSubmitted: boolean;
  completedDateStr: string;
  lastAttemptMs: number;
}

export interface MoneyExerciseAttempt {
  id: string;
  exerciseId: string;
  lessonId: string;
  selectedOptionIndex: number | null;
  numericAnswer: string;
  reflectionText: string;
  passed: boolean;
  feedback: string;
  dateStr: string;
  timestampMs: number;
}

export interface MoneyProgrammeProgress {
  programmeId: string;
  startedDateStr: string;
  completedMilestoneIds: string[];
  milestoneNotes: Record<string, string>;
  retroCompleted: boolean;
  retroClientsWon: number;
  retroRevenueMinor: number;
  retroCurrencyCode: string;
  retroLessonsLearned: string;
  retroNextDecision: string;
  updatedAtMs: number;
}

export interface MoneyForecastInputs {
  currencyCode: string;
  startingCashMinor: number;
  monthlyIncomeMinor: number;
  monthlyExpenseMinor: number;
  conservativeIncomeFactor: number;
  stretchIncomeFactor: number;
  horizonMonths: number;
}

export interface MoneyUnitEconomicsInputs {
  currencyCode: string;
  priceMinor: number;
  variableCostMinor: number;
  monthlyFixedCostMinor: number;
  monthlyMarketingSpendMinor: number;
  newCustomersPerMonth: number;
  avgCustomerLifespanMonths: number;
}

export interface MoneyPillarState {
  activeTab: MoneyTabId;
  primaryCurrencyCode: string;
  maxActiveVentures: number;
  activePathwayId: string;
  privacyMasked: boolean;
  accounts: MoneyAccount[];
  transactions: MoneyTransaction[];
  commitments: MoneyCommitment[];
  budgetCaps: MoneyBudgetCap[];
  optInFxRates: MoneyFxReferenceRate[];
  ventures: MoneyVenture[];
  opportunityEvidence?: MoneyOpportunityEvidence[];
  offers: MoneyOffer[];
  leads: MoneyLead[];
  deliveries: MoneyClientDelivery[];
  portfolioItems: MoneyPortfolioItem[];
  contentItems: MoneyContentItem[];
  milestones: MoneyMilestone[];
  selfAssessment: MoneySelfAssessment;
  lessonProgress: Record<string, MoneyLessonProgress>;
  exerciseAttempts: MoneyExerciseAttempt[];
  competencyStages: Record<string, number>;
  programmeProgress: Record<string, MoneyProgrammeProgress>;
  forecastInputs: MoneyForecastInputs;
  unitEconomicsInputs: MoneyUnitEconomicsInputs;
  selectedTrackId: string;
  selectedLessonId: string;
  selectedVentureId: string | null;
  lastUpdatedMs: number;
}

// ============================================================================
// Whole-Life 16-Domain Development System
// ============================================================================

export type WholeLifePillarGroup = 'body' | 'mind' | 'craft' | 'life';

export type WholeLifeEpistemicTag =
  | 'established_finding'
  | 'practical_framework'
  | 'scientific_theory'
  | 'needs_sourcing';

export interface WholeLifeCompetency {
  id: string;
  domainId: string;
  title: string;
  observableIndicator: string;
}

export interface WholeLifeLesson {
  id: string;
  domainId: string;
  title: string;
  durationMinutes: number;
  epistemicTag: WholeLifeEpistemicTag;
  summary: string;
  keyPrinciples: string[];
  commonTrap: string;
  recallPrompt: string;
  recallAnswer: string;
}

export interface WholeLifeExercise {
  id: string;
  domainId: string;
  prompt: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

export interface WholeLifeDomainSpec {
  id: string;
  order: number;
  title: string;
  shortTitle: string;
  pillarGroup: WholeLifePillarGroup;
  linkedScorecardKeys: string[];
  linkedGrowthHub: GrowthHubId;
  linkedRoute?: SanctuaryRouteId;
  specialActionLabel?: string;
  summary: string;
  whyItMatters: string;
  nonClinicalBoundaryNote: string;
  microChallengeTitle: string;
  defaultBlockCategory: string;
  defaultBlockMinutes: number;
  competencies: WholeLifeCompetency[];
  lessons: WholeLifeLesson[];
  exercise: WholeLifeExercise;
}

export type WholeLifeBaselineStatus = 'not_assessed' | 'self_assessed' | 'reassessed';

export type WholeLifeAssessmentState =
  | 'not_assessed'
  | 'self_assessed'
  | 'evidence_backed'
  | 'reassessed';

export interface WholeLifeActionRecord {
  id: string;
  domainId: string;
  loggedAtMs: number;
  dateStr: string;
  note?: string;
}

export interface WholeLifeProgressState {
  activeDomainId: string;
  completedLessonIds: string[];
  completedExerciseIds: string[];
  practicalActionCounts: Record<string, number>;
  practicalActionLogs?: WholeLifeActionRecord[];
  updatedAtMs: number;
}

export interface WholeLifeDomainReadiness {
  domain: WholeLifeDomainSpec;
  baselineStatus: WholeLifeBaselineStatus;
  assessmentState: WholeLifeAssessmentState;
  assessmentStateLabel: string;
  baselineScoreAvg: number | null;
  targetScoreAvg: number | null;
  completedLessons: number;
  totalLessons: number;
  exercisePassed: boolean;
  actionsLogged: number;
  creditedActionDays: number;
  duplicateActionsFiltered: number;
  completedGoalsCount: number;
  plannedGoalsCount: number;
  completedBlocksCount: number;
  plannedBlocksCount: number;
  skippedBlocksCount: number;
  cancelledBlocksCount: number;
  knowledgePts: number;
  exercisePts: number;
  actionPts: number;
  commitmentPts: number;
  evidenceIndexPct: number;
  evidenceBacked: boolean;
  evidenceQualityLabel: string;
  evidenceRecencyLabel: string;
  contributedSummary: string;
  selfReportedSummary: string;
  completedSummary: string;
  unknownSummary: string;
  missingEvidenceItems: string[];
  planningExcludedSummary: string;
  nextStepHint: string;
}

export interface WholeLifePortfolioSummary {
  domains: WholeLifeDomainReadiness[];
  avgEvidenceIndexPct: number;
  assessedDomainsCount: number;
  evidenceBackedDomainsCount: number;
  masteredExercisesCount: number;
  completedLessonsCount: number;
  totalLessonsCount: number;
  strongestDomain: WholeLifeDomainReadiness | null;
  bottleneckDomain: WholeLifeDomainReadiness | null;
}

// ============================================================================
// G4: Universal .clx Learning Experience Engine
// ============================================================================

export type ClxOfflineCapability = 'FULL_OFFLINE' | 'HYBRID_ONLINE_VIDEO';

export type ClxExerciseKind =
  | 'RECALL_CARD'
  | 'FEYNMAN_EXPLAIN'
  | 'SCENARIO_DECISION'
  | 'TIMED_DRILL'
  | 'REAL_WORLD_CHALLENGE';

export interface ClxMediaSlot {
  id: string;
  label: string;
  kind: 'external_video' | 'local_image' | 'local_audio';
  externalUrl?: string;
  localRef?: string;
  durationSec?: number;
  requiresInternet: boolean;
}

export interface ClxExerciseSpec {
  id: string;
  kind: ClxExerciseKind;
  prompt: string;
  options?: string[];
  correctIndex?: number;
  explanation: string;
  recommendedMinutes?: number;
  rubricLevels?: string[];
}

export interface ClxLearningUnit {
  id: string;
  title: string;
  summaryMarkdown: string;
  keyTakeaways: string[];
  durationMinutes: number;
  mediaSlots: ClxMediaSlot[];
  exercise: ClxExerciseSpec;
  recommendedPrerequisites: string[];
}

export interface ClxModuleSpec {
  id: string;
  title: string;
  description: string;
  units: ClxLearningUnit[];
}

export interface ClxManifest {
  packageId: string;
  schemaVersion: number;
  contentVersion: string;
  title: string;
  subtitle: string;
  domainTags: string[];
  license: string;
  attribution: string;
  difficultyRange: string;
  prerequisites: string[];
  offlineCapabilities: ClxOfflineCapability;
  nonAdvisoryNote?: string;
}

export interface ClxPackage {
  manifest: ClxManifest;
  modules: ClxModuleSpec[];
}

export interface ClxTimestampNote {
  id: string;
  packageId: string;
  unitId: string;
  seconds: number;
  text: string;
  promotedToRecallId?: string;
  createdAtMs: number;
}

export interface ClxPackageProgress {
  completedUnitIds: string[];
  exerciseResults: Record<string, { passed: boolean; chosenIndex?: number; rubricLevel?: number; note?: string; updatedAtMs: number }>;
  bookmarks: string[];
  timestampNotes: ClxTimestampNote[];
  prereqOverrides: string[];
  lastUnitId?: string;
  updatedAtMs: number;
}

export interface ClxImportDiff {
  packageId: string;
  previousVersion: string | null;
  incomingVersion: string;
  addedUnitIds: string[];
  updatedUnitIds: string[];
  unchangedUnitIds: string[];
  preservedProgressCount: number;
  preservedNotesCount: number;
}

export interface ClxLibraryState {
  activePackageId: string;
  packages: Record<string, ClxPackage>;
  progressByPackage: Record<string, ClxPackageProgress>;
  updatedAtMs: number;
}

// ============================================================================
// G6: Declarative .cxext Extension Platform & Guided Studio
// ============================================================================

export type CxextProvenance = 'BUILTIN' | 'USER_CREATED' | 'UNVERIFIED_LOCAL';

export type CxextStatus = 'ACTIVE' | 'PAUSED' | 'QUARANTINED';

export type CxextUiPrimitiveType =
  | 'Screen'
  | 'Card'
  | 'Row'
  | 'Column'
  | 'Text'
  | 'MetricBadge'
  | 'InputField'
  | 'Toggle'
  | 'Select'
  | 'TimerWidget'
  | 'Checklist'
  | 'AudioCueButton'
  | 'ChartSparkline';

export type CxextAstOp =
  | 'set_state'
  | 'increment'
  | 'append_log'
  | 'filter_list'
  | 'aggregate'
  | 'if_else'
  | 'emit_evidence'
  | 'open_route'
  | 'propose_plan_block';

export interface CxextUiNode {
  id: string;
  type: CxextUiPrimitiveType;
  label?: string;
  stateKey?: string;
  value?: string;
  options?: string[];
  actionId?: string;
  children?: CxextUiNode[];
}

export interface CxextActionRule {
  id: string;
  triggerLabel: string;
  op: CxextAstOp;
  targetKey?: string;
  value?: string | number | boolean;
  delta?: number;
  conditionKey?: string;
  conditionEquals?: string | number | boolean;
  routeTarget?: SanctuaryRouteId;
}

export interface CxextManifest {
  id: string;
  name: string;
  summary: string;
  schemaVersion: number;
  extensionVersion: string;
  minCoreApiVersion: string;
  provenance: CxextProvenance;
  templateKind: 'tracker' | 'drill_timer' | 'decision_matrix' | 'checklist' | 'habit_companion' | 'custom';
  capabilities: string[];
  stateSchema: Record<string, 'number' | 'string' | 'boolean' | 'list'>;
  screens: Array<{ id: string; title: string; root: CxextUiNode }>;
  rules: CxextActionRule[];
}

export interface CxextInstalledExtension {
  manifest: CxextManifest;
  grantedCapabilities: string[];
  status: CxextStatus;
  errorCount: number;
  lastError?: string;
  state: Record<string, unknown>;
  logs: Array<{ id: string; text: string; timestampMs: number }>;
  remindersSentToday: number;
  remindersDateStr: string;
  installedAtMs: number;
  updatedAtMs: number;
}

export interface CxextPlatformState {
  extensions: Record<string, CxextInstalledExtension>;
  activeExtensionId: string | null;
  updatedAtMs: number;
}

// ============================================================================
// G7: Safe AI Gateway Offline Prompt Packager & Proposal Diff
// ============================================================================

export type AiGatewayTaskType =
  | 'SummarizeVideoNotes'
  | 'GenerateRecallPrompts'
  | 'RoleplayCommunicationScenario'
  | 'ExtractStudyPlan'
  | 'ScaffoldExtension'
  | 'ScaffoldClxModule'
  | 'AnalyzeVoiceTranscript';

export interface AiGatewaySensitiveItemRef {
  id: string;
  category: 'journal' | 'voice' | 'money';
  label: string;
  excerpt: string;
}

export interface AiActionProposal {
  id: string;
  taskType: AiGatewayTaskType;
  title: string;
  summary: string;
  diffLines: Array<{ field: string; before?: string; after: string }>;
  actionKind: 'create_recall_card' | 'create_time_block' | 'install_clx_draft' | 'install_cxext_draft' | 'note_only';
  payload: Record<string, unknown>;
  provenance: 'AI-Generated Draft';
  disclaimer: string;
  sourceCitations: string[];
  status: 'pending' | 'applied' | 'dismissed';
  createdAtMs: number;
}

// ============================================================================
// Curated Resources & Research Packs (Prompt 6 — Canonical Additive Model)
// Zero-fabrication: unknown metadata remains null/undefined.
// Extensible resource kind: known constants + unknown custom strings preserved.
// ============================================================================

export type KnownCuratedResourceKind =
  | 'web_article'
  | 'official_docs'
  | 'academic_paper'
  | 'book'
  | 'book_chapter'
  | 'course'
  | 'tutorial'
  | 'video'
  | 'podcast'
  | 'dataset'
  | 'tool'
  | 'report'
  | 'pdf'
  | 'ebook'
  | 'research_note'
  | 'curated_collection';

export type CuratedResourceKind = KnownCuratedResourceKind | (string & {});

export type ResourceStudyStatus = 'queued' | 'reading' | 'paused' | 'completed' | 'archived';

export type ResourceDifficulty = 'foundations' | 'intermediate' | 'advanced';

export type ResourceProvenanceKind =
  | 'manual'
  | 'android_share'
  | 'browser_share'
  | 'deep_research_pack'
  | 'file_import'
  | 'ai_suggestion'
  | 'legacy_adapter';

export type ResourceVerificationStatus =
  | 'unverified'
  | 'verified_by_user'
  | 'metadata_fetched'
  | 'broken_link';

export type ResearchSourceRole =
  | 'primary'
  | 'secondary'
  | 'review'
  | 'opinion'
  | 'documentation'
  | 'data';

export type ResearchEvidenceStrength =
  | 'unknown'
  | 'preliminary'
  | 'moderate'
  | 'strong'
  | 'conflicting';

export type ResearchClaimStatus =
  | 'supported'
  | 'uncertain'
  | 'contradictory'
  | 'open_question';

export interface ResourceIdentifiers {
  doi?: string | null;
  isbn?: string | null;
  arxivId?: string | null;
  pmid?: string | null;
  other?: Record<string, string>;
}

export interface ResourceEntityLink {
  type: string;
  id: string;
  label?: string;
}

export interface ResourceHighlight {
  id: string;
  text: string;
  locator?: string | null;
  createdAtMs: number;
}

export interface ResourceGeneratedSummary {
  text: string;
  isGenerated: true;
  modelOrOrigin: string;
  sourceReferenceIds: string[];
  createdAtMs: number;
}

export interface ResourceCitationMetadata {
  formatted?: string | null;
  bibtexKey?: string | null;
  attributionNote?: string | null;
}

export interface LegacyResourceRef {
  store: 'book' | 'video' | 'course' | 'clx' | 'exploration' | 'saved_link';
  sourceId: string;
}

export type ClassificationStatus =
  | 'unclassified'
  | 'auto_applied'
  | 'needs_review'
  | 'confirmed'
  | 'rejected';

export type ClassificationConfidenceTier = 'high' | 'medium' | 'low';

export interface ClassificationEvidence {
  field: string;
  signal: string;
  target: string;
  weight: number;
  reason: string;
}

export interface ResourceClassificationState {
  status: ClassificationStatus;
  classifierVersion: string;
  origin: string; // 'deterministic' | 'ai:<provider>' | 'user'
  suggestedKind?: CuratedResourceKind | null;
  suggestedDomainIds: string[];
  suggestedPdDomainIds: string[];
  suggestedMoneyTrackIds: string[];
  suggestedDifficulty?: ResourceDifficulty | null;
  suggestedAudience?: string | null;
  suggestedTags: string[];
  suggestedEntityLinks: ResourceEntityLink[];
  confidence: number;
  confidenceTier: ClassificationConfidenceTier;
  evidence: ClassificationEvidence[];
  rationale: string;
  evaluatedAtMs: number;
}

export interface ClassificationCorrectionRecord {
  resourceId: string;
  canonicalKey: string;
  hostKey?: string | null;
  acceptedDomainIds: string[];
  rejectedDomainIds: string[];
  confirmedKind?: CuratedResourceKind | null;
  userTags: string[];
  correctedAtMs: number;
}

export interface CuratedResourceRecord {
  id: string;
  kind: CuratedResourceKind;
  title: string;
  subtitle?: string | null;
  description?: string | null;
  canonicalUrl?: string | null;
  sourceUrl?: string | null;
  author?: string | null;
  publisher?: string | null;
  publishedDate?: string | null;
  accessedDate?: string | null;
  language?: string | null;
  durationSeconds?: number | null;
  pageCount?: number | null;
  format?: string | null;
  sourceIdentity?: string | null;
  thumbnailUrl?: string | null;
  identifiers: ResourceIdentifiers;
  tags: string[];
  domainId?: string | null;
  skillId?: string | null;
  difficulty?: ResourceDifficulty | null;
  intendedAudience?: string | null;
  prerequisites: string[];
  linkedEntities: ResourceEntityLink[];
  userNotes: string;
  highlights: ResourceHighlight[];
  status: ResourceStudyStatus;
  progressPercent?: number | null;
  favorite: boolean;
  inStudyQueue: boolean;
  archived: boolean;
  provenance: ResourceProvenanceKind;
  verificationStatus: ResourceVerificationStatus;
  mergedFromIds: string[];
  duplicateOfId?: string | null;
  generatedSummary?: ResourceGeneratedSummary | null;
  citation?: ResourceCitationMetadata | null;
  legacyRef?: LegacyResourceRef | null;
  classification?: ResourceClassificationState | null;
  extraMetadata?: Record<string, string>;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface ResearchPackReference {
  id: string;
  resourceId: string;
  role: ResearchSourceRole;
  citationText?: string | null;
  sourceType?: CuratedResourceKind | null;
  author?: string | null;
  publisher?: string | null;
  publishedDate?: string | null;
  url?: string | null;
  identifier?: string | null;
  evidenceNotes: string;
  userAnnotation: string;
}

export interface ResearchClaim {
  id: string;
  statement: string;
  referenceIds: string[];
  evidenceStrength: ResearchEvidenceStrength;
  confidenceNote?: string | null;
  status: ResearchClaimStatus;
  isGenerated: boolean;
}

export interface ResearchSynthesis {
  sourceFacts: string;
  interpretation: string;
  openQuestions: string[];
  citationIds: string[];
  isGenerated: boolean;
  generatedOrigin?: string | null;
}

export interface ResearchPack {
  id: string;
  title: string;
  researchQuestion: string;
  scope: string;
  intendedOutcome: string;
  date: string;
  references: ResearchPackReference[];
  claims: ResearchClaim[];
  synthesis: ResearchSynthesis;
  tags: string[];
  archived: boolean;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface CuratedMergeUndoRecord {
  mergeId: string;
  primaryId: string;
  secondaryId: string;
  primaryBefore: CuratedResourceRecord;
  secondaryBefore: CuratedResourceRecord;
  mergedAtMs: number;
}

export interface CuratedLibraryState {
  version: 1;
  resources: CuratedResourceRecord[];
  researchPacks: ResearchPack[];
  mergeHistory: CuratedMergeUndoRecord[];
  deletedArchive: CuratedResourceRecord[];
  classificationCorrections?: ClassificationCorrectionRecord[];
}




