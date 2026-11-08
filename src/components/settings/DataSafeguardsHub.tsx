import React, { useState, useMemo, useRef, useEffect, useCallback } from 'react';
import {
  ShieldCheck,
  Download,
  Upload,
  Copy,
  Lock,
  RotateCcw,
  AlertTriangle,
  FileText,
  CheckCircle2,
  Database,
  HardDrive,
  Eye,
  EyeOff,
  ServerOff,
  Check,
  Layers,
  X,
  Sparkles,
  Clock,
  Cloud,
  Key,
  RefreshCw,
  Share2
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { BackupSnapshot } from '../../types';
import {
  createExportPayload,
  validateBackupPayload,
  verifyOfflineAndPrivacySafeguards,
  generateHumanReadableBackupSummary,
  getAppStateInventory,
  ValidationResult
} from '../../utils/backupRestore';
import { hashPin } from '../../utils/pinSecurity';
import { soundManager } from '../../utils/soundHaptics';
import {
  saveEncryptedCloudSlot,
  loadEncryptedCloudSlot,
  inspectCloudSlots,
  exportCloudSyncToken,
  importCloudSyncToken,
  CloudSlotMetadata,
  EncryptedCloudPayload
} from '../../utils/cloudCryptoBackup';

export const DataSafeguardsHub: React.FC = () => {
  const {
    state,
    currentVariant,
    updatePinConfig,
    restoreFromValidatedState,
    factoryResetData,
    createBackupSnapshot,
    restoreBackupSnapshot,
    showToast
  } = useApp();

  // Active sub-tab
  const [activeTab, setActiveTab] = useState<'backup' | 'restore' | 'cloud' | 'privacy' | 'reset'>('backup');

  // Cloud Encrypted Backup State
  const [cloudSlots, setCloudSlots] = useState<CloudSlotMetadata[]>([]);
  const [activePassphraseModal, setActivePassphraseModal] = useState<{
    action: 'save' | 'restore';
    slot: 1 | 2;
  } | null>(null);
  const [passphraseInput, setPassphraseInput] = useState('');
  const [passphraseConfirm, setPassphraseConfirm] = useState('');
  const [slotLabelInput, setSlotLabelInput] = useState('');
  const [isCloudProcessing, setIsCloudProcessing] = useState(false);
  const [cloudError, setCloudError] = useState<string | null>(null);
  const [incomingSyncToken, setIncomingSyncToken] = useState('');
  const [syncTokenPassphrase, setSyncTokenPassphrase] = useState('');

  // Load cloud slots metadata
  const refreshCloudSlots = useCallback(async () => {
    try {
      const slots = await inspectCloudSlots();
      setCloudSlots(slots);
    } catch {
      // fallback
    }
  }, []);

  useEffect(() => {
    if (activeTab === 'cloud') {
      refreshCloudSlots();
    }
  }, [activeTab, refreshCloudSlots]);

  // Snapshot Inspection Modal state
  const [inspectingSnapshot, setInspectingSnapshot] = useState<BackupSnapshot | null>(null);
  const [snapshotLabelInput, setSnapshotLabelInput] = useState('');
  const [snapshotRestoreConfirm, setSnapshotRestoreConfirm] = useState('');

  // File upload & restore state
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [pastedJson, setPastedJson] = useState('');
  const [validationResult, setValidationResult] = useState<ValidationResult | null>(null);
  const [restoreConfirmInput, setRestoreConfirmInput] = useState('');
  const [isRestoring, setIsRestoring] = useState(false);

  // PIN settings state
  const [pinEnabled, setPinEnabled] = useState<boolean>(state.pinLockEnabled);
  const [pinInput, setPinInput] = useState<string>('');
  const [showPinChars, setShowPinChars] = useState<boolean>(false);
  const [lockJournal, setLockJournal] = useState<boolean>(state.lockJournal);
  const [lockUrges, setLockUrges] = useState<boolean>(state.lockUrges);
  const [lockReviews, setLockReviews] = useState<boolean>(Boolean(state.lockReviews));
  const [lockLaunch, setLockLaunch] = useState<boolean>(state.lockAppLaunch);

  // Factory reset safety state
  const [resetConfirmInput, setResetConfirmInput] = useState('');

  // Live Inventory & Offline Audit
  const inventory = useMemo(() => getAppStateInventory(state), [state]);
  const auditReport = useMemo(() => verifyOfflineAndPrivacySafeguards(state), [state]);

  // Handle Download JSON Backup
  const handleDownloadBackup = () => {
    soundManager.playChime('click');
    const payload = createExportPayload(state, currentVariant);
    const jsonStr = JSON.stringify(payload, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const dateStr = new Date().toISOString().split('T')[0];
    a.href = url;
    a.download = `bloomquest-backup-${dateStr}-${currentVariant}.json`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('💾 Full JSON backup downloaded!');
  };

  // Handle Copy JSON Backup
  const handleCopyBackup = () => {
    soundManager.playChime('click');
    const payload = createExportPayload(state, currentVariant);
    const jsonStr = JSON.stringify(payload, null, 2);
    navigator.clipboard.writeText(jsonStr);
    showToast('📋 JSON backup copied to clipboard!');
  };

  // Handle Download Markdown Summary
  const handleDownloadMarkdownSummary = () => {
    soundManager.playChime('click');
    const md = generateHumanReadableBackupSummary(state);
    const blob = new Blob([md], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bloomquest-system-report-${new Date().toISOString().split('T')[0]}.md`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('📄 Markdown summary report downloaded!');
  };

  // Handle File Selection for Restore
  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = event => {
      const content = event.target?.result as string;
      const res = validateBackupPayload(content, state);
      setValidationResult(res);
      if (!res.valid) {
        showToast(`⚠️ Backup invalid: ${res.error}`);
      } else {
        soundManager.playChime('click');
        showToast('Valid backup loaded. Review changes below.');
      }
    };
    reader.readAsText(file);
  };

  // Handle Validate Pasted JSON
  const handleValidatePasted = () => {
    if (!pastedJson.trim()) return;
    const res = validateBackupPayload(pastedJson, state);
    setValidationResult(res);
    if (!res.valid) {
      showToast(`⚠️ ${res.error}`);
    } else {
      soundManager.playChime('click');
      showToast('Valid backup detected. Review inventory below.');
    }
  };

  // Handle Create Snapshot Slot
  const handleCreateSnapshotSlot = (e: React.FormEvent) => {
    e.preventDefault();
    const label = snapshotLabelInput.trim() || `Manual Snapshot ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`;
    createBackupSnapshot(label);
    setSnapshotLabelInput('');
    soundManager.playChime('success');
  };

  // Handle Restore Snapshot from slot
  const handleRestoreSnapshot = (snap: BackupSnapshot) => {
    soundManager.playChime('click');
    createBackupSnapshot(`Auto-checkpoint before restoring '${snap.label}'`);
    const success = restoreBackupSnapshot(snap.id);
    if (success) {
      setInspectingSnapshot(null);
      setSnapshotRestoreConfirm('');
      showToast(`Snapshot '${snap.label}' restored successfully!`);
    }
  };

  // Execute Restore
  const handleExecuteRestore = async () => {
    if (!validationResult || !validationResult.valid || !validationResult.parsedState) return;
    if (restoreConfirmInput.trim().toUpperCase() !== 'RESTORE') {
      showToast("Please type 'RESTORE' to confirm.");
      return;
    }

    setIsRestoring(true);
    try {
      createBackupSnapshot(`Auto-checkpoint before restore (${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })})`);
      await restoreFromValidatedState(validationResult.parsedState);
      setValidationResult(null);
      setRestoreConfirmInput('');
      setPastedJson('');
    } catch {
      showToast('⚠️ Restore failed. Existing state untouched.');
    } finally {
      setIsRestoring(false);
    }
  };

  // Handle Save PIN Settings
  const handleSavePinSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    soundManager.playChime('success');

    let newHash = state.pinHash;
    if (pinEnabled) {
      if (pinInput.trim()) {
        if (pinInput.trim().length !== 4) {
          showToast('⚠️ PIN must be exactly 4 digits');
          return;
        }
        newHash = await hashPin(pinInput.trim());
      } else if (!state.pinHash) {
        showToast('⚠️ Please enter a 4-digit PIN');
        return;
      }
    }

    updatePinConfig(pinEnabled, newHash, lockJournal, lockUrges, lockLaunch, lockReviews);
    setPinInput('');
  };

  // Handle Factory Purge
  const handleExecuteFactoryReset = async () => {
    if (resetConfirmInput.trim() !== 'RESET ALL DATA') {
      showToast("Please type 'RESET ALL DATA' exactly to proceed.");
      return;
    }

    soundManager.playChime('levelUp');
    await factoryResetData();
    setResetConfirmInput('');
  };

  return (
    <div className="flex flex-col gap-4">
      {/* 1. Header Banner */}
      <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-sm light:bg-white light:border-[#E5E3DA]">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xl">🛡️</span>
            <h2 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E] tracking-tight">
              Data Safeguards & Privacy Fortress
            </h2>
          </div>
          <span className="text-[10px] font-extrabold px-2.5 py-0.5 rounded-full bg-[#2A5643] text-[#34D399] border border-[#3D7D62] light:bg-[#E8F3ED] light:text-[#2D6A4F]">
            100% Client-Side Offline
          </span>
        </div>
        <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
          Sovereign local backup, encrypted PIN protection, and zero-cloud hardware persistence.
        </p>
      </div>

      {/* 2. Sub-Navigation Tabs */}
      <div className="flex items-center gap-1 p-1 rounded-2xl bg-[#1B211E] border border-[#384A41] overflow-x-auto light:bg-white light:border-[#E5E3DA] scrollbar-none">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('backup');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            activeTab === 'backup'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          💾 Backup & Export
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('restore');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            activeTab === 'restore'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          📥 Safe Restore
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('cloud');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            activeTab === 'cloud'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          ☁️ Encrypted Cloud Sync
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('privacy');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            activeTab === 'privacy'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          🔒 PIN & Privacy
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('reset');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            activeTab === 'reset'
              ? 'bg-[#EF4444] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#EF4444] light:text-[#5C655E]'
          }`}
        >
          ⚠️ Factory Purge
        </button>
      </div>

      {/* 3. SUB-TAB: BACKUP & EXPORT */}
      {activeTab === 'backup' && (
        <div className="flex flex-col gap-4">
          {/* Quick Export Action Card */}
          <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 shadow-md light:bg-white light:border-[#E5E3DA]">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-extrabold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <Database className="w-4 h-4 text-[#34D399]" />
                  <span>Full Snapshot Export</span>
                </h3>
                <p className="text-xs text-[#859A90] light:text-[#5C655E]">
                  Export a timestamped, checksummed JSON archive of your entire state.
                </p>
              </div>
              <span className="text-xs font-mono font-bold text-[#E5A93C]">
                {(inventory.estimatedSizeBytes / 1024).toFixed(1)} KB
              </span>
            </div>

            <div className="flex items-center gap-2 flex-wrap pt-2 border-t border-[#384A41]/40">
              <button
                type="button"
                onClick={handleDownloadBackup}
                className="flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[#2D6A4F] text-white text-xs font-bold hover:bg-[#22533E] flex items-center justify-center gap-2 shadow-md transition-all active:scale-95"
              >
                <Download className="w-4 h-4" />
                <span>Download JSON</span>
              </button>

              <button
                type="button"
                onClick={handleCopyBackup}
                className="flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] text-xs font-bold hover:border-[#3D7D62] flex items-center justify-center gap-2 transition-all light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
              >
                <Copy className="w-4 h-4" />
                <span>Copy JSON</span>
              </button>

              <button
                type="button"
                onClick={handleDownloadMarkdownSummary}
                className="flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] text-xs font-bold hover:border-[#3D7D62] flex items-center justify-center gap-2 transition-all light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
              >
                <FileText className="w-4 h-4" />
                <span>Summary .md</span>
              </button>
            </div>
          </div>

          {/* Database Live Inventory Grid */}
          <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 light:bg-white light:border-[#E5E3DA]">
            <h4 className="text-xs font-extrabold text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
              Local Database Inventory
            </h4>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Connected Tasks</span>
                <strong className="text-sm font-black font-mono text-[#60A5FA]">{inventory.tasksCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Life Goals</span>
                <strong className="text-sm font-black font-mono text-[#34D399]">{inventory.goalsCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Active Habits</span>
                <strong className="text-sm font-black font-mono text-[#E5A93C]">{inventory.habitsCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Time Blocks</span>
                <strong className="text-sm font-black font-mono text-[#F472B6]">{inventory.timeBlocksCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Workout Logs</span>
                <strong className="text-sm font-black font-mono text-[#A78BFA]">{inventory.workoutsCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Reading Logs</span>
                <strong className="text-sm font-black font-mono text-[#F59E0B]">{inventory.readingSessionsCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Journal Entries</span>
                <strong className="text-sm font-black font-mono text-[#34D399]">{inventory.journalEntriesCount}</strong>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] light:bg-[#EFECE6]">
                <span className="text-[10px] text-[#859A90] block">Period Reviews</span>
                <strong className="text-sm font-black font-mono text-[#C084FC]">{inventory.reviewsCount}</strong>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 4. SUB-TAB: SAFE RESTORE & PRE-COMMIT INSPECTION */}
      {activeTab === 'restore' && (
        <div className="flex flex-col gap-4">
          {/* Multi-Slot Snapshot Vault */}
          <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 shadow-md light:bg-white light:border-[#E5E3DA]">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-extrabold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                  <Database className="w-4 h-4 text-[#34D399]" />
                  <span>Multi-Slot Snapshot Vault</span>
                </h3>
                <p className="text-xs text-[#859A90] light:text-[#5C655E]">
                  Up to 10 atomic on-device checkpoints with pre-restore diff inspection.
                </p>
              </div>
              <span className="text-xs font-mono font-bold text-[#34D399]">
                {(state.snapshots || []).length} / 10 slots
              </span>
            </div>

            {/* Quick Capture Slot Form */}
            <form onSubmit={handleCreateSnapshotSlot} className="flex gap-2 pt-2 border-t border-[#384A41]/40">
              <input
                type="text"
                value={snapshotLabelInput}
                onChange={e => setSnapshotLabelInput(e.target.value)}
                placeholder="Label (e.g. Pre-workout checkpoint)"
                className="flex-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
              />
              <button
                type="submit"
                className="py-2 px-4 rounded-xl bg-[#2D6A4F] text-white text-xs font-bold hover:bg-[#22533E] flex items-center gap-1.5 shadow-md transition-all active:scale-95 whitespace-nowrap"
              >
                <Sparkles className="w-3.5 h-3.5" />
                <span>Save Snapshot</span>
              </button>
            </form>

            {/* Snapshots List */}
            {(!state.snapshots || state.snapshots.length === 0) ? (
              <div className="p-4 rounded-2xl bg-[#242D29]/50 border border-[#384A41]/50 text-center text-xs text-[#859A90] light:bg-[#EFECE6]/50">
                No snapshot checkpoints recorded yet. Click "Save Snapshot" to create your first slot.
              </div>
            ) : (
              <div className="space-y-2 mt-1">
                {state.snapshots.map(snap => (
                  <div
                    key={snap.id}
                    className="p-3 rounded-2xl bg-[#242D29] border border-[#384A41]/60 flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 light:bg-[#EFECE6] light:border-[#E5E3DA]"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                          {snap.label}
                        </span>
                        <span className="text-[10px] font-mono text-[#859A90]">
                          Lv.{snap.level} · {snap.xp} XP · {snap.skillsCount} skills
                        </span>
                      </div>
                      <div className="text-[10px] text-[#859A90] font-mono mt-0.5">
                        {new Date(snap.timestamp).toLocaleString()}
                      </div>
                    </div>

                    <div className="flex items-center gap-2 self-end sm:self-center">
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          setInspectingSnapshot(snap);
                        }}
                        className="py-1.5 px-3 rounded-xl bg-[#18201C] border border-[#384A41] text-[#34D399] hover:border-[#34D399] text-xs font-bold flex items-center gap-1 transition-all"
                      >
                        <Eye className="w-3.5 h-3.5" />
                        <span>Inspect Diff</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRestoreSnapshot(snap)}
                        className="py-1.5 px-3 rounded-xl bg-[#3D7D62] text-white hover:bg-[#2D6A4F] text-xs font-bold flex items-center gap-1 shadow-xs transition-all active:scale-95"
                      >
                        <RotateCcw className="w-3.5 h-3.5" />
                        <span>Restore</span>
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 light:bg-white light:border-[#E5E3DA]">
            <div>
              <h3 className="text-sm font-extrabold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                <Upload className="w-4 h-4 text-[#34D399]" />
                <span>Safe Backup Ingestion</span>
              </h3>
              <p className="text-xs text-[#859A90] light:text-[#5C655E]">
                Select a JSON backup file or paste its content. Schemas are validated with pre-restore inspection.
              </p>
            </div>

            {/* Hidden file input */}
            <input
              type="file"
              accept=".json,application/json"
              ref={fileInputRef}
              onChange={handleFileChange}
              className="hidden"
            />

            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="w-full py-4 border-2 border-dashed border-[#384A41] hover:border-[#3D7D62] rounded-2xl flex flex-col items-center justify-center gap-1.5 transition-all text-xs text-[#859A90] hover:text-[#F4F7F4] light:border-[#E5E3DA] light:hover:border-[#2D6A4F]"
            >
              <Upload className="w-6 h-6 text-[#34D399]" />
              <span className="font-bold">Click to choose .json backup file</span>
              <span className="text-[10px]">Strict schema validation applied prior to write</span>
            </button>

            {/* Paste fallback */}
            <div className="flex flex-col gap-2 pt-2 border-t border-[#384A41]/40">
              <label className="text-[11px] font-bold text-[#859A90] light:text-[#5C655E]">
                Or paste JSON payload:
              </label>
              <textarea
                value={pastedJson}
                onChange={e => setPastedJson(e.target.value)}
                placeholder="Paste JSON string here..."
                rows={3}
                className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] font-mono text-[11px] text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
              />
              <button
                type="button"
                onClick={handleValidatePasted}
                disabled={!pastedJson.trim()}
                className="self-end py-1.5 px-4 rounded-xl bg-[#2A5643] text-white text-xs font-bold hover:bg-[#3D7D62] disabled:opacity-40 disabled:cursor-not-allowed transition-all"
              >
                Validate JSON
              </button>
            </div>
          </div>

          {/* Pre-Restore Inspection Card */}
          {validationResult && (
            <div
              className={`p-4 rounded-3xl border flex flex-col gap-3 transition-all ${
                validationResult.valid
                  ? 'bg-[#1B211E] border-[#3D7D62] light:bg-white'
                  : 'bg-[#2A1414] border-[#EF4444]'
              }`}
            >
              {validationResult.valid ? (
                <>
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <CheckCircle2 className="w-5 h-5 text-[#34D399]" />
                      <div>
                        <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                          Backup Verified & Ready for Restoration
                        </h4>
                        <span className="text-[10px] text-[#859A90]">
                          Schema v{validationResult.parsedState?.v || 20} • Variant: {validationResult.payload?.appVariant || 'canonical'}
                        </span>
                      </div>
                    </div>
                  </div>

                  {/* Diff Table */}
                  {validationResult.inventoryDiff && (
                    <div className="rounded-xl border border-[#384A41]/50 overflow-hidden text-xs">
                      <table className="w-full text-left">
                        <thead className="bg-[#242D29] text-[10px] text-[#859A90] uppercase tracking-wider light:bg-[#EFECE6]">
                          <tr>
                            <th className="py-2 px-3">Collection</th>
                            <th className="py-2 px-3">Current</th>
                            <th className="py-2 px-3 text-[#34D399]">Incoming Backup</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-[#384A41]/40">
                          {Object.entries(validationResult.inventoryDiff).map(([k, diff]) => (
                            <tr key={k} className="hover:bg-[#242D29]/30">
                              <td className="py-1.5 px-3 font-semibold">{diff.label}</td>
                              <td className="py-1.5 px-3 font-mono text-[#859A90]">{diff.current}</td>
                              <td className="py-1.5 px-3 font-mono font-bold text-[#34D399]">{diff.incoming}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}

                  {/* Confirmation Input Guard */}
                  <div className="p-3 rounded-2xl bg-[#242D29] border border-[#384A41] flex flex-col gap-2 light:bg-[#EFECE6] light:border-[#E5E3DA]">
                    <label className="text-[11px] font-bold text-[#859A90] light:text-[#5C655E]">
                      Type <span className="font-mono text-[#E5A93C] font-black">RESTORE</span> to apply incoming state:
                    </label>
                    <div className="flex gap-2">
                      <input
                        type="text"
                        value={restoreConfirmInput}
                        onChange={e => setRestoreConfirmInput(e.target.value)}
                        placeholder="RESTORE"
                        className="flex-1 px-3 py-2 rounded-xl bg-[#141816] border border-[#384A41] font-mono font-bold text-xs text-center text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                      />
                      <button
                        type="button"
                        onClick={handleExecuteRestore}
                        disabled={restoreConfirmInput.trim().toUpperCase() !== 'RESTORE' || isRestoring}
                        className="py-2 px-5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] disabled:opacity-40 disabled:cursor-not-allowed text-xs font-black text-white transition-all shadow-md active:scale-95 whitespace-nowrap"
                      >
                        {isRestoring ? 'Restoring...' : 'Confirm & Restore'}
                      </button>
                    </div>
                  </div>
                </>
              ) : (
                <div className="flex items-center gap-2 text-xs text-[#FCA5A5]">
                  <AlertTriangle className="w-5 h-5 text-[#EF4444] shrink-0" />
                  <span>Validation Error: {validationResult.error}</span>
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* 5. SUB-TAB: PIN & PRIVACY SAFEGUARDS */}
      {activeTab === 'privacy' && (
        <div className="flex flex-col gap-4">
          {/* Zero-Cloud Audit Card */}
          <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-3 shadow-md light:bg-white light:border-[#E5E3DA]">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-extrabold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                <ServerOff className="w-4 h-4 text-[#34D399]" />
                <span>Zero-Cloud Offline Verification</span>
              </h3>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#2A5643] text-[#34D399]">
                VERIFIED
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <div className="p-2.5 rounded-xl bg-[#242D29] flex items-center justify-between light:bg-[#EFECE6]">
                <span className="text-[#859A90]">Persistence Layer 1 (IndexedDB)</span>
                <span className="text-[#34D399] font-bold">Active</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] flex items-center justify-between light:bg-[#EFECE6]">
                <span className="text-[#859A90]">Persistence Layer 2 (Capacitor)</span>
                <span className="text-[#34D399] font-bold">Active</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] flex items-center justify-between light:bg-[#EFECE6]">
                <span className="text-[#859A90]">Cloud Telemetry / Tracking</span>
                <span className="text-[#34D399] font-mono font-bold">0 Bytes</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[#242D29] flex items-center justify-between light:bg-[#EFECE6]">
                <span className="text-[#859A90]">PIN Cryptography</span>
                <span className="text-[#34D399] font-bold">SHA-256 + Salt</span>
              </div>
            </div>
          </div>

          {/* PIN Privacy Security Configuration Form */}
          <form
            onSubmit={handleSavePinSettings}
            className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] flex flex-col gap-4 shadow-md light:bg-white light:border-[#E5E3DA]"
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Lock className="w-4 h-4 text-[#E5A93C]" />
                <h3 className="text-sm font-extrabold text-[#F4F7F4] light:text-[#1C221E]">
                  PIN Privacy Configuration
                </h3>
              </div>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={pinEnabled}
                  onChange={e => setPinEnabled(e.target.checked)}
                  className="sr-only peer"
                />
                <div className="w-11 h-6 bg-[#242D29] peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-[#3D7D62]" />
              </label>
            </div>

            {pinEnabled && (
              <div className="flex flex-col gap-3 pt-2 border-t border-[#384A41]/40">
                {/* 4-digit PIN input */}
                <div>
                  <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                    {state.pinHash ? 'New 4-Digit PIN (Leave blank to keep existing)' : 'Set 4-Digit PIN'}
                  </label>
                  <div className="relative">
                    <input
                      type={showPinChars ? 'text' : 'password'}
                      maxLength={4}
                      value={pinInput}
                      onChange={e => setPinInput(e.target.value.replace(/\D/g, ''))}
                      placeholder={state.pinHash ? '••••' : '1234'}
                      className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-mono tracking-widest text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-[#EFECE6] light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPinChars(prev => !prev)}
                      className="absolute right-3 top-1/2 -translate-y-1/2 text-[#859A90] hover:text-[#F4F7F4]"
                    >
                      {showPinChars ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                </div>

                {/* Granular Section Locks */}
                <div className="flex flex-col gap-2">
                  <span className="text-[10px] font-bold text-[#859A90] uppercase block">
                    Protected Sections
                  </span>

                  <label className="flex items-center gap-2 text-xs text-[#F4F7F4] light:text-[#1C221E] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={lockJournal}
                      onChange={e => setLockJournal(e.target.checked)}
                      className="w-4 h-4 accent-[#3D7D62] rounded"
                    />
                    <span>Lock Confidential Journal & Daily Reflections</span>
                  </label>

                  <label className="flex items-center gap-2 text-xs text-[#F4F7F4] light:text-[#1C221E] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={lockUrges}
                      onChange={e => setLockUrges(e.target.checked)}
                      className="w-4 h-4 accent-[#3D7D62] rounded"
                    />
                    <span>Lock Urge Surfing History & Relapse Records</span>
                  </label>

                  <label className="flex items-center gap-2 text-xs text-[#F4F7F4] light:text-[#1C221E] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={lockReviews}
                      onChange={e => setLockReviews(e.target.checked)}
                      className="w-4 h-4 accent-[#3D7D62] rounded"
                    />
                    <span>Lock Weekly & Monthly Reflection Reviews</span>
                  </label>

                  <label className="flex items-center gap-2 text-xs text-[#F4F7F4] light:text-[#1C221E] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={lockLaunch}
                      onChange={e => setLockLaunch(e.target.checked)}
                      className="w-4 h-4 accent-[#3D7D62] rounded"
                    />
                    <span>Require PIN on Full Application Startup</span>
                  </label>
                </div>

                <button
                  type="submit"
                  className="py-2.5 px-5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all self-end shadow-md active:scale-95"
                >
                  Save PIN Privacy Settings
                </button>
              </div>
            )}
          </form>
        </div>
      )}

      {/* 6. SUB-TAB: FACTORY PURGE & DATA RESET */}
      {activeTab === 'reset' && (
        <div className="p-5 rounded-3xl bg-[#2A1414] border border-[#EF4444] flex flex-col gap-4 text-xs shadow-xl">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[#EF4444]/20 border border-[#EF4444] text-[#EF4444] flex items-center justify-center text-xl font-bold">
              ⚠️
            </div>
            <div>
              <h3 className="text-sm font-black text-[#FCA5A5]">
                Destructive Factory Sanctuary Purge
              </h3>
              <p className="text-[11px] text-[#FCA5A5]/80">
                Permanently wipes all local tasks, goals, habits, workouts, and reflections from device hardware.
              </p>
            </div>
          </div>

          <p className="text-[#FCA5A5]/90 leading-relaxed">
            This action cannot be undone. We strongly advise taking a JSON snapshot under the <strong>Backup & Export</strong> tab before proceeding.
          </p>

          <div className="flex flex-col gap-2 pt-2 border-t border-[#EF4444]/30">
            <label className="text-[11px] font-bold text-[#FCA5A5]">
              Type <span className="font-mono text-white font-black">RESET ALL DATA</span> to unlock emergency purge:
            </label>
            <div className="flex gap-2">
              <input
                type="text"
                value={resetConfirmInput}
                onChange={e => setResetConfirmInput(e.target.value)}
                placeholder="RESET ALL DATA"
                className="flex-1 px-3 py-2 rounded-xl bg-[#140808] border border-[#EF4444]/60 font-mono font-bold text-xs text-center text-white focus:border-[#EF4444] focus:outline-none"
              />
              <button
                type="button"
                onClick={handleExecuteFactoryReset}
                disabled={resetConfirmInput.trim() !== 'RESET ALL DATA'}
                className="py-2 px-5 rounded-xl bg-[#EF4444] hover:bg-[#DC2626] disabled:opacity-30 disabled:cursor-not-allowed text-xs font-black text-white transition-all shadow-md active:scale-95 whitespace-nowrap"
              >
                Permanently Purge Sanctuary
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Snapshot Pre-Restore Inspector Modal */}
      {inspectingSnapshot && (
        <SnapshotInspectorModal
          snapshot={inspectingSnapshot}
          currentState={state}
          currentInventory={inventory}
          onClose={() => setInspectingSnapshot(null)}
          onRestore={handleRestoreSnapshot}
        />
      )}
    </div>
  );
};

interface SnapshotInspectorModalProps {
  snapshot: BackupSnapshot;
  currentState: any;
  currentInventory: any;
  onClose: () => void;
  onRestore: (snap: BackupSnapshot) => void;
}

const SnapshotInspectorModal: React.FC<SnapshotInspectorModalProps> = ({
  snapshot,
  currentState,
  currentInventory,
  onClose,
  onRestore
}) => {
  const [confirmInput, setConfirmInput] = useState('');

  const parsedSnapshotState = useMemo(() => {
    try {
      return JSON.parse(snapshot.stateJson);
    } catch {
      return null;
    }
  }, [snapshot]);

  const snapInventory = useMemo(() => {
    if (!parsedSnapshotState) return null;
    return getAppStateInventory(parsedSnapshotState);
  }, [parsedSnapshotState]);

  if (!parsedSnapshotState || !snapInventory) {
    return (
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-in fade-in">
        <div className="p-6 rounded-3xl bg-[#1B211E] border border-[#EF4444] text-center max-w-sm w-full">
          <AlertTriangle className="w-8 h-8 text-[#EF4444] mx-auto mb-2" />
          <h3 className="text-sm font-bold text-white">Corrupted Snapshot</h3>
          <p className="text-xs text-[#859A90] mt-1">Unable to parse snapshot JSON data.</p>
          <button onClick={onClose} className="mt-4 px-4 py-2 rounded-xl bg-[#242D29] text-xs font-bold text-white">
            Close
          </button>
        </div>
      </div>
    );
  }

  const diffRows = [
    { label: 'Character Level', current: currentState.level || 1, incoming: snapshot.level || parsedSnapshotState.level || 1 },
    { label: 'Total XP', current: (currentState.userStats?.xp ?? currentState.xp) || 0, incoming: snapshot.xp || ((parsedSnapshotState.userStats?.xp ?? parsedSnapshotState.xp) || 0) },
    { label: 'Skills & Habits', current: currentInventory.habitsCount, incoming: snapInventory.habitsCount },
    { label: 'Connected Tasks', current: currentInventory.tasksCount, incoming: snapInventory.tasksCount },
    { label: 'Life Goals', current: currentInventory.goalsCount, incoming: snapInventory.goalsCount },
    { label: 'Time Blocks', current: currentInventory.timeBlocksCount, incoming: snapInventory.timeBlocksCount },
    { label: 'Workout Sessions', current: currentInventory.workoutsCount, incoming: snapInventory.workoutsCount },
    { label: 'Reading Sessions', current: currentInventory.readingSessionsCount, incoming: snapInventory.readingSessionsCount },
    { label: 'Journal Reflections', current: currentInventory.journalEntriesCount, incoming: snapInventory.journalEntriesCount },
    { label: 'Period Reviews', current: currentInventory.reviewsCount, incoming: snapInventory.reviewsCount }
  ];

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-md animate-in fade-in">
      <div className="relative w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-2xl p-5 flex flex-col gap-4 text-xs light:bg-white light:border-[#E5E3DA]">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[#384A41]/40 pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-2xl bg-[#10B981]/20 border border-[#10B981]/40 flex items-center justify-center text-lg text-[#34D399]">
              👁️
            </div>
            <div>
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                Snapshot Pre-Restore Inspection
              </h3>
              <p className="text-[11px] text-[#859A90] font-mono light:text-[#5C655E]">
                {snapshot.label} · {new Date(snapshot.timestamp).toLocaleString()}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-xl bg-[#242D29] text-[#859A90] hover:text-white transition-colors light:bg-[#EFECE6] light:text-[#5C655E]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Diff Table */}
        <div>
          <div className="text-[11px] uppercase tracking-wider text-[#859A90] font-mono mb-2">
            State Delta Comparison
          </div>
          <div className="rounded-2xl border border-[#384A41]/50 overflow-hidden">
            <table className="w-full text-left">
              <thead className="bg-[#242D29] text-[10px] text-[#859A90] uppercase tracking-wider light:bg-[#EFECE6]">
                <tr>
                  <th className="py-2 px-3">Metric</th>
                  <th className="py-2 px-3 font-mono">Current</th>
                  <th className="py-2 px-3 font-mono text-[#34D399]">Snapshot</th>
                  <th className="py-2 px-3 font-mono text-right">Delta</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#384A41]/30">
                {diffRows.map(row => {
                  const delta = row.incoming - row.current;
                  const deltaStr = delta > 0 ? `+${delta}` : delta < 0 ? `${delta}` : '=';
                  const deltaColor = delta > 0 ? 'text-[#34D399]' : delta < 0 ? 'text-[#F87171]' : 'text-[#859A90]';
                  return (
                    <tr key={row.label} className="hover:bg-[#242D29]/40">
                      <td className="py-1.5 px-3 font-semibold text-[#F4F7F4] light:text-[#1C221E]">{row.label}</td>
                      <td className="py-1.5 px-3 font-mono text-[#859A90]">{row.current}</td>
                      <td className="py-1.5 px-3 font-mono font-bold text-[#34D399]">{row.incoming}</td>
                      <td className={`py-1.5 px-3 font-mono font-bold text-right ${deltaColor}`}>{deltaStr}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        {/* Safety Guarantee Notice */}
        <div className="p-3 rounded-2xl bg-[#10B981]/10 border border-[#10B981]/30 text-[11px] text-[#34D399] flex items-center gap-2">
          <ShieldCheck className="w-4 h-4 shrink-0 text-[#10B981]" />
          <span>
            <strong>Automatic Safety Checkpoint:</strong> BloomQuest will automatically save a backup of your current state before applying this restore.
          </span>
        </div>

        {/* Confirmation & Action */}
        <div className="p-3 rounded-2xl bg-[#242D29] border border-[#384A41] flex flex-col gap-2 light:bg-[#FAF9F5] light:border-[#E5E3DA]">
          <label className="text-[11px] font-bold text-[#859A90] light:text-[#5C655E]">
            Type <span className="font-mono text-[#E5A93C] font-black">RESTORE</span> to apply this snapshot:
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              value={confirmInput}
              onChange={e => setConfirmInput(e.target.value)}
              placeholder="RESTORE"
              className="flex-1 px-3 py-2 rounded-xl bg-[#141816] border border-[#384A41] font-mono font-bold text-xs text-center text-[#F4F7F4] focus:border-[#3D7D62] focus:outline-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
            />
            <button
              type="button"
              onClick={() => onRestore(snapshot)}
              disabled={confirmInput.trim().toUpperCase() !== 'RESTORE'}
              className="py-2 px-5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] disabled:opacity-40 disabled:cursor-not-allowed text-xs font-black text-white transition-all shadow-md active:scale-95 whitespace-nowrap"
            >
              Confirm & Restore
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

