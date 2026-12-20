import React, { useMemo, useState } from 'react';
import { useDialogEscape } from '../useDialogA11y';
import {
  Check,
  Shield,
  SlidersHorizontal,
  Trash2,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import {
  formatHoursMins,
  formatShortDateHeading,
  type DayRhythmMetrics,
  type HeatmapDay,
  type YearHeatmapSummary,
} from '../../engines/almanacCalendar';
import { bandCssColor } from '../SvgVisuals';
import type {
  CircadianConfig,
  SkyHorizonBand,
  TimeBlockEnergy,
  TimeBlockTask,
} from '../../types';

export const ALMANAC_CATEGORIES = [
  { id: 'deep-work', label: 'Deep Craft' },
  { id: 'learning', label: 'Learning' },
  { id: 'health', label: 'Vitality' },
  { id: 'systems', label: 'Systems' },
  { id: 'relationships', label: 'Care' },
  { id: 'rest', label: 'Rest' },
];

export const DayRhythmRing: React.FC<{
  rhythm: DayRhythmMetrics;
  celebrating?: boolean;
}> = ({ rhythm, celebrating = false }) => {
  const size = 148;
  const cx = size / 2;
  const cy = size / 2;
  const r = 56;
  const circumference = 2 * Math.PI * r;

  const cap = Math.max(120, rhythm.capacityMinutes);
  const plannedFrac = Math.min(1, rhythm.plannedMinutes / cap);
  const focusedFrac = Math.min(1, rhythm.focusedMinutes / Math.max(60, rhythm.plannedMinutes || cap));
  const plannedDash = plannedFrac * circumference;
  const focusedDash = (rhythm.plannedMinutes > 0 ? Math.min(plannedFrac, rhythm.focusedMinutes / cap) : focusedFrac) * circumference;

  return (
    <div className={`flex items-center gap-4 ${celebrating ? 'almanac-stamp-pop' : ''}`}>
      <div className="relative h-[148px] w-[148px] shrink-0">
        <svg viewBox={`0 0 ${size} ${size}`} className="h-full w-full -rotate-90" aria-hidden="true">
          <circle
            cx={cx}
            cy={cy}
            r={r}
            fill="none"
            stroke="var(--surface-sunken)"
            strokeWidth="12"
          />
          {/* Planned arc */}
          <circle
            cx={cx}
            cy={cy}
            r={r}
            fill="none"
            stroke="var(--line-strong)"
            strokeWidth="12"
            strokeLinecap="round"
            strokeDasharray={`${plannedDash} ${circumference}`}
            className="transition-[stroke-dasharray] duration-300"
          />
          {/* Focused arc */}
          <circle
            cx={cx}
            cy={cy}
            r={r}
            fill="none"
            stroke={rhythm.focusedMinutes > 0 ? 'var(--ember)' : 'var(--ok)'}
            strokeWidth="12"
            strokeLinecap="round"
            strokeDasharray={`${focusedDash} ${circumference}`}
            className="transition-[stroke-dasharray] duration-300"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
          <span className="font-mono-num text-xl font-semibold tracking-tight text-[var(--text)]">
            {formatHoursMins(rhythm.focusedMinutes)}
          </span>
          <span className="text-[11px] text-[var(--text-2)]">
            {rhythm.completedCount}/{rhythm.totalCount || 0} done
          </span>
        </div>
      </div>

      <dl className="grid min-w-0 flex-1 grid-cols-1 gap-2 text-xs">
        <div className="flex items-baseline justify-between gap-2 border-b border-[var(--line)] pb-1.5">
          <dt className="text-[var(--text-2)]">Planned</dt>
          <dd className="font-mono-num font-semibold text-[var(--text)]">{formatHoursMins(rhythm.plannedMinutes)}</dd>
        </div>
        <div className="flex items-baseline justify-between gap-2 border-b border-[var(--line)] pb-1.5">
          <dt className="text-[var(--text-2)]">Open room</dt>
          <dd className="font-mono-num font-semibold text-[var(--text)]">{formatHoursMins(rhythm.openMinutes)}</dd>
        </div>
        <div className="flex items-baseline justify-between gap-2 border-b border-[var(--line)] pb-1.5">
          <dt className="text-[var(--text-2)]">Energy fit</dt>
          <dd className="font-mono-num font-semibold text-[var(--ember-text)]">{rhythm.skyFitPct}%</dd>
        </div>
        <div className="flex items-baseline justify-between gap-2">
          <dt className="text-[var(--text-2)]">Rest held</dt>
          <dd className="font-mono-num font-semibold text-[var(--ok)]">{formatHoursMins(rhythm.recoveryMinutes)}</dd>
        </div>
      </dl>
    </div>
  );
};

export const HorizonStrip: React.FC<{
  bands: SkyHorizonBand[];
  nowMinutes: number;
  liveBand: SkyHorizonBand;
  isToday: boolean;
}> = ({ bands, nowMinutes, liveBand, isToday }) => {
  const start = bands[0]?.startMinute ?? 390;
  const end = bands[bands.length - 1]?.endMinute ?? 1380;
  const span = Math.max(60, end - start);
  const unwrappedNow = nowMinutes < start && end > 1440 ? nowMinutes + 1440 : nowMinutes;
  const nowPct = Math.max(0, Math.min(100, ((unwrappedNow - start) / span) * 100));

  return (
    <div className="space-y-1.5">
      <div
        className="relative flex h-3 w-full overflow-hidden rounded-full border border-[var(--line)]"
        role="img"
        aria-label={`Day rhythm horizon: currently in ${liveBand.shortLabel}`}
      >
        {bands.map((b) => {
          const widthPct = Math.max(2, ((b.endMinute - b.startMinute) / span) * 100);
          return (
            <div
              key={b.id}
              title={`${b.shortLabel} (${b.startTime}–${b.endTime}) · ${b.scienceCue}`}
              style={{ width: `${widthPct}%`, backgroundColor: bandCssColor(b.id) }}
              className="h-full border-r border-[var(--surface)]/50 last:border-r-0"
            />
          );
        })}
        {isToday && (
          <div
            style={{ left: `${nowPct}%` }}
            className="pointer-events-none absolute -top-0.5 -bottom-0.5 w-[2px] -translate-x-1/2 bg-[var(--ember)]"
          />
        )}
      </div>
      <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
        <span className="min-w-0 truncate">
          <span className="font-semibold text-[var(--text)]">{liveBand.shortLabel}</span>
          <span aria-hidden="true"> · </span>
          <span className="font-mono-num">{liveBand.startTime}–{liveBand.endTime}</span>
          <span aria-hidden="true" className="hidden sm:inline"> · </span>
          <span className="hidden sm:inline">{liveBand.scienceCue}</span>
        </span>
        <span className="font-mono-num shrink-0 text-[10px] sm:text-[11px] text-[var(--text-3)]">
          {bands[0]?.startTime ?? '06:30'} → {bands[bands.length - 1]?.endTime ?? '23:00'}
        </span>
      </div>
    </div>
  );
};

export const YearHeatmapPanel: React.FC<{
  heatmap: YearHeatmapSummary;
  selectedDate: string;
  onSelectDate: (iso: string) => void;
  onOpenDay?: (iso: string) => void;
}> = ({ heatmap, selectedDate, onSelectDate, onOpenDay }) => {
  const [hovered, setHovered] = useState<HeatmapDay | null>(null);
  const activeDay = useMemo(() => {
    if (hovered) return hovered;
    for (const w of heatmap.weeks) {
      for (const d of w) {
        if (d.date === selectedDate) return d;
      }
    }
    return null;
  }, [hovered, heatmap, selectedDate]);

  const cellColor = (day: HeatmapDay): string => {
    if (day.isFuture) return 'transparent';
    if (day.heatLevel === 4) return 'var(--ember)';
    if (day.heatLevel === 3) return 'color-mix(in srgb, var(--ember) 72%, var(--surface-sunken))';
    if (day.heatLevel === 2) return 'color-mix(in srgb, var(--ember) 44%, var(--surface-sunken))';
    if (day.heatLevel === 1) return day.hasRestProtection && day.focusedMinutes === 0
      ? 'color-mix(in srgb, var(--ok) 45%, var(--surface-sunken))'
      : 'color-mix(in srgb, var(--ember) 24%, var(--surface-sunken))';
    return 'var(--surface-sunken)';
  };

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <div className="cairn-sunken px-3 py-2.5">
          <p className="text-[11px] text-[var(--text-2)]">Continuity streak</p>
          <p className="font-mono-num text-lg font-semibold text-[var(--text)]">
            {heatmap.currentContinuityStreak}d
          </p>
          <p className="text-[11px] text-[var(--text-3)]">Rest days protected</p>
        </div>
        <div className="cairn-sunken px-3 py-2.5">
          <p className="text-[11px] text-[var(--text-2)]">Best continuity</p>
          <p className="font-mono-num text-lg font-semibold text-[var(--text)]">
            {heatmap.bestContinuityStreak}d
          </p>
          <p className="text-[11px] text-[var(--text-3)]">Rolling 12 months</p>
        </div>
        <div className="cairn-sunken px-3 py-2.5">
          <p className="text-[11px] text-[var(--text-2)]">Focused total</p>
          <p className="font-mono-num text-lg font-semibold text-[var(--text)]">
            {formatHoursMins(heatmap.totalFocusedMinutes)}
          </p>
          <p className="text-[11px] text-[var(--text-3)]">{heatmap.activeDays} active days</p>
        </div>
        <div className="cairn-sunken px-3 py-2.5">
          <p className="text-[11px] text-[var(--text-2)]">Rest days held</p>
          <p className="font-mono-num text-lg font-semibold text-[var(--ok)]">
            {heatmap.protectedRestDays}
          </p>
          <p className="text-[11px] text-[var(--text-3)]">Pure recovery days</p>
        </div>
      </div>

      <div className="overflow-x-auto pb-2">
        <div className="min-w-[680px] space-y-1.5">
          <div className="relative ml-7 h-4 text-[10px] text-[var(--text-3)]">
            {heatmap.monthLabels.map((ml) => (
              <span
                key={`${ml.weekIndex}-${ml.label}`}
                style={{ left: `${(ml.weekIndex / 52) * 100}%` }}
                className="absolute top-0"
              >
                {ml.label}
              </span>
            ))}
          </div>

          <div className="flex gap-1.5">
            <div className="grid w-5 shrink-0 grid-rows-7 gap-1 text-[10px] text-[var(--text-3)]">
              <span>M</span>
              <span />
              <span>W</span>
              <span />
              <span>F</span>
              <span />
              <span>S</span>
            </div>

            <div className="grid flex-1 gap-1" style={{ gridTemplateColumns: 'repeat(52, minmax(0, 1fr))' }}>
              {heatmap.weeks.map((week, wi) => (
                <div key={wi} className="grid grid-rows-7 gap-1">
                  {week.map((day) => {
                    const isSel = day.date === selectedDate;
                    return (
                      <button
                        key={day.date}
                        type="button"
                        disabled={day.isFuture}
                        onMouseEnter={() => setHovered(day)}
                        onMouseLeave={() => setHovered(null)}
                        onFocus={() => setHovered(day)}
                        onClick={() => onSelectDate(day.date)}
                        aria-label={`${day.date}: ${day.focusedMinutes} minutes focused${day.hasRestProtection ? ', protected rest day' : ''}`}
                        style={{ backgroundColor: cellColor(day) }}
                        className={`aspect-square w-full rounded-[3px] border transition-transform ${
                          day.isFuture
                            ? 'cursor-default border-[var(--line)]/40 opacity-40'
                            : isSel || day.isToday
                            ? 'border-[var(--primary)] scale-110'
                            : 'border-[var(--line)]/60 hover:scale-110'
                        }`}
                      />
                    );
                  })}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--line)] pt-3 text-xs">
        <div className="min-w-0 text-[var(--text-2)]">
          {activeDay ? (
            <span className="flex flex-wrap items-center gap-1.5">
              <span className="font-semibold text-[var(--text)]">{formatShortDateHeading(activeDay.date).title}</span>
              <span aria-hidden="true">·</span>
              <span className="font-mono-num">{formatHoursMins(activeDay.focusedMinutes)} focused</span>
              <span aria-hidden="true">·</span>
              <span>{activeDay.completedCount} completed</span>
              {activeDay.hasRestProtection && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="font-medium text-[var(--ok)]">Rest protected</span>
                </>
              )}
              {onOpenDay && !activeDay.isFuture && (
                <button
                  type="button"
                  onClick={() => onOpenDay(activeDay.date)}
                  className="ml-2 font-semibold text-[var(--ember-text)] underline-offset-2 hover:underline"
                >
                  Open day
                </button>
              )}
            </span>
          ) : (
            <span>Hover or tap any day to inspect focused time and rest protection.</span>
          )}
        </div>
        <div className="flex items-center gap-1.5 text-[10px] text-[var(--text-3)]">
          <span>Rest</span>
          <span className="h-2.5 w-2.5 rounded-[2px] border border-[var(--line)]" style={{ backgroundColor: 'color-mix(in srgb, var(--ok) 45%, var(--surface-sunken))' }} />
          <span className="ml-2">Less</span>
          {[0, 1, 2, 3, 4].map((lv) => (
            <span
              key={lv}
              className="h-2.5 w-2.5 rounded-[2px] border border-[var(--line)]/60"
              style={{
                backgroundColor:
                  lv === 0
                    ? 'var(--surface-sunken)'
                    : lv === 1
                    ? 'color-mix(in srgb, var(--ember) 24%, var(--surface-sunken))'
                    : lv === 2
                    ? 'color-mix(in srgb, var(--ember) 44%, var(--surface-sunken))'
                    : lv === 3
                    ? 'color-mix(in srgb, var(--ember) 72%, var(--surface-sunken))'
                    : 'var(--ember)',
              }}
            />
          ))}
          <span>More</span>
        </div>
      </div>
    </div>
  );
};

