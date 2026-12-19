import React, { useMemo, useRef, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  ArrowDown,
  ArrowUp,
  BookOpen,
  CalendarPlus,
  Check,
  Compass,
  Flame,
  Heart,
  Minus,
  Moon,
  Pencil,
  Play,
  Plus,
  Scissors,
  Trash2,
} from 'lucide-react';
import {
  canonicalCategoryKey,
  categoryMeta,
  energyDisplayLabel,
  formatHoursMins,
  layoutOverlappingBlocks,
  snapDurationTo15,
  snapMinutesTo15,
  suggestBestGapForTask,
  type AlmanacCategoryKey,
} from '../../engines/almanacCalendar';
import {
  addDays,
  calculateEndTime,
  formatMinutes,
  parseTimeToMinutes,
  type TimelineGap,
} from '../../engines/scienceAndSky';
import { bandCssColor } from '../SvgVisuals';
import type {
  AppState,
  BlockScopeVariant,
  CircadianConfig,
  SkyHorizonBand,
  TimeBlockEnergy,
  TimeBlockTask,
} from '../../types';

interface DragState {
  blockId: string;
  mode: 'move' | 'resize';
  pointerId: number;
  startX: number;
  startY: number;
  activated: boolean;
  originStartMin: number;
  originDuration: number;
  previewStartMin: number;
  previewDuration: number;
}

interface InboxDropPreview {
  taskId: string;
  title: string;
  category: string;
  durationMinutes: number;
  startMin: number;
}

const FILTER_OPTIONS: Array<{ id: 'all' | AlmanacCategoryKey; label: string; colorVar?: string }> = [
  { id: 'all', label: 'All' },
  { id: 'deep-work', label: 'Craft', colorVar: 'var(--cat-work)' },
  { id: 'health', label: 'Vitality', colorVar: 'var(--cat-body)' },
  { id: 'learning', label: 'Learn', colorVar: 'var(--cat-learn)' },
  { id: 'systems', label: 'Systems', colorVar: 'var(--cat-mind)' },
  { id: 'relationships', label: 'Care', colorVar: 'var(--cat-people)' },
  { id: 'rest', label: 'Rest', colorVar: 'var(--cat-rest)' },
];

function CategoryGlyph({ category, className = 'h-3.5 w-3.5' }: { category: string; className?: string }) {
  switch (canonicalCategoryKey(category)) {
    case 'deep-work':
      return <Flame className={className} />;
    case 'health':
      return <Activity className={className} />;
    case 'learning':
      return <BookOpen className={className} />;
    case 'relationships':
      return <Heart className={className} />;
    case 'rest':
      return <Moon className={className} />;
    case 'systems':
    default:
      return <Compass className={className} />;
  }
}

