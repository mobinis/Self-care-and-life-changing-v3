import React, { useMemo, useState } from 'react';
import {
  CalendarPlus,
  Check,
  ChevronLeft,
  ChevronRight,
  Copy,
  Moon,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  buildMonthCalendarMatrix,
  buildYearHeatmap,
  categoryMeta,
  computeCategoryBreakdown,
  computeDayRhythm,
  energyDisplayLabel,
  formatHoursMins,
  formatMonthYearHeading,
  formatShortDateHeading,
  shiftMonth,
  suggestBestGapForTask,
  type YearHeatmapSummary,
} from '../../engines/almanacCalendar';
import { addDays, getWeekDates, parseTimeToMinutes } from '../../engines/scienceAndSky';
import { ALMANAC_CATEGORIES, YearHeatmapPanel } from './AlmanacPrimitives';
import type {
  CircadianConfig,
  TimeBlockEnergy,
  TimeBlockTask,
  UnplannedTimeLog,
} from '../../types';

// ======================== WEEK TAB ========================

const WEEK_HOURS = Array.from({ length: 16 }, (_, i) => i + 6); // 06:00..21:00
const WEEK_HOUR_HEIGHT = 48; // px

export const AlmanacWeekTab: React.FC<{
  selectedDate: string;
  today: string;
  blocks: TimeBlockTask[];
  circadianConfig: CircadianConfig;
  categoryFilter: string;
  onChangeCategoryFilter: (cat: string) => void;
  onSelectDayAndOpenToday: (iso: string) => void;
  onCreateAtCell: (date: string, startTime: string) => void;
  onMoveBlock: (blockId: string, newDate: string, newStartTime: string) => void;
  onEditBlock: (block: TimeBlockTask) => void;
  onCopyYesterday: (targetDate: string) => void;
}> = ({
  selectedDate,
  today,
  blocks,
  circadianConfig,
  categoryFilter,
  onChangeCategoryFilter,
  onSelectDayAndOpenToday,
  onCreateAtCell,
  onMoveBlock,
  onEditBlock,
  onCopyYesterday,
}) => {
  const [draggingId, setDraggingId] = useState<string | null>(null);
  const weekDates = useMemo(() => getWeekDates(selectedDate), [selectedDate]);

  const visibleBlocks = useMemo(
    () =>
      blocks.filter(
        (b) =>
          b.inTimeline &&
          b.status !== 'skipped' &&
          (categoryFilter === 'all' || b.category === categoryFilter)
      ),
    [blocks, categoryFilter]
  );

  return (
    <section className="cairn-card space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--line)] pb-3">
        <div>
          <h2 className="font-display text-base font-semibold text-[var(--text)]">Week calendar</h2>
          <p className="text-xs text-[var(--text-2)]">
            Drag any block to another day or hour, click any open slot to schedule, or tap a day header to focus.
          </p>
        </div>
        <button
          type="button"
          onClick={() => onCopyYesterday(selectedDate)}
          className="inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
        >
          <Copy className="h-3.5 w-3.5" /> Copy previous day
        </button>
      </div>

      {/* Interactive Category Filter Row */}
      <div className="flex flex-wrap items-center gap-1.5">
        {[{ id: 'all', label: 'All' }, ...ALMANAC_CATEGORIES].map((cat) => {
          const active = categoryFilter === cat.id;
          return (
            <button
              key={cat.id}
              type="button"
              onClick={() => onChangeCategoryFilter(cat.id)}
              className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-medium whitespace-nowrap transition-colors ${
                active
                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {cat.label}
            </button>
          );
        })}
      </div>

      {/* Horizontally scrollable 7-day grid on narrow viewports */}
      <div className="overflow-x-auto pb-2">
        <div className="min-w-[760px]">
          {/* Day Headers + Workload Balance Ribbons */}
          <div className="grid grid-cols-[52px_repeat(7,minmax(0,1fr))] border-b border-[var(--line)] pb-2">
            <div />
            {weekDates.map((iso) => {
              const [y, m, d] = iso.split('-').map(Number);
              const dt = new Date(y, m - 1, d);
              const dayName = dt.toLocaleDateString('en-US', { weekday: 'short' });
              const isToday = iso === today;
              const isSelected = iso === selectedDate;
              const rhythm = computeDayRhythm(blocks, iso, circadianConfig);
              const loadPct = Math.min(100, Math.round((rhythm.plannedMinutes / Math.max(240, rhythm.capacityMinutes * 0.65)) * 100));

              return (
                <button
                  key={iso}
                  type="button"
                  onClick={() => onSelectDayAndOpenToday(iso)}
                  className="flex flex-col items-center gap-1 rounded-[var(--radius-ctrl)] px-1 py-1.5 text-center transition-colors hover:bg-[var(--surface-sunken)]"
                >
                  <span className="text-[11px] font-medium text-[var(--text-2)]">{dayName}</span>
                  <span
                    className={`font-mono-num flex h-7 w-7 items-center justify-center rounded-full text-xs font-semibold ${
                      isToday
                        ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                        : isSelected
                        ? 'border border-[var(--primary)] text-[var(--text)]'
                        : 'text-[var(--text)]'
                    }`}
                  >
                    {d}
                  </span>
                  <div className="h-1.5 w-12 overflow-hidden rounded-full bg-[var(--surface-sunken)]" title={`${formatHoursMins(rhythm.plannedMinutes)} planned`}>
                    <div
                      className="h-full transition-[width] duration-200"
                      style={{
                        width: `${loadPct}%`,
                        backgroundColor: rhythm.workloadLevel === 'heavy' ? 'var(--warn)' : 'var(--ember)',
                      }}
                    />
                  </div>
                  <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                    {formatHoursMins(rhythm.plannedMinutes)}
                  </span>
                </button>
              );
            })}
          </div>

          {/* 7-Day Time Matrix */}
          <div className="relative grid grid-cols-[52px_repeat(7,minmax(0,1fr))]">
            {/* Hour Gutter */}
            <div className="relative">
              {WEEK_HOURS.map((h) => (
                <div
                  key={h}
                  style={{ height: `${WEEK_HOUR_HEIGHT}px` }}
                  className="font-mono-num pr-2 pt-0.5 text-right text-[10px] text-[var(--text-3)]"
                >
                  {String(h).padStart(2, '0')}:00
                </div>
              ))}
            </div>

            {/* Day Columns */}
            {weekDates.map((iso) => {
              const colBlocks = visibleBlocks.filter((b) => b.date === iso);
              return (
                <div
                  key={iso}
                  className={`relative border-l border-[var(--line)] ${iso === today ? 'bg-[var(--ember-soft)]/25' : ''}`}
                  style={{ height: `${WEEK_HOURS.length * WEEK_HOUR_HEIGHT}px` }}
                >
                  {WEEK_HOURS.map((h) => {
                    const hhmm = `${String(h).padStart(2, '0')}:00`;
                    return (
                      <button
                        key={h}
                        type="button"
                        aria-label={`Schedule on ${iso} at ${hhmm}`}
                        onClick={() => onCreateAtCell(iso, hhmm)}
                        onDragOver={(e) => e.preventDefault()}
                        onDrop={(e) => {
                          e.preventDefault();
                          const id = e.dataTransfer.getData('text/plain') || draggingId;
                          if (id) onMoveBlock(id, iso, hhmm);
                          setDraggingId(null);
                        }}
                        style={{ height: `${WEEK_HOUR_HEIGHT}px` }}
                        className="block w-full border-b border-[var(--line)]/60 transition-colors hover:bg-[var(--ember-soft)]/40"
                      />
                    );
                  })}

                  {colBlocks.map((blk) => {
                    const startMin = parseTimeToMinutes(blk.scheduledTime || '09:00');
                    const top = ((startMin - 360) / 60) * WEEK_HOUR_HEIGHT;
                    if (top < -20 || top > WEEK_HOURS.length * WEEK_HOUR_HEIGHT) return null;
                    const height = Math.max(24, (Math.max(20, blk.estimatedDurationMinutes) / 60) * WEEK_HOUR_HEIGHT - 2);
                    const cat = categoryMeta(blk.category);
                    return (
                      <button
                        key={blk.id}
                        type="button"
                        draggable
                        onDragStart={(e) => {
                          setDraggingId(blk.id);
                          e.dataTransfer.setData('text/plain', blk.id);
                        }}
                        onDragEnd={() => setDraggingId(null)}
                        onClick={() => onEditBlock(blk)}
                        style={{ top: `${Math.max(0, top)}px`, height: `${height}px` }}
                        title={`${blk.scheduledTime} · ${blk.title} (${blk.estimatedDurationMinutes}m)`}
                        className={`absolute right-0.5 left-0.5 overflow-hidden rounded-[6px] border px-1.5 py-0.5 text-left transition-opacity ${
                          blk.completed
                            ? 'border-[var(--line)] bg-[var(--surface-sunken)] opacity-75'
                            : 'border-[var(--line-strong)] bg-[var(--surface)] shadow-xs hover:border-[var(--ember)]'
                        }`}
                      >
                        <div className="flex items-center gap-1">
                          <span className="h-1.5 w-1.5 shrink-0 rounded-[2px]" style={{ backgroundColor: cat.colorVar }} />
                          <span className={`truncate text-[10px] font-semibold ${blk.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                            {blk.title}
                          </span>
                        </div>
                        {height >= 36 && (
                          <span className="font-mono-num block truncate text-[9px] text-[var(--text-3)]">
                            {blk.scheduledTime} · {blk.estimatedDurationMinutes}m
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
};

// ======================== MONTH + YEAR HEATMAP TAB ========================

export const AlmanacMonthTab: React.FC<{
  selectedDate: string;
  today: string;
  blocks: TimeBlockTask[];
  unplannedLogs: UnplannedTimeLog[];
  onSelectDate: (iso: string) => void;
  onJumpToToday: (iso: string) => void;
  onJumpToWeek: (iso: string) => void;
  onQuickCreateOnDate: (date: string) => void;
  onToggleComplete: (blockId: string) => void;
}> = ({
  selectedDate,
  today,
  blocks,
  unplannedLogs,
  onSelectDate,
  onJumpToToday,
  onJumpToWeek,
  onQuickCreateOnDate,
  onToggleComplete,
}) => {
  const [subView, setSubView] = useState<'month' | 'year'>('month');
  const [monthAnchor, setMonthAnchor] = useState(selectedDate);

  const cells = useMemo(
    () => buildMonthCalendarMatrix(blocks, monthAnchor, today, unplannedLogs),
    [blocks, monthAnchor, today, unplannedLogs]
  );

  const heatmap: YearHeatmapSummary = useMemo(
    () => buildYearHeatmap(blocks, today, unplannedLogs),
    [blocks, today, unplannedLogs]
  );

  const selectedDayBlocks = useMemo(
    () =>
      blocks
        .filter((b) => b.date === selectedDate && b.inTimeline && b.status !== 'skipped')
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [blocks, selectedDate]
  );

  const cellHeatBg = (level: number, hasRest: boolean, focused: number) => {
    if (level === 0) return 'transparent';
    if (level === 1 && hasRest && focused === 0) return 'color-mix(in srgb, var(--ok) 14%, transparent)';
    if (level === 1) return 'color-mix(in srgb, var(--ember) 10%, transparent)';
    if (level === 2) return 'color-mix(in srgb, var(--ember) 18%, transparent)';
    if (level === 3) return 'color-mix(in srgb, var(--ember) 28%, transparent)';
    return 'color-mix(in srgb, var(--ember) 38%, transparent)';
  };

  return (
    <div className="space-y-4">
      <section className="cairn-card space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--line)] pb-3">
          <div className="flex items-center gap-2">
            {subView === 'month' ? (
              <>
                <button
                  type="button"
                  aria-label="Previous month"
                  onClick={() => setMonthAnchor((m) => shiftMonth(m, -1))}
                  className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <h2 className="font-display min-w-[140px] text-center text-base font-semibold text-[var(--text)]">
                  {formatMonthYearHeading(monthAnchor)}
                </h2>
                <button
                  type="button"
                  aria-label="Next month"
                  onClick={() => setMonthAnchor((m) => shiftMonth(m, 1))}
                  className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </>
            ) : (
              <div>
                <h2 className="font-display text-base font-semibold text-[var(--text)]">Year focus heatmap</h2>
                <p className="text-xs text-[var(--text-2)]">Every focused session and protected rest day builds quiet continuity.</p>
              </div>
            )}
          </div>

          <div className="flex items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
            <button
              type="button"
              onClick={() => setSubView('month')}
              className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold transition-colors ${
                subView === 'month' ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
              }`}
            >
              Month grid
            </button>
            <button
              type="button"
              onClick={() => setSubView('year')}
              className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold transition-colors ${
                subView === 'year' ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
              }`}
            >
              Year heatmap
            </button>
          </div>
        </div>

        {subView === 'month' ? (
          <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
            {/* 42-Cell Month Grid */}
            <div className="lg:col-span-8">
              <div className="mb-1 grid grid-cols-7 text-center text-[11px] font-medium text-[var(--text-3)]">
                {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((d) => (
                  <span key={d} className="py-1">{d}</span>
                ))}
              </div>
              <div className="grid grid-cols-7 gap-1">
                {cells.map((cell) => {
                  const isSel = cell.date === selectedDate;
                  return (
                    <button
                      key={cell.date}
                      type="button"
                      onClick={() => onSelectDate(cell.date)}
                      style={{ backgroundColor: cellHeatBg(cell.heatLevel, cell.hasRestProtection, cell.focusedMinutes) }}
                      className={`flex min-h-[58px] flex-col items-start justify-between rounded-[var(--radius-ctrl)] border p-1.5 text-left transition-colors sm:min-h-[78px] ${
                        isSel
                          ? 'border-[var(--ember)] ring-1 ring-[var(--ember)]'
                          : cell.isToday
                          ? 'border-[var(--primary)]'
                          : 'border-[var(--line)] hover:border-[var(--line-strong)]'
                      } ${cell.inMonth ? '' : 'opacity-45'}`}
                    >
                      <div className="flex w-full items-center justify-between gap-1">
                        <span
                          className={`font-mono-num text-[11px] font-semibold ${
                            cell.isToday
                              ? 'rounded-full bg-[var(--ember)] px-1.5 py-0.5 text-[var(--on-ember)]'
                              : 'text-[var(--text)]'
                          }`}
                        >
                          {cell.dayNumber}
                        </span>
                        {cell.blockCount > 0 && (
                          <span className="font-mono-num text-[10px] text-[var(--text-2)]">
                            {cell.completedCount}/{cell.blockCount}
                          </span>
                        )}
                      </div>
                      <div className="hidden w-full space-y-0.5 sm:block">
                        {cell.previewBlocks.slice(0, 2).map((b) => (
                          <p key={b.id} className="truncate text-[10px] text-[var(--text-2)]">
                            {b.scheduledTime} {b.title}
                          </p>
                        ))}
                        {cell.blockCount > 2 && (
                          <p className="text-[9px] text-[var(--text-3)]">+{cell.blockCount - 2} more</p>
                        )}
                      </div>
                      {cell.focusedMinutes > 0 && (
                        <span className="font-mono-num text-[9px] font-medium text-[var(--ember-text)] sm:hidden">
                          {formatHoursMins(cell.focusedMinutes)}
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Selected Day Agenda Drawer */}
            <aside className="cairn-sunken flex flex-col justify-between gap-4 p-4 lg:col-span-4">
              <div className="space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="text-xs text-[var(--text-2)]">
                      {(() => {
                        const meta = formatShortDateHeading(selectedDate, today);
                        return meta.relative ? `${meta.relative} · ${meta.title}` : `${meta.weekday.slice(0, 3)}, ${meta.title}`;
                      })()}
                    </p>
                    <h3 className="font-display text-base font-semibold text-[var(--text)]">Day agenda</h3>
                  </div>
                  <button
                    type="button"
                    onClick={() => onQuickCreateOnDate(selectedDate)}
                    className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Plus className="h-3.5 w-3.5" /> Add
                  </button>
                </div>

                {selectedDayBlocks.length === 0 ? (
                  <p className="py-6 text-center text-xs text-[var(--text-2)]">
                    Nothing scheduled yet. Keep it spacious or add a block above.
                  </p>
                ) : (
                  <ul className="space-y-2">
                    {selectedDayBlocks.map((b) => (
                      <li key={b.id} className="flex items-center gap-2 border-b border-[var(--line)] pb-2 last:border-b-0">
                        <button
                          type="button"
                          onClick={() => onToggleComplete(b.id)}
                          aria-label={b.completed ? `Reopen ${b.title}` : `Complete ${b.title}`}
                          className={`flex h-5 w-5 shrink-0 items-center justify-center rounded border ${
                            b.completed ? 'border-[var(--ok)] bg-[var(--ok)] text-white' : 'border-[var(--line-strong)] bg-[var(--surface)]'
                          }`}
                        >
                          {b.completed && <Check className="h-3 w-3" />}
                        </button>
                        <div className="min-w-0 flex-1">
                          <p className={`truncate text-xs font-semibold ${b.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                            {b.title}
                          </p>
                          <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                            {b.scheduledTime} · {b.estimatedDurationMinutes}m
                          </p>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="grid grid-cols-2 gap-2 border-t border-[var(--line)] pt-3">
                <button
                  type="button"
                  onClick={() => onJumpToToday(selectedDate)}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Open Today
                </button>
                <button
                  type="button"
                  onClick={() => onJumpToWeek(selectedDate)}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  Open Week
                </button>
              </div>
            </aside>
          </div>
        ) : (
          <YearHeatmapPanel
            heatmap={heatmap}
            selectedDate={selectedDate}
            onSelectDate={onSelectDate}
            onOpenDay={onJumpToToday}
          />
        )}
      </section>
    </div>
  );
};

// ======================== INBOX TAB ========================

export const AlmanacInboxTab: React.FC<{
  inboxBlocks: TimeBlockTask[];
  allBlocks: TimeBlockTask[];
  today: string;
  nowMinutes: number;
  circadianConfig: CircadianConfig;
  onQuickAddInbox: (title: string, duration: number, energy: TimeBlockEnergy, category: string) => void;
  onScheduleIntoSlot: (blockId: string, date: string, startTime: string) => void;
  onDeleteBlock: (blockId: string) => void;
  onEditBlock: (block: TimeBlockTask) => void;
}> = ({
  inboxBlocks,
  allBlocks,
  today,
  nowMinutes,
  circadianConfig,
  onQuickAddInbox,
  onScheduleIntoSlot,
  onDeleteBlock,
  onEditBlock,
}) => {
  const [title, setTitle] = useState('');
  const [duration, setDuration] = useState(30);
  const [energy, setEnergy] = useState<TimeBlockEnergy>('deep');
  const [category, setCategory] = useState('deep-work');
  const [energyFilter, setEnergyFilter] = useState<'all' | TimeBlockEnergy>('all');

  const filtered = useMemo(
    () => inboxBlocks.filter((b) => energyFilter === 'all' || b.energy === energyFilter),
    [inboxBlocks, energyFilter]
  );

  const handleCapture = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    onQuickAddInbox(title.trim(), duration, energy, category);
    setTitle('');
  };

  return (
    <div className="space-y-4">
      <section className="cairn-card space-y-3">
        <div>
          <h2 className="font-display text-base font-semibold text-[var(--text)]">Inbox capture</h2>
          <p className="text-xs text-[var(--text-2)]">
            Unload ideas now without worrying about hours. Each item gets a smart energy-matched gap suggestion.
          </p>
        </div>

        <form onSubmit={handleCapture} className="space-y-2.5">
          <div className="flex flex-col gap-2 sm:flex-row">
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Capture a task, study block, or recovery idea…"
              className="min-h-[44px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3.5 text-sm text-[var(--text)]"
            />
            <button
              type="submit"
              className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-5 text-xs font-semibold text-[var(--on-ember)] whitespace-nowrap"
            >
              <Plus className="h-4 w-4" /> Capture
            </button>
          </div>

          <div className="flex flex-wrap items-center gap-2 text-xs">
            <div className="flex items-center gap-1">
              {[15, 30, 45, 60, 90].map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setDuration(m)}
                  className={`font-mono-num min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 font-medium ${
                    duration === m
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  }`}
                >
                  {m}m
                </button>
              ))}
            </div>
            <div className="flex items-center gap-1">
              {(['deep', 'steady', 'calm'] as TimeBlockEnergy[]).map((en) => (
                <button
                  key={en}
                  type="button"
                  onClick={() => setEnergy(en)}
                  className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 font-medium capitalize ${
                    energy === en
                      ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  }`}
                >
                  {en}
                </button>
              ))}
            </div>
            <select
              aria-label="Category for new inbox item"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
            >
              {ALMANAC_CATEGORIES.map((c) => (
                <option key={c.id} value={c.id}>{c.label}</option>
              ))}
            </select>
          </div>
        </form>
      </section>

      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[var(--line)] pb-3">
          <h3 className="font-display text-sm font-semibold text-[var(--text)]">
            Waiting to schedule ({filtered.length})
          </h3>
          <div className="flex items-center gap-1">
            {(['all', 'deep', 'steady', 'calm'] as const).map((f) => (
              <button
                key={f}
                type="button"
                onClick={() => setEnergyFilter(f)}
                className={`min-h-[34px] rounded-[var(--radius-ctrl)] px-2.5 text-xs font-medium capitalize ${
                  energyFilter === f
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {f}
              </button>
            ))}
          </div>
        </div>

        {filtered.length === 0 ? (
          <p className="py-8 text-center text-sm text-[var(--text-2)]">
            Your inbox is clear. Capture anything above whenever it comes to mind.
          </p>
        ) : (
          <ul className="divide-y divide-[var(--line)]">
            {filtered.map((item) => {
              const suggestion = suggestBestGapForTask(item, allBlocks, today, circadianConfig, nowMinutes);
              const cat = categoryMeta(item.category);
              return (
                <li key={item.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                  <button
                    type="button"
                    onClick={() => onEditBlock(item)}
                    className="min-w-0 flex-1 text-left"
                  >
                    <div className="flex items-center gap-2">
                      <span className="h-2 w-2 shrink-0 rounded-[2px]" style={{ backgroundColor: cat.colorVar }} />
                      <span className="truncate text-sm font-semibold text-[var(--text)]">{item.title}</span>
                    </div>
                    <p className="font-mono-num mt-0.5 text-xs text-[var(--text-2)]">
                      {item.estimatedDurationMinutes}m · {cat.label} · {energyDisplayLabel(item.energy)}
                      {suggestion.exactEnergyMatch ? ` · Fits ${suggestion.bandLabel}` : ''}
                    </p>
                  </button>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => onScheduleIntoSlot(item.id, suggestion.date, suggestion.startTime)}
                      className="inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--ember)]/50 bg-[var(--ember-soft)] px-3 text-xs font-semibold text-[var(--ember-text)] hover:bg-[var(--ember)] hover:text-[var(--on-ember)]"
                    >
                      <CalendarPlus className="h-3.5 w-3.5" />
                      <span className="font-mono-num">
                        {suggestion.isTomorrow ? 'Tmrw ' : ''}{suggestion.startTime}
                      </span>
                    </button>
                    <button
                      type="button"
                      aria-label={`Remove ${item.title}`}
                      onClick={() => onDeleteBlock(item.id)}
                      className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </section>
    </div>
  );
};

// ======================== REVIEW TAB ========================

export const AlmanacReviewTab: React.FC<{
  selectedDate: string;
  today: string;
  blocks: TimeBlockTask[];
  unplannedLogs: UnplannedTimeLog[];
  circadianConfig: CircadianConfig;
  initialDayNote: string;
  onLogUnplanned: (title: string, mins: number, outcome: 'productive' | 'recovery' | 'interruption') => void;
  onPerformShutdown: (dateStr: string, rollover: boolean, note: string) => void;
  onSelectDateAndJump: (iso: string) => void;
}> = ({
  selectedDate,
  today,
  blocks,
  unplannedLogs,
  circadianConfig,
  initialDayNote,
  onLogUnplanned,
  onPerformShutdown,
  onSelectDateAndJump,
}) => {
  const [pastTitle, setPastTitle] = useState('');
  const [pastMins, setPastMins] = useState(25);
  const [pastOutcome, setPastOutcome] = useState<'productive' | 'recovery' | 'interruption'>('productive');
  const [note, setNote] = useState(initialDayNote);
  const [rollover, setRollover] = useState(true);

  const rhythm = useMemo(
    () => computeDayRhythm(blocks, selectedDate, circadianConfig),
    [blocks, selectedDate, circadianConfig]
  );
  const categories = useMemo(
    () => computeCategoryBreakdown(blocks, selectedDate),
    [blocks, selectedDate]
  );
  const heatmap = useMemo(
    () => buildYearHeatmap(blocks, today, unplannedLogs),
    [blocks, today, unplannedLogs]
  );
  const dayLogs = useMemo(
    () => unplannedLogs.filter((l) => l.date === selectedDate),
    [unplannedLogs, selectedDate]
  );
  const unfinishedCount = blocks.filter((b) => b.date === selectedDate && b.inTimeline && !b.completed && b.status !== 'skipped').length;

  const handleAddLog = (e: React.FormEvent) => {
    e.preventDefault();
    if (!pastTitle.trim()) return;
    onLogUnplanned(pastTitle.trim(), pastMins, pastOutcome);
    setPastTitle('');
  };

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        {/* Planned vs Actual + Category Balance */}
        <section className="cairn-card space-y-4">
          <div>
            <h2 className="font-display text-base font-semibold text-[var(--text)]">Planned vs. actual</h2>
            <p className="text-xs text-[var(--text-2)]">
              An honest snapshot for {formatShortDateHeading(selectedDate, today).title} — no guilt scores, just clear patterns.
            </p>
          </div>

          <div className="space-y-3">
            <div className="space-y-1">
              <div className="flex justify-between text-xs">
                <span className="text-[var(--text-2)]">Planned</span>
                <span className="font-mono-num font-semibold text-[var(--text)]">{formatHoursMins(rhythm.plannedMinutes)}</span>
              </div>
              <div className="h-2.5 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                <div
                  className="h-full bg-[var(--line-strong)]"
                  style={{ width: `${Math.min(100, Math.round((rhythm.plannedMinutes / Math.max(240, rhythm.capacityMinutes * 0.65)) * 100))}%` }}
                />
              </div>
            </div>
            <div className="space-y-1">
              <div className="flex justify-between text-xs">
                <span className="text-[var(--text-2)]">Completed focus</span>
                <span className="font-mono-num font-semibold text-[var(--ember-text)]">{formatHoursMins(rhythm.focusedMinutes)}</span>
              </div>
              <div className="h-2.5 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                <div
                  className="h-full bg-[var(--ember)]"
                  style={{ width: `${rhythm.plannedMinutes > 0 ? Math.min(100, Math.round((rhythm.focusedMinutes / rhythm.plannedMinutes) * 100)) : 0}%` }}
                />
              </div>
            </div>
          </div>

          <div className="space-y-2 border-t border-[var(--line)] pt-3">
            <h3 className="text-xs font-semibold text-[var(--text)]">Category balance</h3>
            {categories.length === 0 ? (
              <p className="text-xs text-[var(--text-2)]">Schedule blocks on this day to see category balance.</p>
            ) : (
              categories.map((c) => {
                const meta = categoryMeta(c.category);
                return (
                  <div key={c.category} className="flex items-center justify-between gap-3 text-xs">
                    <span className="flex items-center gap-2 text-[var(--text)]">
                      <span className="h-2 w-2 rounded-[2px]" style={{ backgroundColor: meta.colorVar }} />
                      {meta.label}
                    </span>
                    <span className="font-mono-num text-[var(--text-2)]">
                      {formatHoursMins(c.focusedMinutes)} / {formatHoursMins(c.plannedMinutes)} · {c.sharePct}%
                    </span>
                  </div>
                );
              })
            )}
          </div>
        </section>

        {/* Daily Shutdown Ritual */}
        <section className="cairn-card space-y-4">
          <div className="flex items-center gap-2">
            <Moon className="h-4 w-4 text-[var(--ember-text)]" />
            <h2 className="font-display text-base font-semibold text-[var(--text)]">Evening shutdown</h2>
          </div>

          <label className="block space-y-1.5">
            <span className="text-xs text-[var(--text-2)]">What went well, or what shifted today?</span>
            <textarea
              rows={3}
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Write a quick honest closing line…"
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] p-3 text-sm text-[var(--text)]"
            />
          </label>

          <button
            type="button"
            onClick={() => setRollover((r) => !r)}
            aria-pressed={rollover}
            className={`flex min-h-[44px] w-full items-center justify-between rounded-[var(--radius-ctrl)] border px-3 text-xs ${
              rollover
                ? 'border-[var(--ember)]/50 bg-[var(--ember-soft)] text-[var(--ember-text)]'
                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
            }`}
          >
            <span>Roll {unfinishedCount} unfinished block(s) to {formatShortDateHeading(addDays(selectedDate, 1), today).title}</span>
            {rollover && <Check className="h-4 w-4" />}
          </button>

          <button
            type="button"
            onClick={() => onPerformShutdown(selectedDate, rollover, note)}
            className="inline-flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
          >
            <Sparkles className="h-4 w-4" /> Close day cleanly
          </button>
        </section>
      </div>

      {/* Off-schedule / Unplanned Time Logger */}
      <section className="cairn-card space-y-3">
        <h2 className="font-display text-sm font-semibold text-[var(--text)]">Log off-schedule time</h2>
        <form onSubmit={handleAddLog} className="flex flex-col gap-2 sm:flex-row">
          <input
            type="text"
            value={pastTitle}
            onChange={(e) => setPastTitle(e.target.value)}
            placeholder="Spontaneous walk, helping a friend, sudden meeting…"
            className="min-h-[42px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
          />
          <input
            type="number"
            min={5}
            max={480}
            value={pastMins}
            onChange={(e) => setPastMins(Math.max(5, Number(e.target.value) || 25))}
            aria-label="Duration in minutes"
            className="font-mono-num min-h-[42px] w-24 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
          />
          <select
            aria-label="Time outcome"
            value={pastOutcome}
            onChange={(e) => setPastOutcome(e.target.value as 'productive' | 'recovery' | 'interruption')}
            className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
          >
            <option value="productive">Productive</option>
            <option value="recovery">Recovery</option>
            <option value="interruption">Interruption</option>
          </select>
          <button
            type="submit"
            className="min-h-[42px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
          >
            Log time
          </button>
        </form>
        {dayLogs.length > 0 && (
          <ul className="divide-y divide-[var(--line)]">
            {dayLogs.map((l) => (
              <li key={l.id} className="flex items-center justify-between py-2 text-xs">
                <span className="text-[var(--text)]">{l.title}</span>
                <span className="font-mono-num text-[var(--text-2)] capitalize">
                  {l.durationMinutes}m · {l.outcome}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>

      {/* Rolling Focus Continuity Heatmap */}
      <section className="cairn-card space-y-3">
        <h2 className="font-display text-sm font-semibold text-[var(--text)]">Continuity across the year</h2>
        <YearHeatmapPanel
          heatmap={heatmap}
          selectedDate={selectedDate}
          onSelectDate={onSelectDateAndJump}
          onOpenDay={onSelectDateAndJump}
        />
      </section>
    </div>
  );
};
