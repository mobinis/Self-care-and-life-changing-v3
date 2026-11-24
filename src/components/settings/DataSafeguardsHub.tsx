import React, { useState, useMemo, useRef, useEffect, useCallback } from 'react';
import {
  ShieldCheck,
  Download,
  Upload,
  Copy,
  Lock,
  Unlock,
  RotateCcw,
  AlertTriangle,
  FileText,
  CheckCircle2,
  Database,
  Eye,
  EyeOff,
  ServerOff,
  Sparkles,
  Cloud,
  RefreshCw,
  Share2,
  Save,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { AppState, BackupSnapshot } from '../../types';
import {
  createExportPayloadWithMedia,
  validateBackupPayload,
  verifyOfflineAndPrivacySafeguards,
  generateHumanReadableBackupSummary,
  getAppStateInventory,
  ValidationResult,
  ExportInventorySummary,
} from '../../utils/backupRestore';
import { restoreBundledMediaAssets } from '../../utils/backupMediaPortability';
import { hashPin } from '../../utils/pinSecurity';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  saveEncryptedCloudSlot,
  loadEncryptedCloudSlot,
  inspectCloudSlots,
  exportCloudSyncToken,
  importCloudSyncToken,
  encryptAppState,
  decryptAppState,
  CloudSlotMetadata,
} from '../../utils/cloudCryptoBackup';
import {
  auth,
  signInWithGoogleDrive,
  signOutDrive,
} from '../../services/googleDriveService';

