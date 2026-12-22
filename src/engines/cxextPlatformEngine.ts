import type {
  CxextActionRule,
  CxextAstOp,
  CxextInstalledExtension,
  CxextManifest,
  CxextPlatformState,
  CxextUiNode,
  CxextUiPrimitiveType,
  SanctuaryRouteId,
} from '../types';
import { nextMonotonicId } from './actionValidationEngine';

export const CXEXT_QUOTAS = {
  maxNodesPerScreen: 256,
  maxOpsPerEval: 2000,
  maxStateBytes: 2 * 1024 * 1024,
  maxRemindersPerDay: 3,
  quarantineErrorThreshold: 2,
} as const;

export const CXEXT_NEVER_GRANT_DENYLIST: readonly string[] = [
  'room.raw_sql',
  'journal.read',
  'journal.write',
  'voice.raw_bytes',
  'secrets.keystore',
  'network.raw_http',
  'code.dex_load',
  'ui.webview',
  'alarm.exact_hijack',
] as const;

export const CXEXT_GRANTABLE_CAPABILITIES: readonly string[] = [
  'storage.extension_kv',
  'today.card_slot',
  'plan.create_task',
  'vault.append_note',
  'learn.emit_practice_evidence',
  'reminder.request_schedule',
  'ai.scoped_prompt',
] as const;

const VALID_PRIMITIVES = new Set<CxextUiPrimitiveType>([
  'Screen',
  'Card',
  'Row',
  'Column',
  'Text',
  'MetricBadge',
  'InputField',
  'Toggle',
  'Select',
  'TimerWidget',
  'Checklist',
  'AudioCueButton',
  'ChartSparkline',
]);

const VALID_OPS = new Set<CxextAstOp>([
  'set_state',
  'increment',
  'append_log',
  'filter_list',
  'aggregate',
  'if_else',
  'emit_evidence',
  'open_route',
  'propose_plan_block',
]);

const DANGEROUS_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const SAFE_ID_RE = /^[a-zA-Z0-9._-]{2,80}$/;

function isPlainRecord(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null && !Array.isArray(v);
}

function stripDangerous(input: unknown, depth = 0): unknown {
  if (depth > 16 || input === null || typeof input !== 'object') return input;
  if (Array.isArray(input)) return input.map((i) => stripDangerous(i, depth + 1));
  const out: Record<string, unknown> = Object.create(null);
  for (const [k, v] of Object.entries(input as Record<string, unknown>)) {
    if (DANGEROUS_KEYS.has(k)) continue;
    out[k] = stripDangerous(v, depth + 1);
  }
  return Object.assign({}, out);
}

export function isCapabilityDenied(cap: string): boolean {
  const normalized = cap.trim().toLowerCase();
  return CXEXT_NEVER_GRANT_DENYLIST.some((denied) => normalized === denied || normalized.startsWith(`${denied}:`));
}

export function isCapabilityGrantable(cap: string): boolean {
  const normalized = cap.trim().toLowerCase();
  if (isCapabilityDenied(normalized)) return false;
  if (CXEXT_GRANTABLE_CAPABILITIES.includes(normalized)) return true;
  if (/^vault\.read_tagged:[a-z0-9_-]{1,40}$/.test(normalized)) return true;
  return false;
}

export function countUiNodes(node: CxextUiNode, maxDepth = 16, depth = 0): number {
  if (depth > maxDepth) return CXEXT_QUOTAS.maxNodesPerScreen + 1;
  let total = 1;
  for (const child of node.children ?? []) {
    total += countUiNodes(child, maxDepth, depth + 1);
  }
  return total;
}

