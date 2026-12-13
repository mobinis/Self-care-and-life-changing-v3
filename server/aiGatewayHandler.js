import { GoogleGenAI, Type } from '@google/genai';

const MAX_BODY_BYTES = 256 * 1024;
const DEFAULT_TIMEOUT_MS = 28_000;
const MIN_TIMEOUT_MS = 3_000;
const MAX_TIMEOUT_MS = 60_000;
const MAX_HARNESS_STEPS = 4;

export const ENV_VAR_NAME_REGEX = /^[A-Z][A-Z0-9_]{1,63}$/;

export const READONLY_HARNESS_TOOLS = [
  'inspect_approved_context',
  'validate_plugin_spec',
  'validate_schedule_slot',
];

export const ALLOWED_AGENT_TOOLS = [
  'propose_goal_or_roadmap_adjustment',
  'propose_reminder_schedule',
  'propose_journal_selection_rewrite',
  'propose_declarative_plugin_draft',
];

const ALL_HARNESS_TOOLS = [...READONLY_HARNESS_TOOLS, ...ALLOWED_AGENT_TOOLS];

/**
 * Canonical cross-protocol tool schemas compiled dynamically into Gemini Type schemas,
 * OpenAI/Qwen/DeepSeek/OpenRouter/Groq JSON Schemas, Anthropic input_schemas, and
 * compact Polyglot <cairn_tool_call> instructions for older/non-tool models.
 */
const TOOL_DEFINITIONS = [
  {
    name: 'inspect_approved_context',
    readOnly: true,
    description:
      'Read-only inspection of approved Cairn user context attached to this request (goals, roadmap IDs, habits, time blocks, summary stats). Use BEFORE updating an existing targetId so IDs are accurate.',
    parameters: {
      section: {
        type: 'string',
        description: 'Section to inspect: all, goals, habits, timeblocks, or summary',
      },
      filterKeyword: {
        type: 'string',
        description: 'Optional keyword filter',
      },
    },
    required: ['section'],
  },
  {
    name: 'validate_schedule_slot',
    readOnly: true,
    description:
      'Read-only verification of a proposed reminder date (YYYY-MM-DD), 24-hour time (HH:mm), and IANA timezone before emitting propose_reminder_schedule.',
    parameters: {
      dateYmd: { type: 'string', description: 'YYYY-MM-DD' },
      timeHm: { type: 'string', description: 'HH:mm 24-hour format' },
      timezone: { type: 'string', description: 'IANA timezone identifier, e.g. America/Los_Angeles' },
    },
    required: ['dateYmd', 'timeHm', 'timezone'],
  },
  {
    name: 'validate_plugin_spec',
    readOnly: true,
    description:
      'Read-only dry-run validation of a declarative .bloomdraft plugin manifest and nodes BEFORE calling propose_declarative_plugin_draft.',
    parameters: {
      pluginId: { type: 'string', description: 'Reverse-domain lowercase plugin ID' },
      displayName: { type: 'string', description: 'Human-friendly plugin name' },
      tier: { type: 'number', description: '1 or 2' },
      nodesJson: { type: 'string', description: 'JSON array of declarative blocks' },
      requestedCapabilitiesJson: { type: 'string', description: 'Optional JSON array of requested capabilities' },
    },
    required: ['pluginId', 'displayName', 'nodesJson'],
  },
  {
    name: 'propose_goal_or_roadmap_adjustment',
    readOnly: false,
    description:
      'Propose adding or updating a user goal, roadmap goal, or roadmap step in Cairn. Never mutates state directly; requires user approval.',
    parameters: {
      targetKind: { type: 'string', description: 'One of goal, roadmap_goal, roadmap_step' },
      operation: { type: 'string', description: 'One of add, update' },
      targetId: { type: 'string', description: 'Existing target ID when updating' },
      parentGoalId: { type: 'string', description: 'Parent roadmapGoalId when adding a roadmap_step' },
      title: { type: 'string', description: 'Concise actionable title (max 140 chars)' },
      description: { type: 'string', description: 'Short calm explanation or next concrete action' },
      priority: { type: 'string', description: 'low, medium, high, or critical/urgent' },
      status: { type: 'string', description: 'active, in_progress, paused, completed, or planned' },
      targetDate: { type: 'string', description: 'Optional target date in YYYY-MM-DD format' },
      rationale: { type: 'string', description: 'Why this adjustment fits the user request' },
    },
    required: ['targetKind', 'operation', 'title', 'rationale'],
  },
  {
    name: 'propose_reminder_schedule',
    readOnly: false,
    description:
      'Propose a scheduled reminder through Cairn supported reminder storage (explicit date YYYY-MM-DD, time HH:mm, and IANA timezone). Requires explicit user approval.',
    parameters: {
      title: { type: 'string', description: 'Reminder title shown to the user (max 120 chars)' },
      dateYmd: { type: 'string', description: 'Calendar date in YYYY-MM-DD format' },
      timeHm: { type: 'string', description: 'Local 24-hour time in HH:mm format' },
      timezone: { type: 'string', description: 'IANA timezone identifier, e.g. America/Los_Angeles or UTC' },
      deliveryMode: { type: 'string', description: 'normal or hard' },
      notes: { type: 'string', description: 'Optional short cue or reason' },
    },
    required: ['title', 'dateYmd', 'timeHm', 'timezone'],
  },
  {
    name: 'propose_journal_selection_rewrite',
    readOnly: false,
    description:
      'Propose a rewrite strictly for the user-selected journal text snippet. Preserves original text until user approves.',
    parameters: {
      rewrittenText: { type: 'string', description: 'Rewritten replacement for ONLY the selected journal text range' },
      rationale: { type: 'string', description: 'Brief note on what clarity or tone changes were made' },
      style: { type: 'string', description: 'clarity, concise, compassionate, or balanced_reframe' },
    },
    required: ['rewrittenText', 'rationale'],
  },
  {
    name: 'propose_declarative_plugin_draft',
    readOnly: false,
    description:
      'Generate a declarative Cairn .bloomdraft plugin definition (no scripts, no HTML, no network, no host alarms). Must be validated and user-approved before install.',
    parameters: {
      pluginId: { type: 'string', description: 'Reverse-domain lowercase plugin ID, e.g. org.cairn.evening-reset' },
      displayName: { type: 'string', description: 'Human friendly plugin name (max 64 chars)' },
      description: { type: 'string', description: 'Short plain description of what this offline plugin helps with' },
      tier: { type: 'number', description: '1 for simple single-screen, 2 for multi-screen/timer/rule distiller' },
      targetSlot: { type: 'string', description: 'Approved slot like approved.plugin.detail or home.card' },
      nodesJson: {
        type: 'string',
        description: 'JSON array string of declarative node descriptors {nodeId,type,title,body,emptyStateText,durationMinutes}',
      },
      variablesJson: {
        type: 'string',
        description: 'Optional JSON array string of {key,type,defaultValue,label}',
      },
    },
    required: ['pluginId', 'displayName', 'description', 'nodesJson'],
  },
];

