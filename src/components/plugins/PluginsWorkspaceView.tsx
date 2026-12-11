import React, { useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import { compileDraftToZipBytes } from '../../plugins/pluginEditorEngine';
import { getSharedPluginStore } from '../../plugins/pluginHostBridge';
import {
  createHostCompatibilityProfile,
  type PluginValidationReport,
} from '../../plugins/pluginSchema';
import { soundManager } from '../../utils/soundHaptics';
import { PluginBuilderView } from './PluginBuilderView';
import { PluginRunnerView } from './PluginRunnerView';
import { PluginStudioView } from './PluginStudioView';

export type PluginsWorkspaceMode = 'plugins' | 'plugin_detail' | 'plugin_editor';

interface PluginsWorkspaceViewProps {
  mode: PluginsWorkspaceMode;
}

export const PluginsWorkspaceView: React.FC<PluginsWorkspaceViewProps> = ({ mode }) => {
  const { setActiveTab, showToast, pluginRevision, notifyPluginsChanged } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);
  const drafts = useMemo(() => store.listEditorDrafts(), [store, pluginRevision]);

  const [pendingReport, setPendingReport] = useState<PluginValidationReport | null>(null);
  const [selectedCapabilities, setSelectedCapabilities] = useState<Record<string, boolean>>({});

  const stageWithCapabilityDefaults = (report: PluginValidationReport) => {
    setPendingReport(report);
    const defaults: Record<string, boolean> = {};
    for (const cap of report.manifest?.requestedCapabilities || []) {
      defaults[cap] = true;
    }
    setSelectedCapabilities(defaults);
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

  if (mode === 'plugin_editor') {
    return (
      <PluginBuilderView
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
    return <PluginRunnerView />;
  }

  return (
    <PluginStudioView
      pendingReport={pendingReport}
      selectedCapabilities={selectedCapabilities}
      onStageReport={stageWithCapabilityDefaults}
      onClearPendingReport={() => setPendingReport(null)}
      onToggleCapability={(capId, checked) =>
        setSelectedCapabilities((prev) => ({ ...prev, [capId]: checked }))
      }
      onActivateStaged={handleActivateStaged}
    />
  );
};