export function validateCxextManifest(
  raw: unknown
): { ok: true; manifest: CxextManifest } | { ok: false; error: string; blockedCapabilities: string[] } {
  if (!isPlainRecord(raw)) {
    return { ok: false, error: 'Extension manifest must be a JSON object.', blockedCapabilities: [] };
  }
  const clean = stripDangerous(raw) as Record<string, unknown>;
  const id = typeof clean.id === 'string' ? clean.id.trim() : '';
  const name = typeof clean.name === 'string' ? clean.name.trim() : '';
  if (!SAFE_ID_RE.test(id) || !name) {
    return { ok: false, error: 'Extension requires a safe id and non-empty name.', blockedCapabilities: [] };
  }

  const rawCaps = Array.isArray(clean.capabilities)
    ? clean.capabilities.filter((c): c is string => typeof c === 'string').map((c) => c.trim())
    : [];
  const blocked = rawCaps.filter((c) => isCapabilityDenied(c));
  if (blocked.length > 0) {
    return {
      ok: false,
      error: `Blocked by immutable Never-Grant Denylist: ${blocked.join(', ')}`,
      blockedCapabilities: blocked,
    };
  }
  const unknownCaps = rawCaps.filter((c) => !isCapabilityGrantable(c));
  if (unknownCaps.length > 0) {
    return {
      ok: false,
      error: `Unsupported capability requested: ${unknownCaps.join(', ')}`,
      blockedCapabilities: unknownCaps,
    };
  }

  const screens: CxextManifest['screens'] = [];
  if (Array.isArray(clean.screens)) {
    for (const s of clean.screens) {
      if (!isPlainRecord(s) || !isPlainRecord(s.root)) continue;
      const rootNode = validateUiNode(s.root);
      if (!rootNode.ok) return { ok: false, error: rootNode.error, blockedCapabilities: [] };
      const count = countUiNodes(rootNode.node);
      if (count > CXEXT_QUOTAS.maxNodesPerScreen) {
        return {
          ok: false,
          error: `Screen "${String(s.title ?? s.id)}" exceeds node quota (${count}/${CXEXT_QUOTAS.maxNodesPerScreen}).`,
          blockedCapabilities: [],
        };
      }
      screens.push({
        id: typeof s.id === 'string' && SAFE_ID_RE.test(s.id) ? s.id : nextMonotonicId('cx_scr'),
        title: typeof s.title === 'string' ? s.title.slice(0, 80) : name,
        root: rootNode.node,
      });
    }
  }
  if (screens.length === 0) {
    return { ok: false, error: 'Extension must define at least one declarative screen.', blockedCapabilities: [] };
  }

  const rules: CxextActionRule[] = [];
  if (Array.isArray(clean.rules)) {
    for (const r of clean.rules.slice(0, 40)) {
      if (!isPlainRecord(r)) continue;
      const op = r.op as CxextAstOp;
      if (!VALID_OPS.has(op)) {
        return { ok: false, error: `Unsupported AST rule op: ${String(r.op)}`, blockedCapabilities: [] };
      }
      rules.push({
        id: typeof r.id === 'string' && SAFE_ID_RE.test(r.id) ? r.id : nextMonotonicId('cx_rule'),
        triggerLabel: typeof r.triggerLabel === 'string' ? r.triggerLabel.slice(0, 80) : 'Run Action',
        op,
        targetKey: typeof r.targetKey === 'string' && SAFE_ID_RE.test(r.targetKey) ? r.targetKey : undefined,
        value:
          typeof r.value === 'string' || typeof r.value === 'number' || typeof r.value === 'boolean'
            ? r.value
            : undefined,
        delta: typeof r.delta === 'number' && Number.isFinite(r.delta) ? r.delta : undefined,
        conditionKey: typeof r.conditionKey === 'string' && SAFE_ID_RE.test(r.conditionKey) ? r.conditionKey : undefined,
        conditionEquals:
          typeof r.conditionEquals === 'string' ||
          typeof r.conditionEquals === 'number' ||
          typeof r.conditionEquals === 'boolean'
            ? r.conditionEquals
            : undefined,
        routeTarget: typeof r.routeTarget === 'string' ? (r.routeTarget as SanctuaryRouteId) : undefined,
      });
    }
  }

  const stateSchema: CxextManifest['stateSchema'] = {};
  if (isPlainRecord(clean.stateSchema)) {
    for (const [k, t] of Object.entries(clean.stateSchema)) {
      if (!SAFE_ID_RE.test(k)) continue;
      if (t === 'number' || t === 'string' || t === 'boolean' || t === 'list') {
        stateSchema[k] = t;
      }
    }
  }

  const provenance =
    clean.provenance === 'BUILTIN' || clean.provenance === 'USER_CREATED' || clean.provenance === 'UNVERIFIED_LOCAL'
      ? clean.provenance
      : 'USER_CREATED';
  const templateKind =
    clean.templateKind === 'tracker' ||
    clean.templateKind === 'drill_timer' ||
    clean.templateKind === 'decision_matrix' ||
    clean.templateKind === 'checklist' ||
    clean.templateKind === 'habit_companion' ||
    clean.templateKind === 'custom'
      ? clean.templateKind
      : 'custom';

  return {
    ok: true,
    manifest: {
      id,
      name: name.slice(0, 100),
      summary: typeof clean.summary === 'string' ? clean.summary.slice(0, 260) : '',
      schemaVersion: 1,
      extensionVersion: typeof clean.extensionVersion === 'string' ? clean.extensionVersion.slice(0, 32) : '1.0.0',
      minCoreApiVersion: typeof clean.minCoreApiVersion === 'string' ? clean.minCoreApiVersion.slice(0, 24) : '3.0.0',
      provenance,
      templateKind,
      capabilities: Array.from(new Set(rawCaps)),
      stateSchema,
      screens,
      rules,
    },
  };
}

