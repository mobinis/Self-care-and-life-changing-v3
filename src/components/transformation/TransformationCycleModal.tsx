import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import {
  TransformationCycle,
  TransformationCycleDuration,
  CycleCompletionChoice,
  TransformationDomain
} from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  X,
  Sparkles,
  Calendar,
  CheckCircle2,
  Clock,
  Compass,
  ArrowRight,
  Flame,
  Award
} from 'lucide-react';
import { createInitialTransformationDomains } from '../../services/relationshipEngine';
import { DateUtils } from '../../utils/dateUtils';

interface TransformationCycleModalProps {
  isOpen: boolean;
  onClose: () => void;
  activeCycle?: TransformationCycle | null;
}

export const TransformationCycleModal: React.FC<TransformationCycleModalProps> = ({
  isOpen,
  onClose,
  activeCycle
}) => {
  const {
    state,
    addTransformationCycle,
    completeTransformationCycle,
    showToast
  } = useApp();

  const allDomains = state.connectedDomains && state.connectedDomains.length > 0
    ? state.connectedDomains
    : createInitialTransformationDomains();

  // Create Form State
  const [duration, setDuration] = useState<TransformationCycleDuration>(30);
  const [customDays, setCustomDays] = useState<number>(45);
  const [selectedDomainIds, setSelectedDomainIds] = useState<string[]>(
    allDomains.slice(0, 2).map(d => d.id)
  );
  const [startDate, setStartDate] = useState<string>(DateUtils.todayStr());
  const [reflectionNotes, setReflectionNotes] = useState<string>('');

  // Review Active Cycle State
  const [reviewChoice, setReviewChoice] = useState<CycleCompletionChoice>('continue');
  const [reviewReflection, setReviewReflection] = useState<string>('');

  if (!isOpen) return null;

  const toggleDomain = (id: string) => {
    soundManager.playChime('click');
    if (selectedDomainIds.includes(id)) {
      if (selectedDomainIds.length > 1) {
        setSelectedDomainIds(prev => prev.filter(x => x !== id));
      } else {
        showToast('Choose at least 1 focus domain');
      }
    } else {
      if (selectedDomainIds.length >= 4) {
        showToast('We recommend focusing on 1 to 3 domains for optimal consistency');
      }
      setSelectedDomainIds(prev => [...prev, id]);
    }
  };

  const handleStartCycle = (e: React.FormEvent) => {
    e.preventDefault();
    if (selectedDomainIds.length === 0) {
      showToast('Select at least one domain');
      return;
    }

    addTransformationCycle({
      domainIds: selectedDomainIds,
      cycleDuration: duration,
      customDays: duration === 'custom' ? customDays : undefined,
      startDate,
      endDate: '',
      status: 'active',
      weeklyActionIds: [],
      priorityGoalIds: [],
      reflectionNotes: reflectionNotes.trim()
    });

    onClose();
  };

  const handleCompleteReview = () => {
    if (!activeCycle) return;
    completeTransformationCycle(activeCycle.id, reviewChoice, reviewReflection.trim());
    onClose();
  };

  // Active Cycle calculations
  const totalDays = activeCycle
    ? activeCycle.cycleDuration === 'custom'
      ? activeCycle.customDays || 30
      : activeCycle.cycleDuration
    : 30;

  const startMs = activeCycle ? new Date(activeCycle.startDate).getTime() : Date.now();
  const elapsedDays = Math.max(0, Math.floor((Date.now() - startMs) / 86400000));
  const progressPercent = Math.min(100, Math.round((elapsedDays / totalDays) * 100));

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75">
      <div className="relative w-full max-w-lg max-h-[90vh] flex flex-col rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] text-[var(--text)] overflow-hidden">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[var(--line)] flex items-center justify-between gap-3 bg-[var(--surface)]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ember)] shrink-0">
              <Compass className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-medium text-[var(--text)]">
                {activeCycle ? 'Transformation Cycle Review' : 'Start Transformation Cycle'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                {activeCycle
                  ? 'Reflect without judgment — continue, adapt, or complete your sprint'
                  : 'Flexible 7, 30, 60 or 90-day intentional growth horizons'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            aria-label="Close transformation cycle modal"
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-4 sm:p-5 overflow-y-auto space-y-4 flex-1">
          {activeCycle ? (
            /* ACTIVE CYCLE REVIEW VIEW */
            <div className="space-y-4">
              <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-3">
                <div className="flex items-center justify-between tabular-nums">
                  <div>
                    <span className="text-xs font-mono text-[var(--cat-mind)] font-medium uppercase">
                      {activeCycle.cycleDuration}-Day Active Cycle
                    </span>
                    <h3 className="text-xs font-medium text-[var(--text)] mt-0.5">
                      Day {elapsedDays} of {totalDays}
                    </h3>
                  </div>
                  <span className="text-xs font-mono font-medium text-[var(--ok)]">
                    {progressPercent}% Elapsed
                  </span>
                </div>
                <div className="w-full h-2 rounded-full bg-[var(--surface)] border border-[var(--line)] overflow-hidden">
                  <div
                    className="h-full bg-[var(--ok)] transition-all duration-300"
                    style={{ width: `${progressPercent}%` }}
                  />
                </div>
              </div>

              {/* Chosen Domains */}
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-2">
                  Focus Domains
                </label>
                <div className="flex flex-wrap gap-2">
                  {activeCycle.domainIds.map(dId => {
                    const dom = allDomains.find(d => d.id === dId);
                    if (!dom) return null;
                    return (
                      <span
                        key={dId}
                        className="py-1 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
                      >
                        {dom.icon && <span>{dom.icon}</span>}
                        <span>{dom.name}</span>
                      </span>
                    );
                  })}
                </div>
              </div>

              {/* Completion / Adjustment Options */}
              <div className="space-y-2">
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block">
                  How would you like to proceed?
                </label>
                <div className="grid grid-cols-2 gap-2">
                  {[
                    { id: 'continue', label: 'Keep Going', desc: 'Maintain current cadence' },
                    { id: 'change', label: 'Change Focus', desc: 'Swap target domains' },
                    { id: 'pause', label: 'Gentle Pause', desc: 'Rest without penalty' },
                    { id: 'finish', label: 'Finish Cycle', desc: 'Complete cycle' },
                  ].map(opt => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setReviewChoice(opt.id as CycleCompletionChoice);
                      }}
                      aria-pressed={reviewChoice === opt.id}
                      className={`min-h-[44px] p-2.5 rounded-xl text-left border transition-colors ${
                        reviewChoice === opt.id
                          ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      <div className="text-xs font-medium">{opt.label}</div>
                      <div className={`text-[11px] mt-0.5 ${reviewChoice === opt.id ? 'opacity-80' : 'text-[var(--text-2)]'}`}>
                        {opt.desc}
                      </div>
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1">
                  Reflection Note (Optional)
                </label>
                <textarea
                  value={reviewReflection}
                  onChange={e => setReviewReflection(e.target.value)}
                  rows={2}
                  placeholder="What worked well during this stretch? What felt sustainable?"
                  className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--line-strong)] outline-hidden resize-none"
                />
              </div>

              <button
                type="button"
                onClick={handleCompleteReview}
                className="min-h-[44px] w-full py-2.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 flex items-center justify-center gap-1.5"
              >
                <Award className="w-4 h-4" />
                <span>Save Review</span>
              </button>
            </div>
          ) : (
            /* CREATE NEW CYCLE VIEW */
            <form onSubmit={handleStartCycle} className="space-y-4">
              {/* Duration Selector */}
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Cycle Duration (Planning Interval)
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 tabular-nums">
                  {[
                    { id: 7, label: '7-Day Sprint' },
                    { id: 30, label: '30 Days' },
                    { id: 60, label: '60 Days' },
                    { id: 90, label: '90-Day Horizon' },
                  ].map(item => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setDuration(item.id as TransformationCycleDuration)}
                      aria-pressed={duration === item.id}
                      className={`min-h-[44px] py-2 px-2 rounded-xl text-xs font-medium border transition-colors text-center ${
                        duration === item.id
                          ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Domain Picker */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Select 1 to 3 Focus Domains
                  </label>
                  <span className="text-xs text-[var(--cat-mind)] font-medium tabular-nums">
                    {selectedDomainIds.length} Selected
                  </span>
                </div>
                <div className="grid grid-cols-2 gap-1.5 max-h-48 overflow-y-auto p-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                  {allDomains.map(d => {
                    const isSelected = selectedDomainIds.includes(d.id);
                    return (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => toggleDomain(d.id)}
                        aria-pressed={isSelected}
                        className={`min-h-[44px] p-2 rounded-xl text-left border transition-colors flex items-center gap-2 ${
                          isSelected
                            ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                            : 'bg-[var(--surface)] border-transparent text-[var(--text-2)] hover:text-[var(--text)]'
                        }`}
                      >
                        {d.icon && <span className="text-base shrink-0">{d.icon}</span>}
                        <span className="text-xs font-medium truncate">{d.name}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Start Date */}
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1">
                  Start Date
                </label>
                <input
                  type="date"
                  value={startDate}
                  onChange={e => setStartDate(e.target.value)}
                  className="w-full min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)] focus:border-[var(--line-strong)] outline-hidden"
                />
              </div>

              {/* Vision / Intentions */}
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1">
                  Sprint Purpose / Key Intention
                </label>
                <textarea
                  value={reflectionNotes}
                  onChange={e => setReflectionNotes(e.target.value)}
                  rows={2}
                  placeholder="What is your main priority for this period? (e.g. Master sleep wind-down and posture resets)"
                  className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--line-strong)] outline-hidden resize-none"
                />
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-2.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 flex items-center justify-center gap-1.5"
              >
                <Sparkles className="w-4 h-4" />
                <span>Launch Transformation Cycle</span>
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
