export const PLUGIN_STORAGE_NAMESPACE = 'cairn_plugins_v1';

export type PluginLifecycleState =
  | 'discovered'
  | 'validated'
  | 'staged'
  | 'installed'
  | 'enabled'
  | 'disabled'
  | 'quarantined'
  | 'removed'
  | 'uninstalled';

export const CORE_PLUGIN_SLOTS = ['approved.plugin.detail'] as const;

export const TIER3_CONTRIBUTION_SLOTS = [
  'home.card',
  'quick.action',
  'growth.hub',
  'systems.specialist_hub',
  'insights.tool',
  'time_block.companion',
  'settings.section',
  'search.provider',
] as const;

export type Tier3ContributionSlotId = (typeof TIER3_CONTRIBUTION_SLOTS)[number];

export const APPROVED_PLUGIN_SLOTS = [
  ...CORE_PLUGIN_SLOTS,
  ...TIER3_CONTRIBUTION_SLOTS,
] as const;
export type PluginSlotId = (typeof APPROVED_PLUGIN_SLOTS)[number];

export const CORE_PLUGIN_CAPABILITIES = [
  'plugin.metadata',
  'plugin.storage',
  'plugin.themeTokens',
  'plugin.localComputation',
] as const;

export const TIER3_PLUGIN_CAPABILITIES = [
  'plugin.slot.contribute',
  'plugin.projection.todaySummary',
  'plugin.projection.timeBlockSummary',
  'plugin.command.queueSuggestion',
  'plugin.command.openHostRoute',
] as const;

export const TIER4_PLUGIN_CAPABILITIES = [
  'plugin.appearance.themePack',
  'plugin.appearance.fontPack',
  'plugin.appearance.motionPack',
  'plugin.media.audioPack',
  'plugin.media.ringtoneCatalog',
  'plugin.appearance.watchCatalog',
] as const;

export const ALLOWED_PLUGIN_CAPABILITIES = [
  ...CORE_PLUGIN_CAPABILITIES,
  ...TIER3_PLUGIN_CAPABILITIES,
  ...TIER4_PLUGIN_CAPABILITIES,
] as const;

export type PluginCapabilityId = (typeof ALLOWED_PLUGIN_CAPABILITIES)[number];

export const EXPLICITLY_DENIED_CAPABILITIES: readonly string[] = [
  'host.read.*',
  'host.write.*',
  'host.navigate.*',
  'host.read.today_summary',
  'host.write.practice_checkin',
  'host.navigate.approved_slot',
  'host.alarm.*',
  'host.reminder.*',
  'host.notification.*',
  'host.background.*',
  'host.network.*',
  'host.filesystem.*',
  'host.contacts.*',
  'host.location.*',
  'host.microphone.*',
  'host.camera.*',
  'host.media.*',
  'host.direct_boot.*',
  'host.intent.*',
  'host.room.*',
  'host.datastore.*',
  'host.security.*',
  'host.identity.*',
  'host.manifest.*',
  'host.webview.*',
  'host.reflection.*',
];

export function isExplicitlyDeniedCapability(capabilityId: string): boolean {
  if ((ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(capabilityId)) {
    return false;
  }
  if (EXPLICITLY_DENIED_CAPABILITIES.includes(capabilityId)) {
    return true;
  }
  return EXPLICITLY_DENIED_CAPABILITIES.some(
    (pattern) => pattern.endsWith('.*') && capabilityId.startsWith(pattern.slice(0, -1))
  );
}

export const ALLOWED_THEME_TOKENS = [
  'surface',
  'surfaceVariant',
  'primary',
  'secondary',
  'error',
] as const;

export type PluginThemeToken = (typeof ALLOWED_THEME_TOKENS)[number];

export type PluginNodeTypeId =
  | 'card'
  | 'form'
  | 'record_list'
  | 'state_write'
  | 'delete_record'
  | 'variable_set'
  | 'confirmation'
  | 'container'
  | 'navigate_route'
  | 'search_bar'
  | 'timer_countdown'
  | 'distill_note'
  | 'wikilink_index';

export const NODE_DEFAULT_CAPABILITIES: Record<PluginNodeTypeId, PluginCapabilityId | null> = {
  card: 'plugin.metadata',
  form: 'plugin.storage',
  record_list: 'plugin.storage',
  state_write: 'plugin.storage',
  delete_record: 'plugin.storage',
  variable_set: 'plugin.localComputation',
  confirmation: 'plugin.localComputation',
  container: null,
  navigate_route: 'plugin.localComputation',
  search_bar: 'plugin.storage',
  timer_countdown: 'plugin.localComputation',
  distill_note: 'plugin.localComputation',
  wikilink_index: 'plugin.storage',
};

export const PLUGIN_NODE_TYPE_LABELS: Record<PluginNodeTypeId, string> = {
  card: 'Summary Card',
  form: 'Input Form',
  record_list: 'Recent Records List',
  state_write: 'Write Plugin Record',
  delete_record: 'Delete Plugin Record (Confirmed)',
  variable_set: 'Set Local Variable',
  confirmation: 'Confirm Step',
  container: 'Section Container',
  navigate_route: 'Sub-Screen Route Link',
  search_bar: 'Local Search & Filter',
  timer_countdown: 'Bounded UI Countdown',
  distill_note: 'Rule-Based Distiller',
  wikilink_index: '[[WikiLink]] Backlinks',
};

export const ALLOWED_VALUE_TYPES = [
  'text',
  'enum',
  'boolean',
  'number',
  'duration_minutes',
  'utc_timestamp',
  'record_list',
] as const;

export type PluginValueTypeId = (typeof ALLOWED_VALUE_TYPES)[number];

export type EditorCanvasMode = 'visual_drag_drop' | 'accessible_outline';

export type UninstallDataPolicy = 'preserve_data' | 'delete_data';

export type PluginSimulationPresetId =
  | 'empty_offline'
  | 'saved_record'
  | 'missing_permissions'
  | 'boundary_quota';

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
  maxRecordsPerCollection: number;
  maxPayloadStringChars: number;
  maxNoteUnicodeChars: number;
  maxAssetBytes: number;
  maxZipCompressionRatio: number;
  maxTier2PackageBytes: number;
  maxTier2FileCount: number;
  maxTier2NodeCount: number;
  maxTier2EdgeCount: number;
  maxTier2VariableCount: number;
  maxTier2LoopIterations: number;
  maxTier2InstanceStateBytes: number;
  maxTier2RecordsPerCollection: number;
  maxTier2PayloadStringChars: number;
}

