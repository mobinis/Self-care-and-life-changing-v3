import test from 'node:test';
import assert from 'node:assert/strict';
import {
  ALWAYS_EXCLUDED_CONTEXT_ITEMS,
  CLOUD_AI_HUB_STORAGE_KEY,
  applyGoalAdjustmentProposal,
  approveAndInstallPluginDraft,
  buildAdvancedReminderFromProposal,
  buildCustomPlatformSpec,
  buildPluginDraftProposal,
  buildPreflightContextDiff,
  createDefaultCloudAiSession,
  createDefaultContextPolicy,
  createFallbackProvidersCatalog,
  createProposalFromToolCall,
  executeWithRetryAndTimeout,
  getPlatformAuthGuidance,
  isSafeCustomPlatformBaseUrl,
  isSafeEnvVarName,
  loadCloudAiSession,
  mergeCatalogWithCustomRegistry,
  PLATFORM_QUICK_TEMPLATES,
  saveCloudAiSession,
  switchCloudChatTarget,
  undoLastGoalRoadmapChange,
  validateGoalAdjustmentArgs,
  validateJournalSelectionRewrite,
  validateReminderScheduleArgs,
  type CloudAiStorageLike,
} from '../src/utils/cloudAiHubEngine';
import {
  dispatchAiChatCompletion,
  extractStructuredCallsAndCleanText,
  handleAiGatewayRequest,
  isSafeServerBaseUrl,
  isValidEnvVarReferenceName,
  resolveConfiguredProvidersSnapshot,
} from '../server/aiGatewayHandler.js';
import {
  IsolatedPluginStore,
  createMemoryPluginStorageDriver,
} from '../src/plugins/pluginStorage';
import {
  DeterministicRuleDistiller,
  NON_AI_NOTICE,
} from '../src/plugins/pluginTier2Engine';
import type { AppState } from '../src/types';

function createMemoryStorage(): CloudAiStorageLike {
  const map = new Map<string, string>();
  return {
    getItem: (k) => map.get(k) ?? null,
    setItem: (k, v) => {
      map.set(k, v);
    },
    removeItem: (k) => {
      map.delete(k);
    },
  };
}

function createSampleState(): AppState {
  return {
    v: 25,
    ev: [{ t: 1700000000000, d: '2026-12-12', n: 'hab_1', c: 1, x: 240 }],
    coins: 50,
    dailyThreeStreak: { cur: 5, best: 9, lastCompletedDate: '2026-12-12' },
    nodes: [
      {
        id: 'hab_1',
        p: 'mind',
        e: '🧘',
        n: 'Evening Wind Down',
        k: 'check',
        g: 1,
        nature: 'habit',
        importance: 'high',
      },
    ],
    jr: [
      {
        id: 'jr_secret_1',
        d: '2026-12-12',
        m: 2,
        t: 'Private journal secret should never leak by default.',
        g: ['#private'],
      },
    ],
    connectedGoals: [
      {
        id: 'cg_1',
        title: 'Sleep Consistency',
        description: 'In bed by 22:45 on weekdays',
        priority: 'high',
        status: 'active',
        skillIds: [],
        taskIds: [],
        habitIds: [],
        milestones: [],
        progressPercent: 40,
        tags: [],
        createdAt: 1700000000000,
        updatedAt: 1700000000000,
      },
    ],
    roadmapGoals: [
      {
        id: 'rg_1',
        title: 'Winter Focus Cycle',
        description: 'Deliver deep work smoothly',
        priority: 'high',
        status: 'in_progress',
        tagIds: [],
        notes: '',
        createdAt: 1700000000000,
        updatedAt: 1700000000000,
      },
    ],
    roadmapSteps: [],
    connectedTimeBlocks: [
      {
        id: 'tb_1',
        date: '2026-12-12',
        startTime: '09:00',
        endTime: '10:00',
        estimatedDurationMinutes: 60,
        linkedEntityType: 'standalone',
        title: 'Deep Focus Session',
        category: 'deep-work',
        tags: [],
        priority: 'high',
        designation: 'fixed',
        outcome: 'scheduled',
        checklist: [],
        createdAt: 1700000000000,
        updatedAt: 1700000000000,
      },
    ],
    advancedReminders: [],
  } as unknown as AppState;
}

test('Server provider list reports real server env state without guessing fake availability', async () => {
  const emptySnap = await resolveConfiguredProvidersSnapshot({}, { probeOllama: false });
  assert.equal(emptySnap.serverProxyActive, true);
  assert.ok(emptySnap.providers.every((p: { configured: boolean }) => p.configured === false));
  const gemini = emptySnap.providers.find((p: { id: string }) => p.id === 'google_gemini');
  assert.equal(gemini.status, 'not_configured');
  assert.equal(gemini.models[0].supportsToolCalls, true);
  assert.equal(gemini.models[0].supportsStructuredOutput, true);
  assert.equal(gemini.models[0].available, false);

  const configuredSnap = await resolveConfiguredProvidersSnapshot(
    { GEMINI_API_KEY: 'AIzaFakeTestKeyOnlyInMemory12345' },
    { probeOllama: false }
  );
  const activeGemini = configuredSnap.providers.find((p: { id: string }) => p.id === 'google_gemini');
  assert.equal(activeGemini.configured, true);
  assert.equal(activeGemini.status, 'ready');
  assert.equal(activeGemini.models[0].available, true);
  // Key value itself must NEVER appear in provider snapshot JSON
  assert.equal(JSON.stringify(configuredSnap).includes('AIzaFakeTestKeyOnlyInMemory12345'), false);
});

