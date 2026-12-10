import { executePluginNodeAction, renderPluginDocument } from './pluginInterpreter';
import { HostCommandBroker } from './pluginHostContributions';
import {
  createHostCompatibilityProfile,
  type HostCompatibilityProfile,
  type InstalledPluginRecord,
  type PluginInstanceState,
  type PluginPackageBundle,
  type PluginRenderResult,
  type PluginSlotId,
  type PluginValidationReport,
} from './pluginSchema';
import { IsolatedPluginStore } from './pluginStorage';

let sharedPluginStore: IsolatedPluginStore | null = null;
let sharedCommandBroker: HostCommandBroker | null = null;

export function getSharedPluginStore(): IsolatedPluginStore {
  if (!sharedPluginStore) {
    sharedPluginStore = new IsolatedPluginStore();
  }
  return sharedPluginStore;
}

export function getSharedHostCommandBroker(): HostCommandBroker {
  if (!sharedCommandBroker) {
    sharedCommandBroker = new HostCommandBroker();
  }
  return sharedCommandBroker;
}

export interface TodayPluginSlotItem {
  record: InstalledPluginRecord;
  bundle: PluginPackageBundle;
  renderResult: PluginRenderResult;
}

export function getActiveSlotPluginRenders(
  store: IsolatedPluginStore,
  slotId: PluginSlotId = 'approved.plugin.detail',
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): TodayPluginSlotItem[] {
  const registry = store.loadRegistrySafe();
  const items: TodayPluginSlotItem[] = [];

  for (const record of registry.plugins) {
    if (record.lifecycleState !== 'enabled') continue;
    if (!record.targetSlots.includes(slotId)) continue;
    const loaded = store.loadActivePackage(record.pluginId, hostProfile);
    if (!loaded.ok) continue;
    const inst = store.loadInstanceState(record.pluginId, record.installationId);
    const renderResult = renderPluginDocument(
      loaded.bundle.manifest,
      loaded.bundle.document,
      inst,
      new Set(record.approvedCapabilities),
      hostProfile
    );
    if (renderResult.ok) {
      items.push({ record, bundle: loaded.bundle, renderResult });
    }
  }
  return items;
}

export function runAndCommitPluginAction(params: {
  store: IsolatedPluginStore;
  pluginId: string;
  nodeId: string;
  formInputs: Record<string, string>;
  targetRecordId?: string | null;
  confirmed?: boolean;
  cancelled?: boolean;
  correlationId?: string;
  hostProfile?: HostCompatibilityProfile;
}): {
  ok: boolean;
  status: 'applied' | 'duplicate' | 'rejected' | 'cancelled';
  reason: string;
  nextState?: PluginInstanceState;
} {
  const {
    store,
    pluginId,
    nodeId,
    formInputs,
    targetRecordId = null,
    confirmed = false,
    cancelled = false,
    correlationId = `corr_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
    hostProfile = createHostCompatibilityProfile(),
  } = params;

  const registry = store.loadRegistrySafe();
  const record = registry.plugins.find((p) => p.pluginId === pluginId);
  if (!record || record.lifecycleState !== 'enabled') {
    return {
      ok: false,
      status: 'rejected',
      reason: 'Plugin is disabled, quarantined, or uninstalled.',
    };
  }

  const loaded = store.loadActivePackage(pluginId, hostProfile);
  if (!loaded.ok) {
    return {
      ok: false,
      status: 'rejected',
      reason: loaded.error,
    };
  }

  const inst = store.loadInstanceState(record.pluginId, record.installationId);
  const exec = executePluginNodeAction(
    loaded.bundle.manifest,
    loaded.bundle.document,
    inst,
    new Set(record.approvedCapabilities),
    nodeId,
    formInputs,
    {
      pluginId: loaded.bundle.manifest.pluginId,
      installationId: record.installationId,
      schemaVersion: loaded.bundle.manifest.dataSchemaVersion,
      capabilityName: '',
      correlationId,
      nowEpochMs: Date.now(),
      targetRecordId,
      confirmed,
      cancelled,
    },
    hostProfile
  );

  if (exec.status === 'applied') {
    const saved = store.saveInstanceState(
      exec.nextState,
      hostProfile,
      loaded.bundle.manifest.tier ?? 1
    );
    if (!saved.ok) {
      return {
        ok: false,
        status: 'rejected',
        reason: saved.error,
      };
    }
  }

  return {
    ok: exec.status === 'applied',
    status: exec.status,
    reason: exec.reason,
    nextState: exec.nextState,
  };
}

export async function stageFolderFilesIntoStore(
  store: IsolatedPluginStore,
  files: FileList,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): Promise<{ record: InstalledPluginRecord | null; report: PluginValidationReport }> {
  const entries: Record<string, Uint8Array> = {};
  for (let i = 0; i < files.length; i++) {
    const file = files[i];
    const rel = (file as unknown as { webkitRelativePath?: string }).webkitRelativePath
      ? String((file as unknown as { webkitRelativePath?: string }).webkitRelativePath)
      : file.name;
    const cleanRel = rel.includes('/') ? rel.slice(rel.indexOf('/') + 1) : rel;
    if (!cleanRel) continue;
    const buf = new Uint8Array(await file.arrayBuffer());
    entries[cleanRel] = buf;
  }
  return store.stageAndValidatePackage(entries, hostProfile);
}
