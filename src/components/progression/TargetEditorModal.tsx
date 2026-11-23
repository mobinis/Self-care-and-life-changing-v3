import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import {
  MeasurableTarget,
  TargetCategory,
  TargetType,
  TrackingPeriod,
  TargetMilestone
} from '../../types';
import { X, Plus, Trash2, Clock } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface TargetEditorModalProps {
  isOpen: boolean;
  onClose: () => void;
  target?: MeasurableTarget | null;
}

const CATEGORY_OPTIONS: { id: TargetCategory; label: string; icon: string }[] = [
  { id: 'fitness', label: 'Fitness & Body', icon: '💪' },
  { id: 'reading', label: 'Reading & Books', icon: '📖' },
  { id: 'learning', label: 'Learning & Skills', icon: '🧠' },
  { id: 'wellbeing', label: 'Wellbeing & Mind', icon: '🌙' },
  { id: 'digital', label: 'Digital Curfew', icon: '📵' },
  { id: 'impact', label: 'Daily Impact', icon: '🌱' },
  { id: 'work', label: 'Work & Projects', icon: '🚀' },
  { id: 'general', label: 'General Practice', icon: '⭐' }
];

const TYPE_OPTIONS: { id: TargetType; label: string; desc: string; defaultUnit: string }[] = [
  { id: 'quantity', label: 'Quantity', desc: 'Reps, pages, chapters, tasks, sets', defaultUnit: 'reps' },
  { id: 'duration', label: 'Duration', desc: 'Minutes or hours spent in focused state', defaultUnit: 'min' },
  { id: 'frequency', label: 'Frequency', desc: 'Sessions per day, days per week', defaultUnit: 'sessions' },
  { id: 'reduction', label: 'Reduction', desc: 'Ceiling target: screen time, doomscrolling', defaultUnit: 'min' },
  { id: 'milestone', label: 'Milestone', desc: 'Sequential multi-step progression', defaultUnit: 'steps' },
  { id: 'consistency', label: 'Consistency', desc: 'Maintain streak for consecutive days', defaultUnit: 'days' }
];

const PRESET_ICONS = ['💪', '📖', '⚡', '📵', '🚀', '💧', '🧘', '✍️', '🏃', '🥋', '🎯', '🌱'];

