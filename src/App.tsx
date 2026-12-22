import React, { Suspense, useEffect, useState } from 'react';
import {
  Activity,
  BarChart3,
  Bell,
  BookOpen,
  Bot,
  CalendarCheck,
  ChevronLeft,
  Clock,
  Coins,
  Compass,
  Landmark,
  Lock,
  Moon,
  MoreHorizontal,
  Plus,
  Puzzle,
  Search,
  Settings,
  Shield,
  Sprout,
  Sun,
  Wind,
  X,
} from 'lucide-react';
import { CairnLogoMark } from './components/BrandMark';
import { PreviewInspectorBar } from './components/PreviewInspectorBar';
import type { ToolkitTabId } from './components/RealLifeToolkit';
import { AppProvider, useAppStore } from './store/AppStore';
import type {
  GrowthHubId,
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
const growthViewLazy = createRetryableLazy(() =>
  import('./views/GrowthView').then((m) => ({ default: m.GrowthView }))
);
const insightsViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.InsightsView }))
);
const pluginsViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.PluginsView }))
);
const reflectViewLazy = createRetryableLazy(() =>
  import('./views/InsightsReflectSettings').then((m) => ({ default: m.ReflectView }))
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

const GROWTH_META: Record<GrowthHubId, { title: string; subtitle: string }> = {
  domains: { title: 'Domains', subtitle: '16 whole-life areas, scorecards, lessons & actions' },
  systems: { title: 'Life Systems', subtitle: 'Repeatable methods & conditional contingencies' },
  things_learned: { title: 'Things I Learned', subtitle: 'Principles & SM-2 retrieval deck' },
  roadmap: { title: 'Roadmap', subtitle: '30d, 90d & yearly milestones' },
  mindmap: { title: 'Mind Map', subtitle: 'Concept Architecture Studio & cross-links' },
  body: { title: 'Calisthenics', subtitle: 'Movement readiness, PR vault & workout player' },
  studio: { title: 'Transformation', subtitle: 'Focus cycles & whole-life domain balance' },
  lab: { title: 'Progression Lab', subtitle: 'Targets, wellbeing ceilings & relationships' },
  recall: { title: 'Feynman Recall', subtitle: '18 teach-back lenses & confidence calibration' },
  library: { title: 'Library', subtitle: 'Books, chapters, quotes & video courses' },
  exploration: { title: 'Explorations', subtitle: 'Experiments & 7-day micro-pilots' },
  compounding: { title: 'Compounding', subtitle: 'Long-term habit slope' },
  virtues: { title: 'Franklin Virtues', subtitle: 'Weekly focus & 13 daily character checks' },
};

function resolveScreenMeta(route: SanctuaryRouteId, growthHub: GrowthHubId) {
  switch (route) {
    case 'today':
      return { title: 'Cairn', subtitle: 'Small stones, steady days.', navGroup: 'today' as const };
    case 'timeblocking':
      return { title: 'Time Blocking', subtitle: 'Sky Calendar & live timeline', navGroup: 'timeblocking' as const };
    case 'growth':
      return { ...GROWTH_META[growthHub], navGroup: 'growth' as const };
    case 'insights':
      return { title: 'Insights', subtitle: 'Progression, balance & adherence', navGroup: 'insights' as const };
    case 'reflect':
      return { title: 'Reflect & Journal', subtitle: 'Affect labeling, CBT & folders', navGroup: 'reflect' as const };
    case 'urge':
      return { title: 'Urge Surfing', subtitle: 'Wave timer & anti-goal protection', navGroup: 'insights' as const };
    case 'ai_hub':
      return { title: 'AI Hub V3', subtitle: 'MCP harness, squads & OAuth PKCE', navGroup: 'today' as const };
    case 'reminders':
      return { title: 'Alarms & Reminders', subtitle: 'Schedules, quiet hours & delivery', navGroup: 'today' as const };
    case 'settings':
      return { title: 'Settings', subtitle: 'Themes, pace limits & backups', navGroup: 'today' as const };
    case 'plugins':
    case 'plugin_editor':
    case 'plugin_detail':
      return { title: 'Plugins & Add-ons', subtitle: 'Offline declarative bundles', navGroup: 'today' as const };
    case 'money':
      return { title: 'Money & Ventures', subtitle: 'Cash flow, skills, programmes & ventures', navGroup: 'growth' as const };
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

  const [route, setRoute] = useState<SanctuaryRouteId>('today');
  const [navStack, setNavStack] = useState<Array<{ route: SanctuaryRouteId; hub: GrowthHubId }>>([]);
  const [growthHub, setGrowthHub] = useState<GrowthHubId>('systems');
  const [tbMode, setTbMode] = useState<TimeBlockingModeId>('today');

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

  const navigateTo = (
    nextRoute: SanctuaryRouteId,
    nextHub?: GrowthHubId,
    nextTbMode?: TimeBlockingModeId
  ) => {
    const resolvedHub = nextHub ?? growthHub;
    if (nextRoute !== route || (nextRoute === 'growth' && resolvedHub !== growthHub)) {
      setNavStack((prev) => [...prev.slice(-12), { route, hub: growthHub }]);
    }
    setRoute(nextRoute);
    if (nextHub) setGrowthHub(nextHub);
    if (nextTbMode) setTbMode(nextTbMode);
    setMoreOpen(false);
  };

  const handleBack = () => {
    setMoreOpen(false);
    if (navStack.length > 0) {
      const prev = navStack[navStack.length - 1];
      setNavStack((s) => s.slice(0, -1));
      setRoute(prev.route);
      setGrowthHub(prev.hub);
      return;
    }
    setRoute('today');
  };

  const screenMeta = resolveScreenMeta(route, growthHub);
  const activeReminderCount = state.reminders.filter((r) => r.enabled).length;
  const lowEnergyOrMvdOn = state.mvdModeEnabled || state.lowEnergyMode;

  const activePresetMeta = ANDROID_VIEWPORT_PRESETS.find((p) => p.id === viewportId) ?? ANDROID_VIEWPORT_PRESETS[0];
  const frameWidth = viewportId === 'custom' ? customWidth : activePresetMeta.width;
  const frameHeight = viewportId === 'custom' ? customHeight : activePresetMeta.height;

  // When running outside embed mode and an Android phone viewport preset is selected,
  // render the real app inside an exact-sized same-origin iframe so CSS media queries,
  // mobile bottom navigation, and scrolling overflow behave identically to phone dimensions.
  if (!isEmbedded && viewportId !== 'full') {
    const embedSrc = `${window.location.pathname}?embed=1`;
    return (
      <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
        <PreviewInspectorBar
          route={route}
          growthHub={growthHub}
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
              <div className="flex h-7 items-center justify-between bg-[var(--surface)] px-5 font-mono-num text-[11px] font-medium text-[var(--text)] border-b border-[var(--line)]/60">
                <span>9:41</span>
                <span className="h-3 w-16 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)]" aria-hidden="true" />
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
              <div className="flex h-5 items-center justify-center bg-[var(--surface)] border-t border-[var(--line)]/60">
                <span className="h-1 w-28 rounded-full bg-[var(--text-3)]/55" aria-hidden="true" />
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text)] pb-24 md:pb-8">
      {!isEmbedded && (
        <PreviewInspectorBar
          route={route}
          growthHub={growthHub}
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
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-4 sm:px-6 md:gap-8">
          {/* Zone 1: Brand Wordmark / Mobile Back */}
          <div className="flex min-w-0 flex-1 items-center gap-2 md:flex-initial md:shrink-0">
            {route !== 'today' && (
              <button
                type="button"
                onClick={handleBack}
                aria-label="Go back"
                className="flex h-9 w-9 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] md:hidden"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
            )}
            <button
              type="button"
              onClick={() => navigateTo('today')}
              className="flex min-w-0 items-center gap-2 whitespace-nowrap font-display text-base sm:text-lg font-semibold tracking-tight text-[var(--text)]"
            >
              <CairnLogoMark className="h-6 w-6 shrink-0" />
              {route === 'today' ? 'Cairn' : <span className="hidden md:inline">Cairn</span>}
              {route !== 'today' && <span className="truncate md:hidden">{screenMeta.title}</span>}
            </button>
          </div>

          {/* Zone 2: Desktop Single-Line Primary Nav Links */}
          <nav className="hidden md:flex items-center gap-6" aria-label="Primary navigation">
            {[
              { id: 'today' as const, group: 'today' as const, label: 'Today' },
              { id: 'timeblocking' as const, group: 'timeblocking' as const, label: 'Time Block' },
              { id: 'growth' as const, group: 'growth' as const, label: 'Growth' },
              { id: 'insights' as const, group: 'insights' as const, label: 'Insights' },
              { id: 'reflect' as const, group: 'reflect' as const, label: 'Reflect' },
            ].map((item) => {
              const active = screenMeta.navGroup === item.group;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => navigateTo(item.id)}
                  className={`whitespace-nowrap shrink-0 border-b-2 py-4 text-sm font-medium transition-colors ${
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

          {/* Zone 3: Compact Action Controls */}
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
              <span className="hidden lg:inline font-mono-num text-[10px] text-[var(--text-3)]">⌘K</span>
            </button>

            <button
              type="button"
              onClick={() => setFeedOpen(true)}
              aria-label="Open Ecosystem Ripple Feed"
              title="Ecosystem Ripple Feed"
              className="hidden sm:flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              <Activity className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={toggleMvdMode}
              aria-label="Toggle Low-Energy Mode"
              title="Minimum Viable Day / Low-Energy toggle"
              className={`${route !== 'today' ? 'hidden sm:flex' : 'flex'} h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border ${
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
              className={`${route !== 'today' ? 'hidden sm:flex' : 'flex'} h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]`}
            >
              {state.themePersonalization.isDarkMode ? (
                <Sun className="h-4 w-4" />
              ) : (
                <Moon className="h-4 w-4" />
              )}
            </button>

            <button
              type="button"
              onClick={() => setSpeedDialOpen(true)}
              aria-label="Quick Capture"
              className="hidden md:flex h-9 items-center gap-1 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Plus className="h-3.5 w-3.5" /> Quick Add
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
                    sub: 'Schedules & channel guardrails',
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
                    title: state.themePersonalization.isDarkMode ? 'Switch to Light Mode' : 'Switch to Dark Mode',
                    sub: 'Warm paper or low-glare night theme',
                    onClick: () => {
                      setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode });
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
                    icon: Landmark,
                    title: 'Money & Venture Pillar',
                    sub: 'Cash flow, runway, skills, programmes & ventures',
                    onClick: () => navigateTo('money'),
                  },
                  {
                    icon: Bot,
                    title: 'AI Hub & Harness V3',
                    sub: 'Agent, squads, OpenRouter PKCE & MCP tools',
                    onClick: () => navigateTo('ai_hub'),
                  },
                  {
                    icon: Bot,
                    title: 'Quick Offline Lookup',
                    sub: 'Instant local schedule & note search',
                    onClick: () => {
                      setMoreOpen(false);
                      setAssistantOpen(true);
                    },
                  },
                  {
                    icon: Puzzle,
                    title: 'Plugins & Add-ons',
                    sub: 'Offline declarative bundles',
                    onClick: () => navigateTo('plugins'),
                  },
                  {
                    icon: Lock,
                    title: 'Export & Backups',
                    sub: 'JSON archive & state restore',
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
                        <p className="truncate text-xs font-medium text-[var(--text)]">{item.title}</p>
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
          resetKey={`${route}:${growthHub}:${lazyRetryNonce}`}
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
              const GrowthView = growthViewLazy.getComponent();
              const InsightsView = insightsViewLazy.getComponent();
              const ReflectView = reflectViewLazy.getComponent();
              const UrgeView = urgeViewLazy.getComponent();
              const AiHubView = aiHubViewLazy.getComponent();
              const RemindersView = remindersViewLazy.getComponent();
              const SettingsView = settingsViewLazy.getComponent();
              const PluginsView = pluginsViewLazy.getComponent();
              const MoneyView = moneyViewLazy.getComponent();
              return (
                <>
                  {route === 'today' && (
                    <TodayView
                      onNavigate={(r, h, m) => navigateTo(r, h, m)}
                      onOpenBreathPacer={() => setBreathOpen(true)}
                      onOpenRewardStore={() => setRewardOpen(true)}
                      onOpenToolkit={openToolkit}
                    />
                  )}
                  {route === 'timeblocking' && (
                    <TimeBlockingView mode={tbMode} onChangeMode={setTbMode} />
                  )}
                  {route === 'growth' && (
                    <GrowthView
                      hub={growthHub}
                      onChangeHub={setGrowthHub}
                      onJumpToSkyCalendar={() => navigateTo('timeblocking', undefined, 'plan')}
                      onNavigateRoute={(r) => navigateTo(r)}
                    />
                  )}
                  {route === 'insights' && (
                    <InsightsView
                      onNavigate={(r) => navigateTo(r)}
                      onOpenBackupHub={() => setBackupOpen(true)}
                      onOpenRewardStore={() => setRewardOpen(true)}
                    />
                  )}
                  {route === 'reflect' && (
                    <ReflectView
                      onNavigate={(r) => navigateTo(r)}
                      onOpenBreathPacer={() => setBreathOpen(true)}
                    />
                  )}
                  {route === 'urge' && <UrgeView onOpenBreathPacer={() => setBreathOpen(true)} />}
                  {route === 'ai_hub' && <AiHubView />}
                  {route === 'reminders' && <RemindersView />}
                  {route === 'settings' && (
                    <SettingsView
                      onNavigate={(r) => navigateTo(r)}
                      onOpenBackupHub={() => setBackupOpen(true)}
                    />
                  )}
                  {(route === 'plugins' || route === 'plugin_editor' || route === 'plugin_detail') && (
                    <PluginsView />
                  )}
                  {route === 'money' && <MoneyView />}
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

      {/* ==================== COMPACT MOBILE BOTTOM BAR (< 768px) — Matched to Native AppShellChrome.kt ==================== */}
      <footer className="fixed bottom-0 left-0 right-0 z-30 border-t border-[var(--line)] bg-[var(--surface)]/95 px-2 pb-1.5 pt-1 backdrop-blur-md md:hidden">
        <div className="mx-auto grid max-w-md grid-cols-5 items-center">
          {[
            { id: 'today' as const, group: 'today' as const, label: 'Home', icon: CalendarCheck },
            { id: 'timeblocking' as const, group: 'timeblocking' as const, label: 'Plan', icon: Clock },
            null,
            { id: 'growth' as const, group: 'growth' as const, label: 'Growth', icon: Sprout },
            { id: 'insights' as const, group: 'insights' as const, label: 'Insights', icon: BarChart3 },
          ].map((item) => {
            if (!item) {
              return (
                <div key="fab" className="relative -mt-3 flex justify-center">
                  <div className="flex h-14 w-14 items-center justify-center rounded-full border-2 border-[var(--surface)] bg-[var(--surface)]">
                    <button
                      type="button"
                      onClick={() => setSpeedDialOpen(true)}
                      aria-label="Quick Add"
                      className="flex h-12 w-12 items-center justify-center rounded-full bg-[var(--ember)] text-[var(--on-ember)] active:scale-95"
                    >
                      <Plus className="h-5 w-5" />
                    </button>
                  </div>
                </div>
              );
            }
            const Icon = item.icon;
            const selected = screenMeta.navGroup === item.group;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => navigateTo(item.id)}
                className="relative flex min-h-[44px] flex-col items-center justify-center gap-0.5 rounded-[var(--radius-ctrl)] py-1"
              >
                <Icon
                  className={`h-[18px] w-[18px] ${
                    selected ? 'text-[var(--ember)]' : 'text-[var(--text-2)]'
                  }`}
                />
                <span
                  className={`text-[10px] ${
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
        </div>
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
            return (
              <>
                {speedDialOpen && (
                  <SpeedDialAndCaptureModal
                    open={speedDialOpen}
                    onClose={() => setSpeedDialOpen(false)}
                    onNavigate={(r, h) => navigateTo(r, h)}
                    onOpenBreathPacer={() => setBreathOpen(true)}
                  />
                )}
                {breathOpen && <BreathPacerModal open={breathOpen} onClose={() => setBreathOpen(false)} />}
                {assistantOpen && (
                  <OfflineAssistantModal
                    open={assistantOpen}
                    onClose={() => setAssistantOpen(false)}
                    onNavigate={(r, h) => navigateTo(r, h)}
                  />
                )}
                {backupOpen && <BackupHubModal open={backupOpen} onClose={() => setBackupOpen(false)} />}
                {rewardOpen && <RewardStoreModal open={rewardOpen} onClose={() => setRewardOpen(false)} />}
                {feedOpen && <EcosystemFeedModal open={feedOpen} onClose={() => setFeedOpen(false)} />}
                {toolkitOpen && (
                  <RealLifeToolkitModal
                    open={toolkitOpen}
                    initialTab={toolkitTab}
                    initialPlaybookId={toolkitPlaybookId}
                    onClose={() => setToolkitOpen(false)}
                    onJumpToTimeline={() => navigateTo('timeblocking', undefined, 'today')}
                  />
                )}
                {paletteOpen && (
                  <CommandPaletteModal
                    open={paletteOpen}
                    onClose={() => setPaletteOpen(false)}
                    onNavigate={(r, h, m) => navigateTo(r, h, m)}
                    onOpenToolkit={openToolkit}
                    onOpenBreathPacer={() => setBreathOpen(true)}
                    onOpenBackupHub={() => setBackupOpen(true)}
                    onOpenRewardStore={() => setRewardOpen(true)}
                    onOpenQuickCapture={() => setSpeedDialOpen(true)}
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