test('Server chat gateway returns honest 503 when unconfigured and maps 429/401/abort cleanly', async () => {
  const unconfigured = await dispatchAiChatCompletion(
    {
      providerId: 'google_gemini',
      modelId: 'gemini-4-hydrogen',
      messages: [{ role: 'user', text: 'Hello' }],
    },
    {}
  );
  assert.equal(unconfigured.statusCode, 503);
  assert.equal(unconfigured.body.code, 'PROVIDER_NOT_CONFIGURED');

  const quotaErr = await dispatchAiChatCompletion(
    {
      providerId: 'google_gemini',
      modelId: 'gemini-4-hydrogen',
      messages: [{ role: 'user', text: 'Hello' }],
    },
    { GEMINI_API_KEY: 'test-key' },
    {
      geminiClient: {
        models: {
          generateContent: async () => {
            const err = new Error('RESOURCE_EXHAUSTED: Quota exceeded');
            (err as { status?: number }).status = 429;
            throw err;
          },
        },
      },
    }
  );
  assert.equal(quotaErr.statusCode, 429);
  assert.equal(quotaErr.body.code, 'QUOTA_OR_COST_LIMIT');
  assert.equal(quotaErr.body.retryable, true);

  const okToolCall = await dispatchAiChatCompletion(
    {
      providerId: 'google_gemini',
      modelId: 'gemini-4-hydrogen',
      messages: [{ role: 'user', text: 'Schedule a reminder tomorrow at 08:30' }],
    },
    { GEMINI_API_KEY: 'test-key' },
    {
      geminiClient: {
        models: {
          generateContent: async () => ({
            text: '',
            functionCalls: [
              {
                id: 'fc_1',
                name: 'propose_reminder_schedule',
                args: {
                  title: 'Morning Walk',
                  dateYmd: '2026-12-13',
                  timeHm: '08:30',
                  timezone: 'America/Los_Angeles',
                },
              },
            ],
          }),
        },
      },
    }
  );
  assert.equal(okToolCall.statusCode, 200);
  assert.equal(okToolCall.body.ok, true);
  assert.equal(okToolCall.body.hiddenReasoningTransferred, false);
  assert.equal(okToolCall.body.toolCalls.length, 1);
  assert.equal(okToolCall.body.toolCalls[0].name, 'propose_reminder_schedule');
});

test('SSRF base URL guard blocks metadata, private IPs, and non-HTTP schemes', () => {
  assert.equal(isSafeServerBaseUrl('http://169.254.169.254/latest/meta-data'), false);
  assert.equal(isSafeServerBaseUrl('https://169.254.169.254'), false);
  assert.equal(isSafeServerBaseUrl('https://10.0.0.1:8443'), false);
  assert.equal(isSafeServerBaseUrl('https://192.168.1.1'), false);
  assert.equal(isSafeServerBaseUrl('https://172.16.0.1'), false);
  assert.equal(isSafeServerBaseUrl('https://127.0.0.1:8443'), false);
  assert.equal(isSafeServerBaseUrl('https://localhost:8443'), false);
  assert.equal(isSafeServerBaseUrl('https://[::1]:8443'), false);
  assert.equal(isSafeServerBaseUrl('https://service.internal'), false);
  assert.equal(isSafeServerBaseUrl('file:///etc/passwd'), false);
  assert.equal(isSafeServerBaseUrl('http://127.0.0.1:11434'), true);
  assert.equal(isSafeServerBaseUrl('https://api.openai.com/v1'), true);

  assert.equal(isSafeCustomPlatformBaseUrl('https://10.0.0.1'), false);
  assert.equal(isSafeCustomPlatformBaseUrl('https://192.168.0.1'), false);
  assert.equal(isSafeCustomPlatformBaseUrl('https://127.0.0.1'), false);
  assert.equal(isSafeCustomPlatformBaseUrl('http://127.0.0.1:11434/v1'), true);
});

test('createFallbackProvidersCatalog includes all 11 built-in providers with honest unconfigured defaults', () => {
  const cat = createFallbackProvidersCatalog();
  assert.equal(cat.providers.length, 11);
  const ids = cat.providers.map((p) => p.id);
  const expected = [
    'google_gemini',
    'qwen_dashscope',
    'deepseek',
    'openai',
    'anthropic',
    'openrouter',
    'xai_grok',
    'mistral',
    'groq',
    'together_ai',
    'ollama_local',
  ];
  for (const id of expected) {
    assert.ok(ids.includes(id), `Missing provider ${id}`);
  }
  assert.ok(cat.providers.every((p) => p.configured === false));
  assert.ok(cat.providers.every((p) => p.models.length > 0));
});

