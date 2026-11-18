import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { LearnedItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { X, Sparkles, BookOpen, Brain, Tag, Bookmark, Check } from 'lucide-react';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  itemToEdit?: LearnedItem | null;
}

export const EditLearnedItemModal: React.FC<Props> = ({ isOpen, onClose, itemToEdit }) => {
  const { addLearnedItem, updateLearnedItem } = useApp();

  const [title, setTitle] = useState('');
  const [pillarId, setPillarId] = useState('learn');
  const [category, setCategory] = useState('');
  const [takeaway, setTakeaway] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');
  const [sourceType, setSourceType] = useState<LearnedItem['sourceType']>('book');
  const [tagsStr, setTagsStr] = useState('');
  const [recallPrompt, setRecallPrompt] = useState('');
  const [recallAnswer, setRecallAnswer] = useState('');
  const [isFavorite, setIsFavorite] = useState(false);

  useEffect(() => {
    if (itemToEdit) {
      setTitle(itemToEdit.title);
      setPillarId(itemToEdit.pillarId);
      setCategory(itemToEdit.category || '');
      setTakeaway(itemToEdit.takeaway);
      setSourceTitle(itemToEdit.sourceTitle || '');
      setSourceType(itemToEdit.sourceType || 'book');
      setTagsStr((itemToEdit.tags || []).join(', '));
      setRecallPrompt(itemToEdit.recallPrompt || '');
      setRecallAnswer(itemToEdit.recallAnswer || '');
      setIsFavorite(itemToEdit.isFavorite || false);
    } else {
      setTitle('');
      setPillarId('learn');
      setCategory('General');
      setTakeaway('');
      setSourceTitle('');
      setSourceType('book');
      setTagsStr('');
      setRecallPrompt('');
      setRecallAnswer('');
      setIsFavorite(false);
    }
  }, [itemToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !takeaway.trim()) return;

    const tags = tagsStr
      .split(',')
      .map(t => t.trim().toLowerCase())
      .filter(t => t.length > 0);

    if (itemToEdit) {
      updateLearnedItem(itemToEdit.id, {
        title: title.trim(),
        pillarId,
        category: category.trim() || 'General',
        takeaway: takeaway.trim(),
        sourceTitle: sourceTitle.trim(),
        sourceType,
        tags,
        recallPrompt: recallPrompt.trim(),
        recallAnswer: recallAnswer.trim(),
        isFavorite
      });
    } else {
      addLearnedItem({
        title: title.trim(),
        pillarId,
        category: category.trim() || 'General',
        takeaway: takeaway.trim(),
        sourceTitle: sourceTitle.trim(),
        sourceType,
        tags,
        recallPrompt: recallPrompt.trim(),
        recallAnswer: recallAnswer.trim(),
        repetitions: 0,
        easeFactor: 2.5,
        intervalDays: 1,
        nextReviewDate: DateUtils.todayStr(),
        masteryLevel: 'seedling',
        isFavorite
      });
    }

    onClose();
  };

  const pillars = [
    { id: 'learn', name: 'Learn & Intellect', icon: '🌱' },
    { id: 'mind', name: 'Mind & Equilibrium', icon: '🪞' },
    { id: 'body', name: 'Body & Movement', icon: '🏋️' },
    { id: 'build', name: 'Build & Productivity', icon: '🛠️' },
    { id: 'care', name: 'Care & Sanctuary', icon: '🌿' },
    { id: 'faith', name: 'Faith & Stillness', icon: '🕯️' }
  ];

  const sourceTypes = [
    { id: 'book', label: 'Book' },
    { id: 'video', label: 'Video / Talk' },
    { id: 'article', label: 'Article / Paper' },
    { id: 'experience', label: 'Life Experience' },
    { id: 'other', label: 'Epiphany / Other' }
  ];

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-default)] shadow-2xl p-5 sm:p-6 text-[var(--text-primary)]">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2">
            <div className="w-9 h-9 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center text-lg">
              <Brain className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-black tracking-tight">
                {itemToEdit ? 'Edit Learned Concept' : 'Record New Wisdom'}
              </h2>
              <p className="text-[11px] text-[var(--text-muted)]">
                Crystallize key takeaways and active recall questions
              </p>
            </div>
          </div>
          <button
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="w-8 h-8 rounded-full flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="flex flex-col gap-4 mt-4">
          {/* Concept Title */}
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1">
              Concept / Lesson Title *
            </label>
            <input
              type="text"
              required
              placeholder="e.g. The 2-Minute Habit Rule, Attention Residue"
              value={title}
              onChange={e => setTitle(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] focus:border-[var(--accent-sage)] text-sm font-semibold text-[var(--text-primary)] focus:outline-none transition-colors"
            />
          </div>

          {/* Pillar Domain */}
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1.5">
              Pillar Domain
            </label>
            <div className="grid grid-cols-3 gap-1.5">
              {pillars.map(p => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => setPillarId(p.id)}
                  className={`py-2 px-2.5 rounded-xl text-xs font-bold border transition-all text-left flex items-center gap-1.5 ${
                    pillarId === p.id
                      ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--accent-sage)] shadow-xs'
                      : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  <span>{p.icon}</span>
                  <span className="truncate">{p.name.split(' ')[0]}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Key Takeaway */}
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1">
              Key Takeaway & Principle *
            </label>
            <textarea
              required
              rows={3}
              placeholder="What did you learn? Summarize the insight in plain words..."
              value={takeaway}
              onChange={e => setTakeaway(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] focus:border-[var(--accent-sage)] text-xs font-medium text-[var(--text-primary)] focus:outline-none transition-colors"
            />
          </div>

          {/* Source Information */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1">
                Source Title / Author
              </label>
              <input
                type="text"
                placeholder="e.g. Atomic Habits, Cal Newport"
                value={sourceTitle}
                onChange={e => setSourceTitle(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1">
                Source Type
              </label>
              <select
                value={sourceType}
                onChange={e => setSourceType(e.target.value as any)}
                className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none"
              >
                {sourceTypes.map(st => (
                  <option key={st.id} value={st.id}>
                    {st.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Tags */}
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[var(--text-muted)] mb-1">
              Tags (comma-separated)
            </label>
            <input
              type="text"
              placeholder="e.g. habits, psychology, focus, sleep"
              value={tagsStr}
              onChange={e => setTagsStr(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none"
            />
          </div>

          {/* Active Recall Question & Answer */}
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-black uppercase tracking-wider text-[var(--accent-amber)] flex items-center gap-1.5">
                <Sparkles className="w-3.5 h-3.5" />
                <span>Active Recall Flashcard (SM-2 Spaced Review)</span>
              </span>
            </div>
            <p className="text-[11px] text-[var(--text-muted)] leading-relaxed">
              Adding a question and answer schedules this concept into your daily recall practice deck.
            </p>

            <div>
              <label className="block text-[11px] font-bold text-[var(--text-secondary)] mb-1">
                Flashcard Question (Front)
              </label>
              <input
                type="text"
                placeholder="e.g. What is the core rule of 2-minute habit entry?"
                value={recallPrompt}
                onChange={e => setRecallPrompt(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-[11px] font-bold text-[var(--text-secondary)] mb-1">
                Flashcard Answer (Back)
              </label>
              <textarea
                rows={2}
                placeholder="e.g. Make the starting ritual take under two minutes before expanding."
                value={recallAnswer}
                onChange={e => setRecallAnswer(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none"
              />
            </div>
          </div>

          {/* Bookmark Favorite */}
          <label className="flex items-center gap-2 cursor-pointer py-1">
            <input
              type="checkbox"
              checked={isFavorite}
              onChange={e => setIsFavorite(e.target.checked)}
              className="w-4 h-4 rounded text-[var(--accent-amber)] focus:ring-0"
            />
            <span className="text-xs font-bold text-[var(--text-secondary)] flex items-center gap-1">
              <Bookmark className={`w-3.5 h-3.5 ${isFavorite ? 'fill-[var(--accent-amber)] text-[var(--accent-amber)]' : ''}`} />
              <span>Bookmark as Favorite Insight</span>
            </span>
          </label>

          {/* Action Buttons */}
          <div className="flex items-center justify-end gap-2.5 pt-3 border-t border-[var(--border-subtle)] mt-1">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2.5 rounded-xl border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-5 py-2.5 rounded-xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-xs font-black shadow-md active:scale-95 transition-all flex items-center gap-1.5"
            >
              <Check className="w-4 h-4" />
              <span>{itemToEdit ? 'Save Changes' : 'Crystallize Wisdom (+25 XP)'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
