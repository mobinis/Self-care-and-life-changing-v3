import React, { useState, useMemo, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import {
  User,
  Shield,
  Palette,
  Bell,
  HardDrive,
  Info,
  ChevronLeft,
  Trash2,
  RefreshCw,
  Download,
  Upload,
  AlertTriangle,
  Check,
  ExternalLink
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { nativeReminderBridge } from '../services/nativeReminderBridge';
import { verifyPin, hashPin } from '../utils/pinSecurity';
import { createExportPayloadWithMedia, validateBackupPayload } from '../utils/backupRestore';
import { restoreBundledMediaAssets } from '../utils/backupMediaPortability';
import { FrictionReason, FrictionLogEntry } from '../types';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';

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
    return (state as any).userAlias || state.userSettings?.name || 'Sanctuary Seeker';
  });
  const [profileBio, setProfileBio] = useState<string>(() => {
    return (state as any).userBio || state.identityCompass?.coreStatement || 'Pursuing intentional equilibrium and micro-wins.';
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
      showToast('✨ No placeholder or sample items found in your sanctuary.');
      return;
    }

    setShowClearConfirmModal(true);
  };

  const confirmClearPlaceholders = () => {
    const { totalCount } = placeholderMatches;
    soundManager.playChime('click');

    // 1. Filter timeBlocks
    const cleanTimeBlocks = (state.timeBlocks || []).filter(t => !placeholderRegex.test(t.title));
    updateTimeBlocks(cleanTimeBlocks);

    // 2. Filter connectedTimeBlocks
    const cleanConnected = (state.connectedTimeBlocks || []).filter(b => !placeholderRegex.test(b.title));

    // 3. Filter advanced reminders
    const cleanReminders = (state.advancedReminders || []).filter(r => !placeholderRegex.test(r.title));

    // 4. Filter multiDayAlarms
    const cleanAlarms = (state.multiDayAlarms || []).filter(a => !placeholderRegex.test(a.label));

    // 5. Filter dummy habit nodes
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
    showToast(`🧹 Successfully cleared ${totalCount} placeholder tasks & dummy items.`);
  };

  const handleFactoryReset = async () => {
    if (resetConfirmText.trim().toUpperCase() !== 'RESET') {
      showToast('⚠️ Type "RESET" in all capital letters to confirm.');
      return;
    }

    if (state.pinLockEnabled) {
      const isPinValid = verifyPin(resetPinInput, state.pinHash || '');
      if (!isPinValid) {
        showToast('❌ Incorrect PIN. Factory reset cancelled.');
        return;
      }
    }

    soundManager.playChime('urgent');
    setShowResetConfirmModal(false);
    await factoryResetData();
    showToast('🔄 Sanctuary reset to pristine state. Welcome to your fresh start.');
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
    downloadAnchor.setAttribute('download', `bloomquest-backup-v${state.v}-${new Date().toISOString().split('T')[0]}.json`);
    document.body.appendChild(downloadAnchor);
    downloadAnchor.click();
    downloadAnchor.remove();
    URL.revokeObjectURL(url);
    showToast('📥 Backup exported successfully.');
  };

  const restoreJsonContent = async (rawContent: string) => {
    try {
      const validation = validateBackupPayload(rawContent);
      if (!validation.valid || !validation.parsedState) {
        showToast(`❌ Invalid backup format: ${validation.error || 'Unknown error'}`);
        return;
      }

      // Pre-import backup snapshot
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
      showToast('✅ Sanctuary restored from backup.');
    } catch {
      showToast('❌ JSON parse error. Please verify the backup file format.');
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
    <div className="space-y-4 animate-fade-in pb-12">
      {/* Segmented Navigation Tabs (All 6 tabs visible without horizontal clipping) */}
      <div className="grid grid-cols-3 sm:flex sm:flex-wrap items-center gap-1.5 p-1.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
        {[
          { id: 'profile', label: 'Profile', icon: <User className="w-3.5 h-3.5 shrink-0" /> },
          { id: 'resilience', label: 'Resilience', icon: <Shield className="w-3.5 h-3.5 shrink-0" /> },
          { id: 'appearance', label: 'Appearance', icon: <Palette className="w-3.5 h-3.5 shrink-0" /> },
          { id: 'notifications', label: 'Alarms', icon: <Bell className="w-3.5 h-3.5 shrink-0" /> },
          { id: 'data', label: 'Data & Privacy', icon: <HardDrive className="w-3.5 h-3.5 shrink-0" /> },
          { id: 'about', label: 'About', icon: <Info className="w-3.5 h-3.5 shrink-0" /> }
        ].map(tab => {
          const isActive = activeSubTab === tab.id;
          return (
            <button
              key={tab.id}
              onClick={() => {
                soundManager.playChime('click');
                setActiveSubTab(tab.id as SettingsTab);
              }}
              className={`flex items-center justify-center gap-1.5 px-2.5 py-2 rounded-xl text-[11px] sm:text-xs font-bold whitespace-nowrap transition-all active:scale-95 ${
                isActive
                  ? 'bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/30 shadow-xs'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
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
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-4">
            <div className="flex items-center gap-3">
              <div className="w-14 h-14 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/30 flex items-center justify-center text-2xl font-black shadow-xs">
                🪷
              </div>
              <div>
                <h2 className="text-base font-black text-[var(--text-primary)]">{profileAlias}</h2>
                <p className="text-xs text-[var(--text-muted)]">
                  Level {level} • {rankTitle} • {state.coins} Carrot Coins • {state.dailyThreeStreak.cur}d Streak
                </p>
              </div>
            </div>

            <div className="space-y-3 pt-2 border-t border-[var(--border-subtle)]">
              <div>
                <label className="text-xs font-bold text-[var(--text-muted)]">Sanctuary Alias</label>
                <input
                  type="text"
                  value={profileAlias}
                  onChange={e => setProfileAlias(e.target.value)}
                  className="w-full mt-1 px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-amber)]"
                />
              </div>

              <div>
                <label className="text-xs font-bold text-[var(--text-muted)]">Bio & Sanctuary Vision</label>
                <textarea
                  value={profileBio}
                  onChange={e => setProfileBio(e.target.value)}
                  rows={2}
                  className="w-full mt-1 px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-amber)]"
                />
              </div>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  const cleanAlias = profileAlias.trim() || 'Sanctuary Seeker';
                  const cleanBio = profileBio.trim() || 'Pursuing intentional equilibrium and micro-wins.';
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
                  showToast('✨ Profile preferences saved.');
                }}
                className="w-full py-2.5 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-black shadow-xs active:scale-98 transition-all"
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
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <div className="p-2 rounded-xl bg-amber-500/15 text-amber-500 border border-amber-500/25">
                  <Shield className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    Minimum Viable Day (MVD Mode)
                  </h3>
                  <p className="text-xs text-[var(--text-muted)]">
                    Collapses Today view to only your non-negotiable micro-wins on low-energy days.
                  </p>
                </div>
              </div>
              <button
                onClick={() => {
                  toggleMvdMode();
                  showToast(
                    mvdModeEnabled
                      ? '🌿 Full schedule restored.'
                      : '🛡️ Minimum Viable Day active. Focus on core essentials.'
                  );
                }}
                className={`px-3 py-1.5 rounded-xl text-xs font-black transition-all active:scale-95 ${
                  mvdModeEnabled
                    ? 'bg-amber-500 text-white shadow-xs'
                    : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)]'
                }`}
              >
                {mvdModeEnabled ? 'MVD Active' : 'Enable MVD'}
              </button>
            </div>

            {/* Essential Task Selector */}
            <div className="pt-3 border-t border-[var(--border-subtle)] space-y-2">
              <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
                Selected Essential MVD Habits ({mvdEssentialTaskIds.length})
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
                        className={`p-2 rounded-xl border text-left text-xs font-bold transition-all flex items-center justify-between ${
                          isEssential
                            ? 'bg-[var(--accent-amber-light)] border-[var(--accent-amber)] text-[var(--text-primary)]'
                            : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                        }`}
                      >
                        <span className="truncate">{habit.n}</span>
                        {isEssential && <Check className="w-3.5 h-3.5 text-[var(--accent-amber)] shrink-0" />}
                      </button>
                    );
                  })}
              </div>
            </div>
          </div>

          {/* Friction Logs Analytics & History */}
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">
                  Friction Calibration Data
                </h3>
                <p className="text-xs text-[var(--text-muted)]">
                  Logged resistance patterns ({frictionLogs.length} total entries)
                </p>
              </div>
            </div>

            {/* Breakdown Grid */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
              {[
                { label: 'Low Energy', count: frictionBreakdown.low_energy, emoji: '🔋' },
                { label: 'Lack of Focus', count: frictionBreakdown.lack_of_focus, emoji: '🎯' },
                { label: 'Unclear Steps', count: frictionBreakdown.unclear_steps, emoji: '❓' },
                { label: 'Need More Time', count: frictionBreakdown.need_more_time, emoji: '⏳' },
                { label: 'Distracted', count: frictionBreakdown.environment_distraction, emoji: '📱' },
                { label: 'Overwhelmed', count: frictionBreakdown.overwhelmed, emoji: '🌊' },
                { label: 'Hormonal/Body', count: frictionBreakdown.hormonal_shift, emoji: '🌙' },
                { label: 'Emergency', count: frictionBreakdown.unexpected_emergency, emoji: '🚨' },
                { label: 'Forgot', count: frictionBreakdown.forgot, emoji: '💭' },
                { label: 'Autopilot', count: frictionBreakdown.muscle_memory_autopilot, emoji: '🔄' },
                { label: 'Other', count: frictionBreakdown.other, emoji: '✏️' }
              ].map(item => (
                <div
                  key={item.label}
                  className="p-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-center"
                >
                  <div className="text-base">{item.emoji}</div>
                  <div className="text-sm font-black text-[var(--text-primary)]">{item.count}</div>
                  <div className="text-[10px] text-[var(--text-muted)] font-medium truncate">{item.label}</div>
                </div>
              ))}
            </div>

            {/* Recent Logs List (newest logs are stored at index 0) */}
            {frictionLogs.length > 0 && (
              <div className="pt-2 border-t border-[var(--border-subtle)] space-y-1.5 max-h-40 overflow-y-auto">
                <div className="text-[10px] font-black uppercase tracking-wider text-[var(--text-muted)]">
                  Recent Friction Observations
                </div>
                {frictionLogs.slice(0, 5).map((log: FrictionLogEntry) => (
                  <div
                    key={log.id}
                    className="p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs flex items-center justify-between gap-2"
                  >
                    <div className="min-w-0">
                      <span className="font-bold text-[var(--text-primary)]">{log.taskTitle || log.taskId}</span>
                      {(log.customNote || log.note) && (
                        <p className="text-[10px] text-[var(--text-muted)] truncate">{log.customNote || log.note}</p>
                      )}
                    </div>
                    <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--surface-card)] border border-[var(--border-subtle)] font-mono font-bold text-[var(--accent-amber)] shrink-0">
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
        <ThemePersonalizationManager />
      )}

      {/* SUB-TAB 4: NOTIFICATIONS & NATIVE ALARMS */}
      {activeSubTab === 'notifications' && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <div className="p-2 rounded-xl bg-rose-500/15 text-rose-500 border border-rose-500/25">
                <Bell className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">
                  UX-01 Native Android Alarm Bridge
                </h3>
                <p className="text-xs text-[var(--text-muted)]">
                  Hardware-level wake locks & lockscreen dismissable full-screen alarm intents.
                </p>
              </div>
            </div>
            <span className={`px-2 py-1 rounded-lg text-[10px] font-mono font-bold shrink-0 ${
              nativeReady
                ? 'bg-emerald-500/20 text-emerald-400 border border-emerald-500/30'
                : 'bg-amber-500/20 text-amber-400 border border-amber-500/30'
            }`}>
              {nativeReady ? '⚡ Native Ready' : '🌐 Web Fallback'}
            </span>
          </div>

          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] space-y-3">
            <div className="text-xs font-bold text-[var(--text-primary)]">
              Android Exact Alarm, Overlay Popup & Lockscreen Permissions
            </div>
            <p className="text-[11px] text-[var(--text-muted)] leading-relaxed">
              For alarms to pop up over other open apps, ring on lockscreen, and survive Doze mode on Android 12–15, enable these permissions:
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
                    className="flex items-center justify-between gap-2 p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)]"
                  >
                    <span className="text-[11px] font-bold text-[var(--text-primary)]">{item.label}</span>
                    <button
                      type="button"
                      onClick={async () => {
                        soundManager.playChime('click');
                        await item.action();
                        await refreshNativePermissions?.();
                      }}
                      className={`px-2.5 py-1 rounded-lg text-[10px] font-bold border transition-all shrink-0 ${
                        item.granted
                          ? 'bg-emerald-500/15 border-emerald-500/35 text-emerald-400'
                          : 'bg-amber-500/15 border-amber-500/40 text-amber-300'
                      }`}
                    >
                      {item.granted ? '✓ Allowed' : 'Grant →'}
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
                className="px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5 active:scale-95 transition-all"
              >
                <ExternalLink className="w-3.5 h-3.5" />
                <span>Open Android Alarms & Reminders Settings</span>
              </button>
            )}
          </div>

          <div className="space-y-2 pt-2 border-t border-[var(--border-subtle)]">
            <div className="text-xs font-bold text-[var(--text-primary)]">Configured Alarms Overview</div>
            <div className="text-[11px] text-[var(--text-muted)]">
              {(state.advancedReminders || []).length} scheduled reminders • {(state.multiDayAlarms || []).length} multi-day recurring alarms
            </div>
          </div>
        </div>
      )}

      {/* SUB-TAB 5: DATA SAFEGUARDS & PRIVACY */}
      {activeSubTab === 'data' && (
        <div className="space-y-4">
          {/* Security & PIN Lock */}
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">PIN Lock Protection</h3>
                <p className="text-xs text-[var(--text-muted)]">
                  Protect your reflections and habits with a 4-digit PIN
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  if (state.pinLockEnabled) {
                    updatePinConfig(false, '', false, false, false, false);
                    showToast('🔓 PIN Lock disabled.');
                  } else {
                    setPinSetupInput('');
                    setShowPinSetupModal(true);
                  }
                }}
                className={`px-3 py-1.5 rounded-xl text-xs font-black transition-all ${
                  state.pinLockEnabled
                    ? 'bg-[var(--accent-amber)] text-white'
                    : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)]'
                }`}
              >
                {state.pinLockEnabled ? 'Enabled' : 'Disabled'}
              </button>
            </div>
          </div>

          {/* Backup & Export / Import */}
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-3">
            <h3 className="text-sm font-black text-[var(--text-primary)]">Data Backup & Export</h3>
            <p className="text-xs text-[var(--text-muted)]">
              Your data is stored 100% locally on your device in Schema v{state.v}.
            </p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={handleExportJson}
                className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-left transition-all active:scale-98"
              >
                <Download className="w-4 h-4 text-[var(--accent-amber)] mb-1" />
                <div className="text-xs font-bold text-[var(--text-primary)]">Export JSON Backup</div>
                <div className="text-[10px] text-[var(--text-muted)]">Full snapshot of your sanctuary</div>
              </button>

              <button
                type="button"
                onClick={() => setShowImportModal(true)}
                className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all active:scale-98"
              >
                <Upload className="w-4 h-4 text-[var(--accent-sage)] mb-1" />
                <div className="text-xs font-bold text-[var(--text-primary)]">Restore Backup</div>
                <div className="text-[10px] text-[var(--text-muted)]">Paste JSON payload to restore</div>
              </button>
            </div>
          </div>

          {/* Clean Placeholder Tasks */}
          <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">
                  Clear Placeholder Tasks
                </h3>
                <p className="text-xs text-[var(--text-muted)]">
                  Scans and removes sample, dummy, and test tasks created during initial setup.
                </p>
              </div>
              <span className="px-2 py-1 rounded-lg bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[10px] font-mono font-bold text-[var(--text-muted)] shrink-0">
                {placeholderMatches.totalCount} found
              </span>
            </div>

            <button
              type="button"
              onClick={handleClearPlaceholders}
              className="w-full py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-amber-500/50 text-xs font-bold text-[var(--text-primary)] flex items-center justify-center gap-2 active:scale-98 transition-all"
            >
              <Trash2 className="w-4 h-4 text-amber-500" />
              <span>Clear Sample & Placeholder Tasks</span>
            </button>
          </div>

          {/* Factory Reset */}
          <div className="p-4 rounded-3xl bg-rose-500/5 border border-rose-500/25 space-y-3">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-rose-500" />
              <h3 className="text-sm font-black text-rose-500">Factory Reset Sanctuary</h3>
            </div>
            <p className="text-xs text-[var(--text-muted)]">
              Permanently wipes all local state, habits, and time blocks. Creates a safe pre-reset backup before clearing.
            </p>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setShowResetConfirmModal(true);
              }}
              className="w-full py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-black shadow-xs active:scale-98 transition-all flex items-center justify-center gap-2"
            >
              <RefreshCw className="w-4 h-4" />
              <span>Factory Reset App</span>
            </button>
          </div>
        </div>
      )}

      {/* SUB-TAB 6: ABOUT */}
      {activeSubTab === 'about' && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] space-y-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25 flex items-center justify-center text-xl font-black">
              🪷
            </div>
            <div>
              <h3 className="text-base font-black text-[var(--text-primary)]">BloomQuest</h3>
              <p className="text-xs text-[var(--text-muted)]">
                Version 3.4.0 • Schema v{state.v} • Production Build
              </p>
            </div>
          </div>

          <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
            BloomQuest is an offline-first personal sanctuary designed for self-compassion, intentional equilibrium, and resilient habit formation. Built with Capacitor native bridges and zero shame metrics.
          </p>

          <div className="space-y-1.5 pt-2 border-t border-[var(--border-subtle)] text-[11px] text-[var(--text-muted)]">
            <div className="flex justify-between">
              <span>Android Alarm Architecture</span>
              <span className="font-mono font-bold text-[var(--accent-sage)]">UX-01 ExactAlarm</span>
            </div>
            <div className="flex justify-between">
              <span>Time Block Storage</span>
              <span className="font-mono font-bold text-[var(--accent-amber)]">UX-02 Schema v22</span>
            </div>
            <div className="flex justify-between">
              <span>Privacy Guarantee</span>
              <span className="font-mono font-bold text-[var(--accent-sage)]">100% On-Device</span>
            </div>
          </div>

          <div className="pt-2 border-t border-[var(--border-subtle)] flex items-center justify-between gap-3 flex-wrap">
            <span className="text-xs text-[var(--text-secondary)]">
              Want to study the Life Systems method offline in isolation?
            </span>
            <a
              href="/life-systems-guide.html"
              target="_blank"
              rel="noopener noreferrer"
              className="min-h-[44px] inline-flex items-center justify-center gap-2 px-4 py-2 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 text-xs font-bold hover:opacity-90 transition-all"
            >
              <span>📘 Open Life Systems Guide</span>
            </a>
          </div>
        </div>
      )}

      {/* Factory Reset Modal */}
      {showResetConfirmModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-card)] border border-rose-500/40 p-5 space-y-4 shadow-2xl">
            <div className="flex items-center gap-2 text-rose-500">
              <AlertTriangle className="w-5 h-5" />
              <h3 className="text-base font-black">Confirm Factory Reset</h3>
            </div>
            <p className="text-xs text-[var(--text-muted)]">
              This will completely erase all tasks, habits, and progress. To confirm, type <strong className="text-[var(--text-primary)]">RESET</strong> below:
            </p>
            <input
              type="text"
              value={resetConfirmText}
              onChange={e => setResetConfirmText(e.target.value)}
              placeholder="Type RESET"
              className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-mono text-center uppercase focus:outline-hidden focus:border-rose-500"
            />

            {state.pinLockEnabled && (
              <div className="space-y-1">
                <label className="text-[10px] font-bold text-[var(--text-muted)]">Enter your 4-digit PIN</label>
                <input
                  type="password"
                  maxLength={4}
                  value={resetPinInput}
                  onChange={e => setResetPinInput(e.target.value)}
                  placeholder="PIN"
                  className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-center font-mono focus:outline-hidden focus:border-rose-500"
                />
              </div>
            )}

            <div className="flex items-center gap-2 pt-2">
              <button
                type="button"
                onClick={() => setShowResetConfirmModal(false)}
                className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleFactoryReset}
                className="flex-1 py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-black"
              >
                Wipe Sanctuary
              </button>
            </div>
          </div>
        </div>
      )}

      {/* JSON Import Modal (Bottom sheet on phone) */}
      {showImportModal && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/70 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-md rounded-t-3xl sm:rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 space-y-4 shadow-2xl max-h-[88vh] overflow-y-auto">
            <div className="w-10 h-1 bg-[var(--border-subtle)] rounded-full mx-auto sm:hidden" />
            <h3 className="text-base font-black text-[var(--text-primary)]">Restore JSON Backup</h3>
            <p className="text-xs text-[var(--text-muted)]">
              Choose a saved backup file from your device or paste the JSON text below. A pre-restore snapshot is saved first.
            </p>
            <label className="min-h-[44px] w-full px-4 py-2.5 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/40 text-xs font-bold text-[var(--accent-sage)] flex items-center justify-center gap-2 cursor-pointer">
              <Upload className="w-4 h-4" />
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
              className="w-full p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-mono text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-sage)]"
            />
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowImportModal(false)}
                className="flex-1 min-h-[44px] py-2.5 rounded-xl bg-[var(--surface-card-warm)] text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleImportJson}
                className="flex-1 min-h-[44px] py-2.5 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-black shadow-xs"
              >
                Validate & Restore
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Clear Placeholder Tasks Confirmation Modal */}
      {showClearConfirmModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-card)] border border-amber-500/40 p-5 space-y-4 shadow-2xl">
            <div className="flex items-center gap-2 text-amber-500">
              <Trash2 className="w-5 h-5" />
              <h3 className="text-base font-black">Clear Placeholder Items?</h3>
            </div>
            <p className="text-xs text-[var(--text-muted)]">
              Found <strong className="text-[var(--text-primary)]">{placeholderMatches.totalCount}</strong> sample or placeholder items. Remove them from your sanctuary now?
            </p>
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowClearConfirmModal(false)}
                className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={confirmClearPlaceholders}
                className="flex-1 py-2.5 rounded-xl bg-amber-500 text-white text-xs font-black shadow-xs"
              >
                Remove Placeholders
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 4-Digit PIN Setup Modal */}
      {showPinSetupModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-card)] border border-[var(--accent-amber)]/40 p-5 space-y-4 shadow-2xl">
            <h3 className="text-base font-black text-[var(--text-primary)]">Enable 4-Digit PIN Lock</h3>
            <p className="text-xs text-[var(--text-muted)]">
              Enter a 4-digit numeric PIN to protect your reflections, urges, and app launch.
            </p>
            <input
              type="password"
              inputMode="numeric"
              maxLength={4}
              value={pinSetupInput}
              onChange={e => setPinSetupInput(e.target.value.replace(/\D/g, '').slice(0, 4))}
              placeholder="4 digits (e.g. 1234)"
              className="w-full px-3 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm text-center font-mono tracking-widest text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-amber)]"
            />
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => {
                  setShowPinSetupModal(false);
                  setPinSetupInput('');
                }}
                className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] text-xs font-bold text-[var(--text-muted)]"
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
                    showToast('🔒 PIN Lock enabled successfully.');
                  } else {
                    showToast('⚠️ PIN must be exactly 4 digits.');
                  }
                }}
                className="flex-1 py-2.5 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-black shadow-xs"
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
