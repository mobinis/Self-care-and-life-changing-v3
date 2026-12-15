import React, { useState, useMemo } from 'react';
import { useApp } from '../context/AppContext';
import { BookOpen, Check, Save, Plus, Clock, Calendar, Target, X, PenLine, ExternalLink, Trash2, Gem } from 'lucide-react';
import { BookResourceItem } from '../types';
import { soundManager } from '../utils/soundHaptics';
import { ReadingSessionModal } from '../components/reading/ReadingSessionModal';
import { CustomBookModal } from '../components/reading/CustomBookModal';
import { createSchedulePrefillFromBook } from '../utils/recordInterconnectionHelpers';
import { EntityIcon } from '../components/common/EntityIcon';
import {
  calcReadingPercent,
  isSeededSampleBook,
  validateHttpUrl,
} from '../utils/libraryResourceEngine';

export const BookLibraryScreen: React.FC = () => {
  const {
    state,
    updateBookChapter,
    saveBookNote,
    updateBookResource,
    removeSampleLibraryItems,
    openJournalWithLink,
    addLearnedItem,
    showToast,
    openQuickAdd
  } = useApp();

  const [selectedBookId, setSelectedBookId] = useState<string | null>(null);
  const selectedBook = useMemo(
    () => state.bookResources.find(b => b.id === selectedBookId) || null,
    [state.bookResources, selectedBookId]
  );
  const [activeTab, setActiveTab] = useState<'chapters' | 'guide' | 'notes'>('chapters');
  const [userNote, setUserNote] = useState<string>('');
  const [confirmRemoveSamples, setConfirmRemoveSamples] = useState(false);

  const [isReadingSessionOpen, setIsReadingSessionOpen] = useState(false);
  const [bookForSession, setBookForSession] = useState<BookResourceItem | null>(null);
  const [isCustomBookOpen, setIsCustomBookOpen] = useState(false);
  const [showAddChapter, setShowAddChapter] = useState(false);
  const [newChapterTitle, setNewChapterTitle] = useState('');
  const [newChapterSummary, setNewChapterSummary] = useState('');
  const [newChapterExercise, setNewChapterExercise] = useState('');

  const hasSampleBooks = state.bookResources.some(isSeededSampleBook);

  const handleOpenBook = (book: BookResourceItem) => {
    setSelectedBookId(book.id);
    setUserNote(book.userNotes || '');
    setActiveTab('chapters');
  };

  const handleStartSession = (book?: BookResourceItem) => {
    soundManager.playChime('click');
    setBookForSession(book || null);
    setIsReadingSessionOpen(true);
  };

  const handleSaveNote = () => {
    if (!selectedBook) return;
    saveBookNote(selectedBook.id, userNote);
    showToast('Book notes saved.');
    soundManager.playChime('click');
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 px-1">
        <div>
          <h2 className="text-xl font-semibold text-[var(--text)] flex items-center gap-2 tracking-tight">
            <BookOpen className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Books & Field Guides</span>
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-0.5">
            Interpersonal clarity, healthy boundaries, and structured reading notes
          </p>
        </div>

        <div className="flex items-center gap-2 flex-wrap w-full sm:w-auto">
          {hasSampleBooks && (
            confirmRemoveSamples ? (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    removeSampleLibraryItems('books');
                    setConfirmRemoveSamples(false);
                    if (selectedBook && isSeededSampleBook(selectedBook)) {
                      setSelectedBookId(null);
                    }
                  }}
                  className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)]"
                >
                  Confirm Remove Samples
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmRemoveSamples(false)}
                  className="min-h-[44px] px-2.5 py-2 rounded-xl text-xs text-[var(--text-2)]"
                >
                  Cancel
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmRemoveSamples(true)}
                className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--danger)] flex items-center gap-1.5 transition-colors"
              >
                <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Remove Sample Guides</span>
              </button>
            )
          )}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsCustomBookOpen(true);
            }}
            className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
          >
            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Add Book</span>
          </button>
          <button
            type="button"
            onClick={() => handleStartSession()}
            className="min-h-[44px] flex-1 sm:flex-initial py-2 px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 transition-opacity"
          >
            <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Log Reading</span>
          </button>
        </div>
      </div>

      {/* Book Grid */}
      <div className="grid grid-cols-1 gap-3">
        {state.bookResources.length === 0 ? (
          <div className="p-6 rounded-xl bg-[var(--surface)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-2.5">
            <BookOpen className="w-6 h-6 text-[var(--text-2)]" />
            <p className="text-xs text-[var(--text-2)]">
              No books in your shelf yet. Add a custom book to start tracking pages and field notes.
            </p>
            <button
              type="button"
              onClick={() => setIsCustomBookOpen(true)}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
            >
              Add First Book
            </button>
          </div>
        ) : state.bookResources.map(book => {
          const progressPercent = calcReadingPercent(
            book.pagesRead || 0,
            book.totalPages || 0,
            book.chapters
          );

          return (
            <div
              key={book.id}
              className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
            >
              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                <div className="flex items-start gap-3 min-w-0">
                  <div className="w-12 h-14 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                    {book.coverEmoji ? (
                      <EntityIcon
                        icon={book.coverEmoji}
                        alt={book.title}
                        className="w-8 h-8 rounded-md object-cover"
                        emojiClassName="text-2xl leading-none"
                      />
                    ) : (
                      <BookOpen className="w-5 h-5 stroke-[1.75] text-[var(--text-2)]" />
                    )}
                  </div>
                  <div className="min-w-0">
                    <h3 className="text-sm font-semibold text-[var(--text)] truncate">
                      {book.title}
                    </h3>
                    <p className="text-xs font-medium text-[var(--text-2)] mt-0.5 flex items-center gap-1.5 flex-wrap">
                      <span>{book.author}</span>
                      <span>·</span>
                      <span className="text-[var(--ember-text)]">{book.category}</span>
                      {book.status === 'completed' && (
                        <>
                          <span>·</span>
                          <span className="text-[var(--ok)] font-semibold">Completed</span>
                        </>
                      )}
                      {book.linkedDomainId && (
                        <>
                          <span>·</span>
                          <span className="inline-flex items-center gap-1 text-[var(--text-2)]">
                            <Target className="w-3 h-3 stroke-[1.75] text-[var(--ok)]" />
                            <span>{(state.connectedDomains || []).find(d => d.id === book.linkedDomainId)?.name || 'Domain'}</span>
                          </span>
                        </>
                      )}
                      {isSeededSampleBook(book) && (
                        <>
                          <span>·</span>
                          <span>Sample Guide</span>
                        </>
                      )}
                    </p>
                    <p className="text-xs text-[var(--text-2)] mt-1 line-clamp-2 leading-relaxed">
                      {book.description}
                    </p>
                  </div>
                </div>

                <div className="flex flex-wrap sm:flex-col items-center sm:items-end gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => handleStartSession(book)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity whitespace-nowrap flex items-center gap-1.5"
                  >
                    <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Log Read</span>
                  </button>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        const prefill = createSchedulePrefillFromBook(book);
                        openQuickAdd('timeblock', {
                          title: prefill.title,
                          duration: prefill.duration,
                          date: prefill.date,
                          startTime: prefill.startTime
                        });
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)] hover:border-[var(--line-strong)] text-xs font-medium transition-colors whitespace-nowrap flex items-center gap-1.5"
                      title="Schedule Reading Block"
                    >
                      <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Schedule</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleOpenBook(book)}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] text-xs font-medium transition-colors whitespace-nowrap"
                    >
                      Study
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        addLearnedItem({
                          title: `${book.title} — Core Synthesis`,
                          takeaway: book.coreFramework || book.description,
                          pillarId: 'learn',
                          category: book.category || 'Reading',
                          sourceType: 'book',
                          sourceTitle: book.title,
                          recallPrompt: `What is the central framework in ${book.title}?`,
                          recallAnswer: book.coreFramework || book.keyConcepts?.[0] || book.description,
                        });
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] hover:border-[var(--line-strong)] text-xs font-medium transition-colors whitespace-nowrap flex items-center gap-1"
                    >
                      <Gem className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Extract Lesson</span>
                    </button>
                  </div>
                </div>
              </div>

              {/* Progress Bar & Pages Info */}
              <div className="flex items-center gap-3 pt-2 border-t border-[var(--line)]">
                <div className="flex-1 h-2 rounded-full bg-[var(--surface-sunken)] overflow-hidden">
                  <div
                    className="h-full rounded-full bg-[var(--ember)] transition-all duration-300"
                    style={{ width: `${progressPercent}%` }}
                  />
                </div>
                <div className="text-[11px] font-medium tabular-nums text-[var(--ember-text)] whitespace-nowrap">
                  {book.pagesRead || 0} / {book.totalPages || 0} pp ({progressPercent}%)
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Book Study Modal */}
      {selectedBook && (
        <div className="fixed inset-0 z-50 bg-[var(--modal-backdrop)] flex items-center justify-center p-4">
          <div className="w-full max-w-xl max-h-[88vh] rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-4 overflow-hidden">
            {/* Modal Header */}
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <div className="w-10 h-10 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                  {selectedBook.coverEmoji ? (
                    <EntityIcon
                      icon={selectedBook.coverEmoji}
                      alt={selectedBook.title}
                      className="w-7 h-7 rounded-md object-cover"
                      emojiClassName="text-2xl leading-none"
                    />
                  ) : (
                    <BookOpen className="w-5 h-5 stroke-[1.75] text-[var(--text-2)]" />
                  )}
                </div>
                <div className="min-w-0">
                  <h3 className="text-base font-semibold text-[var(--text)] truncate">
                    {selectedBook.title}
                  </h3>
                  <p className="text-xs text-[var(--text-2)] tabular-nums">
                    {selectedBook.author} • {selectedBook.category} • {selectedBook.pagesRead || 0}/{selectedBook.totalPages} pp
                  </p>
                </div>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={() => handleStartSession(selectedBook)}
                  className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
                >
                  <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Log Reading</span>
                </button>
                <button
                  type="button"
                  onClick={() => setSelectedBookId(null)}
                  aria-label="Close book study modal"
                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                >
                  <X className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>
            </div>

            {/* Domain Linker + Private Note + External Link */}
            <div className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs">
              <div className="flex items-center gap-2 flex-wrap">
                <span className="text-[11px] font-medium text-[var(--text-2)] flex items-center gap-1.5">
                  <Target className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />
                  <span>Domain:</span>
                </span>
                <select
                  value={selectedBook.linkedDomainId || ''}
                  onChange={e => {
                    const newDomId = e.target.value || undefined;
                    updateBookResource(selectedBook.id, { linkedDomainId: newDomId });
                    showToast(newDomId ? 'Linked book to domain' : 'Unlinked book');
                  }}
                  className="min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] outline-none focus:border-[var(--primary)]"
                >
                  <option value="">None (General Library)</option>
                  {(state.connectedDomains || []).map(dom => (
                    <option key={dom.id} value={dom.id}>
                      {dom.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex items-center gap-1.5 flex-wrap">
                <button
                  type="button"
                  onClick={() => {
                    const targetBook = selectedBook;
                    setSelectedBookId(null);
                    openJournalWithLink(
                      {
                        targetType: 'book',
                        targetId: targetBook.id,
                        labelSnapshot: targetBook.title,
                      },
                      'study_note'
                    );
                  }}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] hover:border-[var(--line-strong)] flex items-center gap-1.5"
                >
                  <PenLine className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Write Private Note</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    addLearnedItem({
                      title: `${selectedBook.title} Takeaway`,
                      takeaway: (userNote || selectedBook.userNotes || selectedBook.description || '').trim() || `Key study insight from ${selectedBook.title}.`,
                      pillarId: 'learn',
                      category: selectedBook.category,
                      sourceType: 'book',
                      sourceTitle: selectedBook.title,
                      recallPrompt: `What is the central principle from "${selectedBook.title}"?`,
                      recallAnswer: (userNote || selectedBook.userNotes || selectedBook.description || '').trim(),
                    });
                  }}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ok)] hover:border-[var(--line-strong)] flex items-center gap-1.5"
                >
                  <Gem className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Extract Lesson</span>
                </button>
                {validateHttpUrl(selectedBook.externalUrl || '', { allowEmpty: false }).ok ? (
                  <a
                    href={selectedBook.externalUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5"
                  >
                    <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Reference</span>
                  </a>
                ) : (
                  <span className="text-[11px] text-[var(--text-2)] px-2">No link saved</span>
                )}
              </div>
            </div>

            {/* Sub-tabs */}
            <div className="grid grid-cols-3 gap-1.5 p-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium">
              <button
                type="button"
                onClick={() => setActiveTab('chapters')}
                className={`min-h-[44px] py-2 px-2 rounded-md transition-colors tabular-nums ${
                  activeTab === 'chapters'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Chapters ({selectedBook.chapters.filter(c => c.read).length}/{selectedBook.chapters.length})
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('guide')}
                className={`min-h-[44px] py-2 px-2 rounded-md transition-colors ${
                  activeTab === 'guide'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Field Guide
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('notes')}
                className={`min-h-[44px] py-2 px-2 rounded-md transition-colors ${
                  activeTab === 'notes'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Personal Notes
              </button>
            </div>

            {/* Content view */}
            <div className="flex-1 overflow-y-auto pr-1">
              {activeTab === 'chapters' && (
                <div className="flex flex-col gap-3">
                  <div className="flex items-center justify-between pb-1 border-b border-[var(--line)]">
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                      Book Chapters ({selectedBook.chapters.filter(c => c.read).length}/{selectedBook.chapters.length})
                    </span>
                    <button
                      type="button"
                      onClick={() => setShowAddChapter(prev => !prev)}
                      className="min-h-[36px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
                    >
                      <Plus className="w-3.5 h-3.5 text-[var(--ember-text)]" />
                      <span>{showAddChapter ? 'Close Form' : '+ Add Chapter'}</span>
                    </button>
                  </div>

                  {showAddChapter && (
                    <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] flex flex-col gap-2.5">
                      <p className="text-xs font-semibold text-[var(--text)]">Add Chapter to &ldquo;{selectedBook.title}&rdquo;</p>
                      <input
                        type="text"
                        value={newChapterTitle}
                        onChange={e => setNewChapterTitle(e.target.value)}
                        placeholder="Chapter title, e.g. Part 1: Setting Boundaries"
                        className="w-full min-h-[44px] p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                      />
                      <input
                        type="text"
                        value={newChapterSummary}
                        onChange={e => setNewChapterSummary(e.target.value)}
                        placeholder="Summary or core concept (optional)"
                        className="w-full min-h-[40px] p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                      />
                      <input
                        type="text"
                        value={newChapterExercise}
                        onChange={e => setNewChapterExercise(e.target.value)}
                        placeholder="Practical exercise or reflection prompt (optional)"
                        className="w-full min-h-[40px] p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                      />
                      <div className="flex items-center justify-end gap-2 pt-1">
                        <button
                          type="button"
                          onClick={() => {
                            setShowAddChapter(false);
                            setNewChapterTitle('');
                            setNewChapterSummary('');
                            setNewChapterExercise('');
                          }}
                          className="min-h-[36px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)]"
                        >
                          Cancel
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            if (!newChapterTitle.trim()) {
                              showToast('Please enter a chapter title.');
                              return;
                            }
                            const newCh = {
                              id: `ch_${Date.now()}_${selectedBook.chapters.length + 1}`,
                              title: newChapterTitle.trim(),
                              summary: newChapterSummary.trim() || 'Chapter summary',
                              keyTakeaways: [],
                              practicalExercise: newChapterExercise.trim(),
                              read: false
                            };
                            updateBookResource(selectedBook.id, {
                              chapters: [...selectedBook.chapters, newCh]
                            });
                            showToast(`Added chapter "${newChapterTitle.trim()}"`);
                            setShowAddChapter(false);
                            setNewChapterTitle('');
                            setNewChapterSummary('');
                            setNewChapterExercise('');
                          }}
                          className="min-h-[36px] px-4 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
                        >
                          Save Chapter
                        </button>
                      </div>
                    </div>
                  )}

                  {selectedBook.chapters.length === 0 && !showAddChapter && (
                    <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-xs text-[var(--text-2)]">
                      No chapters added yet for this book. Tap <strong className="text-[var(--text)]">+ Add Chapter</strong> above to break this book into trackable lessons.
                    </div>
                  )}

                  {selectedBook.chapters.map(chapter => (
                    <div
                      key={chapter.id}
                      className={`p-3.5 rounded-lg border flex flex-col gap-2 transition-colors ${
                        chapter.read
                          ? 'bg-[var(--surface-raised)] border-[var(--ok)]'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <h4 className="text-xs font-semibold text-[var(--text)]">
                            {chapter.title}
                          </h4>
                          <p className="text-[11px] text-[var(--text-2)] mt-1 leading-relaxed">
                            {chapter.summary}
                          </p>
                        </div>
                        <div className="flex items-center gap-1.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => {
                              updateBookResource(selectedBook.id, {
                                chapters: selectedBook.chapters.filter(c => c.id !== chapter.id)
                              });
                              showToast(`Removed chapter "${chapter.title}"`);
                            }}
                            aria-label={`Remove chapter ${chapter.title}`}
                            className="min-w-[40px] min-h-[44px] rounded-lg text-[var(--text-3)] hover:text-[var(--danger)] hover:bg-[var(--danger)]/10 flex items-center justify-center transition-colors"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => updateBookChapter(selectedBook.id, chapter.id, !chapter.read)}
                            aria-label={chapter.read ? `Mark ${chapter.title} unread` : `Mark ${chapter.title} read`}
                            className={`min-w-[44px] min-h-[44px] rounded-lg border flex items-center justify-center transition-colors shrink-0 ${
                              chapter.read
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            {chapter.read && <Check className="w-4 h-4 stroke-[2.25]" />}
                          </button>
                        </div>
                      </div>

                      {chapter.practicalExercise && (
                        <div className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--ember-text)] flex items-start gap-2">
                          <Target className="w-3.5 h-3.5 stroke-[1.75] shrink-0 mt-0.5" />
                          <span>
                            <strong className="font-semibold">Practical Exercise:</strong> {chapter.practicalExercise}
                          </span>
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}

              {activeTab === 'guide' && (
                <div className="p-4 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs leading-relaxed whitespace-pre-line text-[var(--text)]">
                  {selectedBook.fullGuideContent}
                </div>
              )}

              {activeTab === 'notes' && (
                <div className="flex flex-col gap-3">
                  <textarea
                    rows={8}
                    value={userNote}
                    onChange={e => setUserNote(e.target.value)}
                    placeholder="Record key reflections, verbatim quotes, or practical action commitments from this book..."
                    className="w-full p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                  />
                  <button
                    type="button"
                    onClick={handleSaveNote}
                    className="min-h-[44px] py-2.5 px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold self-end flex items-center gap-1.5 hover:opacity-90"
                  >
                    <Save className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Save Book Notes</span>
                  </button>
                </div>
              )}
            </div>

            <button
              type="button"
              onClick={() => setSelectedBookId(null)}
              className="w-full min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
            >
              Close
            </button>
          </div>
        </div>
      )}

      {/* Global Modals */}
      <ReadingSessionModal
        isOpen={isReadingSessionOpen}
        onClose={() => setIsReadingSessionOpen(false)}
        preselectedBook={bookForSession}
      />

      <CustomBookModal
        isOpen={isCustomBookOpen}
        onClose={() => setIsCustomBookOpen(false)}
      />
    </div>
  );
};