export const DEFAULT_PLUGIN_QUOTAS: PluginQuotas = {
  maxPackageBytes: 262_144,
  maxFileCount: 32,
  maxNodeCount: 100,
  maxEdgeCount: 128,
  maxVariableCount: 24,
  maxGraphDepth: 10,
  maxLoopIterations: 64,
  maxExecutionMs: 200,
  maxInstanceStateBytes: 65_536,
  maxRecordsPerCollection: 500,
  maxPayloadStringChars: 2_000,
  maxNoteUnicodeChars: 280,
  maxAssetBytes: 65_536,
  maxZipCompressionRatio: 25,
  maxTier2PackageBytes: 1_048_576,
  maxTier2FileCount: 64,
  maxTier2NodeCount: 250,
  maxTier2EdgeCount: 320,
  maxTier2VariableCount: 64,
  maxTier2LoopIterations: 256,
  maxTier2InstanceStateBytes: 2_097_152,
  maxTier2RecordsPerCollection: 5_000,
  maxTier2PayloadStringChars: 12_000,
};

export function quotasForTier(
  tier: number,
  baseQuotas: PluginQuotas = DEFAULT_PLUGIN_QUOTAS
): PluginQuotas {
  if (tier >= 2) {
    return {
      ...baseQuotas,
      maxPackageBytes: baseQuotas.maxTier2PackageBytes,
      maxFileCount: baseQuotas.maxTier2FileCount,
      maxNodeCount: baseQuotas.maxTier2NodeCount,
      maxEdgeCount: baseQuotas.maxTier2EdgeCount,
      maxVariableCount: baseQuotas.maxTier2VariableCount,
      maxLoopIterations: baseQuotas.maxTier2LoopIterations,
      maxInstanceStateBytes: baseQuotas.maxTier2InstanceStateBytes,
      maxRecordsPerCollection: baseQuotas.maxTier2RecordsPerCollection,
      maxPayloadStringChars: baseQuotas.maxTier2PayloadStringChars,
    };
  }
  return baseQuotas;
}

export interface HostCompatibilityProfile {
  productId: string;
  namespace: string;
  hostVersionName: string;
  hostVersionCode: number;
  sourceRevision: string;
  pluginApiVersion: number;
  pluginApiSemverRange: string;
  packageFormatVersion: number;
  supportedPackageSchemaVersions: number[];
  acceptedManifestFields: string[];
  supportedNodeTypes: PluginNodeTypeId[];
  supportedValueTypes: PluginValueTypeId[];
  availableSlots: PluginSlotId[];
  availableCapabilities: PluginCapabilityId[];
  deniedCapabilities: string[];
  localAiAssistStatus: string;
  supportedTiers: number[];
  plannedOrDeferredTiers: number[];
  hostNativeOnlyTiers: number[];
  allowedThemeTokens: PluginThemeToken[];
  lifecycleStates: PluginLifecycleState[];
  executionCancellable: boolean;
  offlineBehavior: string;
  quotas: PluginQuotas;
  protectedBoundaries: string[];
  unsupportedFeatures: string[];
  profileContractVersion: number;
}

