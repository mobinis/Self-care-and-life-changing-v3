import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { Check, Sparkles, Send, ShieldCheck, Award, Info, ChevronRight } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export interface VirtueItem {
  key: string;
  name: string;
  motto: string;
  icon: string;
}

export const FRANKLIN_VIRTUES: VirtueItem[] = [
  { key: 'temperance', name: 'Temperance', motto: 'Eat not to dullness; drink not to elevation.', icon: '🍵' },
  { key: 'silence', name: 'Silence', motto: 'Speak not but what may benefit others or yourself; avoid trifling conversation.', icon: '🤫' },
  { key: 'order', name: 'Order', motto: 'Let all your things have their places; let each part of your business have its time.', icon: '📐' },
  { key: 'resolution', name: 'Resolution', motto: 'Resolve to perform what you ought; perform without fail what you resolve.', icon: '⚔️' },
  { key: 'frugality', name: 'Frugality', motto: 'Make no expense but to do good to others or yourself; i.e., waste nothing.', icon: '🪙' },
  { key: 'industry', name: 'Industry', motto: 'Lose no time; be always employed in something useful; cut off all unnecessary actions.', icon: '⚡' },
  { key: 'sincerity', name: 'Sincerity', motto: 'Use no hurtful deceit; think innocently and justly, and, if you speak, speak accordingly.', icon: '💎' },
  { key: 'justice', name: 'Justice', motto: 'Wrong none by doing injuries, or omitting the benefits that are your duty.', icon: '⚖️' },
  { key: 'moderation', name: 'Moderation', motto: 'Avoid extremes; forbear resenting injuries so much as you think they deserve.', icon: '⚖️' },
  { key: 'cleanliness', name: 'Cleanliness', motto: 'Tolerate no uncleanliness in body, clothes, or habitation.', icon: '🧼' },
  { key: 'tranquility', name: 'Tranquility', motto: 'Be not disturbed at trifles, or at accidents common or unavoidable.', icon: '🌊' },
  { key: 'chastity', name: 'Chastity', motto: 'Rarely use venery but for health or offspring, never to dullness or injury.', icon: '🛡️' },
  { key: 'humility', name: 'Humility', motto: 'Imitate Jesus and Socrates; keep the ego quiet.', icon: '🕊️' }
];

export const VirtueLedgerCard: React.FC = () => {
  const { state, setState, showToast } = useApp();
  const today = DateUtils.todayStr();

  // Find or initialize today's virtue record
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
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#E5A93C]/20 text-[#E5A93C] flex items-center justify-center font-bold text-lg">
            ⚖️
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Franklin Virtue & Character Ledger</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90] font-bold border border-[#384A41]/40">
                13 Virtues
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Daily moral self-examination system devised by Benjamin Franklin
            </p>
          </div>
        </div>

        <div className="text-right">
          <span className="text-xs font-mono font-bold text-[#E5A93C]">
            {markedCount} / 13
          </span>
          <div className="text-[10px] text-[#859A90]">upheld today</div>
        </div>
      </div>

      {/* 13 Virtues Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
        {FRANKLIN_VIRTUES.map(v => {
          const isUpheld = !!currentRecord.virtues[v.key];
          return (
            <div
              key={v.key}
              onClick={() => toggleVirtue(v.key)}
              className={`p-2.5 rounded-2xl border cursor-pointer transition-all flex items-start gap-2.5 ${
                isUpheld
                  ? 'bg-[#242D29] border-[#3D7D62] text-[#F4F7F4] shadow-xs light:bg-[#E8F3ED] light:border-[#2D6A4F] light:text-[#1C221E]'
                  : 'bg-[#141816] border-[#2D3833] text-[#859A90] hover:border-[#384A41] light:bg-[#FAFAF8] light:border-[#E5E3DA]'
              }`}
            >
              <div
                className={`w-7 h-7 rounded-lg flex items-center justify-center shrink-0 border transition-all ${
                  isUpheld
                    ? 'bg-[#3D7D62] border-[#3D7D62] text-white shadow-xs'
                    : 'bg-[#1B211E] border-[#384A41] text-transparent'
                }`}
              >
                <Check className="w-4 h-4 stroke-[3]" />
              </div>

              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5">
                  <span className="text-sm">{v.icon}</span>
                  <span className={`text-xs font-bold ${isUpheld ? 'text-[#F4F7F4] light:text-[#1C221E]' : 'text-slate-300'}`}>
                    {v.name}
                  </span>
                </div>
                <p className="text-[10px] text-[#859A90] mt-0.5 line-clamp-2 italic leading-tight">
                  {v.motto}
                </p>
              </div>
            </div>
          );
        })}
      </div>

      {/* Evening Reflection Prompt */}
      <form onSubmit={handleSaveReflection} className="p-3 rounded-2xl bg-[#141816] border border-[#2D3833] flex flex-col gap-2 mt-1">
        <div className="flex items-center justify-between">
          <label className="text-[11px] font-bold text-[#E5A93C] uppercase tracking-wider flex items-center gap-1.5">
            <Sparkles className="w-3.5 h-3.5" />
            <span>Evening Self-Examination Prompt</span>
          </label>
          <span className="text-[10px] text-[#859A90]">"What good have I done today?"</span>
        </div>

        <textarea
          value={eveningText}
          onChange={e => setEveningText(e.target.value)}
          rows={3}
          placeholder="Where did I uphold my principles? Where did I falter or experience friction? What will I adjust tomorrow?"
          className="w-full p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 outline-hidden focus:border-[#3D7D62] focus:ring-1 focus:ring-[#3D7D62]/40 resize-none leading-relaxed light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
        />

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={!eveningText.trim()}
            className="py-1.5 px-4 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold disabled:opacity-40 transition-all flex items-center gap-1.5"
          >
            <Send className="w-3.5 h-3.5" />
            <span>Save Examination (+15 XP)</span>
          </button>
        </div>
      </form>
    </div>
  );
};
