import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { NodeItem } from '../../types';
import {
  Check,
  Plus,
  Trash2,
  Edit2,
  X,
  Star,
  Clock,
  Sparkles,
  ChevronDown,
  ChevronRight,
  Anchor,
  HelpCircle,
  Save
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';

interface EditDailyChecklistModalProps {
  isOpen: boolean;
  onClose: () => void;
}

const EMOJI_PRESETS = [
  '💧', '🧘', '🏃', '🥦', '🦷', '🧼', '📖', '💻', '✍️', '🤲', '📿', '🌙',
  '📵', '🧠', '☕', '🍎', '🏋️', '🎯', '🌱', '☀️', '🚶', '🔋', '🛡️', '✨'
];

const PILLAR_OPTIONS = [
  { id: 'body', label: 'Body & Vitality', icon: '💪' },
  { id: 'learn', label: 'Learn & Wisdom', icon: '🧠' },
  { id: 'build', label: 'Build & Deep Work', icon: '🛠️' },
  { id: 'mind', label: 'Mind & Mindfulness', icon: '🧘' },
  { id: 'care', label: 'Self-Care & Hygiene', icon: '🧼' },
  { id: 'faith', label: 'Faith & Soul', icon: '🤲' }
];

export const EditDailyChecklistModal: React.FC<EditDailyChecklistModalProps> = ({ isOpen, onClose }) => {
  const {
    state,
    addSkillNode,
    updateSkillNode,
    deleteSkillNode,
    toggleLowEnergyEssential,
    showToast
  } = useApp();

  const [activeTab, setActiveTab] = useState<'all' | 'morning' | 'afternoon' | 'evening' | 'anytime'>('all');
  const [editingHabitId, setEditingHabitId] = useState<string | null>(null);
  const [isCreatingNew, setIsCreatingNew] = useState<boolean>(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  // Form State
  const [formName, setFormName] = useState('');
  const [formEmoji, setFormEmoji] = useState('✨');
  const [formParent, setFormParent] = useState('body');
  const [formKind, setFormKind] = useState<'check' | 'count'>('check');
  const [formGoal, setFormGoal] = useState<number>(1);
  const [formUnit, setFormUnit] = useState('times');
  const [formRoutineTime, setFormRoutineTime] = useState<'morning' | 'afternoon' | 'evening' | 'anytime'>('morning');
  const [formImportance, setFormImportance] = useState<'critical' | 'high' | 'medium' | 'low'>('medium');
  const [formAnchor, setFormAnchor] = useState('');

  if (!isOpen) return null;

  const allHabits = state.nodes.filter(n => n.p !== '0');
  const filteredHabits = allHabits.filter(h => {
    if (activeTab === 'all') return true;
    return (h.routineTime || 'anytime') === activeTab;
  });

  const handleStartEdit = (habit: NodeItem) => {
    soundManager.playChime('click');
    setConfirmDeleteId(null);
    setEditingHabitId(habit.id);
    setIsCreatingNew(false);
    setFormName(habit.n);
    setFormEmoji(habit.e || '✨');
    setFormParent(habit.p || 'body');
    setFormKind(habit.k === 'count' ? 'count' : 'check');
    setFormGoal(habit.g || 1);
    setFormUnit(habit.u || 'times');
    setFormRoutineTime(habit.routineTime || 'morning');
    setFormImportance(habit.importance || 'medium');
    setFormAnchor(habit.ifThenAnchor || '');
  };

  const handleStartCreate = () => {
    soundManager.playChime('click');
    setConfirmDeleteId(null);
    setEditingHabitId(null);
    setIsCreatingNew(true);
    setFormName('');
    setFormEmoji('✨');
    setFormParent('body');
    setFormKind('check');
    setFormGoal(1);
    setFormUnit('times');
    setFormRoutineTime('morning');
    setFormImportance('medium');
    setFormAnchor('');
  };

  const handleSaveForm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!formName.trim()) {
      showToast('Please enter a habit name');
      return;
    }

    if (isCreatingNew) {
      addSkillNode({
        p: formParent,
        e: formEmoji || '✨',
        n: formName.trim(),
        k: formKind,
        g: formKind === 'count' ? Math.max(1, formGoal) : 1,
        u: formKind === 'count' ? formUnit.trim() || 'times' : undefined,
        routineTime: formRoutineTime,
        importance: formImportance,
        ifThenAnchor: formAnchor.trim() || undefined,
        nature: 'habit'
      });
      showToast(`Added habit "${formName.trim()}"`);
    } else if (editingHabitId) {
      updateSkillNode(editingHabitId, {
        n: formName.trim(),
        e: formEmoji || '✨',
        p: formParent,
        k: formKind,
        g: formKind === 'count' ? Math.max(1, formGoal) : 1,
        u: formKind === 'count' ? formUnit.trim() || 'times' : undefined,
        routineTime: formRoutineTime,
        importance: formImportance,
        ifThenAnchor: formAnchor.trim() || undefined
      });
      showToast('Habit updated');
    }

    setEditingHabitId(null);
    setIsCreatingNew(false);
  };

  const handleConfirmDelete = (id: string) => {
    soundManager.playChime('click');
    deleteSkillNode(id);
    if (editingHabitId === id) {
      setEditingHabitId(null);
    }
    setConfirmDeleteId(null);
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3.5 sm:p-4">
      <div className="w-full max-w-xl max-h-[92vh] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] flex flex-col overflow-hidden text-[var(--text)]">
        {/* Header */}
        <div className="p-4 border-b border-[var(--line)] flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ember)]">
              <Check className="w-4 h-4" />
            </div>
            <div>
              <h3 className="text-base font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
                <span>Customize Daily Checklist</span>
                <span className="text-[11px] font-mono tabular-nums font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]">
                  {allHabits.length} habits
                </span>
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Add, edit targets, and designate low-energy essentials
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close checklist editor"
            className="min-h-[44px] min-w-[44px] rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Sub-tabs / Filter & Add New Habit button */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-2 p-3 bg-[var(--surface-sunken)] border-b border-[var(--line)]">
          <div className="flex items-center gap-1 overflow-x-auto w-full sm:w-auto p-0.5">
            {(['all', 'morning', 'afternoon', 'evening', 'anytime'] as const).map(tab => (
              <button
                key={tab}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab(tab);
                }}
                className={`min-h-[44px] py-1.5 px-3 rounded-[10px] text-xs font-medium capitalize whitespace-nowrap transition-colors ${
                  activeTab === tab
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {tab}
              </button>
            ))}
          </div>

          {!isCreatingNew && !editingHabitId && (
            <button
              type="button"
              onClick={handleStartCreate}
              className="w-full sm:w-auto min-h-[44px] py-2 px-3.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center justify-center gap-1.5 transition-opacity"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add New Habit</span>
            </button>
          )}
        </div>

        {/* Modal Scrollable Body */}
        <div className="flex-1 overflow-y-auto p-4 flex flex-col gap-3">
          {/* Create or Edit Habit Form Drawer */}
          {(isCreatingNew || editingHabitId) && (
            <form onSubmit={handleSaveForm} className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] flex flex-col gap-3.5">
              <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
                <span className="text-xs font-semibold text-[var(--ember-text)] uppercase tracking-wider flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>{isCreatingNew ? 'Create New Daily Habit' : 'Edit Habit Properties'}</span>
                </span>
                <button
                  type="button"
                  onClick={() => {
                    setIsCreatingNew(false);
                    setEditingHabitId(null);
                  }}
                  className="min-h-[44px] px-3 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
              </div>

              {/* Emoji Picker & Custom Logo Upload */}
              <div className="flex flex-col gap-1.5">
                <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                  Habit Icon / Custom Logo
                </label>
                <CustomMediaPicker
                  showIconPicker={true}
                  showAudioPicker={false}
                  defaultIcon="✨"
                  currentIconUrl={formEmoji}
                  onSelectIcon={(url) => {
                    soundManager.playChime('click');
                    setFormEmoji(url);
                  }}
                />
              </div>

              {/* Name & Pillar */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="flex flex-col gap-1">
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Habit Name *
                  </label>
                  <input
                    type="text"
                    required
                    value={formName}
                    onChange={e => setFormName(e.target.value)}
                    placeholder="e.g. Drink 2L Fresh Water"
                    className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>

                <div className="flex flex-col gap-1">
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Parent Pillar
                  </label>
                  <select
                    value={formParent}
                    onChange={e => setFormParent(e.target.value)}
                    className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    {PILLAR_OPTIONS.map(p => (
                      <option key={p.id} value={p.id}>
                        {p.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {/* Kind (Check vs Count) */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div className="flex flex-col gap-1">
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Tracking Mode
                  </label>
                  <select
                    value={formKind}
                    onChange={e => setFormKind(e.target.value as any)}
                    className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    <option value="check">Single 1-Tap Checkbox</option>
                    <option value="count">Count Stepper (e.g. 5x)</option>
                  </select>
                </div>

                {formKind === 'count' && (
                  <>
                    <div className="flex flex-col gap-1">
                      <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                        Daily Target Count
                      </label>
                      <input
                        type="number"
                        min={1}
                        value={formGoal}
                        onChange={e => setFormGoal(Math.max(1, parseInt(e.target.value) || 1))}
                        className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] text-center font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                      />
                    </div>

                    <div className="flex flex-col gap-1">
                      <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                        Unit Label
                      </label>
                      <input
                        type="text"
                        value={formUnit}
                        onChange={e => setFormUnit(e.target.value)}
                        placeholder="e.g. times, glasses, reps"
                        className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                      />
                    </div>
                  </>
                )}
              </div>

              {/* Routine Time & Importance */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="flex flex-col gap-1">
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Routine Window
                  </label>
                  <select
                    value={formRoutineTime}
                    onChange={e => setFormRoutineTime(e.target.value as any)}
                    className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    <option value="morning">Morning</option>
                    <option value="afternoon">Afternoon</option>
                    <option value="evening">Evening</option>
                    <option value="anytime">Anytime</option>
                  </select>
                </div>

                <div className="flex flex-col gap-1">
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Importance Tier
                  </label>
                  <select
                    value={formImportance}
                    onChange={e => setFormImportance(e.target.value as any)}
                    className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    <option value="critical">Critical Keystone (Anchor)</option>
                    <option value="high">High Priority</option>
                    <option value="medium">Medium</option>
                    <option value="low">Low / Optional</option>
                  </select>
                </div>
              </div>

              {/* If-Then Anchor Trigger Cue */}
              <div className="flex flex-col gap-1">
                <label className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider flex items-center gap-1">
                  <Anchor className="w-3 h-3 text-[var(--warn)]" />
                  <span>If-Then Anchor Cue (Habit Stacking)</span>
                </label>
                <input
                  type="text"
                  value={formAnchor}
                  onChange={e => setFormAnchor(e.target.value)}
                  placeholder="e.g. After pouring my morning coffee, I will..."
                  className="min-h-[44px] p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              {/* Form Action Buttons */}
              <div className="flex items-center justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => {
                    setIsCreatingNew(false);
                    setEditingHabitId(null);
                  }}
                  className="min-h-[44px] py-2 px-3.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] py-2 px-5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity"
                >
                  <Save className="w-3.5 h-3.5" />
                  <span>{isCreatingNew ? 'Save New Habit' : 'Apply Changes'}</span>
                </button>
              </div>
            </form>
          )}

          {/* Habit Items List */}
          <div className="flex flex-col gap-2">
            {filteredHabits.map(habit => {
              const isEssential = state.lowEnergyEssentialIds.includes(habit.id);
              const parentPillar = PILLAR_OPTIONS.find(p => p.id === habit.p);

              return (
                <div
                  key={habit.id}
                  className={`p-3 rounded-xl border transition-colors flex items-center justify-between gap-3 ${
                    editingHabitId === habit.id
                      ? 'border-[var(--ember)] bg-[var(--surface-sunken)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="shrink-0 p-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                      <EntityIcon icon={habit.e || '✨'} sizeClass="w-7 h-7" textClass="text-2xl" />
                    </span>
                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-xs font-semibold text-[var(--text)] truncate">
                          {habit.n}
                        </span>
                        {habit.importance === 'critical' && (
                          <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)] text-[var(--ember-text)] font-medium">
                            Critical
                          </span>
                        )}
                        <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] font-medium capitalize">
                          {habit.routineTime || 'anytime'}
                        </span>
                        {parentPillar && (
                          <span className="text-[10px] text-[var(--text-2)]">
                            {parentPillar.label.split(' ')[0]}
                          </span>
                        )}
                      </div>

                      {habit.ifThenAnchor ? (
                        <div className="text-[11px] text-[var(--warn)] mt-0.5 truncate">
                          Cue: {habit.ifThenAnchor}
                        </div>
                      ) : (
                        <div className="text-[11px] text-[var(--text-2)] font-mono tabular-nums mt-0.5">
                          {habit.k === 'count' ? `Target: ${habit.g} ${habit.u || 'times'}/day` : 'Daily 1-tap check'}
                        </div>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => toggleLowEnergyEssential(habit.id)}
                      aria-label={isEssential ? `Unmark ${habit.n} as low energy essential` : `Mark ${habit.n} as low energy essential`}
                      aria-pressed={isEssential}
                      className={`min-h-[44px] min-w-[44px] rounded-[10px] border flex items-center justify-center transition-colors ${
                        isEssential
                          ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember)]'
                          : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--warn)]'
                      }`}
                      title={isEssential ? 'Essential Habit (Starred)' : 'Mark as Low Energy Essential'}
                    >
                      <Star className={`w-3.5 h-3.5 ${isEssential ? 'fill-[var(--ember)]' : ''}`} />
                    </button>

                    <button
                      type="button"
                      onClick={() => handleStartEdit(habit)}
                      aria-label={`Edit habit ${habit.n}`}
                      className="min-h-[44px] min-w-[44px] rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
                      title="Edit Habit"
                    >
                      <Edit2 className="w-3.5 h-3.5" />
                    </button>

                    {confirmDeleteId === habit.id ? (
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => handleConfirmDelete(habit.id)}
                          aria-label={`Confirm delete ${habit.n}`}
                          className="min-h-[44px] px-2.5 rounded-[10px] bg-[var(--danger)] text-white text-xs font-medium"
                        >
                          Confirm
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(null)}
                          className="min-h-[44px] px-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteId(habit.id)}
                        aria-label={`Delete habit ${habit.n}`}
                        className="min-h-[44px] min-w-[44px] rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                        title="Delete Habit"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Footer */}
        <div className="p-3.5 border-t border-[var(--line)] flex items-center justify-between gap-2">
          <span className="text-xs text-[var(--text-2)] flex items-center gap-1.5">
            <Star className="w-3.5 h-3.5 text-[var(--ember)] fill-[var(--ember)]" />
            <span>Starred habits remain visible in Low Energy mode</span>
          </span>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="min-h-[44px] py-2 px-5 rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
