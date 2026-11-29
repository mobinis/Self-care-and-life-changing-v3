import React, { useState, useEffect } from 'react';
import {
  X,
  Download,
  CloudUpload,
  CheckCircle2,
  AlertCircle,
  ExternalLink,
  ShieldAlert,
  Loader2,
  FileArchive,
  Smartphone,
  LogOut,
  Info,
  Cpu,
  Bot,
  Cloud,
  Check,
  FileText,
  Database,
  Share2,
  Target,
} from 'lucide-react';
import { User } from 'firebase/auth';
import {
  auth,
  initDriveAuth,
  signInWithGoogleDrive,
  signOutDrive,
  uploadFileToDrive,
  UploadProgress,
  DriveUploadResult,
  getCachedToken,
} from '../../services/googleDriveService';
import { useApp } from '../../context/AppContext';
import {
  getAvailableAiModels,
  AI_SUGGESTED_RESOURCES,
  downloadSuggestedResource,
  exportCopilotSession,
  checkHardwareCapability,
  HardwareCapabilityInfo,
  getSmartModelRecommendation,
} from '../../utils/copilotEngine';
import { soundManager } from '../../utils/soundHaptics';
import { AiModelOption, AiSuggestedDownloadResource } from '../../types';

interface ApkMirrorEntry {
  name: string;
  variant?: string;
  url: string;
  sha256?: string;
  sizeBytes?: number;
  verified?: boolean;
}

interface ApkStatusResponse {
  apkAvailable: boolean;
  apkFileName: string;
  apkVariant?: string;
  apkSize: number;
  apkSha256: string | null;
  apkDownloadUrl: string;
  debugApkAvailable?: boolean;
  debugApkFileName?: string;
  debugApkSize?: number;
  debugApkSha256?: string | null;
  debugApkDownloadUrl?: string;
  legacyDownloadUrl?: string;
  zipAvailable: boolean;
  zipFileName?: string;
  zipDownloadUrl?: string;
  zipSize: number;
  webBundleAvailable?: boolean;
  webBundleFileName?: string;
  webBundleDownloadUrl?: string;
  webBundleSize?: number;
  mirrors?: ApkMirrorEntry[];
  repoUrl?: string;
  actionsUrl?: string;
  releasesUrl?: string;
}

interface ApkExportModalProps {
  isOpen: boolean;
  onClose: () => void;
}

type DownloadsHubTab = 'binaries' | 'models' | 'suggestions';

