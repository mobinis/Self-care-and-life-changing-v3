import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { createSeedState } from '../data/seedState';
import {
  applyHabitLoggedCascade,
  applyLifeSystemLoggedCascade,
  applyTimeBlockCompletedCascade,
  appendEcosystemRipple,
  evaluateAndSaveWorkoutSession,
} from '../engines/ecosystemCascadeEngine';
import {
  evaluateFeynmanCalibration,
} from '../engines/feynmanAndSm2Engine';
import {
  advanceWeeklyQuests,
  applyPacedReward,
  claimWeeklyQuest,
  createHabitContract,
  redeemRewardStoreItem,
  useRestDayShield,
} from '../engines/gamificationEngine';
import {
  addChildNode as mmAddChildNode,
  archiveNodeSubtree as mmArchiveNodeSubtree,
  createMindMapRelationship as mmCreateRel,
  createRootPillar as mmCreateRootPillar,
  deleteNodeSubtree as mmDeleteSubtree,
  moveNodeToParent as mmMoveNode,
  reorderSibling as mmReorderSibling,
} from '../engines/mindMapEngine';
import {
  addDays,
  applySm2Review,
  autoSlotBestWindow,
  calculateEndTime,
  resolveDurationForScope,
  todayStr,
} from '../engines/scienceAndSky';
import {
  parseSafeNumberInput,
  sanitizeImportedSnapshot,
} from '../engines/stateSanitizer';
import type {
  AntiGoalItem,
  AppState,
  BlockScopeVariant,
  BookResource,
  CalisthenicsExercise,
  FeynmanAttempt,
  JournalEntry,
  LayoutDensityId,
  LifeSystem,
  MeasurableTarget,
  NodeItem,
  OfflinePluginItem,
  QuietHoursConfig,
  RewardStoreItem,
  RoadmapGoal,
  ThemePresetId,
  TimeBlockEnergy,
  TimeBlockTask,
  TransformationCycle,
  UnplannedTimeLog,
  VideoCourseItem,
  WorkoutExerciseLog,
  WorkoutRoutineTemplate,
} from '../types';

const STORAGE_KEY = 'cairn_unified_state_v28';

interface MindMapSnapshot {
  nodes: NodeItem[];
  habitStacks: AppState['habitStacks'];
  label: string;
}

interface AppContextValue {
  state: AppState;
  toast: string | null;
  dismissToast: () => void;
  showToast: (msg: string) => void;
  mindMapUndoCount: number;
  canUndoEcosystem: boolean;
  undoEcosystemSnapshot: () => void;
  setThemePersonalization: (patch: Partial<AppState['themePersonalization']>) => void;
  updateCircadianConfig: (patch: Partial<AppState['circadianConfig']>) => void;
  toggleLowEnergyMode: () => void;
  toggleMvdMode: () => void;
  updateProfileSettings: (patch: {
    profileName?: string;
    coreStatement?: string;
    sprintTitle?: string;
    pinLockEnabled?: boolean;
    lockReviews?: boolean;
  }) => void;

  // Habits & Practices
  logHabit: (habitId: string) => void;
  addHabit: (name: string, pillar: string, anchorCue?: string, isEssentialMvd?: boolean) => void;

  // Mind Map Studio (Native-parity CRUD + Hierarchy + Cross-links + Undo)
  addMindMapNode: (name: string, parentId: string, nature: NodeItem['nature'], emoji?: string) => void;
  createMindMapRootPillar: (title: string, emoji: string, colorHex: string, whyLearn?: string) => { ok: boolean; error?: string };
  addMindMapChildNode: (
    parentId: string,
    title: string,
    nature: NodeItem['nature'],
    emoji: string,
    opts?: { whyLearn?: string; ifThenAnchor?: string; importance?: NodeItem['importance']; dailyGoal?: number }
  ) => { ok: boolean; error?: string };
  updateMindMapNodeDetails: (
    nodeId: string,
    patch: Partial<Pick<NodeItem, 'n' | 'e' | 'nature' | 'masteryStage' | 'masteryLevel' | 'importance' | 'routineTime' | 'anchorCue' | 'ifThenAnchor' | 'whyLearn' | 'lifeBenefits' | 'note' | 'color' | 'g'>>
  ) => void;
  moveMindMapNode: (nodeId: string, newParentId: string) => { ok: boolean; error?: string };
  reorderMindMapSibling: (nodeId: string, direction: 'up' | 'down') => void;
  createMindMapRelationship: (sourceId: string, targetId: string, label: string) => { ok: boolean; error?: string };
  removeMindMapRelationship: (linkId: string) => void;
  archiveMindMapSubtree: (nodeId: string, archived: boolean) => void;
  deleteMindMapSubtree: (nodeId: string) => void;
  undoLastMindMapChange: () => void;
  promoteNodeToHabit: (nodeId: string) => void;
  addHabitStack: (anchorLabel: string, newBehavior: string, cueTime?: string, domainId?: string) => void;
  deleteHabitStack: (id: string) => void;

  // Time Blocking & Focus Timer
  createTimeBlock: (input: {
    title: string;
    date: string;
    scheduledTime?: string;
    durationMinutes: number;
    category: string;
    energy: TimeBlockEnergy;
    inTimeline: boolean;
    woopObstacle?: string;
    woopPlan?: string;
    linkedEntityType?: TimeBlockTask['linkedEntityType'];
    linkedEntityId?: string;
    linkedSystemId?: string;
  }) => void;
  autoSlotBlock: (blockId: string, targetDate?: string) => void;
  updateBlock: (blockId: string, patch: Partial<TimeBlockTask>) => void;
  deleteBlock: (blockId: string) => void;
  switchBlockScope: (blockId: string, scope: BlockScopeVariant) => void;
  splitBlock: (blockId: string) => void;
  shiftBlockDate: (blockId: string, targetDate: string) => void;
  toggleBlockComplete: (blockId: string) => void;
  startFocusTimer: (blockId: string) => void;
  pauseResumeFocusTimer: () => void;
  toggleTimerRestMode: () => void;
  stepDownActiveTimer: () => void;
  extendActiveTimer: (extraMinutes: number) => void;
  finishActiveTimer: (outcome: 'completed' | 'partly_done' | 'interrupted', notes?: string) => void;
  cancelActiveTimer: () => void;
  logUnplannedTime: (log: Omit<UnplannedTimeLog, 'id'>) => void;
  performDailyShutdown: (dateStr: string, rolloverToTomorrow: boolean, noteText: string) => void;
  addFutureHorizonPlan: (title: string, startDate: string, startTime?: string, location?: string) => void;
  toggleFutureHorizonPlan: (id: string) => void;

  // Growth & Transformation Hubs
  updateDomainScorecard: (
    domainId: string,
    patch: {
      currentScore: number;
      targetScore: number;
      ifThenCue: string;
      woopObstacle: string;
      vision: string;
      desiredOutcome: string;
    }
  ) => void;
  startTransformationCycle: (domainIds: string[], durationDays: 7 | 30 | 60 | 90, focusCue: string) => void;
  generateCycleActionBundle: (cycleId: string) => void;
  completeTransformationCycle: (cycleId: string, notes: string) => void;
  addCompoundingMetric: (
    title: string,
    unit: string,
    targetValue: number,
    linkedHabitId?: string,
    linkedCategory?: string
  ) => void;
  linkCompoundingHabit: (metricId: string, habitId: string | undefined) => void;
  logCompoundingDelta: (metricId: string, delta: number) => void;
  addExploration: (title: string, description: string, domainKey: string, minutes: number) => void;
  answerExplorationQuestion: (expId: string, qId: string, answer: string) => void;
  launchExplorationMicroPilot: (expId: string) => void;
  commitExplorationToTarget: (expId: string) => void;
  addMeasurableTarget: (
    title: string,
    domainKey: string,
    unit: string,
    targetValue: number,
    direction?: 'increase' | 'decrease'
  ) => void;
  logTargetProgress: (targetId: string, delta: number) => void;
  toggleTargetMilestone: (targetId: string, milestoneId: string) => void;
  addRoadmapGoal: (title: string, domainId: string, horizon: RoadmapGoal['horizon'], why: string) => void;
  toggleRoadmapMilestone: (goalId: string, milestoneId: string) => void;

  // Library (Books & Video Courses)
  logBookPages: (bookId: string, pagesReadDelta: number) => void;
  addBookResource: (title: string, author: string, totalPages: number, domainKey: string, takeaway?: string) => void;
  toggleBookChapter: (bookId: string, chapterId: string) => void;
  addBookChapter: (bookId: string, title: string, summary: string) => void;
  toggleBookFavorite: (bookId: string) => void;
  addBookQuote: (bookId: string, quote: string) => void;
  updateVideoProgress: (videoId: string, watchedSeconds: number) => void;
  addVideoCourse: (title: string, instructor: string, platform: string, durationMinutes: number, domainKey: string) => void;

  // Body & Calisthenics Workout Hub
  logCalisthenicsSet: (exerciseId: string) => void;
  completeWorkoutSession: (input: {
    routineName: string;
    routineId?: string;
    durationMinutes: number;
    overallRpe: number;
    exercises: WorkoutExerciseLog[];
    notes?: string;
  }) => { prs: string[]; summary: string };
  addExerciseItem: (input: {
    name: string;
    pattern: CalisthenicsExercise['pattern'];
    equipment: string;
    defaultSets: number;
    defaultReps: number;
    defaultWeightKg?: number;
  }) => void;
  addWorkoutTemplate: (input: Omit<WorkoutRoutineTemplate, 'id'>) => void;

  // Digital Wellbeing & Relationships & Impact
  logScreenSession: (appCategory: string, minutes: number, intentional: boolean) => void;
  logRelationshipTouchpoint: (contactId: string, channelUsed?: string, note?: string) => void;
  addRelationshipContact: (name: string, circle: 'family' | 'close_friend' | 'mentor' | 'community', cadenceDays: number, note?: string) => void;
  addGoodDeed: (title: string, recipient: string, notes?: string) => void;

  // Recall & Feynman Studio
  reviewLearnedItem: (itemId: string, quality: number) => void;
  addLearnedItem: (title: string, takeaway: string, prompt: string, answer: string, pillarId: string, category?: string) => void;
  recordFeynmanAttempt: (input: {
    topicId: string;
    modeId: string;
    explanationText: string;
    confidence1to5: number;
    difficulty: FeynmanAttempt['difficulty'];
    missingPieceNote: string;
  }) => ReturnType<typeof evaluateFeynmanCalibration>;

  // Life Systems & Virtues
  logLifeSystemAction: (systemId: string, level: BlockScopeVariant) => void;
  updateSystemStatus: (systemId: string, status: LifeSystem['status'], pausedReason?: string) => void;
  reviewLifeSystem: (systemId: string, effectiveness1to5: number, note: string) => void;
  toggleVirtue: (key: string, date?: string) => void;
  saveVirtueEveningReflection: (reflection: string, date?: string) => void;