export const TargetEditorModal: React.FC<TargetEditorModalProps> = ({
  isOpen,
  onClose,
  target
}) => {
  const { state, addMeasurableTarget, updateMeasurableTarget, addSharedTag, showToast } = useApp();

  const [title, setTitle] = useState(target?.title || '');
  const [description, setDescription] = useState(target?.description || '');
  const [category, setCategory] = useState<TargetCategory>(target?.category || 'fitness');
  const [icon, setIcon] = useState(target?.icon || '💪');
  const [type, setType] = useState<TargetType>(target?.type || 'quantity');
  const [unit, setUnit] = useState(target?.unit || 'reps');
  const [baselineValue, setBaselineValue] = useState(target?.baselineValue?.toString() || '0');
  const [targetValue, setTargetValue] = useState(target?.targetValue?.toString() || '30');
  const [isReduction, setIsReduction] = useState(target?.isReductionTarget ?? (target?.type === 'reduction'));
  const [trackingPeriod, setTrackingPeriod] = useState<TrackingPeriod>(target?.trackingPeriod || 'daily');
  const [startDate, setStartDate] = useState(target?.startDate || DateUtils.todayStr());
  const [targetDate, setTargetDate] = useState(target?.targetDate || '');
  const [linkedSkillId, setLinkedSkillId] = useState<string>(target?.linkedSkillId || '');
  const [linkedRoadmapGoalId, setLinkedRoadmapGoalId] = useState<string>(target?.linkedRoadmapGoalId || '');
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>(target?.tagIds || []);
  const [notes, setNotes] = useState(target?.notes || '');
  const [reminderEnabled, setReminderEnabled] = useState(target?.reminderEnabled || false);
  const [reminderTime, setReminderTime] = useState(target?.reminderTime || '18:00');

  // Milestones list
  const [milestones, setMilestones] = useState<TargetMilestone[]>(target?.milestones || []);
  const [newMilestoneTitle, setNewMilestoneTitle] = useState('');

  // Inline new tag creator
  const [isCreatingTag, setIsCreatingTag] = useState(false);
  const [newTagName, setNewTagName] = useState('');
  const [newTagColor, setNewTagColor] = useState('var(--accent)');

  if (!isOpen) return null;

  const handleTypeChange = (newType: TargetType) => {
    setType(newType);
    const found = TYPE_OPTIONS.find(t => t.id === newType);
    if (found && !target) {
      setUnit(found.defaultUnit);
    }
    if (newType === 'reduction') {
      setIsReduction(true);
    }
  };

  const handleInsertTimestamp = () => {
    const stamp = `[${new Date().toISOString().slice(0, 16).replace('T', ' ')}] `;
    setNotes(prev => (prev ? `${prev}\n${stamp}` : stamp));
    soundManager.playChime('click');
  };

  const handleAddMilestone = () => {
    if (!newMilestoneTitle.trim()) return;
    const newM: TargetMilestone = {
      id: 'm_' + Date.now(),
      title: newMilestoneTitle.trim(),
      isCompleted: false
    };
    setMilestones(prev => [...prev, newM]);
    setNewMilestoneTitle('');
    soundManager.playChime('click');
  };

  const handleRemoveMilestone = (id: string) => {
    setMilestones(prev => prev.filter(m => m.id !== id));
  };

  const handleCreateTag = () => {
    if (!newTagName.trim()) return;
    addSharedTag({
      name: newTagName.trim(),
      color: newTagColor,
      scope: 'universal'
    });
    setNewTagName('');
    setIsCreatingTag(false);
  };

  const handleToggleTag = (tagId: string) => {
    setSelectedTagIds(prev =>
      prev.includes(tagId) ? prev.filter(id => id !== tagId) : [...prev, tagId]
    );
  };

  const handleSave = () => {
    if (!title.trim()) {
      showToast('Please provide a target title');
      return;
    }

    const baseVal = parseFloat(baselineValue) || 0;
    const tgtVal = parseFloat(targetValue) || (type === 'milestone' ? Math.max(1, milestones.length) : 1);

    const payload = {
      title: title.trim(),
      description: description.trim(),
      category,
      icon,
      type,
      status: target?.status || 'active',
      unit: unit.trim() || 'units',
      baselineValue: baseVal,
      targetValue: tgtVal,
      isReductionTarget: isReduction || type === 'reduction',
      trackingPeriod,
      startDate,
      targetDate: targetDate ? targetDate : null,
      recurrence: (trackingPeriod === 'daily' ? 'daily' : trackingPeriod === 'weekly' ? 'weekly' : 'none') as 'daily' | 'weekly' | 'none',
      linkedSkillId: linkedSkillId || null,
      linkedRoadmapGoalId: linkedRoadmapGoalId || null,
      tagIds: selectedTagIds,
      milestones: milestones,
      reminderEnabled,
      reminderTime: reminderEnabled ? reminderTime : undefined,
      notes: notes.trim(),
    };

    if (target) {
      updateMeasurableTarget(target.id, payload);
    } else {
      addMeasurableTarget(payload);
    }
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 bg-black/75 overflow-y-auto">
      <div className="relative w-full max-w-xl my-6 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-xl p-5 text-[var(--foreground)] flex flex-col gap-4.5 max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3">
          <div className="flex items-center gap-2.5">
            <span className="text-2xl">{icon}</span>
            <div>
              <h3 className="text-base font-bold tracking-tight text-[var(--foreground)]">
                {target ? 'Edit Measurable Target' : 'Create Progression Target'}
              </h3>
              <p className="text-[11px] text-[var(--foreground-muted)]">
                Define measurable metrics, baselines, and tracking periods
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="w-11 h-11 rounded-lg flex items-center justify-center hover:bg-[var(--surface-sunken)] text-[var(--foreground-muted)] hover:text-[var(--foreground)] min-h-[44px] min-w-[44px]"
            aria-label="Close modal"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <div className="flex flex-col gap-4 text-xs">
          {/* Icon picker & Title */}
          <div className="flex items-start gap-2.5">
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Icon
              </label>
              <div className="relative flex items-center">
                <input
                  type="text"
                  value={icon}
                  onChange={e => setIcon(e.target.value)}
                  className="w-12 h-11 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-lg focus:border-[var(--accent)] focus:outline-hidden min-h-[44px]"
                />
              </div>
            </div>
            <div className="flex-1 flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Target Title *
              </label>
              <input
                type="text"
                value={title}
                onChange={e => setTitle(e.target.value)}
                placeholder="e.g. Push-Up Volume, Carnegie Reading, Deep Work..."
                className="w-full h-11 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold focus:border-[var(--accent)] focus:outline-hidden min-h-[44px]"
              />
            </div>
          </div>

          {/* Preset icon row */}
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            {PRESET_ICONS.map(i => (
              <button
                key={i}
                type="button"
                onClick={() => setIcon(i)}
                className={`min-h-[44px] min-w-[44px] rounded-lg text-sm flex items-center justify-center border transition-all ${
                  icon === i
                    ? 'border-[var(--accent)] bg-[var(--accent-subtle)] font-bold text-[var(--accent)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--foreground)]'
                }`}
                aria-label={`Select icon ${i}`}
              >
                {i}
              </button>
            ))}
          </div>

          {/* Description */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
              Description & Purpose
            </label>
            <input
              type="text"
              value={description}
              onChange={e => setDescription(e.target.value)}
              placeholder="What makes this target meaningful? e.g. Build calisthenics shoulder stability"
              className="w-full h-11 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs focus:border-[var(--accent)] focus:outline-hidden min-h-[44px]"
            />
          </div>

          {/* Category & Target Type Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {/* Category */}
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Category
              </label>
              <select
                value={category}
                onChange={e => setCategory(e.target.value as TargetCategory)}
                className="w-full h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium focus:border-[var(--accent)] focus:outline-hidden min-h-[44px]"
              >
                {CATEGORY_OPTIONS.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.icon} {c.label}
                  </option>
                ))}
              </select>
            </div>

            {/* Target Type */}
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Target Type
              </label>
              <select
                value={type}
                onChange={e => handleTypeChange(e.target.value as TargetType)}
                className="w-full h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium focus:border-[var(--accent)] focus:outline-hidden min-h-[44px]"
              >
                {TYPE_OPTIONS.map(t => (
                  <option key={t.id} value={t.id}>
                    {t.label} ({t.desc})
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Measurements: Baseline, Target Value, Unit */}
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold text-[var(--foreground)]">
                Measurement Parameters
              </span>
              {type === 'reduction' || isReduction ? (
                <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--danger)]/15 text-[var(--danger)] font-bold">
                  Ceiling Target (Keep Under)
                </span>
              ) : (
                <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--accent-subtle)] text-[var(--accent)] font-bold">
                  Accumulation Target
                </span>
              )}
            </div>

            <div className="grid grid-cols-3 gap-2">
              <div className="flex flex-col gap-1">
                <label className="text-[10px] text-[var(--foreground-muted)]">Baseline</label>
                <input
                  type="number"
                  value={baselineValue}
                  onChange={e => setBaselineValue(e.target.value)}
                  className="h-10 px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-mono tabular-nums text-xs"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[10px] text-[var(--foreground-muted)]">Target Goal *</label>
                <input
                  type="number"
                  value={targetValue}
                  onChange={e => setTargetValue(e.target.value)}
                  className="h-10 px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-mono tabular-nums text-xs font-bold text-[var(--accent)]"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[10px] text-[var(--foreground-muted)]">Unit</label>
                <input
                  type="text"
                  value={unit}
                  onChange={e => setUnit(e.target.value)}
                  placeholder="reps, min, pages"
                  className="h-10 px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs"
                />
              </div>
            </div>

            {/* Reduction Ceiling Checkbox */}
            <label className="flex items-center gap-2 pt-1 text-[11px] text-[var(--foreground-muted)] cursor-pointer min-h-[32px]">
              <input
                type="checkbox"
                checked={isReduction}
                onChange={e => setIsReduction(e.target.checked)}
                className="w-4 h-4 rounded-sm accent-[var(--accent)]"
              />
              <span>Treat as reduction ceiling (Staying below target value is victory)</span>
            </label>
          </div>

          {/* Tracking Period & Dates */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Tracking Period
              </label>
              <select
                value={trackingPeriod}
                onChange={e => setTrackingPeriod(e.target.value as TrackingPeriod)}
                className="h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs min-h-[44px]"
              >
                <option value="daily">Daily Reset</option>
                <option value="weekly">Weekly Target</option>
                <option value="monthly">Monthly Sprint</option>
                <option value="custom">Continuous / Custom</option>
              </select>
            </div>
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Start Date
              </label>
              <input
                type="date"
                value={startDate}
                onChange={e => setStartDate(e.target.value)}
                className="h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono min-h-[44px]"
              />
            </div>
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Target Date (Optional)
              </label>
              <input
                type="date"
                value={targetDate}
                onChange={e => setTargetDate(e.target.value)}
                className="h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono min-h-[44px]"
              />
            </div>
          </div>

          {/* Skill Link & Roadmap Link */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Link to Skill Node
              </label>
              <select
                value={linkedSkillId}
                onChange={e => setLinkedSkillId(e.target.value)}
                className="h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs min-h-[44px]"
              >
                <option value="">None (Independent target)</option>
                {state.nodes.map(n => (
                  <option key={n.id} value={n.id}>
                    {n.e} {n.n} {n.p === '0' ? '(Root Pillar)' : ''}
                  </option>
                ))}
              </select>
            </div>

            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Link to Roadmap Goal
              </label>
              <select
                value={linkedRoadmapGoalId}
                onChange={e => setLinkedRoadmapGoalId(e.target.value)}
                className="h-11 px-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs min-h-[44px]"
              >
                <option value="">None</option>
                {state.roadmapGoals.map(g => (
                  <option key={g.id} value={g.id}>
                    🧭 {g.title}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Shared Tags Selection */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Tags ({selectedTagIds.length} selected)
              </label>
              <button
                type="button"
                onClick={() => setIsCreatingTag(!isCreatingTag)}
                className="text-[11px] text-[var(--accent)] hover:underline font-bold flex items-center gap-1 min-h-[36px]"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>New Tag</span>
              </button>
            </div>

            {/* Inline tag creator */}
            {isCreatingTag && (
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center gap-2">
                <input
                  type="text"
                  value={newTagName}
                  onChange={e => setNewTagName(e.target.value)}
                  placeholder="Tag label..."
                  className="flex-1 h-10 px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--foreground)]"
                />
                <input
                  type="color"
                  value={newTagColor}
                  onChange={e => setNewTagColor(e.target.value)}
                  className="w-10 h-10 rounded-lg cursor-pointer bg-transparent"
                  aria-label="Tag color"
                />
                <button
                  type="button"
                  onClick={handleCreateTag}
                  className="px-3 min-h-[44px] rounded-lg bg-[var(--accent)] text-[var(--accent-contrast)] font-bold text-xs"
                >
                  Add
                </button>
              </div>
            )}

            {/* Tag Buttons */}
            <div className="flex flex-wrap gap-1.5 max-h-24 overflow-y-auto">
              {state.sharedTags.map(tag => {
                const isSelected = selectedTagIds.includes(tag.id);
                return (
                  <button
                    key={tag.id}
                    type="button"
                    onClick={() => handleToggleTag(tag.id)}
                    className={`min-h-[36px] px-2.5 py-1 rounded-lg text-xs font-medium border flex items-center gap-1.5 transition-all ${
                      isSelected
                        ? 'border-transparent text-white font-bold shadow-xs'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--foreground-muted)] hover:text-[var(--foreground)]'
                    }`}
                    style={isSelected ? { backgroundColor: tag.color } : {}}
                  >
                    <span>{tag.name}</span>
                    <span className="text-[9px] opacity-70">({tag.scope})</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Sequential Milestones Section */}
          <div className="flex flex-col gap-2 p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold text-[var(--foreground)]">
                Ordered Milestones & Sub-targets ({milestones.length})
              </span>
              <span className="text-[10px] text-[var(--foreground-muted)]">
                {type === 'milestone' ? 'Required for progression' : 'Optional stepping stones'}
              </span>
            </div>

            {milestones.length > 0 && (
              <div className="flex flex-col gap-1.5 max-h-36 overflow-y-auto">
                {milestones.map((m, idx) => (
                  <div
                    key={m.id}
                    className="flex items-center justify-between px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs"
                  >
                    <div className="flex items-center gap-2">
                      <span className="text-[10px] font-mono tabular-nums text-[var(--foreground-muted)]">#{idx + 1}</span>
                      <span className={m.isCompleted ? 'line-through text-[var(--foreground-muted)]' : 'font-medium text-[var(--foreground)]'}>
                        {m.title}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleRemoveMilestone(m.id)}
                      className="min-h-[36px] min-w-[36px] flex items-center justify-center text-[var(--foreground-muted)] hover:text-[var(--danger)]"
                      aria-label={`Remove milestone ${m.title}`}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}

            <div className="flex items-center gap-1.5 pt-1">
              <input
                type="text"
                value={newMilestoneTitle}
                onChange={e => setNewMilestoneTitle(e.target.value)}
                onKeyDown={e => e.key === 'Enter' && (e.preventDefault(), handleAddMilestone())}
                placeholder="New milestone, e.g. 50 pushups in 1 set..."
                className="flex-1 h-11 px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs min-h-[44px]"
              />
              <button
                type="button"
                onClick={handleAddMilestone}
                className="px-3 min-h-[44px] rounded-lg bg-[var(--surface-raised)] border border-[var(--line)] hover:bg-[var(--accent)] hover:text-[var(--accent-contrast)] text-[var(--foreground)] text-xs font-bold transition-all"
              >
                + Step
              </button>
            </div>
          </div>

          {/* Reminders Toggle */}
          <div className="flex items-center justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] min-h-[44px]">
            <label className="flex items-center gap-2 cursor-pointer text-xs font-semibold text-[var(--foreground)]">
              <input
                type="checkbox"
                checked={reminderEnabled}
                onChange={e => setReminderEnabled(e.target.checked)}
                className="w-4 h-4 rounded-sm accent-[var(--accent)]"
              />
              <span>Daily Practice Reminder</span>
            </label>
            {reminderEnabled && (
              <input
                type="time"
                value={reminderTime}
                onChange={e => setReminderTime(e.target.value)}
                className="h-8 px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--foreground)]"
              />
            )}
          </div>

          {/* Notes with timestamp inserter */}
          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label className="text-[10px] font-bold uppercase tracking-wider text-[var(--foreground-muted)]">
                Personal Strategy & Form Notes
              </label>
              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="text-[10px] text-[var(--accent)] hover:underline font-bold flex items-center gap-1 min-h-[32px]"
              >
                <Clock className="w-3 h-3" />
                <span>+ Insert Stamp</span>
              </button>
            </div>
            <textarea
              rows={3}
              value={notes}
              onChange={e => setNotes(e.target.value)}
              placeholder="Technique cues, mindset anchors, friction mitigation..."
              className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono focus:border-[var(--accent)] focus:outline-hidden resize-none"
            />
          </div>
        </div>

        {/* Footer Actions */}
        <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
          <button
            type="button"
            onClick={onClose}
            className="px-4 min-h-[44px] rounded-xl text-xs font-bold text-[var(--foreground-muted)] hover:text-[var(--foreground)] hover:bg-[var(--surface-sunken)] transition-all"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="px-5 min-h-[44px] rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-contrast)] text-xs font-bold shadow-sm transition-all active:scale-95"
          >
            {target ? 'Save Target Changes' : 'Create Target'}
          </button>
        </div>
      </div>
    </div>
  );
};
