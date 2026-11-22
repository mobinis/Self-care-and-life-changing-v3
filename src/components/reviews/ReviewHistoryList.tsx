import React, { useState } from 'react';
import {
  Calendar,
  Sparkles,
  ChevronDown,
  ChevronUp,
  Copy,
  Download,
  Trash2,
  Clock,
  Flame,
  CheckCircle2,
  Tag,
  Star,
  Plus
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
      className={`p-4 rounded-3xl border shadow-lg flex flex-col sm:flex-row sm:items-center justify-between gap-3.5 transition-all ${
        isMonthly
          ? 'bg-gradient-to-r from-[#2A2111]/90 via-[#1F1B12]/90 to-[#18201C]/90 border-[#E5A93C]/50'
          : isOverdue
          ? 'bg-gradient-to-r from-[#2A1818]/90 via-[#201818]/90 to-[#18201C]/90 border-[#EF4444]/50'
          : 'bg-gradient-to-r from-[#173024]/90 via-[#18261F]/90 to-[#18201C]/90 border-[#34D399]/40'
      }`}
    >
      <div className="flex items-start gap-3">
        <div
          className={`w-10 h-10 rounded-2xl flex items-center justify-center text-xl shrink-0 ${
            isMonthly
              ? 'bg-[#E5A93C]/20 border border-[#E5A93C]/30 text-[#E5A93C]'
              : isOverdue
              ? 'bg-[#EF4444]/20 border border-[#EF4444]/30 text-[#F87171]'
              : 'bg-[#10B981]/20 border border-[#10B981]/30 text-[#34D399]'
          }`}
        >
          {isMonthly ? '🪐' : isOverdue ? '⏳' : '🪞'}
        </div>
        <div>
          <div className="flex items-center gap-2 flex-wrap">
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
              {status.title}
            </h3>
            {isOverdue && (
              <span className="text-[10px] font-mono uppercase px-2 py-0.5 rounded-full bg-[#EF4444]/20 text-[#F87171] font-bold border border-[#EF4444]/30">
                {status.daysOverdue}d Overdue
              </span>
            )}
            <span
              className={`text-[10px] font-mono px-2 py-0.5 rounded-full font-bold ${
                isMonthly
                  ? 'bg-[#E5A93C]/15 text-[#E5A93C] border border-[#E5A93C]/30'
                  : 'bg-[#10B981]/15 text-[#34D399] border border-[#10B981]/30'
              }`}
            >
              +{isMonthly ? '100' : '50'} XP
            </span>
          </div>
          <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1 max-w-xl">
            {status.message}
          </p>
        </div>
      </div>

      <button
        onClick={() => {
          soundManager.playChime('click');
          onStart(status.periodType);
        }}
        className={`px-4 py-2.5 rounded-2xl text-xs font-bold font-mono tracking-wide transition-all shadow-md active:scale-95 shrink-0 flex items-center justify-center gap-1.5 ${
          isMonthly
            ? 'bg-[#E5A93C] text-black hover:bg-[#F59E0B]'
            : isOverdue
            ? 'bg-[#EF4444] text-white hover:bg-[#DC2626]'
            : 'bg-[#10B981] text-black hover:bg-[#34D399]'
        }`}
      >
        <span>Begin {isMonthly ? 'Monthly Audit' : 'Synthesis'}</span>
        <Sparkles className="w-3.5 h-3.5" />
      </button>
    </div>
  );
};