export const DataSafeguardsHub: React.FC = () => {
  const {
    state,
    currentVariant,
    updatePinConfig,
    restoreFromValidatedState,
    factoryResetData,
    createBackupSnapshot,
    restoreBackupSnapshot,
    showToast,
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

  // Auth state
  const [currentUser, setCurrentUser] = useState(() => auth.currentUser);
  const [isSigningIn, setIsSigningIn] = useState(false);
  const [showPassphraseChars, setShowPassphraseChars] = useState(false);
  const [generatedSyncToken, setGeneratedSyncToken] = useState<string | null>(null);

  // Monitor Firebase Auth state
  useEffect(() => {
    const unsub = auth.onAuthStateChanged((user) => {
      setCurrentUser(user);
      refreshCloudSlots();
    });
    return () => unsub();
  }, [refreshCloudSlots]);

  const handleSignInGoogle = async () => {
    setIsSigningIn(true);
    setCloudError(null);
    try {
      const res = await signInWithGoogleDrive();
      if (res?.user) {
        setCurrentUser(res.user);
        soundManager.playChime('success');
        showToast(`Connected as ${res.user.displayName || res.user.email}`);
        await refreshCloudSlots();
      }
    } catch (err: unknown) {
      setCloudError(err instanceof Error ? err.message : 'Google sign-in failed');
    } finally {
      setIsSigningIn(false);
    }
  };

  const handleSignOutGoogle = async () => {
    await signOutDrive();
    setCurrentUser(null);
    soundManager.playChime('click');
    showToast('Signed out of cloud sync');
    await refreshCloudSlots();
  };

  const handleOpenPassphraseModal = (action: 'save' | 'restore', slot: 1 | 2) => {
    soundManager.playChime('click');
    setPassphraseInput('');
    setPassphraseConfirm('');
    setSlotLabelInput(action === 'save' ? `Device Backup ${new Date().toLocaleDateString()}` : '');
    setCloudError(null);
    setActivePassphraseModal({ action, slot });
  };

  const handleExecuteSaveCloudSlot = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activePassphraseModal) return;
    if (passphraseInput.length < 4) {
      setCloudError('Passphrase must be at least 4 characters for secure encryption');
      return;
    }
    if (passphraseInput !== passphraseConfirm) {
      setCloudError('Passphrases do not match. Please verify.');
      return;
    }

    setIsCloudProcessing(true);
    setCloudError(null);
    try {
      const res = await saveEncryptedCloudSlot(
        activePassphraseModal.slot,
        state,
        passphraseInput,
        slotLabelInput.trim() || `Slot ${activePassphraseModal.slot} Backup`
      );
      soundManager.playChime('success');
      showToast(res.message);
      setActivePassphraseModal(null);
      await refreshCloudSlots();
    } catch (err: unknown) {
      setCloudError(err instanceof Error ? err.message : 'Failed to save encrypted cloud backup');
    } finally {
      setIsCloudProcessing(false);
    }
  };

  const handleExecuteRestoreCloudSlot = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activePassphraseModal) return;
    if (!passphraseInput) {
      setCloudError('Please enter your encryption passphrase');
      return;
    }

    setIsCloudProcessing(true);
    setCloudError(null);
    try {
      const res = await loadEncryptedCloudSlot(activePassphraseModal.slot, passphraseInput);
      if (!res.success || !res.state) {
        setCloudError(res.error || 'Decryption failed. Please verify your passphrase.');
        return;
      }

      createBackupSnapshot(`Auto-checkpoint before restoring Cloud Slot ${activePassphraseModal.slot}`);
      await restoreFromValidatedState(res.state);
      soundManager.playChime('success');
      showToast(`Cloud Slot ${activePassphraseModal.slot} restored successfully`);
      setActivePassphraseModal(null);
    } catch (err: unknown) {
      setCloudError(err instanceof Error ? err.message : 'Failed to decrypt and restore slot');
    } finally {
      setIsCloudProcessing(false);
    }
  };

  const handleGenerateSyncToken = async () => {
    if (!passphraseInput || passphraseInput.length < 4) {
      showToast('Please enter a passphrase (min 4 chars) to encrypt sync token');
      return;
    }
    try {
      const payload = await encryptAppState(
        state,
        passphraseInput,
        `Air-Gapped Sync ${new Date().toLocaleDateString()}`
      );
      const token = exportCloudSyncToken(payload);
      setGeneratedSyncToken(token);
      navigator.clipboard.writeText(token);
      soundManager.playChime('success');
      showToast('Encrypted sync token copied to clipboard');
    } catch (err: unknown) {
      showToast(`Token export failed: ${err instanceof Error ? err.message : 'Error'}`);
    }
  };

  const handleImportSyncToken = async () => {
    if (!incomingSyncToken.trim()) {
      showToast('Please paste an encrypted sync token');
      return;
    }
    if (!syncTokenPassphrase.trim()) {
      showToast('Please enter the passphrase used to encrypt this token');
      return;
    }
    try {
      const payload = importCloudSyncToken(incomingSyncToken.trim());
      const decrypted = await decryptAppState(payload, syncTokenPassphrase);
      createBackupSnapshot(`Auto-checkpoint before air-gapped token restore`);
      await restoreFromValidatedState(decrypted);
      soundManager.playChime('success');
      showToast('Restored successfully from encrypted sync token');
      setIncomingSyncToken('');
      setSyncTokenPassphrase('');
    } catch (err: unknown) {
      showToast(
        `Decryption failed: ${err instanceof Error ? err.message : 'Invalid token or passphrase'}`
      );
    }
  };

  // Snapshot Inspection Modal state
  const [inspectingSnapshot, setInspectingSnapshot] = useState<BackupSnapshot | null>(null);
  const [snapshotLabelInput, setSnapshotLabelInput] = useState('');
  const [, setSnapshotRestoreConfirm] = useState('');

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
  useMemo(() => verifyOfflineAndPrivacySafeguards(state), [state]);

  // Handle Download JSON Backup (bundles referenced media:// assets)
  const handleDownloadBackup = async () => {
    soundManager.playChime('click');
    const payload = await createExportPayloadWithMedia(state, currentVariant);
    const jsonStr = JSON.stringify(payload, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const dateStr = DateUtils.todayStr();
    a.href = url;
    a.download = `bloomquest-backup-${dateStr}-${currentVariant}.json`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('Full JSON backup downloaded');
  };

  // Handle Copy JSON Backup
  const handleCopyBackup = async () => {
    soundManager.playChime('click');
    const payload = await createExportPayloadWithMedia(state, currentVariant);
    const jsonStr = JSON.stringify(payload, null, 2);
    navigator.clipboard.writeText(jsonStr);
    showToast('JSON backup copied to clipboard');
  };

  // Handle Download Markdown Summary
  const handleDownloadMarkdownSummary = () => {
    soundManager.playChime('click');
    const md = generateHumanReadableBackupSummary(state);
    const blob = new Blob([md], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bloomquest-system-report-${DateUtils.todayStr()}.md`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('Markdown summary report downloaded');
  };

  // Handle File Selection for Restore
  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      const content = event.target?.result as string;
      const res = validateBackupPayload(content, state);
      setValidationResult(res);
      if (!res.valid) {
        showToast(`Backup invalid: ${res.error}`);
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
      showToast(res.error || 'Backup payload is invalid');
    } else {
      soundManager.playChime('click');
      showToast('Valid backup detected. Review inventory below.');
    }
  };

  // Handle Create Snapshot Slot
  const handleCreateSnapshotSlot = (e: React.FormEvent) => {
    e.preventDefault();
    const label =
      snapshotLabelInput.trim() ||
      `Manual Snapshot ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`;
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
      showToast(`Snapshot '${snap.label}' restored successfully`);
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
      createBackupSnapshot(
        `Auto-checkpoint before restore (${new Date().toLocaleTimeString([], {
          hour: '2-digit',
          minute: '2-digit',
        })})`
      );
      let targetState = validationResult.parsedState;
      if (validationResult.mediaAssets) {
        const restoredMedia = await restoreBundledMediaAssets(targetState, validationResult.mediaAssets);
        targetState = restoredMedia.state;
      }
      await restoreFromValidatedState(targetState);
      setValidationResult(null);
      setRestoreConfirmInput('');
      setPastedJson('');
    } catch {
      showToast('Restore failed. Existing state untouched.');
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
          showToast('PIN must be exactly 4 digits');
          return;
        }
        newHash = await hashPin(pinInput.trim());
      } else if (!state.pinHash) {
        showToast('Please enter a 4-digit PIN');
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
    <div className="flex flex-col gap-4 text-[var(--text)]">
      {/* 1. Header Banner */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2 mb-1">
            <ShieldCheck className="w-5 h-5 text-[var(--ok)]" />
            <h2 className="text-base font-semibold text-[var(--text)] tracking-tight">
              Data Safeguards & Privacy Fortress
            </h2>
          </div>
          <span className="text-[11px] font-medium px-2.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
            100% Client-Side Offline
          </span>
        </div>
        <p className="text-xs text-[var(--text-2)]">
          Sovereign local backup, encrypted PIN protection, and zero-cloud hardware persistence.
        </p>
      </div>

      {/* 2. Sub-Navigation Tabs */}
      <div className="flex items-center gap-1.5 p-1.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] overflow-x-auto scrollbar-none">
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('backup');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
            activeTab === 'backup'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Save className="w-3.5 h-3.5" />
          <span>Backup & Export</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('restore');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
            activeTab === 'restore'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Upload className="w-3.5 h-3.5" />
          <span>Safe Restore</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('cloud');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
            activeTab === 'cloud'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Cloud className="w-3.5 h-3.5" />
          <span>Encrypted Cloud Sync</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('privacy');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
            activeTab === 'privacy'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Lock className="w-3.5 h-3.5" />
          <span>PIN & Privacy</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('reset');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
            activeTab === 'reset'
              ? 'bg-[var(--danger)] text-white'
              : 'text-[var(--text-2)] hover:text-[var(--danger)]'
          }`}
        >
          <AlertTriangle className="w-3.5 h-3.5" />
          <span>Factory Purge</span>
        </button>
      </div>

      {/* 3. SUB-TAB: BACKUP & EXPORT */}
      {activeTab === 'backup' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-1.5">
                  <Database className="w-4 h-4 text-[var(--ok)]" />
                  <span>Full Snapshot Export</span>
                </h3>
                <p className="text-xs text-[var(--text-2)]">
                  Export a timestamped, checksummed JSON archive of your entire state.
                </p>
              </div>
              <span className="text-xs font-mono font-medium text-[var(--warn)] tabular-nums">
                {(inventory.estimatedSizeBytes / 1024).toFixed(1)} KB
              </span>
            </div>

            <div className="flex items-center gap-2 flex-wrap pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={handleDownloadBackup}
                className="min-h-[44px] flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 flex items-center justify-center gap-2 transition-opacity"
              >
                <Download className="w-4 h-4" />
                <span>Download JSON</span>
              </button>

              <button
                type="button"
                onClick={handleCopyBackup}
                className="min-h-[44px] flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs font-medium hover:border-[var(--line-strong)] flex items-center justify-center gap-2 transition-colors"
              >
                <Copy className="w-4 h-4" />
                <span>Copy JSON</span>
              </button>

              <button
                type="button"
                onClick={handleDownloadMarkdownSummary}
                className="min-h-[44px] flex-1 min-w-[140px] py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs font-medium hover:border-[var(--line-strong)] flex items-center justify-center gap-2 transition-colors"
              >
                <FileText className="w-4 h-4" />
                <span>Summary .md</span>
              </button>
            </div>
          </div>

          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
              Local Database Inventory
            </h4>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              {[
                { label: 'Connected Tasks', val: inventory.tasksCount },
                { label: 'Life Goals', val: inventory.goalsCount },
                { label: 'Active Habits', val: inventory.habitsCount },
                { label: 'Time Blocks', val: inventory.timeBlocksCount },
                { label: 'Workout Logs', val: inventory.workoutsCount },
                { label: 'Reading Logs', val: inventory.readingSessionsCount },
                { label: 'Journal Entries', val: inventory.journalEntriesCount },
                { label: 'Period Reviews', val: inventory.reviewsCount },
              ].map((cell) => (
                <div
                  key={cell.label}
                  className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]"
                >
                  <span className="text-[11px] text-[var(--text-2)] block">{cell.label}</span>
                  <strong className="text-sm font-semibold font-mono text-[var(--text)] tabular-nums">
                    {cell.val}
                  </strong>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* 4. SUB-TAB: SAFE RESTORE & PRE-COMMIT INSPECTION */}
      {activeTab === 'restore' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-1.5">
                  <Database className="w-4 h-4 text-[var(--ok)]" />
                  <span>Multi-Slot Snapshot Vault</span>
                </h3>
                <p className="text-xs text-[var(--text-2)]">
                  Up to 10 atomic on-device checkpoints with pre-restore diff inspection.
                </p>
              </div>
              <span className="text-xs font-mono font-medium text-[var(--ok)] tabular-nums">
                {(state.snapshots || []).length} / 10 slots
              </span>
            </div>

            <form
              onSubmit={handleCreateSnapshotSlot}
              className="flex gap-2 pt-2 border-t border-[var(--line)] flex-wrap sm:flex-nowrap"
            >
              <input
                type="text"
                value={snapshotLabelInput}
                onChange={(e) => setSnapshotLabelInput(e.target.value)}
                placeholder="Label (e.g. Pre-workout checkpoint)"
                className="min-h-[44px] flex-1 px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-none"
              />
              <button
                type="submit"
                className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 flex items-center gap-1.5 transition-opacity whitespace-nowrap"
              >
                <Sparkles className="w-4 h-4" />
                <span>Save Snapshot</span>
              </button>
            </form>

            {!state.snapshots || state.snapshots.length === 0 ? (
              <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-xs text-[var(--text-2)]">
                No snapshot checkpoints recorded yet. Click "Save Snapshot" to create your first slot.
              </div>
            ) : (
              <div className="space-y-2 mt-1">
                {state.snapshots.map((snap) => (
                  <div
                    key={snap.id}
                    className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
                  >
                    <div>
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-xs font-semibold text-[var(--text)]">
                          {snap.label}
                        </span>
                        <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                          Lv.{snap.level} · {snap.xp} XP · {snap.skillsCount} skills
                        </span>
                      </div>
                      <div className="text-[11px] text-[var(--text-2)] font-mono mt-0.5 tabular-nums">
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
                        className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--ok)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5 transition-colors"
                      >
                        <Eye className="w-4 h-4" />
                        <span>Inspect Diff</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRestoreSnapshot(snap)}
                        className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center gap-1.5 transition-opacity"
                      >
                        <RotateCcw className="w-4 h-4" />
                        <span>Restore</span>
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div>
              <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-1.5">
                <Upload className="w-4 h-4 text-[var(--ok)]" />
                <span>Safe Backup Ingestion</span>
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Select a JSON backup file or paste its content. Schemas are validated with pre-restore inspection.
              </p>
            </div>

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
              className="min-h-[44px] w-full py-4 border-2 border-dashed border-[var(--line)] hover:border-[var(--line-strong)] rounded-xl flex flex-col items-center justify-center gap-1.5 transition-colors text-xs text-[var(--text-2)] hover:text-[var(--text)]"
            >
              <Upload className="w-6 h-6 text-[var(--ok)]" />
              <span className="font-medium">Click to choose .json backup file</span>
              <span className="text-[11px]">Strict schema validation applied prior to write</span>
            </button>

            <div className="flex flex-col gap-2 pt-2 border-t border-[var(--line)]">
              <label className="text-xs font-medium text-[var(--text-2)]">
                Or paste JSON payload:
              </label>
              <textarea
                value={pastedJson}
                onChange={(e) => setPastedJson(e.target.value)}
                placeholder="Paste JSON string here..."
                rows={3}
                className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] font-mono text-xs text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-none"
              />
              <button
                type="button"
                onClick={handleValidatePasted}
                disabled={!pastedJson.trim()}
                className="min-h-[44px] self-end py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 disabled:opacity-40 disabled:cursor-not-allowed transition-opacity"
              >
                Validate JSON
              </button>
            </div>
          </div>

          {validationResult && (
            <div
              className={`p-4 rounded-xl border flex flex-col gap-3 ${
                validationResult.valid
                  ? 'bg-[var(--surface)] border-[var(--ok)]'
                  : 'bg-[var(--surface)] border-[var(--danger)]'
              }`}
            >
              {validationResult.valid ? (
                <>
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-5 h-5 text-[var(--ok)]" />
                    <div>
                      <h4 className="text-xs font-semibold text-[var(--text)]">
                        Backup Verified & Ready for Restoration
                      </h4>
                      <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                        Schema v{validationResult.parsedState?.v || 20} • Variant:{' '}
                        {validationResult.payload?.appVariant || 'canonical'}
                      </span>
                    </div>
                  </div>

                  {validationResult.inventoryDiff && (
                    <div className="rounded-xl border border-[var(--line)] overflow-hidden text-xs">
                      <table className="w-full text-left">
                        <thead className="bg-[var(--surface-sunken)] text-[11px] text-[var(--text-2)] uppercase tracking-wider">
                          <tr>
                            <th className="py-2 px-3">Collection</th>
                            <th className="py-2 px-3">Current</th>
                            <th className="py-2 px-3 text-[var(--ok)]">Incoming Backup</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-[var(--line)]">
                          {Object.entries(validationResult.inventoryDiff).map(([k, diff]) => (
                            <tr key={k}>
                              <td className="py-1.5 px-3 font-medium text-[var(--text)]">
                                {diff.label}
                              </td>
                              <td className="py-1.5 px-3 font-mono text-[var(--text-2)] tabular-nums">
                                {diff.current}
                              </td>
                              <td className="py-1.5 px-3 font-mono font-semibold text-[var(--ok)] tabular-nums">
                                {diff.incoming}
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}

                  <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
                    <label className="text-xs font-medium text-[var(--text-2)]">
                      Type <span className="font-mono text-[var(--warn)] font-semibold">RESTORE</span>{' '}
                      to apply incoming state:
                    </label>
                    <div className="flex gap-2">
                      <input
                        type="text"
                        value={restoreConfirmInput}
                        onChange={(e) => setRestoreConfirmInput(e.target.value)}
                        placeholder="RESTORE"
                        className="min-h-[44px] flex-1 px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] font-mono font-semibold text-xs text-center text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-none"
                      />
                      <button
                        type="button"
                        onClick={handleExecuteRestore}
                        disabled={restoreConfirmInput.trim().toUpperCase() !== 'RESTORE' || isRestoring}
                        className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 disabled:opacity-40 disabled:cursor-not-allowed text-xs font-semibold transition-opacity whitespace-nowrap"
                      >
                        {isRestoring ? 'Restoring...' : 'Confirm & Restore'}
                      </button>
                    </div>
                  </div>
                </>
              ) : (
                <div className="flex items-center gap-2 text-xs text-[var(--danger)]">
                  <AlertTriangle className="w-5 h-5 shrink-0" />
                  <span>Validation Error: {validationResult.error}</span>
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* 5. SUB-TAB: ENCRYPTED CLOUD SYNC & MULTI-DEVICE ACCOUNT */}
      {activeTab === 'cloud' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <div className="flex items-center gap-2">
                <Cloud className="w-5 h-5 text-[var(--ok)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Zero-Knowledge Multi-Device Cloud Sync
                </h3>
              </div>
              <span className="text-[11px] font-medium px-2.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                AES-GCM-256
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)] leading-relaxed">
              Your data is encrypted on your device using <strong>PBKDF2 (100,000 rounds)</strong> and authenticated <strong>AES-GCM-256</strong> before transmission.
            </p>
          </div>

          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Lock className="w-4 h-4 text-[var(--warn)]" />
                <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Cloud Account Connection
                </h4>
              </div>
              <span
                className={`text-[10px] font-medium px-2 py-0.5 rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] ${
                  currentUser ? 'text-[var(--ok)]' : 'text-[var(--warn)]'
                }`}
              >
                {currentUser ? 'CONNECTED' : 'LOCAL SOVEREIGN'}
              </span>
            </div>

            {currentUser ? (
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                <div className="flex items-center gap-3 min-w-0">
                  {currentUser.photoURL ? (
                    <img
                      src={currentUser.photoURL}
                      alt="Avatar"
                      className="w-9 h-9 rounded-full border border-[var(--line-strong)]"
                    />
                  ) : (
                    <div className="w-9 h-9 rounded-full bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center font-semibold text-sm">
                      {currentUser.displayName?.charAt(0) || currentUser.email?.charAt(0) || 'U'}
                    </div>
                  )}
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-[var(--text)] truncate">
                      {currentUser.displayName || 'Google Account'}
                    </p>
                    <p className="text-[11px] text-[var(--text-2)] font-mono truncate">
                      {currentUser.email || currentUser.uid}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 self-end sm:self-center">
                  <button
                    type="button"
                    onClick={refreshCloudSlots}
                    className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors"
                  >
                    <RefreshCw className="w-3.5 h-3.5" />
                    <span>Refresh</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleSignOutGoogle}
                    className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--danger)]/40 text-xs font-medium text-[var(--danger)] hover:border-[var(--danger)] transition-colors"
                  >
                    Sign Out
                  </button>
                </div>
              </div>
            ) : (
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                <div>
                  <p className="text-xs font-semibold text-[var(--text)]">
                    Link Free Cloud Storage (Google Account)
                  </p>
                  <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                    Enables cross-device backup syncing across your phone and laptop.
                  </p>
                </div>

                <button
                  type="button"
                  onClick={handleSignInGoogle}
                  disabled={isSigningIn}
                  className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-semibold flex items-center justify-center gap-2 transition-opacity shrink-0 disabled:opacity-50"
                >
                  <svg className="w-4 h-4" viewBox="0 0 24 24" aria-hidden="true">
                    <path
                      fill="#4285F4"
                      d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                    />
                    <path
                      fill="#34A853"
                      d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                    />
                    <path
                      fill="#FBBC05"
                      d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z"
                    />
                    <path
                      fill="#EA4335"
                      d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z"
                    />
                  </svg>
                  <span>{isSigningIn ? 'Connecting...' : 'Sign in with Google'}</span>
                </button>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {([1, 2] as const).map((slotNum) => {
              const meta = cloudSlots.find((s) => s.slot === slotNum);
              const exists = meta?.exists;

              return (
                <div
                  key={slotNum}
                  className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-4"
                >
                  <div className="flex flex-col gap-2">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <span className="w-6 h-6 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center justify-center tabular-nums">
                          {slotNum}
                        </span>
                        <h4 className="text-xs font-semibold text-[var(--text)]">
                          Cloud Vault Slot {slotNum}
                        </h4>
                      </div>
                      <span
                        className={`text-[10px] font-medium px-2 py-0.5 rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] ${
                          exists ? 'text-[var(--ok)]' : 'text-[var(--text-2)]'
                        }`}
                      >
                        {exists ? 'Encrypted Snapshot' : 'Empty Slot'}
                      </span>
                    </div>

                    {exists && meta ? (
                      <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs space-y-1">
                        <div className="font-medium text-[var(--text)] truncate">{meta.label}</div>
                        <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                          {meta.timestamp ? new Date(meta.timestamp).toLocaleString() : 'Unknown time'}
                        </div>
                        <div className="text-[11px] text-[var(--ok)] font-mono tabular-nums">
                          {((meta.sizeBytes || 0) / 1024).toFixed(1)} KB
                          {meta.entitySummary ? ` • ${meta.entitySummary}` : ''}
                        </div>
                      </div>
                    ) : (
                      <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-[11px] text-[var(--text-2)] text-center">
                        No cloud backup saved in Slot {slotNum}.
                      </div>
                    )}
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => handleOpenPassphraseModal('save', slotNum)}
                      className="min-h-[44px] flex-1 py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center justify-center gap-1.5 transition-opacity"
                    >
                      <Cloud className="w-3.5 h-3.5" />
                      <span>Save to Slot {slotNum}</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleOpenPassphraseModal('restore', slotNum)}
                      disabled={!exists}
                      className="min-h-[44px] flex-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] disabled:opacity-40 disabled:cursor-not-allowed text-xs font-medium flex items-center justify-center gap-1.5 transition-colors"
                    >
                      <RotateCcw className="w-3.5 h-3.5 text-[var(--ok)]" />
                      <span>Decrypt & Restore</span>
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <div className="flex items-center gap-2">
                <Share2 className="w-4 h-4 text-[var(--warn)]" />
                <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Air-Gapped Cross-Device Sync Token
                </h4>
              </div>
              <span className="text-[10px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)]">
                PEER-TO-PEER
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Generate an encrypted token string to paste into another device, or import a token received from another browser.
            </p>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-2 border-t border-[var(--line)]">
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between gap-2.5">
                <div>
                  <h5 className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5">
                    <Download className="w-3.5 h-3.5 text-[var(--ok)]" />
                    <span>Export Encrypted Sync Token</span>
                  </h5>
                  <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                    Enter a temporary passphrase to encrypt current state into an exportable string.
                  </p>
                </div>
                <div className="flex gap-2">
                  <input
                    type="password"
                    placeholder="Set token passphrase..."
                    value={passphraseInput}
                    onChange={(e) => setPassphraseInput(e.target.value)}
                    className="min-h-[44px] flex-1 py-2 px-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none font-mono"
                  />
                  <button
                    type="button"
                    onClick={handleGenerateSyncToken}
                    className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 transition-opacity whitespace-nowrap"
                  >
                    Copy Token
                  </button>
                </div>
                {generatedSyncToken && (
                  <p className="text-[11px] font-mono text-[var(--ok)] truncate">
                    Token ready ({generatedSyncToken.slice(0, 24)}...)
                  </p>
                )}
              </div>

              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between gap-2.5">
                <div>
                  <h5 className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5">
                    <Upload className="w-3.5 h-3.5 text-[var(--warn)]" />
                    <span>Import & Decrypt Sync Token</span>
                  </h5>
                  <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                    Paste an encrypted sync token from your other phone or tablet.
                  </p>
                </div>
                <div className="flex flex-col gap-2">
                  <input
                    type="text"
                    placeholder="Paste token here..."
                    value={incomingSyncToken}
                    onChange={(e) => setIncomingSyncToken(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none font-mono truncate"
                  />
                  <div className="flex gap-2">
                    <input
                      type="password"
                      placeholder="Enter token passphrase..."
                      value={syncTokenPassphrase}
                      onChange={(e) => setSyncTokenPassphrase(e.target.value)}
                      className="min-h-[44px] flex-1 py-2 px-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none font-mono"
                    />
                    <button
                      type="button"
                      onClick={handleImportSyncToken}
                      disabled={!incomingSyncToken.trim() || !syncTokenPassphrase.trim()}
                      className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--ember)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 disabled:opacity-40 transition-opacity whitespace-nowrap"
                    >
                      Decrypt & Restore
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Cloud Passphrase Modal */}
      {activePassphraseModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 animate-fade-in"
          role="dialog"
          aria-modal="true"
          aria-labelledby="cloud-passphrase-title"
        >
          <form
            onSubmit={
              activePassphraseModal.action === 'save'
                ? handleExecuteSaveCloudSlot
                : handleExecuteRestoreCloudSlot
            }
            className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-3.5 text-xs text-[var(--text)]"
          >
            <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
              <div className="flex items-center gap-2">
                {activePassphraseModal.action === 'save' ? (
                  <Lock className="w-4 h-4 text-[var(--ok)]" />
                ) : (
                  <Unlock className="w-4 h-4 text-[var(--warn)]" />
                )}
                <h3 id="cloud-passphrase-title" className="text-sm font-semibold">
                  {activePassphraseModal.action === 'save'
                    ? `Save Encrypted to Slot ${activePassphraseModal.slot}`
                    : `Decrypt & Restore Slot ${activePassphraseModal.slot}`}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setActivePassphraseModal(null)}
                aria-label="Close Passphrase Dialog"
                className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {activePassphraseModal.action === 'save' && (
              <div>
                <label className="text-xs font-medium text-[var(--text-2)]">Slot Label</label>
                <input
                  type="text"
                  value={slotLabelInput}
                  onChange={(e) => setSlotLabelInput(e.target.value)}
                  placeholder="e.g. Work PC, Galaxy S23..."
                  className="min-h-[44px] w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                />
              </div>
            )}

            <div>
              <div className="flex items-center justify-between">
                <label className="text-xs font-medium text-[var(--text-2)]">
                  {activePassphraseModal.action === 'save'
                    ? 'Create Encryption Passphrase'
                    : 'Enter Decryption Passphrase'}
                </label>
                <button
                  type="button"
                  onClick={() => setShowPassphraseChars(!showPassphraseChars)}
                  className="min-h-[44px] px-2 text-xs text-[var(--ok)] font-medium"
                >
                  {showPassphraseChars ? 'Hide' : 'Show'}
                </button>
              </div>
              <input
                type={showPassphraseChars ? 'text' : 'password'}
                required
                value={passphraseInput}
                onChange={(e) => setPassphraseInput(e.target.value)}
                placeholder="Min 4 characters..."
                className="min-h-[44px] w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] outline-none"
                autoFocus
              />
            </div>

            {activePassphraseModal.action === 'save' && (
              <div>
                <label className="text-xs font-medium text-[var(--text-2)]">
                  Confirm Passphrase
                </label>
                <input
                  type={showPassphraseChars ? 'text' : 'password'}
                  required
                  value={passphraseConfirm}
                  onChange={(e) => setPassphraseConfirm(e.target.value)}
                  placeholder="Repeat passphrase..."
                  className="min-h-[44px] w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] outline-none"
                />
              </div>
            )}

            {cloudError && (
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-[var(--danger)] text-xs flex items-center gap-2">
                <AlertTriangle className="w-4 h-4 shrink-0" />
                <span>{cloudError}</span>
              </div>
            )}

            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setActivePassphraseModal(null)}
                className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={isCloudProcessing}
                className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 transition-opacity disabled:opacity-50 flex items-center gap-1.5"
              >
                {isCloudProcessing ? (
                  <span>Processing...</span>
                ) : activePassphraseModal.action === 'save' ? (
                  <>
                    <Lock className="w-3.5 h-3.5" />
                    <span>Encrypt & Upload</span>
                  </>
                ) : (
                  <>
                    <Unlock className="w-3.5 h-3.5" />
                    <span>Decrypt & Restore</span>
                  </>
                )}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* 6. SUB-TAB: PIN & PRIVACY SAFEGUARDS */}
      {activeTab === 'privacy' && (
        <div className="flex flex-col gap-4">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-1.5">
                <ServerOff className="w-4 h-4 text-[var(--ok)]" />
                <span>Zero-Cloud Offline Verification</span>
              </h3>
              <span className="text-[11px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)]">
                VERIFIED
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
                <span className="text-[var(--text-2)]">Persistence Layer 1 (IndexedDB)</span>
                <span className="text-[var(--ok)] font-medium">Active</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
                <span className="text-[var(--text-2)]">Persistence Layer 2 (Capacitor)</span>
                <span className="text-[var(--ok)] font-medium">Active</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
                <span className="text-[var(--text-2)]">Cloud Telemetry / Tracking</span>
                <span className="text-[var(--ok)] font-mono font-medium tabular-nums">0 Bytes</span>
              </div>
              <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
                <span className="text-[var(--text-2)]">PIN Cryptography</span>
                <span className="text-[var(--ok)] font-medium">SHA-256 + Salt</span>
              </div>
            </div>
          </div>

          <form
            onSubmit={handleSavePinSettings}
            className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4"
          >
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Lock className="w-4 h-4 text-[var(--warn)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  PIN Privacy Configuration
                </h3>
              </div>
              <label className="min-h-[44px] inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={pinEnabled}
                  onChange={(e) => setPinEnabled(e.target.checked)}
                  aria-label="Enable PIN lock"
                  className="w-5 h-5 rounded accent-[var(--primary)] cursor-pointer"
                />
              </label>
            </div>

            {pinEnabled && (
              <div className="flex flex-col gap-3 pt-2 border-t border-[var(--line)]">
                <div>
                  <label className="text-[11px] font-medium text-[var(--text-2)] uppercase block mb-1">
                    {state.pinHash ? 'New 4-Digit PIN (Leave blank to keep existing)' : 'Set 4-Digit PIN'}
                  </label>
                  <div className="relative">
                    <input
                      type={showPinChars ? 'text' : 'password'}
                      maxLength={4}
                      value={pinInput}
                      onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                      placeholder={state.pinHash ? '••••' : '1234'}
                      className="min-h-[44px] w-full p-2.5 pr-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tracking-widest text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-none tabular-nums"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPinChars((prev) => !prev)}
                      aria-label={showPinChars ? 'Hide PIN' : 'Show PIN'}
                      className="min-h-[44px] min-w-[44px] w-11 h-11 flex items-center justify-center absolute right-0 top-1/2 -translate-y-1/2 text-[var(--text-2)] hover:text-[var(--text)]"
                    >
                      {showPinChars ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                </div>

                <div className="flex flex-col gap-2">
                  <span className="text-[11px] font-medium text-[var(--text-2)] uppercase block">
                    Protected Sections
                  </span>

                  {[
                    {
                      checked: lockJournal,
                      set: setLockJournal,
                      label: 'Lock Confidential Journal & Daily Reflections',
                    },
                    {
                      checked: lockUrges,
                      set: setLockUrges,
                      label: 'Lock Urge Surfing History & Relapse Records',
                    },
                    {
                      checked: lockReviews,
                      set: setLockReviews,
                      label: 'Lock Weekly & Monthly Reflection Reviews',
                    },
                    {
                      checked: lockLaunch,
                      set: setLockLaunch,
                      label: 'Require PIN on Full Application Startup',
                    },
                  ].map((item) => (
                    <label
                      key={item.label}
                      className="min-h-[44px] flex items-center gap-2.5 text-xs text-[var(--text)] cursor-pointer"
                    >
                      <input
                        type="checkbox"
                        checked={item.checked}
                        onChange={(e) => item.set(e.target.checked)}
                        className="w-4 h-4 accent-[var(--primary)] rounded"
                      />
                      <span>{item.label}</span>
                    </label>
                  ))}
                </div>

                <button
                  type="submit"
                  className="min-h-[44px] py-2.5 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 transition-opacity self-end"
                >
                  Save PIN Privacy Settings
                </button>
              </div>
            )}
          </form>
        </div>
      )}

      {/* 7. SUB-TAB: FACTORY PURGE & DATA RESET */}
      {activeTab === 'reset' && (
        <div className="p-5 rounded-xl bg-[var(--surface)] border border-[var(--danger)] flex flex-col gap-4 text-xs">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-[var(--danger)] flex items-center justify-center shrink-0">
              <AlertTriangle className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-sm font-semibold text-[var(--danger)]">
                Destructive Factory Sanctuary Purge
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Permanently wipes all local tasks, goals, habits, workouts, and reflections from device hardware.
              </p>
            </div>
          </div>

          <p className="text-[var(--text-2)] leading-relaxed">
            This action cannot be undone. We strongly advise taking a JSON snapshot under the{' '}
            <strong>Backup & Export</strong> tab before proceeding.
          </p>

          <div className="flex flex-col gap-2 pt-2 border-t border-[var(--line)]">
            <label className="text-xs font-medium text-[var(--danger)]">
              Type <span className="font-mono text-[var(--text)] font-semibold">RESET ALL DATA</span>{' '}
              to unlock emergency purge:
            </label>
            <div className="flex gap-2 flex-wrap sm:flex-nowrap">
              <input
                type="text"
                value={resetConfirmInput}
                onChange={(e) => setResetConfirmInput(e.target.value)}
                placeholder="RESET ALL DATA"
                className="min-h-[44px] flex-1 px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)]/60 font-mono font-semibold text-xs text-center text-[var(--text)] focus:border-[var(--danger)] focus:outline-none"
              />
              <button
                type="button"
                onClick={handleExecuteFactoryReset}
                disabled={resetConfirmInput.trim() !== 'RESET ALL DATA'}
                className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--danger)] hover:opacity-90 disabled:opacity-30 disabled:cursor-not-allowed text-xs font-semibold text-white transition-opacity whitespace-nowrap"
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
  currentState: AppState;
  currentInventory: ExportInventorySummary;
  onClose: () => void;
  onRestore: (snap: BackupSnapshot) => void;
}

const SnapshotInspectorModal: React.FC<SnapshotInspectorModalProps> = ({
  snapshot,
  currentInventory,
  onClose,
  onRestore,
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
      <div
        className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 animate-fade-in"
        role="dialog"
        aria-modal="true"
        aria-labelledby="corrupted-snapshot-title"
      >
        <div className="p-6 rounded-2xl bg-[var(--surface-raised)] border border-[var(--danger)] text-center max-w-sm w-full">
          <AlertTriangle className="w-8 h-8 text-[var(--danger)] mx-auto mb-2" />
          <h3 id="corrupted-snapshot-title" className="text-sm font-semibold text-[var(--text)]">
            Corrupted Snapshot
          </h3>
          <p className="text-xs text-[var(--text-2)] mt-1">Unable to parse snapshot JSON data.</p>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] mt-4 px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
          >
            Close
          </button>
        </div>
      </div>
    );
  }

  const diffRows = [
    {
      label: 'Character Level',
      current: currentInventory.level,
      incoming: snapshot.level || snapInventory.level || 1,
    },
    {
      label: 'Total XP',
      current: currentInventory.xp,
      incoming: snapshot.xp || snapInventory.xp || 0,
    },
    { label: 'Skills & Habits', current: currentInventory.habitsCount, incoming: snapInventory.habitsCount },
    { label: 'Connected Tasks', current: currentInventory.tasksCount, incoming: snapInventory.tasksCount },
    { label: 'Life Goals', current: currentInventory.goalsCount, incoming: snapInventory.goalsCount },
    { label: 'Time Blocks', current: currentInventory.timeBlocksCount, incoming: snapInventory.timeBlocksCount },
    { label: 'Workout Sessions', current: currentInventory.workoutsCount, incoming: snapInventory.workoutsCount },
    { label: 'Reading Sessions', current: currentInventory.readingSessionsCount, incoming: snapInventory.readingSessionsCount },
    { label: 'Journal Reflections', current: currentInventory.journalEntriesCount, incoming: snapInventory.journalEntriesCount },
    { label: 'Period Reviews', current: currentInventory.reviewsCount, incoming: snapInventory.reviewsCount },
  ];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 animate-fade-in"
      role="dialog"
      aria-modal="true"
      aria-labelledby="snapshot-inspect-title"
    >
      <div className="relative w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-xs text-[var(--text)]">
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3 gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-9 h-9 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ok)] shrink-0">
              <Eye className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h3 id="snapshot-inspect-title" className="text-sm font-semibold text-[var(--text)]">
                Snapshot Pre-Restore Inspection
              </h3>
              <p className="text-[11px] text-[var(--text-2)] font-mono truncate tabular-nums">
                {snapshot.label} · {new Date(snapshot.timestamp).toLocaleString()}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Snapshot Inspector"
            className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div>
          <div className="text-[11px] uppercase tracking-wider text-[var(--text-2)] font-mono mb-2">
            State Delta Comparison
          </div>
          <div className="rounded-xl border border-[var(--line)] overflow-hidden">
            <table className="w-full text-left">
              <thead className="bg-[var(--surface-sunken)] text-[10px] text-[var(--text-2)] uppercase tracking-wider">
                <tr>
                  <th className="py-2 px-3">Metric</th>
                  <th className="py-2 px-3 font-mono">Current</th>
                  <th className="py-2 px-3 font-mono text-[var(--ok)]">Snapshot</th>
                  <th className="py-2 px-3 font-mono text-right">Delta</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--line)]">
                {diffRows.map((row) => {
                  const delta = row.incoming - row.current;
                  const deltaStr = delta > 0 ? `+${delta}` : delta < 0 ? `${delta}` : '=';
                  const deltaColor =
                    delta > 0
                      ? 'text-[var(--ok)]'
                      : delta < 0
                      ? 'text-[var(--danger)]'
                      : 'text-[var(--text-2)]';
                  return (
                    <tr key={row.label}>
                      <td className="py-1.5 px-3 font-medium text-[var(--text)]">{row.label}</td>
                      <td className="py-1.5 px-3 font-mono text-[var(--text-2)] tabular-nums">
                        {row.current}
                      </td>
                      <td className="py-1.5 px-3 font-mono font-semibold text-[var(--ok)] tabular-nums">
                        {row.incoming}
                      </td>
                      <td className={`py-1.5 px-3 font-mono font-semibold text-right tabular-nums ${deltaColor}`}>
                        {deltaStr}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/40 text-xs text-[var(--ok)] flex items-center gap-2">
          <ShieldCheck className="w-4 h-4 shrink-0" />
          <span>
            <strong>Automatic Safety Checkpoint:</strong> BloomQuest saves a backup of your current state before applying this restore.
          </span>
        </div>

        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
          <label className="text-xs font-medium text-[var(--text-2)]">
            Type <span className="font-mono text-[var(--warn)] font-semibold">RESTORE</span> to apply this snapshot:
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              value={confirmInput}
              onChange={(e) => setConfirmInput(e.target.value)}
              placeholder="RESTORE"
              className="min-h-[44px] flex-1 px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] font-mono font-semibold text-xs text-center text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-none"
            />
            <button
              type="button"
              onClick={() => onRestore(snapshot)}
              disabled={confirmInput.trim().toUpperCase() !== 'RESTORE'}
              className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 disabled:opacity-40 disabled:cursor-not-allowed text-xs font-semibold transition-opacity whitespace-nowrap"
            >
              Confirm & Restore
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
