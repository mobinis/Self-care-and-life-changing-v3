import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import { Save, Heart, Lock, PenLine, Smile, Meh, Frown, Sun, CloudRain } from 'lucide-react';
import { PinVerificationModal } from '../components/modals/PinVerificationModal';

export const JournalScreen: React.FC = () => {
  const {
    state,
    isUnlocked,
    saveJournalEntry,
    addGoodDeed,
    showToast
  } = useApp();

  const [isPinModalOpen, setIsPinModalOpen] = useState<boolean>(false);

  // Journal form state
  const [entryText, setEntryText] = useState<string>('');
  const [selectedMood, setSelectedMood] = useState<number>(3);
  const [tagInput, setTagInput] = useState<string>('#focus, #gratitude');

  // Good deed form state
  const [deedText, setDeedText] = useState<string>('');
  const [deedTarget, setDeedTarget] = useState<'self' | 'others'>('others');

  const isLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked;

  const moodOptions = [
    { level: 0, Icon: CloudRain, label: 'Heavy' },
    { level: 1, Icon: Frown, label: 'Low' },
    { level: 2, Icon: Meh, label: 'Neutral' },
    { level: 3, Icon: Smile, label: 'Good' },
    { level: 4, Icon: Sun, label: 'Clear' }
  ];

  if (isLocked) {
    return (
      <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-10 flex flex-col items-center justify-center text-center gap-4">
        <div className="w-14 h-14 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] flex items-center justify-center">
          <Lock className="w-7 h-7 stroke-[1.75]" />
        </div>
        <div>
          <h3 className="text-base font-semibold text-[var(--text)]">
            Private Journal Protected
          </h3>
          <p className="text-xs text-[var(--text-2)] mt-1 max-w-xs">
            This section is protected with local SHA-256 PIN authentication.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setIsPinModalOpen(true)}
          className="min-h-[44px] py-2.5 px-6 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] font-semibold text-xs hover:opacity-90 transition-colors"
        >
          Unlock Journal
        </button>

        {isPinModalOpen && (
          <PinVerificationModal
            isOpen={true}
            onClose={() => setIsPinModalOpen(false)}
            onSuccess={() => setIsPinModalOpen(false)}
            title="Unlock Private Journal"
          />
        )}
      </div>
    );
  }

  const handleSaveEntry = (e: React.FormEvent) => {
    e.preventDefault();
    if (!entryText.trim()) return;

    const tags = tagInput
      .split(',')
      .map(t => t.trim())
      .filter(Boolean)
      .map(t => (t.startsWith('#') ? t : `#${t}`));

    saveJournalEntry(entryText.trim(), selectedMood, tags);
    setEntryText('');
    showToast('Reflection saved to your journal (+20 XP, +2 coins).');
  };

  const handleSaveDeed = (e: React.FormEvent) => {
    e.preventDefault();
    if (!deedText.trim()) return;

    addGoodDeed(deedTarget, deedText.trim());
    setDeedText('');
    showToast('Kind deed recorded (+15 XP, +1 coin).');
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Header */}
      <div className="flex items-center justify-between px-1">
        <div>
          <h2 className="text-lg font-semibold text-[var(--text)] flex items-center gap-2">
            <PenLine className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Mindful Reflection & Gratitude</span>
          </h2>
          <p className="text-xs text-[var(--text-2)]">
            Emotional clarity, daily wins, and friction notes without blame
          </p>
        </div>
      </div>

      {/* Write New Reflection Card */}
      <form
        onSubmit={handleSaveEntry}
        className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 flex flex-col gap-3"
      >
        <div className="flex items-center justify-between">
          <label className="text-xs font-semibold text-[var(--text)]">
            How is your energy and mood right now?
          </label>
        </div>

        {/* Mood scale */}
        <div className="grid grid-cols-5 gap-2">
          {moodOptions.map(m => {
            const IconComponent = m.Icon;
            const active = selectedMood === m.level;
            return (
              <button
                key={m.level}
                type="button"
                onClick={() => setSelectedMood(m.level)}
                className={`min-h-[44px] p-2.5 rounded-lg border flex flex-col items-center justify-center gap-1 transition-colors ${
                  active
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                }`}
              >
                <IconComponent className="w-4 h-4 stroke-[1.75]" />
                <span className="text-[11px] font-medium">{m.label}</span>
              </button>
            );
          })}
        </div>

        <textarea
          rows={4}
          value={entryText}
          onChange={e => setEntryText(e.target.value)}
          placeholder="Reflect on 1 win today, 1 moment of friction without guilt, and what you need right now..."
          className="w-full p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:outline-none focus:border-[var(--primary)] leading-[1.6]"
        />

        <div className="flex flex-wrap items-center gap-2">
          <input
            type="text"
            value={tagInput}
            onChange={e => setTagInput(e.target.value)}
            placeholder="#tags separated by comma..."
            className="flex-1 min-w-[160px] min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          <button
            type="submit"
            disabled={!entryText.trim()}
            className="min-h-[44px] px-5 py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 disabled:opacity-40 transition-colors flex items-center gap-1.5"
          >
            <Save className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Save Entry (+20 XP)</span>
          </button>
        </div>
      </form>

      {/* Gratitude & Kindness Section */}
      <form
        onSubmit={handleSaveDeed}
        className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 flex flex-col gap-3"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5">
            <Heart className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Kindness & Gratitude Deed</span>
          </h3>

          <div className="flex gap-1.5 text-[11px] font-medium">
            <button
              type="button"
              onClick={() => setDeedTarget('others')}
              className={`min-h-[44px] px-3 py-1.5 rounded-lg border transition-colors ${
                deedTarget === 'others'
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              Towards Others
            </button>
            <button
              type="button"
              onClick={() => setDeedTarget('self')}
              className={`min-h-[44px] px-3 py-1.5 rounded-lg border transition-colors ${
                deedTarget === 'self'
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              Self-Compassion
            </button>
          </div>
        </div>

        <div className="flex flex-wrap sm:flex-nowrap gap-2">
          <input
            type="text"
            value={deedText}
            onChange={e => setDeedText(e.target.value)}
            placeholder="Record 1 genuine moment of kindness, compliment, or self-care grace..."
            className="flex-1 min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          <button
            type="submit"
            disabled={!deedText.trim()}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--ember)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 disabled:opacity-40 transition-colors shrink-0"
          >
            Record
          </button>
        </div>
      </form>

      {/* Past Journal Entries */}
      <div className="flex flex-col gap-2.5">
        <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)] px-1">
          Recent Reflections
        </h3>

        {state.jr.map(entry => {
          const moodInfo = moodOptions[entry.m] || moodOptions[3];
          const MoodIcon = moodInfo.Icon;

          return (
            <div
              key={entry.id}
              className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2"
            >
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-medium font-mono tabular-nums text-[var(--text-2)]">
                  {entry.d}
                </span>
                <span className="text-xs font-medium flex items-center gap-1 text-[var(--text)]">
                  <MoodIcon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>{moodInfo.label}</span>
                </span>
              </div>

              <p className="text-xs text-[var(--text)] leading-relaxed whitespace-pre-line">
                {entry.t}
              </p>

              {entry.g.length > 0 && (
                <div className="flex flex-wrap gap-1.5 pt-1">
                  {entry.g.map(tag => (
                    <span key={tag} className="text-[11px] font-medium text-[var(--ember-text)]">
                      {tag}
                    </span>
                  ))}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};
