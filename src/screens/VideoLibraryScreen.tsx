import React, { useState, useMemo, useEffect, useRef } from 'react';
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
  BookOpen,
  CheckCircle,
  Timer,
  Pause,
  RotateCcw,
  Mic,
  Calendar,
  WifiOff,
  AlertTriangle,
  PenLine,
  Gem
} from 'lucide-react';
import { VideoResourceItem } from '../types';
import { soundManager } from '../utils/soundHaptics';
import { AddMasterclassModal } from '../components/video/AddMasterclassModal';
import { createSchedulePrefillFromVideo } from '../utils/recordInterconnectionHelpers';
import { EntityIcon } from '../components/common/EntityIcon';
import {
  getVideoAvailabilityStatus,
  loadAllVideoProgress,
  parseDurationLabelToSeconds,
  resetVideoProgress,
  saveVideoProgress,
  toggleVideoCompleted,
  type VideoProgressRecord
} from '../utils/videoProgressStore';
import { isSeededSampleVideo, validateHttpUrl } from '../utils/libraryResourceEngine';

export const VideoLibraryScreen: React.FC = () => {
  const {
    state,
    saveVideoNote,
    deleteVideoResource,
    toggleVideoFavorite,
    logVideoStudySession,
    updateVideoResource,
    removeSampleLibraryItems,
    openJournalWithLink,
    addLearnedItem,
    showToast,
    openQuickAdd
  } = useApp();

  const [activeVideo, setActiveVideo] = useState<VideoResourceItem | null>(null);
  const [videoNote, setVideoNote] = useState<string>('');
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('all');
  const [confirmDeleteVideoId, setConfirmDeleteVideoId] = useState<string | null>(null);
  const [confirmRemoveSampleVideos, setConfirmRemoveSampleVideos] = useState(false);
  const hasSampleVideos = state.videoResources.some(isSeededSampleVideo);

  // Study Session Timer & Persistent Per-Video Progress
  const [progressByVideo, setProgressByVideo] = useState<Record<string, VideoProgressRecord>>(() =>
    loadAllVideoProgress()
  );
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [isTimerRunning, setIsTimerRunning] = useState(false);
  const [isOnline, setIsOnline] = useState<boolean>(() =>
    typeof navigator !== 'undefined' ? navigator.onLine : true
  );
  const [hasMediaError, setHasMediaError] = useState(false);
  const videoElRef = useRef<HTMLVideoElement | null>(null);
  const activeVideoRef = useRef<VideoResourceItem | null>(null);
  const timerSecondsRef = useRef<number>(0);

  useEffect(() => {
    activeVideoRef.current = activeVideo;
  }, [activeVideo]);

  useEffect(() => {
    timerSecondsRef.current = timerSeconds;
  }, [timerSeconds]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const handleOnline = () => {
      setIsOnline(true);
      setHasMediaError(false);
    };
    const handleOffline = () => setIsOnline(false);
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);

  const persistActiveProgress = (
    video: VideoResourceItem | null,
    seconds: number,
    completedOverride?: boolean
  ) => {
    if (!video) return;
    const totalSeconds = parseDurationLabelToSeconds(video.durationLabel);
    const updated = saveVideoProgress(video.id, {
      watchedSeconds: seconds,
      totalSeconds,
      completed: completedOverride
    });
    setProgressByVideo(updated);
  };

  useEffect(() => {
    let interval: ReturnType<typeof setInterval> | null = null;
    if (isTimerRunning) {
      interval = setInterval(() => {
        setTimerSeconds(prev => {
          const next = prev + 1;
          timerSecondsRef.current = next;
          if (activeVideoRef.current && next % 2 === 0) {
            const total = parseDurationLabelToSeconds(activeVideoRef.current.durationLabel);
            setProgressByVideo(
              saveVideoProgress(activeVideoRef.current.id, {
                watchedSeconds: next,
                totalSeconds: total
              })
            );
          }
          return next;
        });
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
    const existing = progressByVideo[video.id];
    const resumeSec = existing?.watchedSeconds ?? 0;
    setActiveVideo(video);
    setVideoNote(video.userNotes || '');
    setTimerSeconds(resumeSec);
    timerSecondsRef.current = resumeSec;
    setHasMediaError(false);
    setIsOnline(typeof navigator !== 'undefined' ? navigator.onLine : true);
    setIsTimerRunning(true);
    soundManager.playChime('click');
  };

  const handleCloseVideo = () => {
    persistActiveProgress(activeVideo, timerSecondsRef.current);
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
    persistActiveProgress(activeVideo, timerSecondsRef.current);
    showToast('Video notes & progress saved locally.');
    soundManager.playChime('click');
  };

  const handleToggleCompleted = (video: VideoResourceItem, completed: boolean) => {
    const totalSeconds = parseDurationLabelToSeconds(video.durationLabel);
    const next = toggleVideoCompleted(video.id, completed, totalSeconds);
    setProgressByVideo(next);
    if (activeVideo?.id === video.id) {
      const rec = next[video.id];
      if (rec) {
        setTimerSeconds(rec.watchedSeconds);
        timerSecondsRef.current = rec.watchedSeconds;
      }
    }
    soundManager.playChime(completed ? 'success' : 'click');
    showToast(completed ? 'Marked lesson complete.' : 'Lesson marked incomplete.');
  };

  const handleResetProgress = (video: VideoResourceItem) => {
    const next = resetVideoProgress(video.id);
    setProgressByVideo(next);
    if (activeVideo?.id === video.id) {
      setIsTimerRunning(false);
      setTimerSeconds(0);
      timerSecondsRef.current = 0;
      if (videoElRef.current) {
        try {
          videoElRef.current.currentTime = 0;
        } catch {
          // Ignore seek errors on unloaded streams
        }
      }
    }
    soundManager.playChime('click');
    showToast('Video progress reset.');
  };

  const handleCompleteSession = () => {
    if (!activeVideo) return;
    const currentSec = timerSecondsRef.current;
    const studyMinutes = Math.max(1, Math.round(currentSec / 60));
    persistActiveProgress(activeVideo, currentSec, true);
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
    if (video.embedUrl && validateHttpUrl(video.embedUrl, { allowEmpty: false }).ok) {
      return video.embedUrl;
    }
    const urlCheck = validateHttpUrl(video.url || '', { allowEmpty: false });
    if (!urlCheck.ok) return '';
    const url = urlCheck.normalized;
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
          <h2 className="text-lg font-semibold text-[var(--text)] flex items-baseline gap-2 flex-wrap tracking-tight">
            <Video className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)] self-center" />
            <span>Masterclasses & Video Guides</span>
            <span className="text-xs font-medium text-[var(--text-2)] tabular-nums">
              · {filteredVideos.length === state.videoResources.length
                ? `${state.videoResources.length} lectures`
                : `${filteredVideos.length} / ${state.videoResources.length} lectures`}
            </span>
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
            Curated talks on communication, active listening, polyvagal regulation, and steady focus
          </p>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          {hasSampleVideos && (
            confirmRemoveSampleVideos ? (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    removeSampleLibraryItems('videos');
                    setConfirmRemoveSampleVideos(false);
                    if (activeVideo && isSeededSampleVideo(activeVideo)) {
                      setActiveVideo(null);
                      setIsTimerRunning(false);
                    }
                  }}
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)]"
                >
                  Confirm Remove Samples
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmRemoveSampleVideos(false)}
                  className="min-h-[44px] px-2.5 py-2 text-xs text-[var(--text-2)]"
                >
                  Cancel
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmRemoveSampleVideos(true)}
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--danger)] flex items-center gap-1.5"
              >
                <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Remove Sample Videos</span>
              </button>
            )
          )}
          <button
            type="button"
            onClick={() => setIsAddModalOpen(true)}
            className="min-h-[44px] self-start sm:self-auto px-4 py-2.5 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] hover:opacity-90 text-xs font-semibold flex items-center gap-1.5 transition-opacity whitespace-nowrap"
          >
            <Plus className="w-4 h-4 stroke-[2]" />
            <span>Add Masterclass from Link</span>
          </button>
        </div>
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
                ? 'bg-[var(--ember)] border-[var(--ember)] text-[var(--on-ember)] font-semibold'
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
                        <h3 className="text-sm font-semibold text-[var(--text)] group-hover:text-[var(--ember-text)] transition-colors line-clamp-1">
                          {vid.title}
                        </h3>

                        <p className="text-[11px] font-medium text-[var(--text-2)] flex items-center gap-1.5 flex-wrap mt-0.5">
                          <span className="text-[var(--ember-text)] font-semibold">{vid.category}</span>
                          {isYt && <span className="text-[var(--danger)]">· YouTube</span>}
                          {isVimeo && <span>· Vimeo</span>}
                          {vid.isCustom && <span className="text-[var(--ok)]">· Custom</span>}
                          {isSeededSampleVideo(vid) && <span>· Sample Lecture</span>}
                        </p>

                        {vid.instructor && (
                          <p className="text-[11px] font-medium text-[var(--text-2)] flex items-center gap-1 mt-1">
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

                  {(() => {
                    const prog = progressByVideo[vid.id];
                    const totalSec = parseDurationLabelToSeconds(vid.durationLabel);
                    const pct = prog?.progressPercent ?? 0;
                    const isDone = Boolean(prog?.completed);
                    const watched = prog?.watchedSeconds ?? 0;

                    return (
                      <div className="space-y-1.5 pt-1">
                        <div className="flex items-center justify-between text-[11px] tabular-nums">
                          <span className={isDone ? 'text-[var(--ok)] font-semibold' : 'text-[var(--text-2)]'}>
                            {isDone
                              ? 'Completed'
                              : watched > 0
                                ? `Watched ${formatTimer(watched)}${totalSec > 0 ? ` / ${formatTimer(totalSec)}` : ''}`
                                : 'Not started'}
                          </span>
                          <span className="font-mono font-medium text-[var(--text)]">
                            {pct}% progress
                          </span>
                        </div>
                        <div
                          role="progressbar"
                          aria-label={`${vid.title} progress`}
                          aria-valuenow={pct}
                          aria-valuemin={0}
                          aria-valuemax={100}
                          className="w-full h-1.5 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden"
                        >
                          <div
                            className={`h-full transition-all duration-300 ${
                              isDone ? 'bg-[var(--ok)]' : 'bg-[var(--ember)]'
                            }`}
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                      </div>
                    );
                  })()}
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
                      <span className="text-[11px] text-[var(--ok)] font-medium inline-flex items-center gap-1">
                        <span>·</span>
                        <BookOpen className="w-3 h-3 stroke-[1.75]" />
                        <span>{(state.connectedDomains || []).find(d => d.id === vid.linkedDomainId)?.name || 'Domain'}</span>
                      </span>
                    )}
                  </div>

                  <div className="flex items-center gap-1.5 flex-wrap">
                    <button
                      type="button"
                      onClick={() => handleToggleCompleted(vid, !progressByVideo[vid.id]?.completed)}
                      className={`min-h-[44px] px-3 py-2 rounded-lg border text-xs font-medium transition-colors flex items-center gap-1.5 ${
                        progressByVideo[vid.id]?.completed
                          ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/40 text-[var(--ok)]'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                      aria-label={
                        progressByVideo[vid.id]?.completed
                          ? `Unmark complete for ${vid.title}`
                          : `Mark complete for ${vid.title}`
                      }
                    >
                      <CheckCircle className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>{progressByVideo[vid.id]?.completed ? 'Completed' : 'Mark Complete'}</span>
                    </button>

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
                      onClick={() => {
                        soundManager.playChime('click');
                        addLearnedItem({
                          title: `${vid.title} — Dual-Coding Note`,
                          takeaway: vid.description || `Core insight from ${vid.instructor || 'masterclass'}`,
                          pillarId: 'learn',
                          category: vid.category || 'Video Study',
                          sourceType: 'video',
                          sourceTitle: vid.title,
                          recallPrompt: `What actionable shift comes from ${vid.title}?`,
                          recallAnswer: vid.description || '',
                        });
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] hover:border-[var(--line-strong)] text-xs font-medium transition-colors flex items-center gap-1"
                    >
                      <Gem className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Extract Lesson</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => handleOpenVideo(vid)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 transition-opacity"
                    >
                      <Play className="w-3.5 h-3.5 fill-current stroke-[1.75]" />
                      <span>
                        {(progressByVideo[vid.id]?.watchedSeconds || 0) > 0 && !progressByVideo[vid.id]?.completed
                          ? 'Resume Study'
                          : 'Watch & Study'}
                      </span>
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
        <div className="fixed inset-0 z-50 bg-[var(--modal-backdrop)] flex items-center justify-center p-3 sm:p-5 overflow-y-auto">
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
                {(() => {
                  const safeLink = validateHttpUrl(activeVideo.url || '', { allowEmpty: false });
                  return safeLink.ok ? (
                    <a
                      href={safeLink.normalized}
                      target="_blank"
                      rel="noreferrer"
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center"
                      title="Open in new window"
                      aria-label="Open video in new window"
                    >
                      <ExternalLink className="w-4 h-4 stroke-[1.75]" />
                    </a>
                  ) : null;
                })()}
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
                <BookOpen className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />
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

            {/* Video Canvas / Responsive Embed + Offline / Stream Error Fallbacks */}
            <div className="w-full aspect-video rounded-lg overflow-hidden bg-black border border-[var(--line)] flex items-center justify-center relative">
              {(() => {
                const embed = getEmbedUrl(activeVideo);
                const isIframe = embed.includes('youtube') || embed.includes('vimeo');
                const isHtml5 = /\.(mp4|webm|ogg)($|\?)/i.test(embed);
                const availability = getVideoAvailabilityStatus({
                  url: embed,
                  platform: activeVideo.platform,
                  isOnline,
                  hasMediaError
                });

                if (availability.status === 'offline' || availability.status === 'error') {
                  return (
                    <div className="flex flex-col items-center justify-center p-6 text-center gap-3 bg-[var(--surface-sunken)] w-full h-full">
                      <div className="w-12 h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
                        {availability.status === 'offline' ? (
                          <WifiOff className="w-5 h-5 stroke-[1.75]" />
                        ) : (
                          <AlertTriangle className="w-5 h-5 stroke-[1.75]" />
                        )}
                      </div>
                      <h4 className="text-xs font-semibold text-[var(--text)]">
                        {availability.title}
                      </h4>
                      <p className="text-[11px] text-[var(--text-2)] max-w-md leading-relaxed">
                        {availability.message}
                      </p>
                      <div className="flex items-center gap-2 flex-wrap justify-center">
                        <button
                          type="button"
                          onClick={() => {
                            setIsOnline(typeof navigator !== 'undefined' ? navigator.onLine : true);
                            setHasMediaError(false);
                          }}
                          className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)]"
                        >
                          Retry Stream
                        </button>
                        {isOnline && (() => {
                          const safeLink = validateHttpUrl(activeVideo.url || '', { allowEmpty: false });
                          return safeLink.ok ? (
                            <a
                              href={safeLink.normalized}
                              target="_blank"
                              rel="noreferrer"
                              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
                            >
                              <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                              <span>Open External Link</span>
                            </a>
                          ) : (
                            <span className="text-[11px] text-[var(--danger)] px-2">Blocked unsafe external URL scheme</span>
                          );
                        })()}
                      </div>
                    </div>
                  );
                }

                if (isIframe) {
                  return (
                    <iframe
                      src={embed}
                      title={activeVideo.title}
                      className="w-full h-full border-0"
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                      allowFullScreen
                      onError={() => setHasMediaError(true)}
                    />
                  );
                } else if (isHtml5) {
                  return (
                    <video
                      ref={videoElRef}
                      controls
                      autoPlay
                      src={embed}
                      className="w-full h-full object-contain"
                      onLoadedMetadata={e => {
                        const saved = progressByVideo[activeVideo.id]?.watchedSeconds ?? 0;
                        if (saved > 0 && Number.isFinite(e.currentTarget.duration)) {
                          try {
                            e.currentTarget.currentTime = Math.min(saved, Math.max(0, e.currentTarget.duration - 1));
                          } catch {
                            // Ignore seek failure
                          }
                        }
                      }}
                      onTimeUpdate={e => {
                        const current = Math.floor(e.currentTarget.currentTime || 0);
                        if (current > 0 && Math.abs(current - timerSecondsRef.current) >= 2) {
                          setTimerSeconds(current);
                          timerSecondsRef.current = current;
                          const mediaDur = Number.isFinite(e.currentTarget.duration) && e.currentTarget.duration > 0
                            ? Math.floor(e.currentTarget.duration)
                            : parseDurationLabelToSeconds(activeVideo.durationLabel);
                          setProgressByVideo(
                            saveVideoProgress(activeVideo.id, {
                              watchedSeconds: current,
                              totalSeconds: mediaDur
                            })
                          );
                        }
                      }}
                      onEnded={() => {
                        persistActiveProgress(activeVideo, timerSecondsRef.current, true);
                      }}
                      onError={() => setHasMediaError(true)}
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
                      <p className="text-xs text-[var(--text)]">
                        External lecture from <strong>{activeVideo.platform || 'web'}</strong>
                      </p>
                      {(() => {
                        const safeLink = validateHttpUrl(activeVideo.url || '', { allowEmpty: false });
                        return safeLink.ok ? (
                          <a
                            href={safeLink.normalized}
                            target="_blank"
                            rel="noreferrer"
                            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
                          >
                            <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Open Lecture in New Tab</span>
                          </a>
                        ) : (
                          <span className="text-[11px] text-[var(--danger)]">Blocked unsafe URL scheme</span>
                        );
                      })()}
                    </div>
                  );
                }
              })()}
            </div>

            {/* Progress Bar & Explicit Completion/Reset Bar */}
            {(() => {
              const totalSec = parseDurationLabelToSeconds(activeVideo.durationLabel);
              const rec = progressByVideo[activeVideo.id];
              const isCompleted = Boolean(rec?.completed);
              const pct = rec?.progressPercent ?? (totalSec > 0 ? Math.min(100, Math.round((timerSeconds / totalSec) * 100)) : 0);
              return (
                <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2">
                  <div className="flex items-center justify-between gap-2 text-xs tabular-nums flex-wrap">
                    <span className="font-medium text-[var(--text)]">
                      Progress: <strong className="font-mono">{pct}%</strong>
                      {isCompleted ? ' · Completed' : ''}
                    </span>
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <button
                        type="button"
                        onClick={() => handleToggleCompleted(activeVideo, !isCompleted)}
                        className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium flex items-center gap-1.5 ${
                          isCompleted
                            ? 'bg-[var(--surface)] border-[var(--ok)]/50 text-[var(--ok)]'
                            : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
                        }`}
                      >
                        <CheckCircle className="w-3.5 h-3.5 stroke-[1.75]" />
                        <span>{isCompleted ? 'Unmark Complete' : 'Mark Complete'}</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleResetProgress(activeVideo)}
                        className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--danger)]"
                      >
                        Reset Progress
                      </button>
                    </div>
                  </div>
                  <div className="w-full h-1.5 rounded-full bg-[var(--surface)] border border-[var(--line)] overflow-hidden">
                    <div
                      className={`h-full transition-all duration-300 ${isCompleted ? 'bg-[var(--ok)]' : 'bg-[var(--ember)]'}`}
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <p className="text-[11px] text-[var(--text-2)]">
                    External videos open third-party links when online; study timer, notes, and completion state remain local to your device.
                  </p>
                </div>
              );
            })()}

            {/* Active Study Session Bar (Timer & Timestamp helper) */}
            <div className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
              <div className="flex items-center gap-1.5">
                <div className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--ember-text)] font-mono tabular-nums text-xs font-semibold">
                  <Timer className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>{formatTimer(timerSeconds)}</span>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const nextRunning = !isTimerRunning;
                    setIsTimerRunning(nextRunning);
                    if (!nextRunning) {
                      persistActiveProgress(activeVideo, timerSecondsRef.current);
                    }
                  }}
                  aria-label={isTimerRunning ? 'Pause timer' : 'Resume timer'}
                  className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                  title={isTimerRunning ? 'Pause timer' : 'Resume timer'}
                >
                  {isTimerRunning ? <Pause className="w-4 h-4 stroke-[1.75]" /> : <Play className="w-4 h-4 stroke-[1.75]" />}
                </button>
                <button
                  type="button"
                  onClick={() => handleResetProgress(activeVideo)}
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
                <div className="flex items-center gap-2 flex-wrap">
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
                    onClick={() => {
                      const targetVideo = activeVideo;
                      handleCloseVideo();
                      openJournalWithLink(
                        {
                          targetType: 'video',
                          targetId: targetVideo.id,
                          labelSnapshot: targetVideo.title,
                        },
                        'study_note'
                      );
                    }}
                    className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)] text-xs font-medium flex items-center gap-1.5 hover:border-[var(--line-strong)]"
                  >
                    <PenLine className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Write Private Note</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      addLearnedItem({
                        title: `${activeVideo.title} Insight`,
                        takeaway: (videoNote || activeVideo.description || '').trim() || `Key concept from ${activeVideo.title}.`,
                        pillarId: 'learn',
                        category: activeVideo.category,
                        sourceType: 'video',
                        sourceTitle: activeVideo.title,
                        recallPrompt: `What core insight did you learn from "${activeVideo.title}"?`,
                        recallAnswer: (videoNote || activeVideo.description || '').trim(),
                      });
                    }}
                    className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] text-xs font-medium flex items-center gap-1.5 hover:border-[var(--line-strong)]"
                  >
                    <Gem className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Extract Lesson</span>
                  </button>
                </div>

                <button
                  type="button"
                  onClick={handleCompleteSession}
                  className="min-h-[44px] py-2 px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 hover:opacity-90 transition-opacity"
                >
                  <CheckCircle className="w-4 h-4 stroke-[1.75]" />
                  <span>Complete &amp; Log Study (+20 XP, +2 coins)</span>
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
