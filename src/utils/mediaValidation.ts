import {
  getCachedMediaAssetSync,
  isMediaRef,
  StoredMediaAsset
} from '../services/mediaStore';

export const MAX_CUSTOM_ICON_BYTES = 4 * 1024 * 1024; // 4 MB
export const MAX_CUSTOM_AUDIO_BYTES = 5 * 1024 * 1024; // 5 MB
export const MAX_CUSTOM_IMAGE_DIMENSION = 4096;
export const MAX_CUSTOM_AUDIO_DURATION_SEC = 180; // 3 minutes

export const ALLOWED_IMAGE_MIME_TYPES = [
  'image/png',
  'image/jpeg',
  'image/jpg',
  'image/webp',
  'image/gif',
  'image/svg+xml'
] as const;

export const ALLOWED_IMAGE_EXTENSIONS = ['png', 'jpg', 'jpeg', 'webp', 'gif', 'svg'] as const;

export const ALLOWED_AUDIO_MIME_TYPES = [
  'audio/mpeg',
  'audio/mp3',
  'audio/wav',
  'audio/wave',
  'audio/x-wav',
  'audio/ogg',
  'audio/mp4',
  'audio/x-m4a',
  'audio/aac',
  'audio/flac',
  'audio/x-flac',
  'audio/webm'
] as const;

export const ALLOWED_AUDIO_EXTENSIONS = ['mp3', 'wav', 'ogg', 'm4a', 'aac', 'flac', 'webm'] as const;

export interface SoundPresetOption {
  id: string;
  name: string;
}

export const SOUND_PRESET_CATALOG: SoundPresetOption[] = [
  { id: 'zen_bell', name: 'Zen Temple Bell' },
  { id: 'tibetan_bell', name: 'Tibetan Meditation Bell' },
  { id: 'sine_chime', name: 'Harmonic Sine Chime' },
  { id: 'crystal_chime', name: 'Crystal Chime' },
  { id: 'gentle_harp', name: 'Gentle Harp' },
  { id: 'digital_pulse', name: 'Digital Pulse' },
  { id: 'referee_whistle', name: 'Coach Whistle' },
  { id: 'digital_siren', name: 'Digital Siren' },
  { id: 'urgent_beacon', name: 'Urgent Beacon' },
  { id: 'calm_bell', name: 'Calm Bell' }
];

export const ICON_PRESET_LIST = [
  '🎯', '🔔', '⏰', '✨', '🌱', '☀️', '🌙', '💧',
  '🏃', '🏋️', '🧘', '📚', '💻', '✍️', '🎨', '🛠️',
  '🧭', '✈️', '🍎', '🛌', '🤝', '🏆', '🔥', '⭐',
  '💎', '🎸', '🎒', '🧹', '🧼', '🕌'
];

export interface ValidationOutcome {
  valid: boolean;
  error?: string;
}

function extractExtension(fileName: string): string {
  const clean = (fileName || '').trim().toLowerCase();
  const lastDot = clean.lastIndexOf('.');
  if (lastDot < 0 || lastDot === clean.length - 1) return '';
  return clean.slice(lastDot + 1);
}

export function validateImageFileMeta(file: {
  name: string;
  type?: string;
  size: number;
}): ValidationOutcome {
  if (!file || typeof file.size !== 'number' || file.size <= 0) {
    return { valid: false, error: 'Selected image file is empty.' };
  }

  if (file.size > MAX_CUSTOM_ICON_BYTES) {
    return {
      valid: false,
      error: `Image is too large (${(file.size / (1024 * 1024)).toFixed(1)} MB). Maximum allowed size is 4 MB.`
    };
  }

  const mime = (file.type || '').trim().toLowerCase();
  const ext = extractExtension(file.name);

  if (mime) {
    if (!(ALLOWED_IMAGE_MIME_TYPES as readonly string[]).includes(mime) && !mime.startsWith('image/')) {
      return {
        valid: false,
        error: 'Unsupported image format. Please choose a PNG, JPG, WebP, GIF, or SVG file.'
      };
    }
    if (mime === 'image/x-icon' || mime === 'image/tiff') {
      // Allow only common web-safe image formats
      return {
        valid: false,
        error: 'Unsupported image format. Please choose a PNG, JPG, WebP, GIF, or SVG file.'
      };
    }
  } else if (!(ALLOWED_IMAGE_EXTENSIONS as readonly string[]).includes(ext)) {
    return {
      valid: false,
      error: 'Unsupported image file extension. Please use PNG, JPG, WebP, GIF, or SVG.'
    };
  }

  if (ext && !(ALLOWED_IMAGE_EXTENSIONS as readonly string[]).includes(ext) && !mime.startsWith('image/')) {
    return {
      valid: false,
      error: 'Unsupported image file extension. Please use PNG, JPG, WebP, GIF, or SVG.'
    };
  }

  return { valid: true };
}

