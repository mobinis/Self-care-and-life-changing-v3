import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  BarChart3,
  Bell,
  Bot,
  Compass,
  Dumbbell,
  Landmark,
  Lock,
  Puzzle,
  Settings,
  Shield,
  Sparkles,
  User,
} from 'lucide-react';
import { formatMinor, buildMoneyOverviewSummary, sanitizeMoneyPillarState } from '../engines/moneyPillarEngine';
import { todayStr } from '../engines/scienceAndSky';
import { computeWholeLifePortfolioSummary } from '../engines/wholeLifeEngine';
import { useAppStore } from '../store/AppStore';
import type {
  GrowthHubId,
  SanctuaryRouteId,
  TimeBlockingModeId,
  YouSectionId,
} from '../types';
import { GrowthView } from './GrowthView';
import { InsightsView, SettingsView } from './InsightsReflectSettings';
import { MoneyView } from './MoneyView';

const YOU_SECTIONS: Array<{
  id: YouSectionId;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'overview', label: 'Profile & Domains', shortLabel: 'Profile', icon: User },
  { id: 'insights', label: 'Insights', shortLabel: 'Insights', icon: BarChart3 },
  { id: 'money', label: 'Money & Ventures', shortLabel: 'Money', icon: Landmark },
  { id: 'body', label: 'Body & Virtues', shortLabel: 'Body', icon: Dumbbell },
  { id: 'settings', label: 'Settings & Tools', shortLabel: 'Settings', icon: Settings },
];

