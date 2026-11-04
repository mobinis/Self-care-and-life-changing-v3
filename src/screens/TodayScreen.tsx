import React, { useState, useMemo } from 'react';
import { useApp } from '../context/AppContext';
import { DateUtils } from '../utils/dateUtils';
import { Check, Flame, Sparkles, ChevronRight, Play, Plus, Minus, ArrowRight, Edit3, Settings2 } from 'lucide-react';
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

  return (
    <div className="flex flex-col gap-4 pb-6">
      {/* 1. Compact Greeting & Level / XP Summary */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)]">
        <div className="flex items-center justify-between mb-2.5">
          <div>
            <div className="flex items-center gap-2">
              <span className="w-2.5 h-2.5 rounded-full bg-[var(--accent-sage)] animate-pulse" />
              <h2 className="text-base font-black text-[var(--text-primary)] tracking-tight">
                Good day, Sentinel
              </h2>
            </div>
            <p className="text-[11px] font-medium text-[var(--text-muted)] mt-0.5">
              {rankTitle} • Level {level}
            </p>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={toggleLowEnergy}
              className={`py-1.5 px-3 min-h-[44px] rounded-xl border text-xs font-bold transition-all active:scale-95 flex items-center gap-1.5 ${
                state.lowEnergyMode
                  ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--accent-sage)]'
                  : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {state.lowEnergyMode ? '🌿 Low-Energy' : '⚡ Essentials'}
            </button>
          </div>
        </div>

        {/* Level XP Bar */}
        <div className="flex items-center gap-2.5 mt-1.5">
          <div className="flex-1 h-2 rounded-full bg-[var(--border-subtle)] overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-[var(--accent-sage)] to-[var(--accent-amber)] rounded-full transition-all duration-500"
              style={{ width: `${Math.min(100, Math.round((currentXp / neededXp) * 100))}%` }}
            />
          </div>
          <span className="text-[11px] font-mono font-bold text-[var(--accent-amber)] tabular-nums">
            {currentXp}/{neededXp} XP
          </span>
        </div>
      </div>

      {/* On-Device AI Copilot Quick Launcher Bar */}
      <div
        onClick={() => {
          soundManager.playChime('click');
          setIsCopilotOpen(true);
        }}
        className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] cursor-pointer transition-all active:scale-99 shadow-xs"
      >
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center text-lg font-bold shrink-0">
            🤖
          </div>
          <div>
            <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
              <span>On-Device AI Copilot</span>
              <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-mono font-bold">
                100% Offline
              </span>
            </div>
            <div className="text-[11px] text-[var(--text-muted)]">
              Autonomous offline tool calling: schedule time blocks, log sets & break down goals
            </div>
          </div>
        </div>
        <span className="text-xs font-bold text-[var(--accent-sage)] flex items-center gap-1 shrink-0">
          Open <ArrowRight className="w-3.5 h-3.5" />
        </span>
      </div>
      {/* 2. BQ-013: Cross-Screen Schedule & Focus Widget */}
      {/* 2. BQ-013: Cross-Screen Schedule & Focus Widget */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col gap-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <span className="text-xl p-1.5 rounded-xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)]">⏱️</span>
            <div>
              <h3 className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider">
                Today's Timeline & Schedule
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                {todayScheduleSummary.totalBlocks > 0
                  ? `${todayScheduleSummary.completedBlocks} of ${todayScheduleSummary.totalBlocks} blocks completed (${todayScheduleSummary.completionPercent}%)`
                  : 'No scheduled blocks yet for today'}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5">
            <button
              onClick={() => openQuickAdd('timeblock')}
              className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--accent-amber)] hover:border-[var(--accent-amber)] flex items-center gap-1 transition-all"
              title="Add Block"
            >
              <Plus className="w-3.5 h-3.5 stroke-[2.5]" />
              <span>Block</span>
            </button>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 text-xs font-bold text-[var(--accent-sage)] hover:bg-[var(--accent-sage)] hover:text-white transition-all flex items-center gap-1"
            >
              <span>View</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {/* Progress Bar */}
        {todayScheduleSummary.totalBlocks > 0 && (
          <div className="w-full h-2 rounded-full bg-[var(--border-subtle)] overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-[var(--accent-sage)] to-[var(--accent-amber)] transition-all duration-300"
              style={{ width: `${todayScheduleSummary.completionPercent}%` }}
            />
          </div>
        )}

        {/* Active Block OR Upcoming Block Spotlight */}
        {todayScheduleSummary.activeBlock ? (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-sunlit)] border border-[var(--accent-amber)]/40 flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-[var(--accent-amber)] animate-pulse" />
                <span className="text-[10px] font-black uppercase tracking-wider text-[var(--accent-amber)] font-mono">
                  ACTIVE NOW ({todayScheduleSummary.activeBlock.startTime} – {todayScheduleSummary.activeBlock.endTime})
                </span>
              </div>
              <h4 className="text-xs font-bold text-[var(--text-primary)] mt-1 truncate">
                {todayScheduleSummary.activeBlock.title}
              </h4>
            </div>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold shadow-xs hover:opacity-90 flex items-center gap-1 shrink-0"
            >
              <span>🎯 Focus</span>
            </button>
          </div>
        ) : todayScheduleSummary.nextUpcomingBlock ? (
          <div className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="text-[10px] font-mono text-[var(--accent-amber)] font-bold">
                NEXT UP AT {todayScheduleSummary.nextUpcomingBlock.startTime} ({todayScheduleSummary.nextUpcomingBlock.durationMinutes ?? todayScheduleSummary.nextUpcomingBlock.estimatedDurationMinutes ?? 30}m)
              </div>
              <h4 className="text-xs font-bold text-[var(--text-primary)] truncate mt-0.5">
                {todayScheduleSummary.nextUpcomingBlock.title}
              </h4>
            </div>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeblocking');
              }}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--accent-amber)] hover:border-[var(--accent-amber)] text-xs font-bold shrink-0"
            >
              Open
            </button>
          </div>
        ) : null}
      </div>

      {/* 2a. Milestone 4 & 5: Active Transformation Focus Card */}
      {activeFocusDomains.length > 0 && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] relative overflow-hidden">
          <div className="flex items-center justify-between mb-2.5">
            <div className="flex items-center gap-2">
              <span className="py-0.5 px-2.5 rounded-full bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 text-[10px] font-mono font-bold text-[var(--accent-sage)] uppercase tracking-wider">
                {activeCycle ? `${activeCycle.cycleDuration === 'custom' ? `${activeCycle.customDays || 30}-Day` : `${activeCycle.cycleDuration}-Day`} Sprint` : 'Personal Transformation Focus'}
              </span>
              {activeCycle && (
                <span className="text-[10px] text-[var(--text-muted)] font-mono">
                  Started {activeCycle.startDate}
                </span>
              )}
            </div>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('studio');
              }}
              className="text-xs font-bold text-[var(--accent-sage)] hover:underline flex items-center gap-1"
            >
              <span>Studio</span>
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>

          {/* Active Domains with 1-Tap Quick Action */}
          <div className="flex flex-col gap-2 mt-2">
            <div className="flex items-center gap-2.5 overflow-x-auto pb-1 scrollbar-none">
              {activeFocusDomains.map(d => {
                const presets = getDomainPresets(d.key);
                const quickPreset = presets[0];
                return (
                  <div
                    key={d.id}
                    className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] shrink-0 flex items-center gap-2.5 min-w-[220px]"
                  >
                    <span className="text-xl p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shrink-0">
                      {d.icon}
                    </span>
                    <div className="min-w-0 flex-1">
                      <h4 className="text-xs font-bold text-[var(--text-primary)] truncate">
                        {d.name}
                      </h4>
                      <p className="text-[10px] text-[var(--text-muted)] truncate">
                        {d.desiredOutcome || d.vision}
                      </p>
                    </div>

                    {quickPreset && (
                      <button
                        onClick={() => {
                          scheduleDomainAction(
                            d.id,
                            quickPreset.title,
                            quickPreset.durationMinutes,
                            today,
                            quickPreset.defaultStartTime || '11:00'
                          );
                        }}
                        className="py-1 px-2.5 min-h-[36px] rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] hover:bg-[var(--accent-sage)] hover:text-white transition-all text-[11px] font-bold shrink-0 flex items-center gap-1"
                        title={`Schedule ${quickPreset.title} (${quickPreset.durationMinutes}m)`}
                      >
                        <Plus className="w-3 h-3 stroke-[2.5]" />
                        <span>{quickPreset.durationMinutes}m</span>
                      </button>
                    )}
                  </div>
                );
              })}
            </div>

            {/* Today's Transformation Block if scheduled */}
            {todayDomainBlocks.length > 0 && (
              <div className="p-3 rounded-2xl bg-[var(--accent-sage-light)]/40 border border-[var(--accent-sage)]/30 flex items-center justify-between gap-2">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span className="text-sm">🌟</span>
                  <div className="min-w-0">
                    <span className="text-[10px] font-mono text-[var(--accent-sage)] font-bold">
                      TODAY'S SCHEDULED PROTOCOL
                    </span>
                    <h5 className="text-xs font-bold text-[var(--text-primary)] truncate">
                      {todayDomainBlocks[0].title} ({todayDomainBlocks[0].startTime} – {todayDomainBlocks[0].endTime})
                    </h5>
                  </div>
                </div>

                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('timeblocking');
                  }}
                  className="py-1 px-3 min-h-[36px] rounded-xl bg-[var(--accent-sage)] text-white text-[11px] font-bold hover:opacity-90 shrink-0"
                >
                  View Block
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* 2. Today's Focus Card */}
      {focusHabit && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm">
          <div className="flex items-center justify-between mb-2">
            <div className="flex items-center gap-1.5">
              <span className="text-xs px-2.5 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-black uppercase tracking-wider text-[10px]">
                🎯 Today's Focus
              </span>
              {focusHabit.importance === 'critical' && (
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/30 text-[var(--accent-amber)] font-bold">
                  Critical Anchor
                </span>
              )}
            </div>
            <div className="flex items-center gap-1 text-[11px] font-bold text-[var(--accent-amber)]">
              <Flame className="w-3.5 h-3.5 fill-current" />
              <span>{state.dailyThreeStreak.cur}d streak</span>
            </div>
          </div>

          <div className="flex items-center justify-between gap-3 mt-1">
            <div className="flex items-center gap-3 min-w-0">
              <span className="text-2xl p-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] shrink-0">
                {focusHabit.e}
              </span>
              <div className="min-w-0">
                <h3 className="text-sm font-black text-[var(--text-primary)] truncate">
                  {focusHabit.n}
                </h3>
                <p className="text-[11px] text-[var(--text-muted)] mt-0.5 truncate">
                  {focusHabit.ifThenAnchor || 'Anchor into your highest-energy window today'}
                </p>
              </div>
            </div>

            <button
              onClick={() => {
                soundManager.playChime('success');
                toggleHabit(focusHabit.id);
              }}
              aria-label={isFocusCompleted ? "Completed focus habit" : "Complete focus habit"}
              className={`min-w-[48px] min-h-[48px] rounded-2xl flex items-center justify-center transition-all active:scale-95 shrink-0 ${
                isFocusCompleted
                  ? 'bg-[var(--accent-sage)] text-white shadow-md'
                  : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:border-[var(--accent-sage)]'
              }`}
            >
              <Check className={`w-6 h-6 stroke-[3] ${isFocusCompleted ? 'scale-110' : 'opacity-40'}`} />
            </button>
          </div>
        </div>
      )}

      {/* 2b. High-Priority Mindful Cue Banner */}
      {activeReminders.length > 0 && (
        <div
          onClick={() => {
            soundManager.playChime('click');
            setIsReminderModalOpen(true);
          }}
          className="p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--accent-amber)]/40 hover:border-[var(--accent-amber)] cursor-pointer transition-all flex items-center justify-between gap-3 shadow-xs"
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <span className="text-xl p-2 rounded-xl bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/30 text-[var(--accent-amber)]">
              {activeReminders[0].icon}
            </span>
            <div className="min-w-0">
              <div className="flex items-center gap-1.5">
                <span className="text-xs font-bold text-[var(--text-primary)] truncate">
                  {activeReminders[0].title}
                </span>
                <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--accent-amber-light)] text-[var(--accent-amber)] font-extrabold uppercase">
                  {activeReminders[0].dueTimeLabel}
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-muted)] truncate mt-0.5">
                {activeReminders[0].message}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-1 shrink-0">
            {activeReminders.length > 1 && (
              <span className="text-[10px] font-bold text-[var(--text-muted)]">+{activeReminders.length - 1}</span>
            )}
            <ChevronRight className="w-4 h-4 text-[var(--text-muted)]" />
          </div>
        </div>
      )}

      {/* 3. Dynamic Pillar Progress Rings */}
      <div>
        <div className="flex items-center justify-between px-1 mb-2">
          <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
            Pillar Equilibrium ({activePillars.length} Domains)
          </span>
          <button
            onClick={() => setActiveTab('growth')}
            className="text-[11px] font-bold text-[var(--accent-sage)] hover:underline flex items-center gap-0.5 min-h-[36px] items-center"
          >
            Manage Pillars <ChevronRight className="w-3 h-3" />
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
