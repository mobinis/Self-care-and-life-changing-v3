import React from 'react';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import type { SystemStatusSummary } from '../../utils/systemSelectors';
import { getEffectivePracticeForAction } from '../../utils/systemSelectors';
import type { NodeItem } from '../../types';
import { Sparkles, ArrowRight, RotateCcw, AlertCircle, PauseCircle, CheckCircle2 } from 'lucide-react';

interface SystemCardProps {
  system: LifeSystem;
  summary: SystemStatusSummary;
  nodes?: NodeItem[];
  onDoAction?: (system: LifeSystem, level: SystemLevel) => void;
  onOpen: (system: LifeSystem) => void;
}

export const SystemCard: React.FC<SystemCardProps> = ({
  system,
  summary,
  nodes = [],
  onDoAction,
  onOpen,
}) => {
  const statusConfig = {
    not_started: {
      label: 'Not started',
      color: 'bg-stone-500/10 text-stone-400 border-stone-500/20',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-emerald-600 hover:bg-emerald-500 text-white shadow-emerald-900/30',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      color: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-emerald-700 hover:bg-emerald-600 text-white shadow-emerald-900/30',
    },
    standard_completed: {
      label: 'Standard complete',
      color: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30',
      actionLabel: system.stretch ? 'Do stretch' : 'Completed',
      actionLevel: (system.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: system.stretch
        ? 'bg-amber-600 hover:bg-amber-500 text-white shadow-amber-900/30'
        : 'bg-stone-800 text-stone-300 cursor-default',
    },
    stretch_available: {
      label: 'Standard complete (Stretch ready)',
      color: 'bg-amber-500/10 text-amber-400 border-amber-500/20',
      actionLabel: 'Do stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-amber-600 hover:bg-amber-500 text-white shadow-amber-900/30',
    },
    recovery_available: {
      label: 'Recovery available',
      color: 'bg-indigo-500/10 text-indigo-400 border-indigo-500/20',
      actionLabel: 'Do recovery',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-indigo-600 hover:bg-indigo-500 text-white shadow-indigo-900/30',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      color: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
      actionLabel: 'Review friction',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: AlertCircle,
      buttonStyle: 'bg-amber-700 hover:bg-amber-600 text-white shadow-amber-900/30',
    },
    paused: {
      label: 'Paused',
      color: 'bg-stone-600/10 text-stone-400 border-stone-600/20',
      actionLabel: 'Resume',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: PauseCircle,
      buttonStyle: 'bg-stone-700 hover:bg-stone-600 text-stone-200',
    },
  }[summary.status] || {
    label: 'Not started',
    color: 'bg-stone-500/10 text-stone-400 border-stone-500/20',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Sparkles,
    buttonStyle: 'bg-emerald-600 hover:bg-emerald-500 text-white',
  };

  const ActionIcon = statusConfig.actionIcon;

  // Determine current focus text
  let currentActionText = system.minimum.title;
  let currentActionSubtext = system.minimum.description;

  if (summary.status === 'recovery_available' && system.recoveryAction) {
    currentActionText = system.recoveryAction;
    currentActionSubtext = 'Low-friction recovery to keep momentum alive.';
  } else if (summary.status === 'minimum_kept_alive') {
    currentActionText = system.standard.title;
    currentActionSubtext = system.standard.description;
  } else if (summary.status === 'standard_completed' && system.stretch) {
    currentActionText = system.stretch.title;
    currentActionSubtext = system.stretch.description;
  }

  const effectivePractice = getEffectivePracticeForAction(
    system,
    statusConfig.actionLevel,
    nodes
  );

  return (
    <article
      className="group relative overflow-hidden rounded-3xl border border-stone-800 bg-[#171c18]/90 p-5 shadow-lg backdrop-blur-md transition-all duration-200 hover:border-emerald-600/30 hover:shadow-black/40"
      aria-label={`Life system: ${system.name}`}
    >
      {/* Top Header Row */}
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-stone-800/80 text-2xl border border-stone-700/50 shadow-inner">
            {system.icon || '⚙️'}
          </div>
          <div>
            <div className="flex items-center gap-2">
              <span className="text-[11px] font-semibold uppercase tracking-wider text-emerald-500/90">
                Life System
              </span>
              {system.priority === 'essential' && (
                <span className="rounded-full bg-rose-500/15 px-2 py-0.5 text-[10px] font-bold text-rose-300 border border-rose-500/20">
                  Essential
                </span>
              )}
            </div>
            <h3 className="text-base font-bold text-stone-100 line-clamp-1 group-hover:text-emerald-300 transition-colors">
              {system.name}
            </h3>
          </div>
        </div>

        {/* Status Badge */}
        <span
          className={`shrink-0 rounded-full border px-2.5 py-1 text-xs font-semibold ${statusConfig.color}`}
        >
          {statusConfig.label}
        </span>
      </div>

      {/* Purpose / Why Note */}
      {system.purpose && (
        <p className="mt-2.5 text-xs text-stone-400 line-clamp-2 leading-relaxed">
          {system.purpose}
        </p>
      )}

      {/* Current Smallest Action Card */}
      <div className="mt-3.5 rounded-2xl border border-stone-800/90 bg-[#121613]/90 p-3.5">
        <div className="flex items-center justify-between text-[11px] text-stone-400 font-medium">
          <span className="flex items-center gap-1.5 text-emerald-400">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-emerald-400" />
            {summary.status === 'recovery_available'
              ? 'Recovery Option'
              : summary.status === 'minimum_kept_alive'
              ? 'Next: Standard Version'
              : summary.status === 'stretch_available'
              ? 'Next: Stretch (Optional)'
              : 'Smallest Useful Action'}
          </span>
          {system.preferredTime && system.preferredTime !== 'anytime' && (
            <span className="capitalize text-stone-500 text-[10px]">
              ⏰ {system.preferredTime}
            </span>
          )}
        </div>

        <p className="mt-1 text-sm font-semibold text-stone-200">
          {currentActionText}
        </p>
        {currentActionSubtext && (
          <p className="mt-0.5 text-xs text-stone-400 line-clamp-1">
            {currentActionSubtext}
          </p>
        )}

        {/* Trigger reminder anchor */}
        {system.trigger && (
          <div className="mt-2 flex items-center gap-1.5 text-[11px] text-stone-400 bg-stone-900/60 rounded-lg px-2.5 py-1">
            <span className="text-stone-500">Anchor:</span>
            <span className="text-stone-300 line-clamp-1">{system.trigger}</span>
          </div>
        )}
      </div>

      {/* Weekly Rhythm & Friction Stats */}
      <div className="mt-3 flex items-center justify-between text-xs text-stone-400 px-0.5">
        <div className="flex items-center gap-3">
          <span className="flex items-center gap-1 text-[11px]">
            <span className="text-emerald-400 font-bold">{summary.activeDaysThisWeek}/7</span> active days this week
          </span>
          {summary.frictionCount > 0 && (
            <span className="rounded-md bg-amber-500/10 px-1.5 py-0.5 text-[10px] font-semibold text-amber-300 border border-amber-500/20">
              {summary.frictionCount} friction logged
            </span>
          )}
        </div>

        {summary.missingPracticeIds.length > 0 && (
          <span className="text-[10px] text-amber-400/80">
            Practice unlinked
          </span>
        )}
      </div>

      {/* Primary & Secondary Action Buttons (44px min height touch target) */}
      <div className="mt-4 flex items-center gap-2.5">
        {onDoAction && summary.status !== 'standard_completed' && summary.status !== 'paused' ? (
          <button
            type="button"
            onClick={() => onDoAction(system, statusConfig.actionLevel)}
            className={`min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-2xl px-4 py-2.5 text-xs font-bold transition-all active:scale-[0.98] ${statusConfig.buttonStyle}`}
            aria-label={`${statusConfig.actionLabel} for ${system.name}`}
          >
            <ActionIcon className="h-4 w-4 shrink-0" />
            <span>{statusConfig.actionLabel}</span>
          </button>
        ) : (
          <button
            type="button"
            onClick={() => onOpen(system)}
            className="min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-2xl bg-stone-800 hover:bg-stone-700 px-4 py-2.5 text-xs font-bold text-stone-200 transition-all active:scale-[0.98]"
          >
            <CheckCircle2 className="h-4 w-4 text-emerald-400" />
            <span>View Details</span>
          </button>
        )}

        <button
          type="button"
          onClick={() => onOpen(system)}
          className="min-h-[44px] rounded-2xl border border-stone-800 bg-[#161b17] hover:bg-stone-800/80 px-4 py-2.5 text-xs font-semibold text-stone-300 transition-all hover:text-white active:scale-[0.98]"
          aria-label={`Open details for ${system.name}`}
        >
          Details
        </button>
      </div>
    </article>
  );
};
