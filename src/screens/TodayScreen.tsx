import React, { useState, useMemo } from 'react';
import { useApp } from '../context/AppContext';
import { DateUtils } from '../utils/dateUtils';
import {
  Check,
  Flame,
  Sparkles,
  ChevronRight,
  ChevronDown,
  Play,
  Plus,
  Minus,
  ArrowRight,
  Edit3,
  Settings2,
  Clock,
  Target,
  Bell,
  BookOpen,
  Dumbbell,
  Compass,
  AlertTriangle,
  Calendar,
  CheckCircle2,
  Brain,
  Lightbulb,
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
import { RoutineFlow, ConnectedTimeBlock, FutureHorizonPlan } from '../types';
import { getTodayFocusSummary } from '../utils/crossScreenSyncEngine';
import { parseTimeMinutes, loadTimeBlockingState } from '../utils/timeBlockingEngine';
import { timeBlockTaskToConnectedTimeBlock } from '../services/relationshipEngine';
import { FrictionLogModal } from '../components/habits/FrictionLogModal';
import { FutureHorizonPlanningModal } from '../components/planning/FutureHorizonPlanningModal';
import { EntityIcon } from '../components/common/EntityIcon';
import { parseLocalDateTime, formatOffsetLabel } from '../utils/horizonPlanningEngine';
import { TodaysSystemCard } from '../components/systems/TodaysSystemCard';
import { selectTodayLayers } from '../utils/betaViewModels';
import type { SystemConditionMode } from '../types/systems';


export const TodayScreen: React.FC = () => {
  const {
    state,
    level,
    currentXp,
    neededXp,
    rankTitle,
    toggleHabit,
    incrementCountHabit,
    togglePillar,
    toggleLowEnergy,
    mvdModeEnabled,
    toggleMvdMode,
    mvdEssentialTaskIds,
    awardXp,
    awardCoins,
    setActiveTab,
    showToast,
    activeReminders,
    setIsReminderModalOpen,
    setIsCopilotOpen,
    openQuickAdd,
    completeTimeBlock,
    futureHorizonPlans,
    deleteFutureHorizonPlan,
    toggleHorizonChecklistItem
  } = useApp();

  const [activeRoutine, setActiveRoutine] = useState<RoutineFlow | null>(null);
  const [isBreathOpen, setIsBreathOpen] = useState<boolean>(false);
  const [isEditChecklistOpen, setIsEditChecklistOpen] = useState<boolean>(false);
  const [isHabitsExpanded, setIsHabitsExpanded] = useState<boolean>(false);
  const [showMoreToday, setShowMoreToday] = useState<boolean>(false);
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


  const today = DateUtils.todayStr();

  // Active Pillars (Default and Custom)
  const activePillars = useMemo(() => {
    return state.nodes
      .filter(n => n.p === '0' && !n.isArchived)
      .sort((a, b) => {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        return (a.order ?? 0) - (b.order ?? 0);
      });
  }, [state.nodes]);

  // Dynamic progress calculation across all active pillars
  const pillarProgressList = useMemo(() => {
    const defaultColors: Record<string, string> = {
      learn: 'var(--cat-learn)',
      build: 'var(--cat-build)',
      body: 'var(--cat-body)',
      mind: 'var(--cat-mind)',
      care: 'var(--cat-care)',
      faith: 'var(--cat-faith)'
    };

    return activePillars.map(pillar => {
      const isDirectlyDone = state.ev.some(e => e.n === pillar.id && e.d === today);
      const subHabits = state.nodes.filter(n => n.p === pillar.id);
      let pct = 0;
      if (isDirectlyDone) {
        pct = 100;
      } else if (subHabits.length > 0) {
        const completedCount = subHabits.filter(h => state.ev.some(e => e.n === h.id && e.d === today)).length;
        pct = Math.round((completedCount / subHabits.length) * 100);
      }

      return {
        pillar,
        percent: pct,
        color: pillar.color || defaultColors[pillar.id] || 'var(--primary)'
      };
    });
  }, [activePillars, state.nodes, state.ev, today]);

  // Filtered habits list: check both MVD mode and low energy mode
  const allHabits = state.nodes.filter(n => n.p !== '0');
  const isMvdOrLowEnergy = mvdModeEnabled || state.lowEnergyMode;
  const essentialIds = mvdModeEnabled
    ? (mvdEssentialTaskIds && mvdEssentialTaskIds.length > 0 ? mvdEssentialTaskIds : state.lowEnergyEssentialIds)
    : state.lowEnergyEssentialIds;

  const visibleHabits = isMvdOrLowEnergy
    ? allHabits.filter(h => essentialIds.includes(h.id))
    : allHabits;

  const isHabitChecked = (id: string) => state.ev.some(e => e.n === id && e.d === today);
  const getHabitCount = (id: string) => {
    const ev = state.ev.find(e => e.n === id && e.d === today);
    return ev ? ev.c : 0;
  };

  const completedHabitsCount = visibleHabits.filter(h => isHabitChecked(h.id)).length;
  const habitsPercent = visibleHabits.length > 0 ? Math.round((completedHabitsCount / visibleHabits.length) * 100) : 0;

  // Select Today's Focus card habit:
  const uncheckedHabits = visibleHabits.filter(h => !isHabitChecked(h.id));
  const focusHabit = uncheckedHabits.length > 0 ? uncheckedHabits[0] : visibleHabits[0];
  const isFocusCompleted = focusHabit ? isHabitChecked(focusHabit.id) : false;

  // Schedule & Time-Blocking Focus Summary
  const todayScheduleSummary = useMemo(() => {
    return getTodayFocusSummary(state, today);
  }, [state, today]);

  // Today's 3-Layer Command Center View Model (synchronized with live condition mode)
  const nowMinutes = useMemo(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  }, [today, state.ev.length, state.timeBlocks?.length]);

  const todayLayers = useMemo(
    () => selectTodayLayers(state, today, nowMinutes, systemCondition),
    [state, today, nowMinutes, systemCondition]
  );

  // Combined Agenda / Timeline Items - Strictly real scheduled blocks (zero fake samples)
  const todayScheduleBlocks = useMemo(() => {
    const rawConnected = (state.connectedTimeBlocks || []).filter(b => b.date === today);
    const tbTasks = loadTimeBlockingState(state).tasks.filter(
      t => t.date === today && t.inTimeline && t.scheduledTime
    );
    const tbAsConnected = tbTasks.map(t => timeBlockTaskToConnectedTimeBlock(t));

    const blockMap = new Map<string, ConnectedTimeBlock>();
    for (const b of rawConnected) blockMap.set(b.id, b);
    for (const b of tbAsConnected) blockMap.set(b.id, b);

    const blocks = Array.from(blockMap.values());
    return blocks.sort((a, b) => {
      const aMins = parseTimeMinutes(a.startTime);
      const bMins = parseTimeMinutes(b.startTime);
      if (aMins !== bMins) return aMins - bMins;
      return a.title.localeCompare(b.title);
    });
  }, [state.connectedTimeBlocks, state.timeBlocks, today]);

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
        icon: '🔔',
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

  const handleRoutineCompleted = (routineId: string, linkedHabitIds: string[]) => {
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

  return (
    <div className="flex flex-col gap-4 pb-12">
      {/* Minimum Viable Day (MVD) Active Banner */}
      {mvdModeEnabled && (
        <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/35 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <Shield className="w-5 h-5 text-[var(--ember-text)] stroke-[1.75] shrink-0" />
            <div className="min-w-0">
              <div className="text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5 flex-wrap">
                <span>Minimum Viable Day active</span>
                <span className="text-[10px] px-1.5 py-0.5 rounded bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] font-mono">
                  Low Load
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] truncate mt-0.5">
                Showing essential micro-actions only.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--ember)] text-white text-xs font-medium shrink-0 transition-colors"
          >
            Exit MVD
          </button>
        </div>
      )}

      {/* 1. Daily Greeting & Real-Life State Context */}
      <section aria-label="Daily greeting" className="relative overflow-hidden rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 sm:p-5 transition-colors">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 mb-1 flex-wrap">
              <span className="text-xs font-medium text-[var(--ember-text)] flex items-center gap-1 whitespace-nowrap">
                <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>{formattedTodayDate}</span>
              </span>
              <span className="hidden sm:inline text-[10px] text-[var(--text-2)]">·</span>
              <span className="text-xs text-[var(--text-2)] truncate">
                {greeting} · Lv.{level} {rankTitle}
              </span>
            </div>
            <h2 className="text-lg sm:text-xl font-semibold text-[var(--text)] tracking-tight leading-tight">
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
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium flex items-center gap-2 hover:opacity-95 transition-opacity"
            >
              <Plus className="w-4 h-4 stroke-[1.75]" />
              <span>Set up first system</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                openQuickAdd('task');
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
            >
              Add quick block
            </button>
          </div>
        </section>
      )}

      {/* 2. LAYER 3: Quick Access to Core Workflows */}
      <nav aria-label="Quick action shortcuts" className="flex flex-col gap-1.5 px-1">
        <span className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
          Quick Access
        </span>
        <div className="grid grid-cols-5 gap-1.5 sm:gap-2 py-1">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('systems');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] flex items-center justify-center transition-colors">
              <Settings2 className="w-5 h-5 stroke-[1.75]" />
            </div>
            <span className="text-[11px] font-medium text-[var(--text)] text-center leading-tight truncate w-full px-0.5">
              Systems
            </span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] flex items-center justify-center transition-colors">
              <Clock className="w-5 h-5 stroke-[1.75]" />
            </div>
            <span className="text-[11px] font-medium text-[var(--text)] text-center leading-tight truncate w-full px-0.5">
              Time Block
            </span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('learn');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] flex items-center justify-center transition-colors">
              <Brain className="w-5 h-5 stroke-[1.75]" />
            </div>
            <span className="text-[11px] font-medium text-[var(--text)] text-center leading-tight truncate w-full px-0.5">
              Recall
            </span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('mindmap');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] flex items-center justify-center transition-colors">
              <Compass className="w-5 h-5 stroke-[1.75]" />
            </div>
            <span className="text-[11px] font-medium text-[var(--text)] text-center leading-tight truncate w-full px-0.5">
              Mind Map
            </span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] flex items-center justify-center transition-colors">
              <Bell className="w-5 h-5 stroke-[1.75]" />
            </div>
            <span className="text-[11px] font-medium text-[var(--text)] text-center leading-tight truncate w-full px-0.5">
              Alerts
            </span>
          </button>
        </div>
      </nav>

      {/* 2. LAYER 2: IMMEDIATE CONTEXT (Current/Next Block, Due Recall, Real Reminder) */}
      <section aria-label="Immediate Context and Next Up" className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between px-1">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
            <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
              Immediate Context
            </span>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="min-h-[44px] px-2 text-xs font-medium text-[var(--primary)] hover:underline flex items-center gap-0.5"
          >
            <span>Agenda View</span>
            <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
          </button>
        </div>

        {/* 2A. Current or Next Scheduled Time Block */}
        {todayLayers.layer2.currentOrNextBlock ? (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0 pr-1 flex-1">
              <div className="text-xs font-mono font-medium text-[var(--ember-text)] tabular-nums min-w-[46px] shrink-0">
                {todayLayers.layer2.currentOrNextBlock.block.scheduledTime}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-xs sm:text-sm font-medium text-[var(--text)] truncate">
                  {todayLayers.layer2.currentOrNextBlock.block.title}
                </div>
                <div className="text-[11px] text-[var(--text-2)] flex items-center gap-2 mt-0.5 flex-wrap tabular-nums">
                  <span>{todayLayers.layer2.currentOrNextBlock.durationMinutes} min</span>
                  <span aria-hidden="true">·</span>
                  <span className="capitalize">{todayLayers.layer2.currentOrNextBlock.block.category || 'Focus'}</span>
                  {todayLayers.layer2.currentOrNextBlock.isCurrent && (
                    <span className="text-[var(--ember-text)] font-medium">· Now</span>
                  )}
                  {todayLayers.layer2.currentOrNextBlock.isLate && (
                    <span className="text-[var(--warn)] font-medium">· Recovery window</span>
                  )}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setFrictionTarget({
                    taskId: todayLayers.layer2.currentOrNextBlock!.block.id,
                    taskTitle: todayLayers.layer2.currentOrNextBlock!.block.title,
                    scheduledTime: todayLayers.layer2.currentOrNextBlock!.block.scheduledTime
                  });
                  setIsFrictionModalOpen(true);
                }}
                aria-label={`Log friction for ${todayLayers.layer2.currentOrNextBlock.block.title}`}
                title="Log friction"
                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--warn)] text-[var(--text-2)] hover:text-[var(--warn)] flex items-center justify-center transition-colors"
              >
                <AlertTriangle className="w-4 h-4 stroke-[1.75]" />
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  completeTimeBlock(todayLayers.layer2.currentOrNextBlock!.block.id);
                  showToast(`Completed block: ${todayLayers.layer2.currentOrNextBlock!.block.title}`);
                }}
                aria-label={`Mark ${todayLayers.layer2.currentOrNextBlock.block.title} completed`}
                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--ok)] text-[var(--text-2)] hover:text-[var(--ok)] flex items-center justify-center transition-colors"
              >
                <Check className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>
          </div>
        ) : (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex items-center justify-between gap-3">
            <div className="text-xs text-[var(--text-2)]">
              No time blocks scheduled for today.
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] hover:opacity-95 text-[var(--on-primary)] text-xs font-medium shrink-0 transition-opacity"
            >
              Plan in Agenda
            </button>
          </div>
        )}

        {/* 2B. Due Feynman Active Recall Card */}
        {todayLayers.layer2.dueRecall ? (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center shrink-0">
                <Brain className="w-4 h-4 stroke-[1.75]" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-[11px] font-mono uppercase tracking-wider text-[var(--text-2)] flex items-center gap-1.5 tabular-nums">
                  <span>Recall due</span>
                  <span>·</span>
                  <span>{todayLayers.layer2.dueRecallCount} item{todayLayers.layer2.dueRecallCount > 1 ? 's' : ''}</span>
                </div>
                <div className="text-xs font-medium text-[var(--text)] truncate mt-0.5">
                  {todayLayers.layer2.dueRecall.title}
                </div>
                <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">
                  "{todayLayers.layer2.dueRecall.prompt}"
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
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium shrink-0 flex items-center gap-1 hover:opacity-95 transition-opacity"
            >
              <span>Review</span>
              <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
            </button>
          </div>
        ) : null}

        {/* 2C. Next Real Reminder or Alarm Reference (Read-Only) */}
        {todayLayers.layer2.nextReminderRef ? (
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            aria-label={`Open reminder ${todayLayers.layer2.nextReminderRef.title}`}
            className="w-full min-h-[44px] text-left p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors cursor-pointer flex items-center justify-between gap-3"
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                <Bell className="w-4 h-4 stroke-[1.75]" />
              </div>
              <div className="min-w-0">
                <div className="text-[10px] font-mono text-[var(--ember-text)] uppercase tabular-nums">
                  Next Cue · {todayLayers.layer2.nextReminderRef.timeLabel || 'Scheduled'}
                </div>
                <div className="text-xs font-medium text-[var(--text)] truncate">
                  {todayLayers.layer2.nextReminderRef.title}
                </div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
          </button>
        ) : nextReminder ? (
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            aria-label={`Open reminder ${nextReminder.title}`}
            className="w-full min-h-[44px] text-left p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors cursor-pointer flex items-center justify-between gap-3"
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                <Bell className="w-4 h-4 stroke-[1.75]" />
              </div>
              <div className="min-w-0">
                <div className="text-[10px] font-mono text-[var(--ember-text)] uppercase tabular-nums">
                  Next Cue · {nextReminder.dueTimeLabel}
                </div>
                <div className="text-xs font-medium text-[var(--text)] truncate">
                  {nextReminder.title}
                </div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
          </button>
        ) : null}
      </section>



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
          <span className="text-xs font-medium text-[var(--primary)] flex items-center gap-1 shrink-0">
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
                                  className="min-h-[44px] px-3 rounded-lg bg-[var(--danger)] text-white text-xs font-medium flex items-center justify-center"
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
                {(isHabitsExpanded ? visibleHabits : visibleHabits.slice(0, 4)).map(habit => {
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
                })}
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


