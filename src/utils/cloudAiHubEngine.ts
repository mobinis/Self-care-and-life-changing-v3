import type {
  AdvancedReminder,
  AppState,
  ConnectedGoal,
  RoadmapGoal,
  RoadmapStep,
} from '../types';
import {
  ALLOWED_PLUGIN_CAPABILITIES,
  APPROVED_PLUGIN_SLOTS,
  NODE_DEFAULT_CAPABILITIES,
  createHostCompatibilityProfile,
  isExplicitlyDeniedCapability,
  sanitizeUserText,
  type EditorDraftDocument,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginSimulationReport,
  type PluginValidationIssue,
  type PluginValidationReport,
  type PluginVariableDef,
} from '../plugins/pluginSchema';
import {
  compileDraftToEntries,
  compileDraftToManifestAndDoc,
  describePermissionInPlainEnglish,
  simulatePluginDraft,
  validateDraft,
} from '../plugins/pluginEditorEngine';
import { validatePluginEntries } from '../plugins/pluginValidator';
import type { IsolatedPluginStore } from '../plugins/pluginStorage';

export const CLOUD_AI_HUB_STORAGE_KEY = 'cairn_cloud_ai_hub_v1';
export const CLOUD_AI_HUB_SCHEMA_VERSION = 1;

export interface CloudAiStorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem?(key: string): void;
}

export type CloudProviderId = string;

export type CloudAdapterProtocol =
  | 'openai_compatible'
  | 'anthropic_messages'
  | 'google_gemini';

export interface CloudModelSpec {
  id: string;
  providerId: CloudProviderId;
  label: string;
  supportsToolCalls: boolean;
  supportsStructuredOutput: boolean;
  contextWindow: number;
  costHint: string;
  available: boolean;
  isCustom?: boolean;
}

export interface CustomCloudPlatformSpec {
  id: string;
  label: string;
  protocol: CloudAdapterProtocol;
  baseUrl: string;
  apiKeyEnvVar: string;
  defaultModelId: string;
  supportsToolCalls: boolean;
  supportsStructuredOutput: boolean;
  contextWindow: number;
}

export interface CustomCloudModelEntry {
  providerId: CloudProviderId;
  id: string;
  label: string;
  supportsToolCalls: boolean;
  supportsStructuredOutput: boolean;
  contextWindow: number;
  costHint?: string;
}

export interface HarnessTraceSummary {
  adapterProtocol: string;
  toolCallsMode: string;
  stepsExecuted: number;
  readOnlyChecks: Array<{ tool: string; ok: boolean; step: number }>;
  reasoningSummary?: string | null;
  latencyMs?: number;
}

export type PlatformAuthMode =
  | 'account_oauth_ready'
  | 'server_env_key'
  | 'local_no_auth'
  | 'self_hosted_bridge'
  | 'add_api_later';

export interface PlatformQuickTemplate {
  id: string;
  label: string;
  protocol: CloudAdapterProtocol;
  baseUrl: string;
  apiKeyEnvVar: string;
  defaultModelId: string;
  supportsToolCalls: boolean;
  authBadge: string;
}

export const PLATFORM_QUICK_TEMPLATES: readonly PlatformQuickTemplate[] = [
  {
    id: 'account_oauth_bridge',
    label: 'Account / OAuth CLI Bridge',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:8317/v1',
    apiKeyEnvVar: 'NONE',
    defaultModelId: 'gemini-2.5-pro',
    supportsToolCalls: true,
    authBadge: 'Account Sign-In Proxy · No API Key',
  },
  {
    id: 'ollama_local_direct',
    label: 'Ollama Local (No Key)',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:11434/v1',
    apiKeyEnvVar: 'NONE',
    defaultModelId: 'qwen3:8b',
    supportsToolCalls: true,
    authBadge: 'Local Compute · $0 · No Key',
  },
  {
    id: 'lm_studio_local',
    label: 'LM Studio Local',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:1234/v1',
    apiKeyEnvVar: 'NONE',
    defaultModelId: 'local-model',
    supportsToolCalls: true,
    authBadge: 'Local Compute · No Key',
  },
  {
    id: 'vllm_local',
    label: 'vLLM Local Server',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:8000/v1',
    apiKeyEnvVar: 'NONE',
    defaultModelId: 'Qwen/Qwen3-8B',
    supportsToolCalls: true,
    authBadge: 'Local Server · No Key',
  },
  {
    id: 'qwen_china',
    label: 'Qwen China Endpoint',
    protocol: 'openai_compatible',
    baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
    apiKeyEnvVar: 'QWEN_API_KEY',
    defaultModelId: 'qwen-max',
    supportsToolCalls: true,
    authBadge: 'Server Env Key (Add Anytime)',
  },
  {
    id: 'deepseek_custom',
    label: 'DeepSeek Reasoner R1',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.deepseek.com/v1',
    apiKeyEnvVar: 'DEEPSEEK_API_KEY',
    defaultModelId: 'deepseek-reasoner',
    supportsToolCalls: false,
    authBadge: 'Polyglot Harness + Server Key',
  },
  {
    id: 'fireworks_ai',
    label: 'Fireworks AI',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.fireworks.ai/inference/v1',
    apiKeyEnvVar: 'FIREWORKS_API_KEY',
    defaultModelId: 'accounts/fireworks/models/deepseek-v3',
    supportsToolCalls: true,
    authBadge: 'Server Env Key (Add Anytime)',
  },
];

export interface CloudProviderSpec {
  id: CloudProviderId;
  label: string;
  protocol?: CloudAdapterProtocol;
  baseUrl?: string;
  apiKeyEnvVar?: string;
  authModes?: PlatformAuthMode[];
  noApiKeyHint?: string;
  accountLabel: string;
  configured: boolean;
  status: 'ready' | 'not_configured' | 'unreachable' | 'error';
  statusDetail: string;
  isCustom?: boolean;
  models: CloudModelSpec[];
}

export interface CloudProvidersCatalog {
  checkedAtUtc: string;
  serverProxyActive: boolean;
  harnessVersion?: string;
  supportsCustomPlatforms?: boolean;
  supportsGoogleAccountIdentity?: boolean;
  supportsLocalNoKeyEndpoints?: boolean;
  supportsSelfHostedAccountBridge?: boolean;
  supportsAddApiLater?: boolean;
  providers: CloudProviderSpec[];
}

export interface CloudContextPolicy {
  includeTodaySummary: boolean;
  includeGoalsAndRoadmap: boolean;
  includeHabitsAndSkills: boolean;
  includeTimeBlocks: boolean;
  includeSelectedJournalSnippet: boolean;
  customRedactions: string[];
  excludedItemIds: string[];
}

export interface ContextDiffEntry {
  id: string;
  section: string;
  status: 'included' | 'excluded_by_default' | 'redacted' | 'user_removed';
  summary: string;
  outgoingPreview: string;
  redactedMatches: number;
}

export interface PreflightContextBundle {
  outgoingText: string;
  byteSize: number;
  entries: ContextDiffEntry[];
  excludedDefaults: string[];
  totalRedactedCount: number;
}

export interface CloudChatMessage {
  id: string;
  role: 'user' | 'assistant' | 'system';
  text: string;
  timestamp: number;
  providerId?: CloudProviderId;
  modelId?: string;
  errorCode?: string | null;
  retryable?: boolean;
  proposalIds?: string[];
  harnessTrace?: HarnessTraceSummary;
}

export type AllowlistedToolName =
  | 'propose_goal_or_roadmap_adjustment'
  | 'propose_reminder_schedule'
  | 'propose_journal_selection_rewrite'
  | 'propose_declarative_plugin_draft';

export interface GoalAdjustmentPreview {
  targetKind: 'goal' | 'roadmap_goal' | 'roadmap_step';
  operation: 'add' | 'update';
  targetId: string | null;
  parentGoalId: string | null;
  beforeTitle: string | null;
  afterTitle: string;
  description: string;
  priority: string;
  status: string;
  targetDate: string | null;
  rationale: string;
}

export interface ReminderSchedulePreview {
  title: string;
  dateYmd: string;
  timeHm: string;
  timezone: string;
  scheduledTimeMs: number;
  scheduledIso: string;
  deliveryMode: 'normal' | 'hard';
  notes: string;
}

export interface JournalSelectionDiffLine {
  kind: 'same' | 'removed' | 'added';
  text: string;
}

export interface JournalRewritePreview {
  entryId: string | null;
  selectionStart: number;
  selectionEnd: number;
  originalSelection: string;
  rewrittenSelection: string;
  mergedFullBody: string;
  diffLines: JournalSelectionDiffLine[];
  rationale: string;
  providerLabel: string;
}

export interface PluginDraftPreview {
  draft: EditorDraftDocument;
  requestedCapabilities: Array<{ id: string; plainDescription: string }>;
  draftIssues: PluginValidationIssue[];
  packageReport: PluginValidationReport;
  simulations: PluginSimulationReport[];
  safeToApprove: boolean;
}

export interface GoalRoadmapUndoSnapshot {
  id: string;
  createdAt: number;
  label: string;
  connectedGoals: ConnectedGoal[];
  roadmapGoals: RoadmapGoal[];
  roadmapSteps: RoadmapStep[];
}

export interface AgentToolProposal {
  id: string;
  toolName: AllowlistedToolName;
  status: 'pending_approval' | 'approved_applied' | 'rejected' | 'failed' | 'undone';
  createdAt: number;
  validationErrors: string[];
  rawArgs: Record<string, unknown>;
  goalPreview?: GoalAdjustmentPreview;
  reminderPreview?: ReminderSchedulePreview;
  journalRewritePreview?: JournalRewritePreview;
  pluginPreview?: PluginDraftPreview;
  resultMessage?: string | null;
  undoSnapshotId?: string | null;
}

