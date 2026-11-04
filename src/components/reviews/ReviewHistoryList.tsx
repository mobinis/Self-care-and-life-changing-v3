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
  generateReviewMarkdownExport
} from '../../utils/reviewEngine';
import { soundManager } from '../../utils/soundHaptics';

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

  return (
    <div className="flex flex-col gap-4">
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