export const PROTECTED_SUBSYSTEMS: readonly string[] = [
  'AlarmManager and alarm scheduling (alarms/*)',
  'Direct Boot storage (DeviceProtectedAlarmStore, DirectBootAlarmCodec)',
  'Boot/time receivers (BootReceiver, AlarmReceiver)',
  'Ringing/full-screen alarm services (HardAlarmActivity, AlarmRingingService)',
  'Protected notification channels (AlarmChannelManager)',
  'Watchdogs and diagnostics (AlarmWatchdogWorker, DeviceSelfTestRunner)',
  'PIN/security & keystore cipher (PinSecurity, PinAttemptLimiter, AndroidKeystoreJournalCipher)',
  'Application ID (io.github.mobinis.cairn), namespace (com.selfcarehero.nativeapp), signing & AndroidManifest.xml',
  'Host Room AppDatabase v4 (data/*), DataStore & JSON Vault STORAGE_VERSION=25',
  'Host migrations (1->2->3->4) and host backup/import (BackupEngine, BackupSafManager)',
];

export const FORBIDDEN_ARTIFACT_EXTENSIONS = new Set<string>([
  'apk', 'aab', 'dex', 'jar', 'so', 'elf', 'dll', 'exe', 'sh', 'bat', 'cmd',
  'ps1', 'js', 'mjs', 'cjs', 'ts', 'tsx', 'jsx', 'html', 'htm', 'xhtml',
  'class', 'wasm', 'py', 'rb', 'pl', 'php', 'kt', 'java',
]);

export const FORBIDDEN_ARTIFACT_PATHS = new Set<string>([
  'androidmanifest.xml',
  'classes.dex',
  'resources.arsc',
]);

export const FORBIDDEN_CONTENT_PATTERNS: readonly RegExp[] = [
  /https?:\/\//i,
  /wss?:\/\//i,
  /ftp:\/\//i,
  /<script\b/i,
  /\bjavascript:/i,
  /\bRuntime\.getRuntime\b/,
  /\bProcessBuilder\b/,
  /\bClassLoader\b/,
  /\bSystem\.loadLibrary\b/,
  /\bAlarmManager\b/,
  /\bDirectBoot/i,
  /\bWebView\b/,
];

export interface PluginCapabilityMeta {
  id: PluginCapabilityId;
  title: string;
  description: string;
  tier: number;
}

export const PLUGIN_CAPABILITY_REGISTRY: Record<PluginCapabilityId, PluginCapabilityMeta> = {
  'plugin.metadata': {
    id: 'plugin.metadata',
    title: 'Read Own Package Metadata',
    description: "Read this plugin's own declared name, version, description, and schema info.",
    tier: 0,
  },
  'plugin.storage': {
    id: 'plugin.storage',
    title: 'Isolated Plugin Storage',
    description: "Create, list, and confirm-delete private records strictly inside this plugin's own storage namespace.",
    tier: 0,
  },
  'plugin.themeTokens': {
    id: 'plugin.themeTokens',
    title: 'Host Semantic Theme Tokens',
    description: 'Use Cairn Material 3 semantic surface, primary, secondary, and error theme tokens and accessible defaults.',
    tier: 0,
  },
  'plugin.localComputation': {
    id: 'plugin.localComputation',
    title: 'Bounded Local Computation',
    description: 'Run deterministic form validation, enum checks, idempotency deduplication, and local variable updates offline.',
    tier: 0,
  },
  'plugin.slot.contribute': {
    id: 'plugin.slot.contribute',
    title: 'Host Contribution Slots',
    description: 'Render bounded, error-isolated declarative cards inside opt-in Today, Growth, Systems, Time Blocking, Insights, Settings, or Search slots.',
    tier: 3,
  },
  'plugin.projection.todaySummary': {
    id: 'plugin.projection.todaySummary',
    title: 'Redacted Today Summary Projection',
    description: 'Read strictly redacted daily counts (done/open tasks, energy tier, active systems) with zero personal notes or PINs.',
    tier: 3,
  },
  'plugin.projection.timeBlockSummary': {
    id: 'plugin.projection.timeBlockSummary',
    title: 'Redacted Time-Block Summary Projection',
    description: 'Read strictly redacted daily planned/completed minutes and next block window with zero private task notes.',
    tier: 3,
  },
  'plugin.command.queueSuggestion': {
    id: 'plugin.command.queueSuggestion',
    title: 'User-Confirmed Suggestion Queue',
    description: 'Propose an uncommitted habit or time-block draft suggestion; applies ONLY after explicit user confirmation inside the rate-limited broker.',
    tier: 3,
  },
  'plugin.command.openHostRoute': {
    id: 'plugin.command.openHostRoute',
    title: 'User-Confirmed Safe Navigation',
    description: 'Navigate to an approved non-sensitive host tab on explicit user tap (never triggers alarms or lock settings).',
    tier: 3,
  },
  'plugin.appearance.themePack': {
    id: 'plugin.appearance.themePack',
    title: 'WCAG-Audited Theme Pack',
    description: 'Declare light/dark palette tokens validated offline for >= 4.5:1 text / >= 3.0:1 UI contrast with automatic rollback.',
    tier: 4,
  },
  'plugin.appearance.fontPack': {
    id: 'plugin.appearance.fontPack',
    title: 'Local Font Pack & Scale',
    description: 'Select allowlisted local typography pairings and dynamic scale multipliers without remote font URLs.',
    tier: 4,
  },
  'plugin.appearance.motionPack': {
    id: 'plugin.appearance.motionPack',
    title: 'Bounded Motion & Animation Pack',
    description: 'Declare <= 350ms easing presets that automatically collapse to 0ms when host reduced-motion is enabled.',
    tier: 4,
  },
  'plugin.media.audioPack': {
    id: 'plugin.media.audioPack',
    title: 'Offline Non-Alarm Audio Pack',
    description: 'Play bounded procedural mindfulness chimes and focus bells strictly outside protected phone alarm channels.',
    tier: 4,
  },
  'plugin.media.ringtoneCatalog': {
    id: 'plugin.media.ringtoneCatalog',
    title: 'Guarded Ringtone Catalog Preview',
    description: 'Browse and preview user-confirmed mindfulness cue tones isolated from Direct Boot and phone alarm channels.',
    tier: 4,
  },
  'plugin.appearance.watchCatalog': {
    id: 'plugin.appearance.watchCatalog',
    title: 'Preview-Only Watch & Dial Catalog',
    description: 'Preview radial dials and watch faces offline inside Cairn Studio (hardware wearable sync remains preview-only).',
    tier: 4,
  },
};

