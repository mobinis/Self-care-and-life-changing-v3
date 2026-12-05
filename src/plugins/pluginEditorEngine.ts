import {
  createHostCompatibilityProfile,
  PLUGIN_NODE_TYPE_LABELS,
  type EditorDraftDocument,
  type HostCompatibilityProfile,
  type HostReadSnapshot,
  type PluginDocument,
  type PluginEditorSession,
  type PluginInstanceState,
  type PluginManifest,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginPaletteItem,
  type PluginSimulationPresetId,
  type PluginSimulationReport,
  type PluginStarterTemplate,
  type PluginValidationIssue,
  type PluginVariableDef,
} from './pluginSchema';
import { executePluginNodeAction, renderPluginDocument } from './pluginInterpreter';
import { validatePluginEntries } from './pluginValidator';
import { encodeUtf8, readPluginZipAsync, sha256Hex, writeDeterministicPluginZip } from './pluginZip';

export const PALETTE_CATEGORIES: Array<'All' | 'UI' | 'Data' | 'Logic' | 'Host Actions'> = [
  'All',
  'UI',
  'Data',
  'Logic',
  'Host Actions',
];

export const PALETTE_ITEMS: PluginPaletteItem[] = [
  {
    id: 'pal_card',
    category: 'UI',
    title: 'Summary Card',
    description: 'Display read-only guidance or today summary variables.',
    nodeType: 'card',
    defaultTitle: 'Focus Cue Card',
    defaultBody: 'Today: {{host.today.openBlocks}} open blocks',
  },
  {
    id: 'pal_form',
    category: 'Data',
    title: 'Check-In Form',
    description: 'Structured typed form writing to plugin-owned storage.',
    nodeType: 'form',
    defaultTitle: 'Quick Reflection Form',
    defaultBody: 'Saved locally in plugin storage.',
    defaultActionLabel: 'Save Note',
    capabilityRequired: 'plugin.state.read_write',
  },
  {
    id: 'pal_list',
    category: 'Data',
    title: 'Entries List',
    description: 'Display recent plugin-stored entries.',
    nodeType: 'list',
    defaultTitle: 'Saved Entries',
    defaultBody: 'Plugin-owned records only.',
  },
  {
    id: 'pal_var_set',
    category: 'Logic',
    title: 'Set Variable',
    description: 'Update a declared typed variable deterministically.',
    nodeType: 'variable_set',
    defaultTitle: 'Set Focus Flag',
    defaultBody: 'Updates target variable safely.',
    defaultActionLabel: 'Apply Value',
  },
  {
    id: 'pal_confirm',
    category: 'Logic',
    title: 'Confirm Step',
    description: 'Explicit user confirmation or cancellation branch.',
    nodeType: 'confirmation',
    defaultTitle: 'Confirm Intention',
    defaultBody: 'Proceed only on explicit tap.',
    defaultActionLabel: 'Confirm',
  },
  {
    id: 'pal_host_checkin',
    category: 'Host Actions',
    title: 'Host Check-In',
    description: 'Append an explicit check-in note to host reflection.',
    nodeType: 'host_action',
    defaultTitle: 'Steady Check-In',
    defaultBody: 'Logged cleanly from add-on.',
    defaultActionLabel: 'Log Reflection',
    capabilityRequired: 'host.write.practice_checkin',
  },
  {
    id: 'pal_navigate',
    category: 'Host Actions',
    title: 'Navigate Route',
    description: 'Jump to an approved host tab such as Time Blocking.',
    nodeType: 'navigate',
    defaultTitle: 'Open Workspace',
    defaultBody: 'Jump to approved Cairn screen.',
    defaultActionLabel: 'Open',
    capabilityRequired: 'host.navigate.approved_slot',
    defaultRoute: 'timeblocking',
  },
];

