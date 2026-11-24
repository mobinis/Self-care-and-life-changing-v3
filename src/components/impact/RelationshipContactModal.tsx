import React, { useState, useRef, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  RelationshipContact,
  RelationshipType,
  ContactChannel
} from '../../types';
import {
  X,
  Heart,
  Calendar,
  Clock,
  Star,
  User,
  Coffee,
  Phone,
  MessageSquare,
  Users,
  Mail
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface RelationshipContactModalProps {
  isOpen: boolean;
  onClose: () => void;
  contactToEdit?: RelationshipContact | null;
}

export const RelationshipContactModal: React.FC<RelationshipContactModalProps> = ({
  isOpen,
  onClose,
  contactToEdit
}) => {
  const { addRelationshipContact, updateRelationshipContact, showToast } = useApp();

  const [name, setName] = useState('');
  const [relationshipType, setRelationshipType] = useState<RelationshipType>('friend');
  const [avatarEmoji, setAvatarEmoji] = useState('✨');
  const [targetCadenceDays, setTargetCadenceDays] = useState<number>(7);
  const [preferredChannel, setPreferredChannel] = useState<ContactChannel>('call');
  const [notes, setNotes] = useState('');
  const [isFavorite, setIsFavorite] = useState(false);
  const [lastCheckInDate, setLastCheckInDate] = useState<string>(DateUtils.todayStr());

  const notesRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (contactToEdit) {
      setName(contactToEdit.name);
      setRelationshipType(contactToEdit.relationshipType);
      setAvatarEmoji(contactToEdit.avatarEmoji || '✨');
      setTargetCadenceDays(contactToEdit.targetCadenceDays || 7);
      setPreferredChannel(contactToEdit.preferredChannel || 'call');
      setNotes(contactToEdit.notes || '');
      setIsFavorite(!!contactToEdit.isFavorite);
      setLastCheckInDate(contactToEdit.lastCheckInDate || DateUtils.todayStr());
    } else {
      setName('');
      setRelationshipType('friend');
      setAvatarEmoji('✨');
      setTargetCadenceDays(7);
      setPreferredChannel('call');
      setNotes('');
      setIsFavorite(false);
      setLastCheckInDate(DateUtils.todayStr());
    }
  }, [contactToEdit, isOpen]);

  if (!isOpen) return null;

  const emojiPresets = ['🏡', '💖', '✨', '🧭', '☕', '🏋️', '🤝', '🌻', '🎨', '📚', '🌟', '🌱'];

  const channels: { id: ContactChannel; label: string }[] = [
    { id: 'call', label: 'Call' },
    { id: 'text', label: 'Message' },
    { id: 'coffee', label: 'Coffee' },
    { id: 'in_person', label: 'In Person' },
    { id: 'letter', label: 'Letter / Note' }
  ];

  const cadencePresets = [
    { label: '3 Days', days: 3 },
    { label: 'Weekly (7d)', days: 7 },
    { label: 'Bi-Weekly (14d)', days: 14 },
    { label: 'Monthly (30d)', days: 30 }
  ];

  const handleInsertTimestamp = () => {
    soundManager.playChime('click');
    const stamp = `[${DateUtils.todayStr()} ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}] `;
    const textarea = notesRef.current;
    if (!textarea) {
      setNotes(prev => (prev ? `${prev}\n${stamp}` : stamp));
      return;
    }
    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const currentVal = textarea.value;
    const toInsert = `\n${stamp}`;
    const newVal = currentVal.substring(0, start) + toInsert + currentVal.substring(end);
    setNotes(newVal);
    setTimeout(() => {
      textarea.focus();
      const newPos = start + toInsert.length;
      textarea.setSelectionRange(newPos, newPos);
    }, 0);
  };

  const handleSave = () => {
    if (!name.trim()) {
      showToast('Please enter the contact\'s name');
      return;
    }

    if (contactToEdit) {
      updateRelationshipContact(contactToEdit.id, {
        name: name.trim(),
        relationshipType,
        avatarEmoji,
        targetCadenceDays: Math.max(1, targetCadenceDays),
        preferredChannel,
        notes: notes.trim() || undefined,
        isFavorite,
        lastCheckInDate
      });
    } else {
      addRelationshipContact({
        name: name.trim(),
        relationshipType,
        avatarEmoji,
        targetCadenceDays: Math.max(1, targetCadenceDays),
        preferredChannel,
        notes: notes.trim() || undefined,
        isFavorite,
        lastCheckInDate
      });
    }

    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="contact-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-[var(--modal-backdrop)] overflow-y-auto"
      onClick={e => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="relative w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 sm:p-6 text-[var(--text)] flex flex-col gap-4 my-auto">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3 gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] flex items-center justify-center text-lg shrink-0">
              {avatarEmoji}
            </div>
            <div className="min-w-0">
              <h3 id="contact-modal-title" className="text-sm font-semibold tracking-tight truncate">
                {contactToEdit ? 'Edit Contact' : 'Add to Relationship Circle'}
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Set a proactive touchpoint cadence to nurture genuine connection
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Name and Favorite */}
        <div className="flex items-end gap-2">
          <div className="flex-1 flex flex-col gap-1">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Full Name or Moniker *
            </label>
            <input
              type="text"
              value={name}
              onChange={e => setName(e.target.value)}
              placeholder="e.g. Mom &amp; Dad, Alex, Marcus..."
              className="w-full min-h-[44px] px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:border-[var(--accent)] focus:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Pin
            </label>
            <button
              type="button"
              aria-pressed={isFavorite}
              aria-label={isFavorite ? 'Unpin contact' : 'Pin contact'}
              onClick={() => {
                soundManager.playChime('click');
                setIsFavorite(!isFavorite);
              }}
              className={`min-w-[44px] min-h-[44px] px-3.5 rounded-xl border flex items-center justify-center transition-colors ${
                isFavorite
                  ? 'bg-[var(--accent)]/15 border-[var(--accent)] text-[var(--accent)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-muted)]'
              }`}
            >
              <Star className={`w-4 h-4 ${isFavorite ? 'fill-[var(--accent)]' : ''}`} />
            </button>
          </div>
        </div>

        {/* Emoji Selector */}
        <div className="flex flex-col gap-1.5">
          <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
            Avatar Icon
          </label>
          <div className="flex items-center gap-1.5 flex-wrap">
            {emojiPresets.map(emoji => (
              <button
                key={emoji}
                type="button"
                aria-pressed={avatarEmoji === emoji}
                aria-label={`Select avatar ${emoji}`}
                onClick={() => {
                  soundManager.playChime('click');
                  setAvatarEmoji(emoji);
                }}
                className={`min-w-[44px] min-h-[44px] rounded-xl text-base flex items-center justify-center border transition-colors ${
                  avatarEmoji === emoji
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--accent)] ring-2 ring-[var(--accent)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                }`}
              >
                {emoji}
              </button>
            ))}
          </div>
        </div>

        {/* Relationship Type & Preferred Channel */}
        <div className="grid grid-cols-2 gap-3">
          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Relationship
            </label>
            <select
              value={relationshipType}
              onChange={e => setRelationshipType(e.target.value as RelationshipType)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--accent)] focus:outline-none"
            >
              <option value="friend">Friend</option>
              <option value="family">Family</option>
              <option value="partner">Partner</option>
              <option value="mentor">Mentor</option>
              <option value="colleague">Colleague</option>
            </select>
          </div>

          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Preferred Reach-Out
            </label>
            <select
              value={preferredChannel}
              onChange={e => setPreferredChannel(e.target.value as ContactChannel)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--accent)] focus:outline-none"
            >
              {channels.map(ch => (
                <option key={ch.id} value={ch.id}>
                  {ch.label}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Cadence Days Selection */}
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Target Touchpoint Cadence
            </label>
            <span className="text-xs font-mono font-semibold text-[var(--ok)] tabular-nums">
              Every {targetCadenceDays} {targetCadenceDays === 1 ? 'day' : 'days'}
            </span>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
            {cadencePresets.map(cp => (
              <button
                key={cp.days}
                type="button"
                aria-pressed={targetCadenceDays === cp.days}
                onClick={() => {
                  soundManager.playChime('click');
                  setTargetCadenceDays(cp.days);
                }}
                className={`min-h-[44px] py-1.5 px-2 rounded-xl text-xs font-semibold border transition-colors tabular-nums ${
                  targetCadenceDays === cp.days
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--line-strong)]'
                }`}
              >
                {cp.label}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-2 mt-1">
            <span className="text-[10px] text-[var(--text-muted)]">Custom Days:</span>
            <input
              type="number"
              min={1}
              max={365}
              value={targetCadenceDays}
              onChange={e => setTargetCadenceDays(Math.max(1, parseInt(e.target.value, 10) || 1))}
              aria-label="Custom cadence days"
              className="w-24 min-h-[44px] px-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] text-center font-mono tabular-nums"
            />
          </div>
        </div>

        {/* Last Check-In Date */}
        <div className="flex flex-col gap-1.5">
          <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
            Last Connected Date
          </label>
          <input
            type="date"
            value={lastCheckInDate}
            onChange={e => setLastCheckInDate(e.target.value)}
            className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--accent)] focus:outline-none"
          />
        </div>

        {/* Notes with cursor-preserving timestamp button */}
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Context &amp; Interests Notes
            </label>
            <button
              type="button"
              onClick={handleInsertTimestamp}
              className="min-h-[44px] text-xs px-3 py-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] hover:border-[var(--line-strong)] font-mono flex items-center gap-1.5 transition-colors"
            >
              <Clock className="w-3.5 h-3.5" />
              <span>+ Insert Stamp</span>
            </button>
          </div>
          <textarea
            ref={notesRef}
            value={notes}
            onChange={e => setNotes(e.target.value)}
            rows={2}
            placeholder="Important dates, life updates, favorite topics to ask about..."
            className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:border-[var(--accent)] focus:outline-none"
          />
        </div>

        {/* Actions */}
        <div className="pt-2 border-t border-[var(--line)] flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 py-2 rounded-xl text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text)]"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity"
          >
            {contactToEdit ? 'Save Changes' : 'Add to Circle'}
          </button>
        </div>
      </div>
    </div>
  );
};
