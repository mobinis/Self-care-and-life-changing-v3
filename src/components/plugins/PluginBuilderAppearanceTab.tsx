import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  BellOff,
  CheckCircle2,
  Eye,
  Palette,
  Play,
  Plus,
  Sparkles,
  Trash2,
  Type,
  Watch,
} from 'lucide-react';
import {
  ALLOWLISTED_FONT_STACKS,
  auditAndApplyThemePack,
  BUILTIN_AUDIO_PACK,
  BUILTIN_FONT_PACKS,
  BUILTIN_MOTION_PACKS,
  BUILTIN_THEME_PACKS,
  BUILTIN_WATCH_DIAL_CATALOG,
  previewAudioToneSafe,
  validateFontPack,
} from '../../plugins/pluginAppearanceEngine';
import type {
  EditorDraftDocument,
  PluginAppearancePackBundle,
  PluginFontPack,
  WatchDialPreset,
} from '../../plugins/pluginSchema';

const DISPLAY_FONT_OPTIONS: ReadonlyArray<PluginFontPack['displayFont']> = [
  'system-sans',
  'inter',
  'serif-editorial',
  'mono-tabular',
  'rounded-humanist',
];

interface PluginBuilderAppearanceTabProps {
  draft: EditorDraftDocument;
  onUpdateAppearancePack: (nextPack: PluginAppearancePackBundle | undefined) => void;
  onShowFeedback: (msg: string) => void;
}

const DIAL_LAYOUT_OPTIONS: Array<{ id: WatchDialPreset['layout']; label: string }> = [
  { id: 'minimal_ring', label: 'Minimal Ring' },
  { id: 'focus_arc', label: 'Focus Arc' },
  { id: 'circadian_quadrant', label: 'Circadian Quadrant' },
  { id: 'breath_cadence', label: 'Breath Cadence' },
  { id: 'ring_focus', label: 'Ring Focus' },
];

