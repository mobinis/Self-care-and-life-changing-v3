export const PLUGIN_STORAGE_NAMESPACE = 'cairn_plugins_v1';

export type PluginLifecycleState =
  | 'staged'
  | 'validated'
  | 'installed'
  | 'enabled'
  | 'disabled'
  | 'quarantined'
  | 'uninstalled';

export type PluginSlotId = 'today_quick_action' | 'plugin_detail';

export type PluginCapabilityId =
  | 'plugin.state.read_write'
  | 'host.read.today_summary'
  | 'host.write.practice_checkin'
  | 'host.navigate.approved_slot';

export type PluginNodeTypeId =
  | 'card'
  | 'form'
  | 'list'
  | 'state_write'
  | 'variable_set'
  | 'host_action'
  | 'navigate'
  | 'confirmation';

export type PluginValueTypeId = 'text' | 'number' | 'boolean' | 'duration_minutes';

export type EditorCanvasMode = 'visual_drag_drop' | 'accessible_outline';

export type UninstallDataPolicy = 'preserve_data' | 'delete_data';

export type PluginSimulationPresetId =
  | 'low_energy_empty'
  | 'busy_today'
  | 'missing_permissions'
  | 'boundary_test';

export interface PluginQuotas {
  maxPackageBytes: number;
  maxFileCount: number;
  maxNodeCount: number;
  maxEdgeCount: number;
  maxVariableCount: number;
  maxGraphDepth: number;
  maxLoopIterations: number;
  maxExecutionMs: number;
  maxInstanceStateBytes: number;
  maxPayloadStringChars: number;
  maxZipCompressionRatio: number;
}

export interface HostCompatibilityProfile {
  productId: string;
  hostVersionName: string;
  hostVersionCode: number;
  pluginApiVersion: number;
  supportedPackageSchemaVersions: number[];
  supportedNodeTypes: PluginNodeTypeId[];
  availableSlots: PluginSlotId[];
  availableCapabilities: PluginCapabilityId[];
  quotas: PluginQuotas;
  protectedBoundaries: string[];
}

export const PROTECTED_SUBSYSTEMS: readonly string[] = [
  'Room AppDatabase v4 (data/*)',
  'Host Vault STORAGE_VERSION=25',
  'AlarmManager & DirectBootAlarmStore',
  'Alarms/* receivers, services, watchdogs & channels',
  'PinSecurity & EncryptedVault',
  'AndroidManifest.xml & signing identity',
  'BottomNav & Settings security owners',
];

export const APPROVED_HOST_NAVIGATION_ROUTES = [
  'today',
  'timeblocking',
  'growth',
  'reflect',
  'insights',
  'plugins',
  'settings',
] as const;

export type ApprovedHostNavigationRoute = (typeof APPROVED_HOST_NAVIGATION_ROUTES)[number];

export const FORBIDDEN_ARTIFACT_EXTENSIONS = new Set<string>([
  'apk', 'dex', 'jar', 'so', 'dll', 'exe', 'sh', 'bat',
  'js', 'mjs', 'cjs', 'ts', 'html', 'htm', 'class', 'wasm',
]);

export const FORBIDDEN_ARTIFACT_PATHS = new Set<string>([
  'androidmanifest.xml',
  'classes.dex',
]);

export interface PluginCapabilityMeta {
  id: PluginCapabilityId;
  title: string;
  description: string;
  tier: number;
}

export const PLUGIN_CAPABILITY_REGISTRY: Record<PluginCapabilityId, PluginCapabilityMeta> = {
  'plugin.state.read_write': {
    id: 'plugin.state.read_write',
    title: 'Isolated Plugin Storage',
    description: "Read and write private records strictly inside this plugin's own namespace.",
    tier: 0,
  },
  'host.read.today_summary': {
    id: 'host.read.today_summary',
    title: 'Read Today Summary (Read-Only)',
    description: 'View aggregate counts (open/done blocks, planned minutes, active systems) without private journal text.',
    tier: 1,
  },
  'host.write.practice_checkin': {
    id: 'host.write.practice_checkin',
    title: 'Host Reflection Check-In',
    description: 'Append an explicit user-triggered check-in reflection note via the host ViewModel.',
    tier: 2,
  },
  'host.navigate.approved_slot': {
    id: 'host.navigate.approved_slot',
    title: 'Open Approved App Screens',
    description: 'Navigate to approved tabs (Today, Time Blocking, Growth, Reflect, Insights) on tap.',
    tier: 2,
  },
};