  // Journal, Urge Surfing, Anti-Goals, Reminders & Quiet Hours
  saveJournalEntry: (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => void;
  updateJournalEntryFolder: (entryId: string, folder: 'active' | 'archived' | 'trash') => void;
  logUrgeWave: (trigger: string, pre: number, post: number, strategy: string, sensations?: string[]) => void;
  addAntiGoal: (input: Omit<AntiGoalItem, 'id' | 'cleanStreakDays' | 'lastCleanDate' | 'slipsToday'>) => void;
  logAntiGoalCleanDay: (id: string) => void;
  logAntiGoalSlip: (id: string) => void;
  toggleReminder: (id: string) => void;
  addReminder: (title: string, time: string, category: string, hardAlarm: boolean) => void;
  updateQuietHours: (patch: Partial<QuietHoursConfig>) => void;

  // Gamification, Reward Store, Quests, Contracts, Routines
  redeemReward: (rewardId: string) => boolean;
  addCustomReward: (title: string, description: string, costCoins: number, category: RewardStoreItem['category'], cooldownHours: number) => void;
  deleteCustomReward: (rewardId: string) => void;
  activateRestDayShield: () => boolean;
  claimQuest: (questId: string) => boolean;
  createContract: (habitId: string, stakedCoins: number, targetDays: number) => boolean;
  setDailyPaceCaps: (softCap: number, hardCap: number) => void;
  completeMorningRoutine: () => void;

  // Plugins & Backups
  togglePluginEnabled: (pluginId: string) => void;
  runOfflinePlugin: (pluginId: string) => void;
  addOfflinePlugin: (name: string, summary: string, slot: OfflinePluginItem['slot'], steps: string[]) => void;
  exportBackupJson: () => string;
  importBackupJson: (raw: string) => { ok: boolean; error?: string };
  resetDemoState: () => void;
}

const AppContext = createContext<AppContextValue | null>(null);

function loadPersistedState(): AppState {
  const seed = createSeedState();
  try {
    const raw = localStorage.getItem(STORAGE_KEY) || localStorage.getItem('cairn_unified_state_v27');
    if (!raw) return seed;
    const res = sanitizeImportedSnapshot(raw, seed);
    if (res.ok) {
      const s = res.state;
      return {
        ...seed,
        ...s,
        nodes: Array.isArray(s.nodes) ? s.nodes : seed.nodes,
        ev: Array.isArray(s.ev) ? s.ev : seed.ev,
        jr: Array.isArray(s.jr) ? s.jr : seed.jr,
        urges: Array.isArray(s.urges) ? s.urges : seed.urges,
        roadmapGoals: Array.isArray(s.roadmapGoals) ? s.roadmapGoals : seed.roadmapGoals,
        habitStacks: Array.isArray(s.habitStacks) ? s.habitStacks : seed.habitStacks,
        screenTimeSessions: Array.isArray(s.screenTimeSessions) ? s.screenTimeSessions : seed.screenTimeSessions,
        measurableTargets: Array.isArray(s.measurableTargets) ? s.measurableTargets : seed.measurableTargets,
        goodDeeds: Array.isArray(s.goodDeeds) ? s.goodDeeds : seed.goodDeeds,
        relationshipContacts: Array.isArray(s.relationshipContacts) ? s.relationshipContacts : seed.relationshipContacts,
        futureHorizonPlans: Array.isArray(s.futureHorizonPlans) ? s.futureHorizonPlans : seed.futureHorizonPlans,
        systems: Array.isArray(s.systems) ? s.systems : seed.systems,
        timeBlocks: Array.isArray(s.timeBlocks) ? s.timeBlocks : seed.timeBlocks,
        unplannedTimeLogs: Array.isArray(s.unplannedTimeLogs) ? s.unplannedTimeLogs : seed.unplannedTimeLogs,
        learnedItems: Array.isArray(s.learnedItems) ? s.learnedItems : seed.learnedItems,
        feynmanAttempts: Array.isArray(s.feynmanAttempts) ? s.feynmanAttempts : seed.feynmanAttempts,
        calisthenicsExercises: Array.isArray(s.calisthenicsExercises) ? s.calisthenicsExercises : seed.calisthenicsExercises,
        workoutTemplates: Array.isArray(s.workoutTemplates) ? s.workoutTemplates : seed.workoutTemplates,
        workoutSessions: Array.isArray(s.workoutSessions) ? s.workoutSessions : seed.workoutSessions,
        connectedDomains: Array.isArray(s.connectedDomains) ? s.connectedDomains : seed.connectedDomains,
        transformationCycles: Array.isArray(s.transformationCycles) ? s.transformationCycles : seed.transformationCycles,
        antiGoals: Array.isArray(s.antiGoals) ? s.antiGoals : seed.antiGoals,
        bookResources: Array.isArray(s.bookResources) ? s.bookResources : seed.bookResources,
        videoResources: Array.isArray(s.videoResources) ? s.videoResources : seed.videoResources,
        explorationItems: Array.isArray(s.explorationItems) ? s.explorationItems : seed.explorationItems,
        compoundingMetrics: Array.isArray(s.compoundingMetrics) ? s.compoundingMetrics : seed.compoundingMetrics,
        virtueRecords: Array.isArray(s.virtueRecords) ? s.virtueRecords : seed.virtueRecords,
        reminders: Array.isArray(s.reminders) ? s.reminders : seed.reminders,
        plugins: Array.isArray(s.plugins) ? s.plugins : seed.plugins,
        rewardCatalog: Array.isArray(s.rewardCatalog) ? s.rewardCatalog : seed.rewardCatalog,
        rewardHistory: Array.isArray(s.rewardHistory) ? s.rewardHistory : seed.rewardHistory,
        weeklyQuests: Array.isArray(s.weeklyQuests) ? s.weeklyQuests : seed.weeklyQuests,
        habitContracts: Array.isArray(s.habitContracts) ? s.habitContracts : seed.habitContracts,
        ecosystemFeed: Array.isArray(s.ecosystemFeed) ? s.ecosystemFeed : seed.ecosystemFeed,
      };
    }
    return seed;
  } catch {
    return seed;
  }
}

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<AppState>(loadPersistedState);
  const [toast, setToast] = useState<string | null>(null);
  const [mindMapUndoStack, setMindMapUndoStack] = useState<MindMapSnapshot[]>([]);
  const ecosystemUndoRef = useRef<AppState[]>([]);
  const [canUndoEcosystem, setCanUndoEcosystem] = useState(false);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  const dismissToast = useCallback(() => setToast(null), []);

  const pushEcoSnapshot = useCallback((snapshot: AppState) => {
    ecosystemUndoRef.current = [snapshot, ...ecosystemUndoRef.current].slice(0, 10);
    setCanUndoEcosystem(true);
  }, []);

