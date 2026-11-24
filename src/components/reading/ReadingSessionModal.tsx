import React, { useState, useEffect, useRef } from 'react';
import { useApp } from '../../context/AppContext';
import { BookResourceItem } from '../../types';
import {
  BookOpen,
  Clock,
  Play,
  Pause,
  RotateCcw,
  CheckCircle2,
  X,
  Quote,
  Star,
  Zap,
  Award
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface ReadingSessionModalProps {
  isOpen: boolean;
  onClose: () => void;
  preselectedBook?: BookResourceItem | null;
}

export const ReadingSessionModal: React.FC<ReadingSessionModalProps> = ({
  isOpen,
  onClose,
  preselectedBook = null
}) => {
  const { state, logReadingSession, showToast } = useApp();

  const [activeMode, setActiveMode] = useState<'timer' | 'direct'>('direct');
  const [selectedBookId, setSelectedBookId] = useState<string>(
    preselectedBook ? preselectedBook.id : state.bookResources[0]?.id || ''
  );

  const [customTitle, setCustomTitle] = useState('');
  const [customAuthor, setCustomAuthor] = useState('');

  const currentBook = state.bookResources.find(b => b.id === selectedBookId);
  const initialStartPage = currentBook ? currentBook.pagesRead || 0 : 0;
  const [startPage, setStartPage] = useState<number>(initialStartPage);
  const [endPage, setEndPage] = useState<number>(initialStartPage + 15);

  const [durationMinutes, setDurationMinutes] = useState<number>(25);
  const [sessionDate] = useState<string>(DateUtils.todayStr());

  const [notes, setNotes] = useState<string>('');
  const [favoriteQuote, setFavoriteQuote] = useState<string>('');
  const [userRating, setUserRating] = useState<number>(5);

  const [isTimerRunning, setIsTimerRunning] = useState<boolean>(false);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  useEffect(() => {
    if (currentBook) {
      const cur = currentBook.pagesRead || 0;
      setStartPage(cur);
      setEndPage(cur + 15);
    }
  }, [selectedBookId]);

  useEffect(() => {
    if (isTimerRunning) {
      timerRef.current = setInterval(() => {
        setElapsedSeconds(prev => prev + 1);
      }, 1000);
    } else if (timerRef.current) {
      clearInterval(timerRef.current);
    }
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [isTimerRunning]);

  if (!isOpen) return null;

  const pagesRead = Math.max(0, endPage - startPage);
  const effectiveDuration =
    activeMode === 'timer' ? Math.max(1, Math.round(elapsedSeconds / 60)) : durationMinutes;
  const readingSpeedPpm =
    effectiveDuration > 0 ? Number(((pagesRead / effectiveDuration) * 60).toFixed(1)) : 0;
  const isFinishingBook = currentBook ? endPage >= currentBook.totalPages : false;

  const handleToggleTimer = () => {
    soundManager.playChime('click');
    setIsTimerRunning(!isTimerRunning);
  };

  const handleResetTimer = () => {
    soundManager.playChime('click');
    setIsTimerRunning(false);
    setElapsedSeconds(0);
  };

  const handleInsertTimestamp = () => {
    soundManager.playChime('click');
    const stamp = `[${DateUtils.todayStr()} ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}] `;
    setNotes(prev => (prev ? `${prev}\n${stamp}` : stamp));
  };

  const handleSaveSession = () => {
    if (pagesRead <= 0 && effectiveDuration <= 0) {
      showToast('Please enter pages read or session duration');
      return;
    }

    const title = currentBook ? currentBook.title : customTitle.trim() || 'Untitled Book';
    const author = currentBook ? currentBook.author : customAuthor.trim() || undefined;

    logReadingSession({
      bookId: currentBook ? currentBook.id : null,
      bookTitle: title,
      author,
      startPage,
      endPage,
      durationMinutes: effectiveDuration,
      notes: notes.trim() || undefined,
      favoriteQuote: favoriteQuote.trim() || undefined,
      date: sessionDate
    });

    onClose();
  };

  const formatTimer = (sec: number) => {
    const mins = Math.floor(sec / 60);
    const secs = sec % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="reading-session-modal-title"
      className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3.5 sm:p-4"
    >
      <div className="w-full max-w-lg max-h-[92vh] rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col overflow-hidden text-[var(--text-primary)]">
        {/* Modal Header */}
        <div className="p-4 border-b border-[var(--border-subtle)] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center shrink-0">
              <BookOpen className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h3 id="reading-session-modal-title" className="text-base font-semibold text-[var(--text-primary)] flex items-center gap-1.5 flex-wrap">
                <span>Log Reading Session</span>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--bg-raised)] text-[var(--good)] border border-[var(--border-subtle)] font-semibold tabular-nums">
                  +25 Learn XP
                </span>
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Track pages, session duration, reading pace, and quotes
              </p>
            </div>
          </div>

          <button
            type="button"
            aria-label="Close modal"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Mode Selector Tabs */}
        <div className="grid grid-cols-2 p-1.5 m-3 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] gap-1.5">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('direct');
            }}
            className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-2 transition-colors ${
              activeMode === 'direct'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Zap className="w-3.5 h-3.5" />
            <span>Quick Log</span>
          </button>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('timer');
            }}
            className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-2 transition-colors ${
              activeMode === 'timer'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>Live Reading Timer</span>
          </button>
        </div>

        {/* Modal Scrollable Body */}
        <div className="flex-1 overflow-y-auto px-4 pb-4 flex flex-col gap-4">
          {/* Book Selection */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
              Select Book
            </label>
            <select
              value={selectedBookId}
              onChange={e => setSelectedBookId(e.target.value)}
              className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
            >
              {state.bookResources.map(book => (
                <option key={book.id} value={book.id}>
                  {book.title} ({book.author}) — p. {book.pagesRead}/{book.totalPages}
                </option>
              ))}
              <option value="custom">Enter Custom Book / Article</option>
            </select>
          </div>

          {selectedBookId === 'custom' && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
              <div className="flex flex-col gap-1">
                <label className="text-[10px] font-semibold text-[var(--text-muted)]">Title</label>
                <input
                  type="text"
                  value={customTitle}
                  onChange={e => setCustomTitle(e.target.value)}
                  placeholder="e.g. Deep Work"
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label className="text-[10px] font-semibold text-[var(--text-muted)]">Author</label>
                <input
                  type="text"
                  value={customAuthor}
                  onChange={e => setCustomAuthor(e.target.value)}
                  placeholder="e.g. Cal Newport"
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>
            </div>
          )}

          {/* Book Preview Card */}
          {currentBook && selectedBookId !== 'custom' && (
            <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <span className="text-3xl shrink-0">{currentBook.coverEmoji}</span>
                <div className="min-w-0">
                  <h4 className="text-xs font-semibold text-[var(--text-primary)] truncate">
                    {currentBook.title}
                  </h4>
                  <p className="text-[11px] text-[var(--text-muted)] truncate">
                    {currentBook.author} • <span className="text-[var(--warn)]">{currentBook.category}</span>
                  </p>
                </div>
              </div>

              <div className="text-right shrink-0 tabular-nums">
                <div className="text-xs font-semibold text-[var(--good)]">
                  {Math.round(((currentBook.pagesRead || 0) / (currentBook.totalPages || 1)) * 100)}%
                </div>
                <div className="text-[11px] text-[var(--text-muted)]">
                  {currentBook.pagesRead || 0} / {currentBook.totalPages} pp
                </div>
              </div>
            </div>
          )}

          {/* Live Timer Mode Body */}
          {activeMode === 'timer' && (
            <div className="flex flex-col items-center justify-center p-6 rounded-3xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] gap-4">
              <div className="text-[11px] font-semibold tracking-widest uppercase text-[var(--text-muted)]">
                {isTimerRunning ? 'Reading In Progress' : 'Ready To Read'}
              </div>

              <div className="text-5xl font-semibold font-mono tabular-nums text-[var(--text-primary)] tracking-tight">
                {formatTimer(elapsedSeconds)}
              </div>

              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={handleToggleTimer}
                  className={`min-h-[48px] px-6 rounded-2xl text-xs font-semibold flex items-center gap-2 transition-colors ${
                    isTimerRunning
                      ? 'bg-[var(--warn)] text-black'
                      : 'bg-[var(--primary)] text-[var(--on-primary)]'
                  }`}
                >
                  {isTimerRunning ? (
                    <>
                      <Pause className="w-4 h-4 fill-current" />
                      <span>Pause</span>
                    </>
                  ) : (
                    <>
                      <Play className="w-4 h-4 fill-current" />
                      <span>Start Reading</span>
                    </>
                  )}
                </button>

                <button
                  type="button"
                  onClick={handleResetTimer}
                  aria-label="Reset timer"
                  className="min-h-[48px] min-w-[48px] rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-colors"
                >
                  <RotateCcw className="w-4 h-4" />
                </button>
              </div>
            </div>
          )}

          {/* Page Range Input */}
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
              <label className="text-[10px] font-semibold text-[var(--text-muted)]">
                Start Page
              </label>
              <input
                type="number"
                min={0}
                value={startPage}
                onChange={e => setStartPage(Math.max(0, parseInt(e.target.value) || 0))}
                className="min-h-[44px] px-2 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-sm font-semibold tabular-nums text-[var(--text-primary)] text-center focus:outline-none focus:border-[var(--primary)]"
              />
            </div>

            <div className="flex flex-col gap-1.5 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
              <label className="text-[10px] font-semibold text-[var(--text-muted)]">
                End Page
              </label>
              <input
                type="number"
                min={startPage}
                value={endPage}
                onChange={e => setEndPage(Math.max(startPage, parseInt(e.target.value) || startPage))}
                className="min-h-[44px] px-2 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-sm font-semibold tabular-nums text-[var(--warn)] text-center focus:outline-none focus:border-[var(--warn)]"
              />
            </div>
          </div>

          {/* Direct Duration Controls */}
          {activeMode === 'direct' && (
            <div className="flex flex-col gap-2 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
              <div className="flex items-center justify-between">
                <label className="text-[10px] font-semibold text-[var(--text-muted)]">
                  Reading Duration
                </label>
                <span className="text-xs font-semibold tabular-nums text-[var(--good)]">
                  {durationMinutes} minutes
                </span>
              </div>

              <div className="flex items-center gap-1.5 flex-wrap">
                {[10, 15, 20, 25, 30, 45, 60].map(mins => (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setDurationMinutes(mins);
                    }}
                    className={`min-h-[44px] min-w-[44px] px-3 rounded-xl text-xs font-semibold tabular-nums transition-colors border ${
                      durationMinutes === mins
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                        : 'bg-[var(--bg-canvas)] text-[var(--text-muted)] hover:text-[var(--text-primary)] border-[var(--border-subtle)]'
                    }`}
                  >
                    {mins}m
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Velocity & Progress Summary */}
          <div className="p-3 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Zap className="w-4 h-4 text-[var(--warn)] shrink-0" />
              <div className="tabular-nums">
                <span className="text-xs font-semibold text-[var(--text-primary)]">
                  {pagesRead} pages read
                </span>
                <span className="text-[11px] text-[var(--text-muted)] block">
                  Pace: ~{readingSpeedPpm} pages/hr
                </span>
              </div>
            </div>

            <div className="text-right tabular-nums">
              <span className="text-xs font-semibold text-[var(--good)]">
                +{25 + Math.min(25, pagesRead)} XP
              </span>
              <span className="text-[11px] text-[var(--warn)] flex items-center justify-end gap-1">
                <Award className="w-3 h-3" />
                <span>+2 Coins</span>
              </span>
            </div>
          </div>

          {/* Favorite Quote Field */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] flex items-center gap-1">
              <Quote className="w-3 h-3 text-[var(--warn)]" />
              <span>Memorable Quote or Insight (Optional)</span>
            </label>
            <input
              type="text"
              value={favoriteQuote}
              onChange={e => setFavoriteQuote(e.target.value)}
              placeholder='e.g. "You do not rise to the level of your goals. You fall to the level of your systems."'
              className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          {/* Personal Notes */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <label className="text-[10px] font-semibold text-[var(--text-muted)]">
                Personal Takeaways &amp; Commitments
              </label>
              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="min-h-[44px] px-2 text-[11px] font-semibold text-[var(--warn)] hover:underline flex items-center gap-1"
              >
                <Clock className="w-3.5 h-3.5" />
                <span>Insert Timestamp</span>
              </button>
            </div>
            <textarea
              rows={3}
              value={notes}
              onChange={e => setNotes(e.target.value)}
              placeholder="What did you learn? How will you apply this principle today?"
              className="p-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          {/* Rating selector on book completion */}
          {isFinishingBook && (
            <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] flex flex-col gap-2">
              <div className="flex items-center gap-2">
                <Award className="w-4 h-4 text-[var(--warn)]" />
                <h4 className="text-xs font-semibold text-[var(--text-primary)]">
                  Book Completed — Rate This Book
                </h4>
              </div>
              <div className="flex items-center gap-1.5">
                {[1, 2, 3, 4, 5].map(star => (
                  <button
                    key={star}
                    type="button"
                    aria-label={`Rate ${star} stars`}
                    onClick={() => {
                      soundManager.playChime('click');
                      setUserRating(star);
                    }}
                    className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center hover:bg-[var(--bg-surface)] transition-colors"
                  >
                    <Star
                      className={`w-5 h-5 ${
                        userRating >= star
                          ? 'text-[var(--warn)] fill-[var(--warn)]'
                          : 'text-[var(--text-muted)]'
                      }`}
                    />
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Modal Footer Actions */}
        <div className="p-4 border-t border-[var(--border-subtle)] flex items-center justify-between gap-3">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors"
          >
            Cancel
          </button>

          <button
            type="button"
            onClick={handleSaveSession}
            className="flex-1 min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-2"
          >
            <CheckCircle2 className="w-4 h-4" />
            <span>Complete &amp; Log Reading</span>
          </button>
        </div>
      </div>
    </div>
  );
};
