import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { LearnedItem } from '../../types';
import { DateUtils } from '../../utils/dateUtils';
import {
  calculateSM2,
  isLearnedItemDue,
  getDueLearnedItems,
  getMasteryMetadata
} from '../../utils/spacedRepetitionEngine';
import { soundManager } from '../../utils/soundHaptics';
import { computeMemoryRetentionScience } from '../../utils/growthScienceEngine';
import { EditLearnedItemModal } from './EditLearnedItemModal';
import {
  Brain,
  BookOpen,
  Search,
  Plus,
  RotateCcw,
  Check,
  Bookmark,
  Flame,
  Trash2,
  Edit2,
  HelpCircle,
  Lightbulb,
  XCircle,
  Zap,
  Award,
  PenLine
} from 'lucide-react';

export const ThingsILearnedView: React.FC = () => {
  const {
    learnedItems,
    reviewLearnedItem,
    deleteLearnedItem,
    openJournalWithLink,
    setActiveTab,
  } = useApp();

  const [activeMode, setActiveMode] = useState<'deck' | 'journal'>('deck');
  const [selectedPillar, setSelectedPillar] = useState<string>('all');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [isEditModalOpen, setIsEditModalOpen] = useState<boolean>(false);
  const [itemToEdit, setItemToEdit] = useState<LearnedItem | null>(null);
  const [confirmDeleteItemId, setConfirmDeleteItemId] = useState<string | null>(null);

  // Deck review states
  const [deckIndex, setDeckIndex] = useState<number>(0);
  const [isCardFlipped, setIsCardFlipped] = useState<boolean>(false);

  const today = DateUtils.todayStr();

  // Due items for active recall practice
  const dueItems = useMemo(() => {
    return getDueLearnedItems(learnedItems, today);
  }, [learnedItems, today]);

  // Review items to show in deck mode (due first, or all with recall questions)
  const deckItems = useMemo(() => {
    const withCards = learnedItems.filter(i => (i.recallPrompt && i.recallPrompt.trim().length > 0) || (i.takeaway && i.takeaway.trim().length > 0));
    const due = withCards.filter(i => isLearnedItemDue(i, today));
    const upcoming = withCards.filter(i => !isLearnedItemDue(i, today));
    return [...due, ...upcoming];
  }, [learnedItems, today]);

  // Filtered items for journal mode
  const filteredJournalItems = useMemo(() => {
    return learnedItems.filter(item => {
      const matchesPillar = selectedPillar === 'all' || item.pillarId === selectedPillar;
      const q = searchQuery.toLowerCase().trim();
      const matchesQuery =
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.takeaway.toLowerCase().includes(q) ||
        (item.sourceTitle && item.sourceTitle.toLowerCase().includes(q)) ||
        (item.tags && item.tags.some(t => t.toLowerCase().includes(q)));
      return matchesPillar && matchesQuery;
    });
  }, [learnedItems, selectedPillar, searchQuery]);

  const safeDeckIndex = deckItems.length > 0 ? Math.min(deckIndex, deckItems.length - 1) : 0;
  const currentDeckItem = deckItems[safeDeckIndex];
  const isCurrentDue = currentDeckItem ? isLearnedItemDue(currentDeckItem, today) : false;

  const handleGradeRecall = (grade: number) => {
    if (!currentDeckItem) return;
    reviewLearnedItem(currentDeckItem.id, grade);
    setIsCardFlipped(false);
    if (safeDeckIndex < deckItems.length - 1) {
      setDeckIndex(safeDeckIndex + 1);
    } else {
      setDeckIndex(0);
    }
  };

  const pillars = [
    { id: 'all', name: 'All Lessons', colorVar: 'var(--text-2)' },
    { id: 'learn', name: 'Learn', colorVar: 'var(--cat-learn)' },
    { id: 'mind', name: 'Mind', colorVar: 'var(--cat-mind)' },
    { id: 'body', name: 'Body', colorVar: 'var(--cat-body)' },
    { id: 'build', name: 'Build', colorVar: 'var(--cat-work)' },
    { id: 'care', name: 'Care', colorVar: 'var(--cat-rest)' }
  ];

  const retentionScience = useMemo(
    () => computeMemoryRetentionScience(learnedItems, today),
    [learnedItems, today]
  );

  return (
    <div className="flex flex-col gap-4 pb-12 text-[var(--text)]">
      {/* 1. Header Banner & Mode Selector */}
      <section className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
        <div className="flex items-center justify-between gap-3 flex-wrap">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] flex items-center justify-center shrink-0">
              <Brain className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-lg font-medium tracking-tight text-[var(--text)]">
                Things I Learned · SM-2 Vault
              </h2>
              <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
                Ebbinghaus Retrievability: <strong className="text-[var(--ok)]">{retentionScience.retentionIndexPct}%</strong> · Mean EF {retentionScience.meanEaseFactor} · Bjork Stages: {retentionScience.earlyCount} Early · {retentionScience.retainedCount} Retained · {retentionScience.durableCount} Durable
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 flex-wrap">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('learn');
              }}
              className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text)] text-xs font-medium flex items-center gap-1.5"
            >
              <Brain className="w-4 h-4 text-[var(--cat-learn)]" />
              <span>Feynman Loop</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                if (currentDeckItem) {
                  openJournalWithLink(
                    {
                      targetType: 'lesson',
                      targetId: currentDeckItem.id,
                      labelSnapshot: currentDeckItem.title,
                    },
                    'study_note'
                  );
                } else {
                  setActiveTab('reflect');
                }
              }}
              className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--ember-text)] text-xs font-medium flex items-center gap-1.5"
            >
              <PenLine className="w-4 h-4" />
              <span>Reflect in Journal</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setItemToEdit(null);
                setIsEditModalOpen(true);
              }}
              className="min-h-[44px] py-2 px-3.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-medium flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" />
              <span>Record Lesson</span>
            </button>
          </div>
        </div>

        {/* Dual Mode Switcher Tabs */}
        <div className="grid grid-cols-2 gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('deck');
            }}
            aria-pressed={activeMode === 'deck'}
            className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium flex items-center justify-center gap-2 tabular-nums transition-colors ${
              activeMode === 'deck'
                ? 'bg-[var(--surface)] text-[var(--text)] border border-[var(--line)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            <HelpCircle className="w-4 h-4 shrink-0 text-[var(--ember)]" />
            <span className="truncate">Active Recall Deck ({dueItems.length} Due)</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('journal');
            }}
            aria-pressed={activeMode === 'journal'}
            className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium flex items-center justify-center gap-2 tabular-nums transition-colors ${
              activeMode === 'journal'
                ? 'bg-[var(--surface)] text-[var(--text)] border border-[var(--line)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            <BookOpen className="w-4 h-4 shrink-0" />
            <span className="truncate">Lesson Journal ({learnedItems.length})</span>
          </button>
        </div>
      </section>

      {/* 2. MODE A: Active Recall Deck (Flashcard Review) */}
      {activeMode === 'deck' && (
        <section aria-label="Active recall flashcard practice" className="flex flex-col gap-3">
          {deckItems.length === 0 ? (
            <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center gap-3">
              <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
                <BookOpen className="w-5 h-5" />
              </div>
              <h3 className="text-base font-medium text-[var(--text)]">Your Memory Deck is Empty</h3>
              <p className="text-xs text-[var(--text-2)] max-w-sm">
                Capture lessons from books, craft, movement, or daily reflections to start spaced repetition practice.
              </p>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setItemToEdit(null);
                  setIsEditModalOpen(true);
                }}
                className="mt-2 min-h-[44px] py-2.5 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
              >
                Capture First Lesson
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-3">
              {/* Deck Progress Bar */}
              <div className="flex items-center justify-between text-xs px-1 tabular-nums">
                <span className="font-medium text-[var(--text-2)]">
                  Card {safeDeckIndex + 1} of {deckItems.length}
                </span>
                <div className="flex items-center gap-2 text-xs">
                  {isCurrentDue ? (
                    <span className="font-mono font-medium text-[var(--ember-text)] flex items-center gap-1">
                      <Flame className="w-3.5 h-3.5" />
                      <span>Review Due Today</span>
                    </span>
                  ) : (
                    <span className="text-[var(--text-2)]">
                      Next due: {currentDeckItem.nextReviewDate}
                    </span>
                  )}
                </div>
              </div>

              {/* The Interactive Flippable Flashcard */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsCardFlipped(prev => !prev);
                }}
                aria-label={isCardFlipped ? 'Flip card back to recall prompt' : 'Flip card to reveal answer'}
                className={`w-full text-left relative min-h-[260px] p-6 rounded-xl border transition-colors cursor-pointer flex flex-col justify-between bg-[var(--surface)] ${
                  isCardFlipped
                    ? 'border-[var(--ok)]'
                    : 'border-[var(--line)] hover:border-[var(--line-strong)]'
                }`}
              >
                {/* Top Card Kicker */}
                <div className="flex items-center justify-between text-xs text-[var(--text-2)]">
                  <div className="flex items-center gap-2">
                    <span className="font-medium uppercase tracking-wider text-[11px]">
                      {isCardFlipped ? 'Answer & Core Principle' : 'Recall Prompt'}
                    </span>
                    <span>·</span>
                    <span className="capitalize">{currentDeckItem.pillarId}</span>
                  </div>
                  <div className="text-xs font-mono text-[var(--text-2)] flex items-center gap-1.5">
                    <span className="capitalize">{currentDeckItem.masteryLevel}</span>
                  </div>
                </div>

                {/* Card Center Content */}
                <div className="py-6 flex flex-col items-center justify-center text-center">
                  {!isCardFlipped ? (
                    <div className="flex flex-col items-center gap-3">
                      <HelpCircle className="w-7 h-7 text-[var(--text-2)]" />
                      <h3 className="text-lg sm:text-xl font-medium leading-snug text-[var(--text)]">
                        {currentDeckItem.recallPrompt || currentDeckItem.title}
                      </h3>
                      {currentDeckItem.sourceTitle && (
                        <p className="text-xs text-[var(--text-2)]">
                          Source: {currentDeckItem.sourceTitle}
                        </p>
                      )}
                    </div>
                  ) : (
                    <div className="flex flex-col items-center gap-3">
                      <Lightbulb className="w-7 h-7 text-[var(--ok)]" />
                      <h4 className="text-sm sm:text-base font-medium leading-relaxed text-[var(--text)]">
                        {currentDeckItem.recallAnswer || currentDeckItem.takeaway}
                      </h4>
                      {currentDeckItem.takeaway && currentDeckItem.recallAnswer && (
                        <p className="text-xs text-[var(--text-2)] mt-1 border-t border-[var(--line)] pt-2">
                          {currentDeckItem.takeaway}
                        </p>
                      )}
                    </div>
                  )}
                </div>

                {/* Bottom Card Footer */}
                <div className="w-full text-center text-xs font-medium text-[var(--text-2)] uppercase tracking-wider flex items-center justify-center gap-1.5">
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>{isCardFlipped ? 'Tap to flip back' : 'Tap to reveal takeaway & self-score'}</span>
                </div>
              </button>

              {/* SM-2 Recall Self-Scoring Buttons (Shown when flipped) */}
              {isCardFlipped && (
                <div className="flex flex-col gap-2 p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
                  <div className="text-xs font-medium text-[var(--text-2)] text-center">
                    How well did you recall this concept?
                  </div>
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                    <button
                      type="button"
                      onClick={() => handleGradeRecall(1)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--danger)] text-[var(--danger)] border border-[var(--line)] text-xs font-medium flex flex-col items-center justify-center gap-0.5 tabular-nums"
                    >
                      <XCircle className="w-4 h-4" />
                      <span>Forgot</span>
                      <span className="text-[10px] text-[var(--text-2)]">1d reset</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(3)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--warn)] text-[var(--warn)] border border-[var(--line)] text-xs font-medium flex flex-col items-center justify-center gap-0.5 tabular-nums"
                    >
                      <Zap className="w-4 h-4" />
                      <span>Hard</span>
                      <span className="text-[10px] text-[var(--text-2)]">Shorter</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(4)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--cat-mind)] text-[var(--cat-mind)] border border-[var(--line)] text-xs font-medium flex flex-col items-center justify-center gap-0.5 tabular-nums"
                    >
                      <Check className="w-4 h-4" />
                      <span>Good</span>
                      <span className="text-[10px] text-[var(--text-2)]">Standard</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(5)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--ok)] text-[var(--ok)] border border-[var(--line)] text-xs font-medium flex flex-col items-center justify-center gap-0.5 tabular-nums"
                    >
                      <Award className="w-4 h-4" />
                      <span>Clear</span>
                      <span className="text-[10px] text-[var(--text-2)]">Longer</span>
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </section>
      )}

      {/* 3. MODE B: Categorized Lesson Journal */}
      {activeMode === 'journal' && (
        <section aria-label="Categorized lesson journal" className="flex flex-col gap-3">
          {/* Search & Pillar Filter Row */}
          <div className="flex flex-col gap-2">
            <div className="relative">
              <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-[var(--text-2)]" />
              <input
                type="text"
                placeholder="Search learned concepts, tags, or sources..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="w-full min-h-[44px] pl-10 pr-4 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] focus:border-[var(--line-strong)] text-xs text-[var(--text)] focus:outline-none"
              />
            </div>

            {/* Horizontal Pillar Tabs */}
            <div className="flex items-center gap-1.5 overflow-x-auto pb-1 no-scrollbar">
              {pillars.map(p => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedPillar(p.id);
                  }}
                  aria-pressed={selectedPillar === p.id}
                  className={`min-h-[44px] py-2 px-3 rounded-xl text-xs font-medium shrink-0 transition-colors flex items-center gap-1.5 border ${
                    selectedPillar === p.id
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                    {p.name}
                </button>
              ))}
            </div>
          </div>

          {/* Lesson Journal Cards */}
          <div className="flex flex-col gap-2.5">
            {filteredJournalItems.length === 0 ? (
              <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center text-xs text-[var(--text-2)]">
                No matching insights found. Tap &quot;Record Lesson&quot; above to add a lesson.
              </div>
            ) : (
              filteredJournalItems.map(item => {
                const meta = getMasteryMetadata(item.masteryLevel);
                const isDue = isLearnedItemDue(item, today);

                return (
                  <div
                    key={item.id}
                    className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors flex flex-col gap-2"
                  >
                    {/* Header Row */}
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 text-xs text-[var(--text-2)] mb-1 flex-wrap">
                          <span className="font-medium text-[var(--ok)] uppercase tracking-wider">
                            {item.pillarId}
                          </span>
                          <span>·</span>
                          <span>{item.category || 'General'}</span>
                          {item.sourceTitle && (
                            <>
                              <span>·</span>
                              <span className="truncate max-w-[140px]">{item.sourceTitle}</span>
                            </>
                          )}
                        </div>
                        <h4 className="text-sm font-medium leading-snug break-words text-[var(--text)]">
                          {item.title}
                        </h4>
                      </div>

                      <div className="flex items-center gap-1.5 shrink-0">
                        {item.isFavorite && (
                          <Bookmark className="w-3.5 h-3.5 fill-[var(--ember)] text-[var(--ember)]" />
                        )}
                        <button
                          type="button"
                          onClick={() => {
                            soundManager.playChime('click');
                            setItemToEdit(item);
                            setIsEditModalOpen(true);
                          }}
                          aria-label={`Edit ${item.title}`}
                          className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] flex items-center justify-center"
                        >
                          <Edit2 className="w-4 h-4" />
                        </button>
                        {confirmDeleteItemId === item.id ? (
                          <div className="flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => {
                                soundManager.playChime('click');
                                deleteLearnedItem(item.id);
                                setConfirmDeleteItemId(null);
                              }}
                              aria-label={`Confirm delete ${item.title}`}
                              className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] hover:opacity-90 text-[var(--on-danger)] text-xs font-medium flex items-center justify-center"
                            >
                              Confirm delete
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmDeleteItemId(null)}
                              className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center justify-center"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            onClick={() => {
                              soundManager.playChime('click');
                              setConfirmDeleteItemId(item.id);
                            }}
                            aria-label={`Delete ${item.title}`}
                            className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-2)] hover:text-[var(--danger)] hover:bg-[var(--surface-sunken)] flex items-center justify-center"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        )}
                      </div>
                    </div>

                    {/* Takeaway */}
                    <p className="text-xs text-[var(--text-2)] leading-relaxed">
                      {item.takeaway}
                    </p>

                    {/* Active Recall Question Prompt Preview */}
                    {item.recallPrompt && (
                      <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] flex items-start gap-2">
                        <HelpCircle className="w-3.5 h-3.5 text-[var(--ember)] shrink-0 mt-0.5" />
                        <div className="min-w-0 flex-1">
                          <span className="font-medium text-[var(--text)]">Recall Card: </span>
                          <span>{item.recallPrompt}</span>
                        </div>
                      </div>
                    )}

                    {/* Footer Typographic Metadata + Journal Synergy */}
                    <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between text-xs text-[var(--text-2)] flex-wrap gap-2 tabular-nums">
                      <div className="flex items-center gap-1.5">
                        <span className="font-medium">{meta.label}</span>
                        <span>·</span>
                        <span>{item.repetitions} reviews</span>
                        <span>·</span>
                        <span>{item.intervalDays}d spacing</span>
                      </div>

                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            openJournalWithLink(
                              {
                                targetType: 'lesson',
                                targetId: item.id,
                                labelSnapshot: item.title,
                              },
                              'study_note'
                            )
                          }
                          className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1"
                        >
                          <PenLine className="w-3.5 h-3.5" />
                          <span>Journal</span>
                        </button>
                        {isDue ? (
                          <span className="font-medium text-[var(--ember-text)] flex items-center gap-1">
                            <Flame className="w-3 h-3" />
                            <span>Due Today</span>
                          </span>
                        ) : (
                          <span>Due {item.nextReviewDate}</span>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </section>
      )}

      {/* Edit / Add Learned Item Modal */}
      <EditLearnedItemModal
        isOpen={isEditModalOpen}
        onClose={() => {
          setIsEditModalOpen(false);
          setItemToEdit(null);
        }}
        itemToEdit={itemToEdit}
      />
    </div>
  );
};