export function validateImageDimensions(width: number, height: number): ValidationOutcome {
  if (!Number.isFinite(width) || !Number.isFinite(height) || width < 1 || height < 1) {
    return { valid: false, error: 'Image could not be decoded or has invalid dimensions.' };
  }
  if (width > MAX_CUSTOM_IMAGE_DIMENSION || height > MAX_CUSTOM_IMAGE_DIMENSION) {
    return {
      valid: false,
      error: `Image dimensions (${width}x${height}) exceed the maximum ${MAX_CUSTOM_IMAGE_DIMENSION}x${MAX_CUSTOM_IMAGE_DIMENSION} limit.`
    };
  }
  return { valid: true };
}

export function validateAudioFileMeta(file: {
  name: string;
  type?: string;
  size: number;
}): ValidationOutcome {
  if (!file || typeof file.size !== 'number' || file.size <= 0) {
    return { valid: false, error: 'Selected audio file is empty.' };
  }

  if (file.size > MAX_CUSTOM_AUDIO_BYTES) {
    return {
      valid: false,
      error: `Audio file is too large (${(file.size / (1024 * 1024)).toFixed(1)} MB). Maximum allowed size is 5 MB.`
    };
  }

  const mime = (file.type || '').trim().toLowerCase();
  const ext = extractExtension(file.name);

  if (mime) {
    const isAllowedMime =
      (ALLOWED_AUDIO_MIME_TYPES as readonly string[]).includes(mime) ||
      mime.startsWith('audio/');
    if (!isAllowedMime) {
      return {
        valid: false,
        error: 'Unsupported audio format. Please choose an MP3, WAV, OGG, M4A, AAC, FLAC, or WebM audio file.'
      };
    }
  } else if (!(ALLOWED_AUDIO_EXTENSIONS as readonly string[]).includes(ext)) {
    return {
      valid: false,
      error: 'Unsupported audio file extension. Please use MP3, WAV, OGG, M4A, AAC, or FLAC.'
    };
  }

  return { valid: true };
}

export function validateAudioDuration(durationSeconds: number): ValidationOutcome {
  if (typeof durationSeconds !== 'number' || Number.isNaN(durationSeconds)) {
    return { valid: false, error: 'Audio duration could not be read.' };
  }
  if (durationSeconds === Infinity) {
    // Allow streaming/metadata-less container only if within byte limit
    return { valid: true };
  }
  if (durationSeconds <= 0) {
    return { valid: false, error: 'Audio file appears empty or unreadable.' };
  }
  if (durationSeconds > MAX_CUSTOM_AUDIO_DURATION_SEC) {
    return {
      valid: false,
      error: `Audio is too long (${Math.round(durationSeconds)}s). Please pick a sound clip up to ${MAX_CUSTOM_AUDIO_DURATION_SEC}s.`
    };
  }
  return { valid: true };
}

export function isCustomAudioRef(value?: string | null): boolean {
  if (!value || typeof value !== 'string') return false;
  return (
    isMediaRef(value) ||
    value.startsWith('data:audio') ||
    value.startsWith('blob:') ||
    value.startsWith('http://') ||
    value.startsWith('https://')
  );
}

export function isCustomImageRef(value?: string | null): boolean {
  if (!value || typeof value !== 'string') return false;
  return (
    isMediaRef(value) ||
    value.startsWith('data:image') ||
    value.startsWith('blob:') ||
    value.startsWith('http://') ||
    value.startsWith('https://') ||
    value.startsWith('/')
  );
}

export function getPresetSoundLabel(presetId?: string | null): string {
  if (!presetId || presetId === 'default' || presetId === '') {
    return 'Default sound';
  }
  const found = SOUND_PRESET_CATALOG.find(item => item.id === presetId);
  if (found) return found.name;
  return presetId.replace(/_/g, ' ').replace(/\b\w/g, c => c.toUpperCase());
}

