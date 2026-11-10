import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import {
  Settings,
  User,
  ShieldAlert,
  Palette,
  Bell,
  Trash2,
  RotateCcw,
  CheckCircle2,
  AlertTriangle,
  Sparkles,
  Smartphone,
  ShieldCheck,
  Zap,
  Info,
  ChevronRight,
  Database,
  Moon,
  Sun
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { openAlarmSettings } from '../services/NativeAlarmBridge';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { DataSafeguardsHub } from '../components/settings/DataSafeguardsHub';
import { createInitialState } from '../data/seedData';

type SettingsTab = 'general' | 'resilience' | 'appearance' | 'notifications' | 'safeguards';

export const SettingsScreen: React.FC = () => {
  const {
    state,
    setState,
    mvdModeEnabled,
    toggleMvdMode,
    toggleTheme,
    updateAdaptiveReminderSettings,
    showToast,
    setActiveTab,
    setIsReminderModalOpen
  } = useApp();

  const [activeTab, setActiveSettingsTab] = useState<SettingsTab>('general');

  // Profile Form State
  const [userName, setUserName] = useState<string>(() => state.userSettings?.name || 'Sanctuary Explorer');
  const [identityStatement, setIdentityStatement] = useState<string>(() => state.identityCompass?.coreStatement || 'I build disciplined, mindful momentum one small win at a time.');
  const [sprintGoal, setSprintGoal] = useState<string>(() => state.sprintGoal?.title || '90-Day Mindful Health & Consistency Sprint');

  // Confirmation Modals State
  const [isClearPlaceholdersOpen, setIsClearPlaceholdersOpen] = useState(false);
  const [isFactoryResetOpen, setIsFactoryResetOpen] = useState(false);
  const [factoryResetConfirmText, setFactoryResetConfirmText] = useState('');

  // Handle Save Profile
  const handleSaveProfile = (e: React.FormEvent) => {
    e.preventDefault();
    soundManager.playChime('success');
    setState(prev => ({
      ...prev,
      userSettings: {
        ...prev.userSettings,
        name: userName.trim()
      },
      identityCompass: {
        ...prev.identityCompass,
        coreStatement: identityStatement.trim()
      },
      sprintGoal: {
        ...prev.sprintGoal,
        title: sprintGoal.trim()
      }
    }));
    showToast('✨ Profile & Identity statements saved');
  };

  // Toggle task in MVD essential list
  const toggleMvdTask = (taskId: string) => {
    soundManager.playChime('click');
    setState(prev => {
      const current = prev.mvdEssentialTaskIds || [];
      const next = current.includes(taskId)
        ? current.filter(id => id !== taskId)
        : [...current, taskId];
      return {
        ...prev,
        mvdEssentialTaskIds: next
      };
    });
  };

  // Clear Placeholder & Demo Tasks (Keep user created progress & habits)
  const handleClearPlaceholderTasks = () => {
    soundManager.playChime('trash');
    setState(prev => {
      // Filter out demo time blocks (IDs with seed or demo tags)
      const cleanedBlocks = (prev.timeBlocks || []).filter(
        tb => !tb.id.startsWith('demo_') && !tb.id.startsWith('seed_')
      );
      return {
        ...prev,
        timeBlocks: cleanedBlocks
      };
    });
    setIsClearPlaceholdersOpen(false);
    showToast('🧹 Cleaned placeholder & demo tasks from time blocking');
  };

  // Safe Factory Reset with Pre-Reset Snapshot Backup
  const handleFactoryReset = () => {
    if (factoryResetConfirmText.trim().toUpperCase() !== 'RESET') {
      showToast('⚠️ Type "RESET" in capital letters to confirm');
      return;
    }

    try {
      // 1. Create emergency pre-reset snapshot in localStorage
      const backupSnapshot = {
        timestamp: Date.now(),
        reason: 'pre_factory_reset_safety_snapshot',
        stateBackup: state
      };
      localStorage.setItem('bloomquest_pre_factory_reset_backup', JSON.stringify(backupSnapshot));
    } catch (e) {
      console.warn('Could not store pre-reset backup in localStorage', e);
    }

    soundManager.playChime('success');
    const freshState = createInitialState();
    setState(freshState);
    setIsFactoryResetOpen(false);
    setFactoryResetConfirmText('');
    showToast('🔄 Sanctuary reset to fresh factory state. Safety snapshot saved.');
    setActiveTab('today');
  };

  const adaptiveSettings = state.adaptiveReminderSettings || {
    enabled: true,
    defaultDeliveryMode: 'normal',
    allowHardAlarms: true,
    quietHoursStart: '22:30',
    quietHoursEnd: '07:00'
  };

  // Available habits and time blocks for MVD selection
  const candidateMvdTasks = [
    ...state.nodes.filter(n => n.p !== '0').map(h => ({ id: h.id, title: h.t, type: 'habit' })),
    ...(state.timeBlocks || []).map(tb => ({ id: tb.id, title: tb.title, type: 'block' }))
  ];
  // Deduplicate by id
  const uniqueMvdCandidates = Array.from(new Map(candidateMvdTasks.map(c => [c.id, c])).values());

  return (
    <div className="flex flex-col gap-5 pb-10">
      {/* Navigation Sub-Tabs */}
      <div className="flex items-center gap-1.5 p-1 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] overflow-x-auto shadow-xs">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveSettingsTab('general');
          }}
          className={`flex-1 min-w-[85px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
            activeTab === 'general'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <User className="w-3.5 h-3.5" />
          <span>Profile</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveSettingsTab('resilience');
          }}
          className={`flex-1 min-w-[85px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
            activeTab === 'resilience'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Zap className="w-3.5 h-3.5" />
          <span>Resilience</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveSettingsTab('appearance');
          }}
          className={`flex-1 min-w-[85px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
            activeTab === 'appearance'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Palette className="w-3.5 h-3.5" />
          <span>Style</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveSettingsTab('notifications');
          }}
          className={`flex-1 min-w-[85px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
            activeTab === 'notifications'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Bell className="w-3.5 h-3.5" />
          <span>Alarms</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveSettingsTab('safeguards');
          }}
          className={`flex-1 min-w-[85px] py-2 px-3 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
            activeTab === 'safeguards'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Database className="w-3.5 h-3.5" />
          <span>Data</span>
        </button>
      </div>

      {/* TAB 1: Profile & Identity */}
      {activeTab === 'general' && (
        <div className="flex flex-col gap-4">
          <form onSubmit={handleSaveProfile} className="p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] space-y-4">
            <div className="flex items-center gap-2.5 pb-3 border-b border-[var(--border-subtle)]">
              <div className="w-9 h-9 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center font-bold">
                <User className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">Profile & Identity Compass</h3>
                <p className="text-[11px] text-[var(--text-muted)]">Core motivational drivers and quarterly vision</p>
              </div>
            </div>

            <div className="space-y-3 text-xs">
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block mb-1">Your Name / Alias</label>
                <input
                  type="text"
                  value={userName}
                  onChange={e => setUserName(e.target.value)}
                  placeholder="e.g. Alex"
                  className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-sage)]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block mb-1">Core Identity Compass Statement</label>
                <textarea
                  value={identityStatement}
                  onChange={e => setIdentityStatement(e.target.value)}
                  rows={2}
                  placeholder="e.g. I am an athlete who shows up every single day with curiosity and focus."
                  className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-sage)] resize-none"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block mb-1">90-Day Sprint Priority</label>
                <input
                  type="text"
                  value={sprintGoal}
                  onChange={e => setSprintGoal(e.target.value)}
                  placeholder="e.g. Master Calisthenics Handstand & Complete Thesis"
                  className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-sage)]"
                />
              </div>
            </div>

            <div className="pt-2 flex justify-end">
              <button
                type="submit"
                className="py-2.5 px-5 rounded-2xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-xs font-bold shadow-xs active:scale-98 transition-all"
              >
                Save Identity Settings
              </button>
            </div>
          </form>

          {/* Quick Lock Card */}
          {state.pinLockEnabled && (
            <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex items-center justify-between shadow-[var(--shadow-card)]">
              <div>
                <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                  <span>🔒 PIN Security Sanctuary</span>
                </div>
                <div className="text-[11px] text-[var(--text-muted)] mt-0.5">App is protected with 4-digit PIN code</div>
              </div>
              <button
                onClick={() => {
                  soundManager.playChime('click');
                  useApp().lockNow();
                }}
                className="px-3.5 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-sage)]"
              >
                Lock App Now
              </button>
            </div>
          )}
        </div>
      )}

      {/* TAB 2: Resilience & Minimum Viable Day (MVD) */}
      {activeTab === 'resilience' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] space-y-4">
            <div className="flex items-center gap-2.5 pb-3 border-b border-[var(--border-subtle)]">
              <div className="w-9 h-9 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] flex items-center justify-center font-bold">
                <Zap className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">Minimum Viable Day (MVD)</h3>
                <p className="text-[11px] text-[var(--text-muted)]">Protects consistency on lowest-energy, sick, or chaotic days</p>
              </div>
            </div>

            {/* Master Toggle */}
            <div className="p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-between">
              <div>
                <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                  <span>🌿 Low Energy / MVD Active Status</span>
                </div>
                <div className="text-[11px] text-[var(--text-muted)] mt-0.5">
                  Filters Today dashboard down to strictly designated core survival items
                </div>
              </div>
              <button
                type="button"
                onClick={toggleMvdMode}
                className={`px-4 py-2 rounded-xl text-xs font-black transition-all ${
                  mvdModeEnabled
                    ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                    : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)]'
                }`}
              >
                {mvdModeEnabled ? 'ACTIVE (ON)' : 'DISABLED (OFF)'}
              </button>
            </div>

            {/* Designate Essential Tasks */}
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
                  Designate Essential Survival Tasks ({(state.mvdEssentialTaskIds || []).length})
                </label>
                <span className="text-[10px] text-[var(--text-muted)]">Tap to toggle survival status</span>
              </div>

              {uniqueMvdCandidates.length === 0 ? (
                <p className="text-xs text-[var(--text-muted)] p-4 rounded-xl bg-[var(--surface-card-warm)] text-center">
                  No habits or time blocks created yet. Add them in Today or Time Blocking first!
                </p>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-60 overflow-y-auto p-1">
                  {uniqueMvdCandidates.map(task => {
                    const isEssential = (state.mvdEssentialTaskIds || []).includes(task.id);
                    return (
                      <button
                        key={task.id}
                        type="button"
                        onClick={() => toggleMvdTask(task.id)}
                        className={`p-2.5 rounded-2xl border text-left text-xs font-bold transition-all flex items-center justify-between gap-2 ${
                          isEssential
                            ? 'bg-[var(--accent-amber-light)] border-[var(--accent-amber)] text-[var(--text-primary)] shadow-2xs'
                            : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:border-[var(--border-default)]'
                        }`}
                      >
                        <span className="truncate">{task.title}</span>
                        <span className={`px-2 py-0.5 rounded-full text-[10px] shrink-0 ${
                          isEssential ? 'bg-[var(--accent-amber)] text-white font-black' : 'bg-[var(--surface-card)] text-[var(--text-muted)]'
                        }`}>
                          {isEssential ? 'Essential ✓' : '+ Add'}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Friction Logs Analytics Summary */}
            <div className="pt-3 border-t border-[var(--border-subtle)] space-y-2">
              <div className="flex items-center justify-between">
                <h4 className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                  <span>📊 Friction Logs History ({(state.frictionLogs || []).length})</span>
                </h4>
                {(state.frictionLogs || []).length > 0 && (
                  <button
                    onClick={() => {
                      setState(prev => ({ ...prev, frictionLogs: [] }));
                      showToast('Friction logs cleared');
                    }}
                    className="text-[10px] text-rose-500 font-bold hover:underline"
                  >
                    Clear History
                  </button>
                )}
              </div>

              {(!state.frictionLogs || state.frictionLogs.length === 0) ? (
                <p className="text-xs text-[var(--text-muted)] p-3 rounded-xl bg-[var(--surface-card-warm)] text-center">
                  Zero friction events recorded yet. When you skip or defer a task, log it to reveal your environment patterns.
                </p>
              ) : (
                <div className="space-y-1.5 max-h-48 overflow-y-auto">
                  {state.frictionLogs.slice(-5).reverse().map(fric => (
                    <div key={fric.id} className="p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs flex items-center justify-between">
                      <div>
                        <span className="font-bold text-[var(--text-primary)] uppercase text-[10px] tracking-wide">
                          {fric.reason.replace('_', ' ')}
                        </span>
                        {fric.customNote && <p className="text-[11px] text-[var(--text-muted)] mt-0.5">{fric.customNote}</p>}
                      </div>
                      <span className="text-[10px] text-[var(--text-muted)]">
                        {new Date(fric.timestamp).toLocaleDateString([], { month: 'short', day: 'numeric' })}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* TAB 3: Appearance & Style Tokens */}
      {activeTab === 'appearance' && (
        <div className="flex flex-col gap-4">
          <ThemePersonalizationManager />
        </div>
      )}

      {/* TAB 4: Notifications & Hard Alarms */}
      {activeTab === 'notifications' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] space-y-4">
            <div className="flex items-center gap-2.5 pb-3 border-b border-[var(--border-subtle)]">
              <div className="w-9 h-9 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center font-bold">
                <Bell className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">Alarms & Notifications</h3>
                <p className="text-[11px] text-[var(--text-muted)]">Configure default intensity, full-screen lock takeover, and quiet hours</p>
              </div>
            </div>

            {/* Default Delivery Mode */}
            <div className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
              <div>
                <div className="text-xs font-bold text-[var(--text-primary)]">Default Reminder Intensity</div>
                <div className="text-[11px] text-[var(--text-muted)]">Initial setting applied when creating new reminders</div>
              </div>
              <div className="flex items-center gap-1.5 p-1 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
                <button
                  type="button"
                  onClick={() => updateAdaptiveReminderSettings({ defaultDeliveryMode: 'normal' })}
                  className={`px-3 py-1 rounded-lg text-xs font-bold transition-all ${
                    adaptiveSettings.defaultDeliveryMode !== 'hard'
                      ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                      : 'text-[var(--text-muted)]'
                  }`}
                >
                  🔔 Normal
                </button>
                <button
                  type="button"
                  onClick={() => updateAdaptiveReminderSettings({ defaultDeliveryMode: 'hard' })}
                  className={`px-3 py-1 rounded-lg text-xs font-bold transition-all ${
                    adaptiveSettings.defaultDeliveryMode === 'hard'
                      ? 'bg-rose-600 text-white shadow-xs'
                      : 'text-[var(--text-muted)]'
                  }`}
                >
                  🚨 Hard Alarm
                </button>
              </div>
            </div>

            {/* Hard Alarm Master Safety Switch */}
            <div className="flex items-center justify-between p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
              <div>
                <div className="text-xs font-bold text-[var(--text-primary)]">Allow Lockscreen Takeover</div>
                <div className="text-[11px] text-[var(--text-muted)]">Enable full-screen alarm activity over locked phone screen</div>
              </div>
              <input
                type="checkbox"
                checked={adaptiveSettings.allowHardAlarms !== false}
                onChange={e => updateAdaptiveReminderSettings({ allowHardAlarms: e.target.checked })}
                className="w-5 h-5 accent-rose-600 cursor-pointer"
              />
            </div>

            {/* Open Native Alarm Settings */}
            <div className="pt-2 flex items-center justify-between flex-wrap gap-2">
              <button
                type="button"
                onClick={async () => {
                  const opened = await openAlarmSettings();
                  if (opened) {
                    showToast('Opening Android system settings');
                  } else {
                    showToast('Native alarm settings available on Android');
                  }
                }}
                className="px-4 py-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1.5"
              >
                <Smartphone className="w-4 h-4 text-[var(--accent-sage)]" />
                <span>Open System Alarm Settings</span>
              </button>

              <button
                type="button"
                onClick={() => setIsReminderModalOpen(true)}
                className="px-4 py-2.5 rounded-2xl bg-[var(--accent-sage)] hover:opacity-90 text-white text-xs font-bold flex items-center gap-1.5 shadow-xs"
              >
                <Bell className="w-4 h-4" />
                <span>Launch Adaptive Reminder Center</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* TAB 5: Data Safeguards, Reset & Maintenance */}
      {activeTab === 'safeguards' && (
        <div className="flex flex-col gap-4">
          {/* Data Cleanup Tools Card */}
          <div className="p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] space-y-4">
            <div className="flex items-center gap-2.5 pb-3 border-b border-[var(--border-subtle)]">
              <div className="w-9 h-9 rounded-2xl bg-rose-500/10 text-rose-500 border border-rose-500/20 flex items-center justify-center font-bold">
                <Trash2 className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-sm font-black text-[var(--text-primary)]">Data Maintenance & Reset</h3>
                <p className="text-[11px] text-[var(--text-muted)]">Clear placeholder tasks or restore sanctuary to initial state</p>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {/* Clear Demo Placeholders */}
              <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col justify-between gap-3">
                <div>
                  <div className="text-xs font-black text-[var(--text-primary)] flex items-center gap-1.5">
                    <span>🧹 Clear Demo Placeholders</span>
                  </div>
                  <p className="text-[11px] text-[var(--text-muted)] mt-1">
                    Removes demo and sample time blocks while keeping your personal progress, XP, and habits intact.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setIsClearPlaceholdersOpen(true)}
                  className="py-2 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-amber-500 text-xs font-bold text-amber-500 hover:text-amber-600 active:scale-98 transition-all"
                >
                  Clear Demo Tasks
                </button>
              </div>

              {/* Factory Reset */}
              <div className="p-3.5 rounded-2xl bg-rose-950/10 border border-rose-800/30 flex flex-col justify-between gap-3">
                <div>
                  <div className="text-xs font-black text-rose-500 flex items-center gap-1.5">
                    <span>⚠️ Factory Reset Sanctuary</span>
                  </div>
                  <p className="text-[11px] text-[var(--text-muted)] mt-1">
                    Wipes all local data back to pristine state. A pre-reset safety snapshot is automatically saved.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setIsFactoryResetOpen(true)}
                  className="py-2 px-3 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold active:scale-98 transition-all shadow-xs"
                >
                  Reset Everything
                </button>
              </div>
            </div>
          </div>

          {/* Embedded Full Data Safeguards Hub (Snapshots, Backup, Restore) */}
          <DataSafeguardsHub />
        </div>
      )}

      {/* Confirmation Modal: Clear Placeholders */}
      {isClearPlaceholdersOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl space-y-4">
            <div className="w-12 h-12 rounded-2xl bg-amber-500/10 text-amber-500 flex items-center justify-center mx-auto text-xl">
              🧹
            </div>
            <div className="text-center space-y-1">
              <h3 className="text-sm font-black text-[var(--text-primary)]">Clear Demo Tasks?</h3>
              <p className="text-xs text-[var(--text-muted)]">
                This will delete demo seed time blocks. Your personal habits and XP will NOT be touched.
              </p>
            </div>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setIsClearPlaceholdersOpen(false)}
                className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleClearPlaceholderTasks}
                className="flex-1 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-white text-xs font-black shadow-xs"
              >
                Confirm Clear
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Confirmation Modal: Factory Reset */}
      {isFactoryResetOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-card)] border border-rose-800/40 p-5 shadow-2xl space-y-4">
            <div className="w-12 h-12 rounded-2xl bg-rose-500/10 text-rose-500 flex items-center justify-center mx-auto text-xl">
              🚨
            </div>
            <div className="text-center space-y-1">
              <h3 className="text-sm font-black text-rose-500">Confirm Factory Reset</h3>
              <p className="text-xs text-[var(--text-muted)]">
                Type <span className="font-mono font-bold text-[var(--text-primary)]">RESET</span> below to confirm wiping all habits, journals, and records.
              </p>
            </div>
            <input
              type="text"
              value={factoryResetConfirmText}
              onChange={e => setFactoryResetConfirmText(e.target.value)}
              placeholder="Type RESET"
              className="w-full p-3 rounded-xl bg-[var(--surface-card-warm)] border border-rose-500/40 text-center text-xs font-mono font-bold text-[var(--text-primary)] tracking-widest uppercase focus:outline-hidden"
            />
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => {
                  setIsFactoryResetOpen(false);
                  setFactoryResetConfirmText('');
                }}
                className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleFactoryReset}
                disabled={factoryResetConfirmText.trim().toUpperCase() !== 'RESET'}
                className="flex-1 py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white text-xs font-black shadow-xs"
              >
                Factory Reset
              </button>
            </div>
          </div>
        </div>
      )}

      {/* About Footer */}
      <div className="p-4 rounded-3xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-center text-[11px] text-[var(--text-muted)] space-y-1">
        <div className="font-bold text-[var(--text-primary)] flex items-center justify-center gap-1.5">
          <span>BloomQuest Sanctuary v2.5.0</span>
          <span className="px-1.5 py-0.5 rounded-md bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-mono text-[9px] font-bold">Schema v22</span>
        </div>
        <p>100% Offline-First Client Architecture • Zero Telemetry • Dual-Tier Hardware Persistence</p>
      </div>
    </div>
  );
};
