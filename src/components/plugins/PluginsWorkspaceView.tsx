import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowDown,
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Clock,
  Compass,
  Copy,
  Download,
  Edit3,
  FolderInput,
  FolderOpen,
  GripVertical,
  Layers,
  Play,
  Plus,
  Redo2,
  RotateCcw,
  Save,
  Shield,
  SlidersHorizontal,
  Trash2,
  Undo2,
  Upload,
  Wrench,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { executePluginNodeAction, renderPluginDocument } from '../../plugins/pluginInterpreter';
import {
  addRouteToDraft,
  addVariable,
  analyzeDeleteImpact,
  applyDraftChange,
  canPerformOutlineOp,
  compileDraftToManifestAndDoc,
  compileDraftToZipBytes,
  computeHierarchyDepthOfNode,
  connectNodes,
  deleteNodeSafely,
  deleteRouteFromDraft,
  describeBlockInPlainEnglish,
  describeNodeForAccessibility,
  describePermissionInPlainEnglish,
  describeTemplateGoal,
  disconnectEdge,
  duplicateNodeWithUniqueIds,
  explainIssueInPlainEnglish,
  extractComponent,
  indentNode,
  insertNodeFromPaletteRelative,
  loadSamplePluginBundleBytes,
  moveNodeByStep,
  moveNodeRelative,
  outdentNode,
  PALETTE_CATEGORIES,
  PALETTE_ITEMS,
  redoEditorSession,
  type SamplePluginSlug,
  setNodeRoute,
  simulatePluginDraft,
  STARTER_TEMPLATES,
  startEditorSession,
  summarizeDraftDiff,
  toggleDraftTargetSlot,
  undoEditorSession,
  updateNode,
  updateRouteInDraft,
  wrapInContainer,
} from '../../plugins/pluginEditorEngine';
import {
  getSharedPluginStore,
  runAndCommitPluginAction,
  stageFolderFilesIntoStore,
} from '../../plugins/pluginHostBridge';
import type { IsolatedPluginStore } from '../../plugins/pluginStorage';
import {
  ALLOWED_PLUGIN_CAPABILITIES,
  ALLOWED_THEME_TOKENS,
  ALLOWED_VALUE_TYPES,
  APPROVED_PLUGIN_SLOTS,
  createHostCompatibilityProfile,
  PLUGIN_CAPABILITY_REGISTRY,
  PLUGIN_NODE_TYPE_LABELS,
  PLUGIN_SLOT_BUDGETS,
  type BuilderDropPlacement,
  type DeleteImpactReport,
  type DraftHistoryCheckpoint,
  type EditorDraftDocument,
  type EditorRecoverySnapshot,
  type InstalledPluginRecord,
  type PluginEditorSession,
  type PluginInstanceState,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginPaletteItem,
  type PluginScreenRouteDef,
  type PluginSimulationPresetId,
  type PluginSlotId,
  type PluginValidationReport,
  type PluginValueTypeId,
} from '../../plugins/pluginSchema';
import { readPluginZipAsync } from '../../plugins/pluginZip';
import { soundManager } from '../../utils/soundHaptics';
import { PluginDeclarativeRenderer, type PluginActionOptions } from './PluginDeclarativeRenderer';
import { AppearanceMediaStudioPanel } from './AppearanceMediaStudioPanel';

export type PluginsWorkspaceMode = 'plugins' | 'plugin_detail' | 'plugin_editor';

interface PluginsWorkspaceViewProps {
  mode: PluginsWorkspaceMode;
}

const SAMPLE_SLUGS: Array<{ slug: SamplePluginSlug; label: string }> = [
  { slug: 'daily-calm-checkin', label: 'Sample: Daily Calm' },
  { slug: 'psycho-cybernetics', label: 'Sample: Psycho-Cybernetics' },
  { slug: 'second-brain', label: 'Sample: Second Brain' },
  { slug: 'journal-hub', label: 'Sample: Journal Hub' },
];

export const PluginsWorkspaceView: React.FC<PluginsWorkspaceViewProps> = ({ mode }) => {
  const {
    setActiveTab,
    showToast,
    activePluginId,
    setActivePluginId,
    pluginRevision,
    notifyPluginsChanged,
  } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);

  const registry = useMemo(() => store.loadRegistrySafe(), [store, pluginRevision]);
  const drafts = useMemo(() => store.listEditorDrafts(), [store, pluginRevision]);
  const orphanedData = useMemo(() => store.scanOrphanedData(), [store, pluginRevision]);

  const [pendingReport, setPendingReport] = useState<PluginValidationReport | null>(null);
  const [selectedCapabilities, setSelectedCapabilities] = useState<Record<string, boolean>>({});
  const [exportJsonText, setExportJsonText] = useState<string>('');
  const [importBackupText, setImportBackupText] = useState<string>('');
  const [uninstallConfirmId, setUninstallConfirmId] = useState<string | null>(null);
  const [isLoadingSample, setIsLoadingSample] = useState<SamplePluginSlug | null>(null);
  const [studioTab, setStudioTab] = useState<'library' | 'appearance'>('library');

  const stageWithCapabilityDefaults = (report: PluginValidationReport) => {
    setPendingReport(report);
    const defaults: Record<string, boolean> = {};
    for (const cap of report.manifest?.requestedCapabilities || []) {
      defaults[cap] = true;
    }
    setSelectedCapabilities(defaults);
  };

  const handleLoadSample = async (slug: SamplePluginSlug) => {
    soundManager.playChime('click');
    setIsLoadingSample(slug);
    try {
      const entries = await loadSamplePluginBundleBytes(slug);
      const { report } = store.stageAndValidatePackage(entries, hostProfile);
      stageWithCapabilityDefaults(report);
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
    const approved = pendingReport.manifest.requestedCapabilities.filter((c) =>
      Boolean(selectedCapabilities[c])
    );
    const res = store.activateStagedPlugin(
      pendingReport.manifest.pluginId,
      pendingReport.manifestSha256,
      approved,
      enableImmediately,
      hostProfile
    );
    if (!res.ok) {
      showToast(res.error);
      return;
    }
    setPendingReport(null);
    notifyPluginsChanged();
    soundManager.playChime('success');
    showToast(
      enableImmediately
        ? `${res.record.displayName} enabled.`
        : `${res.record.displayName} installed disabled.`
    );
  };

  const handleExecutePluginAction = (
    pluginId: string,
    nodeId: string,
    inputs: Record<string, string>,
    options?: PluginActionOptions
  ) => {
    const res = runAndCommitPluginAction({
      store,
      pluginId,
      nodeId,
      formInputs: inputs,
      targetRecordId: options?.targetRecordId,
      confirmed: options?.confirmed,
      cancelled: options?.cancelled,
      hostProfile,
    });
    notifyPluginsChanged();
    soundManager.playChime(res.ok ? 'success' : 'click');
    showToast(res.reason);
  };

  if (mode === 'plugin_editor') {
    return (
      <PluginVisualEditorScreen
        store={store}
        savedDrafts={drafts}
        showToast={showToast}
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
    const selectedId =
      activePluginId || registry.plugins.find((p) => p.lifecycleState === 'enabled')?.pluginId;
    const record = registry.plugins.find((p) => p.pluginId === selectedId);
    const loaded =
      record && record.lifecycleState === 'enabled'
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
      hostProfile
    );

    return (
      <div className="space-y-4 pb-28">
        <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
          <div className="flex items-start justify-between gap-3 flex-wrap">
            <div className="min-w-0 flex-1">
              <div className="text-[11px] font-mono uppercase tracking-wider text-[var(--ember-text)] tabular-nums">
                {record.pluginId} · v{record.activeVersion} · Tier {record.tier ?? 1}
              </div>
              <h2 className="text-base font-semibold text-[var(--text)] mt-0.5">
                {record.displayName}
              </h2>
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
            onExecuteAction={(nodeId, inputs, opts) =>
              handleExecutePluginAction(record.pluginId, nodeId, inputs, opts)
            }
          />
        </section>
      </div>
    );
  }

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
              onClick={() => setPendingReport(null)}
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
                      onChange={(e) =>
                        setSelectedCapabilities((prev) => ({
                          ...prev,
                          [capId]: e.target.checked,
                        }))
                      }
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
    </div>
  );
};

interface PluginVisualEditorScreenProps {
  store: IsolatedPluginStore;
  savedDrafts: EditorDraftDocument[];
  showToast: (msg: string) => void;
  onSaveDraft: (draft: PluginEditorSession['draft']) => void;
  onStageCompiled: (draft: PluginEditorSession['draft']) => void;
  onExportZip: (draft: PluginEditorSession['draft']) => void;
  onClose: () => void;
}

type BuilderStep = 1 | 2 | 3;

const SIM_PRESET_LABELS: Array<{
  id: PluginSimulationPresetId;
  friendlyLabel: string;
  helperText: string;
}> = [
  {
    id: 'empty_offline',
    friendlyLabel: 'Empty Start',
    helperText: 'Shows what a user sees the very first time they open your add-on.',
  },
  {
    id: 'saved_record',
    friendlyLabel: 'Saved Record',
    helperText: 'Previews how a saved reflection or note looks in the list.',
  },
  {
    id: 'missing_permissions',
    friendlyLabel: 'Without Permissions',
    helperText: 'Verifies that denied permissions block safely without crashing.',
  },
  {
    id: 'boundary_quota',
    friendlyLabel: 'Boundary Quota',
    helperText: 'Checks length limits when a user enters long offline text.',
  },
];

const DEPTH_INDENT_CLASSES = ['ml-0', 'ml-4', 'ml-8', 'ml-12'] as const;