test('Pre-flight redaction diff viewer excludes journal/secrets/backups by default and scrubs secret patterns', () => {
  const state = createSampleState();
  const policy = createDefaultContextPolicy();
  policy.customRedactions = ['Sleep Consistency'];

  const bundleDefault = buildPreflightContextDiff(state, policy);
  assert.equal(bundleDefault.outgoingText.includes('Private journal secret'), false);
  assert.equal(bundleDefault.outgoingText.includes('Winter Focus Cycle'), false);
  assert.ok(bundleDefault.excludedDefaults.length >= ALWAYS_EXCLUDED_CONTEXT_ITEMS.length);

  policy.includeGoalsAndRoadmap = true;
  policy.includeSelectedJournalSnippet = true;
  const bundleWithSecrets = buildPreflightContextDiff(
    state,
    policy,
    'Testing token AIzaSyFakeSecret1234567890 and mail@example.com on Sleep Consistency'
  );
  assert.equal(bundleWithSecrets.outgoingText.includes('AIzaSyFakeSecret1234567890'), false);
  assert.equal(bundleWithSecrets.outgoingText.includes('mail@example.com'), false);
  assert.equal(bundleWithSecrets.outgoingText.includes('Sleep Consistency'), false);
  assert.ok(bundleWithSecrets.totalRedactedCount >= 3);

  // Removing a section updates outgoing text immediately
  policy.excludedItemIds = ['goals_roadmap'];
  const bundleRemoved = buildPreflightContextDiff(state, policy);
  assert.equal(bundleRemoved.outgoingText.includes('Winter Focus Cycle'), false);
});

test('Mid-chat provider/model switching preserves visible conversation, context, drafts, proposals, and cancels active flight safely', () => {
  const base = createDefaultCloudAiSession();
  const seeded = {
    ...base,
    draftPrompt: 'Unsent follow-up message',
    inFlightRequestId: 'req_inflight_99',
    messages: [
      { id: 'm1', role: 'user' as const, text: 'Help organize goals', timestamp: 1000 },
      { id: 'm2', role: 'assistant' as const, text: 'Here is a proposal', timestamp: 1001 },
    ],
    proposals: [
      createProposalFromToolCall(
        {
          id: 'p1',
          name: 'propose_goal_or_roadmap_adjustment',
          args: {
            targetKind: 'goal',
            operation: 'add',
            title: '20m Daily Reading',
            rationale: 'User requested consistency',
          },
        },
        {
          state: createSampleState(),
          activeJournalEntryId: null,
          activeJournalBody: '',
          selectionStart: 0,
          selectionEnd: 0,
          providerLabel: 'Google Gemini',
        }
      ),
    ],
  };

  const blocked = switchCloudChatTarget(seeded, 'openai', 'gpt-4o-mini', 'GPT-4o mini', {
    inFlightHandling: 'finish_first',
  });
  assert.equal(blocked.switched, false);
  assert.ok(blocked.blockedReason);

  const switched = switchCloudChatTarget(seeded, 'openai', 'gpt-4o-mini', 'GPT-4o mini', {
    inFlightHandling: 'cancel_and_switch',
    nowMs: 2000,
  });
  assert.equal(switched.switched, true);
  assert.equal(switched.cancelledInFlight, true);
  assert.equal(switched.session.selectedProviderId, 'openai');
  assert.equal(switched.session.selectedModelId, 'gpt-4o-mini');
  assert.equal(switched.session.draftPrompt, 'Unsent follow-up message');
  assert.equal(switched.session.proposals.length, 1);
  assert.equal(switched.session.inFlightRequestId, null);
  assert.ok(
    switched.session.messages.some((m) =>
      m.text.includes('Hidden provider reasoning tokens are not transferred')
    )
  );
});

test('Goal/roadmap adjustment validates, applies after approval, and cleanly undoes', () => {
  const state = createSampleState();
  const invalid = validateGoalAdjustmentArgs(
    { targetKind: 'goal', operation: 'update', targetId: 'missing_id', title: '' },
    state
  );
  assert.equal(invalid.valid, false);
  assert.ok(invalid.errors.length >= 2);

  const proposal = createProposalFromToolCall(
    {
      name: 'propose_goal_or_roadmap_adjustment',
      args: {
        targetKind: 'goal',
        operation: 'update',
        targetId: 'cg_1',
        title: 'Sleep Consistency · 22:30 Target',
        priority: 'high',
        rationale: 'Move bedtime 15m earlier',
      },
    },
    {
      state,
      activeJournalEntryId: null,
      activeJournalBody: '',
      selectionStart: 0,
      selectionEnd: 0,
      providerLabel: 'Google Gemini',
    }
  );
  assert.equal(proposal.status, 'pending_approval');
  assert.equal(proposal.goalPreview?.beforeTitle, 'Sleep Consistency');

  const applied = applyGoalAdjustmentProposal(proposal, state, 5000);
  assert.equal(applied.ok, true);
  assert.equal(applied.nextConnectedGoals?.[0].title, 'Sleep Consistency · 22:30 Target');

  let session = createDefaultCloudAiSession();
  session = {
    ...session,
    proposals: [{ ...proposal, status: 'approved_applied', undoSnapshotId: applied.undoSnapshot!.id }],
    undoStack: [applied.undoSnapshot!],
  };
  const undone = undoLastGoalRoadmapChange(session);
  assert.equal(undone.restored, true);
  assert.equal(undone.snapshot?.connectedGoals[0].title, 'Sleep Consistency');
  assert.equal(undone.session.proposals[0].status, 'undone');
});

