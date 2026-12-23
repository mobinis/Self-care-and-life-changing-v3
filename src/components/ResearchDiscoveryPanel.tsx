import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ChevronDown,
  ChevronUp,
  ExternalLink,
  Filter,
  Layers,
  RotateCcw,
} from 'lucide-react';
import { KNOWN_RESOURCE_KINDS, projectExistingLibraryResources } from '../engines/curatedResourceEngine';
import {
  buildPackAuditSummary,
  buildResourceIntegritySummary,
  computeTopicGroups,
  countActiveResearchFilters,
  createEmptyResearchFilters,
  filterCuratedResources,
  filterResearchPacks,
  getResourceContextualActions,
  getResourceDomainLabel,
  getResourcesForTab,
  type ResearchDiscoveryFilters,
  type ResearchDiscoveryTab,
} from '../engines/researchDiscoveryEngine';
import { WHOLE_LIFE_DOMAINS } from '../engines/wholeLifeCatalog';
import { useAppStore } from '../store/AppStore';
import type { ResearchSourceRole, ResourceStudyStatus } from '../types';
import { CairnButton, CairnSearchField } from './DesignPrimitives';

const TABS: Array<{ id: ResearchDiscoveryTab; label: string }> = [
  { id: 'continue', label: 'Continue' },
  { id: 'recent', label: 'Recent' },
  { id: 'packs', label: 'Packs' },
  { id: 'topics', label: 'Topics' },
  { id: 'saved_for_later', label: 'Saved' },
  { id: 'review_queue', label: 'Review' },
];

const STUDY_STATUSES: ResourceStudyStatus[] = ['queued', 'reading', 'paused', 'completed', 'archived'];
const SOURCE_ROLES: ResearchSourceRole[] = ['primary', 'secondary', 'review', 'opinion', 'documentation', 'data'];