export const PLUGIN_NODE_TYPE_LABELS: Record<PluginNodeTypeId, string> = {
  card: 'Summary Card',
  form: 'Input Form',
  list: 'Entries List',
  state_write: 'Write Plugin Record',
  variable_set: 'Set Variable',
  host_action: 'Host Reflection Check-In',
  navigate: 'Navigate Approved Route',
  confirmation: 'Confirm Action',
};

export function createHostCompatibilityProfile(): HostCompatibilityProfile {
  return {
    productId: 'io.github.mobinis.cairn',
    hostVersionName: '3.5.0',
    hostVersionCode: 36,
    pluginApiVersion: 1,
    supportedPackageSchemaVersions: [1],
    supportedNodeTypes: ['card', 'form', 'list', 'state_write', 'variable_set', 'host_action', 'navigate', 'confirmation'],
    availableSlots: ['today_quick_action', 'plugin_detail'],
    availableCapabilities: [
      'plugin.state.read_write',
      'host.read.today_summary',
      'host.write.practice_checkin',
      'host.navigate.approved_slot',
    ],
    quotas: {
      maxPackageBytes: 262_144,
      maxFileCount: 24,
      maxNodeCount: 48,
      maxEdgeCount: 64,
      maxVariableCount: 24,
      maxGraphDepth: 12,
      maxLoopIterations: 64,
      maxExecutionMs: 200,
      maxInstanceStateBytes: 65_536,
      maxPayloadStringChars: 2_000,
      maxZipCompressionRatio: 25,
    },
    protectedBoundaries: [...PROTECTED_SUBSYSTEMS],
  };
}

export interface PluginManifest {
  schemaVersion: number;
  pluginApiVersion: number;
  pluginId: string;
  version: string;
  versionCode: number;
  displayName: string;
  description: string;
  author: string;
  license: string;
  provenance: string;
  iconName: string;
  minHostVersionCode: number;
  maxHostVersionCode: number;
  targetSlots: PluginSlotId[];
  requestedCapabilities: string[];
  entryDocument: string;
  integrityFile: string;
  localizationKeys: Record<string, string>;
  dataSchemaVersion: number;
  migrations: string[];
}

export interface PluginVariableDef {
  key: string;
  label: string;
  type: PluginValueTypeId;
  defaultValue: string;
  required: boolean;
  minNumber?: number;
  maxNumber?: number;
}

export interface PluginFieldDef {
  fieldId: string;
  label: string;
  targetVariable: string;
  valueType: PluginValueTypeId;
  required: boolean;
  placeholder?: string;
  accessibilityHint?: string;
}

export interface PluginVisibilityCondition {
  variableKey: string;
  operator: 'equals' | 'not_equals' | 'non_empty';
  expectedValue: string;
}

export interface PluginNodeDef {
  nodeId: string;
  type: PluginNodeTypeId | string;
  title: string;
  body: string;
  orderIndex: number;
  themeToken?: string;
  actionLabel?: string;
  capabilityRequired?: string;
  listVariable?: string;
  targetVariable?: string;
  targetValue?: string;
  targetRoute?: string;
  visibilityCondition?: PluginVisibilityCondition;
  fields?: PluginFieldDef[];
  accessibilityLabel?: string;
}

export interface PluginConnectionDef {
  edgeId: string;
  fromNodeId: string;
  fromPort: string;
  toNodeId: string;
  toPort: string;
  dataType: PluginValueTypeId | string;
}

export interface PluginDocument {
  schemaVersion: number;
  variables: PluginVariableDef[];
  nodes: PluginNodeDef[];
  connections: PluginConnectionDef[];
}

export interface PluginPackageBundle {
  manifest: PluginManifest;
  document: PluginDocument;
  sha256Sums: Record<string, string>;
  manifestSha256: string;
}