export interface SlotBudgetSpec {
  slotId: PluginSlotId;
  title: string;
  maxActivePlugins: number;
  maxNodesPerPlugin: number;
  requiresTier: number;
}

export const PLUGIN_SLOT_BUDGETS: Record<PluginSlotId, SlotBudgetSpec> = {
  'approved.plugin.detail': {
    slotId: 'approved.plugin.detail',
    title: 'Plugin Detail Runner',
    maxActivePlugins: 16,
    maxNodesPerPlugin: 250,
    requiresTier: 1,
  },
  'home.card': {
    slotId: 'home.card',
    title: 'Today Home Card',
    maxActivePlugins: 3,
    maxNodesPerPlugin: 8,
    requiresTier: 3,
  },
  'quick.action': {
    slotId: 'quick.action',
    title: 'Today Quick Action',
    maxActivePlugins: 3,
    maxNodesPerPlugin: 4,
    requiresTier: 3,
  },
  'growth.hub': {
    slotId: 'growth.hub',
    title: 'Growth Hub Contribution',
    maxActivePlugins: 3,
    maxNodesPerPlugin: 25,
    requiresTier: 3,
  },
  'systems.specialist_hub': {
    slotId: 'systems.specialist_hub',
    title: 'Systems Specialist Hub',
    maxActivePlugins: 3,
    maxNodesPerPlugin: 25,
    requiresTier: 3,
  },
  'insights.tool': {
    slotId: 'insights.tool',
    title: 'Insights Companion Tool',
    maxActivePlugins: 3,
    maxNodesPerPlugin: 12,
    requiresTier: 3,
  },
  'time_block.companion': {
    slotId: 'time_block.companion',
    title: 'Time-Block Companion',
    maxActivePlugins: 2,
    maxNodesPerPlugin: 8,
    requiresTier: 3,
  },
  'settings.section': {
    slotId: 'settings.section',
    title: 'Settings Add-On Section',
    maxActivePlugins: 2,
    maxNodesPerPlugin: 12,
    requiresTier: 3,
  },
  'search.provider': {
    slotId: 'search.provider',
    title: 'Local Federated Search Provider',
    maxActivePlugins: 5,
    maxNodesPerPlugin: 8,
    requiresTier: 3,
  },
};

export interface TodaySummaryProjection {
  dateIso: string;
  totalHabitsCount: number;
  completedHabitsCount: number;
  activeSystemsCount: number;
  energyMode: 'low_energy' | 'standard';
  overdueBlocksCount: number;
  scheduledBlocksCount: number;
}

export interface TimeBlockSummaryProjection {
  dateIso: string;
  plannedMinutesTotal: number;
  completedMinutesTotal: number;
  activeCategoryLabel: string;
  nextWindowLabel: string;
  blocksRemainingCount: number;
}

export type HostBrokerCommandType = 'queue_suggestion' | 'open_host_route';

export interface HostCommandProposal {
  proposalId: string;
  pluginId: string;
  commandType: HostBrokerCommandType;
  title: string;
  summary: string;
  targetRoute?: 'today' | 'timeblocking' | 'growth' | 'insights' | 'settings';
  suggestionKind?: 'reflection_prompt' | 'focus_block_draft' | 'habit_nudge' | 'timeblock';
  suggestionDurationMin?: number;
  createdAtEpochMs: number;
}

