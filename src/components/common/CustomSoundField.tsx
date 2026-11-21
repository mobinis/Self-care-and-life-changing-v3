import React, { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  Check,
  ChevronDown,
  ChevronUp,
  Music,
  Pause,
  Play,
  RotateCcw,
  Trash2,
  Upload,
  Volume2
} from 'lucide-react';
import {
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  saveMediaAsset,
  StoredMediaAsset
} from '../../services/mediaStore';
import { soundManager } from '../../utils/soundHaptics';
import {
  processAndValidateAudioFile,
  resolveSoundSelection,
  SOUND_PRESET_CATALOG
} from '../../utils/mediaValidation';

export interface CustomSoundSelectionValue {
  soundPreset: string;
  customAudioUrl?: string;
  fileName?: string;
}

export interface CustomSoundFieldProps {
  soundPreset?: string | null;
  customAudioUrl?: string | null;
  defaultPreset?: string;
  label?: string;
  collapsible?: boolean;
  defaultExpanded?: boolean;
  onChange: (next: CustomSoundSelectionValue) => void;
}

export const CustomSoundField: React.FC<CustomSoundFieldProps> = ({
  soundPreset,
  customAudioUrl,
  defaultPreset = 'zen_bell',
  label = 'Alarm Sound',
  collapsible = true,
  defaultExpanded = false,
  onChange
}) => {
  const [isExpanded, setIsExpanded] = useState<boolean>(!collapsible || defaultExpanded);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState<boolean>(false);
  const [isPlayingPreview, setIsPlayingPreview] = useState<boolean>(false);
  const [previewTarget, setPreviewTarget] = useState<string | null>(null);
  const [resolvedAsset, setResolvedAsset] = useState<StoredMediaAsset | null | undefined>(() =>
    isMediaRef(customAudioUrl) ? getCachedMediaAssetSync(customAudioUrl) : undefined
  );
  const [assetChecked, setAssetChecked] = useState<boolean>(() =>
    isMediaRef(customAudioUrl) ? Boolean(getCachedMediaAssetSync(customAudioUrl)) : true
  );

  const audioInputRef = useRef<HTMLInputElement>(null);
  const previewTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    let active = true;
    setUploadError(null);
    if (!customAudioUrl || !isMediaRef(customAudioUrl)) {
      setResolvedAsset(undefined);
      setAssetChecked(true);
      return;
    }
    const cached = getCachedMediaAssetSync(customAudioUrl);
    if (cached) {
      setResolvedAsset(cached);
      setAssetChecked(true);
      return;
    }
    setAssetChecked(false);
    getMediaAsset(customAudioUrl)
      .then((asset) => {
        if (!active) return;
        setResolvedAsset(asset);
        setAssetChecked(true);
      })
      .catch(() => {
        if (!active) return;
        setResolvedAsset(null);
        setAssetChecked(true);
      });
    return () => {
      active = false;
    };
  }, [customAudioUrl]);

  useEffect(() => {
    return () => {
      if (previewTimerRef.current) clearTimeout(previewTimerRef.current);
      soundManager.stopContinuousAlarm();
    };
  }, []);

  const soundState = resolveSoundSelection({
    soundPreset,
    customAudioUrl,
    defaultPreset,
    asset: resolvedAsset,
    assetChecked
  });

  const stopPreview = () => {
    if (previewTimerRef.current) {
      clearTimeout(previewTimerRef.current);
      previewTimerRef.current = null;
    }
    soundManager.stopContinuousAlarm();
    setIsPlayingPreview(false);
    setPreviewTarget(null);
  };

  const handlePreview = async (target: string) => {
    if (isPlayingPreview && previewTarget === target) {
      stopPreview();
      return;
    }
    stopPreview();

    try {
      setPreviewTarget(target);
      setIsPlayingPreview(true);
      if (isMediaRef(target) || target.startsWith('data:audio') || target.startsWith('blob:')) {
        const started = await soundManager.playCustomAudio(target, false, () => {
          setIsPlayingPreview(false);
          setPreviewTarget(null);
        });
        if (!started) {
          soundManager.playPresetPreview(soundState.effectivePreset);
          previewTimerRef.current = setTimeout(() => {
            setIsPlayingPreview(false);
            setPreviewTarget(null);
          }, 900);
        }
      } else {
        soundManager.playPresetPreview(target);
        previewTimerRef.current = setTimeout(() => {
          setIsPlayingPreview(false);
          setPreviewTarget(null);
        }, 900);
      }
    } catch {
      setIsPlayingPreview(false);
      setPreviewTarget(null);
    }
  };

  const handleAudioUpload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    setUploadError(null);
    const inputEl = event.currentTarget;
    const file = inputEl.files?.[0];
    if (!file) return;

    setIsSaving(true);
    try {
      const processed = await processAndValidateAudioFile(file);
      if (!processed.ok) {
        setUploadError(processed.error);
        return;
      }
      const mediaRef = await saveMediaAsset(processed.dataUri, file.name, 'aud');
      onChange({
        soundPreset: soundState.effectivePreset || defaultPreset,
        customAudioUrl: mediaRef,
        fileName: file.name
      });
    } catch {
      setUploadError('Unable to save audio file on this device.');
    } finally {
      inputEl.value = '';
      setIsSaving(false);
    }
  };

  const hasCustomSound = Boolean(customAudioUrl);
  const isNonDefault = hasCustomSound || (Boolean(soundPreset) && soundPreset !== defaultPreset && soundPreset !== 'default');
  const activePreviewId =
    soundState.kind === 'custom_ready' && soundState.effectiveCustomUri
      ? soundState.effectiveCustomUri
      : soundState.effectivePreset;

  return (
    <div className="flex flex-col gap-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] p-3">
      {/* Compact Summary Row */}
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex items-center justify-center shrink-0">
            <Music className="w-4 h-4 text-[var(--accent-amber)]" />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-bold text-[var(--text-primary)] truncate">{label}</div>
            <div
              className={`text-[11px] truncate ${
                soundState.kind === 'missing_fallback' ? 'text-amber-500 font-semibold' : 'text-[var(--text-muted)]'
              }`}
            >
              {soundState.label}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 shrink-0 flex-wrap">
          <button
            type="button"
            onClick={() => handlePreview(activePreviewId)}
            aria-label={isPlayingPreview ? 'Stop sound preview' : 'Preview selected sound'}
            className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--accent-amber)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all"
          >
            {isPlayingPreview ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
            <span>{isPlayingPreview ? 'Stop' : 'Preview'}</span>
          </button>

          {isNonDefault && (
            <button
              type="button"
              onClick={() => {
                stopPreview();
                setUploadError(null);
                onChange({ soundPreset: defaultPreset, customAudioUrl: undefined });
              }}
              aria-label="Reset alarm sound to default"
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Reset</span>
            </button>
          )}

          {collapsible && (
            <button
              type="button"
              onClick={() => setIsExpanded((prev) => !prev)}
              aria-expanded={isExpanded}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-amber)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all"
            >
              <span>{isExpanded ? 'Hide' : 'Change'}</span>
              {isExpanded ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
            </button>
          )}
        </div>
      </div>

      {/* Inline Missing Fallback Warning */}
      {soundState.fallbackWarning && (
        <div className="px-3 py-2 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-600 dark:text-amber-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{soundState.fallbackWarning}</span>
        </div>
      )}

      {/* Inline Validation Error */}
      {uploadError && (
        <div
          role="alert"
          className="px-3 py-2 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-600 dark:text-rose-300 text-xs font-semibold flex items-center gap-2"
        >
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{uploadError}</span>
        </div>
      )}

      {/* Expanded Sound Selector */}
      {isExpanded && (
        <div className="flex flex-col gap-2 pt-2 border-t border-[var(--border-subtle)]">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <button
              type="button"
              disabled={isSaving}
              onClick={() => audioInputRef.current?.click()}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-amber-500/10 border border-amber-500/40 text-xs font-bold text-[var(--accent-amber)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all disabled:opacity-50"
            >
              <Upload className="w-3.5 h-3.5" />
              <span>{isSaving ? 'Checking audio...' : 'Choose audio file'}</span>
            </button>
            <input
              ref={audioInputRef}
              type="file"
              aria-label="Choose custom alarm audio file"
              accept="audio/*,.mp3,.wav,.ogg,.m4a,.aac,.flac,.webm"
              className="hidden"
              onChange={handleAudioUpload}
            />

            {hasCustomSound && (
              <button
                type="button"
                onClick={() => {
                  stopPreview();
                  setUploadError(null);
                  onChange({ soundPreset: soundState.effectivePreset || defaultPreset, customAudioUrl: undefined });
                }}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-rose-500/10 border border-rose-500/30 text-xs font-semibold text-rose-500 hover:bg-rose-500/20 focus-visible:outline-2 focus-visible:outline-rose-500 flex items-center gap-1.5 active:scale-95 transition-all"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Remove custom sound</span>
              </button>
            )}
          </div>

          {/* Active Uploaded Sound Row */}
          {hasCustomSound && (
            <div className="flex items-center justify-between gap-2 px-3 py-2 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]">
              <div className="flex items-center gap-2 min-w-0">
                <Check className="w-4 h-4 text-[var(--accent-sage)] shrink-0" />
                <span className="text-xs font-bold text-[var(--text-primary)] truncate">
                  {soundState.kind === 'missing_fallback'
                    ? 'Missing custom audio (fallback active)'
                    : soundState.label}
                </span>
              </div>
              {soundState.effectiveCustomUri && (
                <button
                  type="button"
                  onClick={() => handlePreview(soundState.effectiveCustomUri!)}
                  aria-label={
                    isPlayingPreview && previewTarget === soundState.effectiveCustomUri
                      ? 'Stop custom audio preview'
                      : 'Play custom audio preview'
                  }
                  className="min-h-[44px] min-w-[44px] px-3 rounded-xl bg-[var(--accent-sage)] text-white flex items-center justify-center shrink-0 active:scale-95 transition-all"
                >
                  {isPlayingPreview && previewTarget === soundState.effectiveCustomUri ? (
                    <Pause className="w-4 h-4" />
                  ) : (
                    <Play className="w-4 h-4" />
                  )}
                </button>
              )}
            </div>
          )}

          {/* Built-in Presets (Semantic Button Rows >= 44px) */}
          <div className="flex flex-col gap-1.5 max-h-56 overflow-y-auto p-0.5">
            {SOUND_PRESET_CATALOG.map((preset) => {
              const isSelected = !hasCustomSound && (soundPreset || defaultPreset) === preset.id;
              const isPreviewingThis = isPlayingPreview && previewTarget === preset.id;
              return (
                <div key={preset.id} className="flex items-center gap-1.5">
                  <button
                    type="button"
                    aria-pressed={isSelected}
                    onClick={() => {
                      setUploadError(null);
                      onChange({
                        soundPreset: preset.id,
                        customAudioUrl: undefined,
                        fileName: preset.name
                      });
                    }}
                    className={`flex-1 min-h-[44px] px-3 py-2 rounded-xl text-xs font-semibold border text-left flex items-center justify-between gap-2 transition-all focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] ${
                      isSelected
                        ? 'bg-amber-500/15 border-[var(--accent-amber)] text-[var(--text-primary)]'
                        : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <span className="truncate">
                      {preset.id === defaultPreset ? `${preset.name} (Default)` : preset.name}
                    </span>
                    {isSelected && <Check className="w-4 h-4 text-[var(--accent-amber)] shrink-0" />}
                  </button>

                  <button
                    type="button"
                    aria-label={isPreviewingThis ? `Stop ${preset.name}` : `Preview ${preset.name}`}
                    onClick={() => handlePreview(preset.id)}
                    className="min-h-[44px] min-w-[44px] rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-primary)] hover:border-[var(--accent-amber)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center justify-center shrink-0 active:scale-95 transition-all"
                  >
                    {isPreviewingThis ? <Pause className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
                  </button>
                </div>
              );
            })}
          </div>

          <p className="text-[11px] text-[var(--text-muted)]">
            Supports MP3, WAV, OGG, M4A, AAC, FLAC, or WebM up to 5 MB (max 3 min).
          </p>
        </div>
      )}
    </div>
  );
};
