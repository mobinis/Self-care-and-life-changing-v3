import React, { useState, useMemo, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import { DateUtils } from '../utils/dateUtils';
import {
  Check,
  Flame,
  ChevronRight,
  ChevronDown,
  Play,
  Pause,
  RotateCcw,
  Plus,
  Minus,
  ArrowRight,
  Edit3,
  Settings2,
  Clock,
  Bell,
  BookOpen,
  Compass,
  AlertTriangle,
  Calendar,
  Brain,
  Trash2,
  MapPin,
  Shield,
  SlidersHorizontal
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { BreathPacerModal } from '../components/modals/BreathPacerModal';
import { RoutinePlayerModal } from '../components/modals/RoutinePlayerModal';
import { TodayProgressCard } from '../components/progression/TodayProgressCard';
import { EditDailyChecklistModal } from '../components/habits/EditDailyChecklistModal';
import { RoutineFlow, FutureHorizonPlan, TimeBlockTask } from '../types';
import { loadTimeBlockingState } from '../utils/timeBlockingEngine';
import {
  startTimeBlock,
  pauseTimeBlock,
  resumeTimeBlock,
  completeOrReopenTimeBlock,
  rescheduleTimeBlock,
} from '../utils/timeBlockLifecycle';
import { buildTodayCommandCenterModel } from '../utils/todayNavigation';
import { FrictionLogModal } from '../components/habits/FrictionLogModal';
import { FutureHorizonPlanningModal } from '../components/planning/FutureHorizonPlanningModal';
import { EntityIcon } from '../components/common/EntityIcon';
import { parseLocalDateTime, formatOffsetLabel } from '../utils/horizonPlanningEngine';
import { TodaysSystemCard } from '../components/systems/TodaysSystemCard';
import type { SystemConditionMode } from '../types/systems';
import { Puzzle } from 'lucide-react';
import {
  getActiveSlotPluginRenders,
  getSharedPluginStore,
  runAndCommitPluginAction,
} from '../plugins/pluginHostBridge';
import { PluginDeclarativeRenderer } from '../components/plugins/PluginDeclarativeRenderer';
import {
  FederatedPluginSearchBar,
  IsolatedPluginSlotSection,
} from '../components/plugins/IsolatedPluginSlotSection';
import {
  buildHydratedJournalEntries,
  createPrivacyRedactedHomeSummary,
  loadJournalHubStore,
} from '../utils/journalHubEngine';


export const TodayScreen: React.FC = () => {
  const {
    state,
    level,
    rankTitle,
    toggleHabit,
    incrementCountHabit,
    togglePillar,
    mvdModeEnabled,
    toggleMvdMode,
    mvdEssentialTaskIds,
    awardXp,
    awardCoins,
    setActiveTab,
    showToast,
    activeReminders,
    setIsReminderModalOpen,
    openQuickAdd,
    completeTimeBlock,
    updateTimeBlocks,
    futureHorizonPlans,
    deleteFutureHorizonPlan,
    toggleHorizonChecklistItem,
    saveJournalEntry,
    setActivePluginId,
    pluginRevision,
    notifyPluginsChanged
  } = useApp();

  const [activeRoutine, setActiveRoutine] = useState<RoutineFlow | null>(null);
  const [isBreathOpen, setIsBreathOpen] = useState<boolean>(false);
  const [isEditChecklistOpen, setIsEditChecklistOpen] = useState<boolean>(false);
  const [isHabitsExpanded, setIsHabitsExpanded] = useState<boolean>(false);
  const [showMoreToday, setShowMoreToday] = useState<boolean>(false);
  const [showCompletedToday, setShowCompletedToday] = useState<boolean>(false);
  const [retryNonce, setRetryNonce] = useState<number>(0);
  const [isFrictionModalOpen, setIsFrictionModalOpen] = useState<boolean>(false);
  const [isHorizonModalOpen, setIsHorizonModalOpen] = useState<boolean>(false);
  const [horizonToEdit, setHorizonToEdit] = useState<FutureHorizonPlan | null>(null);
  const [confirmDeleteHorizonId, setConfirmDeleteHorizonId] = useState<string | null>(null);
  const [systemCondition, setSystemCondition] = useState<SystemConditionMode>('normal');
  const [frictionTarget, setFrictionTarget] = useState<{
    taskId: string;
    taskTitle: string;
    scheduledTime?: string;
  }>({ taskId: '', taskTitle: '' });

  const [nowMinutes, setNowMinutes] = useState<number>(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  });

  useEffect(() => {
    const id = setInterval(() => {
      const d = new Date();
      setNowMinutes(d.getHours() * 60 + d.getMinutes());
    }, 30000);
    return () => clearInterval(id);
  }, []);

  const pluginStore = useMemo(() => getSharedPluginStore(), []);
  const todayPlugins = useMemo(
    () => getActiveSlotPluginRenders(pluginStore, 'approved.plugin.detail'),
    [pluginStore, pluginRevision]
  );

  const today = DateUtils.todayStr();

  const isHydrating = !state || !Array.isArray(state.nodes);

  // Active Pillars (Default and Custom)
  const activePillars = useMemo(() => {
    if (!state || !Array.isArray(state.nodes)) return [];
    return state.nodes
      .filter(n => n.p === '0' && !n.isArchived)
      .sort((a, b) => {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        return (a.order ?? 0) - (b.order ?? 0);
      });
  }, [state]);

  // Dynamic progress calculation across all active pillars
  const pillarProgressList = useMemo(() => {
    if (!state || !Array.isArray(state.nodes)) return [];
    const events = Array.isArray(state.ev) ? state.ev : [];
    const defaultColors: Record<string, string> = {
      learn: 'var(--cat-learn)',
      build: 'var(--cat-build)',
      body: 'var(--cat-body)',
      mind: 'var(--cat-mind)',
      care: 'var(--cat-care)',
      faith: 'var(--cat-faith)'
    };

    return activePillars.map(pillar => {
      const isDirectlyDone = events.some(e => e.n === pillar.id && e.d === today);
      const subHabits = state.nodes.filter(n => n.p === pillar.id);
      let pct = 0;
      if (isDirectlyDone) {
        pct = 100;
      } else if (subHabits.length > 0) {
        const completedCount = subHabits.filter(h => events.some(e => e.n === h.id && e.d === today)).length;
        pct = Math.round((completedCount / subHabits.length) * 100);
      }

      return {
        pillar,
        percent: pct,
        color: pillar.color || defaultColors[pillar.id] || 'var(--primary)'
      };
    });
  }, [activePillars, state, today]);

  // Filtered habits list: check both MVD mode and low energy mode
  const allHabits = Array.isArray(state?.nodes) ? state.nodes.filter(n => n.p !== '0') : [];
  const isMvdOrLowEnergy = Boolean(mvdModeEnabled || state?.lowEnergyMode);
  const essentialIds = mvdModeEnabled
    ? (mvdEssentialTaskIds && mvdEssentialTaskIds.length > 0 ? mvdEssentialTaskIds : state?.lowEnergyEssentialIds || [])
    : (state?.lowEnergyEssentialIds || []);

  const visibleHabits = isMvdOrLowEnergy
    ? allHabits.filter(h => essentialIds.includes(h.id))
    : allHabits;

  const isHabitChecked = (id: string) => (state?.ev || []).some(e => e.n === id && e.d === today);
  const getHabitCount = (id: string) => {
    const ev = (state?.ev || []).find(e => e.n === id && e.d === today);
    return ev ? ev.c : 0;
  };

  const completedHabitsCount = visibleHabits.filter(h => isHabitChecked(h.id)).length;
  const habitsPercent = visibleHabits.length > 0 ? Math.round((completedHabitsCount / visibleHabits.length) * 100) : 0;

  // Unified Today Command Center Model (Synced with Batch 1 Time Block Lifecycle, guarded against corrupt data)
  const effectiveCondition: SystemConditionMode =
    systemCondition === 'normal' && isMvdOrLowEnergy ? 'low_energy' : systemCondition;

  const commandResult = useMemo(() => {
    if (isHydrating) {
      return { model: null, error: null as string | null };
    }
    try {
      return {
        model: buildTodayCommandCenterModel(state, {
          todayStr: today,
          nowMinutes,
          conditionOverride: effectiveCondition,
          activeAlertsCount: activeReminders.length,
        }),
        error: null as string | null,
      };
    } catch (err) {
      return {
        model: null,
        error: err instanceof Error ? err.message : 'Unable to organize today schedule',
      };
    }
  }, [isHydrating, state, today, nowMinutes, effectiveCondition, activeReminders.length, retryNonce]);

  const tbTasks = useMemo(() => {
    try {
      return loadTimeBlockingState(state).tasks || [];
    } catch {
      return [];
    }
  }, [state]);

  const handleToggleBlockComplete = (block: TimeBlockTask) => {
    soundManager.playChime('success');
    const { tasks: nextTasks, becameCompleted } = completeOrReopenTimeBlock(tbTasks, block.id);
    updateTimeBlocks(nextTasks);
    if (becameCompleted && state.connectedTimeBlocks?.some(b => b.id === block.id)) {
      completeTimeBlock(block.id);
    }
    if (becameCompleted) {
      awardXp(15, `Completed time block: ${block.title}`);
      awardCoins(2);
      showToast(`Completed "${block.title}" (+15 XP)`);
    } else {
      showToast(`Reopened "${block.title}"`);
    }
  };

  const handleStartOrResumeBlock = (block: TimeBlockTask, isPaused: boolean) => {
    soundManager.playChime('click');
    const updated = isPaused
      ? resumeTimeBlock(tbTasks, block.id, { nowTimeStr: DateUtils.nowTimeStr(), todayStr: today })
      : startTimeBlock(tbTasks, block.id, { nowTimeStr: DateUtils.nowTimeStr(), todayStr: today });
    updateTimeBlocks(updated);
    showToast(`${isPaused ? 'Resumed' : 'Started'}: "${block.title}"`);
  };

  const handlePauseTodayBlock = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = pauseTimeBlock(tbTasks, block.id, 'Paused calmly from Today');
    updateTimeBlocks(updated);
    showToast(`Paused "${block.title}"`);
  };

  const handleRecover15mBlock = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = rescheduleTimeBlock(tbTasks, block.id, {
      mode: 'recover_15m',
      startTime: DateUtils.nowTimeStr(),
      todayStr: today,
    });
    updateTimeBlocks(updated);
    showToast(`Started 15-min recovery for "${block.title}"`);
  };

  const handleScheduleNextFree = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = rescheduleTimeBlock(tbTasks, block.id, {
      mode: 'next_free',
      dateStr: today,
      nowMinutes,
      todayStr: today,
    });
    updateTimeBlocks(updated);
    showToast(`Scheduled "${block.title}" into next open slot`);
  };

  // Next upcoming real reminder or alert (zero synthetic rem_sample)
  const nextReminder = useMemo(() => {
    if (activeReminders.length > 0) return activeReminders[0];
    const advanced = (state.advancedReminders || []).find(r => r.status === 'pending');
    if (advanced) {
      return {
        id: advanced.id,
        title: advanced.title,
        message: advanced.reason || 'Scheduled mindful alert',
        category: 'routine' as const,
        urgency: advanced.alertLevel === 'high_priority' ? ('critical' as const) : ('due_now' as const),
        icon: 'Bell',
        domainBadge: advanced.alertLevel === 'high_priority' ? 'Intrusive Alarm' : 'Normal Notification',
        dueTimeLabel: new Date(advanced.scheduledTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        timestamp: advanced.scheduledTime
      };
    }
    return null;
  }, [activeReminders, state.advancedReminders]);

  const handleStartPrimaryAction = () => {
    soundManager.playChime('click');
    if (state.routines.length > 0) {
      setActiveRoutine(state.routines[0]);
    } else {
      setIsBreathOpen(true);
    }
  };

  const handleRoutineCompleted = (_routineId: string, linkedHabitIds: string[]) => {
    linkedHabitIds.forEach(id => {
      if (!isHabitChecked(id)) {
        toggleHabit(id, 20);
      }
    });
    awardXp(30, 'Full routine flow completed');
    awardCoins(5);
    showToast('Routine completed (+30 XP, +5 coins)');
  };

  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';

  // Formatted friendly date (e.g. "Wed, Nov 5")
  const formattedTodayDate = useMemo(() => {
    const d = new Date();
    return d.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
  }, []);

  // Things I Learned & Active Recall archive count
  const learnedItems = state.learnedItems || [];
  const isWideDesktop = state.themePersonalization?.desktopLayoutMode === 'wide';

  if (isHydrating) {
    return (
      <section
        aria-label="Loading today"
        className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-2"
      >
        <div className="text-sm font-medium text-[var(--text)]">Loading your day...</div>
        <div className="text-xs text-[var(--text-2)]">
          Restoring your local systems, time blocks, and daily practices.
        </div>
      </section>
    );
  }

  if (commandResult.error || !commandResult.model) {
    return (
      <section
        role="alert"
        aria-label="Schedule recovery"
        className="rounded-xl bg-[var(--surface)] border border-[var(--warn)]/50 p-5 flex flex-col gap-3"
      >
        <div>
          <h2 className="text-base font-medium text-[var(--text)]">Could not load today&apos;s plan</h2>
          <p className="text-xs text-[var(--text-2)] mt-1">
            {commandResult.error || 'Local schedule data needs a quick refresh.'}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setRetryNonce(n => n + 1)}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
          >
            Retry
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('settings')}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
          >
            Open Backups &amp; Settings
          </button>
        </div>
      </section>
    );
  }

  const commandModel = commandResult.model;
  const { todayLayers, nowBlock, nextBlock, plannedBlocks, completedBlocks, quickStats } = commandModel;
  const primaryBlock = commandModel.primaryBlock;
  const remainingRecoveryBlocks = commandModel.recoveryBlocks.filter(
    r => r.block.id !== nowBlock?.block.id && r.block.id !== nextBlock?.block.id &&
      (commandModel.scheduleStatus !== 'recovery_only' || r.block.id !== primaryBlock?.block.id)
  );

  return (
    <div className="flex flex-col gap-4 pb-12">
      {/* Unified Low-Energy / Minimum Viable Day (MVD) Active Banner — zero duplicate banners */}
      {isMvdOrLowEnergy && (
        <div
          role="status"
          className="px-3.5 py-2.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/35 flex items-center justify-between gap-3"
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <Shield className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75] shrink-0" />
            <div className="min-w-0">
              <div className="text-xs font-medium text-[var(--ember-text)] truncate">
                Low-Energy / Minimum Viable Day · Essential items only
              </div>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-medium shrink-0 transition-opacity hover:opacity-90 whitespace-nowrap"
          >
            Exit MVD
          </button>
        </div>
      )}

      {/* Responsive 1-col Mobile / Phone-mode, 2-col Wide Desktop Grid */}
      <div className={isWideDesktop ? 'grid grid-cols-1 lg:grid-cols-12 lg:items-start gap-4' : 'flex flex-col gap-4'}>
        {/* Left / Top Column: State Context + Primary Focal Life System Hero */}
        <div className={isWideDesktop ? 'lg:col-span-7 flex flex-col gap-4' : 'flex flex-col gap-4'}>
          {/* 1. Daily Greeting & Real-Life State Context */}
          <section aria-label="Daily greeting" className="relative overflow-hidden rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 sm:p-5 transition-colors">
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2 mb-1 flex-wrap text-xs">
                  <span className="font-medium text-[var(--ember-text)] flex items-center gap-1 whitespace-nowrap">
                    <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>{formattedTodayDate}</span>
                  </span>
                  <span aria-hidden="true" className="hidden sm:inline text-[var(--text-3)]">·</span>
                  <span className="text-[var(--text-2)] truncate">
                    {greeting} · Lv.{level} {rankTitle}
                  </span>
                </div>
                <h2 className="text-lg sm:text-xl font-semibold text-[var(--text)] tracking-tight leading-tight [text-wrap:balance]">
                  {todayLayers.stateHeadline}
                </h2>
                <p className="text-xs sm:text-sm text-[var(--text-2)] mt-0.5 leading-snug">
                  {todayLayers.stateSubcopy}
                </p>
              </div>

              {/* Compact Streak Counter */}
              <div className="px-2.5 sm:px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center gap-1.5 text-xs font-medium text-[var(--ember-text)] shrink-0 tabular-nums">
                <Flame className="w-4 h-4 stroke-[1.75] text-[var(--ember)]" />
                <span>{state.dailyThreeStreak.cur}d</span>
              </div>
            </div>
          </section>

          {/* LAYER 1 (HERO): Today's Primary Life System OR Calm Empty State */}
          {todayLayers.layer1.system ? (
            <TodaysSystemCard
              condition={systemCondition}
              onConditionChange={setSystemCondition}
              onOpenSystemsTab={() => {
                soundManager.playChime('click');
                setActiveTab('systems');
              }}
              onLogFriction={(systemId, systemName) => {
                soundManager.playChime('click');
                setFrictionTarget({
                  taskId: systemId,
                  taskTitle: systemName,
                });
                setIsFrictionModalOpen(true);
              }}
            />
          ) : (
            <section
              aria-label="Set up your first Life System"
              className="glass-card rounded-xl border border-[var(--line)] bg-[var(--surface)] p-5 flex flex-col gap-3"
            >
              <div className="flex items-start gap-3">
                <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] text-[var(--primary)] border border-[var(--line)] flex items-center justify-center shrink-0">
                  <SlidersHorizontal className="w-5 h-5 stroke-[1.75]" />
                </div>
                <div className="min-w-0 flex-1">
                  <span className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                    Life Systems
                  </span>
                  <h3 className="text-base font-semibold text-[var(--text)] mt-0.5">
                    Start with one repeatable Life System
                  </h3>
                  <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
                    Define a minimum action for hard days, a standard action, and a recovery path, then link your existing practices or reminders.
                  </p>
                </div>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('systems');
                  }}
                  className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium flex items-center gap-2 hover:opacity-95 transition-opacity whitespace-nowrap"
                >
                  <Plus className="w-4 h-4 stroke-[1.75]" />
                  <span>Set up first system</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    openQuickAdd('timeblock');
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] transition-colors whitespace-nowrap"
                >
                  Add quick block
                </button>
              </div>
            </section>
          )}
        </div>

        {/* Right / Lower Column: Immediate Context + Quick Access + Progressive Disclosure */}
        <div className={isWideDesktop ? 'lg:col-span-5 flex flex-col gap-4' : 'flex flex-col gap-4'}>
          {/* 2. LAYER 2: TODAY SCHEDULE & IMMEDIATE CONTEXT (Now -> Next -> Planned -> Completed) */}
          <section aria-label="Immediate Context and Today Schedule" className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between px-1 gap-2">
              <div className="flex items-center gap-2 min-w-0">
                <Clock className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider truncate">
                  Immediate Context
                </span>
              </div>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('timeblocking');
                }}
                className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline flex items-center gap-0.5 shrink-0 whitespace-nowrap"
              >
                <span>Agenda View</span>
                <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
              </button>
            </div>

            {/* 2A. HAPPENING NOW */}
            {nowBlock && (
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ember)]/45 flex flex-col gap-2.5">
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-[11px] font-medium tabular-nums flex-wrap">
                    <span className="text-[var(--ember-text)] uppercase tracking-wider">Happening now</span>
                    <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                    <span className="font-mono text-[var(--text)]">{nowBlock.derived.timeRangeLabel}</span>
                    <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                    <span className="text-[var(--text-2)]">{nowBlock.derived.durationMinutes} min</span>
                  </div>
                  <div className="text-sm font-medium text-[var(--text)] break-words mt-1">
                    {nowBlock.block.title}
                  </div>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                  <button
                    type="button"
                    onClick={() => handlePauseTodayBlock(nowBlock.block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 whitespace-nowrap transition-colors"
                  >
                    <Pause className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Pause</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleBlockComplete(nowBlock.block)}
                    aria-label={`Mark ${nowBlock.block.title} completed`}
                    className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center gap-1.5 whitespace-nowrap transition-opacity"
                  >
                    <Check className="w-3.5 h-3.5 stroke-[2]" />
                    <span>Complete</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setFrictionTarget({
                        taskId: nowBlock.block.id,
                        taskTitle: nowBlock.block.title,
                        scheduledTime: nowBlock.block.scheduledTime,
                      });
                      setIsFrictionModalOpen(true);
                    }}
                    aria-label={`Log friction for ${nowBlock.block.title}`}
                    title="Log friction"
                    className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--warn)] text-[var(--text-2)] hover:text-[var(--warn)] flex items-center justify-center transition-colors ml-auto"
                  >
                    <AlertTriangle className="w-4 h-4 stroke-[1.75]" />
                  </button>
                </div>
              </div>
            )}

            {/* 2B. UP NEXT */}
            {nextBlock && (
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-[11px] font-medium tabular-nums flex-wrap">
                    <span className="text-[var(--text-2)] uppercase tracking-wider">Next</span>
                    <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                    <span className="font-mono text-[var(--text)]">{nextBlock.derived.timeRangeLabel}</span>
                    <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                    <span className="text-[var(--text-2)]">{nextBlock.derived.durationMinutes} min</span>
                  </div>
                  <div className="text-sm font-medium text-[var(--text)] break-words mt-1">
                    {nextBlock.block.title}
                  </div>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                  <button
                    type="button"
                    onClick={() => handleStartOrResumeBlock(nextBlock.block, nextBlock.derived.isPaused)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 whitespace-nowrap transition-colors"
                  >
                    <Play className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>{nextBlock.derived.isPaused ? 'Resume' : 'Start'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleBlockComplete(nextBlock.block)}
                    aria-label={`Mark ${nextBlock.block.title} completed`}
                    className={`min-h-[44px] px-3.5 py-2 rounded-lg text-xs font-medium flex items-center gap-1.5 whitespace-nowrap transition-opacity ${
                      nowBlock
                        ? 'bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
                        : 'bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90'
                    }`}
                  >
                    <Check className="w-3.5 h-3.5 stroke-[2]" />
                    <span>Complete</span>
                  </button>
                  {!nowBlock && (
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setFrictionTarget({
                          taskId: nextBlock.block.id,
                          taskTitle: nextBlock.block.title,
                          scheduledTime: nextBlock.block.scheduledTime,
                        });
                        setIsFrictionModalOpen(true);
                      }}
                      aria-label={`Log friction for ${nextBlock.block.title}`}
                      title="Log friction"
                      className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--warn)] text-[var(--text-2)] hover:text-[var(--warn)] flex items-center justify-center transition-colors ml-auto"
                    >
                      <AlertTriangle className="w-4 h-4 stroke-[1.75]" />
                    </button>
                  )}
                </div>
              </div>
            )}

            {/* 2C. RECOVERY / UNSCHEDULED / ALL DONE / EMPTY STATES */}
            {commandModel.scheduleStatus === 'recovery_only' && primaryBlock && (
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)]/40 flex flex-col gap-2.5">
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-[11px] font-medium tabular-nums flex-wrap">
                    <span className="text-[var(--warn)]">{primaryBlock.derived.stateLabel}</span>
                    <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                    <span className="font-mono text-[var(--text-2)]">{primaryBlock.derived.timeRangeLabel}</span>
                    {commandModel.recoveryBlocks.length > 1 && (
                      <>
                        <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                        <span className="text-[var(--text-2)]">+{commandModel.recoveryBlocks.length - 1} more</span>
                      </>
                    )}
                  </div>
                  <div className="text-sm font-medium text-[var(--text)] break-words mt-1">
                    {primaryBlock.block.title}
                  </div>
                </div>
                <div className="flex items-center gap-2 flex-wrap">
                  <button
                    type="button"
                    onClick={() => handleRecover15mBlock(primaryBlock.block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium flex items-center gap-1.5 whitespace-nowrap"
                  >
                    <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>15m Recover</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleScheduleNextFree(primaryBlock.block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] whitespace-nowrap"
                  >
                    Next open slot
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleBlockComplete(primaryBlock.block)}
                    aria-label={`Mark ${primaryBlock.block.title} completed`}
                    className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--ok)] text-[var(--text-2)] hover:text-[var(--ok)] flex items-center justify-center ml-auto"
                  >
                    <Check className="w-4 h-4 stroke-[1.75]" />
                  </button>
                </div>
              </div>
            )}

            {commandModel.scheduleStatus === 'all_done' && (
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/35 flex items-center justify-between gap-3">
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--ok)] tabular-nums">
                    All {commandModel.completedBlocksCount} block{commandModel.completedBlocksCount === 1 ? '' : 's'} complete today
                  </div>
                  <div className="text-[11px] text-[var(--text-2)] mt-0.5">
                    Schedule clear — rest or add an optional block.
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('timeblocking');
                  }}
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] shrink-0 whitespace-nowrap"
                >
                  Review
                </button>
              </div>
            )}

            {commandModel.scheduleStatus === 'empty' && (
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex items-center justify-between gap-3">
                <div className="text-xs text-[var(--text-2)]">
                  No time blocks scheduled for today.
                </div>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    openQuickAdd('timeblock');
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] hover:opacity-95 text-[var(--on-primary)] text-xs font-medium shrink-0 transition-opacity whitespace-nowrap"
                >
                  Plan a block
                </button>
              </div>
            )}

            {/* 2D. PLANNED TODAY (Remaining scheduled blocks + Recovery + Unscheduled queue) */}
            {(plannedBlocks.length > 0 || remainingRecoveryBlocks.length > 0 || commandModel.unscheduledBlocks.length > 0) && (
              <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2">
                <div className="flex items-center justify-between text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider px-0.5">
                  <span>Planned today</span>
                  <span className="tabular-nums font-mono">
                    {plannedBlocks.length + remainingRecoveryBlocks.length + commandModel.unscheduledBlocks.length}
                  </span>
                </div>

                {plannedBlocks.slice(0, isMvdOrLowEnergy ? 2 : 3).map(entry => (
                  <div
                    key={entry.block.id}
                    className="flex items-center justify-between gap-2.5 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                        {entry.derived.timeRangeLabel} · {entry.derived.durationMinutes}m
                      </div>
                      <div className="text-xs font-medium text-[var(--text)] truncate">
                        {entry.block.title}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleToggleBlockComplete(entry.block)}
                      aria-label={`Mark ${entry.block.title} completed`}
                      className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--ok)] text-[var(--text-2)] hover:text-[var(--ok)] flex items-center justify-center shrink-0 transition-colors"
                    >
                      <Check className="w-4 h-4 stroke-[1.75]" />
                    </button>
                  </div>
                ))}

                {plannedBlocks.length > (isMvdOrLowEnergy ? 2 : 3) && (
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setActiveTab('timeblocking');
                    }}
                    className="min-h-[44px] text-left px-1 text-xs font-medium text-[var(--primary)] hover:underline"
                  >
                    See {plannedBlocks.length - (isMvdOrLowEnergy ? 2 : 3)} more planned block
                    {plannedBlocks.length - (isMvdOrLowEnergy ? 2 : 3) > 1 ? 's' : ''} in Agenda
                  </button>
                )}

                {remainingRecoveryBlocks[0] && (
                  <div className="flex items-center justify-between gap-2 text-xs px-1">
                    <div className="min-w-0 flex-1 truncate">
                      <span className="text-[var(--warn)] font-medium">Recovery · </span>
                      <span className="text-[var(--text)]">{remainingRecoveryBlocks[0].block.title}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleRecover15mBlock(remainingRecoveryBlocks[0].block)}
                      className="min-h-[44px] px-2.5 text-xs font-medium text-[var(--ember-text)] hover:underline shrink-0 whitespace-nowrap"
                    >
                      15m Recover
                    </button>
                  </div>
                )}

                {commandModel.unscheduledBlocks.length > 0 && (
                  <div className="flex items-center justify-between gap-3 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-dashed border-[var(--line)]">
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-medium text-[var(--text)] truncate">
                        {commandModel.unscheduledBlocks[0]?.block.title}
                      </div>
                      <div className="text-[11px] text-[var(--text-2)] tabular-nums">
                        {commandModel.unscheduledBlocks.length} unscheduled ready
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        const first = commandModel.unscheduledBlocks[0]?.block;
                        if (first) handleScheduleNextFree(first);
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] shrink-0 whitespace-nowrap"
                    >
                      Schedule next slot
                    </button>
                  </div>
                )}
              </div>
            )}

            {/* 2E. COMPLETED TODAY */}
            {completedBlocks.length > 0 && commandModel.scheduleStatus !== 'all_done' && (
              <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2">
                <button
                  type="button"
                  aria-expanded={showCompletedToday}
                  onClick={() => {
                    soundManager.playChime('click');
                    setShowCompletedToday(prev => !prev);
                  }}
                  className="min-h-[44px] w-full flex items-center justify-between gap-2 px-1 text-left"
                >
                  <span className="text-xs font-medium text-[var(--ok)] tabular-nums">
                    Completed today · {completedBlocks.length} done
                  </span>
                  <span className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1 shrink-0">
                    <span>{showCompletedToday ? 'Hide' : 'Show'}</span>
                    {showCompletedToday ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
                  </span>
                </button>

                {showCompletedToday && (
                  <div className="flex flex-col gap-1.5">
                    {completedBlocks.map(entry => (
                      <div
                        key={entry.block.id}
                        className="flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                      >
                        <span className="text-xs text-[var(--text-2)] line-through truncate">
                          {entry.block.title}
                        </span>
                        <button
                          type="button"
                          onClick={() => handleToggleBlockComplete(entry.block)}
                          aria-label={`Reopen ${entry.block.title}`}
                          className="min-h-[44px] px-2.5 text-xs font-medium text-[var(--primary)] hover:underline shrink-0"
                        >
                          Reopen
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* 2B. Due Feynman Active Recall Card */}
            {todayLayers.layer2.dueRecall ? (
              <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0 flex-1">
                  <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center shrink-0">
                    <Brain className="w-4 h-4 stroke-[1.75]" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-[11px] font-mono uppercase tracking-wider text-[var(--text-2)] flex items-center gap-1.5 tabular-nums">
                      <span>Recall due</span>
                      <span aria-hidden="true">·</span>
                      <span>{todayLayers.layer2.dueRecallCount} item{todayLayers.layer2.dueRecallCount > 1 ? 's' : ''}</span>
                    </div>
                    <div className="text-xs font-medium text-[var(--text)] truncate mt-0.5">
                      {todayLayers.layer2.dueRecall.title}
                    </div>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('learn');
                  }}
                  aria-label={`Review ${todayLayers.layer2.dueRecall.title} in Feynman Recall`}
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium shrink-0 flex items-center gap-1 hover:opacity-95 transition-opacity whitespace-nowrap"
                >
                  <span>Review</span>
                  <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
                </button>
              </div>
            ) : null}

            {/* 2C. Next Real Reminder or Alarm Reference (Read-Only) */}
            {(todayLayers.layer2.nextReminderRef || nextReminder) && (() => {
              const refTitle = todayLayers.layer2.nextReminderRef?.title || nextReminder?.title || '';
              const refTime = todayLayers.layer2.nextReminderRef?.timeLabel || nextReminder?.dueTimeLabel || 'Scheduled';
              return (
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsReminderModalOpen(true);
                  }}
                  aria-label={`Open reminder ${refTitle}`}
                  className="w-full min-h-[44px] text-left pt-2 border-t border-[var(--line)] transition-colors flex items-center justify-between gap-3 group"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="w-8 h-8 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                      <Bell className="w-4 h-4 stroke-[1.75]" />
                    </div>
                    <div className="min-w-0">
                      <div className="text-[11px] font-mono text-[var(--ember-text)] uppercase tabular-nums">
                        Next Cue · {refTime}
                      </div>
                      <div className="text-xs font-medium text-[var(--text)] truncate group-hover:underline">
                        {refTitle}
                      </div>
                    </div>
                  </div>
                  <ChevronRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                </button>
              );
            })()}
          </section>

          {/* 3. LAYER 3: Quick Access to Core Workflows (with live tabular counts) */}
          <nav aria-label="Quick action shortcuts" className="flex flex-col gap-1.5 px-1">
            <span className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Quick Access
            </span>
            <div className={`grid ${isWideDesktop ? 'grid-cols-3' : 'grid-cols-3 sm:grid-cols-6'} gap-2 py-1`}>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('systems');
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <Settings2 className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Systems</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {quickStats.activeSystems} active
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('timeblocking');
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <Clock className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Time Block</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {quickStats.openBlocks} open
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('learn');
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <Brain className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Recall</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {quickStats.dueRecall} due
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('mindmap');
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <Compass className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Mind Map</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {quickStats.mindMapNodes} nodes
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('reflect');
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <BookOpen className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Journal Hub</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {createPrivacyRedactedHomeSummary(
                      buildHydratedJournalEntries(state?.jr || [], loadJournalHubStore()),
                      today
                    ).todayCount}{' '}
                    today
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsReminderModalOpen(true);
                }}
                className="min-h-[52px] px-2.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center gap-2 min-w-0 transition-colors text-left"
              >
                <Bell className="w-4 h-4 stroke-[1.75] text-[var(--text)] shrink-0" />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium text-[var(--text)] truncate">Alerts</div>
                  <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                    {quickStats.pendingAlerts} active
                  </div>
                </div>
              </button>
            </div>
          </nav>

          {/* 3B. Declarative Plugin Today Quick-Action Slot */}
          {(() => {
            return (
              <section
                aria-label="Plugins and visual builder slot"
                className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
              >
                <div className="flex items-center justify-between px-1 gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    <Puzzle className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                    <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider truncate tabular-nums">
                      Plugins &amp; Builder ({todayPlugins.length})
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setActiveTab('plugins');
                    }}
                    className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline shrink-0 whitespace-nowrap"
                  >
                    Manage Plugins
                  </button>
                </div>

                {todayPlugins.length === 0 ? (
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setActiveTab('plugins');
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
                    >
                      Load .bloomplugin
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setActiveTab('plugin_editor');
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
                    >
                      Visual Builder
                    </button>
                  </div>
                ) : (
                  <div className="flex flex-col gap-3">
                    {todayPlugins.map(({ record, renderResult }) => (
                      <div key={record.pluginId} className="space-y-2">
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-semibold text-[var(--ember-text)] tabular-nums truncate">
                            {record.displayName} · v{record.activeVersion}
                          </span>
                          <button
                            type="button"
                            onClick={() => {
                              setActivePluginId(record.pluginId);
                              setActiveTab('plugin_detail');
                            }}
                            className="min-h-[44px] px-2.5 text-xs font-medium text-[var(--primary)] hover:underline shrink-0"
                          >
                            Open Full
                          </button>
                        </div>
                        <PluginDeclarativeRenderer
                          pluginId={record.pluginId}
                          renderResult={renderResult}
                          compact={true}
                          onExecuteAction={(nodeId, inputs, options) => {
                            const res = runAndCommitPluginAction({
                              store: pluginStore,
                              pluginId: record.pluginId,
                              nodeId,
                              formInputs: inputs,
                              targetRecordId: options?.targetRecordId,
                              confirmed: options?.confirmed,
                              cancelled: options?.cancelled,
                            });
                            notifyPluginsChanged();
                            soundManager.playChime(res.ok ? 'success' : 'click');
                            showToast(res.reason);
                          }}
                        />
                      </div>
                    ))}
                  </div>
                )}
              </section>
            );
          })()}

          {/* 3C. Phase 6 Tier-3 Error-Isolated Contribution Slots & Federated Search */}
          <IsolatedPluginSlotSection slotId="home.card" />
          <IsolatedPluginSlotSection slotId="quick.action" compact={true} />
          <FederatedPluginSearchBar />

          {/* 4. COLLAPSIBLE SECONDARY TOOLS ("More for today") — keeps Today calm on phone */}
          <section aria-label="Additional daily checklists and planning" className="flex flex-col gap-3">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setShowMoreToday(prev => !prev);
              }}
              aria-expanded={showMoreToday}
              className="min-h-[48px] w-full px-4 py-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-between gap-3 text-left transition-colors"
            >
              <div className="min-w-0 flex-1">
                <div className="text-xs font-medium text-[var(--text)]">
                  More for today
                </div>
                <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5 tabular-nums">
                  Practices {completedHabitsCount}/{visibleHabits.length} · Horizons {futureHorizonPlans.length} · Growth &amp; Ritual
                </div>
              </div>
              <span className="text-xs font-medium text-[var(--primary)] flex items-center gap-1 shrink-0 whitespace-nowrap">
                <span>{showMoreToday ? 'Hide' : 'Open'}</span>
                {showMoreToday ? <ChevronDown className="w-4 h-4 stroke-[1.75]" /> : <ChevronRight className="w-4 h-4 stroke-[1.75]" />}
              </span>
            </button>

        {showMoreToday && (
          <div className="flex flex-col gap-4">
            {/* Future Horizons & Upcoming Plans */}
            <section aria-label="Future horizons and advance plans" className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
              <div className="flex items-center justify-between mb-3 px-1 gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <Compass className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                  <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider tabular-nums">
                    Future Horizons ({futureHorizonPlans.length})
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setHorizonToEdit(null);
                    setIsHorizonModalOpen(true);
                  }}
                  className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1 transition-colors"
                >
                  <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Plan Horizon</span>
                </button>
              </div>

              {futureHorizonPlans.length === 0 ? (
                <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex items-center justify-between gap-3 flex-wrap">
                  <div className="text-xs text-[var(--text-2)]">
                    Plan trips, study milestones, or walks with advance reminders.
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setHorizonToEdit(null);
                      setIsHorizonModalOpen(true);
                    }}
                    className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium shrink-0"
                  >
                    Create plan
                  </button>
                </div>
              ) : (
                <div className="flex flex-col gap-2.5">
                  {futureHorizonPlans.map(plan => {
                    const targetDate = parseLocalDateTime(plan.startDate, plan.startTime || '09:00');
                    const diffDays = Math.ceil((targetDate.getTime() - Date.now()) / 86400000);
                    const enabledOffsets = (plan.advanceReminders || []).filter(o => o.enabled);

                    return (
                      <div
                        key={plan.id}
                        className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="flex items-start gap-2.5 min-w-0 flex-1">
                            <div className="w-10 h-10 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0 overflow-hidden">
                              <EntityIcon icon={plan.customLogoUrl || 'compass'} alt={plan.title} sizeClass="w-10 h-10" textClass="text-lg" />
                            </div>
                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-2 flex-wrap">
                                <h4 className="text-xs sm:text-sm font-medium text-[var(--text)] truncate">
                                  {plan.title}
                                </h4>
                                <span className="text-[11px] font-mono font-medium text-[var(--ember-text)] tabular-nums">
                                  {diffDays > 0 ? `In ${diffDays}d` : diffDays === 0 ? 'Today' : `${Math.abs(diffDays)}d ago`}
                                </span>
                              </div>
                              <div className="flex items-center gap-2 text-[11px] text-[var(--text-2)] mt-0.5 flex-wrap tabular-nums">
                                <span className="flex items-center gap-1">
                                  <Calendar className="w-3 h-3 stroke-[1.75]" />
                                  <span>
                                    {plan.startDate}
                                    {plan.isRange && plan.endDate ? ` → ${plan.endDate}` : ''}
                                    {plan.startTime ? ` @ ${plan.startTime}` : ''}
                                  </span>
                                </span>
                                {plan.location && (
                                  <span className="flex items-center gap-1">
                                    <MapPin className="w-3 h-3 stroke-[1.75]" />
                                    <span>{plan.location}</span>
                                  </span>
                                )}
                              </div>
                            </div>
                          </div>

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              type="button"
                              onClick={() => {
                                soundManager.playChime('click');
                                setHorizonToEdit(plan);
                                setIsHorizonModalOpen(true);
                              }}
                              aria-label={`Edit ${plan.title}`}
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                            >
                              <Edit3 className="w-4 h-4 stroke-[1.75]" />
                            </button>
                            {confirmDeleteHorizonId === plan.id ? (
                              <div className="flex items-center gap-1">
                                <button
                                  type="button"
                                  onClick={() => {
                                    deleteFutureHorizonPlan(plan.id);
                                    setConfirmDeleteHorizonId(null);
                                  }}
                                  aria-label={`Confirm delete ${plan.title}`}
                                  className="min-h-[44px] px-3 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-medium flex items-center justify-center"
                                >
                                  Confirm
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setConfirmDeleteHorizonId(null)}
                                  className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center justify-center"
                                >
                                  Cancel
                                </button>
                              </div>
                            ) : (
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteHorizonId(plan.id)}
                                aria-label={`Delete ${plan.title}`}
                                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                              >
                                <Trash2 className="w-4 h-4 stroke-[1.75]" />
                              </button>
                            )}
                          </div>
                        </div>

                        {enabledOffsets.length > 0 && (
                          <div className="flex items-center gap-1.5 flex-wrap">
                            {enabledOffsets.map(o => (
                              <span
                                key={o.id}
                                className={`text-[11px] font-medium inline-flex items-center gap-1 ${
                                  o.intensity === 'hard'
                                    ? 'text-[var(--danger)]'
                                    : 'text-[var(--text-2)]'
                                }`}
                              >
                                <Bell className="w-3 h-3 stroke-[1.75]" />
                                <span>{formatOffsetLabel(o.offsetValue, o.offsetUnit)}</span>
                              </span>
                            ))}
                          </div>
                        )}

                        {plan.checklistItems && plan.checklistItems.length > 0 && (
                          <div className="flex flex-col gap-1 pt-1.5 border-t border-[var(--line)]">
                            {plan.checklistItems.map(item => (
                              <label key={item.id} className="min-h-[44px] flex items-center gap-2 text-xs cursor-pointer">
                                <input
                                  type="checkbox"
                                  checked={item.completed}
                                  onChange={() => toggleHorizonChecklistItem(plan.id, item.id)}
                                  className="w-4 h-4 rounded accent-[var(--primary)]"
                                />
                                <span className={item.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}>
                                  {item.text}
                                </span>
                              </label>
                            ))}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </section>

            {/* Today's Practices Checklist */}
            <section aria-label="Today's practices checklist" className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
              <div className="flex items-center justify-between mb-3 px-1 gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Today's Practices
                  </span>
                  <span className="text-xs font-mono font-medium text-[var(--ember-text)] tabular-nums">
                    {completedHabitsCount}/{visibleHabits.length}
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      openQuickAdd('habit');
                    }}
                    className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1 transition-colors"
                  >
                    <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Add</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setIsHabitsExpanded(prev => !prev);
                    }}
                    className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline flex items-center gap-0.5"
                  >
                    <span>{isHabitsExpanded ? 'Collapse' : `See All (${visibleHabits.length})`}</span>
                    {isHabitsExpanded ? <ChevronDown className="w-3.5 h-3.5 stroke-[1.75]" /> : <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />}
                  </button>
                </div>
              </div>

              <div className="flex flex-col gap-2">
                {visibleHabits.length === 0 ? (
                  <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex items-center justify-between gap-3 flex-wrap">
                    <div className="text-xs text-[var(--text-2)]">
                      {isMvdOrLowEnergy && allHabits.length > 0
                        ? 'No practices marked essential for Low-Energy / MVD yet.'
                        : 'No daily practices in your checklist yet.'}
                    </div>
                    {isMvdOrLowEnergy && allHabits.length > 0 ? (
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          toggleMvdMode();
                        }}
                        className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] shrink-0"
                      >
                        Show all practices
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          openQuickAdd('habit');
                        }}
                        className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium shrink-0"
                      >
                        Add practice
                      </button>
                    )}
                  </div>
                ) : (
                  (isHabitsExpanded ? visibleHabits : visibleHabits.slice(0, 4)).map(habit => {
                    const checked = isHabitChecked(habit.id);
                    const count = getHabitCount(habit.id);

                    return (
                      <div
                        key={habit.id}
                        className={`flex items-center justify-between p-3 rounded-xl border transition-colors ${
                          checked
                            ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/40'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0 pr-2">
                          <span className="shrink-0">
                            <EntityIcon icon={habit.e} sizeClass="w-7 h-7" textClass="text-lg" />
                          </span>
                          <div className="min-w-0 flex-1">
                            <div
                              className={`text-xs font-medium break-words leading-snug transition-colors ${
                                checked ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'
                              }`}
                            >
                              {habit.n}
                            </div>
                            {habit.ifThenAnchor && (
                              <div className="text-[11px] text-[var(--text-2)] break-words leading-tight mt-0.5">
                                Cue: {habit.ifThenAnchor}
                              </div>
                            )}
                          </div>
                        </div>

                        {habit.k === 'count' ? (
                          <div className="flex items-center gap-1.5 shrink-0">
                            <button
                              type="button"
                              onClick={() => incrementCountHabit(habit.id, -1)}
                              aria-label={`Decrease count for ${habit.n}`}
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                            >
                              <Minus className="w-4 h-4 stroke-[1.75]" />
                            </button>
                            <span className="w-8 text-center text-xs font-mono font-medium text-[var(--text)] tabular-nums">
                              {count}/{habit.g}
                            </span>
                            <button
                              type="button"
                              onClick={() => incrementCountHabit(habit.id, 1)}
                              aria-label={`Increase count for ${habit.n}`}
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center"
                            >
                              <Plus className="w-4 h-4 stroke-[1.75]" />
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            onClick={() => {
                              soundManager.playChime('success');
                              toggleHabit(habit.id);
                            }}
                            aria-label={checked ? `Uncheck ${habit.n}` : `Check ${habit.n}`}
                            className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg flex items-center justify-center transition-colors ${
                              checked
                                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                : 'bg-[var(--surface)] border border-[var(--line)] text-transparent hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Check className={`w-5 h-5 stroke-[2] ${checked ? 'text-[var(--on-primary)]' : 'opacity-0'}`} />
                          </button>
                        )}
                      </div>
                    );
                  })
                )}
              </div>

              <div className="mt-3 pt-2.5 border-t border-[var(--line)] flex items-center justify-between text-xs gap-2">
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  {completedHabitsCount} of {visibleHabits.length} completed ({habitsPercent}%)
                </span>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsEditChecklistOpen(true);
                  }}
                  className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline flex items-center gap-1"
                >
                  <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Customize List</span>
                </button>
              </div>
            </section>

            {/* Growth Snapshot */}
            <section aria-label="Growth snapshot and pillar balance" className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
              <div className="flex items-center justify-between mb-3 px-1">
                <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
                  Growth Snapshot
                </span>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('growth');
                  }}
                  className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline flex items-center gap-0.5"
                >
                  <span>See All</span>
                  <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
                </button>
              </div>

              {pillarProgressList.length === 0 ? (
                <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-xs text-[var(--text-2)]">
                  No active pillars yet — open Life Systems to configure your domains.
                </div>
              ) : (
                <div className="flex flex-col gap-3">
                  {pillarProgressList.slice(0, 3).map(item => (
                    <button
                      key={item.pillar.id}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        togglePillar(item.pillar.id);
                      }}
                      className="flex flex-col gap-1.5 text-left min-h-[44px] justify-center"
                    >
                      <div className="flex items-center justify-between text-xs w-full">
                        <div className="flex items-center gap-2">
                          <EntityIcon icon={item.pillar.e} sizeClass="w-5 h-5" textClass="text-base" />
                          <span className="font-medium text-[var(--text)]">
                            {item.pillar.n}
                          </span>
                        </div>
                        <span className="font-mono font-medium text-[var(--text-2)] tabular-nums">
                          {item.percent}%
                        </span>
                      </div>
                      <div className="w-full h-1.5 rounded-full bg-[var(--surface-sunken)] overflow-hidden">
                        <div
                          className="h-full rounded-full transition-all duration-500 ease-out"
                          style={{
                            width: `${item.percent}%`,
                            backgroundColor: item.color
                          }}
                        />
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </section>

            {/* Quiet Wisdom Deck Shortcut (no duplicate recall card on Today) */}
            {learnedItems.length > 0 && (
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('things_learned');
                }}
                className="min-h-[48px] w-full px-4 py-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-between gap-3 text-left transition-colors"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <BookOpen className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                  <span className="text-xs font-medium text-[var(--text)] truncate">
                    Open Wisdom Archive ({learnedItems.length} saved notes)
                  </span>
                </div>
                <ChevronRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
              </button>
            )}

            {/* Progression Lab Active Targets Widget */}
            <TodayProgressCard />

            {/* Restrained Routine Launcher */}
            <button
              type="button"
              onClick={handleStartPrimaryAction}
              className="w-full py-3.5 px-4 min-h-[48px] rounded-xl bg-[var(--primary)] hover:opacity-95 text-[var(--on-primary)] text-sm font-medium flex items-center justify-center gap-2 transition-opacity"
            >
              <Play className="w-4 h-4 fill-current" />
              <span>Start routine flow (+30 XP)</span>
            </button>
          </div>
        )}
          </section>
        </div>
      </div>

      {/* Modals mounted conditionally */}
      {activeRoutine && (
        <RoutinePlayerModal
          isOpen={true}
          routine={activeRoutine}
          onClose={() => setActiveRoutine(null)}
          onComplete={handleRoutineCompleted}
        />
      )}

      {isBreathOpen && (
        <BreathPacerModal isOpen={true} onClose={() => setIsBreathOpen(false)} />
      )}

      {/* Edit Daily Checklist Modal */}
      <EditDailyChecklistModal
        isOpen={isEditChecklistOpen}
        onClose={() => setIsEditChecklistOpen(false)}
      />

      {/* Friction & Compassion Log Modal */}
      <FrictionLogModal
        isOpen={isFrictionModalOpen}
        onClose={() => setIsFrictionModalOpen(false)}
        taskId={frictionTarget.taskId}
        taskTitle={frictionTarget.taskTitle}
        scheduledTime={frictionTarget.scheduledTime}
      />

      {/* Future Horizon Planning Modal */}
      <FutureHorizonPlanningModal
        isOpen={isHorizonModalOpen}
        planToEdit={horizonToEdit}
        onClose={() => {
          setIsHorizonModalOpen(false);
          setHorizonToEdit(null);
        }}
      />
    </div>
  );
};


