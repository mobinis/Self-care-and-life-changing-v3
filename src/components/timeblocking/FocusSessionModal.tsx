import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  Play,
  Pause,
  CheckCircle2,
  X,
  ListTodo,
  FileText,
  AlertTriangle,
  Trash2,
  Clock,
  Award,
  Zap,
  Compass,
  Coffee,
  Plus,
  RotateCcw,
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  FocusSessionOutcome,
  FocusSessionPreset,
  FOCUS_PRESET_CONFIGS,
  calculateFocusRewards,
  getRestorativeBreakRecommendation,
} from '../../utils/focusSessionEngine';
import { computeSnapshot } from '../../utils/timeBlockTimerEngine';
import { resolveEffectiveBlockDuration, resolveEffectiveBlockTitle } from '../../utils/timeBlockLifecycle';
import { TimeBlockTask } from '../../types';

interface FocusSessionModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialTask?: TimeBlockTask | null;
  onSessionComplete?: (
    taskId: string,
    outcome: FocusSessionOutcome,
    notes: string,
    elapsedMinutes?: number
  ) => void;
}

interface ChecklistEntry {
  id: string;
  text: string;
  completed: boolean;
}

export const FocusSessionModal: React.FC<FocusSessionModalProps> = ({
  isOpen,
  onClose,
  initialTask,
  onSessionComplete,
}) => {
  const {
    state: appState,
    activeTimeBlockTimer,
    startPersistedTimer,
    pausePersistedTimer,
    resumePersistedTimer,
    startPersistedTimerRest,
    resumeWorkFromRest,
    extendPersistedTimer,
    switchTimerToSmallerVersion,
    logTimerInterruption,
    finishPersistedTimer,
    cancelPersistedTimer,
    dismissTimerRecoveredNotice,
  } = useApp();

  const tbSettings = appState.userSettings?.timeBlockingSettings;
  const shortRestDefault = Math.max(1, Math.min(60, tbSettings?.shortRestMinutes ?? 5));
  const longRestDefault = Math.max(5, Math.min(90, tbSettings?.longRestMinutes ?? 15));

  const [nowEpochMs, setNowEpochMs] = useState<number>(() => Date.now());
  const [draftMinutes, setDraftMinutes] = useState<number>(25);
  const [draftVariant, setDraftVariant] = useState<'minimum' | 'standard' | 'stretch'>('standard');
  const [notesDraft, setNotesDraft] = useState<string>('');
  const [checklist, setChecklist] = useState<ChecklistEntry[]>([
    { id: 'c1', text: 'Define sprint goal', completed: false },
    { id: 'c2', text: 'Eliminate distractions', completed: false },
    { id: 'c3', text: 'Execute core flow', completed: false },
  ]);
  const [activeTab, setActiveTab] = useState<'checklist' | 'notes'>('checklist');
  const [newChecklistText, setNewChecklistText] = useState('');
  const [showEndDialog, setShowEndDialog] = useState(false);
  const [loggedMinutesInput, setLoggedMinutesInput] = useState<string>('');
  const [showInterruptInput, setShowInterruptInput] = useState(false);
  const [interruptReason, setInterruptReason] = useState('');

  // Reset idle draft state whenever opening without an active persisted timer
  useEffect(() => {
    if (!isOpen) return;
    setShowEndDialog(false);
    setShowInterruptInput(false);
    setInterruptReason('');
    if (!activeTimeBlockTimer) {
      if (initialTask) {
        setDraftMinutes(resolveEffectiveBlockDuration(initialTask));
        setDraftVariant(initialTask.activeScopeVariant || 'standard');
        setNotesDraft(initialTask.notes || '');
      } else {
        setDraftMinutes(25);
        setDraftVariant('standard');
        setNotesDraft('');
      }
    } else {
      setNotesDraft(activeTimeBlockTimer.notes || initialTask?.notes || '');
    }
  }, [isOpen, initialTask, activeTimeBlockTimer]);

  // 1-second live tick whenever modal is open and persisted timer exists
  useEffect(() => {
    if (!isOpen || !activeTimeBlockTimer) return;
    setNowEpochMs(Date.now());
    const id = setInterval(() => {
      setNowEpochMs(Date.now());
    }, 1000);
    return () => clearInterval(id);
  }, [isOpen, activeTimeBlockTimer]);

  if (!isOpen) return null;

  const timer = activeTimeBlockTimer;
  const snapshot = timer ? computeSnapshot(timer, nowEpochMs) : null;

  const displayTitle = timer
    ? timer.title
    : initialTask
    ? resolveEffectiveBlockTitle(initialTask)
    : 'Deep Focus Sprint';

  const isRestPhase =
    timer?.phase === 'short_rest' ||
    timer?.phase === 'long_rest' ||
    timer?.phase === 'custom_rest';
  const isPaused = timer?.phase === 'paused';

  const totalTargetSecs = snapshot ? snapshot.phaseTargetSeconds : Math.max(60, draftMinutes * 60);
  const progressRatio = snapshot
    ? Math.min(1, snapshot.phaseElapsedSeconds / Math.max(1, totalTargetSecs))
    : 0;
  const strokeDashoffset = 283 * (1 - progressRatio);

  const formattedMainClock = snapshot
    ? snapshot.formattedRemaining
    : `${String(draftMinutes).padStart(2, '0')}:00`;

  const linkedTask =
    (timer?.linkedBlockId
      ? (appState.timeBlocks || []).find(b => b.id === timer.linkedBlockId)
      : null) || initialTask || null;

  const smallerStepMins = linkedTask?.minimumDurationMinutes
    ? Math.max(5, Math.min(120, linkedTask.minimumDurationMinutes))
    : 15;
  const smallerStepTitle = linkedTask?.minimumTitle?.trim() || undefined;

  const handleStartNewTimer = () => {
    startPersistedTimer({
      blockId: initialTask?.id || null,
      title: displayTitle,
      category: initialTask?.category || 'deep-work',
      targetMinutes: Math.max(1, draftMinutes),
      variant: draftVariant,
    });
  };

  const handleApplyIdlePreset = (preset: FocusSessionPreset) => {
    soundManager.playChime('click');
    setDraftMinutes(FOCUS_PRESET_CONFIGS[preset].minutes);
  };

  const handleSelectVariant = (variant: 'minimum' | 'standard' | 'stretch') => {
    soundManager.playChime('click');
    setDraftVariant(variant);
    if (!initialTask) return;
    if (variant === 'minimum') {
      setDraftMinutes(initialTask.minimumDurationMinutes || 15);
    } else if (variant === 'stretch') {
      setDraftMinutes(
        initialTask.stretchDurationMinutes ||
          Math.max(initialTask.estimatedDurationMinutes || 25, 45)
      );
    } else {
      setDraftMinutes(initialTask.standardDurationMinutes || initialTask.estimatedDurationMinutes || 25);
    }
  };

  const handleAddChecklistItem = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newChecklistText.trim()) return;
    setChecklist(prev => [
      ...prev,
      { id: `item_${Date.now()}`, text: newChecklistText.trim(), completed: false },
    ]);
    setNewChecklistText('');
    soundManager.playChime('click');
  };

  const handleToggleChecklist = (itemId: string) => {
    setChecklist(prev =>
      prev.map(item => {
        if (item.id === itemId) {
          if (!item.completed) soundManager.playChime('success');
          return { ...item, completed: !item.completed };
        }
        return item;
      })
    );
  };

  const handleDeleteChecklistItem = (itemId: string) => {
    setChecklist(prev => prev.filter(item => item.id !== itemId));
  };

  const handleCommitInterruption = (e: React.FormEvent) => {
    e.preventDefault();
    logTimerInterruption(interruptReason.trim() || 'External interruption', true);
    setInterruptReason('');
    setShowInterruptInput(false);
  };

  const handleFinishOutcome = (outcome: 'completed' | 'partly_done' | 'interrupted' | 'cancelled') => {
    const parsedMinutes = parseInt(loggedMinutesInput, 10);
    const overrideMinutes =
      Number.isFinite(parsedMinutes) && parsedMinutes >= 1 ? Math.min(720, parsedMinutes) : undefined;
    const summary = finishPersistedTimer(outcome, notesDraft, overrideMinutes);
    const workMins =
      overrideMinutes ??
      summary?.actualWorkMinutes ??
      Math.max(1, Math.round((snapshot?.workSeconds || 0) / 60));
    const blockId = summary?.linkedBlockId || initialTask?.id || '';
    if (onSessionComplete) {
      const mappedOutcome: FocusSessionOutcome =
        outcome === 'cancelled' ? 'interrupted' : outcome;
      onSessionComplete(blockId, mappedOutcome, notesDraft, workMins);
    }
    setShowEndDialog(false);
    onClose();
  };

  const renderPresetIcon = (preset: FocusSessionPreset) => {
    if (preset === 'pomodoro') return <Clock className="w-3.5 h-3.5" />;
    if (preset === 'deep_sprint') return <Zap className="w-3.5 h-3.5" />;
    return <Compass className="w-3.5 h-3.5" />;
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/55"
      role="dialog"
      aria-modal="true"
      aria-label="Focus Session Timer"
    >
      <div className="relative w-full max-w-lg rounded-t-2xl sm:rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] text-[var(--text)] overflow-hidden flex flex-col max-h-[92vh]">
        {/* Header */}
        <div className="flex items-center justify-between p-4 border-b border-[var(--line)]">
          <div className="flex items-center gap-2">
            <span
              className={`w-2.5 h-2.5 rounded-full ${
                isRestPhase
                  ? 'bg-[var(--ok)]'
                  : isPaused
                  ? 'bg-[var(--warn)]'
                  : 'bg-[var(--ember)]'
              }`}
            />
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
              {snapshot ? snapshot.phaseLabel : 'Focus Timer'}
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close focus session"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Restart Recovery Banner */}
        {timer?.recoveredFromRestart && (
          <div
            role="status"
            className="px-4 py-2.5 bg-[var(--ember-soft)] border-b border-[var(--ember)]/40 flex items-center justify-between gap-2 text-xs"
          >
            <span className="font-medium text-[var(--text)]">
              Restored timer across reload ({snapshot?.formattedWork} work preserved).
            </span>
            <button
              type="button"
              onClick={dismissTimerRecoveredNotice}
              className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] shrink-0"
            >
              Dismiss
            </button>
          </div>
        )}

        {/* Content Body */}
        <div className="p-5 flex-1 overflow-y-auto flex flex-col items-center gap-4">
          {/* Title & Idle Presets / Scope Variants */}
          <div className="text-center w-full">
            <h2 className="text-lg font-semibold text-[var(--text)] break-words px-2 leading-snug">
              {displayTitle}
            </h2>

            {!timer && (
              <div className="flex flex-col gap-2 mt-2.5">
                {initialTask &&
                  (initialTask.minimumTitle ||
                    initialTask.minimumDurationMinutes ||
                    initialTask.stretchTitle ||
                    initialTask.stretchDurationMinutes) && (
                    <div
                      className="flex items-center justify-center gap-1.5 flex-wrap"
                      role="group"
                      aria-label="Block scope variant"
                    >
                      {(['minimum', 'standard', 'stretch'] as const).map(v => (
                        <button
                          key={v}
                          type="button"
                          onClick={() => handleSelectVariant(v)}
                          aria-pressed={draftVariant === v}
                          className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-semibold capitalize border transition-colors ${
                            draftVariant === v
                              ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)]'
                              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                          }`}
                        >
                          {v}
                        </button>
                      ))}
                    </div>
                  )}

                <div className="flex items-center justify-center gap-1.5 flex-wrap">
                  {(['pomodoro', 'deep_sprint', 'ultradian'] as FocusSessionPreset[]).map(p => {
                    const cfg = FOCUS_PRESET_CONFIGS[p];
                    const isSelected = draftMinutes === cfg.minutes;
                    return (
                      <button
                        key={p}
                        type="button"
                        onClick={() => handleApplyIdlePreset(p)}
                        className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors flex items-center gap-1.5 tabular-nums ${
                          isSelected
                            ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                        }`}
                      >
                        {renderPresetIcon(p)}
                        <span>
                          {cfg.label} ({cfg.minutes}m)
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            )}
          </div>

          {/* Circular Countdown Ring */}
          <div className="relative w-48 h-48 flex items-center justify-center my-1">
            <svg className="w-full h-full -rotate-90" viewBox="0 0 100 100">
              <circle
                cx="50"
                cy="50"
                r="45"
                fill="transparent"
                stroke="var(--surface-sunken)"
                strokeWidth="5"
              />
              <circle
                cx="50"
                cy="50"
                r="45"
                fill="transparent"
                stroke={isRestPhase ? 'var(--ok)' : isPaused ? 'var(--warn)' : 'var(--ember)'}
                strokeWidth="5"
                strokeDasharray="283"
                strokeDashoffset={strokeDashoffset}
                strokeLinecap="round"
                className="transition-all duration-500"
              />
            </svg>

            <div className="absolute flex flex-col items-center justify-center">
              <span className="text-4xl font-bold font-mono tabular-nums tracking-tight text-[var(--text)]">
                {formattedMainClock}
              </span>
              <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)] mt-1 text-center px-2">
                {snapshot
                  ? isPaused
                    ? 'Paused'
                    : isRestPhase
                    ? 'Rest Interval'
                    : snapshot.isOvertime
                    ? 'Overtime'
                    : 'Focus Mode'
                  : 'Ready'}
              </span>
            </div>
          </div>

          {/* Separated Work / Paused / Rest / Total Counters */}
          {snapshot && (
            <div className="w-full grid grid-cols-2 sm:grid-cols-4 gap-1.5">
              <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center">
                <span className="text-[10px] font-medium text-[var(--text-2)] block">Work</span>
                <span className="text-xs font-mono font-semibold tabular-nums text-[var(--text)]">
                  {snapshot.formattedWork}
                </span>
              </div>
              <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center">
                <span className="text-[10px] font-medium text-[var(--text-2)] block">
                  Paused (not counted)
                </span>
                <span className="text-xs font-mono font-semibold tabular-nums text-[var(--warn)]">
                  {snapshot.formattedPaused}
                </span>
              </div>
              <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center">
                <span className="text-[10px] font-medium text-[var(--text-2)] block">Rest</span>
                <span className="text-xs font-mono font-semibold tabular-nums text-[var(--ok)]">
                  {snapshot.formattedRest}
                </span>
              </div>
              <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center">
                <span className="text-[10px] font-medium text-[var(--text-2)] block">Total</span>
                <span className="text-xs font-mono font-semibold tabular-nums text-[var(--text)]">
                  {snapshot.formattedTotal}
                </span>
              </div>
            </div>
          )}

          {/* Primary Action Controls */}
          {!timer ? (
            <button
              type="button"
              onClick={handleStartNewTimer}
              className="min-h-[44px] px-6 py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center gap-2 transition-opacity"
            >
              <Play className="w-4 h-4 fill-current" />
              <span>Start Focus ({draftMinutes}m)</span>
            </button>
          ) : (
            <div className="w-full flex flex-col gap-2">
              <div className="flex items-center gap-2 flex-wrap justify-center">
                {isPaused ? (
                  <button
                    type="button"
                    onClick={resumePersistedTimer}
                    className="min-h-[44px] px-5 py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center gap-2"
                  >
                    <Play className="w-4 h-4 fill-current" />
                    <span>Resume</span>
                  </button>
                ) : isRestPhase ? (
                  <>
                    <button
                      type="button"
                      onClick={resumeWorkFromRest}
                      className="min-h-[44px] px-5 py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-xs flex items-center gap-1.5"
                    >
                      <Play className="w-4 h-4 fill-current" />
                      <span>Back to Work</span>
                    </button>
                    <button
                      type="button"
                      onClick={pausePersistedTimer}
                      className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] flex items-center gap-1.5"
                    >
                      <Pause className="w-4 h-4" />
                      <span>Pause</span>
                    </button>
                  </>
                ) : (
                  <>
                    <button
                      type="button"
                      onClick={pausePersistedTimer}
                      className="min-h-[44px] px-5 py-2.5 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] hover:opacity-90 font-semibold text-sm flex items-center gap-2"
                    >
                      <Pause className="w-4 h-4 fill-current" />
                      <span>Pause</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => startPersistedTimerRest('short_rest', shortRestDefault)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--ok)] flex items-center gap-1.5 whitespace-nowrap"
                    >
                      <Coffee className="w-3.5 h-3.5" />
                      <span>Short Rest ({shortRestDefault}m)</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => startPersistedTimerRest('long_rest', longRestDefault)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 whitespace-nowrap"
                    >
                      <Coffee className="w-3.5 h-3.5" />
                      <span>Long Rest ({longRestDefault}m)</span>
                    </button>
                  </>
                )}

                <button
                  type="button"
                  onClick={() => {
                    const approxMins = snapshot
                      ? Math.max(1, Math.round(snapshot.workSeconds / 60))
                      : draftMinutes;
                    setLoggedMinutesInput(String(approxMins));
                    setShowEndDialog(true);
                  }}
                  className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-[var(--ember-text)] font-semibold text-xs whitespace-nowrap"
                >
                  Finish Session
                </button>
              </div>

              {/* Extensions, Smaller Step & Interruption Controls */}
              <div className="flex items-center justify-center gap-1.5 flex-wrap pt-1">
                {[5, 10, 15].map(mins => (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => extendPersistedTimer(mins)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-mono font-semibold text-[var(--text)] flex items-center gap-1 tabular-nums whitespace-nowrap"
                  >
                    <Plus className="w-3 h-3" />
                    <span>{mins}m</span>
                  </button>
                ))}

                <button
                  type="button"
                  onClick={() => switchTimerToSmallerVersion(smallerStepMins, smallerStepTitle)}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--ember)] text-xs font-medium text-[var(--ember-text)] whitespace-nowrap"
                >
                  Smaller {smallerStepMins}m step
                </button>

                <button
                  type="button"
                  onClick={() => setShowInterruptInput(prev => !prev)}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--warn)] text-xs font-medium text-[var(--warn)] flex items-center gap-1 whitespace-nowrap"
                >
                  <AlertTriangle className="w-3.5 h-3.5" />
                  <span>Interruption ({timer.interruptionsCount})</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    cancelPersistedTimer();
                    onClose();
                  }}
                  aria-label="Cancel timer"
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--danger)] flex items-center gap-1 whitespace-nowrap"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>Cancel Timer</span>
                </button>
              </div>

              {showInterruptInput && (
                <form
                  onSubmit={handleCommitInterruption}
                  className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)]/40 flex items-center gap-2"
                >
                  <input
                    type="text"
                    value={interruptReason}
                    onChange={e => setInterruptReason(e.target.value)}
                    placeholder="What interrupted this block?"
                    className="flex-1 min-w-0 min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                  />
                  <button
                    type="submit"
                    className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--warn)] text-[var(--on-warn)] text-xs font-semibold whitespace-nowrap shrink-0"
                  >
                    Log & Pause
                  </button>
                </form>
              )}
            </div>
          )}

          {/* Tabs: Checklist vs Notes */}
          <div className="w-full mt-1">
            <div className="flex items-center gap-3 border-b border-[var(--line)] pb-1 mb-3">
              <button
                type="button"
                onClick={() => setActiveTab('checklist')}
                className={`min-h-[44px] px-2 text-xs font-semibold flex items-center gap-1.5 border-b-2 transition-colors tabular-nums ${
                  activeTab === 'checklist'
                    ? 'text-[var(--ember-text)] border-[var(--ember)]'
                    : 'text-[var(--text-2)] border-transparent hover:text-[var(--text)]'
                }`}
              >
                <ListTodo className="w-3.5 h-3.5" />
                <span>
                  Checklist ({checklist.filter(c => c.completed).length}/{checklist.length})
                </span>
              </button>

              <button
                type="button"
                onClick={() => setActiveTab('notes')}
                className={`min-h-[44px] px-2 text-xs font-semibold flex items-center gap-1.5 border-b-2 transition-colors ${
                  activeTab === 'notes'
                    ? 'text-[var(--ember-text)] border-[var(--ember)]'
                    : 'text-[var(--text-2)] border-transparent hover:text-[var(--text)]'
                }`}
              >
                <FileText className="w-3.5 h-3.5" />
                <span>Session Notes</span>
              </button>
            </div>

            {activeTab === 'checklist' && (
              <div className="flex flex-col gap-2">
                <form onSubmit={handleAddChecklistItem} className="flex gap-2">
                  <input
                    type="text"
                    value={newChecklistText}
                    onChange={e => setNewChecklistText(e.target.value)}
                    placeholder="Add mini-step during sprint..."
                    className="flex-1 min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:border-[var(--ember)] outline-none"
                  />
                  <button
                    type="submit"
                    className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
                  >
                    Add
                  </button>
                </form>

                <div className="flex flex-col gap-1.5 max-h-40 overflow-y-auto pr-1">
                  {checklist.map(item => (
                    <div
                      key={item.id}
                      className="flex items-center justify-between px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                    >
                      <button
                        type="button"
                        onClick={() => handleToggleChecklist(item.id)}
                        className="min-h-[44px] flex items-center gap-2.5 text-xs text-left min-w-0 flex-1"
                      >
                        <div
                          className={`w-5 h-5 rounded border flex items-center justify-center shrink-0 ${
                            item.completed
                              ? 'bg-[var(--ok)] border-[var(--ok)] text-[var(--on-ok)]'
                              : 'border-[var(--line-strong)] bg-[var(--surface)]'
                          }`}
                        >
                          {item.completed && <CheckCircle2 className="w-3.5 h-3.5" />}
                        </div>
                        <span
                          className={`break-words leading-tight flex-1 ${
                            item.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'
                          }`}
                        >
                          {item.text}
                        </span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleDeleteChecklistItem(item.id)}
                        aria-label={`Remove step ${item.text}`}
                        className="min-w-[44px] min-h-[44px] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {activeTab === 'notes' && (
              <textarea
                value={notesDraft}
                onChange={e => setNotesDraft(e.target.value)}
                placeholder="Capture realizations, distractions to review later, or notes..."
                rows={4}
                className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:border-[var(--ember)] outline-none resize-none"
              />
            )}
          </div>
        </div>

        {/* End Session Outcome Dialog */}
        {showEndDialog && snapshot && (
          <div className="absolute inset-0 z-20 bg-black/60 flex items-center justify-center p-4">
            <div className="w-full max-w-sm rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-5 text-center flex flex-col gap-3">
              <div className="w-11 h-11 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] mx-auto flex items-center justify-center">
                <Award className="w-5 h-5" />
              </div>
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Finish Focus Session
              </h3>
              <p className="text-xs text-[var(--text-2)] tabular-nums">
                Work {snapshot.formattedWork} · Rest {snapshot.formattedRest} · Paused{' '}
                {snapshot.formattedPaused}
              </p>

              {(() => {
                const approxMins = Math.max(1, Math.round(snapshot.workSeconds / 60));
                const breakRec = getRestorativeBreakRecommendation(approxMins);
                return (
                  <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-left flex flex-col gap-0.5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                        {breakRec.title}
                      </span>
                      <span className="text-[10px] font-mono tabular-nums text-[var(--text-2)]">
                        {breakRec.breakMinutes}m rest
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] leading-snug">
                      {breakRec.guidance}
                    </p>
                  </div>
                );
              })()}

              <div className="flex flex-col gap-1 text-left">
                <label
                  htmlFor="focus-logged-minutes"
                  className="text-[11px] font-medium text-[var(--text-2)]"
                >
                  Actual focused minutes to log
                </label>
                <input
                  id="focus-logged-minutes"
                  type="number"
                  min={1}
                  max={720}
                  value={loggedMinutesInput}
                  onChange={e => setLoggedMinutesInput(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm font-mono tabular-nums text-[var(--text)] outline-none focus:border-[var(--ember)]"
                />
              </div>

              <div className="grid grid-cols-1 gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => handleFinishOutcome('completed')}
                  className="min-h-[44px] py-2 px-3.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-xs flex items-center justify-between"
                >
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4" />
                    <span>Completed</span>
                  </div>
                  <span className="text-[10px] font-mono tabular-nums opacity-90">
                    +{calculateFocusRewards(Math.max(5, Math.round(snapshot.workSeconds / 60)), 'completed').xp} XP
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleFinishOutcome('partly_done')}
                  className="min-h-[44px] py-2 px-3.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text)] font-semibold text-xs flex items-center justify-between"
                >
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-[var(--ok)]" />
                    <span>Partly Done</span>
                  </div>
                  <span className="text-[10px] text-[var(--ok)] font-mono tabular-nums">
                    Save effort
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleFinishOutcome('interrupted')}
                  className="min-h-[44px] py-2 px-3.5 rounded-lg bg-[var(--surface)] hover:bg-[var(--surface-sunken)] text-[var(--text-2)] font-semibold text-xs flex items-center justify-between border border-[var(--line)]"
                >
                  <div className="flex items-center gap-2">
                    <AlertTriangle className="w-4 h-4 text-[var(--warn)]" />
                    <span>Interrupted</span>
                  </div>
                  <span className="text-[10px] text-[var(--text-2)] font-mono tabular-nums">
                    +5 XP
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleFinishOutcome('cancelled')}
                  className="min-h-[44px] py-2 px-3.5 rounded-lg bg-[var(--surface)] hover:bg-[var(--surface-sunken)] text-[var(--text-2)] font-medium text-xs flex items-center justify-center border border-[var(--line)]"
                >
                  Cancel Block Run
                </button>
              </div>

              <button
                type="button"
                onClick={() => setShowEndDialog(false)}
                className="min-h-[44px] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Back to Session
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
