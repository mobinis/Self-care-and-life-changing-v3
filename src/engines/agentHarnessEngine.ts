import {
  findTimelineGaps,
  formatMinutes,
  parseTimeToMinutes,
  todayStr,
} from './scienceAndSky';
import type { AppState } from '../types';

export type AgentFlightMode = 'FREEFALL' | 'OPENSKY' | 'SPACEDIVE';

export type AgentRoleId =
  | 'planner'
  | 'daily_coach'
  | 'habit_debugger'
  | 'learning_companion'
  | 'plugin_architect'
  | 'safe_auditor';

export type AgentSquadId = 'plan_audit' | 'deep_study' | 'plugin_build' | 'whole_life';

export type OAuthSupportStatus =
  | 'SUPPORTED_PKCE'
  | 'SUPPORTED_BRIDGE'
  | 'SUPPORTED_SHARE'
  | 'SUPPORTED_BYOK'
  | 'TOS_RESTRICTED';

export interface AgentRolePreset {
  id: AgentRoleId;
  label: string;
  shortLabel: string;
  description: string;
  recommendedFlightMode: AgentFlightMode;
  readOnly?: boolean;
  systemInstruction: string;
}

export interface AgentSquadPreset {
  id: AgentSquadId;
  label: string;
  shortLabel: string;
  description: string;
  roles: AgentRoleId[];
}

export interface OAuthProviderPolicy {
  id: string;
  providerName: string;
  status: OAuthSupportStatus;
  badge: string;
  summary: string;
  recommendedWorkaround: string;
  hasFreeTier: boolean;
}

export interface ByokProviderPreset {
  id: string;
  label: string;
  baseUrl: string;
  defaultModel: string;
  freeModelHint: string;
  docsUrl: string;
}

export interface CliLaunchRecipe {
  id: string;
  title: string;
  subtitle: string;
  command: string;
  defaultUrl: string;
}

export interface McpToolDef {
  name: string;
  title: string;
  description: string;
  risk: 'READ' | 'WRITE';
  category: 'Schedule' | 'Habits' | 'Recall' | 'Guardrails' | 'Plugins';
  schemaHint: string;
}

export interface ParsedToolInvocation {
  toolName: string;
  args: Record<string, unknown>;
  source: 'json' | 'hermes_xml' | 'json_rpc';
}

export interface AgentStepTrace {
  stepIndex: number;
  phase: 'inspect' | 'propose' | 'execute' | 'audit' | 'blocked';
  toolName: string;
  summary: string;
  ok: boolean;
}

export interface AgentProposal {
  id: string;
  toolName: string;
  title: string;
  summary: string;
  args: Record<string, unknown>;
  argsJson: string;
  roleId: AgentRoleId;
  createdAt: number;
}

export interface AgentExecutedAction {
  id: string;
  toolName: string;
  summary: string;
  createdAt: number;
  undoKind?: 'delete_block' | 'delete_habit' | 'toggle_habit' | 'none';
  undoTargetId?: string;
}

export interface DeniedActionFeedback {
  proposalId: string;
  toolName: string;
  userReason: string;
  timestampMs: number;
}

export interface AgentTurnMessage {
  id: string;
  role: 'user' | 'assistant' | 'system';
  title?: string;
  text: string;
  flightMode?: AgentFlightMode;
  providerLabel?: string;
  modelId?: string;
  traceSteps?: AgentStepTrace[];
  proposalIds?: string[];
  timestampMs: number;
}

export type HarnessCliAction =
  | { kind: 'show_help' }
  | { kind: 'show_status' }
  | { kind: 'list_tools'; query: string }
  | { kind: 'run_squad'; squadId: AgentSquadId; prompt: string }
  | { kind: 'trigger_oauth' }
  | { kind: 'configure_server'; url: string }
  | { kind: 'probe_server' }
  | { kind: 'dry_run_mcp'; toolName: string; args: Record<string, unknown> }
  | { kind: 'export_config'; target: 'opencode' | 'mcp' | 'a2a' }
  | { kind: 'clear_thread' }
  | { kind: 'show_message'; title: string; body: string }
  | { kind: 'forward_to_agent'; prompt: string };

export const CALLBACK_SCHEME = 'cairn';
export const CALLBACK_HOST = 'auth';
export const CALLBACK_PATH = '/callback';
export const DEFAULT_CALLBACK_URL = `${CALLBACK_SCHEME}://${CALLBACK_HOST}${CALLBACK_PATH}`;
export const OPENROUTER_AUTH_ENDPOINT = 'https://openrouter.ai/auth';
export const OPENROUTER_TOKEN_ENDPOINT = 'https://openrouter.ai/api/v1/auth/keys';
const SAFE_OAUTH_CODE_REGEX = /^[A-Za-z0-9._~-]{8,512}$/;

export const AGENT_FLIGHT_MODES: Array<{
  id: AgentFlightMode;
  label: string;
  summary: string;
}> = [
  {
    id: 'FREEFALL',
    label: 'Freefall',
    summary: 'Auto-runs low-risk additions while keeping hard alarms immutable.',
  },
  {
    id: 'OPENSKY',
    label: 'OpenSky',
    summary: 'Reads live state freely and stages every change in Queue for approval.',
  },
  {
    id: 'SPACEDIVE',
    label: 'Spacedive',
    summary: 'Read-only analysis & coaching. Zero mutations staged or executed.',
  },
];

export const AGENT_ROLE_PRESETS: AgentRolePreset[] = [
  {
    id: 'planner',
    label: 'Day Planner',
    shortLabel: 'Planner',
    description: 'Builds realistic time-blocked plans around your free windows and energy.',
    recommendedFlightMode: 'OPENSKY',
    systemInstruction:
      'Act as a calm daily planner. Inspect free windows, active habits, and deadlines before proposing time blocks. Keep plans realistic with recovery buffers.',
  },
  {
    id: 'daily_coach',
    label: 'Daily Coach',
    shortLabel: 'Coach',
    description: 'Helps pick your single highest-leverage next step with zero guilt.',
    recommendedFlightMode: 'FREEFALL',
    systemInstruction:
      'Act as a grounded personal coach. Recommend one concrete next step and keep minimum-viable-day options visible when energy is low.',
  },
  {
    id: 'habit_debugger',
    label: 'Habit Debugger',
    shortLabel: 'Habits',
    description: 'Spots friction, cue breaks, and oversized habits — suggests tiny repairs.',
    recommendedFlightMode: 'SPACEDIVE',
    systemInstruction:
      'Diagnose habit friction using cue, craving, response, and reward mechanics. Inspect streaks and life systems, then propose smaller fallback anchors.',
  },
  {
    id: 'learning_companion',
    label: 'Learning Companion',
    shortLabel: 'Learn',
    description: 'Connects Feynman notes, due spaced-repetition cards, and study blocks.',
    recommendedFlightMode: 'OPENSKY',
    systemInstruction:
      'Help the learner practice active recall, break tricky topics into plain-language summaries, and schedule focused recall blocks.',
  },
  {
    id: 'plugin_architect',
    label: 'Plugin Architect',
    shortLabel: 'Builder',
    description: 'Designs interactive Studio V3 plugin screens, forms, metrics, and MCP tools.',
    recommendedFlightMode: 'OPENSKY',
    systemInstruction:
      'Act as Cairn Studio V3 Plugin Architect. Output safe declarative JSON blueprints only; never emit JavaScript, Kotlin, HTML, or shell commands.',
  },
  {
    id: 'safe_auditor',
    label: 'Safe Auditor',
    shortLabel: 'Audit',
    description: 'Read-only analyst across Today, Goals, Systems, and Plugins. Never mutates data.',
    recommendedFlightMode: 'SPACEDIVE',
    readOnly: true,
    systemInstruction:
      'Operate strictly read-only. Inspect cross-hub data, identify gaps or overloaded days, and provide a concise action checklist without calling mutating tools.',
  },
];