export const YouView: React.FC<{
  section: YouSectionId;
  onChangeSection: (s: YouSectionId) => void;
  bodyMode: 'body' | 'virtues';
  onChangeBodyMode: (m: 'body' | 'virtues') => void;
  onChangeGrowthHub: (h: GrowthHubId) => void;
  onNavigate: (
    route: SanctuaryRouteId,
    hub?: GrowthHubId,
    tbMode?: TimeBlockingModeId
  ) => void;
  onOpenBackupHub: () => void;
  onOpenRewardStore: () => void;
}> = ({
  section,
  onChangeSection,
  bodyMode,
  onChangeBodyMode,
  onChangeGrowthHub,
  onNavigate,
  onOpenBackupHub,
  onOpenRewardStore,
}) => {
  const {
    state,
    updateProfileSettings,
    toggleMvdMode,
    showToast,
  } = useAppStore();

  const today = todayStr();
  const [nameDraft, setNameDraft] = useState(state.profileName);
  const [statementDraft, setStatementDraft] = useState(state.coreStatement);
  const [moneyWorkspaceExpanded, setMoneyWorkspaceExpanded] = useState(false);

  const wlSummary = useMemo(() => computeWholeLifePortfolioSummary(state, Date.now()), [state]);
  const mp = useMemo(() => sanitizeMoneyPillarState(state.moneyPillar), [state.moneyPillar]);
  const moneySummary = useMemo(() => buildMoneyOverviewSummary(state, today), [state, today]);
  const primaryCurrencySummary = moneySummary.currencySummaries.find(
    (c) => c.currencyCode === moneySummary.primaryCurrency
  );
  const activeReminderCount = state.reminders.filter((r) => r.enabled).length;

  return (
    <div className="space-y-4">
      {/* Workspace Header & Section Navigation */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="min-w-0">
            <h1 className="font-display text-lg font-semibold tracking-tight text-[var(--text)]">
              You · {state.profileName}
            </h1>
            <p className="mt-0.5 text-xs text-[var(--text-2)]">{state.coreStatement}</p>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            <button
              type="button"
              onClick={toggleMvdMode}
              className={`flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
                state.mvdModeEnabled || state.lowEnergyMode
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]'
              }`}
            >
              <Shield className="h-3.5 w-3.5" />
              {state.mvdModeEnabled || state.lowEnergyMode ? 'Low-Energy Active' : 'Standard Pace'}
            </button>
          </div>
        </div>

        <div
          role="tablist"
          aria-label="You sections"
          className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-5"
        >
          {YOU_SECTIONS.map((item) => {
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

      {/* SECTION A: PROFILE & WHOLE-LIFE OVERVIEW */}
      {section === 'overview' && (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
          {/* Personal Profile & Direction */}
          <section className="cairn-card space-y-3 lg:col-span-5">
            <h2 className="text-sm font-semibold text-[var(--text)]">
              Personal Profile &amp; Preferences
            </h2>
            <div className="space-y-2.5">
              <div>
                <label className="text-[11px] font-medium text-[var(--text-2)]">Display Name</label>
                <input
                  type="text"
                  value={nameDraft}
                  onChange={(e) => setNameDraft(e.target.value)}
                  className="mt-1 min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-medium text-[var(--text-2)]">Core Direction Statement</label>
                <input
                  type="text"
                  value={statementDraft}
                  onChange={(e) => setStatementDraft(e.target.value)}
                  className="mt-1 min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
              </div>
              <button
                type="button"
                onClick={() => {
                  updateProfileSettings({
                    profileName: nameDraft.trim() || state.profileName,
                    coreStatement: statementDraft.trim() || state.coreStatement,
                  });
                  showToast('Profile updated');
                }}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                Save Profile
              </button>
            </div>

            <div className="cairn-sunken space-y-1 p-3 text-xs">
              <p className="font-semibold text-[var(--text)]">Current Cycle &amp; Pace</p>
              <p className="text-[var(--text-2)]">Sprint: {state.sprintTitle}</p>
              <p className="font-mono-num text-[11px] text-[var(--text-3)]">
                XP caps {state.dailyXpSoftCap}/{state.dailyXpHardCap} · {state.coins} coins · {state.restDayShields} rest shields
              </p>
            </div>
          </section>

          {/* Whole-Life Domain Snapshot + Clear Separation from App Tools */}
          <div className="space-y-4 lg:col-span-7">
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Compass className="h-4 w-4 text-[var(--ember-text)]" />
                  <h2 className="text-sm font-semibold text-[var(--text)]">
                    Whole-Life Evidence Overview ({wlSummary.avgEvidenceIndexPct}%)
                  </h2>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('learn', 'domains')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  Open 16 Domains →
                </button>
              </div>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {(['body', 'mind', 'craft', 'life'] as const).map((grp) => {
                  const items = wlSummary.domains.filter((d) => d.domain.pillarGroup === grp);
                  const avg =
                    items.length === 0
                      ? 0
                      : Math.round(items.reduce((s, d) => s + d.evidenceIndexPct, 0) / items.length);
                  return (
                    <div key={grp} className="cairn-sunken p-3">
                      <div className="flex items-center justify-between text-xs">
                        <span className="font-semibold uppercase text-[var(--text)]">{grp}</span>
                        <span className="font-mono-num font-semibold text-[var(--ember-text)]">
                          {avg}%
                        </span>
                      </div>
                      <p className="mt-1 text-[11px] text-[var(--text-2)]">
                        {items.map((d) => d.domain.shortTitle).join(' · ')}
                      </p>
                    </div>
                  );
                })}
              </div>
            </section>

            {/* Quick Access Across Personal & Configuration Areas */}
            <section className="cairn-card space-y-2.5">
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Personal &amp; App Areas
              </h2>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <button
                  type="button"
                  onClick={() => onChangeSection('insights')}
                  className="cairn-sunken flex items-center justify-between p-3 text-left hover:border-[var(--ember)]"
                >
                  <div>
                    <p className="text-xs font-semibold text-[var(--text)]">Insights &amp; Heatmap</p>
                    <p className="text-[11px] text-[var(--text-2)]">Radar, adherence &amp; themes</p>
                  </div>
                  <ArrowRight className="h-3.5 w-3.5 text-[var(--text-3)]" />
                </button>
                <button
                  type="button"
                  onClick={() => onChangeSection('money')}
                  className="cairn-sunken flex items-center justify-between p-3 text-left hover:border-[var(--ember)]"
                >
                  <div>
                    <p className="text-xs font-semibold text-[var(--text)]">Money &amp; Ventures</p>
                    <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                      {primaryCurrencySummary
                        ? formatMinor(
                            primaryCurrencySummary.liquidCashMinor,
                            primaryCurrencySummary.currencyCode,
                            mp.privacyMasked,
                            true
                          )
                        : mp.primaryCurrencyCode}{' '}
                      · {moneySummary.activeVenturesCount} active
                    </p>
                  </div>
                  <ArrowRight className="h-3.5 w-3.5 text-[var(--text-3)]" />
                </button>
                <button
                  type="button"
                  onClick={() => onChangeSection('body')}
                  className="cairn-sunken flex items-center justify-between p-3 text-left hover:border-[var(--ember)]"
                >
                  <div>
                    <p className="text-xs font-semibold text-[var(--text)]">Body &amp; Character</p>
                    <p className="text-[11px] text-[var(--text-2)]">Calisthenics &amp; Franklin Virtues</p>
                  </div>
                  <ArrowRight className="h-3.5 w-3.5 text-[var(--text-3)]" />
                </button>
                <button
                  type="button"
                  onClick={() => onChangeSection('settings')}
                  className="cairn-sunken flex items-center justify-between p-3 text-left hover:border-[var(--ember)]"
                >
                  <div>
                    <p className="text-xs font-semibold text-[var(--text)]">Settings, Alarms, AI &amp; Backups</p>
                    <p className="text-[11px] text-[var(--text-2)]">Configuration &amp; extensions</p>
                  </div>
                  <ArrowRight className="h-3.5 w-3.5 text-[var(--text-3)]" />
                </button>
              </div>
            </section>
          </div>
        </div>
      )}

      {/* SECTION B: INSIGHTS & ANALYTICS */}
      {section === 'insights' && (
        <InsightsView
          onNavigate={(r) => onNavigate(r)}
          onOpenBackupHub={onOpenBackupHub}
          onOpenRewardStore={onOpenRewardStore}
        />
      )}

      {/* SECTION C: MONEY & VENTURES */}
      {section === 'money' && (
        <div className="space-y-3">
          <section className="cairn-card flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Money &amp; Venture Overview
              </h2>
              <p className="font-mono-num mt-0.5 text-xs text-[var(--text-2)]">
                {primaryCurrencySummary
                  ? formatMinor(
                      primaryCurrencySummary.liquidCashMinor,
                      primaryCurrencySummary.currencyCode,
                      mp.privacyMasked,
                      true
                    )
                  : mp.primaryCurrencyCode}{' '}
                · {moneySummary.activeVenturesCount}/{moneySummary.maxActiveVentures} ventures ·{' '}
                {moneySummary.lessonsCompletedCount}/{moneySummary.totalLessonsCount} lessons
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setMoneyWorkspaceExpanded((v) => !v)}
                className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
              >
                {moneyWorkspaceExpanded ? 'Collapse Ledger' : 'Show Full Ledger Here'}
              </button>
              <button
                type="button"
                onClick={() => onNavigate('money')}
                className="flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                Open Dedicated View <ArrowRight className="h-3.5 w-3.5" />
              </button>
            </div>
          </section>
          {moneyWorkspaceExpanded && <MoneyView />}
        </div>
      )}

      {/* SECTION D: BODY (CALISTHENICS) & FRANKLIN VIRTUES */}
      {section === 'body' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3.5 py-2.5">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
              <span className="text-xs font-semibold text-[var(--text)]">
                Movement Strength &amp; Daily Character Review
              </span>
            </div>
            <div className="flex gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
              <button
                type="button"
                onClick={() => onChangeBodyMode('body')}
                className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                  bodyMode === 'body'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)]'
                }`}
              >
                Calisthenics ({state.calisthenicsExercises.length})
              </button>
              <button
                type="button"
                onClick={() => onChangeBodyMode('virtues')}
                className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                  bodyMode === 'virtues'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)]'
                }`}
              >
                Franklin Virtues
              </button>
            </div>
          </div>

          <GrowthView
            hub={bodyMode}
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
          />
        </div>
      )}

      {/* SECTION E: APP SETTINGS, REMINDERS, AI HUB, PLUGINS, URGE SURFING & BACKUPS */}
      {section === 'settings' && (
        <div className="space-y-4">
          <section className="cairn-card space-y-2.5">
            <div>
              <h2 className="text-sm font-semibold text-[var(--text)]">
                App Configuration &amp; Tools
              </h2>
              <p className="text-[11px] text-[var(--text-2)]">
                System tools kept clearly separated from your personal profile and life areas
              </p>
            </div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
              {[
                {
                  label: `Alarms & Reminders (${activeReminderCount})`,
                  sub: 'Schedule UI preview (OS alarms are Android-only)',
                  icon: Bell,
                  onClick: () => onNavigate('reminders'),
                },
                {
                  label: 'AI Hub & Harness V3',
                  sub: 'Offline prompt packager & proposal diffs',
                  icon: Bot,
                  onClick: () => onNavigate('ai_hub'),
                },
                {
                  label: `Plugins & .cxext (${state.plugins.length})`,
                  sub: 'Declarative offline extensions',
                  icon: Puzzle,
                  onClick: () => onNavigate('plugins'),
                },
                {
                  label: 'Urge Surfing & Anti-Goals',
                  sub: 'Wave timer & protective boundaries',
                  icon: Shield,
                  onClick: () => onNavigate('urge'),
                },
                {
                  label: 'Export & JSON Backups',
                  sub: 'Download or restore localStorage state',
                  icon: Lock,
                  onClick: onOpenBackupHub,
                },
              ].map((tool) => {
                const Icon = tool.icon;
                return (
                  <button
                    key={tool.label}
                    type="button"
                    onClick={tool.onClick}
                    className="cairn-sunken flex items-center justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                  >
                    <div className="flex min-w-0 items-center gap-2.5">
                      <Icon className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                      <div className="min-w-0">
                        <p className="truncate text-xs font-semibold text-[var(--text)]">{tool.label}</p>
                        <p className="truncate text-[10px] text-[var(--text-2)]">{tool.sub}</p>
                      </div>
                    </div>
                    <ArrowRight className="h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" />
                  </button>
                );
              })}
            </div>
          </section>

          <SettingsView
            onNavigate={(r) => onNavigate(r)}
            onOpenBackupHub={onOpenBackupHub}
          />
        </div>
      )}
    </div>
  );
};
