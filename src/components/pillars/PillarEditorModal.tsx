import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { X, Trash2, Check, Sparkles, AlertTriangle } from 'lucide-react';
import { NodeItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';

interface PillarEditorModalProps {
  isOpen: boolean;
  onClose: () => void;
  pillarToEdit?: NodeItem | null;
}

const PRESET_EMOJIS = [
  '🏛️', '🧠', '🛠️', '💪', '🌙', '🪥', '🕌', '💼',
  '🎨', '🎵', '💰', '🌿', '📚', '🤝', '🎯', '⭐',
  '🚀', '💡', '🔥', '❤️', '⚖️', '🧭', '🌱', '🛡️'
];

const PRESET_COLORS = [
  { name: 'Forest Sage', hex: '#3D7D62' },
  { name: 'Warm Amber', hex: '#E5A93C' },
  { name: 'Ocean Blue', hex: '#3B82F6' },
  { name: 'Royal Violet', hex: '#8B5CF6' },
  { name: 'Rose Pink', hex: '#EC4899' },
  { name: 'Emerald Teal', hex: '#14B8A6' },
  { name: 'Terracotta', hex: '#D95D39' },
  { name: 'Warm Slate', hex: '#64748B' },
];

export const PillarEditorModal: React.FC<PillarEditorModalProps> = ({
  isOpen,
  onClose,
  pillarToEdit
}) => {
  const { createPillar, updatePillar, deletePillar, state } = useApp();

  const [name, setName] = useState('');
  const [emoji, setEmoji] = useState('🏛️');
  const [color, setColor] = useState('#3D7D62');
  const [description, setDescription] = useState('');
  const [isConfirmDeleteOpen, setIsConfirmDeleteOpen] = useState(false);

  useEffect(() => {
    if (pillarToEdit) {
      setName(pillarToEdit.n);
      setEmoji(pillarToEdit.e || '🏛️');
      setColor(pillarToEdit.color || '#3D7D62');
      setDescription(pillarToEdit.description || '');
    } else {
      setName('');
      setEmoji('🏛️');
      setColor('#3D7D62');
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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 animate-fade-in">
      <div className="w-full max-w-md rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-2xl p-5 flex flex-col gap-4 text-[var(--text)] max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2">
            <EntityIcon icon={emoji} sizeClass="w-8 h-8" textClass="text-2xl" />
            <div>
              <h2 className="text-base font-black tracking-tight text-[var(--text)]">
                {pillarToEdit ? 'Edit Life Pillar' : 'Create Custom Pillar'}
              </h2>
              <p className="text-[11px] text-[var(--text-muted)]">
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
            className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Delete Confirmation Step */}
        {isConfirmDeleteOpen ? (
          <div className="p-4 rounded-2xl bg-[var(--danger)]/10 border border-[var(--danger)]/30 flex flex-col gap-3">
            <div className="flex items-center gap-2 text-[var(--danger)]">
              <AlertTriangle className="w-5 h-5 shrink-0" />
              <span className="text-xs font-bold">Remove Pillar '{pillarToEdit?.n}'?</span>
            </div>
            <p className="text-[11px] text-[var(--text)]">
              {childSkillsCount > 0 ? (
                <>
                  This pillar contains <strong>{childSkillsCount} active skills</strong>. Per your settings, all child skills and progress logs will be <strong>safely moved to the Unassigned Archive</strong>. No user data will be lost.
                </>
              ) : (
                'This pillar is empty and will be removed.'
              )}
            </p>
            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsConfirmDeleteOpen(false)}
                className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleDelete}
                className="min-h-[44px] px-4 py-1.5 rounded-xl bg-[var(--danger)] text-white text-xs font-bold hover:opacity-90 transition-all flex items-center gap-1.5"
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
              <label className="text-xs font-bold text-[var(--text-muted)]">
                Pillar Name <span className="text-[var(--warn)]">*</span>
              </label>
              <input
                type="text"
                required
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="e.g. Creative Arts, Career, Finance..."
                className="w-full min-h-[44px] px-3.5 py-2.5 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text)] focus:outline-hidden focus:border-[var(--accent)]"
              />
            </div>

            {/* Icon / Custom Logo Selector */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-bold text-[var(--text-muted)]">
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
              <label className="text-xs font-bold text-[var(--text-muted)]">
                Accent Color
              </label>
              <div className="grid grid-cols-4 sm:grid-cols-8 gap-2 p-2 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)]">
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
                    className={`min-h-[44px] min-w-[36px] rounded-xl flex items-center justify-center transition-all ${
                      color === c.hex ? 'ring-2 ring-[var(--text)] scale-105' : 'hover:scale-95'
                    }`}
                    style={{ backgroundColor: c.hex }}
                  >
                    {color === c.hex && <Check className="w-3.5 h-3.5 text-white" />}
                  </button>
                ))}
              </div>
            </div>

            {/* Description / Mission Note */}
            <div className="flex flex-col gap-1.5">
              <label className="text-xs font-bold text-[var(--text-muted)]">
                Description / Core Intent <span className="text-[10px] text-[var(--text-dim)]">(Optional)</span>
              </label>
              <textarea
                value={description}
                onChange={e => setDescription(e.target.value)}
                rows={2}
                placeholder="What does mastery in this life domain mean to you?"
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--accent)] resize-none"
              />
            </div>

            {/* Actions */}
            <div className="flex items-center justify-between pt-2 border-t border-[var(--line)]">
              {pillarToEdit ? (
                <button
                  type="button"
                  onClick={() => setIsConfirmDeleteOpen(true)}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl text-xs font-bold text-[var(--danger)] hover:bg-[var(--danger)]/10 transition-all flex items-center gap-1.5"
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
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-xs font-bold text-[var(--text-inverse)] shadow-xs transition-all flex items-center gap-1.5"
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