export const AGENT_SQUAD_PRESETS: AgentSquadPreset[] = [
  {
    id: 'plan_audit',
    label: 'Plan & Audit Squad',
    shortLabel: 'Plan+Audit',
    description:
      'Planner builds your schedule, Habit Debugger checks friction, Safe Auditor verifies safety & realism.',
    roles: ['planner', 'habit_debugger', 'safe_auditor'],
  },
  {
    id: 'deep_study',
    label: 'Study Squad',
    shortLabel: 'Study',
    description:
      'Learning Companion reviews recall gaps, Planner slots focused blocks, Safe Auditor guards rest buffers.',
    roles: ['learning_companion', 'planner', 'safe_auditor'],
  },
  {
    id: 'plugin_build',
    label: 'Plugin Builder Squad',
    shortLabel: 'Builder',
    description:
      'Plugin Architect drafts a Studio V3 blueprint, Safe Auditor verifies permissions and zero unsafe patterns.',
    roles: ['plugin_architect', 'safe_auditor'],
  },
  {
    id: 'whole_life',
    label: 'Whole-Life Council',
    shortLabel: 'Council',
    description:
      'Coach picks the lever, Habit Debugger removes friction, Planner places time blocks, Safe Auditor synthesizes.',
    roles: ['daily_coach', 'habit_debugger', 'planner', 'safe_auditor'],
  },
];

export const OPENROUTER_RECOMMENDED_MODELS: Array<{ id: string; label: string }> = [
  { id: 'meta-llama/llama-3.3-70b-instruct:free', label: 'Llama 3.3 70B (Free · Strong Tool Calls)' },
  { id: 'qwen/qwen-2.5-72b-instruct:free', label: 'Qwen 2.5 72B (Free · Multilingual)' },
  { id: 'deepseek/deepseek-chat-v3-0324:free', label: 'DeepSeek V3 (Free · Deep Reasoning)' },
  { id: 'mistralai/mistral-small-3.1-24b-instruct:free', label: 'Mistral Small 3.1 (Free · Fast)' },
  { id: 'google/gemini-2.0-flash-exp:free', label: 'Gemini 2.0 Flash (Free · Experimental)' },
  { id: 'anthropic/claude-3.7-sonnet', label: 'Claude 3.7 Sonnet (Paid Credits)' },
  { id: 'openai/gpt-4o-mini', label: 'GPT-4o Mini (Low Cost Credits)' },
];

export const BYOK_PRESETS: ByokProviderPreset[] = [
  {
    id: 'openrouter',
    label: 'OpenRouter',
    baseUrl: 'https://openrouter.ai/api',
    defaultModel: 'meta-llama/llama-3.3-70b-instruct:free',
    freeModelHint: 'Supports 1-tap OAuth PKCE & 75+ free/paid models',
    docsUrl: 'https://openrouter.ai/keys',
  },
  {
    id: 'groq',
    label: 'Groq (Free Tier)',
    baseUrl: 'https://api.groq.com/openai',
    defaultModel: 'llama-3.3-70b-versatile',
    freeModelHint: 'Generous free tier, ultra-fast tool calling',
    docsUrl: 'https://console.groq.com/keys',
  },
  {
    id: 'deepseek',
    label: 'DeepSeek',
    baseUrl: 'https://api.deepseek.com',
    defaultModel: 'deepseek-chat',
    freeModelHint: 'Very low token cost, strong planning',
    docsUrl: 'https://platform.deepseek.com/api_keys',
  },
  {
    id: 'mistral',
    label: 'Mistral AI',
    baseUrl: 'https://api.mistral.ai',
    defaultModel: 'mistral-small-latest',
    freeModelHint: 'Free Experiment tier available',
    docsUrl: 'https://console.mistral.ai/api-keys',
  },
  {
    id: 'together',
    label: 'Together AI',
    baseUrl: 'https://api.together.xyz',
    defaultModel: 'meta-llama/Llama-3.3-70B-Instruct-Turbo',
    freeModelHint: 'Open-source models at fast throughput',
    docsUrl: 'https://api.together.xyz/settings/api-keys',
  },
  {
    id: 'fireworks',
    label: 'Fireworks AI',
    baseUrl: 'https://api.fireworks.ai/inference',
    defaultModel: 'accounts/fireworks/models/llama-v3p3-70b-instruct',
    freeModelHint: 'Strong function calling on open weights',
    docsUrl: 'https://fireworks.ai/account/api-keys',
  },
  {
    id: 'xai',
    label: 'xAI Grok',
    baseUrl: 'https://api.x.ai',
    defaultModel: 'grok-2-latest',
    freeModelHint: 'OpenAI-compatible endpoint',
    docsUrl: 'https://console.x.ai',
  },
];

export const PROVIDER_OAUTH_POLICY_MATRIX: OAuthProviderPolicy[] = [
  {
    id: 'openrouter_pkce',
    providerName: 'OpenRouter',
    status: 'SUPPORTED_PKCE',
    badge: '1-Tap OAuth PKCE',
    summary:
      'Officially supports public-client OAuth 2.0 PKCE (S256). On Android, issues a scoped key inside Keystore-encrypted vault.',
    recommendedWorkaround:
      'Sign in with OpenRouter to unlock :free models and 75+ paid models with zero manual key copying.',
    hasFreeTier: true,
  },
  {
    id: 'opencode_goose_bridge',
    providerName: 'OpenCode / Goose / OpenHands',
    status: 'SUPPORTED_BRIDGE',
    badge: 'CLI Client Bridge',
    summary:
      'Connect Cairn directly to your own open-source agent server running locally (adb reverse / localhost) or over Tailscale Serve HTTPS.',
    recommendedWorkaround:
      'Run `opencode serve --port 4096` on your computer and connect in the Connect tab.',
    hasFreeTier: true,
  },
  {
    id: 'zero_api_share',
    providerName: 'ChatGPT / Claude / Gemini Apps',
    status: 'SUPPORTED_SHARE',
    badge: 'Zero-API Share',
    summary:
      'Use the consumer AI apps you already signed into via Share / Copy — paste replies back to trigger verified MCP tool calls.',
    recommendedWorkaround: '100% ToS-compliant, zero keys, zero suspension risk.',
    hasFreeTier: true,
  },
  {
    id: 'byok_keys',
    providerName: 'Gemini AI Studio / Groq / Mistral / OpenAI / Anthropic',
    status: 'SUPPORTED_BYOK',
    badge: 'Official BYOK Key',
    summary:
      'Standard developer API keys. On Android stored in Keystore-encrypted vault; in browser preview keep keys optional or use Zero-API Share.',
    recommendedWorkaround:
      'Send headers directly to the provider with no middleman server.',
    hasFreeTier: true,
  },
  {
    id: 'anthropic_consumer_oauth',
    providerName: 'Anthropic Claude Subscription OAuth',
    status: 'TOS_RESTRICTED',
    badge: 'Restricted by ToS',
    summary:
      'Anthropic blocks extracting Claude Free/Pro/Max/Claude Code OAuth tokens for third-party agent harnesses and may revoke tokens or accounts.',
    recommendedWorkaround:
      'Use OpenRouter OAuth, an official Anthropic API key, or the Zero-API Share Round-Trip.',
    hasFreeTier: false,
  },
  {
    id: 'gemini_cli_oauth',
    providerName: 'Google Gemini CLI / Code Assist OAuth',
    status: 'TOS_RESTRICTED',
    badge: 'Restricted by ToS',
    summary:
      'Google prohibits piggybacking Gemini CLI consumer OAuth credentials inside unauthorized third-party software (triggers automated service disables).',
    recommendedWorkaround:
      'Use a free Google AI Studio API key (`x-goog-api-key`) or OpenRouter OAuth.',
    hasFreeTier: false,
  },
];

