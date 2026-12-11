import {
  ALLOWED_PLUGIN_CAPABILITIES,
  createHostCompatibilityProfile,
  isExplicitlyDeniedCapability,
  NODE_DEFAULT_CAPABILITIES,
  PLUGIN_NODE_TYPE_LABELS,
  quotasForTier,
  sanitizeUserText,
  type HostCompatibilityProfile,
  type PluginActionExecutionContext,
  type PluginCapabilityId,
  type PluginDocument,
  type PluginExecutionResult,
  type PluginInstanceState,
  type PluginManifest,
  type PluginNodeTypeId,
  type PluginRecordItem,
  type PluginRenderedNode,
  type PluginRenderResult,
  type PluginVisibilityCondition,
} from './pluginSchema';
import {
  DeterministicRuleDistiller,
  PluginWikiLinkEngine,
} from './pluginTier2Engine';
import { sha256Hex } from './pluginZip';

const TEMPLATE_PLACEHOLDER_RE = /\{\{\s*([a-zA-Z0-9_.]+)\s*\}\}/g;

export interface BrokerAuthorizationResult {
  allowed: boolean;
  capability: string;
  reason: string;
}

export function authorizeCapability(
  manifest: PluginManifest,
  approvedCapabilities: Set<string>,
  requiredCapability?: string | null
): BrokerAuthorizationResult {
  if (!requiredCapability || !requiredCapability.trim()) {
    return {
      allowed: false,
      capability: '',
      reason: 'Deny-by-default: missing required capability declaration.',
    };
  }
  if (
    isExplicitlyDeniedCapability(requiredCapability) ||
    !(ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(requiredCapability)
  ) {
    return {
      allowed: false,
      capability: requiredCapability,
      reason: `Capability '${requiredCapability}' is denied by host security policy.`,
    };
  }
  if (!manifest.requestedCapabilities.includes(requiredCapability)) {
    return {
      allowed: false,
      capability: requiredCapability,
      reason: `Capability '${requiredCapability}' was not declared in manifest.requestedCapabilities.`,
    };
  }
  if (!approvedCapabilities.has(requiredCapability)) {
    return {
      allowed: false,
      capability: requiredCapability,
      reason: `Permission '${requiredCapability}' has not been granted by user.`,
    };
  }
  return {
    allowed: true,
    capability: requiredCapability,
    reason: 'Authorized by host capability broker.',
  };
}

export function filterSafeGrantSet(
  manifest: PluginManifest,
  userApprovedCapabilities: Iterable<string>
): PluginCapabilityId[] {
  const safe: PluginCapabilityId[] = [];
  const seen = new Set<string>();
  for (const cap of userApprovedCapabilities) {
    if (seen.has(cap)) continue;
    if (
      (ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(cap) &&
      !isExplicitlyDeniedCapability(cap) &&
      manifest.requestedCapabilities.includes(cap)
    ) {
      seen.add(cap);
      safe.push(cap as PluginCapabilityId);
    }
  }
  return safe;
}

function evaluateVisibilityCondition(
  cond: PluginVisibilityCondition,
  vars: Record<string, string>
): boolean {
  const actual = vars[cond.variableKey] ?? '';
  switch (cond.operator) {
    case 'equals':
      return actual === cond.expectedValue;
    case 'not_equals':
      return actual !== cond.expectedValue;
    case 'non_empty':
      return actual.trim().length > 0;
    default:
      return false;
  }
}

function resolveTemplate(raw: string, vars: Record<string, string>): string {
  if (!raw || !raw.includes('{{')) return raw || '';
  return raw.replace(TEMPLATE_PLACEHOLDER_RE, (match, key: string) => {
    if (key.startsWith('host.')) return match;
    return vars[key] ?? '';
  });
}

/**
 * Pure bounded deterministic declarative interpreter (parity with native PluginInterpreter):
 * - Zero dynamic code, zero reflection/eval/WebView, zero host read/write/navigation, zero network.
 * - Deterministic timestamps supplied explicitly via execution context.
 */
export function renderPluginDocument(
  manifest: PluginManifest,
  document: PluginDocument,
  instanceState: PluginInstanceState,
  approvedCapabilities: Set<string>,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
  isCancelled: () => boolean = () => false
): PluginRenderResult {
  const startMs = Date.now();
  const quotas = quotasForTier(manifest.tier ?? 1, hostProfile.quotas);
  const availableRoutes = document.routes ?? [];

  if (isCancelled()) {
    return {
      ok: false,
      visibleNodes: [],
      resolvedVariables: {},
      recordCollections: {},
      activeRouteId: 'main',
      availableRoutes,
      routeStack: [],
      errorMessage: 'Render cancelled before starting.',
    };
  }

  if (document.nodes.length > quotas.maxNodeCount) {
    return {
      ok: false,
      visibleNodes: [],
      resolvedVariables: {},
      recordCollections: {},
      activeRouteId: 'main',
      availableRoutes,
      routeStack: [],
      errorMessage: `Graph exceeds max node budget (${quotas.maxNodeCount}).`,
    };
  }

  const resolvedVariables: Record<string, string> = {};
  for (const v of document.variables.slice(0, quotas.maxVariableCount)) {
    resolvedVariables[v.key] = instanceState.values[v.key] ?? v.defaultValue ?? '';
  }
  const runtimePreserveKeys = [
    'distill_output',
    'distill_notice',
    'last_timer_minutes',
    'last_timer_completed_at',
    'search_query',
  ];
  for (const key of runtimePreserveKeys) {
    if (
      !Object.prototype.hasOwnProperty.call(resolvedVariables, key) &&
      typeof instanceState.values[key] === 'string'
    ) {
      resolvedVariables[key] = instanceState.values[key];
    }
  }
  for (const [key, val] of Object.entries(instanceState.values ?? {})) {
    if (Object.keys(resolvedVariables).length >= quotas.maxVariableCount) break;
    if (!Object.prototype.hasOwnProperty.call(resolvedVariables, key) && typeof val === 'string') {
      resolvedVariables[key] = val;
    }
  }

  const routeIds = new Set(availableRoutes.map((r) => r.routeId));
  const activeRouteId =
    routeIds.size > 0
      ? instanceState.activeRouteId && routeIds.has(instanceState.activeRouteId)
        ? instanceState.activeRouteId
        : availableRoutes[0].routeId
      : 'main';

  const metadataAllowed = authorizeCapability(
    manifest,
    approvedCapabilities,
    'plugin.metadata'
  ).allowed;

  const metaValues: Record<string, string> = { ...resolvedVariables };
  if (metadataAllowed) {
    metaValues['plugin.displayName'] = manifest.displayName;
    metaValues['plugin.version'] = manifest.version;
    metaValues['plugin.id'] = manifest.pluginId;
  }

  const ordered = [...document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const visibleNodes: PluginRenderedNode[] = [];

  let steps = 0;
  for (const node of ordered) {
    if (isCancelled()) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        recordCollections: {},
        activeRouteId,
        availableRoutes,
        routeStack: instanceState.routeStack ?? [],
        errorMessage: 'Render cancelled cleanly.',
      };
    }
    steps++;
    if (steps > quotas.maxLoopIterations) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        recordCollections: {},
        activeRouteId,
        availableRoutes,
        routeStack: instanceState.routeStack ?? [],
        errorMessage: 'Interpreter loop budget exceeded.',
      };
    }
    if (Date.now() - startMs > quotas.maxExecutionMs) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        recordCollections: {},
        activeRouteId,
        availableRoutes,
        routeStack: instanceState.routeStack ?? [],
        errorMessage: `Interpreter execution budget exceeded (${quotas.maxExecutionMs}ms).`,
      };
    }

    if (!Object.prototype.hasOwnProperty.call(PLUGIN_NODE_TYPE_LABELS, node.type)) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        recordCollections: {},
        activeRouteId,
        availableRoutes,
        routeStack: instanceState.routeStack ?? [],
        errorMessage: `Unknown node type rejected cleanly: ${node.type}`,
      };
    }

    if (routeIds.size > 0 && (node.routeId ?? availableRoutes[0]?.routeId ?? 'main') !== activeRouteId) {
      continue;
    }

    if (
      node.visibilityCondition &&
      !evaluateVisibilityCondition(node.visibilityCondition, resolvedVariables)
    ) {
      continue;
    }

    const nodeType = node.type as PluginNodeTypeId;
    const reqCap = node.capabilityRequired ?? NODE_DEFAULT_CAPABILITIES[nodeType];
    const auth =
      reqCap !== null && reqCap !== undefined
        ? authorizeCapability(manifest, approvedCapabilities, reqCap)
        : { allowed: true, capability: '', reason: 'No special capability' };

    const resolvedTitle = sanitizeUserText(
      resolveTemplate(node.title, metaValues),
      quotas.maxPayloadStringChars
    );
    const resolvedBody = !auth.allowed
      ? `[Permission '${auth.capability}' not granted — tap Manage Plugins to approve]`
      : sanitizeUserText(resolveTemplate(node.body, metaValues), quotas.maxPayloadStringChars);

    visibleNodes.push({
      node,
      resolvedTitle,
      resolvedBody,
    });
  }

  const storageAllowed = authorizeCapability(
    manifest,
    approvedCapabilities,
    'plugin.storage'
  ).allowed;
  const recordCollections = storageAllowed ? instanceState.records ?? {} : {};

  let wikiCollection: string | null = null;
  for (const n of document.nodes) {
    if (n.type === 'wikilink_index' || (n.linkTargetCollection && n.linkTargetCollection.trim())) {
      wikiCollection = n.linkTargetCollection || n.recordCollection || null;
      if (wikiCollection) break;
    }
  }
  if (!wikiCollection && Object.prototype.hasOwnProperty.call(recordCollections, 'notes')) {
    wikiCollection = 'notes';
  }

  const wikiLinkIndex =
    storageAllowed && wikiCollection
      ? PluginWikiLinkEngine.buildIndex(recordCollections[wikiCollection] ?? [])
      : null;

  return {
    ok: true,
    visibleNodes,
    resolvedVariables,
    recordCollections,
    activeRouteId,
    availableRoutes,
    routeStack: instanceState.routeStack ?? [],
    wikiLinkIndex,
  };
}

