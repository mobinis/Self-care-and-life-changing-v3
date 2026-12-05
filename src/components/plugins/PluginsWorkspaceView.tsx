import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowDown,
  ArrowUp,
  Check,
  Copy,
  Download,
  Edit3,
  FolderOpen,
  GripVertical,
  Play,
  Plus,
  Redo2,
  RotateCcw,
  Save,
  Shield,
  Trash2,
  Undo2,
  Upload,
  Wrench,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { renderPluginDocument } from '../../plugins/pluginInterpreter';
import {
  addNodeFromPalette,
  addVariable,
  applyDraftChange,
  compileDraftToZipBytes,
  connectNodes,
  deleteNode,
  describeNodeForAccessibility,
  disconnectEdge,
  duplicateNode,
  loadSamplePluginBundleBytes,
  moveNodeByStep,
  moveNodeToIndex,
  PALETTE_CATEGORIES,
  PALETTE_ITEMS,
  redoEditorSession,
  simulatePluginDraft,
  STARTER_TEMPLATES,
  startEditorSession,
  undoEditorSession,
  updateNode,
} from '../../plugins/pluginEditorEngine';
import {
  buildHostReadSnapshot,
  getSharedPluginStore,
  runAndCommitPluginAction,
  stageFolderFilesIntoStore,
} from '../../plugins/pluginHostBridge';
import {
  APPROVED_HOST_NAVIGATION_ROUTES,
  createHostCompatibilityProfile,
  PLUGIN_CAPABILITY_REGISTRY,
  PLUGIN_NODE_TYPE_LABELS,
  type ApprovedHostNavigationRoute,
  type EditorDraftDocument,
  type InstalledPluginRecord,
  type PluginEditorSession,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginSimulationPresetId,
  type PluginValidationReport,
  type PluginValueTypeId,
} from '../../plugins/pluginSchema';
import { readPluginZipAsync } from '../../plugins/pluginZip';
import { soundManager } from '../../utils/soundHaptics';
import { PluginDeclarativeRenderer } from './PluginDeclarativeRenderer';

export type PluginsWorkspaceMode = 'plugins' | 'plugin_detail' | 'plugin_editor';

interface PluginsWorkspaceViewProps {
  mode: PluginsWorkspaceMode;
}