export const RollingStreakRecapCard: React.FC<{ recap: RollingStreakRecap }> = ({ recap }) => {
  const [isCollapsed, setIsCollapsed] = useState(false);
  const [selectedDayIndex, setSelectedDayIndex] = useState<number | null>(null);

  const selectedDay = selectedDayIndex !== null ? recap.days[selectedDayIndex] : null;

  return (
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md light:bg-white light:border-[#E5E3DA]">
      <div
        className="flex items-center justify-between cursor-pointer select-none"
        onClick={() => setIsCollapsed(!isCollapsed)}
      >
        <div className="flex items-center gap-2">
          <Flame className="w-4 h-4 text-[#F59E0B]" />
          <div>
            <h3 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
              4-Week Momentum Matrix
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Rolling 28-day cross-pillar activity & rhythm consistency
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <div className="hidden sm:flex items-center gap-1.5 font-mono text-xs text-[#859A90]">
            <span>Current: <strong className="text-[#34D399] tabular-nums">{recap.currentStreak}d</strong></span>
            <span>·</span>
            <span>Best: <strong className="text-[#F4F7F4] light:text-[#1C221E] tabular-nums">{recap.bestStreak}d</strong></span>
            <span>·</span>
            <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#10B981]/15 text-[#34D399] font-bold border border-[#10B981]/30 tabular-nums">
              {recap.adherencePercent}%
            </span>
          </div>
          <button
            type="button"
            className="p-1 rounded-lg text-[#859A90] hover:text-[#F4F7F4] transition-colors"
            aria-label={isCollapsed ? 'Expand matrix' : 'Collapse matrix'}
          >
            {isCollapsed ? <ChevronDown className="w-4 h-4" /> : <ChevronUp className="w-4 h-4" />}
          </button>
        </div>
      </div>

      {!isCollapsed && (
        <div className="mt-3 pt-3 border-t border-[#384A41]/40">
          {/* 28-Day Grid */}
          <div className="grid grid-cols-7 gap-1.5 sm:gap-2">
            {recap.days.map((day, idx) => {
              const isSelected = selectedDayIndex === idx;
              let bg = 'bg-[#242D29] light:bg-[#EAE7DD]';
              if (day.intensity === 1) bg = 'bg-[#144534] text-[#A7F3D0]';
              else if (day.intensity === 2) bg = 'bg-[#059669] text-white';
              else if (day.intensity === 3) bg = 'bg-[#34D399] text-black shadow-[0_0_8px_rgba(52,211,153,0.3)]';

              return (
                <div
                  key={day.date}
                  onClick={() => setSelectedDayIndex(isSelected ? null : idx)}
                  className={`h-9 rounded-xl flex flex-col items-center justify-center cursor-pointer transition-all border ${
                    isSelected ? 'ring-2 ring-[#34D399] scale-105 z-10' : 'border-transparent hover:scale-102'
                  } ${bg}`}
                  title={`${day.date}: ${day.pillars.join(', ') || 'No activity'}`}
                >
                  <span className="text-[10px] font-mono font-bold">{day.date.slice(-2)}</span>
                  <div className="flex gap-0.5 mt-0.5">
                    {day.pillars.slice(0, 3).map((_, pIdx) => (
                      <span
                        key={pIdx}
                        className="w-1 h-1 rounded-full bg-current opacity-70"
                      />
                    ))}
                  </div>
                </div>
              );
            })}
          </div>

          {/* Day Inspection Detail Bar */}
          {selectedDay && (
            <div className="mt-3 p-2.5 rounded-xl bg-[#18201C] border border-[#384A41]/60 flex items-center justify-between text-xs text-[#859A90] light:bg-[#FAF9F5] light:border-[#E5E3DA]">
              <div className="flex items-center gap-2">
                <span className="font-mono font-bold text-[#F4F7F4] light:text-[#1C221E]">
                  {selectedDay.date}
                </span>
                <span>·</span>
                <span>
                  {selectedDay.pillars.length > 0
                    ? `Pillars: ${selectedDay.pillars.join(' · ')}`
                    : 'Rest / Inactive'}
                </span>
              </div>
              <span className="font-mono text-[11px] text-[#34D399]">
                {selectedDay.count} logged actions
              </span>
            </div>
          )}

          {/* Legend and Summary Stats */}
          <div className="mt-3 flex items-center justify-between text-[11px] text-[#859A90] light:text-[#5C655E] flex-wrap gap-2">
            <div className="flex items-center gap-2">
              <span>Intensity:</span>
              <div className="flex items-center gap-1">
                <div className="w-2.5 h-2.5 rounded bg-[#242D29] light:bg-[#EAE7DD]" title="Inactive" />
                <div className="w-2.5 h-2.5 rounded bg-[#144534]" title="1 Pillar" />
                <div className="w-2.5 h-2.5 rounded bg-[#059669]" title="2 Pillars" />
                <div className="w-2.5 h-2.5 rounded bg-[#34D399]" title="3+ Pillars" />
              </div>
            </div>

            <div className="font-mono">
              <span className="text-[#34D399] font-bold">{recap.activeDaysCount}</span> of {recap.totalDays} days active ({recap.adherencePercent}%)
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

  const handleCopy = (r: PeriodReviewEntry, e: React.MouseEvent) => {
    e.stopPropagation();
    soundManager.playChime('click');
    const md = generateReviewMarkdownExport(r);
    navigator.clipboard.writeText(md);
    showToast('📋 Review copied as Markdown!');
  };

  const handleDownload = (r: PeriodReviewEntry, e: React.MouseEvent) => {
    e.stopPropagation();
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
    showToast('💾 Review downloaded!');
  };

  const handleDelete = (id: string, e: React.MouseEvent) => {
    e.stopPropagation();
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
  const activeDue = monthlyDue.isDue && monthlyDue.daysOverdue >= weeklyDue.daysOverdue ? monthlyDue : (weeklyDue.isDue ? weeklyDue : (monthlyDue.isDue ? monthlyDue : null));

  return (
    <div className="flex flex-col gap-4">
      {/* Review Due Schedule Reminder Banner */}
      {activeDue && (
        <ReviewDueBanner status={activeDue} onStart={onStartReview} />
      )}

      {/* 4-Week Rolling Streak Recap Matrix */}
      <RollingStreakRecapCard recap={streakRecap} />

      {/* Weekly Life Systems Review & Adjustments */}
      <WeeklySystemReviewCard />

      {/* Top Action & Filter Controls */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
        {/* Filter Pills */}
        <div className="flex items-center gap-1">
          {(['all', 'weekly', 'monthly'] as const).map(tab => (
            <button
              key={tab}
              onClick={() => {
                soundManager.playChime('click');
                setFilterType(tab);
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold capitalize transition-all ${
                filterType === tab
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              {tab === 'all' ? 'All Reviews' : `${tab} Only`}
            </button>
          ))}
        </div>

        {/* Start Review Buttons */}
        <div className="flex items-center gap-2">
          <button
            onClick={() => {
              soundManager.playChime('click');
              onStartReview('weekly');
            }}
            className="flex-1 sm:flex-none py-1.5 px-3 rounded-xl bg-[#2A5643] border border-[#3D7D62] text-white text-xs font-bold hover:bg-[#3D7D62] flex items-center justify-center gap-1.5 shadow-xs transition-all active:scale-95"
          >
            <Plus className="w-3.5 h-3.5 stroke-[3]" />
            <span>Weekly Review</span>
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              onStartReview('monthly');
            }}
            className="flex-1 sm:flex-none py-1.5 px-3 rounded-xl bg-[#2E2308] border border-[#E5A93C] text-[#E5A93C] text-xs font-bold hover:bg-[#3D2E0A] flex items-center justify-center gap-1.5 shadow-xs transition-all active:scale-95"
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span>Monthly Review</span>
          </button>
        </div>
      </div>

      {/* Reviews List */}
      {filteredReviews.length === 0 ? (
        <div className="p-8 rounded-3xl bg-[#1B211E] border border-[#384A41] text-center flex flex-col items-center justify-center gap-3 light:bg-white light:border-[#E5E3DA]">
          <div className="w-12 h-12 rounded-2xl bg-[#242D29] text-2xl flex items-center justify-center text-[#859A90] light:bg-[#EFECE6]">
            🪞
          </div>
          <div>
            <h4 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
              No Reflection Reviews Yet
            </h4>
            <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1 max-w-sm">
              Conduct your first weekly or monthly review to aggregate your deep focus time, habit streaks, workouts, and qualitative breakthroughs.
            </p>
          </div>
          <div className="flex gap-2 mt-2">
            <button
              onClick={() => onStartReview('weekly')}
              className="py-2 px-4 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-95"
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
                className={`rounded-2xl border transition-all overflow-hidden ${
                  isMonthly
                    ? 'bg-[#1B211E] border-[#E5A93C]/50 light:bg-white light:border-[#E5A93C]'
                    : 'bg-[#1B211E] border-[#384A41] light:bg-white light:border-[#E5E3DA]'
                }`}
              >
                {/* Header Card (Clickable to Expand) */}
                <div
                  onClick={() => handleToggleExpand(r.id)}
                  className="p-4 cursor-pointer flex flex-col gap-3 hover:bg-[#242D29]/40 transition-colors light:hover:bg-[#F4F7F2]"
                >
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <span
                        className={`text-[10px] font-extrabold uppercase px-2 py-0.5 rounded-full ${
                          isMonthly
                            ? 'bg-[#2E2308] border border-[#E5A93C] text-[#E5A93C]'
                            : 'bg-[#2A5643] border border-[#3D7D62] text-[#34D399]'
                        }`}
                      >
                        {isMonthly ? 'Monthly Synthesis' : 'Weekly Review'}
                      </span>
                      <span className="text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E]">
                        {r.weekStartDate} → {r.weekEndDate}
                      </span>
                    </div>

                    <div className="flex items-center gap-1.5">
                      {/* Rating Stars */}
                      <span className="text-xs text-[#E5A93C] font-mono mr-1">
                        {'★'.repeat(r.vitalityRating || 4)}
                      </span>
                      {/* Quick Actions */}
                      <button
                        type="button"
                        onClick={e => handleCopy(r, e)}
                        title="Copy Markdown"
                        className="p-1.5 rounded-lg text-[#859A90] hover:text-[#F4F7F4] hover:bg-[#384A41] transition-all"
                      >
                        <Copy className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={e => handleDownload(r, e)}
                        title="Download Markdown"
                        className="p-1.5 rounded-lg text-[#859A90] hover:text-[#F4F7F4] hover:bg-[#384A41] transition-all"
                      >
                        <Download className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={e => handleDelete(r.id, e)}
                        title={deleteConfirmId === r.id ? 'Click again to confirm delete' : 'Delete Review'}
                        className={`p-1.5 rounded-lg transition-all ${
                          deleteConfirmId === r.id
                            ? 'bg-[#EF4444] text-white'
                            : 'text-[#859A90] hover:text-[#EF4444] hover:bg-[#384A41]'
                        }`}
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                      <div className="text-[#859A90] ml-1">
                        {isExpanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                      </div>
                    </div>
                  </div>

                  {/* Summary Metric Chips */}
                  {summary && (
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-1 border-t border-[#384A41]/40 text-[11px]">
                      <div className="flex items-center gap-1 text-[#859A90]">
                        <Clock className="w-3 h-3 text-[#34D399]" />
                        <span>Focus: <strong className="text-[#F4F7F4] light:text-[#1C221E] font-mono">{formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}</strong></span>
                      </div>
                      <div className="flex items-center gap-1 text-[#859A90]">
                        <Flame className="w-3 h-3 text-[#E5A93C]" />
                        <span>Habits: <strong className="text-[#F4F7F4] light:text-[#1C221E] font-mono">{summary.habitConsistencyPercent}%</strong></span>
                      </div>
                      <div className="flex items-center gap-1 text-[#859A90]">
                        <CheckCircle2 className="w-3 h-3 text-[#60A5FA]" />
                        <span>Tasks: <strong className="text-[#F4F7F4] light:text-[#1C221E] font-mono">{summary.tasksCompletedCount}</strong></span>
                      </div>
                      <div className="flex items-center gap-1 text-[#859A90]">
                        <Sparkles className="w-3 h-3 text-[#F472B6]" />
                        <span>Workouts: <strong className="text-[#F4F7F4] light:text-[#1C221E] font-mono">{summary.workoutSessionsCount}</strong></span>
                      </div>
                    </div>
                  )}

                  {/* Snippet of Wins */}
                  {r.winsText && !isExpanded && (
                    <p className="text-xs text-[#859A90] line-clamp-1 italic">
                      "{r.winsText}"
                    </p>
                  )}
                </div>

                {/* Expanded Details Section */}
                {isExpanded && (
                  <div className="p-4 bg-[#141816]/60 border-t border-[#384A41]/60 flex flex-col gap-3 text-xs light:bg-[#F9FAF8]">
                    {/* Wins Section */}
                    <div>
                      <h5 className="text-[11px] font-bold uppercase tracking-wider text-[#34D399] flex items-center gap-1 mb-1">
                        <span>🏆 Wins & Breakthroughs</span>
                      </h5>
                      <p className="text-xs text-[#F4F7F4] whitespace-pre-wrap light:text-[#1C221E]">
                        {r.winsText}
                      </p>
                    </div>

                    {/* Friction Section */}
                    {(r.frictionTags?.length > 0 || r.frictionNotes) && (
                      <div className="pt-2 border-t border-[#384A41]/40">
                        <h5 className="text-[11px] font-bold uppercase tracking-wider text-[#F87171] flex items-center gap-1 mb-1.5">
                          <span>⚠️ Friction & Bottlenecks</span>
                        </h5>
                        {r.frictionTags?.length > 0 && (
                          <div className="flex flex-wrap gap-1 mb-1.5">
                            {r.frictionTags.map(tag => (
                              <span
                                key={tag}
                                className="text-[10px] font-bold px-2 py-0.5 rounded-lg bg-[#EF4444]/15 border border-[#EF4444]/40 text-[#FCA5A5]"
                              >
                                {tag}
                              </span>
                            ))}
                          </div>
                        )}
                        {r.frictionNotes && (
                          <p className="text-xs text-[#859A90] whitespace-pre-wrap light:text-[#5C655E]">
                            {r.frictionNotes}
                          </p>
                        )}
                      </div>
                    )}

                    {/* Forward Commitments */}
                    {(r.nextPeriodCommitments || r.focusDomainName) && (
                      <div className="pt-2 border-t border-[#384A41]/40">
                        <h5 className="text-[11px] font-bold uppercase tracking-wider text-[#60A5FA] flex items-center gap-1 mb-1">
                          <span>🧭 Forward Commitments</span>
                        </h5>
                        {r.focusDomainName && (
                          <div className="text-[11px] font-bold text-[#E5A93C] mb-1">
                            Focus Domain: {r.focusDomainName}
                          </div>
                        )}
                        {r.nextPeriodCommitments && (
                          <p className="text-xs text-[#F4F7F4] whitespace-pre-wrap light:text-[#1C221E]">
                            {r.nextPeriodCommitments}
                          </p>
                        )}
                      </div>
                    )}

                    {/* Domain Milestones Breakdown if present */}
                    {summary?.domainMilestonesHit && summary.domainMilestonesHit.length > 0 && (
                      <div className="pt-2 border-t border-[#384A41]/40">
                        <span className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                          Domain Milestones Hit:
                        </span>
                        <div className="flex flex-wrap gap-1.5">
                          {summary.domainMilestonesHit.map(d => (
                            <span
                              key={d.domainKey}
                              className="text-[10px] font-mono px-2 py-0.5 rounded-md bg-[#242D29] border border-[#384A41] text-[#34D399]"
                            >
                              {d.domainName}: {d.count}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}

                    <div className="flex items-center justify-between pt-2 border-t border-[#384A41]/40 text-[10px] text-[#859A90]">
                      <span>Completed on {new Date(r.completedAt).toLocaleDateString()}</span>
                      <span className="text-[#E5A93C] font-bold">+{r.xpAwarded} XP awarded</span>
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