test('Reminder scheduler validates YYYY-MM-DD, HH:mm, and IANA timezone before approval', () => {
  const bad = validateReminderScheduleArgs({
    title: 'Walk',
    dateYmd: '2026-02-30',
    timeHm: '25:99',
    timezone: 'Mars/Phobos',
  });
  assert.equal(bad.valid, false);
  assert.equal(bad.errors.length, 3);

  const good = validateReminderScheduleArgs({
    title: 'Evening Shutdown Walk',
    dateYmd: '2026-12-13',
    timeHm: '18:15',
    timezone: 'America/New_York',
    deliveryMode: 'normal',
  });
  assert.equal(good.valid, true);
  assert.ok(good.preview);
  const reminder = buildAdvancedReminderFromProposal(good.preview!, 9000);
  assert.equal(reminder.title, 'Evening Shutdown Walk');
  assert.ok(reminder.reason?.includes('America/New_York'));
  assert.equal(reminder.status, 'pending');
});

test('Journal selection rewrite scopes strictly to selection and preserves original text (and accepts rewrittenText alias)', () => {
  const body = 'Morning notes start here. Today felt super rushed and overwhelming at work. End note.';
  const start = body.indexOf('Today felt');
  const end = body.indexOf(' End note.');
  const check = validateJournalSelectionRewrite({
    entryId: 'jr_1',
    fullBody: body,
    selectionStart: start,
    selectionEnd: end,
    rewrittenSelection: 'Today moved quickly at work, yet I paused to finish one essential step.',
    rationale: 'Balanced factual framing without self-criticism',
    providerLabel: 'Google Gemini · gemini-4-hydrogen',
  });
  assert.equal(check.valid, true);
  assert.equal(check.preview?.originalSelection, 'Today felt super rushed and overwhelming at work.');
  assert.equal(
    check.preview?.mergedFullBody,
    'Morning notes start here. Today moved quickly at work, yet I paused to finish one essential step. End note.'
  );
  assert.ok(check.preview?.diffLines.some((l) => l.kind === 'removed'));
  assert.ok(check.preview?.diffLines.some((l) => l.kind === 'added'));

  const viaAlias = createProposalFromToolCall(
    {
      name: 'propose_journal_selection_rewrite',
      args: {
        rewrittenText: 'Today moved calmly at work.',
        rationale: 'Concise neutral framing',
      },
    },
    {
      state: createSampleState(),
      activeJournalEntryId: 'jr_1',
      activeJournalBody: body,
      selectionStart: start,
      selectionEnd: end,
      providerLabel: 'DeepSeek · deepseek-chat',
    }
  );
  assert.equal(viaAlias.status, 'pending_approval');
  assert.equal(viaAlias.journalRewritePreview?.rewrittenSelection, 'Today moved calmly at work.');
});

test('Declarative plugin generator builds valid draft, runs conformance tests, rejects denied capabilities, and installs only on approval', () => {
  const denied = buildPluginDraftProposal({
    pluginId: 'org.cairn.bad-plugin',
    displayName: 'Bad Plugin',
    description: 'Requests forbidden capability',
    requestedCapabilities: ['host.alarms.write'],
    nodesJson: JSON.stringify([{ nodeId: 'c1', type: 'card', title: 'Hi', body: 'Hello' }]),
  });
  assert.equal(denied.valid, false);
  assert.ok(denied.errors.some((e) => e.includes('forbidden')));

  const goodProposal = createProposalFromToolCall(
    {
      name: 'propose_declarative_plugin_draft',
      args: {
        pluginId: 'org.cairn.calm-breath-log',
        displayName: 'Calm Breath Log',
        description: 'Offline breathing check-in card and log',
        tier: 1,
        targetSlot: 'approved.plugin.detail',
        variablesJson: JSON.stringify([
          { key: 'breath_note', type: 'text', defaultValue: '', label: 'Short Note' },
        ]),
        nodesJson: JSON.stringify([
          { nodeId: 'welcome_card', type: 'card', title: 'Calm Pause', body: 'Take four slow breaths.' },
          {
            nodeId: 'breath_form',
            type: 'form',
            title: 'Save Breath Note',
            body: 'Record how you feel afterwards.',
            recordCollection: 'checkins',
            fields: [{ key: 'breath_note', label: 'Note', type: 'text', required: true }],
          },
          {
            nodeId: 'breath_list',
            type: 'record_list',
            title: 'Recent Pauses',
            recordCollection: 'checkins',
            emptyStateText: 'No pauses logged yet.',
          },
        ]),
      },
    },
    {
      state: createSampleState(),
      activeJournalEntryId: null,
      activeJournalBody: '',
      selectionStart: 0,
      selectionEnd: 0,
      providerLabel: 'Google Gemini',
    }
  );
  assert.equal(goodProposal.status, 'pending_approval');
  assert.equal(goodProposal.pluginPreview?.safeToApprove, true);
  assert.equal(goodProposal.pluginPreview?.simulations.length, 3);
  assert.ok(
    goodProposal.pluginPreview?.requestedCapabilities.some((c) => c.id === 'plugin.storage')
  );

  const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());
  assert.equal(store.loadRegistrySafe().plugins.length, 0);
  const installed = approveAndInstallPluginDraft(goodProposal, store);
  assert.equal(installed.ok, true);
  assert.equal(installed.pluginId, 'org.cairn.calm-breath-log');
  assert.equal(store.loadRegistrySafe().plugins.length, 1);
  assert.equal(store.loadRegistrySafe().plugins[0].lifecycleState, 'enabled');
});

