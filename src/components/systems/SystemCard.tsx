import React from 'react';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import type { SystemStatusSummary } from '../../utils/systemSelectors';
import { getEffectivePracticeForAction, formatPauseReasonLabel } from '../../utils/systemSelectors';
import type { NodeItem } from '../../types';
import { Sparkles, ArrowRight, RotateCcw, AlertCircle, PauseCircle, CheckCircle2, Bell, Clock } from 'lucide-react';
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
      color: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    minimum_kept_alive: {
      label: 'Minimum kept alive',
      color: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line-strong)]',
      actionLabel: 'Do standard',
      actionLevel: 'standard' as SystemLevel,
      actionIcon: ArrowRight,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    standard_completed: {
      label: 'Standard complete',
      color: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line-strong)]',
      actionLabel: system.stretch ? 'Do stretch' : 'Completed',
      actionLevel: (system.stretch ? 'stretch' : 'standard') as SystemLevel,
      actionIcon: CheckCircle2,
      buttonStyle: system.stretch
        ? 'bg-[var(--ember)] hover:opacity-90 text-white'
        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] cursor-default',
    },
    stretch_available: {
      label: 'Standard complete · Stretch ready',
      color: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30',
      actionLabel: 'Do stretch',
      actionLevel: 'stretch' as SystemLevel,
      actionIcon: Sparkles,
      buttonStyle: 'bg-[var(--ember)] hover:opacity-90 text-white',
    },
    recovery_available: {
      label: 'Recovery available',
      color: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30',
      actionLabel: 'Recover',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: RotateCcw,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    needs_adjustment: {
      label: 'Needs adjustment',
      color: 'bg-[var(--surface-sunken)] text-[var(--warn)] border-[var(--warn)]/35',
      actionLabel: 'Do minimum',
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: AlertCircle,
      buttonStyle: 'bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)]',
    },
    paused: {
      label: pausedLabel,
      color: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
      actionLabel: pausedLabel,
      actionLevel: 'minimum' as SystemLevel,
      actionIcon: PauseCircle,
      buttonStyle: 'bg-[var(--surface-sunken)] text-[var(--text-2)]',
    },
  }[summary.status] || {
    label: 'Not started',
    color: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
    actionLabel: 'Do minimum',
    actionLevel: 'minimum' as SystemLevel,
    actionIcon: Sparkles,
    buttonStyle: 'bg-[var(--primary)] text-[var(--on-primary)]',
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
      className="glass-card group relative overflow-hidden rounded-xl border border-[var(--line)] bg-[var(--surface)] p-4 sm:p-5 transition-colors hover:border-[var(--line-strong)]"
      aria-label={`Life system: ${system.name}`}
    >
      {/* Top Meta & Status Row */}
      <div className="flex items-center justify-between gap-2 flex-wrap mb-2.5">
        <div className="flex items-center gap-2 flex-wrap">
          <span className="text-[10px] font-medium uppercase tracking-wider text-[var(--text-2)]">
            Life System
          </span>
          {system.priority === 'essential' && (
            <span className="rounded-[8px] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-medium text-[var(--text-2)] border border-[var(--line)]">
              Priority
            </span>
          )}
          {reminderCount > 0 && (
            <span
              title="Read-only reminder reference (managed in Reminders)"
              className="inline-flex items-center gap-1 rounded-[8px] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-medium text-[var(--text-2)] border border-[var(--line)]"
            >
              <Bell className="w-3 h-3 text-[var(--ember-text)] stroke-[1.75]" />
              <span>Reminder ref</span>
            </span>
          )}
        </div>

        <span
          className={`shrink-0 rounded-[8px] border px-2.5 py-0.5 text-[11px] font-medium ${statusConfig.color}`}
        >
          {statusConfig.label}
        </span>
      </div>

      {/* System Identity Header */}
      <div className="flex items-start gap-3 min-w-0">
        <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] overflow-hidden border border-[var(--line)]">
          <EntityIcon
            icon={system.icon}
            alt={system.name}
            sizeClass="w-11 h-11 rounded-[10px] object-cover"
            textClass="text-2xl leading-none"
          />
        </div>
        <div className="min-w-0 flex-1">
          <h3 className="text-base font-medium text-[var(--text)] leading-snug break-words">
            {system.name}
          </h3>
          {system.purpose && (
            <p className="mt-1 text-xs text-[var(--text-2)] line-clamp-2 leading-relaxed">
              {system.purpose}
            </p>
          )}
        </div>
      </div>

      {/* Current Smallest Action Card */}
      <div className="mt-3.5 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5">
        <div className="flex items-center justify-between text-[11px] text-[var(--text-2)] font-medium">
          <span className="flex items-center gap-1.5 text-[var(--ember-text)]">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-[var(--ember)]" />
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
            <span className="capitalize text-[10px] inline-flex items-center gap-1 text-[var(--text-2)]">
              <Clock className="w-3 h-3 stroke-[1.75]" />
              <span>{system.preferredTime}</span>
            </span>
          )}
        </div>

        <p className="mt-1 text-sm font-medium text-[var(--text)]">
          {currentActionText}
        </p>
        {currentActionSubtext && (
          <p className="mt-0.5 text-xs text-[var(--text-2)] line-clamp-1">
            {currentActionSubtext}
          </p>
        )}

        {system.trigger && (
          <div className="mt-2 flex items-center gap-1.5 text-[11px] text-[var(--text-2)] bg-[var(--surface)] rounded-[8px] px-2.5 py-1 border border-[var(--line)]">
            <span className="text-[var(--text-2)] shrink-0">Anchor:</span>
            <span className="line-clamp-1 font-medium text-[var(--text)]">{system.trigger}</span>
          </div>
        )}
      </div>

      {/* Weekly Rhythm & Friction Stats */}
      <div className="mt-3 flex items-center justify-between gap-2 text-xs text-[var(--text-2)] px-0.5 flex-wrap">
        <div className="flex items-center gap-2.5 flex-wrap">
          <span className="text-[11px] tabular-nums">
            <span className="text-[var(--text)] font-medium">{summary.activeDaysThisWeek}/7</span> active days this week
          </span>
          {summary.frictionCount > 0 && (
            <span className="rounded-[8px] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-medium text-[var(--warn)] border border-[var(--warn)]/30 tabular-nums">
              {summary.frictionCount} friction logged
            </span>
          )}
        </div>

        {(!canExecuteAction || summary.missingPracticeIds.length > 0) && (
          <span className="text-[10px] text-[var(--warn)] font-medium">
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
            className={`min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-[10px] px-4 py-2.5 text-xs font-medium transition-colors disabled:opacity-50 disabled:cursor-not-allowed ${statusConfig.buttonStyle}`}
            aria-label={
              canExecuteAction
                ? `${statusConfig.actionLabel} for ${system.name}`
                : `Link a practice for ${system.name}`
            }
          >
            <ActionIcon className="h-4 w-4 shrink-0 stroke-[1.75]" />
            <span>{canExecuteAction ? statusConfig.actionLabel : 'Link a practice'}</span>
          </button>
        ) : (
          <button
            type="button"
            onClick={() => onOpen(system)}
            className="min-h-[44px] flex-1 flex items-center justify-center gap-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] px-4 py-2.5 text-xs font-medium text-[var(--text)] transition-colors"
          >
            <CheckCircle2 className="h-4 w-4 text-[var(--ok)] stroke-[1.75]" />
            <span>{summary.status === 'paused' ? `${pausedLabel} · Open` : 'Completed · View'}</span>
          </button>
        )}

        <button
          type="button"
          onClick={() => onOpen(system)}
          className="min-h-[44px] rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] px-4 py-2.5 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
          aria-label={`Open ${system.name}`}
        >
          Open
        </button>
      </div>
    </article>
  );
};

