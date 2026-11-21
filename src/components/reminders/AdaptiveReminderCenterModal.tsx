import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  Bell,
  X,
  Clock,
  CheckCircle2,
  Volume2,
  VolumeX,
  Settings,
  ShieldAlert,
  Moon,
  Coffee,
  Heart,
  Target,
  Sparkles,
  ChevronRight,
  Flame,
  Zap,
  Smartphone,
  Plus,
  Trash2,
  Play,
  Edit3
} from 'lucide-react';
import {
  AdaptiveReminderItem,
  AdaptiveReminderCategory,
  AdaptiveUrgency,
  MultiDayAlarm
} from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  requestWebNotificationPermission,
  DEFAULT_ADAPTIVE_REMINDER_SETTINGS
} from '../../utils/adaptiveReminderEngine';
import { nativeReminderBridge } from '../../services/nativeReminderBridge';
import { parseLocalDateTime, formatLocalDateStr } from '../../utils/horizonPlanningEngine';
import { CustomSoundField } from '../common/CustomSoundField';
import { CustomIconField } from '../common/CustomIconField';
import { EntityIcon } from '../common/EntityIcon';
import {
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  StoredMediaAsset
} from '../../services/mediaStore';
import { isCustomAudioRef, resolveSoundSelection } from '../../utils/mediaValidation';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  onNavigateToTab?: (tab: 'today' | 'growth' | 'reflect' | 'insights') => void;
  onOpenRoutinePlayer?: (routineId: string) => void;
  onOpenBreathPacer?: () => void;
}

