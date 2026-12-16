import React, { useState } from 'react';
import {
  BarChart3,
  Bell,
  Bot,
  CalendarCheck,
  ChevronLeft,
  Clock,
  Lock,
  Monitor,
  Moon,
  MoreHorizontal,
  Plus,
  Puzzle,
  Settings,
  Shield,
  Smartphone,
  Sprout,
  Sun,
  Wind,
  X,
} from 'lucide-react';
import {
  BackupHubModal,
  BreathPacerModal,
  OfflineAssistantModal,
  SpeedDialAndCaptureModal,
} from './components/NativeModals';
import { AppProvider, useAppStore } from './store/AppStore';
import type {
  GrowthHubId,
  SanctuaryRouteId,
  ThemePresetId,
  TimeBlockingModeId,
} from './types';
import { GrowthView } from './views/GrowthView';
import {
  InsightsView,
  PluginsView,
  ReflectView,
  RemindersView,
  SettingsView,
  UrgeView,
} from './views/InsightsReflectSettings';
import { TimeBlockingView } from './views/TimeBlockingView';
import { TodayView } from './views/TodayView';

const GROWTH_META: Record<GrowthHubId, { title: string; subtitle: string }> = {
  domains: { title: 'Domains', subtitle: 'Life wheel & baseline cues' },
  systems: { title: 'Life Systems', subtitle: 'Repeatable methods & fallbacks' },
  things_learned: { title: 'Things I Learned', subtitle: 'Principles & retrieval deck' },
  roadmap: { title: 'Roadmap', subtitle: '30d, 90d & yearly milestones' },
  mindmap: { title: 'Mind Map', subtitle: 'Visual habit & skill tree' },
  body: { title: 'Calisthenics', subtitle: 'Strength progressions & sets' },
  studio: { title: 'Transformation', subtitle: 'Focus cycles & balance' },
  lab: { title: 'Progression Lab', subtitle: 'Targets, wellbeing & impact' },
  recall: { title: 'Feynman Recall', subtitle: 'Spaced repetition review' },
  library: { title: 'Library', subtitle: 'Books & reading sessions' },
  exploration: { title: 'Explorations', subtitle: 'Experiments & 7-day pilots' },
  compounding: { title: 'Compounding', subtitle: 'Long-term habit slope' },
  virtues: { title: 'Franklin Virtues', subtitle: '13 daily character checks' },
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
      return { title: 'Reflect & Journal', subtitle: 'Daily notes, reviews & mood', navGroup: 'insights' as const };
    case 'urge':
      return { title: 'Urge Surfing', subtitle: 'Wave timer & calm recovery', navGroup: 'insights' as const };
    case 'reminders':
      return { title: 'Alarms & Reminders', subtitle: 'Schedules & alarm reliability', navGroup: 'today' as const };
    case 'settings':
      return { title: 'Settings', subtitle: 'Themes, security & backups', navGroup: 'today' as const };
    case 'plugins':
    case 'plugin_editor':
    case 'plugin_detail':
      return { title: 'Plugins & Add-ons', subtitle: 'Offline declarative bundles', navGroup: 'today' as const };
  }
}

