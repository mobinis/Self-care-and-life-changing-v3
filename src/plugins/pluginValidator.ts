import {
  ALLOWED_THEME_TOKENS,
  ALLOWED_VALUE_TYPES,
  createHostCompatibilityProfile,
  isExplicitlyDeniedCapability,
  NODE_DEFAULT_CAPABILITIES,
  PLUGIN_NODE_TYPE_LABELS,
  quotasForTier,
  TIER3_CONTRIBUTION_SLOTS,
  type HostCompatibilityProfile,
  type PluginDocument,
  type PluginFieldDef,
  type PluginManifest,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginValidationIssue,
  type PluginValidationReport,
  type PluginValueTypeId,
  type PluginVariableDef,
} from './pluginSchema';
import { validateAppearancePackBundle } from './pluginAppearanceEngine';
import {
  decodeUtf8Strict,
  findDuplicateJsonKey,
  hasBinaryMagicHeader,
  hasForbiddenScriptOrNetworkContent,
  isForbiddenArtifactPath,
  isSafeSvgAsset,
  isValidPluginId,
  isValidVarKey,
  isValidVersion,
  normalizePluginPath,
  sha256Hex,
} from './pluginZip';

const SHA_LINE_RE = /^([a-fA-F0-9]{64}) [ *](.+)$/;
const S2_SCREEN_NODE_TYPES = new Set(['ui.card', 'form.enum', 'form.text', 'ui.button', 'ui.list']);
const S2_WORKFLOW_NODE_TYPES = new Set(['logic.condition', 'write.record', 'ui.card', 'delete.record', 'variable.set', 'confirm.step']);
const S2_THEME_TOKEN_MAP: Record<string, string> = {
  surface: 'surface',
  surfacePrimary: 'surface',
  textPrimary: 'surface',
  surfaceVariant: 'surfaceVariant',
  surfaceSecondary: 'surfaceVariant',
  textSecondary: 'surfaceVariant',
  borderSubtle: 'surfaceVariant',
  primary: 'primary',
  accentFocus: 'primary',
  secondary: 'secondary',
  statusPositive: 'secondary',
  error: 'error',
  statusWarning: 'error',
};

function failReport(
  issues: PluginValidationIssue[],
  manifest?: PluginManifest,
  manifestSha256: string = ''
): PluginValidationReport {
  return {
    valid: false,
    manifest,
    manifestSha256,
    issues,
    isDevelopmentWarningRequired: true,
    dataEffectSummary: '',
  };
}

function stripSingleTopDirectoryIfManifestInside(
  entries: Record<string, Uint8Array>
): Record<string, Uint8Array> {
  if (entries['manifest.json']) return entries;
  const keys = Object.keys(entries);
  const topSegs = new Set(
    keys
      .map((k) => {
        const idx = k.indexOf('/');
        return idx > 0 ? k.slice(0, idx) : null;
      })
      .filter((x): x is string => Boolean(x))
  );
  if (topSegs.size === 1 && keys.every((k) => k.includes('/'))) {
    const prefix = `${Array.from(topSegs)[0]}/`;
    const unwrapped: Record<string, Uint8Array> = {};
    for (const [k, v] of Object.entries(entries)) {
      unwrapped[k.slice(prefix.length)] = v;
    }
    if (unwrapped['manifest.json']) return unwrapped;
  }
  return entries;
}

function validateNormalizedEntryMap(
  rawEntries: Record<string, Uint8Array>,
  hostProfile: HostCompatibilityProfile,
  issues: PluginValidationIssue[]
): Record<string, Uint8Array> | null {
  const rawKeys = Object.keys(rawEntries);
  if (rawKeys.length === 0) {
    issues.push({ severity: 'error', code: 'EMPTY_PACKAGE', message: 'Package contains no files.' });
    return null;
  }
  const transportMaxFiles = Math.max(hostProfile.quotas.maxFileCount, hostProfile.quotas.maxTier2FileCount);
  const transportMaxBytes = Math.max(hostProfile.quotas.maxPackageBytes, hostProfile.quotas.maxTier2PackageBytes);
  if (rawKeys.length > transportMaxFiles) {
    issues.push({
      severity: 'error',
      code: 'TOO_MANY_FILES',
      message: `Package has ${rawKeys.length} files (max ${transportMaxFiles}).`,
    });
    return null;
  }

  const stripped = stripSingleTopDirectoryIfManifestInside(rawEntries);
  const cleanEntries: Record<string, Uint8Array> = {};
  const seenLower = new Set<string>();
  let totalBytes = 0;

  for (const [rawPath, bytes] of Object.entries(stripped)) {
    const norm = normalizePluginPath(rawPath);
    if (!norm) {
      issues.push({
        severity: 'error',
        code: 'PATH_TRAVERSAL',
        message: `Unsafe, non-NFC Unicode, or hidden path rejected: ${rawPath}`,
      });
      return null;
    }
    const lower = norm.toLowerCase();
    if (Object.prototype.hasOwnProperty.call(cleanEntries, norm) || seenLower.has(lower)) {
      issues.push({
        severity: 'error',
        code: 'DUPLICATE_PATH',
        message: `Duplicate or colliding entry path rejected: ${norm}`,
      });
      return null;
    }
    seenLower.add(lower);

    if (isForbiddenArtifactPath(norm)) {
      issues.push({
        severity: 'error',
        code: 'FORBIDDEN_ARTIFACT',
        message: `Executable, script, or protected binary rejected: ${norm}`,
      });
      return null;
    }
    if (hasBinaryMagicHeader(bytes)) {
      issues.push({
        severity: 'error',
        code: 'FORBIDDEN_BINARY_HEADER',
        message: `Executable or nested archive signature rejected in ${norm}`,
      });
      return null;
    }
    if (norm.startsWith('assets/') && bytes.byteLength > hostProfile.quotas.maxAssetBytes) {
      issues.push({
        severity: 'error',
        code: 'ASSET_TOO_LARGE',
        message: `Asset '${norm}' (${bytes.byteLength} bytes) exceeds maxAssetBytes (${hostProfile.quotas.maxAssetBytes}).`,
      });
      return null;
    }
    totalBytes += bytes.byteLength;
    if (totalBytes > transportMaxBytes) {
      issues.push({
        severity: 'error',
        code: 'PACKAGE_TOO_LARGE',
        message: `Uncompressed package size exceeds ${transportMaxBytes} bytes.`,
      });
      return null;
    }
    cleanEntries[norm] = bytes;
  }

  return cleanEntries;
}

function validateEntryContents(
  cleanEntries: Record<string, Uint8Array>,
  issues: PluginValidationIssue[],
  validateJsonSyntax: boolean = false
): void {
  for (const [rel, bytes] of Object.entries(cleanEntries)) {
    if (rel.toLowerCase().endsWith('.svg')) {
      if (!isSafeSvgAsset(bytes)) {
        issues.push({
          severity: 'error',
          code: 'UNSAFE_SVG_ASSET',
          message: `SVG asset '${rel}' contains disallowed tags, scripts, or external URLs.`,
        });
      }
      continue;
    }

    const utf8 = decodeUtf8Strict(bytes);
    if (utf8 === null) {
      issues.push({
        severity: 'error',
        code: 'INVALID_UTF8',
        message: `File '${rel}' is not valid UTF-8.`,
      });
      continue;
    }

    if (rel.toLowerCase().endsWith('.json')) {
      const dupKey = findDuplicateJsonKey(utf8);
      if (dupKey !== null) {
        issues.push({
          severity: 'error',
          code: 'DUPLICATE_JSON_KEY',
          message: `Duplicate JSON key '${dupKey}' in ${rel}.`,
        });
      }
      if (validateJsonSyntax) {
        try {
          JSON.parse(utf8);
        } catch (err) {
          issues.push({
            severity: 'error',
            code: 'MALFORMED_DOCUMENT',
            message: `Malformed JSON in ${rel}: ${err instanceof Error ? err.message : 'parse error'}`,
          });
        }
      }
    }

    const forbidden = hasForbiddenScriptOrNetworkContent(utf8);
    if (forbidden !== null) {
      issues.push({
        severity: 'error',
        code: 'FORBIDDEN_CONTENT',
        message: `File '${rel}' contains forbidden network/code reference (${forbidden}).`,
      });
    }
  }
}

function validateCommonQuotaSlotCapabilityAndAssets(params: {
  tier: number;
  quotaBytes: number;
  targetSlots: string[];
  requestedCapabilities: string[];
  assets: string[];
  entries: Record<string, Uint8Array>;
  hostProfile: HostCompatibilityProfile;
  issues: PluginValidationIssue[];
}): void {
  const { tier, quotaBytes, targetSlots, requestedCapabilities, assets, entries, hostProfile, issues } = params;
  const tierQuotas = quotasForTier(tier, hostProfile.quotas);
  if (typeof quotaBytes !== 'number' || quotaBytes <= 0 || quotaBytes > tierQuotas.maxInstanceStateBytes) {
    issues.push({
      severity: 'error',
      code: 'INVALID_STORAGE_QUOTA',
      message: `storage.quotaBytes (${quotaBytes}) exceeds Tier-${tier} ceiling (${tierQuotas.maxInstanceStateBytes}).`,
    });
  }
  if (!Array.isArray(targetSlots) || targetSlots.length === 0) {
    issues.push({ severity: 'error', code: 'MISSING_SLOTS', message: 'At least one target slot is required.' });
  } else {
    let hasTier3Slot = false;
    for (const slot of targetSlots) {
      if (!(hostProfile.availableSlots as string[]).includes(slot)) {
        issues.push({
          severity: 'error',
          code: 'UNKNOWN_SLOT',
          message: `Slot '${slot}' is outside host allowed slots [${hostProfile.availableSlots.join(', ')}].`,
        });
      } else if ((TIER3_CONTRIBUTION_SLOTS as readonly string[]).includes(slot)) {
        hasTier3Slot = true;
      }
    }
    if (hasTier3Slot && !(requestedCapabilities || []).includes('plugin.slot.contribute')) {
      issues.push({
        severity: 'error',
        code: 'CAPABILITY_MISMATCH',
        message: "Targeting Tier-3 host contribution slots requires declaring 'plugin.slot.contribute' in requestedCapabilities.",
      });
    }
  }
  for (const cap of requestedCapabilities || []) {
    if (isExplicitlyDeniedCapability(cap)) {
      issues.push({
        severity: 'error',
        code: 'CAPABILITY_DENIED',
        message: `Capability '${cap}' is explicitly denied by host security policy.`,
      });
    } else if (!(hostProfile.availableCapabilities as string[]).includes(cap)) {
      issues.push({
        severity: 'error',
        code: 'UNKNOWN_CAPABILITY',
        message: `Capability '${cap}' is not in host allowlist.`,
      });
    }
  }
  for (const assetPath of assets || []) {
    const norm = normalizePluginPath(assetPath);
    if (!norm || !entries[norm]) {
      issues.push({
        severity: 'error',
        code: 'MISSING_DECLARED_ASSET',
        message: `Declared asset missing or unsafe: ${assetPath}`,
      });
    }
  }
}