export const PluginsWorkspaceView: React.FC<PluginsWorkspaceViewProps> = ({ mode }) => {
  const {
    state,
    setActiveTab,
    showToast,
    saveJournalEntry,
    activePluginId,
    setActivePluginId,
    pluginRevision,
    notifyPluginsChanged,
  } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);
  const hostSnapshot = useMemo(() => buildHostReadSnapshot(state), [state]);

  const registry = useMemo(() => store.loadRegistrySafe(), [store, pluginRevision]);
  const drafts = useMemo(() => store.listEditorDrafts(), [store, pluginRevision]);

  const [pendingReport, setPendingReport] = useState<PluginValidationReport | null>(null);
  const [selectedCapabilities, setSelectedCapabilities] = useState<Record<string, boolean>>({});
  const [exportJsonText, setExportJsonText] = useState<string>('');
  const [importBackupText, setImportBackupText] = useState<string>('');
  const [uninstallConfirmId, setUninstallConfirmId] = useState<string | null>(null);
  const [isLoadingSample, setIsLoadingSample] = useState(false);

  const stageWithCapabilityDefaults = (report: PluginValidationReport) => {
    setPendingReport(report);
    const defaults: Record<string, boolean> = {};
    for (const cap of report.manifest?.requestedCapabilities || []) {
      defaults[cap] = true;
    }
    setSelectedCapabilities(defaults);
  };

  const handleLoadSample = async () => {
    soundManager.playChime('click');
    setIsLoadingSample(true);
    try {
      const entries = await loadSamplePluginBundleBytes();
      const { report } = store.stageAndValidatePackage(entries, hostProfile);
      stageWithCapabilityDefaults(report);
      notifyPluginsChanged();
      showToast(report.valid ? 'Sample .bloomplugin staged cleanly.' : 'Sample validation issue detected.');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to stage sample package.');
    } finally {
      setIsLoadingSample(false);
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
      stageWithCapabilityDefaults(report);
      notifyPluginsChanged();
      showToast(report.valid ? `Staged ${file.name} for review.` : `Blocked unsafe archive: ${file.name}`);
    } catch (err) {
      stageWithCapabilityDefaults({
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
      stageWithCapabilityDefaults(report);
      notifyPluginsChanged();
      showToast(report.valid ? 'Folder staged cleanly.' : 'Folder blocked by validation rules.');
    } finally {
      e.target.value = '';
    }
  };

  const handleActivateStaged = (enableImmediately: boolean) => {
    if (!pendingReport?.valid || !pendingReport.manifest) return;
    const approved = pendingReport.manifest.requestedCapabilities.filter((c) => Boolean(selectedCapabilities[c]));
    const res = store.activateStagedPlugin(
      pendingReport.manifest.pluginId,
      pendingReport.manifestSha256,
      approved,
      enableImmediately
    );
    if (!res.ok) {
      showToast(res.error);
      return;
    }
    setPendingReport(null);
    notifyPluginsChanged();
    soundManager.playChime('success');
    showToast(enableImmediately ? `${res.record.displayName} enabled.` : `${res.record.displayName} installed disabled.`);
  };

  const handleExecutePluginAction = (
    pluginId: string,
    nodeId: string,
    inputs: Record<string, string>,
    cancelled?: boolean
  ) => {
    const res = runAndCommitPluginAction({
      store,
      pluginId,
      nodeId,
      formInputs: inputs,
      cancelled,
      onLogPracticeCheckin: (pid, title, note) => {
        saveJournalEntry(`[Plugin ${pid}] ${title}: ${note}`, 4, ['plugin-checkin']);
      },
      onNavigateRoute: (route: ApprovedHostNavigationRoute) => {
        setActiveTab(route);
      },
      hostProfile,
    });
    notifyPluginsChanged();
    soundManager.playChime(res.ok ? 'success' : 'click');
    showToast(res.reason);
  };

  if (mode === 'plugin_editor') {
    return (
      <PluginVisualEditorScreen
        hostSnapshot={hostSnapshot}
        savedDrafts={drafts}
        onSaveDraft={(draft) => {
          store.saveEditorDraft(draft);
          notifyPluginsChanged();
          soundManager.playChime('success');
          showToast(`Draft '${draft.displayName}' saved offline.`);
        }}
        onStageCompiled={(draft) => {
          const zipBytes = compileDraftToZipBytes(draft);
          const { report } = store.importZipIntoStore(zipBytes, hostProfile);
          stageWithCapabilityDefaults(report);
          notifyPluginsChanged();
          setActiveTab('plugins');
          soundManager.playChime('success');
          showToast('Compiled draft staged for capability approval.');
        }}
        onExportZip={(draft) => {
          const zipBytes = compileDraftToZipBytes(draft);
          const safeFileName = draft.pluginId.replace(/[^a-zA-Z0-9._-]/g, '_') || 'custom-addon';
          const copyBuffer = new Uint8Array(zipBytes.byteLength);
          copyBuffer.set(zipBytes);
          const blob = new Blob([copyBuffer.buffer], { type: 'application/zip' });
          const url = URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = `${safeFileName}.bloomplugin`;
          document.body.appendChild(a);
          a.click();
          a.remove();
          URL.revokeObjectURL(url);
          soundManager.playChime('success');
          showToast(`Exported ${safeFileName}.bloomplugin`);
        }}
        onClose={() => setActiveTab('plugins')}
      />
    );
  }

  if (mode === 'plugin_detail') {
    const selectedId = activePluginId || registry.plugins.find((p) => p.lifecycleState === 'enabled')?.pluginId;
    const record = registry.plugins.find((p) => p.pluginId === selectedId);
    const loaded = record && record.lifecycleState === 'enabled'
      ? store.loadActivePackage(record.pluginId, hostProfile)
      : null;

    if (!record || !loaded || !loaded.ok) {
      return (
        <div className="space-y-4 pb-12">
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <h2 className="text-base font-semibold text-[var(--text)]">Plugin Runner</h2>
            <p className="text-xs text-[var(--text-2)]">
              {record
                ? `${record.displayName} is ${record.lifecycleState}. Enable it in Plugin Studio to run declaratively.`
                : 'Select or enable an installed add-on from Plugin Studio.'}
            </p>
            <button
              type="button"
              onClick={() => setActiveTab('plugins')}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
            >
              Back to Plugin Studio
            </button>
          </div>
        </div>
      );
    }

    const inst = store.loadInstanceState(record.pluginId, record.installationId);
    const renderResult = renderPluginDocument(
      loaded.bundle.manifest,
      loaded.bundle.document,
      inst,
      new Set(record.approvedCapabilities),
      hostSnapshot,
      hostProfile
    );

    return (
      <div className="space-y-4 pb-12">
        <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
          <div className="flex items-start justify-between gap-3 flex-wrap">
            <div className="min-w-0 flex-1">
              <div className="text-[11px] font-mono uppercase tracking-wider text-[var(--ember-text)] tabular-nums">
                {record.pluginId} · v{record.activeVersion}
              </div>
              <h2 className="text-base font-semibold text-[var(--text)] mt-0.5">{record.displayName}</h2>
              <p className="text-xs text-[var(--text-2)] mt-0.5">{record.description}</p>
            </div>
            <button
              type="button"
              onClick={() => setActiveTab('plugins')}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Manage Plugins
            </button>
          </div>

          <PluginDeclarativeRenderer
            pluginId={record.pluginId}
            renderResult={renderResult}
            onExecuteAction={(nodeId, inputs, cancelled) =>
              handleExecutePluginAction(record.pluginId, nodeId, inputs, cancelled)
            }
          />
        </section>
      </div>
    );
  }

  return (
    <div className="space-y-4 pb-12">
      {/* Studio Overview & Host Compatibility Profile */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1">
            <h2 className="text-base font-semibold text-[var(--text)]">Offline Plugin &amp; Add-On Studio</h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
              API v{hostProfile.pluginApiVersion} · Host v{hostProfile.hostVersionName} ({hostProfile.hostVersionCode}) · Declarative schema only
            </p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center justify-center shrink-0">
            <Shield className="w-5 h-5 stroke-[1.75]" />
          </div>
        </div>

        <p className="text-xs text-[var(--text-2)] leading-relaxed">
          Protected boundaries enforced: zero code execution, zero scripts or WebView, zero internet permissions, and zero host Room or alarm table mutations.
        </p>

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

          <button
            type="button"
            disabled={isLoadingSample}
            onClick={handleLoadSample}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 transition-colors disabled:opacity-60"
          >
            <Download className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{isLoadingSample ? 'Staging Sample...' : 'Load Sample .bloomplugin'}</span>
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
        </div>
      </section>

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
                  ID: {pendingReport.manifest.pluginId} · SHA-256: {pendingReport.manifestSha256.slice(0, 12)}
                </div>
              )}
            </div>
            <button
              type="button"
              onClick={() => setPendingReport(null)}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)]"
            >
              Dismiss
            </button>
          </div>

          {pendingReport.isDevelopmentWarningRequired && (
            <div className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-xs text-[var(--ember-text)] flex items-start gap-2">
              <AlertTriangle className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
              <span>Local / unsigned add-on package. Review permissions carefully before enabling.</span>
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
                  className="text-xs px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)]/40 text-[var(--danger)]"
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
                const meta = PLUGIN_CAPABILITY_REGISTRY[capId as keyof typeof PLUGIN_CAPABILITY_REGISTRY];
                const checked = Boolean(selectedCapabilities[capId]);
                return (
                  <label
                    key={capId}
                    className="min-h-[44px] flex items-start gap-2.5 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={(e) =>
                        setSelectedCapabilities((prev) => ({ ...prev, [capId]: e.target.checked }))
                      }
                      className="w-4 h-4 mt-0.5 accent-[var(--primary)]"
                    />
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-medium text-[var(--text)]">
                        {meta ? meta.title : capId}
                        <span className="ml-2 text-[10px] font-mono text-[var(--text-2)]">
                          Tier {meta ? meta.tier : '?'}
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
                  onClick={() => handleActivateStaged(true)}
                  className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                >
                  <Check className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Approve &amp; Enable</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleActivateStaged(false)}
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
            No plugins installed yet. Load the bundled Daily Calm Check-In sample or build one with the Visual Drag &amp; Drop Builder.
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
                        <span className="text-sm font-semibold text-[var(--text)]">{rec.displayName}</span>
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
                      <div className="text-[11px] font-mono text-[var(--text-2)] mt-0.5">
                        {rec.pluginId} · Caps: {rec.approvedCapabilities.length}
                      </div>
                      <p className="text-xs text-[var(--text-2)] mt-1">{rec.description}</p>
                      {rec.lastError && (
                        <div className="text-xs text-[var(--danger)] mt-1">{rec.lastError}</div>
                      )}
                    </div>

                    <button
                      type="button"
                      role="switch"
                      aria-checked={isEnabled}
                      aria-label={`Toggle ${rec.displayName}`}
                      onClick={() => {
                        const res = store.setPluginEnabled(rec.pluginId, !isEnabled);
                        notifyPluginsChanged();
                        showToast(res.ok ? `${rec.displayName} ${!isEnabled ? 'enabled' : 'disabled'}.` : res.error);
                      }}
                      className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium border shrink-0 transition-colors ${
                        isEnabled
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)]'
                      }`}
                    >
                      {isEnabled ? 'Enabled' : 'Enable'}
                    </button>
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

                    {rec.previousVersion && (
                      <button
                        type="button"
                        onClick={() => {
                          const res = store.rollbackPlugin(rec.pluginId, hostProfile);
                          notifyPluginsChanged();
                          showToast(res.ok ? `Rolled back to v${res.record.activeVersion}.` : res.error);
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
                          className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--danger)] text-white text-xs font-medium"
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

      {/* Isolated Plugin-Only Data Export & Import */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
          Isolated Plugin Backups (cairn_plugin_data_v1)
        </h3>
        <p className="text-xs text-[var(--text-2)]">
          Plugin records export and restore strictly inside plugin-owned storage. Host v25 backups cannot be imported here.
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
    </div>
  );
};

interface PluginVisualEditorScreenProps {
  hostSnapshot: ReturnType<typeof buildHostReadSnapshot>;
  savedDrafts: EditorDraftDocument[];
  onSaveDraft: (draft: PluginEditorSession['draft']) => void;
  onStageCompiled: (draft: PluginEditorSession['draft']) => void;
  onExportZip: (draft: PluginEditorSession['draft']) => void;
  onClose: () => void;
}

const PluginVisualEditorScreen: React.FC<PluginVisualEditorScreenProps> = ({
  hostSnapshot,
  savedDrafts,
  onSaveDraft,
  onStageCompiled,
  onExportZip,
  onClose,
}) => {
  const [session, setSession] = useState<PluginEditorSession>(() =>
    startEditorSession(savedDrafts[0] || STARTER_TEMPLATES[0].draft)
  );
  const [draggedNodeId, setDraggedNodeId] = useState<string | null>(null);
  const [simPreset, setSimPreset] = useState<PluginSimulationPresetId>('busy_today');
  const [varKeyInput, setVarKeyInput] = useState('');
  const [varLabelInput, setVarLabelInput] = useState('');
  const [varTypeInput, setVarTypeInput] = useState<PluginValueTypeId>('text');
  const [connectToNodeId, setConnectToNodeId] = useState('');
  const [connectType, setConnectType] = useState<PluginValueTypeId>('text');

  const orderedNodes = useMemo(
    () => [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex),
    [session.draft.document.nodes]
  );

  const selectedNode = orderedNodes.find((n) => n.nodeId === session.selectedNodeId) || null;
  const simulationReport = useMemo(
    () => simulatePluginDraft(session.draft, simPreset, hostSnapshot),
    [session.draft, simPreset, hostSnapshot]
  );

  const filteredPalette = useMemo(
    () =>
      PALETTE_ITEMS.filter(
        (item) =>
          (session.paletteCategory === 'All' || item.category === session.paletteCategory) &&
          (!session.paletteQuery.trim() ||
            item.title.toLowerCase().includes(session.paletteQuery.toLowerCase()) ||
            item.description.toLowerCase().includes(session.paletteQuery.toLowerCase()))
      ),
    [session.paletteCategory, session.paletteQuery]
  );

  const blockingErrors = session.issues.filter((i) => i.severity === 'error');

  return (
    <div className="space-y-4 pb-12">
      {/* Toolbar & Canvas Mode Switch */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start justify-between gap-2 flex-wrap">
          <div>
            <h2 className="text-base font-semibold text-[var(--text)]">Visual Drag &amp; Drop Add-On Builder</h2>
            <p className="text-xs text-[var(--text-2)] tabular-nums">
              {orderedNodes.length} block(s) · {session.draft.document.variables.length} var(s) ·{' '}
              {session.draft.document.connections.length} edge(s)
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
          >
            Back to Studio
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            disabled={session.undoStack.length === 0}
            onClick={() => setSession((s) => undoEditorSession(s))}
            aria-label="Undo"
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-50"
          >
            <Undo2 className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Undo</span>
          </button>

          <button
            type="button"
            disabled={session.redoStack.length === 0}
            onClick={() => setSession((s) => redoEditorSession(s))}
            aria-label="Redo"
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-50"
          >
            <Redo2 className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Redo</span>
          </button>

          <button
            type="button"
            onClick={() => onSaveDraft(session.draft)}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
          >
            <Save className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Save Draft</span>
          </button>

          <button
            type="button"
            disabled={blockingErrors.length > 0}
            onClick={() => onExportZip(session.draft)}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 disabled:opacity-50"
          >
            <Download className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Export .bloomplugin</span>
          </button>

          <button
            type="button"
            disabled={blockingErrors.length > 0}
            onClick={() => onStageCompiled(session.draft)}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 disabled:opacity-50"
          >
            <Check className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Compile &amp; Stage</span>
          </button>
        </div>

        {/* Accessible Mode Toggle */}
        <div className="flex flex-wrap items-center gap-2 pt-1">
          <button
            type="button"
            aria-pressed={session.mode === 'visual_drag_drop'}
            onClick={() => setSession((s) => ({ ...s, mode: 'visual_drag_drop' }))}
            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium border ${
              session.mode === 'visual_drag_drop'
                ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
            }`}
          >
            Visual Canvas (Drag &amp; Drop)
          </button>
          <button
            type="button"
            aria-pressed={session.mode === 'accessible_outline'}
            onClick={() => setSession((s) => ({ ...s, mode: 'accessible_outline' }))}
            className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium border ${
              session.mode === 'accessible_outline'
                ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
            }`}
          >
            Accessible Outline / List
          </button>
        </div>
      </section>

      {/* Starter Templates & Add-On Identity */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-medium text-[var(--text-2)]">Starter Templates:</span>
          {STARTER_TEMPLATES.map((tpl) => (
            <button
              key={tpl.id}
              type="button"
              onClick={() =>
                setSession(
                  startEditorSession({
                    ...tpl.draft,
                    draftId: `draft_${Date.now() % 100000}`,
                    updatedAtEpochMs: Date.now(),
                  })
                )
              }
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)]"
            >
              {tpl.title}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
          <label className="flex flex-col gap-1">
            <span className="text-[11px] text-[var(--text-2)]">Add-On Display Name</span>
            <input
              type="text"
              value={session.draft.displayName}
              onChange={(e) =>
                setSession((s) => applyDraftChange(s, { ...s.draft, displayName: e.target.value }))
              }
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
            />
          </label>
          <label className="flex flex-col gap-1">
            <span className="text-[11px] text-[var(--text-2)]">Plugin ID</span>
            <input
              type="text"
              value={session.draft.pluginId}
              onChange={(e) =>
                setSession((s) => applyDraftChange(s, { ...s.draft, pluginId: e.target.value }))
              }
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
            />
          </label>
          <label className="flex flex-col gap-1">
            <span className="text-[11px] text-[var(--text-2)]">Version</span>
            <input
              type="text"
              value={session.draft.version}
              onChange={(e) =>
                setSession((s) => applyDraftChange(s, { ...s.draft, version: e.target.value }))
              }
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
            />
          </label>
        </div>
      </section>

      {/* Searchable Block Palette */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">Block Palette</h3>
          <input
            type="search"
            placeholder="Filter blocks..."
            aria-label="Filter block palette"
            value={session.paletteQuery}
            onChange={(e) => setSession((s) => ({ ...s, paletteQuery: e.target.value }))}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
          />
        </div>

        <div className="flex flex-wrap gap-1.5">
          {PALETTE_CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setSession((s) => ({ ...s, paletteCategory: cat }))}
              className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border ${
                session.paletteCategory === cat
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2">
          {filteredPalette.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setSession((s) => addNodeFromPalette(s, item))}
              className="min-h-[56px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left flex items-start justify-between gap-2"
            >
              <div className="min-w-0">
                <div className="text-xs font-medium text-[var(--text)]">{item.title}</div>
                <div className="text-[11px] text-[var(--text-2)] mt-0.5">{item.description}</div>
              </div>
              <Plus className="w-4 h-4 stroke-[1.75] text-[var(--primary)] shrink-0 mt-0.5" />
            </button>
          ))}
        </div>
      </section>

      {/* Canvas / Outline Sequence + Block Inspector */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
        <section className="lg:col-span-7 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5">
          <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
            {session.mode === 'visual_drag_drop'
              ? 'Visual Drag & Drop Flow (Drag handle or use Up/Down)'
              : 'Accessible Outline Sequence'}
          </h3>

          {orderedNodes.map((node, idx) => {
            const isSelected = node.nodeId === session.selectedNodeId;
            return (
              <div
                key={node.nodeId}
                draggable={session.mode === 'visual_drag_drop'}
                onDragStart={() => setDraggedNodeId(node.nodeId)}
                onDragOver={(e) => e.preventDefault()}
                onDrop={() => {
                  if (draggedNodeId && draggedNodeId !== node.nodeId) {
                    setSession((s) => moveNodeToIndex(s, draggedNodeId, idx));
                  }
                  setDraggedNodeId(null);
                }}
                onDragEnd={() => setDraggedNodeId(null)}
                aria-label={describeNodeForAccessibility(node, idx, orderedNodes.length)}
                className={`p-3 rounded-xl border transition-colors ${
                  isSelected
                    ? 'bg-[var(--surface-raised)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                }`}
              >
                <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => setSession((s) => ({ ...s, selectedNodeId: node.nodeId }))}
                    className="min-h-[44px] flex items-center gap-2 text-left w-full sm:flex-1 min-w-0"
                  >
                    {session.mode === 'visual_drag_drop' && (
                      <GripVertical className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                    )}
                    <span className="text-[11px] font-mono text-[var(--ember-text)] tabular-nums shrink-0">
                      #{idx + 1}
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-semibold text-[var(--text)] break-words">{node.title}</div>
                      <div className="text-[11px] text-[var(--text-2)] break-words">
                        {PLUGIN_NODE_TYPE_LABELS[node.type as PluginNodeTypeId] || node.type}
                        {node.capabilityRequired ? ` · ${node.capabilityRequired}` : ''}
                      </div>
                    </div>
                  </button>

                  <div className="flex items-center justify-end gap-1 shrink-0">
                    <button
                      type="button"
                      disabled={idx === 0}
                      aria-label={`Move ${node.title} up`}
                      onClick={() => setSession((s) => moveNodeByStep(s, node.nodeId, -1))}
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center disabled:opacity-40"
                    >
                      <ArrowUp className="w-3.5 h-3.5 stroke-[1.75]" />
                    </button>
                    <button
                      type="button"
                      disabled={idx === orderedNodes.length - 1}
                      aria-label={`Move ${node.title} down`}
                      onClick={() => setSession((s) => moveNodeByStep(s, node.nodeId, 1))}
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center disabled:opacity-40"
                    >
                      <ArrowDown className="w-3.5 h-3.5 stroke-[1.75]" />
                    </button>
                    <button
                      type="button"
                      aria-label={`Duplicate ${node.title}`}
                      onClick={() => setSession((s) => duplicateNode(s, node.nodeId))}
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center"
                    >
                      <Copy className="w-3.5 h-3.5 stroke-[1.75]" />
                    </button>
                    <button
                      type="button"
                      aria-label={`Delete ${node.title}`}
                      onClick={() => setSession((s) => deleteNode(s, node.nodeId))}
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--danger)] flex items-center justify-center"
                    >
                      <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </section>

        {/* Inspector + Typed Variables & DAG Connections */}
        <section className="lg:col-span-5 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
          <div className="flex items-center gap-1.5">
            <Edit3 className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
            <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
              Block Inspector
            </h3>
          </div>

          {selectedNode ? (
            <div className="space-y-2.5">
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Block Title</span>
                <input
                  type="text"
                  value={selectedNode.title}
                  onChange={(e) =>
                    setSession((s) => updateNode(s, { ...selectedNode, title: e.target.value }))
                  }
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>

              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Body / Template</span>
                <textarea
                  rows={2}
                  value={selectedNode.body}
                  onChange={(e) =>
                    setSession((s) => updateNode(s, { ...selectedNode, body: e.target.value }))
                  }
                  className="px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>

              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Action Button Label</span>
                <input
                  type="text"
                  value={selectedNode.actionLabel || ''}
                  onChange={(e) =>
                    setSession((s) =>
                      updateNode(s, { ...selectedNode, actionLabel: e.target.value || undefined })
                    )
                  }
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>

              {selectedNode.type === 'navigate' && (
                <label className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">Approved Host Route</span>
                  <select
                    value={selectedNode.targetRoute || 'timeblocking'}
                    onChange={(e) =>
                      setSession((s) => updateNode(s, { ...selectedNode, targetRoute: e.target.value }))
                    }
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    {APPROVED_HOST_NAVIGATION_ROUTES.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                </label>
              )}

              {/* DAG Connection Creator */}
              {orderedNodes.length > 1 && (
                <div className="pt-2 border-t border-[var(--line)] space-y-2">
                  <div className="text-[11px] font-medium text-[var(--text-2)]">Connect Output (DAG Only)</div>
                  <div className="flex flex-wrap items-center gap-2">
                    <select
                      aria-label="Connect target block"
                      value={connectToNodeId}
                      onChange={(e) => setConnectToNodeId(e.target.value)}
                      className="min-h-[44px] flex-1 px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="">Select target block...</option>
                      {orderedNodes
                        .filter((n) => n.nodeId !== selectedNode.nodeId)
                        .map((n) => (
                          <option key={n.nodeId} value={n.nodeId}>
                            {n.title}
                          </option>
                        ))}
                    </select>
                    <select
                      aria-label="Connection type"
                      value={connectType}
                      onChange={(e) => setConnectType(e.target.value as PluginValueTypeId)}
                      className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="text">text</option>
                      <option value="number">number</option>
                      <option value="boolean">boolean</option>
                      <option value="duration_minutes">duration_minutes</option>
                    </select>
                    <button
                      type="button"
                      disabled={!connectToNodeId}
                      onClick={() => {
                        if (!connectToNodeId) return;
                        setSession((s) => connectNodes(s, selectedNode.nodeId, connectToNodeId, connectType));
                        setConnectToNodeId('');
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] disabled:opacity-40"
                    >
                      Connect
                    </button>
                  </div>
                </div>
              )}
            </div>
          ) : (
            <p className="text-xs text-[var(--text-2)]">Select any block in the sequence to inspect its fields.</p>
          )}

          {/* Typed Variables Quick Add */}
          <div className="pt-2 border-t border-[var(--line)] space-y-2">
            <div className="text-[11px] font-medium text-[var(--text-2)]">Add Typed Variable</div>
            <div className="flex flex-wrap items-center gap-2">
              <input
                type="text"
                placeholder="key (e.g. calm_score)"
                value={varKeyInput}
                onChange={(e) => setVarKeyInput(e.target.value)}
                className="min-h-[44px] flex-1 px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
              />
              <input
                type="text"
                placeholder="Label"
                value={varLabelInput}
                onChange={(e) => setVarLabelInput(e.target.value)}
                className="min-h-[44px] flex-1 px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
              <select
                value={varTypeInput}
                onChange={(e) => setVarTypeInput(e.target.value as PluginValueTypeId)}
                className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                <option value="text">text</option>
                <option value="number">number</option>
                <option value="boolean">boolean</option>
                <option value="duration_minutes">duration_minutes</option>
              </select>
              <button
                type="button"
                disabled={!varKeyInput.trim()}
                onClick={() => {
                  setSession((s) =>
                    addVariable(s, {
                      key: varKeyInput.trim(),
                      label: varLabelInput.trim() || varKeyInput.trim(),
                      type: varTypeInput,
                      defaultValue: varTypeInput === 'boolean' ? 'false' : varTypeInput === 'number' ? '0' : '',
                      required: false,
                    })
                  );
                  setVarKeyInput('');
                  setVarLabelInput('');
                }}
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] disabled:opacity-40"
              >
                Add Var
              </button>
            </div>
          </div>

          {session.draft.document.connections.length > 0 && (
            <div className="pt-2 border-t border-[var(--line)] space-y-1">
              <div className="text-[11px] font-medium text-[var(--text-2)]">Active Connections</div>
              {session.draft.document.connections.map((edge) => (
                <div
                  key={edge.edgeId}
                  className="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs"
                >
                  <span className="font-mono text-[11px] text-[var(--text)] truncate">
                    {edge.fromNodeId} → {edge.toNodeId} ({edge.dataType})
                  </span>
                  <button
                    type="button"
                    onClick={() => setSession((s) => disconnectEdge(s, edge.edgeId))}
                    className="min-h-[44px] px-2 text-xs text-[var(--danger)]"
                  >
                    Remove
                  </button>
                </div>
              ))}
            </div>
          )}

          {session.issues.length > 0 && (
            <div className="pt-2 border-t border-[var(--line)] space-y-1">
              {session.issues.map((issue, idx) => (
                <div
                  key={`${issue.code}_${idx}`}
                  className="text-xs px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)]/40 text-[var(--danger)]"
                >
                  [{issue.code}] {issue.message}
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Deterministic Simulator & Live Validation Preview */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
            Deterministic Plugin Simulator &amp; Preview
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {(
              [
                ['low_energy_empty', 'Low-Energy Empty'],
                ['busy_today', 'Busy Today'],
                ['missing_permissions', 'Missing Permissions'],
                ['boundary_test', 'Boundary Test'],
              ] as Array<[PluginSimulationPresetId, string]>
            ).map(([presetId, label]) => (
              <button
                key={presetId}
                type="button"
                onClick={() => setSimPreset(presetId)}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border ${
                  simPreset === presetId
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <div className="text-xs text-[var(--text-2)] tabular-nums">
          Preset: <strong className="text-[var(--text)]">{simulationReport.presetLabel}</strong> · Action check:{' '}
          <span className="font-mono text-[var(--ember-text)]">{simulationReport.simulatedActionStatus}</span> —{' '}
          {simulationReport.simulatedActionMessage}
        </div>

        <PluginDeclarativeRenderer
          pluginId={session.draft.pluginId}
          renderResult={simulationReport.renderResult}
          onExecuteAction={() => {
            // Simulation sandbox preview only
          }}
        />
      </section>
    </div>
  );
};
