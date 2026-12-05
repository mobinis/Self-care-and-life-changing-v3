import {
  APPROVED_HOST_NAVIGATION_ROUTES,
  createHostCompatibilityProfile,
  PLUGIN_CAPABILITY_REGISTRY,
  PLUGIN_NODE_TYPE_LABELS,
  type HostCompatibilityProfile,
  type PluginDocument,
  type PluginManifest,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginValidationIssue,
  type PluginValidationReport,
  type PluginValueTypeId,
  type PluginVariableDef,
} from './pluginSchema';
import {
  decodeUtf8Strict,
  isForbiddenArtifactPath,
  normalizePluginPath,
  sha256Hex,
} from './pluginZip';

const PLUGIN_ID_RE = /^[a-z0-9]+(\.[a-z0-9_]+){1,7}$/;
const SEMVER_RE = /^\d+\.\d+\.\d+$/;
const VAR_KEY_RE = /^[a-z][a-z0-9_]{0,39}$/;
const VALUE_TYPES = new Set<PluginValueTypeId>(['text', 'number', 'boolean', 'duration_minutes']);

function stripSingleRootWrapper(entries: Record<string, Uint8Array>): Record<string, Uint8Array> {
  if (entries['manifest.json']) return entries;
  const keys = Object.keys(entries);
  const topSegs = new Set(
    keys
      .map(k => {
        const idx = k.indexOf('/');
        return idx > 0 ? k.slice(0, idx) : null;
      })
      .filter((x): x is string => Boolean(x))
  );
  if (topSegs.size === 1 && keys.every(k => k.includes('/'))) {
    const prefix = `${Array.from(topSegs)[0]}/`;
    const unwrapped: Record<string, Uint8Array> = {};
    for (const [k, v] of Object.entries(entries)) {
      unwrapped[k.slice(prefix.length)] = v;
    }
    if (unwrapped['manifest.json']) return unwrapped;
  }
  return entries;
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
  return nodeIds.some(id => (state.get(id) || 0) === 0 && dfs(id));
}