export interface BlockDraft {
  id?: string;
  title: string;
  date: string;
  scheduledTime: string;
  durationMinutes: number;
  category: string;
  energy: TimeBlockEnergy;
  inTimeline: boolean;
  isProtectedRecovery: boolean;
  woopObstacle: string;
  woopPlan: string;
  notes: string;
}

export const AlmanacBlockModal: React.FC<{
  initial: BlockDraft;
  onSave: (draft: BlockDraft) => void;
  onDelete?: (id: string) => void;
  onClose: () => void;
}> = ({ initial, onSave, onDelete, onClose }) => {
  const [draft, setDraft] = useState<BlockDraft>(initial);
  const [error, setError] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.title.trim()) {
      setError('Give this block a clear title first.');
      return;
    }
    setError('');
    onSave({ ...draft, title: draft.title.trim() });
  };

  useDialogEscape(true, onClose);

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/45 p-0 sm:items-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="almanac-block-modal-title"
      onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}
    >
      <form
        onSubmit={handleSubmit}
        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-t-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface)] p-5 shadow-2xl sm:rounded-[var(--radius-card)]"
      >
        <div className="flex items-center justify-between gap-3 border-b border-[var(--line)] pb-3">
          <h2 id="almanac-block-modal-title" className="font-display text-base font-semibold text-[var(--text)]">
            {draft.id ? 'Edit block' : draft.inTimeline ? 'Schedule block' : 'Add to inbox'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close block editor"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] text-[var(--text-2)] hover:bg-[var(--surface-sunken)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 space-y-4">
          <label className="block space-y-1">
            <span className="text-xs font-medium text-[var(--text-2)]">Title</span>
            <input
              type="text"
              autoFocus
              value={draft.title}
              onChange={(e) => {
                setDraft((d) => ({ ...d, title: e.target.value }));
                if (error) setError('');
              }}
              placeholder="Deep writing, workout, weekly planning…"
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2.5 text-sm text-[var(--text)]"
            />
            {error && <span className="text-xs font-medium text-[var(--danger)]">{error}</span>}
          </label>

          <div className="flex items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
            <button
              type="button"
              onClick={() => setDraft((d) => ({ ...d, inTimeline: true, scheduledTime: d.scheduledTime || '09:00' }))}
              className={`min-h-[40px] flex-1 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold transition-colors ${
                draft.inTimeline ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
              }`}
            >
              On calendar
            </button>
            <button
              type="button"
              onClick={() => setDraft((d) => ({ ...d, inTimeline: false }))}
              className={`min-h-[40px] flex-1 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold transition-colors ${
                !draft.inTimeline ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
              }`}
            >
              Inbox queue
            </button>
          </div>

          {draft.inTimeline && (
            <div className="grid grid-cols-2 gap-3">
              <label className="block space-y-1">
                <span className="text-xs font-medium text-[var(--text-2)]">Date</span>
                <input
                  type="date"
                  value={draft.date}
                  onChange={(e) => setDraft((d) => ({ ...d, date: e.target.value }))}
                  className="font-mono-num w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2 text-sm text-[var(--text)]"
                />
              </label>
              <label className="block space-y-1">
                <span className="text-xs font-medium text-[var(--text-2)]">Start time</span>
                <input
                  type="time"
                  value={draft.scheduledTime}
                  onChange={(e) => setDraft((d) => ({ ...d, scheduledTime: e.target.value }))}
                  className="font-mono-num w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2 text-sm text-[var(--text)]"
                />
              </label>
            </div>
          )}

          <div className="space-y-1.5">
            <div className="flex items-baseline justify-between">
              <span className="text-xs font-medium text-[var(--text-2)]">Duration</span>
              <span className="font-mono-num text-xs font-semibold text-[var(--text)]">{draft.durationMinutes} min</span>
            </div>
            <div className="grid grid-cols-5 gap-1.5">
              {[15, 30, 45, 60, 90].map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setDraft((d) => ({ ...d, durationMinutes: m }))}
                  className={`font-mono-num min-h-[40px] rounded-[var(--radius-ctrl)] border text-xs font-semibold transition-colors ${
                    draft.durationMinutes === m
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {m}m
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="space-y-1">
              <span className="text-xs font-medium text-[var(--text-2)]">Energy</span>
              <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
                {(['deep', 'steady', 'calm'] as TimeBlockEnergy[]).map((en) => (
                  <button
                    key={en}
                    type="button"
                    onClick={() => setDraft((d) => ({ ...d, energy: en }))}
                    className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold capitalize transition-colors ${
                      draft.energy === en ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
                    }`}
                  >
                    {en}
                  </button>
                ))}
              </div>
            </div>

            <label className="block space-y-1">
              <span className="text-xs font-medium text-[var(--text-2)]">Category</span>
              <select
                value={draft.category}
                onChange={(e) => setDraft((d) => ({ ...d, category: e.target.value }))}
                className="min-h-[46px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-2 text-sm text-[var(--text)]"
              >
                {ALMANAC_CATEGORIES.map((c) => (
                  <option key={c.id} value={c.id}>{c.label}</option>
                ))}
              </select>
            </label>
          </div>

          <button
            type="button"
            onClick={() => setDraft((d) => ({ ...d, isProtectedRecovery: !d.isProtectedRecovery, category: !d.isProtectedRecovery ? 'rest' : d.category }))}
            aria-pressed={draft.isProtectedRecovery}
            className={`flex min-h-[44px] w-full items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-xs transition-colors ${
              draft.isProtectedRecovery
                ? 'border-[var(--ok)] bg-[var(--ok-soft)] text-[var(--ok)]'
                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
            }`}
          >
            <span className="flex items-center gap-2 font-medium">
              <Shield className="h-3.5 w-3.5" />
              Protected rest / recovery block (counts toward continuity)
            </span>
            {draft.isProtectedRecovery && <Check className="h-4 w-4" />}
          </button>

          <details className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]/60 p-3">
            <summary className="cursor-pointer text-xs font-semibold text-[var(--text-2)]">
              Optional If-Then obstacle cue & notes
            </summary>
            <div className="mt-3 space-y-2.5">
              <input
                type="text"
                value={draft.woopObstacle}
                onChange={(e) => setDraft((d) => ({ ...d, woopObstacle: e.target.value }))}
                placeholder="If obstacle happens (e.g. urge to check inbox)…"
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text)]"
              />
              <input
                type="text"
                value={draft.woopPlan}
                onChange={(e) => setDraft((d) => ({ ...d, woopPlan: e.target.value }))}
                placeholder="Then I will (e.g. silence phone for 20m)…"
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text)]"
              />
              <textarea
                rows={2}
                value={draft.notes}
                onChange={(e) => setDraft((d) => ({ ...d, notes: e.target.value }))}
                placeholder="Brief context or outcome note…"
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text)]"
              />
            </div>
          </details>
        </div>

        <div className="mt-5 flex items-center justify-between gap-2 border-t border-[var(--line)] pt-4">
          {draft.id && onDelete ? (
            <button
              type="button"
              onClick={() => onDelete(draft.id!)}
              className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] px-3 text-xs font-semibold text-[var(--danger)] hover:bg-[var(--danger-soft)]"
            >
              <Trash2 className="h-3.5 w-3.5" /> Remove
            </button>
          ) : (
            <span />
          )}
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-4 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-5 text-xs font-semibold text-[var(--on-ember)] hover:opacity-90"
            >
              {draft.id ? 'Save changes' : draft.inTimeline ? 'Add block' : 'Save to inbox'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};

