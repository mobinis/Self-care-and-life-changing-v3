import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { AdvancedReminder, FrictionReason } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import confetti from 'canvas-confetti';
import {
  Bell,
  Clock,
  CheckCircle2,
  AlertTriangle,
  Volume2
} from 'lucide-react';
import { EntityIcon } from '../common/EntityIcon';
import {
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  StoredMediaAsset
} from '../../services/mediaStore';
import { resolveSoundSelection } from '../../utils/mediaValidation';

interface Props {
  reminder?: AdvancedReminder | null;
  onClose?: () => void;
}

const FRICTION_REASON_OPTIONS: { id: FrictionReason; label: string }[] = [
  { id: 'low_energy', label: '⚡ Not enough energy' },
  { id: 'lack_of_focus', label: '🎯 Lack of focus' },
  { id: 'unclear_steps', label: '❓ Unclear instructions' },
  { id: 'environment_distraction', label: '📱 Distraction / Interruption' },
  { id: 'need_more_time', label: '⏳ Need more time' },
  { id: 'overwhelmed', label: '🌊 Feeling overwhelmed' }
];

export const HighPriorityAlarmModal: React.FC<Props> = ({ reminder: propReminder, onClose }) => {
  const {
    activeAlarmReminder,
    dismissActiveAlarm,
    snoozeActiveAlarm,
    awardXp,
    awardCoins,
    logFriction,
    showToast
  } = useApp();

  const reminder = propReminder || activeAlarmReminder;
  const [secondsElapsed, setSecondsElapsed] = useState<number>(0);
  const [isMuted, setIsMuted] = useState<boolean>(false);
  const [selectedFrictionReason, setSelectedFrictionReason] = useState<FrictionReason | null>(null);
  const [frictionNote, setFrictionNote] = useState<string>('');
  const [frictionWarning, setFrictionWarning] = useState<boolean>(false);
  const [resolvedAudioAsset, setResolvedAudioAsset] = useState<StoredMediaAsset | null | undefined>(undefined);
  const [audioAssetChecked, setAudioAssetChecked] = useState<boolean>(true);

  const customAudio = reminder?.customAudioUrl || reminder?.customAudioKey;

  useEffect(() => {
    let active = true;
    if (!customAudio || !isMediaRef(customAudio)) {
      setResolvedAudioAsset(undefined);
      setAudioAssetChecked(true);
      return;
    }
    const cached = getCachedMediaAssetSync(customAudio);
    if (cached) {
      setResolvedAudioAsset(cached);
      setAudioAssetChecked(true);
      return;
    }
    setAudioAssetChecked(false);
    getMediaAsset(customAudio)
      .then((asset) => {
        if (!active) return;
        setResolvedAudioAsset(asset);
        setAudioAssetChecked(true);
      })
      .catch(() => {
        if (!active) return;
        setResolvedAudioAsset(null);
        setAudioAssetChecked(true);
      });
    return () => {
      active = false;
    };
  }, [customAudio]);

  useEffect(() => {
    if (!reminder) return;
    setSecondsElapsed(0);
    setIsMuted(false);
    setSelectedFrictionReason(null);
    setFrictionNote('');
    setFrictionWarning(false);

    soundManager.startContinuousAlarm(reminder.soundPreset, customAudio);

    const interval = setInterval(() => {
      setSecondsElapsed((prev) => prev + 1);
    }, 1000);

    return () => {
      clearInterval(interval);
      soundManager.stopContinuousAlarm();
    };
  }, [reminder, customAudio]);

  if (!reminder) return null;

  const soundState = resolveSoundSelection({
    soundPreset: reminder.soundPreset,
    customAudioUrl: reminder.customAudioUrl,
    customAudioKey: reminder.customAudioKey,
    defaultPreset: 'urgent_beacon',
    asset: resolvedAudioAsset,
    assetChecked: audioAssetChecked
  });

  const toggleMute = () => {
    if (isMuted) {
      soundManager.startContinuousAlarm(reminder.soundPreset, customAudio);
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
    if (onClose) {
      awardXp(20, `Acknowledged alarm: ${reminder.title}`);
      awardCoins(2);
      onClose();
    } else {
      dismissActiveAlarm(true);
    }
  };

  const confirmSnoozeWithFriction = (minutes: number) => {
    if (!selectedFrictionReason) {
      setFrictionWarning(true);
      soundManager.playChime('click');
      showToast('⚠️ Select why you need to snooze first.');
      return;
    }

    logFriction({
      id: `fric_${Date.now()}`,
      taskId: reminder.id,
      taskTitle: reminder.title,
      reason: selectedFrictionReason,
      customNote: frictionNote.trim() || undefined,
      actionTaken: 'snooze',
      snoozeDurationMinutes: minutes,
      timestamp: Date.now()
    });

    soundManager.stopContinuousAlarm();
    soundManager.playChime('click');
    if (onClose) onClose();
    else snoozeActiveAlarm(minutes);
  };

  const confirmDismissWithFriction = () => {
    if (!selectedFrictionReason) {
      setFrictionWarning(true);
      soundManager.playChime('click');
      showToast('⚠️ Log why this alarm was missed before dismissing.');
      return;
    }

    logFriction({
      id: `fric_${Date.now()}`,
      taskId: reminder.id,
      taskTitle: reminder.title,
      reason: selectedFrictionReason,
      customNote: frictionNote.trim() || undefined,
      actionTaken: 'miss',
      timestamp: Date.now()
    });

    soundManager.stopContinuousAlarm();
    soundManager.playChime('click');
    if (onClose) onClose();
    else dismissActiveAlarm();
  };

  return (
    <div className="fixed inset-0 z-[9999] flex items-center justify-center p-4 bg-black/90 backdrop-blur-md animate-fade-in overflow-y-auto">
      <div className="relative w-full max-w-lg my-auto rounded-3xl bg-[#141A13] border-4 border-rose-500 shadow-2xl overflow-hidden flex flex-col text-white animate-scale-up">
        {/* Pulsing Alarm Glow Banner */}
        <div className="h-3 w-full bg-linear-to-r from-rose-500 via-amber-400 to-rose-600 animate-pulse" />

        <div className="p-5 sm:p-6 flex flex-col gap-5">
          {/* Header & Alert Level Badge & Mute Toggle */}
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="px-3 py-1 rounded-full text-xs font-black uppercase tracking-wider bg-rose-950 text-rose-300 border border-rose-600 flex items-center gap-1.5 animate-pulse">
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>🚨 HIGH-PRIORITY HARD ALARM</span>
            </span>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={toggleMute}
                className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1 border transition-all ${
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
            <div className="w-16 h-16 rounded-3xl bg-[#252D22] border-2 border-[#87A96B] flex items-center justify-center text-[#87A96B] shadow-xl overflow-hidden animate-bounce">
              {reminder.customIcon ? (
                <EntityIcon
                  icon={reminder.customIcon}
                  fallback="🔔"
                  alt={reminder.title}
                  sizeClass="w-16 h-16 rounded-3xl object-cover"
                  textClass="text-4xl"
                />
              ) : (
                <Bell className="w-8 h-8" />
              )}
            </div>

            <div>
              <h2 className="text-2xl font-black text-[#F4F7F2] tracking-tight">
                {reminder.title}
              </h2>
              {reminder.reason && (
                <p className="text-xs text-zinc-300 mt-1">{reminder.reason}</p>
              )}
              {reminder.snoozeCount > 0 && (
                <p className="text-xs text-[#E5A93C] font-semibold mt-1">
                  Snoozed {reminder.snoozeCount} {reminder.snoozeCount === 1 ? 'time' : 'times'} previously
                </p>
              )}
            </div>
          </div>

          {/* Tabular Numerals Time Display */}
          <div className="p-4 rounded-2xl bg-[#1C2419] border border-[#2B3827] flex items-center justify-around text-center gap-2">
            <div>
              <div className="text-[11px] font-semibold uppercase text-[#859A90] tracking-wider">Scheduled Time</div>
              <div className="text-xl font-mono font-black text-[#87A96B]">
                {new Date(reminder.scheduledTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              </div>
            </div>
            <div className="w-px h-8 bg-[#2B3827]" />
            <div className="min-w-0 max-w-[160px]">
              <div className="text-[11px] font-semibold uppercase text-[#859A90] tracking-wider">Sound Tune</div>
              <div className="text-xs font-bold text-[#F4F7F2] flex items-center justify-center gap-1 mt-1 truncate">
                <Volume2 className="w-3.5 h-3.5 text-[#E5A93C] shrink-0" />
                <span className="truncate">{soundState.label}</span>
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

          {soundState.fallbackWarning && (
            <div className="px-3 py-2 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-300 text-xs text-center">
              {soundState.fallbackWarning}
            </div>
          )}

          {/* Complete Action */}
          <button
            type="button"
            onClick={handleAcknowledge}
            className="w-full py-4 rounded-2xl bg-[#87A96B] text-[#141A13] hover:bg-[#97B97B] font-black text-sm uppercase tracking-wider shadow-lg flex items-center justify-center gap-2 active:scale-98 transition-all"
          >
            <CheckCircle2 className="w-5 h-5 stroke-[2.5]" />
            <span>Acknowledge & Complete (+20 XP)</span>
          </button>

          {/* Inline Friction-Logging Selector Required Before Snooze or Miss */}
          <div
            className={`p-3.5 rounded-2xl bg-[#1C2419] border flex flex-col gap-2.5 transition-all ${
              frictionWarning && !selectedFrictionReason ? 'border-amber-400 ring-2 ring-amber-400/30' : 'border-[#2B3827]'
            }`}
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-bold text-[#F4F7F2] uppercase tracking-wider flex items-center gap-1.5">
                <AlertTriangle className="w-3.5 h-3.5 text-amber-400" />
                <span>Log Friction Before Snooze or Miss</span>
              </span>
              <span className={`text-[10px] font-mono ${selectedFrictionReason ? 'text-emerald-400' : 'text-amber-300'}`}>
                {selectedFrictionReason ? '✓ Reason selected' : 'Required to snooze/miss'}
              </span>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-3 gap-1.5">
              {FRICTION_REASON_OPTIONS.map((reasonItem) => {
                const isSelected = selectedFrictionReason === reasonItem.id;
                return (
                  <button
                    key={reasonItem.id}
                    type="button"
                    onClick={() => {
                      setSelectedFrictionReason(reasonItem.id);
                      setFrictionWarning(false);
                      soundManager.playChime('click');
                    }}
                    className={`min-h-[44px] px-2.5 py-2 rounded-xl border text-[11px] font-bold transition-all text-left truncate ${
                      isSelected
                        ? 'bg-amber-500/25 border-amber-400 text-amber-200 ring-1 ring-amber-400/60'
                        : 'bg-[#252D22] border-[#33402E] text-zinc-300 hover:text-white hover:border-amber-400/60'
                    }`}
                  >
                    {reasonItem.label}
                  </button>
                );
              })}
            </div>

            <input
              type="text"
              value={frictionNote}
              onChange={(e) => setFrictionNote(e.target.value)}
              placeholder="Optional note (what blocked you right now?)"
              className="w-full px-3 py-2 rounded-xl bg-[#252D22] border border-[#33402E] text-xs text-white placeholder:text-zinc-500 focus:border-amber-400 focus:outline-hidden"
            />

            {/* Snooze Presets + Miss Dismiss Bar */}
            <div className="flex items-center gap-2 pt-2 border-t border-[#2B3827]">
              <button
                type="button"
                onClick={() => confirmSnoozeWithFriction(5)}
                disabled={!selectedFrictionReason}
                className="flex-1 min-h-[44px] py-2 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] disabled:opacity-45 disabled:cursor-not-allowed active:scale-95 transition-all"
              >
                Snooze 5m
              </button>
              <button
                type="button"
                onClick={() => confirmSnoozeWithFriction(15)}
                disabled={!selectedFrictionReason}
                className="flex-1 min-h-[44px] py-2 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] disabled:opacity-45 disabled:cursor-not-allowed active:scale-95 transition-all"
              >
                Snooze 15m
              </button>
              <button
                type="button"
                onClick={() => confirmSnoozeWithFriction(30)}
                disabled={!selectedFrictionReason}
                className="flex-1 min-h-[44px] py-2 rounded-xl bg-[#252D22] border border-[#33402E] text-xs font-bold text-[#F4F7F2] hover:border-[#87A96B] disabled:opacity-45 disabled:cursor-not-allowed active:scale-95 transition-all"
              >
                Snooze 30m
              </button>
            </div>

            <div className="flex items-center justify-end pt-1">
              <button
                type="button"
                onClick={confirmDismissWithFriction}
                disabled={!selectedFrictionReason}
                className="min-h-[44px] py-1.5 px-4 rounded-xl border border-rose-500/40 bg-rose-500/10 text-xs font-bold text-rose-300 hover:bg-rose-500/20 disabled:opacity-45 disabled:cursor-not-allowed active:scale-95 transition-all"
              >
                Log Miss & Dismiss
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
