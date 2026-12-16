import React, { useMemo, useState } from 'react';
import {
  CalendarClock,
  Check,
  Heart,
  SlidersHorizontal,
  Smartphone,
  Sparkles,
} from 'lucide-react';
import {
  CompoundingCurveChart,
  LifeWheelRadar,
  MindMapGraphSvg,
} from '../components/SvgVisuals';
import {
  FRANKLIN_VIRTUES,
  computeCompoundingAnalytics,
  computeExplorationAmbidexterity,
  computeTransformationPortfolioInsight,
  computeTransformationScience,
  todayStr,
} from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { BlockScopeVariant, GrowthHubId, NodeItem } from '../types';

const PRIMARY_HUBS: Array<{ id: GrowthHubId; label: string }> = [
  { id: 'systems', label: 'Life Systems' },
  { id: 'domains', label: 'Domains' },
  { id: 'roadmap', label: 'Roadmap' },
  { id: 'recall', label: 'Feynman Recall' },
  { id: 'library', label: 'Library' },
  { id: 'body', label: 'Calisthenics' },
];

const HUB_GROUPS: Array<{ title: string; hubs: Array<{ id: GrowthHubId; label: string }> }> = [
  {
    title: 'HABITS & SYSTEMS',
    hubs: [
      { id: 'systems', label: 'Life Systems' },
      { id: 'domains', label: 'Domains' },
      { id: 'mindmap', label: 'Mind Map' },
      { id: 'compounding', label: 'Compounding' },
    ],
  },
  {
    title: 'GOALS & PLANS',
    hubs: [
      { id: 'roadmap', label: 'Roadmap' },
      { id: 'lab', label: 'Progression Lab' },
      { id: 'studio', label: 'Transformation' },
      { id: 'exploration', label: 'Explorations' },
    ],
  },
  {
    title: 'LEARNING & MEMORY',
    hubs: [
      { id: 'things_learned', label: 'Things I Learned' },
      { id: 'recall', label: 'Feynman Recall' },
      { id: 'library', label: 'Library' },
    ],
  },
  {
    title: 'BODY & CHARACTER',
    hubs: [
      { id: 'body', label: 'Calisthenics' },
      { id: 'virtues', label: 'Franklin Virtues' },
    ],
  },
];