function validateUiNode(
  raw: Record<string, unknown>,
  depth = 0
): { ok: true; node: CxextUiNode } | { ok: false; error: string } {
  if (depth > 16) return { ok: false, error: 'UI tree nesting exceeds safe maximum (16).' };
  const type = raw.type as CxextUiPrimitiveType;
  if (!VALID_PRIMITIVES.has(type)) {
    return { ok: false, error: `Disallowed UI primitive: ${String(raw.type)}` };
  }
  const children: CxextUiNode[] = [];
  if (Array.isArray(raw.children)) {
    for (const c of raw.children) {
      if (!isPlainRecord(c)) continue;
      const res = validateUiNode(c, depth + 1);
      if (!res.ok) return res;
      children.push(res.node);
    }
  }
  return {
    ok: true,
    node: {
      id: typeof raw.id === 'string' && SAFE_ID_RE.test(raw.id) ? raw.id : nextMonotonicId('cx_n'),
      type,
      label: typeof raw.label === 'string' ? raw.label.slice(0, 120) : undefined,
      stateKey: typeof raw.stateKey === 'string' && SAFE_ID_RE.test(raw.stateKey) ? raw.stateKey : undefined,
      value: typeof raw.value === 'string' ? raw.value.slice(0, 200) : undefined,
      options: Array.isArray(raw.options)
        ? raw.options.filter((o): o is string => typeof o === 'string').slice(0, 12)
        : undefined,
      actionId: typeof raw.actionId === 'string' && SAFE_ID_RE.test(raw.actionId) ? raw.actionId : undefined,
      children: children.length > 0 ? children : undefined,
    },
  };
}

export function computeCxextPermissionDiff(
  requested: string[],
  existingGranted: string[] = []
): { added: string[]; unchanged: string[]; denied: string[] } {
  const denied = requested.filter((c) => isCapabilityDenied(c));
  const safeRequested = requested.filter((c) => !isCapabilityDenied(c));
  const prev = new Set(existingGranted);
  return {
    added: safeRequested.filter((c) => !prev.has(c)),
    unchanged: safeRequested.filter((c) => prev.has(c)),
    denied,
  };
}

export interface CxextEvalResult {
  ok: boolean;
  nextExtension: CxextInstalledExtension;
  opsUsed: number;
  emittedEvidence?: string;
  openRoute?: SanctuaryRouteId;
  proposedPlanTitle?: string;
  error?: string;
}

/**
 * Pure bounded non-Turing-complete AST interpreter for declarative .cxext rules.
 * Enforces maxOpsPerEval, maxStateBytes, capability checks, and auto-quarantine after 2 errors.
 */
