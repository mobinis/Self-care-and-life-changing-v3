import React, { useMemo, useState } from 'react';
import {
  BookMarked,
  Brain,
  Calendar,
  Check,
  Clock,
  Flame,
  Play,
  Plus,
  Shield,
  Sparkles,
  Timer,
  Wind,
} from 'lucide-react';
import { bandCssColor } from '../components/SvgVisuals';
import {
  calculateEndTime,
  computeCircadianFitPct,
  computeProgression,
  formatMinutes,
  parseTimeToMinutes,
  resolveCurrentSkyPhase,
  todayStr,
} from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockingModeId } from '../types';

export const TodayView: React.FC<{
  onNavigate: (route: SanctuaryRouteId, hub?: GrowthHubId, tbMode?: TimeBlockingModeId) => void;
  onOpenBreathPacer: () => void;
}> = ({ onNavigate, onOpenBreathPacer }) => {
  const {
    state,
    toggleMvdMode,
    logHabit,
    addHabit,
    toggleBlockComplete,
    startFocusTimer,
    updateBlock,
    autoSlotBlock,
    createTimeBlock,
    logLifeSystemAction,
    toggleFutureHorizonPlan,
    runOfflinePlugin,
    showToast,
  } = useAppStore();

  const [addingHabit, setAddingHabit] = useState(false);
  const [newHabitName, setNewHabitName] = useState('');
  const [newHabitPillar, setNewHabitPillar] = useState('work');
  const [newHabitCue, setNewHabitCue] = useState('');

  const today = todayStr();
  const now = new Date();
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const dateFmt = now.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
  const greeting =
    now.getHours() < 12 ? 'Good morning' : now.getHours() < 17 ? 'Good afternoon' : 'Good evening';

  const { band } = resolveCurrentSkyPhase(nowMinutes, state.circadianConfig);
  const prog = useMemo(() => computeProgression(state.ev), [state.ev]);
  const isLowEnergy = state.lowEnergyMode || state.mvdModeEnabled;

  const todayEvents = useMemo(() => state.ev.filter((e) => e.d === today), [state.ev, today]);
  const habitCounts = useMemo(() => {
    const map: Record<string, number> = {};
    for (const e of todayEvents) {
      map[e.n] = (map[e.n] ?? 0) + e.c;
    }
    return map;
  }, [todayEvents]);

  const allHabits = useMemo(
    () => state.nodes.filter((n) => n.nature === 'habit' && !n.archived),
    [state.nodes]
  );
  const visibleHabits = useMemo(
    () => (isLowEnergy ? allHabits.filter((h) => h.isEssentialMvd) : allHabits),
    [allHabits, isLowEnergy]
  );
  const habitsDone = allHabits.filter((h) => (habitCounts[h.id] ?? 0) >= h.g).length;

  const todayBlocks = useMemo(
    () =>
      state.timeBlocks
        .filter((b) => b.date === today && b.inTimeline && b.status !== 'skipped')
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [state.timeBlocks, today]
  );
  const skyFit = useMemo(
    () => computeCircadianFitPct(todayBlocks, state.circadianConfig),
    [todayBlocks, state.circadianConfig]
  );

  const focalBlock = useMemo(() => {
    const open = todayBlocks.filter((b) => !b.completed);
    return (
      open.find((b) => {
        const s = parseTimeToMinutes(b.scheduledTime);
        return nowMinutes >= s && nowMinutes < s + b.estimatedDurationMinutes;
      }) ?? open[0]
    );
  }, [todayBlocks, nowMinutes]);

  const primarySystem = state.systems[0];
  const dueRecallCount = state.learnedItems.filter((l) => l.nextReviewDate <= today).length;
  const activePlugins = state.plugins.filter((p) => p.enabled && p.slot === 'today');

  // Streak calculation across last 14 days
  const streakDays = useMemo(() => {
    const activeDates = new Set(state.ev.map((e) => e.d));
    let streak = 0;
    const cursor = new Date(now);
    for (let i = 0; i < 30; i++) {
      const iso = `${cursor.getFullYear()}-${String(cursor.getMonth() + 1).padStart(2, '0')}-${String(
        cursor.getDate()
      ).padStart(2, '0')}`;
      if (activeDates.has(iso)) streak++;
      else if (i > 0) break;
      cursor.setDate(cursor.getDate() - 1);
    }
    return Math.max(1, streak);
  }, [state.ev]);

  const stateHeadline = focalBlock
    ? `Focus now: ${focalBlock.title}`
    : todayBlocks.length > 0
    ? 'All scheduled sky blocks complete'
    : 'Shape a calm day';

  const stateSubcopy = focalBlock
    ? `${focalBlock.scheduledTime}–${focalBlock.plannedEndTime} · ${band.shortLabel} (${skyFit}% sky alignment)`
    : `${habitsDone}/${allHabits.length} practices complete · ${dueRecallCount} recall cards due`;

  return (
    <div className="space-y-3">
      {/* 1. MVD / Low-Energy Banner (Exact Native condition) */}
      {isLowEnergy && (
        <section className="cairn-card flex items-center justify-between gap-3 border-[var(--ember)]/40 bg-[var(--ember-soft)]">
          <div className="flex items-start gap-2.5">
            <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-[var(--ember-text)]" />
            <div>
              <p className="text-xs font-bold text-[var(--text)]">Minimum Viable Day active</p>
              <p className="text-[11px] text-[var(--text-2)]">Keeping scope focused on essentials only.</p>
            </div>
          </div>
          <button
            type="button"
            onClick={toggleMvdMode}
            className="shrink-0 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 py-1.5 text-xs font-semibold"
          >
            Turn Off
          </button>
        </section>
      )}

      {/* 2. Greeting & Focus Command Card (Exact Native TodayScreen Top Card) */}
      <section className="cairn-card space-y-3">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <div className="flex items-center gap-1.5 text-[var(--ember-text)]">
              <Calendar className="h-3.5 w-3.5" />
              <span className="text-xs font-semibold">{dateFmt}</span>
            </div>
            <p className="text-[11px] text-[var(--text-2)]">
              {greeting} · Lv.{prog.level} {prog.rankTitle}
            </p>
            <h2 className="font-display text-lg font-semibold leading-snug text-[var(--text)]">
              {stateHeadline}
            </h2>
            <p className="text-xs text-[var(--text-2)]">{stateSubcopy}</p>
          </div>

          <div className="flex shrink-0 flex-col items-end gap-1.5">
            <div className="cairn-sunken flex items-center gap-1.5 px-2.5 py-1.5">
              <Flame className="h-4 w-4 text-[var(--ember)]" />
              <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">{streakDays}d</span>
            </div>
            <span className="font-mono-num text-[10px] font-semibold text-[var(--text-3)]">
              {prog.totalXp} XP
            </span>
          </div>
        </div>

        {/* Active Timer Banner inside Command Center */}
        {state.activeTimer && (
          <div className="cairn-sunken flex items-center justify-between gap-2 border-[var(--ember)]/45 p-2.5">
            <div className="flex min-w-0 items-center gap-2">
              <Timer className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
              <span className="truncate font-mono-num text-xs font-semibold text-[var(--text)]">
                {state.activeTimer.phase === 'paused' ? 'Paused' : 'Running'} ·{' '}
                {String(Math.floor(state.activeTimer.remainingSeconds / 60)).padStart(2, '0')}:
                {String(state.activeTimer.remainingSeconds % 60).padStart(2, '0')} · {state.activeTimer.title}
              </span>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('timeblocking', undefined, 'now')}
              className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 py-1 text-[11px] font-semibold text-[var(--on-ember)]"
            >
              Open Timer
            </button>
          </div>
        )}
      </section>

      {/* 3. Today's Primary Life System Card */}
      {primarySystem && (
        <section className="cairn-card space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
                Primary Life System · {primarySystem.streakDays}d streak
              </p>
              <h3 className="text-sm font-semibold text-[var(--text)]">{primarySystem.name}</h3>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('growth', 'systems')}
              className="text-xs font-semibold text-[var(--ember-text)]"
            >
              All Systems →
            </button>
          </div>
          <p className="text-[11px] text-[var(--text-2)]">Cue: {primarySystem.anchorCue}</p>
          <div className="grid grid-cols-3 gap-1.5">
            {(
              [
                { level: 'minimum', label: 'Minimum', sub: primarySystem.minimumAction },
                { level: 'standard', label: 'Standard', sub: primarySystem.standardAction },
                { level: 'stretch', label: 'Stretch', sub: primarySystem.stretchAction },
              ] as const
            ).map((opt) => {
              const activeToday =
                primarySystem.lastLoggedDate === today && primarySystem.lastLoggedLevel === opt.level;
              return (
                <button
                  key={opt.level}
                  type="button"
                  onClick={() => logLifeSystemAction(primarySystem.id, opt.level)}
                  className={`flex min-h-[48px] flex-col items-start justify-center rounded-[var(--radius-ctrl)] border p-2 text-left transition-colors ${
                    activeToday
                      ? 'border-[var(--ok)] bg-[var(--ok-soft)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--ember)]'
                  }`}
                >
                  <span className="text-[11px] font-bold text-[var(--text)]">{opt.label}</span>
                  <span className="line-clamp-1 text-[10px] text-[var(--text-2)]">{opt.sub}</span>
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* 4. Unified Agenda (Option D) */}
      <section
        style={{
          background: `linear-gradient(145deg, ${bandCssColor(band.id)} 0%, var(--surface) 80%)`,
        }}
        className="cairn-card space-y-3.5"
      >
        <div className="flex items-center justify-between">
          <div>
            <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
              Sky Agenda · {band.shortLabel} ({skyFit}% fit)
            </p>
            <h3 className="text-sm font-semibold text-[var(--text)]">Unified Day Schedule</h3>
          </div>
          <button
            type="button"
            onClick={() => onNavigate('timeblocking', undefined, 'plan')}
            className="text-xs font-semibold text-[var(--ember-text)]"
          >
            Horizon Plan →
          </button>
        </div>

        {/* 4A. Context-Aware "Next Best Step" Recommendation Card */}
        {(() => {
          const activeBlock = state.activeTimer
            ? state.timeBlocks.find((b) => b.id === state.activeTimer?.blockId)
            : null;
          const openBlocks = todayBlocks.filter((b) => !b.completed);
          const overdueBlock = openBlocks.find((b) => {
            const endMin = parseTimeToMinutes(b.scheduledTime) + b.estimatedDurationMinutes;
            return nowMinutes > endMin;
          });
          const unscheduledPool = state.timeBlocks.filter((b) => !b.inTimeline && !b.completed);

          let recTitle = 'Plan Next Focus';
          let recSub = 'Your schedule is clear. Place a high-energy focus block.';
          let recBadge = 'HORIZON CLEAR';
          let recAction = () => onNavigate('timeblocking', undefined, 'plan');
          let recBtnLabel = '+ Add Focus Block';

          if (activeBlock) {
            recTitle = `In Progress: ${activeBlock.title}`;
            recSub = `Active timer running (${formatMinutes(activeBlock.estimatedDurationMinutes)} total). Protect your focus.`;
            recBadge = 'ACTIVE NOW';
            recAction = () => onNavigate('timeblocking', undefined, 'now');
            recBtnLabel = 'Open Focus Timer';
          } else if (overdueBlock) {
            recTitle = `Recovery Cushion: ${overdueBlock.title}`;
            recSub = 'Slip happens naturally. Add a 15m transition buffer or slide to next open slot.';
            recBadge = 'RECOVERY';
            recAction = () => {
              const newStart = formatMinutes(nowMinutes + 5);
              updateBlock(overdueBlock.id, {
                scheduledTime: newStart,
                plannedEndTime: calculateEndTime(newStart, overdueBlock.estimatedDurationMinutes),
              });
              showToast('Adjusted block forward 15m buffer');
            };
            recBtnLabel = 'Slide +15m Cushion';
          } else if (focalBlock) {
            recTitle = `Next Best Step: ${focalBlock.title}`;
            recSub = `Scheduled at ${focalBlock.scheduledTime} (${focalBlock.estimatedDurationMinutes}m). Ready to engage.`;
            recBadge = 'UP NEXT';
            recAction = () => {
              startFocusTimer(focalBlock.id);
              onNavigate('timeblocking', undefined, 'now');
            };
            recBtnLabel = 'Start Focus';
          } else if (unscheduledPool.length > 0) {
            const firstPool = unscheduledPool[0];
            recTitle = `Unscheduled: ${firstPool.title}`;
            recSub = 'Flexible task available in pool. Auto-slot into next free horizon space.';
            recBadge = 'INBOX POOL';
            recAction = () => {
              autoSlotBlock(firstPool.id, today);
              showToast('Auto-slotted into next free slot');
            };
            recBtnLabel = 'Slot into Next Gap';
          } else if (todayBlocks.length > 0 && openBlocks.length === 0) {
            recTitle = 'All Scheduled Blocks Complete';
            recSub = 'Day rhythm fulfilled. Take a rest transition or review your reflections.';
            recBadge = 'DAY FULFILLED';
            recAction = () => onNavigate('reflect');
            recBtnLabel = 'Daily Reflection';
          }

          return (
            <div className="rounded-[var(--radius-ctrl)] border border-[var(--ember)]/45 bg-[var(--surface)]/95 p-3 shadow-xs">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="flex items-center gap-1.5">
                    <Sparkles className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                    <span className="rounded bg-[var(--ember-soft)] px-1.5 py-0.5 text-[9px] font-bold text-[var(--ember-text)]">
                      {recBadge}
                    </span>
                  </div>
                  <h4 className="mt-1 text-sm font-semibold text-[var(--text)]">{recTitle}</h4>
                  <p className="mt-0.5 text-xs text-[var(--text-2)]">{recSub}</p>
                </div>
              </div>
              <div className="mt-3 flex items-center gap-2">
                <button
                  type="button"
                  onClick={recAction}
                  className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)] transition-opacity hover:opacity-95"
                >
                  <Play className="h-3.5 w-3.5" />
                  {recBtnLabel}
                </button>
                {overdueBlock && (
                  <button
                    type="button"
                    onClick={() => toggleBlockComplete(overdueBlock.id)}
                    className="flex min-h-[44px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                  >
                    <Check className="h-3.5 w-3.5 text-[var(--ok)]" />
                    Mark Done
                  </button>
                )}
              </div>
            </div>
          );
        })()}

        {/* 4B. Morning / Afternoon / Evening Grouped Agenda Stream */}
        <div className="space-y-3">
          {[
            { id: 'morning', label: 'Morning Agenda', startMin: 360, endMin: 720, defaultSlot: '09:00' },
            { id: 'afternoon', label: 'Afternoon Agenda', startMin: 720, endMin: 1080, defaultSlot: '14:00' },
            { id: 'evening', label: 'Evening & Night', startMin: 1080, endMin: 1440, defaultSlot: '19:00' },
          ].map((period) => {
            const periodBlocks = todayBlocks.filter((b) => {
              const m = parseTimeToMinutes(b.scheduledTime);
              return m >= period.startMin && m < period.endMin;
            });
            const periodMins = periodBlocks.reduce((s, b) => s + b.estimatedDurationMinutes, 0);

            return (
              <div key={period.id} className="space-y-1.5">
                <div className="flex items-center justify-between px-1">
                  <span className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-2)]">
                    {period.label} · {periodBlocks.length} ({formatMinutes(periodMins)})
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      createTimeBlock({
                        title: 'Focus Block',
                        date: today,
                        scheduledTime: period.defaultSlot,
                        durationMinutes: 45,
                        category: 'deep-work',
                        energy: 'deep',
                        inTimeline: true,
                      });
                      showToast(`Added block at ${period.defaultSlot}`);
                    }}
                    className="text-[10px] font-semibold text-[var(--ember-text)]"
                  >
                    + Place at {period.defaultSlot}
                  </button>
                </div>

                {periodBlocks.length === 0 ? (
                  <div className="flex min-h-[44px] items-center justify-between rounded-[var(--radius-ctrl)] border border-dashed border-[var(--line)] bg-[var(--surface)]/60 px-3 py-2 text-xs text-[var(--text-3)]">
                    <span>Open horizon · No blocks scheduled</span>
                    <button
                      type="button"
                      onClick={() => {
                        createTimeBlock({
                          title: 'New Block',
                          date: today,
                          scheduledTime: period.defaultSlot,
                          durationMinutes: 30,
                          category: 'deep-work',
                          energy: 'deep',
                          inTimeline: true,
                        });
                      }}
                      className="text-[11px] font-semibold text-[var(--ember-text)]"
                    >
                      + Schedule
                    </button>
                  </div>
                ) : (
                  <div className="space-y-1.5">
                    {periodBlocks.map((blk, idx) => {
                      const prevBlk = periodBlocks[idx - 1];
                      const startM = parseTimeToMinutes(blk.scheduledTime);
                      const prevEndM = prevBlk
                        ? parseTimeToMinutes(prevBlk.scheduledTime) + prevBlk.estimatedDurationMinutes
                        : null;
                      const hasBufferGap = prevEndM !== null && startM - prevEndM >= 15;

                      return (
                        <React.Fragment key={blk.id}>
                          {/* Auto-cushion transition buffer */}
                          {hasBufferGap && (
                            <div className="flex items-center justify-between rounded-md border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-[11px] text-[var(--text-2)]">
                              <span className="flex items-center gap-1.5">
                                <Shield className="h-3 w-3 text-[var(--ok)]" />
                                {formatMinutes(prevEndM!)}–{formatMinutes(startM)} · Transition cushion ({startM - prevEndM!}m)
                              </span>
                              <button
                                type="button"
                                onClick={() => {
                                  createTimeBlock({
                                    title: 'Rest & Recover',
                                    date: today,
                                    scheduledTime: formatMinutes(prevEndM!),
                                    durationMinutes: startM - prevEndM!,
                                    category: 'rest',
                                    energy: 'calm',
                                    inTimeline: true,
                                  });
                                }}
                                className="text-[10px] font-semibold text-[var(--ember-text)]"
                              >
                                + Fill
                              </button>
                            </div>
                          )}

                          {/* Block Item Card */}
                          <div
                            className={`rounded-[var(--radius-ctrl)] border p-2.5 transition-colors ${
                              blk.completed
                                ? 'border-[var(--line)] bg-[var(--surface)]/70 opacity-75'
                                : 'border-[var(--line-strong)] bg-[var(--surface)]'
                            }`}
                          >
                            <div className="flex items-start justify-between gap-2">
                              <div className="min-w-0">
                                <div className="flex items-center gap-1.5">
                                  <span
                                    className={`inline-block h-2 w-2 rounded-full ${
                                      blk.completed
                                        ? 'bg-[var(--ok)]'
                                        : blk.category === 'deep-work'
                                        ? 'bg-[var(--ember)]'
                                        : 'bg-[var(--line-strong)]'
                                    }`}
                                  />
                                  <span className="font-mono-num text-[11px] font-semibold text-[var(--text-2)]">
                                    {blk.scheduledTime}–{blk.plannedEndTime} · {blk.estimatedDurationMinutes}m
                                  </span>
                                  {blk.completed && (
                                    <span className="rounded bg-[var(--ok-soft)] px-1.5 py-0.2 text-[9px] font-bold text-[var(--ok)]">
                                      DONE
                                    </span>
                                  )}
                                </div>
                                <h4
                                  className={`mt-0.5 text-xs font-semibold ${
                                    blk.completed ? 'line-through text-[var(--text-3)]' : 'text-[var(--text)]'
                                  }`}
                                >
                                  {blk.title}
                                </h4>
                              </div>

                              <div className="flex items-center gap-1 shrink-0">
                                {!blk.completed && (
                                  <button
                                    type="button"
                                    onClick={() => {
                                      startFocusTimer(blk.id);
                                      onNavigate('timeblocking', undefined, 'now');
                                    }}
                                    className="flex min-h-[36px] items-center gap-1 rounded-md bg-[var(--ember)] px-2.5 text-[11px] font-semibold text-[var(--on-ember)]"
                                  >
                                    <Play className="h-3 w-3" /> Start
                                  </button>
                                )}
                                <button
                                  type="button"
                                  onClick={() => toggleBlockComplete(blk.id)}
                                  className="flex min-h-[36px] min-w-[36px] items-center justify-center rounded-md border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                                  title={blk.completed ? 'Mark open' : 'Mark completed'}
                                >
                                  <Check
                                    className={`h-3.5 w-3.5 ${
                                      blk.completed ? 'text-[var(--ok)]' : 'text-[var(--text-3)]'
                                    }`}
                                  />
                                </button>
                                {!blk.completed && (
                                  <button
                                    type="button"
                                    onClick={() => {
                                      const nextStart = formatMinutes(parseTimeToMinutes(blk.scheduledTime) + 30);
                                      updateBlock(blk.id, {
                                        scheduledTime: nextStart,
                                        plannedEndTime: calculateEndTime(nextStart, blk.estimatedDurationMinutes),
                                      });
                                      showToast('Slid block +30m');
                                    }}
                                    className="flex min-h-[36px] items-center rounded-md border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[10px] font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                                    title="Slide +30m"
                                  >
                                    +30m
                                  </button>
                                )}
                              </div>
                            </div>
                          </div>
                        </React.Fragment>
                      );
                    })}
                  </div>
                )}
              </div>
            );
          })}
        </div>

        {/* 4C. Day Balance & Quick Add Row */}
        <div className="flex items-center gap-2 pt-1">
          <button
            type="button"
            onClick={() => onNavigate('timeblocking', undefined, 'plan')}
            className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text)]"
          >
            <Clock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Open Full Horizon Plan
          </button>
          <button
            type="button"
            onClick={() => {
              createTimeBlock({
                title: 'New Focus Block',
                date: today,
                scheduledTime: formatMinutes(Math.max(540, nowMinutes + 10)),
                durationMinutes: 45,
                category: 'deep-work',
                energy: 'deep',
                inTimeline: true,
              });
              showToast('Added focus block to today');
            }}
            className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--surface)] border border-[var(--line-strong)] px-3 text-xs font-semibold text-[var(--text)]"
          >
            <Plus className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Add Block
          </button>
        </div>
      </section>

      {/* 5. Daily Practices / Habits Card */}
      <section className="cairn-card space-y-2.5">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
              Daily Practices ({habitsDone}/{allHabits.length})
            </p>
            <h3 className="text-sm font-semibold text-[var(--text)]">Steady Anchors</h3>
          </div>
          <button
            type="button"
            onClick={() => setAddingHabit((a) => !a)}
            className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
          >
            <Plus className="h-3.5 w-3.5" /> Add
          </button>
        </div>

        {addingHabit && (
          <div className="cairn-sunken space-y-2 p-2.5">
            <input
              type="text"
              value={newHabitName}
              onChange={(e) => setNewHabitName(e.target.value)}
              placeholder="Practice name (e.g., 15m Evening Reading)"
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs"
            />
            <div className="grid grid-cols-2 gap-2">
              <select
                value={newHabitPillar}
                onChange={(e) => setNewHabitPillar(e.target.value)}
                className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
              >
                <option value="body">Body</option>
                <option value="work">Craft & Focus</option>
                <option value="learn">Study</option>
                <option value="mind">Calm</option>
                <option value="rest">Rest</option>
              </select>
              <input
                type="text"
                value={newHabitCue}
                onChange={(e) => setNewHabitCue(e.target.value)}
                placeholder="Cue (e.g., After lunch)"
                className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
              />
            </div>
            <button
              type="button"
              onClick={() => {
                if (!newHabitName.trim()) return;
                addHabit(newHabitName, newHabitPillar, newHabitCue, true);
                setNewHabitName('');
                setNewHabitCue('');
                setAddingHabit(false);
              }}
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Save Practice
            </button>
          </div>
        )}

        <div className="space-y-2">
          {visibleHabits.map((h) => {
            const count = habitCounts[h.id] ?? 0;
            const done = count >= h.g;
            return (
              <div
                key={h.id}
                className={`flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2.5 ${
                  done
                    ? 'border-[var(--ok)]/40 bg-[var(--ok-soft)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  <span className="text-base">{h.e}</span>
                  <div className="min-w-0">
                    <p
                      className={`truncate text-xs font-semibold ${
                        done ? 'text-[var(--ok)]' : 'text-[var(--text)]'
                      }`}
                    >
                      {h.n}
                    </p>
                    {h.anchorCue && (
                      <p className="truncate text-[10px] text-[var(--text-2)]">Cue: {h.anchorCue}</p>
                    )}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => logHabit(h.id)}
                  className={`min-h-[36px] shrink-0 rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                    done
                      ? 'border border-[var(--ok)]/40 bg-[var(--surface)] text-[var(--ok)]'
                      : 'bg-[var(--primary)] text-[var(--on-primary)]'
                  }`}
                >
                  {done ? 'Logged ✓' : '+ Log'}
                </button>
              </div>
            );
          })}
        </div>
      </section>

      {/* 6. Active Offline Plugins & Due Recall & Quick Hub Jumpers */}
      <div className="grid grid-cols-2 gap-2.5">
        <button
          type="button"
          onClick={() => onNavigate('growth', 'recall')}
          className="cairn-card flex flex-col justify-between gap-2 text-left transition-colors hover:border-[var(--ember)]"
        >
          <div className="flex items-center justify-between">
            <Brain className="h-4 w-4 text-[var(--ember-text)]" />
            <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
              {dueRecallCount} due
            </span>
          </div>
          <div>
            <p className="text-xs font-semibold text-[var(--text)]">Feynman Recall</p>
            <p className="text-[10px] text-[var(--text-2)]">Active spaced review</p>
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('growth', 'studio')}
          className="cairn-card flex flex-col justify-between gap-2 text-left transition-colors hover:border-[var(--ember)]"
        >
          <div className="flex items-center justify-between">
            <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
            <span className="font-mono-num text-xs font-bold text-[var(--text-2)]">
              {state.transformationCycles.filter((c) => c.status === 'active').length} active
            </span>
          </div>
          <div>
            <p className="text-xs font-semibold text-[var(--text)]">Transformation</p>
            <p className="text-[10px] text-[var(--text-2)]">Domains & Focus Cycles</p>
          </div>
        </button>
      </div>

      {/* 7. Enabled Plugin Runner Card */}
      {activePlugins.map((plg) => (
        <section key={plg.id} className="cairn-card flex items-center justify-between gap-3">
          <div className="min-w-0">
            <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
              Offline Plugin · {plg.runsCount} runs
            </p>
            <p className="truncate text-xs font-semibold text-[var(--text)]">{plg.name}</p>
            <p className="truncate text-[11px] text-[var(--text-2)]">{plg.steps.join(' → ')}</p>
          </div>
          <button
            type="button"
            onClick={() => runOfflinePlugin(plg.id)}
            className="shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-2 text-xs font-semibold text-[var(--on-primary)]"
          >
            Run
          </button>
        </section>
      ))}

      {/* 8. Future Horizon & Reflect Strip */}
      <section className="cairn-card flex items-center justify-between gap-3">
        <div className="min-w-0">
          <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
            Future Horizon & Evening Journal
          </p>
          {state.futureHorizonPlans[0] ? (
            <button
              type="button"
              onClick={() => toggleFutureHorizonPlan(state.futureHorizonPlans[0].id)}
              className="mt-0.5 text-left text-xs font-medium text-[var(--text)]"
            >
              {state.futureHorizonPlans[0].done ? '✓ ' : '○ '}
              {state.futureHorizonPlans[0].title} ({state.futureHorizonPlans[0].startDate})
            </button>
          ) : (
            <p className="text-xs text-[var(--text-2)]">Capture notes and reflect anytime.</p>
          )}
        </div>
        <div className="flex shrink-0 items-center gap-1.5">
          <button
            type="button"
            onClick={onOpenBreathPacer}
            aria-label="Open Breath Pacer"
            className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <Wind className="h-4 w-4 text-[var(--ember-text)]" />
          </button>
          <button
            type="button"
            onClick={() => onNavigate('reflect')}
            className="flex h-9 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
          >
            <BookMarked className="h-3.5 w-3.5" /> Reflect
          </button>
        </div>
      </section>
    </div>
  );
};
