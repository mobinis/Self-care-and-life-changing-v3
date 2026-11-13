import React, { useState, useRef, useEffect } from 'react';
import { Image, Upload, Music, Volume2, Check, X, Play, Pause } from 'lucide-react';
import {
  saveMediaAsset,
  getMediaAsset,
  getCachedMediaAssetSync,
  isMediaRef
} from '../../services/mediaStore';
import { soundManager } from '../../utils/soundHaptics';
import { EntityIcon } from './EntityIcon';

interface CustomMediaPickerProps {
  currentIconUrl?: string;
  currentAudioUrl?: string;
  onSelectIcon?: (url: string) => void;
  onSelectAudio?: (url: string, name?: string) => void;
  showIconPicker?: boolean;
  showAudioPicker?: boolean;
}

const PRESET_ICONS = [
  '✈️', '🎒', '🍳', '🚶', '📚', '💻', '🧘', '🏕️', '🏆', '🎯',
  '💡', '🌱', '🎨', '🚀', '⭐', '🔥', '💧', '🍎', '🏋️', '🛌',
  '🎸', '🛠️', '🧭', '🗺️', '⛰️', '🏖️', '🧪', '📝', '🤝', '💎'
];

const PRESET_SOUNDS = [
  { id: 'zen_bell', name: '🔔 Zen Temple Bell', type: 'preset' },
  { id: 'crystal_chime', name: '✨ Crystal Chime', type: 'preset' },
  { id: 'digital_pulse', name: '⚡ Digital Pulse', type: 'preset' },
  { id: 'gentle_harp', name: '🎵 Gentle Harp', type: 'preset' },
  { id: 'urgent_beacon', name: '🚨 Urgent Beacon', type: 'preset' }
];

