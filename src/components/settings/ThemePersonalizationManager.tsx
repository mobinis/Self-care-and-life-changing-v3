import React from 'react';
import { useApp } from '../../context/AppContext';
import { STYLE_PRESETS, DENSITY_SETTINGS } from '../../styles/designTokens';
import { InterfaceStylePreset, LayoutDensity } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  Palette,
  LayoutGrid,
  Volume2,
  Vibrate,
  Sliders,
  Check,
  RotateCcw,
  Sparkles,
  Smartphone,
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
    preset: 'modern_glass',
    activePreset: 'modern_glass',
    density: 'comfortable',
    layoutDensity: 'comfortable',
    customAccentColor: null,
    soundTunePreference: 'calm_bell',
    enableHaptics: true,
    enablePersistentAlarmOverlay: true,
    screenOverrides: {}
  };

  const currentPresetId = personalization.preset || personalization.activePreset || 'modern_glass';
  const currentDensity = personalization.density || personalization.layoutDensity || 'comfortable';
  const currentPreset = STYLE_PRESETS[currentPresetId] || STYLE_PRESETS.modern_glass;

  const APP_SCREENS: Array<{ id: string; name: string; icon: string }> = [
    { id: 'today', name: 'Today Dashboard', icon: '☀️' },
    { id: 'body', name: 'Habits & Pillars', icon: '🌱' },
    { id: 'growth', name: 'Growth Roadmap', icon: '🚀' },
    { id: 'workout', name: 'Workout Training', icon: '⚡' },
    { id: 'studio', name: 'Transformation Studio', icon: '👑' },
    { id: 'reflect', name: 'Reviews & Reflection', icon: '🪞' },
  ];

  return (
    <div className="flex flex-col gap-6 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] text-[var(--text-primary)] transition-colors">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
        <div className="flex items-center gap-2.5">
          <div className="p-2.5 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/40">
            <Palette className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-base font-black tracking-tight text-[var(--text-primary)] flex items-center gap-1.5">
              <span>Theme & Interface Styling</span>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)]">
                Active Theme Engine
              </span>
            </h2>
            <p className="text-xs text-[var(--text-muted)]">
              Select your visual style, layout density, tactile feedback, and per-screen overrides.
            </p>
          </div>
        </div>

        <button
          onClick={() => {
            updateThemePersonalization({
              preset: 'modern_glass',
              activePreset: 'modern_glass',
              density: 'comfortable',
              layoutDensity: 'comfortable',
              soundTunePreference: 'calm_bell',
              enableHaptics: true,
              screenOverrides: {}
            });
            showToast('Reset theme to defaults');
          }}
          className="p-2 text-[var(--text-muted)] hover:text-[var(--text-primary)] rounded-xl hover:bg-[var(--surface-card-warm)] transition-colors"
          title="Reset to defaults"
        >
          <RotateCcw className="w-4 h-4" />
        </button>
      </div>

      {/* 1. Global Visual Style Presets */}
      <div className="space-y-3">
        <label className="text-xs font-bold text-[var(--accent-sage)] uppercase tracking-wider flex items-center gap-1.5">
          <Sparkles className="w-3.5 h-3.5" />
          <span>Global Visual Style Presets</span>
        </label>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {(Object.keys(STYLE_PRESETS) as InterfaceStylePreset[]).map(key => {
            const preset = STYLE_PRESETS[key];
            const isSelected = currentPresetId === key;

            return (
              <button
                key={key}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  updateThemePersonalization({ preset: key, activePreset: key });
                }}
                className={`relative text-left p-3.5 rounded-2xl transition-all border ${
                  isSelected
                    ? 'border-[var(--accent-sage)] bg-[var(--accent-sage-light)] shadow-md ring-1 ring-[var(--accent-sage)] text-[var(--text-primary)]'
                    : 'border-[var(--border-subtle)] bg-[var(--surface-card-warm)] hover:border-[var(--border-default)] text-[var(--text-primary)]'
                }`}
              >
                <div className="flex items-center justify-between mb-1.5">
                  <span className="text-sm font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                    {preset.name}
                  </span>
                  {isSelected && (
                    <div className="w-5 h-5 rounded-full bg-[var(--accent-sage)] text-white flex items-center justify-center shadow-xs">
                      <Check className="w-3 h-3 stroke-[3]" />
                    </div>
                  )}
                </div>

                <p className="text-[11px] text-[var(--text-secondary)] leading-snug mb-2.5">
                  {preset.description}
                </p>

                {/* Micro preview swatches */}
                <div className="flex items-center gap-1.5 pt-1 border-t border-[var(--border-subtle)] text-[10px] text-[var(--text-muted)]">
                  <span
                    className="w-3 h-3 rounded-full shrink-0 border border-black/10"
                    style={{ backgroundColor: preset.accentColor }}
                  />
                  <span className="truncate">Accent: {preset.accentColor}</span>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* 2. Layout Density Selection */}
      <div className="space-y-3 pt-2 border-t border-[var(--border-subtle)]">
        <label className="text-xs font-bold text-[var(--accent-sage)] uppercase tracking-wider flex items-center gap-1.5">
          <LayoutGrid className="w-3.5 h-3.5" />
          <span>Layout Density</span>
        </label>

        <div className="grid grid-cols-3 gap-2">
          {(Object.keys(DENSITY_SETTINGS) as LayoutDensity[]).map(density => {
            const conf = DENSITY_SETTINGS[density];
            const isSelected = currentDensity === density;

            return (
              <button
                key={density}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  updateThemePersonalization({ density, layoutDensity: density });
                }}
                className={`p-3 rounded-xl border text-center transition-all ${
                  isSelected
                    ? 'border-[var(--accent-sage)] bg-[var(--accent-sage-light)] text-[var(--text-primary)] shadow-sm ring-1 ring-[var(--accent-sage)]'
                    : 'border-[var(--border-subtle)] bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)]'
                }`}
              >
                <div className="text-xs font-bold capitalize mb-1">{density}</div>
                <div className="text-[10px] text-[var(--text-muted)]">{conf.name}</div>
              </button>
            );
          })}
        </div>
      </div>

      {/* 3. Audio & Haptics Preferences */}
      <div className="space-y-3 pt-2 border-t border-[var(--border-subtle)]">
        <label className="text-xs font-bold text-[var(--accent-sage)] uppercase tracking-wider flex items-center gap-1.5">
          <Volume2 className="w-3.5 h-3.5" />
          <span>Feedback & Alerts</span>
        </label>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {/* Sound Tune Preset */}
          <div className="p-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] space-y-1.5">
            <label className="text-xs font-semibold text-[var(--text-secondary)] block">
              Default Tune Tone
            </label>
            <select
              value={personalization.soundTunePreference || 'calm_bell'}
              onChange={e => {
                soundManager.playChime('click');
                updateThemePersonalization({ soundTunePreference: e.target.value });
              }}
              className="w-full px-2.5 py-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-primary)] text-xs focus:outline-none focus:border-[var(--accent-sage)]"
            >
              <option value="calm_bell">Calm Meditation Bell</option>
              <option value="chime_soft">Soft Crystal Chime</option>
              <option value="boxing_bell">Energetic Boxing Gong</option>
              <option value="synth_pulse">Futuristic Synth Pulse</option>
              <option value="radar_sweep">Noticeable Radar Pulse</option>
            </select>
          </div>

          {/* Haptic Toggles */}
          <div className="p-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col justify-between">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-[var(--text-secondary)] flex items-center gap-1.5">
                <Vibrate className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                Haptic Vibration
              </span>
              <input
                type="checkbox"
                checked={personalization.enableHaptics ?? true}
                onChange={e => updateThemePersonalization({ enableHaptics: e.target.checked })}
                className="w-4 h-4 accent-[var(--accent-sage)] rounded cursor-pointer"
              />
            </div>
            <p className="text-[10px] text-[var(--text-muted)] mt-1">
              Provides tactile feedback when checking habits, completing goals and starting workouts.
            </p>
          </div>
        </div>
      </div>

      {/* 4. Per-Screen Layout Overrides */}
      <div className="space-y-3 pt-2 border-t border-[var(--border-subtle)]">
        <div className="flex items-center justify-between">
          <label className="text-xs font-bold text-[var(--accent-sage)] uppercase tracking-wider flex items-center gap-1.5">
            <Smartphone className="w-3.5 h-3.5" />
            <span>Per-Screen Layout Overrides (Optional)</span>
          </label>
        </div>
        <p className="text-[11px] text-[var(--text-muted)]">
          Want your Workout screen in high-density compact mode, while your Today dashboard stays in calm glass? Customize per screen here:
        </p>

        <div className="space-y-2">
          {APP_SCREENS.map(screen => {
            const override = personalization.screenOverrides?.[screen.id];
            const hasOverride = !!override;

            return (
              <div
                key={screen.id}
                className="flex items-center justify-between gap-3 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs"
              >
                <div className="flex items-center gap-2">
                  <span>{screen.icon}</span>
                  <span className="font-semibold text-[var(--text-primary)]">{screen.name}</span>
                </div>

                <div className="flex items-center gap-2">
                  <select
                    value={override?.preset || 'inherited'}
                    onChange={e => {
                      const val = e.target.value;
                      if (val === 'inherited') {
                        clearScreenLayoutOverride(screen.id);
                      } else {
                        setScreenLayoutOverride(screen.id, val as InterfaceStylePreset, override?.density);
                      }
                    }}
                    className="px-2 py-1 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-primary)] text-[11px] focus:outline-none focus:border-[var(--accent-sage)]"
                  >
                    <option value="inherited">Global Default ({currentPreset.name})</option>
                    {(Object.keys(STYLE_PRESETS) as InterfaceStylePreset[]).map(k => (
                      <option key={k} value={k}>
                        {STYLE_PRESETS[k].name}
                      </option>
                    ))}
                  </select>

                  {hasOverride && (
                    <button
                      type="button"
                      onClick={() => clearScreenLayoutOverride(screen.id)}
                      className="text-[var(--text-muted)] hover:text-red-400 p-1"
                      title="Clear override"
                    >
                      <RotateCcw className="w-3 h-3" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* 5. Universal Custom Tags Manager */}
      <div className="space-y-3 pt-2 border-t border-[var(--border-subtle)]">
        <label className="text-xs font-bold text-[var(--accent-sage)] uppercase tracking-wider flex items-center gap-1.5">
          <Tag className="w-3.5 h-3.5" />
          <span>Universal Tags Library</span>
        </label>
        <p className="text-[11px] text-[var(--text-muted)]">
          Manage system-wide tags used across tasks, habits, goals, milestones, and time blocks.
        </p>

        <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
          <UniversalTagPicker
            selectedTagIds={[]}
            onChange={() => {}}
            allowCreate={true}
          />
        </div>
      </div>
    </div>
  );
};
