import React, { useState, useMemo, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import {
  Play,
  Video,
  Save,
  X,
  Plus,
  Search,
  Star,
  Trash2,
  ExternalLink,
  Clock,
  Sparkles,
  BookOpen,
  CheckCircle,
  Timer,
  Pause,
  RotateCcw,
  Mic,
  Calendar
} from 'lucide-react';
import { VideoResourceItem } from '../types';
import { soundManager } from '../utils/soundHaptics';
import { AddMasterclassModal } from '../components/video/AddMasterclassModal';
import { createSchedulePrefillFromVideo } from '../utils/recordInterconnectionHelpers';
import { EntityIcon } from '../components/common/EntityIcon';

export const VideoLibraryScreen: React.FC = () => {
  const {
    state,
    saveVideoNote,
    deleteVideoResource,
    toggleVideoFavorite,
    logVideoStudySession,
    updateVideoResource,
    showToast,
    openQuickAdd
  } = useApp();

  const [activeVideo, setActiveVideo] = useState<VideoResourceItem | null>(null);
  const [videoNote, setVideoNote] = useState<string>('');
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('all');
  const [confirmDeleteVideoId, setConfirmDeleteVideoId] = useState<string | null>(null);

  // Study Session Timer
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [isTimerRunning, setIsTimerRunning] = useState(false);

  useEffect(() => {
    let interval: ReturnType<typeof setInterval> | null = null;
    if (isTimerRunning) {
      interval = setInterval(() => {
        setTimerSeconds(s => s + 1);
      }, 1000);
    }
    return () => {
      if (interval) clearInterval(interval);
    };
  }, [isTimerRunning]);

  const formatTimer = (totalSec: number) => {
    const mins = Math.floor(totalSec / 60);
    const secs = totalSec % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  const handleOpenVideo = (video: VideoResourceItem) => {
    setActiveVideo(video);
    setVideoNote(video.userNotes || '');
    setTimerSeconds(0);
    setIsTimerRunning(true);
    soundManager.playChime('click');
  };

  const handleCloseVideo = () => {
    setActiveVideo(null);
    setIsTimerRunning(false);
  };

  const handleInsertTimestamp = () => {
    const timeCode = `[${formatTimer(timerSeconds)}] `;
    setVideoNote(prev => prev + (prev.length > 0 && !prev.endsWith('\n') ? '\n' : '') + timeCode);
    soundManager.playChime('click');
  };

  const handleSaveVideoNote = () => {
    if (!activeVideo) return;
    saveVideoNote(activeVideo.id, videoNote);
    showToast('Video notes saved.');
    soundManager.playChime('click');
  };

  const handleCompleteSession = () => {
    if (!activeVideo) return;
    const studyMinutes = Math.max(1, Math.round(timerSeconds / 60)) || 15;
    logVideoStudySession(activeVideo.id, studyMinutes, videoNote);
    setIsTimerRunning(false);
    setActiveVideo(null);
  };

  const handleDeleteVideo = (video: VideoResourceItem, e: React.MouseEvent) => {
    e.stopPropagation();
    if (confirmDeleteVideoId !== video.id) {
      setConfirmDeleteVideoId(video.id);
      return;
    }
    deleteVideoResource(video.id);
    setConfirmDeleteVideoId(null);
  };

  // Helper for embed URL
  const getEmbedUrl = (video: VideoResourceItem) => {
    if (video.embedUrl) return video.embedUrl;
    const url = video.url;
    // Check YouTube
    const ytMatch = url.match(/(?:youtu\.be\/|youtube\.com\/(?:embed\/|v\/|watch\?v=|watch\?.+&v=|shorts\/))([\w-]{11})/);
    if (ytMatch && ytMatch[1]) {
      return `https://www.youtube-nocookie.com/embed/${ytMatch[1]}`;
    }
    // Check Vimeo
    const vimeoMatch = url.match(/vimeo\.com\/(?:channels\/(?:\w+\/)?|groups\/([^\/]*)\/videos\/|album\/(\d+)\/video\/|)(\d+)(?:$|\/|\?)/);
    if (vimeoMatch && (vimeoMatch[3] || vimeoMatch[1])) {
      return `https://player.vimeo.com/video/${vimeoMatch[3] || vimeoMatch[1]}`;
    }
    return url;
  };

  // Category list derived from items
  const categories = useMemo(() => {
    const set = new Set<string>();
    state.videoResources.forEach(v => {
      if (v.category) set.add(v.category);
    });
    return Array.from(set);
  }, [state.videoResources]);

  // Filtered masterclasses
  const filteredVideos = useMemo(() => {
    return state.videoResources.filter(vid => {
      const q = searchQuery.toLowerCase().trim();
      const matchesQuery =
        !q ||
        vid.title.toLowerCase().includes(q) ||
        (vid.instructor && vid.instructor.toLowerCase().includes(q)) ||
        (vid.description && vid.description.toLowerCase().includes(q)) ||
        vid.tags.some(t => t.toLowerCase().includes(q));

      if (!matchesQuery) return false;

      if (selectedCategoryFilter === 'favorites') return !!vid.isFavorite;
      if (selectedCategoryFilter === 'custom') return !!vid.isCustom;
      if (selectedCategoryFilter !== 'all') return vid.category === selectedCategoryFilter;

      return true;
    });
  }, [state.videoResources, searchQuery, selectedCategoryFilter]);

  return (
    <div className="flex flex-col gap-4">
      {/* Header Bar */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div>
          <h2 className="text-lg font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap tracking-tight">
            <Video className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Masterclasses & Video Guides</span>
            <span className="text-xs px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)] font-medium tabular-nums">
              {state.videoResources.length} lectures
            </span>
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
            Curated talks on communication, active listening, polyvagal regulation, and steady focus
          </p>
        </div>

        {/* Action Button: Add from Link */}
        <button
          type="button"
          onClick={() => setIsAddModalOpen(true)}
          className="min-h-[44px] self-start sm:self-auto px-4 py-2.5 rounded-lg bg-[var(--ember)] text-white hover:opacity-90 text-xs font-semibold flex items-center gap-1.5 transition-opacity whitespace-nowrap"
        >
          <Plus className="w-4 h-4 stroke-[2]" />
          <span>Add Masterclass from Link</span>
        </button>
      </div>

      {/* Filter and Search Shelf */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2">
        <div className="relative flex-1">
          <Search className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            placeholder="Search by topic, speaker, or tag..."
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            className="w-full min-h-[44px] pl-9 pr-11 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              aria-label="Clear search"
              className="min-w-[44px] min-h-[44px] absolute right-0 top-1/2 -translate-y-1/2 flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)]"
            >
              <X className="w-4 h-4 stroke-[1.75]" />
            </button>
          )}
        </div>

        {/* Filter Pills */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 sm:pb-0 scrollbar-none">
          <button
            type="button"
            onClick={() => setSelectedCategoryFilter('all')}
            className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap border ${
              selectedCategoryFilter === 'all'
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:border-[var(--line-strong)] hover:text-[var(--text)]'
            }`}
          >
            All
          </button>
          <button
            type="button"
            onClick={() => setSelectedCategoryFilter('favorites')}
            className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap flex items-center gap-1.5 border ${
              selectedCategoryFilter === 'favorites'
                ? 'bg-[var(--ember)] border-[var(--ember)] text-white font-semibold'
                : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:border-[var(--line-strong)] hover:text-[var(--text)]'
            }`}
          >
            <Star className={`w-3.5 h-3.5 stroke-[1.75] ${selectedCategoryFilter === 'favorites' ? 'fill-current' : ''}`} />
            <span>Starred</span>
          </button>
          {categories.slice(0, 4).map(cat => (
            <button
              type="button"
              key={cat}
              onClick={() => setSelectedCategoryFilter(cat)}
              className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap border ${
                selectedCategoryFilter === cat
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:border-[var(--line-strong)] hover:text-[var(--text)]'
              }`}
            >
              {cat}
            </button>
          ))}
          {state.videoResources.some(v => v.isCustom) && (
            <button
              type="button"
              onClick={() => setSelectedCategoryFilter('custom')}
              className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap border ${
                selectedCategoryFilter === 'custom'
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:border-[var(--line-strong)] hover:text-[var(--text)]'
              }`}
            >
              My Added
            </button>
          )}
        </div>
      </div>

      {/* Videos List */}
      {filteredVideos.length === 0 ? (
        <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center gap-3">
          <div className="w-12 h-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
            <Video className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div>
            <h4 className="text-sm font-semibold text-[var(--text)]">
              No Masterclasses Found
            </h4>
            <p className="text-xs text-[var(--text-2)] mt-1 max-w-sm">
              {searchQuery
                ? `No videos match "${searchQuery}". Try a different keyword or reset filters.`
                : 'No videos in this category yet. Add one from a video link below.'}
            </p>
          </div>
          <button
            type="button"
            onClick={() => setIsAddModalOpen(true)}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
          >
            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Add Masterclass from Link</span>
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
          {filteredVideos.map(vid => {
            const isYt = vid.platform === 'YouTube' || vid.url.includes('youtube.com') || vid.url.includes('youtu.be');
            const isVimeo = vid.platform === 'Vimeo' || vid.url.includes('vimeo.com');

            return (
              <div
                key={vid.id}
                className="group p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors flex flex-col justify-between gap-3"
              >
                <div className="flex flex-col gap-2.5">
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-start gap-3 min-w-0">
                      <div className="w-12 h-12 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                        {vid.thumbnailEmoji && vid.thumbnailEmoji !== '🎥' ? (
                          <EntityIcon
                            icon={vid.thumbnailEmoji}
                            alt={vid.title}
                            className="w-8 h-8 rounded-md object-cover"
                            emojiClassName="text-2xl leading-none"
                          />
                        ) : (
                          <Video className="w-5 h-5 stroke-[1.75] text-[var(--text-2)]" />
                        )}
                      </div>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="text-[11px] font-medium px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)]">
                            {vid.category}
                          </span>
                          {isYt && (
                            <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--danger)] border border-[var(--line)]">
                              YouTube
                            </span>
                          )}
                          {isVimeo && (
                            <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]">
                              Vimeo
                            </span>
                          )}
                          {vid.isCustom && (
                            <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                              Custom
                            </span>
                          )}
                        </div>

                        <h3 className="text-sm font-semibold text-[var(--text)] mt-1 group-hover:text-[var(--ember-text)] transition-colors line-clamp-1">
                          {vid.title}
                        </h3>

                        {vid.instructor && (
                          <p className="text-[11px] font-medium text-[var(--text-2)] flex items-center gap-1 mt-0.5">
                            <Mic className="w-3 h-3 stroke-[1.75]" />
                            <span className="truncate">{vid.instructor}</span>
                          </p>
                        )}
                      </div>
                    </div>

                    {/* Star & Delete Actions */}
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() => toggleVideoFavorite(vid.id)}
                        className={`min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center transition-colors ${
                          vid.isFavorite
                            ? 'text-[var(--ember-text)]'
                            : 'text-[var(--text-2)] hover:text-[var(--ember-text)]'
                        }`}
                        aria-label={vid.isFavorite ? 'Remove favorite' : 'Favorite video'}
                        title="Toggle Favorite"
                      >
                        <Star className={`w-4 h-4 stroke-[1.75] ${vid.isFavorite ? 'fill-current' : ''}`} />
                      </button>
                      {vid.isCustom && (
                        confirmDeleteVideoId === vid.id ? (
                          <div className="flex items-center gap-1" onClick={e => e.stopPropagation()}>
                            <button
                              type="button"
                              onClick={e => handleDeleteVideo(vid, e)}
                              className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)] hover:opacity-90"
                            >
                              Remove
                            </button>
                            <button
                              type="button"
                              onClick={e => {
                                e.stopPropagation();
                                setConfirmDeleteVideoId(null);
                              }}
                              className="min-h-[44px] px-2 py-1 rounded-lg text-xs text-[var(--text-2)] hover:text-[var(--text)]"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            onClick={e => handleDeleteVideo(vid, e)}
                            aria-label="Remove masterclass"
                            className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                            title="Remove Masterclass"
                          >
                            <Trash2 className="w-4 h-4 stroke-[1.75]" />
                          </button>
                        )
                      )}
                    </div>
                  </div>

                  <p className="text-xs text-[var(--text-2)] line-clamp-2 leading-relaxed">
                    {vid.description}
                  </p>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 pt-2.5 border-t border-[var(--line)] mt-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="text-[11px] font-medium tabular-nums text-[var(--text-2)] flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                      <span>{vid.durationLabel}</span>
                    </span>
                    {vid.playCount ? (
                      <span className="text-[11px] tabular-nums text-[var(--text-2)]">
                        • {vid.playCount} studied
                      </span>
                    ) : null}
                    {vid.linkedDomainId && (
                      <span className="text-[11px] px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] font-medium inline-flex items-center gap-1">
                        <Sparkles className="w-3 h-3 stroke-[1.75]" />
                        <span>{(state.connectedDomains || []).find(d => d.id === vid.linkedDomainId)?.name || 'Domain'}</span>
                      </span>
                    )}
                  </div>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        const prefill = createSchedulePrefillFromVideo(vid);
                        openQuickAdd('timeblock', {
                          title: prefill.title,
                          duration: prefill.duration,
                          date: prefill.date,
                          startTime: prefill.startTime
                        });
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)] hover:border-[var(--line-strong)] text-xs font-medium transition-colors flex items-center gap-1.5"
                      title="Schedule Masterclass Block"
                    >
                      <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Schedule</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleOpenVideo(vid)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 transition-opacity"
                    >
                      <Play className="w-3.5 h-3.5 fill-current stroke-[1.75]" />
                      <span>Watch & Study</span>
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Enhanced Video Player Modal with Study Timer & Notes */}
      {activeVideo && (
        <div className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3 sm:p-5 overflow-y-auto">
          <div className="w-full max-w-2xl rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 sm:p-5 flex flex-col gap-4 my-auto">
            {/* Modal Header */}
            <div className="flex items-center justify-between pb-2.5 border-b border-[var(--line)] gap-2">
              <div className="min-w-0 pr-2">
                <div className="flex items-center gap-2">
                  {activeVideo.thumbnailEmoji && activeVideo.thumbnailEmoji !== '🎥' ? (
                    <EntityIcon
                      icon={activeVideo.thumbnailEmoji}
                      alt={activeVideo.title}
                      className="w-6 h-6 rounded-md object-cover shrink-0"
                      emojiClassName="text-lg leading-none"
                    />
                  ) : (
                    <Video className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                  )}
                  <h3 className="text-sm font-semibold text-[var(--text)] truncate">
                    {activeVideo.title}
                  </h3>
                </div>
                <p className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">
                  {activeVideo.instructor ? `${activeVideo.instructor} • ` : ''}
                  {activeVideo.category} • {activeVideo.durationLabel}
                </p>
              </div>

              <div className="flex items-center gap-2 shrink-0">
                <a
                  href={activeVideo.url}
                  target="_blank"
                  rel="noreferrer"
                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center"
                  title="Open in new window"
                  aria-label="Open video in new window"
                >
                  <ExternalLink className="w-4 h-4 stroke-[1.75]" />
                </a>
                <button
                  type="button"
                  onClick={handleCloseVideo}
                  aria-label="Close video player"
                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                >
                  <X className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>
            </div>

            {/* Domain Linker */}
            <div className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs">
              <span className="text-[11px] font-medium text-[var(--text-2)] flex items-center gap-1.5">
                <Sparkles className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />
                <span>Linked Domain:</span>
              </span>
              <select
                value={activeVideo.linkedDomainId || ''}
                onChange={e => {
                  const newDomId = e.target.value || undefined;
                  updateVideoResource(activeVideo.id, { linkedDomainId: newDomId });
                  setActiveVideo(prev => prev ? { ...prev, linkedDomainId: newDomId } : null);
                  showToast(newDomId ? 'Linked masterclass to domain' : 'Unlinked masterclass');
                }}
                className="min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] outline-none focus:border-[var(--primary)]"
              >
                <option value="">None (General Library)</option>
                {(state.connectedDomains || []).map(dom => (
                  <option key={dom.id} value={dom.id}>
                    {dom.name}
                  </option>
                ))}
              </select>
            </div>

            {/* Video Canvas / Responsive Embed */}
            <div className="w-full aspect-video rounded-lg overflow-hidden bg-black border border-[var(--line)] flex items-center justify-center relative">
              {(() => {
                const embed = getEmbedUrl(activeVideo);
                const isIframe = embed.includes('youtube') || embed.includes('vimeo');
                const isHtml5 = /\.(mp4|webm|ogg)($|\?)/i.test(embed);

                if (isIframe) {
                  return (
                    <iframe
                      src={embed}
                      title={activeVideo.title}
                      className="w-full h-full border-0"
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                      allowFullScreen
                    />
                  );
                } else if (isHtml5) {
                  return (
                    <video
                      controls
                      autoPlay
                      src={embed}
                      className="w-full h-full object-contain"
                    >
                      Your browser does not support HTML5 video playback.
                    </video>
                  );
                } else {
                  return (
                    <div className="flex flex-col items-center justify-center p-6 text-center gap-3">
                      <div className="w-12 h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
                        <Video className="w-5 h-5 stroke-[1.75]" />
                      </div>
                      <p className="text-xs text-white">
                        External lecture from <strong>{activeVideo.platform || 'web'}</strong>
                      </p>
                      <a
                        href={activeVideo.url}
                        target="_blank"
                        rel="noreferrer"
                        className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
                      >
                        <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                        <span>Open Lecture in New Tab</span>
                      </a>
                    </div>
                  );
                }
              })()}
            </div>

            {/* Active Study Session Bar (Timer & Timestamp helper) */}
            <div className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
              <div className="flex items-center gap-1.5">
                <div className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--ember-text)] font-mono tabular-nums text-xs font-semibold">
                  <Timer className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>{formatTimer(timerSeconds)}</span>
                </div>
                <button
                  type="button"
                  onClick={() => setIsTimerRunning(!isTimerRunning)}
                  aria-label={isTimerRunning ? 'Pause timer' : 'Resume timer'}
                  className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                  title={isTimerRunning ? 'Pause timer' : 'Resume timer'}
                >
                  {isTimerRunning ? <Pause className="w-4 h-4 stroke-[1.75]" /> : <Play className="w-4 h-4 stroke-[1.75]" />}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setIsTimerRunning(false);
                    setTimerSeconds(0);
                  }}
                  aria-label="Reset timer"
                  className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                  title="Reset timer"
                >
                  <RotateCcw className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>

              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] hover:border-[var(--line-strong)] flex items-center gap-1.5"
              >
                <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Insert Timestamp</span>
              </button>
            </div>

            {/* Notes Section */}
            <div className="flex flex-col gap-2">
              <div className="flex items-center justify-between gap-2">
                <label className="text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5">
                  <BookOpen className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Lecture Notes & Action Anchors</span>
                </label>
                <span className="text-[11px] text-[var(--text-2)]">
                  Saved with timestamp bookmarks
                </span>
              </div>
              <textarea
                rows={3}
                value={videoNote}
                onChange={e => setVideoNote(e.target.value)}
                placeholder="Take notes while watching (key insights, quotes, or practical exercises)..."
                className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
              />
              <div className="flex flex-wrap justify-between items-center gap-2 pt-1">
                <button
                  type="button"
                  onClick={handleSaveVideoNote}
                  className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs font-medium flex items-center gap-1.5 hover:border-[var(--line-strong)]"
                >
                  <Save className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)]" />
                  <span>Save Notes Only</span>
                </button>

                <button
                  type="button"
                  onClick={handleCompleteSession}
                  className="min-h-[44px] py-2 px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 hover:opacity-90 transition-opacity"
                >
                  <CheckCircle className="w-4 h-4 stroke-[1.75]" />
                  <span>Complete & Log Study (+20 XP, +2 coins)</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Add Masterclass Modal */}
      <AddMasterclassModal
        isOpen={isAddModalOpen}
        onClose={() => setIsAddModalOpen(false)}
      />
    </div>
  );
};