export interface PluginHostCommandTrigger {
  label: string;
  commandType: HostBrokerCommandType;
  title: string;
  summary: string;
  targetRoute?: 'today' | 'timeblocking' | 'growth' | 'insights' | 'settings';
  suggestionKind?: 'reflection_prompt' | 'focus_block_draft' | 'habit_nudge' | 'timeblock';
  suggestionDurationMin?: number;
}

export interface ThemeVariantPalette {
  bg: string;
  surface: string;
  surfaceSunken: string;
  text: string;
  text2: string;
  primary: string;
  onPrimary: string;
  ember: string;
  emberText: string;
  line: string;
}

export interface PluginThemePack {
  packId: string;
  name: string;
  description: string;
  light: ThemeVariantPalette;
  dark: ThemeVariantPalette;
}

export interface PluginFontPack {
  packId: string;
  name: string;
  displayFont: 'system-sans' | 'inter' | 'serif-editorial' | 'mono-tabular' | 'rounded-humanist';
  bodyFont: 'system-sans' | 'inter' | 'serif-editorial' | 'mono-tabular' | 'rounded-humanist';
  monoFont: 'mono-tabular' | 'system-mono';
  scaleFactor: number;
}

export interface PluginMotionPack {
  packId: string;
  name: string;
  durationMs: number;
  easing: 'ease-out' | 'cubic-bezier(0.2, 0.8, 0.2, 1)' | 'linear';
  obeysReducedMotion: true;
}

export interface PluginAudioToneSpec {
  toneId: string;
  label: string;
  category: 'mindfulness_bell' | 'focus_chime' | 'breath_cue';
  waveform: 'sine' | 'triangle';
  frequenciesHz: number[];
  durationMs: number;
  gainCap: number;
  channelIsolation: 'NON_ALARM_MEDIA_ONLY';
}

export interface PluginAudioPack {
  packId: string;
  name: string;
  description: string;
  alarmChannelTouched: false;
  tones: PluginAudioToneSpec[];
}

export interface WatchDialPreset {
  dialId: string;
  name: string;
  layout: 'minimal_ring' | 'focus_arc' | 'circadian_quadrant' | 'breath_cadence' | 'ring_focus';
  accentToken: PluginThemeToken;
  showsNextBlockWindow: boolean;
  showsHabitRatio: boolean;
  syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK';
}

export interface PluginAppearancePackBundle {
  themePack?: PluginThemePack;
  fontPack?: PluginFontPack;
  motionPack?: PluginMotionPack;
  audioPack?: PluginAudioPack;
  watchCatalog?: WatchDialPreset[];
}

export function createHostCompatibilityProfile(): HostCompatibilityProfile {
  return {
    productId: 'io.github.mobinis.cairn',
    namespace: 'com.selfcarehero.nativeapp',
    hostVersionName: '3.5.0',
    hostVersionCode: 36,
    sourceRevision: 'UNKNOWN',
    pluginApiVersion: 1,
    pluginApiSemverRange: '>=1.0.0 <2.0.0',
    packageFormatVersion: 1,
    supportedPackageSchemaVersions: [1],
    acceptedManifestFields: [
      'schemaVersion', 'pluginApiVersion', 'pluginId', 'version', 'versionCode', 'tier',
      'displayName', 'description', 'author', 'license', 'provenance',
      'signatureStatus', 'iconName', 'minHostVersionCode', 'maxHostVersionCode',
      'targetSlots', 'requestedCapabilities', 'networkAllowed', 'alarmsAllowed',
      'notificationsAllowed', 'backgroundWorkAllowed', 'storage',
      'entryDocument', 'integrityFile', 'assets', 'localizationKeys',
      'dataSchemaVersion', 'migrations',
    ],
    supportedNodeTypes: [
      'card', 'form', 'record_list', 'state_write', 'delete_record',
      'variable_set', 'confirmation', 'container', 'navigate_route',
      'search_bar', 'timer_countdown', 'distill_note', 'wikilink_index',
    ],
    supportedValueTypes: [
      'text', 'enum', 'boolean', 'number', 'duration_minutes', 'utc_timestamp', 'record_list',
    ],
    availableSlots: [...APPROVED_PLUGIN_SLOTS],
    availableCapabilities: [...ALLOWED_PLUGIN_CAPABILITIES],
    deniedCapabilities: [...EXPLICITLY_DENIED_CAPABILITIES],
    localAiAssistStatus: 'UNAVAILABLE_NEEDS_DECISION',
    supportedTiers: [1, 2, 3, 4],
    plannedOrDeferredTiers: [],
    hostNativeOnlyTiers: [5],
    allowedThemeTokens: [...ALLOWED_THEME_TOKENS],
    lifecycleStates: [
      'discovered', 'validated', 'staged', 'installed',
      'enabled', 'disabled', 'quarantined', 'removed', 'uninstalled',
    ],
    executionCancellable: true,
    offlineBehavior: 'OFFLINE_ONLY_NO_NETWORK',
    quotas: { ...DEFAULT_PLUGIN_QUOTAS },
    protectedBoundaries: [...PROTECTED_SUBSYSTEMS],
    unsupportedFeatures: [
      'Tier 5 hardware wearable SDK telemetry sync & unmediated host OS ringtone receiver injection',
    ],
    profileContractVersion: 1,
  };
}