export function navigatePluginRouteBack(
  currentState: PluginInstanceState,
  document: PluginDocument,
  nowEpochMs: number = Date.now()
): PluginExecutionResult {
  const availableRoutes = document.routes ?? [];
  const validRoutes = new Set(availableRoutes.map((r) => r.routeId));
  const currentStack = currentState.routeStack ?? [];
  const lastRoute = currentStack[currentStack.length - 1];
  const prevRoute =
    (lastRoute && (validRoutes.size === 0 || validRoutes.has(lastRoute)) ? lastRoute : null) ??
    availableRoutes[0]?.routeId ??
    'main';
  const nextStack = currentStack.length > 0 ? currentStack.slice(0, -1) : [];

  return {
    status: 'applied',
    reason: 'Navigated back inside isolated plugin routes.',
    nextState: {
      ...currentState,
      activeRouteId: prevRoute,
      routeStack: nextStack,
      routeArgs: {},
      updatedAtEpochMs: nowEpochMs,
    },
  };
}

export function executePluginNodeAction(
  manifest: PluginManifest,
  document: PluginDocument,
  currentState: PluginInstanceState,
  approvedCapabilities: Set<string>,
  nodeId: string,
  formInputs: Record<string, string>,
  context: PluginActionExecutionContext,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
  isCancelled: () => boolean = () => false
): PluginExecutionResult {
  const nowEpochMs = context.nowEpochMs ?? Date.now();
  if (context.cancelled || isCancelled()) {
    return {
      status: 'cancelled',
      reason: 'Action cancelled by user before committing.',
      nextState: currentState,
    };
  }
  if (context.pluginId !== manifest.pluginId || currentState.pluginId !== manifest.pluginId) {
    return {
      status: 'rejected',
      reason: 'Plugin namespace isolation mismatch.',
      nextState: currentState,
    };
  }
  if (context.correlationId && currentState.processedCorrelationIds.includes(context.correlationId)) {
    return {
      status: 'duplicate',
      reason: 'Duplicate submission prevented (idempotent key already committed).',
      nextState: currentState,
    };
  }
  if (nodeId === '__nav_back__') {
    return navigatePluginRouteBack(currentState, document, nowEpochMs);
  }
  if (nodeId === '__nav_route__') {
    const computeAuth = authorizeCapability(
      manifest,
      approvedCapabilities,
      'plugin.localComputation'
    );
    if (!computeAuth.allowed) {
      return { status: 'rejected', reason: computeAuth.reason, nextState: currentState };
    }
    const targetRoute = formInputs['targetRouteId']?.trim();
    const declaredIds = new Set((document.routes ?? []).map((r) => r.routeId));
    if (!targetRoute || declaredIds.size === 0 || !declaredIds.has(targetRoute)) {
      return {
        status: 'rejected',
        reason: `Undeclared plugin route '${targetRoute ?? ''}'.`,
        nextState: currentState,
      };
    }
    const currentRoute =
      currentState.activeRouteId ?? document.routes?.[0]?.routeId ?? 'main';
    if (targetRoute === currentRoute) {
      return {
        status: 'applied',
        reason: 'Already on requested plugin route.',
        nextState: currentState,
      };
    }
    const nextStack = [...(currentState.routeStack ?? []), currentRoute].slice(-16);
    return {
      status: 'applied',
      reason: `Navigated to isolated plugin route '${targetRoute}'.`,
      nextState: {
        ...currentState,
        activeRouteId: targetRoute,
        routeStack: nextStack,
        routeArgs: {},
        updatedAtEpochMs: nowEpochMs,
      },
    };
  }

  const quotas = quotasForTier(manifest.tier ?? 1, hostProfile.quotas);
  const node = document.nodes.find((n) => n.nodeId === nodeId);
  if (!node) {
    return {
      status: 'rejected',
      reason: `Target node '${nodeId}' not found.`,
      nextState: currentState,
    };
  }
  if (!Object.prototype.hasOwnProperty.call(PLUGIN_NODE_TYPE_LABELS, node.type)) {
    return {
      status: 'rejected',
      reason: `Unknown node type '${node.type}'.`,
      nextState: currentState,
    };
  }

  const nodeType = node.type as PluginNodeTypeId;
  const reqCap = node.capabilityRequired ?? NODE_DEFAULT_CAPABILITIES[nodeType];
  if (reqCap !== null && reqCap !== undefined) {
    const auth = authorizeCapability(manifest, approvedCapabilities, reqCap);
    if (!auth.allowed) {
      return { status: 'rejected', reason: auth.reason, nextState: currentState };
    }
  }

  const varMap = new Map(document.variables.map((v) => [v.key, v]));
  const nextValues: Record<string, string> = { ...(currentState.values ?? {}) };
  for (const v of document.variables) {
    if (!Object.prototype.hasOwnProperty.call(nextValues, v.key)) {
      nextValues[v.key] = v.defaultValue ?? '';
    }
  }

  if (nodeType === 'form' || nodeType === 'state_write') {
    const computeAuth = authorizeCapability(
      manifest,
      approvedCapabilities,
      'plugin.localComputation'
    );
    if (!computeAuth.allowed) {
      return { status: 'rejected', reason: computeAuth.reason, nextState: currentState };
    }

    for (const field of node.fields ?? []) {
      if (isCancelled()) {
        return {
          status: 'cancelled',
          reason: 'Action cancelled during input validation.',
          nextState: currentState,
        };
      }
      const rawTrimmed = (formInputs[field.targetVariable] ?? '').trim();
      if (field.required && !rawTrimmed) {
        return {
          status: 'rejected',
          reason: `${field.label} is required.`,
          nextState: currentState,
        };
      }
      const def = varMap.get(field.targetVariable);
      const maxCp = field.maxLength ?? def?.maxLength ?? quotas.maxPayloadStringChars;
      const unicodeCount = Array.from(rawTrimmed).length;
      if (unicodeCount > maxCp) {
        return {
          status: 'rejected',
          reason: `${field.label} exceeds maximum length (${unicodeCount}/${maxCp} characters).`,
          nextState: currentState,
        };
      }
      const raw = sanitizeUserText(rawTrimmed, maxCp);
      if (raw.length > 0 && field.valueType === 'enum') {
        const allowedOpts =
          field.enumOptions && field.enumOptions.length > 0
            ? field.enumOptions
            : def?.enumOptions ?? [];
        if (!allowedOpts.includes(raw)) {
          return {
            status: 'rejected',
            reason: `${field.label} must be one of: ${allowedOpts.join(', ')}.`,
            nextState: currentState,
          };
        }
      }
      if (raw.length > 0 && (field.valueType === 'number' || field.valueType === 'duration_minutes')) {
        const parsed = Number(raw);
        if (!Number.isFinite(parsed)) {
          return {
            status: 'rejected',
            reason: `${field.label} must be a valid number.`,
            nextState: currentState,
          };
        }
        if (def?.minNumber !== null && def?.minNumber !== undefined && parsed < def.minNumber) {
          return {
            status: 'rejected',
            reason: `${field.label} must be >= ${def.minNumber}.`,
            nextState: currentState,
          };
        }
        if (def?.maxNumber !== null && def?.maxNumber !== undefined && parsed > def.maxNumber) {
          return {
            status: 'rejected',
            reason: `${field.label} must be <= ${def.maxNumber}.`,
            nextState: currentState,
          };
        }
      }
      nextValues[field.targetVariable] = raw;
    }
  }

  // Propagate downstream DAG connections within maxGraphDepth
  const outgoing = document.connections
    .filter((edge) => edge.fromNodeId === node.nodeId)
    .slice(0, quotas.maxGraphDepth);
  for (const edge of outgoing) {
    const dst = document.nodes.find((n) => n.nodeId === edge.toNodeId);
    const dstVar = dst?.targetVariable;
    if (dstVar && Object.prototype.hasOwnProperty.call(nextValues, dstVar)) {
      nextValues[dstVar] = nextValues[dstVar] ?? '';
    }
  }

  const nextRecords: Record<string, PluginRecordItem[]> = {};
  for (const [k, list] of Object.entries(currentState.records ?? {})) {
    nextRecords[k] = [...list];
  }
  const nowIso = new Date(nowEpochMs).toISOString();
  let nextRouteId = currentState.activeRouteId ?? document.routes?.[0]?.routeId ?? 'main';
  let nextRouteStack = [...(currentState.routeStack ?? [])];
  let nextRouteArgs = { ...(currentState.routeArgs ?? {}) };

  switch (nodeType) {
    case 'form':
    case 'state_write': {
      const storageAuth = authorizeCapability(manifest, approvedCapabilities, 'plugin.storage');
      if (!storageAuth.allowed) {
        return { status: 'rejected', reason: storageAuth.reason, nextState: currentState };
      }
      const collection = node.recordCollection?.trim() || 'records';
      const existingList = nextRecords[collection] ?? [];
      nextRecords[collection] = existingList;
      if (
        context.correlationId &&
        existingList.some((r) => r.idempotencyKey === context.correlationId)
      ) {
        return {
          status: 'duplicate',
          reason: 'Record with this idempotency key already exists.',
          nextState: currentState,
        };
      }
      const fieldMap: Record<string, string> = {};
      const summaryParts: string[] = [];
      for (const f of node.fields ?? []) {
        const v = nextValues[f.targetVariable] ?? '';
        if (v.length > 0) {
          fieldMap[f.targetVariable] = v;
          summaryParts.push(`${f.label}: ${v}`);
        }
      }
      const rawTags = formInputs['tags']?.trim() || fieldMap['tags'] || '';
      const parsedTags = Array.from(
        new Set(
          rawTags
            .split(/[,;]/)
            .map((t) => sanitizeUserText(t.trim(), 40))
            .filter((t) => t.length > 0)
        )
      ).slice(0, 12);
      const extractedLinks = PluginWikiLinkEngine.extractTargetTitles(
        Object.values(fieldMap).join(' ')
      );
      const hash = sha256Hex(
        new TextEncoder().encode(`${context.correlationId}:${collection}:${existingList.length}`)
      ).slice(0, 8);
      const recId = `rec_${nowEpochMs}_${hash}`;
      const item: PluginRecordItem = {
        id: recId,
        pluginId: manifest.pluginId,
        schemaVersion: manifest.dataSchemaVersion,
        fields: fieldMap,
        summary: summaryParts.join(' • ') || node.title,
        createdAt: nowIso,
        updatedAt: nowIso,
        idempotencyKey: context.correlationId || recId,
        tags: parsedTags,
        isDraft:
          (formInputs['is_draft'] ?? '').toLowerCase() === 'true' ||
          (fieldMap['is_draft'] ?? '').toLowerCase() === 'true',
        isFavorite:
          (formInputs['is_favorite'] ?? '').toLowerCase() === 'true' ||
          (fieldMap['is_favorite'] ?? '').toLowerCase() === 'true',
        isArchived:
          (formInputs['is_archived'] ?? '').toLowerCase() === 'true' ||
          (fieldMap['is_archived'] ?? '').toLowerCase() === 'true',
        wikiLinks: extractedLinks,
        editHistoryCount: 1,
      };
      existingList.unshift(item);
      if (existingList.length > quotas.maxRecordsPerCollection) {
        return {
          status: 'rejected',
          reason: `Collection quota reached (${quotas.maxRecordsPerCollection} records).`,
          nextState: currentState,
        };
      }
      break;
    }

    case 'delete_record': {
      const storageAuth = authorizeCapability(manifest, approvedCapabilities, 'plugin.storage');
      if (!storageAuth.allowed) {
        return { status: 'rejected', reason: storageAuth.reason, nextState: currentState };
      }
      if ((node.requiresConfirmation ?? true) && !context.confirmed) {
        return {
          status: 'cancelled',
          reason: 'Deletion requires explicit confirmation.',
          nextState: currentState,
        };
      }
      const collection = node.recordCollection?.trim() || 'records';
      const targetId = context.targetRecordId ?? '';
      if (!targetId.trim()) {
        return {
          status: 'rejected',
          reason: 'Missing record ID to delete.',
          nextState: currentState,
        };
      }
      const list = nextRecords[collection];
      if (!list) {
        return {
          status: 'rejected',
          reason: "Record not found in this plugin's namespace.",
          nextState: currentState,
        };
      }
      const idx = list.findIndex((r) => r.id === targetId && r.pluginId === manifest.pluginId);
      if (idx < 0) {
        return {
          status: 'rejected',
          reason: `Delete blocked: record '${targetId}' does not belong to '${manifest.pluginId}'.`,
          nextState: currentState,
        };
      }
      list.splice(idx, 1);
      break;
    }

    case 'variable_set': {
      const tv = node.targetVariable;
      if (tv && tv.trim()) {
        nextValues[tv] = resolveTemplate(node.targetValue ?? '', nextValues);
      }
      break;
    }

    case 'confirmation': {
      if (!context.confirmed) {
        return {
          status: 'cancelled',
          reason: 'Confirmation not provided.',
          nextState: currentState,
        };
      }
      const tv = node.targetVariable;
      if (tv && tv.trim()) {
        nextValues[tv] = node.targetValue || 'confirmed';
      }
      break;
    }

    case 'navigate_route': {
      const targetRoute = formInputs['targetRouteId']?.trim() || node.targetRouteId;
      if (!targetRoute) {
        return { status: 'rejected', reason: 'Missing target route.', nextState: currentState };
      }
      const declaredIds = new Set((document.routes ?? []).map((r) => r.routeId));
      if (declaredIds.size > 0 && !declaredIds.has(targetRoute)) {
        return {
          status: 'rejected',
          reason: `Undeclared plugin route '${targetRoute}'.`,
          nextState: currentState,
        };
      }
      if (targetRoute !== nextRouteId) {
        nextRouteStack = [...nextRouteStack, nextRouteId].slice(-16);
        nextRouteId = targetRoute;
        const extraArgs: Record<string, string> = {};
        for (const [k, v] of Object.entries(formInputs)) {
          if (k !== 'targetRouteId') extraArgs[k] = v;
        }
        nextRouteArgs = { ...(node.targetRouteArgs ?? {}), ...extraArgs };
      }
      break;
    }

    case 'timer_countdown': {
      const boundedMin = Math.min(30, Math.max(1, node.timerMinutes ?? 5));
      nextValues['last_timer_minutes'] = String(boundedMin);
      nextValues['last_timer_completed_at'] = nowIso;
      break;
    }

    case 'search_bar': {
      const query = sanitizeUserText(formInputs['query'] ?? '', 120);
      const tv = node.targetVariable || 'search_query';
      nextValues[tv] = query;
      break;
    }

    case 'distill_note': {
      const src =
        formInputs['source_text']?.trim() ||
        formInputs['sourceText']?.trim() ||
        (node.sourceNodeId ? nextValues[node.sourceNodeId] : '')?.trim() ||
        nextValues['note']?.trim() ||
        nextValues['source_text'] ||
        '';
      if (!src.trim()) {
        return {
          status: 'rejected',
          reason: 'Enter note text before running deterministic rule distillation.',
          nextState: currentState,
        };
      }
      const distilled = DeterministicRuleDistiller.distill(src);
      nextValues['distill_output'] = sanitizeUserText(
        distilled.structuredMarkdown,
        quotas.maxPayloadStringChars
      );
      nextValues['distill_notice'] = DeterministicRuleDistiller.NON_AI_NOTICE;

      const targetCollection = node.recordCollection?.trim() || null;
      if (
        targetCollection &&
        authorizeCapability(manifest, approvedCapabilities, 'plugin.storage').allowed
      ) {
        const existingList = nextRecords[targetCollection] ?? [];
        nextRecords[targetCollection] = existingList;
        const hash = sha256Hex(
          new TextEncoder().encode(
            `${context.correlationId}:${targetCollection}:${existingList.length}`
          )
        ).slice(0, 8);
        const recId = `rec_${nowEpochMs}_${hash}`;
        existingList.unshift({
          id: recId,
          pluginId: manifest.pluginId,
          schemaVersion: manifest.dataSchemaVersion,
          fields: {
            title: formInputs['title']?.trim() || 'Distilled Note',
            distilled_summary: distilled.structuredMarkdown,
            method: DeterministicRuleDistiller.NON_AI_NOTICE,
          },
          summary: `${distilled.bullets.length} bullets • ${distilled.nextActions.length} actions • ${distilled.openQuestions.length} questions`,
          createdAt: nowIso,
          updatedAt: nowIso,
          idempotencyKey: context.correlationId || recId,
          tags: ['distilled', 'rule-based'],
          isDraft: false,
          isFavorite: false,
          isArchived: false,
          wikiLinks: distilled.wikiLinks,
          editHistoryCount: 1,
        });
      }
      break;
    }

    case 'wikilink_index': {
      const targetTitle = sanitizeUserText(formInputs['create_title'] ?? '', 120);
      if (targetTitle.length > 0) {
        const storageAuth = authorizeCapability(manifest, approvedCapabilities, 'plugin.storage');
        if (!storageAuth.allowed) {
          return { status: 'rejected', reason: storageAuth.reason, nextState: currentState };
        }
        const targetCol = node.linkTargetCollection || node.recordCollection || 'notes';
        const existingList = nextRecords[targetCol] ?? [];
        nextRecords[targetCol] = existingList;
        const item = PluginWikiLinkEngine.createNoteRecordForDanglingTarget({
          pluginId: manifest.pluginId,
          schemaVersion: manifest.dataSchemaVersion,
          targetTitle,
          paraCategory: formInputs['para_category']?.trim() || 'Resource',
          nowEpochMs,
          correlationId:
            context.correlationId || `wikilink_${nowEpochMs}_${existingList.length}`,
        });
        existingList.unshift(item);
        if (existingList.length > quotas.maxRecordsPerCollection) {
          return {
            status: 'rejected',
            reason: `Collection quota reached (${quotas.maxRecordsPerCollection} records).`,
            nextState: currentState,
          };
        }
      }
      break;
    }

    case 'card':
    case 'record_list':
    case 'container':
      break;
  }

  const updatedCorr = [...(currentState.processedCorrelationIds ?? []), context.correlationId]
    .filter((id) => Boolean(id && id.trim()))
    .slice(-128);

  return {
    status: 'applied',
    reason: 'Executed declaratively within plugin boundaries',
    nextState: {
      ...currentState,
      values: nextValues,
      records: nextRecords,
      processedCorrelationIds: updatedCorr,
      updatedAtEpochMs: nowEpochMs,
      activeRouteId: nextRouteId,
      routeStack: nextRouteStack,
      routeArgs: nextRouteArgs,
    },
  };
}
