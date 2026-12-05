import {
  APPROVED_HOST_NAVIGATION_ROUTES,
  createHostCompatibilityProfile,
  PLUGIN_NODE_TYPE_LABELS,
  type ApprovedHostNavigationRoute,
  type HostCompatibilityProfile,
  type HostMediatedIntent,
  type HostReadSnapshot,
  type PluginActionExecutionContext,
  type PluginDocument,
  type PluginExecutionResult,
  type PluginInstanceState,
  type PluginManifest,
  type PluginNodeTypeId,
  type PluginRenderedNode,
  type PluginRenderResult,
  type PluginVisibilityCondition,
} from './pluginSchema';

const TEMPLATE_PLACEHOLDER_RE = /\{\{\s*([a-zA-Z0-9_.]+)\s*\}\}/g;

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

function resolveTemplate(
  raw: string,
  vars: Record<string, string>,
  hostSnapshot: HostReadSnapshot,
  canReadHostToday: boolean
): string {
  if (!raw || !raw.includes('{{')) return raw || '';
  return raw.replace(TEMPLATE_PLACEHOLDER_RE, (_match, key: string) => {
    switch (key) {
      case 'host.today.openBlocks':
        return canReadHostToday ? String(hostSnapshot.openBlocksCount) : 'Redacted';
      case 'host.today.completedBlocks':
        return canReadHostToday ? String(hostSnapshot.completedBlocksCount) : 'Redacted';
      case 'host.today.plannedMinutes':
        return canReadHostToday ? String(hostSnapshot.plannedMinutes) : 'Redacted';
      case 'host.today.activeSystems':
        return canReadHostToday ? String(hostSnapshot.activeSystemsCount) : 'Redacted';
      case 'host.today.date':
        return canReadHostToday ? hostSnapshot.todayDateStr : 'Offline';
      default:
        return vars[key] ?? '';
    }
  });
}

const EMPTY_HOST_SNAPSHOT: HostReadSnapshot = {
  todayDateStr: '',
  openBlocksCount: 0,
  completedBlocksCount: 0,
  plannedMinutes: 0,
  activeSystemsCount: 0,
  activeHabitsCount: 0,
  activePillarsCount: 0,
  isOffline: true,
};

/**
 * Pure bounded declarative interpreter:
 * - Zero dynamic code, zero eval/Function/script/WebView, zero network or host vault mutation.
 * - Enforces node count, loop, string length, and execution time quotas.
 */
