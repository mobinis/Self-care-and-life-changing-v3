import { filterSafeGrantSet, renderPluginDocument } from './pluginInterpreter';
import {
  APPROVED_PLUGIN_SLOTS,
  containsUnsafeMarkupOrUri,
  createHostCompatibilityProfile,
  PLUGIN_STORAGE_NAMESPACE,
  quotasForTier,
  sanitizeUserText,
  type DraftHistoryCheckpoint,
  type EditorDraftDocument,
  type EditorRecoverySnapshot,
  type HostCompatibilityProfile,
  type InstalledPluginRecord,
  type OrphanedPluginDataSummary,
  type PluginDataBackupEnvelope,
  type PluginFontPack,
  type PluginInstanceState,
  type PluginLifecycleState,
  type PluginManifest,
  type PluginMotionPack,
  type PluginPackageBundle,
  type PluginRecordItem,
  type PluginRegistryEnvelope,
  type PluginRollbackSnapshot,
  type PluginThemePack,
  type PluginValidationIssue,
  type PluginValidationReport,
  type RelinkValidationReport,
  type StagedDataImportPreview,
  type UninstallDataPolicy,
} from './pluginSchema';
import { validatePluginEntries } from './pluginValidator';
import {
  findDuplicateJsonKey,
  isValidPluginId,
  isValidVarKey,
  readPluginZipSync,
  sha256Hex,
} from './pluginZip';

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

const HOST_FORBIDDEN_ID_PREFIXES = ['host.', 'vault', 'alarm', 'room.', 'datastore', 'pin_'];

interface StoredSlotEnvelope {
  entriesBase64: Record<string, string>;
  sha256Sums: Record<string, string>;
}

const S5_LIFECYCLE_TRANSITIONS: Record<PluginLifecycleState, ReadonlySet<PluginLifecycleState>> = {
  discovered: new Set<PluginLifecycleState>(['validated']),
  validated: new Set<PluginLifecycleState>(['staged']),
  staged: new Set<PluginLifecycleState>(['enabled', 'disabled']),
  installed: new Set<PluginLifecycleState>(['enabled', 'disabled', 'quarantined', 'removed', 'uninstalled']),
  enabled: new Set<PluginLifecycleState>(['disabled', 'quarantined']),
  disabled: new Set<PluginLifecycleState>(['enabled', 'removed', 'uninstalled', 'quarantined']),
  quarantined: new Set<PluginLifecycleState>(['disabled', 'removed', 'uninstalled']),
  removed: new Set<PluginLifecycleState>(),
  uninstalled: new Set<PluginLifecycleState>(),
};

export function canTransitionLifecycleState(
  from: PluginLifecycleState,
  to: PluginLifecycleState
): boolean {
  return from === to || S5_LIFECYCLE_TRANSITIONS[from].has(to);
}

export function validateRelinkCandidate(params: {
  orphan: OrphanedPluginDataSummary;
  candidateManifest: PluginManifest;
  candidateManifestSha256: string;
  previousApprovedCapabilities?: string[];
}): RelinkValidationReport {
  const {
    orphan,
    candidateManifest,
    candidateManifestSha256,
    previousApprovedCapabilities = [],
  } = params;

  if (orphan.pluginId !== candidateManifest.pluginId) {
    return {
      allowed: false,
      pluginId: candidateManifest.pluginId,
      displayName: candidateManifest.displayName,
      oldInstallationId: orphan.installationId,
      oldPackageFingerprint: orphan.packageFingerprint,
      newPackageFingerprint: candidateManifestSha256,
      oldSchemaVersion: orphan.dataSchemaVersion,
      newSchemaVersion: candidateManifest.dataSchemaVersion,
      oldApprovedCapabilities: previousApprovedCapabilities,
      newRequestedCapabilities: candidateManifest.requestedCapabilities,
      newlyAddedCapabilities: [],
      migrationRequired: false,
      migrationPathAvailable: false,
      recordCount: orphan.recordCount,
      blockReason: `RELINK_PLUGIN_ID_MISMATCH: Replacement '${candidateManifest.pluginId}' does not match orphaned data '${orphan.pluginId}'.`,
      warnings: [],
    };
  }

  if (candidateManifest.dataSchemaVersion < orphan.dataSchemaVersion) {
    return {
      allowed: false,
      pluginId: candidateManifest.pluginId,
      displayName: candidateManifest.displayName,
      oldInstallationId: orphan.installationId,
      oldPackageFingerprint: orphan.packageFingerprint,
      newPackageFingerprint: candidateManifestSha256,
      oldSchemaVersion: orphan.dataSchemaVersion,
      newSchemaVersion: candidateManifest.dataSchemaVersion,
      oldApprovedCapabilities: previousApprovedCapabilities,
      newRequestedCapabilities: candidateManifest.requestedCapabilities,
      newlyAddedCapabilities: [],
      migrationRequired: true,
      migrationPathAvailable: false,
      recordCount: orphan.recordCount,
      blockReason: `RELINK_DOWNGRADE_BLOCKED: Candidate schema v${candidateManifest.dataSchemaVersion} is older than preserved data v${orphan.dataSchemaVersion}.`,
      warnings: [],
    };
  }

  const migrationRequired = candidateManifest.dataSchemaVersion > orphan.dataSchemaVersion;
  const expectedMigTag = `${orphan.dataSchemaVersion}->${candidateManifest.dataSchemaVersion}`;
  const altMigTag = `v${orphan.dataSchemaVersion}_to_v${candidateManifest.dataSchemaVersion}`;
  const migrationOk =
    !migrationRequired ||
    candidateManifest.migrations.some((m) => m === expectedMigTag || m === altMigTag);

  if (!migrationOk) {
    return {
      allowed: false,
      pluginId: candidateManifest.pluginId,
      displayName: candidateManifest.displayName,
      oldInstallationId: orphan.installationId,
      oldPackageFingerprint: orphan.packageFingerprint,
      newPackageFingerprint: candidateManifestSha256,
      oldSchemaVersion: orphan.dataSchemaVersion,
      newSchemaVersion: candidateManifest.dataSchemaVersion,
      oldApprovedCapabilities: previousApprovedCapabilities,
      newRequestedCapabilities: candidateManifest.requestedCapabilities,
      newlyAddedCapabilities: [],
      migrationRequired: true,
      migrationPathAvailable: false,
      recordCount: orphan.recordCount,
      blockReason: `RELINK_MIGRATION_MISSING: No validated forward migration from schema v${orphan.dataSchemaVersion} to v${candidateManifest.dataSchemaVersion}.`,
      warnings: [],
    };
  }

  const warnings: string[] = [];
  if (orphan.packageFingerprint && orphan.packageFingerprint !== candidateManifestSha256) {
    warnings.push(
      `Package fingerprint changed (${orphan.packageFingerprint.slice(0, 12)} -> ${candidateManifestSha256.slice(0, 12)}).`
    );
  }

  const baselineCaps = new Set(previousApprovedCapabilities);
  const newlyAdded = candidateManifest.requestedCapabilities.filter((c) => !baselineCaps.has(c));
  if (previousApprovedCapabilities.length > 0 && newlyAdded.length > 0) {
    return {
      allowed: false,
      pluginId: candidateManifest.pluginId,
      displayName: candidateManifest.displayName,
      oldInstallationId: orphan.installationId,
      oldPackageFingerprint: orphan.packageFingerprint,
      newPackageFingerprint: candidateManifestSha256,
      oldSchemaVersion: orphan.dataSchemaVersion,
      newSchemaVersion: candidateManifest.dataSchemaVersion,
      oldApprovedCapabilities: previousApprovedCapabilities,
      newRequestedCapabilities: candidateManifest.requestedCapabilities,
      newlyAddedCapabilities: newlyAdded,
      migrationRequired,
      migrationPathAvailable: migrationOk,
      recordCount: orphan.recordCount,
      blockReason: `RELINK_CAPABILITY_BROADENED: New package requests unapproved capabilities ${newlyAdded.join(', ')} over orphaned data.`,
      warnings,
    };
  }

  return {
    allowed: true,
    pluginId: candidateManifest.pluginId,
    displayName: candidateManifest.displayName,
    oldInstallationId: orphan.installationId,
    oldPackageFingerprint: orphan.packageFingerprint,
    newPackageFingerprint: candidateManifestSha256,
    oldSchemaVersion: orphan.dataSchemaVersion,
    newSchemaVersion: candidateManifest.dataSchemaVersion,
    oldApprovedCapabilities: previousApprovedCapabilities,
    newRequestedCapabilities: candidateManifest.requestedCapabilities,
    newlyAddedCapabilities: newlyAdded,
    migrationRequired,
    migrationPathAvailable: migrationOk,
    recordCount: orphan.recordCount,
    blockReason: null,
    warnings,
  };
}

