import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  BellOff,
  Check,
  Eye,
  Palette,
  Play,
  RotateCcw,
  Shield,
  Sparkles,
  Type,
  Watch,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import {
  ALLOWLISTED_FONT_STACKS,
  applyAppearancePackCssVariables,
  auditAndApplyThemePack,
  BUILTIN_FONT_PACKS,
  BUILTIN_MOTION_PACKS,
  BUILTIN_THEME_PACKS,
  BUILTIN_WATCH_DIAL_CATALOG,
  discoverInstalledAppearanceCatalog,
  formatWatchDialProjectionSummary,
  previewAudioToneSafe,
  requestGuardedRingtoneAssignment,
  resolveEffectiveMotion,
  validateFontPack,
} from '../../plugins/pluginAppearanceEngine';
import {
  buildRedactedTimeBlockSummaryProjection,
  buildRedactedTodaySummaryProjection,
} from '../../plugins/pluginHostContributions';
import { getSharedPluginStore } from '../../plugins/pluginHostBridge';
import type {
  PluginFontPack,
  PluginMotionPack,
  PluginThemePack,
  WatchDialPreset,
} from '../../plugins/pluginSchema';
import { DateUtils } from '../../utils/dateUtils';

export const AppearanceMediaStudioPanel: React.FC = () => {
  const { showToast, state, pluginRevision } = useApp();
  const store = useMemo(() => getSharedPluginStore(), []);
  const initialSelection = useMemo(() => store.loadAppearanceSelection(), [store]);

  const catalog = useMemo(
    () => discoverInstalledAppearanceCatalog(store),
    [store, pluginRevision]
  );

  const todayStr = DateUtils.todayStr();
  const nowMins = useMemo(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  }, [pluginRevision]);

  const todayProjection = useMemo(
    () => buildRedactedTodaySummaryProjection(state, todayStr, nowMins),
    [state, todayStr, nowMins]
  );
  const timeBlockProjection = useMemo(
    () => buildRedactedTimeBlockSummaryProjection(state.timeBlocks, todayStr, nowMins),
    [state.timeBlocks, todayStr, nowMins]
  );

  const [selectedThemePack, setSelectedThemePack] = useState<PluginThemePack>(
    () => initialSelection.themePack || BUILTIN_THEME_PACKS[0]
  );
  const [customLightSurface, setCustomLightSurface] = useState(
    () => (initialSelection.themePack || BUILTIN_THEME_PACKS[0]).light.surface
  );
  const [customLightText, setCustomLightText] = useState(
    () => (initialSelection.themePack || BUILTIN_THEME_PACKS[0]).light.text
  );
  const [selectedFontPack, setSelectedFontPack] = useState<PluginFontPack>(
    () => initialSelection.fontPack || BUILTIN_FONT_PACKS[0]
  );
  const [fontScale, setFontScale] = useState<number>(
    () => (initialSelection.fontPack || BUILTIN_FONT_PACKS[0]).scaleFactor
  );
  const [selectedMotionPack, setSelectedMotionPack] = useState<PluginMotionPack>(
    () => initialSelection.motionPack || BUILTIN_MOTION_PACKS[1]
  );
  const [hostReducedMotion, setHostReducedMotion] = useState<boolean>(false);
  const [assignedRingtoneId, setAssignedRingtoneId] = useState<string | null>(
    () => initialSelection.assignedRingtoneToneId
  );
  const [selectedDial, setSelectedDial] = useState<WatchDialPreset>(
    () =>
      catalog.watchDials.find((d) => d.item.dialId === initialSelection.selectedDialId)?.item ||
      BUILTIN_WATCH_DIAL_CATALOG[0]
  );
  const [lastAuditNotice, setLastAuditNotice] = useState<string>(
    'All palette pairs meet WCAG AA (>=4.5:1 text, >=3.0:1 UI).'
  );
  const [ringtoneStatus, setRingtoneStatus] = useState<string>(
    'Non-alarm cue media isolated from phone alarms.'
  );

  const discoveredAudioTones = useMemo(
    () =>
      catalog.audioPacks.flatMap((packEntry) =>
        packEntry.item.tones.map((tone) => ({
          tone,
          sourcePluginId: packEntry.sourcePluginId,
          sourceDisplayName: packEntry.sourceDisplayName,
        }))
      ),
    [catalog.audioPacks]
  );

  const isDarkMode = useMemo(() => {
    if (typeof document === 'undefined') return false;
    return (
      document.documentElement.getAttribute('data-theme') === 'dark' ||
      document.body.classList.contains('dark')
    );
  }, [state.themePersonalization]);

  const effectiveFontPack = useMemo<PluginFontPack>(
    () => ({
      ...selectedFontPack,
      scaleFactor: fontScale,
    }),
    [selectedFontPack, fontScale]
  );

  const motionRuntime = useMemo(
    () => resolveEffectiveMotion(selectedMotionPack, hostReducedMotion),
    [selectedMotionPack, hostReducedMotion]
  );

  const fontValidation = useMemo(
    () => validateFontPack(effectiveFontPack),
    [effectiveFontPack]
  );

  const themeAudit = useMemo(() => {
    const candidate: PluginThemePack = {
      ...selectedThemePack,
      light: {
        ...selectedThemePack.light,
        surface: customLightSurface,
        text: customLightText,
      },
    };
    return auditAndApplyThemePack(candidate);
  }, [selectedThemePack, customLightSurface, customLightText]);

  const activeDialSummary = useMemo(
    () => formatWatchDialProjectionSummary(selectedDial, todayProjection, timeBlockProjection),
    [selectedDial, todayProjection, timeBlockProjection]
  );

  useEffect(() => {
    applyAppearancePackCssVariables({
      themePack: themeAudit.effectivePack,
      fontPack: fontValidation.normalizedPack,
      motionPack: selectedMotionPack,
      isDarkTheme: isDarkMode,
      hostReducedMotion,
    });
    store.saveAppearanceSelection({
      themePack: themeAudit.effectivePack,
      fontPack: fontValidation.normalizedPack,
      motionPack: selectedMotionPack,
      assignedRingtoneToneId: assignedRingtoneId,
      selectedDialId: selectedDial.dialId,
    });
  }, [
    themeAudit,
    fontValidation,
    selectedMotionPack,
    isDarkMode,
    hostReducedMotion,
    assignedRingtoneId,
    selectedDial,
    store,
  ]);

  const handleSelectThemePreset = (pack: PluginThemePack) => {
    setSelectedThemePack(pack);
    setCustomLightSurface(pack.light.surface);
    setCustomLightText(pack.light.text);
    const audit = auditAndApplyThemePack(pack);
    setLastAuditNotice(
      audit.valid
        ? `Applied "${pack.name}" — WCAG AA passed.`
        : `Rolled back "${pack.name}": ${audit.failingReasons[0]}`
    );
    showToast(`Applied theme pack: ${audit.effectivePack.name}`);
  };

  const handleTestCustomContrast = (testLowContrast: boolean) => {
    const surface = testLowContrast ? '#D9D7D0' : '#FFFFFF';
    const text = testLowContrast ? '#B8B5AD' : '#111111';
    setCustomLightSurface(surface);
    setCustomLightText(text);
    const audit = auditAndApplyThemePack({
      ...selectedThemePack,
      light: { ...selectedThemePack.light, surface, text },
    });
    if (audit.rolledBackToDefault) {
      const msg = `Auto-rolled back unreadable contrast (${audit.failingReasons[0]}) to Ink & Ember safe default.`;
      setLastAuditNotice(msg);
      showToast('Unreadable contrast rejected — auto-rolled back.');
    } else {
      setLastAuditNotice('Custom pair passed WCAG AA contrast check (>= 4.5:1).');
      showToast('Custom contrast verified AA.');
    }
  };

  const handleResetDefaults = () => {
    const defTheme = BUILTIN_THEME_PACKS[0];
    setSelectedThemePack(defTheme);
    setCustomLightSurface(defTheme.light.surface);
    setCustomLightText(defTheme.light.text);
    setSelectedFontPack(BUILTIN_FONT_PACKS[0]);
    setFontScale(1.0);
    setSelectedMotionPack(BUILTIN_MOTION_PACKS[1]);
    setHostReducedMotion(false);
    setAssignedRingtoneId(null);
    setSelectedDial(BUILTIN_WATCH_DIAL_CATALOG[0]);
    setLastAuditNotice('Reset to verified Ink & Ember Classic defaults.');
    showToast('Appearance & media packs reset to defaults.');
  };

  const pluginPackCount =
    catalog.themePacks.filter((e) => e.sourcePluginId !== 'host.builtin').length +
    catalog.fontPacks.filter((e) => e.sourcePluginId !== 'host.builtin').length +
    catalog.motionPacks.filter((e) => e.sourcePluginId !== 'host.builtin').length +
    catalog.audioPacks.filter((e) => e.sourcePluginId !== 'host.builtin').length +
    catalog.watchDials.filter((e) => e.sourcePluginId !== 'host.builtin').length;

  return (
    <div className="space-y-4">
      {/* Header card */}
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-semibold text-[var(--text)]">
              Appearance &amp; Media Packs Studio (Tier 4)
            </h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
              Discovers built-in presets plus {pluginPackCount} active plugin Tier-4 pack(s). WCAG-audited offline.
            </p>
          </div>
          <button
            type="button"
            onClick={handleResetDefaults}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
          >
            <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Reset Safe Defaults</span>
          </button>
        </div>
      </section>

      {/* 1. Theme Pack & Live WCAG Contrast Auto-Rollback */}
      <section
        aria-label="Theme Pack Editor"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Palette className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h3 className="text-sm font-semibold text-[var(--text)]">
              1. Theme Packs &amp; WCAG AA Contrast Guard
            </h3>
          </div>
          <span
            className={`text-[11px] font-mono px-2 py-1 rounded border tabular-nums ${
              themeAudit.rolledBackToDefault
                ? 'bg-[var(--danger-soft)] border-[var(--danger)]/40 text-[var(--danger)]'
                : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--ok)]'
            }`}
          >
            {themeAudit.rolledBackToDefault ? 'AUTO-ROLLED BACK' : 'WCAG AA VERIFIED'}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
          {catalog.themePacks.map((entry) => {
            const pack = entry.item;
            const active =
              selectedThemePack.packId === pack.packId && !themeAudit.rolledBackToDefault;
            return (
              <button
                key={`${entry.sourcePluginId}_${pack.packId}`}
                type="button"
                aria-pressed={active}
                onClick={() => handleSelectThemePreset(pack)}
                className={`min-h-[44px] p-3 rounded-xl border text-left transition-colors ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                }`}
              >
                <div className="text-xs font-semibold">{pack.name}</div>
                <div className={`text-[11px] mt-0.5 ${active ? 'opacity-85' : 'text-[var(--text-2)]'}`}>
                  {pack.description}
                </div>
                {entry.sourcePluginId !== 'host.builtin' && (
                  <div className={`text-[10px] font-mono mt-1 ${active ? 'opacity-80' : 'text-[var(--ember-text)]'}`}>
                    by {entry.sourceDisplayName}
                  </div>
                )}
              </button>
            );
          })}
        </div>

        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-medium text-[var(--text)]">
              Contrast Audit Sandbox (Light Text vs Surface)
            </span>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => handleTestCustomContrast(true)}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)]/40 text-xs font-medium text-[var(--danger)]"
              >
                Test Low Contrast (Rollback)
              </button>
              <button
                type="button"
                onClick={() => handleTestCustomContrast(false)}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                Restore Crisp Ink
              </button>
            </div>
          </div>

          <p role="status" className="text-xs text-[var(--text-2)]">
            {lastAuditNotice}
          </p>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5 text-[11px] font-mono tabular-nums">
            {themeAudit.checks.slice(0, 6).map((chk, idx) => (
              <div
                key={idx}
                className="px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2"
              >
                <span className="truncate text-[var(--text-2)]">
                  {chk.mode} · {chk.pairLabel}
                </span>
                <span className={chk.passed ? 'text-[var(--ok)]' : 'text-[var(--danger)]'}>
                  {chk.ratio}:1 ({chk.passed ? 'PASS' : `<${chk.minRequired}:1`})
                </span>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* 2. Font Packs & Accessibility Scaling */}
      <section
        aria-label="Font Pack Editor"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Type className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h3 className="text-sm font-semibold text-[var(--text)]">
              2. Local Font Packs &amp; Dynamic Scaling
            </h3>
          </div>
          <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
            Scale {fontValidation.normalizedPack.scaleFactor.toFixed(2)}x · Offline allowlist
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
          {catalog.fontPacks.map((entry) => {
            const fp = entry.item;
            const active = selectedFontPack.packId === fp.packId;
            return (
              <button
                key={`${entry.sourcePluginId}_${fp.packId}`}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setSelectedFontPack(fp);
                  setFontScale(fp.scaleFactor);
                  showToast(`Applied font pack: ${fp.name}`);
                }}
                className={`min-h-[44px] p-3 rounded-xl border text-left ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
                }`}
              >
                <div className="text-xs font-semibold">{fp.name}</div>
                <div className={`text-[11px] mt-0.5 ${active ? 'opacity-85' : 'text-[var(--text-2)]'}`}>
                  {ALLOWLISTED_FONT_STACKS[fp.bodyFont].label}
                </div>
                {entry.sourcePluginId !== 'host.builtin' && (
                  <div className={`text-[10px] font-mono mt-1 ${active ? 'opacity-80' : 'text-[var(--ember-text)]'}`}>
                    by {entry.sourceDisplayName}
                  </div>
                )}
              </button>
            );
          })}
        </div>

        <label className="flex flex-col gap-1.5 text-xs text-[var(--text)]">
          <span className="tabular-nums">
            Dynamic Text Scale (0.9x – 2.0x): {fontScale.toFixed(2)}x
          </span>
          <input
            type="range"
            min="0.9"
            max="2.0"
            step="0.05"
            value={fontScale}
            onChange={(e) => setFontScale(Number(e.target.value))}
            aria-label="Dynamic Text Scale"
            className="w-full accent-[var(--primary)]"
          />
        </label>
      </section>

      {/* 3. Animation Packs & Reduced-Motion Lock */}
      <section
        aria-label="Motion Pack Editor"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Sparkles className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h3 className="text-sm font-semibold text-[var(--text)]">
              3. Motion Presets &amp; Reduced-Motion Override
            </h3>
          </div>
          <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
            Effective: {motionRuntime.effectiveDurationMs}ms ({motionRuntime.motionMode})
          </span>
        </div>

        <div className="flex flex-wrap gap-2">
          {catalog.motionPacks.map((entry) => {
            const mp = entry.item;
            const active = selectedMotionPack.packId === mp.packId;
            return (
              <button
                key={`${entry.sourcePluginId}_${mp.packId}`}
                type="button"
                aria-pressed={active}
                onClick={() => setSelectedMotionPack(mp)}
                className={`min-h-[44px] px-3.5 py-2 rounded-lg border text-xs font-medium ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]'
                }`}
              >
                {mp.name}
                {entry.sourcePluginId !== 'host.builtin' ? ` (${entry.sourceDisplayName})` : ''}
              </button>
            );
          })}
        </div>

        <label className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3 cursor-pointer">
          <span className="text-xs text-[var(--text)]">
            Simulate Host Reduced Motion Lock (forces 0ms)
          </span>
          <input
            type="checkbox"
            checked={hostReducedMotion}
            onChange={(e) => setHostReducedMotion(e.target.checked)}
            className="w-5 h-5 accent-[var(--primary)]"
          />
        </label>
      </section>

      {/* 4. Non-Alarm Audio Pack & Guarded Native Ringtone API */}
      <section
        aria-label="Non-Alarm Audio & Ringtone Catalog"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <BellOff className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h3 className="text-sm font-semibold text-[var(--text)]">
              4. Offline Mindfulness Audio &amp; Guarded Cue Catalog
            </h3>
          </div>
          <span className="text-[11px] font-mono text-[var(--text-2)] inline-flex items-center gap-1">
            <Shield className="w-3 h-3 stroke-[1.75]" />
            <span>AlarmManager Untouched</span>
          </span>
        </div>

        <div className="space-y-2">
          {discoveredAudioTones.map(({ tone, sourcePluginId, sourceDisplayName }) => {
            const isAssigned = assignedRingtoneId === tone.toneId;
            return (
              <div
                key={`${sourcePluginId}_${tone.toneId}`}
                className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2"
              >
                <div className="min-w-0">
                  <div className="text-xs font-semibold text-[var(--text)]">
                    {tone.label}
                    {isAssigned ? ' (Active Mindfulness Cue)' : ''}
                    {sourcePluginId !== 'host.builtin' ? ` · ${sourceDisplayName}` : ''}
                  </div>
                  <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                    {tone.frequenciesHz.join('/')} Hz · {tone.durationMs}ms · {tone.channelIsolation}
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      previewAudioToneSafe(tone);
                      setRingtoneStatus(`Previewed "${tone.label}" safely on non-alarm audio.`);
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
                  >
                    <Play className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Preview Chime</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const res = requestGuardedRingtoneAssignment(tone, {
                        userConfirmed: true,
                        isAlarmChannelTarget: false,
                      });
                      if (res.ok && res.assignedToneId) {
                        setAssignedRingtoneId(res.assignedToneId);
                      }
                      setRingtoneStatus(res.message);
                      showToast(res.message);
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                  >
                    <Check className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Set Mindfulness Cue</span>
                  </button>
                </div>
              </div>
            );
          })}
        </div>

        <p role="status" className="text-xs text-[var(--text-2)]">
          {ringtoneStatus}
        </p>
      </section>

      {/* 5. Preview-Only Watch / Dial Catalog Chooser */}
      <section
        aria-label="Watch & Dial Catalog Preview"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Watch className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
            <h3 className="text-sm font-semibold text-[var(--text)]">
              5. Watch &amp; Dial Catalog (Offline Preview Only)
            </h3>
          </div>
          <span className="text-[11px] font-mono text-[var(--ember-text)] inline-flex items-center gap-1">
            <Eye className="w-3 h-3 stroke-[1.75]" />
            <span>PREVIEW ONLY · NO WEARABLE SDK</span>
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {catalog.watchDials.map((entry) => {
            const dial = entry.item;
            const active = selectedDial.dialId === dial.dialId;
            const summary = formatWatchDialProjectionSummary(
              dial,
              todayProjection,
              timeBlockProjection
            );
            return (
              <button
                key={`${entry.sourcePluginId}_${dial.dialId}`}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setSelectedDial(dial);
                  showToast(`Selected dial preview: ${dial.name}`);
                }}
                className={`min-h-[44px] p-3 rounded-xl border text-left flex items-center gap-3 ${
                  active
                    ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)]'
                }`}
              >
                <svg
                  width="44"
                  height="44"
                  viewBox="0 0 44 44"
                  aria-hidden="true"
                  className="shrink-0"
                >
                  <circle
                    cx="22"
                    cy="22"
                    r="18"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    opacity="0.3"
                  />
                  <circle
                    cx="22"
                    cy="22"
                    r="18"
                    fill="none"
                    stroke={dial.accentToken === 'secondary' ? 'var(--ember)' : 'var(--primary)'}
                    strokeWidth="3"
                    strokeDasharray={`${Math.round((summary.progressPercent / 100) * 113)} 113`}
                    strokeLinecap="round"
                  />
                </svg>
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-semibold truncate">
                    {dial.name}
                    {entry.sourcePluginId !== 'host.builtin' ? ` · ${entry.sourceDisplayName}` : ''}
                  </div>
                  <div className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
                    {summary.primaryMetric} ({summary.progressPercent}%) · {summary.energyModeLabel}
                  </div>
                  <div className="text-[11px] font-mono text-[var(--ember-text)] truncate tabular-nums">
                    {summary.nextWindowText}
                  </div>
                </div>
              </button>
            );
          })}
        </div>

        <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text-2)] flex items-center gap-2 tabular-nums">
          <AlertTriangle className="w-4 h-4 stroke-[1.75] text-[var(--warn)] shrink-0" />
          <span>
            Active dial preview: <strong className="text-[var(--text)]">{selectedDial.name}</strong> ({activeDialSummary.primaryMetric} · {activeDialSummary.nextWindowText}).
            Hardware smartwatch pairing stays disabled until an offline wearable companion SDK is chosen.
          </span>
        </div>
      </section>
    </div>
  );
};