export const ResearchDiscoveryPanel: React.FC<{
  onOpenResourceDetail?: (resourceId: string) => void;
  onOpenPackDetail?: (packId: string) => void;
  onOpenResourceCapture?: () => void;
}> = ({ onOpenResourceDetail, onOpenPackDetail, onOpenResourceCapture }) => {
  const { state } = useAppStore();
  const [tab, setTab] = useState<ResearchDiscoveryTab>('recent');
  const [filters, setFilters] = useState<ResearchDiscoveryFilters>(() => createEmptyResearchFilters());
  const [filtersOpen, setFiltersOpen] = useState(false);

  const allProjectedResources = useMemo(
    () => projectExistingLibraryResources(state),
    [state]
  );
  const resourcesById = useMemo(
    () => new Map(allProjectedResources.map((r) => [r.id, r])),
    [allProjectedResources]
  );
  const curatedResources = useMemo(
    () => state.curatedLibrary?.resources ?? [],
    [state.curatedLibrary?.resources]
  );
  const packs = useMemo(
    () => (state.curatedLibrary?.researchPacks ?? []).filter((p) => !p.archived),
    [state.curatedLibrary?.researchPacks]
  );

  const reviewCount = useMemo(
    () => curatedResources.filter((r) => !r.archived && r.classification?.status === 'needs_review').length,
    [curatedResources]
  );
  const activeFilterCount = countActiveResearchFilters(filters);

  // Privacy boundary: Learn discovery explicitly excludes private userNotes from search indexing and card previews.
  const filteredResources = useMemo(
    () =>
      filterCuratedResources(curatedResources, packs, filters, {
        includeArchived: false,
        includePrivateNotes: false,
      }),
    [curatedResources, packs, filters]
  );

  const tabResources = useMemo(
    () => getResourcesForTab(filteredResources, tab),
    [filteredResources, tab]
  );

  const filteredPacks = useMemo(
    () => filterResearchPacks(packs, filters, resourcesById),
    [packs, filters, resourcesById]
  );

  const topicGroups = useMemo(
    () => computeTopicGroups(filteredResources),
    [filteredResources]
  );

  if (curatedResources.length === 0 && packs.length === 0) {
    return (
      <section className="cairn-card flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <h2 className="text-sm font-semibold text-[var(--text)]">
            Research Packs &amp; Saved Sources
          </h2>
          <p className="text-xs text-[var(--text-2)]">
            Capture articles, papers, PDFs, videos, or Markdown research packs to browse them across Learn, Vault, and Search from one canonical store.
          </p>
        </div>
        {onOpenResourceCapture && (
          <CairnButton onClick={onOpenResourceCapture}>
            Add / Import Resource
          </CairnButton>
        )}
      </section>
    );
  }

  return (
    <section className="cairn-card space-y-3" aria-label="Research and Resources discovery">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0">
          <h2 className="text-sm font-semibold text-[var(--text)]">
            Research &amp; Resources ({curatedResources.filter((r) => !r.archived).length} saved · {packs.length} packs)
          </h2>
          <p className="text-[11px] text-[var(--text-2)]">
            Canonical records shared with Vault. Private user notes stay hidden here until intentionally revealed in detail view.
          </p>
        </div>
      </div>

      {/* Compact discovery tabs */}
      <div
        role="tablist"
        aria-label="Research discovery views"
        className="flex flex-wrap gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1"
      >
        {TABS.map((t) => {
          const active = tab === t.id;
          const label = t.id === 'review_queue' && reviewCount > 0 ? `${t.label} (${reviewCount})` : t.label;
          return (
            <button
              key={t.id}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => setTab(t.id)}
              className={`min-h-[36px] shrink-0 whitespace-nowrap rounded-[calc(var(--radius-ctrl)-3px)] px-2.5 text-xs font-semibold transition-colors ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {label}
            </button>
          );
        })}
      </div>

      {/* Search + compact collapsible Filters toggle */}
      <div className="flex flex-wrap items-center gap-2">
        <CairnSearchField
          value={filters.query}
          onChange={(query) => setFilters((prev) => ({ ...prev, query }))}
          placeholder="Search resources & claims…"
          ariaLabel="Search research resources"
          className="min-w-0 flex-1"
        />
        <button
          type="button"
          onClick={() => setFiltersOpen((v) => !v)}
          aria-expanded={filtersOpen}
          className={`inline-flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
            filtersOpen || activeFilterCount > 0
              ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
              : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
          }`}
        >
          <Filter className="h-3.5 w-3.5" />
          <span>Filters{activeFilterCount > 0 ? ` (${activeFilterCount})` : ''}</span>
          {filtersOpen ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
        </button>
        {activeFilterCount > 0 && (
          <button
            type="button"
            onClick={() => setFilters(createEmptyResearchFilters(filters.query))}
            className="inline-flex min-h-[40px] shrink-0 items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold text-[var(--text-2)]"
          >
            <RotateCcw className="h-3 w-3" />
            Reset
          </button>
        )}
      </div>

      {filtersOpen && (
        <div className="cairn-sunken grid grid-cols-1 gap-2 p-2.5 text-xs sm:grid-cols-2 lg:grid-cols-3">
          <select
            aria-label="Filter by resource type"
            value={filters.kind ?? ''}
            onChange={(e) => setFilters((prev) => ({ ...prev, kind: e.target.value || null }))}
            className="min-h-[38px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
          >
            <option value="">All types</option>
            {KNOWN_RESOURCE_KINDS.map((k) => (
              <option key={k} value={k}>
                {k.replace(/_/g, ' ')}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by domain or topic"
            value={filters.domainId ?? ''}
            onChange={(e) => setFilters((prev) => ({ ...prev, domainId: e.target.value || null }))}
            className="min-h-[38px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
          >
            <option value="">All domains</option>
            {WHOLE_LIFE_DOMAINS.map((d) => (
              <option key={d.id} value={d.id}>
                {d.shortTitle}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by research pack"
            value={filters.packId ?? ''}
            onChange={(e) => setFilters((prev) => ({ ...prev, packId: e.target.value || null }))}
            className="min-h-[38px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
          >
            <option value="">All packs</option>
            {packs.map((p) => (
              <option key={p.id} value={p.id}>
                {p.title}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by study status"
            value={filters.status ?? ''}
            onChange={(e) =>
              setFilters((prev) => ({
                ...prev,
                status: (e.target.value || null) as ResourceStudyStatus | null,
              }))
            }
            className="min-h-[38px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
          >
            <option value="">All statuses</option>
            {STUDY_STATUSES.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by source role"
            value={filters.sourceRole ?? ''}
            onChange={(e) =>
              setFilters((prev) => ({
                ...prev,
                sourceRole: (e.target.value || null) as ResearchSourceRole | null,
              }))
            }
            className="min-h-[38px] rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-xs text-[var(--text)]"
          >
            <option value="">All source roles</option>
            {SOURCE_ROLES.map((sr) => (
              <option key={sr} value={sr}>
                {sr}
              </option>
            ))}
          </select>

          <label className="flex min-h-[38px] cursor-pointer items-center gap-2 rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs text-[var(--text)]">
            <input
              type="checkbox"
              checked={Boolean(filters.onlyBrokenLinks)}
              onChange={(e) =>
                setFilters((prev) => ({ ...prev, onlyBrokenLinks: e.target.checked }))
              }
            />
            Broken / inaccessible links only
          </label>
        </div>
      )}

      {/* PACKS TAB */}
      {tab === 'packs' && (
        filteredPacks.length === 0 ? (
          <p className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
            No research packs match the current search or filters.
          </p>
        ) : (
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            {filteredPacks.map((pack) => {
              const audit = buildPackAuditSummary(pack, resourcesById);
              return (
                <article
                  key={pack.id}
                  className="cairn-sunken flex flex-col justify-between gap-2.5 p-3 text-xs"
                >
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <Layers className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                      <h3 className="font-semibold text-[var(--text)]">{pack.title}</h3>
                    </div>
                    {pack.researchQuestion && (
                      <p className="line-clamp-2 text-[11px] text-[var(--text-2)]">
                        {pack.researchQuestion}
                      </p>
                    )}
                    <div className="flex flex-wrap gap-1.5 pt-0.5 text-[10px] text-[var(--text-3)]">
                      <span className="font-mono-num">{pack.references.length} sources</span>
                      <span>·</span>
                      <span className="font-mono-num">{audit.totalClaims} claims</span>
                      {audit.contradictoryCount > 0 && (
                        <span className="font-semibold text-rose-600 dark:text-rose-400">
                          · {audit.contradictoryCount} contradictory
                        </span>
                      )}
                      {(audit.uncertainCount > 0 || audit.unsupportedClaimsCount > 0) && (
                        <span className="font-semibold text-amber-700 dark:text-amber-300">
                          · {audit.uncertainCount + audit.unsupportedClaimsCount} need review
                        </span>
                      )}
                      {audit.brokenSourceCount > 0 && (
                        <span className="font-semibold text-rose-600 dark:text-rose-400">
                          · {audit.brokenSourceCount} broken
                        </span>
                      )}
                    </div>
                  </div>
                  <div className="flex justify-end">
                    <button
                      type="button"
                      onClick={() => onOpenPackDetail?.(pack.id)}
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-[11px] font-semibold text-[var(--ember-text)] hover:border-[var(--ember)]"
                    >
                      Inspect Pack
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        )
      )}

      {/* TOPICS & DOMAINS TAB (references canonical IDs, zero duplicates) */}
      {tab === 'topics' && (
        topicGroups.length === 0 ? (
          <p className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
            No resources match the current search or filters.
          </p>
        ) : (
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            {topicGroups.map((group) => (
              <div key={group.domainId} className="cairn-sunken space-y-1.5 p-3 text-xs">
                <div className="flex items-center justify-between gap-2">
                  <p className="font-semibold text-[var(--text)]">{group.label}</p>
                  <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                    {group.resourceIds.length}
                  </span>
                </div>
                <div className="space-y-1">
                  {group.resourceIds.slice(0, 5).map((rid) => {
                    const res = resourcesById.get(rid);
                    if (!res) return null;
                    return (
                      <button
                        key={rid}
                        type="button"
                        onClick={() => onOpenResourceDetail?.(rid)}
                        className="flex min-h-[34px] w-full items-center justify-between gap-2 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-left text-[11px] text-[var(--text)] hover:border-[var(--ember)]"
                      >
                        <span className="truncate">{res.title}</span>
                        <span className="shrink-0 text-[10px] text-[var(--text-3)]">
                          {res.kind.replace(/_/g, ' ')}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        )
      )}

      {/* RESOURCE LIST TABS: Continue / Recent / Saved / Review */}
      {tab !== 'packs' && tab !== 'topics' && (
        tabResources.length === 0 ? (
          <p className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
            {tab === 'review_queue'
              ? 'Classification review queue is clear.'
              : tab === 'continue'
                ? 'Nothing currently in reading status. Open any resource and set its status to reading to resume it here.'
                : 'No resources match this view and filter selection.'}
          </p>
        ) : (
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            {tabResources.slice(0, 12).map((res) => {
              const integrity = buildResourceIntegritySummary(res, packs);
              const domainLabel = getResourceDomainLabel(res.domainId);
              const primaryAction = getResourceContextualActions(res)[0];
              const safeUrl = res.canonicalUrl ?? res.sourceUrl ?? null;

              return (
                <article
                  key={res.id}
                  className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-xs"
                >
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-1.5 text-[10px]">
                      <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 font-semibold text-[var(--ember-text)]">
                        {res.kind.replace(/_/g, ' ')}
                      </span>
                      {domainLabel && (
                        <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[var(--text-2)]">
                          {domainLabel}
                        </span>
                      )}
                      {integrity.isBrokenLink && (
                        <span className="inline-flex items-center gap-1 rounded border border-rose-500/40 bg-rose-500/10 px-1.5 py-0.5 font-semibold text-rose-600 dark:text-rose-400">
                          <AlertTriangle className="h-3 w-3" />
                          broken
                        </span>
                      )}
                      {res.classification?.status === 'needs_review' && (
                        <span className="rounded border border-amber-500/40 bg-amber-500/10 px-1.5 py-0.5 font-semibold text-amber-800 dark:text-amber-300">
                          review
                        </span>
                      )}
                    </div>
                    <h3 className="font-semibold leading-snug text-[var(--text)]">{res.title}</h3>
                    {(res.author || res.publisher || integrity.publishedDate) && (
                      <p className="text-[11px] text-[var(--text-2)]">
                        {[res.author, res.publisher, integrity.publishedDate].filter(Boolean).join(' · ')}
                      </p>
                    )}
                    {integrity.missingMetadata.length > 0 && (
                      <p className="text-[10px] text-amber-800 dark:text-amber-300">
                        Missing: {integrity.missingMetadata.join(', ')}
                      </p>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[var(--line)] pt-2">
                    <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                      {integrity.memberPackIds.length > 0
                        ? `${integrity.memberPackIds.length} pack(s)`
                        : res.status}
                    </span>
                    <div className="flex items-center gap-1.5">
                      {safeUrl && (
                        <a
                          href={safeUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          aria-label={`Open original source for ${res.title}`}
                          className="flex min-h-[34px] items-center justify-center rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[var(--text-2)] hover:border-[var(--ember)]"
                        >
                          <ExternalLink className="h-3.5 w-3.5" />
                        </a>
                      )}
                      <button
                        type="button"
                        onClick={() => onOpenResourceDetail?.(res.id)}
                        className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--ember-text)] hover:border-[var(--ember)]"
                      >
                        {primaryAction?.label ?? 'Inspect'}
                      </button>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )
      )}
    </section>
  );
};
