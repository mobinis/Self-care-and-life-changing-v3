import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import {
  WorkoutRoutineTemplate,
  WorkoutRoutineExercise,
  ExerciseMovementPattern,
  ExerciseItem
} from '../../types';
import { X, Plus, Trash2, ArrowUp, ArrowDown, Dumbbell, Check } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface WorkoutTemplateModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialTemplate?: WorkoutRoutineTemplate | null;
}

const ALL_PATTERNS: { id: ExerciseMovementPattern; label: string }[] = [
  { id: 'push', label: 'Push' },
  { id: 'pull', label: 'Pull' },
  { id: 'legs', label: 'Legs' },
  { id: 'core', label: 'Core' },
  { id: 'cardio', label: 'Cardio' },
  { id: 'mobility', label: 'Mobility' }
];

const COMMON_ICONS = ['💪', '🧗', '🦵', '🛡️', '⚡', '🔥', '🧘', '🏆', '🎯', '🏃'];

export const WorkoutTemplateModal: React.FC<WorkoutTemplateModalProps> = ({
  isOpen,
  onClose,
  initialTemplate
}) => {
  const { state, addWorkoutTemplate } = useApp();

  const [name, setName] = useState(initialTemplate?.name || '');
  const [description, setDescription] = useState(initialTemplate?.description || '');
  const [icon, setIcon] = useState(initialTemplate?.icon || '💪');
  const [estimatedMinutes, setEstimatedMinutes] = useState(initialTemplate?.estimatedMinutes || 25);
  const [selectedPatterns, setSelectedPatterns] = useState<ExerciseMovementPattern[]>(
    initialTemplate?.movementPatterns || ['push']
  );
  const [warmupNotes, setWarmupNotes] = useState(initialTemplate?.warmupNotes || '');
  const [cooldownNotes, setCooldownNotes] = useState(initialTemplate?.cooldownNotes || '');
  const [linkedTargetId, setLinkedTargetId] = useState(initialTemplate?.linkedTargetId || '');

  const [exercises, setExercises] = useState<WorkoutRoutineExercise[]>(
    initialTemplate?.exercises || [
      { exerciseId: 'ex_pushup', sets: 3, targetReps: 15, restSeconds: 60, notes: '' }
    ]
  );

  const [isPickerOpen, setIsPickerOpen] = useState(false);
  const [pickerSearch, setPickerSearch] = useState('');
  const [pickerPattern, setPickerPattern] = useState<string>('all');

  if (!isOpen) return null;

  const togglePattern = (p: ExerciseMovementPattern) => {
    if (selectedPatterns.includes(p)) {
      if (selectedPatterns.length > 1) {
        setSelectedPatterns(selectedPatterns.filter(item => item !== p));
      }
    } else {
      setSelectedPatterns([...selectedPatterns, p]);
    }
  };

  const handleAddExerciseFromPicker = (ex: ExerciseItem) => {
    soundManager.playChime('click');
    setExercises([
      ...exercises,
      {
        exerciseId: ex.id,
        sets: ex.defaultSets,
        targetReps: ex.defaultReps,
        restSeconds: ex.defaultRestSeconds,
        notes: ''
      }
    ]);
    setIsPickerOpen(false);
  };

  const handleRemoveExercise = (idx: number) => {
    setExercises(exercises.filter((_, i) => i !== idx));
  };

  const handleMoveExercise = (idx: number, direction: 'up' | 'down') => {
    const targetIdx = direction === 'up' ? idx - 1 : idx + 1;
    if (targetIdx < 0 || targetIdx >= exercises.length) return;
    const updated = [...exercises];
    const temp = updated[idx];
    updated[idx] = updated[targetIdx];
    updated[targetIdx] = temp;
    setExercises(updated);
  };

  const handleUpdateExercise = (idx: number, updates: Partial<WorkoutRoutineExercise>) => {
    const updated = [...exercises];
    updated[idx] = { ...updated[idx], ...updates };
    setExercises(updated);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || exercises.length === 0) return;

    soundManager.playChime('success');
    addWorkoutTemplate({
      name: name.trim(),
      description: description.trim(),
      icon: icon || '💪',
      movementPatterns: selectedPatterns,
      estimatedMinutes: Math.max(5, estimatedMinutes),
      exercises,
      linkedSkillId: 'body',
      linkedTargetId: linkedTargetId || null,
      warmupNotes: warmupNotes.trim(),
      cooldownNotes: cooldownNotes.trim()
    });
    onClose();
  };

  const filteredLibrary = state.exerciseLibrary.filter(ex => {
    if (pickerPattern !== 'all' && ex.pattern !== pickerPattern) return false;
    if (pickerSearch.trim()) {
      const q = pickerSearch.toLowerCase();
      return ex.name.toLowerCase().includes(q) || ex.primaryMuscle.toLowerCase().includes(q);
    }
    return true;
  });

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="workout-template-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 overflow-y-auto"
    >
      <div className="relative w-full max-w-2xl my-auto rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] p-5 sm:p-6 text-[var(--text-primary)] max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)] gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-xl shrink-0">
              {icon}
            </div>
            <div className="min-w-0">
              <h3 id="workout-template-title" className="text-base font-semibold tracking-tight truncate">
                {initialTemplate ? 'Edit Workout Routine' : 'Create Workout Routine'}
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Define exercises, sets, rest intervals, and linked targets
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close modal"
            onClick={onClose}
            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] transition-colors shrink-0"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="overflow-y-auto flex-1 py-4 space-y-4 pr-1">
          {/* Routine Name & Icon */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Routine Title *
            </label>
            <div className="flex items-center gap-2">
              <input
                type="text"
                aria-label="Routine icon"
                value={icon}
                onChange={e => setIcon(e.target.value)}
                className="w-12 min-h-[44px] text-center text-xl rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] focus:border-[var(--primary)] outline-hidden"
                maxLength={2}
              />
              <input
                type="text"
                placeholder="e.g. Upper Body Strength & Core"
                value={name}
                onChange={e => setName(e.target.value)}
                required
                className="flex-1 min-h-[44px] px-3.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
            {/* Quick Icon Selector */}
            <div className="flex items-center gap-1.5 pt-1 overflow-x-auto pb-1">
              {COMMON_ICONS.map(ic => (
                <button
                  type="button"
                  key={ic}
                  aria-label={`Select routine icon ${ic}`}
                  onClick={() => setIcon(ic)}
                  className={`min-w-[44px] min-h-[44px] rounded-xl text-base flex items-center justify-center transition-colors border shrink-0 ${
                    icon === ic
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--bg-raised)] border-[var(--border-subtle)] hover:border-[var(--text-muted)]'
                  }`}
                >
                  {ic}
                </button>
              ))}
            </div>
          </div>

          {/* Description */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Description &amp; Objective
            </label>
            <textarea
              rows={2}
              placeholder="e.g. Focused on compound pushing volume and shoulder stability."
              value={description}
              onChange={e => setDescription(e.target.value)}
              className="w-full p-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden resize-none"
            />
          </div>

          {/* Movement Patterns & Duration */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Movement Patterns
              </label>
              <div className="flex flex-wrap gap-1.5">
                {ALL_PATTERNS.map(p => {
                  const isSelected = selectedPatterns.includes(p.id);
                  return (
                    <button
                      type="button"
                      key={p.id}
                      onClick={() => togglePattern(p.id)}
                      className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors border ${
                        isSelected
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--bg-raised)] text-[var(--text-muted)] hover:text-[var(--text-primary)] border-[var(--border-subtle)]'
                      }`}
                    >
                      {p.label}
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Estimated Duration (Minutes)
              </label>
              <div className="flex items-center gap-2">
                <input
                  type="number"
                  min={5}
                  max={180}
                  step={5}
                  value={estimatedMinutes}
                  onChange={e => setEstimatedMinutes(parseInt(e.target.value) || 20)}
                  className="w-24 min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-center font-mono tabular-nums font-semibold text-sm text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                />
                <span className="text-xs text-[var(--text-muted)]">mins total session</span>
              </div>
            </div>
          </div>

          {/* Linked Measurable Target */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Link to Measurable Target (Auto-Accumulates Progress)
            </label>
            <select
              value={linkedTargetId}
              onChange={e => setLinkedTargetId(e.target.value)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
            >
              <option value="">None (Stand-alone workout)</option>
              {state.measurableTargets
                .filter(t => t.category === 'fitness' || t.status === 'active')
                .map(t => (
                  <option key={t.id} value={t.id}>
                    {t.title} ({t.currentProgress}/{t.targetValue} {t.unit})
                  </option>
                ))}
            </select>
          </div>

          {/* Exercise Sequence Builder */}
          <div className="space-y-2 pt-2">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-1.5">
                <Dumbbell className="w-4 h-4 text-[var(--primary)]" />
                <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider tabular-nums">
                  Exercise Sequence ({exercises.length})
                </label>
              </div>
              <button
                type="button"
                onClick={() => setIsPickerOpen(true)}
                className="min-h-[44px] px-3.5 rounded-xl bg-[var(--bg-raised)] text-[var(--primary)] hover:border-[var(--primary)] text-xs font-semibold flex items-center gap-1.5 border border-[var(--border-subtle)] transition-colors"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Add Exercise</span>
              </button>
            </div>

            {exercises.length === 0 ? (
              <div className="p-6 rounded-2xl bg-[var(--bg-raised)] border border-dashed border-[var(--border-subtle)] text-center text-xs text-[var(--text-muted)]">
                No exercises added yet. Select &quot;Add Exercise&quot; to choose from the library.
              </div>
            ) : (
              <div className="space-y-2">
                {exercises.map((item, idx) => {
                  const ex = state.exerciseLibrary.find(e => e.id === item.exerciseId);
                  return (
                    <div
                      key={idx}
                      className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-2"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2 min-w-0">
                          <span className="w-6 h-6 rounded-full bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[11px] font-semibold tabular-nums flex items-center justify-center text-[var(--text-muted)] shrink-0">
                            {idx + 1}
                          </span>
                          <span className="text-base shrink-0">{ex?.icon || '💪'}</span>
                          <div className="min-w-0">
                            <h5 className="text-xs font-semibold text-[var(--text-primary)] truncate">
                              {ex?.name || item.exerciseId}
                            </h5>
                            <span className="text-[11px] text-[var(--text-muted)]">{ex?.primaryMuscle}</span>
                          </div>
                        </div>

                        <div className="flex items-center gap-1 shrink-0">
                          <button
                            type="button"
                            disabled={idx === 0}
                            onClick={() => handleMoveExercise(idx, 'up')}
                            aria-label="Move exercise up"
                            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-surface)] disabled:opacity-30"
                          >
                            <ArrowUp className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            disabled={idx === exercises.length - 1}
                            onClick={() => handleMoveExercise(idx, 'down')}
                            aria-label="Move exercise down"
                            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-surface)] disabled:opacity-30"
                          >
                            <ArrowDown className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleRemoveExercise(idx)}
                            aria-label="Remove exercise"
                            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-surface)]"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>

                      <div className="grid grid-cols-3 gap-2 pt-2 border-t border-[var(--border-subtle)]">
                        <div>
                          <span className="text-[10px] text-[var(--text-muted)] block mb-1">Sets</span>
                          <input
                            type="number"
                            min={1}
                            max={10}
                            value={item.sets}
                            onChange={e =>
                              handleUpdateExercise(idx, { sets: parseInt(e.target.value) || 1 })
                            }
                            className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-xs font-semibold text-[var(--text-primary)]"
                          />
                        </div>
                        <div>
                          <span className="text-[10px] text-[var(--text-muted)] block mb-1">Target Reps</span>
                          <input
                            type="number"
                            min={1}
                            max={200}
                            value={item.targetReps}
                            onChange={e =>
                              handleUpdateExercise(idx, { targetReps: parseInt(e.target.value) || 1 })
                            }
                            className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-xs font-semibold text-[var(--text-primary)]"
                          />
                        </div>
                        <div>
                          <span className="text-[10px] text-[var(--text-muted)] block mb-1">Rest (sec)</span>
                          <input
                            type="number"
                            min={15}
                            step={15}
                            max={300}
                            value={item.restSeconds}
                            onChange={e =>
                              handleUpdateExercise(idx, { restSeconds: parseInt(e.target.value) || 60 })
                            }
                            className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-xs font-semibold text-[var(--text-primary)]"
                          />
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Warmup & Cooldown Notes */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2">
            <div className="space-y-1">
              <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Warm-up Recommendations
              </label>
              <textarea
                rows={2}
                placeholder="e.g. 2m wrist rolls, scapular pull-ups, arm circles"
                value={warmupNotes}
                onChange={e => setWarmupNotes(e.target.value)}
                className="w-full p-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden resize-none"
              />
            </div>
            <div className="space-y-1">
              <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Cool-down &amp; Stretches
              </label>
              <textarea
                rows={2}
                placeholder="e.g. Overhead triceps stretch & child's pose"
                value={cooldownNotes}
                onChange={e => setCooldownNotes(e.target.value)}
                className="w-full p-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden resize-none"
              />
            </div>
          </div>

          {/* Submit Action */}
          <div className="pt-3 border-t border-[var(--border-subtle)] flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 rounded-xl text-xs font-semibold text-[var(--text-muted)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={exercises.length === 0}
              className="min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 disabled:opacity-50 flex items-center gap-1.5 transition-opacity"
            >
              <Check className="w-4 h-4" />
              <span>Save Routine</span>
            </button>
          </div>
        </form>

        {/* Nested Exercise Selector Drawer */}
        {isPickerOpen && (
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Select Exercise"
            className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/80"
          >
            <div className="w-full max-w-md max-h-[85vh] rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] p-5 flex flex-col text-[var(--text-primary)]">
              <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
                <h4 className="text-sm font-semibold">Select Exercise</h4>
                <button
                  type="button"
                  aria-label="Close exercise picker"
                  onClick={() => setIsPickerOpen(false)}
                  className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-raised)]"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="py-3 space-y-2">
                <input
                  type="text"
                  placeholder="Search exercise..."
                  value={pickerSearch}
                  onChange={e => setPickerSearch(e.target.value)}
                  className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] outline-hidden focus:border-[var(--primary)]"
                />
                <div className="flex gap-1.5 overflow-x-auto pb-1">
                  {['all', 'push', 'pull', 'legs', 'core', 'cardio', 'mobility'].map(p => (
                    <button
                      type="button"
                      key={p}
                      onClick={() => setPickerPattern(p)}
                      className={`min-h-[44px] px-3 rounded-xl text-[11px] font-semibold capitalize shrink-0 border ${
                        pickerPattern === p
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--bg-raised)] text-[var(--text-muted)] border-[var(--border-subtle)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      {p}
                    </button>
                  ))}
                </div>
              </div>

              <div className="overflow-y-auto flex-1 space-y-1.5 pr-1 max-h-[50vh]">
                {filteredLibrary.map(ex => (
                  <button
                    type="button"
                    key={ex.id}
                    onClick={() => handleAddExerciseFromPicker(ex)}
                    className="w-full min-h-[44px] p-3 rounded-xl bg-[var(--bg-raised)] hover:border-[var(--primary)] border border-[var(--border-subtle)] flex items-center justify-between text-left transition-colors"
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span className="text-xl shrink-0">{ex.icon}</span>
                      <div className="min-w-0">
                        <div className="text-xs font-semibold text-[var(--text-primary)] truncate">
                          {ex.name}
                        </div>
                        <span className="text-[11px] text-[var(--text-muted)]">
                          {ex.primaryMuscle} • {ex.equipment}
                        </span>
                      </div>
                    </div>
                    <span className="text-xs text-[var(--primary)] font-semibold shrink-0">+ Select</span>
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
