import React, { useState, useEffect } from 'react';
import type { LifeSystem, SystemPriority, SystemActionLevel } from '../../types/systems';
import type { NodeItem } from '../../types';
import { X, ChevronDown, ChevronUp, Sparkles, Check, ShieldAlert, Link2, Bell, Target, Ruler, Repeat, Clock } from 'lucide-react';
import { CustomIconField } from '../common/CustomIconField';
import { EntityIcon } from '../common/EntityIcon';

interface SelectableGoal {
  id: string;
  title: string;
}

interface SelectableTarget {
  id: string;
  title: string;
}

interface SelectableRoutine {
  id: string;
  name: string;
}

interface SelectableReminder {
  id: string;
  title: string;
  timeLabel?: string;
}

interface SelectableTimeBlock {
  id: string;
  title: string;
}

interface SystemComposerModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSave: (systemData: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => void;
  initialSystem?: LifeSystem | null;
  nodes: NodeItem[];
  goals?: SelectableGoal[];
  targets?: SelectableTarget[];
  routines?: SelectableRoutine[];
  reminders?: SelectableReminder[];
  timeBlocks?: SelectableTimeBlock[];
}

export const SystemComposerModal: React.FC<SystemComposerModalProps> = ({
  isOpen,
  onClose,
  onSave,
  initialSystem,
  nodes,
  goals = [],
  targets = [],
  routines = [],
  reminders = [],
  timeBlocks = [],
}) => {
  const [name, setName] = useState('');
  const [icon, setIcon] = useState('🎯');
  const [pillarId, setPillarId] = useState<string | null>(null);
  const [purpose, setPurpose] = useState('');
  const [whyItMatters, setWhyItMatters] = useState('');
  const [trigger, setTrigger] = useState('');
  const [showGollwitzerBuilder, setShowGollwitzerBuilder] = useState(false);
  const [cueEvent, setCueEvent] = useState('');
  const [cueAction, setCueAction] = useState('');
  const [cueLocation, setCueLocation] = useState('');
  const [recoveryAction, setRecoveryAction] = useState('');

  const [minTitle, setMinTitle] = useState('');
  const [minDesc, setMinDesc] = useState('');

  const [stdTitle, setStdTitle] = useState('');
  const [stdDesc, setStdDesc] = useState('');

  const [showRealLifePlans, setShowRealLifePlans] = useState(false);
  const [lowEnergyPlan, setLowEnergyPlan] = useState('');
  const [badMoodPlan, setBadMoodPlan] = useState('');
  const [timePressurePlan, setTimePressurePlan] = useState('');
  const [travelFallback, setTravelFallback] = useState('');
  const [interruptionPlan, setInterruptionPlan] = useState('');
  const [emergencyPlan, setEmergencyPlan] = useState('');
  const [illnessOrPainPause, setIllnessOrPainPause] = useState('');
  const [weeklyReviewPrompt, setWeeklyReviewPrompt] = useState('');

  const [showMoreOptions, setShowMoreOptions] = useState(false);
  const [stretchTitle, setStretchTitle] = useState('');
  const [stretchDesc, setStretchDesc] = useState('');
  const [selectedPracticeIds, setSelectedPracticeIds] = useState<string[]>([]);
  const [linkedGoalIds, setLinkedGoalIds] = useState<string[]>([]);
  const [linkedTargetIds, setLinkedTargetIds] = useState<string[]>([]);
  const [linkedRoutineIds, setLinkedRoutineIds] = useState<string[]>([]);
  const [linkedReminderIds, setLinkedReminderIds] = useState<string[]>([]);
  const [linkedTimeBlockIds, setLinkedTimeBlockIds] = useState<string[]>([]);
  const [preferredTime, setPreferredTime] = useState<'morning' | 'afternoon' | 'evening' | 'anytime'>('anytime');
  const [activeWeekdays, setActiveWeekdays] = useState<number[]>([0, 1, 2, 3, 4, 5, 6]);
  const [reviewCadence, setReviewCadence] = useState<'weekly' | 'monthly'>('weekly');
  const [priority, setPriority] = useState<SystemPriority>('normal');
  const [isVisibleToday, setIsVisibleToday] = useState(true);
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!isOpen) return;
    setName(initialSystem?.name || '');
    setIcon(initialSystem?.icon || '🎯');
    setPillarId(initialSystem?.pillarId || null);
    setPurpose(initialSystem?.purpose || '');
    setWhyItMatters(initialSystem?.whyItMatters || '');
    setTrigger(initialSystem?.trigger || '');
    setRecoveryAction(initialSystem?.recoveryAction || '');
    setMinTitle(initialSystem?.minimum.title || '');
    setMinDesc(initialSystem?.minimum.description || '');
    setStdTitle(initialSystem?.standard.title || '');
    setStdDesc(initialSystem?.standard.description || '');
    setStretchTitle(initialSystem?.stretch?.title || '');
    setStretchDesc(initialSystem?.stretch?.description || '');
    setLowEnergyPlan(initialSystem?.lowEnergyPlan || '');
    setBadMoodPlan(initialSystem?.badMoodPlan || '');
    setTimePressurePlan(initialSystem?.timePressurePlan || '');
    setTravelFallback(initialSystem?.travelFallback || '');
    setInterruptionPlan(initialSystem?.interruptionPlan || '');
    setEmergencyPlan(initialSystem?.emergencyPlan || '');
    setIllnessOrPainPause(initialSystem?.illnessOrPainPause || '');
    setWeeklyReviewPrompt(initialSystem?.weeklyReviewPrompt || '');
    setSelectedPracticeIds(initialSystem?.practiceIds || []);
    setLinkedGoalIds(initialSystem?.linkedGoalIds || []);
    setLinkedTargetIds(initialSystem?.linkedTargetIds || []);
    setLinkedRoutineIds(initialSystem?.linkedRoutineIds || []);
    setLinkedReminderIds(initialSystem?.linkedReminderIds || []);
    setLinkedTimeBlockIds(initialSystem?.linkedTimeBlockIds || []);
    setPreferredTime(initialSystem?.preferredTime || 'anytime');
    setActiveWeekdays(initialSystem?.activeWeekdays || [0, 1, 2, 3, 4, 5, 6]);
    setReviewCadence(initialSystem?.reviewCadence || 'weekly');
    setPriority(initialSystem?.priority || 'normal');
    setIsVisibleToday(initialSystem?.isVisibleToday ?? true);
    setShowRealLifePlans(false);
    setShowMoreOptions(false);
    setErrors({});
  }, [isOpen, initialSystem]);

  if (!isOpen) return null;

  const rootPillars = nodes.filter(n => n.p === '0' && !n.isArchived);
  const availablePractices = nodes.filter(n => n.p !== '0' && !n.isArchived);

  const toggleWeekday = (day: number) => {
    setActiveWeekdays(prev =>
      prev.includes(day) ? prev.filter(d => d !== day) : [...prev, day].sort((a, b) => a - b)
    );
  };

  const toggleId = (id: string, setter: React.Dispatch<React.SetStateAction<string[]>>) => {
    setter(prev => (prev.includes(id) ? prev.filter(item => item !== id) : [...prev, id]));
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
      kind: initialSystem?.minimum.kind || 'check',
      targetValue: initialSystem?.minimum.targetValue,
      unit: initialSystem?.minimum.unit,
      linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : initialSystem?.minimum.linkedPracticeIds,
    };

    const standard: SystemActionLevel = {
      level: 'standard',
      title: stdTitle.trim(),
      description: stdDesc.trim(),
      kind: initialSystem?.standard.kind || 'check',
      targetValue: initialSystem?.standard.targetValue,
      unit: initialSystem?.standard.unit,
      linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : initialSystem?.standard.linkedPracticeIds,
    };

    const stretch: SystemActionLevel | undefined = stretchTitle.trim()
      ? {
          level: 'stretch',
          title: stretchTitle.trim(),
          description: stretchDesc.trim(),
          kind: initialSystem?.stretch?.kind || 'check',
          targetValue: initialSystem?.stretch?.targetValue,
          unit: initialSystem?.stretch?.unit,
          linkedPracticeIds: selectedPracticeIds.length > 0 ? selectedPracticeIds : initialSystem?.stretch?.linkedPracticeIds,
        }
      : undefined;

    onSave({
      name: name.trim(),
      icon: icon || '🎯',
      purpose: purpose.trim(),
      whyItMatters: whyItMatters.trim() || undefined,
      domainId: initialSystem?.domainId || null,
      pillarId: pillarId || null,
      practiceIds: selectedPracticeIds,
      linkedGoalIds,
      linkedTargetIds,
      linkedRoutineIds,
      linkedReminderIds,
      linkedTimeBlockIds,
      minimum,
      standard,
      stretch,
      trigger: trigger.trim() || undefined,
      preferredTime,
      activeWeekdays,
      recoveryAction: recoveryAction.trim() || undefined,
      recoveryWindowMinutes: initialSystem?.recoveryWindowMinutes || 15,
      lowEnergyPlan: lowEnergyPlan.trim() || undefined,
      badMoodPlan: badMoodPlan.trim() || undefined,
      timePressurePlan: timePressurePlan.trim() || undefined,
      travelFallback: travelFallback.trim() || undefined,
      interruptionPlan: interruptionPlan.trim() || undefined,
      emergencyPlan: emergencyPlan.trim() || undefined,
      illnessOrPainPause: illnessOrPainPause.trim() || undefined,
      weeklyReviewPrompt: weeklyReviewPrompt.trim() || undefined,
      pausedReason: initialSystem?.pausedReason,
      pausedNote: initialSystem?.pausedNote,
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
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/55 p-0 sm:p-4 overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="system-composer-title"
    >
      <div className="relative w-full max-w-lg rounded-t-xl sm:rounded-xl border border-[var(--line)] bg-[var(--surface)] p-5 sm:p-6 max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between pb-4 border-b border-[var(--line)] shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] overflow-hidden border border-[var(--line)] shrink-0">
              <EntityIcon
                icon={icon}
                alt={name || 'System icon'}
                sizeClass="w-10 h-10 rounded-[10px] object-cover"
                textClass="text-xl leading-none"
              />
            </div>
            <div>
              <h2 id="system-composer-title" className="text-base sm:text-lg font-semibold text-[var(--text)]">
                {initialSystem ? 'Edit Life System' : 'Create Life System'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Design a repeatable method with minimum, standard, and recovery steps.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex h-11 w-11 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors shrink-0"
            aria-label="Close dialog"
          >
            <X className="h-5 w-5 stroke-[1.75]" />
          </button>
        </div>

        {/* Scrollable Form Content */}
        <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto pt-4 space-y-4 pr-1">
          {/* System Name */}
          <div>
            <label htmlFor="sys-name" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
              System Name <span className="text-[var(--danger)]">*</span>
            </label>
            <input
              id="sys-name"
              type="text"
              value={name}
              onChange={e => setName(e.target.value)}
              placeholder="e.g. Daily Movement & Mobility"
              className={`w-full h-11 px-3.5 rounded-[10px] bg-[var(--surface-sunken)] border text-sm text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none ${
                errors.name ? 'border-[var(--danger)]' : 'border-[var(--line)] focus:border-[var(--primary)]'
              }`}
            />
            {errors.name && <p className="text-[11px] text-[var(--danger)] mt-1 font-medium">{errors.name}</p>}
          </div>

          {/* Custom Icon Picker (media:// backed via IndexedDB) */}
          <CustomIconField
            value={icon}
            defaultIcon="🎯"
            label="System Icon"
            onChange={setIcon}
          />

          {/* Life Area / Pillar */}
          {rootPillars.length > 0 && (
            <div>
              <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                Life Area / Pillar
              </span>
              <div className="flex flex-wrap gap-1.5">
                {rootPillars.map(p => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => setPillarId(pillarId === p.id ? null : p.id)}
                    className={`min-h-[44px] flex items-center gap-1.5 px-3 py-1.5 rounded-[10px] text-xs font-medium border transition-colors ${
                      pillarId === p.id
                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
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
            <label htmlFor="sys-purpose" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
              Purpose / Intention
            </label>
            <input
              id="sys-purpose"
              type="text"
              value={purpose}
              onChange={e => setPurpose(e.target.value)}
              placeholder="e.g. Build vitality and stamina through gentle daily motion"
              className="w-full h-11 px-3.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
            />
          </div>

          {/* Section: Action Levels */}
          <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 space-y-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 stroke-[1.75] text-[var(--ember-text)]" />
              <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Action Spectrum
              </h3>
            </div>

            {/* Minimum Action */}
            <div className="rounded-[10px] border border-[var(--ember)]/40 bg-[var(--surface)] p-3 space-y-2">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <label htmlFor="sys-min-title" className="text-xs font-semibold text-[var(--ember-text)]">
                  1. Minimum (Smallest useful version) <span className="text-[var(--danger)]">*</span>
                </label>
                <span className="text-[10px] font-medium text-[var(--ember-text)] bg-[var(--ember-soft)] px-2 py-0.5 rounded-md border border-[var(--ember)]/25">
                  Keeps system alive
                </span>
              </div>
              <input
                id="sys-min-title"
                type="text"
                value={minTitle}
                onChange={e => setMinTitle(e.target.value)}
                placeholder="e.g. 2 minutes of gentle mobility"
                className={`w-full h-11 px-3 rounded-[8px] bg-[var(--surface-sunken)] border text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none ${
                  errors.minTitle ? 'border-[var(--danger)]' : 'border-[var(--line)] focus:border-[var(--primary)]'
                }`}
              />
              {errors.minTitle && <p className="text-[11px] text-[var(--danger)] font-medium">{errors.minTitle}</p>}
              <input
                type="text"
                aria-label="Minimum action description"
                value={minDesc}
                onChange={e => setMinDesc(e.target.value)}
                placeholder="Optional description (e.g. Quick stretch before breakfast)"
                className="w-full h-10 px-3 rounded-[8px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text-2)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
              />
            </div>

            {/* Standard Action */}
            <div className="rounded-[10px] border border-[var(--line)] bg-[var(--surface)] p-3 space-y-2">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <label htmlFor="sys-std-title" className="text-xs font-semibold text-[var(--text)]">
                  2. Standard (Normal version) <span className="text-[var(--danger)]">*</span>
                </label>
                <span className="text-[10px] font-medium text-[var(--text-2)] bg-[var(--surface-sunken)] px-2 py-0.5 rounded-md border border-[var(--line)]">
                  Normal energy
                </span>
              </div>
              <input
                id="sys-std-title"
                type="text"
                value={stdTitle}
                onChange={e => setStdTitle(e.target.value)}
                placeholder="e.g. 15-minute focused brisk walk or circuit"
                className={`w-full h-11 px-3 rounded-[8px] bg-[var(--surface-sunken)] border text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none ${
                  errors.stdTitle ? 'border-[var(--danger)]' : 'border-[var(--line)] focus:border-[var(--primary)]'
                }`}
              />
              {errors.stdTitle && <p className="text-[11px] text-[var(--danger)] font-medium">{errors.stdTitle}</p>}
              <input
                type="text"
                aria-label="Standard action description"
                value={stdDesc}
                onChange={e => setStdDesc(e.target.value)}
                placeholder="Optional details for standard execution"
                className="w-full h-10 px-3 rounded-[8px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text-2)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
              />
            </div>
          </div>

          {/* Trigger & Recovery */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <div className="flex items-center justify-between mb-1">
                <label htmlFor="sys-trigger" className="block text-[11px] font-semibold text-[var(--text-2)]">
                  Trigger / Anchor Cue
                </label>
                <button
                  type="button"
                  onClick={() => setShowGollwitzerBuilder(!showGollwitzerBuilder)}
                  className="text-[10px] font-semibold text-[var(--primary)] hover:underline"
                >
                  {showGollwitzerBuilder ? 'Free Text' : 'Gollwitzer Syntax (If-Then)'}
                </button>
              </div>

              {showGollwitzerBuilder ? (
                <div className="p-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] space-y-1.5 text-xs">
                  <div className="flex items-center gap-1.5">
                    <span className="text-[10px] font-bold text-[var(--text-2)] shrink-0 w-16">After I:</span>
                    <input
                      type="text"
                      placeholder="e.g. pour morning coffee / wash face"
                      value={cueEvent}
                      onChange={e => {
                        setCueEvent(e.target.value);
                        setTrigger(`After I ${e.target.value || '[cue]'}, I will ${cueAction || '[action]'} in ${cueLocation || '[location]'}`);
                      }}
                      className="flex-1 h-8 px-2 rounded-[6px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
                    />
                  </div>
                  <div className="flex items-center gap-1.5">
                    <span className="text-[10px] font-bold text-[var(--text-2)] shrink-0 w-16">I will do:</span>
                    <input
                      type="text"
                      placeholder="e.g. write 1 sentence / drink 1 glass water"
                      value={cueAction}
                      onChange={e => {
                        setCueAction(e.target.value);
                        setTrigger(`After I ${cueEvent || '[cue]'}, I will ${e.target.value || '[action]'} in ${cueLocation || '[location]'}`);
                      }}
                      className="flex-1 h-8 px-2 rounded-[6px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
                    />
                  </div>
                  <div className="flex items-center gap-1.5">
                    <span className="text-[10px] font-bold text-[var(--text-2)] shrink-0 w-16">In / At:</span>
                    <input
                      type="text"
                      placeholder="e.g. kitchen table / desk"
                      value={cueLocation}
                      onChange={e => {
                        setCueLocation(e.target.value);
                        setTrigger(`After I ${cueEvent || '[cue]'}, I will ${cueAction || '[action]'} in ${e.target.value || '[location]'}`);
                      }}
                      className="flex-1 h-8 px-2 rounded-[6px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
                    />
                  </div>
                </div>
              ) : (
                <input
                  id="sys-trigger"
                  type="text"
                  value={trigger}
                  onChange={e => setTrigger(e.target.value)}
                  placeholder="After [existing cue], I will do [action] in [place/context]..."
                  className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                />
              )}
              <p className="mt-1 text-[10px] text-[var(--text-2)]">
                Implementation intention: pairing an established anchor cue with an immediate micro-action doubles automaticity.
              </p>
            </div>
            <div>
              <label htmlFor="sys-recovery" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                Recovery Action
              </label>
              <input
                id="sys-recovery"
                type="text"
                value={recoveryAction}
                onChange={e => setRecoveryAction(e.target.value)}
                placeholder="e.g. 60s breathing before bed"
                className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
              />
              <p className="mt-1 text-[10px] text-[var(--text-2)]">
                What happens after the original cue is missed without guilt.
              </p>
            </div>
          </div>

          {/* Real-Life Plans Fold (Hard Days & Fallbacks) */}
          <div className="pt-1">
            <button
              type="button"
              onClick={() => setShowRealLifePlans(prev => !prev)}
              aria-expanded={showRealLifePlans}
              className="min-h-[44px] flex items-center justify-between w-full rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] px-4 py-2.5 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
            >
              <span className="flex items-center gap-2">
                <ShieldAlert className="h-4 w-4 stroke-[1.75] text-[var(--warn)]" />
                <span>Real-Life Plans (Hard Days & Fallbacks)</span>
              </span>
              {showRealLifePlans ? <ChevronUp className="h-4 w-4 stroke-[1.75]" /> : <ChevronDown className="h-4 w-4 stroke-[1.75]" />}
            </button>

            {showRealLifePlans && (
              <div className="mt-3 space-y-3 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-4">
                <p className="text-[11px] text-[var(--text-2)]">
                  Optional plans keep your method adaptable on difficult days. All fields are optional.
                </p>

                <div>
                  <label htmlFor="sys-low-energy" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Low-energy plan
                  </label>
                  <input
                    id="sys-low-energy"
                    type="text"
                    value={lowEnergyPlan}
                    onChange={e => setLowEnergyPlan(e.target.value)}
                    placeholder="Smallest gentle substitute when drained"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-bad-mood" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Bad-mood plan
                  </label>
                  <input
                    id="sys-bad-mood"
                    type="text"
                    value={badMoodPlan}
                    onChange={e => setBadMoodPlan(e.target.value)}
                    placeholder="Zero-guilt, low-cognitive-load version"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-time-pressure" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Time-pressure plan
                  </label>
                  <input
                    id="sys-time-pressure"
                    type="text"
                    value={timePressurePlan}
                    onChange={e => setTimePressurePlan(e.target.value)}
                    placeholder="60-second single-step version when rushed"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-travel" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Travel / environment fallback
                  </label>
                  <input
                    id="sys-travel"
                    type="text"
                    value={travelFallback}
                    onChange={e => setTravelFallback(e.target.value)}
                    placeholder="Portable version requiring no home setup"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-interruption" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Interruption recovery plan
                  </label>
                  <input
                    id="sys-interruption"
                    type="text"
                    value={interruptionPlan}
                    onChange={e => setInterruptionPlan(e.target.value)}
                    placeholder="How to resume gently without catch-up guilt"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-emergency" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Emergency pause rule
                  </label>
                  <input
                    id="sys-emergency"
                    type="text"
                    value={emergencyPlan}
                    onChange={e => setEmergencyPlan(e.target.value)}
                    placeholder="Urgent real-world needs always pause this system safely"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-illness" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Illness or pain pause condition
                  </label>
                  <input
                    id="sys-illness"
                    type="text"
                    value={illnessOrPainPause}
                    onChange={e => setIllnessOrPainPause(e.target.value)}
                    placeholder="When to pause completely and prioritize rest"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="sys-review-prompt" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Weekly review reflection prompt
                  </label>
                  <input
                    id="sys-review-prompt"
                    type="text"
                    value={weeklyReviewPrompt}
                    onChange={e => setWeeklyReviewPrompt(e.target.value)}
                    placeholder="Question to revisit during weekly review"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-none"
                  />
                </div>
              </div>
            )}
          </div>

          {/* More Options Fold */}
          <div className="pt-1">
            <button
              type="button"
              onClick={() => setShowMoreOptions(prev => !prev)}
              aria-expanded={showMoreOptions}
              className="min-h-[44px] flex items-center justify-between w-full rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] px-4 py-2.5 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
            >
              <span className="flex items-center gap-2">
                <Link2 className="h-4 w-4 stroke-[1.75] text-[var(--ember-text)]" />
                <span>{showMoreOptions ? 'Hide linking & schedule' : 'More options (Stretch, links, schedule)'}</span>
              </span>
              {showMoreOptions ? <ChevronUp className="h-4 w-4 stroke-[1.75]" /> : <ChevronDown className="h-4 w-4 stroke-[1.75]" />}
            </button>

            {showMoreOptions && (
              <div className="mt-3 space-y-4 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-4">
                {/* Stretch Action */}
                <div className="space-y-2">
                  <span className="text-xs font-semibold text-[var(--ember-text)] block">
                    Stretch Action (Optional high-energy version)
                  </span>
                  <input
                    type="text"
                    aria-label="Stretch action title"
                    value={stretchTitle}
                    onChange={e => setStretchTitle(e.target.value)}
                    placeholder="e.g. 30-minute workout or trail run"
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--ember)] focus:outline-none"
                  />
                  <input
                    type="text"
                    aria-label="Stretch action description"
                    value={stretchDesc}
                    onChange={e => setStretchDesc(e.target.value)}
                    placeholder="Optional details for stretch version"
                    className="w-full h-10 px-3 rounded-[8px] bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text-2)] placeholder:text-[var(--text-2)] focus:border-[var(--ember)] focus:outline-none"
                  />
                </div>

                {/* Link Existing Practices */}
                {availablePractices.length > 0 && (
                  <div>
                    <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                      Link existing practices
                    </span>
                    <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto pr-1">
                      {availablePractices.map(practice => {
                        const isSelected = selectedPracticeIds.includes(practice.id);
                        return (
                          <button
                            key={practice.id}
                            type="button"
                            onClick={() => toggleId(practice.id, setSelectedPracticeIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <span>{practice.e}</span>
                            <span>{practice.n}</span>
                            {isSelected && <Check className="h-3 w-3 ml-0.5" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Link Goals */}
                {goals.length > 0 && (
                  <div>
                    <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                      Link existing goals (optional)
                    </span>
                    <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pr-1">
                      {goals.map(goal => {
                        const isSelected = linkedGoalIds.includes(goal.id);
                        return (
                          <button
                            key={goal.id}
                            type="button"
                            onClick={() => toggleId(goal.id, setLinkedGoalIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Target className="h-3.5 w-3.5 shrink-0 stroke-[1.75]" />
                            <span className="truncate max-w-[200px]">{goal.title}</span>
                            {isSelected && <Check className="h-3 w-3 shrink-0" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Link Measurable Targets */}
                {targets.length > 0 && (
                  <div>
                    <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                      Link measurable targets (optional)
                    </span>
                    <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pr-1">
                      {targets.map(target => {
                        const isSelected = linkedTargetIds.includes(target.id);
                        return (
                          <button
                            key={target.id}
                            type="button"
                            onClick={() => toggleId(target.id, setLinkedTargetIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Ruler className="h-3.5 w-3.5 shrink-0 stroke-[1.75]" />
                            <span className="truncate max-w-[200px]">{target.title}</span>
                            {isSelected && <Check className="h-3 w-3 shrink-0" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Link Routines */}
                {routines.length > 0 && (
                  <div>
                    <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                      Link existing routines (optional)
                    </span>
                    <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pr-1">
                      {routines.map(routine => {
                        const isSelected = linkedRoutineIds.includes(routine.id);
                        return (
                          <button
                            key={routine.id}
                            type="button"
                            onClick={() => toggleId(routine.id, setLinkedRoutineIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Repeat className="h-3.5 w-3.5 shrink-0 stroke-[1.75]" />
                            <span className="truncate max-w-[200px]">{routine.name}</span>
                            {isSelected && <Check className="h-3 w-3 shrink-0" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Link Reminders (Read-Only Reference) */}
                {reminders.length > 0 && (
                  <div>
                    <div className="flex items-center justify-between gap-2 mb-1.5 flex-wrap">
                      <span className="text-[11px] font-semibold text-[var(--text-2)] flex items-center gap-1">
                        <Bell className="h-3 w-3 stroke-[1.75] text-[var(--ember-text)]" />
                        <span>Reference existing reminders</span>
                      </span>
                      <span className="text-[10px] font-medium text-[var(--text-2)]">
                        Read-only reference — alarm timing unchanged
                      </span>
                    </div>
                    <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pr-1">
                      {reminders.map(rem => {
                        const isSelected = linkedReminderIds.includes(rem.id);
                        return (
                          <button
                            key={rem.id}
                            type="button"
                            onClick={() => toggleId(rem.id, setLinkedReminderIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--ember)] border-[var(--ember)] text-white font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Bell className="h-3.5 w-3.5 shrink-0 stroke-[1.75]" />
                            <span className="truncate max-w-[210px]">
                              {rem.title}{rem.timeLabel ? ` (${rem.timeLabel})` : ''}
                            </span>
                            {isSelected && <Check className="h-3 w-3 shrink-0" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Link Time Blocks */}
                {timeBlocks.length > 0 && (
                  <div>
                    <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                      Link existing time blocks (optional)
                    </span>
                    <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pr-1">
                      {timeBlocks.map(block => {
                        const isSelected = linkedTimeBlockIds.includes(block.id);
                        return (
                          <button
                            key={block.id}
                            type="button"
                            onClick={() => toggleId(block.id, setLinkedTimeBlockIds)}
                            className={`min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-xs border transition-colors ${
                              isSelected
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <Clock className="h-3.5 w-3.5 shrink-0 stroke-[1.75]" />
                            <span className="truncate max-w-[200px]">{block.title}</span>
                            {isSelected && <Check className="h-3 w-3 shrink-0" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Preferred Time & Priority */}
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="sys-time" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                      Preferred Time
                    </label>
                    <select
                      id="sys-time"
                      value={preferredTime}
                      onChange={e => setPreferredTime(e.target.value as 'morning' | 'afternoon' | 'evening' | 'anytime')}
                      className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
                    >
                      <option value="morning">Morning</option>
                      <option value="afternoon">Afternoon</option>
                      <option value="evening">Evening</option>
                      <option value="anytime">Anytime</option>
                    </select>
                  </div>

                  <div>
                    <label htmlFor="sys-priority" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                      System Priority
                    </label>
                    <select
                      id="sys-priority"
                      value={priority}
                      onChange={e => setPriority(e.target.value as SystemPriority)}
                      className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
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
                  <span className="block text-[11px] font-semibold text-[var(--text-2)] mb-1.5">
                    Active Days
                  </span>
                  <div className="flex gap-1.5">
                    {weekdayLabels.map(w => {
                      const isActive = activeWeekdays.includes(w.value);
                      return (
                        <button
                          key={w.value}
                          type="button"
                          onClick={() => toggleWeekday(w.value)}
                          className={`min-h-[44px] flex-1 py-1.5 rounded-[10px] text-xs font-semibold border transition-colors ${
                            isActive
                              ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                              : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                          }`}
                        >
                          {w.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Review Cadence */}
                <div>
                  <label htmlFor="sys-cadence" className="block text-[11px] font-semibold text-[var(--text-2)] mb-1">
                    Review Cadence
                  </label>
                  <select
                    id="sys-cadence"
                    value={reviewCadence}
                    onChange={e => setReviewCadence(e.target.value as 'weekly' | 'monthly')}
                    className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-none"
                  >
                    <option value="weekly">Weekly Review</option>
                    <option value="monthly">Monthly Review</option>
                  </select>
                </div>

                {/* Visible in Today Toggle */}
                <div className="flex items-center justify-between pt-1">
                  <div>
                    <p className="text-xs font-semibold text-[var(--text)]">Visible on Today screen</p>
                    <p className="text-[10px] text-[var(--text-2)]">
                      Eligible to appear as Today's priority system
                    </p>
                  </div>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={isVisibleToday}
                    aria-label="Visible on Today screen"
                    onClick={() => setIsVisibleToday(prev => !prev)}
                    className={`relative inline-flex h-7 w-12 items-center rounded-full border transition-colors ${
                      isVisibleToday
                        ? 'bg-[var(--primary)] border-[var(--primary)]'
                        : 'bg-[var(--surface)] border-[var(--line-strong)]'
                    }`}
                  >
                    <span
                      className={`inline-block h-4 w-4 transform rounded-full transition-transform ${
                        isVisibleToday
                          ? 'translate-x-6 bg-[var(--on-primary)]'
                          : 'translate-x-1 bg-[var(--text-2)]'
                      }`}
                    />
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Submission Buttons (Min 44px touch targets) */}
          <div className="pt-3 flex items-center gap-3 border-t border-[var(--line)]">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] flex-1 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] flex-1 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] transition-opacity"
            >
              {initialSystem ? 'Save Changes' : 'Create System'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
