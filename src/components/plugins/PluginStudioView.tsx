import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Check,
  Download,
  FileText,
  FolderOpen,
  Play,
  RotateCcw,
  Shield,
  Trash2,
  Upload,
  Wrench,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import {
  loadSamplePluginBundleBytes,
  type SamplePluginSlug,
} from '../../plugins/pluginEditorEngine';
import {
  getSharedPluginStore,
  stageFolderFilesIntoStore,
} from '../../plugins/pluginHostBridge';
import {
  APPROVED_PLUGIN_SLOTS,
  createHostCompatibilityProfile,
  PLUGIN_CAPABILITY_REGISTRY,
  type InstalledPluginRecord,
  type PluginValidationReport,
} from '../../plugins/pluginSchema';
import { readPluginZipAsync } from '../../plugins/pluginZip';
import { soundManager } from '../../utils/soundHaptics';
import { AppearanceMediaStudioPanel } from './AppearanceMediaStudioPanel';
import { ExportContextModal } from './ExportContextModal';

const SAMPLE_SLUGS: Array<{ slug: SamplePluginSlug; label: string }> = [
  { slug: 'daily-calm-checkin', label: 'Sample: Daily Calm' },
  { slug: 'psycho-cybernetics', label: 'Sample: Psycho-Cybernetics' },
  { slug: 'second-brain', label: 'Sample: Second Brain' },
  { slug: 'journal-hub', label: 'Sample: Journal Hub' },
];

interface PluginStudioViewProps {
  pendingReport: PluginValidationReport | null;
  selectedCapabilities: Record<string, boolean>;
  onStageReport: (report: PluginValidationReport) => void;
  onClearPendingReport: () => void;
  onToggleCapability: (capId: string, checked: boolean) => void;
  onActivateStaged: (enableImmediately: boolean) => void;
}