export function renderPluginDocument(
  manifest: PluginManifest,
  document: PluginDocument,
  instanceState: PluginInstanceState,
  approvedCapabilities: Set<string>,
  hostSnapshot: HostReadSnapshot,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): PluginRenderResult {
  const startMs = Date.now();
  const { quotas } = hostProfile;
  if (document.nodes.length > quotas.maxNodeCount) {
    return {
      ok: false,
      visibleNodes: [],
      resolvedVariables: {},
      listItems: {},
      errorMessage: `Graph exceeds max node budget (${quotas.maxNodeCount}).`,
    };
  }

  const resolvedVariables: Record<string, string> = {};
  for (const v of document.variables.slice(0, quotas.maxVariableCount)) {
    resolvedVariables[v.key] = instanceState.values[v.key] ?? v.defaultValue;
  }

  const canReadHostToday = approvedCapabilities.has('host.read.today_summary');
  const ordered = [...document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const visibleNodes: PluginRenderedNode[] = [];

  let steps = 0;
  for (const node of ordered) {
    steps++;
    if (steps > quotas.maxLoopIterations) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        listItems: {},
        errorMessage: 'Interpreter loop budget exceeded.',
      };
    }
    if (Date.now() - startMs > quotas.maxExecutionMs) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        listItems: {},
        errorMessage: `Interpreter execution budget exceeded (${quotas.maxExecutionMs}ms).`,
      };
    }
    if (!Object.prototype.hasOwnProperty.call(PLUGIN_NODE_TYPE_LABELS, node.type)) {
      return {
        ok: false,
        visibleNodes: [],
        resolvedVariables: {},
        listItems: {},
        errorMessage: `Unknown node type rejected cleanly: ${node.type}`,
      };
    }

    if (node.visibilityCondition && !evaluateVisibilityCondition(node.visibilityCondition, resolvedVariables)) {
      continue;
    }

    const reqCap = node.capabilityRequired;
    const resolvedTitle = resolveTemplate(node.title, resolvedVariables, hostSnapshot, canReadHostToday);
    const resolvedBody =
      reqCap && !approvedCapabilities.has(reqCap)
        ? `[Permission '${reqCap}' not granted — open Manage Plugins to approve]`
        : resolveTemplate(node.body, resolvedVariables, hostSnapshot, canReadHostToday);

    visibleNodes.push({
      node,
      resolvedTitle,
      resolvedBody,
    });
  }

  return {
    ok: true,
    visibleNodes,
    resolvedVariables,
    listItems: instanceState.lists || {},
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
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): PluginExecutionResult {
  if (context.cancelled) {
    return {
      status: 'cancelled',
      reason: 'Action cancelled by user before committing.',
      nextState: currentState,
      hostIntents: [],
    };
  }
  if (context.pluginId !== manifest.pluginId) {
    return {
      status: 'rejected',
      reason: 'Plugin ID mismatch.',
      nextState: currentState,
      hostIntents: [],
    };
  }
  if (context.correlationId && currentState.processedCorrelationIds.includes(context.correlationId)) {
    return {
      status: 'duplicate',
      reason: 'Action already recorded cleanly.',
      nextState: currentState,
      hostIntents: [],
    };
  }

  const node = document.nodes.find((n) => n.nodeId === nodeId);
  if (!node) {
    return {
      status: 'rejected',
      reason: `Target node '${nodeId}' not found.`,
      nextState: currentState,
      hostIntents: [],
    };
  }
  if (!Object.prototype.hasOwnProperty.call(PLUGIN_NODE_TYPE_LABELS, node.type)) {
    return {
      status: 'rejected',
      reason: `Unknown node type '${node.type}'.`,
      nextState: currentState,
      hostIntents: [],
    };
  }

  const reqCap = node.capabilityRequired;
  if (reqCap && !approvedCapabilities.has(reqCap)) {
    return {
      status: 'rejected',
      reason: `Permission denied: '${reqCap}' was not approved by user.`,
      nextState: currentState,
      hostIntents: [],
    };
  }

  const varMap = new Map(document.variables.map((v) => [v.key, v]));
  const nextValues: Record<string, string> = { ...(currentState.values || {}) };
  for (const v of document.variables) {
    if (nextValues[v.key] === undefined) {
      nextValues[v.key] = v.defaultValue;
    }
  }

  for (const field of node.fields || []) {
    const raw = (formInputs[field.targetVariable] ?? '').trim();
    if (field.required && !raw) {
      return {
        status: 'rejected',
        reason: `${field.label} is required.`,
        nextState: currentState,
        hostIntents: [],
      };
    }
    const def = varMap.get(field.targetVariable);
    if (raw && (field.valueType === 'number' || field.valueType === 'duration_minutes')) {
      const parsed = Number(raw);
      if (!Number.isFinite(parsed)) {
        return {
          status: 'rejected',
          reason: `${field.label} must be a valid number.`,
          nextState: currentState,
          hostIntents: [],
        };
      }
      if (typeof def?.minNumber === 'number' && parsed < def.minNumber) {
        return {
          status: 'rejected',
          reason: `${field.label} must be >= ${def.minNumber}.`,
          nextState: currentState,
          hostIntents: [],
        };
      }
      if (typeof def?.maxNumber === 'number' && parsed > def.maxNumber) {
        return {
          status: 'rejected',
          reason: `${field.label} must be <= ${def.maxNumber}.`,
          nextState: currentState,
          hostIntents: [],
        };
      }
    }
    if (raw.length > hostProfile.quotas.maxPayloadStringChars) {
      return {
        status: 'rejected',
        reason: `${field.label} exceeds max length.`,
        nextState: currentState,
        hostIntents: [],
      };
    }
    nextValues[field.targetVariable] = raw;
  }

  const outgoing = document.connections
    .filter((edge) => edge.fromNodeId === node.nodeId)
    .slice(0, hostProfile.quotas.maxGraphDepth);
  for (const edge of outgoing) {
    const dst = document.nodes.find((n) => n.nodeId === edge.toNodeId);
    const dstVar = dst?.targetVariable;
    if (dstVar && Object.prototype.hasOwnProperty.call(nextValues, dstVar)) {
      nextValues[dstVar] = nextValues[dstVar] ?? '';
    }
  }

  const nextLists: Record<string, string[]> = {};
  for (const [k, arr] of Object.entries(currentState.lists || {})) {
    nextLists[k] = [...arr];
  }
  const hostIntents: HostMediatedIntent[] = [];

  const nodeType = node.type as PluginNodeTypeId;
  if (nodeType === 'form' || nodeType === 'state_write') {
    if (
      manifest.requestedCapabilities.includes('plugin.state.read_write') &&
      !approvedCapabilities.has('plugin.state.read_write')
    ) {
      return {
        status: 'rejected',
        reason: 'Permission denied: isolated plugin storage not approved.',
        nextState: currentState,
        hostIntents: [],
      };
    }
    if (node.listVariable) {
      const summaryParts = (node.fields || [])
        .map((f) => {
          const val = nextValues[f.targetVariable] ?? '';
          return val ? `${f.label}: ${val}` : null;
        })
        .filter((x): x is string => Boolean(x));
      const entryLine = summaryParts.join(' • ') || node.title;
      const existingList = nextLists[node.listVariable] || [];
      nextLists[node.listVariable] = [entryLine, ...existingList].slice(0, 40);
    }
  } else if (nodeType === 'variable_set') {
    if (node.targetVariable) {
      nextValues[node.targetVariable] = resolveTemplate(
        node.targetValue || '',
        nextValues,
        EMPTY_HOST_SNAPSHOT,
        false
      );
    }
  } else if (nodeType === 'host_action') {
    if (!approvedCapabilities.has('host.write.practice_checkin')) {
      return {
        status: 'rejected',
        reason: 'Permission denied: host reflection check-in not approved.',
        nextState: currentState,
        hostIntents: [],
      };
    }
    const title = resolveTemplate(node.title, nextValues, EMPTY_HOST_SNAPSHOT, false);
    const note = resolveTemplate(node.body, nextValues, EMPTY_HOST_SNAPSHOT, false).trim() || title;
    hostIntents.push({
      kind: 'log_practice_checkin',
      pluginId: manifest.pluginId,
      title,
      note,
    });
  } else if (nodeType === 'navigate') {
    if (!approvedCapabilities.has('host.navigate.approved_slot')) {
      return {
        status: 'rejected',
        reason: 'Permission denied: navigation permission not approved.',
        nextState: currentState,
        hostIntents: [],
      };
    }
    const route = node.targetRoute || '';
    if (!APPROVED_HOST_NAVIGATION_ROUTES.includes(route as ApprovedHostNavigationRoute)) {
      return {
        status: 'rejected',
        reason: `Navigation target '${route}' is blocked by host policy.`,
        nextState: currentState,
        hostIntents: [],
      };
    }
    hostIntents.push({
      kind: 'navigate_to_route',
      route: route as ApprovedHostNavigationRoute,
    });
  } else if (nodeType === 'confirmation') {
    if (node.targetVariable) {
      nextValues[node.targetVariable] = node.targetValue || 'confirmed';
    }
  }

  const nextCorr = [...(currentState.processedCorrelationIds || []), context.correlationId]
    .filter((id) => Boolean(id && id.trim()))
    .slice(-64);

  const nextState: PluginInstanceState = {
    ...currentState,
    values: nextValues,
    lists: nextLists,
    processedCorrelationIds: nextCorr,
    updatedAtEpochMs: Date.now(),
  };

  return {
    status: 'applied',
    reason: 'Executed declaratively within bounds',
    nextState,
    hostIntents,
  };
}