export interface CloudAiHubSessionState {
  schemaVersion: number;
  selectedProviderId: CloudProviderId;
  selectedModelId: string;
  contextPolicy: CloudContextPolicy;
  messages: CloudChatMessage[];
  proposals: AgentToolProposal[];
  draftPrompt: string;
  inFlightRequestId: string | null;
  undoStack: GoalRoadmapUndoSnapshot[];
  customPlatforms: CustomCloudPlatformSpec[];
  customModels: CustomCloudModelEntry[];
  lastError: {
    code: string;
    message: string;
    retryable: boolean;
    failedPrompt: string | null;
  } | null;
}

export const ALWAYS_EXCLUDED_CONTEXT_ITEMS: readonly string[] = [
  'API keys, OAuth tokens, and server secrets',
  'App lock PIN hash and backup passphrases',
  'Raw JSON / encrypted .scb backup payloads',
  'Full IndexedDB / Room database dumps',
  'Full private Journal archive (only explicit user-selected excerpt if opted in)',
  'Private urge-surfing and raw check-in notes',
];

const SECRET_SCRUB_PATTERNS: readonly RegExp[] = [
  /AIza[0-9A-Za-z\-_]{16,}/g,
  /sk-[A-Za-z0-9\-_]{12,}/g,
  /ghp_[A-Za-z0-9]{12,}/g,
  /Bearer\s+[A-Za-z0-9._\-]{10,}/gi,
  /\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b/g,
];

function getStorage(override?: CloudAiStorageLike): CloudAiStorageLike | null {
  if (override) return override;
  if (typeof window !== 'undefined' && window.localStorage) {
    return window.localStorage;
  }
  return null;
}

export function createDefaultContextPolicy(): CloudContextPolicy {
  return {
    includeTodaySummary: true,
    includeGoalsAndRoadmap: false,
    includeHabitsAndSkills: false,
    includeTimeBlocks: false,
    includeSelectedJournalSnippet: false,
    customRedactions: [],
    excludedItemIds: [],
  };
}

export function createDefaultCloudAiSession(): CloudAiHubSessionState {
  return {
    schemaVersion: CLOUD_AI_HUB_SCHEMA_VERSION,
    selectedProviderId: 'google_gemini',
    selectedModelId: 'gemini-4-hydrogen',
    contextPolicy: createDefaultContextPolicy(),
    messages: [],
    proposals: [],
    draftPrompt: '',
    inFlightRequestId: null,
    undoStack: [],
    customPlatforms: [],
    customModels: [],
    lastError: null,
  };
}

export function loadCloudAiSession(storageOverride?: CloudAiStorageLike): CloudAiHubSessionState {
  const storage = getStorage(storageOverride);
  if (!storage) return createDefaultCloudAiSession();
  try {
    const raw = storage.getItem(CLOUD_AI_HUB_STORAGE_KEY);
    if (!raw) return createDefaultCloudAiSession();
    const parsed = JSON.parse(raw) as Partial<CloudAiHubSessionState>;
    const defaults = createDefaultCloudAiSession();
    return {
      schemaVersion: CLOUD_AI_HUB_SCHEMA_VERSION,
      selectedProviderId: (parsed.selectedProviderId as CloudProviderId) || defaults.selectedProviderId,
      selectedModelId:
        typeof parsed.selectedModelId === 'string' && parsed.selectedModelId
          ? parsed.selectedModelId
          : defaults.selectedModelId,
      contextPolicy: {
        ...defaults.contextPolicy,
        ...(parsed.contextPolicy || {}),
        customRedactions: Array.isArray(parsed.contextPolicy?.customRedactions)
          ? parsed.contextPolicy.customRedactions.map(String).slice(0, 20)
          : [],
        excludedItemIds: Array.isArray(parsed.contextPolicy?.excludedItemIds)
          ? parsed.contextPolicy.excludedItemIds.map(String).slice(0, 64)
          : [],
      },
      messages: Array.isArray(parsed.messages) ? parsed.messages.slice(-40) : [],
      proposals: Array.isArray(parsed.proposals) ? parsed.proposals.slice(-24) : [],
      draftPrompt: typeof parsed.draftPrompt === 'string' ? parsed.draftPrompt : '',
      inFlightRequestId: null,
      undoStack: Array.isArray(parsed.undoStack) ? parsed.undoStack.slice(-10) : [],
      customPlatforms: Array.isArray(parsed.customPlatforms) ? parsed.customPlatforms.slice(0, 16) : [],
      customModels: Array.isArray(parsed.customModels) ? parsed.customModels.slice(0, 48) : [],
      lastError: null,
    };
  } catch {
    return createDefaultCloudAiSession();
  }
}

function isPrivateOrReservedHostname(rawHost: string): boolean {
  const host = String(rawHost || '').trim().toLowerCase().replace(/^\[|\]$/g, '');
  if (!host) return true;
  if (
    host === 'localhost' ||
    host.endsWith('.localhost') ||
    host.endsWith('.local') ||
    host.endsWith('.internal') ||
    host === 'metadata.google.internal' ||
    host === '0.0.0.0' ||
    host === '::' ||
    host === '::1'
  ) {
    return true;
  }
  const normalizedIpv4 = host.startsWith('::ffff:') ? host.slice(7) : host;
  const ipv4Match = /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/.exec(normalizedIpv4);
  if (ipv4Match) {
    const a = Number(ipv4Match[1]);
    const b = Number(ipv4Match[2]);
    if (a === 10 || a === 127 || a === 0) return true;
    if (a === 169 && b === 254) return true;
    if (a === 192 && b === 168) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
    return false;
  }
  if (host.includes(':')) {
    if (host.startsWith('fe80:') || host.startsWith('fc') || host.startsWith('fd')) {
      return true;
    }
  }
  return false;
}

export function isSafeCustomPlatformBaseUrl(rawUrl: string): boolean {
  if (!rawUrl || typeof rawUrl !== 'string') return false;
  try {
    const parsed = new URL(rawUrl.trim());
    if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') return false;
    if (parsed.username || parsed.password) return false;
    const host = parsed.hostname.toLowerCase();
    if (parsed.protocol === 'http:') {
      return host === 'localhost' || host === '127.0.0.1' || host === '10.0.2.2' || host === '::1' || host === '[::1]';
    }
    return !isPrivateOrReservedHostname(host);
  } catch {
    return false;
  }
}

