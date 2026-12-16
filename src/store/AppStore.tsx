import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { createSeedState } from '../data/seedState';
import {
  addDays,
  applySm2Review,
  autoSlotBestWindow,
  calculateEndTime,
  resolveDurationForScope,
  todayStr,
} from '../engines/scienceAndSky';
import type {
  AppState,
  BlockScopeVariant,
  BookResource,
  CompoundingMetric,
  JournalEntry,
  LayoutDensityId,
  MeasurableTarget,
  NodeItem,
  OfflinePluginItem,
  RoadmapGoal,
  ThemePresetId,
  TimeBlockEnergy,
  TimeBlockTask,
  TransformationCycle,
  UnplannedTimeLog,
} from '../types';

const STORAGE_KEY = 'cairn_unified_state_v27';

interface AppContextValue {
  state: AppState;
  toast: string | null;
  dismissToast: () => void;
  showToast: (msg: string) => void;
  setThemePersonalization: (patch: Partial<AppState['themePersonalization']>) => void;
  updateCircadianConfig: (patch: Partial<AppState['circadianConfig']>) => void;
  toggleLowEnergyMode: () => void;
  toggleMvdMode: () => void;
  updateProfileSettings: (patch: { profileName?: string; coreStatement?: string; sprintTitle?: string; pinLockEnabled?: boolean }) => void;
  logHabit: (habitId: string) => void;
  addHabit: (name: string, pillar: string, anchorCue?: string, isEssentialMvd?: boolean) => void;
  addMindMapNode: (name: string, parentId: string, nature: NodeItem['nature'], emoji?: string) => void;
  promoteNodeToHabit: (nodeId: string) => void;
  addHabitStack: (anchorLabel: string, newBehavior: string, cueTime?: string, domainId?: string) => void;
  deleteHabitStack: (id: string) => void;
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
  addMeasurableTarget: (title: string, domainKey: string, unit: string, targetValue: number) => void;
  logTargetProgress: (targetId: string, delta: number) => void;
  toggleTargetMilestone: (targetId: string, milestoneId: string) => void;
  addRoadmapGoal: (title: string, domainId: string, horizon: RoadmapGoal['horizon'], why: string) => void;
  toggleRoadmapMilestone: (goalId: string, milestoneId: string) => void;
  logBookPages: (bookId: string, pagesReadDelta: number) => void;
  addBookResource: (title: string, author: string, totalPages: number, domainKey: string) => void;
  logCalisthenicsSet: (exerciseId: string) => void;
  logScreenSession: (appCategory: string, minutes: number, intentional: boolean) => void;
  logRelationshipTouchpoint: (contactId: string) => void;
  reviewLearnedItem: (itemId: string, quality: number) => void;
  addLearnedItem: (title: string, takeaway: string, prompt: string, answer: string, pillarId: string) => void;
  logLifeSystemAction: (systemId: string, level: BlockScopeVariant) => void;
  toggleVirtue: (key: string, date?: string) => void;
  saveJournalEntry: (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => void;
  logUrgeWave: (trigger: string, pre: number, post: number, strategy: string) => void;
  toggleReminder: (id: string) => void;
  addReminder: (title: string, time: string, category: string, hardAlarm: boolean) => void;
  togglePluginEnabled: (pluginId: string) => void;
  runOfflinePlugin: (pluginId: string) => void;
  addOfflinePlugin: (name: string, summary: string, slot: OfflinePluginItem['slot'], steps: string[]) => void;
  exportBackupJson: () => string;
  importBackupJson: (raw: string) => { ok: boolean; error?: string };
  resetDemoState: () => void;
}

const AppContext = createContext<AppContextValue | null>(null);

function loadPersistedState(): AppState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return createSeedState();
    const parsed = JSON.parse(raw) as Partial<AppState>;
    const seed = createSeedState();
    return {
      ...seed,
      ...parsed,
      circadianConfig: { ...seed.circadianConfig, ...(parsed.circadianConfig ?? {}) },
      themePersonalization: { ...seed.themePersonalization, ...(parsed.themePersonalization ?? {}) },
    };
  } catch {
    return createSeedState();
  }
}

