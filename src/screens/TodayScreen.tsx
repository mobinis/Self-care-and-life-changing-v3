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
  MapPin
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
      learn: '#3B82F6',
      build: '#E5A93C',
      body: '#3D7D62',
      mind: '#8B5CF6',
      care: '#14B8A6',
      faith: '#F59E0B'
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
        color: pillar.color || defaultColors[pillar.id] || '#3D7D62'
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
    showToast('✨ Routine Completed (+30 XP, +5 🪙)');
  };

  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';
  const subGreeting = state.isDarkMode ? 'Plan. Focus. Grow.' : 'Let’s make today count.';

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
        <div className="p-3.5 rounded-2xl bg-amber-500/15 border border-amber-500/35 flex items-center justify-between gap-3 animate-fade-in shadow-xs">
          <div className="flex items-center gap-2.5 min-w-0">
            <span className="text-xl shrink-0">🛡️</span>
            <div className="min-w-0">
              <div className="text-xs font-black text-amber-500 flex items-center gap-1.5 flex-wrap">
                <span>Minimum Viable Day Active</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-full bg-amber-500/20 text-amber-600 dark:text-amber-400 font-mono font-bold">
                  Low Cognitive Load
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-muted)] truncate mt-0.5">
                Focusing strictly on non-negotiable micro-wins. Zero guilt, full self-compassion.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            className="min-h-[44px] px-3 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-white text-xs font-black shrink-0 active:scale-95 transition-all"
          >
            Exit MVD
          </button>
        </div>
      )}

      {/* 1. Daily Greeting & Real-Life State Context */}
      <section aria-label="Daily greeting" className="relative overflow-hidden rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] p-4 sm:p-5 transition-all">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 mb-1 flex-wrap">
              <span className="text-xs font-bold text-[var(--accent-amber)] flex items-center gap-1 whitespace-nowrap">
                <Calendar className="w-3.5 h-3.5" />
                <span>{formattedTodayDate}</span>
              </span>
              <span className="text-[10px] text-[var(--text-muted)]">•</span>
              <span className="text-xs font-semibold text-[var(--text-muted)] truncate">
                {greeting} · Lv.{level} {rankTitle}
              </span>
            </div>
            <h2 className="text-lg sm:text-xl font-black text-[var(--text-primary)] tracking-tight leading-tight">
              {todayLayers.stateHeadline}
            </h2>
            <p className="text-xs sm:text-sm font-medium text-[var(--text-secondary)] mt-0.5 leading-snug">
              {todayLayers.stateSubcopy}
            </p>
          </div>

          {/* Compact Streak Badge */}
          <div className="px-2.5 sm:px-3 py-1.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] shadow-xs flex items-center gap-1.5 text-xs font-black text-[var(--accent-amber)] shrink-0">
            <Flame className="w-4 h-4 fill-[var(--accent-amber)] text-[var(--accent-amber)]" />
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
          className="glass-card rounded-[1.75rem] border border-[var(--border-subtle)] bg-[var(--surface-card)] p-5 shadow-[var(--shadow-card)] flex flex-col gap-3"
        >
          <div className="flex items-start gap-3">
            <div className="w-11 h-11 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center text-xl shrink-0">
              ⚙️
            </div>
            <div className="min-w-0 flex-1">
              <span className="text-[11px] font-black uppercase tracking-wider text-[var(--accent-sage)]">
                Layer 1 · Life Systems
              </span>
              <h3 className="text-base font-black text-[var(--text-primary)] mt-0.5">
                Start with one repeatable Life System
              </h3>
              <p className="text-xs text-[var(--text-secondary)] mt-1 leading-relaxed">
                Define a smallest useful action for hard days, a standard version, and a gentle recovery path — then link your existing habits or reminders.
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
              className="min-h-[44px] px-4 py-2.5 rounded-2xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-black flex items-center gap-2 shadow-xs hover:opacity-95 transition-all"
            >
              <Plus className="w-4 h-4" />
              <span>Set up first system</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                openQuickAdd('task');
              }}
              className="min-h-[44px] px-3.5 py-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-amber)] transition-all"
            >
              + Quick Task
            </button>
          </div>
        </section>
      )}

      {/* 2. LAYER 3: Quick Access to Core Workflows */}
      <nav aria-label="Quick action shortcuts" className="flex flex-col gap-1.5 px-1">
        <span className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
          Quick Access
        </span>
        <div className="grid grid-cols-5 gap-1.5 sm:gap-2 py-1">
          {/* Button 1: Systems */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('systems');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 text-emerald-600 dark:text-emerald-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Settings2 className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Systems
            </span>
          </button>

          {/* Button 2: Time Blocking */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-orange-50 dark:bg-orange-950/40 border border-orange-200 dark:border-orange-800 text-orange-600 dark:text-orange-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Clock className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Time Block
            </span>
          </button>

          {/* Button 3: Feynman Recall */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('learn');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-purple-50 dark:bg-purple-950/40 border border-purple-200 dark:border-purple-800 text-purple-600 dark:text-purple-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Brain className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Recall
            </span>
          </button>

          {/* Button 4: Mind Map */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('mindmap');
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 text-amber-600 dark:text-amber-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Compass className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Mind Map
            </span>
          </button>

          {/* Button 5: Alerts / Reminders */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            className="min-h-[44px] flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-sky-50 dark:bg-sky-950/40 border border-sky-200 dark:border-sky-800 text-sky-600 dark:text-sky-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Bell className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Alerts
            </span>
          </button>
        </div>
      </nav>

      {/* 2. LAYER 2: IMMEDIATE CONTEXT (Current/Next Block, Due Recall, Real Reminder) */}
      <section aria-label="Immediate Context and Next Up" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs flex flex-col gap-3">
        <div className="flex items-center justify-between px-1">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 text-[var(--accent-amber)]" />
            <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
              Immediate Context
            </span>
          </div>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
          >
            <span>Agenda View</span>
            <ChevronRight className="w-3.5 h-3.5" />
          </button>
        </div>

        {/* 2A. Current or Next Scheduled Time Block */}
        {todayLayers.layer2.currentOrNextBlock ? (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)]/40 transition-all flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0 pr-1 flex-1">
              <div className="text-xs font-mono font-bold text-[var(--accent-amber)] tabular-nums min-w-[46px] shrink-0">
                {todayLayers.layer2.currentOrNextBlock.block.scheduledTime}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-xs sm:text-sm font-bold text-[var(--text-primary)] truncate">
                  {todayLayers.layer2.currentOrNextBlock.block.title}
                </div>
                <div className="text-[11px] text-[var(--text-muted)] flex items-center gap-2 mt-0.5 flex-wrap">
                  <span>{todayLayers.layer2.currentOrNextBlock.durationMinutes} min</span>
                  <span aria-hidden="true">·</span>
                  <span className="capitalize">{todayLayers.layer2.currentOrNextBlock.block.category || 'Focus'}</span>
                  {todayLayers.layer2.currentOrNextBlock.isCurrent && (
                    <span className="text-[var(--accent-amber)] font-bold">· Now</span>
                  )}
                  {todayLayers.layer2.currentOrNextBlock.isLate && (
                    <span className="text-amber-500 font-bold">· Recovery window</span>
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
                title="Log pause / friction with self-compassion"
                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-amber-500/50 text-[var(--text-muted)] hover:text-amber-500 flex items-center justify-center transition-all active:scale-90"
              >
                <AlertTriangle className="w-4 h-4" />
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  completeTimeBlock(todayLayers.layer2.currentOrNextBlock!.block.id);
                  showToast(`✨ Completed block: "${todayLayers.layer2.currentOrNextBlock!.block.title}"`);
                }}
                aria-label={`Mark ${todayLayers.layer2.currentOrNextBlock.block.title} completed`}
                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[var(--text-muted)] hover:text-[var(--accent-sage)] flex items-center justify-center transition-all active:scale-90"
              >
                <Check className="w-4 h-4" />
              </button>
            </div>
          </div>
        ) : (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-dashed border-[var(--border-subtle)] flex items-center justify-between gap-3">
            <div className="text-xs text-[var(--text-muted)]">
              No time blocks scheduled for today.
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--accent-amber)] hover:opacity-90 text-white text-xs font-bold shrink-0 transition-all active:scale-95"
            >
              + Plan in Agenda
            </button>
          </div>
        )}

        {/* 2B. Due Feynman Active Recall Card */}
        {todayLayers.layer2.dueRecall ? (
          <div className="p-3.5 rounded-2xl bg-purple-500/10 border border-purple-500/25 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <div className="w-9 h-9 rounded-xl bg-purple-500/20 text-purple-600 dark:text-purple-300 flex items-center justify-center shrink-0">
                <Brain className="w-4 h-4" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-[10px] font-mono uppercase tracking-wider text-purple-600 dark:text-purple-300 font-bold flex items-center gap-1.5">
                  <span>Recall Due Today</span>
                  <span>•</span>
                  <span>{todayLayers.layer2.dueRecallCount} item{todayLayers.layer2.dueRecallCount > 1 ? 's' : ''}</span>
                </div>
                <div className="text-xs font-black text-[var(--text-primary)] truncate mt-0.5">
                  {todayLayers.layer2.dueRecall.title}
                </div>
                <div className="text-[11px] text-[var(--text-muted)] truncate mt-0.5">
                  "{todayLayers.layer2.dueRecall.prompt}"
                </div>
              </div>
            </div>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('learn');
              }}
              aria-label={`Review ${todayLayers.layer2.dueRecall.title} in Feynman Recall`}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-purple-600 hover:bg-purple-700 text-white text-[11px] font-bold shrink-0 flex items-center gap-1 active:scale-95 transition-all"
            >
              <span>Review</span>
              <ArrowRight className="w-3 h-3" />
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
            className="w-full min-h-[44px] text-left p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-all cursor-pointer flex items-center justify-between gap-3 active:scale-[0.99]"
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-xl bg-amber-500/15 text-[var(--accent-amber)] flex items-center justify-center shrink-0">
                <Bell className="w-4 h-4" />
              </div>
              <div className="min-w-0">
                <div className="text-[10px] font-mono text-[var(--accent-amber)] font-bold uppercase">
                  Next Cue • {todayLayers.layer2.nextReminderRef.timeLabel || 'Scheduled'}
                </div>
                <div className="text-xs font-bold text-[var(--text-primary)] truncate">
                  {todayLayers.layer2.nextReminderRef.title}
                </div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 text-[var(--text-muted)] shrink-0" />
          </button>
        ) : nextReminder ? (
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            aria-label={`Open reminder ${nextReminder.title}`}
            className="w-full min-h-[44px] text-left p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-all cursor-pointer flex items-center justify-between gap-3 active:scale-[0.99]"
          >
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-xl bg-amber-500/15 text-[var(--accent-amber)] flex items-center justify-center shrink-0">
                <Bell className="w-4 h-4" />
              </div>
              <div className="min-w-0">
                <div className="text-[10px] font-mono text-[var(--accent-amber)] font-bold uppercase">
                  Next Cue • {nextReminder.dueTimeLabel}
                </div>
                <div className="text-xs font-bold text-[var(--text-primary)] truncate">
                  {nextReminder.title}
                </div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 text-[var(--text-muted)] shrink-0" />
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
          className="min-h-[48px] w-full px-4 py-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/50 flex items-center justify-between gap-3 text-left transition-all active:scale-[0.99]"
        >
          <div className="min-w-0 flex-1">
            <div className="text-xs font-black text-[var(--text-primary)]">
              More for today
            </div>
            <div className="text-[11px] text-[var(--text-muted)] truncate mt-0.5">
              Habits {completedHabitsCount}/{visibleHabits.length} · Horizons {futureHorizonPlans.length} · Growth &amp; Ritual
            </div>
          </div>
          <span className="text-xs font-bold text-[var(--accent-sage)] flex items-center gap-1 shrink-0">
            <span>{showMoreToday ? 'Hide' : 'Open'}</span>
            {showMoreToday ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
          </span>
        </button>

        {showMoreToday && (
          <div className="flex flex-col gap-4 animate-fade-in">
            {/* Future Horizons & Upcoming Plans */}
            <section aria-label="Future horizons and advance plans" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
              <div className="flex items-center justify-between mb-3 px-1 gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <Compass className="w-4 h-4 text-[var(--accent-sage)]" />
                  <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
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
                  className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 text-xs font-bold text-[var(--accent-sage)] flex items-center gap-1 active:scale-95 transition-all"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Plan Horizon</span>
                </button>
              </div>

              {futureHorizonPlans.length === 0 ? (
                <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-dashed border-[var(--border-subtle)] flex items-center justify-between gap-3 flex-wrap">
                  <div className="text-xs text-[var(--text-muted)]">
                    Plan trips, cooking/learning milestones, or walks with advance alarms.
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setHorizonToEdit(null);
                      setIsHorizonModalOpen(true);
                    }}
                    className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold shrink-0"
                  >
                    + Create Plan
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
                        className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="flex items-start gap-2.5 min-w-0 flex-1">
                            <div className="w-10 h-10 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex items-center justify-center shrink-0 overflow-hidden">
                              <EntityIcon icon={plan.customLogoUrl || '✈️'} alt={plan.title} sizeClass="w-10 h-10" textClass="text-xl" />
                            </div>
                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-2 flex-wrap">
                                <h4 className="text-xs sm:text-sm font-black text-[var(--text-primary)] truncate">
                                  {plan.title}
                                </h4>
                                <span className="text-[11px] font-mono font-bold text-[var(--accent-sage)]">
                                  {diffDays > 0 ? `In ${diffDays}d` : diffDays === 0 ? 'Today' : `${Math.abs(diffDays)}d ago`}
                                </span>
                              </div>
                              <div className="flex items-center gap-2 text-[11px] text-[var(--text-muted)] mt-0.5 flex-wrap">
                                <span className="flex items-center gap-1">
                                  <Calendar className="w-3 h-3" />
                                  <span>
                                    {plan.startDate}
                                    {plan.isRange && plan.endDate ? ` → ${plan.endDate}` : ''}
                                    {plan.startTime ? ` @ ${plan.startTime}` : ''}
                                  </span>
                                </span>
                                {plan.location && (
                                  <span className="flex items-center gap-1">
                                    <MapPin className="w-3 h-3" />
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
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
                            >
                              <Edit3 className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => deleteFutureHorizonPlan(plan.id)}
                              aria-label={`Delete ${plan.title}`}
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-rose-500 flex items-center justify-center"
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </div>
                        </div>

                        {enabledOffsets.length > 0 && (
                          <div className="flex items-center gap-1.5 flex-wrap">
                            {enabledOffsets.map(o => (
                              <span
                                key={o.id}
                                className={`text-[11px] font-bold ${
                                  o.intensity === 'hard'
                                    ? 'text-rose-500'
                                    : 'text-[var(--text-muted)]'
                                }`}
                              >
                                {o.intensity === 'hard' ? '🚨' : '🔔'} {formatOffsetLabel(o.offsetValue, o.offsetUnit)}
                              </span>
                            ))}
                          </div>
                        )}

                        {plan.checklistItems && plan.checklistItems.length > 0 && (
                          <div className="flex flex-col gap-1 pt-1.5 border-t border-[var(--border-subtle)]">
                            {plan.checklistItems.map(item => (
                              <label key={item.id} className="min-h-[44px] flex items-center gap-2 text-xs cursor-pointer">
                                <input
                                  type="checkbox"
                                  checked={item.completed}
                                  onChange={() => toggleHorizonChecklistItem(plan.id, item.id)}
                                  className="w-4 h-4 rounded accent-[var(--accent-sage)]"
                                />
                                <span className={item.completed ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-secondary)]'}>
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

            {/* Daily Habits Checklist */}
            <section aria-label="Daily habits checklist" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
              <div className="flex items-center justify-between mb-3 px-1 gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
                    Daily Habits
                  </span>
                  <span className="text-xs font-mono font-bold text-[var(--accent-sage)] tabular-nums">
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
                    className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-xs font-bold text-[var(--text-secondary)] flex items-center gap-1 transition-all"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>Add</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setIsHabitsExpanded(prev => !prev);
                    }}
                    className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
                  >
                    <span>{isHabitsExpanded ? 'Collapse' : `See All (${visibleHabits.length})`}</span>
                    {isHabitsExpanded ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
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
                      className={`flex items-center justify-between p-3 rounded-2xl border transition-all ${
                        checked
                          ? 'bg-[var(--accent-sage-light)]/40 border-[var(--accent-sage)]/30'
                          : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/40'
                      }`}
                    >
                      <div className="flex items-center gap-2.5 min-w-0 pr-2">
                        <span className="shrink-0">
                          <EntityIcon icon={habit.e} sizeClass="w-7 h-7" textClass="text-xl" />
                        </span>
                        <div className="min-w-0 flex-1">
                          <div
                            className={`text-xs font-bold break-words leading-snug transition-colors ${
                              checked ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                            }`}
                          >
                            {habit.n}
                          </div>
                          {habit.ifThenAnchor && (
                            <div className="text-[11px] text-[var(--text-muted)] break-words leading-tight mt-0.5">
                              ⚓ {habit.ifThenAnchor}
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
                            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center active:scale-90"
                          >
                            <Minus className="w-4 h-4" />
                          </button>
                          <span className="w-8 text-center text-xs font-mono font-bold text-[var(--text-primary)] tabular-nums">
                            {count}/{habit.g}
                          </span>
                          <button
                            type="button"
                            onClick={() => incrementCountHabit(habit.id, 1)}
                            aria-label={`Increase count for ${habit.n}`}
                            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl bg-[var(--accent-sage)] text-white flex items-center justify-center active:scale-90 shadow-xs"
                          >
                            <Plus className="w-4 h-4" />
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
                          className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl flex items-center justify-center transition-all active:scale-90 ${
                            checked
                              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                              : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] text-transparent hover:border-[var(--accent-sage)]'
                          }`}
                        >
                          <Check className={`w-5 h-5 stroke-[3] ${checked ? 'text-white' : 'opacity-0'}`} />
                        </button>
                      )}
                    </div>
                  );
                })}
              </div>

              <div className="mt-3 pt-2.5 border-t border-[var(--border-subtle)] flex items-center justify-between text-xs gap-2">
                <span className="text-[11px] text-[var(--text-muted)]">
                  {completedHabitsCount} of {visibleHabits.length} completed ({habitsPercent}%)
                </span>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsEditChecklistOpen(true);
                  }}
                  className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-1"
                >
                  <Edit3 className="w-3.5 h-3.5" />
                  <span>Customize List</span>
                </button>
              </div>
            </section>

            {/* Growth Snapshot */}
            <section aria-label="Growth snapshot and pillar balance" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
              <div className="flex items-center justify-between mb-3 px-1">
                <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
                  Growth Snapshot
                </span>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('growth');
                  }}
                  className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
                >
                  <span>See All</span>
                  <ChevronRight className="w-3.5 h-3.5" />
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
                    className="flex flex-col gap-1.5 text-left group min-h-[44px] justify-center"
                  >
                    <div className="flex items-center justify-between text-xs w-full">
                      <div className="flex items-center gap-2">
                        <EntityIcon icon={item.pillar.e} sizeClass="w-5 h-5" textClass="text-base" />
                        <span className="font-bold text-[var(--text-primary)] group-hover:text-[var(--accent-amber)] transition-colors">
                          {item.pillar.n}
                        </span>
                      </div>
                      <span className="font-mono font-bold text-[var(--text-secondary)] tabular-nums">
                        {item.percent}%
                      </span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-[var(--border-subtle)] overflow-hidden">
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
                className="min-h-[48px] w-full px-4 py-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/50 flex items-center justify-between gap-3 text-left"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <BookOpen className="w-4 h-4 text-[var(--accent-sage)] shrink-0" />
                  <span className="text-xs font-bold text-[var(--text-primary)] truncate">
                    Open Wisdom Archive ({learnedItems.length} saved notes)
                  </span>
                </div>
                <ChevronRight className="w-4 h-4 text-[var(--text-muted)] shrink-0" />
              </button>
            )}

            {/* Progression Lab Active Targets Widget */}
            <TodayProgressCard />

            {/* Restrained Routine Launcher */}
            <button
              type="button"
              onClick={handleStartPrimaryAction}
              className="w-full py-3.5 px-4 min-h-[48px] rounded-2xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-sm font-black shadow-md flex items-center justify-center gap-2 active:scale-98 transition-all"
            >
              <Play className="w-4 h-4 fill-current" />
              <span>Launch Mindful Routine Ritual (+30 XP)</span>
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


