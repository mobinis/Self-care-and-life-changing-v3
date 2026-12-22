import type {
  AiActionProposal,
  AiGatewaySensitiveItemRef,
  AiGatewayTaskType,
  AppState,
} from '../types';
import { nextMonotonicId } from './actionValidationEngine';

export interface AiGatewayTaskContract {
  id: AiGatewayTaskType;
  label: string;
  description: string;
  nonClinicalNotice: boolean;
  outputSchemaSummary: string;
  defaultActionKind: AiActionProposal['actionKind'];
}

export const AI_GATEWAY_TASKS: readonly AiGatewayTaskContract[] = [
  {
    id: 'SummarizeVideoNotes',
    label: 'Summarize Video Notes',
    description: 'Condense raw notes or timestamp cues into 3 crisp bullets.',
    nonClinicalNotice: false,
    outputSchemaSummary: '{ "title": string, "summary": string, "keyBullets": string[] }',
    defaultActionKind: 'note_only',
  },
  {
    id: 'GenerateRecallPrompts',
    label: 'Generate Recall Prompts',
    description: 'Turn lesson summaries into active-recall Q&A cards.',
    nonClinicalNotice: false,
    outputSchemaSummary: '{ "title": string, "prompt": string, "answer": string }',
    defaultActionKind: 'create_recall_card',
  },
  {
    id: 'RoleplayCommunicationScenario',
    label: 'Roleplay Communication',
    description: 'Draft calm boundary or negotiation reply options.',
    nonClinicalNotice: true,
    outputSchemaSummary: '{ "title": string, "summary": string, "replyOptions": string[] }',
    defaultActionKind: 'note_only',
  },
  {
    id: 'ExtractStudyPlan',
    label: 'Extract Study Plan',
    description: 'Propose one realistic focused time block for Today.',
    nonClinicalNotice: false,
    outputSchemaSummary: '{ "title": string, "durationMinutes": number, "summary": string }',
    defaultActionKind: 'create_time_block',
  },
  {
    id: 'ScaffoldExtension',
    label: 'Scaffold .cxext Draft',
    description: 'Draft a safe declarative extension manifest (no forbidden caps).',
    nonClinicalNotice: false,
    outputSchemaSummary: '{ "title": string, "summary": string, "templateKind": "tracker"|"checklist"|"drill_timer" }',
    defaultActionKind: 'install_cxext_draft',
  },
  {
    id: 'ScaffoldClxModule',
    label: 'Scaffold .clx Module',
    description: 'Outline a portable offline learning unit with a scenario check.',
    nonClinicalNotice: false,
    outputSchemaSummary: '{ "title": string, "summary": string, "takeaways": string[] }',
    defaultActionKind: 'install_clx_draft',
  },
  {
    id: 'AnalyzeVoiceTranscript',
    label: 'Analyze Voice Transcript',
    description: 'Extract action cues from an explicitly opted-in transcript.',
    nonClinicalNotice: true,
    outputSchemaSummary: '{ "title": string, "summary": string, "cues": string[] }',
    defaultActionKind: 'note_only',
  },
] as const;

export function getSensitiveItemsPool(state: AppState): AiGatewaySensitiveItemRef[] {
  const out: AiGatewaySensitiveItemRef[] = [];
  for (const j of (state.jr ?? []).slice(-8)) {
    out.push({
      id: `jr:${j.id}`,
      category: 'journal',
      label: `Journal (${j.d})`,
      excerpt: j.t.slice(0, 140),
    });
  }
  const mp = state.moneyPillar;
  if (mp) {
    for (const acc of mp.accounts.slice(0, 4)) {
      out.push({
        id: `money:${acc.id}`,
        category: 'money',
        label: `Account: ${acc.name} (${acc.currencyCode})`,
        excerpt: `Balance ${(acc.openingBalanceMinor / 100).toFixed(2)} ${acc.currencyCode}`,
      });
    }
  }
  return out;
}

export interface ScopedAiPayload {
  taskType: AiGatewayTaskType;
  userPrompt: string;
  includedSensitiveIds: string[];
  excludedSensitiveCategories: string[];
  dataToBeSentPreview: string;
  estimatedTokens: number;
  citations: string[];
}

/**
 * Hard privacy gate: Journal, Voice, and Money items are NEVER auto-included.
 * Only items whose ID is explicitly present in optedInSensitiveIds enter the preview/payload.
 */