export function validateAndStageDataImport(
  rawJson: string,
  targetPluginId?: string | null,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
  tier: number = 1
): StagedDataImportPreview {
  const quotas = quotasForTier(tier, hostProfile.quotas);
  const issues: PluginValidationIssue[] = [];

  if (!rawJson || !rawJson.trim()) {
    issues.push({ severity: 'error', code: 'EMPTY_BACKUP', message: 'Backup JSON is empty.' });
    return {
      valid: false,
      pluginId: '',
      schemaVersion: 0,
      incomingRecordCount: 0,
      incomingBytes: 0,
      collectionCounts: {},
      issues,
    };
  }

  const rawBytes = new TextEncoder().encode(rawJson).byteLength;
  if (rawBytes > quotas.maxInstanceStateBytes * 2) {
    issues.push({
      severity: 'error',
      code: 'IMPORT_SIZE_EXCEEDED',
      message: `Import JSON size (${rawBytes} bytes) exceeds safe ceiling.`,
    });
    return {
      valid: false,
      pluginId: '',
      schemaVersion: 0,
      incomingRecordCount: 0,
      incomingBytes: rawBytes,
      collectionCounts: {},
      issues,
    };
  }

  if (containsUnsafeMarkupOrUri(rawJson)) {
    issues.push({
      severity: 'error',
      code: 'UNSAFE_IMPORT_CONTENT',
      message: 'Import contains forbidden control characters, script markup, or URI references.',
    });
    return {
      valid: false,
      pluginId: '',
      schemaVersion: 0,
      incomingRecordCount: 0,
      incomingBytes: rawBytes,
      collectionCounts: {},
      issues,
    };
  }

  const dupKey = findDuplicateJsonKey(rawJson);
  if (dupKey) {
    issues.push({
      severity: 'error',
      code: 'DUPLICATE_JSON_KEY',
      message: `Duplicate JSON key '${dupKey}' rejected in plugin backup.`,
    });
    return {
      valid: false,
      pluginId: '',
      schemaVersion: 0,
      incomingRecordCount: 0,
      incomingBytes: rawBytes,
      collectionCounts: {},
      issues,
    };
  }

  let envelope: PluginDataBackupEnvelope;
  try {
    const parsed = JSON.parse(rawJson);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('Envelope is not a JSON object.');
    }
    const allowedEnvelopeKeys = new Set([
      'format',
      'pluginId',
      'displayName',
      'installationId',
      'activeVersion',
      'packageFingerprint',
      'dataSchemaVersion',
      'migrationVersion',
      'exportedAtEpochMs',
      'instanceState',
    ]);
    for (const k of Object.keys(parsed)) {
      if (!allowedEnvelopeKeys.has(k)) {
        throw new Error(`Unknown backup envelope field '${k}'.`);
      }
    }
    envelope = parsed as PluginDataBackupEnvelope;
  } catch (err) {
    issues.push({
      severity: 'error',
      code: 'MALFORMED_BACKUP_ENVELOPE',
      message: `Backup rejected (strict JSON schema / unknown field check): ${
        err instanceof Error ? err.message : 'parse error'
      }`,
    });
    return {
      valid: false,
      pluginId: '',
      schemaVersion: 0,
      incomingRecordCount: 0,
      incomingBytes: rawBytes,
      collectionCounts: {},
      issues,
    };
  }

  if (envelope.format !== 'cairn_plugin_data_v1') {
    issues.push({
      severity: 'error',
      code: 'UNSUPPORTED_BACKUP_FORMAT',
      message: `Unsupported plugin backup format '${envelope.format}'. Host backups cannot be imported here.`,
    });
  }
  if (!isValidPluginId(String(envelope.pluginId || ''))) {
    issues.push({
      severity: 'error',
      code: 'INVALID_PLUGIN_ID',
      message: `Invalid pluginId '${envelope.pluginId}'.`,
    });
  }
  if (targetPluginId && envelope.pluginId !== targetPluginId) {
    issues.push({
      severity: 'error',
      code: 'PLUGIN_ID_MISMATCH',
      message: `Backup belongs to '${envelope.pluginId}', not '${targetPluginId}'.`,
    });
  }

  const st = envelope.instanceState;
  if (!st || typeof st !== 'object') {
    issues.push({
      severity: 'error',
      code: 'MISSING_INSTANCE_STATE',
      message: 'Backup missing instanceState object.',
    });
    return {
      valid: false,
      pluginId: envelope.pluginId || '',
      schemaVersion: Number(envelope.dataSchemaVersion || 0),
      incomingRecordCount: 0,
      incomingBytes: rawBytes,
      collectionCounts: {},
      issues,
    };
  }

  if (st.pluginId !== envelope.pluginId) {
    issues.push({
      severity: 'error',
      code: 'NAMESPACE_MISMATCH',
      message: `instanceState.pluginId ('${st.pluginId}') does not match envelope '${envelope.pluginId}'.`,
    });
  }
  const envVer = Number(envelope.dataSchemaVersion ?? 1);
  const stVer = Number(st.dataSchemaVersion ?? 1);
  if (envVer <= 0 || stVer <= 0) {
    issues.push({
      severity: 'error',
      code: 'INVALID_SCHEMA_VERSION',
      message: 'Storage schemaVersion must be >= 1.',
    });
  }

  const seenIdemp = new Set<string>();
  const sanitizedCollections: Record<string, PluginRecordItem[]> = {};
  let totalRecordCount = 0;

  for (const [colName, items] of Object.entries(st.records ?? {})) {
    if (!isValidVarKey(colName)) {
      issues.push({
        severity: 'error',
        code: 'INVALID_COLLECTION_NAME',
        message: `Collection name '${colName}' is invalid.`,
      });
    }
    if (!Array.isArray(items)) continue;
    if (items.length > quotas.maxRecordsPerCollection) {
      issues.push({
        severity: 'error',
        code: 'COLLECTION_QUOTA_EXCEEDED',
        message: `Collection '${colName}' exceeds ${quotas.maxRecordsPerCollection} record limit.`,
      });
    }
    const cleanedList: PluginRecordItem[] = [];
    for (const item of items) {
      totalRecordCount++;
      if (item.pluginId !== envelope.pluginId) {
        issues.push({
          severity: 'error',
          code: 'CROSS_PLUGIN_RECORD',
          message: `Record '${item.id}' belongs to '${item.pluginId}'.`,
        });
      }
      const idLower = String(item.id || '').toLowerCase();
      if (HOST_FORBIDDEN_ID_PREFIXES.some((p) => idLower.startsWith(p))) {
        issues.push({
          severity: 'error',
          code: 'HOST_ID_PROHIBITED',
          message: `Record ID '${item.id}' mimics reserved host identifier.`,
        });
      }
      const idempKey = String(item.idempotencyKey || '');
      const scopedIdemp = `${colName}:${idempKey}`;
      if (!idempKey.trim() || seenIdemp.has(scopedIdemp)) {
        issues.push({
          severity: 'error',
          code: 'DUPLICATE_IDEMPOTENCY_KEY',
          message: `Duplicate or missing idempotency key '${idempKey}' in '${colName}'.`,
        });
      }
      seenIdemp.add(scopedIdemp);

      if (Number.isNaN(Date.parse(item.createdAt)) || Number.isNaN(Date.parse(item.updatedAt))) {
        issues.push({
          severity: 'error',
          code: 'INVALID_TIMESTAMP',
          message: `Record '${item.id}' has non-ISO-8601 UTC timestamp.`,
        });
      }

      const cleanFields: Record<string, string> = {};
      for (const [k, v] of Object.entries(item.fields ?? {})) {
        const strVal = String(v ?? '');
        if (Array.from(strVal).length > quotas.maxPayloadStringChars) {
          issues.push({
            severity: 'error',
            code: 'FIELD_STRING_TOO_LARGE',
            message: `Field '${k}' on '${item.id}' exceeds payload string limit.`,
          });
        }
        cleanFields[k] = sanitizeUserText(strVal, quotas.maxPayloadStringChars);
      }
      cleanedList.push({
        ...item,
        fields: cleanFields,
        summary: sanitizeUserText(String(item.summary || ''), quotas.maxPayloadStringChars, false),
      });
    }
    sanitizedCollections[colName] = cleanedList;
  }

  if (totalRecordCount > quotas.maxRecordsPerCollection) {
    issues.push({
      severity: 'error',
      code: 'RECORD_QUOTA_EXCEEDED',
      message: `Total imported records (${totalRecordCount}) exceed host ceiling (${quotas.maxRecordsPerCollection}).`,
    });
  }

  const cleanedValues: Record<string, string> = {};
  for (const [k, v] of Object.entries(st.values ?? {})) {
    const strVal = String(v ?? '');
    if (Array.from(strVal).length > quotas.maxPayloadStringChars) {
      issues.push({
        severity: 'error',
        code: 'VALUE_STRING_TOO_LARGE',
        message: `State value '${k}' exceeds payload string limit.`,
      });
    }
    cleanedValues[k] = sanitizeUserText(strVal, quotas.maxPayloadStringChars);
  }

  const normalizedState: PluginInstanceState = {
    pluginId: st.pluginId,
    installationId: st.installationId || '',
    dataSchemaVersion: stVer,
    packageFingerprint: st.packageFingerprint || '',
    migrationVersion: st.migrationVersion ?? stVer,
    displayName: st.displayName || '',
    values: cleanedValues,
    records: sanitizedCollections,
    processedCorrelationIds: Array.isArray(st.processedCorrelationIds)
      ? st.processedCorrelationIds
      : [],
    updatedAtEpochMs: Number(st.updatedAtEpochMs ?? Date.now()),
    activeRouteId: st.activeRouteId,
    routeStack: Array.isArray(st.routeStack) ? st.routeStack : [],
    routeArgs: st.routeArgs ?? {},
  };

  const encodedBytes = new TextEncoder().encode(JSON.stringify(normalizedState)).byteLength;
  if (encodedBytes > quotas.maxInstanceStateBytes) {
    issues.push({
      severity: 'error',
      code: 'STORAGE_QUOTA_EXCEEDED',
      message: `Sanitized state (${encodedBytes} bytes) exceeds host quota (${quotas.maxInstanceStateBytes} bytes).`,
    });
  }

  const collectionCounts: Record<string, number> = {};
  for (const [col, list] of Object.entries(sanitizedCollections)) {
    collectionCounts[col] = list.length;
  }

  const valid = !issues.some((i) => i.severity === 'error');
  return {
    valid,
    pluginId: envelope.pluginId,
    schemaVersion: Math.max(envVer, stVer),
    incomingRecordCount: totalRecordCount,
    incomingBytes: encodedBytes,
    collectionCounts,
    issues,
    parsedState: valid ? normalizedState : undefined,
  };
}

