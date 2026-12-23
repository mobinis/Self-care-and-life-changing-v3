import React, { Suspense, useCallback, useEffect, useState } from 'react';
import {
  Activity,
  Bell,
  BookMarked,
  BookOpen,
  Bot,
  Bug,
  CalendarCheck,
  ChevronLeft,
  Coins,
  Compass,
  GraduationCap,
  Landmark,
  Lock,
  Moon,
  MoreHorizontal,
  Plus,
  Puzzle,
  Search,
  Settings,
  Shield,
  Sun,
  User,
  Wind,
  X,
} from 'lucide-react';
import { CairnLogoMark } from './components/BrandMark';
import { PreviewInspectorBar } from './components/PreviewInspectorBar';
import type { ToolkitTabId } from './components/RealLifeToolkit';
import {
  PRIMARY_DESTINATIONS,
  areSnapshotsEqual,
  parseLocationHash,
  resolveBackFallback,
  resolveDestinationMeta,
  resolveNavigationTarget,
  serializeLocationHash,
  type NavigationIntentOptions,
  type NavigationSnapshot,
} from './engines/navigationParityEngine';
import { projectExistingLibraryResources } from './engines/curatedResourceEngine';
import { AppProvider, useAppStore } from './store/AppStore';
import type {
  GrowthHubId,
  PrimaryDestinationId,
  SanctuaryRouteId,
  ThemePresetId,
  TimeBlockingModeId,
} from './types';
import {
  ANDROID_VIEWPORT_PRESETS,
  isEmbeddedPreviewMode,
  type ViewportPreset,
} from './utils/previewFidelity';
import { TodayView } from './views/TodayView';

import { LazyBoundary, createRetryableLazy } from './utils/retryableLazy';

const commandPaletteLazy = createRetryableLazy(() =>
  import('./components/CommandPalette').then((m) => ({ default: m.CommandPaletteModal }))
);
const resourceCaptureLazy = createRetryableLazy(() =>
  import('./components/ResourceCaptureModal').then((m) => ({ default: m.ResourceCaptureModal }))
);
const resourceDetailLazy = createRetryableLazy(() =>
  import('./components/ResearchDetailModals').then((m) => ({ default: m.ResourceDetailModal }))
);
const researchPackDetailLazy = createRetryableLazy(() =>
  import('./components/ResearchDetailModals').then((m) => ({ default: m.ResearchPackDetailModal }))
);
const backupHubLazy = createRetryableLazy(() =>
  import('./components/NativeModals').then((m) => ({ default: m.BackupHubModal }))
);
const breathPacerLazy = createRetryableLazy(() =>
  import('./components/NativeModals').then((m) => ({ default: m.BreathPacerModal }))
);
const offlineAssistantLazy = createRetryableLazy(() =>
  import('./components/NativeModals').then((m) => ({ default: m.OfflineAssistantModal }))
);
const speedDialLazy = createRetryableLazy(() =>
  import('./components/NativeModals').then((m) => ({ default: m.SpeedDialAndCaptureModal }))
);
const realLifeToolkitLazy = createRetryableLazy(() =>
  import('./components/RealLifeToolkit').then((m) => ({ default: m.RealLifeToolkitModal }))
);
const ecosystemFeedLazy = createRetryableLazy(() =>
  import('./components/RewardAndFeedModals').then((m) => ({ default: m.EcosystemFeedModal }))
);
const rewardStoreLazy = createRetryableLazy(() =>
  import('./components/RewardAndFeedModals').then((m) => ({ default: m.RewardStoreModal }))
);
const reportProblemLazy = createRetryableLazy(() =>
  import('./components/ReportProblemModal').then((m) => ({ default: m.ReportProblemModal }))
);
const planViewLazy = createRetryableLazy(() =>
  import('./views/PlanView').then((m) => ({ default: m.PlanView }))
);
const learnViewLazy = createRetryableLazy(() =>
  import('./views/LearnView').then((m) => ({ default: m.LearnView }))
);
const vaultViewLazy = createRetryableLazy(() =>
  import('./views/VaultView').then((m) => ({ default: m.VaultView }))
);
const youViewLazy = createRetryableLazy(() =>
  import('./views/YouView').then((m) => ({ default: m.YouView }))
);
const pluginsViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.PluginsView }))
);
const remindersViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.RemindersView }))
);
const settingsViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.SettingsView }))
);
const urgeViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.UrgeView }))
);
const aiHubViewLazy = createRetryableLazy(() =>
  import('./views/AiHubView').then((m) => ({ default: m.AiHubView }))
);
const timeBlockingViewLazy = createRetryableLazy(() =>
  import('./views/TimeBlockingView').then((m) => ({ default: m.TimeBlockingView }))
);
const moneyViewLazy = createRetryableLazy(() =>
  import('./views/MoneyView').then((m) => ({ default: m.MoneyView }))
);

