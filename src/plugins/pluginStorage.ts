import {
  createHostCompatibilityProfile,
  PLUGIN_CAPABILITY_REGISTRY,
  PLUGIN_STORAGE_NAMESPACE,
  type EditorDraftDocument,
  type HostCompatibilityProfile,
  type InstalledPluginRecord,
  type PluginInstanceState,
  type PluginPackageBundle,
  type PluginRegistryEnvelope,
  type PluginValidationReport,
  type UninstallDataPolicy,
} from './pluginSchema';
import { validatePluginEntries } from './pluginValidator';
import { readPluginZipSync, sha256Hex } from './pluginZip';

export interface PluginStorageDriver {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
  listKeys(prefix: string): string[];
}

export function createMemoryPluginStorageDriver(): PluginStorageDriver {
  const map = new Map<string, string>();
  return {
    getItem: (key) => map.get(key) ?? null,
    setItem: (key, value) => {
      map.set(key, value);
    },
    removeItem: (key) => {
      map.delete(key);
    },
    listKeys: (prefix) => Array.from(map.keys()).filter((k) => k.startsWith(prefix)).sort(),
  };
}

export function createBrowserPluginStorageDriver(): PluginStorageDriver {
  const fallback = createMemoryPluginStorageDriver();
  try {
    if (typeof window === 'undefined' || !window.localStorage) {
      return fallback;
    }
    const probeKey = `${PLUGIN_STORAGE_NAMESPACE}::__probe__`;
    window.localStorage.setItem(probeKey, '1');
    window.localStorage.removeItem(probeKey);
    return {
      getItem: (key) => window.localStorage.getItem(key),
      setItem: (key, value) => window.localStorage.setItem(key, value),
      removeItem: (key) => window.localStorage.removeItem(key),
      listKeys: (prefix) => {
        const keys: string[] = [];
        for (let i = 0; i < window.localStorage.length; i++) {
          const k = window.localStorage.key(i);
          if (k && k.startsWith(prefix)) keys.push(k);
        }
        return keys.sort();
      },
    };
  } catch {
    return fallback;
  }
}

function bytesToBase64(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  if (typeof btoa === 'function') {
    return btoa(binary);
  }
  return Buffer.from(bytes).toString('base64');
}

function base64ToBytes(b64: string): Uint8Array {
  if (typeof atob === 'function') {
    const binary = atob(b64);
    const out = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      out[i] = binary.charCodeAt(i);
    }
    return out;
  }
  return new Uint8Array(Buffer.from(b64, 'base64'));
}

function sanitizeKeySegment(raw: string): string {
  return raw.replace(/[^a-zA-Z0-9._-]/g, '_');
}

interface StoredSlotEnvelope {
  entriesBase64: Record<string, string>;
  sha256Sums: Record<string, string>;
}

/**
 * Strictly isolated plugin storage under cairn_plugins_v1::
 * Never touches host AppState, STORAGE_VERSION = 25 vault, PIN credentials, or alarms.
 */
export class IsolatedPluginStore {
  private readonly driver: PluginStorageDriver;
  private readonly ns: string;

  constructor(driver: PluginStorageDriver = createBrowserPluginStorageDriver(), namespace: string = PLUGIN_STORAGE_NAMESPACE) {
    this.driver = driver;
    this.ns = namespace;
  }

  private registryKey(): string {
    return `${this.ns}::registry`;
  }

  private packageSlotKey(pluginId: string, version: string, versionCode: number): string {
    return `${this.ns}::pkg::${sanitizeKeySegment(pluginId)}::${sanitizeKeySegment(`${version}_${versionCode}`)}`;
  }

  private packagePrefix(pluginId: string): string {
    return `${this.ns}::pkg::${sanitizeKeySegment(pluginId)}::`;
  }

  private instanceStateKey(pluginId: string, installationId: string): string {
    return `${this.ns}::state::${sanitizeKeySegment(pluginId)}__${sanitizeKeySegment(installationId)}`;
  }

