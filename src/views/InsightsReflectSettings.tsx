import React, { useEffect, useMemo, useState } from 'react';
import {
  Archive,
  Bell,
  BookMarked,
  Coins,
  Database,
  Info,
  Landmark,
  Palette,
  Puzzle,
  Shield,
  Sparkles,
  Trash2,
  User,
  Wind,
} from 'lucide-react';
import { categoryMeta } from '../engines/almanacCalendar';
import { CompetenceRhythmCard } from '../components/CompetenceRhythmCard';
import { CxextStudioPanel } from '../components/CxextStudioPanel';
import { CairnStatusBanner } from '../components/DesignPrimitives';
import {
  ActivityHeatmap14w,
  LifeWheelRadar,
  UrgeWaveCanvas,
} from '../components/SvgVisuals';
import {
  buildJournalSubmission,
  normalizeReminderTime,
} from '../engines/actionValidationEngine';
import {
  LIEBERMAN_AFFECT_EMOTIONS,
  detectCognitiveDistortions,
} from '../engines/feynmanAndSm2Engine';
import { computeDailyPaceStatus } from '../engines/gamificationEngine';
import {
  buildMoneyOverviewSummary,
  formatMinor,
  sanitizeMoneyPillarState,
} from '../engines/moneyPillarEngine';
import {
  addDays,
  computeCircadianFitPct,
  computeProgression,
  todayStr,
} from '../engines/scienceAndSky';
import { computeWholeLifePortfolioSummary } from '../engines/wholeLifeEngine';
import { useAppStore } from '../store/AppStore';
import type {
  JournalEntry,
  LayoutDensityId,
  OfflinePluginItem,
  SanctuaryRouteId,
} from '../types';