export function evaluateCxextAction(
  ext: CxextInstalledExtension,
  ruleId: string,
  nowMs = Date.now(),
  simulatedErrorMessage?: string
): CxextEvalResult {
  if (ext.status === 'QUARANTINED') {
    return {
      ok: false,
      nextExtension: ext,
      opsUsed: 0,
      error: 'Extension is quarantined after repeated errors. Reset it before running.',
    };
  }
  const rule = ext.manifest.rules.find((r) => r.id === ruleId);
  if (!rule || simulatedErrorMessage) {
    const errCount = ext.errorCount + 1;
    const msg = simulatedErrorMessage ?? `Rule not found: ${ruleId}`;
    return {
      ok: false,
      opsUsed: 1,
      error: msg,
      nextExtension: {
        ...ext,
        errorCount: errCount,
        lastError: msg,
        status: errCount >= CXEXT_QUOTAS.quarantineErrorThreshold ? 'QUARANTINED' : ext.status,
        updatedAtMs: nowMs,
      },
    };
  }

  let opsUsed = 1;
  const nextState: Record<string, unknown> = { ...ext.state };
  const nextLogs = [...ext.logs];
  let emittedEvidence: string | undefined;
  let openRoute: SanctuaryRouteId | undefined;
  let proposedPlanTitle: string | undefined;

  if (rule.op === 'if_else') {
    opsUsed += 2;
    const actual = rule.conditionKey ? nextState[rule.conditionKey] : undefined;
    if (actual === rule.conditionEquals && rule.targetKey) {
      nextState[rule.targetKey] = rule.value ?? true;
    }
  } else if (rule.op === 'set_state' && rule.targetKey) {
    opsUsed += 1;
    nextState[rule.targetKey] = rule.value ?? '';
  } else if (rule.op === 'increment' && rule.targetKey) {
    opsUsed += 1;
    const prev = typeof nextState[rule.targetKey] === 'number' && Number.isFinite(nextState[rule.targetKey])
      ? (nextState[rule.targetKey] as number)
      : 0;
    nextState[rule.targetKey] = prev + (rule.delta ?? 1);
  } else if (rule.op === 'append_log') {
    opsUsed += 1;
    nextLogs.push({
      id: nextMonotonicId('cx_log'),
      text: String(rule.value ?? rule.triggerLabel).slice(0, 200),
      timestampMs: nowMs,
    });
  } else if (rule.op === 'filter_list' && rule.targetKey) {
    const arr = Array.isArray(nextState[rule.targetKey]) ? (nextState[rule.targetKey] as unknown[]) : [];
    const cap = Math.min(arr.length, CXEXT_QUOTAS.maxOpsPerEval - opsUsed);
    opsUsed += cap;
    nextState[`${rule.targetKey}_count`] = arr.slice(0, cap).filter((item) => item === rule.value).length;
  } else if (rule.op === 'aggregate' && rule.targetKey) {
    const arr = Array.isArray(nextState[rule.targetKey]) ? (nextState[rule.targetKey] as unknown[]) : [];
    const cap = Math.min(arr.length, CXEXT_QUOTAS.maxOpsPerEval - opsUsed);
    opsUsed += cap;
    const sum = arr
      .slice(0, cap)
      .reduce<number>((acc, x) => acc + (typeof x === 'number' && Number.isFinite(x) ? x : 0), 0);
    nextState[`${rule.targetKey}_sum`] = sum;
  } else if (rule.op === 'emit_evidence') {
    if (!ext.grantedCapabilities.includes('learn.emit_practice_evidence')) {
      const errCount = ext.errorCount + 1;
      const msg = 'Missing capability: learn.emit_practice_evidence';
      return {
        ok: false,
        opsUsed,
        error: msg,
        nextExtension: {
          ...ext,
          errorCount: errCount,
          lastError: msg,
          status: errCount >= CXEXT_QUOTAS.quarantineErrorThreshold ? 'QUARANTINED' : ext.status,
          updatedAtMs: nowMs,
        },
      };
    }
    emittedEvidence = String(rule.value ?? `${ext.manifest.name}: practiced`);
    nextLogs.push({ id: nextMonotonicId('cx_ev'), text: `Evidence: ${emittedEvidence}`, timestampMs: nowMs });
  } else if (rule.op === 'open_route') {
    openRoute = rule.routeTarget ?? 'today';
  } else if (rule.op === 'propose_plan_block') {
    if (!ext.grantedCapabilities.includes('plan.create_task')) {
      const errCount = ext.errorCount + 1;
      const msg = 'Missing capability: plan.create_task';
      return {
        ok: false,
        opsUsed,
        error: msg,
        nextExtension: {
          ...ext,
          errorCount: errCount,
          lastError: msg,
          status: errCount >= CXEXT_QUOTAS.quarantineErrorThreshold ? 'QUARANTINED' : ext.status,
          updatedAtMs: nowMs,
        },
      };
    }
    proposedPlanTitle = String(rule.value ?? `${ext.manifest.name} Session`);
  }

  const stateBytes = JSON.stringify(nextState).length;
  if (stateBytes > CXEXT_QUOTAS.maxStateBytes || opsUsed > CXEXT_QUOTAS.maxOpsPerEval) {
    const errCount = ext.errorCount + 1;
    const msg = `Quota exceeded (${stateBytes} bytes, ${opsUsed} ops).`;
    return {
      ok: false,
      opsUsed,
      error: msg,
      nextExtension: {
        ...ext,
        errorCount: errCount,
        lastError: msg,
        status: errCount >= CXEXT_QUOTAS.quarantineErrorThreshold ? 'QUARANTINED' : ext.status,
        updatedAtMs: nowMs,
      },
    };
  }

  return {
    ok: true,
    opsUsed,
    emittedEvidence,
    openRoute,
    proposedPlanTitle,
    nextExtension: {
      ...ext,
      state: nextState,
      logs: nextLogs.slice(-40),
      errorCount: 0,
      lastError: undefined,
      updatedAtMs: nowMs,
    },
  };
}

