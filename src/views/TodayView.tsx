import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  BookMarked,
  BookOpen,
  Bot,
  Brain,
  Calendar,
  Check,
  Clock,
  Coins,
  Compass,
  Dumbbell,
  Flame,
  Grid2x2,
  Heart,
  Landmark,
  Layers,
  Pause,
  Play,
  Plus,
  Puzzle,
  Scale,
  Shield,
  SlidersHorizontal,
  Sparkles,
  Sunrise,
  Timer,
  Wind,
} from 'lucide-react';
import { CategoryIconTile } from '../components/BrandMark';
import type { ToolkitTabId } from '../components/RealLifeToolkit';
import { bandCssColor } from '../components/SvgVisuals';
import { categoryMeta } from '../engines/almanacCalendar';
import { computeDailyPaceStatus } from '../engines/gamificationEngine';
import {
  calculateEndTime,
  computeCircadianFitPct,
  computeProgression,
  findTimelineGaps,
  formatMinutes,
  parseTimeToMinutes,
  resolveCurrentSkyPhase,
  todayStr,
} from '../engines/scienceAndSky';
import { computeWholeLifePortfolioSummary } from '../engines/wholeLifeEngine';
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockTask, TimeBlockingModeId } from '../types';

type TodayHomeTab = 'now' | 'agenda' | 'pulse' | 'hubs';

const CairnStackSvg: React.FC<{ doneRatio: number }> = ({ doneRatio }) => {
  const filled = Math.max(1, Math.min(5, Math.round(doneRatio * 5)));
  const stones = [
    { y: 74, w: 66, h: 15, rx: 7.5 },
    { y: 58, w: 54, h: 14, rx: 7 },
    { y: 44, w: 42, h: 13, rx: 6.5 },
    { y: 31, w: 32, h: 12, rx: 6 },
    { y: 19, w: 22, h: 11, rx: 5.5 },
  ];
  return (
    <svg viewBox="0 0 100 100" className="h-24 w-24 shrink-0" aria-hidden="true">
      <line x1="16" y1="92" x2="84" y2="92" stroke="var(--line-strong)" strokeWidth="1.5" strokeLinecap="round" />
      {stones.map((s, idx) => {
        const isLit = idx < filled;
        return (
          <rect
            key={s.y}
            x={50 - s.w / 2}
            y={s.y}
            width={s.w}
            height={s.h}
            rx={s.rx}
            fill={isLit ? (idx === filled - 1 ? 'var(--ember)' : 'var(--primary)') : 'var(--surface-sunken)'}
            stroke={isLit ? 'none' : 'var(--line-strong)'}
            strokeWidth={isLit ? 0 : 1}
          />
        );
      })}
    </svg>
  );
};