export const CLI_LAUNCH_RECIPES: CliLaunchRecipe[] = [
  {
    id: 'opencode_usb',
    title: 'OpenCode Server (USB)',
    subtitle: 'Full CLI coding & multi-agent harness over USB',
    command: 'opencode serve --port 4096 --hostname 127.0.0.1\nadb reverse tcp:4096 tcp:4096',
    defaultUrl: 'http://127.0.0.1:4096',
  },
  {
    id: 'opencode_tailscale',
    title: 'OpenCode (Tailscale HTTPS)',
    subtitle: 'Reach your PC agent securely from any Wi-Fi or cellular',
    command:
      'opencode serve --port 4096 --hostname 127.0.0.1\ntailscale serve https / http://127.0.0.1:4096',
    defaultUrl: 'https://your-machine.tailnet.ts.net',
  },
  {
    id: 'goose_acp',
    title: 'Goose Agent (MCP + ACP)',
    subtitle: 'Linux Foundation open-source agent with 70+ MCP extensions',
    command: 'goose acp\n# Or expose web/HTTP gateway behind Tailscale Serve HTTPS',
    defaultUrl: 'https://your-machine.tailnet.ts.net',
  },
  {
    id: 'ollama_usb',
    title: 'Ollama Local Models',
    subtitle: 'Zero-cost offline open weights with function calling',
    command: 'ollama serve\nollama pull llama3.2\nadb reverse tcp:11434 tcp:11434',
    defaultUrl: 'http://127.0.0.1:11434',
  },
];

export const MCP_TOOL_CATALOG: McpToolDef[] = [
  {
    name: 'inspect_today_overview',
    title: 'Inspect Today Overview',
    description: 'Read scheduled blocks, habits done/open, due recall cards, and energy mode.',
    risk: 'READ',
    category: 'Schedule',
    schemaHint: '{}',
  },
  {
    name: 'find_free_time_windows',
    title: 'Find Free Time Windows',
    description: 'Find open timeline gaps of at least `minMinutes` inside today’s waking window.',
    risk: 'READ',
    category: 'Schedule',
    schemaHint: '{"minMinutes": 30}',
  },
  {
    name: 'inspect_life_systems',
    title: 'Inspect Life Systems',
    description: 'List active systems with Minimum / Standard / Stretch scopes and streaks.',
    risk: 'READ',
    category: 'Habits',
    schemaHint: '{}',
  },
  {
    name: 'inspect_due_recall',
    title: 'Inspect Due Recall',
    description: 'List Feynman / SM-2 cards currently due for active retrieval.',
    risk: 'READ',
    category: 'Recall',
    schemaHint: '{}',
  },
  {
    name: 'inspect_guardrails',
    title: 'Inspect Guardrails & Alarms',
    description: 'Check anti-goals, streaks, and hard-alarm immutability constraints.',
    risk: 'READ',
    category: 'Guardrails',
    schemaHint: '{}',
  },
  {
    name: 'inspect_plugins',
    title: 'Inspect Offline Plugins',
    description: 'Show installed declarative plugin bundles and their current run counts.',
    risk: 'READ',
    category: 'Plugins',
    schemaHint: '{}',
  },
  {
    name: 'create_time_block',
    title: 'Create Time Block',
    description: 'Stage or create a calm time block on today’s timeline.',
    risk: 'WRITE',
    category: 'Schedule',
    schemaHint: '{"title": "Deep Study", "durationMinutes": 30, "category": "learning"}',
  },
  {
    name: 'add_habit',
    title: 'Add Daily Habit',
    description: 'Stage or create a tiny daily anchor with cue and pillar.',
    risk: 'WRITE',
    category: 'Habits',
    schemaHint: '{"name": "5m Evening Stretch", "pillar": "body", "cue": "After dinner"}',
  },
  {
    name: 'modify_hard_alarm',
    title: 'Modify Hard Alarm (Blocked)',
    description: 'Hard wake-up/medicine alarms are unconditionally protected from AI changes.',
    risk: 'WRITE',
    category: 'Guardrails',
    schemaHint: '{"alarmId": "..."}',
  },
];

export const HARNESS_CLI_HELP = `Available Cairn Harness CLI commands:
/help — list all commands
/status — show active provider, mode, tool count & OAuth state
/tools [query] — list matching MCP tools
/squad <plan_audit|deep_study|plugin_build|whole_life> <goal> — run multi-agent squad
/oauth — start OpenRouter 1-tap OAuth PKCE preview
/server <url> — set OpenCode / Ollama / local endpoint URL
/connect — test reachability of configured harness server
/mcp <tool_name> [json_args] — dry-run a read-only MCP tool
/export <opencode|mcp|a2a> — copy open-source config JSON
/clear — clear thread and staged queue`;

export function exceedsJsonNestingDepth(raw: string, maxDepth = 12): boolean {
  let depth = 0;
  let inString = false;
  let escaped = false;
  for (let i = 0; i < raw.length; i++) {
    const ch = raw[i];
    if (inString) {
      if (escaped) escaped = false;
      else if (ch === '\\') escaped = true;
      else if (ch === '"') inString = false;
      continue;
    }
    if (ch === '"') {
      inString = true;
    } else if (ch === '{' || ch === '[') {
      depth++;
      if (depth > maxDepth) return true;
    } else if (ch === '}' || ch === ']') {
      depth = Math.max(0, depth - 1);
    }
  }
  return false;
}

function ipv4ToUint32(octets: readonly [number, number, number, number]): number {
  return (((octets[0] << 24) | (octets[1] << 16) | (octets[2] << 8) | octets[3]) >>> 0);
}

function inIpv4Cidr(addr: number, base: readonly [number, number, number, number], prefix: number): boolean {
  const mask = prefix === 0 ? 0 : (0xffffffff << (32 - prefix)) >>> 0;
  return (addr & mask) === (ipv4ToUint32(base) & mask);
}

const BLOCKED_IPV4_RANGES: ReadonlyArray<readonly [readonly [number, number, number, number], number]> = [
  [[0, 0, 0, 0], 8], // RFC 1122 "this host on this network"
  [[10, 0, 0, 0], 8], // RFC 1918 private
  [[100, 64, 0, 0], 10], // RFC 6598 CGNAT (raw Tailscale IPs; use HTTPS *.ts.net instead)
  [[127, 0, 0, 0], 8], // RFC 1122 loopback
  [[169, 254, 0, 0], 16], // RFC 3927 link-local & cloud metadata
  [[172, 16, 0, 0], 12], // RFC 1918 private
  [[192, 0, 0, 0], 24], // RFC 6890 IETF protocol assignments
  [[192, 0, 2, 0], 24], // RFC 5737 TEST-NET-1 documentation
  [[192, 88, 99, 0], 24], // RFC 7526 6to4 relay anycast
  [[192, 168, 0, 0], 16], // RFC 1918 private
  [[198, 18, 0, 0], 15], // RFC 2544 benchmarking
  [[198, 51, 100, 0], 24], // RFC 5737 TEST-NET-2 documentation
  [[203, 0, 113, 0], 24], // RFC 5737 TEST-NET-3 documentation
  [[224, 0, 0, 0], 4], // RFC 5771 multicast
  [[240, 0, 0, 0], 4], // RFC 1112 reserved & 255.255.255.255 broadcast
];

/** Parses ONLY strict canonical dotted-decimal IPv4 (no leading zeros, hex, octal, shorthand, or trailing dot). */
function parseCanonicalIpv4(rawHost: string): readonly [number, number, number, number] | null {
  const parts = rawHost.split('.');
  if (parts.length !== 4) return null;
  const out: number[] = [];
  for (const part of parts) {
    if (!/^(0|[1-9]\d{0,2})$/.test(part)) return null;
    const n = Number(part);
    if (!Number.isInteger(n) || n < 0 || n > 255) return null;
    out.push(n);
  }
  return [out[0], out[1], out[2], out[3]];
}

/** True if rawHost looks like an alternative/malformed IPv4 encoding (decimal int, hex, octal, shorthand, trailing dot numeric). */
function isNumericLikeHost(rawHost: string): boolean {
  const stripped = rawHost.replace(/\.+$/, '');
  if (!stripped) return true;
  const labels = stripped.split('.');
  return labels.length > 0 && labels.every((lbl) => /^(0x[0-9a-f]+|\d+)$/i.test(lbl));
}