export function createFallbackProvidersCatalog(): CloudProvidersCatalog {
  return {
    checkedAtUtc: '',
    serverProxyActive: true,
    harnessVersion: '2.0.0-polyglot-react',
    supportsCustomPlatforms: true,
    supportsGoogleAccountIdentity: true,
    supportsLocalNoKeyEndpoints: true,
    supportsSelfHostedAccountBridge: true,
    supportsAddApiLater: true,
    providers: [
      {
        id: 'google_gemini',
        label: 'Google Gemini (Server Proxy)',
        protocol: 'google_gemini',
        baseUrl: 'https://generativelanguage.googleapis.com',
        apiKeyEnvVar: 'GEMINI_API_KEY',
        authModes: ['account_oauth_ready', 'server_env_key', 'self_hosted_bridge', 'add_api_later'],
        noApiKeyHint:
          'Google account login works without an API key. Add GEMINI_API_KEY later on server or register a local Account/OAuth bridge (http://127.0.0.1:8317/v1, NONE).',
        accountLabel: 'Checking server status...',
        configured: false,
        status: 'not_configured',
        statusDetail: 'Querying server /api/ai/providers...',
        models: [
          {
            id: 'gemini-4-hydrogen',
            providerId: 'google_gemini',
            label: 'Gemini 4 Hydrogen',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 1000000,
            costHint: 'Standard metered server key',
            available: false,
          },
          {
            id: 'gemini-4-neon',
            providerId: 'google_gemini',
            label: 'Gemini 4 Neon',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 1000000,
            costHint: 'Deep reasoning & tools',
            available: false,
          },
          {
            id: 'gemini-3.5-flash-lite',
            providerId: 'google_gemini',
            label: 'Gemini 3.5 Flash Lite',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 1000000,
            costHint: 'Low-latency lightweight tier',
            available: false,
          },
          {
            id: 'gemini-2.5-flash',
            providerId: 'google_gemini',
            label: 'Gemini 2.5 Flash (Legacy)',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 1000000,
            costHint: 'Legacy Gemini 2.5',
            available: false,
          },
        ],
      },
      {
        id: 'qwen_dashscope',
        label: 'Alibaba Qwen / DashScope',
        protocol: 'openai_compatible',
        baseUrl: 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1',
        apiKeyEnvVar: 'QWEN_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'QWEN_API_KEY or DASHSCOPE_API_KEY on server',
        models: [
          {
            id: 'qwen3-235b-a22b',
            providerId: 'qwen_dashscope',
            label: 'Qwen 3 235B A22B',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 131072,
            costHint: 'Flagship MoE + tools',
            available: false,
          },
          {
            id: 'qwen-max',
            providerId: 'qwen_dashscope',
            label: 'Qwen Max',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'DashScope Max tier',
            available: false,
          },
        ],
      },
      {
        id: 'deepseek',
        label: 'DeepSeek AI',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.deepseek.com/v1',
        apiKeyEnvVar: 'DEEPSEEK_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'DEEPSEEK_API_KEY on server',
        models: [
          {
            id: 'deepseek-chat',
            providerId: 'deepseek',
            label: 'DeepSeek Chat (V3)',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'Native tool calling V3',
            available: false,
          },
          {
            id: 'deepseek-reasoner',
            providerId: 'deepseek',
            label: 'DeepSeek Reasoner (R1 · Harness)',
            supportsToolCalls: false,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'R1 + Polyglot tool harness',
            available: false,
          },
        ],
      },
      {
        id: 'openai',
        label: 'OpenAI (ChatGPT / GPT)',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.openai.com/v1',
        apiKeyEnvVar: 'OPENAI_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'OPENAI_API_KEY on server',
        models: [
          {
            id: 'gpt-4.1',
            providerId: 'openai',
            label: 'GPT-4.1',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 1000000,
            costHint: 'Latest OpenAI flagship',
            available: false,
          },
          {
            id: 'gpt-4o',
            providerId: 'openai',
            label: 'GPT-4o',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'Omni balanced tier',
            available: false,
          },
          {
            id: 'gpt-4o-mini',
            providerId: 'openai',
            label: 'GPT-4o mini',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'Low-cost OpenAI tier',
            available: false,
          },
        ],
      },
      {
        id: 'anthropic',
        label: 'Anthropic Claude',
        protocol: 'anthropic_messages',
        baseUrl: 'https://api.anthropic.com/v1',
        apiKeyEnvVar: 'ANTHROPIC_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'ANTHROPIC_API_KEY on server',
        models: [
          {
            id: 'claude-sonnet-4-20250514',
            providerId: 'anthropic',
            label: 'Claude Sonnet 4',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 200000,
            costHint: 'Claude 4 tool-use',
            available: false,
          },
          {
            id: 'claude-3-7-sonnet-latest',
            providerId: 'anthropic',
            label: 'Claude 3.7 Sonnet',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 200000,
            costHint: 'Hybrid reasoning',
            available: false,
          },
        ],
      },
      {
        id: 'openrouter',
        label: 'OpenRouter (All Newer & Older Models)',
        protocol: 'openai_compatible',
        baseUrl: 'https://openrouter.ai/api/v1',
        apiKeyEnvVar: 'OPENROUTER_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'OPENROUTER_API_KEY on server',
        models: [
          {
            id: 'qwen/qwen3-235b-a22b',
            providerId: 'openrouter',
            label: 'Qwen 3 235B (via OpenRouter)',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 131072,
            costHint: 'OpenRouter pay-as-you-go',
            available: false,
          },
          {
            id: 'deepseek/deepseek-r1',
            providerId: 'openrouter',
            label: 'DeepSeek R1 (via OpenRouter)',
            supportsToolCalls: false,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'R1 + Polyglot harness',
            available: false,
          },
        ],
      },
      {
        id: 'xai_grok',
        label: 'xAI Grok',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.x.ai/v1',
        apiKeyEnvVar: 'XAI_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'XAI_API_KEY on server',
        models: [
          {
            id: 'grok-3',
            providerId: 'xai_grok',
            label: 'Grok 3',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 131072,
            costHint: 'xAI flagship',
            available: false,
          },
        ],
      },
      {
        id: 'mistral',
        label: 'Mistral AI',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.mistral.ai/v1',
        apiKeyEnvVar: 'MISTRAL_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'MISTRAL_API_KEY on server',
        models: [
          {
            id: 'mistral-large-latest',
            providerId: 'mistral',
            label: 'Mistral Large',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'Mistral flagship',
            available: false,
          },
        ],
      },
      {
        id: 'groq',
        label: 'Groq LPU Inference',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.groq.com/openai/v1',
        apiKeyEnvVar: 'GROQ_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'GROQ_API_KEY on server',
        models: [
          {
            id: 'llama-3.3-70b-versatile',
            providerId: 'groq',
            label: 'Llama 3.3 70B (Groq)',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 128000,
            costHint: 'Ultra-fast LPU',
            available: false,
          },
        ],
      },
      {
        id: 'together_ai',
        label: 'Together AI',
        protocol: 'openai_compatible',
        baseUrl: 'https://api.together.xyz/v1',
        apiKeyEnvVar: 'TOGETHER_API_KEY',
        authModes: ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
        accountLabel: 'Not configured on server',
        configured: false,
        status: 'not_configured',
        statusDetail: 'TOGETHER_API_KEY on server',
        models: [
          {
            id: 'Qwen/Qwen2.5-72B-Instruct-Turbo',
            providerId: 'together_ai',
            label: 'Qwen 2.5 72B Turbo',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 131072,
            costHint: 'Together Turbo',
            available: false,
          },
        ],
      },
      {
        id: 'ollama_local',
        label: 'Ollama / Local Host Model (No Key)',
        protocol: 'openai_compatible',
        baseUrl: 'http://127.0.0.1:11434/v1',
        apiKeyEnvVar: 'NONE',
        authModes: ['local_no_auth', 'add_api_later'],
        noApiKeyHint: 'No API key required for local compute.',
        accountLabel: 'Local host compute',
        configured: false,
        status: 'not_configured',
        statusDetail: 'Not configured (OLLAMA_BASE_URL unset on server)',
        models: [
          {
            id: 'qwen3:8b',
            providerId: 'ollama_local',
            label: 'Qwen 3 8B (Ollama)',
            supportsToolCalls: true,
            supportsStructuredOutput: true,
            contextWindow: 32768,
            costHint: 'Local host compute ($0 cloud)',
            available: false,
          },
          {
            id: 'deepseek-r1:8b',
            providerId: 'ollama_local',
            label: 'DeepSeek R1 8B (Ollama · Harness)',
            supportsToolCalls: false,
            supportsStructuredOutput: true,
            contextWindow: 32768,
            costHint: 'Local R1 + Polyglot harness',
            available: false,
          },
          {
            id: 'llama3.2:latest',
            providerId: 'ollama_local',
            label: 'Llama 3.2 (Local)',
            supportsToolCalls: false,
            supportsStructuredOutput: true,
            contextWindow: 32768,
            costHint: 'Local host compute ($0 cloud)',
            available: false,
          },
        ],
      },
    ],
  };
}

export function isSafeEnvVarName(rawName: string): boolean {
  const clean = String(rawName || '').trim();
  if (!clean || clean === 'NONE') return true;
  if (
    clean.startsWith('sk-') ||
    clean.startsWith('AIza') ||
    clean.startsWith('ghp_') ||
    clean.length > 64
  ) {
    return false;
  }
  return /^[A-Z][A-Z0-9_]{1,63}$/.test(clean);
}

export function buildCustomPlatformSpec(input: {
  label: string;
  protocol: CloudAdapterProtocol;
  baseUrl: string;
  apiKeyEnvVar: string;
  defaultModelId: string;
  supportsToolCalls?: boolean;
  supportsStructuredOutput?: boolean;
  contextWindow?: number;
}): { ok: true; platform: CustomCloudPlatformSpec } | { ok: false; error: string } {
  const label = sanitizeUserText(input.label, 64, false);
  const baseUrl = String(input.baseUrl || '').trim().replace(/\/+$/, '');
  const apiKeyEnvVar = String(input.apiKeyEnvVar || 'NONE').trim() || 'NONE';
  const defaultModelId = sanitizeUserText(input.defaultModelId, 96, false);

  if (!label) return { ok: false, error: 'Platform display name is required.' };
  if (!isSafeCustomPlatformBaseUrl(baseUrl)) {
    return {
      ok: false,
      error: 'Base URL must be https:// (public host) or http://localhost / 127.0.0.1 / 10.0.2.2.',
    };
  }
  if (!isSafeEnvVarName(apiKeyEnvVar)) {
    return {
      ok: false,
      error: 'Provide only a server environment variable name (e.g. QWEN_API_KEY or NONE for local), never a raw API key.',
    };
  }
  if (!defaultModelId) return { ok: false, error: 'Initial model ID is required.' };

  const slug = label
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 28);
  const id = `custom_${slug || 'platform'}_${Math.abs(baseUrl.length * 31 + label.length)}`;
  const ctx = Math.max(2048, Math.min(4_000_000, Number(input.contextWindow) || 128000));

  return {
    ok: true,
    platform: {
      id,
      label,
      protocol: input.protocol,
      baseUrl,
      apiKeyEnvVar,
      defaultModelId,
      supportsToolCalls: input.supportsToolCalls !== false,
      supportsStructuredOutput: input.supportsStructuredOutput !== false,
      contextWindow: ctx,
    },
  };
}

