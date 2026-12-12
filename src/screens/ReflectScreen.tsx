import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import {
  Heart,
  Lock,
  Wind,
  Waves,
  PenLine,
  FileText,
  Scale,
  Brain,
  HeartHandshake,
  Palette,
  ShieldCheck
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { PinVerificationModal } from '../components/modals/PinVerificationModal';
import { BreathPacerModal } from '../components/modals/BreathPacerModal';
import { ImpactDeedModal } from '../components/impact/ImpactDeedModal';
import { VirtueLedgerCard } from '../components/habits/VirtueLedgerCard';
import { ActiveRecallDeck } from '../components/reading/ActiveRecallDeck';
import { DateUtils } from '../utils/dateUtils';
import { ReviewWizardModal } from '../components/reviews/ReviewWizardModal';
import { ReviewHistoryList } from '../components/reviews/ReviewHistoryList';
import { ReviewPeriodType } from '../types';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { DataSafeguardsHub } from '../components/settings/DataSafeguardsHub';
import { WeeklySystemReviewCard } from '../components/systems/WeeklySystemReviewCard';
import { JournalHubView } from '../components/journal/JournalHubView';

export const ReflectScreen: React.FC = () => {
  const {
    state,
    isUnlocked,
    addGoodDeed,
    logImpactDeed,
    setActiveTab,
    journalLinkPrefill
  } = useApp();

  const [reflectSubTab, setReflectSubTab] = useState<'journal' | 'reviews' | 'virtues' | 'recall' | 'kindness' | 'personalize' | 'safeguards'>('journal');
  const [isPinModalOpen, setIsPinModalOpen] = useState(false);
  const [isBreathModalOpen, setIsBreathModalOpen] = useState(false);
  const [isImpactModalOpen, setIsImpactModalOpen] = useState(false);
  const [isReviewWizardOpen, setIsReviewWizardOpen] = useState(false);
  const [reviewWizardType, setReviewWizardType] = useState<ReviewPeriodType>('weekly');

  const today = DateUtils.todayStr();

  // Secondary Kindness / Self-Compassion section
  const [deedText, setDeedText] = useState<string>('');
  const [deedTarget, setDeedTarget] = useState<'self' | 'others'>('others');

  React.useEffect(() => {
    if (journalLinkPrefill) {
      setReflectSubTab('journal');
    }
  }, [journalLinkPrefill]);

  const isLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked;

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
    { id: 'journal' as const, label: 'Journal Hub', Icon: PenLine },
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

      {/* SUB-TAB: JOURNAL HUB */}
      {reflectSubTab === 'journal' && (
        <div className="flex flex-col gap-4">
          <JournalHubView />

          {/* Somatic & Distress Tolerance Exercises */}
          <div>
            <div className="px-1 mb-2">
              <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Calm &amp; Regulation Tools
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
