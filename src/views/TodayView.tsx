import React, { useMemo, useState } from 'react';
import {
  BookMarked,
  Brain,
  Calendar,
  Check,
  Clock,
  Coins,
  Flame,
  Grid2x2,
  Pause,
  Play,
  Plus,
  Scale,
  Shield,
  SlidersHorizontal,
  Sparkles,
  Sunrise,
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
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockTask, TimeBlockingModeId } from '../types';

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
  const completedTodayBlocks = useMemo(() => todayBlocks.filter((b) => b.completed), [todayBlocks]);

  const activeTimerBlock: TimeBlockTask | undefined = useMemo(
    () => (state.activeTimer ? state.timeBlocks.find((b) => b.id === state.activeTimer?.blockId) : undefined),
    [state.activeTimer, state.timeBlocks]
  );

  const focalBlock = useMemo(() => {
    const open = todayBlocks.filter((b) => !b.completed);
    return (
      open.find((b) => {
        const s = parseTimeToMinutes(b.scheduledTime);
        return nowMinutes >= s && nowMinutes < s + b.estimatedDurationMinutes;
      }) ?? open[0]
    );
  }, [todayBlocks, nowMinutes]);

  const primarySystem = state.systems[0];
  const dueRecallCount = state.learnedItems.filter((l) => l.nextReviewDate <= today).length;
  const activePlugins = state.plugins.filter((p) => p.enabled && p.slot === 'today');

  // Streak calculation across last 30 days
  const streakDays = useMemo(() => {
    const activeDates = new Set(state.ev.map((e) => e.d));
    let streak = 0;
    const cursor = new Date(now);
    for (let i = 0; i < 30; i++) {
      const iso = `${cursor.getFullYear()}-${String(cursor.getMonth() + 1).padStart(2, '0')}-${String(
        cursor.getDate()
      ).padStart(2, '0')}`;
      if (activeDates.has(iso)) streak++;
      else if (i > 0) break;
      cursor.setDate(cursor.getDate() - 1);
    }
    return streak;
  }, [state.ev]);

  const openScheduledCount = todayBlocks.filter((b) => !b.completed).length;

  const stateHeadline = activeTimerBlock
    ? `In progress: ${activeTimerBlock.title}`
    : focalBlock
    ? `Next up: ${focalBlock.title}`
    : todayBlocks.length > 0
    ? 'All scheduled blocks complete'
    : 'Shape a calm day';

  const stateSubcopy = activeTimerBlock
    ? `${state.activeTimer?.phase === 'paused' ? 'Paused' : 'Focus running'} · ${band.shortLabel} (${skyFit}% fit)`
    : focalBlock
    ? `${focalBlock.scheduledTime}–${focalBlock.plannedEndTime} · ${band.shortLabel} (${skyFit}% fit)`
    : `${habitsDone}/${allHabits.length} practices complete · ${dueRecallCount} recall cards due`;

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

  const pace = useMemo(() => computeDailyPaceStatus(state, today), [state, today]);
  const pacePct = Math.min(100, Math.round((pace.awardedXpToday / Math.max(1, pace.hardCap)) * 100));
  const morningDoneToday = state.morningRoutine?.lastCompletedDate === today;

  return (
    <div className="space-y-4">
      {/* 1. MVD / Low-Energy Banner */}
      {isLowEnergy && (
        <section className="cairn-card flex items-center justify-between gap-3 border-[var(--ember)]/40 bg-[var(--ember-soft)]">
          <div className="flex items-start gap-2.5">
            <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-[var(--ember-text)]" />
            <div>
              <p className="text-xs font-bold text-[var(--text)]">Low-Energy Mode active</p>
              <p className="text-[11px] text-[var(--text-2)]">Keeping scope calm and focused on essentials.</p>
            </div>
          </div>
          <button
            type="button"
            onClick={toggleMvdMode}
            className="min-h-[38px] shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold"
          >
            Turn Off
          </button>
        </section>
      )}

      {/* 2. Calm Daily Sanctuary Hero Card + Daily Rhythm Ring */}
      <section
        className="cairn-card space-y-3.5"
        style={{
          background: `linear-gradient(145deg, color-mix(in srgb, ${bandCssColor(band.id)} 38%, var(--surface)) 0%, var(--surface) 62%)`,
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex min-w-0 items-center gap-3.5">
            {(() => {
              const totalSteps = Math.max(1, allHabits.length + todayBlocks.length);
              const doneSteps = habitsDone + completedTodayBlocks.length;
              const ratio = Math.max(0, Math.min(1, doneSteps / totalSteps));
              const r = 24;
              const c = 2 * Math.PI * r;
              return (
                <div className="relative flex h-14 w-14 shrink-0 items-center justify-center" aria-label={`${doneSteps} of ${totalSteps} daily anchors complete`}>
                  <svg viewBox="0 0 60 60" className="h-14 w-14 -rotate-90">
                    <circle cx="30" cy="30" r={r} fill="none" stroke="var(--line)" strokeWidth="5" />
                    <circle
                      cx="30"
                      cy="30"
                      r={r}
                      fill="none"
                      stroke="var(--ember)"
                      strokeWidth="5"
                      strokeLinecap="round"
                      strokeDasharray={c}
                      strokeDashoffset={c * (1 - ratio)}
                      className="transition-[stroke-dashoffset] duration-500"
                    />
                  </svg>
                  <span className="font-mono-num absolute text-xs font-semibold text-[var(--text)]">
                    {doneSteps}/{totalSteps}
                  </span>
                </div>
              );
            })()}
            <div className="min-w-0 space-y-0.5">
              <div className="flex flex-wrap items-center gap-1.5 text-xs text-[var(--text-2)]">
                <Calendar className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                <span className="font-semibold text-[var(--ember-text)]">{dateFmt}</span>
                <span aria-hidden="true">·</span>
                <span>
                  {greeting} · Lv.{prog.level} {prog.rankTitle}
                </span>
              </div>
              <h2 className="font-display text-xl font-semibold leading-snug text-[var(--text)]">
                {activeTimerBlock ? stateHeadline : `${greeting.replace('Good ', 'A calm ')} ahead`}
              </h2>
              <p className="text-xs text-[var(--text-2)]">{stateSubcopy}</p>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-2">
            <div className="cairn-sunken flex items-center gap-1.5 px-3 py-1.5">
              <Flame className="h-4 w-4 text-[var(--ember)]" />
              <span className="font-mono-num text-xs font-semibold text-[var(--ember-text)]">{streakDays}d</span>
            </div>
            <button
              type="button"
              onClick={onOpenRewardStore}
              className="cairn-sunken flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-[var(--text)] transition-colors hover:border-[var(--ember)]"
            >
              <Coins className="h-3.5 w-3.5 text-[var(--ember)]" />
              <span className="font-mono-num">{state.coins}</span>
              <span className="text-[var(--text-3)]">Rewards</span>
            </button>
          </div>
        </div>

        {/* Life Toolkit Quick Strip — real-life offline helpers */}
        {onOpenToolkit && (
          <div className="grid grid-cols-2 gap-2 border-t border-[var(--line)]/80 pt-3 sm:grid-cols-4">
            {(
              [
                { id: 'dump' as const, label: 'Brain Dump', sub: 'Clear loops → inbox', icon: Brain, bg: 'var(--cat-learn-soft)', bd: 'var(--cat-learn-border)', col: 'var(--cat-learn)' },
                { id: 'matrix' as const, label: '2×2 Sort', sub: 'Pick what matters', icon: Grid2x2, bg: 'var(--cat-mind-soft)', bd: 'var(--cat-mind-border)', col: 'var(--cat-mind)' },
                { id: 'reset' as const, label: 'State Reset', sub: '2–4m energy shift', icon: Wind, bg: 'var(--cat-body-soft)', bd: 'var(--cat-body-border)', col: 'var(--cat-body)' },
                { id: 'decide' as const, label: 'Decide', sub: 'Weigh two paths', icon: Scale, bg: 'var(--cat-work-soft)', bd: 'var(--cat-work-border)', col: 'var(--cat-work)' },
              ]
            ).map((tool) => {
              const Icon = tool.icon;
              return (
                <button
                  key={tool.id}
                  type="button"
                  onClick={() => onOpenToolkit(tool.id)}
                  className="cairn-card-interactive flex items-center gap-2.5 rounded-xl border bg-[var(--surface)]/85 px-3 py-2 text-left"
                  style={{ borderColor: tool.bd }}
                >
                  <span
                    className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg"
                    style={{ backgroundColor: tool.bg, color: tool.col }}
                  >
                    <Icon className="h-4 w-4" />
                  </span>
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold text-[var(--text)]">{tool.label}</p>
                    <p className="truncate text-[10px] text-[var(--text-2)]">{tool.sub}</p>
                  </div>
                </button>
              );
            })}
          </div>
        )}

        {/* Daily XP Pace Limiter Bar */}
        <div className="flex flex-wrap items-center gap-3 border-t border-[var(--line)]/70 pt-2.5 text-xs">
          <span className="font-medium text-[var(--text-2)]">{pace.tierLabel}</span>
          <div className="h-1.5 min-w-[120px] flex-1 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
            <div className="h-full rounded-full bg-[var(--ember)] transition-[width] duration-500" style={{ width: `${pacePct}%` }} />
          </div>
          <span className="font-mono-num text-[11px] text-[var(--text-2)]">
            {pace.awardedXpToday}/{pace.hardCap} XP · {state.restDayShields}{' '}
            {state.restDayShields === 1 ? 'shield' : 'shields'}
          </span>
        </div>
      </section>

      <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-[minmax(0,1.25fr)_minmax(0,0.95fr)]">
        {/* LEFT COLUMN (Desktop): Morning Flow + Unified Agenda */}
        <div className="space-y-4">
          {state.morningRoutine && !morningDoneToday && (
            <section
              className="cairn-card flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"
              style={{
                backgroundColor: 'var(--cat-work-soft)',
                borderColor: 'var(--cat-work-border)',
              }}
            >
              <div className="flex min-w-0 flex-1 items-start gap-3">
                <span
                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[var(--surface)]/85"
                  style={{ color: 'var(--cat-work)' }}
                >
                  <Sunrise className="h-4 w-4" />
                </span>
                <div className="min-w-0">
                  <p className="font-display text-sm font-semibold text-[var(--text)]">{state.morningRoutine.name}</p>
                  <p className="text-[11px] leading-relaxed text-[var(--text-2)]">
                    {state.morningRoutine.steps.map((s) => s.name).join(' · ')}
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={completeMorningRoutine}
                className="min-h-[38px] shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3.5 text-xs font-semibold text-[var(--text)] shadow-xs transition-colors hover:border-[var(--ember)]"
              >
                Complete flow
              </button>
            </section>
          )}

      {/* 4. Unified Agenda (Option D) */}
      <section
        style={{
          background: `linear-gradient(155deg, ${bandCssColor(band.id)} 0%, var(--surface) 45%)`,
        }}
        className="cairn-card space-y-3.5"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="font-display text-base font-semibold text-[var(--text)]">Today&apos;s rhythm</h3>
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              {openScheduledCount} open · {unscheduledPool.length} flex · {completedTodayBlocks.length} done
            </p>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setQuickAddOpen((o) => !o)}
              className="inline-flex min-h-[36px] items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-xs font-semibold text-[var(--text)]"
            >
              <Plus className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              {quickAddOpen ? 'Close' : 'Add block'}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('timeblocking', undefined, 'today')}
              className="inline-flex min-h-[36px] items-center whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold text-[var(--ember-text)]"
            >
              Day canvas →
            </button>
          </div>
        </div>

        {/* Inline Quick Add Form */}
        {quickAddOpen && (
          <div className="cairn-sunken space-y-2.5 border-[var(--ember)]/40 p-3">
            <input
              type="text"
              value={quickTitle}
              onChange={(e) => setQuickTitle(e.target.value)}
              placeholder="What do you want to make room for today?"
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs"
            />
            <div className="flex flex-wrap items-center gap-1.5">
              {[15, 30, 45, 60].map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setQuickDuration(m)}
                  className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 font-mono-num text-[11px] font-semibold ${
                    quickDuration === m
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
                  }`}
                >
                  {m}m
                </button>
              ))}
              <select
                value={quickPlacement}
                onChange={(e) => setQuickPlacement(e.target.value as typeof quickPlacement)}
                className="min-h-[34px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
              >
                <option value="next_free">Place in Next Free Slot</option>
                <option value="custom">Specific Time Today</option>
                <option value="pool">Flexible Pool</option>
              </select>
              {quickPlacement === 'custom' && (
                <input
                  type="time"
                  value={quickTime}
                  onChange={(e) => setQuickTime(e.target.value)}
                  className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
                />
              )}
            </div>
            <button
              type="button"
              onClick={handleQuickAddSubmit}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Add to Schedule
            </button>
          </div>
        )}

        {/* 4A. Context-Aware "Next Best Step" Recommendation + Unified In-Progress Focus */}
        {(() => {
          const timer = state.activeTimer;
          const openBlocks = todayBlocks.filter((b) => !b.completed);
          const overdueBlock = openBlocks.find((b) => {
            if (b.id === timer?.blockId) return false;
            const endMin = parseTimeToMinutes(b.scheduledTime) + b.estimatedDurationMinutes;
            return nowMinutes > endMin;
          });
          const nextUpcoming = openBlocks.find((b) => b.id !== timer?.blockId && !overdueBlock);

          let recBadge = 'HORIZON CLEAR';
          let recTitle = 'Schedule is clear';
          let recReason = 'Pick one meaningful 30m focus block or keep the horizon open for recovery.';
          let recPrimaryLabel = '+ Add Focus Block';
          let recPrimaryAction = () => setQuickAddOpen(true);
          let targetBlock: TimeBlockTask | undefined;

          if (timer) {
            const isPaused = timer.phase === 'paused';
            const remMins = Math.max(0, Math.ceil(timer.remainingSeconds / 60));
            targetBlock = activeTimerBlock;
            recBadge = isPaused ? 'PAUSED' : 'IN PROGRESS';
            recTitle = timer.title;
            recReason = isPaused
              ? `${remMins}m left on this session. Resume calmly whenever you are ready.`
              : `${remMins}m left · ${band.shortLabel} window. Stay with this single step.`;
            recPrimaryLabel = isPaused ? 'Resume Focus' : 'Open Focus';
            recPrimaryAction = () => {
              if (isPaused) pauseResumeFocusTimer();
              else onNavigate('timeblocking', undefined, 'now');
            };
          } else if (overdueBlock) {
            targetBlock = overdueBlock;
            recBadge = 'RECOVER 15M';
            recTitle = overdueBlock.title;
            recReason = `Earlier ${overdueBlock.scheduledTime} window passed — restart gently with 15m now or slide it forward.`;
            recPrimaryLabel = 'Recover 15m';
            recPrimaryAction = () => recoverBlock15m(overdueBlock);
          } else if (nextUpcoming || focalBlock) {
            const blk = nextUpcoming ?? focalBlock!;
            targetBlock = blk;
            const startM = parseTimeToMinutes(blk.scheduledTime);
            recBadge = startM <= nowMinutes ? 'ACTIVE WINDOW' : 'NEXT BEST STEP';
            recTitle = blk.title;
            recReason =
              startM <= nowMinutes
                ? `In its ${blk.scheduledTime}–${blk.plannedEndTime} window · ${blk.estimatedDurationMinutes}m planned.`
                : `Scheduled at ${blk.scheduledTime} (${blk.estimatedDurationMinutes}m) · fits ${band.shortLabel}.`;
            recPrimaryLabel = 'Start';
            recPrimaryAction = () => {
              startFocusTimer(blk.id);
              showToast(`Started '${blk.title}'`);
            };
          } else if (unscheduledPool.length > 0) {
            const poolFirst = unscheduledPool[0];
            targetBlock = poolFirst;
            recBadge = 'UNSCHEDULED';
            recTitle = poolFirst.title;
            recReason = 'No timed blocks ahead — place this flexible item into your next open gap.';
            recPrimaryLabel = 'Slot Next Gap';
            recPrimaryAction = () => autoSlotBlock(poolFirst.id, today);
          } else if (todayBlocks.length > 0 && openBlocks.length === 0) {
            recBadge = 'COMPLETE';
            recTitle = 'Today’s scheduled blocks complete';
            recReason = 'Nice steadiness. Log an evening reflection or enjoy open space.';
            recPrimaryLabel = 'Open Reflect';
            recPrimaryAction = () => onNavigate('reflect');
          }

          return (
            <div className="rounded-[var(--radius-ctrl)] border border-[var(--ember)]/45 bg-[var(--surface)] p-3">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="flex items-center gap-1.5">
                    <Sparkles className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                    <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                      {recBadge.charAt(0) + recBadge.slice(1).toLowerCase()}
                    </span>
                  </div>
                  <h4 className="mt-1 text-sm font-semibold text-[var(--text)]">{recTitle}</h4>
                  <p className="mt-0.5 text-xs text-[var(--text-2)]">{recReason}</p>
                </div>
              </div>

              <div className="mt-3 flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={recPrimaryAction}
                  className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  {timer && timer.phase === 'paused' ? (
                    <Play className="h-3.5 w-3.5" />
                  ) : timer ? (
                    <Clock className="h-3.5 w-3.5" />
                  ) : (
                    <Play className="h-3.5 w-3.5" />
                  )}
                  {recPrimaryLabel}
                </button>

                {timer && (
                  <>
                    <button
                      type="button"
                      onClick={pauseResumeFocusTimer}
                      className="flex min-h-[44px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                    >
                      {timer.phase === 'paused' ? <Play className="h-3.5 w-3.5" /> : <Pause className="h-3.5 w-3.5" />}
                      {timer.phase === 'paused' ? 'Resume' : 'Pause'}
                    </button>
                    <button
                      type="button"
                      onClick={() => extendActiveTimer(15)}
                      className="min-h-[44px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs font-semibold"
                    >
                      +15m
                    </button>
                    <button
                      type="button"
                      onClick={() => finishActiveTimer('completed')}
                      className="flex min-h-[44px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--ok)]/40 bg-[var(--ok-soft)] px-3 text-xs font-semibold text-[var(--ok)]"
                    >
                      <Check className="h-3.5 w-3.5" /> Complete
                    </button>
                  </>
                )}

                {!timer && targetBlock && targetBlock.inTimeline && (
                  <>
                    <button
                      type="button"
                      onClick={() => moveBlockToNextSlot(targetBlock!)}
                      className="min-h-[44px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)]"
                    >
                      Next Slot
                    </button>
                    <button
                      type="button"
                      onClick={() => toggleBlockComplete(targetBlock!.id)}
                      className="flex min-h-[44px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--ok)]"
                    >
                      <Check className="h-3.5 w-3.5" /> Done
                    </button>
                  </>
                )}
              </div>
            </div>
          );
        })()}

        {/* 4B. Morning / Afternoon / Evening Unified Agenda */}
        <div className="space-y-3">
          {[
            { id: 'morning', label: 'Morning', startMin: 360, endMin: 720, defaultSlot: '09:00' },
            { id: 'afternoon', label: 'Afternoon', startMin: 720, endMin: 1080, defaultSlot: '14:00' },
            { id: 'evening', label: 'Evening', startMin: 1080, endMin: 1440, defaultSlot: '19:00' },
          ].map((period) => {
            const periodBlocks = todayBlocks.filter((b) => {
              if (b.completed) return false;
              const m = parseTimeToMinutes(b.scheduledTime);
              return m >= period.startMin && m < period.endMin;
            });
            const periodMins = periodBlocks.reduce((s, b) => s + b.estimatedDurationMinutes, 0);

            return (
              <div key={period.id} className="space-y-1.5">
                <div className="flex items-center justify-between px-1">
                  <span className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--text-2)]">
                    {period.label} · {periodBlocks.length} ({periodMins}m)
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setQuickTime(period.defaultSlot);
                      setQuickPlacement('custom');
                      setQuickAddOpen(true);
                    }}
                    className="whitespace-nowrap text-[10px] font-semibold text-[var(--ember-text)]"
                  >
                    + {period.defaultSlot}
                  </button>
                </div>

                {periodBlocks.length === 0 ? (
                  <div className="flex min-h-[44px] items-center justify-between rounded-[var(--radius-ctrl)] border border-dashed border-[var(--line)] bg-[var(--surface)]/60 px-3 py-2 text-xs text-[var(--text-3)]">
                    <span>Open {period.label.toLowerCase()} window</span>
                    <button
                      type="button"
                      onClick={() => {
                        setQuickTime(period.defaultSlot);
                        setQuickPlacement('custom');
                        setQuickAddOpen(true);
                      }}
                      className="whitespace-nowrap text-[11px] font-semibold text-[var(--ember-text)]"
                    >
                      + Add block
                    </button>
                  </div>
                ) : (
                  <div className="space-y-1.5">
                    {periodBlocks.map((blk, idx) => {
                      const prevBlk = periodBlocks[idx - 1];
                      const startM = parseTimeToMinutes(blk.scheduledTime);
                      const prevEndM = prevBlk
                        ? parseTimeToMinutes(prevBlk.scheduledTime) + prevBlk.estimatedDurationMinutes
                        : null;
                      const hasBufferGap = prevEndM !== null && startM - prevEndM >= 15;
                      const isTimerTarget = state.activeTimer?.blockId === blk.id;
                      const isPausedHere = isTimerTarget && state.activeTimer?.phase === 'paused';
                      const isMoveOpen = movingBlockId === blk.id;

                      return (
                        <React.Fragment key={blk.id}>
                          {hasBufferGap && (
                            <div className="flex items-center justify-between rounded-md border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-[11px] text-[var(--text-2)]">
                              <span className="flex items-center gap-1.5 font-mono-num">
                                <Shield className="h-3 w-3 text-[var(--ok)]" />
                                {formatMinutes(prevEndM!)}–{formatMinutes(startM)} · Buffer cushion ({startM - prevEndM!}m)
                              </span>
                              <button
                                type="button"
                                onClick={() => {
                                  createTimeBlock({
                                    title: 'Calm Recovery',
                                    date: today,
                                    scheduledTime: formatMinutes(prevEndM!),
                                    durationMinutes: Math.min(30, startM - prevEndM!),
                                    category: 'rest',
                                    energy: 'calm',
                                    inTimeline: true,
                                  });
                                }}
                                className="whitespace-nowrap text-[10px] font-semibold text-[var(--ember-text)]"
                              >
                                + Rest
                              </button>
                            </div>
                          )}

                          <div
                            style={
                              isTimerTarget
                                ? {
                                    backgroundColor: categoryMeta(blk.category).softVar,
                                    borderColor: categoryMeta(blk.category).colorVar,
                                  }
                                : {
                                    backgroundColor: categoryMeta(blk.category).softVar,
                                    borderColor: categoryMeta(blk.category).borderVar,
                                    color: categoryMeta(blk.category).inkVar,
                                  }
                            }
                            className="cairn-card-interactive rounded-xl border p-3 transition-colors"
                          >
                            <div className="flex items-center justify-between gap-2.5">
                              <div className="flex min-w-0 items-center gap-2.5">
                                <button
                                  type="button"
                                  onClick={() => toggleBlockComplete(blk.id)}
                                  aria-label={`Complete ${blk.title}`}
                                  className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border bg-[var(--surface)]/90 shadow-xs transition-transform hover:scale-105"
                                  style={{
                                    borderColor: categoryMeta(blk.category).borderVar,
                                    color: categoryMeta(blk.category).colorVar,
                                  }}
                                >
                                  <Check className="h-3.5 w-3.5" />
                                </button>
                                <div className="min-w-0">
                                  <h4 className="truncate text-xs font-semibold text-[var(--text)]">{blk.title}</h4>
                                  <div className="mt-0.5 flex flex-wrap items-center gap-1.5 font-mono-num text-[11px] opacity-80">
                                    <span>
                                      {blk.scheduledTime}–{blk.plannedEndTime} · {blk.estimatedDurationMinutes}m
                                    </span>
                                    <span>· {categoryMeta(blk.category).shortLabel}</span>
                                  </div>
                                </div>
                              </div>

                              <div className="flex shrink-0 items-center gap-1">
                                <button
                                  type="button"
                                  onClick={() => {
                                    if (isTimerTarget) pauseResumeFocusTimer();
                                    else startFocusTimer(blk.id);
                                  }}
                                  aria-label={isTimerTarget && !isPausedHere ? `Pause ${blk.title}` : `Start ${blk.title}`}
                                  className="flex h-8 w-8 items-center justify-center rounded-lg border bg-[var(--surface)]/85 transition-transform hover:scale-105"
                                  style={{
                                    borderColor: categoryMeta(blk.category).borderVar,
                                    color: categoryMeta(blk.category).colorVar,
                                  }}
                                >
                                  {isTimerTarget && !isPausedHere ? (
                                    <Pause className="h-3.5 w-3.5" />
                                  ) : (
                                    <Play className="h-3.5 w-3.5" />
                                  )}
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setMovingBlockId(isMoveOpen ? null : blk.id)}
                                  aria-label={`Adjust timing for ${blk.title}`}
                                  className={`flex h-8 items-center gap-1 whitespace-nowrap rounded-lg border px-2 text-[11px] font-semibold ${
                                    isMoveOpen
                                      ? 'border-[var(--ember)] bg-[var(--surface)] text-[var(--ember-text)]'
                                      : 'border-[var(--line)] bg-[var(--surface)]/75 text-[var(--text-2)]'
                                  }`}
                                >
                                  <SlidersHorizontal className="h-3 w-3" />
                                </button>
                              </div>
                            </div>

                            {isMoveOpen && (
                              <div className="mt-2 flex flex-wrap items-center gap-1.5 border-t border-[var(--line)] pt-2">
                                {[15, 30].map((delta) => (
                                  <button
                                    key={delta}
                                    type="button"
                                    onClick={() => {
                                      const nextStart = formatMinutes(parseTimeToMinutes(blk.scheduledTime) + delta);
                                      updateBlock(blk.id, {
                                        scheduledTime: nextStart,
                                        plannedEndTime: calculateEndTime(nextStart, blk.estimatedDurationMinutes),
                                      });
                                      setMovingBlockId(null);
                                      showToast(`Moved +${delta}m to ${nextStart}`);
                                    }}
                                    className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-[11px] font-semibold"
                                  >
                                    +{delta}m
                                  </button>
                                ))}
                                <button
                                  type="button"
                                  onClick={() => moveBlockToNextSlot(blk)}
                                  className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold"
                                >
                                  Next Free Slot
                                </button>
                                <button
                                  type="button"
                                  onClick={() => recoverBlock15m(blk)}
                                  className="min-h-[34px] rounded border border-[var(--ember)]/40 bg-[var(--ember-soft)] px-2.5 text-[11px] font-semibold text-[var(--ember-text)]"
                                >
                                  Gentle 15m Now
                                </button>
                              </div>
                            )}
                          </div>
                        </React.Fragment>
                      );
                    })}
                  </div>
                )}
              </div>
            );
          })}
        </div>

        {/* Flexible Pool + Completed Archive */}
        {unscheduledPool.length > 0 && (
          <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
            <p className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--text-2)]">
              Flexible Pool ({unscheduledPool.length})
            </p>
            {unscheduledPool.slice(0, 3).map((item) => (
              <div key={item.id} className="cairn-sunken flex items-center justify-between gap-2 px-2.5 py-2">
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold text-[var(--text)]">{item.title}</p>
                  <p className="font-mono-num text-[10px] text-[var(--text-2)]">{item.estimatedDurationMinutes}m · flexible</p>
                </div>
                <button
                  type="button"
                  onClick={() => autoSlotBlock(item.id, today)}
                  className="min-h-[36px] shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                >
                  Slot Next Gap
                </button>
              </div>
            ))}
          </div>
        )}

        {completedTodayBlocks.length > 0 && (
          <div className="border-t border-[var(--line)] pt-2">
            <button
              type="button"
              onClick={() => setShowCompletedArchive((s) => !s)}
              className="flex min-h-[36px] w-full items-center justify-between text-xs font-semibold text-[var(--text-2)]"
            >
              <span>Completed Today ({completedTodayBlocks.length})</span>
              <span>{showCompletedArchive ? 'Hide' : 'Show'}</span>
            </button>
            {showCompletedArchive && (
              <div className="mt-1.5 space-y-1">
                {completedTodayBlocks.map((b) => (
                  <div
                    key={b.id}
                    className="flex items-center justify-between rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs"
                  >
                    <span className="truncate text-[var(--text-3)] line-through">
                      {b.scheduledTime} · {b.title}
                    </span>
                    <button
                      type="button"
                      onClick={() => toggleBlockComplete(b.id)}
                      className="whitespace-nowrap text-[11px] font-semibold text-[var(--text-2)]"
                    >
                      Reopen
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        <div className="flex items-center gap-2 border-t border-[var(--line)] pt-2">
          <button
            type="button"
            onClick={() => onNavigate('timeblocking', undefined, 'plan')}
            className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text)]"
          >
            <Clock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Open Full Horizon Plan
          </button>
          <button
            type="button"
            onClick={() => setQuickAddOpen(true)}
            className="flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3.5 text-xs font-semibold text-[var(--text)]"
          >
            <Plus className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Quick Add
          </button>
        </div>
      </section>
        </div>

        {/* RIGHT COLUMN (Desktop): Primary Life System, Daily Practices, Anti-Goals & Hubs */}
        <div className="space-y-4">
          {primarySystem && (
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <p className="text-[11px] font-semibold text-[var(--text-2)]">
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
              <div className="grid grid-cols-3 gap-1.5">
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
                      className={`flex min-h-[48px] flex-col items-start justify-center rounded-[var(--radius-ctrl)] border p-2 text-left transition-colors ${
                        activeToday
                          ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--ember)]'
                      }`}
                    >
                      <span className="text-[11px] font-bold text-[var(--text)]">{opt.label}</span>
                      <span className="line-clamp-1 text-[10px] text-[var(--text-2)]">{opt.sub}</span>
                    </button>
                  );
                })}
              </div>
            </section>
          )}

      {/* 5. Daily Practices / Habits Card */}
      <section className="cairn-card space-y-2.5">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
              Daily Practices ({habitsDone}/{allHabits.length})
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
                <option value="work">Craft & Focus</option>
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

        <div className="space-y-2">
          {visibleHabits.map((h) => {
            const count = habitCounts[h.id] ?? 0;
            const done = count >= h.g;
            const hCat = habitCategory(h);
            const cat = categoryMeta(hCat);
            return (
              <div
                key={h.id}
                className="cairn-card-interactive flex items-center justify-between gap-2.5 rounded-xl border px-3 py-2.5"
                style={{
                  backgroundColor: done ? 'var(--ok-soft)' : 'var(--surface-sunken)',
                  borderColor: done ? 'color-mix(in srgb, var(--ok) 35%, transparent)' : 'var(--line)',
                }}
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  <CategoryIconTile category={hCat} size="sm">
                    {done ? (
                      <Check className="h-3.5 w-3.5" style={{ color: 'var(--ok)' }} />
                    ) : undefined}
                  </CategoryIconTile>
                  <div className="min-w-0">
                    <p
                      className={`truncate text-xs font-semibold ${
                        done ? 'text-[var(--ok)]' : 'text-[var(--text)]'
                      }`}
                    >
                      {h.n}
                    </p>
                    {h.anchorCue && (
                      <p className="truncate text-[11px] text-[var(--text-2)]">{h.anchorCue}</p>
                    )}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => logHabit(h.id)}
                  className="min-h-[34px] shrink-0 rounded-lg border px-3 text-xs font-semibold transition-colors"
                  style={
                    done
                      ? {
                          borderColor: 'color-mix(in srgb, var(--ok) 40%, transparent)',
                          backgroundColor: 'var(--surface)',
                          color: 'var(--ok)',
                        }
                      : {
                          borderColor: cat.borderVar,
                          backgroundColor: 'var(--surface)',
                          color: 'var(--text)',
                        }
                  }
                >
                  {done ? 'Done ✓' : 'Check in'}
                </button>
              </div>
            );
          })}
        </div>
      </section>

      {/* 6. Active Offline Plugins & Due Recall & Quick Hub Jumpers */}
      <div className="grid grid-cols-2 gap-2.5">
        <button
          type="button"
          onClick={() => onNavigate('growth', 'recall')}
          className="cairn-card flex flex-col justify-between gap-2 text-left transition-colors hover:border-[var(--ember)]"
        >
          <div className="flex items-center justify-between">
            <Brain className="h-4 w-4 text-[var(--ember-text)]" />
            <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
              {dueRecallCount} due
            </span>
          </div>
          <div>
            <p className="text-xs font-semibold text-[var(--text)]">Feynman Recall</p>
            <p className="text-[10px] text-[var(--text-2)]">Active spaced review</p>
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('growth', 'studio')}
          className="cairn-card flex flex-col justify-between gap-2 text-left transition-colors hover:border-[var(--ember)]"
        >
          <div className="flex items-center justify-between">
            <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
            <span className="font-mono-num text-xs font-bold text-[var(--text-2)]">
              {state.transformationCycles.filter((c) => c.status === 'active').length} active
            </span>
          </div>
          <div>
            <p className="text-xs font-semibold text-[var(--text)]">Transformation</p>
            <p className="text-[10px] text-[var(--text-2)]">Domains & Focus Cycles</p>
          </div>
        </button>
      </div>

      {/* 7. Enabled Plugin Runner Card */}
      {activePlugins.map((plg) => (
        <section key={plg.id} className="cairn-card flex items-center justify-between gap-3">
          <div className="min-w-0">
            <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
              Offline Plugin · {plg.runsCount} runs
            </p>
            <p className="truncate text-xs font-semibold text-[var(--text)]">{plg.name}</p>
            <p className="truncate text-[11px] text-[var(--text-2)]">{plg.steps.join(' → ')}</p>
          </div>
          <button
            type="button"
            onClick={() => runOfflinePlugin(plg.id)}
            className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-2 text-xs font-semibold text-[var(--on-primary)]"
          >
            Run
          </button>
        </section>
      ))}

      {/* 8. Future Horizon & Reflect Strip */}
      <section className="cairn-card flex items-center justify-between gap-3">
        <div className="min-w-0">
          <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
            Future Horizon & Evening Journal
          </p>
          {state.futureHorizonPlans[0] ? (
            <button
              type="button"
              onClick={() => toggleFutureHorizonPlan(state.futureHorizonPlans[0].id)}
              className="mt-0.5 text-left text-xs font-medium text-[var(--text)]"
            >
              {state.futureHorizonPlans[0].done ? '✓ ' : '○ '}
              {state.futureHorizonPlans[0].title} ({state.futureHorizonPlans[0].startDate})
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

      {/* Anti-Goal Guardrails Strip */}
      {state.antiGoals.length > 0 && (
        <section className="cairn-card space-y-2">
          <div className="flex items-center justify-between">
            <h3 className="text-xs font-semibold text-[var(--text-2)]">Protective Guardrails</h3>
            <button
              type="button"
              onClick={() => onNavigate('urge')}
              className="text-xs font-semibold text-[var(--ember-text)]"
            >
              Urge Surf →
            </button>
          </div>
          {state.antiGoals.slice(0, 2).map((ag) => {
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
                  className={`shrink-0 rounded-[var(--radius-ctrl)] px-2.5 py-1 text-[11px] font-semibold ${
                    keptToday
                      ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                      : 'border border-[var(--line-strong)] bg-[var(--surface)] text-[var(--text)]'
                  }`}
                >
                  {keptToday ? 'Kept Clean ✓' : 'Check Clean'}
                </button>
              </div>
            );
          })}
        </section>
      )}
        </div>
      </div>
    </div>
  );
};