export function mergeCatalogWithCustomRegistry(
  baseCatalog: CloudProvidersCatalog,
  customPlatforms: CustomCloudPlatformSpec[],
  customModels: CustomCloudModelEntry[]
): CloudProvidersCatalog {
  const providersMap = new Map<string, CloudProviderSpec>();
  for (const prov of baseCatalog.providers) {
    providersMap.set(prov.id, {
      ...prov,
      models: [...prov.models],
    });
  }

  for (const cp of customPlatforms) {
    const isLocal = cp.baseUrl.startsWith('http://') || cp.apiKeyEnvVar === 'NONE';
    providersMap.set(cp.id, {
      id: cp.id,
      label: cp.label,
      protocol: cp.protocol,
      baseUrl: cp.baseUrl,
      apiKeyEnvVar: cp.apiKeyEnvVar,
      authModes: isLocal
        ? ['local_no_auth', 'self_hosted_bridge']
        : ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
      noApiKeyHint: isLocal
        ? 'No API key required (connects to local server or self-hosted OAuth CLI bridge).'
        : `Add ${cp.apiKeyEnvVar} later in host server secrets, or switch to a local NONE bridge.`,
      accountLabel:
        cp.apiKeyEnvVar && cp.apiKeyEnvVar !== 'NONE'
          ? `Server secret ref (${cp.apiKeyEnvVar})`
          : 'Local / Account Bridge (No Key)',
      configured: true,
      status: 'ready',
      statusDetail: isLocal
        ? `Custom ${cp.protocol} host ready (${cp.baseUrl})`
        : `Custom ${cp.protocol} host proxied via server env ${cp.apiKeyEnvVar}`,
      isCustom: true,
      models: [
        {
          id: cp.defaultModelId,
          providerId: cp.id,
          label: cp.defaultModelId,
          supportsToolCalls: cp.supportsToolCalls,
          supportsStructuredOutput: cp.supportsStructuredOutput,
          contextWindow: cp.contextWindow,
          costHint: cp.supportsToolCalls ? 'Native tool calls' : 'Polyglot tool harness',
          available: true,
          isCustom: true,
        },
      ],
    });
  }

  for (const cm of customModels) {
    const target = providersMap.get(cm.providerId);
    if (!target) continue;
    if (target.models.some((m) => m.id === cm.id)) continue;
    target.models.push({
      id: cm.id,
      providerId: cm.providerId,
      label: cm.label || cm.id,
      supportsToolCalls: cm.supportsToolCalls,
      supportsStructuredOutput: cm.supportsStructuredOutput,
      contextWindow: cm.contextWindow || 128000,
      costHint: cm.costHint || (cm.supportsToolCalls ? 'User-added model' : 'Legacy · Polyglot harness'),
      available: target.configured,
      isCustom: true,
    });
  }

  return {
    ...baseCatalog,
    supportsGoogleAccountIdentity: baseCatalog.supportsGoogleAccountIdentity ?? true,
    supportsLocalNoKeyEndpoints: baseCatalog.supportsLocalNoKeyEndpoints ?? true,
    supportsSelfHostedAccountBridge: baseCatalog.supportsSelfHostedAccountBridge ?? true,
    supportsAddApiLater: baseCatalog.supportsAddApiLater ?? true,
    providers: Array.from(providersMap.values()),
  };
}

export interface PlatformAuthGuidance {
  providerId: string;
  headline: string;
  detail: string;
  supportsNoKeyLocalOrBridge: boolean;
  supportsAddApiLater: boolean;
  supportsGoogleIdentity: boolean;
}

export function getPlatformAuthGuidance(
  provider: Pick<CloudProviderSpec, 'id' | 'label' | 'apiKeyEnvVar' | 'configured' | 'authModes' | 'noApiKeyHint'>
): PlatformAuthGuidance {
  const envName = provider.apiKeyEnvVar && provider.apiKeyEnvVar !== 'NONE'
    ? provider.apiKeyEnvVar
    : null;
  const supportsNoKeyLocalOrBridge =
    !envName ||
    Boolean(provider.authModes?.some((m) => m === 'local_no_auth' || m === 'self_hosted_bridge'));
  const supportsGoogleIdentity =
    provider.id === 'google_gemini' ||
    Boolean(provider.authModes?.includes('account_oauth_ready'));

  if (provider.configured) {
    return {
      providerId: provider.id,
      headline: envName ? `Ready via server env (${envName})` : 'Ready (No API key needed)',
      detail:
        provider.noApiKeyHint ||
        (envName
          ? `Server proxy reads ${envName} from host secrets. Your device stays key-free.`
          : 'Connects directly to your local or account-backed endpoint without an API key.'),
      supportsNoKeyLocalOrBridge,
      supportsAddApiLater: Boolean(envName),
      supportsGoogleIdentity,
    };
  }

  return {
    providerId: provider.id,
    headline: 'No API key required to browse, use Google Sign-In, or run Offline / Local bridges',
    detail:
      provider.noApiKeyHint ||
      (envName
        ? `Add ${envName} later on your host server, or register a local Ollama / Account OAuth CLI bridge (apiKeyEnvVar = NONE).`
        : 'Configure OLLAMA_BASE_URL on server or register a local endpoint with apiKeyEnvVar = NONE.'),
    supportsNoKeyLocalOrBridge,
    supportsAddApiLater: Boolean(envName),
    supportsGoogleIdentity,
  };
}

export function saveCloudAiSession(
  session: CloudAiHubSessionState,
  storageOverride?: CloudAiStorageLike
): boolean {
  const storage = getStorage(storageOverride);
  if (!storage) return false;
  try {
    const toPersist: CloudAiHubSessionState = {
      ...session,
      schemaVersion: CLOUD_AI_HUB_SCHEMA_VERSION,
      inFlightRequestId: null,
      messages: session.messages.slice(-40),
      // Strip heavy simulation node arrays before persisting if needed, keep clean summary
      proposals: session.proposals.slice(-20),
      undoStack: session.undoStack.slice(-10),
    };
    storage.setItem(CLOUD_AI_HUB_STORAGE_KEY, JSON.stringify(toPersist));
    return true;
  } catch {
    return false;
  }
}

export function redactSensitiveText(
  rawText: string,
  customTerms: string[] = []
): { redactedText: string; count: number } {
  let out = String(rawText || '');
  let count = 0;

  for (const rx of SECRET_SCRUB_PATTERNS) {
    const fresh = new RegExp(rx.source, rx.flags);
    out = out.replace(fresh, () => {
      count += 1;
      return '[REDACTED]';
    });
  }

  for (const term of customTerms) {
    const cleaned = term.trim();
    if (cleaned.length < 2) continue;
    const escaped = cleaned.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const termRx = new RegExp(escaped, 'gi');
    out = out.replace(termRx, () => {
      count += 1;
      return '[REDACTED]';
    });
  }

  return { redactedText: out, count };
}