export const AdaptiveReminderCenterModal: React.FC<Props> = ({
  isOpen,
  onClose,
  onNavigateToTab,
  onOpenRoutinePlayer,
  onOpenBreathPacer
}) => {
  const {
    state,
    activeReminders,
    updateAdaptiveReminderSettings,
    snoozeReminder,
    dismissReminderForToday,
    toggleHabit,
    logRelationshipCheckIn,
    showToast,
    addMultiDayAlarm,
    updateMultiDayAlarm,
    deleteMultiDayAlarm,
    toggleMultiDayAlarm,
    triggerAlarmModal,
    addQuietHourSchedule,
    updateQuietHourSchedule,
    deleteQuietHourSchedule,
    toggleQuietHourSchedule,
    addAdvancedReminder,
    updateAdvancedReminder,
    deleteAdvancedReminder,
    nativePermissions,
    refreshNativePermissions
  } = useApp();

  const settings = state.adaptiveReminderSettings || DEFAULT_ADAPTIVE_REMINDER_SETTINGS;
  const [selectedFilter, setSelectedFilter] = useState<'all' | 'custom' | 'routines' | 'targets' | 'relationships' | 'circadian' | 'alarms' | 'quiet_hours' | 'missed' | 'settings'>('all');
  const [snoozeMenuOpenId, setSnoozeMenuOpenId] = useState<string | null>(null);

  // Custom Per-Reminder State (Normal vs Intrusive)
  const [isAddingCustomReminder, setIsAddingCustomReminder] = useState<boolean>(false);
  const [editingReminderId, setEditingReminderId] = useState<string | null>(null);
  const [customTitle, setCustomTitle] = useState<string>('');
  const [customTime, setCustomTime] = useState<string>('14:00');
  const [customDate, setCustomDate] = useState<string>(() => formatLocalDateStr(new Date()));
  const [customDeliveryMode, setCustomDeliveryMode] = useState<'normal' | 'intrusive'>('normal');
  const [customSoundPreset, setCustomSoundPreset] = useState<string>('tibetan_bell');
  const [customAudioUrl, setCustomAudioUrl] = useState<string | undefined>(undefined);
  const [customIcon, setCustomIcon] = useState<string>('🔔');
  const [customVibration, setCustomVibration] = useState<'none' | 'subtle' | 'pulse' | 'continuous'>('pulse');
  const [customSnoozeMinutes, setCustomSnoozeMinutes] = useState<number>(10);

  // Quiet Hours Form State
  const [isAddingQuietSchedule, setIsAddingQuietSchedule] = useState(false);
  const [newQuietName, setNewQuietName] = useState('Deep Focus');
  const [newQuietStart, setNewQuietStart] = useState('09:00');
  const [newQuietEnd, setNewQuietEnd] = useState('11:30');
  const [allowHighPriorityBypass, setAllowHighPriorityBypass] = useState(true);

  // New / Edit Alarm Form State
  const [editingAlarmId, setEditingAlarmId] = useState<string | null>(null);
  const [newAlarmLabel, setNewAlarmLabel] = useState<string>('');
  const [newAlarmTime, setNewAlarmTime] = useState<string>('07:30');
  const [newAlarmPreset, setNewAlarmPreset] = useState<'weekdays' | 'weekends' | 'daily' | 'custom'>('weekdays');
  const [newAlarmInterval, setNewAlarmInterval] = useState<number>(1);
  const [newAlarmSoundPreset, setNewAlarmSoundPreset] = useState<string>('zen_bell');
  const [newAlarmCustomAudioUrl, setNewAlarmCustomAudioUrl] = useState<string | undefined>(undefined);
  const [newAlarmCustomIcon, setNewAlarmCustomIcon] = useState<string>('⏰');
  const [isAddingAlarm, setIsAddingAlarm] = useState<boolean>(false);
  const [resolvedAudioAssets, setResolvedAudioAssets] = useState<Record<string, StoredMediaAsset | null>>({});

  useEffect(() => {
    if (!isOpen) return;
    let active = true;
    const refs = new Set<string>();
    for (const r of state.advancedReminders || []) {
      const candidate = r.customAudioUrl || r.customAudioKey;
      if (candidate && isMediaRef(candidate)) refs.add(candidate);
    }
    for (const a of state.multiDayAlarms || []) {
      if (a.customAudioUrl && isMediaRef(a.customAudioUrl)) refs.add(a.customAudioUrl);
    }
    if (refs.size === 0) return;

    Promise.all(
      Array.from(refs).map(async (ref) => {
        const cached = getCachedMediaAssetSync(ref);
        if (cached) return [ref, cached] as const;
        const loaded = await getMediaAsset(ref);
        return [ref, loaded] as const;
      })
    ).then((entries) => {
      if (!active) return;
      setResolvedAudioAssets((prev) => {
        const next = { ...prev };
        for (const [ref, asset] of entries) {
          next[ref] = asset;
        }
        return next;
      });
    });

    return () => {
      active = false;
    };
  }, [isOpen, state.advancedReminders, state.multiDayAlarms]);

  const previewSoundSelection = async (soundPreset?: string | null, customAudio?: string | null) => {
    soundManager.stopContinuousAlarm();
    if (customAudio && isCustomAudioRef(customAudio)) {
      const started = await soundManager.playCustomAudio(customAudio, false);
      if (started) return;
    }
    if (soundPreset && soundPreset !== 'custom') {
      soundManager.playPresetPreview(soundPreset);
      return;
    }
    soundManager.playChime('reminder');
  };

  if (!isOpen) return null;

  // Filter reminders based on tab
  const filteredReminders = activeReminders.filter(rem => {
    if (selectedFilter === 'all') return true;
    if (selectedFilter === 'routines') return rem.category === 'routine' || rem.category === 'skill_anchor';
    if (selectedFilter === 'targets') return rem.category === 'target_milestone' || rem.category === 'roadmap_step';
    if (selectedFilter === 'relationships') return rem.category === 'relationship';
    if (selectedFilter === 'circadian') return rem.category === 'screen_curfew' || rem.category === 'caffeine_cutoff' || rem.category === 'screentime_limit';
    return true;
  });

  const getUrgencyBorder = (urgency: AdaptiveUrgency) => {
    switch (urgency) {
      case 'critical':
        return 'border-red-500/70 bg-red-500/10';
      case 'urgent':
        return 'border-[#E5A93C]/70 bg-amber-500/10';
      case 'due_now':
        return 'border-[#3D7D62]/60 bg-emerald-500/10';
      case 'upcoming':
        return 'border-blue-500/50 bg-blue-500/10';
      default:
        return 'border-[var(--border-subtle)] bg-[var(--surface-card-warm)]';
    }
  };

  const getUrgencyBadge = (urgency: AdaptiveUrgency) => {
    switch (urgency) {
      case 'critical':
        return <span className="px-1.5 py-0.5 rounded text-[9px] font-extrabold uppercase bg-red-500/20 text-red-500 border border-red-500/30">Urgent</span>;
      case 'urgent':
        return <span className="px-1.5 py-0.5 rounded text-[9px] font-extrabold uppercase bg-[#E5A93C]/20 text-[#D9822B] border border-[#E5A93C]/30">High Priority</span>;
      case 'due_now':
        return <span className="px-1.5 py-0.5 rounded text-[9px] font-extrabold uppercase bg-[#3D7D62]/20 text-[#3D7D62] border border-[#3D7D62]/30">Due Now</span>;
      case 'upcoming':
        return <span className="px-1.5 py-0.5 rounded text-[9px] font-extrabold uppercase bg-blue-500/20 text-blue-500 border border-blue-500/30">Upcoming</span>;
      default:
        return <span className="px-1.5 py-0.5 rounded text-[9px] font-extrabold uppercase bg-[var(--surface-card)] text-[var(--text-muted)] border border-[var(--border-subtle)]">Gentle</span>;
    }
  };

  const handleAction = (reminder: AdaptiveReminderItem) => {
    soundManager.playChime('click');

    if (reminder.actionType === 'toggle_habit' && reminder.actionPayload) {
      toggleHabit(reminder.actionPayload);
      dismissReminderForToday(reminder.id);
      return;
    }

    if (reminder.actionType === 'open_routine' && reminder.actionPayload) {
      if (onOpenRoutinePlayer) {
        onOpenRoutinePlayer(reminder.actionPayload);
        onClose();
      } else {
        showToast('Launch routine player from Today screen');
      }
      return;
    }

    if (reminder.actionType === 'log_deed' && reminder.actionPayload) {
      logRelationshipCheckIn(reminder.actionPayload, 'Touchpoint recorded via adaptive alert');
      dismissReminderForToday(reminder.id);
      return;
    }

    if (reminder.actionType === 'wind_down') {
      soundManager.playChime('curfew');
      if (onOpenBreathPacer) {
        onOpenBreathPacer();
        onClose();
      } else {
        showToast('🌙 Wind-down activated. Dim lights and disconnect screens.');
      }
      dismissReminderForToday(reminder.id);
      return;
    }

    if (reminder.actionType === 'open_target') {
      if (onNavigateToTab) {
        onNavigateToTab('growth');
        onClose();
      }
      return;
    }

    // Default dismiss
    dismissReminderForToday(reminder.id);
  };

  const handleToggleWebNotifications = async () => {
    const granted = await requestWebNotificationPermission();
    if (granted) {
      updateAdaptiveReminderSettings({ webNotificationsEnabled: true });
      showToast('🔔 Browser notifications enabled!');
    } else {
      updateAdaptiveReminderSettings({ webNotificationsEnabled: false });
      showToast('⚠️ Notifications permission denied or unsupported');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-lg max-h-[90vh] flex flex-col rounded-3xl bg-[#121413] border border-[#384A41] shadow-2xl text-[#F4F7F4] overflow-hidden light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]">
        
        {/* Header */}
        <div className="flex items-center justify-between p-4 border-b border-[#384A41]/70 light:border-[#E5E3DA]">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62] text-[#3D7D62] flex items-center justify-center">
              <Bell className="w-5 h-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-black tracking-tight text-[#F4F7F4] light:text-[#1C221E]">
                  Adaptive Reminders
                </h2>
                {activeReminders.length > 0 && (
                  <span className="px-2 py-0.5 rounded-full text-xs font-black bg-[#E5A93C] text-[#121413]">
                    {activeReminders.length}
                  </span>
                )}
              </div>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Unified cross-domain intelligence & mindful cues
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                updateAdaptiveReminderSettings({ soundEnabled: !settings.soundEnabled });
              }}
              aria-label={settings.soundEnabled ? 'Mute sound chimes' : 'Enable sound chimes'}
              title={settings.soundEnabled ? 'Mute sound chimes' : 'Enable sound chimes'}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-white light:border-[#E5E3DA]"
            >
              {settings.soundEnabled ? <Volume2 className="w-4 h-4 text-[#3D7D62]" /> : <VolumeX className="w-4 h-4 text-[#859A90]" />}
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setSelectedFilter(selectedFilter === 'settings' ? 'all' : 'settings');
              }}
              className={`min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl border transition-all ${
                selectedFilter === 'settings'
                  ? 'bg-[#3D7D62] border-[#3D7D62] text-white'
                  : 'bg-[#1B211E] border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-white light:border-[#E5E3DA]'
              }`}
              aria-label="Reminder Settings"
              title="Reminder Settings"
            >
              <Settings className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close"
              className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-white light:border-[#E5E3DA]"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Filter Navigation Tabs (wrapped so zero tabs clip off-screen) */}
        {selectedFilter !== 'settings' && (
          <div className="flex flex-wrap items-center gap-1.5 p-2 border-b border-[var(--border-subtle)] bg-[var(--surface-card-warm)]">
            <button
              onClick={() => setSelectedFilter('all')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'all'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              All ({activeReminders.length})
            </button>
            <button
              onClick={() => setSelectedFilter('custom')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'custom'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🔔 My Reminders ({(state.advancedReminders || []).length})
            </button>
            <button
              onClick={() => setSelectedFilter('routines')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'routines'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🌅 Routines
            </button>
            <button
              onClick={() => setSelectedFilter('targets')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'targets'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🎯 Targets
            </button>
            <button
              onClick={() => setSelectedFilter('relationships')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'relationships'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🤝 People
            </button>
            <button
              onClick={() => setSelectedFilter('circadian')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'circadian'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🌙 Rest & Curfew
            </button>
            <button
              onClick={() => setSelectedFilter('alarms')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'alarms'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              ⏰ Alarms ({(state.multiDayAlarms || []).length})
            </button>
            <button
              onClick={() => setSelectedFilter('quiet_hours')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'quiet_hours'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              🤫 Quiet Windows ({(state.quietHourSchedules || []).length})
            </button>
            <button
              onClick={() => setSelectedFilter('missed')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedFilter === 'missed'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              ⚠️ Missed & Alarms
            </button>
          </div>
        )}

        {/* Content Body */}
        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {selectedFilter === 'settings' ? (
            /* Settings View */
            <div className="space-y-4">
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Master System Controls
                </h3>

                <div className="flex items-center justify-between">
                  <div>
                    <div className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">Enable Adaptive Alerts</div>
                    <div className="text-[11px] text-[#859A90]">Cross-domain intelligence and routine suggestions</div>
                  </div>
                  <input
                    type="checkbox"
                    checked={settings.enabled}
                    onChange={e => updateAdaptiveReminderSettings({ enabled: e.target.checked })}
                    className="w-5 h-5 accent-[#3D7D62] cursor-pointer"
                  />
                </div>

                <div className="flex items-center justify-between pt-2 border-t border-[#384A41]/50">
                  <div>
                    <div className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">Web Browser Notifications</div>
                    <div className="text-[11px] text-[#859A90]">Receive background notification reminders</div>
                  </div>
                  <button
                    onClick={handleToggleWebNotifications}
                    className={`px-3 py-1 rounded-xl text-xs font-bold transition-all ${
                      settings.webNotificationsEnabled
                        ? 'bg-[#3D7D62] text-white'
                        : 'bg-[#242D29] border border-[#384A41] text-[#859A90]'
                    }`}
                  >
                    {settings.webNotificationsEnabled ? 'Active' : 'Enable'}
                  </button>
                </div>

                <div className="flex items-center justify-between pt-2 border-t border-[#384A41]/50">
                  <div>
                    <div className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">Sound Chimes</div>
                    <div className="text-[11px] text-[#859A90]">Play Tibetan bowl tones on new cues</div>
                  </div>
                  <input
                    type="checkbox"
                    checked={settings.soundEnabled}
                    onChange={e => updateAdaptiveReminderSettings({ soundEnabled: e.target.checked })}
                    className="w-5 h-5 accent-[#3D7D62] cursor-pointer"
                  />
                </div>
              </div>

              {/* Quiet Hours */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Quiet Hours (Do Not Disturb)
                </h3>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="text-[11px] text-[#859A90] font-bold block mb-1">Quiet Start</label>
                    <input
                      type="time"
                      value={settings.quietHoursStart}
                      onChange={e => updateAdaptiveReminderSettings({ quietHoursStart: e.target.value })}
                      className="w-full p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>
                  <div>
                    <label className="text-[11px] text-[#859A90] font-bold block mb-1">Quiet End</label>
                    <input
                      type="time"
                      value={settings.quietHoursEnd}
                      onChange={e => updateAdaptiveReminderSettings({ quietHoursEnd: e.target.value })}
                      className="w-full p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>
                </div>
              </div>

              {/* Domain Channels */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-2.5">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Enabled Reminder Channels
                </h3>

                {[
                  { key: 'routines', label: 'Routines & Habit Anchors', icon: '🌅' },
                  { key: 'targets', label: 'Targets & Milestone Deadlines', icon: '🎯' },
                  { key: 'relationships', label: 'Relationship Circle Cadences', icon: '🤝' },
                  { key: 'screenCurfew', label: 'Digital Wind-Down Curfew', icon: '🌙' },
                  { key: 'caffeineCutoff', label: 'Caffeine Cutoff Reminder', icon: '☕' },
                  { key: 'learning', label: 'Roadmap Learning Sessions', icon: '📚' }
                ].map(item => (
                  <label key={item.key} className="flex items-center justify-between p-2 rounded-xl bg-[#242D29]/50 cursor-pointer hover:bg-[#242D29] transition-all light:bg-[#F7F6F2]">
                    <div className="flex items-center gap-2">
                      <span>{item.icon}</span>
                      <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">{item.label}</span>
                    </div>
                    <input
                      type="checkbox"
                      checked={(settings.channels as Record<string, boolean>)[item.key] ?? true}
                      onChange={e =>
                        updateAdaptiveReminderSettings({
                          channels: {
                            ...settings.channels,
                            [item.key]: e.target.checked
                          }
                        })
                      }
                      className="w-4 h-4 accent-[#3D7D62] cursor-pointer"
                    />
                  </label>
                ))}
              </div>
            </div>
          ) : selectedFilter === 'alarms' ? (
            /* Multi-Day Alarms & Presets View */
            <div className="space-y-4">
              {/* Audio Test Bar & Presets Card */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-[#34D399]" />
                    <h3 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E]">
                      Multi-Day Alarm Presets
                    </h3>
                  </div>
                  <button
                    type="button"
                    onClick={() => previewSoundSelection('zen_bell', undefined)}
                    className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#34D399] hover:border-[#3D7D62] flex items-center gap-1.5 transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                    title="Test alarm chime sound"
                  >
                    <Play className="w-3 h-3 fill-current" />
                    <span>Test Audio Beep</span>
                  </button>
                </div>

                <p className="text-xs text-[#859A90] light:text-[#5C655E]">
                  Quickly schedule recurring multi-day alarms with custom interval gaps and day-of-week anchors.
                </p>

                {/* Quick Presets Grid */}
                <div className="grid grid-cols-2 gap-2">
                  <button
                    onClick={() => {
                      addMultiDayAlarm({
                        label: 'Weekday Morning Focus Anchor',
                        times: ['07:00'],
                        intervalDays: 1,
                        startDate: formatLocalDateStr(new Date()),
                        enabled: true,
                        soundChime: true,
                        presetType: 'weekdays',
                        daysOfWeek: [1, 2, 3, 4, 5],
                        category: 'focus'
                      });
                    }}
                    className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all active:scale-98 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                  >
                    <div className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">💼 Weekdays</div>
                    <div className="text-[10px] text-[#859A90]">Mon – Fri at 07:00 AM</div>
                  </button>

                  <button
                    onClick={() => {
                      addMultiDayAlarm({
                        label: 'Weekend Mindful Rejuvenation',
                        times: ['08:30'],
                        intervalDays: 1,
                        startDate: formatLocalDateStr(new Date()),
                        enabled: true,
                        soundChime: true,
                        presetType: 'weekends',
                        daysOfWeek: [0, 6],
                        category: 'health'
                      });
                    }}
                    className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all active:scale-98 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                  >
                    <div className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">🌿 Weekends</div>
                    <div className="text-[10px] text-[#859A90]">Sat & Sun at 08:30 AM</div>
                  </button>

                  <button
                    onClick={() => {
                      addMultiDayAlarm({
                        label: 'Daily Midday Reset & Hydration',
                        times: ['12:30'],
                        intervalDays: 1,
                        startDate: formatLocalDateStr(new Date()),
                        enabled: true,
                        soundChime: true,
                        presetType: 'daily',
                        daysOfWeek: [0, 1, 2, 3, 4, 5, 6],
                        category: 'health'
                      });
                    }}
                    className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all active:scale-98 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                  >
                    <div className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">☀️ All Days (Daily)</div>
                    <div className="text-[10px] text-[#859A90]">Every day at 12:30 PM</div>
                  </button>

                  <button
                    onClick={() => {
                      addMultiDayAlarm({
                        label: 'Alternate Calisthenics Day',
                        times: ['17:00'],
                        intervalDays: 2,
                        startDate: formatLocalDateStr(new Date()),
                        enabled: true,
                        soundChime: true,
                        presetType: 'custom',
                        category: 'fitness'
                      });
                    }}
                    className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all active:scale-98 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                  >
                    <div className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">🔄 Every 2 Days</div>
                    <div className="text-[10px] text-[#859A90]">Alternate day at 05:00 PM</div>
                  </button>
                </div>
              </div>

              {/* Add / Edit Custom Alarm Button & Form */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
                <div className="flex items-center justify-between">
                  <h4 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                    {editingAlarmId ? 'Edit Alarm' : 'Create Custom Alarm'}
                  </h4>
                  <button
                    type="button"
                    onClick={() => {
                      if (isAddingAlarm) {
                        setIsAddingAlarm(false);
                        setEditingAlarmId(null);
                        setNewAlarmLabel('');
                        setNewAlarmSoundPreset('zen_bell');
                        setNewAlarmCustomAudioUrl(undefined);
                        setNewAlarmCustomIcon('⏰');
                      } else {
                        setEditingAlarmId(null);
                        setNewAlarmLabel('');
                        setNewAlarmTime('07:30');
                        setNewAlarmPreset('weekdays');
                        setNewAlarmInterval(1);
                        setNewAlarmSoundPreset('zen_bell');
                        setNewAlarmCustomAudioUrl(undefined);
                        setNewAlarmCustomIcon('⏰');
                        setIsAddingAlarm(true);
                      }
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold flex items-center gap-1 active:scale-95 transition-all"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>{isAddingAlarm ? 'Cancel' : 'New Alarm'}</span>
                  </button>
                </div>

                {isAddingAlarm && (
                  <form
                    onSubmit={e => {
                      e.preventDefault();
                      if (!newAlarmLabel.trim()) return;
                      const daysOfWeek =
                        newAlarmPreset === 'weekdays'
                          ? [1, 2, 3, 4, 5]
                          : newAlarmPreset === 'weekends'
                          ? [0, 6]
                          : newAlarmPreset === 'daily'
                          ? [0, 1, 2, 3, 4, 5, 6]
                          : undefined;
                      const iconToSave = newAlarmCustomIcon && newAlarmCustomIcon !== '⏰' ? newAlarmCustomIcon : null;

                      if (editingAlarmId) {
                        updateMultiDayAlarm(editingAlarmId, {
                          label: newAlarmLabel.trim(),
                          times: [newAlarmTime],
                          intervalDays: newAlarmInterval,
                          presetType: newAlarmPreset,
                          daysOfWeek,
                          soundPreset: newAlarmSoundPreset || 'zen_bell',
                          customAudioUrl: newAlarmCustomAudioUrl,
                          customIcon: iconToSave
                        });
                        showToast(`Updated alarm "${newAlarmLabel.trim()}"`);
                      } else {
                        addMultiDayAlarm({
                          label: newAlarmLabel.trim(),
                          times: [newAlarmTime],
                          intervalDays: newAlarmInterval,
                          startDate: formatLocalDateStr(new Date()),
                          enabled: true,
                          soundChime: true,
                          presetType: newAlarmPreset,
                          daysOfWeek,
                          soundPreset: newAlarmSoundPreset || 'zen_bell',
                          customAudioUrl: newAlarmCustomAudioUrl,
                          customIcon: iconToSave
                        });
                      }
                      setEditingAlarmId(null);
                      setNewAlarmLabel('');
                      setNewAlarmSoundPreset('zen_bell');
                      setNewAlarmCustomAudioUrl(undefined);
                      setNewAlarmCustomIcon('⏰');
                      setIsAddingAlarm(false);
                    }}
                    className="space-y-3 pt-2 border-t border-[#384A41]/50"
                  >
                    <div>
                      <label className="text-[11px] font-bold text-[#859A90]">Alarm Label</label>
                      <input
                        type="text"
                        value={newAlarmLabel}
                        onChange={e => setNewAlarmLabel(e.target.value)}
                        placeholder="e.g. Evening Reflection & Wind-down"
                        className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E] focus:outline-hidden focus:border-[#3D7D62]"
                        required
                      />
                    </div>

                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Trigger Time</label>
                        <input
                          type="time"
                          value={newAlarmTime}
                          onChange={e => setNewAlarmTime(e.target.value)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E] focus:outline-hidden focus:border-[#3D7D62]"
                          required
                        />
                      </div>

                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Cadence / Preset</label>
                        <select
                          value={newAlarmPreset}
                          onChange={e => setNewAlarmPreset(e.target.value as any)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E] focus:outline-hidden focus:border-[#3D7D62]"
                        >
                          <option value="weekdays">Weekdays (Mon-Fri)</option>
                          <option value="weekends">Weekends (Sat-Sun)</option>
                          <option value="daily">Daily (Every Day)</option>
                          <option value="custom">Custom Gap Days</option>
                        </select>
                      </div>
                    </div>

                    {newAlarmPreset === 'custom' && (
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Interval Gap (Days between rings)</label>
                        <input
                          type="number"
                          min="1"
                          max="30"
                          value={newAlarmInterval}
                          onChange={e => setNewAlarmInterval(Math.max(1, parseInt(e.target.value) || 1))}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                        />
                      </div>
                    )}

                    <CustomIconField
                      value={newAlarmCustomIcon}
                      defaultIcon="⏰"
                      label="Alarm Icon"
                      onChange={icon => setNewAlarmCustomIcon(icon)}
                    />

                    <CustomSoundField
                      soundPreset={newAlarmSoundPreset}
                      customAudioUrl={newAlarmCustomAudioUrl}
                      defaultPreset="zen_bell"
                      label="Alarm Sound"
                      onChange={next => {
                        setNewAlarmSoundPreset(next.soundPreset);
                        setNewAlarmCustomAudioUrl(next.customAudioUrl);
                      }}
                    />

                    <button
                      type="submit"
                      className="min-h-[44px] w-full py-2.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-black shadow-xs active:scale-98 transition-all"
                    >
                      {editingAlarmId ? 'Update Alarm' : 'Save & Schedule Alarm'}
                    </button>
                  </form>
                )}
              </div>

              {/* Active Alarms List */}
              <div className="space-y-2.5">
                <h4 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Scheduled Multi-Day Alarms ({(state.multiDayAlarms || []).length})
                </h4>

                {(!state.multiDayAlarms || state.multiDayAlarms.length === 0) ? (
                  <div className="p-6 rounded-2xl bg-[#1B211E]/40 border border-[#384A41] text-center light:bg-white light:border-[#E5E3DA]">
                    <Clock className="w-8 h-8 text-[#859A90] mx-auto mb-2 opacity-50" />
                    <p className="text-xs text-[#859A90]">No alarms scheduled yet. Tap a quick preset above to start!</p>
                  </div>
                ) : (
                  state.multiDayAlarms.map(alarm => {
                    const refKey = alarm.customAudioUrl;
                    const assetChecked = refKey && isMediaRef(refKey) ? refKey in resolvedAudioAssets : true;
                    const resolvedAsset = refKey && isMediaRef(refKey) ? resolvedAudioAssets[refKey] : undefined;
                    const alarmSoundState = resolveSoundSelection({
                      soundPreset: alarm.soundPreset,
                      customAudioUrl: alarm.customAudioUrl,
                      defaultPreset: 'zen_bell',
                      asset: resolvedAsset,
                      assetChecked
                    });

                    return (
                      <div
                        key={alarm.id}
                        className={`p-3.5 rounded-2xl border transition-all flex items-center justify-between gap-3 flex-wrap sm:flex-nowrap ${
                          alarm.enabled
                            ? 'border-[#3D7D62]/60 bg-[#1E2923]/40 light:bg-[#EBF4EE] light:border-[#3D7D62]/40'
                            : 'border-[#384A41]/40 bg-[#1B211E]/30 opacity-60 light:bg-white light:border-[#E5E3DA]'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0 flex-1">
                          <div className="w-10 h-10 rounded-xl bg-[#242D29] border border-[#384A41] light:bg-white light:border-[#E5E3DA] flex items-center justify-center overflow-hidden shrink-0">
                            <EntityIcon
                              icon={alarm.customIcon || '⏰'}
                              fallback="⏰"
                              alt={alarm.label}
                              sizeClass="w-10 h-10 rounded-xl object-cover"
                              textClass="text-lg"
                            />
                          </div>
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-2 flex-wrap">
                              <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] truncate">
                                {alarm.label}
                              </span>
                              <span className="px-2 py-0.5 rounded text-[10px] font-mono font-bold bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/30">
                                {alarm.times.join(', ')}
                              </span>
                            </div>

                            <div className="flex items-center gap-2 mt-1 text-[10px] text-[#859A90] light:text-[#5C655E] flex-wrap">
                              {alarm.presetType === 'weekdays' && <span>Mon – Fri</span>}
                              {alarm.presetType === 'weekends' && <span>Sat & Sun</span>}
                              {alarm.presetType === 'daily' && <span>Every Day</span>}
                              {(!alarm.presetType || alarm.presetType === 'custom') && <span>Every {alarm.intervalDays} Days</span>}
                              <span>•</span>
                              <span className={alarmSoundState.kind === 'missing_fallback' ? 'text-amber-400 font-semibold' : ''}>
                                {alarmSoundState.label}
                              </span>
                            </div>
                          </div>
                        </div>

                        <div className="flex items-center gap-1.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => {
                              setEditingAlarmId(alarm.id);
                              setNewAlarmLabel(alarm.label);
                              setNewAlarmTime((alarm.times && alarm.times[0]) || '07:30');
                              setNewAlarmPreset(alarm.presetType || 'custom');
                              setNewAlarmInterval(alarm.intervalDays || 1);
                              setNewAlarmSoundPreset(alarm.soundPreset && alarm.soundPreset !== 'custom' ? alarm.soundPreset : 'zen_bell');
                              setNewAlarmCustomAudioUrl(alarm.customAudioUrl);
                              setNewAlarmCustomIcon(alarm.customIcon || '⏰');
                              setIsAddingAlarm(true);
                              soundManager.playChime('click');
                            }}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#87A96B] flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Edit alarm ${alarm.label}`}
                            title="Edit alarm"
                          >
                            <Edit3 className="w-4 h-4" />
                          </button>

                          <button
                            type="button"
                            onClick={() => previewSoundSelection(alarm.soundPreset, alarm.customAudioUrl)}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#34D399] flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Preview sound for ${alarm.label}`}
                            title="Preview sound"
                          >
                            <Play className="w-4 h-4 fill-current" />
                          </button>

                          <button
                            type="button"
                            onClick={() => toggleMultiDayAlarm(alarm.id)}
                            className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-black transition-all ${
                              alarm.enabled
                                ? 'bg-[#3D7D62] text-white shadow-xs'
                                : 'bg-[#242D29] text-[#859A90] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
                            }`}
                          >
                            {alarm.enabled ? 'ON' : 'OFF'}
                          </button>

                          <button
                            type="button"
                            onClick={() => deleteMultiDayAlarm(alarm.id)}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-red-400 flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Delete alarm ${alarm.label}`}
                            title="Delete alarm"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
            </div>
          ) : selectedFilter === 'quiet_hours' ? (
            /* Multi-Schedule Quiet Hours Manager (Task T & U) */
            <div className="space-y-4">
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-2">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                      Multi-Schedule Quiet Hours
                    </h3>
                    <p className="text-[11px] text-[#859A90] mt-0.5">
                      Configure independent silent windows (sleep, afternoon rest, deep work) with priority bypasses.
                    </p>
                  </div>
                  <button
                    onClick={() => setIsAddingQuietSchedule(!isAddingQuietSchedule)}
                    className="px-2.5 py-1 rounded-xl bg-[#3D7D62] text-white text-xs font-bold flex items-center gap-1 active:scale-95"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>{isAddingQuietSchedule ? 'Cancel' : 'New Schedule'}</span>
                  </button>
                </div>

                {isAddingQuietSchedule && (
                  <form
                    onSubmit={e => {
                      e.preventDefault();
                      addQuietHourSchedule({
                        name: newQuietName.trim(),
                        daysOfWeek: [0, 1, 2, 3, 4, 5, 6],
                        startTime: newQuietStart,
                        endTime: newQuietEnd,
                        enabled: true,
                        allowedAlertLevels: allowHighPriorityBypass ? ['high_priority'] : [],
                        allowedCategories: ['emergency']
                      });
                      setIsAddingQuietSchedule(false);
                    }}
                    className="space-y-3 pt-3 border-t border-[#384A41]/50"
                  >
                    <div>
                      <label className="text-[11px] font-bold text-[#859A90]">Schedule Name</label>
                      <input
                        type="text"
                        value={newQuietName}
                        onChange={e => setNewQuietName(e.target.value)}
                        placeholder="e.g. Afternoon Power Nap"
                        className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-white"
                        required
                      />
                    </div>

                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Start Time</label>
                        <input
                          type="time"
                          value={newQuietStart}
                          onChange={e => setNewQuietStart(e.target.value)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-white"
                        />
                      </div>
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">End Time</label>
                        <input
                          type="time"
                          value={newQuietEnd}
                          onChange={e => setNewQuietEnd(e.target.value)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-white"
                        />
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      <input
                        type="checkbox"
                        id="bypassCheck"
                        checked={allowHighPriorityBypass}
                        onChange={e => setAllowHighPriorityBypass(e.target.checked)}
                        className="rounded"
                      />
                      <label htmlFor="bypassCheck" className="text-xs text-slate-300">
                        Allow High-Priority Alarms to bypass this window
                      </label>
                    </div>

                    <button
                      type="submit"
                      className="w-full py-2 rounded-xl bg-[#3D7D62] text-white text-xs font-bold"
                    >
                      Save Quiet Schedule
                    </button>
                  </form>
                )}
              </div>

              {/* Schedules List */}
              <div className="space-y-2">
                {(state.quietHourSchedules || []).map(schedule => (
                  <div
                    key={schedule.id}
                    className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] flex items-center justify-between gap-3 text-white"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-black">{schedule.name}</span>
                        <span className="text-[10px] font-mono px-2 py-0.5 rounded-md bg-[#242D29] text-[#87A96B]">
                          {schedule.startTime} - {schedule.endTime}
                        </span>
                      </div>
                      <div className="text-[10px] text-[#859A90] mt-1 flex items-center gap-2">
                        <span>{schedule.daysOfWeek?.length === 7 ? 'Every Day' : `${schedule.daysOfWeek?.length} Days/wk`}</span>
                        <span>•</span>
                        <span>
                          {schedule.allowedAlertLevels?.includes('high_priority')
                            ? '🚨 High-priority alarms bypass'
                            : 'Mutes all alerts'}
                        </span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      <button
                        onClick={() => toggleQuietHourSchedule(schedule.id)}
                        className={`px-3 py-1.5 rounded-xl text-xs font-black ${
                          schedule.enabled
                            ? 'bg-[#3D7D62] text-white'
                            : 'bg-[#242D29] text-[#859A90]'
                        }`}
                      >
                        {schedule.enabled ? 'ON' : 'OFF'}
                      </button>

                      <button
                        type="button"
                        onClick={() => deleteQuietHourSchedule(schedule.id)}
                        aria-label={`Delete quiet schedule ${schedule.name}`}
                        className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[#242D29] text-[#859A90] hover:text-rose-400"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ) : selectedFilter === 'custom' ? (
            /* Custom Reminders with Per-Reminder Delivery Mode Selection */
            <div className="space-y-4">
              {/* Header with Permission Status & New Reminder Button */}
              <div className="p-3.5 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                      Custom Scheduled Reminders
                    </h3>
                    <p className="text-[11px] text-[#859A90] light:text-[#5C655E] mt-0.5">
                      Choose between gentle normal notification or intrusive full-screen alarm.
                    </p>
                  </div>
                  <button
                    onClick={() => {
                      if (isAddingCustomReminder) {
                        setIsAddingCustomReminder(false);
                        setEditingReminderId(null);
                        setCustomTitle('');
                        setCustomSoundPreset('tibetan_bell');
                        setCustomAudioUrl(undefined);
                        setCustomIcon('🔔');
                      } else {
                        setIsAddingCustomReminder(true);
                        setEditingReminderId(null);
                        setCustomTitle('');
                        setCustomSoundPreset('tibetan_bell');
                        setCustomAudioUrl(undefined);
                        setCustomIcon('🔔');
                      }
                    }}
                    className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold flex items-center gap-1 active:scale-95 transition-all shadow-xs"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>{isAddingCustomReminder ? 'Cancel' : 'New Reminder'}</span>
                  </button>
                </div>

                {/* System Notification & Overlay Permission Bar */}
                {nativePermissions?.isNative ? (
                  <div className="p-2.5 rounded-xl bg-[#242D29]/60 light:bg-[#FAF9F5] border border-[#384A41]/40 text-xs space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <Smartphone className="w-4 h-4 text-[#87A96B]" />
                        <span className="font-bold text-[#F4F7F4] light:text-[#1C221E]">
                          Android Native Alarm & Popup Permissions
                        </span>
                      </div>
                    </div>
                    <div className="grid grid-cols-3 gap-1.5">
                      <button
                        type="button"
                        onClick={async () => {
                          await nativeReminderBridge.requestNotificationPermission();
                          await refreshNativePermissions?.();
                        }}
                        className={`min-h-[44px] px-2 py-1 rounded-lg text-[10px] font-bold border transition-all ${
                          nativePermissions.notificationsAllowed
                            ? 'bg-[#3D7D62]/20 border-[#3D7D62]/40 text-[#87A96B]'
                            : 'bg-amber-500/15 border-amber-500/40 text-amber-300'
                        }`}
                      >
                        {nativePermissions.notificationsAllowed ? '✓ Alerts' : 'Allow Alerts'}
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          await nativeReminderBridge.requestExactAlarmPermission();
                          await refreshNativePermissions?.();
                        }}
                        className={`min-h-[44px] px-2 py-1 rounded-lg text-[10px] font-bold border transition-all ${
                          nativePermissions.exactAlarmAllowed
                            ? 'bg-[#3D7D62]/20 border-[#3D7D62]/40 text-[#87A96B]'
                            : 'bg-amber-500/15 border-amber-500/40 text-amber-300'
                        }`}
                      >
                        {nativePermissions.exactAlarmAllowed ? '✓ Exact Time' : 'Exact Time'}
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          await nativeReminderBridge.requestOverlayPermission();
                          await refreshNativePermissions?.();
                        }}
                        className={`min-h-[44px] px-2 py-1 rounded-lg text-[10px] font-bold border transition-all ${
                          nativePermissions.overlayAllowed
                            ? 'bg-[#3D7D62]/20 border-[#3D7D62]/40 text-[#87A96B]'
                            : 'bg-rose-500/15 border-rose-500/40 text-rose-300'
                        }`}
                      >
                        {nativePermissions.overlayAllowed ? '✓ Over Apps' : 'Over Apps'}
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="flex items-center justify-between p-2.5 rounded-xl bg-[#242D29]/60 light:bg-[#FAF9F5] border border-[#384A41]/40 text-xs">
                    <div className="flex items-center gap-2">
                      <Smartphone className="w-4 h-4 text-[#87A96B]" />
                      <span className="font-bold text-[#F4F7F4] light:text-[#1C221E]">
                        System Notifications
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={handleToggleWebNotifications}
                      className="min-h-[44px] px-3 py-1 rounded-lg text-[11px] font-bold bg-[#3D7D62]/20 border border-[#3D7D62]/40 text-[#87A96B] hover:bg-[#3D7D62]/30 transition-all"
                    >
                      {typeof window !== 'undefined' && 'Notification' in window && Notification.permission === 'granted'
                        ? '✓ Active / Granted'
                        : '⚠️ Tap to Enable'}
                    </button>
                  </div>
                )}

                {/* Create or Edit Custom Reminder Form */}
                {isAddingCustomReminder && (
                  <form
                    onSubmit={e => {
                      e.preventDefault();
                      if (!customTitle.trim()) return;
                      const targetDate = parseLocalDateTime(customDate, customTime);
                      const assignedId = editingReminderId || ('custom_' + Date.now());
                      const iconToSave = customIcon && customIcon !== '🔔' ? customIcon : null;

                      if (editingReminderId) {
                        updateAdvancedReminder(editingReminderId, {
                          title: customTitle.trim(),
                          scheduledTime: targetDate.getTime(),
                          alertLevel: customDeliveryMode === 'intrusive' ? 'high_priority' : 'normal',
                          deliveryMode: customDeliveryMode,
                          soundPreset: customSoundPreset,
                          customAudioUrl: customAudioUrl,
                          customAudioKey: customAudioUrl,
                          customIcon: iconToSave,
                          vibrationPattern: customVibration,
                          snoozeDurationMinutes: customSnoozeMinutes
                        });
                        showToast(`Updated reminder: "${customTitle.trim()}"`);
                        setEditingReminderId(null);
                      } else {
                        addAdvancedReminder({
                          title: customTitle.trim(),
                          linkedEntityId: assignedId,
                          linkedEntityType: 'custom',
                          scheduledTime: targetDate.getTime(),
                          alertLevel: customDeliveryMode === 'intrusive' ? 'high_priority' : 'normal',
                          deliveryMode: customDeliveryMode,
                          soundPreset: customSoundPreset,
                          customAudioUrl: customAudioUrl,
                          customAudioKey: customAudioUrl,
                          customIcon: iconToSave,
                          vibrationPattern: customVibration,
                          snoozeDurationMinutes: customSnoozeMinutes,
                          status: 'pending'
                        });
                      }

                      if (customDeliveryMode === 'intrusive') {
                        nativeReminderBridge.scheduleReminder({
                          id: assignedId,
                          title: customTitle.trim(),
                          date: customDate,
                          time: customTime,
                          triggerAtEpochMs: targetDate.getTime(),
                          deliveryMode: 'hard',
                          type: 'reminder',
                          soundPreset: customSoundPreset,
                          customSoundUri: customAudioUrl,
                          vibrationPattern: customVibration,
                          snoozeDurationMinutes: customSnoozeMinutes
                        }).catch(() => {});
                      } else if (editingReminderId) {
                        nativeReminderBridge.cancelReminder(editingReminderId).catch(() => {});
                      }

                      setCustomTitle('');
                      setCustomSoundPreset('tibetan_bell');
                      setCustomAudioUrl(undefined);
                      setCustomIcon('🔔');
                      setIsAddingCustomReminder(false);
                    }}
                    className="space-y-3.5 pt-3 border-t border-[#384A41]/50"
                  >
                    <div>
                      <label className="text-[11px] font-bold text-[#859A90]">Reminder Title</label>
                      <input
                        type="text"
                        value={customTitle}
                        onChange={e => setCustomTitle(e.target.value)}
                        placeholder="e.g. Afternoon Hydration & Posture Reset"
                        className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E] focus:outline-hidden focus:border-[#3D7D62]"
                        required
                      />
                    </div>

                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Date</label>
                        <input
                          type="date"
                          value={customDate}
                          onChange={e => setCustomDate(e.target.value)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                          required
                        />
                      </div>
                      <div>
                        <label className="text-[11px] font-bold text-[#859A90]">Time</label>
                        <input
                          type="time"
                          value={customTime}
                          onChange={e => setCustomTime(e.target.value)}
                          className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                          required
                        />
                      </div>
                    </div>

                    {/* How should this reminder alert you? (Normal vs Intrusive) */}
                    <div className="space-y-1.5">
                      <label className="text-[11px] font-bold text-[#859A90]">
                        How should this reminder alert you?
                      </label>
                      <div className="grid grid-cols-2 gap-2">
                        {/* Option 1: Normal Notification */}
                        <button
                          type="button"
                          aria-pressed={customDeliveryMode === 'normal'}
                          onClick={() => setCustomDeliveryMode('normal')}
                          className={`min-h-[44px] p-3 rounded-xl border text-left transition-all flex flex-col gap-1 ${
                            customDeliveryMode === 'normal'
                              ? 'bg-[#3D7D62]/20 border-[#3D7D62] text-white light:bg-[#EBF4EE]'
                              : 'bg-[#242D29] border-[#384A41] text-[#859A90] light:bg-[#FAF9F5] light:border-[#E5E3DA]'
                          }`}
                        >
                          <div className="flex items-center gap-1.5">
                            <span className="text-base">🔔</span>
                            <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">Normal Mode</span>
                          </div>
                          <span className="text-[10px] leading-tight text-[#859A90] light:text-[#5C655E]">
                            Standard notification shade & peaceful chime
                          </span>
                        </button>

                        {/* Option 2: Intrusive Alarm */}
                        <button
                          type="button"
                          aria-pressed={customDeliveryMode === 'intrusive'}
                          onClick={() => setCustomDeliveryMode('intrusive')}
                          className={`min-h-[44px] p-3 rounded-xl border text-left transition-all flex flex-col gap-1 ${
                            customDeliveryMode === 'intrusive'
                              ? 'bg-rose-950/40 border-rose-600 text-white light:bg-rose-50'
                              : 'bg-[#242D29] border-[#384A41] text-[#859A90] light:bg-[#FAF9F5] light:border-[#E5E3DA]'
                          }`}
                        >
                          <div className="flex items-center gap-1.5">
                            <span className="text-base">🚨</span>
                            <span className="text-xs font-black text-rose-400 light:text-rose-700">Intrusive Alarm</span>
                          </div>
                          <span className="text-[10px] leading-tight text-[#859A90] light:text-[#5C655E]">
                            Full-screen attention alert, continuous tone & snooze
                          </span>
                        </button>
                      </div>
                    </div>

                    {/* Custom Icon & Sound Selection */}
                    <CustomIconField
                      value={customIcon}
                      defaultIcon="🔔"
                      label="Reminder Icon"
                      onChange={icon => setCustomIcon(icon)}
                    />

                    <CustomSoundField
                      soundPreset={customSoundPreset}
                      customAudioUrl={customAudioUrl}
                      defaultPreset="tibetan_bell"
                      label="Reminder Sound"
                      onChange={next => {
                        setCustomSoundPreset(next.soundPreset);
                        setCustomAudioUrl(next.customAudioUrl);
                      }}
                    />

                    {/* Vibration & Snooze Config */}
                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="text-[10px] font-bold text-[#859A90]">Vibration</label>
                        <select
                          value={customVibration}
                          onChange={e => setCustomVibration(e.target.value as any)}
                          className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                        >
                          <option value="pulse">Pulse</option>
                          <option value="subtle">Subtle</option>
                          <option value="continuous">Continuous</option>
                          <option value="none">None</option>
                        </select>
                      </div>

                      <div>
                        <label className="text-[10px] font-bold text-[#859A90]">Snooze Step</label>
                        <select
                          value={customSnoozeMinutes}
                          onChange={e => setCustomSnoozeMinutes(parseInt(e.target.value) || 10)}
                          className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] text-[#F4F7F4] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                        >
                          <option value="5">5 min</option>
                          <option value="10">10 min</option>
                          <option value="15">15 min</option>
                          <option value="30">30 min</option>
                        </select>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => {
                          if (customDeliveryMode === 'intrusive') {
                            triggerAlarmModal({
                              id: 'preview_intrusive_' + Date.now(),
                              linkedEntityId: 'preview',
                              linkedEntityType: 'custom',
                              title: customTitle.trim() || 'Intrusive Alarm Preview',
                              scheduledTime: Date.now(),
                              alertLevel: 'high_priority',
                              deliveryMode: 'intrusive',
                              soundPreset: customSoundPreset,
                              customAudioUrl: customAudioUrl,
                              customIcon: customIcon && customIcon !== '🔔' ? customIcon : null,
                              vibrationPattern: customVibration,
                              snoozeCount: 0,
                              snoozeDurationMinutes: customSnoozeMinutes,
                              status: 'triggered'
                            });
                          } else {
                            previewSoundSelection(customSoundPreset, customAudioUrl);
                            soundManager.vibrate([30, 40, 30]);
                            showToast(`🔔 Normal Preview: "${customTitle || 'Mindful Reminder'}"`);
                          }
                        }}
                        className="min-h-[44px] py-2.5 px-3.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#859A90] hover:text-white flex items-center gap-1.5 active:scale-95 transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                      >
                        <Play className="w-3.5 h-3.5 fill-current" />
                        <span>Test Alert</span>
                      </button>

                      <button
                        type="submit"
                        className="min-h-[44px] flex-1 py-2.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-black shadow-xs active:scale-98 transition-all"
                      >
                        {editingReminderId ? 'Update Reminder' : 'Save & Schedule Reminder'}
                      </button>
                    </div>
                  </form>
                )}
              </div>

              {/* List of Scheduled Advanced Reminders */}
              <div className="space-y-2.5">
                <h4 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Configured Reminders ({(state.advancedReminders || []).length})
                </h4>

                {(!state.advancedReminders || state.advancedReminders.length === 0) ? (
                  <div className="p-6 rounded-2xl bg-[#1B211E]/40 border border-[#384A41] text-center light:bg-white light:border-[#E5E3DA]">
                    <Bell className="w-8 h-8 text-[#859A90] mx-auto mb-2 opacity-50" />
                    <p className="text-xs text-[#859A90]">No custom reminders created yet. Tap "+ New Reminder" above!</p>
                  </div>
                ) : (
                  state.advancedReminders.map(rem => {
                    const isIntrusive = rem.deliveryMode === 'intrusive' || rem.alertLevel === 'high_priority';
                    const timeStr = new Date(rem.scheduledTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
                    const dateStr = new Date(rem.scheduledTime).toLocaleDateString([], { month: 'short', day: 'numeric' });
                    const audioRef = rem.customAudioUrl || rem.customAudioKey;
                    const assetChecked = audioRef && isMediaRef(audioRef) ? audioRef in resolvedAudioAssets : true;
                    const resolvedAsset = audioRef && isMediaRef(audioRef) ? resolvedAudioAssets[audioRef] : undefined;
                    const remSoundState = resolveSoundSelection({
                      soundPreset: rem.soundPreset,
                      customAudioUrl: rem.customAudioUrl,
                      customAudioKey: rem.customAudioKey,
                      defaultPreset: 'tibetan_bell',
                      asset: resolvedAsset,
                      assetChecked
                    });

                    return (
                      <div
                        key={rem.id}
                        className={`p-3.5 rounded-2xl border transition-all flex items-center justify-between gap-3 flex-wrap sm:flex-nowrap ${
                          isIntrusive
                            ? 'border-rose-700/50 bg-rose-950/20 light:bg-rose-50 light:border-rose-300'
                            : 'border-[#3D7D62]/40 bg-[#1E2923]/30 light:bg-[#EBF4EE] light:border-[#3D7D62]/30'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0 flex-1">
                          <div className="w-10 h-10 rounded-xl bg-[#242D29] border border-[#384A41] light:bg-white light:border-[#E5E3DA] flex items-center justify-center overflow-hidden shrink-0">
                            <EntityIcon
                              icon={rem.customIcon || '🔔'}
                              fallback="🔔"
                              alt={rem.title}
                              sizeClass="w-10 h-10 rounded-xl object-cover"
                              textClass="text-lg"
                            />
                          </div>
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-2 flex-wrap">
                              <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] truncate">
                                {rem.title}
                              </span>
                              <span className={`px-2 py-0.5 rounded text-[10px] font-mono font-bold flex items-center gap-1 ${
                                isIntrusive
                                  ? 'bg-rose-500/20 text-rose-400 border border-rose-500/30'
                                  : 'bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/30'
                              }`}>
                                <span>{isIntrusive ? '🚨 Intrusive Alarm' : '🔔 Normal'}</span>
                              </span>
                            </div>

                            <div className="flex items-center gap-2 mt-1 text-[10px] text-[#859A90] light:text-[#5C655E] flex-wrap">
                              <span>{timeStr} ({dateStr})</span>
                              <span>•</span>
                              <span className={remSoundState.kind === 'missing_fallback' ? 'text-amber-400 font-semibold' : ''}>
                                Sound: {remSoundState.label}
                              </span>
                              <span>•</span>
                              <span>Snooze: {rem.snoozeDurationMinutes || 10}m</span>
                            </div>
                          </div>
                        </div>

                        <div className="flex items-center gap-1.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => {
                              setEditingReminderId(rem.id);
                              setCustomTitle(rem.title);
                              const d = new Date(rem.scheduledTime);
                              setCustomDate(formatLocalDateStr(d));
                              const hours = String(d.getHours()).padStart(2, '0');
                              const minutes = String(d.getMinutes()).padStart(2, '0');
                              setCustomTime(`${hours}:${minutes}`);
                              setCustomDeliveryMode(rem.deliveryMode === 'intrusive' || rem.alertLevel === 'high_priority' ? 'intrusive' : 'normal');
                              setCustomSoundPreset(rem.soundPreset || 'tibetan_bell');
                              setCustomAudioUrl(rem.customAudioUrl || rem.customAudioKey);
                              setCustomIcon(rem.customIcon || '🔔');
                              setCustomVibration((rem.vibrationPattern as any) || 'pulse');
                              setCustomSnoozeMinutes(rem.snoozeDurationMinutes || 10);
                              setIsAddingCustomReminder(true);
                              soundManager.playChime('click');
                            }}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#87A96B] flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Edit reminder ${rem.title}`}
                            title="Edit reminder"
                          >
                            <Edit3 className="w-4 h-4" />
                          </button>

                          <button
                            type="button"
                            onClick={() => {
                              if (isIntrusive) {
                                triggerAlarmModal(rem);
                              } else {
                                previewSoundSelection(rem.soundPreset, rem.customAudioUrl || rem.customAudioKey);
                                soundManager.vibrate([30, 40, 30]);
                                showToast(`🔔 Normal Notification: "${rem.title}"`);
                              }
                            }}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Test reminder ${rem.title}`}
                            title="Test alert immediately"
                          >
                            <Play className="w-4 h-4 fill-current" />
                          </button>

                          <button
                            type="button"
                            onClick={() => {
                              nativeReminderBridge.cancelReminder(rem.id).catch(() => {});
                              deleteAdvancedReminder(rem.id);
                            }}
                            className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-rose-400 flex items-center justify-center light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                            aria-label={`Delete reminder ${rem.title}`}
                            title="Delete reminder"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
            </div>
          ) : selectedFilter === 'missed' ? (
            /* Missed Reminders Cockpit & Android Diagnostics (Task V & W) */
            <div className="space-y-4 text-white">
              {/* Test High Priority Alarm Card */}
              <div className="p-4 rounded-2xl bg-[#2E1815] border border-rose-800/60 flex items-center justify-between">
                <div>
                  <h4 className="text-xs font-black text-rose-300 uppercase tracking-wider">
                    High-Priority Alarm Simulation
                  </h4>
                  <p className="text-[11px] text-slate-300 mt-0.5">
                    Test the full-screen modal takeover with audio alarm and countdown.
                  </p>
                </div>
                <button
                  onClick={() => {
                    triggerAlarmModal({
                      id: 'test_alarm_' + Date.now(),
                      linkedEntityId: 'test_entity',
                      linkedEntityType: 'custom',
                      title: 'Critical Focus Block & Habit Cadence',
                      scheduledTime: Date.now(),
                      alertLevel: 'high_priority',
                      soundPreset: 'digital_siren',
                      vibrationPattern: 'pulse',
                      snoozeCount: 0,
                      status: 'triggered'
                    });
                  }}
                  className="px-3 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white font-black text-xs uppercase tracking-wider flex items-center gap-1.5 active:scale-95 shadow-md shrink-0"
                >
                  <Bell className="w-3.5 h-3.5" />
                  <span>Test Alarm</span>
                </button>
              </div>

              {/* Android Notification Reliability Diagnostic */}
              <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] space-y-2">
                <div className="flex items-center gap-2">
                  <Smartphone className="w-4 h-4 text-[#87A96B]" />
                  <h4 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4]">
                    Android Notification & Reliability Diagnostic
                  </h4>
                </div>
                <p className="text-[11px] text-[#859A90] leading-relaxed">
                  To ensure alerts ring accurately on Samsung (OneUI) and other Android OEM devices, set App Battery to <strong className="text-slate-200">Unrestricted</strong> in Android Settings. BloomQuest utilizes native <strong className="text-[#87A96B]">AlarmManager.setExactAndAllowWhileIdle()</strong> to bypass Doze mode.
                </p>
                <div className="flex items-center gap-2 pt-1 text-[10px] font-mono text-[#87A96B]">
                  <span>✓ 100% Offline Engine</span>
                  <span>•</span>
                  <span>✓ Zero Cloud Telemetry</span>
                  <span>•</span>
                  <span>✓ Native Beep Synthesis</span>
                </div>
              </div>
            </div>
          ) : (
            /* Reminders List View */
            <>
              {filteredReminders.length === 0 ? (
                <div className="py-12 px-4 rounded-3xl bg-[#1B211E] border border-[#384A41] text-center light:bg-white light:border-[#E5E3DA]">
                  <div className="w-12 h-12 mx-auto rounded-full bg-[#3D7D62]/20 border border-[#3D7D62] text-[#3D7D62] flex items-center justify-center text-2xl mb-3">
                    ✨
                  </div>
                  <h3 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
                    Mind is Peaceful & Clear
                  </h3>
                  <p className="text-xs text-[#859A90] mt-1 max-w-xs mx-auto light:text-[#5C655E]">
                    No pending alerts or overdue touchpoints for this view. Keep flourishing in your daily rhythm!
                  </p>
                </div>
              ) : (
                filteredReminders.map(rem => (
                  <div
                    key={rem.id}
                    className={`p-3.5 rounded-2xl border transition-all ${getUrgencyBorder(rem.urgency)}`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-start gap-2.5 min-w-0">
                        <span className="text-2xl shrink-0 mt-0.5">{rem.icon}</span>
                        <div className="min-w-0">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                              {rem.title}
                            </span>
                            {getUrgencyBadge(rem.urgency)}
                          </div>
                          <p className="text-xs text-[#859A90] mt-0.5 leading-relaxed light:text-[#5C655E]">
                            {rem.message}
                          </p>
                          <div className="flex items-center gap-2 mt-2">
                            <span className="text-[10px] px-2 py-0.5 rounded-md bg-[#242D29] text-[#859A90] font-bold light:bg-[#FAF9F5]">
                              {rem.domainBadge}
                            </span>
                            <span className="text-[10px] text-[#859A90] flex items-center gap-1">
                              <Clock className="w-3 h-3" />
                              <span>{rem.dueTimeLabel}</span>
                            </span>
                          </div>
                        </div>
                      </div>
                    </div>

                    {/* Bottom Actions Row */}
                    <div className="flex items-center justify-between gap-2 mt-3 pt-2.5 border-t border-[#384A41]/50">
                      <div className="relative">
                        <button
                          onClick={() => setSnoozeMenuOpenId(snoozeMenuOpenId === rem.id ? null : rem.id)}
                          className="px-2.5 py-1.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                        >
                          <Clock className="w-3 h-3" />
                          <span>Snooze</span>
                        </button>

                        {/* Snooze Dropdown */}
                        {snoozeMenuOpenId === rem.id && (
                          <div className="absolute bottom-full left-0 mb-1 z-30 w-36 rounded-2xl bg-[#1B211E] border border-[#384A41] shadow-xl p-1 flex flex-col gap-1 light:bg-white light:border-[#E5E3DA]">
                            <button
                              onClick={() => {
                                snoozeReminder(rem.id, 15);
                                setSnoozeMenuOpenId(null);
                              }}
                              className="px-3 py-1.5 text-left text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] rounded-xl light:text-[#1C221E] light:hover:bg-[#F7F6F2]"
                            >
                              15 minutes
                            </button>
                            <button
                              onClick={() => {
                                snoozeReminder(rem.id, 60);
                                setSnoozeMenuOpenId(null);
                              }}
                              className="px-3 py-1.5 text-left text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] rounded-xl light:text-[#1C221E] light:hover:bg-[#F7F6F2]"
                            >
                              1 hour
                            </button>
                            <button
                              onClick={() => {
                                snoozeReminder(rem.id, 240);
                                setSnoozeMenuOpenId(null);
                              }}
                              className="px-3 py-1.5 text-left text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] rounded-xl light:text-[#1C221E] light:hover:bg-[#F7F6F2]"
                            >
                              4 hours
                            </button>
                          </div>
                        )}
                      </div>

                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => dismissReminderForToday(rem.id)}
                          className="px-2.5 py-1.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                          title="Dismiss for today"
                        >
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          <span>Dismiss</span>
                        </button>

                        <button
                          onClick={() => handleAction(rem)}
                          className="px-3.5 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-extrabold flex items-center gap-1 shadow-xs active:scale-95 transition-all"
                        >
                          <span>{rem.actionLabel || 'Action'}</span>
                          <ChevronRight className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  </div>
                ))
              )}
            </>
          )}
        </div>

        {/* Footer */}
        <div className="p-3 border-t border-[#384A41]/70 bg-[#161C19] flex items-center justify-between text-[11px] text-[#859A90] light:bg-[#F2EFE9] light:border-[#E5E3DA]">
          <span>⚡ 100% Offline & Private on-device evaluation</span>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 py-1.5 rounded-xl bg-[#242D29] text-[#F4F7F4] font-bold light:bg-white light:border light:border-[#E5E3DA] light:text-[#1C221E]"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
};
