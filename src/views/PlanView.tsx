import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  CalendarClock,
  Check,
  Clock,
  Compass,
  Flag,
  Plus,
  Repeat,
  SlidersHorizontal,
  Sparkles,
  Target,
} from 'lucide-react';
import { todayStr } from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type {
  GrowthHubId,
  PlanSectionId,
  SanctuaryRouteId,
  TimeBlockingModeId,
} from '../types';
import { CairnButton, CairnEmptyState } from '../components/DesignPrimitives';
import { GrowthView } from './GrowthView';

const PLAN_SECTIONS: Array<{
  id: PlanSectionId;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'overview', label: 'Command', shortLabel: 'Command', icon: Compass },
  { id: 'timeblocking', label: 'Time Blocks', shortLabel: 'Blocks', icon: Clock },
  { id: 'roadmap', label: 'Roadmap & Cycles', shortLabel: 'Roadmap', icon: Flag },
  { id: 'systems', label: 'Systems & Habits', shortLabel: 'Systems', icon: Repeat },
  { id: 'targets', label: 'Targets & Reviews', shortLabel: 'Targets', icon: Target },
];

export const PlanView: React.FC<{
  section: PlanSectionId;
  onChangeSection: (s: PlanSectionId) => void;
  activeGrowthHub: GrowthHubId;
  onChangeGrowthHub: (h: GrowthHubId) => void;
  onNavigate: (
    route: SanctuaryRouteId,
    hub?: GrowthHubId,
    tbMode?: TimeBlockingModeId
  ) => void;
  onOpenQuickCapture?: () => void;
}> = ({
  section,
  onChangeSection,
  activeGrowthHub,
  onChangeGrowthHub,
  onNavigate,
  onOpenQuickCapture,
}) => {
  const {
    state,
    addFutureHorizonPlan,
    toggleFutureHorizonPlan,
    autoSlotBlock,
    toggleBlockComplete,
    logHabit,
    performDailyShutdown,
  } = useAppStore();

  const today = todayStr();
  const [horizonTitle, setHorizonTitle] = useState('');
  const [horizonDate, setHorizonDate] = useState(today);
  const [reviewDraft, setReviewDraft] = useState(state.dayNotes[today] ?? '');

  const habits = useMemo(
    () => state.nodes.filter((n) => n.nature === 'habit' && !n.archived && !n.isArchived),
    [state.nodes]
  );

  const todayEvents = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const ev of state.ev) {
      if (ev.d === today) counts[ev.n] = (counts[ev.n] ?? 0) + ev.c;
    }
    return counts;
  }, [state.ev, today]);

  const scheduledToday = useMemo(
    () =>
      state.timeBlocks
        .filter((b) => b.date === today && b.inTimeline)
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [state.timeBlocks, today]
  );
  const inboxPool = useMemo(
    () => state.timeBlocks.filter((b) => !b.inTimeline && !b.completed),
    [state.timeBlocks]
  );
  const activeGoals = state.roadmapGoals.filter((g) => g.status === 'active');
  const activeTargets = state.measurableTargets.filter((t) => t.status === 'active');
  const activeSystems = state.systems.filter((s) => s.status === 'active');
  const activeCycles = state.transformationCycles.filter((c) => c.status === 'active');
  const openHorizons = state.futureHorizonPlans.filter((p) => !p.done);
  const milestoneTotals = useMemo(() => {
    let done = 0;
    let total = 0;
    for (const g of activeGoals) {
      total += g.milestones.length;
      done += g.milestones.filter((m) => m.done).length;
    }
    return { done, total };
  }, [activeGoals]);
  const recentDayNotes = useMemo(
    () =>
      Object.entries(state.dayNotes)
        .filter(([, text]) => text.trim().length > 0)
        .sort((a, b) => b[0].localeCompare(a[0]))
        .slice(0, 4),
    [state.dayNotes]
  );

  const roadmapOrCycleHub: GrowthHubId =
    activeGrowthHub === 'studio' ? 'studio' : 'roadmap';

  return (
    <div className="space-y-4">
      {/* Workspace Header & Compact Planning Summary */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="min-w-0">
            <h1 className="font-display text-lg font-semibold tracking-tight text-[var(--text)]">
              Plan Workspace
            </h1>
            <p className="mt-0.5 text-xs text-[var(--text-2)]">
              Coordinate goals, horizons, life systems, habits, and scheduled blocks in one place.
            </p>
          </div>
          <div className="flex shrink-0 flex-wrap items-center gap-2">
            {onOpenQuickCapture && (
              <button
                type="button"
                onClick={onOpenQuickCapture}
                className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
              >
                <Plus className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Capture
              </button>
            )}
            <button
              type="button"
              onClick={() => onNavigate('timeblocking', undefined, 'today')}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Clock className="h-3.5 w-3.5" />
              Open Sky Calendar
            </button>
          </div>
        </div>

        {/* Interactive Summary Metrics */}
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          <button
            type="button"
            onClick={() => onChangeSection('roadmap')}
            className="cairn-sunken p-2.5 text-left transition-colors hover:border-[var(--ember)]"
          >
            <p className="text-[11px] text-[var(--text-2)]">Roadmap &amp; Cycles</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {activeGoals.length} {activeGoals.length === 1 ? 'goal' : 'goals'} · {activeCycles.length}{' '}
              {activeCycles.length === 1 ? 'cycle' : 'cycles'}
            </p>
          </button>
          <button
            type="button"
            onClick={() => onChangeSection('targets')}
            className="cairn-sunken p-2.5 text-left transition-colors hover:border-[var(--ember)]"
          >
            <p className="text-[11px] text-[var(--text-2)]">Measurable Targets</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {activeTargets.length} active
            </p>
          </button>
          <button
            type="button"
            onClick={() => onChangeSection('systems')}
            className="cairn-sunken p-2.5 text-left transition-colors hover:border-[var(--ember)]"
          >
            <p className="text-[11px] text-[var(--text-2)]">Systems &amp; Habits</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {activeSystems.length} sys · {habits.length} habits
            </p>
          </button>
          <button
            type="button"
            onClick={() => onChangeSection('timeblocking')}
            className="cairn-sunken p-2.5 text-left transition-colors hover:border-[var(--ember)]"
          >
            <p className="text-[11px] text-[var(--text-2)]">Today Sky &amp; Pool</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {scheduledToday.length} blocks · {inboxPool.length} pool
            </p>
          </button>
        </div>

        {/* Plan Section Switcher */}
        <div
          role="tablist"
          aria-label="Plan sections"
          className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-5"
        >
          {PLAN_SECTIONS.map((item) => {
            const Icon = item.icon;
            const active = section === item.id;
            return (
              <button
                key={item.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onChangeSection(item.id)}
                className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold transition-colors last:col-span-2 sm:last:col-span-1 ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <Icon className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate lg:hidden">{item.shortLabel}</span>
                <span className="hidden truncate lg:inline">{item.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* SECTION 1: COMMAND OVERVIEW */}
      {section === 'overview' && (
        <div className="space-y-4">
          {/* Canonical Planning Chain (derived from existing records, zero duplicate state) */}
          <section
            aria-label="Planning flow from goals to focus"
            className="cairn-card p-3 sm:p-3.5"
          >
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              <button
                type="button"
                onClick={() => onChangeSection('roadmap')}
                className="cairn-sunken flex min-h-[48px] items-center justify-between gap-2 px-3 py-2 text-left transition-colors hover:border-[var(--ember)]"
              >
                <div className="min-w-0">
                  <p className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
                    1 · Goals
                  </p>
                  <p className="font-mono-num truncate text-xs font-semibold text-[var(--text)]">
                    {activeGoals.length} active
                  </p>
                </div>
                <ArrowRight className="h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => {
                  onChangeGrowthHub('roadmap');
                  onChangeSection('roadmap');
                }}
                className="cairn-sunken flex min-h-[48px] items-center justify-between gap-2 px-3 py-2 text-left transition-colors hover:border-[var(--ember)]"
              >
                <div className="min-w-0">
                  <p className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
                    2 · Milestones
                  </p>
                  <p className="font-mono-num truncate text-xs font-semibold text-[var(--text)]">
                    {milestoneTotals.done}/{milestoneTotals.total} done
                  </p>
                </div>
                <ArrowRight className="h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => onNavigate('timeblocking', undefined, 'inbox')}
                className="cairn-sunken flex min-h-[48px] items-center justify-between gap-2 px-3 py-2 text-left transition-colors hover:border-[var(--ember)]"
              >
                <div className="min-w-0">
                  <p className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
                    3 · Unscheduled
                  </p>
                  <p className="font-mono-num truncate text-xs font-semibold text-[var(--text)]">
                    {inboxPool.length} in pool
                  </p>
                </div>
                <ArrowRight className="h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => onNavigate('timeblocking', undefined, 'today')}
                className="cairn-sunken flex min-h-[48px] items-center justify-between gap-2 px-3 py-2 text-left transition-colors hover:border-[var(--ember)]"
              >
                <div className="min-w-0">
                  <p className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
                    4 · Time Blocks
                  </p>
                  <p className="font-mono-num truncate text-xs font-semibold text-[var(--text)]">
                    {scheduledToday.length} today
                  </p>
                </div>
                <Clock className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" aria-hidden="true" />
              </button>
            </div>
          </section>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
            <div className="space-y-4 lg:col-span-7">
              {/* Active Roadmap & Milestones Snapshot */}
              <section className="cairn-card space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <h2 className="text-sm font-semibold text-[var(--text)]">
                      Active Roadmap Goals &amp; Priorities
                    </h2>
                    <p className="text-[11px] text-[var(--text-2)]">
                      30d, 90d &amp; 1y commitments anchored to Whole-Life domains
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onChangeSection('roadmap')}
                    className="min-h-[36px] text-xs font-semibold text-[var(--ember-text)]"
                  >
                    Manage Roadmap →
                  </button>
                </div>
                {activeGoals.length === 0 ? (
                  <CairnEmptyState
                    title="No active roadmap goals yet"
                    message="Create a 30d, 90d, or yearly goal to anchor milestones and daily blocks."
                    action={
                      <CairnButton onClick={() => onChangeSection('roadmap')}>
                        Open Roadmap &amp; Cycles
                      </CairnButton>
                    }
                  />
                ) : (
                  <div className="space-y-2">
                    {activeGoals.slice(0, 4).map((goal) => {
                      const doneMs = goal.milestones.filter((m) => m.done).length;
                      return (
                      <div
                        key={goal.id}
                        className="cairn-sunken flex items-center justify-between gap-3 p-3"
                      >
                        <div className="min-w-0">
                          <p className="truncate text-xs font-semibold text-[var(--text)]">
                            {goal.title}
                          </p>
                          <p className="mt-0.5 truncate text-[11px] text-[var(--text-2)]">
                            {goal.horizon.toUpperCase()} · {doneMs}/{goal.milestones.length} milestones
                            {goal.why ? ` · ${goal.why}` : ''}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => onChangeSection('roadmap')}
                          className="shrink-0 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1 text-[11px] font-semibold text-[var(--text)]"
                        >
                          Open
                        </button>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>

            {/* Scheduled Today + Flexible Pool */}
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <h2 className="text-sm font-semibold text-[var(--text)]">
                    Today&apos;s Time Blocks &amp; Inbox Pool
                  </h2>
                  <p className="text-[11px] text-[var(--text-2)]">
                    Schedule flexible tasks onto your circadian sky or open full Time Blocking
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('timeblocking', undefined, 'plan')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  Horizon Plan →
                </button>
              </div>
              <div className="space-y-1.5">
                {scheduledToday.slice(0, 4).map((blk) => (
                  <div
                    key={blk.id}
                    className="flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2"
                  >
                    <div className="min-w-0">
                      <p
                        className={`truncate text-xs font-semibold ${
                          blk.completed ? 'text-[var(--text-3)] line-through' : 'text-[var(--text)]'
                        }`}
                      >
                        <span className="font-mono-num mr-1.5 text-[var(--ember-text)]">
                          {blk.scheduledTime}
                        </span>
                        {blk.title}
                      </p>
                      <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                        {blk.estimatedDurationMinutes}m · {blk.energy} energy
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => toggleBlockComplete(blk.id)}
                      className="min-h-[34px] shrink-0 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                    >
                      {blk.completed ? 'Done ✓' : 'Complete'}
                    </button>
                  </div>
                ))}
                {inboxPool.slice(0, 2).map((poolBlk) => (
                  <div
                    key={poolBlk.id}
                    className="flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-dashed border-[var(--line-strong)] bg-[var(--surface)] px-3 py-2"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-xs font-medium text-[var(--text)]">
                        Inbox: {poolBlk.title}
                      </p>
                      <p className="font-mono-num text-[11px] text-[var(--text-3)]">
                        {poolBlk.estimatedDurationMinutes}m unscheduled
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => autoSlotBlock(poolBlk.id, today)}
                      className="min-h-[34px] shrink-0 rounded-[var(--radius-small)] bg-[var(--ember-soft)] px-2.5 text-[11px] font-semibold text-[var(--ember-text)]"
                    >
                      Auto-Slot
                    </button>
                  </div>
                ))}
                {scheduledToday.length === 0 && inboxPool.length === 0 && (
                  <CairnEmptyState
                    title="Today's timeline is open"
                    message="Capture a task or open Time Blocking to schedule your day."
                    action={
                      <CairnButton
                        variant="secondary"
                        onClick={() => onNavigate('timeblocking', undefined, 'today')}
                      >
                        Open Sky Calendar
                      </CairnButton>
                    }
                  />
                )}
              </div>
            </section>
          </div>

          <div className="space-y-4 lg:col-span-5">
            {/* Future Horizon Plans */}
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <CalendarClock className="h-4 w-4 text-[var(--ember-text)]" />
                  <h2 className="text-sm font-semibold text-[var(--text)]">
                    Future Horizon Plans ({openHorizons.length})
                  </h2>
                </div>
              </div>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!horizonTitle.trim()) return;
                  addFutureHorizonPlan(horizonTitle.trim(), horizonDate);
                  setHorizonTitle('');
                }}
                className="flex flex-wrap gap-1.5"
              >
                <input
                  type="text"
                  value={horizonTitle}
                  onChange={(e) => setHorizonTitle(e.target.value)}
                  placeholder="Upcoming event or launch…"
                  className="min-h-[38px] min-w-[160px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
                <input
                  type="date"
                  value={horizonDate}
                  onChange={(e) => setHorizonDate(e.target.value)}
                  aria-label="Horizon date"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                />
                <button
                  type="submit"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Add
                </button>
              </form>
              <div className="space-y-1.5">
                {state.futureHorizonPlans.slice(0, 5).map((plan) => (
                  <button
                    key={plan.id}
                    type="button"
                    onClick={() => toggleFutureHorizonPlan(plan.id)}
                    className="cairn-sunken flex w-full items-center justify-between gap-2 p-2.5 text-left"
                  >
                    <div className="flex min-w-0 items-center gap-2">
                      <span
                        className={`flex h-5 w-5 shrink-0 items-center justify-center rounded border text-[11px] ${
                          plan.done
                            ? 'border-[var(--ok)] bg-[var(--ok-soft)] text-[var(--ok)]'
                            : 'border-[var(--line-strong)] bg-[var(--surface)]'
                        }`}
                      >
                        {plan.done ? <Check className="h-3 w-3" /> : null}
                      </span>
                      <span
                        className={`truncate text-xs ${
                          plan.done ? 'text-[var(--text-3)] line-through' : 'font-medium text-[var(--text)]'
                        }`}
                      >
                        {plan.title}
                      </span>
                    </div>
                    <span className="font-mono-num shrink-0 text-[11px] text-[var(--text-3)]">
                      {plan.startDate}
                    </span>
                  </button>
                ))}
              </div>
            </section>

            {/* Daily Practices Quick Roster */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-[var(--text)]">
                  Habits &amp; Systems Check
                </h2>
                <button
                  type="button"
                  onClick={() => onChangeSection('systems')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  All Systems →
                </button>
              </div>
              <div className="space-y-1.5">
                {habits.slice(0, 4).map((h) => {
                  const done = (todayEvents[h.id] ?? 0) >= h.g;
                  return (
                    <div
                      key={h.id}
                      className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2"
                    >
                      <div className="min-w-0">
                        <p className="truncate text-xs font-semibold text-[var(--text)]">{h.n}</p>
                        {h.anchorCue && (
                          <p className="truncate text-[11px] text-[var(--text-2)]">{h.anchorCue}</p>
                        )}
                      </div>
                      <button
                        type="button"
                        onClick={() => logHabit(h.id)}
                        className="min-h-[32px] shrink-0 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                      >
                        {done ? 'Done ✓' : 'Log'}
                      </button>
                    </div>
                  );
                })}
              </div>
            </section>

            {/* Honest Platform Scope Note */}
            <section className="cairn-sunken space-y-1 p-3 text-[11px] text-[var(--text-2)]">
              <p className="font-semibold text-[var(--text)]">Web Plan Scope</p>
              <p>
                Web Plan unifies Roadmap goals, Transformation cycles, Measurable targets, Future horizons, Life systems, Habits, Time blocks, and Daily shutdown reviews in{' '}
                <code>localStorage</code>. Native Android&apos;s standalone <code>ConnectedTask</code> / <code>ConnectedGoal</code> tables and automated exact alarms are Android-only.
              </p>
            </section>
          </div>
        </div>
        </div>
      )}

      {/* SECTION 2: TIME BLOCKING HUB */}
      {section === 'timeblocking' && (
        <section className="cairn-card space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Time Blocking &amp; Sky Calendar Modes
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Jump straight into the interactive day canvas, week/month horizon, flexible inbox, focus timer, or execution review.
              </p>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('timeblocking', undefined, 'today')}
              className="flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              Launch Full Time Blocking <ArrowRight className="h-3.5 w-3.5" />
            </button>
          </div>

          <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6">
            {(
              [
                { mode: 'today', label: 'Day Canvas', sub: `${scheduledToday.length} blocks today` },
                { mode: 'week', label: 'Week Horizon', sub: '7-day layout' },
                { mode: 'month', label: 'Month View', sub: 'Full calendar grid' },
                { mode: 'inbox', label: 'Inbox Pool', sub: `${inboxPool.length} waiting` },
                { mode: 'now', label: 'Focus Timer', sub: 'Single-task clock' },
                { mode: 'review', label: 'Plan Review', sub: 'Adherence & fit' },
              ] as const
            ).map((card) => (
              <button
                key={card.mode}
                type="button"
                onClick={() => onNavigate('timeblocking', undefined, card.mode)}
                className="cairn-sunken flex min-h-[72px] flex-col justify-between p-3 text-left transition-colors hover:border-[var(--ember)]"
              >
                <p className="text-xs font-semibold text-[var(--text)]">{card.label}</p>
                <p className="font-mono-num text-[11px] text-[var(--text-2)]">{card.sub}</p>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* SECTION 3: ROADMAP, MILESTONES & TRANSFORMATION CYCLES */}
      {section === 'roadmap' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3.5 py-2.5">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
              <span className="text-xs font-semibold text-[var(--text)]">
                Switch between Goal Roadmaps and 7/30/60/90-day Transformation Cycles
              </span>
            </div>
            <div className="flex gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
              <button
                type="button"
                onClick={() => onChangeGrowthHub('roadmap')}
                className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                  roadmapOrCycleHub === 'roadmap'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)]'
                }`}
              >
                Roadmaps ({state.roadmapGoals.length})
              </button>
              <button
                type="button"
                onClick={() => onChangeGrowthHub('studio')}
                className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                  roadmapOrCycleHub === 'studio'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)]'
                }`}
              >
                Cycles ({state.transformationCycles.length})
              </button>
            </div>
          </div>

          <GrowthView
            hub={roadmapOrCycleHub}
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'plan')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
          />
        </div>
      )}

      {/* SECTION 4: SYSTEMS, HABITS & ROUTINES */}
      {section === 'systems' && (
        <div className="space-y-3">
          <GrowthView
            hub="systems"
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
          />
        </div>
      )}

      {/* SECTION 5: MEASURABLE TARGETS & PLANNING REVIEWS */}
      {section === 'targets' && (
        <div className="space-y-4">
          <section className="cairn-card space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-sm font-semibold text-[var(--text)]">
                  Planning Review &amp; Daily Shutdown Log
                </h2>
                <p className="text-[11px] text-[var(--text-2)]">
                  Record what moved the needle today or open Time Blocking&apos;s full execution review.
                </p>
              </div>
              <button
                type="button"
                onClick={() => onNavigate('timeblocking', undefined, 'review')}
                className="flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
              >
                <SlidersHorizontal className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Execution Review
              </button>
            </div>
            <div className="flex flex-col gap-2 sm:flex-row">
              <input
                type="text"
                value={reviewDraft}
                onChange={(e) => setReviewDraft(e.target.value)}
                placeholder="Today's planning review or carry-over note..."
                className="min-h-[40px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
              />
              <button
                type="button"
                onClick={() => performDailyShutdown(today, false, reviewDraft)}
                className="min-h-[40px] shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
              >
                Save Review Note
              </button>
            </div>
            {recentDayNotes.length > 0 && (
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {recentDayNotes.map(([d, note]) => (
                  <div key={d} className="cairn-sunken p-2.5 text-xs">
                    <p className="font-mono-num text-[10px] font-semibold text-[var(--ember-text)]">
                      {d}
                    </p>
                    <p className="mt-0.5 text-[var(--text-2)]">{note}</p>
                  </div>
                ))}
              </div>
            )}
          </section>

          <GrowthView
            hub="lab"
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'plan')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
            initialLabTab="targets"
          />
        </div>
      )}
    </div>
  );
};