export const PluginBuilderAppearanceTab: React.FC<PluginBuilderAppearanceTabProps> = ({
  draft,
  onUpdateAppearancePack,
  onShowFeedback,
}) => {
  const pack = draft.document.appearancePack;
  const [paletteMode, setPaletteMode] = useState<'light' | 'dark'>('light');

  const themeAudit = useMemo(
    () => (pack?.themePack ? auditAndApplyThemePack(pack.themePack) : null),
    [pack?.themePack]
  );
  const fontValidation = useMemo(
    () => (pack?.fontPack ? validateFontPack(pack.fontPack) : null),
    [pack?.fontPack]
  );

  const handleEnableAppearanceBundle = () => {
    const starter: PluginAppearancePackBundle = {
      themePack: {
        ...BUILTIN_THEME_PACKS[0],
        packId: `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_theme`,
        name: `${draft.displayName || 'Custom'} Theme`,
        description: 'Offline WCAG-audited Ink & Ember palette',
      },
      fontPack: {
        ...BUILTIN_FONT_PACKS[0],
        packId: `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_font`,
        name: 'Builder Typography Pack',
      },
      motionPack: {
        ...BUILTIN_MOTION_PACKS[1],
        packId: `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_motion`,
        name: 'Gentle Motion (180ms)',
      },
      watchCatalog: [
        {
          ...BUILTIN_WATCH_DIAL_CATALOG[0],
          dialId: `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_dial_1`,
          name: `${draft.displayName || 'Calm'} Focus Dial`,
          syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
        },
      ],
    };
    onUpdateAppearancePack(starter);
    onShowFeedback('Enabled Tier-4 Appearance & Media bundle on this draft.');
  };

  const patchPack = (updater: (cur: PluginAppearancePackBundle) => PluginAppearancePackBundle) => {
    const base: PluginAppearancePackBundle = pack || {};
    onUpdateAppearancePack(updater(base));
  };

  if (!pack) {
    return (
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start gap-2.5">
          <Palette className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)] shrink-0 mt-0.5" />
          <div className="space-y-1">
            <h3 className="text-sm font-semibold text-[var(--text)]">
              Tier-4 Appearance &amp; Media Packs Authoring
            </h3>
            <p className="text-xs text-[var(--text-2)] leading-relaxed">
              Attach offline WCAG-audited themes, local font scales, reduced-motion presets,
              mindfulness audio cues (never touching alarms), and preview-only watch dials to
              this add-on package.
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={handleEnableAppearanceBundle}
          className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
        >
          <Plus className="w-4 h-4 stroke-[1.75]" />
          <span>Enable Tier-4 Appearance &amp; Media Bundle</span>
        </button>
      </section>
    );
  }

  return (
    <div className="space-y-3">
      {/* Header & Remove */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-semibold text-[var(--text)]">
            Tier-4 Appearance &amp; Media Bundle
          </h3>
          <p className="text-xs text-[var(--text-2)] tabular-nums">
            Compiles directly into document.json · Automatic capability derivation active
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            onUpdateAppearancePack(undefined);
            onShowFeedback('Removed Tier-4 Appearance & Media bundle from draft.');
          }}
          className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--danger)] inline-flex items-center gap-1.5"
        >
          <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Remove Bundle</span>
        </button>
      </section>

      {/* 1. Theme Pack Authoring */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Palette className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h4 className="text-xs font-semibold text-[var(--text)]">
              1. Theme Pack &amp; WCAG AA Live Audit
            </h4>
          </div>
          {themeAudit && (
            <span
              className={`text-[11px] font-mono px-2 py-0.5 rounded border tabular-nums inline-flex items-center gap-1 ${
                themeAudit.passedWcagAa
                  ? 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--ok)]'
                  : 'bg-[var(--danger-soft)] border-[var(--danger)]/40 text-[var(--danger)]'
              }`}
            >
              {themeAudit.passedWcagAa ? (
                <CheckCircle2 className="w-3 h-3 stroke-[1.75]" />
              ) : (
                <AlertTriangle className="w-3 h-3 stroke-[1.75]" />
              )}
              <span>{themeAudit.passedWcagAa ? 'WCAG AA PASS' : 'CONTRAST FAIL'}</span>
            </span>
          )}
        </div>

        <div className="flex flex-wrap gap-1.5">
          {BUILTIN_THEME_PACKS.map((preset) => (
            <button
              key={preset.packId}
              type="button"
              onClick={() => {
                patchPack((cur) => ({
                  ...cur,
                  themePack: {
                    ...preset,
                    packId: cur.themePack?.packId || `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_theme`,
                    name: cur.themePack?.name || preset.name,
                  },
                }));
                onShowFeedback(`Loaded "${preset.name}" palette tokens.`);
              }}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Load {preset.name}
            </button>
          ))}
        </div>

        {pack.themePack && (
          <div className="space-y-2.5">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Theme Name</span>
                <input
                  type="text"
                  value={pack.themePack.name}
                  onChange={(e) =>
                    patchPack((cur) => ({
                      ...cur,
                      themePack: cur.themePack ? { ...cur.themePack, name: e.target.value } : undefined,
                    }))
                  }
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Theme Description</span>
                <input
                  type="text"
                  value={pack.themePack.description}
                  onChange={(e) =>
                    patchPack((cur) => ({
                      ...cur,
                      themePack: cur.themePack
                        ? { ...cur.themePack, description: e.target.value }
                        : undefined,
                    }))
                  }
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>
            </div>

            <div className="flex items-center justify-between gap-2 flex-wrap pt-1">
              <span className="text-[11px] font-medium text-[var(--text-2)]">
                Edit Palette Tokens ({paletteMode === 'light' ? 'Light Paper' : 'Dark Charcoal'})
              </span>
              <div
                role="tablist"
                aria-label="Theme palette variant mode"
                className="inline-flex p-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] gap-1"
              >
                {(['light', 'dark'] as const).map((m) => (
                  <button
                    key={m}
                    type="button"
                    role="tab"
                    aria-selected={paletteMode === m}
                    onClick={() => setPaletteMode(m)}
                    className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-medium ${
                      paletteMode === m
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    {m === 'light' ? 'Light Palette' : 'Dark Palette'}
                  </button>
                ))}
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
              {(
                [
                  { key: 'bg', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Background` },
                  { key: 'surface', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Surface` },
                  { key: 'text', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Text` },
                  { key: 'text2', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Secondary Text` },
                  { key: 'primary', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Primary` },
                  { key: 'onPrimary', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} On-Primary` },
                  { key: 'ember', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Ember` },
                  { key: 'emberText', label: `${paletteMode === 'light' ? 'Light' : 'Dark'} Ember Text` },
                ] as const
              ).map(({ key, label }) => (
                <label key={`${paletteMode}_${key}`} className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--text-2)]">{label}</span>
                  <div className="flex items-center gap-1.5">
                    <span
                      aria-hidden="true"
                      className="w-6 h-6 rounded border border-[var(--line)] shrink-0"
                      style={{ backgroundColor: pack.themePack![paletteMode][key] }}
                    />
                    <input
                      type="text"
                      value={pack.themePack![paletteMode][key]}
                      onChange={(e) =>
                        patchPack((cur) => ({
                          ...cur,
                          themePack: cur.themePack
                            ? {
                                ...cur.themePack,
                                [paletteMode]: {
                                  ...cur.themePack[paletteMode],
                                  [key]: e.target.value,
                                },
                              }
                            : undefined,
                        }))
                      }
                      className="min-h-[44px] flex-1 px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)] tabular-nums"
                    />
                  </div>
                </label>
              ))}
            </div>

            {themeAudit && !themeAudit.passedWcagAa && (
              <div className="p-2.5 rounded-lg bg-[var(--danger-soft)] border border-[var(--danger)]/40 text-xs text-[var(--danger)]">
                Contrast fix needed: {themeAudit.failingReasons[0]}
              </div>
            )}
          </div>
        )}
      </section>

      {/* 2. Font Pack */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Type className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h4 className="text-xs font-semibold text-[var(--text)]">
              2. Allowlisted Font Stack &amp; Scale
            </h4>
          </div>
          {fontValidation && (
            <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
              {fontValidation.normalizedPack.scaleFactor.toFixed(2)}x
            </span>
          )}
        </div>

        {pack.fontPack && (
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <label className="flex flex-col gap-1">
              <span className="text-[11px] text-[var(--text-2)]">Display Font</span>
              <select
                value={pack.fontPack.displayFont}
                onChange={(e) =>
                  patchPack((cur) => ({
                    ...cur,
                    fontPack: cur.fontPack
                      ? { ...cur.fontPack, displayFont: e.target.value as PluginFontPack['displayFont'] }
                      : undefined,
                  }))
                }
                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                {DISPLAY_FONT_OPTIONS.map((k) => (
                  <option key={k} value={k}>
                    {ALLOWLISTED_FONT_STACKS[k].label}
                  </option>
                ))}
              </select>
            </label>
            <label className="flex flex-col gap-1">
              <span className="text-[11px] text-[var(--text-2)]">Body Font</span>
              <select
                value={pack.fontPack.bodyFont}
                onChange={(e) =>
                  patchPack((cur) => ({
                    ...cur,
                    fontPack: cur.fontPack
                      ? { ...cur.fontPack, bodyFont: e.target.value as PluginFontPack['bodyFont'] }
                      : undefined,
                  }))
                }
                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              >
                {DISPLAY_FONT_OPTIONS.map((k) => (
                  <option key={k} value={k}>
                    {ALLOWLISTED_FONT_STACKS[k].label}
                  </option>
                ))}
              </select>
            </label>
            <label className="flex flex-col gap-1">
              <span className="text-[11px] text-[var(--text-2)]">
                Scale ({pack.fontPack.scaleFactor.toFixed(2)}x)
              </span>
              <input
                type="number"
                min={0.9}
                max={2.0}
                step={0.05}
                value={pack.fontPack.scaleFactor}
                onChange={(e) =>
                  patchPack((cur) => ({
                    ...cur,
                    fontPack: cur.fontPack
                      ? {
                          ...cur.fontPack,
                          scaleFactor: Math.max(0.9, Math.min(2.0, Number(e.target.value) || 1.0)),
                        }
                      : undefined,
                  }))
                }
                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)]"
              />
            </label>
          </div>
        )}
      </section>

      {/* 3. Motion Pack */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-center gap-2">
          <Sparkles className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
          <h4 className="text-xs font-semibold text-[var(--text)]">
            3. Motion Timing (Reduced-Motion Always Locked)
          </h4>
        </div>
        {pack.motionPack && (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            <label className="flex flex-col gap-1">
              <span className="text-[11px] text-[var(--text-2)]">Motion Pack Name</span>
              <input
                type="text"
                value={pack.motionPack.name}
                onChange={(e) =>
                  patchPack((cur) => ({
                    ...cur,
                    motionPack: cur.motionPack
                      ? { ...cur.motionPack, name: e.target.value }
                      : undefined,
                  }))
                }
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
            </label>
            <label className="flex flex-col gap-1">
              <span className="text-[11px] text-[var(--text-2)]">
                Duration ms (0–350ms max)
              </span>
              <input
                type="number"
                min={0}
                max={350}
                step={20}
                value={pack.motionPack.durationMs}
                onChange={(e) =>
                  patchPack((cur) => ({
                    ...cur,
                    motionPack: cur.motionPack
                      ? {
                          ...cur.motionPack,
                          durationMs: Math.max(0, Math.min(350, Number(e.target.value) || 0)),
                          obeysReducedMotion: true,
                        }
                      : undefined,
                  }))
                }
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)]"
              />
            </label>
          </div>
        )}
      </section>

      {/* 4. Non-Alarm Audio Pack */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <BellOff className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h4 className="text-xs font-semibold text-[var(--text)]">
              4. Offline Mindfulness Audio Cues
            </h4>
          </div>
          {!pack.audioPack ? (
            <button
              type="button"
              onClick={() =>
                patchPack((cur) => ({
                  ...cur,
                  audioPack: {
                    ...BUILTIN_AUDIO_PACK,
                    packId: `${draft.pluginId.replace(/[^a-z0-9_]/gi, '_')}_audio`,
                    name: `${draft.displayName || 'Calm'} Audio Cues`,
                    alarmChannelTouched: false,
                  },
                }))
              }
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Add Audio Cue Pack
            </button>
          ) : (
            <button
              type="button"
              onClick={() => patchPack((cur) => ({ ...cur, audioPack: undefined }))}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--danger)]"
            >
              Remove Audio Pack
            </button>
          )}
        </div>

        {pack.audioPack && (
          <div className="space-y-2">
            {pack.audioPack.tones.map((tone, idx) => (
              <div
                key={tone.toneId}
                className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2"
              >
                <div className="flex-1 min-w-[160px] space-y-1">
                  <input
                    type="text"
                    aria-label={`Tone ${idx + 1} label`}
                    value={tone.label}
                    onChange={(e) =>
                      patchPack((cur) => ({
                        ...cur,
                        audioPack: cur.audioPack
                          ? {
                              ...cur.audioPack,
                              tones: cur.audioPack.tones.map((t, i) =>
                                i === idx ? { ...t, label: e.target.value } : t
                              ),
                            }
                          : undefined,
                      }))
                    }
                    className="min-h-[44px] w-full px-2.5 py-1 rounded bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                  <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                    {tone.frequenciesHz.join('/')} Hz · {tone.durationMs}ms · NON_ALARM_MEDIA_ONLY
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    previewAudioToneSafe(tone);
                    onShowFeedback(`Previewed non-alarm cue "${tone.label}".`);
                  }}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1"
                >
                  <Play className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Test Tone</span>
                </button>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* 5. Watch Dial Presets */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Watch className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h4 className="text-xs font-semibold text-[var(--text)]">
              5. Preview-Only Watch Dial Catalog ({pack.watchCatalog?.length ?? 0})
            </h4>
          </div>
          <button
            type="button"
            onClick={() => {
              const count = (pack.watchCatalog?.length ?? 0) + 1;
              const nextDial: WatchDialPreset = {
                dialId: `custom_dial_${count}`,
                name: `Dial Preset ${count}`,
                layout: 'ring_focus',
                accentToken: 'primary',
                showsHabitRatio: true,
                showsNextBlockWindow: true,
                syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
              };
              patchPack((cur) => ({
                ...cur,
                watchCatalog: [...(cur.watchCatalog || []), nextDial],
              }));
            }}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1"
          >
            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Add Watch Dial</span>
          </button>
        </div>

        {(pack.watchCatalog || []).map((dial, idx) => (
          <div
            key={`${dial.dialId}_${idx}`}
            className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2"
          >
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Dial Name</span>
                <input
                  type="text"
                  value={dial.name}
                  onChange={(e) =>
                    patchPack((cur) => ({
                      ...cur,
                      watchCatalog: (cur.watchCatalog || []).map((d, i) =>
                        i === idx ? { ...d, name: e.target.value } : d
                      ),
                    }))
                  }
                  className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Layout</span>
                <select
                  value={dial.layout}
                  onChange={(e) =>
                    patchPack((cur) => ({
                      ...cur,
                      watchCatalog: (cur.watchCatalog || []).map((d, i) =>
                        i === idx
                          ? { ...d, layout: e.target.value as WatchDialPreset['layout'] }
                          : d
                      ),
                    }))
                  }
                  className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  {DIAL_LAYOUT_OPTIONS.map((opt) => (
                    <option key={opt.id} value={opt.id}>
                      {opt.label}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--ember-text)] font-mono">
              <span className="inline-flex items-center gap-1">
                <Eye className="w-3 h-3 stroke-[1.75]" />
                <span>{dial.syncStatus}</span>
              </span>
              <button
                type="button"
                onClick={() =>
                  patchPack((cur) => ({
                    ...cur,
                    watchCatalog: (cur.watchCatalog || []).filter((_, i) => i !== idx),
                  }))
                }
                className="min-h-[44px] px-2.5 py-1 rounded bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--danger)]"
              >
                Remove
              </button>
            </div>
          </div>
        ))}
      </section>
    </div>
  );
};
