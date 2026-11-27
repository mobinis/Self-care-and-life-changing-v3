import React from 'react';
import { useApp } from '../../context/AppContext';
import { STYLE_PRESETS, DENSITY_SETTINGS, normalizeStylePresetId } from '../../styles/designTokens';
import { CanonicalStylePresetId, LayoutDensity } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  Palette,
  LayoutGrid,
  Volume2,
  Vibrate,
  Check,
  RotateCcw,
  Smartphone,
  Columns2,
  Tag
} from 'lucide-react';
import { UniversalTagPicker } from '../tags/UniversalTagPicker';

export const ThemePersonalizationManager: React.FC = () => {
  const {
    state,
    updateThemePersonalization,
    setScreenLayoutOverride,
    clearScreenLayoutOverride,
    showToast
  } = useApp();

  const personalization = state.themePersonalization || {
    preset: 'ink_ember_default' as CanonicalStylePresetId,
    activePreset: 'ink_ember_default' as CanonicalStylePresetId,
    density: 'comfortable' as LayoutDensity,
    layoutDensity: 'comfortable' as LayoutDensity,
    desktopLayoutMode: 'wide' as const,
    customAccentColor: null,
    soundTunePreference: 'calm_bell',
    enableHaptics: true,
    enablePersistentAlarmOverlay: true,
    screenOverrides: {}
  };

  const currentPresetId = normalizeStylePresetId(personalization.preset || personalization.activePreset);
  const currentDensity = personalization.density || personalization.layoutDensity || 'comfortable';
  const currentDesktopMode = personalization.desktopLayoutMode === 'phone' ? 'phone' : 'wide';
  const currentPreset = STYLE_PRESETS[currentPresetId] || STYLE_PRESETS.ink_ember_default;

  const APP_SCREENS: Array<{ id: string; name: string }> = [
    { id: 'today', name: 'Today' },
    { id: 'body', name: 'Practices & Pillars' },
    { id: 'growth', name: 'Life Systems' },
    { id: 'workout', name: 'Workout Training' },
    { id: 'studio', name: 'Transformation Studio' },
    { id: 'reflect', name: 'Reviews & Reflection' }
  ];

  return (
    <div className="flex flex-col gap-6 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] transition-colors">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="p-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] shrink-0">
            <Palette className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div className="min-w-0">
            <h2 className="text-base font-medium tracking-tight text-[var(--text)] truncate">
              Theme & Interface Styling
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              Select visual preset, layout density, desktop width, feedback, and per-screen overrides.
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => {
            updateThemePersonalization({
              preset: 'ink_ember_default',
              activePreset: 'ink_ember_default',
              density: 'comfortable',
              layoutDensity: 'comfortable',
              desktopLayoutMode: 'wide',
              soundTunePreference: 'calm_bell',
              enableHaptics: true,
              screenOverrides: {}
            });
            showToast('Theme settings reset to defaults');
          }}
          className="min-w-[44px] min-h-[44px] p-2 text-[var(--text-2)] hover:text-[var(--text)] rounded-[10px] hover:bg-[var(--surface-sunken)] border border-transparent hover:border-[var(--line)] transition-colors flex items-center justify-center shrink-0"
          title="Reset to defaults"
          aria-label="Reset theme to defaults"
        >
          <RotateCcw className="w-4 h-4 stroke-[1.75]" />
        </button>
      </div>

      {/* 1. Global Visual Style Presets */}
      <div className="space-y-3">
        <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
          <Palette className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Visual Style Presets</span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {(Object.keys(STYLE_PRESETS) as CanonicalStylePresetId[]).map(key => {
            const preset = STYLE_PRESETS[key];
            const isSelected = currentPresetId === key;

            return (
              <button
                key={key}
                type="button"
                aria-pressed={isSelected}
                onClick={() => {
                  soundManager.playChime('click');
                  updateThemePersonalization({ preset: key, activePreset: key });
                }}
                className={`relative min-h-[44px] text-left p-3.5 rounded-xl transition-colors border ${
                  isSelected
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text)]'
                }`}
              >
                <div className="flex items-center justify-between mb-1.5 gap-2">
                  <span className="text-sm font-medium text-[var(--text)]">{preset.name}</span>
                  {isSelected && (
                    <div className="w-5 h-5 rounded-full bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center shrink-0">
                      <Check className="w-3 h-3 stroke-[2.5]" />
                    </div>
                  )}
                </div>

                <p className="text-[12px] text-[var(--text-2)] leading-snug mb-2.5">
                  {preset.description}
                </p>

                {/* Swatch row */}
                <div className="flex items-center gap-2 pt-2 border-t border-[var(--line)] text-[11px] text-[var(--text-2)] tabular-nums">
                  <span
                    className="w-3 h-3 rounded-full shrink-0 border border-[var(--line-strong)]"
                    style={{ backgroundColor: preset.accentColor }}
                  />
                  <span className="truncate">Marker {preset.accentColor}</span>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* 2. Layout Density & Desktop Width */}
      <div className="space-y-3 pt-2 border-t border-[var(--line)]">
        <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
          <LayoutGrid className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Layout Density</span>
        </div>

        <div className="grid grid-cols-3 gap-2">
          {(Object.keys(DENSITY_SETTINGS) as LayoutDensity[]).map(density => {
            const conf = DENSITY_SETTINGS[density];
            const isSelected = currentDensity === density;

            return (
              <button
                key={density}
                type="button"
                aria-pressed={isSelected}
                onClick={() => {
                  soundManager.playChime('click');
                  updateThemePersonalization({ density, layoutDensity: density });
                }}
                className={`min-h-[44px] p-3 rounded-[10px] border text-center transition-colors ${
                  isSelected
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                }`}
              >
                <div className="text-xs font-medium capitalize mb-0.5">{density}</div>
                <div className={`text-[11px] ${isSelected ? 'opacity-80' : 'text-[var(--text-2)]'}`}>
                  {conf.name}
                </div>
              </button>
            );
          })}
        </div>

        <div className="pt-2 space-y-2">
          <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
            <Columns2 className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Desktop Container Width</span>
          </div>
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                { id: 'wide', label: 'Wide (Desktop Default)', detail: 'Balanced multi-column layout' },
                { id: 'phone', label: 'Compact Column', detail: 'Single calm reading column' }
              ] as const
            ).map(opt => {
              const selected = currentDesktopMode === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  aria-pressed={selected}
                  onClick={() => {
                    soundManager.playChime('click');
                    updateThemePersonalization({ desktopLayoutMode: opt.id });
                  }}
                  className={`min-h-[44px] p-3 rounded-[10px] border text-left transition-colors ${
                    selected
                      ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="text-xs font-medium">{opt.label}</div>
                  <div className={`text-[11px] mt-0.5 ${selected ? 'opacity-80' : 'text-[var(--text-2)]'}`}>
                    {opt.detail}
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* 3. Audio & Haptics Preferences */}
      <div className="space-y-3 pt-2 border-t border-[var(--line)]">
        <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
          <Volume2 className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Feedback & Alerts</span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {/* Sound Tune Preset */}
          <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-1.5">
            <label
              htmlFor="theme-default-tune-select"
              className="text-xs font-medium text-[var(--text)] block"
            >
              Default Tune Tone
            </label>
            <select
              id="theme-default-tune-select"
              value={personalization.soundTunePreference || 'calm_bell'}
              onChange={e => {
                soundManager.playChime('click');
                updateThemePersonalization({ soundTunePreference: e.target.value });
              }}
              className="w-full min-h-[44px] px-2.5 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] text-xs focus:outline-none focus:border-[var(--line-strong)]"
            >
              <option value="calm_bell">Calm Meditation Bell</option>
              <option value="chime_soft">Soft Crystal Chime</option>
              <option value="boxing_bell">Energetic Boxing Gong</option>
              <option value="synth_pulse">Minimal Synth Pulse</option>
              <option value="radar_sweep">Noticeable Radar Pulse</option>
            </select>
          </div>

          {/* Haptic Toggles */}
          <label className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between cursor-pointer">
            <div className="flex items-center justify-between gap-2 min-h-[44px]">
              <span className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
                <Vibrate className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)]" />
                Haptic Vibration
              </span>
              <input
                type="checkbox"
                checked={personalization.enableHaptics ?? true}
                onChange={e => updateThemePersonalization({ enableHaptics: e.target.checked })}
                className="w-5 h-5 accent-[var(--primary)] rounded cursor-pointer"
              />
            </div>
            <p className="text-[11px] text-[var(--text-2)] mt-1">
              Tactile feedback when checking practices and starting timers.
            </p>
          </label>
        </div>
      </div>

      {/* 4. Per-Screen Layout Overrides */}
      <div className="space-y-3 pt-2 border-t border-[var(--line)]">
        <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
          <Smartphone className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Per-Screen Layout Overrides (Optional)</span>
        </div>
        <p className="text-[12px] text-[var(--text-2)]">
          Set a specific preset for an individual view while keeping your global default elsewhere.
        </p>

        <div className="space-y-2">
          {APP_SCREENS.map(screen => {
            const override = personalization.screenOverrides?.[screen.id];
            const hasOverride = !!override;

            return (
              <div
                key={screen.id}
                className="flex items-center justify-between gap-3 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs"
              >
                <span className="font-medium text-[var(--text)] truncate">{screen.name}</span>

                <div className="flex items-center gap-2 shrink-0">
                  <select
                    aria-label={`Preset override for ${screen.name}`}
                    value={override?.preset ? normalizeStylePresetId(override.preset) : 'inherited'}
                    onChange={e => {
                      const val = e.target.value;
                      if (val === 'inherited') {
                        clearScreenLayoutOverride(screen.id);
                      } else {
                        setScreenLayoutOverride(
                          screen.id,
                          val as CanonicalStylePresetId,
                          override?.density
                        );
                      }
                    }}
                    className="min-h-[44px] px-2.5 py-1.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] text-xs focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    <option value="inherited">Global Default ({currentPreset.name})</option>
                    {(Object.keys(STYLE_PRESETS) as CanonicalStylePresetId[]).map(k => (
                      <option key={k} value={k}>
                        {STYLE_PRESETS[k].name}
                      </option>
                    ))}
                  </select>

                  {hasOverride && (
                    <button
                      type="button"
                      onClick={() => clearScreenLayoutOverride(screen.id)}
                      className="min-w-[44px] min-h-[44px] text-[var(--text-2)] hover:text-[var(--danger)] rounded-[10px] flex items-center justify-center"
                      title="Clear override"
                      aria-label={`Clear override for ${screen.name}`}
                    >
                      <RotateCcw className="w-4 h-4 stroke-[1.75]" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* 5. Universal Custom Tags Manager */}
      <div className="space-y-3 pt-2 border-t border-[var(--line)]">
        <div className="text-xs font-medium text-[var(--text-2)] flex items-center gap-1.5">
          <Tag className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Universal Tags Library</span>
        </div>
        <p className="text-[12px] text-[var(--text-2)]">
          Manage tags used across practices, goals, milestones, and time blocks.
        </p>

        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <UniversalTagPicker selectedTagIds={[]} onChange={() => {}} allowCreate={true} />
        </div>
      </div>
    </div>
  );
};
