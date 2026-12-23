import React, { useMemo, useState } from 'react';
import {
  Archive,
  BookMarked,
  BookOpen,
  Check,
  Compass,
  FolderKanban,
  GitBranch,
  Lightbulb,
  Link2Off,
  Plus,
  RefreshCw,
  RotateCcw,
  Trash2,
  X,
} from 'lucide-react';
import { CairnButton, CairnSearchField } from '../components/DesignPrimitives';
import { ResearchPackCard } from '../components/ResearchPackCard';
import { projectExistingLibraryResources } from '../engines/curatedResourceEngine';
import {
  createEmptyResearchFilters,
  filterCuratedResources,
} from '../engines/researchDiscoveryEngine';
import { WHOLE_LIFE_DOMAINS } from '../engines/wholeLifeCatalog';
import { sanitizeClxLibraryState } from '../engines/clxLearningEngine';
import { useAppStore } from '../store/AppStore';
import type {
  GrowthHubId,
  SanctuaryRouteId,
  TimeBlockingModeId,
  VaultSectionId,
} from '../types';
import { GrowthView } from './GrowthView';
import { ReflectView } from './InsightsReflectSettings';

const VAULT_SECTIONS: Array<{
  id: VaultSectionId;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'journal', label: 'Journal & Reflect', shortLabel: 'Journal', icon: BookMarked },
  { id: 'knowledge', label: 'Things Learned', shortLabel: 'Learned', icon: Lightbulb },
  { id: 'resources', label: 'Saved Resources', shortLabel: 'Resources', icon: FolderKanban },
  { id: 'records', label: 'Life Records', shortLabel: 'Records', icon: Archive },
  { id: 'mindmap', label: 'Mind Map', shortLabel: 'Mind Map', icon: GitBranch },
];

