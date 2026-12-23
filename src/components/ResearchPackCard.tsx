import React, { useState } from 'react';
import {
  AlertTriangle,
  BookOpen,
  Check,
  ChevronDown,
  ChevronUp,
  Copy,
  ExternalLink,
  Layers,
} from 'lucide-react';
import { formatCitation } from '../engines/curatedResourceEngine';
import type { CuratedResourceRecord, ResearchPack } from '../types';

export const ResearchPackCard: React.FC<{
  pack: ResearchPack;
  resourcesById: ReadonlyMap<string, CuratedResourceRecord>;
  onOpenDetail?: (packId: string) => void;
}> = ({ pack, resourcesById, onOpenDetail }) => {
  const [expanded, setExpanded] = useState(false);
  const [citationStyle, setCitationStyle] = useState<'plain' | 'apa_like' | 'bibtex'>('plain');
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const unresolvedClaimsCount = pack.claims.filter(
    (c) => c.status === 'uncertain' || c.referenceIds.length === 0
  ).length;

  const copyText = (id: string, text: string) => {
    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).catch(() => {});
    }
    setCopiedId(id);
    window.setTimeout(() => setCopiedId((prev) => (prev === id ? null : prev)), 1800);
  };

  return (
    <article className="cairn-sunken space-y-2.5 p-3">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-1.5">
            <Layers className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
            <h3 className="text-xs font-semibold text-[var(--text)]">{pack.title}</h3>
            {unresolvedClaimsCount > 0 && (
              <span className="inline-flex items-center gap-1 rounded border border-amber-500/40 bg-amber-500/10 px-1.5 py-0.5 text-[10px] font-semibold text-amber-700 dark:text-amber-300">
                <AlertTriangle className="h-3 w-3" />
                {unresolvedClaimsCount} claim(s) need review
              </span>
            )}
          </div>
          {pack.researchQuestion && (
            <p className="mt-1 text-[11px] text-[var(--text-2)]">{pack.researchQuestion}</p>
          )}
          <p className="font-mono-num mt-1 text-[10px] text-[var(--text-3)]">
            {pack.references.length} source{pack.references.length === 1 ? '' : 's'} ·{' '}
            {pack.claims.length} claim{pack.claims.length === 1 ? '' : 's'}
            {pack.date ? ` · ${pack.date}` : ''}
          </p>
        </div>

        <div className="flex shrink-0 items-center gap-1.5">
          {onOpenDetail && (
            <button
              type="button"
              onClick={() => onOpenDetail(pack.id)}
              className="flex min-h-[36px] shrink-0 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--ember)] bg-[var(--ember-soft)] px-2.5 text-[11px] font-semibold text-[var(--ember-text)]"
            >
              Audit pack
            </button>
          )}
          <button
            type="button"
            onClick={() => setExpanded((v) => !v)}
            aria-expanded={expanded}
            className="flex min-h-[36px] shrink-0 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)] hover:border-[var(--ember)]"
          >
            {expanded ? 'Hide details' : 'Preview'}
            {expanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
          </button>
        </div>
      </div>

      {expanded && (
        <div className="space-y-3 border-t border-[var(--line)] pt-2.5 text-xs">
          {(pack.scope || pack.intendedOutcome) && (
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {pack.scope && (
                <div className="rounded border border-[var(--line)] bg-[var(--surface)] p-2">
                  <p className="text-[10px] font-semibold uppercase text-[var(--text-3)]">Scope</p>
                  <p className="mt-0.5 text-[11px] text-[var(--text-2)]">{pack.scope}</p>
                </div>
              )}
              {pack.intendedOutcome && (
                <div className="rounded border border-[var(--line)] bg-[var(--surface)] p-2">
                  <p className="text-[10px] font-semibold uppercase text-[var(--text-3)]">Intended Outcome</p>
                  <p className="mt-0.5 text-[11px] text-[var(--text-2)]">{pack.intendedOutcome}</p>
                </div>
              )}
            </div>
          )}

          {pack.claims.length > 0 && (
            <div className="space-y-1.5">
              <p className="text-[11px] font-semibold text-[var(--text)]">
                Claims &amp; Evidence Links ({pack.claims.length})
              </p>
              <div className="space-y-1.5">
                {pack.claims.map((claim) => (
                  <div
                    key={claim.id}
                    className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 space-y-1"
                  >
                    <p className="text-[11px] font-medium text-[var(--text)]">{claim.statement}</p>
                    <div className="flex flex-wrap items-center gap-1.5 text-[10px]">
                      <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-1.5 py-0.5 font-semibold text-[var(--text-2)]">
                        Evidence: {claim.evidenceStrength}
                      </span>
                      <span className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-1.5 py-0.5 font-semibold text-[var(--text-2)]">
                        Status: {claim.status}
                      </span>
                      <span className="text-[var(--text-3)]">
                        Linked refs: {claim.referenceIds.length}
                      </span>
                    </div>
                    {claim.confidenceNote && (
                      <p className="text-[10px] text-amber-700 dark:text-amber-300">
                        {claim.confidenceNote}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {pack.references.length > 0 && (
            <div className="space-y-1.5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-[11px] font-semibold text-[var(--text)]">
                  Citations &amp; Sources ({pack.references.length})
                </p>
                <div className="flex flex-wrap gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface)] p-0.5 border border-[var(--line)]">
                  {(
                    [
                      { id: 'plain', label: 'Plain' },
                      { id: 'apa_like', label: 'APA' },
                      { id: 'bibtex', label: 'BibTeX' },
                    ] as const
                  ).map((st) => (
                    <button
                      key={st.id}
                      type="button"
                      onClick={() => setCitationStyle(st.id)}
                      className={`min-h-[28px] rounded px-2 text-[10px] font-semibold ${
                        citationStyle === st.id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'text-[var(--text-2)]'
                      }`}
                    >
                      {st.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="space-y-1.5">
                {pack.references.map((ref) => {
                  const res = resourcesById.get(ref.resourceId);
                  const formatted = formatCitation(
                    res ?? {
                      id: ref.resourceId,
                      title: ref.citationText || ref.url || ref.resourceId,
                      author: ref.author ?? null,
                      publisher: ref.publisher ?? null,
                      publishedDate: ref.publishedDate ?? null,
                      canonicalUrl: ref.url ?? null,
                      sourceUrl: ref.url ?? null,
                      identifiers: {},
                    },
                    citationStyle
                  );
                  return (
                    <div
                      key={ref.id}
                      className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 space-y-1"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <p className="text-[11px] font-semibold text-[var(--text)]">
                            {res?.title ?? ref.citationText ?? ref.resourceId}
                          </p>
                          <p className="text-[10px] text-[var(--text-3)]">
                            Role: {ref.role}
                            {ref.sourceType ? ` · ${ref.sourceType.replace(/_/g, ' ')}` : ''}
                          </p>
                        </div>
                        <div className="flex shrink-0 items-center gap-1">
                          <button
                            type="button"
                            onClick={() => copyText(ref.id, formatted)}
                            aria-label={`Copy citation for ${res?.title ?? ref.resourceId}`}
                            className="flex min-h-[32px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[10px] font-semibold text-[var(--text)]"
                          >
                            {copiedId === ref.id ? (
                              <>
                                <Check className="h-3 w-3 text-emerald-600" />
                                Copied
                              </>
                            ) : (
                              <>
                                <Copy className="h-3 w-3" />
                                Copy
                              </>
                            )}
                          </button>
                          {(res?.canonicalUrl || ref.url) && (
                            <a
                              href={(res?.canonicalUrl || ref.url)!}
                              target="_blank"
                              rel="noopener noreferrer"
                              aria-label="Open external source URL"
                              className="flex min-h-[32px] items-center justify-center rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[var(--ember-text)]"
                            >
                              <ExternalLink className="h-3 w-3" />
                            </a>
                          )}
                        </div>
                      </div>
                      <pre className="whitespace-pre-wrap break-all rounded bg-[var(--surface-sunken)] p-1.5 font-mono-num text-[10px] text-[var(--text-2)]">
                        {formatted}
                      </pre>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {pack.synthesis.sourceFacts && (
            <div className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 space-y-1">
              <div className="flex items-center justify-between">
                <span className="inline-flex items-center gap-1 text-[10px] font-semibold uppercase text-[var(--text-3)]">
                  <BookOpen className="h-3 w-3" />
                  Imported Source Notes
                </span>
                <span className="text-[10px] text-[var(--text-3)]">
                  {pack.synthesis.isGenerated ? 'AI-generated summary' : 'User / Imported source text'}
                </span>
              </div>
              <p className="max-h-40 overflow-y-auto whitespace-pre-wrap text-[11px] text-[var(--text-2)]">
                {pack.synthesis.sourceFacts}
              </p>
            </div>
          )}
        </div>
      )}
    </article>
  );
};