export function validatePluginEntries(
  rawEntries: Record<string, Uint8Array>,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): PluginValidationReport {
  const issues: PluginValidationIssue[] = [];
  const rawKeys = Object.keys(rawEntries);
  if (rawKeys.length === 0) {
    return {
      valid: false,
      manifestSha256: '',
      issues: [{ severity: 'error', code: 'EMPTY_PACKAGE', message: 'Package contains no files.' }],
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }
  if (rawKeys.length > hostProfile.quotas.maxFileCount) {
    return {
      valid: false,
      manifestSha256: '',
      issues: [{
        severity: 'error',
        code: 'TOO_MANY_FILES',
        message: `Package has ${rawKeys.length} files (max ${hostProfile.quotas.maxFileCount}).`,
      }],
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }

  const stripped = stripSingleRootWrapper(rawEntries);
  const cleanEntries: Record<string, Uint8Array> = {};
  let totalBytes = 0;

  for (const [rawPath, bytes] of Object.entries(stripped)) {
    const norm = normalizePluginPath(rawPath);
    if (!norm) {
      return {
        valid: false,
        manifestSha256: '',
        issues: [{ severity: 'error', code: 'PATH_TRAVERSAL', message: `Unsafe path rejected: ${rawPath}` }],
        isDevelopmentWarningRequired: true,
        dataEffectSummary: '',
      };
    }
    if (Object.prototype.hasOwnProperty.call(cleanEntries, norm)) {
      return {
        valid: false,
        manifestSha256: '',
        issues: [{ severity: 'error', code: 'DUPLICATE_PATH', message: `Duplicate entry path rejected: ${norm}` }],
        isDevelopmentWarningRequired: true,
        dataEffectSummary: '',
      };
    }
    if (isForbiddenArtifactPath(norm)) {
      return {
        valid: false,
        manifestSha256: '',
        issues: [{ severity: 'error', code: 'FORBIDDEN_ARTIFACT', message: `Executable, script, or protected binary rejected: ${norm}` }],
        isDevelopmentWarningRequired: true,
        dataEffectSummary: '',
      };
    }
    totalBytes += bytes.byteLength;
    if (totalBytes > hostProfile.quotas.maxPackageBytes) {
      return {
        valid: false,
        manifestSha256: '',
        issues: [{ severity: 'error', code: 'PACKAGE_TOO_LARGE', message: `Uncompressed package size exceeds ${hostProfile.quotas.maxPackageBytes} bytes.` }],
        isDevelopmentWarningRequired: true,
        dataEffectSummary: '',
      };
    }
    cleanEntries[norm] = bytes;
  }

  const manifestBytes = cleanEntries['manifest.json'];
  if (!manifestBytes) {
    return {
      valid: false,
      manifestSha256: '',
      issues: [{ severity: 'error', code: 'MISSING_MANIFEST', message: 'manifest.json is required at package root.' }],
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }
  const manifestText = decodeUtf8Strict(manifestBytes);
  if (!manifestText) {
    return {
      valid: false,
      manifestSha256: '',
      issues: [{ severity: 'error', code: 'INVALID_UTF8', message: 'manifest.json is not valid UTF-8.' }],
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }

  let manifest: PluginManifest;
  try {
    const parsed = JSON.parse(manifestText);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new Error('manifest.json must be a JSON object');
    }
    manifest = parsed as PluginManifest;
  } catch (err) {
    return {
      valid: false,
      manifestSha256: '',
      issues: [{ severity: 'error', code: 'MALFORMED_MANIFEST', message: `Malformed manifest.json: ${err instanceof Error ? err.message : 'parse error'}` }],
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }

  const manifestSha = sha256Hex(manifestBytes);

  if (!hostProfile.supportedPackageSchemaVersions.includes(manifest.schemaVersion)) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_SCHEMA', message: `Package schemaVersion=${manifest.schemaVersion} unsupported by host.` });
  }
  if (manifest.pluginApiVersion !== hostProfile.pluginApiVersion) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_API_VERSION', message: `pluginApiVersion=${manifest.pluginApiVersion} != host API v${hostProfile.pluginApiVersion}.` });
  }
  if (!PLUGIN_ID_RE.test(manifest.pluginId || '')) {
    issues.push({ severity: 'error', code: 'INVALID_PLUGIN_ID', message: `pluginId '${manifest.pluginId}' must be lowercase dot-separated identifier.` });
  }
  if (!SEMVER_RE.test(manifest.version || '') || typeof manifest.versionCode !== 'number' || manifest.versionCode < 1) {
    issues.push({ severity: 'error', code: 'INVALID_VERSION', message: `Manifest version '${manifest.version}' must be semver x.y.z with versionCode >= 1.` });
  }
  if (!manifest.displayName || !manifest.displayName.trim() || manifest.displayName.length > 80) {
    issues.push({ severity: 'error', code: 'INVALID_DISPLAY_NAME', message: 'Display name must be 1..80 characters.' });
  }
  if (
    typeof manifest.minHostVersionCode !== 'number' ||
    typeof manifest.maxHostVersionCode !== 'number' ||
    hostProfile.hostVersionCode < manifest.minHostVersionCode ||
    hostProfile.hostVersionCode > manifest.maxHostVersionCode
  ) {
    issues.push({ severity: 'error', code: 'HOST_INCOMPATIBLE', message: `Host v${hostProfile.hostVersionCode} outside compatible range.` });
  }
  if (!Array.isArray(manifest.targetSlots) || manifest.targetSlots.length === 0) {
    issues.push({ severity: 'error', code: 'MISSING_SLOTS', message: 'At least one target slot is required.' });
  } else {
    for (const slot of manifest.targetSlots) {
      if (!hostProfile.availableSlots.includes(slot)) {
        issues.push({ severity: 'error', code: 'UNKNOWN_SLOT', message: `Unknown target slot: ${slot}` });
      }
    }
  }
  for (const cap of manifest.requestedCapabilities || []) {
    if (!hostProfile.availableCapabilities.includes(cap as any)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_CAPABILITY', message: `Capability '${cap}' is not in host allowlist.` });
    }
  }

  const docPath = normalizePluginPath(manifest.entryDocument || 'document.json');
  const docBytes = docPath ? cleanEntries[docPath] : undefined;
  if (!docPath || !docBytes) {
    issues.push({ severity: 'error', code: 'MISSING_DOCUMENT', message: `Entry document missing or unsafe: ${manifest.entryDocument}` });
    return {
      valid: false,
      manifest,
      manifestSha256: manifestSha,
      issues,
      isDevelopmentWarningRequired: !manifest.provenance || manifest.provenance === 'local_unsigned_dev',
      dataEffectSummary: '',
    };
  }
  const docText = decodeUtf8Strict(docBytes);
  if (!docText) {
    issues.push({ severity: 'error', code: 'INVALID_UTF8', message: `${docPath} is not valid UTF-8.` });
    return {
      valid: false,
      manifest,
      manifestSha256: manifestSha,
      issues,
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }

  let document: PluginDocument;
  try {
    const parsedDoc = JSON.parse(docText);
    if (!parsedDoc || typeof parsedDoc !== 'object' || Array.isArray(parsedDoc)) {
      throw new Error('document.json must be a JSON object');
    }
    document = {
      schemaVersion: Number(parsedDoc.schemaVersion ?? 1),
      variables: Array.isArray(parsedDoc.variables) ? parsedDoc.variables : [],
      nodes: Array.isArray(parsedDoc.nodes) ? parsedDoc.nodes : [],
      connections: Array.isArray(parsedDoc.connections) ? parsedDoc.connections : [],
    };
  } catch (err) {
    issues.push({ severity: 'error', code: 'MALFORMED_DOCUMENT', message: `Malformed ${docPath}: ${err instanceof Error ? err.message : 'parse error'}` });
    return {
      valid: false,
      manifest,
      manifestSha256: manifestSha,
      issues,
      isDevelopmentWarningRequired: true,
      dataEffectSummary: '',
    };
  }

  // Integrity check against SHA256SUMS.json
  const integrityPath = normalizePluginPath(manifest.integrityFile || 'SHA256SUMS.json');
  if (!integrityPath) {
    issues.push({ severity: 'error', code: 'INVALID_INTEGRITY_PATH', message: 'Unsafe integrityFile path.' });
  } else {
    const sumBytes = cleanEntries[integrityPath];
    if (!sumBytes) {
      issues.push({ severity: 'error', code: 'MISSING_INTEGRITY', message: `Integrity file missing: ${integrityPath}` });
    } else {
      const sumText = decodeUtf8Strict(sumBytes);
      if (!sumText) {
        issues.push({ severity: 'error', code: 'INVALID_UTF8', message: `${integrityPath} is not valid UTF-8.` });
      } else {
        try {
          const sumMap = JSON.parse(sumText) as Record<string, string>;
          if (!sumMap || typeof sumMap !== 'object' || Array.isArray(sumMap)) {
            throw new Error('Integrity map must be object');
          }
          for (const [rel, expected] of Object.entries(sumMap)) {
            const fileBytes = cleanEntries[rel];
            if (!fileBytes) {
              issues.push({ severity: 'error', code: 'INTEGRITY_MISSING_FILE', message: `Hashed file missing: ${rel}` });
              continue;
            }
            const actual = sha256Hex(fileBytes);
            if (actual !== String(expected).toLowerCase()) {
              issues.push({ severity: 'error', code: 'SHA256_MISMATCH', message: `Integrity hash mismatch for ${rel}.` });
            }
          }
          for (const rel of Object.keys(cleanEntries)) {
            if (rel !== integrityPath && !Object.prototype.hasOwnProperty.call(sumMap, rel)) {
              issues.push({ severity: 'error', code: 'UNHASHED_FILE', message: `Package entry missing from ${integrityPath}: ${rel}` });
            }
          }
        } catch {
          issues.push({ severity: 'error', code: 'MALFORMED_INTEGRITY', message: `${integrityPath} must be valid JSON object.` });
        }
      }
    }
  }

  validateDocumentGraph(manifest, document, hostProfile, issues);

  const hasError = issues.some(i => i.severity === 'error');
  const writeCount = document.nodes.filter(n => n.type === 'form' || n.type === 'state_write' || n.type === 'variable_set').length;
  const hostActionCount = document.nodes.filter(n => n.type === 'host_action').length;
  const capsSummary = (manifest.requestedCapabilities || []).join(', ') || 'none';
  return {
    valid: !hasError,
    manifest,
    document,
    manifestSha256: manifestSha,
    issues,
    isDevelopmentWarningRequired: !manifest.provenance || manifest.provenance === 'local_unsigned_dev',
    dataEffectSummary: `Isolated storage: ${writeCount} write block(s); Host reflection actions: ${hostActionCount}; Capabilities: ${capsSummary}.`,
  };
}

export function validateDocumentGraph(
  manifest: PluginManifest,
  document: PluginDocument,
  hostProfile: HostCompatibilityProfile,
  issues: PluginValidationIssue[]
): void {
  const { quotas } = hostProfile;
  if (!hostProfile.supportedPackageSchemaVersions.includes(document.schemaVersion)) {
    issues.push({ severity: 'error', code: 'UNSUPPORTED_DOC_SCHEMA', message: `Document schemaVersion=${document.schemaVersion} unsupported.` });
  }
  if (document.variables.length > quotas.maxVariableCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_VARIABLES', message: `Variable count exceeds ${quotas.maxVariableCount}.` });
  }
  if (document.nodes.length > quotas.maxNodeCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_NODES', message: `Node count exceeds ${quotas.maxNodeCount}.` });
  }
  if (document.connections.length > quotas.maxEdgeCount) {
    issues.push({ severity: 'error', code: 'TOO_MANY_EDGES', message: `Connection count exceeds ${quotas.maxEdgeCount}.` });
  }

  const varMap = new Map<string, PluginVariableDef>();
  for (const v of document.variables) {
    if (!VAR_KEY_RE.test(v.key || '')) {
      issues.push({ severity: 'error', code: 'INVALID_VAR_KEY', message: `Invalid variable key '${v.key}'.` });
    } else if (varMap.has(v.key)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_VAR', message: `Duplicate variable '${v.key}'.` });
    } else {
      varMap.set(v.key, v);
    }
    if (!VALUE_TYPES.has(v.type)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_VAR_TYPE', message: `Unknown type '${v.type}' on ${v.key}.` });
    }
  }

  const nodeMap = new Map<string, PluginNodeDef>();
  for (const node of document.nodes) {
    if (!node.nodeId || !node.nodeId.trim()) {
      issues.push({ severity: 'error', code: 'EMPTY_NODE_ID', message: 'Every node needs a non-empty nodeId.' });
    } else if (nodeMap.has(node.nodeId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_NODE_ID', message: `Duplicate nodeId '${node.nodeId}'.`, nodeId: node.nodeId });
    } else {
      nodeMap.set(node.nodeId, node);
    }

    if (!hostProfile.supportedNodeTypes.includes(node.type as PluginNodeTypeId) || !PLUGIN_NODE_TYPE_LABELS[node.type as PluginNodeTypeId]) {
      issues.push({ severity: 'error', code: 'UNKNOWN_NODE_TYPE', message: `Unsupported node type '${node.type}'.`, nodeId: node.nodeId });
    }
    if (!node.title || !node.title.trim()) {
      issues.push({ severity: 'error', code: 'EMPTY_NODE_TITLE', message: `Block '${node.nodeId}' must have a title.`, nodeId: node.nodeId });
    }
    if ((node.title?.length || 0) + (node.body?.length || 0) > quotas.maxPayloadStringChars) {
      issues.push({ severity: 'error', code: 'NODE_TEXT_TOO_LARGE', message: 'Block text exceeds character budget.', nodeId: node.nodeId });
    }
    if (node.capabilityRequired) {
      if (!Object.prototype.hasOwnProperty.call(PLUGIN_CAPABILITY_REGISTRY, node.capabilityRequired)) {
        issues.push({ severity: 'error', code: 'UNKNOWN_CAPABILITY', message: `Node requires unknown capability '${node.capabilityRequired}'.`, nodeId: node.nodeId });
      } else if (!(manifest.requestedCapabilities || []).includes(node.capabilityRequired)) {
        issues.push({ severity: 'error', code: 'UNDECLARED_CAPABILITY', message: `Node '${node.nodeId}' uses '${node.capabilityRequired}' without declaring it in manifest.`, nodeId: node.nodeId });
      }
    }
    if (node.type === 'navigate') {
      const route = node.targetRoute || '';
      if (!APPROVED_HOST_NAVIGATION_ROUTES.includes(route as any)) {
        issues.push({ severity: 'error', code: 'DISALLOWED_NAV_ROUTE', message: `Navigate block route '${route}' is outside approved host routes.`, nodeId: node.nodeId });
      }
    }
    for (const f of node.fields || []) {
      const declaredVar = varMap.get(f.targetVariable);
      if (!declaredVar) {
        issues.push({ severity: 'error', code: 'UNKNOWN_FIELD_VAR', message: `Field '${f.label}' targets undeclared variable '${f.targetVariable}'.`, nodeId: node.nodeId });
      } else if (declaredVar.type !== f.valueType) {
        issues.push({ severity: 'error', code: 'FIELD_TYPE_MISMATCH', message: `Field '${f.label}' type '${f.valueType}' mismatches variable '${f.targetVariable}' type '${declaredVar.type}'.`, nodeId: node.nodeId });
      }
    }
  }

  const edgeIds = new Set<string>();
  const adj = new Map<string, string[]>();
  for (const edge of document.connections) {
    if (edgeIds.has(edge.edgeId)) {
      issues.push({ severity: 'error', code: 'DUPLICATE_EDGE_ID', message: `Duplicate connection ID '${edge.edgeId}'.` });
    }
    edgeIds.add(edge.edgeId);
    const src = nodeMap.get(edge.fromNodeId);
    const dst = nodeMap.get(edge.toNodeId);
    if (!src || !dst) {
      issues.push({ severity: 'error', code: 'BROKEN_CONNECTION', message: `Connection '${edge.edgeId}' references missing node.`, nodeId: edge.fromNodeId });
      continue;
    }
    if (edge.fromNodeId === edge.toNodeId) {
      issues.push({ severity: 'error', code: 'SELF_LOOP', message: `Self-loop rejected on '${edge.fromNodeId}'.`, nodeId: edge.fromNodeId });
    }
    if (!VALUE_TYPES.has(edge.dataType as PluginValueTypeId)) {
      issues.push({ severity: 'error', code: 'UNKNOWN_EDGE_TYPE', message: `Invalid connection data type '${edge.dataType}'.` });
    }
    const dstVar = dst.targetVariable ? varMap.get(dst.targetVariable) : undefined;
    if (dstVar && dstVar.type !== edge.dataType) {
      issues.push({ severity: 'error', code: 'PORT_TYPE_MISMATCH', message: `Connection '${edge.edgeId}' sends '${edge.dataType}' into '${dst.nodeId}' expecting '${dstVar.type}'.`, nodeId: dst.nodeId });
    }
    const list = adj.get(edge.fromNodeId) || [];
    list.push(edge.toNodeId);
    adj.set(edge.fromNodeId, list);
  }

  if (hasDirectedCycle(Array.from(nodeMap.keys()), adj)) {
    issues.push({ severity: 'error', code: 'GRAPH_CYCLE_PROHIBITED', message: 'Cyclic graph connections are forbidden (DAG only).' });
  }
}
