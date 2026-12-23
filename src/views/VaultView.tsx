import React, { useMemo, useState } from 'react';
import {
  Archive,
  BookMarked,
  BookOpen,
  Compass,
  FolderKanban,
  GitBranch,
  Lightbulb,
  Search,
  ShieldAlert,
} from 'lucide-react';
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
  { id: 'records', label: 'Recall & Records', shortLabel: 'Records', icon: Archive },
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
}> = ({
  section,
  onChangeSection,
  onChangeGrowthHub,
  onNavigate,
  onOpenBreathPacer,
}) => {
  const { state } = useAppStore();
  const [resourceQuery, setResourceQuery] = useState('');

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
          <div className="font-mono-num flex shrink-0 items-center gap-2 text-[11px] text-[var(--text-2)]">
            <span>{activeJournals.length} entries</span>
            <span>·</span>
            <span>{state.learnedItems.length} cards</span>
            <span>·</span>
            <span>{state.bookResources.length + state.videoResources.length + clxPackages.length} resources</span>
          </div>
        </div>

        {/* Honest Browser Persistence vs Native Keystore Notice */}
        <div className="flex items-start gap-2.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-[11px] text-[var(--text-2)]">
          <ShieldAlert className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
          <p>
            <strong className="text-[var(--text)]">Browser Storage Mode:</strong> Web Vault saves directly in browser{' '}
            <code>localStorage</code> (<code>cairn_unified_state_v28</code>) without Android Keystore AES-256-GCM encryption or biometric gating. Android&apos;s standalone <strong>Fieldbook</strong> and <strong>Life Atlas</strong> databases remain native-only.
          </p>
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
            <div className="flex items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5">
              <Search className="h-3.5 w-3.5 text-[var(--text-3)]" />
              <input
                type="text"
                value={resourceQuery}
                onChange={(e) => setResourceQuery(e.target.value)}
                placeholder="Filter resources..."
                className="w-40 bg-transparent text-xs focus:outline-none sm:w-56"
              />
            </div>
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
        </section>
      )}

      {/* SECTION D: FEYNMAN RECALL HISTORY & LIFE RECORDS */}
      {section === 'records' && (
        <div className="space-y-4">
          <section className="cairn-card space-y-2">
            <div className="flex items-center gap-2">
              <Compass className="h-4 w-4 text-[var(--ember-text)]" />
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Life Records &amp; Native Atlas Boundary
              </h2>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              On Android, <strong>Life Atlas</strong> and <strong>Fieldbook</strong> store spatial realm inventories and quick field entries in Room v5. On Web, your permanent knowledge lives in <strong>Feynman Recall</strong>, <strong>Good Deeds ({state.goodDeeds.length})</strong>, and <strong>Journal Entries ({state.jr.length})</strong>.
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