export function createDefaultDraft(
  draftId: string = `draft_${Date.now() % 100000}`,
  pluginId: string = 'org.cairn.custom.addon',
  displayName: string = 'Custom Quiet Add-On'
): EditorDraftDocument {
  return {
    draftId,
    pluginId,
    displayName,
    description: 'Offline declarative add-on built in Cairn Visual Studio.',
    version: '1.0.0',
    targetSlots: ['today_quick_action', 'plugin_detail'],
    requestedCapabilities: ['plugin.state.read_write', 'host.read.today_summary'],
    document: {
      schemaVersion: 1,
      variables: [
        { key: 'note', label: 'Daily Note', type: 'text', defaultValue: '', required: true },
      ],
      nodes: [
        {
          nodeId: 'node_1',
          type: 'card',
          title: 'Today Snapshot',
          body: '{{host.today.openBlocks}} open • {{host.today.completedBlocks}} done',
          orderIndex: 0,
          themeToken: 'primary',
          capabilityRequired: 'host.read.today_summary',
        },
        {
          nodeId: 'node_2',
          type: 'form',
          title: 'Capture Short Note',
          body: 'Stored in isolated plugin namespace.',
          orderIndex: 1,
          actionLabel: 'Save Entry',
          capabilityRequired: 'plugin.state.read_write',
          listVariable: 'entries',
          fields: [
            {
              fieldId: 'f_note',
              label: 'Daily Note',
              targetVariable: 'note',
              valueType: 'text',
              required: true,
              placeholder: 'One steady step',
            },
          ],
        },
      ],
      connections: [],
    },
    updatedAtEpochMs: Date.now(),
  };
}

export const STARTER_TEMPLATES: PluginStarterTemplate[] = [
  {
    id: 'tpl_calm_checkin',
    title: 'Calm Energy Check-In',
    summary: 'Summary card + form + host reflection check-in.',
    draft: createDefaultDraft('tpl_calm_checkin', 'org.cairn.custom.calm_checkin', 'Calm Check-In Add-On'),
  },
  {
    id: 'tpl_sprint_launcher',
    title: 'Time Block Launcher',
    summary: 'Today overview + navigate shortcut to Time Blocking.',
    draft: {
      draftId: 'tpl_sprint_launcher',
      pluginId: 'org.cairn.custom.sprint_launcher',
      displayName: 'Sprint Launcher',
      description: 'Lightweight overview card and Time Blocking launcher.',
      version: '1.0.0',
      targetSlots: ['today_quick_action', 'plugin_detail'],
      requestedCapabilities: ['host.read.today_summary', 'host.navigate.approved_slot'],
      document: {
        schemaVersion: 1,
        variables: [
          { key: 'focus_note', label: 'Focus Note', type: 'text', defaultValue: 'One small block', required: false },
        ],
        nodes: [
          {
            nodeId: 'card_intro',
            type: 'card',
            title: 'Steady Start',
            body: '{{host.today.openBlocks}} open blocks • {{host.today.plannedMinutes}} planned mins',
            orderIndex: 0,
            themeToken: 'primary',
            capabilityRequired: 'host.read.today_summary',
          },
          {
            nodeId: 'nav_tb',
            type: 'navigate',
            title: 'Go to Time Blocking',
            body: 'Open Now / Plan / Review workspace.',
            orderIndex: 1,
            actionLabel: 'Open Time Blocking',
            capabilityRequired: 'host.navigate.approved_slot',
            targetRoute: 'timeblocking',
          },
        ],
        connections: [],
      },
      updatedAtEpochMs: Date.now(),
    },
  },
];

function syncRequestedCapabilities(draft: EditorDraftDocument): EditorDraftDocument {
  const derived = new Set<string>(draft.requestedCapabilities || []);
  for (const n of draft.document.nodes) {
    if (n.capabilityRequired && n.capabilityRequired.trim()) {
      derived.add(n.capabilityRequired.trim());
    }
    if ((n.body && n.body.includes('{{host.today.')) || (n.title && n.title.includes('{{host.today.'))) {
      derived.add('host.read.today_summary');
    }
  }
  return {
    ...draft,
    requestedCapabilities: Array.from(derived),
  };
}

function reindexNodes(nodes: PluginNodeDef[]): PluginNodeDef[] {
  return nodes.map((n, idx) => ({ ...n, orderIndex: idx }));
}

export function compileDraftToManifestAndDoc(draft: EditorDraftDocument): {
  manifest: PluginManifest;
  document: PluginDocument;
} {
  const synced = syncRequestedCapabilities(draft);
  const manifest: PluginManifest = {
    schemaVersion: 1,
    pluginApiVersion: 1,
    pluginId: synced.pluginId.trim(),
    version: synced.version.trim() || '1.0.0',
    versionCode: 1,
    displayName: synced.displayName.trim(),
    description: synced.description.trim(),
    author: 'Cairn Visual Studio',
    license: 'MIT',
    provenance: 'local_unsigned_dev',
    iconName: 'extension',
    minHostVersionCode: 36,
    maxHostVersionCode: 999,
    targetSlots: synced.targetSlots,
    requestedCapabilities: synced.requestedCapabilities,
    entryDocument: 'document.json',
    integrityFile: 'SHA256SUMS.json',
    localizationKeys: {},
    dataSchemaVersion: 1,
    migrations: [],
  };
  return { manifest, document: synced.document };
}