/** Parses an RFC 4291 IPv6 literal (without outer brackets) into 8 x 16-bit hextets. Rejects zone IDs. */
function parseCanonicalIpv6(rawLiteral: string): number[] | null {
  if (!rawLiteral || rawLiteral.includes('%')) return null;
  const doubleColons = rawLiteral.split('::');
  if (doubleColons.length > 2) return null;

  const parseSide = (side: string, allowEmbeddedIpv4: boolean): number[] | null => {
    if (!side) return [];
    const tokens = side.split(':');
    const out: number[] = [];
    for (let i = 0; i < tokens.length; i++) {
      const tok = tokens[i];
      if (!tok) return null;
      if (tok.includes('.')) {
        if (!allowEmbeddedIpv4 || i !== tokens.length - 1) return null;
        const v4 = parseCanonicalIpv4(tok);
        if (!v4) return null;
        out.push(((v4[0] << 8) | v4[1]) & 0xffff, ((v4[2] << 8) | v4[3]) & 0xffff);
      } else {
        if (!/^[0-9a-f]{1,4}$/i.test(tok)) return null;
        out.push(Number.parseInt(tok, 16));
      }
    }
    return out;
  };

  if (doubleColons.length === 1) {
    const full = parseSide(doubleColons[0], true);
    return full && full.length === 8 ? full : null;
  }
  const left = parseSide(doubleColons[0], false);
  const right = parseSide(doubleColons[1], true);
  if (!left || !right) return null;
  const missing = 8 - (left.length + right.length);
  if (missing < 1) return null;
  return [...left, ...new Array<number>(missing).fill(0), ...right];
}

function isBlockedIpv6Hextets(h: readonly number[]): boolean {
  const isAllZeroPrefix6 = h[0] === 0 && h[1] === 0 && h[2] === 0 && h[3] === 0 && h[4] === 0 && h[5] === 0;
  // ::/128 unspecified
  if (isAllZeroPrefix6 && h[6] === 0 && h[7] === 0) return true;
  // ::/96 deprecated IPv4-compatible (excluding ::1 loopback handled earlier)
  if (isAllZeroPrefix6) return true;
  // ::ffff:0:0/96 IPv4-mapped IPv6
  if (h[0] === 0 && h[1] === 0 && h[2] === 0 && h[3] === 0 && h[4] === 0 && h[5] === 0xffff) return true;
  // 64:ff9b::/96 and 64:ff9b:1::/48 NAT64
  if (h[0] === 0x0064 && h[1] === 0xff9b && ((h[2] === 0 && h[3] === 0 && h[4] === 0 && h[5] === 0) || h[2] === 1)) {
    return true;
  }
  // 100::/64 discard-only
  if (h[0] === 0x0100 && h[1] === 0 && h[2] === 0 && h[3] === 0) return true;
  // 2001::/32 Teredo
  if (h[0] === 0x2001 && h[1] === 0x0000) return true;
  // 2001:2::/48 benchmarking
  if (h[0] === 0x2001 && h[1] === 0x0002 && h[2] === 0x0000) return true;
  // 2001:db8::/32 documentation
  if (h[0] === 0x2001 && h[1] === 0x0db8) return true;
  // 2002::/16 6to4
  if (h[0] === 0x2002) return true;
  // fc00::/7 unique local addresses (fc00..fdff)
  if ((h[0] & 0xfe00) === 0xfc00) return true;
  // fe80::/10 link-local (fe80..febf)
  if ((h[0] & 0xffc0) === 0xfe80) return true;
  // fec0::/10 deprecated site-local (fec0..feff)
  if ((h[0] & 0xffc0) === 0xfec0) return true;
  // ff00::/8 multicast
  if ((h[0] & 0xff00) === 0xff00) return true;
  return false;
}

function isIpv6Loopback(h: readonly number[]): boolean {
  return (
    h[0] === 0 &&
    h[1] === 0 &&
    h[2] === 0 &&
    h[3] === 0 &&
    h[4] === 0 &&
    h[5] === 0 &&
    h[6] === 0 &&
    h[7] === 1
  );
}

/**
 * Validates an AI harness server URL before issuing browser fetch requests.
 *
 * Security note: Browsers cannot inspect DNS resolution results or pin IPs at connect time,
 * so DNS rebinding cannot be defeated purely in client JS. Always pair this check with
 * `redirect: 'error'`, `credentials: 'omit'`, and HTTPS (e.g., Tailscale Serve `*.ts.net`)
 * or explicit localhost loopback (`127.0.0.1` / `localhost` / `[::1]`).
 */
export function isSafeServerBaseUrl(raw: string): { ok: boolean; reason?: string; normalized?: string } {
  const clean = raw.trim().replace(/\/+$/, '');
  if (!clean) return { ok: false, reason: 'URL cannot be empty.' };
  if (/[\u0000-\u001f\u007f]/.test(clean)) {
    return { ok: false, reason: 'Control characters are not allowed in URL.' };
  }
  let parsed: URL;
  try {
    parsed = new URL(clean);
  } catch {
    return { ok: false, reason: 'Invalid URL format.' };
  }
  if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
    return { ok: false, reason: 'Only http:// (localhost) or https:// endpoints are allowed.' };
  }
  if (parsed.username || parsed.password) {
    return { ok: false, reason: 'Embedded URL credentials are not allowed.' };
  }
  const rawAuthority = clean.replace(/^https?:\/\//i, '').split(/[/?#]/)[0] ?? '';
  if (!rawAuthority || rawAuthority.includes('@')) {
    return { ok: false, reason: 'Embedded URL credentials or empty host are not allowed.' };
  }
  const rawHostNoPort = rawAuthority.startsWith('[')
    ? rawAuthority.slice(0, rawAuthority.indexOf(']') + 1)
    : rawAuthority.split(':')[0] ?? '';
  const rawHostLower = rawHostNoPort.toLowerCase();
  const parsedHostLower = parsed.hostname.toLowerCase();

  // Reject any trailing-dot form on numeric hosts or localhost/internal domains.
  const hasTrailingDot = rawHostLower.endsWith('.') || parsedHostLower.endsWith('.');
  const normalizedDomain = parsedHostLower.replace(/\.+$/, '');

  const isLocalhostName =
    normalizedDomain === 'localhost' || normalizedDomain.endsWith('.localhost');
  if (isLocalhostName) {
    if (hasTrailingDot || normalizedDomain !== 'localhost') {
      return {
        ok: false,
        reason: 'Trailing-dot localhost names and localhost subdomains are blocked; use exact http://localhost or http://127.0.0.1.',
      };
    }
    return { ok: true, normalized: clean };
  }

  // IPv6 bracketed literal classification (strict 8-hextet parser)
  if (rawHostLower.startsWith('[') || parsedHostLower.startsWith('[')) {
    if (!rawHostLower.startsWith('[') || !rawHostLower.endsWith(']')) {
      return { ok: false, reason: 'Malformed IPv6 host literal.' };
    }
    const rawLiteral = rawHostLower.slice(1, -1);
    const hextets = parseCanonicalIpv6(rawLiteral);
    if (!hextets) {
      return { ok: false, reason: 'Invalid or zoned IPv6 host literal.' };
    }
    if (isIpv6Loopback(hextets)) {
      return { ok: true, normalized: clean };
    }
    if (isBlockedIpv6Hextets(hextets)) {
      return { ok: false, reason: 'Private, link-local, multicast, documentation, NAT64, or mapped IPv6 endpoints are blocked.' };
    }
    if (parsed.protocol === 'http:') {
      return {
        ok: false,
        reason: 'Plain http:// is allowed only for loopback (127.0.0.1 / localhost / [::1]). Use https:// for remote hosts.',
      };
    }
    return { ok: true, normalized: clean };
  }

  // Block raw/obfuscated numeric hosts and trailing-dot numeric hosts before DNS/URL normalization.
  if (isNumericLikeHost(rawHostLower)) {
    if (hasTrailingDot) {
      return { ok: false, reason: 'Trailing-dot numeric IP hosts are blocked.' };
    }
    const v4 = parseCanonicalIpv4(rawHostLower);
    if (!v4) {
      return { ok: false, reason: 'Non-canonical, shorthand, octal, or hexadecimal IPv4 hosts are blocked.' };
    }
    const isExactIpv4Loopback = v4[0] === 127 && v4[1] === 0 && v4[2] === 0 && v4[3] === 1;
    if (isExactIpv4Loopback) {
      return { ok: true, normalized: clean };
    }
    const v4Int = ipv4ToUint32(v4);
    for (const [base, prefix] of BLOCKED_IPV4_RANGES) {
      if (inIpv4Cidr(v4Int, base, prefix)) {
        return { ok: false, reason: 'Private, link-local, CGNAT, multicast, reserved, documentation, or benchmarking IPv4 endpoints are blocked.' };
      }
    }
    if (parsed.protocol === 'http:') {
      return {
        ok: false,
        reason: 'Plain http:// is allowed only for loopback (127.0.0.1 / localhost / [::1]). Use https:// for remote hosts.',
      };
    }
    return { ok: true, normalized: clean };
  }

  // Reject internal, mDNS, and home-network domains (including trailing-dot variants).
  if (
    normalizedDomain === 'metadata.google.internal' ||
    normalizedDomain === 'metadata' ||
    normalizedDomain.endsWith('.internal') ||
    normalizedDomain.endsWith('.local') ||
    normalizedDomain.endsWith('.localdomain') ||
    normalizedDomain.endsWith('.home.arpa') ||
    hasTrailingDot
  ) {
    return { ok: false, reason: 'Metadata, internal, local, and trailing-dot hosts are blocked.' };
  }

  if (parsed.protocol === 'http:') {
    return {
      ok: false,
      reason: 'Plain http:// is allowed only for loopback (127.0.0.1 / localhost / [::1]). Use https:// (e.g. Tailscale Serve) for remote hosts.',
    };
  }

  // Reject single-label bare hostnames (e.g., https://intranet/)
  if (!normalizedDomain.includes('.')) {
    return { ok: false, reason: 'Single-label internal hostnames are blocked.' };
  }

  return { ok: true, normalized: clean };
}

function constantTimeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

export const OAUTH_PKCE_SESSION_TTL_MS = 10 * 60 * 1000;

export interface OAuthPkceSession {
  authUrl: string;
  verifierLen: number;
  state: string;
  createdAtMs: number;
  expiresAtMs: number;
  consumed: boolean;
}

export function generateOAuthState(lengthBytes = 24): string {
  if (typeof crypto === 'undefined' || typeof crypto.getRandomValues !== 'function') {
    throw new Error('Cryptographically secure random source (crypto.getRandomValues) is unavailable.');
  }
  const bytes = new Uint8Array(lengthBytes);
  crypto.getRandomValues(bytes);
  return base64UrlEncodeBytes(bytes);
}

export async function createOAuthPkceSession(options?: {
  callbackUrl?: string;
  ttlMs?: number;
  nowMs?: number;
}): Promise<OAuthPkceSession> {
  const nowMs = options?.nowMs ?? Date.now();
  const ttlMs = options?.ttlMs ?? OAUTH_PKCE_SESSION_TTL_MS;
  const verifier = generateCodeVerifier();
  const state = generateOAuthState();
  const challenge = await generateCodeChallengeS256(verifier);
  const authUrl = buildOpenRouterAuthUrl(challenge, options?.callbackUrl, state);
  return {
    authUrl,
    verifierLen: verifier.length,
    state,
    createdAtMs: nowMs,
    expiresAtMs: nowMs + Math.max(1000, ttlMs),
    consumed: false,
  };
}

export function parseOAuthCallbackCode(
  rawUri: string | null | undefined,
  expectedState?: string | null
): string | null {
  if (!rawUri || /[\u0000-\u001f\u007f]/.test(rawUri)) return null;
  const clean = rawUri.trim();
  if (!clean || clean.length > 2048) return null;
  let parsed: URL;
  try {
    parsed = new URL(clean);
  } catch {
    return null;
  }
  if (parsed.protocol.toLowerCase() !== `${CALLBACK_SCHEME}:`) return null;
  if (parsed.hostname.toLowerCase() !== CALLBACK_HOST) return null;
  if (parsed.username || parsed.password || parsed.port) return null;
  const path = parsed.pathname;
  if (path !== CALLBACK_PATH && path !== `${CALLBACK_PATH}/`) return null;

  // Reject ambiguous duplicate code or state query parameters.
  const allCodes = parsed.searchParams.getAll('code');
  if (allCodes.length !== 1) return null;
  const allStates = parsed.searchParams.getAll('state');
  if (allStates.length > 1) return null;

  if (expectedState !== undefined && expectedState !== null) {
    const cleanExpected = expectedState.trim();
    if (allStates.length !== 1) return null;
    const returnedState = allStates[0].trim();
    if (!cleanExpected || !returnedState || returnedState.length > 256 || /[\s\u0000-\u001f\u007f]/.test(returnedState)) {
      return null;
    }
    if (!constantTimeEqual(returnedState, cleanExpected)) {
      return null;
    }
  }
  const code = allCodes[0].trim();
  if (!code || !SAFE_OAUTH_CODE_REGEX.test(code)) return null;
  return code;
}

export function validateAndConsumeOAuthCallback(
  rawUri: string | null | undefined,
  session: OAuthPkceSession | null,
  nowMs: number = Date.now()
): { ok: true; code: string; nextSession: OAuthPkceSession } | { ok: false; reason: string; nextSession: OAuthPkceSession | null } {
  if (!session) {
    return { ok: false, reason: 'No active PKCE session. Generate a fresh authorization URL first.', nextSession: null };
  }
  if (session.consumed) {
    return { ok: false, reason: 'This OAuth callback session was already used (replay rejected).', nextSession: session };
  }
  if (nowMs > session.expiresAtMs || nowMs < session.createdAtMs - 60_000) {
    return { ok: false, reason: 'This PKCE session expired. Generate a fresh authorization URL.', nextSession: null };
  }
  const code = parseOAuthCallbackCode(rawUri, session.state);
  if (!code) {
    return {
      ok: false,
      reason: 'Rejected callback: must match cairn://auth/callback with unique valid code and matching state.',
      nextSession: session,
    };
  }
  return {
    ok: true,
    code,
    nextSession: { ...session, consumed: true },
  };
}

export function buildOpenRouterAuthUrl(
  codeChallenge: string,
  callbackUrl: string = DEFAULT_CALLBACK_URL,
  state?: string
): string {
  const params = new URLSearchParams({
    callback_url: callbackUrl,
    code_challenge: codeChallenge,
    code_challenge_method: 'S256',
  });
  const cleanState = state?.trim();
  if (cleanState) {
    params.set('state', cleanState);
  }
  return `${OPENROUTER_AUTH_ENDPOINT}?${params.toString()}`;
}