function verifySha256SumsJson(
  sumBytes: Uint8Array,
  entries: Record<string, Uint8Array>,
  integrityPath: string,
  issues: PluginValidationIssue[]
): void {
  const sumText = decodeUtf8Strict(sumBytes);
  if (sumText === null) {
    issues.push({ severity: 'error', code: 'INVALID_UTF8', message: `${integrityPath} is not valid UTF-8.` });
    return;
  }
  const dupKey = findDuplicateJsonKey(sumText);
  if (dupKey !== null) {
    issues.push({
      severity: 'error',
      code: 'DUPLICATE_JSON_KEY',
      message: `Duplicate JSON key '${dupKey}' in ${integrityPath}.`,
    });
    return;
  }
  let sumMap: Record<string, string>;
  try {
    const parsed = JSON.parse(sumText);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('Integrity map must be object');
    }
    sumMap = parsed as Record<string, string>;
  } catch {
    issues.push({ severity: 'error', code: 'MALFORMED_INTEGRITY', message: `${integrityPath} must be JSON object.` });
    return;
  }

  const expectedMap: Record<string, string> = {};
  for (const [k, v] of Object.entries(sumMap)) {
    expectedMap[k] = String(v).toLowerCase();
  }
  for (const [relPath, expectedHex] of Object.entries(expectedMap)) {
    const fileBytes = entries[relPath];
    if (!fileBytes) {
      issues.push({ severity: 'error', code: 'INTEGRITY_MISSING_FILE', message: `Hashed file missing: ${relPath}` });
      continue;
    }
    const actual = sha256Hex(fileBytes);
    if (actual !== expectedHex) {
      issues.push({
        severity: 'error',
        code: 'SHA256_MISMATCH',
        message: `Integrity hash mismatch for ${relPath} (expected ${expectedHex}, actual ${actual}).`,
      });
    }
  }
  for (const rel of Object.keys(entries)) {
    if (rel !== integrityPath && !Object.prototype.hasOwnProperty.call(expectedMap, rel)) {
      issues.push({
        severity: 'error',
        code: 'UNHASHED_FILE',
        message: `Package entry missing from ${integrityPath}: ${rel}`,
      });
    }
  }
}

function hasDirectedCycle(nodeIds: string[], adj: Map<string, string[]>): boolean {
  const state = new Map<string, number>();
  const dfs = (u: string): boolean => {
    state.set(u, 1);
    for (const v of adj.get(u) || []) {
      const st = state.get(v) || 0;
      if (st === 1) return true;
      if (st === 0 && dfs(v)) return true;
    }
    state.set(u, 2);
    return false;
  };
  return nodeIds.some((id) => (state.get(id) || 0) === 0 && dfs(id));
}

function computeMaxDagDepth(nodeIds: string[], adj: Map<string, string[]>): number {
  if (nodeIds.length === 0) return 0;
  const memo = new Map<string, number>();
  const depthFrom = (u: string): number => {
    const cached = memo.get(u);
    if (cached !== undefined) return cached;
    const next = adj.get(u) || [];
    const d = next.length === 0 ? 1 : 1 + Math.max(...next.map(depthFrom));
    memo.set(u, d);
    return d;
  };
  return Math.max(...nodeIds.map(depthFrom));
}

function isS2PackageLayout(
  manifestRaw: Record<string, unknown>,
  cleanEntries: Record<string, Uint8Array>
): boolean {
  return (
    Object.prototype.hasOwnProperty.call(manifestRaw, 'formatVersion') ||
    Boolean(cleanEntries['graph/screens.json']) ||
    Boolean(cleanEntries['checksums.sha256'])
  );
}

function parseSemverTriple(raw: string): [number, number, number] | null {
  const parts = raw.trim().split('.');
  if (parts.length !== 3) return null;
  const nums = parts.map((p) => (/^\d+$/.test(p) ? Number(p) : NaN));
  if (nums.some((n) => !Number.isInteger(n))) return null;
  return [nums[0], nums[1], nums[2]];
}

function compareSemver(a: [number, number, number], b: [number, number, number]): number {
  if (a[0] !== b[0]) return a[0] - b[0];
  if (a[1] !== b[1]) return a[1] - b[1];
  return a[2] - b[2];
}

function isApiRangeCompatible(rangeSpec: string, hostApiMajor: number): boolean {
  const hostVer: [number, number, number] = [hostApiMajor, 0, 0];
  const tokens = rangeSpec.trim().split(/\s+/).filter(Boolean);
  if (tokens.length === 0) return false;
  return tokens.every((tok) => {
    if (tok.startsWith('>=')) {
      const v = parseSemverTriple(tok.slice(2));
      return v ? compareSemver(hostVer, v) >= 0 : false;
    }
    if (tok.startsWith('<=')) {
      const v = parseSemverTriple(tok.slice(2));
      return v ? compareSemver(hostVer, v) <= 0 : false;
    }
    if (tok.startsWith('>')) {
      const v = parseSemverTriple(tok.slice(1));
      return v ? compareSemver(hostVer, v) > 0 : false;
    }
    if (tok.startsWith('<')) {
      const v = parseSemverTriple(tok.slice(1));
      return v ? compareSemver(hostVer, v) < 0 : false;
    }
    if (tok.startsWith('==')) {
      const v = parseSemverTriple(tok.slice(2));
      return v ? compareSemver(hostVer, v) === 0 : false;
    }
    const v = parseSemverTriple(tok);
    return v ? v[0] === hostApiMajor : false;
  });
}

function isMinHostVersionSatisfied(minHost: string, currentHost: string): boolean {
  const minT = parseSemverTriple(minHost);
  const curT = parseSemverTriple(currentHost);
  if (!minT || !curT) return false;
  return compareSemver(curT, minT) >= 0;
}

function normalizeS2VarKey(rawId: string, fallback: string): string {
  const cleaned = rawId
    .replace(/Field$/, '')
    .toLowerCase()
    .replace(/[^a-z0-9_]/g, '_')
    .replace(/^_+|_+$/g, '');
  let candidate = cleaned.length === 0 ? fallback : !/^[a-z]/.test(cleaned) ? `v_${cleaned}` : cleaned;
  candidate = candidate.slice(0, 40);
  return isValidVarKey(candidate) ? candidate : fallback;
}