/**
 * Strictly isolated plugin storage under cairn_plugins_v1::
 * Mirrors native IsolatedPluginStore + PluginLifecycleManager.
 * Never touches host AppState, STORAGE_VERSION = 25 vault, PIN credentials, or alarms.
 */
export class IsolatedPluginStore {
  private readonly driver: PluginStorageDriver;
  private readonly ns: string;

  constructor(
    driver: PluginStorageDriver = createBrowserPluginStorageDriver(),
    namespace: string = PLUGIN_STORAGE_NAMESPACE
  ) {
    this.driver = driver;
    this.ns = namespace;
  }

  private registryKey(): string {
    return `${this.ns}::registry`;
  }

  private packageSlotKey(pluginId: string, version: string, versionCode: number): string {
    return `${this.ns}::pkg::${sanitizeKeySegment(pluginId)}::${sanitizeKeySegment(
      `${version}_${versionCode}`
    )}`;
  }

  private packagePrefix(pluginId: string): string {
    return `${this.ns}::pkg::${sanitizeKeySegment(pluginId)}::`;
  }

  private instanceStateKey(pluginId: string, installationId: string): string {
    return `${this.ns}::state::${sanitizeKeySegment(pluginId)}__${sanitizeKeySegment(
      installationId
    )}`;
  }

  private statePrefixAll(): string {
    return `${this.ns}::state::`;
  }

  private statePrefix(pluginId: string): string {
    return `${this.ns}::state::${sanitizeKeySegment(pluginId)}__`;
  }

  private rollbackKey(pluginId: string): string {
    return `${this.ns}::snapshot::${sanitizeKeySegment(pluginId)}__rollback`;
  }

  private retainedKey(pluginId: string, installationId: string, schemaVersion: number): string {
    return `${this.ns}::retained::${sanitizeKeySegment(pluginId)}__${sanitizeKeySegment(
      installationId
    )}__v${schemaVersion}`;
  }

  private retainedPrefix(): string {
    return `${this.ns}::retained::`;
  }

  private draftKey(draftId: string): string {
    return `${this.ns}::draft::${sanitizeKeySegment(draftId)}`;
  }

  private draftPrefix(): string {
    return `${this.ns}::draft::`;
  }