export function compileDraftToEntries(draft: EditorDraftDocument): Record<string, Uint8Array> {
  const { manifest, document } = compileDraftToManifestAndDoc(draft);
  const manifestBytes = encodeUtf8(JSON.stringify(manifest, null, 2));
  const docBytes = encodeUtf8(JSON.stringify(document, null, 2));
  const sumsObj = {
    'document.json': sha256Hex(docBytes),
    'manifest.json': sha256Hex(manifestBytes),
  };
  const sumBytes = encodeUtf8(JSON.stringify(sumsObj, null, 2));
  return {
    'manifest.json': manifestBytes,
    'document.json': docBytes,
    'SHA256SUMS.json': sumBytes,
  };
}

export function compileDraftToZipBytes(draft: EditorDraftDocument): Uint8Array {
  return writeDeterministicPluginZip(compileDraftToEntries(draft));
}

export function validateDraft(draft: EditorDraftDocument): PluginValidationIssue[] {
  return validatePluginEntries(compileDraftToEntries(draft)).issues;
}

export function startEditorSession(draft: EditorDraftDocument = createDefaultDraft()): PluginEditorSession {
  const ordered = [...draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  return {
    draft,
    selectedNodeId: ordered[0]?.nodeId ?? null,
    mode: 'visual_drag_drop',
    paletteQuery: '',
    paletteCategory: 'All',
    undoStack: [],
    redoStack: [],
    issues: validateDraft(draft),
  };
}

export function applyDraftChange(
  session: PluginEditorSession,
  nextDraft: EditorDraftDocument
): PluginEditorSession {
  const synced = syncRequestedCapabilities(nextDraft);
  if (JSON.stringify(synced) === JSON.stringify(session.draft)) return session;
  const nextUndo = [...session.undoStack, session.draft].slice(-32);
  return {
    ...session,
    draft: synced,
    undoStack: nextUndo,
    redoStack: [],
    issues: validateDraft(synced),
  };
}

export function addNodeFromPalette(
  session: PluginEditorSession,
  item: PluginPaletteItem
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const newId = `node_${Date.now() % 100000}_${ordered.length + 1}`;
  const newNode: PluginNodeDef = {
    nodeId: newId,
    type: item.nodeType,
    title: item.defaultTitle,
    body: item.defaultBody,
    orderIndex: ordered.length,
    actionLabel: item.defaultActionLabel,
    capabilityRequired: item.capabilityRequired,
    targetRoute: item.defaultRoute,
  };
  const nextDoc: PluginDocument = {
    ...session.draft.document,
    nodes: reindexNodes([...ordered, newNode]),
  };
  return applyDraftChange(
    { ...session, selectedNodeId: newId },
    { ...session.draft, document: nextDoc }
  );
}

export function moveNodeToIndex(
  session: PluginEditorSession,
  nodeId: string,
  targetIndex: number
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const fromIdx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (fromIdx < 0) return session;
  const clamped = Math.max(0, Math.min(ordered.length - 1, targetIndex));
  if (fromIdx === clamped) return session;
  const [moving] = ordered.splice(fromIdx, 1);
  ordered.splice(clamped, 0, moving);
  return applyDraftChange(session, {
    ...session.draft,
    document: { ...session.draft.document, nodes: reindexNodes(ordered) },
  });
}

export function moveNodeByStep(
  session: PluginEditorSession,
  nodeId: string,
  delta: number
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const idx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (idx < 0) return session;
  return moveNodeToIndex(session, nodeId, idx + delta);
}

export function duplicateNode(
  session: PluginEditorSession,
  nodeId: string
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const idx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (idx < 0) return session;
  const src = ordered[idx];
  const copyId = `${src.nodeId}_copy_${ordered.length + 1}`;
  const copyNode: PluginNodeDef = {
    ...src,
    nodeId: copyId,
    title: `${src.title} (Copy)`,
    orderIndex: idx + 1,
  };
  ordered.splice(idx + 1, 0, copyNode);
  return applyDraftChange(
    { ...session, selectedNodeId: copyId },
    {
      ...session.draft,
      document: { ...session.draft.document, nodes: reindexNodes(ordered) },
    }
  );
}

export function deleteNode(
  session: PluginEditorSession,
  nodeId: string
): PluginEditorSession {
  const remaining = session.draft.document.nodes
    .filter((n) => n.nodeId !== nodeId)
    .sort((a, b) => a.orderIndex - b.orderIndex);
  const remainingEdges = session.draft.document.connections.filter(
    (c) => c.fromNodeId !== nodeId && c.toNodeId !== nodeId
  );
  const nextSelected =
    session.selectedNodeId === nodeId ? (remaining[0]?.nodeId ?? null) : session.selectedNodeId;
  return applyDraftChange(
    { ...session, selectedNodeId: nextSelected },
    {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: reindexNodes(remaining),
        connections: remainingEdges,
      },
    }
  );
}

