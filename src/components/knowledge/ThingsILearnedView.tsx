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
import { EditLearnedItemModal } from './EditLearnedItemModal';
import {
  Brain,
  Sparkles,
  BookOpen,
  Search,
  Plus,
  RotateCcw,
  Check,
  ChevronRight,
  Bookmark,
  Calendar,
  Layers,
  Award,
  Zap,
  Filter,
  Flame,
  Trash2,
  Edit2
} from 'lucide-react';

export const ThingsILearnedView: React.FC = () => {
  const {
    learnedItems,
    reviewLearnedItem,
    deleteLearnedItem,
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
    { id: 'all', name: 'All Wisdom', icon: '🌌' },
    { id: 'learn', name: 'Learn', icon: '🌱' },
    { id: 'mind', name: 'Mind', icon: '🪞' },
    { id: 'body', name: 'Body', icon: '🏋️' },
    { id: 'build', name: 'Build', icon: '🛠️' },
    { id: 'care', name: 'Care', icon: '🌿' }
  ];

  return (
    <div className="flex flex-col gap-4 pb-12 animate-fade-in text-[var(--text-primary)]">
      {/* 1. Header Banner & Mode Selector */}
      <section className="glass-card p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col gap-4">
        <div className="flex items-center justify-between gap-3 flex-wrap">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/25 flex items-center justify-center text-xl shadow-xs shrink-0">
              🧠
            </div>
            <div>
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-lg sm:text-xl font-black tracking-tight">
                  Things I Learned
                </h2>
                <span className="text-[10px] font-mono font-bold px-2 py-0.5 rounded-full bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25">
                  SM-2 Vault
                </span>
              </div>
              <p className="text-xs text-[var(--text-muted)] mt-0.5">
                Crystallize insights, retain lessons, and schedule active spaced reviews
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
              className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] hover:border-[var(--accent-sage)] border border-[var(--border-subtle)] text-[var(--text-primary)] text-xs font-bold transition-all active:scale-95 flex items-center gap-1.5"
            >
              <Brain className="w-4 h-4 text-[var(--accent-sage)]" />
              <span>Feynman Loop</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setItemToEdit(null);
                setIsEditModalOpen(true);
              }}
              className="min-h-[44px] py-2 px-3.5 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] hover:opacity-90 text-white text-xs font-black shadow-xs transition-all active:scale-95 flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" />
              <span>Record Lesson</span>
            </button>
          </div>
        </div>

        {/* Dual Mode Switcher Tabs */}
        <div className="grid grid-cols-2 gap-2 p-1 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('deck');
            }}
            className={`min-h-[44px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2 ${
              activeMode === 'deck'
                ? 'bg-[var(--surface-card)] text-[var(--accent-amber)] shadow-xs border border-[var(--border-subtle)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Sparkles className="w-4 h-4 shrink-0" />
            <span className="truncate">Active Recall Deck ({dueItems.length} Due)</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveMode('journal');
            }}
            className={`min-h-[44px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2 ${
              activeMode === 'journal'
                ? 'bg-[var(--surface-card)] text-[var(--accent-sage)] shadow-xs border border-[var(--border-subtle)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <BookOpen className="w-4 h-4 shrink-0" />
            <span className="truncate">Wisdom Journal ({learnedItems.length})</span>
          </button>
        </div>
      </section>

      {/* 2. MODE A: Active Recall Deck (Flashcard Review) */}
      {activeMode === 'deck' && (
        <section aria-label="Active recall flashcard practice" className="flex flex-col gap-3">
          {deckItems.length === 0 ? (
            <div className="p-8 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-center flex flex-col items-center gap-3">
              <span className="text-4xl">🌱</span>
              <h3 className="text-base font-black">Your Memory Deck is Empty</h3>
              <p className="text-xs text-[var(--text-muted)] max-w-sm">
                Capture lessons from books, coding, workouts, or daily reflections to start practicing spaced repetition.
              </p>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setItemToEdit(null);
                  setIsEditModalOpen(true);
                }}
                className="mt-2 min-h-[44px] py-2.5 px-4 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-black shadow-xs"
              >
                Capture First Insight
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-3">
              {/* Deck Progress Bar */}
              <div className="flex items-center justify-between text-xs px-1">
                <span className="font-bold text-[var(--text-muted)]">
                  Card {safeDeckIndex + 1} of {deckItems.length}
                </span>
                <div className="flex items-center gap-2 text-xs">
                  {isCurrentDue ? (
                    <span className="font-mono font-bold text-[var(--accent-amber)] flex items-center gap-1">
                      <Flame className="w-3.5 h-3.5" />
                      <span>Review Due Today</span>
                    </span>
                  ) : (
                    <span className="text-[var(--text-muted)]">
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
                className={`w-full text-left relative min-h-[260px] p-6 rounded-3xl border transition-all cursor-pointer flex flex-col justify-between shadow-[var(--shadow-card)] ${
                  isCardFlipped
                    ? 'bg-[var(--surface-card)] border-[var(--accent-sage)]'
                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)] hover:border-[var(--accent-amber)]/60'
                }`}
              >
                {/* Top Card Kicker */}
                <div className="flex items-center justify-between text-xs text-[var(--text-muted)]">
                  <div className="flex items-center gap-2">
                    <span className="font-bold uppercase tracking-wider text-[10px]">
                      {isCardFlipped ? 'Answer & Core Principle' : 'Recall Prompt'}
                    </span>
                    <span>·</span>
                    <span className="capitalize">{currentDeckItem.pillarId}</span>
                  </div>
                  <div className="text-[11px] font-mono text-[var(--text-muted)] flex items-center gap-1">
                    <span>{getMasteryMetadata(currentDeckItem.masteryLevel).icon}</span>
                    <span className="capitalize">{currentDeckItem.masteryLevel}</span>
                  </div>
                </div>

                {/* Card Center Content */}
                <div className="py-6 flex flex-col items-center justify-center text-center">
                  {!isCardFlipped ? (
                    <div className="flex flex-col gap-3">
                      <span className="text-3xl select-none">❓</span>
                      <h3 className="text-lg sm:text-xl font-black leading-snug">
                        {currentDeckItem.recallPrompt || currentDeckItem.title}
                      </h3>
                      {currentDeckItem.sourceTitle && (
                        <p className="text-xs text-[var(--text-muted)]">
                          Source: {currentDeckItem.sourceTitle}
                        </p>
                      )}
                    </div>
                  ) : (
                    <div className="flex flex-col gap-3 animate-fade-in">
                      <span className="text-3xl select-none">💡</span>
                      <h4 className="text-sm sm:text-base font-bold leading-relaxed text-[var(--text-primary)]">
                        {currentDeckItem.recallAnswer || currentDeckItem.takeaway}
                      </h4>
                      {currentDeckItem.takeaway && currentDeckItem.recallAnswer && (
                        <p className="text-xs text-[var(--text-muted)] mt-1 border-t border-[var(--border-subtle)] pt-2">
                          {currentDeckItem.takeaway}
                        </p>
                      )}
                    </div>
                  )}
                </div>

                {/* Bottom Card Footer */}
                <div className="w-full text-center text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider">
                  {isCardFlipped ? 'Tap to flip back' : 'Tap to reveal takeaway & self-score'}
                </div>
              </button>

              {/* SM-2 Recall Self-Scoring Buttons (Shown when flipped) */}
              {isCardFlipped && (
                <div className="flex flex-col gap-2 p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] animate-fade-in">
                  <div className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)] text-center">
                    How well did you recall this concept?
                  </div>
                  <div className="grid grid-cols-4 gap-2">
                    <button
                      type="button"
                      onClick={() => handleGradeRecall(1)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-rose-500/10 hover:bg-rose-500/20 text-rose-600 dark:text-rose-400 border border-rose-500/30 text-xs font-bold flex flex-col items-center justify-center gap-0.5 active:scale-95 transition-all"
                    >
                      <span className="text-sm">❌</span>
                      <span>Forgot</span>
                      <span className="text-[9px] opacity-75">1d reset</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(3)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-amber-500/10 hover:bg-amber-500/20 text-amber-600 dark:text-amber-400 border border-amber-500/30 text-xs font-bold flex flex-col items-center justify-center gap-0.5 active:scale-95 transition-all"
                    >
                      <span className="text-sm">⚡</span>
                      <span>Hard</span>
                      <span className="text-[9px] opacity-75">Shorter</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(4)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-blue-500/10 hover:bg-blue-500/20 text-blue-600 dark:text-blue-400 border border-blue-500/30 text-xs font-bold flex flex-col items-center justify-center gap-0.5 active:scale-95 transition-all"
                    >
                      <span className="text-sm">👍</span>
                      <span>Good</span>
                      <span className="text-[9px] opacity-75">Standard</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleGradeRecall(5)}
                      className="min-h-[44px] py-2.5 px-2 rounded-xl bg-emerald-500/10 hover:bg-emerald-500/20 text-emerald-600 dark:text-emerald-400 border border-emerald-500/30 text-xs font-bold flex flex-col items-center justify-center gap-0.5 active:scale-95 transition-all"
                    >
                      <span className="text-sm">💎</span>
                      <span>Perfect</span>
                      <span className="text-[9px] opacity-75">+Easy boost</span>
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </section>
      )}

      {/* 3. MODE B: Categorized Wisdom Journal */}
      {activeMode === 'journal' && (
        <section aria-label="Categorized wisdom journal" className="flex flex-col gap-3">
          {/* Search & Pillar Filter Row */}
          <div className="flex flex-col gap-2">
            <div className="relative">
              <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-[var(--text-muted)]" />
              <input
                type="text"
                placeholder="Search learned concepts, tags, or sources..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="w-full pl-10 pr-4 py-2.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] focus:border-[var(--accent-sage)] text-xs text-[var(--text-primary)] focus:outline-none shadow-xs"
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
                  className={`min-h-[44px] py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all flex items-center gap-1.5 ${
                    selectedPillar === p.id
                      ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                      : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  <span>{p.icon}</span>
                  <span>{p.name}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Wisdom Journal Cards */}
          <div className="flex flex-col gap-2.5">
            {filteredJournalItems.length === 0 ? (
              <div className="p-8 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-center text-xs text-[var(--text-muted)]">
                No matching insights found. Tap "Record Lesson" above to add new wisdom.
              </div>
            ) : (
              filteredJournalItems.map(item => {
                const meta = getMasteryMetadata(item.masteryLevel);
                const isDue = isLearnedItemDue(item, today);

                return (
                  <div
                    key={item.id}
                    className="p-4 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/50 transition-all shadow-xs flex flex-col gap-2"
                  >
                    {/* Header Row */}
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 text-[11px] text-[var(--text-muted)] mb-1 flex-wrap">
                          <span className="font-bold text-[var(--accent-sage)] uppercase tracking-wider">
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
                        <h4 className="text-sm font-black leading-snug break-words">
                          {item.title}
                        </h4>
                      </div>

                      <div className="flex items-center gap-1.5 shrink-0">
                        {item.isFavorite && (
                          <Bookmark className="w-3.5 h-3.5 fill-[var(--accent-amber)] text-[var(--accent-amber)]" />
                        )}
                        <button
                          type="button"
                          onClick={() => {
                            soundManager.playChime('click');
                            setItemToEdit(item);
                            setIsEditModalOpen(true);
                          }}
                          aria-label={`Edit ${item.title}`}
                          className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] flex items-center justify-center"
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
                              className="min-h-[44px] px-3 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold flex items-center justify-center"
                            >
                              Confirm delete
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmDeleteItemId(null)}
                              className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center justify-center"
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
                            className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-rose-500 hover:bg-[var(--surface-card-warm)] flex items-center justify-center"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        )}
                      </div>
                    </div>

                    {/* Takeaway */}
                    <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                      {item.takeaway}
                    </p>

                    {/* Active Recall Question Prompt Preview */}
                    {item.recallPrompt && (
                      <div className="p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-muted)] flex items-start gap-2">
                        <Sparkles className="w-3.5 h-3.5 text-[var(--accent-amber)] shrink-0 mt-0.5" />
                        <div className="min-w-0 flex-1">
                          <span className="font-semibold text-[var(--text-primary)]">Recall Card: </span>
                          <span>{item.recallPrompt}</span>
                        </div>
                      </div>
                    )}

                    {/* Footer Typographic Metadata (Zero-Pill Discipline) */}
                    <div className="pt-2 border-t border-[var(--border-subtle)] flex items-center justify-between text-[11px] text-[var(--text-muted)] flex-wrap gap-2">
                      <div className="flex items-center gap-1.5">
                        <span>{meta.icon}</span>
                        <span className="font-bold">{meta.label}</span>
                        <span>·</span>
                        <span>{item.repetitions} reviews</span>
                        <span>·</span>
                        <span>{item.intervalDays}d spacing</span>
                      </div>

                      <div className="flex items-center gap-2">
                        {isDue ? (
                          <span className="font-bold text-[var(--accent-amber)] flex items-center gap-1">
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
