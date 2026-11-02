import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { Brain, Sparkles, Send, CheckCircle2, Plus, Trash2, Edit2, Star, Clock, ChevronRight } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { ActiveRecallPrompt } from '../../types';

export const DEFAULT_RECALL_PROMPTS: ActiveRecallPrompt[] = [
  { id: 'why_learn', question: 'Why should I learn this? What is the core value?', isPreset: true },
  { id: 'master_today', question: 'What core concept or technique did I master today?', isPreset: true },
  { id: 'how_apply', question: 'How do I apply this directly in real life or projects?', isPreset: true }
];

export const ActiveRecallDeck: React.FC = () => {
  const { state, setState, awardXp, showToast } = useApp();

  const prompts = state.activeRecallPrompts && state.activeRecallPrompts.length > 0
    ? state.activeRecallPrompts
    : DEFAULT_RECALL_PROMPTS;

  const [activePromptId, setActivePromptId] = useState<string>(prompts[0].id);
  const [reflectionText, setReflectionText] = useState<string>('');
  const [selectedTopic, setSelectedTopic] = useState<string>('General Mastery & Principles');
  const [masteryRating, setMasteryRating] = useState<1 | 2 | 3>(2);

  // New Question Prompt Modal
  const [isNewPromptOpen, setIsNewPromptOpen] = useState(false);
  const [newQuestionText, setNewQuestionText] = useState('');

  const activePrompt = prompts.find(p => p.id === activePromptId) || prompts[0];

  const handleAddCustomPrompt = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newQuestionText.trim()) return;

    const newPrompt: ActiveRecallPrompt = {
      id: 'prompt_' + Date.now(),
      question: newQuestionText.trim(),
      isPreset: false
    };

    const updated = [...prompts, newPrompt];
    setState(prev => ({
      ...prev,
      activeRecallPrompts: updated
    }));

    setActivePromptId(newPrompt.id);
    setNewQuestionText('');
    setIsNewPromptOpen(false);
    soundManager.playChime('success');
    showToast('Custom reflection prompt created');
  };

  const handleDeleteCustomPrompt = (id: string) => {
    const updated = prompts.filter(p => p.id !== id);
    setState(prev => ({
      ...prev,
      activeRecallPrompts: updated
    }));
    setActivePromptId(updated[0]?.id || 'why_learn');
    soundManager.playChime('click');
    showToast('Prompt removed');
  };

  const handleSaveRecall = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reflectionText.trim()) return;

    soundManager.playChime('levelUp');
    awardXp(25);

    // Save to learnStack as a structured reflection entry
    const newLearnItem = {
      id: 'recall_' + Date.now(),
      title: `${activePrompt.question.slice(0, 45)}...`,
      category: 'custom' as const,
      summary: reflectionText.trim(),
      whyNote: `Prompt: ${activePrompt.question}`,
      learnedDate: DateUtils.todayStr(),
      masteryRating,
      userExplanation: reflectionText.trim(),
      reviewCount: 1,
      lastReviewed: Date.now()
    };

    setState(prev => ({
      ...prev,
      learnStack: [newLearnItem, ...prev.learnStack]
    }));

    setReflectionText('');
    showToast('Active recall logged to Knowledge Vault (+25 XP)');
  };

  return (
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#8B5CF6]/20 text-[#A78BFA] flex items-center justify-center font-bold text-lg">
            🧠
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Active Recall & Teach-Back Deck</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90] font-bold border border-[#384A41]/40 uppercase tracking-wider">
                Feynman Method
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Test mastery without looking at notes to solidify synaptic retention
            </p>
          </div>
        </div>

        <button
          onClick={() => setIsNewPromptOpen(true)}
          className="px-2.5 py-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-xs font-bold text-[#F4F7F4] flex items-center gap-1 transition-all light:bg-[#F7F6F2] light:text-[#1C221E] light:border-[#E5E3DA]"
        >
          <Plus className="w-3.5 h-3.5 text-[#3D7D62]" />
          <span>Add Tab</span>
        </button>
      </div>

      {/* Interactive Question Tabs */}
      <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
        {prompts.map(p => {
          const isActive = p.id === activePromptId;
          return (
            <div key={p.id} className="relative group shrink-0">
              <button
                onClick={() => {
                  soundManager.playChime('click');
                  setActivePromptId(p.id);
                }}
                className={`py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center gap-2 ${
                  isActive
                    ? 'bg-[#3D7D62] text-white shadow-xs'
                    : 'bg-[#242D29] text-[#859A90] hover:text-[#F4F7F4] border border-[#384A41]/50 light:bg-[#F7F6F2] light:border-[#E5E3DA]'
                }`}
              >
                <span>{p.question.length > 32 ? p.question.slice(0, 32) + '...' : p.question}</span>
                {!p.isPreset && (
                  <span
                    onClick={(e) => {
                      e.stopPropagation();
                      handleDeleteCustomPrompt(p.id);
                    }}
                    className="hover:text-rose-400 p-0.5 text-slate-400"
                    title="Delete question tab"
                  >
                    ×
                  </span>
                )}
              </button>
            </div>
          );
        })}
      </div>

      {/* Active Question Highlight Card */}
      <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2D3833] flex flex-col gap-3">
        <div className="flex items-start gap-2">
          <span className="text-xl">💡</span>
          <div>
            <div className="text-[10px] font-bold text-[#E5A93C] uppercase tracking-wider">
              Active Reflection Prompt
            </div>
            <div className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E] mt-0.5">
              {activePrompt.question}
            </div>
          </div>
        </div>

        {/* Input Text Area */}
        <form onSubmit={handleSaveRecall} className="flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <span className="text-[10px] font-bold text-[#859A90] uppercase">Subject / Skill:</span>
            <input
              type="text"
              value={selectedTopic}
              onChange={e => setSelectedTopic(e.target.value)}
              placeholder="e.g. Calisthenics Form, TypeScript Generics..."
              className="flex-1 py-1 px-2 rounded-lg bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] outline-hidden focus:border-[#3D7D62] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
            />
          </div>

          <textarea
            value={reflectionText}
            onChange={e => setReflectionText(e.target.value)}
            rows={4}
            placeholder="Explain the concept in your own words as if teaching it to someone else. Avoid jargon..."
            className="w-full p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 outline-hidden focus:border-[#3D7D62] focus:ring-1 focus:ring-[#3D7D62]/40 resize-none leading-relaxed light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
          />

          {/* Mastery Rating (Struggled, Solid, Mastered) */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2 border-t border-[#384A41]/50">
            <div className="flex items-center gap-2">
              <span className="text-[10px] font-bold text-[#859A90] uppercase">Mastery Self-Score:</span>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => setMasteryRating(1)}
                  className={`px-2.5 py-1 rounded-lg text-xs font-bold border transition-all ${
                    masteryRating === 1
                      ? 'bg-rose-500/20 text-rose-300 border-rose-500'
                      : 'bg-[#1B211E] text-[#859A90] border-[#384A41]'
                  }`}
                >
                  😕 Struggled (1)
                </button>
                <button
                  type="button"
                  onClick={() => setMasteryRating(2)}
                  className={`px-2.5 py-1 rounded-lg text-xs font-bold border transition-all ${
                    masteryRating === 2
                      ? 'bg-amber-500/20 text-amber-300 border-amber-500'
                      : 'bg-[#1B211E] text-[#859A90] border-[#384A41]'
                  }`}
                >
                  🙂 Solid (2)
                </button>
                <button
                  type="button"
                  onClick={() => setMasteryRating(3)}
                  className={`px-2.5 py-1 rounded-lg text-xs font-bold border transition-all ${
                    masteryRating === 3
                      ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500'
                      : 'bg-[#1B211E] text-[#859A90] border-[#384A41]'
                  }`}
                >
                  ⭐ Mastered (3)
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={!reflectionText.trim()}
              className="py-2 px-4 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold disabled:opacity-40 transition-all flex items-center justify-center gap-1.5 shadow-md"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Log Teach-Back (+25 XP)</span>
            </button>
          </div>
        </form>
      </div>

      {/* Custom Question Modal */}
      {isNewPromptOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80">
          <form
            onSubmit={handleAddCustomPrompt}
            className="w-full max-w-md rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 flex flex-col gap-3 shadow-2xl light:bg-white light:border-[#E5E3DA]"
          >
            <h4 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
              Add Custom Active Recall Question Tab
            </h4>
            <p className="text-xs text-[#859A90]">
              Create an evergreen inquiry to provoke deeper understanding whenever reviewing knowledge.
            </p>
            <input
              type="text"
              value={newQuestionText}
              onChange={e => setNewQuestionText(e.target.value)}
              placeholder="e.g. What mental model explains this system?"
              className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-hidden focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
            />
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[#384A41]/60">
              <button
                type="button"
                onClick={() => setIsNewPromptOpen(false)}
                className="px-3 py-1.5 rounded-xl text-xs font-bold text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={!newQuestionText.trim()}
                className="px-4 py-2 rounded-xl bg-[#3D7D62] text-white text-xs font-bold disabled:opacity-40"
              >
                Create Tab
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
