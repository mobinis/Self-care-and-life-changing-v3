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
  Sparkles,
  Zap,
  Check,
  FileText,
  Database,
  Share2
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
  getCachedToken
} from '../../services/googleDriveService';
import { useApp } from '../../context/AppContext';
import {
  getAvailableAiModels,
  AI_SUGGESTED_RESOURCES,
  downloadSuggestedResource,
  exportCopilotSession,
  checkHardwareCapability,
  HardwareCapabilityInfo,
  getSmartModelRecommendation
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
  zipSize: number;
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
  const [uploadTarget, setUploadTarget] = useState<'apk' | 'zip' | null>(null);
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
  const activeModel = modelsList.find(m => m.id === selectedModelId) || modelsList[0];
  const smartRecommendation = hardwareInfo ? getSmartModelRecommendation(hardwareInfo) : null;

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
      setUploadError('No compiled .apk binary is currently present on the server disk. Upload the Android Source ZIP or build via GitHub Actions first.');
      return;
    }
    const fileName = target === 'apk'
      ? (apkStatus?.apkFileName || 'BloomQuest-v5.apk')
      : 'BloomQuest-Restored-Checkpoint-Android.zip';
    const rawBytes = target === 'apk' ? (apkStatus?.apkSize || 0) : (apkStatus?.zipSize || 9783000);
    const fileSizeMb = Number((rawBytes / (1024 * 1024)).toFixed(2)) || (target === 'apk' ? 1.5 : 9.3);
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
      const downloadPath = target === 'apk'
        ? (apkStatus?.apkDownloadUrl || '/downloads/BloomQuest-v5.apk')
        : '/downloads/BloomQuest-Restored-Checkpoint-Android.zip';

      setUploadProgress({
        percent: 0,
        uploadedBytes: 0,
        totalBytes: 0,
        status: `Fetching ${fileName} deliverable...`
      });

      const fetchRes = await fetch(downloadPath);
      if (!fetchRes.ok) {
        throw new Error(`Failed to load ${fileName} from delivery link: ${fetchRes.statusText}`);
      }

      const blob = await fetchRes.blob();
      const mimeType = target === 'apk'
        ? 'application/vnd.android.package-archive'
        : 'application/zip';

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

  // Select Built-In AI Engine vs External Weights Notice
  const handleSelectModel = (model: AiModelOption) => {
    if (model.id !== 'heuristic-vector') {
      showToast('External weights are not bundled in this offline package. View specs on Hugging Face or keep the Built-in Instant Engine.');
      return;
    }
    if (model.id === selectedModelId) return;
    setState(prev => ({ ...prev, selectedAiModelId: model.id }));
    soundManager.playChime('success');
    showToast(`Active AI Engine Set: ${model.name}`);
  };

  // Download AI Generated Resource / Blueprint
  const handleDownloadResource = (res: AiSuggestedDownloadResource) => {
    soundManager.playChime('success');
    downloadSuggestedResource(res.id, state);
    showToast(`📥 Downloaded ${res.fileName}`);
    awardXp(10, `Downloaded ${res.title}`);
  };

  // Export Copilot Transcript
  const handleExportChat = (format: 'markdown' | 'json') => {
    soundManager.playChime('success');
    exportCopilotSession(state.aiChatHistory || [], format);
    showToast(`📥 Exported AI Copilot Transcript as ${format.toUpperCase()}`);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-2xl h-[92vh] max-h-[820px] rounded-3xl bg-[#161C19] border border-[#384A41] text-[#F4F7F4] shadow-2xl overflow-hidden flex flex-col light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]">
        
        {/* Header */}
        <div className="p-4 border-b border-[#384A41]/70 bg-[#121614] light:bg-white light:border-[#E5E3DA]">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-2xl bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62] flex items-center justify-center text-xl font-bold shadow-inner">
                📥
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-base font-black tracking-tight text-[#F4F7F4] light:text-[#1C221E]">
                    Downloads & Cloud Hub
                  </h2>
                  <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold uppercase bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/40">
                    Offline & Cloud
                  </span>
                </div>
                <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-0.5">
                  Native Android APK • On-Device AI Models • Curated Blueprints & Research
                </p>
              </div>
            </div>

            <button
              onClick={onClose}
              className="p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA]"
              title="Close Hub"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          {/* Navigation Tabs */}
          <div className="flex items-center gap-1.5 mt-3 pt-2 border-t border-[#384A41]/40">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('binaries');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTab === 'binaries'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <Smartphone className="w-3.5 h-3.5" />
              <span>APK & Cloud Backup</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('models');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTab === 'models'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <Cpu className="w-3.5 h-3.5" />
              <span>Download & Change AI</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('suggestions');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTab === 'suggestions'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <FileText className="w-3.5 h-3.5" />
              <span>AI Suggestions & Links</span>
            </button>
          </div>
        </div>

        {/* TAB 1: APK & CLOUD BACKUP */}
        {activeTab === 'binaries' && (
          <div className="overflow-y-auto flex-1 p-4 space-y-4">
            {/* Explanation Banner */}
            <div className="p-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-xs text-[#859A90] flex items-start gap-3 light:bg-white light:border-[#E5E3DA]">
              <Info className="w-5 h-5 text-[#E5A93C] shrink-0 mt-0.5" />
              <div className="space-y-1">
                <span className="font-bold text-[#F4F7F4] light:text-[#1C221E]">
                  Native Android Delivery & Cloud Mirroring
                </span>
                <p>
                  BloomQuest is packaged as a high-performance offline app. Download the ready-to-install Android APK directly to your phone, or back it up to your personal Google Drive account.
                </p>
              </div>
            </div>

            {/* Direct Device Download Card */}
            <div className="p-4 rounded-2xl bg-[#121614] border border-[#384A41]/80 space-y-3 light:bg-white light:border-[#E5E3DA]">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Download className="w-4 h-4 text-[#34D399]" />
                  <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                    Device Deliverables (Live Server Status)
                  </h3>
                </div>
                {isLoadingStatus ? (
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90]">
                    Checking disk...
                  </span>
                ) : apkStatus?.apkAvailable ? (
                  <span className="text-[10px] font-extrabold px-2 py-0.5 rounded-full bg-[#2A5643]/60 text-[#34D399]">
                    APK Built Locally
                  </span>
                ) : (
                  <span className="text-[10px] font-extrabold px-2 py-0.5 rounded-full bg-[#2E2308] text-[#E5A93C] border border-[#E5A93C]/40">
                    APK Requires CI / Android SDK
                  </span>
                )}
              </div>

              {/* Host 1: Live Verified Deliverables */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                {apkStatus?.apkAvailable ? (
                  <a
                    href={apkStatus.apkDownloadUrl}
                    download={apkStatus.apkFileName}
                    className="flex flex-col justify-between p-3 rounded-2xl bg-[#2A5643] border border-[#3D7D62] hover:bg-[#3D7D62] text-white transition-all shadow-md group active:scale-95"
                  >
                    <div className="flex items-center gap-2">
                      <Smartphone className="w-4 h-4 text-[#34D399] group-hover:scale-110 transition-transform" />
                      <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-[#1B211E]/40 text-white">Direct APK</span>
                    </div>
                    <div className="mt-2 text-left">
                      <p className="text-xs font-bold leading-tight">{apkStatus.apkFileName}</p>
                      <p className="text-[10px] text-[#A5C68A]">
                        {(apkStatus.apkSize / (1024 * 1024)).toFixed(2)} MB • Android 8.0–15
                      </p>
                    </div>
                    <div className="mt-2 flex items-center justify-between text-[10px] text-[#A5C68A] pt-1.5 border-t border-white/15">
                      <span>Host: Verified Local Disk</span>
                      <Download className="w-3.5 h-3.5 text-white" />
                    </div>
                  </a>
                ) : (
                  <a
                    href={apkStatus?.actionsUrl || 'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/build-apk.yml'}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="flex flex-col justify-between p-3 rounded-2xl bg-[#242D29]/80 border border-[#E5A93C]/40 hover:border-[#E5A93C] text-[#F4F7F4] transition-all group light:bg-[#FAF9F5] light:text-[#1C221E]"
                  >
                    <div className="flex items-center gap-2">
                      <Smartphone className="w-4 h-4 text-[#E5A93C]" />
                      <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-[#2E2308] text-[#E5A93C]">CI Build Needed</span>
                    </div>
                    <div className="mt-2 text-left">
                      <p className="text-xs font-bold leading-tight">No Local APK Binary</p>
                      <p className="text-[10px] text-[#859A90]">
                        Android SDK unavailable in container. Build APK via GitHub Actions or Android Studio.
                      </p>
                    </div>
                    <div className="mt-2 flex items-center justify-between text-[10px] text-[#E5A93C] pt-1.5 border-t border-[#384A41]/60">
                      <span>Open CI Workflow</span>
                      <ExternalLink className="w-3.5 h-3.5" />
                    </div>
                  </a>
                )}

                <a
                  href="/downloads/BloomQuest-Restored-Checkpoint-Android.zip"
                  download="BloomQuest-Restored-Checkpoint-Android.zip"
                  className="flex flex-col justify-between p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62] text-[#F4F7F4] hover:bg-[#242D29] transition-all group active:scale-95 light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <div className="flex items-center gap-2">
                    <FileArchive className="w-4 h-4 text-[#3D7D62] group-hover:scale-110 transition-transform" />
                    <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-[#121614] text-[#859A90]">Full ZIP</span>
                  </div>
                  <div className="mt-2 text-left">
                    <p className="text-xs font-bold leading-tight">Android Project ZIP</p>
                    <p className="text-[10px] text-[#859A90]">
                      {apkStatus?.zipSize ? `${(apkStatus.zipSize / (1024 * 1024)).toFixed(2)} MB` : 'Source + Assets'}
                    </p>
                  </div>
                  <div className="mt-2 flex items-center justify-between text-[10px] text-[#859A90] pt-1.5 border-t border-[#384A41]/60">
                    <span>Host: Verified Archive</span>
                    <Download className="w-3.5 h-3.5 text-[#859A90] group-hover:text-[#F4F7F4]" />
                  </div>
                </a>

                <a
                  href="/downloads/bloomquest-release.zip"
                  download="BloomQuest-Offline-Web.zip"
                  className="flex flex-col justify-between p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] hover:border-[#E5A93C] text-[#F4F7F4] hover:bg-[#242D29] transition-all group active:scale-95 light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <div className="flex items-center gap-2">
                    <FileArchive className="w-4 h-4 text-[#E5A93C] group-hover:scale-110 transition-transform" />
                    <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-[#121614] text-[#859A90]">Offline PWA</span>
                  </div>
                  <div className="mt-2 text-left">
                    <p className="text-xs font-bold leading-tight">Web Dist Bundle</p>
                    <p className="text-[10px] text-[#859A90]">Self-hostable static bundle</p>
                  </div>
                  <div className="mt-2 flex items-center justify-between text-[10px] text-[#859A90] pt-1.5 border-t border-[#384A41]/60">
                    <span>Host: Applet Server</span>
                    <Download className="w-3.5 h-3.5 text-[#859A90] group-hover:text-[#F4F7F4]" />
                  </div>
                </a>
              </div>

              {/* Host 2 & 3: External Cloud Mirrors (Catbox / 0x0 / Tmpfiles) & CI */}
              <div className="pt-2 border-t border-[#384A41]/50 space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[10px] font-black uppercase tracking-wider text-[#859A90]">
                    External Mirrors & Debug Variant
                  </span>
                  {apkStatus?.debugApkAvailable && apkStatus.debugApkDownloadUrl && (
                    <a
                      href={apkStatus.debugApkDownloadUrl}
                      download={apkStatus.debugApkFileName || 'BloomQuest-v5-debug.apk'}
                      className="text-[10px] font-bold text-[#38BDF8] hover:underline flex items-center gap-1"
                    >
                      <Download className="w-3 h-3" />
                      <span>
                        Debug APK ({((apkStatus.debugApkSize || 0) / (1024 * 1024)).toFixed(2)} MB)
                      </span>
                    </a>
                  )}
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {(apkStatus?.mirrors && apkStatus.mirrors.length > 0) ? (
                    apkStatus.mirrors.map((mirror, idx) => (
                      <a
                        key={`${mirror.name}-${idx}`}
                        href={mirror.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="flex items-center justify-between p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62] text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <ExternalLink className="w-3.5 h-3.5 text-[#34D399] shrink-0" />
                          <span className="truncate">{mirror.name}</span>
                        </div>
                        <span className="text-[10px] text-[#859A90] shrink-0 ml-2">
                          {mirror.variant || 'APK'}
                        </span>
                      </a>
                    ))
                  ) : (
                    <>
                      <a
                        href={apkStatus?.releasesUrl || 'https://github.com/mobinis/Self-care-and-life-changing-v3/releases'}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="flex items-center justify-between p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62] text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                      >
                        <div className="flex items-center gap-2">
                          <ExternalLink className="w-3.5 h-3.5 text-[#34D399]" />
                          <span>GitHub Releases Host</span>
                        </div>
                        <span className="text-[10px] text-[#859A90]">Tags</span>
                      </a>

                      <a
                        href={apkStatus?.actionsUrl || 'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/build-apk.yml'}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="flex items-center justify-between p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62] text-xs font-bold text-[#F4F7F4] hover:bg-[#242D29] transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                      >
                        <div className="flex items-center gap-2">
                          <ExternalLink className="w-3.5 h-3.5 text-[#38BDF8]" />
                          <span>GitHub CI APK Builder</span>
                        </div>
                        <span className="text-[10px] text-[#859A90]">build-apk.yml</span>
                      </a>
                    </>
                  )}
                </div>

                {/* Live SHA-256 Checksum pill only shown when real APK file exists on disk */}
                {apkStatus?.apkAvailable && apkStatus.apkSha256 && (
                  <div className="p-2.5 rounded-xl bg-[#161C19] border border-[#384A41]/70 flex items-center justify-between gap-2 text-[10px] font-mono text-[#859A90]">
                    <div className="truncate">
                      <span className="text-[#34D399] font-bold">Release SHA-256: </span>
                      <span>{apkStatus.apkSha256}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        navigator.clipboard.writeText(apkStatus.apkSha256 || '');
                        showToast('SHA-256 checksum copied to clipboard');
                      }}
                      className="px-2 py-0.5 rounded bg-[#242D29] hover:bg-[#3D7D62] text-white shrink-0 font-bold transition-all text-[9px]"
                    >
                      Copy
                    </button>
                  </div>
                )}
              </div>
            </div>

            {/* Google Drive Cloud Backup Card */}
            <div className="p-4 rounded-2xl bg-[#121614] border border-[#384A41]/80 space-y-3 light:bg-white light:border-[#E5E3DA]">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <CloudUpload className="w-4 h-4 text-[#4285F4]" />
                  <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                    Save Directly to Google Drive
                  </h3>
                </div>
                <span className="text-[10px] font-extrabold px-2 py-0.5 rounded-full bg-[#1e293b] text-[#93c5fd]">
                  Cloud Backup
                </span>
              </div>

              {!currentUser ? (
                <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] text-center space-y-3 light:bg-[#FAF9F5] light:border-[#E5E3DA]">
                  <p className="text-xs text-[#859A90] light:text-[#5C655E]">
                    Sign in with your Google Account to back up the APK and deliverables directly into your personal Google Drive with explicit permission.
                  </p>
                  <div className="flex justify-center">
                    <button
                      onClick={handleSignIn}
                      disabled={isSigningIn}
                      className="flex items-center justify-center gap-3 px-5 py-2.5 rounded-xl bg-white text-gray-800 hover:bg-gray-100 active:scale-95 transition-all text-xs font-semibold shadow-md disabled:opacity-50"
                    >
                      {isSigningIn ? (
                        <Loader2 className="w-4 h-4 animate-spin text-gray-600" />
                      ) : (
                        <svg className="w-4 h-4" viewBox="0 0 24 24">
                          <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                          <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                          <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z" />
                          <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z" />
                        </svg>
                      )}
                      <span>{isSigningIn ? 'Connecting...' : 'Sign in with Google'}</span>
                    </button>
                  </div>
                </div>
              ) : (
                <div className="space-y-3">
                  <div className="flex items-center justify-between p-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs light:bg-[#FAF9F5] light:border-[#E5E3DA]">
                    <div className="flex items-center gap-2">
                      {currentUser.photoURL ? (
                        <img src={currentUser.photoURL} alt="User" className="w-6 h-6 rounded-full" />
                      ) : (
                        <div className="w-6 h-6 rounded-full bg-[#2A5643] text-center text-[10px] font-bold leading-6">
                          {currentUser.displayName?.charAt(0) || 'G'}
                        </div>
                      )}
                      <div>
                        <p className="font-bold text-[#F4F7F4] light:text-[#1C221E] leading-none">
                          {currentUser.displayName || 'Google User'}
                        </p>
                        <p className="text-[10px] text-[#859A90] leading-tight">{currentUser.email}</p>
                      </div>
                    </div>
                    <button
                      onClick={handleSignOut}
                      className="p-1.5 rounded-lg text-[#859A90] hover:text-[#B91C1C] hover:bg-[#242D29] transition-colors"
                      title="Sign Out"
                    >
                      <LogOut className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <button
                      onClick={() => requestUploadConfirmation('apk')}
                      disabled={isUploading || !apkStatus?.apkAvailable}
                      className="flex items-center justify-center gap-2 p-3 rounded-xl bg-[#2A5643] border border-[#3D7D62] text-[#E8F3ED] hover:bg-[#3D7D62] active:scale-95 transition-all text-xs font-bold disabled:opacity-50"
                    >
                      <Smartphone className="w-4 h-4" />
                      <span>{apkStatus?.apkAvailable ? 'Upload APK to Drive' : 'APK Unavailable Locally'}</span>
                    </button>

                    <button
                      onClick={() => requestUploadConfirmation('zip')}
                      disabled={isUploading}
                      className="flex items-center justify-center gap-2 p-3 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] hover:border-[#3D7D62] hover:bg-[#1B211E] active:scale-95 transition-all text-xs font-bold disabled:opacity-50 light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                    >
                      <FileArchive className="w-4 h-4 text-[#E5A93C]" />
                      <span>Upload ZIP to Drive</span>
                    </button>
                  </div>
                </div>
              )}

              {/* Upload Progress */}
              {isUploading && uploadProgress && (
                <div className="p-3.5 rounded-xl bg-[#1B211E] border border-[#3D7D62] space-y-2 animate-pulse light:bg-[#FAF9F5]">
                  <div className="flex items-center justify-between text-xs font-bold">
                    <span className="flex items-center gap-2 text-[#E8F3ED] light:text-[#1C221E]">
                      <Loader2 className="w-3.5 h-3.5 animate-spin text-[#3D7D62]" />
                      <span>Uploading to Google Drive</span>
                    </span>
                    <span className="text-[#E5A93C]">{uploadProgress.percent}%</span>
                  </div>
                  <div className="w-full h-2 rounded-full bg-[#121413] overflow-hidden">
                    <div
                      className="h-full bg-gradient-to-r from-[#2A5643] to-[#3D7D62] transition-all duration-300"
                      style={{ width: `${uploadProgress.percent}%` }}
                    />
                  </div>
                  <p className="text-[10px] text-[#859A90] text-center">{uploadProgress.status}</p>
                </div>
              )}

              {/* Upload Success */}
              {uploadSuccess && (
                <div className="p-3.5 rounded-xl bg-[#16271F] border border-[#3D7D62] space-y-2 text-xs light:bg-[#EBF4EE]">
                  <div className="flex items-center gap-2 text-[#3D7D62] font-bold">
                    <CheckCircle2 className="w-4 h-4" />
                    <span>File Successfully Saved to Google Drive!</span>
                  </div>
                  <p className="text-[11px] text-[#859A90]">
                    '{uploadSuccess.name}' is now safely backed up to your Google Drive.
                  </p>
                  <a
                    href={uploadSuccess.webViewLink}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-lg bg-[#2A5643] text-[#E8F3ED] hover:bg-[#3D7D62] transition-all font-bold text-xs"
                  >
                    <span>Open in Google Drive</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>
              )}

              {(authError || uploadError) && (
                <div className="p-3 rounded-xl bg-[#331414] border border-[#D95D39] text-[#FEE2E2] text-xs flex items-start gap-2">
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
            <div className="p-3.5 rounded-2xl bg-[#1E2923] border border-[#3D7D62] flex items-center justify-between gap-3 shadow-sm light:bg-[#EBF4EE]">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-[#3D7D62]/30 text-[#34D399] flex items-center justify-center text-lg">
                  🤖
                </div>
                <div>
                  <div className="flex items-center gap-1.5">
                    <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                      Currently Active: {activeModel.name}
                    </span>
                    <span className="px-1.5 py-0.2 rounded text-[9px] font-bold bg-[#3D7D62] text-white">
                      {activeModel.quantization}
                    </span>
                  </div>
                  <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                    {activeModel.engine === 'instant' ? '⚡ Zero-memory instant vector dispatch' : '🧠 Neural inference engine'}
                  </div>
                </div>
              </div>

              <button
                onClick={() => {
                  soundManager.playChime('click');
                  onClose();
                  setIsCopilotOpen(true);
                }}
                className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5 shadow-xs shrink-0 active:scale-95 transition-all"
              >
                <Bot className="w-3.5 h-3.5" />
                <span>Open Chat</span>
              </button>
            </div>

            {/* Smart Hardware Profile Recommendation */}
            {smartRecommendation && (
              <div className="p-3.5 rounded-2xl bg-gradient-to-br from-[#1E2923] to-[#121614] border border-[#3D7D62]/60 light:from-[#EBF4EE] light:to-[#FAF9F5] shadow-xs">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Sparkles className="w-4 h-4 text-[#E5A93C]" />
                    <span className="text-xs font-black uppercase tracking-wider text-[#34D399]">
                      Recommended for Your Hardware
                    </span>
                  </div>
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#E5A93C]/20 text-[#E5A93C] font-extrabold border border-[#E5A93C]/30">
                    {smartRecommendation.badge}
                  </span>
                </div>
                <p className="text-xs text-[#F4F7F4] light:text-[#1C221E] mt-2 leading-relaxed">
                  {smartRecommendation.rationale}
                </p>
                <div className="flex items-center gap-2 mt-2.5 pt-2 border-t border-white/10 text-[11px] text-[#859A90] light:text-[#5C655E]">
                  <span>RAM: ~{hardwareInfo?.deviceMemoryGb || 4} GB</span>
                  <span>•</span>
                  <span>CPU Cores: {hardwareInfo?.cpuCores || 4}</span>
                  <span>•</span>
                  <span>WebGPU: {hardwareInfo?.hasWebGPU ? 'Supported ⚡' : 'CPU SIMD'}</span>
                </div>
              </div>
            )}

            {/* Models Catalog */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Built-In Engine & External Reference Specs
                </h3>
                <span className="text-[11px] text-[#859A90]">
                  1 Built-In • {modelsList.length - 1} External
                </span>
              </div>

              {modelsList.map(model => {
                const isBuiltIn = model.id === 'heuristic-vector';
                const isCurrentActive = model.id === selectedModelId || isBuiltIn;

                return (
                  <div
                    key={model.id}
                    className={`p-4 rounded-2xl border transition-all ${
                      isCurrentActive
                        ? 'border-[#3D7D62] bg-[#1E2923]/60 shadow-md light:bg-[#EBF4EE] light:border-[#3D7D62]'
                        : 'border-[#384A41] bg-[#1B211E]/50 light:bg-white light:border-[#E5E3DA]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h4 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                            {model.name}
                          </h4>
                          {isBuiltIn ? (
                            <span className="px-2 py-0.5 rounded-full text-[9px] font-black uppercase bg-[#3D7D62] text-white">
                              Active Built-In
                            </span>
                          ) : (
                            <span className="px-2 py-0.5 rounded-full text-[9px] font-black uppercase bg-[#242D29] text-[#E5A93C] border border-[#E5A93C]/30">
                              External Spec
                            </span>
                          )}
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                            {model.quantization}
                          </span>
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                            {model.sizeLabel}
                          </span>
                        </div>

                        <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1.5 leading-relaxed">
                          {model.description}
                        </p>

                        <div className="flex items-center gap-3 mt-2 text-[11px] text-[#859A90] light:text-[#5C655E] flex-wrap">
                          <span className="text-[#34D399] font-medium">🎯 {model.recommendedFor}</span>
                          <span>•</span>
                          <span>Context: {model.contextWindow}</span>
                        </div>
                      </div>
                    </div>

                    {/* Bottom Action Bar */}
                    <div className="flex items-center justify-between gap-2 mt-3.5 pt-2.5 border-t border-[#384A41]/40 flex-wrap">
                      <div className="flex items-center gap-3">
                        <a
                          href={model.huggingFaceUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:hover:text-[#1C221E]"
                        >
                          <span>Hugging Face</span>
                          <ExternalLink className="w-3 h-3" />
                        </a>
                        {model.weightsUrl && (
                          <a
                            href={model.weightsUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:hover:text-[#1C221E]"
                          >
                            <span>Safetensors</span>
                            <ExternalLink className="w-3 h-3" />
                          </a>
                        )}
                      </div>

                      <div className="flex items-center gap-2">
                        {isBuiltIn ? (
                          <button
                            type="button"
                            onClick={() => handleSelectModel(model)}
                            className="px-3 py-1.5 rounded-xl bg-[#3D7D62]/20 border border-[#3D7D62]/50 text-xs font-black text-[#34D399] flex items-center gap-1.5"
                          >
                            <Check className="w-3.5 h-3.5" />
                            <span>Running On-Device</span>
                          </button>
                        ) : (
                          <a
                            href={model.huggingFaceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="px-3.5 py-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#F4F7F4] text-xs font-bold flex items-center gap-1.5 transition-all"
                          >
                            <ExternalLink className="w-3.5 h-3.5 text-[#E5A93C]" />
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
            <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Share2 className="w-4 h-4 text-[#34D399]" />
                  <h3 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E]">
                    Export Active AI Copilot Transcript
                  </h3>
                </div>
                <span className="text-[11px] text-[#859A90]">
                  {state.aiChatHistory?.length || 0} messages logged
                </span>
              </div>

              <p className="text-xs text-[#859A90] light:text-[#5C655E] leading-relaxed">
                Download your full conversation history, executed tool receipts, and scheduled timeline logs formatted into structured Markdown or raw JSON.
              </p>

              <div className="flex items-center gap-2 pt-1 flex-wrap">
                <button
                  onClick={() => handleExportChat('markdown')}
                  className="px-3.5 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
                >
                  <FileText className="w-3.5 h-3.5" />
                  <span>Download Transcript (.md)</span>
                </button>
                <button
                  onClick={() => handleExportChat('json')}
                  className="px-3.5 py-1.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] hover:border-[#3D7D62] text-xs font-bold flex items-center gap-1.5 active:scale-95 transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <Database className="w-3.5 h-3.5" />
                  <span>Export JSON (.json)</span>
                </button>
              </div>
            </div>

            {/* AI Curated Action Guides & Scientific Links */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  AI Curated Blueprints & Research Documentation
                </h3>
                <span className="text-[11px] text-[#859A90]">
                  Injected with your live data
                </span>
              </div>

              {AI_SUGGESTED_RESOURCES.map(res => (
                <div
                  key={res.id}
                  className="p-4 rounded-2xl bg-[#1B211E]/60 border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-2.5 transition-all"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                          {res.title}
                        </h4>
                        <span className="px-1.5 py-0.5 rounded text-[9px] font-bold uppercase bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/30">
                          {res.category}
                        </span>
                        <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                          {res.format.toUpperCase()}
                        </span>
                      </div>

                      <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1 leading-relaxed">
                        {res.description}
                      </p>

                      <div className="flex flex-wrap gap-1.5 mt-2">
                        {res.tags.map(t => (
                          <span
                            key={t}
                            className="px-2 py-0.5 rounded-md bg-[#242D29] text-[10px] text-[#859A90] font-medium light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]"
                          >
                            #{t}
                          </span>
                        ))}
                      </div>
                    </div>

                    <button
                      onClick={() => handleDownloadResource(res)}
                      className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-extrabold flex items-center gap-1.5 shadow-xs shrink-0 active:scale-95 transition-all"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>Download</span>
                    </button>
                  </div>

                  {res.externalGuideUrl && (
                    <div className="pt-2 border-t border-[#384A41]/40 flex items-center justify-between text-[11px] text-[#859A90]">
                      <span>Source documentation & research</span>
                      <a
                        href={res.externalGuideUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="font-bold text-[#34D399] hover:underline flex items-center gap-1"
                      >
                        <span>Open Research Link</span>
                        <ExternalLink className="w-3 h-3" />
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
          <div className="absolute inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6 animate-fade-in">
            <div className="w-full max-w-sm rounded-2xl bg-[#1B211E] border border-[#E5A93C] p-5 text-center space-y-4 shadow-2xl">
              <div className="w-12 h-12 rounded-full bg-[#2E2308] border border-[#E5A93C] text-[#E5A93C] flex items-center justify-center mx-auto text-xl">
                <ShieldAlert className="w-6 h-6" />
              </div>
              <div>
                <h4 className="text-sm font-extrabold text-[#F4F7F4]">Confirm Google Drive Upload</h4>
                <p className="text-xs text-[#859A90] mt-1.5">
                  Upload <strong className="text-[#F4F7F4]">{pendingConfirmAction.fileName}</strong> ({pendingConfirmAction.fileSizeMb} MB) directly into your Google Drive?
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => setPendingConfirmAction(null)}
                  className="flex-1 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#859A90] hover:text-[#F4F7F4] transition-colors"
                >
                  Cancel
                </button>
                <button
                  onClick={executeConfirmedUpload}
                  className="flex-1 py-2 rounded-xl bg-[#2A5643] border border-[#3D7D62] text-xs font-bold text-[#E8F3ED] hover:bg-[#3D7D62] transition-colors"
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
