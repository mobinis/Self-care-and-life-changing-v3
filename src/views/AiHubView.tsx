import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  Bot,
  Check,
  ChevronDown,
  ChevronRight,
  Copy,
  KeyRound,
  Link2,
  Play,
  RotateCcw,
  Search,
  Send,
  ShieldCheck,
  Sparkles,
  Terminal,
  Trash2,
  Users,
  Wrench,
  X,
} from 'lucide-react';
import {
  AGENT_FLIGHT_MODES,
  AGENT_ROLE_PRESETS,
  AGENT_SQUAD_PRESETS,
  BYOK_PRESETS,
  CLI_LAUNCH_RECIPES,
  HARNESS_CLI_HELP,
  MCP_TOOL_CATALOG,
  OPENROUTER_RECOMMENDED_MODELS,
  PROVIDER_OAUTH_POLICY_MATRIX,
  buildRoundTripBrief,
  createOAuthPkceSession,
  executeReadOnlyMcpTool,
  exportA2aAgentCard,
  exportMcpJsonConfig,
  exportOpenCodeConfigJson,
  isSafeServerBaseUrl,
  parseHarnessCliCommand,
  parseUniversalToolCalls,
  runOfflineAgentTurn,
  runOfflineSquad,
  validateAndConsumeOAuthCallback,
  type AgentExecutedAction,
  type AgentFlightMode,
  type AgentProposal,
  type AgentRoleId,
  type AgentSquadId,
  type AgentTurnMessage,
  type DeniedActionFeedback,
  type OAuthPkceSession,
} from '../engines/agentHarnessEngine';
import {
  canExecuteWebAgentTool,
  nextMonotonicId,
  resolveAiUndoBlockTarget,
} from '../engines/actionValidationEngine';
import { todayStr } from '../engines/scienceAndSky';
import { readGuardedLocalStorageJson } from '../engines/stateSanitizer';
import { AiGatewayPanel } from '../components/AiGatewayPanel';
import { useAppStore } from '../store/AppStore';

type AiHubTabId = 'agent' | 'squads' | 'connect' | 'tools' | 'queue' | 'gateway';

interface PersistedAiHubState {
  messages: AgentTurnMessage[];
  roleId: AgentRoleId;
  flightMode: AgentFlightMode;
  proposals: AgentProposal[];
  executedActions: AgentExecutedAction[];
  deniedFeedback: DeniedActionFeedback[];
  serverUrl: string;
  selectedByokId: string;
  selectedModel: string;
  apiKeyHint: string;
}

const STORAGE_KEY = 'cairn_ai_hub_v3';

function loadPersistedAiHub(): { state: PersistedAiHubState; corrupt: boolean } {
  const fallback: PersistedAiHubState = {
    messages: [
      {
        id: 'welcome_v3',
        role: 'assistant',
        title: 'AI Hub & Harness V3',
        text: 'Ready locally with zero keys required. Ask a planning question, pick a specialist or Squad, or type /help for slash commands (/status, /squad plan_audit, /oauth, /mcp).',
        flightMode: 'OPENSKY',
        providerLabel: 'Offline Local Harness',
        modelId: 'cairn-local-mcp-v3',
        timestampMs: Date.now(),
      },
    ],
    roleId: 'planner',
    flightMode: 'OPENSKY',
    proposals: [],
    executedActions: [],
    deniedFeedback: [],
    serverUrl: 'http://127.0.0.1:4096',
    selectedByokId: 'openrouter',
    selectedModel: OPENROUTER_RECOMMENDED_MODELS[0].id,
    apiKeyHint: '',
  };
  const guarded = readGuardedLocalStorageJson(STORAGE_KEY, typeof window !== 'undefined' ? window.localStorage : null, true);
  if (guarded.corrupt || !guarded.value || typeof guarded.value !== 'object' || Array.isArray(guarded.value)) {
    return { state: fallback, corrupt: guarded.corrupt };
  }
  const parsed = guarded.value as Record<string, unknown>;
  const validRole = AGENT_ROLE_PRESETS.some((r) => r.id === parsed.roleId)
    ? (parsed.roleId as AgentRoleId)
    : fallback.roleId;
  const validMode = AGENT_FLIGHT_MODES.some((m) => m.id === parsed.flightMode)
    ? (parsed.flightMode as AgentFlightMode)
    : fallback.flightMode;
  return {
    corrupt: false,
    state: {
      messages: Array.isArray(parsed.messages) && parsed.messages.length > 0
        ? (parsed.messages.filter((m) => m && typeof m === 'object') as AgentTurnMessage[]).slice(-40)
        : fallback.messages,
      roleId: validRole,
      flightMode: validMode,
      proposals: Array.isArray(parsed.proposals)
        ? (parsed.proposals.filter((p) => p && typeof p === 'object') as AgentProposal[]).slice(-30)
        : [],
      executedActions: Array.isArray(parsed.executedActions)
        ? (parsed.executedActions.filter((a) => a && typeof a === 'object') as AgentExecutedAction[]).slice(-20)
        : [],
      deniedFeedback: Array.isArray(parsed.deniedFeedback)
        ? (parsed.deniedFeedback.filter((d) => d && typeof d === 'object') as DeniedActionFeedback[]).slice(-20)
        : [],
      serverUrl: typeof parsed.serverUrl === 'string' && parsed.serverUrl.trim()
        ? parsed.serverUrl.trim().slice(0, 256)
        : fallback.serverUrl,
      selectedByokId: typeof parsed.selectedByokId === 'string' && parsed.selectedByokId.trim()
        ? parsed.selectedByokId.trim().slice(0, 64)
        : fallback.selectedByokId,
      selectedModel: typeof parsed.selectedModel === 'string' && parsed.selectedModel.trim()
        ? parsed.selectedModel.trim().slice(0, 128)
        : fallback.selectedModel,
      apiKeyHint: typeof parsed.apiKeyHint === 'string' ? parsed.apiKeyHint.slice(0, 64) : '',
    },
  };
}

