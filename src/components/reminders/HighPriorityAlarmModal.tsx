import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { AdvancedReminder, AlertLevel } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import confetti from 'canvas-confetti';
import { FrictionLogModal } from '../habits/FrictionLogModal';
import {
  Bell,
  Clock,
  CheckCircle2,
  AlertTriangle,
  RotateCcw,
  Sparkles,
  Volume2,
  Calendar,
  X
} from 'lucide-react';

interface Props {
  reminder?: AdvancedReminder | null;
  onClose?: () => void;
}

export const HighPriorityAlarmModal: React.FC<Props> = ({ reminder: propReminder, onClose }) => {
  const {
    activeAlarmReminder,
    dismissActiveAlarm,
    snoozeActiveAlarm,
    awardXp,
    awardCoins
  } = useApp();

  const reminder = propReminder || activeAlarmReminder;
  const [secondsElapsed, setSecondsElapsed] = useState<number>(0);
  const [customSnoozeMinutes, setCustomSnoozeMinutes] = useState<number>(10);
  const [showCustomSnooze, setShowCustomSnooze] = useState<boolean>(false);
  const [isMuted, setIsMuted] = useState<boolean>(false);
  const [isFrictionOpen, setIsFrictionOpen] = useState<boolean>(false);

  useEffect(() => {
    if (!reminder) return;
    // Loud continuous siren alarm sound + strong vibration
    soundManager.startContinuousAlarm();

    const interval = setInterval(() => {
      setSecondsElapsed(prev => prev + 1);
    }, 1000);

    return () => {
      clearInterval(interval);
      soundManager.stopContinuousAlarm();
    };
  }, [reminder]);

  if (!reminder) return null;

  const toggleMute = () => {
    if (isMuted) {
      soundManager.startContinuousAlarm();
      setIsMuted(false);
    } else {
      soundManager.stopContinuousAlarm();
      setIsMuted(true);
    }
  };

  const handleAcknowledge = () => {
    soundManager.stopContinuousAlarm();
    soundManager.playChime('success');
    confetti({ particleCount: 40, spread: 60, origin: { y: 0.6 } });
    awardXp(20, `Acknowledged alarm: ${reminder.title}`);
    awardCoins(2);
    if (onClose) onClose();
    else dismissActiveAlarm();
  };

  const handleSnooze = (minutes: number) => {
    soundManager.stopContinuousAlarm();
    soundManager.playChime('click');
    if (onClose) onClose();
    else snoozeActiveAlarm(minutes);
  };

  const alertLevelColors: Record<AlertLevel, { bg: string; text: string; border: string }> = {
    quiet: { bg: 'bg-slate-800/80', text: 'text-slate-300', border: 'border-slate-700' },
    normal: { bg: 'bg-[#252D22]', text: 'text-[#87A96B]', border: 'border-[#33402E]' },
    noticeable: { bg: 'bg-emerald-950/80', text: 'text-emerald-400', border: 'border-emerald-700/60' },
    strong: { bg: 'bg-amber-950/80', text: 'text-amber-400', border: 'border-amber-700/60' },
    persistent: { bg: 'bg-orange-950/90', text: 'text-orange-400', border: 'border-orange-600' },
    high_priority: { bg: 'bg-rose-950/95', text: 'text-rose-400', border: 'border-rose-600' }
  };

  const levelColor = alertLevelColors[reminder.alertLevel] || alertLevelColors.high_priority;

  return (
    <div className="fixed inset-0 z-[9999] flex items-center justify-center p-4 bg-black/90 backdrop-blur-md animate-fade-in">
      <div className="relative w-full max-w-lg rounded-3xl bg-[#141A13] border-4 border-rose-500 shadow-2xl overflow-hidden flex flex-col text-white animate-scale-up">
        {/* Pulsing Alarm Glow Banner */}
        <div className="h-3 w-full bg-linear-to-r from-rose-500 via-amber-400 to-rose-600 animate-pulse" />

        <div className="p-6 flex flex-col gap-6">
          {/* Header & Alert Level Badge & Mute Toggle */}
          <div className="flex items-center justify-between">
            <span className="px-3 py-1 rounded-full text-xs font-black uppercase tracking-wider bg-rose-950 text-rose-300 border border-rose-600 flex items-center gap-1.5 animate-pulse">
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>🚨 HIGH-PRIORITY HARD ALARM</span>
            </span>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={toggleMute}
                className={`px-2.5 py-1 rounded-xl text-xs font-bold flex items-center gap-1 border transition-all ${
                  isMuted
                    ? 'bg-amber-500/20 text-amber-300 border-amber-500/40'
                    : 'bg-rose-500/20 text-rose-300 border-rose-500/40'
                }`}
              >
                <Volume2 className="w-3.5 h-3.5" />
                <span>{isMuted ? 'Unmute' : 'Mute Sound'}</span>
              </button>

              <div className="flex items-center gap-1 text-xs font-mono text-zinc-400">
                <Clock className="w-3.5 h-3.5" />
                <span>Active {secondsElapsed}s</span>
              </div>
            </div>
          </div>

          {/* Main Title & Context */}
          <div className="text-center flex flex-col items-center gap-3">
            <div className="w-16 h-16 rounded-3xl bg-[#252D22] border-2 border-[#87A96B] flex items-center justify-center text-[#87A96B] shadow-xl animate-bounce">
              <Bell className="w-8 h-8" />
            </div>

            <div>
              <h2 className="text-2xl font-black text-[#F4F7F2] tracking-tight">
                {reminder.title}
              </h2>
              {reminder.snoozeCount > 0 && (
                <p className="text-xs text-[#E5A93C] font-semibold mt-1">
                  Snoozed {reminder.snoozeCount} {reminder.snoozeCount === 1 ? 'time' : 'times'} previously
                </p>
              )}
            </div>
          </div>

          {/* Tabular Numerals Time Display */}
          <div className="p-4 rounded-2xl bg-[#1C2419] border border-[#2B3827] flex items-center justify-around text-center">
            <div>
              <div className="text-[11px] font-semibold uppercase text-[#859A90] tracking-wider">Scheduled Time</div>
              <div className="text-xl font-mono font-black text-[#87A96B]">
                {new Date(reminder.scheduledTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              </div>
            </div>
            <div className="w-px h-8 bg-[#2B3827]" />
            <div>
              <div className="text-[11px] font-semibold uppercase text-[#859A90] tracking-wider">Sound Tune</div>
              <div className="text-xs font-bold text-[#F4F7F2] capitalize flex items-center justify-center gap-1 mt-1">
                <Volume2 className="w-3.5 h-3.5 text-[#E5A93C]" />
                <span>{reminder.soundPreset.replace('_', ' ')}</span>
              </div>
            </div>
            <div className="w-px h-8 bg-[#2B3827]" />
            <div>
              <div className="text-[11px] font-semibold uppercase text-[#859A90] tracking-wider">Vibration</div>
              <div className="text-xs font-bold text-[#F4F7F2] capitalize mt-1">
                {reminder.vibrationPattern}
              </div>
            </div>
          </div>

          {/* Action Buttons */}
          <div className="flex flex-col gap-3">
            <button
              onClick={handleAcknowledge}
              className="w-full py-4 rounded-2xl bg-[#87A96B] text-[#141A13] hover:bg-[#97B97B] font-black text-sm uppercase tracking-wider shadow-lg flex items-center justify-center gap-2 active:scale-98 transition-all"
            >
              <CheckCircle2 className="w-5 h-5 stroke-[2.5]" />
              <span>Acknowledge & Complete (+20 XP)</span>
            </button>

            {/* Snooze Presets Bar */}
            <div className="flex items-center gap-2">
              <button
                onClick={() => handleSnooze(5)}
                className="flex-1 py-2.5 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] active:scale-95 transition-all"
              >
                Snooze 5m
              </button>
              <button
                onClick={() => handleSnooze(15)}
                className="flex-1 py-2.5 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] active:scale-95 transition-all"
              >
                Snooze 15m
              </button>
              <button
                onClick={() => handleSnooze(30)}
                className="flex-1 py-2.5 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] active:scale-95 transition-all"
              >
                Snooze 30m
              </button>
              <button
                onClick={() => setShowCustomSnooze(!showCustomSnooze)}
                className="px-3 py-2.5 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#859A90] hover:text-[#F4F7F2] active:scale-95 transition-all"
                title="Custom Snooze"
              >
                <RotateCcw className="w-4 h-4" />
              </button>
            </div>

            {/* Secondary Actions: Log Friction / Skip & Mindful Dismiss */}
            <div className="flex items-center gap-2 pt-1 border-t border-[#2B3827]">
              <button
                type="button"
                onClick={() => {
                  soundManager.stopContinuousAlarm();
                  setIsFrictionOpen(true);
                }}
                className="flex-1 py-2 rounded-xl bg-amber-500/15 border border-amber-500/30 text-xs font-bold text-amber-400 hover:bg-amber-500/25 active:scale-95 transition-all flex items-center justify-center gap-1.5"
              >
                <AlertTriangle className="w-3.5 h-3.5" />
                <span>Log Friction / Skip</span>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.stopContinuousAlarm();
                  if (onClose) onClose();
                  else dismissActiveAlarm();
                }}
                className="py-2 px-3 rounded-xl border border-zinc-700 text-xs font-bold text-zinc-400 hover:text-white active:scale-95 transition-all"
              >
                Dismiss
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Friction Modal mounted if user chooses to log friction */}
      <FrictionLogModal
        isOpen={isFrictionOpen}
        onClose={() => {
          setIsFrictionOpen(false);
          if (onClose) onClose();
          else dismissActiveAlarm();
        }}
        taskId={reminder.id}
        taskTitle={reminder.title}
      />
    </div>
  );
};
