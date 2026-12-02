import React, { useMemo, useRef, useState } from 'react';
import { useApp } from '../context/AppContext';
import { Volume2, BookOpen, Clock, ChevronDown, ChevronUp, Edit2 } from 'lucide-react';
import { LearnItem } from '../types';
import { soundManager } from '../utils/soundHaptics';
import { DateUtils } from '../utils/dateUtils';
import { createSchedulePrefillFromLearnItem } from '../utils/recordInterconnectionHelpers';
import { BetaFeynmanLoop } from '../components/recall/BetaFeynmanLoop';
import {
  classifyRecallTopicStatus,
  RECALL_STATUS_META,
  suggestNextRecallStartTime,
  type FeynmanDeckTopic,
} from '../utils/feynmanEngine';

export const LearnScreen: React.FC = () => {
  const { state, openQuickAdd } = useApp();

  const [selectedCategory, setSelectedCategory] = useState<string>('all');
  const [selectedTopicId, setSelectedTopicId] = useState<string | null>(null);
  const [editRequestTopicId, setEditRequestTopicId] = useState<string | null>(null);
  const [showLibraryCards, setShowLibraryCards] = useState<boolean>(false);
  const topLoopRef = useRef<HTMLDivElement | null>(null);
  const today = DateUtils.todayStr();

  const categories = [
    { id: 'all', label: 'All Wisdom' },
    { id: 'bias', label: 'Cognitive Biases' },
    { id: 'communication', label: 'Communication' },
    { id: 'selfhelp', label: 'Habits & Stoicism' },
    { id: 'islamic', label: 'Spiritual Peace' },
    { id: 'affirmation', label: 'Affirmations' },
    { id: 'custom', label: 'Custom' },
  ];

  const learnStack = state?.learnStack || [];
  const recallAttempts = state?.recallAttempts || [];

  const filteredItems = selectedCategory === 'all'
    ? learnStack
    : learnStack.filter(item => item.category === selectedCategory);

  const attemptCountByTopic = useMemo(() => {
    const map = new Map<string, { count: number; lastAttempt?: (typeof recallAttempts)[number] }>();
    for (const att of recallAttempts) {
      const prev = map.get(att.topicId);
      if (!prev) {
        map.set(att.topicId, { count: 1, lastAttempt: att });
      } else {
        prev.count += 1;
        if ((att.createdAt || '') >= (prev.lastAttempt?.createdAt || '')) {
          prev.lastAttempt = att;
        }
      }
    }
    return map;
  }, [recallAttempts]);

  const playSpeech = (text: string) => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      try {
        window.speechSynthesis.cancel();
        const utterance = new SpeechSynthesisUtterance(text);
        utterance.rate = 0.95;
        utterance.pitch = 1.0;
        window.speechSynthesis.speak(utterance);
      } catch {
        // Ignore unavailable TTS
      }
    }
  };

  const handleScheduleLearnItem = (item: LearnItem) => {
    const prefill = createSchedulePrefillFromLearnItem(item);
    openQuickAdd('timeblock', {
      title: prefill.title,
      duration: prefill.duration,
      date: prefill.date,
      startTime: prefill.startTime || suggestNextRecallStartTime(),
    });
  };

  const handleScheduleDeckTopic = (topic: FeynmanDeckTopic) => {
    if (topic.source === 'learnStack') {
      const hit = learnStack.find(i => i.id === topic.id);
      if (hit) {
        handleScheduleLearnItem(hit);
        return;
      }
    }
    openQuickAdd('timeblock', {
      title: `Recall: ${topic.title}`,
      duration: 15,
      date: today,
      startTime: suggestNextRecallStartTime(),
    });
  };

  const handleStartTopicRecall = (item: LearnItem) => {
    soundManager.playChime('click');
    setSelectedTopicId(item.id);
    topLoopRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  const handleEditTopicInPlace = (item: LearnItem) => {
    soundManager.playChime('click');
    setSelectedTopicId(item.id);
    setEditRequestTopicId(item.id);
    topLoopRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  return (
    <div className="flex flex-col gap-4" ref={topLoopRef}>
      {/* Primary Guided Feynman Recall Loop */}
      <BetaFeynmanLoop
        selectedTopicId={selectedTopicId}
        onTopicChange={setSelectedTopicId}
        onScheduleTopic={handleScheduleDeckTopic}
        editRequestTopicId={editRequestTopicId}
        onEditRequestHandled={() => setEditRequestTopicId(null)}
      />

      {/* Browse & Schedule Mental Model Library */}
      <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 flex flex-col gap-3">
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setShowLibraryCards(prev => !prev);
          }}
          aria-expanded={showLibraryCards}
          className="w-full min-h-[44px] flex items-center justify-between gap-2 text-left"
        >
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] tabular-nums">
              Saved Mental Models ({learnStack.length})
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Browse notes, edit in place, listen aloud, or launch any topic above
            </p>
          </div>
          <span className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
            {showLibraryCards ? <ChevronUp className="w-4 h-4 stroke-[1.75]" /> : <ChevronDown className="w-4 h-4 stroke-[1.75]" />}
          </span>
        </button>

        {showLibraryCards && (
          <>
            {/* Categories Bar */}
            <div className="flex gap-1.5 overflow-x-auto pb-1 scrollbar-none">
              {categories.map(c => (
                <button
                  key={c.id}
                  type="button"
                  aria-pressed={selectedCategory === c.id}
                  onClick={() => setSelectedCategory(c.id)}
                  className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium whitespace-nowrap border transition-colors ${
                    selectedCategory === c.id
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {c.label}
                </button>
              ))}
            </div>

            {filteredItems.length === 0 ? (
              <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-2">
                <p className="text-xs text-[var(--text-2)]">
                  No mental models in this category yet.
                </p>
                <button
                  type="button"
                  onClick={() => setSelectedCategory('all')}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                >
                  Show All Mental Models
                </button>
              </div>
            ) : (
              <div className="flex flex-col gap-3">
                {filteredItems.map(item => {
                  const isDue = !item.nextReviewDue || item.nextReviewDue <= today;
                  const meta = attemptCountByTopic.get(item.id);
                  const { status } = classifyRecallTopicStatus({
                    source: 'learnStack',
                    isDue,
                    nextReviewDate: item.nextReviewDue || null,
                    localDateStr: today,
                    attemptCount: meta?.count || 0,
                    lastAttempt: meta?.lastAttempt,
                    learnItem: item,
                  });
                  const statusLabel = RECALL_STATUS_META[status].label;

                  return (
                    <div
                      key={item.id}
                      className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-3"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="min-w-0 flex-1">
                          <div className="flex items-center gap-2 flex-wrap">
                            <h4 className="text-sm font-semibold text-[var(--text)]">
                              {item.title}
                            </h4>
                            <span className="text-[11px] font-medium px-2 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]">
                              {item.category}
                            </span>
                            <span
                              className={`text-[11px] font-semibold px-2 py-0.5 rounded-md border ${
                                status === 'needs_review' || status === 'due'
                                  ? 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30'
                                  : status === 'completed' || status === 'recalled'
                                  ? 'bg-[var(--surface)] text-[var(--ok)] border-[var(--ok)]/35'
                                  : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)]'
                              }`}
                            >
                              {statusLabel}
                            </span>
                          </div>
                          <p className="text-xs text-[var(--text-2)] mt-1.5 leading-relaxed">
                            {item.summary}
                          </p>
                        </div>

                        <button
                          type="button"
                          onClick={() => playSpeech(`${item.title}. ${item.summary}`)}
                          aria-label={`Read ${item.title} aloud`}
                          title="Read Aloud"
                          className="min-w-[44px] min-h-[44px] p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--ember-text)] transition-colors flex items-center justify-center shrink-0"
                        >
                          <Volume2 className="w-4 h-4 stroke-[1.75]" />
                        </button>
                      </div>

                      {item.whyNote && (
                        <div className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text-2)]">
                          <strong className="text-[var(--text)] font-semibold">Practical application:</strong> {item.whyNote}
                        </div>
                      )}

                      <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-[var(--line)] text-xs">
                        <div className="text-[11px] text-[var(--text-2)] tabular-nums">
                          {item.nextReviewDue ? `Next review: ${item.nextReviewDue}` : 'Not scheduled yet'}
                          {item.teachBackCount ? ` · ${item.teachBackCount} session${item.teachBackCount > 1 ? 's' : ''}` : ''}
                        </div>

                        <div className="flex flex-wrap items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => handleEditTopicInPlace(item)}
                            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] text-xs font-medium hover:border-[var(--line-strong)] transition-colors flex items-center gap-1.5"
                          >
                            <Edit2 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)]" />
                            <span>Edit</span>
                          </button>

                          <button
                            type="button"
                            onClick={() => handleScheduleLearnItem(item)}
                            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] text-xs font-medium hover:border-[var(--line-strong)] transition-colors flex items-center gap-1.5"
                          >
                            <Clock className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)]" />
                            <span>Schedule</span>
                          </button>

                          <button
                            type="button"
                            onClick={() => handleStartTopicRecall(item)}
                            className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-colors flex items-center gap-1.5"
                          >
                            <BookOpen className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Practice Recall</span>
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

