import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import {
  Heart,
  Lock,
  Wind,
  Waves,
  Sparkles,
  Send,
  Check,
  ChevronDown,
  ChevronRight,
  Smile,
  Tag,
  Clock
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { PinVerificationModal } from '../components/modals/PinVerificationModal';
import { BreathPacerModal } from '../components/modals/BreathPacerModal';
import { ImpactDeedModal } from '../components/impact/ImpactDeedModal';
import { VirtueLedgerCard } from '../components/habits/VirtueLedgerCard';
import { ActiveRecallDeck } from '../components/reading/ActiveRecallDeck';
import { DateUtils } from '../utils/dateUtils';
import { compileDailyAccomplishments } from '../utils/crossScreenSyncEngine';
import { ReviewWizardModal } from '../components/reviews/ReviewWizardModal';
import { ReviewHistoryList } from '../components/reviews/ReviewHistoryList';
import { ReviewPeriodType } from '../types';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { DataSafeguardsHub } from '../components/settings/DataSafeguardsHub';
import { WeeklySystemReviewCard } from '../components/systems/WeeklySystemReviewCard';

export const ReflectScreen: React.FC = () => {
  const {
    state,
    isUnlocked,
    saveJournalEntry,
    addGoodDeed,
    logImpactDeed,
    setActiveTab,
    showToast
  } = useApp();

  const [reflectSubTab, setReflectSubTab] = useState<'journal' | 'reviews' | 'virtues' | 'recall' | 'kindness' | 'personalize' | 'safeguards'>('journal');
  const [isPinModalOpen, setIsPinModalOpen] = useState(false);
  const [isBreathModalOpen, setIsBreathModalOpen] = useState(false);
  const [isImpactModalOpen, setIsImpactModalOpen] = useState(false);
  const [isReviewWizardOpen, setIsReviewWizardOpen] = useState(false);
  const [reviewWizardType, setReviewWizardType] = useState<ReviewPeriodType>('weekly');

  // Daily Mood check-in (0: Difficult, 1: Low, 2: Neutral, 3: Good, 4: Great)
  const today = DateUtils.todayStr();
  const existingTodayEntry = state.jr.find(j => j.d === today);
  const [selectedMood, setSelectedMood] = useState<number>(existingTodayEntry ? existingTodayEntry.m : 3);
  const [moodSaved, setMoodSaved] = useState<boolean>(!!existingTodayEntry);

  // Optional Journal Entry
  const [entryText, setEntryText] = useState<string>('');
  const [tagInput, setTagInput] = useState<string>('#focus, #peace');

  // BQ-013: 1-Tap Daily Accomplishments Insertion
  const handleInsertAccomplishments = () => {
    soundManager.playChime('click');
    const acc = compileDailyAccomplishments(state, today);
    if (!acc.formattedJournalSnippet) {
      showToast('No logged activity for today yet.');
      return;
    }
    setEntryText(prev => prev ? `${prev}\n\n${acc.formattedJournalSnippet}` : acc.formattedJournalSnippet);
    showToast('Accomplishments inserted into reflection!');
  };

  // Secondary Kindness / Self-Compassion section
  const [isKindnessExpanded, setIsKindnessExpanded] = useState<boolean>(false);
  const [deedText, setDeedText] = useState<string>('');
  const [deedTarget, setDeedTarget] = useState<'self' | 'others'>('others');

  const isLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked;

  // 5 clear mood labels per requirements
  const moodLevels = [
    { level: 0, label: 'Difficult', emoji: '😞', color: '#D95D39' },
    { level: 1, label: 'Low', emoji: '😕', color: '#E5A93C' },
    { level: 2, label: 'Neutral', emoji: '😐', color: '#859A90' },
    { level: 3, label: 'Good', emoji: '🙂', color: '#3D7D62' },
    { level: 4, label: 'Great', emoji: '😄', color: '#2D6A4F' }
  ];

  if (isLocked) {
    return (
      <div className="rounded-3xl bg-[#1B211E] border border-[#384A41] p-10 flex flex-col items-center justify-center text-center gap-4 light:bg-white light:border-[#E5E3DA]">
        <div className="w-16 h-16 rounded-3xl bg-[#2E2308] border border-[#E5A93C] text-[#E5A93C] flex items-center justify-center text-3xl shadow-lg light:bg-[#FEF3C7]">
          <Lock className="w-8 h-8" />
        </div>
        <div>
          <h3 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E]">
            Confidential Reflection Sanctuary
          </h3>
          <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1 max-w-xs">
            Protected with local SHA-256 PIN authentication for absolute offline privacy.
          </p>
        </div>
        <button
          onClick={() => setIsPinModalOpen(true)}
          className="py-3 px-6 rounded-2xl bg-[#3D7D62] text-white font-bold text-xs hover:bg-[#2D6A4F] shadow-md transition-all active:scale-95"
        >
          Unlock Reflections
        </button>

        {isPinModalOpen && (
          <PinVerificationModal
            isOpen={true}
            onClose={() => setIsPinModalOpen(false)}
            onSuccess={() => setIsPinModalOpen(false)}
            title="Unlock Reflections"
          />
        )}
      </div>
    );
  }

  const handleMoodSelect = (level: number) => {
    soundManager.playChime('click');
    setSelectedMood(level);
    setMoodSaved(true);
    // Persist mood check-in immediately
    saveJournalEntry(
      entryText || `Daily mood check-in: ${moodLevels[level].label}`,
      level,
      ['#mood_checkin']
    );
    showToast(`Mood recorded: ${moodLevels[level].label} (+10 XP)`);
  };

  const handleSaveJournal = (e: React.FormEvent) => {
    e.preventDefault();
    if (!entryText.trim()) return;

    soundManager.playChime('success');
    const tags = tagInput
      .split(',')
      .map(t => t.trim())
      .filter(Boolean)
      .map(t => (t.startsWith('#') ? t : `#${t}`));

    saveJournalEntry(entryText.trim(), selectedMood, tags);
    setEntryText('');
    showToast('✨ Reflection deposited to your personal journal (+20 XP, +2 🪙)!');
  };

  const handleSaveDeed = (e: React.FormEvent) => {
    e.preventDefault();
    if (!deedText.trim()) return;

    soundManager.playChime('success');
    const text = deedText.trim();
    addGoodDeed(deedTarget, text);
    logImpactDeed({
      title: text,
      category: deedTarget === 'self' ? 'kindness_self' : 'kindness_other',
      recipientType: deedTarget === 'self' ? 'self' : 'friend',
      impactRating: 3,
      date: today
    });
    setDeedText('');
  };

  return (
    <div className="flex flex-col gap-4 pb-8">
      {/* 1. Header */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm">
        <div className="flex items-center gap-2 mb-1">
          <span className="text-xl">🪞</span>
          <h2 className="text-base font-black text-[var(--text-primary)] tracking-tight">
            Daily Reflection & Mindfulness
          </h2>
        </div>
        <p className="text-[11px] text-[var(--text-muted)]">
          Check in with your emotional climate, release tension, and capture gratitude.
        </p>
      </div>

      {/* 2. Sub-Navigation Tabs */}
      <div className="flex items-center gap-1.5 p-1 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] overflow-x-auto scrollbar-none">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('journal');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'journal'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          ✍️ Journal & Mood
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('reviews');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'reviews'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🪞 Reviews & Synthesis
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('virtues');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'virtues'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          ⚖️ Franklin Virtues
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('recall');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'recall'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🧠 Active Recall Deck
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('kindness');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'kindness'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🤝 Kindness & Deeds
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('personalize');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'personalize'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🎨 Styles & Tags
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setReflectSubTab('safeguards');
          }}
          className={`py-2 px-3 min-h-[36px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            reflectSubTab === 'safeguards'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🛡️ Safeguards
        </button>
      </div>

      {/* SUB-TAB: THEME PERSONALIZATION & UNIVERSAL TAGS */}
      {reflectSubTab === 'personalize' && <ThemePersonalizationManager />}

      {/* SUB-TAB: DATA SAFEGUARDS & BACKUPS */}
      {reflectSubTab === 'safeguards' && <DataSafeguardsHub />}

      {/* 2. SUB-TAB: PERIODIC REVIEWS (WEEKLY / MONTHLY) */}
      {reflectSubTab === 'reviews' && (
        <div className="flex flex-col gap-4">
          <WeeklySystemReviewCard />
          <ReviewHistoryList
            onStartReview={(type) => {
              setReviewWizardType(type);
              setIsReviewWizardOpen(true);
            }}
          />
        </div>
      )}

      {/* 3. SUB-TAB: FRANKLIN VIRTUES LEDGER */}
      {reflectSubTab === 'virtues' && <VirtueLedgerCard />}

      {/* 4. SUB-TAB: ACTIVE RECALL DECK */}
      {reflectSubTab === 'recall' && <ActiveRecallDeck />}

      {/* 5. SUB-TAB: KINDNESS & SELF-COMPASSION */}
      {reflectSubTab === 'kindness' && (
        <div className="rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm p-4 flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <Heart className="w-5 h-5 text-[var(--accent-amber)]" />
            <div>
              <h3 className="text-xs font-bold text-[var(--text-primary)]">
                Kindness & Meaningful Impact
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Record compassionate actions to cultivate pro-social connection and inner peace.
              </p>
            </div>
          </div>

          <form onSubmit={handleSaveDeed} className="pt-2 border-t border-[var(--border-subtle)] flex flex-col gap-3">
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setDeedTarget('others')}
                className={`py-1.5 px-3 rounded-xl text-xs font-bold transition-all ${
                  deedTarget === 'others'
                    ? 'bg-[var(--accent-sage)] text-white'
                    : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                }`}
              >
                🤝 For Others
              </button>
              <button
                type="button"
                onClick={() => setDeedTarget('self')}
                className={`py-1.5 px-3 rounded-xl text-xs font-bold transition-all ${
                  deedTarget === 'self'
                    ? 'bg-[var(--accent-sage)] text-white'
                    : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                }`}
              >
                🌱 For Self
              </button>
            </div>

            <textarea
              value={deedText}
              onChange={e => setDeedText(e.target.value)}
              rows={3}
              placeholder="e.g. Listened attentively without interrupting; allowed myself a 15-minute rest..."
              className="w-full p-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] outline-hidden focus:border-[var(--accent-sage)] focus:ring-1 focus:ring-[var(--accent-sage)]/40 leading-[1.6] resize-none"
            />

            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsImpactModalOpen(true);
                }}
                className="text-[11px] text-[var(--accent-sage)] hover:underline font-bold flex items-center gap-1 self-start min-h-[36px]"
              >
                <Sparkles className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                <span>Open Full Deed Logger & Ratings</span>
              </button>

              <button
                type="submit"
                disabled={!deedText.trim()}
                className="py-2 px-4 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-bold disabled:opacity-40 self-end sm:self-auto min-h-[36px]"
              >
                Record Good Deed (+15 XP)
              </button>
            </div>
          </form>
        </div>
      )}

      {/* 6. SUB-TAB: JOURNAL & MOOD */}
      {reflectSubTab === 'journal' && (
        <div className="flex flex-col gap-4">
          {/* Daily Mood Check-In */}
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm">
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-black text-[var(--text-muted)] uppercase tracking-wider">
                Daily Mood Check-In
              </span>
              {moodSaved && (
                <span className="text-[10px] text-[var(--accent-sage)] font-bold flex items-center gap-1">
                  <Check className="w-3 h-3" /> Recorded
                </span>
              )}
            </div>

            <div className="grid grid-cols-5 gap-2">
              {moodLevels.map(m => {
                const isSelected = selectedMood === m.level;
                return (
                  <button
                    key={m.level}
                    onClick={() => handleMoodSelect(m.level)}
                    className={`flex flex-col items-center gap-1 py-3 px-1 rounded-2xl border transition-all active:scale-95 ${
                      isSelected
                        ? 'bg-[var(--accent-sage-light)]/40 border-[var(--accent-sage)] text-[var(--text-primary)] shadow-sm scale-102'
                        : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:border-[var(--accent-sage)]/50'
                    }`}
                  >
                    <span className="text-2xl">{m.emoji}</span>
                    <span className="text-[10px] font-bold tracking-tight">{m.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Polished Journal Editor */}
          <form
            onSubmit={handleSaveJournal}
            className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm flex flex-col gap-3"
          >
            <div className="flex items-center justify-between flex-wrap gap-2">
              <div>
                <span className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider">
                  Polished Journal Editor
                </span>
                <span className="text-[10px] text-[var(--text-muted)] ml-2">• Local & Private</span>
              </div>
              <button
                type="button"
                onClick={handleInsertAccomplishments}
                className="py-1 px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[10px] font-bold text-[var(--accent-amber)] hover:opacity-80 flex items-center gap-1.5 transition-all"
                title="Compile today's time blocks, habits, and milestones into entry"
              >
                <Sparkles className="w-3 h-3 text-[var(--accent-amber)]" />
                <span>Insert Accomplishments</span>
              </button>
            </div>

            <textarea
              value={entryText}
              onChange={e => setEntryText(e.target.value)}
              rows={4}
              placeholder="What felt challenging today? Where was there a small unexpected win or moment of quiet peace? Write freely..."
              className="w-full p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] outline-hidden focus:border-[var(--accent-sage)] focus:ring-2 focus:ring-[var(--accent-sage)]/30 transition-all leading-[1.6] resize-none"
            />

            {/* Quick Domain Tag Suggestions */}
            {(state.connectedDomains || []).length > 0 && (
              <div className="flex items-center gap-1.5 flex-wrap text-[10px]">
                <span className="text-[var(--text-muted)] font-bold">Tag Domain:</span>
                {(state.connectedDomains || []).slice(0, 5).map(d => (
                  <button
                    key={d.id}
                    type="button"
                    onClick={() => {
                      const tag = `#${d.key}`;
                      if (!tagInput.includes(tag)) {
                        setTagInput(prev => prev ? `${prev}, ${tag}` : tag);
                      }
                    }}
                    className="px-2 py-0.5 rounded-lg bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-sage)] hover:bg-[var(--accent-sage-light)] transition-colors"
                  >
                    {d.icon} {d.name}
                  </button>
                ))}
              </div>
            )}

            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 flex-1 max-w-xs">
                <Tag className="w-3.5 h-3.5 text-[var(--text-muted)]" />
                <input
                  type="text"
                  value={tagInput}
                  onChange={e => setTagInput(e.target.value)}
                  placeholder="#tags..."
                  className="w-full py-1.5 px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[11px] text-[var(--text-primary)] outline-hidden focus:border-[var(--accent-sage)]"
                />
              </div>

              <button
                type="submit"
                disabled={!entryText.trim()}
                className="py-2.5 px-4 min-h-[38px] rounded-xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-xs font-bold disabled:opacity-40 disabled:cursor-not-allowed shadow-xs transition-all flex items-center gap-1.5"
              >
                <Send className="w-3.5 h-3.5" />
                <span>Save Reflection (+20 XP)</span>
              </button>
            </div>
          </form>

          {/* Somatic & Distress Tolerance Exercises */}
          <div>
            <div className="px-1 mb-2">
              <span className="text-xs font-black text-[var(--text-muted)] uppercase tracking-wider">
                Somatic & Distress Tolerance Exercises
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              {/* Box Breathing Card */}
              <div
                onClick={() => {
                  soundManager.playChime('click');
                  setIsBreathModalOpen(true);
                }}
                className="p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] cursor-pointer transition-all active:scale-98 shadow-xs"
              >
                <div className="w-9 h-9 rounded-xl bg-teal-500/10 text-teal-600 flex items-center justify-center mb-2 border border-teal-500/20">
                  <Wind className="w-5 h-5" />
                </div>
                <h4 className="text-xs font-bold text-[var(--text-primary)]">Box Breathing</h4>
                <p className="text-[10px] text-[var(--text-muted)] mt-0.5">
                  4-4-4-4 Navy SEAL calm pacer
                </p>
              </div>

              {/* Urge Surfing Card */}
              <div
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('urge');
                }}
                className="p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] cursor-pointer transition-all active:scale-98 shadow-xs"
              >
                <div className="w-9 h-9 rounded-xl bg-blue-500/10 text-blue-600 flex items-center justify-center mb-2 border border-blue-500/20">
                  <Waves className="w-5 h-5" />
                </div>
                <h4 className="text-xs font-bold text-[var(--text-primary)]">Urge Surfing</h4>
                <p className="text-[10px] text-[var(--text-muted)] mt-0.5">
                  10-minute wave craving timer
                </p>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 6. Recent Past Reflections */}
      {state.jr.length > 0 && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm">
          <span className="text-xs font-black text-[var(--text-muted)] uppercase tracking-wider block mb-3">
            Recent Past Reflections
          </span>

          <div className="flex flex-col gap-2">
            {state.jr.slice(-4).reverse().map(entry => (
              <div
                key={entry.id}
                className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]"
              >
                <div className="flex items-center justify-between mb-1">
                  <div className="flex items-center gap-1.5">
                    <span className="text-base">{moodLevels[entry.m]?.emoji || '🙂'}</span>
                    <span className="text-[10px] font-bold text-[var(--text-muted)]">
                      {moodLevels[entry.m]?.label || 'Good'}
                    </span>
                  </div>
                  <span className="text-[10px] font-mono text-[var(--text-muted)]">{entry.d}</span>
                </div>
                <p className="text-xs text-[var(--text-primary)] whitespace-pre-line">{entry.t}</p>
                {entry.timeBlockingSessionDate && (
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setActiveTab('timeblocking');
                    }}
                    className="mt-2 text-[10px] font-bold px-2 py-1 rounded-lg bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/30 hover:opacity-90 flex items-center gap-1.5 transition-all"
                    title="Navigate to Time Blocking session for this date"
                  >
                    <span>⏱️</span>
                    <span>View Time Blocking Schedule ({entry.timeBlockingSessionDate})</span>
                  </button>
                )}
                {entry.g.length > 0 && (
                  <div className="flex flex-wrap gap-1 mt-2">
                    {entry.g.map((tag, i) => (
                      <span key={i} className="text-[9px] px-2 py-0.5 rounded-md bg-[var(--surface-card)] text-[var(--text-secondary)] border border-[var(--border-subtle)] font-medium">
                        {tag}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Breath Pacer Modal */}
      {isBreathModalOpen && (
        <BreathPacerModal isOpen={true} onClose={() => setIsBreathModalOpen(false)} />
      )}

      {/* Full Impact Deed Modal */}
      {isImpactModalOpen && (
        <ImpactDeedModal isOpen={true} onClose={() => setIsImpactModalOpen(false)} />
      )}

      {/* Periodic Review Wizard Modal (BQ-020) */}
      {isReviewWizardOpen && (
        <ReviewWizardModal
          isOpen={true}
          onClose={() => setIsReviewWizardOpen(false)}
          initialPeriodType={reviewWizardType}
        />
      )}
    </div>
  );
};
