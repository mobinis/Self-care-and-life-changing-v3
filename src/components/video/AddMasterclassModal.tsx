import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { X, Video, Link, Clipboard, Clock, Check } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { validateMasterclassInput } from '../../utils/libraryResourceEngine';

interface AddMasterclassModalProps {
  isOpen: boolean;
  onClose: () => void;
}

const CATEGORY_OPTIONS = [
  'Somatic & Nervous System',
  'High-Stakes Communication',
  'Deep Focus & Dopamine',
  'Wisdom & Stoic Philosophy',
  'Emotional Regulation & Urges',
  'Physical Conditioning & Recovery',
  'Habit Systems & Identity'
];

const SUGGESTED_EMOJIS = ['🎥', '🧠', '🎙️', '⚡', '🌊', '💡', '🧘', '📚', '🏆', '🏹', '🌿', '🛡️'];

const QUICK_TAGS = [
  'communication',
  'polyvagal',
  'dopamine',
  'stoicism',
  'focus',
  'leadership',
  'somatic',
  'resilience',
  'habit-stacking',
  'breathwork'
];

export const AddMasterclassModal: React.FC<AddMasterclassModalProps> = ({ isOpen, onClose }) => {
  const { addVideoResource, showToast } = useApp();

  const [url, setUrl] = useState('');
  const [title, setTitle] = useState('');
  const [instructor, setInstructor] = useState('');
  const [category, setCategory] = useState(CATEGORY_OPTIONS[0]);
  const [customCategory] = useState('');
  const [durationLabel, setDurationLabel] = useState('25 min');
  const [description, setDescription] = useState('');
  const [thumbnailEmoji, setThumbnailEmoji] = useState('🎥');
  const [tagInput, setTagInput] = useState('');
  const [selectedTags, setSelectedTags] = useState<string[]>(['focus']);
  const [platform, setPlatform] = useState<string>('Web');
  const [embedUrl, setEmbedUrl] = useState<string>('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (isOpen) {
      setUrl('');
      setTitle('');
      setInstructor('');
      setCategory(CATEGORY_OPTIONS[0]);
      setDurationLabel('25 min');
      setDescription('');
      setThumbnailEmoji('🎥');
      setTagInput('');
      setSelectedTags(['focus']);
      setPlatform('Web');
      setEmbedUrl('');
      setErrorMsg(null);
    }
  }, [isOpen]);

  if (!isOpen) return null;

  const processUrl = (inputUrl: string) => {
    const trimmed = inputUrl.trim();
    setUrl(trimmed);
    setErrorMsg(null);
    if (!trimmed) {
      setPlatform('Web');
      setEmbedUrl('');
      return;
    }

    const ytMatch = trimmed.match(/(?:youtu\.be\/|youtube\.com\/(?:embed\/|v\/|watch\?v=|watch\?.+&v=|shorts\/))([\w-]{11})/);
    if (ytMatch && ytMatch[1]) {
      const videoId = ytMatch[1];
      setPlatform('YouTube');
      setEmbedUrl(`https://www.youtube-nocookie.com/embed/${videoId}`);
      if (!thumbnailEmoji) setThumbnailEmoji('🎥');
      return;
    }

    const vimeoMatch = trimmed.match(/vimeo\.com\/(?:channels\/(?:\w+\/)?|groups\/([^\/]*)\/videos\/|album\/(\d+)\/video\/|)(\d+)(?:$|\/|\?)/);
    if (vimeoMatch && (vimeoMatch[3] || vimeoMatch[1])) {
      const vimeoId = vimeoMatch[3] || vimeoMatch[1];
      setPlatform('Vimeo');
      setEmbedUrl(`https://player.vimeo.com/video/${vimeoId}`);
      return;
    }

    if (trimmed.includes('ted.com/talks/')) {
      setPlatform('TED');
      setThumbnailEmoji('🎙️');
      return;
    }

    if (/\.(mp4|webm|ogg)($|\?)/i.test(trimmed)) {
      setPlatform('Direct Video');
      setEmbedUrl(trimmed);
      return;
    }

    setPlatform('Web Link');
    setEmbedUrl(trimmed);
  };

  const handlePasteClipboard = async () => {
    try {
      const text = await navigator.clipboard.readText();
      if (text) {
        processUrl(text);
        showToast('Link pasted from clipboard.');
        soundManager.playChime('click');
      }
    } catch {
      showToast('Unable to read clipboard. Please paste manually.');
    }
  };

  const toggleTag = (tag: string) => {
    if (selectedTags.includes(tag)) {
      setSelectedTags(prev => prev.filter(t => t !== tag));
    } else {
      setSelectedTags(prev => [...prev, tag]);
    }
  };

  const handleAddCustomTag = () => {
    const clean = tagInput.trim().replace(/^#/, '').toLowerCase();
    if (clean && !selectedTags.includes(clean)) {
      setSelectedTags(prev => [...prev, clean]);
      setTagInput('');
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const check = validateMasterclassInput({ title, url });
    if (!check.ok) {
      setErrorMsg(check.errors.join(' '));
      soundManager.playChime('click');
      return;
    }

    const finalCategory = customCategory.trim() || category;

    addVideoResource({
      title: title.trim(),
      url: url.trim(),
      platform,
      embedUrl: embedUrl || url.trim(),
      instructor: instructor.trim() || undefined,
      category: finalCategory,
      durationLabel: durationLabel.trim() || '20 min',
      description: description.trim() || `Lecture on ${finalCategory}`,
      thumbnailEmoji,
      tags: selectedTags.length > 0 ? selectedTags : ['masterclass'],
      isFavorite: false
    });

    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="add-masterclass-title"
      className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3 sm:p-4 overflow-y-auto"
    >
      <div className="w-full max-w-xl rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 my-auto text-[var(--text)] max-h-[92vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)] gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center shrink-0">
              <Video className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h3 id="add-masterclass-title" className="text-base font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
                <span>Add Video Lecture</span>
                <span className="text-[10px] font-semibold tabular-nums px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--warn)]">
                  +15 XP
                </span>
              </h3>
              <p className="text-[11px] text-[var(--text-2)]">
                Save YouTube, Vimeo, TED talks, or video links to your study library
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close modal"
            onClick={onClose}
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-4 text-xs">
          {/* Link Input & Platform Detector */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between gap-2">
              <label htmlFor="masterclass-video-url" className="font-semibold text-[var(--warn)] flex items-center gap-1">
                <Link className="w-3.5 h-3.5" />
                <span>Video URL *</span>
              </label>
              <button
                type="button"
                onClick={handlePasteClipboard}
                className="min-h-[44px] px-3 rounded-xl text-[11px] font-semibold text-[var(--text-2)] hover:text-[var(--warn)] flex items-center gap-1.5 bg-[var(--surface-sunken)] border border-[var(--line)]"
              >
                <Clipboard className="w-3.5 h-3.5" />
                <span>Paste Link</span>
              </button>
            </div>
            <div className="relative">
              <input
                id="masterclass-video-url"
                type="url"
                required
                placeholder="https://www.youtube.com/watch?v=... or Vimeo, TED, MP4"
                value={url}
                onChange={e => processUrl(e.target.value)}
                className="w-full min-h-[44px] px-3 pr-24 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--warn)]"
              />
              {platform && platform !== 'Web' && (
                <span className="absolute right-2.5 top-1/2 -translate-y-1/2 px-2 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[10px] font-semibold text-[var(--warn)]">
                  {platform}
                </span>
              )}
            </div>
            <p className="text-[11px] text-[var(--text-2)]">
              Supports YouTube (auto-embed), Vimeo, TED, Loom, Coursera, or direct .mp4 files.
            </p>
          </div>

          {/* Title & Instructor */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label htmlFor="masterclass-lecture-title" className="font-semibold text-[var(--text)]">
                Lecture Title *
              </label>
              <input
                id="masterclass-lecture-title"
                type="text"
                required
                placeholder="e.g. Deep Focus & Drive"
                value={title}
                onChange={e => setTitle(e.target.value)}
                className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
              />
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="font-semibold text-[var(--text)]">
                Speaker / Instructor
              </label>
              <input
                type="text"
                placeholder="e.g. Dr. Andrew Huberman"
                value={instructor}
                onChange={e => setInstructor(e.target.value)}
                className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
              />
            </div>
          </div>

          {/* Category & Duration */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label className="font-semibold text-[var(--text)]">
                Domain Category
              </label>
              <select
                value={category}
                onChange={e => setCategory(e.target.value)}
                className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
              >
                {CATEGORY_OPTIONS.map(c => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="font-semibold text-[var(--text)] flex items-center gap-1">
                <Clock className="w-3.5 h-3.5 text-[var(--warn)]" />
                <span>Estimated Duration</span>
              </label>
              <div className="flex flex-wrap gap-1.5">
                {['15 min', '25 min', '45 min', '1 hr'].map(preset => (
                  <button
                    key={preset}
                    type="button"
                    onClick={() => setDurationLabel(preset)}
                    className={`min-h-[44px] px-2.5 rounded-xl text-[11px] font-semibold tabular-nums transition-colors border ${
                      durationLabel === preset
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                    }`}
                  >
                    {preset}
                  </button>
                ))}
                <input
                  type="text"
                  aria-label="Custom duration label"
                  placeholder="Custom"
                  value={durationLabel}
                  onChange={e => setDurationLabel(e.target.value)}
                  className="w-20 min-h-[44px] px-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-[11px] tabular-nums text-[var(--text)]"
                />
              </div>
            </div>
          </div>

          {/* Thumbnail Icon */}
          <div className="flex flex-col gap-2">
            <label className="font-semibold text-[var(--text)]">
              Thumbnail Icon
            </label>
            <div className="flex flex-wrap gap-2">
              {SUGGESTED_EMOJIS.map(emoji => (
                <button
                  key={emoji}
                  type="button"
                  aria-label={`Select thumbnail icon ${emoji}`}
                  onClick={() => setThumbnailEmoji(emoji)}
                  className={`min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-lg border transition-colors ${
                    thumbnailEmoji === emoji
                      ? 'bg-[var(--surface-sunken)] border-[var(--primary)] ring-1 ring-[var(--primary)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {emoji}
                </button>
              ))}
            </div>
          </div>

          {/* Summary */}
          <div className="flex flex-col gap-1.5">
            <label className="font-semibold text-[var(--text)]">
              Key Summary &amp; Action Anchors
            </label>
            <textarea
              rows={2}
              placeholder="What core concept or technique does this lecture teach?"
              value={description}
              onChange={e => setDescription(e.target.value)}
              className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          {/* Tags */}
          <div className="flex flex-col gap-1.5">
            <label className="font-semibold text-[var(--text)]">
              Topic Tags
            </label>
            <div className="flex flex-wrap gap-1.5 mb-1.5">
              {QUICK_TAGS.map(t => {
                const active = selectedTags.includes(t);
                return (
                  <button
                    key={t}
                    type="button"
                    onClick={() => toggleTag(t)}
                    className={`min-h-[44px] px-3 rounded-xl text-[11px] font-semibold transition-colors border ${
                      active
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                    }`}
                  >
                    #{t}
                  </button>
                );
              })}
            </div>
            <div className="flex gap-2">
              <input
                type="text"
                placeholder="Add custom tag (e.g. dopamine)..."
                value={tagInput}
                onChange={e => setTagInput(e.target.value)}
                onKeyDown={e => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    handleAddCustomTag();
                  }
                }}
                className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)]"
              />
              <button
                type="button"
                onClick={handleAddCustomTag}
                className="min-h-[44px] px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] hover:border-[var(--primary)]"
              >
                Add
              </button>
            </div>
          </div>

          {/* Live Card Preview */}
          {title && (
            <div className="p-3 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
              <span className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Library Preview
              </span>
              <div className="flex items-start gap-3">
                <div className="w-10 h-10 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center text-xl shrink-0">
                  {thumbnailEmoji}
                </div>
                <div className="flex-1 min-w-0">
                  <h4 className="text-xs font-semibold text-[var(--text)] truncate">
                    {title}
                  </h4>
                  <p className="text-[11px] text-[var(--warn)] font-semibold">
                    {instructor ? `${instructor} • ` : ''}{category} • {durationLabel}
                  </p>
                  <p className="text-[11px] text-[var(--text-2)] line-clamp-1 mt-0.5">
                    {description || 'Saved lecture'}
                  </p>
                </div>
              </div>
            </div>
          )}

          {errorMsg && (
            <div
              role="alert"
              className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs text-[var(--danger)] font-medium"
            >
              {errorMsg}
            </div>
          )}

          {/* Action Buttons */}
          <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] text-xs font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 transition-opacity"
            >
              <Check className="w-4 h-4" />
              <span>Save Lecture (+15 XP)</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
