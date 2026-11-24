import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { BookResourceItem } from '../../types';
import { BookOpen, X, Check, Sparkles } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface CustomBookModalProps {
  isOpen: boolean;
  onClose: () => void;
}

const EMOJI_OPTIONS = ['📖', '📚', '🧠', '🛡️', '⚡', '💡', '🌱', '🦉', '🎯', '🌊', '🔬', '🔥', '💎', '🧭', '⚖️', '🗝️', '🚀', '🎨'];

const CATEGORY_OPTIONS = [
  'Personal Growth',
  'Deep Work & Focus',
  'Psychology & Mind',
  'High EQ & Emotions',
  'Healthy Boundaries',
  'Handling Conflict',
  'Communication & Rapport',
  'Philosophy & Stoicism',
  'Health & Vitality',
  'Technology & Code'
];

export const CustomBookModal: React.FC<CustomBookModalProps> = ({ isOpen, onClose }) => {
  const { addCustomBook, showToast } = useApp();

  const [title, setTitle] = useState('');
  const [author, setAuthor] = useState('');
  const [category, setCategory] = useState('Personal Growth');
  const [totalPages, setTotalPages] = useState<number>(250);
  const [coverEmoji, setCoverEmoji] = useState('📖');
  const [subtitle, setSubtitle] = useState('');
  const [description, setDescription] = useState('');
  const [format, setFormat] = useState<'physical' | 'ebook' | 'audiobook'>('physical');
  const [status, setStatus] = useState<BookResourceItem['status']>('reading');
  const [externalUrl, setExternalUrl] = useState('');

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast('Please provide a book title');
      return;
    }

    addCustomBook({
      title: title.trim(),
      author: author.trim() || 'Unknown Author',
      category,
      coverEmoji,
      subtitle: subtitle.trim() || 'A transformative read',
      description: description.trim() || `Personal study book on ${category}.`,
      coreFramework: 'Key Mental Models & Practical Exercises',
      keyConcepts: [category, 'Self-Mastery', 'Reflective Action'],
      fullGuideContent: `# ${title.trim()}\nBy ${author.trim() || 'Author'}\n\nTrack your notes, quotes, and practical application as you progress.`,
      chapters: [
        {
          id: 'ch_1',
          title: 'Part 1: Core Foundation & Principles',
          summary: 'Introduction to main concepts and mental models.',
          keyTakeaways: ['Foundational insight', 'Initial awareness'],
          practicalExercise: 'Daily reflection upon reading.',
          read: false
        }
      ],
      readingProgressPercent: 0,
      status,
      format,
      userNotes: '',
      externalUrl: externalUrl.trim() || '',
      isFavorite: false,
      pagesRead: 0,
      totalPages: Math.max(1, totalPages),
      startDate: DateUtils.todayStr()
    });

    soundManager.playChime('success');
    showToast(`Added "${title.trim()}" to your reading shelf!`);
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Add Book to Shelf"
      className="fixed inset-0 z-50 bg-[var(--modal-backdrop)] flex items-center justify-center p-3.5 sm:p-4"
    >
      <div className="w-full max-w-md max-h-[90vh] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] flex flex-col overflow-hidden">
        {/* Header */}
        <div className="p-4 border-b border-[var(--line)] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-lg shrink-0">
              {coverEmoji}
            </div>
            <div className="min-w-0">
              <h3 className="text-base font-semibold text-[var(--text)] truncate">
                Add Book to Shelf
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Add any title you are reading or plan to read
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close add book modal"
            className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text)] shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Scrollable Form Body */}
        <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto p-4 flex flex-col gap-3.5">
          {/* Cover Emoji Selector */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Cover Icon
            </label>
            <div className="flex items-center gap-1.5 flex-wrap">
              {EMOJI_OPTIONS.map(em => (
                <button
                  key={em}
                  type="button"
                  aria-pressed={coverEmoji === em}
                  aria-label={`Select cover icon ${em}`}
                  onClick={() => {
                    soundManager.playChime('click');
                    setCoverEmoji(em);
                  }}
                  className={`min-w-[44px] min-h-[44px] rounded-xl text-base flex items-center justify-center border transition-colors ${
                    coverEmoji === em
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--accent)] ring-2 ring-[var(--accent)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {em}
                </button>
              ))}
            </div>
          </div>

          {/* Title */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Book Title *
            </label>
            <input
              type="text"
              required
              value={title}
              onChange={e => setTitle(e.target.value)}
              placeholder="e.g. Atomic Habits"
              className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
          </div>

          {/* Author */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Author
            </label>
            <input
              type="text"
              value={author}
              onChange={e => setAuthor(e.target.value)}
              placeholder="e.g. James Clear"
              className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
          </div>

          {/* Total Pages & Format */}
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Total Pages
              </label>
              <input
                type="number"
                min={1}
                value={totalPages}
                onChange={e => setTotalPages(Math.max(1, parseInt(e.target.value, 10) || 1))}
                className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)] tabular-nums"
              />
            </div>

            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Format
              </label>
              <select
                value={format}
                onChange={e => setFormat(e.target.value as any)}
                className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
              >
                <option value="physical">Physical Book</option>
                <option value="ebook">E-Book / Kindle</option>
                <option value="audiobook">Audiobook</option>
              </select>
            </div>
          </div>

          {/* Category & Status */}
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Category
              </label>
              <select
                value={category}
                onChange={e => setCategory(e.target.value)}
                className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
              >
                {CATEGORY_OPTIONS.map(c => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>

            <div className="flex flex-col gap-1">
              <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Status
              </label>
              <select
                value={status}
                onChange={e => setStatus(e.target.value as any)}
                className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
              >
                <option value="reading">Reading Now</option>
                <option value="want_to_read">Want to Read</option>
                <option value="completed">Completed</option>
                <option value="paused">Paused</option>
              </select>
            </div>
          </div>

          {/* Subtitle / Key Topic */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Subtitle / One-Line Theme
            </label>
            <input
              type="text"
              value={subtitle}
              onChange={e => setSubtitle(e.target.value)}
              placeholder="e.g. Tiny Changes, Remarkable Results"
              className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
          </div>

          {/* Footer Submit */}
          <div className="pt-2 flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] py-2.5 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center gap-1.5"
            >
              <Check className="w-3.5 h-3.5" />
              <span>Add to Library</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
