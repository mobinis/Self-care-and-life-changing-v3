import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { X, Trash2, Check, ArrowRight, Anchor, Star, Tag, Clock } from 'lucide-react';
import { NodeItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';

interface SkillEditorModalProps {
  isOpen: boolean;
  onClose: () => void;
  skillToEdit?: NodeItem | null;
  defaultParentId?: string;
}

const PRESET_SKILL_EMOJIS = [
  '🌱', '⭐', '⚡', '🔥', '🎯', '📖', '✍️', '💧',
  '🧘', '🏋️', '🏃', '🎨', '💻', '🎸', '🗣️', '🛡️',
  '🧩', '🌙', '☀️', '🍵', '🧹', '🚶', '🍎', '💤'
];

export const SkillEditorModal: React.FC<SkillEditorModalProps> = ({
  isOpen,
  onClose,
  skillToEdit,
  defaultParentId = 'learn'
}) => {
  const { addSkillNode, updateSkillNode, deleteSkillNode, moveSkillNode, state, showToast } = useApp();

  const [name, setName] = useState('');
  const [emoji, setEmoji] = useState('🌱');
  const [parentId, setParentId] = useState(defaultParentId);
  const [nature, setNature] = useState<'skill' | 'technique' | 'concept' | 'course' | 'habit'>('skill');
  const [importance, setImportance] = useState<'critical' | 'high' | 'medium' | 'low'>('medium');
  const [kind, setKind] = useState<'check' | 'count' | 'step' | 'quit'>('check');
  const [goal, setGoal] = useState<number>(1);
  const [unit, setUnit] = useState<string>('');
  const [routineTime, setRoutineTime] = useState<'morning' | 'afternoon' | 'evening' | 'anytime'>('morning');
  const [anchor, setAnchor] = useState('');
  const [note, setNote] = useState('');
  const [whyLearn, setWhyLearn] = useState('');
  const [lifeBenefits, setLifeBenefits] = useState('');
  const [masteryLevel, setMasteryLevel] = useState<number>(3);
  const [linkedTimeBlockId, setLinkedTimeBlockId] = useState<string>('');
  const [confirmDelete, setConfirmDelete] = useState<boolean>(false);

  // Pillars and available parent candidates
  const rootPillars = state.nodes.filter(n => n.p === '0');
  const potentialParentSkills = state.nodes.filter(n => n.p !== '0' && (!skillToEdit || n.id !== skillToEdit.id));

  useEffect(() => {
    setConfirmDelete(false);
    if (skillToEdit) {
      setName(skillToEdit.n);
      setEmoji(skillToEdit.e || '🌱');
      setParentId(skillToEdit.p);
      setNature(skillToEdit.nature || 'skill');
      setImportance(skillToEdit.importance || 'medium');
      setKind(skillToEdit.k || 'check');
      setGoal(skillToEdit.g || 1);
      setUnit(skillToEdit.u || '');
      setRoutineTime(skillToEdit.routineTime || 'morning');
      setAnchor(skillToEdit.ifThenAnchor || '');
      setNote(skillToEdit.note || '');
      setWhyLearn(skillToEdit.whyLearn || '');
      setLifeBenefits(skillToEdit.lifeBenefits || '');
      setMasteryLevel(skillToEdit.masteryLevel ?? 3);
      setLinkedTimeBlockId(skillToEdit.linkedTimeBlockId || '');
    } else {
      setName('');
      setEmoji('🌱');
      setParentId(defaultParentId);
      setNature('skill');
      setImportance('medium');
      setKind('check');
      setGoal(1);
      setUnit('');
      setRoutineTime('morning');
      setAnchor('');
      setNote('');
      setWhyLearn('');
      setLifeBenefits('');
      setMasteryLevel(3);
      setLinkedTimeBlockId('');
    }
  }, [skillToEdit, defaultParentId, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;

    if (skillToEdit) {
      const updates: Partial<NodeItem> = {
        n: name.trim(),
        e: emoji,
        p: parentId,
        nature,
        importance,
        k: kind,
        g: goal,
        u: unit.trim() || undefined,
        routineTime,
        ifThenAnchor: anchor.trim() || null,
        note: note.trim() || undefined,
        whyLearn: whyLearn.trim() || undefined,
        lifeBenefits: lifeBenefits.trim() || undefined,
        masteryLevel,
        linkedTimeBlockId: linkedTimeBlockId.trim() || undefined
      };
      updateSkillNode(skillToEdit.id, updates);
      if (skillToEdit.p !== parentId) {
        moveSkillNode(skillToEdit.id, parentId);
      }
    } else {
      addSkillNode({
        p: parentId,
        e: emoji,
        n: name.trim(),
        k: kind,
        g: goal,
        u: unit.trim() || undefined,
        nature,
        importance,
        routineTime,
        ifThenAnchor: anchor.trim() || null,
        note: note.trim() || undefined,
        whyLearn: whyLearn.trim() || undefined,
        lifeBenefits: lifeBenefits.trim() || undefined,
        masteryLevel,
        linkedTimeBlockId: linkedTimeBlockId.trim() || undefined
      });
      showToast(`Added '${name.trim()}' (+15 XP)`);
    }
    onClose();
  };

  const handleDelete = () => {
    if (!skillToEdit) return;
    deleteSkillNode(skillToEdit.id);
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
      <div className="w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)] max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2">
            <EntityIcon icon={emoji} sizeClass="w-8 h-8" textClass="text-2xl" />
            <div>
              <h2 className="text-base font-semibold tracking-tight text-[var(--text)]">
                {skillToEdit ? 'Edit Skill / Habit' : 'Add Skill or Habit'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                {skillToEdit ? 'Adjust details, parents, or targets' : 'Create a root skill or nested technique'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            aria-label="Close skill editor"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          {/* Skill Name */}
          <div className="flex flex-col gap-1.5">
            <label className="text-xs font-medium text-[var(--text-2)]">
              Skill Name <span className="text-[var(--ember-text)]">*</span>
            </label>
            <input
              type="text"
              required
              value={name}
              onChange={e => setName(e.target.value)}
              placeholder="e.g. Daily Meditation, Deep Reading, Pushups..."
              className="w-full min-h-[44px] px-3.5 py-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
            />
          </div>

          {/* Parent Pillar or Parent Skill Selection */}
          <div className="flex flex-col gap-1.5">
            <label className="text-xs font-medium text-[var(--text-2)]">
              Parent Domain / Skill
            </label>
            <select
              value={parentId}
              onChange={e => setParentId(e.target.value)}
              className="w-full min-h-[44px] px-3.5 py-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
            >
              <optgroup label="Life Pillars (Root Level)">
                {rootPillars.map(pillar => (
                  <option key={pillar.id} value={pillar.id}>
                    {pillar.n} {pillar.isCustom ? '(Custom)' : ''}
                  </option>
                ))}
              </optgroup>
              {potentialParentSkills.length > 0 && (
                <optgroup label="Existing Skills (Nest as Sub-skill)">
                  {potentialParentSkills.map(s => (
                    <option key={s.id} value={s.id}>
                      ↳ {s.n}
                    </option>
                  ))}
                </optgroup>
              )}
            </select>
          </div>

          {/* Icon / Custom Logo Picker */}
          <div className="flex flex-col gap-1.5">
            <label className="text-xs font-medium text-[var(--text-2)]">
              Custom Logo / Icon
            </label>
            <CustomMediaPicker
              showIconPicker={true}
              showAudioPicker={false}
              defaultIcon="🌱"
              currentIconUrl={emoji}
              onSelectIcon={(url) => {
                soundManager.playChime('click');
                setEmoji(url);
              }}
            />
          </div>

          {/* Nature & Importance */}
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Item Nature
              </label>
              <select
                value={nature}
                onChange={e => setNature(e.target.value as any)}
                className="w-full min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
              >
                <option value="skill">Skill</option>
                <option value="technique">Technique</option>
                <option value="concept">Concept</option>
                <option value="course">Course</option>
                <option value="habit">Habit</option>
              </select>
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Importance
              </label>
              <select
                value={importance}
                onChange={e => setImportance(e.target.value as any)}
                className="w-full min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
              >
                <option value="critical">Critical</option>
                <option value="high">High</option>
                <option value="medium">Medium</option>
                <option value="low">Low</option>
              </select>
            </div>
          </div>

          {/* Tracking Mode & Routine Window */}
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Tracking Mode
              </label>
              <select
                value={kind}
                onChange={e => setKind(e.target.value as any)}
                className="w-full min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
              >
                <option value="check">Checkmark (1 tap)</option>
                <option value="count">Count Stepper (+/-)</option>
                <option value="step">Step Levels</option>
                <option value="quit">Quit / Avoid</option>
              </select>
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Routine Window
              </label>
              <select
                value={routineTime}
                onChange={e => setRoutineTime(e.target.value as any)}
                className="w-full min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
              >
                <option value="morning">Morning</option>
                <option value="afternoon">Afternoon</option>
                <option value="evening">Evening</option>
                <option value="anytime">Flexible</option>
              </select>
            </div>
          </div>

          {kind === 'count' && (
            <div className="grid grid-cols-2 gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
              <div className="flex flex-col gap-1">
                <label className="text-[11px] font-medium text-[var(--text-2)]">Daily Target Count</label>
                <input
                  type="number"
                  min={1}
                  max={999}
                  value={goal}
                  onChange={e => setGoal(Math.max(1, parseInt(e.target.value) || 1))}
                  className="w-full min-h-[44px] px-3 py-1.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] font-mono tabular-nums"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[11px] font-medium text-[var(--text-2)]">Unit Label</label>
                <input
                  type="text"
                  value={unit}
                  onChange={e => setUnit(e.target.value)}
                  placeholder="e.g. glasses, reps, pages"
                  className="w-full min-h-[44px] px-3 py-1.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </div>
            </div>
          )}

          {/* Habit Stacking Anchor Trigger (If-Then Trigger) */}
          <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between gap-2">
              <label className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
                <Anchor className="w-3.5 h-3.5 text-[var(--warn)]" />
                <span>Habit Stacking Anchor Trigger</span>
              </label>
              <span className="text-[11px] text-[var(--warn)] font-medium">"After [X], I will [Y]"</span>
            </div>

            <div className="flex flex-wrap gap-1.5">
              {[
                { label: 'Morning Beverage', text: 'Right after pouring morning coffee or tea' },
                { label: 'Post Workout', text: 'Immediately after concluding daily movement or workout' },
                { label: 'Deep Work Block', text: 'Right after completing scheduled deep work focus block' },
                { label: 'After Lunch', text: 'Right after finishing midday meal' },
                { label: 'Evening Wind-down', text: 'Right before bedtime wind-down ritual' }
              ].map(preset => (
                <button
                  key={preset.label}
                  type="button"
                  onClick={() => setAnchor(preset.text)}
                  className={`min-h-[44px] text-xs font-medium px-2.5 py-1.5 rounded-lg border transition-colors ${
                    anchor === preset.text
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                  }`}
                >
                  {preset.label}
                </button>
              ))}
            </div>

            <input
              type="text"
              value={anchor}
              onChange={e => setAnchor(e.target.value)}
              placeholder="e.g. Right after pouring morning tea..."
              className="w-full min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
            />
          </div>

          {/* Skill Mastery Level Slider (0 to 10) */}
          <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2">
            <div className="flex items-center justify-between">
              <label className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
                <Star className="w-3.5 h-3.5 text-[var(--warn)]" />
                <span>Skill Mastery Level ({masteryLevel}/10)</span>
              </label>
              <span className="text-[11px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] font-mono tabular-nums">
                {masteryLevel <= 2 && 'Novice'}
                {masteryLevel >= 3 && masteryLevel <= 5 && 'Practitioner'}
                {masteryLevel >= 6 && masteryLevel <= 8 && 'Advanced'}
                {masteryLevel >= 9 && 'Mastered'}
              </span>
            </div>
            <input
              type="range"
              min={0}
              max={10}
              step={1}
              value={masteryLevel}
              onChange={e => setMasteryLevel(parseInt(e.target.value) || 0)}
              className="w-full h-2 rounded-lg bg-[var(--surface-sunken)] accent-[var(--ember)] cursor-pointer"
            />
            <div className="flex justify-between text-[10px] text-[var(--text-2)] font-mono tabular-nums px-0.5">
              <span>0 (Beginner)</span>
              <span>5 (Consistent)</span>
              <span>10 (Mastered)</span>
            </div>
          </div>

          {/* Motivation & Core Value */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Why I Want to Learn This
              </label>
              <textarea
                value={whyLearn}
                onChange={e => setWhyLearn(e.target.value)}
                rows={2}
                placeholder="Core motivation and deep driving reason..."
                className="w-full px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)] resize-none"
              />
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Key Life Benefits & Core Value
              </label>
              <textarea
                value={lifeBenefits}
                onChange={e => setLifeBenefits(e.target.value)}
                rows={2}
                placeholder="Real-world advantages, clarity, energy..."
                className="w-full px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)] resize-none"
              />
            </div>
          </div>

          {/* Notes */}
          <div className="flex flex-col gap-1.5">
            <label className="text-xs font-medium text-[var(--text-2)]">
              Personal Notes & Form Cues <span className="text-[11px] text-[var(--text-3)]">(Optional)</span>
            </label>
            <textarea
              value={note}
              onChange={e => setNote(e.target.value)}
              rows={2}
              placeholder="Key cues, instructions, or reflections..."
              className="w-full px-3.5 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)] resize-none"
            />
          </div>

          {/* Action buttons */}
          <div className="flex items-center justify-between pt-2 border-t border-[var(--line)] gap-2 flex-wrap">
            {skillToEdit ? (
              confirmDelete ? (
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={handleDelete}
                    className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--danger)] text-[var(--on-danger)] text-xs font-semibold"
                  >
                    Confirm delete
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDelete(false)}
                    className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
                  >
                    Cancel
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => setConfirmDelete(true)}
                  className="min-h-[44px] px-3.5 py-2 rounded-[10px] text-xs font-medium text-[var(--danger)] hover:bg-[var(--surface-sunken)] transition-colors flex items-center gap-1.5"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Delete</span>
                </button>
              )
            ) : (
              <div />
            )}

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onClose}
                className="min-h-[44px] px-4 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="min-h-[44px] px-4 py-2 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] transition-opacity flex items-center gap-1.5"
              >
                <Check className="w-3.5 h-3.5" />
                <span>{skillToEdit ? 'Update Skill' : 'Create Skill'}</span>
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};