  private statePrefix(pluginId: string): string {
    return `${this.ns}::state::${sanitizeKeySegment(pluginId)}__`;
  }

  private draftKey(draftId: string): string {
    return `${this.ns}::draft::${sanitizeKeySegment(draftId)}`;
  }

  private draftPrefix(): string {
    return `${this.ns}::draft::`;
  }

  loadRegistrySafe(): PluginRegistryEnvelope {
    const raw = this.driver.getItem(this.registryKey());
    if (!raw) {
      return { schemaVersion: 1, plugins: [] };
    }
    try {
      const parsed = JSON.parse(raw) as PluginRegistryEnvelope;
      if (!parsed || !Array.isArray(parsed.plugins)) {
        return { schemaVersion: 1, plugins: [] };
      }
      return {
        schemaVersion: Number(parsed.schemaVersion ?? 1),
        plugins: parsed.plugins,
      };
    } catch {
      return { schemaVersion: 1, plugins: [] };
    }
  }

  private saveRegistry(envelope: PluginRegistryEnvelope): void {
    this.driver.setItem(this.registryKey(), JSON.stringify(envelope));
  }

  stageAndValidatePackage(
    entries: Record<string, Uint8Array>,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { record: InstalledPluginRecord | null; report: PluginValidationReport } {
    const report = validatePluginEntries(entries, hostProfile);
    if (!report.valid || !report.manifest || !report.document) {
      return { record: null, report };
    }

    const manifest = report.manifest;
    const entriesBase64: Record<string, string> = {};
    const sha256Sums: Record<string, string> = {};
    for (const key of Object.keys(entries).sort()) {
      const bytes = entries[key];
      entriesBase64[key] = bytesToBase64(bytes);
      if (key !== (manifest.integrityFile || 'SHA256SUMS.json')) {
        sha256Sums[key] = sha256Hex(bytes);
      }
    }
    const slotEnvelope: StoredSlotEnvelope = { entriesBase64, sha256Sums };
    this.driver.setItem(
      this.packageSlotKey(manifest.pluginId, manifest.version, manifest.versionCode),
      JSON.stringify(slotEnvelope)
    );

    const registry = this.loadRegistrySafe();
    const existing = registry.plugins.find((p) => p.pluginId === manifest.pluginId);
    const now = Date.now();
    const versionChanged =
      Boolean(existing) &&
      (existing!.activeVersion !== manifest.version || existing!.activeVersionCode !== manifest.versionCode);

    const stagedRecord: InstalledPluginRecord = {
      pluginId: manifest.pluginId,
      installationId: existing?.installationId || `inst_${manifest.pluginId}_${now}`,
      displayName: manifest.displayName,
      description: manifest.description,
      activeVersion: manifest.version,
      activeVersionCode: manifest.versionCode,
      previousVersion: versionChanged ? existing!.activeVersion : existing?.previousVersion,
      previousVersionCode: versionChanged ? existing!.activeVersionCode : existing?.previousVersionCode,
      lifecycleState: existing ? existing.lifecycleState : 'validated',
      provenance: manifest.provenance,
      targetSlots: manifest.targetSlots,
      approvedCapabilities: existing ? existing.approvedCapabilities : [],
      manifestSha256: report.manifestSha256,
      installedAtEpochMs: existing?.installedAtEpochMs ?? now,
      updatedAtEpochMs: now,
      lastError: undefined,
      failureCount: existing?.failureCount ?? 0,
    };

    const nextPlugins = [...registry.plugins.filter((p) => p.pluginId !== manifest.pluginId), stagedRecord];
    this.saveRegistry({ schemaVersion: 1, plugins: nextPlugins });
    return { record: stagedRecord, report };
  }

  importZipIntoStore(
    zipBytes: Uint8Array,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { record: InstalledPluginRecord | null; report: PluginValidationReport } {
    try {
      const entries = readPluginZipSync(zipBytes, hostProfile);
      return this.stageAndValidatePackage(entries, hostProfile);
    } catch (err) {
      return {
        record: null,
        report: {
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
        },
      };
    }
  }

  activateStagedPlugin(
    pluginId: string,
    expectedManifestSha256: string,
    approvedCapabilities: string[],
    enableImmediately: boolean = true
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const existing = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!existing) {
      return { ok: false, error: `Plugin '${pluginId}' is not staged.` };
    }
    if (existing.manifestSha256 !== expectedManifestSha256) {
      return { ok: false, error: 'Manifest digest changed since preview. Re-validate before enabling.' };
    }
    const invalidCap = approvedCapabilities.find(
      (c) => !Object.prototype.hasOwnProperty.call(PLUGIN_CAPABILITY_REGISTRY, c)
    );
    if (invalidCap) {
      return { ok: false, error: `Unknown capability rejected: ${invalidCap}` };
    }

    const updated: InstalledPluginRecord = {
      ...existing,
      approvedCapabilities: Array.from(new Set(approvedCapabilities)),
      lifecycleState: enableImmediately ? 'enabled' : 'disabled',
      updatedAtEpochMs: Date.now(),
      lastError: undefined,
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), updated],
    });
    return { ok: true, record: updated };
  }

  loadActivePackage(
    pluginId: string,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { ok: true; bundle: PluginPackageBundle } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) {
      return { ok: false, error: 'Plugin record not found.' };
    }
    if (rec.lifecycleState === 'quarantined') {
      return { ok: false, error: rec.lastError || 'Plugin is quarantined for safety.' };
    }
    const rawSlot = this.driver.getItem(this.packageSlotKey(rec.pluginId, rec.activeVersion, rec.activeVersionCode));
    if (!rawSlot) {
      this.quarantinePlugin(pluginId, 'Installed package files missing on device.');
      return { ok: false, error: 'Installed package missing.' };
    }

    let entries: Record<string, Uint8Array>;
    let shaSums: Record<string, string> = {};
    try {
      const parsed = JSON.parse(rawSlot) as StoredSlotEnvelope;
      entries = {};
      for (const [k, b64] of Object.entries(parsed.entriesBase64 || {})) {
        entries[k] = base64ToBytes(b64);
      }
      shaSums = parsed.sha256Sums || {};
    } catch {
      this.quarantinePlugin(pluginId, 'Stored plugin payload corrupted.');
      return { ok: false, error: 'Stored plugin payload corrupted.' };
    }

    const report = validatePluginEntries(entries, hostProfile);
    if (!report.valid || !report.manifest || !report.document) {
      const msg = report.issues[0]?.message || 'Package validation failed on reload.';
      this.quarantinePlugin(pluginId, msg);
      return { ok: false, error: msg };
    }
    if (report.manifestSha256 !== rec.manifestSha256) {
      this.quarantinePlugin(pluginId, 'Manifest SHA-256 tamper detected.');
      return { ok: false, error: 'Manifest SHA-256 tamper detected.' };
    }

    return {
      ok: true,
      bundle: {
        manifest: report.manifest,
        document: report.document,
        sha256Sums: shaSums,
        manifestSha256: report.manifestSha256,
      },
    };
  }

  quarantinePlugin(pluginId: string, reason: string): void {
    const registry = this.loadRegistrySafe();
    const next = registry.plugins.map((p) =>
      p.pluginId === pluginId
        ? {
            ...p,
            lifecycleState: 'quarantined' as const,
            lastError: reason,
            failureCount: (p.failureCount || 0) + 1,
            updatedAtEpochMs: Date.now(),
          }
        : p
    );
    this.saveRegistry({ schemaVersion: 1, plugins: next });
  }

  setPluginEnabled(pluginId: string, enabled: boolean): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) {
      return { ok: false, error: 'Plugin not found.' };
    }
    if (enabled && rec.lifecycleState === 'quarantined') {
      return { ok: false, error: 'Quarantined plugin cannot be re-enabled until replaced cleanly.' };
    }
    if (enabled) {
      const check = this.loadActivePackage(pluginId);
      if (!check.ok) {
        return { ok: false, error: check.error };
      }
    }
    const updated: InstalledPluginRecord = {
      ...rec,
      lifecycleState: enabled ? 'enabled' : 'disabled',
      updatedAtEpochMs: Date.now(),
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), updated],
    });
    return { ok: true, record: updated };
  }

  rollbackPlugin(
    pluginId: string,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) {
      return { ok: false, error: 'Plugin not found.' };
    }
    if (!rec.previousVersion || !rec.previousVersionCode) {
      return { ok: false, error: 'No previous package version available for rollback.' };
    }
    const prevRaw = this.driver.getItem(this.packageSlotKey(pluginId, rec.previousVersion, rec.previousVersionCode));
    if (!prevRaw) {
      return { ok: false, error: 'Previous version package slot not found.' };
    }

    let entries: Record<string, Uint8Array>;
    try {
      const parsed = JSON.parse(prevRaw) as StoredSlotEnvelope;
      entries = {};
      for (const [k, b64] of Object.entries(parsed.entriesBase64 || {})) {
        entries[k] = base64ToBytes(b64);
      }
    } catch {
      return { ok: false, error: 'Previous package slot corrupted.' };
    }

    const report = validatePluginEntries(entries, hostProfile);
    if (!report.valid || !report.manifest) {
      return { ok: false, error: report.issues[0]?.message || 'Previous version failed validation.' };
    }

    const rolledBack: InstalledPluginRecord = {
      ...rec,
      activeVersion: rec.previousVersion,
      activeVersionCode: rec.previousVersionCode,
      previousVersion: rec.activeVersion,
      previousVersionCode: rec.activeVersionCode,
      displayName: report.manifest.displayName,
      description: report.manifest.description,
      manifestSha256: report.manifestSha256,
      lifecycleState: 'enabled',
      lastError: undefined,
      updatedAtEpochMs: Date.now(),
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), rolledBack],
    });
    return { ok: true, record: rolledBack };
  }

  uninstallPlugin(pluginId: string, policy: UninstallDataPolicy): void {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    for (const k of this.driver.listKeys(this.packagePrefix(pluginId))) {
      this.driver.removeItem(k);
    }
    if (policy === 'delete_data') {
      for (const k of this.driver.listKeys(this.statePrefix(pluginId))) {
        this.driver.removeItem(k);
      }
      if (rec) {
        this.driver.removeItem(this.instanceStateKey(pluginId, rec.installationId));
      }
    }
    this.saveRegistry({
      schemaVersion: 1,
      plugins: registry.plugins.filter((p) => p.pluginId !== pluginId),
    });
  }

  loadInstanceState(pluginId: string, installationId: string): PluginInstanceState {
    const raw = this.driver.getItem(this.instanceStateKey(pluginId, installationId));
    if (!raw) {
      return {
        pluginId,
        installationId,
        dataSchemaVersion: 1,
        values: {},
        lists: {},
        processedCorrelationIds: [],
        updatedAtEpochMs: Date.now(),
      };
    }
    try {
      const parsed = JSON.parse(raw) as PluginInstanceState;
      return {
        pluginId: parsed.pluginId || pluginId,
        installationId: parsed.installationId || installationId,
        dataSchemaVersion: Number(parsed.dataSchemaVersion ?? 1),
        values: parsed.values && typeof parsed.values === 'object' ? parsed.values : {},
        lists: parsed.lists && typeof parsed.lists === 'object' ? parsed.lists : {},
        processedCorrelationIds: Array.isArray(parsed.processedCorrelationIds) ? parsed.processedCorrelationIds : [],
        updatedAtEpochMs: Number(parsed.updatedAtEpochMs ?? Date.now()),
      };
    } catch {
      return {
        pluginId,
        installationId,
        dataSchemaVersion: 1,
        values: {},
        lists: {},
        processedCorrelationIds: [],
        updatedAtEpochMs: Date.now(),
      };
    }
  }

  saveInstanceState(
    nextState: PluginInstanceState,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { ok: true } | { ok: false; error: string } {
    const encoded = JSON.stringify(nextState);
    const byteLength = new TextEncoder().encode(encoded).byteLength;
    if (byteLength > hostProfile.quotas.maxInstanceStateBytes) {
      return {
        ok: false,
        error: `Plugin isolated storage quota exceeded (${byteLength} > ${hostProfile.quotas.maxInstanceStateBytes} bytes).`,
      };
    }
    this.driver.setItem(this.instanceStateKey(nextState.pluginId, nextState.installationId), encoded);
    return { ok: true };
  }

  exportPluginDataOnly(pluginId: string): { ok: true; json: string } | { ok: false; error: string } {
    const rec = this.loadRegistrySafe().plugins.find((p) => p.pluginId === pluginId);
    if (!rec) {
      return { ok: false, error: `Plugin '${pluginId}' is not installed.` };
    }
    const inst = this.loadInstanceState(rec.pluginId, rec.installationId);
    const envelope = {
      format: 'cairn_plugin_data_v1',
      exportedAtEpochMs: Date.now(),
      pluginId: rec.pluginId,
      record: rec,
      instanceState: inst,
    };
    return { ok: true, json: JSON.stringify(envelope, null, 2) };
  }

  importPluginDataOnly(
    rawJson: string,
    targetPluginId?: string
  ): { ok: true; pluginId: string } | { ok: false; error: string } {
    try {
      const obj = JSON.parse(rawJson);
      if (!obj || typeof obj !== 'object' || obj.format !== 'cairn_plugin_data_v1') {
        return {
          ok: false,
          error: `Unsupported plugin backup format '${obj?.format ?? 'unknown'}'. Host backups cannot be restored here.`,
        };
      }
      const pkgId = String(obj.pluginId || '');
      if (targetPluginId && pkgId !== targetPluginId) {
        return { ok: false, error: `Backup belongs to '${pkgId}', not '${targetPluginId}'.` };
      }
      const incomingState = obj.instanceState as PluginInstanceState | undefined;
      if (!incomingState || incomingState.pluginId !== pkgId) {
        return { ok: false, error: 'Missing or mismatched instanceState in plugin backup envelope.' };
      }
      const rec = this.loadRegistrySafe().plugins.find((p) => p.pluginId === pkgId);
      if (!rec) {
        return { ok: false, error: `Install '${pkgId}' first before restoring its plugin-only data.` };
      }
      const bound: PluginInstanceState = {
        ...incomingState,
        installationId: rec.installationId,
        updatedAtEpochMs: Date.now(),
      };
      const saved = this.saveInstanceState(bound);
      if (!saved.ok) return saved;
      return { ok: true, pluginId: pkgId };
    } catch (err) {
      return { ok: false, error: err instanceof Error ? err.message : 'Invalid JSON backup payload.' };
    }
  }

  saveEditorDraft(draft: EditorDraftDocument): EditorDraftDocument {
    const stamped: EditorDraftDocument = {
      ...draft,
      updatedAtEpochMs: Date.now(),
    };
    this.driver.setItem(this.draftKey(stamped.draftId), JSON.stringify(stamped));
    return stamped;
  }

  listEditorDrafts(): EditorDraftDocument[] {
    const drafts: EditorDraftDocument[] = [];
    for (const key of this.driver.listKeys(this.draftPrefix())) {
      const raw = this.driver.getItem(key);
      if (!raw) continue;
      try {
        const parsed = JSON.parse(raw) as EditorDraftDocument;
        if (parsed && parsed.draftId && parsed.document) {
          drafts.push(parsed);
        }
      } catch {
        // ignore corrupt draft
      }
    }
    return drafts.sort((a, b) => (b.updatedAtEpochMs || 0) - (a.updatedAtEpochMs || 0));
  }
}