export const CXEXT_STUDIO_TEMPLATES: CxextManifest[] = [
  {
    id: 'cx.template.tracker',
    name: 'Daily Focus Counter',
    summary: 'Zero-code tracker for focused reps or deliberate pauses.',
    schemaVersion: 1,
    extensionVersion: '1.0.0',
    minCoreApiVersion: '3.0.0',
    provenance: 'BUILTIN',
    templateKind: 'tracker',
    capabilities: ['storage.extension_kv', 'learn.emit_practice_evidence'],
    stateSchema: { reps: 'number' },
    screens: [
      {
        id: 'scr_main',
        title: 'Tracker',
        root: {
          id: 'card_1',
          type: 'Card',
          children: [
            { id: 'mb_1', type: 'MetricBadge', label: 'Reps Logged', stateKey: 'reps' },
            { id: 'btn_1', type: 'AudioCueButton', label: '+1 Rep', actionId: 'rule_inc' },
          ],
        },
      },
    ],
    rules: [
      { id: 'rule_inc', triggerLabel: '+1 Rep', op: 'increment', targetKey: 'reps', delta: 1 },
      { id: 'rule_ev', triggerLabel: 'Log Evidence', op: 'emit_evidence', value: 'Completed focus tracker rep' },
    ],
  },
  {
    id: 'cx.template.drill_timer',
    name: '90-Second Drill Timer',
    summary: 'Short timed speaking, recall, or posture reset drill.',
    schemaVersion: 1,
    extensionVersion: '1.0.0',
    minCoreApiVersion: '3.0.0',
    provenance: 'BUILTIN',
    templateKind: 'drill_timer',
    capabilities: ['storage.extension_kv', 'learn.emit_practice_evidence'],
    stateSchema: { drill_count: 'number' },
    screens: [
      {
        id: 'scr_drill',
        title: 'Drill Timer',
        root: {
          id: 'card_d',
          type: 'Card',
          children: [
            { id: 't_1', type: 'TimerWidget', label: '90s Focus Drill', value: '90' },
            { id: 'mb_d', type: 'MetricBadge', label: 'Drills Finished', stateKey: 'drill_count' },
          ],
        },
      },
    ],
    rules: [
      { id: 'rule_done', triggerLabel: 'Complete Drill', op: 'increment', targetKey: 'drill_count', delta: 1 },
      { id: 'rule_log', triggerLabel: 'Record Drill Note', op: 'append_log', value: 'Finished 90s timed drill' },
    ],
  },
  {
    id: 'cx.template.decision_matrix',
    name: 'Two-Way Decision Check',
    summary: 'Weigh reversibility, downside cap, and 72-hour test.',
    schemaVersion: 1,
    extensionVersion: '1.0.0',
    minCoreApiVersion: '3.0.0',
    provenance: 'BUILTIN',
    templateKind: 'decision_matrix',
    capabilities: ['storage.extension_kv', 'vault.append_note'],
    stateSchema: { reversible: 'boolean', decisions_logged: 'number' },
    screens: [
      {
        id: 'scr_dm',
        title: 'Decision Check',
        root: {
          id: 'card_dm',
          type: 'Card',
          children: [
            { id: 'tg_1', type: 'Toggle', label: 'Reversible within 30 days?', stateKey: 'reversible' },
            { id: 'mb_dm', type: 'MetricBadge', label: 'Checks Run', stateKey: 'decisions_logged' },
          ],
        },
      },
    ],
    rules: [
      { id: 'rule_dm_log', triggerLabel: 'Log Decision Check', op: 'increment', targetKey: 'decisions_logged', delta: 1 },
      { id: 'rule_dm_note', triggerLabel: 'Save Snapshot', op: 'append_log', value: 'Reviewed reversibility and downside' },
    ],
  },
  {
    id: 'cx.template.checklist',
    name: 'Pre-Session Launch Checklist',
    summary: 'Clear tabs, pick 1 outcome, silence distractions.',
    schemaVersion: 1,
    extensionVersion: '1.0.0',
    minCoreApiVersion: '3.0.0',
    provenance: 'BUILTIN',
    templateKind: 'checklist',
    capabilities: ['storage.extension_kv', 'plan.create_task'],
    stateSchema: { launches: 'number' },
    screens: [
      {
        id: 'scr_ck',
        title: 'Checklist',
        root: {
          id: 'card_ck',
          type: 'Card',
          children: [
            { id: 'cl_1', type: 'Checklist', label: 'Session Launch', options: ['Close extra tabs', 'Write 1 clear finish line', 'Phone face-down'] },
            { id: 'mb_ck', type: 'MetricBadge', label: 'Clean Launches', stateKey: 'launches' },
          ],
        },
      },
    ],
    rules: [
      { id: 'rule_ck_go', triggerLabel: 'Mark Launched', op: 'increment', targetKey: 'launches', delta: 1 },
      { id: 'rule_ck_plan', triggerLabel: 'Propose 25m Block', op: 'propose_plan_block', value: '25m Focused Session' },
    ],
  },
  {
    id: 'cx.template.habit_companion',
    name: 'Evening Shutdown Companion',
    summary: 'Wind down cleanly with a 1-tap note & tomorrow anchor.',
    schemaVersion: 1,
    extensionVersion: '1.0.0',
    minCoreApiVersion: '3.0.0',
    provenance: 'BUILTIN',
    templateKind: 'habit_companion',
    capabilities: ['storage.extension_kv', 'today.card_slot'],
    stateSchema: { shutdowns: 'number' },
    screens: [
      {
        id: 'scr_hc',
        title: 'Shutdown',
        root: {
          id: 'card_hc',
          type: 'Card',
          children: [
            { id: 'txt_hc', type: 'Text', label: 'Write tomorrow’s #1 anchor before closing your desk.' },
            { id: 'mb_hc', type: 'MetricBadge', label: 'Clean Shutdowns', stateKey: 'shutdowns' },
          ],
        },
      },
    ],
    rules: [
      { id: 'rule_hc_ok', triggerLabel: 'Complete Shutdown', op: 'increment', targetKey: 'shutdowns', delta: 1 },
      { id: 'rule_hc_note', triggerLabel: 'Append Log', op: 'append_log', value: 'Evening shutdown complete' },
    ],
  },
];

