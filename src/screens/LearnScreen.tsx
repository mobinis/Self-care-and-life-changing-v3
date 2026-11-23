import React, { useRef, useState } from 'react';
import { useApp } from '../context/AppContext';
import { Volume2, BookOpen, Clock, ChevronDown, ChevronUp } from 'lucide-react';
import { LearnItem } from '../types';
import { soundManager } from '../utils/soundHaptics';
import { DateUtils } from '../utils/dateUtils';
import { createSchedulePrefillFromLearnItem } from '../utils/recordInterconnectionHelpers';
import { BetaFeynmanLoop } from '../components/recall/BetaFeynmanLoop';
import type { FeynmanDeckTopic } from '../utils/feynmanEngine';

export const LearnScreen: React.FC = () => {
  const { state, openQuickAdd } = useApp();

  const [selectedCategory, setSelectedCategory] = useState<string>('all');
  const [selectedTopicId, setSelectedTopicId] = useState<string | null>(null);
  const [showLibraryCards, setShowLibraryCards] = useState<boolean>(false);
  const topLoopRef = useRef<HTMLDivElement | null>(null);
  const today = DateUtils.todayStr();

  const categories = [
    { id: 'all', label: 'All Wisdom' },
    { id: 'bias', label: 'Cognitive Biases' },
    { id: 'communication', label: 'Communication' },
    { id: 'selfhelp', label: 'Habits & Stoicism' },
    { id: 'islamic', label: 'Spiritual Peace' },
    { id: 'affirmation', label: 'Affirmations' }
  ];

  const filteredItems = selectedCategory === 'all'
    ? state.learnStack
    : state.learnStack.filter(item => item.category === selectedCategory);

  const playSpeech = (text: string) => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.rate = 0.95;
      utterance.pitch = 1.0;
      window.speechSynthesis.speak(utterance);
    }
  };

  const handleScheduleLearnItem = (item: LearnItem) => {
    const prefill = createSchedulePrefillFromLearnItem(item);
    openQuickAdd('timeblock', {
      title: prefill.title,
      duration: prefill.duration,
      date: prefill.date,
      startTime: prefill.startTime,
    });
  };

  const handleScheduleDeckTopic = (topic: FeynmanDeckTopic) => {
    if (topic.source === 'learnStack') {
      const hit = state.learnStack.find(i => i.id === topic.id);
      if (hit) {
        handleScheduleLearnItem(hit);
        return;
      }
    }
    openQuickAdd('timeblock', {
      title: `Recall: ${topic.title}`,
      duration: 15,
      date: today,
      startTime: '18:00',
    });
  };

  const handleStartTopicRecall = (item: LearnItem) => {
    soundManager.playChime('click');
    setSelectedTopicId(item.id);
    topLoopRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  return (
    <div className="flex flex-col gap-4" ref={topLoopRef}>
      {/* Primary Guided Feynman Recall Loop */}
      <BetaFeynmanLoop
        selectedTopicId={selectedTopicId}
        onTopicChange={setSelectedTopicId}
        onScheduleTopic={handleScheduleDeckTopic}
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
            <h3 className="text-sm font-semibold text-[var(--text)]">
              Saved Mental Models ({state.learnStack.length})
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Browse notes, listen aloud, or launch any topic in the recall loop above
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

            {/* Wisdom Cards */}
            <div className="flex flex-col gap-3">
              {filteredItems.map(item => {
                const isDue = !item.nextReviewDue || item.nextReviewDue <= today;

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
                          {isDue && (
                            <span className="text-[11px] font-semibold px-2 py-0.5 rounded-md bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30">
                              Due for Recall
                            </span>
                          )}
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

                      <div className="flex items-center gap-1.5">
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
          </>
        )}
      </div>
    </div>
  );
};
