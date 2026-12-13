import React, { useState, useEffect } from 'react';
import type { LifeSystem, SystemLevel, SystemPauseReason } from '../../types/systems';
import type { SystemStatusSummary, LinkedEntitiesResolution } from '../../utils/systemSelectors';
import {
  suggestSystemAdjustment,
  getAdjustmentExplanation,
  getSystemFrictionReasons,
  getEffectivePracticeForAction,
  formatPauseReasonLabel,
} from '../../utils/systemSelectors';
import type { NodeItem, FrictionLogEntry } from '../../types';
import {
  X,
  Check,
  Plus,
  Clock,
  RotateCcw,
  AlertCircle,
  Pause,
  Play,
  Archive,
  Edit2,
  Trash2,
  Calendar,
  ShieldAlert,
  Link2,
  Bell,
  Target,
  Ruler,
  Repeat,
} from 'lucide-react';
import { EntityIcon } from '../common/EntityIcon';

interface SystemDetailModalProps {
  isOpen: boolean;
  onClose: () => void;
  system: LifeSystem | null;
  summary?: SystemStatusSummary;
  nodes: NodeItem[];
  frictionLogs?: FrictionLogEntry[];
  linkedEntities?: LinkedEntitiesResolution | null;
  onTogglePractice: (practiceId: string) => void;
  isPracticeChecked: (practiceId: string) => boolean;
  getPracticeCount?: (practiceId: string) => number;
  onDoAction?: (system: LifeSystem, level: SystemLevel) => void;
  onEdit: (system: LifeSystem) => void;
  onPause: (id: string, reason?: SystemPauseReason) => void;
  onResume: (id: string) => void;
  onArchive: (id: string) => void;
  onDelete: (id: string) => void;
}

const PAUSE_REASONS: Array<{ id: SystemPauseReason; label: string; desc: string }> = [
  { id: 'rest', label: 'Rest & Recovery', desc: 'Intentional rest without guilt' },
  { id: 'illness', label: 'Illness / Pain', desc: 'Physical recovery comes first' },
  { id: 'emergency', label: 'Emergency', desc: 'Urgent real-world needs take priority' },
  { id: 'travel', label: 'Travel', desc: 'Away from regular environment' },
];