export const PluginStudioView: React.FC<PluginStudioViewProps> = ({
  pendingReport,
  selectedCapabilities,
  onStageReport,
  onClearPendingReport,
  onToggleCapability,
  onActivateStaged,
}) => {
  const {
    setActiveTab,
    showToast,
    setActivePluginId,
    pluginRevision,
    notifyPluginsChanged,
  } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);

  const registry = useMemo(() => store.loadRegistrySafe(), [store, pluginRevision]);
  const orphanedData = useMemo(() => store.scanOrphanedData(), [store, pluginRevision]);

  const [exportJsonText, setExportJsonText] = useState<string>('');
  const [importBackupText, setImportBackupText] = useState<string>('');
  const [uninstallConfirmId, setUninstallConfirmId] = useState<string | null>(null);
  const [isLoadingSample, setIsLoadingSample] = useState<SamplePluginSlug | null>(null);
  const [studioTab, setStudioTab] = useState<'library' | 'appearance'>('library');
  const [showExportContext, setShowExportContext] = useState<boolean>(false);

  const handleLoadSample = async (slug: SamplePluginSlug) => {
    soundManager.playChime('click');
    setIsLoadingSample(slug);
    try {
      const entries = await loadSamplePluginBundleBytes(slug);
      const { report } = store.stageAndValidatePackage(entries, hostProfile);
      onStageReport(report);
      notifyPluginsChanged();
      showToast(report.valid ? `Sample '${slug}' staged cleanly.` : 'Sample validation issue detected.');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to stage sample package.');
    } finally {
      setIsLoadingSample(null);
    }
  };

  const handleImportZipFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    soundManager.playChime('click');
    try {
      const zipBytes = new Uint8Array(await file.arrayBuffer());
      const entries = await readPluginZipAsync(zipBytes, hostProfile);
      const { report } = store.stageAndValidatePackage(entries, hostProfile);
      onStageReport(report);
      notifyPluginsChanged();
      showToast(report.valid ? `Staged ${file.name} for review.` : `Blocked unsafe archive: ${file.name}`);
    } catch (err) {
      onStageReport({
        valid: false,
        manifestSha256: '',
        issues: [
          {
            severity: 'error',
            code: 'ZIP_REJECTED',
            message: err instanceof Error ? err.message : 'Malformed or unsafe .bloomplugin ZIP',
          },
        ],
        isDevelopmentWarningRequired: true,
        dataEffectSummary: '',
      });
      showToast('Rejected unsafe or corrupt .bloomplugin package.');
    }
  };

  const handleImportFolder = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;
    soundManager.playChime('click');
    try {
      const { report } = await stageFolderFilesIntoStore(store, files, hostProfile);
      onStageReport(report);
      notifyPluginsChanged();
      showToast(report.valid ? 'Folder staged cleanly.' : 'Folder blocked by validation rules.');
    } finally {
      e.target.value = '';
    }
  };

  return (
    <div className="space-y-4 pb-28">
      {/* Studio Overview & Host Compatibility Profile */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1">
            <h2 className="text-base font-semibold text-[var(--text)]">
              Offline Plugin &amp; Add-On Studio
            </h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
              API v{hostProfile.pluginApiVersion} · Host v{hostProfile.hostVersionName} (
              {hostProfile.hostVersionCode}) · {APPROVED_PLUGIN_SLOTS.length} Approved Slots · Tiers 1–4 Offline
            </p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center justify-center shrink-0">
            <Shield className="w-5 h-5 stroke-[1.75]" />
          </div>
        </div>

        <p className="text-xs text-[var(--text-2)] leading-relaxed">
          Protected boundaries enforced: zero code execution, zero scripts or WebView, zero
          network calls, zero host data access, and zero host Room or alarm table mutations.
        </p>

        {/* Studio Section Switcher: Add-On Library vs Tier-4 Appearance & Media */}
        <div
          role="tablist"
          aria-label="Plugin Studio views"
          className="grid grid-cols-2 gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]"
        >
          <button
            type="button"
            role="tab"
            aria-selected={studioTab === 'library'}
            onClick={() => setStudioTab('library')}
            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium transition-colors ${
              studioTab === 'library'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            Add-On Library &amp; Slots
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={studioTab === 'appearance'}
            onClick={() => setStudioTab('appearance')}
            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium transition-colors ${
              studioTab === 'appearance'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            Appearance &amp; Media Packs
          </button>
        </div>

        {studioTab === 'library' && (
          <>
            <div className="flex flex-wrap items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('plugin_editor');
                }}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 hover:opacity-95 transition-opacity"
              >
                <Wrench className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Visual Drag &amp; Drop Builder</span>
              </button>

              <label className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 cursor-pointer transition-colors">
                <Upload className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Import .bloomplugin</span>
                <input
                  type="file"
                  accept=".bloomplugin,.zip,application/zip"
                  aria-label="Import .bloomplugin package"
                  onChange={handleImportZipFile}
                  className="hidden"
                />
              </label>

              <label className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 cursor-pointer transition-colors">
                <FolderOpen className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Import Folder</span>
                <input
                  type="file"
                  multiple
                  {...({ webkitdirectory: '', directory: '' } as Record<string, string>)}
                  aria-label="Import plugin folder"
                  onChange={handleImportFolder}
                  className="hidden"
                />
              </label>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setShowExportContext(true);
                }}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 transition-colors"
              >
                <FileText className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Export Context (.md)</span>
              </button>
            </div>

            <div className="flex flex-wrap items-center gap-2 pt-1 border-t border-[var(--line)]">
              {SAMPLE_SLUGS.map((sample) => (
                <button
                  key={sample.slug}
                  type="button"
                  disabled={isLoadingSample !== null}
                  onClick={() => handleLoadSample(sample.slug)}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 transition-colors disabled:opacity-60"
                >
                  <Download className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>
                    {isLoadingSample === sample.slug ? 'Staging...' : sample.label}
                  </span>
                </button>
              ))}
            </div>
          </>
        )}
      </section>

      {studioTab === 'appearance' ? (
        <AppearanceMediaStudioPanel />
      ) : (
        <>
          {/* Staged Package Review & Deny-by-Default Permission Confirmation */}
          {pendingReport && (
            <section
              aria-live="polite"
              className={`p-4 rounded-xl border space-y-3 ${
                pendingReport.valid
                  ? 'bg-[var(--surface)] border-[var(--ok)]/50'
                  : 'bg-[var(--surface)] border-[var(--danger)]/60'
              }`}
            >
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    {pendingReport.valid && pendingReport.manifest
                      ? `Staged Add-On Ready: ${pendingReport.manifest.displayName} v${pendingReport.manifest.version}`
                      : 'Validation Blocked Package'}
                  </h3>
                  {pendingReport.manifest && (
                    <div className="text-[11px] font-mono text-[var(--text-2)] mt-0.5 tabular-nums">
                      ID: {pendingReport.manifest.pluginId} · Tier {pendingReport.manifest.tier ?? 1} ·
                      SHA-256: {pendingReport.manifestSha256.slice(0, 12)}
                    </div>
                  )}
                </div>
                <button
                  type="button"
                  onClick={onClearPendingReport}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
                >
                  Dismiss
                </button>
              </div>

              {pendingReport.isDevelopmentWarningRequired && (
                <div className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-xs text-[var(--ember-text)] flex items-start gap-2">
                  <AlertTriangle className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
                  <span>
                    Local / unsigned add-on package. Review permissions carefully before enabling.
                  </span>
                </div>
              )}

              {pendingReport.dataEffectSummary && (
                <p className="text-xs text-[var(--text-2)]">{pendingReport.dataEffectSummary}</p>
              )}

              {pendingReport.issues.length > 0 && (
                <div className="space-y-1">
                  {pendingReport.issues.map((issue, idx) => (
                    <div
                      key={`${issue.code}_${idx}`}
                      className={`text-xs px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border ${
                        issue.severity === 'error'
                          ? 'border-[var(--danger)]/40 text-[var(--danger)]'
                          : 'border-[var(--ember)]/40 text-[var(--ember-text)]'
                      }`}
                    >
                      [{issue.code}] {issue.message}
                    </div>
                  ))}
                </div>
              )}

              {pendingReport.valid && pendingReport.manifest && (
                <div className="space-y-2 pt-1">
                  <div className="text-xs font-medium text-[var(--text)]">
                    Requested Permissions (Deny-by-Default):
                  </div>
                  {pendingReport.manifest.requestedCapabilities.map((capId) => {
                    const meta =
                      PLUGIN_CAPABILITY_REGISTRY[capId as keyof typeof PLUGIN_CAPABILITY_REGISTRY];
                    const checked = Boolean(selectedCapabilities[capId]);
                    return (
                      <label
                        key={capId}
                        className="min-h-[44px] flex items-start gap-2.5 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] cursor-pointer"
                      >
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={(e) => onToggleCapability(capId, e.target.checked)}
                          className="w-4 h-4 mt-0.5 accent-[var(--primary)]"
                        />
                        <div className="min-w-0 flex-1">
                          <div className="text-xs font-medium text-[var(--text)]">
                            {meta ? meta.title : capId}
                            <span className="ml-2 text-[10px] font-mono text-[var(--text-2)]">
                              {capId}
                            </span>
                          </div>
                          <div className="text-[11px] text-[var(--text-2)]">
                            {meta ? meta.description : capId}
                          </div>
                        </div>
                      </label>
                    );
                  })}

                  <div className="flex flex-wrap items-center gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() => onActivateStaged(true)}
                      className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                    >
                      <Check className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Approve &amp; Enable</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => onActivateStaged(false)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                    >
                      Install Disabled
                    </button>
                  </div>
                </div>
              )}
            </section>
          )}

          {/* Installed Plugins Lifecycle Manager */}
          <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div className="flex items-center justify-between gap-2">
              <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)] tabular-nums">
                Installed Add-Ons ({registry.plugins.length})
              </h3>
            </div>

            {registry.plugins.length === 0 ? (
              <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-xs text-[var(--text-2)]">
                No plugins installed yet. Load one of the bundled samples above or build one with the
                Visual Drag &amp; Drop Builder.
              </div>
            ) : (
              <div className="flex flex-col gap-3">
                {registry.plugins.map((rec: InstalledPluginRecord) => {
                  const isEnabled = rec.lifecycleState === 'enabled';
                  const isQuarantined = rec.lifecycleState === 'quarantined';
                  return (
                    <div
                      key={rec.pluginId}
                      className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2.5"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="min-w-0 flex-1">
                          <div className="flex items-center gap-2 flex-wrap">
                            <span className="text-sm font-semibold text-[var(--text)]">
                              {rec.displayName}
                            </span>
                            <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                              v{rec.activeVersion}
                            </span>
                            <span
                              className={`text-[10px] font-mono uppercase px-2 py-0.5 rounded border ${
                                isEnabled
                                  ? 'border-[var(--ok)]/40 text-[var(--ok)] bg-[var(--surface)]'
                                  : isQuarantined
                                  ? 'border-[var(--danger)]/40 text-[var(--danger)] bg-[var(--surface)]'
                                  : 'border-[var(--line)] text-[var(--text-2)] bg-[var(--surface)]'
                              }`}
                            >
                              {rec.lifecycleState}
                            </span>
                          </div>
                          <div className="text-[11px] font-mono text-[var(--text-2)] mt-0.5 tabular-nums">
                            {rec.pluginId} · Tier {rec.tier ?? 1} · Caps:{' '}
                            {rec.approvedCapabilities.length}
                          </div>
                          <p className="text-xs text-[var(--text-2)] mt-1">{rec.description}</p>
                          {rec.lastError && (
                            <div className="text-xs text-[var(--danger)] mt-1">{rec.lastError}</div>
                          )}
                        </div>

                        {!isQuarantined && (
                          <button
                            type="button"
                            role="switch"
                            aria-checked={isEnabled}
                            aria-label={`Toggle ${rec.displayName}`}
                            onClick={() => {
                              const res = store.setPluginEnabled(rec.pluginId, !isEnabled, hostProfile);
                              notifyPluginsChanged();
                              showToast(
                                res.ok
                                  ? `${rec.displayName} ${!isEnabled ? 'enabled' : 'disabled'}.`
                                  : res.error
                              );
                            }}
                            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium border shrink-0 transition-colors ${
                              isEnabled
                                ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                                : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)]'
                            }`}
                          >
                            {isEnabled ? 'Enabled' : 'Enable'}
                          </button>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-2">
                        {isEnabled && (
                          <button
                            type="button"
                            onClick={() => {
                              setActivePluginId(rec.pluginId);
                              setActiveTab('plugin_detail');
                            }}
                            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                          >
                            <Play className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Open Runner</span>
                          </button>
                        )}

                        {isQuarantined && (
                          <button
                            type="button"
                            onClick={() => {
                              const res = store.recoverQuarantinedToDisabled(rec.pluginId, hostProfile);
                              notifyPluginsChanged();
                              showToast(res.ok ? `${rec.displayName} recovered cleanly.` : res.error);
                            }}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
                          >
                            Recover Quarantine
                          </button>
                        )}

                        {rec.previousVersion && (
                          <button
                            type="button"
                            onClick={() => {
                              const res = store.rollbackPlugin(rec.pluginId, hostProfile);
                              notifyPluginsChanged();
                              showToast(
                                res.ok ? `Rolled back to v${res.record.activeVersion}.` : res.error
                              );
                            }}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
                          >
                            <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Rollback v{rec.previousVersion}</span>
                          </button>
                        )}

                        <button
                          type="button"
                          onClick={() => {
                            const exp = store.exportPluginDataOnly(rec.pluginId);
                            if (exp.ok) {
                              setExportJsonText(exp.json);
                              showToast('Exported isolated plugin backup below.');
                            } else {
                              showToast(exp.error);
                            }
                          }}
                          className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                        >
                          Export Data
                        </button>

                        {uninstallConfirmId === rec.pluginId ? (
                          <div className="flex flex-wrap items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => {
                                store.uninstallPlugin(rec.pluginId, 'preserve_data');
                                setUninstallConfirmId(null);
                                notifyPluginsChanged();
                                showToast('Uninstalled (plugin data preserved).');
                              }}
                              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
                            >
                              Remove (Keep Data)
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                store.uninstallPlugin(rec.pluginId, 'delete_data');
                                setUninstallConfirmId(null);
                                notifyPluginsChanged();
                                showToast('Uninstalled and wiped plugin storage.');
                              }}
                              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--danger)] text-[var(--on-primary)] text-xs font-medium"
                            >
                              Wipe Everything
                            </button>
                            <button
                              type="button"
                              onClick={() => setUninstallConfirmId(null)}
                              className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text-2)]"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            onClick={() => setUninstallConfirmId(rec.pluginId)}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--danger)] inline-flex items-center gap-1"
                          >
                            <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Uninstall</span>
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </section>

          {/* Orphaned Preserved Data */}
          {orphanedData.length > 0 && (
            <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5">
              <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)] tabular-nums">
                Preserved Orphaned Plugin Data ({orphanedData.length})
              </h3>
              {orphanedData.map((item) => (
                <div
                  key={item.stateKey}
                  className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 flex-wrap"
                >
                  <div className="min-w-0 flex-1">
                    <div className="text-xs font-medium text-[var(--text)]">
                      {item.displayName} ({item.pluginId})
                    </div>
                    <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                      Records: {item.recordCount} · Schema v{item.dataSchemaVersion} · {item.byteSize}{' '}
                      bytes
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      store.deleteOrphanedData(item.pluginId, item.installationId, true);
                      notifyPluginsChanged();
                      showToast('Orphaned plugin data deleted.');
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)]/40 text-xs font-medium text-[var(--danger)]"
                  >
                    Delete Orphaned Data
                  </button>
                </div>
              ))}
            </section>
          )}

          {/* Isolated Plugin-Only Data Export & Import */}
          <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
              Isolated Plugin Backups (cairn_plugin_data_v1)
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Plugin records export and restore strictly inside plugin-owned storage. Host v25 backups
              cannot be imported here.
            </p>

            {exportJsonText && (
              <textarea
                readOnly
                rows={4}
                aria-label="Exported isolated plugin backup JSON"
                value={exportJsonText}
                className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-mono text-[var(--text)]"
              />
            )}

            <textarea
              rows={3}
              aria-label="Paste cairn_plugin_data_v1 JSON backup"
              placeholder="Paste cairn_plugin_data_v1 JSON here to restore..."
              value={importBackupText}
              onChange={(e) => setImportBackupText(e.target.value)}
              className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
            />
            <button
              type="button"
              onClick={() => {
                const res = store.importPluginDataOnly(importBackupText);
                notifyPluginsChanged();
                showToast(res.ok ? `Restored isolated data for ${res.pluginId}.` : res.error);
              }}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
            >
              Restore Plugin-Only Data
            </button>
          </section>
        </>
      )}

      <ExportContextModal
        isOpen={showExportContext}
        store={store}
        installedPlugins={registry.plugins}
        onClose={() => setShowExportContext(false)}
      />
    </div>
  );
};
