import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ExerciseMovementPattern, ExerciseCategory } from '../../types';
import { X, Plus, Trash2, Dumbbell, Check } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface CustomExerciseModalProps {
  isOpen: boolean;
  onClose: () => void;
}

const PATTERN_OPTIONS: { id: ExerciseMovementPattern; label: string }[] = [
  { id: 'push', label: 'Push' },
  { id: 'pull', label: 'Pull' },
  { id: 'legs', label: 'Legs' },
  { id: 'core', label: 'Core' },
  { id: 'cardio', label: 'Cardio' },
  { id: 'mobility', label: 'Mobility' },
];

const COMMON_ICONS = ['💪', '🧗', '🦵', '🛡️', '⚡', '🔥', '🧘', '💎', '🚣', '🏋️', '🤸', '🎯'];

export const CustomExerciseModal: React.FC<CustomExerciseModalProps> = ({ isOpen, onClose }) => {
  const { addCustomExercise } = useApp();

  const [name, setName] = useState('');
  const [pattern, setPattern] = useState<ExerciseMovementPattern>('push');
  const [category] = useState<ExerciseCategory>('calisthenics');
  const [primaryMuscle, setPrimaryMuscle] = useState('');
  const [equipment, setEquipment] = useState('Bodyweight');
  const [icon, setIcon] = useState('💪');
  const [defaultSets, setDefaultSets] = useState(3);
  const [defaultReps, setDefaultReps] = useState(12);
  const [defaultRestSeconds, setDefaultRestSeconds] = useState(60);
  const [formCues, setFormCues] = useState<string[]>(['']);

  if (!isOpen) return null;

  const handleAddCue = () => {
    setFormCues([...formCues, '']);
  };

  const handleUpdateCue = (idx: number, val: string) => {
    const updated = [...formCues];
    updated[idx] = val;
    setFormCues(updated);
  };

  const handleRemoveCue = (idx: number) => {
    setFormCues(formCues.filter((_, i) => i !== idx));
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !primaryMuscle.trim()) return;

    soundManager.playChime('click');
    addCustomExercise({
      name: name.trim(),
      pattern,
      category,
      primaryMuscle: primaryMuscle.trim(),
      equipment: equipment.trim() || 'Bodyweight',
      icon: icon || '💪',
      formCues: formCues.filter(c => c.trim().length > 0),
      defaultSets: Math.max(1, defaultSets),
      defaultReps: Math.max(1, defaultReps),
      defaultRestSeconds: Math.max(15, defaultRestSeconds)
    });
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="custom-exercise-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 overflow-y-auto"
    >
      <div className="relative w-full max-w-lg my-auto rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] p-5 sm:p-6 text-[var(--text-primary)] max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--ember)] flex items-center justify-center shrink-0">
              <Dumbbell className="w-5 h-5" />
            </div>
            <h3 id="custom-exercise-modal-title" className="text-base font-semibold tracking-tight">
              Create Custom Exercise
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="overflow-y-auto flex-1 py-4 space-y-4 pr-1">
          {/* Name & Icon */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Exercise Name *
            </label>
            <div className="flex items-center gap-2">
              <input
                type="text"
                aria-label="Exercise icon"
                value={icon}
                onChange={e => setIcon(e.target.value)}
                className="w-12 min-h-[44px] text-center text-xl rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] focus:border-[var(--primary)] outline-hidden"
                maxLength={2}
              />
              <input
                type="text"
                placeholder="e.g. Ring Archer Push-Ups"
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
                  onClick={() => setIcon(ic)}
                  aria-label={`Select icon ${ic}`}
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

          {/* Movement Pattern */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Movement Pattern
            </label>
            <div className="grid grid-cols-3 gap-1.5">
              {PATTERN_OPTIONS.map(p => (
                <button
                  type="button"
                  key={p.id}
                  onClick={() => setPattern(p.id)}
                  className={`min-h-[44px] px-2 rounded-xl text-xs font-semibold transition-colors text-center border ${
                    pattern === p.id
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--bg-raised)] text-[var(--text-muted)] hover:text-[var(--text-primary)] border-[var(--border-subtle)]'
                  }`}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>

          {/* Muscle & Equipment Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Primary Muscle *
              </label>
              <input
                type="text"
                placeholder="e.g. Chest, Lats, Quads"
                value={primaryMuscle}
                onChange={e => setPrimaryMuscle(e.target.value)}
                required
                className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Equipment
              </label>
              <input
                type="text"
                placeholder="e.g. Bodyweight, Rings, Dumbbells"
                value={equipment}
                onChange={e => setEquipment(e.target.value)}
                className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
          </div>

          {/* Defaults (Sets, Reps, Rest) */}
          <div className="grid grid-cols-3 gap-2">
            <div className="space-y-1.5">
              <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Default Sets
              </label>
              <input
                type="number"
                min={1}
                max={20}
                value={defaultSets}
                onChange={e => setDefaultSets(parseInt(e.target.value) || 1)}
                className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-sm font-semibold text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Target Reps / Sec
              </label>
              <input
                type="number"
                min={1}
                max={500}
                value={defaultReps}
                onChange={e => setDefaultReps(parseInt(e.target.value) || 1)}
                className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-sm font-semibold text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Rest (seconds)
              </label>
              <input
                type="number"
                min={15}
                step={15}
                max={300}
                value={defaultRestSeconds}
                onChange={e => setDefaultRestSeconds(parseInt(e.target.value) || 60)}
                className="w-full min-h-[44px] px-2 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-center font-mono tabular-nums text-sm font-semibold text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
              />
            </div>
          </div>

          {/* Form Cues */}
          <div className="space-y-1.5 pt-1">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Form Tips & Cues
              </label>
              <button
                type="button"
                onClick={handleAddCue}
                className="min-h-[44px] px-2.5 rounded-xl text-xs font-semibold text-[var(--primary)] hover:bg-[var(--bg-raised)] flex items-center gap-1 transition-colors"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Add Cue</span>
              </button>
            </div>
            <div className="space-y-2">
              {formCues.map((cue, idx) => (
                <div key={idx} className="flex items-center gap-1.5">
                  <span className="text-xs font-semibold tabular-nums text-[var(--text-muted)] w-5">{idx + 1}.</span>
                  <input
                    type="text"
                    placeholder="e.g. Keep ribcage pinned down without hyperextending"
                    value={cue}
                    onChange={e => handleUpdateCue(idx, e.target.value)}
                    className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] outline-hidden"
                  />
                  {formCues.length > 1 && (
                    <button
                      type="button"
                      onClick={() => handleRemoveCue(idx)}
                      aria-label={`Remove cue ${idx + 1}`}
                      className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-raised)] transition-colors"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              ))}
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
              className="min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 transition-opacity"
            >
              <Check className="w-4 h-4" />
              <span>Save Exercise</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
