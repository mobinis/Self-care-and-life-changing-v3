import React from 'react';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import type { SystemStatusSummary } from '../../utils/systemSelectors';
import { getEffectivePracticeForAction, formatPauseReasonLabel } from '../../utils/systemSelectors';
import type { NodeItem } from '../../types';
import { Sparkles, ArrowRight, RotateCcw, AlertCircle, PauseCircle, CheckCircle2 } from 'lucide-react';
import { EntityIcon } from '../common/EntityIcon';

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
  const effectivePractice = getEffectivePracticeForAction(system, 'minimum', nodes);
  const canExecuteAction = !!effectivePractice;
  const pausedLabel = formatPauseReasonLabel(system.pausedReason);
  const reminderCount = system.linkedReminderIds?.length || 0;

  const statusConfig = {
    not_started: {
      label: 'Not started',
      color: 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border-[var(--border-subtle)]',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--accent-sage)] hover:opacity-95 text-white shadow-sm',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      color: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 border-emerald-500/30',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-[var(--accent-sage)] hover:opacity-95 text-white shadow-sm',
    },
    standard_completed: {
      label: 'Standard complete',
      color: 'bg-emerald-500/20 text-emerald-700 dark:text-emerald-300 border-emerald-500/35',
      actionLabel: system.stretch ? 'Do stretch' : 'Completed',
      actionLevel: (system.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: system.stretch
        ? 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm'
        : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)] cursor-default',
    },
    stretch_available: {
      label: 'Standard complete · Stretch ready',
      color: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
      actionLabel: 'Do stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm',
    },
    recovery_available: {
      label: 'Recovery available',
      color: 'bg-indigo-500/15 text-indigo-700 dark:text-indigo-300 border-indigo-500/30',
      actionLabel: 'Do recovery',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-indigo-600 hover:bg-indigo-500 text-white shadow-sm',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      color: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: AlertCircle,
      buttonStyle: 'bg-[var(--accent-amber)] hover:opacity-95 text-white shadow-sm',
    },
    paused: {
      label: pausedLabel,
      color: 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border-[var(--border-subtle)]',
      actionLabel: pausedLabel,
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: PauseCircle,
      buttonStyle: 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)]',
    },
  }[summary.status] || {
    label: 'Not started',
    color: 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border-[var(--border-subtle)]',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Sparkles,
    buttonStyle: 'bg-[var(--accent-sage)] text-white',
  };

  const ActionIcon = statusConfig.actionIcon;

  let currentActionText = system.minimum.title;
  let currentActionSubtext = system.minimum.description;

  if (summary.status === 'paused') {
    currentActionText =
      system.pausedReason === 'illness'
        ? system.illnessOrPainPause || 'Paused for illness or pain recovery — rest first.'
        : system.pausedReason === 'emergency'
        ? system.emergencyPlan || 'Paused for urgent real-world priority.'
        : system.pausedNote || 'System paused gently with history intact.';
    currentActionSubtext = 'Resume whenever you are ready.';
  } else if (summary.status === 'recovery_available' && system.recoveryAction) {
    currentActionText = system.recoveryAction;
    currentActionSubtext = 'Low-friction recovery to keep momentum alive.';
  } else if (summary.status === 'minimum_kept_alive') {
    currentActionText = system.standard.title;
    currentActionSubtext = system.standard.description;
  } else if (summary.status === 'stretch_available' && system.stretch) {
    currentActionText = system.stretch.title;
    currentActionSubtext = system.stretch.description;
  } else if (summary.status === 'standard_completed') {
    currentActionText = system.stretch ? system.stretch.title : system.standard.title;
    currentActionSubtext = 'Completed for today — rhythm kept alive.';
  }

  return (
    <article
      className="glass-card group relative overflow-hidden rounded-3xl border border-[var(--border-subtle)] bg-[var(--surface-card)] p-4 sm:p-5 shadow-[var(--shadow-card)] transition-all duration-200 hover:border-[var(--accent-sage)]/40"
      aria-label={`Life system: ${system.name}`}
    >
      {/* Top Meta & Status Row */}
      <div className="flex items-center justify-between gap-2 flex-wrap mb-2.5">
        <div className="flex items-center gap-2 flex-wrap">
          <span className="text-[10px] font-black uppercase tracking-wider text-[var(--accent-sage)]">
            Life System
          </span>
          {system.priority === 'essential' && (
            <span className="rounded-full bg-rose-500/15 px-2 py-0.5 text-[10px] font-bold text-rose-600 dark:text-rose-300 border border-rose-500/25">
              Essential
            </span>
          )}
          {reminderCount > 0 && (
            <span
              title="Read-only reminder reference (managed in Reminders)"
              className="rounded-full bg-[var(--surface-card-warm)] px-2 py-0.5 text-[10px] font-semibold text-[var(--text-muted)] border border-[var(--border-subtle)]"
            >
              🔔 Reminder ref
            </span>
          )}
        </div>

        <span
          className={`shrink-0 rounded-full border px-2.5 py-0.5 text-[11px] font-bold ${statusConfig.color}`}
        >
          {statusConfig.label}
        </span>
      </div>

      {/* System Identity Header */}
      <div className="flex items-start gap-3 min-w-0">
        <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-[var(--surface-card-warm)] overflow-hidden border border-[var(--border-subtle)] shadow-xs">
          <EntityIcon
            icon={system.icon}
            fallback="⚙️"
            alt={system.name}
            sizeClass="w-11 h-11 rounded-2xl object-cover"
            textClass="text-2xl leading-none"
          />
        </div>
        <div className="min-w-0 flex-1">
          <h3 className="text-base font-black text-[var(--text-primary)] leading-snug break-words">
            {system.name}
          </h3>
          {system.purpose && (
            <p className="mt-1 text-xs text-[var(--text-secondary)] line-clamp-2 leading-relaxed">
              {system.purpose}
            </p>
          )}
        </div>
      </div>

      {/* Current Smallest Action Card */}
      <div className="mt-3.5 rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-card-warm)] p-3.5">
        <div className="flex items-center justify-between text-[11px] text-[var(--text-muted)] font-semibold">
          <span className="flex items-center gap-1.5 text-[var(--accent-sage)]">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-[var(--accent-sage)]" />
            {summary.status === 'paused'
              ? pausedLabel
              : summary.status === 'recovery_available'
              ? 'Recovery Option'
              : summary.status === 'minimum_kept_alive'
              ? 'Next: Standard Version'
              : summary.status === 'stretch_available'
              ? 'Next: Stretch (Optional)'
              : summary.status === 'standard_completed'
              ? 'Completed Today'
              : 'Smallest Useful Action'}
          </span>
          {system.preferredTime && system.preferredTime !== 'anytime' && (
            <span className="capitalize text-[10px]">
              ⏰ {system.preferredTime}
            </span>
          )}
        </div>

        <p className="mt-1 text-sm font-bold text-[var(--text-primary)]">
          {currentActionText}
        </p>
        {currentActionSubtext && (
          <p className="mt-0.5 text-xs text-[var(--text-secondary)] line-clamp-1">
            {currentActionSubtext}
          </p>
        )}

        {system.trigger && (
          <div className="mt-2 flex items-center gap-1.5 text-[11px] text-[var(--text-secondary)] bg-[var(--surface-card)] rounded-xl px-2.5 py-1 border border-[var(--border-subtle)]">
            <span className="text-[var(--text-muted)] shrink-0">Anchor:</span>
            <span className="line-clamp-1 font-medium">{system.trigger}</span>
          </div>
        )}
      </div>

      {/* Weekly Rhythm & Friction Stats */}
      <div className="mt-3 flex items-center justify-between gap-2 text-xs text-[var(--text-muted)] px-0.5 flex-wrap">
        <div className="flex items-center gap-2.5 flex-wrap">
          <span className="text-[11px]">
            <span className="text-[var(--accent-sage)] font-bold">{summary.activeDaysThisWeek}/7</span> active days this week
          </span>
          {summary.frictionCount > 0 && (
            <span className="rounded-lg bg-amber-500/15 px-2 py-0.5 text-[10px] font-bold text-amber-700 dark:text-amber-300 border border-amber-500/25">
              {summary.frictionCount} friction logged
            </span>
          )}
        </div>

        {(!canExecuteAction || summary.missingPracticeIds.length > 0) && (
          <span className="text-[10px] text-amber-600 dark:text-amber-400 font-semibold">
            {!canExecuteAction ? 'Link a practice to log completion' : 'Practice missing'}
          </span>
        )}
      </div>

      {/* Primary & Secondary Action Buttons (44px min height touch target) */}
      <div className="mt-4 flex items-center gap-2.5">
        {onDoAction && summary.status !== 'standard_completed' && summary.status !== 'paused' ? (
          <button
            type="button"
            disabled={!canExecuteAction}
            onClick={() => canExecuteAction && onDoAction(system, statusConfig.actionLevel)}
            title={!canExecuteAction ? 'Link an existing practice in system details to log completion' : undefined}
            className={`min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-2xl px-4 py-2.5 text-xs font-bold transition-all active:scale-[0.98] disabled:opacity-50 disabled:cursor-not-allowed ${statusConfig.buttonStyle}`}
            aria-label={
              canExecuteAction
                ? `${statusConfig.actionLabel} for ${system.name}`
                : `Link a practice for ${system.name}`
            }
          >
            <ActionIcon className="h-4 w-4 shrink-0" />
            <span>{canExecuteAction ? statusConfig.actionLabel : 'Link a practice'}</span>
          </button>
        ) : (
          <button
            type="button"
            onClick={() => onOpen(system)}
            className="min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] px-4 py-2.5 text-xs font-bold text-[var(--text-primary)] transition-all active:scale-[0.98]"
          >
            <CheckCircle2 className="h-4 w-4 text-[var(--accent-sage)]" />
            <span>{summary.status === 'paused' ? `${pausedLabel} · Open` : 'Completed · View'}</span>
          </button>
        )}

        <button
          type="button"
          onClick={() => onOpen(system)}
          className="min-h-[44px] rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-card-warm)] hover:border-[var(--accent-sage)] px-4 py-2.5 text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-all active:scale-[0.98]"
          aria-label={`Open ${system.name}`}
        >
          Open
        </button>
      </div>
    </article>
  );
};