export const ApkExportModal: React.FC<ApkExportModalProps> = ({ isOpen, onClose }) => {
  const { state, setState, awardXp, showToast, setIsCopilotOpen } = useApp();

  const [activeTab, setActiveTab] = useState<DownloadsHubTab>('binaries');
  const [currentUser, setCurrentUser] = useState<User | null>(auth.currentUser);
  const [isSigningIn, setIsSigningIn] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  // Upload state for Google Drive
  const [isUploading, setIsUploading] = useState(false);
  const [, setUploadTarget] = useState<'apk' | 'zip' | null>(null);
  const [uploadProgress, setUploadProgress] = useState<UploadProgress | null>(null);
  const [uploadSuccess, setUploadSuccess] = useState<DriveUploadResult | null>(null);
  const [uploadError, setUploadError] = useState<string | null>(null);

  // Confirmation dialog state
  const [pendingConfirmAction, setPendingConfirmAction] = useState<{
    target: 'apk' | 'zip';
    fileName: string;
    fileSizeMb: number;
  } | null>(null);

  const [hardwareInfo, setHardwareInfo] = useState<HardwareCapabilityInfo | null>(null);
  const [apkStatus, setApkStatus] = useState<ApkStatusResponse | null>(null);
  const [isLoadingStatus, setIsLoadingStatus] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    setHardwareInfo(checkHardwareCapability());
    let active = true;
    setIsLoadingStatus(true);
    fetch('/api/apk-status', { cache: 'no-store' })
      .then((res) => (res.ok ? res.json() : null))
      .then((data: ApkStatusResponse | null) => {
        if (active && data) {
          setApkStatus(data);
        }
      })
      .catch(() => {
        if (active) setApkStatus(null);
      })
      .finally(() => {
        if (active) setIsLoadingStatus(false);
      });
    return () => {
      active = false;
    };
  }, [isOpen]);

  useEffect(() => {
    const unsubscribe = initDriveAuth(
      (user) => {
        setCurrentUser(user);
        setAuthError(null);
      },
      () => {
        setCurrentUser(null);
      }
    );
    return () => unsubscribe();
  }, []);

  if (!isOpen) return null;

  const selectedModelId = state.selectedAiModelId || 'heuristic-vector';
  const downloadedIds = state.downloadedAiModelIds || ['heuristic-vector'];
  const modelsList = getAvailableAiModels(downloadedIds, selectedModelId);
  const activeModel = modelsList.find((m) => m.id === selectedModelId) || modelsList[0];
  const hardwareRecommendation = hardwareInfo ? getSmartModelRecommendation(hardwareInfo) : null;

  const handleSignIn = async () => {
    setIsSigningIn(true);
    setAuthError(null);
    try {
      const res = await signInWithGoogleDrive();
      if (res) {
        setCurrentUser(res.user);
      }
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Sign-in failed. Please retry.';
      setAuthError(message);
    } finally {
      setIsSigningIn(false);
    }
  };

  const handleSignOut = async () => {
    await signOutDrive();
    setCurrentUser(null);
    setUploadSuccess(null);
  };

  const requestUploadConfirmation = (target: 'apk' | 'zip') => {
    setUploadError(null);
    setUploadSuccess(null);
    if (!getCachedToken()) {
      setAuthError('Please sign in with Google first to grant Drive file upload permission.');
      return;
    }
    if (target === 'apk' && !apkStatus?.apkAvailable) {
      setUploadError(
        'No compiled .apk binary is currently present on the server disk. Upload the Android Source ZIP or build via GitHub Actions first.'
      );
      return;
    }
    const fileName =
      target === 'apk'
        ? apkStatus?.apkFileName || 'Cairn-v3.5.0-release.apk'
        : apkStatus?.zipFileName || 'BloomQuest-v3.5.0-Source-and-AndroidCI.zip';
    const rawBytes = target === 'apk' ? apkStatus?.apkSize || 0 : apkStatus?.zipSize || 5295000;
    const fileSizeMb =
      Number((rawBytes / (1024 * 1024)).toFixed(2)) || (target === 'apk' ? 1.5 : 5.05);
    setPendingConfirmAction({ target, fileName, fileSizeMb });
  };

  const executeConfirmedUpload = async () => {
    if (!pendingConfirmAction) return;
    const { target, fileName } = pendingConfirmAction;
    setPendingConfirmAction(null);

    setIsUploading(true);
    setUploadTarget(target);
    setUploadError(null);
    setUploadSuccess(null);

    try {
      const downloadPath =
        target === 'apk'
          ? apkStatus?.apkDownloadUrl || '/downloads/Cairn-v3.5.0-release.apk'
          : apkStatus?.zipDownloadUrl || '/downloads/BloomQuest-v3.5.0-Source-and-AndroidCI.zip';

      setUploadProgress({
        percent: 0,
        uploadedBytes: 0,
        totalBytes: 0,
        status: `Fetching ${fileName} deliverable...`,
      });

      const fetchRes = await fetch(downloadPath);
      if (!fetchRes.ok) {
        throw new Error(`Failed to load ${fileName} from delivery link: ${fetchRes.statusText}`);
      }

      const blob = await fetchRes.blob();
      const mimeType =
        target === 'apk' ? 'application/vnd.android.package-archive' : 'application/zip';

      const result = await uploadFileToDrive(blob, fileName, mimeType, (progress) => {
        setUploadProgress(progress);
      });

      setUploadSuccess(result);
      soundManager.playChime('levelUp');
    } catch (err: unknown) {
      console.error('Drive upload failed:', err);
      const message = err instanceof Error ? err.message : 'Upload failed due to network error.';
      setUploadError(message);
    } finally {
      setIsUploading(false);
    }
  };

  const handleSelectModel = (model: AiModelOption) => {
    if (model.id !== 'heuristic-vector') {
      showToast(
        'External weights are not bundled in this offline package. View specs on Hugging Face or keep the Built-in Instant Engine.'
      );
      return;
    }
    if (model.id === selectedModelId) return;
    setState((prev) => ({ ...prev, selectedAiModelId: model.id }));
    soundManager.playChime('success');
    showToast(`Active AI engine set: ${model.name}`);
  };

  const handleDownloadResource = (res: AiSuggestedDownloadResource) => {
    soundManager.playChime('success');
    downloadSuggestedResource(res.id, state);
    showToast(`Downloaded ${res.fileName}`);
    awardXp(10, `Downloaded ${res.title}`);
  };

  const handleExportChat = (format: 'markdown' | 'json') => {
    soundManager.playChime('success');
    exportCopilotSession(state.aiChatHistory || [], format);
    showToast(`Exported Copilot transcript as ${format.toUpperCase()}`);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 animate-fade-in"
      role="dialog"
      aria-modal="true"
      aria-labelledby="apk-hub-title"
    >
      <div className="relative w-full max-w-2xl h-[92vh] max-h-[820px] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] text-[var(--text)] overflow-hidden flex flex-col">
        {/* Header */}
        <div className="p-4 border-b border-[var(--line)] bg-[var(--surface)]">
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] flex items-center justify-center shrink-0">
                <Download className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <h2
                    id="apk-hub-title"
                    className="text-base font-semibold tracking-tight text-[var(--text)]"
                  >
                    Downloads & Cloud Hub
                  </h2>
                  <span className="px-2 py-0.5 rounded-lg text-[10px] font-medium uppercase bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                    Offline & Cloud
                  </span>
                </div>
                <p className="text-xs text-[var(--text-2)] mt-0.5">
                  Native Android APK, On-Device Engines, Blueprints & Research
                </p>
              </div>
            </div>

            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors shrink-0"
              aria-label="Close Downloads & Cloud Hub"
              title="Close Hub"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          {/* Navigation Tabs */}
          <div className="flex items-center gap-1.5 mt-3 pt-2.5 border-t border-[var(--line)] overflow-x-auto scrollbar-none">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('binaries');
              }}
              className={`min-h-[44px] flex-1 py-2 px-3 rounded-xl text-xs font-medium transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap ${
                activeTab === 'binaries'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
              }`}
            >
              <Smartphone className="w-4 h-4 shrink-0" />
              <span>APK & Cloud Backup</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('models');
              }}
              className={`min-h-[44px] flex-1 py-2 px-3 rounded-xl text-xs font-medium transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap ${
                activeTab === 'models'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
              }`}
            >
              <Cpu className="w-4 h-4 shrink-0" />
              <span>Download & Change AI</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('suggestions');
              }}
              className={`min-h-[44px] flex-1 py-2 px-3 rounded-xl text-xs font-medium transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap ${
                activeTab === 'suggestions'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
              }`}
            >
              <FileText className="w-4 h-4 shrink-0" />
              <span>AI Suggestions & Links</span>
            </button>
          </div>
        </div>

        {/* TAB 1: APK & CLOUD BACKUP */}
        {activeTab === 'binaries' && (
          <div className="overflow-y-auto flex-1 p-4 space-y-4">
            {/* Explanation Banner */}
            <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text-2)] flex items-start gap-3">
              <Info className="w-5 h-5 text-[var(--warn)] shrink-0 mt-0.5" />
              <div className="space-y-1">
                <span className="font-semibold text-[var(--text)]">
                  Native Android Delivery & Cloud Mirroring
                </span>
                <p>
                  Cairn is packaged as an offline-capable native Android app. Download the ready-to-install signed APK directly to your device, or back up your progress snapshots.
                </p>
              </div>
            </div>

            {/* Direct Device Download Card */}
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <Download className="w-4 h-4 text-[var(--ok)]" />
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                    Device Deliverables (Live Server Status)
                  </h3>
                </div>
                {isLoadingStatus ? (
                  <span className="text-[10px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)]">
                    Checking disk...
                  </span>
                ) : apkStatus?.apkAvailable ? (
                  <span className="text-[10px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)]">
                    APK Built Locally
                  </span>
                ) : (
                  <span className="text-[10px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--warn)]/40 text-[var(--warn)]">
                    APK Requires CI / Android SDK
                  </span>
                )}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                {apkStatus?.apkAvailable ? (
                  <a
                    href={apkStatus.apkDownloadUrl}
                    download={apkStatus.apkFileName}
                    className="min-h-[44px] flex flex-col justify-between p-3 rounded-xl bg-[var(--primary)] border border-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] transition-opacity"
                  >
                    <div className="flex items-center gap-2">
                      <Smartphone className="w-4 h-4 shrink-0" />
                      <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)]">
                        {apkStatus.apkVariant || 'Signed Release APK'}
                      </span>
                    </div>
                    <div className="mt-2 text-left">
                      <p className="text-xs font-semibold leading-tight">{apkStatus.apkFileName}</p>
                      <p className="text-[10px] opacity-85 tabular-nums mt-0.5">
                        {(apkStatus.apkSize / (1024 * 1024)).toFixed(2)} MB • Android 8.0–16 (Native)
                      </p>
                    </div>
                    <div className="mt-2 flex items-center justify-between text-[10px] opacity-85 pt-1.5 border-t border-current/15">
                      <span>Host: Verified Local Disk</span>
                      <Download className="w-3.5 h-3.5" />
                    </div>
                  </a>
                ) : (
                  <a
                    href={
                      apkStatus?.actionsUrl ||
                      'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/native.yml'
                    }
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[44px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)]/40 hover:border-[var(--warn)] text-[var(--text)] transition-colors"
                  >
                    <div className="flex items-center gap-2">
                      <Smartphone className="w-4 h-4 text-[var(--warn)] shrink-0" />
                      <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--warn)]">
                        CI Build Needed
                      </span>
                    </div>
                    <div className="mt-2 text-left">
                      <p className="text-xs font-semibold leading-tight">No Local APK Binary</p>
                      <p className="text-[10px] text-[var(--text-2)] mt-0.5">
                        Android SDK unavailable in container. Build APK via GitHub Actions or Android Studio.
                      </p>
                    </div>
                    <div className="mt-2 flex items-center justify-between text-[10px] text-[var(--warn)] pt-1.5 border-t border-[var(--line)]">
                      <span>Open CI Workflow</span>
                      <ExternalLink className="w-3.5 h-3.5" />
                    </div>
                  </a>
                )}

                <a
                  href={apkStatus?.zipDownloadUrl || '/downloads/BloomQuest-v3.5.0-Source-and-AndroidCI.zip'}
                  download={apkStatus?.zipFileName || 'BloomQuest-v3.5.0-Source-and-AndroidCI.zip'}
                  className="min-h-[44px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] transition-colors"
                >
                  <div className="flex items-center gap-2">
                    <FileArchive className="w-4 h-4 text-[var(--ok)] shrink-0" />
                    <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)]">
                      Full ZIP
                    </span>
                  </div>
                  <div className="mt-2 text-left">
                    <p className="text-xs font-semibold leading-tight">Source &amp; Android CI</p>
                    <p className="text-[10px] text-[var(--text-2)] tabular-nums mt-0.5">
                      {apkStatus?.zipSize
                        ? `${(apkStatus.zipSize / (1024 * 1024)).toFixed(2)} MB`
                        : 'v3.5.0 Source + Native'}
                    </p>
                  </div>
                  <div className="mt-2 flex items-center justify-between text-[10px] text-[var(--text-2)] pt-1.5 border-t border-[var(--line)]">
                    <span>Host: Latest Archive</span>
                    <Download className="w-3.5 h-3.5" />
                  </div>
                </a>

                <a
                  href={apkStatus?.webBundleDownloadUrl || '/downloads/BloomQuest-v3.5.0-Web-and-Docs.zip'}
                  download={apkStatus?.webBundleFileName || 'BloomQuest-v3.5.0-Web-and-Docs.zip'}
                  className="min-h-[44px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] transition-colors"
                >
                  <div className="flex items-center gap-2">
                    <FileArchive className="w-4 h-4 text-[var(--warn)] shrink-0" />
                    <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)]">
                      Offline PWA
                    </span>
                  </div>
                  <div className="mt-2 text-left">
                    <p className="text-xs font-semibold leading-tight">Web &amp; Docs Bundle</p>
                    <p className="text-[10px] text-[var(--text-2)] tabular-nums mt-0.5">
                      {apkStatus?.webBundleSize
                        ? `${(apkStatus.webBundleSize / (1024 * 1024)).toFixed(2)} MB`
                        : 'v3.5.0 Static + Docs'}
                    </p>
                  </div>
                  <div className="mt-2 flex items-center justify-between text-[10px] text-[var(--text-2)] pt-1.5 border-t border-[var(--line)]">
                    <span>Host: Applet Server</span>
                    <Download className="w-3.5 h-3.5" />
                  </div>
                </a>
              </div>

              {/* External Mirrors & Debug Variant */}
              <div className="pt-2.5 border-t border-[var(--line)] space-y-2">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                    External Mirrors & Debug Variant
                  </span>
                  {apkStatus?.debugApkAvailable && apkStatus.debugApkDownloadUrl && (
                    <a
                      href={apkStatus.debugApkDownloadUrl}
                      download={apkStatus.debugApkFileName || 'Cairn-v3.5.0-debug.apk'}
                      className="min-h-[44px] px-2 text-[11px] font-medium text-[var(--ember-text)] hover:underline flex items-center gap-1 tabular-nums"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>
                        Debug APK ({((apkStatus.debugApkSize || 0) / (1024 * 1024)).toFixed(2)} MB)
                      </span>
                    </a>
                  )}
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {apkStatus?.mirrors && apkStatus.mirrors.length > 0 ? (
                    apkStatus.mirrors.map((mirror, idx) => (
                      <a
                        key={`${mirror.name}-${idx}`}
                        href={mirror.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="min-h-[44px] flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] transition-colors"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <ExternalLink className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
                          <span className="truncate">{mirror.name}</span>
                        </div>
                        <span className="text-[10px] text-[var(--text-2)] shrink-0 ml-2">
                          {mirror.variant || 'ZIP Archive'}
                        </span>
                      </a>
                    ))
                  ) : (
                    <>
                      <a
                        href={
                          apkStatus?.releasesUrl ||
                          'https://github.com/mobinis/Self-care-and-life-changing-v3/releases'
                        }
                        target="_blank"
                        rel="noopener noreferrer"
                        className="min-h-[44px] flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] transition-colors"
                      >
                        <div className="flex items-center gap-2">
                          <ExternalLink className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
                          <span>GitHub Releases Host</span>
                        </div>
                        <span className="text-[10px] text-[var(--text-2)]">Tags</span>
                      </a>

                      <a
                        href={
                          apkStatus?.actionsUrl ||
                          'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/native.yml'
                        }
                        target="_blank"
                        rel="noopener noreferrer"
                        className="min-h-[44px] flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] transition-colors"
                      >
                        <div className="flex items-center gap-2">
                          <ExternalLink className="w-3.5 h-3.5 text-[var(--ember-text)] shrink-0" />
                          <span>GitHub Native APK Builder</span>
                        </div>
                        <span className="text-[10px] text-[var(--text-2)]">native.yml</span>
                      </a>
                    </>
                  )}
                </div>

                {apkStatus?.apkAvailable && apkStatus.apkSha256 && (
                  <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 text-[10px] font-mono text-[var(--text-2)]">
                    <div className="truncate tabular-nums">
                      <span className="text-[var(--ok)] font-semibold">Release SHA-256: </span>
                      <span>{apkStatus.apkSha256}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        navigator.clipboard.writeText(apkStatus.apkSha256 || '');
                        showToast('SHA-256 checksum copied to clipboard');
                      }}
                      className="min-h-[44px] px-3 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] shrink-0 font-medium text-xs transition-colors"
                    >
                      Copy
                    </button>
                  </div>
                )}
              </div>
            </div>

            {/* Google Drive Cloud Backup Card */}
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <CloudUpload className="w-4 h-4 text-[var(--ember-text)]" />
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                    Save Directly to Google Drive
                  </h3>
                </div>
                <span className="text-[10px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)]">
                  Cloud Backup
                </span>
              </div>

              {!currentUser ? (
                <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center space-y-3">
                  <p className="text-xs text-[var(--text-2)]">
                    Sign in with your Google Account to back up the APK and deliverables directly into your personal Google Drive with explicit permission.
                  </p>
                  <div className="flex justify-center">
                    <button
                      type="button"
                      onClick={handleSignIn}
                      disabled={isSigningIn}
                      className="min-h-[44px] flex items-center justify-center gap-3 px-5 py-2.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 transition-opacity text-xs font-semibold disabled:opacity-50"
                    >
                      {isSigningIn ? (
                        <Loader2 className="w-4 h-4 animate-spin" />
                      ) : (
                        <Cloud className="w-4 h-4" />
                      )}
                      <span>{isSigningIn ? 'Connecting...' : 'Sign in with Google'}</span>
                    </button>
                  </div>
                </div>
              ) : (
                <div className="space-y-3">
                  <div className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs">
                    <div className="flex items-center gap-2 min-w-0">
                      {currentUser.photoURL ? (
                        <img
                          src={currentUser.photoURL}
                          alt="Account avatar"
                          className="w-7 h-7 rounded-full border border-[var(--line)]"
                        />
                      ) : (
                        <div className="w-7 h-7 rounded-full bg-[var(--primary)] text-[var(--on-primary)] text-center text-xs font-semibold leading-7">
                          {currentUser.displayName?.charAt(0) || 'G'}
                        </div>
                      )}
                      <div className="min-w-0">
                        <p className="font-semibold text-[var(--text)] leading-none truncate">
                          {currentUser.displayName || 'Google User'}
                        </p>
                        <p className="text-[11px] text-[var(--text-2)] leading-tight truncate mt-0.5">
                          {currentUser.email}
                        </p>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={handleSignOut}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] hover:bg-[var(--surface)] transition-colors"
                      aria-label="Sign out of Google Drive"
                      title="Sign Out"
                    >
                      <LogOut className="w-4 h-4" />
                    </button>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => requestUploadConfirmation('apk')}
                      disabled={isUploading || !apkStatus?.apkAvailable}
                      className="min-h-[44px] flex items-center justify-center gap-2 p-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 transition-opacity text-xs font-medium disabled:opacity-50"
                    >
                      <Smartphone className="w-4 h-4" />
                      <span>
                        {apkStatus?.apkAvailable ? 'Upload APK to Drive' : 'APK Unavailable Locally'}
                      </span>
                    </button>

                    <button
                      type="button"
                      onClick={() => requestUploadConfirmation('zip')}
                      disabled={isUploading}
                      className="min-h-[44px] flex items-center justify-center gap-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] transition-colors text-xs font-medium disabled:opacity-50"
                    >
                      <FileArchive className="w-4 h-4 text-[var(--warn)]" />
                      <span>Upload ZIP to Drive</span>
                    </button>
                  </div>
                </div>
              )}

              {/* Upload Progress */}
              {isUploading && uploadProgress && (
                <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] space-y-2">
                  <div className="flex items-center justify-between text-xs font-medium">
                    <span className="flex items-center gap-2 text-[var(--text)]">
                      <Loader2 className="w-4 h-4 animate-spin text-[var(--ember-text)]" />
                      <span>Uploading to Google Drive</span>
                    </span>
                    <span className="text-[var(--ember-text)] tabular-nums">
                      {uploadProgress.percent}%
                    </span>
                  </div>
                  <div className="w-full h-2 rounded-full bg-[var(--surface)] border border-[var(--line)] overflow-hidden">
                    <div
                      className="h-full bg-[var(--primary)] transition-all duration-300"
                      style={{ width: `${uploadProgress.percent}%` }}
                    />
                  </div>
                  <p className="text-[11px] text-[var(--text-2)] text-center">
                    {uploadProgress.status}
                  </p>
                </div>
              )}

              {/* Upload Success */}
              {uploadSuccess && (
                <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/50 space-y-2 text-xs">
                  <div className="flex items-center gap-2 text-[var(--ok)] font-semibold">
                    <CheckCircle2 className="w-4 h-4" />
                    <span>File Saved to Google Drive</span>
                  </div>
                  <p className="text-[11px] text-[var(--text-2)]">
                    '{uploadSuccess.name}' is backed up to your Google Drive.
                  </p>
                  <a
                    href={uploadSuccess.webViewLink}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[44px] inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 transition-opacity font-medium text-xs"
                  >
                    <span>Open in Google Drive</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>
              )}

              {(authError || uploadError) && (
                <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-[var(--danger)] text-xs flex items-start gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <span>{authError || uploadError}</span>
                </div>
              )}
            </div>
          </div>
        )}

        {/* TAB 2: DOWNLOAD & CHANGE AI */}
        {activeTab === 'models' && (
          <div className="overflow-y-auto flex-1 p-4 space-y-4">
            {/* Active Model Indicator & Copilot Jump */}
            <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] flex items-center justify-between gap-3 flex-wrap">
              <div className="flex items-center gap-2.5 min-w-0">
                <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] flex items-center justify-center shrink-0">
                  <Bot className="w-5 h-5" />
                </div>
                <div className="min-w-0">
                  <div className="flex items-center gap-1.5 flex-wrap">
                    <span className="text-xs font-semibold text-[var(--text)]">
                      Currently Active: {activeModel.name}
                    </span>
                    <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] tabular-nums">
                      {activeModel.quantization}
                    </span>
                  </div>
                  <div className="text-[11px] text-[var(--text-2)]">
                    {activeModel.engine === 'instant'
                      ? 'Zero-memory instant vector dispatch'
                      : 'Neural inference engine'}
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  onClose();
                  setIsCopilotOpen(true);
                }}
                className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center gap-1.5 shrink-0 transition-opacity"
              >
                <Bot className="w-4 h-4" />
                <span>Open Copilot</span>
              </button>
            </div>

            {/* Hardware Profile Recommendation */}
            {hardwareRecommendation && (
              <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div className="flex items-center gap-2">
                    <Cpu className="w-4 h-4 text-[var(--warn)]" />
                    <span className="text-xs font-semibold uppercase tracking-wider text-[var(--ok)]">
                      Recommended for Your Hardware
                    </span>
                  </div>
                  <span className="text-[10px] px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--warn)] font-medium border border-[var(--line)]">
                    {hardwareRecommendation.badge}
                  </span>
                </div>
                <p className="text-xs text-[var(--text)] mt-2 leading-relaxed">
                  {hardwareRecommendation.rationale}
                </p>
                <div className="flex items-center gap-2 mt-2.5 pt-2 border-t border-[var(--line)] text-[11px] text-[var(--text-2)] tabular-nums flex-wrap">
                  <span>RAM: ~{hardwareInfo?.deviceMemoryGb || 4} GB</span>
                  <span>•</span>
                  <span>CPU Cores: {hardwareInfo?.cpuCores || 4}</span>
                  <span>•</span>
                  <span>WebGPU: {hardwareInfo?.hasWebGPU ? 'Supported' : 'CPU SIMD'}</span>
                </div>
              </div>
            )}

            {/* Models Catalog */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Built-In Engine & External Reference Specs
                </h3>
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  1 Built-In • {modelsList.length - 1} External
                </span>
              </div>

              {modelsList.map((model) => {
                const isBuiltIn = model.id === 'heuristic-vector';
                const isCurrentActive = model.id === selectedModelId || isBuiltIn;

                return (
                  <div
                    key={model.id}
                    className={`p-4 rounded-xl border transition-colors ${
                      isCurrentActive
                        ? 'border-[var(--line-strong)] bg-[var(--surface)]'
                        : 'border-[var(--line)] bg-[var(--surface)]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h4 className="text-sm font-semibold text-[var(--text)]">{model.name}</h4>
                          {isBuiltIn ? (
                            <span className="px-2 py-0.5 rounded-lg text-[10px] font-medium uppercase bg-[var(--primary)] text-[var(--on-primary)]">
                              Active Built-In
                            </span>
                          ) : (
                            <span className="px-2 py-0.5 rounded-lg text-[10px] font-medium uppercase bg-[var(--surface-sunken)] text-[var(--warn)] border border-[var(--line)]">
                              External Spec
                            </span>
                          )}
                          <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] tabular-nums">
                            {model.quantization}
                          </span>
                          <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] tabular-nums">
                            {model.sizeLabel}
                          </span>
                        </div>

                        <p className="text-xs text-[var(--text-2)] mt-1.5 leading-relaxed">
                          {model.description}
                        </p>

                        <div className="flex items-center gap-3 mt-2 text-[11px] text-[var(--text-2)] flex-wrap">
                          <span className="text-[var(--ok)] font-medium inline-flex items-center gap-1">
                            <Target className="w-3.5 h-3.5 shrink-0" />
                            <span>{model.recommendedFor}</span>
                          </span>
                          <span>•</span>
                          <span className="tabular-nums">Context: {model.contextWindow}</span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center justify-between gap-2 mt-3.5 pt-2.5 border-t border-[var(--line)] flex-wrap">
                      <div className="flex items-center gap-3">
                        <a
                          href={model.huggingFaceUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="min-h-[44px] inline-flex items-center gap-1 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                        >
                          <span>Hugging Face</span>
                          <ExternalLink className="w-3.5 h-3.5" />
                        </a>
                        {model.weightsUrl && (
                          <a
                            href={model.weightsUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="min-h-[44px] inline-flex items-center gap-1 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                          >
                            <span>Safetensors</span>
                            <ExternalLink className="w-3.5 h-3.5" />
                          </a>
                        )}
                      </div>

                      <div className="flex items-center gap-2">
                        {isBuiltIn ? (
                          <button
                            type="button"
                            onClick={() => handleSelectModel(model)}
                            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/40 text-xs font-medium text-[var(--ok)] flex items-center gap-1.5"
                          >
                            <Check className="w-4 h-4" />
                            <span>Running On-Device</span>
                          </button>
                        ) : (
                          <a
                            href={model.huggingFaceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text)] text-xs font-medium flex items-center gap-1.5 transition-colors"
                          >
                            <ExternalLink className="w-3.5 h-3.5 text-[var(--warn)]" />
                            <span>Inspect External Weights</span>
                          </a>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* TAB 3: AI SUGGESTIONS & BLUEPRINTS */}
        {activeTab === 'suggestions' && (
          <div className="overflow-y-auto flex-1 p-4 space-y-4">
            {/* Copilot Dialogue Transcript Card */}
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <div className="flex items-center gap-2">
                  <Share2 className="w-4 h-4 text-[var(--ok)]" />
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
                    Export Active Copilot Transcript
                  </h3>
                </div>
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  {state.aiChatHistory?.length || 0} messages logged
                </span>
              </div>

              <p className="text-xs text-[var(--text-2)] leading-relaxed">
                Download your conversation history, executed tool receipts, and scheduled timeline logs formatted into Markdown or raw JSON.
              </p>

              <div className="flex items-center gap-2 pt-1 flex-wrap">
                <button
                  type="button"
                  onClick={() => handleExportChat('markdown')}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center gap-1.5 transition-opacity"
                >
                  <FileText className="w-4 h-4" />
                  <span>Download Transcript (.md)</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleExportChat('json')}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5 transition-colors"
                >
                  <Database className="w-4 h-4" />
                  <span>Export JSON (.json)</span>
                </button>
              </div>
            </div>

            {/* Curated Action Guides & Scientific Links */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Curated Blueprints & Research Documentation
                </h3>
                <span className="text-[11px] text-[var(--text-2)]">
                  Injected with your live data
                </span>
              </div>

              {AI_SUGGESTED_RESOURCES.map((res) => (
                <div
                  key={res.id}
                  className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h4 className="text-xs font-semibold text-[var(--text)]">{res.title}</h4>
                        <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium uppercase bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                          {res.category}
                        </span>
                        <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]">
                          {res.format.toUpperCase()}
                        </span>
                      </div>

                      <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
                        {res.description}
                      </p>

                      <div className="flex flex-wrap gap-1.5 mt-2">
                        {res.tags.map((t) => (
                          <span
                            key={t}
                            className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[10px] text-[var(--text-2)] font-medium"
                          >
                            #{t}
                          </span>
                        ))}
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => handleDownloadResource(res)}
                      className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium flex items-center gap-1.5 shrink-0 transition-opacity"
                    >
                      <Download className="w-4 h-4" />
                      <span>Download</span>
                    </button>
                  </div>

                  {res.externalGuideUrl && (
                    <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between text-[11px] text-[var(--text-2)]">
                      <span>Source documentation & research</span>
                      <a
                        href={res.externalGuideUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="min-h-[44px] font-medium text-[var(--ok)] hover:underline flex items-center gap-1"
                      >
                        <span>Open Research Link</span>
                        <ExternalLink className="w-3.5 h-3.5" />
                      </a>
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Mandatory Explicit Confirmation Dialog per Google Drive Guidelines */}
        {pendingConfirmAction && (
          <div
            className="absolute inset-0 z-50 bg-black/80 flex items-center justify-center p-6 animate-fade-in"
            role="dialog"
            aria-modal="true"
            aria-labelledby="drive-confirm-title"
          >
            <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--warn)] p-5 text-center space-y-4">
              <div className="w-12 h-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center mx-auto">
                <ShieldAlert className="w-6 h-6" />
              </div>
              <div>
                <h4 id="drive-confirm-title" className="text-sm font-semibold text-[var(--text)]">
                  Confirm Google Drive Upload
                </h4>
                <p className="text-xs text-[var(--text-2)] mt-1.5 tabular-nums">
                  Upload <strong className="text-[var(--text)]">{pendingConfirmAction.fileName}</strong> (
                  {pendingConfirmAction.fileSizeMb} MB) directly into your Google Drive?
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setPendingConfirmAction(null)}
                  className="min-h-[44px] flex-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={executeConfirmedUpload}
                  className="min-h-[44px] flex-1 py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-medium transition-opacity"
                >
                  Confirm & Upload
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
