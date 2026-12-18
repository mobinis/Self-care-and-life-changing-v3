import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  Check,
  ChevronLeft,
  ChevronRight,
  Clock,
  Coffee,
  Filter,
  Inbox,
  Pause,
  Play,
  Plus,
  Shield,
  SlidersHorizontal,
  Sparkles,
  Sunrise,
  Sunset,
  Trash2,
  Zap,
} from 'lucide-react';
import { FocusTimerRing, SolarDialSvg, bandCssColor } from '../components/SvgVisuals';
import {
  addDays,
  buildSkyHorizonBands,
  calculateEndTime,
  computeCircadianFitPct,
  findTimelineGaps,
  formatMinutes,
  getWeekDates,
  parseTimeToMinutes,
  resolveCurrentSkyPhase,
  todayStr,
} from '../engines/scienceAndSky';
import { parseSafeNumberInput } from '../engines/stateSanitizer';
import { useAppStore } from '../store/AppStore';
import type {
  BlockScopeVariant,
  PlanCanvasModeId,
  TimeBlockEnergy,
  TimeBlockTask,
  TimeBlockingModeId,
} from '../types';

const CATEGORY_OPTIONS = [
  { id: 'all', label: 'All' },
  { id: 'deep-work', label: 'Deep Craft' },
  { id: 'learning', label: 'Learning' },
  { id: 'health', label: 'Vitality' },
  { id: 'systems', label: 'Systems' },
  { id: 'relationships', label: 'Care' },
  { id: 'rest', label: 'Rest' },
];