/* ==================== 1. INSIGHTS SCREEN (Native Radar | Matrix | Analytics | Themes | Backups) ==================== */
export const InsightsView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBackupHub: () => void;
  onOpenRewardStore?: () => void;
}> = ({ onNavigate, onOpenBackupHub, onOpenRewardStore }) => {
  const { state, setThemePersonalization } = useAppStore();
  const [subTab, setSubTab] = useState<'radar' | 'matrix' | 'analytics' | 'themes'>('radar');
  const today = todayStr();

  const prog = useMemo(() => computeProgression(state.ev), [state.ev]);
  const pace = useMemo(() => computeDailyPaceStatus(state, today), [state, today]);
  const window14 = addDays(today, -13);
  const blocks14 = useMemo(
    () => state.timeBlocks.filter((b) => b.date >= window14 && b.inTimeline),
    [state.timeBlocks, window14]
  );
  const plannedCount = blocks14.length;
  const completedCount = blocks14.filter((b) => b.completed).length;
  const executionRate = plannedCount === 0 ? 0 : Math.round((completedCount / plannedCount) * 100);
  const skyFit = useMemo(
    () => computeCircadianFitPct(blocks14, state.circadianConfig),
    [blocks14, state.circadianConfig]
  );

  const avgMood = useMemo(() => {
    const recent = state.jr.filter((j) => (j.folder ?? 'active') === 'active').slice(0, 7);
    if (recent.length === 0) return null;
    return Math.round((recent.reduce((s, j) => s + j.m, 0) / recent.length) * 10) / 10;
  }, [state.jr]);

  return (
    <div className="space-y-3">
      {/* Sub-tab bar matching Native InsightsScreen.kt */}
      <div className="grid grid-cols-4 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
        {(
          [
            { id: 'radar', label: 'Radar' },
            { id: 'matrix', label: 'Matrix' },
            { id: 'analytics', label: 'Execution' },
            { id: 'themes', label: 'Themes' },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSubTab(t.id)}
            className={`min-h-[44px] sm:min-h-[40px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold transition-colors ${
              subTab === t.id
                ? 'bg-[var(--surface)] text-[var(--text)] shadow-xs'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* KPI Ribbon */}
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--ember-text)]">
            {executionRate}%
          </p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">Block Follow-Through</p>
        </div>
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--text)]">{skyFit}%</p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">Sky Alignment</p>
        </div>
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--ok)]">Lv.{prog.level}</p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">{prog.totalXp} XP</p>
        </div>
        <button
          type="button"
          onClick={() => onOpenRewardStore?.()}
          className="cairn-card !p-3 text-center transition-colors hover:border-[var(--ember)]"
        >
          <p className="font-mono-num flex items-center justify-center gap-1 text-lg font-bold text-[var(--ember-text)]">
            <Coins className="h-4 w-4" />
            {state.coins}
          </p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">
            {pace.tierLabel} · Store
          </p>
        </button>
      </div>

      {subTab === 'radar' && (() => {
        const rankedGaps = [...state.connectedDomains]
          .map((d) => ({ domain: d, gap: d.baseline.targetScore - d.baseline.currentScore }))
          .sort((a, b) => b.gap - a.gap);
        const topOpportunities = rankedGaps.slice(0, 3);
        const strongest = [...state.connectedDomains]
          .sort((a, b) => b.baseline.currentScore - a.baseline.currentScore)
          .slice(0, 2);

        return (
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-[minmax(0,1.05fr)_minmax(0,0.95fr)]">
            <section className="cairn-card flex flex-col justify-between space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-display text-base font-semibold text-[var(--text)]">
                    Life balance wheel
                  </h3>
                  <p className="text-xs text-[var(--text-2)]">
                    {state.connectedDomains.length} domains · {avgMood === null ? 'No mood entries yet' : `Avg mood ${avgMood}/5`}
                  </p>
                </div>
              </div>
              <div className="flex flex-1 items-center justify-center py-2">
                <LifeWheelRadar domains={state.connectedDomains} />
              </div>
              <div className="flex flex-wrap gap-2 border-t border-[var(--line)] pt-3">
                <button
                  type="button"
                  onClick={() => onNavigate('reflect')}
                  className="inline-flex min-h-[44px] sm:min-h-[40px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                >
                  <BookMarked className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  Journal ({state.jr.filter((j) => (j.folder ?? 'active') === 'active').length})
                </button>
                <button
                  type="button"
                  onClick={() => onOpenRewardStore?.()}
                  className="inline-flex min-h-[36px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                >
                  <Coins className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  Rewards
                </button>
                <button
                  type="button"
                  onClick={onOpenBackupHub}
                  className="inline-flex min-h-[36px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                >
                  <Database className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  Backups
                </button>
              </div>
            </section>

            <div className="space-y-4">
              <section className="cairn-card space-y-3">
                <div>
                  <h3 className="font-display text-base font-semibold text-[var(--text)]">
                    Gentle areas to nurture
                  </h3>
                  <p className="text-xs text-[var(--text-2)]">
                    Widest gaps between where you are and where you’d love to grow.
                  </p>
                </div>
                <div className="space-y-2">
                  {topOpportunities.map(({ domain, gap }) => {
                    const pct = Math.max(8, Math.min(100, (domain.baseline.currentScore / Math.max(1, domain.baseline.targetScore)) * 100));
                    return (
                      <div
                        key={domain.id}
                        className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)]/60 p-3 space-y-1.5"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-semibold text-[var(--text)]">{domain.name}</span>
                          <span className="font-mono-num text-[11px] font-semibold text-[var(--ember-text)]">
                            {domain.baseline.currentScore}/{domain.baseline.targetScore}
                            {gap > 0 ? ` · +${gap} room` : ''}
                          </span>
                        </div>
                        <div className="h-1.5 overflow-hidden rounded-full bg-[var(--line)]">
                          <div className="h-full rounded-full bg-[var(--ember)]" style={{ width: `${pct}%` }} />
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>

              <section className="cairn-card space-y-2.5">
                <h3 className="font-display text-sm font-semibold text-[var(--text)]">
                  Steady strengths
                </h3>
                <div className="grid grid-cols-2 gap-2">
                  {strongest.map((d) => (
                    <div
                      key={d.id}
                      className="rounded-xl border p-3"
                      style={{
                        backgroundColor: 'var(--cat-body-soft)',
                        borderColor: 'var(--cat-body-border)',
                        color: 'var(--cat-body-ink)',
                      }}
                    >
                      <p className="truncate text-xs font-semibold">{d.name}</p>
                      <p className="font-mono-num mt-0.5 text-lg font-semibold">
                        {d.baseline.currentScore}<span className="text-xs opacity-70">/10</span>
                      </p>
                    </div>
                  ))}
                </div>
              </section>
            </div>
          </div>
        );
      })()}

      {subTab === 'matrix' && (
        <section className="cairn-card space-y-3">
          <div>
            <h3 className="font-display text-base font-semibold text-[var(--text)]">
              14-week consistency
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Every tiny check-in leaves a warm stone on the trail.
            </p>
          </div>
          <ActivityHeatmap14w events={state.ev} />
        </section>
      )}

      {subTab === 'analytics' && (
        <section className="cairn-card space-y-3.5">
          <div>
            <h3 className="font-display text-base font-semibold text-[var(--text)]">
              Planned vs completed (14d)
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              {completedCount} of {plannedCount} scheduled blocks completed · Sky fit {skyFit}%
            </p>
          </div>
          <div className="space-y-3">
            {(['deep-work', 'health', 'learning', 'systems', 'rest'] as const).map((cat) => {
              const catBlocks = blocks14.filter((b) => b.category === cat);
              const catDone = catBlocks.filter((b) => b.completed).length;
              const pct = catBlocks.length === 0 ? 0 : Math.round((catDone / catBlocks.length) * 100);
              const meta = categoryMeta(cat);
              return (
                <div key={cat} className="space-y-1.5">
                  <div className="flex justify-between text-xs">
                    <span className="flex items-center gap-2 font-medium text-[var(--text)]">
                      <span
                        className="h-2.5 w-2.5 rounded-[3px]"
                        style={{ backgroundColor: meta.colorVar }}
                        aria-hidden="true"
                      />
                      {meta.shortLabel}
                    </span>
                    <span className="font-mono-num text-[var(--text-2)]">
                      {catDone}/{catBlocks.length} ({pct}%)
                    </span>
                  </div>
                  <div className="h-2 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                    <div
                      className="h-full rounded-full transition-[width] duration-300"
                      style={{ width: `${pct}%`, backgroundColor: meta.colorVar }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
          {(() => {
            const wl = computeWholeLifePortfolioSummary(state, Date.now());
            return (
              <div className="cairn-sunken mt-2 flex flex-wrap items-center justify-between gap-3 p-3">
                <div className="min-w-0 space-y-0.5">
                  <div className="flex items-center gap-1.5">
                    <Sparkles className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    <span className="text-xs font-semibold text-[var(--text)]">
                      Whole-Life 16-Domain Evidence ({wl.avgEvidenceIndexPct}% Avg)
                    </span>
                  </div>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    {wl.completedLessonsCount}/{wl.totalLessonsCount} lessons · {wl.masteredExercisesCount}/16 checks · Evidence-backed: {wl.evidenceBackedDomainsCount}/16 · Strongest:{' '}
                    {wl.strongestDomain?.domain.shortTitle ?? 'None yet'} · Focus: {wl.bottleneckDomain?.domain.shortTitle ?? '—'}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('learn')}
                  className="min-h-[34px] shrink-0 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  Explore 16 Domains
                </button>
              </div>
            );
          })()}
          <CompetenceRhythmCard today={today} />
          {(() => {
            const mp = sanitizeMoneyPillarState(state.moneyPillar);
            const summary = buildMoneyOverviewSummary(state, todayStr());
            const primary = summary.currencySummaries.find((s) => s.currencyCode === summary.primaryCurrency);
            return (
              <div className="cairn-sunken mt-2 flex flex-wrap items-center justify-between gap-3 p-3">
                <div className="min-w-0 space-y-0.5">
                  <div className="flex items-center gap-1.5">
                    <Landmark className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    <span className="text-xs font-semibold text-[var(--text)]">
                      Weekly Money & Venture Check-In
                    </span>
                  </div>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    Cash:{' '}
                    {primary
                      ? formatMinor(primary.liquidCashMinor, primary.currencyCode, mp.privacyMasked, true)
                      : summary.primaryCurrency}{' '}
                    · {summary.activeVenturesCount}/{summary.maxActiveVentures} active ventures ·{' '}
                    {summary.lessonsCompletedCount}/{summary.totalLessonsCount} lessons
                  </p>
                  <p className="text-[11px] text-[var(--text-2)]">{summary.nextSuggestedAction}</p>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('money')}
                  className="min-h-[34px] shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Open Money Pillar
                </button>
              </div>
            );
          })()}
        </section>
      )}

      {subTab === 'themes' && (
        <section className="cairn-card space-y-3">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Quick Theme & Density Studio
          </h3>
          <div className="grid grid-cols-2 gap-1.5">
            {(
              [
                { id: 'ink_ember_default', label: 'Ink & Ember' },
                { id: 'editorial_paper', label: 'Editorial Paper' },
                { id: 'nordic_slate', label: 'Nordic Slate' },
                { id: 'solaris_warmth', label: 'Solaris Warmth' },
                { id: 'compact_grid', label: 'Compact Grid' },
              ] as const
            ).map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => setThemePersonalization({ presetId: p.id })}
                className={`min-h-[38px] rounded-[var(--radius-ctrl)] border px-2.5 text-left text-xs font-semibold ${
                  state.themePersonalization.presetId === p.id
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};

/* ==================== 2. REFLECT & JOURNAL SCREEN ==================== */
export const ReflectView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBreathPacer: () => void;
}> = ({ onNavigate, onOpenBreathPacer }) => {
  const { state, saveJournalEntry, updateJournalEntryFolder } = useAppStore();
  const [entryType, setEntryType] = useState<JournalEntry['type']>('daily_reflection');
  const [mood, setMood] = useState(4);
  const [emotion, setEmotion] = useState<string>('Calm');
  const [text, setText] = useState('');
  const [thoughtAuto, setThoughtAuto] = useState('');
  const [thoughtBalanced, setThoughtBalanced] = useState('');
  const [reflectError, setReflectError] = useState<string | null>(null);
  const [folderFilter, setFolderFilter] = useState<'active' | 'archived' | 'trash'>('active');
  const [searchQuery, setSearchQuery] = useState('');

  const PROMPTS: Record<JournalEntry['type'], string[]> = {
    daily_reflection: [
      'What felt unexpectedly calm or effortless today?',
      'What is one small win I want to remember this week?',
    ],
    cbt_reframe: [
      'What would I gently say to a close friend holding this thought?',
    ],
    stoic_evening: [
      'Where did I keep my steadiness? What can I handle more lightly tomorrow?',
      'What remained outside my control today that I can set down tonight?',
    ],
    gratitude: [
      'Name one ordinary moment, place, or person that warmed today.',
      'What comfort or ability did I rely on today without noticing?',
    ],
  };

  const MOOD_LABELS: Record<number, string> = {
    1: 'Heavy',
    2: 'Low',
    3: 'Steady',
    4: 'Warm',
    5: 'Bright',
  };

  const combinedText = entryType === 'cbt_reframe' ? thoughtAuto : text;
  const distortions = useMemo(() => detectCognitiveDistortions(combinedText), [combinedText]);
  const wordCount = useMemo(
    () => (combinedText.trim() ? combinedText.trim().split(/\s+/).length : 0),
    [combinedText]
  );

  const submit = () => {
    const res = buildJournalSubmission({ entryType, text, thoughtAuto, thoughtBalanced });
    if (!res.ok) {
      setReflectError(res.error);
      return;
    }
    setReflectError(null);
    saveJournalEntry({
      d: todayStr(),
      m: mood,
      emotionLabels: [emotion],
      type: entryType,
      t: res.content,
      tags: [entryType, ...distortions.map((d) => d.id)],
      linkedEntityLabels: [],
      folder: 'active',
    });
    setText('');
    setThoughtAuto('');
    setThoughtBalanced('');
  };

  const visibleEntries = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return state.jr.filter((e) => {
      if ((e.folder ?? 'active') !== folderFilter) return false;
      if (!q) return true;
      return `${e.t} ${e.emotionLabels?.join(' ') ?? ''} ${e.type}`.toLowerCase().includes(q);
    });
  }, [state.jr, folderFilter, searchQuery]);

  const handlePullTodaySummary = () => {
    const today = todayStr();
    const doneBlocks = state.timeBlocks.filter((b) => b.date === today && b.completed);
    const todayEvents = state.ev.filter((e) => e.d === today);
    const counts: Record<string, number> = {};
    for (const ev of todayEvents) counts[ev.n] = (counts[ev.n] ?? 0) + ev.c;
    const doneHabits = state.nodes.filter(
      (n) => n.nature === 'habit' && !n.archived && (counts[n.id] ?? 0) >= n.g
    );
    const cleanGoals = state.antiGoals.filter((ag) => ag.lastCleanDate === today);

    const lines: string[] = [`Today's gentle check-in (${today}):`];
    if (doneBlocks.length > 0) {
      lines.push(`Completed blocks: ${doneBlocks.map((b) => b.title).join(', ')}`);
    } else {
      lines.push('Completed blocks: none logged yet');
    }
    if (doneHabits.length > 0) {
      lines.push(`Daily anchors kept: ${doneHabits.map((h) => h.n).join(', ')}`);
    }
    if (cleanGoals.length > 0) {
      lines.push(
        `Boundaries protected: ${cleanGoals
          .map((ag) => `${ag.name} (${ag.cleanStreakDays}d)`)
          .join(', ')}`
      );
    }
    const block = lines.join('\n');
    setEntryType((prev) => (prev === 'cbt_reframe' ? 'daily_reflection' : prev));
    setText((prev) => (prev.trim() ? `${prev.trim()}\n\n${block}\n` : `${block}\n`));
  };

  const activePrompts = PROMPTS[entryType] ?? [];

  return (
    <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-[minmax(0,1.08fr)_minmax(0,0.92fr)]">
      <section className="cairn-card space-y-4">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="font-display text-xl font-semibold text-[var(--text)]">
              Quiet writing desk
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              {new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })} · Private & offline
            </p>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={onOpenBreathPacer}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-[11px] font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
            >
              Breath reset
            </button>
            <button
              type="button"
              onClick={() => onNavigate('urge')}
              className="rounded-[var(--radius-ctrl)] border px-2.5 py-1.5 text-[11px] font-semibold"
              style={{
                backgroundColor: 'var(--cat-work-soft)',
                borderColor: 'var(--cat-work-border)',
                color: 'var(--cat-work-ink)',
              }}
            >
              Urge surf
            </button>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4">
          {(
            [
              { id: 'daily_reflection', label: 'Daily note' },
              { id: 'cbt_reframe', label: 'Reframe' },
              { id: 'stoic_evening', label: 'Evening exam' },
              { id: 'gratitude', label: 'Gratitude' },
            ] as const
          ).map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => {
                setEntryType(t.id);
                setReflectError(null);
              }}
              className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-2 text-xs font-semibold transition-colors ${
                entryType === t.id
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        {/* Clickable Prompt Spark + Pull Today's Summary */}
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={handlePullTodaySummary}
            className="inline-flex min-h-[32px] items-center gap-1.5 rounded-lg border border-[var(--ember)]/45 bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)] transition-opacity hover:opacity-90"
          >
            <Sparkles className="h-3 w-3" /> Pull today&apos;s summary
          </button>
          {entryType !== 'cbt_reframe' &&
            activePrompts.map((p) => (
              <button
                key={p}
                type="button"
                onClick={() => setText((prev) => (prev.trim() ? `${prev}\n\n${p}\n` : `${p}\n`))}
                className="rounded-lg border border-dashed border-[var(--line-strong)] bg-[var(--surface-sunken)]/50 px-2.5 py-1.5 text-left text-[11px] text-[var(--text-2)] transition-colors hover:border-[var(--ember)] hover:text-[var(--text)]"
              >
                “{p}”
              </button>
            ))}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[var(--surface-sunken)]/75 px-3 py-2.5 text-xs">
          <span className="font-medium text-[var(--text-2)]">
            Mood: <strong className="text-[var(--text)]">{MOOD_LABELS[mood]}</strong>
          </span>
          <div className="flex gap-1.5">
            {[1, 2, 3, 4, 5].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setMood(m)}
                aria-label={`Mood ${m} - ${MOOD_LABELS[m]}`}
                className={`h-8 w-8 rounded-lg font-mono-num text-xs font-semibold transition-colors ${
                  mood === m
                    ? 'bg-[var(--ember)] text-[var(--on-ember)] shadow-xs'
                    : 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {m}
              </button>
            ))}
          </div>
        </div>

        {/* Affect Labeling Strip */}
        <div className="space-y-1.5">
          <span className="text-[11px] font-medium text-[var(--text-2)]">Name the feeling</span>
          <div className="flex flex-wrap gap-1.5">
            {LIEBERMAN_AFFECT_EMOTIONS.map((emo) => (
              <button
                key={emo}
                type="button"
                onClick={() => setEmotion(emo)}
                className={`rounded-lg border px-2.5 py-1 text-[11px] font-medium transition-colors ${
                  emotion === emo
                    ? 'border-[var(--cat-learn-border)] bg-[var(--cat-learn-soft)] text-[var(--cat-learn-ink)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {emo}
              </button>
            ))}
          </div>
        </div>

        {entryType === 'cbt_reframe' ? (
          <div className="space-y-2">
            <input
              type="text"
              value={thoughtAuto}
              onChange={(e) => {
                setThoughtAuto(e.target.value);
                if (reflectError) setReflectError(null);
              }}
              placeholder="Unhelpful thought (e.g., I always fail whenever...)..."
              className="min-h-[42px] w-full rounded-xl border border-[var(--line-strong)] bg-[var(--surface-sunken)]/55 px-3 text-xs"
            />
            <input
              type="text"
              value={thoughtBalanced}
              onChange={(e) => {
                setThoughtBalanced(e.target.value);
                if (reflectError) setReflectError(null);
              }}
              placeholder="Evidence-based balanced perspective..."
              className="min-h-[42px] w-full rounded-xl border border-[var(--line-strong)] bg-[var(--surface-sunken)]/55 px-3 text-xs"
            />
          </div>
        ) : (
          <div className="space-y-1">
            <textarea
              value={text}
              onChange={(e) => {
                setText(e.target.value);
                if (reflectError) setReflectError(null);
              }}
              rows={5}
              placeholder="Write softly and honestly..."
              className="w-full rounded-xl border border-[var(--line-strong)] bg-[var(--surface-sunken)]/55 p-3.5 text-sm leading-relaxed text-[var(--text)] placeholder:text-[var(--text-3)]"
            />
            <div className="flex justify-end">
              <span className="font-mono-num text-[11px] text-[var(--text-3)]">
                {wordCount} {wordCount === 1 ? 'word' : 'words'}
              </span>
            </div>
          </div>
        )}

        {/* Live Beck 8 Cognitive Distortion Check */}
        {distortions.length > 0 && (
          <div className="cairn-sunken space-y-1.5 border-[var(--warn)]/40 p-3 text-xs">
            <p className="flex items-center gap-1.5 font-semibold text-[var(--warn)]">
              <Sparkles className="h-3.5 w-3.5" /> Gentle thought check
            </p>
            {distortions.map((d) => (
              <div key={d.id} className="space-y-0.5 text-[11px]">
                <p className="font-semibold text-[var(--text)]">
                  {d.name} (&ldquo;{d.matchedPhrase}&rdquo;)
                </p>
                <p className="text-[var(--text-2)]">{d.socraticReframe}</p>
              </div>
            ))}
          </div>
        )}

        {reflectError && (
          <p
            role="alert"
            className="rounded-lg border border-[var(--danger)]/40 bg-[var(--danger-soft)] px-3 py-2 text-xs font-medium text-[var(--danger)]"
          >
            {reflectError}
          </p>
        )}

        <button
          type="button"
          onClick={submit}
          className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)] shadow-xs transition-opacity hover:opacity-95"
        >
          Save reflection (+15 XP)
        </button>
      </section>

      <section className="space-y-3">
        <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {(['active', 'archived', 'trash'] as const).map((f) => (
            <button
              key={f}
              type="button"
              onClick={() => setFolderFilter(f)}
              className={`min-h-[34px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold capitalize transition-colors ${
                folderFilter === f ? 'bg-[var(--surface)] text-[var(--text)] shadow-xs' : 'text-[var(--text-2)]'
              }`}
            >
              {f} ({state.jr.filter((e) => (e.folder ?? 'active') === f).length})
            </button>
          ))}
        </div>

        <input
          type="search"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Search past reflections or emotions..."
          className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs"
        />

        {visibleEntries.length === 0 ? (
          <div className="cairn-card py-10 text-center">
            <p className="font-display text-sm font-semibold text-[var(--text)]">
              Quiet page waiting
            </p>
            <p className="mt-1 text-xs text-[var(--text-2)]">
              {searchQuery ? 'No entries match your search.' : `No reflections in ${folderFilter} yet.`}
            </p>
          </div>
        ) : (
          visibleEntries.map((entry) => (
            <article key={entry.id} className="cairn-card cairn-card-interactive space-y-2">
              <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
                <div className="flex flex-wrap items-center gap-1.5">
                  <span className="font-mono-num font-medium">{entry.d}</span>
                  <span aria-hidden="true">·</span>
                  <span className="capitalize">{entry.type.replace('_', ' ')}</span>
                  {entry.emotionLabels?.[0] && (
                    <>
                      <span aria-hidden="true">·</span>
                      <span
                        className="rounded px-1.5 py-0.5 text-[10px] font-semibold"
                        style={{
                          backgroundColor: 'var(--cat-learn-soft)',
                          color: 'var(--cat-learn-ink)',
                        }}
                      >
                        {entry.emotionLabels[0]}
                      </span>
                    </>
                  )}
                </div>
                <div className="flex items-center gap-1.5">
                  <span className="font-mono-num text-[11px] font-medium">
                    {MOOD_LABELS[entry.m] ?? `${entry.m}/5`}
                  </span>
                  {folderFilter !== 'archived' && (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'archived')}
                      aria-label="Archive entry"
                      className="p-1 text-[var(--text-3)] hover:text-[var(--text)]"
                    >
                      <Archive className="h-3.5 w-3.5" />
                    </button>
                  )}
                  {folderFilter !== 'trash' ? (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'trash')}
                      aria-label="Move entry to trash"
                      className="p-1 text-[var(--text-3)] hover:text-[var(--danger)]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'active')}
                      className="text-[11px] font-semibold text-[var(--ember-text)]"
                    >
                      Restore
                    </button>
                  )}
                </div>
              </div>
              <p className="whitespace-pre-wrap text-sm leading-relaxed text-[var(--text)]">{entry.t}</p>
            </article>
          ))
        )}
      </section>
    </div>
  );
};

