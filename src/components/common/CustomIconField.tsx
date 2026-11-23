import React, { useEffect, useRef, useState } from 'react';
import { AlertCircle, ChevronDown, ChevronUp, Image as ImageIcon, RotateCcw, Upload } from 'lucide-react';
import {
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  saveMediaAsset,
  StoredMediaAsset
} from '../../services/mediaStore';
import {
  ICON_PRESET_LIST,
  processAndValidateImageFile,
  resolveIconSelection
} from '../../utils/mediaValidation';
import { EntityIcon } from './EntityIcon';

export interface CustomIconFieldProps {
  value?: string | null;
  defaultIcon?: string;
  label?: string;
  presets?: string[];
  collapsible?: boolean;
  defaultExpanded?: boolean;
  onChange: (nextIcon: string) => void;
}

export const CustomIconField: React.FC<CustomIconFieldProps> = ({
  value,
  defaultIcon = '🎯',
  label = 'Custom Icon',
  presets = ICON_PRESET_LIST,
  collapsible = true,
  defaultExpanded = false,
  onChange
}) => {
  const currentValue = value || defaultIcon;
  const [isExpanded, setIsExpanded] = useState<boolean>(!collapsible || defaultExpanded);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState<boolean>(false);
  const [resolvedAsset, setResolvedAsset] = useState<StoredMediaAsset | null | undefined>(() =>
    isMediaRef(currentValue) ? getCachedMediaAssetSync(currentValue) : undefined
  );
  const [assetChecked, setAssetChecked] = useState<boolean>(() =>
    isMediaRef(currentValue) ? Boolean(getCachedMediaAssetSync(currentValue)) : true
  );

  const fileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    let active = true;
    setUploadError(null);
    if (!isMediaRef(currentValue)) {
      setResolvedAsset(undefined);
      setAssetChecked(true);
      return;
    }
    const cached = getCachedMediaAssetSync(currentValue);
    if (cached) {
      setResolvedAsset(cached);
      setAssetChecked(true);
      return;
    }
    setAssetChecked(false);
    getMediaAsset(currentValue)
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
  }, [currentValue]);

  const iconStatus = resolveIconSelection({
    icon: currentValue,
    defaultIcon,
    asset: resolvedAsset,
    assetChecked
  });

  const isCustomized = Boolean(value && value !== defaultIcon);

  const handleUpload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    setUploadError(null);
    const inputEl = event.currentTarget;
    const file = inputEl.files?.[0];
    if (!file) return;

    setIsSaving(true);
    try {
      const processed = await processAndValidateImageFile(file);
      if (!processed.ok) {
        setUploadError(processed.error);
        return;
      }
      const mediaRef = await saveMediaAsset(processed.dataUri, file.name, 'img');
      onChange(mediaRef);
    } catch {
      setUploadError('Unable to save selected image on this device.');
    } finally {
      inputEl.value = '';
      setIsSaving(false);
    }
  };

  return (
    <div className="flex flex-col gap-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] p-3">
      {/* Compact Summary Row with 1-tap Upload */}
      <div className="flex items-center justify-between gap-2.5 flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-11 h-11 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center overflow-hidden shrink-0">
            <EntityIcon
              icon={currentValue}
              fallback={defaultIcon}
              alt={label}
              sizeClass="w-11 h-11 rounded-[10px] object-cover"
              textClass="text-2xl leading-none"
            />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
              <ImageIcon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)] shrink-0" />
              <span className="truncate">{label}</span>
            </div>
            <div
              className={`text-[11px] truncate ${
                iconStatus.kind === 'missing_fallback' ? 'text-[var(--warn)] font-medium' : 'text-[var(--text-2)]'
              }`}
            >
              {iconStatus.kind === 'missing_fallback'
                ? 'Custom image unavailable — showing default'
                : iconStatus.label}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 shrink-0 flex-wrap">
          <button
            type="button"
            disabled={isSaving}
            onClick={() => fileInputRef.current?.click()}
            className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90 focus-visible:outline-2 focus-visible:outline-[var(--ember)] flex items-center gap-1.5 transition-opacity disabled:opacity-50"
          >
            <Upload className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{isSaving ? 'Checking...' : 'Upload image'}</span>
          </button>

          {isCustomized && (
            <button
              type="button"
              onClick={() => {
                setUploadError(null);
                onChange(defaultIcon);
              }}
              aria-label={`Remove custom ${label.toLowerCase()}`}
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
              <span>{isExpanded ? 'Hide emojis' : 'Pick emoji'}</span>
              {isExpanded ? <ChevronUp className="w-3.5 h-3.5 stroke-[1.75]" /> : <ChevronDown className="w-3.5 h-3.5 stroke-[1.75]" />}
            </button>
          )}
        </div>
      </div>

      <input
        ref={fileInputRef}
        type="file"
        aria-label="Choose custom icon image file"
        accept="image/png,image/jpeg,image/webp,image/gif,image/svg+xml,image/*"
        className="hidden"
        onChange={handleUpload}
      />

      {/* Inline Fallback Warning */}
      {iconStatus.fallbackWarning && (
        <div className="px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--warn)] text-[var(--warn)] text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 stroke-[1.75] shrink-0" />
          <span>{iconStatus.fallbackWarning}</span>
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

      {/* Optional Emoji Preset Drawer */}
      {isExpanded && (
        <div className="flex flex-col gap-2.5 pt-2.5 border-t border-[var(--line)]">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-[11px] font-medium text-[var(--text-2)]">Preset emoji icons</span>
            <button
              type="button"
              onClick={() => {
                setUploadError(null);
                onChange(defaultIcon);
              }}
              className="min-h-[44px] px-3 py-2 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] focus-visible:outline-2 focus-visible:outline-[var(--ember)] transition-colors"
            >
              Use default icon
            </button>
          </div>

          <div className="grid grid-cols-5 sm:grid-cols-6 gap-1.5 max-h-44 overflow-y-auto p-0.5">
            {presets.map(emoji => {
              const selected = currentValue === emoji;
              return (
                <button
                  key={emoji}
                  type="button"
                  aria-label={`Select icon ${emoji}`}
                  aria-pressed={selected}
                  onClick={() => {
                    setUploadError(null);
                    onChange(emoji);
                  }}
                  className={`min-h-[44px] min-w-[44px] rounded-[10px] flex items-center justify-center text-lg transition-colors focus-visible:outline-2 focus-visible:outline-[var(--ember)] ${
                    selected
                      ? 'bg-[var(--ember-soft)] border border-[var(--ember)]'
                      : 'bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {emoji}
                </button>
              );
            })}
          </div>
          <p className="text-[11px] text-[var(--text-2)]">
            Images: PNG, JPG, WebP, GIF, or SVG up to 4 MB.
          </p>
        </div>
      )}
    </div>
  );
};
