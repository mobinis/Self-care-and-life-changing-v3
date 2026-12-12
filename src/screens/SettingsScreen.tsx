import React, { useState, useMemo, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import {
  User,
  Shield,
  Palette,
  Bell,
  HardDrive,
  Info,
  Trash2,
  RefreshCw,
  Download,
  Upload,
  AlertTriangle,
  Check,
  ExternalLink,
  BookOpen,
  BatteryLow,
  Target,
  HelpCircle,
  Hourglass,
  Smartphone,
  Waves,
  Activity,
  Clock,
  Repeat,
  Edit3
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { nativeReminderBridge } from '../services/nativeReminderBridge';
import { hashPin } from '../utils/pinSecurity';
import { validateFactoryResetAuth } from '../utils/factoryResetAuth';
import { clearAllVideoProgress } from '../utils/videoProgressStore';
import { createExportPayloadWithMedia, validateBackupPayload } from '../utils/backupRestore';
import { restoreBundledMediaAssets } from '../utils/backupMediaPortability';
import { FrictionReason, FrictionLogEntry } from '../types';
import { DateUtils } from '../utils/dateUtils';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { IsolatedPluginSlotSection } from '../components/plugins/IsolatedPluginSlotSection';
import { AppearanceMediaStudioPanel } from '../components/plugins/AppearanceMediaStudioPanel';

type SettingsTab = 'profile' | 'resilience' | 'appearance' | 'notifications' | 'data' | 'about';

export const SettingsScreen: React.FC = () => {
  const {
    state,
    level,
    rankTitle,
    setActiveTab,
    updatePinConfig,
    showToast,
    mvdModeEnabled,
    toggleMvdMode,
    mvdEssentialTaskIds,
    setMvdEssentialTaskIds,
    frictionLogs,
    updateTimeBlocks,
    dispatch,
    factoryResetData,
    nativePermissions,
    refreshNativePermissions
  } = useApp();

  const [activeSubTab, setActiveSubTab] = useState<SettingsTab>('profile');
  const [nativeReady, setNativeReady] = useState<boolean>(false);

  useEffect(() => {
    nativeReminderBridge
      .getPermissions()
      .then(p => setNativeReady(Boolean(p.isNative && p.exactAlarmAllowed)))
      .catch(() => setNativeReady(false));
  }, [nativePermissions]);

  // Profile Section State
  const [profileAlias, setProfileAlias] = useState<string>(() => {
    return (state as any).userAlias || state.userSettings?.name || 'Personal Profile';
  });
  const [profileBio, setProfileBio] = useState<string>(() => {
    return (state as any).userBio || state.identityCompass?.coreStatement || 'Steady daily practice and realistic recovery.';
  });

  // Data Safeguards & Privacy State
  const [resetConfirmText, setResetConfirmText] = useState('');
  const [resetPinInput, setResetPinInput] = useState('');
  const [showResetConfirmModal, setShowResetConfirmModal] = useState(false);
  const [showClearConfirmModal, setShowClearConfirmModal] = useState(false);
  const [showPinSetupModal, setShowPinSetupModal] = useState(false);
  const [pinSetupInput, setPinSetupInput] = useState('');
  const [importJsonText, setImportJsonText] = useState('');
  const [showImportModal, setShowImportModal] = useState(false);

  // Placeholder cleanup preview
  const placeholderRegex = /\b(test|dummy|placeholder|sample|todo)\b/i;

  const placeholderMatches = useMemo(() => {
    const timeBlocks = (state.timeBlocks || []).filter(t => placeholderRegex.test(t.title));
    const connectedBlocks = (state.connectedTimeBlocks || []).filter(b => placeholderRegex.test(b.title));
    const reminders = (state.advancedReminders || []).filter(r => placeholderRegex.test(r.title));
    const alarms = (state.multiDayAlarms || []).filter(a => placeholderRegex.test(a.label));
    const habits = (state.nodes || []).filter(n => n.p !== '0' && placeholderRegex.test(n.n));

    return {
      timeBlocks,
      connectedBlocks,
      reminders,
      alarms,
      habits,
      totalCount:
        timeBlocks.length + connectedBlocks.length + reminders.length + alarms.length + habits.length
    };
  }, [state.timeBlocks, state.connectedTimeBlocks, state.advancedReminders, state.multiDayAlarms, state.nodes]);

  const handleClearPlaceholders = () => {
    soundManager.playChime('click');
    const { totalCount } = placeholderMatches;

    if (totalCount === 0) {
      showToast('No placeholder or sample items found.');
      return;
    }

    setShowClearConfirmModal(true);
  };

  const confirmClearPlaceholders = () => {
    const { totalCount } = placeholderMatches;
    soundManager.playChime('click');

    const cleanTimeBlocks = (state.timeBlocks || []).filter(t => !placeholderRegex.test(t.title));
    updateTimeBlocks(cleanTimeBlocks);

    const cleanConnected = (state.connectedTimeBlocks || []).filter(b => !placeholderRegex.test(b.title));
    const cleanReminders = (state.advancedReminders || []).filter(r => !placeholderRegex.test(r.title));
    const cleanAlarms = (state.multiDayAlarms || []).filter(a => !placeholderRegex.test(a.label));
    const cleanNodes = (state.nodes || []).filter(n => !(n.p !== '0' && placeholderRegex.test(n.n)));

    dispatch({
      type: 'SYNC_IMPORT_DATA',
      payload: {
        timeBlocks: cleanTimeBlocks,
        connectedTimeBlocks: cleanConnected,
        advancedReminders: cleanReminders,
        multiDayAlarms: cleanAlarms,
        nodes: cleanNodes
      }
    });

    setShowClearConfirmModal(false);
    showToast(`Removed ${totalCount} placeholder items.`);
  };

  const handleFactoryReset = async () => {
    const authResult = await validateFactoryResetAuth({
      confirmText: resetConfirmText,
      pinLockEnabled: Boolean(state.pinLockEnabled),
      inputPin: resetPinInput,
      storedHash: state.pinHash || ''
    });

    if (!authResult.ok) {
      showToast(authResult.error || 'Factory reset cancelled.');
      return;
    }

    soundManager.playChime('urgent');
    setShowResetConfirmModal(false);
    setResetConfirmText('');
    setResetPinInput('');
    clearAllVideoProgress();
    await factoryResetData();
    showToast('App data reset to default state.');
    setActiveTab('today');
  };

  const handleExportJson = async () => {
    soundManager.playChime('click');
    const payload = await createExportPayloadWithMedia(state, (state as any).activeVariantId || 'default');
    const jsonStr = JSON.stringify(payload, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const downloadAnchor = document.createElement('a');
    downloadAnchor.setAttribute('href', url);
    downloadAnchor.setAttribute('download', `bloomquest-backup-v${state.v}-${DateUtils.todayStr()}.json`);
    document.body.appendChild(downloadAnchor);
    downloadAnchor.click();
    downloadAnchor.remove();
    URL.revokeObjectURL(url);
    showToast('Backup exported.');
  };

  const restoreJsonContent = async (rawContent: string) => {
    try {
      const validation = validateBackupPayload(rawContent);
      if (!validation.valid || !validation.parsedState) {
        showToast(`Invalid backup format: ${validation.error || 'Unknown error'}`);
        return;
      }

      if (typeof window !== 'undefined' && window.localStorage) {
        window.localStorage.setItem('bloomquest_pre_import_backup', JSON.stringify(state));
      }

      let nextState = validation.parsedState;
      if (validation.mediaAssets) {
        const restoredMedia = await restoreBundledMediaAssets(nextState, validation.mediaAssets);
        nextState = restoredMedia.state;
      }

      dispatch({
        type: 'SYNC_IMPORT_DATA',
        payload: nextState
      });

      setShowImportModal(false);
      setImportJsonText('');
      soundManager.playChime('success');
      showToast('Backup restored.');
    } catch {
      showToast('JSON parse error. Verify the backup file format.');
    }
  };

  const handleImportJson = async () => {
    await restoreJsonContent(importJsonText);
  };

  const handleImportBackupFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = async (ev) => {
      const content = ev.target?.result;
      if (typeof content === 'string') {
        await restoreJsonContent(content);
      }
    };
    reader.readAsText(file);
    e.target.value = '';
  };

  // Friction logs analytics
  const frictionBreakdown = useMemo(() => {
    const counts: Record<FrictionReason, number> = {
      low_energy: 0,
      lack_of_focus: 0,
      unclear_steps: 0,
      hormonal_shift: 0,
      unexpected_emergency: 0,
      environment_distraction: 0,
      overwhelmed: 0,
      forgot: 0,
      need_more_time: 0,
      muscle_memory_autopilot: 0,
      other: 0
    };

    (frictionLogs || []).forEach((log: FrictionLogEntry) => {
      const reasonKey = log.reason as FrictionReason;
      if (counts[reasonKey] !== undefined) {
        counts[reasonKey]++;
      } else {
        counts.other++;
      }
    });

    return counts;
  }, [frictionLogs]);

  return (
    <div className="space-y-4 pb-12">
      {/* Segmented Navigation Tabs */}
      <div className="grid grid-cols-3 sm:flex sm:flex-wrap items-center gap-1.5 p-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
        {[
          { id: 'profile', label: 'Profile', icon: <User className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> },
          { id: 'resilience', label: 'Resilience', icon: <Shield className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> },
          { id: 'appearance', label: 'Appearance', icon: <Palette className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> },
          { id: 'notifications', label: 'Alarms', icon: <Bell className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> },
          { id: 'data', label: 'Data & Privacy', icon: <HardDrive className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> },
          { id: 'about', label: 'About', icon: <Info className="w-3.5 h-3.5 stroke-[1.75] shrink-0" /> }
        ].map(tab => {
          const isActive = activeSubTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveSubTab(tab.id as SettingsTab);
              }}
              className={`min-h-[44px] flex items-center justify-center gap-1.5 px-2.5 py-2 rounded-lg text-xs font-medium whitespace-nowrap transition-colors ${
                isActive
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {tab.icon}
              <span className="truncate">{tab.label}</span>
            </button>
          );
        })}
      </div>

      {/* SUB-TAB 1: PROFILE */}
      {activeSubTab === 'profile' && (
        <div className="space-y-4">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-4">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center justify-center shrink-0">
                <User className="w-5 h-5 stroke-[1.75]" />
              </div>
              <div>
                <h2 className="text-base font-semibold text-[var(--text)]">{profileAlias}</h2>
                <p className="text-xs text-[var(--text-2)] tabular-nums">
                  Level {level} · {rankTitle} · {state.coins} coins · {state.dailyThreeStreak.cur}d rhythm
                </p>
              </div>
            </div>

            <div className="space-y-3 pt-2 border-t border-[var(--line)]">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)]">Display Name</label>
                <input
                  type="text"
                  value={profileAlias}
                  onChange={e => setProfileAlias(e.target.value)}
                  className="w-full min-h-[44px] mt-1 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)]">Personal Note & Purpose</label>
                <textarea
                  value={profileBio}
                  onChange={e => setProfileBio(e.target.value)}
                  rows={2}
                  className="w-full mt-1 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
                />
              </div>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  const cleanAlias = profileAlias.trim() || 'Personal Profile';
                  const cleanBio = profileBio.trim() || 'Steady daily practice and realistic recovery.';
                  dispatch({
                    type: 'SYNC_IMPORT_DATA',
                    payload: {
                      userAlias: cleanAlias,
                      userBio: cleanBio,
                      userSettings: {
                        ...(state.userSettings || {}),
                        name: cleanAlias
                      },
                      identityCompass: {
                        ...(state.identityCompass || {}),
                        coreStatement: cleanBio
                      }
                    }
                  });
                  showToast('Profile preferences saved.');
                }}
                className="w-full min-h-[44px] py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-colors"
              >
                Save Profile
              </button>
            </div>
          </div>
        </div>
      )}

      {/* SUB-TAB 2: RESILIENCE & FRICTION SYSTEM */}
      {activeSubTab === 'resilience' && (
        <div className="space-y-4">
          {/* MVD Mode Card */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <div className="p-2 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30">
                  <Shield className="w-5 h-5 stroke-[1.75]" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    Minimum Viable Day (MVD Mode)
                  </h3>
                  <p className="text-xs text-[var(--text-2)]">
                    Reduces Today to only your essential minimum practices on low-energy days.
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  toggleMvdMode();
                  showToast(
                    mvdModeEnabled
                      ? 'Full schedule restored.'
                      : 'Minimum Viable Day active. Focus on essentials.'
                  );
                }}
                className={`min-h-[44px] px-3.5 py-2 rounded-lg text-xs font-semibold border transition-colors shrink-0 ${
                  mvdModeEnabled
                    ? 'bg-[var(--ember)] border-[var(--ember)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
                }`}
              >
                {mvdModeEnabled ? 'MVD Active' : 'Enable MVD'}
              </button>
            </div>

            {/* Essential Task Selector */}
            <div className="pt-3 border-t border-[var(--line)] space-y-2">
              <label className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)] block">
                Selected Essential MVD Practices ({mvdEssentialTaskIds.length})
              </label>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-48 overflow-y-auto">
                {state.nodes
                  .filter(n => n.p !== '0')
                  .map(habit => {
                    const isEssential = mvdEssentialTaskIds.includes(habit.id);
                    return (
                      <button
                        key={habit.id}
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          if (isEssential) {
                            setMvdEssentialTaskIds(mvdEssentialTaskIds.filter((id: string) => id !== habit.id));
                          } else {
                            setMvdEssentialTaskIds([...mvdEssentialTaskIds, habit.id]);
                          }
                        }}
                        className={`min-h-[44px] p-2.5 rounded-lg border text-left text-xs font-medium transition-colors flex items-center justify-between gap-2 ${
                          isEssential
                            ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                        }`}
                      >
                        <span className="truncate">{habit.n}</span>
                        {isEssential && <Check className="w-3.5 h-3.5 stroke-[2] text-[var(--ember-text)] shrink-0" />}
                      </button>
                    );
                  })}
              </div>
            </div>
          </div>

          {/* Friction Logs Analytics & History */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Friction Log Patterns
                </h3>
                <p className="text-xs text-[var(--text-2)] tabular-nums">
                  Logged friction causes ({frictionLogs.length} total entries)
                </p>
              </div>
            </div>

            {/* Breakdown Grid */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
              {[
                { label: 'Low Energy', count: frictionBreakdown.low_energy, Icon: BatteryLow },
                { label: 'Lack of Focus', count: frictionBreakdown.lack_of_focus, Icon: Target },
                { label: 'Unclear Steps', count: frictionBreakdown.unclear_steps, Icon: HelpCircle },
                { label: 'Need More Time', count: frictionBreakdown.need_more_time, Icon: Hourglass },
                { label: 'Distracted', count: frictionBreakdown.environment_distraction, Icon: Smartphone },
                { label: 'Overwhelmed', count: frictionBreakdown.overwhelmed, Icon: Waves },
                { label: 'Physical / Body', count: frictionBreakdown.hormonal_shift, Icon: Activity },
                { label: 'Emergency', count: frictionBreakdown.unexpected_emergency, Icon: AlertTriangle },
                { label: 'Missed Cue', count: frictionBreakdown.forgot, Icon: Clock },
                { label: 'Autopilot', count: frictionBreakdown.muscle_memory_autopilot, Icon: Repeat },
                { label: 'Other', count: frictionBreakdown.other, Icon: Edit3 }
              ].map(({ label, count, Icon }) => (
                <div
                  key={label}
                  className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center flex flex-col items-center gap-1"
                >
                  <Icon className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                  <div className="text-sm font-semibold tabular-nums text-[var(--text)]">{count}</div>
                  <div className="text-[11px] text-[var(--text-2)] font-medium truncate max-w-full">{label}</div>
                </div>
              ))}
            </div>

            {/* Recent Logs List (newest logs are stored at index 0) */}
            {frictionLogs.length > 0 && (
              <div className="pt-2 border-t border-[var(--line)] space-y-1.5 max-h-40 overflow-y-auto">
                <div className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Recent Friction Logs
                </div>
                {frictionLogs.slice(0, 5).map((log: FrictionLogEntry) => (
                  <div
                    key={log.id}
                    className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs flex items-center justify-between gap-2"
                  >
                    <div className="min-w-0">
                      <span className="font-semibold text-[var(--text)]">{log.taskTitle || log.taskId}</span>
                      {(log.customNote || log.note) && (
                        <p className="text-[11px] text-[var(--text-2)] truncate">{log.customNote || log.note}</p>
                      )}
                    </div>
                    <span className="text-[11px] px-2 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] font-mono font-medium text-[var(--ember-text)] shrink-0">
                      {log.reason.replace(/_/g, ' ')}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* SUB-TAB 3: APPEARANCE & EXPERIENCE */}
      {activeSubTab === 'appearance' && (
        <div className="space-y-4">
          <ThemePersonalizationManager />
          <AppearanceMediaStudioPanel />
        </div>
      )}

      {/* Phase 6 Tier-3 Error-Isolated Settings Slot */}
      <IsolatedPluginSlotSection slotId="settings.section" />

      {/* SUB-TAB 4: NOTIFICATIONS & NATIVE ALARMS */}
      {activeSubTab === 'notifications' && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <div className="p-2 rounded-lg bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)]">
                <Bell className="w-5 h-5 stroke-[1.75]" />
              </div>
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Android Alarm & Reminder Permissions
                </h3>
                <p className="text-xs text-[var(--text-2)]">
                  Hardware wake locks and lockscreen full-screen alarm alerts on Android.
                </p>
              </div>
            </div>
            <span className={`px-2.5 py-1 rounded-md text-[11px] font-mono font-medium shrink-0 border ${
              nativeReady
                ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--ok)]/40'
                : 'bg-[var(--surface-sunken)] text-[var(--ember-text)] border-[var(--line)]'
            }`}>
              {nativeReady ? 'Native Ready' : 'Web Browser'}
            </span>
          </div>

          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-3">
            <div className="text-xs font-semibold text-[var(--text)]">
              Exact Alarm, Overlay & Lockscreen Permissions
            </div>
            <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
              For alarms to appear over other apps, ring on lockscreen, and survive Doze mode on Android 12–15, enable these permissions:
            </p>

            {nativePermissions?.isNative ? (
              <div className="space-y-2">
                {[
                  {
                    label: 'Display Over Other Apps (Popup Alerts)',
                    granted: Boolean(nativePermissions.overlayAllowed),
                    action: () => nativeReminderBridge.requestOverlayPermission()
                  },
                  {
                    label: 'Alarms & Reminders (Exact Schedule)',
                    granted: Boolean(nativePermissions.exactAlarmAllowed),
                    action: () => nativeReminderBridge.requestExactAlarmPermission()
                  },
                  {
                    label: 'System Notifications',
                    granted: Boolean(nativePermissions.notificationsAllowed),
                    action: () => nativeReminderBridge.requestNotificationPermission()
                  },
                  {
                    label: 'Full-Screen Lockscreen Alerts',
                    granted: Boolean(nativePermissions.fullScreenIntentAllowed),
                    action: () => nativeReminderBridge.requestFullScreenIntentPermission()
                  },
                  {
                    label: 'Battery Optimization Unrestricted',
                    granted: Boolean(nativePermissions.ignoringBatteryOptimizations),
                    action: () => nativeReminderBridge.openBatterySettings()
                  }
                ].map(item => (
                  <div
                    key={item.label}
                    className="flex items-center justify-between gap-2 p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]"
                  >
                    <span className="text-xs font-medium text-[var(--text)]">{item.label}</span>
                    <button
                      type="button"
                      onClick={async () => {
                        soundManager.playChime('click');
                        await item.action();
                        await refreshNativePermissions?.();
                      }}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors shrink-0 ${
                        item.granted
                          ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/40 text-[var(--ok)]'
                          : 'bg-[var(--ember-soft)] border-[var(--ember)]/40 text-[var(--ember-text)]'
                      }`}
                    >
                      {item.granted ? 'Allowed' : 'Grant Permission'}
                    </button>
                  </div>
                ))}
              </div>
            ) : (
              <button
                type="button"
                onClick={async () => {
                  soundManager.playChime('click');
                  const opened = await nativeReminderBridge.openAppAlarmSettings();
                  if (!opened) {
                    showToast('Android system alarm settings are available inside the installed APK.');
                  }
                }}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 transition-colors"
              >
                <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Open Android Alarms & Reminders Settings</span>
              </button>
            )}
          </div>

          <div className="space-y-2 pt-2 border-t border-[var(--line)]">
            <div className="text-xs font-semibold text-[var(--text)]">Configured Alarms Overview</div>
            <div className="text-xs text-[var(--text-2)] tabular-nums">
              {(state.advancedReminders || []).length} scheduled reminders · {(state.multiDayAlarms || []).length} multi-day recurring alarms
            </div>
          </div>
        </div>
      )}

      {/* SUB-TAB 5: DATA SAFEGUARDS & PRIVACY */}
      {activeSubTab === 'data' && (
        <div className="space-y-4">
          {/* Security & PIN Lock */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">PIN Lock Protection</h3>
                <p className="text-xs text-[var(--text-2)]">
                  Protect reflections and practices with a 4-digit PIN
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  if (state.pinLockEnabled) {
                    updatePinConfig(false, '', false, false, false, false);
                    showToast('PIN Lock disabled.');
                  } else {
                    setPinSetupInput('');
                    setShowPinSetupModal(true);
                  }
                }}
                className={`min-h-[44px] px-3.5 py-2 rounded-lg text-xs font-semibold border transition-colors ${
                  state.pinLockEnabled
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {state.pinLockEnabled ? 'Enabled' : 'Disabled'}
              </button>
            </div>
          </div>

          {/* Backup & Export / Import */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <h3 className="text-sm font-semibold text-[var(--text)]">Data Backup & Export</h3>
            <p className="text-xs text-[var(--text-2)] tabular-nums">
              Data is stored locally on your device in Schema v{state.v}.
            </p>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <button
                type="button"
                onClick={handleExportJson}
                className="min-h-[44px] p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left transition-colors"
              >
                <Download className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] mb-1" />
                <div className="text-xs font-semibold text-[var(--text)]">Export JSON Backup</div>
                <div className="text-[11px] text-[var(--text-2)]">Full snapshot of local data</div>
              </button>

              <button
                type="button"
                onClick={() => setShowImportModal(true)}
                className="min-h-[44px] p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left transition-colors"
              >
                <Upload className="w-4 h-4 stroke-[1.75] text-[var(--text)] mb-1" />
                <div className="text-xs font-semibold text-[var(--text)]">Restore Backup</div>
                <div className="text-[11px] text-[var(--text-2)]">Import JSON file or text</div>
              </button>
            </div>
          </div>

          {/* Offline Plugin Studio Entry */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div>
              <h3 className="text-sm font-semibold text-[var(--text)]">Plugins &amp; Visual Builder</h3>
              <p className="text-xs text-[var(--text-2)]">
                Install offline .bloomplugin packages or build declarative add-ons in isolation.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('plugins');
              }}
              className="w-full min-h-[44px] py-2.5 px-4 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)] flex items-center justify-center gap-2 transition-colors"
            >
              <span>Open Plugins &amp; Visual Builder</span>
            </button>
          </div>

          {/* Clean Placeholder Tasks */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Clear Placeholder Tasks
                </h3>
                <p className="text-xs text-[var(--text-2)]">
                  Scans and removes sample, dummy, and test items.
                </p>
              </div>
              <span className="px-2 py-1 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-mono tabular-nums font-medium text-[var(--text-2)] shrink-0">
                {placeholderMatches.totalCount} found
              </span>
            </div>

            <button
              type="button"
              onClick={handleClearPlaceholders}
              className="w-full min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text)] flex items-center justify-center gap-2 transition-colors"
            >
              <Trash2 className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
              <span>Clear Sample & Placeholder Tasks</span>
            </button>
          </div>

          {/* Factory Reset */}
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--danger)]/40 space-y-3">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 stroke-[1.75] text-[var(--danger)]" />
              <h3 className="text-sm font-semibold text-[var(--danger)]">Factory Reset Data</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Permanently erases local state, practices, and time blocks. Saves a pre-reset snapshot first.
            </p>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setResetConfirmText('');
                setResetPinInput('');
                setShowResetConfirmModal(true);
              }}
              className="w-full min-h-[44px] py-2.5 rounded-lg bg-[var(--danger)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-colors flex items-center justify-center gap-2"
            >
              <RefreshCw className="w-4 h-4 stroke-[1.75]" />
              <span>Factory Reset App</span>
            </button>
          </div>
        </div>
      )}

      {/* SUB-TAB 6: ABOUT */}
      {activeSubTab === 'about' && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-4">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center justify-center">
              <BookOpen className="w-5 h-5 stroke-[1.75]" />
            </div>
            <div>
              <h3 className="text-base font-semibold text-[var(--text)]">Cairn</h3>
              <p className="text-xs text-[var(--text-2)] tabular-nums">
                Small stones, steady days. · Version 3.5.0 · Schema v{state.v}
              </p>
            </div>
          </div>

          <p className="text-xs text-[var(--text-2)] leading-relaxed">
            Cairn is an offline-first personal tool for repeatable Life Systems, time blocking, and recovery on difficult days without shame metrics.
          </p>

          <div className="space-y-1.5 pt-2 border-t border-[var(--line)] text-xs text-[var(--text-2)]">
            <div className="flex justify-between">
              <span>Android Alarm Architecture</span>
              <span className="font-mono font-semibold text-[var(--text)]">UX-01 ExactAlarm</span>
            </div>
            <div className="flex justify-between">
              <span>Time Block Storage</span>
              <span className="font-mono font-semibold text-[var(--text)]">UX-02 Schema v{state.v}</span>
            </div>
            <div className="flex justify-between">
              <span>Storage Privacy</span>
              <span className="font-mono font-semibold text-[var(--ok)]">100% On-Device</span>
            </div>
          </div>

          <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-3 flex-wrap">
            <span className="text-xs text-[var(--text-2)]">
              Want to study the Life Systems method offline in isolation?
            </span>
            <a
              href="/life-systems-guide.html"
              target="_blank"
              rel="noopener noreferrer"
              className="min-h-[44px] inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-semibold transition-colors"
            >
              <BookOpen className="w-4 h-4 stroke-[1.75]" />
              <span>Open Life Systems Guide</span>
            </a>
          </div>
        </div>
      )}

      {/* Factory Reset Modal */}
      {showResetConfirmModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
          <div className="w-full max-w-sm rounded-xl bg-[var(--surface-raised)] border border-[var(--danger)]/50 p-5 space-y-4">
            <div className="flex items-center gap-2 text-[var(--danger)]">
              <AlertTriangle className="w-5 h-5 stroke-[1.75]" />
              <h3 className="text-base font-semibold">Confirm Factory Reset</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              This will completely erase all tasks, practices, and history. Type <strong className="text-[var(--text)]">RESET</strong> below to confirm:
            </p>
            <input
              type="text"
              value={resetConfirmText}
              onChange={e => setResetConfirmText(e.target.value)}
              placeholder="Type RESET"
              className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] font-mono text-center uppercase focus:outline-hidden focus:border-[var(--danger)]"
            />

            {state.pinLockEnabled && (
              <div className="space-y-1">
                <label className="text-[11px] font-medium text-[var(--text-2)]">Enter your 4-digit PIN</label>
                <input
                  type="password"
                  maxLength={4}
                  value={resetPinInput}
                  onChange={e => setResetPinInput(e.target.value)}
                  placeholder="PIN"
                  className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-center font-mono text-[var(--text)] focus:outline-hidden focus:border-[var(--danger)]"
                />
              </div>
            )}

            <div className="flex items-center gap-2 pt-2">
              <button
                type="button"
                onClick={() => {
                  setResetConfirmText('');
                  setResetPinInput('');
                  setShowResetConfirmModal(false);
                }}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleFactoryReset}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--danger)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold"
              >
                Erase Data
              </button>
            </div>
          </div>
        </div>
      )}

      {/* JSON Import Modal (Bottom sheet on phone) */}
      {showImportModal && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/70">
          <div className="w-full max-w-md rounded-t-xl sm:rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 space-y-4 max-h-[88vh] overflow-y-auto">
            <div className="w-10 h-1 bg-[var(--line)] rounded-full mx-auto sm:hidden" />
            <h3 className="text-base font-semibold text-[var(--text)]">Restore JSON Backup</h3>
            <p className="text-xs text-[var(--text-2)]">
              Choose a saved backup file from your device or paste the JSON text below. A pre-restore snapshot is saved first.
            </p>
            <label className="min-h-[44px] w-full px-4 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line-strong)] text-xs font-semibold text-[var(--text)] flex items-center justify-center gap-2 cursor-pointer">
              <Upload className="w-4 h-4 stroke-[1.75]" />
              <span>Choose Backup JSON File</span>
              <input
                type="file"
                accept=".json,application/json"
                onChange={handleImportBackupFile}
                className="hidden"
              />
            </label>
            <textarea
              value={importJsonText}
              onChange={e => setImportJsonText(e.target.value)}
              rows={5}
              placeholder="Or paste exported JSON here..."
              className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
            />
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowImportModal(false)}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleImportJson}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Validate & Restore
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Clear Placeholder Tasks Confirmation Modal */}
      {showClearConfirmModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
          <div className="w-full max-w-sm rounded-xl bg-[var(--surface-raised)] border border-[var(--line-strong)] p-5 space-y-4">
            <div className="flex items-center gap-2 text-[var(--ember-text)]">
              <Trash2 className="w-5 h-5 stroke-[1.75]" />
              <h3 className="text-base font-semibold">Clear Placeholder Items?</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Found <strong className="text-[var(--text)] tabular-nums">{placeholderMatches.totalCount}</strong> sample or placeholder items. Remove them now?
            </p>
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowClearConfirmModal(false)}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={confirmClearPlaceholders}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Remove Placeholders
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 4-Digit PIN Setup Modal */}
      {showPinSetupModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70">
          <div className="w-full max-w-sm rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 space-y-4">
            <h3 className="text-base font-semibold text-[var(--text)]">Enable 4-Digit PIN Lock</h3>
            <p className="text-xs text-[var(--text-2)]">
              Enter a 4-digit numeric PIN to protect your reflections, urges, and app launch.
            </p>
            <input
              type="password"
              inputMode="numeric"
              maxLength={4}
              value={pinSetupInput}
              onChange={e => setPinSetupInput(e.target.value.replace(/\D/g, '').slice(0, 4))}
              placeholder="4 digits (e.g. 1234)"
              className="w-full min-h-[44px] px-3 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-center font-mono tracking-widest text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
            />
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => {
                  setShowPinSetupModal(false);
                  setPinSetupInput('');
                }}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={async () => {
                  if (/^\d{4}$/.test(pinSetupInput)) {
                    const hashed = await hashPin(pinSetupInput);
                    updatePinConfig(true, hashed, true, true, true, false);
                    setShowPinSetupModal(false);
                    setPinSetupInput('');
                    soundManager.playChime('success');
                    showToast('PIN Lock enabled.');
                  } else {
                    showToast('PIN must be exactly 4 digits.');
                  }
                }}
                className="flex-1 min-h-[44px] py-2.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Save PIN
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
