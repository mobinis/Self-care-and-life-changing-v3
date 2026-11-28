import React, { useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import type { SystemConditionMode, SystemLevel } from '../../types/systems';
import {
  computeAllSystemSummaries,
  selectTodaysSystemWithPausedFallback,
  getEffectivePracticeForAction,
  selectActionForCondition,
  formatPauseReasonLabel,
  resolveLinkedEntitiesSummary,
} from '../../utils/systemSelectors';
import { DateUtils } from '../../utils/dateUtils';
import { computeHabitAutomaticity } from '../../utils/habitAutomaticity';
import {
  Target,
  Flame,
  ArrowRight,
  RotateCcw,
  CheckCircle2,
  ChevronRight,
  Clock,
  AlertCircle,
  PauseCircle,
  Play,
  Bell,
} from 'lucide-react';
import { EntityIcon } from '../common/EntityIcon';

interface TodaysSystemCardProps {
  onOpenSystemsTab?: () => void;
  onLogFriction?: (systemId: string, systemName: string) => void;
  condition?: SystemConditionMode;
  onConditionChange?: (condition: SystemConditionMode) => void;
}

const CONDITION_OPTIONS: Array<{ id: SystemConditionMode; label: string }> = [
  { id: 'normal', label: 'Normal' },
  { id: 'low_energy', label: 'Low energy' },
  { id: 'bad_mood', label: 'Bad mood' },
  { id: 'time_pressure', label: 'Short on time' },
  { id: 'travel', label: 'Travel' },
  { id: 'interruption', label: 'Interrupted' },
  { id: 'illness', label: 'Illness / Pause' },
];

export const TodaysSystemCard: React.FC<TodaysSystemCardProps> = ({
  onOpenSystemsTab,
  onLogFriction,
  condition: controlledCondition,
  onConditionChange,
}) => {
  const {
    state,
    systems,
    toggleHabit,
    incrementCountHabit,
    pauseLifeSystem,
    resumeLifeSystem,
    setActiveTab,
    mvdModeEnabled,
    showToast,
  } = useApp();

  const [internalCondition, setInternalCondition] = useState<SystemConditionMode>('normal');
  const condition = controlledCondition ?? internalCondition;
  const setCondition = (next: SystemConditionMode) => {
    setInternalCondition(next);
    onConditionChange?.(next);
  };
  const today = DateUtils.todayStr();

  const summaries = useMemo(() => {
    return computeAllSystemSummaries(systems, state, today, {
      isLowEnergy: state.lowEnergyMode || condition === 'low_energy',
      isMvd: mvdModeEnabled,
    });
  }, [systems, state, today, mvdModeEnabled, condition]);

  const todaysSystem = useMemo(() => {
    return selectTodaysSystemWithPausedFallback(systems, summaries, today);
  }, [systems, summaries, today]);

  const linkedEntities = useMemo(() => {
    if (!todaysSystem) return null;
    return resolveLinkedEntitiesSummary(todaysSystem, state);
  }, [todaysSystem, state]);

  if (!todaysSystem) {
    return null;
  }

  const summary = summaries.get(todaysSystem.id) || {
    systemId: todaysSystem.id,
    status: 'not_started' as const,
    selectedLevel: 'minimum' as const,
    completedPracticeCount: 0,
    linkedPracticeCount: 0,
    completionPercent: 0,
    activeDaysThisWeek: 0,
    frictionCount: 0,
    missingPracticeIds: [],
  };

  const pausedLabel = formatPauseReasonLabel(todaysSystem.pausedReason);

  const statusConfig = {
    not_started: {
      label: 'Not started',
      badgeColor: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Target,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      badgeColor: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line-strong)]',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    standard_completed: {
      label: 'Standard complete',
      badgeColor: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line-strong)]',
      actionLabel: todaysSystem.stretch ? 'Choose stretch' : 'Completed',
      actionLevel: (todaysSystem.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: todaysSystem.stretch
        ? 'bg-[var(--ember)] hover:opacity-90 text-[var(--on-primary)]'
        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]',
    },
    stretch_available: {
      label: 'Standard complete · Stretch ready',
      badgeColor: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30',
      actionLabel: 'Choose stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Flame,
      buttonStyle: 'bg-[var(--ember)] hover:opacity-90 text-[var(--on-primary)]',
    },
    recovery_available: {
      label: 'Recovery available',
      badgeColor: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30',
      actionLabel: 'Recover',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      badgeColor: 'bg-[var(--surface-sunken)] text-[var(--warn)] border-[var(--warn)]/35',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: AlertCircle,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    paused: {
      label: pausedLabel,
      badgeColor: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
      actionLabel: 'Resume',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: PauseCircle,
      buttonStyle: 'bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)]',
    },
  }[summary.status] || {
    label: 'Not started',
    badgeColor: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Target,
    buttonStyle: 'bg-[var(--primary)] text-[var(--on-primary)]',
  };

  const ActionIcon = statusConfig.actionIcon;
  const conditionPlan = selectActionForCondition(todaysSystem, condition);
  const activeLevel =
    condition !== 'normal' && summary.status !== 'paused'
      ? conditionPlan.level
      : statusConfig.actionLevel;

  const effectivePractice = getEffectivePracticeForAction(
    todaysSystem,
    activeLevel,
    state.nodes
  );
  const canExecute = !!effectivePractice;
  const automaticity = effectivePractice
    ? computeHabitAutomaticity(state.ev || [], effectivePractice.id, today)
    : null;

  let currentActionTitle = todaysSystem.minimum.title;
  let currentActionDesc = todaysSystem.minimum.description;
  let boxHeading = 'Smallest Useful Action';

  if (summary.status === 'paused') {
    boxHeading = pausedLabel;
    currentActionTitle =
      todaysSystem.pausedReason === 'illness'
        ? todaysSystem.illnessOrPainPause || 'Paused for illness or pain care — rest first.'
        : todaysSystem.pausedReason === 'emergency'
        ? todaysSystem.emergencyPlan || 'Paused for urgent priority — resume when ready.'
        : todaysSystem.pausedNote || 'System paused without guilt or lost history.';
    currentActionDesc = 'Tap Resume whenever capacity returns.';
  } else if (condition !== 'normal') {
    boxHeading = conditionPlan.label;
    currentActionTitle = conditionPlan.title;
    currentActionDesc = conditionPlan.guidance;
  } else if (summary.status === 'recovery_available' && todaysSystem.recoveryAction) {
    boxHeading = 'Recovery Option';
    currentActionTitle = todaysSystem.recoveryAction;
    currentActionDesc = 'Low-friction recovery to keep daily momentum alive.';
  } else if (summary.status === 'minimum_kept_alive') {
    boxHeading = 'Next: Standard Version';
    currentActionTitle = todaysSystem.standard.title;
    currentActionDesc = todaysSystem.standard.description;
  } else if (summary.status === 'stretch_available' && todaysSystem.stretch) {
    boxHeading = 'Optional: Stretch Action';
    currentActionTitle = todaysSystem.stretch.title;
    currentActionDesc = todaysSystem.stretch.description;
  } else if (summary.status === 'standard_completed') {
    boxHeading = 'Completed Today';
    currentActionTitle = todaysSystem.stretch ? todaysSystem.stretch.title : todaysSystem.standard.title;
    currentActionDesc = 'Completed for today — rhythm kept alive.';
  }

  const handleAction = () => {
    if (!effectivePractice) return;
    if (effectivePractice.k === 'count') {
      const action =
        activeLevel === 'minimum'
          ? todaysSystem.minimum
          : activeLevel === 'stretch'
          ? todaysSystem.stretch
          : todaysSystem.standard;
      const target = action?.targetValue && action.targetValue > 0 ? action.targetValue : 1;
      incrementCountHabit(effectivePractice.id, target);
    } else {
      toggleHabit(effectivePractice.id);
    }
  };

  const handlePauseWithReason = (reason: 'illness' | 'emergency') => {
    pauseLifeSystem(todaysSystem.id, reason);
    setCondition('normal');
    showToast(
      reason === 'illness'
        ? `Rest first — "${todaysSystem.name}" paused for illness/pain care.`
        : `"${todaysSystem.name}" paused for emergency priority.`
    );
  };

  const goToSystems = () => {
    if (onOpenSystemsTab) {
      onOpenSystemsTab();
    } else {
      setActiveTab('growth');
    }
  };

  const isLowEnergyActive = state.lowEnergyMode || mvdModeEnabled;
  const firstReminderRef = linkedEntities?.reminders[0] || null;

  return (
    <section
      aria-label="Today's priority life system"
      className="glass-card relative overflow-hidden rounded-xl border border-[var(--line)] bg-[var(--surface)] p-4 sm:p-5"
    >
      {/* Header Row */}
      <div className="flex items-start justify-between gap-3 mb-3">
        <div className="flex items-start gap-3 min-w-0 flex-1">
          <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] overflow-hidden border border-[var(--line)]">
            <EntityIcon
              icon={todaysSystem.icon}
              alt={todaysSystem.name}
              sizeClass="w-11 h-11 rounded-[10px] object-cover"
              textClass="text-2xl leading-none"
            />
          </div>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="text-[11px] font-medium uppercase tracking-wider text-[var(--ember-text)]">
                Today&apos;s System
              </span>
              {todaysSystem.priority === 'essential' && (
                <span className="rounded-[8px] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-medium text-[var(--text-2)] border border-[var(--line)]">
                  Priority
                </span>
              )}
              {isLowEnergyActive && (
                <span className="rounded-[8px] bg-[var(--ember-soft)] px-2 py-0.5 text-[10px] font-medium text-[var(--ember-text)] border border-[var(--ember)]/25">
                  Minimum focus
                </span>
              )}
            </div>
            <h3 className="text-base font-medium text-[var(--text)] leading-snug break-words mt-0.5">
              {todaysSystem.name}
            </h3>
          </div>
        </div>

        <button
          type="button"
          onClick={goToSystems}
          className="min-h-[44px] shrink-0 flex items-center gap-0.5 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:underline px-2 rounded-[10px]"
          aria-label="All Systems"
        >
          <span>All Systems</span>
          <ChevronRight className="h-3.5 w-3.5 stroke-[1.75]" />
        </button>
      </div>

      {/* Real-Life Condition Switcher (active systems only) */}
      {summary.status !== 'paused' && (
        <div className="mb-3">
          <div className="text-[11px] font-medium text-[var(--text-2)] mb-1.5">
            Condition check
          </div>
          <div
            className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none"
            role="group"
            aria-label="Condition check"
          >
            {CONDITION_OPTIONS.map(opt => {
              const selected = condition === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  aria-pressed={selected}
                  onClick={() => setCondition(opt.id)}
                  className={`min-h-[44px] rounded-[10px] px-3 py-1.5 text-xs font-medium border transition-colors whitespace-nowrap shrink-0 ${
                    selected
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Action Box */}
      <div className="rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5">
        <div className="flex items-center justify-between gap-2 text-xs font-medium text-[var(--text-2)] mb-1 flex-wrap">
          <span className="text-[var(--ember-text)] font-medium text-[11px]">
            {boxHeading}
          </span>
          <span className={`rounded-[8px] border px-2 py-0.5 text-[10px] font-medium ${statusConfig.badgeColor}`}>
            {statusConfig.label}
          </span>
        </div>

        <p className="text-sm font-medium text-[var(--text)]">
          {currentActionTitle}
        </p>
        {currentActionDesc && (
          <p className="mt-0.5 text-xs text-[var(--text-2)] line-clamp-2">
            {currentActionDesc}
          </p>
        )}

        <div className="mt-2.5 flex flex-col gap-1.5">
          {todaysSystem.trigger && (
            <div className="flex items-start gap-1.5 text-[11px] text-[var(--text-2)] bg-[var(--surface)] rounded-[8px] px-2.5 py-1.5 border border-[var(--line)]">
              <Clock className="h-3.5 w-3.5 text-[var(--text-2)] shrink-0 mt-0.5 stroke-[1.75]" />
              <span className="text-[var(--text-2)] shrink-0">Anchor:</span>
              <span className="break-words font-medium text-[var(--text)]">{todaysSystem.trigger}</span>
            </div>
          )}

          {firstReminderRef && (
            <div
              title="Read-only reference — managed in Reminders"
              className="flex items-start gap-1.5 text-[11px] text-[var(--text-2)] bg-[var(--surface)] rounded-[8px] px-2.5 py-1.5 border border-[var(--line)]"
            >
              <Bell className="h-3.5 w-3.5 text-[var(--ember-text)] shrink-0 mt-0.5 stroke-[1.75]" />
              <span className="text-[var(--text-2)] shrink-0">Reference:</span>
              <span className="break-words font-medium text-[var(--text)] tabular-nums">
                {firstReminderRef.title}{firstReminderRef.timeLabel ? ` (${firstReminderRef.timeLabel})` : ''}
              </span>
              {linkedEntities && linkedEntities.reminders.length > 1 && (
                <span className="text-[10px] text-[var(--text-2)] tabular-nums shrink-0">
                  +{linkedEntities.reminders.length - 1}
                </span>
              )}
            </div>
          )}
        </div>

        {/* Compassionate Pause Options on Illness / Emergency condition */}
        {summary.status !== 'paused' && (condition === 'illness' || condition === 'emergency') && (
          <div className="mt-3 pt-3 border-t border-[var(--line)] flex items-center gap-2 flex-wrap">
            <button
              type="button"
              onClick={() => handlePauseWithReason('illness')}
              className="min-h-[44px] flex-1 rounded-[10px] border border-[var(--line)] bg-[var(--surface)] hover:border-[var(--line-strong)] px-3 py-2 text-xs font-medium text-[var(--text)] transition-colors"
            >
              Pause · Illness/Pain
            </button>
            <button
              type="button"
              onClick={() => handlePauseWithReason('emergency')}
              className="min-h-[44px] flex-1 rounded-[10px] border border-[var(--line)] bg-[var(--surface)] hover:border-[var(--line-strong)] px-3 py-2 text-xs font-medium text-[var(--text)] transition-colors"
            >
              Pause · Emergency
            </button>
          </div>
        )}
      </div>

      {/* Action Footer */}
      <div className="mt-3.5 flex items-center justify-between gap-2.5 flex-wrap">
        <div className="flex flex-col gap-0.5 px-1">
          <div className="flex items-center gap-1.5 text-xs text-[var(--text-2)] tabular-nums flex-wrap">
            <span className="font-medium text-[var(--text)]">{summary.activeDaysThisWeek}/7</span>
            <span>active this week</span>
            {automaticity && automaticity.activeDays66 > 0 && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-[11px] text-[var(--ember-text)] font-medium">
                  {automaticity.phase} ({automaticity.automaticityPct}% automaticity)
                </span>
              </>
            )}
          </div>
          {automaticity && automaticity.singleMissResilient && (
            <span className="text-[10px] text-[var(--text-2)]">
              Missing 1 day does not reset habit automaticity (Lally et al., 2010).
            </span>
          )}
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          {onLogFriction && summary.status !== 'standard_completed' && summary.status !== 'paused' && (
            <button
              type="button"
              onClick={() => onLogFriction(todaysSystem.id, todaysSystem.name)}
              className="min-h-[44px] rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] px-3 py-2 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
              aria-label={`Review friction for ${todaysSystem.name}`}
            >
              Review friction
            </button>
          )}

          {summary.status === 'paused' ? (
            <button
              type="button"
              onClick={() => {
                resumeLifeSystem(todaysSystem.id);
                showToast(`Resumed "${todaysSystem.name}".`);
              }}
              className="min-h-[44px] flex items-center justify-center gap-2 rounded-[10px] bg-[var(--primary)] hover:opacity-90 px-4 py-2.5 text-xs font-medium text-[var(--on-primary)] transition-colors"
              aria-label={`Resume ${todaysSystem.name}`}
            >
              <Play className="h-4 w-4 shrink-0 stroke-[1.75]" />
              <span>Resume</span>
            </button>
          ) : summary.status !== 'standard_completed' ? (
            <button
              type="button"
              disabled={!canExecute}
              onClick={handleAction}
              className={`min-h-[44px] flex items-center justify-center gap-2 rounded-[10px] px-4 py-2.5 text-xs font-medium transition-colors disabled:opacity-50 disabled:cursor-not-allowed ${statusConfig.buttonStyle}`}
              aria-label={
                canExecute
                  ? `${condition !== 'normal' ? 'Do minimum' : statusConfig.actionLabel} for ${todaysSystem.name}`
                  : `Link a practice for ${todaysSystem.name}`
              }
            >
              <ActionIcon className="h-4 w-4 shrink-0 stroke-[1.75]" />
              <span>
                {!canExecute
                  ? 'Link a practice'
                  : condition !== 'normal'
                  ? 'Do minimum'
                  : statusConfig.actionLabel}
              </span>
            </button>
          ) : (
            <button
              type="button"
              onClick={goToSystems}
              className="min-h-[44px] flex items-center justify-center gap-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] px-4 py-2.5 text-xs font-medium text-[var(--text)] transition-colors"
            >
              <CheckCircle2 className="h-4 w-4 text-[var(--ok)] stroke-[1.75]" />
              <span>Completed Today</span>
            </button>
          )}
        </div>
      </div>
    </section>
  );
};