  loadRegistrySafe(): PluginRegistryEnvelope {
    const raw = this.driver.getItem(this.registryKey());
    if (!raw) return { schemaVersion: 1, plugins: [] };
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

  private loadPackageEntriesFromSlot(
    pluginId: string,
    version: string,
    versionCode: number
  ): Record<string, Uint8Array> | null {
    const rawSlot = this.driver.getItem(this.packageSlotKey(pluginId, version, versionCode));
    if (!rawSlot) return null;
    try {
      const parsed = JSON.parse(rawSlot) as StoredSlotEnvelope;
      const entries: Record<string, Uint8Array> = {};
      for (const [k, b64] of Object.entries(parsed.entriesBase64 || {})) {
        entries[k] = base64ToBytes(b64);
      }
      return entries;
    } catch {
      return null;
    }
  }

  stageAndValidatePackage(
    entries: Record<string, Uint8Array>,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    nowEpochMs: number = Date.now()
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
    const versionChanged =
      Boolean(existing) &&
      (existing!.activeVersion !== manifest.version ||
        existing!.activeVersionCode !== manifest.versionCode);

    const stagedRecord: InstalledPluginRecord = {
      pluginId: manifest.pluginId,
      installationId: existing?.installationId || `inst_${manifest.pluginId}_${nowEpochMs}`,
      displayName: manifest.displayName,
      description: manifest.description,
      activeVersion: manifest.version,
      activeVersionCode: manifest.versionCode,
      tier: manifest.tier ?? 1,
      previousVersion: versionChanged ? existing!.activeVersion : existing?.previousVersion,
      previousVersionCode: versionChanged
        ? existing!.activeVersionCode
        : existing?.previousVersionCode,
      lifecycleState: existing ? existing.lifecycleState : 'staged',
      provenance: manifest.provenance,
      signatureStatus: manifest.signatureStatus,
      targetSlots: manifest.targetSlots,
      approvedCapabilities: existing ? existing.approvedCapabilities : [],
      manifestSha256: report.manifestSha256,
      dataSchemaVersion: manifest.dataSchemaVersion,
      installedAtEpochMs: existing?.installedAtEpochMs ?? nowEpochMs,
      updatedAtEpochMs: nowEpochMs,
      lastError: undefined,
      failureCount: existing?.failureCount ?? 0,
    };

    const nextPlugins = [
      ...registry.plugins.filter((p) => p.pluginId !== manifest.pluginId),
      stagedRecord,
    ];
    this.saveRegistry({ schemaVersion: 1, plugins: nextPlugins });
    return { record: stagedRecord, report };
  }

  importZipIntoStore(
    zipBytes: Uint8Array,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    nowEpochMs: number = Date.now()
  ): { record: InstalledPluginRecord | null; report: PluginValidationReport } {
    try {
      const entries = readPluginZipSync(zipBytes, hostProfile);
      return this.stageAndValidatePackage(entries, hostProfile, nowEpochMs);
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
              message:
                err instanceof Error ? err.message : 'Malformed or unsafe .bloomplugin ZIP',
            },
          ],
          isDevelopmentWarningRequired: true,
          dataEffectSummary: '',
        },
      };
    }
  }

  saveRollbackSnapshot(snapshot: PluginRollbackSnapshot): void {
    this.driver.setItem(this.rollbackKey(snapshot.pluginId), JSON.stringify(snapshot));
  }

  loadRollbackSnapshot(pluginId: string): PluginRollbackSnapshot | null {
    if (!isValidPluginId(pluginId)) return null;
    const raw = this.driver.getItem(this.rollbackKey(pluginId));
    if (!raw) return null;
    try {
      return JSON.parse(raw) as PluginRollbackSnapshot;
    } catch {
      return null;
    }
  }

  listRetainedNewerData(pluginId?: string): PluginInstanceState[] {
    const out: PluginInstanceState[] = [];
    for (const key of this.driver.listKeys(this.retainedPrefix())) {
      const raw = this.driver.getItem(key);
      if (!raw) continue;
      try {
        const parsed = JSON.parse(raw) as PluginInstanceState;
        if (!pluginId || parsed.pluginId === pluginId) out.push(parsed);
      } catch {
        // ignore invalid retained entry
      }
    }
    return out;
  }

  activateStagedPlugin(
    pluginId: string,
    expectedManifestSha256: string,
    approvedCapabilities: string[],
    enableImmediately: boolean = true,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    nowEpochMs: number = Date.now()
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const existing = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!existing) {
      return { ok: false, error: `Plugin '${pluginId}' is not staged.` };
    }
    if (existing.manifestSha256 !== expectedManifestSha256) {
      return {
        ok: false,
        error: 'Manifest digest changed since preview. Re-validate before enabling.',
      };
    }

    const entries = this.loadPackageEntriesFromSlot(
      existing.pluginId,
      existing.activeVersion,
      existing.activeVersionCode
    );
    if (!entries) {
      return {
        ok: false,
        error: `Staged package files missing for ${pluginId} v${existing.activeVersion}.`,
      };
    }
    const report = validatePluginEntries(entries, hostProfile);
    if (!report.valid || !report.manifest || !report.document) {
      return {
        ok: false,
        error: report.issues.find((i) => i.severity === 'error')?.message || 'Staged validation failed.',
      };
    }

    const manifest = report.manifest;
    const doc = report.document;
    const rejectedCap = approvedCapabilities.find(
      (c) => filterSafeGrantSet(manifest, [c]).length === 0
    );
    if (rejectedCap) {
      return { ok: false, error: `Capability rejected or denied by host policy: ${rejectedCap}` };
    }
    const filteredCaps = filterSafeGrantSet(manifest, approvedCapabilities);

    const instId = existing.installationId || `inst_${pluginId}_${nowEpochMs}`;
    const currentState = this.loadInstanceState(pluginId, instId);

    // Downgrade safety check (S5): block downgrade rather than destroying newer data
    if (
      manifest.dataSchemaVersion < currentState.dataSchemaVersion ||
      (existing.previousVersionCode !== undefined &&
        manifest.versionCode < existing.previousVersionCode &&
        manifest.dataSchemaVersion < (existing.dataSchemaVersion ?? 1))
    ) {
      this.driver.setItem(
        this.retainedKey(pluginId, instId, currentState.dataSchemaVersion),
        JSON.stringify({ ...currentState, updatedAtEpochMs: nowEpochMs })
      );
      return {
        ok: false,
        error: `BLOCKED: Downgrade from dataSchemaVersion ${currentState.dataSchemaVersion} to ${manifest.dataSchemaVersion} is blocked; newer plugin data retained safely.`,
      };
    }

    // Capture rollback snapshot when upgrading / overwriting an existing active plugin
    if (existing.previousVersion) {
      const prevVer = existing.previousVersion;
      const prevCode = existing.previousVersionCode ?? existing.activeVersionCode;
      const prevEntries = this.loadPackageEntriesFromSlot(pluginId, prevVer, prevCode);
      const prevReport = prevEntries ? validatePluginEntries(prevEntries, hostProfile) : null;
      this.saveRollbackSnapshot({
        pluginId,
        previousVersion: prevVer,
        previousVersionCode: prevCode,
        previousManifestSha256: prevReport?.manifestSha256 || existing.manifestSha256,
        previousApprovedCapabilities: existing.approvedCapabilities,
        previousDataSchemaVersion:
          prevReport?.manifest?.dataSchemaVersion ?? existing.dataSchemaVersion ?? 1,
        previousInstanceState: currentState,
        capturedAtEpochMs: nowEpochMs,
      });
    }

    const validRouteIds = new Set((doc.routes ?? []).map((r) => r.routeId));
    const initialActiveRouteId =
      validRouteIds.size > 0
        ? currentState.activeRouteId && validRouteIds.has(currentState.activeRouteId)
          ? currentState.activeRouteId
          : doc.routes![0].routeId
        : 'main';
    const initialRouteStack =
      validRouteIds.size > 0
        ? (currentState.routeStack ?? []).filter((r) => validRouteIds.has(r))
        : [];

    const hasPriorData =
      Object.keys(currentState.records).length > 0 ||
      Object.keys(currentState.values).length > 0;

    let migratedState: PluginInstanceState;
    if (hasPriorData && manifest.dataSchemaVersion > currentState.dataSchemaVersion) {
      const expectedTag = `${currentState.dataSchemaVersion}->${manifest.dataSchemaVersion}`;
      const altTag = `v${currentState.dataSchemaVersion}_to_v${manifest.dataSchemaVersion}`;
      if (!manifest.migrations.some((m) => m === expectedTag || m === altTag)) {
        return {
          ok: false,
          error: `BLOCKED: Missing declared forward migration (${expectedTag}) in manifest.`,
        };
      }
      const migratedRecords: Record<string, PluginRecordItem[]> = {};
      for (const [col, list] of Object.entries(currentState.records)) {
        migratedRecords[col] = list.map((item) => ({
          ...item,
          schemaVersion: manifest.dataSchemaVersion,
        }));
      }
      migratedState = {
        ...currentState,
        dataSchemaVersion: manifest.dataSchemaVersion,
        migrationVersion: manifest.dataSchemaVersion,
        packageFingerprint: report.manifestSha256,
        displayName: manifest.displayName,
        records: migratedRecords,
        activeRouteId: initialActiveRouteId,
        routeStack: initialRouteStack,
        updatedAtEpochMs: nowEpochMs,
      };
    } else {
      migratedState = {
        ...currentState,
        dataSchemaVersion: hasPriorData ? currentState.dataSchemaVersion : manifest.dataSchemaVersion,
        migrationVersion: hasPriorData
          ? currentState.migrationVersion ?? currentState.dataSchemaVersion
          : manifest.dataSchemaVersion,
        packageFingerprint: report.manifestSha256,
        displayName: manifest.displayName,
        activeRouteId: initialActiveRouteId,
        routeStack: initialRouteStack,
        updatedAtEpochMs: nowEpochMs,
      };
    }

    // S5 Smoke Test before enabling!
    if (
      !manifest.targetSlots.some((slot) =>
        (hostProfile.availableSlots as string[]).includes(slot)
      )
    ) {
      return {
        ok: false,
        error: 'SMOKE_TEST_FAILED: Plugin targetSlots does not target any host-approved slot.',
      };
    }
    const smoke = renderPluginDocument(
      manifest,
      doc,
      migratedState,
      new Set(filteredCaps),
      hostProfile
    );
    if (!smoke.ok) {
      return {
        ok: false,
        error: `SMOKE_TEST_FAILED: ${smoke.errorMessage || 'render returned error'}`,
      };
    }

    const saved = this.saveInstanceState(migratedState, hostProfile, manifest.tier ?? 1);
    if (!saved.ok) {
      return { ok: false, error: saved.error };
    }

    const updated: InstalledPluginRecord = {
      ...existing,
      displayName: manifest.displayName,
      description: manifest.description,
      activeVersion: manifest.version,
      activeVersionCode: manifest.versionCode,
      tier: manifest.tier ?? 1,
      approvedCapabilities: filteredCaps,
      manifestSha256: report.manifestSha256,
      dataSchemaVersion: manifest.dataSchemaVersion,
      lifecycleState: enableImmediately ? 'enabled' : 'disabled',
      updatedAtEpochMs: nowEpochMs,
      lastError: undefined,
      failureCount: 0,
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
    const rawSlot = this.driver.getItem(
      this.packageSlotKey(rec.pluginId, rec.activeVersion, rec.activeVersionCode)
    );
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

  recordExecutionFailure(
    pluginId: string,
    reason: string,
    threshold: number = 3,
    nowEpochMs: number = Date.now()
  ): InstalledPluginRecord | null {
    const registry = this.loadRegistrySafe();
    const current = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!current) return null;
    const nextCount = (current.failureCount || 0) + 1;
    const shouldQuarantine = nextCount >= threshold;
    const updated: InstalledPluginRecord = {
      ...current,
      failureCount: nextCount,
      lifecycleState: shouldQuarantine ? 'quarantined' : current.lifecycleState,
      lastError: shouldQuarantine
        ? `Auto-quarantined after ${nextCount} consecutive failure(s): ${reason}`
        : reason,
      updatedAtEpochMs: nowEpochMs,
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), updated],
    });
    return updated;
  }

  recoverQuarantinedToDisabled(
    pluginId: string,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    nowEpochMs: number = Date.now()
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) return { ok: false, error: `Plugin not found: ${pluginId}` };
    if (rec.lifecycleState !== 'quarantined') {
      return { ok: false, error: `Plugin '${pluginId}' is not in QUARANTINED state.` };
    }
    const rawEntries = this.loadPackageEntriesFromSlot(
      rec.pluginId,
      rec.activeVersion,
      rec.activeVersionCode
    );
    if (!rawEntries) {
      return { ok: false, error: 'Package payload missing on device.' };
    }
    const report = validatePluginEntries(rawEntries, hostProfile);
    if (!report.valid || !report.manifest || !report.document || report.manifestSha256 !== rec.manifestSha256) {
      return { ok: false, error: 'Package failed integrity check during quarantine recovery.' };
    }
    const inst = this.loadInstanceState(rec.pluginId, rec.installationId);
    const smoke = renderPluginDocument(
      report.manifest,
      report.document,
      inst,
      new Set(rec.approvedCapabilities),
      hostProfile
    );
    if (!smoke.ok) {
      return {
        ok: false,
        error: smoke.errorMessage || 'Smoke test failed during quarantine recovery.',
      };
    }
    const recovered: InstalledPluginRecord = {
      ...rec,
      lifecycleState: 'disabled',
      failureCount: 0,
      lastError: 'Re-validated cleanly; ready in disabled state pending manual enable.',
      updatedAtEpochMs: nowEpochMs,
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), recovered],
    });
    return { ok: true, record: recovered };
  }

  setPluginEnabled(
    pluginId: string,
    enabled: boolean,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) return { ok: false, error: 'Plugin not found.' };
    const desiredState: PluginLifecycleState = enabled ? 'enabled' : 'disabled';
    if (!canTransitionLifecycleState(rec.lifecycleState, desiredState)) {
      return {
        ok: false,
        error: `Quarantined or removed plugin cannot be transitioned directly to '${desiredState}'.`,
      };
    }
    if (enabled) {
      const check = this.loadActivePackage(pluginId, hostProfile);
      if (!check.ok) return { ok: false, error: check.error };
    }
    const updated: InstalledPluginRecord = {
      ...rec,
      lifecycleState: desiredState,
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
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    nowEpochMs: number = Date.now()
  ): { ok: true; record: InstalledPluginRecord } | { ok: false; error: string } {
    const registry = this.loadRegistrySafe();
    const rec = registry.plugins.find((p) => p.pluginId === pluginId);
    if (!rec) return { ok: false, error: 'Plugin not found.' };
    const snapshot = this.loadRollbackSnapshot(pluginId);
    const prevVer = rec.previousVersion ?? snapshot?.previousVersion;
    const prevCode = rec.previousVersionCode ?? snapshot?.previousVersionCode;
    if (!prevVer || prevCode === undefined) {
      return { ok: false, error: 'No previous version snapshot available to roll back.' };
    }
    const prevEntries = this.loadPackageEntriesFromSlot(pluginId, prevVer, prevCode);
    if (!prevEntries) {
      return { ok: false, error: 'Previous version package slot not found.' };
    }
    const report = validatePluginEntries(prevEntries, hostProfile);
    if (!report.valid || !report.manifest) {
      return { ok: false, error: report.issues[0]?.message || 'Previous version failed validation.' };
    }
    if (snapshot) {
      const restoredSave = this.saveInstanceState(
        { ...snapshot.previousInstanceState, updatedAtEpochMs: nowEpochMs },
        hostProfile,
        report.manifest.tier ?? 1
      );
      if (!restoredSave.ok) return restoredSave;
    }

    const rolledBack: InstalledPluginRecord = {
      ...rec,
      displayName: report.manifest.displayName,
      description: report.manifest.description,
      activeVersion: report.manifest.version,
      activeVersionCode: report.manifest.versionCode,
      tier: report.manifest.tier ?? 1,
      previousVersion: undefined,
      previousVersionCode: undefined,
      manifestSha256: report.manifestSha256,
      dataSchemaVersion: report.manifest.dataSchemaVersion,
      approvedCapabilities: snapshot?.previousApprovedCapabilities ?? rec.approvedCapabilities,
      lifecycleState: 'disabled',
      failureCount: 0,
      lastError: `Rolled back safely to v${report.manifest.version} (disabled pending review)`,
      updatedAtEpochMs: nowEpochMs,
    };
    this.saveRegistry({
      schemaVersion: 1,
      plugins: [...registry.plugins.filter((p) => p.pluginId !== pluginId), rolledBack],
    });
    return { ok: true, record: rolledBack };
  }

  uninstallPlugin(
    pluginId: string,
    policy: UninstallDataPolicy,
    nowEpochMs: number = Date.now()
  ): void {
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
      this.driver.removeItem(this.rollbackKey(pluginId));
    } else if (rec) {
      const cur = this.loadInstanceState(pluginId, rec.installationId);
      this.saveInstanceState(
        {
          ...cur,
          displayName: cur.displayName || rec.displayName,
          packageFingerprint: cur.packageFingerprint || rec.manifestSha256,
          dataSchemaVersion: Math.max(cur.dataSchemaVersion, rec.dataSchemaVersion ?? 1),
          updatedAtEpochMs: nowEpochMs,
        },
        createHostCompatibilityProfile(),
        rec.tier ?? 1
      );
    }
    this.saveRegistry({
      schemaVersion: 1,
      plugins: registry.plugins.filter((p) => p.pluginId !== pluginId),
    });
  }

  scanOrphanedData(): OrphanedPluginDataSummary[] {
    const activeKeys = new Set(
      this.loadRegistrySafe().plugins.map((p) => `${p.pluginId}::${p.installationId}`)
    );
    const summaries: OrphanedPluginDataSummary[] = [];
    for (const key of this.driver.listKeys(this.statePrefixAll())) {
      const raw = this.driver.getItem(key);
      if (!raw) continue;
      try {
        const st = JSON.parse(raw) as PluginInstanceState;
        if (!st?.pluginId || !st?.installationId) continue;
        if (activeKeys.has(`${st.pluginId}::${st.installationId}`)) continue;
        const recordCount = Object.values(st.records ?? {}).reduce(
          (sum, arr) => sum + (Array.isArray(arr) ? arr.length : 0),
          0
        );
        summaries.push({
          pluginId: st.pluginId,
          displayName: st.displayName || st.pluginId,
          installationId: st.installationId,
          packageFingerprint: st.packageFingerprint || '',
          dataSchemaVersion: Number(st.dataSchemaVersion ?? 1),
          migrationVersion: Number(st.migrationVersion ?? st.dataSchemaVersion ?? 1),
          recordCount,
          byteSize: new TextEncoder().encode(raw).byteLength,
          updatedAtEpochMs: Number(st.updatedAtEpochMs ?? 0),
          stateKey: key,
        });
      } catch {
        // ignore corrupt state entry
      }
    }
    return summaries.sort((a, b) => b.updatedAtEpochMs - a.updatedAtEpochMs);
  }

  deleteOrphanedData(
    pluginId: string,
    installationId: string,
    confirmed: boolean
  ): { ok: true } | { ok: false; error: string } {
    if (!confirmed) {
      return {
        ok: false,
        error: 'Explicit confirmation is required before deleting orphaned plugin data.',
      };
    }
    if (!isValidPluginId(pluginId)) {
      return { ok: false, error: `Invalid pluginId: ${pluginId}` };
    }
    const active = this.loadRegistrySafe().plugins.some(
      (p) => p.pluginId === pluginId && p.installationId === installationId
    );
    if (active) {
      return {
        ok: false,
        error: 'Data belongs to an active installed plugin; uninstall first.',
      };
    }
    this.driver.removeItem(this.instanceStateKey(pluginId, installationId));
    return { ok: true };
  }

  previewRelinkOrphanedData(params: {
    pluginId: string;
    oldInstallationId: string;
    candidateManifest: PluginManifest;
    candidateManifestSha256: string;
    previousApprovedCapabilities?: string[];
  }): { ok: true; report: RelinkValidationReport } | { ok: false; error: string } {
    const orphan = this.scanOrphanedData().find(
      (o) => o.pluginId === params.pluginId && o.installationId === params.oldInstallationId
    );
    if (!orphan) {
      return {
        ok: false,
        error: `Orphaned state not found for ${params.pluginId} (${params.oldInstallationId}).`,
      };
    }
    return {
      ok: true,
      report: validateRelinkCandidate({
        orphan,
        candidateManifest: params.candidateManifest,
        candidateManifestSha256: params.candidateManifestSha256,
        previousApprovedCapabilities: params.previousApprovedCapabilities,
      }),
    };
  }

  confirmAndRelinkOrphanedData(params: {
    pluginId: string;
    oldInstallationId: string;
    targetInstallationId: string;
    candidateManifest: PluginManifest;
    candidateManifestSha256: string;
    previousApprovedCapabilities?: string[];
    userConfirmed: boolean;
    nowEpochMs?: number;
  }): { ok: true; report: RelinkValidationReport } | { ok: false; error: string } {
    if (!params.userConfirmed) {
      return { ok: false, error: 'Explicit user confirmation required to re-link orphaned data.' };
    }
    const preview = this.previewRelinkOrphanedData(params);
    if (!preview.ok) return preview;
    if (!preview.report.allowed) {
      return {
        ok: false,
        error: preview.report.blockReason || 'Re-link blocked by validation policy.',
      };
    }
    const oldState = this.loadInstanceState(params.pluginId, params.oldInstallationId);
    const nextSchema = params.candidateManifest.dataSchemaVersion;
    const migratedRecords: Record<string, PluginRecordItem[]> = {};
    for (const [col, list] of Object.entries(oldState.records)) {
      migratedRecords[col] =
        nextSchema > oldState.dataSchemaVersion
          ? list.map((item) => ({ ...item, schemaVersion: nextSchema }))
          : list;
    }
    const migratedState: PluginInstanceState = {
      ...oldState,
      installationId: params.targetInstallationId,
      dataSchemaVersion: nextSchema,
      migrationVersion: nextSchema,
      packageFingerprint: params.candidateManifestSha256,
      displayName: params.candidateManifest.displayName,
      records: migratedRecords,
      updatedAtEpochMs: params.nowEpochMs ?? Date.now(),
    };
    const saved = this.saveInstanceState(
      migratedState,
      createHostCompatibilityProfile(),
      params.candidateManifest.tier ?? 1
    );
    if (!saved.ok) return saved;
    if (params.oldInstallationId !== params.targetInstallationId) {
      this.driver.removeItem(this.instanceStateKey(params.pluginId, params.oldInstallationId));
    }
    return { ok: true, report: preview.report };
  }

  loadInstanceState(pluginId: string, installationId: string): PluginInstanceState {
    const raw = this.driver.getItem(this.instanceStateKey(pluginId, installationId));
    if (!raw) {
      return {
        pluginId,
        installationId,
        dataSchemaVersion: 1,
        packageFingerprint: '',
        migrationVersion: 1,
        displayName: '',
        values: {},
        records: {},
        processedCorrelationIds: [],
        updatedAtEpochMs: Date.now(),
        activeRouteId: 'main',
        routeStack: [],
        routeArgs: {},
      };
    }
    try {
      const parsed = JSON.parse(raw) as Partial<PluginInstanceState>;
      return {
        pluginId: parsed.pluginId || pluginId,
        installationId: parsed.installationId || installationId,
        dataSchemaVersion: Number(parsed.dataSchemaVersion ?? 1),
        packageFingerprint: parsed.packageFingerprint ?? '',
        migrationVersion: Number(parsed.migrationVersion ?? parsed.dataSchemaVersion ?? 1),
        displayName: parsed.displayName ?? '',
        values: parsed.values && typeof parsed.values === 'object' ? parsed.values : {},
        records: parsed.records && typeof parsed.records === 'object' ? parsed.records : {},
        processedCorrelationIds: Array.isArray(parsed.processedCorrelationIds)
          ? parsed.processedCorrelationIds
          : [],
        updatedAtEpochMs: Number(parsed.updatedAtEpochMs ?? Date.now()),
        activeRouteId: parsed.activeRouteId ?? 'main',
        routeStack: Array.isArray(parsed.routeStack) ? parsed.routeStack : [],
        routeArgs: parsed.routeArgs && typeof parsed.routeArgs === 'object' ? parsed.routeArgs : {},
      };
    } catch {
      return {
        pluginId,
        installationId,
        dataSchemaVersion: 1,
        packageFingerprint: '',
        migrationVersion: 1,
        displayName: '',
        values: {},
        records: {},
        processedCorrelationIds: [],
        updatedAtEpochMs: Date.now(),
        activeRouteId: 'main',
        routeStack: [],
        routeArgs: {},
      };
    }
  }

  saveInstanceState(
    nextState: PluginInstanceState,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    tierOverride?: number
  ): { ok: true } | { ok: false; error: string } {
    const effectiveTier =
      tierOverride ??
      this.loadRegistrySafe().plugins.find((p) => p.pluginId === nextState.pluginId)?.tier ??
      1;
    const quotas = quotasForTier(effectiveTier, hostProfile.quotas);
    const totalRecords = Object.values(nextState.records ?? {}).reduce(
      (sum, arr) => sum + (Array.isArray(arr) ? arr.length : 0),
      0
    );
    if (totalRecords > quotas.maxRecordsPerCollection) {
      return {
        ok: false,
        error: `Plugin record limit exceeded (${totalRecords} > ${quotas.maxRecordsPerCollection}).`,
      };
    }
    const encoded = JSON.stringify(nextState);
    const byteLength = new TextEncoder().encode(encoded).byteLength;
    if (byteLength > quotas.maxInstanceStateBytes) {
      return {
        ok: false,
        error: `Plugin isolated storage quota exceeded (${byteLength} > ${quotas.maxInstanceStateBytes} bytes).`,
      };
    }
    this.driver.setItem(
      this.instanceStateKey(nextState.pluginId, nextState.installationId),
      encoded
    );
    return { ok: true };
  }

  exportPluginDataOnly(
    pluginId: string,
    nowEpochMs: number = Date.now(),
    installationIdOverride?: string
  ): { ok: true; json: string } | { ok: false; error: string } {
    const rec = this.loadRegistrySafe().plugins.find((p) => p.pluginId === pluginId);
    if (rec && (!installationIdOverride || installationIdOverride === rec.installationId)) {
      const inst = this.loadInstanceState(rec.pluginId, rec.installationId);
      const envelope: PluginDataBackupEnvelope = {
        format: 'cairn_plugin_data_v1',
        pluginId: rec.pluginId,
        displayName: rec.displayName,
        installationId: rec.installationId,
        activeVersion: rec.activeVersion,
        packageFingerprint: rec.manifestSha256,
        dataSchemaVersion: rec.dataSchemaVersion ?? 1,
        migrationVersion: inst.migrationVersion ?? 1,
        exportedAtEpochMs: nowEpochMs,
        instanceState: inst,
      };
      return { ok: true, json: JSON.stringify(envelope, null, 2) };
    }

    const orphan = this.scanOrphanedData().find(
      (o) => o.pluginId === pluginId && (!installationIdOverride || o.installationId === installationIdOverride)
    );
    if (!orphan) {
      return { ok: false, error: `Plugin data not found for '${pluginId}'.` };
    }
    const state = this.loadInstanceState(orphan.pluginId, orphan.installationId);
    const envelope: PluginDataBackupEnvelope = {
      format: 'cairn_plugin_data_v1',
      pluginId: orphan.pluginId,
      displayName: orphan.displayName,
      installationId: orphan.installationId,
      activeVersion: 'uninstalled',
      packageFingerprint: orphan.packageFingerprint,
      dataSchemaVersion: orphan.dataSchemaVersion,
      migrationVersion: orphan.migrationVersion,
      exportedAtEpochMs: nowEpochMs,
      instanceState: state,
    };
    return { ok: true, json: JSON.stringify(envelope, null, 2) };
  }

  stageDataImportPreview(
    rawJson: string,
    targetPluginId?: string | null,
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
    tier: number = 1
  ): StagedDataImportPreview {
    return validateAndStageDataImport(rawJson, targetPluginId, hostProfile, tier);
  }

  commitStagedDataImport(
    preview: StagedDataImportPreview,
    userConfirmed: boolean,
    nowEpochMs: number = Date.now(),
    hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
  ): { ok: true; pluginId: string } | { ok: false; error: string } {
    if (!userConfirmed) {
      return {
        ok: false,
        error: 'User confirmation is required before committing staged data import.',
      };
    }
    if (!preview.valid || !preview.parsedState) {
      return {
        ok: false,
        error:
          preview.issues.find((i) => i.severity === 'error')?.message ||
          'Invalid staged plugin import.',
      };
    }
    const rec = this.loadRegistrySafe().plugins.find((p) => p.pluginId === preview.pluginId);
    if (!rec) {
      return {
        ok: false,
        error: `Install '${preview.pluginId}' first before restoring its plugin-only data.`,
      };
    }
    if (preview.schemaVersion > (rec.dataSchemaVersion ?? 1)) {
      return {
        ok: false,
        error: `Backup schema v${preview.schemaVersion} is newer than installed plugin schema v${
          rec.dataSchemaVersion ?? 1
        }.`,
      };
    }
    const prior = this.loadInstanceState(rec.pluginId, rec.installationId);
    const bound: PluginInstanceState = {
      ...preview.parsedState,
      installationId: rec.installationId,
      packageFingerprint: rec.manifestSha256,
      displayName: rec.displayName,
      updatedAtEpochMs: nowEpochMs,
    };
    const saved = this.saveInstanceState(bound, hostProfile, rec.tier ?? 1);
    if (!saved.ok) {
      this.saveInstanceState(prior, hostProfile, rec.tier ?? 1);
      return saved;
    }
    return { ok: true, pluginId: rec.pluginId };
  }

  importPluginDataOnly(
    rawJson: string,
    targetPluginId?: string,
    nowEpochMs: number = Date.now()
  ): { ok: true; pluginId: string } | { ok: false; error: string } {
    const rec = targetPluginId
      ? this.loadRegistrySafe().plugins.find((p) => p.pluginId === targetPluginId)
      : undefined;
    const staged = this.stageDataImportPreview(
      rawJson,
      targetPluginId,
      createHostCompatibilityProfile(),
      rec?.tier ?? 1
    );
    return this.commitStagedDataImport(staged, true, nowEpochMs);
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

  private recoveryKey(): string {
    return `${this.ns}::recovery::active`;
  }

  private historyKey(draftId: string): string {
    return `${this.ns}::history::${sanitizeKeySegment(draftId)}`;
  }

  saveRecoveryDraft(snapshot: EditorRecoverySnapshot): EditorRecoverySnapshot {
    const stamped: EditorRecoverySnapshot = {
      ...snapshot,
      savedAtEpochMs: snapshot.savedAtEpochMs || Date.now(),
    };
    this.driver.setItem(this.recoveryKey(), JSON.stringify(stamped));
    return stamped;
  }

  loadRecoveryDraft(): EditorRecoverySnapshot | null {
    const raw = this.driver.getItem(this.recoveryKey());
    if (!raw) return null;
    try {
      const parsed = JSON.parse(raw) as Partial<EditorRecoverySnapshot>;
      if (!parsed || !parsed.draft || !parsed.draft.document) return null;
      return {
        draft: parsed.draft,
        selectedNodeId: parsed.selectedNodeId ?? null,
        mode: parsed.mode === 'accessible_outline' ? 'accessible_outline' : 'visual_drag_drop',
        savedAtEpochMs: Number(parsed.savedAtEpochMs ?? 0),
      };
    } catch {
      return null;
    }
  }

  clearRecoveryDraft(): void {
    this.driver.removeItem(this.recoveryKey());
  }

  listDraftCheckpoints(draftId: string): DraftHistoryCheckpoint[] {
    const raw = this.driver.getItem(this.historyKey(draftId));
    if (!raw) return [];
    try {
      const parsed = JSON.parse(raw);
      if (!Array.isArray(parsed)) return [];
      return parsed
        .filter(
          (item): item is DraftHistoryCheckpoint =>
            Boolean(item && typeof item.checkpointId === 'string' && item.draft?.document)
        )
        .sort((a, b) => (b.savedAtEpochMs || 0) - (a.savedAtEpochMs || 0));
    } catch {
      return [];
    }
  }

  saveDraftCheckpoint(
    draft: EditorDraftDocument,
    reason: string = 'Manual Snapshot',
    nowEpochMs: number = Date.now(),
    maxEntries: number = 15
  ): DraftHistoryCheckpoint[] {
    const existing = this.listDraftCheckpoints(draft.draftId);
    const snapshotDraft: EditorDraftDocument = JSON.parse(JSON.stringify(draft));
    const latest = existing[0];
    if (latest) {
      const latestDocStr = JSON.stringify({
        displayName: latest.draft.displayName,
        description: latest.draft.description,
        document: latest.draft.document,
        requestedCapabilities: latest.draft.requestedCapabilities,
      });
      const currentDocStr = JSON.stringify({
        displayName: snapshotDraft.displayName,
        description: snapshotDraft.description,
        document: snapshotDraft.document,
        requestedCapabilities: snapshotDraft.requestedCapabilities,
      });
      if (latestDocStr === currentDocStr) {
        return existing;
      }
    }

    const nodeCount = snapshotDraft.document.nodes.length;
    const summary = `${nodeCount} block(s) · ${snapshotDraft.displayName || snapshotDraft.pluginId}`;
    const checkpoint: DraftHistoryCheckpoint = {
      checkpointId: `cp_${nowEpochMs}_${Math.random().toString(36).slice(2, 6)}`,
      draftId: snapshotDraft.draftId,
      pluginId: snapshotDraft.pluginId,
      reason,
      summary,
      savedAtEpochMs: nowEpochMs,
      draft: snapshotDraft,
    };
    const nextList = [checkpoint, ...existing].slice(0, Math.max(1, maxEntries));
    this.driver.setItem(this.historyKey(snapshotDraft.draftId), JSON.stringify(nextList));
    return nextList;
  }

  deleteDraftCheckpoints(draftId: string): void {
    this.driver.removeItem(this.historyKey(draftId));
  }

  loadAppearanceSelection(): {
    themePack: PluginThemePack | null;
    fontPack: PluginFontPack | null;
    motionPack: PluginMotionPack | null;
    reducedMotionEnabled: boolean;
    assignedRingtoneToneId: string | null;
    selectedDialId: string | null;
  } {
    const raw = this.driver.getItem(`${PLUGIN_STORAGE_NAMESPACE}/appearance_selection`);
    if (!raw) {
      return {
        themePack: null,
        fontPack: null,
        motionPack: null,
        reducedMotionEnabled: false,
        assignedRingtoneToneId: null,
        selectedDialId: null,
      };
    }
    try {
      const parsed = JSON.parse(raw);
      return {
        themePack: parsed.themePack ?? null,
        fontPack: parsed.fontPack ?? null,
        motionPack: parsed.motionPack ?? null,
        reducedMotionEnabled: Boolean(parsed.reducedMotionEnabled),
        assignedRingtoneToneId: parsed.assignedRingtoneToneId ?? null,
        selectedDialId: parsed.selectedDialId ?? null,
      };
    } catch {
      return {
        themePack: null,
        fontPack: null,
        motionPack: null,
        reducedMotionEnabled: false,
        assignedRingtoneToneId: null,
        selectedDialId: null,
      };
    }
  }

  saveAppearanceSelection(sel: {
    themePack: PluginThemePack | null;
    fontPack: PluginFontPack | null;
    motionPack: PluginMotionPack | null;
    reducedMotionEnabled?: boolean;
    assignedRingtoneToneId: string | null;
    selectedDialId: string | null;
  }): void {
    this.driver.setItem(
      `${PLUGIN_STORAGE_NAMESPACE}/appearance_selection`,
      JSON.stringify({
        ...sel,
        reducedMotionEnabled: Boolean(sel.reducedMotionEnabled),
      })
    );
  }
}
