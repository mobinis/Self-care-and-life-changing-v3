import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { Brain, Lightbulb, Send, Plus, Trash2, Star } from 'lucide-react';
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
    <div className="flex flex-col gap-4 p-4 rounded-2xl bg-[var(--surface)] border border-[var(--line)]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--line)] gap-2 flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--cat-purple)] flex items-center justify-center shrink-0">
            <Brain className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Active Recall &amp; Teach-Back Deck</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--surface-sunken)] text-[var(--text-muted)] font-semibold border border-[var(--line)] uppercase tracking-wider">
                Feynman Method
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-muted)]">
              Test mastery without looking at notes to solidify synaptic retention
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => setIsNewPromptOpen(true)}
          className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] flex items-center gap-1.5 transition-colors shrink-0"
        >
          <Plus className="w-3.5 h-3.5 text-[var(--ok)]" />
          <span>Add Tab</span>
        </button>
      </div>

      {/* Interactive Question Tabs */}
      <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
        {prompts.map(p => {
          const isActive = p.id === activePromptId;
          return (
            <div key={p.id} className="inline-flex items-center gap-1 shrink-0">
              <button
                type="button"
                aria-pressed={isActive}
                onClick={() => {
                  soundManager.playChime('click');
                  setActivePromptId(p.id);
                }}
                className={`min-h-[44px] py-2 px-3 rounded-xl text-xs font-semibold transition-colors flex items-center gap-2 border ${
                  isActive
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-muted)] hover:text-[var(--text)] border-[var(--line)]'
                }`}
              >
                <span>{p.question.length > 32 ? p.question.slice(0, 32) + '...' : p.question}</span>
              </button>
              {!p.isPreset && (
                <button
                  type="button"
                  onClick={() => handleDeleteCustomPrompt(p.id)}
                  className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--danger)] flex items-center justify-center"
                  title="Delete question tab"
                  aria-label={`Delete prompt ${p.question}`}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              )}
            </div>
          );
        })}
      </div>

      {/* Active Question Highlight Card */}
      <div className="p-3.5 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-start gap-2.5">
          <div className="w-8 h-8 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] text-[var(--accent)] flex items-center justify-center shrink-0">
            <Lightbulb className="w-4 h-4" />
          </div>
          <div className="min-w-0">
            <div className="text-[10px] font-semibold text-[var(--accent)] uppercase tracking-wider">
              Active Reflection Prompt
            </div>
            <div className="text-sm font-semibold text-[var(--text)] mt-0.5">
              {activePrompt.question}
            </div>
          </div>
        </div>

        {/* Input Text Area */}
        <form onSubmit={handleSaveRecall} className="flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase shrink-0">Subject / Skill:</span>
            <input
              type="text"
              value={selectedTopic}
              onChange={e => setSelectedTopic(e.target.value)}
              placeholder="e.g. Calisthenics Form, TypeScript Generics..."
              aria-label="Subject or skill"
              className="flex-1 min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
          </div>

          <textarea
            value={reflectionText}
            onChange={e => setReflectionText(e.target.value)}
            rows={4}
            placeholder="Explain the concept in your own words as if teaching it to someone else. Avoid jargon..."
            aria-label="Active recall teach-back explanation"
            className="w-full p-3 rounded-2xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:outline-none focus:border-[var(--accent)] resize-none leading-relaxed"
          />

          {/* Mastery Rating (Struggled, Solid, Mastered) */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2 border-t border-[var(--line)]">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase">Mastery Self-Score:</span>
              <div className="flex items-center gap-1.5 flex-wrap">
                <button
                  type="button"
                  aria-pressed={masteryRating === 1}
                  onClick={() => setMasteryRating(1)}
                  className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors ${
                    masteryRating === 1
                      ? 'bg-[var(--danger)]/15 text-[var(--danger)] border-[var(--danger)]'
                      : 'bg-[var(--surface)] text-[var(--text-muted)] border-[var(--line)]'
                  }`}
                >
                  Struggled (1)
                </button>
                <button
                  type="button"
                  aria-pressed={masteryRating === 2}
                  onClick={() => setMasteryRating(2)}
                  className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors ${
                    masteryRating === 2
                      ? 'bg-[var(--warn)]/15 text-[var(--warn)] border-[var(--warn)]'
                      : 'bg-[var(--surface)] text-[var(--text-muted)] border-[var(--line)]'
                  }`}
                >
                  Solid (2)
                </button>
                <button
                  type="button"
                  aria-pressed={masteryRating === 3}
                  onClick={() => setMasteryRating(3)}
                  className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-semibold border transition-colors inline-flex items-center gap-1 ${
                    masteryRating === 3
                      ? 'bg-[var(--ok)]/15 text-[var(--ok)] border-[var(--ok)]'
                      : 'bg-[var(--surface)] text-[var(--text-muted)] border-[var(--line)]'
                  }`}
                >
                  <Star className="w-3.5 h-3.5" />
                  <span>Mastered (3)</span>
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={!reflectionText.trim()}
              className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 transition-opacity flex items-center justify-center gap-1.5 tabular-nums"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Log Teach-Back (+25 XP)</span>
            </button>
          </div>
        </form>
      </div>

      {/* Custom Question Modal */}
      {isNewPromptOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Add Custom Active Recall Question Tab"
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]"
        >
          <form
            onSubmit={handleAddCustomPrompt}
            className="w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-3"
          >
            <h4 className="text-sm font-semibold text-[var(--text)]">
              Add Custom Active Recall Question Tab
            </h4>
            <p className="text-xs text-[var(--text-muted)]">
              Create an evergreen inquiry to provoke deeper understanding whenever reviewing knowledge.
            </p>
            <input
              type="text"
              value={newQuestionText}
              onChange={e => setNewQuestionText(e.target.value)}
              placeholder="e.g. What mental model explains this system?"
              className="w-full min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setIsNewPromptOpen(false)}
                className="min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-semibold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={!newQuestionText.trim()}
                className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40"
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