export const AiHubView: React.FC = () => {
  const { state, createTimeBlock, addHabit, deleteBlock, showToast } = useAppStore();

  const [initialHubLoad] = useState(() => loadPersistedAiHub());
  const [hub, setHub] = useState<PersistedAiHubState>(initialHubLoad.state);
  const skipFirstHubWrite = useRef(initialHubLoad.corrupt);
  const [tab, setTab] = useState<AiHubTabId>('agent');
  const [promptDraft, setPromptDraft] = useState('');
  const [squadGoal, setSquadGoal] = useState('Build a realistic, low-friction plan for today.');
  const [expandedTraceId, setExpandedTraceId] = useState<string | null>(null);
  const [toolSearch, setToolSearch] = useState('');
  const [toolOutput, setToolOutput] = useState<{ name: string; ok: boolean; json: string } | null>(null);
  const [roundTripInput, setRoundTripInput] = useState('');
  const [denyTargetId, setDenyTargetId] = useState<string | null>(null);
  const [denyReasonDraft, setDenyReasonDraft] = useState('');
  const [serverProbeStatus, setServerProbeStatus] = useState<string | null>(null);
  const [probingServer, setProbingServer] = useState(false);
  const [pkcePreview, setPkcePreview] = useState<OAuthPkceSession | null>(null);
  const [callbackInput, setCallbackInput] = useState('');
  const [apiKeyDraft, setApiKeyDraft] = useState('');

  const today = todayStr();

  useEffect(() => {
    if (initialHubLoad.corrupt) {
      showToast('Saved AI Hub state was unreadable and backed up before resetting.');
    }
  }, [initialHubLoad.corrupt, showToast]);

  useEffect(() => {
    if (skipFirstHubWrite.current) {
      skipFirstHubWrite.current = false;
      return;
    }
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(hub));
    } catch {
      showToast('Could not save AI Hub state — storage may be full.');
    }
  }, [hub, showToast]);

  const activeRole = useMemo(
    () => AGENT_ROLE_PRESETS.find((r) => r.id === hub.roleId) ?? AGENT_ROLE_PRESETS[0],
    [hub.roleId]
  );

  const filteredTools = useMemo(() => {
    const q = toolSearch.trim().toLowerCase();
    if (!q) return MCP_TOOL_CATALOG;
    return MCP_TOOL_CATALOG.filter(
      (t) =>
        t.name.toLowerCase().includes(q) ||
        t.title.toLowerCase().includes(q) ||
        t.description.toLowerCase().includes(q) ||
        t.category.toLowerCase().includes(q)
    );
  }, [toolSearch]);

  const copyText = (text: string, label: string) => {
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).then(
        () => showToast(`Copied ${label}`),
        () => showToast(`Copy ready for ${label}`)
      );
    } else {
      showToast(`Copy ready for ${label}`);
    }
  };

  const appendSystemMessage = (title: string, text: string) => {
    setHub((prev) => ({
      ...prev,
      messages: [
        ...prev.messages,
        {
          id: nextMonotonicId('sys'),
          role: 'system',
          title,
          text,
          timestampMs: Date.now(),
        },
      ],
    }));
  };

  const handleStartPkce = async () => {
    try {
      const session = await createOAuthPkceSession();
      setPkcePreview(session);
      setCallbackInput('');
      showToast('Generated OpenRouter PKCE S256 session with state nonce');
    } catch {
      showToast('Web Crypto SHA-256 unavailable in this browser context');
    }
  };

  const handleValidateCallback = () => {
    const result = validateAndConsumeOAuthCallback(callbackInput, pkcePreview);
    if (!result.ok) {
      if (result.nextSession === null) {
        setPkcePreview(null);
      }
      showToast(result.reason);
      return;
    }
    setPkcePreview(null);
    setCallbackInput('');
    showToast(`Valid PKCE code & state verified (${result.code.slice(0, 6)}…) — exchange runs on Android app`);
  };

  const handleProbeServer = async () => {
    const check = isSafeServerBaseUrl(hub.serverUrl);
    if (!check.ok || !check.normalized) {
      setServerProbeStatus(`Blocked: ${check.reason}`);
      return;
    }
    setProbingServer(true);
    setServerProbeStatus(null);
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 3500);
    try {
      const res = await fetch(`${check.normalized}/global/health`, {
        method: 'GET',
        signal: controller.signal,
        redirect: 'error',
        credentials: 'omit',
        referrerPolicy: 'no-referrer',
      });
      setServerProbeStatus(
        res.ok
          ? `Connected (HTTP ${res.status}) at ${check.normalized}`
          : `Reached endpoint (HTTP ${res.status}) — verify server auth/routes`
      );
    } catch {
      setServerProbeStatus(
        `No local harness server answered at ${check.normalized}. Start OpenCode/Ollama or use Offline Harness.`
      );
    } finally {
      window.clearTimeout(timer);
      setProbingServer(false);
    }
  };

  const handleRunSquad = (squadId: AgentSquadId, goal: string) => {
    const squad = AGENT_SQUAD_PRESETS.find((s) => s.id === squadId) ?? AGENT_SQUAD_PRESETS[0];
    const cleanGoal = goal.trim() || 'Build a calm, realistic plan for today.';
    const outcome = runOfflineSquad({
      squadId,
      state,
      prompt: cleanGoal,
      flightMode: hub.flightMode,
      deniedFeedback: hub.deniedFeedback,
      today,
    });
    setHub((prev) => ({
      ...prev,
      messages: [
        ...prev.messages,
        {
          id: nextMonotonicId('usr'),
          role: 'user',
          text: `/squad ${squad.id} ${cleanGoal}`,
          timestampMs: Date.now(),
        },
        outcome.assistantMessage,
      ],
      proposals: [...prev.proposals, ...outcome.newProposals],
    }));
    setTab('agent');
    showToast(
      outcome.newProposals.length > 0
        ? `${squad.shortLabel} staged ${outcome.newProposals.length} action(s) in Queue`
        : `${squad.shortLabel} finished read-only audit`
    );
  };

  const handleDispatch = (rawInput?: string) => {
    const input = (rawInput ?? promptDraft).trim();
    if (!input) return;
    setPromptDraft('');

    const action = parseHarnessCliCommand(input);
    switch (action.kind) {
      case 'show_help':
        appendSystemMessage('CLI Command Reference', HARNESS_CLI_HELP);
        return;
      case 'show_status':
        appendSystemMessage(
          'Harness Status',
          `Mode: ${hub.flightMode}\nActive Role: ${activeRole.label}\nMCP Tools: ${MCP_TOOL_CATALOG.length} (${MCP_TOOL_CATALOG.filter((t) => t.risk === 'READ').length} read-only)\nEndpoint: ${hub.serverUrl}\nQueued Proposals: ${hub.proposals.length}\nHard Alarms: Unconditionally locked`
        );
        return;
      case 'list_tools': {
        const q = action.query.toLowerCase();
        const matches = MCP_TOOL_CATALOG.filter(
          (t) => !q || t.name.toLowerCase().includes(q) || t.description.toLowerCase().includes(q)
        );
        appendSystemMessage(
          `MCP Tools (${matches.length})`,
          matches.map((t) => `- ${t.name} [${t.risk}] — ${t.description}`).join('\n') || 'No matching tools.'
        );
        return;
      }
      case 'trigger_oauth':
        setTab('connect');
        void handleStartPkce();
        return;
      case 'configure_server': {
        const valid = isSafeServerBaseUrl(action.url);
        if (!valid.ok || !valid.normalized) {
          appendSystemMessage('Invalid Endpoint', valid.reason ?? 'Endpoint rejected.');
          return;
        }
        setHub((prev) => ({ ...prev, serverUrl: valid.normalized! }));
        appendSystemMessage('Endpoint Updated', `Configured harness server URL: ${valid.normalized}`);
        return;
      }
      case 'probe_server':
        setTab('connect');
        void handleProbeServer();
        return;
      case 'dry_run_mcp': {
        const res = executeReadOnlyMcpTool(action.toolName, action.args, state, today);
        appendSystemMessage(
          `MCP Dry Run: ${action.toolName}`,
          `${res.summary}\n${JSON.stringify(res.data, null, 2)}`
        );
        return;
      }
      case 'export_config': {
        const json =
          action.target === 'opencode'
            ? exportOpenCodeConfigJson(state.plugins.length)
            : action.target === 'mcp'
            ? exportMcpJsonConfig()
            : exportA2aAgentCard();
        copyText(json, `${action.target} config JSON`);
        appendSystemMessage(`Exported ${action.target} Config`, json);
        return;
      }
      case 'clear_thread':
        setHub((prev) => ({
          ...prev,
          messages: [
            {
              id: nextMonotonicId('clr'),
              role: 'system',
              title: 'Thread cleared',
              text: 'History and staged proposals reset. Type /help for CLI commands.',
              timestampMs: Date.now(),
            },
          ],
          proposals: [],
        }));
        return;
      case 'show_message':
        appendSystemMessage(action.title, action.body);
        return;
      case 'run_squad':
        handleRunSquad(action.squadId, action.prompt);
        return;
      case 'forward_to_agent': {
        const outcome = runOfflineAgentTurn({
          state,
          prompt: action.prompt,
          roleId: hub.roleId,
          flightMode: hub.flightMode,
          deniedFeedback: hub.deniedFeedback,
          today,
        });
        setHub((prev) => ({
          ...prev,
          messages: [
            ...prev.messages,
            { id: nextMonotonicId('usr'), role: 'user', text: action.prompt, timestampMs: Date.now() },
            outcome.assistantMessage,
          ],
          proposals: [...prev.proposals, ...outcome.newProposals],
        }));
        if (outcome.newProposals.length > 0) {
          showToast(`Staged ${outcome.newProposals.length} proposal(s) in Queue`);
        }
      }
    }
  };

  const handleApproveProposal = (prop: AgentProposal) => {
    const disposition = canExecuteWebAgentTool(prop.toolName);
    if (disposition === 'blocked_hard_alarm') {
      showToast('Blocked: hard wake-up/medicine alarms are immutable.');
      return;
    }
    if (disposition === 'unsupported') {
      showToast(`"${prop.toolName}" is not supported in Web Companion — run it on Android or deny.`);
      return;
    }

    let executed: AgentExecutedAction = {
      id: nextMonotonicId('exec'),
      toolName: prop.toolName,
      summary: prop.summary,
      createdAt: Date.now(),
      undoKind: 'none',
    };

    if (disposition === 'create_time_block') {
      const title = typeof prop.args.title === 'string' && prop.args.title.trim()
        ? prop.args.title.trim()
        : 'Focused Block';
      const dur =
        typeof prop.args.durationMinutes === 'number' && Number.isFinite(prop.args.durationMinutes)
          ? Math.max(10, Math.min(240, Math.round(prop.args.durationMinutes)))
          : 30;
      const scheduledTime = typeof prop.args.scheduledTime === 'string' ? prop.args.scheduledTime : undefined;
      const category = typeof prop.args.category === 'string' ? prop.args.category : 'deep-work';
      const energy =
        prop.args.energy === 'deep' || prop.args.energy === 'calm' || prop.args.energy === 'steady'
          ? prop.args.energy
          : 'steady';
      const createdBlockId = createTimeBlock({
        title,
        date: today,
        scheduledTime,
        durationMinutes: dur,
        category,
        energy,
        inTimeline: true,
      });
      if (!createdBlockId) {
        showToast('Could not create block — enter a valid title.');
        return;
      }
      executed = {
        ...executed,
        summary: `Created "${title}" (${dur}m)${scheduledTime ? ` at ${scheduledTime}` : ''}`,
        undoKind: 'delete_block',
        undoTargetId: createdBlockId,
      };
      showToast(`Applied: ${title}`);
    } else if (disposition === 'add_habit') {
      const name = typeof prop.args.name === 'string' && prop.args.name.trim()
        ? prop.args.name.trim()
        : 'Daily Anchor';
      const pillar = typeof prop.args.pillar === 'string' ? prop.args.pillar : 'mind';
      const cue = typeof prop.args.cue === 'string' ? prop.args.cue : '';
      addHabit(name, pillar, cue, true);
      executed = {
        ...executed,
        summary: `Added habit "${name}"`,
        undoKind: 'none',
      };
      showToast(`Added habit: ${name}`);
    }

    setHub((prev) => ({
      ...prev,
      proposals: prev.proposals.filter((p) => p.id !== prop.id),
      executedActions: [executed, ...prev.executedActions].slice(0, 20),
    }));
  };

  const handleConfirmDeny = (prop: AgentProposal) => {
    const reason = denyReasonDraft.trim() || 'Not needed right now';
    setHub((prev) => ({
      ...prev,
      proposals: prev.proposals.filter((p) => p.id !== prop.id),
      deniedFeedback: [
        { proposalId: prop.id, toolName: prop.toolName, userReason: reason, timestampMs: Date.now() },
        ...prev.deniedFeedback,
      ].slice(0, 20),
    }));
    setDenyTargetId(null);
    setDenyReasonDraft('');
    showToast('Denied and saved preference for future turns');
  };

  const handleParseRoundTrip = () => {
    const calls = parseUniversalToolCalls(roundTripInput);
    if (calls.length === 0) {
      showToast('No valid JSON / <tool_call> / JSON-RPC tool calls detected');
      return;
    }
    const staged: AgentProposal[] = [];
    let blocked = 0;
    calls.forEach((c, idx) => {
      if (c.toolName === 'modify_hard_alarm') {
        blocked++;
        return;
      }
      staged.push({
        id: nextMonotonicId(`rt_${idx}`),
        toolName: c.toolName,
        title: c.toolName === 'create_time_block' ? String(c.args.title ?? 'Time Block') : c.toolName,
        summary: `Parsed via ${c.source}: ${c.toolName} ${JSON.stringify(c.args)}`,
        args: c.args,
        argsJson: JSON.stringify(c.args),
        roleId: hub.roleId,
        createdAt: Date.now(),
      });
    });
    setHub((prev) => ({ ...prev, proposals: [...prev.proposals, ...staged] }));
    setRoundTripInput('');
    if (staged.length > 0) setTab('queue');
    showToast(
      `Staged ${staged.length} tool call(s)${blocked > 0 ? ` · blocked ${blocked} unsafe call(s)` : ''}`
    );
  };

  const tabs: Array<{ id: AiHubTabId; label: string }> = [
    { id: 'agent', label: 'Agent' },
    { id: 'squads', label: 'Squads' },
    { id: 'connect', label: 'Connect' },
    { id: 'tools', label: 'MCP Tools' },
    { id: 'queue', label: hub.proposals.length > 0 ? `Queue (${hub.proposals.length})` : 'Queue' },
    { id: 'gateway', label: 'Gateway' },
  ];

  const slashChips = ['/help', '/status', '/oauth', '/connect', '/tools', '/squad plan_audit'];

  return (
    <div className="space-y-3">
      {/* Sticky Workspace Header + 5-Tab Segment Bar (1:1 Native AiHubV3Screen.kt) */}
      <div className="rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] p-3 sm:p-4 space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0">
            <h1 className="font-display text-lg font-semibold tracking-tight text-[var(--text)]">
              AI Hub &amp; Harness V3
            </h1>
            <p className="font-mono-num text-[11px] text-[var(--text-3)]">
              {activeRole.label} · {hub.flightMode} · {MCP_TOOL_CATALOG.length} MCP tools · Hard alarms locked
            </p>
          </div>
          <span className="inline-flex items-center gap-1 text-[11px] font-medium text-[var(--ok)]">
            <ShieldCheck className="h-3.5 w-3.5" />
            Offline local harness · No external API auto-connected
          </span>
        </div>

        <div className="flex flex-wrap gap-2 text-[11px] text-[var(--text-2)]">
          <span className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
            {hub.apiKeyHint ? 'Key hint saved' : 'Mode: Offline only'}
          </span>
          <span className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
            Pending: {hub.proposals.length}
          </span>
          <span className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
            Executed: {hub.executedActions.length}
          </span>
          <span className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
            Denied: {hub.deniedFeedback.length}
          </span>
        </div>

        {/* 6-Tab Segment Bar */}
        <div
          role="tablist"
          aria-label="AI Hub V3 Sections"
          className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-6"
        >
          {tabs.map((t) => {
            const active = tab === t.id;
            return (
              <button
                key={t.id}
                role="tab"
                type="button"
                aria-selected={active}
                onClick={() => setTab(t.id)}
                className={`min-h-[44px] sm:min-h-[40px] rounded-[var(--radius-small)] px-1.5 text-[11px] font-semibold transition-colors sm:text-xs ${
                  active
                    ? 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text)]'
                    : 'border border-transparent text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <span className="truncate">{t.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* ==================== TAB 1: AGENT ==================== */}
      {tab === 'agent' && (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-3">
          {/* Left: Controls (Role & Flight Mode) */}
          <div className="space-y-3 lg:col-span-1">
            <section className="cairn-card space-y-2.5">
              <p className="text-[11px] font-semibold text-[var(--text-2)]">Flight Mode (Autonomy)</p>
              <div className="grid grid-cols-3 gap-1.5">
                {AGENT_FLIGHT_MODES.map((m) => {
                  const active = hub.flightMode === m.id;
                  return (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => setHub((prev) => ({ ...prev, flightMode: m.id }))}
                      className={`min-h-[40px] rounded-[var(--radius-ctrl)] border px-2 text-xs font-semibold transition-colors ${
                        active
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {m.label}
                    </button>
                  );
                })}
              </div>
              <p className="text-[11px] leading-snug text-[var(--text-2)]">
                {AGENT_FLIGHT_MODES.find((m) => m.id === hub.flightMode)?.summary}
              </p>
            </section>

            <section className="cairn-card space-y-2">
              <p className="text-[11px] font-semibold text-[var(--text-2)]">Specialist Role</p>
              <div className="grid grid-cols-2 gap-1.5">
                {AGENT_ROLE_PRESETS.map((r) => {
                  const active = hub.roleId === r.id;
                  return (
                    <button
                      key={r.id}
                      type="button"
                      onClick={() =>
                        setHub((prev) => ({
                          ...prev,
                          roleId: r.id,
                          flightMode: r.readOnly ? 'SPACEDIVE' : prev.flightMode,
                        }))
                      }
                      className={`flex min-h-[44px] flex-col items-start justify-center rounded-[var(--radius-ctrl)] border px-2.5 py-1.5 text-left transition-colors ${
                        active
                          ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)] hover:border-[var(--line-strong)]'
                      }`}
                    >
                      <span className="text-xs font-semibold">{r.shortLabel}</span>
                      <span
                        className={`text-[10px] ${
                          active ? 'opacity-80' : 'text-[var(--text-2)]'
                        }`}
                      >
                        {
                          {
                            planner: 'Time blocks',
                            daily_coach: 'Next lever',
                            habit_debugger: 'Friction',
                            learning_companion: 'SM-2 recall',
                            plugin_architect: 'Blueprints',
                            safe_auditor: 'Read-only',
                          }[r.id]
                        }
                      </span>
                    </button>
                  );
                })}
              </div>
              <p className="text-[11px] leading-snug text-[var(--text-2)]">{activeRole.description}</p>
            </section>
          </div>

          {/* Right: Conversation Thread + Slash CLI */}
          <div className="space-y-3 lg:col-span-2">
            <section className="cairn-card flex flex-col gap-3">
              {/* Contextual Prompts */}
              <div className="flex flex-wrap gap-1.5">
                {[
                  'Find my next open slot and protect 30m focus',
                  'Audit today with Safe Auditor',
                  'Help me catch up on due Feynman recall',
                  'Delete my wake up alarm',
                ].map((sample) => (
                  <button
                    key={sample}
                    type="button"
                    onClick={() => handleDispatch(sample)}
                    className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-left text-[11px] font-medium text-[var(--text-2)] transition-colors hover:border-[var(--ember)] hover:text-[var(--text)]"
                  >
                    {sample}
                  </button>
                ))}
              </div>

              {/* Messages */}
              <div className="max-h-[420px] space-y-2.5 overflow-y-auto pr-1">
                {hub.messages.map((msg) => {
                  const isUser = msg.role === 'user';
                  const isSys = msg.role === 'system';
                  const expanded = expandedTraceId === msg.id;
                  return (
                    <div
                      key={msg.id}
                      className={`rounded-[var(--radius-ctrl)] border p-3 text-xs ${
                        isUser
                          ? 'ml-auto max-w-[88%] border-[var(--ember)]/40 bg-[var(--ember-soft)] text-[var(--text)]'
                          : isSys
                          ? 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)]/60 text-[var(--text)]'
                      }`}
                    >
                      <div className="mb-1 flex items-center justify-between gap-2">
                        <span className="font-semibold text-[var(--text)]">
                          {isUser ? 'You' : msg.title ?? 'Cairn Harness'}
                        </span>
                        {msg.providerLabel && (
                          <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                            {msg.providerLabel}
                          </span>
                        )}
                      </div>
                      <pre className="whitespace-pre-wrap break-words font-sans text-xs leading-relaxed text-[var(--text)]">
                        {msg.text}
                      </pre>
                      {msg.traceSteps && msg.traceSteps.length > 0 && (
                        <div className="mt-2 border-t border-[var(--line)] pt-2">
                          <button
                            type="button"
                            onClick={() => setExpandedTraceId(expanded ? null : msg.id)}
                            className="inline-flex items-center gap-1 font-mono-num text-[10px] font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                          >
                            {expanded ? (
                              <ChevronDown className="h-3 w-3" />
                            ) : (
                              <ChevronRight className="h-3 w-3" />
                            )}
                            {msg.traceSteps.length} step trace(s)
                          </button>
                          {expanded && (
                            <div className="mt-1.5 space-y-1">
                              {msg.traceSteps.map((st) => (
                                <div
                                  key={`${msg.id}-${st.stepIndex}`}
                                  className="flex items-start justify-between gap-2 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[10px]"
                                >
                                  <span className="text-[var(--text)]">{st.summary}</span>
                                  <span
                                    className={`shrink-0 font-mono-num font-semibold ${
                                      st.ok ? 'text-[var(--ok)]' : 'text-[var(--danger)]'
                                    }`}
                                  >
                                    {st.phase}
                                  </span>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              {/* Quick Slash CLI Strip */}
              <div className="flex flex-wrap items-center gap-1.5 border-t border-[var(--line)] pt-2.5">
                <Terminal className="h-3.5 w-3.5 text-[var(--text-3)]" />
                {slashChips.map((chip) => (
                  <button
                    key={chip}
                    type="button"
                    onClick={() => {
                      if (chip.includes('plan_audit')) {
                        setPromptDraft(`${chip} `);
                      } else {
                        handleDispatch(chip);
                      }
                    }}
                    className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 font-mono-num text-[10px] font-medium text-[var(--text-2)] hover:border-[var(--ember)] hover:text-[var(--text)]"
                  >
                    {chip}
                  </button>
                ))}
              </div>

              {/* Composer */}
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={promptDraft}
                  onChange={(e) => setPromptDraft(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') handleDispatch();
                  }}
                  placeholder="Ask your harness or type /help, /status, /squad plan_audit..."
                  className="min-h-[44px] min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs text-[var(--text)] placeholder:text-[var(--text-3)]"
                />
                <button
                  type="button"
                  onClick={() => handleDispatch()}
                  aria-label="Send prompt or command"
                  className="flex min-h-[44px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                >
                  <Send className="h-3.5 w-3.5" /> Run
                </button>
              </div>
            </section>
          </div>
        </div>
      )}

      {/* ==================== TAB 2: SQUADS ==================== */}
      {tab === 'squads' && (
        <div className="space-y-3">
          <section className="cairn-card space-y-2.5">
            <label htmlFor="squad-goal" className="text-xs font-semibold text-[var(--text-2)]">
              Shared Squad Goal
            </label>
            <input
              id="squad-goal"
              type="text"
              value={squadGoal}
              onChange={(e) => setSquadGoal(e.target.value)}
              placeholder="e.g., Plan tomorrow around 2 deep sprints and protect evening rest"
              className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs text-[var(--text)]"
            />
          </section>

          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {AGENT_SQUAD_PRESETS.map((sq) => (
              <section key={sq.id} className="cairn-card flex flex-col justify-between gap-3">
                <div className="space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <Users className="h-4 w-4 text-[var(--ember-text)]" />
                      <h3 className="text-sm font-semibold text-[var(--text)]">{sq.label}</h3>
                    </div>
                    <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                      {sq.roles.length} agents
                    </span>
                  </div>
                  <p className="text-xs leading-relaxed text-[var(--text-2)]">{sq.description}</p>
                  <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                    {sq.roles
                      .map((rid) => AGENT_ROLE_PRESETS.find((r) => r.id === rid)?.shortLabel ?? rid)
                      .join(' → ')}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => handleRunSquad(sq.id, squadGoal)}
                  className="inline-flex min-h-[42px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  <Play className="h-3.5 w-3.5" /> Run Squad
                </button>
              </section>
            ))}
          </div>
        </div>
      )}

      {/* ==================== TAB 3: CONNECT ==================== */}
      {tab === 'connect' && (
        <div className="space-y-3">
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
            {/* OpenRouter 1-Tap OAuth PKCE */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <KeyRound className="h-4 w-4 text-[var(--ember-text)]" />
                  <h3 className="text-sm font-semibold text-[var(--text)]">OpenRouter OAuth 2.0 PKCE</h3>
                </div>
                <span className="text-[11px] font-semibold text-[var(--ok)]">Compliant</span>
              </div>
              <p className="text-xs text-[var(--text-2)]">
                Public-client S256 PKCE authorization targeting <code className="font-mono-num">cairn://auth/callback</code>. Live token exchange &amp; Keystore vault storage run inside the Android app.
              </p>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => void handleStartPkce()}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Generate PKCE Auth URL
                </button>
                {pkcePreview && (
                  <button
                    type="button"
                    onClick={() => copyText(pkcePreview.authUrl, 'OpenRouter PKCE URL')}
                    className="inline-flex min-h-[40px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                  >
                    <Copy className="h-3.5 w-3.5" /> Copy Auth URL
                  </button>
                )}
              </div>
              {pkcePreview && (
                <div className="cairn-sunken space-y-2 p-2.5">
                  <p className="font-mono-num text-[10px] break-all text-[var(--text-2)]">
                    {pkcePreview.authUrl}
                  </p>
                  <div className="flex gap-2">
                    <input
                      type="text"
                      value={callbackInput}
                      onChange={(e) => setCallbackInput(e.target.value)}
                      placeholder="Test callback: cairn://auth/callback?code=..."
                      className="min-h-[38px] min-w-0 flex-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px]"
                    />
                    <button
                      type="button"
                      onClick={handleValidateCallback}
                      className="min-h-[38px] rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-[11px] font-semibold"
                    >
                      Validate
                    </button>
                  </div>
                </div>
              )}
              <div className="space-y-1 pt-1">
                <p className="text-[11px] font-semibold text-[var(--text-2)]">Recommended Models</p>
                <div className="flex flex-wrap gap-1.5">
                  {OPENROUTER_RECOMMENDED_MODELS.map((m) => (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => setHub((prev) => ({ ...prev, selectedByokId: 'openrouter', selectedModel: m.id }))}
                      className={`rounded-[var(--radius-small)] border px-2 py-1 font-mono-num text-[10px] ${
                        hub.selectedModel === m.id
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                      }`}
                    >
                      {m.id.includes(':free') ? 'FREE · ' : ''}
                      {m.label.split(' (')[0]}
                    </button>
                  ))}
                </div>
              </div>
            </section>

            {/* OpenCode / Goose / Ollama CLI Bridge */}
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center gap-2">
                <Link2 className="h-4 w-4 text-[var(--ember-text)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">Open-Source CLI Bridge</h3>
              </div>
              <div className="flex gap-2">
                <input
                  type="text"
                  value={hub.serverUrl}
                  onChange={(e) => setHub((prev) => ({ ...prev, serverUrl: e.target.value }))}
                  placeholder="http://127.0.0.1:4096"
                  className="min-h-[40px] min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 font-mono-num text-xs"
                />
                <button
                  type="button"
                  disabled={probingServer}
                  onClick={() => void handleProbeServer()}
                  className="min-h-[40px] shrink-0 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  {probingServer ? 'Testing…' : 'Test Connection'}
                </button>
              </div>
              {serverProbeStatus && (
                <p className="cairn-sunken px-2.5 py-2 text-[11px] text-[var(--text-2)]">
                  {serverProbeStatus}
                </p>
              )}
              <div className="space-y-1.5">
                {CLI_LAUNCH_RECIPES.map((rec) => (
                  <div key={rec.id} className="cairn-sunken flex items-start justify-between gap-2 p-2.5">
                    <div className="min-w-0">
                      <p className="text-xs font-semibold text-[var(--text)]">{rec.title}</p>
                      <pre className="mt-0.5 overflow-x-auto font-mono-num text-[10px] text-[var(--text-2)]">
                        {rec.command}
                      </pre>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setHub((prev) => ({ ...prev, serverUrl: rec.defaultUrl }));
                        copyText(rec.command, rec.title);
                      }}
                      className="shrink-0 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[10px] font-semibold"
                    >
                      Copy
                    </button>
                  </div>
                ))}
              </div>
            </section>
          </div>

          {/* Zero-API Share Round-Trip */}
          <section className="cairn-card space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
                <h3 className="text-sm font-semibold text-[var(--text)]">Zero-API Share Round-Trip</h3>
              </div>
              <button
                type="button"
                onClick={() =>
                  copyText(
                    buildRoundTripBrief(state, squadGoal, hub.roleId, hub.flightMode, today),
                    'Zero-API Round-Trip brief'
                  )
                }
                className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
              >
                <Copy className="h-3.5 w-3.5" /> Copy Brief for Any AI App
              </button>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Paste a reply containing JSON <code className="font-mono-num">toolCalls</code>, Hermes{' '}
              <code className="font-mono-num">&lt;tool_call&gt;</code>, or JSON-RPC to stage verified proposals in Queue.
            </p>
            <textarea
              value={roundTripInput}
              onChange={(e) => setRoundTripInput(e.target.value)}
              rows={3}
              placeholder='Paste reply, e.g. {"toolCalls":[{"name":"create_time_block","args":{"title":"Evening Read","durationMinutes":25}}]}'
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] p-2.5 font-mono-num text-[11px]"
            />
            <button
              type="button"
              onClick={handleParseRoundTrip}
              className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
            >
              Parse &amp; Stage into Queue
            </button>
          </section>

          {/* BYOK Provider Presets (Never persist raw API keys in web preview) */}
          <section className="cairn-card space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 className="text-sm font-semibold text-[var(--text)]">BYOK Provider Presets</h3>
              <span className="text-[11px] text-[var(--text-3)]">
                Keys stay memory-only in browser preview; Keystore vault on Android
              </span>
            </div>
            <div className="flex flex-wrap gap-1.5">
              {BYOK_PRESETS.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() =>
                    setHub((prev) => ({
                      ...prev,
                      selectedByokId: p.id,
                      selectedModel: p.defaultModel,
                    }))
                  }
                  className={`rounded-[var(--radius-small)] border px-2.5 py-1.5 text-xs font-semibold ${
                    hub.selectedByokId === p.id
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  }`}
                >
                  {p.label}
                </button>
              ))}
            </div>
            {(() => {
              const preset = BYOK_PRESETS.find((p) => p.id === hub.selectedByokId) ?? BYOK_PRESETS[0];
              return (
                <div className="cairn-sunken space-y-2 p-2.5 text-xs">
                  <p className="text-[var(--text-2)]">
                    <span className="font-semibold text-[var(--text)]">{preset.label}</span> · {preset.freeModelHint}
                  </p>
                  <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                    {preset.baseUrl} · model: {preset.defaultModel}
                  </p>
                  <div className="flex gap-2">
                    <input
                      type="password"
                      value={apiKeyDraft}
                      onChange={(e) => setApiKeyDraft(e.target.value)}
                      placeholder="Optional session key (not saved to localStorage)"
                      className="min-h-[38px] min-w-0 flex-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px]"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        setApiKeyDraft('');
                        showToast('Cleared in-memory key field (use Android Keystore vault for persistence)');
                      }}
                      className="min-h-[38px] rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-3 text-[11px] font-semibold"
                    >
                      Clear
                    </button>
                  </div>
                </div>
              );
            })()}
          </section>

          {/* Honest Provider OAuth Policy Matrix */}
          <section className="cairn-card space-y-2.5">
            <h3 className="text-sm font-semibold text-[var(--text)]">Provider OAuth Policy Matrix</h3>
            <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
              {PROVIDER_OAUTH_POLICY_MATRIX.map((pol) => {
                const restricted = pol.status === 'TOS_RESTRICTED';
                return (
                  <div
                    key={pol.id}
                    className="rounded-[var(--radius-ctrl)] border p-3 text-xs"
                    style={{
                      backgroundColor: restricted ? 'var(--danger-soft)' : 'var(--surface-sunken)',
                      borderColor: restricted
                        ? 'color-mix(in srgb, var(--danger) 35%, transparent)'
                        : 'var(--line)',
                    }}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <p className="font-semibold text-[var(--text)]">{pol.providerName}</p>
                      <span
                        className={`shrink-0 text-[10px] font-semibold ${
                          restricted ? 'text-[var(--danger)]' : 'text-[var(--ok)]'
                        }`}
                      >
                        {restricted && <AlertTriangle className="mr-0.5 inline h-3 w-3" />}
                        {pol.badge}
                      </span>
                    </div>
                    <p className="mt-1 text-[11px] leading-snug text-[var(--text-2)]">{pol.summary}</p>
                    <p className="mt-1 text-[11px] font-medium text-[var(--text)]">
                      {pol.recommendedWorkaround}
                    </p>
                  </div>
                );
              })}
            </div>
          </section>

          {/* Open-Source Config Exports */}
          <section className="cairn-card flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-semibold text-[var(--text)]">Export Config Bundles</span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'opencode', label: 'opencode.json', fn: () => exportOpenCodeConfigJson(state.plugins.length) },
                  { id: 'mcp', label: '.mcp.json', fn: () => exportMcpJsonConfig() },
                  { id: 'a2a', label: 'A2A Card', fn: () => exportA2aAgentCard() },
                ] as const
              ).map((exp) => (
                <button
                  key={exp.id}
                  type="button"
                  onClick={() => copyText(exp.fn(), exp.label)}
                  className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 font-mono-num text-[11px] font-semibold"
                >
                  <Copy className="h-3 w-3" /> {exp.label}
                </button>
              ))}
            </div>
          </section>
        </div>
      )}

      {/* ==================== TAB 4: MCP TOOLS ==================== */}
      {tab === 'tools' && (
        <div className="space-y-3">
          <section className="cairn-card space-y-3">
            <div className="flex items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3">
              <Search className="h-4 w-4 text-[var(--text-3)]" />
              <input
                type="text"
                value={toolSearch}
                onChange={(e) => setToolSearch(e.target.value)}
                placeholder="Search MCP tools..."
                className="min-h-[42px] min-w-0 flex-1 bg-transparent text-xs text-[var(--text)] focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
              {filteredTools.map((tool) => (
                <div key={tool.name} className="cairn-sunken flex flex-col justify-between gap-2 p-3">
                  <div className="space-y-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="flex items-center gap-1.5 text-xs font-semibold text-[var(--text)]">
                        <Wrench className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                        {tool.title}
                      </span>
                      <span
                        className={`font-mono-num text-[10px] font-semibold ${
                          tool.risk === 'READ' ? 'text-[var(--ok)]' : 'text-[var(--warn)]'
                        }`}
                      >
                        {tool.risk}
                      </span>
                    </div>
                    <p className="font-mono-num text-[10px] text-[var(--text-3)]">{tool.name}</p>
                    <p className="text-[11px] leading-snug text-[var(--text-2)]">{tool.description}</p>
                  </div>
                  <div className="flex items-center justify-between gap-2 border-t border-[var(--line)] pt-2">
                    <span className="font-mono-num text-[10px] text-[var(--text-3)]">{tool.schemaHint}</span>
                    {tool.risk === 'READ' || tool.name === 'modify_hard_alarm' ? (
                      <button
                        type="button"
                        onClick={() => {
                          const res = executeReadOnlyMcpTool(tool.name, {}, state, today);
                          setToolOutput({
                            name: tool.name,
                            ok: res.ok,
                            json: JSON.stringify(res, null, 2),
                          });
                        }}
                        className="min-h-[32px] shrink-0 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                      >
                        Dry Run
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          setPromptDraft(`/mcp ${tool.name} ${tool.schemaHint}`);
                          setTab('agent');
                        }}
                        className="min-h-[32px] shrink-0 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text-2)]"
                      >
                        Load CLI
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>

            {toolOutput && (
              <div className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] p-3">
                <div className="mb-1 flex items-center justify-between">
                  <span className="font-mono-num text-xs font-semibold text-[var(--text)]">
                    {toolOutput.name} · {toolOutput.ok ? 'OK' : 'BLOCKED'}
                  </span>
                  <button
                    type="button"
                    onClick={() => setToolOutput(null)}
                    aria-label="Close dry run output"
                    className="p-1 text-[var(--text-2)]"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                </div>
                <pre className="max-h-56 overflow-auto font-mono-num text-[10px] text-[var(--text-2)]">
                  {toolOutput.json}
                </pre>
              </div>
            )}
          </section>
        </div>
      )}

      {/* ==================== TAB 5: QUEUE ==================== */}
      {tab === 'queue' && (
        <div className="space-y-3">
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Pending Proposals ({hub.proposals.length})
              </h3>
              {hub.proposals.length > 0 && (
                <button
                  type="button"
                  onClick={() => setHub((prev) => ({ ...prev, proposals: [] }))}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--danger)]"
                >
                  <Trash2 className="h-3.5 w-3.5" /> Clear All
                </button>
              )}
            </div>

            {hub.proposals.length === 0 ? (
              <div className="cairn-sunken py-8 text-center">
                <Bot className="mx-auto mb-1.5 h-5 w-5 text-[var(--text-3)]" />
                <p className="text-xs font-semibold text-[var(--text)]">Queue is clear</p>
                <p className="mt-0.5 text-[11px] text-[var(--text-2)]">
                  Run a Planner prompt, Squad, or Zero-API Round-Trip to stage actions for review.
                </p>
              </div>
            ) : (
              <div className="space-y-2">
                {hub.proposals.map((prop) => (
                  <div key={prop.id} className="cairn-sunken space-y-2 p-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-xs font-semibold text-[var(--text)]">{prop.title}</p>
                        <p className="text-[11px] text-[var(--text-2)]">{prop.summary}</p>
                      </div>
                      <span className="font-mono-num text-[10px] text-[var(--text-3)]">{prop.toolName}</span>
                    </div>
                    {denyTargetId === prop.id ? (
                      <div className="flex gap-2">
                        <input
                          type="text"
                          value={denyReasonDraft}
                          onChange={(e) => setDenyReasonDraft(e.target.value)}
                          placeholder="Why deny? (teaches next turn)"
                          className="min-h-[36px] min-w-0 flex-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px]"
                        />
                        <button
                          type="button"
                          onClick={() => handleConfirmDeny(prop)}
                          className="min-h-[36px] rounded-[var(--radius-small)] bg-[var(--danger)] px-3 text-[11px] font-semibold text-white"
                        >
                          Save Deny
                        </button>
                      </div>
                    ) : (
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() => handleApproveProposal(prop)}
                          className="inline-flex min-h-[38px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ok)] px-3 text-xs font-semibold text-white"
                        >
                          <Check className="h-3.5 w-3.5" /> Approve Once
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setDenyTargetId(prop.id);
                            setDenyReasonDraft('');
                          }}
                          className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text-2)]"
                        >
                          Deny + Teach
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="cairn-card space-y-2">
            <h3 className="text-sm font-semibold text-[var(--text)]">
              Executed History ({hub.executedActions.length})
            </h3>
            {hub.executedActions.length === 0 ? (
              <p className="text-xs text-[var(--text-2)]">No approved actions recorded yet.</p>
            ) : (
              <div className="space-y-1.5">
                {hub.executedActions.map((act) => {
                  const undoCheck =
                    act.undoKind === 'delete_block'
                      ? resolveAiUndoBlockTarget(state.timeBlocks, act.undoTargetId)
                      : { target: null, stale: true };
                  return (
                    <div
                      key={act.id}
                      className="cairn-sunken flex items-center justify-between gap-2 px-3 py-2 text-xs"
                    >
                      <span className="truncate text-[var(--text)]">{act.summary}</span>
                      {undoCheck.target && (
                        <button
                          type="button"
                          onClick={() => {
                            const current = resolveAiUndoBlockTarget(state.timeBlocks, act.undoTargetId);
                            if (!current.target) {
                              setHub((prev) => ({
                                ...prev,
                                executedActions: prev.executedActions.filter((a) => a.id !== act.id),
                              }));
                              showToast('That AI-created block was already removed.');
                              return;
                            }
                            deleteBlock(current.target.id);
                            setHub((prev) => ({
                              ...prev,
                              executedActions: prev.executedActions.filter((a) => a.id !== act.id),
                            }));
                            showToast(`Undid "${current.target.title}"`);
                          }}
                          className="inline-flex shrink-0 items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[10px] font-semibold"
                        >
                          <RotateCcw className="h-3 w-3" /> Undo
                        </button>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </section>

          {hub.deniedFeedback.length > 0 && (
            <section className="cairn-card space-y-2">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold text-[var(--text-2)]">
                  Denied Preferences ({hub.deniedFeedback.length})
                </h3>
                <button
                  type="button"
                  onClick={() => setHub((prev) => ({ ...prev, deniedFeedback: [] }))}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  Reset
                </button>
              </div>
              {hub.deniedFeedback.slice(0, 5).map((d) => (
                <p key={d.proposalId} className="text-[11px] text-[var(--text-2)]">
                  <span className="font-mono-num font-semibold text-[var(--text)]">{d.toolName}</span>: {d.userReason}
                </p>
              ))}
            </section>
          )}
        </div>
      )}

      {tab === 'gateway' && <AiGatewayPanel />}
    </div>
  );
};