export const TimeBlockingView: React.FC<{
  mode: TimeBlockingModeId;
  onChangeMode: (m: TimeBlockingModeId) => void;
}> = ({ mode, onChangeMode }) => {
  const {
    state,
    toggleLowEnergyMode,
    createTimeBlock,
    autoSlotBlock,
    updateBlock,
    deleteBlock,
    switchBlockScope,
    splitBlock,
    toggleBlockComplete,
    startFocusTimer,
    pauseResumeFocusTimer,
    toggleTimerRestMode,
    stepDownActiveTimer,
    extendActiveTimer,
    finishActiveTimer,
    logUnplannedTime,
    performDailyShutdown,
    updateCircadianConfig,
    showToast,
  } = useAppStore();

  const today = todayStr();
  const [selectedDate, setSelectedDate] = useState(today);
  const [canvasMode, setCanvasMode] = useState<PlanCanvasModeId>('sky_stream');
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [periodFilter, setPeriodFilter] = useState<'all' | 'morning' | 'afternoon' | 'evening'>('all');
  const [showFilters, setShowFilters] = useState(false);
  const [showSkySettings, setShowSkySettings] = useState(false);
  const [showOpenTimeFinder, setShowOpenTimeFinder] = useState(false);
  const [desiredSlotMins, setDesiredSlotMins] = useState(30);
  const [expandedBlockId, setExpandedBlockId] = useState<string | null>(null);

  // Quick-add / slot dialog
  const [quickSlotOpen, setQuickSlotOpen] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newTime, setNewTime] = useState('');
  const [newDuration, setNewDuration] = useState(45);
  const [newEnergy, setNewEnergy] = useState<TimeBlockEnergy>('deep');
  const [newCat, setNewCat] = useState('deep-work');
  const [selectedDialBlockId, setSelectedDialBlockId] = useState<string | null>(null);

  // Review / Unplanned state
  const [pastTitle, setPastTitle] = useState('');
  const [pastMins, setPastMins] = useState(25);
  const [pastOutcome, setPastOutcome] = useState<'productive' | 'recovery' | 'interruption'>('productive');
  const [shutdownNote, setShutdownNote] = useState(state.dayNotes[selectedDate] ?? '');
  const [rollover, setRollover] = useState(true);

  useEffect(() => {
    setShutdownNote(state.dayNotes[selectedDate] ?? '');
  }, [selectedDate, state.dayNotes]);

  const now = new Date();
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const skyBands = useMemo(() => buildSkyHorizonBands(state.circadianConfig), [state.circadianConfig]);
  const { band: liveBand } = resolveCurrentSkyPhase(nowMinutes, state.circadianConfig);

  const dayBlocks = useMemo(() => {
    return state.timeBlocks
      .filter((b) => b.date === selectedDate && (categoryFilter === 'all' || b.category === categoryFilter))
      .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime));
  }, [state.timeBlocks, selectedDate, categoryFilter]);

  const timelineBlocks = useMemo(() => dayBlocks.filter((b) => b.inTimeline), [dayBlocks]);
  const poolBlocks = useMemo(
    () => state.timeBlocks.filter((b) => !b.inTimeline && !b.completed),
    [state.timeBlocks]
  );

  const skyFitPct = useMemo(
    () => computeCircadianFitPct(timelineBlocks, state.circadianConfig),
    [timelineBlocks, state.circadianConfig]
  );

  const gaps = useMemo(
    () => findTimelineGaps(state.timeBlocks, selectedDate, state.circadianConfig, 20),
    [state.timeBlocks, selectedDate, state.circadianConfig]
  );

  const completedCount = timelineBlocks.filter((b) => b.completed).length;
  const plannedMins = timelineBlocks.reduce((s, b) => s + b.estimatedDurationMinutes, 0);
  const actualDoneMins = timelineBlocks
    .filter((b) => b.completed)
    .reduce((s, b) => s + (b.actualDurationMinutes || b.estimatedDurationMinutes), 0);

  const focalBlock: TimeBlockTask | undefined = useMemo(() => {
    if (state.activeTimer) {
      const active = state.timeBlocks.find((b) => b.id === state.activeTimer?.blockId);
      if (active) return active;
    }
    const open = timelineBlocks.filter((b) => !b.completed && b.status !== 'skipped');
    const ongoing = open.find((b) => {
      const s = parseTimeToMinutes(b.scheduledTime);
      return nowMinutes >= s && nowMinutes < s + b.estimatedDurationMinutes;
    });
    return ongoing ?? open[0];
  }, [timelineBlocks, state.activeTimer, state.timeBlocks, nowMinutes]);

  const nextAfterFocal = useMemo(
    () => timelineBlocks.find((b) => !b.completed && b.id !== focalBlock?.id),
    [timelineBlocks, focalBlock]
  );

  const openSlotCreator = (prefillTime: string, energy: TimeBlockEnergy) => {
    setNewTime(prefillTime);
    setNewEnergy(energy);
    setNewCat(energy === 'deep' ? 'deep-work' : energy === 'calm' ? 'health' : 'systems');
    setQuickSlotOpen(true);
  };

  const handleSaveSlot = () => {
    if (!newTitle.trim()) return;
    createTimeBlock({
      title: newTitle,
      date: selectedDate,
      scheduledTime: newTime || undefined,
      durationMinutes: newDuration,
      category: newCat,
      energy: newEnergy,
      inTimeline: true,
    });
    setNewTitle('');
    setNewTime('');
    setQuickSlotOpen(false);
  };

  const nudgeMinutes = (blk: TimeBlockTask, delta: number) => {
    const nextDur = Math.max(10, Math.min(180, blk.estimatedDurationMinutes + delta));
    updateBlock(blk.id, {
      estimatedDurationMinutes: nextDur,
      actualDurationMinutes: nextDur,
      plannedEndTime: blk.scheduledTime ? calculateEndTime(blk.scheduledTime, nextDur) : undefined,
    });
    showToast(`Adjusted '${blk.title}' to ${nextDur}m`);
  };

  const shiftBlockLater = (blk: TimeBlockTask, deltaMins: number) => {
    const base = blk.scheduledTime ? parseTimeToMinutes(blk.scheduledTime) : nowMinutes;
    const nextStart = formatMinutes(base + deltaMins);
    updateBlock(blk.id, {
      scheduledTime: nextStart,
      plannedEndTime: calculateEndTime(nextStart, blk.estimatedDurationMinutes),
    });
    showToast(`Shifted '${blk.title}' to ${nextStart}`);
  };

  const isLowEnergy = state.lowEnergyMode || state.mvdModeEnabled;

  return (
    <div className="space-y-3">
      {/* 1. Native Mode Switcher Card: [ Now | Plan | Review ] + Date Stepper */}
      <section className="cairn-card space-y-2.5 !p-3">
        <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {(
            [
              { id: 'now', label: 'Now' },
              { id: 'plan', label: 'Plan' },
              { id: 'review', label: 'Review' },
            ] as const
          ).map((tab) => {
            const active = mode === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => onChangeMode(tab.id)}
                className={`min-h-[42px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold transition-colors ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="text-[11px] text-[var(--text-2)]">
            {mode === 'now'
              ? 'Now-first Practice Rail · One focal block at a time'
              : mode === 'plan'
              ? 'Flexible Day Rail · Horizon overview & open gaps'
              : 'Honest Review Ledger · Planned vs. actual reality'}
          </p>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => openSlotCreator('', liveBand.recommendedEnergy)}
              className="inline-flex min-h-[38px] items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Plus className="h-3.5 w-3.5" /> Add Block
            </button>
            <button
              type="button"
              onClick={() => setShowSkySettings((s) => !s)}
              aria-label="Sky horizon settings"
              className={`flex h-[38px] w-[38px] items-center justify-center rounded-[var(--radius-ctrl)] border ${
                showSkySettings
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <SlidersHorizontal className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        {/* Date Stepper & Metrics Row */}
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[var(--line)] pt-2">
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setSelectedDate((d) => addDays(d, -1))}
              aria-label="Previous day"
              className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
            >
              <ChevronLeft className="h-4 w-4" />
            </button>
            <div className="px-1.5">
              <div className="flex items-center gap-1.5">
                <span className="text-xs font-semibold text-[var(--text)]">
                  {selectedDate === today ? 'Today' : selectedDate}
                </span>
                {selectedDate === today && (
                  <span className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                    · Live
                  </span>
                )}
              </div>
              <p className="font-mono-num text-[10px] text-[var(--text-3)]">{selectedDate}</p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedDate((d) => addDays(d, 1))}
              aria-label="Next day"
              className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
            >
              <ChevronRight className="h-4 w-4" />
            </button>
            {selectedDate !== today && (
              <button
                type="button"
                onClick={() => setSelectedDate(today)}
                className="ml-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] px-2 py-1 text-[10px] font-semibold text-[var(--ember-text)]"
              >
                Today
              </button>
            )}
          </div>

          <div className="flex items-center gap-1.5">
            <span className="font-mono-num text-[11px] font-semibold text-[var(--text-2)]">
              {completedCount}/{timelineBlocks.length} · Fit {skyFitPct}%
            </span>
            <button
              type="button"
              onClick={toggleLowEnergyMode}
              className={`inline-flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] border px-2 text-[11px] font-semibold ${
                isLowEnergy
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <Zap className="h-3 w-3" /> Low-Energy
            </button>
            <button
              type="button"
              onClick={() => setShowFilters((f) => !f)}
              className={`inline-flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] border px-2 text-[11px] font-semibold ${
                showFilters || categoryFilter !== 'all'
                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <Filter className="h-3 w-3" />
            </button>
          </div>
        </div>

        {/* Category Filter Strip */}
        {(showFilters || categoryFilter !== 'all') && (
          <div className="flex flex-wrap gap-1.5 border-t border-[var(--line)] pt-2">
            {CATEGORY_OPTIONS.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setCategoryFilter(c.id)}
                className={`rounded-[var(--radius-ctrl)] border px-2.5 py-1 text-[11px] font-semibold ${
                  categoryFilter === c.id
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>
        )}

        {/* Circadian Wake/Sleep Settings Drawer */}
        {showSkySettings && (
          <div className="cairn-sunken grid grid-cols-2 gap-2 p-2.5 text-xs">
            <label className="space-y-1">
              <span className="flex items-center gap-1 text-[11px] text-[var(--text-2)]">
                <Sunrise className="h-3 w-3 text-[var(--ember-text)]" /> Wake Anchor
              </span>
              <input
                type="time"
                value={state.circadianConfig.wakeTimeStr}
                onChange={(e) => updateCircadianConfig({ wakeTimeStr: e.target.value })}
                className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
              />
            </label>
            <label className="space-y-1">
              <span className="flex items-center gap-1 text-[11px] text-[var(--text-2)]">
                <Sunset className="h-3 w-3 text-[var(--ember-text)]" /> Sleep Gate
              </span>
              <input
                type="time"
                value={state.circadianConfig.bedTimeStr}
                onChange={(e) => updateCircadianConfig({ bedTimeStr: e.target.value })}
                className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
              />
            </label>
          </div>
        )}
      </section>

      {/* Inline Slot Creator Card */}
      {quickSlotOpen && (
        <section className="cairn-card space-y-2.5 border-[var(--ember)]/50 bg-[var(--surface-raised)]">
          <div className="flex items-center justify-between">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--ember-text)]">
              Place on Sky Calendar
            </h3>
            <button
              type="button"
              onClick={() => setQuickSlotOpen(false)}
              className="text-xs font-semibold text-[var(--text-2)]"
            >
              Cancel
            </button>
          </div>
          <input
            type="text"
            autoFocus
            value={newTitle}
            onChange={(e) => setNewTitle(e.target.value)}
            placeholder="Block name (e.g., Write proposal, Mobility sprint)"
            className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-sm"
          />
          <div className="grid grid-cols-3 gap-2">
            <input
              type="time"
              value={newTime}
              onChange={(e) => setNewTime(e.target.value)}
              placeholder="Auto"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
            />
            <select
              value={newDuration}
              onChange={(e) => setNewDuration(Number(e.target.value))}
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            >
              {[15, 25, 30, 45, 60, 90].map((m) => (
                <option key={m} value={m}>
                  {m} min
                </option>
              ))}
            </select>
            <select
              value={newEnergy}
              onChange={(e) => setNewEnergy(e.target.value as TimeBlockEnergy)}
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            >
              <option value="deep">Deep</option>
              <option value="steady">Steady</option>
              <option value="calm">Calm</option>
            </select>
          </div>
          <button
            type="button"
            onClick={handleSaveSlot}
            className="flex min-h-[42px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            <Sparkles className="h-3.5 w-3.5" />
            {newTime ? `Schedule at ${newTime}` : 'Auto-Slot Best Sky Window'}
          </button>
        </section>
      )}

      {/* ==================== MODE 1: NOW (CALM SINGLE-BLOCK FOCUS) ==================== */}
      {mode === 'now' && (
        <div className="space-y-3">
          {/* Active Sky Atmosphere Focal Card */}
          <section
            style={{
              background: `linear-gradient(155deg, ${bandCssColor(liveBand.id)} 0%, var(--surface) 62%)`,
            }}
            className="cairn-card space-y-3.5 border-[var(--line-strong)]"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="font-mono-num text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                {liveBand.shortLabel} · {formatMinutes(nowMinutes)}
              </span>
              <span className="rounded-md border border-[var(--line)] bg-[var(--surface)]/80 px-2 py-0.5 font-mono-num text-[10px] font-semibold text-[var(--text-2)]">
                {liveBand.startTime}–{liveBand.endTime}
              </span>
            </div>

            {state.activeTimer ? (
              <div className="flex flex-col items-center gap-3 py-1">
                <div className="text-center">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ember-text)]">
                    Active Focus Session
                  </p>
                  <h2 className="font-display text-lg font-bold text-[var(--text)]">
                    {state.activeTimer.title}
                  </h2>
                </div>
                <FocusTimerRing
                  remainingSeconds={state.activeTimer.remainingSeconds}
                  plannedMinutes={state.activeTimer.plannedMinutes}
                  phase={state.activeTimer.phase}
                />
                {state.activeTimer.woopObstacle && (
                  <p className="cairn-sunken w-full px-3 py-2 text-center text-[11px] text-[var(--text-2)]">
                    If <span className="font-semibold text-[var(--text)]">{state.activeTimer.woopObstacle}</span> →{' '}
                    <span className="font-semibold text-[var(--ember-text)]">{state.activeTimer.woopPlan}</span>
                  </p>
                )}
                <div className="grid w-full grid-cols-4 gap-1.5">
                  <button
                    type="button"
                    onClick={pauseResumeFocusTimer}
                    className="flex min-h-[42px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                  >
                    {state.activeTimer.phase === 'paused' ? (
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
                    onClick={() => extendActiveTimer(5)}
                    className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] font-mono-num text-xs font-semibold"
                  >
                    +5m
                  </button>
                  <button
                    type="button"
                    onClick={toggleTimerRestMode}
                    className="flex min-h-[42px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold"
                  >
                    <Coffee className="h-3.5 w-3.5" /> Rest
                  </button>
                  <button
                    type="button"
                    onClick={() => finishActiveTimer('completed')}
                    className="flex min-h-[42px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Check className="h-3.5 w-3.5" /> Done
                  </button>
                </div>
                <button
                  type="button"
                  onClick={stepDownActiveTimer}
                  className="text-[11px] font-semibold text-[var(--text-2)] underline"
                >
                  Low-energy? Step down to minimum sprint
                </button>
              </div>
            ) : focalBlock ? (
              <div className="space-y-3">
                <div>
                  <p className="font-mono-num text-xs font-semibold text-[var(--text-2)]">
                    {focalBlock.scheduledTime || 'Open'}–{focalBlock.plannedEndTime || '--:--'} ·{' '}
                    {focalBlock.estimatedDurationMinutes}m ({focalBlock.scopeVariant})
                  </p>
                  <h2 className="font-display mt-0.5 text-lg font-bold text-[var(--text)]">
                    {focalBlock.title}
                  </h2>
                  <p className="mt-1 text-xs text-[var(--text-2)]">{liveBand.scienceCue}</p>
                </div>

                {/* Scope selector (Minimum / Standard / Stretch) */}
                <div className="grid grid-cols-3 gap-1.5">
                  {(['minimum', 'standard', 'stretch'] as BlockScopeVariant[]).map((scope) => (
                    <button
                      key={scope}
                      type="button"
                      onClick={() => switchBlockScope(focalBlock.id, scope)}
                      className={`min-h-[36px] rounded-[var(--radius-ctrl)] border text-[11px] font-semibold capitalize ${
                        focalBlock.scopeVariant === scope
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface)]/80 text-[var(--text-2)]'
                      }`}
                    >
                      {scope}
                    </button>
                  ))}
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => startFocusTimer(focalBlock.id)}
                    className="flex min-h-[46px] items-center justify-center gap-2 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Play className="h-4 w-4" /> Start Focus Timer
                  </button>
                  <button
                    type="button"
                    onClick={() => toggleBlockComplete(focalBlock.id)}
                    className="flex min-h-[46px] items-center justify-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold text-[var(--text)]"
                  >
                    <Check className="h-4 w-4 text-[var(--ok)]" /> Mark Complete
                  </button>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[var(--line)] pt-2 text-[11px]">
                  <button
                    type="button"
                    onClick={() => shiftBlockLater(focalBlock, 15)}
                    className="font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                  >
                    Slip +15m
                  </button>
                  <button
                    type="button"
                    onClick={() => splitBlock(focalBlock.id)}
                    className="font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                  >
                    Split into 2 halves
                  </button>
                  <button
                    type="button"
                    onClick={() => onChangeMode('plan')}
                    className="font-semibold text-[var(--ember-text)]"
                  >
                    View Full Sky Stream →
                  </button>
                </div>
              </div>
            ) : (
              <div className="space-y-2.5 py-2 text-center">
                <p className="text-sm font-semibold text-[var(--text)]">Your horizon is clear right now</p>
                <p className="text-xs text-[var(--text-2)]">{liveBand.scienceCue}</p>
                <button
                  type="button"
                  onClick={() => openSlotCreator(formatMinutes(nowMinutes), liveBand.recommendedEnergy)}
                  className="inline-flex min-h-[42px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
                >
                  <Plus className="h-4 w-4" /> Block Current Window
                </button>
              </div>
            )}
          </section>

          {/* Up Next & Buffer Status */}
          {nextAfterFocal && (
            <section className="cairn-card flex items-center justify-between gap-3">
              <div className="min-w-0">
                <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">Up Next</p>
                <p className="truncate text-sm font-semibold text-[var(--text)]">{nextAfterFocal.title}</p>
                <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                  {nextAfterFocal.scheduledTime} · {nextAfterFocal.estimatedDurationMinutes}m
                </p>
              </div>
              <button
                type="button"
                onClick={() => startFocusTimer(nextAfterFocal.id)}
                className="flex h-10 shrink-0 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
              >
                <Play className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Start
              </button>
            </section>
          )}

          {poolBlocks.length > 0 && (
            <section className="cairn-card space-y-2">
              <div className="flex items-center justify-between">
                <p className="text-xs font-bold text-[var(--text)]">Inbox Pool ({poolBlocks.length})</p>
                <button
                  type="button"
                  onClick={() => onChangeMode('plan')}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  Schedule in Plan →
                </button>
              </div>
              {poolBlocks.slice(0, 2).map((p) => (
                <div key={p.id} className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2">
                  <span className="truncate text-xs font-medium text-[var(--text)]">{p.title}</span>
                  <button
                    type="button"
                    onClick={() => autoSlotBlock(p.id, selectedDate)}
                    className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1 text-[11px] font-semibold text-[var(--on-ember)]"
                  >
                    Best Sky Fit
                  </button>
                </div>
              ))}
            </section>
          )}
        </div>
      )}

      {/* ==================== MODE 2: PLAN (SKY STREAM | SOLAR DIAL | WEEK) ==================== */}
      {mode === 'plan' && (
        <div className="space-y-3">
          {/* Canvas Style Switcher: Horizon | Solar Dial | Week */}
          <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-1">
            {(
              [
                { id: 'sky_stream', label: 'Horizon' },
                { id: 'solar_dial', label: 'Solar Dial' },
                { id: 'week', label: 'Week Horizon' },
              ] as const
            ).map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setCanvasMode(c.id)}
                className={`min-h-[40px] whitespace-nowrap rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                  canvasMode === c.id
                    ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                    : 'text-[var(--text-2)]'
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>

          {/* Responsive 2-column desktop grid for Plan mode */}
          <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-[minmax(0,1.35fr)_minmax(0,0.85fr)]">
            <div className="space-y-3">
          {/* CANVAS 1: OPTION B HORIZON & PRIMARY AGENDA */}
          {canvasMode === 'sky_stream' && (
            <div className="space-y-3">
              {/* Restrained Secondary Horizon Indicator (06:00–24:00 aligned to Morning / Afternoon / Evening) */}
              <section className="cairn-card space-y-3 !p-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="font-mono-num text-xs font-semibold text-[var(--ember-text)]">
                    Now {formatMinutes(nowMinutes)} · {liveBand.shortLabel}
                  </p>
                  <div className="flex items-center gap-1.5">
                    <span className="rounded bg-[var(--ember-soft)] px-2 py-0.5 font-mono-num text-[11px] font-bold text-[var(--ember-text)]">
                      Fit {skyFitPct}%
                    </span>
                    {timelineBlocks.reduce((s, b) => s + (b.bufferMinutes || 0), 0) > 0 && (
                      <span className="rounded bg-[var(--ok-soft)] px-2 py-0.5 font-mono-num text-[11px] font-semibold text-[var(--ok)]">
                        {timelineBlocks.reduce((s, b) => s + (b.bufferMinutes || 0), 0)}m cushion
                      </span>
                    )}
                  </div>
                </div>

                {/* 06:00–24:00 Horizon Bar aligned to Morning (6-12), Afternoon (12-18), Evening (18-24) */}
                <div
                  style={{
                    background: `linear-gradient(90deg, ${bandCssColor('dawn_wake')} 0%, ${bandCssColor('cortisol_peak')} 33%, ${bandCssColor('flow_band')} 55%, ${bandCssColor('thermal_dip')} 72%, ${bandCssColor('caffeine_cutoff')} 100%)`,
                  }}
                  className="relative h-6 w-full overflow-hidden rounded-[var(--radius-ctrl)] border border-[var(--line)]"
                  aria-label="Morning afternoon evening energy horizon"
                >
                  {timelineBlocks.map((blk) => {
                    const s = Math.min(1440, Math.max(360, parseTimeToMinutes(blk.scheduledTime)));
                    const dur = blk.estimatedDurationMinutes;
                    const leftPct = ((s - 360) / 1080) * 100;
                    const widthPct = Math.max(1.4, (dur / 1080) * 100);
                    return (
                      <div
                        key={blk.id}
                        style={{
                          left: `${leftPct}%`,
                          width: `${Math.min(100 - leftPct, widthPct)}%`,
                        }}
                        className={`absolute top-1 bottom-1 rounded-[2px] ${
                          blk.completed
                            ? 'bg-[var(--ok)] opacity-60'
                            : blk.category === 'rest' || blk.energy === 'calm'
                            ? 'bg-[var(--ok)] opacity-80'
                            : blk.category === 'deep-work'
                            ? 'bg-[var(--ember)] opacity-90'
                            : 'bg-[var(--primary)] opacity-85'
                        }`}
                        title={`${blk.title} (${blk.scheduledTime}–${blk.plannedEndTime})`}
                      />
                    );
                  })}

                  {/* Aligned dividers at 12:00 (33.3%) and 18:00 (66.7%) */}
                  <div className="absolute left-[33.333%] top-0 bottom-0 w-[1px] bg-[var(--line-strong)]" />
                  <div className="absolute left-[66.666%] top-0 bottom-0 w-[1px] bg-[var(--line-strong)]" />

                  {selectedDate === today && nowMinutes >= 360 && (
                    <div
                      style={{ left: `${Math.min(99, ((nowMinutes - 360) / 1080) * 100)}%` }}
                      className="absolute top-0 bottom-0 w-0.5 bg-[var(--ember)]"
                    />
                  )}
                </div>

                {/* Aligned Morning / Afternoon / Evening Chapter Filters */}
                <div className="grid grid-cols-4 gap-1.5">
                  {(
                    [
                      {
                        id: 'morning',
                        label: 'Morning',
                        sub: `${timelineBlocks.filter((b) => {
                          const m = parseTimeToMinutes(b.scheduledTime);
                          return m >= 360 && m < 720;
                        }).length} · 6–12`,
                      },
                      {
                        id: 'afternoon',
                        label: 'Afternoon',
                        sub: `${timelineBlocks.filter((b) => {
                          const m = parseTimeToMinutes(b.scheduledTime);
                          return m >= 720 && m < 1080;
                        }).length} · 12–18`,
                      },
                      {
                        id: 'evening',
                        label: 'Evening',
                        sub: `${timelineBlocks.filter((b) => {
                          const m = parseTimeToMinutes(b.scheduledTime);
                          return m >= 1080 || m < 360;
                        }).length} · 18–24`,
                      },
                      {
                        id: 'all',
                        label: 'All',
                        sub: `${timelineBlocks.length} total`,
                      },
                    ] as const
                  ).map((btn) => {
                    const isSel = periodFilter === btn.id;
                    return (
                      <button
                        key={btn.id}
                        type="button"
                        onClick={() => setPeriodFilter(btn.id)}
                        className={`flex min-h-[46px] flex-col items-center justify-center rounded-[var(--radius-ctrl)] border px-1 py-1 text-center transition-colors ${
                          isSel
                            ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                        }`}
                      >
                        <span className="text-[11px] font-bold">{btn.label}</span>
                        <span className="font-mono-num text-[10px] opacity-80">{btn.sub}</span>
                      </button>
                    );
                  })}
                </div>

                {/* Find Open Time Action Strip */}
                {(() => {
                  const upcomingGaps = gaps.filter(
                    (g) => selectedDate !== today || parseTimeToMinutes(g.endTime) > nowMinutes
                  );
                  const matchingGaps = upcomingGaps.filter((g) => g.durationMinutes >= desiredSlotMins);
                  return (
                    <div className="space-y-2 border-t border-[var(--line)] pt-2">
                      <div className="flex items-center justify-between gap-2">
                        <button
                          type="button"
                          onClick={() => setShowOpenTimeFinder((v) => !v)}
                          className={`flex min-h-[42px] flex-1 items-center justify-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
                            showOpenTimeFinder
                              ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                              : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]'
                          }`}
                        >
                          <Clock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                          {showOpenTimeFinder ? 'Hide Open Time' : `Find Open Time (${upcomingGaps.length})`}
                        </button>
                        <button
                          type="button"
                          onClick={() => openSlotCreator('09:00', liveBand.recommendedEnergy)}
                          className="flex min-h-[42px] items-center justify-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
                        >
                          <Plus className="h-3.5 w-3.5" /> Add Block
                        </button>
                      </div>

                      {showOpenTimeFinder && (
                        <div className="cairn-sunken space-y-2.5 border-[var(--ember)]/40 p-3">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-2)]">
                              Open Gaps ({matchingGaps.length} match {desiredSlotMins}m+)
                            </span>
                            <div className="flex items-center gap-1">
                              {[15, 30, 45, 60, 90].map((m) => (
                                <button
                                  key={m}
                                  type="button"
                                  onClick={() => setDesiredSlotMins(m)}
                                  className={`min-h-[30px] rounded border px-2 font-mono-num text-[10px] font-semibold ${
                                    desiredSlotMins === m
                                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                                      : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
                                  }`}
                                >
                                  {m}m
                                </button>
                              ))}
                            </div>
                          </div>

                          {matchingGaps.length === 0 ? (
                            <p className="text-xs text-[var(--text-2)]">
                              No {desiredSlotMins}m open gaps left today. Try 15m or add an item to the flexible pool.
                            </p>
                          ) : (
                            <div className="space-y-1.5">
                              {matchingGaps.slice(0, 5).map((gap) => (
                                <div
                                  key={`${gap.startTime}-${gap.endTime}`}
                                  className="flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-2"
                                >
                                  <div className="min-w-0">
                                    <p className="font-mono-num text-xs font-semibold text-[var(--text)]">
                                      {gap.startTime}–{gap.endTime} ({gap.durationMinutes}m open)
                                    </p>
                                  </div>
                                  <div className="flex shrink-0 items-center gap-1.5">
                                    {poolBlocks[0] && (
                                      <button
                                        type="button"
                                        onClick={() => {
                                          const targetPool = poolBlocks[0];
                                          updateBlock(targetPool.id, {
                                            date: selectedDate,
                                            inTimeline: true,
                                            scheduledTime: gap.startTime,
                                            plannedEndTime: calculateEndTime(
                                              gap.startTime,
                                              Math.min(gap.durationMinutes, targetPool.estimatedDurationMinutes)
                                            ),
                                          });
                                          showToast(`Placed '${targetPool.title}' at ${gap.startTime}`);
                                        }}
                                        className="min-h-[34px] whitespace-nowrap rounded border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2 text-[11px] font-semibold text-[var(--text)]"
                                      >
                                        Place Pool
                                      </button>
                                    )}
                                    <button
                                      type="button"
                                      onClick={() => {
                                        setNewDuration(Math.min(gap.durationMinutes, desiredSlotMins));
                                        openSlotCreator(gap.startTime, liveBand.recommendedEnergy);
                                      }}
                                      className="min-h-[34px] whitespace-nowrap rounded bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                                    >
                                      + Block
                                    </button>
                                  </div>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  );
                })()}
              </section>

              {/* Primary Scrollable Agenda */}
              <section className="cairn-card space-y-3.5">
                {timelineBlocks.length === 0 ? (
                  <div className="cairn-sunken space-y-2 p-4 text-center">
                    <p className="text-xs text-[var(--text-2)]">Your horizon is completely clear on this date.</p>
                    <button
                      type="button"
                      onClick={() => openSlotCreator('09:00', 'deep')}
                      className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      <Plus className="h-4 w-4" /> Schedule First Block
                    </button>
                  </div>
                ) : (
                  [
                    { id: 'morning', label: 'Morning', startMin: 360, endMin: 720, defaultSlot: '09:00' },
                    { id: 'afternoon', label: 'Afternoon', startMin: 720, endMin: 1080, defaultSlot: '14:00' },
                    { id: 'evening', label: 'Evening', startMin: 1080, endMin: 1440, includePreDawn: true, defaultSlot: '19:00' },
                  ]
                    .filter((p) => periodFilter === 'all' || periodFilter === p.id)
                    .map((period) => {
                      const periodBlocks = timelineBlocks.filter((b) => {
                        const m = parseTimeToMinutes(b.scheduledTime);
                        return (m >= period.startMin && m < period.endMin) || ('includePreDawn' in period && period.includePreDawn && m < 360);
                      });
                      const periodMins = periodBlocks.reduce((s, b) => s + b.estimatedDurationMinutes, 0);

                      return (
                        <div key={period.id} className="space-y-2">
                          <div className="flex items-center justify-between px-1">
                            <span className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                              {period.label} · {periodBlocks.length} ({periodMins}m)
                            </span>
                            <button
                              type="button"
                              onClick={() => openSlotCreator(period.defaultSlot, 'deep')}
                              className="whitespace-nowrap text-[10px] font-semibold text-[var(--ember-text)]"
                            >
                              + Place at {period.defaultSlot}
                            </button>
                          </div>

                          {periodBlocks.length === 0 ? (
                            <div className="flex min-h-[44px] items-center justify-between rounded-[var(--radius-ctrl)] border border-dashed border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs text-[var(--text-3)]">
                              <span>Open {period.label.toLowerCase()} window</span>
                              <button
                                type="button"
                                onClick={() => openSlotCreator(period.defaultSlot, 'deep')}
                                className="whitespace-nowrap text-[11px] font-semibold text-[var(--ember-text)]"
                              >
                                + Schedule
                              </button>
                            </div>
                          ) : (
                            <div className="space-y-2">
                              {periodBlocks.map((blk, idx) => {
                                const prevBlk = periodBlocks[idx - 1];
                                const startM = parseTimeToMinutes(blk.scheduledTime);
                                const prevEndM = prevBlk
                                  ? parseTimeToMinutes(prevBlk.scheduledTime) + prevBlk.estimatedDurationMinutes
                                  : null;
                                const hasBufferGap = prevEndM !== null && startM - prevEndM >= 15;
                                const isRecoveryBlock = blk.category === 'rest' || blk.energy === 'calm';
                                const isExpanded = expandedBlockId === blk.id;
                                const isActiveTimerHere = state.activeTimer?.blockId === blk.id;
                                const isPausedTimerHere = isActiveTimerHere && state.activeTimer?.phase === 'paused';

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
                                          onClick={() => openSlotCreator(formatMinutes(prevEndM!), 'calm')}
                                          className="whitespace-nowrap text-[10px] font-semibold text-[var(--ember-text)]"
                                        >
                                          + Fill
                                        </button>
                                      </div>
                                    )}

                                    <div
                                      className={`rounded-[var(--radius-ctrl)] border bg-[var(--surface)] p-2.5 ${
                                        blk.completed
                                          ? 'border-[var(--ok)]/40 opacity-75'
                                          : isActiveTimerHere
                                          ? 'border-[var(--ember)]'
                                          : isRecoveryBlock
                                          ? 'border-[var(--ok)]/45'
                                          : 'border-[var(--line-strong)]'
                                      }`}
                                    >
                                      <div className="flex items-start justify-between gap-2">
                                        <button
                                          type="button"
                                          onClick={() => toggleBlockComplete(blk.id)}
                                          className="flex min-w-0 flex-1 items-start gap-2.5 text-left"
                                        >
                                          <span
                                            className={`mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-md border ${
                                              blk.completed
                                                ? 'border-[var(--ok)] bg-[var(--ok)] text-white'
                                                : 'border-[var(--line-strong)] bg-[var(--surface-sunken)]'
                                            }`}
                                          >
                                            {blk.completed && <Check className="h-3.5 w-3.5" />}
                                          </span>
                                          <div className="min-w-0">
                                            <p
                                              className={`text-xs font-semibold ${
                                                blk.completed ? 'text-[var(--text-3)] line-through' : 'text-[var(--text)]'
                                              }`}
                                            >
                                              {blk.title}
                                            </p>
                                            <p className="mt-0.5 font-mono-num text-[10px] text-[var(--text-2)]">
                                              {blk.scheduledTime}–{blk.plannedEndTime} · {blk.estimatedDurationMinutes}m · {blk.scopeVariant}
                                              {blk.bufferMinutes && blk.bufferMinutes > 0 ? ` · +${blk.bufferMinutes}m cushion` : ''}
                                            </p>
                                          </div>
                                        </button>

                                        <div className="flex shrink-0 items-center gap-1">
                                          {!blk.completed && (
                                            <button
                                              type="button"
                                              onClick={() => {
                                                if (isActiveTimerHere) pauseResumeFocusTimer();
                                                else startFocusTimer(blk.id);
                                              }}
                                              aria-label={isActiveTimerHere && !isPausedTimerHere ? 'Pause block' : 'Start block'}
                                              className="flex h-9 w-9 items-center justify-center rounded-md bg-[var(--ember-soft)] text-[var(--ember-text)]"
                                            >
                                              {isActiveTimerHere && !isPausedTimerHere ? (
                                                <Pause className="h-3.5 w-3.5" />
                                              ) : (
                                                <Play className="h-3.5 w-3.5" />
                                              )}
                                            </button>
                                          )}
                                          <button
                                            type="button"
                                            onClick={() => setExpandedBlockId(isExpanded ? null : blk.id)}
                                            aria-label="Adjust block options"
                                            className={`flex h-9 items-center gap-1 rounded-md border px-2 text-[11px] font-semibold ${
                                              isExpanded
                                                ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                                                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                                            }`}
                                          >
                                            Adjust
                                          </button>
                                        </div>
                                      </div>

                                      {/* Progressive disclosure adjust drawer */}
                                      {isExpanded && (
                                        <div className="mt-2.5 space-y-2 border-t border-[var(--line)] pt-2">
                                          <div className="flex flex-wrap items-center gap-1.5">
                                            <button
                                              type="button"
                                              onClick={() => nudgeMinutes(blk, -15)}
                                              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-[11px] font-semibold"
                                            >
                                              -15m
                                            </button>
                                            <button
                                              type="button"
                                              onClick={() => nudgeMinutes(blk, 15)}
                                              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-[11px] font-semibold"
                                            >
                                              +15m
                                            </button>
                                            {blk.estimatedDurationMinutes >= 30 && (
                                              <button
                                                type="button"
                                                onClick={() => splitBlock(blk.id)}
                                                className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[11px] font-semibold"
                                              >
                                                Split
                                              </button>
                                            )}
                                            <button
                                              type="button"
                                              onClick={() => autoSlotBlock(blk.id, selectedDate)}
                                              className="min-h-[34px] rounded border border-[var(--ember)]/40 bg-[var(--ember-soft)] px-2 text-[11px] font-semibold text-[var(--ember-text)]"
                                            >
                                              Fit to Sky
                                            </button>
                                            <button
                                              type="button"
                                              onClick={() => deleteBlock(blk.id)}
                                              aria-label="Remove block"
                                              className="ml-auto flex h-[34px] w-[34px] items-center justify-center rounded border border-[var(--line)] text-[var(--danger)]"
                                            >
                                              <Trash2 className="h-3.5 w-3.5" />
                                            </button>
                                          </div>
                                          <div className="grid grid-cols-3 gap-1.5">
                                            {(['minimum', 'standard', 'stretch'] as BlockScopeVariant[]).map((sc) => (
                                              <button
                                                key={sc}
                                                type="button"
                                                onClick={() => switchBlockScope(blk.id, sc)}
                                                className={`min-h-[32px] rounded border text-[11px] font-semibold capitalize ${
                                                  blk.scopeVariant === sc
                                                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                                                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                                                }`}
                                              >
                                                {sc}
                                              </button>
                                            ))}
                                          </div>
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
                    })
                )}
              </section>
            </div>
          )}

          {/* CANVAS 2: 24-HOUR SOLAR DIAL */}
          {canvasMode === 'solar_dial' && (
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                    24-Hour Circadian Solar Dial
                  </h3>
                  <p className="text-[11px] text-[var(--text-3)]">
                    Tap any scheduled arc to inspect or launch focus
                  </p>
                </div>
                <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
                  Fit {skyFitPct}%
                </span>
              </div>
              <SolarDialSvg
                bands={skyBands}
                blocks={timelineBlocks}
                nowMinutes={nowMinutes}
                selectedBlockId={selectedDialBlockId}
                onSelectBlock={(b) => setSelectedDialBlockId(b.id)}
              />
            </section>
          )}

          {/* CANVAS 3: 7-DAY WEEK HORIZON */}
          {canvasMode === 'week' && (
            <section className="cairn-card space-y-2.5">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                7-Day Sky Balance
              </h3>
              <div className="space-y-1.5">
                {getWeekDates(selectedDate).map((d) => {
                  const blocksForDay = state.timeBlocks.filter((b) => b.date === d && b.inTimeline);
                  const doneForDay = blocksForDay.filter((b) => b.completed).length;
                  const fitForDay = computeCircadianFitPct(blocksForDay, state.circadianConfig);
                  const hrs =
                    Math.round((blocksForDay.reduce((s, b) => s + b.estimatedDurationMinutes, 0) / 60) * 10) / 10;
                  const isSel = d === selectedDate;
                  return (
                    <button
                      key={d}
                      type="button"
                      onClick={() => {
                        setSelectedDate(d);
                        setCanvasMode('sky_stream');
                      }}
                      className={`flex min-h-[44px] w-full items-center justify-between rounded-[var(--radius-ctrl)] border px-3 py-2 text-left text-xs ${
                        isSel
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                      }`}
                    >
                      <div>
                        <span className="font-mono-num font-bold text-[var(--text)]">
                          {d === today ? `${d} · Today` : d}
                        </span>
                        <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                          {doneForDay}/{blocksForDay.length} blocks · {hrs}h planned
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="font-mono-num text-[11px] font-semibold text-[var(--ember-text)]">
                          Fit {fitForDay}%
                        </span>
                        <ArrowRight className="h-3.5 w-3.5 text-[var(--text-3)]" />
                      </div>
                    </button>
                  );
                })}
              </div>
            </section>
          )}

          </div>
          {/* RIGHT SIDEBAR: UNSCHEDULED INBOX POOL & LIVE BAND */}
          <div className="space-y-3">
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-1.5">
                <Inbox className="h-4 w-4 text-[var(--ember-text)]" />
                <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                  Unscheduled Inbox Pool ({poolBlocks.length})
                </h3>
              </div>
              <button
                type="button"
                onClick={() => {
                  createTimeBlock({
                    title: `Quick Block ${poolBlocks.length + 1}`,
                    date: selectedDate,
                    durationMinutes: 30,
                    category: 'systems',
                    energy: 'steady',
                    inTimeline: false,
                  });
                }}
                className="text-[11px] font-semibold text-[var(--ember-text)]"
              >
                + Add to Pool
              </button>
            </div>

            {poolBlocks.length === 0 ? (
              <p className="text-xs text-[var(--text-2)]">
                Inbox pool is clear. Items queued from Growth or Quick Capture appear here ready to auto-fit.
              </p>
            ) : (
              <div className="space-y-2">
                {poolBlocks.map((item) => (
                  <div
                    key={item.id}
                    className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text)]">{item.title}</p>
                      <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                        {item.estimatedDurationMinutes}m · {item.energy} focus
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => autoSlotBlock(item.id, selectedDate)}
                      className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-[11px] font-semibold text-[var(--on-ember)]"
                    >
                      Best Sky Fit
                    </button>
                  </div>
                ))}
              </div>
            )}
          </section>
          </div>
          </div>
        </div>
      )}

      {/* ==================== MODE 3: REVIEW (PLANNED VS ACTUAL & SHUTDOWN) ==================== */}
      {mode === 'review' && (
        <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
        <div className="space-y-3">
          <section className="cairn-card space-y-3">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Planned vs Actual Execution
            </h3>
            <div className="grid grid-cols-3 gap-2">
              <div className="cairn-sunken p-2.5 text-center">
                <p className="font-mono-num text-base font-bold text-[var(--text)]">
                  {Math.round((plannedMins / 60) * 10) / 10}h
                </p>
                <p className="text-[10px] text-[var(--text-2)]">Planned</p>
              </div>
              <div className="cairn-sunken p-2.5 text-center">
                <p className="font-mono-num text-base font-bold text-[var(--ok)]">
                  {Math.round((actualDoneMins / 60) * 10) / 10}h
                </p>
                <p className="text-[10px] text-[var(--text-2)]">Completed</p>
              </div>
              <div className="cairn-sunken p-2.5 text-center">
                <p className="font-mono-num text-base font-bold text-[var(--ember-text)]">
                  {skyFitPct}%
                </p>
                <p className="text-[10px] text-[var(--text-2)]">Sky Fit</p>
              </div>
            </div>
          </section>

          {/* Log Past / Unplanned Time */}
          <section className="cairn-card space-y-2.5">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Log Unplanned or Past Time
            </h3>
            <input
              type="text"
              value={pastTitle}
              onChange={(e) => setPastTitle(e.target.value)}
              placeholder="What happened outside the plan?"
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
            />
            <div className="grid grid-cols-3 gap-2">
              <input
                type="number"
                min={5}
                value={pastMins}
                onChange={(e) => setPastMins(parseSafeNumberInput(e.target.value, 5, 5, 480))}
                aria-label="Duration in minutes"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
              <select
                value={pastOutcome}
                onChange={(e) => setPastOutcome(e.target.value as typeof pastOutcome)}
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                <option value="productive">Productive Work</option>
                <option value="recovery">Rest / Recovery</option>
                <option value="interruption">Interruption</option>
              </select>
            </div>
            <button
              type="button"
              onClick={() => {
                if (!pastTitle.trim()) return;
                logUnplannedTime({
                  date: selectedDate,
                  title: pastTitle.trim(),
                  startTime: formatMinutes(nowMinutes),
                  durationMinutes: pastMins,
                  category: 'systems',
                  outcome: pastOutcome,
                });
                setPastTitle('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Log Unplanned Entry
            </button>

            {state.unplannedTimeLogs.filter((u) => u.date === selectedDate).length > 0 && (
              <div className="space-y-1.5 pt-1">
                {state.unplannedTimeLogs
                  .filter((u) => u.date === selectedDate)
                  .map((u) => (
                    <div key={u.id} className="cairn-sunken flex items-center justify-between px-3 py-1.5 text-xs">
                      <span>{u.title}</span>
                      <span className="font-mono-num text-[var(--text-2)]">
                        {u.durationMinutes}m · {u.outcome}
                      </span>
                    </div>
                  ))}
              </div>
            )}
          </section>

          </div>
          {/* Right Column: Daily Shutdown & Rollover */}
          <section className="cairn-card space-y-2.5">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Daily Shutdown & Rollover
            </h3>
            <textarea
              value={shutdownNote}
              onChange={(e) => setShutdownNote(e.target.value)}
              rows={3}
              placeholder="One honest takeaway before closing the day (saved to Reflect Journal)..."
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
            />
            <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
              <input
                type="checkbox"
                checked={rollover}
                onChange={(e) => setRollover(e.target.checked)}
              />
              Roll unfinished blocks from {selectedDate} to tomorrow cleanly
            </label>
            <button
              type="button"
              onClick={() => performDailyShutdown(selectedDate, rollover, shutdownNote)}
              className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Complete Evening Shutdown
            </button>
          </section>
        </div>
      )}
    </div>
  );
};