function toGeminiType(t) {
  if (t === 'number') return Type.NUMBER;
  if (t === 'boolean') return Type.BOOLEAN;
  return Type.STRING;
}

const GEMINI_TOOLS = [
  {
    functionDeclarations: TOOL_DEFINITIONS.map((tool) => ({
      name: tool.name,
      description: tool.description,
      parameters: {
        type: Type.OBJECT,
        properties: Object.fromEntries(
          Object.entries(tool.parameters).map(([k, v]) => [
            k,
            { type: toGeminiType(v.type), description: v.description },
          ])
        ),
        required: tool.required,
      },
    })),
  },
];

const OPENAI_TOOLS = TOOL_DEFINITIONS.map((tool) => ({
  type: 'function',
  function: {
    name: tool.name,
    description: tool.description,
    parameters: {
      type: 'object',
      properties: Object.fromEntries(
        Object.entries(tool.parameters).map(([k, v]) => [
          k,
          { type: v.type, description: v.description },
        ])
      ),
      required: tool.required,
    },
  },
}));

const ANTHROPIC_TOOLS = TOOL_DEFINITIONS.map((tool) => ({
  name: tool.name,
  description: tool.description,
  input_schema: {
    type: 'object',
    properties: Object.fromEntries(
      Object.entries(tool.parameters).map(([k, v]) => [
        k,
        { type: v.type, description: v.description },
      ])
    ),
    required: tool.required,
  },
}));

/**
 * Built-in Universal Platform Blueprints covering Gemini, Alibaba Qwen (DashScope),
 * DeepSeek, OpenAI, Anthropic, OpenRouter, xAI Grok, Mistral, Groq, Together AI, and Ollama/Local.
 */