export const CozyBlockTimeline: React.FC<{
  selectedDate: string;
  today: string;
  nowMinutes: number;
  bands: SkyHorizonBand[];
  timelineBlocks: TimeBlockTask[];
  inboxBlocks: TimeBlockTask[];
  gaps: TimelineGap[];
  plannedMinutes: number;
  activeTimer: AppState['activeTimer'];
  celebratingBlockId: string | null;
  circadianConfig?: CircadianConfig;
  onStartTimer: (blockId: string) => void;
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
  plannedMinutes,
  activeTimer,
  celebratingBlockId,
  circadianConfig,
  onStartTimer,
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
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [categoryFilter, setCategoryFilter] = useState<'all' | AlmanacCategoryKey>('all');
  const [density, setDensity] = useState<'cozy' | 'compact'>('cozy');
  const [drag, setDrag] = useState<DragState | null>(null);
  const [draggingInboxId, setDraggingInboxId] = useState<string | null>(null);
  const [inboxDropPreview, setInboxDropPreview] = useState<InboxDropPreview | null>(null);
  const [hoverSlotMin, setHoverSlotMin] = useState<number | null>(null);

  const dragRef = useRef<DragState | null>(null);
  const justDraggedRef = useRef(false);
  const canvasRef = useRef<HTMLDivElement | null>(null);

  const pxPerMin = density === 'cozy' ? 1.4 : 0.96; // 84px/hr cozy, 58px/hr compact
  const isToday = selectedDate === today;
  const horizonStart = Math.floor((bands[0]?.startMinute ?? 360) / 60) * 60;
  const horizonEnd = Math.ceil((bands[bands.length - 1]?.endMinute ?? 1380) / 60) * 60;
  const totalMinutes = Math.max(360, horizonEnd - horizonStart);
  const canvasHeight = totalMinutes * pxPerMin;

  const hours = useMemo(() => {
    const out: number[] = [];
    for (let m = horizonStart; m <= horizonEnd; m += 60) out.push(m);
    return out;
  }, [horizonStart, horizonEnd]);

  const filteredBlocks = useMemo(() => {
    if (categoryFilter === 'all') return timelineBlocks;
    return timelineBlocks.filter((b) => canonicalCategoryKey(b.category) === categoryFilter);
  }, [timelineBlocks, categoryFilter]);

  const laidOutBlocks = useMemo(
    () => layoutOverlappingBlocks(filteredBlocks, selectedDate),
    [filteredBlocks, selectedDate]
  );

  const energyForMinute = (minute: number): TimeBlockEnergy => {
    const band = bands.find((b) => minute >= b.startMinute && minute < b.endMinute);
    return band?.recommendedEnergy ?? 'steady';
  };

  const chapterAtHour = (minute: number): string | null => {
    if (minute === horizonStart && minute < 720) return 'Morning';
    if (minute === 720) return 'Afternoon';
    if (minute === 1080) return 'Evening';
    return null;
  };

  const minuteFromClientY = (clientY: number, duration = 30): number => {
    const rect = canvasRef.current?.getBoundingClientRect();
    if (!rect) return horizonStart;
    const rawMin = horizonStart + (clientY - rect.top) / pxPerMin;
    return snapMinutesTo15(rawMin, horizonStart, Math.max(horizonStart, horizonEnd - duration));
  };

  // --- Full-card pointer drag (with 5px activation threshold so clicks stay crisp) ---
  const beginBlockPointerDrag = (
    e: React.PointerEvent,
    block: TimeBlockTask,
    mode: 'move' | 'resize'
  ) => {
    // Only primary mouse button or touch/pen
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    // Let clicks on nested interactive buttons behave normally during move mode
    if (mode === 'move' && (e.target as HTMLElement).closest('button[data-block-action="true"]')) return;

    e.stopPropagation();
    const target = e.currentTarget as HTMLElement;
    target.setPointerCapture?.(e.pointerId);
    const originStartMin = parseTimeToMinutes(block.scheduledTime || '09:00');
    const originDuration = Math.max(15, block.estimatedDurationMinutes || 30);
    const nextState: DragState = {
      blockId: block.id,
      mode,
      pointerId: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      activated: mode === 'resize',
      originStartMin,
      originDuration,
      previewStartMin: originStartMin,
      previewDuration: originDuration,
    };
    dragRef.current = nextState;
    setDrag(mode === 'resize' ? nextState : null);
  };

  const handleCanvasPointerMove = (e: React.PointerEvent) => {
    const cur = dragRef.current;
    if (!cur) return;
    const dy = e.clientY - cur.startY;
    const dx = e.clientX - cur.startX;
    if (!cur.activated && Math.hypot(dx, dy) < 5) return;

    const deltaMins = dy / pxPerMin;
    if (cur.mode === 'move') {
      const previewStartMin = snapMinutesTo15(
        cur.originStartMin + deltaMins,
        horizonStart,
        Math.max(horizonStart, horizonEnd - cur.originDuration)
      );
      const updated: DragState = { ...cur, activated: true, previewStartMin };
      dragRef.current = updated;
      setDrag(updated);
      setExpandedId(null);
    } else {
      const previewDuration = snapDurationTo15(
        cur.originDuration + deltaMins,
        15,
        Math.min(240, Math.max(15, horizonEnd - cur.originStartMin))
      );
      const updated: DragState = { ...cur, activated: true, previewDuration };
      dragRef.current = updated;
      setDrag(updated);
    }
  };

  const finishBlockPointerDrag = () => {
    const cur = dragRef.current;
    dragRef.current = null;
    setDrag(null);
    if (!cur) return;
    if (cur.activated) {
      justDraggedRef.current = true;
      window.setTimeout(() => {
        justDraggedRef.current = false;
      }, 90);
    }
    if (cur.mode === 'move' && cur.activated && cur.previewStartMin !== cur.originStartMin) {
      const nextStart = formatMinutes(cur.previewStartMin);
      onUpdateBlock(cur.blockId, {
        scheduledTime: nextStart,
        plannedEndTime: calculateEndTime(nextStart, cur.originDuration),
      });
    } else if (cur.mode === 'resize' && cur.previewDuration !== cur.originDuration) {
      onUpdateBlock(cur.blockId, {
        estimatedDurationMinutes: cur.previewDuration,
        actualDurationMinutes: cur.previewDuration,
      });
    }
  };

  // --- Drag from Inbox tray onto timeline canvas ---
  const handleInboxDragStart = (e: React.DragEvent, task: TimeBlockTask) => {
    e.dataTransfer.effectAllowed = 'move';
    e.dataTransfer.setData('text/plain', task.id);
    setDraggingInboxId(task.id);
  };

  const handleCanvasDragOver = (e: React.DragEvent) => {
    const taskId = draggingInboxId || e.dataTransfer.getData('text/plain');
    const task = inboxBlocks.find((b) => b.id === taskId);
    if (!task) return;
    e.preventDefault();
    e.dataTransfer.dropEffect = 'move';
    const startMin = minuteFromClientY(e.clientY, Math.max(15, task.estimatedDurationMinutes || 30));
    setInboxDropPreview({
      taskId: task.id,
      title: task.title,
      category: task.category,
      durationMinutes: Math.max(15, task.estimatedDurationMinutes || 30),
      startMin,
    });
  };

  const handleCanvasDrop = (e: React.DragEvent) => {
    e.preventDefault();
    const taskId = draggingInboxId || e.dataTransfer.getData('text/plain');
    const task = inboxBlocks.find((b) => b.id === taskId);
    if (task) {
      const dur = Math.max(15, task.estimatedDurationMinutes || 30);
      const startMin = minuteFromClientY(e.clientY, dur);
      onScheduleInboxIntoGap(task.id, formatMinutes(startMin), selectedDate);
    }
    setDraggingInboxId(null);
    setInboxDropPreview(null);
  };

  const handleQuickPlaceInbox = (task: TimeBlockTask) => {
    if (circadianConfig) {
      const suggestion = suggestBestGapForTask(task, timelineBlocks, selectedDate, circadianConfig, nowMinutes);
      onScheduleInboxIntoGap(task.id, suggestion.startTime, suggestion.date);
    } else {
      const startMin = snapMinutesTo15(isToday ? nowMinutes : 540, horizonStart, horizonEnd - 30);
      onScheduleInboxIntoGap(task.id, formatMinutes(startMin), selectedDate);
    }
  };

  const nudgeStart = (blk: TimeBlockTask, deltaMins: number) => {
    const base = parseTimeToMinutes(blk.scheduledTime || '09:00');
    const nextStart = formatMinutes(snapMinutesTo15(base + deltaMins, 0, 1410));
    onUpdateBlock(blk.id, {
      scheduledTime: nextStart,
      plannedEndTime: calculateEndTime(nextStart, blk.estimatedDurationMinutes),
    });
  };

  const nudgeDuration = (blk: TimeBlockTask, deltaMins: number) => {
    const nextDur = snapDurationTo15(blk.estimatedDurationMinutes + deltaMins, 15, 240);
    onUpdateBlock(blk.id, {
      estimatedDurationMinutes: nextDur,
      actualDurationMinutes: nextDur,
    });
  };

  const nowTopPx = (nowMinutes - horizonStart) * pxPerMin;
  const showNowLine = isToday && nowMinutes >= horizonStart && nowMinutes <= horizonEnd;

  return (
    <section className="cairn-card space-y-4 lg:col-span-8">
      {/* Studio Toolbar */}
      <div className="space-y-3 border-b border-[var(--line)] pb-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="min-w-0">
            <h2 className="font-display text-base font-semibold text-[var(--text)]">Day canvas</h2>
            <p className="text-xs text-[var(--text-2)]">
              <span className="font-mono-num">{filteredBlocks.length}</span>{' '}
              {filteredBlocks.length === 1 ? 'block' : 'blocks'}
              <span aria-hidden="true"> · </span>
              <span className="font-mono-num">{formatHoursMins(plannedMinutes)}</span> planned
              <span aria-hidden="true"> · </span>
              Drag any block to reschedule
            </p>
          </div>

          <div className="flex items-center gap-2">
            {/* Cozy vs Compact Density Toggle */}
            <div
              role="group"
              aria-label="Canvas spacing"
              className="inline-flex rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-0.5"
            >
              {(['cozy', 'compact'] as const).map((mode) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => setDensity(mode)}
                  aria-pressed={density === mode}
                  className={`min-h-[34px] rounded-[calc(var(--radius-ctrl)-3px)] px-2.5 text-xs font-semibold whitespace-nowrap transition-colors ${
                    density === mode
                      ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm'
                      : 'text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {mode === 'cozy' ? 'Cozy' : 'Compact'}
                </button>
              ))}
            </div>

            <button
              type="button"
              onClick={() => {
                const startMin = snapMinutesTo15(isToday ? Math.max(horizonStart, nowMinutes) : 540, horizonStart, horizonEnd - 45);
                onQuickCreateAtSlot(formatMinutes(startMin), energyForMinute(startMin), 45);
              }}
              className="inline-flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] whitespace-nowrap transition-colors hover:bg-[var(--surface)]"
            >
              <Plus className="h-3.5 w-3.5" /> Add block
            </button>
          </div>
        </div>

        {/* Category Color Legend / Filter */}
        <div
          className="flex items-center gap-1.5 overflow-x-auto pb-0.5"
          role="group"
          aria-label="Filter blocks by category"
        >
          {FILTER_OPTIONS.map((opt) => {
            const active = categoryFilter === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                aria-pressed={active}
                onClick={() => setCategoryFilter(opt.id)}
                className={`inline-flex min-h-[34px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-medium whitespace-nowrap transition-colors ${
                  active
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]/70 text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {opt.colorVar && (
                  <span
                    className="h-2 w-2 rounded-[3px] shrink-0"
                    style={{ backgroundColor: active ? 'currentColor' : opt.colorVar }}
                    aria-hidden="true"
                  />
                )}
                <span>{opt.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Draggable Ready-to-Place Inbox Dock */}
      {inboxBlocks.length > 0 && (
        <div className="space-y-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]/60 p-3">
          <div className="flex items-center justify-between gap-2">
            <p className="text-xs font-semibold text-[var(--text)]">
              Ready to place
              <span aria-hidden="true" className="mx-1.5 text-[var(--text-3)]">·</span>
              <span className="font-normal text-[var(--text-2)]">
                Drag onto any hour or tap Place
              </span>
            </p>
            <button
              type="button"
              onClick={onOpenInbox}
              className="text-xs font-semibold text-[var(--ember-text)] hover:underline whitespace-nowrap"
            >
              All ({inboxBlocks.length})
            </button>
          </div>
          <div className="flex items-stretch gap-2 overflow-x-auto pb-1">
            {inboxBlocks.slice(0, 5).map((item) => {
              const cat = categoryMeta(item.category);
              const isBeingDragged = draggingInboxId === item.id;
              return (
                <div
                  key={item.id}
                  draggable
                  onDragStart={(e) => handleInboxDragStart(e, item)}
                  onDragEnd={() => {
                    setDraggingInboxId(null);
                    setInboxDropPreview(null);
                  }}
                  style={{
                    backgroundColor: cat.softVar,
                    borderColor: cat.borderVar,
                    color: cat.inkVar,
                  }}
                  className={`flex min-w-[240px] max-w-[360px] flex-1 shrink-0 cursor-grab items-center gap-2 rounded-[var(--radius-ctrl)] border px-2.5 py-2 transition-transform active:cursor-grabbing ${
                    isBeingDragged ? 'scale-95 opacity-55' : 'hover:-translate-y-0.5 hover:shadow-sm'
                  }`}
                >
                  <span
                    className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg"
                    style={{
                      backgroundColor: 'color-mix(in srgb, currentColor 12%, transparent)',
                      color: cat.colorVar,
                    }}
                    aria-hidden="true"
                  >
                    <CategoryGlyph category={item.category} className="h-3.5 w-3.5" />
                  </span>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-xs font-semibold">{item.title}</p>
                    <p className="font-mono-num text-[10px] opacity-80">
                      {item.estimatedDurationMinutes}m · {energyDisplayLabel(item.energy)}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleQuickPlaceInbox(item)}
                    aria-label={`Place ${item.title} into best open slot`}
                    className="flex h-8 shrink-0 items-center gap-1 rounded-md border px-2 text-[10px] font-semibold transition-opacity hover:opacity-85"
                    style={{
                      borderColor: cat.borderVar,
                      backgroundColor: 'var(--surface)',
                      color: 'var(--text)',
                    }}
                  >
                    <CalendarPlus className="h-3 w-3" style={{ color: cat.colorVar }} />
                    <span>Place</span>
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Cozy Dotted-Paper Proportional Drag-and-Drop Canvas */}
      <div className="cozy-time-canvas overflow-hidden rounded-[var(--radius-card)] border border-[var(--line)] pt-4 pb-3 pr-2 sm:pr-3">
        <div
          ref={canvasRef}
          data-testid="cozy-day-canvas"
          className="relative select-none"
          style={{ height: `${canvasHeight}px` }}
          onPointerMove={handleCanvasPointerMove}
          onPointerUp={finishBlockPointerDrag}
          onPointerCancel={finishBlockPointerDrag}
          onDragOver={handleCanvasDragOver}
          onDragLeave={(e) => {
            if (!e.currentTarget.contains(e.relatedTarget as Node | null)) {
              setInboxDropPreview(null);
            }
          }}
          onDrop={handleCanvasDrop}
          onMouseMove={(e) => {
            if (drag || draggingInboxId) return;
            const rect = e.currentTarget.getBoundingClientRect();
            const relX = e.clientX - rect.left;
            if (relX < 56) {
              setHoverSlotMin(null);
              return;
            }
            const rawMin = horizonStart + (e.clientY - rect.top) / pxPerMin;
            const snapped = snapMinutesTo15(rawMin, horizonStart, horizonEnd - 30);
            setHoverSlotMin(snapped);
          }}
          onMouseLeave={() => setHoverSlotMin(null)}
        >
          {/* Subtle atmospheric sky wash bands */}
          {bands.map((b) => {
            const top = Math.max(0, (b.startMinute - horizonStart) * pxPerMin);
            const height = Math.max(
              18,
              (Math.min(horizonEnd, b.endMinute) - Math.max(horizonStart, b.startMinute)) * pxPerMin
            );
            return (
              <div
                key={b.id}
                style={{ top: `${top}px`, height: `${height}px`, backgroundColor: bandCssColor(b.id) }}
                className="pointer-events-none absolute right-0 left-14 opacity-20 dark:opacity-15"
              />
            );
          })}

          {/* Whisper-quiet Hour & Half-Hour Gridlines */}
          {hours.map((m) => {
            const top = (m - horizonStart) * pxPerMin;
            const hhmm = formatMinutes(m);
            const chapter = chapterAtHour(m);
            const hasHalf = m < horizonEnd;
            return (
              <React.Fragment key={m}>
                <div
                  style={{ top: `${top}px` }}
                  className="pointer-events-none absolute right-0 left-0 flex items-start"
                >
                  <span className="font-mono-num w-14 shrink-0 -translate-y-2 pr-2.5 text-right text-[11px] font-medium text-[var(--text-3)]">
                    {hhmm}
                  </span>
                  <div className="relative flex-1 border-t border-[var(--line)]/85">
                    {chapter && (
                      <span className="ml-2 inline-block translate-y-1 text-[10px] font-semibold tracking-wide text-[var(--text-3)]">
                        {chapter}
                      </span>
                    )}
                  </div>
                </div>
                {hasHalf && (
                  <div
                    style={{ top: `${top + 30 * pxPerMin}px` }}
                    className="pointer-events-none absolute right-0 left-14 border-t border-dotted border-[var(--line)]/70"
                  />
                )}
              </React.Fragment>
            );
          })}

          {/* Quiet Click-to-Add Open Canvas Layer */}
          <button
            type="button"
            aria-label={
              hoverSlotMin !== null
                ? `Schedule a block at ${formatMinutes(hoverSlotMin)}`
                : 'Tap any open time to schedule a block'
            }
            onClick={(e) => {
              const slotMin = minuteFromClientY(e.clientY, 45);
              onQuickCreateAtSlot(formatMinutes(slotMin), energyForMinute(slotMin), 45);
            }}
            className="absolute inset-y-0 right-0 left-14 z-0 cursor-crosshair bg-transparent"
          />

          {/* Subtle Hover Time Indicator (only while idle & hovering open canvas) */}
          {hoverSlotMin !== null && !drag && !draggingInboxId && (
            <div
              style={{ top: `${(hoverSlotMin - horizonStart) * pxPerMin}px` }}
              className="pointer-events-none absolute right-2 left-14 z-[1] flex items-center gap-2 transition-transform duration-75"
            >
              <span className="font-mono-num rounded-md border border-[var(--ember)]/40 bg-[var(--surface)]/95 px-2 py-0.5 text-[10px] font-semibold text-[var(--ember-text)] shadow-sm">
                + Add at {formatMinutes(hoverSlotMin)}
              </span>
              <span className="h-px flex-1 border-t border-dashed border-[var(--ember)]/45" />
            </div>
          )}

          {/* Ghost Landing Slot when dragging an Inbox task onto the canvas */}
          {inboxDropPreview && (() => {
            const cat = categoryMeta(inboxDropPreview.category);
            const top = Math.max(0, (inboxDropPreview.startMin - horizonStart) * pxPerMin);
            const height = Math.max(42, inboxDropPreview.durationMinutes * pxPerMin - 2);
            const endStr = calculateEndTime(formatMinutes(inboxDropPreview.startMin), inboxDropPreview.durationMinutes);
            return (
              <div
                style={{
                  top: `${top}px`,
                  height: `${height}px`,
                  backgroundColor: cat.softVar,
                  borderColor: cat.colorVar,
                  color: cat.inkVar,
                }}
                className="pointer-events-none absolute right-2 left-14 z-30 flex flex-col justify-between rounded-xl border-2 border-dashed px-3 py-2 opacity-90 shadow-lg"
              >
                <div className="flex items-center gap-2">
                  <CategoryGlyph category={inboxDropPreview.category} className="h-3.5 w-3.5 shrink-0" />
                  <span className="truncate text-xs font-semibold">{inboxDropPreview.title}</span>
                </div>
                <span className="font-mono-num text-[11px] font-semibold">
                  Drop at {formatMinutes(inboxDropPreview.startMin)}–{endStr}
                </span>
              </div>
            );
          })()}

          {/* Live Ghost Origin Slot while moving a scheduled block */}
          {drag && drag.mode === 'move' && drag.activated && drag.previewStartMin !== drag.originStartMin && (
            <div
              style={{
                top: `${Math.max(0, (drag.originStartMin - horizonStart) * pxPerMin)}px`,
                height: `${Math.max(42, drag.originDuration * pxPerMin - 2)}px`,
              }}
              className="pointer-events-none absolute right-2 left-14 z-[2] rounded-xl border border-dashed border-[var(--line-strong)] bg-[var(--surface-sunken)]/50"
            />
          )}

          {/* Friendly Empty Canvas Prompt */}
          {laidOutBlocks.length === 0 && !inboxDropPreview && (
            <div className="pointer-events-none absolute inset-x-0 top-24 z-[5] flex justify-center pl-14 pr-4">
              <div className="max-w-xs rounded-xl border border-[var(--line)] bg-[var(--surface)]/92 px-4 py-3 text-center shadow-sm">
                <p className="font-display text-sm font-semibold text-[var(--text)]">
                  {categoryFilter === 'all' ? 'Open canvas ready' : 'No blocks in this color yet'}
                </p>
                <p className="mt-1 text-xs text-[var(--text-2)]">
                  {categoryFilter === 'all'
                    ? 'Tap any hour to sketch a cozy block or drag one down from Ready to place.'
                    : 'Try switching back to All or add a new block to fill this window.'}
                </p>
              </div>
            </div>
          )}

          {/* Live Now Time Beacon */}
          {showNowLine && (
            <div
              style={{ top: `${nowTopPx}px` }}
              className="pointer-events-none absolute right-0 left-1 z-20 flex items-center"
            >
              <span className="font-mono-num flex h-5 items-center rounded-md bg-[var(--ember)] px-1.5 text-[10px] font-semibold text-[var(--on-ember)] shadow-sm">
                {formatMinutes(nowMinutes)}
              </span>
              <span className="h-[2px] w-2 -ml-0.5 rounded-full bg-[var(--ember)]" />
              <span className="h-[2px] flex-1 bg-[var(--ember)]/85" />
            </div>
          )}

          {/* Scheduled Color-Coded Cozy Blocks (Side-by-Side Column Layout) */}
          {laidOutBlocks.map(({ block: blk, columnIndex, totalColumns, hasOverlap }) => {
            const isDragging = drag?.blockId === blk.id && drag.activated;
            const startMin = isDragging ? drag.previewStartMin : parseTimeToMinutes(blk.scheduledTime || '09:00');
            const durMin = isDragging ? drag.previewDuration : Math.max(15, blk.estimatedDurationMinutes || 30);
            const top = Math.max(0, (startMin - horizonStart) * pxPerMin);
            const baseHeight = Math.max(density === 'cozy' ? 46 : 38, durMin * pxPerMin - 3);
            const cat = categoryMeta(blk.category);
            const isExpanded = expandedId === blk.id;
            const isCelebrating = celebratingBlockId === blk.id;
            const isActive = activeTimer?.blockId === blk.id;
            const endStr = calculateEndTime(formatMinutes(startMin), durMin);
            const showSubtitle = baseHeight >= 46 || isExpanded || isDragging;

            // Compute column horizontal geometry inside the canvas lane (left: 56px, right: 6px)
            const laneWidthExpr = '(100% - 62px)';
            const gutterPx = 6;
            const colWidth =
              totalColumns === 1
                ? `calc(${laneWidthExpr})`
                : `calc((${laneWidthExpr} - ${(totalColumns - 1) * gutterPx}px) / ${totalColumns})`;
            const colLeft =
              totalColumns === 1
                ? '56px'
                : `calc(56px + ${columnIndex} * (((${laneWidthExpr} - ${(totalColumns - 1) * gutterPx}px) / ${totalColumns}) + ${gutterPx}px))`;

            // Active live session elapsed wash ratio (0..1)
            const elapsedPct =
              isActive && activeTimer && activeTimer.plannedMinutes > 0
                ? Math.max(0, Math.min(100, (1 - activeTimer.remainingSeconds / (activeTimer.plannedMinutes * 60)) * 100))
                : 0;

            return (
              <div
                key={blk.id}
                data-testid={`timeline-block-${blk.id}`}
                onPointerDown={(e) => beginBlockPointerDrag(e, blk, 'move')}
                style={{
                  top: `${top}px`,
                  left: colLeft,
                  width: colWidth,
                  minHeight: `${baseHeight}px`,
                  height: isExpanded ? 'auto' : `${baseHeight}px`,
                  backgroundColor: blk.completed
                    ? 'color-mix(in srgb, var(--surface-sunken) 88%, var(--surface))'
                    : cat.softVar,
                  borderColor: isDragging || isActive
                    ? cat.colorVar
                    : hasOverlap
                    ? 'var(--warn)'
                    : blk.completed
                    ? 'var(--line)'
                    : cat.borderVar,
                  color: blk.completed ? 'var(--text-2)' : cat.inkVar,
                  transform: isDragging ? 'scale(1.018)' : undefined,
                }}
                className={`group absolute flex cursor-grab flex-col justify-between overflow-hidden rounded-xl border transition-[box-shadow,transform,opacity] duration-150 active:cursor-grabbing touch-none ${
                  isDragging
                    ? 'z-40 shadow-2xl ring-2 ring-[var(--ember)]/25'
                    : isExpanded
                    ? 'z-30 shadow-xl'
                    : isActive
                    ? 'z-20 shadow-md ring-1 ring-[var(--ember)]/30'
                    : blk.completed
                    ? 'z-10 opacity-78 hover:opacity-100'
                    : 'z-10 hover:shadow-md'
                } ${isCelebrating ? 'almanac-stamp-pop' : ''}`}
              >
                {/* Live elapsed progress wash inside running focus block */}
                {isActive && elapsedPct > 0 && (
                  <div
                    aria-hidden="true"
                    style={{
                      height: `${elapsedPct}%`,
                      backgroundColor: cat.colorVar,
                    }}
                    className="pointer-events-none absolute inset-x-0 top-0 opacity-15 transition-[height] duration-500"
                  />
                )}

                {/* Floating live time chip while dragging or resizing */}
                {isDragging && (
                  <div
                    className="pointer-events-none absolute top-1.5 right-2 z-50 rounded-md px-2 py-0.5 font-mono-num text-[10px] font-semibold text-white shadow-sm"
                    style={{ backgroundColor: cat.colorVar }}
                  >
                    {formatMinutes(startMin)}–{endStr} · {durMin}m
                  </div>
                )}

                <div className="relative z-[2] flex h-full min-h-[36px] items-start gap-2 px-2.5 py-2">
                  {/* Category Icon Tile / Completion Check */}
                  <button
                    type="button"
                    data-block-action="true"
                    onClick={() => onToggleComplete(blk.id)}
                    aria-label={blk.completed ? `Reopen ${blk.title}` : `Complete ${blk.title}`}
                    style={{
                      backgroundColor: blk.completed ? 'var(--ok)' : 'var(--surface)',
                      borderColor: blk.completed ? 'var(--ok)' : cat.borderVar,
                      color: blk.completed ? '#ffffff' : cat.colorVar,
                    }}
                    className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border shadow-xs transition-transform hover:scale-105"
                  >
                    {blk.completed ? (
                      <Check className="h-3.5 w-3.5" />
                    ) : (
                      <CategoryGlyph category={blk.category} className="h-3.5 w-3.5" />
                    )}
                  </button>

                  {/* Title + Unboxed Metadata */}
                  <button
                    type="button"
                    data-block-action="true"
                    onClick={() => {
                      if (justDraggedRef.current) return;
                      setExpandedId(isExpanded ? null : blk.id);
                    }}
                    className="min-w-0 flex-1 text-left"
                  >
                    <div className="flex items-center gap-1.5 pr-1">
                      <span
                        className={`truncate text-xs font-semibold sm:text-[13px] ${
                          blk.completed ? 'line-through opacity-80' : ''
                        }`}
                      >
                        {blk.title}
                      </span>
                      {hasOverlap && (
                        <AlertTriangle
                          className="h-3.5 w-3.5 shrink-0 text-[var(--warn)]"
                          aria-label="Overlaps another block"
                        />
                      )}
                    </div>
                    {showSubtitle && (
                      <p className="font-mono-num mt-0.5 truncate text-[11px] opacity-80">
                        {formatMinutes(startMin)}–{endStr}
                        <span aria-hidden="true"> · </span>
                        {durMin}m
                        <span aria-hidden="true" className="hidden sm:inline"> · </span>
                        <span className="hidden sm:inline">{cat.shortLabel}</span>
                        <span aria-hidden="true" className="hidden md:inline"> · </span>
                        <span className="hidden md:inline">{energyDisplayLabel(blk.energy)}</span>
                        {blk.scopeVariant !== 'standard' && (
                          <>
                            <span aria-hidden="true"> · </span>
                            <span className="capitalize">{blk.scopeVariant}</span>
                          </>
                        )}
                      </p>
                    )}
                  </button>

                  {/* Quick Focus Play Button */}
                  {!blk.completed && (
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onStartTimer(blk.id)}
                      aria-label={`Start focus timer for ${blk.title}`}
                      style={{
                        backgroundColor: isActive ? cat.colorVar : 'color-mix(in srgb, var(--surface) 78%, transparent)',
                        color: isActive ? '#ffffff' : cat.colorVar,
                        borderColor: cat.borderVar,
                      }}
                      className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border transition-transform hover:scale-105"
                    >
                      <Play className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>

                {/* Expanded Action Strip */}
                {isExpanded && (
                  <div
                    data-block-action="true"
                    className="relative z-[3] flex flex-wrap items-center gap-1 border-t px-2 py-1.5"
                    style={{
                      borderColor: cat.borderVar,
                      backgroundColor: 'color-mix(in srgb, var(--surface) 88%, transparent)',
                    }}
                  >
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => nudgeDuration(blk, -15)}
                      aria-label={`Shorten ${blk.title} by 15 minutes`}
                      className="font-mono-num inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <Minus className="h-3 w-3" /> 15m
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => nudgeDuration(blk, 15)}
                      aria-label={`Extend ${blk.title} by 15 minutes`}
                      className="font-mono-num inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <Plus className="h-3 w-3" /> 15m
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => nudgeStart(blk, -30)}
                      aria-label={`Move ${blk.title} 30 minutes earlier`}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <ArrowUp className="h-3 w-3" /> 30m
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => nudgeStart(blk, 30)}
                      aria-label={`Move ${blk.title} 30 minutes later`}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <ArrowDown className="h-3 w-3" /> 30m
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onSwitchScope(blk.id, blk.scopeVariant === 'minimum' ? 'standard' : 'minimum')}
                      className="min-h-[34px] rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      {blk.scopeVariant === 'minimum' ? 'Standard' : 'Minimum'}
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onSplitBlock(blk.id)}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <Scissors className="h-3 w-3" /> Split
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onUpdateBlock(blk.id, { date: addDays(blk.date, 1) })}
                      className="min-h-[34px] rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      Tomorrow
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onEditBlock(blk)}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--text)]"
                    >
                      <Pencil className="h-3 w-3" /> Edit
                    </button>
                    <button
                      type="button"
                      data-block-action="true"
                      onClick={() => onDeleteBlock(blk.id)}
                      aria-label={`Remove ${blk.title}`}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] font-medium text-[var(--danger)] hover:bg-[var(--danger-soft)]"
                    >
                      <Trash2 className="h-3 w-3" /> Delete
                    </button>
                  </div>
                )}

                {/* Tactile bottom resize pill handle */}
                {!isExpanded && (
                  <div
                    role="separator"
                    aria-label={`Resize ${blk.title}`}
                    onPointerDown={(e) => beginBlockPointerDrag(e, blk, 'resize')}
                    className="relative z-[3] flex h-2.5 w-full cursor-ns-resize items-center justify-center touch-none"
                  >
                    <span
                      className="h-1 w-8 rounded-full opacity-0 transition-opacity group-hover:opacity-60"
                      style={{ backgroundColor: cat.colorVar }}
                      aria-hidden="true"
                    />
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
};