export const CustomMediaPicker: React.FC<CustomMediaPickerProps> = ({
  currentIconUrl = '🎯',
  currentAudioUrl = 'zen_bell',
  onSelectIcon,
  onSelectAudio,
  showIconPicker = true,
  showAudioPicker = true
}) => {
  const [selectedIcon, setSelectedIcon] = useState<string>(currentIconUrl || '🎯');
  const [selectedAudio, setSelectedAudio] = useState<string>(currentAudioUrl || 'zen_bell');
  const [audioFileName, setAudioFileName] = useState<string>('');
  const [isPlayingPreview, setIsPlayingPreview] = useState<boolean>(false);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [isSavingMedia, setIsSavingMedia] = useState<boolean>(false);

  const imageInputRef = useRef<HTMLInputElement>(null);
  const audioInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    setSelectedIcon(currentIconUrl || '🎯');
  }, [currentIconUrl]);

  useEffect(() => {
    const nextAudio = currentAudioUrl || 'zen_bell';
    setSelectedAudio(nextAudio);
    if (isMediaRef(nextAudio)) {
      const cached = getCachedMediaAssetSync(nextAudio);
      if (cached?.fileName) {
        setAudioFileName(cached.fileName);
      } else {
        getMediaAsset(nextAudio).then(asset => {
          if (asset?.fileName) setAudioFileName(asset.fileName);
        }).catch(() => {});
      }
    }
  }, [currentAudioUrl]);

  useEffect(() => {
    return () => {
      soundManager.stopContinuousAlarm();
    };
  }, []);

  const handleImageUpload = (event: React.ChangeEvent<HTMLInputElement>) => {
    setUploadError(null);
    const file = event.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      setUploadError('Please select a valid image file (PNG, JPG, SVG, WebP).');
      return;
    }

    if (file.size > 4 * 1024 * 1024) {
      setUploadError('Image size should be under 4MB.');
      return;
    }

    setIsSavingMedia(true);
    const reader = new FileReader();
    reader.onerror = () => {
      setUploadError('Failed to read image file from device.');
      setIsSavingMedia(false);
    };
    reader.onload = (e) => {
      const rawUrl = e.target?.result as string;
      const img = new window.Image();
      img.onerror = () => {
        setUploadError('Could not decode selected image.');
        setIsSavingMedia(false);
      };
      img.onload = async () => {
        try {
          const canvas = document.createElement('canvas');
          const maxDim = 160;
          let width = img.width || 160;
          let height = img.height || 160;
          if (width > height) {
            if (width > maxDim) {
              height = Math.max(1, Math.round((height * maxDim) / width));
              width = maxDim;
            }
          } else {
            if (height > maxDim) {
              width = Math.max(1, Math.round((width * maxDim) / height));
              height = maxDim;
            }
          }
          canvas.width = width;
          canvas.height = height;
          const ctx = canvas.getContext('2d');
          let compactDataUrl = rawUrl;
          if (ctx) {
            ctx.drawImage(img, 0, 0, width, height);
            compactDataUrl = canvas.toDataURL('image/webp', 0.85);
            if (!compactDataUrl.startsWith('data:image/webp')) {
              compactDataUrl = canvas.toDataURL('image/png');
            }
          }
          const mediaRef = await saveMediaAsset(compactDataUrl, file.name, 'img');
          setSelectedIcon(mediaRef);
          if (onSelectIcon) onSelectIcon(mediaRef);
        } catch {
          setUploadError('Failed to save custom logo asset.');
        } finally {
          setIsSavingMedia(false);
        }
      };
      img.src = rawUrl;
    };
    reader.readAsDataURL(file);
    event.target.value = '';
  };

  const handleAudioUpload = (event: React.ChangeEvent<HTMLInputElement>) => {
    setUploadError(null);
    const file = event.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('audio/') && !file.name.match(/\.(mp3|wav|ogg|m4a|aac|flac)$/i)) {
      setUploadError('Please select a valid audio file (.mp3, .wav, .ogg, .m4a).');
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      setUploadError('Audio file is too large (max 5MB).');
      return;
    }

    setIsSavingMedia(true);
    setAudioFileName(file.name);
    const reader = new FileReader();
    reader.onerror = () => {
      setUploadError('Failed to read audio file from device.');
      setIsSavingMedia(false);
    };
    reader.onload = async (e) => {
      try {
        const dataUri = e.target?.result as string;
        const mediaRef = await saveMediaAsset(dataUri, file.name, 'aud');
        setSelectedAudio(mediaRef);
        if (onSelectAudio) onSelectAudio(mediaRef, file.name);
      } catch {
        setUploadError('Failed to save uploaded audio asset.');
      } finally {
        setIsSavingMedia(false);
      }
    };
    reader.readAsDataURL(file);
    event.target.value = '';
  };

  const previewAudio = async (audioUriOrId: string) => {
    soundManager.stopContinuousAlarm();

    if (isPlayingPreview) {
      setIsPlayingPreview(false);
      return;
    }

    try {
      if (isMediaRef(audioUriOrId) || audioUriOrId.startsWith('data:audio')) {
        setIsPlayingPreview(true);
        const started = await soundManager.playCustomAudio(audioUriOrId, false, () => {
          setIsPlayingPreview(false);
        });
        if (!started) {
          setIsPlayingPreview(false);
        }
      } else {
        setIsPlayingPreview(true);
        soundManager.playPresetPreview(audioUriOrId);
        setTimeout(() => setIsPlayingPreview(false), 900);
      }
    } catch {
      setIsPlayingPreview(false);
    }
  };

  const isCustomUploadedIcon =
    isMediaRef(selectedIcon) || selectedIcon.startsWith('data:image') || selectedIcon.startsWith('http');
  const isCustomUploadedAudio =
    isMediaRef(selectedAudio) || selectedAudio.startsWith('data:audio');

  return (
    <div className="flex flex-col gap-4 p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
      {uploadError && (
        <div className="p-2.5 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-400 text-xs font-semibold flex items-center gap-2">
          <X className="w-4 h-4 shrink-0" />
          <span>{uploadError}</span>
        </div>
      )}

      {/* ICON / LOGO SELECTOR */}
      {showIconPicker && (
        <div className="flex flex-col gap-2.5">
          <div className="flex items-center justify-between gap-2">
            <label className="text-xs font-bold text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-1.5">
              <Image className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
              <span>Custom Logo / Icon</span>
            </label>

            <button
              type="button"
              disabled={isSavingMedia}
              onClick={() => imageInputRef.current?.click()}
              className="text-[11px] font-bold text-[var(--accent-sage)] flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 active:scale-95 transition-all disabled:opacity-50"
            >
              <Upload className="w-3 h-3" />
              <span>{isSavingMedia ? 'Saving...' : 'Upload Image'}</span>
            </button>
            <input
              ref={imageInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={handleImageUpload}
            />
          </div>

          <div className="flex items-center gap-3 p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
            <div className="w-12 h-12 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center overflow-hidden shrink-0 shadow-inner">
              <EntityIcon icon={selectedIcon} alt="Custom logo" sizeClass="w-12 h-12" textClass="text-2xl" />
            </div>
            <div className="flex flex-col min-w-0">
              <span className="text-xs font-bold text-[var(--text-primary)]">Selected Visual Identity</span>
              <span className="text-[11px] text-[var(--text-muted)] truncate">
                {isCustomUploadedIcon ? 'Custom Uploaded Image (IndexedDB Media)' : 'Preset Emoji Identity'}
              </span>
            </div>
          </div>

          <div className="grid grid-cols-10 gap-1.5 max-h-24 overflow-y-auto pr-1">
            {PRESET_ICONS.map((emoji) => (
              <button
                key={emoji}
                type="button"
                onClick={() => {
                  setSelectedIcon(emoji);
                  if (onSelectIcon) onSelectIcon(emoji);
                }}
                className={`w-8 h-8 rounded-lg flex items-center justify-center text-sm transition-all ${
                  selectedIcon === emoji
                    ? 'bg-[var(--accent-sage-light)] border border-[var(--accent-sage)] scale-105'
                    : 'bg-[var(--surface-card)] hover:border-[var(--border-subtle)] border border-transparent'
                }`}
              >
                {emoji}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* AUDIO / RINGTONE SELECTOR */}
      {showAudioPicker && (
        <div className={`flex flex-col gap-2.5 ${showIconPicker ? 'pt-3 border-t border-[var(--border-subtle)]' : ''}`}>
          <div className="flex items-center justify-between gap-2">
            <label className="text-xs font-bold text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-1.5">
              <Music className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
              <span>Alarm Sound / Device Audio</span>
            </label>

            <button
              type="button"
              disabled={isSavingMedia}
              onClick={() => audioInputRef.current?.click()}
              className="text-[11px] font-bold text-[var(--accent-amber)] flex items-center gap-1 px-2.5 py-1 rounded-lg bg-amber-500/10 border border-amber-500/30 active:scale-95 transition-all disabled:opacity-50"
            >
              <Upload className="w-3 h-3" />
              <span>{isSavingMedia ? 'Saving...' : 'Upload Audio from Device'}</span>
            </button>
            <input
              ref={audioInputRef}
              type="file"
              accept="audio/*,.mp3,.wav,.ogg,.m4a,.aac"
              className="hidden"
              onChange={handleAudioUpload}
            />
          </div>

          <div className="flex flex-col gap-1.5">
            {PRESET_SOUNDS.map((sound) => (
              <div
                key={sound.id}
                onClick={() => {
                  setSelectedAudio(sound.id);
                  if (onSelectAudio) onSelectAudio(sound.id, sound.name);
                }}
                className={`flex items-center justify-between px-3 py-2 rounded-xl text-xs font-semibold cursor-pointer border transition-all ${
                  selectedAudio === sound.id
                    ? 'bg-amber-500/15 border-[var(--accent-amber)] text-[var(--text-primary)]'
                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                }`}
              >
                <div className="flex items-center gap-2">
                  {selectedAudio === sound.id && <Check className="w-3.5 h-3.5 text-[var(--accent-amber)]" />}
                  <span>{sound.name}</span>
                </div>
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    previewAudio(sound.id);
                  }}
                  className="p-1.5 rounded-lg bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-primary)] active:scale-95 transition-all"
                  title="Test Sound"
                >
                  <Volume2 className="w-3.5 h-3.5" />
                </button>
              </div>
            ))}

            {isCustomUploadedAudio && (
              <div className="flex items-center justify-between px-3 py-2 rounded-xl text-xs font-semibold bg-[var(--accent-sage-light)] border border-[var(--accent-sage)] text-[var(--text-primary)]">
                <div className="flex items-center gap-2 truncate">
                  <Check className="w-3.5 h-3.5 text-[var(--accent-sage)] shrink-0" />
                  <span className="truncate">📁 Device Audio: {audioFileName || 'Custom Ringtone'}</span>
                </div>
                <button
                  type="button"
                  onClick={() => previewAudio(selectedAudio)}
                  className="p-1.5 rounded-lg bg-[var(--accent-sage)] text-white shrink-0 ml-2 active:scale-95 transition-all"
                  title={isPlayingPreview ? 'Stop Preview' : 'Play Device Audio'}
                >
                  {isPlayingPreview ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
