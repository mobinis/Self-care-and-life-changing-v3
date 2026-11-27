import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { Check, HelpCircle, Send, Scale } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export interface VirtueItem {
  key: string;
  name: string;
  motto: string;
  icon: string;
}

export const FRANKLIN_VIRTUES: VirtueItem[] = [
  { key: 'temperance', name: 'Temperance', motto: 'Eat not to dullness; drink not to elevation.', icon: '' },
  { key: 'silence', name: 'Silence', motto: 'Speak not but what may benefit others or yourself; avoid trifling conversation.', icon: '' },
  { key: 'order', name: 'Order', motto: 'Let all your things have their places; let each part of your business have its time.', icon: '' },
  { key: 'resolution', name: 'Resolution', motto: 'Resolve to perform what you ought; perform without fail what you resolve.', icon: '' },
  { key: 'frugality', name: 'Frugality', motto: 'Make no expense but to do good to others or yourself; i.e., waste nothing.', icon: '' },
  { key: 'industry', name: 'Industry', motto: 'Lose no time; be always employed in something useful; cut off all unnecessary actions.', icon: '' },
  { key: 'sincerity', name: 'Sincerity', motto: 'Use no hurtful deceit; think innocently and justly, and, if you speak, speak accordingly.', icon: '' },
  { key: 'justice', name: 'Justice', motto: 'Wrong none by doing injuries, or omitting the benefits that are your duty.', icon: '' },
  { key: 'moderation', name: 'Moderation', motto: 'Avoid extremes; forbear resenting injuries so much as you think they deserve.', icon: '' },
  { key: 'cleanliness', name: 'Cleanliness', motto: 'Tolerate no uncleanliness in body, clothes, or habitation.', icon: '' },
  { key: 'tranquility', name: 'Tranquility', motto: 'Be not disturbed at trifles, or at accidents common or unavoidable.', icon: '' },
  { key: 'chastity', name: 'Chastity', motto: 'Rarely use venery but for health or offspring, never to dullness or injury.', icon: '' },
  { key: 'humility', name: 'Humility', motto: 'Imitate Jesus and Socrates; keep the ego quiet.', icon: '' }
];

export const VirtueLedgerCard: React.FC = () => {
  const { state, setState, showToast } = useApp();
  const today = DateUtils.todayStr();

  const currentRecord = (state.virtueRecords || []).find(r => r.date === today) || {
    date: today,
    virtues: {},
    eveningReflection: '',
    timestamp: Date.now()
  };

  const [eveningText, setEveningText] = useState(currentRecord.eveningReflection || '');

  const toggleVirtue = (virtueKey: string) => {
    soundManager.playChime('click');
    const updatedVirtues = {
      ...currentRecord.virtues,
      [virtueKey]: !currentRecord.virtues[virtueKey]
    };

    const updatedRecord = {
      ...currentRecord,
      virtues: updatedVirtues,
      timestamp: Date.now()
    };

    const existingRecords = state.virtueRecords || [];
    const recordExists = existingRecords.some(r => r.date === today);
    const newRecords = recordExists
      ? existingRecords.map(r => (r.date === today ? updatedRecord : r))
      : [...existingRecords, updatedRecord];

    setState(prev => ({
      ...prev,
      virtueRecords: newRecords
    }));

    if (updatedVirtues[virtueKey]) {
      showToast(`Virtue marked: ${FRANKLIN_VIRTUES.find(v => v.key === virtueKey)?.name} (+5 XP)`);
    }
  };

  const handleSaveReflection = (e: React.FormEvent) => {
    e.preventDefault();
    if (!eveningText.trim()) return;

    soundManager.playChime('success');
    const updatedRecord = {
      ...currentRecord,
      eveningReflection: eveningText.trim(),
      timestamp: Date.now()
    };

    const existingRecords = state.virtueRecords || [];
    const recordExists = existingRecords.some(r => r.date === today);
    const newRecords = recordExists
      ? existingRecords.map(r => (r.date === today ? updatedRecord : r))
      : [...existingRecords, updatedRecord];

    setState(prev => ({
      ...prev,
      virtueRecords: newRecords
    }));

    showToast('Evening virtue reflection saved (+15 XP)');
  };

  const markedCount = Object.values(currentRecord.virtues).filter(Boolean).length;

  return (
    <div className="flex flex-col gap-4 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] text-[var(--ember)] border border-[var(--line)] flex items-center justify-center">
            <Scale className="w-4 h-4" />
          </div>
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2">
              <span>Franklin Virtue & Character Ledger</span>
              <span className="text-[11px] px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] font-medium border border-[var(--line)]">
                13 Virtues
              </span>
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Daily moral self-examination system devised by Benjamin Franklin
            </p>
          </div>
        </div>

        <div className="text-right">
          <span className="text-xs font-mono tabular-nums font-semibold text-[var(--ember-text)]">
            {markedCount} / 13
          </span>
          <div className="text-[11px] text-[var(--text-2)]">upheld today</div>
        </div>
      </div>

      {/* 13 Virtues Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
        {FRANKLIN_VIRTUES.map(v => {
          const isUpheld = !!currentRecord.virtues[v.key];
          return (
            <button
              key={v.key}
              type="button"
              onClick={() => toggleVirtue(v.key)}
              aria-pressed={isUpheld}
              className={`p-3 rounded-xl border text-left transition-colors flex items-start gap-2.5 min-h-[44px] ${
                isUpheld
                  ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
              }`}
            >
              <div
                className={`w-6 h-6 rounded-lg flex items-center justify-center shrink-0 border transition-colors mt-0.5 ${
                  isUpheld
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface)] border-[var(--line)] text-transparent'
                }`}
              >
                <Check className="w-3.5 h-3.5 stroke-[2.5]" />
              </div>

              <div className="min-w-0 flex-1">
                <span className="text-xs font-semibold text-[var(--text)] block">
                  {v.name}
                </span>
                <p className="text-[11px] text-[var(--text-2)] mt-0.5 line-clamp-2 leading-snug">
                  {v.motto}
                </p>
              </div>
            </button>
          );
        })}
      </div>

      {/* Evening Reflection Prompt */}
      <form onSubmit={handleSaveReflection} className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2 mt-1">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <label className="text-xs font-medium text-[var(--warn)] uppercase tracking-wider flex items-center gap-1.5">
            <HelpCircle className="w-3.5 h-3.5" />
            <span>Evening Self-Examination Prompt</span>
          </label>
          <span className="text-[11px] text-[var(--text-2)]">"What good have I done today?"</span>
        </div>

        <textarea
          value={eveningText}
          onChange={e => setEveningText(e.target.value)}
          rows={3}
          placeholder="Where did I uphold my principles? Where did I falter or experience friction? What will I adjust tomorrow?"
          className="w-full p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] outline-hidden focus:border-[var(--line-strong)] resize-none leading-relaxed"
        />

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={!eveningText.trim()}
            className="min-h-[44px] py-2 px-4 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 transition-opacity flex items-center gap-1.5"
          >
            <Send className="w-3.5 h-3.5" />
            <span>Save Examination</span>
          </button>
        </div>
      </form>
    </div>
  );
};
