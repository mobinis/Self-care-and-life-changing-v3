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
  const [startDate, setStartDate] = useState<string>(new Date().toISOString().split('T')[0]);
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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-md animate-fade-in">
      <div className="relative w-full max-w-lg max-h-[90vh] flex flex-col rounded-3xl bg-[#18201B]/95 border border-[#384A41] shadow-2xl text-[#F4F7F4] overflow-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#384A41]/60 flex items-center justify-between gap-3 bg-gradient-to-r from-[#242D29]/60 to-[#1B211E]/80">
          <div className="flex items-center gap-2.5">
            <span className="text-2xl p-2 rounded-2xl bg-[#25322B] border border-[#3D7D62]/40 shadow-xs">
              🌟
            </span>
            <div>
              <h2 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E]">
                {activeCycle ? 'Transformation Cycle Review' : 'Start Transformation Cycle'}
              </h2>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                {activeCycle
                  ? 'Reflect without judgment — continue, adapt, or complete your sprint'
                  : 'Flexible 7, 30, 60 or 90-day intentional growth horizons (Zero punishment)'}
              </p>
            </div>
          </div>
          <button
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="w-9 h-9 rounded-2xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center transition-all hover:scale-105 active:scale-95"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-4 sm:p-5 overflow-y-auto space-y-4 flex-1">
          {activeCycle ? (
            /* ACTIVE CYCLE REVIEW VIEW */
            <div className="space-y-4">
              <div className="p-4 rounded-2xl bg-[#1B2420] border border-[#384A41] space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <span className="text-[10px] font-mono text-[#06B6D4] font-bold uppercase">
                      {activeCycle.cycleDuration}-Day Active Cycle
                    </span>
                    <h3 className="text-xs font-bold text-white mt-0.5">
                      Day {elapsedDays} of {totalDays}
                    </h3>
                  </div>
                  <span className="text-xs font-mono font-bold text-[#10B981]">
                    {progressPercent}% Elapsed
                  </span>
                </div>
                <div className="w-full h-2 rounded-full bg-[#121614] overflow-hidden">
                  <div
                    className="h-full bg-gradient-to-r from-[#06B6D4] to-[#10B981] transition-all duration-300"
                    style={{ width: `${progressPercent}%` }}
                  />
                </div>
              </div>

              {/* Chosen Domains */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-2">
                  Focus Domains
                </label>
                <div className="flex flex-wrap gap-2">
                  {activeCycle.domainIds.map(dId => {
                    const dom = allDomains.find(d => d.id === dId);
                    if (!dom) return null;
                    return (
                      <span
                        key={dId}
                        className="py-1 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#F4F7F4] flex items-center gap-1.5"
                      >
                        <span>{dom.icon}</span>
                        <span>{dom.name}</span>
                      </span>
                    );
                  })}
                </div>
              </div>

              {/* Completion / Adjustment Options (Section 5.3: continue, change, pause, finish) */}
              <div className="space-y-2">
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block">
                  How would you like to proceed?
                </label>
                <div className="grid grid-cols-2 gap-2">
                  {[
                    { id: 'continue', label: 'Keep Going', desc: 'Maintain current cadence' },
                    { id: 'change', label: 'Change Focus', desc: 'Swap target domains' },
                    { id: 'pause', label: 'Gentle Pause', desc: 'Rest without penalty' },
                    { id: 'finish', label: 'Finish Cycle', desc: 'Claim reward & conclude' },
                  ].map(opt => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setReviewChoice(opt.id as CycleCompletionChoice);
                      }}
                      className={`p-2.5 rounded-2xl text-left border transition-all ${
                        reviewChoice === opt.id
                          ? 'bg-[#3D7D62]/30 border-[#3D7D62] text-white shadow-xs'
                          : 'bg-[#121614] border-[#384A41] text-[#859A90] hover:text-[#F4F7F4]'
                      }`}
                    >
                      <div className="text-xs font-bold text-[#F4F7F4]">{opt.label}</div>
                      <div className="text-[10px] text-[#859A90] mt-0.5">{opt.desc}</div>
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Reflection Note (Optional)
                </label>
                <textarea
                  value={reviewReflection}
                  onChange={e => setReviewReflection(e.target.value)}
                  rows={2}
                  placeholder="What worked well during this stretch? What felt sustainable?"
                  className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden resize-none"
                />
              </div>

              <button
                onClick={handleCompleteReview}
                className="w-full py-2.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-98 flex items-center justify-center gap-1.5"
              >
                <Award className="w-4 h-4" />
                <span>Save Review (+50 XP, +10 🪙)</span>
              </button>
            </div>
          ) : (
            /* CREATE NEW CYCLE VIEW */
            <form onSubmit={handleStartCycle} className="space-y-4">
              {/* Duration Selector */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Cycle Duration (Planning Interval)
                </label>
                <div className="grid grid-cols-4 gap-2">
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
                      className={`py-2 px-1 rounded-xl text-xs font-bold border transition-all text-center ${
                        duration === item.id
                          ? 'bg-[#3D7D62] border-[#3D7D62] text-white shadow-xs'
                          : 'bg-[#121614] border-[#384A41] text-[#859A90] hover:text-white'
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
                  <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider">
                    Select 1 to 3 Focus Domains
                  </label>
                  <span className="text-[10px] text-[#06B6D4] font-bold">
                    {selectedDomainIds.length} Selected
                  </span>
                </div>
                <div className="grid grid-cols-2 gap-1.5 max-h-48 overflow-y-auto p-1 rounded-2xl bg-[#121614] border border-[#384A41]/50">
                  {allDomains.map(d => {
                    const isSelected = selectedDomainIds.includes(d.id);
                    return (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => toggleDomain(d.id)}
                        className={`p-2 rounded-xl text-left border transition-all flex items-center gap-2 ${
                          isSelected
                            ? 'bg-[#25322B] border-[#3D7D62] text-white'
                            : 'bg-[#18201B]/50 border-transparent text-[#859A90] hover:text-white'
                        }`}
                      >
                        <span className="text-base shrink-0">{d.icon}</span>
                        <span className="text-xs font-bold truncate">{d.name}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Start Date */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Start Date
                </label>
                <input
                  type="date"
                  value={startDate}
                  onChange={e => setStartDate(e.target.value)}
                  className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden"
                />
              </div>

              {/* Vision / Intentions */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Sprint Purpose / Key Intention
                </label>
                <textarea
                  value={reflectionNotes}
                  onChange={e => setReflectionNotes(e.target.value)}
                  rows={2}
                  placeholder="What is your main priority for this period? (e.g. Master sleep wind-down and posture resets)"
                  className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden resize-none"
                />
              </div>

              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-98 flex items-center justify-center gap-1.5"
              >
                <Sparkles className="w-4 h-4 text-[#FDE68A]" />
                <span>Launch Transformation Cycle (+30 XP)</span>
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
