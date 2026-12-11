import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Copy,
  Download,
  FileText,
  Shield,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { generatePluginExportContext } from '../../plugins/pluginExportContext';
import type { InstalledPluginRecord } from '../../plugins/pluginSchema';
import type { IsolatedPluginStore } from '../../plugins/pluginStorage';

interface ExportContextModalProps {
  isOpen: boolean;
  store: IsolatedPluginStore;
  installedPlugins: InstalledPluginRecord[];
  initialPromptRequest?: string;
  initialAttachedPluginId?: string | null;
  onClose: () => void;
}

export const ExportContextModal: React.FC<ExportContextModalProps> = ({
  isOpen,
  store,
  installedPlugins,
  initialPromptRequest = '',
  initialAttachedPluginId = null,
  onClose,
}) => {
  const { state, showToast } = useApp();
  const [userPromptRequest, setUserPromptRequest] = useState(initialPromptRequest);
  const [includeInstalledMetadata, setIncludeInstalledMetadata] = useState(false);
  const [attachedPluginId, setAttachedPluginId] = useState<string>(
    initialAttachedPluginId || ''
  );

  const privateSnippets = useMemo(
    () =>
      (state.jr || [])
        .map((j) => (j.t || '').trim())
        .filter((t) => t.length >= 16)
        .slice(0, 10),
    [state.jr]
  );

  const preview = useMemo(
    () =>
      generatePluginExportContext(
        store,
        {
          userPromptRequest,
          includeInstalledMetadata,
          attachedPluginId: attachedPluginId || null,
        },
        undefined,
        {
          pinHash: state.pinHash,
          privateJournalSnippets: privateSnippets,
        }
      ),
    [
      store,
      userPromptRequest,
      includeInstalledMetadata,
      attachedPluginId,
      state.pinHash,
      privateSnippets,
    ]
  );

  if (!isOpen) return null;

  const handleCopyAll = async () => {
    if (!preview.redactionPassed) {
      showToast(preview.privacyNotice);
      return;
    }
    try {
      await navigator.clipboard.writeText(preview.markdownContent);
      showToast('Copied 19-section AI Context to clipboard.');
    } catch {
      showToast('Copy failed — use Download .md instead.');
    }
  };

  const handleDownloadMd = () => {
    if (!preview.redactionPassed) {
      showToast(preview.privacyNotice);
      return;
    }
    const blob = new Blob([preview.markdownContent], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = preview.fileName;
    a.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast(`Exported ${preview.fileName}.`);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Export Fresh-AI Plugin Context"
      className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-3 sm:p-4"
    >
      <div className="w-full max-w-2xl rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] p-4 sm:p-5 space-y-3.5 max-h-[90vh] overflow-y-auto">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <FileText className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Export Context for Fresh AI (19-Section Spec)
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
              {preview.fileName} · {Math.round(preview.byteSize / 1024)} KB · {preview.lineCount} lines
            </p>
          </div>
          <button
            type="button"
            aria-label="Close Export Context dialog"
            onClick={onClose}
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text)] shrink-0"
          >
            <X className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>

        {/* Redaction verification banner */}
        <div
          className={`p-3 rounded-lg border text-xs flex items-start gap-2 ${
            preview.redactionPassed
              ? 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--ok)]'
              : 'bg-[var(--danger-soft)] border-[var(--danger)]/45 text-[var(--danger)]'
          }`}
        >
          {preview.redactionPassed ? (
            <CheckCircle2 className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
          ) : (
            <AlertTriangle className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
          )}
          <div className="min-w-0 space-y-0.5">
            <div className="font-mono font-semibold uppercase text-[11px]">
              {preview.redactionPassed ? 'VERIFIED CLEAN · ZERO PRIVATE STATE' : 'REDACTION GUARD TRIGGERED'}
            </div>
            <div className="text-[var(--text)]">{preview.privacyNotice}</div>
          </div>
        </div>

        {/* Optional Prompt Request & Opt-In Toggles */}
        <div className="space-y-2.5">
          <label className="flex flex-col gap-1">
            <span className="text-xs font-medium text-[var(--text)]">
              Optional: Plugin Idea or Error Codes to Embed in Section 19
            </span>
            <textarea
              rows={2}
              value={userPromptRequest}
              onChange={(e) => setUserPromptRequest(e.target.value)}
              placeholder="e.g. Build a calm weekly screen-break checklist plugin or fix QUOTA_EXCEEDED..."
              className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
            />
          </label>

          <label className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 cursor-pointer">
            <div className="min-w-0">
              <div className="text-xs font-medium text-[var(--text)]">
                Include installed plugin IDs &amp; versions (metadata only)
              </div>
              <div className="text-[11px] text-[var(--text-2)]">
                Lists plugin IDs &amp; lifecycle state — zero stored user records.
              </div>
            </div>
            <input
              type="checkbox"
              checked={includeInstalledMetadata}
              onChange={(e) => setIncludeInstalledMetadata(e.target.checked)}
              className="w-5 h-5 accent-[var(--primary)] shrink-0"
            />
          </label>

          {installedPlugins.length > 0 && (
            <label className="flex flex-col gap-1">
              <span className="text-xs font-medium text-[var(--text)]">
                Optional: Attach Package Files (manifest &amp; document only, zero records)
              </span>
              <select
                value={attachedPluginId}
                onChange={(e) => setAttachedPluginId(e.target.value)}
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                <option value="">None (Spec + Sample only)</option>
                {installedPlugins.map((p) => (
                  <option key={p.pluginId} value={p.pluginId}>
                    {p.displayName} ({p.pluginId} v{p.activeVersion})
                  </option>
                ))}
              </select>
            </label>
          )}
        </div>

        {/* Included vs Excluded Summary */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-[11px]">
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] space-y-1">
            <div className="font-mono uppercase text-[var(--text)] flex items-center gap-1">
              <Shield className="w-3 h-3 stroke-[1.75] text-[var(--ember-text)]" />
              <span>Included</span>
            </div>
            <ul className="list-disc pl-4 space-y-0.5 text-[var(--text-2)]">
              {preview.includedSummary.map((line) => (
                <li key={line}>{line}</li>
              ))}
            </ul>
          </div>
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] space-y-1">
            <div className="font-mono uppercase text-[var(--text)]">Strictly Excluded</div>
            <ul className="list-disc pl-4 space-y-0.5 text-[var(--text-2)]">
              {preview.excludedSummary.map((line) => (
                <li key={line}>{line}</li>
              ))}
            </ul>
          </div>
        </div>

        {/* Live Markdown Preview */}
        <textarea
          readOnly
          rows={8}
          aria-label="Exported AI Context Markdown Preview"
          value={preview.markdownContent}
          className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-mono text-[var(--text)]"
        />

        {/* Actions */}
        <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
          <button
            type="button"
            disabled={!preview.redactionPassed}
            onClick={handleCopyAll}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5 disabled:opacity-50"
          >
            <Copy className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Copy All Markdown</span>
          </button>
          <button
            type="button"
            disabled={!preview.redactionPassed}
            onClick={handleDownloadMd}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 disabled:opacity-50"
          >
            <Download className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Download .md</span>
          </button>
        </div>
      </div>
    </div>
  );
};