function applyAutoCompoundingCredit(
  metrics: CompoundingMetric[],
  opts: { habitId?: string; category?: string; delta: number },
  today: string
): CompoundingMetric[] {
  return metrics.map((m) => {
    if (!m.autoCreditEnabled) return m;
    const matchHabit = opts.habitId && m.linkedHabitId === opts.habitId;
    const matchCat = opts.category && m.linkedCategory === opts.category;
    if (!matchHabit && !matchCat) return m;
    const nextVal = Math.round((m.currentValue + opts.delta) * 10) / 10;
    return {
      ...m,
      currentValue: nextVal,
      cumulativeHistory: [...m.cumulativeHistory, { date: today, delta: opts.delta, value: nextVal }],
    };
  });
}

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<AppState>(loadPersistedState);
  const [toast, setToast] = useState<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  const dismissToast = useCallback(() => setToast(null), []);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3200);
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
    (patch: { profileName?: string; coreStatement?: string; sprintTitle?: string; pinLockEnabled?: boolean }) => {
      setState((prev) => ({ ...prev, ...patch }));
      showToast('Saved workspace profile settings');
    },
    [showToast]
  );

  const logHabit = useCallback(
    (habitId: string) => {
      const today = todayStr();
      const now = Date.now();
      setState((prev) => {
        const nextMetrics = applyAutoCompoundingCredit(
          prev.compoundingMetrics,
          { habitId, delta: 1 },
          today
        );
        return {
          ...prev,
          coins: prev.coins + 3,
          ev: [...prev.ev, { t: now, d: today, n: habitId, c: 1, x: 15 }],
          compoundingMetrics: nextMetrics,
        };
      });
      showToast('Logged check-in (+15 XP)');
    },
    [showToast]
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
            anchorCue: anchorCue?.trim() || undefined,
            isEssentialMvd,
          },
        ],
      }));
      showToast(`Added practice '${clean}'`);
    },
    [showToast]
  );

  const addMindMapNode = useCallback(
    (name: string, parentId: string, nature: NodeItem['nature'], emoji = '✨') => {
      const clean = name.trim();
      if (!clean) return;
      setState((prev) => ({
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
          },
        ],
      }));
      showToast(`Added '${clean}' to Mind Map`);
    },
    [showToast]
  );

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
      setState((prev) => {
        const blk = prev.timeBlocks.find((b) => b.id === blockId);
        if (!blk) return prev;
        const nextCompleted = !blk.completed;
        const nextBlocks = prev.timeBlocks.map((b) =>
          b.id === blockId
            ? {
                ...b,
                completed: nextCompleted,
                status: nextCompleted ? ('completed' as const) : ('planned' as const),
                outcome: nextCompleted ? ('completed' as const) : undefined,
              }
            : b
        );
        if (!nextCompleted) return { ...prev, timeBlocks: nextBlocks };

        const hoursDelta = Math.round((blk.estimatedDurationMinutes / 60) * 10) / 10;
        const nextMetrics = applyAutoCompoundingCredit(
          prev.compoundingMetrics,
          {
            habitId: blk.linkedEntityType === 'habit' ? blk.linkedEntityId : undefined,
            category: blk.category,
            delta: blk.category === 'deep-work' ? hoursDelta : 1,
          },
          today
        );
        const nextTargets =
          blk.linkedEntityType === 'target' && blk.linkedEntityId
            ? prev.measurableTargets.map((t) =>
                t.id === blk.linkedEntityId
                  ? {
                      ...t,
                      currentValue: t.currentValue + 1,
                      status: t.currentValue + 1 >= t.targetValue ? ('completed' as const) : t.status,
                    }
                  : t
              )
            : prev.measurableTargets;

        showToast(`Completed '${blk.title}' (+20 XP)`);
        return {
          ...prev,
          coins: prev.coins + 4,
          ev: [...prev.ev, { t: now, d: today, n: blk.id, c: 1, x: 20 }],
          timeBlocks: nextBlocks,
          compoundingMetrics: nextMetrics,
          measurableTargets: nextTargets,
        };
      });
    },
    [showToast]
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
      setState((prev) => {
        const timer = prev.activeTimer;
        if (!timer) return prev;
        const actualMins = Math.max(1, Math.round(timer.elapsedSeconds / 60) || timer.plannedMinutes);
        const xp = outcome === 'completed' ? 25 : outcome === 'partly_done' ? 15 : 8;
        const blk = prev.timeBlocks.find((b) => b.id === timer.blockId);

        const nextBlocks = prev.timeBlocks.map((b) =>
          b.id === timer.blockId
            ? {
                ...b,
                completed: outcome === 'completed',
                status: outcome === 'completed' ? ('completed' as const) : ('planned' as const),
                actualDurationMinutes: actualMins,
                outcome,
                notes: notes?.trim() ? notes.trim() : b.notes,
              }
            : b
        );

        const nextMetrics =
          outcome !== 'interrupted' && blk
            ? applyAutoCompoundingCredit(
                prev.compoundingMetrics,
                {
                  habitId: blk.linkedEntityType === 'habit' ? blk.linkedEntityId : undefined,
                  category: blk.category,
                  delta: blk.category === 'deep-work' ? Math.round((actualMins / 60) * 10) / 10 : 1,
                },
                today
              )
            : prev.compoundingMetrics;

        const nextTargets =
          outcome === 'completed' && blk?.linkedEntityType === 'target' && blk.linkedEntityId
            ? prev.measurableTargets.map((t) =>
                t.id === blk.linkedEntityId ? { ...t, currentValue: t.currentValue + 1 } : t
              )
            : prev.measurableTargets;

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
                  timestamp: now,
                },
                ...prev.jr,
              ]
            : prev.jr;

        showToast(`Session logged (${actualMins}m · +${xp} XP)`);
        return {
          ...prev,
          coins: prev.coins + (outcome === 'completed' ? 5 : 2),
          ev: [...prev.ev, { t: now, d: today, n: timer.blockId, c: 1, x: xp }],
          timeBlocks: nextBlocks,
          activeTimer: null,
          compoundingMetrics: nextMetrics,
          measurableTargets: nextTargets,
          jr: nextJournal,
        };
      });
    },
    [showToast]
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
            return rolloverToTomorrow
              ? { ...b, date: tomorrow }
              : { ...b, inTimeline: false, scheduledTime: '' };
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
        const primaryDomain =
          prev.connectedDomains.find((d) => d.id === cyc.domainIds[0]) ?? prev.connectedDomains[0];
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
      setState((prev) => ({
        ...prev,
        coins: prev.coins + 15,
        ev: [...prev.ev, { t: now, d: today, n: cycleId, c: 1, x: 40 }],
        transformationCycles: prev.transformationCycles.map((c) =>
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
            timestamp: now,
          },
          ...prev.jr,
        ],
      }));
      showToast('Cycle completed & saved to Journal (+40 XP)');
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

  const logCompoundingDelta = useCallback(
    (metricId: string, delta: number) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: metricId, c: 1, x: 10 }],
        compoundingMetrics: prev.compoundingMetrics.map((m) => {
          if (m.id !== metricId) return m;
          const next = Math.max(0, Math.round((m.currentValue + delta) * 10) / 10);
          return {
            ...m,
            currentValue: next,
            cumulativeHistory: [...m.cumulativeHistory, { date: today, delta, value: next }],
          };
        }),
      }));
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
    (title: string, domainKey: string, unit: string, targetValue: number) => {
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
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: targetId, c: 1, x: 15 }],
        measurableTargets: prev.measurableTargets.map((t) => {
          if (t.id !== targetId) return t;
          const next = Math.max(0, t.currentValue + delta);
          return {
            ...t,
            currentValue: next,
            status: next >= t.targetValue ? 'completed' : 'active',
          };
        }),
      }));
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
              milestones: t.milestones.map((m) =>
                m.id === milestoneId ? { ...m, completed: !m.completed } : m
              ),
            }
          : t
      ),
    }));
  }, []);

  const reviewLearnedItem = useCallback(
    (itemId: string, quality: number) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: itemId, c: 1, x: 12 }],
        learnedItems: prev.learnedItems.map((i) => (i.id === itemId ? applySm2Review(i, quality, today) : i)),
      }));
      showToast('Recall graded & next SM-2 interval scheduled (+12 XP)');
    },
    [showToast]
  );

  const addLearnedItem = useCallback(
    (title: string, takeaway: string, prompt: string, answer: string, pillarId: string) => {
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
            easeFactor: 2.5,
            intervalDays: 1,
            repetitions: 0,
            nextReviewDate: todayStr(),
          },
          ...prev.learnedItems,
        ],
      }));
      showToast('Added card to Feynman Recall deck');
    },
    [showToast]
  );

  const logLifeSystemAction = useCallback(
    (systemId: string, level: BlockScopeVariant) => {
      const today = todayStr();
      const xp = level === 'stretch' ? 25 : level === 'standard' ? 15 : 10;
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: systemId, c: 1, x: xp }],
        systems: prev.systems.map((sys) =>
          sys.id === systemId
            ? {
                ...sys,
                lastLoggedDate: today,
                lastLoggedLevel: level,
                streakDays: sys.lastLoggedDate === today ? sys.streakDays : sys.streakDays + 1,
              }
            : sys
        ),
      }));
      showToast(`System logged at ${level} tier (+${xp} XP)`);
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

  const saveJournalEntry = useCallback(
    (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => {
      if (!entry.t.trim()) return;
      const now = Date.now();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: now, d: entry.d, n: 'journal_entry', c: 1, x: 15 }],
        jr: [{ ...entry, id: `jr_${now}`, timestamp: now }, ...prev.jr],
      }));
      showToast('Saved reflection entry (+15 XP)');
    },
    [showToast]
  );

  const logUrgeWave = useCallback(
    (trigger: string, pre: number, post: number, strategy: string) => {
      const today = todayStr();
      const now = Date.now();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: now, d: today, n: 'urge_surf', c: 1, x: 15 }],
        urges: [
          {
            id: `u_${now}`,
            d: today,
            trigger: trigger || 'Stress wave',
            preIntensity: pre,
            postIntensity: post,
            sensations: [],
            strategy,
            timestamp: now,
          },
          ...prev.urges,
        ],
      }));
      showToast('Urge wave surfed & logged (+15 XP)');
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
          },
        ],
      }));
      showToast(`Added reminder '${title.trim()}' at ${time}`);
    },
    [showToast]
  );

  const exportBackupJson = useCallback(() => JSON.stringify(state, null, 2), [state]);

  const importBackupJson = useCallback((raw: string): { ok: boolean; error?: string } => {
    try {
      const parsed = JSON.parse(raw) as Partial<AppState>;
      if (!parsed || !Array.isArray(parsed.nodes)) {
        return { ok: false, error: 'Backup JSON must contain a valid Cairn state snapshot.' };
      }
      const seed = createSeedState();
      setState({
        ...seed,
        ...parsed,
        circadianConfig: { ...seed.circadianConfig, ...(parsed.circadianConfig ?? {}) },
        themePersonalization: { ...seed.themePersonalization, ...(parsed.themePersonalization ?? {}) },
      });
      showToast('Imported workspace backup cleanly');
      return { ok: true };
    } catch {
      return { ok: false, error: 'Invalid JSON format.' };
    }
  }, [showToast]);

  const resetDemoState = useCallback(() => {
    setState(createSeedState());
    showToast('Reset workspace to clean initial seed');
  }, [showToast]);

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

  const logBookPages = useCallback(
    (bookId: string, pagesReadDelta: number) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: bookId, c: 1, x: 10 }],
        bookResources: prev.bookResources.map((b) => {
          if (b.id !== bookId) return b;
          const nextPage = Math.min(b.totalPages, Math.max(0, b.currentPage + pagesReadDelta));
          return {
            ...b,
            currentPage: nextPage,
            status: nextPage >= b.totalPages ? 'finished' : 'reading',
          };
        }),
      }));
      showToast(`Logged +${pagesReadDelta} pages (+10 XP)`);
    },
    [showToast]
  );

  const addBookResource = useCallback(
    (title: string, author: string, totalPages: number, domainKey: string) => {
      if (!title.trim()) return;
      const book: BookResource = {
        id: `bk_${Date.now()}`,
        title: title.trim(),
        author: author.trim() || 'Independent',
        totalPages: Math.max(20, totalPages),
        currentPage: 0,
        domainKey,
        status: 'reading',
        keyTakeaway: '',
      };
      setState((prev) => ({ ...prev, bookResources: [book, ...prev.bookResources] }));
      showToast(`Added '${book.title}' to Library`);
    },
    [showToast]
  );

  const logCalisthenicsSet = useCallback(
    (exerciseId: string) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: exerciseId, c: 1, x: 15 }],
        calisthenicsExercises: prev.calisthenicsExercises.map((ex) =>
          ex.id === exerciseId
            ? { ...ex, sessionsCompleted: ex.sessionsCompleted + 1, lastLoggedDate: today }
            : ex
        ),
      }));
      showToast('Logged workout set (+15 XP)');
    },
    [showToast]
  );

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
    (contactId: string) => {
      const today = todayStr();
      setState((prev) => ({
        ...prev,
        ev: [...prev.ev, { t: Date.now(), d: today, n: contactId, c: 1, x: 15 }],
        relationshipContacts: prev.relationshipContacts.map((c) =>
          c.id === contactId ? { ...c, lastContactDate: today } : c
        ),
      }));
      showToast('Logged relationship check-in (+15 XP)');
    },
    [showToast]
  );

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

  return (
    <AppContext.Provider
      value={{
        state,
        toast,
        dismissToast,
        showToast,
        setThemePersonalization,
        updateCircadianConfig,
        toggleLowEnergyMode,
        toggleMvdMode,
        updateProfileSettings,
        logHabit,
        addHabit,
        addMindMapNode,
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
        logCalisthenicsSet,
        logScreenSession,
        logRelationshipTouchpoint,
        reviewLearnedItem,
        addLearnedItem,
        logLifeSystemAction,
        toggleVirtue,
        saveJournalEntry,
        logUrgeWave,
        toggleReminder,
        addReminder,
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
