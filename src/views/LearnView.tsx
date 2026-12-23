import React, { useMemo } from 'react';
import {
  ArrowRight,
  BookOpen,
  Compass,
  FlaskConical,
  GraduationCap,
  Landmark,
  Layers,
  Mic,
  Plus,
  Sparkles,
  Video,
} from 'lucide-react';
import { sanitizeClxLibraryState } from '../engines/clxLearningEngine';
import { projectExistingLibraryResources } from '../engines/curatedResourceEngine';
import { MONEY_LESSONS, MONEY_NON_ADVISORY_NOTICE, MONEY_TRACKS } from '../engines/moneyCurriculumData';
import { sanitizeMoneyPillarState } from '../engines/moneyPillarEngine';
import { todayStr } from '../engines/scienceAndSky';
import { computeWholeLifePortfolioSummary } from '../engines/wholeLifeEngine';
import { useAppStore } from '../store/AppStore';
import type {
  GrowthHubId,
  LearnSectionId,
  SanctuaryRouteId,
  TimeBlockingModeId,
} from '../types';
import { CairnButton, CairnEmptyState, CairnStatusBanner } from '../components/DesignPrimitives';
import { ResearchPackCard } from '../components/ResearchPackCard';
import { GrowthView } from './GrowthView';

const LEARN_SECTIONS: Array<{
  id: LearnSectionId;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: 'continue', label: 'Continue', icon: Sparkles },
  { id: 'domains', label: 'Domains (16)', icon: Compass },
  { id: 'courses', label: '.clx & Voice', icon: Video },
  { id: 'finance', label: 'Money Skills', icon: Landmark },
  { id: 'resources', label: 'Books & Pilots', icon: BookOpen },
];

