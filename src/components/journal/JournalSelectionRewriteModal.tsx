import React, { useEffect, useState } from 'react';
import {
  Check,
  FileEdit,
  AlertTriangle,
  ShieldCheck,
  Send,
  X,
  RefreshCw,
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  loadCloudAiSession,
  mergeCatalogWithCustomRegistry,
  redactSensitiveText,
  validateJournalSelectionRewrite,
  type CloudProvidersCatalog,
  type CloudProviderId,
  type JournalRewritePreview,
} from '../../utils/cloudAiHubEngine';

interface JournalSelectionRewriteModalProps {
  isOpen: boolean;
  entryId: string | null;
  fullBody: string;
  selectionStart: number;
  selectionEnd: number;
  onClose: () => void;
  onApproveApply: (preview: JournalRewritePreview) => void;
}

const DEFAULT_FALLBACK_CATALOG: CloudProvidersCatalog = {
  checkedAtUtc: '',
  serverProxyActive: true,
  providers: [
    {
      id: 'google_gemini',
      label: 'Google Gemini (Server Proxy)',
      accountLabel: 'Checking server status...',
      configured: false,
      status: 'not_configured',
      statusDetail: 'Querying /api/ai/providers...',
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
          id: 'gemini-3.5-flash-lite',
          providerId: 'google_gemini',
          label: 'Gemini 3.5 Flash Lite',
          supportsToolCalls: true,
          supportsStructuredOutput: true,
          contextWindow: 1000000,
          costHint: 'Low-latency lightweight tier',
          available: false,
        },
      ],
    },
  ],
};

