import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { X, Trash2, Check, AlertTriangle } from 'lucide-react';
import { NodeItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';

interface PillarEditorModalProps {
  isOpen: boolean;
  onClose: () => void;
  pillarToEdit?: NodeItem | null;
}

const PRESET_COLORS = [
  { name: 'Body Green', hex: 'var(--cat-body)' },
  { name: 'Work Ochre', hex: 'var(--cat-work)' },
  { name: 'Mind Slate', hex: 'var(--cat-mind)' },
  { name: 'Learn Plum', hex: 'var(--cat-learn)' },
  { name: 'People Terracotta', hex: 'var(--cat-people)' },
  { name: 'Rest Stone', hex: 'var(--cat-rest)' },
  { name: 'Ember Signal', hex: 'var(--ember)' },
  { name: 'Verified Forest', hex: 'var(--ok)' },
];

export const PillarEditorModal: React.FC<PillarEditorModalProps> = ({
  isOpen,
  onClose,
  pillarToEdit
}) => {
  const { createPillar, updatePillar, deletePillar, state } = useApp();

  const [name, setName] = useState('');
  const [emoji, setEmoji] = useState('🏛️');
  const [color, setColor] = useState('var(--cat-body)');
  const [description, setDescription] = useState('');
  const [isConfirmDeleteOpen, setIsConfirmDeleteOpen] = useState(false);

  useEffect(() => {
    if (pillarToEdit) {
      setName(pillarToEdit.n);
      setEmoji(pillarToEdit.e || '🏛️');
      setColor(pillarToEdit.color || 'var(--cat-body)');
      setDescription(pillarToEdit.description || '');
    } else {
      setName('');
      setEmoji('🏛️');
      setColor('var(--cat-body)');
      setDescription('');
    }
    setIsConfirmDeleteOpen(false);
  }, [pillarToEdit, isOpen]);

  if (!isOpen) return null;

  const childSkillsCount = pillarToEdit
    ? state.nodes.filter(n => n.p === pillarToEdit.id).length
    : 0;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;

    if (pillarToEdit) {
      updatePillar(pillarToEdit.id, {
        n: name.trim(),
        e: emoji,
        color,
        description: description.trim()
      });
    } else {
      createPillar({
        name: name.trim(),
        emoji,
        color,
        description: description.trim()
      });
    }
    onClose();
  };

  const handleDelete = () => {
    if (!pillarToEdit) return;
    deletePillar(pillarToEdit.id);
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
      <div className="w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)] max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5">
            <EntityIcon icon={emoji} sizeClass="w-8 h-8" textClass="text-2xl" />
            <div>
              <h2 className="text-base font-medium tracking-tight text-[var(--text)]">
                {pillarToEdit ? 'Edit Life Pillar' : 'Create Custom Pillar'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                {pillarToEdit ? 'Update pillar attributes & colors' : 'Establish a new top-level domain for your skills'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            aria-label="Close pillar editor"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Delete Confirmation Step */}
        {isConfirmDeleteOpen ? (
          <div className="p-4 rounded-xl bg-[var(--danger)]/10 border border-[var(--danger)]/30 flex flex-col gap-3">
            <div className="flex items-center gap-2 text-[var(--danger)]">
              <AlertTriangle className="w-5 h-5 shrink-0" />
              <span className="text-sm font-medium">Remove Pillar &apos;{pillarToEdit?.n}&apos;?</span>
            </div>
            <p className="text-xs text-[var(--text)]">
              {childSkillsCount > 0 ? (
                <>
                  This pillar contains <strong className="tabular-nums">{childSkillsCount}</strong> active skills. All child skills and progress logs will be safely moved to the Unassigned Archive. No user data will be lost.
                </>
              ) : (
                'This pillar is empty and will be removed.'
              )}
            </p>
            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsConfirmDeleteOpen(false)}
                className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleDelete}
                className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--danger)] text-[var(--on-danger)] text-xs font-medium hover:opacity-90 flex items-center gap-1.5"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Confirm Removal</span>
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="flex flex-col gap-4">
            {/* Pillar Name */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Pillar Name <span className="text-[var(--ember-text)]">*</span>
              </label>
              <input
                type="text"
                required
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="e.g. Creative Arts, Career, Finance..."
                className="w-full min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)]"
              />
            </div>

            {/* Icon / Custom Logo Selector */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Custom Logo / Icon
              </label>
              <CustomMediaPicker
                showIconPicker={true}
                showAudioPicker={false}
                defaultIcon="🏛️"
                currentIconUrl={emoji}
                onSelectIcon={(url) => {
                  soundManager.playChime('click');
                  setEmoji(url);
                }}
              />
            </div>

            {/* Accent Color Swatches */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Accent Color
              </label>
              <div className="grid grid-cols-4 sm:grid-cols-8 gap-2 p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                {PRESET_COLORS.map(c => (
                  <button
                    key={c.hex}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setColor(c.hex);
                    }}
                    aria-label={`Select accent color ${c.name}`}
                    aria-pressed={color === c.hex}
                    title={c.name}
                    className={`min-h-[44px] min-w-[36px] rounded-xl flex items-center justify-center transition-colors ${
                      color === c.hex ? 'ring-2 ring-[var(--text)]' : 'border border-[var(--line)]'
                    }`}
                    style={{ backgroundColor: c.hex }}
                  >
                    {color === c.hex && <Check className="w-3.5 h-3.5 text-[var(--on-ember)]" />}
                  </button>
                ))}
              </div>
            </div>

            {/* Description / Mission Note */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Description / Core Intent <span className="text-[11px] text-[var(--text-3)]">(Optional)</span>
              </label>
              <textarea
                value={description}
                onChange={e => setDescription(e.target.value)}
                rows={2}
                placeholder="What does mastery in this life domain mean to you?"
                className="w-full px-3.5 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-hidden focus:border-[var(--line-strong)] resize-none"
              />
            </div>

            {/* Actions */}
            <div className="flex items-center justify-between pt-3 border-t border-[var(--line)]">
              {pillarToEdit ? (
                <button
                  type="button"
                  onClick={() => setIsConfirmDeleteOpen(true)}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl text-xs font-medium text-[var(--danger)] hover:bg-[var(--danger)]/10 flex items-center gap-1.5"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Delete Pillar</span>
                </button>
              ) : (
                <div />
              )}

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={onClose}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-xs font-medium text-[var(--on-primary)] flex items-center gap-1.5"
                >
                  <Check className="w-3.5 h-3.5" />
                  <span>{pillarToEdit ? 'Save Changes' : 'Create Pillar'}</span>
                </button>
              </div>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
