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
    const stamp = `[${DateUtils.todayStr()} ${DateUtils.nowTimeStr()}] `;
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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 bg-black/70 overflow-y-auto">
      <div className="relative w-full max-w-xl my-6 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 text-[var(--text)] flex flex-col gap-4 max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3">
          <div className="flex items-center gap-2.5">
            <span className="text-2xl">{icon}</span>
            <div>
              <h3 className="text-base font-semibold tracking-tight text-[var(--text)]">
                {target ? 'Edit Measurable Target' : 'Create Progression Target'}
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Define measurable metrics, baselines, and tracking periods
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="w-11 h-11 rounded-[10px] flex items-center justify-center bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] min-h-[44px] min-w-[44px]"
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
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Icon
              </label>
              <div className="relative flex items-center">
                <input
                  type="text"
                  value={icon}
                  onChange={e => setIcon(e.target.value)}
                  className="w-12 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-lg focus:border-[var(--line-strong)] focus:outline-hidden min-h-[44px]"
                />
              </div>
            </div>
            <div className="flex-1 flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Target Title *
              </label>
              <input
                type="text"
                value={title}
                onChange={e => setTitle(e.target.value)}
                placeholder="e.g. Push-Up Volume, Carnegie Reading, Deep Work..."
                className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden min-h-[44px]"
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
                className={`min-h-[44px] min-w-[44px] rounded-lg text-sm flex items-center justify-center border transition-colors ${
                  icon === i
                    ? 'border-[var(--primary)] bg-[var(--ember-soft)] font-semibold text-[var(--text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text)]'
                }`}
                aria-label={`Select icon ${i}`}
              >
                {i}
              </button>
            ))}
          </div>

          {/* Description */}
          <div className="flex flex-col gap-1">
            <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Description & Purpose
            </label>
            <input
              type="text"
              value={description}
              onChange={e => setDescription(e.target.value)}
              placeholder="What makes this target meaningful? e.g. Build calisthenics shoulder stability"
              className="w-full h-11 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden min-h-[44px]"
            />
          </div>

          {/* Category & Target Type Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {/* Category */}
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Category
              </label>
              <select
                value={category}
                onChange={e => setCategory(e.target.value as TargetCategory)}
                className="w-full h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden min-h-[44px]"
              >
                {CATEGORY_OPTIONS.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>

            {/* Target Type */}
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Target Type
              </label>
              <select
                value={type}
                onChange={e => handleTypeChange(e.target.value as TargetType)}
                className="w-full h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden min-h-[44px]"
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
              <span className="text-xs font-medium text-[var(--text)]">
                Measurement Parameters
              </span>
              {type === 'reduction' || isReduction ? (
                <span className="text-[11px] px-2 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--danger)] font-medium">
                  Ceiling Target (Keep Under)
                </span>
              ) : (
                <span className="text-[11px] px-2 py-0.5 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] font-medium">
                  Accumulation Target
                </span>
              )}
            </div>

            <div className="grid grid-cols-3 gap-2">
              <div className="flex flex-col gap-1">
                <label className="text-[11px] text-[var(--text-2)]">Baseline</label>
                <input
                  type="number"
                  value={baselineValue}
                  onChange={e => setBaselineValue(e.target.value)}
                  className="min-h-[44px] px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] font-mono tabular-nums text-xs text-[var(--text)]"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[11px] text-[var(--text-2)]">Target Goal *</label>
                <input
                  type="number"
                  value={targetValue}
                  onChange={e => setTargetValue(e.target.value)}
                  className="min-h-[44px] px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] font-mono tabular-nums text-xs font-semibold text-[var(--ember-text)]"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[11px] text-[var(--text-2)]">Unit</label>
                <input
                  type="text"
                  value={unit}
                  onChange={e => setUnit(e.target.value)}
                  placeholder="reps, min, pages"
                  className="min-h-[44px] px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </div>
            </div>

            {/* Reduction Ceiling Checkbox */}
            <label className="flex items-center gap-2 pt-1 text-xs text-[var(--text-2)] cursor-pointer min-h-[44px]">
              <input
                type="checkbox"
                checked={isReduction}
                onChange={e => setIsReduction(e.target.checked)}
                className="w-4 h-4 rounded-sm accent-[var(--ember)]"
              />
              <span>Treat as reduction ceiling (Staying below target value is victory)</span>
            </label>
          </div>

          {/* Tracking Period & Dates */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Tracking Period
              </label>
              <select
                value={trackingPeriod}
                onChange={e => setTrackingPeriod(e.target.value as TrackingPeriod)}
                className="h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] min-h-[44px]"
              >
                <option value="daily">Daily Reset</option>
                <option value="weekly">Weekly Target</option>
                <option value="monthly">Monthly Sprint</option>
                <option value="custom">Continuous / Custom</option>
              </select>
            </div>
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Start Date
              </label>
              <input
                type="date"
                value={startDate}
                onChange={e => setStartDate(e.target.value)}
                className="h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)] min-h-[44px]"
              />
            </div>
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Target Date (Optional)
              </label>
              <input
                type="date"
                value={targetDate}
                onChange={e => setTargetDate(e.target.value)}
                className="h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)] min-h-[44px]"
              />
            </div>
          </div>

          {/* Skill Link & Roadmap Link */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Link to Skill Node
              </label>
              <select
                value={linkedSkillId}
                onChange={e => setLinkedSkillId(e.target.value)}
                className="h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] min-h-[44px]"
              >
                <option value="">None (Independent target)</option>
                {state.nodes.map(n => (
                  <option key={n.id} value={n.id}>
                    {n.n} {n.p === '0' ? '(Root Pillar)' : ''}
                  </option>
                ))}
              </select>
            </div>

            <div className="flex flex-col gap-1">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Link to Roadmap Goal
              </label>
              <select
                value={linkedRoadmapGoalId}
                onChange={e => setLinkedRoadmapGoalId(e.target.value)}
                className="h-11 px-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] min-h-[44px]"
              >
                <option value="">None</option>
                {state.roadmapGoals.map(g => (
                  <option key={g.id} value={g.id}>
                    {g.title}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Shared Tags Selection */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Tags ({selectedTagIds.length} selected)
              </label>
              <button
                type="button"
                onClick={() => setIsCreatingTag(!isCreatingTag)}
                className="text-xs text-[var(--ember-text)] hover:underline font-medium flex items-center gap-1 min-h-[44px] px-2"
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
                  className="flex-1 min-h-[44px] px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
                <input
                  type="color"
                  value={newTagColor}
                  onChange={e => setNewTagColor(e.target.value)}
                  className="w-11 h-11 rounded-[10px] cursor-pointer bg-transparent"
                  aria-label="Tag color"
                />
                <button
                  type="button"
                  onClick={handleCreateTag}
                  className="px-3 min-h-[44px] rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] font-medium text-xs"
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
                    className={`min-h-[44px] px-2.5 py-1 rounded-lg text-xs font-medium border flex items-center gap-1.5 transition-colors ${
                      isSelected
                        ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <span>{tag.name}</span>
                    <span className="text-[10px] opacity-75">({tag.scope})</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Sequential Milestones Section */}
          <div className="flex flex-col gap-2 p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text)]">
                Ordered Milestones & Sub-targets ({milestones.length})
              </span>
              <span className="text-[11px] text-[var(--text-2)]">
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
                      <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">#{idx + 1}</span>
                      <span className={m.isCompleted ? 'line-through text-[var(--text-2)]' : 'font-medium text-[var(--text)]'}>
                        {m.title}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleRemoveMilestone(m.id)}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--danger)]"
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
                className="flex-1 h-11 px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] min-h-[44px]"
              />
              <button
                type="button"
                onClick={handleAddMilestone}
                className="px-3 min-h-[44px] rounded-[10px] bg-[var(--surface-raised)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] text-xs font-medium transition-colors"
              >
                + Step
              </button>
            </div>
          </div>

          {/* Reminders Toggle */}
          <div className="flex items-center justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] min-h-[44px]">
            <label className="flex items-center gap-2 cursor-pointer text-xs font-medium text-[var(--text)]">
              <input
                type="checkbox"
                checked={reminderEnabled}
                onChange={e => setReminderEnabled(e.target.checked)}
                className="w-4 h-4 rounded-sm accent-[var(--ember)]"
              />
              <span>Daily Practice Reminder</span>
            </label>
            {reminderEnabled && (
              <input
                type="time"
                value={reminderTime}
                onChange={e => setReminderTime(e.target.value)}
                className="min-h-[44px] px-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)]"
              />
            )}
          </div>

          {/* Notes with timestamp inserter */}
          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
                Personal Strategy & Form Notes
              </label>
              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="text-xs text-[var(--ember-text)] hover:underline font-medium flex items-center gap-1 min-h-[44px] px-2"
              >
                <Clock className="w-3.5 h-3.5" />
                <span>+ Insert Stamp</span>
              </button>
            </div>
            <textarea
              rows={3}
              value={notes}
              onChange={e => setNotes(e.target.value)}
              placeholder="Technique cues, mindset anchors, friction mitigation..."
              className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden resize-none"
            />
          </div>
        </div>

        {/* Footer Actions */}
        <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
          <button
            type="button"
            onClick={onClose}
            className="px-4 min-h-[44px] rounded-[10px] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="px-5 min-h-[44px] rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity"
          >
            {target ? 'Save Target Changes' : 'Create Target'}
          </button>
        </div>
      </div>
    </div>
  );
};
