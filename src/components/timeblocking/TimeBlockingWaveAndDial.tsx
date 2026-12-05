import React, { useEffect, useMemo, useState } from 'react';
import {
  Clock,
  Copy,
  Edit3,
  Layers,
  Minus,
  Pause,
  Play,
  Plus,
  RotateCcw,
  Shield,
  SlidersHorizontal,
  Timer,
} from 'lucide-react';
import type { ActiveTimeBlockTimerSession, CategoryTag, TimeBlockTask } from '../../types';
import {
  DialArcSlice,
  WaveDialDayProjection,
  formatBufferMeaningLabel,
  resolveEffectiveBlockDuration,
  resolveEffectiveBlockTitle,
} from '../../utils/timeBlockLifecycle';
import { computeSnapshot } from '../../utils/timeBlockTimerEngine';

export type PlanCanvasMode = 'wave' | 'dial' | 'grid';

const STATE_DOT_COLOR: Record<string, string> = {
  active: 'var(--ember)',
  ready: 'var(--ok)',
  planned: 'var(--text-2)',
  completed: 'var(--ok)',
  partial: 'var(--warn)',
  missed: 'var(--danger)',
  interrupted: 'var(--danger)',
  paused: 'var(--warn)',
  recovered: 'var(--ok)',
  cancelled: 'var(--text-3)',
  retired: 'var(--text-3)',
  flexible: 'var(--ember-text)',
};