export const AlmanacPreferencesDrawer: React.FC<{
  circadianConfig: CircadianConfig;
  soundEnabled: boolean;
  onUpdateCircadian: (patch: Partial<CircadianConfig>) => void;
  onToggleSound: () => void;
  onClose: () => void;
}> = ({ circadianConfig, soundEnabled, onUpdateCircadian, onToggleSound, onClose }) => {
  useDialogEscape(true, onClose);
  return (
  <div
    className="fixed inset-0 z-50 flex items-end justify-center bg-black/40 sm:items-center sm:p-4"
    role="dialog"
    aria-modal="true"
    aria-labelledby="almanac-prefs-title"
    onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}
  >
    <div className="w-full max-w-md rounded-t-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface)] p-5 shadow-2xl sm:rounded-[var(--radius-card)]">
      <div className="flex items-center justify-between border-b border-[var(--line)] pb-3">
        <h2 id="almanac-prefs-title" className="flex items-center gap-2 font-display text-base font-semibold text-[var(--text)]">
          <SlidersHorizontal className="h-4 w-4 text-[var(--ember-text)]" />
          Planner preferences
        </h2>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close planner preferences"
          className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] text-[var(--text-2)] hover:bg-[var(--surface-sunken)]"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <div className="mt-4 space-y-4">
        <button
          type="button"
          onClick={onToggleSound}
          className="flex min-h-[48px] w-full items-center justify-between rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3.5 py-2 text-xs font-medium text-[var(--text)]"
        >
          <span className="flex items-center gap-2">
            {soundEnabled ? <Volume2 className="h-4 w-4 text-[var(--ember-text)]" /> : <VolumeX className="h-4 w-4 text-[var(--text-2)]" />}
            Gentle chime cues (start, break, complete)
          </span>
          <span className="font-semibold text-[var(--ember-text)]">{soundEnabled ? 'On' : 'Muted'}</span>
        </button>

        <div className="grid grid-cols-2 gap-3">
          <label className="space-y-1">
            <span className="text-xs font-medium text-[var(--text-2)]">Wake time</span>
            <input
              type="time"
              value={circadianConfig.wakeTimeStr}
              onChange={(e) => onUpdateCircadian({ wakeTimeStr: e.target.value })}
              className="font-mono-num min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-sm text-[var(--text)]"
            />
          </label>
          <label className="space-y-1">
            <span className="text-xs font-medium text-[var(--text-2)]">Bed time</span>
            <input
              type="time"
              value={circadianConfig.bedTimeStr}
              onChange={(e) => onUpdateCircadian({ bedTimeStr: e.target.value })}
              className="font-mono-num min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-sm text-[var(--text)]"
            />
          </label>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <label className="space-y-1">
            <span className="text-xs font-medium text-[var(--text-2)]">Caffeine cutoff (hrs before bed)</span>
            <input
              type="number"
              min={4}
              max={14}
              value={circadianConfig.caffeineCutoffHoursBeforeSleep}
              onChange={(e) => onUpdateCircadian({ caffeineCutoffHoursBeforeSleep: Number(e.target.value) || 10 })}
              className="font-mono-num min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-sm text-[var(--text)]"
            />
          </label>
          <label className="space-y-1">
            <span className="text-xs font-medium text-[var(--text-2)]">Screen curfew (hrs before bed)</span>
            <input
              type="number"
              min={1}
              max={6}
              value={circadianConfig.screenCurfewHoursBeforeSleep}
              onChange={(e) => onUpdateCircadian({ screenCurfewHoursBeforeSleep: Number(e.target.value) || 2 })}
              className="font-mono-num min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-sm text-[var(--text)]"
            />
          </label>
        </div>
      </div>

      <div className="mt-5 flex justify-end border-t border-[var(--line)] pt-3">
        <button
          type="button"
          onClick={onClose}
          className="min-h-[44px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-5 text-xs font-semibold text-[var(--on-primary)]"
        >
          Done
        </button>
      </div>
    </div>
  </div>
  );
};

export function emptyBlockDraft(date: string, scheduledTime = '09:00', energy: TimeBlockEnergy = 'deep', inTimeline = true): BlockDraft {
  return {
    title: '',
    date,
    scheduledTime,
    durationMinutes: 45,
    category: energy === 'deep' ? 'deep-work' : energy === 'calm' ? 'rest' : 'systems',
    energy,
    inTimeline,
    isProtectedRecovery: false,
    woopObstacle: '',
    woopPlan: '',
    notes: '',
  };
}

export function blockToDraft(block: TimeBlockTask): BlockDraft {
  return {
    id: block.id,
    title: block.title,
    date: block.date,
    scheduledTime: block.scheduledTime || '09:00',
    durationMinutes: block.estimatedDurationMinutes || 30,
    category: block.category || 'deep-work',
    energy: block.energy || 'steady',
    inTimeline: block.inTimeline,
    isProtectedRecovery: Boolean(block.isProtectedRecovery),
    woopObstacle: block.woopObstacle ?? '',
    woopPlan: block.woopPlan ?? '',
    notes: block.notes ?? '',
  };
}
