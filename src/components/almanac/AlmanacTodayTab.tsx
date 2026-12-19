import React, { useMemo, useState } from 'react';
import {
  CalendarPlus,
  Check,
  Coffee,
  Pause,
  Play,
  Plus,
  Volume2,
  VolumeX,
} from 'lucide-react';
import {
  energyDisplayLabel,
  formatHoursMins,
  type DayRhythmMetrics,
} from '../../engines/almanacCalendar';
import {
  calculateEndTime,
  parseTimeToMinutes,
  type TimelineGap,
} from '../../engines/scienceAndSky';
import { FocusTimerRing } from '../SvgVisuals';
import { DayRhythmRing } from './AlmanacPrimitives';
import { CozyBlockTimeline } from './CozyBlockTimeline';
import type {
  AppState,
  BlockScopeVariant,
  CircadianConfig,
  SkyHorizonBand,
  TimeBlockEnergy,
  TimeBlockTask,
} from '../../types';

export const AlmanacTodayTab: React.FC<{
  selectedDate: string;
  today: string;
  nowMinutes: number;
  bands: SkyHorizonBand[];
  timelineBlocks: TimeBlockTask[];
  inboxBlocks: TimeBlockTask[];
  gaps: TimelineGap[];
  rhythm: DayRhythmMetrics;
  activeTimer: AppState['activeTimer'];
  soundEnabled: boolean;
  isLowEnergy: boolean;
  celebratingBlockId: string | null;
  circadianConfig?: CircadianConfig;
  onToggleSound: () => void;
  onToggleLowEnergy: () => void;
  onStartTimer: (blockId: string) => void;
  onPauseResumeTimer: () => void;
  onExtendTimer: (mins: number) => void;
  onToggleRestMode: () => void;
  onStepDownTimer: () => void;
  onFinishTimer: () => void;
  onToggleComplete: (blockId: string) => void;
  onUpdateBlock: (blockId: string, patch: Partial<TimeBlockTask>) => void;
  onSwitchScope: (blockId: string, scope: BlockScopeVariant) => void;
  onSplitBlock: (blockId: string) => void;
  onDeleteBlock: (blockId: string) => void;
  onEditBlock: (block: TimeBlockTask) => void;
  onQuickCreateAtSlot: (startTime: string, energy: TimeBlockEnergy, durationMins?: number) => void;
  onScheduleInboxIntoGap: (inboxBlockId: string, startTime: string, date: string) => void;
  onOpenInbox: () => void;
}> = ({
  selectedDate,
  today,
  nowMinutes,
  bands,
  timelineBlocks,
  inboxBlocks,
  gaps,
  rhythm,
  activeTimer,
  soundEnabled,
  isLowEnergy,
  celebratingBlockId,
  circadianConfig,
  onToggleSound,
  onToggleLowEnergy,
  onStartTimer,
  onPauseResumeTimer,
  onExtendTimer,
  onToggleRestMode,
  onStepDownTimer,
  onFinishTimer,
  onToggleComplete,
  onUpdateBlock,
  onSwitchScope,
  onSplitBlock,
  onDeleteBlock,
  onEditBlock,
  onQuickCreateAtSlot,
  onScheduleInboxIntoGap,
  onOpenInbox,
}) => {
  const [quickFillGap, setQuickFillGap] = useState<TimelineGap | null>(null);
  const isToday = selectedDate === today;

  const focalBlock = useMemo(() => {
    if (activeTimer) {
      const found = timelineBlocks.find((b) => b.id === activeTimer.blockId);
      if (found) return found;
    }
    const open = timelineBlocks.filter((b) => !b.completed && b.status !== 'skipped');
    if (isToday) {
      const live = open.find((b) => {
        const s = parseTimeToMinutes(b.scheduledTime);
        return nowMinutes >= s && nowMinutes < s + b.estimatedDurationMinutes;
      });
      if (live) return live;
    }
    return open[0];
  }, [activeTimer, timelineBlocks, isToday, nowMinutes]);

  return (
    <div className="grid grid-cols-1 items-start gap-5 lg:grid-cols-12">
      {/* LEFT RAIL: Day Rhythm Ring + Active Focus Dock + Breathing Gaps */}
      <aside className="space-y-4 lg:sticky lg:top-20 lg:col-span-4">
        <section className="cairn-card space-y-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="font-display text-sm font-semibold text-[var(--text)]">Day rhythm</h2>
            <button
              type="button"
              onClick={onToggleLowEnergy}
              aria-pressed={isLowEnergy}
              className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                isLowEnergy
                  ? 'border-[var(--ok)] bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {isLowEnergy ? 'Calm pace on' : 'Calm pace'}
            </button>
          </div>
          <DayRhythmRing rhythm={rhythm} celebrating={Boolean(celebratingBlockId)} />
          {rhythm.workloadLevel === 'heavy' && (
            <p className="rounded-[var(--radius-ctrl)] border border-[var(--warn)]/40 bg-[var(--warn-soft)] px-3 py-2 text-xs text-[var(--text)]">
              Day looks full ({formatHoursMins(rhythm.plannedMinutes)}). Try stepping one block down to Minimum scope or moving it to tomorrow.
            </p>
          )}
        </section>

        {/* ACTIVE FOCUS DOCK */}
        <section className="cairn-card space-y-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="font-display text-sm font-semibold text-[var(--text)]">
              {activeTimer ? 'Focus session' : focalBlock ? 'Next up' : 'Open day'}
            </h2>
            <button
              type="button"
              onClick={onToggleSound}
              aria-label={soundEnabled ? 'Mute chime cues' : 'Enable chime cues'}
              className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              {soundEnabled ? <Volume2 className="h-4 w-4 text-[var(--ember-text)]" /> : <VolumeX className="h-4 w-4" />}
            </button>
          </div>

          {activeTimer ? (
            <div className="space-y-4">
              <div className="text-center">
                <p className="truncate text-sm font-semibold text-[var(--text)]">{activeTimer.title}</p>
                <p className="text-xs text-[var(--text-2)] capitalize">
                  {activeTimer.phase === 'rest' ? 'Recovery pause' : activeTimer.phase === 'paused' ? 'Paused' : 'Running'}
                </p>
              </div>
              <FocusTimerRing
                remainingSeconds={activeTimer.remainingSeconds}
                plannedMinutes={activeTimer.plannedMinutes}
                phase={activeTimer.phase}
              />
              {activeTimer.woopObstacle && (
                <p className="rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] px-3 py-2 text-xs text-[var(--text-2)]">
                  If <strong className="text-[var(--text)]">{activeTimer.woopObstacle}</strong> →{' '}
                  <strong className="text-[var(--ember-text)]">{activeTimer.woopPlan}</strong>
                </p>
              )}
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={onPauseResumeTimer}
                  className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  {activeTimer.phase === 'paused' ? <Play className="h-3.5 w-3.5" /> : <Pause className="h-3.5 w-3.5" />}
                  {activeTimer.phase === 'paused' ? 'Resume' : 'Pause'}
                </button>
                <button
                  type="button"
                  onClick={onFinishTimer}
                  className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  <Check className="h-3.5 w-3.5" /> Finish
                </button>
              </div>
              <div className="grid grid-cols-3 gap-1.5">
                <button
                  type="button"
                  onClick={() => onExtendTimer(5)}
                  className="font-mono-num min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)]"
                >
                  +5m
                </button>
                <button
                  type="button"
                  onClick={onToggleRestMode}
                  className="inline-flex min-h-[38px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)]"
                >
                  <Coffee className="h-3.5 w-3.5" /> {activeTimer.phase === 'rest' ? 'Work' : 'Break'}
                </button>
                <button
                  type="button"
                  onClick={onStepDownTimer}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)]"
                >
                  Smaller
                </button>
              </div>
            </div>
          ) : focalBlock ? (
            <div className="space-y-3">
              <div>
                <p className="font-display text-base font-semibold text-[var(--text)]">{focalBlock.title}</p>
                <p className="font-mono-num mt-0.5 text-xs text-[var(--text-2)]">
                  {focalBlock.scheduledTime}–{calculateEndTime(focalBlock.scheduledTime, focalBlock.estimatedDurationMinutes)}
                  <span aria-hidden="true"> · </span>
                  {focalBlock.estimatedDurationMinutes}m
                  <span aria-hidden="true"> · </span>
                  {energyDisplayLabel(focalBlock.energy)}
                </p>
              </div>
              {focalBlock.woopObstacle && (
                <p className="rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] px-3 py-2 text-xs text-[var(--text-2)]">
                  If <strong className="text-[var(--text)]">{focalBlock.woopObstacle}</strong> →{' '}
                  <strong className="text-[var(--ember-text)]">{focalBlock.woopPlan}</strong>
                </p>
              )}
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => onStartTimer(focalBlock.id)}
                  className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  <Play className="h-3.5 w-3.5" /> Start focus
                </button>
                <button
                  type="button"
                  onClick={() => onToggleComplete(focalBlock.id)}
                  className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  <Check className="h-3.5 w-3.5" /> Mark done
                </button>
              </div>
            </div>
          ) : (
            <div className="space-y-3 py-2 text-center">
              <p className="text-sm text-[var(--text-2)]">
                Every scheduled block is clear. Enjoy the open space or pull one item from Inbox.
              </p>
              <button
                type="button"
                onClick={onOpenInbox}
                className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-4 text-xs font-semibold text-[var(--text)]"
              >
                Browse inbox ({inboxBlocks.length})
              </button>
            </div>
          )}
        </section>

        {/* Quiet Open Gaps Helper Rail */}
        {gaps.length > 0 && (
          <section className="cairn-card space-y-2.5">
            <div className="flex items-baseline justify-between gap-2">
              <h2 className="font-display text-sm font-semibold text-[var(--text)]">Open breathing gaps</h2>
              <span className="font-mono-num text-[11px] text-[var(--text-3)]">{gaps.length} open</span>
            </div>
            <div className="space-y-1.5">
              {gaps.slice(0, 3).map((g) => (
                <button
                  key={`${g.startTime}-${g.endTime}`}
                  type="button"
                  onClick={() => setQuickFillGap(quickFillGap?.startTime === g.startTime ? null : g)}
                  className="flex min-h-[44px] w-full items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]/60 px-3 py-2 text-left text-xs transition-colors hover:border-[var(--ember)]"
                >
                  <span className="min-w-0 truncate">
                    <span className="font-mono-num font-semibold text-[var(--text)]">{g.startTime}–{g.endTime}</span>
                    <span aria-hidden="true"> · </span>
                    <span className="text-[var(--text-2)]">{g.durationMinutes}m · {g.band.shortLabel}</span>
                  </span>
                  <span className="shrink-0 font-semibold text-[var(--ember-text)]">Fill</span>
                </button>
              ))}
            </div>

            {quickFillGap && (
              <div className="cairn-sunken space-y-2 border-[var(--ember)]/40 p-2.5">
                <div className="flex items-center justify-between gap-2">
                  <p className="text-[11px] font-semibold text-[var(--text)]">
                    Fill <span className="font-mono-num">{quickFillGap.startTime}–{quickFillGap.endTime}</span>
                  </p>
                  <button
                    type="button"
                    onClick={() => setQuickFillGap(null)}
                    className="text-[11px] font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                  >
                    Close
                  </button>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      onQuickCreateAtSlot(
                        quickFillGap.startTime,
                        quickFillGap.band.recommendedEnergy,
                        Math.min(60, Math.max(15, Math.floor(quickFillGap.durationMinutes / 15) * 15))
                      );
                      setQuickFillGap(null);
                    }}
                    className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                  >
                    <Plus className="h-3 w-3" /> New block
                  </button>
                  {inboxBlocks.slice(0, 2).map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        onScheduleInboxIntoGap(item.id, quickFillGap.startTime, selectedDate);
                        setQuickFillGap(null);
                      }}
                      className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-medium text-[var(--text)] hover:border-[var(--ember)]"
                    >
                      <CalendarPlus className="h-3 w-3 text-[var(--ember-text)]" />
                      <span className="max-w-[120px] truncate">{item.title}</span>
                    </button>
                  ))}
                </div>
              </div>
            )}
          </section>
        )}
      </aside>

      {/* RIGHT COLUMN: Cozy Color-Coded Drag-and-Drop Day Canvas */}
      <CozyBlockTimeline
        selectedDate={selectedDate}
        today={today}
        nowMinutes={nowMinutes}
        bands={bands}
        timelineBlocks={timelineBlocks}
        inboxBlocks={inboxBlocks}
        gaps={gaps}
        plannedMinutes={rhythm.plannedMinutes}
        activeTimer={activeTimer}
        celebratingBlockId={celebratingBlockId}
        circadianConfig={circadianConfig}
        onStartTimer={onStartTimer}
        onToggleComplete={onToggleComplete}
        onUpdateBlock={onUpdateBlock}
        onSwitchScope={onSwitchScope}
        onSplitBlock={onSplitBlock}
        onDeleteBlock={onDeleteBlock}
        onEditBlock={onEditBlock}
        onQuickCreateAtSlot={onQuickCreateAtSlot}
        onScheduleInboxIntoGap={onScheduleInboxIntoGap}
        onOpenInbox={onOpenInbox}
      />
    </div>
  );
};
