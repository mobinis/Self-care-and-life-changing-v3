import React, { useState } from 'react';
import {
  Info,
  Monitor,
  Moon,
  Smartphone,
  Sun,
  X,
} from 'lucide-react';
import type { GrowthHubId, SanctuaryRouteId, ThemePresetId } from '../types';
import {
  ANDROID_VIEWPORT_PRESETS,
  PLATFORM_CAPABILITY_MATRIX,
  ROUTE_FIDELITY_MAP,
  formatPreviewBuildIdentity,
  resolveFidelityBadgeLabel,
  type FidelityTier,
  type ViewportPreset,
} from '../utils/previewFidelity';

export interface PreviewInspectorProps {
  route: SanctuaryRouteId;
  growthHub: GrowthHubId;
  viewportId: ViewportPreset['id'];
  customWidth: number;
  customHeight: number;
  fontScale: number;
  showSystemBars: boolean;
  isDarkMode: boolean;
  themePreset: ThemePresetId;
  onChangeViewport: (id: ViewportPreset['id']) => void;
  onChangeCustomSize: (width: number, height: number) => void;
  onChangeFontScale: (scale: number) => void;
  onToggleSystemBars: () => void;
  onToggleDarkMode: () => void;
  onChangeThemePreset: (preset: ThemePresetId) => void;
}

const THEME_OPTIONS: Array<{ id: ThemePresetId; label: string }> = [
  { id: 'ink_ember_default', label: 'Warm Editorial' },
  { id: 'editorial_paper', label: 'Editorial Paper' },
  { id: 'compact_grid', label: 'Compact Grid' },
  { id: 'nordic_slate', label: 'Nordic Slate' },
  { id: 'solaris_warmth', label: 'Solaris Warmth' },
];

function tierToneClass(tier: FidelityTier): string {
  switch (tier) {
    case 'shared-code':
      return 'border-[var(--ok)]/40 bg-[var(--ok-soft)] text-[var(--ok)]';
    case 'simulated':
      return 'border-[var(--warn)]/45 bg-[var(--warn-soft)] text-[var(--warn)]';
    case 'unavailable':
      return 'border-[var(--danger)]/40 bg-[var(--danger-soft)] text-[var(--danger)]';
    case 'native':
      return 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]';
  }
}

