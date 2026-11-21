import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { MultiDayAlarm, ReminderDeliveryMode } from '../../types';
import { Bell, Plus, Trash2, Clock, Play, ShieldAlert, Settings, X, Edit3 } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { nativeReminderBridge, NativePermissionStatus } from '../../services/nativeReminderBridge';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';
import {
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  StoredMediaAsset
} from '../../services/mediaStore';
import { isCustomAudioRef, resolveSoundSelection } from '../../utils/mediaValidation';

export const MultiDayAlarmManager: React.FC = () => {
  const { state, setState, showToast, triggerAlarmModal } = useApp();

  const alarms: MultiDayAlarm[] = state.multiDayAlarms || [
    {
      id: 'alarm_1',
      label: 'Deep Work Standup & Hydro Intake',
      times: ['08:00', '13:30', '17:00'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'focus',
      deliveryMode: 'normal',
      soundPreset: 'zen_bell'
    },
    {
      id: 'alarm_2',
      label: 'Calisthenics Hypertrophy Reminder',
      times: ['17:30'],
      intervalDays: 2,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'fitness',
      deliveryMode: 'hard',
      soundPreset: 'urgent_beacon'
    },
    {
      id: 'alarm_3',
      label: 'Franklin Virtue Evening Reflection',
      times: ['21:45'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'virtue',
      deliveryMode: 'normal',
      soundPreset: 'zen_bell'
    }
  ];

  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [editingAlarmId, setEditingAlarmId] = useState<string | null>(null);
  const [newLabel, setNewLabel] = useState('');
  const [newTimesStr, setNewTimesStr] = useState('08:00, 14:00');
  const [newInterval, setNewInterval] = useState(1);
  const [newTargetDate, setNewTargetDate] = useState('');
  const [newCategory, setNewCategory] = useState<'focus' | 'fitness' | 'health' | 'virtue' | 'general'>('focus');
  const [newDeliveryMode, setNewDeliveryMode] = useState<ReminderDeliveryMode>('normal');
  const [newSoundPreset, setNewSoundPreset] = useState<string>('zen_bell');
  const [newCustomAudioUrl, setNewCustomAudioUrl] = useState<string>('zen_bell');
  const [newCustomIcon, setNewCustomIcon] = useState<string>('⏰');
  const [resolvedAudioAssets, setResolvedAudioAssets] = useState<Record<string, StoredMediaAsset | null>>({});
  const [permStatus, setPermStatus] = useState<NativePermissionStatus>(() => ({
    isNative: nativeReminderBridge.isNative(),
    exactAlarmAllowed: true,
    notificationsAllowed: true,
    fullScreenIntentAllowed: true,
    ignoringBatteryOptimizations: true,
    overlayAllowed: true
  }));

  useEffect(() => {
    const refresh = () => {
      nativeReminderBridge.getPermissions().then(setPermStatus).catch(() => {});
    };
    refresh();
    window.addEventListener('focus', refresh);
    return () => window.removeEventListener('focus', refresh);
  }, []);

  useEffect(() => {
    let active = true;
    const refs = Array.from(
      new Set(
        alarms
          .map((a) => a.customAudioUrl)
          .filter((u): u is string => Boolean(u && isMediaRef(u)))
      )
    );
    if (refs.length === 0) return;

    Promise.all(
      refs.map(async (ref) => {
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
  }, [alarms]);

  const resetForm = () => {
    setEditingAlarmId(null);
    setNewLabel('');
    setNewTimesStr('08:00, 14:00');
    setNewInterval(1);
    setNewTargetDate('');
    setNewCategory('focus');
    setNewDeliveryMode('normal');
    setNewSoundPreset('zen_bell');
    setNewCustomAudioUrl('zen_bell');
    setNewCustomIcon('⏰');
  };

  const openCreateModal = () => {
    resetForm();
    setIsAddModalOpen(true);
  };

  const openEditModal = (alarm: MultiDayAlarm) => {
    soundManager.playChime('click');
    setEditingAlarmId(alarm.id);
    setNewLabel(alarm.label);
    setNewTimesStr((alarm.times || ['08:00']).join(', '));
    setNewInterval(alarm.intervalDays || 1);
    setNewTargetDate(alarm.targetDate || '');
    setNewCategory(alarm.category || 'focus');
    setNewDeliveryMode(alarm.deliveryMode || 'normal');
    const fallbackPreset =
      alarm.soundPreset && alarm.soundPreset !== 'custom' ? alarm.soundPreset : 'zen_bell';
    setNewSoundPreset(fallbackPreset);
    setNewCustomAudioUrl(alarm.customAudioUrl || fallbackPreset);
    setNewCustomIcon(alarm.customIcon || '⏰');
    setIsAddModalOpen(true);
  };

  const handleToggleAlarm = (id: string) => {
    soundManager.playChime('click');
    const updated = alarms.map((a) => (a.id === id ? { ...a, enabled: !a.enabled } : a));
    setState((prev) => ({
      ...prev,
      multiDayAlarms: updated
    }));
    showToast('Alarm schedule toggled');
  };

  const handleDeleteAlarm = (id: string) => {
    soundManager.playChime('click');
    nativeReminderBridge.cancelReminder(id).catch(() => {});
    const updated = alarms.filter((a) => a.id !== id);
    setState((prev) => ({
      ...prev,
      multiDayAlarms: updated
    }));
    showToast('Alarm removed');
  };

  const handleTestAlarmNow = async (alarm: MultiDayAlarm) => {
    const isHard = alarm.deliveryMode === 'hard' || alarm.deliveryMode === 'intrusive';
    if (isHard) {
      triggerAlarmModal({
        id: `test_mda_${alarm.id}_${Date.now()}`,
        linkedEntityId: alarm.id,
        linkedEntityType: 'custom',
        title: alarm.label,
        reason: 'Immediate Multi-Day Hard Alarm Test',
        scheduledTime: Date.now(),
        alertLevel: 'high_priority',
        deliveryMode: 'hard',
        soundPreset: alarm.soundPreset || 'urgent_beacon',
        customAudioUrl: alarm.customAudioUrl,
        customIcon: alarm.customIcon,
        vibrationPattern: 'sos',
        snoozeCount: 0,
        snoozeDurationMinutes: alarm.snoozeDurationMinutes || 10,
        status: 'triggered'
      });
    } else {
      if (alarm.customAudioUrl && isCustomAudioRef(alarm.customAudioUrl)) {
        const started = await soundManager.playCustomAudio(alarm.customAudioUrl, false);
        if (!started) {
          soundManager.playPresetPreview(alarm.soundPreset || 'zen_bell');
        }
      } else {
        soundManager.playPresetPreview(alarm.soundPreset || 'zen_bell');
      }
      soundManager.vibrate([120, 60, 120]);
      showToast(`🔔 Normal Alert Test: ${alarm.label}`);
    }
    if (permStatus.isNative) {
      nativeReminderBridge.testReminder(isHard ? 'hard' : 'normal', alarm.label);
    }
  };

  const handleSaveAlarm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newLabel.trim()) return;

    const times = newTimesStr
      .split(',')
      .map((t) => t.trim())
      .filter((t) => /^\d{1,2}:\d{2}$/.test(t))
      .map((t) => (t.length === 4 ? `0${t}` : t));

    const hasCustomAudio = isCustomAudioRef(newCustomAudioUrl);
    const resolvedPreset = hasCustomAudio
      ? newSoundPreset || 'zen_bell'
      : newCustomAudioUrl || newSoundPreset || 'zen_bell';
    const resolvedCustomAudioUrl = hasCustomAudio ? newCustomAudioUrl : undefined;
    const resolvedIcon = newCustomIcon && newCustomIcon !== '⏰' ? newCustomIcon : null;

    if (editingAlarmId) {
      const updated = alarms.map((a) =>
        a.id === editingAlarmId
          ? {
              ...a,
              label: newLabel.trim(),
              times: times.length > 0 ? times : ['09:00'],
              intervalDays: Math.max(1, newInterval),
              targetDate: newTargetDate || undefined,
              category: newCategory,
              deliveryMode: newDeliveryMode,
              soundPreset: resolvedPreset,
              customAudioUrl: resolvedCustomAudioUrl,
              customIcon: resolvedIcon
            }
          : a
      );
      setState((prev) => ({
        ...prev,
        multiDayAlarms: updated
      }));
      showToast(`Updated alarm: ${newLabel.trim()}`);
    } else {
      const newAlarm: MultiDayAlarm = {
        id: 'mda_' + Date.now(),
        label: newLabel.trim(),
        times: times.length > 0 ? times : ['09:00'],
        intervalDays: Math.max(1, newInterval),
        startDate: DateUtils.todayStr(),
        targetDate: newTargetDate || undefined,
        enabled: true,
        category: newCategory,
        deliveryMode: newDeliveryMode,
        soundPreset: resolvedPreset,
        customAudioUrl: resolvedCustomAudioUrl,
        customIcon: resolvedIcon
      };

      const updated = [...alarms, newAlarm];
      setState((prev) => ({
        ...prev,
        multiDayAlarms: updated
      }));
      showToast(`Created alarm: ${newAlarm.label}`);
    }

    setIsAddModalOpen(false);
    resetForm();
    soundManager.playChime('success');
  };

  return (
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-lg">
      {/* Header */}
      <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--border-subtle)] flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-9 h-9 rounded-xl bg-amber-500/15 text-[var(--accent-amber)] flex items-center justify-center font-bold text-lg shrink-0">
            ⏰
          </div>
          <div className="min-w-0">
            <h3 className="text-sm font-black text-[var(--text-primary)] flex items-center gap-2">
              <span>Flexible Multi-Day Alarms & Reminders</span>
            </h3>
            <p className="text-[11px] text-[var(--text-muted)]">
              Multi-time cadence, custom interval gaps, Hard Lockscreen Alarms & custom audio tones
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={openCreateModal}
          className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold transition-all flex items-center gap-1.5 shadow-xs active:scale-95"
        >
          <Plus className="w-3.5 h-3.5" />
          <span>New Alarm</span>
        </button>
      </div>

      {/* Android Exact Alarm & Overlay Diagnostics Strip */}
      <div className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] space-y-2.5 text-[11px]">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <ShieldAlert
              className={`w-4 h-4 shrink-0 ${
                permStatus.isNative && permStatus.exactAlarmAllowed && permStatus.overlayAllowed
                  ? 'text-[var(--accent-sage)]'
                  : 'text-[var(--accent-amber)]'
              }`}
            />
            <span className="font-bold text-[var(--text-primary)]">
              {permStatus.isNative
                ? permStatus.exactAlarmAllowed && permStatus.overlayAllowed
                  ? 'Native Alarms & Popup Overlay Active'
                  : 'Android Alarm / Popup Permissions Needed'
                : 'Web Browser Foreground Scheduler'}
            </span>
          </div>
          {permStatus.isNative ? (
            <button
              type="button"
              onClick={() => {
                nativeReminderBridge.openAppAlarmSettings();
                nativeReminderBridge.getPermissions().then(setPermStatus).catch(() => {});
              }}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5"
            >
              <Settings className="w-3.5 h-3.5" />
              <span>Alarm Permissions</span>
            </button>
          ) : (
            <span className="text-[10px] font-mono text-[var(--text-muted)]">
              Background lockscreen alarms require Android APK
            </span>
          )}
        </div>

        {permStatus.isNative && (
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5 pt-1 border-t border-[var(--border-subtle)]/60">
            <button
              type="button"
              onClick={() => nativeReminderBridge.requestNotificationPermission()}
              className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-left text-[11px] font-bold transition-all ${
                permStatus.notificationsAllowed
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400'
                  : 'bg-amber-500/10 border-amber-500/40 text-amber-300'
              }`}
            >
              {permStatus.notificationsAllowed ? '✓ Notifications' : 'Enable Notifications'}
            </button>
            <button
              type="button"
              onClick={() => nativeReminderBridge.requestExactAlarmPermission()}
              className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-left text-[11px] font-bold transition-all ${
                permStatus.exactAlarmAllowed
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400'
                  : 'bg-amber-500/10 border-amber-500/40 text-amber-300'
              }`}
            >
              {permStatus.exactAlarmAllowed ? '✓ Exact Alarms' : 'Allow Exact Alarms'}
            </button>
            <button
              type="button"
              onClick={() => nativeReminderBridge.requestOverlayPermission()}
              className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-left text-[11px] font-bold transition-all ${
                permStatus.overlayAllowed
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400'
                  : 'bg-rose-500/15 border-rose-500/40 text-rose-300'
              }`}
            >
              {permStatus.overlayAllowed ? '✓ Display Over Apps' : 'Allow Display Over Apps'}
            </button>
            <button
              type="button"
              onClick={() => nativeReminderBridge.openBatterySettings()}
              className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-left text-[11px] font-bold transition-all ${
                permStatus.ignoringBatteryOptimizations
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400'
                  : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)]'
              }`}
            >
              {permStatus.ignoringBatteryOptimizations ? '✓ Battery Free' : 'Battery Unrestricted'}
            </button>
          </div>
        )}
      </div>

      {/* Alarms List */}
      <div className="space-y-2.5">
        {alarms.map((alarm) => {
          const isHard = alarm.deliveryMode === 'hard' || alarm.deliveryMode === 'intrusive';
          const refKey = alarm.customAudioUrl;
          const assetChecked = refKey && isMediaRef(refKey) ? refKey in resolvedAudioAssets : true;
          const resolvedAsset = refKey && isMediaRef(refKey) ? resolvedAudioAssets[refKey] : undefined;
          const soundInfo = resolveSoundSelection({
            soundPreset: alarm.soundPreset,
            customAudioUrl: alarm.customAudioUrl,
            defaultPreset: isHard ? 'urgent_beacon' : 'zen_bell',
            asset: resolvedAsset,
            assetChecked
          });

          return (
            <div
              key={alarm.id}
              className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-3 flex-wrap sm:flex-nowrap ${
                alarm.enabled
                  ? 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-primary)]'
                  : 'bg-[var(--surface-card)] border-[var(--border-subtle)] opacity-60'
              }`}
            >
              <div className="flex items-center gap-3 min-w-0 flex-1">
                <button
                  type="button"
                  onClick={() => handleToggleAlarm(alarm.id)}
                  aria-label={`${alarm.enabled ? 'Disable' : 'Enable'} alarm ${alarm.label}`}
                  className={`w-11 h-11 rounded-xl flex items-center justify-center border transition-all shrink-0 overflow-hidden ${
                    alarm.enabled
                      ? isHard
                        ? 'bg-rose-500/20 border-rose-500 text-rose-400'
                        : 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--accent-sage)]'
                      : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                  }`}
                >
                  {alarm.customIcon ? (
                    <EntityIcon
                      icon={alarm.customIcon}
                      fallback="⏰"
                      alt={alarm.label}
                      sizeClass="w-11 h-11 rounded-xl object-cover"
                      textClass="text-lg"
                    />
                  ) : (
                    <Bell className="w-4 h-4" />
                  )}
                </button>

                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-1.5 flex-wrap">
                    <span className="text-xs font-bold truncate">{alarm.label}</span>
                    <span
                      className={`px-1.5 py-0.5 rounded text-[9px] font-black uppercase ${
                        isHard
                          ? 'bg-rose-500/20 text-rose-400 border border-rose-500/30'
                          : 'bg-[var(--accent-sage-light)] text-[var(--accent-sage)]'
                      }`}
                    >
                      {isHard ? 'Hard Alarm' : 'Normal'}
                    </span>
                  </div>
                  <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 mt-0.5 text-[10px] text-[var(--text-muted)]">
                    <span className="flex items-center gap-1 font-mono text-[var(--accent-amber)]">
                      <Clock className="w-3 h-3" />
                      {alarm.times.join(' • ')}
                    </span>
                    <span>•</span>
                    <span>
                      {alarm.intervalDays === 1 ? 'Every Day' : `Every ${alarm.intervalDays} Days`}
                    </span>
                    <span>•</span>
                    <span className={soundInfo.kind === 'missing_fallback' ? 'text-amber-500 font-semibold' : ''}>
                      {soundInfo.label}
                    </span>
                    {alarm.targetDate && (
                      <>
                        <span>•</span>
                        <span className="text-rose-400">Until {alarm.targetDate}</span>
                      </>
                    )}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={() => openEditModal(alarm)}
                  className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all"
                  aria-label={`Edit alarm ${alarm.label}`}
                  title="Edit alarm"
                >
                  <Edit3 className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => handleTestAlarmNow(alarm)}
                  className="min-h-[44px] min-w-[44px] p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all"
                  aria-label={`Test alarm ${alarm.label}`}
                  title="Test alarm now"
                >
                  <Play className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => handleToggleAlarm(alarm.id)}
                  aria-pressed={alarm.enabled}
                  className={`min-h-[44px] px-3 rounded-xl text-xs font-bold border transition-all ${
                    alarm.enabled
                      ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white'
                      : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                  }`}
                >
                  {alarm.enabled ? 'On' : 'Off'}
                </button>
                <button
                  type="button"
                  onClick={() => handleDeleteAlarm(alarm.id)}
                  className="min-h-[44px] min-w-[44px] p-2 rounded-xl text-[var(--text-muted)] hover:text-rose-500 flex items-center justify-center transition-all"
                  aria-label={`Delete alarm ${alarm.label}`}
                  title="Delete alarm"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          );
        })}
      </div>

      {/* Add / Edit Alarm Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 overflow-y-auto">
          <form
            onSubmit={handleSaveAlarm}
            className="w-full max-w-md my-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 flex flex-col gap-3.5 shadow-2xl max-h-[90vh] overflow-y-auto"
          >
            <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
              <h4 className="text-sm font-bold text-[var(--text-primary)]">
                {editingAlarmId ? 'Edit Multi-Day Alarm' : 'Configure Multi-Day Alarm Schedule'}
              </h4>
              <button
                type="button"
                aria-label="Close alarm modal"
                onClick={() => {
                  setIsAddModalOpen(false);
                  resetForm();
                }}
                className="min-h-[44px] min-w-[44px] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div>
              <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">Label / Task Name</label>
              <input
                type="text"
                value={newLabel}
                onChange={(e) => setNewLabel(e.target.value)}
                placeholder="e.g. Calisthenics Pushups Session"
                className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-hidden focus:border-[var(--accent-sage)]"
                required
              />
            </div>

            <div>
              <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">
                Alert Times (comma-separated HH:MM)
              </label>
              <input
                type="text"
                value={newTimesStr}
                onChange={(e) => setNewTimesStr(e.target.value)}
                placeholder="07:30, 13:00, 19:30"
                className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-mono text-[var(--text-primary)] outline-hidden focus:border-[var(--accent-sage)]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">Repeat Interval</label>
                <select
                  value={newInterval}
                  onChange={(e) => setNewInterval(parseInt(e.target.value, 10))}
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-hidden"
                >
                  <option value={1}>Every Day (Daily)</option>
                  <option value={2}>Every 2 Days (Alternate)</option>
                  <option value={3}>Every 3 Days</option>
                  <option value={7}>Weekly (Every 7 Days)</option>
                </select>
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">Target Future Date</label>
                <input
                  type="date"
                  value={newTargetDate}
                  onChange={(e) => setNewTargetDate(e.target.value)}
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-hidden"
                />
              </div>
            </div>

            {/* Category & Delivery Mode */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">Category</label>
                <select
                  value={newCategory}
                  onChange={(e) => setNewCategory(e.target.value as any)}
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-hidden"
                >
                  <option value="focus">Focus</option>
                  <option value="fitness">Fitness</option>
                  <option value="health">Health</option>
                  <option value="virtue">Virtue</option>
                  <option value="general">General</option>
                </select>
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase">Delivery Mode</label>
                <div className="grid grid-cols-2 gap-1.5 mt-1">
                  <button
                    type="button"
                    onClick={() => setNewDeliveryMode('normal')}
                    className={`min-h-[44px] py-2 rounded-xl text-xs font-bold border transition-all ${
                      newDeliveryMode === 'normal'
                        ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--text-primary)]'
                        : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                    }`}
                  >
                    Normal
                  </button>
                  <button
                    type="button"
                    onClick={() => setNewDeliveryMode('hard')}
                    className={`min-h-[44px] py-2 rounded-xl text-xs font-bold border transition-all ${
                      newDeliveryMode === 'hard'
                        ? 'bg-rose-500/20 border-rose-500 text-rose-400'
                        : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                    }`}
                  >
                    Hard Alarm
                  </button>
                </div>
              </div>
            </div>

            {/* Icon & Sound Customizer */}
            <CustomMediaPicker
              showIconPicker={true}
              showAudioPicker={true}
              defaultIcon="⏰"
              defaultSoundPreset={newDeliveryMode === 'hard' ? 'urgent_beacon' : 'zen_bell'}
              currentIconUrl={newCustomIcon}
              currentAudioUrl={newCustomAudioUrl}
              onSelectIcon={(url) => setNewCustomIcon(url)}
              onSelectAudio={(url) => {
                setNewCustomAudioUrl(url);
                if (!isCustomAudioRef(url)) {
                  setNewSoundPreset(url || 'zen_bell');
                }
              }}
            />

            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => {
                  setIsAddModalOpen(false);
                  resetForm();
                }}
                className="min-h-[44px] px-4 py-2 rounded-xl text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={!newLabel.trim()}
                className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold disabled:opacity-40"
              >
                {editingAlarmId ? 'Update Alarm' : 'Save Alarm'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
