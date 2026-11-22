import React, { useState } from 'react';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import type { SystemStatusSummary } from '../../utils/systemSelectors';
import {
  suggestSystemAdjustment,
  getAdjustmentExplanation,
  getSystemFrictionReasons,
  getEffectivePracticeForAction,
} from '../../utils/systemSelectors';
import type { NodeItem, FrictionLogEntry } from '../../types';
import {
  X,
  Sparkles,
  Check,
  CheckCircle2,
  Clock,
  RotateCcw,
  AlertCircle,
  Pause,
  Play,
  Archive,
  Edit2,
  Trash2,
  Flame,
  Calendar,
} from 'lucide-react';

interface SystemDetailModalProps {
  isOpen: boolean;
  onClose: () => void;
  system: LifeSystem | null;
  summary?: SystemStatusSummary;
  nodes: NodeItem[];
  frictionLogs?: FrictionLogEntry[];
  onTogglePractice: (practiceId: string) => void;
  isPracticeChecked: (practiceId: string) => boolean;
  onDoAction?: (system: LifeSystem, level: SystemLevel) => void;
  onEdit: (system: LifeSystem) => void;
  onPause: (id: string) => void;
  onResume: (id: string) => void;
  onArchive: (id: string) => void;
  onDelete: (id: string) => void;
}

