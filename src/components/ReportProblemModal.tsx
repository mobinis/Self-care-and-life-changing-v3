import React, { useMemo, useState } from 'react';
import { Bug, CheckCircle2, Copy, Download, ShieldCheck, Trash2, X } from 'lucide-react';
import {
  BUG_REPORT_CATEGORIES,
  buildSanitizedBugReport,
  computeEvidenceCompleteness,
  exportBugReportMarkdown,
  loadLocalBugInbox,
  persistLocalBugInbox,
  saveReportToLocalInbox,
  transitionBugStatus,
  type BugReportCategory,
  type BugReportRecord,
} from '../engines/bugReportEngine';
import { useDialogEscape } from './useDialogA11y';

interface ReportProblemModalProps {
  open: boolean;
  onClose: () => void;
  activeRoute: string;
  appVersion: string;
  buildSha: string;
}

export const ReportProblemModal: React.FC<ReportProblemModalProps> = ({
  open,
  onClose,
  activeRoute,
  appVersion,
  buildSha,
}) => {
  const [tab, setTab] = useState<'compose' | 'inbox'>('compose');
  const [category, setCategory] = useState<BugReportCategory>('broken_action');
  const [expected, setExpected] = useState('');
  const [actual, setActual] = useState('');
  const [repro, setRepro] = useState('');
  const [logExcerpt, setLogExcerpt] = useState('');
  const [includeShotMeta, setIncludeShotMeta] = useState(false);
  const [includeRecordingConsent, setIncludeRecordingConsent] = useState(false);
  const [previewMode, setPreviewMode] = useState(false);
  const [validationError, setValidationError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [inbox, setInbox] = useState<BugReportRecord[]>(() =>
    loadLocalBugInbox(typeof window !== 'undefined' ? window.localStorage : null)
  );
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [fixShaInput, setFixShaInput] = useState('');
  const [fixTestInput, setFixTestInput] = useState('');
  const [inboxError, setInboxError] = useState('');

  useDialogEscape(open, onClose);

  const draft = useMemo(() => {
    const viewport =
      typeof window !== 'undefined' ? `${window.innerWidth}x${window.innerHeight}` : 'unknown';
    const platform =
      typeof navigator !== 'undefined' ? navigator.platform || 'browser' : 'browser';
    return buildSanitizedBugReport({
      category,
      route: activeRoute,
      appVersion,
      buildSha,
      platform,
      viewport,
      expectedBehavior: expected,
      actualBehavior: actual,
      reproSteps: repro,
      sanitizedLogExcerpt: logExcerpt,
      includeScreenshotNotice: includeShotMeta,
      includeRecordingOptIn: includeRecordingConsent,
    });
  }, [category, activeRoute, appVersion, buildSha, expected, actual, repro, logExcerpt, includeShotMeta, includeRecordingConsent]);

  if (!open) return null;

  const handlePreview = () => {
    if (!actual.trim()) {
      setValidationError('Please describe what actually happened before previewing.');
      return;
    }
    setValidationError('');
    setPreviewMode(true);
  };

  const handleSaveLocal = () => {
    const next = saveReportToLocalInbox(inbox, draft);
    setInbox(next);
    persistLocalBugInbox(typeof window !== 'undefined' ? window.localStorage : null, next);
    setFeedback(`Saved locally (${draft.fingerprint}). No GitHub token required and nothing was sent externally.`);
    setPreviewMode(false);
    setExpected('');
    setActual('');
    setRepro('');
    setLogExcerpt('');
    setIncludeShotMeta(false);
    setIncludeRecordingConsent(false);
    setTab('inbox');
    setExpandedId(draft.id);
  };

  const handleCopyMarkdown = async (record: BugReportRecord) => {
    const md = exportBugReportMarkdown(record);
    try {
      await navigator.clipboard.writeText(md);
      setFeedback('Copied sanitized Markdown report to clipboard.');
    } catch {
      setFeedback('Clipboard unavailable — use Export JSON instead.');
    }
  };

  const handleExportJson = (record: BugReportRecord) => {
    const blob = new Blob([JSON.stringify(record, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cairn-bug-${record.fingerprint}.json`;
    a.click();
    URL.revokeObjectURL(url);
    setFeedback(`Exported cairn-bug-${record.fingerprint}.json.`);
  };

  const handleToggleAttachment = (reportId: string, attId: string) => {
    const next = inbox.map((r) =>
      r.id === reportId
        ? { ...r, attachments: r.attachments.map((a) => (a.id === attId ? { ...a, included: !a.included } : a)) }
        : r
    );
    setInbox(next);
    persistLocalBugInbox(typeof window !== 'undefined' ? window.localStorage : null, next);
  };

  const handleDeleteLocal = (reportId: string) => {
    const next = inbox.filter((r) => r.id !== reportId);
    setInbox(next);
    persistLocalBugInbox(typeof window !== 'undefined' ? window.localStorage : null, next);
  };

  const handleMarkVerifiedFixed = (record: BugReportRecord) => {
    const res = transitionBugStatus(record, 'verified_fixed', {
      verifiedFixedSha: fixShaInput,
      regressionTestName: fixTestInput,
      regressionTestPassed: true,
    });
    if (!res.ok) {
      setInboxError(res.error);
      return;
    }
    setInboxError('');
    const next = inbox.map((r) => (r.id === record.id ? res.record : r));
    setInbox(next);
    persistLocalBugInbox(typeof window !== 'undefined' ? window.localStorage : null, next);
    setFixShaInput('');
    setFixTestInput('');
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-3 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Report a problem and local issue inbox"
    >
      <div className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] shadow-2xl">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] px-4 py-3">
          <div className="flex items-center gap-2">
            <Bug className="h-4 w-4 text-[var(--ember-text)]" />
            <div>
              <h2 className="text-sm font-semibold text-[var(--text)]">Report a Problem</h2>
              <p className="text-[11px] text-[var(--text-2)]">
                Active route: <span className="font-mono-num">{activeRoute}</span> · Auto-redacted · Local-first
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close report dialog"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 border-b border-[var(--line)] bg-[var(--surface-sunken)] px-4 py-2" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'compose'}
            onClick={() => setTab('compose')}
            className={`min-h-[40px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
              tab === 'compose'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
            }`}
          >
            New Report
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'inbox'}
            onClick={() => setTab('inbox')}
            className={`min-h-[40px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
              tab === 'inbox'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
            }`}
          >
            Local Inbox ({inbox.length})
          </button>
        </div>

        {/* Body */}
        <div className="flex-1 space-y-3 overflow-y-auto p-4 text-xs">
          <div className="flex items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-[11px] text-[var(--text-2)]">
            <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-[var(--ok)]" />
            <span>
              PINs, API keys, tokens, emails, phone numbers, financial amounts, and private notes are redacted by default. Raw databases and full app state are never attached.
            </span>
          </div>

          {feedback && (
            <div role="status" className="rounded-[var(--radius-ctrl)] border border-[var(--ok)]/40 bg-[var(--ok-soft)] px-3 py-2 text-[11px] font-medium text-[var(--ok)]">
              {feedback}
            </div>
          )}

          {tab === 'compose' && !previewMode && (
            <div className="space-y-3">
              <div>
                <label className="mb-1 block font-semibold text-[var(--text)]" htmlFor="bug-cat">
                  Category
                </label>
                <select
                  id="bug-cat"
                  value={category}
                  onChange={(e) => setCategory(e.target.value as BugReportCategory)}
                  className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs text-[var(--text)]"
                >
                  {BUG_REPORT_CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="mb-1 block font-semibold text-[var(--text)]" htmlFor="bug-expected">
                  Expected behavior
                </label>
                <textarea
                  id="bug-expected"
                  rows={2}
                  value={expected}
                  onChange={(e) => setExpected(e.target.value)}
                  placeholder="What did you expect to happen?"
                  className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5 text-xs text-[var(--text)]"
                />
              </div>

              <div>
                <label className="mb-1 block font-semibold text-[var(--text)]" htmlFor="bug-actual">
                  Actual behavior *
                </label>
                <textarea
                  id="bug-actual"
                  rows={2}
                  value={actual}
                  onChange={(e) => setActual(e.target.value)}
                  placeholder="What happened instead?"
                  className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5 text-xs text-[var(--text)]"
                />
              </div>

              <div>
                <label className="mb-1 block font-semibold text-[var(--text)]" htmlFor="bug-repro">
                  Reproduction steps
                </label>
                <textarea
                  id="bug-repro"
                  rows={2}
                  value={repro}
                  onChange={(e) => setRepro(e.target.value)}
                  placeholder="1. Open... 2. Tap... 3. Observe..."
                  className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5 text-xs text-[var(--text)]"
                />
              </div>

              <div>
                <label className="mb-1 block font-semibold text-[var(--text)]" htmlFor="bug-logs">
                  Optional sanitized log excerpt
                </label>
                <textarea
                  id="bug-logs"
                  rows={2}
                  value={logExcerpt}
                  onChange={(e) => setLogExcerpt(e.target.value)}
                  placeholder="Paste up to 20 lines of relevant log text (secrets auto-redacted)"
                  className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5 font-mono-num text-[11px] text-[var(--text)]"
                />
              </div>

              <div className="space-y-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5">
                <label className="flex cursor-pointer items-center gap-2 text-[11px] text-[var(--text)]">
                  <input
                    type="checkbox"
                    checked={includeShotMeta}
                    onChange={(e) => setIncludeShotMeta(e.target.checked)}
                  />
                  Include viewport metadata notice (no silent screenshot capture)
                </label>
                <label className="flex cursor-pointer items-center gap-2 text-[11px] text-[var(--text)]">
                  <input
                    type="checkbox"
                    checked={includeRecordingConsent}
                    onChange={(e) => setIncludeRecordingConsent(e.target.checked)}
                  />
                  Opt-in to manual screen recording note (never recorded in background)
                </label>
              </div>

              {validationError && (
                <p role="alert" className="text-[11px] font-semibold text-[var(--danger)]">
                  {validationError}
                </p>
              )}

              <button
                type="button"
                onClick={handlePreview}
                className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
              >
                Preview Sanitized Report
              </button>
            </div>
          )}

          {tab === 'compose' && previewMode && (
            <div className="space-y-3">
              <pre className="max-h-64 overflow-auto whitespace-pre-wrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-3 font-mono-num text-[11px] text-[var(--text)]">
                {exportBugReportMarkdown(draft)}
              </pre>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setPreviewMode(false)}
                  className="min-h-[44px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  Back to Edit
                </button>
                <button
                  type="button"
                  onClick={() => handleCopyMarkdown(draft)}
                  className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  <Copy className="h-3.5 w-3.5" />
                  Copy Markdown
                </button>
                <button
                  type="button"
                  onClick={() => handleExportJson(draft)}
                  className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
                >
                  <Download className="h-3.5 w-3.5" />
                  Export JSON
                </button>
                <button
                  type="button"
                  onClick={handleSaveLocal}
                  className="min-h-[44px] flex-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Save to Local Inbox
                </button>
              </div>
            </div>
          )}

          {tab === 'inbox' && (
            <div className="space-y-2.5">
              {inboxError && (
                <p role="alert" className="rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--surface)] px-3 py-2 text-[11px] font-semibold text-[var(--danger)]">
                  {inboxError}
                </p>
              )}
              {inbox.length === 0 ? (
                <p className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-4 text-center text-[var(--text-2)]">
                  No local reports saved yet. File a problem from any screen — no GitHub token required.
                </p>
              ) : (
                inbox.map((item) => {
                  const isOpen = expandedId === item.id;
                  const completeness = computeEvidenceCompleteness(item);
                  return (
                    <div
                      key={item.id}
                      className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-3"
                    >
                      <button
                        type="button"
                        onClick={() => setExpandedId(isOpen ? null : item.id)}
                        className="flex w-full items-start justify-between gap-2 text-left"
                      >
                        <div className="min-w-0">
                          <p className="truncate font-semibold text-[var(--text)]">{item.title}</p>
                          <p className="mt-0.5 text-[11px] text-[var(--text-2)]">
                            {item.severity.toUpperCase()} · {item.status} · {item.confidence} · {item.route} · Seen {item.recurrenceCount}× · Evidence {completeness}%
                          </p>
                        </div>
                        <span className="shrink-0 font-mono-num text-[10px] text-[var(--text-3)]">
                          {item.fingerprint}
                        </span>
                      </button>

                      {isOpen && (
                        <div className="mt-3 space-y-2 border-t border-[var(--line)] pt-2.5 text-[11px]">
                          <p><strong>Expected:</strong> {item.expectedBehavior || '—'}</p>
                          <p><strong>Actual:</strong> {item.actualBehavior || '—'}</p>
                          <p><strong>Repro:</strong> {item.reproSteps || '—'}</p>
                          {item.attachments.length > 0 && (
                            <div className="space-y-1">
                              <p className="font-semibold">Attachments (toggle to include/exclude):</p>
                              {item.attachments.map((att) => (
                                <label key={att.id} className="flex items-center gap-2">
                                  <input
                                    type="checkbox"
                                    checked={att.included}
                                    onChange={() => handleToggleAttachment(item.id, att.id)}
                                  />
                                  <span>{att.label}</span>
                                </label>
                              ))}
                            </div>
                          )}

                          {item.status !== 'verified_fixed' && (
                            <div className="flex flex-wrap items-center gap-2 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-2">
                              <input
                                type="text"
                                value={fixShaInput}
                                onChange={(e) => setFixShaInput(e.target.value)}
                                placeholder="Fixed commit SHA"
                                className="min-h-[36px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px]"
                              />
                              <input
                                type="text"
                                value={fixTestInput}
                                onChange={(e) => setFixTestInput(e.target.value)}
                                placeholder="Passing regression test"
                                className="min-h-[36px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px]"
                              />
                              <button
                                type="button"
                                onClick={() => handleMarkVerifiedFixed(item)}
                                className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ok)] px-2.5 text-[11px] font-semibold text-white"
                              >
                                <CheckCircle2 className="h-3.5 w-3.5" />
                                Verify Fixed
                              </button>
                            </div>
                          )}

                          <div className="flex flex-wrap gap-2 pt-1">
                            <button
                              type="button"
                              onClick={() => handleCopyMarkdown(item)}
                              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] px-2.5 font-semibold"
                            >
                              <Copy className="h-3 w-3" />
                              Copy
                            </button>
                            <button
                              type="button"
                              onClick={() => handleExportJson(item)}
                              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] px-2.5 font-semibold"
                            >
                              <Download className="h-3 w-3" />
                              Export
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDeleteLocal(item.id)}
                              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 px-2.5 font-semibold text-[var(--danger)]"
                            >
                              <Trash2 className="h-3 w-3" />
                              Remove
                            </button>
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
