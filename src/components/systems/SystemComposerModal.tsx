import React, { useState } from 'react';
import type { LifeSystem, SystemPriority, SystemActionLevel } from '../../types/systems';
import type { NodeItem } from '../../types';
import { X, ChevronDown, ChevronUp, Sparkles, Check, HelpCircle } from 'lucide-react';

interface SystemComposerModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSave: (systemData: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => void;
  initialSystem?: LifeSystem | null;
  nodes: NodeItem[];
}

export const SystemComposerModal: React.FC<SystemComposerModalProps> = ({
  isOpen,
  onClose,
  onSave,
  initialSystem,
  nodes,
}) => {
  // Primary progressive disclosure fields
  const [name, setName] = useState(initialSystem?.name || '');
  const [icon, setIcon] = useState(initialSystem?.icon || '⚙️');
  const [pillarId, setPillarId] = useState<string | null>(initialSystem?.pillarId || null);
  const [purpose, setPurpose] = useState(initialSystem?.purpose || '');
  const [whyItMatters, setWhyItMatters] = useState(initialSystem?.whyItMatters || '');
  const [trigger, setTrigger] = useState(initialSystem?.trigger || '');
  const [recoveryAction, setRecoveryAction] = useState(initialSystem?.recoveryAction || '');

  // Minimum action
  const [minTitle, setMinTitle] = useState(initialSystem?.minimum.title || '');
  const [minDesc, setMinDesc] = useState(initialSystem?.minimum.description || '');

  // Standard action
  const [stdTitle, setStdTitle] = useState(initialSystem?.standard.title || '');
  const [stdDesc, setStdDesc] = useState(initialSystem?.standard.description || '');

  // More options fold (secondary)
  const [showMoreOptions, setShowMoreOptions] = useState(false);
  const [stretchTitle, setStretchTitle] = useState(initialSystem?.stretch?.title || '');
  const [stretchDesc, setStretchDesc] = useState(initialSystem?.stretch?.description || '');
  const [selectedPracticeIds, setSelectedPracticeIds] = useState<string[]>(
    initialSystem?.practiceIds || []
  );
  const [preferredTime, setPreferredTime] = useState<'morning' | 'afternoon' | 'evening' | 'anytime'>(
    initialSystem?.preferredTime || 'anytime'
  );
  const [activeWeekdays, setActiveWeekdays] = useState<number[]>(
    initialSystem?.activeWeekdays || [0, 1, 2, 3, 4, 5, 6]
  );
  const [reviewCadence, setReviewCadence] = useState<'weekly' | 'monthly'>(
    initialSystem?.reviewCadence || 'weekly'
  );
  const [priority, setPriority] = useState<SystemPriority>(
    initialSystem?.priority || 'normal'
  );
  const [isVisibleToday, setIsVisibleToday] = useState(
    initialSystem?.isVisibleToday ?? true
  );

  const [errors, setErrors] = useState<Record<string, string>>({});

  if (!isOpen) return null;

  // Filter root pillars for category selector
  const rootPillars = nodes.filter(n => n.p === '0');
  // Available habit/skill practices to link
  const availablePractices = nodes.filter(n => n.p !== '0');

  const toggleWeekday = (day: number) => {
    setActiveWeekdays(prev =>
      prev.includes(day) ? prev.filter(d => d !== day) : [...prev, day].sort((a, b) => a - b)
    );
  };

  const togglePractice = (practiceId: string) => {
    setSelectedPracticeIds(prev =>
      prev.includes(practiceId)
        ? prev.filter(id => id !== practiceId)
        : [...prev, practiceId]
    );
  };

  const validate = (): boolean => {
    const newErrors: Record<string, string> = {};
    if (!name.trim()) newErrors.name = 'System name is required';
    if (!minTitle.trim()) newErrors.minTitle = 'Minimum action title is required';
    if (!stdTitle.trim()) newErrors.stdTitle = 'Standard action title is required';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;

    const minimum: SystemActionLevel = {
      level: 'minimum',
      title: minTitle.trim(),
      description: minDesc.trim(),
      kind: 'check',
      linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : undefined,
    };

    const standard: SystemActionLevel = {
      level: 'standard',
      title: stdTitle.trim(),
      description: stdDesc.trim(),
      kind: 'check',
      linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : undefined,
    };

    const stretch: SystemActionLevel | undefined = stretchTitle.trim()
      ? {
          level: 'stretch',
          title: stretchTitle.trim(),
          description: stretchDesc.trim(),
          kind: 'check',
          linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : undefined,
        }
      : undefined;

    onSave({
      name: name.trim(),
      icon: icon || '⚙️',
      purpose: purpose.trim(),
      whyItMatters: whyItMatters.trim() || undefined,
      domainId: initialSystem?.domainId || null,
      pillarId: pillarId || null,
      practiceIds: selectedPracticeIds,
      linkedGoalIds: initialSystem?.linkedGoalIds || [],
      linkedTargetIds: initialSystem?.linkedTargetIds || [],
      linkedRoutineIds: initialSystem?.linkedRoutineIds || [],
      linkedReminderIds: initialSystem?.linkedReminderIds || [],
      linkedTimeBlockIds: initialSystem?.linkedTimeBlockIds || [],
      minimum,
      standard,
      stretch,
      trigger: trigger.trim() || undefined,
      preferredTime,
      activeWeekdays,
      recoveryAction: recoveryAction.trim() || undefined,
      recoveryWindowMinutes: initialSystem?.recoveryWindowMinutes || 15,
      reviewCadence,
      priority,
      status: initialSystem?.status || 'active',
      isVisibleToday,
    });

    onClose();
  };

  const weekdayLabels = [
    { label: 'Sun', value: 0 },
    { label: 'Mon', value: 1 },
    { label: 'Tue', value: 2 },
    { label: 'Wed', value: 3 },
    { label: 'Thu', value: 4 },
    { label: 'Fri', value: 5 },
    { label: 'Sat', value: 6 },
  ];

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/70 backdrop-blur-sm p-0 sm:p-4 overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="system-composer-title"
    >
      <div className="relative w-full max-w-lg rounded-t-3xl sm:rounded-3xl border border-stone-800 bg-[#161a17] p-6 shadow-2xl max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between pb-4 border-b border-stone-800 shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-2xl bg-emerald-950/80 text-xl border border-emerald-800/50">
              {icon || '⚙️'}
            </div>
            <div>
              <h2 id="system-composer-title" className="text-lg font-bold text-stone-100">
                {initialSystem ? 'Edit Life System' : 'Create Life System'}
              </h2>
              <p className="text-xs text-stone-400">
                Design a repeatable method to make progress effortless.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex h-10 w-10 items-center justify-center rounded-2xl bg-stone-800/80 text-stone-400 hover:text-white transition-colors"
            aria-label="Close dialog"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Scrollable Form Content */}
        <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto pt-4 space-y-4 pr-1">
          {/* System Name & Icon */}
          <div className="grid grid-cols-[56px_1fr] gap-3">
            <div>
              <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                Icon
              </label>
              <input
                type="text"
                value={icon}
                onChange={e => setIcon(e.target.value.slice(0, 4))}
                className="w-full h-11 text-center text-xl rounded-2xl bg-stone-900 border border-stone-800 text-stone-100 focus:border-emerald-500 focus:outline-none"
                placeholder="⚙️"
              />
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                System Name <span className="text-rose-400">*</span>
              </label>
              <input
                type="text"
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="e.g. Daily Movement & Mobility"
                className={`w-full h-11 px-3.5 rounded-2xl bg-stone-900 border text-sm text-stone-100 placeholder-stone-500 focus:outline-none ${
                  errors.name ? 'border-rose-500' : 'border-stone-800 focus:border-emerald-500'
                }`}
              />
              {errors.name && <p className="text-[11px] text-rose-400 mt-1">{errors.name}</p>}
            </div>
          </div>

          {/* Life Area / Pillar */}
          {rootPillars.length > 0 && (
            <div>
              <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                Life Area / Pillar
              </label>
              <div className="flex flex-wrap gap-2">
                {rootPillars.map(p => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => setPillarId(pillarId === p.id ? null : p.id)}
                    className={`flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold border transition-all ${
                      pillarId === p.id
                        ? 'bg-emerald-950/80 border-emerald-500 text-emerald-300'
                        : 'bg-stone-900/80 border-stone-800 text-stone-400 hover:text-stone-200'
                    }`}
                  >
                    <span>{p.e}</span>
                    <span>{p.n}</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Purpose */}
          <div>
            <label className="block text-[11px] font-semibold text-stone-400 mb-1">
              Purpose / Intention
            </label>
            <input
              type="text"
              value={purpose}
              onChange={e => setPurpose(e.target.value)}
              placeholder="e.g. Build vitality and stamina through gentle daily motion"
              className="w-full h-11 px-3.5 rounded-2xl bg-stone-900 border border-stone-800 text-sm text-stone-100 placeholder-stone-500 focus:border-emerald-500 focus:outline-none"
            />
          </div>

          {/* Section: Action Levels */}
          <div className="rounded-2xl border border-stone-800/80 bg-stone-900/40 p-4 space-y-3.5">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-emerald-400" />
              <h3 className="text-xs font-bold uppercase tracking-wider text-stone-300">
                Action Spectrum (Smallest to Standard)
              </h3>
            </div>

            {/* Minimum Action (The Core Invariant) */}
            <div className="rounded-xl border border-emerald-900/40 bg-[#131b14] p-3 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-emerald-400">
                  1. Minimum (Smallest useful version) <span className="text-rose-400">*</span>
                </span>
                <span className="text-[10px] text-emerald-400/80 bg-emerald-950 px-2 py-0.5 rounded-md border border-emerald-800/40">
                  Keeps momentum alive
                </span>
              </div>
              <input
                type="text"
                value={minTitle}
                onChange={e => setMinTitle(e.target.value)}
                placeholder="e.g. 2 minutes of gentle mobility"
                className={`w-full h-10 px-3 rounded-xl bg-stone-900 border text-xs text-stone-100 placeholder-stone-500 focus:outline-none ${
                  errors.minTitle ? 'border-rose-500' : 'border-stone-800 focus:border-emerald-500'
                }`}
              />
              <input
                type="text"
                value={minDesc}
                onChange={e => setMinDesc(e.target.value)}
                placeholder="Optional description (e.g. Dynamic arm & neck circles before breakfast)"
                className="w-full h-8 px-3 rounded-lg bg-stone-900/70 border border-stone-800/80 text-[11px] text-stone-300 placeholder-stone-600 focus:border-emerald-500 focus:outline-none"
              />
            </div>

            {/* Standard Action */}
            <div className="rounded-xl border border-stone-800 bg-[#161a17] p-3 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-stone-200">
                  2. Standard (Normal version) <span className="text-rose-400">*</span>
                </span>
                <span className="text-[10px] text-stone-400 bg-stone-800 px-2 py-0.5 rounded-md">
                  Normal energy
                </span>
              </div>
              <input
                type="text"
                value={stdTitle}
                onChange={e => setStdTitle(e.target.value)}
                placeholder="e.g. 15-minute focused brisk walk or circuit"
                className={`w-full h-10 px-3 rounded-xl bg-stone-900 border text-xs text-stone-100 placeholder-stone-500 focus:outline-none ${
                  errors.stdTitle ? 'border-rose-500' : 'border-stone-800 focus:border-emerald-500'
                }`}
              />
              <input
                type="text"
                value={stdDesc}
                onChange={e => setStdDesc(e.target.value)}
                placeholder="Optional details for standard execution"
                className="w-full h-8 px-3 rounded-lg bg-stone-900/70 border border-stone-800/80 text-[11px] text-stone-300 placeholder-stone-600 focus:border-emerald-500 focus:outline-none"
              />
            </div>
          </div>

          {/* Trigger & Recovery */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                Trigger / Anchor Cue
              </label>
              <input
                type="text"
                value={trigger}
                onChange={e => setTrigger(e.target.value)}
                placeholder="e.g. Right after morning tea"
                className="w-full h-10 px-3 rounded-xl bg-stone-900 border border-stone-800 text-xs text-stone-100 placeholder-stone-500 focus:border-emerald-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                Recovery Action
              </label>
              <input
                type="text"
                value={recoveryAction}
                onChange={e => setRecoveryAction(e.target.value)}
                placeholder="e.g. 60s breathing before bed"
                className="w-full h-10 px-3 rounded-xl bg-stone-900 border border-stone-800 text-xs text-stone-100 placeholder-stone-500 focus:border-emerald-500 focus:outline-none"
              />
            </div>
          </div>

          {/* More Options Fold */}
          <div className="pt-2">
            <button
              type="button"
              onClick={() => setShowMoreOptions(prev => !prev)}
              className="flex items-center justify-between w-full rounded-2xl bg-stone-900/70 border border-stone-800 px-4 py-2.5 text-xs font-semibold text-stone-300 hover:text-white transition-colors"
            >
              <span>{showMoreOptions ? 'Hide advanced options' : 'More options (Stretch, practices, schedule)'}</span>
              {showMoreOptions ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
            </button>

            {showMoreOptions && (
              <div className="mt-3 space-y-4 rounded-2xl border border-stone-800/80 bg-stone-900/30 p-4">
                {/* Stretch Action */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-amber-400">
                      Stretch Action (Optional high-energy version)
                    </span>
                  </div>
                  <input
                    type="text"
                    value={stretchTitle}
                    onChange={e => setStretchTitle(e.target.value)}
                    placeholder="e.g. 30-minute workout or trail run"
                    className="w-full h-10 px-3 rounded-xl bg-stone-900 border border-stone-800 text-xs text-stone-100 placeholder-stone-500 focus:border-amber-500 focus:outline-none"
                  />
                  <input
                    type="text"
                    value={stretchDesc}
                    onChange={e => setStretchDesc(e.target.value)}
                    placeholder="Optional details for stretch version"
                    className="w-full h-8 px-3 rounded-lg bg-stone-900/70 border border-stone-800/80 text-[11px] text-stone-300 placeholder-stone-600 focus:border-amber-500 focus:outline-none"
                  />
                </div>

                {/* Link Existing Practices */}
                {availablePractices.length > 0 && (
                  <div>
                    <label className="block text-[11px] font-semibold text-stone-400 mb-1.5">
                      Link Existing Practices (for seamless completion via state.ev)
                    </label>
                    <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto pr-1">
                      {availablePractices.map(practice => {
                        const isSelected = selectedPracticeIds.includes(practice.id);
                        return (
                          <button
                            key={practice.id}
                            type="button"
                            onClick={() => togglePractice(practice.id)}
                            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs border transition-all ${
                              isSelected
                                ? 'bg-emerald-950 border-emerald-500 text-emerald-300'
                                : 'bg-stone-900 border-stone-800 text-stone-400 hover:text-stone-300'
                            }`}
                          >
                            <span>{practice.e}</span>
                            <span>{practice.n}</span>
                            {isSelected && <Check className="h-3 w-3 text-emerald-400 ml-0.5" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Preferred Time & Priority */}
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                      Preferred Time
                    </label>
                    <select
                      value={preferredTime}
                      onChange={e => setPreferredTime(e.target.value as any)}
                      className="w-full h-10 px-3 rounded-xl bg-stone-900 border border-stone-800 text-xs text-stone-100 focus:border-emerald-500 focus:outline-none"
                    >
                      <option value="morning">Morning</option>
                      <option value="afternoon">Afternoon</option>
                      <option value="evening">Evening</option>
                      <option value="anytime">Anytime</option>
                    </select>
                  </div>

                  <div>
                    <label className="block text-[11px] font-semibold text-stone-400 mb-1">
                      System Priority
                    </label>
                    <select
                      value={priority}
                      onChange={e => setPriority(e.target.value as any)}
                      className="w-full h-10 px-3 rounded-xl bg-stone-900 border border-stone-800 text-xs text-stone-100 focus:border-emerald-500 focus:outline-none"
                    >
                      <option value="essential">Essential (Top Priority)</option>
                      <option value="high">High</option>
                      <option value="normal">Normal</option>
                      <option value="low">Low</option>
                    </select>
                  </div>
                </div>

                {/* Active Weekdays */}
                <div>
                  <label className="block text-[11px] font-semibold text-stone-400 mb-1.5">
                    Active Days
                  </label>
                  <div className="flex gap-1.5">
                    {weekdayLabels.map(w => {
                      const isActive = activeWeekdays.includes(w.value);
                      return (
                        <button
                          key={w.value}
                          type="button"
                          onClick={() => toggleWeekday(w.value)}
                          className={`flex-1 py-1.5 rounded-xl text-xs font-semibold border transition-all ${
                            isActive
                              ? 'bg-emerald-950 border-emerald-500 text-emerald-300'
                              : 'bg-stone-900 border-stone-800 text-stone-500 hover:text-stone-300'
                          }`}
                        >
                          {w.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Visible in Today Toggle */}
                <div className="flex items-center justify-between pt-1">
                  <div>
                    <p className="text-xs font-semibold text-stone-200">Visible on Today screen</p>
                    <p className="text-[10px] text-stone-400">
                      Eligible to appear as Today's focus system
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => setIsVisibleToday(prev => !prev)}
                    className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                      isVisibleToday ? 'bg-emerald-600' : 'bg-stone-800'
                    }`}
                  >
                    <span
                      className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                        isVisibleToday ? 'translate-x-6' : 'translate-x-1'
                      }`}
                    />
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Submission Buttons (Min 44px touch targets) */}
          <div className="pt-3 flex items-center gap-3 border-t border-stone-800">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] flex-1 rounded-2xl border border-stone-800 bg-stone-900 text-xs font-semibold text-stone-300 hover:text-white transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] flex-1 rounded-2xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white shadow-lg shadow-emerald-950/40 transition-all active:scale-[0.98]"
            >
              {initialSystem ? 'Save Changes' : 'Create System'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
