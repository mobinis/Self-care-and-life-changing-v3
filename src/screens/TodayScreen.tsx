import React, { useState, useMemo } from 'react';
import { useApp } from '../context/AppContext';
import { DateUtils } from '../utils/dateUtils';
import { Check, Flame, Sparkles, ChevronRight, Play, Plus, Minus, ArrowRight, Edit3, Settings2, Clock } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { BreathPacerModal } from '../components/modals/BreathPacerModal';
import { RoutinePlayerModal } from '../components/modals/RoutinePlayerModal';
import { TodayProgressCard } from '../components/progression/TodayProgressCard';
import { EditDailyChecklistModal } from '../components/habits/EditDailyChecklistModal';
import { RoutineFlow } from '../types';
import { getTodayFocusSummary } from '../utils/crossScreenSyncEngine';
import { getDomainPresets } from '../services/relationshipEngine';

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
    awardXp,
    awardCoins,
    setActiveTab,
    showToast,
    activeReminders,
    setIsReminderModalOpen,
    setIsCopilotOpen,
    openQuickAdd,
    scheduleDomainAction
  } = useApp();

  const [activeRoutine, setActiveRoutine] = useState<RoutineFlow | null>(null);
  const [isBreathOpen, setIsBreathOpen] = useState<boolean>(false);
  const [isEditChecklistOpen, setIsEditChecklistOpen] = useState<boolean>(false);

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

  // Filtered short habit list
  const allHabits = state.nodes.filter(n => n.p !== '0');
  const visibleHabits = state.lowEnergyMode
    ? allHabits.filter(h => state.lowEnergyEssentialIds.includes(h.id))
    : allHabits;

  // Select Today's Focus card habit:
  const uncheckedHabits = visibleHabits.filter(h => !state.ev.some(e => e.n === h.id && e.d === today));
  const focusHabit = uncheckedHabits.length > 0 ? uncheckedHabits[0] : visibleHabits[0];
  const isFocusCompleted = focusHabit ? state.ev.some(e => e.n === focusHabit.id && e.d === today) : false;

  // BQ-013: Real-time Schedule & Time-Blocking Focus Summary
  const todayScheduleSummary = useMemo(() => {
    return getTodayFocusSummary(state, today);
  }, [state, today]);

  // Milestone 4 & 5: Active Transformation Focus & Cross-Screen Sync
  const activeCycle = useMemo(() => {
    return (state.transformationCycles || []).find(c => c.status === 'active') || null;
  }, [state.transformationCycles]);

  const activeFocusDomains = useMemo(() => {
    const allD = state.connectedDomains || [];
    if (activeCycle && activeCycle.domainIds.length > 0) {
      return allD.filter(d => activeCycle.domainIds.includes(d.id));
    }
    return allD.slice(0, 3);
  }, [state.connectedDomains, activeCycle]);

  const todayDomainBlocks = useMemo(() => {
    return (state.connectedTimeBlocks || []).filter(
      b => b.date === today && (b.linkedEntityType === 'domain' || b.domainId || b.linkedDomainId)
    );
  }, [state.connectedTimeBlocks, today]);

  const isHabitChecked = (id: string) => state.ev.some(e => e.n === id && e.d === today);
  const getHabitCount = (id: string) => {
    const ev = state.ev.find(e => e.n === id && e.d === today);
    return ev ? ev.c : 0;
  };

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

  // SVG Progress Ring Component
  const ProgressRing = ({
    percent,
    color,
    icon,
    label,
    onClick
  }: {
    percent: number;
    color: string;
    icon: string;
    label: string;
    onClick: () => void;
  }) => {
    const size = 68;
    const strokeWidth = 5;
    const radius = (size - strokeWidth) / 2;
    const circumference = radius * 2 * Math.PI;
    const offset = circumference - (percent / 100) * circumference;

    return (
      <button
        onClick={onClick}
        className="flex flex-col items-center gap-1.5 p-2 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] shadow-xs transition-all active:scale-95"
      >
        <div className="relative flex items-center justify-center w-[68px] h-[68px]">
          <svg className="w-full h-full -rotate-90" viewBox={`0 0 ${size} ${size}`}>
            {/* Background Track */}
            <circle
              cx={size / 2}
              cy={size / 2}
              r={radius}
              className="stroke-[var(--border-subtle)]"
              strokeWidth={strokeWidth}
              fill="transparent"
            />
            {/* Progress Arc */}
            <circle
              cx={size / 2}
              cy={size / 2}
              r={radius}
              stroke={color}
              strokeWidth={strokeWidth}
              strokeDasharray={circumference}
              strokeDashoffset={offset}
              strokeLinecap="round"
              fill="transparent"
              className="transition-all duration-500 ease-out"
            />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center">
            <span className="text-sm">{icon}</span>
            <span className="text-[11px] font-mono font-bold text-[var(--text-primary)]">
              {percent}%
            </span>
          </div>
        </div>
        <span className="text-[11px] font-bold text-[var(--text-secondary)]">{label}</span>
      </button>
    );
  };

  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good morning,' : hour < 18 ? 'Good afternoon,' : 'Good evening,';
  const subGreeting = state.isDarkMode ? 'Keep going!' : "You're doing great!";

  // Today's completed tasks count towards daily 3 key focus
  const completedFocusCount = Math.min(3, visibleHabits.filter(h => isHabitChecked(h.id)).length);

  // Next scheduled block for today
  const nextTimeBlock = todayScheduleSummary.activeBlock || todayScheduleSummary.nextUpcomingBlock || (state.connectedTimeBlocks || []).find(b => b.date === today);

  // Next adaptive reminder or alert
  const nextReminder = activeReminders.length > 0 ? activeReminders[0] : null;

  return (
    <div className="flex flex-col gap-4 pb-8">
      {/* 1. Hero Greeting Banner with Sunlit Landscape Artwork & Focus Pill (Exact Reference Design) */}
      <div className="relative overflow-hidden rounded-[2rem] bg-gradient-to-b from-[#FED7AA]/60 via-[#FFEDD5]/40 to-[#FAF5EE] dark:from-[#2D2318] dark:via-[#1E1A17] dark:to-[#161412] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] p-4 sm:p-5 transition-all">
        {/* Decorative Sunlit Sky / Mountain Landscape Art Layer */}
        <div className="relative h-28 sm:h-32 w-full rounded-2xl overflow-hidden mb-3.5 bg-gradient-to-tr from-[#EA580C] via-[#F97316] to-[#FDE047] dark:from-[#0F172A] dark:via-[#1E1B4B] dark:to-[#312E81] flex flex-col justify-between p-3.5 sm:p-4 text-white shadow-inner">
          {/* Sky Artwork Elements (SVG Vector) */}
          <div className="absolute inset-0 pointer-events-none opacity-40">
            {state.isDarkMode ? (
              // Night Sky with Crescent Moon & Stars
              <svg className="w-full h-full" viewBox="0 0 320 120" preserveAspectRatio="none">
                <path d="M260,25 A12,12 0 1,0 272,37 A10,10 0 1,1 260,25 Z" fill="#FEF08A" />
                <circle cx="50" cy="30" r="1.5" fill="#FFFFFF" />
                <circle cx="110" cy="20" r="1" fill="#FFFFFF" />
                <circle cx="180" cy="40" r="1.5" fill="#FFFFFF" />
                <circle cx="220" cy="18" r="1" fill="#FFFFFF" />
                <circle cx="290" cy="45" r="1" fill="#FFFFFF" />
                {/* Mountain Silhouette */}
                <polygon points="0,120 70,75 140,110 210,65 280,95 320,80 320,120" fill="#090D16" opacity="0.8" />
              </svg>
            ) : (
              // Sunlit Golden Sunrise & Lake Reflection
              <svg className="w-full h-full" viewBox="0 0 320 120" preserveAspectRatio="none">
                {/* Rising Sun */}
                <circle cx="250" cy="45" r="28" fill="#FEF08A" opacity="0.9" />
                <circle cx="250" cy="45" r="42" fill="#FDE047" opacity="0.4" />
                {/* Mountain Silhouette */}
                <polygon points="0,120 50,70 120,105 180,60 250,90 320,70 320,120" fill="#9A3412" opacity="0.45" />
                <polygon points="30,120 100,80 160,115 220,75 290,100 320,90 320,120" fill="#7C2D12" opacity="0.6" />
                {/* Water Shimmer Base */}
                <rect x="0" y="105" width="320" height="15" fill="#EA580C" opacity="0.5" />
              </svg>
            )}
          </div>

          {/* Greeting Typography */}
          <div className="relative z-10">
            <h2 className="text-xl sm:text-2xl font-black text-white tracking-tight drop-shadow-sm">
              {greeting}
            </h2>
            <p className="text-xs sm:text-sm font-semibold text-white/90 drop-shadow-sm">
              {subGreeting}
            </p>
          </div>

          {/* Subtle Streak Badge */}
          <div className="relative z-10 self-end px-2.5 py-1 rounded-full bg-black/25 backdrop-blur-md text-[10px] font-extrabold text-amber-200 border border-white/20 flex items-center gap-1">
            <Flame className="w-3.5 h-3.5 fill-amber-300 text-amber-300" />
            <span>{state.dailyThreeStreak.cur} Day Streak</span>
          </div>
        </div>

        {/* Embedded Glass Card: Today's Focus with Circular 1/3 Badge */}
        <div
          onClick={() => {
            soundManager.playChime('click');
            if (focusHabit) {
              toggleHabit(focusHabit.id);
            }
          }}
          className="relative z-10 flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card)]/90 backdrop-blur-md border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-all cursor-pointer shadow-xs active:scale-99"
        >
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-3 h-3 rounded-full bg-[var(--accent-amber)] animate-pulse shrink-0" />
            <div className="min-w-0">
              <div className="text-[10px] font-black uppercase tracking-wider text-[var(--accent-amber)]">
                Today's Focus
              </div>
              <h3 className="text-xs sm:text-sm font-black text-[var(--text-primary)] truncate mt-0.5">
                {focusHabit ? focusHabit.n : 'Complete 3 key tasks'}
              </h3>
            </div>
          </div>

          {/* Circular Badge Counter: 1/3 */}
          <div className="flex items-center gap-2 shrink-0">
            <div className="w-10 h-10 rounded-full bg-[var(--accent-amber-light)] border-2 border-[var(--accent-amber)] text-[var(--accent-amber)] flex items-center justify-center text-xs font-black shadow-xs">
              {completedFocusCount}/3
            </div>
          </div>
        </div>
      </div>

      {/* 2. Quick Access: 4 Circular Buttons Row (Exact Reference Design) */}
      <div className="flex flex-col gap-1.5 px-1">
        <span className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
          Quick Access
        </span>
        <div className="grid grid-cols-4 gap-2.5 sm:gap-4 py-1">
          {/* Button 1: Tasks */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              openQuickAdd('task');
            }}
            className="flex flex-col items-center gap-1.5 group active:scale-95 transition-transform"
          >
            <div className="w-13 h-13 sm:w-14 sm:h-14 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 text-amber-600 dark:text-amber-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Check className="w-6 h-6 stroke-[3]" />
            </div>
            <span className="text-[11px] font-bold text-[var(--text-primary)]">Tasks</span>
          </button>

          {/* Button 2: Time Block */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('timeblocking');
            }}
            className="flex flex-col items-center gap-1.5 group active:scale-95 transition-transform"
          >
            <div className="w-13 h-13 sm:w-14 sm:h-14 rounded-2xl bg-orange-50 dark:bg-orange-950/40 border border-orange-200 dark:border-orange-800 text-orange-600 dark:text-orange-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <Clock className="w-6 h-6 stroke-[2.4]" />
            </div>
            <span className="text-[11px] font-bold text-[var(--text-primary)]">Time Block</span>
          </button>

          {/* Button 3: Goals */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('growth');
            }}
            className="flex flex-col items-center gap-1.5 group active:scale-95 transition-transform"
          >
            <div className="w-13 h-13 sm:w-14 sm:h-14 rounded-2xl bg-yellow-50 dark:bg-yellow-950/40 border border-yellow-200 dark:border-yellow-800 text-yellow-600 dark:text-yellow-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <span className="text-xl">🎯</span>
            </div>
            <span className="text-[11px] font-bold text-[var(--text-primary)]">Goals</span>
          </button>

          {/* Button 4: Learn */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('learn');
            }}
            className="flex flex-col items-center gap-1.5 group active:scale-95 transition-transform"
          >
            <div className="w-13 h-13 sm:w-14 sm:h-14 rounded-2xl bg-purple-50 dark:bg-purple-950/40 border border-purple-200 dark:border-purple-800 text-purple-600 dark:text-purple-400 flex items-center justify-center shadow-xs group-hover:scale-105 transition-all">
              <span className="text-xl">🎓</span>
            </div>
            <span className="text-[11px] font-bold text-[var(--text-primary)]">Learn</span>
          </button>
        </div>
      </div>

      {/* 3. Next Up Schedule Highlights Cards (Exact Reference Design) */}
      <div className="flex flex-col gap-2.5">
        {/* Next Time Block Card */}
        <div
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('timeblocking');
          }}
          className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-all cursor-pointer shadow-xs active:scale-99"
        >
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-orange-100 dark:bg-orange-950/40 text-orange-600 dark:text-orange-400 flex items-center justify-center text-base font-bold shrink-0">
              <Clock className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="min-w-0">
              <div className="text-[10px] font-mono text-[var(--accent-amber)] font-bold uppercase">
                Time Block • {nextTimeBlock ? `${nextTimeBlock.startTime} – ${nextTimeBlock.endTime || 'Next'}` : '9:00 – 10:00 AM'}
              </div>
              <h4 className="text-xs sm:text-sm font-bold text-[var(--text-primary)] truncate mt-0.5">
                {nextTimeBlock ? nextTimeBlock.title : 'Deep Work & Project Flow'}
              </h4>
            </div>
          </div>
          <div className="w-8 h-8 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] shrink-0 ml-2">
            <ChevronRight className="w-4 h-4" />
          </div>
        </div>

        {/* Next Reminder Card */}
        <div
          onClick={() => {
            soundManager.playChime('click');
            setIsReminderModalOpen(true);
          }}
          className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] transition-all cursor-pointer shadow-xs active:scale-99"
        >
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-emerald-100 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 flex items-center justify-center text-base font-bold shrink-0">
              <span className="text-lg">🏋️</span>
            </div>
            <div className="min-w-0">
              <div className="text-[10px] font-mono text-[var(--accent-sage)] font-bold uppercase">
                Next Reminder • {nextReminder ? nextReminder.dueTimeLabel : '2:00 PM'}
              </div>
              <h4 className="text-xs sm:text-sm font-bold text-[var(--text-primary)] truncate mt-0.5">
                {nextReminder ? nextReminder.title : 'Calisthenics & Movement Session'}
              </h4>
            </div>
          </div>
          <div className="w-8 h-8 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] shrink-0 ml-2">
            <ChevronRight className="w-4 h-4" />
          </div>
        </div>
      </div>

      {/* 4. Pillar Equilibrium (Balanced Visual Rings) */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        <div className="flex items-center justify-between mb-2 px-1">
          <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
            Pillar Equilibrium ({activePillars.length} Domains)
          </span>
          <button
            onClick={() => setActiveTab('growth')}
            className="text-[11px] font-bold text-[var(--accent-sage)] hover:underline flex items-center gap-0.5"
          >
            Manage <ChevronRight className="w-3 h-3" />
          </button>
        </div>

        <div className="flex gap-2.5 overflow-x-auto pb-1 scrollbar-none sm:grid sm:grid-cols-3 md:grid-cols-6">
          {pillarProgressList.map(item => (
            <div key={item.pillar.id} className="shrink-0 min-w-[95px] sm:min-w-0">
              <ProgressRing
                percent={item.percent}
                color={item.color}
                icon={item.pillar.e}
                label={item.pillar.n}
                onClick={() => {
                  soundManager.playChime('click');
                  togglePillar(item.pillar.id);
                }}
              />
            </div>
          ))}
        </div>
      </div>

      {/* Progression Lab Active Targets Widget */}
      <TodayProgressCard />

      {/* 4. Short Daily Habit Checklist */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm">
        <div className="flex items-center justify-between mb-3 px-1">
          <div className="flex items-center gap-2">
            <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
              Daily Habits Checklist
            </span>
            <span className="text-[11px] font-mono text-[var(--accent-sage)] font-bold">
              {visibleHabits.filter(h => isHabitChecked(h.id)).length}/{visibleHabits.length} Done
            </span>
          </div>

          <div className="flex items-center gap-1.5">
            <button
              onClick={() => {
                soundManager.playChime('click');
                openQuickAdd('task');
              }}
              className="py-1.5 px-3 min-h-[38px] rounded-xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-[11px] font-bold flex items-center gap-1 transition-all active:scale-95 shadow-xs"
            >
              <Plus className="w-3.5 h-3.5 stroke-[3]" />
              <span>Quick Add</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsEditChecklistOpen(true);
              }}
              className="py-1.5 px-3 min-h-[38px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--accent-amber)] flex items-center gap-1 transition-all active:scale-95"
            >
              <Edit3 className="w-3.5 h-3.5" />
              <span>Edit</span>
            </button>
          </div>
        </div>

        <div className="flex flex-col gap-2">
          {visibleHabits.slice(0, 6).map(habit => {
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
                  <span className="text-xl shrink-0">{habit.e}</span>
                  <div className="min-w-0">
                    <div
                      className={`text-xs font-bold truncate transition-colors ${
                        checked ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                      }`}
                    >
                      {habit.n}
                    </div>
                    {habit.ifThenAnchor && (
                      <div className="text-[10px] text-[var(--text-muted)] truncate mt-0.5">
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
                      className="w-10 h-10 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center active:scale-90"
                    >
                      <Minus className="w-4 h-4" />
                    </button>
                    <span className="w-8 text-center text-xs font-mono font-bold text-[var(--text-primary)]">
                      {count}/{habit.g}
                    </span>
                    <button
                      onClick={() => incrementCountHabit(habit.id, 1)}
                      aria-label="Increase count"
                      className="w-10 h-10 rounded-xl bg-[var(--accent-sage)] text-white flex items-center justify-center active:scale-90 shadow-xs"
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
                    className={`w-11 h-11 rounded-xl flex items-center justify-center transition-all active:scale-90 ${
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

        {/* Edit / Manage All Habits Footer Link */}
        <button
          onClick={() => {
            soundManager.playChime('click');
            setIsEditChecklistOpen(true);
          }}
          className="w-full mt-2.5 py-2.5 px-3 min-h-[44px] rounded-2xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center gap-1.5 transition-all"
        >
          <Settings2 className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
          <span>Customize Habits Checklist ({allHabits.length} total)</span>
        </button>
      </div>

      {/* 5. One Primary Action */}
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
    </div>
  );
};
