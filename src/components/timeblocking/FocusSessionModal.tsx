import React, { useState, useEffect, useRef } from 'react';
import { useApp } from '../../context/AppContext';
import {
  Play,
  Pause,
  RotateCcw,
  CheckCircle2,
  X,
  ListTodo,
  FileText,
  AlertTriangle,
  Trash2,
  Clock,
  Award,
  Zap,
  Compass
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  FocusSessionState,
  FocusSessionOutcome,
  FocusSessionPreset,
  FOCUS_PRESET_CONFIGS,
  calculateFocusRewards,
  evaluateFocusOutcome,
  formatTimeRemaining,
  createInitialFocusSession,
  getRestorativeBreakRecommendation
} from '../../utils/focusSessionEngine';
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

export const FocusSessionModal: React.FC<FocusSessionModalProps> = ({
  isOpen,
  onClose,
  initialTask,
  onSessionComplete
}) => {
  const { awardXp, awardCoins, showToast } = useApp();

  const [session, setSession] = useState<FocusSessionState>(() =>
    createInitialFocusSession(
      initialTask?.title || 'Deep Focus Sprint',
      initialTask?.actualDurationMinutes || initialTask?.estimatedDurationMinutes || 25,
      {
        category: initialTask?.category || 'deep-work',
        linkedBlockId: initialTask?.id || null,
        initialChecklist: ['Define sprint goal', 'Eliminate distractions', 'Execute core flow']
      }
    )
  );

  const [activeTab, setActiveTab] = useState<'checklist' | 'notes'>('checklist');
  const [newChecklistText, setNewChecklistText] = useState('');
  const [showEndDialog, setShowEndDialog] = useState(false);
  const [loggedMinutesInput, setLoggedMinutesInput] = useState<number>(25);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  // Sync when initialTask changes
  useEffect(() => {
    if (isOpen && initialTask) {
      const dur = initialTask.actualDurationMinutes || initialTask.estimatedDurationMinutes || 25;
      setSession(
        createInitialFocusSession(initialTask.title, dur, {
          category: initialTask.category,
          linkedBlockId: initialTask.id,
          initialChecklist: ['Define sprint goal', 'Eliminate distractions', 'Execute core flow']
        })
      );
      setShowEndDialog(false);
      setLoggedMinutesInput(dur);
    }
  }, [isOpen, initialTask]);

  // Interval Tick Effect
  useEffect(() => {
    if (session.status === 'running') {
      timerRef.current = setInterval(() => {
        setSession(prev => {
          if (prev.remainingSeconds <= 1) {
            if (timerRef.current) clearInterval(timerRef.current);
            soundManager.playChime('levelUp');
            return {
              ...prev,
              remainingSeconds: 0,
              status: 'ended'
            };
          }
          return {
            ...prev,
            remainingSeconds: prev.remainingSeconds - 1
          };
        });
      }, 1000);
    } else {
      if (timerRef.current) clearInterval(timerRef.current);
    }

    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [session.status]);

  if (!isOpen) return null;

  const totalSeconds = session.targetMinutes * 60;
  const elapsedSeconds = totalSeconds - session.remainingSeconds;
  const progressRatio = totalSeconds > 0 ? Math.min(1, elapsedSeconds / totalSeconds) : 0;
  const strokeDashoffset = 283 * (1 - progressRatio); // 2 * PI * 45 ≈ 283

  const handleStart = () => {
    soundManager.playChime('click');
    setSession(prev => ({
      ...prev,
      status: 'running',
      startedAt: prev.startedAt || Date.now()
    }));
  };

  const handlePause = () => {
    soundManager.playChime('click');
    setSession(prev => ({ ...prev, status: 'paused' }));
  };

  const handleReset = () => {
    soundManager.playChime('click');
    setSession(prev => ({
      ...prev,
      status: 'idle',
      remainingSeconds: prev.targetMinutes * 60
    }));
  };

  const handleApplyPreset = (preset: FocusSessionPreset) => {
    soundManager.playChime('click');
    const cfg = FOCUS_PRESET_CONFIGS[preset];
    setSession(prev => ({
      ...prev,
      targetMinutes: cfg.minutes,
      remainingSeconds: cfg.minutes * 60,
      status: 'idle'
    }));
  };

  const handleAddChecklistItem = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newChecklistText.trim()) return;
    setSession(prev => ({
      ...prev,
      checklist: [
        ...prev.checklist,
        {
          id: `item_${Date.now()}`,
          text: newChecklistText.trim(),
          completed: false
        }
      ]
    }));
    setNewChecklistText('');
    soundManager.playChime('click');
  };

  const handleToggleChecklist = (itemId: string) => {
    setSession(prev => ({
      ...prev,
      checklist: prev.checklist.map(item => {
        if (item.id === itemId) {
          const willBeDone = !item.completed;
          if (willBeDone) soundManager.playChime('success');
          return { ...item, completed: willBeDone };
        }
        return item;
      })
    }));
  };

  const handleDeleteChecklistItem = (itemId: string) => {
    setSession(prev => ({
      ...prev,
      checklist: prev.checklist.filter(item => item.id !== itemId)
    }));
  };

  const handleFinishOutcome = (outcome: FocusSessionOutcome) => {
    const actualMinutes = Math.max(1, loggedMinutesInput || Math.round(elapsedSeconds / 60) || session.targetMinutes);
    const rewards = calculateFocusRewards(actualMinutes, outcome);
    awardXp(rewards.xp, `Focus Session: ${session.title} (${outcome})`);
    if (rewards.coins > 0) awardCoins(rewards.coins);

    if (outcome === 'completed') {
      soundManager.playChime('levelUp');
      showToast(`Focus sprint complete: ${actualMinutes}m (+${rewards.xp} XP, +${rewards.coins} coins)`);
    } else if (outcome === 'partly_done') {
      soundManager.playChime('success');
      showToast(`Focus session logged: ${actualMinutes}m (+${rewards.xp} XP)`);
    } else {
      soundManager.playChime('click');
      showToast(`Focus session stopped (${actualMinutes}m logged).`);
    }

    if (session.linkedBlockId && onSessionComplete) {
      onSessionComplete(session.linkedBlockId, outcome, session.notes, actualMinutes);
    }

    onClose();
  };

  const renderPresetIcon = (preset: FocusSessionPreset) => {
    if (preset === 'pomodoro') return <Clock className="w-3.5 h-3.5" />;
    if (preset === 'deep_sprint') return <Zap className="w-3.5 h-3.5" />;
    return <Compass className="w-3.5 h-3.5" />;
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/55">
      <div className="relative w-full max-w-lg rounded-t-2xl sm:rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] text-[var(--text)] overflow-hidden flex flex-col max-h-[90vh]">
        {/* Header */}
        <div className="flex items-center justify-between p-4 border-b border-[var(--line)]">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-[var(--ember)]" />
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
              Active Focus Sprint
            </h3>
          </div>
          <button
            type="button"
            onClick={() => {
              if (session.status === 'running') {
                setShowEndDialog(true);
              } else {
                onClose();
              }
            }}
            aria-label="Close focus session"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-5 flex-1 overflow-y-auto flex flex-col items-center gap-5">
          {/* Title & Presets */}
          <div className="text-center w-full">
            <h2 className="text-lg font-semibold text-[var(--text)] break-words px-4 leading-snug">
              {session.title}
            </h2>
            <div className="flex items-center justify-center gap-1.5 mt-2 flex-wrap">
              {(['pomodoro', 'deep_sprint', 'ultradian'] as FocusSessionPreset[]).map(p => {
                const cfg = FOCUS_PRESET_CONFIGS[p];
                const isSelected = session.targetMinutes === cfg.minutes;
                return (
                  <button
                    key={p}
                    type="button"
                    disabled={session.status === 'running'}
                    onClick={() => handleApplyPreset(p)}
                    className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors flex items-center gap-1.5 tabular-nums ${
                      isSelected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                    } ${session.status === 'running' ? 'opacity-50 cursor-not-allowed' : ''}`}
                  >
                    {renderPresetIcon(p)}
                    <span>{cfg.label} ({cfg.minutes}m)</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Circular Countdown Ring */}
          <div className="relative w-52 h-52 flex items-center justify-center my-2">
            <svg className="w-full h-full -rotate-90" viewBox="0 0 100 100">
              {/* Background Track */}
              <circle
                cx="50"
                cy="50"
                r="45"
                fill="transparent"
                stroke="var(--surface-sunken)"
                strokeWidth="5"
              />
              {/* Progress Ring */}
              <circle
                cx="50"
                cy="50"
                r="45"
                fill="transparent"
                stroke="var(--ember)"
                strokeWidth="5"
                strokeDasharray="283"
                strokeDashoffset={strokeDashoffset}
                strokeLinecap="round"
                className="transition-all duration-500"
              />
            </svg>

            {/* Inner Timer Text */}
            <div className="absolute flex flex-col items-center justify-center">
              <span className="text-4xl font-bold font-mono tabular-nums tracking-tight text-[var(--text)]">
                {formatTimeRemaining(session.remainingSeconds)}
              </span>
              <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)] mt-1">
                {session.status === 'running' ? 'Focus Mode' : session.status === 'paused' ? 'Paused' : 'Ready'}
              </span>
            </div>
          </div>

          {/* Action Control Buttons */}
          <div className="flex items-center gap-3 flex-wrap justify-center">
            {session.status !== 'running' ? (
              <button
                type="button"
                onClick={handleStart}
                className="min-h-[44px] px-6 py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center gap-2 transition-opacity"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>{session.status === 'paused' ? 'Resume' : 'Start Focus'}</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={handlePause}
                className="min-h-[44px] px-6 py-2.5 rounded-lg bg-[var(--ember)] text-white hover:opacity-90 font-semibold text-sm flex items-center gap-2 transition-opacity"
              >
                <Pause className="w-4 h-4 fill-current" />
                <span>Pause</span>
              </button>
            )}

            <button
              type="button"
              onClick={handleReset}
              aria-label="Reset Timer"
              className="min-w-[44px] min-h-[44px] p-2.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
              title="Reset Timer"
            >
              <RotateCcw className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={() => {
                const elapsedMins = Math.max(1, Math.round(elapsedSeconds / 60));
                setLoggedMinutesInput(elapsedSeconds >= 60 ? elapsedMins : session.targetMinutes);
                setShowEndDialog(true);
              }}
              className="min-h-[44px] px-4 py-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-[var(--ember-text)] hover:opacity-90 text-xs font-semibold transition-opacity"
            >
              Finish Session
            </button>
          </div>

          {/* Tabs: Checklist vs Notes */}
          <div className="w-full mt-2">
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
                <span>Checklist ({session.checklist.filter(c => c.completed).length}/{session.checklist.length})</span>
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

            {/* Checklist Panel */}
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

                <div className="flex flex-col gap-1.5 max-h-44 overflow-y-auto pr-1">
                  {session.checklist.map(item => (
                    <div
                      key={item.id}
                      className="flex items-center justify-between px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                    >
                      <button
                        type="button"
                        onClick={() => handleToggleChecklist(item.id)}
                        className="min-h-[44px] flex items-center gap-2.5 text-xs text-left min-w-0 flex-1"
                      >
                        <div
                          className={`w-5 h-5 rounded border flex items-center justify-center shrink-0 ${
                            item.completed
                              ? 'bg-[var(--ok)] border-[var(--ok)] text-white'
                              : 'border-[var(--line-strong)] bg-[var(--surface)]'
                          }`}
                        >
                          {item.completed && <CheckCircle2 className="w-3.5 h-3.5" />}
                        </div>
                        <span className={`break-words leading-tight flex-1 ${item.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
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

            {/* Notes Scratchpad */}
            {activeTab === 'notes' && (
              <textarea
                value={session.notes}
                onChange={e => setSession(prev => ({ ...prev, notes: e.target.value }))}
                placeholder="Capture realizations, distractions to review later, or notes..."
                rows={4}
                className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] focus:border-[var(--ember)] outline-none resize-none"
              />
            )}
          </div>
        </div>

        {/* End Session Outcome Dialog Modal */}
        {showEndDialog && (
          <div className="absolute inset-0 z-20 bg-black/60 flex items-center justify-center p-4">
            <div className="w-full max-w-sm rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-5 text-center flex flex-col gap-3.5">
              <div className="w-12 h-12 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] mx-auto flex items-center justify-center">
                <Award className="w-6 h-6" />
              </div>
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Record Focus Session Outcome
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                {elapsedSeconds >= totalSeconds * 0.9
                  ? 'You completed your full planned focus window.'
                  : 'How did this focus session go?'}
              </p>

              <div className="flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-left">
                <label htmlFor="focus-logged-minutes" className="text-xs font-medium text-[var(--text-2)]">
                  Actual minutes spent
                </label>
                <input
                  id="focus-logged-minutes"
                  type="number"
                  min={1}
                  max={480}
                  value={loggedMinutesInput}
                  onChange={e => setLoggedMinutesInput(Math.max(1, parseInt(e.target.value, 10) || 1))}
                  className="w-20 min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)] text-right outline-none focus:border-[var(--ember)]"
                />
              </div>

              {(() => {
                const breakRec = getRestorativeBreakRecommendation(loggedMinutesInput);
                return (
                  <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-left flex flex-col gap-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                        {breakRec.title}
                      </span>
                      <span className="text-[10px] font-mono tabular-nums text-[var(--text-2)]">
                        {breakRec.breakMinutes}m rest
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
                      {breakRec.guidance}
                    </p>
                    <span className="text-[10px] text-[var(--text-2)]">
                      Basis: {breakRec.citation}
                    </span>
                  </div>
                );
              })()}

              <div className="grid grid-cols-1 gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => handleFinishOutcome('completed')}
                  className="min-h-[44px] py-2.5 px-3.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-xs flex items-center justify-between"
                >
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4" />
                    <span>Fully Completed</span>
                  </div>
                  <span className="text-[10px] bg-white/15 px-2 py-0.5 rounded-full font-mono tabular-nums">
                    +{calculateFocusRewards(session.targetMinutes, 'completed').xp} XP
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleFinishOutcome('partly_done')}
                  className="min-h-[44px] py-2.5 px-3.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text)] font-semibold text-xs flex items-center justify-between"
                >
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-[var(--ok)]" />
                    <span>Partially Done (Solid Effort)</span>
                  </div>
                  <span className="text-[10px] bg-[var(--surface)] text-[var(--ok)] border border-[var(--ok)]/30 px-2 py-0.5 rounded-full font-mono tabular-nums">
                    +{calculateFocusRewards(session.targetMinutes, 'partly_done').xp} XP
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleFinishOutcome('interrupted')}
                  className="min-h-[44px] py-2 px-3.5 rounded-lg bg-[var(--surface)] hover:bg-[var(--surface-sunken)] text-[var(--text-2)] font-semibold text-xs flex items-center justify-between border border-[var(--line)]"
                >
                  <div className="flex items-center gap-2">
                    <AlertTriangle className="w-4 h-4 text-[var(--warn)]" />
                    <span>Interrupted / Discontinued</span>
                  </div>
                  <span className="text-[10px] text-[var(--text-2)] font-mono tabular-nums">+5 XP</span>
                </button>
              </div>

              <button
                type="button"
                onClick={() => setShowEndDialog(false)}
                className="min-h-[44px] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] pt-1"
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