export function buildPreflightContextDiff(
  state: Partial<AppState>,
  policy: CloudContextPolicy,
  selectedJournalExcerpt: string = ''
): PreflightContextBundle {
  const excludedSet = new Set(policy.excludedItemIds || []);
  const entries: ContextDiffEntry[] = [];
  const outgoingChunks: string[] = [];
  let totalRedactedCount = 0;

  const pushIncludedSection = (id: string, section: string, rawLines: string[]) => {
    if (excludedSet.has(id)) {
      entries.push({
        id,
        section,
        status: 'user_removed',
        summary: 'Removed from pre-flight bundle by user',
        outgoingPreview: '',
        redactedMatches: 0,
      });
      return;
    }
    const rawText = rawLines.join('\n');
    const { redactedText, count } = redactSensitiveText(rawText, policy.customRedactions);
    totalRedactedCount += count;
    entries.push({
      id,
      section,
      status: count > 0 ? 'redacted' : 'included',
      summary: `${rawLines.length} line(s)${count > 0 ? ` · ${count} redacted` : ''}`,
      outgoingPreview: redactedText,
      redactedMatches: count,
    });
    outgoingChunks.push(`[${section}]\n${redactedText}`);
  };

  if (policy.includeTodaySummary) {
    const totalXp = (state.ev || []).reduce((sum, ev) => sum + (ev.x || 0), 0);
    const coins = state.coins ?? 0;
    const streak = state.dailyThreeStreak?.cur ?? 0;
    const mode = state.lowEnergyMode ? 'Low-Energy / MVD' : 'Standard';
    pushIncludedSection('today_summary', 'Today Aggregate Summary', [
      `Total XP: ${totalXp}, Coins: ${coins}, Daily Three Streak: ${streak} day(s), Energy Mode: ${mode}`,
    ]);
  } else {
    entries.push({
      id: 'today_summary',
      section: 'Today Aggregate Summary',
      status: 'user_removed',
      summary: 'Excluded by context toggle',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  if (policy.includeGoalsAndRoadmap) {
    const cGoals = (state.connectedGoals || [])
      .filter((g) => g.status !== 'archived')
      .slice(0, 8)
      .map((g) => `- [Goal id=${g.id}] ${g.title} (${g.status}, ${g.progressPercent}%)`);
    const rGoals = (state.roadmapGoals || [])
      .filter((g) => g.status !== 'archived')
      .slice(0, 8)
      .map((g) => `- [Roadmap id=${g.id}] ${g.title} (${g.status})`);
    const lines = [...cGoals, ...rGoals];
    pushIncludedSection(
      'goals_roadmap',
      'Active Goals & Roadmap Titles',
      lines.length > 0 ? lines : ['No active goals recorded yet.']
    );
  } else {
    entries.push({
      id: 'goals_roadmap',
      section: 'Active Goals & Roadmap Titles',
      status: 'excluded_by_default',
      summary: 'Opt-in required (off by default)',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  if (policy.includeHabitsAndSkills) {
    const activeSkills = (state.nodes || [])
      .filter((n) => !n.isArchived)
      .slice(0, 12)
      .map((n) => `- [Skill/Habit id=${n.id}] ${n.n} (${n.nature}, importance=${n.importance})`);
    pushIncludedSection(
      'habits_skills',
      'Active Habits & Skills',
      activeSkills.length > 0 ? activeSkills : ['No active skills or habits recorded yet.']
    );
  } else {
    entries.push({
      id: 'habits_skills',
      section: 'Active Habits & Skills',
      status: 'excluded_by_default',
      summary: 'Opt-in required (off by default)',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  if (policy.includeTimeBlocks) {
    const blocks = (state.connectedTimeBlocks || [])
      .slice(-8)
      .map((b) => `- ${b.date} ${b.startTime}-${b.endTime}: ${b.title} (${b.outcome})`);
    pushIncludedSection(
      'timeblocks',
      'Time Blocks Overview',
      blocks.length > 0 ? blocks : ['No recent time blocks scheduled.']
    );
  } else {
    entries.push({
      id: 'timeblocks',
      section: 'Time Blocks Overview',
      status: 'excluded_by_default',
      summary: 'Opt-in required (off by default)',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  const cleanExcerpt = selectedJournalExcerpt.trim();
  if (policy.includeSelectedJournalSnippet && cleanExcerpt) {
    pushIncludedSection('journal_excerpt', 'Selected Journal Excerpt Only', [cleanExcerpt]);
  } else {
    entries.push({
      id: 'journal_excerpt',
      section: 'Journal Archive & Entries',
      status: 'excluded_by_default',
      summary: 'Private journal entries are excluded unless an explicit selected snippet is attached',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  for (const label of ALWAYS_EXCLUDED_CONTEXT_ITEMS) {
    entries.push({
      id: `locked_${label.toLowerCase().replace(/[^a-z0-9]+/g, '_')}`,
      section: label,
      status: 'excluded_by_default',
      summary: 'Always blocked from cloud AI context',
      outgoingPreview: '',
      redactedMatches: 0,
    });
  }

  const outgoingText = outgoingChunks.join('\n\n');
  const byteSize =
    typeof TextEncoder !== 'undefined'
      ? new TextEncoder().encode(outgoingText).byteLength
      : outgoingText.length;

  return {
    outgoingText,
    byteSize,
    entries,
    excludedDefaults: [...ALWAYS_EXCLUDED_CONTEXT_ITEMS],
    totalRedactedCount,
  };
}

export interface SwitchModelResult {
  switched: boolean;
  cancelledInFlight: boolean;
  blockedReason: string | null;
  session: CloudAiHubSessionState;
}

export function switchCloudChatTarget(
  session: CloudAiHubSessionState,
  nextProviderId: CloudProviderId,
  nextModelId: string,
  nextModelLabel: string,
  options: {
    inFlightHandling?: 'cancel_and_switch' | 'finish_first';
    nowMs?: number;
  } = {}
): SwitchModelResult {
  const mode = options.inFlightHandling ?? 'cancel_and_switch';
  if (
    session.selectedProviderId === nextProviderId &&
    session.selectedModelId === nextModelId
  ) {
    return { switched: false, cancelledInFlight: false, blockedReason: null, session };
  }

  const wasBusy = Boolean(session.inFlightRequestId);
  if (wasBusy && mode === 'finish_first') {
    return {
      switched: false,
      cancelledInFlight: false,
      blockedReason:
        'An active AI request is currently running. Wait for it to finish or cancel & switch.',
      session,
    };
  }

  const now = options.nowMs ?? Date.now();
  const notices: CloudChatMessage[] = [];
  if (wasBusy) {
    notices.push({
      id: `msg_sys_cancel_${now}`,
      role: 'system',
      text: 'Cancelled in-flight request cleanly before switching model.',
      timestamp: now,
    });
  }
  notices.push({
    id: `msg_sys_switch_${now + 1}`,
    role: 'system',
    text: `Switched active model to ${nextModelLabel} (${nextProviderId}). Visible conversation, approved context, drafts, and tool proposals remain intact. Hidden provider reasoning tokens are not transferred across providers.`,
    timestamp: now + 1,
  });

  return {
    switched: true,
    cancelledInFlight: wasBusy,
    blockedReason: null,
    session: {
      ...session,
      selectedProviderId: nextProviderId,
      selectedModelId: nextModelId,
      inFlightRequestId: null,
      messages: [...session.messages, ...notices],
    },
  };
}

export function validateGoalAdjustmentArgs(
  rawArgs: Record<string, unknown>,
  state: Partial<AppState>
): { valid: boolean; errors: string[]; preview?: GoalAdjustmentPreview } {
  const errors: string[] = [];
  const targetKindRaw = String(rawArgs.targetKind || 'goal').trim();
  const targetKind: GoalAdjustmentPreview['targetKind'] =
    targetKindRaw === 'roadmap_goal' || targetKindRaw === 'roadmap_step' || targetKindRaw === 'goal'
      ? targetKindRaw
      : 'goal';
  if (!['goal', 'roadmap_goal', 'roadmap_step'].includes(targetKindRaw)) {
    errors.push(`Unsupported targetKind '${targetKindRaw}'. Use goal, roadmap_goal, or roadmap_step.`);
  }

  const operationRaw = String(rawArgs.operation || 'add').trim();
  const operation: 'add' | 'update' = operationRaw === 'update' ? 'update' : 'add';
  if (!['add', 'update'].includes(operationRaw)) {
    errors.push(`Unsupported operation '${operationRaw}'. Use add or update.`);
  }

  const title = sanitizeUserText(String(rawArgs.title || ''), 140, false);
  if (!title) {
    errors.push('Goal or step title must not be empty.');
  }

  const targetId =
    typeof rawArgs.targetId === 'string' && rawArgs.targetId.trim()
      ? rawArgs.targetId.trim()
      : null;
  const parentGoalId =
    typeof rawArgs.parentGoalId === 'string' && rawArgs.parentGoalId.trim()
      ? rawArgs.parentGoalId.trim()
      : null;

  let beforeTitle: string | null = null;
  if (operation === 'update') {
    if (!targetId) {
      errors.push('targetId is required when updating an existing goal or roadmap step.');
    } else if (targetKind === 'goal') {
      const found = (state.connectedGoals || []).find((g) => g.id === targetId);
      if (!found) errors.push(`Connected goal '${targetId}' was not found.`);
      else beforeTitle = found.title;
    } else if (targetKind === 'roadmap_goal') {
      const found = (state.roadmapGoals || []).find((g) => g.id === targetId);
      if (!found) errors.push(`Roadmap goal '${targetId}' was not found.`);
      else beforeTitle = found.title;
    } else {
      const found = (state.roadmapSteps || []).find((s) => s.id === targetId);
      if (!found) errors.push(`Roadmap step '${targetId}' was not found.`);
      else beforeTitle = found.title;
    }
  }

  if (operation === 'add' && targetKind === 'roadmap_step') {
    const candidateGoal =
      (parentGoalId && (state.roadmapGoals || []).find((g) => g.id === parentGoalId)) ||
      (state.roadmapGoals || [])[0];
    if (!candidateGoal) {
      errors.push('Cannot add a roadmap step without an existing parent roadmap goal.');
    }
  }

  const targetDate =
    typeof rawArgs.targetDate === 'string' && rawArgs.targetDate.trim()
      ? rawArgs.targetDate.trim()
      : null;
  if (targetDate && !isValidYmdDate(targetDate)) {
    errors.push(`Invalid targetDate '${targetDate}'. Expected YYYY-MM-DD.`);
  }

  const description = sanitizeUserText(String(rawArgs.description || ''), 500, true);
  const rationale = sanitizeUserText(
    String(rawArgs.rationale || 'Proposed adjustment from Cloud AI Hub'),
    300,
    false
  );
  const priority = sanitizeUserText(String(rawArgs.priority || 'medium'), 24, false).toLowerCase();
  const status = sanitizeUserText(String(rawArgs.status || 'active'), 24, false).toLowerCase();

  return {
    valid: errors.length === 0,
    errors,
    preview: {
      targetKind,
      operation,
      targetId,
      parentGoalId,
      beforeTitle,
      afterTitle: title || '(untitled)',
      description,
      priority,
      status,
      targetDate,
      rationale,
    },
  };
}

export function applyGoalAdjustmentProposal(
  proposal: AgentToolProposal,
  state: AppState,
  nowMs: number = Date.now()
): {
  ok: boolean;
  error?: string;
  undoSnapshot?: GoalRoadmapUndoSnapshot;
  nextConnectedGoals?: ConnectedGoal[];
  nextRoadmapGoals?: RoadmapGoal[];
  nextRoadmapSteps?: RoadmapStep[];
} {
  if (proposal.validationErrors.length > 0 || !proposal.goalPreview) {
    return {
      ok: false,
      error: proposal.validationErrors[0] || 'Goal proposal has invalid arguments.',
    };
  }
  const p = proposal.goalPreview;
  const undoSnapshot: GoalRoadmapUndoSnapshot = {
    id: `undo_ai_${nowMs}`,
    createdAt: nowMs,
    label: `${p.operation === 'add' ? 'Added' : 'Updated'} ${p.targetKind.replace('_', ' ')}: ${p.afterTitle}`,
    connectedGoals: JSON.parse(JSON.stringify(state.connectedGoals || [])),
    roadmapGoals: JSON.parse(JSON.stringify(state.roadmapGoals || [])),
    roadmapSteps: JSON.parse(JSON.stringify(state.roadmapSteps || [])),
  };

  let nextConnectedGoals = [...(state.connectedGoals || [])];
  let nextRoadmapGoals = [...(state.roadmapGoals || [])];
  let nextRoadmapSteps = [...(state.roadmapSteps || [])];

  if (p.targetKind === 'goal') {
    const validPriority: ConnectedGoal['priority'] =
      p.priority === 'low' || p.priority === 'medium' || p.priority === 'high' || p.priority === 'critical'
        ? p.priority
        : 'medium';
    const validStatus: ConnectedGoal['status'] =
      p.status === 'active' ||
      p.status === 'in_progress' ||
      p.status === 'paused' ||
      p.status === 'completed' ||
      p.status === 'archived'
        ? p.status
        : 'active';

    if (p.operation === 'add') {
      const created: ConnectedGoal = {
        id: `cg_ai_${nowMs}`,
        title: p.afterTitle,
        description: p.description || p.rationale,
        priority: validPriority,
        status: validStatus,
        skillIds: [],
        taskIds: [],
        habitIds: [],
        milestones: [],
        targetDate: p.targetDate,
        progressPercent: 0,
        tags: ['ai-reviewed'],
        notes: `Approved in Cloud AI Hub (${new Date(nowMs).toISOString().slice(0, 10)})`,
        createdAt: nowMs,
        updatedAt: nowMs,
      };
      nextConnectedGoals = [created, ...nextConnectedGoals];
    } else if (p.targetId) {
      nextConnectedGoals = nextConnectedGoals.map((g) =>
        g.id === p.targetId
          ? {
              ...g,
              title: p.afterTitle,
              description: p.description || g.description,
              priority: validPriority,
              status: validStatus,
              targetDate: p.targetDate ?? g.targetDate,
              updatedAt: nowMs,
            }
          : g
      );
    }
  } else if (p.targetKind === 'roadmap_goal') {
    const validPriority: RoadmapGoal['priority'] =
      p.priority === 'low' || p.priority === 'medium' || p.priority === 'high' || p.priority === 'urgent'
        ? p.priority
        : p.priority === 'critical'
          ? 'urgent'
          : 'medium';
    const validStatus: RoadmapGoal['status'] =
      p.status === 'planned' ||
      p.status === 'in_progress' ||
      p.status === 'paused' ||
      p.status === 'completed' ||
      p.status === 'archived'
        ? p.status
        : 'in_progress';

    if (p.operation === 'add') {
      const created: RoadmapGoal = {
        id: `rg_ai_${nowMs}`,
        title: p.afterTitle,
        description: p.description || p.rationale,
        targetCompletionDate: p.targetDate,
        priority: validPriority,
        status: validStatus,
        tagIds: [],
        notes: p.rationale,
        createdAt: nowMs,
        updatedAt: nowMs,
      };
      nextRoadmapGoals = [created, ...nextRoadmapGoals];
    } else if (p.targetId) {
      nextRoadmapGoals = nextRoadmapGoals.map((g) =>
        g.id === p.targetId
          ? {
              ...g,
              title: p.afterTitle,
              description: p.description || g.description,
              priority: validPriority,
              status: validStatus,
              targetCompletionDate: p.targetDate ?? g.targetCompletionDate,
              updatedAt: nowMs,
            }
          : g
      );
    }
  } else {
    const resolvedParentGoalId = p.parentGoalId || nextRoadmapGoals[0]?.id || '';
    if (!resolvedParentGoalId && p.operation === 'add') {
      return { ok: false, error: 'Parent roadmap goal not found.' };
    }
    if (p.operation === 'add') {
      const stepCount = nextRoadmapSteps.filter((s) => s.goalId === resolvedParentGoalId).length;
      const created: RoadmapStep = {
        id: `rs_ai_${nowMs}`,
        goalId: resolvedParentGoalId,
        title: p.afterTitle,
        description: p.description,
        plannedDate: p.targetDate,
        tagIds: [],
        notes: p.rationale,
        isCompleted: false,
        order: stepCount,
        createdAt: nowMs,
        updatedAt: nowMs,
      };
      nextRoadmapSteps = [...nextRoadmapSteps, created];
    } else if (p.targetId) {
      nextRoadmapSteps = nextRoadmapSteps.map((s) =>
        s.id === p.targetId
          ? {
              ...s,
              title: p.afterTitle,
              description: p.description || s.description,
              plannedDate: p.targetDate ?? s.plannedDate,
              updatedAt: nowMs,
            }
          : s
      );
    }
  }

  return {
    ok: true,
    undoSnapshot,
    nextConnectedGoals,
    nextRoadmapGoals,
    nextRoadmapSteps,
  };
}

export function undoLastGoalRoadmapChange(
  session: CloudAiHubSessionState
): {
  restored: boolean;
  snapshot?: GoalRoadmapUndoSnapshot;
  session: CloudAiHubSessionState;
} {
  if (session.undoStack.length === 0) {
    return { restored: false, session };
  }
  const latest = session.undoStack[session.undoStack.length - 1];
  const nextProposals = session.proposals.map((prop) =>
    prop.undoSnapshotId === latest.id
      ? {
          ...prop,
          status: 'undone' as const,
          resultMessage: `Undone (${latest.label})`,
        }
      : prop
  );
  return {
    restored: true,
    snapshot: latest,
    session: {
      ...session,
      undoStack: session.undoStack.slice(0, -1),
      proposals: nextProposals,
    },
  };
}

export function isValidYmdDate(dateStr: string): boolean {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr.trim());
  if (!m) return false;
  const year = Number(m[1]);
  const month = Number(m[2]);
  const day = Number(m[3]);
  if (month < 1 || month > 12 || day < 1 || day > 31) return false;
  const dt = new Date(Date.UTC(year, month - 1, day));
  return (
    dt.getUTCFullYear() === year &&
    dt.getUTCMonth() === month - 1 &&
    dt.getUTCDate() === day
  );
}

export function isValidHmTime(timeStr: string): boolean {
  const m = /^(\d{2}):(\d{2})$/.exec(timeStr.trim());
  if (!m) return false;
  const hh = Number(m[1]);
  const mm = Number(m[2]);
  return hh >= 0 && hh <= 23 && mm >= 0 && mm <= 59;
}

export function isValidIanaTimezone(tz: string): boolean {
  if (!tz || !tz.trim()) return false;
  try {
    new Intl.DateTimeFormat('en-US', { timeZone: tz.trim() }).format(new Date());
    return true;
  } catch {
    return false;
  }
}

export function zonedDateTimeToEpochMs(dateYmd: string, timeHm: string, timezone: string): number {
  const [year, month, day] = dateYmd.split('-').map(Number);
  const [hour, minute] = timeHm.split(':').map(Number);
  const utcGuess = Date.UTC(year, month - 1, day, hour, minute, 0, 0);

  try {
    const dtf = new Intl.DateTimeFormat('en-CA', {
      timeZone: timezone,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    });
    const parts = dtf.formatToParts(new Date(utcGuess));
    const map: Record<string, number> = {};
    for (const p of parts) {
      if (p.type !== 'literal') map[p.type] = Number(p.value);
    }
    const observedHour = map.hour === 24 ? 0 : map.hour;
    const zonedAsUtc = Date.UTC(
      map.year,
      map.month - 1,
      map.day,
      observedHour,
      map.minute,
      map.second,
      0
    );
    const offsetMs = zonedAsUtc - utcGuess;
    return utcGuess - offsetMs;
  } catch {
    return utcGuess;
  }
}

export function validateReminderScheduleArgs(
  rawArgs: Record<string, unknown>,
  defaultTimezone: string = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'
): { valid: boolean; errors: string[]; preview?: ReminderSchedulePreview } {
  const errors: string[] = [];
  const title = sanitizeUserText(String(rawArgs.title || ''), 120, false);
  const dateYmd = String(rawArgs.dateYmd || '').trim();
  const timeHm = String(rawArgs.timeHm || '').trim();
  const timezone = String(rawArgs.timezone || defaultTimezone).trim();
  const deliveryMode: 'normal' | 'hard' = rawArgs.deliveryMode === 'hard' ? 'hard' : 'normal';
  const notes = sanitizeUserText(String(rawArgs.notes || ''), 240, false);

  if (!title) errors.push('Reminder title is required.');
  if (!isValidYmdDate(dateYmd)) errors.push(`Invalid date '${dateYmd}'. Must be YYYY-MM-DD.`);
  if (!isValidHmTime(timeHm)) errors.push(`Invalid time '${timeHm}'. Must be 24-hour HH:mm.`);
  if (!isValidIanaTimezone(timezone)) {
    errors.push(`Invalid IANA timezone '${timezone}'.`);
  }

  let scheduledTimeMs = 0;
  let scheduledIso = '';
  if (errors.length === 0) {
    scheduledTimeMs = zonedDateTimeToEpochMs(dateYmd, timeHm, timezone);
    scheduledIso = new Date(scheduledTimeMs).toISOString();
  }

  return {
    valid: errors.length === 0,
    errors,
    preview: {
      title: title || '(untitled reminder)',
      dateYmd,
      timeHm,
      timezone,
      scheduledTimeMs,
      scheduledIso,
      deliveryMode,
      notes,
    },
  };
}

export function buildAdvancedReminderFromProposal(
  preview: ReminderSchedulePreview,
  nowMs: number = Date.now()
): AdvancedReminder {
  const tzNote = `${preview.dateYmd} ${preview.timeHm} (${preview.timezone})`;
  return {
    id: `rem_ai_${nowMs}`,
    linkedEntityId: `ai_hub_${nowMs}`,
    linkedEntityType: 'custom',
    title: preview.title,
    reason: preview.notes ? `${preview.notes} · ${tzNote}` : tzNote,
    scheduledTime: preview.scheduledTimeMs,
    alertLevel: preview.deliveryMode === 'hard' ? 'high_priority' : 'normal',
    deliveryMode: preview.deliveryMode,
    soundPreset: preview.deliveryMode === 'hard' ? 'alarm_bell' : 'soft_chime',
    vibrationPattern: preview.deliveryMode === 'hard' ? 'pulse' : 'subtle',
    snoozeCount: 0,
    snoozeDurationMinutes: 10,
    status: 'pending',
    isAcknowledged: false,
    createdAt: nowMs,
    updatedAt: nowMs,
  };
}

export function buildSelectionLineDiff(
  originalText: string,
  rewrittenText: string
): JournalSelectionDiffLine[] {
  const oldLines = originalText.split(/\r?\n/);
  const newLines = rewrittenText.split(/\r?\n/);
  const diff: JournalSelectionDiffLine[] = [];
  const maxLen = Math.max(oldLines.length, newLines.length);

  for (let i = 0; i < maxLen; i += 1) {
    const prevLine = oldLines[i];
    const nextLine = newLines[i];
    if (prevLine === nextLine && prevLine !== undefined) {
      diff.push({ kind: 'same', text: prevLine });
    } else {
      if (prevLine !== undefined) {
        diff.push({ kind: 'removed', text: prevLine });
      }
      if (nextLine !== undefined) {
        diff.push({ kind: 'added', text: nextLine });
      }
    }
  }
  return diff;
}

export function validateJournalSelectionRewrite(params: {
  entryId: string | null;
  fullBody: string;
  selectionStart: number;
  selectionEnd: number;
  rewrittenSelection: string;
  rationale?: string;
  providerLabel: string;
}): { valid: boolean; errors: string[]; preview?: JournalRewritePreview } {
  const { entryId, fullBody, selectionStart, selectionEnd, rewrittenSelection, rationale, providerLabel } =
    params;
  const errors: string[] = [];
  const safeStart = Math.max(0, Math.min(fullBody.length, Math.round(selectionStart)));
  const safeEnd = Math.max(safeStart, Math.min(fullBody.length, Math.round(selectionEnd)));
  const originalSelection = fullBody.slice(safeStart, safeEnd);

  if (!originalSelection.trim()) {
    errors.push('Select a non-empty portion of your journal text before running AI rewrite.');
  }
  const cleanRewritten = String(rewrittenSelection || '').trim();
  if (!cleanRewritten) {
    errors.push('Provider returned an empty rewrite selection.');
  }

  const mergedFullBody =
    fullBody.slice(0, safeStart) + cleanRewritten + fullBody.slice(safeEnd);

  return {
    valid: errors.length === 0,
    errors,
    preview: {
      entryId,
      selectionStart: safeStart,
      selectionEnd: safeEnd,
      originalSelection,
      rewrittenSelection: cleanRewritten,
      mergedFullBody,
      diffLines: buildSelectionLineDiff(originalSelection, cleanRewritten),
      rationale: sanitizeUserText(rationale || 'Clarity and balanced reflection polish', 280, false),
      providerLabel: sanitizeUserText(providerLabel || 'Cloud AI Hub', 64, false),
    },
  };
}

export function buildPluginDraftProposal(
  rawArgs: Record<string, unknown>,
  nowMs: number = Date.now()
): { valid: boolean; errors: string[]; preview?: PluginDraftPreview } {
  const errors: string[] = [];
  const pluginIdRaw = sanitizeUserText(String(rawArgs.pluginId || ''), 80, false)
    .toLowerCase()
    .replace(/[^a-z0-9.-]/g, '');
  const displayName = sanitizeUserText(String(rawArgs.displayName || ''), 64, false);
  const description = sanitizeUserText(String(rawArgs.description || ''), 280, false);
  const tier = Number(rawArgs.tier) >= 2 ? 2 : 1;
  const targetSlotRaw = String(rawArgs.targetSlot || 'approved.plugin.detail').trim();
  const targetSlot = (APPROVED_PLUGIN_SLOTS as readonly string[]).includes(targetSlotRaw)
    ? targetSlotRaw
    : 'approved.plugin.detail';

  if (!pluginIdRaw || !/^[a-z][a-z0-9-]*(\.[a-z0-9-]+)+$/.test(pluginIdRaw)) {
    errors.push(`Invalid reverse-domain pluginId '${pluginIdRaw || '(empty)'}'. Example: org.cairn.evening-reset`);
  }
  if (!displayName) {
    errors.push('displayName is required.');
  }
  if (!description) {
    errors.push('description is required.');
  }

  let parsedNodesRaw: Array<Record<string, unknown>> = [];
  if (Array.isArray(rawArgs.nodes)) {
    parsedNodesRaw = rawArgs.nodes as Array<Record<string, unknown>>;
  } else if (typeof rawArgs.nodesJson === 'string' && rawArgs.nodesJson.trim()) {
    try {
      const p = JSON.parse(rawArgs.nodesJson);
      if (Array.isArray(p)) parsedNodesRaw = p;
      else errors.push('nodesJson must decode to a JSON array.');
    } catch {
      errors.push('nodesJson is not valid JSON.');
    }
  } else {
    errors.push('At least one declarative block node is required.');
  }

  let parsedVarsRaw: Array<Record<string, unknown>> = [];
  if (Array.isArray(rawArgs.variables)) {
    parsedVarsRaw = rawArgs.variables as Array<Record<string, unknown>>;
  } else if (typeof rawArgs.variablesJson === 'string' && rawArgs.variablesJson.trim()) {
    try {
      const v = JSON.parse(rawArgs.variablesJson);
      if (Array.isArray(v)) parsedVarsRaw = v;
    } catch {
      errors.push('variablesJson is not valid JSON.');
    }
  }

  // Reject any explicit denied capabilities if requested
  const extraCaps = Array.isArray(rawArgs.requestedCapabilities)
    ? rawArgs.requestedCapabilities.map(String)
    : [];
  for (const cap of extraCaps) {
    if (isExplicitlyDeniedCapability(cap) || !(ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(cap)) {
      errors.push(`Denied or disallowed capability '${cap}' is forbidden in Cairn plugins.`);
    }
  }

  const allowedNodeTypes = new Set<PluginNodeTypeId>(
    Object.keys(NODE_DEFAULT_CAPABILITIES) as PluginNodeTypeId[]
  );

  const nodes: PluginNodeDef[] = parsedNodesRaw.slice(0, 24).map((rawNode, index) => {
    const rawType = String(rawNode.type || 'card') as PluginNodeTypeId;
    if (!allowedNodeTypes.has(rawType)) {
      errors.push(`Unsupported declarative node type '${String(rawNode.type)}'.`);
    }
    const safeType: PluginNodeTypeId = allowedNodeTypes.has(rawType) ? rawType : 'card';
    const nodeId = sanitizeUserText(String(rawNode.nodeId || `node_${index + 1}`), 48, false)
      .toLowerCase()
      .replace(/[^a-z0-9_-]/g, '_');
    const title = sanitizeUserText(String(rawNode.title || `Block ${index + 1}`), 96, false);
    const body = sanitizeUserText(String(rawNode.body || ''), 1200, true);
    const normalizedFields: PluginNodeDef['fields'] = Array.isArray(rawNode.fields)
      ? (rawNode.fields as Array<Record<string, unknown>>).map((f, fIdx) => {
          const vTypeRaw = String(f.valueType || f.type || 'text');
          const valueType: 'text' | 'number' | 'boolean' | 'enum' | 'duration_minutes' =
            vTypeRaw === 'number' ||
            vTypeRaw === 'boolean' ||
            vTypeRaw === 'enum' ||
            vTypeRaw === 'duration_minutes'
              ? vTypeRaw
              : 'text';
          return {
            fieldId: sanitizeUserText(String(f.fieldId || `field_${fIdx + 1}`), 40, false),
            label: sanitizeUserText(String(f.label || `Field ${fIdx + 1}`), 64, false),
            targetVariable: sanitizeUserText(
              String(f.targetVariable || f.key || `var_${fIdx + 1}`),
              40,
              false
            ),
            valueType,
            required: Boolean(f.required),
            enumOptions: Array.isArray(f.enumOptions) ? f.enumOptions.map(String) : undefined,
            maxLength: valueType === 'text' ? Number(f.maxLength || 280) : null,
            placeholder: typeof f.placeholder === 'string' ? f.placeholder : '',
          };
        })
      : [];

    const emptyMsg =
      sanitizeUserText(
        String(rawNode.emptyStateMessage || rawNode.emptyStateText || 'No entries recorded yet.'),
        160,
        false
      ) || 'No entries recorded yet.';

    return {
      nodeId: nodeId || `node_${index + 1}`,
      type: safeType,
      routeId: 'main',
      title: title || `Block ${index + 1}`,
      body,
      themeToken: index === 0 && safeType === 'card' ? 'primary' : 'surface',
      actionLabel: sanitizeUserText(String(rawNode.actionLabel || 'Save'), 48, false),
      capabilityRequired: NODE_DEFAULT_CAPABILITIES[safeType],
      emptyStateMessage: emptyMsg,
      requiresConfirmation: safeType === 'delete_record' || safeType === 'confirmation',
      confirmationPrompt:
        safeType === 'delete_record' || safeType === 'confirmation'
          ? sanitizeUserText(String(rawNode.confirmationPrompt || 'Remove this item permanently?'), 160, false)
          : '',
      durationMinutes:
        safeType === 'timer_countdown'
          ? Math.max(1, Math.min(30, Number(rawNode.durationMinutes) || 5))
          : undefined,
      fields: normalizedFields,
      recordCollection:
        typeof rawNode.recordCollection === 'string' && rawNode.recordCollection.trim()
          ? rawNode.recordCollection.trim()
          : safeType === 'form' || safeType === 'record_list'
            ? 'entries'
            : null,
      targetVarKey:
        typeof rawNode.targetVarKey === 'string' && rawNode.targetVarKey.trim()
          ? rawNode.targetVarKey.trim()
          : undefined,
      accessibilityLabel: title || `Block ${index + 1}`,
      minTouchTargetDp: 48,
      orderIndex: index,
      parentId: null,
    };
  });

  const variables: PluginVariableDef[] = parsedVarsRaw.slice(0, 16).map((v, idx) => ({
    key: sanitizeUserText(String(v.key || `var_${idx + 1}`), 40, false).replace(/[^a-zA-Z0-9_]/g, '_'),
    type:
      v.type === 'number' || v.type === 'boolean' || v.type === 'enum' || v.type === 'duration_minutes'
        ? v.type
        : 'text',
    defaultValue: String(v.defaultValue ?? ''),
    label: sanitizeUserText(String(v.label || `Field ${idx + 1}`), 64, false),
    required: Boolean(v.required),
    enumOptions: Array.isArray(v.enumOptions) ? v.enumOptions.map(String) : [],
    maxLength: v.type === 'text' || !v.type ? 280 : null,
    minNumber: null,
    maxNumber: null,
  }));

  const distinctCollectionIds = Array.from(
    new Set(
      nodes
        .map((n) => n.recordCollection)
        .filter((c): c is string => typeof c === 'string' && c.trim().length > 0)
    )
  );
  const collections = distinctCollectionIds.map((colId) => ({
    collectionId: colId,
    title: 'Local Entries',
    description: 'Stored offline inside isolated plugin namespace',
    maxRecords: 200,
  }));

  const capSet = new Set<string>(['plugin.metadata', 'plugin.themeTokens', 'plugin.localComputation']);
  for (const n of nodes) {
    if (n.capabilityRequired) capSet.add(n.capabilityRequired);
  }
  for (const c of extraCaps) {
    if ((ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(c)) capSet.add(c);
  }

  const draft: EditorDraftDocument = {
    draftId: `draft_ai_${nowMs}`,
    pluginId: pluginIdRaw || `org.cairn.ai-draft-${nowMs}`,
    displayName: displayName || 'AI Draft Plugin',
    description: description || 'Declarative offline draft prepared via Cloud AI Hub.',
    version: '1.0.0',
    tier,
    targetSlots: [targetSlot],
    requestedCapabilities: Array.from(capSet),
    document: {
      schemaVersion: 1,
      routes: [{ routeId: 'main', title: displayName || 'Main Screen', description: 'Primary plugin screen' }],
      collections,
      variables,
      nodes,
      connections: [],
    },
    updatedAtEpochMs: nowMs,
    originType: 'cloud_ai_hub_draft',
    trustLabel: 'AI-Generated Unsigned Draft · Review & Approve Required',
  };

  const draftIssues = validateDraft(draft);
  const compiledEntries = compileDraftToEntries(draft);
  const hostProfile = createHostCompatibilityProfile();
  const packageReport = validatePluginEntries(compiledEntries, hostProfile);
  const simulations: PluginSimulationReport[] = [
    simulatePluginDraft(draft, 'empty_offline', hostProfile),
    simulatePluginDraft(draft, 'saved_record', hostProfile),
    simulatePluginDraft(draft, 'missing_permissions', hostProfile),
  ];

  const hasDraftErrors = draftIssues.some((i) => i.severity === 'error');
  const hasFailedSim = simulations.some(
    (s) => s.preset !== 'missing_permissions' && s.validationIssues.some((i) => i.severity === 'error')
  );
  const safeToApprove = errors.length === 0 && !hasDraftErrors && packageReport.valid && !hasFailedSim;

  const { manifest } = compileDraftToManifestAndDoc(draft);
  const requestedCapabilities = manifest.requestedCapabilities.map((id) => ({
    id,
    plainDescription: describePermissionInPlainEnglish(id),
  }));

  if (!safeToApprove) {
    for (const issue of draftIssues.filter((i) => i.severity === 'error')) {
      errors.push(`${issue.code}: ${issue.message}`);
    }
    for (const err of (packageReport.issues || []).filter((i) => i.severity === 'error')) {
      errors.push(`${err.code}: ${err.message}`);
    }
  }

  return {
    valid: safeToApprove,
    errors: Array.from(new Set(errors)),
    preview: {
      draft,
      requestedCapabilities,
      draftIssues,
      packageReport,
      simulations,
      safeToApprove,
    },
  };
}

export function approveAndInstallPluginDraft(
  proposal: AgentToolProposal,
  store: IsolatedPluginStore
): { ok: boolean; error?: string; pluginId?: string } {
  if (!proposal.pluginPreview || !proposal.pluginPreview.safeToApprove) {
    return {
      ok: false,
      error: proposal.validationErrors[0] || 'Plugin draft failed validation or capability checks.',
    };
  }
  const entries = compileDraftToEntries(proposal.pluginPreview.draft);
  const staged = store.stageAndValidatePackage(entries);
  if (!staged.report.valid || !staged.record) {
    const firstErr =
      staged.report.issues?.find((i) => i.severity === 'error')?.message ||
      'Package validation rejected install.';
    return { ok: false, error: firstErr };
  }
  const approvedCapabilities = proposal.pluginPreview.requestedCapabilities.map((c) => c.id);
  const activated = store.activateStagedPlugin(
    staged.record.pluginId,
    staged.report.manifestSha256,
    approvedCapabilities,
    true
  );
  if (!activated.ok) {
    return { ok: false, error: activated.error };
  }
  return {
    ok: true,
    pluginId: activated.record.pluginId,
  };
}

export function createProposalFromToolCall(
  toolCall: { id?: string; name: string; args: Record<string, unknown> },
  context: {
    state: Partial<AppState>;
    activeJournalEntryId: string | null;
    activeJournalBody: string;
    selectionStart: number;
    selectionEnd: number;
    providerLabel: string;
    defaultTimezone?: string;
    nowMs?: number;
  }
): AgentToolProposal {
  const now = context.nowMs ?? Date.now();
  const id = toolCall.id || `prop_${now}_${Math.random().toString(36).slice(2, 6)}`;
  const args = toolCall.args || {};

  if (toolCall.name === 'propose_goal_or_roadmap_adjustment') {
    const res = validateGoalAdjustmentArgs(args, context.state);
    return {
      id,
      toolName: 'propose_goal_or_roadmap_adjustment',
      status: res.valid ? 'pending_approval' : 'failed',
      createdAt: now,
      validationErrors: res.errors,
      rawArgs: args,
      goalPreview: res.preview,
      resultMessage: res.valid ? null : res.errors[0],
    };
  }

  if (toolCall.name === 'propose_reminder_schedule') {
    const res = validateReminderScheduleArgs(args, context.defaultTimezone);
    return {
      id,
      toolName: 'propose_reminder_schedule',
      status: res.valid ? 'pending_approval' : 'failed',
      createdAt: now,
      validationErrors: res.errors,
      rawArgs: args,
      reminderPreview: res.preview,
      resultMessage: res.valid ? null : res.errors[0],
    };
  }

  if (toolCall.name === 'propose_journal_selection_rewrite') {
    const res = validateJournalSelectionRewrite({
      entryId: context.activeJournalEntryId,
      fullBody: context.activeJournalBody,
      selectionStart: context.selectionStart,
      selectionEnd: context.selectionEnd,
      rewrittenSelection: String(args.rewrittenSelection || args.rewrittenText || ''),
      rationale: typeof args.rationale === 'string' ? args.rationale : undefined,
      providerLabel: context.providerLabel,
    });
    return {
      id,
      toolName: 'propose_journal_selection_rewrite',
      status: res.valid ? 'pending_approval' : 'failed',
      createdAt: now,
      validationErrors: res.errors,
      rawArgs: args,
      journalRewritePreview: res.preview,
      resultMessage: res.valid ? null : res.errors[0],
    };
  }

  if (toolCall.name === 'propose_declarative_plugin_draft') {
    const res = buildPluginDraftProposal(args, now);
    return {
      id,
      toolName: 'propose_declarative_plugin_draft',
      status: res.valid ? 'pending_approval' : 'failed',
      createdAt: now,
      validationErrors: res.errors,
      rawArgs: args,
      pluginPreview: res.preview,
      resultMessage: res.valid ? null : res.errors[0],
    };
  }

  return {
    id,
    toolName: 'propose_goal_or_roadmap_adjustment',
    status: 'failed',
    createdAt: now,
    validationErrors: [`Disallowed or unknown agent tool '${toolCall.name}'.`],
    rawArgs: args,
    resultMessage: `Disallowed or unknown agent tool '${toolCall.name}'.`,
  };
}

export async function executeWithRetryAndTimeout<T>(
  runner: (signal: AbortSignal, attempt: number) => Promise<T>,
  options: {
    timeoutMs?: number;
    maxRetries?: number;
    externalSignal?: AbortSignal;
  } = {}
): Promise<{ ok: true; data: T; attempts: number } | { ok: false; code: string; error: string; retryable: boolean; attempts: number }> {
  const timeoutMs = options.timeoutMs ?? 20_000;
  const maxRetries = Math.max(0, Math.min(3, options.maxRetries ?? 1));
  let attempts = 0;

  while (attempts <= maxRetries) {
    attempts += 1;
    if (options.externalSignal?.aborted) {
      return {
        ok: false,
        code: 'CANCELLED',
        error: 'Request cancelled by user.',
        retryable: true,
        attempts,
      };
    }

    const ac = new AbortController();
    const onExternal = () => ac.abort();
    options.externalSignal?.addEventListener('abort', onExternal, { once: true });
    const timer = setTimeout(() => ac.abort(), timeoutMs);

    try {
      const data = await runner(ac.signal, attempts);
      clearTimeout(timer);
      options.externalSignal?.removeEventListener('abort', onExternal);
      return { ok: true, data, attempts };
    } catch (err: unknown) {
      clearTimeout(timer);
      options.externalSignal?.removeEventListener('abort', onExternal);
      const isCancelled = Boolean(options.externalSignal?.aborted);
      if (isCancelled) {
        return {
          ok: false,
          code: 'CANCELLED',
          error: 'Request cancelled before completion.',
          retryable: true,
          attempts,
        };
      }
      const message = err instanceof Error ? err.message : String(err || 'Tool call failed');
      const status = Number((err as { status?: number })?.status || 0);
      const isTimeout =
        (err instanceof Error && err.name === 'AbortError') ||
        message.toLowerCase().includes('timeout');
      const retryable = isTimeout || status === 429 || status >= 500 || status === 0;
      if (!retryable || attempts > maxRetries) {
        return {
          ok: false,
          code: isTimeout ? 'TIMEOUT' : status === 429 ? 'QUOTA_OR_COST_LIMIT' : 'UPSTREAM_ERROR',
          error: message,
          retryable,
          attempts,
        };
      }
    }
  }

  return {
    ok: false,
    code: 'UPSTREAM_ERROR',
    error: 'Failed after retries.',
    retryable: true,
    attempts,
  };
}