export function updateNode(
  session: PluginEditorSession,
  updated: PluginNodeDef
): PluginEditorSession {
  const nextNodes = session.draft.document.nodes.map((n) =>
    n.nodeId === updated.nodeId ? updated : n
  );
  return applyDraftChange(session, {
    ...session.draft,
    document: { ...session.draft.document, nodes: reindexNodes(nextNodes) },
  });
}

export function addVariable(
  session: PluginEditorSession,
  variable: PluginVariableDef
): PluginEditorSession {
  const filtered = session.draft.document.variables.filter((v) => v.key !== variable.key);
  return applyDraftChange(session, {
    ...session.draft,
    document: { ...session.draft.document, variables: [...filtered, variable] },
  });
}

export function connectNodes(
  session: PluginEditorSession,
  fromNodeId: string,
  toNodeId: string,
  dataType: string
): PluginEditorSession {
  const edgeId = `edge_${fromNodeId}_to_${toNodeId}_${session.draft.document.connections.length + 1}`;
  return applyDraftChange(session, {
    ...session.draft,
    document: {
      ...session.draft.document,
      connections: [
        ...session.draft.document.connections,
        { edgeId, fromNodeId, fromPort: 'out', toNodeId, toPort: 'in', dataType },
      ],
    },
  });
}

export function disconnectEdge(
  session: PluginEditorSession,
  edgeId: string
): PluginEditorSession {
  return applyDraftChange(session, {
    ...session.draft,
    document: {
      ...session.draft.document,
      connections: session.draft.document.connections.filter((e) => e.edgeId !== edgeId),
    },
  });
}

export function undoEditorSession(session: PluginEditorSession): PluginEditorSession {
  if (session.undoStack.length === 0) return session;
  const prev = session.undoStack[session.undoStack.length - 1];
  const nodeExists = prev.document.nodes.some((n) => n.nodeId === session.selectedNodeId);
  return {
    ...session,
    draft: prev,
    undoStack: session.undoStack.slice(0, -1),
    redoStack: [...session.redoStack, session.draft].slice(-32),
    selectedNodeId: nodeExists ? session.selectedNodeId : (prev.document.nodes[0]?.nodeId ?? null),
    issues: validateDraft(prev),
  };
}

export function redoEditorSession(session: PluginEditorSession): PluginEditorSession {
  if (session.redoStack.length === 0) return session;
  const next = session.redoStack[session.redoStack.length - 1];
  const nodeExists = next.document.nodes.some((n) => n.nodeId === session.selectedNodeId);
  return {
    ...session,
    draft: next,
    undoStack: [...session.undoStack, session.draft].slice(-32),
    redoStack: session.redoStack.slice(0, -1),
    selectedNodeId: nodeExists ? session.selectedNodeId : (next.document.nodes[0]?.nodeId ?? null),
    issues: validateDraft(next),
  };
}

const SIMULATION_PRESET_LABELS: Record<PluginSimulationPresetId, string> = {
  low_energy_empty: 'Low-Energy Empty Day',
  busy_today: 'Busy Today (4+ Blocks)',
  missing_permissions: 'Missing Permissions',
  boundary_test: 'Validation Boundary Test',
};