function validateAndNormalizeS2(
  cleanEntries: Record<string, Uint8Array>,
  manifestRaw: Record<string, any>,
  manifestSha: string,
  hostProfile: HostCompatibilityProfile,
  issues: PluginValidationIssue[],
  skipIntegrityCheck: boolean
): PluginValidationReport {
  const tier = Number(manifestRaw.tier ?? 1);
  const s2Quotas = quotasForTier(tier, hostProfile.quotas);
  const entryCount = Object.keys(cleanEntries).length;
  if (entryCount > s2Quotas.maxFileCount) {
    issues.push({
      severity: 'error',
      code: 'TOO_MANY_FILES',
      message: `S2 package has ${entryCount} files (max ${s2Quotas.maxFileCount} for Tier-${tier}).`,
    });
  }
  const totalBytes = Object.values(cleanEntries).reduce((acc, b) => acc + b.byteLength, 0);
  if (totalBytes > s2Quotas.maxPackageBytes) {
    issues.push({
      severity: 'error',
      code: 'PACKAGE_TOO_LARGE',
      message: `S2 package uncompressed size (${totalBytes} B) exceeds Tier-${tier} ceiling (${s2Quotas.maxPackageBytes} B).`,
    });
  }

  // Validate S2 manifest fields
  if (!hostProfile.supportedPackageSchemaVersions.includes(Number(manifestRaw.formatVersion))) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_SCHEMA', message: `formatVersion=${manifestRaw.formatVersion} unsupported by host.` });
  }
  if (!isValidPluginId(String(manifestRaw.pluginId || ''))) {
    issues.push({ severity: 'error', code: 'INVALID_PLUGIN_ID', message: `pluginId '${manifestRaw.pluginId}' failed canonical RFC/NFC identifier validation.` });
  }
  if (!isValidVersion(String(manifestRaw.version || ''))) {
    issues.push({ severity: 'error', code: 'INVALID_VERSION', message: `version '${manifestRaw.version}' must be semver x.y.z.` });
  }
  const displayName = String(manifestRaw.displayName || '');
  if (!displayName.trim() || displayName.length > 80) {
    issues.push({ severity: 'error', code: 'INVALID_DISPLAY_NAME', message: 'Display name must be 1..80 characters.' });
  }
  const hostCompat = manifestRaw.hostCompatibility || {};
  if (!isApiRangeCompatible(String(hostCompat.pluginApi || ''), hostProfile.pluginApiVersion)) {
    issues.push({
      severity: 'error',
      code: 'UNSUPPORTED_API_VERSION',
      message: `hostCompatibility.pluginApi '${hostCompat.pluginApi}' incompatible with host API v${hostProfile.pluginApiVersion}.`,
    });
  }
  if (!isMinHostVersionSatisfied(String(hostCompat.minimumHostVersion || ''), hostProfile.hostVersionName)) {
    issues.push({
      severity: 'error',
      code: 'HOST_INCOMPATIBLE',
      message: `minimumHostVersion '${hostCompat.minimumHostVersion}' exceeds host '${hostProfile.hostVersionName}'.`,
    });
  }
  if (
    (Array.isArray(manifestRaw.hostDataRead) && manifestRaw.hostDataRead.length > 0) ||
    (Array.isArray(manifestRaw.hostDataWrite) && manifestRaw.hostDataWrite.length > 0)
  ) {
    issues.push({ severity: 'error', code: 'HOST_DATA_ACCESS_DENIED', message: 'hostDataRead and hostDataWrite must both be empty.' });
  }
  if (
    manifestRaw.network?.allowed ||
    manifestRaw.alarms?.allowed ||
    manifestRaw.notifications?.allowed ||
    manifestRaw.backgroundWork?.allowed
  ) {
    issues.push({ severity: 'error', code: 'DENIED_SUBSYSTEM_REQUEST', message: 'Network, alarms, notifications, and backgroundWork must all be false.' });
  }
  const s2Storage = manifestRaw.storage || {};
  if (s2Storage.namespace !== manifestRaw.pluginId) {
    issues.push({ severity: 'error', code: 'STORAGE_NAMESPACE_MISMATCH', message: `storage.namespace '${s2Storage.namespace}' must match pluginId '${manifestRaw.pluginId}'.` });
  }
  if (!hostProfile.supportedPackageSchemaVersions.includes(Number(s2Storage.schemaVersion))) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_SCHEMA', message: `storage.schemaVersion=${s2Storage.schemaVersion} unsupported.` });
  }
  if (!hostProfile.supportedTiers.includes(tier)) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_TIER', message: `S2 tier=${tier} unsupported; active host tiers=[${hostProfile.supportedTiers.join(', ')}].` });
  }
  if (manifestRaw.logicalRoute && !String(manifestRaw.logicalRoute).startsWith(`plugin://${manifestRaw.pluginId}/`)) {
    issues.push({ severity: 'error', code: 'INVALID_ROUTE', message: `logicalRoute must be scoped under plugin://${manifestRaw.pluginId}/.` });
  }

  validateCommonQuotaSlotCapabilityAndAssets({
    tier,
    quotaBytes: Number(s2Storage.quotaBytes ?? 0),
    targetSlots: Array.isArray(manifestRaw.slots) ? manifestRaw.slots : [],
    requestedCapabilities: Array.isArray(manifestRaw.capabilities) ? manifestRaw.capabilities : [],
    assets: Array.isArray(manifestRaw.assets) ? manifestRaw.assets : [],
    entries: cleanEntries,
    hostProfile,
    issues,
  });

  if (!manifestRaw.accessibility?.hostEnforcedSemantics) {
    issues.push({ severity: 'error', code: 'ACCESSIBILITY_DECLARATION_INVALID', message: 'accessibility.hostEnforcedSemantics must be true.' });
  }
  if (!manifestRaw.localization?.defaultLocale || !String(manifestRaw.localization.defaultLocale).trim()) {
    issues.push({ severity: 'error', code: 'LOCALIZATION_INVALID', message: 'localization.defaultLocale must be non-empty.' });
  }
  const integrityDecl = manifestRaw.integrity || {};
  if (String(integrityDecl.algorithm || '').toLowerCase() !== 'sha256' || !integrityDecl.filesHashRequired) {
    issues.push({ severity: 'error', code: 'INVALID_INTEGRITY_DECL', message: 'integrity must require sha256 verification for all files.' });
  }

  const requiredPaths = ['graph/screens.json', 'graph/workflows.json', 'graph/selectors.json', 'graph/commands.json'];
  if (!skipIntegrityCheck) requiredPaths.push('SIGNATURE_STATUS.txt');
  for (const reqPath of requiredPaths) {
    if (!cleanEntries[reqPath]) {
      issues.push({ severity: 'error', code: 'MISSING_DOCUMENT', message: `Required S2 package file missing: ${reqPath}` });
    }
  }

  let sigStatusLine = String(manifestRaw.humanReviewStatus || 'UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED');
  if (cleanEntries['SIGNATURE_STATUS.txt']) {
    const txt = decodeUtf8Strict(cleanEntries['SIGNATURE_STATUS.txt']);
    const firstLine = txt?.split(/\r?\n/)[0]?.trim();
    if (firstLine) sigStatusLine = firstLine;
  }

  if (!skipIntegrityCheck) {
    const checksumPath = normalizePluginPath(String(integrityDecl.checksumsFile || 'checksums.sha256'));
    if (!checksumPath) {
      issues.push({ severity: 'error', code: 'INVALID_INTEGRITY_PATH', message: 'Unsafe integrity checksums path.' });
    } else if (!cleanEntries[checksumPath]) {
      issues.push({ severity: 'error', code: 'MISSING_INTEGRITY', message: `Integrity file missing: ${checksumPath}` });
    } else {
      const sumText = decodeUtf8Strict(cleanEntries[checksumPath]);
      if (sumText === null) {
        issues.push({ severity: 'error', code: 'INVALID_UTF8', message: `${checksumPath} is not valid UTF-8.` });
      } else {
        const expectedMap: Record<string, string> = {};
        sumText.split(/\r?\n/).forEach((rawLine, idx) => {
          const line = rawLine.trimEnd();
          if (!line.trim()) return;
          const m = SHA_LINE_RE.exec(line);
          if (!m) {
            issues.push({ severity: 'error', code: 'MALFORMED_INTEGRITY', message: `Malformed line ${idx + 1} in ${checksumPath}.` });
            return;
          }
          const normRel = normalizePluginPath(m[2].trim());
          if (!normRel) {
            issues.push({ severity: 'error', code: 'PATH_TRAVERSAL', message: `Unsafe path '${m[2].trim()}' in ${checksumPath}.` });
            return;
          }
          if (Object.prototype.hasOwnProperty.call(expectedMap, normRel)) {
            issues.push({ severity: 'error', code: 'DUPLICATE_PATH', message: `Duplicate checksum entry '${normRel}' in ${checksumPath}.` });
            return;
          }
          expectedMap[normRel] = m[1].toLowerCase();
        });
        for (const [relPath, expHex] of Object.entries(expectedMap)) {
          const fileBytes = cleanEntries[relPath];
          if (!fileBytes) {
            issues.push({ severity: 'error', code: 'INTEGRITY_MISSING_FILE', message: `Hashed file missing: ${relPath}` });
            continue;
          }
          const actual = sha256Hex(fileBytes);
          if (actual !== expHex) {
            issues.push({ severity: 'error', code: 'SHA256_MISMATCH', message: `Integrity hash mismatch for ${relPath}.` });
          }
        }
        for (const rel of Object.keys(cleanEntries)) {
          if (rel !== checksumPath && !Object.prototype.hasOwnProperty.call(expectedMap, rel)) {
            issues.push({ severity: 'error', code: 'UNHASHED_FILE', message: `Package entry missing from ${checksumPath}: ${rel}` });
          }
        }
      }
    }
  }

  validateEntryContents(cleanEntries, issues, true);

  const parseJsonObj = (relPath: string): any | null => {
    const bytes = cleanEntries[relPath];
    if (!bytes) return null;
    const text = decodeUtf8Strict(bytes);
    if (!text) return null;
    try {
      return JSON.parse(text);
    } catch {
      return null;
    }
  };

  const screensDoc = parseJsonObj('graph/screens.json');
  const workflowsDoc = parseJsonObj('graph/workflows.json');
  const selectorsDoc = parseJsonObj('graph/selectors.json');
  const commandsDoc = parseJsonObj('graph/commands.json');

  const validateS2Cap = (cap: string, owner: string) => {
    if (isExplicitlyDeniedCapability(cap)) {
      issues.push({ severity: 'error', code: 'CAPABILITY_DENIED', message: `${owner} uses denied capability '${cap}'.` });
    } else if (!(hostProfile.availableCapabilities as string[]).includes(cap)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_CAPABILITY', message: `${owner} uses unknown capability '${cap}'.` });
    } else if (!(manifestRaw.capabilities || []).includes(cap)) {
      issues.push({ severity: 'error', code: 'CAPABILITY_MISMATCH', message: `${owner} requires '${cap}' without declaring it in manifest.capabilities.` });
    }
  };

  if (screensDoc && workflowsDoc && selectorsDoc && commandsDoc) {
    const screensList: any[] = Array.isArray(screensDoc.screens) ? screensDoc.screens : [];
    const screenIds = new Set(screensList.map((s) => s.id));
    for (const sId of manifestRaw.entrypoints?.screens || []) {
      if (!screenIds.has(sId)) {
        issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Manifest screen entrypoint '${sId}' not found in graph/screens.json.` });
      }
    }
    if (Array.isArray(selectorsDoc.hostSelectors) && selectorsDoc.hostSelectors.length > 0) {
      issues.push({ severity: 'error', code: 'HOST_DATA_ACCESS_DENIED', message: 'hostSelectors must be empty in v1 packages.' });
    }
    const selectorIds = new Set<string>();
    for (const sel of selectorsDoc.pluginLocalSelectors || []) {
      selectorIds.add(sel.id);
      if (sel.namespace !== manifestRaw.pluginId) {
        issues.push({ severity: 'error', code: 'STORAGE_NAMESPACE_MISMATCH', message: `Selector '${sel.id}' namespace '${sel.namespace}' must match '${manifestRaw.pluginId}'.` });
      }
      if (sel.readsHostTables) {
        issues.push({ severity: 'error', code: 'HOST_DATA_ACCESS_DENIED', message: `Selector '${sel.id}' cannot read host tables.` });
      }
      if (typeof sel.maxItems !== 'number' || sel.maxItems < 1 || sel.maxItems > s2Quotas.maxRecordsPerCollection) {
        issues.push({ severity: 'error', code: 'QUOTA_EXCEEDED', message: `Selector '${sel.id}' maxItems=${sel.maxItems} outside 1..${s2Quotas.maxRecordsPerCollection}.` });
      }
    }
    if (Array.isArray(commandsDoc.hostCommands) && commandsDoc.hostCommands.length > 0) {
      issues.push({ severity: 'error', code: 'HOST_COMMAND_DENIED', message: 'hostCommands must be empty in v1 packages.' });
    }
    const workflowsList: any[] = Array.isArray(workflowsDoc.workflows) ? workflowsDoc.workflows : [];
    const workflowMap = new Map(workflowsList.map((w) => [w.graphId, w]));
    const pluginCommands: any[] = Array.isArray(commandsDoc.pluginCommands) ? commandsDoc.pluginCommands : [];
    const commandMap = new Map(pluginCommands.map((c) => [c.id, c]));
    for (const cmdId of manifestRaw.entrypoints?.commands || []) {
      if (!commandMap.has(cmdId)) {
        issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Manifest command entrypoint '${cmdId}' not found in graph/commands.json.` });
      }
    }
    for (const cmd of pluginCommands) {
      if (cmd.allowedNamespace !== manifestRaw.pluginId) {
        issues.push({ severity: 'error', code: 'STORAGE_NAMESPACE_MISMATCH', message: `Command '${cmd.id}' namespace must match '${manifestRaw.pluginId}'.` });
      }
      if (cmd.hostDataRead !== 'none' || cmd.hostDataWritten !== 'none') {
        issues.push({ severity: 'error', code: 'HOST_DATA_ACCESS_DENIED', message: `Command '${cmd.id}' must declare hostDataRead=none and hostDataWritten=none.` });
      }
      if (!cmd.offlineCapable) {
        issues.push({ severity: 'error', code: 'NETWORK_PROHIBITED', message: `Command '${cmd.id}' must set offlineCapable=true.` });
      }
      if (!workflowMap.has(cmd.workflowRef)) {
        issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Command '${cmd.id}' references missing workflow '${cmd.workflowRef}'.` });
      }
      for (const cap of cmd.requiresCapabilities || []) {
        validateS2Cap(cap, `command '${cmd.id}'`);
      }
    }

    let totalGraphNodes = 0;
    for (const wf of workflowsList) {
      const limits = wf.limits || {};
      const wfNodes: any[] = Array.isArray(wf.nodes) ? wf.nodes : [];
      if (limits.allowRecursion) {
        issues.push({ severity: 'error', code: 'RECURSION_PROHIBITED', message: `Workflow '${wf.graphId}' must set allowRecursion=false.` });
      }
      if (limits.maxLoopIterations < 0 || limits.maxLoopIterations > s2Quotas.maxLoopIterations) {
        issues.push({ severity: 'error', code: 'LOOP_LIMIT_EXCEEDED', message: `Workflow '${wf.graphId}' maxLoopIterations exceeds ${s2Quotas.maxLoopIterations}.` });
      }
      if (limits.maxNodes > s2Quotas.maxNodeCount || wfNodes.length > s2Quotas.maxNodeCount || wfNodes.length > limits.maxNodes) {
        issues.push({ severity: 'error', code: 'TOO_MANY_NODES', message: `Workflow '${wf.graphId}' exceeds node budget.` });
      }
      if (limits.timeoutMs <= 0 || limits.timeoutMs > s2Quotas.maxExecutionMs) {
        issues.push({ severity: 'error', code: 'EXECUTION_TIMEOUT_EXCEEDED', message: `Workflow '${wf.graphId}' timeout exceeds ${s2Quotas.maxExecutionMs}ms.` });
      }
      for (const cap of wf.capabilitiesUsed || []) {
        validateS2Cap(cap, `workflow '${wf.graphId}'`);
      }
      totalGraphNodes += wfNodes.length;
      const wfNodeIds = new Set(wfNodes.map((n) => String(n.id)));
      if (wf.errorPath) {
        const errId = String(wf.errorPath).replace(/^node\./, '');
        if (!wfNodeIds.has(errId)) {
          issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Workflow '${wf.graphId}' errorPath '${wf.errorPath}' not found.` });
        }
      }
      const adj = new Map<string, string[]>();
      for (const wn of wfNodes) {
        if (!S2_WORKFLOW_NODE_TYPES.has(wn.type)) {
          issues.push({ severity: 'error', code: 'UNKNOWN_NODE_TYPE', message: `Unknown workflow node type '${wn.type}' in '${wf.graphId}'.`, nodeId: wn.id });
        }
        if (wn.type === 'logic.condition') {
          if (!wfNodeIds.has(wn.onTrue) || !wfNodeIds.has(wn.onFalse)) {
            issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Condition '${wn.id}' in '${wf.graphId}' has missing branch target.`, nodeId: wn.id });
          } else {
            adj.set(wn.id, [wn.onTrue, wn.onFalse]);
          }
        }
        if (wn.type === 'write.record') {
          if (Number(wn.hostWrites ?? 0) !== 0) {
            issues.push({ severity: 'error', code: 'HOST_DATA_ACCESS_DENIED', message: `Workflow node '${wn.id}' hostWrites must be 0.`, nodeId: wn.id });
          }
          if (wn.namespace !== manifestRaw.pluginId) {
            issues.push({ severity: 'error', code: 'STORAGE_NAMESPACE_MISMATCH', message: `Workflow node '${wn.id}' namespace must match '${manifestRaw.pluginId}'.`, nodeId: wn.id });
          }
        }
      }
      if (hasDirectedCycle(Array.from(wfNodeIds), adj)) {
        issues.push({ severity: 'error', code: 'GRAPH_CYCLE_PROHIBITED', message: `Workflow '${wf.graphId}' contains a directed cycle.` });
      }
    }

    for (const screen of screensList) {
      const sNodes: any[] = Array.isArray(screen.nodes) ? screen.nodes : [];
      if (!(manifestRaw.slots || []).includes(screen.slot) || !(hostProfile.availableSlots as string[]).includes(screen.slot)) {
        issues.push({ severity: 'error', code: 'UNKNOWN_SLOT', message: `Screen '${screen.id}' targets disallowed slot '${screen.slot}'.` });
      }
      if (screen.limits?.maxNodes > s2Quotas.maxNodeCount || sNodes.length > s2Quotas.maxNodeCount) {
        issues.push({ severity: 'error', code: 'TOO_MANY_NODES', message: `Screen '${screen.id}' exceeds node limit.` });
      }
      if (screen.limits?.maxDepth > s2Quotas.maxGraphDepth) {
        issues.push({ severity: 'error', code: 'GRAPH_DEPTH_EXCEEDED', message: `Screen '${screen.id}' depth exceeds ${s2Quotas.maxGraphDepth}.` });
      }
      if (screen.limits?.timeoutMs <= 0 || screen.limits?.timeoutMs > s2Quotas.maxExecutionMs) {
        issues.push({ severity: 'error', code: 'EXECUTION_TIMEOUT_EXCEEDED', message: `Screen '${screen.id}' timeout exceeds ${s2Quotas.maxExecutionMs}ms.` });
      }
      if ((screen.layout?.minTouchTargetDp ?? 0) < 48 || !screen.layout?.supportsLargeText || !screen.layout?.supportsReducedMotion) {
        issues.push({ severity: 'error', code: 'ACCESSIBILITY_VIOLATION', message: `Screen '${screen.id}' must support >=48dp touch targets, large text, and reduced motion.` });
      }
      for (const tok of Object.values(screen.themeTokens || {}) as string[]) {
        if (!Object.prototype.hasOwnProperty.call(S2_THEME_TOKEN_MAP, tok)) {
          issues.push({ severity: 'error', code: 'UNKNOWN_THEME_TOKEN', message: `Screen '${screen.id}' uses unknown theme token '${tok}'.` });
        }
      }
      totalGraphNodes += sNodes.length;
      for (const node of sNodes) {
        if (!S2_SCREEN_NODE_TYPES.has(node.type)) {
          issues.push({ severity: 'error', code: 'UNKNOWN_NODE_TYPE', message: `Unsupported screen node type '${node.type}'.`, nodeId: node.id });
        }
        if ((node.minTouchTargetDp ?? 48) < 48) {
          issues.push({ severity: 'error', code: 'ACCESSIBILITY_VIOLATION', message: `Node '${node.id}' minTouchTargetDp < 48.`, nodeId: node.id });
        }
        if (node.themeToken && !Object.prototype.hasOwnProperty.call(S2_THEME_TOKEN_MAP, node.themeToken)) {
          issues.push({ severity: 'error', code: 'UNKNOWN_THEME_TOKEN', message: `Node '${node.id}' uses unknown theme token '${node.themeToken}'.`, nodeId: node.id });
        }
        for (const cap of node.requiredCapabilities || []) {
          validateS2Cap(cap, `screen node '${node.id}'`);
        }
        if (node.command && !commandMap.has(node.command)) {
          issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Button '${node.id}' references missing command '${node.command}'.`, nodeId: node.id });
        }
        if (node.source && !selectorIds.has(node.source)) {
          issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `List '${node.id}' references missing selector '${node.source}'.`, nodeId: node.id });
        }
        const itemBtn = node.itemTemplate?.itemActionButton;
        if (itemBtn) {
          if ((itemBtn.minTouchTargetDp ?? 48) < 48) {
            issues.push({ severity: 'error', code: 'ACCESSIBILITY_VIOLATION', message: `Item button '${itemBtn.id}' minTouchTargetDp < 48.`, nodeId: itemBtn.id });
          }
          if (!commandMap.has(itemBtn.command)) {
            issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Item button '${itemBtn.id}' references missing command '${itemBtn.command}'.`, nodeId: itemBtn.id });
          }
        }
      }
    }
    if (totalGraphNodes > s2Quotas.maxNodeCount) {
      issues.push({ severity: 'error', code: 'TOO_MANY_NODES', message: `Combined S2 graph node count (${totalGraphNodes}) exceeds maxNodeCount=${s2Quotas.maxNodeCount}.` });
    }
  }

  const normalizedManifest: PluginManifest = {
    schemaVersion: Number(manifestRaw.formatVersion ?? 1),
    pluginApiVersion: hostProfile.pluginApiVersion,
    pluginId: String(manifestRaw.pluginId || ''),
    version: String(manifestRaw.version || '1.0.0'),
    versionCode: 1,
    tier,
    displayName,
    description: String(manifestRaw.description || ''),
    author: String(manifestRaw.author?.name || ''),
    license: 'MIT',
    provenance: String(manifestRaw.provenance?.sourcePrompt || 'local_unsigned_dev'),
    signatureStatus: sigStatusLine,
    iconName: 'extension',
    minHostVersionCode: hostProfile.hostVersionCode,
    maxHostVersionCode: 999,
    targetSlots: Array.isArray(manifestRaw.slots) ? manifestRaw.slots : [],
    requestedCapabilities: Array.isArray(manifestRaw.capabilities) ? manifestRaw.capabilities : [],
    networkAllowed: Boolean(manifestRaw.network?.allowed ?? false),
    alarmsAllowed: Boolean(manifestRaw.alarms?.allowed ?? false),
    notificationsAllowed: Boolean(manifestRaw.notifications?.allowed ?? false),
    backgroundWorkAllowed: Boolean(manifestRaw.backgroundWork?.allowed ?? false),
    storage: {
      namespace: String(s2Storage.namespace || ''),
      schemaVersion: Number(s2Storage.schemaVersion ?? 1),
      quotaBytes: Number(s2Storage.quotaBytes ?? 65536),
      retention: String(s2Storage.retention || 'user-controlled'),
    },
    entryDocument: 'graph/screens.json',
    integrityFile: String(integrityDecl.checksumsFile || 'checksums.sha256'),
    assets: Array.isArray(manifestRaw.assets) ? manifestRaw.assets : [],
    localizationKeys: {},
    dataSchemaVersion: Number(s2Storage.schemaVersion ?? 1),
    migrations: [],
  };

  // Build normalized document from first S2 screen
  const firstScreen = screensDoc?.screens?.[0];
  const vars: PluginVariableDef[] = [];
  const fields: PluginFieldDef[] = [];
  const docNodes: PluginNodeDef[] = [];
  const defaultCollection =
    String(selectorsDoc?.pluginLocalSelectors?.[0]?.id || 'checkins')
      .replace(/^plugin\.records\./, '') || 'checkins';
  let orderIdx = 0;
  let submitLabel = 'Save';
  let submitCap = 'plugin.storage';
  let deleteBtnSpec: any = null;

  if (firstScreen) {
    for (const sn of firstScreen.nodes || []) {
      if (sn.type === 'ui.card') {
        docNodes.push({
          nodeId: sn.id,
          type: 'card',
          title: sn.title || firstScreen.title,
          body: sn.body || '',
          orderIndex: orderIdx++,
          themeToken: S2_THEME_TOKEN_MAP[sn.themeToken] || 'surface',
          capabilityRequired: sn.requiredCapabilities?.[0] || 'plugin.metadata',
          accessibilityLabel: sn.accessibilityLabel || '',
        });
      } else if (sn.type === 'form.enum') {
        const varKey = normalizeS2VarKey(sn.id, 'choice');
        const opts = (sn.options || []).map((o: any) => String(o.value));
        vars.push({
          key: varKey,
          label: sn.label || varKey,
          type: 'enum',
          defaultValue: '',
          required: Boolean(sn.required),
          enumOptions: opts,
        });
        fields.push({
          fieldId: sn.id,
          label: sn.label || varKey,
          targetVariable: varKey,
          valueType: 'enum',
          required: Boolean(sn.required),
          enumOptions: opts,
          accessibilityHint: sn.accessibilityLabel || '',
        });
      } else if (sn.type === 'form.text') {
        const varKey = normalizeS2VarKey(sn.id, 'note');
        const maxLen = sn.maxLength ?? hostProfile.quotas.maxNoteUnicodeChars;
        vars.push({
          key: varKey,
          label: sn.label || varKey,
          type: 'text',
          defaultValue: '',
          required: Boolean(sn.required),
          maxLength: maxLen,
        });
        fields.push({
          fieldId: sn.id,
          label: sn.label || varKey,
          targetVariable: varKey,
          valueType: 'text',
          required: Boolean(sn.required),
          maxLength: maxLen,
          placeholder: sn.placeholder || '',
          accessibilityHint: sn.accessibilityLabel || '',
        });
      } else if (sn.type === 'ui.button') {
        if (sn.label) submitLabel = sn.label;
        if (sn.requiredCapabilities?.[0]) submitCap = sn.requiredCapabilities[0];
      } else if (sn.type === 'ui.list') {
        const col = String(sn.source || '').replace(/^plugin\.records\./, '') || defaultCollection;
        const emptyMsg = firstScreen.states?.empty?.message || 'No saved entries yet.';
        docNodes.push({
          nodeId: sn.id,
          type: 'record_list',
          title: sn.label || 'Recent Entries',
          body: `Stored only inside ${normalizedManifest.pluginId}.`,
          orderIndex: orderIdx++,
          themeToken: 'surfaceVariant',
          capabilityRequired: sn.requiredCapabilities?.[0] || 'plugin.storage',
          recordCollection: col,
          emptyStateMessage: emptyMsg,
          accessibilityLabel: sn.label || '',
        });
        if (sn.itemTemplate?.itemActionButton) {
          deleteBtnSpec = sn.itemTemplate.itemActionButton;
        }
      }
    }

    if (fields.length > 0) {
      const formNode: PluginNodeDef = {
        nodeId: 'form_checkin',
        type: 'form',
        title: firstScreen.title,
        body: firstScreen.subtitle || 'Saved locally in plugin storage.',
        orderIndex: 1,
        themeToken: 'surface',
        actionLabel: submitLabel,
        capabilityRequired: submitCap,
        recordCollection: defaultCollection,
        fields,
        accessibilityLabel: `${firstScreen.title} form`,
      };
      const listIdx = docNodes.findIndex((n) => n.type === 'record_list');
      if (listIdx >= 0) docNodes.splice(listIdx, 0, formNode);
      else docNodes.push(formNode);
    }

    if (deleteBtnSpec) {
      docNodes.push({
        nodeId: 'delete_checkin',
        type: 'delete_record',
        title: deleteBtnSpec.label || 'Delete Entry',
        body: 'Remove one selected plugin record after explicit confirmation.',
        orderIndex: docNodes.length,
        themeToken: 'error',
        actionLabel: deleteBtnSpec.label || 'Delete',
        capabilityRequired: 'plugin.storage',
        recordCollection: defaultCollection,
        requiresConfirmation: true,
        confirmationPrompt: 'Delete this plugin-owned entry? This cannot be undone.',
        accessibilityLabel: deleteBtnSpec.accessibilityLabel || 'Delete selected entry',
      });
    }
  }

  const normalizedDocument: PluginDocument = {
    schemaVersion: 1,
    variables: vars,
    nodes: docNodes.map((n, i) => ({ ...n, orderIndex: i })),
    connections: [],
  };

  if (!issues.some((i) => i.severity === 'error')) {
    validateDocumentGraph(normalizedManifest, normalizedDocument, hostProfile, issues);
  }

  const hasError = issues.some((i) => i.severity === 'error');
  const devWarning =
    !manifestRaw.provenance?.humanReviewed ||
    String(manifestRaw.humanReviewStatus || '').toUpperCase().includes('UNSIGNED') ||
    sigStatusLine.toUpperCase().includes('UNSIGNED');

  return {
    valid: !hasError,
    manifest: normalizedManifest,
    document: normalizedDocument,
    manifestSha256: manifestSha,
    issues,
    isDevelopmentWarningRequired: devWarning,
    dataEffectSummary: `Isolated plugin storage only (${normalizedManifest.pluginId}); S2 declarative package normalized cleanly; host data read/written: none.`,
  };
}

export function validatePluginEntries(
  rawEntries: Record<string, Uint8Array>,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
  skipIntegrityCheck: boolean = false
): PluginValidationReport {
  const issues: PluginValidationIssue[] = [];
  const cleanEntries = validateNormalizedEntryMap(rawEntries, hostProfile, issues);
  if (!cleanEntries) {
    return failReport(issues);
  }

  const manifestBytes = cleanEntries['manifest.json'];
  if (!manifestBytes) {
    issues.push({ severity: 'error', code: 'MISSING_MANIFEST', message: 'manifest.json is required at package root.' });
    return failReport(issues);
  }

  const manifestText = decodeUtf8Strict(manifestBytes);
  if (manifestText === null) {
    issues.push({ severity: 'error', code: 'INVALID_UTF8', message: 'manifest.json is not valid UTF-8.' });
    return failReport(issues);
  }

  const dupManifestKey = findDuplicateJsonKey(manifestText);
  if (dupManifestKey !== null) {
    issues.push({
      severity: 'error',
      code: 'DUPLICATE_JSON_KEY',
      message: `Duplicate JSON key '${dupManifestKey}' in manifest.json.`,
    });
    return failReport(issues);
  }

  let parsedManifestRaw: Record<string, any>;
  try {
    const parsed = JSON.parse(manifestText);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('manifest.json must be a JSON object');
    }
    parsedManifestRaw = parsed;
  } catch (err) {
    issues.push({
      severity: 'error',
      code: 'MALFORMED_MANIFEST',
      message: `Malformed manifest.json: ${err instanceof Error ? err.message : 'parse error'}`,
    });
    return failReport(issues);
  }

  const manifestSha = sha256Hex(manifestBytes);

  if (isS2PackageLayout(parsedManifestRaw, cleanEntries)) {
    return validateAndNormalizeS2(cleanEntries, parsedManifestRaw, manifestSha, hostProfile, issues, skipIntegrityCheck);
  }

  const manifest: PluginManifest = {
    schemaVersion: Number(parsedManifestRaw.schemaVersion ?? 1),
    pluginApiVersion: Number(parsedManifestRaw.pluginApiVersion ?? 1),
    pluginId: String(parsedManifestRaw.pluginId ?? ''),
    version: String(parsedManifestRaw.version ?? '1.0.0'),
    versionCode: Number(parsedManifestRaw.versionCode ?? 1),
    tier: parsedManifestRaw.tier !== undefined ? Number(parsedManifestRaw.tier) : 1,
    displayName: String(parsedManifestRaw.displayName ?? ''),
    description: String(parsedManifestRaw.description ?? ''),
    author: String(parsedManifestRaw.author ?? ''),
    license: String(parsedManifestRaw.license ?? 'MIT'),
    provenance: String(parsedManifestRaw.provenance ?? 'local_unsigned_dev'),
    signatureStatus: String(parsedManifestRaw.signatureStatus ?? 'UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED'),
    iconName: String(parsedManifestRaw.iconName ?? 'extension'),
    minHostVersionCode: Number(parsedManifestRaw.minHostVersionCode ?? 36),
    maxHostVersionCode: Number(parsedManifestRaw.maxHostVersionCode ?? 999),
    targetSlots: Array.isArray(parsedManifestRaw.targetSlots) ? parsedManifestRaw.targetSlots : [],
    requestedCapabilities: Array.isArray(parsedManifestRaw.requestedCapabilities) ? parsedManifestRaw.requestedCapabilities : [],
    networkAllowed: Boolean(parsedManifestRaw.networkAllowed ?? false),
    alarmsAllowed: Boolean(parsedManifestRaw.alarmsAllowed ?? false),
    notificationsAllowed: Boolean(parsedManifestRaw.notificationsAllowed ?? false),
    backgroundWorkAllowed: Boolean(parsedManifestRaw.backgroundWorkAllowed ?? false),
    storage: parsedManifestRaw.storage
      ? {
          namespace: String(parsedManifestRaw.storage.namespace ?? ''),
          schemaVersion: Number(parsedManifestRaw.storage.schemaVersion ?? 1),
          quotaBytes: Number(parsedManifestRaw.storage.quotaBytes ?? 65536),
          retention: String(parsedManifestRaw.storage.retention ?? 'user-controlled'),
        }
      : undefined,
    entryDocument: String(parsedManifestRaw.entryDocument ?? 'document.json'),
    integrityFile: String(parsedManifestRaw.integrityFile ?? 'SHA256SUMS.json'),
    assets: Array.isArray(parsedManifestRaw.assets) ? parsedManifestRaw.assets : [],
    localizationKeys:
      parsedManifestRaw.localizationKeys && typeof parsedManifestRaw.localizationKeys === 'object'
        ? parsedManifestRaw.localizationKeys
        : {},
    dataSchemaVersion: Number(parsedManifestRaw.dataSchemaVersion ?? 1),
    migrations: Array.isArray(parsedManifestRaw.migrations) ? parsedManifestRaw.migrations : [],
  };

  const tier = manifest.tier ?? 1;
  if (!hostProfile.supportedTiers.includes(tier)) {
    issues.push({
      severity: 'error',
      code: 'UNSUPPORTED_TIER',
      message: `Plugin tier=${tier} is unsupported; active host tiers=[${hostProfile.supportedTiers.join(', ')}].`,
    });
  }
  const effectiveQuotas = quotasForTier(tier, hostProfile.quotas);
  const entryCount = Object.keys(cleanEntries).length;
  if (entryCount > effectiveQuotas.maxFileCount) {
    issues.push({
      severity: 'error',
      code: 'TOO_MANY_FILES',
      message: `Package file count (${entryCount}) exceeds Tier-${tier} ceiling (${effectiveQuotas.maxFileCount}).`,
    });
  }
  const totalPackageBytes = Object.values(cleanEntries).reduce((acc, b) => acc + b.byteLength, 0);
  if (totalPackageBytes > effectiveQuotas.maxPackageBytes) {
    issues.push({
      severity: 'error',
      code: 'PACKAGE_TOO_LARGE',
      message: `Package uncompressed size (${totalPackageBytes} bytes) exceeds Tier-${tier} ceiling (${effectiveQuotas.maxPackageBytes} bytes).`,
    });
  }

  // Manifest compatibility
  if (!hostProfile.supportedPackageSchemaVersions.includes(manifest.schemaVersion)) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_SCHEMA', message: `Package schemaVersion=${manifest.schemaVersion} unsupported by host.` });
  }
  if (manifest.pluginApiVersion !== hostProfile.pluginApiVersion) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_API_VERSION', message: `pluginApiVersion=${manifest.pluginApiVersion} != host API v${hostProfile.pluginApiVersion}.` });
  }
  if (!isValidPluginId(manifest.pluginId)) {
    issues.push({ severity: 'error', code: 'INVALID_PLUGIN_ID', message: `pluginId '${manifest.pluginId}' must be lowercase dot-separated identifier.` });
  }
  if (!isValidVersion(manifest.version) || !Number.isInteger(manifest.versionCode) || manifest.versionCode < 1) {
    issues.push({ severity: 'error', code: 'INVALID_VERSION', message: `Manifest version '${manifest.version}' (code ${manifest.versionCode}) must be semver x.y.z with versionCode >= 1.` });
  }
  if (!manifest.displayName.trim() || manifest.displayName.length > 80) {
    issues.push({ severity: 'error', code: 'INVALID_DISPLAY_NAME', message: 'Display name must be 1..80 characters.' });
  }
  if (
    hostProfile.hostVersionCode < manifest.minHostVersionCode ||
    hostProfile.hostVersionCode > manifest.maxHostVersionCode
  ) {
    issues.push({
      severity: 'error',
      code: 'HOST_INCOMPATIBLE',
      message: `Host v${hostProfile.hostVersionCode} outside compatible range [${manifest.minHostVersionCode}..${manifest.maxHostVersionCode}].`,
    });
  }
  if (manifest.networkAllowed || manifest.alarmsAllowed || manifest.notificationsAllowed || manifest.backgroundWorkAllowed) {
    issues.push({
      severity: 'error',
      code: 'DENIED_SUBSYSTEM_REQUEST',
      message: 'Network, alarms, notifications, and background work must all be false.',
    });
  }
  if (manifest.storage && manifest.storage.namespace && manifest.storage.namespace !== manifest.pluginId) {
    issues.push({
      severity: 'error',
      code: 'STORAGE_NAMESPACE_MISMATCH',
      message: `storage.namespace '${manifest.storage.namespace}' must match pluginId '${manifest.pluginId}'.`,
    });
  }

  validateCommonQuotaSlotCapabilityAndAssets({
    tier,
    quotaBytes: manifest.storage?.quotaBytes ?? 65536,
    targetSlots: manifest.targetSlots,
    requestedCapabilities: manifest.requestedCapabilities,
    assets: manifest.assets || [],
    entries: cleanEntries,
    hostProfile,
    issues,
  });

  const docPath = normalizePluginPath(manifest.entryDocument || 'document.json');
  const docBytes = docPath ? cleanEntries[docPath] : undefined;
  if (!docPath || !docBytes) {
    issues.push({ severity: 'error', code: 'MISSING_DOCUMENT', message: `Entry document missing or unsafe: ${manifest.entryDocument}` });
    return failReport(issues, manifest, manifestSha);
  }
  const docText = decodeUtf8Strict(docBytes);
  if (docText === null) {
    issues.push({ severity: 'error', code: 'INVALID_UTF8', message: `${docPath} is not valid UTF-8.` });
    return failReport(issues, manifest, manifestSha);
  }
  const dupDocKey = findDuplicateJsonKey(docText);
  if (dupDocKey !== null) {
    issues.push({ severity: 'error', code: 'DUPLICATE_JSON_KEY', message: `Duplicate JSON key '${dupDocKey}' in ${docPath}.` });
    return failReport(issues, manifest, manifestSha);
  }

  let document: PluginDocument;
  try {
    const parsedDoc = JSON.parse(docText);
    if (!parsedDoc || typeof parsedDoc !== 'object' || Array.isArray(parsedDoc)) {
      throw new Error('document.json must be a JSON object');
    }
    document = {
      schemaVersion: Number(parsedDoc.schemaVersion ?? 1),
      routes: Array.isArray(parsedDoc.routes) ? parsedDoc.routes : [],
      collections: Array.isArray(parsedDoc.collections) ? parsedDoc.collections : [],
      variables: Array.isArray(parsedDoc.variables) ? parsedDoc.variables : [],
      nodes: Array.isArray(parsedDoc.nodes) ? parsedDoc.nodes : [],
      connections: Array.isArray(parsedDoc.connections) ? parsedDoc.connections : [],
      appearancePack:
        parsedDoc.appearancePack && typeof parsedDoc.appearancePack === 'object'
          ? parsedDoc.appearancePack
          : undefined,
    };
  } catch (err) {
    issues.push({
      severity: 'error',
      code: 'MALFORMED_DOCUMENT',
      message: `Malformed ${docPath}: ${err instanceof Error ? err.message : 'parse error'}`,
    });
    return failReport(issues, manifest, manifestSha);
  }

  if (!skipIntegrityCheck) {
    const integrityPath = normalizePluginPath(manifest.integrityFile || 'SHA256SUMS.json');
    if (!integrityPath) {
      issues.push({ severity: 'error', code: 'INVALID_INTEGRITY_PATH', message: 'Unsafe integrityFile path.' });
    } else if (!cleanEntries[integrityPath]) {
      issues.push({ severity: 'error', code: 'MISSING_INTEGRITY', message: `Integrity file missing: ${integrityPath}` });
    } else {
      verifySha256SumsJson(cleanEntries[integrityPath], cleanEntries, integrityPath, issues);
    }
  }

  validateEntryContents(cleanEntries, issues, false);
  validateDocumentGraph(manifest, document, hostProfile, issues);

  const hasError = issues.some((i) => i.severity === 'error');
  const writeNodes = document.nodes.filter(
    (n) => n.type === 'form' || n.type === 'state_write' || n.type === 'delete_record'
  ).length;
  const capsSummary = (manifest.requestedCapabilities || []).join(', ') || 'none';
  const devWarning =
    !manifest.provenance ||
    manifest.provenance === 'local_unsigned_dev' ||
    String(manifest.signatureStatus || '').toUpperCase().includes('UNSIGNED');

  return {
    valid: !hasError,
    manifest,
    document,
    manifestSha256: manifestSha,
    issues,
    isDevelopmentWarningRequired: devWarning,
    dataEffectSummary: `Isolated plugin storage only (${manifest.pluginId}); ${writeNodes} record action block(s); host data read/written: none; capabilities: ${capsSummary}.`,
  };
}

export function validateDocumentGraph(
  manifest: PluginManifest,
  document: PluginDocument,
  hostProfile: HostCompatibilityProfile,
  issues: PluginValidationIssue[]
): void {
  const tier = manifest.tier ?? 1;
  const quotas = quotasForTier(tier, hostProfile.quotas);
  const routes = document.routes || [];
  const collections = document.collections || [];
  const variables = document.variables || [];
  const nodes = document.nodes || [];
  const connections = document.connections || [];

  if (!hostProfile.supportedPackageSchemaVersions.includes(document.schemaVersion)) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_DOC_SCHEMA', message: `Document schemaVersion=${document.schemaVersion} unsupported.` });
  }
  if (variables.length > quotas.maxVariableCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_VARIABLES', message: `Variable count exceeds ${quotas.maxVariableCount}.` });
  }
  if (nodes.length > quotas.maxNodeCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_NODES', message: `Node count exceeds ${quotas.maxNodeCount}.` });
  }
  if (connections.length > quotas.maxEdgeCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_EDGES', message: `Connection count exceeds ${quotas.maxEdgeCount}.` });
  }
  if (tier === 1 && routes.length > 1) {
    issues.push({
      severity: 'error',
      code: 'INVALID_ROUTE',
      message: 'Tier-1 plugins may define at most 1 route; declare manifest.tier = 2 for multi-screen hubs.',
    });
  }

  if (document.appearancePack) {
    const appRes = validateAppearancePackBundle(document.appearancePack);
    if (!appRes.valid) {
      for (const msg of appRes.issues) {
        issues.push({
          severity: 'error',
          code: 'APPEARANCE_PACK_INVALID',
          message: msg,
        });
      }
    }
  }

  const declaredRoutes = new Set<string>();
  for (const r of routes) {
    if (!r.routeId?.trim() || !r.title?.trim()) {
      issues.push({ severity: 'error', code: 'INVALID_ROUTE', message: 'Every screen route must declare non-blank routeId and title.' });
    } else if (declaredRoutes.has(r.routeId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_ROUTE_ID', message: `Duplicate routeId '${r.routeId}'.` });
    } else {
      declaredRoutes.add(r.routeId);
    }
  }

  const declaredCollections = new Set<string>();
  for (const c of collections) {
    if (!c.collectionId?.trim() || !c.title?.trim()) {
      issues.push({ severity: 'error', code: 'INVALID_COLLECTION', message: 'Collection entries must declare non-blank collectionId and title.' });
    } else if (declaredCollections.has(c.collectionId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_COLLECTION', message: `Duplicate collectionId '${c.collectionId}'.` });
    } else {
      declaredCollections.add(c.collectionId);
    }
  }

  const varMap = new Map<string, PluginVariableDef>();
  for (const v of variables) {
    if (!isValidVarKey(v.key || '')) {
      issues.push({ severity: 'error', code: 'INVALID_VAR_KEY', message: `Invalid variable key '${v.key}'.` });
    } else if (varMap.has(v.key)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_VAR', message: `Duplicate variable '${v.key}'.` });
    } else {
      varMap.set(v.key, v);
    }
    if (!(ALLOWED_VALUE_TYPES as readonly string[]).includes(v.type)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_VAR_TYPE', message: `Unknown type '${v.type}' on ${v.key}.` });
    }
    if (v.type === 'enum' && (!Array.isArray(v.enumOptions) || v.enumOptions.length === 0)) {
      issues.push({ severity: 'error', code: 'EMPTY_ENUM_OPTIONS', message: `Enum variable '${v.key}' must declare enumOptions.` });
    }
  }

  const nodeMap = new Map<string, PluginNodeDef>();
  for (const node of nodes) {
    if (!node.nodeId || !node.nodeId.trim()) {
      issues.push({ severity: 'error', code: 'EMPTY_NODE_ID', message: 'Every node needs a non-empty nodeId.' });
    } else if (nodeMap.has(node.nodeId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_NODE_ID', message: `Duplicate nodeId '${node.nodeId}'.`, nodeId: node.nodeId });
    } else {
      nodeMap.set(node.nodeId, node);
    }

    const isKnownNodeType = Object.prototype.hasOwnProperty.call(PLUGIN_NODE_TYPE_LABELS, node.type);
    if (!hostProfile.supportedNodeTypes.includes(node.type as PluginNodeTypeId) || !isKnownNodeType) {
      issues.push({ severity: 'error', code: 'UNKNOWN_NODE_TYPE', message: `Unsupported node type '${node.type}'.`, nodeId: node.nodeId });
    }
    if (!node.title || !node.title.trim()) {
      issues.push({ severity: 'error', code: 'EMPTY_NODE_TITLE', message: `Block '${node.nodeId}' must have a title.`, nodeId: node.nodeId });
    }
    if ((node.title?.length || 0) + (node.body?.length || 0) > quotas.maxPayloadStringChars) {
      issues.push({ severity: 'error', code: 'NODE_TEXT_TOO_LARGE', message: 'Block text exceeds character budget.', nodeId: node.nodeId });
    }

    const themeToken = node.themeToken || 'surface';
    if (!(ALLOWED_THEME_TOKENS as readonly string[]).includes(themeToken)) {
      issues.push({
        severity: 'error',
        code: 'UNKNOWN_THEME_TOKEN',
        message: `Theme token '${themeToken}' is not in host semantic token catalog.`,
        nodeId: node.nodeId,
      });
    } else if (themeToken !== 'surface' && !(manifest.requestedCapabilities || []).includes('plugin.themeTokens')) {
      issues.push({
        severity: 'error',
        code: 'CAPABILITY_MISMATCH',
        message: `Node '${node.nodeId}' uses themeToken '${themeToken}' without declaring 'plugin.themeTokens'.`,
        nodeId: node.nodeId,
      });
    }

    const defaultCap = isKnownNodeType ? NODE_DEFAULT_CAPABILITIES[node.type as PluginNodeTypeId] : null;
    const effectiveRequiredCap = node.capabilityRequired !== undefined ? node.capabilityRequired : defaultCap;
    if (effectiveRequiredCap) {
      if (
        isExplicitlyDeniedCapability(effectiveRequiredCap) ||
        !(hostProfile.availableCapabilities as string[]).includes(effectiveRequiredCap)
      ) {
        issues.push({
          severity: 'error',
          code: 'CAPABILITY_DENIED',
          message: `Node requires denied/unknown capability '${effectiveRequiredCap}'.`,
          nodeId: node.nodeId,
        });
      } else if (!(manifest.requestedCapabilities || []).includes(effectiveRequiredCap)) {
        issues.push({
          severity: 'error',
          code: 'CAPABILITY_MISMATCH',
          message: `Node '${node.nodeId}' (${node.type}) requires '${effectiveRequiredCap}' without declaring it in manifest.requestedCapabilities.`,
          nodeId: node.nodeId,
        });
      }
    }

    const nodeRouteId = node.routeId || 'main';
    if (declaredRoutes.size > 0 && !declaredRoutes.has(nodeRouteId)) {
      issues.push({
        severity: 'error',
        code: 'UNKNOWN_ROUTE_ID',
        message: `Node '${node.nodeId}' references undeclared routeId '${nodeRouteId}'.`,
        nodeId: node.nodeId,
      });
    }
    if (node.type === 'navigate_route') {
      const target = node.targetRouteId;
      if (!target || !target.trim() || (declaredRoutes.size > 0 && !declaredRoutes.has(target))) {
        issues.push({
          severity: 'error',
          code: 'INVALID_ROUTE',
          message: `Navigation node '${node.nodeId}' targets missing/undeclared route '${target}'.`,
          nodeId: node.nodeId,
        });
      }
    }
    if (node.type === 'timer_countdown') {
      const mins = node.timerMinutes ?? 5;
      if (mins < 1 || mins > 30) {
        issues.push({
          severity: 'error',
          code: 'QUOTA_EXCEEDED',
          message: `Bounded UI countdown timer '${node.nodeId}' must stay within 1..30 minutes.`,
          nodeId: node.nodeId,
        });
      }
    }
    if (
      (node.type === 'form' ||
        node.type === 'record_list' ||
        node.type === 'delete_record' ||
        node.type === 'search_bar' ||
        node.type === 'wikilink_index') &&
      (!node.recordCollection || !node.recordCollection.trim())
    ) {
      issues.push({
        severity: 'error',
        code: 'MISSING_RECORD_COLLECTION',
        message: `Node '${node.nodeId}' (${node.type}) must declare recordCollection.`,
        nodeId: node.nodeId,
      });
    }
    if (node.type === 'variable_set' && (!node.targetVariable || !node.targetVariable.trim())) {
      issues.push({
        severity: 'error',
        code: 'MISSING_TARGET_VARIABLE',
        message: `Set Local Variable block '${node.nodeId}' must declare targetVariable.`,
        nodeId: node.nodeId,
      });
    }
    if (node.type === 'delete_record' && !node.requiresConfirmation) {
      issues.push({
        severity: 'error',
        code: 'DELETE_REQUIRES_CONFIRMATION',
        message: `Delete block '${node.nodeId}' must enforce requiresConfirmation = true.`,
        nodeId: node.nodeId,
      });
    }
    if ((node.minTouchTargetDp ?? 48) < 48) {
      issues.push({
        severity: 'error',
        code: 'ACCESSIBILITY_VIOLATION',
        message: `Block '${node.nodeId}' touch target ${node.minTouchTargetDp}dp < 48dp minimum.`,
        nodeId: node.nodeId,
      });
    }
    if (node.type === 'record_list' && (!node.emptyStateMessage || !node.emptyStateMessage.trim())) {
      issues.push({
        severity: 'warning',
        code: 'MISSING_EMPTY_STATE',
        message: `Record list '${node.nodeId}' should provide emptyStateMessage.`,
        nodeId: node.nodeId,
      });
    }
    if (!node.accessibilityLabel || !node.accessibilityLabel.trim()) {
      issues.push({
        severity: 'warning',
        code: 'ACCESSIBILITY_MISSING_LABEL',
        message: `Block '${node.nodeId}' has no custom accessibilityLabel; falling back to title.`,
        nodeId: node.nodeId,
      });
    }

    const nodeText = `${node.title || ''} ${node.body || ''}`;
    if (
      nodeText.includes('{{host.today.') &&
      !(manifest.requestedCapabilities || []).includes('plugin.projection.todaySummary')
    ) {
      issues.push({
        severity: 'error',
        code: 'CAPABILITY_MISMATCH',
        message: `Node '${node.nodeId}' uses today summary tokens without declaring 'plugin.projection.todaySummary'.`,
        nodeId: node.nodeId,
      });
    }
    if (
      nodeText.includes('{{host.timeblock.') &&
      !(manifest.requestedCapabilities || []).includes('plugin.projection.timeBlockSummary')
    ) {
      issues.push({
        severity: 'error',
        code: 'CAPABILITY_MISMATCH',
        message: `Node '${node.nodeId}' uses timeblock summary tokens without declaring 'plugin.projection.timeBlockSummary'.`,
        nodeId: node.nodeId,
      });
    }

    if (node.hostCommand) {
      const cmd = node.hostCommand;
      const combinedCmdText = `${cmd.label || ''} ${cmd.title || ''} ${cmd.summary || ''} ${cmd.targetRoute || ''}`;
      if (/\b(alarm|directboot|room|keystore|pin_lock|backup|sql)\b/i.test(combinedCmdText)) {
        issues.push({
          severity: 'error',
          code: 'FORBIDDEN_HOST_COMMAND',
          message: `Host command on '${node.nodeId}' references a protected host subsystem.`,
          nodeId: node.nodeId,
        });
      }
      if (cmd.commandType !== 'queue_suggestion' && cmd.commandType !== 'open_host_route') {
        issues.push({
          severity: 'error',
          code: 'INVALID_HOST_COMMAND_TYPE',
          message: `Unsupported hostCommand.commandType '${cmd.commandType}' on '${node.nodeId}'.`,
          nodeId: node.nodeId,
        });
      } else if (cmd.commandType === 'queue_suggestion') {
        if (!(manifest.requestedCapabilities || []).includes('plugin.command.queueSuggestion')) {
          issues.push({
            severity: 'error',
            code: 'CAPABILITY_MISMATCH',
            message: `Node '${node.nodeId}' hostCommand uses queue_suggestion without 'plugin.command.queueSuggestion'.`,
            nodeId: node.nodeId,
          });
        }
      } else if (cmd.commandType === 'open_host_route') {
        if (!cmd.targetRoute || !['today', 'timeblocking', 'growth', 'insights', 'settings'].includes(cmd.targetRoute)) {
          issues.push({
            severity: 'error',
            code: 'INVALID_HOST_ROUTE',
            message: `Node '${node.nodeId}' hostCommand route '${cmd.targetRoute}' is not allowlisted.`,
            nodeId: node.nodeId,
          });
        }
        if (!(manifest.requestedCapabilities || []).includes('plugin.command.openHostRoute')) {
          issues.push({
            severity: 'error',
            code: 'CAPABILITY_MISMATCH',
            message: `Node '${node.nodeId}' hostCommand uses open_host_route without 'plugin.command.openHostRoute'.`,
            nodeId: node.nodeId,
          });
        }
      }
      if (
        combinedCmdText.includes('{{host.today.') &&
        !(manifest.requestedCapabilities || []).includes('plugin.projection.todaySummary')
      ) {
        issues.push({
          severity: 'error',
          code: 'CAPABILITY_MISMATCH',
          message: `Node '${node.nodeId}' hostCommand uses today summary tokens without declaring 'plugin.projection.todaySummary'.`,
          nodeId: node.nodeId,
        });
      }
      if (
        combinedCmdText.includes('{{host.timeblock.') &&
        !(manifest.requestedCapabilities || []).includes('plugin.projection.timeBlockSummary')
      ) {
        issues.push({
          severity: 'error',
          code: 'CAPABILITY_MISMATCH',
          message: `Node '${node.nodeId}' hostCommand uses timeblock summary tokens without declaring 'plugin.projection.timeBlockSummary'.`,
          nodeId: node.nodeId,
        });
      }
    }

    if (node.visibilityCondition) {
      const vc = node.visibilityCondition;
      if (!varMap.has(vc.variableKey)) {
        issues.push({
          severity: 'error',
          code: 'UNKNOWN_CONDITION_VAR',
          message: `Visibility condition references unknown variable '${vc.variableKey}'.`,
          nodeId: node.nodeId,
        });
      }
      if (!['equals', 'not_equals', 'non_empty'].includes(vc.operator)) {
        issues.push({
          severity: 'error',
          code: 'UNKNOWN_CONDITION_OPERATOR',
          message: `Unknown condition operator '${vc.operator}'.`,
          nodeId: node.nodeId,
        });
      }
    }

    for (const f of node.fields || []) {
      const declaredVar = varMap.get(f.targetVariable);
      if (!declaredVar) {
        issues.push({
          severity: 'error',
          code: 'UNKNOWN_FIELD_VAR',
          message: `Field '${f.label}' targets undeclared variable '${f.targetVariable}'.`,
          nodeId: node.nodeId,
        });
      } else if (declaredVar.type !== f.valueType) {
        issues.push({
          severity: 'error',
          code: 'FIELD_TYPE_MISMATCH',
          message: `Field '${f.label}' type '${f.valueType}' mismatches variable '${f.targetVariable}' type '${declaredVar.type}'.`,
          nodeId: node.nodeId,
        });
      }
      if (
        f.valueType === 'enum' &&
        (!Array.isArray(f.enumOptions) || f.enumOptions.length === 0) &&
        (!declaredVar || !Array.isArray(declaredVar.enumOptions) || declaredVar.enumOptions.length === 0)
      ) {
        issues.push({
          severity: 'error',
          code: 'EMPTY_ENUM_OPTIONS',
          message: `Enum field '${f.label}' must define allowed options.`,
          nodeId: node.nodeId,
        });
      }
    }
  }

  // Container parent-child hierarchy checks
  for (const node of nodes) {
    const pid = node.parentId;
    if (!pid) continue;
    if (pid === node.nodeId) {
      issues.push({
        severity: 'error',
        code: 'SELF_LOOP',
        message: `Block '${node.nodeId}' cannot be its own container parent.`,
        nodeId: node.nodeId,
      });
    } else {
      const parent = nodeMap.get(pid);
      if (!parent) {
        issues.push({
          severity: 'error',
          code: 'ORPHANED_NODE',
          message: `Block '${node.nodeId}' references missing parentId '${pid}'.`,
          nodeId: node.nodeId,
        });
      } else if (parent.type !== 'container') {
        issues.push({
          severity: 'error',
          code: 'INVALID_PARENT_CHILD',
          message: `Block '${node.nodeId}' parent '${pid}' is '${parent.type}' instead of Section Container.`,
          nodeId: node.nodeId,
        });
      } else {
        let cur: string | null | undefined = pid;
        let hops = 1;
        const seen = new Set<string>([node.nodeId]);
        while (cur) {
          if (seen.has(cur)) {
            issues.push({
              severity: 'error',
              code: 'GRAPH_CYCLE_PROHIBITED',
              message: `Container nesting cycle detected involving '${node.nodeId}'.`,
              nodeId: node.nodeId,
            });
            break;
          }
          seen.add(cur);
          hops++;
          if (hops > quotas.maxGraphDepth) {
            issues.push({
              severity: 'error',
              code: 'GRAPH_DEPTH_EXCEEDED',
              message: `Container nesting depth (${hops}) exceeds maxGraphDepth=${quotas.maxGraphDepth}.`,
              nodeId: node.nodeId,
            });
            break;
          }
          cur = nodeMap.get(cur)?.parentId;
        }
      }
    }
  }

  // Edges & DAG depth
  const edgeIds = new Set<string>();
  const adj = new Map<string, string[]>();
  for (const edge of connections) {
    if (edgeIds.has(edge.edgeId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_EDGE_ID', message: `Duplicate connection ID '${edge.edgeId}'.` });
    }
    edgeIds.add(edge.edgeId);
    const src = nodeMap.get(edge.fromNodeId);
    const dst = nodeMap.get(edge.toNodeId);
    if (!src || !dst) {
      issues.push({
        severity: 'error',
        code: 'BROKEN_CONNECTION',
        message: `Connection '${edge.edgeId}' references missing node.`,
        nodeId: edge.fromNodeId,
      });
      continue;
    }
    if (edge.fromNodeId === edge.toNodeId) {
      issues.push({ severity: 'error', code: 'SELF_LOOP', message: `Self-loop rejected on '${edge.fromNodeId}'.`, nodeId: edge.fromNodeId });
    }
    if (!(ALLOWED_VALUE_TYPES as readonly string[]).includes(edge.dataType)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_EDGE_TYPE', message: `Invalid connection data type '${edge.dataType}'.` });
    }
    const dstVar = dst.targetVariable ? varMap.get(dst.targetVariable) : undefined;
    if (dstVar && dstVar.type !== edge.dataType) {
      issues.push({
        severity: 'error',
        code: 'PORT_TYPE_MISMATCH',
        message: `Connection '${edge.edgeId}' sends '${edge.dataType}' into '${dst.nodeId}' expecting '${dstVar.type}'.`,
        nodeId: dst.nodeId,
      });
    }
    const list = adj.get(edge.fromNodeId) || [];
    list.push(edge.toNodeId);
    adj.set(edge.fromNodeId, list);
  }

  const nodeIds = Array.from(nodeMap.keys());
  if (hasDirectedCycle(nodeIds, adj)) {
    issues.push({
      severity: 'error',
      code: 'GRAPH_CYCLE_PROHIBITED',
      message: 'Cyclic graph connections are forbidden (DAG only).',
    });
  } else {
    const depth = computeMaxDagDepth(nodeIds, adj);
    if (depth > quotas.maxGraphDepth) {
      issues.push({
        severity: 'error',
        code: 'GRAPH_DEPTH_EXCEEDED',
        message: `Graph depth (${depth}) exceeds maxGraphDepth=${quotas.maxGraphDepth}.`,
      });
    }
  }
}