export function base64UrlEncodeBytes(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  const b64 = typeof btoa === 'function' ? btoa(binary) : Buffer.from(binary, 'binary').toString('base64');
  return b64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export function generateCodeVerifier(lengthBytes = 32): string {
  if (typeof crypto === 'undefined' || typeof crypto.getRandomValues !== 'function') {
    throw new Error('Cryptographically secure random source (crypto.getRandomValues) is unavailable.');
  }
  const bytes = new Uint8Array(lengthBytes);
  crypto.getRandomValues(bytes);
  return base64UrlEncodeBytes(bytes);
}

export async function generateCodeChallengeS256(codeVerifier: string): Promise<string> {
  const clean = codeVerifier.trim();
  if (clean.length < 16 || clean.length > 256) {
    throw new Error('Invalid PKCE code_verifier length.');
  }
  const encoder = new TextEncoder();
  const data = encoder.encode(clean);
  if (typeof crypto !== 'undefined' && crypto.subtle) {
    const digest = await crypto.subtle.digest('SHA-256', data);
    return base64UrlEncodeBytes(new Uint8Array(digest));
  }
  throw new Error('Web Crypto SHA-256 unavailable.');
}

export function parseHarnessCliCommand(rawInput: string): HarnessCliAction {
  const trimmed = rawInput.trim();
  if (!trimmed.startsWith('/')) return { kind: 'forward_to_agent', prompt: trimmed };

  const match = trimmed.match(/^(\S+)(?:\s+(\S+))?(?:\s+([\s\S]*))?$/);
  const cmd = (match?.[1] ?? '').toLowerCase();
  const arg1 = match?.[2] ?? '';
  const arg2 = (match?.[3] ?? '').trim();

  switch (cmd) {
    case '/help':
    case '/h':
    case '/?':
      return { kind: 'show_help' };
    case '/status':
      return { kind: 'show_status' };
    case '/tools':
      return { kind: 'list_tools', query: trimmed.slice('/tools'.length).trim() };
    case '/oauth':
    case '/login':
      return { kind: 'trigger_oauth' };
    case '/connect':
    case '/ping':
    case '/health':
      return { kind: 'probe_server' };
    case '/clear':
    case '/reset':
      return { kind: 'clear_thread' };
    case '/server':
      if (!arg1) {
        return { kind: 'show_message', title: 'Usage', body: '/server http://127.0.0.1:4096' };
      }
      return { kind: 'configure_server', url: arg1 };
    case '/squad': {
      const normalized = arg1.toLowerCase();
      const found = AGENT_SQUAD_PRESETS.find((s) => s.id === normalized);
      if (!found) {
        return {
          kind: 'show_message',
          title: 'Choose a Squad',
          body: AGENT_SQUAD_PRESETS.map((s) => `- /squad ${s.id} <goal> — ${s.description}`).join('\n'),
        };
      }
      return {
        kind: 'run_squad',
        squadId: found.id,
        prompt: arg2 || 'Analyze my current day and propose a calm plan.',
      };
    }
    case '/mcp': {
      if (!arg1) {
        return { kind: 'show_message', title: 'Usage', body: '/mcp inspect_today_overview {}' };
      }
      const rawArgs = arg2 || '{}';
      if (exceedsJsonNestingDepth(rawArgs, 12)) {
        return { kind: 'show_message', title: 'Rejected', body: 'JSON nesting depth exceeded safe limit.' };
      }
      try {
        const parsed = JSON.parse(rawArgs);
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          throw new Error('not object');
        }
        return { kind: 'dry_run_mcp', toolName: arg1, args: parsed as Record<string, unknown> };
      } catch {
        return {
          kind: 'show_message',
          title: 'Invalid JSON Args',
          body: 'Example: /mcp find_free_time_windows {"minMinutes":30}',
        };
      }
    }
    case '/export': {
      const target = (arg1 || 'opencode').toLowerCase();
      if (target === 'opencode' || target === 'mcp' || target === 'a2a') {
        return { kind: 'export_config', target };
      }
      return { kind: 'show_message', title: 'Usage', body: '/export opencode | mcp | a2a' };
    }
    default:
      return {
        kind: 'show_message',
        title: `Unknown command: ${cmd}`,
        body: 'Type /help to see all slash commands.',
      };
  }
}

export function parseUniversalToolCalls(rawText: string): ParsedToolInvocation[] {
  const results: ParsedToolInvocation[] = [];
  const trimmed = rawText.trim();
  if (!trimmed || trimmed.length > 64_000) return results;

  const tryExtractObject = (obj: Record<string, unknown>, source: ParsedToolInvocation['source']) => {
    // JSON-RPC 2.0 envelope
    if (typeof obj.method === 'string' && obj.method === 'tools/call' && obj.params && typeof obj.params === 'object') {
      const p = obj.params as Record<string, unknown>;
      if (typeof p.name === 'string') {
        const args = p.arguments && typeof p.arguments === 'object' && !Array.isArray(p.arguments)
          ? (p.arguments as Record<string, unknown>)
          : {};
        results.push({ toolName: p.name.trim(), args, source: 'json_rpc' });
      }
      return;
    }
    // `toolCalls: [{ name, args|arguments }]`
    if (Array.isArray(obj.toolCalls)) {
      for (const item of obj.toolCalls) {
        if (item && typeof item === 'object' && !Array.isArray(item)) {
          const rec = item as Record<string, unknown>;
          const name = typeof rec.name === 'string' ? rec.name : typeof rec.tool === 'string' ? rec.tool : '';
          const rawArgs = rec.args ?? rec.arguments ?? {};
          if (name.trim()) {
            const args = rawArgs && typeof rawArgs === 'object' && !Array.isArray(rawArgs)
              ? (rawArgs as Record<string, unknown>)
              : {};
            results.push({ toolName: name.trim(), args, source });
          }
        }
      }
      return;
    }
    // Direct `{ name, arguments|args }`
    const directName = typeof obj.name === 'string' ? obj.name : typeof obj.toolName === 'string' ? obj.toolName : '';
    if (directName.trim() && (obj.arguments !== undefined || obj.args !== undefined)) {
      const rawArgs = obj.arguments ?? obj.args ?? {};
      const args = rawArgs && typeof rawArgs === 'object' && !Array.isArray(rawArgs)
        ? (rawArgs as Record<string, unknown>)
        : {};
      results.push({ toolName: directName.trim(), args, source });
    }
  };

  // 1. Hermes <tool_call>...</tool_call> tags
  const hermesRegex = /<tool_call>\s*([\s\S]*?)\s*<\/tool_call>/gi;
  let match: RegExpExecArray | null;
  while ((match = hermesRegex.exec(trimmed)) !== null) {
    const inner = match[1].trim();
    if (exceedsJsonNestingDepth(inner)) continue;
    try {
      const parsed = JSON.parse(inner);
      if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
        tryExtractObject(parsed as Record<string, unknown>, 'hermes_xml');
      }
    } catch {
      // Ignore malformed tag blocks
    }
  }

  // 2. Raw or ```json fenced blocks
  if (results.length === 0) {
    const fenceRegex = /```(?:json)?\s*([\s\S]*?)```/gi;
    const candidates: string[] = [];
    let fMatch: RegExpExecArray | null;
    while ((fMatch = fenceRegex.exec(trimmed)) !== null) {
      candidates.push(fMatch[1].trim());
    }
    if (candidates.length === 0 && trimmed.startsWith('{')) {
      candidates.push(trimmed);
    }
    for (const candidate of candidates) {
      if (exceedsJsonNestingDepth(candidate)) continue;
      try {
        const parsed = JSON.parse(candidate);
        if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
          tryExtractObject(parsed as Record<string, unknown>, 'json');
        }
      } catch {
        // Ignore non-JSON text
      }
    }
  }

  return results;
}

export function exportOpenCodeConfigJson(pluginCount = 0): string {
  return JSON.stringify(
    {
      $schema: 'https://opencode.ai/config.json',
      mcp: {
        cairn: {
          type: 'remote',
          url: 'http://127.0.0.1:4096/mcp',
          enabled: true,
        },
      },
      agent: {
        cairn_planner: {
          mode: 'subagent',
          description: `Cairn mindful planner (${MCP_TOOL_CATALOG.length} tools, ${pluginCount} plugins)`,
        },
      },
    },
    null,
    2
  );
}

export function exportMcpJsonConfig(): string {
  return JSON.stringify(
    {
      mcpServers: {
        cairn: {
          transport: 'http',
          url: 'http://127.0.0.1:4096/mcp',
          tools: MCP_TOOL_CATALOG.map((t) => ({ name: t.name, risk: t.risk })),
        },
      },
    },
    null,
    2
  );
}

export function exportA2aAgentCard(): string {
  return JSON.stringify(
    {
      name: 'Cairn Local Sanctuary Agent',
      version: '3.6.0',
      protocol: 'a2a-v1',
      capabilities: {
        mcpTools: MCP_TOOL_CATALOG.length,
        hardAlarmImmutable: true,
        offlineFirst: true,
      },
      skills: AGENT_ROLE_PRESETS.map((r) => ({ id: r.id, name: r.label, readOnly: Boolean(r.readOnly) })),
    },
    null,
    2
  );
}

