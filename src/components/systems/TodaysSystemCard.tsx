import React, { useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import {
  computeAllSystemSummaries,
  selectTodaysSystem,
  getEffectivePracticeForAction,
} from '../../utils/systemSelectors';
import { DateUtils } from '../../utils/dateUtils';
import { Sparkles, ArrowRight, RotateCcw, CheckCircle2, ChevronRight, Clock, Plus } from 'lucide-react';

interface TodaysSystemCardProps {
  onOpenSystemsTab?: () => void;
}

export const TodaysSystemCard: React.FC<TodaysSystemCardProps> = ({ onOpenSystemsTab }) => {
  const {
    state,
    systems,
    toggleHabit,
    incrementCountHabit,
    setActiveTab,
    mvdModeEnabled,
  } = useApp();

  const today = DateUtils.todayStr();

  // Compute summaries
  const summaries = useMemo(() => {
    return computeAllSystemSummaries(systems, state, today, {
      isLowEnergy: state.lowEnergyMode,
      isMvd: mvdModeEnabled,
    });
  }, [systems, state, today, mvdModeEnabled]);

  // Deterministically select the single top priority system for today
  const todaysSystem = useMemo(() => {
    return selectTodaysSystem(systems, summaries, today);
  }, [systems, summaries, today]);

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

  const statusConfig = {
    not_started: {
      label: 'Not started',
      badgeColor: 'bg-stone-500/10 text-stone-400 border-stone-500/20',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-emerald-600 hover:bg-emerald-500 text-white shadow-emerald-950/40',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      badgeColor: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-emerald-700 hover:bg-emerald-600 text-white shadow-emerald-950/40',
    },
    standard_completed: {
      label: 'Standard complete',
      badgeColor: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30',
      actionLabel: todaysSystem.stretch ? 'Do stretch' : 'Completed',
      actionLevel: (todaysSystem.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: todaysSystem.stretch
        ? 'bg-amber-600 hover:bg-amber-500 text-white shadow-amber-950/40'
        : 'bg-stone-800 text-stone-300 cursor-default',
    },
    stretch_available: {
      label: 'Standard complete (Stretch ready)',
      badgeColor: 'bg-amber-500/10 text-amber-400 border-amber-500/20',
      actionLabel: 'Do stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-amber-600 hover:bg-amber-500 text-white shadow-amber-950/40',
    },
    recovery_available: {
      label: 'Recovery option available',
      badgeColor: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
      actionLabel: 'Do recovery',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-indigo-600 hover:bg-indigo-500 text-white shadow-indigo-950/40',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      badgeColor: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-amber-700 hover:bg-amber-600 text-white shadow-amber-950/40',
    },
    paused: {
      label: 'Paused',
      badgeColor: 'bg-stone-600/10 text-stone-400 border-stone-600/20',
      actionLabel: 'Resume',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-stone-800 text-stone-300',
    },
  }[summary.status] || {
    label: 'Not started',
    badgeColor: 'bg-stone-500/10 text-stone-400 border-stone-500/20',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Sparkles,
    buttonStyle: 'bg-emerald-600 hover:bg-emerald-500 text-white',
  };

  const ActionIcon = statusConfig.actionIcon;

  // Determine current action title & description
  let currentActionTitle = todaysSystem.minimum.title;
  let currentActionDesc = todaysSystem.minimum.description;

  if (summary.status === 'recovery_available' && todaysSystem.recoveryAction) {
    currentActionTitle = todaysSystem.recoveryAction;
    currentActionDesc = 'Low-friction recovery to protect daily consistency.';
  } else if (summary.status === 'minimum_kept_alive') {
    currentActionTitle = todaysSystem.standard.title;
    currentActionDesc = todaysSystem.standard.description;
  } else if (summary.status === 'standard_completed' && todaysSystem.stretch) {
    currentActionTitle = todaysSystem.stretch.title;
    currentActionDesc = todaysSystem.stretch.description;
  }

  // Handle action tap (Canonical completion invariant: writes directly to state.ev via toggleHabit)
  const handleAction = () => {
    const effectivePractice = getEffectivePracticeForAction(
      todaysSystem,
      statusConfig.actionLevel,
      state.nodes
    );
    if (effectivePractice) {
      if (effectivePractice.k === 'count') {
        const action =
          statusConfig.actionLevel === 'minimum'
            ? todaysSystem.minimum
            : statusConfig.actionLevel === 'stretch'
            ? todaysSystem.stretch
            : todaysSystem.standard;
        const target = action?.targetValue && action.targetValue > 0 ? action.targetValue : 1;
        incrementCountHabit(effectivePractice.id, target);
      } else {
        toggleHabit(effectivePractice.id);
      }
    }
  };

  const goToSystems = () => {
    if (onOpenSystemsTab) {
      onOpenSystemsTab();
    } else {
      setActiveTab('growth');
    }
  };

  const isLowEnergyActive = state.lowEnergyMode || mvdModeEnabled;

  return (
    <section
      aria-label="Today's priority life system"
      className="glass-card relative overflow-hidden rounded-[1.75rem] border border-emerald-900/40 bg-gradient-to-br from-[#172219]/90 via-[#131b14]/90 to-[var(--surface-card)] p-4 sm:p-5 shadow-[var(--shadow-card)]"
    >
      {/* Background Soft Glow */}
      <div className="absolute top-0 right-0 w-36 h-36 rounded-full bg-emerald-500/10 pointer-events-none blur-2xl" />

      {/* Header Row */}
      <div className="relative z-10 flex items-start justify-between gap-3 mb-3">
        <div className="flex items-center gap-3 min-w-0">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-stone-900/90 text-2xl border border-stone-700/60 shadow-inner">
            {todaysSystem.icon || '⚙️'}
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="text-[11px] font-bold uppercase tracking-wider text-emerald-400">
                Today's Life System
              </span>
              {todaysSystem.priority === 'essential' && (
                <span className="rounded-full bg-rose-500/15 px-2 py-0.5 text-[10px] font-bold text-rose-300 border border-rose-500/20">
                  Essential
                </span>
              )}
              {isLowEnergyActive && (
                <span className="rounded-full bg-amber-500/15 px-2 py-0.5 text-[10px] font-semibold text-amber-300 border border-amber-500/20">
                  Minimum focus
                </span>
              )}
            </div>
            <h3 className="text-base sm:text-lg font-bold text-stone-100 truncate mt-0.5">
              {todaysSystem.name}
            </h3>
          </div>
        </div>

        {/* View All Systems Link */}
        <button
          type="button"
          onClick={goToSystems}
          className="shrink-0 flex items-center gap-0.5 text-xs font-semibold text-emerald-400 hover:text-emerald-300 pt-1"
          aria-label="View all systems"
        >
          <span>All Systems</span>
          <ChevronRight className="h-3.5 w-3.5" />
        </button>
      </div>

      {/* Action Box */}
      <div className="relative z-10 rounded-2xl border border-stone-800/90 bg-[#0e130f]/90 p-3.5">
        <div className="flex items-center justify-between text-xs font-medium text-stone-400 mb-1">
          <span className="flex items-center gap-1.5 text-emerald-400 font-semibold text-[11px]">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-emerald-400" />
            {summary.status === 'recovery_available'
              ? 'Recovery Option'
              : summary.status === 'minimum_kept_alive'
              ? 'Next Step: Standard Version'
              : summary.status === 'stretch_available'
              ? 'Optional: Stretch Action'
              : 'Smallest Useful Action'}
          </span>
          <span className={`rounded-full border px-2 py-0.5 text-[10px] font-semibold ${statusConfig.badgeColor}`}>
            {statusConfig.label}
          </span>
        </div>

        <p className="text-sm font-semibold text-stone-100">
          {currentActionTitle}
        </p>
        {currentActionDesc && (
          <p className="mt-0.5 text-xs text-stone-400 line-clamp-1">
            {currentActionDesc}
          </p>
        )}

        {todaysSystem.trigger && (
          <div className="mt-2.5 flex items-center gap-1.5 text-[11px] text-stone-400 bg-stone-900/80 rounded-xl px-2.5 py-1 border border-stone-800/60">
            <Clock className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
            <span className="text-stone-500">Anchor:</span>
            <span className="text-stone-300 truncate">{todaysSystem.trigger}</span>
          </div>
        )}
      </div>

      {/* Action Footer: Primary Do Button + Weekly Consistency */}
      <div className="relative z-10 mt-3.5 flex items-center justify-between gap-3">
        <div className="flex items-center gap-2 text-xs text-stone-400 px-1">
          <span className="font-bold text-emerald-400">{summary.activeDaysThisWeek}/7</span>
          <span>active this week</span>
        </div>

        {summary.status !== 'standard_completed' && summary.status !== 'paused' ? (
          <button
            type="button"
            onClick={handleAction}
            className={`min-h-[44px] flex items-center justify-center gap-2 rounded-2xl px-5 py-2.5 text-xs font-bold transition-all active:scale-[0.98] ${statusConfig.buttonStyle}`}
            aria-label={`${statusConfig.actionLabel} for ${todaysSystem.name}`}
          >
            <ActionIcon className="h-4 w-4 shrink-0" />
            <span>{statusConfig.actionLabel}</span>
          </button>
        ) : (
          <button
            type="button"
            onClick={goToSystems}
            className="min-h-[44px] flex items-center justify-center gap-2 rounded-2xl bg-stone-800 hover:bg-stone-700 px-4 py-2.5 text-xs font-bold text-stone-200 transition-all active:scale-[0.98]"
          >
            <CheckCircle2 className="h-4 w-4 text-emerald-400" />
            <span>Completed Today</span>
          </button>
        )}
      </div>
    </section>
  );
};