export const GrowthView: React.FC<{
  hub: GrowthHubId;
  onChangeHub: (h: GrowthHubId) => void;
  onJumpToSkyCalendar: () => void;
}> = ({ hub, onChangeHub, onJumpToSkyCalendar }) => {
  const {
    state,
    logHabit,
    addMindMapNode,
    promoteNodeToHabit,
    addHabitStack,
    deleteHabitStack,
    updateDomainScorecard,
    startTransformationCycle,
    generateCycleActionBundle,
    completeTransformationCycle,
    addCompoundingMetric,
    linkCompoundingHabit,
    logCompoundingDelta,
    addExploration,
    answerExplorationQuestion,
    launchExplorationMicroPilot,
    commitExplorationToTarget,
    addMeasurableTarget,
    logTargetProgress,
    toggleTargetMilestone,
    addRoadmapGoal,
    toggleRoadmapMilestone,
    logBookPages,
    addBookResource,
    logCalisthenicsSet,
    logScreenSession,
    logRelationshipTouchpoint,
    reviewLearnedItem,
    addLearnedItem,
    saveJournalEntry,
    logLifeSystemAction,
    toggleVirtue,
    createTimeBlock,
  } = useAppStore();

  const today = todayStr();
  const [showAllAreas, setShowAllAreas] = useState(false);

  // Progression Lab sub-tab (matching Native ProgressionLabOverhaul.kt)
  const [labTab, setLabTab] = useState<'targets' | 'skills' | 'digital' | 'impact'>('targets');

  // Domains & Transformation state
  const [selectedDomainId, setSelectedDomainId] = useState<string>(
    state.connectedDomains[0]?.id ?? 'dom_health'
  );
  const selectedDomain =
    state.connectedDomains.find((d) => d.id === selectedDomainId) ?? state.connectedDomains[0];

  const [domainFilter, setDomainFilter] = useState<'all' | 'cycle' | 'unmeasured' | 'largest_gap'>('all');
  const [editingScorecardId, setEditingScorecardId] = useState<string | null>(null);
  const [journalDomainId, setJournalDomainId] = useState<string | null>(null);
  const [journalDraft, setJournalDraft] = useState('');
  const [completingCycleId, setCompletingCycleId] = useState<string | null>(null);
  const [cycleNotes, setCycleNotes] = useState('');

  const [cycleDays, setCycleDays] = useState<7 | 30 | 60 | 90>(30);
  const [cycleCue, setCycleCue] = useState('');
  const [selectedCycleDomains, setSelectedCycleDomains] = useState<string[]>(['dom_health', 'dom_focus']);

  // Mind Map state
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>('h_deep');
  const [newNodeName, setNewNodeName] = useState('');
  const [newNodeNature, setNewNodeNature] = useState<NodeItem['nature']>('habit');

  // Roadmap state
  const [rmTitle, setRmTitle] = useState('');
  const [rmHorizon, setRmHorizon] = useState<'30d' | '90d' | '1y'>('30d');
  const [rmWhy, setRmWhy] = useState('');

  // Compounding state
  const [cmpTitle, setCmpTitle] = useState('');
  const [cmpUnit, setCmpUnit] = useState('sessions');
  const [cmpTarget, setCmpTarget] = useState(30);
  const [cmpHabitId, setCmpHabitId] = useState('');

  // Explorations state
  const [expTitle, setExpTitle] = useState('');
  const [expDesc, setExpDesc] = useState('');
  const [expMins, setExpMins] = useState(25);
  const [questionDrafts, setQuestionDrafts] = useState<Record<string, string>>({});

  // Targets / Wellbeing / Library / Recall / Systems drafts
  const [tgtTitle, setTgtTitle] = useState('');
  const [tgtUnit, setTgtUnit] = useState('hours');
  const [tgtGoal, setTgtGoal] = useState(25);
  const [bookTitle, setBookTitle] = useState('');
  const [bookAuthor, setBookAuthor] = useState('');
  const [bookPages, setBookPages] = useState(240);
  const [cardTitle, setCardTitle] = useState('');
  const [cardPrompt, setCardPrompt] = useState('');
  const [cardAnswer, setCardAnswer] = useState('');
  const [revealedIds, setRevealedIds] = useState<Record<string, boolean>>({});
  const [stackAnchor, setStackAnchor] = useState('');
  const [stackBehavior, setStackBehavior] = useState('');
  const [screenApp, setScreenApp] = useState('');
  const [screenMins, setScreenMins] = useState(20);
  const [screenIntentional, setScreenIntentional] = useState(true);

  const trScience = useMemo(
    () =>
      computeTransformationScience(
        state.connectedDomains,
        state.transformationCycles,
        state.measurableTargets
      ),
    [state.connectedDomains, state.transformationCycles, state.measurableTargets]
  );

  const portfolioInsight = useMemo(
    () =>
      computeTransformationPortfolioInsight(
        state.connectedDomains,
        state.transformationCycles,
        state.measurableTargets
      ),
    [state.connectedDomains, state.transformationCycles, state.measurableTargets]
  );

  const ambidexterity = useMemo(
    () => computeExplorationAmbidexterity(state.explorationItems),
    [state.explorationItems]
  );

  const todayVirtues = state.virtueRecords.find((r) => r.date === today)?.virtues ?? {};
  const dueRecall = state.learnedItems.filter((l) => l.nextReviewDate <= today);
  const habits = state.nodes.filter((n) => n.nature === 'habit' && !n.archived);
  const selectedMindNode = state.nodes.find((n) => n.id === selectedNodeId) ?? state.nodes[0];

  const activeHubLabel =
    HUB_GROUPS.flatMap((g) => g.hubs).find((h) => h.id === hub)?.label ?? 'Life Systems';

  return (
    <div className="space-y-3">
      {/* 1. Native Life Systems Header + 6 Quick Tabs + Collapsible "All Areas (13)" Drawer */}
      <section className="cairn-card space-y-2.5 !p-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-2.5">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]">
              <SlidersHorizontal className="h-4 w-4 text-[var(--primary)]" />
            </div>
            <div className="min-w-0">
              <h2 className="truncate text-sm font-semibold text-[var(--text)]">{activeHubLabel}</h2>
              <p className="truncate text-[11px] text-[var(--text-2)]">
                Connected systems, domains, goals, memory & character
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setShowAllAreas((s) => !s)}
            className="min-h-[38px] shrink-0 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
          >
            {showAllAreas ? 'Hide Menu' : 'All Areas (13)'}
          </button>
        </div>

        {/* Always-Visible 6 Primary Chips */}
        <div className="flex flex-wrap gap-1.5">
          {PRIMARY_HUBS.map((p) => {
            const active = hub === p.id;
            return (
              <button
                key={p.id}
                type="button"
                onClick={() => onChangeHub(p.id)}
                className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {p.label}
              </button>
            );
          })}
        </div>

        {/* Categorized All Areas (13) Grid matching Native GrowthScreen.kt */}
        {showAllAreas && (
          <div className="space-y-3 border-t border-[var(--line)] pt-2.5">
            {HUB_GROUPS.map((grp) => (
              <div key={grp.title} className="space-y-1.5">
                <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
                  {grp.title}
                </p>
                <div className="grid grid-cols-2 gap-1.5">
                  {grp.hubs.map((item) => {
                    const active = hub === item.id;
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => {
                          onChangeHub(item.id);
                          setShowAllAreas(false);
                        }}
                        className={`flex min-h-[42px] items-center gap-2 rounded-[var(--radius-ctrl)] border px-2.5 text-left text-xs font-semibold ${
                          active
                            ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]'
                        }`}
                      >
                        <Sparkles className="h-3.5 w-3.5 shrink-0 opacity-80" />
                        <span className="truncate">{item.label}</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
            <div className="grid grid-cols-2 gap-1.5 pt-1">
              <button
                type="button"
                onClick={() => {
                  onChangeHub('lab');
                  setLabTab('digital');
                  setShowAllAreas(false);
                }}
                className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold"
              >
                <Smartphone className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Wellbeing ({state.screenTimeSessions.length})
              </button>
              <button
                type="button"
                onClick={() => {
                  onChangeHub('lab');
                  setLabTab('impact');
                  setShowAllAreas(false);
                }}
                className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold"
              >
                <Heart className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Impact ({state.relationshipContacts.length})
              </button>
            </div>
          </div>
        )}
      </section>

      {/* ==================== HUB: TRANSFORMATION STUDIO (INTENTIONAL LIFE ARCHITECT) ==================== */}
      {hub === 'studio' && (() => {
        const activeCycle = state.transformationCycles.find((c) => c.status === 'active');
        const activeDomainSet = new Set(activeCycle?.domainIds ?? []);
        const largestGapDomain = state.connectedDomains.find(
          (d) => d.id === portfolioInsight.largestGapDomainId
        );

        const filteredDomains = state.connectedDomains.filter((d) => {
          if (domainFilter === 'cycle') return activeDomainSet.has(d.id);
          if (domainFilter === 'unmeasured') return d.baseline.status !== 'measured';
          if (domainFilter === 'largest_gap') return d.baseline.targetScore - d.baseline.currentScore >= 2;
          return true;
        });

        const sortedDomains =
          domainFilter === 'largest_gap'
            ? [...filteredDomains].sort(
                (a, b) =>
                  b.baseline.targetScore - b.baseline.currentScore - (a.baseline.targetScore - a.baseline.currentScore)
              )
            : filteredDomains;

        const cycleElapsedDays = activeCycle
          ? Math.max(
              1,
              Math.min(
                activeCycle.durationDays,
                Math.floor(
                  (new Date(`${today}T00:00:00`).getTime() - new Date(`${activeCycle.startDate}T00:00:00`).getTime()) /
                    86_400_000
                ) + 1
              )
            )
          : 0;
        const cyclePct = activeCycle
          ? Math.min(100, Math.max(0, Math.round((cycleElapsedDays / activeCycle.durationDays) * 100)))
          : 0;

        return (
          <div className="space-y-3">
            {/* 1. Active Cycle Command Hero Card */}
            {activeCycle ? (
              <section className="cairn-card space-y-2.5 border-[var(--ember)]/45 bg-[var(--ember-soft)]/45">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                      Active {activeCycle.durationDays}-Day Cycle · Day {cycleElapsedDays}/{activeCycle.durationDays}
                    </p>
                    <h3 className="mt-0.5 text-base font-semibold text-[var(--text)]">{activeCycle.title}</h3>
                    <p className="mt-0.5 text-xs text-[var(--text-2)]">{activeCycle.weeklyFocusCue}</p>
                  </div>
                  <span className="shrink-0 rounded bg-[var(--surface)] px-2 py-0.5 font-mono-num text-[11px] font-bold text-[var(--ember-text)]">
                    {cyclePct}%
                  </span>
                </div>

                <div className="h-2 w-full overflow-hidden rounded bg-[var(--surface)]">
                  <div
                    style={{ width: `${cyclePct}%` }}
                    className="h-full bg-[var(--ember)] transition-[width] duration-300"
                  />
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
                  <span className="font-mono-num">
                    {activeCycle.startDate} → {activeCycle.endDate}
                  </span>
                  <span>{activeCycle.domainIds.length} focus domains</span>
                </div>

                {completingCycleId === activeCycle.id ? (
                  <div className="cairn-sunken space-y-2 p-2.5">
                    <textarea
                      value={cycleNotes}
                      onChange={(e) => setCycleNotes(e.target.value)}
                      rows={2}
                      placeholder="What shifted in energy, clarity, or execution during this cycle?"
                      className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2 text-xs"
                    />
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          completeTransformationCycle(
                            activeCycle.id,
                            cycleNotes.trim() || 'Completed transformation cycle cleanly.'
                          );
                          setCycleNotes('');
                          setCompletingCycleId(null);
                        }}
                        className="min-h-[38px] flex-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                      >
                        Save & Complete Cycle
                      </button>
                      <button
                        type="button"
                        onClick={() => setCompletingCycleId(null)}
                        className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs font-semibold"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="grid grid-cols-2 gap-2 pt-0.5">
                    <button
                      type="button"
                      onClick={() => {
                        generateCycleActionBundle(activeCycle.id);
                        onJumpToSkyCalendar();
                      }}
                      className="flex min-h-[42px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      <CalendarClock className="h-3.5 w-3.5" /> Bundle to Schedule
                    </button>
                    <button
                      type="button"
                      onClick={() => setCompletingCycleId(activeCycle.id)}
                      className="min-h-[42px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold"
                    >
                      Complete &amp; Reflect
                    </button>
                  </div>
                )}
              </section>
            ) : (
              <section className="cairn-card space-y-1.5">
                <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                  Intentional Life Architect
                </p>
                <h3 className="text-sm font-semibold text-[var(--text)]">No Active Cycle Running</h3>
                <p className="text-xs text-[var(--text-2)]">
                  Pick 1–3 highest-leverage life domains below to launch a focused 7–90 day cycle.
                </p>
              </section>
            )}

            {/* 2. Whole-Life Balance & Leverage Card (14-Axis Radar + Pillars + Bottleneck Focus) */}
            <section className="cairn-card space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
                    Whole-Life Balance ({state.connectedDomains.length} Domains)
                  </p>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    Current vs. 90-Day Target Radar
                  </h3>
                </div>
                <span className="rounded bg-[var(--ember-soft)] px-2 py-0.5 font-mono-num text-[11px] font-bold text-[var(--ember-text)]">
                  {portfolioInsight.avgCurrentScore} → {portfolioInsight.avgTargetScore}/10 avg
                </span>
              </div>

              <LifeWheelRadar
                domains={state.connectedDomains}
                selectedDomainId={selectedDomain?.id}
                onSelectDomain={(id) => {
                  setSelectedDomainId(id);
                  setEditingScorecardId(id);
                }}
              />

              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-[11px] text-[var(--text-2)]">
                  <span>
                    Assessed {trScience.measuredCount}/{trScience.totalDomains} domains · {trScience.stageOfChange}
                  </span>
                </div>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { label: 'Energy', pct: trScience.sdt.vitalityPct },
                    { label: 'Capability', pct: trScience.sdt.competencePct },
                    { label: 'Connection', pct: trScience.sdt.relatednessPct },
                  ].map((p) => (
                    <div key={p.label} className="cairn-sunken space-y-1 p-2">
                      <div className="flex items-center justify-between text-[10px]">
                        <span className="font-semibold text-[var(--text-2)]">{p.label}</span>
                        <span className="font-mono-num font-bold text-[var(--text)]">{p.pct}%</span>
                      </div>
                      <div className="h-1.5 w-full overflow-hidden rounded bg-[var(--surface)]">
                        <div style={{ width: `${p.pct}%` }} className="h-full bg-[var(--ember)]" />
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="cairn-sunken flex items-start justify-between gap-3 p-3">
                <div className="min-w-0 space-y-1">
                  <p className="text-xs font-bold text-[var(--ember-text)]">
                    Next leverage · {portfolioInsight.bottleneckArea}
                  </p>
                  <p className="text-xs text-[var(--text-2)]">{portfolioInsight.bottleneckHint}</p>
                  {largestGapDomain && portfolioInsight.largestGapPoints > 0 && (
                    <p className="font-mono-num text-[11px] font-semibold text-[var(--text)]">
                      Largest score gap: {largestGapDomain.name} (+{portfolioInsight.largestGapPoints} pts)
                    </p>
                  )}
                </div>
                {largestGapDomain && (
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedDomainId(largestGapDomain.id);
                      setEditingScorecardId(largestGapDomain.id);
                    }}
                    className="min-h-[38px] shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Assess
                  </button>
                )}
              </div>

              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => onChangeHub('roadmap')}
                  className="min-h-[40px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                >
                  Open Roadmap ({state.roadmapGoals.length})
                </button>
                <button
                  type="button"
                  onClick={() => onChangeHub('lab')}
                  className="min-h-[40px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                >
                  Progression Targets ({state.measurableTargets.length})
                </button>
              </div>
            </section>

            {/* 3. Domain Portfolio Filter & Actionable Cards */}
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                  Domain Portfolio ({sortedDomains.length})
                </h3>
              </div>

              <div className="flex flex-wrap gap-1.5">
                {(
                  [
                    { id: 'all', label: `All (${state.connectedDomains.length})` },
                    { id: 'cycle', label: `Cycle Focus (${activeDomainSet.size})` },
                    {
                      id: 'unmeasured',
                      label: `Unmeasured (${state.connectedDomains.filter((d) => d.baseline.status !== 'measured').length})`,
                    },
                    { id: 'largest_gap', label: 'Largest Gap' },
                  ] as const
                ).map((f) => (
                  <button
                    key={f.id}
                    type="button"
                    onClick={() => setDomainFilter(f.id)}
                    className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                      domainFilter === f.id
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                    }`}
                  >
                    {f.label}
                  </button>
                ))}
              </div>

              <div className="space-y-2.5">
                {sortedDomains.map((domain) => {
                  const curr = domain.baseline.currentScore;
                  const tgt = domain.baseline.targetScore;
                  const gap = Math.max(0, tgt - curr);
                  const inCycle = activeDomainSet.has(domain.id);
                  const isEditing = editingScorecardId === domain.id;
                  const isJournaling = journalDomainId === domain.id;
                  const domainGoalsCount = state.roadmapGoals.filter((g) => g.domainId === domain.id).length;
                  const domainTargetsCount = state.measurableTargets.filter((t) => t.domainKey === domain.key).length;

                  return (
                    <div
                      key={domain.id}
                      className={`cairn-sunken space-y-2.5 p-3 ${
                        inCycle ? 'border-[var(--ember)]/55' : ''
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <div className="flex flex-wrap items-center gap-1.5">
                            <h4 className="text-sm font-semibold text-[var(--text)]">{domain.name}</h4>
                            {inCycle && (
                              <span className="rounded bg-[var(--ember-soft)] px-1.5 py-0.5 text-[9px] font-bold text-[var(--ember-text)]">
                                CYCLE FOCUS
                              </span>
                            )}
                            {domain.baseline.status !== 'measured' && (
                              <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[9px] font-semibold text-[var(--text-2)]">
                                UNMEASURED
                              </span>
                            )}
                          </div>
                          <p className="mt-0.5 text-xs text-[var(--text-2)]">
                            {domain.vision || domain.desiredOutcome}
                          </p>
                        </div>

                        <div className="shrink-0 text-right font-mono-num">
                          <span className="text-sm font-bold text-[var(--ember-text)]">
                            {curr} → {tgt}/10
                          </span>
                          {gap > 0 && <p className="text-[10px] text-[var(--text-2)]">+{gap} gap</p>}
                        </div>
                      </div>

                      {/* Dual-layer Current vs Target Gap Bar */}
                      <div className="relative h-1.5 w-full overflow-hidden rounded bg-[var(--surface)]">
                        <div
                          style={{ width: `${Math.min(100, tgt * 10)}%` }}
                          className="absolute inset-y-0 left-0 bg-[var(--primary)]/20"
                        />
                        <div
                          style={{ width: `${Math.min(100, curr * 10)}%` }}
                          className={`absolute inset-y-0 left-0 ${
                            inCycle || domain.baseline.status === 'measured'
                              ? 'bg-[var(--ember)]'
                              : 'bg-[var(--primary)]'
                          }`}
                        />
                      </div>

                      {(domain.baseline.woopObstacle || domain.baseline.ifThenCue) && (
                        <div className="space-y-0.5 text-[11px]">
                          {domain.baseline.woopObstacle && (
                            <p className="truncate text-[var(--text-2)]">
                              Obstacle: {domain.baseline.woopObstacle}
                            </p>
                          )}
                          {domain.baseline.ifThenCue && (
                            <p className="truncate text-[var(--ember-text)]">
                              If-Then: {domain.baseline.ifThenCue}
                            </p>
                          )}
                        </div>
                      )}

                      {(domainGoalsCount > 0 || domainTargetsCount > 0) && (
                        <p className="font-mono-num text-[10px] font-semibold text-[var(--ember-text)]">
                          {domainGoalsCount} roadmap goal{domainGoalsCount === 1 ? '' : 's'} · {domainTargetsCount} target
                          {domainTargetsCount === 1 ? '' : 's'}
                        </p>
                      )}

                      {/* Inline Scorecard Editor Drawer */}
                      {isEditing && (
                        <div className="space-y-2 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] p-2.5 text-xs">
                          <div className="grid grid-cols-2 gap-3">
                            <label className="space-y-1">
                              <span className="font-mono-num font-semibold text-[var(--text-2)]">
                                Current: {curr}/10
                              </span>
                              <input
                                type="range"
                                min={0}
                                max={10}
                                value={curr}
                                onChange={(e) =>
                                  updateDomainScorecard(domain.id, {
                                    ...domain.baseline,
                                    vision: domain.vision,
                                    desiredOutcome: domain.desiredOutcome,
                                    currentScore: Number(e.target.value),
                                  })
                                }
                                className="w-full accent-[var(--ember)]"
                              />
                            </label>
                            <label className="space-y-1">
                              <span className="font-mono-num font-semibold text-[var(--text-2)]">
                                Target: {tgt}/10
                              </span>
                              <input
                                type="range"
                                min={1}
                                max={10}
                                value={tgt}
                                onChange={(e) =>
                                  updateDomainScorecard(domain.id, {
                                    ...domain.baseline,
                                    vision: domain.vision,
                                    desiredOutcome: domain.desiredOutcome,
                                    targetScore: Number(e.target.value),
                                  })
                                }
                                className="w-full accent-[var(--primary)]"
                              />
                            </label>
                          </div>
                          <input
                            type="text"
                            value={domain.baseline.ifThenCue}
                            onChange={(e) =>
                              updateDomainScorecard(domain.id, {
                                ...domain.baseline,
                                vision: domain.vision,
                                desiredOutcome: domain.desiredOutcome,
                                ifThenCue: e.target.value,
                              })
                            }
                            placeholder="If-Then execution cue..."
                            className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                          />
                          <input
                            type="text"
                            value={domain.baseline.woopObstacle}
                            onChange={(e) =>
                              updateDomainScorecard(domain.id, {
                                ...domain.baseline,
                                vision: domain.vision,
                                desiredOutcome: domain.desiredOutcome,
                                woopObstacle: e.target.value,
                              })
                            }
                            placeholder="Primary inner obstacle..."
                            className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                          />
                        </div>
                      )}

                      {/* Inline Quick Journal Drawer */}
                      {isJournaling && (
                        <div className="space-y-2 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] p-2.5">
                          <textarea
                            value={journalDraft}
                            onChange={(e) => setJournalDraft(e.target.value)}
                            rows={2}
                            placeholder={`Capture an observation or intention for ${domain.name}...`}
                            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2 text-xs"
                          />
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => {
                                if (!journalDraft.trim()) return;
                                saveJournalEntry({
                                  d: today,
                                  m: 4,
                                  type: 'daily_reflection',
                                  t: journalDraft.trim(),
                                  tags: ['transformation', domain.key],
                                  linkedEntityLabels: [domain.name],
                                });
                                setJournalDraft('');
                                setJournalDomainId(null);
                              }}
                              className="min-h-[36px] flex-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                            >
                              Save Note (+15 XP)
                            </button>
                            <button
                              type="button"
                              onClick={() => setJournalDomainId(null)}
                              className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] px-3 text-xs font-semibold"
                            >
                              Cancel
                            </button>
                          </div>
                        </div>
                      )}

                      <div className="flex flex-wrap gap-1.5">
                        <button
                          type="button"
                          onClick={() => setEditingScorecardId(isEditing ? null : domain.id)}
                          className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-[11px] font-semibold text-[var(--on-primary)]"
                        >
                          {isEditing ? 'Done' : 'Scorecard'}
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            createTimeBlock({
                              title: `${domain.name}: Deliberate Practice`,
                              date: today,
                              durationMinutes: 30,
                              category: domain.category === 'vitality' ? 'health' : 'learning',
                              energy: domain.category === 'vitality' ? 'calm' : 'deep',
                              inTimeline: true,
                              woopObstacle: domain.baseline.woopObstacle,
                              woopPlan: domain.baseline.ifThenCue,
                              linkedEntityType: 'domain',
                              linkedEntityId: domain.id,
                            });
                            onJumpToSkyCalendar();
                          }}
                          className="flex min-h-[36px] items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                        >
                          <CalendarClock className="h-3 w-3 text-[var(--ember-text)]" /> Schedule 30m
                        </button>
                        <button
                          type="button"
                          onClick={() => setJournalDomainId(isJournaling ? null : domain.id)}
                          className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                        >
                          Journal
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            addLearnedItem(
                              `Domain Principle: ${domain.name}`,
                              `${domain.desiredOutcome || domain.vision}`,
                              `Why does ${domain.name} compound over this quarter?`,
                              domain.whyItMatters || domain.vision,
                              'learn'
                            )
                          }
                          className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                        >
                          Extract Lesson
                        </button>
                        <button
                          type="button"
                          onClick={() => onChangeHub('lab')}
                          className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                        >
                          Track Target
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            </section>

            {/* 4. Launch New Transformation Cycle */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                  Start New Transformation Cycle
                </h4>
                {largestGapDomain && (
                  <button
                    type="button"
                    onClick={() => {
                      const top3 = [...state.connectedDomains]
                        .sort(
                          (a, b) =>
                            b.baseline.targetScore -
                            b.baseline.currentScore -
                            (a.baseline.targetScore - a.baseline.currentScore)
                        )
                        .slice(0, 3)
                        .map((d) => d.id);
                      setSelectedCycleDomains(top3);
                    }}
                    className="whitespace-nowrap text-[11px] font-semibold text-[var(--ember-text)]"
                  >
                    Pick Top 3 Gaps
                  </button>
                )}
              </div>
              <div className="flex flex-wrap gap-1.5">
                {state.connectedDomains.map((d) => {
                  const picked = selectedCycleDomains.includes(d.id);
                  return (
                    <button
                      key={d.id}
                      type="button"
                      onClick={() =>
                        setSelectedCycleDomains((prev) =>
                          picked ? prev.filter((id) => id !== d.id) : [...prev, d.id]
                        )
                      }
                      className={`rounded-[var(--radius-ctrl)] border px-2.5 py-1 text-[11px] font-semibold ${
                        picked
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                      }`}
                    >
                      {d.name.split(' ')[0]}
                    </button>
                  );
                })}
              </div>
              <div className="grid grid-cols-3 gap-2">
                <select
                  value={cycleDays}
                  onChange={(e) => setCycleDays(Number(e.target.value) as 7 | 30 | 60 | 90)}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                >
                  <option value={7}>7 Days</option>
                  <option value={30}>30 Days</option>
                  <option value={60}>60 Days</option>
                  <option value={90}>90 Days</option>
                </select>
                <input
                  type="text"
                  value={cycleCue}
                  onChange={(e) => setCycleCue(e.target.value)}
                  placeholder="Weekly focus cue..."
                  className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
              </div>
              <button
                type="button"
                onClick={() => {
                  if (selectedCycleDomains.length === 0) return;
                  startTransformationCycle(
                    selectedCycleDomains,
                    cycleDays,
                    cycleCue || 'Protect first morning block daily'
                  );
                  setCycleCue('');
                }}
                className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                Launch {cycleDays}-Day Cycle ({selectedCycleDomains.length} domains)
              </button>
            </section>
          </div>
        );
      })()}

      {/* ==================== HUB: 14 LIFE DOMAINS & RADAR ==================== */}
      {hub === 'domains' && selectedDomain && (
        <div className="space-y-3">
          <section className="cairn-card space-y-2">
            <div className="flex items-center justify-between">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Life Balance Radar (0–10)
              </h3>
              <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
                Avg {trScience.avgWheelScore}/10
              </span>
            </div>
            <LifeWheelRadar
              domains={state.connectedDomains}
              selectedDomainId={selectedDomain.id}
              onSelectDomain={setSelectedDomainId}
            />
          </section>

          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-sm font-bold text-[var(--text)]">{selectedDomain.name}</h4>
                <p className="text-xs text-[var(--text-2)]">{selectedDomain.vision}</p>
              </div>
              <span className="font-mono-num text-sm font-bold text-[var(--ember-text)]">
                {selectedDomain.baseline.currentScore} → {selectedDomain.baseline.targetScore}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <label className="space-y-1">
                <span className="font-semibold text-[var(--text-2)]">
                  Current: {selectedDomain.baseline.currentScore}/10
                </span>
                <input
                  type="range"
                  min={0}
                  max={10}
                  value={selectedDomain.baseline.currentScore}
                  onChange={(e) =>
                    updateDomainScorecard(selectedDomain.id, {
                      ...selectedDomain.baseline,
                      vision: selectedDomain.vision,
                      desiredOutcome: selectedDomain.desiredOutcome,
                      currentScore: Number(e.target.value),
                    })
                  }
                  className="w-full accent-[var(--ember)]"
                />
              </label>
              <label className="space-y-1">
                <span className="font-semibold text-[var(--text-2)]">
                  Target: {selectedDomain.baseline.targetScore}/10
                </span>
                <input
                  type="range"
                  min={1}
                  max={10}
                  value={selectedDomain.baseline.targetScore}
                  onChange={(e) =>
                    updateDomainScorecard(selectedDomain.id, {
                      ...selectedDomain.baseline,
                      vision: selectedDomain.vision,
                      desiredOutcome: selectedDomain.desiredOutcome,
                      targetScore: Number(e.target.value),
                    })
                  }
                  className="w-full accent-[var(--primary)]"
                />
              </label>
            </div>

            <div className="space-y-2 text-xs">
              <input
                type="text"
                value={selectedDomain.baseline.ifThenCue}
                onChange={(e) =>
                  updateDomainScorecard(selectedDomain.id, {
                    ...selectedDomain.baseline,
                    vision: selectedDomain.vision,
                    desiredOutcome: selectedDomain.desiredOutcome,
                    ifThenCue: e.target.value,
                  })
                }
                placeholder="If-Then execution cue..."
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="text"
                value={selectedDomain.baseline.woopObstacle}
                onChange={(e) =>
                  updateDomainScorecard(selectedDomain.id, {
                    ...selectedDomain.baseline,
                    vision: selectedDomain.vision,
                    desiredOutcome: selectedDomain.desiredOutcome,
                    woopObstacle: e.target.value,
                  })
                }
                placeholder="Inner obstacle to watch for..."
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
            </div>

            <button
              type="button"
              onClick={() => {
                createTimeBlock({
                  title: `${selectedDomain.name.split(' ')[0]} Practice Block`,
                  date: today,
                  durationMinutes: 45,
                  category: selectedDomain.key === 'health' ? 'health' : 'deep-work',
                  energy: selectedDomain.category === 'vitality' ? 'calm' : 'deep',
                  inTimeline: true,
                  woopObstacle: selectedDomain.baseline.woopObstacle,
                  woopPlan: selectedDomain.baseline.ifThenCue,
                  linkedEntityType: 'domain',
                  linkedEntityId: selectedDomain.id,
                });
                onJumpToSkyCalendar();
              }}
              className="flex min-h-[40px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              <CalendarClock className="h-3.5 w-3.5" /> Schedule {selectedDomain.name.split(' ')[0]} in Sky Calendar
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: INTERACTIVE MIND MAP ==================== */}
      {hub === 'mindmap' && (
        <div className="space-y-3">
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Visual Habit & Skill Map ({state.nodes.length} nodes)
              </h3>
              <span className="text-[11px] text-[var(--text-3)]">Tap any node</span>
            </div>
            <MindMapGraphSvg
              nodes={state.nodes}
              selectedNodeId={selectedNodeId}
              onSelectNode={setSelectedNodeId}
            />
            {selectedMindNode && (
              <div className="cairn-sunken space-y-2 p-3">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-bold text-[var(--text)]">
                    {selectedMindNode.e} {selectedMindNode.n}
                  </p>
                  <span className="rounded bg-[var(--surface)] px-2 py-0.5 text-[10px] font-semibold uppercase text-[var(--ember-text)]">
                    {selectedMindNode.nature}
                  </span>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  <button
                    type="button"
                    onClick={() => logHabit(selectedMindNode.id)}
                    className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2.5 py-1.5 text-[11px] font-semibold text-[var(--on-primary)]"
                  >
                    +15 XP Log
                  </button>
                  {selectedMindNode.nature === 'skill' && (
                    <button
                      type="button"
                      onClick={() => promoteNodeToHabit(selectedMindNode.id)}
                      className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-[11px] font-semibold text-[var(--on-ember)]"
                    >
                      Promote to Daily Practice
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      createTimeBlock({
                        title: `Practice: ${selectedMindNode.n}`,
                        date: today,
                        durationMinutes: 30,
                        category: 'learning',
                        energy: 'steady',
                        inTimeline: true,
                      });
                      onJumpToSkyCalendar();
                    }}
                    className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-[11px] font-semibold"
                  >
                    Block on Sky
                  </button>
                </div>
              </div>
            )}
          </section>

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Grow New Branch Node
            </h4>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={newNodeName}
                onChange={(e) => setNewNodeName(e.target.value)}
                placeholder="Skill or habit name..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <select
                value={newNodeNature}
                onChange={(e) => setNewNodeNature(e.target.value as NodeItem['nature'])}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                <option value="habit">Habit</option>
                <option value="skill">Skill</option>
              </select>
            </div>
            <button
              type="button"
              onClick={() => {
                const parent =
                  selectedMindNode?.nature === 'pillar'
                    ? selectedMindNode.id
                    : selectedMindNode?.p && selectedMindNode.p !== '0'
                    ? selectedMindNode.p
                    : 'work';
                addMindMapNode(newNodeName, parent, newNodeNature);
                setNewNodeName('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Add Branch to Tree
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: COMPOUNDING ==================== */}
      {hub === 'compounding' && (
        <div className="space-y-3">
          {state.compoundingMetrics.map((m) => {
            const analytics = computeCompoundingAnalytics(m, today);
            return (
              <section key={m.id} className="cairn-card space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                      {analytics.stageLabel} · {analytics.automaticityPct}% habit groove
                    </p>
                    <h4 className="text-sm font-semibold">{m.title}</h4>
                  </div>
                  <span className="font-mono-num text-sm font-bold">
                    {m.currentValue}/{m.targetValue} {m.unit}
                  </span>
                </div>
                <CompoundingCurveChart metric={m} />
                <div className="grid grid-cols-2 gap-2">
                  <select
                    value={m.linkedHabitId ?? ''}
                    onChange={(e) => linkCompoundingHabit(m.id, e.target.value || undefined)}
                    className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[11px]"
                  >
                    <option value="">Link to habit...</option>
                    {habits.map((h) => (
                      <option key={h.id} value={h.id}>
                        {h.n}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    onClick={() => logCompoundingDelta(m.id, 1)}
                    className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    +1 {m.unit}
                  </button>
                </div>
              </section>
            );
          })}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Add Compounding Tracker
            </h4>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={cmpTitle}
                onChange={(e) => setCmpTitle(e.target.value)}
                placeholder="Metric name..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="number"
                value={cmpTarget}
                onChange={(e) => setCmpTarget(Math.max(1, Number(e.target.value)))}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={cmpUnit}
                onChange={(e) => setCmpUnit(e.target.value)}
                placeholder="Unit (hrs, pages...)"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <select
                value={cmpHabitId}
                onChange={(e) => setCmpHabitId(e.target.value)}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                <option value="">Auto-credit habit</option>
                {habits.map((h) => (
                  <option key={h.id} value={h.id}>
                    {h.n}
                  </option>
                ))}
              </select>
            </div>
            <button
              type="button"
              onClick={() => {
                addCompoundingMetric(cmpTitle, cmpUnit, cmpTarget, cmpHabitId || undefined);
                setCmpTitle('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Create Metric
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: ROADMAP ==================== */}
      {hub === 'roadmap' && (
        <div className="space-y-3">
          {state.roadmapGoals.map((goal) => {
            const doneMs = goal.milestones.filter((m) => m.done).length;
            const pct =
              goal.milestones.length === 0 ? 0 : Math.round((doneMs / goal.milestones.length) * 100);
            return (
              <section key={goal.id} className="cairn-card space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                      {goal.horizon} Horizon · {pct}%
                    </p>
                    <h4 className="text-sm font-semibold">{goal.title}</h4>
                    <p className="text-xs text-[var(--text-2)]">{goal.why}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      createTimeBlock({
                        title: `Roadmap: ${goal.title}`,
                        date: today,
                        durationMinutes: 45,
                        category: 'deep-work',
                        energy: 'deep',
                        inTimeline: true,
                        linkedEntityType: 'roadmap',
                        linkedEntityId: goal.id,
                      });
                      onJumpToSkyCalendar();
                    }}
                    className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
                  >
                    + Sky Block
                  </button>
                </div>
                <div className="space-y-1.5">
                  {goal.milestones.map((ms) => (
                    <button
                      key={ms.id}
                      type="button"
                      onClick={() => toggleRoadmapMilestone(goal.id, ms.id)}
                      className="flex min-h-[36px] w-full items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-left text-xs"
                    >
                      <span
                        className={`flex h-4 w-4 shrink-0 items-center justify-center rounded border ${
                          ms.done
                            ? 'border-[var(--ok)] bg-[var(--ok)] text-white'
                            : 'border-[var(--line-strong)] bg-[var(--surface)]'
                        }`}
                      >
                        {ms.done && <Check className="h-3 w-3" />}
                      </span>
                      <span className={ms.done ? 'line-through text-[var(--text-3)]' : 'text-[var(--text)]'}>
                        {ms.title}
                      </span>
                    </button>
                  ))}
                </div>
              </section>
            );
          })}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Roadmap Goal</h4>
            <input
              type="text"
              value={rmTitle}
              onChange={(e) => setRmTitle(e.target.value)}
              placeholder="Goal title..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <div className="grid grid-cols-3 gap-2">
              <select
                value={rmHorizon}
                onChange={(e) => setRmHorizon(e.target.value as '30d' | '90d' | '1y')}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                <option value="30d">30 Days</option>
                <option value="90d">90 Days</option>
                <option value="1y">1 Year</option>
              </select>
              <input
                type="text"
                value={rmWhy}
                onChange={(e) => setRmWhy(e.target.value)}
                placeholder="Why it matters..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
            </div>
            <button
              type="button"
              onClick={() => {
                addRoadmapGoal(rmTitle, selectedDomainId, rmHorizon, rmWhy);
                setRmTitle('');
                setRmWhy('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Create Roadmap Goal
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: PROGRESSION LAB (+ WELLBEING & IMPACT) ==================== */}
      {hub === 'lab' && (
        <div className="space-y-3">
          <div className="grid grid-cols-4 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
            {(
              [
                { id: 'targets', label: 'Targets' },
                { id: 'skills', label: 'Skills' },
                { id: 'digital', label: 'Wellbeing' },
                { id: 'impact', label: 'Impact' },
              ] as const
            ).map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setLabTab(t.id)}
                className={`min-h-[36px] rounded-[calc(var(--radius-ctrl)-3px)] text-[11px] font-semibold ${
                  labTab === t.id ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>

          {labTab === 'targets' && (
            <div className="space-y-3">
              {state.measurableTargets.map((tgt) => {
                const pct = Math.min(100, Math.round((tgt.currentValue / Math.max(1, tgt.targetValue)) * 100));
                return (
                  <section key={tgt.id} className="cairn-card space-y-2.5">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h4 className="text-sm font-semibold">{tgt.title}</h4>
                        <p className="font-mono-num text-xs text-[var(--text-2)]">
                          {tgt.currentValue}/{tgt.targetValue} {tgt.unit} ({pct}%)
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => logTargetProgress(tgt.id, 1)}
                        className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                      >
                        +1 {tgt.unit}
                      </button>
                    </div>
                    <div className="h-2 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                      <div className="h-full bg-[var(--ember)]" style={{ width: `${pct}%` }} />
                    </div>
                    {tgt.milestones.map((ms) => (
                      <button
                        key={ms.id}
                        type="button"
                        onClick={() => toggleTargetMilestone(tgt.id, ms.id)}
                        className="flex min-h-[34px] w-full items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-left text-xs"
                      >
                        <Check className={`h-3.5 w-3.5 ${ms.completed ? 'text-[var(--ok)]' : 'opacity-25'}`} />
                        <span className={ms.completed ? 'line-through text-[var(--text-3)]' : ''}>{ms.title}</span>
                      </button>
                    ))}
                  </section>
                );
              })}

              <section className="cairn-card space-y-2">
                <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Target</h4>
                <div className="grid grid-cols-3 gap-2">
                  <input
                    type="text"
                    value={tgtTitle}
                    onChange={(e) => setTgtTitle(e.target.value)}
                    placeholder="Target name..."
                    className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <input
                    type="number"
                    value={tgtGoal}
                    onChange={(e) => setTgtGoal(Math.max(1, Number(e.target.value)))}
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                  />
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <input
                    type="text"
                    value={tgtUnit}
                    onChange={(e) => setTgtUnit(e.target.value)}
                    placeholder="Unit"
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      addMeasurableTarget(tgtTitle, 'focus', tgtUnit, tgtGoal);
                      setTgtTitle('');
                    }}
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Create Target
                  </button>
                </div>
              </section>
            </div>
          )}

          {labTab === 'skills' && (
            <section className="cairn-card space-y-2.5">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Skill Mastery & Practice
              </h3>
              {state.nodes
                .filter((n) => n.nature === 'skill')
                .map((sk) => (
                  <div
                    key={sk.id}
                    className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2.5"
                  >
                    <div>
                      <p className="text-xs font-semibold text-[var(--text)]">
                        {sk.e} {sk.n}
                      </p>
                      <p className="text-[10px] uppercase text-[var(--ember-text)]">
                        {sk.masteryStage ?? 'novice'}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => logHabit(sk.id)}
                      className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-1.5 text-xs font-semibold text-[var(--on-primary)]"
                    >
                      Practice +15 XP
                    </button>
                  </div>
                ))}
            </section>
          )}

          {labTab === 'digital' && (
            <section className="cairn-card space-y-2.5">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Digital Wellbeing Log
              </h3>
              <div className="grid grid-cols-3 gap-2">
                <input
                  type="text"
                  value={screenApp}
                  onChange={(e) => setScreenApp(e.target.value)}
                  placeholder="App / Activity..."
                  className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
                <input
                  type="number"
                  value={screenMins}
                  onChange={(e) => setScreenMins(Math.max(5, Number(e.target.value)))}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                />
              </div>
              <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
                <input
                  type="checkbox"
                  checked={screenIntentional}
                  onChange={(e) => setScreenIntentional(e.target.checked)}
                />
                Intentional study / creative session
              </label>
              <button
                type="button"
                onClick={() => {
                  logScreenSession(screenApp, screenMins, screenIntentional);
                  setScreenApp('');
                }}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                Log Screen Session
              </button>
              <div className="space-y-1.5 pt-1">
                {state.screenTimeSessions.slice(0, 5).map((s) => (
                  <div key={s.id} className="cairn-sunken flex items-center justify-between px-3 py-2 text-xs">
                    <span>{s.appCategory}</span>
                    <span className="font-mono-num text-[var(--text-2)]">
                      {s.minutes}m · {s.intentional ? 'Intentional' : 'Drift'}
                    </span>
                  </div>
                ))}
              </div>
            </section>
          )}

          {labTab === 'impact' && (
            <section className="cairn-card space-y-2.5">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Relationship Impact & Check-ins
              </h3>
              {state.relationshipContacts.map((c) => (
                <div
                  key={c.id}
                  className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2.5"
                >
                  <div>
                    <p className="text-xs font-semibold">{c.name}</p>
                    <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                      Last: {c.lastContactDate} · Every {c.cadenceDays}d · {c.note}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => logRelationshipTouchpoint(c.id)}
                    className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    Checked In
                  </button>
                </div>
              ))}
            </section>
          )}
        </div>
      )}

      {/* ==================== HUB: EXPLORATIONS ==================== */}
      {hub === 'exploration' && (
        <div className="space-y-3">
          <section className="cairn-card flex items-center justify-between">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                Balance: {ambidexterity.label}
              </p>
              <p className="font-mono-num text-xs text-[var(--text-2)]">
                Explore {ambidexterity.exploring} · Testing {ambidexterity.testing} · Committed{' '}
                {ambidexterity.committed}
              </p>
            </div>
            <span className="font-mono-num text-sm font-bold text-[var(--ember-text)]">
              {ambidexterity.explorePct}%
            </span>
          </section>

          {state.explorationItems.map((exp) => (
            <section key={exp.id} className="cairn-card space-y-2.5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span className="rounded bg-[var(--surface-sunken)] px-1.5 py-0.5 text-[10px] font-bold uppercase text-[var(--ember-text)]">
                    {exp.status}
                  </span>
                  <h4 className="mt-1 text-sm font-semibold">{exp.title}</h4>
                  <p className="text-xs text-[var(--text-2)]">{exp.description}</p>
                </div>
              </div>

              {exp.researchQuestions.map((q) => (
                <div key={q.id} className="cairn-sunken space-y-1.5 p-2.5 text-xs">
                  <p className="font-semibold text-[var(--text)]">{q.question}</p>
                  {q.resolved ? (
                    <p className="text-[var(--ok)]">Answer: {q.answer}</p>
                  ) : (
                    <div className="flex gap-1.5">
                      <input
                        type="text"
                        value={questionDrafts[q.id] ?? ''}
                        onChange={(e) =>
                          setQuestionDrafts((d) => ({ ...d, [q.id]: e.target.value }))
                        }
                        placeholder="Record finding..."
                        className="min-h-[34px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                      />
                      <button
                        type="button"
                        onClick={() => answerExplorationQuestion(exp.id, q.id, questionDrafts[q.id] ?? '')}
                        className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2.5 text-xs font-semibold text-[var(--on-primary)]"
                      >
                        Save
                      </button>
                    </div>
                  )}
                </div>
              ))}

              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => {
                    launchExplorationMicroPilot(exp.id);
                    onJumpToSkyCalendar();
                  }}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                >
                  Launch 7d Pilot
                </button>
                <button
                  type="button"
                  onClick={() => commitExplorationToTarget(exp.id)}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
                >
                  Commit to Target
                </button>
              </div>
            </section>
          ))}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">New Exploration</h4>
            <input
              type="text"
              value={expTitle}
              onChange={(e) => setExpTitle(e.target.value)}
              placeholder="Experiment idea..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={expDesc}
                onChange={(e) => setExpDesc(e.target.value)}
                placeholder="Hypothesis..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="number"
                value={expMins}
                onChange={(e) => setExpMins(Math.max(10, Number(e.target.value)))}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            <button
              type="button"
              onClick={() => {
                addExploration(expTitle, expDesc, 'creativity', expMins);
                setExpTitle('');
                setExpDesc('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Save Exploration
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: LIFE SYSTEMS ==================== */}
      {hub === 'systems' && (
        <div className="space-y-3">
          {state.systems.map((sys) => (
            <section key={sys.id} className="cairn-card space-y-2.5">
              <div className="flex items-start justify-between">
                <div>
                  <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                    {sys.cadence} · {sys.streakDays}d streak
                  </p>
                  <h4 className="text-sm font-semibold">{sys.name}</h4>
                  <p className="text-[11px] text-[var(--text-2)]">Anchor: {sys.anchorCue}</p>
                </div>
              </div>
              <div className="grid grid-cols-3 gap-1.5">
                {(['minimum', 'standard', 'stretch'] as BlockScopeVariant[]).map((lvl) => (
                  <button
                    key={lvl}
                    type="button"
                    onClick={() => logLifeSystemAction(sys.id, lvl)}
                    className={`min-h-[46px] rounded-[var(--radius-ctrl)] border p-2 text-left text-[11px] ${
                      sys.lastLoggedDate === today && sys.lastLoggedLevel === lvl
                        ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                    }`}
                  >
                    <p className="font-bold capitalize">{lvl}</p>
                    <p className="line-clamp-1 text-[10px] text-[var(--text-2)]">
                      {lvl === 'minimum'
                        ? sys.minimumAction
                        : lvl === 'standard'
                        ? sys.standardAction
                        : sys.stretchAction}
                    </p>
                  </button>
                ))}
              </div>
              <p className="text-[11px] text-[var(--text-3)]">Recovery fallback: {sys.recoveryFallback}</p>
            </section>
          ))}

          {/* Habit Stacks */}
          <section className="cairn-card space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Cue-Action Habit Stacks
            </h4>
            {state.habitStacks.map((st) => (
              <div key={st.id} className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2 text-xs">
                <div>
                  <span className="font-semibold text-[var(--text)]">{st.anchorLabel}</span> →{' '}
                  <span className="text-[var(--ember-text)]">{st.newBehavior}</span>
                </div>
                <button
                  type="button"
                  onClick={() => deleteHabitStack(st.id)}
                  className="text-[10px] font-semibold text-[var(--text-3)]"
                >
                  Remove
                </button>
              </div>
            ))}
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={stackAnchor}
                onChange={(e) => setStackAnchor(e.target.value)}
                placeholder="After I..."
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="text"
                value={stackBehavior}
                onChange={(e) => setStackBehavior(e.target.value)}
                placeholder="I will..."
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
            </div>
            <button
              type="button"
              onClick={() => {
                addHabitStack(stackAnchor, stackBehavior);
                setStackAnchor('');
                setStackBehavior('');
              }}
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Add Stack Link
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUBS: FEYNMAN RECALL & THINGS I LEARNED ==================== */}
      {(hub === 'recall' || hub === 'things_learned') && (
        <div className="space-y-3">
          <section className="cairn-card flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold">
                {hub === 'recall' ? 'Spaced Recall Queue' : 'Things I Learned'}
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                {dueRecall.length} due today · {state.learnedItems.length} total cards
              </p>
            </div>
          </section>

          {state.learnedItems.map((item) => {
            const isDue = item.nextReviewDate <= today;
            const revealed = revealedIds[item.id] ?? false;
            return (
              <section key={item.id} className="cairn-card space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-mono-num text-[10px] font-bold text-[var(--ember-text)]">
                      {isDue ? 'DUE NOW' : `NEXT: ${item.nextReviewDate}`} · {item.intervalDays}d interval
                    </p>
                    <h4 className="text-sm font-semibold">{item.title}</h4>
                  </div>
                </div>
                <p className="text-xs text-[var(--text-2)]">{item.prompt}</p>

                {!revealed ? (
                  <button
                    type="button"
                    onClick={() => setRevealedIds((r) => ({ ...r, [item.id]: true }))}
                    className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                  >
                    Reveal Feynman Answer
                  </button>
                ) : (
                  <div className="space-y-2">
                    <div className="cairn-sunken p-2.5 text-xs text-[var(--text)]">
                      {item.answer || item.takeaway}
                    </div>
                    <div className="grid grid-cols-3 gap-1.5">
                      <button
                        type="button"
                        onClick={() => reviewLearnedItem(item.id, 1)}
                        className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] text-xs font-semibold text-[var(--danger)]"
                      >
                        Again (1d)
                      </button>
                      <button
                        type="button"
                        onClick={() => reviewLearnedItem(item.id, 4)}
                        className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                      >
                        Good
                      </button>
                      <button
                        type="button"
                        onClick={() => reviewLearnedItem(item.id, 5)}
                        className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                      >
                        Easy
                      </button>
                    </div>
                  </div>
                )}
              </section>
            );
          })}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Capture New Principle
            </h4>
            <input
              type="text"
              value={cardTitle}
              onChange={(e) => setCardTitle(e.target.value)}
              placeholder="Concept title..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={cardPrompt}
              onChange={(e) => setCardPrompt(e.target.value)}
              placeholder="Question prompt..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={cardAnswer}
              onChange={(e) => setCardAnswer(e.target.value)}
              placeholder="Simple 1-sentence explanation..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <button
              type="button"
              onClick={() => {
                addLearnedItem(cardTitle, cardAnswer, cardPrompt, cardAnswer, 'learn');
                setCardTitle('');
                setCardPrompt('');
                setCardAnswer('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Add Recall Card
            </button>
          </section>
        </div>
      )}

      {/* ==================== HUB: LIBRARY ==================== */}
      {hub === 'library' && (
        <div className="space-y-3">
          {state.bookResources.map((bk) => {
            const pct = Math.min(100, Math.round((bk.currentPage / Math.max(1, bk.totalPages)) * 100));
            return (
              <section key={bk.id} className="cairn-card space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h4 className="text-sm font-semibold">{bk.title}</h4>
                    <p className="text-xs text-[var(--text-2)]">
                      {bk.author} · {bk.currentPage}/{bk.totalPages} pages ({pct}%)
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => logBookPages(bk.id, 15)}
                    className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    +15 Pages
                  </button>
                </div>
                <div className="h-2 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                  <div className="h-full bg-[var(--ok)]" style={{ width: `${pct}%` }} />
                </div>
                {bk.keyTakeaway && <p className="text-[11px] text-[var(--text-2)]">{bk.keyTakeaway}</p>}
              </section>
            );
          })}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Book</h4>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={bookTitle}
                onChange={(e) => setBookTitle(e.target.value)}
                placeholder="Book title..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="number"
                value={bookPages}
                onChange={(e) => setBookPages(Math.max(20, Number(e.target.value)))}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={bookAuthor}
                onChange={(e) => setBookAuthor(e.target.value)}
                placeholder="Author..."
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <button
                type="button"
                onClick={() => {
                  addBookResource(bookTitle, bookAuthor, bookPages, 'learning');
                  setBookTitle('');
                  setBookAuthor('');
                }}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                Add to Library
              </button>
            </div>
          </section>
        </div>
      )}

      {/* ==================== HUB: CALISTHENICS & BODY ==================== */}
      {hub === 'body' && (
        <div className="space-y-3">
          {state.calisthenicsExercises.map((ex) => (
            <section key={ex.id} className="cairn-card flex items-center justify-between gap-2">
              <div>
                <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                  Lv.{ex.currentLevel} {ex.pattern} · {ex.sessionsCompleted} sessions
                </p>
                <h4 className="text-sm font-semibold">{ex.name}</h4>
                <p className="font-mono-num text-xs text-[var(--text-2)]">Target: {ex.targetReps}</p>
              </div>
              <button
                type="button"
                onClick={() => logCalisthenicsSet(ex.id)}
                className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-2 text-xs font-semibold text-[var(--on-ember)]"
              >
                Log Set ✓
              </button>
            </section>
          ))}
        </div>
      )}

      {/* ==================== HUB: FRANKLIN 13 VIRTUES ==================== */}
      {hub === 'virtues' && (
        <section className="cairn-card space-y-2.5">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold">Benjamin Franklin 13 Virtues</h3>
              <p className="text-xs text-[var(--text-2)]">Tap any virtue upheld cleanly today</p>
            </div>
            <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
              {Object.values(todayVirtues).filter(Boolean).length}/13
            </span>
          </div>
          <div className="grid grid-cols-1 gap-1.5">
            {FRANKLIN_VIRTUES.map((v) => {
              const upheld = Boolean(todayVirtues[v.key]);
              return (
                <button
                  key={v.key}
                  type="button"
                  onClick={() => toggleVirtue(v.key, today)}
                  className={`flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-left text-xs ${
                    upheld
                      ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                  }`}
                >
                  <div>
                    <p className="font-semibold text-[var(--text)]">
                      {v.order}. {v.name}
                    </p>
                    <p className="text-[11px] text-[var(--text-2)]">{v.motto}</p>
                  </div>
                  <Check className={`h-4 w-4 shrink-0 ${upheld ? 'text-[var(--ok)]' : 'opacity-20'}`} />
                </button>
              );
            })}
          </div>
        </section>
      )}
    </div>
  );
};
