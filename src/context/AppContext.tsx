import React, { createContext, useContext, useState, useEffect, useCallback, useMemo, useRef, ReactNode } from 'react';
import confetti from 'canvas-confetti';
import {
  AppState,
  JournalEntry,
  UrgeItem,
  NodeItem,
  CircadianConfig,
  BackupSnapshot,
  WeeklyQuest,
  RoadmapGoal,
  RoadmapStep,
  RoadmapTag,
  MeasurableTarget,
  ActivityRecord,
  SharedTag,
  TargetStatus,
  ExerciseItem,
  WorkoutRoutineTemplate,
  WorkoutSessionRecord,
  WorkoutExerciseLog,
  ReadingSessionRecord,
  BookResourceItem,
  VideoResourceItem,
  ScreenTimeCategory,
  ScreenTimeAppUsage,
  ScreenTimeSessionRecord,
  ImpactDeedRecord,
  RelationshipContact,
  ContactChannel,
  AdaptiveReminderItem,
  AdaptiveReminderSettings,
  MultiDayAlarm,
  AutoBackupLogEntry,
  ConnectedGoal,
  ConnectedTask,
  ConnectedTimeBlock,
  TransformationDomain,
  TransformationCycle,
  CycleCompletionChoice,
  ProgressEventRecord,
  TaskPriority,
  TimeBlockOutcome,
  TaskStatus,
  TaskPillar,
  PeriodReviewEntry,
  ThemePersonalizationSettings,
  InterfaceStylePreset,
  LayoutDensity,
  ExplorationItem,
  AdvancedReminder,
  QuietHourSchedule,
  WorkoutTimerConfig,
  FrictionLogEntry,
  TimeBlockTask,
  LearnedItem,
  FutureHorizonPlan,
  LifeSystem,
  normalizeLifeSystem,
  RecallAttempt
} from '../types';

import { SeedData } from '../data/seedData';
import { DateUtils } from '../utils/dateUtils';
import { soundManager } from '../utils/soundHaptics';
import { calculateSM2, createDefaultLearnedItem } from '../utils/spacedRepetitionEngine';
import { verifyPin } from '../utils/pinSecurity';
import {
  DEFAULT_ADAPTIVE_REMINDER_SETTINGS,
  generateAdaptiveReminders,
  isWithinQuietHours,
  isWithinMultiScheduleQuietHours,
  sendAdaptiveWebNotification
} from '../utils/adaptiveReminderEngine';
import {
  nativeReminderBridge,
  normalizeDeliveryMode,
  NativePermissionStatus,
  NativeReminderPayload,
  NativeAlarmActionEvent
} from '../services/nativeReminderBridge';
import {
  AppVariantId,
  AppVariantConfig,
  APP_VARIANTS,
  getActiveVariantId,
  setActiveVariantId
} from '../config';
import { storagePersistence } from '../services/storagePersistence';
import { SM2Algorithm } from '../utils/sm2Algorithm';
import { syncWorkoutToTimeline, loadTimeBlockingState, parseTimeMinutes } from '../utils/timeBlockingEngine';
import { getReliableDate, getReliableTodayStr, getReliableCurrentMinutes } from '../utils/networkTime';
import {
  calculateGoalProgress,
  createProgressEvent,
  createInitialTransformationDomains,
  createTransformationCycle,
  createDomainActionTimeBlock,
  timeBlockTaskToConnectedTask,
  linkHabitToDomain,
  unlinkHabitFromDomain,
  linkSkillToDomain,
  unlinkSkillFromDomain
} from '../services/relationshipEngine';
import {
  calculateAdvanceReminderTimestamp,
  formatOffsetLabel,
  parseLocalDateTime
} from '../utils/horizonPlanningEngine';
import { deleteNodeSubtree } from '../utils/betaViewModels';

export type NavigationTab = 'today' | 'timeblocking' | 'body' | 'workout' | 'growth' | 'systems' | 'mindmap' | 'reflect' | 'insights' | 'skills' | 'learn' | 'urge' | 'stats' | 'journal' | 'videos' | 'books' | 'studio' | 'settings' | 'things_learned';

interface AppContextType {
  state: AppState;
  setState: React.Dispatch<React.SetStateAction<AppState>>;
  currentVariant: AppVariantId;
  variantConfig: AppVariantConfig;
  switchVariant: (variantId: AppVariantId) => Promise<void>;
  isVariantModalOpen: boolean;
  setIsVariantModalOpen: (open: boolean) => void;
  activeTab: NavigationTab;
  setActiveTab: (tab: NavigationTab) => void;
  level: number;
  currentXp: number;
  neededXp: number;
  rankTitle: string;
  totalXp: number;
  awardXp: (amount: number, reason?: string) => void;
  awardCoins: (amount: number) => void;
  deductCoins: (amount: number) => boolean;
  toggleHabit: (habitId: string, customXp?: number) => void;
  incrementCountHabit: (habitId: string, delta: number) => void;
  updateSliderHabit: (habitId: string, level: number) => void;
  togglePillar: (pillarId: string) => void;
  claimWeeklyQuest: (questId: string) => void;
  createPillar: (pillarData: {
    name: string;
    emoji: string;
    color?: string;
    description?: string;
  }) => void;
  updatePillar: (id: string, updates: Partial<NodeItem>) => void;
  deletePillar: (id: string) => void;
  reorderPillars: (orderedIds: string[]) => void;
  moveSkillNode: (skillId: string, newParentId: string) => void;
  archivePillar: (id: string, isArchived: boolean) => void;
  saveJournalEntry: (
    entryText: string,
    mood: number,
    tags: string[],
    options?: { date?: string; entryId?: string; timeBlockingSessionDate?: string }
  ) => void;
  addGoodDeed: (target: 'self' | 'others', text: string) => void;
  logUrgeWave: (waveData: {
    trigger: string;
    preIntensity: number;
    postIntensity: number;
    want: string;
    choice: string;
    note: string;
    somaticSensations: string[];
    contextTags: string[];
    outcomeStatus: 'SURFED' | 'RESISTED' | 'PARTIAL_LAPSE' | 'FULL_LAPSE';
    durationSeconds: number;
  }) => void;
  recordAntiGoalSlip: (id: string) => void;
  advanceAntiGoalStreak: (id: string) => void;
  updateLifeSprintMilestone: (idx: number) => void;
  updateCircadianConfig: (cfg: Partial<CircadianConfig>) => void;
  updatePinConfig: (enabled: boolean, hash: string, lockJournal: boolean, lockUrges: boolean, lockAppLaunch: boolean, lockReviews?: boolean) => void;
  unlockWithPin: (pin: string) => Promise<boolean>;
  isUnlocked: boolean;
  lockNow: () => void;
  toggleLowEnergy: () => void;
  mvdModeEnabled: boolean;
  setMvdModeEnabled: (enabled: boolean) => void;
  toggleMvdMode: () => void;
  mvdEssentialTaskIds: string[];
  setMvdEssentialTaskIds: (ids: string[]) => void;
  frictionLogs: FrictionLogEntry[];
  systems: LifeSystem[];
  addLifeSystem: (input: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => LifeSystem;
  updateLifeSystem: (id: string, updates: Partial<LifeSystem>) => void;
  pauseLifeSystem: (id: string, reason?: LifeSystem['pausedReason'], note?: string) => void;
  resumeLifeSystem: (id: string) => void;
  archiveLifeSystem: (id: string) => void;
  deleteLifeSystem: (id: string) => void;
  learnedItems: LearnedItem[];
  futureHorizonPlans: FutureHorizonPlan[];
  addFutureHorizonPlan: (plan: FutureHorizonPlan) => void;
  updateFutureHorizonPlan: (plan: FutureHorizonPlan) => void;
  deleteFutureHorizonPlan: (planId: string) => void;
  toggleHorizonChecklistItem: (planId: string, itemId: string) => void;
  addLearnedItem: (item: Partial<LearnedItem> & { title: string; takeaway: string }) => void;

  updateLearnedItem: (id: string, updates: Partial<LearnedItem>) => void;
  deleteLearnedItem: (id: string) => void;
  reviewLearnedItem: (id: string, grade: number) => void;
  recordRecallAttempt: (attempt: Omit<RecallAttempt, 'id' | 'createdAt'> & { sourceType?: 'learnStack' | 'learnedItems'; intervalDays?: number }) => RecallAttempt;
  triggerAlarmPreview: (title?: string) => void;
  updateTimeBlocks: (tasks: TimeBlockTask[]) => void;
  dispatch: (action: any) => void;
  logFriction: (entry: FrictionLogEntry) => void;
  nativePermissions: NativePermissionStatus;
  refreshNativePermissions: () => Promise<void>;
  toggleTheme: () => void;
  teachBackLearnItem: (id: string, explanation: string, masteryRating: number) => void;
  updateBookChapter: (bookId: string, chapterId: string, read: boolean) => void;
  saveBookNote: (bookId: string, note: string) => void;
  saveVideoNote: (videoId: string, note: string) => void;
  addVideoResource: (video: Omit<VideoResourceItem, 'id' | 'isFavorite' | 'playCount'> & { isFavorite?: boolean }) => void;
  deleteVideoResource: (videoId: string) => void;
  toggleVideoFavorite: (videoId: string) => void;
  logVideoStudySession: (videoId: string, minutes: number, notes?: string) => void;
  createBackupSnapshot: (label: string) => void;
  restoreBackupSnapshot: (snapshotId: string) => boolean;
  exportStateJson: () => string;
  importStateJson: (json: string) => boolean;
  savePeriodReview: (review: Omit<PeriodReviewEntry, 'id' | 'completedAt' | 'xpAwarded' | 'coinsAwarded'>) => PeriodReviewEntry;
  deletePeriodReview: (reviewId: string) => void;
  restoreFromValidatedState: (newState: AppState) => Promise<void>;
  factoryResetData: () => Promise<void>;
  addSkillNode: (node: Omit<NodeItem, 'id'>) => void;
  updateSkillNode: (id: string, updates: Partial<NodeItem>) => void;
  deleteSkillNode: (id: string) => void;
  toggleLowEnergyEssential: (id: string) => void;
  addRoadmapGoal: (goal: Omit<RoadmapGoal, 'id' | 'createdAt' | 'updatedAt'>) => void;
  updateRoadmapGoal: (id: string, updates: Partial<RoadmapGoal>) => void;
  deleteRoadmapGoal: (id: string) => void;
  addRoadmapStep: (step: Omit<RoadmapStep, 'id' | 'createdAt' | 'updatedAt'>) => void;
  updateRoadmapStep: (id: string, updates: Partial<RoadmapStep>) => void;
  deleteRoadmapStep: (id: string) => void;
  toggleRoadmapStepComplete: (id: string) => void;
  addRoadmapTag: (name: string, color: string) => void;
  deleteRoadmapTag: (id: string) => void;

  // Progression Lab & Unified Activity Log
  addMeasurableTarget: (target: Omit<MeasurableTarget, 'id' | 'createdAt' | 'updatedAt' | 'currentProgress'>) => void;
  updateMeasurableTarget: (id: string, updates: Partial<MeasurableTarget>) => void;
  deleteMeasurableTarget: (id: string) => void;
  toggleTargetStatus: (id: string, newStatus: TargetStatus) => void;
  toggleTargetMilestone: (targetId: string, milestoneId: string) => void;
  logActivityRecord: (data: {
    title: string;
    domain: ActivityRecord['domain'];
    value: number;
    unit: string;
    durationMinutes?: number;
    targetId?: string | null;
    skillId?: string | null;
    roadmapGoalId?: string | null;
    notes?: string;
    tagIds: string[];
    isPlanned?: boolean;
    metadata?: Record<string, any>;
  }) => void;
  deleteActivityRecord: (id: string) => void;
  addSharedTag: (tag: Omit<SharedTag, 'id'>) => void;
  updateSharedTag: (id: string, updates: Partial<SharedTag>) => void;
  deleteSharedTag: (id: string) => void;

  // Workout & Physical Training Progression
  saveWorkoutSession: (session: {
    routineName: string;
    routineId?: string | null;
    durationMinutes: number;
    exercises: WorkoutExerciseLog[];
    overallRpe?: number;
    notes?: string;
    date?: string;
  }) => void;
  deleteWorkoutSession: (id: string) => void;
  addCustomExercise: (exercise: Omit<ExerciseItem, 'id' | 'isCustom'>) => void;
  deleteCustomExercise: (id: string) => void;
  addWorkoutTemplate: (template: Omit<WorkoutRoutineTemplate, 'id' | 'isCustom' | 'createdAt'>) => void;
  deleteWorkoutTemplate: (id: string) => void;

  // Reading & Knowledge Progression
  logReadingSession: (session: {
    bookId?: string | null;
    bookTitle: string;
    author?: string;
    startPage: number;
    endPage: number;
    durationMinutes: number;
    notes?: string;
    favoriteQuote?: string;
    date?: string;
  }) => void;
  deleteReadingSession: (id: string) => void;
  addCustomBook: (book: Omit<BookResourceItem, 'id' | 'isCustom'>) => void;
  updateBookResource: (bookId: string, updates: Partial<BookResourceItem>) => void;
  updateBookReadingStatus: (bookId: string, status: BookResourceItem['status'], userRating?: number) => void;
  updateVideoResource: (videoId: string, updates: Partial<VideoResourceItem>) => void;

  // Digital Wellbeing & Screen-Time Progression
  logScreenTimeSession: (session: {
    appName: string;
    appId?: string;
    category: ScreenTimeCategory;
    durationMinutes: number;
    isIntentional: boolean;
    notes?: string;
    triggerCue?: string;
    date?: string;
  }) => void;
  deleteScreenTimeSession: (id: string) => void;
  addScreenTimeApp: (app: Omit<ScreenTimeAppUsage, 'id'>) => void;
  updateScreenTimeApp: (id: string, updates: Partial<ScreenTimeAppUsage>) => void;
  deleteScreenTimeApp: (id: string) => void;

  // Daily Impact & Meaningful Actions Progression
  logImpactDeed: (deed: Omit<ImpactDeedRecord, 'id' | 'timestamp' | 'xpEarned' | 'coinsEarned' | 'activityRecordId'>) => void;
  deleteImpactDeed: (id: string) => void;
  addRelationshipContact: (contact: Omit<RelationshipContact, 'id' | 'totalCheckIns'>) => void;
  updateRelationshipContact: (id: string, updates: Partial<RelationshipContact>) => void;
  deleteRelationshipContact: (id: string) => void;
  logRelationshipCheckIn: (contactId: string, notes?: string, channel?: ContactChannel) => void;

  // Adaptive Reminder Hub
  activeReminders: AdaptiveReminderItem[];
  isReminderModalOpen: boolean;
  setIsReminderModalOpen: (open: boolean) => void;
  updateAdaptiveReminderSettings: (updates: Partial<AdaptiveReminderSettings>) => void;
  snoozeReminder: (reminderId: string, durationMinutes: number) => void;
  dismissReminderForToday: (reminderId: string) => void;
  clearReminderSnooze: (reminderId: string) => void;

  // Multi-Day Alarms
  addMultiDayAlarm: (alarm: Omit<MultiDayAlarm, 'id'>) => void;
  updateMultiDayAlarm: (id: string, updates: Partial<MultiDayAlarm>) => void;
  deleteMultiDayAlarm: (id: string) => void;
  toggleMultiDayAlarm: (id: string) => void;

  // BQ-007: Unified Tasks, Goals & Time Blocks
  addConnectedTask: (task: Omit<ConnectedTask, 'id' | 'createdAt' | 'updatedAt'>) => ConnectedTask;
  updateConnectedTask: (id: string, updates: Partial<ConnectedTask>) => void;
  deleteConnectedTask: (id: string) => void;
  toggleConnectedTaskStatus: (id: string) => void;

  addConnectedGoal: (goal: Omit<ConnectedGoal, 'id' | 'createdAt' | 'updatedAt' | 'progressPercent'>) => ConnectedGoal;
  updateConnectedGoal: (id: string, updates: Partial<ConnectedGoal>) => void;
  deleteConnectedGoal: (id: string) => void;
  toggleGoalMilestone: (goalId: string, milestoneId: string) => void;

  addConnectedTimeBlock: (block: Omit<ConnectedTimeBlock, 'id' | 'createdAt' | 'updatedAt'>) => ConnectedTimeBlock;
  updateConnectedTimeBlock: (id: string, updates: Partial<ConnectedTimeBlock>) => void;
  deleteConnectedTimeBlock: (id: string) => void;
  completeTimeBlock: (id: string, actualDurationMinutes?: number) => void;
  rescheduleTimeBlock: (id: string, newDate: string, newStartTime: string, newDurationMinutes?: number) => void;

  // Milestone 5: Looks & Life Maxing — Transformation Studio
  updateTransformationDomain: (id: string, updates: Partial<TransformationDomain>) => void;
  linkHabitToTransformationDomain: (domainId: string, habitId: string) => void;
  unlinkHabitFromTransformationDomain: (domainId: string, habitId: string) => void;
  linkSkillToTransformationDomain: (domainId: string, skillId: string) => void;
  unlinkSkillFromTransformationDomain: (domainId: string, skillId: string) => void;
  addTransformationCycle: (cycle: Omit<TransformationCycle, 'id' | 'createdAt' | 'updatedAt'>) => TransformationCycle;
  updateTransformationCycle: (id: string, updates: Partial<TransformationCycle>) => void;
  completeTransformationCycle: (id: string, choice: CycleCompletionChoice, reflection?: string) => void;
  scheduleDomainAction: (domainId: string, actionTitle: string, durationMinutes?: number, dateStr?: string, startTime?: string) => ConnectedTimeBlock;

  isActionSheetOpen: boolean;
  setIsActionSheetOpen: (open: boolean) => void;
  isCopilotOpen: boolean;
  setIsCopilotOpen: (open: boolean) => void;
  isExportModalOpen: boolean;
  setIsExportModalOpen: (open: boolean) => void;
  isQuickAddOpen: boolean;
  setIsQuickAddOpen: (open: boolean) => void;
  quickAddInitialTab: 'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system';
  quickAddPrefill: { date?: string; startTime?: string; duration?: number; title?: string };
  openQuickAdd: (
    tab?: 'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system',
    prefill?: { date?: string; startTime?: string; duration?: number; title?: string }
  ) => void;
  showToast: (msg: string) => void;
  toastMessage: string | null;

  // Next-Phase: Theme Personalization & Interface Styles
  updateThemePersonalization: (updates: Partial<ThemePersonalizationSettings>) => void;
  setScreenLayoutOverride: (screenId: string, stylePreset: InterfaceStylePreset, density?: LayoutDensity) => void;
  clearScreenLayoutOverride: (screenId: string) => void;

  // Next-Phase: Universal Custom Tags
  addUniversalTag: (tag: Omit<SharedTag, 'id'>) => SharedTag;

  // Next-Phase: Exploration & Research Hub ("Things I Want To Do")
  addExplorationItem: (item: Omit<ExplorationItem, 'id' | 'createdAt' | 'updatedAt'>) => ExplorationItem;
  updateExplorationItem: (id: string, updates: Partial<ExplorationItem>) => void;
  deleteExplorationItem: (id: string) => void;
  convertExplorationToTaskOrGoal: (id: string, type: 'task' | 'goal') => void;

  // Next-Phase: Advanced Reminders & Alarms
  addAdvancedReminder: (reminder: Omit<AdvancedReminder, 'id' | 'createdAt' | 'updatedAt' | 'snoozeCount'>) => AdvancedReminder;
  updateAdvancedReminder: (id: string, updates: Partial<AdvancedReminder>) => void;
  deleteAdvancedReminder: (id: string) => void;
  triggerAlarmModal: (reminder: AdvancedReminder) => void;
  activeAlarmReminder: AdvancedReminder | null;
  dismissActiveAlarm: (awardReward?: boolean) => void;
  snoozeActiveAlarm: (minutes: number) => void;
  addQuietHourSchedule: (schedule: Omit<QuietHourSchedule, 'id'>) => QuietHourSchedule;
  updateQuietHourSchedule: (id: string, updates: Partial<QuietHourSchedule>) => void;
  deleteQuietHourSchedule: (id: string) => void;
  toggleQuietHourSchedule: (id: string) => void;

  // Next-Phase: Workout Preparation Timer
  updateWorkoutTimerConfig: (updates: Partial<WorkoutTimerConfig>) => void;
}

const AppContext = createContext<AppContextType | undefined>(undefined);

const STORAGE_KEY = 'bloomquest_state_v22';

export const AppProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [currentVariant, setCurrentVariant] = useState<AppVariantId>(() => getActiveVariantId());
  const [isVariantModalOpen, setIsVariantModalOpen] = useState<boolean>(false);

  const [state, setState] = useState<AppState>(() => {
    try {
      const activeVar = getActiveVariantId();
      const variantKey = `selfcare_hero_${activeVar}_hardware_state`;
      const saved = localStorage.getItem(variantKey) ||
                    localStorage.getItem(STORAGE_KEY) ||
                    localStorage.getItem('bloomquest_state_v21') ||
                    localStorage.getItem('bloomquest_state_v20') ||
                    localStorage.getItem('bloomquest_state_v19');
      if (saved) {
        const parsed = JSON.parse(saved);
        const candidate = parsed.data || parsed;
        if (candidate && (candidate.v || candidate.nodes)) {
          storagePersistence.ensureCompleteSchema(candidate);
          return candidate;
        }
      }
    } catch {
      // ignore
    }
    return SeedData.createInitialState();
  });

  const stateRef = useRef<AppState>(state);
  stateRef.current = state;
  const toastTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const firedAlertKeysRef = useRef<Set<string>>(new Set());
  const lastNativeSyncSignatureRef = useRef<string>('');

  const [activeTab, setActiveTab] = useState<NavigationTab>('today');
  const [isActionSheetOpen, setIsActionSheetOpen] = useState<boolean>(false);
  const [isCopilotOpen, setIsCopilotOpen] = useState<boolean>(false);
  const [isExportModalOpen, setIsExportModalOpen] = useState<boolean>(false);
  const [isQuickAddOpen, setIsQuickAddOpen] = useState<boolean>(false);
  const [quickAddInitialTab, setQuickAddInitialTab] = useState<'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system'>('task');
  const [quickAddPrefill, setQuickAddPrefill] = useState<{ date?: string; startTime?: string; duration?: number; title?: string }>({});

  const openQuickAdd = (
    tab: 'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system' = 'task',
    prefill: { date?: string; startTime?: string; duration?: number; title?: string } = {}
  ) => {
    setQuickAddInitialTab(tab);
    setQuickAddPrefill(prefill);
    setIsQuickAddOpen(true);
  };

  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [isUnlocked, setIsUnlocked] = useState<boolean>(!state.pinLockEnabled || !state.lockAppLaunch);

  // Reconcile and load hardware persistence (IndexedDB + SharedPreferences) on mount or variant change
  useEffect(() => {
    let isMounted = true;
    storagePersistence.loadState(currentVariant).then(loadedState => {
      if (isMounted && loadedState) {
        setState(loadedState);
      }
    });
    return () => { isMounted = false; };
  }, [currentVariant]);

  // Dual-Layer Hardware Persistence on state mutations
  useEffect(() => {
    storagePersistence.persistState(currentVariant, state);
  }, [currentVariant, state]);

  // Automated 24-Hour Daily JSON Backup Check on App Launch
  useEffect(() => {
    const ONE_DAY_MS = 24 * 60 * 60 * 1000;
    const now = Date.now();
    const lastCheck = state.lastAutoBackupCheck || 0;

    if (now - lastCheck > ONE_DAY_MS) {
      const todayStr = DateUtils.todayStr();
      const stateString = JSON.stringify(state);
      const sizeBytes = new Blob([stateString]).size;

      const autoSnapshot: BackupSnapshot = {
        id: 'snap_auto_' + now,
        timestamp: now,
        label: `Auto-Backup: Daily Safety (${todayStr})`,
        level,
        xp: currentXp,
        skillsCount: state.nodes.filter(n => n.p !== '0').length,
        stateJson: stateString
      };

      const logEntry: AutoBackupLogEntry = {
        id: 'ab_' + now,
        date: todayStr,
        timestamp: now,
        sizeBytes,
        status: 'success'
      };

      setState(prev => ({
        ...prev,
        snapshots: [autoSnapshot, ...(prev.snapshots || [])].slice(0, 15),
        autoBackupLogs: [logEntry, ...(prev.autoBackupLogs || [])].slice(0, 30),
        lastAutoBackupCheck: now
      }));

      setTimeout(() => {
        showToast('🛡️ Automated daily safety backup created');
      }, 1500);
    }
  }, []);