const NativeShell: React.FC = () => {
  const {
    state,
    toast,
    dismissToast,
    setThemePersonalization,
    toggleMvdMode,
  } = useAppStore();

  const [viewportMode, setViewportMode] = useState<'phone' | 'wide'>('phone');
  const [route, setRoute] = useState<SanctuaryRouteId>('today');
  const [navStack, setNavStack] = useState<Array<{ route: SanctuaryRouteId; hub: GrowthHubId }>>([]);
  const [growthHub, setGrowthHub] = useState<GrowthHubId>('systems');
  const [tbMode, setTbMode] = useState<TimeBlockingModeId>('plan');

  // Native Modals & Header Tools Menu
  const [moreOpen, setMoreOpen] = useState(false);
  const [speedDialOpen, setSpeedDialOpen] = useState(false);
  const [breathOpen, setBreathOpen] = useState(false);
  const [assistantOpen, setAssistantOpen] = useState(false);
  const [backupOpen, setBackupOpen] = useState(false);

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
  const nowStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  return (
    <div className="min-h-screen bg-[#18181b] px-2 py-3 text-[var(--text)] sm:px-4 sm:py-5">
      {/* Outer Preview Studio Strip (Outside the Native App Device Frame) */}
      <div className="mx-auto mb-3 flex max-w-[920px] flex-wrap items-center justify-between gap-2 rounded-xl border border-white/10 bg-[#222226] px-3 py-2 text-xs text-zinc-200">
        <div className="flex items-center gap-2">
          <span className="font-mono-num rounded bg-white/10 px-2 py-0.5 text-[10px] font-bold tracking-wider text-amber-300">
            NATIVE PREVIEW
          </span>
          <span className="font-mono-num text-[11px] text-zinc-400">
            Route: {route.toUpperCase()}
            {route === 'growth' ? ` · ${growthHub.toUpperCase()}` : ''}
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          <div className="flex rounded-lg bg-black/35 p-0.5">
            <button
              type="button"
              onClick={() => setViewportMode('phone')}
              className={`flex items-center gap-1 rounded-md px-2.5 py-1 text-[11px] font-semibold ${
                viewportMode === 'phone' ? 'bg-white text-zinc-950' : 'text-zinc-300'
              }`}
            >
              <Smartphone className="h-3.5 w-3.5" /> Phone (M31s)
            </button>
            <button
              type="button"
              onClick={() => setViewportMode('wide')}
              className={`flex items-center gap-1 rounded-md px-2.5 py-1 text-[11px] font-semibold ${
                viewportMode === 'wide' ? 'bg-white text-zinc-950' : 'text-zinc-300'
              }`}
            >
              <Monitor className="h-3.5 w-3.5" /> Wide (900px)
            </button>
          </div>

          <select
            aria-label="Theme preset preview"
            value={state.themePersonalization.presetId}
            onChange={(e) => setThemePersonalization({ presetId: e.target.value as ThemePresetId })}
            className="h-7 rounded-lg border border-white/15 bg-black/35 px-2 text-[11px] text-zinc-100"
          >
            <option value="ink_ember_default">Ink & Ember</option>
            <option value="editorial_paper">Editorial Paper</option>
            <option value="nordic_slate">Nordic Slate</option>
            <option value="solaris_warmth">Solaris Warmth</option>
            <option value="compact_grid">Compact Grid</option>
          </select>
        </div>
      </div>

      {/* ==================== ANDROID DEVICE FRAME (Galaxy M31s 412px OR Wide 900px) ==================== */}
      <div
        className={`relative mx-auto flex flex-col overflow-hidden bg-[var(--bg)] text-[var(--text)] shadow-2xl transition-all duration-200 ${
          viewportMode === 'phone'
            ? 'h-[820px] max-h-[86vh] w-full max-w-[412px] rounded-[30px] border-[6px] border-zinc-800'
            : 'h-[840px] max-h-[86vh] w-full max-w-[900px] rounded-[22px] border-[4px] border-zinc-800'
        }`}
      >
        {/* Simulated Compact Android Status Bar */}
        <div className="flex h-6 shrink-0 items-center justify-between bg-[var(--bg)] px-5 font-mono-num text-[10px] font-semibold text-[var(--text-2)]">
          <span>{nowStr}</span>
          <span className="h-2 w-2 rounded-full bg-zinc-800/40" aria-hidden="true" />
          <span>OFFLINE · M31s</span>
        </div>

        {/* EXACT NATIVE SanctuaryHeaderBar */}
        <header className="relative z-20 shrink-0 px-3 pt-1.5 pb-1">
          <div className="flex items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3 py-2">
            {/* Left: Brand OR Back + Title/Subtitle */}
            {route === 'today' ? (
              <div className="min-w-0 flex-1 pl-1">
                <h1 className="font-display truncate text-lg font-medium text-[var(--text)]">
                  {screenMeta.title}
                </h1>
              </div>
            ) : (
              <div className="flex min-w-0 flex-1 items-center gap-2">
                <button
                  type="button"
                  onClick={handleBack}
                  aria-label="Back"
                  className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <div className="min-w-0 flex-1">
                  <h1 className="font-display truncate text-base font-medium leading-tight text-[var(--text)]">
                    {screenMeta.title}
                  </h1>
                  <p className="truncate text-[11px] text-[var(--text-2)]">{screenMeta.subtitle}</p>
                </div>
              </div>
            )}

            {/* Right: Exact Native 4-button Cluster [Shield | Bell(Badge) | Sun/Moon | ···] */}
            <div className="flex shrink-0 items-center gap-1.5">
              <button
                type="button"
                onClick={toggleMvdMode}
                title="Minimum Viable Day / Low-Energy toggle"
                className={`flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border ${
                  lowEnergyOrMvdOn
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                <Shield className="h-4 w-4" />
              </button>

              <button
                type="button"
                onClick={() => navigateTo('reminders')}
                title="Alarms & Reminders"
                className={`relative flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border ${
                  route === 'reminders'
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                <Bell className="h-4 w-4" />
                {activeReminderCount > 0 && (
                  <span className="absolute right-0.5 top-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-[var(--ember)] font-mono-num text-[9px] font-bold text-[var(--on-ember)]">
                    {activeReminderCount > 9 ? '9+' : activeReminderCount}
                  </span>
                )}
              </button>

              <button
                type="button"
                onClick={() =>
                  setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
                }
                title="Toggle Light / Dark"
                className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]"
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
                title="Tools & Settings"
                className={`flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border ${
                  moreOpen
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                <MoreHorizontal className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Native DropdownMenu ("Tools & Settings") */}
          {moreOpen && (
            <div className="absolute right-3 top-16 z-40 w-64 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] p-1.5 shadow-xl">
              <p className="px-3 py-1.5 text-[11px] font-semibold text-[var(--text-2)]">
                Tools & Settings
              </p>
              <div className="my-1 h-px bg-[var(--line)]" />
              {[
                {
                  icon: Settings,
                  title: 'Settings & Controls',
                  sub: 'Appearance, backups & defaults',
                  onClick: () => navigateTo('settings'),
                },
                {
                  icon: Shield,
                  title: lowEnergyOrMvdOn ? 'Exit Low-Energy / MVD' : 'Low-Energy / MVD Mode',
                  sub: 'Essential items & smaller daily actions',
                  onClick: () => {
                    toggleMvdMode();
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
                  icon: Bot,
                  title: 'Offline Assistant',
                  sub: 'Local schedule & note lookup',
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
        </header>

        {/* SCROLLABLE NATIVE SCREEN BODY */}
        <main
          className="flex-1 overflow-y-auto px-3.5 py-2.5"
          onClick={() => moreOpen && setMoreOpen(false)}
        >
          {route === 'today' && (
            <TodayView
              onNavigate={(r, h, m) => navigateTo(r, h, m)}
              onOpenBreathPacer={() => setBreathOpen(true)}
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
            />
          )}
          {route === 'insights' && (
            <InsightsView
              onNavigate={(r) => navigateTo(r)}
              onOpenBackupHub={() => setBackupOpen(true)}
            />
          )}
          {route === 'reflect' && (
            <ReflectView
              onNavigate={(r) => navigateTo(r)}
              onOpenBreathPacer={() => setBreathOpen(true)}
            />
          )}
          {route === 'urge' && <UrgeView onOpenBreathPacer={() => setBreathOpen(true)} />}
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
        </main>

        {/* Native Floating Toast Banner above Bottom Bar */}
        {toast && (
          <div className="pointer-events-auto mx-3 mb-2 flex items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] px-3.5 py-2 shadow-lg">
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

        {/* EXACT NATIVE SanctuaryBottomBar: [ Home | Time Block | (+) FAB | Systems | Insights ] */}
        <footer className="relative z-20 shrink-0 border-t border-[var(--line)] bg-[var(--surface)] px-2 pb-2 pt-1">
          <div className="grid grid-cols-5 items-center">
            {[
              { id: 'today' as const, group: 'today' as const, label: 'Home', icon: CalendarCheck },
              { id: 'timeblocking' as const, group: 'timeblocking' as const, label: 'Time Block', icon: Clock },
              null,
              { id: 'growth' as const, group: 'growth' as const, label: 'Systems', icon: Sprout },
              { id: 'insights' as const, group: 'insights' as const, label: 'Insights', icon: BarChart3 },
            ].map((item) => {
              if (!item) {
                return (
                  <div key="fab" className="relative -mt-4 flex justify-center">
                    <button
                      type="button"
                      onClick={() => setSpeedDialOpen(true)}
                      aria-label="Quick Action Speed Dial"
                      className="flex h-12 w-12 items-center justify-center rounded-full border-2 border-[var(--surface)] bg-[var(--primary)] text-[var(--on-primary)] shadow-md active:scale-95"
                    >
                      <Plus className="h-5 w-5" />
                    </button>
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
                  className="relative flex min-h-[48px] flex-col items-center justify-center gap-0.5 rounded-[var(--radius-ctrl)] py-1"
                >
                  {selected && (
                    <span className="absolute top-0 h-[2px] w-5 rounded-full bg-[var(--ember)]" />
                  )}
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
      </div>

      {/* Native Modals & Tools */}
      <SpeedDialAndCaptureModal
        open={speedDialOpen}
        onClose={() => setSpeedDialOpen(false)}
        onNavigate={(r, h) => navigateTo(r, h)}
        onOpenBreathPacer={() => setBreathOpen(true)}
      />
      <BreathPacerModal open={breathOpen} onClose={() => setBreathOpen(false)} />
      <OfflineAssistantModal
        open={assistantOpen}
        onClose={() => setAssistantOpen(false)}
        onNavigate={(r, h) => navigateTo(r, h)}
      />
      <BackupHubModal open={backupOpen} onClose={() => setBackupOpen(false)} />
    </div>
  );
};

export const App: React.FC = () => (
  <AppProvider>
    <NativeShell />
  </AppProvider>
);

export default App;