export const PreviewInspectorBar: React.FC<PreviewInspectorProps> = ({
  route,
  viewportId,
  customWidth,
  customHeight,
  fontScale,
  showSystemBars,
  isDarkMode,
  themePreset,
  onChangeViewport,
  onChangeCustomSize,
  onChangeFontScale,
  onToggleSystemBars,
  onToggleDarkMode,
  onChangeThemePreset,
}) => {
  const [matrixOpen, setMatrixOpen] = useState(false);
  const identity = __CAIRN_BUILD_IDENTITY__;
  const identityLine = formatPreviewBuildIdentity(identity);
  const routeFidelity = ROUTE_FIDELITY_MAP[route];

  return (
    <>
      <div
        data-testid="preview-inspector-bar"
        className="sticky top-0 z-40 border-b border-[var(--line-strong)] bg-[var(--surface-sunken)]/95 text-[var(--text)] backdrop-blur-md"
      >
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-2 px-3 py-1.5 text-[11px] sm:px-4">
          {/* Left: Honest fidelity status + live build identity */}
          <div className="flex min-w-0 flex-wrap items-center gap-2">
            <span
              className={`inline-flex shrink-0 items-center gap-1 rounded-[var(--radius-small)] border px-1.5 py-0.5 font-semibold ${tierToneClass(
                routeFidelity.tier
              )}`}
              title="Web companion preview is a React simulation, not native Android Jetpack Compose."
            >
              {resolveFidelityBadgeLabel(routeFidelity.tier)}
            </span>
            <span className="truncate font-mono-num text-[10px] text-[var(--text-2)]" title={identity.appKind}>
              {identityLine}
            </span>
            <button
              type="button"
              onClick={() => setMatrixOpen(true)}
              className="inline-flex min-h-[36px] shrink-0 items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1 text-[10px] font-medium text-[var(--text-2)] hover:border-[var(--ember)] hover:text-[var(--text)]"
            >
              <Info className="h-3 w-3" />
              Fidelity
            </button>
          </div>

          {/* Right: Viewport, dimensions, font scale, preset, theme */}
          <div className="flex flex-wrap items-center gap-1.5">
            <label className="flex items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5">
              {viewportId === 'full' ? (
                <Monitor className="h-3 w-3 text-[var(--text-2)]" />
              ) : (
                <Smartphone className="h-3 w-3 text-[var(--ember-text)]" />
              )}
              <span className="sr-only">Viewport preset</span>
              <select
                aria-label="Preview viewport preset"
                value={viewportId}
                onChange={(e) => onChangeViewport(e.target.value as ViewportPreset['id'])}
                className="bg-transparent text-[11px] font-medium text-[var(--text)] focus:outline-none"
              >
                {ANDROID_VIEWPORT_PRESETS.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.label}
                  </option>
                ))}
              </select>
            </label>

            {viewportId === 'custom' && (
              <div className="flex items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 font-mono-num">
                <input
                  type="number"
                  aria-label="Custom viewport width"
                  min={320}
                  max={1440}
                  value={customWidth}
                  onChange={(e) =>
                    onChangeCustomSize(Math.min(1440, Math.max(320, Number(e.target.value) || 390)), customHeight)
                  }
                  className="w-12 bg-transparent text-right text-[11px] focus:outline-none"
                />
                <span className="text-[var(--text-3)]">×</span>
                <input
                  type="number"
                  aria-label="Custom viewport height"
                  min={560}
                  max={1200}
                  value={customHeight}
                  onChange={(e) =>
                    onChangeCustomSize(customWidth, Math.min(1200, Math.max(560, Number(e.target.value) || 844)))
                  }
                  className="w-12 bg-transparent text-right text-[11px] focus:outline-none"
                />
              </div>
            )}

            {viewportId !== 'full' && (
              <button
                type="button"
                onClick={onToggleSystemBars}
                className={`rounded-[var(--radius-small)] border px-1.5 py-0.5 text-[10px] font-medium ${
                  showSystemBars
                    ? 'border-[var(--ember)]/50 bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
                }`}
              >
                Bars
              </button>
            )}

            <label className="hidden items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 sm:flex">
              <span className="text-[10px] text-[var(--text-2)]">Font</span>
              <select
                aria-label="Preview font scale"
                value={fontScale.toFixed(2)}
                onChange={(e) => onChangeFontScale(Number(e.target.value) || 1)}
                className="bg-transparent font-mono-num text-[11px] font-medium text-[var(--text)] focus:outline-none"
              >
                <option value="0.85">0.85×</option>
                <option value="1.00">1.0×</option>
                <option value="1.15">1.15×</option>
                <option value="1.30">1.3×</option>
                <option value="1.60">1.6×</option>
              </select>
            </label>

            <label className="hidden items-center rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 md:flex">
              <span className="sr-only">Theme preset</span>
              <select
                aria-label="Preview theme preset"
                value={themePreset}
                onChange={(e) => onChangeThemePreset(e.target.value as ThemePresetId)}
                className="bg-transparent text-[11px] font-medium text-[var(--text)] focus:outline-none"
              >
                {THEME_OPTIONS.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.label}
                  </option>
                ))}
              </select>
            </label>

            <button
              type="button"
              onClick={onToggleDarkMode}
              aria-label="Toggle preview light or dark theme"
              className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] text-[var(--text)] hover:border-[var(--ember)]"
            >
              {isDarkMode ? <Sun className="h-3.5 w-3.5" /> : <Moon className="h-3.5 w-3.5" />}
            </button>
          </div>
        </div>
      </div>

      {/* Fidelity Matrix & Android Difference Modal */}
      {matrixOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Preview fidelity matrix"
          onClick={() => setMatrixOpen(false)}
        >
          <div
            className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface)] p-5 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-3 flex items-start justify-between gap-3">
              <div>
                <h2 className="font-display text-lg font-semibold text-[var(--text)]">
                  Preview Fidelity &amp; Build Identity
                </h2>
                <p className="mt-0.5 text-xs text-[var(--text-2)]">
                  This live preview runs the <strong>React web companion</strong> with synced{' '}
                  <code>Color.kt</code> tokens — it is <strong>not</strong> the native Android Jetpack Compose binary.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setMatrixOpen(false)}
                aria-label="Close fidelity matrix"
                className="flex h-8 w-8 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="mb-4 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-3 font-mono-num text-[11px] text-[var(--text)]">
              <div>{identity.appKind}</div>
              <div className="mt-1 text-[var(--text-2)]">
                Version: {identity.versionName} · Git: {identity.gitSha} · Source Hash: {identity.sourceHash}
              </div>
              <div className="text-[var(--text-2)]">
                Run ID: {identity.buildRunId} · Built: {identity.buildTimeUtc}
                {identity.debugMarker ? ` · Marker: ${identity.debugMarker}` : ''}
              </div>
            </div>

            <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-[var(--text-2)]">
              Platform Capabilities
            </h3>
            <div className="space-y-2">
              {PLATFORM_CAPABILITY_MATRIX.map((item) => (
                <div
                  key={item.key}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-raised)] p-2.5"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-semibold text-[var(--text)]">{item.label}</span>
                    <span
                      className={`shrink-0 rounded-[var(--radius-small)] border px-1.5 py-0.5 text-[10px] font-semibold ${tierToneClass(
                        item.tier
                      )}`}
                    >
                      {resolveFidelityBadgeLabel(item.tier)}
                    </span>
                  </div>
                  <p className="mt-1 text-[11px] text-[var(--text-2)]">{item.summary}</p>
                  <p className="mt-0.5 text-[11px] text-[var(--text-3)]">
                    Android gap: {item.androidDifference}
                  </p>
                </div>
              ))}
            </div>

            <h3 className="mb-2 mt-4 text-xs font-semibold uppercase tracking-wide text-[var(--text-2)]">
              Previewable Routes
            </h3>
            <div className="grid gap-2 sm:grid-cols-2">
              {Object.values(ROUTE_FIDELITY_MAP).map((entry) => (
                <div
                  key={entry.key}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-raised)] p-2.5"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-medium text-[var(--text)]">{entry.label}</span>
                    <span
                      className={`shrink-0 rounded-[var(--radius-small)] border px-1.5 py-0.5 text-[10px] font-semibold ${tierToneClass(
                        entry.tier
                      )}`}
                    >
                      {resolveFidelityBadgeLabel(entry.tier)}
                    </span>
                  </div>
                  <p className="mt-1 text-[10px] text-[var(--text-3)]">{entry.androidDifference}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </>
  );
};
