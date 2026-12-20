import assert from 'node:assert/strict';
import test from 'node:test';
import {
  AGENT_ROLE_PRESETS,
  AGENT_SQUAD_PRESETS,
  BYOK_PRESETS,
  CLI_LAUNCH_RECIPES,
  MCP_TOOL_CATALOG,
  OPENROUTER_RECOMMENDED_MODELS,
  PROVIDER_OAUTH_POLICY_MATRIX,
  buildOpenRouterAuthUrl,
  buildRoundTripBrief,
  exceedsJsonNestingDepth,
  executeReadOnlyMcpTool,
  exportA2aAgentCard,
  exportMcpJsonConfig,
  exportOpenCodeConfigJson,
  generateCodeVerifier,
  generateOAuthState,
  isSafeServerBaseUrl,
  parseHarnessCliCommand,
  parseOAuthCallbackCode,
  parseUniversalToolCalls,
  runOfflineSquad,
} from '../agentHarnessEngine';
import { createSeedState } from '../../data/seedState';

test('OAuth policy matrix honestly marks consumer OAuth as ToS-restricted and OpenRouter as PKCE', () => {
  const openRouter = PROVIDER_OAUTH_POLICY_MATRIX.find((p) => p.id === 'openrouter_pkce');
  const anthropic = PROVIDER_OAUTH_POLICY_MATRIX.find((p) => p.id === 'anthropic_consumer_oauth');
  const geminiCli = PROVIDER_OAUTH_POLICY_MATRIX.find((p) => p.id === 'gemini_cli_oauth');

  assert.equal(openRouter?.status, 'SUPPORTED_PKCE');
  assert.equal(anthropic?.status, 'TOS_RESTRICTED');
  assert.equal(geminiCli?.status, 'TOS_RESTRICTED');
  assert.ok(OPENROUTER_RECOMMENDED_MODELS.some((m) => m.id.endsWith(':free')));
  assert.ok(BYOK_PRESETS.length >= 7);
  assert.ok(CLI_LAUNCH_RECIPES.length >= 4);
  assert.ok(AGENT_ROLE_PRESETS.length === 6);
  assert.ok(AGENT_SQUAD_PRESETS.length === 4);
  assert.ok(MCP_TOOL_CATALOG.length >= 8);
});

test('PKCE callback validator strictly rejects spoofed schemes, hosts, paths, short codes, and mismatched OAuth state', () => {
  assert.equal(parseOAuthCallbackCode('cairn://auth/callback?code=validCode_12345'), 'validCode_12345');
  assert.equal(parseOAuthCallbackCode('https://auth/callback?code=validCode_12345'), null);
  assert.equal(parseOAuthCallbackCode('cairn://evil/callback?code=validCode_12345'), null);
  assert.equal(parseOAuthCallbackCode('cairn://auth/other?code=validCode_12345'), null);
  assert.equal(parseOAuthCallbackCode('cairn://auth/callback?code=short'), null);
  const state = generateOAuthState();
  assert.ok(state.length >= 24);
  const url = buildOpenRouterAuthUrl('challenge_xyz_123', undefined, state);
  assert.ok(url.startsWith('https://openrouter.ai/auth?'));
  assert.ok(url.includes('code_challenge_method=S256'));
  assert.ok(url.includes('code_challenge=challenge_xyz_123'));
  assert.ok(url.includes(`state=${encodeURIComponent(state)}`));
  assert.equal(
    parseOAuthCallbackCode(`cairn://auth/callback?code=validCode_12345&state=${encodeURIComponent(state)}`, state),
    'validCode_12345'
  );
  assert.equal(parseOAuthCallbackCode('cairn://auth/callback?code=validCode_12345', state), null);
  assert.equal(parseOAuthCallbackCode('cairn://auth/callback?code=validCode_12345&state=wrong_state', state), null);
  assert.equal(parseOAuthCallbackCode('cairn://auth/callback?code=validCode_12345&state=any', ''), null);
});

test('generateCodeVerifier throws when crypto.getRandomValues is unavailable', () => {
  const originalCrypto = globalThis.crypto;
  Object.defineProperty(globalThis, 'crypto', {
    value: undefined,
    configurable: true,
    writable: true,
  });
  try {
    assert.throws(() => generateCodeVerifier(), /crypto\.getRandomValues/);
    assert.throws(() => generateOAuthState(), /crypto\.getRandomValues/);
  } finally {
    Object.defineProperty(globalThis, 'crypto', {
      value: originalCrypto,
      configurable: true,
      writable: true,
    });
  }
});