export const SystemDetailModal: React.FC<SystemDetailModalProps> = ({
  isOpen,
  onClose,
  system,
  summary,
  nodes,
  frictionLogs = [],
  onTogglePractice,
  isPracticeChecked,
  onDoAction,
  onEdit,
  onPause,
  onResume,
  onArchive,
  onDelete,
}) => {
  const [showArchiveConfirm, setShowArchiveConfirm] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);

  if (!isOpen || !system) return null;

  const linkedPractices = nodes.filter(n =>
    system.practiceIds.includes(n.id) ||
    (system.minimum.linkedPracticeIds || []).includes(n.id) ||
    (system.standard.linkedPracticeIds || []).includes(n.id) ||
    (system.stretch?.linkedPracticeIds || []).includes(n.id)
  );

  const frictionReasons = getSystemFrictionReasons(frictionLogs, system);
  const adjustment = summary
    ? suggestSystemAdjustment(summary, frictionReasons)
    : 'no_change';
  const adjustmentNote = getAdjustmentExplanation(adjustment);

  const isPaused = system.status === 'paused';
  const isArchived = system.status === 'archived';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm p-0 sm:p-4 overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="system-detail-title"
    >
      <div className="relative w-full max-w-lg rounded-t-3xl sm:rounded-3xl border border-stone-800 bg-[#161a17] p-6 shadow-2xl max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="flex items-start justify-between pb-4 border-b border-stone-800 shrink-0">
          <div className="flex items-center gap-3">
            <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-stone-800/90 text-3xl border border-stone-700/60 shadow-inner">
              {system.icon || '⚙️'}
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-[11px] font-bold uppercase tracking-wider text-emerald-400">
                  Life System
                </span>
                <span
                  className={`rounded-full px-2 py-0.5 text-[10px] font-semibold border ${
                    isPaused
                      ? 'bg-stone-800 border-stone-700 text-stone-400'
                      : isArchived
                      ? 'bg-rose-950/40 border-rose-900/60 text-rose-400'
                      : 'bg-emerald-950/60 border-emerald-800/50 text-emerald-300'
                  }`}
                >
                  {system.status}
                </span>
                {system.priority === 'essential' && (
                  <span className="rounded-full bg-rose-500/15 px-2 py-0.5 text-[10px] font-bold text-rose-300 border border-rose-500/20">
                    Essential
                  </span>
                )}
              </div>
              <h2 id="system-detail-title" className="text-xl font-bold text-stone-100 mt-0.5">
                {system.name}
              </h2>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex h-10 w-10 items-center justify-center rounded-2xl bg-stone-800/80 text-stone-400 hover:text-white transition-colors"
            aria-label="Close dialog"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Scrollable Body */}
        <div className="flex-1 overflow-y-auto pt-4 space-y-4 pr-1">
          {/* Purpose & Why It Matters */}
          {system.purpose && (
            <div className="rounded-2xl border border-stone-800/80 bg-stone-900/40 p-3.5">
              <p className="text-xs font-semibold text-stone-300">Purpose</p>
              <p className="text-sm text-stone-300 mt-1 leading-relaxed">
                {system.purpose}
              </p>
              {system.whyItMatters && (
                <div className="mt-2 pt-2 border-t border-stone-800/60">
                  <p className="text-[11px] font-semibold text-stone-400">Why It Matters</p>
                  <p className="text-xs text-stone-400 mt-0.5">{system.whyItMatters}</p>
                </div>
              )}
            </div>
          )}

          {/* Action Spectrum: Minimum, Standard, Stretch */}
          <div className="space-y-2.5">
            <h3 className="text-xs font-bold uppercase tracking-wider text-stone-400 px-1">
              Action Spectrum
            </h3>

            {/* Minimum */}
            <div className="rounded-2xl border border-emerald-900/50 bg-[#131b14] p-3.5 flex items-start justify-between gap-3">
              <div className="flex-1">
                <div className="flex items-center gap-2">
                  <span className="text-[10px] font-bold uppercase tracking-wide text-emerald-400 bg-emerald-950 px-2 py-0.5 rounded-md border border-emerald-800/50">
                    Minimum
                  </span>
                  <span className="text-[11px] text-stone-400">Smallest useful action</span>
                </div>
                <p className="mt-1 text-sm font-semibold text-stone-100">{system.minimum.title}</p>
                {system.minimum.description && (
                  <p className="mt-0.5 text-xs text-stone-400">{system.minimum.description}</p>
                )}
              </div>
              {onDoAction && !isPaused && (
                <button
                  type="button"
                  onClick={() => onDoAction(system, 'minimum')}
                  className="min-h-[44px] shrink-0 rounded-xl bg-emerald-600 hover:bg-emerald-500 px-3.5 py-2 text-xs font-bold text-white transition-all active:scale-[0.98]"
                >
                  Do minimum
                </button>
              )}
            </div>

            {/* Standard */}
            <div className="rounded-2xl border border-stone-800 bg-[#161a17] p-3.5 flex items-start justify-between gap-3">
              <div className="flex-1">
                <div className="flex items-center gap-2">
                  <span className="text-[10px] font-bold uppercase tracking-wide text-stone-300 bg-stone-800 px-2 py-0.5 rounded-md border border-stone-700/60">
                    Standard
                  </span>
                  <span className="text-[11px] text-stone-400">Normal energy version</span>
                </div>
                <p className="mt-1 text-sm font-semibold text-stone-100">{system.standard.title}</p>
                {system.standard.description && (
                  <p className="mt-0.5 text-xs text-stone-400">{system.standard.description}</p>
                )}
              </div>
              {onDoAction && !isPaused && (
                <button
                  type="button"
                  onClick={() => onDoAction(system, 'standard')}
                  className="min-h-[44px] shrink-0 rounded-xl bg-stone-800 hover:bg-stone-700 px-3.5 py-2 text-xs font-bold text-stone-200 transition-all active:scale-[0.98]"
                >
                  Do standard
                </button>
              )}
            </div>

            {/* Stretch */}
            {system.stretch && (
              <div className="rounded-2xl border border-amber-900/40 bg-[#1c1813] p-3.5 flex items-start justify-between gap-3">
                <div className="flex-1">
                  <div className="flex items-center gap-2">
                    <span className="text-[10px] font-bold uppercase tracking-wide text-amber-400 bg-amber-950 px-2 py-0.5 rounded-md border border-amber-800/50">
                      Stretch
                    </span>
                    <span className="text-[11px] text-stone-400">Optional higher effort</span>
                  </div>
                  <p className="mt-1 text-sm font-semibold text-stone-100">{system.stretch.title}</p>
                  {system.stretch.description && (
                    <p className="mt-0.5 text-xs text-stone-400">{system.stretch.description}</p>
                  )}
                </div>
                {onDoAction && !isPaused && (
                  <button
                    type="button"
                    onClick={() => onDoAction(system, 'stretch')}
                    className="min-h-[44px] shrink-0 rounded-xl bg-amber-700 hover:bg-amber-600 px-3.5 py-2 text-xs font-bold text-white transition-all active:scale-[0.98]"
                  >
                    Do stretch
                  </button>
                )}
              </div>
            )}
          </div>

          {/* Trigger & Recovery */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {system.trigger && (
              <div className="rounded-2xl border border-stone-800/80 bg-stone-900/40 p-3.5">
                <div className="flex items-center gap-1.5 text-xs font-semibold text-stone-400">
                  <Clock className="h-3.5 w-3.5 text-emerald-400" />
                  <span>Anchor Cue</span>
                </div>
                <p className="mt-1 text-xs text-stone-200">{system.trigger}</p>
              </div>
            )}

            {system.recoveryAction && (
              <div className="rounded-2xl border border-indigo-950/60 bg-indigo-950/20 p-3.5">
                <div className="flex items-center gap-1.5 text-xs font-semibold text-indigo-300">
                  <RotateCcw className="h-3.5 w-3.5 text-indigo-400" />
                  <span>Recovery Option</span>
                </div>
                <p className="mt-1 text-xs text-stone-200">{system.recoveryAction}</p>
              </div>
            )}
          </div>

          {/* Linked Practices (Direct Completion Invariant via state.ev) */}
          {linkedPractices.length > 0 && (
            <div className="rounded-2xl border border-stone-800/80 bg-stone-900/30 p-3.5 space-y-2.5">
              <div className="flex items-center justify-between">
                <h4 className="text-xs font-bold uppercase tracking-wider text-stone-400">
                  Linked Practices
                </h4>
                <span className="text-[11px] text-stone-500">
                  Tap to complete for today
                </span>
              </div>
              <div className="space-y-1.5">
                {linkedPractices.map(practice => {
                  const checked = isPracticeChecked(practice.id);
                  return (
                    <button
                      key={practice.id}
                      type="button"
                      onClick={() => onTogglePractice(practice.id)}
                      className={`min-h-[44px] flex items-center justify-between w-full rounded-xl p-2.5 border transition-all text-left ${
                        checked
                          ? 'bg-emerald-950/60 border-emerald-600/50 text-emerald-200'
                          : 'bg-stone-900/70 border-stone-800 text-stone-300 hover:border-stone-700'
                      }`}
                    >
                      <div className="flex items-center gap-2.5">
                        <span className="text-lg">{practice.e}</span>
                        <div>
                          <p className="text-xs font-semibold">{practice.n}</p>
                          {practice.k && (
                            <p className="text-[10px] text-stone-500 capitalize">{practice.k}</p>
                          )}
                        </div>
                      </div>
                      <div
                        className={`flex h-7 w-7 items-center justify-center rounded-lg border transition-colors ${
                          checked
                            ? 'bg-emerald-600 border-emerald-500 text-white'
                            : 'border-stone-700 bg-stone-800/80 text-transparent'
                        }`}
                      >
                        <Check className="h-4 w-4" />
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* Friction Review & System Adjustment */}
          {adjustment !== 'no_change' && (
            <div className="rounded-2xl border border-amber-900/50 bg-amber-950/20 p-4 space-y-2">
              <div className="flex items-center gap-2 text-amber-300">
                <AlertCircle className="h-4 w-4 shrink-0" />
                <h4 className="text-xs font-bold uppercase tracking-wider">
                  System Adjustment Suggestion
                </h4>
              </div>
              <p className="text-xs text-stone-300 leading-relaxed">{adjustmentNote}</p>
              <div className="pt-1">
                <button
                  type="button"
                  onClick={() => onEdit(system)}
                  className="min-h-[36px] rounded-xl bg-amber-700 hover:bg-amber-600 px-3 py-1.5 text-xs font-semibold text-white transition-colors"
                >
                  Adjust System Settings
                </button>
              </div>
            </div>
          )}

          {/* Weekly Consistency */}
          {summary && (
            <div className="rounded-2xl border border-stone-800/80 bg-stone-900/30 p-3.5 flex items-center justify-between text-xs">
              <div className="flex items-center gap-2 text-stone-300">
                <Calendar className="h-4 w-4 text-emerald-400" />
                <span>Active days this week:</span>
              </div>
              <span className="font-bold text-emerald-400 text-sm">
                {summary.activeDaysThisWeek} / 7
              </span>
            </div>
          )}

          {/* Confirmations */}
          {showArchiveConfirm && (
            <div className="rounded-2xl border border-rose-900/60 bg-rose-950/30 p-4 space-y-2.5">
              <p className="text-xs font-bold text-rose-300">
                Archive this life system?
              </p>
              <p className="text-xs text-stone-300">
                Archiving will hide it from the Today screen while keeping all historical completion data intact.
              </p>
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setShowArchiveConfirm(false)}
                  className="min-h-[38px] flex-1 rounded-xl bg-stone-800 text-xs font-semibold text-stone-300"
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
                  className="min-h-[38px] flex-1 rounded-xl bg-rose-700 text-xs font-bold text-white"
                >
                  Confirm Archive
                </button>
              </div>
            </div>
          )}

          {showDeleteConfirm && (
            <div className="rounded-2xl border border-rose-900/60 bg-rose-950/30 p-4 space-y-2.5">
              <p className="text-xs font-bold text-rose-300">
                Delete this system configuration?
              </p>
              <p className="text-xs text-stone-300">
                This removes the system definition. Linked habits and existing history in state.ev remain untouched.
              </p>
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setShowDeleteConfirm(false)}
                  className="min-h-[38px] flex-1 rounded-xl bg-stone-800 text-xs font-semibold text-stone-300"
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
                  className="min-h-[38px] flex-1 rounded-xl bg-rose-700 text-xs font-bold text-white"
                >
                  Confirm Delete
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Footer Actions */}
        <div className="pt-4 border-t border-stone-800 flex items-center justify-between gap-2 shrink-0">
          <div className="flex items-center gap-1.5">
            {isPaused ? (
              <button
                type="button"
                onClick={() => onResume(system.id)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-xl border border-stone-700 bg-stone-800 px-3 py-2 text-xs font-semibold text-stone-200 hover:text-white"
              >
                <Play className="h-3.5 w-3.5 text-emerald-400" />
                <span>Resume</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => onPause(system.id)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-xl border border-stone-800 bg-stone-900 px-3 py-2 text-xs font-semibold text-stone-300 hover:text-white"
              >
                <Pause className="h-3.5 w-3.5" />
                <span>Pause</span>
              </button>
            )}

            {!isArchived && (
              <button
                type="button"
                onClick={() => setShowArchiveConfirm(true)}
                className="min-h-[44px] flex items-center gap-1.5 rounded-xl border border-stone-800 bg-stone-900 px-3 py-2 text-xs font-semibold text-stone-400 hover:text-rose-300"
              >
                <Archive className="h-3.5 w-3.5" />
                <span>Archive</span>
              </button>
            )}

            <button
              type="button"
              onClick={() => setShowDeleteConfirm(true)}
              className="min-h-[44px] flex items-center gap-1.5 rounded-xl border border-stone-800 bg-stone-900 px-3 py-2 text-xs font-semibold text-stone-500 hover:text-rose-400"
            >
              <Trash2 className="h-3.5 w-3.5" />
            </button>
          </div>

          <button
            type="button"
            onClick={() => onEdit(system)}
            className="min-h-[44px] flex items-center gap-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 px-4 py-2 text-xs font-bold text-white transition-all active:scale-[0.98]"
          >
            <Edit2 className="h-3.5 w-3.5" />
            <span>Edit System</span>
          </button>
        </div>
      </div>
    </div>
  );
};
