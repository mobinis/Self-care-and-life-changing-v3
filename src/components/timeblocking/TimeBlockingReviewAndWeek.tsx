import React, { useMemo, useState } from 'react';
import {
  CategoryTag,
  ConnectedTask,
  DayShutdownReport,
  NodeItem,
  TimeBlockTask,
  TimeBlockingSettings,
  TimeTrackingPreference,
  UnplannedTimeLog
} from '../../types';
import {
  computeDayTimeSpentOverview,
  buildDayAllocationSegments,
  computeWeeklyTimeOverview,
  computeReviewInsightsSummary,
  formatEnergyCheckInLabel,
  formatMinutesReadable,
  type DayAllocationSegment
} from '../../utils/timeBlockingAnalytics';
import {
  DEFAULT_PAST_TIME_FRICTION_TAGS,
  formatPastTimeOutcomeLabel,
  formatPastTimeWindowLabel,
  isValidHHMM,
  normalizePastTimeLogs,
  resolvePastTimeLinkStatus
} from '../../utils/timeBlockingEngine';
import {
  BarChart3,
  Calendar,
  ChevronLeft,
  ChevronRight,
  Edit3,
  Moon,
  Plus,
  Archive,
  RotateCcw,
  Trash2,
  Check,
  Tag
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface TimeReviewPanelProps {
  selectedDate: string;
  tasks: TimeBlockTask[];
  unplannedLogs: UnplannedTimeLog[];
  connectedTasks?: ConnectedTask[];
  nodes?: NodeItem[];
  categories: CategoryTag[];
  settings: TimeBlockingSettings;
  wholeDayNote: string;
  isWholeDayNoteSaved: boolean;
  shutdownReport?: DayShutdownReport;
  onChangeWholeDayNote: (value: string) => void;
  onSaveWholeDayNote: () => void;
  onOpenCheckIn: (task: TimeBlockTask) => void;
  onOpenUnplannedModal: () => void;
  onEditUnplannedLog?: (log: UnplannedTimeLog) => void;
  onDeleteUnplannedLog: (logId: string) => void;
  onUpdateSettings: (next: TimeBlockingSettings) => void;
  onAddCategory: (cat: { name: string; icon: string; hexColor: string }) => void;
  onRenameCategory: (categoryId: string, newName: string) => void;
  onToggleArchiveCategory: (categoryId: string, isArchived: boolean) => void;
  onOpenShutdownModal: () => void;
}

const CATEGORY_SWATCHES = [
  { token: 'var(--cat-body)', label: 'Body ember' },
  { token: 'var(--cat-mind)', label: 'Mind blue' },
  { token: 'var(--cat-work)', label: 'Work ink' },
  { token: 'var(--cat-learn)', label: 'Learn ochre' },
  { token: 'var(--cat-rest)', label: 'Rest stone' },
  { token: 'var(--cat-people)', label: 'People plum' }
];

export const TimeReviewPanel: React.FC<TimeReviewPanelProps> = ({
  selectedDate,
  tasks,
  unplannedLogs,
  connectedTasks = [],
  nodes = [],
  categories,
  settings,
  wholeDayNote,
  isWholeDayNoteSaved,
  shutdownReport,
  onChangeWholeDayNote,
  onSaveWholeDayNote,
  onOpenCheckIn,
  onOpenUnplannedModal,
  onEditUnplannedLog,
  onDeleteUnplannedLog,
  onUpdateSettings,
  onAddCategory,
  onRenameCategory,
  onToggleArchiveCategory,
  onOpenShutdownModal
}) => {
  const [selectedSegment, setSelectedSegment] = useState<DayAllocationSegment | null>(null);
  const [isCategoryDrawerOpen, setIsCategoryDrawerOpen] = useState(false);
  const [newCatName, setNewCatName] = useState('');
  const [newCatColor, setNewCatColor] = useState('var(--cat-body)');
  const [renamingCatId, setRenamingCatId] = useState<string | null>(null);
  const [renameDraft, setRenameDraft] = useState('');
  const [confirmDeleteLogId, setConfirmDeleteLogId] = useState<string | null>(null);

  const dayOverview = useMemo(
    () => computeDayTimeSpentOverview(tasks, unplannedLogs, categories, selectedDate, settings),
    [tasks, unplannedLogs, categories, selectedDate, settings]
  );

  const segments = useMemo(
    () =>
      buildDayAllocationSegments(
        tasks,
        unplannedLogs,
        categories,
        selectedDate,
        settings.startHour,
        settings.endHour
      ),
    [tasks, unplannedLogs, categories, selectedDate, settings.startHour, settings.endHour]
  );

  const dayUnplanned = useMemo(
    () => normalizePastTimeLogs(unplannedLogs.filter(u => u.date === selectedDate), selectedDate),
    [unplannedLogs, selectedDate]
  );

  const reviewInsights = useMemo(
    () => computeReviewInsightsSummary(tasks, dayUnplanned, selectedDate),
    [tasks, dayUnplanned, selectedDate]
  );

  const approxPastLogs = useMemo(
    () => dayUnplanned.filter(log => log.timePrecision === 'approximate' || !isValidHHMM(log.startTime)),
    [dayUnplanned]
  );

  const maxBarMinutes = Math.max(
    60,
    dayOverview.plannedMinutes,
    dayOverview.completedBlockActualMinutes,
    dayOverview.unplannedNetMinutes,
    dayOverview.totalTrackedMinutes
  );

  const donutSlices = useMemo(() => {
    const active = dayOverview.categoryBreakdown.filter(c => c.totalTrackedMinutes > 0);
    if (active.length === 0) return [];
    const total = active.reduce((s, c) => s + c.totalTrackedMinutes, 0);
    const circumference = 2 * Math.PI * 38;
    let cumulative = 0;

    return active.map(cat => {
      const fraction = cat.totalTrackedMinutes / total;
      const strokeLength = fraction * circumference;
      const offset = -cumulative * circumference;
      cumulative += fraction;
      return {
        ...cat,
        strokeDasharray: `${strokeLength} ${circumference - strokeLength}`,
        strokeDashoffset: offset
      };
    });
  }, [dayOverview.categoryBreakdown]);

  const trackingPref: TimeTrackingPreference = settings.trackingPreference || 'ask_minutes';

  const handleAddCatSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newCatName.trim()) return;
    soundManager.playChime('success');
    onAddCategory({ name: newCatName.trim(), icon: '', hexColor: newCatColor });
    setNewCatName('');
  };

  return (
    <div className="flex flex-col gap-4 w-full max-w-3xl mx-auto pb-8">
      {/* 1. 24h Day Rhythm Allocation Strip */}
      <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Where Your Day Went ({settings.startHour}:00 – {settings.endHour + 1}:00)
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Tap any segment to inspect that block of time
            </p>
          </div>
          <span className="text-xs font-semibold tabular-nums text-[var(--ember-text)]">
            {formatMinutesReadable(dayOverview.totalTrackedMinutes)} tracked
          </span>
        </div>

        <div
          className="w-full h-7 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden flex"
          role="group"
          aria-label="Day rhythm proportional timeline strip"
        >
          {segments.map(seg => (
            <button
              key={seg.id}
              type="button"
              onClick={() => setSelectedSegment(seg)}
              aria-label={seg.detailText}
              title={seg.detailText}
              className="h-full transition-opacity hover:opacity-85 focus:outline-none focus:ring-2 focus:ring-[var(--focus)]"
              style={{
                width: `${Math.max(seg.widthPct, 0.5)}%`,
                backgroundColor:
                  seg.kind === 'open'
                    ? 'transparent'
                    : seg.kind === 'planned'
                    ? 'var(--warn)'
                    : seg.kind === 'unplanned'
                    ? 'var(--cat-mind)'
                    : seg.kind === 'paused_skipped'
                    ? 'var(--line-strong)'
                    : seg.colorHex
              }}
            />
          ))}
        </div>

        {selectedSegment ? (
          <div className="px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] tabular-nums flex items-center justify-between gap-2">
            <span>{selectedSegment.detailText}</span>
            <button
              type="button"
              onClick={() => setSelectedSegment(null)}
              className="min-h-[44px] px-2.5 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
            >
              Clear
            </button>
          </div>
        ) : (
          <div className="flex flex-wrap items-center gap-3 text-[11px] text-[var(--text-2)]">
            <span className="flex items-center gap-1.5">
              <span className="w-2.5 h-2.5 rounded-sm bg-[var(--ok)]" />
              Done (category color)
            </span>
            <span className="flex items-center gap-1.5">
              <span className="w-2.5 h-2.5 rounded-sm bg-[var(--warn)]" />
              Remaining Planned
            </span>
            <span className="flex items-center gap-1.5">
              <span className="w-2.5 h-2.5 rounded-sm bg-[var(--cat-mind)]" />
              Unplanned
            </span>
            <span className="flex items-center gap-1.5">
              <span className="w-2.5 h-2.5 rounded-sm border border-[var(--line-strong)] bg-[var(--surface-sunken)]" />
              Open
            </span>
          </div>
        )}

        {approxPastLogs.length > 0 && (
          <p className="text-[11px] text-[var(--text-2)] bg-[var(--surface-sunken)] border border-[var(--line)] rounded-lg px-3 py-2 tabular-nums">
            {approxPastLogs.length} approximate past log(s) ({formatMinutesReadable(approxPastLogs.reduce((acc, l) => acc + (l.durationMinutes || 0), 0))}) count toward daily totals without pinning fake clock times to the 24h bar.
          </p>
        )}
      </section>

      {/* 2. Planned vs Actual Comparison + Category Donut Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Planned vs Actual Time
            </h3>
            <p className="text-xs text-[var(--text-2)] tabular-nums">
              {dayOverview.varianceMinutes === 0
                ? 'Actual matched finished blocks'
                : dayOverview.varianceMinutes > 0
                ? `${formatMinutesReadable(dayOverview.varianceMinutes)} longer than planned on completed blocks`
                : `${formatMinutesReadable(Math.abs(dayOverview.varianceMinutes))} faster than planned on completed blocks`}
            </p>
          </div>

          <div className="flex flex-col gap-3">
            {[
              {
                label: 'Planned Blocks',
                mins: dayOverview.plannedMinutes,
                color: 'var(--warn)'
              },
              {
                label: 'Actually Completed',
                mins: dayOverview.completedBlockActualMinutes,
                color: 'var(--ok)'
              },
              {
                label: 'Unplanned (Net)',
                mins: dayOverview.unplannedNetMinutes,
                color: 'var(--cat-mind)'
              }
            ].map(row => (
              <div key={row.label} className="flex flex-col gap-1">
                <div className="flex items-center justify-between text-xs font-medium">
                  <span className="text-[var(--text-2)]">{row.label}</span>
                  <span className="tabular-nums font-semibold text-[var(--text)]">
                    {formatMinutesReadable(row.mins)}
                  </span>
                </div>
                <div className="w-full h-2.5 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden">
                  <div
                    className="h-full rounded-full transition-all"
                    style={{
                      width: `${row.mins > 0 ? Math.max(4, Math.round((row.mins / maxBarMinutes) * 100)) : 0}%`,
                      backgroundColor: row.color
                    }}
                  />
                </div>
              </div>
            ))}
          </div>

          {dayOverview.unplannedOverlapMinutes > 0 && (
            <p className="text-[11px] text-[var(--text-2)] bg-[var(--surface-sunken)] border border-[var(--line)] rounded-lg p-2.5 tabular-nums">
              Note: {formatMinutesReadable(dayOverview.unplannedOverlapMinutes)} of unplanned logs overlapped completed blocks and were excluded from the total so nothing is double-counted.
            </p>
          )}
        </section>

        <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Category Breakdown
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Based on actual completed blocks &amp; net unplanned time
            </p>
          </div>

          {donutSlices.length === 0 ? (
            <div className="flex-1 flex flex-col items-center justify-center text-center py-6 text-xs text-[var(--text-2)]">
              Complete a block or log unplanned time to see your category split here.
            </div>
          ) : (
            <div className="flex flex-col sm:flex-row items-center gap-4">
              <div className="relative w-32 h-32 shrink-0 flex items-center justify-center">
                <svg className="w-full h-full -rotate-90" viewBox="0 0 100 100" aria-label="Category time donut chart">
                  <circle
                    cx="50"
                    cy="50"
                    r="38"
                    fill="transparent"
                    stroke="var(--line)"
                    strokeWidth="12"
                  />
                  {donutSlices.map(slice => (
                    <circle
                      key={slice.categoryId}
                      cx="50"
                      cy="50"
                      r="38"
                      fill="transparent"
                      stroke={slice.hexColor}
                      strokeWidth="12"
                      strokeDasharray={slice.strokeDasharray}
                      strokeDashoffset={slice.strokeDashoffset}
                    />
                  ))}
                </svg>
                <div className="absolute text-center">
                  <span className="text-sm font-semibold tabular-nums text-[var(--text)] block leading-none">
                    {formatMinutesReadable(dayOverview.totalTrackedMinutes)}
                  </span>
                  <span className="text-[10px] text-[var(--text-2)] font-medium">logged</span>
                </div>
              </div>

              <div className="flex-1 w-full flex flex-col gap-2">
                {dayOverview.categoryBreakdown
                  .filter(c => c.totalTrackedMinutes > 0)
                  .slice(0, 5)
                  .map(cat => (
                    <div key={cat.categoryId} className="flex flex-col gap-1">
                      <div className="flex items-center justify-between text-xs gap-2">
                        <span className="flex items-center gap-1.5 font-medium text-[var(--text)] truncate">
                          <span
                            className="w-2 h-2 rounded-full shrink-0"
                            style={{ backgroundColor: cat.hexColor }}
                          />
                          <span className="truncate">{cat.name}</span>
                        </span>
                        <span className="tabular-nums font-medium text-[var(--text-2)] shrink-0">
                          {formatMinutesReadable(cat.totalTrackedMinutes)} · {cat.sharePercent}%
                        </span>
                      </div>
                      <div className="w-full h-1.5 rounded-full bg-[var(--surface-sunken)] overflow-hidden">
                        <div
                          className="h-full rounded-full"
                          style={{ width: `${cat.sharePercent}%`, backgroundColor: cat.hexColor }}
                        />
                      </div>
                    </div>
                  ))}
              </div>
            </div>
          )}
        </section>
      </div>

      {/* 2b. Review Insights, Execution States & Energy Check-Ins */}
      <section
        aria-label="Review insights and patterns"
        className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Review Insights &amp; Energy Patterns
            </h3>
            <p className="text-xs text-[var(--text-2)] tabular-nums">
              {reviewInsights.exactLogsCount} exact · {reviewInsights.approximateLogsCount} approximate past logs
            </p>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          {(
            [
              ['Completed', reviewInsights.stateCounts.completed || 0, 'text-[var(--ok)]'],
              ['Partial', reviewInsights.stateCounts.partial || 0, 'text-[var(--warn)]'],
              ['Interrupted', reviewInsights.stateCounts.interrupted || 0, 'text-[var(--danger)]'],
              ['Recovered', reviewInsights.stateCounts.recovered || 0, 'text-[var(--ok)]'],
              ['Missed', reviewInsights.stateCounts.missed || 0, 'text-[var(--warn)]'],
              ['Paused', reviewInsights.stateCounts.paused || 0, 'text-[var(--text-2)]'],
              ['Flexible', reviewInsights.stateCounts.flexible || 0, 'text-[var(--ember-text)]'],
              ['Retired', reviewInsights.stateCounts.retired || 0, 'text-[var(--text-2)]'],
            ] as const
          ).map(([label, val, tone]) => (
            <div
              key={label}
              className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2"
            >
              <span className="text-[11px] font-medium text-[var(--text-2)]">{label}</span>
              <span className={`text-xs font-mono font-semibold tabular-nums ${tone}`}>{val}</span>
            </div>
          ))}
        </div>

        {(reviewInsights.frictionPatterns.length > 0 ||
          reviewInsights.recoveryDecisions.length > 0 ||
          reviewInsights.nextAdjustments.length > 0 ||
          reviewInsights.energyPairs.length > 0) && (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-1">
            {reviewInsights.frictionPatterns.length > 0 && (
              <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
                <span className="text-[11px] font-semibold text-[var(--text)]">
                  Top Friction Patterns
                </span>
                {reviewInsights.frictionPatterns.slice(0, 4).map(item => (
                  <span key={item.tag} className="text-[11px] text-[var(--text-2)] tabular-nums">
                    {item.tag} · {item.count}×
                  </span>
                ))}
              </div>
            )}

            {reviewInsights.energyPairs.length > 0 && (
              <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
                <span className="text-[11px] font-semibold text-[var(--text)]">
                  Energy Check-Ins (Before → After)
                </span>
                {reviewInsights.energyPairs.slice(0, 4).map((pair, idx) => (
                  <span key={`${pair.title}_${idx}`} className="text-[11px] text-[var(--text-2)] truncate">
                    {pair.title}: <strong className="text-[var(--text)]">{pair.before} → {pair.after}</strong>
                  </span>
                ))}
              </div>
            )}

            {reviewInsights.recoveryDecisions.length > 0 && (
              <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
                <span className="text-[11px] font-semibold text-[var(--text)]">
                  Recovery Adaptations
                </span>
                {reviewInsights.recoveryDecisions.slice(0, 4).map((dec, idx) => (
                  <span key={idx} className="text-[11px] text-[var(--text-2)]">
                    {dec}
                  </span>
                ))}
              </div>
            )}

            {reviewInsights.nextAdjustments.length > 0 && (
              <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
                <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                  Next Adjustments
                </span>
                {reviewInsights.nextAdjustments.slice(0, 4).map((adj, idx) => (
                  <span key={idx} className="text-[11px] text-[var(--text)]">
                    {adj}
                  </span>
                ))}
              </div>
            )}
          </div>
        )}
      </section>

      {/* 3. Block-by-Block Planned vs Actual & Unplanned List */}
      <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
            Block-by-Block Log &amp; Unplanned Hours
          </h3>
          <button
            type="button"
            onClick={onOpenUnplannedModal}
            className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)]"
          >
            + Log Unplanned Time
          </button>
        </div>

        {dayOverview.blockRows.length === 0 && dayUnplanned.length === 0 ? (
          <p className="text-xs text-[var(--text-2)] py-3">
            No scheduled blocks or unplanned logs for {selectedDate} yet.
          </p>
        ) : (
          <div className="flex flex-col gap-2">
            {dayOverview.blockRows.map(row => {
              const sourceTask = tasks.find(t => t.id === row.id);
              return (
                <div
                  key={row.id}
                  className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span
                        className="w-2 h-2 rounded-full shrink-0"
                        style={{ backgroundColor: row.categoryColor }}
                      />
                      <span className="text-xs font-mono font-medium tabular-nums text-[var(--text-2)]">
                        {row.startTime}–{row.endTime}
                      </span>
                      <span className="text-xs font-semibold text-[var(--text)] truncate">
                        {row.title}
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] tabular-nums mt-0.5">
                      Planned {row.plannedMinutes}m
                      {row.actualMinutes !== null
                        ? ` · Actual ${row.actualMinutes}m (${
                            row.varianceMinutes === 0
                              ? 'exact'
                              : row.varianceMinutes > 0
                              ? `+${row.varianceMinutes}m`
                              : `${row.varianceMinutes}m`
                          })`
                        : ' · Not logged yet'}
                    </p>
                  </div>

                  {sourceTask && (
                    <button
                      type="button"
                      onClick={() => onOpenCheckIn(sourceTask)}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)]"
                    >
                      {row.actualMinutes !== null ? 'Edit Actual' : 'Log Actual'}
                    </button>
                  )}
                </div>
              );
            })}

            {dayUnplanned.map(log => {
              const windowLabel = formatPastTimeWindowLabel(log);
              const linkInfo = resolvePastTimeLinkStatus(log, tasks, connectedTasks, nodes);
              const outcomeText = log.outcome ? formatPastTimeOutcomeLabel(log.outcome) : null;
              const partialSuffix =
                log.partialCompletionPercent !== undefined ? ` (${log.partialCompletionPercent}%)` : '';
              const cat = categories.find(c => c.id === log.category);
              const frictionLabels = (log.frictionTags || []).map(
                tag => DEFAULT_PAST_TIME_FRICTION_TAGS.find(t => t.id === tag)?.label || tag
              );
              const edits = log.editHistory || [];

              return (
                <div
                  key={log.id}
                  className={`p-3 rounded-lg bg-[var(--surface-sunken)] border flex flex-col gap-2 ${
                    log.hasConflictWithPlanned || linkInfo.isOrphaned
                      ? 'border-[var(--warn)]/60'
                      : 'border-dashed border-[var(--line-strong)]'
                  }`}
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-xs font-mono font-medium tabular-nums text-[var(--ember-text)]">
                          {windowLabel}
                        </span>
                        <span className="text-xs font-semibold text-[var(--text)] truncate">
                          {log.title}
                        </span>
                        <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                          {cat ? `${cat.icon} ${cat.name}` : log.category} · {log.durationMinutes}m
                        </span>
                      </div>

                      <p
                        className={`text-[11px] mt-0.5 tabular-nums ${
                          linkInfo.isOrphaned ? 'text-[var(--warn)]' : 'text-[var(--text-2)]'
                        }`}
                      >
                        {linkInfo.displayLabel}
                        {outcomeText ? ` · ${outcomeText}${partialSuffix}` : ''}
                        {log.interrupted ? ' · Interrupted' : ''}
                      </p>

                      {log.whatWasDone && (
                        <p className="text-[11px] text-[var(--text)] mt-1">
                          Did: {log.whatWasDone}
                        </p>
                      )}

                      {(frictionLabels.length > 0 || log.frictionReason) && (
                        <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                          Friction: {[frictionLabels.join(', '), log.frictionReason].filter(Boolean).join(' — ')}
                        </p>
                      )}

                      {log.nextAdjustment && (
                        <p className="text-[11px] text-[var(--ember-text)] mt-0.5">
                          Next adjustment: {log.nextAdjustment}
                        </p>
                      )}

                      {(log.energyBefore || log.energyAfter) && (
                        <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                          Energy: {formatEnergyCheckInLabel(log.energyBefore)} → {formatEnergyCheckInLabel(log.energyAfter)}
                        </p>
                      )}

                      {log.notes && (
                        <p className="text-[11px] text-[var(--text-2)] mt-0.5">{log.notes}</p>
                      )}

                      {log.hasConflictWithPlanned && (
                        <p className="text-[11px] text-[var(--warn)] mt-0.5">
                          {log.conflictDetails || 'Overlaps a planned block without double-counting.'}
                        </p>
                      )}

                      {edits.length > 0 && (
                        <p className="text-[10px] text-[var(--text-2)] mt-0.5 tabular-nums">
                          Edited {edits.length}× · Latest: {edits[edits.length - 1].summary}
                        </p>
                      )}
                    </div>

                    <div className="flex items-center gap-1.5 shrink-0">
                      {onEditUnplannedLog && (
                        <button
                          type="button"
                          onClick={() => onEditUnplannedLog(log)}
                          aria-label={`Edit past time log ${log.title}`}
                          className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1"
                        >
                          <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                          <span>Edit</span>
                        </button>
                      )}

                      {confirmDeleteLogId === log.id ? (
                        <>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteLogId(null)}
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
                          >
                            Keep
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setConfirmDeleteLogId(null);
                              onDeleteUnplannedLog(log.id);
                            }}
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-semibold"
                          >
                            Confirm
                          </button>
                        </>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteLogId(log.id)}
                          aria-label={`Delete unplanned log ${log.title}`}
                          className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                        >
                          <Trash2 className="w-4 h-4 stroke-[1.75]" />
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* 4. Tracking Mode & Category Management */}
      <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              How Completion Tracks Time
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Pick the option that feels easiest on a busy day
            </p>
          </div>
          <button
            type="button"
            onClick={() => setIsCategoryDrawerOpen(prev => !prev)}
            className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)]"
          >
            {isCategoryDrawerOpen
              ? 'Hide Categories'
              : `Manage Categories (${categories.filter(c => !c.isArchived).length})`}
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
          {(
            [
              {
                id: 'ask_minutes',
                title: 'Ask actual minutes',
                desc: 'Quick 1-tap check-in lets you confirm or tweak minutes when done'
              },
              {
                id: 'auto_planned',
                title: 'Auto-log planned',
                desc: 'Instantly saves planned duration on Done (edit anytime)'
              },
              {
                id: 'timer',
                title: 'Use live timer',
                desc: 'Counts real elapsed minutes in the Focus Timer before saving'
              }
            ] as const
          ).map(opt => (
            <button
              key={opt.id}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                onUpdateSettings({ ...settings, trackingPreference: opt.id });
              }}
              aria-pressed={trackingPref === opt.id}
              className={`min-h-[44px] p-3 rounded-lg border text-left transition-colors ${
                trackingPref === opt.id
                  ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
              }`}
            >
              <span className="text-xs font-semibold text-[var(--text)] block">
                {opt.title}
              </span>
              <span className="text-[11px] text-[var(--text-2)] leading-snug block mt-0.5">
                {opt.desc}
              </span>
            </button>
          ))}
        </div>

        {isCategoryDrawerOpen && (
          <div className="pt-3 border-t border-[var(--line)] flex flex-col gap-3">
            <form onSubmit={handleAddCatSubmit} className="flex flex-wrap gap-2 items-center">
              <div className="w-11 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
                <Tag className="w-4 h-4 stroke-[1.75]" />
              </div>
              <input
                type="text"
                value={newCatName}
                onChange={e => setNewCatName(e.target.value)}
                placeholder="New custom category name..."
                className="flex-1 min-w-[160px] min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
              <div className="flex items-center gap-1">
                {CATEGORY_SWATCHES.map(swatch => (
                  <button
                    key={swatch.token}
                    type="button"
                    onClick={() => setNewCatColor(swatch.token)}
                    aria-label={swatch.label}
                    className={`min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center border ${
                      newCatColor === swatch.token
                        ? 'border-[var(--text)] bg-[var(--surface-sunken)]'
                        : 'border-transparent'
                    }`}
                  >
                    <span
                      className="w-5 h-5 rounded-full border border-[var(--line)]"
                      style={{ backgroundColor: swatch.token }}
                    />
                  </button>
                ))}
              </div>
              <button
                type="submit"
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1"
              >
                <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Add Category</span>
              </button>
            </form>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {categories.map(cat => (
                <div
                  key={cat.id}
                  className={`p-2.5 rounded-lg border flex items-center justify-between gap-2 ${
                    cat.isArchived
                      ? 'bg-[var(--surface-sunken)] border-[var(--line)] opacity-60'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                  }`}
                >
                  {renamingCatId === cat.id ? (
                    <div className="flex items-center gap-1.5 flex-1">
                      <input
                        type="text"
                        value={renameDraft}
                        onChange={e => setRenameDraft(e.target.value)}
                        className="flex-1 min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                      />
                      <button
                        type="button"
                        onClick={() => {
                          if (renameDraft.trim()) onRenameCategory(cat.id, renameDraft.trim());
                          setRenamingCatId(null);
                        }}
                        aria-label="Save category name"
                        className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center"
                      >
                        <Check className="w-4 h-4 stroke-[1.75]" />
                      </button>
                    </div>
                  ) : (
                    <>
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className="w-2.5 h-2.5 rounded-full shrink-0"
                          style={{ backgroundColor: cat.hexColor || 'var(--cat-body)' }}
                        />
                        <span className="text-xs font-semibold text-[var(--text)] truncate">
                          {cat.name}
                        </span>
                      </div>
                      <div className="flex items-center gap-1 shrink-0">
                        <button
                          type="button"
                          onClick={() => {
                            setRenamingCatId(cat.id);
                            setRenameDraft(cat.name);
                          }}
                          aria-label={`Rename ${cat.name}`}
                          className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                        >
                          <Edit3 className="w-4 h-4 stroke-[1.75]" />
                        </button>
                        <button
                          type="button"
                          onClick={() => onToggleArchiveCategory(cat.id, !cat.isArchived)}
                          aria-label={cat.isArchived ? `Restore ${cat.name}` : `Archive ${cat.name}`}
                          className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center"
                          title={cat.isArchived ? 'Restore category' : 'Archive category'}
                        >
                          {cat.isArchived ? (
                            <RotateCcw className="w-4 h-4 stroke-[1.75]" />
                          ) : (
                            <Archive className="w-4 h-4 stroke-[1.75]" />
                          )}
                        </button>
                      </div>
                    </>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}
      </section>

      {/* 5. Whole-Day Reflection Note & Evening Shutdown */}
      <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Day Reflection &amp; Evening Shutdown
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Saves to Journal for {selectedDate} · Writing unfinished tasks frees working memory (Masicampo &amp; Baumeister, 2011)
            </p>
          </div>
          {shutdownReport && (
            <span className="text-xs font-semibold text-[var(--ok)] tabular-nums">
              Shutdown saved ({shutdownReport.completedTaskCount}/{shutdownReport.totalTaskCount} blocks)
            </span>
          )}
        </div>

        <textarea
          rows={3}
          value={wholeDayNote}
          onChange={e => onChangeWholeDayNote(e.target.value)}
          placeholder="What worked today? What took longer or pulled you off course?"
          className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--ember)] outline-none resize-none"
        />

        <div className="flex flex-wrap items-center justify-between gap-2">
          <button
            type="button"
            onClick={onSaveWholeDayNote}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
          >
            {isWholeDayNoteSaved ? 'Saved to Journal' : 'Save Reflection'}
          </button>

          <button
            type="button"
            onClick={onOpenShutdownModal}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)] flex items-center gap-1.5"
          >
            <Moon className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Evening Shutdown</span>
          </button>
        </div>
      </section>
    </div>
  );
};