function formatTimeHHMM(epochMs: number): string {
  try {
    return new Date(epochMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  } catch {
    return 'just now';
  }
}

function draftsHaveStructuralDifference(a: EditorDraftDocument, b: EditorDraftDocument): boolean {
  return (
    JSON.stringify({
      displayName: a.displayName,
      description: a.description,
      version: a.version,
      tier: a.tier ?? 1,
      requestedCapabilities: a.requestedCapabilities,
      document: a.document,
    }) !==
    JSON.stringify({
      displayName: b.displayName,
      description: b.description,
      version: b.version,
      tier: b.tier ?? 1,
      requestedCapabilities: b.requestedCapabilities,
      document: b.document,
    })
  );
}

function createPreviewInstanceState(draft: EditorDraftDocument): PluginInstanceState {
  return {
    pluginId: draft.pluginId,
    installationId: 'live_preview',
    dataSchemaVersion: 1,
    values: {},
    records: {},
    processedCorrelationIds: [],
    updatedAtEpochMs: 1_765_000_000_000,
    activeRouteId: draft.document.routes?.[0]?.routeId ?? 'main',
    routeStack: [],
    routeArgs: {},
  };
}

const PluginVisualEditorScreen: React.FC<PluginVisualEditorScreenProps> = ({
  store,
  savedDrafts,
  showToast,
  onSaveDraft,
  onStageCompiled,
  onExportZip,
  onClose,
}) => {
  const initialDraft = savedDrafts[0] || STARTER_TEMPLATES[0].draft;
  const [session, setSession] = useState<PluginEditorSession>(() =>
    startEditorSession(initialDraft)
  );
  const [step, setStep] = useState<BuilderStep>(1);
  const [showAdvanced, setShowAdvanced] = useState<boolean>(false);
  const [draggedNodeId, setDraggedNodeId] = useState<string | null>(null);
  const [dragOverTarget, setDragOverTarget] = useState<{
    nodeId: string;
    placement: BuilderDropPlacement;
  } | null>(null);
  const [insertPlacement, setInsertPlacement] = useState<BuilderDropPlacement>('after');
  const [addChildForId, setAddChildForId] = useState<string | null>(null);
  const [pendingDeleteImpact, setPendingDeleteImpact] = useState<DeleteImpactReport | null>(null);
  const [showHistoryModal, setShowHistoryModal] = useState<boolean>(false);
  const [checkpointReasonInput, setCheckpointReasonInput] = useState<string>('Manual Snapshot');
  const [draftHistory, setDraftHistory] = useState<DraftHistoryCheckpoint[]>(() =>
    store.listDraftCheckpoints(initialDraft.draftId)
  );
  const [lastAutosavedAt, setLastAutosavedAt] = useState<number | null>(null);
  const [pendingRecovery, setPendingRecovery] = useState<EditorRecoverySnapshot | null>(() => {
    const rec = store.loadRecoveryDraft();
    if (!rec) return null;
    const savedMatch = savedDrafts.find((d) => d.draftId === rec.draft.draftId);
    const baseline = savedMatch || initialDraft;
    if (!draftsHaveStructuralDifference(rec.draft, baseline)) {
      return null;
    }
    if (savedMatch && rec.savedAtEpochMs <= (savedMatch.updatedAtEpochMs || 0)) {
      return null;
    }
    return rec;
  });
  const [actionFeedback, setActionFeedback] = useState<string | null>(null);

  // Phase 5: Multi-Screen Route Manager & Active Screen Switcher State
  const [activeRouteId, setActiveRouteId] = useState<string>(
    () => initialDraft.document.routes?.[0]?.routeId ?? 'main'
  );
  const [showScreenManagerModal, setShowScreenManagerModal] = useState<boolean>(false);
  const [newRouteIdInput, setNewRouteIdInput] = useState<string>('');
  const [newRouteTitleInput, setNewRouteTitleInput] = useState<string>('');
  const [newRouteDescInput, setNewRouteDescInput] = useState<string>('');
  const [renamingRouteId, setRenamingRouteId] = useState<string | null>(null);
  const [renameRouteTitleInput, setRenameRouteTitleInput] = useState<string>('');
  const [confirmDeleteRoute, setConfirmDeleteRoute] = useState<PluginScreenRouteDef | null>(null);

  const declaredRoutes = useMemo<PluginScreenRouteDef[]>(() => {
    return session.draft.document.routes && session.draft.document.routes.length > 0
      ? session.draft.document.routes
      : [{ routeId: 'main', title: 'Main Screen', description: 'Primary landing screen' }];
  }, [session.draft.document.routes]);

  useEffect(() => {
    if (!declaredRoutes.some((r) => r.routeId === activeRouteId)) {
      const fallback = declaredRoutes[0]?.routeId ?? 'main';
      setActiveRouteId(fallback);
      setPreviewState((p) => ({ ...p, activeRouteId: fallback }));
    }
  }, [declaredRoutes, activeRouteId]);

  const handleSelectRoute = (rId: string) => {
    setActiveRouteId(rId);
    setPreviewState((p) => ({ ...p, activeRouteId: rId }));
    setSession((s) => {
      const firstOnRoute = [...s.draft.document.nodes]
        .sort((a, b) => a.orderIndex - b.orderIndex)
        .find((n) => (n.routeId || 'main') === rId);
      return {
        ...s,
        selectedNodeId: firstOnRoute ? firstOnRoute.nodeId : null,
      };
    });
  };

  const [simPreset, setSimPreset] = useState<PluginSimulationPresetId>('empty_offline');
  const [varKeyInput, setVarKeyInput] = useState('');
  const [varLabelInput, setVarLabelInput] = useState('');
  const [varTypeInput, setVarTypeInput] = useState<PluginValueTypeId>('text');
  const [connectToNodeId, setConnectToNodeId] = useState('');
  const [connectType, setConnectType] = useState<PluginValueTypeId>('text');

  // Interactive sandbox state for Step 2 Live Preview
  const [previewState, setPreviewState] = useState<PluginInstanceState>(() =>
    createPreviewInstanceState(initialDraft)
  );
  const [previewNotice, setPreviewNotice] = useState<string>(
    'Interactive offline preview — try tapping buttons or saving an entry.'
  );

  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);
  const didMountRef = useRef(false);

  // Sync draft history whenever active draftId switches
  useEffect(() => {
    setDraftHistory(store.listDraftCheckpoints(session.draft.draftId));
  }, [store, session.draft.draftId]);

  // Debounced autosave to isolated recovery slot (never overwrites unread recovery prompt)
  useEffect(() => {
    if (!didMountRef.current) {
      didMountRef.current = true;
      return;
    }
    if (pendingRecovery) return;
    const timer = window.setTimeout(() => {
      const saved = store.saveRecoveryDraft({
        draft: session.draft,
        selectedNodeId: session.selectedNodeId,
        mode: session.mode,
        savedAtEpochMs: Date.now(),
      });
      setLastAutosavedAt(saved.savedAtEpochMs);
    }, 800);
    return () => window.clearTimeout(timer);
  }, [store, session.draft, session.selectedNodeId, session.mode, pendingRecovery]);

  useEffect(() => {
    setPreviewState((prev) => {
      const validRoutes = new Set(
        (session.draft.document.routes || []).map((r) => r.routeId)
      );
      const nextRoute =
        prev.pluginId === session.draft.pluginId &&
        (validRoutes.size === 0 || validRoutes.has(prev.activeRouteId || 'main'))
          ? prev.activeRouteId
          : session.draft.document.routes?.[0]?.routeId ?? 'main';
      return {
        ...prev,
        pluginId: session.draft.pluginId,
        activeRouteId: nextRoute,
      };
    });
  }, [session.draft.pluginId, session.draft.document.routes]);

  const orderedNodes = useMemo(
    () => [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex),
    [session.draft.document.nodes]
  );

  const currentRouteId = activeRouteId || declaredRoutes[0]?.routeId || 'main';
  const screenNodes = useMemo(
    () => orderedNodes.filter((n) => (n.routeId || 'main') === currentRouteId),
    [orderedNodes, currentRouteId]
  );

  const nodeMap = useMemo(
    () => new Map(orderedNodes.map((n) => [n.nodeId, n])),
    [orderedNodes]
  );

  const selectedNode = orderedNodes.find((n) => n.nodeId === session.selectedNodeId) || null;
  const compiledDraft = useMemo(
    () => compileDraftToManifestAndDoc(session.draft),
    [session.draft]
  );
  const livePreviewRender = useMemo(
    () =>
      renderPluginDocument(
        compiledDraft.manifest,
        compiledDraft.document,
        previewState,
        new Set(compiledDraft.manifest.requestedCapabilities),
        hostProfile
      ),
    [compiledDraft, previewState, hostProfile]
  );

  const simulationReport = useMemo(
    () => simulatePluginDraft(session.draft, simPreset, hostProfile),
    [session.draft, simPreset, hostProfile]
  );

  const filteredPalette = useMemo(
    () =>
      PALETTE_ITEMS.filter(
        (item) =>
          (session.paletteCategory === 'All' || item.category === session.paletteCategory) &&
          (!session.paletteQuery.trim() ||
            item.title.toLowerCase().includes(session.paletteQuery.toLowerCase()) ||
            describeBlockInPlainEnglish(item.nodeType)
              .toLowerCase()
              .includes(session.paletteQuery.toLowerCase()))
      ),
    [session.paletteCategory, session.paletteQuery]
  );

  const blockingErrors = session.issues.filter((i) => i.severity === 'error');
  const isFormOrRecordNode = (node: PluginNodeDef) =>
    node.type === 'form' ||
    node.type === 'state_write' ||
    node.type === 'record_list' ||
    node.type === 'delete_record' ||
    node.type === 'search_bar' ||
    node.type === 'wikilink_index';

  const applyMutationResult = (
    compute: (cur: PluginEditorSession) => ReturnType<typeof insertNodeFromPaletteRelative>
  ) => {
    setSession((cur) => {
      const res = compute(cur);
      if (!res.accepted) {
        setActionFeedback(res.rejectionReason || 'Action blocked by safety guard.');
        return cur;
      }
      setActionFeedback(res.noticeMessage || null);
      return res.session;
    });
  };

  const handleLoadStarter = (draftTemplate: EditorDraftDocument) => {
    const nextDraft: EditorDraftDocument = {
      ...draftTemplate,
      draftId: `draft_${Date.now() % 100000}`,
      updatedAtEpochMs: Date.now(),
    };
    setPendingRecovery(null);
    setSession(startEditorSession(nextDraft));
    setPreviewState(createPreviewInstanceState(nextDraft));
    setPreviewNotice('Loaded template into interactive preview.');
    setActionFeedback(`Loaded starter template "${draftTemplate.displayName}".`);
  };

  const handleSaveDraftAndCheckpoint = () => {
    const now = Date.now();
    const stamped = { ...session.draft, updatedAtEpochMs: now };
    onSaveDraft(stamped);
    const updatedList = store.saveDraftCheckpoint(stamped, 'Saved Draft', now, 15);
    setDraftHistory(updatedList);
    store.saveRecoveryDraft({
      draft: stamped,
      selectedNodeId: session.selectedNodeId,
      mode: session.mode,
      savedAtEpochMs: now,
    });
    setLastAutosavedAt(now);
    setPendingRecovery(null);
    setActionFeedback('Draft saved & snapshot recorded in Version History.');
  };

  const handleRequestDeleteNode = (nodeId: string) => {
    const impact = analyzeDeleteImpact(session.draft, nodeId);
    if (impact.hasWarnings) {
      setPendingDeleteImpact(impact);
    } else {
      applyMutationResult((s) => deleteNodeSafely(s, nodeId));
    }
  };

  const handlePreviewExecute = (
    nodeId: string,
    inputs: Record<string, string>,
    options?: PluginActionOptions
  ) => {
    const node = compiledDraft.document.nodes.find((n) => n.nodeId === nodeId);
    const exec = executePluginNodeAction(
      compiledDraft.manifest,
      compiledDraft.document,
      previewState,
      new Set(compiledDraft.manifest.requestedCapabilities),
      nodeId,
      inputs,
      {
        pluginId: compiledDraft.manifest.pluginId,
        installationId: 'live_preview',
        schemaVersion: 1,
        capabilityName: node?.capabilityRequired || 'plugin.storage',
        correlationId: `preview_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
        nowEpochMs: Date.now(),
        targetRecordId: options?.targetRecordId,
        confirmed: options?.confirmed,
        cancelled: options?.cancelled,
      },
      hostProfile
    );
    setPreviewState(exec.nextState);
    setPreviewNotice(exec.reason);
  };

  return (
    <div className="space-y-4 pb-28">
      {/* Crash Recovery Banner */}
      {pendingRecovery && (
        <section
          role="region"
          aria-label="Autosave recovery"
          className="p-3.5 rounded-xl bg-[var(--surface-raised)] border border-[var(--primary)] flex flex-wrap items-center justify-between gap-2.5"
        >
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-[var(--text)]">
              Autosave recovered ({formatTimeHHMM(pendingRecovery.savedAtEpochMs)})
            </div>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Uncommitted edits for &quot;{pendingRecovery.draft.displayName || pendingRecovery.draft.pluginId}&quot; were found locally.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                const recovered = startEditorSession(pendingRecovery.draft);
                setSession({
                  ...recovered,
                  selectedNodeId: pendingRecovery.selectedNodeId ?? recovered.selectedNodeId,
                  mode: pendingRecovery.mode,
                });
                setPendingRecovery(null);
                setActionFeedback('Restored autosaved session.');
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
            >
              Restore Autosaved
            </button>
            <button
              type="button"
              onClick={() => {
                store.clearRecoveryDraft();
                setPendingRecovery(null);
                setActionFeedback('Discarded uncommitted autosave.');
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Discard
            </button>
          </div>
        </section>
      )}

      {/* Header Toolbar & 3-Step Guided Stepper */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start justify-between gap-3 flex-wrap">
          <div className="min-w-0 flex-1">
            <h2 className="text-base font-semibold text-[var(--text)]">
              Create or Customize Add-On
            </h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
              {orderedNodes.length} block(s) · 100% offline ·{' '}
              {blockingErrors.length === 0
                ? 'Ready to install'
                : `${blockingErrors.length} quick fix(es) needed`}
              {' · '}
              {lastAutosavedAt ? `Autosaved · ${formatTimeHHMM(lastAutosavedAt)}` : 'Autosave ready'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled={session.undoStack.length === 0}
              onClick={() => {
                setSession((s) => undoEditorSession(s));
                setActionFeedback('Undid last change.');
              }}
              aria-label="Undo"
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-50"
            >
              <Undo2 className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Undo</span>
            </button>
            <button
              type="button"
              disabled={session.redoStack.length === 0}
              onClick={() => {
                setSession((s) => redoEditorSession(s));
                setActionFeedback('Redid change.');
              }}
              aria-label="Redo"
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-50"
            >
              <Redo2 className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Redo</span>
            </button>
            <button
              type="button"
              onClick={() => {
                setDraftHistory(store.listDraftCheckpoints(session.draft.draftId));
                setShowHistoryModal(true);
              }}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 tabular-nums"
            >
              <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>History ({draftHistory.length})</span>
            </button>
            <button
              type="button"
              onClick={handleSaveDraftAndCheckpoint}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
            >
              <Save className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Save Draft</span>
            </button>
            <button
              type="button"
              aria-expanded={showAdvanced}
              onClick={() => setShowAdvanced((v) => !v)}
              className={`min-h-[44px] px-3 py-2 rounded-lg border text-xs font-medium inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 ${
                showAdvanced
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
              }`}
            >
              <SlidersHorizontal className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>{showAdvanced ? 'Hide Advanced Controls' : 'Show Advanced Controls'}</span>
              {showAdvanced ? (
                <ChevronUp className="w-3.5 h-3.5 stroke-[1.75]" />
              ) : (
                <ChevronDown className="w-3.5 h-3.5 stroke-[1.75]" />
              )}
            </button>
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Back to Studio
            </button>
          </div>
        </div>

        {actionFeedback && (
          <div className="px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 text-xs text-[var(--ember-text)]">
            <span>{actionFeedback}</span>
            <button
              type="button"
              aria-label="Dismiss builder notice"
              onClick={() => setActionFeedback(null)}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center text-[var(--text-2)]"
            >
              <X className="w-3.5 h-3.5 stroke-[1.75]" />
            </button>
          </div>
        )}

        {/* 3-Step Guided Navigation */}
        <nav aria-label="Builder steps" className="grid grid-cols-1 sm:grid-cols-3 gap-2 pt-1">
          {(
            [
              { id: 1 as BuilderStep, label: '1. Pick Template & Name' },
              { id: 2 as BuilderStep, label: '2. Design & Preview' },
              { id: 3 as BuilderStep, label: '3. Check & Install' },
            ] as const
          ).map((item) => {
            const active = step === item.id;
            return (
              <button
                key={item.id}
                type="button"
                aria-current={active ? 'step' : undefined}
                onClick={() => setStep(item.id)}
                className={`min-h-[44px] px-3.5 py-2 rounded-lg border text-xs font-medium text-left sm:text-center whitespace-nowrap transition-colors ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </nav>

        {showAdvanced && (
          <div className="pt-2 border-t border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs text-[var(--text-2)] tabular-nums">
              Tier {session.draft.tier ?? 1} · {session.draft.document.variables.length} var(s) ·{' '}
              {session.draft.document.connections.length} edge(s)
            </span>
            <button
              type="button"
              disabled={blockingErrors.length > 0}
              onClick={() => onExportZip(session.draft)}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 disabled:opacity-50"
            >
              <Download className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Export .bloomplugin</span>
            </button>
          </div>
        )}
      </section>

      {/* STEP 1: Pick Template & Name */}
      {step === 1 && (
        <div className="space-y-4">
          <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <div>
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Start from a ready-made template
              </h3>
              <p className="text-xs text-[var(--text-2)] mt-0.5">
                Choose what matches your goal, then give it your own name below.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-2.5">
              {STARTER_TEMPLATES.map((tpl) => {
                const isSelectedTemplate =
                  session.draft.pluginId === tpl.draft.pluginId ||
                  session.draft.draftId === tpl.draft.draftId;
                return (
                  <button
                    key={tpl.id}
                    type="button"
                    onClick={() => handleLoadStarter(tpl.draft)}
                    className={`min-h-[44px] p-3.5 rounded-xl border text-left space-y-1.5 transition-colors ${
                      isSelectedTemplate
                        ? 'bg-[var(--surface-raised)] border-[var(--primary)]'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-[var(--text)]">
                        {tpl.title}
                      </span>
                      {isSelectedTemplate && (
                        <CheckCircle2 className="w-4 h-4 stroke-[1.75] text-[var(--primary)] shrink-0" />
                      )}
                    </div>
                    <p className="text-xs text-[var(--text-2)] leading-relaxed">
                      {describeTemplateGoal(tpl.id)}
                    </p>
                  </button>
                );
              })}
            </div>

            {savedDrafts.length > 0 && (
              <div className="pt-2 border-t border-[var(--line)] space-y-2">
                <div className="text-xs font-medium text-[var(--text-2)]">
                  Or reopen a saved local draft
                </div>
                <div className="flex flex-wrap gap-2">
                  {savedDrafts.map((saved) => (
                    <button
                      key={`${saved.draftId}_${saved.pluginId}`}
                      type="button"
                      onClick={() => {
                        setSession(startEditorSession(saved));
                        setPreviewState(createPreviewInstanceState(saved));
                        setPreviewNotice(`Loaded saved draft "${saved.displayName}".`);
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)]"
                    >
                      {saved.displayName || saved.pluginId}
                    </button>
                  ))}
                </div>
              </div>
            )}
          </section>

          <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
            <h3 className="text-sm font-semibold text-[var(--text)]">Name your add-on</h3>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <label className="flex flex-col gap-1">
                <span className="text-xs font-medium text-[var(--text)]">Add-On Name</span>
                <input
                  type="text"
                  value={session.draft.displayName}
                  placeholder="e.g. Evening Calm Check-in"
                  onChange={(e) =>
                    setSession((s) =>
                      applyDraftChange(s, { ...s.draft, displayName: e.target.value })
                    )
                  }
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>

              <label className="flex flex-col gap-1">
                <span className="text-xs font-medium text-[var(--text)]">Short Description</span>
                <input
                  type="text"
                  value={session.draft.description}
                  placeholder="What this offline add-on helps you do"
                  onChange={(e) =>
                    setSession((s) =>
                      applyDraftChange(s, { ...s.draft, description: e.target.value })
                    )
                  }
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>
            </div>

            {showAdvanced && (
              <div className="pt-2 border-t border-[var(--line)] grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                <label className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">Plugin ID</span>
                  <input
                    type="text"
                    value={session.draft.pluginId}
                    onChange={(e) =>
                      setSession((s) =>
                        applyDraftChange(s, { ...s.draft, pluginId: e.target.value })
                      )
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
                      setSession((s) =>
                        applyDraftChange(s, { ...s.draft, version: e.target.value })
                      )
                    }
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                  />
                </label>
                <label className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">Tier</span>
                  <select
                    aria-label="Plugin Tier"
                    value={String(session.draft.tier ?? 1)}
                    onChange={(e) =>
                      setSession((s) =>
                        applyDraftChange(s, { ...s.draft, tier: Number(e.target.value) })
                      )
                    }
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    <option value="1">Tier 1 (Single Screen)</option>
                    <option value="2">Tier 2 (Multi-Screen Hub)</option>
                    <option value="3">Tier 3 (Host Contribution Slots)</option>
                    <option value="4">Tier 4 (Appearance &amp; Media Packs)</option>
                  </select>
                </label>
              </div>
            )}

            {/* Target Slots Multi-Select (Tier 3 Safe Contributions) */}
            <div className="pt-2 border-t border-[var(--line)] space-y-2">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <span className="text-xs font-medium text-[var(--text)]">
                  Target Host Slots ({(session.draft.targetSlots || ['approved.plugin.detail']).length})
                </span>
                <span className="text-[11px] text-[var(--text-2)]">
                  Opt in to redacted Home, Growth, Time Block, Insights, Settings, or Search cards.
                </span>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                {APPROVED_PLUGIN_SLOTS.map((slotId: PluginSlotId) => {
                  const selected = (session.draft.targetSlots || ['approved.plugin.detail']).includes(
                    slotId
                  );
                  const budget = PLUGIN_SLOT_BUDGETS[slotId];
                  return (
                    <button
                      key={slotId}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => applyMutationResult((s) => toggleDraftTargetSlot(s, slotId))}
                      className={`min-h-[44px] px-3 py-2 rounded-lg border text-left transition-colors ${
                        selected
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                      }`}
                    >
                      <div className="text-xs font-medium truncate">{budget.title}</div>
                      <div
                        className={`text-[10px] font-mono truncate ${
                          selected ? 'opacity-85' : 'text-[var(--text-2)]'
                        }`}
                      >
                        {slotId}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="flex justify-end pt-1">
              <button
                type="button"
                onClick={() => setStep(2)}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
              >
                <span>Continue to Design &amp; Preview</span>
                <ArrowRight className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>
          </section>
        </div>
      )}

      {/* STEP 2: Design & Interactive Live Preview */}
      {step === 2 && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
            {/* Left Column: Blocks + Editor + Palette */}
            <div className="lg:col-span-7 space-y-4">
              {/* Phase 5: Multi-Screen Switcher & Route Manager */}
              <section className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div className="flex items-center gap-1.5">
                    <Compass className="w-4 h-4 stroke-[1.75] text-[var(--primary)]" />
                    <span className="text-xs font-semibold text-[var(--text)]">Screens &amp; Navigation</span>
                    <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                      ({declaredRoutes.length} screen{declaredRoutes.length > 1 ? 's' : ''})
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setShowScreenManagerModal(true)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 hover:border-[var(--line-strong)]"
                  >
                    <Layers className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Manage Screens</span>
                  </button>
                </div>

                <div className="flex flex-wrap items-center gap-1.5" role="tablist" aria-label="Add-on Screens">
                  {declaredRoutes.map((route) => {
                    const isCurrent = currentRouteId === route.routeId;
                    const count = orderedNodes.filter((n) => (n.routeId || 'main') === route.routeId).length;
                    return (
                      <button
                        key={route.routeId}
                        type="button"
                        role="tab"
                        aria-selected={isCurrent}
                        onClick={() => handleSelectRoute(route.routeId)}
                        className={`min-h-[44px] px-3.5 py-1.5 rounded-lg text-xs font-medium border inline-flex items-center gap-1.5 transition-colors ${
                          isCurrent
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                            : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                        }`}
                      >
                        <span>{route.title}</span>
                        <span
                          className={`px-1.5 py-0.5 rounded text-[10px] font-mono ${
                            isCurrent
                              ? 'bg-[var(--on-primary)]/20 text-[var(--on-primary)]'
                              : 'bg-[var(--surface)] text-[var(--text-2)]'
                          }`}
                        >
                          {count}
                        </span>
                      </button>
                    );
                  })}
                  <button
                    type="button"
                    onClick={() => {
                      setNewRouteIdInput('');
                      setNewRouteTitleInput('');
                      setNewRouteDescInput('');
                      setShowScreenManagerModal(true);
                    }}
                    className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] inline-flex items-center gap-1"
                    title="Add another sub-screen to this add-on"
                  >
                    <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>New Screen</span>
                  </button>
                </div>
              </section>

              {/* Current Screen Blocks */}
              <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">
                      Your Screen Blocks
                    </h3>
                    <p className="text-xs text-[var(--text-2)]">
                      {session.mode === 'visual_drag_drop'
                        ? 'Drag blocks Before, Inside a Group, or After — or tap any block to organize.'
                        : 'Accessible outline tree: nest inside containers, move out, wrap, or reorder without dragging.'}
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-1.5">
                    <button
                      type="button"
                      aria-pressed={session.mode === 'visual_drag_drop'}
                      onClick={() => setSession((s) => ({ ...s, mode: 'visual_drag_drop' }))}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border ${
                        session.mode === 'visual_drag_drop'
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
                      }`}
                    >
                      Drag &amp; Drop
                    </button>
                    <button
                      type="button"
                      aria-pressed={session.mode === 'accessible_outline'}
                      onClick={() =>
                        setSession((s) => ({ ...s, mode: 'accessible_outline' }))
                      }
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border ${
                        session.mode === 'accessible_outline'
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
                      }`}
                    >
                      Outline List
                    </button>
                  </div>
                </div>

                {/* Accessible Outline Parity Actions Bar */}
                {selectedNode && (
                  <div
                    role="toolbar"
                    aria-label="Outline actions for selected block"
                    className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center gap-1.5"
                  >
                    {(() => {
                      const indentAvail = canPerformOutlineOp(
                        session.draft,
                        selectedNode.nodeId,
                        'indent',
                        hostProfile
                      );
                      const outdentAvail = canPerformOutlineOp(
                        session.draft,
                        selectedNode.nodeId,
                        'outdent',
                        hostProfile
                      );
                      const wrapAvail = canPerformOutlineOp(
                        session.draft,
                        selectedNode.nodeId,
                        'wrap_in_container',
                        hostProfile
                      );
                      const childAvail = canPerformOutlineOp(
                        session.draft,
                        selectedNode.nodeId,
                        'add_child',
                        hostProfile
                      );
                      return (
                        <>
                          <button
                            type="button"
                            disabled={!indentAvail.enabled}
                            title={indentAvail.disabledReason || 'Nest inside container above'}
                            onClick={() =>
                              applyMutationResult((s) =>
                                indentNode(s, selectedNode.nodeId, hostProfile)
                              )
                            }
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-45"
                          >
                            <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Nest Inside</span>
                          </button>
                          <button
                            type="button"
                            disabled={!outdentAvail.enabled}
                            title={outdentAvail.disabledReason || 'Move out to parent level'}
                            onClick={() =>
                              applyMutationResult((s) =>
                                outdentNode(s, selectedNode.nodeId, hostProfile)
                              )
                            }
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-45"
                          >
                            <ChevronLeft className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Move Out</span>
                          </button>
                          <button
                            type="button"
                            disabled={!wrapAvail.enabled}
                            title={wrapAvail.disabledReason || 'Wrap in Section Container'}
                            onClick={() =>
                              applyMutationResult((s) =>
                                wrapInContainer(s, selectedNode.nodeId, hostProfile)
                              )
                            }
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1 disabled:opacity-45"
                          >
                            <Layers className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Wrap in Group</span>
                          </button>
                          {selectedNode.type === 'container' && (
                            <button
                              type="button"
                              disabled={!childAvail.enabled}
                              onClick={() => setAddChildForId(selectedNode.nodeId)}
                              className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1 disabled:opacity-45"
                            >
                              <FolderInput className="w-3.5 h-3.5 stroke-[1.75]" />
                              <span>Add Child</span>
                            </button>
                          )}
                          {showAdvanced && (
                            <button
                              type="button"
                              onClick={() =>
                                applyMutationResult((s) =>
                                  extractComponent(s, selectedNode.nodeId)
                                )
                              }
                              className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                            >
                              Extract Preset
                            </button>
                          )}
                        </>
                      );
                    })()}
                  </div>
                )}

                {draggedNodeId && (
                  <div className="px-3 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs text-[var(--ember-text)]">
                    Moving &quot;{nodeMap.get(draggedNodeId)?.title || draggedNodeId}&quot; — drop above, inside a Section Container, or below another block.
                  </div>
                )}

                {screenNodes.length === 0 ? (
                  <div className="py-6 px-4 text-center rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] space-y-1.5">
                    <p className="text-xs font-medium text-[var(--text)]">No blocks on this screen yet</p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Click any block in the palette below to add it directly to &quot;{declaredRoutes.find((r) => r.routeId === currentRouteId)?.title || currentRouteId}&quot;.
                    </p>
                  </div>
                ) : (
                  <div className="space-y-2">
                    {screenNodes.map((node, idx) => {
                      const isSelected = node.nodeId === session.selectedNodeId;
                      const isDraggingSelf = draggedNodeId === node.nodeId;
                      const dropCue =
                        dragOverTarget && dragOverTarget.nodeId === node.nodeId && !isDraggingSelf
                          ? dragOverTarget.placement
                          : null;
                      const depth = Math.max(
                        0,
                        Math.min(3, computeHierarchyDepthOfNode(nodeMap, node.nodeId) - 1)
                      );
                      const parentTitle = node.parentId
                        ? nodeMap.get(node.parentId)?.title || node.parentId
                        : null;
                      const upAvail = canPerformOutlineOp(
                        session.draft,
                        node.nodeId,
                        'move_up',
                        hostProfile
                      );
                      const downAvail = canPerformOutlineOp(
                        session.draft,
                        node.nodeId,
                        'move_down',
                        hostProfile
                      );

                      return (
                        <div key={node.nodeId} className={`space-y-1 ${DEPTH_INDENT_CLASSES[depth]}`}>
                          {dropCue === 'before' && (
                            <div
                              aria-hidden="true"
                              className="h-0.5 rounded-full bg-[var(--primary)] mx-1"
                            />
                          )}
                          <div
                            draggable={session.mode === 'visual_drag_drop'}
                            onDragStart={(e) => {
                              setDraggedNodeId(node.nodeId);
                              e.dataTransfer?.setData('text/plain', node.nodeId);
                            }}
                            onDragOver={(e) => {
                              if (!draggedNodeId || draggedNodeId === node.nodeId) return;
                              e.preventDefault();
                              const rect = e.currentTarget.getBoundingClientRect();
                              const relY =
                                rect.height > 0 ? (e.clientY - rect.top) / rect.height : 0.5;
                              const nextPlacement: BuilderDropPlacement =
                                node.type === 'container' && relY >= 0.25 && relY <= 0.75
                                  ? 'inside'
                                  : relY < 0.5
                                  ? 'before'
                                  : 'after';
                              if (
                                !dragOverTarget ||
                                dragOverTarget.nodeId !== node.nodeId ||
                                dragOverTarget.placement !== nextPlacement
                              ) {
                                setDragOverTarget({ nodeId: node.nodeId, placement: nextPlacement });
                              }
                            }}
                            onDragLeave={() => {
                              if (dragOverTarget?.nodeId === node.nodeId) {
                                setDragOverTarget(null);
                              }
                            }}
                            onDrop={(e) => {
                              e.preventDefault();
                              const activeDrag =
                                draggedNodeId || e.dataTransfer?.getData('text/plain') || null;
                              const placement = dragOverTarget?.placement ?? 'after';
                              if (activeDrag && activeDrag !== node.nodeId) {
                                applyMutationResult((s) =>
                                  moveNodeRelative(
                                    s,
                                    activeDrag,
                                    node.nodeId,
                                    placement,
                                    hostProfile
                                  )
                                );
                              }
                              setDraggedNodeId(null);
                              setDragOverTarget(null);
                            }}
                            onDragEnd={() => {
                              setDraggedNodeId(null);
                              setDragOverTarget(null);
                            }}
                            aria-label={describeNodeForAccessibility(
                              node,
                              idx,
                              screenNodes.length
                            )}
                            className={`p-3 rounded-xl border transition-colors ${
                              dropCue === 'inside'
                                ? 'bg-[var(--surface-raised)] border-[var(--primary)] ring-1 ring-[var(--primary)]'
                                : isSelected
                                ? 'bg-[var(--surface-raised)] border-[var(--primary)]'
                                : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                            } ${isDraggingSelf ? 'opacity-60' : ''}`}
                          >
                            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                              <button
                                type="button"
                                onClick={() =>
                                  setSession((s) => ({ ...s, selectedNodeId: node.nodeId }))
                                }
                                className="min-h-[44px] flex items-center gap-2 text-left w-full sm:flex-1 min-w-0"
                              >
                                {session.mode === 'visual_drag_drop' && (
                                  <GripVertical className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                                )}
                                <span className="text-[11px] font-mono text-[var(--ember-text)] tabular-nums shrink-0">
                                  {depth > 0 ? `L${depth} ·` : `${idx + 1}.`}
                                </span>
                                <div className="min-w-0 flex-1">
                                  <div className="text-xs font-semibold text-[var(--text)] break-words">
                                    {node.title || '(Untitled block)'}
                                  </div>
                                  <div className="text-[11px] text-[var(--text-2)] break-words">
                                    {PLUGIN_NODE_TYPE_LABELS[node.type as PluginNodeTypeId] ||
                                      node.type}
                                    {parentTitle ? ` · Inside ${parentTitle}` : ''}
                                    {' · '}
                                    {describeBlockInPlainEnglish(node.type)}
                                    {node.type === 'navigate_route' && (
                                      <span className="text-[var(--primary)] font-medium">
                                        {' · '}➔ {declaredRoutes.find((r) => r.routeId === node.targetRouteId)?.title || node.targetRouteId || 'Screen'}
                                      </span>
                                    )}
                                    {node.type === 'search_bar' && (
                                      <span className="text-[var(--ember-text)] font-medium">
                                        {' · '}Search in {node.recordCollection || 'all'} ({node.debounceMs ?? 300}ms)
                                      </span>
                                    )}
                                    {node.type === 'timer_countdown' && (
                                      <span className="text-[var(--ember-text)] font-medium">
                                        {' · '}{node.timerMinutes ?? 5}m timer ({node.autoPause !== false ? 'auto-pause' : 'continuous'})
                                      </span>
                                    )}
                                    {node.type === 'distill_note' && (
                                      <span className="text-[var(--primary)] font-medium">
                                        {' · '}9-step local rule distiller
                                      </span>
                                    )}
                                    {node.type === 'wikilink_index' && (
                                      <span className="text-[var(--primary)] font-medium">
                                        {' · '}[[WikiLinks]] in {node.recordCollection || 'notes'}
                                      </span>
                                    )}
                                    {showAdvanced && node.routeId ? ` · @${node.routeId}` : ''}
                                    {showAdvanced && node.capabilityRequired
                                      ? ` · ${node.capabilityRequired}`
                                      : ''}
                                  </div>
                                </div>
                              </button>

                              <div className="flex items-center justify-end gap-1 shrink-0">
                                <button
                                  type="button"
                                  disabled={!upAvail.enabled}
                                  aria-label={`Move ${node.title} up`}
                                  onClick={() =>
                                    setSession((s) => moveNodeByStep(s, node.nodeId, -1))
                                  }
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center disabled:opacity-40"
                                >
                                  <ArrowUp className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                                <button
                                  type="button"
                                  disabled={!downAvail.enabled}
                                  aria-label={`Move ${node.title} down`}
                                  onClick={() =>
                                    setSession((s) => moveNodeByStep(s, node.nodeId, 1))
                                  }
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center disabled:opacity-40"
                                >
                                  <ArrowDown className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                                <button
                                  type="button"
                                  aria-label={`Duplicate ${node.title}`}
                                  onClick={() =>
                                    applyMutationResult((s) =>
                                      duplicateNodeWithUniqueIds(s, node.nodeId, hostProfile)
                                    )
                                  }
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center"
                                >
                                  <Copy className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                                <button
                                  type="button"
                                  aria-label={`Delete ${node.title}`}
                                  onClick={() => handleRequestDeleteNode(node.nodeId)}
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--danger)] flex items-center justify-center"
                                >
                                  <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                              </div>
                            </div>
                          </div>
                          {dropCue === 'after' && (
                            <div
                              aria-hidden="true"
                              className="h-0.5 rounded-full bg-[var(--primary)] mx-1"
                            />
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </section>

              {/* Customize Selected Block */}
              <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
                <div className="flex items-center gap-1.5">
                  <Edit3 className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    Customize Selected Block
                  </h3>
                </div>

                {selectedNode ? (
                  <div className="space-y-2.5">
                    <label className="flex flex-col gap-1">
                      <span className="text-xs font-medium text-[var(--text)]">Block Title</span>
                      <input
                        type="text"
                        value={selectedNode.title}
                        onChange={(e) =>
                          setSession((s) =>
                            updateNode(s, { ...selectedNode, title: e.target.value })
                          )
                        }
                        className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                      />
                    </label>

                    <label className="flex flex-col gap-1">
                      <span className="text-xs font-medium text-[var(--text)]">
                        Guidance Copy
                      </span>
                      <textarea
                        rows={2}
                        value={selectedNode.body}
                        onChange={(e) =>
                          setSession((s) =>
                            updateNode(s, { ...selectedNode, body: e.target.value })
                          )
                        }
                        className="px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                      />
                    </label>

                    {(selectedNode.actionLabel !== undefined ||
                      selectedNode.type === 'form' ||
                      selectedNode.type === 'state_write' ||
                      selectedNode.type === 'delete_record' ||
                      selectedNode.type === 'variable_set' ||
                      selectedNode.type === 'confirmation' ||
                      selectedNode.type === 'navigate_route' ||
                      selectedNode.type === 'timer_countdown' ||
                      selectedNode.type === 'distill_note' ||
                      selectedNode.type === 'wikilink_index') && (
                      <label className="flex flex-col gap-1">
                        <span className="text-xs font-medium text-[var(--text)]">
                          Action Button Label
                        </span>
                        <input
                          type="text"
                          value={selectedNode.actionLabel || ''}
                          onChange={(e) =>
                            setSession((s) =>
                              updateNode(s, {
                                ...selectedNode,
                                actionLabel: e.target.value || undefined,
                              })
                            )
                          }
                          className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                        />
                      </label>
                    )}

                    {declaredRoutes.length > 1 && (
                      <label className="flex flex-col gap-1">
                        <span className="text-xs font-medium text-[var(--text)]">Screen Location</span>
                        <select
                          value={selectedNode.routeId || 'main'}
                          onChange={(e) =>
                            applyMutationResult((s) => setNodeRoute(s, selectedNode.nodeId, e.target.value))
                          }
                          className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                        >
                          {declaredRoutes.map((r) => (
                            <option key={r.routeId} value={r.routeId}>
                              {r.title} (@{r.routeId})
                            </option>
                          ))}
                        </select>
                      </label>
                    )}

                    {selectedNode.type === 'timer_countdown' && (
                      <div className="space-y-2.5 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">
                            Timer Minutes (1–30 min bounded UI countdown)
                          </span>
                          <div className="flex items-center gap-2">
                            <input
                              type="range"
                              min={1}
                              max={30}
                              value={selectedNode.timerMinutes ?? 5}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    timerMinutes: Number(e.target.value) || 5,
                                  })
                                )
                              }
                              className="flex-1 accent-[var(--primary)]"
                            />
                            <input
                              type="number"
                              min={1}
                              max={30}
                              value={selectedNode.timerMinutes ?? 5}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    timerMinutes: Math.max(1, Math.min(30, Number(e.target.value) || 5)),
                                  })
                                )
                              }
                              className="w-16 min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs tabular-nums text-center text-[var(--text)]"
                            />
                          </div>
                        </label>
                        <label className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                          <span className="text-xs text-[var(--text)]">Auto-pause on screen switch</span>
                          <input
                            type="checkbox"
                            checked={selectedNode.autoPause !== false}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, autoPause: e.target.checked })
                              )
                            }
                            className="w-4 h-4 accent-[var(--primary)]"
                          />
                        </label>
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Completion Sound Hook</span>
                          <select
                            value={selectedNode.soundHook || 'calm_bell'}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, {
                                  ...selectedNode,
                                  soundHook: e.target.value === 'none' ? undefined : e.target.value,
                                })
                              )
                            }
                            className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                          >
                            <option value="none">None (silent)</option>
                            <option value="calm_bell">Calm Bell (calm chime)</option>
                            <option value="soft_chime">Soft Chime (subtle)</option>
                            <option value="gentle_gong">Gentle Gong (mindful cue)</option>
                          </select>
                        </label>
                      </div>
                    )}

                    {selectedNode.type === 'navigate_route' && (
                      <div className="space-y-2.5 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Target Sub-Screen Route</span>
                          <select
                            value={selectedNode.targetRouteId || ''}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, targetRouteId: e.target.value || null })
                              )
                            }
                            className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                          >
                            <option value="">Select destination screen...</option>
                            {declaredRoutes.map((r) => (
                              <option key={r.routeId} value={r.routeId}>
                                {r.title} (@{r.routeId})
                              </option>
                            ))}
                          </select>
                        </label>
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">
                            Route Parameters (key=value, ...)
                          </span>
                          <input
                            type="text"
                            placeholder="e.g. noteId=selected, mode=edit"
                            value={
                              selectedNode.targetRouteArgs
                                ? Object.entries(selectedNode.targetRouteArgs)
                                    .map(([k, v]) => `${k}=${v}`)
                                    .join(', ')
                                : ''
                            }
                            onChange={(e) => {
                              const text = e.target.value;
                              const parsed: Record<string, string> = {};
                              text.split(',').forEach((pair) => {
                                const [k, v] = pair.split('=').map((s) => s.trim());
                                if (k && v !== undefined) parsed[k] = v;
                              });
                              setSession((s) =>
                                updateNode(s, {
                                  ...selectedNode,
                                  targetRouteArgs: Object.keys(parsed).length > 0 ? parsed : undefined,
                                })
                              );
                            }}
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                          />
                        </label>
                      </div>
                    )}

                    {selectedNode.type === 'search_bar' && (
                      <div className="space-y-2.5 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Target Collection Name</span>
                          <input
                            type="text"
                            value={selectedNode.recordCollection || ''}
                            placeholder="e.g. notes or checkins"
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, {
                                  ...selectedNode,
                                  recordCollection: e.target.value || null,
                                })
                              )
                            }
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                          />
                        </label>
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                          <label className="flex flex-col gap-1">
                            <span className="text-[11px] text-[var(--text-2)]">Query Variable</span>
                            <input
                              type="text"
                              value={selectedNode.targetVariable || 'search_query'}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    targetVariable: e.target.value || 'search_query',
                                  })
                                )
                              }
                              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                            />
                          </label>
                          <label className="flex flex-col gap-1">
                            <span className="text-[11px] text-[var(--text-2)]">Debounce (ms, 100–1000)</span>
                            <input
                              type="number"
                              min={100}
                              max={1000}
                              step={50}
                              value={selectedNode.debounceMs ?? 300}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    debounceMs: Math.max(100, Math.min(1000, Number(e.target.value) || 300)),
                                  })
                                )
                              }
                              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs tabular-nums text-[var(--text)]"
                            />
                          </label>
                        </div>
                      </div>
                    )}

                    {selectedNode.type === 'distill_note' && (
                      <div className="space-y-2.5 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Source Input Block ID</span>
                          <input
                            type="text"
                            placeholder="e.g. form_checkin or body"
                            value={selectedNode.sourceNodeId || ''}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, sourceNodeId: e.target.value || null })
                              )
                            }
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                          />
                        </label>
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Destination Collection Name</span>
                          <input
                            type="text"
                            placeholder="e.g. notes"
                            value={selectedNode.recordCollection || 'notes'}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, recordCollection: e.target.value || 'notes' })
                              )
                            }
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                          />
                        </label>
                        <div className="p-3 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text-2)] leading-relaxed">
                          <span className="font-semibold text-[var(--text)]">Deterministic Non-AI Extraction: </span>
                          Extracts headings, bullets, questions (?), and action prefixes (todo:, next:, review:, etc.) 100% locally using fixed offline rules. Strictly zero AI or network calls.
                        </div>
                      </div>
                    )}

                    {selectedNode.type === 'wikilink_index' && (
                      <div className="space-y-2.5 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                        <label className="flex flex-col gap-1">
                          <span className="text-xs font-medium text-[var(--text)]">Notes Collection Name</span>
                          <input
                            type="text"
                            placeholder="e.g. notes"
                            value={selectedNode.recordCollection || 'notes'}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, recordCollection: e.target.value || 'notes' })
                              )
                            }
                            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                          />
                        </label>
                        <label className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                          <span className="text-xs text-[var(--text)]">Include Reverse Backlinks</span>
                          <input
                            type="checkbox"
                            checked={selectedNode.includeBacklinks !== false}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, includeBacklinks: e.target.checked })
                              )
                            }
                            className="w-4 h-4 accent-[var(--primary)]"
                          />
                        </label>
                        <label className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                          <span className="text-xs text-[var(--text)]">Exclude Archived Notes</span>
                          <input
                            type="checkbox"
                            checked={selectedNode.excludeArchived !== false}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, excludeArchived: e.target.checked })
                              )
                            }
                            className="w-4 h-4 accent-[var(--primary)]"
                          />
                        </label>
                        <label className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                          <span className="text-xs text-[var(--text)]">Allow Creating Stub Notes for Unlinked [[Targets]]</span>
                          <input
                            type="checkbox"
                            checked={selectedNode.allowDanglingCreation !== false}
                            onChange={(e) =>
                              setSession((s) =>
                                updateNode(s, { ...selectedNode, allowDanglingCreation: e.target.checked })
                              )
                            }
                            className="w-4 h-4 accent-[var(--primary)]"
                          />
                        </label>
                      </div>
                    )}

                    {selectedNode.type === 'delete_record' && (
                      <label className="flex flex-col gap-1">
                        <span className="text-xs font-medium text-[var(--text)]">
                          Confirmation Prompt
                        </span>
                        <input
                          type="text"
                          value={selectedNode.confirmationPrompt || ''}
                          onChange={(e) =>
                            setSession((s) =>
                              updateNode(s, {
                                ...selectedNode,
                                requiresConfirmation: true,
                                confirmationPrompt: e.target.value,
                              })
                            )
                          }
                          className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                        />
                      </label>
                    )}

                    {showAdvanced && (
                      <div className="pt-2 border-t border-[var(--line)] space-y-3">
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                          <label className="flex flex-col gap-1">
                            <span className="text-[11px] text-[var(--text-2)]">Theme Token</span>
                            <select
                              value={selectedNode.themeToken || 'surface'}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, { ...selectedNode, themeToken: e.target.value })
                                )
                              }
                              className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                            >
                              {ALLOWED_THEME_TOKENS.map((tok) => (
                                <option key={tok} value={tok}>
                                  {tok}
                                </option>
                              ))}
                            </select>
                          </label>

                          <label className="flex flex-col gap-1">
                            <span className="text-[11px] text-[var(--text-2)]">Capability</span>
                            <select
                              value={selectedNode.capabilityRequired || ''}
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    capabilityRequired: e.target.value || null,
                                  })
                                )
                              }
                              className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                            >
                              <option value="">Default / Display</option>
                              {ALLOWED_PLUGIN_CAPABILITIES.map((cap) => (
                                <option key={cap} value={cap}>
                                  {cap}
                                </option>
                              ))}
                            </select>
                          </label>
                        </div>

                        {isFormOrRecordNode(selectedNode) && (
                          <label className="flex flex-col gap-1">
                            <span className="text-[11px] text-[var(--text-2)]">
                              Isolated Collection Name
                            </span>
                            <input
                              type="text"
                              value={selectedNode.recordCollection || ''}
                              placeholder="e.g. checkins"
                              onChange={(e) =>
                                setSession((s) =>
                                  updateNode(s, {
                                    ...selectedNode,
                                    recordCollection: e.target.value || null,
                                  })
                                )
                              }
                              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                            />
                          </label>
                        )}

                        {orderedNodes.length > 1 && (
                          <div className="pt-2 border-t border-[var(--line)] space-y-2">
                            <div className="text-[11px] font-medium text-[var(--text-2)]">
                              Connect Output (DAG Only)
                            </div>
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
                                onChange={(e) =>
                                  setConnectType(e.target.value as PluginValueTypeId)
                                }
                                className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                              >
                                {ALLOWED_VALUE_TYPES.map((vt) => (
                                  <option key={vt} value={vt}>
                                    {vt}
                                  </option>
                                ))}
                              </select>
                              <button
                                type="button"
                                disabled={!connectToNodeId}
                                onClick={() => {
                                  if (!connectToNodeId) return;
                                  setSession((s) =>
                                    connectNodes(
                                      s,
                                      selectedNode.nodeId,
                                      connectToNodeId,
                                      connectType
                                    )
                                  );
                                  setConnectToNodeId('');
                                }}
                                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] disabled:opacity-40"
                              >
                                Connect
                              </button>
                            </div>
                          </div>
                        )}

                        <div className="pt-2 border-t border-[var(--line)] space-y-2">
                          <div className="text-[11px] font-medium text-[var(--text-2)]">
                            Add Typed Variable
                          </div>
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
                              onChange={(e) =>
                                setVarTypeInput(e.target.value as PluginValueTypeId)
                              }
                              className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                            >
                              {ALLOWED_VALUE_TYPES.map((vt) => (
                                <option key={vt} value={vt}>
                                  {vt}
                                </option>
                              ))}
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
                                    defaultValue:
                                      varTypeInput === 'boolean'
                                        ? 'false'
                                        : varTypeInput === 'number'
                                        ? '0'
                                        : varTypeInput === 'enum'
                                        ? 'option_1'
                                        : '',
                                    enumOptions:
                                      varTypeInput === 'enum' ? ['option_1', 'option_2'] : [],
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
                            <div className="text-[11px] font-medium text-[var(--text-2)]">
                              Active Connections
                            </div>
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
                                  onClick={() =>
                                    setSession((s) => disconnectEdge(s, edge.edgeId))
                                  }
                                  className="min-h-[44px] px-2 text-xs text-[var(--danger)]"
                                >
                                  Remove
                                </button>
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                ) : (
                  <p className="text-xs text-[var(--text-2)]">
                    Tap any block in Your Screen Blocks above to edit its wording.
                  </p>
                )}
              </section>

              {/* Add a Block Palette */}
              <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">Add a Block</h3>
                    <p className="text-xs text-[var(--text-2)]">
                      Tap any block below to add it to your screen.
                    </p>
                  </div>
                  <input
                    type="search"
                    placeholder="Filter blocks..."
                    aria-label="Filter block palette"
                    value={session.paletteQuery}
                    onChange={(e) =>
                      setSession((s) => ({ ...s, paletteQuery: e.target.value }))
                    }
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>

                <div className="flex flex-wrap items-center gap-1.5">
                  <span className="text-[11px] font-medium text-[var(--text-2)] mr-1">
                    Placement:
                  </span>
                  {(
                    [
                      { id: 'before' as BuilderDropPlacement, label: 'Before Selected' },
                      { id: 'inside' as BuilderDropPlacement, label: 'Inside Group' },
                      { id: 'after' as BuilderDropPlacement, label: 'After Selected' },
                    ] as const
                  ).map((opt) => {
                    const insideDisabled =
                      opt.id === 'inside' && selectedNode?.type !== 'container';
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        disabled={insideDisabled}
                        onClick={() => setInsertPlacement(opt.id)}
                        className={`min-h-[44px] px-2.5 py-1.5 rounded-lg text-xs font-medium border disabled:opacity-45 ${
                          insertPlacement === opt.id
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                            : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
                        }`}
                      >
                        {opt.label}
                      </button>
                    );
                  })}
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

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {filteredPalette.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        const scopedSelectedNode =
                          selectedNode && (selectedNode.routeId || 'main') === currentRouteId
                            ? selectedNode
                            : null;
                        const effectivePlacement =
                          insertPlacement === 'inside' && scopedSelectedNode?.type !== 'container'
                            ? 'after'
                            : insertPlacement;
                        applyMutationResult((s) =>
                          insertNodeFromPaletteRelative(
                            s,
                            item,
                            scopedSelectedNode?.nodeId ?? null,
                            effectivePlacement,
                            hostProfile,
                            currentRouteId
                          )
                        );
                      }}
                      className="min-h-[56px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left flex items-start justify-between gap-2"
                    >
                      <div className="min-w-0">
                        <div className="text-xs font-medium text-[var(--text)]">
                          {item.title}
                        </div>
                        <div className="text-[11px] text-[var(--text-2)] mt-0.5 leading-relaxed">
                          {describeBlockInPlainEnglish(item.nodeType)}
                        </div>
                      </div>
                      <Plus className="w-4 h-4 stroke-[1.75] text-[var(--primary)] shrink-0 mt-0.5" />
                    </button>
                  ))}
                </div>
              </section>
            </div>

            {/* Right Column: Always-Visible Live Interactive Preview */}
            <aside className="lg:col-span-5 lg:sticky lg:top-4 space-y-3">
              <section
                aria-label="Live Interactive Preview"
                className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">
                      Live Interactive Preview
                    </h3>
                    <p className="text-xs text-[var(--text-2)] mt-0.5">
                      {session.draft.displayName || 'Untitled Add-On'} · Preview entries stay in
                      this sandbox
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setPreviewState(createPreviewInstanceState(session.draft));
                      setPreviewNotice('Preview reset cleanly.');
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1"
                  >
                    <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Reset</span>
                  </button>
                </div>

                <div className="text-xs text-[var(--ember-text)]">{previewNotice}</div>

                <PluginDeclarativeRenderer
                  pluginId={session.draft.pluginId}
                  renderResult={livePreviewRender}
                  onExecuteAction={handlePreviewExecute}
                />
              </section>

              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => setStep(1)}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
                >
                  <ArrowLeft className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Back to Name</span>
                </button>
                <button
                  type="button"
                  onClick={() => setStep(3)}
                  className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                >
                  <span>Check &amp; Install</span>
                  <ArrowRight className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>
            </aside>
          </div>
        </div>
      )}

      {/* STEP 3: Plain-English Readiness Check, Offline Permissions, Scenario Check & Install */}
      {step === 3 && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
            <section className="lg:col-span-7 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-4">
              {/* Readiness Summary */}
              <div className="space-y-2">
                <div className="flex items-center gap-2">
                  {blockingErrors.length === 0 ? (
                    <CheckCircle2 className="w-5 h-5 stroke-[1.75] text-[var(--ok)] shrink-0" />
                  ) : (
                    <AlertTriangle className="w-5 h-5 stroke-[1.75] text-[var(--danger)] shrink-0" />
                  )}
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    {blockingErrors.length === 0
                      ? 'Ready to install'
                      : `${blockingErrors.length} quick fix(es) before installing`}
                  </h3>
                </div>
                <p className="text-xs text-[var(--text-2)]">
                  {blockingErrors.length === 0
                    ? 'All offline safety, touch-target, and layout checks passed cleanly.'
                    : 'Resolve the items below, then return here to install your add-on.'}
                </p>

                {session.issues.length > 0 && (
                  <div className="space-y-2 pt-1">
                    {session.issues.map((issue, idx) => {
                      const explained = explainIssueInPlainEnglish(issue);
                      return (
                        <div
                          key={`${issue.code}_${idx}`}
                          className={`p-3 rounded-xl bg-[var(--surface-sunken)] border space-y-1 ${
                            issue.severity === 'error'
                              ? 'border-[var(--danger)]/50'
                              : 'border-[var(--ember)]/40'
                          }`}
                        >
                          <div className="text-xs font-semibold text-[var(--text)]">
                            {explained.headline}
                          </div>
                          <div className="text-xs text-[var(--text-2)]">{explained.fixHint}</div>
                          {showAdvanced && (
                            <div className="text-[11px] font-mono text-[var(--text-2)] pt-1">
                              {explained.technicalDetail}
                            </div>
                          )}
                          {issue.nodeId && (
                            <button
                              type="button"
                              onClick={() => {
                                setSession((s) => ({ ...s, selectedNodeId: issue.nodeId! }));
                                setStep(2);
                              }}
                              className="min-h-[44px] px-3 py-1.5 mt-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                            >
                              Go to Block
                            </button>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Offline Permissions Checklist */}
              <div className="pt-3 border-t border-[var(--line)] space-y-2">
                <div className="flex items-center gap-1.5">
                  <Shield className="w-4 h-4 stroke-[1.75] text-[var(--ok)] shrink-0" />
                  <h4 className="text-xs font-semibold text-[var(--text)]">
                    What this add-on can do (100% Offline)
                  </h4>
                </div>
                <ul className="space-y-1.5">
                  {compiledDraft.manifest.requestedCapabilities.map((cap) => (
                    <li
                      key={cap}
                      className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] space-y-0.5"
                    >
                      <div>{describePermissionInPlainEnglish(cap)}</div>
                      {showAdvanced && (
                        <div className="text-[11px] font-mono text-[var(--text-2)]">{cap}</div>
                      )}
                    </li>
                  ))}
                </ul>
                <p className="text-xs text-[var(--text-2)]">
                  No internet access · No alarms or background jobs · Never touches your private Cairn
                  vault.
                </p>
              </div>

              {/* Primary Install & Save Actions */}
              <div className="pt-3 border-t border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => setStep(2)}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
                >
                  <ArrowLeft className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Back to Design</span>
                </button>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={handleSaveDraftAndCheckpoint}
                    className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
                  >
                    <Save className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Save Draft</span>
                  </button>

                  <button
                    type="button"
                    disabled={blockingErrors.length > 0}
                    onClick={() => onStageCompiled(session.draft)}
                    className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 disabled:opacity-50"
                  >
                    <Check className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Install &amp; Open Add-On</span>
                  </button>
                </div>
              </div>
            </section>

            {/* Right Column: Scenario Check Preview */}
            <section className="lg:col-span-5 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">Test Different Scenarios</h3>
                <p className="text-xs text-[var(--text-2)] mt-0.5">
                  {SIM_PRESET_LABELS.find((p) => p.id === simPreset)?.helperText}
                </p>
              </div>

              <div className="flex flex-wrap gap-1.5">
                {SIM_PRESET_LABELS.map((preset) => (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() => setSimPreset(preset.id)}
                    className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border ${
                      simPreset === preset.id
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
                    }`}
                  >
                    {preset.friendlyLabel}
                  </button>
                ))}
              </div>

              <div className="text-xs text-[var(--text-2)] tabular-nums">
                Check result:{' '}
                <strong className="text-[var(--text)]">
                  {simulationReport.simulatedActionMessage}
                </strong>
                {showAdvanced && (
                  <span className="font-mono text-[var(--ember-text)]">
                    {' '}
                    ({simulationReport.simulatedActionStatus})
                  </span>
                )}
              </div>

              <PluginDeclarativeRenderer
                pluginId={session.draft.pluginId}
                renderResult={simulationReport.renderResult}
                onExecuteAction={handlePreviewExecute}
              />
            </section>
          </div>
        </div>
      )}

      {/* Add Child inside Container Modal */}
      {addChildForId && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Add Child inside Container"
          className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4"
        >
          <div className="w-full max-w-md rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-4 space-y-3 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between gap-2">
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Add Child inside Container
              </h3>
              <button
                type="button"
                aria-label="Close Add Child dialog"
                onClick={() => setAddChildForId(null)}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text)]"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Choose a block to place inside &quot;{nodeMap.get(addChildForId)?.title || addChildForId}&quot;:
            </p>
            <div className="space-y-2">
              {PALETTE_ITEMS.map((item: PluginPaletteItem) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    const targetId = addChildForId;
                    setAddChildForId(null);
                    applyMutationResult((s) =>
                      insertNodeFromPaletteRelative(s, item, targetId, 'inside', hostProfile)
                    );
                  }}
                  className="w-full min-h-[48px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left flex items-center justify-between gap-2"
                >
                  <div className="min-w-0">
                    <div className="text-xs font-semibold text-[var(--text)]">{item.title}</div>
                    <div className="text-[11px] text-[var(--text-2)]">
                      {describeBlockInPlainEnglish(item.nodeType)}
                    </div>
                  </div>
                  <Plus className="w-4 h-4 stroke-[1.75] text-[var(--primary)] shrink-0" />
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Confirm Delete Impact Modal */}
      {pendingDeleteImpact && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Confirm Delete"
          className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4"
        >
          <div className="w-full max-w-md rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-4 space-y-3">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-5 h-5 stroke-[1.75] text-[var(--danger)] shrink-0" />
              <h3 className="text-sm font-semibold text-[var(--text)]">Confirm Delete</h3>
            </div>
            <p className="text-xs text-[var(--text)]">
              Delete &quot;{pendingDeleteImpact.nodeTitle}&quot;?
            </p>
            <ul className="space-y-1.5 text-xs text-[var(--text-2)]">
              {pendingDeleteImpact.warnings.map((w, idx) => (
                <li
                  key={idx}
                  className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                >
                  {w}
                </li>
              ))}
            </ul>
            <div className="flex justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setPendingDeleteImpact(null)}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  const targetId = pendingDeleteImpact.nodeId;
                  setPendingDeleteImpact(null);
                  applyMutationResult((s) => deleteNodeSafely(s, targetId));
                }}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--danger)] text-[var(--on-primary)] text-xs font-medium"
              >
                Delete Safely
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Version History Modal */}
      {showHistoryModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Version History"
          className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4"
        >
          <div className="w-full max-w-lg rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-4 space-y-3 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Version History ({draftHistory.length})
                </h3>
                <p className="text-xs text-[var(--text-2)]">
                  Up to 15 local snapshots per draft. Restoring stays on your Undo stack.
                </p>
              </div>
              <button
                type="button"
                aria-label="Close Version History"
                onClick={() => setShowHistoryModal(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text)]"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <input
                type="text"
                aria-label="Snapshot note"
                value={checkpointReasonInput}
                onChange={(e) => setCheckpointReasonInput(e.target.value)}
                placeholder="Snapshot reason"
                className="min-h-[44px] flex-1 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={() => {
                  const nextList = store.saveDraftCheckpoint(
                    session.draft,
                    checkpointReasonInput.trim() || 'Manual Snapshot',
                    Date.now(),
                    15
                  );
                  setDraftHistory(nextList);
                  showToast('Saved snapshot to Version History.');
                }}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
              >
                <Save className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Save Snapshot Now</span>
              </button>
            </div>

            {draftHistory.length === 0 ? (
              <p className="text-xs text-[var(--text-2)] py-2">
                No snapshots recorded yet. Save Draft or tap Save Snapshot Now above.
              </p>
            ) : (
              <div className="space-y-2">
                {draftHistory.map((cp) => {
                  const diff = summarizeDraftDiff(cp.draft, session.draft);
                  return (
                    <div
                      key={cp.checkpointId}
                      className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2"
                    >
                      <div className="min-w-0 flex-1 space-y-0.5">
                        <div className="text-xs font-semibold text-[var(--text)]">
                          {cp.reason} · {formatTimeHHMM(cp.savedAtEpochMs)}
                        </div>
                        <div className="text-[11px] text-[var(--text-2)] tabular-nums">
                          {cp.summary}
                        </div>
                        <div className="text-[11px] font-mono text-[var(--ember-text)]">
                          vs current: {diff}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setSession((s) => applyDraftChange(s, cp.draft));
                          setShowHistoryModal(false);
                          setActionFeedback(`Restored snapshot "${cp.reason}" (Undo available).`);
                        }}
                        className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                      >
                        Restore
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Screen Manager Modal */}
      {showScreenManagerModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Manage Add-on Screens"
          className="fixed inset-0 z-[60] bg-black/75 flex items-center justify-center p-4 pb-24 sm:pb-6"
        >
          <div className="w-full max-w-lg rounded-2xl bg-[var(--surface)] border border-[var(--line)] shadow-xl p-5 space-y-4 max-h-[82vh] overflow-y-auto">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Layers className="w-5 h-5 stroke-[1.75] text-[var(--primary)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">
                  Manage Screens &amp; Sub-Routes
                </h3>
              </div>
              <button
                type="button"
                aria-label="Close Screen Manager"
                onClick={() => {
                  setShowScreenManagerModal(false);
                  setRenamingRouteId(null);
                  setConfirmDeleteRoute(null);
                }}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <p className="text-xs text-[var(--text-2)] leading-relaxed">
              Multi-screen add-ons allow non-coders to create structured multi-page experiences (e.g. Overview, Belief Audit, Rehearsal, Notes). Navigation buttons can transition seamlessly between these screens offline.
            </p>

            {/* Existing screens list */}
            <div className="space-y-2">
              <span className="text-xs font-semibold text-[var(--text)]">
                Current Screens ({declaredRoutes.length})
              </span>
              <div className="space-y-2">
                {declaredRoutes.map((r) => {
                  const blockCount = orderedNodes.filter((n) => (n.routeId || 'main') === r.routeId).length;
                  const isMain = r.routeId === 'main';
                  const isEditing = renamingRouteId === r.routeId;
                  return (
                    <div
                      key={r.routeId}
                      className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0 flex-1">
                          {isEditing ? (
                            <div className="flex items-center gap-2">
                              <input
                                type="text"
                                aria-label="Edit screen title"
                                value={renameRouteTitleInput}
                                onChange={(e) => setRenameRouteTitleInput(e.target.value)}
                                className="min-h-[44px] flex-1 px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                              />
                              <button
                                type="button"
                                onClick={() => {
                                  if (renameRouteTitleInput.trim()) {
                                    applyMutationResult((s) =>
                                      updateRouteInDraft(s, r.routeId, { title: renameRouteTitleInput.trim() })
                                    );
                                    setRenamingRouteId(null);
                                  }
                                }}
                                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
                              >
                                Save
                              </button>
                              <button
                                type="button"
                                onClick={() => setRenamingRouteId(null)}
                                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] text-[var(--text-2)] text-xs"
                              >
                                Cancel
                              </button>
                            </div>
                          ) : (
                            <>
                              <div className="flex items-center gap-2">
                                <span className="text-xs font-semibold text-[var(--text)]">{r.title}</span>
                                <span className="text-[11px] font-mono text-[var(--text-2)] bg-[var(--surface)] px-1.5 py-0.5 rounded">
                                  @{r.routeId}
                                </span>
                              </div>
                              {r.description && (
                                <div className="text-[11px] text-[var(--text-2)] mt-0.5">{r.description}</div>
                              )}
                              <div className="text-[10px] text-[var(--ember-text)] mt-1 font-mono">
                                {blockCount} block(s) assigned
                              </div>
                            </>
                          )}
                        </div>

                        {!isEditing && (
                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              type="button"
                              onClick={() => {
                                setRenamingRouteId(r.routeId);
                                setRenameRouteTitleInput(r.title);
                              }}
                              className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center text-xs"
                              title="Rename Screen"
                            >
                              <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                            </button>
                            {!isMain && declaredRoutes.length > 1 && (
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteRoute(r)}
                                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--danger)] flex items-center justify-center text-xs"
                                title="Delete Screen"
                              >
                                <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                              </button>
                            )}
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Delete confirmation dialog */}
            {confirmDeleteRoute && (
              <div className="p-3.5 rounded-xl bg-[var(--danger-soft)] border border-[var(--danger)]/30 space-y-2">
                <div className="flex items-center gap-2 text-xs font-semibold text-[var(--danger)]">
                  <AlertTriangle className="w-4 h-4 stroke-[1.75]" />
                  <span>Confirm Deleting Screen &quot;{confirmDeleteRoute.title}&quot;</span>
                </div>
                <p className="text-[11px] text-[var(--text)] leading-relaxed">
                  Any blocks currently placed on this screen ({orderedNodes.filter((n) => (n.routeId || 'main') === confirmDeleteRoute.routeId).length} block(s)) will be safely moved to &quot;Main Screen&quot; so you do not lose your work.
                </p>
                <div className="flex items-center gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      applyMutationResult((s) => deleteRouteFromDraft(s, confirmDeleteRoute.routeId, 'main'));
                      if (activeRouteId === confirmDeleteRoute.routeId) {
                        setActiveRouteId('main');
                        setPreviewState((p) => ({ ...p, activeRouteId: 'main' }));
                      }
                      setConfirmDeleteRoute(null);
                    }}
                    className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--danger)] text-[var(--on-primary)] text-xs font-medium"
                  >
                    Delete &amp; Reassign Blocks
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteRoute(null)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    Cancel
                  </button>
                </div>
              </div>
            )}

            {/* Add new screen form */}
            <div className="pt-2 border-t border-[var(--line)] space-y-3">
              <span className="text-xs font-semibold text-[var(--text)]">Add New Sub-Screen</span>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                <label className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">Route ID (slug)</span>
                  <input
                    type="text"
                    placeholder="e.g. rehearsal"
                    value={newRouteIdInput}
                    onChange={(e) => setNewRouteIdInput(e.target.value.toLowerCase().replace(/[^a-z0-9_-]/g, ''))}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
                  />
                </label>
                <label className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">Screen Title</span>
                  <input
                    type="text"
                    placeholder="e.g. Guided Rehearsal"
                    value={newRouteTitleInput}
                    onChange={(e) => setNewRouteTitleInput(e.target.value)}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </label>
              </div>
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Description (optional)</span>
                <input
                  type="text"
                  placeholder="e.g. Theater of the Mind mental rehearsal steps"
                  value={newRouteDescInput}
                  onChange={(e) => setNewRouteDescInput(e.target.value)}
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>
              <button
                type="button"
                disabled={!newRouteIdInput.trim() || !newRouteTitleInput.trim()}
                onClick={() => {
                  const cleanId = newRouteIdInput.trim().toLowerCase();
                  const cleanTitle = newRouteTitleInput.trim();
                  if (cleanId && cleanTitle) {
                    applyMutationResult((s) => {
                      const res = addRouteToDraft(s, cleanId, cleanTitle, newRouteDescInput.trim(), hostProfile);
                      return res.accepted
                        ? { ...res, session: { ...res.session, selectedNodeId: null } }
                        : res;
                    });
                    setActiveRouteId(cleanId);
                    setPreviewState((p) => ({ ...p, activeRouteId: cleanId }));
                    setNewRouteIdInput('');
                    setNewRouteTitleInput('');
                    setNewRouteDescInput('');
                    setShowScreenManagerModal(false);
                  }
                }}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 disabled:opacity-50"
              >
                <Plus className="w-4 h-4 stroke-[1.75]" />
                <span>Add Screen</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