export function buildScopedAiPayload(
  state: AppState,
  taskType: AiGatewayTaskType,
  userPrompt: string,
  optedInSensitiveIds: string[]
): ScopedAiPayload {
  const allowedSet = new Set(optedInSensitiveIds);
  const pool = getSensitiveItemsPool(state);
  const includedItems = pool.filter((item) => allowedSet.has(item.id));
  const includedCats = new Set(includedItems.map((i) => i.category));
  const excludedCategories = (['journal', 'voice', 'money'] as const).filter(
    (c) => !includedCats.has(c)
  );

  const lines: string[] = [`Task: ${taskType}`, `User Request: ${userPrompt.trim() || '(none)'}`];
  const citations: string[] = ['User Input'];

  if (includedItems.length > 0) {
    lines.push('--- Explicitly Opted-In Context ---');
    for (const item of includedItems) {
      lines.push(`[${item.category.toUpperCase()}] ${item.label}: ${item.excerpt}`);
      citations.push(item.label);
    }
  } else {
    lines.push('--- Sensitive Vault Context ---');
    lines.push('NONE (Journal, Voice, and Money excluded by default)');
  }

  const dataToBeSentPreview = lines.join('\n');
  const estimatedTokens = Math.max(12, Math.ceil(dataToBeSentPreview.length / 4));
  return {
    taskType,
    userPrompt: userPrompt.trim(),
    includedSensitiveIds: includedItems.map((i) => i.id),
    excludedSensitiveCategories: excludedCategories,
    dataToBeSentPreview,
    estimatedTokens,
    citations,
  };
}

export function exportOfflineTaskPrompt(payload: ScopedAiPayload): string {
  const contract = AI_GATEWAY_TASKS.find((t) => t.id === payload.taskType) ?? AI_GATEWAY_TASKS[0];
  return [
    '=== CAIRN AIR-GAPPED OFFLINE PROMPT PACKAGE ===',
    `Task Contract: ${contract.id} — ${contract.label}`,
    `Expected Strict JSON Output: ${contract.outputSchemaSummary}`,
    contract.nonClinicalNotice
      ? 'Boundary: Educational & practical communication only. Do NOT diagnose, prescribe, or provide medical/legal/financial advice.'
      : 'Boundary: Return JSON only, concise and grounded strictly in the provided text.',
    '',
    payload.dataToBeSentPreview,
    '',
    'Respond with ONE valid JSON object matching the schema above.',
  ].join('\n');
}

export function parseAndValidateAiDraftJson(
  taskType: AiGatewayTaskType,
  rawReply: string,
  citations: string[],
  nowMs = Date.now()
): {
  ok: true;
  proposal: AiActionProposal;
} | {
  ok: false;
  error: string;
  editableDraftText: string;
  retriesAllowed: number;
} {
  const trimmed = rawReply.trim();
  if (!trimmed) {
    return {
      ok: false,
      error: 'Reply is empty. Paste a JSON response or edit the draft text manually.',
      editableDraftText: '',
      retriesAllowed: 1,
    };
  }
  const stripped = trimmed.replace(/^```(?:json)?\s*/i, '').replace(/```\s*$/, '').trim();
  let parsed: unknown;
  try {
    parsed = JSON.parse(stripped);
  } catch {
    return {
      ok: false,
      error: 'Malformed JSON — preserved as editable text below (max 1 retry allowed).',
      editableDraftText: trimmed,
      retriesAllowed: 1,
    };
  }
  if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) {
    return {
      ok: false,
      error: 'Expected a JSON object — preserved as editable text.',
      editableDraftText: trimmed,
      retriesAllowed: 1,
    };
  }
  const obj = parsed as Record<string, unknown>;
  const contract = AI_GATEWAY_TASKS.find((t) => t.id === taskType) ?? AI_GATEWAY_TASKS[0];
  const title = typeof obj.title === 'string' && obj.title.trim() ? obj.title.trim().slice(0, 140) : `${contract.label} Draft`;
  const summary = typeof obj.summary === 'string' && obj.summary.trim() ? obj.summary.trim().slice(0, 600) : trimmed.slice(0, 400);

  const diffLines: AiActionProposal['diffLines'] = [{ field: 'Title', after: title }];
  if (contract.defaultActionKind === 'create_recall_card') {
    const prompt = typeof obj.prompt === 'string' ? obj.prompt.slice(0, 400) : title;
    const answer = typeof obj.answer === 'string' ? obj.answer.slice(0, 600) : summary;
    diffLines.push({ field: 'Recall Prompt', after: prompt });
    diffLines.push({ field: 'Recall Answer', after: answer });
  } else if (contract.defaultActionKind === 'create_time_block') {
    const mins = typeof obj.durationMinutes === 'number' && Number.isFinite(obj.durationMinutes)
      ? Math.max(10, Math.min(180, Math.round(obj.durationMinutes)))
      : 30;
    diffLines.push({ field: 'Planned Duration', after: `${mins} min` });
    diffLines.push({ field: 'Summary', after: summary });
  } else {
    diffLines.push({ field: 'Draft Summary', after: summary });
  }

  return {
    ok: true,
    proposal: {
      id: nextMonotonicId('ai_prop'),
      taskType,
      title,
      summary,
      diffLines,
      actionKind: contract.defaultActionKind,
      payload: obj,
      provenance: 'AI-Generated Draft',
      disclaimer: contract.nonClinicalNotice
        ? 'AI-Generated Draft · Not Medical/Clinical Advice'
        : 'AI-Generated Draft · Review before applying',
      sourceCitations: citations.length > 0 ? citations : ['User Input'],
      status: 'pending',
      createdAtMs: nowMs,
    },
  };
}