export interface ResolvedSoundSelection {
  kind: 'default' | 'preset' | 'custom_ready' | 'missing_fallback';
  label: string;
  effectivePreset: string;
  effectiveCustomUri?: string;
  fallbackWarning?: string;
}

export function resolveSoundSelection(params: {
  soundPreset?: string | null;
  customAudioUrl?: string | null;
  customAudioKey?: string | null;
  defaultPreset?: string;
  asset?: StoredMediaAsset | null;
  assetChecked?: boolean;
}): ResolvedSoundSelection {
  const defaultPreset = params.defaultPreset || 'zen_bell';
  const rawPreset =
    params.soundPreset && params.soundPreset !== 'custom' && params.soundPreset !== 'default'
      ? params.soundPreset
      : defaultPreset;

  const customCandidate = params.customAudioUrl || params.customAudioKey || (
    isCustomAudioRef(params.soundPreset) ? params.soundPreset : undefined
  );

  if (customCandidate && isCustomAudioRef(customCandidate)) {
    if (isMediaRef(customCandidate)) {
      const resolvedAsset =
        params.asset !== undefined ? params.asset : getCachedMediaAssetSync(customCandidate);

      if (resolvedAsset && resolvedAsset.dataUri) {
        return {
          kind: 'custom_ready',
          label: resolvedAsset.fileName || 'Custom sound',
          effectivePreset: rawPreset,
          effectiveCustomUri: customCandidate
        };
      }

      if (params.assetChecked || params.asset === null) {
        return {
          kind: 'missing_fallback',
          label: `${getPresetSoundLabel(rawPreset)} (fallback)`,
          effectivePreset: rawPreset,
          effectiveCustomUri: undefined,
          fallbackWarning: 'Custom sound file is unavailable on this device. Using fallback sound.'
        };
      }

      return {
        kind: 'custom_ready',
        label: 'Custom sound',
        effectivePreset: rawPreset,
        effectiveCustomUri: customCandidate
      };
    }

    return {
      kind: 'custom_ready',
      label: 'Custom sound file',
      effectivePreset: rawPreset,
      effectiveCustomUri: customCandidate
    };
  }

  if (!params.soundPreset || params.soundPreset === 'default') {
    return {
      kind: 'default',
      label: 'Default sound',
      effectivePreset: defaultPreset
    };
  }

  return {
    kind: 'preset',
    label: getPresetSoundLabel(params.soundPreset),
    effectivePreset: rawPreset
  };
}

export interface ResolvedIconSelection {
  kind: 'default' | 'emoji' | 'custom_image' | 'missing_fallback';
  effectiveIcon: string;
  label: string;
  fallbackWarning?: string;
}

export function resolveIconSelection(params: {
  icon?: string | null;
  defaultIcon?: string;
  asset?: StoredMediaAsset | null;
  assetChecked?: boolean;
}): ResolvedIconSelection {
  const fallbackIcon = params.defaultIcon || '🎯';
  const icon = params.icon;

  if (!icon || icon === fallbackIcon) {
    return {
      kind: 'default',
      effectiveIcon: fallbackIcon,
      label: 'Default icon'
    };
  }

  if (isMediaRef(icon)) {
    const resolvedAsset =
      params.asset !== undefined ? params.asset : getCachedMediaAssetSync(icon);
    if (resolvedAsset && resolvedAsset.dataUri) {
      return {
        kind: 'custom_image',
        effectiveIcon: resolvedAsset.dataUri,
        label: resolvedAsset.fileName || 'Custom image'
      };
    }
    if (params.assetChecked || params.asset === null) {
      return {
        kind: 'missing_fallback',
        effectiveIcon: fallbackIcon,
        label: 'Default icon (fallback)',
        fallbackWarning: 'Custom icon file is unavailable on this device. Showing default icon.'
      };
    }
    return {
      kind: 'custom_image',
      effectiveIcon: icon,
      label: 'Custom image'
    };
  }

  if (isCustomImageRef(icon)) {
    return {
      kind: 'custom_image',
      effectiveIcon: icon,
      label: 'Custom image'
    };
  }

  return {
    kind: 'emoji',
    effectiveIcon: icon,
    label: 'Selected icon'
  };
}

function readFileAsDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read file from device.'));
    reader.onload = (e) => {
      const result = e.target?.result;
      if (typeof result === 'string' && result.startsWith('data:')) {
        resolve(result);
      } else {
        reject(new Error('File could not be encoded cleanly.'));
      }
    };
    reader.readAsDataURL(file);
  });
}