test('Retry/timeout/cancellation helper retries transient errors and respects AbortSignal', async () => {
  let count = 0;
  const retried = await executeWithRetryAndTimeout(
    async () => {
      count += 1;
      if (count === 1) throw Object.assign(new Error('Rate limit'), { status: 429 });
      return 'done';
    },
    { maxRetries: 2, timeoutMs: 2000 }
  );
  assert.equal(retried.ok, true);
  assert.equal(retried.attempts, 2);

  const ac = new AbortController();
  ac.abort();
  const cancelled = await executeWithRetryAndTimeout(async () => 'never', {
    externalSignal: ac.signal,
  });
  assert.equal(cancelled.ok, false);
  if (!cancelled.ok) assert.equal(cancelled.code, 'CANCELLED');
});

test('Isolated Cloud AI storage leaves main storage clean and DeterministicRuleDistiller remains offline-capable without network', () => {
  const storage = createMemoryStorage();
  const session = createDefaultCloudAiSession();
  session.draftPrompt = 'Saved draft check';
  assert.equal(saveCloudAiSession(session, storage), true);
  const loaded = loadCloudAiSession(storage);
  assert.equal(loaded.draftPrompt, 'Saved draft check');
  assert.ok(storage.getItem(CLOUD_AI_HUB_STORAGE_KEY));

  // Verify DeterministicRuleDistiller runs cleanly when global fetch would fail offline
  const originalFetch = globalThis.fetch;
  (globalThis as { fetch: unknown }).fetch = () => {
    throw new Error('Network disabled offline test');
  };
  try {
    const distilled = DeterministicRuleDistiller.distill(
      'Decision: Keep morning walk\nAction: Prep shoes by 21:30\nSummary note about calm pace'
    );
    assert.equal(distilled.noticeBanner, NON_AI_NOTICE);
    assert.ok(distilled.nextActions.includes('Action: Prep shoes by 21:30'));
    assert.ok(distilled.preservedSourceLines.includes('Decision: Keep morning walk'));
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test('Universal AI platform catalog includes Qwen, DeepSeek, OpenRouter, xAI, Mistral, Groq, Together, and host custom platforms without leaking secrets', async () => {
  const snap = await resolveConfiguredProvidersSnapshot(
    {
      QWEN_API_KEY: 'qwen-secret-value-never-exposed',
      DEEPSEEK_API_KEY: 'ds-secret-value-never-exposed',
      CAIRN_CUSTOM_AI_PLATFORMS: JSON.stringify([
        {
          id: 'fireworks_custom',
          label: 'Fireworks Custom Host',
          protocol: 'openai_compatible',
          baseUrl: 'https://api.fireworks.ai/inference/v1',
          apiKeyEnvVar: 'FIREWORKS_API_KEY',
          defaultModelId: 'accounts/fireworks/models/qwen3-235b-a22b',
        },
      ]),
      FIREWORKS_API_KEY: 'fw-secret-value-never-exposed',
    },
    { probeOllama: false }
  );

  assert.equal(snap.harnessVersion, '2.0.0-polyglot-react');
  assert.equal(snap.supportsCustomPlatforms, true);

  const ids = snap.providers.map((p: { id: string }) => p.id);
  for (const expected of ['google_gemini', 'qwen_dashscope', 'deepseek', 'openai', 'anthropic', 'openrouter', 'xai_grok', 'mistral', 'groq', 'together_ai', 'ollama_local', 'fireworks_custom']) {
    assert.ok(ids.includes(expected), `Missing platform ${expected}`);
  }

  const qwen = snap.providers.find((p: { id: string }) => p.id === 'qwen_dashscope');
  const deepseek = snap.providers.find((p: { id: string }) => p.id === 'deepseek');
  const fw = snap.providers.find((p: { id: string }) => p.id === 'fireworks_custom');
  assert.equal(qwen.configured, true);
  assert.equal(deepseek.configured, true);
  assert.equal(fw.configured, true);
  assert.equal(fw.isCustom, true);

  const serialized = JSON.stringify(snap);
  assert.equal(serialized.includes('qwen-secret-value-never-exposed'), false);
  assert.equal(serialized.includes('ds-secret-value-never-exposed'), false);
  assert.equal(serialized.includes('fw-secret-value-never-exposed'), false);
});

test('Custom platform & model builders reject raw API keys and unsafe URLs while merging newer/older models cleanly', () => {
  assert.equal(isValidEnvVarReferenceName('MY_CUSTOM_AI_KEY'), true);
  assert.equal(isValidEnvVarReferenceName('NONE'), true);
  assert.equal(isValidEnvVarReferenceName('sk-1234567890abcdef'), false);
  assert.equal(isValidEnvVarReferenceName('AIzaSy1234567890abcdef'), false);

  assert.equal(isSafeEnvVarName('QWEN_API_KEY'), true);
  assert.equal(isSafeEnvVarName('sk-proj-unsafe'), false);
  assert.equal(isSafeCustomPlatformBaseUrl('http://127.0.0.1:1234/v1'), true);
  assert.equal(isSafeCustomPlatformBaseUrl('http://169.254.169.254/latest'), false);

  const badKeyResult = buildCustomPlatformSpec({
    label: 'LM Studio',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:1234/v1',
    apiKeyEnvVar: 'sk-1234567890secret',
    defaultModelId: 'qwen2.5-coder-7b',
  });
  assert.equal(badKeyResult.ok, false);

  const okPlatform = buildCustomPlatformSpec({
    label: 'LM Studio Local',
    protocol: 'openai_compatible',
    baseUrl: 'http://127.0.0.1:1234/v1',
    apiKeyEnvVar: 'NONE',
    defaultModelId: 'qwen2.5-7b-instruct',
    supportsToolCalls: false,
  });
  assert.equal(okPlatform.ok, true);
  if (!okPlatform.ok) throw new Error('Expected ok platform');

  const merged = mergeCatalogWithCustomRegistry(
    {
      checkedAtUtc: '2026-12-12T00:00:00Z',
      serverProxyActive: true,
      providers: [
        {
          id: 'openai',
          label: 'OpenAI',
          accountLabel: 'Server',
          configured: true,
          status: 'ready',
          statusDetail: 'Ready',
          models: [
            {
              id: 'gpt-4o',
              providerId: 'openai',
              label: 'GPT-4o',
              supportsToolCalls: true,
              supportsStructuredOutput: true,
              contextWindow: 128000,
              costHint: 'Omni',
              available: true,
            },
          ],
        },
      ],
    },
    [okPlatform.platform],
    [
      {
        providerId: 'openai',
        id: 'gpt-3.5-turbo-0125',
        label: 'GPT-3.5 Legacy Snapshot',
        supportsToolCalls: false,
        supportsStructuredOutput: false,
        contextWindow: 16385,
      },
    ]
  );

  const customProv = merged.providers.find((p) => p.id === okPlatform.platform.id);
  assert.ok(customProv);
  assert.equal(customProv.configured, true);
  assert.equal(customProv.models[0].id, 'qwen2.5-7b-instruct');

  const openaiProv = merged.providers.find((p) => p.id === 'openai');
  assert.ok(openaiProv?.models.some((m) => m.id === 'gpt-3.5-turbo-0125'));
});

test('Polyglot harness strips <think> blocks cleanly and parses <cairn_tool_call> and ```cairn-tool blocks', () => {
  const sample = [
    '<think>Private step-by-step chain of thought that should stay in reasoningSummary only.</think>',
    'I checked your schedule.',
    '<cairn_tool_call>{"name":"validate_schedule_slot","args":{"dateYmd":"2026-12-14","timeHm":"09:00","timezone":"UTC"}}</cairn_tool_call>',
    '```cairn-tool\n{"name":"propose_reminder_schedule","args":{"title":"Calm Start","dateYmd":"2026-12-14","timeHm":"09:00","timezone":"UTC"}}\n```',
  ].join('\n');

  const parsed = extractStructuredCallsAndCleanText(sample, 'DeepSeek R1 reasoning content');
  assert.equal(parsed.cleanText, 'I checked your schedule.');
  assert.equal(parsed.toolCalls.length, 2);
  assert.equal(parsed.toolCalls[0].name, 'validate_schedule_slot');
  assert.equal(parsed.toolCalls[1].name, 'propose_reminder_schedule');
  assert.ok(parsed.reasoningSummary.includes('Private step-by-step chain of thought'));
});

test('Server agentic ReAct harness executes multi-step read-only verification before final proposal across Qwen, DeepSeek, Anthropic, and Custom adapters', async () => {
  // 1) Multi-step Qwen native tool calling -> Step 1 inspect_approved_context -> Step 2 propose_goal_or_roadmap_adjustment
  let qwenStep = 0;
  const qwenResult = await dispatchAiChatCompletion(
    {
      providerId: 'qwen_dashscope',
      modelId: 'qwen3-235b-a22b',
      approvedContextText: 'Goal cg_1: Sleep Consistency (40%)',
      messages: [{ role: 'user', text: 'Refine Sleep Consistency target' }],
    },
    { QWEN_API_KEY: 'qwen-test-key' },
    {
      fetchImpl: async (_url: string, init: { body?: string }) => {
        qwenStep += 1;
        const parsedReq = JSON.parse(init.body || '{}');
        if (qwenStep === 1) {
          assert.ok(Array.isArray(parsedReq.tools) && parsedReq.tools.length >= 6);
          return {
            ok: true,
            status: 200,
            json: async () => ({
              choices: [
                {
                  message: {
                    content: '',
                    tool_calls: [
                      {
                        id: 'call_inspect',
                        function: {
                          name: 'inspect_approved_context',
                          arguments: JSON.stringify({ section: 'goals', filterKeyword: 'Sleep' }),
                        },
                      },
                    ],
                  },
                },
              ],
            }),
          };
        }
        // Step 2: model sees deterministic tool result injected into workingMessages
        assert.ok(
          parsedReq.messages.some((m: { content?: string }) =>
            String(m.content || '').includes('[Tool Result: inspect_approved_context]')
          )
        );
        return {
          ok: true,
          status: 200,
          json: async () => ({
            choices: [
              {
                message: {
                  content: 'Verified your goal ID and prepared an adjustment.',
                  tool_calls: [
                    {
                      id: 'call_goal',
                      function: {
                        name: 'propose_goal_or_roadmap_adjustment',
                        arguments: JSON.stringify({
                          targetKind: 'goal',
                          operation: 'update',
                          targetId: 'cg_1',
                          title: 'Sleep Consistency · 22:30 Target',
                          rationale: 'Verified existing goal cg_1',
                        }),
                      },
                    },
                  ],
                },
              },
            ],
          }),
        };
      },
    }
  );
  assert.equal(qwenResult.statusCode, 200);
  assert.equal(qwenResult.body.harnessTrace.stepsExecuted, 2);
  assert.equal(qwenResult.body.harnessTrace.toolCallsMode, 'native_function_calling');
  assert.equal(qwenResult.body.harnessTrace.readOnlyChecks.length, 1);
  assert.equal(qwenResult.body.harnessTrace.readOnlyChecks[0].tool, 'inspect_approved_context');
  assert.equal(qwenResult.body.toolCalls[0].name, 'propose_goal_or_roadmap_adjustment');

  // 2) DeepSeek Reasoner (supportsToolCalls: false) -> uses Polyglot <cairn_tool_call> without passing `tools` array
  const dsResult = await dispatchAiChatCompletion(
    {
      providerId: 'deepseek',
      modelId: 'deepseek-reasoner',
      supportsToolCalls: false,
      messages: [{ role: 'user', text: 'Schedule walk tomorrow' }],
    },
    { DEEPSEEK_API_KEY: 'ds-test-key' },
    {
      fetchImpl: async (_url: string, init: { body?: string }) => {
        const parsedReq = JSON.parse(init.body || '{}');
        assert.equal(parsedReq.tools, undefined);
        return {
          ok: true,
          status: 200,
          json: async () => ({
            choices: [
              {
                message: {
                  reasoning_content: 'Checking user local walk preference',
                  content:
                    'Suggested walk below.<cairn_tool_call>{"name":"propose_reminder_schedule","args":{"title":"Walk","dateYmd":"2026-12-14","timeHm":"17:30","timezone":"UTC"}}</cairn_tool_call>',
                },
              },
            ],
          }),
        };
      },
    }
  );
  assert.equal(dsResult.statusCode, 200);
  assert.equal(dsResult.body.hiddenReasoningTransferred, false);
  assert.equal(dsResult.body.harnessTrace.toolCallsMode, 'polyglot_structured_harness');
  assert.equal(dsResult.body.toolCalls[0].name, 'propose_reminder_schedule');
  assert.equal(dsResult.body.replyText, 'Suggested walk below.');

  // 3) Anthropic Messages adapter + user-defined custom server-env platform
  const anthropicResult = await dispatchAiChatCompletion(
    {
      providerId: 'custom_claude_proxy',
      modelId: 'claude-3-5-sonnet-custom',
      customProviderConfig: {
        baseUrl: 'https://llm-proxy.example.com/v1',
        apiKeyEnvVar: 'MY_PROXY_KEY',
        protocol: 'anthropic_messages',
      },
      messages: [{ role: 'user', text: 'Create a breathing block plugin' }],
    },
    { MY_PROXY_KEY: 'secret-proxy-value' },
    {
      fetchImpl: async (url: string, init: { headers?: Record<string, string> }) => {
        assert.equal(url, 'https://llm-proxy.example.com/v1/messages');
        assert.equal(init.headers?.['x-api-key'], 'secret-proxy-value');
        return {
          ok: true,
          status: 200,
          json: async () => ({
            content: [
              { type: 'text', text: 'Here is a declarative card draft.' },
              {
                type: 'tool_use',
                id: 'tu_1',
                name: 'propose_declarative_plugin_draft',
                input: {
                  pluginId: 'org.cairn.calm-breath',
                  displayName: 'Calm Breath',
                  description: 'One breath pause',
                  nodesJson: JSON.stringify([{ nodeId: 'n1', type: 'card', title: 'Pause', body: 'Breathe.' }]),
                },
              },
            ],
          }),
        };
      },
    }
  );
  assert.equal(anthropicResult.statusCode, 200);
  assert.equal(anthropicResult.body.harnessTrace.adapterProtocol, 'anthropic_messages');
  assert.equal(anthropicResult.body.toolCalls[0].name, 'propose_declarative_plugin_draft');
});

test('All AI platforms expose honest authModes, Add-API-Later & no-key bridge guidance, and Account OAuth Bridge works cleanly via HTTP handler without API keys', async () => {
  const snap = await resolveConfiguredProvidersSnapshot({}, { probeOllama: false });
  assert.equal(snap.supportsGoogleAccountIdentity, true);
  assert.equal(snap.supportsLocalNoKeyEndpoints, true);
  assert.equal(snap.supportsSelfHostedAccountBridge, true);
  assert.equal(snap.supportsAddApiLater, true);

  for (const prov of snap.providers) {
    assert.ok(Array.isArray(prov.authModes) && prov.authModes.length >= 2, `Missing authModes on ${prov.id}`);
    assert.ok(typeof prov.noApiKeyHint === 'string' && prov.noApiKeyHint.length > 12, `Missing noApiKeyHint on ${prov.id}`);
    const guidance = getPlatformAuthGuidance(prov);
    assert.equal(guidance.supportsNoKeyLocalOrBridge, true);
  }

  const gemini = snap.providers.find((p: { id: string }) => p.id === 'google_gemini');
  assert.ok(gemini.authModes.includes('account_oauth_ready'));
  assert.equal(getPlatformAuthGuidance(gemini).supportsGoogleIdentity, true);

  for (const tpl of PLATFORM_QUICK_TEMPLATES) {
    assert.equal(isSafeEnvVarName(tpl.apiKeyEnvVar), true);
    const built = buildCustomPlatformSpec({
      label: tpl.label,
      protocol: tpl.protocol,
      baseUrl: tpl.baseUrl,
      apiKeyEnvVar: tpl.apiKeyEnvVar,
      defaultModelId: tpl.defaultModelId,
      supportsToolCalls: tpl.supportsToolCalls,
    });
    assert.equal(built.ok, true, `Template ${tpl.id} failed buildCustomPlatformSpec`);
  }

  // Test HTTP gateway handler GET /api/ai/providers and POST /api/ai/chat with zero-key local Account Bridge
  const { EventEmitter } = await import('node:events');
  const mockGetRes = {
    status: 0,
    headers: {} as Record<string, string>,
    body: '',
    writableEnded: false,
    writeHead(s: number, h: Record<string, string>) {
      this.status = s;
      this.headers = h;
    },
    end(chunk?: string) {
      if (chunk) this.body += chunk;
      this.writableEnded = true;
    },
  };
  const handledGet = await handleAiGatewayRequest(
    { url: '/api/ai/providers', method: 'GET' },
    mockGetRes,
    { env: {}, probeOllama: false }
  );
  assert.equal(handledGet, true);
  assert.equal(mockGetRes.status, 200);
  const parsedGet = JSON.parse(mockGetRes.body);
  assert.equal(parsedGet.supportsGoogleAccountIdentity, true);

  const reqEmitter = new EventEmitter() as EventEmitter & {
    url: string;
    method: string;
    destroy: () => void;
  };
  reqEmitter.url = '/api/ai/chat';
  reqEmitter.method = 'POST';
  reqEmitter.destroy = () => {};

  const mockPostRes = {
    status: 0,
    body: '',
    writableEnded: false,
    writeHead(s: number) {
      this.status = s;
    },
    end(chunk?: string) {
      if (chunk) this.body += chunk;
      this.writableEnded = true;
    },
  };

  const bridgePayload = JSON.stringify({
    providerId: 'custom_account_oauth_bridge',
    modelId: 'gemini-2.5-pro',
    customProviderConfig: {
      protocol: 'openai_compatible',
      baseUrl: 'http://127.0.0.1:8317/v1',
      apiKeyEnvVar: 'NONE',
    },
    messages: [{ role: 'user', text: 'Plan a calm 15-minute focus sprint' }],
  });

  const postPromise = handleAiGatewayRequest(reqEmitter, mockPostRes, {
    env: {},
    fetchImpl: async (url: string, init: { headers?: Record<string, string> }) => {
      assert.equal(url, 'http://127.0.0.1:8317/v1/chat/completions');
      assert.equal(init.headers?.Authorization, undefined);
      return {
        ok: true,
        status: 200,
        json: async () => ({
          choices: [{ message: { content: 'Bridge response without API key.' } }],
        }),
      };
    },
  });
  queueMicrotask(() => {
    reqEmitter.emit('data', Buffer.from(bridgePayload));
    reqEmitter.emit('end');
  });

  const handledPost = await postPromise;
  assert.equal(handledPost, true);
  assert.equal(mockPostRes.status, 200);
  const parsedPost = JSON.parse(mockPostRes.body);
  assert.equal(parsedPost.ok, true);
  assert.equal(parsedPost.replyText, 'Bridge response without API key.');
});

