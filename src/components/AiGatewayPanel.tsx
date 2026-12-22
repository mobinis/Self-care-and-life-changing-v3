import React, { useMemo, useState } from 'react';
import { Check, Copy, Lock, ShieldCheck, Sparkles, X } from 'lucide-react';
import {
  AI_GATEWAY_TASKS,
  buildScopedAiPayload,
  exportOfflineTaskPrompt,
  getSensitiveItemsPool,
  parseAndValidateAiDraftJson,
} from '../engines/aiGatewayEngine';
import { todayStr } from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { AiActionProposal, AiGatewayTaskType } from '../types';

export const AiGatewayPanel: React.FC = () => {
  const { state, addLearnedItem, createTimeBlock, showToast } = useAppStore();

  const [taskType, setTaskType] = useState<AiGatewayTaskType>('GenerateRecallPrompts');
  const [userPrompt, setUserPrompt] = useState(
    'Turn my notes on calm boundaries into one active-recall card.'
  );
  const [optedInIds, setOptedInIds] = useState<string[]>([]);
  const [rawReply, setRawReply] = useState('');
  const [parseError, setParseError] = useState<string | null>(null);
  const [proposals, setProposals] = useState<AiActionProposal[]>([]);

  const sensitivePool = useMemo(() => getSensitiveItemsPool(state), [state]);
  const payload = useMemo(
    () => buildScopedAiPayload(state, taskType, userPrompt, optedInIds),
    [state, taskType, userPrompt, optedInIds]
  );
  const packagedPrompt = useMemo(() => exportOfflineTaskPrompt(payload), [payload]);
  const activeContract = useMemo(
    () => AI_GATEWAY_TASKS.find((t) => t.id === taskType) ?? AI_GATEWAY_TASKS[0],
    [taskType]
  );

  const toggleSensitive = (id: string) => {
    setOptedInIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const applyProposal = (prop: AiActionProposal) => {
    if (prop.actionKind === 'create_recall_card') {
      const prompt = String(prop.payload.prompt ?? prop.title);
      const answer = String(prop.payload.answer ?? prop.summary);
      addLearnedItem(prop.title, prop.summary, prompt, answer, 'learn', 'ai-draft');
    } else if (prop.actionKind === 'create_time_block') {
      const mins =
        typeof prop.payload.durationMinutes === 'number'
          ? Math.max(10, Math.min(180, Math.round(prop.payload.durationMinutes)))
          : 30;
      createTimeBlock({
        title: prop.title,
        date: todayStr(),
        scheduledTime: '10:00',
        durationMinutes: mins,
        category: 'deep-work',
        energy: 'deep',
        inTimeline: true,
      });
    }
    setProposals((prev) => prev.map((p) => (p.id === prop.id ? { ...p, status: 'applied' } : p)));
    showToast(`Applied AI-Generated Draft: ${prop.title}`);
  };

  return (
    <div className="space-y-3">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <div className="flex items-center gap-1.5">
              <ShieldCheck className="h-4 w-4 text-[var(--ok)]" />
              <h3 className="text-sm font-semibold">Safe AI Gateway · Offline Prompt Packager</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Air-gapped copy-paste workflow. Journal, Voice, and Money are blocked unless explicitly opted in per item.
            </p>
          </div>
          <span className="font-mono-num text-[11px] font-semibold text-[var(--text-3)]">
            ~{payload.estimatedTokens} tokens preview
          </span>
        </div>

        {/* Task Contract Selector */}
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
          {AI_GATEWAY_TASKS.map((t) => {
            const active = t.id === taskType;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setTaskType(t.id)}
                className={`min-h-[44px] rounded-[var(--radius-ctrl)] border p-2 text-left ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--surface)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                <p className="text-xs font-semibold text-[var(--text)]">{t.label}</p>
                <p className="line-clamp-1 text-[10px] text-[var(--text-3)]">{t.description}</p>
              </button>
            );
          })}
        </div>

        <label className="block space-y-1">
          <span className="text-[11px] font-semibold text-[var(--text-2)]">Task Input / Notes</span>
          <textarea
            value={userPrompt}
            onChange={(e) => setUserPrompt(e.target.value)}
            rows={3}
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
        </label>

        {/* Explicit Per-Item Sensitive Opt-In */}
        <div className="cairn-sunken space-y-2 p-3">
          <div className="flex items-center gap-1.5 text-xs font-semibold">
            <Lock className="h-3.5 w-3.5 text-[var(--warn)]" />
            Sensitive Vault Context (Explicit Opt-In Only · Off by Default)
          </div>
          {sensitivePool.length === 0 ? (
            <p className="text-[11px] text-[var(--text-3)]">No sensitive journal or account items available.</p>
          ) : (
            <div className="flex flex-wrap gap-1.5">
              {sensitivePool.map((item) => {
                const checked = optedInIds.includes(item.id);
                return (
                  <button
                    key={item.id}
                    type="button"
                    aria-pressed={checked}
                    onClick={() => toggleSensitive(item.id)}
                    className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-medium ${
                      checked
                        ? 'border-[var(--warn)] bg-[var(--surface)] text-[var(--text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                    }`}
                  >
                    {checked ? '✓ Included: ' : '+ Opt-in: '}
                    {item.label}
                  </button>
                );
              })}
            </div>
          )}
        </div>

        {/* Exact Data to Be Sent Preview */}
        <div className="space-y-1.5">
          <div className="flex items-center justify-between">
            <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-2)]">
              Data to Be Sent Preview ({activeContract.nonClinicalNotice ? 'Not Medical/Clinical Advice' : 'Strict JSON Output'})
            </p>
            <button
              type="button"
              onClick={() => {
                navigator.clipboard?.writeText(packagedPrompt).catch(() => {});
                showToast('Copied offline prompt package');
              }}
              className="flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold"
            >
              <Copy className="h-3 w-3" /> Copy Prompt Package
            </button>
          </div>
          <textarea
            readOnly
            value={packagedPrompt}
            rows={6}
            aria-label="Offline prompt package preview"
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 font-mono-num text-[11px]"
          />
        </div>
      </section>

      {/* Safe JSON Import Validator */}
      <section className="cairn-card space-y-2.5">
        <div className="flex items-center gap-1.5">
          <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
          <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Import External Reply → Proposal Diff
          </h4>
        </div>
        <textarea
          value={rawReply}
          onChange={(e) => {
            setRawReply(e.target.value);
            setParseError(null);
          }}
          rows={4}
          placeholder={`Paste JSON matching ${activeContract.outputSchemaSummary}`}
          className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 font-mono-num text-[11px]"
        />
        {parseError && <p className="text-xs font-medium text-[var(--warn)]">{parseError}</p>}
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              const res = parseAndValidateAiDraftJson(taskType, rawReply, payload.citations);
              if (!res.ok) {
                setParseError(res.error);
              } else {
                setParseError(null);
                setProposals((prev) => [res.proposal, ...prev]);
                setRawReply('');
                showToast('Parsed into Proposal Diff for review');
              }
            }}
            className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
          >
            Validate &amp; Stage Proposal Diff
          </button>
          <button
            type="button"
            onClick={() =>
              setRawReply(
                JSON.stringify(
                  {
                    title: 'Calm Boundary: Broken Record',
                    summary: 'Repeat a brief neutral refusal instead of over-explaining.',
                    prompt: 'What is the safest reply to repeated guilt-based pressure?',
                    answer: 'Repeat your concise boundary calmly and offer a bounded alternative if appropriate.',
                  },
                  null,
                  2
                )
              )
            }
            className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
          >
            Insert Sample JSON
          </button>
        </div>
      </section>

      {/* Two-Step Proposal Diff Queue */}
      {proposals.length > 0 && (
        <section className="space-y-2">
          {proposals.map((prop) => (
            <div key={prop.id} className="cairn-card space-y-2">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                    {prop.disclaimer}
                  </span>
                  <h4 className="text-sm font-semibold">{prop.title}</h4>
                  <p className="text-[11px] text-[var(--text-3)]">
                    Sources: {prop.sourceCitations.join(', ')}
                  </p>
                </div>
                <span className="font-mono-num text-[10px] uppercase text-[var(--text-2)]">
                  {prop.status}
                </span>
              </div>
              <div className="cairn-sunken space-y-1 p-2.5 text-xs">
                {prop.diffLines.map((line, i) => (
                  <div key={`${prop.id}_dl_${i}`} className="flex flex-wrap gap-2">
                    <span className="font-mono-num font-bold text-[var(--text-2)]">{line.field}:</span>
                    <span className="text-[var(--text)]">+ {line.after}</span>
                  </div>
                ))}
              </div>
              {prop.status === 'pending' && (
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => applyProposal(prop)}
                    className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    <Check className="h-3.5 w-3.5" /> Apply Draft
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setProposals((prev) =>
                        prev.map((p) => (p.id === prop.id ? { ...p, status: 'dismissed' } : p))
                      )
                    }
                    className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
                  >
                    <X className="h-3.5 w-3.5" /> Dismiss
                  </button>
                </div>
              )}
            </div>
          ))}
        </section>
      )}
    </div>
  );
};
