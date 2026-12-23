import React, { useMemo, useState } from 'react';
import {
  BookOpen,
  CalendarClock,
  Check,
  Dumbbell,
  Heart,
  Mic,
  Pause,
  Play,
  Plus,
  SlidersHorizontal,
  Smartphone,
  Sparkles,
  Star,
  Users,
  Video,
} from 'lucide-react';
import { FeynmanStudio } from '../components/FeynmanStudio';
import { MindMapWorkspace } from '../components/MindMapWorkspace';
import {
  CompoundingCurveChart,
  LifeWheelRadar,
} from '../components/SvgVisuals';
import { ClxLearningStudio } from '../components/ClxLearningStudio';
import { VoicePracticeStudio } from '../components/VoicePracticeStudio';
import { WholeLifeDomainsAtlas } from '../components/WholeLifeDomainsAtlas';
import { WorkoutPlayerModal } from '../components/WorkoutPlayerModal';
import { computeMovementReadinessSummary } from '../engines/ecosystemCascadeEngine';
import { getWeeklyFocusedVirtueKey } from '../engines/gamificationEngine';
import { computeMindMapStats } from '../engines/mindMapEngine';
import {
  FRANKLIN_VIRTUES,
  computeCompoundingAnalytics,
  computeExplorationAmbidexterity,
  computeTransformationPortfolioInsight,
  computeTransformationScience,
  daysBetween,
  todayStr,
} from '../engines/scienceAndSky';
import { parseSafeNumberInput } from '../engines/stateSanitizer';
import { useAppStore } from '../store/AppStore';
import type {
  BlockScopeVariant,
  CalisthenicsExercise,
  GrowthHubId,
  RelationshipContact,
  SanctuaryRouteId,
  WorkoutRoutineTemplate,
} from '../types';