export interface InstalledPluginRecord {
  pluginId: string;
  installationId: string;
  displayName: string;
  description: string;
  activeVersion: string;
  activeVersionCode: number;
  previousVersion?: string;
  previousVersionCode?: number;
  lifecycleState: PluginLifecycleState;
  provenance: string;
  targetSlots: PluginSlotId[];
  approvedCapabilities: string[];
  manifestSha256: string;
  installedAtEpochMs: number;
  updatedAtEpochMs: number;
  lastError?: string;
  failureCount: number;
}

export interface PluginRegistryEnvelope {
  schemaVersion: number;
  plugins: InstalledPluginRecord[];
}

export interface PluginInstanceState {
  pluginId: string;
  installationId: string;
  dataSchemaVersion: number;
  values: Record<string, string>;
  lists: Record<string, string[]>;
  processedCorrelationIds: string[];
  updatedAtEpochMs: number;
}

export interface PluginValidationIssue {
  severity: 'error' | 'warning';
  code: string;
  message: string;
  nodeId?: string;
}

export interface PluginValidationReport {
  valid: boolean;
  manifest?: PluginManifest;
  document?: PluginDocument;
  manifestSha256: string;
  issues: PluginValidationIssue[];
  isDevelopmentWarningRequired: boolean;
  dataEffectSummary: string;
}

export interface HostReadSnapshot {
  todayDateStr: string;
  openBlocksCount: number;
  completedBlocksCount: number;
  plannedMinutes: number;
  activeSystemsCount: number;
  activeHabitsCount: number;
  activePillarsCount: number;
  isOffline: boolean;
}

export interface PluginRenderedNode {
  node: PluginNodeDef;
  resolvedTitle: string;
  resolvedBody: string;
}

export interface PluginRenderResult {
  ok: boolean;
  visibleNodes: PluginRenderedNode[];
  resolvedVariables: Record<string, string>;
  listItems: Record<string, string[]>;
  errorMessage?: string;
}

export interface PluginActionExecutionContext {
  pluginId: string;
  installationId: string;
  schemaVersion: number;
  capabilityName: string;
  correlationId: string;
  cancelled?: boolean;
}

export type HostMediatedIntent =
  | { kind: 'log_practice_checkin'; pluginId: string; title: string; note: string }
  | { kind: 'navigate_to_route'; route: ApprovedHostNavigationRoute };

export interface PluginExecutionResult {
  status: 'applied' | 'duplicate' | 'rejected' | 'cancelled';
  reason: string;
  nextState: PluginInstanceState;
  hostIntents: HostMediatedIntent[];
}

export interface EditorDraftDocument {
  draftId: string;
  pluginId: string;
  displayName: string;
  description: string;
  version: string;
  targetSlots: PluginSlotId[];
  requestedCapabilities: string[];
  document: PluginDocument;
  updatedAtEpochMs: number;
}

export interface PluginPaletteItem {
  id: string;
  category: 'UI' | 'Data' | 'Logic' | 'Host Actions';
  title: string;
  description: string;
  nodeType: PluginNodeTypeId;
  defaultTitle: string;
  defaultBody: string;
  defaultActionLabel?: string;
  capabilityRequired?: PluginCapabilityId;
  defaultRoute?: ApprovedHostNavigationRoute;
}

export interface PluginStarterTemplate {
  id: string;
  title: string;
  summary: string;
  draft: EditorDraftDocument;
}

export interface PluginEditorSession {
  draft: EditorDraftDocument;
  selectedNodeId: string | null;
  mode: EditorCanvasMode;
  paletteQuery: string;
  paletteCategory: 'All' | 'UI' | 'Data' | 'Logic' | 'Host Actions';
  undoStack: EditorDraftDocument[];
  redoStack: EditorDraftDocument[];
  issues: PluginValidationIssue[];
}

export interface PluginSimulationReport {
  preset: PluginSimulationPresetId;
  presetLabel: string;
  renderResult: PluginRenderResult;
  simulatedActionStatus: string;
  simulatedActionMessage: string;
  validationIssues: PluginValidationIssue[];
}
