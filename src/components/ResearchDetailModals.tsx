import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  BookOpen,
  Check,
  Copy,
  ExternalLink,
  Layers,
  Link2,
  Link2Off,
  Pencil,
  Plus,
  Sparkles,
  Trash2,
  UserCheck,
  X,
} from 'lucide-react';
import { formatCitation, KNOWN_RESOURCE_KINDS } from '../engines/curatedResourceEngine';
import {
  buildPackAuditSummary,
  buildResourceIntegritySummary,
  getResourceDomainLabel,
} from '../engines/researchDiscoveryEngine';
import { WHOLE_LIFE_DOMAINS } from '../engines/wholeLifeCatalog';
import { useAppStore } from '../store/AppStore';
import type {
  CuratedResourceKind,
  CuratedResourceRecord,
  ResearchClaimStatus,
  ResearchPack,
  ResourceStudyStatus,
} from '../types';
import { CairnButton } from './DesignPrimitives';

const STUDY_STATUSES: ResourceStudyStatus[] = ['queued', 'reading', 'paused', 'completed', 'archived'];
const CLAIM_STATUSES: ResearchClaimStatus[] = ['supported', 'uncertain', 'contradictory', 'open_question'];

export const ResourceDetailModal: React.FC<{
  resource: CuratedResourceRecord;
  onClose: () => void;
  onOpenPack?: (packId: string) => void;
}> = ({ resource, onClose, onOpenPack }) => {
  const {
    state,
    updateCuratedResourceMetadata,
    acceptCuratedClassification,
    rejectCuratedClassification,
    linkCuratedEntityToResource,
    unlinkCuratedEntity,
    addCuratedResourceToPack,
    removeCuratedResourceFromPack,
    markCuratedSourceStatus,
  } = useAppStore();

  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState(resource.title);
  const [author, setAuthor] = useState(resource.author ?? '');
  const [publisher, setPublisher] = useState(resource.publisher ?? '');
  const [publishedDate, setPublishedDate] = useState(resource.publishedDate ?? '');
  const [description, setDescription] = useState(resource.description ?? '');
  const [kind, setKind] = useState<CuratedResourceKind>(resource.kind);
  const [noteDraft, setNoteDraft] = useState(resource.userNotes);
  const [showPrivateNotes, setShowPrivateNotes] = useState(false);
  const [citationStyle, setCitationStyle] = useState<'plain' | 'apa_like' | 'bibtex'>('plain');
  const [copiedCitation, setCopiedCitation] = useState(false);
  const [selectedDomainToLink, setSelectedDomainToLink] = useState('');
  const [selectedGoalToLink, setSelectedGoalToLink] = useState('');
  const [selectedPackToAdd, setSelectedPackToAdd] = useState('');

  useEffect(() => {
    setTitle(resource.title);
    setAuthor(resource.author ?? '');
    setPublisher(resource.publisher ?? '');
    setPublishedDate(resource.publishedDate ?? '');
    setDescription(resource.description ?? '');
    setKind(resource.kind);
    setNoteDraft(resource.userNotes);
  }, [resource]);

  const packs = (state.curatedLibrary?.researchPacks ?? []).filter((p) => !p.archived);
  const integrity = buildResourceIntegritySummary(resource, packs);
  const citationText = formatCitation(resource, citationStyle);
  const safeUrl = resource.canonicalUrl ?? resource.sourceUrl ?? null;

  const saveMetadata = () => {
    updateCuratedResourceMetadata(resource.id, {
      title,
      author: author || null,
      publisher: publisher || null,
      publishedDate: publishedDate || null,
      description: description || null,
      kind,
    });
    setEditing(false);
  };

  const copyCitation = () => {
    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(citationText).catch(() => {});
    }
    setCopiedCitation(true);
    window.setTimeout(() => setCopiedCitation(false), 1800);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-3 backdrop-blur-[2px]"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={`Resource details: ${resource.title}`}
        className="flex max-h-[88vh] w-full max-w-2xl flex-col overflow-hidden rounded-[20px] border border-[var(--line-strong)] bg-[var(--surface)] shadow-2xl"
      >
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] px-4 py-3">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-1.5 text-[10px]">
              <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-1.5 py-0.5 font-semibold text-[var(--ember-text)]">
                {resource.kind.replace(/_/g, ' ')}
              </span>
              <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-1.5 py-0.5 font-mono-num text-[var(--text-2)]">
                {resource.provenance.replace(/_/g, ' ')}
              </span>
              {integrity.isBrokenLink && (
                <span className="inline-flex items-center gap-1 rounded border border-rose-500/40 bg-rose-500/10 px-1.5 py-0.5 font-semibold text-rose-600 dark:text-rose-400">
                  <AlertTriangle className="h-3 w-3" />
                  broken / inaccessible link
                </span>
              )}
            </div>
            <h2 className="font-display text-base font-semibold leading-snug text-[var(--text)]">
              {resource.title}
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              {[
                resource.author || null,
                resource.publisher || null,
                integrity.publishedDate ? `Published ${integrity.publishedDate}` : null,
                integrity.accessedDate ? `Accessed ${integrity.accessedDate}` : null,
              ]
                .filter(Boolean)
                .join(' · ') || 'No author/publisher/date recorded yet'}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close resource detail"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 space-y-4 overflow-y-auto p-4 text-xs">
          {/* Missing metadata & integrity banner */}
          {integrity.missingMetadata.length > 0 && (
            <div className="rounded-lg border border-amber-500/35 bg-amber-500/10 px-3 py-2 text-[11px] text-amber-800 dark:text-amber-200">
              <strong>Missing metadata:</strong> {integrity.missingMetadata.join(', ')}. Unknown fields remain blank rather than fabricated.
            </div>
          )}

          {/* Quick Actions & Status */}
          <div className="flex flex-wrap items-center gap-2">
            {safeUrl && (
              <a
                href={safeUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--ember)] bg-[var(--ember-soft)] px-3 text-xs font-semibold text-[var(--ember-text)]"
              >
                <ExternalLink className="h-3.5 w-3.5" />
                Open Original
              </a>
            )}
            <button
              type="button"
              onClick={() => setEditing((v) => !v)}
              className="inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)]"
            >
              <Pencil className="h-3.5 w-3.5" />
              {editing ? 'Cancel Edit' : 'Edit Metadata'}
            </button>
            <button
              type="button"
              onClick={() =>
                markCuratedSourceStatus(
                  resource.id,
                  integrity.isBrokenLink ? 'unverified' : 'broken_link'
                )
              }
              className="inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text-2)]"
            >
              {integrity.isBrokenLink ? 'Clear Broken Flag' : 'Mark Broken Link'}
            </button>
            <label className="inline-flex items-center gap-1.5 text-[11px] text-[var(--text-2)]">
              Status
              <select
                aria-label="Resource study status"
                value={resource.status}
                onChange={(e) =>
                  updateCuratedResourceMetadata(resource.id, {
                    status: e.target.value as ResourceStudyStatus,
                    inStudyQueue: e.target.value === 'queued' || e.target.value === 'reading',
                  })
                }
                className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
              >
                {STUDY_STATUSES.map((st) => (
                  <option key={st} value={st}>
                    {st}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {editing && (
            <div className="cairn-sunken space-y-2.5 p-3">
              <p className="font-semibold text-[var(--text)]">Edit Canonical Metadata</p>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <input
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Title"
                  className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)] sm:col-span-2"
                />
                <input
                  value={author}
                  onChange={(e) => setAuthor(e.target.value)}
                  placeholder="Author (optional)"
                  className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                />
                <input
                  value={publisher}
                  onChange={(e) => setPublisher(e.target.value)}
                  placeholder="Publisher / site (optional)"
                  className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                />
                <input
                  value={publishedDate}
                  onChange={(e) => setPublishedDate(e.target.value)}
                  placeholder="Published date (e.g. 2025-04-12)"
                  className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
                />
                <select
                  value={kind}
                  onChange={(e) => setKind(e.target.value as CuratedResourceKind)}
                  className="min-h-[40px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                >
                  {KNOWN_RESOURCE_KINDS.map((k) => (
                    <option key={k} value={k}>
                      {k.replace(/_/g, ' ')}
                    </option>
                  ))}
                </select>
                <textarea
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Source description / excerpt"
                  rows={2}
                  className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-xs text-[var(--text)] sm:col-span-2"
                />
              </div>
              <div className="flex justify-end gap-2">
                <CairnButton onClick={saveMetadata}>Save Metadata</CairnButton>
              </div>
            </div>
          )}

          {/* 1. SOURCE TEXT (visually distinct from notes/AI) */}
          <section className="rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] p-3 space-y-1.5">
            <div className="flex items-center justify-between gap-2">
              <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-[var(--text)]">
                <BookOpen className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Source Text &amp; File
              </span>
              <span className="text-[10px] text-[var(--text-3)]">Original / extracted</span>
            </div>
            <p className="text-[11px] leading-relaxed text-[var(--text-2)]">
              {resource.description?.trim() || 'No source description captured.'}
            </p>
            {resource.extraMetadata?.attachmentRef && (
              <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                File: {resource.extraMetadata.attachmentRef}
              </p>
            )}
          </section>

          {/* 2. GENERATED SUMMARY (explicitly flagged non-authoritative) */}
          {resource.generatedSummary?.isGenerated && resource.generatedSummary.text.trim() && (
            <section className="rounded-xl border border-amber-500/40 bg-amber-500/5 p-3 space-y-1.5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-amber-800 dark:text-amber-300">
                  <Sparkles className="h-3.5 w-3.5" />
                  AI-Generated Summary (Not Authoritative Evidence)
                </span>
                <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                  {resource.generatedSummary.modelOrOrigin}
                </span>
              </div>
              <p className="text-[11px] leading-relaxed text-[var(--text-2)]">
                {resource.generatedSummary.text}
              </p>
            </section>
          )}

          {/* 3. INFERRED CLASSIFICATION RATIONALE */}
          {resource.classification && (
            <section className="rounded-xl border border-sky-500/35 bg-sky-500/5 p-3 space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-[11px] font-semibold uppercase tracking-wide text-sky-800 dark:text-sky-300">
                  Inferred Suggestion ({resource.classification.status.replace(/_/g, ' ')} · {Math.round(resource.classification.confidence * 100)}%)
                </span>
                <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                  {resource.classification.classifierVersion} · {resource.classification.origin}
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)]">{resource.classification.rationale}</p>
              {resource.classification.evidence.slice(0, 4).map((ev, idx) => (
                <p key={`${ev.field}_${idx}`} className="text-[10px] text-[var(--text-3)]">
                  • {ev.reason} ({ev.field})
                </p>
              ))}
              {(resource.classification.status === 'needs_review' ||
                resource.classification.status === 'auto_applied') && (
                <div className="flex flex-wrap gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => acceptCuratedClassification(resource.id)}
                    className="inline-flex min-h-[36px] items-center gap-1 rounded border border-emerald-500/40 bg-emerald-500/10 px-2.5 text-[11px] font-semibold text-emerald-800 dark:text-emerald-300"
                  >
                    <Check className="h-3.5 w-3.5" />
                    Accept Suggestion
                  </button>
                  <button
                    type="button"
                    onClick={() => rejectCuratedClassification(resource.id)}
                    className="inline-flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text-2)]"
                  >
                    <X className="h-3.5 w-3.5" />
                    Dismiss &amp; Remember
                  </button>
                </div>
              )}
            </section>
          )}

          {/* 4. USER NOTES & HIGHLIGHTS (privacy-guarded reveal) */}
          <section className="rounded-xl border border-emerald-500/35 bg-emerald-500/5 p-3 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-emerald-800 dark:text-emerald-300">
                <UserCheck className="h-3.5 w-3.5" />
                User Notes &amp; Highlights (Private)
              </span>
              <button
                type="button"
                onClick={() => setShowPrivateNotes((v) => !v)}
                className="text-[10px] font-semibold text-[var(--ember-text)] underline"
              >
                {showPrivateNotes ? 'Hide Notes' : integrity.hasUserNotes ? 'Reveal / Edit Notes' : 'Add Note'}
              </button>
            </div>
            {showPrivateNotes ? (
              <div className="space-y-2">
                <textarea
                  value={noteDraft}
                  onChange={(e) => setNoteDraft(e.target.value)}
                  rows={3}
                  placeholder="Write your own interpretation, reflections, or follow-up questions..."
                  className="w-full rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-xs text-[var(--text)]"
                />
                <div className="flex justify-end">
                  <CairnButton
                    onClick={() =>
                      updateCuratedResourceMetadata(resource.id, { userNotes: noteDraft })
                    }
                  >
                    Save Note
                  </CairnButton>
                </div>
              </div>
            ) : (
              <p className="text-[11px] text-[var(--text-2)]">
                {integrity.hasUserNotes
                  ? 'Private user notes stay hidden in Learn summaries until you intentionally reveal them.'
                  : 'No user notes yet.'}
              </p>
            )}
          </section>

          {/* 5. LINKED DOMAINS / GOALS (single canonical ID) */}
          <section className="cairn-sunken p-3 space-y-2">
            <p className="inline-flex items-center gap-1.5 font-semibold text-[var(--text)]">
              <Link2 className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              Linked Domains &amp; Goals ({resource.linkedEntities.length})
            </p>
            {resource.linkedEntities.length > 0 && (
              <div className="flex flex-wrap gap-1.5">
                {resource.linkedEntities.map((lnk) => (
                  <button
                    key={`${lnk.type}:${lnk.id}`}
                    type="button"
                    onClick={() => unlinkCuratedEntity(resource.id, lnk.type, lnk.id)}
                    className="inline-flex min-h-[32px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px] text-[var(--text)]"
                  >
                    <span className="text-[var(--text-3)]">{lnk.type.replace(/_/g, ' ')}:</span>
                    <span>{lnk.label ?? getResourceDomainLabel(lnk.id) ?? lnk.id}</span>
                    <Link2Off className="h-3 w-3 text-[var(--text-3)]" />
                  </button>
                ))}
              </div>
            )}
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              <div className="flex gap-1.5">
                <select
                  aria-label="Select domain to link"
                  value={selectedDomainToLink}
                  onChange={(e) => setSelectedDomainToLink(e.target.value)}
                  className="min-h-[36px] min-w-0 flex-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                >
                  <option value="">Link domain…</option>
                  {WHOLE_LIFE_DOMAINS.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.shortTitle}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  disabled={!selectedDomainToLink}
                  onClick={() => {
                    const spec = WHOLE_LIFE_DOMAINS.find((d) => d.id === selectedDomainToLink);
                    if (spec) {
                      linkCuratedEntityToResource(resource.id, {
                        type: 'domain',
                        id: spec.id,
                        label: spec.shortTitle,
                      });
                      setSelectedDomainToLink('');
                    }
                  }}
                  className="min-h-[36px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)] disabled:opacity-40"
                >
                  Link
                </button>
              </div>
              {state.roadmapGoals.length > 0 && (
                <div className="flex gap-1.5">
                  <select
                    aria-label="Select goal to link"
                    value={selectedGoalToLink}
                    onChange={(e) => setSelectedGoalToLink(e.target.value)}
                    className="min-h-[36px] min-w-0 flex-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                  >
                    <option value="">Link goal…</option>
                    {state.roadmapGoals.map((g) => (
                      <option key={g.id} value={g.id}>
                        {g.title}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    disabled={!selectedGoalToLink}
                    onClick={() => {
                      const goal = state.roadmapGoals.find((g) => g.id === selectedGoalToLink);
                      if (goal) {
                        linkCuratedEntityToResource(resource.id, {
                          type: 'roadmap_goal',
                          id: goal.id,
                          label: goal.title,
                        });
                        setSelectedGoalToLink('');
                      }
                    }}
                    className="min-h-[36px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)] disabled:opacity-40"
                  >
                    Link
                  </button>
                </div>
              )}
            </div>
          </section>

          {/* 6. RESEARCH PACK MEMBERSHIP */}
          <section className="cairn-sunken p-3 space-y-2">
            <p className="inline-flex items-center gap-1.5 font-semibold text-[var(--text)]">
              <Layers className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              Research Pack Membership ({integrity.memberPackIds.length})
            </p>
            {integrity.memberPackIds.length > 0 && (
              <div className="flex flex-wrap gap-1.5">
                {integrity.memberPackIds.map((pid) => {
                  const p = packs.find((x) => x.id === pid);
                  if (!p) return null;
                  return (
                    <div
                      key={pid}
                      className="inline-flex items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px]"
                    >
                      <button
                        type="button"
                        onClick={() => onOpenPack?.(pid)}
                        className="font-semibold text-[var(--ember-text)] underline"
                      >
                        {p.title}
                      </button>
                      <button
                        type="button"
                        aria-label={`Remove from ${p.title}`}
                        onClick={() => removeCuratedResourceFromPack(pid, resource.id)}
                        className="text-[var(--text-3)] hover:text-rose-500"
                      >
                        <Trash2 className="h-3 w-3" />
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
            {packs.length > 0 && (
              <div className="flex gap-1.5">
                <select
                  aria-label="Add to research pack"
                  value={selectedPackToAdd}
                  onChange={(e) => setSelectedPackToAdd(e.target.value)}
                  className="min-h-[36px] min-w-0 flex-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                >
                  <option value="">Add to research pack…</option>
                  {packs
                    .filter((p) => !integrity.memberPackIds.includes(p.id))
                    .map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.title}
                      </option>
                    ))}
                </select>
                <button
                  type="button"
                  disabled={!selectedPackToAdd}
                  onClick={() => {
                    addCuratedResourceToPack(selectedPackToAdd, resource.id);
                    setSelectedPackToAdd('');
                  }}
                  className="inline-flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)] disabled:opacity-40"
                >
                  <Plus className="h-3 w-3" />
                  Add
                </button>
              </div>
            )}
          </section>

          {/* 7. CITATION */}
          <section className="cairn-sunken p-3 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="font-semibold text-[var(--text)]">Citation</p>
              <div className="flex gap-1 rounded border border-[var(--line)] bg-[var(--surface)] p-0.5">
                {(['plain', 'apa_like', 'bibtex'] as const).map((st) => (
                  <button
                    key={st}
                    type="button"
                    onClick={() => setCitationStyle(st)}
                    className={`min-h-[28px] rounded px-2 text-[10px] font-semibold ${
                      citationStyle === st
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-2)]'
                    }`}
                  >
                    {st === 'apa_like' ? 'APA' : st === 'bibtex' ? 'BibTeX' : 'Plain'}
                  </button>
                ))}
              </div>
            </div>
            <pre className="whitespace-pre-wrap break-all rounded border border-[var(--line)] bg-[var(--surface)] p-2 font-mono-num text-[10px] text-[var(--text-2)]">
              {citationText}
            </pre>
            <button
              type="button"
              onClick={copyCitation}
              className="inline-flex min-h-[36px] items-center gap-1.5 rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)]"
            >
              {copiedCitation ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
              {copiedCitation ? 'Copied' : 'Copy Citation'}
            </button>
          </section>
        </div>
      </div>
    </div>
  );
};

export const ResearchPackDetailModal: React.FC<{
  pack: ResearchPack;
  resourcesById: ReadonlyMap<string, CuratedResourceRecord>;
  onClose: () => void;
  onOpenResource?: (resourceId: string) => void;
}> = ({ pack, resourcesById, onClose, onOpenResource }) => {
  const {
    state,
    addCuratedResourceToPack,
    removeCuratedResourceFromPack,
    addCuratedPackOpenQuestion,
    updateCuratedPackClaimStatus,
  } = useAppStore();

  const [newQuestion, setNewQuestion] = useState('');
  const [resourceToAdd, setResourceToAdd] = useState('');
  const audit = buildPackAuditSummary(pack, resourcesById);
  const allActiveResources = (state.curatedLibrary?.resources ?? []).filter((r) => !r.archived);
  const memberIds = new Set(pack.references.map((ref) => ref.resourceId));

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-3 backdrop-blur-[2px]"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={`Research Pack audit: ${pack.title}`}
        className="flex max-h-[88vh] w-full max-w-2xl flex-col overflow-hidden rounded-[20px] border border-[var(--line-strong)] bg-[var(--surface)] shadow-2xl"
      >
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] px-4 py-3">
          <div className="min-w-0 space-y-1">
            <span className="inline-flex items-center gap-1 text-[10px] font-semibold uppercase text-[var(--ember-text)]">
              <Layers className="h-3 w-3" />
              Research Pack Audit
            </span>
            <h2 className="font-display text-base font-semibold leading-snug text-[var(--text)]">
              {pack.title}
            </h2>
            {pack.researchQuestion && (
              <p className="text-xs text-[var(--text-2)]">{pack.researchQuestion}</p>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close research pack detail"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 space-y-4 overflow-y-auto p-4 text-xs">
          {/* Integrity summary strip */}
          <div className="flex flex-wrap gap-1.5 text-[10px]">
            <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
              {pack.references.length} sources
            </span>
            <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num">
              {audit.supportedCount} supported
            </span>
            {audit.contradictoryCount > 0 && (
              <span className="rounded border border-rose-500/40 bg-rose-500/10 px-2 py-0.5 font-semibold text-rose-600 dark:text-rose-400">
                {audit.contradictoryCount} contradictory
              </span>
            )}
            {(audit.uncertainCount > 0 || audit.unsupportedClaimsCount > 0) && (
              <span className="rounded border border-amber-500/40 bg-amber-500/10 px-2 py-0.5 font-semibold text-amber-800 dark:text-amber-300">
                {audit.uncertainCount} uncertain · {audit.unsupportedClaimsCount} unsupported
              </span>
            )}
            {audit.brokenSourceCount > 0 && (
              <span className="rounded border border-rose-500/40 bg-rose-500/10 px-2 py-0.5 font-semibold text-rose-600 dark:text-rose-400">
                {audit.brokenSourceCount} broken source(s)
              </span>
            )}
          </div>

          {(pack.scope || pack.intendedOutcome) && (
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {pack.scope && (
                <div className="cairn-sunken p-2.5">
                  <p className="text-[10px] font-semibold uppercase text-[var(--text-3)]">Scope</p>
                  <p className="mt-1 text-[11px] text-[var(--text-2)]">{pack.scope}</p>
                </div>
              )}
              {pack.intendedOutcome && (
                <div className="cairn-sunken p-2.5">
                  <p className="text-[10px] font-semibold uppercase text-[var(--text-3)]">Intended Outcome</p>
                  <p className="mt-1 text-[11px] text-[var(--text-2)]">{pack.intendedOutcome}</p>
                </div>
              )}
            </div>
          )}

          {/* Synthesis (visually flagged if generated) */}
          {(pack.synthesis.sourceFacts || pack.synthesis.interpretation) && (
            <section
              className={`rounded-xl border p-3 space-y-1.5 ${
                audit.hasGeneratedSynthesis
                  ? 'border-amber-500/40 bg-amber-500/5'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)]'
              }`}
            >
              <p className="text-[11px] font-semibold uppercase text-[var(--text)]">
                {audit.hasGeneratedSynthesis
                  ? 'Generated Synthesis (Review Against Sources Below)'
                  : 'Source Facts & User Interpretation'}
              </p>
              {pack.synthesis.sourceFacts && (
                <p className="whitespace-pre-wrap text-[11px] text-[var(--text-2)]">
                  {pack.synthesis.sourceFacts}
                </p>
              )}
              {pack.synthesis.interpretation && (
                <p className="border-t border-[var(--line)] pt-1.5 text-[11px] text-[var(--text)]">
                  <strong>Interpretation:</strong> {pack.synthesis.interpretation}
                </p>
              )}
            </section>
          )}

          {/* Claims & Evidence Audit */}
          <section className="space-y-2">
            <p className="font-semibold text-[var(--text)]">
              Claims &amp; Findings ({pack.claims.length})
            </p>
            {pack.claims.length === 0 ? (
              <p className="cairn-sunken p-2.5 text-[11px] text-[var(--text-2)]">
                No claims recorded yet.
              </p>
            ) : (
              pack.claims.map((claim) => (
                <div key={claim.id} className="cairn-sunken p-2.5 space-y-1.5">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <p className="min-w-0 flex-1 text-[11px] font-medium text-[var(--text)]">
                      {claim.statement}
                    </p>
                    <select
                      aria-label="Claim review status"
                      value={claim.status}
                      onChange={(e) =>
                        updateCuratedPackClaimStatus(
                          pack.id,
                          claim.id,
                          e.target.value as ResearchClaimStatus
                        )
                      }
                      className="min-h-[32px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--text)]"
                    >
                      {CLAIM_STATUSES.map((st) => (
                        <option key={st} value={st}>
                          {st.replace(/_/g, ' ')}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="flex flex-wrap items-center gap-1.5 text-[10px] text-[var(--text-3)]">
                    <span>Strength: {claim.evidenceStrength}</span>
                    <span>· Linked refs: {claim.referenceIds.length}</span>
                    {claim.isGenerated && (
                      <span className="rounded border border-amber-500/40 bg-amber-500/10 px-1.5 py-0.5 text-amber-800 dark:text-amber-300">
                        generated
                      </span>
                    )}
                    {claim.referenceIds.length === 0 && (
                      <span className="rounded border border-amber-500/40 bg-amber-500/10 px-1.5 py-0.5 text-amber-800 dark:text-amber-300">
                        insufficient support
                      </span>
                    )}
                  </div>
                </div>
              ))
            )}
          </section>

          {/* Open Questions */}
          <section className="space-y-2">
            <p className="font-semibold text-[var(--text)]">
              Open Questions ({pack.synthesis.openQuestions.length})
            </p>
            {pack.synthesis.openQuestions.map((oq, idx) => (
              <p key={idx} className="cairn-sunken px-2.5 py-1.5 text-[11px] text-[var(--text-2)]">
                ? {oq}
              </p>
            ))}
            <div className="flex gap-1.5">
              <input
                value={newQuestion}
                onChange={(e) => setNewQuestion(e.target.value)}
                placeholder="Add an unresolved or contradictory question..."
                className="min-h-[38px] min-w-0 flex-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]"
              />
              <CairnButton
                onClick={() => {
                  if (!newQuestion.trim()) return;
                  addCuratedPackOpenQuestion(pack.id, newQuestion);
                  setNewQuestion('');
                }}
              >
                Add
              </CairnButton>
            </div>
          </section>

          {/* Sources list with open & remove */}
          <section className="space-y-2">
            <p className="font-semibold text-[var(--text)]">
              Sources &amp; Citations ({pack.references.length})
            </p>
            {pack.references.map((ref) => {
              const res = resourcesById.get(ref.resourceId);
              return (
                <div
                  key={ref.id}
                  className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5"
                >
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-[11px] font-semibold text-[var(--text)]">
                      {res?.title ?? ref.citationText ?? ref.resourceId}
                    </p>
                    <p className="text-[10px] text-[var(--text-3)]">
                      Role: {ref.role}
                      {res?.verificationStatus === 'broken_link' ? ' · broken link' : ''}
                      {res?.publishedDate || ref.publishedDate
                        ? ` · ${res?.publishedDate ?? ref.publishedDate}`
                        : ''}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    {res && onOpenResource && (
                      <button
                        type="button"
                        onClick={() => onOpenResource(res.id)}
                        className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--ember-text)]"
                      >
                        Inspect
                      </button>
                    )}
                    <button
                      type="button"
                      aria-label={`Remove source ${res?.title ?? ref.resourceId}`}
                      onClick={() => removeCuratedResourceFromPack(pack.id, ref.resourceId)}
                      className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-rose-600 dark:text-rose-400"
                    >
                      Remove
                    </button>
                  </div>
                </div>
              );
            })}
            {allActiveResources.some((r) => !memberIds.has(r.id)) && (
              <div className="flex gap-1.5">
                <select
                  aria-label="Select existing resource to add"
                  value={resourceToAdd}
                  onChange={(e) => setResourceToAdd(e.target.value)}
                  className="min-h-[38px] min-w-0 flex-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
                >
                  <option value="">Attach saved resource…</option>
                  {allActiveResources
                    .filter((r) => !memberIds.has(r.id))
                    .map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.title}
                      </option>
                    ))}
                </select>
                <CairnButton
                  onClick={() => {
                    if (!resourceToAdd) return;
                    addCuratedResourceToPack(pack.id, resourceToAdd);
                    setResourceToAdd('');
                  }}
                >
                  Attach
                </CairnButton>
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  );
};