export function simulatePluginDraft(
  draft: EditorDraftDocument,
  preset: PluginSimulationPresetId,
  hostSnapshot: HostReadSnapshot,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): PluginSimulationReport {
  const { manifest, document } = compileDraftToManifestAndDoc(draft);
  const simSnapshot: HostReadSnapshot =
    preset === 'low_energy_empty'
      ? {
          todayDateStr: hostSnapshot.todayDateStr,
          openBlocksCount: 0,
          completedBlocksCount: 0,
          plannedMinutes: 0,
          activeSystemsCount: 1,
          activeHabitsCount: 0,
          activePillarsCount: 0,
          isOffline: true,
        }
      : preset === 'busy_today'
      ? {
          ...hostSnapshot,
          openBlocksCount: Math.max(hostSnapshot.openBlocksCount, 4),
          completedBlocksCount: Math.max(hostSnapshot.completedBlocksCount, 2),
          plannedMinutes: Math.max(hostSnapshot.plannedMinutes, 165),
        }
      : preset === 'boundary_test'
      ? { ...hostSnapshot, openBlocksCount: 12, completedBlocksCount: 6 }
      : hostSnapshot;

  const granted =
    preset === 'missing_permissions'
      ? new Set<string>()
      : new Set<string>(manifest.requestedCapabilities);

  const state: PluginInstanceState = {
    pluginId: manifest.pluginId,
    installationId: 'sim_preview',
    dataSchemaVersion: 1,
    values: {},
    lists: {},
    processedCorrelationIds: [],
    updatedAtEpochMs: Date.now(),
  };

  const renderResult = renderPluginDocument(
    manifest,
    document,
    state,
    granted,
    simSnapshot,
    hostProfile
  );

  const actionNode = document.nodes.find((n) =>
    n.type === 'form' || n.type === 'state_write' || n.type === 'host_action' || n.type === 'navigate'
  );

  let simulatedActionStatus = 'applied';
  let simulatedActionMessage = 'Render-only add-on verified';

  if (actionNode) {
    const sampleInputs: Record<string, string> = {};
    for (const v of document.variables) {
      if (v.type === 'number' || v.type === 'duration_minutes') {
        sampleInputs[v.key] = String(v.minNumber ?? 3);
      } else if (v.type === 'boolean') {
        sampleInputs[v.key] = 'true';
      } else {
        sampleInputs[v.key] = 'Simulated calm check-in';
      }
    }
    const exec = executePluginNodeAction(
      manifest,
      document,
      state,
      granted,
      actionNode.nodeId,
      sampleInputs,
      {
        pluginId: manifest.pluginId,
        installationId: 'sim_preview',
        schemaVersion: 1,
        capabilityName: actionNode.capabilityRequired || 'plugin.state.read_write',
        correlationId: `sim_${preset}`,
      },
      hostProfile
    );
    simulatedActionStatus = exec.status;
    simulatedActionMessage = exec.reason;
  }

  return {
    preset,
    presetLabel: SIMULATION_PRESET_LABELS[preset],
    renderResult,
    simulatedActionStatus,
    simulatedActionMessage,
    validationIssues: validateDraft(draft),
  };
}

export function describeNodeForAccessibility(
  node: PluginNodeDef,
  index: number,
  total: number
): string {
  const typeLabel = PLUGIN_NODE_TYPE_LABELS[node.type as PluginNodeTypeId] || node.type;
  const perm = node.capabilityRequired || 'Display only';
  return `Block ${index + 1} of ${total}: ${node.title?.trim() || 'Untitled'}, type ${typeLabel}, capability ${perm}`;
}