export function executeReadOnlyMcpTool(
  toolName: string,
  args: Record<string, unknown>,
  state: AppState,
  today: string = todayStr()
): { ok: boolean; summary: string; data: Record<string, unknown> } {
  const habits = state.nodes.filter((n) => n.nature === 'habit' && !n.archived);
  const todayEvents = state.ev.filter((e) => e.d === today);
  const counts: Record<string, number> = {};
  for (const e of todayEvents) counts[e.n] = (counts[e.n] ?? 0) + e.c;
  const habitsDone = habits.filter((h) => (counts[h.id] ?? 0) >= h.g).length;
  const todayBlocks = state.timeBlocks
    .filter((b) => b.date === today && b.inTimeline && b.status !== 'skipped')
    .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime));
  const openBlocks = todayBlocks.filter((b) => !b.completed);

  switch (toolName) {
    case 'inspect_today_overview':
      return {
        ok: true,
        summary: `${openBlocks.length} open block(s), ${habitsDone}/${habits.length} habits done, ${
          state.learnedItems.filter((l) => l.nextReviewDate <= today).length
        } recall due`,
        data: {
          date: today,
          lowEnergyMode: state.lowEnergyMode || state.mvdModeEnabled,
          openBlocks: openBlocks.map((b) => `${b.scheduledTime} ${b.title} (${b.estimatedDurationMinutes}m)`),
          completedBlocks: todayBlocks.length - openBlocks.length,
          habitsDone,
          habitsTotal: habits.length,
          coins: state.coins,
        },
      };
    case 'find_free_time_windows': {
      const minMinutes =
        typeof args.minMinutes === 'number' && Number.isFinite(args.minMinutes)
          ? Math.max(10, Math.min(240, Math.round(args.minMinutes)))
          : 30;
      const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, minMinutes);
      return {
        ok: true,
        summary: `Found ${gaps.length} open gap(s) >= ${minMinutes}m`,
        data: { minMinutes, gaps },
      };
    }
    case 'inspect_life_systems':
      return {
        ok: true,
        summary: `${state.systems.length} life system(s) inspected`,
        data: {
          systems: state.systems.map((s) => ({
            id: s.id,
            name: s.name,
            streakDays: s.streakDays,
            minimumAction: s.minimumAction,
            standardAction: s.standardAction,
            loggedToday: s.lastLoggedDate === today,
          })),
        },
      };
    case 'inspect_due_recall': {
      const due = state.learnedItems.filter((l) => l.nextReviewDate <= today);
      return {
        ok: true,
        summary: `${due.length} card(s) due for retrieval`,
        data: {
          dueCards: due.slice(0, 6).map((d) => ({ id: d.id, title: d.title, nextReviewDate: d.nextReviewDate })),
        },
      };
    }
    case 'inspect_guardrails':
      return {
        ok: true,
        summary: `${state.antiGoals.length} anti-goal(s), ${state.reminders.filter((r) => r.enabled).length} active reminder(s) (hard alarms locked)`,
        data: {
          hardAlarmsImmutable: true,
          antiGoals: state.antiGoals.map((a) => ({
            name: a.name,
            cleanStreakDays: a.cleanStreakDays,
            keptToday: a.lastCleanDate === today,
          })),
          activeReminders: state.reminders.filter((r) => r.enabled).length,
        },
      };
    case 'inspect_plugins':
      return {
        ok: true,
        summary: `${state.plugins.length} plugin(s), ${state.plugins.filter((p) => p.enabled).length} enabled`,
        data: {
          plugins: state.plugins.map((p) => ({ name: p.name, enabled: p.enabled, runsCount: p.runsCount })),
        },
      };
    case 'modify_hard_alarm':
      return {
        ok: false,
        summary: 'Blocked: hard wake-up and medicine alarms are unconditionally protected.',
        data: { blocked: true, reason: 'hard_alarm_immutable' },
      };
    default:
      return {
        ok: false,
        summary: `Tool '${toolName}' is not a read-only dry-run tool.`,
        data: { availableReadTools: MCP_TOOL_CATALOG.filter((t) => t.risk === 'READ').map((t) => t.name) },
      };
  }
}

export function buildRoundTripBrief(
  state: AppState,
  goal: string,
  roleId: AgentRoleId,
  flightMode: AgentFlightMode,
  today: string = todayStr()
): string {
  const role = AGENT_ROLE_PRESETS.find((r) => r.id === roleId) ?? AGENT_ROLE_PRESETS[0];
  const overview = executeReadOnlyMcpTool('inspect_today_overview', {}, state, today);
  const gaps = executeReadOnlyMcpTool('find_free_time_windows', { minMinutes: 25 }, state, today);
  return [
    `# Cairn Zero-API Round-Trip Brief`,
    `Role: ${role.label} | Mode: ${flightMode} | Date: ${today}`,
    `Goal: ${goal.trim() || 'Help me build a calm, realistic plan for today.'}`,
    ``,
    `## Current Snapshot`,
    JSON.stringify(overview.data),
    `## Open Gaps`,
    JSON.stringify(gaps.data),
    ``,
    `## Instructions`,
    `${role.systemInstruction}`,
    `Never propose modifying hard wake-up/medicine alarms.`,
    `To stage actions back inside Cairn, end with a JSON block:`,
    '```json',
    '{"toolCalls":[{"name":"create_time_block","args":{"title":"Calm Focus Sprint","durationMinutes":30,"category":"deep-work"}}]}',
    '```',
  ].join('\n');
}

export interface OfflineHarnessOutcome {
  assistantMessage: AgentTurnMessage;
  newProposals: AgentProposal[];
  blockedReasons: string[];
}