/* ==================== 3. URGE SURFING & ANTI-GOALS SCREEN ==================== */
export const UrgeView: React.FC<{ onOpenBreathPacer: () => void }> = ({ onOpenBreathPacer }) => {
  const { state, logUrgeWave, addAntiGoal, logAntiGoalCleanDay, logAntiGoalSlip } = useAppStore();
  const [secondsLeft, setSecondsLeft] = useState(600);
  const [running, setRunning] = useState(false);
  const [trigger, setTrigger] = useState('Late Evening Screen Trigger');
  const [pre, setPre] = useState(7);
  const [post, setPost] = useState(3);
  const [strategy, setStrategy] = useState('Box Breathing & Cold Water');
  const [agTitle, setAgTitle] = useState('');
  const [agReplacement, setAgReplacement] = useState('');
  const [agError, setAgError] = useState<string | null>(null);
  const [confirmResetId, setConfirmResetId] = useState<string | null>(null);
  const today = todayStr();

  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => {
      setSecondsLeft((s) => (s <= 1 ? 0 : s - 1));
    }, 1000);
    return () => clearInterval(id);
  }, [running]);

  useEffect(() => {
    if (running && secondsLeft === 0) setRunning(false);
  }, [running, secondsLeft]);

  return (
    <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
      <div className="space-y-3">
        <section className="cairn-card space-y-3 text-center">
          <div className="flex items-center justify-between text-left">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Urge Surfing Wave Timer
            </h3>
            <button
              type="button"
              onClick={onOpenBreathPacer}
              className="inline-flex items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
            >
              <Wind className="h-3.5 w-3.5" /> Breath Pacer
            </button>
          </div>

          <UrgeWaveCanvas secondsLeft={secondsLeft} running={running} />

          <p className="font-mono-num text-3xl font-bold text-[var(--ember-text)]">
            {Math.floor(secondsLeft / 60)}:{String(secondsLeft % 60).padStart(2, '0')}
          </p>

          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => setRunning((r) => !r)}
              className="min-h-[42px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              {running ? 'Pause Wave' : 'Ride 10m Wave'}
            </button>
            <button
              type="button"
              onClick={() => {
                setRunning(false);
                setSecondsLeft(600);
              }}
              className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
            >
              Reset 10:00
            </button>
          </div>
        </section>

        <section className="cairn-card space-y-2.5">
          <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Log Completed Wave
          </h4>
          <input
            type="text"
            value={trigger}
            onChange={(e) => setTrigger(e.target.value)}
            placeholder="Trigger..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={strategy}
            onChange={(e) => setStrategy(e.target.value)}
            placeholder="Calming strategy..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <div className="grid grid-cols-2 gap-3 text-xs">
            <label className="space-y-1">
              <span>Pre intensity: {pre}/10</span>
              <input
                type="range"
                min={1}
                max={10}
                value={pre}
                onChange={(e) => setPre(Number(e.target.value))}
                className="w-full accent-[var(--danger)]"
              />
            </label>
            <label className="space-y-1">
              <span>Post intensity: {post}/10</span>
              <input
                type="range"
                min={1}
                max={10}
                value={post}
                onChange={(e) => setPost(Number(e.target.value))}
                className="w-full accent-[var(--ok)]"
              />
            </label>
          </div>
          <button
            type="button"
            onClick={() => logUrgeWave(trigger, pre, post, strategy)}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            Log Surfed Wave (+15 XP)
          </button>
          {state.urges.length > 0 && (
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              Logged waves: {state.urges.length} · Latest drop {state.urges[0].preIntensity} →{' '}
              {state.urges[0].postIntensity}
            </p>
          )}
        </section>
      </div>

      {/* Anti-Goals & Replacement Guardrails */}
      <div className="space-y-3">
        <section className="cairn-card space-y-3">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Anti-Goals & Protective Boundaries
          </h3>
          {state.antiGoals.map((ag) => {
            const cleanToday = ag.lastCleanDate === today;
            return (
              <div key={ag.id} className="cairn-sunken space-y-2 p-3 text-xs">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-semibold text-[var(--text)]">{ag.name}</p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Trigger: {ag.triggerCue} · Replace with: {ag.replacementAction}
                    </p>
                  </div>
                  <span className="font-mono-num font-bold text-[var(--ember-text)]">
                    {ag.cleanStreakDays}d clean
                  </span>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    aria-label={cleanToday ? `Clean day logged for ${ag.name}` : `Mark clean today for ${ag.name} (+15 XP)`}
                    onClick={() => logAntiGoalCleanDay(ag.id)}
                    className={`min-h-[44px] sm:min-h-[40px] flex-1 rounded-[var(--radius-ctrl)] text-xs font-semibold ${
                      cleanToday
                        ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                        : 'bg-[var(--primary)] text-[var(--on-primary)]'
                    }`}
                  >
                    {cleanToday ? 'Clean Day Logged ✓' : 'Mark Clean Today (+15 XP)'}
                  </button>
                  <button
                    type="button"
                    aria-label={`Reset streak gently for ${ag.name}`}
                    onClick={() => setConfirmResetId(confirmResetId === ag.id ? null : ag.id)}
                    className="min-h-[44px] sm:min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs text-[var(--text-2)]"
                  >
                    Reset Gently
                  </button>
                </div>
                {confirmResetId === ag.id && (
                  <div
                    role="alert"
                    className="space-y-2 rounded-[var(--radius-ctrl)] border border-[var(--warn)]/40 bg-[var(--surface)] p-2.5 text-xs"
                  >
                    <p className="text-[var(--text)]">
                      Reset clean streak for <strong>{ag.name}</strong> from {ag.cleanStreakDays}d?
                    </p>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          logAntiGoalSlip(ag.id);
                          setConfirmResetId(null);
                        }}
                        className="min-h-[38px] flex-1 rounded-[var(--radius-ctrl)] bg-[var(--danger)] px-3 text-xs font-semibold text-white"
                      >
                        Confirm Reset
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmResetId(null)}
                        className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-3 text-xs font-semibold text-[var(--text)]"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })}

          <div className="space-y-2 border-t border-[var(--line)] pt-2.5">
            <p className="text-xs font-semibold text-[var(--text-2)]">Add Anti-Goal Boundary</p>
            <input
              type="text"
              value={agTitle}
              onChange={(e) => {
                setAgTitle(e.target.value);
                if (agError) setAgError(null);
              }}
              placeholder="Boundary (e.g., No screens after 22:30)..."
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={agReplacement}
              onChange={(e) => setAgReplacement(e.target.value)}
              placeholder="Instead I will..."
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            {agError && (
              <p role="alert" className="text-xs font-medium text-[var(--danger)]">
                {agError}
              </p>
            )}
            <button
              type="button"
              onClick={() => {
                if (!agTitle.trim()) {
                  setAgError('Enter a boundary title before adding.');
                  return;
                }
                setAgError(null);
                addAntiGoal({
                  name: agTitle.trim(),
                  category: 'focus',
                  triggerCue: 'Evening transition',
                  replacementAction: agReplacement.trim() || '5m box breathing & book',
                });
                setAgTitle('');
                setAgReplacement('');
              }}
              className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Add Anti-Goal
            </button>
          </div>
        </section>
      </div>
    </div>
  );
};

/* ==================== 4. ALARMS, QUIET HOURS & REMINDERS SCREEN ==================== */
export const RemindersView: React.FC = () => {
  const { state, toggleReminder, addReminder, updateQuietHours } = useAppStore();
  const [subTab, setSubTab] = useState<'schedules' | 'quiet' | 'health'>('schedules');
  const [title, setTitle] = useState('');
  const [time, setTime] = useState('09:00');
  const [hardAlarm, setHardAlarm] = useState(false);
  const [reminderError, setReminderError] = useState<string | null>(null);

  return (
    <div className="space-y-3">
      <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
        <button
          type="button"
          onClick={() => setSubTab('schedules')}
          className={`min-h-[44px] sm:min-h-[40px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'schedules' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Schedules ({state.reminders.length})
        </button>
        <button
          type="button"
          onClick={() => setSubTab('quiet')}
          className={`min-h-[44px] sm:min-h-[40px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'quiet' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Quiet Hours
        </button>
        <button
          type="button"
          onClick={() => setSubTab('health')}
          className={`min-h-[44px] sm:min-h-[40px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'health' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Reliability
        </button>
      </div>

      {subTab === 'schedules' ? (
        <div className="space-y-3">
          {state.reminders.map((rem) => (
            <section key={rem.id} className="cairn-card flex items-center justify-between gap-2">
              <div>
                <p className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
                  {rem.time} {rem.hardAlarm ? '· Exact Alarm' : '· Gentle Cue'}
                </p>
                <p className="text-sm font-semibold text-[var(--text)]">{rem.title}</p>
              </div>
              <button
                type="button"
                aria-label={`${rem.enabled ? 'Mute' : 'Activate'} reminder ${rem.title}`}
                onClick={() => toggleReminder(rem.id)}
                className={`min-h-[44px] sm:min-h-[40px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                  rem.enabled
                    ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
                }`}
              >
                {rem.enabled ? 'Active' : 'Muted'}
              </button>
            </section>
          ))}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Add Alarm or Reminder
            </h4>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Reminder label..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="time"
                value={time}
                onChange={(e) => setTime(e.target.value)}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
              <input
                type="checkbox"
                checked={hardAlarm}
                onChange={(e) => setHardAlarm(e.target.checked)}
              />
              Full-screen exact alarm priority
            </label>
            {reminderError && (
              <p
                role="alert"
                className="rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] px-2.5 py-1.5 text-xs font-medium text-[var(--danger)]"
              >
                {reminderError}
              </p>
            )}
            <button
              type="button"
              onClick={() => {
                if (!title.trim()) {
                  setReminderError('Enter a reminder label before scheduling.');
                  return;
                }
                const checked = normalizeReminderTime(time);
                if (!checked.ok) {
                  setReminderError(checked.error);
                  return;
                }
                setReminderError(null);
                if (addReminder(title, checked.time, 'general', hardAlarm)) {
                  setTitle('');
                }
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Schedule Reminder
            </button>
          </section>
        </div>
      ) : subTab === 'quiet' ? (
        <section className="cairn-card space-y-3">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold">Quiet Hours & Channel Rules</h3>
              <p className="text-xs text-[var(--text-2)]">Protect wind-down and deep sleep transitions</p>
            </div>
            <button
              type="button"
              onClick={() => updateQuietHours({ enabled: !state.quietHours.enabled })}
              className={`rounded-[var(--radius-ctrl)] px-3 py-1.5 text-xs font-semibold ${
                state.quietHours.enabled
                  ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
              }`}
            >
              {state.quietHours.enabled ? 'Enabled' : 'Disabled'}
            </button>
          </div>
          <div className="grid grid-cols-2 gap-2 text-xs">
            <label className="space-y-1">
              <span className="font-semibold text-[var(--text-2)]">Start Time</span>
              <input
                type="time"
                value={state.quietHours.startTime}
                onChange={(e) => updateQuietHours({ startTime: e.target.value })}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs"
              />
            </label>
            <label className="space-y-1">
              <span className="font-semibold text-[var(--text-2)]">End Time</span>
              <input
                type="time"
                value={state.quietHours.endTime}
                onChange={(e) => updateQuietHours({ endTime: e.target.value })}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs"
              />
            </label>
          </div>
          <div className="grid grid-cols-2 gap-2 pt-1">
            {(
              [
                { key: 'routines', label: 'Routine alerts' },
                { key: 'targets', label: 'Target nudges' },
                { key: 'relationships', label: 'Check-in reminders' },
                { key: 'screenCurfew', label: 'Screen curfew' },
                { key: 'caffeineCutoff', label: 'Caffeine cutoff' },
                { key: 'learning', label: 'Recall reviews' },
              ] as const
            ).map((ch) => (
              <label key={ch.key} className="cairn-sunken flex items-center justify-between px-3 py-2 text-xs">
                <span className="font-semibold">{ch.label}</span>
                <input
                  type="checkbox"
                  checked={state.quietHours.channels[ch.key]}
                  onChange={(e) =>
                    updateQuietHours({
                      channels: { ...state.quietHours.channels, [ch.key]: e.target.checked },
                    })
                  }
                />
              </label>
            ))}
          </div>
        </section>
      ) : (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Alarm &amp; Reminder Reliability</h3>
          <CairnStatusBanner
            tone="info"
            title="Browser preview cannot ring exact alarms"
            message="Schedules shown here are saved locally as a preview. Exact alarm permissions, battery exemptions, lock-screen delivery, and boot recovery run only on the Android app."
          />
          {[
            { label: 'Scheduled State (localStorage preview)', status: `${state.reminders.filter((r) => r.enabled).length} active`, tone: 'text-[var(--text)]' },
            { label: 'Exact Alarm Permission (SCHEDULE_EXACT_ALARM)', status: 'Android only', tone: 'text-[var(--text-2)]' },
            { label: 'OEM Battery Optimization Exemption', status: 'Android only', tone: 'text-[var(--text-2)]' },
            { label: 'Notification Channel Delivery & Sound', status: 'Unavailable in browser', tone: 'text-[var(--text-2)]' },
            { label: 'Boot Reschedule Recovery', status: 'Android only', tone: 'text-[var(--text-2)]' },
          ].map((chk) => (
            <div key={chk.label} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-xs">
              <span>{chk.label}</span>
              <span className={`font-mono-num text-[11px] font-semibold ${chk.tone}`}>{chk.status}</span>
            </div>
          ))}
        </section>
      )}
    </div>
  );
};

/* ==================== 5. SETTINGS SCREEN (Native 2x3 6-Tab Navigation Grid) ==================== */
export const SettingsView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBackupHub: () => void;
}> = ({ onNavigate, onOpenBackupHub }) => {
  const { state, setThemePersonalization, updateProfileSettings, toggleMvdMode } = useAppStore();
  const [subTab, setSubTab] = useState<'profile' | 'resilience' | 'appearance' | 'notifications' | 'data' | 'about'>('appearance');
  const [nameDraft, setNameDraft] = useState(state.profileName);
  const [statementDraft, setStatementDraft] = useState(state.coreStatement);
  const [profileFeedback, setProfileFeedback] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);

  useEffect(() => {
    setNameDraft(state.profileName);
    setStatementDraft(state.coreStatement);
  }, [state.profileName, state.coreStatement]);

  const tabs: Array<{ id: typeof subTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'profile', label: 'Profile', icon: User },
    { id: 'resilience', label: 'Resilience', icon: Shield },
    { id: 'appearance', label: 'Appearance', icon: Palette },
    { id: 'notifications', label: 'Alarms', icon: Bell },
    { id: 'data', label: 'Data & Privacy', icon: Database },
    { id: 'about', label: 'About', icon: Info },
  ];

  return (
    <div className="space-y-3">
      {/* Native 2x3 Tab Grid */}
      <div className="cairn-sunken grid grid-cols-3 gap-1.5 p-1.5">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const active = subTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setSubTab(tab.id)}
              className={`flex min-h-[42px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] px-2 text-[11px] font-semibold ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Icon className="h-3.5 w-3.5 shrink-0" />
              <span className="truncate">{tab.label}</span>
            </button>
          );
        })}
      </div>

      {subTab === 'appearance' && (
        <section className="cairn-card space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold">Theme Presets & Density</h3>
            <button
              type="button"
              onClick={() =>
                setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
              }
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-1.5 text-xs font-semibold"
            >
              {state.themePersonalization.isDarkMode ? 'Switch to Light' : 'Switch to Dark'}
            </button>
          </div>
          <div className="grid grid-cols-1 gap-1.5">
            {(
              [
                { id: 'ink_ember_default', label: 'Ink & Ember (Default)', desc: 'Crisp warm paper & restrained ember focus' },
                { id: 'editorial_paper', label: 'Editorial Paper', desc: 'Serif display headings & warm ivory ink' },
                { id: 'nordic_slate', label: 'Nordic Slate', desc: 'Cool slate neutral & glacier blue focus' },
                { id: 'solaris_warmth', label: 'Solaris Warmth', desc: 'Golden parchment & amber focus accent' },
                { id: 'compact_grid', label: 'Compact Grid', desc: 'Tighter geometry for high-density planning' },
              ] as const
            ).map((preset) => (
              <button
                key={preset.id}
                type="button"
                onClick={() => setThemePersonalization({ presetId: preset.id })}
                className={`rounded-[var(--radius-ctrl)] border p-2.5 text-left ${
                  state.themePersonalization.presetId === preset.id
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                <p className="text-xs font-bold text-[var(--text)]">{preset.label}</p>
                <p className="text-[11px] text-[var(--text-2)]">{preset.desc}</p>
              </button>
            ))}
          </div>

          <div className="grid grid-cols-3 gap-1.5 pt-1">
            {(['compact', 'comfortable', 'spacious'] as LayoutDensityId[]).map((d) => (
              <button
                key={d}
                type="button"
                onClick={() => setThemePersonalization({ density: d })}
                className={`min-h-[38px] rounded-[var(--radius-ctrl)] border text-xs font-semibold capitalize ${
                  state.themePersonalization.density === d
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                {d}
              </button>
            ))}
          </div>
        </section>
      )}

      {subTab === 'profile' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Identity Compass</h3>
          <input
            type="text"
            value={nameDraft}
            onChange={(e) => {
              setNameDraft(e.target.value);
              if (profileFeedback) setProfileFeedback(null);
            }}
            placeholder="Your name..."
            className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
          />
          <textarea
            value={statementDraft}
            onChange={(e) => {
              setStatementDraft(e.target.value);
              if (profileFeedback) setProfileFeedback(null);
            }}
            rows={2}
            placeholder="Core personal motto..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
          {profileFeedback && (
            <p
              role={profileFeedback.kind === 'err' ? 'alert' : 'status'}
              className={`text-xs font-medium ${profileFeedback.kind === 'err' ? 'text-[var(--danger)]' : 'text-[var(--ok)]'}`}
            >
              {profileFeedback.text}
            </p>
          )}
          <button
            type="button"
            onClick={() => {
              if (!nameDraft.trim()) {
                setProfileFeedback({ kind: 'err', text: 'Enter a display name before saving.' });
                return;
              }
              updateProfileSettings({ profileName: nameDraft.trim(), coreStatement: statementDraft.trim() });
              setProfileFeedback({ kind: 'ok', text: 'Profile saved locally.' });
            }}
            className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Save Profile
          </button>
        </section>
      )}

      {subTab === 'resilience' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Resilience & Capacity Protection</h3>
          <p className="text-xs text-[var(--text-2)]">
            Minimum Viable Day strips your schedule and daily habits down to non-negotiable essentials without breaking consistency.
          </p>
          <button
            type="button"
            onClick={toggleMvdMode}
            className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            {state.mvdModeEnabled ? 'Restore Full Scope' : 'Activate Minimum Viable Day'}
          </button>
          <button
            type="button"
            onClick={() => onNavigate('plugins')}
            className="flex min-h-[40px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
          >
            <Puzzle className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Manage Offline Plugins ({state.plugins.length})
          </button>
        </section>
      )}

      {subTab === 'notifications' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Alarm &amp; Notification Routing</h3>
          <p className="text-xs text-[var(--text-2)]">
            Open Alarms &amp; Reminders to inspect schedules, quiet hours, and browser vs Android reliability status.
          </p>
          <button
            type="button"
            onClick={() => onNavigate('reminders')}
            className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Open Alarms &amp; Reliability
          </button>
        </section>
      )}

      {subTab === 'data' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Data Portability &amp; Privacy</h3>
          <p className="text-xs text-[var(--text-2)]">
            Browser localStorage storage with exportable plain JSON backups. Android Keystore encryption applies on the native Android app.
          </p>
          <button
            type="button"
            onClick={onOpenBackupHub}
            className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Open Export &amp; Backup Hub
          </button>
        </section>
      )}

      {subTab === 'about' && (
        <section className="cairn-card space-y-2">
          <h3 className="text-sm font-semibold">Cairn Native Companion</h3>
          <p className="font-mono-num text-xs text-[var(--text-2)]">
            Build v3.6.0 · Offline-first Native Android Architecture Mirror
          </p>
          <p className="text-xs text-[var(--text-2)]">
            Small stones, steady days. Designed for calm daily execution, circadian alignment, and honest reflection.
          </p>
        </section>
      )}
    </div>
  );
};

