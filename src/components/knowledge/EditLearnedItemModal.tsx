import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { LearnedItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { X, HelpCircle, BookOpen, Brain, Tag, Bookmark, Check } from 'lucide-react';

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
    { id: 'learn', name: 'Learn & Intellect', colorVar: 'var(--cat-learn)' },
    { id: 'mind', name: 'Mind & Equilibrium', colorVar: 'var(--cat-mind)' },
    { id: 'body', name: 'Body & Movement', colorVar: 'var(--cat-body)' },
    { id: 'build', name: 'Build & Craft', colorVar: 'var(--cat-work)' },
    { id: 'care', name: 'Care & Rest', colorVar: 'var(--cat-rest)' },
    { id: 'faith', name: 'People & Stillness', colorVar: 'var(--cat-people)' }
  ];

  const sourceTypes = [
    { id: 'book', label: 'Book' },
    { id: 'video', label: 'Video / Talk' },
    { id: 'article', label: 'Article / Paper' },
    { id: 'experience', label: 'Life Experience' },
    { id: 'other', label: 'Note / Other' }
  ];

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
      <div className="relative w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 sm:p-6 text-[var(--text)]">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center">
              <Brain className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-medium tracking-tight text-[var(--text)]">
                {itemToEdit ? 'Edit Learned Concept' : 'Record New Lesson'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Crystallize key takeaways and active recall questions
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            aria-label="Close learned item modal"
            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="flex flex-col gap-4 mt-4">
          {/* Concept Title */}
          <div>
            <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
              Concept / Lesson Title *
            </label>
            <input
              type="text"
              required
              placeholder="e.g. The 2-Minute Habit Rule, Attention Residue"
              value={title}
              onChange={e => setTitle(e.target.value)}
              className="w-full min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] focus:border-[var(--line-strong)] text-sm text-[var(--text)] focus:outline-none transition-colors"
            />
          </div>

          {/* Pillar Domain */}
          <div>
            <label className="block text-xs font-medium text-[var(--text-2)] mb-1.5">
              Pillar Domain
            </label>
            <div className="grid grid-cols-3 gap-1.5">
              {pillars.map(p => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => setPillarId(p.id)}
                  aria-pressed={pillarId === p.id}
                  className={`min-h-[44px] py-2 px-2.5 rounded-xl text-xs font-medium border transition-colors text-left flex items-center gap-2 ${
                    pillarId === p.id
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <span
                    className="w-2 h-2 rounded-full shrink-0"
                    style={{ backgroundColor: p.colorVar }}
                  />
                  <span className="truncate">{p.name.split(' ')[0]}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Key Takeaway */}
          <div>
            <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
              Key Takeaway &amp; Principle *
            </label>
            <textarea
              required
              rows={3}
              placeholder="What did you learn? Summarize the insight in plain words..."
              value={takeaway}
              onChange={e => setTakeaway(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] focus:border-[var(--line-strong)] text-sm text-[var(--text)] focus:outline-none transition-colors"
            />
          </div>

          {/* Source Information */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                Source Title / Author
              </label>
              <input
                type="text"
                placeholder="e.g. Atomic Habits, Cal Newport"
                value={sourceTitle}
                onChange={e => setSourceTitle(e.target.value)}
                className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                Source Type
              </label>
              <select
                value={sourceType}
                onChange={e => setSourceType(e.target.value as LearnedItem['sourceType'])}
                className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none"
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
            <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
              Tags (comma-separated)
            </label>
            <input
              type="text"
              placeholder="e.g. habits, psychology, focus, sleep"
              value={tagsStr}
              onChange={e => setTagsStr(e.target.value)}
              className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none"
            />
          </div>

          {/* Active Recall Question & Answer */}
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5">
                <HelpCircle className="w-3.5 h-3.5" />
                <span>Active Recall Flashcard (SM-2 Spaced Review)</span>
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)] leading-relaxed">
              Adding a question and answer schedules this concept into your daily recall practice deck.
            </p>

            <div>
              <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                Flashcard Question (Front)
              </label>
              <input
                type="text"
                placeholder="e.g. What is the core rule of 2-minute habit entry?"
                value={recallPrompt}
                onChange={e => setRecallPrompt(e.target.value)}
                className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                Flashcard Answer (Back)
              </label>
              <textarea
                rows={2}
                placeholder="e.g. Make the starting ritual take under two minutes before expanding."
                value={recallAnswer}
                onChange={e => setRecallAnswer(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none"
              />
            </div>
          </div>

          {/* Bookmark Favorite */}
          <label className="flex items-center gap-2.5 cursor-pointer min-h-[44px] py-1">
            <input
              type="checkbox"
              checked={isFavorite}
              onChange={e => setIsFavorite(e.target.checked)}
              className="w-4 h-4 rounded text-[var(--ember)] focus:ring-0"
            />
            <span className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
              <Bookmark className={`w-3.5 h-3.5 ${isFavorite ? 'fill-[var(--ember)] text-[var(--ember)]' : 'text-[var(--text-2)]'}`} />
              <span>Bookmark as Favorite Insight</span>
            </span>
          </label>

          {/* Action Buttons */}
          <div className="flex items-center justify-end gap-2.5 pt-3 border-t border-[var(--line)] mt-1">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 py-2 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-medium flex items-center gap-1.5"
            >
              <Check className="w-4 h-4" />
              <span>{itemToEdit ? 'Save Changes' : 'Save Lesson'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