export async function processAndValidateImageFile(
  file: File
): Promise<{ ok: true; dataUri: string } | { ok: false; error: string }> {
  const metaCheck = validateImageFileMeta({
    name: file.name,
    type: file.type,
    size: file.size
  });
  if (!metaCheck.valid) {
    return { ok: false, error: metaCheck.error || 'Invalid image file.' };
  }

  try {
    const rawDataUrl = await readFileAsDataUrl(file);
    if (typeof window === 'undefined' || typeof window.Image === 'undefined') {
      return { ok: true, dataUri: rawDataUrl };
    }

    return await new Promise((resolve) => {
      const img = new window.Image();
      img.onerror = () => {
        resolve({ ok: false, error: 'Could not decode selected image. The file may be corrupted.' });
      };
      img.onload = () => {
        const width = img.naturalWidth || img.width;
        const height = img.naturalHeight || img.height;
        const dimCheck = validateImageDimensions(width, height);
        if (!dimCheck.valid) {
          resolve({ ok: false, error: dimCheck.error || 'Invalid image dimensions.' });
          return;
        }

        const maxDim = 160;
        let outW = width;
        let outH = height;
        if (outW > outH) {
          if (outW > maxDim) {
            outH = Math.max(1, Math.round((outH * maxDim) / outW));
            outW = maxDim;
          }
        } else if (outH > maxDim) {
          outW = Math.max(1, Math.round((outW * maxDim) / outH));
          outH = maxDim;
        }

        try {
          const canvas = document.createElement('canvas');
          canvas.width = outW;
          canvas.height = outH;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            resolve({ ok: true, dataUri: rawDataUrl });
            return;
          }
          ctx.drawImage(img, 0, 0, outW, outH);
          let compact = canvas.toDataURL('image/webp', 0.85);
          if (!compact.startsWith('data:image/webp')) {
            compact = canvas.toDataURL('image/png');
          }
          resolve({ ok: true, dataUri: compact });
        } catch {
          resolve({ ok: true, dataUri: rawDataUrl });
        }
      };
      img.src = rawDataUrl;
    });
  } catch (err: any) {
    return { ok: false, error: err?.message || 'Failed to read image file.' };
  }
}

export async function processAndValidateAudioFile(
  file: File
): Promise<{ ok: true; dataUri: string; durationSec?: number } | { ok: false; error: string }> {
  const metaCheck = validateAudioFileMeta({
    name: file.name,
    type: file.type,
    size: file.size
  });
  if (!metaCheck.valid) {
    return { ok: false, error: metaCheck.error || 'Invalid audio file.' };
  }

  try {
    const rawDataUrl = await readFileAsDataUrl(file);
    if (!rawDataUrl.startsWith('data:audio') && !rawDataUrl.startsWith('data:video/webm') && !rawDataUrl.startsWith('data:application/ogg')) {
      return {
        ok: false,
        error: 'Selected file does not appear to be a playable audio clip.'
      };
    }

    if (typeof window === 'undefined' || typeof Audio === 'undefined') {
      return { ok: true, dataUri: rawDataUrl };
    }

    return await new Promise((resolve) => {
      let settled = false;
      const audio = new Audio();
      const finish = (outcome: { ok: true; dataUri: string; durationSec?: number } | { ok: false; error: string }) => {
        if (settled) return;
        settled = true;
        audio.onloadedmetadata = null;
        audio.onerror = null;
        audio.src = '';
        resolve(outcome);
      };

      const timeout = setTimeout(() => {
        finish({ ok: true, dataUri: rawDataUrl });
      }, 2500);

      audio.onloadedmetadata = () => {
        clearTimeout(timeout);
        const durCheck = validateAudioDuration(audio.duration);
        if (!durCheck.valid) {
          finish({ ok: false, error: durCheck.error || 'Audio duration is not supported.' });
          return;
        }
        finish({ ok: true, dataUri: rawDataUrl, durationSec: audio.duration });
      };

      audio.onerror = () => {
        clearTimeout(timeout);
        finish({
          ok: false,
          error: 'Could not play or decode this audio file. Please try an MP3, WAV, OGG, or M4A file.'
        });
      };

      audio.preload = 'metadata';
      audio.src = rawDataUrl;
    });
  } catch (err: any) {
    return { ok: false, error: err?.message || 'Failed to read audio file.' };
  }
}
