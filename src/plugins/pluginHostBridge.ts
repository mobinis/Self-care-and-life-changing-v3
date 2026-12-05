import type { AppState } from '../types';
import { DateUtils } from '../utils/dateUtils';
import { executePluginNodeAction, renderPluginDocument } from './pluginInterpreter';
import {
  createHostCompatibilityProfile,
  type ApprovedHostNavigationRoute,
  type HostCompatibilityProfile,
  type HostMediatedIntent,
  type HostReadSnapshot,
  type InstalledPluginRecord,
  type PluginPackageBundle,
  type PluginRenderResult,
  type PluginValidationReport,
} from './pluginSchema';
import { IsolatedPluginStore } from './pluginStorage';

let sharedPluginStore: IsolatedPluginStore | null = null;

export function getSharedPluginStore(): IsolatedPluginStore {
  if (!sharedPluginStore) {
    sharedPluginStore = new IsolatedPluginStore();
  }
  return sharedPluginStore;
}

export function buildHostReadSnapshot(state: AppState): HostReadSnapshot {
  const todayStr = DateUtils.todayStr();
  const todayBlocks = (state.timeBlocks || []).filter((t) => !t.date || t.date === todayStr);
  const completed = todayBlocks.filter((t) => Boolean(t.completed)).length;
  const open = todayBlocks.length - completed;
  const plannedMinutes = todayBlocks.reduce((acc, t) => acc + (t.estimatedDurationMinutes || 25), 0);
  const activeSystemsCount = (state.systems || []).filter((s) => s.status === 'active').length;
  const activeHabitsCount = (state.nodes || []).filter((n) => n.p !== '0').length;
  const activePillarsCount = (state.nodes || []).filter((n) => n.p === '0').length;

  return {
    todayDateStr: todayStr,
    openBlocksCount: open,
    completedBlocksCount: completed,
    plannedMinutes,
    activeSystemsCount,
    activeHabitsCount,
    activePillarsCount,
    isOffline: typeof navigator !== 'undefined' ? !navigator.onLine : true,
  };
}

export interface TodayPluginSlotItem {
  record: InstalledPluginRecord;
  bundle: PluginPackageBundle;
  renderResult: PluginRenderResult;
}

export function getActiveSlotPluginRenders(
  store: IsolatedPluginStore,
  slotId: 'today_quick_action' | 'plugin_detail',
  state: AppState,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): TodayPluginSlotItem[] {
  const registry = store.loadRegistrySafe();
  const snapshot = buildHostReadSnapshot(state);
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
      snapshot,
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
  cancelled?: boolean;
  correlationId?: string;
  onLogPracticeCheckin: (pluginId: string, title: string, note: string) => void;
  onNavigateRoute: (route: ApprovedHostNavigationRoute) => void;
  hostProfile?: HostCompatibilityProfile;
}): { ok: boolean; status: string; reason: string; intents: HostMediatedIntent[] } {
  const {
    store,
    pluginId,
    nodeId,
    formInputs,
    cancelled = false,
    correlationId = `corr_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
    onLogPracticeCheckin,
    onNavigateRoute,
    hostProfile = createHostCompatibilityProfile(),
  } = params;

  const registry = store.loadRegistrySafe();
  const record = registry.plugins.find((p) => p.pluginId === pluginId);
  if (!record || record.lifecycleState !== 'enabled') {
    return {
      ok: false,
      status: 'rejected',
      reason: 'Plugin is disabled, quarantined, or uninstalled.',
      intents: [],
    };
  }

  const loaded = store.loadActivePackage(pluginId, hostProfile);
  if (!loaded.ok) {
    return {
      ok: false,
      status: 'rejected',
      reason: loaded.error,
      intents: [],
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
      schemaVersion: loaded.bundle.manifest.schemaVersion,
      capabilityName: '',
      correlationId,
      cancelled,
    },
    hostProfile
  );

  if (exec.status === 'applied') {
    const saved = store.saveInstanceState(exec.nextState, hostProfile);
    if (!saved.ok) {
      return {
        ok: false,
        status: 'rejected',
        reason: saved.error,
        intents: [],
      };
    }
    for (const intent of exec.hostIntents) {
      if (intent.kind === 'log_practice_checkin') {
        onLogPracticeCheckin(intent.pluginId, intent.title, intent.note);
      } else if (intent.kind === 'navigate_to_route') {
        onNavigateRoute(intent.route);
      }
    }
  }

  return {
    ok: exec.status === 'applied',
    status: exec.status,
    reason: exec.reason,
    intents: exec.hostIntents,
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
    const rel = (file as any).webkitRelativePath ? String((file as any).webkitRelativePath) : file.name;
    const cleanRel = rel.includes('/') ? rel.slice(rel.indexOf('/') + 1) : rel;
    if (!cleanRel) continue;
    const buf = new Uint8Array(await file.arrayBuffer());
    entries[cleanRel] = buf;
  }
  return store.stageAndValidatePackage(entries, hostProfile);
}
