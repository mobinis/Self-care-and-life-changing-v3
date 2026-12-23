import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  BookOpen,
  ChevronDown,
  ChevronUp,
  Compass,
  CornerDownLeft,
  Filter,
  Search,
  Sparkles,
  X,
} from 'lucide-react';
import { LIFE_SKILL_PLAYBOOKS } from '../data/lifeSkillsPlaybook';
import { sanitizeClxLibraryState } from '../engines/clxLearningEngine';
import { KNOWN_RESOURCE_KINDS } from '../engines/curatedResourceEngine';
import {
  searchCommandItems,
  type CommandGroupId,
  type CommandPaletteItem,
  type CommandResourceFilters,
} from '../engines/commandPaletteEngine';
import { WHOLE_LIFE_DOMAINS } from '../engines/wholeLifeCatalog';
import { useAppStore } from '../store/AppStore';
import { useDialogEscape } from './useDialogA11y';
import type { ToolkitTabId } from './RealLifeToolkit';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockingModeId } from '../types';

const GROUP_ORDER: CommandGroupId[] = ['Actions', 'Playbook', 'Navigate', 'Your Life'];

export const CommandPaletteModal: React.FC<{
  open: boolean;
  onClose: () => void;
  onNavigate: (
    route: SanctuaryRouteId,
    hub?: GrowthHubId,
    tbMode?: TimeBlockingModeId,
    section?: string,
    libraryTab?: 'books' | 'videos' | 'clx' | 'voice'
  ) => void;
  onOpenToolkit: (tab: ToolkitTabId, playbookId?: string) => void;
  onOpenBreathPacer: () => void;
  onOpenBackupHub: () => void;
  onOpenRewardStore: () => void;
  onOpenQuickCapture: () => void;
  onOpenResourceCapture?: () => void;
  onOpenResourceDetail?: (resourceId: string) => void;
  onOpenPackDetail?: (packId: string) => void;
}> = ({
  open,
  onClose,
  onNavigate,
  onOpenToolkit,
  onOpenBreathPacer,
  onOpenBackupHub,
  onOpenRewardStore,
  onOpenQuickCapture,
  onOpenResourceCapture,
  onOpenResourceDetail,
  onOpenPackDetail,
}) => {
  const { state, toggleMvdMode, setThemePersonalization } = useAppStore();
  useDialogEscape(open, onClose);
  const [query, setQuery] = useState('');
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [resourceFilters, setResourceFilters] = useState<CommandResourceFilters>({});
  const [activeIndex, setActiveIndex] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);

  const activeFilterCount = [
    resourceFilters.kind,
    resourceFilters.domainId,
    resourceFilters.status,
    resourceFilters.sourceRole,
  ].filter(Boolean).length;

  useEffect(() => {
    if (open) {
      setActiveIndex(0);
      window.setTimeout(() => inputRef.current?.focus(), 20);
    }
  }, [open]);

  const results = useMemo(() => {
    if (!open) return [];
    const activePacks = (state.curatedLibrary?.researchPacks ?? []).filter((p) => !p.archived);
    const rolesByResourceId = new Map<string, string[]>();
    for (const pack of activePacks) {
      for (const ref of pack.references) {
        const list = rolesByResourceId.get(ref.resourceId) ?? [];
        if (!list.includes(ref.role)) list.push(ref.role);
        rolesByResourceId.set(ref.resourceId, list);
      }
    }
    return searchCommandItems({
      query,
      resourceFilters,
      habits: state.nodes.filter((n) => n.nature === 'habit' && !n.archived),
      timeBlocks: state.timeBlocks,
      systems: state.systems,
      learnedItems: state.learnedItems,
      books: state.bookResources,
      journals: state.jr,
      playbooks: LIFE_SKILL_PLAYBOOKS,
      ventures: (state.moneyPillar?.ventures ?? []).map((v) => ({
        id: v.id,
        name: v.name,
        status: v.status,
      })),
      roadmapGoals: state.roadmapGoals,
      measurableTargets: state.measurableTargets,
      explorations: state.explorationItems,
      videoCourses: state.videoResources,
      clxPackages: Object.values(sanitizeClxLibraryState(state.clxLibrary).packages).map((pkg) => ({
        id: pkg.manifest.packageId,
        title: pkg.manifest.title,
        subtitle: pkg.manifest.subtitle,
      })),
      curatedResources: (state.curatedLibrary?.resources ?? []).map((r) => ({
        id: r.id,
        title: r.title,
        kind: r.kind,
        author: r.author,
        archived: r.archived,
        domainId: r.domainId ?? null,
        tags: r.tags,
        provenance: r.provenance,
        sourceUrl: r.canonicalUrl ?? r.sourceUrl ?? null,
        description: r.description ?? null,
        status: r.status,
        sourceRoles: rolesByResourceId.get(r.id) ?? [],
        verificationStatus: r.verificationStatus,
        classificationStatus: r.classification?.status ?? null,
        linkedLabels: r.linkedEntities.map((l) => l.label ?? l.id),
      })),
      researchPacks: activePacks.map((p) => ({
        id: p.id,
        title: p.title,
        researchQuestion: p.researchQuestion,
        referenceCount: p.references.length,
        archived: p.archived,
        claimsText: p.claims.map((c) => c.statement),
        sourceRoles: Array.from(new Set(p.references.map((ref) => ref.role))),
      })),
    });
  }, [
    open,
    query,
    resourceFilters,
    state.nodes,
    state.timeBlocks,
    state.systems,
    state.learnedItems,
    state.bookResources,
    state.jr,
    state.moneyPillar?.ventures,
    state.roadmapGoals,
    state.measurableTargets,
    state.explorationItems,
    state.videoResources,
    state.clxLibrary?.packages,
    state.curatedLibrary?.resources,
    state.curatedLibrary?.researchPacks,
  ]);

  useEffect(() => {
    setActiveIndex(0);
  }, [query, resourceFilters]);

  if (!open) return null;

  const executeItem = (item: CommandPaletteItem) => {
    onClose();
    switch (item.action.kind) {
      case 'route':
        onNavigate(
          item.action.route,
          item.action.hub,
          item.action.tbMode,
          item.action.section,
          item.action.libraryTab
        );
        break;
      case 'toolkit':
        onOpenToolkit(item.action.tab, item.action.playbookId);
        break;
      case 'breath':
        onOpenBreathPacer();
        break;
      case 'mvd':
        toggleMvdMode();
        break;
      case 'theme':
        setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode });
        break;
      case 'backup':
        onOpenBackupHub();
        break;
      case 'rewards':
        onOpenRewardStore();
        break;
      case 'quick_capture':
        onOpenQuickCapture();
        break;
      case 'resource_capture':
        onOpenResourceCapture?.();
        break;
      case 'open_resource':
        onOpenResourceDetail?.(item.action.resourceId);
        break;
      case 'open_pack':
        onOpenPackDetail?.(item.action.packId);
        break;
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (results.length === 0) return;
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setActiveIndex((idx) => (idx + 1) % results.length);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setActiveIndex((idx) => (idx - 1 + results.length) % results.length);
    } else if (e.key === 'Enter') {
      e.preventDefault();
      const target = results[activeIndex];
      if (target) executeItem(target);
    }
  };

  const grouped = GROUP_ORDER.map((group) => ({
    group,
    items: results.filter((r) => r.group === group),
  })).filter((g) => g.items.length > 0);

  let runningIndex = -1;

  const groupIcon = (group: CommandGroupId) => {
    switch (group) {
      case 'Actions':
        return Sparkles;
      case 'Playbook':
        return BookOpen;
      case 'Navigate':
        return ArrowRight;
      case 'Your Life':
        return Compass;
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center bg-black/45 px-3 pt-14 backdrop-blur-[2px] sm:pt-20"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Search Cairn and Quick Actions"
        className="flex max-h-[78vh] w-full max-w-xl flex-col overflow-hidden rounded-[20px] border border-[var(--line-strong)] bg-[var(--surface)] shadow-2xl"
      >
        <div className="flex items-center gap-2.5 border-b border-[var(--line)] px-4 py-3">
          <Search className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Search Today, Plan, Learn, Vault, You, habits, goals, books, notes..."
            className="min-w-0 flex-1 bg-transparent text-sm text-[var(--text)] placeholder:text-[var(--text-3)] focus:outline-none"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search query"
              className="shrink-0 rounded-md px-1.5 py-0.5 text-[11px] font-medium text-[var(--text-2)] hover:bg-[var(--surface-sunken)] hover:text-[var(--text)]"
            >
              Clear
            </button>
          )}
          <button
            type="button"
            onClick={() => setFiltersOpen((v) => !v)}
            aria-expanded={filtersOpen}
            aria-label="Toggle resource filters"
            className={`inline-flex h-8 shrink-0 items-center gap-1 rounded-lg border px-2 text-[11px] font-semibold ${
              filtersOpen || activeFilterCount > 0
                ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
            }`}
          >
            <Filter className="h-3 w-3" />
            <span>{activeFilterCount > 0 ? activeFilterCount : 'Filter'}</span>
            {filtersOpen ? <ChevronUp className="h-3 w-3" /> : <ChevronDown className="h-3 w-3" />}
          </button>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Command Palette"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {filtersOpen && (
          <div className="grid grid-cols-2 gap-1.5 border-b border-[var(--line)] bg-[var(--surface-sunken)]/60 px-3 py-2 text-[11px] sm:grid-cols-4">
            <select
              aria-label="Search filter type"
              value={resourceFilters.kind ?? ''}
              onChange={(e) => setResourceFilters((p) => ({ ...p, kind: e.target.value || null }))}
              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] text-[var(--text)]"
            >
              <option value="">All types</option>
              {KNOWN_RESOURCE_KINDS.map((k) => (
                <option key={k} value={k}>
                  {k.replace(/_/g, ' ')}
                </option>
              ))}
            </select>
            <select
              aria-label="Search filter domain"
              value={resourceFilters.domainId ?? ''}
              onChange={(e) => setResourceFilters((p) => ({ ...p, domainId: e.target.value || null }))}
              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] text-[var(--text)]"
            >
              <option value="">All domains</option>
              {WHOLE_LIFE_DOMAINS.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.shortTitle}
                </option>
              ))}
            </select>
            <select
              aria-label="Search filter status"
              value={resourceFilters.status ?? ''}
              onChange={(e) => setResourceFilters((p) => ({ ...p, status: e.target.value || null }))}
              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] text-[var(--text)]"
            >
              <option value="">All statuses</option>
              <option value="queued">queued</option>
              <option value="reading">reading</option>
              <option value="paused">paused</option>
              <option value="completed">completed</option>
            </select>
            <select
              aria-label="Search filter source role"
              value={resourceFilters.sourceRole ?? ''}
              onChange={(e) => setResourceFilters((p) => ({ ...p, sourceRole: e.target.value || null }))}
              className="min-h-[34px] rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 text-[11px] text-[var(--text)]"
            >
              <option value="">All roles</option>
              <option value="primary">primary</option>
              <option value="secondary">secondary</option>
              <option value="review">review</option>
              <option value="opinion">opinion</option>
              <option value="documentation">documentation</option>
              <option value="data">data</option>
            </select>
          </div>
        )}

        <div className="flex-1 space-y-3 overflow-y-auto p-3">
          {grouped.length === 0 ? (
            <div className="py-10 text-center">
              <p className="font-display text-sm font-semibold text-[var(--text)]">
                Nothing matched &ldquo;{query}&rdquo;
              </p>
              <p className="mt-1 text-xs text-[var(--text-2)]">
                Try searching for sleep, boundary, brain dump, roadmap, journal, or recall.
              </p>
            </div>
          ) : (
            grouped.map(({ group, items }) => {
              const GroupIcon = groupIcon(group);
              return (
                <div key={group} className="space-y-1">
                  <p className="px-2.5 text-[11px] font-medium text-[var(--text-3)]">{group}</p>
                  {items.map((item) => {
                    runningIndex++;
                    const idx = runningIndex;
                    const active = idx === activeIndex;
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onMouseEnter={() => setActiveIndex(idx)}
                        onClick={() => executeItem(item)}
                        className={`flex min-h-[46px] w-full items-center justify-between gap-3 rounded-xl px-3 py-2 text-left transition-colors ${
                          active
                            ? 'bg-[var(--ember-soft)] text-[var(--text)]'
                            : 'text-[var(--text)] hover:bg-[var(--surface-sunken)]'
                        }`}
                      >
                        <div className="flex min-w-0 items-center gap-2.5">
                          <span
                            className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border ${
                              active
                                ? 'border-[var(--ember)]/40 bg-[var(--surface)] text-[var(--ember-text)]'
                                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                            }`}
                          >
                            <GroupIcon className="h-3.5 w-3.5" />
                          </span>
                          <div className="min-w-0">
                            <p className="truncate text-xs font-semibold text-[var(--text)]">
                              {item.title}
                            </p>
                            <p className="truncate text-[11px] text-[var(--text-2)]">
                              {item.subtitle}
                            </p>
                          </div>
                        </div>
                        {active && (
                          <CornerDownLeft className="h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
                        )}
                      </button>
                    );
                  })}
                </div>
              );
            })
          )}
        </div>

        <div className="space-y-1 border-t border-[var(--line)] bg-[var(--surface-sunken)]/55 px-4 py-2 text-[11px] text-[var(--text-3)]">
          <div className="flex items-center justify-between">
            <span>Use arrow keys &amp; Enter to jump</span>
            <span className="font-mono-num">Esc to close</span>
          </div>
          <p className="text-[10px]">
            Indexes local Web state only (Fieldbook, Life Atlas &amp; encrypted Android vault stay native-only).
          </p>
        </div>
      </div>
    </div>
  );
};
