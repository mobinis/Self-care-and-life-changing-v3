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
  Sparkles,
  AlertCircle,
  Plus,
  Trash2,
  Clock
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
  createInitialFocusSession
} from '../../utils/focusSessionEngine';
import { TimeBlockTask } from '../../types';

interface FocusSessionModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialTask?: TimeBlockTask | null;
  onSessionComplete?: (taskId: string, outcome: FocusSessionOutcome, notes: string) => void;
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
    const rewards = calculateFocusRewards(session.targetMinutes, outcome);
    awardXp(rewards.xp, `Focus Session: ${session.title} (${outcome})`);
    if (rewards.coins > 0) awardCoins(rewards.coins);

    if (outcome === 'completed') {
      soundManager.playChime('levelUp');
      showToast(`🎯 Focus Sprint Complete! (+${rewards.xp} XP, +${rewards.coins} 🪙)`);
    } else if (outcome === 'partly_done') {
      soundManager.playChime('success');
      showToast(`⏱️ Focus session logged (+${rewards.xp} XP)!`);
    } else {
      soundManager.playChime('click');
      showToast('Focus session stopped.');
    }

    if (session.linkedBlockId && onSessionComplete) {
      onSessionComplete(session.linkedBlockId, outcome, session.notes);
    }

    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-md animate-fade-in">
      <div className="relative w-full max-w-lg rounded-3xl bg-[#1B211E] border border-[#384A41] text-[#F4F7F4] shadow-2xl overflow-hidden flex flex-col max-h-[90vh] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
        {/* Header */}
        <div className="flex items-center justify-between p-4 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-[#E5A93C] animate-pulse" />
            <h3 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E]">
              Active Focus Sprint
            </h3>
          </div>
          <button
            onClick={() => {
              if (session.status === 'running') {
                setShowEndDialog(true);
              } else {
                onClose();
              }
            }}
            className="w-8 h-8 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center light:bg-[#F7F6F2]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-5 flex-1 overflow-y-auto flex flex-col items-center gap-5">
          {/* Title & Presets */}
          <div className="text-center w-full">
            <h2 className="text-lg font-black text-[#F4F7F4] light:text-[#1C221E] break-words px-4 leading-snug">
              {session.title}
            </h2>
            <div className="flex items-center justify-center gap-1.5 mt-2 flex-wrap">
              {(['pomodoro', 'deep_sprint', 'ultradian'] as FocusSessionPreset[]).map(p => {
                const cfg = FOCUS_PRESET_CONFIGS[p];
                const isSelected = session.targetMinutes === cfg.minutes;
                return (
                  <button
                    key={p}
                    disabled={session.status === 'running'}
                    onClick={() => handleApplyPreset(p)}
                    className={`px-3 py-1 rounded-xl text-xs font-bold transition-all flex items-center gap-1 ${
                      isSelected
                        ? 'bg-[#3D7D62] text-white shadow-xs'
                        : 'bg-[#242D29] text-[#859A90] hover:text-white border border-[#384A41] light:bg-[#F7F6F2]'
                    } ${session.status === 'running' ? 'opacity-50 cursor-not-allowed' : ''}`}
                  >
                    <span>{cfg.icon}</span>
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
                stroke="currentColor"
                strokeWidth="5"
                className="text-[#242D29] light:text-[#E5E3DA]"
              />
              {/* Progress Ring */}
              <circle
                cx="50"
                cy="50"
                r="45"
                fill="transparent"
                stroke="currentColor"
                strokeWidth="5"
                strokeDasharray="283"
                strokeDashoffset={strokeDashoffset}
                strokeLinecap="round"
                className="text-[#3D7D62] transition-all duration-500"
              />
            </svg>

            {/* Inner Timer Text */}
            <div className="absolute flex flex-col items-center justify-center">
              <span className="text-4xl font-black font-mono tracking-tight text-[#F4F7F4] light:text-[#1C221E]">
                {formatTimeRemaining(session.remainingSeconds)}
              </span>
              <span className="text-[11px] font-bold uppercase tracking-wider text-[#859A90] mt-1">
                {session.status === 'running' ? 'Focus Mode' : session.status === 'paused' ? 'Paused' : 'Ready'}
              </span>
            </div>
          </div>

          {/* Action Control Buttons */}
          <div className="flex items-center gap-3">
            {session.status !== 'running' ? (
              <button
                onClick={handleStart}
                className="px-6 py-2.5 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center gap-2 shadow-lg active:scale-95 transition-all"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>{session.status === 'paused' ? 'Resume' : 'Start Focus'}</span>
              </button>
            ) : (
              <button
                onClick={handlePause}
                className="px-6 py-2.5 rounded-2xl bg-amber-600 hover:bg-amber-700 text-white font-black text-sm flex items-center gap-2 shadow-lg active:scale-95 transition-all"
              >
                <Pause className="w-4 h-4 fill-current" />
                <span>Pause</span>
              </button>
            )}

            <button
              onClick={handleReset}
              className="p-2.5 rounded-2xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#859A90] hover:text-white transition-all light:bg-[#F7F6F2]"
              title="Reset Timer"
            >
              <RotateCcw className="w-4 h-4" />
            </button>

            <button
              onClick={() => setShowEndDialog(true)}
              className="px-4 py-2.5 rounded-2xl bg-[#2E2308] border border-[#E5A93C] text-[#E5A93C] hover:bg-[#E5A93C] hover:text-[#121413] text-xs font-bold transition-all"
            >
              Finish Session
            </button>
          </div>

          {/* Tabs: Checklist vs Notes */}
          <div className="w-full mt-2">
            <div className="flex items-center gap-2 border-b border-[#384A41]/60 pb-2 mb-3 light:border-[#E5E3DA]">
              <button
                onClick={() => setActiveTab('checklist')}
                className={`text-xs font-bold flex items-center gap-1.5 pb-1 transition-all ${
                  activeTab === 'checklist'
                    ? 'text-[#3D7D62] border-b-2 border-[#3D7D62]'
                    : 'text-[#859A90] hover:text-white'
                }`}
              >
                <ListTodo className="w-3.5 h-3.5" />
                <span>Checklist ({session.checklist.filter(c => c.completed).length}/{session.checklist.length})</span>
              </button>

              <button
                onClick={() => setActiveTab('notes')}
                className={`text-xs font-bold flex items-center gap-1.5 pb-1 transition-all ${
                  activeTab === 'notes'
                    ? 'text-[#3D7D62] border-b-2 border-[#3D7D62]'
                    : 'text-[#859A90] hover:text-white'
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
                    className="flex-1 py-1.5 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90] focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                  />
                  <button
                    type="submit"
                    className="px-3 py-1.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all"
                  >
                    Add
                  </button>
                </form>

                <div className="flex flex-col gap-1.5 max-h-40 overflow-y-auto pr-1">
                  {session.checklist.map(item => (
                    <div
                      key={item.id}
                      className="flex items-center justify-between p-2 rounded-xl bg-[#242D29]/60 border border-[#384A41]/60 light:bg-[#F7F6F2]"
                    >
                      <button
                        onClick={() => handleToggleChecklist(item.id)}
                        className="flex items-center gap-2 text-xs text-left min-w-0 flex-1"
                      >
                        <div
                          className={`w-4 h-4 rounded-md border flex items-center justify-center shrink-0 ${
                            item.completed
                              ? 'bg-[#3D7D62] border-[#3D7D62] text-white'
                              : 'border-[#384A41] bg-[#1B211E]'
                          }`}
                        >
                          {item.completed && <CheckCircle2 className="w-3 h-3" />}
                        </div>
                        <span className={`break-words leading-tight flex-1 ${item.completed ? 'line-through text-[#859A90]' : 'text-[#F4F7F4] light:text-[#1C221E]'}`}>
                          {item.text}
                        </span>
                      </button>

                      <button
                        onClick={() => handleDeleteChecklistItem(item.id)}
                        className="text-[#859A90] hover:text-red-400 p-1"
                      >
                        <Trash2 className="w-3 h-3" />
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
                placeholder="Capture quick realizations, distractions to review later, or flow insights..."
                rows={4}
                className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90] focus:border-[#3D7D62] outline-none resize-none light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            )}
          </div>
        </div>

        {/* End Session Outcome Dialog Modal */}
        {showEndDialog && (
          <div className="absolute inset-0 z-20 bg-black/85 backdrop-blur-sm flex items-center justify-center p-4 animate-scale-up">
            <div className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-center flex flex-col gap-3.5 shadow-2xl light:bg-white light:border-[#E5E3DA]">
              <div className="w-12 h-12 rounded-2xl bg-[#3D7D62]/20 text-[#3D7D62] mx-auto flex items-center justify-center text-2xl">
                🏆
              </div>
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                Record Focus Session Outcome
              </h3>
              <p className="text-xs text-[#859A90]">
                {elapsedSeconds >= totalSeconds * 0.9
                  ? 'Fantastic work! You completed your full planned focus window.'
                  : 'How did this focus session go?'}
              </p>

              <div className="grid grid-cols-1 gap-2 pt-1">
                <button
                  onClick={() => handleFinishOutcome('completed')}
                  className="py-2.5 px-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-bold text-xs flex items-center justify-between shadow-md"
                >
                  <div className="flex items-center gap-2">
                    <span>✨</span>
                    <span>Fully Completed</span>
                  </div>
                  <span className="text-[10px] bg-white/20 px-2 py-0.5 rounded-full font-mono">
                    +{calculateFocusRewards(session.targetMinutes, 'completed').xp} XP
                  </span>
                </button>

                <button
                  onClick={() => handleFinishOutcome('partly_done')}
                  className="py-2.5 px-3 rounded-2xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#F4F7F4] font-bold text-xs flex items-center justify-between light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <div className="flex items-center gap-2">
                    <span>⏱️</span>
                    <span>Partially Done (Solid Effort)</span>
                  </div>
                  <span className="text-[10px] bg-emerald-500/20 text-emerald-400 px-2 py-0.5 rounded-full font-mono">
                    +{calculateFocusRewards(session.targetMinutes, 'partly_done').xp} XP
                  </span>
                </button>

                <button
                  onClick={() => handleFinishOutcome('interrupted')}
                  className="py-2 px-3 rounded-2xl bg-[#1B211E] hover:bg-[#242D29] text-[#859A90] font-bold text-xs flex items-center justify-between border border-[#384A41]/60"
                >
                  <span>⚠️ Interrupted / Discontinued</span>
                  <span className="text-[10px] text-[#859A90] font-mono">+5 XP</span>
                </button>
              </div>

              <button
                onClick={() => setShowEndDialog(false)}
                className="text-xs text-[#859A90] hover:text-white pt-1"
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
