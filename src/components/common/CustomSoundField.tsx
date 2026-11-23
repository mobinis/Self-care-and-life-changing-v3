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
      .then(asset => {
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
  const isNonDefault =
    hasCustomSound || (Boolean(soundPreset) && soundPreset !== defaultPreset && soundPreset !== 'default');
  const activePreviewId =
    soundState.kind === 'custom_ready' && soundState.effectiveCustomUri
      ? soundState.effectiveCustomUri
      : soundState.effectivePreset;

  return (
    <div className="flex flex-col gap-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] p-3">
      {/* Compact Summary Row with 1-tap Upload & Play/Stop Preview */}
      <div className="flex items-center justify-between gap-2.5 flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
            <Music className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-medium text-[var(--text)] truncate">{label}</div>
            <div
              className={`text-[11px] truncate ${
                soundState.kind === 'missing_fallback' ? 'text-[var(--warn)] font-medium' : 'text-[var(--text-2)]'
              }`}
            >
              {soundState.label}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 shrink-0 flex-wrap">
          <button
            type="button"
            disabled={isSaving}
            onClick={() => audioInputRef.current?.click()}
            className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center gap-1.5 transition-opacity disabled:opacity-50"
          >
            <Upload className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{isSaving ? 'Checking...' : 'Upload audio'}</span>
          </button>

          <button
            type="button"
            onClick={() => handlePreview(activePreviewId)}
            aria-label={isPlayingPreview ? 'Stop sound preview' : 'Preview selected sound'}
            className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center gap-1.5 transition-colors"
          >
            {isPlayingPreview ? <Pause className="w-3.5 h-3.5 stroke-[1.75]" /> : <Play className="w-3.5 h-3.5 stroke-[1.75]" />}
            <span>{isPlayingPreview ? 'Stop' : 'Play'}</span>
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
              className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center gap-1.5 transition-colors"
            >
              <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Reset</span>
            </button>
          )}

          {collapsible && (
            <button
              type="button"
              onClick={() => setIsExpanded(prev => !prev)}
              aria-expanded={isExpanded}
              className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center gap-1.5 transition-colors"
            >
              <span>{isExpanded ? 'Hide tones' : 'Select sound'}</span>
              {isExpanded ? <ChevronUp className="w-3.5 h-3.5 stroke-[1.75]" /> : <ChevronDown className="w-3.5 h-3.5 stroke-[1.75]" />}
            </button>
          )}
        </div>
      </div>

      <input
        ref={audioInputRef}
        type="file"
        aria-label="Choose custom alarm audio file"
        accept="audio/*,.mp3,.wav,.ogg,.m4a,.aac,.flac,.webm"
        className="hidden"
        onChange={handleAudioUpload}
      />

      {/* Inline Missing Fallback Warning */}
      {soundState.fallbackWarning && (
        <div className="px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--warn)] text-[var(--warn)] text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 stroke-[1.75] shrink-0" />
          <span>{soundState.fallbackWarning}</span>
        </div>
      )}

      {/* Inline Validation Error */}
      {uploadError && (
        <div
          role="alert"
          className="px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--danger)] text-[var(--danger)] text-xs font-medium flex items-center gap-2"
        >
          <AlertCircle className="w-4 h-4 stroke-[1.75] shrink-0" />
          <span>{uploadError}</span>
        </div>
      )}

      {/* Built-in Tones & Custom Sound Management */}
      {isExpanded && (
        <div className="flex flex-col gap-2 pt-2.5 border-t border-[var(--line)]">
          {/* Active Uploaded Sound Row */}
          {hasCustomSound && (
            <div className="flex items-center justify-between gap-2 px-3 py-2 rounded-[10px] bg-[var(--ember-soft)] border border-[var(--ember)]">
              <div className="flex items-center gap-2 min-w-0">
                <Check className="w-4 h-4 stroke-[2] text-[var(--ember-text)] shrink-0" />
                <span className="text-xs font-medium text-[var(--text)] truncate">
                  {soundState.kind === 'missing_fallback'
                    ? 'Missing custom audio (fallback active)'
                    : soundState.label}
                </span>
              </div>
              <div className="flex items-center gap-1.5 shrink-0">
                {soundState.effectiveCustomUri && (
                  <button
                    type="button"
                    onClick={() => handlePreview(soundState.effectiveCustomUri!)}
                    aria-label={
                      isPlayingPreview && previewTarget === soundState.effectiveCustomUri
                        ? 'Stop custom audio preview'
                        : 'Play custom audio preview'
                    }
                    className="min-h-[44px] min-w-[44px] px-3 rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center shrink-0 transition-opacity hover:opacity-90"
                  >
                    {isPlayingPreview && previewTarget === soundState.effectiveCustomUri ? (
                      <Pause className="w-4 h-4 stroke-[1.75]" />
                    ) : (
                      <Play className="w-4 h-4 stroke-[1.75]" />
                    )}
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => {
                    stopPreview();
                    setUploadError(null);
                    onChange({ soundPreset: soundState.effectivePreset || defaultPreset, customAudioUrl: undefined });
                  }}
                  aria-label="Remove custom sound"
                  className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--danger)] text-xs font-medium text-[var(--danger)] flex items-center gap-1.5 transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Remove custom sound</span>
                </button>
              </div>
            </div>
          )}

          {/* Built-in Presets (Semantic Button Rows >= 44px) */}
          <div className="flex flex-col gap-1.5 max-h-56 overflow-y-auto p-0.5">
            {SOUND_PRESET_CATALOG.map(preset => {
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
                    className={`flex-1 min-h-[44px] px-3 py-2 rounded-[10px] text-xs font-medium border text-left flex items-center justify-between gap-2 transition-colors focus-visible:outline-2 focus-visible:outline-[var(--ember)] ${
                      isSelected
                        ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                        : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <span className="truncate">
                      {preset.id === defaultPreset ? `${preset.name} (Default)` : preset.name}
                    </span>
                    {isSelected && <Check className="w-4 h-4 stroke-[2] text-[var(--ember-text)] shrink-0" />}
                  </button>

                  <button
                    type="button"
                    aria-label={isPreviewingThis ? `Stop ${preset.name}` : `Preview ${preset.name}`}
                    onClick={() => handlePreview(preset.id)}
                    className="min-h-[44px] min-w-[44px] rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center justify-center shrink-0 transition-colors"
                  >
                    {isPreviewingThis ? (
                      <Pause className="w-4 h-4 stroke-[1.75]" />
                    ) : (
                      <Volume2 className="w-4 h-4 stroke-[1.75]" />
                    )}
                  </button>
                </div>
              );
            })}
          </div>

          <p className="text-[11px] text-[var(--text-2)]">
            Audio: MP3, WAV, OGG, M4A, AAC, FLAC, or WebM up to 5 MB (max 3 min).
          </p>
        </div>
      )}
    </div>
  );
};
