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
import {
  Sparkles,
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
      badgeColor: 'bg-[var(--surface-card)] text-[var(--text-muted)] border-[var(--border-subtle)]',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--accent-sage)] hover:opacity-95 text-white shadow-sm',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      badgeColor: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 border-emerald-500/30',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-[var(--accent-sage)] hover:opacity-95 text-white shadow-sm',
    },
    standard_completed: {
      label: 'Standard complete',
      badgeColor: 'bg-emerald-500/20 text-emerald-700 dark:text-emerald-300 border-emerald-500/35',
      actionLabel: todaysSystem.stretch ? 'Choose stretch' : 'Completed',
      actionLevel: (todaysSystem.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: todaysSystem.stretch
        ? 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm'
        : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border border-[var(--border-subtle)]',
    },
    stretch_available: {
      label: 'Standard complete · Stretch ready',
      badgeColor: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
      actionLabel: 'Choose stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm',
    },
    recovery_available: {
      label: 'Recovery available',
      badgeColor: 'bg-indigo-500/15 text-indigo-700 dark:text-indigo-300 border-indigo-500/30',
      actionLabel: 'Recover',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-indigo-600 hover:bg-indigo-500 text-white shadow-sm',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      badgeColor: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: AlertCircle,
      buttonStyle: 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm',
    },
    paused: {
      label: pausedLabel,
      badgeColor: 'bg-[var(--surface-card)] text-[var(--text-muted)] border-[var(--border-subtle)]',
      actionLabel: 'Resume',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: PauseCircle,
      buttonStyle: 'bg-[var(--surface-card)] text-[var(--text-secondary)] border border-[var(--border-subtle)]',
    },
  }[summary.status] || {
    label: 'Not started',
    badgeColor: 'bg-[var(--surface-card)] text-[var(--text-muted)] border-[var(--border-subtle)]',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Sparkles,
    buttonStyle: 'bg-[var(--accent-sage)] text-white',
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
      className="glass-card relative overflow-hidden rounded-[1.75rem] border border-[var(--border-subtle)] bg-[var(--surface-card)] p-4 sm:p-5 shadow-[var(--shadow-card)]"
    >
      {/* Header Row */}
      <div className="flex items-start justify-between gap-3 mb-3">
        <div className="flex items-start gap-3 min-w-0 flex-1">
          <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-[var(--surface-card-warm)] overflow-hidden border border-[var(--border-subtle)] shadow-xs">
            <EntityIcon
              icon={todaysSystem.icon}
              fallback="⚙️"
              alt={todaysSystem.name}
              sizeClass="w-11 h-11 rounded-2xl object-cover"
              textClass="text-2xl leading-none"
            />
          </div>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="text-[11px] font-black uppercase tracking-wider text-[var(--accent-sage)]">
                Today's System
              </span>
              {todaysSystem.priority === 'essential' && (
                <span className="rounded-full bg-rose-500/15 px-2 py-0.5 text-[10px] font-bold text-rose-600 dark:text-rose-300 border border-rose-500/25">
                  Essential
                </span>
              )}
              {isLowEnergyActive && (
                <span className="rounded-full bg-amber-500/15 px-2 py-0.5 text-[10px] font-bold text-amber-700 dark:text-amber-300 border border-amber-500/25">
                  Minimum focus
                </span>
              )}
            </div>
            <h3 className="text-base font-black text-[var(--text-primary)] leading-snug break-words mt-0.5">
              {todaysSystem.name}
            </h3>
          </div>
        </div>

        <button
          type="button"
          onClick={goToSystems}
          className="min-h-[44px] shrink-0 flex items-center gap-0.5 text-xs font-bold text-[var(--accent-sage)] hover:underline px-1"
          aria-label="All Systems"
        >
          <span>All Systems</span>
          <ChevronRight className="h-3.5 w-3.5" />
        </button>
      </div>

      {/* Real-Life Condition Switcher (active systems only) */}
      {summary.status !== 'paused' && (
        <div className="mb-3">
          <div className="text-[11px] font-bold text-[var(--text-muted)] mb-1.5">
            Condition check
          </div>
          <div
            className="flex sm:flex-wrap items-center gap-1.5 overflow-x-auto pb-1 sm:pb-0 scrollbar-none"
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
                  className={`min-h-[44px] rounded-xl px-3 py-1.5 text-xs font-bold border transition-all whitespace-nowrap shrink-0 ${
                    selected
                      ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white shadow-xs'
                      : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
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
      <div className="rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-card-warm)] p-3.5">
        <div className="flex items-center justify-between gap-2 text-xs font-medium text-[var(--text-muted)] mb-1 flex-wrap">
          <span className="flex items-center gap-1.5 text-[var(--accent-sage)] font-bold text-[11px]">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-[var(--accent-sage)]" />
            {boxHeading}
          </span>
          <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusConfig.badgeColor}`}>
            {statusConfig.label}
          </span>
        </div>

        <p className="text-sm font-bold text-[var(--text-primary)]">
          {currentActionTitle}
        </p>
        {currentActionDesc && (
          <p className="mt-0.5 text-xs text-[var(--text-secondary)] line-clamp-2">
            {currentActionDesc}
          </p>
        )}

        <div className="mt-2.5 flex flex-col gap-1.5">
          {todaysSystem.trigger && (
            <div className="flex items-start gap-1.5 text-[11px] text-[var(--text-secondary)] bg-[var(--surface-card)] rounded-xl px-2.5 py-1.5 border border-[var(--border-subtle)]">
              <Clock className="h-3.5 w-3.5 text-[var(--accent-sage)] shrink-0 mt-0.5" />
              <span className="text-[var(--text-muted)] shrink-0">Anchor:</span>
              <span className="break-words font-medium">{todaysSystem.trigger}</span>
            </div>
          )}

          {firstReminderRef && (
            <div
              title="Read-only reference — managed in Reminders"
              className="flex items-start gap-1.5 text-[11px] text-[var(--text-secondary)] bg-[var(--surface-card)] rounded-xl px-2.5 py-1.5 border border-[var(--border-subtle)]"
            >
              <Bell className="h-3.5 w-3.5 text-[var(--accent-amber)] shrink-0 mt-0.5" />
              <span className="text-[var(--text-muted)] shrink-0">Reference:</span>
              <span className="break-words font-medium">
                {firstReminderRef.title}{firstReminderRef.timeLabel ? ` (${firstReminderRef.timeLabel})` : ''}
              </span>
              {linkedEntities && linkedEntities.reminders.length > 1 && (
                <span className="text-[10px] text-[var(--text-muted)] shrink-0">
                  +{linkedEntities.reminders.length - 1}
                </span>
              )}
            </div>
          )}
        </div>

        {/* Compassionate Pause Options on Illness / Emergency condition */}
        {summary.status !== 'paused' && (condition === 'illness' || condition === 'emergency') && (
          <div className="mt-3 pt-3 border-t border-[var(--border-subtle)] flex items-center gap-2 flex-wrap">
            <button
              type="button"
              onClick={() => handlePauseWithReason('illness')}
              className="min-h-[44px] flex-1 rounded-xl border border-[var(--border-subtle)] bg-[var(--surface-card)] hover:border-[var(--accent-sage)] px-3 py-2 text-xs font-bold text-[var(--text-primary)] transition-colors"
            >
              Pause · Illness/Pain
            </button>
            <button
              type="button"
              onClick={() => handlePauseWithReason('emergency')}
              className="min-h-[44px] flex-1 rounded-xl border border-[var(--border-subtle)] bg-[var(--surface-card)] hover:border-[var(--accent-amber)] px-3 py-2 text-xs font-bold text-[var(--text-primary)] transition-colors"
            >
              Pause · Emergency
            </button>
          </div>
        )}
      </div>

      {/* Action Footer */}
      <div className="mt-3.5 flex items-center justify-between gap-2.5 flex-wrap">
        <div className="flex items-center gap-2 text-xs text-[var(--text-muted)] px-1">
          <span className="font-bold text-[var(--accent-sage)]">{summary.activeDaysThisWeek}/7</span>
          <span>active this week</span>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          {onLogFriction && summary.status !== 'standard_completed' && summary.status !== 'paused' && (
            <button
              type="button"
              onClick={() => onLogFriction(todaysSystem.id, todaysSystem.name)}
              className="min-h-[44px] rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-card-warm)] hover:border-[var(--accent-amber)] px-3 py-2 text-xs font-bold text-[var(--text-secondary)] transition-colors"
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
              className="min-h-[44px] flex items-center justify-center gap-2 rounded-2xl bg-[var(--accent-sage)] hover:opacity-95 px-4 py-2.5 text-xs font-bold text-white transition-all active:scale-[0.98]"
              aria-label={`Resume ${todaysSystem.name}`}
            >
              <Play className="h-4 w-4 shrink-0" />
              <span>Resume</span>
            </button>
          ) : summary.status !== 'standard_completed' ? (
            <button
              type="button"
              disabled={!canExecute}
              onClick={handleAction}
              className={`min-h-[44px] flex items-center justify-center gap-2 rounded-2xl px-4 py-2.5 text-xs font-bold transition-all active:scale-[0.98] disabled:opacity-50 disabled:cursor-not-allowed ${statusConfig.buttonStyle}`}
              aria-label={
                canExecute
                  ? `${condition !== 'normal' ? 'Do minimum' : statusConfig.actionLabel} for ${todaysSystem.name}`
                  : `Link a practice for ${todaysSystem.name}`
              }
            >
              <ActionIcon className="h-4 w-4 shrink-0" />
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
              className="min-h-[44px] flex items-center justify-center gap-2 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] px-4 py-2.5 text-xs font-bold text-[var(--text-primary)] transition-all active:scale-[0.98]"
            >
              <CheckCircle2 className="h-4 w-4 text-[var(--accent-sage)]" />
              <span>Completed Today</span>
            </button>
          )}
        </div>
      </div>
    </section>
  );
};
