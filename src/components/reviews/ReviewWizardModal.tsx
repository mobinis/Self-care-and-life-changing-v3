import React, { useState, useMemo } from 'react';
import {
  X,
  Sparkles,
  Calendar,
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
  ShieldCheck,
  Tag
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { ReviewPeriodType, PeriodReviewEntry } from '../../types';
import {
  aggregateReviewPeriodData,
  calculatePeriodDateRange,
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

export const ReviewWizardModal: React.FC<ReviewWizardModalProps> = ({
  isOpen,
  onClose,
  initialPeriodType = 'weekly'
}) => {
  const { state, savePeriodReview, showToast } = useApp();

  const [periodType, setPeriodType] = useState<ReviewPeriodType>(initialPeriodType);
  const [currentStep, setCurrentStep] = useState<WizardStep>(1);

  // Qualitative fields
  const [winsText, setWinsText] = useState('');
  const [selectedFrictionTags, setSelectedFrictionTags] = useState<string[]>([]);
  const [customTagInput, setCustomTagInput] = useState('');
  const [frictionNotes, setFrictionNotes] = useState('');
  const [nextCommitments, setNextCommitments] = useState('');
  const [vitalityRating, setVitalityRating] = useState<number>(4);
  const [selectedDomainId, setSelectedDomainId] = useState<string>('');

  // Generated Review Snapshot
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
    const saved = savePeriodReview({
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
    showToast('📋 Review copied as Markdown note!');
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
    showToast('💾 Markdown review downloaded!');
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-xl max-h-[90vh] flex flex-col rounded-3xl bg-[#141816] border border-[#384A41] text-[#F4F7F4] shadow-2xl overflow-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
        
        {/* Modal Header */}
        <div className="p-4 sm:p-5 border-b border-[#384A41]/60 flex items-center justify-between bg-[#1B211E]/80 light:bg-[#F4F7F2]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62] text-[#34D399] flex items-center justify-center text-lg shadow-xs light:bg-[#E8F3ED]">
              🪞
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-base font-black tracking-tight text-[#F4F7F4] light:text-[#1C221E]">
                  {periodType === 'monthly' ? 'Monthly Synthesis' : 'Weekly Reflection'}
                </h3>
                <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#2A5643] text-[#34D399] light:bg-[#E8F3ED] light:text-[#2D6A4F]">
                  Step {currentStep} of 4
                </span>
              </div>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                {summary.startDate} to {summary.endDate} ({periodType === 'weekly' ? '7 Days' : '30 Days'})
              </p>
            </div>
          </div>

          <button
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="p-2 rounded-xl text-[#859A90] hover:text-[#F4F7F4] hover:bg-[#242D29] transition-colors light:text-[#5C655E] light:hover:bg-[#E5E3DA]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Step Progress Indicators */}
        <div className="grid grid-cols-4 gap-1 px-4 py-2 bg-[#121514] border-b border-[#384A41]/40 light:bg-[#EFECE6]">
          {[
            { step: 1, label: 'Execution' },
            { step: 2, label: 'Reflection' },
            { step: 3, label: 'Commitments' },
            { step: 4, label: 'Seal & Earn' }
          ].map(s => (
            <div
              key={s.step}
              className={`flex items-center gap-1.5 py-1 px-2 rounded-lg text-[10px] font-bold transition-all ${
                currentStep === s.step
                  ? 'bg-[#3D7D62] text-white'
                  : currentStep > s.step
                  ? 'text-[#34D399] bg-[#3D7D62]/10'
                  : 'text-[#859A90] opacity-60'
              }`}
            >
              <span className="w-3.5 h-3.5 rounded-full bg-black/30 flex items-center justify-center text-[9px]">
                {currentStep > s.step ? '✓' : s.step}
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
              {/* Period Selector Toggle */}
              <div className="flex items-center justify-between p-2 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-[#F4F7F2] light:border-[#E5E3DA]">
                <span className="text-xs font-bold text-[#859A90] px-2 light:text-[#5C655E]">
                  Review Cadence:
                </span>
                <div className="flex gap-1">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setPeriodType('weekly');
                    }}
                    className={`py-1.5 px-3 rounded-xl text-xs font-bold transition-all ${
                      periodType === 'weekly'
                        ? 'bg-[#3D7D62] text-white shadow-xs'
                        : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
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
                    className={`py-1.5 px-3 rounded-xl text-xs font-bold transition-all ${
                      periodType === 'monthly'
                        ? 'bg-[#3D7D62] text-white shadow-xs'
                        : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
                    }`}
                  >
                    Last 30 Days (Monthly)
                  </button>
                </div>
              </div>

              {/* Execution Snapshot Grid */}
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {/* 1. Deep Focus Time */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Deep Focus</span>
                    <Clock className="w-3.5 h-3.5 text-[#34D399]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    {summary.focusCompletionRate}% of {formatMinutesToHoursMinutes(summary.focusMinutesPlanned)} planned
                  </span>
                </div>

                {/* 2. Habit Consistency */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Habit Consistency</span>
                    <Flame className="w-3.5 h-3.5 text-[#E5A93C]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {summary.habitConsistencyPercent}%
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    Best streak: {summary.bestHabitStreak} days
                  </span>
                </div>

                {/* 3. Tasks & Goals Done */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Completed Work</span>
                    <CheckCircle2 className="w-3.5 h-3.5 text-[#60A5FA]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {summary.tasksCompletedCount} Tasks
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    {summary.goalsCompletedCount} goals completed
                  </span>
                </div>

                {/* 4. Physical Training */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Workouts</span>
                    <Dumbbell className="w-3.5 h-3.5 text-[#F472B6]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {summary.workoutSessionsCount} Sessions
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    {summary.workoutVolumeKg ? `${summary.workoutVolumeKg} kg volume` : 'Bodyweight & skills'}
                  </span>
                </div>

                {/* 5. Reading & Knowledge */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Reading</span>
                    <BookOpen className="w-3.5 h-3.5 text-[#A78BFA]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {summary.readingPagesCount} Pages
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    Wisdom & mastery sessions
                  </span>
                </div>

                {/* 6. Mood Climate */}
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase font-bold text-[#859A90] tracking-wider">Avg Mood</span>
                    <Smile className="w-3.5 h-3.5 text-[#34D399]" />
                  </div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {summary.averageMoodScore.toFixed(1)} / 4.0
                  </div>
                  <span className="text-[10px] text-[#859A90]">
                    {summary.intentionalScreenTimePercent}% intentional screen
                  </span>
                </div>
              </div>

              {/* Transformation Domain Progress List */}
              {summary.domainMilestonesHit.length > 0 && (
                <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-2 light:bg-white light:border-[#E5E3DA]">
                  <h4 className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                    <Target className="w-3.5 h-3.5 text-[#34D399]" />
                    <span>Domain Milestones Achieved This Period</span>
                  </h4>
                  <div className="flex flex-wrap gap-2">
                    {summary.domainMilestonesHit.map(d => (
                      <span
                        key={d.domainKey}
                        className="text-[11px] font-bold px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
                      >
                        {d.domainName}: <strong className="text-[#34D399] font-mono">{d.count}</strong>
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
              {/* Wins */}
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-[#E5A93C]" />
                  <span>Wins, Breakthroughs & What Worked</span>
                </label>
                <textarea
                  value={winsText}
                  onChange={e => setWinsText(e.target.value)}
                  placeholder="What routines went well? What obstacles did you overcome? What progress brought you momentum?..."
                  rows={4}
                  className="w-full p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              {/* Friction Tags */}
              <div className="flex flex-col gap-2">
                <label className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <AlertTriangle className="w-3.5 h-3.5 text-[#EF4444]" />
                  <span>Bottlenecks & Friction Encountered (Select all that apply)</span>
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {FRICTION_TAG_OPTIONS.map(tag => {
                    const isSelected = selectedFrictionTags.includes(tag);
                    return (
                      <button
                        key={tag}
                        type="button"
                        onClick={() => handleToggleFrictionTag(tag)}
                        className={`text-xs font-bold px-2.5 py-1 rounded-xl transition-all ${
                          isSelected
                            ? 'bg-[#EF4444]/20 border border-[#EF4444] text-[#FCA5A5]'
                            : 'bg-[#1B211E] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#EFECE6] light:border-[#E5E3DA]'
                        }`}
                      >
                        {tag}
                      </button>
                    );
                  })}
                </div>
                {/* Custom tag input */}
                <input
                  type="text"
                  value={customTagInput}
                  onChange={e => setCustomTagInput(e.target.value)}
                  onKeyDown={handleAddCustomTag}
                  placeholder="Type custom #friction tag and press Enter..."
                  className="p-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#EF4444] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              {/* Friction Notes */}
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-bold text-[#859A90] light:text-[#5C655E]">
                  Friction Root Cause & Drift Analysis:
                </label>
                <textarea
                  value={frictionNotes}
                  onChange={e => setFrictionNotes(e.target.value)}
                  placeholder="Where did friction occur? What triggered distractions or fatigue? How can you protect against this next week?..."
                  rows={3}
                  className="w-full p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>
            </div>
          )}

          {/* STEP 3: FORWARD COMMITMENTS */}
          {currentStep === 3 && (
            <div className="flex flex-col gap-4">
              {/* Focus Transformation Domain */}
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <Target className="w-3.5 h-3.5 text-[#34D399]" />
                  <span>Primary Focus Domain for Next Period</span>
                </label>
                <select
                  value={selectedDomainId}
                  onChange={e => setSelectedDomainId(e.target.value)}
                  className="w-full p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs font-bold text-[#F4F7F4] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <option value="">-- Select Priority Domain (Optional) --</option>
                  {(state.connectedDomains || []).map(d => (
                    <option key={d.id} value={d.id}>
                      {d.icon} {d.name}
                    </option>
                  ))}
                </select>
              </div>

              {/* Next Commitments */}
              <div className="flex flex-col gap-1.5">
                <label className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <CheckCircle2 className="w-3.5 h-3.5 text-[#34D399]" />
                  <span>1 to 3 Non-Negotiable Commitments</span>
                </label>
                <textarea
                  value={nextCommitments}
                  onChange={e => setNextCommitments(e.target.value)}
                  placeholder="1. Finish Milestone 7 core release.&#10;2. Calisthenics strength sessions on Mon/Wed/Fri.&#10;3. Zero screens 45 minutes before bedtime."
                  rows={4}
                  className="w-full p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              {/* Period Vitality & Energy Rating */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-2 light:bg-white light:border-[#E5E3DA]">
                <label className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                  Overall Period Vitality & Self-Trust Rating:
                </label>
                <div className="flex items-center gap-2">
                  {[1, 2, 3, 4, 5].map(rating => (
                    <button
                      key={rating}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setVitalityRating(rating);
                      }}
                      className={`w-10 h-10 rounded-2xl font-bold text-sm transition-all flex items-center justify-center ${
                        vitalityRating >= rating
                          ? 'bg-[#E5A93C] text-[#121413] shadow-md shadow-[#E5A93C]/30 scale-105'
                          : 'bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#EFECE6] light:border-[#E5E3DA]'
                      }`}
                    >
                      ★ {rating}
                    </button>
                  ))}
                  <span className="text-xs font-bold text-[#859A90] ml-2">
                    {vitalityRating === 5 && '🌟 Unstoppable Harmony'}
                    {vitalityRating === 4 && '✨ Strong Consistency'}
                    {vitalityRating === 3 && '⚖️ Steady & Grounded'}
                    {vitalityRating === 2 && '🌧️ Low Energy / High Resistance'}
                    {vitalityRating === 1 && '🥀 Heavy Fatigue'}
                  </span>
                </div>
              </div>
            </div>
          )}

          {/* STEP 4: SEAL & EARN REWARDS */}
          {currentStep === 4 && (
            <div className="flex flex-col gap-4">
              {/* Reward Card */}
              <div className="p-4 rounded-2xl bg-gradient-to-br from-[#2E2308] to-[#1B211E] border border-[#E5A93C] flex items-center justify-between shadow-lg">
                <div className="flex items-center gap-3">
                  <div className="w-12 h-12 rounded-2xl bg-[#E5A93C] text-[#121413] flex items-center justify-center text-2xl font-black shadow-md">
                    👑
                  </div>
                  <div>
                    <h4 className="text-sm font-black text-[#F4F7F4]">
                      {periodType === 'monthly' ? 'Monthly Grand Synthesis Bonus' : 'Weekly Keystone Review Bonus'}
                    </h4>
                    <p className="text-xs text-[#E5A93C] font-bold">
                      +{periodType === 'monthly' ? 150 : 50} XP • +{periodType === 'monthly' ? 15 : 5} Vault Coins
                    </p>
                  </div>
                </div>
                <span className="text-[11px] font-bold px-2.5 py-1 rounded-xl bg-[#E5A93C]/20 border border-[#E5A93C] text-[#E5A93C]">
                  Guaranteed
                </span>
              </div>

              {/* Review Summary Highlights */}
              <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 text-xs light:bg-white light:border-[#E5E3DA]">
                <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
                  <span className="text-[#859A90]">Period Window</span>
                  <span className="font-mono font-bold">{summary.startDate} → {summary.endDate}</span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
                  <span className="text-[#859A90]">Focus Hours Logged</span>
                  <span className="font-mono font-bold text-[#34D399]">{formatMinutesToHoursMinutes(summary.focusMinutesCompleted)}</span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
                  <span className="text-[#859A90]">Habit Consistency Rate</span>
                  <span className="font-mono font-bold text-[#E5A93C]">{summary.habitConsistencyPercent}%</span>
                </div>
                <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
                  <span className="text-[#859A90]">Tasks & Goals Completed</span>
                  <span className="font-mono font-bold text-[#60A5FA]">{summary.tasksCompletedCount} Tasks, {summary.goalsCompletedCount} Goals</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-[#859A90]">Vitality Rating</span>
                  <span className="font-bold text-[#E5A93C]">{'★'.repeat(vitalityRating)} ({vitalityRating}/5)</span>
                </div>
              </div>

              {/* Export Options */}
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleCopyMarkdown}
                  className="flex-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center justify-center gap-1.5 transition-all light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy Markdown</span>
                </button>
                <button
                  type="button"
                  onClick={handleDownloadMarkdown}
                  className="flex-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center justify-center gap-1.5 transition-all light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>Download .md</span>
                </button>
              </div>
            </div>
          )}

        </div>

        {/* Modal Footer Controls */}
        <div className="p-4 border-t border-[#384A41]/60 flex items-center justify-between bg-[#1B211E]/80 light:bg-[#F4F7F2]">
          {currentStep > 1 ? (
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setCurrentStep(prev => (prev - 1) as WizardStep);
              }}
              className="py-2 px-3.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#5C655E]"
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
              className="py-2.5 px-5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] flex items-center gap-1.5 shadow-md transition-all active:scale-95"
            >
              <span>Next</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          ) : (
            <button
              type="button"
              onClick={handleCompleteReview}
              className="py-2.5 px-6 rounded-xl bg-gradient-to-r from-[#E5A93C] to-[#F59E0B] text-[#121413] text-xs font-black shadow-lg shadow-[#E5A93C]/30 hover:scale-105 active:scale-95 transition-all flex items-center gap-2"
            >
              <Sparkles className="w-4 h-4" />
              <span>Seal Review & Claim Rewards</span>
            </button>
          )}
        </div>

      </div>
    </div>
  );
};