const BUILTIN_PLATFORMS = [
  {
    id: 'google_gemini',
    label: 'Google Gemini (Server Proxy)',
    protocol: 'google_gemini',
    baseUrl: 'https://generativelanguage.googleapis.com',
    envVars: ['GEMINI_API_KEY'],
    docsHint: 'GEMINI_API_KEY in host Settings > Secrets',
    models: [
      { id: 'gemini-4-hydrogen', label: 'Gemini 4 Hydrogen', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Balanced agentic tier' },
      { id: 'gemini-4-neon', label: 'Gemini 4 Neon', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Deep reasoning & tools' },
      { id: 'gemini-4-carbon', label: 'Gemini 4 Carbon', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Max depth tier' },
      { id: 'gemini-3.5-flash-lite', label: 'Gemini 3.5 Flash Lite', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Ultra-low latency tier' },
      { id: 'gemini-2.5-flash', label: 'Gemini 2.5 Flash (Legacy)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Legacy Gemini 2.5' },
    ],
  },
  {
    id: 'qwen_dashscope',
    label: 'Alibaba Qwen / DashScope',
    protocol: 'openai_compatible',
    baseUrl: 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1',
    baseUrlEnv: 'QWEN_BASE_URL',
    envVars: ['QWEN_API_KEY', 'DASHSCOPE_API_KEY'],
    docsHint: 'QWEN_API_KEY or DASHSCOPE_API_KEY on server',
    models: [
      { id: 'qwen3-235b-a22b', label: 'Qwen 3 235B A22B', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Flagship MoE + tools' },
      { id: 'qwen-max', label: 'Qwen Max', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'DashScope Max tier' },
      { id: 'qwen-plus', label: 'Qwen Plus', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Balanced Qwen tier' },
      { id: 'qwen-turbo', label: 'Qwen Turbo', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Fast Qwen tier' },
      { id: 'qwq-32b', label: 'QwQ 32B Reasoning (Harness)', supportsToolCalls: false, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Polyglot tool harness' },
      { id: 'qwen2.5-72b-instruct', label: 'Qwen 2.5 72B Instruct (Older)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Proven Qwen 2.5' },
    ],
  },
  {
    id: 'deepseek',
    label: 'DeepSeek AI',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.deepseek.com/v1',
    baseUrlEnv: 'DEEPSEEK_BASE_URL',
    envVars: ['DEEPSEEK_API_KEY'],
    docsHint: 'DEEPSEEK_API_KEY on server',
    models: [
      { id: 'deepseek-chat', label: 'DeepSeek Chat (V3)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Native tool calling V3' },
      { id: 'deepseek-reasoner', label: 'DeepSeek Reasoner (R1 · Harness)', supportsToolCalls: false, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'R1 + Polyglot tool harness' },
    ],
  },
  {
    id: 'openai',
    label: 'OpenAI (ChatGPT / GPT)',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.openai.com/v1',
    baseUrlEnv: 'OPENAI_BASE_URL',
    envVars: ['OPENAI_API_KEY'],
    docsHint: 'OPENAI_API_KEY on server',
    models: [
      { id: 'gpt-4.1', label: 'GPT-4.1', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 1000000, costHint: 'Latest OpenAI flagship' },
      { id: 'gpt-4o', label: 'GPT-4o', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Omni balanced tier' },
      { id: 'gpt-4o-mini', label: 'GPT-4o mini', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Low-cost OpenAI tier' },
      { id: 'o3-mini', label: 'o3-mini (Reasoning)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'Reasoning tier' },
      { id: 'gpt-3.5-turbo', label: 'GPT-3.5 Turbo (Legacy · Harness)', supportsToolCalls: false, supportsStructuredOutput: false, contextWindow: 16385, costHint: 'Legacy via harness' },
    ],
  },
  {
    id: 'anthropic',
    label: 'Anthropic Claude',
    protocol: 'anthropic_messages',
    baseUrl: 'https://api.anthropic.com/v1',
    baseUrlEnv: 'ANTHROPIC_BASE_URL',
    envVars: ['ANTHROPIC_API_KEY'],
    docsHint: 'ANTHROPIC_API_KEY on server',
    models: [
      { id: 'claude-sonnet-4-20250514', label: 'Claude Sonnet 4', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'Claude 4 tool-use' },
      { id: 'claude-3-7-sonnet-latest', label: 'Claude 3.7 Sonnet', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'Hybrid reasoning' },
      { id: 'claude-3-5-sonnet-latest', label: 'Claude 3.5 Sonnet', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'Previous Sonnet' },
      { id: 'claude-3-5-haiku-latest', label: 'Claude 3.5 Haiku', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'Fast Haiku tier' },
    ],
  },
  {
    id: 'openrouter',
    label: 'OpenRouter (All Newer & Older Models)',
    protocol: 'openai_compatible',
    baseUrl: 'https://openrouter.ai/api/v1',
    envVars: ['OPENROUTER_API_KEY'],
    docsHint: 'OPENROUTER_API_KEY on server',
    models: [
      { id: 'qwen/qwen3-235b-a22b', label: 'Qwen 3 235B (via OpenRouter)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'OpenRouter pay-as-you-go' },
      { id: 'deepseek/deepseek-r1', label: 'DeepSeek R1 (via OpenRouter)', supportsToolCalls: false, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'R1 + Polyglot harness' },
      { id: 'anthropic/claude-sonnet-4', label: 'Claude Sonnet 4 (OpenRouter)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 200000, costHint: 'OpenRouter Anthropic' },
      { id: 'meta-llama/llama-4-maverick', label: 'Llama 4 Maverick', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 256000, costHint: 'Meta Llama 4' },
    ],
  },
  {
    id: 'xai_grok',
    label: 'xAI Grok',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.x.ai/v1',
    envVars: ['XAI_API_KEY'],
    docsHint: 'XAI_API_KEY on server',
    models: [
      { id: 'grok-3', label: 'Grok 3', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'xAI flagship' },
      { id: 'grok-3-mini', label: 'Grok 3 mini', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'xAI fast tier' },
      { id: 'grok-2-1212', label: 'Grok 2 (Older)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Grok 2 legacy' },
    ],
  },
  {
    id: 'mistral',
    label: 'Mistral AI',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.mistral.ai/v1',
    envVars: ['MISTRAL_API_KEY'],
    docsHint: 'MISTRAL_API_KEY on server',
    models: [
      { id: 'mistral-large-latest', label: 'Mistral Large', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Mistral flagship' },
      { id: 'mistral-small-latest', label: 'Mistral Small', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Fast Mistral' },
    ],
  },
  {
    id: 'groq',
    label: 'Groq LPU Inference',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.groq.com/openai/v1',
    envVars: ['GROQ_API_KEY'],
    docsHint: 'GROQ_API_KEY on server',
    models: [
      { id: 'llama-3.3-70b-versatile', label: 'Llama 3.3 70B (Groq)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Ultra-fast LPU' },
      { id: 'qwen-qwq-32b', label: 'Qwen QwQ 32B (Groq)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Fast QwQ reasoning' },
      { id: 'deepseek-r1-distill-llama-70b', label: 'DeepSeek R1 Distill 70B', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Distilled R1' },
    ],
  },
  {
    id: 'together_ai',
    label: 'Together AI',
    protocol: 'openai_compatible',
    baseUrl: 'https://api.together.xyz/v1',
    envVars: ['TOGETHER_API_KEY'],
    docsHint: 'TOGETHER_API_KEY on server',
    models: [
      { id: 'Qwen/Qwen2.5-72B-Instruct-Turbo', label: 'Qwen 2.5 72B Turbo', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 131072, costHint: 'Together Turbo' },
      { id: 'deepseek-ai/DeepSeek-V3', label: 'DeepSeek V3 (Together)', supportsToolCalls: true, supportsStructuredOutput: true, contextWindow: 128000, costHint: 'Open-weights DeepSeek' },
    ],
  },
];

function isPrivateOrReservedHostname(rawHost) {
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

export function isSafeServerBaseUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== 'string') return false;
  let parsed;
  try {
    parsed = new URL(rawUrl.trim());
  } catch {
    return false;
  }
  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    return false;
  }
  if (parsed.username || parsed.password) {
    return false;
  }
  const host = parsed.hostname.toLowerCase();
  if (parsed.protocol === 'http:') {
    return host === 'localhost' || host === '127.0.0.1' || host === '10.0.2.2' || host === '::1' || host === '[::1]';
  }
  return !isPrivateOrReservedHostname(host);
}

export function isValidEnvVarReferenceName(rawName) {
  if (rawName === undefined || rawName === null) return false;
  const trimmed = String(rawName).trim();
  if (!trimmed || trimmed === 'NONE') return true;
  if (
    trimmed.startsWith('sk-') ||
    trimmed.startsWith('AIza') ||
    trimmed.startsWith('ghp_') ||
    trimmed.length > 64
  ) {
    return false;
  }
  return ENV_VAR_NAME_REGEX.test(trimmed);
}

function parseServerCustomPlatforms(env = process.env) {
  const raw = typeof env.CAIRN_CUSTOM_AI_PLATFORMS === 'string' ? env.CAIRN_CUSTOM_AI_PLATFORMS.trim() : '';
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter((item) => item && typeof item.id === 'string' && isSafeServerBaseUrl(item.baseUrl))
      .slice(0, 16)
      .map((item) => {
        const protocol =
          item.protocol === 'anthropic_messages' || item.protocol === 'google_gemini'
            ? item.protocol
            : 'openai_compatible';
        const envName = isValidEnvVarReferenceName(item.apiKeyEnvVar)
          ? String(item.apiKeyEnvVar || 'NONE').trim()
          : 'NONE';
        const keyPresent =
          envName === 'NONE' ||
          envName === '' ||
          (typeof env[envName] === 'string' && env[envName].trim().length > 0);
        const modelsRaw = Array.isArray(item.models) ? item.models : [];
        const models =
          modelsRaw.length > 0
            ? modelsRaw.map((m) => ({
                id: String(m.id || item.defaultModelId || 'custom-model'),
                providerId: String(item.id),
                label: String(m.label || m.id || 'Custom Model'),
                supportsToolCalls: m.supportsToolCalls !== false,
                supportsStructuredOutput: m.supportsStructuredOutput !== false,
                contextWindow: Number(m.contextWindow) || 128000,
                costHint: String(m.costHint || 'Host custom platform'),
                available: keyPresent,
              }))
            : [
                {
                  id: String(item.defaultModelId || 'custom-model'),
                  providerId: String(item.id),
                  label: String(item.defaultModelId || 'Custom Model'),
                  supportsToolCalls: item.supportsToolCalls !== false,
                  supportsStructuredOutput: true,
                  contextWindow: Number(item.contextWindow) || 128000,
                  costHint: 'Host custom platform',
                  available: keyPresent,
                },
              ];
        const isLocal = String(item.baseUrl).trim().startsWith('http://');
        const noAuthMode = envName === 'NONE' || envName === '' || isLocal;
        return {
          id: String(item.id),
          label: String(item.label || item.id),
          protocol,
          baseUrl: String(item.baseUrl).trim().replace(/\/+$/, ''),
          apiKeyEnvVar: envName || 'NONE',
          authModes: noAuthMode
            ? ['local_no_auth', 'self_hosted_bridge']
            : ['server_env_key', 'self_hosted_bridge', 'add_api_later'],
          noApiKeyHint: noAuthMode
            ? 'No API key required (local or self-hosted account bridge endpoint).'
            : `Add ${envName} later in host server secrets, or switch to a local NONE bridge.`,
          accountLabel:
            envName && envName !== 'NONE'
              ? keyPresent
                ? `Server secret (${envName})`
                : `Missing env secret (${envName})`
              : 'Local / No-auth endpoint',
          configured: keyPresent,
          status: keyPresent ? 'ready' : 'not_configured',
          statusDetail: keyPresent
            ? `Ready via host custom ${protocol} adapter`
            : `${envName} is not set on server`,
          isCustom: true,
          models,
        };
      });
  } catch {
    return [];
  }
}

export async function resolveConfiguredProvidersSnapshot(env = process.env, options = {}) {
  const resolvedBuiltins = BUILTIN_PLATFORMS.map((bp) => {
    const activeEnvName = bp.envVars.find(
      (k) => typeof env[k] === 'string' && env[k].trim().length > 0
    );
    const configured = Boolean(activeEnvName);
    const baseOverride = bp.baseUrlEnv && typeof env[bp.baseUrlEnv] === 'string' && isSafeServerBaseUrl(env[bp.baseUrlEnv])
      ? env[bp.baseUrlEnv].trim().replace(/\/+$/, '')
      : bp.baseUrl;
    const noApiKeyHint =
      bp.id === 'google_gemini'
        ? 'Google account login works without an API key. Add GEMINI_API_KEY later on server or register a local Account/OAuth bridge (http://127.0.0.1:8317/v1, NONE).'
        : bp.id === 'qwen_dashscope'
          ? 'Add QWEN_API_KEY or DASHSCOPE_API_KEY later on server, run Qwen locally via Ollama (NONE), or connect a local Qwen OAuth bridge.'
          : bp.id === 'deepseek'
            ? 'Add DEEPSEEK_API_KEY later on server, or run DeepSeek R1/V3 locally via Ollama / LM Studio with apiKeyEnvVar = NONE.'
            : bp.id === 'openai'
              ? 'Add OPENAI_API_KEY later on server, or connect a self-hosted ChatGPT/Codex OAuth bridge with apiKeyEnvVar = NONE.'
              : bp.id === 'anthropic'
                ? 'Add ANTHROPIC_API_KEY later on server, or connect a local Claude OAuth bridge endpoint with apiKeyEnvVar = NONE.'
                : `Add ${bp.envVars[0]} later on server secrets, or use any local / OAuth CLI bridge with apiKeyEnvVar = NONE.`;
    const authModes =
      bp.id === 'google_gemini'
        ? ['account_oauth_ready', 'server_env_key', 'self_hosted_bridge', 'add_api_later']
        : ['server_env_key', 'self_hosted_bridge', 'add_api_later'];
    return {
      id: bp.id,
      label: bp.label,
      protocol: bp.protocol,
      baseUrl: baseOverride,
      apiKeyEnvVar: activeEnvName || bp.envVars[0],
      authModes,
      noApiKeyHint,
      accountLabel: configured ? `Server secret (${activeEnvName})` : 'Not configured on server',
      configured,
      status: configured ? 'ready' : 'not_configured',
      statusDetail: configured ? `Ready via server ${bp.protocol} adapter` : bp.docsHint,
      isCustom: false,
      models: bp.models.map((m) => ({
        ...m,
        providerId: bp.id,
        available: configured,
      })),
    };
  });

  const rawOllamaUrl =
    typeof env.OLLAMA_BASE_URL === 'string'
      ? env.OLLAMA_BASE_URL.trim()
      : typeof env.LOCAL_LLM_BASE_URL === 'string'
        ? env.LOCAL_LLM_BASE_URL.trim()
        : '';
  const hasOllamaUrl = rawOllamaUrl.length > 0 && isSafeServerBaseUrl(rawOllamaUrl);

  let ollamaModels = [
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
  ];
  let ollamaStatus = hasOllamaUrl ? 'unreachable' : 'not_configured';
  let ollamaDetail = hasOllamaUrl
    ? 'Checking local Ollama server...'
    : 'Not configured (OLLAMA_BASE_URL unset on server)';

  if (hasOllamaUrl && options.probeOllama !== false) {
    const fetchFn = options.fetchImpl || globalThis.fetch;
    if (typeof fetchFn === 'function') {
      const ac = new AbortController();
      const timer = setTimeout(() => ac.abort(), 1500);
      try {
        const resp = await fetchFn(`${rawOllamaUrl.replace(/\/+$/, '')}/api/tags`, {
          method: 'GET',
          signal: ac.signal,
        });
        if (resp.ok) {
          const data = await resp.json();
          const tags = Array.isArray(data?.models) ? data.models : [];
          ollamaStatus = tags.length > 0 ? 'ready' : 'error';
          ollamaDetail =
            tags.length > 0
              ? `Connected (${tags.length} local model${tags.length === 1 ? '' : 's'})`
              : 'Ollama reachable, no pulled models found';
          if (tags.length > 0) {
            ollamaModels = tags.slice(0, 16).map((m) => {
              const name = String(m.name || m.model || 'local-model');
              const supportsTools = /qwen2\.5|qwen3|llama3\.1|llama3\.2|llama3\.3|mistral/i.test(name);
              return {
                id: name,
                providerId: 'ollama_local',
                label: name,
                supportsToolCalls: supportsTools,
                supportsStructuredOutput: true,
                contextWindow: 32768,
                costHint: 'Local host compute ($0 cloud)',
                available: true,
              };
            });
          }
        } else {
          ollamaStatus = 'error';
          ollamaDetail = `Ollama endpoint returned HTTP ${resp.status}`;
        }
      } catch {
        ollamaStatus = 'unreachable';
        ollamaDetail = 'Ollama server not reachable at configured OLLAMA_BASE_URL';
      } finally {
        clearTimeout(timer);
      }
    }
  }

  const ollamaProvider = {
    id: 'ollama_local',
    label: 'Ollama / Local LLM Endpoint',
    protocol: 'openai_compatible',
    baseUrl: hasOllamaUrl ? `${rawOllamaUrl.replace(/\/+$/, '')}/v1` : '',
    apiKeyEnvVar: 'NONE',
    authModes: ['local_no_auth', 'self_hosted_bridge'],
    noApiKeyHint:
      'Zero API key required. Set OLLAMA_BASE_URL on server or register http://127.0.0.1:11434/v1 via + Add Platform with apiKeyEnvVar = NONE.',
    accountLabel: hasOllamaUrl ? 'Server endpoint (OLLAMA_BASE_URL)' : 'Local / No-Key Ready',
    configured: hasOllamaUrl,
    status: ollamaStatus,
    statusDetail: ollamaDetail,
    isCustom: false,
    models: ollamaModels,
  };

  const serverCustomPlatforms = parseServerCustomPlatforms(env);

  return {
    checkedAtUtc: new Date().toISOString(),
    serverProxyActive: true,
    harnessVersion: '2.0.0-polyglot-react',
    supportsCustomPlatforms: true,
    supportsGoogleAccountIdentity: true,
    supportsLocalNoKeyEndpoints: true,
    supportsSelfHostedAccountBridge: true,
    supportsAddApiLater: true,
    providers: [...resolvedBuiltins, ollamaProvider, ...serverCustomPlatforms],
  };
}

function sendJson(res, statusCode, payload) {
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(JSON.stringify(payload));
}

function readBoundedJsonBody(req, maxBytes = MAX_BODY_BYTES) {
  return new Promise((resolve, reject) => {
    let total = 0;
    let rejected = false;
    const chunks = [];
    req.on('data', (chunk) => {
      if (rejected) return;
      total += chunk.length;
      if (total > maxBytes) {
        rejected = true;
        req.pause();
        reject(Object.assign(new Error('Request body exceeds 256 KB limit'), { statusCode: 413 }));
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (rejected) return;
      try {
        const text = Buffer.concat(chunks).toString('utf8');
        const parsed = text.trim() ? JSON.parse(text) : {};
        resolve(parsed);
      } catch {
        reject(Object.assign(new Error('Malformed JSON payload'), { statusCode: 400 }));
      }
    });
    req.on('error', (err) => {
      if (rejected) return;
      reject(Object.assign(new Error(err?.message || 'Request stream error'), { statusCode: 400 }));
    });
  });
}

function buildPolyglotToolInstructions() {
  const schemaSummary = TOOL_DEFINITIONS.map((t) => {
    const paramNames = Object.keys(t.parameters).join(', ');
    return `- ${t.name}(${paramNames}): ${t.description}`;
  }).join('\n');
  return [
    'AGENTIC HARNESS PROTOCOL:',
    'Available Cairn tools:',
    schemaSummary,
    'If native function calling is supported by your model/adapter, prefer native tool calls.',
    'If you are a reasoning-only, legacy, or local model without native tool_calls, emit tool calls using exact tags:',
    '<cairn_tool_call>{"name":"TOOL_NAME","args":{...}}</cairn_tool_call>',
    'For read-only checks (inspect_approved_context, validate_schedule_slot, validate_plugin_spec), the Cairn harness executes them automatically and feeds verified results back so you can self-correct before finalizing proposals.',
  ].join('\n');
}

function buildSystemInstruction(mode, approvedContextText, usePolyglotPrompt = true) {
  const base = [
    'You are Cairn Assistant inside the Cloud AI Hub.',
    'Follow user privacy boundaries strictly: use ONLY the approved context included in this request.',
    'Never invent unavailable state or ask users for API keys.',
    'When proposing changes to goals/roadmap, reminders, journal selections, or declarative plugins, ALWAYS call the corresponding allowlisted tool instead of claiming edits already occurred.',
    'Never output scripts, HTML, or shell commands.',
  ];
  if (mode === 'rewrite_selection') {
    base.push(
      'The user is requesting a rewrite ONLY for their selected journal text excerpt. Always respond via propose_journal_selection_rewrite with the exact rewrittenText and brief rationale.'
    );
  }
  if (usePolyglotPrompt) {
    base.push(buildPolyglotToolInstructions());
  }
  if (approvedContextText) {
    base.push(`\nApproved User Context (user-reviewed & redacted):\n${approvedContextText}`);
  } else {
    base.push('\nApproved User Context: None shared by user (metadata-minimal mode).');
  }
  return base.join('\n');
}

/**
 * Extracts <think>...</think> blocks cleanly and parses <cairn_tool_call>{...}</cairn_tool_call>
 * or ```cairn-tool ... ``` blocks emitted by reasoning / older / non-function-calling models.
 */
export function extractStructuredCallsAndCleanText(rawText, reasoningContent = '') {
  let working = String(rawText || '');
  const extractedThoughts = [];

  working = working.replace(/<think>([\s\S]*?)<\/think>/gi, (_m, inner) => {
    if (String(inner || '').trim()) extractedThoughts.push(String(inner).trim());
    return '';
  });
  if (typeof reasoningContent === 'string' && reasoningContent.trim()) {
    extractedThoughts.push(reasoningContent.trim());
  }

  const parsedCalls = [];
  const tryParseCallJson = (rawJson, fallbackIdx) => {
    try {
      const parsed = JSON.parse(String(rawJson || '').trim());
      if (parsed && typeof parsed.name === 'string' && ALL_HARNESS_TOOLS.includes(parsed.name)) {
        parsedCalls.push({
          id: `tc_poly_${Date.now()}_${fallbackIdx}`,
          name: parsed.name,
          args: parsed.args && typeof parsed.args === 'object' ? parsed.args : {},
          source: 'polyglot_harness',
        });
        return true;
      }
    } catch {
      // Ignore malformed block cleanly
    }
    return false;
  };

  let idx = 0;
  working = working.replace(/<cairn_tool_call>([\s\S]*?)<\/cairn_tool_call>/gi, (full, inner) => {
    const ok = tryParseCallJson(inner, idx++);
    return ok ? '' : full;
  });

  working = working.replace(/```cairn-tool\s*([\s\S]*?)```/gi, (full, inner) => {
    const ok = tryParseCallJson(inner, idx++);
    return ok ? '' : full;
  });

  const reasoningSummary =
    extractedThoughts.length > 0
      ? extractedThoughts.join('\n').slice(0, 320)
      : '';

  return {
    cleanText: working.trim(),
    toolCalls: parsedCalls,
    reasoningSummary,
  };
}

/**
 * Deterministic read-only verification executed inside the multi-step server harness loop.
 * NEVER modifies persisted state and NEVER leaves Cairn allowlisted read-only checks.
 */
function executeReadOnlyHarnessTool(name, args, approvedContextText) {
  if (name === 'inspect_approved_context') {
    const section = String(args?.section || 'all').toLowerCase();
    const keyword = String(args?.filterKeyword || '').trim().toLowerCase();
    const lines = String(approvedContextText || '')
      .split(/\r?\n/)
      .filter((ln) => ln.trim().length > 0);
    const matching = keyword ? lines.filter((ln) => ln.toLowerCase().includes(keyword)) : lines;
    return {
      ok: true,
      section,
      lineCount: matching.length,
      excerpt: matching.slice(0, 40).join('\n') || '(No approved context shared for this query)',
    };
  }

  if (name === 'validate_schedule_slot') {
    const dateYmd = String(args?.dateYmd || '').trim();
    const timeHm = String(args?.timeHm || '').trim();
    const timezone = String(args?.timezone || '').trim();
    const errors = [];
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dateYmd)) errors.push('dateYmd must match YYYY-MM-DD');
    if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(timeHm)) errors.push('timeHm must match 24h HH:mm');
    try {
      new Intl.DateTimeFormat('en-US', { timeZone: timezone }).format(new Date());
    } catch {
      errors.push(`Invalid IANA timezone '${timezone}'`);
    }
    return { ok: errors.length === 0, errors, normalized: { dateYmd, timeHm, timezone } };
  }

  if (name === 'validate_plugin_spec') {
    const pluginId = String(args?.pluginId || '').trim().toLowerCase();
    const displayName = String(args?.displayName || '').trim();
    const errors = [];
    if (!/^[a-z][a-z0-9-]*(\.[a-z0-9-]+)+$/.test(pluginId)) {
      errors.push('pluginId must be reverse-domain lowercase, e.g. org.cairn.evening-reset');
    }
    if (!displayName) errors.push('displayName is required');
    let nodes = [];
    try {
      nodes = JSON.parse(String(args?.nodesJson || '[]'));
      if (!Array.isArray(nodes) || nodes.length === 0) errors.push('nodesJson must be a non-empty array');
    } catch {
      errors.push('nodesJson must be valid JSON array');
    }
    let caps = [];
    if (args?.requestedCapabilitiesJson) {
      try {
        caps = JSON.parse(String(args.requestedCapabilitiesJson));
      } catch {
        errors.push('requestedCapabilitiesJson must be JSON array');
      }
    }
    const denied = Array.isArray(caps)
      ? caps.filter((c) => /alarms\.write|network|shell|eval|script|webview|storage\.global/i.test(String(c)))
      : [];
    if (denied.length > 0) errors.push(`Forbidden capabilities rejected: ${denied.join(', ')}`);
    return {
      ok: errors.length === 0,
      errors,
      nodeCount: Array.isArray(nodes) ? nodes.length : 0,
    };
  }

  return { ok: false, errors: [`Unknown read-only check '${name}'`] };
}

function mapProviderErrorToHttp(err) {
  const msg = String(err?.message || err || 'AI request failed');
  const status = Number(err?.status || err?.statusCode || 0);
  if (err?.name === 'AbortError' || msg.toLowerCase().includes('abort')) {
    return {
      statusCode: 504,
      code: 'TIMEOUT_OR_CANCELLED',
      retryable: true,
      error: 'Request timed out or was cancelled before the model finished responding.',
    };
  }
  if (status === 401 || status === 403 || msg.includes('PERMISSION_DENIED') || msg.includes('API_KEY_INVALID')) {
    return {
      statusCode: status === 401 ? 401 : 403,
      code: 'AUTH_OR_PERMISSION_ERROR',
      retryable: false,
      error: 'Provider rejected server credentials. Check the server API key in Settings > Secrets.',
    };
  }
  if (status === 429 || msg.includes('RESOURCE_EXHAUSTED') || msg.toLowerCase().includes('quota') || msg.toLowerCase().includes('rate limit')) {
    return {
      statusCode: 429,
      code: 'QUOTA_OR_COST_LIMIT',
      retryable: true,
      error: 'Provider rate limit or quota/billing ceiling reached. Wait briefly or review quota in Settings > Secrets.',
    };
  }
  if (status === 404 || msg.includes('NOT_FOUND')) {
    return {
      statusCode: 404,
      code: 'MODEL_NOT_FOUND',
      retryable: false,
      error: 'Selected model ID is unavailable for this provider endpoint.',
    };
  }
  return {
    statusCode: status >= 400 && status < 600 ? status : 502,
    code: 'UPSTREAM_ERROR',
    retryable: true,
    error: msg.slice(0, 320),
  };
}

function resolveProviderTarget(providerId, customProviderConfig, env = process.env) {
  const builtin = BUILTIN_PLATFORMS.find((p) => p.id === providerId);
  if (builtin) {
    const activeEnv = builtin.envVars.find((k) => typeof env[k] === 'string' && env[k].trim().length > 0);
    const apiKey = activeEnv ? env[activeEnv].trim() : '';
    const baseUrl =
      builtin.baseUrlEnv && typeof env[builtin.baseUrlEnv] === 'string' && isSafeServerBaseUrl(env[builtin.baseUrlEnv])
        ? env[builtin.baseUrlEnv].trim().replace(/\/+$/, '')
        : builtin.baseUrl;
    return {
      found: true,
      id: builtin.id,
      protocol: builtin.protocol,
      baseUrl,
      apiKey,
      missingKeyError: `${builtin.envVars[0]} is not configured on the server.`,
    };
  }

  if (providerId === 'ollama_local') {
    const rawOllama =
      typeof env.OLLAMA_BASE_URL === 'string'
        ? env.OLLAMA_BASE_URL.trim()
        : typeof env.LOCAL_LLM_BASE_URL === 'string'
          ? env.LOCAL_LLM_BASE_URL.trim()
          : '';
    return {
      found: true,
      id: 'ollama_local',
      protocol: 'openai_compatible',
      baseUrl: rawOllama ? `${rawOllama.replace(/\/+$/, '')}/v1` : '',
      rawOllamaUrl: rawOllama ? rawOllama.replace(/\/+$/, '') : '',
      apiKey: '',
      noAuthAllowed: true,
      missingKeyError: 'OLLAMA_BASE_URL is not configured with a valid URL on the server.',
    };
  }

  // Server-configured custom platforms
  const serverCustom = parseServerCustomPlatforms(env).find((c) => c.id === providerId);
  if (serverCustom) {
    const envVar = serverCustom.apiKeyEnvVar;
    const apiKey = envVar && envVar !== 'NONE' && typeof env[envVar] === 'string' ? env[envVar].trim() : '';
    const isLocal = serverCustom.baseUrl.startsWith('http://');
    return {
      found: true,
      id: serverCustom.id,
      protocol: serverCustom.protocol,
      baseUrl: serverCustom.baseUrl,
      apiKey,
      noAuthAllowed: envVar === 'NONE' || isLocal,
      missingKeyError: `${envVar} is not set on server for custom platform '${serverCustom.label}'.`,
    };
  }

  // User-registered non-secret custom platform config (SSRF-safe baseUrl + env-var NAME reference ONLY)
  if (customProviderConfig && typeof customProviderConfig === 'object') {
    const rawBaseUrl = String(customProviderConfig.baseUrl || '').trim().replace(/\/+$/, '');
    if (!isSafeServerBaseUrl(rawBaseUrl)) {
      return {
        found: true,
        invalidConfigError: 'Custom platform baseUrl failed SSRF safety check (must be public https:// or http://localhost / 127.0.0.1 / 10.0.2.2).',
      };
    }
    const envVarName = String(customProviderConfig.apiKeyEnvVar || 'NONE').trim();
    if (!isValidEnvVarReferenceName(envVarName)) {
      return {
        found: true,
        invalidConfigError: 'apiKeyEnvVar must be an environment variable reference name (e.g. MY_AI_KEY or NONE), never a raw key.',
      };
    }
    const protocol =
      customProviderConfig.protocol === 'anthropic_messages' || customProviderConfig.protocol === 'google_gemini'
        ? customProviderConfig.protocol
        : 'openai_compatible';
    const apiKey =
      envVarName && envVarName !== 'NONE' && typeof env[envVarName] === 'string'
        ? env[envVarName].trim()
        : '';
    const isLocalNoAuth = envVarName === 'NONE' || rawBaseUrl.startsWith('http://');
    return {
      found: true,
      id: providerId,
      protocol,
      baseUrl: rawBaseUrl,
      apiKey,
      noAuthAllowed: isLocalNoAuth,
      missingKeyError: `Server secret '${envVarName}' is not set in host environment for custom platform.`,
    };
  }

  return { found: false };
}

async function invokeSingleTurnAdapter({
  target,
  modelId,
  supportsNativeTools,
  systemInstruction,
  turnMessages,
  signal,
  options,
}) {
  const fetchFn = options.fetchImpl || globalThis.fetch;

  if (target.protocol === 'google_gemini') {
    const ai =
      options.geminiClient ||
      new GoogleGenAI({
        apiKey: target.apiKey,
        httpOptions: {
          headers: { 'User-Agent': 'aistudio-build' },
        },
      });
    const geminiContents = turnMessages.map((m) => ({
      role: m.role === 'assistant' ? 'model' : 'user',
      parts: [{ text: String(m.text || '').slice(0, 16000) }],
    }));
    const response = await ai.models.generateContent({
      model: modelId,
      contents: geminiContents,
      config: {
        systemInstruction,
        ...(supportsNativeTools ? { tools: GEMINI_TOOLS } : {}),
        abortSignal: signal,
      },
    });
    const nativeCalls = Array.isArray(response?.functionCalls)
      ? response.functionCalls
          .filter((fc) => fc && ALL_HARNESS_TOOLS.includes(fc.name))
          .map((fc, idx) => ({
            id: fc.id || `tc_gem_${Date.now()}_${idx}`,
            name: fc.name,
            args: fc.args && typeof fc.args === 'object' ? fc.args : {},
            source: 'native_tool_call',
          }))
      : [];
    const parsed = extractStructuredCallsAndCleanText(response?.text || '');
    return {
      text: parsed.cleanText,
      toolCalls: nativeCalls.length > 0 ? nativeCalls : parsed.toolCalls,
      reasoningSummary: parsed.reasoningSummary,
      usedNativeTools: nativeCalls.length > 0,
      usage: response?.usageMetadata || null,
    };
  }

  if (target.protocol === 'anthropic_messages') {
    const endpoint = `${target.baseUrl.replace(/\/+$/, '')}/messages`;
    const body = {
      model: modelId,
      max_tokens: 2048,
      system: systemInstruction,
      ...(supportsNativeTools ? { tools: ANTHROPIC_TOOLS } : {}),
      messages: turnMessages.map((m) => ({
        role: m.role === 'assistant' ? 'assistant' : 'user',
        content: String(m.text || '').slice(0, 16000),
      })),
    };
    const resp = await fetchFn(endpoint, {
      method: 'POST',
      signal,
      headers: {
        'Content-Type': 'application/json',
        ...(target.apiKey ? { 'x-api-key': target.apiKey } : {}),
        'anthropic-version': '2023-06-01',
      },
      body: JSON.stringify(body),
    });
    const json = await resp.json().catch(() => ({}));
    if (!resp.ok) {
      throw Object.assign(new Error(json?.error?.message || `Anthropic HTTP ${resp.status}`), {
        status: resp.status,
      });
    }
    const contentBlocks = Array.isArray(json?.content) ? json.content : [];
    const rawText = contentBlocks
      .filter((b) => b?.type === 'text')
      .map((b) => String(b.text || ''))
      .join('\n');
    const nativeCalls = contentBlocks
      .filter((b) => b?.type === 'tool_use' && ALL_HARNESS_TOOLS.includes(b.name))
      .map((b, idx) => ({
        id: b.id || `tc_ant_${Date.now()}_${idx}`,
        name: b.name,
        args: b.input && typeof b.input === 'object' ? b.input : {},
        source: 'native_tool_call',
      }));
    const parsed = extractStructuredCallsAndCleanText(rawText);
    return {
      text: parsed.cleanText,
      toolCalls: nativeCalls.length > 0 ? nativeCalls : parsed.toolCalls,
      reasoningSummary: parsed.reasoningSummary,
      usedNativeTools: nativeCalls.length > 0,
      usage: json?.usage || null,
    };
  }

  // OpenAI-Compatible Adapter (OpenAI, Qwen/DashScope, DeepSeek, OpenRouter, xAI Grok, Mistral, Groq, Together, Ollama /v1, LM Studio, vLLM, Custom)
  const openaiMessages = [
    { role: 'system', content: systemInstruction },
    ...turnMessages.map((m) => ({
      role: m.role === 'assistant' ? 'assistant' : 'user',
      content: String(m.text || '').slice(0, 16000),
    })),
  ];
  const endpoint = `${target.baseUrl.replace(/\/+$/, '')}/chat/completions`;
  const headers = { 'Content-Type': 'application/json' };
  if (target.apiKey) headers.Authorization = `Bearer ${target.apiKey}`;
  if (target.id === 'openrouter') headers['X-Title'] = 'Cairn Sanctuary';

  const requestBody = {
    model: modelId,
    messages: openaiMessages,
    ...(supportsNativeTools ? { tools: OPENAI_TOOLS, tool_choice: 'auto' } : {}),
  };

  let resp = await fetchFn(endpoint, {
    method: 'POST',
    signal,
    headers,
    body: JSON.stringify(requestBody),
  });

  // Fallback for legacy Ollama binaries lacking /v1/chat/completions
  if (target.id === 'ollama_local' && resp.status === 404 && target.rawOllamaUrl) {
    resp = await fetchFn(`${target.rawOllamaUrl}/api/chat`, {
      method: 'POST',
      signal,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ model: modelId, stream: false, messages: openaiMessages }),
    });
    const legacyJson = await resp.json().catch(() => ({}));
    if (!resp.ok) {
      throw Object.assign(new Error(legacyJson?.error || `Ollama HTTP ${resp.status}`), { status: resp.status });
    }
    const parsed = extractStructuredCallsAndCleanText(legacyJson?.message?.content || '');
    return {
      text: parsed.cleanText,
      toolCalls: parsed.toolCalls,
      reasoningSummary: parsed.reasoningSummary,
      usedNativeTools: false,
      usage: null,
    };
  }

  const json = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    throw Object.assign(
      new Error(json?.error?.message || json?.message || `Provider HTTP ${resp.status}`),
      { status: resp.status }
    );
  }

  const message = json?.choices?.[0]?.message || {};
  const nativeCalls = Array.isArray(message.tool_calls)
    ? message.tool_calls
        .filter((tc) => tc?.function && ALL_HARNESS_TOOLS.includes(tc.function.name))
        .map((tc, idx) => {
          let argsObj = {};
          try {
            argsObj =
              typeof tc.function.arguments === 'string'
                ? JSON.parse(tc.function.arguments)
                : tc.function.arguments || {};
          } catch {
            argsObj = {};
          }
          return {
            id: tc.id || `tc_oai_${Date.now()}_${idx}`,
            name: tc.function.name,
            args: argsObj,
            source: 'native_tool_call',
          };
        })
    : [];

  const parsed = extractStructuredCallsAndCleanText(
    message.content || '',
    message.reasoning_content || ''
  );

  return {
    text: parsed.cleanText,
    toolCalls: nativeCalls.length > 0 ? nativeCalls : parsed.toolCalls,
    reasoningSummary: parsed.reasoningSummary,
    usedNativeTools: nativeCalls.length > 0,
    usage: json?.usage || null,
  };
}

export async function dispatchAiChatCompletion(payload, env = process.env, options = {}) {
  const startedAtMs = Date.now();
  const providerId = String(payload?.providerId || '').trim();
  const modelId = String(payload?.modelId || '').trim();
  const mode = String(payload?.mode || 'chat');
  const approvedContextText =
    typeof payload?.approvedContextText === 'string'
      ? payload.approvedContextText.slice(0, 24000)
      : '';
  const messages = Array.isArray(payload?.messages) ? payload.messages.slice(-24) : [];
  const supportsNativeTools = payload?.supportsToolCalls !== false;

  if (!providerId || !modelId) {
    return {
      statusCode: 400,
      body: { ok: false, code: 'INVALID_REQUEST', retryable: false, error: 'providerId and modelId are required.' },
    };
  }
  if (messages.length === 0) {
    return {
      statusCode: 400,
      body: { ok: false, code: 'INVALID_REQUEST', retryable: false, error: 'At least one message is required.' },
    };
  }

  const target = resolveProviderTarget(providerId, payload?.customProviderConfig, env);
  if (!target.found) {
    return {
      statusCode: 400,
      body: { ok: false, code: 'UNKNOWN_PROVIDER', retryable: false, error: `Unknown provider '${providerId}'.` },
    };
  }
  if (target.invalidConfigError) {
    return {
      statusCode: 400,
      body: { ok: false, code: 'INVALID_CUSTOM_PROVIDER', retryable: false, error: target.invalidConfigError },
    };
  }
  if (!target.apiKey && !target.noAuthAllowed) {
    return {
      statusCode: 503,
      body: {
        ok: false,
        code: 'PROVIDER_NOT_CONFIGURED',
        retryable: false,
        error: target.missingKeyError,
      },
    };
  }
  if (!target.baseUrl) {
    return {
      statusCode: 503,
      body: {
        ok: false,
        code: 'PROVIDER_NOT_CONFIGURED',
        retryable: false,
        error: target.missingKeyError,
      },
    };
  }

  const rawTimeout = Number(payload?.timeoutMs || DEFAULT_TIMEOUT_MS);
  const timeoutMs = Number.isFinite(rawTimeout)
    ? Math.max(MIN_TIMEOUT_MS, Math.min(MAX_TIMEOUT_MS, rawTimeout))
    : DEFAULT_TIMEOUT_MS;

  const controller = new AbortController();
  const externalSignal = options.signal;
  const onExternalAbort = () => controller.abort();
  if (externalSignal) {
    if (externalSignal.aborted) {
      return {
        statusCode: 499,
        body: { ok: false, code: 'CANCELLED', retryable: true, error: 'Request cancelled by user.' },
      };
    }
    externalSignal.addEventListener('abort', onExternalAbort, { once: true });
  }
  const timeoutHandle = setTimeout(() => controller.abort(), timeoutMs);
  const systemInstruction = buildSystemInstruction(mode, approvedContextText, true);

  try {
    const workingMessages = [...messages];
    const readOnlyChecks = [];
    const collectedProposals = [];
    let finalText = '';
    let reasoningSummary = '';
    let toolCallsMode = 'none';
    let lastUsage = null;
    let stepsExecuted = 0;

    for (let step = 1; step <= MAX_HARNESS_STEPS; step += 1) {
      stepsExecuted = step;
      const result = await invokeSingleTurnAdapter({
        target,
        modelId,
        supportsNativeTools,
        systemInstruction,
        turnMessages: workingMessages,
        signal: controller.signal,
        options,
      });

      if (result.usage) lastUsage = result.usage;
      if (result.reasoningSummary) reasoningSummary = result.reasoningSummary;

      const readCalls = result.toolCalls.filter((tc) => READONLY_HARNESS_TOOLS.includes(tc.name));
      const writeProposals = result.toolCalls.filter((tc) => ALLOWED_AGENT_TOOLS.includes(tc.name));

      if (result.toolCalls.length > 0) {
        toolCallsMode = result.usedNativeTools ? 'native_function_calling' : 'polyglot_structured_harness';
      }

      if (writeProposals.length > 0) {
        for (const wp of writeProposals) {
          collectedProposals.push({
            id: wp.id,
            name: wp.name,
            args: wp.args,
          });
        }
      }

      if (readCalls.length > 0 && step < MAX_HARNESS_STEPS && writeProposals.length === 0) {
        const observations = readCalls.map((rc) => {
          const outcome = executeReadOnlyHarnessTool(rc.name, rc.args, approvedContextText);
          readOnlyChecks.push({ tool: rc.name, ok: outcome.ok, step });
          return `[Tool Result: ${rc.name}] ${JSON.stringify(outcome)}`;
        });
        workingMessages.push({
          role: 'assistant',
          text:
            result.text ||
            `Running verification checks: ${readCalls.map((c) => c.name).join(', ')}`,
        });
        workingMessages.push({
          role: 'user',
          text: `${observations.join('\n')}\nContinue and finalize your concise answer or call an allowlisted proposal tool now.`,
        });
        continue;
      }

      finalText = result.text;
      break;
    }

    const replyText =
      finalText.length > 0
        ? finalText
        : collectedProposals.length > 0
          ? 'Prepared a structured action proposal below. Please review details and approve before anything changes.'
          : 'No response text returned by provider.';

    return {
      statusCode: 200,
      body: {
        ok: true,
        providerId,
        modelId,
        replyText,
        toolCalls: collectedProposals,
        hiddenReasoningTransferred: false,
        harnessTrace: {
          adapterProtocol: target.protocol,
          toolCallsMode,
          stepsExecuted,
          readOnlyChecks,
          reasoningSummary: reasoningSummary || null,
          usage: lastUsage,
          latencyMs: Date.now() - startedAtMs,
        },
      },
    };
  } catch (err) {
    const mapped = mapProviderErrorToHttp(err);
    return {
      statusCode: mapped.statusCode,
      body: {
        ok: false,
        code: mapped.code,
        retryable: mapped.retryable,
        error: mapped.error,
      },
    };
  } finally {
    clearTimeout(timeoutHandle);
    if (externalSignal) {
      externalSignal.removeEventListener('abort', onExternalAbort);
    }
  }
}

export async function handleAiGatewayRequest(req, res, options = {}) {
  const cleanUrl = String(req.url || '').split('?')[0];
  if (cleanUrl === '/api/ai/providers') {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      sendJson(res, 405, { ok: false, code: 'METHOD_NOT_ALLOWED', error: 'Use GET for /api/ai/providers' });
      return true;
    }
    const snapshot = await resolveConfiguredProvidersSnapshot(options.env || process.env, options);
    if (req.method === 'HEAD') {
      res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
      res.end();
      return true;
    }
    sendJson(res, 200, snapshot);
    return true;
  }

  if (cleanUrl === '/api/ai/chat') {
    if (req.method !== 'POST') {
      sendJson(res, 405, { ok: false, code: 'METHOD_NOT_ALLOWED', error: 'Use POST for /api/ai/chat' });
      return true;
    }
    const ac = new AbortController();
    req.on('close', () => {
      if (!res.writableEnded) ac.abort();
    });
    try {
      const payload = await readBoundedJsonBody(req);
      const result = await dispatchAiChatCompletion(payload, options.env || process.env, {
        ...options,
        signal: ac.signal,
      });
      if (!res.writableEnded) {
        sendJson(res, result.statusCode, result.body);
      }
    } catch (err) {
      const status = Number(err?.statusCode || 400);
      if (!res.writableEnded) {
        sendJson(res, status, {
          ok: false,
          code: status === 413 ? 'PAYLOAD_TOO_LARGE' : 'BAD_REQUEST',
          retryable: false,
          error: err?.message || 'Invalid AI request payload',
        });
      }
    }
    return true;
  }

  return false;
}