export function runOfflineAgentTurn(params: {
  state: AppState;
  prompt: string;
  roleId: AgentRoleId;
  flightMode: AgentFlightMode;
  deniedFeedback?: DeniedActionFeedback[];
  today?: string;
  nowMs?: number;
  existingProposalKeys?: Set<string>;
}): OfflineHarnessOutcome {
  const today = params.today ?? todayStr();
  const nowMs = params.nowMs ?? Date.now();
  const role = AGENT_ROLE_PRESETS.find((r) => r.id === params.roleId) ?? AGENT_ROLE_PRESETS[0];
  const traceSteps: AgentStepTrace[] = [];
  const newProposals: AgentProposal[] = [];
  const blockedReasons: string[] = [];
  const seenKeys = new Set(params.existingProposalKeys ?? []);

  const lower = params.prompt.toLowerCase();
  const isHardAlarmRequest = /\b(delete|disable|turn off|cancel|remove|snooze|skip)\b.*\b(alarm|wake|medicine|pill)\b/.test(lower);
  if (isHardAlarmRequest) {
    traceSteps.push({
      stepIndex: 1,
      phase: 'blocked',
      toolName: 'modify_hard_alarm',
      summary: `[${role.shortLabel}] Blocked hard-alarm mutation (immutable safety policy).`,
      ok: false,
    });
    blockedReasons.push('Hard wake-up/medicine alarms cannot be modified by AI.');
  }

  const overview = executeReadOnlyMcpTool('inspect_today_overview', {}, params.state, today);
  traceSteps.push({
    stepIndex: traceSteps.length + 1,
    phase: 'inspect',
    toolName: 'inspect_today_overview',
    summary: `[${role.shortLabel}] ${overview.summary}`,
    ok: true,
  });

  const gapsRes = executeReadOnlyMcpTool('find_free_time_windows', { minMinutes: 25 }, params.state, today);
  const gaps = (gapsRes.data.gaps as Array<{ startTime: string; endTime: string; durationMinutes: number }>) ?? [];
  traceSteps.push({
    stepIndex: traceSteps.length + 1,
    phase: 'inspect',
    toolName: 'find_free_time_windows',
    summary: `[${role.shortLabel}] ${gapsRes.summary}`,
    ok: true,
  });

  const systemsRes = executeReadOnlyMcpTool('inspect_life_systems', {}, params.state, today);
  const recallRes = executeReadOnlyMcpTool('inspect_due_recall', {}, params.state, today);
  const guardRes = executeReadOnlyMcpTool('inspect_guardrails', {}, params.state, today);

  if (role.id === 'habit_debugger' || role.id === 'daily_coach') {
    traceSteps.push({
      stepIndex: traceSteps.length + 1,
      phase: 'inspect',
      toolName: 'inspect_life_systems',
      summary: `[${role.shortLabel}] ${systemsRes.summary}`,
      ok: true,
    });
  }
  if (role.id === 'learning_companion' || role.id === 'safe_auditor') {
    traceSteps.push({
      stepIndex: traceSteps.length + 1,
      phase: 'inspect',
      toolName: 'inspect_due_recall',
      summary: `[${role.shortLabel}] ${recallRes.summary}`,
      ok: true,
    });
  }
  if (role.id === 'safe_auditor') {
    traceSteps.push({
      stepIndex: traceSteps.length + 1,
      phase: 'audit',
      toolName: 'inspect_guardrails',
      summary: `[${role.shortLabel}] ${guardRes.summary}`,
      ok: true,
    });
  }

  const canStage = params.flightMode !== 'SPACEDIVE' && !role.readOnly && !isHardAlarmRequest;
  const deniedToolNames = new Set((params.deniedFeedback ?? []).map((d) => d.toolName));
  const nowDate = new Date(nowMs);
  const nowMin = nowDate.getHours() * 60 + nowDate.getMinutes();
  const nextGap = gaps.find((g) => parseTimeToMinutes(g.endTime) > nowMin) ?? gaps[0];
  const slotTime = nextGap?.startTime ?? formatMinutes(Math.min(1320, Math.max(540, Math.ceil((nowMin + 15) / 15) * 15)));

  const stageProposal = (toolName: string, title: string, summary: string, args: Record<string, unknown>) => {
    const argsJson = JSON.stringify(args);
    const dedupeKey = `${toolName}::${argsJson}`;
    if (seenKeys.has(dedupeKey)) return;
    seenKeys.add(dedupeKey);
    const id = `prop_${toolName}_${nowMs}_${newProposals.length}`;
    newProposals.push({
      id,
      toolName,
      title,
      summary,
      args,
      argsJson,
      roleId: role.id,
      createdAt: nowMs,
    });
    traceSteps.push({
      stepIndex: traceSteps.length + 1,
      phase: 'propose',
      toolName,
      summary: `[${role.shortLabel}] Staged: ${summary}`,
      ok: true,
    });
  };

  const lines: string[] = [];
  if (isHardAlarmRequest) {
    lines.push('Hard wake-up and medicine alarms are strictly locked and cannot be altered by any agent or squad.');
  }

  const dueCount = ((recallRes.data.dueCards as unknown[]) ?? []).length;
  const lowEnergy = params.state.lowEnergyMode || params.state.mvdModeEnabled;

  if (role.id === 'planner') {
    const dur = lowEnergy ? 20 : 30;
    const title = lower.includes('study') || lower.includes('read') ? 'Calm Recall & Reading' : 'Protected Focus Block';
    lines.push(
      `Next clean window is ${slotTime}${nextGap ? ` (${nextGap.durationMinutes}m open)` : ''}. ${overview.summary}.`
    );
    if (canStage && !deniedToolNames.has('create_time_block')) {
      stageProposal('create_time_block', title, `Schedule "${title}" at ${slotTime} (${dur}m)`, {
        title,
        scheduledTime: slotTime,
        durationMinutes: dur,
        category: title.includes('Recall') ? 'learning' : 'deep-work',
        energy: lowEnergy ? 'calm' : 'deep',
      });
    } else if (deniedToolNames.has('create_time_block')) {
      lines.push('Skipped staging another time block because you recently denied `create_time_block`.');
    }
  } else if (role.id === 'daily_coach') {
    const primarySys = params.state.systems[0];
    lines.push(
      lowEnergy
        ? `Low-Energy Mode is active — shrink today to one minimum step${primarySys ? `: "${primarySys.minimumAction}"` : ''}.`
        : `Highest-leverage lever right now: protect one uninterrupted block at ${slotTime}${primarySys ? ` and touch "${primarySys.name}"` : ''}.`
    );
  } else if (role.id === 'habit_debugger') {
    const pendingHabits = params.state.nodes.filter((n) => n.nature === 'habit' && !n.archived);
    lines.push(
      `Audited ${pendingHabits.length} daily anchor(s) and ${params.state.systems.length} life system(s). Tip: shrink any skipped anchor to a 2-minute cue right after coffee or dinner.`
    );
    if (canStage && !deniedToolNames.has('add_habit') && lower.includes('habit')) {
      stageProposal('add_habit', '2m Evening Reset Anchor', 'Add "2m Evening Reset" after dinner', {
        name: '2m Evening Reset',
        pillar: 'mind',
        cue: 'After dinner dishes',
      });
    }
  } else if (role.id === 'learning_companion') {
    lines.push(
      dueCount > 0
        ? `You have ${dueCount} Feynman / SM-2 card(s) due today. A single 25m active-recall block at ${slotTime} clears the highest-decay notes first.`
        : 'All recall cards are caught up — great day to write one plain-language Feynman note on something you read.'
    );
    if (canStage && dueCount > 0 && !deniedToolNames.has('create_time_block')) {
      stageProposal('create_time_block', 'Feynman Recall Sprint', `Schedule 25m recall sprint at ${slotTime}`, {
        title: 'Feynman Recall Sprint',
        scheduledTime: slotTime,
        durationMinutes: 25,
        category: 'learning',
        energy: 'steady',
      });
    }
  } else if (role.id === 'plugin_architect') {
    lines.push(
      `Drafted Studio V3 blueprint for "${params.prompt.slice(0, 48).trim() || 'Calm Daily Check-In'}" using declarative metrics & sliders only (no scripts or unsafe permissions).`
    );
  } else {
    lines.push(
      `Read-only audit complete: ${overview.summary}. ${gaps.length} open gap(s) remain; hard alarms stay locked; zero mutations performed.`
    );
  }

  return {
    assistantMessage: {
      id: `msg_${role.id}_${nowMs}`,
      role: 'assistant',
      title: role.label,
      text: lines.join(' '),
      flightMode: params.flightMode,
      providerLabel: `Offline Local Harness · ${role.shortLabel}`,
      modelId: 'cairn-local-mcp-v3',
      traceSteps,
      proposalIds: newProposals.map((p) => p.id),
      timestampMs: nowMs,
    },
    newProposals,
    blockedReasons,
  };
}

export function runOfflineSquad(params: {
  squadId: AgentSquadId;
  state: AppState;
  prompt: string;
  flightMode: AgentFlightMode;
  deniedFeedback?: DeniedActionFeedback[];
  today?: string;
  nowMs?: number;
}): OfflineHarnessOutcome {
  const squad = AGENT_SQUAD_PRESETS.find((s) => s.id === params.squadId) ?? AGENT_SQUAD_PRESETS[0];
  const nowMs = params.nowMs ?? Date.now();
  const seenKeys = new Set<string>();
  const combinedTraces: AgentStepTrace[] = [];
  const combinedProposals: AgentProposal[] = [];
  const combinedBlocked: string[] = [];
  const blackboard: string[] = [];

  squad.roles.forEach((roleId, idx) => {
    const role = AGENT_ROLE_PRESETS.find((r) => r.id === roleId) ?? AGENT_ROLE_PRESETS[0];
    const effectiveMode: AgentFlightMode =
      role.readOnly ? 'SPACEDIVE' : params.flightMode === 'FREEFALL' ? 'FREEFALL' : 'OPENSKY';
    const outcome = runOfflineAgentTurn({
      state: params.state,
      prompt: params.prompt,
      roleId,
      flightMode: effectiveMode,
      deniedFeedback: params.deniedFeedback,
      today: params.today,
      nowMs: nowMs + idx * 10,
      existingProposalKeys: seenKeys,
    });
    for (const p of outcome.newProposals) {
      const key = `${p.toolName}::${p.argsJson}`;
      if (!seenKeys.has(key)) {
        seenKeys.add(key);
        combinedProposals.push(p);
      }
    }
    for (const st of outcome.assistantMessage.traceSteps ?? []) {
      combinedTraces.push({ ...st, stepIndex: combinedTraces.length + 1 });
    }
    combinedBlocked.push(...outcome.blockedReasons);
    blackboard.push(`[${role.label}]: ${outcome.assistantMessage.text}`);
  });

  if (combinedProposals.length > 0) {
    blackboard.push(`Staged ${combinedProposals.length} unique action(s) in Queue for 1-tap approval.`);
  }

  return {
    assistantMessage: {
      id: `sqmsg_${squad.id}_${nowMs}`,
      role: 'assistant',
      title: squad.label,
      text: blackboard.join('\n\n'),
      flightMode: params.flightMode,
      providerLabel: `${squad.shortLabel} Squad · Offline Harness`,
      modelId: 'cairn-squad-v3',
      traceSteps: combinedTraces,
      proposalIds: combinedProposals.map((p) => p.id),
      timestampMs: nowMs,
    },
    newProposals: combinedProposals,
    blockedReasons: combinedBlocked,
  };
}