  const switchVariant = async (newVariant: AppVariantId) => {
    setCurrentVariant(newVariant);
    setActiveVariantId(newVariant);
    const variantState = await storagePersistence.loadState(newVariant);
    setState(variantState);
  };

  const variantConfig = useMemo(() => {
    return APP_VARIANTS[currentVariant] || APP_VARIANTS.core;
  }, [currentVariant]);

  // Sync HTML theme class, style presets, and CSS variables (Per Spec Priority 3)
  useEffect(() => {
    // 1. Dark vs Light Mode
    if (state.isDarkMode) {
      document.body.classList.remove('light');
      document.body.classList.add('dark');
      document.documentElement.classList.remove('light');
      document.documentElement.classList.add('dark');
    } else {
      document.body.classList.remove('dark');
      document.body.classList.add('light');
      document.documentElement.classList.remove('dark');
      document.documentElement.classList.add('light');
    }

    // 2. Active Style Preset and Layout Density
    const personalization = state.themePersonalization;
    const presetId: InterfaceStylePreset = personalization?.preset || personalization?.activePreset || 'modern_glass';
    const densityId: LayoutDensity = personalization?.density || personalization?.layoutDensity || 'comfortable';

    document.body.dataset.preset = presetId;
    document.body.dataset.density = densityId;

    const root = document.documentElement;
    const body = document.body;
    const isDark = state.isDarkMode;

    const PRESET_VARS: Record<InterfaceStylePreset, {
      dark: Record<string, string>;
      light: Record<string, string>;
    }> = {
      modern_glass: {
        dark: {
          '--bg-canvas': '#121513',
          '--bg-canvas-subtle': '#181E19',
          '--surface-card': '#1B221C',
          '--surface-card-warm': '#222B23',
          '--surface-card-sunlit': '#263127',
          '--surface-elevated': '#242F25',
          '--surface-glass': 'rgba(27, 34, 28, 0.88)',
          '--surface-glass-border': 'rgba(54, 69, 55, 0.6)',
          '--border-subtle': '#283329',
          '--border-default': '#364537',
          '--border-active': '#87A96B',
          '--accent-primary': '#87A96B',
          '--accent-sage': '#87A96B',
          '--accent-sage-light': '#232C25',
          '--accent-amber': '#E5A93C',
          '--accent-amber-light': '#332515',
          '--text-primary': '#F4F7F2',
          '--text-secondary': '#B2C2B5',
          '--text-muted': '#7B8F7F',
          '--color-surface-card': '#1B221C',
          '--color-surface-dark': '#121513',
          '--color-surface-border': '#283329',
          '--color-text-main': '#F4F7F2',
          '--color-text-muted': '#7B8F7F',
          '--color-sage-primary': '#87A96B'
        },
        light: {
          '--bg-canvas': '#FAF6EF',
          '--bg-canvas-subtle': '#F4EFE6',
          '--surface-card': '#FFFFFF',
          '--surface-card-warm': '#FFFDF9',
          '--surface-card-sunlit': '#FFF8EE',
          '--surface-elevated': '#FFFFFF',
          '--surface-glass': 'rgba(255, 253, 249, 0.88)',
          '--surface-glass-border': 'rgba(223, 216, 200, 0.7)',
          '--border-subtle': '#EBE4D5',
          '--border-default': '#DFD8C8',
          '--border-active': '#4A6B53',
          '--accent-primary': '#4A6B53',
          '--accent-sage': '#4A6B53',
          '--accent-sage-light': '#EBF3ED',
          '--accent-amber': '#D9822B',
          '--accent-amber-light': '#FDF3E7',
          '--text-primary': '#1C241D',
          '--text-secondary': '#4D5C50',
          '--text-muted': '#77887A',
          '--color-surface-card': '#FFFFFF',
          '--color-surface-dark': '#FAF6EF',
          '--color-surface-border': '#EBE4D5',
          '--color-text-main': '#1C241D',
          '--color-text-muted': '#77887A',
          '--color-sage-primary': '#4A6B53'
        }
      },
      clean_minimal: {
        dark: {
          '--bg-canvas': '#0B0F0C',
          '--bg-canvas-subtle': '#111712',
          '--surface-card': '#141A15',
          '--surface-card-warm': '#1A221B',
          '--surface-card-sunlit': '#1E281F',
          '--surface-elevated': '#1F2921',
          '--surface-glass': 'rgba(20, 26, 21, 0.95)',
          '--surface-glass-border': 'rgba(45, 56, 42, 0.8)',
          '--border-subtle': '#1F2920',
          '--border-default': '#2C3A2E',
          '--border-active': '#A3C287',
          '--accent-primary': '#A3C287',
          '--accent-sage': '#A3C287',
          '--accent-sage-light': '#1C2619',
          '--accent-amber': '#F59E0B',
          '--accent-amber-light': '#2E200B',
          '--text-primary': '#FFFFFF',
          '--text-secondary': '#CBD6C7',
          '--text-muted': '#80917B',
          '--color-surface-card': '#141A15',
          '--color-surface-dark': '#0B0F0C',
          '--color-surface-border': '#1F2920',
          '--color-text-main': '#FFFFFF',
          '--color-text-muted': '#80917B',
          '--color-sage-primary': '#A3C287'
        },
        light: {
          '--bg-canvas': '#F6FAF5',
          '--bg-canvas-subtle': '#ECF2EB',
          '--surface-card': '#FFFFFF',
          '--surface-card-warm': '#F8FBF7',
          '--surface-card-sunlit': '#F2F8F1',
          '--surface-elevated': '#FFFFFF',
          '--surface-glass': 'rgba(255, 255, 255, 0.95)',
          '--surface-glass-border': 'rgba(200, 215, 198, 0.8)',
          '--border-subtle': '#DFE8DC',
          '--border-default': '#CAD8C7',
          '--border-active': '#2E694D',
          '--accent-primary': '#2E694D',
          '--accent-sage': '#2E694D',
          '--accent-sage-light': '#E4EFE8',
          '--accent-amber': '#C87217',
          '--accent-amber-light': '#FDF1E2',
          '--text-primary': '#0D140F',
          '--text-secondary': '#364639',
          '--text-muted': '#6B7E6F',
          '--color-surface-card': '#FFFFFF',
          '--color-surface-dark': '#F6FAF5',
          '--color-surface-border': '#DFE8DC',
          '--color-text-main': '#0D140F',
          '--color-text-muted': '#6B7E6F',
          '--color-sage-primary': '#2E694D'
        }
      },
      material_sanctuary: {
        dark: {
          '--bg-canvas': '#171E14',
          '--bg-canvas-subtle': '#1F271B',
          '--surface-card': '#222B1E',
          '--surface-card-warm': '#2A3626',
          '--surface-card-sunlit': '#303E2C',
          '--surface-elevated': '#2E3A2A',
          '--surface-glass': 'rgba(34, 43, 30, 0.90)',
          '--surface-glass-border': 'rgba(64, 80, 58, 0.7)',
          '--border-subtle': '#33412D',
          '--border-default': '#43543B',
          '--border-active': '#95B878',
          '--accent-primary': '#95B878',
          '--accent-sage': '#95B878',
          '--accent-sage-light': '#24301D',
          '--accent-amber': '#E5A93C',
          '--accent-amber-light': '#332515',
          '--text-primary': '#F5F8F2',
          '--text-secondary': '#C4D1BF',
          '--text-muted': '#889B83',
          '--color-surface-card': '#222B1E',
          '--color-surface-dark': '#171E14',
          '--color-surface-border': '#33412D',
          '--color-text-main': '#F5F8F2',
          '--color-text-muted': '#889B83',
          '--color-sage-primary': '#95B878'
        },
        light: {
          '--bg-canvas': '#F3ECE0',
          '--bg-canvas-subtle': '#EBE2D4',
          '--surface-card': '#FFFDF7',
          '--surface-card-warm': '#F7EFE4',
          '--surface-card-sunlit': '#F2E8DC',
          '--surface-elevated': '#FFFFFF',
          '--surface-glass': 'rgba(255, 253, 247, 0.90)',
          '--surface-glass-border': 'rgba(215, 200, 180, 0.7)',
          '--border-subtle': '#DFD4C3',
          '--border-default': '#CEBFAB',
          '--border-active': '#507548',
          '--accent-primary': '#507548',
          '--accent-sage': '#507548',
          '--accent-sage-light': '#E9F1E6',
          '--accent-amber': '#D48624',
          '--accent-amber-light': '#FAF0E2',
          '--text-primary': '#1D241B',
          '--text-secondary': '#4C594A',
          '--text-muted': '#778675',
          '--color-surface-card': '#FFFDF7',
          '--color-surface-dark': '#F3ECE0',
          '--color-surface-border': '#DFD4C3',
          '--color-text-main': '#1D241B',
          '--color-text-muted': '#778675',
          '--color-sage-primary': '#507548'
        }
      },
      deep_editorial: {
        dark: {
          '--bg-canvas': '#181512',
          '--bg-canvas-subtle': '#201C18',
          '--surface-card': '#25211D',
          '--surface-card-warm': '#2F2A24',
          '--surface-card-sunlit': '#36302A',
          '--surface-elevated': '#332D27',
          '--surface-glass': 'rgba(37, 33, 29, 0.92)',
          '--surface-glass-border': 'rgba(74, 66, 56, 0.7)',
          '--border-subtle': '#3B342B',
          '--border-default': '#4E4438',
          '--border-active': '#D4A373',
          '--accent-primary': '#D4A373',
          '--accent-sage': '#D4A373',
          '--accent-sage-light': '#30261D',
          '--accent-amber': '#E89D42',
          '--accent-amber-light': '#362413',
          '--text-primary': '#F7F3EB',
          '--text-secondary': '#CEC3B4',
          '--text-muted': '#938676',
          '--color-surface-card': '#25211D',
          '--color-surface-dark': '#181512',
          '--color-surface-border': '#3B342B',
          '--color-text-main': '#F7F3EB',
          '--color-text-muted': '#938676',
          '--color-sage-primary': '#D4A373'
        },
        light: {
          '--bg-canvas': '#FAF5EE',
          '--bg-canvas-subtle': '#F2ECE2',
          '--surface-card': '#FFFDF9',
          '--surface-card-warm': '#F7F1E7',
          '--surface-card-sunlit': '#F2EADB',
          '--surface-elevated': '#FFFFFF',
          '--surface-glass': 'rgba(255, 253, 249, 0.92)',
          '--surface-glass-border': 'rgba(224, 212, 196, 0.8)',
          '--border-subtle': '#E5D9C8',
          '--border-default': '#D4C4AF',
          '--border-active': '#9B612C',
          '--accent-primary': '#9B612C',
          '--accent-sage': '#9B612C',
          '--accent-sage-light': '#FAEDE0',
          '--accent-amber': '#C2731F',
          '--accent-amber-light': '#FDF3E5',
          '--text-primary': '#221C16',
          '--text-secondary': '#544637',
          '--text-muted': '#806F5D',
          '--color-surface-card': '#FFFDF9',
          '--color-surface-dark': '#FAF5EE',
          '--color-surface-border': '#E5D9C8',
          '--color-text-main': '#221C16',
          '--color-text-muted': '#806F5D',
          '--color-sage-primary': '#9B612C'
        }
      },
      compact_productivity: {
        dark: {
          '--bg-canvas': '#111713',
          '--bg-canvas-subtle': '#171E19',
          '--surface-card': '#1B231D',
          '--surface-card-warm': '#222C24',
          '--surface-card-sunlit': '#27332A',
          '--surface-elevated': '#253028',
          '--surface-glass': 'rgba(27, 35, 29, 0.92)',
          '--surface-glass-border': 'rgba(52, 68, 56, 0.7)',
          '--border-subtle': '#28362B',
          '--border-default': '#384B3C',
          '--border-active': '#7AA35E',
          '--accent-primary': '#7AA35E',
          '--accent-sage': '#7AA35E',
          '--accent-sage-light': '#212D1F',
          '--accent-amber': '#E09832',
          '--accent-amber-light': '#302210',
          '--text-primary': '#F2F7F0',
          '--text-secondary': '#B8C7B4',
          '--text-muted': '#7D8E79',
          '--color-surface-card': '#1B231D',
          '--color-surface-dark': '#111713',
          '--color-surface-border': '#28362B',
          '--color-text-main': '#F2F7F0',
          '--color-text-muted': '#7D8E79',
          '--color-sage-primary': '#7AA35E'
        },
        light: {
          '--bg-canvas': '#F1F6F0',
          '--bg-canvas-subtle': '#E6EDE5',
          '--surface-card': '#FFFFFF',
          '--surface-card-warm': '#F6FAF5',
          '--surface-card-sunlit': '#EEF5ED',
          '--surface-elevated': '#FFFFFF',
          '--surface-glass': 'rgba(255, 255, 255, 0.92)',
          '--surface-glass-border': 'rgba(205, 218, 203, 0.8)',
          '--border-subtle': '#DCE6DA',
          '--border-default': '#C6D4C3',
          '--border-active': '#34633E',
          '--accent-primary': '#34633E',
          '--accent-sage': '#34633E',
          '--accent-sage-light': '#E5EFE4',
          '--accent-amber': '#C9771B',
          '--accent-amber-light': '#FDF2E2',
          '--text-primary': '#131C15',
          '--text-secondary': '#3D4F40',
          '--text-muted': '#6B7E6F',
          '--color-surface-card': '#FFFFFF',
          '--color-surface-dark': '#F1F6F0',
          '--color-surface-border': '#DCE6DA',
          '--color-text-main': '#131C15',
          '--color-text-muted': '#6B7E6F',
          '--color-sage-primary': '#34633E'
        }
      }
    };

    const currentMap = PRESET_VARS[presetId]?.[isDark ? 'dark' : 'light'] || PRESET_VARS.modern_glass[isDark ? 'dark' : 'light'];
    Object.entries(currentMap).forEach(([prop, val]) => {
      root.style.setProperty(prop, val);
      body.style.setProperty(prop, val);
    });

    if (personalization?.customAccentColor) {
      root.style.setProperty('--accent-primary', personalization.customAccentColor);
      root.style.setProperty('--accent-sage', personalization.customAccentColor);
      body.style.setProperty('--accent-primary', personalization.customAccentColor);
      body.style.setProperty('--accent-sage', personalization.customAccentColor);
    }
  }, [state.isDarkMode, state.themePersonalization]);

  const showToast = useCallback((msg: string) => {
    if (toastTimerRef.current) {
      clearTimeout(toastTimerRef.current);
    }
    setToastMessage(msg);
    toastTimerRef.current = setTimeout(() => {
      setToastMessage(null);
      toastTimerRef.current = null;
    }, 3000);
  }, []);

  useEffect(() => {
    return () => {
      if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
    };
  }, []);

  // XP & Level calculations
  const totalXp = state.ev.reduce((sum, e) => sum + e.x, 35);
  const level = Math.floor(totalXp / 100) + 1;
  const currentXp = totalXp % 100;
  const neededXp = 100;

  const rankTitles = [
    'Novice Sentinel',
    'Apprentice Bloom',
    'Mindful Adept',
    'Keystone Warden',
    'Somatic Guardian',
    'Equanimity Master',
    'Sage Architect'
  ];
  const rankTitle = rankTitles[Math.min(level - 1, rankTitles.length - 1)];

  const triggerXpFeedback = (amount: number, reason?: string) => {
    const prevLevel = level;
    const nextTotal = totalXp + amount;
    const nextLevel = Math.floor(nextTotal / 100) + 1;

    if (nextLevel > prevLevel) {
      soundManager.playChime('levelUp');
      try {
        confetti({
          particleCount: 80,
          spread: 70,
          origin: { y: 0.6 }
        });
      } catch {
        // ignore
      }
      showToast(`🎉 Level Up! You reached Level ${nextLevel}: ${rankTitles[Math.min(nextLevel - 1, rankTitles.length - 1)]}!`);
    } else {
      soundManager.playChime('success');
      if (reason) showToast(`+${amount} XP: ${reason}`);
    }
  };

  const awardXp = (amount: number, reason?: string) => {
    const newEvent = {
      t: Date.now(),
      d: DateUtils.todayStr(),
      n: 'xp_award',
      c: 1,
      x: amount
    };

    setState(prev => ({
      ...prev,
      ev: [...prev.ev, newEvent]
    }));

    triggerXpFeedback(amount, reason);
  };

  const awardCoins = (amount: number) => {
    setState(prev => ({
      ...prev,
      coins: prev.coins + amount
    }));
    soundManager.vibrate(20);
  };

  const deductCoins = (amount: number): boolean => {
    if (state.coins < amount) {
      showToast('⚠️ Not enough Carrot-Coins!');
      return false;
    }
    setState(prev => ({
      ...prev,
      coins: prev.coins - amount
    }));
    return true;
  };

  const toggleHabit = (habitId: string, customXp: number = 15) => {
    const today = DateUtils.todayStr();
    const existingIndex = state.ev.findIndex(e => e.n === habitId && e.d === today);

    if (existingIndex >= 0) {
      // Uncheck habit cleanly: remove this specific habit event so totalXp decreases symmetrically
      setState(prev => ({
        ...prev,
        ev: prev.ev.filter((_, idx) => idx !== existingIndex)
      }));
      soundManager.playChime('click');
    } else {
      // Check habit: event stores customXp directly in ev (no duplicate 'xp_award' entry)
      const newEvent = {
        t: Date.now(),
        d: today,
        n: habitId,
        c: 1,
        x: customXp
      };
      triggerXpFeedback(customXp, 'Habit completed');
      awardCoins(2);

      // Check habit stack link
      const stack = state.habitStacks.find(s => s.triggerHabitId === habitId);
      if (stack) {
        showToast(`⚡ Habit Stack: ${stack.promptMessage} (+${stack.momentumBonusXp} XP available)`);
      } else {
        const targetNode = state.nodes.find(n => n.id === habitId);
        if (targetNode?.ifThenAnchor) {
          awardXp(15, 'Anchor momentum bonus');
          showToast(`⚓ Anchor Momentum: "${targetNode.ifThenAnchor}" secured! (+15 Bonus XP)`);
        }
      }

      // Update weekly quests progress
      setState(prev => {
        const nextQuests = prev.weeklyQuests.map(q => {
          if (q.questType === 'vitality' && ['w', 'm1', 'm2', 'c1', 'c2'].includes(habitId)) {
            const nextP = q.currentProgress + 1;
            return { ...q, currentProgress: nextP, isCompleted: nextP >= q.targetCount };
          }
          if (q.questType === 'consistency') {
            const nextP = q.currentProgress + 1;
            return { ...q, currentProgress: nextP, isCompleted: nextP >= q.targetCount };
          }
          return q;
        });

        return {
          ...prev,
          ev: [...prev.ev, newEvent],
          weeklyQuests: nextQuests
        };
      });
    }
  };

  const incrementCountHabit = (habitId: string, delta: number) => {
    const today = DateUtils.todayStr();
    const existing = state.ev.find(e => e.n === habitId && e.d === today);
    const curCount = existing ? existing.c : 0;
    const nextCount = Math.max(0, curCount + delta);

    if (nextCount > curCount) {
      triggerXpFeedback(5, 'Count logged');
      awardCoins(1);
    } else if (nextCount < curCount) {
      soundManager.playChime('click');
    }

    setState(prev => {
      const filtered = prev.ev.filter(e => !(e.n === habitId && e.d === today));
      if (nextCount > 0) {
        filtered.push({
          t: Date.now(),
          d: today,
          n: habitId,
          c: nextCount,
          x: nextCount * 5
        });
      }
      return { ...prev, ev: filtered };
    });
  };

