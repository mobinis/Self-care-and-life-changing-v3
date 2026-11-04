import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { AdvancedReminder, AlertLevel } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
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

  useEffect(() => {
    if (!reminder) return;
    const interval = setInterval(() => {
      setSecondsElapsed(prev => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, [reminder]);

  if (!reminder) return null;

  const handleAcknowledge = () => {
    soundManager.playChime('success');
    awardXp(20, `Acknowledged alarm: ${reminder.title}`);
    awardCoins(2);
    if (onClose) onClose();
    else dismissActiveAlarm();
  };

  const handleSnooze = (minutes: number) => {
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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/85 backdrop-blur-md animate-fade-in">
      <div className="relative w-full max-w-lg rounded-3xl bg-[#141A13] border-2 border-[#87A96B] shadow-2xl overflow-hidden flex flex-col text-white">
        {/* Glow Accent Bar */}
        <div className="h-2 w-full bg-linear-to-r from-[#87A96B] via-[#E5A93C] to-[#87A96B] animate-pulse" />

        <div className="p-6 flex flex-col gap-6">
          {/* Header & Alert Level Badge */}
          <div className="flex items-center justify-between">
            <span className={`px-3 py-1 rounded-full text-xs font-black uppercase tracking-wider border ${levelColor.bg} ${levelColor.text} ${levelColor.border} flex items-center gap-1.5`}>
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>{reminder.alertLevel.replace('_', ' ')} Alarm</span>
            </span>

            <div className="flex items-center gap-2 text-xs font-mono text-[#859A90]">
              <Clock className="w-3.5 h-3.5" />
              <span>Active {secondsElapsed}s</span>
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

            {/* Custom Snooze Row */}
            {showCustomSnooze && (
              <div className="flex items-center gap-2 p-3 rounded-xl bg-[#1C2419] border border-[#2B3827] animate-fade-in">
                <span className="text-xs text-[#859A90]">Snooze:</span>
                <input
                  type="number"
                  min="1"
                  max="180"
                  value={customSnoozeMinutes}
                  onChange={e => setCustomSnoozeMinutes(Math.max(1, parseInt(e.target.value) || 1))}
                  className="w-16 px-2 py-1 rounded-lg bg-[#252D22] border border-[#33402E] text-center text-xs font-bold text-white focus:outline-none focus:border-[#87A96B]"
                />
                <span className="text-xs text-[#859A90]">minutes</span>
                <button
                  onClick={() => handleSnooze(customSnoozeMinutes)}
                  className="ml-auto px-3 py-1 rounded-lg bg-[#87A96B] text-[#141A13] text-xs font-bold hover:bg-[#97B97B]"
                >
                  Apply
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
