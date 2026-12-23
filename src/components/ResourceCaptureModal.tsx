import React, { useEffect, useState } from 'react';
import {
  AlertCircle,
  Check,
  FileText,
  Globe,
  Link2,
  ListChecks,
  RefreshCw,
  ShieldCheck,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { KNOWN_RESOURCE_KINDS } from '../engines/curatedResourceEngine';
import {
  MAX_TEXT_IMPORT_BYTES,
  stageBibtexImport,
  stageCsvImport,
  stageJsonResearchPack,
  stageMarkdownResearchPack,
  stageMultiUrlLines,
  stagePdfFileImport,
  stageTextFileImport,
  stageUrlInput,
  tryFetchSafeUrlMetadata,
  type CommitImportResult,
  type DuplicateResolutionAction,
  type ImportStagePreview,
  type StagedImportResource,
} from '../engines/curatedResourceImportEngine';
import { MAX_PDF_BYTES } from '../engines/curatedPdfInspector';
import { useAppStore } from '../store/AppStore';
import type { CuratedResourceKind } from '../types';
import { useDialogEscape } from './useDialogA11y';

type CaptureTabId = 'url' | 'multi' | 'bulk' | 'file';
type BulkFormatMode = 'auto' | 'markdown' | 'json' | 'csv' | 'bibtex';

export const ResourceCaptureModal: React.FC<{
  open: boolean;
  onClose: () => void;
  onNavigateToVaultResources?: () => void;
}> = ({ open, onClose, onNavigateToVaultResources }) => {
  const { state, commitCuratedResourceImport } = useAppStore();
  useDialogEscape(open, onClose);

  const [tab, setTab] = useState<CaptureTabId>('url');

  // Single URL state
  const [singleUrl, setSingleUrl] = useState('');
  const [singleTitle, setSingleTitle] = useState('');
  const [singleKind, setSingleKind] = useState<CuratedResourceKind>('web_article');
  const [singleNotes, setSingleNotes] = useState('');
  const [lookupBusy, setLookupBusy] = useState(false);
  const [lookupStatusMsg, setLookupStatusMsg] = useState<string | null>(null);
  const [lookupFailedUrl, setLookupFailedUrl] = useState<string | null>(null);

  // Multi-URL & Bulk inputs
  const [multiText, setMultiText] = useState('');
  const [bulkFormat, setBulkFormat] = useState<BulkFormatMode>('auto');
  const [bulkText, setBulkText] = useState('');
  const [fileBusy, setFileBusy] = useState(false);

  // Staged preview & commit destination
  const [preview, setPreview] = useState<ImportStagePreview | null>(null);
  const [targetPackMode, setTargetPackMode] = useState<'resources_only' | 'new_pack' | 'existing_pack'>('resources_only');
  const [existingPackId, setExistingPackId] = useState('');
  const [newPackTitle, setNewPackTitle] = useState('');
  const [newPackQuestion, setNewPackQuestion] = useState('');
  const [commitResult, setCommitResult] = useState<CommitImportResult | null>(null);

  const existingPacks = (state.curatedLibrary?.researchPacks ?? []).filter((p) => !p.archived);

  useEffect(() => {
    if (!open) return;
    setCommitResult(null);
    setLookupStatusMsg(null);
    setLookupFailedUrl(null);
  }, [open]);

  if (!open) return null;

  const applyStagedPreview = (next: ImportStagePreview) => {
    setPreview(next);
    setCommitResult(null);
    if (next.packDraft) {
      setTargetPackMode('new_pack');
      setNewPackTitle(next.packDraft.title);
      setNewPackQuestion(next.packDraft.researchQuestion);
    } else {
      setTargetPackMode('resources_only');
      setNewPackTitle('');
      setNewPackQuestion('');
    }
  };

  const handleStageLocalUrl = () => {
    setLookupStatusMsg(null);
    setLookupFailedUrl(null);
    const next = stageUrlInput(singleUrl, state, {
      title: singleTitle,
      kind: singleKind,
      notes: singleNotes,
      provenance: 'manual',
    });
    applyStagedPreview(next);
  };

  const handleOptInMetadataLookup = async (overrideUrl?: string) => {
    const raw = (overrideUrl ?? singleUrl).trim();
    const base = stageUrlInput(raw, state, {
      title: singleTitle,
      kind: singleKind,
      notes: singleNotes,
      provenance: 'manual',
    });
    applyStagedPreview(base);
    if (!base.hasAnyValid) return;

    setLookupBusy(true);
    setLookupStatusMsg(null);
    setLookupFailedUrl(null);
    const lookup = await tryFetchSafeUrlMetadata(raw);
    setLookupBusy(false);

    if (!lookup.ok) {
      setLookupStatusMsg(lookup.error);
      setLookupFailedUrl(raw);
      return;
    }

    setPreview((curr) => {
      if (!curr || curr.items.length === 0) return curr;
      const first = curr.items[0];
      const updatedFirst: StagedImportResource = {
        ...first,
        title: singleTitle.trim() || lookup.title || first.title,
        description: lookup.description ?? first.description,
        author: lookup.author ?? first.author,
        publisher: lookup.publisher ?? first.publisher,
        publishedDate: lookup.publishedDate ?? first.publishedDate,
        canonicalUrl: lookup.canonicalUrl ?? first.canonicalUrl,
        extractionStatus: 'url_metadata',
        extractionNote: 'Fetched opt-in HTML metadata locally (bounded 256 KB read).',
      };
      return { ...curr, items: [updatedFirst, ...curr.items.slice(1)] };
    });
    setLookupStatusMsg('Metadata lookup succeeded and merged into staged preview.');
  };

  const handleStageMultiUrl = () => {
    const next = stageMultiUrlLines(multiText, state, 'manual');
    applyStagedPreview(next);
  };

  const handleStageBulkText = () => {
    const trimmed = bulkText.trim();
    if (!trimmed) {
      applyStagedPreview({
        format: 'markdown_pack',
        items: [],
        packDraft: null,
        errors: ['Paste Markdown research, JSON, CSV, or BibTeX content before staging.'],
        warnings: [],
        hasAnyValid: false,
      });
      return;
    }
    let resolvedFormat = bulkFormat;
    if (resolvedFormat === 'auto') {
      if (trimmed.startsWith('{') || trimmed.startsWith('[')) resolvedFormat = 'json';
      else if (/@[a-zA-Z]+\s*\{/.test(trimmed)) resolvedFormat = 'bibtex';
      else if (/^title\s*,|,\s*url\s*(,|$)/im.test(trimmed.split(/\r?\n/)[0] ?? '')) resolvedFormat = 'csv';
      else resolvedFormat = 'markdown';
    }

    if (resolvedFormat === 'json') applyStagedPreview(stageJsonResearchPack(trimmed, state));
    else if (resolvedFormat === 'csv') applyStagedPreview(stageCsvImport(trimmed, state));
    else if (resolvedFormat === 'bibtex') applyStagedPreview(stageBibtexImport(trimmed, state));
    else applyStagedPreview(stageMarkdownResearchPack(trimmed, state));
  };

  const handleFilesSelected = async (fileList: FileList | null) => {
    if (!fileList || fileList.length === 0) return;
    setFileBusy(true);
    try {
      const allItems: StagedImportResource[] = [];
      const allErrors: string[] = [];
      const allWarnings: string[] = [];
      let pickedPackDraft: ImportStagePreview['packDraft'] = null;
      let firstFormat: ImportStagePreview['format'] = 'file_text';

      for (const file of Array.from(fileList)) {
        const lower = file.name.toLowerCase();
        if (lower.endsWith('.pdf') || file.type === 'application/pdf') {
          firstFormat = 'file_pdf';
          if (file.size > MAX_PDF_BYTES) {
            allErrors.push(`"${file.name}" exceeds the 10 MB PDF size limit.`);
            continue;
          }
          const buf = new Uint8Array(await file.arrayBuffer());
          const res = await stagePdfFileImport(buf, file.name, state);
          allItems.push(...res.items);
          allErrors.push(...res.errors);
          allWarnings.push(...res.warnings);
        } else if (
          lower.endsWith('.md') ||
          lower.endsWith('.markdown') ||
          lower.endsWith('.txt') ||
          lower.endsWith('.json') ||
          lower.endsWith('.csv') ||
          lower.endsWith('.bib') ||
          file.type.startsWith('text/') ||
          file.type === 'application/json'
        ) {
          if (file.size > MAX_TEXT_IMPORT_BYTES) {
            allErrors.push(`"${file.name}" exceeds the 2 MB text import cap.`);
            continue;
          }
          const txt = await file.text();
          const res = stageTextFileImport(txt, file.name, state);
          firstFormat = res.format;
          allItems.push(...res.items);
          allErrors.push(...res.errors);
          allWarnings.push(...res.warnings);
          if (!pickedPackDraft && res.packDraft) pickedPackDraft = res.packDraft;
        } else {
          allErrors.push(
            `Unsupported file "${file.name}". Supported formats: .pdf, .md, .txt, .json, .csv, .bib.`
          );
        }
      }

      applyStagedPreview({
        format: firstFormat,
        items: allItems,
        packDraft: pickedPackDraft,
        errors: allErrors,
        warnings: allWarnings,
        hasAnyValid: allItems.some((i) => i.valid) || Boolean(pickedPackDraft?.claims.length),
      });
    } finally {
      setFileBusy(false);
    }
  };

  const updateStagedItem = (tempId: string, patch: Partial<StagedImportResource>) => {
    setPreview((curr) => {
      if (!curr) return curr;
      return {
        ...curr,
        items: curr.items.map((item) => (item.tempId === tempId ? { ...item, ...patch } : item)),
      };
    });
  };

  const removeStagedItem = (tempId: string) => {
    setPreview((curr) => {
      if (!curr) return curr;
      const nextItems = curr.items.filter((i) => i.tempId !== tempId);
      return {
        ...curr,
        items: nextItems,
        hasAnyValid: nextItems.some((i) => i.valid) || Boolean(curr.packDraft?.claims.length),
      };
    });
  };

  const selectedValidCount = preview
    ? preview.items.filter((i) => i.valid && i.include).length
    : 0;

  const canCommit =
    Boolean(preview) &&
    (selectedValidCount > 0 || Boolean(preview?.packDraft?.claims.length)) &&
    (targetPackMode !== 'existing_pack' || Boolean(existingPackId || existingPacks[0]?.id));

  const handleCommit = () => {
    if (!preview) return;
    const res = commitCuratedResourceImport(preview, {
      targetPackMode,
      existingPackId: targetPackMode === 'existing_pack' ? existingPackId || existingPacks[0]?.id : null,
      newPackTitle: newPackTitle.trim() || undefined,
      newPackQuestion: newPackQuestion.trim() || undefined,
    });
    setCommitResult(res);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Universal Resource and Research Pack Capture"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/55 p-2 sm:items-center sm:p-4"
    >
      <div className="cairn-card flex max-h-[92vh] w-full max-w-2xl flex-col overflow-hidden bg-[var(--surface-raised)] p-0 shadow-2xl">
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] px-4 py-3">
          <div className="min-w-0">
            <h2 className="font-display text-base font-bold text-[var(--text)]">
              Add / Import Resources &amp; Research Packs
            </h2>
            <p className="text-[11px] text-[var(--text-2)]">
              Save URLs, multi-link lists, Markdown deep-research notes, JSON/CSV/BibTeX packs, or local PDFs.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close resource capture"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Scrollable Content */}
        <div className="flex-1 space-y-4 overflow-y-auto p-4">
          {/* Privacy Notice */}
          <div className="flex items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-[11px] text-[var(--text-2)]">
            <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-[var(--ember-text)]" />
            <p>
              <strong>Local-first privacy:</strong> URLs, files, and research notes are parsed in your browser and saved only in your local Cairn workspace. Network lookup happens only when you click <em>Try Opt-In Metadata Lookup</em>.
            </p>
          </div>

          {/* Source Mode Tabs */}
          <div
            role="tablist"
            aria-label="Capture input mode"
            className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-4"
          >
            {(
              [
                { id: 'url', label: 'Single URL', icon: Link2 },
                { id: 'multi', label: 'Multi-URL', icon: ListChecks },
                { id: 'bulk', label: 'Bulk Pack', icon: FileText },
                { id: 'file', label: 'Files / PDF', icon: Upload },
              ] as const
            ).map((item) => {
              const Icon = item.icon;
              const active = tab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setTab(item.id)}
                  className={`flex min-h-[40px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold ${
                    active
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5 shrink-0" />
                  <span className="truncate">{item.label}</span>
                </button>
              );
            })}
          </div>

          {/* Tab Panels */}
          {tab === 'url' && (
            <div className="space-y-2.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-3">
              <div>
                <label htmlFor="rc-single-url" className="block text-[11px] font-semibold text-[var(--text)]">
                  Resource URL (http:// or https://)
                </label>
                <input
                  id="rc-single-url"
                  type="url"
                  value={singleUrl}
                  onChange={(e) => setSingleUrl(e.target.value)}
                  placeholder="https://example.org/article"
                  className="mt-1 min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
                />
              </div>

              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <div>
                  <label htmlFor="rc-single-title" className="block text-[11px] font-semibold text-[var(--text)]">
                    Title (optional)
                  </label>
                  <input
                    id="rc-single-title"
                    type="text"
                    value={singleTitle}
                    onChange={(e) => setSingleTitle(e.target.value)}
                    placeholder="Custom title if offline or CORS blocks lookup"
                    className="mt-1 min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="rc-single-kind" className="block text-[11px] font-semibold text-[var(--text)]">
                    Resource Type
                  </label>
                  <select
                    id="rc-single-kind"
                    value={singleKind}
                    onChange={(e) => setSingleKind(e.target.value)}
                    className="mt-1 min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    {KNOWN_RESOURCE_KINDS.map((k) => (
                      <option key={k} value={k}>
                        {k.replace(/_/g, ' ')}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label htmlFor="rc-single-notes" className="block text-[11px] font-semibold text-[var(--text)]">
                  Personal Note (optional)
                </label>
                <input
                  id="rc-single-notes"
                  type="text"
                  value={singleNotes}
                  onChange={(e) => setSingleNotes(e.target.value)}
                  placeholder="Why are you saving this?"
                  className="mt-1 min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs text-[var(--text)]"
                />
              </div>

              <div className="flex flex-wrap gap-2 pt-1">
                <button
                  type="button"
                  onClick={handleStageLocalUrl}
                  className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  <Check className="h-3.5 w-3.5" />
                  Stage Local Only
                </button>
                <button
                  type="button"
                  disabled={lookupBusy}
                  onClick={() => handleOptInMetadataLookup()}
                  className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)] disabled:opacity-60"
                >
                  <Globe className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                  {lookupBusy ? 'Looking up…' : 'Try Opt-In Metadata Lookup'}
                </button>
              </div>

              {lookupStatusMsg && (
                <div className="flex flex-wrap items-center justify-between gap-2 rounded border border-[var(--line)] bg-[var(--surface-sunken)] p-2 text-[11px] text-[var(--text-2)]">
                  <span className="min-w-0 flex-1">{lookupStatusMsg}</span>
                  {lookupFailedUrl && (
                    <button
                      type="button"
                      onClick={() => handleOptInMetadataLookup(lookupFailedUrl)}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded border border-[var(--line-strong)] bg-[var(--surface)] px-2 text-[11px] font-semibold text-[var(--text)]"
                    >
                      <RefreshCw className="h-3 w-3" />
                      Retry Lookup
                    </button>
                  )}
                </div>
              )}
            </div>
          )}

          {tab === 'multi' && (
            <div className="space-y-2.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-3">
              <label htmlFor="rc-multi-text" className="block text-[11px] font-semibold text-[var(--text)]">
                Paste Multiple URLs or Markdown Links (one per line)
              </label>
              <textarea
                id="rc-multi-text"
                rows={5}
                value={multiText}
                onChange={(e) => setMultiText(e.target.value)}
                placeholder={'https://example.org/sleep-guide\n[Spacing Effect](https://example.org/spacing) — core paper'}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={handleStageMultiUrl}
                className="flex min-h-[44px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
              >
                <ListChecks className="h-3.5 w-3.5" />
                Stage URL Batch for Review
              </button>
            </div>
          )}

          {tab === 'bulk' && (
            <div className="space-y-2.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <label htmlFor="rc-bulk-format" className="text-[11px] font-semibold text-[var(--text)]">
                  Import Format
                </label>
                <select
                  id="rc-bulk-format"
                  value={bulkFormat}
                  onChange={(e) => setBulkFormat(e.target.value as BulkFormatMode)}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                >
                  <option value="auto">Auto-detect format</option>
                  <option value="markdown">Markdown Deep Research</option>
                  <option value="json">JSON (cairn_research_pack_v1)</option>
                  <option value="csv">CSV</option>
                  <option value="bibtex">BibTeX (.bib)</option>
                </select>
              </div>
              <label htmlFor="rc-bulk-text" className="sr-only">
                Bulk Research Pack or Source List Content
              </label>
              <textarea
                id="rc-bulk-text"
                rows={6}
                value={bulkText}
                onChange={(e) => setBulkText(e.target.value)}
                placeholder={'# Research Title\nQuestion: ...\n\n## Claims\n- Evidence improves recall [1].\n\n## Sources\n- [1] [Source Title](https://example.org/study)'}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 font-mono-num text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={handleStageBulkText}
                className="flex min-h-[44px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
              >
                <FileText className="h-3.5 w-3.5" />
                Stage Bulk Pack for Review
              </button>
            </div>
          )}

          {tab === 'file' && (
            <div className="space-y-2.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-3">
              <label htmlFor="rc-file-input" className="block text-[11px] font-semibold text-[var(--text)]">
                Choose Local Files (.pdf up to 10 MB · .md, .txt, .json, .csv, .bib up to 2 MB)
              </label>
              <input
                id="rc-file-input"
                type="file"
                multiple
                accept=".pdf,.md,.markdown,.txt,.json,.csv,.bib,application/pdf,text/plain,text/markdown,text/csv,application/json"
                onChange={(e) => handleFilesSelected(e.target.files)}
                className="block w-full cursor-pointer rounded-[var(--radius-ctrl)] border border-dashed border-[var(--line-strong)] bg-[var(--surface-sunken)] p-3 text-xs text-[var(--text)] file:mr-3 file:min-h-[36px] file:rounded file:border-0 file:bg-[var(--primary)] file:px-3 file:text-xs file:font-semibold file:text-[var(--on-primary)]"
              />
              {fileBusy && (
                <p className="text-xs text-[var(--text-2)]" role="status">
                  Inspecting selected file(s) locally…
                </p>
              )}
            </div>
          )}

          {/* Staged Review Preview */}
          {preview && (
            <section className="space-y-3 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h3 className="text-xs font-semibold text-[var(--text)]">
                    Review Before Importing ({preview.items.length} item{preview.items.length === 1 ? '' : 's'})
                  </h3>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    {selectedValidCount} selected · {preview.items.filter((i) => !i.valid).length} rejected ·{' '}
                    {preview.items.filter((i) => i.duplicateMatch).length} duplicate match(es)
                  </p>
                </div>
              </div>

              {preview.errors.length > 0 && (
                <div
                  role="alert"
                  className="space-y-1 rounded border border-rose-500/40 bg-rose-500/10 p-2.5 text-[11px] text-rose-800 dark:text-rose-200"
                >
                  <p className="flex items-center gap-1.5 font-semibold">
                    <AlertCircle className="h-3.5 w-3.5 shrink-0" />
                    Rejected or invalid inputs (valid items preserved):
                  </p>
                  <ul className="list-disc space-y-0.5 pl-4">
                    {preview.errors.map((err, idx) => (
                      <li key={`err-${idx}`}>{err}</li>
                    ))}
                  </ul>
                </div>
              )}

              {preview.warnings.length > 0 && (
                <div className="space-y-1 rounded border border-amber-500/40 bg-amber-500/10 p-2.5 text-[11px] text-amber-800 dark:text-amber-200">
                  {preview.warnings.map((w, idx) => (
                    <p key={`warn-${idx}`}>{w}</p>
                  ))}
                </div>
              )}

              {/* Staged Items Editable Cards */}
              <div className="space-y-2">
                {preview.items.map((item) => (
                  <div
                    key={item.tempId}
                    className={`rounded border p-2.5 space-y-2 text-xs ${
                      item.valid
                        ? 'border-[var(--line)] bg-[var(--surface-sunken)]'
                        : 'border-rose-500/35 bg-rose-500/5 opacity-85'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <label className="flex min-w-0 flex-1 items-center gap-2">
                        <input
                          type="checkbox"
                          disabled={!item.valid}
                          checked={item.include}
                          onChange={(e) => updateStagedItem(item.tempId, { include: e.target.checked })}
                          className="h-4 w-4 shrink-0"
                        />
                        <span className="truncate font-semibold text-[var(--text)]">
                          {item.valid ? 'Include in import' : 'Rejected item'}
                        </span>
                      </label>
                      <button
                        type="button"
                        onClick={() => removeStagedItem(item.tempId)}
                        aria-label={`Remove ${item.title} from staging`}
                        className="flex h-8 w-8 shrink-0 items-center justify-center rounded border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)] hover:text-rose-600"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>

                    {item.error && (
                      <p className="text-[11px] font-medium text-rose-700 dark:text-rose-300">
                        {item.error}
                      </p>
                    )}

                    {item.valid && (
                      <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                        <div className="sm:col-span-2">
                          <label className="block text-[10px] font-semibold text-[var(--text-3)]">
                            Editable Title
                            <input
                              type="text"
                              value={item.title}
                              onChange={(e) => updateStagedItem(item.tempId, { title: e.target.value })}
                              className="mt-0.5 min-h-[38px] w-full rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs font-medium text-[var(--text)]"
                            />
                          </label>
                        </div>
                        <div>
                          <label className="block text-[10px] font-semibold text-[var(--text-3)]">
                            Type
                            <select
                              value={item.kind}
                              onChange={(e) => updateStagedItem(item.tempId, { kind: e.target.value })}
                              className="mt-0.5 min-h-[38px] w-full rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                            >
                              {!KNOWN_RESOURCE_KINDS.includes(item.kind as never) && (
                                <option value={item.kind}>{item.kind}</option>
                              )}
                              {KNOWN_RESOURCE_KINDS.map((k) => (
                                <option key={k} value={k}>
                                  {k.replace(/_/g, ' ')}
                                </option>
                              ))}
                            </select>
                          </label>
                        </div>
                      </div>
                    )}

                    {(item.canonicalUrl || item.attachmentRef || item.extractionNote) && (
                      <div className="space-y-0.5 text-[11px] text-[var(--text-2)]">
                        {item.canonicalUrl && (
                          <p className="break-all font-mono-num text-[10px] text-[var(--text-3)]">
                            {item.canonicalUrl}
                          </p>
                        )}
                        {item.attachmentRef && (
                          <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                            Attachment: {item.attachmentRef} · Status: {item.extractionStatus ?? 'local_only'}
                          </p>
                        )}
                        {item.extractionNote && (
                          <p className="text-[10px] text-[var(--text-2)]">{item.extractionNote}</p>
                        )}
                      </div>
                    )}

                    {item.duplicateMatch && (
                      <div className="flex flex-wrap items-center justify-between gap-2 rounded border border-amber-500/40 bg-amber-500/10 p-2 text-[11px]">
                        <span className="font-medium text-amber-800 dark:text-amber-200">
                          Duplicate match ({item.duplicateMatch.reason})
                        </span>
                        <select
                          aria-label={`Duplicate handling for ${item.title}`}
                          value={item.duplicateAction}
                          onChange={(e) =>
                            updateStagedItem(item.tempId, {
                              duplicateAction: e.target.value as DuplicateResolutionAction,
                            })
                          }
                          className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px] font-semibold text-[var(--text)]"
                        >
                          <option value="skip_duplicate">Skip duplicate</option>
                          <option value="merge_into_existing">Merge metadata &amp; notes</option>
                          <option value="add_new">Save as separate copy</option>
                        </select>
                      </div>
                    )}
                  </div>
                ))}
              </div>

              {/* Research Pack Destination */}
              <div className="space-y-2 rounded border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5">
                <label htmlFor="rc-pack-mode" className="block text-[11px] font-semibold text-[var(--text)]">
                  Target Destination
                </label>
                <select
                  id="rc-pack-mode"
                  value={targetPackMode}
                  onChange={(e) =>
                    setTargetPackMode(
                      e.target.value as 'resources_only' | 'new_pack' | 'existing_pack'
                    )
                  }
                  className="min-h-[42px] w-full rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                >
                  <option value="resources_only">Save as Resources only</option>
                  <option value="new_pack">Save into a New Research Pack</option>
                  <option value="existing_pack" disabled={existingPacks.length === 0}>
                    Attach to Existing Research Pack ({existingPacks.length} available)
                  </option>
                </select>

                {targetPackMode === 'new_pack' && (
                  <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                    <input
                      type="text"
                      aria-label="New Research Pack Title"
                      value={newPackTitle}
                      onChange={(e) => setNewPackTitle(e.target.value)}
                      placeholder="New Research Pack title"
                      className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                    />
                    <input
                      type="text"
                      aria-label="Research Question"
                      value={newPackQuestion}
                      onChange={(e) => setNewPackQuestion(e.target.value)}
                      placeholder="Research question or scope"
                      className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                    />
                  </div>
                )}

                {targetPackMode === 'existing_pack' && existingPacks.length > 0 && (
                  <select
                    aria-label="Select existing research pack"
                    value={existingPackId || existingPacks[0].id}
                    onChange={(e) => setExistingPackId(e.target.value)}
                    className="min-h-[40px] w-full rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                  >
                    {existingPacks.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.title} ({p.references.length} sources)
                      </option>
                    ))}
                  </select>
                )}
              </div>

              {commitResult && (
                <div className="flex flex-wrap items-center justify-between gap-2 rounded border border-emerald-500/40 bg-emerald-500/10 p-2.5 text-xs text-emerald-900 dark:text-emerald-200">
                  <span>
                    Committed: <strong>{commitResult.addedCount} added</strong> ·{' '}
                    <strong>{commitResult.mergedCount} merged</strong> ·{' '}
                    <strong>{commitResult.skippedCount} skipped</strong>
                    {commitResult.failedCount > 0 ? ` · ${commitResult.failedCount} rejected` : ''}.
                  </span>
                  {onNavigateToVaultResources && (
                    <button
                      type="button"
                      onClick={() => {
                        onClose();
                        onNavigateToVaultResources();
                      }}
                      className="min-h-[34px] rounded bg-[var(--primary)] px-2.5 text-[11px] font-semibold text-[var(--on-primary)]"
                    >
                      Open Saved Resources →
                    </button>
                  )}
                </div>
              )}

              <button
                type="button"
                disabled={!canCommit}
                onClick={handleCommit}
                className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-sm font-semibold text-[var(--on-ember)] disabled:opacity-50"
              >
                <Check className="h-4 w-4" />
                Commit Import ({selectedValidCount} Resource{selectedValidCount === 1 ? '' : 's'})
              </button>
            </section>
          )}
        </div>
      </div>
    </div>
  );
};