export const VaultView: React.FC<{
  section: VaultSectionId;
  onChangeSection: (s: VaultSectionId) => void;
  onChangeGrowthHub: (h: GrowthHubId) => void;
  onNavigate: (
    route: SanctuaryRouteId,
    hub?: GrowthHubId,
    tbMode?: TimeBlockingModeId
  ) => void;
  onOpenBreathPacer: () => void;
  onOpenResourceCapture?: () => void;
  onOpenResourceDetail?: (resourceId: string) => void;
  onOpenPackDetail?: (packId: string) => void;
}> = ({
  section,
  onChangeSection,
  onChangeGrowthHub,
  onNavigate,
  onOpenBreathPacer,
  onOpenResourceCapture,
  onOpenResourceDetail,
  onOpenPackDetail,
}) => {
  const {
    state,
    archiveCuratedResource,
    softDeleteCuratedResource,
    restoreDeletedCuratedResource,
    acceptCuratedClassification,
    rejectCuratedClassification,
    unlinkCuratedEntity,
    markCuratedSourceStatus,
    reclassifyPendingCuratedResources,
  } = useAppStore();
  const [resourceQuery, setResourceQuery] = useState('');
  const [showArchivedResources, setShowArchivedResources] = useState(false);
  const [showReviewQueueOnly, setShowReviewQueueOnly] = useState(false);
  const [expandedWhyId, setExpandedWhyId] = useState<string | null>(null);
  const [storageInfoExpanded, setStorageInfoExpanded] = useState(false);

  const activeJournals = useMemo(
    () => state.jr.filter((j) => (j.folder ?? 'active') === 'active'),
    [state.jr]
  );
  const clxPackages = useMemo(
    () => Object.values(sanitizeClxLibraryState(state.clxLibrary).packages),
    [state.clxLibrary]
  );

  const bookNotes = useMemo(
    () =>
      state.bookResources.flatMap((bk) => {
        const items: Array<{ source: string; text: string }> = [];
        for (const q of bk.quotes ?? []) items.push({ source: bk.title, text: q });
        if (bk.userNotes?.trim()) items.push({ source: `${bk.title} (note)`, text: bk.userNotes });
        return items;
      }),
    [state.bookResources]
  );

  const filteredBooks = useMemo(() => {
    const q = resourceQuery.trim().toLowerCase();
    if (!q) return state.bookResources;
    return state.bookResources.filter(
      (b) =>
        b.title.toLowerCase().includes(q) ||
        b.author.toLowerCase().includes(q) ||
        b.keyTakeaway.toLowerCase().includes(q)
    );
  }, [resourceQuery, state.bookResources]);

  const filteredVideos = useMemo(() => {
    const q = resourceQuery.trim().toLowerCase();
    if (!q) return state.videoResources;
    return state.videoResources.filter(
      (v) =>
        v.title.toLowerCase().includes(q) ||
        v.instructor.toLowerCase().includes(q) ||
        v.platform.toLowerCase().includes(q)
    );
  }, [resourceQuery, state.videoResources]);

  const filteredClx = useMemo(() => {
    const q = resourceQuery.trim().toLowerCase();
    if (!q) return clxPackages;
    return clxPackages.filter(
      (p) =>
        p.manifest.title.toLowerCase().includes(q) ||
        p.manifest.subtitle.toLowerCase().includes(q)
    );
  }, [resourceQuery, clxPackages]);

  return (
    <div className="space-y-4">
      {/* Vault Workspace Header & Storage Disclosure */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="min-w-0">
            <h1 className="font-display text-lg font-semibold tracking-tight text-[var(--text)]">
              Vault Workspace
            </h1>
            <p className="mt-0.5 text-xs text-[var(--text-2)]">
              Reflections, retrieved knowledge, saved reading &amp; courses, life records, and Mind Map.
            </p>
          </div>
          <div className="font-mono-num flex w-full min-w-0 flex-wrap items-center gap-2 text-[11px] text-[var(--text-2)] sm:w-auto sm:shrink-0">
            <span>
              {activeJournals.length} {activeJournals.length === 1 ? 'entry' : 'entries'}
            </span>
            <span>·</span>
            <span>
              {state.learnedItems.length} {state.learnedItems.length === 1 ? 'card' : 'cards'}
            </span>
            <span>·</span>
            <span>
              {(() => {
                const curatedCount = (state.curatedLibrary?.resources ?? []).filter((r) => !r.archived).length;
                const total = state.bookResources.length + state.videoResources.length + clxPackages.length + curatedCount;
                return `${total} ${total === 1 ? 'resource' : 'resources'}`;
              })()}
            </span>
            {onOpenResourceCapture && (
              <button
                type="button"
                onClick={onOpenResourceCapture}
                className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-xs font-semibold text-[var(--on-ember)]"
              >
                <Plus className="h-3.5 w-3.5" />
                Add / Import Resource
              </button>
            )}
          </div>
        </div>

        {/* Honest Browser Persistence vs Native Keystore Notice (compact inline disclosure) */}
        <div className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-[11px] text-[var(--text-2)]">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span>
              <strong className="font-semibold text-[var(--text)]">Browser Storage Mode</strong> ·{' '}
              Saves in browser <code>localStorage</code>; Android Keystore &amp; biometrics remain native-only.
            </span>
            <button
              type="button"
              onClick={() => setStorageInfoExpanded((v) => !v)}
              aria-expanded={storageInfoExpanded}
              className="font-semibold text-[var(--ember-text)] underline-offset-2 hover:underline"
            >
              {storageInfoExpanded ? 'Hide details' : 'Details'}
            </button>
          </div>
          {storageInfoExpanded && (
            <p className="mt-1.5 border-t border-[var(--line)] pt-1.5 text-[11px] text-[var(--text-2)]">
              Web Vault writes to <code>cairn_unified_state_v28</code> without Android Keystore AES-256-GCM encryption or biometric gating. Android&apos;s standalone Fieldbook and Life Atlas databases remain native-only.
            </p>
          )}
        </div>

        {/* 5 Vault Area Tabs */}
        <div
          role="tablist"
          aria-label="Vault sections"
          className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-5"
        >
          {VAULT_SECTIONS.map((item) => {
            const Icon = item.icon;
            const active = section === item.id;
            return (
              <button
                key={item.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onChangeSection(item.id)}
                className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold transition-colors last:col-span-2 sm:last:col-span-1 ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <Icon className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate sm:hidden lg:inline">{item.label}</span>
                <span className="hidden truncate sm:inline lg:hidden">{item.shortLabel}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* SECTION A: JOURNAL & REFLECTIONS */}
      {section === 'journal' && (
        <ReflectView onNavigate={(r) => onNavigate(r)} onOpenBreathPacer={onOpenBreathPacer} />
      )}

      {/* SECTION B: NOTES & THINGS LEARNED */}
      {section === 'knowledge' && (
        <div className="space-y-4">
          <GrowthView
            hub="things_learned"
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
          />

          <section className="cairn-card space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <BookOpen className="h-4 w-4 text-[var(--ember-text)]" />
                <h2 className="text-sm font-semibold text-[var(--text)]">
                  Saved Book Quotes &amp; Reading Notes ({bookNotes.length})
                </h2>
              </div>
              <button
                type="button"
                onClick={() => onNavigate('learn', 'library')}
                className="text-xs font-semibold text-[var(--ember-text)]"
              >
                Add in Library →
              </button>
            </div>
            {bookNotes.length === 0 ? (
              <p className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
                Quotes and personal notes added to books in Learn appear here automatically. Android&apos;s quick Fieldbook scratchpad overlay is not present on Web.
              </p>
            ) : (
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {bookNotes.map((bn, idx) => (
                  <div key={`${bn.source}-${idx}`} className="cairn-sunken p-3 text-xs">
                    <p className="text-[var(--text)]">&ldquo;{bn.text}&rdquo;</p>
                    <p className="mt-1 text-[11px] text-[var(--text-3)]">— {bn.source}</p>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      )}

      {/* SECTION C: SAVED RESOURCES (SHARED CANONICAL INVENTORY) */}
      {section === 'resources' && (
        <section className="cairn-card space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Saved Resource Index
              </h2>
              <p className="text-[11px] text-[var(--text-2)]">
                Unified view across books, video courses, and .clx packages stored in AppState
              </p>
            </div>
            <CairnSearchField
              value={resourceQuery}
              onChange={setResourceQuery}
              placeholder="Filter books, courses & .clx…"
              ariaLabel="Filter saved resources"
              className="w-full sm:w-64"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
            <div className="cairn-sunken space-y-2 p-3">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold text-[var(--text)]">
                  Books ({filteredBooks.length})
                </p>
                <button
                  type="button"
                  onClick={() => onNavigate('learn', 'library')}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  Open →
                </button>
              </div>
              {filteredBooks.map((bk) => (
                <div key={bk.id} className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-xs">
                  <p className="font-semibold text-[var(--text)]">{bk.title}</p>
                  <p className="text-[11px] text-[var(--text-2)]">
                    {bk.author} · {bk.currentPage}/{bk.totalPages}p
                  </p>
                </div>
              ))}
            </div>

            <div className="cairn-sunken space-y-2 p-3">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold text-[var(--text)]">
                  Video Courses ({filteredVideos.length})
                </p>
                <button
                  type="button"
                  onClick={() => onNavigate('learn', 'library')}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  Open →
                </button>
              </div>
              {filteredVideos.map((v) => (
                <div key={v.id} className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-xs">
                  <p className="font-semibold text-[var(--text)]">{v.title}</p>
                  <p className="text-[11px] text-[var(--text-2)]">
                    {v.instructor} · {v.platform}
                  </p>
                </div>
              ))}
            </div>

            <div className="cairn-sunken space-y-2 p-3">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold text-[var(--text)]">
                  .clx Study Packs ({filteredClx.length})
                </p>
                <button
                  type="button"
                  onClick={() => onNavigate('learn', 'library')}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  Open →
                </button>
              </div>
              {filteredClx.map((pkg) => (
                <div
                  key={pkg.manifest.packageId}
                  className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-xs"
                >
                  <p className="font-semibold text-[var(--text)]">{pkg.manifest.title}</p>
                  <p className="text-[11px] text-[var(--text-2)]">
                    v{pkg.manifest.contentVersion} · {pkg.modules.length} module(s)
                  </p>
                </div>
              ))}
            </div>
          </div>

          {(() => {
            const q = resourceQuery.trim().toLowerCase();
            const curatedAll = state.curatedLibrary?.resources ?? [];
            const allPacks = state.curatedLibrary?.researchPacks ?? [];
            const reviewQueueCount = curatedAll.filter(
              (r) => !r.archived && r.classification?.status === 'needs_review'
            ).length;
            // Vault explicitly permits searching private userNotes while Learn summaries keep them isolated.
            const curatedVisible = filterCuratedResources(
              curatedAll,
              allPacks,
              createEmptyResearchFilters(resourceQuery),
              { includeArchived: showArchivedResources, includePrivateNotes: true }
            ).filter((r) => !showReviewQueueOnly || r.classification?.status === 'needs_review');
            const packs = allPacks.filter((p) => {
              if (p.archived) return false;
              if (!q) return true;
              return (
                p.title.toLowerCase().includes(q) ||
                p.researchQuestion.toLowerCase().includes(q) ||
                p.claims.some((c) => c.statement.toLowerCase().includes(q))
              );
            });
            const deletedArchive = state.curatedLibrary?.deletedArchive ?? [];
            const resourcesById = new Map(
              projectExistingLibraryResources(state).map((r) => [r.id, r])
            );

            return (
              <div className="space-y-3 border-t border-[var(--line)] pt-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="text-xs font-semibold text-[var(--text)]">
                      Captured URLs, Files &amp; Research Packs ({curatedVisible.length} resources · {packs.length} packs)
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Universal library records shared across Learn and Vault. Review suggested classifications before confirming.
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setShowReviewQueueOnly((v) => !v)}
                      className={`min-h-[44px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
                        showReviewQueueOnly
                          ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                      }`}
                    >
                      Review Queue ({reviewQueueCount})
                    </button>
                    {curatedAll.length > 0 && (
                      <button
                        type="button"
                        onClick={reclassifyPendingCuratedResources}
                        className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text-2)]"
                      >
                        <RefreshCw className="h-3.5 w-3.5" />
                        Reclassify Pending
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => setShowArchivedResources((v) => !v)}
                      className="min-h-[44px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text-2)]"
                    >
                      {showArchivedResources ? 'Hide Archived' : 'Show Archived'}
                    </button>
                  </div>
                </div>

                {packs.length > 0 && (
                  <div className="space-y-2">
                    <p className="text-[11px] font-semibold text-[var(--text-2)]">
                      Research Packs ({packs.length})
                    </p>
                    <div className="grid grid-cols-1 gap-2">
                      {packs.map((pack) => (
                        <ResearchPackCard
                          key={pack.id}
                          pack={pack}
                          resourcesById={resourcesById}
                          onOpenDetail={onOpenPackDetail}
                        />
                      ))}
                    </div>
                  </div>
                )}

                {curatedVisible.length === 0 ? (
                  <p className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
                    {showReviewQueueOnly
                      ? 'No items currently waiting in the classification review queue.'
                      : 'No captured URLs, files, or external resources yet. Use Add / Import Resource above to capture links, PDFs, or research packs.'}
                  </p>
                ) : (
                  <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                    {curatedVisible.map((res) => {
                      const cls = res.classification;
                      const isWhyOpen = expandedWhyId === res.id;
                      const primaryDomainTitle = res.domainId
                        ? WHOLE_LIFE_DOMAINS.find((d) => d.id === res.domainId)?.shortTitle ?? res.domainId
                        : null;
                      const clsLabel = cls
                        ? cls.status === 'auto_applied'
                          ? `Auto ${Math.round(cls.confidence * 100)}%`
                          : cls.status === 'needs_review'
                            ? `Review ${Math.round(cls.confidence * 100)}%`
                            : cls.status === 'confirmed'
                              ? 'Confirmed'
                              : cls.status === 'rejected'
                                ? 'Dismissed'
                                : 'Unclassified'
                        : null;
                      return (
                        <div key={res.id} className="cairn-sunken flex flex-col justify-between gap-2 p-2.5 text-xs">
                          <div className="space-y-1.5">
                            <div className="flex flex-wrap items-center gap-1.5">
                              <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[10px] font-semibold text-[var(--ember-text)]">
                                {res.kind.replace(/_/g, ' ')}
                              </span>
                              {primaryDomainTitle && (
                                <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[10px] font-semibold text-[var(--text)]">
                                  {primaryDomainTitle}
                                </span>
                              )}
                              {clsLabel && (
                                <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 font-mono-num text-[10px] text-[var(--text-2)]">
                                  {clsLabel}
                                </span>
                              )}
                              {res.verificationStatus === 'broken_link' && (
                                <span className="rounded border border-rose-500/40 bg-rose-500/10 px-1.5 py-0.5 text-[10px] font-semibold text-rose-600 dark:text-rose-400">
                                  broken link
                                </span>
                              )}
                              {res.extraMetadata?.extractionStatus && (
                                <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                                  {res.extraMetadata.extractionStatus}
                                </span>
                              )}
                            </div>
                            <p className="font-semibold text-[var(--text)]">{res.title}</p>
                            {(res.author || res.publisher || res.publishedDate) && (
                              <p className="text-[11px] text-[var(--text-2)]">
                                {[res.author, res.publisher, res.publishedDate].filter(Boolean).join(' · ')}
                              </p>
                            )}
                            {res.canonicalUrl && (
                              <a
                                href={res.canonicalUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="block truncate font-mono-num text-[10px] text-[var(--ember-text)] underline"
                              >
                                {res.canonicalUrl}
                              </a>
                            )}
                            {res.linkedEntities.length > 0 && (
                              <div className="flex flex-wrap gap-1">
                                {res.linkedEntities.slice(0, 4).map((lnk) => (
                                  <button
                                    key={`${lnk.type}:${lnk.id}`}
                                    type="button"
                                    onClick={() => unlinkCuratedEntity(res.id, lnk.type, lnk.id)}
                                    title="Unlink this destination without deleting the resource"
                                    className="inline-flex min-h-[26px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[10px] text-[var(--text-2)]"
                                  >
                                    <span>{lnk.label ?? lnk.id}</span>
                                    <Link2Off className="h-2.5 w-2.5" />
                                  </button>
                                ))}
                              </div>
                            )}
                            {cls && (
                              <div className="space-y-1">
                                <button
                                  type="button"
                                  onClick={() => setExpandedWhyId(isWhyOpen ? null : res.id)}
                                  className="text-[10px] font-semibold text-[var(--ember-text)] underline"
                                >
                                  {isWhyOpen ? 'Hide why suggested' : 'Why suggested'}
                                </button>
                                {isWhyOpen && (
                                  <div className="rounded border border-[var(--line)] bg-[var(--surface)] p-2 text-[10px] text-[var(--text-2)] space-y-1">
                                    <p className="text-[var(--text)]">{cls.rationale}</p>
                                    <p className="font-mono-num text-[var(--text-3)]">
                                      {cls.classifierVersion} · {cls.origin} · tier: {cls.confidenceTier}
                                    </p>
                                    {cls.evidence.slice(0, 4).map((ev, idx) => (
                                      <p key={`${ev.field}_${ev.target}_${idx}`}>
                                        • {ev.reason} ({ev.field})
                                      </p>
                                    ))}
                                  </div>
                                )}
                              </div>
                            )}
                            {res.extraMetadata?.attachmentRef && (
                              <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                                File: {res.extraMetadata.attachmentRef}
                              </p>
                            )}
                          </div>
                          <div className="flex flex-wrap items-center justify-end gap-1.5 border-t border-[var(--line)] pt-1.5">
                            {onOpenResourceDetail && (
                              <button
                                type="button"
                                onClick={() => onOpenResourceDetail(res.id)}
                                className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--ember)] bg-[var(--ember-soft)] px-2 text-[10px] font-semibold text-[var(--ember-text)]"
                              >
                                Inspect
                              </button>
                            )}
                            {cls && (cls.status === 'needs_review' || cls.status === 'auto_applied') && (
                              <>
                                <button
                                  type="button"
                                  onClick={() => acceptCuratedClassification(res.id)}
                                  className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-emerald-700 dark:text-emerald-400"
                                >
                                  <Check className="h-3 w-3" />
                                  Accept
                                </button>
                                <button
                                  type="button"
                                  onClick={() => rejectCuratedClassification(res.id)}
                                  className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--text-2)]"
                                >
                                  <X className="h-3 w-3" />
                                  Dismiss
                                </button>
                              </>
                            )}
                            <button
                              type="button"
                              onClick={() =>
                                markCuratedSourceStatus(
                                  res.id,
                                  res.verificationStatus === 'broken_link' ? 'unverified' : 'broken_link'
                                )
                              }
                              className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--text-2)]"
                            >
                              {res.verificationStatus === 'broken_link' ? 'Clear Broken' : 'Broken Link'}
                            </button>
                            <button
                              type="button"
                              onClick={() => archiveCuratedResource(res.id, !res.archived)}
                              className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--text-2)]"
                            >
                              <Archive className="h-3 w-3" />
                              {res.archived ? 'Unarchive' : 'Archive'}
                            </button>
                            <button
                              type="button"
                              onClick={() => softDeleteCuratedResource(res.id)}
                              className="flex min-h-[36px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-rose-600 dark:text-rose-400"
                            >
                              <Trash2 className="h-3 w-3" />
                              Delete
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}

                {deletedArchive.length > 0 && (
                  <div className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 space-y-1.5">
                    <p className="text-[11px] font-semibold text-[var(--text-2)]">
                      Recently Deleted ({deletedArchive.length})
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {deletedArchive.slice(0, 6).map((del) => (
                        <button
                          key={del.id}
                          type="button"
                          onClick={() => restoreDeletedCuratedResource(del.id)}
                          className="inline-flex min-h-[32px] items-center gap-1 rounded border border-[var(--line)] bg-[var(--surface)] px-2 text-[10px] font-semibold text-[var(--text)]"
                        >
                          <RotateCcw className="h-3 w-3 text-[var(--ember-text)]" />
                          Restore {del.title}
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            );
          })()}
        </section>
      )}

      {/* SECTION D: FEYNMAN RECALL HISTORY & LIFE RECORDS */}
      {section === 'records' && (
        <div className="space-y-4">
          <section className="cairn-card space-y-2.5">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div className="flex items-center gap-2">
                <Compass className="h-4 w-4 text-[var(--ember-text)]" />
                <h2 className="text-sm font-semibold text-[var(--text)]">
                  Life Records &amp; Native Atlas Boundary
                </h2>
              </div>
              <CairnButton
                variant="secondary"
                onClick={() => onNavigate('learn', 'recall')}
              >
                Practice Recall in Learn →
              </CairnButton>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              On Android, <strong>Life Atlas</strong> and <strong>Fieldbook</strong> store spatial realm inventories and quick field entries in Room v5. On Web, your permanent records include <strong>Good Deeds ({state.goodDeeds.length})</strong> and <strong>Journal Entries ({state.jr.length})</strong>. Active Feynman Recall practice lives in <strong>Learn</strong>; your saved history stays accessible below.
            </p>
          </section>

          <GrowthView
            hub="recall"
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
          />
        </div>
      )}

      {/* SECTION E: MIND MAP STUDIO */}
      {section === 'mindmap' && (
        <GrowthView
          hub="mindmap"
          onChangeHub={onChangeGrowthHub}
          onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
          onNavigateRoute={(r) => onNavigate(r)}
          embeddedHeader={false}
        />
      )}
    </div>
  );
};