export const JournalSelectionRewriteModal: React.FC<JournalSelectionRewriteModalProps> = ({
  isOpen,
  entryId,
  fullBody,
  selectionStart,
  selectionEnd,
  onClose,
  onApproveApply,
}) => {
  const [catalog, setCatalog] = useState<CloudProvidersCatalog>(DEFAULT_FALLBACK_CATALOG);
  const [providerId, setProviderId] = useState<CloudProviderId>('google_gemini');
  const [modelId, setModelId] = useState<string>('gemini-4-hydrogen');
  const [instruction, setInstruction] = useState<string>(
    'Clarify tone gently while keeping my authentic voice and exact meaning.'
  );
  const [customRedactionRaw, setCustomRedactionRaw] = useState<string>('');
  const [loadingProviders, setLoadingProviders] = useState<boolean>(false);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [preview, setPreview] = useState<JournalRewritePreview | null>(null);

  const safeStart = Math.max(0, Math.min(fullBody.length, selectionStart));
  const safeEnd = Math.max(safeStart, Math.min(fullBody.length, selectionEnd));
  const rawSelection = fullBody.slice(safeStart, safeEnd);

  const customRedactions = customRedactionRaw
    .split(',')
    .map((s) => s.trim())
    .filter((s) => s.length >= 2);
  const redactedResult = redactSensitiveText(rawSelection, customRedactions);

  const fetchProviders = async () => {
    setLoadingProviders(true);
    const savedSession = loadCloudAiSession();
    try {
      const resp = await fetch('/api/ai/providers', { cache: 'no-store' });
      if (resp.ok) {
        const rawData = (await resp.json()) as CloudProvidersCatalog;
        if (Array.isArray(rawData.providers) && rawData.providers.length > 0) {
          const merged = mergeCatalogWithCustomRegistry(
            rawData,
            savedSession.customPlatforms || [],
            savedSession.customModels || []
          );
          setCatalog(merged);
          const firstReady =
            merged.providers.find((p) => p.id === savedSession.selectedProviderId) ||
            merged.providers.find((p) => p.configured) ||
            merged.providers[0];
          setProviderId(firstReady.id);
          const pickedMod =
            firstReady.models.find((m) => m.id === savedSession.selectedModelId) ||
            firstReady.models[0];
          if (pickedMod) setModelId(pickedMod.id);
        }
      }
    } catch {
      const mergedFallback = mergeCatalogWithCustomRegistry(
        DEFAULT_FALLBACK_CATALOG,
        savedSession.customPlatforms || [],
        savedSession.customModels || []
      );
      setCatalog(mergedFallback);
    } finally {
      setLoadingProviders(false);
    }
  };

  useEffect(() => {
    if (isOpen) {
      setPreview(null);
      setErrorMsg(null);
      void fetchProviders();
    }
  }, [isOpen]);

  if (!isOpen) return null;

  const selectedProvider =
    catalog.providers.find((p) => p.id === providerId) || catalog.providers[0];
  const selectedModel =
    selectedProvider.models.find((m) => m.id === modelId) || selectedProvider.models[0];

  const handleRequestRewrite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!redactedResult.redactedText.trim()) {
      setErrorMsg('Highlight a non-empty journal passage first.');
      return;
    }

    soundManager.playChime('click');
    setSubmitting(true);
    setErrorMsg(null);
    setPreview(null);

    try {
      const customConfig = selectedProvider.isCustom
        ? {
            protocol: selectedProvider.protocol || 'openai_compatible',
            baseUrl: selectedProvider.baseUrl || '',
            apiKeyEnvVar: selectedProvider.apiKeyEnvVar || 'NONE',
          }
        : undefined;

      const resp = await fetch('/api/ai/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          providerId: selectedProvider.id,
          modelId: selectedModel.id,
          supportsToolCalls: selectedModel.supportsToolCalls,
          customProviderConfig: customConfig,
          mode: 'rewrite_selection',
          selectedExcerpt: redactedResult.redactedText,
          prompt: instruction.trim(),
          messages: [
            {
              role: 'user',
              text: `${instruction.trim()}\n\nSelected excerpt:\n"""\n${redactedResult.redactedText}\n"""`,
            },
          ],
          timeoutMs: 28000,
        }),
      });

      const json = (await resp.json().catch(() => ({}))) as {
        ok?: boolean;
        replyText?: string;
        toolCalls?: Array<{ name: string; args: Record<string, unknown> }>;
        code?: string;
        error?: string;
      };

      if (!resp.ok || !json.ok) {
        setErrorMsg(
          json.error ||
            `Provider request failed (${json.code || `HTTP ${resp.status}`}). Your journal text remains untouched.`
        );
        return;
      }

      const rewriteTool = (json.toolCalls || []).find(
        (tc) => tc.name === 'propose_journal_selection_rewrite'
      );
      const proposedText =
        typeof rewriteTool?.args?.rewrittenSelection === 'string'
          ? rewriteTool.args.rewrittenSelection
          : typeof rewriteTool?.args?.rewrittenText === 'string'
            ? rewriteTool.args.rewrittenText
            : (json.replyText || '').trim();
      const rationale =
        typeof rewriteTool?.args?.rationale === 'string'
          ? rewriteTool.args.rationale
          : 'Selected excerpt polish via server Cloud AI gateway';

      const validated = validateJournalSelectionRewrite({
        entryId,
        fullBody,
        selectionStart: safeStart,
        selectionEnd: safeEnd,
        rewrittenSelection: proposedText,
        rationale,
        providerLabel: `${selectedProvider.label} · ${selectedModel.label}`,
      });

      if (!validated.valid || !validated.preview) {
        setErrorMsg(validated.errors.join(' ') || 'Unable to validate rewrite proposal.');
        return;
      }

      setPreview(validated.preview);
      soundManager.playChime('success');
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? `Server AI gateway unreachable (${err.message}). Your journal entry was not modified.`
          : 'Unable to reach AI server gateway while offline.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="journal-selection-rewrite-title"
      className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3 sm:p-4"
    >
      <div className="w-full max-w-xl max-h-[90vh] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line-strong)] flex flex-col overflow-hidden text-[var(--text)]">
        {/* Header */}
        <div className="p-4 border-b border-[var(--line)] bg-[var(--surface)] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <FileEdit className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
            <div className="min-w-0">
              <h2
                id="journal-selection-rewrite-title"
                className="text-sm font-semibold text-[var(--text)] truncate"
              >
                AI Rewrite Selection (Diff Preview)
              </h2>
              <p className="text-[11px] text-[var(--text-2)] truncate">
                Sends ONLY the highlighted range · Original stays preserved
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close AI rewrite dialog"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleRequestRewrite} className="flex-1 overflow-y-auto p-4 space-y-3">
          {/* Privacy Disclosure */}
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-1.5 text-xs">
            <div className="flex items-center gap-1.5 font-semibold text-[var(--ok)]">
              <ShieldCheck className="w-4 h-4 shrink-0" />
              <span>Scope Guard: Selected Range Only ({safeStart}..{safeEnd})</span>
            </div>
            <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
              Unselected paragraphs, entry title, tags, backups, and all other journal entries are
              excluded. Tokens/emails in this excerpt are automatically scrubbed before sending.
            </p>
          </div>

          {/* Outgoing Selected Text Preview */}
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-1.5">
            <div className="flex items-center justify-between text-[11px] text-[var(--text-2)]">
              <span className="font-semibold">Exact Outgoing Selection Preview</span>
              <span className="tabular-nums">
                {redactedResult.redactedText.length} chars · {redactedResult.count} redacted
              </span>
            </div>
            <pre className="text-xs font-mono text-[var(--text)] whitespace-pre-wrap p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] max-h-32 overflow-y-auto">
              {redactedResult.redactedText || '(No text selected)'}
            </pre>
            <input
              type="text"
              value={customRedactionRaw}
              onChange={(e) => setCustomRedactionRaw(e.target.value)}
              aria-label="Comma-separated names or words to redact from selection"
              placeholder="Optional comma-separated names/terms to redact (e.g. Alex, Acme)..."
              className="w-full min-h-[40px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text)]"
            />
          </div>

          {/* Provider & Model Picker */}
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-[11px] font-semibold text-[var(--text-2)]">
                Server-Proxied Model
              </span>
              <button
                type="button"
                onClick={() => void fetchProviders()}
                disabled={loadingProviders}
                className="min-h-[36px] px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text)] flex items-center gap-1"
              >
                <RefreshCw className={`w-3 h-3 ${loadingProviders ? 'animate-spin' : ''}`} />
                <span>Refresh</span>
              </button>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <select
                aria-label="Rewrite AI Provider"
                value={selectedProvider.id}
                onChange={(e) => {
                  const id = e.target.value as CloudProviderId;
                  setProviderId(id);
                  const found = catalog.providers.find((p) => p.id === id);
                  if (found?.models[0]) setModelId(found.models[0].id);
                }}
                className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                {catalog.providers.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.label} ({p.configured ? 'Configured' : 'Not configured'})
                  </option>
                ))}
              </select>
              <select
                aria-label="Rewrite AI Model"
                value={selectedModel.id}
                onChange={(e) => setModelId(e.target.value)}
                className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                {selectedProvider.models.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.label}
                  </option>
                ))}
              </select>
            </div>
            {!selectedProvider.configured && (
              <div className="flex items-center gap-1.5 text-[11px] text-[var(--warn)]">
                <AlertTriangle className="w-3.5 h-3.5 shrink-0" />
                <span>{selectedProvider.statusDetail}</span>
              </div>
            )}
          </div>

          {/* Instruction */}
          <div className="space-y-1.5">
            <label className="text-[11px] font-semibold text-[var(--text-2)]">
              Rewrite Goal
            </label>
            <input
              type="text"
              value={instruction}
              onChange={(e) => setInstruction(e.target.value)}
              className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
              placeholder="e.g. Clarify gently, shorten to 2 lines, or reframe softly..."
            />
          </div>

          {errorMsg && (
            <div
              role="alert"
              className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--danger)] text-xs text-[var(--danger)]"
            >
              {errorMsg}
            </div>
          )}

          {/* Diff Preview once generated */}
          {preview && (
            <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] space-y-2.5">
              <div className="flex items-center justify-between gap-2 text-xs font-semibold text-[var(--text)]">
                <span>Proposed Diff ({preview.providerLabel})</span>
              </div>
              <div className="space-y-1 text-xs font-mono">
                {preview.diffLines.map((line, i) => (
                  <div
                    key={i}
                    className={`px-2 py-1 rounded ${
                      line.kind === 'removed'
                        ? 'bg-[var(--surface-sunken)] text-[var(--danger)] line-through'
                        : line.kind === 'added'
                          ? 'bg-[var(--ember-soft)] text-[var(--text)]'
                          : 'text-[var(--text-2)]'
                    }`}
                  >
                    {line.kind === 'removed' ? '- ' : line.kind === 'added' ? '+ ' : '  '}
                    {line.text}
                  </div>
                ))}
              </div>
              <div className="text-[11px] text-[var(--text-2)]">{preview.rationale}</div>
            </div>
          )}

          <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)] flex-wrap">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting || !redactedResult.redactedText.trim()}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line-strong)] text-xs font-semibold text-[var(--text)] disabled:opacity-40 flex items-center gap-1.5"
            >
              <Send className="w-3.5 h-3.5" />
              <span>{submitting ? 'Generating Preview...' : 'Generate Rewrite Preview'}</span>
            </button>
            {preview && (
              <button
                type="button"
                onClick={() => onApproveApply(preview)}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
              >
                <Check className="w-3.5 h-3.5" />
                <span>Approve &amp; Apply Rewrite</span>
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
};
