import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { BookResourceItem } from '../../types';
import {
  BookOpen,
  Plus,
  Clock,
  Zap,
  Bookmark,
  Quote,
  Trash2,
  Trophy,
  Target
} from 'lucide-react';
import { ReadingSessionModal } from './ReadingSessionModal';
import { CustomBookModal } from './CustomBookModal';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export const ReadingHubView: React.FC = () => {
  const {
    state,
    deleteReadingSession,
    updateBookReadingStatus
  } = useApp();

  const [isSessionModalOpen, setIsSessionModalOpen] = useState(false);
  const [selectedBookForSession, setSelectedBookForSession] = useState<BookResourceItem | null>(null);
  const [isCustomBookModalOpen, setIsCustomBookModalOpen] = useState(false);
  const [confirmDeleteSessionId, setConfirmDeleteSessionId] = useState<string | null>(null);

  const [activeTabFilter, setActiveTabFilter] = useState<
    'currently_reading' | 'all' | 'completed' | 'want_to_read'
  >('currently_reading');

  const today = DateUtils.todayStr();

  const allSessions = state.readingSessions || [];
  const totalPagesRead = allSessions.reduce((acc, s) => acc + (s.pagesRead || 0), 0);
  const totalMinutesRead = allSessions.reduce((acc, s) => acc + (s.durationMinutes || 0), 0);
  const totalHoursRead = (totalMinutesRead / 60).toFixed(1);

  const todaySessions = allSessions.filter(s => s.date === today);
  const todayPagesRead = todaySessions.reduce((acc, s) => acc + (s.pagesRead || 0), 0);

  const completedBooks = state.bookResources.filter(b => b.status === 'completed');
  const activeBooks = state.bookResources.filter(b => b.status === 'reading');

  const avgSpeed =
    allSessions.length > 0 && totalMinutesRead > 0
      ? Math.round((totalPagesRead / totalMinutesRead) * 60)
      : 35;

  const filteredBooks = state.bookResources.filter(b => {
    if (activeTabFilter === 'currently_reading' && b.status !== 'reading') return false;
    if (activeTabFilter === 'completed' && b.status !== 'completed') return false;
    if (activeTabFilter === 'want_to_read' && b.status !== 'want_to_read') return false;
    return true;
  });

  const readingTargets = state.measurableTargets.filter(
    t => t.category === 'reading' && t.status === 'active'
  );

  const collectedQuotes: { quote: string; bookTitle: string; author?: string }[] = [];
  allSessions.forEach(s => {
    if (s.favoriteQuote && !collectedQuotes.some(q => q.quote === s.favoriteQuote)) {
      collectedQuotes.push({ quote: s.favoriteQuote, bookTitle: s.bookTitle, author: s.author });
    }
  });
  state.bookResources.forEach(b => {
    if (b.favoriteQuotes) {
      b.favoriteQuotes.forEach(fq => {
        if (!collectedQuotes.some(q => q.quote === fq)) {
          collectedQuotes.push({ quote: fq, bookTitle: b.title, author: b.author });
        }
      });
    }
  });

  const handleStartReading = (book?: BookResourceItem) => {
    soundManager.playChime('click');
    setSelectedBookForSession(book || null);
    setIsSessionModalOpen(true);
  };

  const handleConfirmDeleteSession = (id: string) => {
    soundManager.playChime('click');
    deleteReadingSession(id);
    setConfirmDeleteSessionId(null);
  };

  const formatLabel = (fmt?: string) => {
    if (fmt === 'physical') return 'Paper';
    if (fmt === 'ebook') return 'E-Book';
    return 'Audio';
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Header & Actions */}
      <div className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center shrink-0">
            <BookOpen className="w-5 h-5" />
          </div>
          <div>
            <h3 className="text-base font-semibold text-[var(--text-primary)] flex items-center gap-2 flex-wrap">
              <span>Reading &amp; Knowledge Progression</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--bg-raised)] text-[var(--good)] border border-[var(--border-subtle)] font-semibold">
                Learn Pillar
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-muted)]">
              Track books, page volume, reading pace, and saved quotes
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 w-full sm:w-auto">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsCustomBookModalOpen(true);
            }}
            className="min-h-[44px] px-3.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center gap-1.5 transition-colors"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>Add Book</span>
          </button>

          <button
            type="button"
            onClick={() => handleStartReading()}
            className="flex-1 sm:flex-initial min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 transition-opacity"
          >
            <BookOpen className="w-3.5 h-3.5" />
            <span>Log Reading Session</span>
          </button>
        </div>
      </div>

      {/* 4 Summary KPI Tiles */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-muted)]">
              Books Finished
            </span>
            <Trophy className="w-3.5 h-3.5 text-[var(--warn)]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)]">
            {completedBooks.length}{' '}
            <span className="text-xs font-normal text-[var(--text-muted)]">
              / {state.bookResources.length} total
            </span>
          </div>
          <span className="text-[11px] text-[var(--warn)] font-semibold tabular-nums">
            {activeBooks.length} in progress
          </span>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-muted)]">
              Pages Read
            </span>
            <BookOpen className="w-3.5 h-3.5 text-[var(--good)]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--good)]">
            {totalPagesRead} <span className="text-xs font-normal text-[var(--text-muted)]">pp</span>
          </div>
          <span className="text-[11px] text-[var(--good)] font-semibold tabular-nums">
            +{todayPagesRead} pp today
          </span>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-muted)]">
              Reading Time
            </span>
            <Clock className="w-3.5 h-3.5 text-[var(--text-muted)]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--text-primary)]">
            {totalHoursRead} <span className="text-xs font-normal text-[var(--text-muted)]">hrs</span>
          </div>
          <span className="text-[11px] text-[var(--text-muted)] tabular-nums">
            {totalMinutesRead} minutes total
          </span>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-muted)]">
              Reading Pace
            </span>
            <Zap className="w-3.5 h-3.5 text-[var(--warn)]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--warn)]">
            ~{avgSpeed} <span className="text-xs font-normal text-[var(--text-muted)]">p/hr</span>
          </div>
          <span className="text-[11px] text-[var(--text-muted)]">
            Average comprehension pace
          </span>
        </div>
      </div>

      {/* Active Reading Targets Overview */}
      {readingTargets.length > 0 && (
        <div className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-2.5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Target className="w-4 h-4 text-[var(--primary)]" />
              <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                Reading Targets &amp; Goals
              </h4>
            </div>
            <span className="text-[11px] font-semibold text-[var(--good)]">
              Active
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            {readingTargets.map(t => {
              const percent =
                t.targetValue > 0 ? Math.min(100, Math.round((t.currentProgress / t.targetValue) * 100)) : 0;
              return (
                <div
                  key={t.id}
                  className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-between gap-3"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span className="text-2xl shrink-0">{t.icon}</span>
                    <div className="min-w-0">
                      <div className="text-xs font-semibold text-[var(--text-primary)] truncate">
                        {t.title}
                      </div>
                      <div className="text-[11px] text-[var(--text-muted)] tabular-nums">
                        {t.currentProgress} / {t.targetValue} {t.unit} ({percent}%)
                      </div>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleStartReading()}
                    className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity shrink-0"
                  >
                    Log
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Reading Shelf Section with Filter Tabs */}
      <div className="flex flex-col gap-3">
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2.5 px-1">
          <div className="flex items-center gap-2">
            <Bookmark className="w-4 h-4 text-[var(--warn)]" />
            <h4 className="text-sm font-semibold text-[var(--text-primary)]">
              Book Shelf &amp; Field Guides
            </h4>
          </div>

          {/* Filter Pills */}
          <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold flex-wrap">
            <button
              type="button"
              onClick={() => setActiveTabFilter('currently_reading')}
              className={`min-h-[44px] px-3 rounded-lg transition-colors tabular-nums ${
                activeTabFilter === 'currently_reading'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              Reading ({activeBooks.length})
            </button>
            <button
              type="button"
              onClick={() => setActiveTabFilter('all')}
              className={`min-h-[44px] px-3 rounded-lg transition-colors tabular-nums ${
                activeTabFilter === 'all'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              All ({state.bookResources.length})
            </button>
            <button
              type="button"
              onClick={() => setActiveTabFilter('completed')}
              className={`min-h-[44px] px-3 rounded-lg transition-colors tabular-nums ${
                activeTabFilter === 'completed'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              Finished ({completedBooks.length})
            </button>
          </div>
        </div>

        {/* Books List */}
        <div className="grid grid-cols-1 gap-2.5">
          {filteredBooks.map(book => {
            const pages = book.pagesRead || 0;
            const total = book.totalPages || 1;
            const pct = Math.min(100, Math.round((pages / total) * 100));

            return (
              <div
                key={book.id}
                className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-3"
              >
                <div className="flex items-start justify-between gap-3 flex-wrap sm:flex-nowrap">
                  <div className="flex items-start gap-3 min-w-0">
                    <div className="w-12 h-14 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-3xl shrink-0">
                      {book.coverEmoji}
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h5 className="text-sm font-semibold text-[var(--text-primary)]">
                          {book.title}
                        </h5>
                        <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] font-semibold">
                          {book.category}
                        </span>
                        {book.format && (
                          <span className="text-[11px] text-[var(--text-muted)]">
                            {formatLabel(book.format)}
                          </span>
                        )}
                      </div>
                      <p className="text-xs font-semibold text-[var(--text-muted)] mt-0.5">
                        {book.author}
                      </p>
                      <p className="text-xs text-[var(--text-secondary)] mt-1 line-clamp-2">
                        {book.description}
                      </p>
                    </div>
                  </div>

                  <div className="flex sm:flex-col items-center sm:items-end gap-1.5 shrink-0 w-full sm:w-auto justify-end">
                    <button
                      type="button"
                      onClick={() => handleStartReading(book)}
                      className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center gap-1.5 whitespace-nowrap"
                    >
                      <BookOpen className="w-3.5 h-3.5" />
                      <span>{book.status === 'completed' ? 'Re-read' : 'Log / Read'}</span>
                    </button>

                    <select
                      aria-label={`Status for ${book.title}`}
                      value={book.status}
                      onChange={e =>
                        updateBookReadingStatus(
                          book.id,
                          e.target.value as 'reading' | 'want_to_read' | 'completed' | 'paused'
                        )
                      }
                      className="min-h-[44px] text-xs px-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] focus:outline-none focus:border-[var(--primary)]"
                    >
                      <option value="reading">Reading</option>
                      <option value="want_to_read">Want to Read</option>
                      <option value="completed">Completed</option>
                      <option value="paused">Paused</option>
                    </select>
                  </div>
                </div>

                {/* Progress Bar & Pages read */}
                <div className="flex items-center gap-3 pt-2 border-t border-[var(--border-subtle)]">
                  <div className="flex-1 h-2 rounded-full bg-[var(--bg-canvas)] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[var(--primary)] transition-all duration-300"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <div className="text-xs font-semibold font-mono tabular-nums text-[var(--warn)] whitespace-nowrap">
                    {pages} / {total} pp ({pct}%)
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Recent Reading Sessions Timeline */}
      <div className="flex flex-col gap-3">
        <div className="flex items-center justify-between px-1">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 text-[var(--primary)]" />
            <h4 className="text-sm font-semibold text-[var(--text-primary)]">
              Recent Reading Sessions
            </h4>
          </div>
          <span className="text-[11px] font-semibold tabular-nums text-[var(--text-muted)]">
            {allSessions.length} total sessions
          </span>
        </div>

        {allSessions.length === 0 ? (
          <div className="p-8 rounded-3xl bg-[var(--bg-surface)] border border-dashed border-[var(--border-subtle)] text-center flex flex-col items-center justify-center gap-2">
            <BookOpen className="w-8 h-8 text-[var(--text-muted)]" />
            <h5 className="text-xs font-semibold text-[var(--text-primary)]">
              No Reading Sessions Recorded Yet
            </h5>
            <p className="text-[11px] text-[var(--text-muted)] max-w-xs">
              Log a short reading session or enter pages read to start building momentum.
            </p>
            <button
              type="button"
              onClick={() => handleStartReading()}
              className="mt-2 min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
            >
              Start First Reading Session
            </button>
          </div>
        ) : (
          <div className="flex flex-col gap-2.5">
            {allSessions.slice(0, 8).map(session => {
              const isConfirming = confirmDeleteSessionId === session.id;
              return (
                <div
                  key={session.id}
                  className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-2 hover:border-[var(--primary)] transition-colors"
                >
                  <div className="flex items-start justify-between gap-2 flex-wrap">
                    <div className="flex items-start gap-2.5 min-w-0">
                      <div className="w-9 h-9 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] shrink-0">
                        <BookOpen className="w-4 h-4" />
                      </div>
                      <div className="min-w-0">
                        <div className="text-xs font-semibold text-[var(--text-primary)]">
                          {session.bookTitle}
                        </div>
                        <div className="text-[11px] text-[var(--text-muted)] flex items-center gap-2 flex-wrap tabular-nums">
                          <span>{session.date}</span>
                          <span>•</span>
                          <span className="text-[var(--good)] font-semibold">
                            +{session.pagesRead} pages (pp. {session.startPage}–{session.endPage})
                          </span>
                          <span>•</span>
                          <span>{session.durationMinutes} min</span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      {session.readingSpeedPpm && (
                        <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--warn)] font-semibold tabular-nums">
                          ~{session.readingSpeedPpm} p/h
                        </span>
                      )}
                      {isConfirming ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => handleConfirmDeleteSession(session.id)}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                          >
                            Delete
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteSessionId(null)}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] text-xs font-semibold"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteSessionId(session.id)}
                          aria-label={`Delete reading session for ${session.bookTitle}`}
                          className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-raised)] transition-colors"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>

                  {session.favoriteQuote && (
                    <div className="p-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--warn)] text-[11px] text-[var(--warn)] italic flex items-start gap-1.5">
                      <Quote className="w-3.5 h-3.5 shrink-0 mt-0.5" />
                      <span>&ldquo;{session.favoriteQuote}&rdquo;</span>
                    </div>
                  )}

                  {session.notes && !session.notes.startsWith('Read pages') && (
                    <p className="text-[11px] text-[var(--text-secondary)] pl-11 whitespace-pre-line">
                      {session.notes}
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Extracted Quotes & Highlights */}
      {collectedQuotes.length > 0 && (
        <div className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <Quote className="w-4 h-4 text-[var(--warn)]" />
            <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)] tabular-nums">
              Saved Quotes &amp; Highlights ({collectedQuotes.length})
            </h4>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {collectedQuotes.slice(0, 4).map((q, idx) => (
              <div
                key={idx}
                className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col justify-between gap-2"
              >
                <p className="text-xs italic text-[var(--text-primary)] leading-relaxed">
                  &ldquo;{q.quote}&rdquo;
                </p>
                <div className="text-[11px] font-semibold text-[var(--warn)] self-end">
                  — {q.bookTitle}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Modals */}
      <ReadingSessionModal
        isOpen={isSessionModalOpen}
        onClose={() => setIsSessionModalOpen(false)}
        preselectedBook={selectedBookForSession}
      />

      <CustomBookModal
        isOpen={isCustomBookModalOpen}
        onClose={() => setIsCustomBookModalOpen(false)}
      />
    </div>
  );
};