export const TodayView: React.FC<{
  onNavigate: (route: SanctuaryRouteId, hub?: GrowthHubId, tbMode?: TimeBlockingModeId) => void;
  onOpenBreathPacer: () => void;
  onOpenRewardStore: () => void;
  onOpenToolkit?: (tab: ToolkitTabId) => void;
}> = ({ onNavigate, onOpenBreathPacer, onOpenRewardStore, onOpenToolkit }) => {
  const habitCategory = (h: { p?: string; n?: string }): string => {
    const hay = `${h.p ?? ''} ${h.n ?? ''}`.toLowerCase();
    if (/body|health|walk|mobility|daylight|hydration|workout|sleep|gym/.test(hay)) return 'health';
    if (/learn|feynman|study|read|book|recall|mindmap/.test(hay)) return 'learning';
    if (/people|relationship|check-in|warm|social|family|care/.test(hay)) return 'relationships';
    if (/rest|evening|shutdown|journal|wind|calm|breath/.test(hay)) return 'rest';
    if (/work|craft|deep|focus|sprint|project/.test(hay)) return 'deep-work';
    return 'systems';
  };

  const {
    state,
    toggleMvdMode,
    logHabit,
    addHabit,
    toggleBlockComplete,
    startFocusTimer,
    pauseResumeFocusTimer,
    finishActiveTimer,
    extendActiveTimer,
    updateBlock,
    autoSlotBlock,
    createTimeBlock,
    logLifeSystemAction,
    toggleFutureHorizonPlan,
    runOfflinePlugin,
    completeMorningRoutine,
    logAntiGoalCleanDay,
    showToast,
  } = useAppStore();

  const [activeTab, setActiveTab] = useState<TodayHomeTab>('now');
  const [addingHabit, setAddingHabit] = useState(false);
  const [newHabitName, setNewHabitName] = useState('');
  const [newHabitPillar, setNewHabitPillar] = useState('work');
  const [newHabitCue, setNewHabitCue] = useState('');

  // Unified Agenda Quick Add & Move drawer state
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const [quickTitle, setQuickTitle] = useState('');
  const [quickDuration, setQuickDuration] = useState(30);
  const [quickPlacement, setQuickPlacement] = useState<'next_free' | 'custom' | 'pool'>('next_free');
  const [quickTime, setQuickTime] = useState('');
  const [movingBlockId, setMovingBlockId] = useState<string | null>(null);
  const [showCompletedArchive, setShowCompletedArchive] = useState(false);

  const today = todayStr();
  const now = new Date();
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const dateFmt = now.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
  const greeting =
    now.getHours() < 12 ? 'Good morning' : now.getHours() < 17 ? 'Good afternoon' : 'Good evening';

  const { band } = resolveCurrentSkyPhase(nowMinutes, state.circadianConfig);
  const prog = useMemo(() => computeProgression(state.ev), [state.ev]);
  const isLowEnergy = state.lowEnergyMode || state.mvdModeEnabled;

  const todayEvents = useMemo(() => state.ev.filter((e) => e.d === today), [state.ev, today]);
  const habitCounts = useMemo(() => {
    const map: Record<string, number> = {};
    for (const e of todayEvents) {
      map[e.n] = (map[e.n] ?? 0) + e.c;
    }
    return map;
  }, [todayEvents]);

  const allHabits = useMemo(
    () => state.nodes.filter((n) => n.nature === 'habit' && !n.archived),
    [state.nodes]
  );
  const visibleHabits = useMemo(
    () => (isLowEnergy ? allHabits.filter((h) => h.isEssentialMvd) : allHabits),
    [allHabits, isLowEnergy]
  );
  const habitsDone = allHabits.filter((h) => (habitCounts[h.id] ?? 0) >= h.g).length;

  const todayBlocks = useMemo(
    () =>
      state.timeBlocks
        .filter((b) => b.date === today && b.inTimeline && b.status !== 'skipped')
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [state.timeBlocks, today]
  );
  const openBlocks = useMemo(() => todayBlocks.filter((b) => !b.completed), [todayBlocks]);
  const completedTodayBlocks = useMemo(() => todayBlocks.filter((b) => b.completed), [todayBlocks]);

  const skyFit = useMemo(
    () => computeCircadianFitPct(todayBlocks, state.circadianConfig),
    [todayBlocks, state.circadianConfig]
  );
  const openGaps = useMemo(
    () => findTimelineGaps(state.timeBlocks, today, state.circadianConfig, 15),
    [state.timeBlocks, today, state.circadianConfig]
  );
  const unscheduledPool = useMemo(
    () => state.timeBlocks.filter((b) => !b.inTimeline && !b.completed && (b.date === today || !b.date)),
    [state.timeBlocks, today]
  );

  const activeTimerBlock: TimeBlockTask | undefined = useMemo(
    () => (state.activeTimer ? state.timeBlocks.find((b) => b.id === state.activeTimer?.blockId) : undefined),
    [state.activeTimer, state.timeBlocks]
  );

  const focalBlock = useMemo(() => {
    return (
      openBlocks.find((b) => {
        const s = parseTimeToMinutes(b.scheduledTime);
        return nowMinutes >= s && nowMinutes < s + b.estimatedDurationMinutes;
      }) ?? openBlocks[0]
    );
  }, [openBlocks, nowMinutes]);

  const primarySystem = state.systems[0];
  const dueRecallCount = state.learnedItems.filter((l) => l.nextReviewDate <= today).length;
  const activePlugins = state.plugins.filter((p) => p.enabled && p.slot === 'today');
  const activeCycles = state.transformationCycles.filter((c) => c.status === 'active').length;

  const streakDays = useMemo(() => {
    const activeDates = new Set(state.ev.map((e) => e.d));
    let streak = 0;
    const cursor = new Date(`${today}T00:00:00`);
    for (let i = 0; i < 30; i++) {
      const iso = `${cursor.getFullYear()}-${String(cursor.getMonth() + 1).padStart(2, '0')}-${String(
        cursor.getDate()
      ).padStart(2, '0')}`;
      if (activeDates.has(iso)) streak++;
      else if (i > 0) break;
      cursor.setDate(cursor.getDate() - 1);
    }
    return streak;
  }, [state.ev, today]);

  const pace = useMemo(() => computeDailyPaceStatus(state, today), [state, today]);
  const pacePct = Math.min(100, Math.round((pace.awardedXpToday / Math.max(1, pace.hardCap)) * 100));
  const morningDoneToday = state.morningRoutine?.lastCompletedDate === today;

  const openAgendaCount = openBlocks.length;
  const totalDayUnits = Math.max(1, allHabits.length + todayBlocks.length);
  const doneDayUnits = habitsDone + completedTodayBlocks.length;
  const dayRatio = Math.min(1, doneDayUnits / totalDayUnits);

  // Derived SDT 3-Need Nourishment Pulse (from real state)
  const sdtNeeds = useMemo(() => {
    const autonomy = Math.min(100, Math.round(45 + state.systems.length * 10 + (isLowEnergy ? 15 : 0) + (state.jr.length > 0 ? 15 : 0)));
    const competence = Math.min(100, Math.round(dayRatio * 65 + Math.min(35, state.learnedItems.length * 5)));
    const relatedCount = state.relationshipContacts?.length ?? 0;
    const relatedness = Math.min(100, Math.round(35 + relatedCount * 14 + state.jr.slice(0, 3).length * 6));
    return [
      { label: 'Autonomy', pct: autonomy, hint: 'Choice & self-paced scope', color: 'var(--cat-mind)' },
      { label: 'Competence', pct: competence, hint: `${doneDayUnits}/${totalDayUnits} anchors completed`, color: 'var(--ember)' },
      { label: 'Relatedness', pct: relatedness, hint: `${relatedCount} active bond(s)`, color: 'var(--cat-people)' },
    ];
  }, [state.systems.length, state.jr.length, state.learnedItems.length, state.relationshipContacts, isLowEnergy, dayRatio, doneDayUnits, totalDayUnits]);

  const groupedAgenda = useMemo(() => {
    const morning: TimeBlockTask[] = [];
    const afternoon: TimeBlockTask[] = [];
    const evening: TimeBlockTask[] = [];
    for (const blk of openBlocks) {
      const m = parseTimeToMinutes(blk.scheduledTime);
      if (m < 720) morning.push(blk);
      else if (m < 1020) afternoon.push(blk);
      else evening.push(blk);
    }
    return [
      { id: 'morning', label: 'Morning', items: morning },
      { id: 'afternoon', label: 'Afternoon', items: afternoon },
      { id: 'evening', label: 'Evening', items: evening },
    ].filter((g) => g.items.length > 0);
  }, [openBlocks]);

  const handleQuickAddSubmit = () => {
    if (!quickTitle.trim()) return;
    const nextSlot =
      openGaps.find((g) => g.durationMinutes >= quickDuration && parseTimeToMinutes(g.endTime) > nowMinutes)?.startTime ??
      formatMinutes(Math.max(540, Math.ceil((nowMinutes + 5) / 15) * 15));
    createTimeBlock({
      title: quickTitle.trim(),
      date: today,
      scheduledTime:
        quickPlacement === 'pool'
          ? undefined
          : quickPlacement === 'custom' && quickTime
          ? quickTime
          : nextSlot,
      durationMinutes: quickDuration,
      category: 'deep-work',
      energy: isLowEnergy ? 'calm' : 'deep',
      inTimeline: quickPlacement !== 'pool',
    });
    setQuickTitle('');
    setQuickTime('');
    setQuickAddOpen(false);
    setActiveTab('agenda');
  };

  const moveBlockToNextSlot = (blk: TimeBlockTask) => {
    const dur = blk.estimatedDurationMinutes;
    const futureGap = openGaps.find(
      (g) => g.durationMinutes >= dur && parseTimeToMinutes(g.startTime) >= nowMinutes
    );
    const nextStart = futureGap?.startTime ?? formatMinutes(Math.min(1380, Math.ceil((nowMinutes + 15) / 15) * 15));
    updateBlock(blk.id, {
      date: today,
      inTimeline: true,
      scheduledTime: nextStart,
      plannedEndTime: calculateEndTime(nextStart, dur),
    });
    setMovingBlockId(null);
    showToast(`Moved '${blk.title}' to ${nextStart}`);
  };

  const recoverBlock15m = (blk: TimeBlockTask) => {
    const nextStart = formatMinutes(Math.min(1380, Math.ceil((nowMinutes + 5) / 5) * 5));
    updateBlock(blk.id, {
      date: today,
      inTimeline: true,
      scheduledTime: nextStart,
      estimatedDurationMinutes: 15,
      actualDurationMinutes: 15,
      plannedEndTime: calculateEndTime(nextStart, 15),
    });
    setMovingBlockId(null);
    showToast(`Adjusted '${blk.title}' to a gentle 15m start at ${nextStart}`);
  };

  const tabItems: Array<{ id: TodayHomeTab; label: string }> = [
    { id: 'now', label: 'Now' },
    { id: 'agenda', label: openAgendaCount > 0 ? `Agenda (${openAgendaCount})` : 'Agenda' },
    { id: 'pulse', label: 'Pulse' },
    { id: 'hubs', label: 'Hubs' },
  ];

  return (
    <div className="space-y-3">
      {/* ==================== STICKY COMPACT WORKSPACE HEADER (1:1 Native TodayScreen.kt) ==================== */}
      <section className="rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3.5 py-3 sm:px-4 space-y-2.5">
        <div className="flex flex-wrap items-start justify-between gap-2.5">
          <div className="min-w-[160px] flex-1">
            <h1 className="font-display text-[15px] font-semibold leading-tight tracking-tight text-[var(--text)] sm:text-lg">
              {greeting} · {dateFmt}
            </h1>
            <p className="mt-0.5 font-mono-num text-[11px] leading-snug text-[var(--text-3)]">
              {streakDays}d streak · Lv.{prog.level} · {openAgendaCount} open
              <span className="hidden sm:inline"> · {band.shortLabel} ({skyFit}% fit)</span>
            </p>
          </div>
          <div className="flex shrink-0 items-center gap-1.5">
            <button
              type="button"
              onClick={() => onNavigate('ai_hub')}
              aria-label="Open AI Hub and Harness"
              title="AI Hub & Harness V3"
              className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--ember)]/45 bg-[var(--ember-soft)] text-[var(--ember-text)] transition-colors hover:border-[var(--ember)] sm:h-11 sm:w-11"
            >
              <Bot className="h-[18px] w-[18px]" />
            </button>
            <button
              type="button"
              onClick={() => onNavigate('timeblocking', undefined, 'now')}
              aria-label="Start Focus Session"
              title="Start Focus Session"
              className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)] transition-colors hover:border-[var(--line-strong)] sm:h-11 sm:w-11"
            >
              <Timer className="h-[18px] w-[18px]" />
            </button>
            <button
              type="button"
              onClick={() => {
                setQuickAddOpen((o) => !o);
                setActiveTab('agenda');
              }}
              aria-label="Quick Add Time Block"
              title="Quick Add"
              className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-[var(--on-primary)] transition-opacity hover:opacity-90 sm:h-11 sm:w-11"
            >
              <Plus className="h-[18px] w-[18px]" />
            </button>
          </div>
        </div>

        {/* CairnSegmentBar 4-Tab Switcher */}
        <div
          role="tablist"
          aria-label="Home Workspace Tabs"
          className="flex flex-wrap gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-1"
        >
          {tabItems.map((t) => {
            const active = activeTab === t.id;
            return (
              <button
                key={t.id}
                role="tab"
                type="button"
                aria-selected={active}
                onClick={() => setActiveTab(t.id)}
                className={`min-h-[38px] min-w-fit flex-1 whitespace-nowrap rounded-[var(--radius-small)] px-2.5 text-xs font-semibold transition-colors ${
                  active
                    ? 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text)]'
                    : 'border border-transparent text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {t.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* Low-Energy / MVD Banner (shared contextual banner across tabs) */}
      {isLowEnergy && (
        <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--ember)]/40 bg-[var(--ember-soft)] px-3.5 py-2.5 text-xs">
          <div className="flex items-center gap-2 text-[var(--ember-text)]">
            <Shield className="h-4 w-4 shrink-0" />
            <span className="font-medium">
              Low-Energy / Minimum Viable Day active — showing essentials only.
            </span>
          </div>
          <button
            type="button"
            onClick={toggleMvdMode}
            className="font-semibold text-[var(--ember-text)] underline-offset-2 hover:underline"
          >
            Exit
          </button>
        </div>
      )}

      {/* ==================== TAB 1: NOW ==================== */}
      {activeTab === 'now' && (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-12">
          {/* Primary Focus Column */}
          <div className="space-y-3 lg:col-span-7">
            {/* Compact Focus Command Card */}
            <section className="cairn-card space-y-3">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <p className="font-mono-num text-[11px] font-medium text-[var(--text-2)]">
                    {activeTimerBlock ? 'Live focus running' : focalBlock ? 'Next best step' : 'Calm day ready'}
                  </p>
                  <h2 className="mt-0.5 font-display text-xl font-semibold leading-tight tracking-tight text-[var(--text)] break-words">
                    {activeTimerBlock
                      ? activeTimerBlock.title
                      : focalBlock
                      ? focalBlock.title
                      : todayBlocks.length > 0
                      ? 'All scheduled blocks complete'
                      : 'Shape a calm day'}
                  </h2>
                  <p className="mt-0.5 text-xs text-[var(--text-2)]">
                    {activeTimerBlock
                      ? `${state.activeTimer?.phase === 'paused' ? 'Paused' : 'In progress'} · ${band.shortLabel} (${skyFit}% fit)`
                      : focalBlock
                      ? `${focalBlock.scheduledTime}–${focalBlock.plannedEndTime} · ${focalBlock.estimatedDurationMinutes}m · ${band.shortLabel}`
                      : `${habitsDone}/${allHabits.length} practices done · ${dueRecallCount} recall cards due`}
                  </p>
                </div>
                <div className="flex shrink-0 items-center gap-1.5">
                  <button
                    type="button"
                    onClick={onOpenRewardStore}
                    aria-label={`Open Reward Store (${state.coins} coins)`}
                    title="Open Reward Store"
                    className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs font-semibold text-[var(--text)]"
                  >
                    <Coins className="h-3.5 w-3.5 text-[var(--warn)]" />
                    {state.coins}
                  </button>
                </div>
              </div>

              {/* Active Timer Controls or Start Focal Block */}
              {activeTimerBlock ? (
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={pauseResumeFocusTimer}
                    className="inline-flex min-h-[42px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    {state.activeTimer?.phase === 'paused' ? (
                      <>
                        <Play className="h-3.5 w-3.5" /> Resume
                      </>
                    ) : (
                      <>
                        <Pause className="h-3.5 w-3.5" /> Pause
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    onClick={() => extendActiveTimer(10)}
                    className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                  >
                    +10m
                  </button>
                  <button
                    type="button"
                    onClick={() => finishActiveTimer('completed')}
                    className="min-h-[42px] rounded-[var(--radius-ctrl)] bg-[var(--ok)] px-3.5 text-xs font-semibold text-white"
                  >
                    Complete
                  </button>
                </div>
              ) : focalBlock ? (
                <div className="grid grid-cols-3 gap-1.5 sm:flex sm:flex-wrap sm:gap-2">
                  <button
                    type="button"
                    onClick={() => startFocusTimer(focalBlock.id)}
                    className="inline-flex min-h-[40px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)] sm:min-h-[42px] sm:gap-1.5 sm:px-4 sm:text-xs"
                  >
                    <Play className="h-3.5 w-3.5 shrink-0" /> Start Focus
                  </button>
                  <button
                    type="button"
                    onClick={() => recoverBlock15m(focalBlock)}
                    className="inline-flex min-h-[40px] items-center justify-center whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2 text-[11px] font-semibold sm:min-h-[42px] sm:px-3 sm:text-xs"
                  >
                    Recover 15m
                  </button>
                  <button
                    type="button"
                    onClick={() => toggleBlockComplete(focalBlock.id)}
                    className="inline-flex min-h-[40px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[11px] font-semibold sm:min-h-[42px] sm:px-3 sm:text-xs"
                  >
                    <Check className="h-3.5 w-3.5 shrink-0" /> Mark Done
                  </button>
                </div>
              ) : null}

              {/* Daily XP Pace Bar */}
              <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
                <div className="flex items-center justify-between text-[11px]">
                  <span className="font-medium text-[var(--text-2)]">
                    Daily pace · {pace.awardedXpToday}/{pace.hardCap} XP
                  </span>
                  <span className="font-mono-num text-[var(--text-3)]">
                    {pace.tierLabel}
                  </span>
                </div>
                <div className="h-1.5 w-full overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                  <div
                    className="h-full rounded-full transition-all"
                    style={{ width: `${pacePct}%`, backgroundColor: 'var(--ember)' }}
                  />
                </div>
              </div>

              {/* Fast Jumps matching native TodayScreen.kt Now tab */}
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setActiveTab('agenda')}
                  className="flex min-h-[42px] min-w-[170px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2 text-center text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
                >
                  <Calendar className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                  <span>{openAgendaCount > 0 ? `Open Agenda (${openAgendaCount})` : 'Open Agenda'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => onNavigate('ai_hub')}
                  className="flex min-h-[42px] min-w-[170px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2 text-center text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
                >
                  <Bot className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                  <span>AI Harness V3</span>
                </button>
              </div>
            </section>

            {/* Primary Life System Card (Minimum / Standard / Stretch) */}
            {primarySystem && (
              <section className="cairn-card space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <p className="font-mono-num text-[11px] font-medium text-[var(--text-2)]">
                      Primary System · {primarySystem.streakDays}d streak
                    </p>
                    <h3 className="text-sm font-semibold text-[var(--text)]">{primarySystem.name}</h3>
                  </div>
                  <button
                    type="button"
                    onClick={() => onNavigate('growth', 'systems')}
                    className="whitespace-nowrap text-xs font-semibold text-[var(--ember-text)]"
                  >
                    All Systems →
                  </button>
                </div>
                <p className="text-[11px] text-[var(--text-2)]">Cue: {primarySystem.anchorCue}</p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  {(
                    [
                      { level: 'minimum', label: 'Minimum', sub: primarySystem.minimumAction },
                      { level: 'standard', label: 'Standard', sub: primarySystem.standardAction },
                      { level: 'stretch', label: 'Stretch', sub: primarySystem.stretchAction },
                    ] as const
                  ).map((opt) => {
                    const activeToday =
                      primarySystem.lastLoggedDate === today && primarySystem.lastLoggedLevel === opt.level;
                    return (
                      <button
                        key={opt.level}
                        type="button"
                        onClick={() => logLifeSystemAction(primarySystem.id, opt.level)}
                        className={`flex min-h-[60px] flex-col items-start justify-start gap-0.5 rounded-[var(--radius-ctrl)] border p-2.5 text-left transition-colors ${
                          activeToday
                            ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--ember)]'
                        }`}
                      >
                        <span className="text-xs font-semibold text-[var(--text)]">{opt.label}</span>
                        <span className="text-[11px] leading-snug text-[var(--text-2)]">{opt.sub}</span>
                      </button>
                    );
                  })}
                </div>
              </section>
            )}
          </div>

          {/* Right Column: Morning Flow + Steady Anchor Preview */}
          <div className="space-y-3 lg:col-span-5">
            {/* Morning Flow Check-In */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Sunrise className="h-4 w-4 text-[var(--ember-text)]" />
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">Morning Flow</h3>
                    <p className="text-[11px] text-[var(--text-2)]">
                      {morningDoneToday ? 'Completed for today' : `${state.morningRoutine?.steps?.length ?? 3} gentle steps`}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={completeMorningRoutine}
                  className={`min-h-[36px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                    morningDoneToday
                      ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                      : 'bg-[var(--primary)] text-[var(--on-primary)]'
                  }`}
                >
                  {morningDoneToday ? 'Done ✓' : 'Complete'}
                </button>
              </div>
              <p className="text-[11px] leading-relaxed text-[var(--text-2)]">
                Current circadian band: <span className="font-semibold text-[var(--text)]">{band.label}</span> — {band.scienceCue}
              </p>
              <div
                className="h-2 w-full rounded-full"
                style={{ backgroundColor: bandCssColor(band.id) }}
              />
            </section>

            {/* Quick Steady Anchors Preview */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Steady Anchors ({habitsDone}/{allHabits.length})
                </h3>
                <button
                  type="button"
                  onClick={() => setActiveTab('agenda')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  View all →
                </button>
              </div>
              <div className="space-y-1.5">
                {visibleHabits.slice(0, 4).map((h) => {
                  const done = (habitCounts[h.id] ?? 0) >= h.g;
                  return (
                    <button
                      key={h.id}
                      type="button"
                      onClick={() => logHabit(h.id)}
                      className="flex min-h-[44px] w-full items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-left transition-colors"
                      style={{
                        backgroundColor: done ? 'var(--ok-soft)' : 'var(--surface-sunken)',
                        borderColor: done ? 'color-mix(in srgb, var(--ok) 35%, transparent)' : 'var(--line)',
                      }}
                    >
                      <span className={`truncate text-xs font-semibold ${done ? 'text-[var(--ok)]' : 'text-[var(--text)]'}`}>
                        {h.n}
                      </span>
                      <span className={`shrink-0 text-[11px] font-semibold ${done ? 'text-[var(--ok)]' : 'text-[var(--text-2)]'}`}>
                        {done ? 'Done ✓' : 'Check in'}
                      </span>
                    </button>
                  );
                })}
              </div>
            </section>
          </div>
        </div>
      )}

      {/* ==================== TAB 2: AGENDA ==================== */}
      {activeTab === 'agenda' && (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-12">
          {/* Left: Unified Agenda Blocks */}
          <div className="space-y-3 lg:col-span-7">
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <h2 className="font-display text-base font-semibold text-[var(--text)]">
                    Unified Agenda
                  </h2>
                  <p className="text-[11px] text-[var(--text-2)]">
                    {openBlocks.length} open · {completedTodayBlocks.length} completed · {openGaps.length} free window(s)
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setQuickAddOpen((o) => !o)}
                  className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  <Plus className="h-3.5 w-3.5" /> Add Block
                </button>
              </div>

              {quickAddOpen && (
                <div className="cairn-sunken space-y-2 p-3">
                  <input
                    type="text"
                    value={quickTitle}
                    onChange={(e) => setQuickTitle(e.target.value)}
                    placeholder="What deserves a calm block?"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs"
                  />
                  <div className="grid grid-cols-3 gap-2">
                    <select
                      value={quickDuration}
                      onChange={(e) => setQuickDuration(Number(e.target.value))}
                      className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                    >
                      {[15, 25, 30, 45, 60, 90].map((d) => (
                        <option key={d} value={d}>
                          {d} min
                        </option>
                      ))}
                    </select>
                    <select
                      value={quickPlacement}
                      onChange={(e) =>
                        setQuickPlacement(e.target.value as 'next_free' | 'custom' | 'pool')
                      }
                      className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                    >
                      <option value="next_free">Next open gap</option>
                      <option value="custom">Custom time</option>
                      <option value="pool">Flexible pool</option>
                    </select>
                    {quickPlacement === 'custom' ? (
                      <input
                        type="time"
                        value={quickTime}
                        onChange={(e) => setQuickTime(e.target.value)}
                        className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                      />
                    ) : (
                      <button
                        type="button"
                        onClick={handleQuickAddSubmit}
                        className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                      >
                        Save
                      </button>
                    )}
                  </div>
                  {quickPlacement === 'custom' && (
                    <button
                      type="button"
                      onClick={handleQuickAddSubmit}
                      className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                    >
                      Save Block
                    </button>
                  )}
                </div>
              )}

              {groupedAgenda.length === 0 ? (
                <div className="cairn-sunken py-6 text-center">
                  <p className="text-xs font-semibold text-[var(--text)]">No open blocks scheduled</p>
                  <p className="mt-0.5 text-[11px] text-[var(--text-2)]">
                    Add a calm block above or open the Sky Calendar.
                  </p>
                </div>
              ) : (
                <div className="space-y-3">
                  {groupedAgenda.map((group) => (
                    <div key={group.id} className="space-y-1.5">
                      <p className="font-mono-num text-[11px] font-semibold text-[var(--text-3)]">
                        {group.label} ({group.items.length})
                      </p>
                      {group.items.map((blk) => {
                        const cat = categoryMeta(blk.category);
                        const moving = movingBlockId === blk.id;
                        return (
                          <div
                            key={blk.id}
                            className="space-y-2 rounded-[var(--radius-ctrl)] border p-2.5"
                            style={{
                              backgroundColor: cat.softVar,
                              borderColor: cat.borderVar,
                            }}
                          >
                            <div className="flex items-start justify-between gap-2">
                              <div className="min-w-0">
                                <p className="font-mono-num text-[11px] font-semibold" style={{ color: cat.inkVar }}>
                                  {blk.scheduledTime}–{blk.plannedEndTime} · {blk.estimatedDurationMinutes}m
                                </p>
                                <p className="truncate text-xs font-semibold text-[var(--text)]">{blk.title}</p>
                              </div>
                              <div className="flex shrink-0 items-center gap-1">
                                <button
                                  type="button"
                                  onClick={() => startFocusTimer(blk.id)}
                                  aria-label={`Start ${blk.title}`}
                                  className="flex h-8 w-8 items-center justify-center rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] text-[var(--text)]"
                                >
                                  <Play className="h-3.5 w-3.5" />
                                </button>
                                <button
                                  type="button"
                                  onClick={() => toggleBlockComplete(blk.id)}
                                  aria-label={`Complete ${blk.title}`}
                                  className="flex h-8 w-8 items-center justify-center rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] text-[var(--ok)]"
                                >
                                  <Check className="h-3.5 w-3.5" />
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setMovingBlockId(moving ? null : blk.id)}
                                  aria-label={`Adjust ${blk.title}`}
                                  className="flex h-8 w-8 items-center justify-center rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]"
                                >
                                  <SlidersHorizontal className="h-3.5 w-3.5" />
                                </button>
                              </div>
                            </div>
                            {moving && (
                              <div className="flex flex-wrap gap-1.5 border-t border-[var(--line)] pt-2">
                                <button
                                  type="button"
                                  onClick={() => moveBlockToNextSlot(blk)}
                                  className="min-h-[32px] rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                                >
                                  Next Free Slot
                                </button>
                                <button
                                  type="button"
                                  onClick={() => recoverBlock15m(blk)}
                                  className="min-h-[32px] rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                                >
                                  Shrink to 15m
                                </button>
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  ))}
                </div>
              )}

              {/* Flexible Pool */}
              {unscheduledPool.length > 0 && (
                <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
                  <p className="text-[11px] font-semibold text-[var(--text-2)]">
                    Flexible Pool ({unscheduledPool.length})
                  </p>
                  {unscheduledPool.map((item) => (
                    <div
                      key={item.id}
                      className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2 text-xs"
                    >
                      <span className="truncate font-medium text-[var(--text)]">
                        {item.title} · {item.estimatedDurationMinutes}m
                      </span>
                      <button
                        type="button"
                        onClick={() => autoSlotBlock(item.id, today)}
                        className="min-h-[34px] shrink-0 rounded-[var(--radius-small)] bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                      >
                        Slot Gap
                      </button>
                    </div>
                  ))}
                </div>
              )}

              {/* Completed Archive */}
              {completedTodayBlocks.length > 0 && (
                <div className="border-t border-[var(--line)] pt-2">
                  <button
                    type="button"
                    onClick={() => setShowCompletedArchive((s) => !s)}
                    className="flex min-h-[34px] w-full items-center justify-between text-xs font-semibold text-[var(--text-2)]"
                  >
                    <span>Completed Today ({completedTodayBlocks.length})</span>
                    <span>{showCompletedArchive ? 'Hide' : 'Show'}</span>
                  </button>
                  {showCompletedArchive && (
                    <div className="mt-1.5 space-y-1">
                      {completedTodayBlocks.map((b) => (
                        <div
                          key={b.id}
                          className="cairn-sunken flex items-center justify-between px-2.5 py-1.5 text-xs"
                        >
                          <span className="truncate text-[var(--text-3)] line-through">
                            {b.scheduledTime} · {b.title}
                          </span>
                          <button
                            type="button"
                            onClick={() => toggleBlockComplete(b.id)}
                            className="text-[11px] font-semibold text-[var(--text-2)]"
                          >
                            Reopen
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}

              <button
                type="button"
                onClick={() => onNavigate('timeblocking', undefined, 'plan')}
                className="flex min-h-[42px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold hover:border-[var(--ember)]"
              >
                <Clock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Open Full Horizon Plan
              </button>
            </section>
          </div>

          {/* Right: Daily Practices Checklist + Future Horizon + Evening Reflect */}
          <div className="space-y-3 lg:col-span-5">
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <div>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    Daily practices ({habitsDone}/{allHabits.length})
                  </p>
                  <h3 className="text-sm font-semibold text-[var(--text)]">Steady Anchors</h3>
                </div>
                <button
                  type="button"
                  onClick={() => setAddingHabit((a) => !a)}
                  className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
                >
                  <Plus className="h-3.5 w-3.5" /> Add
                </button>
              </div>

              {addingHabit && (
                <div className="cairn-sunken space-y-2 p-2.5">
                  <input
                    type="text"
                    value={newHabitName}
                    onChange={(e) => setNewHabitName(e.target.value)}
                    placeholder="Practice name (e.g., 15m Evening Reading)"
                    className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs"
                  />
                  <div className="grid grid-cols-2 gap-2">
                    <select
                      value={newHabitPillar}
                      onChange={(e) => setNewHabitPillar(e.target.value)}
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                    >
                      <option value="body">Body</option>
                      <option value="work">Craft &amp; Focus</option>
                      <option value="learn">Study</option>
                      <option value="mind">Calm</option>
                      <option value="rest">Rest</option>
                    </select>
                    <input
                      type="text"
                      value={newHabitCue}
                      onChange={(e) => setNewHabitCue(e.target.value)}
                      placeholder="Cue (e.g., After lunch)"
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      if (!newHabitName.trim()) return;
                      addHabit(newHabitName, newHabitPillar, newHabitCue, true);
                      setNewHabitName('');
                      setNewHabitCue('');
                      setAddingHabit(false);
                    }}
                    className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    Save Practice
                  </button>
                </div>
              )}

              <div className="space-y-1.5">
                {visibleHabits.map((h) => {
                  const count = habitCounts[h.id] ?? 0;
                  const done = count >= h.g;
                  const hCat = habitCategory(h);
                  const cat = categoryMeta(hCat);
                  return (
                    <div
                      key={h.id}
                      className="flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2"
                      style={{
                        backgroundColor: done ? 'var(--ok-soft)' : 'var(--surface-sunken)',
                        borderColor: done ? 'color-mix(in srgb, var(--ok) 35%, transparent)' : 'var(--line)',
                      }}
                    >
                      <div className="flex min-w-0 items-center gap-2.5">
                        <CategoryIconTile category={hCat} size="sm">
                          {done ? <Check className="h-3.5 w-3.5" style={{ color: 'var(--ok)' }} /> : undefined}
                        </CategoryIconTile>
                        <div className="min-w-0">
                          <p className={`truncate text-xs font-semibold ${done ? 'text-[var(--ok)]' : 'text-[var(--text)]'}`}>
                            {h.n}
                          </p>
                          {h.anchorCue && <p className="truncate text-[11px] text-[var(--text-2)]">{h.anchorCue}</p>}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => logHabit(h.id)}
                        className="min-h-[34px] shrink-0 rounded-[var(--radius-small)] border px-3 text-xs font-semibold"
                        style={
                          done
                            ? { borderColor: 'color-mix(in srgb, var(--ok) 40%, transparent)', backgroundColor: 'var(--surface)', color: 'var(--ok)' }
                            : { borderColor: cat.borderVar, backgroundColor: 'var(--surface)', color: 'var(--text)' }
                        }
                      >
                        {done ? 'Done ✓' : 'Check in'}
                      </button>
                    </div>
                  );
                })}
              </div>
            </section>

            {/* Future Horizon & Evening Note */}
            <section className="cairn-card flex items-center justify-between gap-3">
              <div className="min-w-0">
                <p className="text-[11px] font-medium text-[var(--text-2)]">Future horizon &amp; evening note</p>
                {state.futureHorizonPlans[0] ? (
                  <button
                    type="button"
                    onClick={() => toggleFutureHorizonPlan(state.futureHorizonPlans[0].id)}
                    className="mt-0.5 truncate text-left text-xs font-medium text-[var(--text)]"
                  >
                    {state.futureHorizonPlans[0].done ? '✓ ' : '○ '}
                    {state.futureHorizonPlans[0].title}
                  </button>
                ) : (
                  <p className="text-xs text-[var(--text-2)]">Capture notes and reflect anytime.</p>
                )}
              </div>
              <div className="flex shrink-0 items-center gap-1.5">
                <button
                  type="button"
                  onClick={onOpenBreathPacer}
                  aria-label="Open Breath Pacer"
                  className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
                >
                  <Wind className="h-4 w-4 text-[var(--ember-text)]" />
                </button>
                <button
                  type="button"
                  onClick={() => onNavigate('reflect')}
                  className="flex h-9 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
                >
                  <BookMarked className="h-3.5 w-3.5" /> Reflect
                </button>
              </div>
            </section>
          </div>
        </div>
      )}

      {/* ==================== TAB 3: PULSE ==================== */}
      {activeTab === 'pulse' && (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          {/* Living Cairn Stone Stack */}
          <section className="cairn-card flex items-center gap-4">
            <CairnStackSvg doneRatio={dayRatio} />
            <div className="min-w-0 flex-1 space-y-1">
              <p className="font-mono-num text-[11px] font-medium text-[var(--text-2)]">Living Cairn</p>
              <h2 className="font-display text-lg font-semibold text-[var(--text)]">
                {Math.round(dayRatio * 100)}% balanced today
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                {doneDayUnits} of {totalDayUnits} anchors completed · {streakDays}d steady streak · Level {prog.level}
              </p>
              <p className="font-mono-num text-[11px] text-[var(--text-3)]">
                {pace.awardedXpToday}/{pace.hardCap} XP today · {state.restDayShields ?? 0} rest shield(s)
              </p>
            </div>
          </section>

          {/* SDT 3-Need Nourishment Pulse */}
          <section className="cairn-card space-y-3">
            <div>
              <h3 className="text-sm font-semibold text-[var(--text)]">3-Need Nourishment Pulse</h3>
              <p className="text-[11px] text-[var(--text-2)]">Self-Determination balance derived from today&apos;s entries</p>
            </div>
            <div className="space-y-2.5">
              {sdtNeeds.map((need) => (
                <div key={need.label} className="space-y-1">
                  <div className="flex flex-wrap items-center justify-between gap-x-2 text-xs">
                    <span className="font-semibold text-[var(--text)]">{need.label}</span>
                    <span className="font-mono-num text-[11px] text-[var(--text-2)]">
                      {need.pct}% · {need.hint}
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                    <div
                      className="h-full rounded-full transition-all"
                      style={{ width: `${need.pct}%`, backgroundColor: need.color }}
                    />
                  </div>
                </div>
              ))}
            </div>
          </section>

          {/* Warmth & Relationships Pulse */}
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Heart className="h-4 w-4 text-[var(--cat-people)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">Warmth &amp; Relationships</h3>
              </div>
              <button
                type="button"
                onClick={() => onNavigate('growth', 'lab')}
                className="text-xs font-semibold text-[var(--ember-text)]"
              >
                Open →
              </button>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              {(state.relationshipContacts?.length ?? 0) > 0
                ? `Tracking ${state.relationshipContacts.length} meaningful connection(s) in your living circle.`
                : 'Add close friends or family inside Progression Lab to keep warm rhythms visible.'}
            </p>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => onOpenToolkit?.('playbook')}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
              >
                Kindness &amp; Boundary Scripts
              </button>
            </div>
          </section>

          {/* Recall & Weekly Quests */}
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Flame className="h-4 w-4 text-[var(--ember-text)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">Recall &amp; Momentum</h3>
              </div>
              <span className="font-mono-num text-xs font-semibold text-[var(--ember-text)]">
                {dueRecallCount} due
              </span>
            </div>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => onNavigate('growth', 'recall')}
                className="cairn-sunken p-2.5 text-left hover:border-[var(--ember)]"
              >
                <p className="text-xs font-semibold text-[var(--text)]">Feynman Review</p>
                <p className="text-[11px] text-[var(--text-2)]">{state.learnedItems.length} total cards</p>
              </button>
              <button
                type="button"
                onClick={onOpenRewardStore}
                className="cairn-sunken p-2.5 text-left hover:border-[var(--ember)]"
              >
                <p className="text-xs font-semibold text-[var(--text)]">Reward Store</p>
                <p className="font-mono-num text-[11px] text-[var(--text-2)]">{state.coins} coins ready</p>
              </button>
            </div>
          </section>
        </div>
      )}

      {/* ==================== TAB 4: HUBS ==================== */}
      {activeTab === 'hubs' && (
        <div className="space-y-3">
          {/* 2x3 Life Toolkit Grid */}
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-[var(--text)]">Life Toolkit</h2>
              <span className="text-[11px] text-[var(--text-3)]">Practical everyday resets</span>
            </div>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
              {[
                { label: 'Playbook', sub: 'Scripts & checklists', icon: BookOpen, onClick: () => onOpenToolkit?.('playbook') },
                { label: 'Brain Dump', sub: 'Clear open loops', icon: Layers, onClick: () => onOpenToolkit?.('dump') },
                { label: '2×2 Sort', sub: 'Urgent vs important', icon: Grid2x2, onClick: () => onOpenToolkit?.('matrix') },
                { label: 'State Reset', sub: '2–4m calm shift', icon: Wind, onClick: () => onOpenToolkit?.('reset') },
                { label: 'Decide', sub: 'Values matrix', icon: Scale, onClick: () => onOpenToolkit?.('decide') },
                { label: 'Breath Pacer', sub: '4-4-4-4 box timer', icon: Shield, onClick: onOpenBreathPacer },
              ].map((tool) => {
                const Icon = tool.icon;
                return (
                  <button
                    key={tool.label}
                    type="button"
                    onClick={tool.onClick}
                    className="cairn-sunken flex min-h-[68px] flex-col items-start justify-between gap-1.5 p-3 text-left transition-colors hover:border-[var(--ember)]"
                  >
                    <Icon className="h-4 w-4 text-[var(--ember-text)]" />
                    <div>
                      <p className="text-xs font-semibold text-[var(--text)]">{tool.label}</p>
                      <p className="text-[10px] text-[var(--text-2)]">{tool.sub}</p>
                    </div>
                  </button>
                );
              })}
            </div>
          </section>

          {/* Quick Access Hub Tiles */}
          <section className="cairn-card space-y-2.5">
            <h2 className="text-sm font-semibold text-[var(--text)]">Sanctuary Hubs</h2>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
              {[
                { label: 'Money & Ventures', sub: 'Cash flow, skills & ventures', icon: Landmark, onClick: () => onNavigate('money') },
                { label: 'AI Hub V3', sub: 'Harness, squads & MCP', icon: Bot, onClick: () => onNavigate('ai_hub') },
                { label: 'Feynman Recall', sub: `${dueRecallCount} due today`, icon: Brain, onClick: () => onNavigate('growth', 'recall') },
                { label: 'Transformation', sub: `${activeCycles} active cycle(s)`, icon: Sparkles, onClick: () => onNavigate('growth', 'studio') },
                { label: 'Life Domains', sub: '16 whole-life areas & lessons', icon: Compass, onClick: () => onNavigate('growth', 'domains') },
                { label: 'Calisthenics', sub: 'Movement & PR vault', icon: Dumbbell, onClick: () => onNavigate('growth', 'body') },
                { label: 'Reflections', sub: `${state.jr.length} journal note(s)`, icon: BookMarked, onClick: () => onNavigate('reflect') },
              ].map((tile) => {
                const Icon = tile.icon;
                return (
                  <button
                    key={tile.label}
                    type="button"
                    onClick={tile.onClick}
                    className="cairn-sunken flex min-h-[68px] items-center justify-between gap-2 p-3 text-left transition-colors hover:border-[var(--ember)]"
                  >
                    <div className="min-w-0 space-y-1">
                      <Icon className="h-4 w-4 text-[var(--ember-text)]" />
                      <p className="truncate text-xs font-semibold text-[var(--text)]">{tile.label}</p>
                      <p className="truncate text-[10px] text-[var(--text-2)]">{tile.sub}</p>
                    </div>
                    <ArrowRight className="h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" />
                  </button>
                );
              })}
            </div>
            {(() => {
              const wl = computeWholeLifePortfolioSummary(state);
              const bn = wl.bottleneckDomain;
              if (!bn) return null;
              return (
                <div className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs">
                  <div className="min-w-0">
                    <p className="font-semibold text-[var(--text)]">
                      Whole-Life Readiness: {wl.avgReadinessPct}% · Next Leverage: {bn.domain.shortTitle}
                    </p>
                    <p className="truncate text-[11px] text-[var(--text-2)]">{bn.nextStepHint}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onNavigate('growth', 'domains')}
                    className="shrink-0 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
                  >
                    Open Domains →
                  </button>
                </div>
              );
            })()}
          </section>

          {/* Offline Plugins & Protective Guardrails side-by-side */}
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Puzzle className="h-4 w-4 text-[var(--ember-text)]" />
                  <h3 className="text-sm font-semibold text-[var(--text)]">Offline Plugins</h3>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('plugins')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  Manage →
                </button>
              </div>
              {activePlugins.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">No active plugins pinned to Home.</p>
              ) : (
                activePlugins.map((plg) => (
                  <div key={plg.id} className="cairn-sunken flex items-center justify-between gap-2 p-2.5">
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text)]">{plg.name}</p>
                      <p className="truncate text-[10px] text-[var(--text-2)]">
                        {plg.runsCount} runs · {plg.steps.join(' → ')}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => runOfflinePlugin(plg.id)}
                      className="shrink-0 rounded-[var(--radius-small)] bg-[var(--primary)] px-3 py-1.5 text-[11px] font-semibold text-[var(--on-primary)]"
                    >
                      Run
                    </button>
                  </div>
                ))
              )}
            </section>

            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-[var(--text)]">Protective Guardrails</h3>
                <button
                  type="button"
                  onClick={() => onNavigate('urge')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  Urge Surf →
                </button>
              </div>
              {state.antiGoals.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">Add anti-goals inside Urge Surfing.</p>
              ) : (
                state.antiGoals.slice(0, 3).map((ag) => {
                  const keptToday = ag.lastCleanDate === today;
                  return (
                    <div key={ag.id} className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2 text-xs">
                      <div className="min-w-0">
                        <p className="truncate font-semibold text-[var(--text)]">{ag.name}</p>
                        <p className="truncate text-[11px] text-[var(--text-2)]">
                          {ag.cleanStreakDays}d clean · {ag.replacementAction}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => logAntiGoalCleanDay(ag.id)}
                        className={`shrink-0 rounded-[var(--radius-small)] px-2.5 py-1 text-[11px] font-semibold ${
                          keptToday
                            ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                            : 'border border-[var(--line-strong)] bg-[var(--surface)] text-[var(--text)]'
                        }`}
                      >
                        {keptToday ? 'Kept ✓' : 'Check Clean'}
                      </button>
                    </div>
                  );
                })
              )}
            </section>
          </div>
        </div>
      )}
    </div>
  );
};