const MOBILE_DEST_ICONS: Record<PrimaryDestinationId, React.ComponentType<{ className?: string }>> = {
  today: CalendarCheck,
  plan: Compass,
  learn: GraduationCap,
  vault: BookMarked,
  you: User,
};

function pushBrowserHash(snapshot: NavigationSnapshot, replace = false): void {
  if (typeof window === 'undefined') return;
  try {
    const nextHash = serializeLocationHash(snapshot);
    if (window.location.hash !== nextHash) {
      if (replace) {
        window.history.replaceState(snapshot, '', nextHash);
      } else {
        window.history.pushState(snapshot, '', nextHash);
      }
    }
  } catch {
    // Ignore restricted history/iframe environments
  }
}

const SanctuaryShell: React.FC = () => {
  const {
    state,
    toast,
    dismissToast,
    setThemePersonalization,
    toggleMvdMode,
  } = useAppStore();

  const [nav, setNav] = useState<NavigationSnapshot>(() =>
    typeof window !== 'undefined'
      ? parseLocationHash(window.location.hash)
      : parseLocationHash('')
  );
  const [navStack, setNavStack] = useState<NavigationSnapshot[]>([]);

  // Modals & Overflow Menu
  const [moreOpen, setMoreOpen] = useState(false);
  const [speedDialOpen, setSpeedDialOpen] = useState(false);
  const [breathOpen, setBreathOpen] = useState(false);
  const [assistantOpen, setAssistantOpen] = useState(false);
  const [backupOpen, setBackupOpen] = useState(false);
  const [rewardOpen, setRewardOpen] = useState(false);
  const [feedOpen, setFeedOpen] = useState(false);
  const [toolkitOpen, setToolkitOpen] = useState(false);
  const [toolkitTab, setToolkitTab] = useState<ToolkitTabId>('playbook');
  const [toolkitPlaybookId, setToolkitPlaybookId] = useState<string | undefined>(undefined);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const paletteMountedRef = React.useRef(false);
  if (paletteOpen) paletteMountedRef.current = true;
  const [resourceCaptureOpen, setResourceCaptureOpen] = useState(false);
  const [selectedResourceId, setSelectedResourceId] = useState<string | null>(null);
  const [selectedPackId, setSelectedPackId] = useState<string | null>(null);
  const [reportOpen, setReportOpen] = useState(false);
  const [lazyRetryNonce, setLazyRetryNonce] = useState(0);

  // Preview Inspector state (isolated from Cairn user data)
  const isEmbedded = typeof window !== 'undefined' && isEmbeddedPreviewMode(window.location.search);
  const previewFrameRef = React.useRef<HTMLIFrameElement | null>(null);
  const [viewportId, setViewportId] = useState<ViewportPreset['id']>(() => {
    if (isEmbedded || typeof window === 'undefined') return 'full';
    try {
      const saved = window.localStorage.getItem('cairn_preview_chrome_v1');
      if (saved) {
        const parsed = JSON.parse(saved) as { viewportId?: ViewportPreset['id'] };
        if (parsed.viewportId && ANDROID_VIEWPORT_PRESETS.some((p) => p.id === parsed.viewportId)) {
          return parsed.viewportId;
        }
      }
    } catch {
      // Ignore restricted storage
    }
    return 'full';
  });
  const [customWidth, setCustomWidth] = useState(390);
  const [customHeight, setCustomHeight] = useState(844);
  const [fontScale, setFontScale] = useState(1.0);
  const [showSystemBars, setShowSystemBars] = useState(true);

  useEffect(() => {
    if (isEmbedded) return;
    try {
      window.localStorage.setItem('cairn_preview_chrome_v1', JSON.stringify({ viewportId }));
    } catch {
      // Ignore restricted storage
    }
  }, [isEmbedded, viewportId]);

  // Sync browser hashchange / popstate so refresh and browser Back/Forward stay consistent
  useEffect(() => {
    if (typeof window === 'undefined') return;
    if (!window.location.hash) {
      pushBrowserHash(nav, true);
    }
    const syncFromHash = () => {
      const parsed = parseLocationHash(window.location.hash);
      setNav((curr) => (areSnapshotsEqual(curr, parsed) ? curr : parsed));
    };
    window.addEventListener('hashchange', syncFromHash);
    window.addEventListener('popstate', syncFromHash);
    return () => {
      window.removeEventListener('hashchange', syncFromHash);
      window.removeEventListener('popstate', syncFromHash);
    };
  }, []);

  // Apply preview font scale directly on root font-size (mirrors Android font_scale)
  useEffect(() => {
    const clamped = Math.min(1.6, Math.max(0.85, fontScale));
    document.documentElement.style.fontSize = `${Math.round(clamped * 100)}%`;
    return () => {
      document.documentElement.style.fontSize = '';
    };
  }, [fontScale]);

  // Same-origin postMessage sync between outer PreviewInspectorBar and ?embed=1 phone iframe
  useEffect(() => {
    if (!isEmbedded) return;
    const onMessage = (e: MessageEvent) => {
      if (e.origin !== window.location.origin) return;
      const data = e.data as {
        type?: string;
        isDarkMode?: boolean;
        themePreset?: ThemePresetId;
        fontScale?: number;
      } | null;
      if (!data || data.type !== 'cairn-preview-sync') return;
      if (typeof data.isDarkMode === 'boolean' || data.themePreset) {
        setThemePersonalization({
          ...(typeof data.isDarkMode === 'boolean' ? { isDarkMode: data.isDarkMode } : {}),
          ...(data.themePreset ? { presetId: data.themePreset } : {}),
        });
      }
      if (typeof data.fontScale === 'number') {
        setFontScale(data.fontScale);
      }
    };
    window.addEventListener('message', onMessage);
    return () => window.removeEventListener('message', onMessage);
  }, [isEmbedded, setThemePersonalization]);

  useEffect(() => {
    if (isEmbedded || viewportId === 'full') return;
    previewFrameRef.current?.contentWindow?.postMessage(
      {
        type: 'cairn-preview-sync',
        isDarkMode: state.themePersonalization.isDarkMode,
        themePreset: state.themePersonalization.presetId,
        fontScale,
      },
      window.location.origin
    );
  }, [isEmbedded, viewportId, state.themePersonalization.isDarkMode, state.themePersonalization.presetId, fontScale]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setPaletteOpen((open) => !open);
        setMoreOpen(false);
      } else if (e.key === 'Escape') {
        setMoreOpen(false);
        setSpeedDialOpen(false);
        setBreathOpen(false);
        setAssistantOpen(false);
        setBackupOpen(false);
        setRewardOpen(false);
        setFeedOpen(false);
        setToolkitOpen(false);
        setPaletteOpen(false);
        setResourceCaptureOpen(false);
        setSelectedResourceId(null);
        setSelectedPackId(null);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const openToolkit = (nextTab: ToolkitTabId = 'playbook', playbookId?: string) => {
    setToolkitTab(nextTab);
    setToolkitPlaybookId(playbookId);
    setToolkitOpen(true);
    setMoreOpen(false);
  };

  const updateNavSubState = useCallback(
    (patch: Partial<NavigationSnapshot>) => {
      setNav((prev) => {
        const next = { ...prev, ...patch };
        if (areSnapshotsEqual(prev, next)) return prev;
        pushBrowserHash(next, true);
        return next;
      });
    },
    []
  );

  const navigateTo = useCallback(
    (
      nextRoute: SanctuaryRouteId,
      nextHub?: GrowthHubId,
      nextTbMode?: TimeBlockingModeId,
      nextSection?: string,
      nextLibraryTab?: 'books' | 'videos' | 'clx' | 'voice'
    ) => {
      setMoreOpen(false);
      const opts: NavigationIntentOptions = {
        hub: nextHub,
        tbMode: nextTbMode,
        section: nextSection,
        libraryTab: nextLibraryTab,
      };
      setNav((curr) => {
        const resolved = resolveNavigationTarget(curr, nextRoute, opts);
        if (!areSnapshotsEqual(curr, resolved)) {
          setNavStack((prev) => [...prev.slice(-16), curr]);
          pushBrowserHash(resolved, false);
        }
        return resolved;
      });
    },
    []
  );

  const handleBack = useCallback(() => {
    setMoreOpen(false);
    if (navStack.length > 0) {
      const prev = navStack[navStack.length - 1];
      setNavStack((s) => s.slice(0, -1));
      setNav(prev);
      pushBrowserHash(prev, true);
      return;
    }
    const fallback = resolveBackFallback(nav);
    setNav(fallback);
    pushBrowserHash(fallback, true);
  }, [nav, navStack]);

  const screenMeta = resolveDestinationMeta(nav);
  const activeReminderCount = state.reminders.filter((r) => r.enabled).length;
  const lowEnergyOrMvdOn = state.mvdModeEnabled || state.lowEnergyMode;

  const activePresetMeta =
    ANDROID_VIEWPORT_PRESETS.find((p) => p.id === viewportId) ?? ANDROID_VIEWPORT_PRESETS[0];
  const frameWidth = viewportId === 'custom' ? customWidth : activePresetMeta.width;
  const frameHeight = viewportId === 'custom' ? customHeight : activePresetMeta.height;

  if (!isEmbedded && viewportId !== 'full') {
    const embedSrc = `${window.location.pathname}?embed=1${serializeLocationHash(nav)}`;
    return (
      <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
        <PreviewInspectorBar
          route={nav.route}
          growthHub={nav.growthHub}
          viewportId={viewportId}
          customWidth={customWidth}
          customHeight={customHeight}
          fontScale={fontScale}
          showSystemBars={showSystemBars}
          isDarkMode={state.themePersonalization.isDarkMode}
          themePreset={state.themePersonalization.presetId}
          onChangeViewport={setViewportId}
          onChangeCustomSize={(w, h) => {
            setCustomWidth(w);
            setCustomHeight(h);
          }}
          onChangeFontScale={setFontScale}
          onToggleSystemBars={() => setShowSystemBars((v) => !v)}
          onToggleDarkMode={() =>
            setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
          }
          onChangeThemePreset={(presetId) => setThemePersonalization({ presetId })}
        />
        <div className="flex min-h-[calc(100vh-44px)] flex-col items-center justify-start gap-2 px-4 py-5">
          <div className="font-mono-num text-[11px] text-[var(--text-2)]">
            Simulated Android Viewport · {frameWidth}×{frameHeight}px · Font {fontScale.toFixed(2)}× ·{' '}
            {state.themePersonalization.isDarkMode ? 'Warm Charcoal Dark' : 'Warm Cream Light'}
          </div>
          <div
            className="overflow-hidden rounded-[28px] border-[6px] border-[var(--line-strong)] bg-[var(--bg)] shadow-2xl"
            style={{ width: frameWidth + 12 }}
          >
            {showSystemBars && (
              <div className="flex h-7 items-center justify-between border-b border-[var(--line)]/60 bg-[var(--surface)] px-5 font-mono-num text-[11px] font-medium text-[var(--text)]">
                <span>9:41</span>
                <span
                  className="h-3 w-16 rounded-full border border-[var(--line)] bg-[var(--surface-sunken)]"
                  aria-hidden="true"
                />
                <span>5G · 92%</span>
              </div>
            )}
            <iframe
              ref={previewFrameRef}
              src={embedSrc}
              title={`Cairn Android Viewport Preview (${frameWidth}x${frameHeight})`}
              className="block border-0 bg-[var(--bg)]"
              style={{ width: frameWidth, height: frameHeight }}
              onLoad={() => {
                previewFrameRef.current?.contentWindow?.postMessage(
                  {
                    type: 'cairn-preview-sync',
                    isDarkMode: state.themePersonalization.isDarkMode,
                    themePreset: state.themePersonalization.presetId,
                    fontScale,
                  },
                  window.location.origin
                );
              }}
            />
            {showSystemBars && (
              <div className="flex h-5 items-center justify-center border-t border-[var(--line)]/60 bg-[var(--surface)]">
                <span className="h-1 w-28 rounded-full bg-[var(--text-3)]/55" aria-hidden="true" />
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[var(--bg)] pb-24 text-[var(--text)] md:pb-8">
      {!isEmbedded && (
        <PreviewInspectorBar
          route={nav.route}
          growthHub={nav.growthHub}
          viewportId={viewportId}
          customWidth={customWidth}
          customHeight={customHeight}
          fontScale={fontScale}
          showSystemBars={showSystemBars}
          isDarkMode={state.themePersonalization.isDarkMode}
          themePreset={state.themePersonalization.presetId}
          onChangeViewport={setViewportId}
          onChangeCustomSize={(w, h) => {
            setCustomWidth(w);
            setCustomHeight(h);
          }}
          onChangeFontScale={setFontScale}
          onToggleSystemBars={() => setShowSystemBars((v) => !v)}
          onToggleDarkMode={() =>
            setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
          }
          onChangeThemePreset={(presetId) => setThemePersonalization({ presetId })}
        />
      )}

      {/* ==================== RESPONSIVE TOP NAVIGATION BAR (3-Zone Contract) ==================== */}
      <header className="sticky top-0 z-30 border-b border-[var(--line)] bg-[var(--surface)]/95 backdrop-blur-md">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-3 sm:px-5 lg:gap-6 lg:px-6">
          {/* Zone 1: Brand Wordmark + Back button for child routes or active stack */}
          <div className="flex min-w-0 flex-1 items-center gap-2 md:flex-initial md:shrink-0">
            {(nav.route !== 'today' || screenMeta.isChildRoute) && (
              <button
                type="button"
                onClick={handleBack}
                aria-label="Go back"
                title="Back"
                className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] ${
                  screenMeta.isChildRoute ? 'flex' : 'md:hidden'
                }`}
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
            )}
            <button
              type="button"
              onClick={() => navigateTo('today')}
              className="flex min-w-0 items-center gap-2 whitespace-nowrap font-display text-base font-semibold tracking-tight text-[var(--text)] sm:text-lg"
            >
              <CairnLogoMark className="h-6 w-6 shrink-0" />
              {nav.route === 'today' ? 'Cairn' : <span className="hidden md:inline">Cairn</span>}
              {nav.route !== 'today' && (
                <span className="truncate md:hidden">
                  {nav.route === 'money' ? (
                    <>
                      <span className="sm:hidden">Money</span>
                      <span className="hidden sm:inline">{screenMeta.title}</span>
                    </>
                  ) : (
                    screenMeta.title
                  )}
                </span>
              )}
            </button>
          </div>

          {/* Zone 2: Desktop Single-Line Primary 5-Destination Nav (Today · Plan · Learn · Vault · You) */}
          <nav className="hidden items-center gap-4 md:flex lg:gap-6" aria-label="Primary navigation">
            {PRIMARY_DESTINATIONS.map((item) => {
              const active = screenMeta.navGroup === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => navigateTo(item.id)}
                  aria-current={active ? 'page' : undefined}
                  className={`shrink-0 whitespace-nowrap border-b-2 py-4 text-sm font-medium transition-colors ${
                    active
                      ? 'border-[var(--ember)] text-[var(--ember-text)]'
                      : 'border-transparent text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          {/* Zone 3: Compact Action Controls (Search, Quick Add outside bottom tabs, Utility toggles) */}
          <div className="relative flex shrink-0 items-center gap-1.5">
            <button
              type="button"
              onClick={() => setPaletteOpen(true)}
              aria-label="Search and Command Palette"
              title="Search & quick actions (⌘K)"
              className="flex h-9 items-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-medium text-[var(--text-2)] transition-colors hover:border-[var(--ember)] hover:text-[var(--text)]"
            >
              <Search className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              <span className="hidden sm:inline">Search</span>
              <span className="font-mono-num hidden text-[10px] text-[var(--text-3)] lg:inline">
                ⌘K
              </span>
            </button>

            <button
              type="button"
              onClick={() => setSpeedDialOpen(true)}
              aria-label="Quick Capture"
              title="Quick Add"
              className="flex h-9 items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-2.5 text-xs font-semibold text-[var(--on-ember)] lg:px-3"
            >
              <Plus className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Quick Add</span>
            </button>

            <button
              type="button"
              onClick={() => setFeedOpen(true)}
              aria-label="Open Ecosystem Ripple Feed"
              title="Ecosystem Ripple Feed"
              className="hidden h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] lg:flex"
            >
              <Activity className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={toggleMvdMode}
              aria-label="Toggle Low-Energy Mode"
              title="Minimum Viable Day / Low-Energy toggle"
              className={`hidden h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border lg:flex ${
                lowEnergyOrMvdOn
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <Shield className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={() =>
                setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
              }
              aria-label="Toggle Dark or Light Mode"
              className="hidden h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)] lg:flex"
            >
              {state.themePersonalization.isDarkMode ? (
                <Sun className="h-4 w-4" />
              ) : (
                <Moon className="h-4 w-4" />
              )}
            </button>

            <button
              type="button"
              onClick={() => setMoreOpen((m) => !m)}
              aria-label="Tools and Settings Menu"
              className={`flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border ${
                moreOpen
                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <MoreHorizontal className="h-4 w-4" />
            </button>

            {/* Tools & Settings Overflow Menu */}
            {moreOpen && (
              <div className="absolute right-0 top-11 z-40 w-64 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] p-1.5 shadow-xl">
                {[
                  {
                    icon: Settings,
                    title: 'Settings & Controls',
                    sub: 'Themes, pace limits & defaults',
                    onClick: () => navigateTo('settings'),
                  },
                  {
                    icon: Bell,
                    title: `Alarms & Quiet Hours (${activeReminderCount})`,
                    sub: 'Browser schedule UI (no native OS wake)',
                    onClick: () => navigateTo('reminders'),
                  },
                  {
                    icon: BookOpen,
                    title: 'Real-Life Playbook',
                    sub: 'Scripts, calm checklists & practical skills',
                    onClick: () => openToolkit('playbook'),
                  },
                  {
                    icon: Compass,
                    title: 'Life Toolkit',
                    sub: 'Brain dump, 2×2 sort, resets & decisions',
                    onClick: () => openToolkit('dump'),
                  },
                  {
                    icon: Coins,
                    title: `Reward Store (${state.coins} coins)`,
                    sub: 'Trade coins for calm rests & treats',
                    onClick: () => {
                      setMoreOpen(false);
                      setRewardOpen(true);
                    },
                  },
                  {
                    icon: Activity,
                    title: 'Ecosystem Ripple Feed',
                    sub: 'Recent cross-hub cascades & undo',
                    onClick: () => {
                      setMoreOpen(false);
                      setFeedOpen(true);
                    },
                  },
                  {
                    icon: Shield,
                    title: lowEnergyOrMvdOn ? 'Exit Low-Energy / MVD' : 'Low-Energy / MVD Mode',
                    sub: 'Essential items & smaller daily scope',
                    onClick: () => {
                      toggleMvdMode();
                      setMoreOpen(false);
                    },
                  },
                  {
                    icon: state.themePersonalization.isDarkMode ? Sun : Moon,
                    title: state.themePersonalization.isDarkMode
                      ? 'Switch to Light Mode'
                      : 'Switch to Dark Mode',
                    sub: 'Warm paper or low-glare night theme',
                    onClick: () => {
                      setThemePersonalization({
                        isDarkMode: !state.themePersonalization.isDarkMode,
                      });
                      setMoreOpen(false);
                    },
                  },
                  {
                    icon: Wind,
                    title: 'Breath Pacer (4-4-4-4)',
                    sub: 'Guided breathing reset',
                    onClick: () => {
                      setMoreOpen(false);
                      setBreathOpen(true);
                    },
                  },
                  {
                    icon: Bug,
                    title: 'Report a Problem',
                    sub: 'Auto-redacted local inbox & export',
                    onClick: () => {
                      setMoreOpen(false);
                      setReportOpen(true);
                    },
                  },
                  {
                    icon: Landmark,
                    title: 'Money & Venture Pillar',
                    sub: 'Cash flow, runway, skills, programmes & ventures',
                    onClick: () => navigateTo('money'),
                  },
                  {
                    icon: Bot,
                    title: 'AI Hub & Harness V3',
                    sub: 'Offline prompt packager & proposal diffs',
                    onClick: () => navigateTo('ai_hub'),
                  },
                  {
                    icon: Bot,
                    title: 'Quick Offline Lookup',
                    sub: 'Instant local schedule & note summary',
                    onClick: () => {
                      setMoreOpen(false);
                      setAssistantOpen(true);
                    },
                  },
                  {
                    icon: Puzzle,
                    title: 'Plugins & Add-ons',
                    sub: 'Offline declarative bundles & .cxext',
                    onClick: () => navigateTo('plugins'),
                  },
                  {
                    icon: Lock,
                    title: 'Export & Backups',
                    sub: 'JSON archive & localStorage restore',
                    onClick: () => {
                      setMoreOpen(false);
                      setBackupOpen(true);
                    },
                  },
                ].map((item) => {
                  const Icon = item.icon;
                  return (
                    <button
                      key={item.title}
                      type="button"
                      onClick={item.onClick}
                      className="flex w-full items-center gap-2.5 rounded-[var(--radius-ctrl)] px-2.5 py-2 text-left hover:bg-[var(--surface-sunken)]"
                    >
                      <Icon className="h-4 w-4 shrink-0 text-[var(--text-2)]" />
                      <div className="min-w-0">
                        <p className="truncate text-xs font-medium text-[var(--text)]">
                          {item.title}
                        </p>
                        <p className="truncate text-[10px] text-[var(--text-2)]">{item.sub}</p>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </header>

      {/* ==================== MAIN RESPONSIVE WORKSPACE ==================== */}
      <main
        className="mx-auto max-w-6xl px-3 py-4 sm:px-6 sm:py-5"
        onClick={() => moreOpen && setMoreOpen(false)}
      >
        <LazyBoundary
          resetKey={`${nav.route}:${nav.planSection}:${nav.learnSection}:${nav.vaultSection}:${nav.youSection}:${lazyRetryNonce}`}
          label={screenMeta.title}
          onRetry={() => setLazyRetryNonce((n) => n + 1)}
        >
          <Suspense
            fallback={
              <div className="py-12 text-center text-sm text-[var(--text-2)]" role="status" aria-live="polite">
                Loading workspace...
              </div>
            }
          >
            {(() => {
              const TimeBlockingView = timeBlockingViewLazy.getComponent();
              const PlanView = planViewLazy.getComponent();
              const LearnView = learnViewLazy.getComponent();
              const VaultView = vaultViewLazy.getComponent();
              const YouView = youViewLazy.getComponent();
              const UrgeView = urgeViewLazy.getComponent();
              const AiHubView = aiHubViewLazy.getComponent();
              const RemindersView = remindersViewLazy.getComponent();
              const SettingsView = settingsViewLazy.getComponent();
              const PluginsView = pluginsViewLazy.getComponent();
              const MoneyView = moneyViewLazy.getComponent();

              return (
                <>
                  {nav.route === 'today' && (
                    <TodayView
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenBreathPacer={() => setBreathOpen(true)}
                      onOpenRewardStore={() => setRewardOpen(true)}
                      onOpenToolkit={openToolkit}
                    />
                  )}
                  {nav.route === 'plan' && (
                    <PlanView
                      section={nav.planSection}
                      onChangeSection={(planSection) => updateNavSubState({ planSection })}
                      activeGrowthHub={nav.growthHub}
                      onChangeGrowthHub={(growthHub) => updateNavSubState({ growthHub })}
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenQuickCapture={() => setSpeedDialOpen(true)}
                    />
                  )}
                  {nav.route === 'timeblocking' && (
                    <TimeBlockingView
                      mode={nav.tbMode}
                      onChangeMode={(tbMode) => updateNavSubState({ tbMode })}
                      onOpenPlan={() => navigateTo('plan')}
                    />
                  )}
                  {nav.route === 'learn' && (
                    <LearnView
                      section={nav.learnSection}
                      onChangeSection={(learnSection) => updateNavSubState({ learnSection })}
                      libraryTab={nav.libraryTab}
                      onChangeLibraryTab={(libraryTab) => updateNavSubState({ libraryTab })}
                      resourceMode={nav.learnResourceMode}
                      onChangeResourceMode={(learnResourceMode) =>
                        updateNavSubState({ learnResourceMode })
                      }
                      onChangeGrowthHub={(growthHub) => updateNavSubState({ growthHub })}
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenResourceCapture={() => setResourceCaptureOpen(true)}
                      onOpenResourceDetail={(id) => {
                        setSelectedPackId(null);
                        setSelectedResourceId(id);
                      }}
                      onOpenPackDetail={(id) => {
                        setSelectedResourceId(null);
                        setSelectedPackId(id);
                      }}
                    />
                  )}
                  {nav.route === 'vault' && (
                    <VaultView
                      section={nav.vaultSection}
                      onChangeSection={(vaultSection) => updateNavSubState({ vaultSection })}
                      onChangeGrowthHub={(growthHub) => updateNavSubState({ growthHub })}
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenBreathPacer={() => setBreathOpen(true)}
                      onOpenResourceCapture={() => setResourceCaptureOpen(true)}
                      onOpenResourceDetail={(id) => {
                        setSelectedPackId(null);
                        setSelectedResourceId(id);
                      }}
                      onOpenPackDetail={(id) => {
                        setSelectedResourceId(null);
                        setSelectedPackId(id);
                      }}
                    />
                  )}
                  {nav.route === 'you' && (
                    <YouView
                      section={nav.youSection}
                      onChangeSection={(youSection) => updateNavSubState({ youSection })}
                      bodyMode={nav.youBodyMode}
                      onChangeBodyMode={(youBodyMode) => updateNavSubState({ youBodyMode })}
                      onChangeGrowthHub={(growthHub) => updateNavSubState({ growthHub })}
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenBackupHub={() => setBackupOpen(true)}
                      onOpenRewardStore={() => setRewardOpen(true)}
                    />
                  )}
                  {nav.route === 'urge' && (
                    <UrgeView onOpenBreathPacer={() => setBreathOpen(true)} />
                  )}
                  {nav.route === 'ai_hub' && <AiHubView />}
                  {nav.route === 'reminders' && <RemindersView />}
                  {nav.route === 'settings' && (
                    <SettingsView
                      onNavigate={(r) => navigateTo(r)}
                      onOpenBackupHub={() => setBackupOpen(true)}
                    />
                  )}
                  {(nav.route === 'plugins' ||
                    nav.route === 'plugin_editor' ||
                    nav.route === 'plugin_detail') && <PluginsView />}
                  {nav.route === 'money' && <MoneyView />}
                </>
              );
            })()}
          </Suspense>
        </LazyBoundary>
      </main>

      {/* Floating Toast Notification */}
      {toast && (
        <div className="fixed bottom-20 right-4 z-50 flex max-w-sm items-center justify-between gap-3 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] px-4 py-2.5 shadow-xl md:bottom-6">
          <span className="text-xs font-medium text-[var(--text)]">{toast}</span>
          <button
            type="button"
            onClick={dismissToast}
            aria-label="Dismiss toast"
            className="p-1 text-[var(--text-2)]"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}

      {/* ==================== COMPACT MOBILE BOTTOM BAR (< 768px) — Full 5-Destination Parity ==================== */}
      <footer className="fixed bottom-0 left-0 right-0 z-30 border-t border-[var(--line)] bg-[var(--surface)]/95 px-1 pb-1.5 pt-1 backdrop-blur-md md:hidden">
        <nav className="mx-auto grid max-w-md grid-cols-5 items-center" aria-label="Mobile primary navigation">
          {PRIMARY_DESTINATIONS.map((item) => {
            const Icon = MOBILE_DEST_ICONS[item.id];
            const selected = screenMeta.navGroup === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => navigateTo(item.id)}
                aria-current={selected ? 'page' : undefined}
                className="relative flex min-h-[48px] min-w-0 flex-col items-center justify-center gap-0.5 rounded-[var(--radius-ctrl)] px-1 py-1"
              >
                <Icon
                  className={`h-[18px] w-[18px] shrink-0 ${
                    selected ? 'text-[var(--ember)]' : 'text-[var(--text-2)]'
                  }`}
                />
                <span
                  className={`truncate whitespace-nowrap text-[10px] ${
                    selected
                      ? 'font-semibold text-[var(--ember-text)]'
                      : 'font-normal text-[var(--text-2)]'
                  }`}
                >
                  {item.label}
                </span>
              </button>
            );
          })}
        </nav>
      </footer>

      {/* Shared App Modals (lazy-loaded and mounted only when opened) */}
      <LazyBoundary
        resetKey={`modal:${lazyRetryNonce}`}
        label="modal"
        onRetry={() => setLazyRetryNonce((n) => n + 1)}
      >
        <Suspense fallback={null}>
          {(() => {
            const SpeedDialAndCaptureModal = speedDialLazy.getComponent();
            const BreathPacerModal = breathPacerLazy.getComponent();
            const OfflineAssistantModal = offlineAssistantLazy.getComponent();
            const BackupHubModal = backupHubLazy.getComponent();
            const RewardStoreModal = rewardStoreLazy.getComponent();
            const EcosystemFeedModal = ecosystemFeedLazy.getComponent();
            const RealLifeToolkitModal = realLifeToolkitLazy.getComponent();
            const CommandPaletteModal = commandPaletteLazy.getComponent();
            const ResourceCaptureModal = resourceCaptureLazy.getComponent();
            const ResourceDetailModal = resourceDetailLazy.getComponent();
            const ResearchPackDetailModal = researchPackDetailLazy.getComponent();
            const ReportProblemModal = reportProblemLazy.getComponent();
            const selectedResource = selectedResourceId
              ? (state.curatedLibrary?.resources ?? []).find((r) => r.id === selectedResourceId) ?? null
              : null;
            const selectedPack = selectedPackId
              ? (state.curatedLibrary?.researchPacks ?? []).find((p) => p.id === selectedPackId) ?? null
              : null;
            const projectedResourcesById = selectedPack
              ? new Map(projectExistingLibraryResources(state).map((r) => [r.id, r]))
              : null;
            return (
              <>
                {speedDialOpen && (
                  <SpeedDialAndCaptureModal
                    open={speedDialOpen}
                    onClose={() => setSpeedDialOpen(false)}
                    onNavigate={(r, h) => navigateTo(r, h)}
                    onOpenBreathPacer={() => setBreathOpen(true)}
                    onOpenResourceCapture={() => setResourceCaptureOpen(true)}
                  />
                )}
                {breathOpen && (
                  <BreathPacerModal open={breathOpen} onClose={() => setBreathOpen(false)} />
                )}
                {assistantOpen && (
                  <OfflineAssistantModal
                    open={assistantOpen}
                    onClose={() => setAssistantOpen(false)}
                    onNavigate={(r, h) => navigateTo(r, h)}
                  />
                )}
                {backupOpen && (
                  <BackupHubModal open={backupOpen} onClose={() => setBackupOpen(false)} />
                )}
                {rewardOpen && (
                  <RewardStoreModal open={rewardOpen} onClose={() => setRewardOpen(false)} />
                )}
                {feedOpen && (
                  <EcosystemFeedModal open={feedOpen} onClose={() => setFeedOpen(false)} />
                )}
                {reportOpen && (
                  <ReportProblemModal
                    open={reportOpen}
                    onClose={() => setReportOpen(false)}
                    activeRoute={nav.route}
                    appVersion="3.6.0"
                    buildSha="local-work"
                  />
                )}
                {toolkitOpen && (
                  <RealLifeToolkitModal
                    open={toolkitOpen}
                    initialTab={toolkitTab}
                    initialPlaybookId={toolkitPlaybookId}
                    onClose={() => setToolkitOpen(false)}
                    onJumpToTimeline={() => navigateTo('timeblocking', undefined, 'today')}
                  />
                )}
                {paletteMountedRef.current && (
                  <CommandPaletteModal
                    open={paletteOpen}
                    onClose={() => setPaletteOpen(false)}
                    onNavigate={(r, h, m, sec, lib) => navigateTo(r, h, m, sec, lib)}
                    onOpenToolkit={openToolkit}
                    onOpenBreathPacer={() => setBreathOpen(true)}
                    onOpenBackupHub={() => setBackupOpen(true)}
                    onOpenRewardStore={() => setRewardOpen(true)}
                    onOpenQuickCapture={() => setSpeedDialOpen(true)}
                    onOpenResourceCapture={() => setResourceCaptureOpen(true)}
                    onOpenResourceDetail={(id) => {
                      setSelectedPackId(null);
                      setSelectedResourceId(id);
                    }}
                    onOpenPackDetail={(id) => {
                      setSelectedResourceId(null);
                      setSelectedPackId(id);
                    }}
                  />
                )}
                {resourceCaptureOpen && (
                  <ResourceCaptureModal
                    open={resourceCaptureOpen}
                    onClose={() => setResourceCaptureOpen(false)}
                    onNavigateToVaultResources={() => navigateTo('vault', undefined, undefined, 'resources')}
                  />
                )}
                {selectedResource && (
                  <ResourceDetailModal
                    resource={selectedResource}
                    onClose={() => setSelectedResourceId(null)}
                    onOpenPack={(pid) => {
                      setSelectedResourceId(null);
                      setSelectedPackId(pid);
                    }}
                  />
                )}
                {selectedPack && projectedResourcesById && (
                  <ResearchPackDetailModal
                    pack={selectedPack}
                    resourcesById={projectedResourcesById}
                    onClose={() => setSelectedPackId(null)}
                    onOpenResource={(rid) => {
                      setSelectedPackId(null);
                      setSelectedResourceId(rid);
                    }}
                  />
                )}
              </>
            );
          })()}
        </Suspense>
      </LazyBoundary>
    </div>
  );
};

export const App: React.FC = () => (
  <AppProvider>
    <SanctuaryShell />
  </AppProvider>
);

export default App;