/* ==================== 6. PLUGINS & VISUAL PLUGIN BUILDER ==================== */
export const PluginsView: React.FC = () => {
  const { state, togglePluginEnabled, runOfflinePlugin, addOfflinePlugin } = useAppStore();
  const [creating, setCreating] = useState(false);
  const [name, setName] = useState('');
  const [summary, setSummary] = useState('');
  const [step1, setStep1] = useState('');
  const [step2, setStep2] = useState('');
  const [slot, setSlot] = useState<OfflinePluginItem['slot']>('today');
  const [pluginError, setPluginError] = useState<string | null>(null);

  return (
    <div className="space-y-3">
      <CairnStatusBanner
        tone="info"
        title="Browser Sandbox · Local Only"
        message="Plugins run declarative checklist bundles inside this browser tab only. They have no network, filesystem, or Android OS access."
      />
      <section className="cairn-card flex items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-semibold">Offline Declarative Plugins</h3>
          <p className="text-xs text-[var(--text-2)]">Sandboxed checklist &amp; workflow bundles</p>
        </div>
        <button
          type="button"
          onClick={() => {
            setCreating((c) => !c);
            setPluginError(null);
          }}
          className="min-h-[44px] sm:min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
        >
          {creating ? 'Close' : '+ Build'}
        </button>
      </section>

      {creating && (
        <section className="cairn-card space-y-2">
          <input
            type="text"
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              if (pluginError) setPluginError(null);
            }}
            placeholder="Plugin name..."
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={summary}
            onChange={(e) => setSummary(e.target.value)}
            placeholder="Purpose..."
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <div className="grid grid-cols-2 gap-2">
            <input
              type="text"
              value={step1}
              onChange={(e) => setStep1(e.target.value)}
              placeholder="Step 1..."
              className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            />
            <input
              type="text"
              value={step2}
              onChange={(e) => setStep2(e.target.value)}
              placeholder="Step 2..."
              className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            />
          </div>
          <select
            value={slot}
            onChange={(e) => setSlot(e.target.value as OfflinePluginItem['slot'])}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
          >
            <option value="today">Mount on Home (Today)</option>
            <option value="timeblocking">Mount on Time Block</option>
            <option value="insights">Mount on Insights</option>
          </select>
          {pluginError && (
            <p role="alert" className="text-xs font-medium text-[var(--danger)]">
              {pluginError}
            </p>
          )}
          <button
            type="button"
            onClick={() => {
              if (!name.trim()) {
                setPluginError('Enter a plugin name before saving.');
                return;
              }
              setPluginError(null);
              addOfflinePlugin(name.trim(), summary.trim(), slot, [step1.trim(), step2.trim()].filter(Boolean));
              setName('');
              setSummary('');
              setStep1('');
              setStep2('');
              setCreating(false);
            }}
            className="min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Save Plugin Bundle
          </button>
        </section>
      )}

      {state.plugins.map((p) => (
        <section key={p.id} className="cairn-card space-y-2">
          <div className="flex items-start justify-between gap-2">
            <div>
              <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                Slot: {p.slot} · {p.runsCount} runs
              </p>
              <h4 className="text-sm font-semibold">{p.name}</h4>
              <p className="text-xs text-[var(--text-2)]">{p.summary}</p>
            </div>
            <button
              type="button"
              aria-label={`${p.enabled ? 'Pause' : 'Enable'} plugin ${p.name}`}
              onClick={() => togglePluginEnabled(p.id)}
              className={`min-h-[44px] sm:min-h-[36px] rounded-[var(--radius-ctrl)] px-3 py-1.5 text-[11px] font-semibold ${
                p.enabled
                  ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
              }`}
            >
              {p.enabled ? 'Enabled' : 'Paused'}
            </button>
          </div>
          {p.steps.length > 0 && (
            <ul className="cairn-sunken list-disc space-y-0.5 py-2 pl-6 pr-3 text-[11px] text-[var(--text-2)]">
              {p.steps.map((s, idx) => (
                <li key={`${p.id}_step_${idx}`}>{s}</li>
              ))}
            </ul>
          )}
          <button
            type="button"
            disabled={!p.enabled}
            aria-label={p.enabled ? `Run routine ${p.name} (+10 XP)` : `Paused plugin ${p.name} — enable to run`}
            onClick={() => runOfflinePlugin(p.id)}
            className={`min-h-[44px] sm:min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold ${
              !p.enabled ? 'cursor-not-allowed opacity-60' : ''
            }`}
          >
            {p.enabled ? 'Run Routine (+10 XP)' : 'Paused — enable this plugin to run'}
          </button>
        </section>
      ))}

      <CxextStudioPanel />
    </div>
  );
};