export const WaveDialCanvasSwitcher: React.FC<{
  mode: PlanCanvasMode;
  onChangeMode: (mode: PlanCanvasMode) => void;
}> = ({ mode, onChangeMode }) => {
  const options: Array<{ id: PlanCanvasMode; label: string; hint: string }> = [
    { id: 'wave', label: 'Wave Horizon', hint: 'Chapters + compact blocks (Default)' },
    { id: 'dial', label: 'Radial Dial', hint: '24-hour arc focus canvas' },
    { id: 'grid', label: 'Grid (Secondary)', hint: 'Slot calendar when needed' },
  ];

  return (
    <div
      className="flex flex-wrap items-center gap-1.5 rounded-xl bg-[var(--surface-sunken)] p-1 border border-[var(--line)]"
      role="tablist"
      aria-label="Plan canvas mode"
    >
      {options.map(opt => {
        const selected = mode === opt.id;
        return (
          <button
            key={opt.id}
            type="button"
            role="tab"
            aria-selected={selected}
            title={opt.hint}
            onClick={() => onChangeMode(opt.id)}
            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
              selected
                ? 'bg-[var(--surface)] text-[var(--text)] border border-[var(--line-strong)] shadow-xs'
                : 'text-[var(--text-2)] hover:text-[var(--text)] border border-transparent'
            }`}
          >
            {opt.label}
          </button>
        );
      })}
    </div>
  );
};

interface WaveAndDialCallbacks {
  projection: WaveDialDayProjection;
  categories: CategoryTag[];
  activeTimer: ActiveTimeBlockTimerSession | null;
  ambientGradientEnabled?: boolean;
  onStartTimer: (task: TimeBlockTask) => void;
  onPauseBlock: (blockId: string) => void;
  onResumeBlock: (blockId: string) => void;
  onToggleComplete: (task: TimeBlockTask) => void;
  onEditBlock: (task: TimeBlockTask) => void;
  onResizeDelta: (task: TimeBlockTask, deltaMinutes: number) => void;
  onDuplicateBlock: (task: TimeBlockTask) => void;
  onCombineNext: (first: TimeBlockTask, second: TimeBlockTask) => void;
  onSwitchScopeVariant: (task: TimeBlockTask, variant: 'minimum' | 'standard' | 'stretch') => void;
  onRetireOrPause: (task: TimeBlockTask, action: 'pause' | 'retire') => void;
  onCreateRecoveryStep: (task: TimeBlockTask) => void;
  onQuickAddAtTime: (startTime: string, durationMinutes?: number) => void;
  onScheduleFlexibleBlock: (task: TimeBlockTask) => void;
  onOpenTimerModal: () => void;
}

export const EnergyWaveHorizonTimeline: React.FC<WaveAndDialCallbacks> = ({
  projection,
  categories,
  activeTimer,
  ambientGradientEnabled = true,
  onStartTimer,
  onPauseBlock,
  onResumeBlock,
  onToggleComplete,
  onEditBlock,
  onResizeDelta,
  onDuplicateBlock,
  onCombineNext,
  onSwitchScopeVariant,
  onRetireOrPause,
  onCreateRecoveryStep,
  onQuickAddAtTime,
  onScheduleFlexibleBlock,
  onOpenTimerModal,
}) => {
  const { timeline } = projection;
  const [tickNowMs, setTickNowMs] = useState<number>(() => Date.now());

  useEffect(() => {
    if (!activeTimer || activeTimer.phase === 'ended' || activeTimer.phase === 'paused') {
      return;
    }
    const id = window.setInterval(() => setTickNowMs(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, [activeTimer?.sessionId, activeTimer?.phase]);

  const catMap = useMemo(() => new Map(categories.map(c => [c.id, c])), [categories]);
  const liveSnap = useMemo(
    () => (activeTimer ? computeSnapshot(activeTimer, tickNowMs) : null),
    [activeTimer, tickNowMs]
  );

  const nowHHMM = `${String(Math.floor(projection.currentMinuteInDay / 60)).padStart(2, '0')}:${String(
    projection.currentMinuteInDay % 60
  ).padStart(2, '0')}`;

  return (
    <div className="space-y-4">
      {/* Compact Wave Horizon Summary */}
      <div
        className={`rounded-xl border border-[var(--line)] p-4 ${
          ambientGradientEnabled ? 'bg-[var(--surface)]' : 'bg-[var(--surface-sunken)]'
        }`}
      >
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-[var(--text-3)]">
              Wave Horizon · {projection.selectedDate}
            </p>
            <h3 className="text-sm font-semibold text-[var(--text)] mt-0.5 tabular-nums">
              {timeline.counts.totalActionable} active blocks ·{' '}
              {timeline.counts.remainingPlannedMinutes}m planned · {timeline.counts.completed} done
            </h3>
          </div>
          {activeTimer && liveSnap ? (
            <button
              type="button"
              onClick={onOpenTimerModal}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs font-semibold text-[var(--ember-text)] flex items-center gap-2 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Timer className="w-4 h-4 shrink-0" />
              <span className="tabular-nums">
                {activeTimer.title} · {liveSnap.formattedRemaining}
              </span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => onQuickAddAtTime(nowHHMM, 25)}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Plus className="w-4 h-4 shrink-0" />
              New block
            </button>
          )}
        </div>
      </div>

      {/* Empty Horizon Guidance */}
      {timeline.timelinePeriods.length === 0 && timeline.unscheduledBlocks.length === 0 && (
        <div className="rounded-xl border border-dashed border-[var(--line-strong)] bg-[var(--surface)] p-6 text-center space-y-3">
          <p className="text-sm font-semibold text-[var(--text)]">
            Clear horizon for {projection.selectedDate}
          </p>
          <p className="text-xs text-[var(--text-2)] max-w-md mx-auto">
            Add one realistic block, set a flexible time window, or copy a plan from today without overcrowding your schedule.
          </p>
          <div className="flex flex-wrap items-center justify-center gap-2">
            <button
              type="button"
              onClick={() => onQuickAddAtTime('09:00', 30)}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
            >
              + Plan morning block (09:00)
            </button>
            <button
              type="button"
              onClick={() => onQuickAddAtTime('14:00', 25)}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs font-medium whitespace-nowrap shrink-0 cursor-pointer"
            >
              + Plan afternoon block (14:00)
            </button>
          </div>
        </div>
      )}

      {/* Chapter Groups (Morning / Afternoon / Evening) */}
      {timeline.timelinePeriods.map(group => {
        return (
          <section key={group.key} className="space-y-2.5">
            <div className="flex items-center justify-between px-1">
              <h4 className="text-xs font-semibold uppercase tracking-[0.06em] text-[var(--text-2)]">
                {group.label}
              </h4>
              <span className="text-xs text-[var(--text-3)] tabular-nums">
                {group.entries.length} {group.entries.length === 1 ? 'block' : 'blocks'}
              </span>
            </div>

            <div className="space-y-2.5">
              {group.entries.map((entry, idx) => {
                const { block, derived } = entry;
                const cat = catMap.get(block.category);
                const nextEntry = group.entries[idx + 1] || null;
                const displayTitle = resolveEffectiveBlockTitle(block);
                const effectiveDuration = resolveEffectiveBlockDuration(block);
                const dotColor = STATE_DOT_COLOR[derived.displayStateKey] || 'var(--text-2)';
                const hasVariants = Boolean(
                  block.minimumTitle ||
                    block.minimumDurationMinutes ||
                    block.stretchTitle ||
                    block.stretchDurationMinutes
                );
                const bufferLabel =
                  (block.bufferMinutes || 0) > 0 || block.isBuffer || block.isProtectedRecovery
                    ? `${block.bufferMinutes || 0}m · ${formatBufferMeaningLabel(block)}`
                    : null;

                const showNowMarkerBefore =
                  timeline.isToday &&
                  projection.currentMinuteInDay < derived.startMinute &&
                  (idx === 0 ||
                    projection.currentMinuteInDay >= group.entries[idx - 1].derived.startMinute);

                return (
                  <React.Fragment key={block.id}>
                    {showNowMarkerBefore && (
                      <div className="flex items-center gap-2 px-1 py-1">
                        <span className="w-2 h-2 rounded-full bg-[var(--ember)] shrink-0" />
                        <span className="text-[11px] font-semibold text-[var(--ember-text)] tabular-nums whitespace-nowrap">
                          Now · {nowHHMM}
                        </span>
                        <div className="h-px flex-1 bg-[var(--ember)]/40" />
                      </div>
                    )}

                    {entry.gapBeforeMinutes >= 15 && entry.gapStartTime && (
                      <div className="flex items-center justify-between gap-2 rounded-lg border border-dashed border-[var(--line)] bg-[var(--surface-sunken)]/60 px-3 py-2">
                        <span className="text-xs text-[var(--text-2)] tabular-nums">
                          Open window · {entry.gapStartTime} ({entry.gapBeforeMinutes}m free)
                        </span>
                        <button
                          type="button"
                          onClick={() =>
                            onQuickAddAtTime(
                              entry.gapStartTime!,
                              Math.min(45, entry.gapBeforeMinutes)
                            )
                          }
                          className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          + Fill {Math.min(45, entry.gapBeforeMinutes)}m
                        </button>
                      </div>
                    )}

                    <article className="rounded-xl border border-[var(--line)] bg-[var(--surface)] p-4 space-y-3">
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div className="min-w-0 flex-1 space-y-1">
                          <div className="flex flex-wrap items-center gap-2 text-xs">
                            <span
                              className="w-2 h-2 rounded-full shrink-0"
                              style={{ backgroundColor: dotColor }}
                            />
                            <span className="font-semibold text-[var(--text-2)]">
                              {derived.stateLabel}
                            </span>
                            <span className="text-[var(--text-3)]">·</span>
                            <span className="font-mono text-[var(--text-2)] tabular-nums">
                              {derived.timeRangeLabel}
                            </span>
                            <span className="text-[var(--text-3)]">·</span>
                            <span className="text-[var(--text-2)] tabular-nums">
                              {effectiveDuration}m
                            </span>
                          </div>

                          <h5 className="text-sm font-semibold text-[var(--text)] leading-snug break-words">
                            {displayTitle}
                          </h5>

                          <div className="flex flex-wrap items-center gap-2 text-xs text-[var(--text-2)]">
                            {cat && <span>{cat.name}</span>}
                            {bufferLabel && (
                              <>
                                <span className="text-[var(--text-3)]">·</span>
                                <span className="inline-flex items-center gap-1 text-[var(--ember-text)] font-medium">
                                  <Shield className="w-3.5 h-3.5 shrink-0" />
                                  {bufferLabel}
                                </span>
                              </>
                            )}
                            {block.adaptedFromBlockId && (
                              <>
                                <span className="text-[var(--text-3)]">·</span>
                                <span className="text-[var(--ok)] font-medium">
                                  Adapted step
                                </span>
                              </>
                            )}
                          </div>
                        </div>

                        <button
                          type="button"
                          onClick={() => onEditBlock(block)}
                          aria-label={`Edit ${displayTitle}`}
                          className="min-h-[44px] min-w-[44px] px-3 py-2 rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] inline-flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          <Edit3 className="w-3.5 h-3.5 shrink-0" />
                          Edit
                        </button>
                      </div>

                      {hasVariants && (
                        <div className="flex flex-wrap items-center gap-1.5 pt-1 border-t border-[var(--line)]/60">
                          <span className="text-[11px] font-medium text-[var(--text-3)] mr-1">
                            Scope:
                          </span>
                          {(['minimum', 'standard', 'stretch'] as const).map(variant => {
                            const active = (block.activeScopeVariant || 'standard') === variant;
                            return (
                              <button
                                key={variant}
                                type="button"
                                onClick={() => onSwitchScopeVariant(block, variant)}
                                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium capitalize whitespace-nowrap shrink-0 cursor-pointer ${
                                  active
                                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] hover:text-[var(--text)]'
                                }`}
                              >
                                {variant}
                              </button>
                            );
                          })}
                        </div>
                      )}

                      <div className="flex flex-wrap items-center gap-2 pt-1 border-t border-[var(--line)]/60">
                        {derived.canonicalState === 'active' ? (
                          <button
                            type="button"
                            onClick={() => onPauseBlock(block.id)}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                          >
                            <Pause className="w-3.5 h-3.5 shrink-0" />
                            Pause
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() =>
                              derived.isPaused ? onResumeBlock(block.id) : onStartTimer(block)
                            }
                            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                          >
                            <Play className="w-3.5 h-3.5 shrink-0" />
                            {derived.isPaused ? 'Resume' : 'Start Timer'}
                          </button>
                        )}

                        <button
                          type="button"
                          onClick={() => onToggleComplete(block)}
                          className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          Done
                        </button>

                        {derived.canonicalState === 'missed' && (
                          <button
                            type="button"
                            onClick={() => onCreateRecoveryStep(block)}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs font-semibold text-[var(--ember-text)] inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                          >
                            <RotateCcw className="w-3.5 h-3.5 shrink-0" />
                            Minimum step
                          </button>
                        )}

                        <button
                          type="button"
                          onClick={() => onResizeDelta(block, -15)}
                          aria-label={`Shorten ${displayTitle} by 15 minutes`}
                          className="min-h-[44px] px-2.5 py-2 rounded-lg border border-[var(--line)] text-xs font-mono text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          <Minus className="w-3 h-3" />
                          15m
                        </button>
                        <button
                          type="button"
                          onClick={() => onResizeDelta(block, 15)}
                          aria-label={`Extend ${displayTitle} by 15 minutes`}
                          className="min-h-[44px] px-2.5 py-2 rounded-lg border border-[var(--line)] text-xs font-mono text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          <Plus className="w-3 h-3" />
                          15m
                        </button>

                        <button
                          type="button"
                          onClick={() => onDuplicateBlock(block)}
                          className="min-h-[44px] px-3 py-2 rounded-lg border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          <Copy className="w-3.5 h-3.5 shrink-0" />
                          Dup
                        </button>

                        {nextEntry && (
                          <button
                            type="button"
                            onClick={() => onCombineNext(block, nextEntry.block)}
                            className="min-h-[44px] px-3 py-2 rounded-lg border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                          >
                            <Layers className="w-3.5 h-3.5 shrink-0" />
                            Combine next
                          </button>
                        )}

                        <button
                          type="button"
                          onClick={() => onRetireOrPause(block, 'retire')}
                          className="min-h-[44px] px-3 py-2 rounded-lg border border-[var(--line)] text-xs font-medium text-[var(--text-3)] hover:text-[var(--text)] whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          Retire
                        </button>
                      </div>
                    </article>
                  </React.Fragment>
                );
              })}
            </div>
          </section>
        );
      })}

      {/* Flexible / Unscheduled Pool */}
      {timeline.unscheduledBlocks.length > 0 && (
        <section className="space-y-2.5">
          <div className="flex items-center justify-between px-1">
            <h4 className="text-xs font-semibold uppercase tracking-[0.06em] text-[var(--text-2)]">
              Flexible Window & Unscheduled Pool
            </h4>
            <span className="text-xs text-[var(--text-3)] tabular-nums">
              {timeline.unscheduledBlocks.length}
            </span>
          </div>
          <div className="space-y-2">
            {timeline.unscheduledBlocks.map(({ block, derived }) => (
              <div
                key={block.id}
                className="rounded-xl border border-[var(--line)] bg-[var(--surface)] p-3.5 flex flex-wrap items-center justify-between gap-3"
              >
                <div className="min-w-0 flex-1 space-y-0.5">
                  <p className="text-sm font-semibold text-[var(--text)] truncate">
                    {resolveEffectiveBlockTitle(block)}
                  </p>
                  <p className="text-xs text-[var(--text-2)] tabular-nums">
                    {derived.stateLabel} · {derived.timeRangeLabel} ·{' '}
                    {resolveEffectiveBlockDuration(block)}m
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={() => onScheduleFlexibleBlock(block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Place in open slot
                  </button>
                  <button
                    type="button"
                    onClick={() => onStartTimer(block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)] whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Start now
                  </button>
                  <button
                    type="button"
                    onClick={() => onEditBlock(block)}
                    className="min-h-[44px] px-3 py-2 rounded-lg border border-[var(--line)] text-xs font-medium text-[var(--text-2)] whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Edit
                  </button>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};

function polarToCartesian(cx: number, cy: number, r: number, angleDeg: number) {
  const rad = (angleDeg * Math.PI) / 180;
  return {
    x: cx + r * Math.cos(rad),
    y: cy + r * Math.sin(rad),
  };
}

function describeSvgArc(cx: number, cy: number, r: number, startDeg: number, sweepDeg: number) {
  const safeSweep = Math.min(359.5, Math.max(2, sweepDeg));
  const start = polarToCartesian(cx, cy, r, startDeg);
  const end = polarToCartesian(cx, cy, r, startDeg + safeSweep);
  const largeArcFlag = safeSweep > 180 ? 1 : 0;
  return `M ${start.x.toFixed(2)} ${start.y.toFixed(2)} A ${r} ${r} 0 ${largeArcFlag} 1 ${end.x.toFixed(2)} ${end.y.toFixed(2)}`;
}

export const RadialDialFocusArcSection: React.FC<{
  projection: WaveDialDayProjection;
  tasks: TimeBlockTask[];
  activeTimer: ActiveTimeBlockTimerSession | null;
  onSelectBlock: (task: TimeBlockTask) => void;
  onStartTimer: (task: TimeBlockTask) => void;
  onOpenTimerModal: () => void;
}> = ({
  projection,
  tasks,
  activeTimer,
  onSelectBlock,
  onStartTimer,
  onOpenTimerModal,
}) => {
  const [selectedSliceBlockId, setSelectedSliceBlockId] = useState<string | null>(
    projection.dialSlices[0]?.blockId || null
  );
  const [tickNowMs, setTickNowMs] = useState<number>(() => Date.now());

  useEffect(() => {
    if (!activeTimer || activeTimer.phase === 'ended' || activeTimer.phase === 'paused') {
      return;
    }
    const id = window.setInterval(() => setTickNowMs(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, [activeTimer?.sessionId, activeTimer?.phase]);

  const timerSnapshot = useMemo(
    () => (activeTimer ? computeSnapshot(activeTimer, tickNowMs) : null),
    [activeTimer, tickNowMs]
  );

  const taskById = useMemo(() => new Map(tasks.map(t => [t.id, t])), [tasks]);

  const activeSlice: DialArcSlice | null =
    projection.dialSlices.find(s => s.blockId === selectedSliceBlockId) ||
    projection.dialSlices[0] ||
    null;

  const nowAngleDeg = -90 + (projection.currentMinuteInDay / 1440) * 360;
  const nowOuter = polarToCartesian(140, 140, 99, nowAngleDeg);
  const nowInner = polarToCartesian(140, 140, 60, nowAngleDeg);

  return (
    <div className="rounded-xl border border-[var(--line)] bg-[var(--surface)] p-4 sm:p-5 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-[var(--text-3)]">
            24-Hour Radial Focus Arc
          </p>
          <h3 className="text-sm font-semibold text-[var(--text)] mt-0.5">
            {projection.selectedDate} · {projection.dialSlices.length}{' '}
            {projection.dialSlices.length === 1 ? 'scheduled arc' : 'scheduled arcs'}
          </h3>
        </div>
        {timerSnapshot && activeTimer && (
          <button
            type="button"
            onClick={onOpenTimerModal}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs font-semibold text-[var(--ember-text)] tabular-nums whitespace-nowrap shrink-0 cursor-pointer"
          >
            {timerSnapshot.phaseLabel} · {timerSnapshot.formattedRemaining}
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-[300px_1fr] gap-5 items-center">
        {/* 24h Radial SVG Dial */}
        <div className="relative mx-auto w-[280px] h-[280px] flex items-center justify-center">
          <svg
            viewBox="0 0 280 280"
            className="w-full h-full"
            role="img"
            aria-label={`24-hour dial for ${projection.selectedDate}`}
          >
            <circle
              cx="140"
              cy="140"
              r="86"
              fill="none"
              stroke="var(--line)"
              strokeWidth="16"
            />
            <circle
              cx="140"
              cy="140"
              r="64"
              fill="none"
              stroke="var(--line)"
              strokeWidth="1"
              strokeDasharray="3 4"
            />

            {projection.dialSlices.map((slice, idx) => {
              const isSelected = activeSlice?.blockId === slice.blockId;
              const strokeColor =
                slice.displayStateKey === 'active'
                  ? 'var(--ember)'
                  : slice.isProtectedRecovery
                    ? 'var(--ok)'
                    : slice.displayStateKey === 'missed'
                      ? 'var(--danger)'
                      : slice.categoryColorHex || 'var(--primary)';

              return (
                <path
                  key={`${slice.blockId}_${idx}`}
                  d={describeSvgArc(
                    140,
                    140,
                    86,
                    slice.startAngleDeg,
                    slice.sweepAngleDeg
                  )}
                  fill="none"
                  stroke={strokeColor}
                  strokeWidth={isSelected ? 20 : 15}
                  strokeLinecap="butt"
                  strokeDasharray={slice.isFlexible ? '6 4' : undefined}
                  strokeOpacity={slice.isFlexible ? 0.65 : slice.isMidnightContinuation ? 0.8 : 0.95}
                  className="cursor-pointer transition-all"
                  onClick={() => setSelectedSliceBlockId(slice.blockId)}
                >
                  <title>{slice.accessibleDescription}</title>
                </path>
              );
            })}

            {projection.timeline.isToday && (
              <g>
                <line
                  x1={nowInner.x}
                  y1={nowInner.y}
                  x2={nowOuter.x}
                  y2={nowOuter.y}
                  stroke="var(--ember)"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                />
                <circle cx={nowOuter.x} cy={nowOuter.y} r="4" fill="var(--ember)" />
              </g>
            )}

            <text
              x="140"
              y="22"
              textAnchor="middle"
              fill="var(--text-3)"
              fontSize="10"
              fontFamily="monospace"
            >
              00:00
            </text>
            <text
              x="274"
              y="144"
              textAnchor="end"
              fill="var(--text-3)"
              fontSize="10"
              fontFamily="monospace"
            >
              06:00
            </text>
            <text
              x="140"
              y="266"
              textAnchor="middle"
              fill="var(--text-3)"
              fontSize="10"
              fontFamily="monospace"
            >
              12:00
            </text>
            <text
              x="6"
              y="144"
              textAnchor="start"
              fill="var(--text-3)"
              fontSize="10"
              fontFamily="monospace"
            >
              18:00
            </text>
          </svg>

          {/* Center dial readout */}
          <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center px-12">
            {timerSnapshot && activeTimer ? (
              <>
                <span className="text-[10px] font-semibold uppercase tracking-[0.06em] text-[var(--ember-text)]">
                  {timerSnapshot.phaseLabel}
                </span>
                <span className="text-xl font-bold text-[var(--text)] tabular-nums mt-0.5">
                  {timerSnapshot.formattedRemaining}
                </span>
                <span className="text-[11px] text-[var(--text-2)] truncate max-w-[114px] mt-0.5">
                  {activeTimer.title}
                </span>
              </>
            ) : activeSlice ? (
              <>
                <span className="text-[10px] font-semibold uppercase tracking-[0.06em] text-[var(--text-3)]">
                  {activeSlice.stateLabel}
                </span>
                <span className="text-xs font-semibold text-[var(--text)] line-clamp-2 max-w-[114px] mt-0.5">
                  {activeSlice.title}
                </span>
                <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums mt-0.5">
                  {activeSlice.timeRangeLabel}
                </span>
              </>
            ) : (
              <>
                <span className="text-xs font-semibold text-[var(--text-2)]">Open 24h dial</span>
                <span className="text-[11px] text-[var(--text-3)] mt-0.5">
                  Add a block in Wave or Quick Add
                </span>
              </>
            )}
          </div>
        </div>

        {/* Accessible Synchronized Schedule List */}
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs text-[var(--text-3)] px-1">
            <span>Tap an arc or list item to inspect</span>
            {projection.activeCountdownLabel && (
              <span className="font-mono tabular-nums text-[var(--text-2)]">
                {projection.activeCountdownLabel}
              </span>
            )}
          </div>

          {projection.dialSlices.length === 0 ? (
            <div className="rounded-lg border border-dashed border-[var(--line)] p-4 text-xs text-[var(--text-2)]">
              No scheduled arcs yet for {projection.selectedDate}. Flexible blocks appear in the Wave view pool.
            </div>
          ) : (
            <div className="space-y-2 max-h-[300px] overflow-y-auto pr-1">
              {projection.dialSlices.map((slice, idx) => {
                const isSelected = activeSlice?.blockId === slice.blockId;
                const linkedTask = taskById.get(slice.blockId);
                return (
                  <div
                    key={`${slice.blockId}_row_${idx}`}
                    className={`rounded-xl border p-3 flex flex-wrap items-center justify-between gap-2 transition-colors ${
                      isSelected
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)]/35'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)]/50'
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedSliceBlockId(slice.blockId);
                        if (linkedTask) onSelectBlock(linkedTask);
                      }}
                      className="min-w-0 flex-1 text-left cursor-pointer min-h-[44px] flex flex-col justify-center"
                    >
                      <div className="flex items-center gap-2">
                        <span
                          className="w-2.5 h-2.5 rounded-full shrink-0"
                          style={{
                            backgroundColor:
                              STATE_DOT_COLOR[slice.displayStateKey] || 'var(--primary)',
                          }}
                        />
                        <span className="text-sm font-semibold text-[var(--text)] truncate">
                          {slice.title}
                        </span>
                      </div>
                      <span className="text-xs font-mono text-[var(--text-2)] tabular-nums mt-0.5">
                        {slice.timeRangeLabel} · {slice.stateLabel}
                        {slice.isMidnightContinuation ? ' · Midnight spillover' : ''}
                      </span>
                    </button>
                    {linkedTask && (
                      <div className="flex items-center gap-1.5 shrink-0">
                        <button
                          type="button"
                          onClick={() => onStartTimer(linkedTask)}
                          className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          Start
                        </button>
                        <button
                          type="button"
                          onClick={() => onSelectBlock(linkedTask)}
                          className="min-h-[44px] px-3 py-1.5 rounded-lg border border-[var(--line)] bg-[var(--surface)] text-xs font-medium text-[var(--text)] whitespace-nowrap shrink-0 cursor-pointer"
                        >
                          <SlidersHorizontal className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
