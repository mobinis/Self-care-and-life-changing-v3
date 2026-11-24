import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { MeasurableTarget } from '../../types';
import {
  Target,
  Plus,
  Search,
  CheckCircle2,
  Clock,
  Trash2,
  Edit2,
  MoreVertical,
  Pause,
  Play,
  Archive,
  ShieldCheck,
  AlertTriangle,
  Dumbbell,
  BookOpen,
  Smartphone,
  Heart,
  BarChart3,
  Globe,
  Brain,
  Moon,
  Rocket,
  Sprout,
  ScrollText
} from 'lucide-react';
import { TargetEditorModal } from './TargetEditorModal';
import { LogProgressModal } from './LogProgressModal';
import { WorkoutHubView } from '../workout/WorkoutHubView';
import { ReadingHubView } from '../reading/ReadingHubView';
import { DigitalWellbeingHubView } from '../digital/DigitalWellbeingHubView';
import { ImpactHubView } from '../impact/ImpactHubView';
import { VisualAnalyticsView } from '../analytics/VisualAnalyticsView';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export const ProgressionLabView: React.FC = () => {
  const {
    state,
    deleteMeasurableTarget,
    toggleTargetStatus,
    toggleTargetMilestone,
    deleteActivityRecord
  } = useApp();

  const [mainView, setMainView] = useState<
    'targets' | 'workouts' | 'reading' | 'digital' | 'impact' | 'activity_log' | 'analytics'
  >('targets');
  const [selectedCategory, setSelectedCategory] = useState<string>('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<'active' | 'paused' | 'archived' | 'all'>('active');

  const [isEditorOpen, setIsEditorOpen] = useState(false);
  const [editingTarget, setEditingTarget] = useState<MeasurableTarget | null>(null);

  const [isLogModalOpen, setIsLogModalOpen] = useState(false);
  const [loggingTarget, setLoggingTarget] = useState<MeasurableTarget | null>(null);

  const [openMenuTargetId, setOpenMenuTargetId] = useState<string | null>(null);
  const [confirmDeleteTargetId, setConfirmDeleteTargetId] = useState<string | null>(null);
  const [confirmDeleteActivityId, setConfirmDeleteActivityId] = useState<string | null>(null);

  const today = DateUtils.todayStr();

  const activeTargets = state.measurableTargets.filter(t => t.status === 'active');
  const completedTargets = state.measurableTargets.filter(
    t => t.status === 'completed' || (!t.isReductionTarget && t.currentProgress >= t.targetValue)
  );
  const safeReductions = state.measurableTargets.filter(
    t => t.isReductionTarget && t.currentProgress <= t.targetValue
  );
  const todayActivities = state.activityRecords.filter(a => a.date === today);

  const filteredTargets = state.measurableTargets.filter(t => {
    if (statusFilter !== 'all' && t.status !== statusFilter) return false;
    if (selectedCategory !== 'all' && t.category !== selectedCategory) return false;
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      const matchTitle = t.title.toLowerCase().includes(q);
      const matchDesc = t.description.toLowerCase().includes(q);
      const matchNotes = t.notes.toLowerCase().includes(q);
      if (!matchTitle && !matchDesc && !matchNotes) return false;
    }
    return true;
  });

  const filteredActivities = state.activityRecords.filter(a => {
    if (selectedCategory !== 'all') {
      const matchTarget = state.measurableTargets.find(t => t.id === a.targetId);
      if (matchTarget && matchTarget.category !== selectedCategory) return false;
      if (!matchTarget && a.domain !== selectedCategory) return false;
    }
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      return a.title.toLowerCase().includes(q) || (a.notes && a.notes.toLowerCase().includes(q));
    }
    return true;
  });

  const handleOpenCreateTarget = () => {
    soundManager.playChime('click');
    setEditingTarget(null);
    setIsEditorOpen(true);
  };

  const handleOpenEditTarget = (t: MeasurableTarget) => {
    soundManager.playChime('click');
    setEditingTarget(t);
    setOpenMenuTargetId(null);
    setIsEditorOpen(true);
  };

  const handleOpenLogForTarget = (t?: MeasurableTarget) => {
    soundManager.playChime('click');
    setLoggingTarget(t || null);
    setIsLogModalOpen(true);
  };

  const categories: { id: string; label: string; icon: React.ReactNode }[] = [
    { id: 'all', label: 'All Domains', icon: <Globe className="w-3.5 h-3.5" /> },
    { id: 'fitness', label: 'Fitness', icon: <Dumbbell className="w-3.5 h-3.5" /> },
    { id: 'reading', label: 'Reading', icon: <BookOpen className="w-3.5 h-3.5" /> },
    { id: 'learning', label: 'Learning', icon: <Brain className="w-3.5 h-3.5" /> },
    { id: 'wellbeing', label: 'Wellbeing', icon: <Moon className="w-3.5 h-3.5" /> },
    { id: 'digital', label: 'Digital Detox', icon: <Smartphone className="w-3.5 h-3.5" /> },
    { id: 'work', label: 'Work', icon: <Rocket className="w-3.5 h-3.5" /> },
    { id: 'impact', label: 'Impact', icon: <Sprout className="w-3.5 h-3.5" /> }
  ];

  const getActivityIcon = (domain: string) => {
    switch (domain) {
      case 'workout':
        return <Dumbbell className="w-4 h-4 text-[var(--good)]" />;
      case 'reading':
        return <BookOpen className="w-4 h-4 text-[var(--warn)]" />;
      case 'learning':
        return <Brain className="w-4 h-4 text-[var(--info)]" />;
      case 'screentime':
        return <Smartphone className="w-4 h-4 text-[var(--info)]" />;
      case 'impact':
        return <Sprout className="w-4 h-4 text-[var(--good)]" />;
      default:
        return <Target className="w-4 h-4 text-[var(--primary)]" />;
    }
  };

  return (
    <div className="flex flex-col gap-4 text-[var(--text-primary)]">
      {/* 1. Header & Metric Summary Bar */}
      <div className="flex flex-col gap-3 p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)]">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <div className="flex items-center gap-2 flex-wrap">
              <Target className="w-5 h-5 text-[var(--primary)]" />
              <h2 className="text-base font-semibold tracking-tight">Progression Lab</h2>
              <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-[var(--bg-raised)] text-[var(--good)] border border-[var(--good)]">
                Targets &amp; Practice Logs
              </span>
            </div>
            <p className="text-[11px] text-[var(--text-muted)] mt-0.5">
              Define measurable targets, baselines, and review unified activity history
            </p>
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setMainView('reading');
              }}
              className="flex-1 sm:flex-none min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] hover:border-[var(--primary)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] flex items-center justify-center gap-1.5 transition-colors"
            >
              <BookOpen className="w-3.5 h-3.5 text-[var(--warn)]" />
              <span>Reading</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setMainView('workouts');
              }}
              className="flex-1 sm:flex-none min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] hover:border-[var(--primary)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] flex items-center justify-center gap-1.5 transition-colors"
            >
              <Dumbbell className="w-3.5 h-3.5 text-[var(--good)]" />
              <span>Workouts</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setMainView('digital');
              }}
              className="flex-1 sm:flex-none min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] hover:border-[var(--primary)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] flex items-center justify-center gap-1.5 transition-colors"
            >
              <Smartphone className="w-3.5 h-3.5 text-[var(--info)]" />
              <span>Digital</span>
            </button>
            <button
              type="button"
              onClick={() => handleOpenLogForTarget()}
              className="flex-1 sm:flex-none min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] hover:border-[var(--primary)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] flex items-center justify-center gap-1.5 transition-colors"
            >
              <Clock className="w-3.5 h-3.5 text-[var(--good)]" />
              <span>Log Activity</span>
            </button>
            <button
              type="button"
              onClick={handleOpenCreateTarget}
              className="flex-1 sm:flex-none min-h-[44px] px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] flex items-center justify-center gap-1.5 transition-opacity"
            >
              <Plus className="w-4 h-4" />
              <span>New Target</span>
            </button>
          </div>
        </div>

        {/* 4 Metric Summary Tiles */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 border-t border-[var(--border-subtle)]">
          <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Active Targets
            </span>
            <div className="flex items-baseline gap-1 mt-0.5 tabular-nums">
              <span className="text-xl font-semibold font-mono text-[var(--text-primary)]">
                {activeTargets.length}
              </span>
              <span className="text-[11px] text-[var(--text-muted)]">tracked</span>
            </div>
          </div>

          <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Targets Reached
            </span>
            <div className="flex items-baseline gap-1 mt-0.5 tabular-nums">
              <span className="text-xl font-semibold font-mono text-[var(--good)]">
                {completedTargets.length}
              </span>
              <span className="text-[11px] text-[var(--text-muted)]">completed</span>
            </div>
          </div>

          <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Under Ceiling
            </span>
            <div className="flex items-baseline gap-1 mt-0.5 tabular-nums">
              <span className="text-xl font-semibold font-mono text-[var(--info)]">
                {safeReductions.length}
              </span>
              <span className="text-[11px] text-[var(--text-muted)]">within limit</span>
            </div>
          </div>

          <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Today&apos;s Logs
            </span>
            <div className="flex items-baseline gap-1 mt-0.5 tabular-nums">
              <span className="text-xl font-semibold font-mono text-[var(--warn)]">
                {todayActivities.length}
              </span>
              <span className="text-[11px] text-[var(--text-muted)]">entries</span>
            </div>
          </div>
        </div>
      </div>

      {/* 2. Sub-Navigation */}
      <div className="flex flex-col sm:flex-row items-center justify-between gap-2.5">
        <div className="w-full sm:w-auto grid grid-cols-2 sm:grid-cols-4 md:grid-cols-7 gap-1 p-1 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)]">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('targets');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'targets'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Target className="w-3.5 h-3.5 shrink-0" />
            <span>Targets ({activeTargets.length})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('workouts');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'workouts'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Dumbbell className="w-3.5 h-3.5 shrink-0" />
            <span>Workouts ({state.workoutTemplates.length})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('reading');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'reading'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <BookOpen className="w-3.5 h-3.5 shrink-0" />
            <span>Reading ({state.bookResources.filter(b => b.status === 'reading').length})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('digital');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'digital'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Smartphone className="w-3.5 h-3.5 shrink-0" />
            <span>Digital ({state.screenTimeApps?.length || 0})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('impact');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'impact'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Heart className="w-3.5 h-3.5 shrink-0" />
            <span>Impact ({state.impactDeeds?.length || 0})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('activity_log');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors tabular-nums ${
              mainView === 'activity_log'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Clock className="w-3.5 h-3.5 shrink-0" />
            <span>Log ({state.activityRecords.length})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setMainView('analytics');
            }}
            className={`min-h-[44px] px-2.5 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors ${
              mainView === 'analytics'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <BarChart3 className="w-3.5 h-3.5 shrink-0" />
            <span>Analytics</span>
          </button>
        </div>

        {mainView !== 'workouts' &&
          mainView !== 'reading' &&
          mainView !== 'digital' &&
          mainView !== 'impact' && (
            <div className="w-full sm:w-64 relative flex items-center">
              <Search className="w-3.5 h-3.5 text-[var(--text-muted)] absolute left-3 pointer-events-none" />
              <input
                type="text"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                placeholder={mainView === 'targets' ? 'Search targets...' : 'Search activity records...'}
                className="w-full min-h-[44px] pl-9 pr-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] focus:outline-hidden"
              />
            </div>
          )}
      </div>

      {/* 3. Category Filter Chips */}
      {mainView !== 'workouts' &&
        mainView !== 'reading' &&
        mainView !== 'digital' &&
        mainView !== 'impact' && (
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            {categories.map(c => {
              const isSelected = selectedCategory === c.id;
              return (
                <button
                  type="button"
                  key={c.id}
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedCategory(c.id);
                  }}
                  className={`min-h-[44px] px-3.5 rounded-xl text-xs font-semibold shrink-0 flex items-center gap-1.5 border transition-colors ${
                    isSelected
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  {c.icon}
                  <span>{c.label}</span>
                </button>
              );
            })}
          </div>
        )}

      {/* 4. MAIN VIEW: TARGETS MATRIX */}
      {mainView === 'targets' && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between text-xs px-1 flex-wrap gap-2">
            <span className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider tabular-nums">
              {filteredTargets.length} Targets Found
            </span>

            <div className="flex items-center gap-1">
              {(['active', 'paused', 'archived', 'all'] as const).map(s => (
                <button
                  type="button"
                  key={s}
                  onClick={() => setStatusFilter(s)}
                  className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold capitalize transition-colors border ${
                    statusFilter === s
                      ? 'bg-[var(--bg-raised)] text-[var(--good)] border-[var(--good)]'
                      : 'border-transparent text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>

          {filteredTargets.length === 0 ? (
            <div className="p-8 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center flex flex-col items-center gap-2">
              <Target className="w-8 h-8 text-[var(--primary)]" />
              <h4 className="text-sm font-semibold">No progression targets found</h4>
              <p className="text-xs text-[var(--text-muted)] max-w-sm">
                Create a measurable target for strength, reading, focus, or screen limits.
              </p>
              <button
                type="button"
                onClick={handleOpenCreateTarget}
                className="mt-2 min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                + Create First Target
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {filteredTargets.map(t => {
                const percent =
                  t.targetValue > 0 ? Math.min(100, Math.round((t.currentProgress / t.targetValue) * 100)) : 0;
                const isOverCeiling = t.isReductionTarget && t.currentProgress > t.targetValue;
                const isSafeReduction = t.isReductionTarget && t.currentProgress <= t.targetValue;

                const size = 56;
                const strokeWidth = 4.5;
                const radius = (size - strokeWidth) / 2;
                const circumference = radius * 2 * Math.PI;
                const strokeOffset = circumference - (Math.min(100, percent) / 100) * circumference;

                const ringStrokeVar = t.isReductionTarget
                  ? isOverCeiling
                    ? 'var(--danger)'
                    : 'var(--info)'
                  : percent >= 100
                  ? 'var(--good)'
                  : 'var(--primary)';

                return (
                  <div
                    key={t.id}
                    className={`relative p-4 rounded-3xl bg-[var(--bg-surface)] border transition-colors flex flex-col justify-between gap-3 ${
                      t.status === 'paused'
                        ? 'opacity-70 border-[var(--border-subtle)]'
                        : isOverCeiling
                        ? 'border-[var(--danger)]'
                        : 'border-[var(--border-subtle)] hover:border-[var(--primary)]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-3 min-w-0">
                        <div className="relative w-14 h-14 shrink-0 flex items-center justify-center">
                          <svg className="w-full h-full -rotate-90" viewBox={`0 0 ${size} ${size}`}>
                            <circle
                              cx={size / 2}
                              cy={size / 2}
                              r={radius}
                              fill="transparent"
                              stroke="var(--border-subtle)"
                              strokeWidth={strokeWidth}
                            />
                            <circle
                              cx={size / 2}
                              cy={size / 2}
                              r={radius}
                              fill="transparent"
                              stroke={ringStrokeVar}
                              strokeWidth={strokeWidth}
                              strokeDasharray={circumference}
                              strokeDashoffset={strokeOffset}
                              strokeLinecap="round"
                            />
                          </svg>
                          <span className="absolute text-lg">{t.icon}</span>
                        </div>

                        <div className="flex flex-col min-w-0">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <h4 className="text-sm font-semibold text-[var(--text-primary)] truncate">
                              {t.title}
                            </h4>
                            {t.status === 'paused' && (
                              <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] font-semibold">
                                Paused
                              </span>
                            )}
                          </div>

                          <div className="flex items-center gap-2 text-[11px] text-[var(--text-muted)] flex-wrap mt-0.5">
                            <span className="capitalize">{t.category}</span>
                            <span>•</span>
                            <span className="capitalize">{t.trackingPeriod}</span>
                            {t.linkedSkillId && (
                              <>
                                <span>•</span>
                                <span className="text-[var(--good)] font-semibold">Skill Link</span>
                              </>
                            )}
                          </div>
                        </div>
                      </div>

                      <div className="relative shrink-0">
                        <button
                          type="button"
                          aria-label={`Target actions for ${t.title}`}
                          aria-expanded={openMenuTargetId === t.id}
                          onClick={() => {
                            setOpenMenuTargetId(openMenuTargetId === t.id ? null : t.id);
                            setConfirmDeleteTargetId(null);
                          }}
                          className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center hover:bg-[var(--bg-raised)] text-[var(--text-muted)]"
                        >
                          <MoreVertical className="w-4 h-4" />
                        </button>

                        {openMenuTargetId === t.id && (
                          <div className="absolute right-0 top-12 z-30 w-48 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] p-1.5 flex flex-col gap-0.5 text-xs">
                            <button
                              type="button"
                              onClick={() => handleOpenEditTarget(t)}
                              className="min-h-[44px] px-3 rounded-xl text-left hover:bg-[var(--bg-surface)] flex items-center gap-2 text-[var(--text-primary)]"
                            >
                              <Edit2 className="w-3.5 h-3.5 text-[var(--text-muted)]" />
                              <span>Edit Target</span>
                            </button>

                            <button
                              type="button"
                              onClick={() => {
                                toggleTargetStatus(t.id, t.status === 'paused' ? 'active' : 'paused');
                                setOpenMenuTargetId(null);
                              }}
                              className="min-h-[44px] px-3 rounded-xl text-left hover:bg-[var(--bg-surface)] flex items-center gap-2 text-[var(--text-primary)]"
                            >
                              {t.status === 'paused' ? (
                                <>
                                  <Play className="w-3.5 h-3.5 text-[var(--good)]" />
                                  <span>Resume Target</span>
                                </>
                              ) : (
                                <>
                                  <Pause className="w-3.5 h-3.5 text-[var(--warn)]" />
                                  <span>Pause Target</span>
                                </>
                              )}
                            </button>

                            <button
                              type="button"
                              onClick={() => {
                                toggleTargetStatus(t.id, t.status === 'archived' ? 'active' : 'archived');
                                setOpenMenuTargetId(null);
                              }}
                              className="min-h-[44px] px-3 rounded-xl text-left hover:bg-[var(--bg-surface)] flex items-center gap-2 text-[var(--text-muted)]"
                            >
                              <Archive className="w-3.5 h-3.5" />
                              <span>{t.status === 'archived' ? 'Unarchive' : 'Archive'}</span>
                            </button>

                            {confirmDeleteTargetId === t.id ? (
                              <div className="flex items-center gap-1 p-1">
                                <button
                                  type="button"
                                  onClick={() => {
                                    deleteMeasurableTarget(t.id);
                                    setOpenMenuTargetId(null);
                                    setConfirmDeleteTargetId(null);
                                  }}
                                  className="flex-1 min-h-[44px] px-2 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                                >
                                  Delete
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setConfirmDeleteTargetId(null)}
                                  className="flex-1 min-h-[44px] px-2 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--text-muted)] text-xs font-semibold"
                                >
                                  Cancel
                                </button>
                              </div>
                            ) : (
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteTargetId(t.id)}
                                className="min-h-[44px] px-3 rounded-xl text-left hover:bg-[var(--bg-surface)] text-[var(--danger)] flex items-center gap-2"
                              >
                                <Trash2 className="w-3.5 h-3.5" />
                                <span>Delete</span>
                              </button>
                            )}
                          </div>
                        )}
                      </div>
                    </div>

                    {/* Progress Bar */}
                    <div className="flex flex-col gap-1.5 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
                      <div className="flex items-center justify-between text-xs tabular-nums">
                        <div className="flex items-baseline gap-1">
                          <span className="font-mono font-semibold text-sm text-[var(--text-primary)]">
                            {t.currentProgress}
                          </span>
                          <span className="text-[11px] text-[var(--text-muted)]">/</span>
                          <span className="font-mono text-xs text-[var(--text-muted)]">
                            {t.targetValue} {t.unit}
                          </span>
                        </div>

                        {t.isReductionTarget ? (
                          isSafeReduction ? (
                            <span className="text-[11px] font-semibold text-[var(--info)] flex items-center gap-1">
                              <ShieldCheck className="w-3.5 h-3.5" />
                              <span>Under Ceiling</span>
                            </span>
                          ) : (
                            <span className="text-[11px] font-semibold text-[var(--danger)] flex items-center gap-1">
                              <AlertTriangle className="w-3.5 h-3.5" />
                              <span>Exceeded</span>
                            </span>
                          )
                        ) : (
                          <span className="text-[11px] font-mono font-semibold text-[var(--good)]">
                            {percent}%
                          </span>
                        )}
                      </div>

                      <div className="w-full h-2 rounded-full bg-[var(--bg-canvas)] overflow-hidden">
                        <div
                          className="h-full rounded-full transition-all duration-300"
                          style={{
                            width: `${Math.min(100, percent)}%`,
                            backgroundColor: ringStrokeVar
                          }}
                        />
                      </div>
                    </div>

                    {/* Milestones Stepper */}
                    {t.milestones && t.milestones.length > 0 && (
                      <div className="flex flex-col gap-1 pt-1">
                        <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-muted)] tabular-nums">
                          Milestones ({t.milestones.filter(m => m.isCompleted).length}/{t.milestones.length})
                        </span>
                        <div className="flex flex-col gap-1">
                          {t.milestones.map((m, idx) => (
                            <button
                              type="button"
                              key={m.id}
                              onClick={() => toggleTargetMilestone(t.id, m.id)}
                              className="min-h-[44px] flex items-center gap-2 text-left px-2 rounded-xl hover:bg-[var(--bg-raised)] text-xs transition-colors"
                            >
                              <div
                                className={`w-4 h-4 rounded-sm flex items-center justify-center shrink-0 border transition-colors ${
                                  m.isCompleted
                                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                    : 'border-[var(--border-subtle)] text-transparent'
                                }`}
                              >
                                <CheckCircle2 className="w-3 h-3" />
                              </div>
                              <span
                                className={`text-xs truncate ${
                                  m.isCompleted
                                    ? 'line-through text-[var(--text-muted)]'
                                    : 'text-[var(--text-primary)]'
                                }`}
                              >
                                #{idx + 1} {m.title}
                              </span>
                            </button>
                          ))}
                        </div>
                      </div>
                    )}

                    {/* Shared Tags */}
                    {t.tagIds.length > 0 && (
                      <div className="flex flex-wrap gap-1.5">
                        {t.tagIds.map(tId => {
                          const tag = state.sharedTags.find(st => st.id === tId);
                          if (!tag) return null;
                          return (
                            <span
                              key={tag.id}
                              className="px-2 py-0.5 rounded-md text-[10px] font-semibold border border-[var(--border-subtle)] bg-[var(--bg-raised)]"
                              style={{ color: tag.color }}
                            >
                              {tag.name}
                            </span>
                          );
                        })}
                      </div>
                    )}

                    {/* Bottom Quick-Log */}
                    <div className="pt-2 border-t border-[var(--border-subtle)] flex items-center justify-between gap-2">
                      <span className="text-[11px] text-[var(--text-muted)] font-mono tabular-nums">
                        Base: {t.baselineValue} {t.unit}
                      </span>

                      <button
                        type="button"
                        onClick={() => handleOpenLogForTarget(t)}
                        className="min-h-[44px] px-3.5 rounded-xl bg-[var(--bg-raised)] hover:bg-[var(--primary)] text-[var(--good)] hover:text-[var(--on-primary)] border border-[var(--border-subtle)] text-xs font-semibold flex items-center gap-1.5 transition-colors"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Log Session</span>
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {mainView === 'reading' && <ReadingHubView />}
      {mainView === 'workouts' && <WorkoutHubView />}
      {mainView === 'digital' && <DigitalWellbeingHubView />}
      {mainView === 'impact' && <ImpactHubView />}

      {mainView === 'activity_log' && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between text-xs px-1">
            <span className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider tabular-nums">
              {filteredActivities.length} Activity Records
            </span>
            <button
              type="button"
              onClick={() => handleOpenLogForTarget()}
              className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Record Activity</span>
            </button>
          </div>

          {filteredActivities.length === 0 ? (
            <div className="p-8 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center flex flex-col items-center gap-2">
              <ScrollText className="w-8 h-8 text-[var(--text-muted)]" />
              <h4 className="text-sm font-semibold">No activity recorded yet</h4>
              <p className="text-xs text-[var(--text-muted)] max-w-sm">
                Log a workout set, reading pages, deep focus session, or screen-time check.
              </p>
              <button
                type="button"
                onClick={() => handleOpenLogForTarget()}
                className="mt-2 min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                + Log Activity
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-2">
              {filteredActivities.map(act => {
                const actTime = new Date(act.timestamp).toLocaleTimeString([], {
                  hour: '2-digit',
                  minute: '2-digit'
                });
                const isToday = act.date === today;
                const isConfirming = confirmDeleteActivityId === act.id;

                return (
                  <div
                    key={act.id}
                    className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] hover:border-[var(--primary)] transition-colors flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                  >
                    <div className="flex items-start gap-3 min-w-0">
                      <div className="w-9 h-9 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center shrink-0">
                        {getActivityIcon(act.domain)}
                      </div>

                      <div className="flex flex-col min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h4 className="text-xs font-semibold text-[var(--text-primary)]">
                            {act.title}
                          </h4>
                          <span className="text-[10px] font-mono tabular-nums px-2 py-0.5 rounded-full bg-[var(--bg-raised)] border border-[var(--good)] text-[var(--good)] font-semibold">
                            +{act.value} {act.unit}
                          </span>
                        </div>

                        <div className="flex items-center gap-2 text-[11px] text-[var(--text-muted)] flex-wrap mt-0.5 tabular-nums">
                          <span className="font-mono">
                            {isToday ? `Today at ${actTime}` : `${act.date} • ${actTime}`}
                          </span>
                          {act.durationMinutes && (
                            <>
                              <span>•</span>
                              <span>{act.durationMinutes} min</span>
                            </>
                          )}
                          <span>•</span>
                          <span className="text-[var(--warn)] font-semibold">+{act.xpEarned || 15} XP</span>
                        </div>

                        {act.notes && (
                          <p className="text-[11px] font-mono text-[var(--text-secondary)] mt-1.5 bg-[var(--bg-raised)] p-2 rounded-xl border border-[var(--border-subtle)]">
                            {act.notes}
                          </p>
                        )}

                        {act.tagIds.length > 0 && (
                          <div className="flex flex-wrap gap-1 mt-1.5">
                            {act.tagIds.map(tId => {
                              const tag = state.sharedTags.find(st => st.id === tId);
                              if (!tag) return null;
                              return (
                                <span
                                  key={tag.id}
                                  className="px-2 py-0.5 rounded-md text-[10px] font-semibold bg-[var(--bg-raised)] border border-[var(--border-subtle)]"
                                  style={{ color: tag.color }}
                                >
                                  {tag.name}
                                </span>
                              );
                            })}
                          </div>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center justify-end shrink-0">
                      {isConfirming ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => {
                              deleteActivityRecord(act.id);
                              setConfirmDeleteActivityId(null);
                            }}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                          >
                            Delete
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteActivityId(null)}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] text-xs font-semibold"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteActivityId(act.id)}
                          aria-label={`Delete ${act.title}`}
                          className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-raised)] flex items-center justify-center transition-colors"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {mainView === 'analytics' && <VisualAnalyticsView />}

      <TargetEditorModal
        isOpen={isEditorOpen}
        onClose={() => {
          setIsEditorOpen(false);
          setEditingTarget(null);
        }}
        target={editingTarget}
      />

      <LogProgressModal
        isOpen={isLogModalOpen}
        onClose={() => {
          setIsLogModalOpen(false);
          setLoggingTarget(null);
        }}
        target={loggingTarget}
      />
    </div>
  );
};