  const updateSliderHabit = (habitId: string, levelVal: number) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => n.id === habitId ? { ...n, sliderLevel: levelVal } : n)
    }));
    awardXp(10, 'Step updated');
  };

  const togglePillar = (pillarId: string) => {
    const today = DateUtils.todayStr();
    const isDone = state.ev.some(e => e.n === pillarId && e.d === today);

    if (isDone) {
      setState(prev => ({
        ...prev,
        ev: prev.ev.filter(e => !(e.n === pillarId && e.d === today))
      }));
      soundManager.playChime('click');
    } else {
      triggerXpFeedback(15, `${pillarId.toUpperCase()} pillar secured`);
      awardCoins(1);
      const newEvent = {
        t: Date.now(),
        d: today,
        n: pillarId,
        c: 1,
        x: 15
      };

      setState(prev => {
        const nextEv = [...prev.ev, newEvent];
        // Check if all 3 pillars are secured today
        const hasLearn = nextEv.some(e => e.n === 'learn' && e.d === today);
        const hasBuild = nextEv.some(e => e.n === 'build' && e.d === today);
        const hasBody = nextEv.some(e => e.n === 'body' && e.d === today);

        let nextStreak = { ...prev.dailyThreeStreak };
        if (hasLearn && hasBuild && hasBody && nextStreak.lastCompletedDate !== today) {
          nextStreak = {
            cur: nextStreak.cur + 1,
            best: Math.max(nextStreak.cur + 1, nextStreak.best),
            lastCompletedDate: today
          };
          showToast(`🛡️ Daily Three All Secured! Streak: ${nextStreak.cur} Days! (+30 XP Bonus)`);
        }

        return {
          ...prev,
          ev: nextEv,
          dailyThreeStreak: nextStreak
        };
      });
    }
  };

  const claimWeeklyQuest = (questId: string) => {
    const quest = state.weeklyQuests.find(q => q.id === questId);
    if (!quest || !quest.isCompleted || quest.isClaimed) return;

    awardCoins(quest.rewardCoins);
    awardXp(quest.rewardXp, `Claimed ${quest.title}`);
    soundManager.playChime('levelUp');

    try {
      confetti({
        particleCount: 60,
        spread: 60,
        origin: { y: 0.5 }
      });
    } catch {
      // ignore
    }

    setState(prev => ({
      ...prev,
      weeklyQuests: prev.weeklyQuests.map(q => q.id === questId ? { ...q, isClaimed: true } : q)
    }));
  };

  const saveJournalEntry = (
    entryText: string,
    mood: number,
    tags: string[],
    options?: { date?: string; entryId?: string; timeBlockingSessionDate?: string }
  ) => {
    const targetDate = options?.date || options?.timeBlockingSessionDate || DateUtils.todayStr();
    const tbDate = options?.timeBlockingSessionDate;
    const targetId = options?.entryId;

    setState(prev => {
      // Find existing entry: by entryId, or by timeBlockingSessionDate, or by date
      const existingIdx = prev.jr.findIndex(j =>
        (targetId && j.id === targetId) ||
        (tbDate && j.timeBlockingSessionDate === tbDate) ||
        (options?.date && j.d === options.date)
      );

      let updatedJr: JournalEntry[];
      if (existingIdx >= 0) {
        const existing = prev.jr[existingIdx];
        const updatedEntry: JournalEntry = {
          ...existing,
          t: entryText,
          m: mood,
          g: Array.from(new Set([...existing.g, ...tags])),
          timeBlockingSessionDate: tbDate || existing.timeBlockingSessionDate
        };
        updatedJr = [...prev.jr];
        updatedJr[existingIdx] = updatedEntry;
      } else {
        const newEntry: JournalEntry = {
          id: targetId || 'jr_' + Date.now(),
          d: targetDate,
          m: mood,
          t: entryText,
          g: tags,
          timeBlockingSessionDate: tbDate
        };
        updatedJr = [newEntry, ...prev.jr];
      }

      return {
        ...prev,
        jr: updatedJr,
        weeklyQuests: prev.weeklyQuests.map(q => {
          if (q.questType === 'wisdom') {
            const nextP = q.currentProgress + 1;
            return { ...q, currentProgress: nextP, isCompleted: nextP >= q.targetCount };
          }
          return q;
        })
      };
    });

    awardXp(20, 'Reflection journal deposited');
    awardCoins(2);
  };

  const addGoodDeed = (target: 'self' | 'others', text: string) => {
    const newDeed = {
      id: 'gd_' + Date.now(),
      d: DateUtils.todayStr(),
      tm: DateUtils.nowTimeStr(),
      target,
      text
    };

    awardXp(15, 'Kind deed recorded');
    awardCoins(1);

    setState(prev => ({
      ...prev,
      goodDeeds: [newDeed, ...prev.goodDeeds]
    }));
  };

  const logUrgeWave = (waveData: {
    trigger: string;
    preIntensity: number;
    postIntensity: number;
    want: string;
    choice: string;
    note: string;
    somaticSensations: string[];
    contextTags: string[];
    outcomeStatus: 'SURFED' | 'RESISTED' | 'PARTIAL_LAPSE' | 'FULL_LAPSE';
    durationSeconds: number;
  }) => {
    const coins = waveData.outcomeStatus === 'SURFED' ? 15 : 10;
    const xp = waveData.outcomeStatus === 'SURFED' ? 35 : 25;

    const newUrge: UrgeItem = {
      id: 'urg_' + Date.now(),
      d: DateUtils.todayStr(),
      tm: DateUtils.nowTimeStr(),
      level: waveData.preIntensity,
      coinsEarned: coins,
      xpEarned: xp,
      ...waveData
    };

    awardCoins(coins);
    awardXp(xp, `Urge wave surfed! Outcome: ${waveData.outcomeStatus}`);

    setState(prev => ({
      ...prev,
      urges: [newUrge, ...prev.urges]
    }));
  };

  const recordAntiGoalSlip = (id: string) => {
    setState(prev => ({
      ...prev,
      antiGoals: prev.antiGoals.map(ag => ag.id === id ? { ...ag, slipsCountToday: ag.slipsCountToday + 1, cleanStreakDays: 0 } : ag)
    }));
    showToast('🌱 Slip acknowledged with compassion. Reset and anchor the next positive move.');
  };

  const advanceAntiGoalStreak = (id: string) => {
    setState(prev => ({
      ...prev,
      antiGoals: prev.antiGoals.map(ag => ag.id === id ? {
        ...ag,
        cleanStreakDays: ag.cleanStreakDays + 1,
        lastCleanDate: DateUtils.todayStr()
      } : ag)
    }));
    awardXp(15, 'Anti-Goal Clean Day');
    awardCoins(1);
  };

  const updateLifeSprintMilestone = (idx: number) => {
    setState(prev => {
      if (!prev.activeSprint) return prev;
      return {
        ...prev,
        activeSprint: {
          ...prev.activeSprint,
          currentMilestoneIdx: idx
        }
      };
    });
    awardXp(30, 'Life sprint milestone advanced');
    awardCoins(5);
  };

  const updateCircadianConfig = (cfg: Partial<CircadianConfig>) => {
    setState(prev => ({
      ...prev,
      circadianConfig: { ...prev.circadianConfig, ...cfg }
    }));
    showToast('Circadian schedule updated');
  };

  const updatePinConfig = (enabled: boolean, hash: string, lockJournal: boolean, lockUrges: boolean, lockAppLaunch: boolean, lockReviews?: boolean) => {
    setState(prev => ({
      ...prev,
      pinLockEnabled: enabled,
      pinHash: hash,
      lockJournal,
      lockUrges,
      lockAppLaunch,
      lockReviews: lockReviews ?? prev.lockReviews ?? false
    }));
    showToast('PIN privacy settings updated');
  };

  const unlockWithPin = async (pin: string): Promise<boolean> => {
    if (!state.pinLockEnabled) {
      setIsUnlocked(true);
      return true;
    }
    const ok = await verifyPin(pin, state.pinHash);
    if (ok) {
      setIsUnlocked(true);
      soundManager.playChime('success');
      return true;
    } else {
      soundManager.vibrate([40, 60, 40]);
      return false;
    }
  };

  const lockNow = () => {
    if (state.pinLockEnabled) {
      setIsUnlocked(false);
      showToast('🔒 Locked');
    }
  };

  const mvdModeEnabled = Boolean(state.mvdModeEnabled || state.lowEnergyMode);

  const toggleLowEnergy = useCallback(() => {
    const next = !(stateRef.current.mvdModeEnabled || stateRef.current.lowEnergyMode);
    setState(prev => ({
      ...prev,
      lowEnergyMode: next,
      mvdModeEnabled: next
    }));
    showToast(next ? '🌿 Minimum Viable Day (Low-Energy) Mode: Focus on vital essentials' : '☀️ Standard Mode: Full view restored');
  }, [showToast]);

  const toggleMvdMode = toggleLowEnergy;

  const setMvdModeEnabled = useCallback((enabled: boolean) => {
    setState(prev => ({
      ...prev,
      lowEnergyMode: enabled,
      mvdModeEnabled: enabled
    }));
  }, []);

  const mvdEssentialTaskIds = useMemo(() => {
    return state.mvdEssentialTaskIds && state.mvdEssentialTaskIds.length > 0
      ? state.mvdEssentialTaskIds
      : state.lowEnergyEssentialIds || [];
  }, [state.mvdEssentialTaskIds, state.lowEnergyEssentialIds]);

  const setMvdEssentialTaskIds = useCallback((ids: string[]) => {
    setState(prev => ({
      ...prev,
      mvdEssentialTaskIds: ids,
      lowEnergyEssentialIds: ids
    }));
  }, []);

  const updateTimeBlocks = useCallback((tasks: TimeBlockTask[]) => {
    setState(prev => ({
      ...prev,
      timeBlocks: tasks
    }));
  }, []);

  const frictionLogs = state.frictionLogs || [];

  const dispatch = useCallback((action: any) => {
    if (action.type === 'SYNC_IMPORT_DATA' && action.payload) {
      setState(prev => ({
        ...prev,
        ...action.payload,
        updatedAt: Date.now()
      }));
    }
  }, []);

  const toggleTheme = () => {
    setState(prev => ({
      ...prev,
      isDarkMode: !prev.isDarkMode
    }));
  };

  const teachBackLearnItem = (id: string, explanation: string, masteryRating: number) => {
    const today = DateUtils.todayStr();

    setState(prev => {
      const targetItem = prev.learnStack.find(item => item.id === id);
      // Map mastery rating to SM-2 quality grade (3 -> 5 perfect, 2 -> 4 good, 1 -> 2 fail)
      const sm2Grade = masteryRating === 3 ? 5 : masteryRating === 2 ? 4 : 2;
      const sm2Result = SM2Algorithm.calculate(
        {
          repetitions: targetItem?.teachBackCount || 0,
          intervalDays: 1,
          easeFactor: 2.5
        },
        sm2Grade
      );

      return {
        ...prev,
        learnStack: prev.learnStack.map(item => item.id === id ? {
          ...item,
          userExplanation: explanation,
          masteryRating,
          teachBackCount: sm2Result.repetitions,
          lastTeachBackDate: today,
          nextReviewDue: sm2Result.nextReviewDate
        } : item),
        weeklyQuests: prev.weeklyQuests.map(q => {
          if (q.questType === 'wisdom') {
            const nextP = q.currentProgress + 1;
            return { ...q, currentProgress: nextP, isCompleted: nextP >= q.targetCount };
          }
          return q;
        })
      };
    });

    awardXp(25, 'Teach-back mastery recorded');
    awardCoins(3);
  };

  const updateBookChapter = (bookId: string, chapterId: string, read: boolean) => {
    setState(prev => ({
      ...prev,
      bookResources: prev.bookResources.map(b => {
        if (b.id !== bookId) return b;
        const nextChapters = b.chapters.map(c => c.id === chapterId ? { ...c, read } : c);
        const readCount = nextChapters.filter(c => c.read).length;
        const pct = Math.round((readCount / nextChapters.length) * 100);
        return {
          ...b,
          chapters: nextChapters,
          readingProgressPercent: pct,
          status: pct >= 100 ? 'completed' : pct > 0 ? 'reading' : b.status
        };
      })
    }));
    awardXp(15, 'Chapter completed');
  };

  const saveBookNote = (bookId: string, note: string) => {
    setState(prev => ({
      ...prev,
      bookResources: prev.bookResources.map(b => b.id === bookId ? { ...b, userNotes: note } : b)
    }));
    awardXp(10, 'Book notes updated');
  };

  const saveVideoNote = (videoId: string, note: string) => {
    setState(prev => ({
      ...prev,
      videoResources: prev.videoResources.map(v => v.id === videoId ? { ...v, userNotes: note } : v)
    }));
    awardXp(10, 'Video notes updated');
  };

  const addVideoResource = (video: Omit<VideoResourceItem, 'id' | 'isFavorite' | 'playCount'> & { isFavorite?: boolean }) => {
    const newVideo: VideoResourceItem = {
      ...video,
      id: 'vid_' + Date.now(),
      isFavorite: video.isFavorite ?? false,
      playCount: 0,
      isCustom: true
    };
    setState(prev => ({
      ...prev,
      videoResources: [newVideo, ...prev.videoResources]
    }));
    awardXp(15, 'Added new masterclass');
    awardCoins(1);
    showToast(`Masterclass added: ${video.title}`);
    soundManager.playChime('success');
  };

  const deleteVideoResource = (videoId: string) => {
    setState(prev => ({
      ...prev,
      videoResources: prev.videoResources.filter(v => v.id !== videoId)
    }));
    showToast('Masterclass removed');
    soundManager.playChime('click');
  };

  const toggleVideoFavorite = (videoId: string) => {
    setState(prev => ({
      ...prev,
      videoResources: prev.videoResources.map(v => v.id === videoId ? { ...v, isFavorite: !v.isFavorite } : v)
    }));
    soundManager.playChime('click');
  };

  const logVideoStudySession = (videoId: string, minutes: number, notes?: string) => {
    const vid = state.videoResources.find(v => v.id === videoId);
    if (!vid) return;

    setState(prev => ({
      ...prev,
      videoResources: prev.videoResources.map(v => v.id === videoId ? {
        ...v,
        playCount: (v.playCount || 0) + 1,
        lastPlayedTimestamp: Date.now(),
        userNotes: notes !== undefined ? notes : v.userNotes,
        lastNotesTimestamp: notes !== undefined ? Date.now() : v.lastNotesTimestamp
      } : v)
    }));

    // Record in unified activity log
    logActivityRecord({
      title: `Masterclass: ${vid.title}`,
      domain: 'learning',
      value: minutes || 15,
      unit: 'min',
      durationMinutes: minutes || 15,
      notes: notes || `Studied masterclass: ${vid.title}`,
      tagIds: vid.tags || []
    });

    awardXp(20, 'Masterclass study session complete');
    awardCoins(2);
    showToast(`Masterclass logged: +20 XP, +2 🪙`);
    soundManager.playChime('levelUp');
  };

  const createBackupSnapshot = (label: string) => {
    const snap: BackupSnapshot = {
      id: 'snap_' + Date.now(),
      timestamp: Date.now(),
      label,
      level,
      xp: currentXp,
      skillsCount: state.nodes.filter(n => n.p !== '0').length,
      stateJson: JSON.stringify(state)
    };

    setState(prev => ({
      ...prev,
      snapshots: [snap, ...prev.snapshots].slice(0, 10)
    }));
    showToast(`Snapshot '${label}' created successfully`);
  };

  const restoreBackupSnapshot = (snapshotId: string): boolean => {
    const snap = state.snapshots.find(s => s.id === snapshotId);
    if (!snap) return false;
    try {
      const parsed = JSON.parse(snap.stateJson);
      setState(parsed);
      showToast(`Restored snapshot: ${snap.label}`);
      return true;
    } catch {
      showToast('⚠️ Failed to restore snapshot');
      return false;
    }
  };

  const exportStateJson = (): string => {
    return JSON.stringify(state, null, 2);
  };

  const importStateJson = (jsonStr: string): boolean => {
    try {
      const parsed = JSON.parse(jsonStr);
      const candidate = parsed.state || parsed;
      if (candidate && Array.isArray(candidate.nodes)) {
        storagePersistence.ensureCompleteSchema(candidate);
        setState(candidate);
        showToast('State successfully imported!');
        return true;
      }
    } catch {
      showToast('⚠️ Invalid JSON backup format');
    }
    return false;
  };

  const savePeriodReview = (
    reviewData: Omit<PeriodReviewEntry, 'id' | 'completedAt' | 'xpAwarded' | 'coinsAwarded'>
  ): PeriodReviewEntry => {
    const isMonthly = reviewData.periodType === 'monthly';
    const xpBonus = isMonthly ? 150 : 50;
    const coinBonus = isMonthly ? 15 : 5;

    const newReview: PeriodReviewEntry = {
      id: 'rev_' + Date.now(),
      completedAt: Date.now(),
      xpAwarded: xpBonus,
      coinsAwarded: coinBonus,
      ...reviewData
    };

    setState(prev => ({
      ...prev,
      weeklyReviews: [newReview, ...(prev.weeklyReviews || [])]
    }));

    awardXp(xpBonus, `${isMonthly ? 'Monthly' : 'Weekly'} reflection review completed`);
    awardCoins(coinBonus);

    try {
      confetti({
        particleCount: 50,
        spread: 60,
        origin: { y: 0.7 }
      });
    } catch {
      // safe fallback
    }

    soundManager.playChime('levelUp');
    showToast(`✨ ${isMonthly ? 'Monthly' : 'Weekly'} review saved! (+${xpBonus} XP, +${coinBonus} 🪙)`);
    return newReview;
  };

  const deletePeriodReview = (reviewId: string) => {
    setState(prev => ({
      ...prev,
      weeklyReviews: (prev.weeklyReviews || []).filter(r => r.id !== reviewId)
    }));
    soundManager.playChime('click');
    showToast('Review removed from history');
  };

  const restoreFromValidatedState = async (newState: AppState): Promise<void> => {
    storagePersistence.ensureCompleteSchema(newState);
    setState(newState);
    await Promise.all([
      storagePersistence.saveToLayer1(currentVariant, newState),
      storagePersistence.saveToLayer2(currentVariant, newState)
    ]);
    soundManager.playChime('success');
    showToast('System state successfully restored and verified!');
  };

  const factoryResetData = async (): Promise<void> => {
    const preResetSnapshot = JSON.stringify(stateRef.current);
    const fresh = SeedData.createInitialState();
    setState(fresh);
    setActiveAlarmReminder(null);
    lastNativeSyncSignatureRef.current = '';
    try {
      await nativeReminderBridge.syncAllReminders([]);
    } catch {
      // ignore native failure outside container
    }
    if (typeof window !== 'undefined') {
      try {
        localStorage.clear();
        localStorage.setItem('bloomquest_pre_factory_reset_backup', preResetSnapshot);
      } catch {
        // ignore quota errors
      }
    }
    await Promise.all([
      storagePersistence.saveToLayer1(currentVariant, fresh),
      storagePersistence.saveToLayer2(currentVariant, fresh)
    ]);
    soundManager.playChime('click');
    showToast('Factory reset complete. Initial sanctuary re-seeded.');
  };

  const addSkillNode = (nodeData: Omit<NodeItem, 'id'>) => {
    const newNode: NodeItem = {
      id: 'node_' + Date.now(),
      ...nodeData
    };
    setState(prev => ({
      ...prev,
      nodes: [...prev.nodes, newNode]
    }));
    awardXp(15, 'New skill added');
  };

  const deleteSkillNode = (id: string) => {
    setState(prev => {
      const { nextNodes, deletedIds } = deleteNodeSubtree(prev.nodes, id);
      const deletedSet = new Set(deletedIds);
      return {
        ...prev,
        nodes: nextNodes,
        lowEnergyEssentialIds: prev.lowEnergyEssentialIds.filter(x => !deletedSet.has(x))
      };
    });
    showToast('Habit removed');
  };

  const updateSkillNode = (id: string, updates: Partial<NodeItem>) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => (n.id === id ? { ...n, ...updates } : n))
    }));
    soundManager.playChime('click');
    showToast('Habit updated');
  };

  const createPillar = (pillarData: {
    name: string;
    emoji: string;
    color?: string;
    description?: string;
  }) => {
    const rootPillars = state.nodes.filter(n => n.p === '0');
    const newPillar: NodeItem = {
      id: 'pillar_' + Date.now(),
      p: '0',
      e: pillarData.emoji || '🏛️',
      n: pillarData.name.trim(),
      k: 'check',
      g: 1,
      nature: 'skill',
      importance: 'high',
      color: pillarData.color || '#3D7D62',
      description: pillarData.description?.trim() || '',
      isCustom: true,
      isArchived: false,
      order: rootPillars.length
    };

    setState(prev => ({
      ...prev,
      nodes: [...prev.nodes, newPillar]
    }));
    awardXp(25, 'New Pillar Created');
    awardCoins(2);
    soundManager.playChime('levelUp');
    showToast(`🏛️ Created Pillar '${newPillar.n}' (+25 XP, +2 🪙)`);
  };

  const updatePillar = (id: string, updates: Partial<NodeItem>) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => (n.id === id ? { ...n, ...updates } : n))
    }));
    soundManager.playChime('click');
    showToast('Pillar updated');
  };

  const deletePillar = (id: string) => {
    setState(prev => {
      // Find or create 'unassigned' archive pillar
      const existingUnassigned = prev.nodes.find(n => n.id === 'unassigned');
      let updatedNodes = [...prev.nodes];

      if (!existingUnassigned) {
        const unassignedPillar: NodeItem = {
          id: 'unassigned',
          p: '0',
          e: '📦',
          n: 'Unassigned Archive',
          k: 'check',
          g: 1,
          nature: 'skill',
          importance: 'low',
          color: '#859A90',
          description: 'Skills safely retained from removed pillars',
          isCustom: false,
          isArchived: true,
          order: 999
        };
        updatedNodes.push(unassignedPillar);
      }

      // Reparent all immediate children of this pillar to 'unassigned'
      updatedNodes = updatedNodes.map(n => {
        if (n.p === id) {
          return { ...n, p: 'unassigned' };
        }
        return n;
      });

      // Remove the pillar itself
      updatedNodes = updatedNodes.filter(n => n.id !== id);

      return {
        ...prev,
        nodes: updatedNodes
      };
    });

    soundManager.playChime('click');
    showToast('Pillar removed (child skills moved to Unassigned Archive)');
  };

  const reorderPillars = (orderedIds: string[]) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => {
        const idx = orderedIds.indexOf(n.id);
        if (idx !== -1) {
          return { ...n, order: idx };
        }
        return n;
      })
    }));
  };

  const moveSkillNode = (skillId: string, newParentId: string) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => (n.id === skillId ? { ...n, p: newParentId } : n))
    }));
    soundManager.playChime('click');
    showToast('Skill moved successfully');
  };

  const archivePillar = (id: string, isArchived: boolean) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n => (n.id === id ? { ...n, isArchived } : n))
    }));
    soundManager.playChime('click');
    showToast(isArchived ? 'Pillar archived' : 'Pillar restored from archive');
  };

  const toggleLowEnergyEssential = (id: string) => {
    setState(prev => {
      const merged = new Set([
        ...(prev.lowEnergyEssentialIds || []),
        ...(prev.mvdEssentialTaskIds || [])
      ]);
      if (merged.has(id)) {
        merged.delete(id);
      } else {
        merged.add(id);
      }
      const nextIds = Array.from(merged);
      return {
        ...prev,
        lowEnergyEssentialIds: nextIds,
        mvdEssentialTaskIds: nextIds
      };
    });
    soundManager.playChime('click');
  };

  const logFriction = useCallback((entry: FrictionLogEntry) => {
    setState(prev => ({
      ...prev,
      frictionLogs: [entry, ...(prev.frictionLogs || [])].slice(0, 200)
    }));
    soundManager.playChime('click');
  }, []);

  // Future Horizon & Advance Planning Operations
  const futureHorizonPlans = useMemo(() => state.futureHorizonPlans || [], [state.futureHorizonPlans]);

  const addFutureHorizonPlan = useCallback((plan: FutureHorizonPlan) => {
    setState(prev => ({
      ...prev,
      futureHorizonPlans: [plan, ...(prev.futureHorizonPlans || [])]
    }));

    // Register active advance reminders with native Android AlarmManager / Bridge using exact local calendar math
    const targetTimeMs = parseLocalDateTime(plan.startDate, plan.startTime || '09:00').getTime();
    plan.advanceReminders.filter(r => r.enabled).forEach(reminder => {
      const triggerTimeMs = calculateAdvanceReminderTimestamp(
        targetTimeMs,
        reminder.offsetValue,
        reminder.offsetUnit
      );

      if (triggerTimeMs > Date.now()) {
        const dt = new Date(triggerTimeMs);
        const dateStr = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
        const timeStr = `${String(dt.getHours()).padStart(2, '0')}:${String(dt.getMinutes()).padStart(2, '0')}`;
        nativeReminderBridge.scheduleReminder({
          id: `${plan.id}_${reminder.id}`,
          title: `Horizon (${formatOffsetLabel(reminder.offsetValue, reminder.offsetUnit)}): ${plan.title}`,
          name: `Horizon Advance: ${plan.title}`,
          date: dateStr,
          time: timeStr,
          triggerAtEpochMs: triggerTimeMs,
          type: 'horizon',
          timeSlots: [timeStr],
          deliveryMode: reminder.intensity,
          customSoundUri: plan.customAudioUrl
        }).catch(() => {});
      }
    });

    if (targetTimeMs > Date.now()) {
      nativeReminderBridge.scheduleReminder({
        id: plan.id,
        title: `Horizon Today: ${plan.title}`,
        name: plan.title,
        date: plan.startDate,
        time: plan.startTime || '09:00',
        triggerAtEpochMs: targetTimeMs,
        type: 'horizon',
        deliveryMode: 'normal',
        customSoundUri: plan.customAudioUrl
      }).catch(() => {});
    }

    soundManager.playChime('success');
    showToast(`✈️ Scheduled Horizon: "${plan.title}"`);
  }, [showToast]);

  const updateFutureHorizonPlan = useCallback((plan: FutureHorizonPlan) => {
    const previousPlan = (stateRef.current.futureHorizonPlans || []).find(p => p.id === plan.id);
    if (previousPlan) {
      nativeReminderBridge.cancelReminder(previousPlan.id).catch(() => {});
      (previousPlan.advanceReminders || []).forEach(r => {
        nativeReminderBridge.cancelReminder(`${previousPlan.id}_${r.id}`).catch(() => {});
      });
    }

    setState(prev => ({
      ...prev,
      futureHorizonPlans: (prev.futureHorizonPlans || []).map(p => p.id === plan.id ? plan : p)
    }));
    soundManager.playChime('click');
    showToast(`Updated horizon: "${plan.title}"`);
  }, [showToast]);

  const deleteFutureHorizonPlan = useCallback((planId: string) => {
    const existingPlan = (stateRef.current.futureHorizonPlans || []).find(p => p.id === planId);
    setState(prev => ({
      ...prev,
      futureHorizonPlans: (prev.futureHorizonPlans || []).filter(p => p.id !== planId)
    }));
    nativeReminderBridge.cancelReminder(planId).catch(() => {});
    if (existingPlan) {
      (existingPlan.advanceReminders || []).forEach(r => {
        nativeReminderBridge.cancelReminder(`${planId}_${r.id}`).catch(() => {});
      });
    }
    soundManager.playChime('click');
    showToast('Horizon plan removed');
  }, [showToast]);

  const toggleHorizonChecklistItem = useCallback((planId: string, itemId: string) => {
    setState(prev => ({
      ...prev,
      futureHorizonPlans: (prev.futureHorizonPlans || []).map(plan =>
        plan.id !== planId
          ? plan
          : {
              ...plan,
              updatedAt: Date.now(),
              checklistItems: (plan.checklistItems || []).map(item =>
                item.id === itemId ? { ...item, completed: !item.completed } : item
              )
            }
      )
    }));
    soundManager.playChime('click');
  }, []);

  // Life Systems Operations (Playbook Section 21)
  const systems = useMemo(() => (state.systems || []).map(normalizeLifeSystem), [state.systems]);

  const addLifeSystem = useCallback((input: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => {
    const now = Date.now();
    const created = normalizeLifeSystem({ ...input, id: `sys_${now}_${Math.random().toString(36).slice(2, 7)}`, createdAt: now, updatedAt: now });
    setState(prev => ({ ...prev, systems: [...(prev.systems || []), created] }));
    awardXp(30, `Life system created: ${created.name}`);
    awardCoins(3);
    soundManager.playChime('success');
    return created;
  }, [awardXp, awardCoins]);

  const updateLifeSystem = useCallback((id: string, updates: Partial<LifeSystem>) => {
    setState(prev => ({
      ...prev,
      systems: (prev.systems || []).map(system =>
        system.id === id
          ? normalizeLifeSystem({ ...system, ...updates, id, updatedAt: Date.now() })
          : system
      ),
    }));
  }, []);

  const pauseLifeSystem = useCallback((id: string, reason?: LifeSystem['pausedReason'], note?: string) => {
    updateLifeSystem(id, {
      status: 'paused',
      pausedReason: reason,
      pausedNote: note?.trim() ? note.trim() : undefined,
    });
    soundManager.playChime('click');
  }, [updateLifeSystem]);

  const resumeLifeSystem = useCallback((id: string) => {
    updateLifeSystem(id, {
      status: 'active',
      pausedReason: undefined,
      pausedNote: undefined,
    });
    soundManager.playChime('click');
  }, [updateLifeSystem]);

  const archiveLifeSystem = useCallback((id: string) => {
    updateLifeSystem(id, { status: 'archived', isVisibleToday: false });
    soundManager.playChime('click');
  }, [updateLifeSystem]);

  const deleteLifeSystem = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      systems: (prev.systems || []).filter(s => s.id !== id),
    }));
    soundManager.playChime('click');
  }, []);

  // Things I Learned Knowledge Archive Operations
  const learnedItems = useMemo(() => state.learnedItems || [], [state.learnedItems]);


  const addLearnedItem = useCallback((itemData: Partial<LearnedItem> & { title: string; takeaway: string }) => {
    const newItem = createDefaultLearnedItem(itemData);
    setState(prev => ({
      ...prev,
      learnedItems: [newItem, ...(prev.learnedItems || [])]
    }));
    soundManager.playChime('success');
    awardXp(25, `Wisdom captured: ${newItem.title}`);
    awardCoins(3);
    showToast(`🌱 Saved: "${newItem.title}" (+25 XP, +3 🪙)`);
  }, [awardXp, awardCoins, showToast]);

  const updateLearnedItem = useCallback((id: string, updates: Partial<LearnedItem>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      learnedItems: (prev.learnedItems || []).map(item =>
        item.id === id ? { ...item, ...updates, updatedAt: now } : item
      )
    }));
    soundManager.playChime('click');
    showToast('✨ Insight updated');
  }, [showToast]);

  const deleteLearnedItem = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      learnedItems: (prev.learnedItems || []).filter(item => item.id !== id)
    }));
    soundManager.playChime('click');
    showToast('Insight archived');
  }, [showToast]);

  const reviewLearnedItem = useCallback((id: string, grade: number) => {
    setState(prev => {
      const items = prev.learnedItems || [];
      const target = items.find(i => i.id === id);
      if (!target) return prev;

      const output = calculateSM2({
        grade,
        repetitions: target.repetitions,
        easeFactor: target.easeFactor,
        intervalDays: target.intervalDays
      });

      const updated = items.map(item => {
        if (item.id !== id) return item;
        return {
          ...item,
          ...output,
          lastReviewedAt: Date.now(),
          updatedAt: Date.now()
        };
      });

      return {
        ...prev,
        learnedItems: updated
      };
    });

    confetti({ particleCount: 35, spread: 60, origin: { y: 0.7 } });
    soundManager.playChime('success');
    awardXp(15, 'Active Recall Review Completed');
    awardCoins(2);
    showToast('🧠 Active recall recorded (+15 XP, +2 🪙)');
  }, [awardXp, awardCoins, showToast]);

  const recordRecallAttempt = useCallback((
    input: Omit<RecallAttempt, 'id' | 'createdAt'> & { sourceType?: 'learnStack' | 'learnedItems'; intervalDays?: number }
  ): RecallAttempt => {
    const today = DateUtils.todayStr();
    const attempt: RecallAttempt = {
      id: `recall_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
      topicId: input.topicId,
      promptType: input.promptType,
      promptText: input.promptText,
      answer: input.answer,
      modality: input.modality || 'text',
      confidence: input.confidence,
      difficulty: input.difficulty,
      feedbackViewed: input.feedbackViewed ?? true,
      feedbackSummary: input.feedbackSummary,
      missingPieceNote: input.missingPieceNote,
      nextReviewChoice: input.nextReviewChoice,
      nextReviewAt: input.nextReviewAt,
      frictionNote: input.frictionNote,
      createdAt: new Date().toISOString(),
    };

    setState(prev => {
      const nextAttempts = [attempt, ...(prev.recallAttempts || [])].slice(0, 500);
      const nextLearnStack = (prev.learnStack || []).map(item => {
        if (item.id !== input.topicId) return item;
        return {
          ...item,
          userExplanation: input.answer?.trim() ? input.answer : item.userExplanation,
          teachBackCount: (item.teachBackCount || 0) + 1,
          lastTeachBackDate: today,
          nextReviewDue: input.nextReviewAt || item.nextReviewDue,
        };
      });
      const nextLearnedItems = (prev.learnedItems || []).map(item => {
        if (item.id !== input.topicId) return item;
        return {
          ...item,
          nextReviewDate: input.nextReviewAt || item.nextReviewDate,
          intervalDays: input.intervalDays ?? item.intervalDays,
          reviewCount: (item.reviewCount ?? item.repetitions ?? 0) + 1,
          lastReviewedAt: Date.now(),
          lastReviewedDate: today,
          updatedAt: Date.now(),
        };
      });
      return {
        ...prev,
        recallAttempts: nextAttempts,
        learnStack: nextLearnStack,
        learnedItems: nextLearnedItems,
      };
    });

    soundManager.playChime('success');
    awardXp(15, 'Feynman recall session recorded');
    showToast(`Recall saved${input.nextReviewAt ? ` · Next review ${input.nextReviewAt}` : ''}`);
    return attempt;
  }, [awardXp, showToast]);

  const triggerAlarmPreview = useCallback((title?: string) => {
    const mockAlarm: AdvancedReminder = {
      id: `alarm_preview_${Date.now()}`,
      linkedEntityId: 'custom_alarm',
      linkedEntityType: 'custom',
      title: title || 'Scheduled Mindful Ritual & Deep Focus Block',
      scheduledTime: Date.now(),
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      soundPreset: 'tibetan_singing_bowl',
      vibrationPattern: 'pulse',
      status: 'pending',
      snoozeCount: 0,
      createdAt: Date.now()
    };
    setActiveAlarmReminder(mockAlarm);
  }, []);

  // Roadmap Operations
  const addRoadmapGoal = (goalData: Omit<RoadmapGoal, 'id' | 'createdAt' | 'updatedAt'>) => {
    const now = Date.now();
    const newGoal: RoadmapGoal = {
      ...goalData,
      id: 'goal_' + now,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => ({
      ...prev,
      roadmapGoals: [newGoal, ...prev.roadmapGoals]
    }));
    awardXp(20, 'New Learning Goal Created');
    showToast('🎯 Learning Goal Created (+20 XP)');
  };

  const updateRoadmapGoal = (id: string, updates: Partial<RoadmapGoal>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      roadmapGoals: prev.roadmapGoals.map(g => (g.id === id ? { ...g, ...updates, updatedAt: now } : g))
    }));
    showToast('Goal updated');
  };

  const deleteRoadmapGoal = (id: string) => {
    setState(prev => ({
      ...prev,
      roadmapGoals: prev.roadmapGoals.filter(g => g.id !== id),
      roadmapSteps: prev.roadmapSteps.filter(s => s.goalId !== id)
    }));
    showToast('Learning goal deleted');
  };

  const addRoadmapStep = (stepData: Omit<RoadmapStep, 'id' | 'createdAt' | 'updatedAt'>) => {
    const now = Date.now();
    const newStep: RoadmapStep = {
      ...stepData,
      id: 'step_' + now,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => ({
      ...prev,
      roadmapSteps: [...prev.roadmapSteps, newStep]
    }));
    awardXp(10, 'Prerequisite step added');
    showToast('Prerequisite step added (+10 XP)');
  };

  const updateRoadmapStep = (id: string, updates: Partial<RoadmapStep>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      roadmapSteps: prev.roadmapSteps.map(s => (s.id === id ? { ...s, ...updates, updatedAt: now } : s))
    }));
    showToast('Step updated');
  };

  const deleteRoadmapStep = (id: string) => {
    setState(prev => ({
      ...prev,
      roadmapSteps: prev.roadmapSteps.filter(s => s.id !== id && s.parentId !== id)
    }));
    showToast('Step deleted');
  };

  const toggleRoadmapStepComplete = (id: string) => {
    const target = state.roadmapSteps.find(s => s.id === id);
    if (!target) return;
    const nextCompleted = !target.isCompleted;
    const now = Date.now();

    setState(prev => ({
      ...prev,
      roadmapSteps: prev.roadmapSteps.map(s => (s.id === id ? { ...s, isCompleted: nextCompleted, updatedAt: now } : s))
    }));

    if (nextCompleted) {
      soundManager.playChime('success');
      awardXp(15, 'Prerequisite completed');
      awardCoins(1);
      confetti({ particleCount: 20, spread: 45, origin: { y: 0.8 } });
      showToast('🌟 Prerequisite step completed (+15 XP, +1 🪙)');
    } else {
      showToast('Step marked uncompleted');
    }
  };

  const addRoadmapTag = (name: string, color: string) => {
    const newTag: RoadmapTag = {
      id: 'tag_' + Date.now(),
      name,
      color,
    };
    setState(prev => ({
      ...prev,
      roadmapTags: [...prev.roadmapTags, newTag]
    }));
    showToast(`Tag "${name}" created`);
  };

  const deleteRoadmapTag = (id: string) => {
    setState(prev => ({
      ...prev,
      roadmapTags: prev.roadmapTags.filter(t => t.id !== id)
      // Per instructions: "When deleting a tag, do not delete the learning items associated with it."
    }));
    showToast('Tag deleted');
  };

  // === PROGRESSION LAB & ACTIVITY LOG METHODS ===
  const addMeasurableTarget = (targetData: Omit<MeasurableTarget, 'id' | 'createdAt' | 'updatedAt' | 'currentProgress'>) => {
    const now = Date.now();
    const newTarget: MeasurableTarget = {
      ...targetData,
      id: 'target_' + now + '_' + Math.random().toString(36).substring(2, 6),
      currentProgress: targetData.baselineValue || 0,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => ({
      ...prev,
      measurableTargets: [newTarget, ...prev.measurableTargets]
    }));
    soundManager.playChime('click');
    showToast(`Target "${targetData.title}" created`);
  };

  const updateMeasurableTarget = (id: string, updates: Partial<MeasurableTarget>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      measurableTargets: prev.measurableTargets.map(t => (t.id === id ? { ...t, ...updates, updatedAt: now } : t))
    }));
    showToast('Target updated');
  };

  const deleteMeasurableTarget = (id: string) => {
    setState(prev => ({
      ...prev,
      measurableTargets: prev.measurableTargets.filter(t => t.id !== id)
    }));
    showToast('Target removed');
  };

  const toggleTargetStatus = (id: string, newStatus: TargetStatus) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      measurableTargets: prev.measurableTargets.map(t => (t.id === id ? { ...t, status: newStatus, updatedAt: now } : t))
    }));
    showToast(`Target marked ${newStatus}`);
  };

  const toggleTargetMilestone = (targetId: string, milestoneId: string) => {
    const target = state.measurableTargets.find(t => t.id === targetId);
    if (!target) return;
    const milestone = target.milestones.find(m => m.id === milestoneId);
    if (!milestone) return;
    const nextCompleted = !milestone.isCompleted;
    const now = Date.now();

    const updatedMilestones = target.milestones.map(m =>
      m.id === milestoneId ? { ...m, isCompleted: nextCompleted, completedAt: nextCompleted ? now : undefined } : m
    );

    const completedCount = updatedMilestones.filter(m => m.isCompleted).length;
    const newProgress = target.type === 'milestone' ? completedCount : target.currentProgress;

    setState(prev => ({
      ...prev,
      measurableTargets: prev.measurableTargets.map(t =>
        t.id === targetId ? { ...t, milestones: updatedMilestones, currentProgress: newProgress, updatedAt: now } : t
      )
    }));

    if (nextCompleted) {
      soundManager.playChime('success');
      awardXp(25, `Milestone reached: ${milestone.title}`);
      awardCoins(2);
      confetti({ particleCount: 30, spread: 60, origin: { y: 0.8 } });
      showToast(`🎯 Milestone reached: ${milestone.title} (+25 XP, +2 🪙)`);
    } else {
      showToast('Milestone uncompleted');
    }
  };

  const logActivityRecord = (data: {
    title: string;
    domain: ActivityRecord['domain'];
    value: number;
    unit: string;
    durationMinutes?: number;
    targetId?: string | null;
    skillId?: string | null;
    roadmapGoalId?: string | null;
    notes?: string;
    tagIds: string[];
    isPlanned?: boolean;
    metadata?: Record<string, any>;
  }) => {
    const now = Date.now();
    const today = DateUtils.todayStr();
    const baseXp = Math.min(50, Math.max(10, Math.round(data.value > 0 ? (data.durationMinutes ? data.durationMinutes * 0.5 : 15) : 10)));
    const coinsEarned = Math.max(1, Math.floor(baseXp / 10));

    const newRecord: ActivityRecord = {
      id: 'act_' + now + '_' + Math.random().toString(36).substring(2, 6),
      date: today,
      timestamp: now,
      title: data.title,
      domain: data.domain,
      targetId: data.targetId || null,
      skillId: data.skillId || null,
      roadmapGoalId: data.roadmapGoalId || null,
      value: data.value,
      unit: data.unit,
      durationMinutes: data.durationMinutes,
      notes: data.notes,
      tagIds: data.tagIds,
      isPlanned: data.isPlanned !== false,
      metadata: data.metadata,
      xpEarned: baseXp,
      coinsEarned: coinsEarned
    };

    let targetCelebration = false;

    setState(prev => {
      let updatedTargets = prev.measurableTargets;
      if (data.targetId) {
        updatedTargets = prev.measurableTargets.map(t => {
          if (t.id === data.targetId) {
            const oldProgress = t.currentProgress;
            const nextProgress = oldProgress + data.value;
            if (!t.isReductionTarget && oldProgress < t.targetValue && nextProgress >= t.targetValue) {
              targetCelebration = true;
            }
            return {
              ...t,
              currentProgress: nextProgress,
              lastLoggedAt: now,
              updatedAt: now
            };
          }
          return t;
        });
      }

      // Update shared tag usage
      const updatedSharedTags = prev.sharedTags.map(tag => {
        if (data.tagIds.includes(tag.id)) {
          return { ...tag, usageCount: (tag.usageCount || 0) + 1 };
        }
        return tag;
      });

      // Also link to habit event log if linkedSkillId / skillId exists
      let updatedEv = prev.ev;
      const effectiveSkillId = data.skillId || (data.targetId ? prev.measurableTargets.find(t => t.id === data.targetId)?.linkedSkillId : null);
      if (effectiveSkillId) {
        const existingEvIndex = prev.ev.findIndex(e => e.n === effectiveSkillId && e.d === today);
        if (existingEvIndex >= 0) {
          updatedEv = prev.ev.map((e, idx) => (idx === existingEvIndex ? { ...e, c: e.c + 1, x: e.x + baseXp, t: now } : e));
        } else {
          updatedEv = [...prev.ev, { t: now, d: today, n: effectiveSkillId, c: 1, x: baseXp }];
        }
      } else {
        // Record domain-level activity event in ev so XP is recorded exactly once
        updatedEv = [...prev.ev, { t: now, d: today, n: `act_${data.domain}`, c: 1, x: baseXp }];
      }

      return {
        ...prev,
        activityRecords: [newRecord, ...prev.activityRecords],
        measurableTargets: updatedTargets,
        sharedTags: updatedSharedTags,
        ev: updatedEv
      };
    });

    triggerXpFeedback(baseXp, `Logged: ${data.title}`);
    awardCoins(coinsEarned);

    if (targetCelebration) {
      soundManager.playChime('levelUp');
      confetti({ particleCount: 60, spread: 80, origin: { y: 0.7 } });
      showToast(`🏆 Target Achieved: ${data.title}! (+${baseXp} XP, +${coinsEarned} 🪙)`);
    }
  };

  const deleteActivityRecord = (id: string) => {
    setState(prev => {
      const recordToDelete = prev.activityRecords.find(a => a.id === id);
      if (!recordToDelete) return prev;

      // 1. Revert target progress if linked to measurable target
      let updatedTargets = prev.measurableTargets;
      if (recordToDelete.targetId) {
        updatedTargets = prev.measurableTargets.map(t => {
          if (t.id === recordToDelete.targetId) {
            const nextProgress = Math.max(0, t.currentProgress - recordToDelete.value);
            return {
              ...t,
              currentProgress: nextProgress,
              updatedAt: Date.now()
            };
          }
          return t;
        });
      }

      // 2. Decrement corresponding skill or act event in ev if present
      const effectiveSkillId = recordToDelete.skillId || (recordToDelete.targetId ? prev.measurableTargets.find(t => t.id === recordToDelete.targetId)?.linkedSkillId : null);
      const eventKey = effectiveSkillId || `act_${recordToDelete.domain}`;
      const recordXp = recordToDelete.xpEarned || 15;
      const updatedEv = prev.ev.map(e => {
        if (e.n === eventKey && e.d === recordToDelete.date) {
          return {
            ...e,
            c: Math.max(0, e.c - 1),
            x: Math.max(0, e.x - recordXp)
          };
        }
        return e;
      }).filter(e => e.c > 0 || e.x > 0);

      // 3. Remove corresponding session records across domains
      const updatedWorkouts = prev.workoutSessions.filter(w => w.activityRecordId !== id);
      const updatedReading = prev.readingSessions.filter(r => r.activityRecordId !== id);
      const updatedScreenTime = (prev.screenTimeSessions || []).filter(s => s.activityRecordId !== id);
      const updatedImpact = (prev.impactDeeds || []).filter(d => d.activityRecordId !== id);

      return {
        ...prev,
        activityRecords: prev.activityRecords.filter(a => a.id !== id),
        measurableTargets: updatedTargets,
        ev: updatedEv,
        workoutSessions: updatedWorkouts,
        readingSessions: updatedReading,
        screenTimeSessions: updatedScreenTime,
        impactDeeds: updatedImpact
      };
    });
    soundManager.playChime('click');
    showToast('Activity record removed and targets synchronized');
  };

  const addSharedTag = (tag: Omit<SharedTag, 'id'>) => {
    const newTag: SharedTag = {
      ...tag,
      id: 'tag_' + Date.now() + '_' + Math.random().toString(36).substring(2, 5),
      usageCount: 0
    };
    setState(prev => ({
      ...prev,
      sharedTags: [...prev.sharedTags, newTag]
    }));
    showToast(`Tag "${tag.name}" added`);
  };

  const updateSharedTag = (id: string, updates: Partial<SharedTag>) => {
    setState(prev => ({
      ...prev,
      sharedTags: prev.sharedTags.map(t => (t.id === id ? { ...t, ...updates } : t))
    }));
    showToast('Tag updated');
  };

  const deleteSharedTag = (id: string) => {
    setState(prev => ({
      ...prev,
      sharedTags: prev.sharedTags.filter(t => t.id !== id)
    }));
    showToast('Tag deleted');
  };

  // Workout & Physical Training Progression
  const saveWorkoutSession = (session: {
    routineName: string;
    routineId?: string | null;
    durationMinutes: number;
    exercises: WorkoutExerciseLog[];
    overallRpe?: number;
    notes?: string;
    date?: string;
  }) => {
    const sessionDate = session.date || DateUtils.todayStr();
    const sessionId = 'ws_' + Date.now();
    const actId = 'act_' + Date.now();

    // 1. Calculate volume metrics
    let totalVolumeReps = 0;
    let totalVolumeKg = 0;
    let totalPushupReps = 0;

    session.exercises.forEach(ex => {
      ex.sets.forEach(set => {
        if (set.isCompleted) {
          totalVolumeReps += set.reps;
          totalVolumeKg += set.reps * (set.weightKg || 0);
          if (ex.exerciseId.includes('pushup') || ex.exerciseName.toLowerCase().includes('push-up') || ex.exerciseName.toLowerCase().includes('pushup')) {
            totalPushupReps += set.reps;
          }
        }
      });
    });

    // 2. Check and record Personal Bests
    const newPersonalBests: string[] = [];
    const updatedExerciseLibrary = state.exerciseLibrary.map(ex => {
      const match = session.exercises.find(e => e.exerciseId === ex.id);
      if (!match) return ex;

      const completedSets = match.sets.filter(s => s.isCompleted);
      if (completedSets.length === 0) return ex;

      const sessionMaxReps = Math.max(...completedSets.map(s => s.reps));
      const sessionMaxWeight = Math.max(...completedSets.map(s => s.weightKg || 0));

      const prevPb = ex.personalBest || {};
      let brokePb = false;
      const nextPb = { ...prevPb, lastPerformedDate: sessionDate };

      if (!prevPb.maxReps || sessionMaxReps > prevPb.maxReps) {
        if (sessionMaxReps > 0 && prevPb.maxReps) {
          newPersonalBests.push(`${ex.name}: ${sessionMaxReps} reps (PR)`);
        }
        nextPb.maxReps = sessionMaxReps;
        brokePb = true;
      }

      if (sessionMaxWeight > 0 && (!prevPb.maxWeightKg || sessionMaxWeight > prevPb.maxWeightKg)) {
        if (prevPb.maxWeightKg) {
          newPersonalBests.push(`${ex.name}: ${sessionMaxWeight}kg (PR)`);
        }
        nextPb.maxWeightKg = sessionMaxWeight;
        brokePb = true;
      }

      return brokePb ? { ...ex, personalBest: nextPb } : ex;
    });

    // 3. Calculate XP & Coins
    const baseXp = 25 + Math.min(30, Math.floor(totalVolumeReps / 5)) + (session.overallRpe && session.overallRpe >= 8 ? 10 : 0);
    const coinsEarned = 3 + (newPersonalBests.length > 0 ? 2 : 0);

    // 4. Create Activity Record for Unified Daily Log
    const newActivityRecord: ActivityRecord = {
      id: actId,
      date: sessionDate,
      timestamp: Date.now(),
      title: session.routineName || 'Physical Training Workout',
      domain: 'workout',
      value: totalVolumeReps > 0 ? totalVolumeReps : session.durationMinutes,
      unit: totalVolumeReps > 0 ? 'reps' : 'min',
      durationMinutes: session.durationMinutes,
      notes: session.notes || (newPersonalBests.length ? 'New PBs: ' + newPersonalBests.join(', ') : `Completed ${session.exercises.length} exercises with ${totalVolumeReps} total reps.`),
      tagIds: ['tag_fit_strength', 'tag_fit_calisthenics'],
      isPlanned: true,
      xpEarned: baseXp,
      coinsEarned,
      metadata: {
        routineId: session.routineId,
        exerciseCount: session.exercises.length,
        totalVolumeReps,
        totalVolumeKg,
        overallRpe: session.overallRpe,
        newPersonalBests
      }
    };

    // 5. Create WorkoutSessionRecord
    const newWorkoutSession: WorkoutSessionRecord = {
      id: sessionId,
      date: sessionDate,
      timestamp: Date.now(),
      routineName: session.routineName,
      routineId: session.routineId,
      durationMinutes: session.durationMinutes,
      totalVolumeReps,
      totalVolumeKg,
      exercises: session.exercises,
      overallRpe: session.overallRpe,
      notes: session.notes,
      activityRecordId: actId,
      xpEarned: baseXp,
      coinsEarned,
      newPersonalBests
    };

    // 6. Update linked measurable targets (e.g. push-ups target)
    let updatedTargets = state.measurableTargets.map(t => {
      // Direct push-up target update
      if (t.id === 'target_pushups' && totalPushupReps > 0) {
        const nextProg = t.currentProgress + totalPushupReps;
        return {
          ...t,
          currentProgress: nextProg,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      // Or target explicitly linked to this routine
      if (session.routineId && t.id === state.workoutTemplates.find(r => r.id === session.routineId)?.linkedTargetId) {
        const nextProg = t.currentProgress + (t.unit === 'min' ? session.durationMinutes : totalVolumeReps);
        return {
          ...t,
          currentProgress: nextProg,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      return t;
    });

    // 7. Update AppState with all records and Body skill XP event
    setState(prev => ({
      ...prev,
      coins: prev.coins + coinsEarned,
      exerciseLibrary: updatedExerciseLibrary,
      workoutSessions: [newWorkoutSession, ...prev.workoutSessions],
      activityRecords: [newActivityRecord, ...prev.activityRecords],
      measurableTargets: updatedTargets,
      ev: [
        ...prev.ev,
        {
          t: Date.now(),
          d: sessionDate,
          n: 'body', // awards to Body pillar!
          c: 1,
          x: baseXp
        }
      ]
    }));

    // Auto-sync Teal Health & Fitness block to daily timeline
    syncWorkoutToTimeline({
      routineName: session.routineName,
      durationMinutes: session.durationMinutes,
      date: sessionDate,
      notes: session.notes
    });

    // Audio & celebratory feedback
    if (newPersonalBests.length > 0) {
      soundManager.playChime('levelUp');
      confetti({ particleCount: 70, spread: 80, origin: { y: 0.6 } });
      showToast(`🔥 Workout Complete! PR broken: ${newPersonalBests[0]} (+${baseXp} XP, +${coinsEarned} 🪙)`);
    } else {
      soundManager.playChime('success');
      showToast(`💪 Workout Logged: ${session.routineName} (+${baseXp} XP, +${coinsEarned} 🪙)`);
    }
  };

  const deleteWorkoutSession = (id: string) => {
    setState(prev => {
      const targetActId = prev.workoutSessions.find(w => w.id === id)?.activityRecordId;
      return {
        ...prev,
        workoutSessions: prev.workoutSessions.filter(w => w.id !== id),
        activityRecords: targetActId ? prev.activityRecords.filter(a => a.id !== targetActId) : prev.activityRecords
      };
    });
    soundManager.playChime('click');
    showToast('Workout session removed');
  };

  const addCustomExercise = (exercise: Omit<ExerciseItem, 'id' | 'isCustom'>) => {
    const newEx: ExerciseItem = {
      ...exercise,
      id: 'ex_custom_' + Date.now(),
      isCustom: true
    };
    setState(prev => ({
      ...prev,
      exerciseLibrary: [...prev.exerciseLibrary, newEx]
    }));
    showToast(`Added exercise: ${exercise.name}`);
  };

  const deleteCustomExercise = (id: string) => {
    setState(prev => ({
      ...prev,
      exerciseLibrary: prev.exerciseLibrary.filter(e => e.id !== id)
    }));
    showToast('Exercise removed');
  };

  const addWorkoutTemplate = (template: Omit<WorkoutRoutineTemplate, 'id' | 'isCustom' | 'createdAt'>) => {
    const newTpl: WorkoutRoutineTemplate = {
      ...template,
      id: 'tpl_custom_' + Date.now(),
      isCustom: true,
      createdAt: Date.now()
    };
    setState(prev => ({
      ...prev,
      workoutTemplates: [newTpl, ...prev.workoutTemplates]
    }));
    showToast(`Created workout routine: ${template.name}`);
  };

  const deleteWorkoutTemplate = (id: string) => {
    setState(prev => ({
      ...prev,
      workoutTemplates: prev.workoutTemplates.filter(t => t.id !== id)
    }));
    showToast('Routine deleted');
  };

  // Reading & Knowledge Progression
  const logReadingSession = (session: {
    bookId?: string | null;
    bookTitle: string;
    author?: string;
    startPage: number;
    endPage: number;
    durationMinutes: number;
    notes?: string;
    favoriteQuote?: string;
    date?: string;
  }) => {
    const sessionDate = session.date || DateUtils.todayStr();
    const sessionId = 'rs_' + Date.now();
    const actId = 'act_' + Date.now();

    const pagesRead = Math.max(0, session.endPage - session.startPage);
    const readingSpeedPpm =
      session.durationMinutes > 0
        ? Math.round((pagesRead / (session.durationMinutes / 60)) * 10) / 10
        : 0;

    const baseXp = 15 + Math.min(30, Math.floor(pagesRead / 2));
    const coinsEarned = 2 + (pagesRead >= 20 ? 1 : 0);

    // 1. Create Unified Activity Record
    const newActivityRecord: ActivityRecord = {
      id: actId,
      date: sessionDate,
      timestamp: Date.now(),
      title: `Reading: ${session.bookTitle}`,
      domain: 'reading',
      value: pagesRead,
      unit: 'pages',
      durationMinutes: session.durationMinutes,
      notes:
        session.notes ||
        (session.favoriteQuote ? `"${session.favoriteQuote}"` : `Read pages ${session.startPage}–${session.endPage}`),
      tagIds: ['tag_read_nonfiction'],
      isPlanned: true,
      xpEarned: baseXp,
      coinsEarned,
      metadata: {
        bookId: session.bookId,
        startPage: session.startPage,
        endPage: session.endPage,
        readingSpeedPpm,
        favoriteQuote: session.favoriteQuote
      }
    };

    // 2. Create ReadingSessionRecord
    const newReadingSession: ReadingSessionRecord = {
      id: sessionId,
      bookId: session.bookId,
      bookTitle: session.bookTitle,
      author: session.author,
      date: sessionDate,
      timestamp: Date.now(),
      startPage: session.startPage,
      endPage: session.endPage,
      pagesRead,
      durationMinutes: session.durationMinutes,
      notes: session.notes,
      favoriteQuote: session.favoriteQuote,
      readingSpeedPpm,
      activityRecordId: actId,
      xpEarned: baseXp,
      coinsEarned
    };

    // 3. Update Book in Library if bookId matches
    let bookFinished = false;
    const updatedBooks = state.bookResources.map(b => {
      if (session.bookId && b.id === session.bookId) {
        const nextPages = Math.max(b.pagesRead || 0, session.endPage);
        const nextPercent = b.totalPages > 0 ? Math.min(100, Math.round((nextPages / b.totalPages) * 100)) : 100;
        const isNowFinished = nextPages >= b.totalPages;
        if (isNowFinished && b.status !== 'completed') {
          bookFinished = true;
        }

        const quotes = b.favoriteQuotes || [];
        if (session.favoriteQuote && !quotes.includes(session.favoriteQuote)) {
          quotes.push(session.favoriteQuote);
        }

        return {
          ...b,
          pagesRead: nextPages,
          readingProgressPercent: nextPercent,
          status: isNowFinished ? ('completed' as const) : ('reading' as const),
          completedDate: isNowFinished ? sessionDate : b.completedDate,
          lastReadTimestamp: Date.now(),
          favoriteQuotes: quotes
        };
      }
      return b;
    });

    // 4. Update linked reading measurable targets (e.g. target_reading)
    const updatedTargets = state.measurableTargets.map(t => {
      if (t.category === 'reading' || t.id === 'target_reading') {
        const nextProg = t.currentProgress + (t.unit === 'pages' ? pagesRead : session.durationMinutes);
        return {
          ...t,
          currentProgress: nextProg,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      return t;
    });

    // 5. Update AppState
    setState(prev => ({
      ...prev,
      coins: prev.coins + coinsEarned,
      bookResources: updatedBooks,
      readingSessions: [newReadingSession, ...prev.readingSessions],
      activityRecords: [newActivityRecord, ...prev.activityRecords],
      measurableTargets: updatedTargets,
      ev: [
        ...prev.ev,
        {
          t: Date.now(),
          d: sessionDate,
          n: 'l2', // awards to Learn pillar!
          c: 1,
          x: baseXp
        }
      ]
    }));

    if (bookFinished) {
      soundManager.playChime('levelUp');
      confetti({ particleCount: 80, spread: 90, origin: { y: 0.6 } });
      showToast(`🎉 Book Finished: ${session.bookTitle}! (+${baseXp + 50} XP, +${coinsEarned + 10} 🪙)`);
    } else {
      soundManager.playChime('success');
      showToast(`📖 Reading Logged: ${pagesRead} pages in ${session.durationMinutes}m (+${baseXp} XP, +${coinsEarned} 🪙)`);
    }
  };

  const deleteReadingSession = (id: string) => {
    setState(prev => {
      const targetActId = prev.readingSessions.find(r => r.id === id)?.activityRecordId;
      return {
        ...prev,
        readingSessions: prev.readingSessions.filter(r => r.id !== id),
        activityRecords: targetActId ? prev.activityRecords.filter(a => a.id !== targetActId) : prev.activityRecords
      };
    });
    soundManager.playChime('click');
    showToast('Reading session removed');
  };

  const addCustomBook = (book: Omit<BookResourceItem, 'id' | 'isCustom'>) => {
    const newBook: BookResourceItem = {
      ...book,
      id: 'book_custom_' + Date.now(),
      isCustom: true
    };
    setState(prev => ({
      ...prev,
      bookResources: [...prev.bookResources, newBook]
    }));
    showToast(`Added "${book.title}" to reading library`);
  };

  const updateBookReadingStatus = (
    bookId: string,
    status: BookResourceItem['status'],
    userRating?: number
  ) => {
    setState(prev => ({
      ...prev,
      bookResources: prev.bookResources.map(b => {
        if (b.id === bookId) {
          return {
            ...b,
            status,
            userRating: userRating !== undefined ? userRating : b.userRating,
            completedDate: status === 'completed' ? DateUtils.todayStr() : b.completedDate
          };
        }
        return b;
      })
    }));
    showToast('Book status updated');
  };

  const updateBookResource = (bookId: string, updates: Partial<BookResourceItem>) => {
    setState(prev => ({
      ...prev,
      bookResources: prev.bookResources.map(b => b.id === bookId ? { ...b, ...updates } : b)
    }));
    soundManager.playChime('click');
    showToast('Book updated');
  };

  const updateVideoResource = (videoId: string, updates: Partial<VideoResourceItem>) => {
    setState(prev => ({
      ...prev,
      videoResources: prev.videoResources.map(v => v.id === videoId ? { ...v, ...updates } : v)
    }));
    soundManager.playChime('click');
    showToast('Masterclass updated');
  };

  // Digital Wellbeing & Screen-Time Progression
  const logScreenTimeSession = (session: {
    appName: string;
    appId?: string;
    category: ScreenTimeCategory;
    durationMinutes: number;
    isIntentional: boolean;
    notes?: string;
    triggerCue?: string;
    date?: string;
  }) => {
    const sessionDate = session.date || DateUtils.todayStr();
    const sessionId = 'st_' + Date.now();
    const actId = 'act_' + Date.now();

    // 1. Create Activity Record for Unified Daily Log
    const newActivityRecord: ActivityRecord = {
      id: actId,
      date: sessionDate,
      timestamp: Date.now(),
      title: `Screen Time: ${session.appName} (${session.isIntentional ? 'Intentional' : 'Doom-scroll / Slip'})`,
      domain: 'screentime',
      value: session.durationMinutes,
      unit: 'min',
      durationMinutes: session.durationMinutes,
      notes: session.notes || (session.triggerCue ? `Trigger: ${session.triggerCue}` : undefined),
      tagIds: ['tag_well_screen'],
      isPlanned: session.isIntentional,
      metadata: {
        appId: session.appId,
        appName: session.appName,
        category: session.category,
        isIntentional: session.isIntentional,
        triggerCue: session.triggerCue
      }
    };

    // 2. Create ScreenTimeSessionRecord
    const newSession: ScreenTimeSessionRecord = {
      id: sessionId,
      appId: session.appId,
      appName: session.appName,
      category: session.category,
      date: sessionDate,
      timestamp: Date.now(),
      durationMinutes: session.durationMinutes,
      isIntentional: session.isIntentional,
      notes: session.notes,
      triggerCue: session.triggerCue,
      activityRecordId: actId
    };

    // 3. Accumulate into reduction target target_doomscroll
    const updatedTargets = state.measurableTargets.map(t => {
      if (t.id === 'target_doomscroll' || (t.category === 'digital' && t.isReductionTarget)) {
        return {
          ...t,
          currentProgress: t.currentProgress + session.durationMinutes,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      return t;
    });

    // 4. Update Anti-Goal if mindless doom-scroll
    let antiGoalsUpdated = state.antiGoals;
    if (!session.isIntentional) {
      antiGoalsUpdated = state.antiGoals.map(ag => {
        if (ag.id === 'q') {
          return {
            ...ag,
            slipsCountToday: ag.slipsCountToday + 1
          };
        }
        return ag;
      });
    }

    setState(prev => ({
      ...prev,
      screenTimeSessions: [newSession, ...prev.screenTimeSessions],
      activityRecords: [newActivityRecord, ...prev.activityRecords],
      measurableTargets: updatedTargets,
      antiGoals: antiGoalsUpdated
    }));

    if (session.isIntentional) {
      soundManager.playChime('success');
      awardXp(10, 'Intentional screen time recorded');
      showToast(`🛡️ Intentional ${session.appName} session logged (${session.durationMinutes}m)`);
    } else {
      soundManager.playChime('timer');
      showToast(`📱 ${session.appName} logged (${session.durationMinutes}m). Take a mindful pause!`);
    }
  };

  const deleteScreenTimeSession = (id: string) => {
    setState(prev => {
      const targetActId = prev.screenTimeSessions.find(s => s.id === id)?.activityRecordId;
      return {
        ...prev,
        screenTimeSessions: prev.screenTimeSessions.filter(s => s.id !== id),
        activityRecords: targetActId ? prev.activityRecords.filter(a => a.id !== targetActId) : prev.activityRecords
      };
    });
    soundManager.playChime('click');
    showToast('Screen time record removed');
  };

  const addScreenTimeApp = (app: Omit<ScreenTimeAppUsage, 'id'>) => {
    const newApp: ScreenTimeAppUsage = {
      id: 'app_' + Date.now(),
      ...app
    };
    setState(prev => ({
      ...prev,
      screenTimeApps: [...prev.screenTimeApps, newApp]
    }));
    showToast(`Added ${app.name} to monitored apps`);
  };

  const updateScreenTimeApp = (id: string, updates: Partial<ScreenTimeAppUsage>) => {
    setState(prev => ({
      ...prev,
      screenTimeApps: prev.screenTimeApps.map(a => a.id === id ? { ...a, ...updates } : a)
    }));
    showToast('App ceiling updated');
  };

  const deleteScreenTimeApp = (id: string) => {
    setState(prev => ({
      ...prev,
      screenTimeApps: prev.screenTimeApps.filter(a => a.id !== id)
    }));
    showToast('App removed from monitored list');
  };

  // === DAILY IMPACT & MEANINGFUL ACTIONS PROGRESSION ===
  const logImpactDeed = (deed: Omit<ImpactDeedRecord, 'id' | 'timestamp' | 'xpEarned' | 'coinsEarned' | 'activityRecordId'>) => {
    const today = deed.date || DateUtils.todayStr();
    const deedId = 'deed_' + Date.now();
    const actId = 'act_' + Date.now();

    const xpEarned = Math.round(15 + Math.min(5, Math.max(1, deed.impactRating)) * 3);
    const coinsEarned = deed.impactRating >= 4 ? 2 : 1;

    const newDeed: ImpactDeedRecord = {
      id: deedId,
      title: deed.title,
      category: deed.category,
      recipientType: deed.recipientType,
      recipientName: deed.recipientName,
      linkedContactId: deed.linkedContactId,
      date: today,
      timestamp: Date.now(),
      notes: deed.notes,
      impactRating: deed.impactRating,
      activityRecordId: actId,
      xpEarned,
      coinsEarned
    };

    const newActivityRecord: ActivityRecord = {
      id: actId,
      date: today,
      timestamp: Date.now(),
      title: deed.title,
      domain: 'impact',
      value: 1,
      unit: 'deed',
      notes: deed.notes ? `${deed.notes} (Recipient: ${deed.recipientName || deed.recipientType}, Impact: ${deed.impactRating}/5)` : undefined,
      tagIds: ['tag_impact_kind'],
      isPlanned: false,
      xpEarned,
      coinsEarned,
      metadata: {
        category: deed.category,
        recipientType: deed.recipientType,
        recipientName: deed.recipientName,
        impactRating: deed.impactRating,
        linkedContactId: deed.linkedContactId
      }
    };

    const updatedTargets = state.measurableTargets.map(t => {
      if (t.id === 'target_kindness' || (t.category === 'impact' && t.type === 'quantity')) {
        return {
          ...t,
          currentProgress: t.currentProgress + 1,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      return t;
    });

    let updatedContacts = state.relationshipContacts;
    if (deed.linkedContactId) {
      updatedContacts = state.relationshipContacts.map(c => {
        if (c.id === deed.linkedContactId) {
          return {
            ...c,
            lastCheckInDate: today,
            totalCheckIns: c.totalCheckIns + 1
          };
        }
        return c;
      });
    }

    setState(prev => ({
      ...prev,
      impactDeeds: [newDeed, ...prev.impactDeeds],
      activityRecords: [newActivityRecord, ...prev.activityRecords],
      measurableTargets: updatedTargets,
      relationshipContacts: updatedContacts
    }));

    soundManager.playChime('success');
    awardXp(xpEarned, `Kind deed recorded (+${xpEarned} XP)`);
    awardCoins(coinsEarned);
    showToast(`🌱 Meaningful act recorded: ${deed.title} (+${xpEarned} XP, +${coinsEarned} 🪙)`);
  };

  const deleteImpactDeed = (id: string) => {
    setState(prev => {
      const targetActId = prev.impactDeeds.find(d => d.id === id)?.activityRecordId;
      return {
        ...prev,
        impactDeeds: prev.impactDeeds.filter(d => d.id !== id),
        activityRecords: targetActId ? prev.activityRecords.filter(a => a.id !== targetActId) : prev.activityRecords
      };
    });
    soundManager.playChime('click');
    showToast('Impact deed removed');
  };

  const addRelationshipContact = (contact: Omit<RelationshipContact, 'id' | 'totalCheckIns'>) => {
    const newContact: RelationshipContact = {
      id: 'contact_' + Date.now(),
      totalCheckIns: 0,
      ...contact
    };
    setState(prev => ({
      ...prev,
      relationshipContacts: [...prev.relationshipContacts, newContact]
    }));
    soundManager.playChime('click');
    showToast(`Added ${contact.name} to your relationship circle`);
  };

  const updateRelationshipContact = (id: string, updates: Partial<RelationshipContact>) => {
    setState(prev => ({
      ...prev,
      relationshipContacts: prev.relationshipContacts.map(c => (c.id === id ? { ...c, ...updates } : c))
    }));
    soundManager.playChime('click');
    showToast('Contact updated');
  };

  const deleteRelationshipContact = (id: string) => {
    setState(prev => ({
      ...prev,
      relationshipContacts: prev.relationshipContacts.filter(c => c.id !== id)
    }));
    showToast('Contact removed');
  };

  const logRelationshipCheckIn = (contactId: string, notes?: string, channel?: ContactChannel) => {
    const contact = state.relationshipContacts.find(c => c.id === contactId);
    if (!contact) return;
    const today = DateUtils.todayStr();
    const deedId = 'deed_' + Date.now();
    const actId = 'act_' + Date.now();
    const ch = channel || contact.preferredChannel || 'call';
    const channelLabel = ch === 'call' ? 'phone call' : ch === 'text' ? 'message' : ch === 'coffee' ? 'coffee catch-up' : ch === 'in_person' ? 'in-person visit' : 'letter';

    const newDeed: ImpactDeedRecord = {
      id: deedId,
      title: `Checked in with ${contact.name} via ${channelLabel}`,
      category: 'kindness_other',
      recipientType: contact.relationshipType === 'partner' ? 'partner' : contact.relationshipType === 'family' ? 'family' : 'friend',
      recipientName: contact.name,
      linkedContactId: contact.id,
      date: today,
      timestamp: Date.now(),
      notes: notes || `Meaningful reach-out via ${channelLabel}. Sustaining cadence (${contact.targetCadenceDays}d target).`,
      impactRating: 4,
      activityRecordId: actId,
      xpEarned: 25,
      coinsEarned: 2
    };

    const newActivityRecord: ActivityRecord = {
      id: actId,
      date: today,
      timestamp: Date.now(),
      title: `Touchpoint: ${contact.name} (${channelLabel})`,
      domain: 'impact',
      value: 1,
      unit: 'touchpoint',
      notes: notes || `Meaningful social check-in with ${contact.name}`,
      tagIds: ['tag_impact_kind'],
      isPlanned: false,
      xpEarned: 25,
      coinsEarned: 2,
      metadata: {
        contactId: contact.id,
        contactName: contact.name,
        channel: ch
      }
    };

    const updatedTargets = state.measurableTargets.map(t => {
      if (t.id === 'target_kindness' || (t.category === 'impact' && t.type === 'quantity')) {
        return {
          ...t,
          currentProgress: t.currentProgress + 1,
          lastLoggedAt: Date.now(),
          updatedAt: Date.now()
        };
      }
      return t;
    });

    setState(prev => ({
      ...prev,
      relationshipContacts: prev.relationshipContacts.map(c => {
        if (c.id === contactId) {
          return {
            ...c,
            lastCheckInDate: today,
            totalCheckIns: c.totalCheckIns + 1
          };
        }
        return c;
      }),
      impactDeeds: [newDeed, ...prev.impactDeeds],
      activityRecords: [newActivityRecord, ...prev.activityRecords],
      measurableTargets: updatedTargets
    }));

    soundManager.playChime('success');
    awardXp(25, `Touchpoint with ${contact.name}`);
    awardCoins(2);
    showToast(`💌 Touchpoint with ${contact.name} recorded! (+25 XP, +2 🪙)`);
  };

  // Adaptive Reminders Management
  const [isReminderModalOpen, setIsReminderModalOpen] = useState<boolean>(false);
  const [reminderTick, setReminderTick] = useState<number>(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setReminderTick(t => t + 1);
    }, 30000);
    return () => clearInterval(timer);
  }, []);

  const activeReminders = useMemo(() => {
    return generateAdaptiveReminders(state);
  }, [state, reminderTick]);

  const updateAdaptiveReminderSettings = useCallback((updates: Partial<AdaptiveReminderSettings>) => {
    setState(prev => {
      const current = prev.adaptiveReminderSettings || { ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS };
      return {
        ...prev,
        adaptiveReminderSettings: {
          ...current,
          ...updates,
          channels: {
            ...current.channels,
            ...(updates.channels || {})
          }
        }
      };
    });
  }, []);

  const snoozeReminder = useCallback((reminderId: string, durationMinutes: number) => {
    soundManager.playChime('click');
    const until = Date.now() + durationMinutes * 60 * 1000;
    setState(prev => {
      const current = prev.adaptiveReminderSettings || { ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS };
      return {
        ...prev,
        adaptiveReminderSettings: {
          ...current,
          snoozedUntil: {
            ...(current.snoozedUntil || {}),
            [reminderId]: until
          }
        }
      };
    });
    showToast(`Snoozed for ${durationMinutes >= 60 ? Math.round(durationMinutes / 60) + 'h' : durationMinutes + 'm'}`);
  }, [showToast]);

  const dismissReminderForToday = useCallback((reminderId: string) => {
    soundManager.playChime('click');
    const today = DateUtils.todayStr();
    setState(prev => {
      const current = prev.adaptiveReminderSettings || { ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS };
      return {
        ...prev,
        adaptiveReminderSettings: {
          ...current,
          dismissedToday: {
            ...(current.dismissedToday || {}),
            [reminderId]: today
          }
        }
      };
    });
    showToast('Dismissed for today');
  }, [showToast]);

  const clearReminderSnooze = useCallback((reminderId: string) => {
    setState(prev => {
      const current = prev.adaptiveReminderSettings || { ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS };
      const updated = { ...(current.snoozedUntil || {}) };
      delete updated[reminderId];
      return {
        ...prev,
        adaptiveReminderSettings: {
          ...current,
          snoozedUntil: updated
        }
      };
    });
  }, []);

  // Multi-Day Alarms Implementation
  const addMultiDayAlarm = (alarmData: Omit<MultiDayAlarm, 'id'>) => {
    const newAlarm: MultiDayAlarm = {
      id: 'alarm_' + Date.now(),
      ...alarmData
    };
    setState(prev => ({
      ...prev,
      multiDayAlarms: [...(prev.multiDayAlarms || []), newAlarm]
    }));
    soundManager.playChime('success');
    showToast(`⏰ Alarm "${alarmData.label}" scheduled!`);
  };

  const updateMultiDayAlarm = (id: string, updates: Partial<MultiDayAlarm>) => {
    setState(prev => ({
      ...prev,
      multiDayAlarms: (prev.multiDayAlarms || []).map(a => a.id === id ? { ...a, ...updates } : a)
    }));
    soundManager.playChime('click');
    showToast('Alarm updated');
  };

  const deleteMultiDayAlarm = (id: string) => {
    setState(prev => ({
      ...prev,
      multiDayAlarms: (prev.multiDayAlarms || []).filter(a => a.id !== id)
    }));
    nativeReminderBridge.cancelReminder(id).catch(() => {});
    for (let i = 1; i <= 5; i++) {
      nativeReminderBridge.cancelReminder(`${id}__${i}`).catch(() => {});
    }
    soundManager.playChime('click');
    showToast('Alarm deleted');
  };

  const toggleMultiDayAlarm = (id: string) => {
    const target = (stateRef.current.multiDayAlarms || []).find(a => a.id === id);
    const nextEnabled = target ? !target.enabled : true;
    setState(prev => ({
      ...prev,
      multiDayAlarms: (prev.multiDayAlarms || []).map(a =>
        a.id === id ? { ...a, enabled: !a.enabled } : a
      )
    }));
    if (target) {
      showToast(nextEnabled ? `⏰ Alarm "${target.label}" active` : `Muted "${target.label}"`);
    }
    soundManager.playChime('click');
  };

  // ==========================================
  // BQ-007: UNIFIED TASKS, GOALS & TIME BLOCKS
  // ==========================================

  const addConnectedTask = (taskData: Omit<ConnectedTask, 'id' | 'createdAt' | 'updatedAt'>): ConnectedTask => {
    const now = Date.now();
    const newTask: ConnectedTask = {
      ...taskData,
      id: `task_${now}_${Math.random().toString(36).slice(2, 6)}`,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => {
      const nextTasks = [...(prev.connectedTasks || []), newTask];
      let nextGoals = prev.connectedGoals || [];
      if (newTask.goalId) {
        nextGoals = nextGoals.map(g => {
          if (g.id === newTask.goalId && !g.taskIds.includes(newTask.id)) {
            const updatedTaskIds = [...g.taskIds, newTask.id];
            const updatedProgress = calculateGoalProgress(g, nextTasks.filter(t => updatedTaskIds.includes(t.id)));
            return { ...g, taskIds: updatedTaskIds, progressPercent: updatedProgress, updatedAt: now };
          }
          return g;
        });
      }
      return {
        ...prev,
        connectedTasks: nextTasks,
        connectedGoals: nextGoals,
      };
    });
    soundManager.playChime('click');
    showToast(`Task "${newTask.title}" added`);
    return newTask;
  };

  const updateConnectedTask = (id: string, updates: Partial<ConnectedTask>) => {
    const now = Date.now();
    setState(prev => {
      const nextTasks = (prev.connectedTasks || []).map(t => {
        if (t.id === id) {
          return { ...t, ...updates, updatedAt: now };
        }
        return t;
      });

      const affectedTask = nextTasks.find(t => t.id === id);
      let nextGoals = prev.connectedGoals || [];
      if (affectedTask?.goalId) {
        nextGoals = nextGoals.map(g => {
          if (g.id === affectedTask.goalId) {
            const goalTasks = nextTasks.filter(t => g.taskIds.includes(t.id) || t.goalId === g.id);
            return {
              ...g,
              progressPercent: calculateGoalProgress(g, goalTasks),
              updatedAt: now,
            };
          }
          return g;
        });
      }

      return {
        ...prev,
        connectedTasks: nextTasks,
        connectedGoals: nextGoals,
      };
    });
  };

  const deleteConnectedTask = (id: string) => {
    setState(prev => {
      const taskToDelete = (prev.connectedTasks || []).find(t => t.id === id);
      const nextTasks = (prev.connectedTasks || []).filter(t => t.id !== id);
      const nextBlocks = (prev.connectedTimeBlocks || []).filter(b => b.id !== id && b.linkedEntityId !== id);

      let nextGoals = prev.connectedGoals || [];
      if (taskToDelete?.goalId) {
        nextGoals = nextGoals.map(g => {
          if (g.id === taskToDelete.goalId) {
            const updatedTaskIds = g.taskIds.filter(tid => tid !== id);
            const goalTasks = nextTasks.filter(t => updatedTaskIds.includes(t.id) || t.goalId === g.id);
            return {
              ...g,
              taskIds: updatedTaskIds,
              progressPercent: calculateGoalProgress(g, goalTasks),
              updatedAt: Date.now(),
            };
          }
          return g;
        });
      }

      return {
        ...prev,
        connectedTasks: nextTasks,
        connectedTimeBlocks: nextBlocks,
        connectedGoals: nextGoals,
      };
    });
    soundManager.playChime('click');
    showToast('Task deleted');
  };

  const toggleConnectedTaskStatus = (id: string) => {
    const now = Date.now();
    let completedNow = false;
    let taskTitle = '';

    setState(prev => {
      const target = (prev.connectedTasks || []).find(t => t.id === id);
      if (!target) return prev;

      completedNow = target.status !== 'done';
      taskTitle = target.title;
      const nextStatus: TaskStatus = completedNow ? 'done' : 'todo';
      const completedAt = completedNow ? now : null;

      const nextTasks = (prev.connectedTasks || []).map(t => {
        if (t.id === id) {
          return {
            ...t,
            status: nextStatus,
            completedAt,
            updatedAt: now,
          };
        }
        return t;
      });

      const nextBlocks = (prev.connectedTimeBlocks || []).map(b => {
        if (b.id === id || b.linkedEntityId === id) {
          return {
            ...b,
            outcome: (completedNow ? 'completed' : 'scheduled') as TimeBlockOutcome,
            updatedAt: now,
          };
        }
        return b;
      });

      let nextGoals = prev.connectedGoals || [];
      if (target.goalId) {
        nextGoals = nextGoals.map(g => {
          if (g.id === target.goalId) {
            const goalTasks = nextTasks.filter(t => g.taskIds.includes(t.id) || t.goalId === g.id);
            return {
              ...g,
              progressPercent: calculateGoalProgress(g, goalTasks),
              updatedAt: now,
            };
          }
          return g;
        });
      }

      let nextEvents = prev.progressEvents || [];
      if (completedNow) {
        const pe = createProgressEvent({
          sourceEntityType: 'task',
          sourceEntityId: id,
          pillar: target.pillar,
          xpEarned: 15,
          coinsEarned: 5,
          metadata: { title: target.title },
        });
        nextEvents = [...nextEvents, pe];
      }

      return {
        ...prev,
        connectedTasks: nextTasks,
        connectedTimeBlocks: nextBlocks,
        connectedGoals: nextGoals,
        progressEvents: nextEvents,
      };
    });

    if (completedNow) {
      soundManager.playChime('success');
      awardXp(15, `Completed task: ${taskTitle}`);
      awardCoins(5);
      showToast(`⚡ Completed task "${taskTitle}" (+15 XP, +5 coins)`);
    } else {
      soundManager.playChime('click');
      showToast(`Task reopened`);
    }
  };

  const addConnectedGoal = (goalData: Omit<ConnectedGoal, 'id' | 'createdAt' | 'updatedAt' | 'progressPercent'>): ConnectedGoal => {
    const now = Date.now();
    const newGoal: ConnectedGoal = {
      ...goalData,
      id: `goal_${now}_${Math.random().toString(36).slice(2, 6)}`,
      progressPercent: 0,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => ({
      ...prev,
      connectedGoals: [...(prev.connectedGoals || []), newGoal],
    }));
    soundManager.playChime('success');
    showToast(`🎯 Goal "${newGoal.title}" created!`);
    return newGoal;
  };

  const updateConnectedGoal = (id: string, updates: Partial<ConnectedGoal>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      connectedGoals: (prev.connectedGoals || []).map(g => {
        if (g.id === id) {
          const updated = { ...g, ...updates, updatedAt: now };
          const linkedTasks = (prev.connectedTasks || []).filter(t => updated.taskIds?.includes(t.id) || t.goalId === id);
          updated.progressPercent = calculateGoalProgress(updated, linkedTasks);
          return updated;
        }
        return g;
      }),
    }));
    soundManager.playChime('click');
  };

  const deleteConnectedGoal = (id: string) => {
    setState(prev => ({
      ...prev,
      connectedGoals: (prev.connectedGoals || []).filter(g => g.id !== id),
      connectedTasks: (prev.connectedTasks || []).map(t => {
        if (t.goalId === id) {
          return { ...t, goalId: null, isBacklog: t.timeBlockId == null, updatedAt: Date.now() };
        }
        return t;
      }),
    }));
    soundManager.playChime('click');
    showToast('Goal deleted (linked tasks preserved in backlog)');
  };

  const toggleGoalMilestone = (goalId: string, milestoneId: string) => {
    const now = Date.now();
    let isCompletedNow = false;
    let milestoneTitle = '';

    setState(prev => {
      const nextGoals = (prev.connectedGoals || []).map(g => {
        if (g.id === goalId) {
          const nextMilestones = g.milestones.map(m => {
            if (m.id === milestoneId) {
              isCompletedNow = !m.isCompleted;
              milestoneTitle = m.title;
              return {
                ...m,
                isCompleted: isCompletedNow,
                completedAt: isCompletedNow ? now : null,
              };
            }
            return m;
          });
          const updatedGoal = { ...g, milestones: nextMilestones, updatedAt: now };
          const linkedTasks = (prev.connectedTasks || []).filter(t => updatedGoal.taskIds?.includes(t.id) || t.goalId === goalId);
          updatedGoal.progressPercent = calculateGoalProgress(updatedGoal, linkedTasks);
          return updatedGoal;
        }
        return g;
      });

      return {
        ...prev,
        connectedGoals: nextGoals,
      };
    });

    if (isCompletedNow) {
      soundManager.playChime('success');
      awardXp(30, `Achieved milestone: ${milestoneTitle}`);
      awardCoins(10);
      showToast(`🏆 Milestone achieved: "${milestoneTitle}" (+30 XP, +10 coins)!`);
    } else {
      soundManager.playChime('click');
    }
  };

  const addConnectedTimeBlock = (blockData: Omit<ConnectedTimeBlock, 'id' | 'createdAt' | 'updatedAt'>): ConnectedTimeBlock => {
    const now = Date.now();
    const newBlock: ConnectedTimeBlock = {
      ...blockData,
      id: `block_${now}_${Math.random().toString(36).slice(2, 6)}`,
      createdAt: now,
      updatedAt: now,
    };
    setState(prev => ({
      ...prev,
      connectedTimeBlocks: [...(prev.connectedTimeBlocks || []), newBlock],
    }));
    soundManager.playChime('click');
    showToast(`Time block "${newBlock.title}" scheduled at ${newBlock.startTime}`);
    return newBlock;
  };

  const updateConnectedTimeBlock = (id: string, updates: Partial<ConnectedTimeBlock>) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      connectedTimeBlocks: (prev.connectedTimeBlocks || []).map(b => {
        if (b.id === id) {
          return { ...b, ...updates, updatedAt: now };
        }
        return b;
      }),
    }));
  };

  const deleteConnectedTimeBlock = (id: string) => {
    setState(prev => ({
      ...prev,
      connectedTimeBlocks: (prev.connectedTimeBlocks || []).filter(b => b.id !== id),
      timeBlocks: (prev.timeBlocks || []).filter(b => b.id !== id),
      connectedTasks: (prev.connectedTasks || []).map(t => {
        if (t.timeBlockId === id || t.id === id) {
          return { ...t, timeBlockId: null, isBacklog: true, updatedAt: Date.now() };
        }
        return t;
      }),
    }));
    nativeReminderBridge.cancelReminder(`tb_${id}`).catch(() => {});
    soundManager.playChime('click');
    showToast('Time block removed');
  };

  const completeTimeBlock = (id: string, actualDurationMinutes?: number) => {
    const now = Date.now();
    let blockTitle = '';
    let category = 'deep-work';
    let durationMins = 30;

    setState(prev => {
      const targetBlock = (prev.connectedTimeBlocks || []).find(b => b.id === id);
      if (!targetBlock) return prev;

      blockTitle = targetBlock.title;
      category = targetBlock.category;
      durationMins = actualDurationMinutes || targetBlock.actualDurationMinutes || targetBlock.estimatedDurationMinutes || 30;

      const nextBlocks = (prev.connectedTimeBlocks || []).map(b => {
        if (b.id === id) {
          return {
            ...b,
            outcome: 'completed' as TimeBlockOutcome,
            actualDurationMinutes: durationMins,
            updatedAt: now,
          };
        }
        return b;
      });

      const nextTasks = (prev.connectedTasks || []).map(t => {
        if (t.id === id || t.timeBlockId === id || t.id === targetBlock.linkedEntityId) {
          return {
            ...t,
            status: 'done' as TaskStatus,
            completedAt: now,
            actualDurationMinutes: durationMins,
            updatedAt: now,
          };
        }
        return t;
      });

      const pillar: TaskPillar = category === 'fitness' ? 'body' : category === 'creative' ? 'build' : 'learn';
      const pe = createProgressEvent({
        sourceEntityType: targetBlock.linkedEntityType || 'standalone',
        sourceEntityId: id,
        pillar,
        xpEarned: 20,
        coinsEarned: 5,
        dateStr: targetBlock.date,
        metadata: { title: blockTitle, durationMinutes: durationMins },
      });

      return {
        ...prev,
        connectedTimeBlocks: nextBlocks,
        connectedTasks: nextTasks,
        progressEvents: [...(prev.progressEvents || []), pe],
      };
    });

    soundManager.playChime('success');
    awardXp(20, `Completed focus block: ${blockTitle}`);
    awardCoins(5);
    showToast(`⏱️ Completed "${blockTitle}" (+20 XP, +5 coins)!`);
  };

  const rescheduleTimeBlock = (id: string, newDate: string, newStartTime: string, newDurationMinutes?: number) => {
    const now = Date.now();
    setState(prev => ({
      ...prev,
      connectedTimeBlocks: (prev.connectedTimeBlocks || []).map(b => {
        if (b.id === id) {
          const duration = newDurationMinutes || b.estimatedDurationMinutes || 30;
          const [sh, sm] = newStartTime.split(':').map(n => parseInt(n, 10) || 0);
          const totalMins = sh * 60 + sm + duration;
          const eh = Math.floor(totalMins / 60) % 24;
          const em = totalMins % 60;
          const endTime = `${String(eh).padStart(2, '0')}:${String(em).padStart(2, '0')}`;

          return {
            ...b,
            date: newDate,
            startTime: newStartTime,
            endTime,
            estimatedDurationMinutes: duration,
            outcome: 'scheduled' as TimeBlockOutcome,
            updatedAt: now,
          };
        }
        return b;
      }),
    }));
    soundManager.playChime('click');
    showToast(`Rescheduled to ${newDate} at ${newStartTime}`);
  };

  // ==========================================
  // MILESTONE 5: LOOKS & LIFE MAXING STUDIO
  // ==========================================

  const updateTransformationDomain = useCallback((id: string, updates: Partial<TransformationDomain>) => {
    setState(prev => {
      const existing = prev.connectedDomains && prev.connectedDomains.length > 0
        ? prev.connectedDomains
        : createInitialTransformationDomains();
      const updatedDomains = existing.map(d =>
        d.id === id ? { ...d, ...updates, updatedAt: Date.now() } : d
      );
      return {
        ...prev,
        connectedDomains: updatedDomains,
      };
    });
    soundManager.playChime('click');
    showToast('Transformation Domain updated');
  }, [showToast]);

  const linkHabitToTransformationDomain = useCallback((domainId: string, habitId: string) => {
    setState(prev => {
      const domains = prev.connectedDomains && prev.connectedDomains.length > 0
        ? prev.connectedDomains
        : createInitialTransformationDomains();
      return {
        ...prev,
        connectedDomains: domains.map(d => d.id === domainId ? linkHabitToDomain(d, habitId) : d)
      };
    });
    soundManager.playChime('success');
    showToast('Habit linked to domain');
  }, [showToast]);

  const unlinkHabitFromTransformationDomain = useCallback((domainId: string, habitId: string) => {
    setState(prev => {
      const domains = prev.connectedDomains && prev.connectedDomains.length > 0
        ? prev.connectedDomains
        : createInitialTransformationDomains();
      return {
        ...prev,
        connectedDomains: domains.map(d => d.id === domainId ? unlinkHabitFromDomain(d, habitId) : d)
      };
    });
    soundManager.playChime('click');
    showToast('Habit unlinked from domain');
  }, [showToast]);

  const linkSkillToTransformationDomain = useCallback((domainId: string, skillId: string) => {
    setState(prev => {
      const domains = prev.connectedDomains && prev.connectedDomains.length > 0
        ? prev.connectedDomains
        : createInitialTransformationDomains();
      return {
        ...prev,
        connectedDomains: domains.map(d => d.id === domainId ? linkSkillToDomain(d, skillId) : d)
      };
    });
    soundManager.playChime('success');
    showToast('Skill linked to domain');
  }, [showToast]);

  const unlinkSkillFromTransformationDomain = useCallback((domainId: string, skillId: string) => {
    setState(prev => {
      const domains = prev.connectedDomains && prev.connectedDomains.length > 0
        ? prev.connectedDomains
        : createInitialTransformationDomains();
      return {
        ...prev,
        connectedDomains: domains.map(d => d.id === domainId ? unlinkSkillFromDomain(d, skillId) : d)
      };
    });
    soundManager.playChime('click');
    showToast('Skill unlinked from domain');
  }, [showToast]);

  const addTransformationCycle = useCallback((cycleData: Omit<TransformationCycle, 'id' | 'createdAt' | 'updatedAt'>): TransformationCycle => {
    const cycle = createTransformationCycle({
      domainIds: cycleData.domainIds,
      priorityGoalIds: cycleData.priorityGoalIds,
      durationDays: cycleData.cycleDuration,
      customDays: cycleData.customDays,
      startDate: cycleData.startDate,
      reflectionNotes: cycleData.reflectionNotes,
    });

    setState(prev => ({
      ...prev,
      transformationCycles: [cycle, ...(prev.transformationCycles || [])],
    }));

    soundManager.playChime('success');
    awardXp(30, 'Transformation Sprint Cycle initiated');
    awardCoins(5);
    showToast(`🌟 ${cycle.cycleDuration}-Day Transformation Cycle started! (+30 XP, +5 🪙)`);
    return cycle;
  }, [awardXp, awardCoins, showToast]);

  const updateTransformationCycle = useCallback((id: string, updates: Partial<TransformationCycle>) => {
    setState(prev => ({
      ...prev,
      transformationCycles: (prev.transformationCycles || []).map(c =>
        c.id === id ? { ...c, ...updates, updatedAt: Date.now() } : c
      ),
    }));
    soundManager.playChime('click');
    showToast('Transformation Cycle updated');
  }, [showToast]);

  const completeTransformationCycle = useCallback((id: string, choice: CycleCompletionChoice, reflection?: string) => {
    setState(prev => {
      const cycles = (prev.transformationCycles || []).map(c =>
        c.id === id
          ? {
              ...c,
              status: choice === 'pause' ? ('paused' as const) : ('completed' as const),
              completionChoice: choice,
              reflectionNotes: reflection
                ? `${c.reflectionNotes ? c.reflectionNotes + '\n\n' : ''}[Review: ${choice.toUpperCase()}] ${reflection}`
                : c.reflectionNotes,
              updatedAt: Date.now(),
            }
          : c
      );

      const pe = createProgressEvent({
        sourceEntityType: 'domain',
        sourceEntityId: id,
        pillar: 'learn',
        xpEarned: 50,
        coinsEarned: 10,
        metadata: { cycleId: id, completionChoice: choice },
      });

      return {
        ...prev,
        transformationCycles: cycles,
        progressEvents: [...(prev.progressEvents || []), pe],
        coins: prev.coins + 10,
      };
    });

    soundManager.playChime('levelUp');
    awardXp(50, 'Transformation Cycle Review completed');
    showToast('🏆 Transformation Cycle Review recorded (+50 XP, +10 🪙)');
  }, [awardXp, showToast]);

  const scheduleDomainAction = useCallback((
    domainId: string,
    actionTitle: string,
    durationMinutes: number = 30,
    dateStr?: string,
    startTime?: string
  ): ConnectedTimeBlock => {
    const domains = state.connectedDomains && state.connectedDomains.length > 0
      ? state.connectedDomains
      : createInitialTransformationDomains();
    const domain = domains.find(d => d.id === domainId) || domains[0];

    const block = createDomainActionTimeBlock({
      domain,
      actionTitle,
      durationMinutes,
      dateStr,
      startTime,
    });

    const task = timeBlockTaskToConnectedTask({
      id: block.id,
      title: block.title,
      category: block.category,
      completed: false,
      inTimeline: true,
      scheduledTime: block.startTime,
      date: block.date,
      actualDurationMinutes: block.actualDurationMinutes ?? durationMinutes,
      estimatedDurationMinutes: block.estimatedDurationMinutes,
      notes: block.notes || '',
    });

    setState(prev => ({
      ...prev,
      connectedTimeBlocks: [...(prev.connectedTimeBlocks || []), block],
      connectedTasks: [...(prev.connectedTasks || []), task],
    }));

    soundManager.playChime('click');
    showToast(`📅 Scheduled "${actionTitle}" in Time Blocking`);
    return block;
  }, [state.connectedDomains, showToast]);

  // Next-Phase: Theme Personalization & Interface Styles (Per Spec Priority 3)
  const updateThemePersonalization = useCallback((updates: Partial<ThemePersonalizationSettings>) => {
    setState(prev => {
      const current = prev.themePersonalization || {
        preset: 'modern_glass',
        activePreset: 'modern_glass',
        density: 'comfortable',
        layoutDensity: 'comfortable',
        customAccentColor: null,
        soundTunePreference: 'calm_bell',
        enableHaptics: true,
        enablePersistentAlarmOverlay: true,
        screenOverrides: {}
      };
      const finalPreset = updates.preset || updates.activePreset || current.preset || current.activePreset || 'modern_glass';
      const finalDensity = updates.density || updates.layoutDensity || current.density || current.layoutDensity || 'comfortable';
      const updated: ThemePersonalizationSettings = {
        ...current,
        ...updates,
        preset: finalPreset,
        activePreset: finalPreset,
        density: finalDensity,
        layoutDensity: finalDensity,
        screenOverrides: {
          ...current.screenOverrides,
          ...(updates.screenOverrides || {})
        }
      };
      return {
        ...prev,
        themePersonalization: updated
      };
    });
    soundManager.playChime('click');
    showToast('Theme preferences updated');
  }, [showToast]);

  const setScreenLayoutOverride = useCallback((screenId: string, stylePreset: InterfaceStylePreset, density?: LayoutDensity) => {
    setState(prev => {
      const current = prev.themePersonalization || {
        preset: 'modern_glass',
        density: 'comfortable',
        customAccentColor: null,
        soundTunePreference: 'calm_bell',
        enableHaptics: true,
        enablePersistentAlarmOverlay: true,
        screenOverrides: {}
      };
      return {
        ...prev,
        themePersonalization: {
          ...current,
          screenOverrides: {
            ...current.screenOverrides,
            [screenId]: {
              preset: stylePreset,
              density: density || current.density
            }
          }
        }
      };
    });
    showToast(`Custom style applied to screen`);
  }, [showToast]);

  const clearScreenLayoutOverride = useCallback((screenId: string) => {
    setState(prev => {
      if (!prev.themePersonalization?.screenOverrides?.[screenId]) return prev;
      const nextOverrides = { ...prev.themePersonalization.screenOverrides };
      delete nextOverrides[screenId];
      return {
        ...prev,
        themePersonalization: {
          ...prev.themePersonalization,
          screenOverrides: nextOverrides
        }
      };
    });
    showToast(`Default style restored`);
  }, [showToast]);

  // Next-Phase: Universal Custom Tags
  const addUniversalTag = useCallback((tag: Omit<SharedTag, 'id'>): SharedTag => {
    const newTag: SharedTag = {
      ...tag,
      id: 'tag_' + Date.now() + '_' + Math.random().toString(36).substring(2, 6),
      usageCount: tag.usageCount || 0,
      createdAt: tag.createdAt || Date.now()
    };
    setState(prev => ({
      ...prev,
      sharedTags: [...(prev.sharedTags || []), newTag]
    }));
    soundManager.playChime('click');
    showToast(`Tag "${tag.name}" created`);
    return newTag;
  }, [showToast]);

  // Next-Phase: Exploration & Research Hub ("Things I Want To Do")
  const addExplorationItem = useCallback((itemData: Omit<ExplorationItem, 'id' | 'createdAt' | 'updatedAt'>): ExplorationItem => {
    const now = Date.now();
    const item: ExplorationItem = {
      ...itemData,
      id: 'exp_' + now + '_' + Math.random().toString(36).substring(2, 6),
      createdAt: now,
      updatedAt: now
    };
    setState(prev => ({
      ...prev,
      explorationItems: [item, ...(prev.explorationItems || [])]
    }));
    soundManager.playChime('success');
    showToast(`💡 Added "${item.title}" to Exploration Hub`);
    return item;
  }, [showToast]);

  const updateExplorationItem = useCallback((id: string, updates: Partial<ExplorationItem>) => {
    setState(prev => ({
      ...prev,
      explorationItems: (prev.explorationItems || []).map(item =>
        item.id === id ? { ...item, ...updates, updatedAt: Date.now() } : item
      )
    }));
    soundManager.playChime('click');
  }, []);

  const deleteExplorationItem = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      explorationItems: (prev.explorationItems || []).filter(item => item.id !== id)
    }));
    soundManager.playChime('click');
    showToast('Exploration item removed');
  }, [showToast]);

  const convertExplorationToTaskOrGoal = useCallback((id: string, type: 'task' | 'goal') => {
    const item = (state.explorationItems || []).find(e => e.id === id);
    if (!item) return;

    if (type === 'task') {
      addConnectedTask({
        title: item.title,
        notes: item.description || item.researchNotes || '',
        pillar: (item.pillar as TaskPillar) || 'learn',
        priority: 'medium',
        status: 'todo',
        isBacklog: true,
        tags: item.tagIds || [],
        estimatedDurationMinutes: item.timeEstimateMinutes || 30,
        checklist: (item.checklist || []).map(c => ({
          id: c.id,
          text: c.title,
          completed: c.isCompleted,
          completedAt: c.isCompleted ? Date.now() : null
        }))
      });
      updateExplorationItem(id, { status: 'converted_to_task' });
      showToast(`🎯 Converted to Task: "${item.title}"`);
    } else {
      addConnectedGoal({
        title: item.title,
        description: item.description || item.researchNotes || '',
        priority: 'medium',
        status: 'active',
        tags: item.tagIds || [],
        skillIds: [],
        taskIds: [],
        habitIds: [],
        milestones: (item.checklist || []).map(c => ({
          id: c.id,
          title: c.title,
          isCompleted: c.isCompleted,
          completedAt: c.isCompleted ? Date.now() : null
        })),
        targetDate: null
      });
      updateExplorationItem(id, { status: 'converted_to_goal' });
      showToast(`🌟 Converted to Goal: "${item.title}"`);
    }
  }, [state.explorationItems, addConnectedTask, addConnectedGoal, updateExplorationItem, showToast]);

  // Next-Phase: Advanced Reminders, Native Android Alarms & Permissions
  const [activeAlarmReminder, setActiveAlarmReminder] = useState<AdvancedReminder | null>(null);
  const [nativePermissions, setNativePermissions] = useState<NativePermissionStatus>(() => ({
    isNative: nativeReminderBridge.isNative(),
    sdkVersion: 0,
    exactAlarmAllowed: !nativeReminderBridge.isNative(),
    notificationsAllowed: typeof Notification !== 'undefined' && Notification.permission === 'granted',
    fullScreenIntentAllowed: !nativeReminderBridge.isNative(),
    ignoringBatteryOptimizations: !nativeReminderBridge.isNative(),
    overlayAllowed: !nativeReminderBridge.isNative()
  }));

  const refreshNativePermissions = useCallback(async () => {
    const status = await nativeReminderBridge.getPermissions();
    setNativePermissions(status);
  }, []);

  useEffect(() => {
    refreshNativePermissions();
    const handleVisibilityOrFocus = () => {
      if (typeof document === 'undefined' || document.visibilityState === 'visible') {
        refreshNativePermissions();
      }
    };
    window.addEventListener('focus', handleVisibilityOrFocus);
    document.addEventListener('visibilitychange', handleVisibilityOrFocus);
    return () => {
      window.removeEventListener('focus', handleVisibilityOrFocus);
      document.removeEventListener('visibilitychange', handleVisibilityOrFocus);
    };
  }, [refreshNativePermissions]);

  const addAdvancedReminder = useCallback((reminderData: Omit<AdvancedReminder, 'id' | 'createdAt' | 'updatedAt' | 'snoozeCount'>): AdvancedReminder => {
    const now = Date.now();
    const deliveryMode = reminderData.deliveryMode || (reminderData.alertLevel === 'high_priority' ? 'hard' : 'normal');
    const reminder: AdvancedReminder = {
      ...reminderData,
      id: 'adv_rem_' + now + '_' + Math.random().toString(36).substring(2, 6),
      deliveryMode,
      snoozeDurationMinutes: reminderData.snoozeDurationMinutes || 10,
      snoozeCount: 0,
      createdAt: now,
      updatedAt: now
    };
    setState(prev => ({
      ...prev,
      advancedReminders: [reminder, ...(prev.advancedReminders || [])]
    }));
    soundManager.playChime('success');
    const isHard = normalizeDeliveryMode(reminder.deliveryMode) === 'hard';
    showToast(`🔔 ${isHard ? '🚨 Hard Alarm' : 'Reminder'} scheduled: "${reminder.title}"`);
    return reminder;
  }, [showToast]);

  const updateAdvancedReminder = useCallback((id: string, updates: Partial<AdvancedReminder>) => {
    setState(prev => ({
      ...prev,
      advancedReminders: (prev.advancedReminders || []).map(r =>
        r.id === id ? { ...r, ...updates, updatedAt: Date.now() } : r
      )
    }));
    if (updates.isAcknowledged || updates.status === 'acknowledged') {
      nativeReminderBridge.cancelReminder(id).catch(() => {});
    }
    soundManager.playChime('click');
  }, []);

  const deleteAdvancedReminder = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      advancedReminders: (prev.advancedReminders || []).filter(r => r.id !== id)
    }));
    nativeReminderBridge.cancelReminder(id).catch(() => {});
    soundManager.playChime('click');
    showToast('Reminder deleted');
  }, [showToast]);

  const triggerAlarmModal = useCallback((reminder: AdvancedReminder) => {
    setActiveAlarmReminder(reminder);
    soundManager.playChime('levelUp');
  }, []);

  const dismissActiveAlarm = useCallback((awardReward: boolean = false) => {
    if (activeAlarmReminder) {
      const targetId = activeAlarmReminder.id;
      const isTimeBlockAlarm = activeAlarmReminder.linkedEntityType === 'timeblock' && !!activeAlarmReminder.linkedEntityId;

      updateAdvancedReminder(targetId, {
        status: 'acknowledged',
        isAcknowledged: true,
        acknowledgedAt: Date.now(),
        dismissedAt: awardReward ? undefined : Date.now()
      });

      nativeReminderBridge.cancelReminder(targetId).catch(() => {});
      if (isTimeBlockAlarm && activeAlarmReminder.linkedEntityId) {
        nativeReminderBridge.cancelReminder(`tb_${activeAlarmReminder.linkedEntityId}`).catch(() => {});
      }

      if (awardReward) {
        if (isTimeBlockAlarm && activeAlarmReminder.linkedEntityId) {
          const tbId = activeAlarmReminder.linkedEntityId;
          setState(prev => ({
            ...prev,
            timeBlocks: (prev.timeBlocks || []).map(b => b.id === tbId ? { ...b, completed: true, outcome: 'completed', completedAt: new Date().toISOString() } : b),
            connectedTimeBlocks: (prev.connectedTimeBlocks || []).map(b => b.id === tbId ? { ...b, outcome: 'completed', updatedAt: Date.now() } : b),
            connectedTasks: (prev.connectedTasks || []).map(t => (t.id === tbId || t.timeBlockId === tbId) ? { ...t, status: 'done', completedAt: Date.now(), updatedAt: Date.now() } : t)
          }));
        }
        awardXp(20, `Completed: ${activeAlarmReminder.title}`);
        awardCoins(2);
      }
    }
    setActiveAlarmReminder(null);
    soundManager.playChime('click');
    if (!awardReward) {
      showToast('Alarm dismissed');
    }
  }, [activeAlarmReminder, updateAdvancedReminder, awardXp, awardCoins, showToast]);

  const snoozeActiveAlarm = useCallback((minutes: number) => {
    const safeMinutes = Math.min(180, Math.max(1, Math.floor(minutes || 10)));
    if (activeAlarmReminder) {
      const snoozeUntil = Date.now() + safeMinutes * 60 * 1000;
      updateAdvancedReminder(activeAlarmReminder.id, {
        status: 'snoozed',
        snoozedUntil: snoozeUntil,
        snoozeCount: (activeAlarmReminder.snoozeCount || 0) + 1
      });
      nativeReminderBridge.snoozeReminder(
        activeAlarmReminder.id,
        activeAlarmReminder.title,
        safeMinutes,
        activeAlarmReminder.deliveryMode || 'normal',
        activeAlarmReminder.customAudioUrl || activeAlarmReminder.customAudioKey
      ).catch(() => {});
    }
    setActiveAlarmReminder(null);
    soundManager.playChime('click');
    showToast(`Snoozed for ${safeMinutes} min`);
  }, [activeAlarmReminder, updateAdvancedReminder, showToast]);

  // Bi-directional native alarm actions (HardAlarmActivity & Notification buttons)
  const handleNativeAlarmAction = useCallback((event: NativeAlarmActionEvent) => {
    if (!event || !event.alertId) return;
    const rawId = event.alertId;
    const baseMultiDayId = rawId.replace(/__\d+$/, '');
    const timeBlockId = rawId.startsWith('tb_') ? rawId.slice(3) : null;
    const curState = stateRef.current;

    const matchedRem = (curState.advancedReminders || []).find(r => r.id === rawId);
    const matchedMda = (curState.multiDayAlarms || []).find(a => a.id === rawId || a.id === baseMultiDayId);
    const matchedBlock = timeBlockId
      ? ((curState.timeBlocks || []).find(b => b.id === timeBlockId) ||
         (curState.connectedTimeBlocks || []).find(b => b.id === timeBlockId))
      : undefined;

    if (event.action === 'open') {
      if (matchedRem) {
        triggerAlarmModal(matchedRem);
      } else if (matchedMda) {
        triggerAlarmModal({
          id: rawId,
          linkedEntityId: matchedMda.id,
          linkedEntityType: 'custom',
          title: matchedMda.label,
          scheduledTime: Date.now(),
          alertLevel: normalizeDeliveryMode(matchedMda.deliveryMode) === 'hard' ? 'high_priority' : 'normal',
          deliveryMode: matchedMda.deliveryMode || 'hard',
          soundPreset: matchedMda.soundPreset || 'digital_siren',
          customAudioUrl: matchedMda.customAudioUrl,
          customIcon: matchedMda.customIcon,
          vibrationPattern: matchedMda.vibrationPattern || 'sos',
          snoozeCount: 0,
          snoozeDurationMinutes: matchedMda.snoozeDurationMinutes || 10,
          status: 'triggered'
        });
      } else {
        triggerAlarmModal({
          id: rawId,
          linkedEntityId: timeBlockId || rawId,
          linkedEntityType: timeBlockId ? 'timeblock' : 'custom',
          title: matchedBlock?.title || 'BloomQuest Scheduled Alarm',
          scheduledTime: Date.now(),
          alertLevel: 'high_priority',
          deliveryMode: 'hard',
          soundPreset: 'digital_siren',
          vibrationPattern: 'sos',
          snoozeCount: 0,
          snoozeDurationMinutes: 10,
          status: 'triggered'
        });
      }
      return;
    }

    if (event.action === 'complete') {
      const nowTs = Date.now();
      if (matchedRem) {
        updateAdvancedReminder(matchedRem.id, {
          status: 'acknowledged',
          isAcknowledged: true,
          acknowledgedAt: nowTs
        });
      } else if (timeBlockId) {
        setState(prev => ({
          ...prev,
          timeBlocks: (prev.timeBlocks || []).map(b => b.id === timeBlockId ? { ...b, completed: true, outcome: 'completed', completedAt: new Date().toISOString() } : b),
          connectedTimeBlocks: (prev.connectedTimeBlocks || []).map(b => b.id === timeBlockId ? { ...b, outcome: 'completed', updatedAt: nowTs } : b),
          connectedTasks: (prev.connectedTasks || []).map(t => (t.id === timeBlockId || t.timeBlockId === timeBlockId) ? { ...t, status: 'done', completedAt: nowTs, updatedAt: nowTs } : t)
        }));
      }
      firedAlertKeysRef.current.add(rawId);
      setActiveAlarmReminder(prev => (prev && (prev.id === rawId || prev.linkedEntityId === timeBlockId) ? null : prev));
      awardXp(20, matchedRem?.title || matchedBlock?.title || matchedMda?.label || 'Alarm completed');
      awardCoins(2);
      nativeReminderBridge.cancelReminder(rawId).catch(() => {});
      return;
    }

    if (event.action === 'dismiss') {
      const nowTs = Date.now();
      if (event.frictionReason) {
        logFriction({
          id: `fric_native_${nowTs}`,
          taskId: rawId,
          taskTitle: matchedRem?.title || matchedBlock?.title || matchedMda?.label || 'Native Alarm',
          reason: event.frictionReason as any,
          actionTaken: 'dismiss',
          timestamp: nowTs
        });
      }
      if (matchedRem) {
        updateAdvancedReminder(matchedRem.id, {
          status: 'acknowledged',
          isAcknowledged: true,
          acknowledgedAt: nowTs,
          dismissedAt: nowTs
        });
      }
      firedAlertKeysRef.current.add(rawId);
      setActiveAlarmReminder(prev => (prev && (prev.id === rawId || prev.linkedEntityId === timeBlockId) ? null : prev));
      nativeReminderBridge.cancelReminder(rawId).catch(() => {});
      showToast('Alarm dismissed');
      return;
    }

    if (event.action === 'snooze') {
      const safeMinutes = Math.min(180, Math.max(1, Number(event.snoozeMinutes) || 10));
      const nowTs = Date.now();
      const until = nowTs + safeMinutes * 60 * 1000;
      if (event.frictionReason) {
        logFriction({
          id: `fric_native_${nowTs}`,
          taskId: rawId,
          taskTitle: matchedRem?.title || matchedBlock?.title || matchedMda?.label || 'Native Alarm',
          reason: event.frictionReason as any,
          actionTaken: 'snooze',
          snoozeDurationMinutes: safeMinutes,
          timestamp: nowTs
        });
      }
      if (matchedRem) {
        updateAdvancedReminder(matchedRem.id, {
          status: 'snoozed',
          snoozedUntil: until,
          snoozeCount: (matchedRem.snoozeCount || 0) + 1
        });
      }
      setActiveAlarmReminder(prev => (prev && (prev.id === rawId || prev.linkedEntityId === timeBlockId) ? null : prev));
      showToast(`Snoozed for ${safeMinutes}m`);
    }
  }, [triggerAlarmModal, updateAdvancedReminder, awardXp, awardCoins, showToast, logFriction]);

  const handleNativeAlarmActionRef = useRef(handleNativeAlarmAction);
  handleNativeAlarmActionRef.current = handleNativeAlarmAction;

  useEffect(() => {
    const flushPending = () => {
      const pending = nativeReminderBridge.consumePendingNativeActions();
      for (const act of pending) {
        handleNativeAlarmActionRef.current(act);
      }
    };
    flushPending();
    const unsub = nativeReminderBridge.subscribeToNativeActions((ev) => {
      handleNativeAlarmActionRef.current(ev);
    });
    const onResume = () => {
      if (typeof document === 'undefined' || document.visibilityState === 'visible') {
        flushPending();
      }
    };
    window.addEventListener('focus', onResume);
    document.addEventListener('visibilitychange', onResume);
    return () => {
      unsub();
      window.removeEventListener('focus', onResume);
      document.removeEventListener('visibilitychange', onResume);
    };
  }, []);

  // Reconcile active React reminders, multi-day alarms, and scheduled time blocks with Android AlarmManager
  useEffect(() => {
    const allowHardAlarms = state.adaptiveReminderSettings?.allowHardAlarms !== false;
    const todayStr = DateUtils.todayStr();
    const payloads: NativeReminderPayload[] = [];

    // 1. Advanced one-shot & snoozed reminders
    if (Array.isArray(state.advancedReminders)) {
      for (const rem of state.advancedReminders) {
        if (rem.isAcknowledged || rem.status === 'acknowledged') continue;
        const triggerMs = rem.snoozedUntil && rem.snoozedUntil > rem.scheduledTime
          ? rem.snoozedUntil
          : rem.scheduledTime;
        const mode = allowHardAlarms
          ? normalizeDeliveryMode(rem.deliveryMode || (rem.alertLevel === 'high_priority' ? 'hard' : 'normal'))
          : 'normal';
        const d = new Date(triggerMs);
        const dateStr = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
        const timeStr = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
        payloads.push({
          id: rem.id,
          title: rem.title,
          date: dateStr,
          time: timeStr,
          triggerAtEpochMs: triggerMs,
          deliveryMode: mode,
          type: 'reminder',
          enabled: true,
          snoozeDurationMinutes: rem.snoozeDurationMinutes || 10,
          soundPreset: rem.soundPreset || 'default',
          customSoundUri: rem.customAudioUrl || rem.customAudioKey,
          vibrationPattern: rem.vibrationPattern || (mode === 'hard' ? 'sos' : 'pulse'),
          note: rem.reason
        });
      }
    }

    // 2. Recurring Multi-Day Alarms
    if (Array.isArray(state.multiDayAlarms)) {
      for (const alarm of state.multiDayAlarms) {
        if (!alarm.enabled) continue;
        const mode = allowHardAlarms ? normalizeDeliveryMode(alarm.deliveryMode) : 'normal';
        const times = Array.isArray(alarm.times) && alarm.times.length > 0 ? alarm.times : ['08:00'];
        times.forEach((tStr, idx) => {
          payloads.push({
            id: idx === 0 ? alarm.id : `${alarm.id}__${idx}`,
            title: alarm.label,
            time: tStr,
            days: alarm.daysOfWeek,
            intervalDays: alarm.intervalDays || 1,
            startDate: alarm.startDate,
            date: alarm.targetDate,
            deliveryMode: mode,
            type: 'multiday',
            enabled: true,
            snoozeDurationMinutes: alarm.snoozeDurationMinutes || 10,
            soundPreset: alarm.soundPreset || (mode === 'hard' ? 'digital_siren' : 'calm_bell'),
            customSoundUri: alarm.customAudioUrl,
            vibrationPattern: alarm.vibrationPattern || (mode === 'hard' ? 'sos' : 'pulse'),
            note: alarm.customMessage
          });
        });
      }
    }

    // 3. Upcoming Scheduled Time Blocks with alerts or Hard Alarm toggle enabled
    const seenBlockIds = new Set<string>();
    const combinedBlocks: Array<{
      id: string;
      title: string;
      date: string;
      time: string;
      completed: boolean;
      hardAlarmEnabled?: boolean;
      reminderEnabled?: boolean;
      notes?: string;
    }> = [];

    for (const tb of state.timeBlocks || []) {
      if (!tb?.id || seenBlockIds.has(tb.id)) continue;
      seenBlockIds.add(tb.id);
      if (tb.scheduledTime && tb.date) {
        combinedBlocks.push({
          id: tb.id,
          title: tb.title,
          date: tb.date,
          time: tb.scheduledTime,
          completed: Boolean(tb.completed || tb.outcome === 'completed'),
          hardAlarmEnabled: tb.hardAlarmEnabled,
          reminderEnabled: tb.reminderEnabled,
          notes: tb.notes
        });
      }
    }
    for (const cb of state.connectedTimeBlocks || []) {
      if (!cb?.id || seenBlockIds.has(cb.id)) continue;
      seenBlockIds.add(cb.id);
      if (cb.startTime && cb.date) {
        combinedBlocks.push({
          id: cb.id,
          title: cb.title,
          date: cb.date,
          time: cb.startTime,
          completed: cb.outcome === 'completed',
          hardAlarmEnabled: (cb.designation as string) === 'locked',
          reminderEnabled: true,
          notes: cb.notes
        });
      }
    }

    for (const blk of combinedBlocks) {
      if (blk.completed || blk.date < todayStr) continue;
      if (!blk.hardAlarmEnabled && blk.reminderEnabled === false) continue;
      const parts = blk.date.split('-').map(Number);
      const tParts = blk.time.split(':').map(Number);
      if (parts.length !== 3 || tParts.length < 2) continue;
      const triggerDate = new Date(parts[0], parts[1] - 1, parts[2], tParts[0] || 0, tParts[1] || 0, 0, 0);
      const triggerMs = triggerDate.getTime();
      if (!Number.isFinite(triggerMs) || triggerMs < Date.now() - 60000) continue;

      const mode = allowHardAlarms && blk.hardAlarmEnabled ? 'hard' : 'normal';
      payloads.push({
        id: `tb_${blk.id}`,
        title: `Time Block: ${blk.title}`,
        date: blk.date,
        time: blk.time,
        triggerAtEpochMs: triggerMs,
        deliveryMode: mode,
        type: 'timeblock',
        enabled: true,
        snoozeDurationMinutes: 5,
        soundPreset: mode === 'hard' ? 'digital_siren' : 'calm_bell',
        vibrationPattern: mode === 'hard' ? 'sos' : 'pulse',
        note: blk.notes
      });
    }

    // 4. Future Horizon Plans & Multi-Tiered Advance Reminders
    if (Array.isArray(state.futureHorizonPlans)) {
      for (const plan of state.futureHorizonPlans) {
        if (plan.status === 'completed' || plan.status === 'cancelled') continue;
        const targetTimeMs = parseLocalDateTime(plan.startDate, plan.startTime || '09:00').getTime();
        if (!Number.isFinite(targetTimeMs)) continue;

        for (const offset of plan.advanceReminders || []) {
          if (!offset.enabled) continue;
          const advMs = calculateAdvanceReminderTimestamp(targetTimeMs, offset.offsetValue, offset.offsetUnit);
          if (!Number.isFinite(advMs) || advMs < Date.now() - 60000) continue;
          const dt = new Date(advMs);
          const dateStr = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`;
          const timeStr = `${String(dt.getHours()).padStart(2, '0')}:${String(dt.getMinutes()).padStart(2, '0')}`;
          const mode = allowHardAlarms && offset.intensity === 'hard' ? 'hard' : 'normal';
          payloads.push({
            id: `${plan.id}_${offset.id}`,
            title: `Horizon (${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)}): ${plan.title}`,
            date: dateStr,
            time: timeStr,
            triggerAtEpochMs: advMs,
            deliveryMode: mode,
            type: 'horizon',
            enabled: true,
            snoozeDurationMinutes: 10,
            soundPreset: plan.customAudioUrl && !plan.customAudioUrl.startsWith('media://') && !plan.customAudioUrl.startsWith('data:')
              ? plan.customAudioUrl
              : mode === 'hard' ? 'urgent_beacon' : 'zen_bell',
            customSoundUri: plan.customAudioUrl,
            vibrationPattern: mode === 'hard' ? 'sos' : 'pulse',
            note: plan.description || plan.location
          });
        }

        if (targetTimeMs >= Date.now() - 60000) {
          payloads.push({
            id: plan.id,
            title: `Horizon Event: ${plan.title}`,
            date: plan.startDate,
            time: plan.startTime || '09:00',
            triggerAtEpochMs: targetTimeMs,
            deliveryMode: 'normal',
            type: 'horizon',
            enabled: true,
            snoozeDurationMinutes: 10,
            soundPreset: plan.customAudioUrl && !plan.customAudioUrl.startsWith('media://') && !plan.customAudioUrl.startsWith('data:')
              ? plan.customAudioUrl
              : 'zen_bell',
            customSoundUri: plan.customAudioUrl,
            vibrationPattern: 'pulse',
            note: plan.description || plan.location
          });
        }
      }
    }

    const signature = JSON.stringify(payloads);
    if (signature !== lastNativeSyncSignatureRef.current) {
      lastNativeSyncSignatureRef.current = signature;
      nativeReminderBridge.syncAllReminders(payloads).catch(() => {});
    }
  }, [
    state.advancedReminders,
    state.multiDayAlarms,
    state.timeBlocks,
    state.connectedTimeBlocks,
    state.futureHorizonPlans,
    state.adaptiveReminderSettings?.allowHardAlarms
  ]);

  // Real-Time Clock & Alarm Checker (Uses stateRef so the interval never resets on unrelated UI state updates)
  useEffect(() => {
    const checkAlarmsAndReminders = () => {
      const currentState = stateRef.current;
      const reliableNowDate = getReliableDate();
      const now = reliableNowDate.getTime();
      const todayStr = getReliableTodayStr();
      const currentM = getReliableCurrentMinutes();
      const settings = currentState.adaptiveReminderSettings || DEFAULT_ADAPTIVE_REMINDER_SETTINGS;
      const allowHardAlarms = settings.allowHardAlarms !== false;
      const baseQuiet = isWithinQuietHours(settings, reliableNowDate);
      let hardModalTriggered = false;

      // 1. Check Advanced Reminders (both Hard Alarms and Normal Reminders)
      if (Array.isArray(currentState.advancedReminders)) {
        for (const rem of currentState.advancedReminders) {
          if (rem.status === 'acknowledged' || rem.isAcknowledged) continue;
          const targetTriggerMs = rem.snoozedUntil && rem.snoozedUntil > rem.scheduledTime
            ? rem.snoozedUntil
            : rem.scheduledTime;
          if (targetTriggerMs > now) continue;
          // Ignore ancient reminders older than 24h unless snoozed recently
          if (now - targetTriggerMs > 24 * 60 * 60 * 1000) continue;

          const dedupeKey = `rem_${rem.id}_${rem.snoozeCount || 0}`;
          if (firedAlertKeysRef.current.has(dedupeKey)) continue;

          const isHard = allowHardAlarms && (
            rem.deliveryMode === 'hard' ||
            rem.deliveryMode === 'intrusive' ||
            rem.alertLevel === 'high_priority'
          );
          const multiQuiet = isWithinMultiScheduleQuietHours(
            currentState.quietHourSchedules || [],
            reliableNowDate,
            isHard ? 'high_priority' : rem.alertLevel,
            rem.linkedEntityType
          );

          if (!isHard && (baseQuiet || multiQuiet.isQuiet)) {
            firedAlertKeysRef.current.add(dedupeKey);
            continue;
          }
          if (isHard && multiQuiet.isQuiet) {
            firedAlertKeysRef.current.add(dedupeKey);
            continue;
          }

          if (isHard) {
            if (hardModalTriggered) continue;
            firedAlertKeysRef.current.add(dedupeKey);
            hardModalTriggered = true;
            triggerAlarmModal(rem);
            sendAdaptiveWebNotification(`🚨 ${rem.title}`, {
              body: rem.reason || 'High-priority hard alarm triggered.',
              tag: rem.id,
              requireInteraction: true
            });
          } else {
            firedAlertKeysRef.current.add(dedupeKey);
            if (settings.soundEnabled) {
              const remCustomAudio = rem.customAudioUrl || rem.customAudioKey;
              if (remCustomAudio && (remCustomAudio.startsWith('media://') || remCustomAudio.startsWith('data:audio'))) {
                soundManager.playCustomAudio(remCustomAudio, false).then((ok) => {
                  if (!ok) soundManager.playPresetPreview(rem.soundPreset || 'zen_bell');
                });
              } else if (rem.soundPreset && rem.soundPreset !== 'custom') {
                soundManager.playPresetPreview(rem.soundPreset);
              } else {
                soundManager.playChime('reminder');
              }
            }
            soundManager.vibrate([120, 80, 120]);
            showToast(`🔔 Reminder: ${rem.title}`);
            sendAdaptiveWebNotification(`🔔 ${rem.title}`, {
              body: rem.reason || 'Scheduled reminder due now.',
              tag: rem.id
            });
            setState(prev => ({
              ...prev,
              advancedReminders: (prev.advancedReminders || []).map(r =>
                r.id === rem.id && r.status === 'pending'
                  ? { ...r, status: 'triggered', updatedAt: Date.now() }
                  : r
              )
            }));
          }
        }
      }

      // 2. Check Recurring Multi-Day Alarms
      if (Array.isArray(currentState.multiDayAlarms)) {
        const dayOfWeek = reliableNowDate.getDay();
        for (const alarm of currentState.multiDayAlarms) {
          if (!alarm.enabled) continue;
          if (alarm.targetDate && todayStr > alarm.targetDate) continue;
          if (Array.isArray(alarm.daysOfWeek) && alarm.daysOfWeek.length > 0 && !alarm.daysOfWeek.includes(dayOfWeek)) {
            continue;
          }
          if (alarm.startDate) {
            const diffDays = DateUtils.daysBetween(alarm.startDate, todayStr);
            if (diffDays < 0) continue;
            const interval = Math.max(1, alarm.intervalDays || 1);
            if (diffDays % interval !== 0) continue;
          }

          const isHard = allowHardAlarms && normalizeDeliveryMode(alarm.deliveryMode) === 'hard';
          for (const tStr of alarm.times || []) {
            if (parseTimeMinutes(tStr) !== currentM) continue;
            const mdaKey = `mda_${alarm.id}_${todayStr}_${tStr}`;
            if (firedAlertKeysRef.current.has(mdaKey)) continue;

            const multiQuiet = isWithinMultiScheduleQuietHours(
              currentState.quietHourSchedules || [],
              reliableNowDate,
              isHard ? 'high_priority' : 'normal',
              alarm.category
            );
            if (!isHard && (baseQuiet || multiQuiet.isQuiet)) {
              firedAlertKeysRef.current.add(mdaKey);
              continue;
            }
            if (isHard && multiQuiet.isQuiet) {
              firedAlertKeysRef.current.add(mdaKey);
              continue;
            }

            if (isHard) {
              if (hardModalTriggered) continue;
              firedAlertKeysRef.current.add(mdaKey);
              hardModalTriggered = true;
              triggerAlarmModal({
                id: `${alarm.id}_${todayStr}_${tStr}`,
                linkedEntityId: alarm.id,
                linkedEntityType: 'custom',
                title: alarm.label,
                reason: alarm.customMessage,
                scheduledTime: Date.now(),
                alertLevel: 'high_priority',
                deliveryMode: 'hard',
                soundPreset: alarm.soundPreset || 'digital_siren',
                customAudioUrl: alarm.customAudioUrl,
                customIcon: alarm.customIcon,
                vibrationPattern: alarm.vibrationPattern || 'sos',
                snoozeCount: 0,
                snoozeDurationMinutes: alarm.snoozeDurationMinutes || 10,
                status: 'triggered'
              });
            } else {
              firedAlertKeysRef.current.add(mdaKey);
              if (settings.soundEnabled) {
                if (alarm.customAudioUrl && (alarm.customAudioUrl.startsWith('media://') || alarm.customAudioUrl.startsWith('data:audio'))) {
                  soundManager.playCustomAudio(alarm.customAudioUrl, false);
                } else {
                  soundManager.playChime('reminder');
                }
              }
              soundManager.vibrate([120, 80, 120]);
              showToast(`⏰ ${alarm.label} (${tStr})`);
              sendAdaptiveWebNotification(`⏰ ${alarm.label}`, {
                body: alarm.customMessage || `Scheduled alarm at ${tStr}`,
                tag: alarm.id
              });
            }
          }
        }
      }

      // 3. Check Time Blocking Tasks for exact scheduled start times
      try {
        const tbState = loadTimeBlockingState(currentState);
        const todayTasks = (tbState.tasks || []).filter(
          t => t.date === todayStr && t.inTimeline && !t.completed && t.scheduledTime
        );

        for (const task of todayTasks) {
          const startM = parseTimeMinutes(task.scheduledTime);
          if (startM === currentM) {
            const blockAlertKey = `tb_${task.id}_${todayStr}_${currentM}`;
            if (!firedAlertKeysRef.current.has(blockAlertKey)) {
              if (allowHardAlarms && task.hardAlarmEnabled) {
                if (hardModalTriggered) continue;
                firedAlertKeysRef.current.add(blockAlertKey);
                hardModalTriggered = true;
                triggerAlarmModal({
                  id: `alarm_${task.id}_${Date.now()}`,
                  linkedEntityId: task.id,
                  linkedEntityType: 'timeblock',
                  title: `TIME BLOCK STARTING NOW: ${task.title}`,
                  scheduledTime: Date.now(),
                  alertLevel: 'high_priority',
                  deliveryMode: 'hard',
                  soundPreset: 'digital_siren',
                  vibrationPattern: 'sos',
                  snoozeCount: 0,
                  snoozeDurationMinutes: 5,
                  status: 'pending'
                });
              } else if (task.reminderEnabled !== false && !baseQuiet) {
                firedAlertKeysRef.current.add(blockAlertKey);
                if (settings.soundEnabled) soundManager.playChime('reminder');
                showToast(`🔔 Time Block Starting: ${task.title} (${task.scheduledTime})`);
                sendAdaptiveWebNotification(`🔔 ${task.title}`, {
                  body: `Focus block starting at ${task.scheduledTime}`,
                  tag: `tb_${task.id}`
                });
              }
            }
          }
        }
      } catch {
        // fail-safe
      }

      // 4. Evaluate Future Horizon Plans & Multi-Tiered Advance Reminders
      if (Array.isArray(currentState.futureHorizonPlans)) {
        for (const plan of currentState.futureHorizonPlans) {
          if (plan.status === 'completed' || plan.status === 'cancelled') continue;
          const targetMs = parseLocalDateTime(plan.startDate, plan.startTime || '09:00').getTime();
          if (!Number.isFinite(targetMs)) continue;

          for (const offset of plan.advanceReminders || []) {
            if (!offset.enabled) continue;
            const advMs = calculateAdvanceReminderTimestamp(targetMs, offset.offsetValue, offset.offsetUnit);
            if (advMs > now) continue;
            if (now - advMs > 24 * 60 * 60 * 1000) continue;

            const advKey = `horizon_${plan.id}_${offset.id}`;
            if (firedAlertKeysRef.current.has(advKey)) continue;

            const isHard = allowHardAlarms && offset.intensity === 'hard';
            if (!isHard && baseQuiet) {
              firedAlertKeysRef.current.add(advKey);
              continue;
            }

            if (isHard) {
              if (hardModalTriggered) continue;
              firedAlertKeysRef.current.add(advKey);
              hardModalTriggered = true;
              triggerAlarmModal({
                id: advKey,
                linkedEntityId: plan.id,
                linkedEntityType: 'custom',
                title: `${plan.title} (${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)})`,
                reason: plan.description || (plan.location ? `Location: ${plan.location}` : 'Upcoming planned horizon'),
                scheduledTime: advMs,
                alertLevel: 'high_priority',
                deliveryMode: 'hard',
                soundPreset: plan.customAudioUrl && !plan.customAudioUrl.startsWith('media://') && !plan.customAudioUrl.startsWith('data:')
                  ? plan.customAudioUrl
                  : 'urgent_beacon',
                customAudioUrl: plan.customAudioUrl,
                customIcon: plan.customLogoUrl,
                vibrationPattern: 'sos',
                snoozeCount: 0,
                snoozeDurationMinutes: 10,
                status: 'triggered'
              });
              sendAdaptiveWebNotification(`🚨 Horizon Alert: ${plan.title}`, {
                body: `${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} (${plan.startDate})`,
                tag: advKey,
                requireInteraction: true
              });
            } else {
              firedAlertKeysRef.current.add(advKey);
              if (settings.soundEnabled) {
                if (plan.customAudioUrl && (plan.customAudioUrl.startsWith('media://') || plan.customAudioUrl.startsWith('data:audio'))) {
                  soundManager.playCustomAudio(plan.customAudioUrl, false);
                } else {
                  soundManager.playChime('reminder');
                }
              }
              soundManager.vibrate([120, 80, 120]);
              showToast(`🗓️ Horizon Reminder (${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)}): ${plan.title}`);
              sendAdaptiveWebNotification(`🗓️ ${plan.title}`, {
                body: `${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} — Scheduled for ${plan.startDate}`,
                tag: advKey
              });
            }
          }

          // Main Horizon Start Alert
          if (targetMs <= now && now - targetMs <= 24 * 60 * 60 * 1000) {
            const startKey = `horizon_start_${plan.id}`;
            if (!firedAlertKeysRef.current.has(startKey) && !baseQuiet) {
              firedAlertKeysRef.current.add(startKey);
              if (settings.soundEnabled) {
                if (plan.customAudioUrl && (plan.customAudioUrl.startsWith('media://') || plan.customAudioUrl.startsWith('data:audio'))) {
                  soundManager.playCustomAudio(plan.customAudioUrl, false);
                } else {
                  soundManager.playChime('reminder');
                }
              }
              soundManager.vibrate([140, 80, 140]);
              showToast(`✈️ Horizon Starting Now: ${plan.title}`);
              sendAdaptiveWebNotification(`✈️ ${plan.title}`, {
                body: plan.description || 'Your planned horizon begins now!',
                tag: startKey
              });
            }
          }
        }
      }
    };

    const intervalId = setInterval(checkAlarmsAndReminders, 2000);
    return () => clearInterval(intervalId);
  }, [triggerAlarmModal, showToast]);

  const addQuietHourSchedule = useCallback((schedData: Omit<QuietHourSchedule, 'id'>): QuietHourSchedule => {
    const schedule: QuietHourSchedule = {
      ...schedData,
      id: 'qh_' + Date.now() + '_' + Math.random().toString(36).substring(2, 6)
    };
    setState(prev => ({
      ...prev,
      quietHourSchedules: [...(prev.quietHourSchedules || []), schedule]
    }));
    soundManager.playChime('click');
    showToast(`Quiet window "${schedule.name}" created`);
    return schedule;
  }, [showToast]);

  const updateQuietHourSchedule = useCallback((id: string, updates: Partial<QuietHourSchedule>) => {
    setState(prev => ({
      ...prev,
      quietHourSchedules: (prev.quietHourSchedules || []).map(s => s.id === id ? { ...s, ...updates } : s)
    }));
    soundManager.playChime('click');
  }, []);

  const deleteQuietHourSchedule = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      quietHourSchedules: (prev.quietHourSchedules || []).filter(s => s.id !== id)
    }));
    soundManager.playChime('click');
    showToast('Quiet window removed');
  }, [showToast]);

  const toggleQuietHourSchedule = useCallback((id: string) => {
    setState(prev => ({
      ...prev,
      quietHourSchedules: (prev.quietHourSchedules || []).map(s => s.id === id ? { ...s, enabled: !s.enabled } : s)
    }));
    soundManager.playChime('click');
  }, []);

  // Next-Phase: Workout Preparation Timer
  const updateWorkoutTimerConfig = useCallback((updates: Partial<WorkoutTimerConfig>) => {
    setState(prev => ({
      ...prev,
      workoutTimerConfig: {
        ...(prev.workoutTimerConfig || {
          preparationSeconds: 15,
          workSeconds: 45,
          restSeconds: 60,
          defaultPrepSeconds: 15,
          defaultRestSeconds: 60,
          chimeOnCountdown: true,
          vibrateOnTransition: true,
          soundTune: 'boxing_bell',
          voicePromptEnabled: false
        }),
        ...updates
      }
    }));
    soundManager.playChime('click');
    showToast('Workout timer settings updated');
  }, [showToast]);

  return (
    <AppContext.Provider
      value={{
        state,
        activeTab,
        setActiveTab,
        activeReminders,
        isReminderModalOpen,
        setIsReminderModalOpen,
        updateAdaptiveReminderSettings,
        snoozeReminder,
        dismissReminderForToday,
        clearReminderSnooze,
        addMultiDayAlarm,
        updateMultiDayAlarm,
        deleteMultiDayAlarm,
        toggleMultiDayAlarm,
        level,
        currentXp,
        neededXp,
        rankTitle,
        totalXp,
        awardXp,
        awardCoins,
        deductCoins,
        toggleHabit,
        incrementCountHabit,
        updateSliderHabit,
        togglePillar,
        claimWeeklyQuest,
        saveJournalEntry,
        addGoodDeed,
        logUrgeWave,
        recordAntiGoalSlip,
        advanceAntiGoalStreak,
        updateLifeSprintMilestone,
        updateCircadianConfig,
        updatePinConfig,
        unlockWithPin,
        isUnlocked,
        lockNow,
        toggleLowEnergy,
        mvdModeEnabled,
        setMvdModeEnabled,
        toggleMvdMode,
        mvdEssentialTaskIds,
        setMvdEssentialTaskIds,
        frictionLogs,
        systems,
        addLifeSystem,
        updateLifeSystem,
        pauseLifeSystem,
        resumeLifeSystem,
        archiveLifeSystem,
        deleteLifeSystem,
        futureHorizonPlans,
        addFutureHorizonPlan,
        updateFutureHorizonPlan,
        deleteFutureHorizonPlan,
        toggleHorizonChecklistItem,
        learnedItems,

        addLearnedItem,
        updateLearnedItem,
        deleteLearnedItem,
        reviewLearnedItem,
        triggerAlarmPreview,
        updateTimeBlocks,
        dispatch,
        logFriction,
        nativePermissions,
        refreshNativePermissions,
        toggleTheme,
        teachBackLearnItem,
        updateBookChapter,
        saveBookNote,
        saveVideoNote,
        addVideoResource,
        deleteVideoResource,
        toggleVideoFavorite,
        recordRecallAttempt,
        logVideoStudySession,
        createBackupSnapshot,
        restoreBackupSnapshot,
        exportStateJson,
        importStateJson,
        savePeriodReview,
        deletePeriodReview,
        restoreFromValidatedState,
        factoryResetData,
        addSkillNode,
        updateSkillNode,
        deleteSkillNode,
        createPillar,
        updatePillar,
        deletePillar,
        reorderPillars,
        moveSkillNode,
        archivePillar,
        toggleLowEnergyEssential,
        addRoadmapGoal,
        updateRoadmapGoal,
        deleteRoadmapGoal,
        addRoadmapStep,
        updateRoadmapStep,
        deleteRoadmapStep,
        toggleRoadmapStepComplete,
        addRoadmapTag,
        deleteRoadmapTag,
        addMeasurableTarget,
        updateMeasurableTarget,
        deleteMeasurableTarget,
        toggleTargetStatus,
        toggleTargetMilestone,
        logActivityRecord,
        deleteActivityRecord,
        addSharedTag,
        updateSharedTag,
        deleteSharedTag,
        saveWorkoutSession,
        deleteWorkoutSession,
        addCustomExercise,
        deleteCustomExercise,
        addWorkoutTemplate,
        deleteWorkoutTemplate,
        logReadingSession,
        deleteReadingSession,
        addCustomBook,
        updateBookResource,
        updateBookReadingStatus,
        updateVideoResource,
        logScreenTimeSession,
        deleteScreenTimeSession,
        addScreenTimeApp,
        updateScreenTimeApp,
        deleteScreenTimeApp,
        logImpactDeed,
        deleteImpactDeed,
        addRelationshipContact,
        updateRelationshipContact,
        deleteRelationshipContact,
        logRelationshipCheckIn,
        addConnectedTask,
        updateConnectedTask,
        deleteConnectedTask,
        toggleConnectedTaskStatus,
        addConnectedGoal,
        updateConnectedGoal,
        deleteConnectedGoal,
        toggleGoalMilestone,
        addConnectedTimeBlock,
        updateConnectedTimeBlock,
        deleteConnectedTimeBlock,
        completeTimeBlock,
        rescheduleTimeBlock,
        updateTransformationDomain,
        linkHabitToTransformationDomain,
        unlinkHabitFromTransformationDomain,
        linkSkillToTransformationDomain,
        unlinkSkillFromTransformationDomain,
        addTransformationCycle,
        updateTransformationCycle,
        completeTransformationCycle,
        scheduleDomainAction,
        isActionSheetOpen,
        setIsActionSheetOpen,
        isCopilotOpen,
        setIsCopilotOpen,
        isExportModalOpen,
        setIsExportModalOpen,
        isQuickAddOpen,
        setIsQuickAddOpen,
        quickAddInitialTab,
        quickAddPrefill,
        openQuickAdd,
        showToast,
        toastMessage,
        currentVariant,
        variantConfig,
        switchVariant,
        isVariantModalOpen,
        setIsVariantModalOpen,
        setState,
        updateThemePersonalization,
        setScreenLayoutOverride,
        clearScreenLayoutOverride,
        addUniversalTag,
        addExplorationItem,
        updateExplorationItem,
        deleteExplorationItem,
        convertExplorationToTaskOrGoal,
        addAdvancedReminder,
        updateAdvancedReminder,
        deleteAdvancedReminder,
        triggerAlarmModal,
        activeAlarmReminder,
        dismissActiveAlarm,
        snoozeActiveAlarm,
        addQuietHourSchedule,
        updateQuietHourSchedule,
        deleteQuietHourSchedule,
        toggleQuietHourSchedule,
        updateWorkoutTimerConfig
      }}
    >
      {children}
    </AppContext.Provider>
  );
};

export const useApp = () => {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used within an AppProvider');
  return ctx;
};