const HUB_GROUPS: Array<{ title: string; hubs: Array<{ id: GrowthHubId; label: string }> }> = [
  {
    title: 'Core Practice',
    hubs: [
      { id: 'systems', label: 'Life Systems' },
      { id: 'domains', label: 'Domains' },
      { id: 'mindmap', label: 'Mind Map' },
      { id: 'compounding', label: 'Compounding' },
    ],
  },
  {
    title: 'Goals & Plans',
    hubs: [
      { id: 'roadmap', label: 'Roadmap' },
      { id: 'lab', label: 'Progression Lab' },
      { id: 'studio', label: 'Transformation' },
      { id: 'exploration', label: 'Explorations' },
    ],
  },
  {
    title: 'Learning & Memory',
    hubs: [
      { id: 'things_learned', label: 'Things I Learned' },
      { id: 'recall', label: 'Feynman Recall' },
      { id: 'library', label: 'Library' },
    ],
  },
  {
    title: 'Body & Character',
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
  onNavigateRoute?: (route: SanctuaryRouteId) => void;
  embeddedHeader?: boolean;
  initialLibraryTab?: 'books' | 'videos' | 'clx' | 'voice';
  initialLabTab?: 'targets' | 'skills' | 'digital' | 'impact';
}> = ({
  hub,
  onChangeHub,
  onJumpToSkyCalendar,
  onNavigateRoute,
  embeddedHeader = true,
  initialLibraryTab,
  initialLabTab,
}) => {
  const {
    state,
    logHabit,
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
    toggleBookChapter,
    addBookChapter,
    toggleBookFavorite,
    addBookQuote,
    updateVideoProgress,
    addVideoCourse,
    logCalisthenicsSet,
    addExerciseItem,
    logScreenSession,
    logRelationshipTouchpoint,
    addRelationshipContact,
    addGoodDeed,
    reviewLearnedItem,
    addLearnedItem,
    saveJournalEntry,
    logLifeSystemAction,
    updateSystemStatus,
    reviewLifeSystem,
    toggleVirtue,
    saveVirtueEveningReflection,
    createTimeBlock,
  } = useAppStore();

  const today = todayStr();
  const connectedDomains = state.connectedDomains ?? [];

  const [showAllAreas, setShowAllAreas] = useState(false);

  // Progression Lab sub-tab (matching Native ProgressionLabOverhaul.kt)
  const [labTab, setLabTab] = useState<'targets' | 'skills' | 'digital' | 'impact'>(
    initialLabTab ?? 'targets'
  );
  React.useEffect(() => {
    if (initialLabTab) setLabTab(initialLabTab);
  }, [initialLabTab]);

  // Domains & Transformation state
  const [selectedDomainId, setSelectedDomainId] = useState<string>(
    connectedDomains[0]?.id ?? 'domain_career_earning'
  );
  const selectedDomain =
    connectedDomains.find((d) => d.id === selectedDomainId) ?? connectedDomains[0];

  const [domainFilter, setDomainFilter] = useState<'all' | 'cycle' | 'unmeasured' | 'largest_gap'>('all');
  const [editingScorecardId, setEditingScorecardId] = useState<string | null>(null);
  const [journalDomainId, setJournalDomainId] = useState<string | null>(null);
  const [journalDraft, setJournalDraft] = useState('');
  const [completingCycleId, setCompletingCycleId] = useState<string | null>(null);
  const [cycleNotes, setCycleNotes] = useState('');

  const [cycleDays, setCycleDays] = useState<7 | 30 | 60 | 90>(30);
  const [cycleCue, setCycleCue] = useState('');
  const [selectedCycleDomains, setSelectedCycleDomains] = useState<string[]>(() =>
    connectedDomains.slice(0, 2).map((d) => d.id)
  );

  // Roadmap state
  const [rmTitle, setRmTitle] = useState('');
  const [rmDomainId, setRmDomainId] = useState<string>(
    selectedDomain?.id ?? connectedDomains[0]?.id ?? 'domain_career_earning'
  );
  const [rmHorizon, setRmHorizon] = useState<'30d' | '90d' | '1y'>('30d');
  const [rmWhy, setRmWhy] = useState('');
  const [growthFormError, setGrowthFormError] = useState<Record<string, string>>({});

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

  // Targets / Wellbeing / Impact
  const [tgtTitle, setTgtTitle] = useState('');
  const [tgtUnit, setTgtUnit] = useState('hours');
  const [tgtGoal, setTgtGoal] = useState(25);
  const [tgtDirection, setTgtDirection] = useState<'increase' | 'decrease'>('increase');
  const [contactName, setContactName] = useState('');
  const [contactCircle, setContactCircle] = useState<RelationshipContact['circle']>('close_friend');
  const [contactCadence, setContactCadence] = useState(14);
  const [deedTitle, setDeedTitle] = useState('');
  const [deedRecipient, setDeedRecipient] = useState('');

  // Library (Books, Video Courses, .clx Packs & Local Voice Practice)
  const [libraryTab, setLibraryTab] = useState<'books' | 'videos' | 'clx' | 'voice'>(
    initialLibraryTab ?? 'books'
  );
  React.useEffect(() => {
    if (initialLibraryTab) setLibraryTab(initialLibraryTab);
  }, [initialLibraryTab]);
  const [bookTitle, setBookTitle] = useState('');
  const [bookAuthor, setBookAuthor] = useState('');
  const [bookPages, setBookPages] = useState(240);
  const [expandedBookId, setExpandedBookId] = useState<string | null>(null);
  const [chapterDrafts, setChapterDrafts] = useState<Record<string, string>>({});
  const [quoteDrafts, setQuoteDrafts] = useState<Record<string, string>>({});
  const [vidTitle, setVidTitle] = useState('');
  const [vidInstructor, setVidInstructor] = useState('');
  const [vidPlatform, setVidPlatform] = useState('Course');
  const [vidMinutes, setVidMinutes] = useState(45);

  // Body & Calisthenics Workout Hub
  const [workoutOpen, setWorkoutOpen] = useState(false);
  const [activeRoutine, setActiveRoutine] = useState<WorkoutRoutineTemplate | undefined>(undefined);
  const [exName, setExName] = useState('');
  const [exPattern, setExPattern] = useState<CalisthenicsExercise['pattern']>('push');
  const [exEquip, setExEquip] = useState('Bodyweight');
  const [exSets, setExSets] = useState(3);
  const [exReps, setExReps] = useState(10);

  // Life Systems reviews & contingencies
  const [openContingencyId, setOpenContingencyId] = useState<string | null>(null);
  const [reviewingSystemId, setReviewingSystemId] = useState<string | null>(null);
  const [sysRating, setSysRating] = useState(4);
  const [sysReviewNote, setSysReviewNote] = useState('');

  // Quick SM-2 deck (Things I Learned)
  const [cardTitle, setCardTitle] = useState('');
  const [cardPrompt, setCardPrompt] = useState('');
  const [cardAnswer, setCardAnswer] = useState('');
  const [revealedIds, setRevealedIds] = useState<Record<string, boolean>>({});
  const [stackAnchor, setStackAnchor] = useState('');
  const [stackBehavior, setStackBehavior] = useState('');
  const [screenApp, setScreenApp] = useState('');
  const [screenMins, setScreenMins] = useState(20);
  const [screenIntentional, setScreenIntentional] = useState(true);

  // Virtues reflection
  const existingVirtueRecord = state.virtueRecords.find((r) => r.date === today);
  const [virtueReflection, setVirtueReflection] = useState(
    existingVirtueRecord?.eveningReflection ?? ''
  );
  React.useEffect(() => {
    setVirtueReflection(existingVirtueRecord?.eveningReflection ?? '');
  }, [existingVirtueRecord?.eveningReflection, today]);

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

  const movementSummary = useMemo(
    () =>
      computeMovementReadinessSummary(
        state.calisthenicsExercises,
        state.workoutSessions,
        today
      ),
    [state.calisthenicsExercises, state.workoutSessions, today]
  );

  const mindMapStats = useMemo(
    () => computeMindMapStats(state.nodes, state.habitStacks, state.ev, today),
    [state.nodes, state.habitStacks, state.ev, today]
  );

  const weeklyFocusVirtue = useMemo(() => getWeeklyFocusedVirtueKey(today), [today]);

  const todayVirtues = existingVirtueRecord?.virtues ?? {};
  const dueRecall = state.learnedItems.filter((l) => l.nextReviewDate <= today);
  const habits = state.nodes.filter((n) => n.nature === 'habit' && !n.archived && !n.isArchived);

  const activeHubLabel =
    HUB_GROUPS.flatMap((g) => g.hubs).find((h) => h.id === hub)?.label ?? 'Life Systems';

  return (
    <div className="space-y-3">
      <WorkoutPlayerModal
        open={workoutOpen}
        initialRoutine={activeRoutine}
        onClose={() => setWorkoutOpen(false)}
      />
      {/* 1. Native Life Systems Header + 6 Quick Tabs + Collapsible "All Areas (13)" Drawer */}
      {embeddedHeader && (
      <section className="cairn-card space-y-2.5 !p-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-2.5">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]">
              <SlidersHorizontal className="h-4 w-4 text-[var(--primary)]" />
            </div>
            <div className="min-w-0">
              <h2 className="font-display truncate text-base font-semibold text-[var(--text)]">{activeHubLabel}</h2>
              <p className="truncate text-[11px] text-[var(--text-2)]">
                Connected systems, domains, goals, memory & character
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setShowAllAreas((s) => !s)}
            className="min-h-[36px] shrink-0 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
          >
            {showAllAreas ? 'Hide Menu' : 'All Areas (13)'}
          </button>
        </div>

        {/* 4-Chapter Segmented Selector + Focused Chapter Sub-Tabs */}
        {(() => {
          const activeGroup =
            HUB_GROUPS.find((g) => g.hubs.some((h) => h.id === hub)) ?? HUB_GROUPS[0];
          return (
            <div className="space-y-2 pt-0.5">
              <div className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-4">
                {HUB_GROUPS.map((grp) => {
                  const selected = grp.title === activeGroup.title;
                  return (
                    <button
                      key={grp.title}
                      type="button"
                      onClick={() => {
                        if (!selected && grp.hubs[0]) onChangeHub(grp.hubs[0].id);
                      }}
                      className={`min-h-[34px] rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold transition-all ${
                        selected
                          ? 'bg-[var(--surface)] text-[var(--text)] shadow-xs'
                          : 'text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {grp.title}
                    </button>
                  );
                })}
              </div>

              <div className="flex flex-wrap items-center gap-1.5">
                {activeGroup.hubs.map((p) => {
                  const active = hub === p.id;
                  return (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => onChangeHub(p.id)}
                      className={`min-h-[34px] shrink-0 rounded-[var(--radius-ctrl)] border px-3 text-xs font-medium transition-colors ${
                        active
                          ? 'border-[var(--ember)]/55 bg-[var(--ember-soft)] font-semibold text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)] hover:border-[var(--line-strong)] hover:text-[var(--text)]'
                      }`}
                    >
                      {p.label}
                    </button>
                  );
                })}
              </div>
            </div>
          );
        })()}

        {/* Categorized All Areas (13) Grid matching Native GrowthScreen.kt */}
        {showAllAreas && (
          <div className="space-y-3 border-t border-[var(--line)] pt-2.5">
            {HUB_GROUPS.map((grp) => (
              <div key={grp.title} className="space-y-1.5">
                <p className="text-[11px] font-semibold text-[var(--text-2)]">
                  {grp.title}
                </p>
                <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4">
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
      )}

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
                daysBetween(activeCycle.startDate, today) + 1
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

              <div className="grid grid-cols-1 gap-2.5 lg:grid-cols-2">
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
                          <div className="flex flex-wrap items-center gap-2">
                            <h4 className="text-sm font-semibold text-[var(--text)]">{domain.name}</h4>
                            {inCycle && (
                              <span className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                                · Cycle Focus
                              </span>
                            )}
                            {domain.baseline.status !== 'measured' && (
                              <span className="font-mono-num text-[10px] font-semibold uppercase tracking-wider text-[var(--text-3)]">
                                · Unmeasured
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
                  category:
                    selectedDomain.category === 'vitality' || selectedDomain.key === 'fitness_movement' || selectedDomain.key === 'health'
                      ? 'health'
                      : 'deep-work',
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

          <WholeLifeDomainsAtlas
            onChangeHub={onChangeHub}
            onJumpToSkyCalendar={onJumpToSkyCalendar}
            onNavigateRoute={onNavigateRoute}
          />
        </div>
      )}

      {/* ==================== HUB: CONCEPT ARCHITECTURE MIND MAP STUDIO ==================== */}
      {hub === 'mindmap' && (
        <MindMapWorkspace
          onJumpToSkyCalendar={onJumpToSkyCalendar}
          onNavigateHub={onChangeHub}
        />
      )}

      {/* ==================== HUB: COMPOUNDING ==================== */}
      {hub === 'compounding' && (
        <div className="space-y-3">
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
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
                      className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                    >
                      +1 {m.unit}
                    </button>
                  </div>
                </section>
              );
            })}
          </div>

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
                min={1}
                value={cmpTarget}
                onChange={(e) => setCmpTarget(parseSafeNumberInput(e.target.value, 1, 1, 100_000))}
                aria-label="Target value"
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
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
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
                      className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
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
          </div>

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Roadmap Goal</h4>
            <input
              type="text"
              value={rmTitle}
              onChange={(e) => {
                setRmTitle(e.target.value);
                if (growthFormError.roadmap) setGrowthFormError((p) => ({ ...p, roadmap: '' }));
              }}
              placeholder="Goal title..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              <select
                value={rmHorizon}
                onChange={(e) => setRmHorizon(e.target.value as '30d' | '90d' | '1y')}
                aria-label="Roadmap horizon"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                <option value="30d">30 Days</option>
                <option value="90d">90 Days</option>
                <option value="1y">1 Year</option>
              </select>
              <select
                value={connectedDomains.some((d) => d.id === rmDomainId) ? rmDomainId : (selectedDomain?.id ?? '')}
                onChange={(e) => setRmDomainId(e.target.value)}
                aria-label="Roadmap domain"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
              >
                {connectedDomains.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </select>
              <input
                type="text"
                value={rmWhy}
                onChange={(e) => setRmWhy(e.target.value)}
                placeholder="Why it matters..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
            </div>
            {growthFormError.roadmap && (
              <p role="alert" className="text-xs font-medium text-[var(--danger)]">
                {growthFormError.roadmap}
              </p>
            )}
            <button
              type="button"
              onClick={() => {
                if (!rmTitle.trim()) {
                  setGrowthFormError((p) => ({ ...p, roadmap: 'Enter a goal title before creating a roadmap milestone.' }));
                  return;
                }
                const validDomainId =
                  connectedDomains.find((d) => d.id === rmDomainId)?.id ??
                  selectedDomain?.id ??
                  selectedDomainId;
                setGrowthFormError((p) => ({ ...p, roadmap: '' }));
                addRoadmapGoal(rmTitle, validDomainId, rmHorizon, rmWhy);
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
              <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
                {state.measurableTargets.map((tgt) => {
                  const isDecrease = tgt.direction === 'decrease';
                  const pct = isDecrease
                    ? Math.max(
                        0,
                        Math.min(
                          100,
                          tgt.currentValue <= tgt.targetValue
                            ? 100
                            : Math.round((tgt.targetValue / Math.max(1, tgt.currentValue)) * 100)
                        )
                      )
                    : Math.min(100, Math.round((tgt.currentValue / Math.max(1, tgt.targetValue)) * 100));
                  const onTrackCeiling = isDecrease && tgt.currentValue <= tgt.targetValue;
                  return (
                    <section key={tgt.id} className="cairn-card space-y-2.5">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--text-3)]">
                            {isDecrease ? 'Reduction Ceiling' : 'Growth Target'}
                          </p>
                          <h4 className="text-sm font-semibold">{tgt.title}</h4>
                          <p className="font-mono-num text-xs text-[var(--text-2)]">
                            {isDecrease
                              ? `${tgt.currentValue} / ≤${tgt.targetValue} ${tgt.unit} (${onTrackCeiling ? 'Under ceiling' : 'Above ceiling'})`
                              : `${tgt.currentValue}/${tgt.targetValue} ${tgt.unit} (${pct}%)`}
                          </p>
                        </div>
                        <div className="flex shrink-0 items-center gap-1">
                          {isDecrease && (
                            <button
                              type="button"
                              onClick={() => logTargetProgress(tgt.id, -1)}
                              className="whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ok)] px-2.5 py-1.5 text-xs font-semibold text-white"
                            >
                              -1 {tgt.unit}
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => logTargetProgress(tgt.id, 1)}
                            className={`whitespace-nowrap rounded-[var(--radius-ctrl)] px-2.5 py-1.5 text-xs font-semibold ${
                              isDecrease
                                ? 'border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]'
                                : 'bg-[var(--ember)] text-[var(--on-ember)]'
                            }`}
                          >
                            +1 {tgt.unit}
                          </button>
                        </div>
                      </div>
                      <div className="h-2 overflow-hidden rounded bg-[var(--surface-sunken)]">
                        <div
                          className={`h-full ${isDecrease && !onTrackCeiling ? 'bg-[var(--danger)]' : 'bg-[var(--ember)]'}`}
                          style={{ width: `${pct}%` }}
                        />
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
              </div>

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
                    min={1}
                    value={tgtGoal}
                    onChange={(e) => setTgtGoal(parseSafeNumberInput(e.target.value, 1, 1, 100_000))}
                    aria-label="Target goal value"
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                  />
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <input
                    type="text"
                    value={tgtUnit}
                    onChange={(e) => setTgtUnit(e.target.value)}
                    placeholder="Unit"
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <select
                    value={tgtDirection}
                    onChange={(e) => setTgtDirection(e.target.value as 'increase' | 'decrease')}
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                  >
                    <option value="increase">Grow Upward</option>
                    <option value="decrease">Ceiling Limit</option>
                  </select>
                  <button
                    type="button"
                    onClick={() => {
                      if (!tgtTitle.trim()) return;
                      addMeasurableTarget(tgtTitle, 'focus', tgtUnit, tgtGoal, tgtDirection);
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
            <div className="space-y-3">
              <section className="cairn-card flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap gap-4 font-mono-num text-xs">
                  <div>
                    <p className="text-[10px] font-bold uppercase text-[var(--text-3)]">Active Nodes</p>
                    <p className="text-sm font-bold">{mindMapStats.activeNodeCount}</p>
                  </div>
                  <div>
                    <p className="text-[10px] font-bold uppercase text-[var(--text-3)]">Cross-Links</p>
                    <p className="text-sm font-bold">{mindMapStats.relationshipCount}</p>
                  </div>
                  <div>
                    <p className="text-[10px] font-bold uppercase text-[var(--text-3)]">Active Stakes</p>
                    <p className="text-sm font-bold">
                      {state.habitContracts.filter((c) => c.status === 'active').length}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onChangeHub('mindmap')}
                  className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Open Mind Map Studio
                </button>
              </section>

              <section className="cairn-card space-y-2.5">
                <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                  Skill Mastery & Practice
                </h3>
                <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
                  {state.nodes
                    .filter((n) => n.nature === 'skill' && !n.archived && !n.isArchived)
                    .map((sk) => (
                      <div
                        key={sk.id}
                        className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2.5"
                      >
                        <div className="min-w-0">
                          <p className="truncate text-xs font-semibold text-[var(--text)]">
                            {sk.e} {sk.n}
                          </p>
                          <p className="text-[10px] uppercase text-[var(--ember-text)]">
                            {sk.masteryStage ?? 'novice'}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => logHabit(sk.id)}
                          className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-1.5 text-xs font-semibold text-[var(--on-primary)]"
                        >
                          Practice +15 XP
                        </button>
                      </div>
                    ))}
                </div>
              </section>
            </div>
          )}

          {labTab === 'digital' && (() => {
            const todaySessions = state.screenTimeSessions.filter((s) => s.date === today);
            const driftMinutesToday = todaySessions
              .filter((s) => !s.intentional)
              .reduce((sum, s) => sum + s.minutes, 0);
            const intentionalMinutesToday = todaySessions
              .filter((s) => s.intentional)
              .reduce((sum, s) => sum + s.minutes, 0);
            const ceiling = state.screenTimeSessions.find((s) => s.dailyCeilingMinutes)?.dailyCeilingMinutes ?? 45;
            return (
              <section className="cairn-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                      Digital Wellbeing & Drift Ceiling
                    </h3>
                    <p className="font-mono-num text-xs text-[var(--text-2)]">
                      Today: {driftMinutesToday}m passive drift (ceiling {ceiling}m) · {intentionalMinutesToday}m intentional
                    </p>
                  </div>
                  <span
                    className={`font-mono-num text-xs font-bold ${
                      driftMinutesToday <= ceiling ? 'text-[var(--ok)]' : 'text-[var(--danger)]'
                    }`}
                  >
                    {driftMinutesToday <= ceiling ? 'Within Ceiling' : 'Over Ceiling'}
                  </span>
                </div>
                <div className="h-2 overflow-hidden rounded bg-[var(--surface-sunken)]">
                  <div
                    className={`h-full ${driftMinutesToday <= ceiling ? 'bg-[var(--ok)]' : 'bg-[var(--danger)]'}`}
                    style={{ width: `${Math.min(100, Math.round((driftMinutesToday / Math.max(1, ceiling)) * 100))}%` }}
                  />
                </div>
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
                    min={5}
                    value={screenMins}
                    onChange={(e) => setScreenMins(parseSafeNumberInput(e.target.value, 5, 5, 720))}
                    aria-label="Screen session minutes"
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
                  {state.screenTimeSessions.slice(0, 6).map((s) => (
                    <div key={s.id} className="cairn-sunken flex items-center justify-between px-3 py-2 text-xs">
                      <span>{s.appCategory}</span>
                      <span className="font-mono-num text-[var(--text-2)]">
                        {s.minutes}m · {s.intentional ? 'Intentional' : 'Drift'}
                      </span>
                    </div>
                  ))}
                </div>
              </section>
            );
          })()}

          {labTab === 'impact' && (
            <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
              <section className="cairn-card space-y-2.5">
                <div className="flex items-center gap-1.5">
                  <Users className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                    Relationships & Cadence Check-ins
                  </h3>
                </div>
                {state.relationshipContacts.map((c) => (
                  <div
                    key={c.id}
                    className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="text-xs font-semibold">
                        {c.name}{' '}
                        <span className="text-[10px] font-normal uppercase text-[var(--text-3)]">
                          ({c.circle.replace('_', ' ')})
                        </span>
                      </p>
                      <p className="truncate font-mono-num text-[10px] text-[var(--text-2)]">
                        Last: {c.lastContactDate} · Every {c.cadenceDays}d {c.note ? `· ${c.note}` : ''}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => logRelationshipTouchpoint(c.id)}
                      className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      Checked In
                    </button>
                  </div>
                ))}

                <div className="space-y-2 border-t border-[var(--line)] pt-2">
                  <p className="text-[11px] font-semibold text-[var(--text-2)]">Add Person to Circle</p>
                  <div className="grid grid-cols-3 gap-1.5">
                    <input
                      type="text"
                      value={contactName}
                      onChange={(e) => setContactName(e.target.value)}
                      placeholder="Name..."
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                    />
                    <select
                      value={contactCircle}
                      onChange={(e) => setContactCircle(e.target.value as RelationshipContact['circle'])}
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                    >
                      <option value="family">Family</option>
                      <option value="close_friend">Close Friend</option>
                      <option value="mentor">Mentor</option>
                      <option value="community">Community</option>
                    </select>
                    <input
                      type="number"
                      min={1}
                      max={90}
                      value={contactCadence}
                      onChange={(e) => setContactCadence(parseSafeNumberInput(e.target.value, 1, 1, 90))}
                      title="Days between check-ins"
                      aria-label="Days between check-ins"
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      if (!contactName.trim()) return;
                      addRelationshipContact(contactName, contactCircle, contactCadence);
                      setContactName('');
                    }}
                    className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Add Relationship
                  </button>
                </div>
              </section>

              <section className="cairn-card space-y-2.5">
                <div className="flex items-center gap-1.5">
                  <Heart className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                    Generosity & Good Deeds ({state.goodDeeds.length})
                  </h3>
                </div>
                <div className="space-y-1.5">
                  {state.goodDeeds.slice(0, 6).map((gd) => (
                    <div key={gd.id} className="cairn-sunken px-3 py-2 text-xs">
                      <div className="flex items-center justify-between">
                        <span className="font-semibold text-[var(--text)]">{gd.title}</span>
                        <span className="font-mono-num text-[10px] text-[var(--text-3)]">{gd.date}</span>
                      </div>
                      <p className="text-[11px] text-[var(--text-2)]">For: {gd.recipient}</p>
                    </div>
                  ))}
                  {state.goodDeeds.length === 0 && (
                    <p className="text-xs text-[var(--text-3)]">No acts of generosity logged yet.</p>
                  )}
                </div>
                <div className="space-y-2 border-t border-[var(--line)] pt-2">
                  <input
                    type="text"
                    value={deedTitle}
                    onChange={(e) => setDeedTitle(e.target.value)}
                    placeholder="Helpful act or favor..."
                    className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <div className="flex gap-1.5">
                    <input
                      type="text"
                      value={deedRecipient}
                      onChange={(e) => setDeedRecipient(e.target.value)}
                      placeholder="Who benefited..."
                      className="min-h-[36px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        if (!deedTitle.trim()) return;
                        addGoodDeed(deedTitle, deedRecipient || 'Community');
                        setDeedTitle('');
                        setDeedRecipient('');
                      }}
                      className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      Log Deed
                    </button>
                  </div>
                </div>
              </section>
            </div>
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

          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            {state.explorationItems.map((exp) => (
              <section key={exp.id} className="cairn-card space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                      {exp.status}
                    </span>
                    <h4 className="mt-0.5 text-sm font-semibold">{exp.title}</h4>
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
                    className="min-h-[38px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    Launch 7d Pilot
                  </button>
                  <button
                    type="button"
                    onClick={() => commitExplorationToTarget(exp.id)}
                    className="min-h-[38px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
                  >
                    Commit to Target
                  </button>
                </div>
              </section>
            ))}
          </div>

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
                min={10}
                value={expMins}
                onChange={(e) => setExpMins(parseSafeNumberInput(e.target.value, 10, 10, 480))}
                aria-label="Experiment duration minutes"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            {growthFormError.exploration && (
              <p role="alert" className="text-xs font-medium text-[var(--danger)]">
                {growthFormError.exploration}
              </p>
            )}
            <button
              type="button"
              onClick={() => {
                if (!expTitle.trim()) {
                  setGrowthFormError((p) => ({ ...p, exploration: 'Enter an experiment title before saving.' }));
                  return;
                }
                setGrowthFormError((p) => ({ ...p, exploration: '' }));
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
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            {state.systems.map((sys) => {
              const isPaused = sys.status === 'paused';
              const showContingency = openContingencyId === sys.id;
              const isReviewing = reviewingSystemId === sys.id;
              return (
                <section key={sys.id} className="cairn-card cairn-card-interactive space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <p className="font-mono-num text-[11px] font-medium text-[var(--ember-text)]">
                        {sys.cadence.charAt(0).toUpperCase() + sys.cadence.slice(1)} · {sys.streakDays}d streak · {isPaused ? 'Paused' : 'Active'}
                      </p>
                      <h4 className="font-display mt-0.5 text-base font-semibold text-[var(--text)]">{sys.name}</h4>
                      <p className="text-xs text-[var(--text-2)]">Anchor: {sys.anchorCue}</p>
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() =>
                          updateSystemStatus(
                            sys.id,
                            isPaused ? 'active' : 'paused',
                            isPaused ? undefined : 'Seasonal pause'
                          )
                        }
                        aria-label={isPaused ? `Resume ${sys.name}` : `Pause ${sys.name}`}
                        className="flex min-h-[32px] items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                      >
                        {isPaused ? <Play className="h-3 w-3" /> : <Pause className="h-3 w-3" />}
                        {isPaused ? 'Resume' : 'Pause'}
                      </button>
                      <button
                        type="button"
                        onClick={() => setReviewingSystemId(isReviewing ? null : sys.id)}
                        className="min-h-[32px] whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                      >
                        Review
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-3 gap-2">
                    {(['minimum', 'standard', 'stretch'] as BlockScopeVariant[]).map((lvl) => {
                      const doneToday = sys.lastLoggedDate === today && sys.lastLoggedLevel === lvl;
                      const styleVar =
                        lvl === 'minimum'
                          ? { bg: 'var(--cat-rest-soft)', bd: 'var(--cat-rest-border)' }
                          : lvl === 'standard'
                          ? { bg: 'var(--cat-body-soft)', bd: 'var(--cat-body-border)' }
                          : { bg: 'var(--cat-work-soft)', bd: 'var(--cat-work-border)' };
                      return (
                        <button
                          key={lvl}
                          type="button"
                          onClick={() => logLifeSystemAction(sys.id, lvl)}
                          style={{
                            backgroundColor: doneToday ? 'var(--ok-soft)' : styleVar.bg,
                            borderColor: doneToday ? 'var(--ok)' : styleVar.bd,
                          }}
                          className="min-h-[60px] rounded-xl border p-2.5 text-left text-[11px] transition-transform hover:-translate-y-0.5"
                        >
                          <p className="flex items-center justify-between font-semibold capitalize text-[var(--text)]">
                            <span>{lvl}</span>
                            {doneToday && <Check className="h-3.5 w-3.5 text-[var(--ok)]" />}
                          </p>
                          <p className="mt-0.5 line-clamp-2 text-[10px] leading-snug text-[var(--text-2)]">
                            {lvl === 'minimum'
                              ? sys.minimumAction
                              : lvl === 'standard'
                              ? sys.standardAction
                              : sys.stretchAction}
                          </p>
                        </button>
                      );
                    })}
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-[var(--text-3)]">
                    <span className="truncate">Fallback: {sys.recoveryFallback}</span>
                    {(sys.lowEnergyPlan || sys.travelFallback || sys.interruptionPlan) && (
                      <button
                        type="button"
                        onClick={() => setOpenContingencyId(showContingency ? null : sys.id)}
                        className="shrink-0 whitespace-nowrap font-semibold text-[var(--ember-text)]"
                      >
                        {showContingency ? 'Hide Contingencies' : 'If-Then Plans'}
                      </button>
                    )}
                  </div>

                  {showContingency && (
                    <div className="cairn-sunken space-y-1 p-2.5 text-[11px] text-[var(--text-2)]">
                      {sys.lowEnergyPlan && <p>Low energy: {sys.lowEnergyPlan}</p>}
                      {sys.travelFallback && <p>Travel: {sys.travelFallback}</p>}
                      {sys.interruptionPlan && <p>Interrupted: {sys.interruptionPlan}</p>}
                    </div>
                  )}

                  {isReviewing && (
                    <div className="cairn-sunken space-y-2 p-2.5 text-xs">
                      <div className="flex items-center justify-between">
                        <span className="font-semibold">System Effectiveness (1–5)</span>
                        <div className="flex gap-1">
                          {[1, 2, 3, 4, 5].map((n) => (
                            <button
                              key={n}
                              type="button"
                              onClick={() => setSysRating(n)}
                              className={`h-6 w-6 rounded border font-mono-num text-[11px] font-bold ${
                                sysRating === n
                                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                                  : 'border-[var(--line)] bg-[var(--surface)]'
                              }`}
                            >
                              {n}
                            </button>
                          ))}
                        </div>
                      </div>
                      <div className="flex gap-1.5">
                        <input
                          type="text"
                          value={sysReviewNote}
                          onChange={(e) => setSysReviewNote(e.target.value)}
                          placeholder="What friction or adjustment did you spot?"
                          className="min-h-[34px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                        />
                        <button
                          type="button"
                          onClick={() => {
                            reviewLifeSystem(sys.id, sysRating, sysReviewNote);
                            setSysReviewNote('');
                            setReviewingSystemId(null);
                          }}
                          className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-xs font-semibold text-[var(--on-ember)]"
                        >
                          Save
                        </button>
                      </div>
                    </div>
                  )}
                </section>
              );
            })}
          </div>

          {/* Habit Stacks */}
          <section className="cairn-card space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Cue-Action Habit Stacks
            </h4>
            <div className="grid grid-cols-1 gap-1.5 md:grid-cols-2">
              {state.habitStacks.map((st) => (
                <div key={st.id} className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2 text-xs">
                  <div className="min-w-0 truncate">
                    <span className="font-semibold text-[var(--text)]">{st.anchorLabel}</span> →{' '}
                    <span className="text-[var(--ember-text)]">{st.newBehavior}</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => deleteHabitStack(st.id)}
                    className="shrink-0 text-[10px] font-semibold text-[var(--text-3)] hover:text-[var(--danger)]"
                  >
                    Remove
                  </button>
                </div>
              ))}
            </div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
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
              <button
                type="button"
                onClick={() => {
                  if (!stackAnchor.trim() || !stackBehavior.trim()) {
                    setGrowthFormError((p) => ({ ...p, stack: 'Enter both the anchor cue and the stacked behavior.' }));
                    return;
                  }
                  setGrowthFormError((p) => ({ ...p, stack: '' }));
                  addHabitStack(stackAnchor, stackBehavior);
                  setStackAnchor('');
                  setStackBehavior('');
                }}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-xs font-semibold text-[var(--text)] transition-colors hover:border-[var(--ember)]"
              >
                + Add stack link
              </button>
            </div>
            {growthFormError.stack && (
              <p role="alert" className="text-xs font-medium text-[var(--danger)]">
                {growthFormError.stack}
              </p>
            )}
          </section>
        </div>
      )}

      {/* ==================== HUB: FEYNMAN ACTIVE RECALL STUDIO ==================== */}
      {hub === 'recall' && <FeynmanStudio />}

      {/* ==================== HUB: THINGS I LEARNED (SM-2 FLASHCARD DECK) ==================== */}
      {hub === 'things_learned' && (
        <div className="space-y-3">
          <section className="cairn-card flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-semibold">Things I Learned · Spaced Recall</h3>
              <p className="text-xs text-[var(--text-2)]">
                {dueRecall.length} due today · {state.learnedItems.length} total cards
              </p>
            </div>
            <button
              type="button"
              onClick={() => onChangeHub('recall')}
              className="min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              Open Full Feynman Studio
            </button>
          </section>

          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            {state.learnedItems.map((item) => {
              const isDue = item.nextReviewDate <= today;
              const revealed = revealedIds[item.id] ?? false;
              return (
                <section key={item.id} className="cairn-card space-y-2.5">
                  <div>
                    <p className="font-mono-num text-[10px] font-bold text-[var(--ember-text)]">
                      {isDue ? 'DUE NOW' : `NEXT: ${item.nextReviewDate}`} · {item.intervalDays}d interval
                    </p>
                    <h4 className="text-sm font-semibold">{item.title}</h4>
                  </div>
                  <p className="text-xs text-[var(--text-2)]">{item.prompt}</p>

                  {!revealed ? (
                    <button
                      type="button"
                      onClick={() => setRevealedIds((r) => ({ ...r, [item.id]: true }))}
                      className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                    >
                      Reveal Answer
                    </button>
                  ) : (
                    <div className="space-y-2">
                      <div className="cairn-sunken p-2.5 text-xs text-[var(--text)]">
                        {item.answer || item.takeaway}
                      </div>
                      <div className="grid grid-cols-3 gap-1.5">
                        <button
                          type="button"
                          onClick={() => {
                            reviewLearnedItem(item.id, 1);
                            setRevealedIds((r) => {
                              const next = { ...r };
                              delete next[item.id];
                              return next;
                            });
                          }}
                          className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] text-xs font-semibold text-[var(--danger)]"
                        >
                          Again (1d)
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            reviewLearnedItem(item.id, 4);
                            setRevealedIds((r) => {
                              const next = { ...r };
                              delete next[item.id];
                              return next;
                            });
                          }}
                          className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                        >
                          Good
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            reviewLearnedItem(item.id, 5);
                            setRevealedIds((r) => {
                              const next = { ...r };
                              delete next[item.id];
                              return next;
                            });
                          }}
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
          </div>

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
            {growthFormError.recall && (
              <p role="alert" className="text-xs font-medium text-[var(--danger)]">
                {growthFormError.recall}
              </p>
            )}
            <button
              type="button"
              onClick={() => {
                if (!cardTitle.trim()) {
                  setGrowthFormError((p) => ({ ...p, recall: 'Enter a concept title before adding a recall card.' }));
                  return;
                }
                setGrowthFormError((p) => ({ ...p, recall: '' }));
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

      {/* ==================== HUB: LIBRARY (BOOKS & VIDEO COURSES) ==================== */}
      {hub === 'library' && (
        <div className="space-y-3">
          <div className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-4">
            <button
              type="button"
              onClick={() => setLibraryTab('books')}
              className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                libraryTab === 'books' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <BookOpen className="h-3.5 w-3.5" /> Books ({state.bookResources.length})
            </button>
            <button
              type="button"
              onClick={() => setLibraryTab('videos')}
              className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                libraryTab === 'videos' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <Video className="h-3.5 w-3.5" /> Video Courses ({state.videoResources.length})
            </button>
            <button
              type="button"
              onClick={() => setLibraryTab('clx')}
              className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                libraryTab === 'clx' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <Sparkles className="h-3.5 w-3.5" /> .clx Packs
            </button>
            <button
              type="button"
              onClick={() => setLibraryTab('voice')}
              className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                libraryTab === 'voice' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <Mic className="h-3.5 w-3.5" /> Voice Practice
            </button>
          </div>

          {libraryTab === 'clx' ? (
            <ClxLearningStudio />
          ) : libraryTab === 'voice' ? (
            <VoicePracticeStudio />
          ) : libraryTab === 'books' ? (
            <>
              <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
                {state.bookResources.map((bk) => {
                  const pct = Math.min(100, Math.round((bk.currentPage / Math.max(1, bk.totalPages)) * 100));
                  const isOpen = expandedBookId === bk.id;
                  return (
                    <section key={bk.id} className="cairn-card space-y-2.5">
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <div className="flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => toggleBookFavorite(bk.id)}
                              aria-label={`Favorite ${bk.title}`}
                              className="shrink-0 text-[var(--ember-text)]"
                            >
                              <Star className={`h-3.5 w-3.5 ${bk.favorite ? 'fill-current' : 'opacity-40'}`} />
                            </button>
                            <h4 className="truncate text-sm font-semibold">{bk.title}</h4>
                          </div>
                          <p className="font-mono-num text-xs text-[var(--text-2)]">
                            {bk.author} · {bk.currentPage}/{bk.totalPages} pages ({pct}%)
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => logBookPages(bk.id, 15)}
                          className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                        >
                          +15 Pages
                        </button>
                      </div>
                      <div className="h-2 overflow-hidden rounded bg-[var(--surface-sunken)]">
                        <div className="h-full bg-[var(--ok)]" style={{ width: `${pct}%` }} />
                      </div>
                      {bk.keyTakeaway && <p className="text-[11px] text-[var(--text-2)]">{bk.keyTakeaway}</p>}

                      <div className="flex items-center justify-between text-[11px]">
                        <span className="font-mono-num text-[var(--text-3)]">
                          {bk.chapters.filter((c) => c.read).length}/{bk.chapters.length} chapters · {(bk.quotes ?? []).length} quotes
                        </span>
                        <button
                          type="button"
                          onClick={() => setExpandedBookId(isOpen ? null : bk.id)}
                          className="font-semibold text-[var(--ember-text)]"
                        >
                          {isOpen ? 'Close Notes' : 'Chapters & Quotes'}
                        </button>
                      </div>

                      {isOpen && (
                        <div className="cairn-sunken space-y-2.5 p-2.5 text-xs">
                          <div className="space-y-1">
                            {bk.chapters.map((ch) => (
                              <button
                                key={ch.id}
                                type="button"
                                onClick={() => toggleBookChapter(bk.id, ch.id)}
                                className="flex w-full items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1.5 text-left text-[11px]"
                              >
                                <Check className={`h-3 w-3 shrink-0 ${ch.read ? 'text-[var(--ok)]' : 'opacity-25'}`} />
                                <span className={ch.read ? 'line-through text-[var(--text-3)]' : ''}>{ch.title}</span>
                              </button>
                            ))}
                            <div className="flex gap-1.5 pt-1">
                              <input
                                type="text"
                                value={chapterDrafts[bk.id] ?? ''}
                                onChange={(e) => setChapterDrafts((d) => ({ ...d, [bk.id]: e.target.value }))}
                                placeholder="Add chapter..."
                                className="min-h-[32px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px]"
                              />
                              <button
                                type="button"
                                onClick={() => {
                                  const val = (chapterDrafts[bk.id] ?? '').trim();
                                  if (!val) return;
                                  addBookChapter(bk.id, val, '');
                                  setChapterDrafts((d) => ({ ...d, [bk.id]: '' }));
                                }}
                                className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2.5 text-[11px] font-semibold text-[var(--on-primary)]"
                              >
                                Add
                              </button>
                            </div>
                          </div>

                          <div className="space-y-1 border-t border-[var(--line)] pt-2">
                            {(bk.quotes ?? []).map((q, idx) => (
                              <p key={`${bk.id}_q_${idx}`} className="text-[11px] italic text-[var(--text-2)]">
                                “{q}”
                              </p>
                            ))}
                            <div className="flex gap-1.5">
                              <input
                                type="text"
                                value={quoteDrafts[bk.id] ?? ''}
                                onChange={(e) => setQuoteDrafts((d) => ({ ...d, [bk.id]: e.target.value }))}
                                placeholder="Save memorable quote..."
                                className="min-h-[32px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px]"
                              />
                              <button
                                type="button"
                                onClick={() => {
                                  const q = (quoteDrafts[bk.id] ?? '').trim();
                                  if (!q) return;
                                  addBookQuote(bk.id, q);
                                  setQuoteDrafts((d) => ({ ...d, [bk.id]: '' }));
                                }}
                                className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                              >
                                Save
                              </button>
                            </div>
                          </div>
                        </div>
                      )}
                    </section>
                  );
                })}
              </div>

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
                    min={20}
                    value={bookPages}
                    onChange={(e) => setBookPages(parseSafeNumberInput(e.target.value, 20, 1, 20_000))}
                    aria-label="Total book pages"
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
                    Add Book
                  </button>
                </div>
              </section>
            </>
          ) : (
            <>
              <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
                {state.videoResources.map((vid) => {
                  const pct = Math.min(
                    100,
                    Math.round((vid.watchedSeconds / Math.max(1, vid.durationSeconds)) * 100)
                  );
                  return (
                    <section key={vid.id} className="cairn-card space-y-2">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="text-[10px] font-bold uppercase text-[var(--ember-text)]">
                            {vid.platform} · {vid.completed ? 'Completed' : `${pct}% watched`}
                          </p>
                          <h4 className="text-sm font-semibold">{vid.title}</h4>
                          <p className="font-mono-num text-xs text-[var(--text-2)]">
                            {vid.instructor} · {Math.round(vid.watchedSeconds / 60)}/
                            {Math.round(vid.durationSeconds / 60)} min
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => updateVideoProgress(vid.id, vid.watchedSeconds + 600)}
                          className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                        >
                          +10m Watch
                        </button>
                      </div>
                      <div className="h-2 overflow-hidden rounded bg-[var(--surface-sunken)]">
                        <div className="h-full bg-[var(--primary)]" style={{ width: `${pct}%` }} />
                      </div>
                    </section>
                  );
                })}
              </div>

              <section className="cairn-card space-y-2">
                <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Video Course</h4>
                <div className="grid grid-cols-3 gap-2">
                  <input
                    type="text"
                    value={vidTitle}
                    onChange={(e) => setVidTitle(e.target.value)}
                    placeholder="Course or lecture title..."
                    className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <input
                    type="number"
                    min={5}
                    value={vidMinutes}
                    onChange={(e) => setVidMinutes(parseSafeNumberInput(e.target.value, 5, 1, 2400))}
                    aria-label="Course duration minutes"
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                  />
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <input
                    type="text"
                    value={vidInstructor}
                    onChange={(e) => setVidInstructor(e.target.value)}
                    placeholder="Instructor..."
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <input
                    type="text"
                    value={vidPlatform}
                    onChange={(e) => setVidPlatform(e.target.value)}
                    placeholder="Platform..."
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      if (!vidTitle.trim()) return;
                      addVideoCourse(vidTitle, vidInstructor, vidPlatform, vidMinutes, 'learning');
                      setVidTitle('');
                      setVidInstructor('');
                    }}
                    className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Add Course
                  </button>
                </div>
              </section>
            </>
          )}
        </div>
      )}

      {/* ==================== HUB: CALISTHENICS & WORKOUT PLAYER ==================== */}
      {hub === 'body' && (
        <div className="space-y-3">
          {/* Movement Readiness & WHO Guideline Summary */}
          <section className="cairn-card flex flex-wrap items-center justify-between gap-3">
            <div className="space-y-1">
              <div className="flex items-center gap-1.5">
                <Dumbbell className="h-4 w-4 text-[var(--ember-text)]" />
                <h3 className="text-sm font-semibold">Movement Readiness & Workout Studio</h3>
              </div>
              <p className="font-mono-num text-xs text-[var(--text-2)]">
                {movementSummary.sessionsThisWeek} sessions/7d (WHO 2+ goal:{' '}
                {movementSummary.whoStrengthDaysMet ? 'Met' : 'Build up'}) · Push:Pull {movementSummary.pushPullLabel}
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                setActiveRoutine(state.workoutTemplates[0]);
                setWorkoutOpen(true);
              }}
              className="flex min-h-[40px] items-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Play className="h-3.5 w-3.5" /> Start Workout Player
            </button>
          </section>

          {/* Routine Templates */}
          <section className="cairn-card space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Saved Routines ({state.workoutTemplates.length})
            </h4>
            <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
              {state.workoutTemplates.map((rt) => (
                <div key={rt.id} className="cairn-sunken flex items-center justify-between gap-2 p-3">
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-[var(--text)]">{rt.name}</p>
                    <p className="truncate text-[11px] text-[var(--text-2)]">{rt.description}</p>
                    <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                      {(rt.exercises ?? []).length} exercises · ~{rt.estimatedMinutes}m
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setActiveRoutine(rt);
                      setWorkoutOpen(true);
                    }}
                    className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-1.5 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Launch
                  </button>
                </div>
              ))}
            </div>
          </section>

          {/* Exercise Progression & PR Vault */}
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            {state.calisthenicsExercises.map((ex) => (
              <section key={ex.id} className="cairn-card flex items-start justify-between gap-2">
                <div className="space-y-1">
                  <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                    Lv.{ex.currentLevel} {ex.pattern} · {ex.equipment} · {ex.sessionsCompleted} sessions
                  </p>
                  <h4 className="text-sm font-semibold">{ex.name}</h4>
                  <p className="font-mono-num text-xs text-[var(--text-2)]">
                    Target: {ex.targetReps}
                    {ex.personalBest?.maxReps ? ` · PR ${ex.personalBest.maxReps} reps` : ''}
                    {ex.personalBest?.maxWeightKg ? ` (${ex.personalBest.maxWeightKg}kg)` : ''}
                  </p>
                  {Array.isArray(ex.formCues) && ex.formCues.length > 0 && (
                    <p className="text-[11px] text-[var(--text-3)]">Cue: {ex.formCues[0]}</p>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => logCalisthenicsSet(ex.id)}
                  className="shrink-0 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-2 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Log Set ✓
                </button>
              </section>
            ))}
          </div>

          {/* Add Exercise + Recent Sessions */}
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            <section className="cairn-card space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">Add Exercise</h4>
              <input
                type="text"
                value={exName}
                onChange={(e) => setExName(e.target.value)}
                placeholder="Exercise name (e.g., Bulgarian Split Squat)"
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <div className="grid grid-cols-4 gap-2">
                <select
                  value={exPattern}
                  onChange={(e) => setExPattern(e.target.value as CalisthenicsExercise['pattern'])}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                >
                  <option value="push">Push</option>
                  <option value="pull">Pull</option>
                  <option value="legs">Legs</option>
                  <option value="core">Core</option>
                  <option value="mobility">Mobility</option>
                </select>
                <input
                  type="text"
                  value={exEquip}
                  onChange={(e) => setExEquip(e.target.value)}
                  placeholder="Equipment"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                />
                <input
                  type="number"
                  min={1}
                  value={exSets}
                  onChange={(e) => setExSets(parseSafeNumberInput(e.target.value, 1, 1, 20))}
                  title="Default sets"
                  aria-label="Default sets"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                />
                <input
                  type="number"
                  min={1}
                  value={exReps}
                  onChange={(e) => setExReps(parseSafeNumberInput(e.target.value, 1, 1, 200))}
                  title="Default reps"
                  aria-label="Default reps"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                />
              </div>
              <button
                type="button"
                onClick={() => {
                  if (!exName.trim()) return;
                  addExerciseItem({
                    name: exName,
                    pattern: exPattern,
                    equipment: exEquip || 'Bodyweight',
                    defaultSets: exSets,
                    defaultReps: exReps,
                  });
                  setExName('');
                }}
                className="flex min-h-[38px] w-full items-center justify-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                <Plus className="h-3.5 w-3.5" /> Add Exercise
              </button>
            </section>

            <section className="cairn-card space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
                Recent Sessions ({state.workoutSessions.length})
              </h4>
              {state.workoutSessions.slice(0, 4).map((sess) => (
                <div key={sess.id} className="cairn-sunken px-3 py-2 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold">{sess.routineName}</span>
                    <span className="font-mono-num text-[10px] text-[var(--text-3)]">{sess.date}</span>
                  </div>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    {sess.durationMinutes}m · {sess.totalVolumeReps} reps · RPE {sess.overallRpe}
                    {Array.isArray(sess.newPersonalBests) && sess.newPersonalBests.length > 0
                      ? ` · PR: ${sess.newPersonalBests[0]}`
                      : ''}
                  </p>
                </div>
              ))}
              {state.workoutSessions.length === 0 && (
                <p className="text-xs text-[var(--text-3)]">Complete a routine to record PRs and training volume.</p>
              )}
            </section>
          </div>
        </div>
      )}

      {/* ==================== HUB: FRANKLIN 13 VIRTUES ==================== */}
      {hub === 'virtues' && (
        <section className="cairn-card space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                Week {weeklyFocusVirtue.index + 1} Focus Virtue: {FRANKLIN_VIRTUES[weeklyFocusVirtue.index]?.name ?? 'Temperance'}
              </p>
              <h3 className="text-sm font-semibold">Benjamin Franklin 13 Virtues</h3>
              <p className="text-xs text-[var(--text-2)]">Tap any virtue upheld cleanly today</p>
            </div>
            <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
              {Object.values(todayVirtues).filter(Boolean).length}/13
            </span>
          </div>

          <div className="grid grid-cols-1 gap-1.5 md:grid-cols-2">
            {FRANKLIN_VIRTUES.map((v) => {
              const upheld = Boolean(todayVirtues[v.key]);
              const isWeekFocus = v.key === weeklyFocusVirtue.virtueKey;
              return (
                <button
                  key={v.key}
                  type="button"
                  onClick={() => toggleVirtue(v.key, today)}
                  className={`flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-left text-xs ${
                    upheld
                      ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                      : isWeekFocus
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)]/40'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                  }`}
                >
                  <div>
                    <p className="font-semibold text-[var(--text)]">
                      {v.order}. {v.name}{' '}
                      {isWeekFocus && (
                        <span className="ml-1 text-[10px] font-bold uppercase text-[var(--ember-text)]">
                          · Weekly Focus
                        </span>
                      )}
                    </p>
                    <p className="text-[11px] text-[var(--text-2)]">{v.motto}</p>
                  </div>
                  <Check className={`h-4 w-4 shrink-0 ${upheld ? 'text-[var(--ok)]' : 'opacity-20'}`} />
                </button>
              );
            })}
          </div>

          <div className="space-y-2 border-t border-[var(--line)] pt-2">
            <label className="block text-xs font-semibold text-[var(--text-2)]">
              Franklin Evening Question: What good have I done today?
            </label>
            <div className="flex gap-2">
              <input
                type="text"
                value={virtueReflection}
                onChange={(e) => setVirtueReflection(e.target.value)}
                placeholder="Evening character reflection..."
                className="min-h-[38px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <button
                type="button"
                onClick={() => saveVirtueEveningReflection(virtueReflection, today)}
                className="min-h-[38px] whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
              >
                Save Evening Note
              </button>
            </div>
          </div>
        </section>
      )}
    </div>
  );
};
