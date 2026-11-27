import React, { useState } from 'react';
import {
  Calendar,
  ChevronDown,
  ChevronUp,
  Copy,
  Download,
  Trash2,
  Clock,
  Flame,
  CheckCircle2,
  Plus,
  Compass,
  Trophy,
  AlertTriangle,
  BookOpen,
  Dumbbell,
  ArrowRight
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { PeriodReviewEntry, ReviewPeriodType } from '../../types';
import {
  formatMinutesToHoursMinutes,
  generateReviewMarkdownExport,
  isReviewDue,
  computeRollingStreakRecap,
  ReviewDueStatus,
  RollingStreakRecap
} from '../../utils/reviewEngine';
import { soundManager } from '../../utils/soundHaptics';
import { WeeklySystemReviewCard } from '../systems/WeeklySystemReviewCard';

interface ReviewDueBannerProps {
  status: ReviewDueStatus;
  onStart: (type: ReviewPeriodType) => void;
}

export const ReviewDueBanner: React.FC<ReviewDueBannerProps> = ({ status, onStart }) => {
  const isMonthly = status.periodType === 'monthly';
  const isOverdue = status.daysOverdue > 0;

  return (
    <div
      className={`p-4 rounded-xl border bg-[var(--surface)] flex flex-col sm:flex-row sm:items-center justify-between gap-3.5 transition-colors ${
        isMonthly
          ? 'border-[var(--warn)]'
          : isOverdue
          ? 'border-[var(--danger)]'
          : 'border-[var(--ok)]'
      }`}
    >
      <div className="flex items-start gap-3">
        <div
          className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 bg-[var(--surface-sunken)] border ${
            isMonthly
              ? 'border-[var(--warn)] text-[var(--warn)]'
              : isOverdue
              ? 'border-[var(--danger)] text-[var(--danger)]'
              : 'border-[var(--ok)] text-[var(--ok)]'
          }`}
        >
          {isMonthly ? (
            <Calendar className="w-5 h-5" />
          ) : isOverdue ? (
            <Clock className="w-5 h-5" />
          ) : (
            <BookOpen className="w-5 h-5" />
          )}
        </div>
        <div>
          <div className="flex items-center gap-2 flex-wrap">
            <h3 className="text-sm font-semibold text-[var(--text)]">
              {status.title}
            </h3>
            {isOverdue && (
              <span className="text-[10px] font-mono tabular-nums uppercase px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--danger)] font-semibold border border-[var(--danger)]">
                {status.daysOverdue}d Overdue
              </span>
            )}
            <span
              className={`text-[10px] font-mono tabular-nums px-2 py-0.5 rounded-lg font-semibold bg-[var(--surface-sunken)] border ${
                isMonthly
                  ? 'text-[var(--warn)] border-[var(--warn)]'
                  : 'text-[var(--ok)] border-[var(--ok)]'
              }`}
            >
              +{isMonthly ? '100' : '50'} XP
            </span>
          </div>
          <p className="text-xs text-[var(--text-2)] mt-1 max-w-xl">
            {status.message}
          </p>
        </div>
      </div>

      <button
        type="button"
        onClick={() => {
          soundManager.playChime('click');
          onStart(status.periodType);
        }}
        className={`min-h-[44px] px-4 rounded-xl text-xs font-semibold tracking-wide transition-opacity hover:opacity-90 shrink-0 flex items-center justify-center gap-1.5 ${
          isMonthly
            ? 'bg-[var(--warn)] text-[var(--on-primary)]'
            : isOverdue
            ? 'bg-[var(--danger)] text-[var(--on-primary)]'
            : 'bg-[var(--primary)] text-[var(--on-primary)]'
        }`}
      >
        <span>Begin {isMonthly ? 'Monthly Audit' : 'Synthesis'}</span>
        <ArrowRight className="w-3.5 h-3.5" />
      </button>
    </div>
  );
};

export const RollingStreakRecapCard: React.FC<{ recap: RollingStreakRecap }> = ({ recap }) => {
  const [isCollapsed, setIsCollapsed] = useState(false);
  const [selectedDayIndex, setSelectedDayIndex] = useState<number | null>(null);

  const selectedDay = selectedDayIndex !== null ? recap.days[selectedDayIndex] : null;

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      <button
        type="button"
        onClick={() => setIsCollapsed(!isCollapsed)}
        aria-expanded={!isCollapsed}
        className="w-full min-h-[44px] flex items-center justify-between gap-2 text-left select-none"
      >
        <div className="flex items-center gap-2">
          <Flame className="w-4 h-4 text-[var(--warn)] shrink-0" />
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)]">
              4-Week Consistency Matrix
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Rolling 28-day cross-pillar activity and active rhythm
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <div className="hidden sm:flex items-center gap-1.5 font-mono text-xs text-[var(--text-2)] tabular-nums">
            <span>
              Current: <strong className="text-[var(--ok)]">{recap.currentStreak}d</strong>
            </span>
            <span>·</span>
            <span>
              Best: <strong className="text-[var(--text)]">{recap.bestStreak}d</strong>
            </span>
            <span>·</span>
            <span className="text-[10px] px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--ok)] font-semibold border border-[var(--ok)]">
              {recap.adherencePercent}%
            </span>
          </div>
          <span className="p-1.5 rounded-lg text-[var(--text-2)]">
            {isCollapsed ? <ChevronDown className="w-4 h-4" /> : <ChevronUp className="w-4 h-4" />}
          </span>
        </div>
      </button>

      {!isCollapsed && (
        <div className="mt-3 pt-3 border-t border-[var(--line)]">
          {/* 28-Day Grid */}
          <div className="grid grid-cols-7 gap-1.5 sm:gap-2">
            {recap.days.map((day, idx) => {
              const isSelected = selectedDayIndex === idx;
              let bgClass = 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]';
              if (day.intensity === 1) {
                bgClass = 'bg-[var(--primary)]/30 text-[var(--text)] border-[var(--primary)]/50';
              } else if (day.intensity === 2) {
                bgClass = 'bg-[var(--primary)]/65 text-[var(--on-primary)] border-[var(--primary)]';
              } else if (day.intensity === 3) {
                bgClass = 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]';
              }

              return (
                <button
                  type="button"
                  key={day.date}
                  onClick={() => setSelectedDayIndex(isSelected ? null : idx)}
                  aria-label={`${day.date}: ${day.pillars.join(', ') || 'No activity'}`}
                  aria-pressed={isSelected}
                  className={`min-h-[44px] rounded-xl flex flex-col items-center justify-center transition-colors border ${
                    isSelected ? 'ring-2 ring-[var(--ember)] z-10' : ''
                  } ${bgClass}`}
                  title={`${day.date}: ${day.pillars.join(', ') || 'No activity'}`}
                >
                  <span className="text-[11px] font-mono tabular-nums font-semibold">{day.date.slice(-2)}</span>
                  <div className="flex gap-0.5 mt-0.5">
                    {day.pillars.slice(0, 3).map((_, pIdx) => (
                      <span
                        key={pIdx}
                        className="w-1 h-1 rounded-full bg-current opacity-80"
                      />
                    ))}
                  </div>
                </button>
              );
            })}
          </div>

          {/* Day Inspection Detail Bar */}
          {selectedDay && (
            <div className="mt-3 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between text-xs text-[var(--text-2)] flex-wrap gap-2">
              <div className="flex items-center gap-2">
                <span className="font-mono tabular-nums font-semibold text-[var(--text)]">
                  {selectedDay.date}
                </span>
                <span>·</span>
                <span>
                  {selectedDay.pillars.length > 0
                    ? `Pillars: ${selectedDay.pillars.join(' · ')}`
                    : 'Rest / No activity logged'}
                </span>
              </div>
              <span className="font-mono tabular-nums text-[11px] text-[var(--ok)]">
                {selectedDay.count} logged actions
              </span>
            </div>
          )}

          {/* Legend and Summary Stats */}
          <div className="mt-3 flex items-center justify-between text-[11px] text-[var(--text-2)] flex-wrap gap-2">
            <div className="flex items-center gap-2">
              <span>Intensity:</span>
              <div className="flex items-center gap-1">
                <div className="w-2.5 h-2.5 rounded bg-[var(--surface-sunken)] border border-[var(--line)]" title="Inactive" />
                <div className="w-2.5 h-2.5 rounded bg-[var(--primary)]/30" title="1 Pillar" />
                <div className="w-2.5 h-2.5 rounded bg-[var(--primary)]/65" title="2 Pillars" />
                <div className="w-2.5 h-2.5 rounded bg-[var(--primary)]" title="3+ Pillars" />
              </div>
            </div>

            <div className="font-mono tabular-nums">
              <span className="text-[var(--ok)] font-semibold">{recap.activeDaysCount}</span> of{' '}
              {recap.totalDays} days active ({recap.adherencePercent}%)
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

interface ReviewHistoryListProps {
  onStartReview: (type: ReviewPeriodType) => void;
}

export const ReviewHistoryList: React.FC<ReviewHistoryListProps> = ({ onStartReview }) => {
  const { state, deletePeriodReview, showToast } = useApp();

  const [filterType, setFilterType] = useState<'all' | 'weekly' | 'monthly'>('all');
  const [expandedReviewId, setExpandedReviewId] = useState<string | null>(null);
  const [deleteConfirmId, setDeleteConfirmId] = useState<string | null>(null);

  const reviews: PeriodReviewEntry[] = state.weeklyReviews || [];

  const filteredReviews = reviews.filter(r => {
    if (filterType === 'all') return true;
    const rType = r.periodType || 'weekly';
    return rType === filterType;
  });

  const handleToggleExpand = (id: string) => {
    soundManager.playChime('click');
    setExpandedReviewId(prev => (prev === id ? null : id));
  };

  const handleCopy = (r: PeriodReviewEntry) => {
    soundManager.playChime('click');
    const md = generateReviewMarkdownExport(r);
    navigator.clipboard.writeText(md);
    showToast('Review copied as Markdown.');
  };

  const handleDownload = (r: PeriodReviewEntry) => {
    soundManager.playChime('click');
    const md = generateReviewMarkdownExport(r);
    const blob = new Blob([md], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bloomquest-review-${r.weekEndDate || 'export'}.md`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('Review downloaded.');
  };

  const handleDelete = (id: string) => {
    if (deleteConfirmId === id) {
      deletePeriodReview(id);
      setDeleteConfirmId(null);
    } else {
      soundManager.playChime('click');
      setDeleteConfirmId(id);
    }
  };

  const weeklyDue = isReviewDue(state, 'weekly');
  const monthlyDue = isReviewDue(state, 'monthly');
  const streakRecap = computeRollingStreakRecap(state, 28);
  const activeDue =
    monthlyDue.isDue && monthlyDue.daysOverdue >= weeklyDue.daysOverdue
      ? monthlyDue
      : weeklyDue.isDue
      ? weeklyDue
      : monthlyDue.isDue
      ? monthlyDue
      : null;

  return (
    <div className="flex flex-col gap-4">
      {/* Review Due Schedule Reminder Banner */}
      {activeDue && <ReviewDueBanner status={activeDue} onStart={onStartReview} />}

      {/* 4-Week Rolling Streak Recap Matrix */}
      <RollingStreakRecapCard recap={streakRecap} />

      {/* Weekly Life Systems Review & Adjustments */}
      <WeeklySystemReviewCard />

      {/* Top Action & Filter Controls */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div className="flex items-center gap-1.5 flex-wrap">
          {(['all', 'weekly', 'monthly'] as const).map(tab => (
            <button
              type="button"
              key={tab}
              onClick={() => {
                soundManager.playChime('click');
                setFilterType(tab);
              }}
              className={`min-h-[44px] px-3.5 rounded-xl text-xs font-semibold capitalize transition-colors border ${
                filterType === tab
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {tab === 'all' ? 'All Reviews' : `${tab} Only`}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onStartReview('weekly');
            }}
            className="flex-1 sm:flex-none min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 transition-opacity"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>Weekly Review</span>
          </button>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onStartReview('monthly');
            }}
            className="flex-1 sm:flex-none min-h-[44px] px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)] text-[var(--warn)] text-xs font-semibold hover:bg-[var(--surface-raised)] flex items-center justify-center gap-1.5 transition-colors"
          >
            <Calendar className="w-3.5 h-3.5" />
            <span>Monthly Review</span>
          </button>
        </div>
      </div>

      {/* Reviews List */}
      {filteredReviews.length === 0 ? (
        <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center justify-center gap-3">
          <div className="w-12 h-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
            <BookOpen className="w-6 h-6" />
          </div>
          <div>
            <h4 className="text-sm font-semibold text-[var(--text)]">
              No Reflection Reviews Yet
            </h4>
            <p className="text-xs text-[var(--text-2)] mt-1 max-w-sm">
              Conduct your first weekly or monthly review to aggregate deep focus time, habit completions, workouts, and notes.
            </p>
          </div>
          <div className="flex gap-2 mt-2">
            <button
              type="button"
              onClick={() => onStartReview('weekly')}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
            >
              Start 7-Day Review (+50 XP)
            </button>
          </div>
        </div>
      ) : (
        <div className="flex flex-col gap-3">
          {filteredReviews.map(r => {
            const isMonthly = r.periodType === 'monthly';
            const isExpanded = expandedReviewId === r.id;
            const summary = r.summary;

            return (
              <div
                key={r.id}
                className={`rounded-xl border bg-[var(--surface)] overflow-hidden transition-colors ${
                  isMonthly ? 'border-[var(--warn)]' : 'border-[var(--line)]'
                }`}
              >
                {/* Header Row */}
                <div className="p-4 flex flex-col gap-3">
                  <div className="flex items-center justify-between gap-2 flex-wrap">
                    <button
                      type="button"
                      onClick={() => handleToggleExpand(r.id)}
                      aria-expanded={isExpanded}
                      className="min-h-[44px] flex-1 flex items-center gap-2 text-left min-w-0"
                    >
                      <span
                        className={`text-[10px] font-semibold uppercase px-2 py-0.5 rounded-lg border shrink-0 ${
                          isMonthly
                            ? 'bg-[var(--surface-sunken)] border-[var(--warn)] text-[var(--warn)]'
                            : 'bg-[var(--surface-sunken)] border-[var(--ok)] text-[var(--ok)]'
                        }`}
                      >
                        {isMonthly ? 'Monthly Synthesis' : 'Weekly Review'}
                      </span>
                      <span className="text-xs font-mono tabular-nums font-semibold text-[var(--text)] truncate">
                        {r.weekStartDate} → {r.weekEndDate}
                      </span>
                      <span className="text-[var(--text-2)] ml-auto shrink-0">
                        {isExpanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                      </span>
                    </button>

                    <div className="flex items-center gap-1 shrink-0">
                      <span className="text-xs text-[var(--warn)] font-mono tabular-nums mr-1">
                        {'★'.repeat(r.vitalityRating || 4)}
                      </span>
                      <button
                        type="button"
                        onClick={() => handleCopy(r)}
                        aria-label="Copy review as Markdown"
                        title="Copy Markdown"
                        className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
                      >
                        <Copy className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDownload(r)}
                        aria-label="Download review as Markdown"
                        title="Download Markdown"
                        className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
                      >
                        <Download className="w-4 h-4" />
                      </button>
                      {deleteConfirmId === r.id ? (
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => handleDelete(r.id)}
                            className="min-h-[44px] px-2.5 rounded-xl bg-[var(--danger)] text-[var(--on-primary)] text-xs font-semibold"
                          >
                            Delete
                          </button>
                          <button
                            type="button"
                            onClick={() => setDeleteConfirmId(null)}
                            className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] text-xs font-semibold"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => handleDelete(r.id)}
                          aria-label="Delete Review"
                          title="Delete Review"
                          className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-2)] hover:text-[var(--danger)] hover:bg-[var(--surface-sunken)] transition-colors"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Summary Metric Chips */}
                  {summary && (
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 border-t border-[var(--line)] text-[11px] tabular-nums">
                      <div className="flex items-center gap-1.5 text-[var(--text-2)]">
                        <Clock className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
                        <span>
                          Focus:{' '}
                          <strong className="text-[var(--text)] font-mono">
                            {formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}
                          </strong>
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5 text-[var(--text-2)]">
                        <Flame className="w-3.5 h-3.5 text-[var(--warn)] shrink-0" />
                        <span>
                          Habits:{' '}
                          <strong className="text-[var(--text)] font-mono">
                            {summary.habitConsistencyPercent}%
                          </strong>
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5 text-[var(--text-2)]">
                        <CheckCircle2 className="w-3.5 h-3.5 text-[var(--cat-mind)] shrink-0" />
                        <span>
                          Tasks:{' '}
                          <strong className="text-[var(--text)] font-mono">
                            {summary.tasksCompletedCount}
                          </strong>
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5 text-[var(--text-2)]">
                        <Dumbbell className="w-3.5 h-3.5 text-[var(--ember)] shrink-0" />
                        <span>
                          Workouts:{' '}
                          <strong className="text-[var(--text)] font-mono">
                            {summary.workoutSessionsCount}
                          </strong>
                        </span>
                      </div>
                    </div>
                  )}

                  {/* Snippet of Wins */}
                  {r.winsText && !isExpanded && (
                    <p className="text-xs text-[var(--text-2)] line-clamp-1 italic">
                      &ldquo;{r.winsText}&rdquo;
                    </p>
                  )}
                </div>

                {/* Expanded Details Section */}
                {isExpanded && (
                  <div className="p-4 bg-[var(--surface-sunken)] border-t border-[var(--line)] flex flex-col gap-3 text-xs">
                    {/* Wins Section */}
                    <div>
                      <h5 className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ok)] flex items-center gap-1.5 mb-1">
                        <Trophy className="w-3.5 h-3.5" />
                        <span>Wins &amp; Breakthroughs</span>
                      </h5>
                      <p className="text-xs text-[var(--text)] whitespace-pre-wrap">
                        {r.winsText}
                      </p>
                    </div>

                    {/* Friction Section */}
                    {(r.frictionTags?.length > 0 || r.frictionNotes) && (
                      <div className="pt-2 border-t border-[var(--line)]">
                        <h5 className="text-[11px] font-semibold uppercase tracking-wider text-[var(--danger)] flex items-center gap-1.5 mb-1.5">
                          <AlertTriangle className="w-3.5 h-3.5" />
                          <span>Friction &amp; Bottlenecks</span>
                        </h5>
                        {r.frictionTags?.length > 0 && (
                          <div className="flex flex-wrap gap-1 mb-1.5">
                            {r.frictionTags.map(tag => (
                              <span
                                key={tag}
                                className="text-[10px] font-semibold px-2 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)] text-[var(--danger)]"
                              >
                                {tag}
                              </span>
                            ))}
                          </div>
                        )}
                        {r.frictionNotes && (
                          <p className="text-xs text-[var(--text-2)] whitespace-pre-wrap">
                            {r.frictionNotes}
                          </p>
                        )}
                      </div>
                    )}

                    {/* Forward Commitments */}
                    {(r.nextPeriodCommitments || r.focusDomainName) && (
                      <div className="pt-2 border-t border-[var(--line)]">
                        <h5 className="text-[11px] font-semibold uppercase tracking-wider text-[var(--cat-mind)] flex items-center gap-1.5 mb-1">
                          <Compass className="w-3.5 h-3.5" />
                          <span>Forward Commitments</span>
                        </h5>
                        {r.focusDomainName && (
                          <div className="text-[11px] font-semibold text-[var(--warn)] mb-1">
                            Focus Domain: {r.focusDomainName}
                          </div>
                        )}
                        {r.nextPeriodCommitments && (
                          <p className="text-xs text-[var(--text)] whitespace-pre-wrap">
                            {r.nextPeriodCommitments}
                          </p>
                        )}
                      </div>
                    )}

                    {/* Domain Milestones Breakdown if present */}
                    {summary?.domainMilestonesHit && summary.domainMilestonesHit.length > 0 && (
                      <div className="pt-2 border-t border-[var(--line)]">
                        <span className="text-[10px] font-semibold text-[var(--text-2)] uppercase block mb-1">
                          Domain Milestones Hit:
                        </span>
                        <div className="flex flex-wrap gap-1.5">
                          {summary.domainMilestonesHit.map(d => (
                            <span
                              key={d.domainKey}
                              className="text-[10px] font-mono tabular-nums px-2 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--ok)]"
                            >
                              {d.domainName}: {d.count}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}

                    <div className="flex items-center justify-between pt-2 border-t border-[var(--line)] text-[11px] text-[var(--text-2)] tabular-nums">
                      <span>Completed on {new Date(r.completedAt).toLocaleDateString()}</span>
                      <span className="text-[var(--warn)] font-semibold">+{r.xpAwarded} XP awarded</span>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