export function buildCanonicalDailyCalmSampleEntries(): Record<string, Uint8Array> {
  const manifestObj: PluginManifest = {
    schemaVersion: 1,
    pluginApiVersion: 1,
    pluginId: 'org.cairn.sample.daily_calm_checkin',
    version: '1.0.0',
    versionCode: 1,
    displayName: 'Daily Calm Check-In',
    description:
      'Offline declarative micro-reflection card: tracks energy (1-5), a brief calm note, and Today open/done counts cleanly.',
    author: 'Cairn Sample Studio',
    license: 'MIT',
    provenance: 'local_unsigned_dev',
    iconName: 'extension',
    minHostVersionCode: 36,
    maxHostVersionCode: 999,
    targetSlots: ['today_quick_action', 'plugin_detail'],
    requestedCapabilities: [
      'plugin.state.read_write',
      'host.read.today_summary',
      'host.write.practice_checkin',
      'host.navigate.approved_slot',
    ],
    entryDocument: 'document.json',
    integrityFile: 'SHA256SUMS.json',
    localizationKeys: {},
    dataSchemaVersion: 1,
    migrations: [],
  };
  const docObj: PluginDocument = {
    schemaVersion: 1,
    variables: [
      { key: 'energy_rating', label: 'Energy (1-5)', type: 'number', defaultValue: '4', required: true, minNumber: 1, maxNumber: 5 },
      { key: 'calm_note', label: 'Quiet win or intention', type: 'text', defaultValue: '', required: true },
      { key: 'log_to_host', label: 'Send check-in to reflection log', type: 'boolean', defaultValue: 'true', required: false },
    ],
    nodes: [
      {
        nodeId: 'card_overview',
        type: 'card',
        title: 'Daily Calm Check-In',
        body: 'Today snapshot: {{host.today.openBlocks}} open • {{host.today.completedBlocks}} done. Energy: {{energy_rating}}/5',
        orderIndex: 0,
        themeToken: 'primary',
        accessibilityLabel: 'Daily Calm Check-In summary card showing today counts and current energy',
      },
      {
        nodeId: 'form_checkin',
        type: 'form',
        title: 'Record Steady Check-In',
        body: 'Saved strictly inside isolated plugin storage unless you send to Host Reflection.',
        orderIndex: 1,
        actionLabel: 'Save Check-In',
        capabilityRequired: 'plugin.state.read_write',
        listVariable: 'checkin_entries',
        fields: [
          {
            fieldId: 'field_energy',
            label: 'Energy (1-5)',
            targetVariable: 'energy_rating',
            valueType: 'number',
            required: true,
            placeholder: '1 to 5',
            accessibilityHint: 'Enter energy level between 1 and 5',
          },
          {
            fieldId: 'field_note',
            label: 'Quiet win or intention',
            targetVariable: 'calm_note',
            valueType: 'text',
            required: true,
            placeholder: '5m tea break before deep block',
            accessibilityHint: 'Enter a brief calm reflection note',
          },
          {
            fieldId: 'field_share',
            label: 'Include in host log',
            targetVariable: 'log_to_host',
            valueType: 'boolean',
            required: false,
          },
        ],
        accessibilityLabel: 'Daily Calm Check-In input form',
      },
      {
        nodeId: 'host_checkin_action',
        type: 'host_action',
        title: 'Calm Check-In ({{energy_rating}}/5)',
        body: '{{calm_note}}',
        orderIndex: 2,
        actionLabel: 'Submit to Host Reflection',
        capabilityRequired: 'host.write.practice_checkin',
        visibilityCondition: { variableKey: 'log_to_host', operator: 'equals', expectedValue: 'true' },
        accessibilityLabel: 'Submit check-in note to host reflection journal',
      },
      {
        nodeId: 'nav_timeblock',
        type: 'navigate',
        title: 'Open Time Blocking',
        body: 'Jump directly to your Now / Plan / Review workspace.',
        orderIndex: 3,
        actionLabel: 'Go to Time Blocking',
        capabilityRequired: 'host.navigate.approved_slot',
        targetRoute: 'timeblocking',
        accessibilityLabel: 'Open Time Blocking screen',
      },
      {
        nodeId: 'list_history',
        type: 'list',
        title: 'Recent Check-Ins (Isolated)',
        body: 'Stored in this plugin namespace only.',
        orderIndex: 4,
        listVariable: 'checkin_entries',
        accessibilityLabel: 'Recent saved plugin check-ins',
      },
    ],
    connections: [
      {
        edgeId: 'edge_form_to_host_checkin',
        fromNodeId: 'form_checkin',
        fromPort: 'submitted_text',
        toNodeId: 'host_checkin_action',
        toPort: 'note_in',
        dataType: 'text',
      },
    ],
  };
  const manifestBytes = encodeUtf8(JSON.stringify(manifestObj, null, 2) + '\n');
  const docBytes = encodeUtf8(JSON.stringify(docObj, null, 2) + '\n');
  const sumsBytes = encodeUtf8(
    JSON.stringify(
      {
        'document.json': sha256Hex(docBytes),
        'manifest.json': sha256Hex(manifestBytes),
      },
      null,
      2
    ) + '\n'
  );
  return {
    'manifest.json': manifestBytes,
    'document.json': docBytes,
    'SHA256SUMS.json': sumsBytes,
  };
}

export async function loadSamplePluginBundleBytes(): Promise<Record<string, Uint8Array>> {
  if (typeof fetch === 'function') {
    try {
      const resp = await fetch('/assets/sample_plugins/daily-calm-checkin.bloomplugin');
      if (resp.ok) {
        const buf = new Uint8Array(await resp.arrayBuffer());
        return await readPluginZipAsync(buf);
      }
    } catch {
      // Fall back to deterministic bundled canonical package when offline/static cache absent
    }
  }
  return buildCanonicalDailyCalmSampleEntries();
}
