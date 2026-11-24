import React, { useState, useRef, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  ImpactDeedCategory,
  ImpactDeedRecord
} from '../../types';
import {
  X,
  Heart,
  Sparkles,
  Users,
  Clock,
  Send,
  Star,
  Smile,
  Compass,
  Gift
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface ImpactDeedModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialContactId?: string;
  initialRecipientName?: string;
}

export const ImpactDeedModal: React.FC<ImpactDeedModalProps> = ({
  isOpen,
  onClose,
  initialContactId,
  initialRecipientName
}) => {
  const { state, logImpactDeed, showToast } = useApp();

  const [title, setTitle] = useState('');
  const [category, setCategory] = useState<ImpactDeedCategory>('kindness_other');
  const [recipientType, setRecipientType] = useState<ImpactDeedRecord['recipientType']>('friend');
  const [recipientName, setRecipientName] = useState(initialRecipientName || '');
  const [linkedContactId, setLinkedContactId] = useState<string | undefined>(initialContactId);
  const [impactRating, setImpactRating] = useState<number>(3);
  const [notes, setNotes] = useState('');
  const [deedDate, setDeedDate] = useState<string>(DateUtils.todayStr());

  const notesRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (initialContactId) {
      setLinkedContactId(initialContactId);
      const contact = state.relationshipContacts.find(c => c.id === initialContactId);
      if (contact) {
        setRecipientName(contact.name);
        if (contact.relationshipType === 'family') setRecipientType('family');
        else if (contact.relationshipType === 'partner') setRecipientType('partner');
        else if (contact.relationshipType === 'mentor') setRecipientType('colleague');
        else setRecipientType('friend');
      }
    }
  }, [initialContactId, state.relationshipContacts]);

  if (!isOpen) return null;

  const categories: { id: ImpactDeedCategory; label: string; desc: string }[] = [
    { id: 'kindness_other', label: 'Kindness for Others', desc: 'Directly supported, cheered, or helped another person' },
    { id: 'gratitude_expression', label: 'Gratitude Expression', desc: 'Voiced sincere appreciation or wrote a thank-you note' },
    { id: 'mentorship_help', label: 'Mentorship & Help', desc: 'Guided, taught, or shared knowledge to lift someone up' },
    { id: 'community_service', label: 'Community & Planet', desc: 'Civic contribution, volunteering, or environmental care' },
    { id: 'kindness_self', label: 'Self-Compassion', desc: 'Honored personal boundaries, allowed restorative grace' }
  ];

  const categoryIcon = (id: ImpactDeedCategory) => {
    switch (id) {
      case 'kindness_other': return <Heart className="w-4 h-4 shrink-0 text-[var(--accent)]" />;
      case 'gratitude_expression': return <Sparkles className="w-4 h-4 shrink-0 text-[var(--ok)]" />;
      case 'mentorship_help': return <Compass className="w-4 h-4 shrink-0 text-[var(--cat-blue)]" />;
      case 'community_service': return <Users className="w-4 h-4 shrink-0 text-[var(--cat-green)]" />;
      case 'kindness_self': return <Smile className="w-4 h-4 shrink-0 text-[var(--cat-purple)]" />;
    }
  };

  const deedIdeas = [
    'Sent an unexpected warm text of appreciation',
    'Offered genuine focused listening without interrupting',
    'Shared detailed constructive feedback to empower a peer',
    'Brought coffee or a small thoughtful gesture',
    'Forgave a minor grievance and released resentment',
    'Cleared litter from a shared walking path'
  ];

  const handleSelectIdea = (idea: string) => {
    soundManager.playChime('click');
    setTitle(idea);
  };

  const handleContactSelect = (contactId: string) => {
    soundManager.playChime('click');
    if (!contactId) {
      setLinkedContactId(undefined);
      return;
    }
    const c = state.relationshipContacts.find(contact => contact.id === contactId);
    if (c) {
      setLinkedContactId(c.id);
      setRecipientName(c.name);
      if (c.relationshipType === 'family') setRecipientType('family');
      else if (c.relationshipType === 'partner') setRecipientType('partner');
      else if (c.relationshipType === 'mentor') setRecipientType('colleague');
      else setRecipientType('friend');
    }
  };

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

  const calculatedXp = Math.round(15 + Math.min(5, Math.max(1, impactRating)) * 3);
  const calculatedCoins = impactRating >= 4 ? 2 : 1;

  const handleSave = () => {
    if (!title.trim()) {
      showToast('Please describe the meaningful deed or action');
      return;
    }

    logImpactDeed({
      title: title.trim(),
      category,
      recipientType,
      recipientName: recipientName.trim() || undefined,
      linkedContactId,
      impactRating,
      notes: notes.trim() || undefined,
      date: deedDate
    });

    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="impact-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-[var(--modal-backdrop)] overflow-y-auto"
      onClick={e => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="relative w-full max-w-lg rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 sm:p-6 text-[var(--text)] flex flex-col gap-4 my-auto">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3 gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--accent)] flex items-center justify-center shrink-0">
              <Gift className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h3 id="impact-modal-title" className="text-sm font-semibold tracking-tight truncate">
                Record Meaningful Action
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Deposit an act of kindness, gratitude, or social connection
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

        {/* Action Title */}
        <div className="flex flex-col gap-1.5">
          <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
            What did you do? *
          </label>
          <input
            type="text"
            value={title}
            onChange={e => setTitle(e.target.value)}
            placeholder="e.g. Sent an audio note thanking mentor for advice..."
            className="w-full min-h-[44px] px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:border-[var(--accent)] focus:outline-none"
          />

          {/* Prompt Ideas */}
          <div className="flex items-center gap-1.5 overflow-x-auto py-1 scrollbar-none">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] shrink-0">Ideas:</span>
            {deedIdeas.slice(0, 3).map((idea, idx) => (
              <button
                key={idx}
                type="button"
                onClick={() => handleSelectIdea(idea)}
                className="min-h-[44px] text-xs px-3 py-1 rounded-xl bg-[var(--surface-sunken)] text-[var(--text-muted)] hover:text-[var(--text)] border border-[var(--line)] shrink-0"
              >
                {idea.length > 28 ? idea.slice(0, 28) + '...' : idea}
              </button>
            ))}
          </div>
        </div>

        {/* Category Selection */}
        <div className="flex flex-col gap-1.5">
          <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
            Category
          </label>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            {categories.map(c => {
              const isSelected = category === c.id;
              return (
                <button
                  key={c.id}
                  type="button"
                  aria-pressed={isSelected}
                  onClick={() => {
                    soundManager.playChime('click');
                    setCategory(c.id);
                  }}
                  className={`min-h-[44px] p-2.5 rounded-xl border text-left flex items-start gap-2.5 transition-colors ${
                    isSelected
                      ? 'bg-[var(--surface-sunken)] border-[var(--ok)] text-[var(--text)]'
                      : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {categoryIcon(c.id)}
                  <div className="flex flex-col min-w-0">
                    <span className="text-xs font-semibold leading-tight text-[var(--text)]">{c.label}</span>
                    <span className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">{c.desc}</span>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Recipient & Linked Relationship */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Recipient Role
            </label>
            <select
              value={recipientType}
              onChange={e => setRecipientType(e.target.value as any)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--accent)] focus:outline-none"
            >
              <option value="friend">Friend</option>
              <option value="family">Family Member</option>
              <option value="partner">Partner / Spouse</option>
              <option value="colleague">Colleague / Peer</option>
              <option value="stranger">Stranger</option>
              <option value="community">Community / Public</option>
              <option value="self">Myself (Self-Compassion)</option>
            </select>
          </div>

          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Recipient Name (Optional)
            </label>
            <input
              type="text"
              value={recipientName}
              onChange={e => setRecipientName(e.target.value)}
              placeholder="e.g. Mom, Alex, Elena..."
              className="w-full min-h-[44px] px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:border-[var(--accent)] focus:outline-none"
            />
          </div>
        </div>

        {/* Link to Contact Circle */}
        {state.relationshipContacts.length > 0 && (
          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider flex items-center justify-between">
              <span>Link to Relationship Contact</span>
              <span className="text-[10px] text-[var(--ok)] normal-case">Resets touchpoint cadence</span>
            </label>
            <select
              value={linkedContactId || ''}
              onChange={e => handleContactSelect(e.target.value)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--accent)] focus:outline-none"
            >
              <option value="">-- No linked contact --</option>
              {state.relationshipContacts.map(c => (
                <option key={c.id} value={c.id}>
                  {c.avatarEmoji} {c.name} ({c.relationshipType}) - Target: every {c.targetCadenceDays}d
                </option>
              ))}
            </select>
          </div>
        )}

        {/* Impact Rating */}
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between gap-2">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Meaningful Impact Level
            </label>
            <span className="text-xs font-semibold text-[var(--accent)]">
              {impactRating === 1 && 'Subtle positive gesture'}
              {impactRating === 2 && 'Warm social cheer'}
              {impactRating === 3 && 'Meaningful support'}
              {impactRating === 4 && 'High-leverage help'}
              {impactRating === 5 && 'Profound / Life-changing'}
            </span>
          </div>

          <div className="flex items-center gap-2">
            {[1, 2, 3, 4, 5].map(star => (
              <button
                key={star}
                type="button"
                aria-pressed={star === impactRating}
                aria-label={`Impact rating ${star}`}
                onClick={() => {
                  soundManager.playChime('click');
                  setImpactRating(star);
                }}
                className={`flex-1 min-h-[44px] rounded-xl flex items-center justify-center font-semibold text-xs gap-1 border transition-colors tabular-nums ${
                  star <= impactRating
                    ? 'bg-[var(--accent)]/15 border-[var(--accent)] text-[var(--accent)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--line-strong)]'
                }`}
              >
                <Star className={`w-3.5 h-3.5 ${star <= impactRating ? 'fill-[var(--accent)]' : ''}`} />
                <span>{star}</span>
              </button>
            ))}
          </div>
        </div>

        {/* Notes with cursor-preserving timestamp button */}
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Reflection Notes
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
            rows={3}
            placeholder="How did they react? How did it feel in your body and mind? Takeaways for deeper connection..."
            className="w-full p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:border-[var(--accent)] focus:outline-none"
          />
        </div>

        {/* Reward Preview and Save Button */}
        <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-3 flex-wrap">
          <div className="flex items-center gap-2 tabular-nums">
            <span className="text-xs px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] font-mono font-semibold">
              +{calculatedXp} XP
            </span>
            <span className="text-xs px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--accent)] font-mono font-semibold">
              +{calculatedCoins} {calculatedCoins === 1 ? 'Coin' : 'Coins'}
            </span>
          </div>

          <div className="flex items-center gap-2">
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
              className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity flex items-center gap-1.5"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Record Action</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