export function instantiateExtensionFromManifest(
  manifest: CxextManifest,
  grantedCapabilities: string[],
  nowMs = Date.now(),
  todayStr = new Date(nowMs).toISOString().slice(0, 10)
): CxextInstalledExtension {
  const initialState: Record<string, unknown> = {};
  for (const [k, t] of Object.entries(manifest.stateSchema)) {
    initialState[k] = t === 'number' ? 0 : t === 'boolean' ? false : t === 'list' ? [] : '';
  }
  return {
    manifest,
    grantedCapabilities: grantedCapabilities.filter((c) => isCapabilityGrantable(c)),
    status: 'ACTIVE',
    errorCount: 0,
    state: initialState,
    logs: [],
    remindersSentToday: 0,
    remindersDateStr: todayStr,
    installedAtMs: nowMs,
    updatedAtMs: nowMs,
  };
}

export function createDefaultCxextPlatformState(nowMs = Date.now()): CxextPlatformState {
  const starter = CXEXT_STUDIO_TEMPLATES[0];
  return {
    extensions: {
      [starter.id]: instantiateExtensionFromManifest(starter, starter.capabilities, nowMs),
    },
    activeExtensionId: starter.id,
    updatedAtMs: nowMs,
  };
}

export function sanitizeCxextPlatformState(raw: unknown): CxextPlatformState {
  if (!isPlainRecord(raw)) return createDefaultCxextPlatformState();
  const clean = stripDangerous(raw) as Record<string, unknown>;
  const extensions: Record<string, CxextInstalledExtension> = {};
  if (isPlainRecord(clean.extensions)) {
    for (const [id, extVal] of Object.entries(clean.extensions)) {
      if (!SAFE_ID_RE.test(id) || !isPlainRecord(extVal)) continue;
      const validated = validateCxextManifest(extVal.manifest);
      if (!validated.ok) continue;
      const rawGranted = Array.isArray(extVal.grantedCapabilities)
        ? extVal.grantedCapabilities.filter((c): c is string => typeof c === 'string' && isCapabilityGrantable(c))
        : [];
      const status =
        extVal.status === 'ACTIVE' || extVal.status === 'PAUSED' || extVal.status === 'QUARANTINED'
          ? extVal.status
          : 'ACTIVE';
      const stateObj = isPlainRecord(extVal.state) ? (stripDangerous(extVal.state) as Record<string, unknown>) : {};
      if (JSON.stringify(stateObj).length > CXEXT_QUOTAS.maxStateBytes) continue;
      extensions[validated.manifest.id] = {
        manifest: validated.manifest,
        grantedCapabilities: rawGranted,
        status,
        errorCount: typeof extVal.errorCount === 'number' && Number.isFinite(extVal.errorCount) ? Math.max(0, Math.round(extVal.errorCount)) : 0,
        lastError: typeof extVal.lastError === 'string' ? extVal.lastError.slice(0, 260) : undefined,
        state: stateObj,
        logs: Array.isArray(extVal.logs)
          ? extVal.logs
              .filter((l): l is Record<string, unknown> => isPlainRecord(l) && typeof l.text === 'string')
              .slice(-40)
              .map((l) => ({
                id: typeof l.id === 'string' ? l.id.slice(0, 60) : nextMonotonicId('cx_log'),
                text: String(l.text).slice(0, 200),
                timestampMs: typeof l.timestampMs === 'number' && Number.isFinite(l.timestampMs) ? l.timestampMs : 0,
              }))
          : [],
        remindersSentToday:
          typeof extVal.remindersSentToday === 'number' && Number.isFinite(extVal.remindersSentToday)
            ? Math.max(0, Math.min(CXEXT_QUOTAS.maxRemindersPerDay, Math.round(extVal.remindersSentToday)))
            : 0,
        remindersDateStr: typeof extVal.remindersDateStr === 'string' ? extVal.remindersDateStr.slice(0, 12) : '',
        installedAtMs: typeof extVal.installedAtMs === 'number' && Number.isFinite(extVal.installedAtMs) ? extVal.installedAtMs : 0,
        updatedAtMs: typeof extVal.updatedAtMs === 'number' && Number.isFinite(extVal.updatedAtMs) ? extVal.updatedAtMs : 0,
      };
    }
  }
  if (Object.keys(extensions).length === 0) return createDefaultCxextPlatformState();
  const activeId =
    typeof clean.activeExtensionId === 'string' && extensions[clean.activeExtensionId]
      ? clean.activeExtensionId
      : Object.keys(extensions)[0] ?? null;
  return {
    extensions,
    activeExtensionId: activeId,
    updatedAtMs: typeof clean.updatedAtMs === 'number' && Number.isFinite(clean.updatedAtMs) ? clean.updatedAtMs : 0,
  };
}