  const undoEcosystemSnapshot = useCallback(() => {
    const [prevSnapshot, ...rest] = ecosystemUndoRef.current;
    if (!prevSnapshot) {
      showToast('Nothing recent to undo');
      return;
    }
    ecosystemUndoRef.current = rest;
    setCanUndoEcosystem(rest.length > 0);
    setState(prevSnapshot);
    showToast('Restored workspace before last cascade action');
  }, [showToast]);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3400);
    return () => clearTimeout(t);
  }, [toast]);

  // Persist to localStorage & apply theme + density attributes cleanly
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // ignore storage quota failures
    }
    const root = document.documentElement;
    root.dataset.theme = state.themePersonalization.presetId;
    root.dataset.density = state.themePersonalization.density;
    if (state.themePersonalization.isDarkMode) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [state]);

  // Live 1-second tick for persisted Active Focus Timer
  useEffect(() => {
    if (!state.activeTimer || state.activeTimer.phase === 'paused') return;
    const interval = setInterval(() => {
      setState((prev) => {
        if (!prev.activeTimer || prev.activeTimer.phase === 'paused') return prev;
        return {
          ...prev,
          activeTimer: {
            ...prev.activeTimer,
            remainingSeconds: Math.max(0, prev.activeTimer.remainingSeconds - 1),
            elapsedSeconds: prev.activeTimer.elapsedSeconds + 1,
          },
        };
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [state.activeTimer?.sessionId, state.activeTimer?.phase]);

  const setThemePersonalization = useCallback(
    (patch: Partial<{ presetId: ThemePresetId; density: LayoutDensityId; isDarkMode: boolean }>) => {
      setState((prev) => ({
        ...prev,
        themePersonalization: { ...prev.themePersonalization, ...patch },
      }));
    },
    []
  );

  const updateCircadianConfig = useCallback(
    (patch: Partial<AppState['circadianConfig']>) => {
      setState((prev) => ({
        ...prev,
        circadianConfig: { ...prev.circadianConfig, ...patch },
      }));
      showToast('Updated circadian sky windows');
    },
    [showToast]
  );

  const toggleLowEnergyMode = useCallback(() => {
    setState((prev) => {
      const next = !prev.lowEnergyMode;
      showToast(next ? 'Low-Energy mode enabled — keeping scope essential' : 'Standard capacity mode restored');
      return { ...prev, lowEnergyMode: next };
    });
  }, [showToast]);

  const toggleMvdMode = useCallback(() => {
    setState((prev) => {
      const next = !prev.mvdModeEnabled;
      showToast(next ? 'Minimum Viable Day active — showing essentials only' : 'Full daily scope restored');
      return { ...prev, mvdModeEnabled: next, lowEnergyMode: next };
    });
  }, [showToast]);

  const updateProfileSettings = useCallback(
    (patch: { profileName?: string; coreStatement?: string; sprintTitle?: string; pinLockEnabled?: boolean; lockReviews?: boolean }) => {
      setState((prev) => ({ ...prev, ...patch }));
      showToast('Saved workspace profile settings');
    },
    [showToast]
  );

  const logHabit = useCallback(
    (habitId: string) => {
      const today = todayStr();
      const now = Date.now();
      let summaryMsg = 'Logged practice check-in';
      setState((prev) => {
        pushEcoSnapshot(prev);
        const res = applyHabitLoggedCascade(prev, habitId, today, now);
        summaryMsg = res.summary;
        return res.nextState;
      });
      showToast(summaryMsg);
    },
    [pushEcoSnapshot, showToast]
  );

  const addHabit = useCallback(
    (name: string, pillar: string, anchorCue?: string, isEssentialMvd = false) => {
      const clean = name.trim();
      if (!clean) return;
      const id = `h_${Date.now()}`;
      setState((prev) => ({
        ...prev,
        nodes: [
          ...prev.nodes,
          {
            id,
            n: clean,
            e: '🌿',
            p: pillar,
            g: 1,
            nature: 'habit',
            masteryStage: 'novice',
            masteryLevel: 2,
            anchorCue: anchorCue?.trim() || undefined,
            isEssentialMvd,
            order: prev.nodes.filter((n) => n.p === pillar).length,
          },
        ],
      }));
      showToast(`Added practice '${clean}'`);
    },
    [showToast]
  );

  // === MIND MAP STUDIO ACTIONS ===
  const addMindMapNode = useCallback(
    (name: string, parentId: string, nature: NodeItem['nature'], emoji = '✨') => {
      const clean = name.trim();
      if (!clean) return;
      setState((prev) => {
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: `Add ${clean}` }, ...u].slice(0, 12));
        return {
          ...prev,
          nodes: [
            ...prev.nodes,
            {
              id: `node_${Date.now()}`,
              n: clean,
              e: emoji,
              p: parentId,
              g: 1,
              nature,
              masteryStage: 'novice',
              masteryLevel: 1,
              order: prev.nodes.filter((n) => n.p === parentId).length,
            },
          ],
        };
      });
      showToast(`Added '${clean}' to Mind Map`);
    },
    [showToast]
  );

  const createMindMapRootPillar = useCallback(
    (title: string, emoji: string, colorHex: string, whyLearn?: string): { ok: boolean; error?: string } => {
      let out: { ok: boolean; error?: string } = { ok: true };
      setState((prev) => {
        const res = mmCreateRootPillar(prev.nodes, title, emoji, colorHex);
        if (!res.validation.valid) {
          out = { ok: false, error: res.validation.error };
          return prev;
        }
        const nextNodes =
          res.created && whyLearn?.trim()
            ? res.nodes.map((n) => (n.id === res.created!.id ? { ...n, whyLearn: whyLearn.trim() } : n))
            : res.nodes;
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: `Create pillar ${title}` }, ...u].slice(0, 12));
        showToast(`Created root pillar '${title.trim()}'`);
        return { ...prev, nodes: nextNodes };
      });
      return out;
    },
    [showToast]
  );

  const addMindMapChildNode = useCallback(
    (
      parentId: string,
      title: string,
      nature: NodeItem['nature'],
      emoji: string,
      opts?: { whyLearn?: string; ifThenAnchor?: string; importance?: NodeItem['importance']; dailyGoal?: number }
    ): { ok: boolean; error?: string } => {
      let out: { ok: boolean; error?: string } = { ok: true };
      setState((prev) => {
        const res = mmAddChildNode(prev.nodes, {
          parentId,
          title,
          nature,
          emoji,
          whyLearn: opts?.whyLearn,
          ifThenAnchor: opts?.ifThenAnchor,
          importance: opts?.importance,
        });
        if (!res.validation.valid) {
          out = { ok: false, error: res.validation.error };
          return prev;
        }
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: `Add child ${title}` }, ...u].slice(0, 12));
        showToast(`Added '${title.trim()}'`);
        return { ...prev, nodes: res.nodes };
      });
      return out;
    },
    [showToast]
  );

  const updateMindMapNodeDetails = useCallback(
    (
      nodeId: string,
      patch: Partial<
        Pick<
          NodeItem,
          'n' | 'e' | 'nature' | 'masteryStage' | 'masteryLevel' | 'importance' | 'routineTime' | 'anchorCue' | 'ifThenAnchor' | 'whyLearn' | 'lifeBenefits' | 'note' | 'color' | 'g'
        >
      >
    ) => {
      setState((prev) => {
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Edit concept' }, ...u].slice(0, 12));
        return {
          ...prev,
          nodes: prev.nodes.map((n) => (n.id === nodeId ? { ...n, ...patch } : n)),
        };
      });
      showToast('Updated concept details');
    },
    [showToast]
  );

  const moveMindMapNode = useCallback(
    (nodeId: string, newParentId: string): { ok: boolean; error?: string } => {
      let out: { ok: boolean; error?: string } = { ok: true };
      setState((prev) => {
        const res = mmMoveNode(prev.nodes, nodeId, newParentId);
        if (!res.validation.valid) {
          out = { ok: false, error: res.validation.error };
          return prev;
        }
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Reparent branch' }, ...u].slice(0, 12));
        showToast('Reparented branch cleanly');
        return { ...prev, nodes: res.nodes };
      });
      return out;
    },
    [showToast]
  );

  const reorderMindMapSibling = useCallback((nodeId: string, direction: 'up' | 'down') => {
    setState((prev) => {
      setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Reorder sibling' }, ...u].slice(0, 12));
      return { ...prev, nodes: mmReorderSibling(prev.nodes, nodeId, direction) };
    });
  }, []);

  const createMindMapRelationship = useCallback(
    (sourceId: string, targetId: string, label: string): { ok: boolean; error?: string } => {
      let out: { ok: boolean; error?: string } = { ok: true };
      setState((prev) => {
        const res = mmCreateRel(prev.nodes, prev.habitStacks, sourceId, targetId, label);
        if (!res.validation.valid) {
          out = { ok: false, error: res.validation.error };
          return prev;
        }
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Add cross-link' }, ...u].slice(0, 12));
        showToast('Connected concepts with cross-link');
        return { ...prev, habitStacks: res.habitStacks };
      });
      return out;
    },
    [showToast]
  );

  const removeMindMapRelationship = useCallback(
    (linkId: string) => {
      setState((prev) => {
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Remove cross-link' }, ...u].slice(0, 12));
        return { ...prev, habitStacks: prev.habitStacks.filter((l) => l.id !== linkId) };
      });
      showToast('Removed cross-link');
    },
    [showToast]
  );

  const archiveMindMapSubtree = useCallback(
    (nodeId: string, archived: boolean) => {
      setState((prev) => {
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: archived ? 'Archive branch' : 'Restore branch' }, ...u].slice(0, 12));
        return { ...prev, nodes: mmArchiveNodeSubtree(prev.nodes, nodeId, archived).nodes };
      });
      showToast(archived ? 'Archived branch subtree' : 'Restored branch');
    },
    [showToast]
  );

  const deleteMindMapSubtree = useCallback(
    (nodeId: string) => {
      setState((prev) => {
        setMindMapUndoStack((u) => [{ nodes: prev.nodes, habitStacks: prev.habitStacks, label: 'Delete branch' }, ...u].slice(0, 12));
        const res = mmDeleteSubtree(prev.nodes, prev.habitStacks, nodeId);
        return { ...prev, nodes: res.nodes, habitStacks: res.habitStacks };
      });
      showToast('Removed concept branch (Undo available)');
    },
    [showToast]
  );

  const undoLastMindMapChange = useCallback(() => {
    setMindMapUndoStack((u) => {
      if (u.length === 0) return u;
      const [latest, ...rest] = u;
      setState((prev) => ({ ...prev, nodes: latest.nodes, habitStacks: latest.habitStacks }));
      showToast(`Undid: ${latest.label}`);
      return rest;
    });
  }, [showToast]);

  const promoteNodeToHabit = useCallback(
    (nodeId: string) => {
      setState((prev) => ({
        ...prev,
        nodes: prev.nodes.map((n) => (n.id === nodeId ? { ...n, nature: 'habit', isEssentialMvd: true } : n)),
      }));
      showToast('Promoted node to daily Practice on Today screen');
    },
    [showToast]
  );

  const addHabitStack = useCallback(
    (anchorLabel: string, newBehavior: string, cueTime?: string, domainId?: string) => {
      if (!anchorLabel.trim() || !newBehavior.trim()) return;
      setState((prev) => ({
        ...prev,
        habitStacks: [
          {
            id: `hs_${Date.now()}`,
            anchorLabel: anchorLabel.trim(),
            newBehavior: newBehavior.trim(),
            cueTime,
            domainId,
            createdAt: Date.now(),
          },
          ...prev.habitStacks,
        ],
      }));
      showToast('Saved habit stack link');
    },
    [showToast]
  );

  const deleteHabitStack = useCallback((id: string) => {
    setState((prev) => ({ ...prev, habitStacks: prev.habitStacks.filter((s) => s.id !== id) }));
  }, []);

  // === TIME BLOCKING ===
  const createTimeBlock = useCallback(
    (input: {
      title: string;
      date: string;
      scheduledTime?: string;
      durationMinutes: number;
      category: string;
      energy: TimeBlockEnergy;
      inTimeline: boolean;
      woopObstacle?: string;
      woopPlan?: string;
      linkedEntityType?: TimeBlockTask['linkedEntityType'];
      linkedEntityId?: string;
      linkedSystemId?: string;
    }) => {
      const cleanTitle = input.title.trim();
      if (!cleanTitle) return;
      setState((prev) => {
        let start = input.scheduledTime?.trim() ?? '';
        if (input.inTimeline && !start) {
          start = autoSlotBestWindow(
            prev.timeBlocks,
            input.date,
            input.durationMinutes,
            input.energy,
            prev.circadianConfig
          ).startTime;
        }
        const task: TimeBlockTask = {
          id: `tb_${Date.now()}`,
          title: cleanTitle,
          category: input.category,
          estimatedDurationMinutes: input.durationMinutes,
          actualDurationMinutes: input.durationMinutes,
          scheduledTime: input.inTimeline ? start : '',
          plannedEndTime: input.inTimeline ? calculateEndTime(start, input.durationMinutes) : undefined,
          date: input.date,
          completed: false,
          status: 'planned',
          inTimeline: input.inTimeline,
          energy: input.energy,
          scopeVariant: 'standard',
          minimumMinutes: Math.max(10, Math.round(input.durationMinutes * 0.5)),
          standardMinutes: input.durationMinutes,
          stretchMinutes: Math.round(input.durationMinutes * 1.4),
          checklist: [],
          woopObstacle: input.woopObstacle?.trim() || undefined,
          woopPlan: input.woopPlan?.trim() || undefined,
          linkedEntityType: input.linkedEntityType,
          linkedEntityId: input.linkedEntityId,
          linkedSystemId: input.linkedSystemId,
          updatedAt: Date.now(),
        };
        return { ...prev, timeBlocks: [...prev.timeBlocks, task] };
      });
      showToast(input.inTimeline ? `Scheduled '${cleanTitle}' on Sky Calendar` : `Added '${cleanTitle}' to Inbox Pool`);
    },
    [showToast]
  );

  const autoSlotBlock = useCallback(
    (blockId: string, targetDate = todayStr()) => {
      setState((prev) => {
        const blk = prev.timeBlocks.find((b) => b.id === blockId);
        if (!blk) return prev;
        const slot = autoSlotBestWindow(
          prev.timeBlocks,
          targetDate,
          blk.estimatedDurationMinutes,
          blk.energy,
          prev.circadianConfig
        );
        showToast(`Auto-slotted '${blk.title}' at ${slot.startTime} (${slot.bandLabel})`);
        return {
          ...prev,
          timeBlocks: prev.timeBlocks.map((b) =>
            b.id === blockId
              ? {
                  ...b,
                  date: targetDate,
                  inTimeline: true,
                  scheduledTime: slot.startTime,
                  plannedEndTime: calculateEndTime(slot.startTime, b.estimatedDurationMinutes),
                  updatedAt: Date.now(),
                }
              : b
          ),
        };
      });
    },
    [showToast]
  );

  const updateBlock = useCallback((blockId: string, patch: Partial<TimeBlockTask>) => {
    setState((prev) => ({
      ...prev,
      timeBlocks: prev.timeBlocks.map((b) => {
        if (b.id !== blockId) return b;
        const merged = { ...b, ...patch, updatedAt: Date.now() };
        if (merged.inTimeline && merged.scheduledTime) {
          merged.plannedEndTime = calculateEndTime(merged.scheduledTime, merged.estimatedDurationMinutes);
        }
        return merged;
      }),
    }));
  }, []);

  const deleteBlock = useCallback(
    (blockId: string) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.filter((b) => b.id !== blockId),
        activeTimer: prev.activeTimer?.blockId === blockId ? null : prev.activeTimer,
      }));
      showToast('Removed block');
    },
    [showToast]
  );

  const switchBlockScope = useCallback(
    (blockId: string, scope: BlockScopeVariant) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.map((b) => {
          if (b.id !== blockId) return b;
          const nextDur = resolveDurationForScope(b, scope);
          return {
            ...b,
            scopeVariant: scope,
            estimatedDurationMinutes: nextDur,
            plannedEndTime: b.inTimeline && b.scheduledTime ? calculateEndTime(b.scheduledTime, nextDur) : b.plannedEndTime,
          };
        }),
      }));
      showToast(`Switched block to ${scope} scope`);
    },
    [showToast]
  );

  const splitBlock = useCallback(
    (blockId: string) => {
      setState((prev) => {
        const blk = prev.timeBlocks.find((b) => b.id === blockId);
        if (!blk || blk.estimatedDurationMinutes < 30) return prev;
        const firstHalf = Math.floor(blk.estimatedDurationMinutes / 2);
        const secondHalf = blk.estimatedDurationMinutes - firstHalf;
        const secondStart = blk.scheduledTime ? calculateEndTime(blk.scheduledTime, firstHalf) : '';
        const updatedFirst: TimeBlockTask = {
          ...blk,
          title: `${blk.title} (Part 1)`,
          estimatedDurationMinutes: firstHalf,
          plannedEndTime: blk.scheduledTime ? calculateEndTime(blk.scheduledTime, firstHalf) : undefined,
        };
        const partTwo: TimeBlockTask = {
          ...blk,
          id: `${blk.id}_p2_${Date.now()}`,
          title: `${blk.title} (Part 2)`,
          estimatedDurationMinutes: secondHalf,
          scheduledTime: secondStart,
          plannedEndTime: secondStart ? calculateEndTime(secondStart, secondHalf) : undefined,
          completed: false,
          status: 'planned',
        };
        return {
          ...prev,
          timeBlocks: prev.timeBlocks.flatMap((b) => (b.id === blockId ? [updatedFirst, partTwo] : [b])),
        };
      });
      showToast('Split block into two manageable segments');
    },
    [showToast]
  );

  const shiftBlockDate = useCallback(
    (blockId: string, targetDate: string) => {
      setState((prev) => ({
        ...prev,
        timeBlocks: prev.timeBlocks.map((b) => (b.id === blockId ? { ...b, date: targetDate } : b)),
      }));
      showToast(`Moved block to ${targetDate}`);
    },
    [showToast]
  );

  const toggleBlockComplete = useCallback(
    (blockId: string) => {
      const today = todayStr();
      const now = Date.now();
      let summaryMsg = 'Updated block';
      setState((prev) => {
        const blk = prev.timeBlocks.find((b) => b.id === blockId);
        if (!blk) return prev;
        if (blk.completed) {
          summaryMsg = `Reopened '${blk.title}'`;
          return {
            ...prev,
            timeBlocks: prev.timeBlocks.map((b) =>
              b.id === blockId ? { ...b, completed: false, status: 'planned', outcome: undefined } : b
            ),
          };
        }
        pushEcoSnapshot(prev);
        const res = applyTimeBlockCompletedCascade(prev, blockId, { outcome: 'completed', today, nowMs: now });
        summaryMsg = res.summary;
        return res.nextState;
      });
      showToast(summaryMsg);
    },
    [pushEcoSnapshot, showToast]
  );

  const startFocusTimer = useCallback(
    (blockId: string) => {
      setState((prev) => {
        const blk = prev.timeBlocks.find((b) => b.id === blockId);
        if (!blk) return prev;
        return {
          ...prev,
          timeBlocks: prev.timeBlocks.map((b) =>
            b.id === blockId ? { ...b, status: 'inProgress', inTimeline: true } : b
          ),
          activeTimer: {
            sessionId: `tm_${Date.now()}`,
            blockId: blk.id,
            title: blk.title,
            category: blk.category,
            plannedMinutes: blk.estimatedDurationMinutes,
            remainingSeconds: blk.estimatedDurationMinutes * 60,
            elapsedSeconds: 0,
            phase: 'work',
            startedAtMs: Date.now(),
            woopObstacle: blk.woopObstacle,
            woopPlan: blk.woopPlan,
          },
        };
      });
      showToast('Live focus session active');
    },
    [showToast]
  );

  const pauseResumeFocusTimer = useCallback(() => {
    setState((prev) => {
      if (!prev.activeTimer) return prev;
      return {
        ...prev,
        activeTimer: {
          ...prev.activeTimer,
          phase: prev.activeTimer.phase === 'paused' ? 'work' : 'paused',
        },
      };
    });
  }, []);

  const toggleTimerRestMode = useCallback(() => {
    setState((prev) => {
      if (!prev.activeTimer) return prev;
      const enteringRest = prev.activeTimer.phase !== 'rest';
      return {
        ...prev,
        activeTimer: {
          ...prev.activeTimer,
          phase: enteringRest ? 'rest' : 'work',
        },
      };
    });
  }, []);

  const stepDownActiveTimer = useCallback(() => {
    setState((prev) => {
      if (!prev.activeTimer) return prev;
      const minMins = Math.max(10, Math.round(prev.activeTimer.plannedMinutes * 0.5));
      return {
        ...prev,
        activeTimer: {
          ...prev.activeTimer,
          plannedMinutes: minMins,
          remainingSeconds: Math.min(prev.activeTimer.remainingSeconds, minMins * 60),
        },
        timeBlocks: prev.timeBlocks.map((b) =>
          b.id === prev.activeTimer?.blockId
            ? { ...b, scopeVariant: 'minimum', estimatedDurationMinutes: minMins }
            : b
        ),
      };
    });
    showToast('Scaled active sprint calmly to Minimum Scope');
  }, [showToast]);

  const extendActiveTimer = useCallback((extraMinutes: number) => {
    setState((prev) => {
      if (!prev.activeTimer) return prev;
      return {
        ...prev,
        activeTimer: {
          ...prev.activeTimer,
          plannedMinutes: prev.activeTimer.plannedMinutes + extraMinutes,
          remainingSeconds: prev.activeTimer.remainingSeconds + extraMinutes * 60,
        },
      };
    });
  }, []);

  const finishActiveTimer = useCallback(
    (outcome: 'completed' | 'partly_done' | 'interrupted', notes?: string) => {
      const today = todayStr();
      const now = Date.now();
      let summaryMsg = 'Session logged';
      setState((prev) => {
        const timer = prev.activeTimer;
        if (!timer) return prev;
        pushEcoSnapshot(prev);
        const actualMins = Math.max(1, Math.round(timer.elapsedSeconds / 60) || timer.plannedMinutes);
        const res = applyTimeBlockCompletedCascade(prev, timer.blockId, {
          outcome,
          actualMinutes: actualMins,
          notes,
          today,
          nowMs: now,
        });
        summaryMsg = res.summary;
        const nextJournal =
          notes?.trim()
            ? [
                {
                  id: `jr_${now}`,
                  d: today,
                  m: 4,
                  type: 'daily_reflection' as const,
                  t: `[Focus Check-In · ${timer.title} (${actualMins}m, ${outcome})]: ${notes.trim()}`,
                  tags: [timer.category, 'focus'],
                  linkedEntityLabels: [timer.title],
                  folder: 'active' as const,
                  timestamp: now,
                },
                ...res.nextState.jr,
              ]
            : res.nextState.jr;
        return {
          ...res.nextState,
          activeTimer: null,
          jr: nextJournal,
        };
      });
      showToast(summaryMsg);
    },
    [pushEcoSnapshot, showToast]
  );

  const cancelActiveTimer = useCallback(() => {
    setState((prev) => ({
      ...prev,
      timeBlocks: prev.timeBlocks.map((b) =>
        b.id === prev.activeTimer?.blockId && b.status === 'inProgress' ? { ...b, status: 'planned' } : b
      ),
      activeTimer: null,
    }));
    showToast('Timer stopped — block returned to schedule');
  }, [showToast]);

  const logUnplannedTime = useCallback(
    (log: Omit<UnplannedTimeLog, 'id'>) => {
      setState((prev) => ({
        ...prev,
        unplannedTimeLogs: [{ ...log, id: `upl_${Date.now()}` }, ...prev.unplannedTimeLogs],
        ev: [...prev.ev, { t: Date.now(), d: log.date, n: `upl_${log.title}`, c: 1, x: 5 }],
      }));
      showToast('Logged retroactive time record (+5 XP)');
    },
    [showToast]
  );

  const performDailyShutdown = useCallback(
    (dateStr: string, rolloverToTomorrow: boolean, noteText: string) => {
      const tomorrow = addDays(dateStr, 1);
      const now = Date.now();
      setState((prev) => {
        const rolled = prev.timeBlocks.map((b) => {
          if (b.date === dateStr && b.inTimeline && !b.completed && b.status !== 'skipped') {
            return rolloverToTomorrow ? { ...b, date: tomorrow } : { ...b, inTimeline: false, scheduledTime: '' };
          }
          return b;
        });
        const nextJr = noteText.trim()
          ? [
              {
                id: `jr_${now}`,
                d: dateStr,
                m: 4,
                type: 'stoic_evening' as const,
                t: noteText.trim(),
                tags: ['shutdown', 'review'],
                linkedEntityLabels: ['Daily Shutdown'],
                folder: 'active' as const,
                timestamp: now,
              },
              ...prev.jr,
            ]
          : prev.jr;
        return {
          ...prev,
          timeBlocks: rolled,
          dayNotes: { ...prev.dayNotes, [dateStr]: noteText.trim() || prev.dayNotes[dateStr] || '' },
          jr: nextJr,
          ev: [...prev.ev, { t: now, d: dateStr, n: 'shutdown_ritual', c: 1, x: 15 }],
        };
      });
      showToast('Daily shutdown complete — carryover & reflection saved (+15 XP)');
    },
    [showToast]
  );

  const addFutureHorizonPlan = useCallback(
    (title: string, startDate: string, startTime?: string, location?: string) => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        futureHorizonPlans: [
          ...prev.futureHorizonPlans,
          {
            id: `fhp_${Date.now()}`,
            title: title.trim(),
            startDate,
            startTime: startTime?.trim() || undefined,
            location: location?.trim() || undefined,
            done: false,
          },
        ],
      }));
      showToast('Added future horizon plan');
    },
    [showToast]
  );

  const toggleFutureHorizonPlan = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      futureHorizonPlans: prev.futureHorizonPlans.map((p) => (p.id === id ? { ...p, done: !p.done } : p)),
    }));
  }, []);

  // === GROWTH HUBS ===
  const updateDomainScorecard = useCallback(
    (
      domainId: string,
      patch: {
        currentScore: number;
        targetScore: number;
        ifThenCue: string;
        woopObstacle: string;
        vision: string;
        desiredOutcome: string;
      }
    ) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        connectedDomains: prev.connectedDomains.map((d) =>
          d.id === domainId
            ? {
                ...d,
                vision: patch.vision,
                desiredOutcome: patch.desiredOutcome,
                baseline: {
                  ...d.baseline,
                  status: 'measured',
                  currentScore: patch.currentScore,
                  targetScore: patch.targetScore,
                  ifThenCue: patch.ifThenCue,
                  woopObstacle: patch.woopObstacle,
                  lastAssessedDate: today,
                },
                updatedAt: Date.now(),
              }
            : d
        ),
      }));
      showToast('Updated Transformation domain scorecard & WOOP cue');
    },
    [showToast]
  );

  const startTransformationCycle = useCallback(
    (domainIds: string[], durationDays: 7 | 30 | 60 | 90, focusCue: string) => {
      if (domainIds.length === 0) return;
      const start = todayStr();
      const end = addDays(start, durationDays);
      const cyc: TransformationCycle = {
        id: `cyc_${Date.now()}`,
        title: `${durationDays}-Day Focus Cycle`,
        domainIds,
        durationDays,
        startDate: start,
        endDate: end,
        status: 'active',
        weeklyFocusCue: focusCue.trim() || 'Protect your priority circadian focus window.',
        createdAt: Date.now(),
      };
      setState((prev) => ({
        ...prev,
        transformationCycles: [cyc, ...prev.transformationCycles],
      }));
      showToast(`Started ${durationDays}-day Transformation Cycle`);
    },
    [showToast]
  );

  const generateCycleActionBundle = useCallback(
    (cycleId: string) => {
      const today = todayStr();
      setState((prev) => {
        const cyc = prev.transformationCycles.find((c) => c.id === cycleId);
        if (!cyc) return prev;
        const primaryDomain = prev.connectedDomains.find((d) => d.id === cyc.domainIds[0]) ?? prev.connectedDomains[0];
        if (!primaryDomain) return prev;

        const targetId = `tgt_cyc_${Date.now()}`;
        const newTarget: MeasurableTarget = {
          id: targetId,
          title: `${primaryDomain.name}: ${cyc.durationDays}d Cycle Actions`,
          domainKey: primaryDomain.key,
          unit: 'sessions',
          currentValue: 0,
          targetValue: Math.max(4, Math.round(cyc.durationDays / 3)),
          status: 'active',
          milestones: [
            { id: `ms_1_${Date.now()}`, title: 'First 3 sessions scheduled & done', completed: false },
            { id: `ms_2_${Date.now()}`, title: 'Mid-cycle score re-check (+1 pt)', completed: false },
          ],
        };

        const energy: TimeBlockEnergy = primaryDomain.category === 'competence' ? 'deep' : 'calm';
        const slot = autoSlotBestWindow(prev.timeBlocks, today, 45, energy, prev.circadianConfig);
        const blockId = `tb_cyc_${Date.now()}`;
        const newBlock: TimeBlockTask = {
          id: blockId,
          title: `${primaryDomain.name} Cycle Sprint`,
          category: primaryDomain.category === 'competence' ? 'deep-work' : 'health',
          estimatedDurationMinutes: 45,
          actualDurationMinutes: 45,
          scheduledTime: slot.startTime,
          plannedEndTime: calculateEndTime(slot.startTime, 45),
          date: today,
          completed: false,
          status: 'planned',
          inTimeline: true,
          energy,
          scopeVariant: 'standard',
          minimumMinutes: 20,
          standardMinutes: 45,
          stretchMinutes: 60,
          checklist: [],
          woopObstacle: primaryDomain.baseline.woopObstacle,
          woopPlan: primaryDomain.baseline.ifThenCue,
          linkedEntityType: 'target',
          linkedEntityId: targetId,
        };

        showToast(`Spawned linked Target + ${slot.startTime} Sky Calendar block for ${primaryDomain.name}`);
        return {
          ...prev,
          measurableTargets: [newTarget, ...prev.measurableTargets],
          timeBlocks: [...prev.timeBlocks, newBlock],
          connectedDomains: prev.connectedDomains.map((d) =>
            d.id === primaryDomain.id
              ? { ...d, linkedTargetIds: [...d.linkedTargetIds, targetId], linkedBlockIds: [...d.linkedBlockIds, blockId] }
              : d
          ),
        };
      });
    },
    [showToast]
  );

  const completeTransformationCycle = useCallback(
    (cycleId: string, notes: string) => {
      const today = todayStr();
      const now = Date.now();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'transformation_cycle',
          rawXp: 40,
          rawCoins: 15,
          entityId: cycleId,
          today,
          nowMs: now,
          isMilestoneExempt: true,
        });
        return {
          ...rewarded.nextState,
          transformationCycles: rewarded.nextState.transformationCycles.map((c) =>
            c.id === cycleId ? { ...c, status: 'completed', reflectionNotes: notes.trim() } : c
          ),
          jr: [
            {
              id: `jr_cyc_${now}`,
              d: today,
              m: 5,
              type: 'daily_reflection',
              t: `Cycle Retrospective: ${notes.trim() || 'Completed focus cycle with steady execution.'}`,
              tags: ['transformation', 'retrospective'],
              linkedEntityLabels: ['Transformation Cycle'],
              folder: 'active',
              timestamp: now,
            },
            ...rewarded.nextState.jr,
          ],
        };
      });
      showToast('Cycle completed & saved to Journal (+40 XP · +15 coins)');
    },
    [showToast]
  );

  const addCompoundingMetric = useCallback(
    (
      title: string,
      unit: string,
      targetValue: number,
      linkedHabitId?: string,
      linkedCategory?: string
    ) => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        compoundingMetrics: [
          ...prev.compoundingMetrics,
          {
            id: `cmp_${Date.now()}`,
            title: title.trim(),
            unit: unit.trim() || 'reps',
            baselineValue: 0,
            targetValue: Math.max(1, targetValue),
            currentValue: 0,
            linkedHabitId,
            linkedCategory,
            autoCreditEnabled: Boolean(linkedHabitId || linkedCategory),
            cumulativeHistory: [],
          },
        ],
      }));
      showToast(`Created compounding curve '${title.trim()}'`);
    },
    [showToast]
  );

  const linkCompoundingHabit = useCallback(
    (metricId: string, habitId: string | undefined) => {
      setState((prev) => ({
        ...prev,
        compoundingMetrics: prev.compoundingMetrics.map((m) =>
          m.id === metricId ? { ...m, linkedHabitId: habitId || undefined } : m
        ),
      }));
      showToast(habitId ? 'Linked compounding metric to habit auto-credit' : 'Unlinked habit');
    },
    [showToast]
  );

  const logCompoundingDelta = useCallback(
    (metricId: string, delta: number) => {
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'compounding_delta',
          rawXp: 10,
          rawCoins: 1,
          entityId: metricId,
          today,
        });
        return {
          ...rewarded.nextState,
          compoundingMetrics: rewarded.nextState.compoundingMetrics.map((m) => {
            if (m.id !== metricId) return m;
            const next = Math.max(0, Math.round((m.currentValue + delta) * 10) / 10);
            return {
              ...m,
              currentValue: next,
              cumulativeHistory: [...m.cumulativeHistory, { date: today, delta, value: next }],
            };
          }),
        };
      });
      showToast('Logged compounding increment (+10 XP)');
    },
    [showToast]
  );

  const addExploration = useCallback(
    (title: string, description: string, domainKey: string, minutes: number) => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        explorationItems: [
          {
            id: `exp_${Date.now()}`,
            title: title.trim(),
            description: description.trim(),
            domainKey,
            status: 'idea',
            priority: 'medium',
            estimatedMinutes: minutes,
            researchQuestions: [],
          },
          ...prev.explorationItems,
        ],
      }));
      showToast(`Added exploration '${title.trim()}'`);
    },
    [showToast]
  );

  const answerExplorationQuestion = useCallback((expId: string, qId: string, answer: string) => {
    setState((prev) => ({
      ...prev,
      explorationItems: prev.explorationItems.map((e) =>
        e.id === expId
          ? {
              ...e,
              status: e.status === 'idea' ? 'researching' : e.status,
              researchQuestions: e.researchQuestions.map((q) =>
                q.id === qId ? { ...q, answer, resolved: answer.trim().length > 0 } : q
              ),
            }
          : e
      ),
    }));
  }, []);

  const launchExplorationMicroPilot = useCallback(
    (expId: string) => {
      const today = todayStr();
      setState((prev) => {
        const exp = prev.explorationItems.find((e) => e.id === expId);
        if (!exp) return prev;
        const dur = Math.max(15, Math.min(45, exp.estimatedMinutes || 25));
        const slot = autoSlotBestWindow(prev.timeBlocks, today, dur, 'steady', prev.circadianConfig);
        const blockId = `tb_exp_${Date.now()}`;
        const pilotBlock: TimeBlockTask = {
          id: blockId,
          title: `7d Micro-Pilot: ${exp.title}`,
          category: 'learning',
          estimatedDurationMinutes: dur,
          actualDurationMinutes: dur,
          scheduledTime: slot.startTime,
          plannedEndTime: calculateEndTime(slot.startTime, dur),
          date: today,
          completed: false,
          status: 'planned',
          inTimeline: true,
          energy: 'steady',
          scopeVariant: 'minimum',
          minimumMinutes: 15,
          standardMinutes: dur,
          stretchMinutes: dur + 15,
          checklist: [{ id: 'pilot_1', text: 'Run low-friction first trial', done: false }],
          linkedEntityType: 'exploration',
          linkedEntityId: exp.id,
        };
        showToast(`Scheduled 7-day Micro-Pilot on Sky Calendar at ${slot.startTime}`);
        return {
          ...prev,
          explorationItems: prev.explorationItems.map((e) =>
            e.id === expId ? { ...e, status: 'testing', microPilotStartDate: today, linkedBlockId: blockId } : e
          ),
          timeBlocks: [...prev.timeBlocks, pilotBlock],
        };
      });
    },
    [showToast]
  );

  const commitExplorationToTarget = useCallback(
    (expId: string) => {
      setState((prev) => {
        const exp = prev.explorationItems.find((e) => e.id === expId);
        if (!exp) return prev;
        const tgtId = `tgt_exp_${Date.now()}`;
        const nextTarget: MeasurableTarget = {
          id: tgtId,
          title: exp.title,
          domainKey: exp.domainKey,
          unit: 'sessions',
          currentValue: 0,
          targetValue: 10,
          direction: 'increase',
          status: 'active',
          milestones: [{ id: `ms_${Date.now()}`, title: 'Complete first 3 committed sessions', completed: false }],
        };
        return {
          ...prev,
          explorationItems: prev.explorationItems.map((e) =>
            e.id === expId ? { ...e, status: 'committed', linkedGoalId: tgtId } : e
          ),
          measurableTargets: [nextTarget, ...prev.measurableTargets],
        };
      });
      showToast('Promoted Exploration into active Progression Target');
    },
    [showToast]
  );

  const addMeasurableTarget = useCallback(
    (title: string, domainKey: string, unit: string, targetValue: number, direction: 'increase' | 'decrease' = 'increase') => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        measurableTargets: [
          {
            id: `tgt_${Date.now()}`,
            title: title.trim(),
            domainKey,
            unit: unit.trim() || 'units',
            currentValue: 0,
            targetValue: Math.max(1, targetValue),
            direction,
            status: 'active',
            milestones: [],
          },
          ...prev.measurableTargets,
        ],
      }));
      showToast('Added progression target');
    },
    [showToast]
  );

  const logTargetProgress = useCallback(
    (targetId: string, delta: number) => {
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'target_progress',
          rawXp: 15,
          rawCoins: 2,
          entityId: targetId,
          today,
        });
        return {
          ...rewarded.nextState,
          measurableTargets: rewarded.nextState.measurableTargets.map((t) => {
            if (t.id !== targetId) return t;
            const next = Math.max(0, t.currentValue + delta);
            const reached = t.direction === 'decrease' ? next <= t.targetValue : next >= t.targetValue;
            return { ...t, currentValue: next, status: reached ? 'completed' : 'active' };
          }),
        };
      });
      showToast('Target progress updated (+15 XP)');
    },
    [showToast]
  );

  const toggleTargetMilestone = useCallback((targetId: string, milestoneId: string) => {
    setState((prev) => ({
      ...prev,
      measurableTargets: prev.measurableTargets.map((t) =>
        t.id === targetId
          ? {
              ...t,
              milestones: t.milestones.map((m) => (m.id === milestoneId ? { ...m, completed: !m.completed } : m)),
            }
          : t
      ),
    }));
  }, []);

  const addRoadmapGoal = useCallback(
    (title: string, domainId: string, horizon: RoadmapGoal['horizon'], why: string) => {
      if (!title.trim()) return;
      const goal: RoadmapGoal = {
        id: `rm_${Date.now()}`,
        title: title.trim(),
        domainId,
        horizon,
        why: why.trim() || 'Build steady long-term momentum.',
        status: 'active',
        milestones: [
          { id: `rm_m1_${Date.now()}`, title: 'Complete first 7-day starter block', done: false },
          { id: `rm_m2_${Date.now()}`, title: 'Review midpoint friction', done: false },
        ],
        notes: [],
      };
      setState((prev) => ({ ...prev, roadmapGoals: [goal, ...prev.roadmapGoals] }));
      showToast(`Added Roadmap goal '${goal.title}'`);
    },
    [showToast]
  );

  const toggleRoadmapMilestone = useCallback(
    (goalId: string, milestoneId: string) => {
      setState((prev) => ({
        ...prev,
        roadmapGoals: prev.roadmapGoals.map((g) => {
          if (g.id !== goalId) return g;
          const nextMs = g.milestones.map((m) => (m.id === milestoneId ? { ...m, done: !m.done } : m));
          const allDone = nextMs.length > 0 && nextMs.every((m) => m.done);
          return { ...g, milestones: nextMs, status: allDone ? 'completed' : 'active' };
        }),
      }));
      showToast('Updated roadmap milestone');
    },
    [showToast]
  );

  // === LIBRARY (BOOKS & VIDEOS) ===
  const logBookPages = useCallback(
    (bookId: string, pagesReadDelta: number) => {
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'reading_log',
          rawXp: 15,
          rawCoins: 2,
          entityId: bookId,
          today,
        });
        return {
          ...rewarded.nextState,
          bookResources: rewarded.nextState.bookResources.map((b) => {
            if (b.id !== bookId) return b;
            const nextPage = Math.min(b.totalPages, Math.max(0, b.currentPage + pagesReadDelta));
            return { ...b, currentPage: nextPage, status: nextPage >= b.totalPages ? 'finished' : 'reading' };
          }),
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
        };
      });
      showToast(`Logged +${pagesReadDelta} pages (+15 XP)`);
    },
    [showToast]
  );

  const addBookResource = useCallback(
    (title: string, author: string, totalPages: number, domainKey: string, takeaway = '') => {
      if (!title.trim()) return;
      const safePages = Math.round(parseSafeNumberInput(totalPages, 200, 1, 20_000));
      const book: BookResource = {
        id: `bk_${Date.now()}`,
        title: title.trim(),
        author: author.trim() || 'Independent',
        totalPages: safePages,
        currentPage: 0,
        domainKey,
        status: 'reading',
        keyTakeaway: takeaway.trim(),
        chapters: [],
        quotes: [],
      };
      setState((prev) => ({ ...prev, bookResources: [book, ...prev.bookResources] }));
      showToast(`Added '${book.title}' to Library`);
    },
    [showToast]
  );

  const toggleBookChapter = useCallback((bookId: string, chapterId: string) => {
    setState((prev) => ({
      ...prev,
      bookResources: prev.bookResources.map((b) =>
        b.id === bookId
          ? { ...b, chapters: b.chapters.map((c) => (c.id === chapterId ? { ...c, read: !c.read } : c)) }
          : b
      ),
    }));
  }, []);

  const addBookChapter = useCallback(
    (bookId: string, title: string, summary: string) => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        bookResources: prev.bookResources.map((b) =>
          b.id === bookId
            ? {
                ...b,
                chapters: [
                  ...b.chapters,
                  { id: `ch_${Date.now()}`, title: title.trim(), summary: summary.trim(), read: false },
                ],
              }
            : b
        ),
      }));
      showToast('Added book chapter note');
    },
    [showToast]
  );

  const toggleBookFavorite = useCallback((bookId: string) => {
    setState((prev) => ({
      ...prev,
      bookResources: prev.bookResources.map((b) => (b.id === bookId ? { ...b, favorite: !b.favorite } : b)),
    }));
  }, []);

  const addBookQuote = useCallback(
    (bookId: string, quote: string) => {
      if (!quote.trim()) return;
      setState((prev) => ({
        ...prev,
        bookResources: prev.bookResources.map((b) =>
          b.id === bookId ? { ...b, quotes: [...(b.quotes ?? []), quote.trim()] } : b
        ),
      }));
      showToast('Saved highlight quote');
    },
    [showToast]
  );

  const updateVideoProgress = useCallback(
    (videoId: string, watchedSeconds: number) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: videoId, c: 1, x: 10 }],
        videoResources: prev.videoResources.map((v) => {
          if (v.id !== videoId) return v;
          const clamped = Math.max(0, Math.min(v.durationSeconds, watchedSeconds));
          return { ...v, watchedSeconds: clamped, completed: clamped >= v.durationSeconds * 0.95 };
        }),
      }));
      showToast('Updated course watch progress (+10 XP)');
    },
    [showToast]
  );

  const addVideoCourse = useCallback(
    (title: string, instructor: string, platform: string, durationMinutes: number, domainKey: string) => {
      if (!title.trim()) return;
      const safeMins = Math.round(parseSafeNumberInput(durationMinutes, 30, 1, 2400));
      const vid: VideoCourseItem = {
        id: `vid_${Date.now()}`,
        title: title.trim(),
        instructor: instructor.trim() || 'Independent',
        platform: platform.trim() || 'Course',
        durationSeconds: Math.max(60, safeMins * 60),
        watchedSeconds: 0,
        completed: false,
        domainKey,
      };
      setState((prev) => ({ ...prev, videoResources: [vid, ...prev.videoResources] }));
      showToast(`Added '${vid.title}' to Video Vault`);
    },
    [showToast]
  );

  // === BODY & CALISTHENICS ===
  const logCalisthenicsSet = useCallback(
    (exerciseId: string) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: exerciseId, c: 1, x: 15 }],
        calisthenicsExercises: prev.calisthenicsExercises.map((ex) =>
          ex.id === exerciseId ? { ...ex, sessionsCompleted: ex.sessionsCompleted + 1, lastLoggedDate: today } : ex
        ),
        weeklyQuests: advanceWeeklyQuests(prev.weeklyQuests, 'vitality', 1),
      }));
      showToast('Logged workout set (+15 XP)');
    },
    [showToast]
  );

  const completeWorkoutSession = useCallback(
    (input: {
      routineName: string;
      routineId?: string;
      durationMinutes: number;
      overallRpe: number;
      exercises: WorkoutExerciseLog[];
      notes?: string;
    }) => {
      const today = todayStr();
      const now = Date.now();
      let resultOut = { prs: [] as string[], summary: 'Workout saved' };
      setState((prev) => {
        pushEcoSnapshot(prev);
        const res = evaluateAndSaveWorkoutSession(prev, { ...input, today, nowMs: now });
        resultOut = { prs: res.prs, summary: res.summary };
        return res.nextState;
      });
      showToast(resultOut.summary);
      return resultOut;
    },
    [pushEcoSnapshot, showToast]
  );

  const addExerciseItem = useCallback(
    (input: {
      name: string;
      pattern: CalisthenicsExercise['pattern'];
      equipment: string;
      defaultSets: number;
      defaultReps: number;
      defaultWeightKg?: number;
    }) => {
      if (!input.name.trim()) return;
      const ex: CalisthenicsExercise = {
        id: `cal_${Date.now()}`,
        name: input.name.trim(),
        pattern: input.pattern,
        equipment: input.equipment.trim() || 'Bodyweight',
        currentLevel: 1,
        targetReps: `${input.defaultSets} x ${input.defaultReps}`,
        defaultSets: input.defaultSets,
        defaultReps: input.defaultReps,
        defaultWeightKg: input.defaultWeightKg,
        defaultRestSeconds: 75,
        formCues: ['Control full range cleanly'],
        sessionsCompleted: 0,
      };
      setState((prev) => ({ ...prev, calisthenicsExercises: [...prev.calisthenicsExercises, ex] }));
      showToast(`Added '${ex.name}' to exercise library`);
    },
    [showToast]
  );

  const addWorkoutTemplate = useCallback(
    (input: Omit<WorkoutRoutineTemplate, 'id'>) => {
      setState((prev) => ({
        ...prev,
        workoutTemplates: [{ ...input, id: `tpl_${Date.now()}` }, ...prev.workoutTemplates],
      }));
      showToast(`Saved routine '${input.name}'`);
    },
    [showToast]
  );

  // === DIGITAL & RELATIONSHIPS & IMPACT ===
  const logScreenSession = useCallback(
    (appCategory: string, minutes: number, intentional: boolean) => {
      if (minutes <= 0) return;
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        screenTimeSessions: [
          { id: `st_${Date.now()}`, date: today, appCategory: appCategory.trim() || 'Phone Use', minutes, intentional },
          ...prev.screenTimeSessions,
        ],
      }));
      showToast(`Logged ${minutes}m digital wellbeing session`);
    },
    [showToast]
  );

  const logRelationshipTouchpoint = useCallback(
    (contactId: string, channelUsed?: string, note?: string) => {
      const today = todayStr();
      setState((prev) => {
        const contact = prev.relationshipContacts.find((c) => c.id === contactId);
        const rewarded = applyPacedReward(prev, {
          actionKey: 'relationship_checkin',
          rawXp: 15,
          rawCoins: 2,
          entityId: contactId,
          today,
        });
        return {
          ...rewarded.nextState,
          relationshipContacts: rewarded.nextState.relationshipContacts.map((c) =>
            c.id === contactId
              ? {
                  ...c,
                  lastContactDate: today,
                  totalCheckIns: (c.totalCheckIns ?? 0) + 1,
                  note: note?.trim() ? note.trim() : c.note,
                }
              : c
          ),
          goodDeeds: contact
            ? [
                {
                  id: `gd_rel_${Date.now()}`,
                  date: today,
                  title: `Connected with ${contact.name}${channelUsed ? ` via ${channelUsed}` : ''}`,
                  recipient: contact.name,
                  notes: note?.trim(),
                },
                ...rewarded.nextState.goodDeeds,
              ]
            : rewarded.nextState.goodDeeds,
        };
      });
      showToast('Logged relationship check-in (+15 XP · synced to Impact log)');
    },
    [showToast]
  );

  const addRelationshipContact = useCallback(
    (name: string, circle: 'family' | 'close_friend' | 'mentor' | 'community', cadenceDays: number, note = '') => {
      if (!name.trim()) return;
      setState((prev) => ({
        ...prev,
        relationshipContacts: [
          {
            id: `rel_${Date.now()}`,
            name: name.trim(),
            circle,
            cadenceDays: Math.max(1, cadenceDays),
            lastContactDate: todayStr(),
            preferredChannel: 'message',
            note: note.trim(),
            totalCheckIns: 0,
          },
          ...prev.relationshipContacts,
        ],
      }));
      showToast(`Added '${name.trim()}' to Relationship Pulse`);
    },
    [showToast]
  );

  const addGoodDeed = useCallback(
    (title: string, recipient: string, notes?: string) => {
      if (!title.trim()) return;
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'good_deed',
          rawXp: 15,
          rawCoins: 3,
          entityId: `gd_${Date.now()}`,
          today,
        });
        return {
          ...rewarded.nextState,
          goodDeeds: [
            { id: `gd_${Date.now()}`, date: today, title: title.trim(), recipient: recipient.trim() || 'Someone', notes: notes?.trim() },
            ...rewarded.nextState.goodDeeds,
          ],
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
        };
      });
      showToast('Kindness deed logged (+15 XP)');
    },
    [showToast]
  );

  // === RECALL & FEYNMAN STUDIO ===
  const reviewLearnedItem = useCallback(
    (itemId: string, quality: number) => {
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'recall_review',
          rawXp: 12,
          rawCoins: 2,
          entityId: itemId,
          today,
        });
        return {
          ...rewarded.nextState,
          learnedItems: rewarded.nextState.learnedItems.map((i) => (i.id === itemId ? applySm2Review(i, quality, today) : i)),
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
        };
      });
      showToast('Recall graded & next SM-2 interval scheduled (+12 XP)');
    },
    [showToast]
  );

  const addLearnedItem = useCallback(
    (title: string, takeaway: string, prompt: string, answer: string, pillarId: string, category = 'General') => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        learnedItems: [
          {
            id: `lrn_${Date.now()}`,
            title: title.trim(),
            takeaway: takeaway.trim(),
            prompt: prompt.trim() || `Explain ${title.trim()} simply`,
            answer: answer.trim(),
            pillarId,
            category,
            easeFactor: 2.5,
            intervalDays: 1,
            repetitions: 0,
            nextReviewDate: todayStr(),
          },
          ...prev.learnedItems,
        ],
      }));
      showToast('Added concept to Recall & Feynman vault');
    },
    [showToast]
  );

  const recordFeynmanAttempt = useCallback(
    (input: {
      topicId: string;
      modeId: string;
      explanationText: string;
      confidence1to5: number;
      difficulty: FeynmanAttempt['difficulty'];
      missingPieceNote: string;
    }) => {
      const today = todayStr();
      const now = Date.now();
      const cal = evaluateFeynmanCalibration(input.confidence1to5, input.difficulty, input.explanationText);
      const nextReview = addDays(today, cal.intervalDays);

      setState((prev) => {
        const topic = prev.learnedItems.find((i) => i.id === input.topicId);
        const sm2Qual = input.difficulty === 'hard' ? 2 : input.difficulty === 'fuzzy' ? 3 : input.difficulty === 'good' ? 4 : 5;
        const rewarded = applyPacedReward(prev, {
          actionKey: 'feynman_capture',
          rawXp: 20,
          rawCoins: 3,
          entityId: input.topicId,
          today,
          nowMs: now,
        });
        const attempt: FeynmanAttempt = {
          id: `fey_${now}`,
          topicId: input.topicId,
          topicTitle: topic?.title ?? 'Concept',
          modeId: input.modeId,
          explanationText: input.explanationText.trim(),
          confidence1to5: input.confidence1to5,
          difficulty: input.difficulty,
          missingPieceNote: input.missingPieceNote.trim(),
          date: today,
          nextReviewDate: nextReview,
          timestamp: now,
        };
        return {
          ...rewarded.nextState,
          feynmanAttempts: [attempt, ...rewarded.nextState.feynmanAttempts],
          learnedItems: rewarded.nextState.learnedItems.map((i) =>
            i.id === input.topicId ? applySm2Review(i, sm2Qual, today) : i
          ),
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
          ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
            dateStr: today,
            sourceHub: 'Feynman Studio',
            actionTitle: topic?.title ?? 'Feynman Explanation',
            summary: `${cal.label} · Next review ${nextReview} (+${rewarded.awardedXp} XP)`,
            affectedHubs: ['Feynman Studio', 'SM-2 Deck', 'Weekly Quests'],
            xpDelta: rewarded.awardedXp,
            coinsDelta: rewarded.awardedCoins,
          }),
        };
      });
      showToast(`${cal.label} — scheduled next recall for ${nextReview}`);
      return cal;
    },
    [showToast]
  );

  // === LIFE SYSTEMS & VIRTUES ===
  const logLifeSystemAction = useCallback(
    (systemId: string, level: BlockScopeVariant) => {
      const today = todayStr();
      const now = Date.now();
      let msg = 'Logged Life System';
      setState((prev) => {
        pushEcoSnapshot(prev);
        const res = applyLifeSystemLoggedCascade(prev, systemId, level, today, now);
        msg = res.summary;
        return res.nextState;
      });
      showToast(msg);
    },
    [pushEcoSnapshot, showToast]
  );

  const updateSystemStatus = useCallback(
    (systemId: string, status: LifeSystem['status'], pausedReason?: string) => {
      setState((prev) => ({
        ...prev,
        systems: prev.systems.map((s) =>
          s.id === systemId ? { ...s, status, pausedReason: pausedReason ?? s.pausedReason } : s
        ),
      }));
      showToast(`System marked ${status}`);
    },
    [showToast]
  );

  const reviewLifeSystem = useCallback(
    (systemId: string, effectiveness1to5: number, note: string) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        systems: prev.systems.map((s) =>
          s.id === systemId
            ? {
                ...s,
                reviewLogs: [
                  { date: today, effectiveness1to5, note: note.trim() },
                  ...(s.reviewLogs ?? []),
                ],
              }
            : s
        ),
      }));
      showToast('Saved weekly effectiveness review');
    },
    [showToast]
  );

  const toggleVirtue = useCallback((key: string, date = todayStr()) => {
    setState((prev) => {
      const exists = prev.virtueRecords.find((r) => r.date === date);
      const nextMap = { ...(exists?.virtues ?? {}), [key]: !(exists?.virtues?.[key] ?? false) };
      const updated = exists
        ? prev.virtueRecords.map((r) => (r.date === date ? { ...r, virtues: nextMap } : r))
        : [{ date, virtues: nextMap, eveningReflection: '' }, ...prev.virtueRecords];
      return { ...prev, virtueRecords: updated };
    });
  }, []);

  const saveVirtueEveningReflection = useCallback(
    (reflection: string, date = todayStr()) => {
      setState((prev) => {
        const exists = prev.virtueRecords.find((r) => r.date === date);
        const updated = exists
          ? prev.virtueRecords.map((r) => (r.date === date ? { ...r, eveningReflection: reflection.trim() } : r))
          : [{ date, virtues: {}, eveningReflection: reflection.trim() }, ...prev.virtueRecords];
        return {
          ...prev,
          virtueRecords: updated,
          weeklyQuests: advanceWeeklyQuests(prev.weeklyQuests, 'resilience', 1),
        };
      });
      showToast('Saved evening virtue reflection');
    },
    [showToast]
  );

  // === JOURNAL, URGE, ANTI-GOALS, REMINDERS ===
  const saveJournalEntry = useCallback(
    (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => {
      if (!entry.t.trim()) return;
      const now = Date.now();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'journal_entry',
          rawXp: 15,
          rawCoins: 2,
          entityId: 'journal_entry',
          today: entry.d,
          nowMs: now,
        });
        return {
          ...rewarded.nextState,
          jr: [{ ...entry, id: `jr_${now}`, folder: entry.folder ?? 'active', timestamp: now }, ...rewarded.nextState.jr],
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
        };
      });
      showToast('Saved reflection entry (+15 XP)');
    },
    [showToast]
  );

  const updateJournalEntryFolder = useCallback((entryId: string, folder: 'active' | 'archived' | 'trash') => {
    setState((prev) => ({
      ...prev,
      jr: prev.jr.map((e) => (e.id === entryId ? { ...e, folder } : e)),
    }));
  }, []);

  const logUrgeWave = useCallback(
    (trigger: string, pre: number, post: number, strategy: string, sensations: string[] = []) => {
      const today = todayStr();
      const now = Date.now();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'urge_surf',
          rawXp: 15,
          rawCoins: 2,
          entityId: 'urge_surf',
          today,
          nowMs: now,
        });
        return {
          ...rewarded.nextState,
          urges: [
            {
              id: `u_${now}`,
              d: today,
              trigger: trigger || 'Stress wave',
              preIntensity: pre,
              postIntensity: post,
              sensations,
              strategy,
              timestamp: now,
            },
            ...rewarded.nextState.urges,
          ],
          weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
        };
      });
      showToast('Urge wave surfed & logged (+15 XP)');
    },
    [showToast]
  );

  const addAntiGoal = useCallback(
    (input: Omit<AntiGoalItem, 'id' | 'cleanStreakDays' | 'lastCleanDate' | 'slipsToday'>) => {
      if (!input.name.trim()) return;
      setState((prev) => ({
        ...prev,
        antiGoals: [
          ...prev.antiGoals,
          {
            ...input,
            id: `ag_${Date.now()}`,
            cleanStreakDays: 0,
            lastCleanDate: todayStr(),
            slipsToday: 0,
          },
        ],
      }));
      showToast(`Added boundary '${input.name.trim()}'`);
    },
    [showToast]
  );

  const logAntiGoalCleanDay = useCallback(
    (id: string) => {
      const today = todayStr();
      setState((prev) => {
        const rewarded = applyPacedReward(prev, {
          actionKey: 'antigoal_clean_day',
          rawXp: 15,
          rawCoins: 2,
          entityId: id,
          today,
        });
        return {
          ...rewarded.nextState,
          antiGoals: rewarded.nextState.antiGoals.map((a) =>
            a.id === id
              ? {
                  ...a,
                  cleanStreakDays: a.lastCleanDate === today ? a.cleanStreakDays : a.cleanStreakDays + 1,
                  lastCleanDate: today,
                }
              : a
          ),
        };
      });
      showToast('Clean day protected (+15 XP)');
    },
    [showToast]
  );

  const logAntiGoalSlip = useCallback(
    (id: string) => {
      setState((prev) => ({
        ...prev,
        antiGoals: prev.antiGoals.map((a) =>
          a.id === id ? { ...a, cleanStreakDays: 0, slipsToday: a.slipsToday + 1 } : a
        ),
      }));
      showToast('Reset cleanly without self-judgment — trigger noted');
    },
    [showToast]
  );

  const toggleReminder = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      reminders: prev.reminders.map((r) => (r.id === id ? { ...r, enabled: !r.enabled } : r)),
    }));
  }, []);

  const addReminder = useCallback(
    (title: string, time: string, category: string, hardAlarm: boolean) => {
      if (!title.trim()) return;
      setState((prev) => ({
        ...prev,
        reminders: [
          ...prev.reminders,
          {
            id: `rem_${Date.now()}`,
            title: title.trim(),
            time: time || '09:00',
            days: [0, 1, 2, 3, 4, 5, 6],
            enabled: true,
            hardAlarm,
            category: category || 'general',
            deliveryMode: hardAlarm ? 'hard' : 'normal',
            snoozeMinutes: 5,
          },
        ],
      }));
      showToast(`Added reminder '${title.trim()}' at ${time}`);
    },
    [showToast]
  );

  const updateQuietHours = useCallback(
    (patch: Partial<QuietHoursConfig>) => {
      setState((prev) => ({
        ...prev,
        quietHours: {
          ...prev.quietHours,
          ...patch,
          channels: { ...prev.quietHours.channels, ...(patch.channels ?? {}) },
        },
      }));
      showToast('Updated quiet hours settings');
    },
    [showToast]
  );

  // === GAMIFICATION, REWARD STORE, QUESTS, CONTRACTS ===
  const redeemReward = useCallback(
    (rewardId: string): boolean => {
      let ok = false;
      let msg = '';
      setState((prev) => {
        const res = redeemRewardStoreItem(prev, rewardId);
        ok = res.success;
        msg = res.message;
        return res.nextState;
      });
      showToast(msg);
      return ok;
    },
    [showToast]
  );

  const addCustomReward = useCallback(
    (title: string, description: string, costCoins: number, category: RewardStoreItem['category'], cooldownHours: number) => {
      if (!title.trim()) return;
      const safeCost = Math.round(parseSafeNumberInput(costCoins, 25, 1, 100_000));
      const safeCooldown = Math.round(parseSafeNumberInput(cooldownHours, 12, 0, 720));
      setState((prev) => ({
        ...prev,
        rewardCatalog: [
          ...prev.rewardCatalog,
          {
            id: `rw_${Date.now()}`,
            title: title.trim(),
            description: description.trim() || 'Personal guilt-free reward',
            costCoins: safeCost,
            category,
            cooldownHours: safeCooldown,
          },
        ],
      }));
      showToast(`Added '${title.trim()}' to Reward Store`);
    },
    [showToast]
  );

  const deleteCustomReward = useCallback(
    (rewardId: string) => {
      setState((prev) => ({
        ...prev,
        rewardCatalog: prev.rewardCatalog.filter((r) => r.id !== rewardId),
      }));
      showToast('Removed reward item');
    },
    [showToast]
  );

  const activateRestDayShield = useCallback((): boolean => {
    let ok = false;
    let msg = '';
    setState((prev) => {
      const res = useRestDayShield(prev);
      ok = res.success;
      msg = res.message;
      return res.nextState;
    });
    showToast(msg);
    return ok;
  }, [showToast]);

  const claimQuest = useCallback(
    (questId: string): boolean => {
      let ok = false;
      let msg = '';
      setState((prev) => {
        const res = claimWeeklyQuest(prev, questId);
        ok = res.success;
        msg = res.message;
        return res.nextState;
      });
      showToast(msg);
      return ok;
    },
    [showToast]
  );

  const createContract = useCallback(
    (habitId: string, stakedCoins: number, targetDays: number): boolean => {
      let ok = false;
      let msg = '';
      setState((prev) => {
        const habit = prev.nodes.find((n) => n.id === habitId);
        const res = createHabitContract(prev, habitId, habit?.n ?? 'Habit', stakedCoins, targetDays);
        ok = res.success;
        msg = res.message;
        return res.nextState;
      });
      showToast(msg);
      return ok;
    },
    [showToast]
  );

  const setDailyPaceCaps = useCallback(
    (softCap: number, hardCap: number) => {
      const safeSoft = Math.round(parseSafeNumberInput(softCap, 150, 60, 600));
      const safeHard = Math.round(parseSafeNumberInput(hardCap, 300, safeSoft + 50, 1200));
      setState((prev) => ({ ...prev, dailyXpSoftCap: safeSoft, dailyXpHardCap: safeHard }));
      showToast(`Pace caps updated: Soft ${safeSoft} XP / Hard ${safeHard} XP`);
    },
    [showToast]
  );

  const completeMorningRoutine = useCallback(() => {
    const today = todayStr();
    setState((prev) => {
      const rewarded = applyPacedReward(prev, {
        actionKey: 'routine_complete',
        rawXp: 20,
        rawCoins: 4,
        entityId: prev.morningRoutine.id,
        today,
      });
      return {
        ...rewarded.nextState,
        morningRoutine: {
          ...rewarded.nextState.morningRoutine,
          lastCompletedDate: today,
        },
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'vitality', 1),
        ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
          dateStr: today,
          sourceHub: 'Morning Routine',
          actionTitle: prev.morningRoutine.name,
          summary: `Completed guided start (+${rewarded.awardedXp} XP, +${rewarded.awardedCoins} coins)`,
          affectedHubs: ['Today', 'Weekly Quests'],
          xpDelta: rewarded.awardedXp,
          coinsDelta: rewarded.awardedCoins,
        }),
      };
    });
    showToast('Morning Grounding Flow complete (+20 XP)');
  }, [showToast]);

  // === PLUGINS & BACKUPS ===
  const togglePluginEnabled = useCallback((pluginId: string) => {
    setState((prev) => ({
      ...prev,
      plugins: prev.plugins.map((p) => (p.id === pluginId ? { ...p, enabled: !p.enabled } : p)),
    }));
  }, []);

  const runOfflinePlugin = useCallback(
    (pluginId: string) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: pluginId, c: 1, x: 10 }],
        plugins: prev.plugins.map((p) => (p.id === pluginId ? { ...p, runsCount: p.runsCount + 1 } : p)),
      }));
      showToast('Plugin routine completed (+10 XP)');
    },
    [showToast]
  );

  const addOfflinePlugin = useCallback(
    (name: string, summary: string, slot: OfflinePluginItem['slot'], steps: string[]) => {
      if (!name.trim()) return;
      setState((prev) => ({
        ...prev,
        plugins: [
          {
            id: `plg_${Date.now()}`,
            name: name.trim(),
            summary: summary.trim() || 'Custom offline routine bundle',
            slot,
            enabled: true,
            steps: steps.filter((s) => s.trim().length > 0),
            runsCount: 0,
          },
          ...prev.plugins,
        ],
      }));
      showToast(`Created offline plugin '${name.trim()}'`);
    },
    [showToast]
  );

  const exportBackupJson = useCallback(() => JSON.stringify(state, null, 2), [state]);

  const importBackupJson = useCallback(
    (raw: string): { ok: boolean; error?: string } => {
      const seed = createSeedState();
      const res = sanitizeImportedSnapshot(raw, seed);
      if (!res.ok) {
        return { ok: false, error: res.error };
      }
      setState(res.state);
      showToast('Imported workspace backup cleanly');
      return { ok: true };
    },
    [showToast]
  );

  const resetDemoState = useCallback(() => {
    ecosystemUndoRef.current = [];
    setCanUndoEcosystem(false);
    setMindMapUndoStack([]);
    setState(createSeedState());
    showToast('Reset workspace to clean initial seed');
  }, [showToast]);

  return (
    <AppContext.Provider
      value={{
        state,
        toast,
        dismissToast,
        showToast,
        mindMapUndoCount: mindMapUndoStack.length,
        canUndoEcosystem,
        undoEcosystemSnapshot,
        setThemePersonalization,
        updateCircadianConfig,
        toggleLowEnergyMode,
        toggleMvdMode,
        updateProfileSettings,
        logHabit,
        addHabit,
        addMindMapNode,
        createMindMapRootPillar,
        addMindMapChildNode,
        updateMindMapNodeDetails,
        moveMindMapNode,
        reorderMindMapSibling,
        createMindMapRelationship,
        removeMindMapRelationship,
        archiveMindMapSubtree,
        deleteMindMapSubtree,
        undoLastMindMapChange,
        promoteNodeToHabit,
        addHabitStack,
        deleteHabitStack,
        createTimeBlock,
        autoSlotBlock,
        updateBlock,
        deleteBlock,
        switchBlockScope,
        splitBlock,
        shiftBlockDate,
        toggleBlockComplete,
        startFocusTimer,
        pauseResumeFocusTimer,
        toggleTimerRestMode,
        stepDownActiveTimer,
        extendActiveTimer,
        finishActiveTimer,
        cancelActiveTimer,
        logUnplannedTime,
        performDailyShutdown,
        addFutureHorizonPlan,
        toggleFutureHorizonPlan,
        updateDomainScorecard,
        startTransformationCycle,
        generateCycleActionBundle,
        completeTransformationCycle,
        addCompoundingMetric,
        linkCompoundingHabit,
        logCompoundingDelta,
        addExploration,
        answerExplorationQuestion,
        launchExplorationMicroPilot,
        commitExplorationToTarget,
        addMeasurableTarget,
        logTargetProgress,
        toggleTargetMilestone,
        addRoadmapGoal,
        toggleRoadmapMilestone,
        logBookPages,
        addBookResource,
        toggleBookChapter,
        addBookChapter,
        toggleBookFavorite,
        addBookQuote,
        updateVideoProgress,
        addVideoCourse,
        logCalisthenicsSet,
        completeWorkoutSession,
        addExerciseItem,
        addWorkoutTemplate,
        logScreenSession,
        logRelationshipTouchpoint,
        addRelationshipContact,
        addGoodDeed,
        reviewLearnedItem,
        addLearnedItem,
        recordFeynmanAttempt,
        logLifeSystemAction,
        updateSystemStatus,
        reviewLifeSystem,
        toggleVirtue,
        saveVirtueEveningReflection,
        saveJournalEntry,
        updateJournalEntryFolder,
        logUrgeWave,
        addAntiGoal,
        logAntiGoalCleanDay,
        logAntiGoalSlip,
        toggleReminder,
        addReminder,
        updateQuietHours,
        redeemReward,
        addCustomReward,
        deleteCustomReward,
        activateRestDayShield,
        claimQuest,
        createContract,
        setDailyPaceCaps,
        completeMorningRoutine,
        togglePluginEnabled,
        runOfflinePlugin,
        addOfflinePlugin,
        exportBackupJson,
        importBackupJson,
        resetDemoState,
      }}
    >
      {children}
    </AppContext.Provider>
  );
};

export function useAppStore(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useAppStore must be used inside AppProvider');
  return ctx;
}
