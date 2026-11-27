import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import {
  Heart,
  Lock,
  Wind,
  Waves,
  Send,
  Check,
  Smile,
  Meh,
  Frown,
  Sun,
  CloudRain,
  Tag,
  Clock,
  PenLine,
  FileText,
  Scale,
  Brain,
  HeartHandshake,
  Palette,
  ShieldCheck,
  ListChecks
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
import { EntityIcon } from '../components/common/EntityIcon';
import {
  AFFECT_LABELS,
  analyzeJournalThoughtPatterns,
  appendAffectLabelPrefix
} from '../utils/cbtReframeEngine';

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

  // Optional Journal Entry + Local CBT / Affect Labeling
  const [entryText, setEntryText] = useState<string>('');
  const [tagInput, setTagInput] = useState<string>('#focus, #peace');
  const [selectedAffectId, setSelectedAffectId] = useState<string | null>(null);
  const thoughtPatterns = analyzeJournalThoughtPatterns(entryText);

  // BQ-013: 1-Tap Daily Accomplishments Insertion
  const handleInsertAccomplishments = () => {
    soundManager.playChime('click');
    const acc = compileDailyAccomplishments(state, today);
    if (!acc.formattedJournalSnippet) {
      showToast('No logged activity for today yet.');
      return;
    }
    setEntryText(prev => prev ? `${prev}\n\n${acc.formattedJournalSnippet}` : acc.formattedJournalSnippet);
    showToast('Accomplishments inserted into reflection.');
  };

  // ACT Cognitive Defusion Starter (Hayes et al., 2012)
  const handleInsertActDefusion = () => {
    soundManager.playChime('click');
    const snippet = [
      'Thought Defusion Check:',
      '• Notice: I notice my mind having the thought that ',
      '• Fact vs. story: What is directly true right now? ',
      '• Small step: One values-aligned action I can take today: ',
    ].join('\n');
    setEntryText(prev => prev ? `${prev}\n\n${snippet}` : snippet);
    if (!tagInput.includes('#defusion')) {
      setTagInput(prev => prev ? `${prev}, #defusion` : '#defusion');
    }
    showToast('ACT Thought Defusion prompt inserted.');
  };

  // Secondary Kindness / Self-Compassion section
  const [deedText, setDeedText] = useState<string>('');
  const [deedTarget, setDeedTarget] = useState<'self' | 'others'>('others');

  const isLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked;

  const moodLevels = [
    { level: 0, label: 'Difficult', Icon: CloudRain },
    { level: 1, label: 'Low', Icon: Frown },
    { level: 2, label: 'Neutral', Icon: Meh },
    { level: 3, label: 'Good', Icon: Smile },
    { level: 4, label: 'Great', Icon: Sun }
  ];

  if (isLocked) {
    return (
      <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-10 flex flex-col items-center justify-center text-center gap-4">
        <div className="w-14 h-14 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] flex items-center justify-center">
          <Lock className="w-7 h-7 stroke-[1.75]" />
        </div>
        <div>
          <h3 className="text-base font-semibold text-[var(--text)]">
            Private Reflections Protected
          </h3>
          <p className="text-xs text-[var(--text-2)] mt-1 max-w-xs">
            Protected with local SHA-256 PIN authentication for offline privacy.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setIsPinModalOpen(true)}
          className="min-h-[44px] py-2.5 px-6 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] font-semibold text-xs hover:opacity-90 transition-colors"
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
    showToast('Reflection saved to your journal (+20 XP, +2 coins).');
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

  const subTabs = [
    { id: 'journal' as const, label: 'Journal & Mood', Icon: PenLine },
    { id: 'reviews' as const, label: 'Reviews & Synthesis', Icon: FileText },
    { id: 'virtues' as const, label: 'Franklin Virtues', Icon: Scale },
    { id: 'recall' as const, label: 'Active Recall', Icon: Brain },
    { id: 'kindness' as const, label: 'Kindness & Deeds', Icon: HeartHandshake },
    { id: 'personalize' as const, label: 'Styles & Tags', Icon: Palette },
    { id: 'safeguards' as const, label: 'Safeguards', Icon: ShieldCheck }
  ];

  return (
    <div className="flex flex-col gap-4 pb-8">
      {/* 1. Header */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div className="flex items-center gap-2 mb-1">
          <PenLine className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
          <h2 className="text-base font-semibold text-[var(--text)] tracking-tight">
            Daily Reflection & Review
          </h2>
        </div>
        <p className="text-xs text-[var(--text-2)]">
          Check in with your mood, log what worked or caused friction, and review your systems.
        </p>
      </div>

      {/* 2. Sub-Navigation Tabs */}
      <div className="flex items-center gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] overflow-x-auto scrollbar-none">
        {subTabs.map(({ id, label, Icon }) => {
          const isActive = reflectSubTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setReflectSubTab(id);
              }}
              className={`py-2 px-3 min-h-[44px] rounded-lg text-xs font-medium shrink-0 transition-colors flex items-center gap-1.5 ${
                isActive
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Icon className="w-3.5 h-3.5 stroke-[1.75] shrink-0" />
              <span>{label}</span>
            </button>
          );
        })}
      </div>

      {/* SUB-TAB: THEME PERSONALIZATION & UNIVERSAL TAGS */}
      {reflectSubTab === 'personalize' && <ThemePersonalizationManager />}

      {/* SUB-TAB: DATA SAFEGUARDS & BACKUPS */}
      {reflectSubTab === 'safeguards' && <DataSafeguardsHub />}

      {/* SUB-TAB: PERIODIC REVIEWS (WEEKLY / MONTHLY) */}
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

      {/* SUB-TAB: FRANKLIN VIRTUES LEDGER */}
      {reflectSubTab === 'virtues' && <VirtueLedgerCard />}

      {/* SUB-TAB: ACTIVE RECALL DECK */}
      {reflectSubTab === 'recall' && <ActiveRecallDeck />}

      {/* SUB-TAB: KINDNESS & SELF-COMPASSION */}
      {reflectSubTab === 'kindness' && (
        <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 flex flex-col gap-3">
          <div className="flex items-center gap-2.5">
            <Heart className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
            <div>
              <h3 className="text-xs font-semibold text-[var(--text)]">
                Kindness & Meaningful Impact
              </h3>
              <p className="text-[11px] text-[var(--text-2)]">
                Record compassionate actions toward others or yourself.
              </p>
            </div>
          </div>

          <form onSubmit={handleSaveDeed} className="pt-2 border-t border-[var(--line)] flex flex-col gap-3">
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setDeedTarget('others')}
                className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium flex items-center gap-1.5 border transition-colors ${
                  deedTarget === 'others'
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                }`}
              >
                <HeartHandshake className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>For Others</span>
              </button>
              <button
                type="button"
                onClick={() => setDeedTarget('self')}
                className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium flex items-center gap-1.5 border transition-colors ${
                  deedTarget === 'self'
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                }`}
              >
                <Heart className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>For Self</span>
              </button>
            </div>

            <textarea
              value={deedText}
              onChange={e => setDeedText(e.target.value)}
              rows={3}
              placeholder="e.g. Listened attentively without interrupting; allowed myself a 15-minute rest..."
              className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] outline-hidden focus:border-[var(--primary)] leading-[1.6] resize-none"
            />

            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsImpactModalOpen(true);
                }}
                className="text-xs text-[var(--ember-text)] hover:underline font-medium flex items-center gap-1.5 self-start min-h-[44px] px-1"
              >
                <HeartHandshake className="w-4 h-4 stroke-[1.75]" />
                <span>Open Full Deed Logger & Ratings</span>
              </button>

              <button
                type="submit"
                disabled={!deedText.trim()}
                className="py-2 px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 self-end sm:self-auto min-h-[44px]"
              >
                Record Good Deed (+15 XP)
              </button>
            </div>
          </form>
        </div>
      )}

      {/* SUB-TAB: JOURNAL & MOOD */}
      {reflectSubTab === 'journal' && (
        <div className="flex flex-col gap-4">
          {/* Daily Mood Check-In */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Daily Mood Check-In
              </span>
              {moodSaved && (
                <span className="text-[11px] text-[var(--ok)] font-medium flex items-center gap-1">
                  <Check className="w-3.5 h-3.5 stroke-[1.75]" /> Recorded
                </span>
              )}
            </div>

            <div className="grid grid-cols-5 gap-2">
              {moodLevels.map(m => {
                const isSelected = selectedMood === m.level;
                const MoodIcon = m.Icon;
                return (
                  <button
                    key={m.level}
                    type="button"
                    onClick={() => handleMoodSelect(m.level)}
                    className={`min-h-[44px] flex flex-col items-center justify-center gap-1 py-2.5 px-1 rounded-lg border transition-colors ${
                      isSelected
                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <MoodIcon className="w-4 h-4 stroke-[1.75]" />
                    <span className="text-[11px] tracking-tight">{m.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Journal Entry Editor */}
          <form
            onSubmit={handleSaveJournal}
            className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between flex-wrap gap-2">
              <div>
                <span className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                  Journal Entry
                </span>
                <span className="text-[11px] text-[var(--text-2)] ml-2">· Local & Private</span>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={handleInsertActDefusion}
                  className={`min-h-[44px] py-2 px-3 rounded-lg border text-xs font-medium flex items-center gap-1.5 transition-colors ${
                    selectedMood <= 1
                      ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
                  }`}
                  title="Observe self-critical thoughts using ACT cognitive defusion framing"
                >
                  <Brain className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>ACT Defusion</span>
                </button>
                <button
                  type="button"
                  onClick={handleInsertAccomplishments}
                  className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
                  title="Insert today's completed blocks, practices, and milestones"
                >
                  <ListChecks className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>Insert Accomplishments</span>
                </button>
              </div>
            </div>

            {/* Lieberman (2007) Affect Labeling — putting feelings into precise words dampens amygdala reactivity */}
            <div className="flex flex-col gap-1.5">
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-[var(--text-2)]">
                  Affect Label (Lieberman 2007 · tap to name feeling)
                </span>
                {selectedAffectId && (
                  <span className="text-[10px] text-[var(--ember-text)] font-medium">
                    {AFFECT_LABELS.find(a => a.id === selectedAffectId)?.regulationNote}
                  </span>
                )}
              </div>
              <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none" role="group" aria-label="Affect labels">
                {AFFECT_LABELS.map(item => {
                  const isActive = selectedAffectId === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      aria-pressed={isActive}
                      onClick={() => {
                        soundManager.playChime('click');
                        setSelectedAffectId(item.id);
                        setEntryText(prev => appendAffectLabelPrefix(prev, item));
                      }}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border shrink-0 transition-colors ${
                        isActive
                          ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {item.label}
                    </button>
                  );
                })}
              </div>
            </div>

            <textarea
              value={entryText}
              onChange={e => setEntryText(e.target.value)}
              rows={4}
              placeholder="What felt challenging today? Where was there a small win or moment of calm? Write freely..."
              className="w-full p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] outline-hidden focus:border-[var(--primary)] transition-colors leading-[1.6] resize-none"
            />

            {/* Local 8-Pattern CBT Cognitive Distortion & Socratic Reframe Detector */}
            {thoughtPatterns.length > 0 && (
              <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex flex-col gap-2">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <span className="text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5">
                    <Brain className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>CBT Pattern Check ({thoughtPatterns.length} detected locally)</span>
                  </span>
                  <span className="text-[10px] text-[var(--text-2)]">
                    Beck (1976) · 100% On-Device
                  </span>
                </div>
                {thoughtPatterns.slice(0, 2).map(pattern => (
                  <div
                    key={pattern.id}
                    className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1.5"
                  >
                    <div className="flex items-center justify-between gap-2 flex-wrap">
                      <span className="text-xs font-semibold text-[var(--text)]">
                        {pattern.name}
                      </span>
                      <span className="text-[10px] font-mono text-[var(--text-2)]">
                        &ldquo;{pattern.matchedPhrase}&rdquo;
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
                      {pattern.socraticQuestion}
                    </p>
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setEntryText(prev =>
                          prev.includes(pattern.suggestedReframeSnippet)
                            ? prev
                            : `${prev.trimEnd()}\n\n${pattern.suggestedReframeSnippet}`
                        );
                        showToast(`Inserted balanced ${pattern.name} reframe.`);
                      }}
                      className="min-h-[44px] self-start px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)]"
                    >
                      Insert Balanced Reframe
                    </button>
                  </div>
                ))}
              </div>
            )}

            {/* Quick Domain Tag Suggestions */}
            {(state.connectedDomains || []).length > 0 && (
              <div className="flex items-center gap-1.5 flex-wrap text-xs">
                <span className="text-[var(--text-2)] font-medium">Tag Domain:</span>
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
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
                  >
                    <EntityIcon icon={d.icon} sizeClass="w-4 h-4 rounded object-cover" textClass="text-sm leading-none" />
                    <span>{d.name}</span>
                  </button>
                ))}
              </div>
            )}

            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 flex-1 min-w-[160px] max-w-xs">
                <Tag className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <input
                  type="text"
                  value={tagInput}
                  onChange={e => setTagInput(e.target.value)}
                  placeholder="#tags..."
                  className="w-full min-h-[44px] py-2 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-hidden focus:border-[var(--primary)]"
                />
              </div>

              <button
                type="submit"
                disabled={!entryText.trim()}
                className="py-2.5 px-4 min-h-[44px] rounded-lg bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 disabled:cursor-not-allowed transition-colors flex items-center gap-1.5"
              >
                <Send className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Save Reflection (+20 XP)</span>
              </button>
            </div>
          </form>

          {/* Somatic & Distress Tolerance Exercises */}
          <div>
            <div className="px-1 mb-2">
              <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Calm & Regulation Tools
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              {/* Box Breathing Card */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsBreathModalOpen(true);
                }}
                className="min-h-[44px] text-left p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] cursor-pointer transition-colors"
              >
                <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] text-[var(--text)] flex items-center justify-center mb-2 border border-[var(--line)]">
                  <Wind className="w-4 h-4 stroke-[1.75]" />
                </div>
                <h4 className="text-xs font-semibold text-[var(--text)]">Somatic Breath Pacer</h4>
                <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                  Cyclic sighing, resonance &amp; box pacer
                </p>
              </button>

              {/* Urge Surfing Card */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('urge');
                }}
                className="min-h-[44px] text-left p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] cursor-pointer transition-colors"
              >
                <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] text-[var(--text)] flex items-center justify-center mb-2 border border-[var(--line)]">
                  <Waves className="w-4 h-4 stroke-[1.75]" />
                </div>
                <h4 className="text-xs font-semibold text-[var(--text)]">Urge Surfing</h4>
                <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                  10-minute wave craving timer
                </p>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Recent Past Reflections */}
      {state.jr.length > 0 && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider block mb-3">
            Recent Past Reflections
          </span>

          <div className="flex flex-col gap-2">
            {state.jr.slice(-4).reverse().map(entry => {
              const moodInfo = moodLevels[entry.m] || moodLevels[3];
              const MoodIcon = moodInfo.Icon;
              return (
                <div
                  key={entry.id}
                  className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                >
                  <div className="flex items-center justify-between mb-1">
                    <div className="flex items-center gap-1.5">
                      <MoodIcon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                      <span className="text-[11px] font-medium text-[var(--text-2)]">
                        {moodInfo.label}
                      </span>
                    </div>
                    <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">{entry.d}</span>
                  </div>
                  <p className="text-xs text-[var(--text)] whitespace-pre-line">{entry.t}</p>
                  {entry.timeBlockingSessionDate && (
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setActiveTab('timeblocking');
                      }}
                      className="mt-2 min-h-[44px] text-xs font-medium px-3 py-2 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 hover:opacity-90 flex items-center gap-1.5 transition-colors"
                      title="Open Time Blocking session for this date"
                    >
                      <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>View Time Blocking Schedule ({entry.timeBlockingSessionDate})</span>
                    </button>
                  )}
                  {entry.g.length > 0 && (
                    <div className="flex flex-wrap gap-1.5 mt-2">
                      {entry.g.map((tag, i) => (
                        <span key={i} className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)] font-medium">
                          {tag}
                        </span>
                      ))}
                    </div>
                  )}
                </div>
              );
            })}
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