export const SystemDetailModal: React.FC<SystemDetailModalProps> = ({
  isOpen,
  onClose,
  system,
  summary,
  nodes,
  frictionLogs = [],
  linkedEntities,
  onTogglePractice,
  isPracticeChecked,
  getPracticeCount,
  onDoAction,
  onEdit,
  onPause,
  onResume,
  onArchive,
  onDelete,
}) => {
  const [showArchiveConfirm, setShowArchiveConfirm] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [showPauseReasons, setShowPauseReasons] = useState(false);

  useEffect(() => {
    setShowArchiveConfirm(false);
    setShowDeleteConfirm(false);
    setShowPauseReasons(false);
  }, [isOpen, system?.id]);

  if (!isOpen || !system) return null;

  const linkedPractices = nodes.filter(n =>
    system.practiceIds.includes(n.id) ||
    (system.minimum.linkedPracticeIds || []).includes(n.id) ||
    (system.standard.linkedPracticeIds || []).includes(n.id) ||
    (system.stretch?.linkedPracticeIds || []).includes(n.id)
  );

  const canDoMinimum = !!getEffectivePracticeForAction(system, 'minimum', nodes);
  const canDoStandard = !!getEffectivePracticeForAction(system, 'standard', nodes);
  const canDoStretch = !!getEffectivePracticeForAction(system, 'stretch', nodes);

  const frictionReasons = getSystemFrictionReasons(frictionLogs, system);
  const adjustment = summary
    ? suggestSystemAdjustment(summary, frictionReasons)
    : 'no_change';
  const adjustmentNote = getAdjustmentExplanation(adjustment);

  const isPaused = system.status === 'paused';
  const isArchived = system.status === 'archived';
  const pausedLabel = formatPauseReasonLabel(system.pausedReason);

  const contingencyItems = [
    { label: 'Low-energy plan', value: system.lowEnergyPlan },
    { label: 'Bad-mood plan', value: system.badMoodPlan },
    { label: 'Time-pressure plan', value: system.timePressurePlan },
    { label: 'Travel / context fallback', value: system.travelFallback },
    { label: 'Interruption recovery', value: system.interruptionPlan },
    { label: 'Emergency pause rule', value: system.emergencyPlan },
    { label: 'Illness or pain care', value: system.illnessOrPainPause },
  ].filter(item => Boolean(item.value && item.value.trim()));

  const hasConnectedRecords = Boolean(
    linkedEntities &&
      (linkedEntities.goals.length > 0 ||
        linkedEntities.targets.length > 0 ||
        linkedEntities.routines.length > 0 ||
        linkedEntities.timeBlocks.length > 0 ||
        linkedEntities.reminders.length > 0)
  );

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/55 p-0 sm:p-4 overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="system-detail-title"
    >
      <div className="relative w-full max-w-lg rounded-t-xl sm:rounded-xl border border-[var(--line)] bg-[var(--surface)] p-5 sm:p-6 max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-start justify-between pb-4 border-b border-[var(--line)] shrink-0">
          <div className="flex items-center gap-3 min-w-0">
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] overflow-hidden border border-[var(--line)]">
              <EntityIcon
                icon={system.icon}
                alt={system.name}
                sizeClass="w-12 h-12 rounded-[10px] object-cover"
                textClass="text-2xl leading-none"
              />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ember-text)]">
                  Life System
                </span>
                <span
                  className={`rounded-md px-2 py-0.5 text-[10px] font-semibold border ${
                    isPaused
                      ? 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                      : isArchived
                      ? 'bg-[var(--surface-sunken)] border-[var(--danger)]/40 text-[var(--danger)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--ok)]/40 text-[var(--ok)] capitalize'
                  }`}
                >
                  {isPaused ? pausedLabel : system.status}
                </span>
                {system.priority === 'essential' && (
                  <span className="rounded-md bg-[var(--ember-soft)] px-2 py-0.5 text-[10px] font-semibold text-[var(--ember-text)] border border-[var(--ember)]/30">
                    Essential
                  </span>
                )}
              </div>
              <h2 id="system-detail-title" className="text-lg sm:text-xl font-semibold text-[var(--text)] mt-0.5 break-words">
                {system.name}
              </h2>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex h-11 w-11 shrink-0 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
            aria-label="Close system details"
          >
            <X className="h-5 w-5 stroke-[1.75]" />
          </button>
        </div>

        {/* Scrollable Body */}
        <div className="flex-1 overflow-y-auto pt-4 space-y-4 pr-1">
          {/* Purpose & Why It Matters */}
          {system.purpose && (
            <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5">
              <p className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Purpose</p>
              <p className="text-sm text-[var(--text)] mt-1 leading-relaxed">
                {system.purpose}
              </p>
              {system.whyItMatters && (
                <div className="mt-2 pt-2 border-t border-[var(--line)]">
                  <p className="text-[11px] font-semibold text-[var(--text-2)]">Why It Matters</p>
                  <p className="text-xs text-[var(--text-2)] mt-0.5">{system.whyItMatters}</p>
                </div>
              )}
            </div>
          )}

          {/* Action Spectrum: Minimum, Standard, Stretch */}
          <div className="space-y-2.5">
            <h3 className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)] px-1">
              Action Spectrum
            </h3>

            {/* Minimum */}
            <div className="rounded-xl border border-[var(--ember)]/40 bg-[var(--surface-sunken)] p-3.5 flex items-start justify-between gap-3">
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="text-[10px] font-semibold uppercase tracking-wide text-[var(--ember-text)] bg-[var(--ember-soft)] px-2 py-0.5 rounded-md border border-[var(--ember)]/25">
                    Minimum
                  </span>
                  <span className="text-[11px] text-[var(--text-2)]">Smallest useful action</span>
                </div>
                <p className="mt-1 text-sm font-semibold text-[var(--text)]">{system.minimum.title}</p>
                {system.minimum.description && (
                  <p className="mt-0.5 text-xs text-[var(--text-2)]">{system.minimum.description}</p>
                )}
              </div>
              {onDoAction && !isPaused && !isArchived && (
                <button
                  type="button"
                  disabled={!canDoMinimum}
                  onClick={() => canDoMinimum && onDoAction(system, 'minimum')}
                  className="min-h-[44px] shrink-0 rounded-[10px] bg-[var(--primary)] hover:opacity-90 px-3.5 py-2 text-xs font-semibold text-[var(--on-primary)] transition-opacity disabled:opacity-45 disabled:cursor-not-allowed"
                >
                  {canDoMinimum ? 'Do minimum' : 'Link practice'}
                </button>
              )}
            </div>

            {/* Standard */}
            <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 flex items-start justify-between gap-3">
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-2)] bg-[var(--surface)] px-2 py-0.5 rounded-md border border-[var(--line)]">
                    Standard
                  </span>
                  <span className="text-[11px] text-[var(--text-2)]">Normal energy version</span>
                </div>
                <p className="mt-1 text-sm font-semibold text-[var(--text)]">{system.standard.title}</p>
                {system.standard.description && (
                  <p className="mt-0.5 text-xs text-[var(--text-2)]">{system.standard.description}</p>
                )}
              </div>
              {onDoAction && !isPaused && !isArchived && (
                <button
                  type="button"
                  disabled={!canDoStandard}
                  onClick={() => canDoStandard && onDoAction(system, 'standard')}
                  className="min-h-[44px] shrink-0 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] px-3.5 py-2 text-xs font-semibold text-[var(--text)] transition-colors disabled:opacity-45 disabled:cursor-not-allowed"
                >
                  {canDoStandard ? 'Do standard' : 'Link practice'}
                </button>
              )}
            </div>

            {/* Stretch */}
            {system.stretch && (
              <div className="rounded-xl border border-[var(--warn)]/40 bg-[var(--surface-sunken)] p-3.5 flex items-start justify-between gap-3">
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="text-[10px] font-semibold uppercase tracking-wide text-[var(--warn)] bg-[var(--surface)] px-2 py-0.5 rounded-md border border-[var(--warn)]/30">
                      Stretch
                    </span>
                    <span className="text-[11px] text-[var(--text-2)]">Optional higher effort</span>
                  </div>
                  <p className="mt-1 text-sm font-semibold text-[var(--text)]">{system.stretch.title}</p>
                  {system.stretch.description && (
                    <p className="mt-0.5 text-xs text-[var(--text-2)]">{system.stretch.description}</p>
                  )}
                </div>
                {onDoAction && !isPaused && !isArchived && (
                  <button
                    type="button"
                    disabled={!canDoStretch}
                    onClick={() => canDoStretch && onDoAction(system, 'stretch')}
                    className="min-h-[44px] shrink-0 rounded-[10px] bg-[var(--ember)] hover:opacity-90 px-3.5 py-2 text-xs font-semibold text-[var(--on-ember)] transition-opacity disabled:opacity-45 disabled:cursor-not-allowed"
                  >
                    {canDoStretch ? 'Choose stretch' : 'Link practice'}
                  </button>
                )}
              </div>
            )}
          </div>

          {/* Trigger & Recovery */}
          {(system.trigger || system.recoveryAction) && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {system.trigger && (
                <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--text-2)]">
                    <Clock className="h-3.5 w-3.5 stroke-[1.75] text-[var(--ok)]" />
                    <span>Anchor Cue</span>
                  </div>
                  <p className="mt-1 text-xs font-medium text-[var(--text)]">{system.trigger}</p>
                </div>
              )}

              {system.recoveryAction && (
                <div className="rounded-xl border border-[var(--ember)]/30 bg-[var(--ember-soft)] p-3.5">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--ember-text)]">
                    <RotateCcw className="h-3.5 w-3.5 stroke-[1.75]" />
                    <span>Recovery Option</span>
                  </div>
                  <p className="mt-1 text-xs font-medium text-[var(--text)]">{system.recoveryAction}</p>
                </div>
              )}
            </div>
          )}

          {/* Real-Life Plans (Contingencies & Pause Rules) */}
          {contingencyItems.length > 0 && (
            <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 space-y-2.5">
              <div className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                <ShieldAlert className="h-3.5 w-3.5 stroke-[1.75] text-[var(--warn)]" />
                <span>Real-Life Plans</span>
              </div>
              <div className="space-y-2">
                {contingencyItems.map(item => (
                  <div key={item.label} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2">
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--ember-text)] block">
                      {item.label}
                    </span>
                    <p className="text-xs text-[var(--text)] mt-0.5 leading-relaxed">{item.value}</p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Linked Practices (Direct Completion Invariant via state.ev) */}
          <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 space-y-2.5">
            <div className="flex items-center justify-between">
              <h4 className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Linked Practices
              </h4>
              <span className="text-[11px] text-[var(--text-2)]">
                {linkedPractices.length > 0 ? 'Tap to log completion today' : 'None linked yet'}
              </span>
            </div>
            {linkedPractices.length > 0 ? (
              <div className="space-y-1.5">
                {linkedPractices.map(practice => {
                  const checked = isPracticeChecked(practice.id);
                  const isCountHabit = practice.k === 'count';
                  const currentCount = getPracticeCount ? getPracticeCount(practice.id) : 0;
                  const targetCount = practice.g || 1;
                  return (
                    <button
                      key={practice.id}
                      type="button"
                      onClick={() => onTogglePractice(practice.id)}
                      className={`min-h-[44px] flex items-center justify-between w-full rounded-[10px] p-2.5 border transition-colors text-left ${
                        checked
                          ? 'bg-[var(--surface)] border-[var(--ok)]/50 text-[var(--text)]'
                          : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                      }`}
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <span className="text-lg shrink-0">{practice.e}</span>
                        <div className="min-w-0">
                          <p className="text-xs font-semibold text-[var(--text)] truncate">{practice.n}</p>
                          <p className="text-[10px] text-[var(--text-2)] tabular-nums">
                            {isCountHabit
                              ? `${currentCount} / ${targetCount} ${practice.u || 'units'} today`
                              : practice.k || 'check'}
                          </p>
                        </div>
                      </div>
                      {isCountHabit ? (
                        <span className="inline-flex items-center gap-1 rounded-[8px] bg-[var(--primary)] px-2.5 py-1 text-xs font-semibold text-[var(--on-primary)] tabular-nums shrink-0">
                          <Plus className="h-3.5 w-3.5 stroke-[1.75]" />
                          <span>{currentCount}/{targetCount}</span>
                        </span>
                      ) : (
                        <div
                          className={`flex h-7 w-7 items-center justify-center rounded-[8px] border transition-colors shrink-0 ${
                            checked
                              ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                              : 'border-[var(--line)] bg-[var(--surface-sunken)] text-transparent'
                          }`}
                        >
                          <Check className="h-4 w-4 stroke-[2]" />
                        </div>
                      )}
                    </button>
                  );
                })}
              </div>
            ) : (
              <p className="text-xs text-[var(--text-2)]">
                Edit this system and expand "More options" to link an existing daily habit or skill so completions update canonical progress.
              </p>
            )}
          </div>

          {/* Connected App Records (Read-Only Links & References) */}
          {hasConnectedRecords && linkedEntities && (
            <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 space-y-2.5">
              <div className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                <Link2 className="h-3.5 w-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span>Connected Records</span>
              </div>
              <div className="space-y-1.5 text-xs">
                {linkedEntities.goals.map(g => (
                  <div key={g.id} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2 flex items-center justify-between gap-2">
                    <span className="font-medium text-[var(--text)] truncate flex items-center gap-1.5">
                      <Target className="h-3.5 w-3.5 text-[var(--text-2)] shrink-0 stroke-[1.75]" />
                      <span className="truncate">{g.title}</span>
                    </span>
                    <span className="text-[10px] text-[var(--text-2)] shrink-0">Goal</span>
                  </div>
                ))}
                {linkedEntities.targets.map(t => (
                  <div key={t.id} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2 flex items-center justify-between gap-2">
                    <span className="font-medium text-[var(--text)] truncate flex items-center gap-1.5">
                      <Ruler className="h-3.5 w-3.5 text-[var(--text-2)] shrink-0 stroke-[1.75]" />
                      <span className="truncate">{t.title}</span>
                    </span>
                    <span className="text-[10px] text-[var(--text-2)] shrink-0">Target</span>
                  </div>
                ))}
                {linkedEntities.routines.map(r => (
                  <div key={r.id} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2 flex items-center justify-between gap-2">
                    <span className="font-medium text-[var(--text)] truncate flex items-center gap-1.5">
                      <Repeat className="h-3.5 w-3.5 text-[var(--text-2)] shrink-0 stroke-[1.75]" />
                      <span className="truncate">{r.name}</span>
                    </span>
                    <span className="text-[10px] text-[var(--text-2)] shrink-0">{r.targetTime || 'Routine'}</span>
                  </div>
                ))}
                {linkedEntities.timeBlocks.map(b => (
                  <div key={b.id} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2 flex items-center justify-between gap-2">
                    <span className="font-medium text-[var(--text)] truncate flex items-center gap-1.5">
                      <Clock className="h-3.5 w-3.5 text-[var(--text-2)] shrink-0 stroke-[1.75]" />
                      <span className="truncate">{b.title}</span>
                    </span>
                    <span className="text-[10px] text-[var(--text-2)] tabular-nums shrink-0">{b.timeLabel || 'Block'}</span>
                  </div>
                ))}
                {linkedEntities.reminders.map(rem => (
                  <div key={rem.id} className="rounded-[8px] bg-[var(--surface)] border border-[var(--line)] px-3 py-2 flex items-center justify-between gap-2">
                    <span className="font-medium text-[var(--text)] truncate flex items-center gap-1.5">
                      <Bell className="h-3.5 w-3.5 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                      <span className="truncate">{rem.title}{rem.timeLabel ? ` (${rem.timeLabel})` : ''}</span>
                    </span>
                    <span className="text-[10px] text-[var(--text-2)] shrink-0">Managed in Reminders</span>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Friction Review & System Adjustment */}
          {adjustment !== 'no_change' && (
            <div className="rounded-xl border border-[var(--warn)]/40 bg-[var(--surface-sunken)] p-4 space-y-2">
              <div className="flex items-center gap-2 text-[var(--warn)]">
                <AlertCircle className="h-4 w-4 stroke-[1.75] shrink-0" />
                <h4 className="text-xs font-semibold uppercase tracking-wider">
                  System Adjustment Suggestion
                </h4>
              </div>
              <p className="text-xs text-[var(--text)] leading-relaxed">{adjustmentNote}</p>
              <div className="pt-1">
                <button
                  type="button"
                  onClick={() => onEdit(system)}
                  className="min-h-[44px] rounded-[10px] bg-[var(--ember)] hover:opacity-90 px-3.5 py-1.5 text-xs font-semibold text-[var(--on-ember)] transition-opacity"
                >
                  Edit system
                </button>
              </div>
            </div>
          )}

          {/* Weekly Consistency */}
          {summary && (
            <div className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 flex items-center justify-between text-xs">
              <div className="flex items-center gap-2 text-[var(--text-2)]">
                <Calendar className="h-4 w-4 stroke-[1.75] text-[var(--ok)]" />
                <span>Active days this week:</span>
              </div>
              <span className="font-semibold text-[var(--ok)] text-sm tabular-nums">
                {summary.activeDaysThisWeek} / 7
              </span>
            </div>
          )}

          {/* Compassionate Pause Reason Picker */}
          {showPauseReasons && !isPaused && !isArchived && (
            <div className="rounded-xl border border-[var(--line-strong)] bg-[var(--surface-sunken)] p-4 space-y-2.5">
              <p className="text-xs font-semibold text-[var(--text)]">
                Choose a pause reason (keeps history intact, zero guilt):
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                {PAUSE_REASONS.map(reason => (
                  <button
                    key={reason.id}
                    type="button"
                    onClick={() => {
                      onPause(system.id, reason.id);
                      setShowPauseReasons(false);
                    }}
                    className="min-h-[44px] rounded-[10px] border border-[var(--line)] bg-[var(--surface)] hover:border-[var(--line-strong)] px-3 py-2 text-left transition-colors"
                  >
                    <span className="text-xs font-semibold text-[var(--text)] block">{reason.label}</span>
                    <span className="text-[10px] text-[var(--text-2)] block">{reason.desc}</span>
                  </button>
                ))}
              </div>
              <button
                type="button"
                onClick={() => setShowPauseReasons(false)}
                className="min-h-[44px] w-full rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
            </div>
          )}

          {/* Confirmations */}
          {showArchiveConfirm && (
            <div className="rounded-xl border border-[var(--danger)]/40 bg-[var(--surface-sunken)] p-4 space-y-2.5">
              <p className="text-xs font-semibold text-[var(--danger)]">
                Archive this life system?
              </p>
              <p className="text-xs text-[var(--text-2)]">
                Archiving hides it from Today while keeping all historical completion data intact.
              </p>
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setShowArchiveConfirm(false)}
                  className="min-h-[44px] flex-1 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onArchive(system.id);
                    setShowArchiveConfirm(false);
                    onClose();
                  }}
                  className="min-h-[44px] flex-1 rounded-[10px] bg-[var(--danger)] text-xs font-semibold text-[var(--on-danger)] hover:opacity-90"
                >
                  Confirm Archive
                </button>
              </div>
            </div>
          )}

          {showDeleteConfirm && (
            <div className="rounded-xl border border-[var(--danger)]/40 bg-[var(--surface-sunken)] p-4 space-y-2.5">
              <p className="text-xs font-semibold text-[var(--danger)]">
                Delete this system definition?
              </p>
              <p className="text-xs text-[var(--text-2)]">
                This removes the system setup. Linked habits and history in state.ev remain untouched.
              </p>
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setShowDeleteConfirm(false)}
                  className="min-h-[44px] flex-1 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onDelete(system.id);
                    setShowDeleteConfirm(false);
                    onClose();
                  }}
                  className="min-h-[44px] flex-1 rounded-[10px] bg-[var(--danger)] text-xs font-semibold text-[var(--on-danger)] hover:opacity-90"
                >
                  Confirm Delete
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Footer Actions */}
        <div className="pt-4 border-t border-[var(--line)] flex items-center justify-between gap-2 shrink-0 flex-wrap">
          <div className="flex items-center gap-1.5">
            {isPaused || isArchived ? (
              <button
                type="button"
                onClick={() => onResume(system.id)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs font-semibold text-[var(--text)] hover:border-[var(--line-strong)]"
              >
                <Play className="h-3.5 w-3.5 stroke-[1.75] text-[var(--ok)]" />
                <span>Resume</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => setShowPauseReasons(prev => !prev)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <Pause className="h-3.5 w-3.5 stroke-[1.75]" />
                <span>Pause</span>
              </button>
            )}

            {!isArchived && (
              <button
                type="button"
                onClick={() => setShowArchiveConfirm(true)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--danger)]"
              >
                <Archive className="h-3.5 w-3.5 stroke-[1.75]" />
                <span>Archive</span>
              </button>
            )}

            <button
              type="button"
              onClick={() => setShowDeleteConfirm(true)}
              aria-label={`Delete ${system.name}`}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--danger)]"
            >
              <Trash2 className="h-4 w-4 stroke-[1.75]" />
            </button>
          </div>

          <button
            type="button"
            onClick={() => onEdit(system)}
            className="min-h-[44px] flex items-center gap-1.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 px-4 py-2 text-xs font-semibold text-[var(--on-primary)] transition-opacity"
          >
            <Edit2 className="h-3.5 w-3.5 stroke-[1.75]" />
            <span>Edit system</span>
          </button>
        </div>
      </div>
    </div>
  );
};