export const LearnView: React.FC<{
  section: LearnSectionId;
  onChangeSection: (s: LearnSectionId) => void;
  libraryTab: 'books' | 'videos' | 'clx' | 'voice';
  onChangeLibraryTab: (t: 'books' | 'videos' | 'clx' | 'voice') => void;
  resourceMode: 'books' | 'explorations' | 'recall';
  onChangeResourceMode: (m: 'books' | 'explorations' | 'recall') => void;
  onChangeGrowthHub: (h: GrowthHubId) => void;
  onNavigate: (
    route: SanctuaryRouteId,
    hub?: GrowthHubId,
    tbMode?: TimeBlockingModeId
  ) => void;
  onOpenResourceCapture?: () => void;
}> = ({
  section,
  onChangeSection,
  libraryTab,
  onChangeLibraryTab,
  resourceMode,
  onChangeResourceMode,
  onChangeGrowthHub,
  onNavigate,
  onOpenResourceCapture,
}) => {
  const { state, selectMoneyTab } = useAppStore();
  const today = todayStr();

  const wlSummary = useMemo(() => computeWholeLifePortfolioSummary(state), [state]);
  const mp = useMemo(() => sanitizeMoneyPillarState(state.moneyPillar), [state.moneyPillar]);

  const clxLib = useMemo(() => sanitizeClxLibraryState(state.clxLibrary), [state.clxLibrary]);
  const clxPackages = Object.values(clxLib.packages);
  const activeClx = clxLib.packages[clxLib.activePackageId] ?? clxPackages[0];
  const activeClxProg = activeClx
    ? clxLib.progressByPackage[activeClx.manifest.packageId]
    : undefined;
  const clxUnitCount = activeClx
    ? activeClx.modules.reduce((acc, m) => acc + m.units.length, 0)
    : 0;
  const clxDoneCount = activeClxProg?.completedUnitIds.length ?? 0;

  const activeBook =
    state.bookResources.find((b) => b.status === 'reading') ?? state.bookResources[0];
  const nextVideo =
    state.videoResources.find((v) => !v.completed) ?? state.videoResources[0];
  const dueRecallCount = state.learnedItems.filter((l) => l.nextReviewDate <= today).length;
  const moneyPassedCount = Object.values(mp.lessonProgress).filter(
    (p) => p.explored || p.exercisePassed
  ).length;

  return (
    <div className="space-y-4">
      {/* Workspace Header & Readiness Strip */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="min-w-0">
            <h1 className="font-display text-lg font-semibold tracking-tight text-[var(--text)]">
              Learn Workspace
            </h1>
            <p className="mt-0.5 text-xs text-[var(--text-2)]">
              Whole-life curriculum, interactive .clx packs, voice practice, books, and financial literacy.
            </p>
          </div>
          <div className="flex w-full min-w-0 flex-wrap items-center gap-2 sm:w-auto sm:shrink-0">
            <button
              type="button"
              onClick={() => {
                onChangeLibraryTab('voice');
                onChangeSection('courses');
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
            >
              <Mic className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              English Voice Studio
            </button>
            <button
              type="button"
              onClick={() => {
                onChangeResourceMode('recall');
                onChangeSection('resources');
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <GraduationCap className="h-3.5 w-3.5" />
              Recall ({dueRecallCount} due)
            </button>
            {onOpenResourceCapture && (
              <button
                type="button"
                onClick={onOpenResourceCapture}
                className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
              >
                <Plus className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                Add / Import Resource
              </button>
            )}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Whole-Life Evidence</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {wlSummary.avgEvidenceIndexPct}% ({wlSummary.completedLessonsCount}/{wlSummary.totalLessonsCount})
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">.clx Packs</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {clxPackages.length} loaded · {clxDoneCount}/{clxUnitCount} units
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Money Literacy</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {moneyPassedCount}/{MONEY_LESSONS.length} lessons
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Books &amp; Courses</p>
            <p className="font-mono-num mt-0.5 text-sm font-semibold text-[var(--text)]">
              {state.bookResources.length} books · {state.videoResources.length} courses
            </p>
          </div>
        </div>

        {/* Section Tabs */}
        <div
          role="tablist"
          aria-label="Learn sections"
          className="grid grid-cols-2 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 sm:grid-cols-5"
        >
          {LEARN_SECTIONS.map((item) => {
            const Icon = item.icon;
            const active = section === item.id;
            return (
              <button
                key={item.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onChangeSection(item.id)}
                className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold transition-colors last:col-span-2 sm:last:col-span-1 ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <Icon className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate">{item.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* SECTION 1: CONTINUE LEARNING */}
      {section === 'continue' && (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
          <div className="space-y-4 lg:col-span-7">
            <section className="cairn-card space-y-3">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[var(--text)]">Resume Where You Left Off</h2>
                <button
                  type="button"
                  onClick={() => onChangeSection('domains')}
                  className="text-xs font-semibold text-[var(--ember-text)]"
                >
                  All 16 Domains →
                </button>
              </div>

              {!activeClx && !wlSummary.bottleneckDomain && !activeBook && !nextVideo ? (
                <CairnEmptyState
                  title="Nothing in progress yet"
                  message="Pick a Whole-Life domain, import a .clx pack, or add a book or course to resume here."
                  action={
                    <CairnButton onClick={() => onChangeSection('domains')}>
                      Browse 16 Domains
                    </CairnButton>
                  }
                />
              ) : (
                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                  {activeClx && (
                  <button
                    type="button"
                    onClick={() => {
                      onChangeLibraryTab('clx');
                      onChangeSection('courses');
                    }}
                    className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                  >
                    <div>
                      <p className="font-mono-num text-[10px] font-semibold uppercase text-[var(--ember-text)]">
                        Active .clx Pack
                      </p>
                      <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">
                        {activeClx.manifest.title}
                      </p>
                      <p className="mt-0.5 text-[11px] text-[var(--text-2)]">
                        {clxDoneCount}/{clxUnitCount} units completed
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[var(--ember-text)]">
                      Resume Studio <ArrowRight className="h-3 w-3" />
                    </span>
                  </button>
                )}

                {wlSummary.bottleneckDomain && (
                  <button
                    type="button"
                    onClick={() => onChangeSection('domains')}
                    className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                  >
                    <div>
                      <p className="font-mono-num text-[10px] font-semibold uppercase text-[var(--ember-text)]">
                        Next Domain Leverage
                      </p>
                      <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">
                        {wlSummary.bottleneckDomain.domain.title}
                      </p>
                      <p className="mt-0.5 text-[11px] text-[var(--text-2)]">
                        {wlSummary.bottleneckDomain.nextStepHint}
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[var(--ember-text)]">
                      Open Domain Lesson <ArrowRight className="h-3 w-3" />
                    </span>
                  </button>
                )}

                {activeBook && (
                  <button
                    type="button"
                    onClick={() => {
                      onChangeResourceMode('books');
                      onChangeSection('resources');
                    }}
                    className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                  >
                    <div>
                      <p className="font-mono-num text-[10px] font-semibold uppercase text-[var(--ember-text)]">
                        Current Reading
                      </p>
                      <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">
                        {activeBook.title}
                      </p>
                      <p className="font-mono-num mt-0.5 text-[11px] text-[var(--text-2)]">
                        p.{activeBook.currentPage} / {activeBook.totalPages} · {activeBook.author}
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[var(--ember-text)]">
                      Log Pages &amp; Quotes <ArrowRight className="h-3 w-3" />
                    </span>
                  </button>
                )}

                {nextVideo && (
                  <button
                    type="button"
                    onClick={() => {
                      onChangeLibraryTab('videos');
                      onChangeSection('courses');
                    }}
                    className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                  >
                    <div>
                      <p className="font-mono-num text-[10px] font-semibold uppercase text-[var(--ember-text)]">
                        Video Course
                      </p>
                      <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">
                        {nextVideo.title}
                      </p>
                      <p className="font-mono-num mt-0.5 text-[11px] text-[var(--text-2)]">
                        {Math.round(nextVideo.watchedSeconds / 60)}m /{' '}
                        {Math.round(nextVideo.durationSeconds / 60)}m · {nextVideo.platform}
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[var(--ember-text)]">
                      Continue Watching <ArrowRight className="h-3 w-3" />
                    </span>
                  </button>
                )}
              </div>
              )}
            </section>
          </div>

          <div className="space-y-4 lg:col-span-5">
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-[var(--text)]">
                  Practice &amp; Skill Studios
                </h2>
              </div>
              <div className="space-y-2">
                <button
                  type="button"
                  onClick={() => {
                    onChangeLibraryTab('voice');
                    onChangeSection('courses');
                  }}
                  className="cairn-sunken flex w-full items-center justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-[var(--text)]">
                      English Practice Studio
                    </p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Guided speaking prompts, shadowing &amp; browser local recording check
                    </p>
                  </div>
                  <Mic className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                </button>
                <button
                  type="button"
                  onClick={() => onChangeSection('finance')}
                  className="cairn-sunken flex w-full items-center justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-[var(--text)]">
                      Financial Literacy Curriculum
                    </p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      {MONEY_TRACKS.length} practical tracks · {moneyPassedCount}/{MONEY_LESSONS.length} explored
                    </p>
                  </div>
                  <Landmark className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onChangeResourceMode('explorations');
                    onChangeSection('resources');
                  }}
                  className="cairn-sunken flex w-full items-center justify-between gap-2 p-3 text-left hover:border-[var(--ember)]"
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-[var(--text)]">
                      7-Day Micro-Pilots &amp; Explorations
                    </p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      {state.explorationItems.length} active experiments
                    </p>
                  </div>
                  <FlaskConical className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                </button>
              </div>
            </section>
          </div>
        </div>
      )}

      {/* SECTION 2: 16 WHOLE-LIFE DOMAINS */}
      {section === 'domains' && (
        <GrowthView
          hub="domains"
          onChangeHub={onChangeGrowthHub}
          onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
          onNavigateRoute={(r) => onNavigate(r)}
          embeddedHeader={false}
        />
      )}

      {/* SECTION 3: .CLX PACKS, VIDEO COURSES & VOICE STUDIO */}
      {section === 'courses' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3.5 py-2.5">
            <span className="text-xs text-[var(--text-2)]">
              Courses, modular <code>.clx</code> learning packages, and browser voice practice
            </span>
            <div className="flex flex-wrap gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
              {(
                [
                  { id: 'clx', label: '.clx Packs' },
                  { id: 'videos', label: `Video Courses (${state.videoResources.length})` },
                  { id: 'voice', label: 'Voice Practice' },
                ] as const
              ).map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => onChangeLibraryTab(tab.id)}
                  className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                    libraryTab === tab.id
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'text-[var(--text-2)]'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          </div>

          <GrowthView
            hub="library"
            onChangeHub={onChangeGrowthHub}
            onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
            onNavigateRoute={(r) => onNavigate(r)}
            embeddedHeader={false}
            initialLibraryTab={libraryTab === 'books' ? 'clx' : libraryTab}
          />
        </div>
      )}

      {/* SECTION 4: FINANCIAL LITERACY CURRICULUM (SHARED WITH MONEY PILLAR) */}
      {section === 'finance' && (
        <section className="cairn-card space-y-3">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="min-w-0">
              <h2 className="text-sm font-semibold text-[var(--text)]">
                Financial Literacy &amp; Venture Pathways
              </h2>
              <p className="mt-0.5 text-xs text-[var(--text-2)]">
                Reads and shares your canonical Money Pillar lesson progress without duplicating ledger balances.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                selectMoneyTab('learn');
                onNavigate('money');
              }}
              className="flex min-h-[38px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              Open Full Money Curriculum <ArrowRight className="h-3.5 w-3.5" />
            </button>
          </div>

          <CairnStatusBanner
            tone="info"
            title="Educational curriculum only"
            message={MONEY_NON_ADVISORY_NOTICE}
          />

          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
            {MONEY_TRACKS.map((track) => {
              const trackLessons = MONEY_LESSONS.filter((l) => l.trackId === track.id);
              const done = trackLessons.filter(
                (l) => mp.lessonProgress[l.id]?.exercisePassed || mp.lessonProgress[l.id]?.explored
              ).length;
              return (
                <button
                  key={track.id}
                  type="button"
                  onClick={() => {
                    selectMoneyTab('learn');
                    onNavigate('money');
                  }}
                  className="cairn-sunken flex flex-col justify-between gap-2 p-3 text-left transition-colors hover:border-[var(--ember)]"
                >
                  <div>
                    <p className="font-mono-num text-[10px] font-semibold text-[var(--ember-text)]">
                      Track {track.order} · {done}/{trackLessons.length} done
                    </p>
                    <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">{track.title}</p>
                    <p className="mt-0.5 text-[11px] text-[var(--text-2)]">{track.subtitle}</p>
                  </div>
                  <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                    Study track →
                  </span>
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* SECTION 5: BOOKS, EXPLORATIONS & FEYNMAN RECALL */}
      {section === 'resources' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface)] px-3.5 py-2.5">
            <div className="flex items-center gap-2">
              <Layers className="h-4 w-4 text-[var(--ember-text)]" />
              <span className="text-xs font-semibold text-[var(--text)]">
                Reading Library, Active Explorations &amp; Retrieval Recall
              </span>
            </div>
            <div className="flex flex-wrap gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
              {(
                [
                  { id: 'books', label: `Books (${state.bookResources.length})` },
                  { id: 'explorations', label: `Explorations (${state.explorationItems.length})` },
                  { id: 'recall', label: `Feynman Recall (${dueRecallCount} due)` },
                ] as const
              ).map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => onChangeResourceMode(tab.id)}
                  className={`min-h-[32px] rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                    resourceMode === tab.id
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'text-[var(--text-2)]'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          </div>

          {resourceMode === 'books' && (
            <GrowthView
              hub="library"
              onChangeHub={onChangeGrowthHub}
              onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
              onNavigateRoute={(r) => onNavigate(r)}
              embeddedHeader={false}
              initialLibraryTab="books"
            />
          )}
          {resourceMode === 'explorations' && (
            <GrowthView
              hub="exploration"
              onChangeHub={onChangeGrowthHub}
              onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
              onNavigateRoute={(r) => onNavigate(r)}
              embeddedHeader={false}
            />
          )}
          {resourceMode === 'recall' && (
            <GrowthView
              hub="recall"
              onChangeHub={onChangeGrowthHub}
              onJumpToSkyCalendar={() => onNavigate('timeblocking', undefined, 'today')}
              onNavigateRoute={(r) => onNavigate(r)}
              embeddedHeader={false}
            />
          )}

          {(() => {
            const packs = (state.curatedLibrary?.researchPacks ?? []).filter((p) => !p.archived);
            const curatedResources = (state.curatedLibrary?.resources ?? []).filter((r) => !r.archived);
            if (packs.length === 0 && curatedResources.length === 0) return null;
            const resourcesById = new Map(
              projectExistingLibraryResources(state).map((r) => [r.id, r])
            );
            return (
              <section className="cairn-card space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-sm font-semibold text-[var(--text)]">
                      Imported Research Packs &amp; Study Links ({packs.length} packs · {curatedResources.length} saved)
                    </h2>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Shared directly with Vault Saved Resources (single canonical store).
                    </p>
                  </div>
                  {onOpenResourceCapture && (
                    <CairnButton onClick={onOpenResourceCapture}>
                      Add / Import Resource
                    </CairnButton>
                  )}
                </div>
                {packs.map((pack) => (
                  <ResearchPackCard key={pack.id} pack={pack} resourcesById={resourcesById} />
                ))}
                {curatedResources.length > 0 && (
                  <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                    {curatedResources.slice(0, 8).map((res) => (
                      <div key={res.id} className="cairn-sunken p-2.5 text-xs space-y-1">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[10px] font-semibold text-[var(--ember-text)]">
                            {res.kind.replace(/_/g, ' ')}
                          </span>
                          {res.domainId && (
                            <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[10px] text-[var(--text-2)]">
                              {res.domainId.replace(/^wl_/, '').replace(/_/g, ' ')}
                            </span>
                          )}
                          {res.classification?.status === 'needs_review' && (
                            <span className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[10px] text-[var(--ember-text)]">
                              review
                            </span>
                          )}
                        </div>
                        <p className="font-semibold text-[var(--text)]">{res.title}</p>
                        {res.canonicalUrl && (
                          <a
                            href={res.canonicalUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="block truncate font-mono-num text-[10px] text-[var(--ember-text)] underline"
                          >
                            {res.canonicalUrl}
                          </a>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </section>
            );
          })()}
        </div>
      )}
    </div>
  );
};