interface TimeWeekPanelProps {
  selectedDate: string;
  tasks: TimeBlockTask[];
  unplannedLogs: UnplannedTimeLog[];
  categories: CategoryTag[];
  settings: TimeBlockingSettings;
  onSelectDateAndSwitchToToday: (dateStr: string) => void;
  onShiftWeek: (deltaDays: number) => void;
}

export const TimeWeekPanel: React.FC<TimeWeekPanelProps> = ({
  selectedDate,
  tasks,
  unplannedLogs,
  categories,
  settings,
  onSelectDateAndSwitchToToday,
  onShiftWeek
}) => {
  const [subMode, setSubMode] = useState<'week' | 'heatmap'>('week');
  const [selectedHeatmapDate, setSelectedHeatmapDate] = useState<string>(selectedDate);

  const weeklyOverview = useMemo(
    () => computeWeeklyTimeOverview(tasks, unplannedLogs, categories, selectedDate, settings),
    [tasks, unplannedLogs, categories, selectedDate, settings]
  );

  const weekRangeLabel = useMemo(() => {
    const first = weeklyOverview.days[0];
    const last = weeklyOverview.days[weeklyOverview.days.length - 1];
    if (!first || !last) return selectedDate;
    return `${first.dateStr} – ${last.dateStr}`;
  }, [weeklyOverview.days, selectedDate]);

  const activeHeatmapDay = useMemo(
    () =>
      weeklyOverview.heatmapDays.find(d => d.dateStr === selectedHeatmapDate) ||
      weeklyOverview.heatmapDays[weeklyOverview.heatmapDays.length - 1],
    [weeklyOverview.heatmapDays, selectedHeatmapDate]
  );

  const heatmapStyle = (intensity: 0 | 1 | 2 | 3 | 4): React.CSSProperties => ({
    backgroundColor: `var(--heat-${intensity})`,
    color: intensity >= 3 ? 'var(--on-ember)' : 'var(--text)'
  });

  return (
    <div className="flex flex-col gap-4 w-full max-w-3xl mx-auto pb-8">
      {/* Header & Mode Switch */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onShiftWeek(-7);
            }}
            aria-label="Previous week"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-center"
          >
            <ChevronLeft className="w-4 h-4 stroke-[1.75]" />
          </button>
          <div className="px-1">
            <h3 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Weekly Time Overview
            </h3>
            <p className="text-xs font-mono tabular-nums text-[var(--text-2)]">
              {weekRangeLabel}
            </p>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onShiftWeek(7);
            }}
            aria-label="Next week"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-center"
          >
            <ChevronRight className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>

        <div className="flex items-center gap-1 p-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
          <button
            type="button"
            onClick={() => setSubMode('week')}
            className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-semibold flex items-center gap-1.5 transition-colors ${
              subMode === 'week'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            <BarChart3 className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>7-Day Chart</span>
          </button>
          <button
            type="button"
            onClick={() => setSubMode('heatmap')}
            className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-semibold flex items-center gap-1.5 transition-colors ${
              subMode === 'heatmap'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>28-Day Heatmap</span>
          </button>
        </div>
      </div>

      {/* Weekly Metric Totals */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        {[
          {
            label: 'Total Tracked',
            value: formatMinutesReadable(weeklyOverview.totalTrackedMinutes),
            tone: 'text-[var(--ember-text)]'
          },
          {
            label: 'Planned',
            value: formatMinutesReadable(weeklyOverview.totalPlannedMinutes),
            tone: 'text-[var(--text)]'
          },
          {
            label: 'Completed Blocks',
            value: formatMinutesReadable(weeklyOverview.totalCompletedActualMinutes),
            tone: 'text-[var(--ok)]'
          },
          {
            label: 'Unplanned Net',
            value: formatMinutesReadable(weeklyOverview.totalUnplannedNetMinutes),
            tone: 'text-[var(--text-2)]'
          }
        ].map(m => (
          <div
            key={m.label}
            className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]"
          >
            <span className="text-[11px] font-medium text-[var(--text-2)] block">{m.label}</span>
            <span className={`text-lg font-semibold tabular-nums ${m.tone}`}>{m.value}</span>
          </div>
        ))}
      </div>

      {subMode === 'week' ? (
        <>
          <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Daily Tracked vs Planned (Tap a day to open it)
              </span>
              <div className="flex items-center gap-3 text-[11px] text-[var(--text-2)]">
                <span className="flex items-center gap-1">
                  <span className="w-2.5 h-2.5 rounded-sm bg-[var(--ok)]" /> Completed
                </span>
                <span className="flex items-center gap-1">
                  <span className="w-2.5 h-2.5 rounded-sm bg-[var(--cat-mind)]" /> Unplanned
                </span>
                <span className="flex items-center gap-1">
                  <span className="w-2.5 h-2.5 rounded-sm border border-dashed border-[var(--warn)]" /> Planned
                </span>
              </div>
            </div>

            <div className="grid grid-cols-7 gap-2 items-end h-44 pt-4">
              {weeklyOverview.days.map(day => {
                const denom = Math.max(60, weeklyOverview.maxDayMinutes);
                const plannedH = Math.round((day.plannedMinutes / denom) * 100);
                const completedH = Math.round((day.completedActualMinutes / denom) * 100);
                const unplannedH = Math.round((day.unplannedNetMinutes / denom) * 100);

                return (
                  <button
                    key={day.dateStr}
                    type="button"
                    onClick={() => onSelectDateAndSwitchToToday(day.dateStr)}
                    aria-label={`${day.weekdayLabel} ${day.dayNum}: ${formatMinutesReadable(day.totalTrackedMinutes)} tracked, ${formatMinutesReadable(day.plannedMinutes)} planned`}
                    className="flex flex-col items-center justify-end gap-1.5 h-full focus:outline-none focus:ring-2 focus:ring-[var(--focus)] rounded-lg"
                  >
                    <span className="text-[10px] font-medium tabular-nums text-[var(--text-2)]">
                      {day.totalTrackedMinutes > 0 ? formatMinutesReadable(day.totalTrackedMinutes) : ''}
                    </span>
                    <div className="relative w-full max-w-[36px] flex-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-end overflow-hidden p-0.5">
                      {plannedH > 0 && (
                        <div
                          className="absolute inset-x-0.5 bottom-0.5 rounded-md border border-dashed border-[var(--warn)] pointer-events-none"
                          style={{ height: `${Math.min(96, Math.max(8, plannedH))}%` }}
                        />
                      )}
                      {unplannedH > 0 && (
                        <div
                          className="w-full rounded-t-sm"
                          style={{
                            height: `${Math.min(100, Math.max(6, unplannedH))}%`,
                            backgroundColor: 'var(--cat-mind)'
                          }}
                        />
                      )}
                      {completedH > 0 && (
                        <div
                          className="w-full rounded-b-md rounded-t-sm"
                          style={{
                            height: `${Math.min(100, Math.max(6, completedH))}%`,
                            backgroundColor: 'var(--ok)'
                          }}
                        />
                      )}
                    </div>
                    <span
                      className={`text-[11px] font-semibold tabular-nums px-1.5 py-0.5 rounded-md ${
                        day.isToday
                          ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                          : day.dateStr === selectedDate
                          ? 'text-[var(--ember-text)] underline'
                          : 'text-[var(--text-2)]'
                      }`}
                    >
                      {day.weekdayLabel}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>

          <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <h4 className="text-sm font-semibold text-[var(--text)] tracking-tight">
              Weekly Time by Category
            </h4>
            {weeklyOverview.categoryTotals.length === 0 ? (
              <p className="text-xs text-[var(--text-2)]">
                No time tracked this week yet.
              </p>
            ) : (
              <div className="flex flex-col gap-2.5">
                {weeklyOverview.categoryTotals.map(cat => (
                  <div key={cat.categoryId} className="flex flex-col gap-1">
                    <div className="flex items-center justify-between text-xs gap-2">
                      <span className="font-medium text-[var(--text)] flex items-center gap-1.5">
                        <span
                          className="w-2.5 h-2.5 rounded-full shrink-0"
                          style={{ backgroundColor: cat.hexColor }}
                        />
                        {cat.name}
                      </span>
                      <span className="tabular-nums font-medium text-[var(--text-2)]">
                        {formatMinutesReadable(cat.totalTrackedMinutes)} · {cat.sharePercent}%
                      </span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-[var(--surface-sunken)] overflow-hidden">
                      <div
                        className="h-full rounded-full"
                        style={{ width: `${cat.sharePercent}%`, backgroundColor: cat.hexColor }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        </>
      ) : (
        <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h4 className="text-sm font-semibold text-[var(--text)]">
                28-Day Consistency Map
              </h4>
              <p className="text-xs text-[var(--text-2)]">
                Stronger ember tones show days with more logged time
              </p>
            </div>
            <div className="flex items-center gap-1 text-[10px] text-[var(--text-2)]">
              <span>Less</span>
              {([0, 1, 2, 3, 4] as const).map(lvl => (
                <span
                  key={lvl}
                  className="w-3.5 h-3.5 rounded-sm border border-[var(--line)]"
                  style={{ backgroundColor: `var(--heat-${lvl})` }}
                />
              ))}
              <span>More</span>
            </div>
          </div>

          <div className="grid grid-cols-7 gap-1.5">
            {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(w => (
              <div key={w} className="text-center text-[10px] font-semibold text-[var(--text-2)] pb-1">
                {w}
              </div>
            ))}
            {weeklyOverview.heatmapDays.map(cell => (
              <button
                key={cell.dateStr}
                type="button"
                onClick={() => setSelectedHeatmapDate(cell.dateStr)}
                aria-label={`${cell.dateStr}: ${formatMinutesReadable(cell.totalTrackedMinutes)} tracked`}
                style={heatmapStyle(cell.intensity)}
                className={`min-h-[44px] rounded-lg border border-[var(--line)] flex flex-col items-center justify-center transition-colors ${
                  activeHeatmapDay?.dateStr === cell.dateStr ? 'ring-2 ring-[var(--focus)]' : ''
                }`}
              >
                <span className="text-xs font-semibold tabular-nums leading-none">{cell.dayNum}</span>
                {cell.totalTrackedMinutes > 0 && (
                  <span className="text-[9px] font-medium tabular-nums mt-0.5">
                    {formatMinutesReadable(cell.totalTrackedMinutes)}
                  </span>
                )}
              </button>
            ))}
          </div>

          {activeHeatmapDay && (
            <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
              <div className="text-xs tabular-nums">
                <strong className="text-[var(--text)]">{activeHeatmapDay.dateStr}</strong>
                <span className="text-[var(--text-2)]">
                  {' '}
                  · {formatMinutesReadable(activeHeatmapDay.totalTrackedMinutes)} logged
                </span>
              </div>
              <button
                type="button"
                onClick={() => onSelectDateAndSwitchToToday(activeHeatmapDay.dateStr)}
                className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Open Day in Today
              </button>
            </div>
          )}
        </section>
      )}
    </div>
  );
};
