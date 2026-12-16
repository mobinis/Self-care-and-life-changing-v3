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

      {/* ==================== HUB: TRANSFORMATION STUDIO ==================== */}
      {hub === 'studio' && (
        <div className="space-y-3">
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <div>
                <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                  Focus Cycles & Momentum
                </p>
                <h3 className="text-sm font-semibold">Transformation Studio</h3>
              </div>
              <span className="rounded bg-[var(--ember-soft)] px-2 py-0.5 font-mono-num text-[11px] font-bold text-[var(--ember-text)]">
                {trScience.stageOfChange}
              </span>
            </div>
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              Measured {trScience.measuredCount}/{trScience.totalDomains} · Energy {trScience.sdt.vitalityPct}% · Confidence{' '}
              {trScience.sdt.competencePct}% · Care {trScience.sdt.relatednessPct}%
            </p>
            <p className="cairn-sunken px-3 py-2 text-xs text-[var(--text)]">
              Highest-leverage focus: <span className="font-semibold text-[var(--ember-text)]">{trScience.combPriority}</span>
            </p>
          </section>

          {/* Active Transformation Cycles with Bundle Generator */}
          {state.transformationCycles.map((cyc) => (
            <section key={cyc.id} className="cairn-card space-y-2 border-[var(--ember)]/40 bg-[var(--ember-soft)]/50">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <p className="font-mono-num text-[10px] font-bold text-[var(--ember-text)]">
                    {cyc.durationDays}-DAY CYCLE · {cyc.status.toUpperCase()}
                  </p>
                  <h4 className="text-sm font-semibold text-[var(--text)]">{cyc.title}</h4>
                  <p className="text-xs text-[var(--text-2)]">{cyc.weeklyFocusCue}</p>
                </div>
              </div>
              {cyc.status === 'active' && (
                <div className="grid grid-cols-2 gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      generateCycleActionBundle(cyc.id);
                      onJumpToSkyCalendar();
                    }}
                    className="flex min-h-[38px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <CalendarClock className="h-3.5 w-3.5" /> Bundle to Sky
                  </button>
                  <button
                    type="button"
                    onClick={() => completeTransformationCycle(cyc.id, 'Completed with momentum')}
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold"
                  >
                    Complete Cycle
                  </button>
                </div>
              )}
            </section>
          ))}

          {/* Launch New Focus Cycle */}
          <section className="cairn-card space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Start New Transformation Cycle
            </h4>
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
                startTransformationCycle(selectedCycleDomains, cycleDays, cycleCue || 'Protect first morning block daily');
                setCycleCue('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Launch {cycleDays}-Day Cycle
            </button>
          </section>
        </div>
      )}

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