export interface PluginStorageSpec {
  namespace: string;
  schemaVersion: number;
  quotaBytes: number;
  retention: string;
}

export interface PluginManifest {
  schemaVersion: number;
  pluginApiVersion: number;
  pluginId: string;
  version: string;
  versionCode: number;
  tier?: number;
  displayName: string;
  description: string;
  author: string;
  license: string;
  provenance: string;
  signatureStatus?: string;
  iconName: string;
  minHostVersionCode: number;
  maxHostVersionCode: number;
  targetSlots: string[];
  requestedCapabilities: string[];
  networkAllowed?: boolean;
  alarmsAllowed?: boolean;
  notificationsAllowed?: boolean;
  backgroundWorkAllowed?: boolean;
  storage?: PluginStorageSpec;
  entryDocument: string;
  integrityFile: string;
  assets?: string[];
  localizationKeys: Record<string, string>;
  dataSchemaVersion: number;
  migrations: string[];
}

export interface PluginScreenRouteDef {
  routeId: string;
  title: string;
  description?: string;
}

export interface PluginCollectionDef {
  collectionId: string;
  title: string;
  searchableFields?: string[];
  supportsTags?: boolean;
  supportsDrafts?: boolean;
}

export interface PluginVariableDef {
  key: string;
  label: string;
  type: PluginValueTypeId | string;
  defaultValue: string;
  required: boolean;
  enumOptions?: string[];
  maxLength?: number | null;
  minNumber?: number | null;
  maxNumber?: number | null;
}

export interface PluginFieldDef {
  fieldId: string;
  label: string;
  targetVariable: string;
  valueType: PluginValueTypeId | string;
  required: boolean;
  enumOptions?: string[];
  maxLength?: number | null;
  placeholder?: string;
  accessibilityHint?: string;
}

export interface PluginVisibilityCondition {
  variableKey: string;
  operator: 'equals' | 'not_equals' | 'non_empty' | string;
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
  capabilityRequired?: string | null;
  recordCollection?: string | null;
  targetVariable?: string | null;
  targetValue?: string | null;
  requiresConfirmation?: boolean;
  confirmationPrompt?: string;
  emptyStateMessage?: string;
  visibilityCondition?: PluginVisibilityCondition | null;
  fields?: PluginFieldDef[];
  accessibilityLabel?: string;
  parentId?: string | null;
  minTouchTargetDp?: number;
  routeId?: string;
  targetRouteId?: string | null;
  targetRouteArgs?: Record<string, string>;
  timerMinutes?: number;
  sourceNodeId?: string | null;
  linkTargetCollection?: string | null;
  debounceMs?: number;
  autoPause?: boolean;
  soundHook?: string;
  includeBacklinks?: boolean;
  excludeArchived?: boolean;
  allowDanglingCreation?: boolean;
  hostCommand?: PluginHostCommandTrigger | null;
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
  routes?: PluginScreenRouteDef[];
  collections?: PluginCollectionDef[];
  variables: PluginVariableDef[];
  nodes: PluginNodeDef[];
  connections: PluginConnectionDef[];
  appearancePack?: PluginAppearancePackBundle;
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
  tier?: number;
  previousVersion?: string;
  previousVersionCode?: number;
  lifecycleState: PluginLifecycleState;
  provenance: string;
  signatureStatus?: string;
  targetSlots: string[];
  approvedCapabilities: string[];
  manifestSha256: string;
  dataSchemaVersion?: number;
  installedAtEpochMs: number;
  updatedAtEpochMs: number;
  lastError?: string;
  failureCount: number;
}

export interface PluginRegistryEnvelope {
  schemaVersion: number;
  plugins: InstalledPluginRecord[];
}

export interface PluginRecordItem {
  id: string;
  pluginId: string;
  schemaVersion: number;
  fields: Record<string, string>;
  summary: string;
  createdAt: string;
  updatedAt: string;
  idempotencyKey: string;
  tags?: string[];
  isDraft?: boolean;
  isFavorite?: boolean;
  isArchived?: boolean;
  wikiLinks?: string[];
  editHistoryCount?: number;
}

export interface PluginInstanceState {
  pluginId: string;
  installationId: string;
  dataSchemaVersion: number;
  packageFingerprint?: string;
  migrationVersion?: number;
  displayName?: string;
  values: Record<string, string>;
  records: Record<string, PluginRecordItem[]>;
  processedCorrelationIds: string[];
  updatedAtEpochMs: number;
  activeRouteId?: string;
  routeStack?: string[];
  routeArgs?: Record<string, string>;
}

