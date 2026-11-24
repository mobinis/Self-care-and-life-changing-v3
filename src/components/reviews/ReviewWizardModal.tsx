import React, { useState, useMemo } from 'react';
import {
  X,
  Sparkles,
  CheckCircle2,
  AlertTriangle,
  ArrowRight,
  ArrowLeft,
  Copy,
  Download,
  Target,
  Flame,
  Clock,
  Dumbbell,
  BookOpen,
  Smile,
  Award,
  Check
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { ReviewPeriodType, PeriodReviewEntry } from '../../types';
import {
  aggregateReviewPeriodData,
  formatMinutesToHoursMinutes,
  generateReviewMarkdownExport,
  FRICTION_TAG_OPTIONS
} from '../../utils/reviewEngine';
import { soundManager } from '../../utils/soundHaptics';

interface ReviewWizardModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialPeriodType?: ReviewPeriodType;
}

type WizardStep = 1 | 2 | 3 | 4;

const VITALITY_LABELS: Record<number, string> = {
  5: 'High Energy & Consistency',
  4: 'Steady Progress',
  3: 'Balanced & Grounded',
  2: 'Low Energy / Higher Resistance',
  1: 'Heavy Fatigue — Keep Minimal'
};

export const ReviewWizardModal: React.FC<ReviewWizardModalProps> = ({
  isOpen,
  onClose,
  initialPeriodType = 'weekly'
}) => {
  const { state, savePeriodReview, showToast } = useApp();

  const [periodType, setPeriodType] = useState<ReviewPeriodType>(initialPeriodType);
  const [currentStep, setCurrentStep] = useState<WizardStep>(1);

  const [winsText, setWinsText] = useState('');
  const [selectedFrictionTags, setSelectedFrictionTags] = useState<string[]>([]);
  const [customTagInput, setCustomTagInput] = useState('');
  const [frictionNotes, setFrictionNotes] = useState('');
  const [nextCommitments, setNextCommitments] = useState('');
  const [vitalityRating, setVitalityRating] = useState<number>(4);
  const [selectedDomainId, setSelectedDomainId] = useState<string>('');

  const summary = useMemo(() => {
    return aggregateReviewPeriodData(state, periodType);
  }, [state, periodType]);

  const selectedDomain = useMemo(() => {
    return (state.connectedDomains || []).find(d => d.id === selectedDomainId);
  }, [state.connectedDomains, selectedDomainId]);

  if (!isOpen) return null;

  const handleToggleFrictionTag = (tag: string) => {
    soundManager.playChime('click');
    setSelectedFrictionTags(prev =>
      prev.includes(tag) ? prev.filter(t => t !== tag) : [...prev, tag]
    );
  };

  const handleAddCustomTag = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && customTagInput.trim()) {
      e.preventDefault();
      const formatted = customTagInput.trim().startsWith('#')
        ? customTagInput.trim()
        : `#${customTagInput.trim()}`;
      if (!selectedFrictionTags.includes(formatted)) {
        setSelectedFrictionTags(prev => [...prev, formatted]);
      }
      setCustomTagInput('');
    }
  };

  const handleCompleteReview = () => {
    const periodName = periodType === 'monthly' ? 'Monthly' : 'Weekly';
    savePeriodReview({
      periodType,
      weekStartDate: summary.startDate,
      weekEndDate: summary.endDate,
      summary,
      winsText: winsText.trim() || `Consistently executed ${periodName.toLowerCase()} commitments.`,
      frictionTags: selectedFrictionTags,
      frictionNotes: frictionNotes.trim(),
      nextPeriodCommitments: nextCommitments.trim(),
      vitalityRating,
      focusDomainId: selectedDomain?.id || null,
      focusDomainName: selectedDomain?.name || null
    });

    onClose();
  };

  const handleCopyMarkdown = () => {
    soundManager.playChime('click');
    const tempEntry: PeriodReviewEntry = {
      id: 'rev_temp',
      periodType,
      weekStartDate: summary.startDate,
      weekEndDate: summary.endDate,
      completedAt: Date.now(),
      summary,
      winsText,
      frictionTags: selectedFrictionTags,
      frictionNotes,
      nextPeriodCommitments: nextCommitments,
      vitalityRating,
      focusDomainId: selectedDomain?.id || null,
      focusDomainName: selectedDomain?.name || null,
      xpAwarded: periodType === 'monthly' ? 150 : 50,
      coinsAwarded: periodType === 'monthly' ? 15 : 5
    };
    const md = generateReviewMarkdownExport(tempEntry);
    navigator.clipboard.writeText(md);
    showToast('Review copied as Markdown note.');
  };

  const handleDownloadMarkdown = () => {
    soundManager.playChime('click');
    const tempEntry: PeriodReviewEntry = {
      id: 'rev_temp',
      periodType,
      weekStartDate: summary.startDate,
      weekEndDate: summary.endDate,
      completedAt: Date.now(),
      summary,
      winsText,
      frictionTags: selectedFrictionTags,
      frictionNotes,
      nextPeriodCommitments: nextCommitments,
      vitalityRating,
      focusDomainId: selectedDomain?.id || null,
      focusDomainName: selectedDomain?.name || null,
      xpAwarded: periodType === 'monthly' ? 150 : 50,
      coinsAwarded: periodType === 'monthly' ? 15 : 5
    };
    const md = generateReviewMarkdownExport(tempEntry);
    const blob = new Blob([md], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bloomquest-${periodType}-review-${summary.endDate}.md`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('Markdown review downloaded.');
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="review-wizard-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80"
    >
      <div className="relative w-full max-w-xl max-h-[90vh] flex flex-col rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--text-primary)] overflow-hidden">
        {/* Modal Header */}
        <div className="p-4 sm:p-5 border-b border-[var(--border-subtle)] flex items-center justify-between bg-[var(--bg-raised)] gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-2xl bg-[var(--bg-surface)] border border-[var(--primary)] text-[var(--good)] flex items-center justify-center shrink-0">
              <BookOpen className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <h3 id="review-wizard-title" className="text-base font-semibold tracking-tight text-[var(--text-primary)]">
                  {periodType === 'monthly' ? 'Monthly Synthesis' : 'Weekly Reflection'}
                </h3>
                <span className="text-[10px] font-semibold tabular-nums px-2 py-0.5 rounded-full bg-[var(--bg-surface)] border border-[var(--good)] text-[var(--good)]">
                  Step {currentStep} of 4
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-muted)] tabular-nums">
                {summary.startDate} to {summary.endDate} ({periodType === 'weekly' ? '7 Days' : '30 Days'})
              </p>
            </div>
          </div>

          <button
            type="button"
            aria-label="Close review wizard"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-surface)] flex items-center justify-center transition-colors shrink-0"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Step Progress Indicators */}
        <div className="grid grid-cols-4 gap-1 px-4 py-2 bg-[var(--bg-canvas)] border-b border-[var(--border-subtle)]">
          {[
            { step: 1, label: 'Execution' },
            { step: 2, label: 'Reflection' },
            { step: 3, label: 'Commitments' },
            { step: 4, label: 'Save & Earn' }
          ].map(s => (
            <div
              key={s.step}
              className={`flex items-center gap-1.5 py-1.5 px-2 rounded-lg text-[10px] font-semibold ${
                currentStep === s.step
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : currentStep > s.step
                  ? 'text-[var(--good)] bg-[var(--bg-raised)]'
                  : 'text-[var(--text-muted)] opacity-65'
              }`}
            >
              <span className="w-4 h-4 rounded-full bg-[var(--bg-surface)] flex items-center justify-center text-[10px] tabular-nums shrink-0">
                {currentStep > s.step ? <Check className="w-2.5 h-2.5" /> : s.step}
              </span>
              <span className="truncate">{s.label}</span>
            </div>
          ))}
        </div>

        {/* Modal Scrollable Body */}
        <div className="flex-1 overflow-y-auto p-4 sm:p-5 flex flex-col gap-4">
          {/* STEP 1: AUTOMATED EXECUTION METRICS */}
          {currentStep === 1 && (
            <div className="flex flex-col gap-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-2.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
                <span className="text-xs font-semibold text-[var(--text-muted)] px-1">
                  Review Window:
                </span>
                <div className="flex gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setPeriodType('weekly');
                    }}
                    className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors ${
                      periodType === 'weekly'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    Last 7 Days (Weekly)
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setPeriodType('monthly');
                    }}
                    className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors ${
                      periodType === 'monthly'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    Last 30 Days (Monthly)
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Deep Focus
                    </span>
                    <Clock className="w-3.5 h-3.5 text-[var(--good)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
                    {summary.focusCompletionRate}% of {formatMinutesToHoursMinutes(summary.focusMinutesPlanned)} planned
                  </span>
                </div>

                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Consistency
                    </span>
                    <Flame className="w-3.5 h-3.5 text-[var(--warn)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {summary.habitConsistencyPercent}%
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
                    Best run: {summary.bestHabitStreak} days
                  </span>
                </div>

                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Completed Work
                    </span>
                    <CheckCircle2 className="w-3.5 h-3.5 text-[var(--info)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {summary.tasksCompletedCount} Tasks
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
                    {summary.goalsCompletedCount} goals completed
                  </span>
                </div>

                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Workouts
                    </span>
                    <Dumbbell className="w-3.5 h-3.5 text-[var(--ember)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {summary.workoutSessionsCount} Sessions
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
                    {summary.workoutVolumeKg ? `${summary.workoutVolumeKg} kg volume` : 'Bodyweight & skills'}
                  </span>
                </div>

                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Reading
                    </span>
                    <BookOpen className="w-3.5 h-3.5 text-[var(--info)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {summary.readingPagesCount} Pages
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)]">
                    Study &amp; reading logs
                  </span>
                </div>

                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-semibold text-[var(--text-muted)] tracking-wider">
                      Avg Mood
                    </span>
                    <Smile className="w-3.5 h-3.5 text-[var(--good)]" />
                  </div>
                  <div className="text-base font-semibold font-mono tabular-nums text-[var(--text-primary)]">
                    {summary.averageMoodScore.toFixed(1)} / 4.0
                  </div>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
                    {summary.intentionalScreenTimePercent}% intentional screen
                  </span>
                </div>
              </div>

              {summary.domainMilestonesHit.length > 0 && (
                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-2">
                  <h4 className="text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                    <Target className="w-3.5 h-3.5 text-[var(--good)]" />
                    <span>Domain Milestones Hit This Period</span>
                  </h4>
                  <div className="flex flex-wrap gap-2">
                    {summary.domainMilestonesHit.map(d => (
                      <span
                        key={d.domainKey}
                        className="text-[11px] font-semibold px-2.5 py-1 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--text-primary)] tabular-nums"
                      >
                        {d.domainName}: <strong className="text-[var(--good)] font-mono">{d.count}</strong>
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* STEP 2: QUALITATIVE REFLECTION */}
          {currentStep === 2 && (
            <div className="flex flex-col gap-4">
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-[var(--warn)]" />
                  <span>What Worked &amp; Key Wins</span>
                </label>
                <textarea
                  value={winsText}
                  onChange={e => setWinsText(e.target.value)}
                  placeholder="Which routines held up cleanly? What obstacles did you handle well?"
                  rows={4}
                  className="w-full p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] focus:outline-none"
                />
              </div>

              <div className="flex flex-col gap-2">
                <label className="text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                  <AlertTriangle className="w-3.5 h-3.5 text-[var(--danger)]" />
                  <span>Bottlenecks &amp; Friction Encountered</span>
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {FRICTION_TAG_OPTIONS.map(tag => {
                    const isSelected = selectedFrictionTags.includes(tag);
                    return (
                      <button
                        key={tag}
                        type="button"
                        onClick={() => handleToggleFrictionTag(tag)}
                        className={`min-h-[44px] text-xs font-semibold px-3 rounded-xl border transition-colors ${
                          isSelected
                            ? 'bg-[var(--bg-raised)] border-[var(--danger)] text-[var(--danger)]'
                            : 'bg-[var(--bg-raised)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                        }`}
                      >
                        {tag}
                      </button>
                    );
                  })}
                </div>
                <input
                  type="text"
                  value={customTagInput}
                  onChange={e => setCustomTagInput(e.target.value)}
                  onKeyDown={handleAddCustomTag}
                  placeholder="Type custom #friction tag and press Enter..."
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--danger)] focus:outline-none"
                />
              </div>

              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-semibold text-[var(--text-muted)]">
                  What Conditions Created Friction? (System Feedback):
                </label>
                <textarea
                  value={frictionNotes}
                  onChange={e => setFrictionNotes(e.target.value)}
                  placeholder="Was the minimum small enough? Was the cue real? What should adjust next week?"
                  rows={3}
                  className="w-full p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] focus:outline-none"
                />
              </div>
            </div>
          )}

          {/* STEP 3: FORWARD COMMITMENTS */}
          {currentStep === 3 && (
            <div className="flex flex-col gap-4">
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                  <Target className="w-3.5 h-3.5 text-[var(--good)]" />
                  <span>Primary Focus Domain for Next Period</span>
                </label>
                <select
                  value={selectedDomainId}
                  onChange={e => setSelectedDomainId(e.target.value)}
                  className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
                >
                  <option value="">-- Select Priority Domain (Optional) --</option>
                  {(state.connectedDomains || []).map(d => (
                    <option key={d.id} value={d.id}>
                      {d.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                  <CheckCircle2 className="w-3.5 h-3.5 text-[var(--good)]" />
                  <span>1 to 3 Next-Week Adjustments &amp; Commitments</span>
                </label>
                <textarea
                  value={nextCommitments}
                  onChange={e => setNextCommitments(e.target.value)}
                  placeholder="1. Lower minimum action for low-energy days.&#10;2. Strength sessions on Mon/Wed/Fri.&#10;3. Screens away 45 minutes before sleep."
                  rows={4}
                  className="w-full p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] focus:outline-none"
                />
              </div>

              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-2">
                <label className="text-xs font-semibold text-[var(--text-primary)]">
                  Overall Energy &amp; System Fit Rating:
                </label>
                <div className="flex items-center gap-2 flex-wrap">
                  {[1, 2, 3, 4, 5].map(rating => (
                    <button
                      key={rating}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setVitalityRating(rating);
                      }}
                      className={`min-w-[44px] min-h-[44px] px-3 rounded-2xl font-semibold tabular-nums text-xs border transition-colors flex items-center justify-center ${
                        vitalityRating >= rating
                          ? 'bg-[var(--warn)] border-[var(--warn)] text-black'
                          : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      ★ {rating}
                    </button>
                  ))}
                </div>
                <span className="text-xs font-semibold text-[var(--text-muted)]">
                  {VITALITY_LABELS[vitalityRating]}
                </span>
              </div>
            </div>
          )}

          {/* STEP 4: SAVE & EXPORT */}
          {currentStep === 4 && (
            <div className="flex flex-col gap-4">
              <div className="p-4 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] flex items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <div className="w-12 h-12 rounded-2xl bg-[var(--warn)] text-black flex items-center justify-center shrink-0">
                    <Award className="w-6 h-6" />
                  </div>
                  <div>
                    <h4 className="text-sm font-semibold text-[var(--text-primary)]">
                      {periodType === 'monthly' ? 'Monthly Synthesis Complete' : 'Weekly Review Complete'}
                    </h4>
                    <p className="text-xs text-[var(--warn)] font-semibold tabular-nums">
                      +{periodType === 'monthly' ? 150 : 50} XP • +{periodType === 'monthly' ? 15 : 5} Coins
                    </p>
                  </div>
                </div>
              </div>

              <div className="p-4 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-3 text-xs tabular-nums">
                <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                  <span className="text-[var(--text-muted)]">Period Window</span>
                  <span className="font-mono font-semibold">{summary.startDate} → {summary.endDate}</span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                  <span className="text-[var(--text-muted)]">Focus Hours Logged</span>
                  <span className="font-mono font-semibold text-[var(--good)]">
                    {formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}
                  </span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                  <span className="text-[var(--text-muted)]">Habit Consistency Rate</span>
                  <span className="font-mono font-semibold text-[var(--warn)]">
                    {summary.habitConsistencyPercent}%
                  </span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                  <span className="text-[var(--text-muted)]">Tasks &amp; Goals Completed</span>
                  <span className="font-mono font-semibold text-[var(--info)]">
                    {summary.tasksCompletedCount} Tasks, {summary.goalsCompletedCount} Goals
                  </span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-[var(--text-muted)]">Vitality Rating</span>
                  <span className="font-semibold text-[var(--warn)]">
                    {'★'.repeat(vitalityRating)} ({vitalityRating}/5)
                  </span>
                </div>
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleCopyMarkdown}
                  className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--primary)] flex items-center justify-center gap-1.5 transition-colors"
                >
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy Markdown</span>
                </button>
                <button
                  type="button"
                  onClick={handleDownloadMarkdown}
                  className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--primary)] flex items-center justify-center gap-1.5 transition-colors"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>Download .md</span>
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Modal Footer Controls */}
        <div className="p-4 border-t border-[var(--border-subtle)] flex items-center justify-between bg-[var(--bg-raised)] gap-3">
          {currentStep > 1 ? (
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setCurrentStep(prev => (prev - 1) as WizardStep);
              }}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center gap-1.5 transition-colors"
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              <span>Back</span>
            </button>
          ) : (
            <div />
          )}

          {currentStep < 4 ? (
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setCurrentStep(prev => (prev + 1) as WizardStep);
              }}
              className="min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 transition-opacity"
            >
              <span>Next</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          ) : (
            <button
              type="button"
              onClick={handleCompleteReview}
              className="min-h-[44px] px-6 rounded-xl bg-[var(--warn)] text-black text-xs font-semibold hover:opacity-90 transition-opacity flex items-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>Save Review</span>
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