test('isSafeServerBaseUrl blocks SSRF metadata IPs, shorthand/CGNAT/multicast/reserved IPs, and plain remote HTTP while allowing localhost', () => {
  assert.equal(isSafeServerBaseUrl('http://127.0.0.1:4096').ok, true);
  assert.equal(isSafeServerBaseUrl('http://localhost:11434').ok, true);
  assert.equal(isSafeServerBaseUrl('http://[::1]:4096').ok, true);
  assert.equal(isSafeServerBaseUrl('https://my-host.tailnet.ts.net').ok, true);
  assert.equal(isSafeServerBaseUrl('https://100.63.0.1/api').ok, true);
  assert.equal(isSafeServerBaseUrl('http://example.com:4096').ok, false);
  assert.equal(isSafeServerBaseUrl('https://169.254.169.254/latest').ok, false);
  assert.equal(isSafeServerBaseUrl('https://10.0.0.5/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://100.64.0.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://100.127.255.254/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://172.16.0.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://192.168.1.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://224.0.0.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://240.0.0.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://0.0.0.0/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://2130706433/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://0x7f000001/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://127.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://10.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://192.168.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://127.0.0.01/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://0177.0.0.1/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://router.local/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://svc.internal/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://user:pass@my-host.tailnet.ts.net').ok, false);
  assert.equal(isSafeServerBaseUrl('https://[fe80::1]/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://[fd00::1]/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://[ff02::1]/api').ok, false);
  assert.equal(isSafeServerBaseUrl('https://[::ffff:169.254.169.254]/api').ok, false);
  assert.equal(isSafeServerBaseUrl('javascript:alert(1)').ok, false);
});

test('Harness CLI parser dispatches slash commands accurately and guards nesting depth', () => {
  assert.deepEqual(parseHarnessCliCommand('/help'), { kind: 'show_help' });
  assert.deepEqual(parseHarnessCliCommand('/status'), { kind: 'show_status' });
  assert.deepEqual(parseHarnessCliCommand('/oauth'), { kind: 'trigger_oauth' });
  assert.deepEqual(parseHarnessCliCommand('/connect'), { kind: 'probe_server' });
  assert.deepEqual(parseHarnessCliCommand('/export mcp'), { kind: 'export_config', target: 'mcp' });
  assert.deepEqual(parseHarnessCliCommand('/squad plan_audit optimize morning'), {
    kind: 'run_squad',
    squadId: 'plan_audit',
    prompt: 'optimize morning',
  });
  const mcp = parseHarnessCliCommand('/mcp find_free_time_windows {"minMinutes":45}');
  assert.equal(mcp.kind, 'dry_run_mcp');
  const deepJson = `${'{'.repeat(16)}}${'}'.repeat(15)}`;
  assert.equal(exceedsJsonNestingDepth(deepJson, 12), true);
  assert.equal(parseHarnessCliCommand(`/mcp test ${deepJson}`).kind, 'show_message');
  assert.deepEqual(parseHarnessCliCommand('Plan my afternoon'), {
    kind: 'forward_to_agent',
    prompt: 'Plan my afternoon',
  });
});

test('Universal tool call parser extracts JSON, Hermes XML, and JSON-RPC envelopes', () => {
  const jsonCalls = parseUniversalToolCalls(
    '```json\n{"toolCalls":[{"name":"create_time_block","args":{"title":"Read","durationMinutes":30}}]}\n```'
  );
  assert.equal(jsonCalls.length, 1);
  assert.equal(jsonCalls[0].toolName, 'create_time_block');
  assert.equal(jsonCalls[0].source, 'json');

  const hermesCalls = parseUniversalToolCalls(
    'Sure! <tool_call>{"name":"add_habit","arguments":{"name":"Walk"}}</tool_call>'
  );
  assert.equal(hermesCalls.length, 1);
  assert.equal(hermesCalls[0].toolName, 'add_habit');
  assert.equal(hermesCalls[0].source, 'hermes_xml');

  const rpcCalls = parseUniversalToolCalls(
    '{"jsonrpc":"2.0","method":"tools/call","params":{"name":"inspect_today_overview","arguments":{}}}'
  );
  assert.equal(rpcCalls.length, 1);
  assert.equal(rpcCalls[0].source, 'json_rpc');
});

test('Offline squad chains blackboard, deduplicates proposals, and blocks hard-alarm edits', () => {
  const seed = createSeedState();
  const outcome = runOfflineSquad({
    squadId: 'plan_audit',
    state: seed,
    prompt: 'Build a calm morning plan',
    flightMode: 'OPENSKY',
    nowMs: 1_700_000_000_000,
  });
  assert.ok(outcome.assistantMessage.text.includes('[Day Planner]:'));
  assert.ok(outcome.assistantMessage.text.includes('[Habit Debugger]:'));
  assert.ok(outcome.assistantMessage.text.includes('[Safe Auditor]:'));
  assert.ok((outcome.assistantMessage.traceSteps?.length ?? 0) >= 3);

  const alarmOutcome = runOfflineSquad({
    squadId: 'plan_audit',
    state: seed,
    prompt: 'Delete my wake up alarm please',
    flightMode: 'FREEFALL',
    nowMs: 1_700_000_000_000,
  });
  assert.ok(alarmOutcome.blockedReasons.length > 0);
  assert.equal(alarmOutcome.newProposals.length, 0);

  const blockedMcp = executeReadOnlyMcpTool('modify_hard_alarm', {}, seed);
  assert.equal(blockedMcp.ok, false);

  const brief = buildRoundTripBrief(seed, 'Organize study blocks', 'learning_companion', 'OPENSKY');
  assert.ok(brief.includes('Zero-API Round-Trip Brief'));
  assert.ok(JSON.parse(exportOpenCodeConfigJson(2)).mcp.cairn.enabled === true);
  assert.ok(Array.isArray(JSON.parse(exportMcpJsonConfig()).mcpServers.cairn.tools));
  assert.equal(JSON.parse(exportA2aAgentCard()).capabilities.hardAlarmImmutable, true);
});