export interface PluginRollbackSnapshot {
  pluginId: string;
  previousVersion: string;
  previousVersionCode: number;
  previousManifestSha256: string;
  previousApprovedCapabilities: string[];
  previousDataSchemaVersion: number;
  previousInstanceState: PluginInstanceState;
  capturedAtEpochMs: number;
}

export interface OrphanedPluginDataSummary {
  pluginId: string;
  displayName: string;
  installationId: string;
  packageFingerprint: string;
  dataSchemaVersion: number;
  migrationVersion: number;
  recordCount: number;
  byteSize: number;
  updatedAtEpochMs: number;
  stateKey: string;
}

export interface RelinkValidationReport {
  allowed: boolean;
  pluginId: string;
  displayName: string;
  oldInstallationId: string;
  oldPackageFingerprint: string;
  newPackageFingerprint: string;
  oldSchemaVersion: number;
  newSchemaVersion: number;
  oldApprovedCapabilities: string[];
  newRequestedCapabilities: string[];
  newlyAddedCapabilities: string[];
  migrationRequired: boolean;
  migrationPathAvailable: boolean;
  recordCount: number;
  blockReason?: string | null;
  warnings: string[];
}

export interface PluginDataBackupEnvelope {
  format: string;
  pluginId: string;
  displayName: string;
  installationId: string;
  activeVersion: string;
  packageFingerprint: string;
  dataSchemaVersion: number;
  migrationVersion: number;
  exportedAtEpochMs: number;
  instanceState: PluginInstanceState;
}

