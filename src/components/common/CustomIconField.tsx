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
    <div className="flex flex-col gap-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] p-3">
      {/* Compact Summary Row */}
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-11 h-11 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex items-center justify-center overflow-hidden shrink-0">
            <EntityIcon
              icon={currentValue}
              fallback={defaultIcon}
              alt={label}
              sizeClass="w-11 h-11 rounded-xl object-cover"
              textClass="text-2xl leading-none"
            />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
              <ImageIcon className="w-3.5 h-3.5 text-[var(--accent-sage)] shrink-0" />
              <span className="truncate">{label}</span>
            </div>
            <div
              className={`text-[11px] truncate ${
                iconStatus.kind === 'missing_fallback' ? 'text-amber-500 font-semibold' : 'text-[var(--text-muted)]'
              }`}
            >
              {iconStatus.kind === 'missing_fallback'
                ? 'Custom image unavailable — showing default'
                : iconStatus.label}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 shrink-0">
          {isCustomized && (
            <button
              type="button"
              onClick={() => {
                setUploadError(null);
                onChange(defaultIcon);
              }}
              aria-label={`Reset ${label.toLowerCase()} to default`}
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
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-sage)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all"
            >
              <span>{isExpanded ? 'Hide' : 'Choose icon'}</span>
              {isExpanded ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
            </button>
          )}
        </div>
      </div>

      {/* Inline Fallback Warning */}
      {iconStatus.fallbackWarning && (
        <div className="px-3 py-2 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-600 dark:text-amber-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{iconStatus.fallbackWarning}</span>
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

      {/* Expanded Picker */}
      {isExpanded && (
        <div className="flex flex-col gap-2.5 pt-2 border-t border-[var(--border-subtle)]">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <button
              type="button"
              disabled={isSaving}
              onClick={() => fileInputRef.current?.click()}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/40 text-xs font-bold text-[var(--accent-sage)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] flex items-center gap-1.5 active:scale-95 transition-all disabled:opacity-50"
            >
              <Upload className="w-3.5 h-3.5" />
              <span>{isSaving ? 'Checking image...' : 'Choose image file'}</span>
            </button>
            <input
              ref={fileInputRef}
              type="file"
              aria-label="Choose custom icon image file"
              accept="image/png,image/jpeg,image/webp,image/gif,image/svg+xml,image/*"
              className="hidden"
              onChange={handleUpload}
            />

            <button
              type="button"
              onClick={() => {
                setUploadError(null);
                onChange(defaultIcon);
              }}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] active:scale-95 transition-all"
            >
              Use default icon ({defaultIcon})
            </button>
          </div>

          <div className="grid grid-cols-5 sm:grid-cols-6 gap-1.5 max-h-44 overflow-y-auto p-1">
            {presets.map((emoji) => {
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
                  className={`min-h-[44px] min-w-[44px] rounded-xl flex items-center justify-center text-lg transition-all focus-visible:outline-2 focus-visible:outline-[var(--accent-sage)] ${
                    selected
                      ? 'bg-[var(--accent-sage-light)] border-2 border-[var(--accent-sage)]'
                      : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/50'
                  }`}
                >
                  {emoji}
                </button>
              );
            })}
          </div>
          <p className="text-[11px] text-[var(--text-muted)]">
            Supports PNG, JPG, WebP, GIF, or SVG up to 4 MB.
          </p>
        </div>
      )}
    </div>
  );
};
