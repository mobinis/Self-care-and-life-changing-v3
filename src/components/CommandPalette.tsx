import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  BookOpen,
  Compass,
  CornerDownLeft,
  Search,
  Sparkles,
  X,
} from 'lucide-react';
import { LIFE_SKILL_PLAYBOOKS } from '../data/lifeSkillsPlaybook';
import { sanitizeClxLibraryState } from '../engines/clxLearningEngine';
import {
  searchCommandItems,
  type CommandGroupId,
  type CommandPaletteItem,
} from '../engines/commandPaletteEngine';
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
}) => {
  const { state, toggleMvdMode, setThemePersonalization } = useAppStore();
  useDialogEscape(open, onClose);
  const [query, setQuery] = useState('');
  const [activeIndex, setActiveIndex] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (open) {
      setQuery('');
      setActiveIndex(0);
      window.setTimeout(() => inputRef.current?.focus(), 20);
    }
  }, [open]);

  const results = useMemo(
    () =>
      searchCommandItems({
        query,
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
          verificationStatus: r.verificationStatus,
          classificationStatus: r.classification?.status ?? null,
          linkedLabels: r.linkedEntities.map((l) => l.label ?? l.id),
        })),
        researchPacks: (state.curatedLibrary?.researchPacks ?? []).map((p) => ({
          id: p.id,
          title: p.title,
          researchQuestion: p.researchQuestion,
          referenceCount: p.references.length,
          archived: p.archived,
        })),
      }),
    [
      query,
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
    ]
  );

  useEffect(() => {
    setActiveIndex(0);
  }, [query]);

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
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Command Palette"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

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
