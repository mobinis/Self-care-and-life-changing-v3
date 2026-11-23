import React, { useMemo } from 'react';
import { TimeBlockTask, CategoryTag } from '../../types';
import { parseTimeMinutes, calculateEndTime } from '../../utils/timeBlockingEngine';
import { getReliableCurrentMinutes, isNetworkTimeActive } from '../../utils/networkTime';
import { Bell, CheckCircle2, Play, AlertTriangle, Calendar, Globe, Smartphone, Pin } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface Props {
  tasks: TimeBlockTask[];
  selectedDate: string;
  isToday: boolean;
  startHour?: number;
  endHour?: number;
  pixelsPerHour?: number;
  categories: CategoryTag[];
  onSelectTask: (task: TimeBlockTask) => void;
  onQuickCreateAtTime: (timeStr: string) => void;
  onOpenFocusSession?: (task: TimeBlockTask) => void;
  onCheckIn?: (task: TimeBlockTask) => void;
  onTestAlarm?: () => void;
}

interface LayoutBlock {
  task: TimeBlockTask;
  top: number;
  height: number;
  leftPct: number;
  widthPct: number;
  startMins: number;
  endMins: number;
  tag: CategoryTag;
}

export const GoogleCalendarTimeGrid: React.FC<Props> = ({
  tasks,
  selectedDate,
  isToday,
  startHour = 6,
  endHour = 23,
  pixelsPerHour = 68,
  categories,
  onSelectTask,
  onQuickCreateAtTime,
  onOpenFocusSession,
  onCheckIn,
  onTestAlarm
}) => {
  const currentMinutes = isToday ? getReliableCurrentMinutes() : -1;
  const isNetSynced = isNetworkTimeActive();

  // Category map helper
  const categoryMap = useMemo(() => {
    const map = new Map<string, CategoryTag>();
    categories.forEach(c => map.set(c.id, c));
    return map;
  }, [categories]);

  // Hourly slots array [6, 7, ..., 23]
  const hours = useMemo(() => {
    const list: number[] = [];
    for (let h = startHour; h <= endHour; h++) {
      list.push(h);
    }
    return list;
  }, [startHour, endHour]);

  const totalMinutesInGrid = (endHour - startHour + 1) * 60;
  const gridHeight = hours.length * pixelsPerHour;

  // Compute Layout Blocks with Overlap Detection & Multi-Column Allocation
  const layoutBlocks = useMemo(() => {
    // Filter scheduled blocks for current date and sort strictly chronologically
    const dateBlocks = tasks
      .filter(t => t.inTimeline && t.scheduledTime && t.date === selectedDate)
      .map(t => {
        const startM = parseTimeMinutes(t.scheduledTime);
        const dur = Math.max(10, t.actualDurationMinutes || t.estimatedDurationMinutes || 30);
        const endM = t.plannedEndTime ? parseTimeMinutes(t.plannedEndTime) : startM + dur;
        return {
          task: t,
          startMins: startM,
          endMins: Math.max(startM + 10, endM),
          dur
        };
      })
      .sort((a, b) => {
        if (a.startMins !== b.startMins) return a.startMins - b.startMins;
        if (a.endMins !== b.endMins) return a.endMins - b.endMins;
        return a.task.title.localeCompare(b.task.title);
      });

    // Detect collision clusters
    const clusters: (typeof dateBlocks)[] = [];
    let currentCluster: typeof dateBlocks = [];
    let clusterEnd = -1;

    for (const b of dateBlocks) {
      if (currentCluster.length === 0) {
        currentCluster.push(b);
        clusterEnd = b.endMins;
      } else if (b.startMins < clusterEnd) {
        // Overlaps with current cluster
        currentCluster.push(b);
        clusterEnd = Math.max(clusterEnd, b.endMins);
      } else {
        clusters.push(currentCluster);
        currentCluster = [b];
        clusterEnd = b.endMins;
      }
    }
    if (currentCluster.length > 0) {
      clusters.push(currentCluster);
    }

    const result: LayoutBlock[] = [];
    const minStartM = startHour * 60;

    // Layout each cluster
    for (const cluster of clusters) {
      // Assign column indices using greedy interval coloring
      const columns: (typeof cluster)[] = [];
      const blockColumns: number[] = [];

      for (const item of cluster) {
        let placedCol = -1;
        for (let colIdx = 0; colIdx < columns.length; colIdx++) {
          const lastInCol = columns[colIdx][columns[colIdx].length - 1];
          if (item.startMins >= lastInCol.endMins) {
            columns[colIdx].push(item);
            placedCol = colIdx;
            break;
          }
        }
        if (placedCol === -1) {
          placedCol = columns.length;
          columns.push([item]);
        }
        blockColumns.push(placedCol);
      }

      const numCols = columns.length;

      cluster.forEach((b, idx) => {
        const colIdx = blockColumns[idx];
        const widthPct = 100 / numCols;
        const leftPct = colIdx * widthPct;

        const relStartM = Math.max(0, b.startMins - minStartM);
        const top = (relStartM / 60) * pixelsPerHour;
        const height = Math.max(28, (b.dur / 60) * pixelsPerHour);

        const defaultTag: CategoryTag = {
          id: b.task.category,
          name: b.task.category,
          colorClass: 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]',
          icon: ''
        };
        const tag = categoryMap.get(b.task.category) || defaultTag;

        result.push({
          task: b.task,
          top,
          height,
          leftPct,
          widthPct,
          startMins: b.startMins,
          endMins: b.endMins,
          tag
        });
      });
    }

    return result;
  }, [tasks, selectedDate, startHour, pixelsPerHour, categoryMap]);

  // Current time line top position
  const currentTimeTop = useMemo(() => {
    if (!isToday || currentMinutes < startHour * 60 || currentMinutes > (endHour + 1) * 60) {
      return null;
    }
    const relMin = currentMinutes - startHour * 60;
    return (relMin / 60) * pixelsPerHour;
  }, [isToday, currentMinutes, startHour, endHour, pixelsPerHour]);

  // Handle clicking empty spot on the grid to create block at exact time
  const handleGridClick = (e: React.MouseEvent<HTMLDivElement>) => {
    // If clicked on an existing block, ignore grid click
    if ((e.target as HTMLElement).closest('.time-block-item')) return;

    const rect = e.currentTarget.getBoundingClientRect();
    const offsetY = e.clientY - rect.top;
    const totalMinutes = (offsetY / pixelsPerHour) * 60;
    const clickedMinute = startHour * 60 + totalMinutes;

    // Round to nearest 15 minutes
    const roundedM = Math.floor(clickedMinute / 15) * 15;
    const h = Math.floor(roundedM / 60) % 24;
    const m = roundedM % 60;
    const timeStr = `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;

    soundManager.playChime('click');
    onQuickCreateAtTime(timeStr);
  };

  return (
    <div className="flex flex-col gap-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] p-3 sm:p-4">
      {/* Visualizer Header Bar */}
      <div className="flex flex-wrap items-center justify-between gap-2 pb-2 border-b border-[var(--line)]">
        <div className="flex items-center gap-2">
          <Calendar className="w-4 h-4 text-[var(--ember-text)] shrink-0" />
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
              24h Time Grid
            </h3>
            <p className="text-[11px] text-[var(--text-2)] tabular-nums">
              {layoutBlocks.length} scheduled blocks • Tap empty space to quick-add
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          {/* Keyboard-accessible quick add button alongside canvas tap */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              const nowM = Math.max(startHour * 60, Math.min(endHour * 60, isToday ? currentMinutes : startHour * 60));
              const roundedM = Math.floor(nowM / 15) * 15;
              const h = Math.floor(roundedM / 60) % 24;
              const m = roundedM % 60;
              onQuickCreateAtTime(`${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`);
            }}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text)] text-xs font-semibold flex items-center gap-1 transition-colors"
          >
            <span>+ Add block</span>
          </button>

          {/* Network Clock Status Badge */}
          <span
            className={`text-[10px] font-mono tabular-nums font-semibold px-2 py-1 rounded-full flex items-center gap-1 border ${
              isNetSynced
                ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--ok)]/30'
                : 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30'
            }`}
            title={isNetSynced ? 'Clock synchronized with network time' : 'Operating on device clock fallback'}
          >
            {isNetSynced ? <Globe className="w-3 h-3" /> : <Smartphone className="w-3 h-3" />}
            <span>{isNetSynced ? 'Network Synced' : 'Device Time'}</span>
          </span>

          {/* Test Loud Alarm Button */}
          {onTestAlarm && (
            <button
              type="button"
              onClick={onTestAlarm}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--danger)] border border-[var(--danger)]/40 text-[var(--danger)] text-xs font-semibold flex items-center gap-1 transition-colors"
              title="Test loud intrusive alarm & takeover modal"
            >
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>Test Alarm</span>
            </button>
          )}
        </div>
      </div>

      {/* The Continuous Time Grid Viewport */}
      <div className="relative overflow-x-hidden overflow-y-auto max-h-[640px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] scrollbar-thin">
        <div
          onClick={handleGridClick}
          className="relative flex cursor-pointer select-none"
          style={{ height: `${gridHeight}px` }}
        >
          {/* 1. Left Time Gutter */}
          <div className="w-14 sm:w-16 shrink-0 border-r border-[var(--line)] bg-[var(--surface)] text-right pr-2 select-none">
            {hours.map(hour => {
              const label =
                hour === 0
                  ? '12 AM'
                  : hour < 12
                  ? `${hour} AM`
                  : hour === 12
                  ? '12 PM'
                  : `${hour - 12} PM`;

              return (
                <div
                  key={hour}
                  className="relative text-[10px] sm:text-[11px] font-mono tabular-nums font-semibold text-[var(--text-2)] flex items-start justify-end pt-1"
                  style={{ height: `${pixelsPerHour}px` }}
                >
                  <span>{label}</span>
                </div>
              );
            })}
          </div>

          {/* 2. Main Schedule Grid Canvas */}
          <div className="relative flex-1 bg-[var(--surface-sunken)]">
            {/* Horizontal Hour Dividing Lines */}
            {hours.map(hour => (
              <div
                key={hour}
                className="absolute left-0 right-0 border-b border-[var(--line)] pointer-events-none"
                style={{
                  top: `${(hour - startHour) * pixelsPerHour}px`,
                  height: `${pixelsPerHour}px`
                }}
              >
                {/* Half-hour subtle dashed guideline */}
                <div
                  className="absolute left-0 right-0 border-b border-dashed border-[var(--line)]/50 pointer-events-none"
                  style={{ top: `${pixelsPerHour / 2}px` }}
                />
              </div>
            ))}

            {/* Ember Live Current Time Indicator */}
            {currentTimeTop !== null && (
              <div
                className="absolute left-0 right-0 z-20 pointer-events-none flex items-center"
                style={{ top: `${currentTimeTop}px` }}
              >
                <div className="w-2.5 h-2.5 rounded-full bg-[var(--ember)] -ml-1.5" />
                <div className="flex-1 h-0.5 bg-[var(--ember)]" />
                <span className="text-[9px] font-mono tabular-nums font-bold text-[var(--ember-text)] bg-[var(--ember-soft)] px-1.5 py-0.5 rounded-full border border-[var(--ember)]/40 ml-1 mr-2">
                  NOW
                </span>
              </div>
            )}

            {/* 3. Rendered Time Blocks (Proportionally Positioned) */}
            {layoutBlocks.map(block => {
              const { task, top, height, leftPct, widthPct, tag } = block;
              const isCompleted = task.completed || task.outcome === 'completed';
              const isPendingCheckIn = task.checkInStatus === 'pending' && (isToday ? currentMinutes >= block.endMins : true);
              const isHardAlarm = task.hardAlarmEnabled;

              return (
                <div
                  key={task.id}
                  className={`time-block-item absolute rounded-lg p-2 flex flex-col justify-between border transition-colors group overflow-hidden ${
                    isCompleted
                      ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/40 opacity-75'
                      : isHardAlarm
                      ? 'bg-[var(--ember-soft)] border-[var(--ember)]/50 hover:border-[var(--ember)]'
                      : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                  style={{
                    top: `${top}px`,
                    height: `${height}px`,
                    left: `${leftPct}%`,
                    width: `calc(${widthPct}% - 4px)`,
                    zIndex: isHardAlarm ? 10 : 5
                  }}
                  title={`${task.title} (${task.scheduledTime} – ${task.plannedEndTime || calculateEndTime(task.scheduledTime, task.estimatedDurationMinutes || 30)})`}
                >
                  {/* Category Color Strip on Left */}
                  <div
                    className="absolute left-0 top-0 bottom-0 w-1 rounded-l-lg"
                    style={{
                      backgroundColor: isHardAlarm ? 'var(--ember)' : isCompleted ? 'var(--ok)' : 'var(--primary)'
                    }}
                  />

                  {/* Top Bar of Block */}
                  <div className="flex items-start justify-between gap-1 pl-1.5">
                    <button
                      type="button"
                      onClick={e => {
                        e.stopPropagation();
                        soundManager.playChime('click');
                        onSelectTask(task);
                      }}
                      aria-label={`Open block ${task.title} at ${task.scheduledTime}`}
                      className="flex items-center gap-1 min-w-0 flex-1 text-left focus:outline-none focus:underline"
                    >
                      <Pin className="w-3 h-3 text-[var(--text-2)] shrink-0" />
                      <span className="text-[11px] font-semibold leading-tight truncate text-[var(--text)]">
                        {task.title}
                      </span>
                    </button>

                    <div className="flex items-center gap-1 shrink-0">
                      {/* Hard Alarm Indicator */}
                      {isHardAlarm && (
                        <span
                          className="p-0.5 rounded bg-[var(--ember-soft)] text-[var(--ember-text)] text-[10px]"
                          title="Loud Intrusive Alarm Active"
                        >
                          <Bell className="w-3 h-3 stroke-[2.5]" />
                        </span>
                      )}

                      {/* Completion or Check-in Badge */}
                      {isCompleted ? (
                        <span className="p-0.5 rounded bg-[var(--surface-sunken)] text-[var(--ok)]">
                          <CheckCircle2 className="w-3 h-3" />
                        </span>
                      ) : isPendingCheckIn ? (
                        <button
                          type="button"
                          onClick={e => {
                            e.stopPropagation();
                            if (onCheckIn) onCheckIn(task);
                            else onSelectTask(task);
                          }}
                          className="px-1.5 py-0.5 rounded bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 text-[9px] font-semibold uppercase"
                        >
                          Log
                        </button>
                      ) : null}
                    </div>
                  </div>

                  {/* Bottom Bar: Exact Timestamp & Quick Focus Launcher */}
                  {height >= 40 && (
                    <div className="flex items-center justify-between text-[10px] font-mono tabular-nums text-[var(--text-2)] pl-1.5 pt-0.5">
                      <span className="font-semibold">
                        {task.scheduledTime} – {task.plannedEndTime || calculateEndTime(task.scheduledTime, task.estimatedDurationMinutes || 30)} ({task.actualDurationMinutes || task.estimatedDurationMinutes || 30}m)
                      </span>

                      {!isCompleted && onOpenFocusSession && (
                        <button
                          type="button"
                          onClick={e => {
                            e.stopPropagation();
                            soundManager.playChime('click');
                            onOpenFocusSession(task);
                          }}
                          className="px-1.5 py-0.5 rounded bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 flex items-center gap-0.5 text-[9px] font-sans font-semibold"
                          title="Start Focus Session"
                        >
                          <Play className="w-2.5 h-2.5 fill-current" />
                          <span>Focus</span>
                        </button>
                      )}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};
