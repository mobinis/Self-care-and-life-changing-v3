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
import { getDueLearnedItems, getMasteryMetadata } from '../utils/spacedRepetitionEngine';
import { FutureHorizonPlanningModal } from '../components/planning/FutureHorizonPlanningModal';
import { EntityIcon } from '../components/common/EntityIcon';
import { parseLocalDateTime, formatOffsetLabel } from '../utils/horizonPlanningEngine';
import { TodaysSystemCard } from '../components/systems/TodaysSystemCard';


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
  const [isFrictionModalOpen, setIsFrictionModalOpen] = useState<boolean>(false);
  const [isHorizonModalOpen, setIsHorizonModalOpen] = useState<boolean>(false);
  const [horizonToEdit, setHorizonToEdit] = useState<FutureHorizonPlan | null>(null);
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

  // Combined Agenda / Timeline Items - Strictly chronologically sorted by minute
  const todayScheduleBlocks = useMemo(() => {
    // 1. Gather all blocks for today across connectedTimeBlocks and timeBlockingState
    const rawConnected = (state.connectedTimeBlocks || []).filter(b => b.date === today);
    const tbTasks = loadTimeBlockingState(state).tasks.filter(
      t => t.date === today && t.inTimeline && t.scheduledTime
    );
    const tbAsConnected = tbTasks.map(t => timeBlockTaskToConnectedTimeBlock(t));

    // Deduplicate by id
    const blockMap = new Map<string, ConnectedTimeBlock>();
    for (const b of rawConnected) {
      blockMap.set(b.id, b);
    }
    for (const b of tbAsConnected) {
      blockMap.set(b.id, b);
    }

    const blocks = Array.from(blockMap.values());

    if (blocks.length > 0) {
      return blocks.sort((a, b) => {
        const aMins = parseTimeMinutes(a.startTime);
        const bMins = parseTimeMinutes(b.startTime);
        if (aMins !== bMins) return aMins - bMins;
        return a.title.localeCompare(b.title);
      });
    }
    // Deterministic realistic fallback items if none scheduled yet
    return [
      {
        id: 'block_sample_1',
        title: 'Deep Work Session',
        startTime: '09:00',
        endTime: '09:45',
        estimatedDurationMinutes: 45,
        durationMinutes: 45,
        category: 'deep-work',
        priority: 'high',
        designation: 'fixed',
        outcome: 'completed',
        isCompleted: true,
        linkedEntityType: 'standalone',
        tags: ['focus'],
        checklist: [],
        date: today,
        createdAt: Date.now(),
        updatedAt: Date.now()
      },
      {
        id: 'block_sample_2',
        title: 'Learn: Machine Learning & Algorithms',
        startTime: '11:00',
        endTime: '12:00',
        estimatedDurationMinutes: 60,
        durationMinutes: 60,
        category: 'learning',
        priority: 'high',
        designation: 'fixed',
        outcome: 'in_progress',
        isCompleted: false,
        linkedEntityType: 'skill',
        tags: ['ai'],
        checklist: [],
        date: today,
        createdAt: Date.now(),
        updatedAt: Date.now()
      },
      {
        id: 'block_sample_3',
        title: 'Calisthenics & Movement',
        startTime: '14:00',
        endTime: '14:45',
        estimatedDurationMinutes: 45,
        durationMinutes: 45,
        category: 'fitness',
        priority: 'medium',
        designation: 'flexible',
        outcome: 'scheduled',
        isCompleted: false,
        linkedEntityType: 'workout',
        tags: ['body'],
        checklist: [],
        date: today,
        createdAt: Date.now(),
        updatedAt: Date.now()
      },
      {
        id: 'block_sample_4',
        title: 'Evening Reading & Recall',
        startTime: '19:00',
        endTime: '19:30',
        estimatedDurationMinutes: 30,
        durationMinutes: 30,
        category: 'reading',
        priority: 'medium',
        designation: 'flexible',
        outcome: 'scheduled',
        isCompleted: false,
        linkedEntityType: 'reading',
        tags: ['books'],
        checklist: [],
        date: today,
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ] as ConnectedTimeBlock[];
  }, [state.connectedTimeBlocks, today]);

  // Next upcoming reminder or alert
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
    return {
      id: 'rem_sample',
      title: 'Calisthenics & Movement Session',
      message: 'Time for daily mobility and pull-up reps',
      category: 'routine' as const,
      urgency: 'due_now' as const,
      icon: '🏋️',
      domainBadge: 'Normal Notification',
      dueTimeLabel: '2:00 PM',
      timestamp: Date.now() + 3600000
    };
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
  const greeting = hour < 12 ? 'Good morning,' : hour < 18 ? 'Good afternoon,' : 'Good evening,';
  const subGreeting = state.isDarkMode ? 'Plan. Focus. Grow.' : 'Let’s make today count.';

  // Formatted friendly date (e.g. "Wed, Nov 5")
  const formattedTodayDate = useMemo(() => {
    const d = new Date();
    return d.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
  }, []);

  // Things I Learned & Active Recall state
  const learnedItems = state.learnedItems || [];
  const dueLearnedItems = useMemo(() => {
    return getDueLearnedItems(learnedItems, today);
  }, [learnedItems, today]);

  const featuredWisdom = useMemo(() => {
    if (dueLearnedItems.length > 0) return dueLearnedItems[0];
    if (learnedItems.length > 0) {
      const fav = learnedItems.find(i => i.isFavorite);
      return fav || learnedItems[0];
    }
    return null;
  }, [dueLearnedItems, learnedItems]);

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
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            className="px-2.5 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-white text-[11px] font-black shrink-0 active:scale-95 transition-all"
          >
            Exit MVD
          </button>
        </div>
      )}

      {/* 1. HYBRID Daily Command Center: Hero Greeting & Daily Focus Card */}
      <section aria-label="Daily greeting and focus" className="glass-card relative overflow-hidden rounded-[1.75rem] bg-gradient-to-b from-[#FED7AA]/50 via-[#FFEDD5]/30 to-[var(--surface-card)] dark:from-[#2D2318] dark:via-[#1E1A17] dark:to-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] p-4 sm:p-5 transition-all">
        {/* Soft Sunlit Glow Atmosphere */}
        <div className="absolute top-0 right-0 w-44 h-44 rounded-full bg-gradient-to-bl from-[#F97316]/20 via-[#FBBF24]/15 to-transparent pointer-events-none blur-2xl" />

        <div className="relative z-10 flex items-start justify-between gap-3 mb-3.5">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 mb-1 flex-wrap">
              <span className="text-xs font-bold text-[var(--accent-amber)] flex items-center gap-1 whitespace-nowrap">
                <Calendar className="w-3.5 h-3.5" />
                <span>{formattedTodayDate}</span>
              </span>
              <span className="text-[10px] text-[var(--text-muted)]">•</span>
              <span className="text-xs font-semibold text-[var(--text-muted)] truncate">
                Lv.{level} {rankTitle}
              </span>
            </div>
            <h2 className="text-xl sm:text-3xl font-black text-[var(--text-primary)] tracking-tight leading-tight">
              {greeting}
            </h2>
            <p className="text-xs sm:text-sm font-semibold text-[var(--text-secondary)] mt-0.5 leading-snug">
              {subGreeting}
            </p>
          </div>

          {/* Compact Streak Badge */}
          <div className="px-2.5 sm:px-3 py-1.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs flex items-center gap-1.5 text-xs font-black text-[var(--accent-amber)] shrink-0">
            <Flame className="w-4 h-4 fill-[var(--accent-amber)] text-[var(--accent-amber)]" />
            <span>{state.dailyThreeStreak.cur}d streak</span>
          </div>
        </div>

        {/* Hero Daily Focus Card (Visual Reference Pattern A & B) */}
        <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#EA580C] via-[#F97316] to-[#F59E0B] text-white p-3.5 sm:p-4 shadow-md shadow-orange-500/20 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 sm:gap-3.5 min-w-0 flex-1">
            <div className="w-10 h-10 sm:w-11 sm:h-11 rounded-2xl bg-white/20 backdrop-blur-md border border-white/30 text-white flex items-center justify-center text-xl shrink-0 shadow-xs">
              <Target className="w-5 h-5 sm:w-6 sm:h-6 stroke-[2.4]" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-[10px] font-black uppercase tracking-wider text-amber-100 flex items-center gap-1.5">
                <span>Daily Focus</span>
                <span className="w-1.5 h-1.5 rounded-full bg-white animate-pulse" />
              </div>
              <h3 className="text-sm sm:text-base font-black truncate leading-tight mt-0.5 drop-shadow-xs">
                {focusHabit ? focusHabit.n : 'Complete 3 key tasks & stay consistent'}
              </h3>
              {focusHabit?.ifThenAnchor && (
                <div className="text-[11px] text-amber-100 truncate leading-snug mt-0.5 opacity-90">
                  ⚓ {focusHabit.ifThenAnchor}
                </div>
              )}
            </div>
          </div>

          {/* 1-Tap Complete or Progress Badge */}
          <button
            onClick={() => {
              soundManager.playChime('success');
              if (focusHabit) {
                toggleHabit(focusHabit.id);
                showToast(isFocusCompleted ? 'Focus undone' : '🌟 Focus completed! (+20 XP)');
              }
            }}
            aria-label="Toggle today focus habit completion"
            className={`w-10 h-10 sm:w-11 sm:h-11 rounded-2xl flex items-center justify-center transition-all shrink-0 active:scale-90 border shadow-xs ${
              isFocusCompleted
                ? 'bg-white text-emerald-700 border-white'
                : 'bg-white/25 hover:bg-white/35 text-white border-white/30'
            }`}
          >
            {isFocusCompleted ? (
              <Check className="w-5 h-5 sm:w-6 sm:h-6 stroke-[3]" />
            ) : (
              <ArrowRight className="w-5 h-5 stroke-[2.4]" />
            )}
          </button>
        </div>
      </section>

      {/* 1.5 Today's Priority Life System (Playbook Phase 5) */}
      <TodaysSystemCard
        onOpenSystemsTab={() => {
          soundManager.playChime('click');
          setActiveTab('growth');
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

      {/* 2. Quick Access: 5 Concise Action Buttons (Visual Reference Pattern A & B) */}
      <nav aria-label="Quick action shortcuts" className="flex flex-col gap-1.5 px-1">
        <span className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
          Quick Access
        </span>
        <div className="grid grid-cols-5 gap-1.5 sm:gap-2 py-1">
          {/* Button 1: Tasks */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              openQuickAdd('task');
            }}
            className="flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 text-amber-600 dark:text-amber-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Check className="w-5 h-5 stroke-[2.8]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Tasks
            </span>
          </button>

          {/* Button 2: Time Block (Schedule) */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-orange-50 dark:bg-orange-950/40 border border-orange-200 dark:border-orange-800 text-orange-600 dark:text-orange-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Clock className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Schedule
            </span>
          </button>

          {/* Button 3: Goals */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('growth');
            }}
            className="flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-yellow-50 dark:bg-yellow-950/40 border border-yellow-200 dark:border-yellow-800 text-yellow-600 dark:text-yellow-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Target className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Goals
            </span>
          </button>

          {/* Button 4: Learn */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('learn');
            }}
            className="flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-purple-50 dark:bg-purple-950/40 border border-purple-200 dark:border-purple-800 text-purple-600 dark:text-purple-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <BookOpen className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Learn
            </span>
          </button>

          {/* Button 5: Alerts / Reminders */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            className="flex flex-col items-center gap-1 group active:scale-95 transition-transform min-w-0"
          >
            <div className="w-11 h-11 sm:w-12 sm:h-12 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 text-emerald-600 dark:text-emerald-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Bell className="w-5 h-5 stroke-[2.4]" />
            </div>
            <span className="text-[10px] sm:text-[11px] font-bold text-[var(--text-primary)] text-center leading-tight truncate w-full px-0.5">
              Alerts
            </span>
          </button>
        </div>
      </nav>

      {/* 3. Today's Agenda / Today's Plan (Visual Reference Pattern A & B) */}
      <section aria-label="Today schedule and agenda" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3 px-1">
          <div className="flex items-center gap-2 shrink-0">
            <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider whitespace-nowrap">
              Today's Agenda
            </span>
            <span className="text-[11px] font-mono font-bold text-[var(--accent-amber)] whitespace-nowrap">
              {todayScheduleBlocks.filter(b => b.isCompleted || b.outcome === 'completed').length}/{todayScheduleBlocks.length} Done
            </span>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setHorizonToEdit(null);
                setIsHorizonModalOpen(true);
              }}
              className="text-[11px] font-bold text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 hover:bg-emerald-500/20 px-2.5 py-1 rounded-xl border border-emerald-500/30 flex items-center gap-1 whitespace-nowrap active:scale-95 transition-all"
            >
              <Compass className="w-3 h-3 shrink-0" />
              <span>Future Horizons</span>
            </button>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5 whitespace-nowrap"
            >
              <span>View All</span>
              <ChevronRight className="w-3.5 h-3.5 shrink-0" />
            </button>
          </div>
        </div>


        {/* Schedule Timeline Rows */}
        <div className="flex flex-col gap-2.5">
          {todayScheduleBlocks.slice(0, 4).map((block, idx) => {
            const isDone = block.isCompleted || block.outcome === 'completed';
            const isInProgress = block.outcome === 'in_progress';

            return (
              <div
                key={block.id || idx}
                className={`flex items-center justify-between p-3 rounded-2xl border transition-all ${
                  isDone
                    ? 'bg-[var(--accent-sage-light)]/40 border-[var(--accent-sage)]/30'
                    : isInProgress
                    ? 'bg-amber-500/10 border-[var(--accent-amber)]/50 shadow-xs'
                    : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] hover:border-[var(--accent-amber)]/40'
                }`}
              >
                {/* Time Indicator & Title */}
                <div className="flex items-center gap-3 min-w-0 pr-2">
                  <div className="text-[11px] font-mono font-bold text-[var(--text-muted)] min-w-[56px] shrink-0">
                    {block.startTime}
                  </div>

                  {/* Dot Marker */}
                  <div
                    className={`w-2.5 h-2.5 rounded-full shrink-0 ${
                      isDone
                        ? 'bg-[var(--accent-sage)]'
                        : isInProgress
                        ? 'bg-[var(--accent-amber)] animate-ping'
                        : 'bg-[var(--border-default)]'
                    }`}
                  />

                  <div className="min-w-0 flex-1">
                    <div
                      className={`text-xs font-bold break-words leading-snug transition-colors ${
                        isDone ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                      }`}
                    >
                      {block.title}
                    </div>
                    <div className="text-[10px] text-[var(--text-muted)] flex items-center gap-2 mt-0.5 flex-wrap">
                      <span>{block.durationMinutes || block.estimatedDurationMinutes || (block.actualDurationMinutes ?? 30)} min</span>
                      {block.category && (
                        <>
                          <span>•</span>
                          <span className="capitalize">{block.category}</span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                {/* Status or Interactive Check */}
                <div className="flex items-center gap-1.5 shrink-0">
                  {isDone ? (
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-black bg-emerald-100 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 border border-emerald-300 dark:border-emerald-800 flex items-center gap-1">
                      <Check className="w-3 h-3 stroke-[3]" />
                      <span>Done</span>
                    </span>
                  ) : (
                    <>
                      <button
                        onClick={() => {
                          soundManager.playChime('click');
                          setFrictionTarget({
                            taskId: block.id,
                            taskTitle: block.title,
                            scheduledTime: block.startTime
                          });
                          setIsFrictionModalOpen(true);
                        }}
                        aria-label={`Log friction for ${block.title}`}
                        title="Log pause / friction with self-compassion"
                        className="w-8 h-8 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-amber-500/50 text-[var(--text-muted)] hover:text-amber-500 flex items-center justify-center transition-all active:scale-90"
                      >
                        <AlertTriangle className="w-3.5 h-3.5" />
                      </button>

                      <button
                        onClick={() => {
                          soundManager.playChime('click');
                          completeTimeBlock(block.id);
                          showToast(`✨ Completed block: "${block.title}"`);
                        }}
                        aria-label={`Mark ${block.title} completed`}
                        className="w-8 h-8 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[var(--text-muted)] hover:text-[var(--accent-sage)] flex items-center justify-center transition-all active:scale-90"
                      >
                        <Check className="w-4 h-4" />
                      </button>
                    </>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </section>

      {/* 4. Next Up Reminder Alert Card (Visual Reference Pattern A & C) */}
      <section aria-label="Next upcoming reminder">
        <div
          onClick={() => {
            soundManager.playChime('click');
            setIsReminderModalOpen(true);
          }}
          className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-all cursor-pointer shadow-xs active:scale-99"
        >
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-amber-100 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400 flex items-center justify-center text-lg font-bold shrink-0">
              <Bell className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="min-w-0">
              <div className="text-[10px] font-mono text-[var(--accent-amber)] font-bold uppercase flex items-center gap-1.5">
                <span>Next Up • {nextReminder.dueTimeLabel}</span>
                <span className="px-1.5 py-0.2 rounded text-[9px] font-bold bg-amber-500/15 text-amber-700 dark:text-amber-300 border border-amber-500/20">
                  {nextReminder.domainBadge}
                </span>
              </div>
              <h4 className="text-xs sm:text-sm font-bold text-[var(--text-primary)] break-words leading-tight mt-0.5">
                {nextReminder.title}
              </h4>
            </div>
          </div>
          <div className="w-8 h-8 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] shrink-0 ml-2">
            <ChevronRight className="w-4 h-4" />
          </div>
        </div>
      </section>

      {/* 4b. Future Horizons & Upcoming Plans */}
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
            className="py-1 px-2.5 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 text-[11px] font-bold text-[var(--accent-sage)] flex items-center gap-1 active:scale-95 transition-all"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>Plan Horizon</span>
          </button>
        </div>

        {futureHorizonPlans.length === 0 ? (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-dashed border-[var(--border-subtle)] flex items-center justify-between gap-3 flex-wrap">
            <div className="text-xs text-[var(--text-muted)]">
              Plan trips (e.g. 13th–18th next month), cooking/learning milestones, or walks with advance alarms.
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setHorizonToEdit(null);
                setIsHorizonModalOpen(true);
              }}
              className="px-3 py-1.5 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold shrink-0"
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
                          <span className="px-2 py-0.5 rounded-full text-[10px] font-mono font-bold bg-[var(--accent-sage-light)] text-[var(--accent-sage)]">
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
                        className="p-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => deleteFutureHorizonPlan(plan.id)}
                        aria-label={`Delete ${plan.title}`}
                        className="p-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-rose-500"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>

                  {enabledOffsets.length > 0 && (
                    <div className="flex items-center gap-1.5 flex-wrap">
                      {enabledOffsets.map(o => (
                        <span
                          key={o.id}
                          className={`px-2 py-0.5 rounded-lg text-[10px] font-bold border ${
                            o.intensity === 'hard'
                              ? 'bg-rose-500/10 text-rose-500 border-rose-500/30'
                              : 'bg-[var(--surface-card)] text-[var(--text-muted)] border-[var(--border-subtle)]'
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
                        <label key={item.id} className="flex items-center gap-2 text-[11px] cursor-pointer">
                          <input
                            type="checkbox"
                            checked={item.completed}
                            onChange={() => toggleHorizonChecklistItem(plan.id, item.id)}
                            className="w-3.5 h-3.5 rounded accent-[var(--accent-sage)]"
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

      {/* 5. Daily Habits with Progressive Disclosure (Visual Reference Pattern B & C) */}
      <section aria-label="Daily habits checklist" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        <div className="flex items-center justify-between mb-3 px-1">
          <div className="flex items-center gap-2">
            <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
              Daily Habits
            </span>
            <span className="text-[11px] font-mono font-bold text-[var(--accent-sage)]">
              {completedHabitsCount}/{visibleHabits.length}
            </span>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={() => {
                soundManager.playChime('click');
                openQuickAdd('habit');
              }}
              className="py-1 px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[11px] font-bold text-[var(--text-secondary)] flex items-center gap-1 transition-all"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsHabitsExpanded(prev => !prev);
              }}
              className="text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
            >
              <span>{isHabitsExpanded ? 'Collapse' : `See All (${visibleHabits.length})`}</span>
              {isHabitsExpanded ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
            </button>
          </div>
        </div>

        {/* Top 4 contextual habits (or all if expanded) */}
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
                      <div className="text-[10px] text-[var(--text-muted)] break-words leading-tight mt-0.5">
                        ⚓ {habit.ifThenAnchor}
                      </div>
                    )}
                  </div>
                </div>

                {habit.k === 'count' ? (
                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      onClick={() => incrementCountHabit(habit.id, -1)}
                      aria-label="Decrease count"
                      className="w-9 h-9 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center active:scale-90"
                    >
                      <Minus className="w-4 h-4" />
                    </button>
                    <span className="w-8 text-center text-xs font-mono font-bold text-[var(--text-primary)]">
                      {count}/{habit.g}
                    </span>
                    <button
                      onClick={() => incrementCountHabit(habit.id, 1)}
                      aria-label="Increase count"
                      className="w-9 h-9 rounded-xl bg-[var(--accent-sage)] text-white flex items-center justify-center active:scale-90 shadow-xs"
                    >
                      <Plus className="w-4 h-4" />
                    </button>
                  </div>
                ) : (
                  <button
                    onClick={() => {
                      soundManager.playChime('success');
                      toggleHabit(habit.id);
                    }}
                    aria-label={checked ? "Uncheck habit" : "Check habit"}
                    className={`w-10 h-10 rounded-xl flex items-center justify-center transition-all active:scale-90 ${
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

        {/* Edit Checklist Link */}
        <div className="mt-3 pt-2.5 border-t border-[var(--border-subtle)] flex items-center justify-between text-xs">
          <span className="text-[11px] text-[var(--text-muted)]">
            {habitsPercent}% daily adherence
          </span>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsEditChecklistOpen(true);
            }}
            className="text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-1"
          >
            <Edit3 className="w-3.5 h-3.5" />
            <span>Customize List</span>
          </button>
        </div>
      </section>

      {/* 6. Growth Snapshot: Balanced Pillar Progress (Visual Reference Pattern C) */}
      <section aria-label="Growth snapshot and pillar balance" className="glass-card p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        <div className="flex items-center justify-between mb-3 px-1">
          <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
            Growth Snapshot
          </span>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('growth');
            }}
            className="text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
          >
            <span>See All</span>
            <ChevronRight className="w-3.5 h-3.5" />
          </button>
        </div>

        <div className="flex flex-col gap-3">
          {pillarProgressList.slice(0, 3).map(item => (
            <div
              key={item.pillar.id}
              onClick={() => {
                soundManager.playChime('click');
                togglePillar(item.pillar.id);
              }}
              className="flex flex-col gap-1.5 cursor-pointer group"
            >
              <div className="flex items-center justify-between text-xs">
                <div className="flex items-center gap-2">
                  <EntityIcon icon={item.pillar.e} sizeClass="w-5 h-5" textClass="text-base" />
                  <span className="font-bold text-[var(--text-primary)] group-hover:text-[var(--accent-amber)] transition-colors">
                    {item.pillar.n}
                  </span>
                </div>
                <span className="font-mono font-bold text-[var(--text-secondary)]">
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
            </div>
          ))}
        </div>
      </section>

      {/* 7. Daily Wisdom Insight & Spaced Recall Review */}
      <section aria-label="Daily wisdom insight" className="glass-card p-4 rounded-3xl bg-gradient-to-br from-[var(--surface-card)] via-[var(--surface-card)] to-[var(--surface-card-warm)] border border-[var(--border-subtle)] shadow-xs flex flex-col gap-3">
        <div className="flex items-center justify-between px-1">
          <div className="flex items-center gap-2">
            <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1.5">
              <Brain className="w-3.5 h-3.5 text-purple-400" />
              <span>Daily Wisdom & Recall</span>
            </span>
            {dueLearnedItems.length > 0 && (
              <span className="text-[10px] font-mono font-bold text-amber-500 bg-amber-500/10 px-2 py-0.5 rounded-full border border-amber-500/20">
                {dueLearnedItems.length} due
              </span>
            )}
          </div>

          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('things_learned');
            }}
            className="text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5"
          >
            <span>Wisdom Deck</span>
            <ChevronRight className="w-3.5 h-3.5" />
          </button>
        </div>

        {featuredWisdom ? (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-start gap-2.5 min-w-0 flex-1">
                <span className="text-2xl shrink-0 mt-0.5">{featuredWisdom.emoji || '💎'}</span>
                <div className="min-w-0 flex-1">
                  <div className="text-[10px] font-mono uppercase tracking-wider text-[var(--text-muted)] flex items-center gap-1.5 flex-wrap">
                    <span>{featuredWisdom.pillarId}</span>
                    <span>·</span>
                    <span>{featuredWisdom.domain || featuredWisdom.category || 'Wisdom'}</span>
                    {featuredWisdom.isFavorite && <span>· ⭐</span>}
                  </div>
                  <h4 className="text-sm font-black text-[var(--text-primary)] leading-snug mt-0.5">
                    {featuredWisdom.title}
                  </h4>
                </div>
              </div>

              {dueLearnedItems.some(i => i.id === featuredWisdom.id) && (
                <span className="shrink-0 px-2 py-0.5 rounded-full text-[10px] font-mono font-black bg-amber-500/15 text-amber-600 dark:text-amber-400 border border-amber-500/25">
                  Due Today
                </span>
              )}
            </div>

            <p className="text-xs text-[var(--text-secondary)] line-clamp-2 leading-relaxed">
              "{featuredWisdom.keyTakeaway || featuredWisdom.takeaway}"
            </p>

            <div className="pt-2 border-t border-[var(--border-subtle)]/70 flex items-center justify-between gap-2 flex-wrap">
              <div className="text-[10px] text-[var(--text-muted)] flex items-center gap-2">
                <span>Mastery: <span className="font-bold text-[var(--text-secondary)] capitalize">{featuredWisdom.masteryLevel}</span></span>
                <span>·</span>
                <span>Interval: <span className="font-mono font-bold text-[var(--text-secondary)]">{featuredWisdom.intervalDays}d</span></span>
                <span>·</span>
                <span>Reps: <span className="font-mono font-bold text-[var(--text-secondary)]">{featuredWisdom.reviewCount ?? featuredWisdom.repetitions ?? 0}</span></span>
              </div>

              <button
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('things_learned');
                }}
                className="py-1 px-3 rounded-xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-xs font-bold shadow-2xs flex items-center gap-1.5 transition-all"
              >
                <span>{dueLearnedItems.length > 0 ? `Review (${dueLearnedItems.length})` : 'Practice Flashcard'}</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        ) : (
          <div className="p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-dashed border-[var(--border-subtle)] text-center flex flex-col items-center gap-2">
            <span className="text-2xl">🌱</span>
            <div className="text-xs font-bold text-[var(--text-primary)]">No learned insights captured yet</div>
            <p className="text-[11px] text-[var(--text-muted)] max-w-sm">
              Capture your first life insight, mental model, or habit rule into your Knowledge Archive with active recall.
            </p>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('things_learned');
              }}
              className="mt-1 py-1 px-3 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold"
            >
              Open Things I Learned
            </button>
          </div>
        )}
      </section>

      {/* 8. Progression Lab Active Targets Widget */}
      <TodayProgressCard />

      {/* 8. One Restrained Primary Ritual Launcher */}
      <button
        onClick={handleStartPrimaryAction}
        className="w-full py-3.5 px-4 min-h-[48px] rounded-2xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-sm font-black shadow-md flex items-center justify-center gap-2 active:scale-98 transition-all"
      >
        <Play className="w-4 h-4 fill-current" />
        <span>Launch Mindful Routine Ritual (+30 XP)</span>
      </button>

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