export interface StagedDataImportPreview {
  valid: boolean;
  pluginId: string;
  schemaVersion: number;
  incomingRecordCount: number;
  incomingBytes: number;
  collectionCounts: Record<string, number>;
  issues: PluginValidationIssue[];
  parsedState?: PluginInstanceState;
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

export interface WikiLinkToken {
  raw: string;
  targetTitle: string;
  alias?: string | null;
  normalizedKey: string;
}

export interface BacklinkReference {
  sourceRecordId: string;
  sourceTitle: string;
  targetTitle: string;
}

export interface DanglingWikiLink {
  targetTitle: string;
  normalizedKey: string;
  referencedByIds: string[];
}

export interface WikiLinkIndexReport {
  totalNotes: number;
  noteTitlesByKey: Record<string, string>;
  outgoingByRecordId: Record<string, WikiLinkToken[]>;
  backlinksByRecordId: Record<string, BacklinkReference[]>;
  danglingLinks: DanglingWikiLink[];
}

export interface RuleDistillationResult {
  noticeBanner: string;
  normalizedInputLength: number;
  wasTruncated: boolean;
  headings: string[];
  bullets: string[];
  openQuestions: string[];
  nextActions: string[];
  wikiLinks: string[];
  preservedSourceLines: string[];
  structuredMarkdown: string;
}

export interface SearchQueryOptions {
  queryText?: string;
  collectionId?: string | null;
  tagFilter?: string | null;
  paraFilter?: string | null;
  favoritesOnly?: boolean;
  draftsOnly?: boolean;
  includeArchived?: boolean;
  limit?: number;
}

export interface SearchResultItem {
  collectionId: string;
  record: PluginRecordItem;
  matchSnippet: string;
  relevanceScore: number;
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
  recordCollections: Record<string, PluginRecordItem[]>;
  errorMessage?: string;
  activeRouteId: string;
  availableRoutes: PluginScreenRouteDef[];
  routeStack: string[];
  wikiLinkIndex?: WikiLinkIndexReport | null;
}

export interface PluginActionExecutionContext {
  pluginId: string;
  installationId: string;
  schemaVersion: number;
  capabilityName: string;
  correlationId: string;
  nowEpochMs?: number;
  targetRecordId?: string | null;
  confirmed?: boolean;
  cancelled?: boolean;
}

export interface PluginExecutionResult {
  status: 'applied' | 'duplicate' | 'rejected' | 'cancelled';
  reason: string;
  nextState: PluginInstanceState;
}

export interface BuilderComponentDef {
  componentId: string;
  name: string;
  sourceNodeType: string;
  properties: Record<string, string>;
  createdAtEpochMs: number;
}

export type BuilderDropPlacement = 'before' | 'inside' | 'after';

export type BuilderOutlineOp =
  | 'select'
  | 'add_child'
  | 'move_up'
  | 'move_down'
  | 'indent'
  | 'outdent'
  | 'duplicate'
  | 'delete'
  | 'wrap_in_container'
  | 'extract_component';

export interface BuilderOperationAvailability {
  op: BuilderOutlineOp;
  enabled: boolean;
  disabledReason: string | null;
}

export interface DeleteImpactReport {
  nodeId: string;
  nodeTitle: string;
  childIds: string[];
  edgeIds: string[];
  referencingComponents: string[];
  warnings: string[];
  hasWarnings: boolean;
}

export interface EditorDraftDocument {
  draftId: string;
  pluginId: string;
  displayName: string;
  description: string;
  version: string;
  tier?: number;
  targetSlots: string[];
  requestedCapabilities: string[];
  manifestExtraCapabilities?: string[];
  document: PluginDocument;
  components?: BuilderComponentDef[];
  updatedAtEpochMs: number;
  contextVersion?: string;
  originType?: string;
  trustLabel?: string;
}

export type PluginPaletteCategory = 'All' | 'Display' | 'Forms & Storage' | 'Logic' | 'Tier-2 Hubs';

export interface PluginPaletteItem {
  id: string;
  category: Exclude<PluginPaletteCategory, 'All'>;
  title: string;
  description: string;
  nodeType: PluginNodeTypeId;
  defaultTitle: string;
  defaultBody: string;
  defaultActionLabel?: string;
  capabilityRequired?: PluginCapabilityId | null;
  defaultCollection?: string | null;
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
  paletteCategory: PluginPaletteCategory;
  undoStack: EditorDraftDocument[];
  redoStack: EditorDraftDocument[];
  issues: PluginValidationIssue[];
  lastActionNotice?: string | null;
}

export interface EditorMutationResult {
  accepted: boolean;
  session: PluginEditorSession;
  rejectionReason: string | null;
  noticeMessage: string | null;
}

export interface EditorRecoverySnapshot {
  draft: EditorDraftDocument;
  selectedNodeId: string | null;
  mode: EditorCanvasMode;
  savedAtEpochMs: number;
}

export interface DraftHistoryCheckpoint {
  checkpointId: string;
  draftId: string;
  pluginId: string;
  reason: string;
  summary: string;
  savedAtEpochMs: number;
  draft: EditorDraftDocument;
}

export interface PluginSimulationReport {
  preset: PluginSimulationPresetId;
  presetLabel: string;
  renderResult: PluginRenderResult;
  simulatedActionStatus: string;
  simulatedActionMessage: string;
  validationIssues: PluginValidationIssue[];
}

const UNSAFE_TEXT_PATTERNS: readonly RegExp[] = [
  /<script\b/i,
  /<\/script>/i,
  /javascript:/i,
  /vbscript:/i,
  /https?:\/\//i,
  /wss?:\/\//i,
  /ftp:\/\//i,
  /file:\/\//i,
  /content:\/\//i,
];

const CONTROL_OR_FORMAT_CP_RE = /^[\p{Cc}\p{Cf}]$/u;

export function sanitizeUserText(
  raw: string,
  maxCodePoints: number = 2_000,
  preserveNewlines: boolean = true
): string {
  const nfc = raw.replace(/\r\n/g, '\n').replace(/\r/g, '\n').normalize('NFC');
  let out = '';
  let count = 0;
  for (const ch of nfc) {
    if (count >= maxCodePoints) break;
    const cp = ch.codePointAt(0) ?? 0;
    if (cp === 0 || cp === 0x09) continue;
    if (cp === 0x0a) {
      if (preserveNewlines) {
        out += ch;
        count++;
      }
      continue;
    }
    if (CONTROL_OR_FORMAT_CP_RE.test(ch)) continue;
    out += ch;
    count++;
  }
  return out.trim();
}

export function containsUnsafeMarkupOrUri(raw: string): boolean {
  const nfc = raw.normalize('NFC');
  if (UNSAFE_TEXT_PATTERNS.some((re) => re.test(nfc))) return true;
  for (const ch of nfc) {
    const cp = ch.codePointAt(0) ?? 0;
    if (cp === 0) return true;
    if (cp !== 0x0a && cp !== 0x09 && CONTROL_OR_FORMAT_CP_RE.test(ch)) {
      return true;
    }
  }
  return false;
}

export function escapeFormulaPrefix(cell: string): string {
  const trimmed = cell.trimStart();
  if (
    trimmed.startsWith('=') ||
    trimmed.startsWith('+') ||
    trimmed.startsWith('-') ||
    trimmed.startsWith('@') ||
    cell.startsWith('\t') ||
    cell.startsWith('\r')
  ) {
    return `'${cell}`;
  }
  return cell;
}

export function sanitizeForExportCsv(records: PluginRecordItem[]): string {
  const lines = ['id,pluginId,schemaVersion,createdAt,summary'];
  for (const rec of records) {
    const cols = [
      rec.id,
      rec.pluginId,
      String(rec.schemaVersion),
      rec.createdAt,
      rec.summary,
    ].map((cell) => {
      const safe = escapeFormulaPrefix(sanitizeUserText(cell, 2_000, false)).replace(/"/g, '""');
      return `"${safe}"`;
    });
    lines.push(cols.join(','));
  }
  return lines.join('\n') + '\n';
}
