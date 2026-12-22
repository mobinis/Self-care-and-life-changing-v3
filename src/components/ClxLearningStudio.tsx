import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Bookmark,
  Check,
  Download,
  ExternalLink,
  FileJson,
  Package,
  Plus,
  Upload,
  WifiOff,
} from 'lucide-react';
import {
  buildAuthoredClxPackageJson,
  createDefaultClxLibraryState,
  formatTimestampMmSs,
  listPackageUnits,
  parseTimestampToSeconds,
} from '../engines/clxLearningEngine';
import { useAppStore } from '../store/AppStore';
import type { ClxImportDiff } from '../types';

export const ClxLearningStudio: React.FC = () => {
  const {
    state,
    selectClxPackage,
    importClxPackageJson,
    toggleClxUnitComplete,
    addClxTimestampNote,
    promoteClxNoteToRecall,
    submitClxExercise,
    overrideClxPrereq,
    exportClxPackage,
    showToast,
  } = useAppStore();

  const library = useMemo(
    () => state.clxLibrary ?? createDefaultClxLibraryState(),
    [state.clxLibrary]
  );
  const packages = useMemo(() => Object.values(library.packages), [library.packages]);
  const activePkg = library.packages[library.activePackageId] ?? packages[0];
  const progress = library.progressByPackage[activePkg.manifest.packageId];
  const units = useMemo(() => listPackageUnits(activePkg), [activePkg]);

  const [selectedUnitId, setSelectedUnitId] = useState<string>(units[0]?.id ?? '');
  const activeUnit =
    units.find((u) => u.id === selectedUnitId) ??
    units.find((u) => u.id === progress?.lastUnitId) ??
    units[0];

  const [tsInput, setTsInput] = useState('01:30');
  const [noteDraft, setNoteDraft] = useState('');
  const [chosenOpt, setChosenOpt] = useState<number | null>(null);
  const [rubricLevel, setRubricLevel] = useState<number>(2);
  const [showImportExport, setShowImportExport] = useState(false);
  const [showAuthorBuilder, setShowAuthorBuilder] = useState(false);
  const [authorTitle, setAuthorTitle] = useState('');
  const [authorSubtitle, setAuthorSubtitle] = useState('');
  const [authorDomain, setAuthorDomain] = useState('communication');
  const [authorOffline, setAuthorOffline] = useState<'FULL_OFFLINE' | 'HYBRID_ONLINE_VIDEO'>('FULL_OFFLINE');
  const [authorUnitTitle, setAuthorUnitTitle] = useState('');
  const [authorSummary, setAuthorSummary] = useState('');
  const [authorTakeaway, setAuthorTakeaway] = useState('');
  const [authorPrompt, setAuthorPrompt] = useState('');
  const [authorOptA, setAuthorOptA] = useState('');
  const [authorOptB, setAuthorOptB] = useState('');
  const [authorOptC, setAuthorOptC] = useState('');
  const [authorCorrectIdx, setAuthorCorrectIdx] = useState(0);
  const [authorError, setAuthorError] = useState<string | null>(null);
  const [importJson, setImportJson] = useState('');
  const [importError, setImportError] = useState<string | null>(null);
  const [lastDiff, setLastDiff] = useState<ClxImportDiff | null>(null);
  const [exportOutput, setExportOutput] = useState<string>('');
  const [isOfflinePreview, setIsOfflinePreview] = useState(false);

  const missingPrereqs = useMemo(() => {
    if (!activeUnit) return [];
    const done = new Set(progress?.completedUnitIds ?? []);
    const overrides = new Set(progress?.prereqOverrides ?? []);
    if (overrides.has(activeUnit.id)) return [];
    return activeUnit.recommendedPrerequisites.filter((p) => !done.has(p));
  }, [activeUnit, progress]);

  const unitNotes = useMemo(
    () =>
      (progress?.timestampNotes ?? [])
        .filter((n) => n.unitId === activeUnit?.id)
        .sort((a, b) => a.seconds - b.seconds),
    [progress, activeUnit?.id]
  );

  const exResult = activeUnit ? progress?.exerciseResults[activeUnit.exercise.id] : undefined;
  const completedCount = progress?.completedUnitIds.length ?? 0;

  return (
    <div className="space-y-3">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-1.5">
              <Package className="h-4 w-4 text-[var(--ember-text)]" />
              <h3 className="text-sm font-semibold">Universal .clx Learning Packs</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Portable offline-first packs with timestamped video cues, non-destructive updates, and Clean vs Personal export.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-1.5">
            <button
              type="button"
              onClick={() => setIsOfflinePreview((v) => !v)}
              className={`flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                isOfflinePreview
                  ? 'border-[var(--warn)] bg-[var(--surface-sunken)] text-[var(--warn)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              <WifiOff className="h-3.5 w-3.5" />
              {isOfflinePreview ? 'Offline View On' : 'Simulate Offline'}
            </button>
            <button
              type="button"
              onClick={() => setShowAuthorBuilder((v) => !v)}
              className={`flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                showAuthorBuilder
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]'
              }`}
            >
              <Plus className="h-3.5 w-3.5" />
              Create Pack
            </button>
            <button
              type="button"
              onClick={() => setShowImportExport((v) => !v)}
              className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold text-[var(--text)]"
            >
              <FileJson className="h-3.5 w-3.5" />
              Import / Export
            </button>
          </div>
        </div>

        {/* Pack Selector */}
        <div className="grid grid-cols-1 gap-2 md:grid-cols-3">
          {packages.map((pkg) => {
            const active = pkg.manifest.packageId === activePkg.manifest.packageId;
            const totalU = listPackageUnits(pkg).length;
            const doneU = library.progressByPackage[pkg.manifest.packageId]?.completedUnitIds.length ?? 0;
            return (
              <button
                key={pkg.manifest.packageId}
                type="button"
                onClick={() => {
                  selectClxPackage(pkg.manifest.packageId);
                  setSelectedUnitId(pkg.modules[0]?.units[0]?.id ?? '');
                  setChosenOpt(null);
                }}
                className={`min-h-[48px] rounded-[var(--radius-ctrl)] border p-2.5 text-left transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--surface)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)]'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                    v{pkg.manifest.contentVersion} · {pkg.manifest.offlineCapabilities === 'FULL_OFFLINE' ? 'Full Offline' : 'Hybrid Video'}
                  </span>
                  <span className="font-mono-num text-[10px] text-[var(--text-3)]">
                    {doneU}/{totalU}
                  </span>
                </div>
                <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">{pkg.manifest.title}</p>
                <p className="mt-0.5 line-clamp-2 text-[11px] text-[var(--text-2)]">{pkg.manifest.subtitle}</p>
              </button>
            );
          })}
        </div>

        {activePkg.manifest.nonAdvisoryNote && (
          <div className="flex items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-[11px] text-[var(--text-2)]">
            <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--warn)]" />
            <span>{activePkg.manifest.nonAdvisoryNote}</span>
          </div>
        )}
      </section>

      {showAuthorBuilder && (
        <section className="cairn-card space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Visual .clx Pack Author Builder
            </h4>
            <span className="text-[11px] text-[var(--text-2)]">No manual JSON required</span>
          </div>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <input
              type="text"
              value={authorTitle}
              onChange={(e) => {
                setAuthorTitle(e.target.value);
                setAuthorError(null);
              }}
              placeholder="Pack title (e.g., Calm Negotiation Basics)"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={authorSubtitle}
              onChange={(e) => setAuthorSubtitle(e.target.value)}
              placeholder="Short subtitle"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={authorDomain}
              onChange={(e) => setAuthorDomain(e.target.value)}
              placeholder="Domain tag (e.g., psychology, systems)"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <select
              value={authorOffline}
              onChange={(e) => setAuthorOffline(e.target.value as 'FULL_OFFLINE' | 'HYBRID_ONLINE_VIDEO')}
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            >
              <option value="FULL_OFFLINE">Full Offline</option>
              <option value="HYBRID_ONLINE_VIDEO">Hybrid Online Video</option>
            </select>
          </div>
          <input
            type="text"
            value={authorUnitTitle}
            onChange={(e) => setAuthorUnitTitle(e.target.value)}
            placeholder="First lesson title"
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <textarea
            value={authorSummary}
            onChange={(e) => {
              setAuthorSummary(e.target.value);
              setAuthorError(null);
            }}
            rows={2}
            placeholder="Core lesson summary (required)"
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
          <input
            type="text"
            value={authorTakeaway}
            onChange={(e) => setAuthorTakeaway(e.target.value)}
            placeholder="Key takeaway"
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={authorPrompt}
            onChange={(e) => setAuthorPrompt(e.target.value)}
            placeholder="Scenario practice check prompt"
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
            <input
              type="text"
              value={authorOptA}
              onChange={(e) => setAuthorOptA(e.target.value)}
              placeholder="Option 1"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={authorOptB}
              onChange={(e) => setAuthorOptB(e.target.value)}
              placeholder="Option 2"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={authorOptC}
              onChange={(e) => setAuthorOptC(e.target.value)}
              placeholder="Option 3 (optional)"
              className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
              Correct option:
              <select
                value={authorCorrectIdx}
                onChange={(e) => setAuthorCorrectIdx(Number(e.target.value))}
                className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs text-[var(--text)]"
              >
                <option value={0}>Option 1</option>
                <option value={1}>Option 2</option>
                <option value={2}>Option 3</option>
              </select>
            </label>
            <button
              type="button"
              onClick={() => {
                if (!authorTitle.trim() || !authorSummary.trim()) {
                  setAuthorError('Enter both a pack title and a short lesson summary.');
                  return;
                }
                const json = buildAuthoredClxPackageJson({
                  title: authorTitle,
                  subtitle: authorSubtitle,
                  domainTag: authorDomain,
                  offlineCapabilities: authorOffline,
                  unitTitle: authorUnitTitle || authorTitle,
                  unitSummary: authorSummary,
                  takeaway: authorTakeaway,
                  exercisePrompt: authorPrompt,
                  optionA: authorOptA,
                  optionB: authorOptB,
                  optionC: authorOptC,
                  correctIndex: authorCorrectIdx,
                  explanation: 'Authored directly inside Cairn .clx Studio.',
                });
                const res = importClxPackageJson(json);
                if (!res.ok) {
                  setAuthorError(res.error);
                  return;
                }
                setLastDiff(res.diff);
                setExportOutput(json);
                setAuthorError(null);
                selectClxPackage(res.diff.packageId);
                setSelectedUnitId('unit_custom_101');
                setShowAuthorBuilder(false);
                setShowImportExport(true);
                setAuthorTitle('');
                setAuthorSubtitle('');
                setAuthorUnitTitle('');
                setAuthorSummary('');
                setAuthorTakeaway('');
                setAuthorPrompt('');
                setAuthorOptA('');
                setAuthorOptB('');
                setAuthorOptC('');
                showToast('Created and validated custom .clx pack');
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Plus className="h-3.5 w-3.5" /> Validate &amp; Save Pack
            </button>
          </div>
          {authorError && <p className="text-xs font-medium text-[var(--danger)]">{authorError}</p>}
        </section>
      )}

      {showImportExport && (
        <section className="cairn-card space-y-2.5">
          <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Non-Destructive .clx Import &amp; Export
          </h4>
          <textarea
            value={importJson}
            onChange={(e) => {
              setImportJson(e.target.value);
              setImportError(null);
            }}
            rows={5}
            placeholder="Paste .clx.json package content to import or update without erasing progress..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 font-mono-num text-[11px]"
          />
          {importError && <p className="text-xs font-medium text-[var(--danger)]">{importError}</p>}
          {lastDiff && (
            <div className="cairn-sunken p-2.5 font-mono-num text-[11px] text-[var(--text-2)]">
              Diff for {lastDiff.packageId}: {lastDiff.previousVersion ?? 'new'} → {lastDiff.incomingVersion} · +{lastDiff.addedUnitIds.length} added, {lastDiff.updatedUnitIds.length} updated, {lastDiff.unchangedUnitIds.length} unchanged · Preserved {lastDiff.preservedProgressCount} completed &amp; {lastDiff.preservedNotesCount} notes.
            </div>
          )}
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => {
                const res = importClxPackageJson(importJson);
                if (!res.ok) {
                  setImportError(res.error);
                } else {
                  setLastDiff(res.diff);
                  setImportError(null);
                }
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Upload className="h-3.5 w-3.5" /> Validate &amp; Import
            </button>
            <button
              type="button"
              onClick={() => {
                const json = exportClxPackage(activePkg.manifest.packageId, 'clean_author');
                setExportOutput(json);
                showToast('Generated Clean Author Package JSON');
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
            >
              <Download className="h-3.5 w-3.5" /> Clean Author Export
            </button>
            <button
              type="button"
              onClick={() => {
                const json = exportClxPackage(activePkg.manifest.packageId, 'personal_archive');
                setExportOutput(json);
                showToast('Generated Personal Study Archive JSON');
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
            >
              <Download className="h-3.5 w-3.5" /> Personal Archive Export
            </button>
          </div>
          {exportOutput && (
            <textarea
              readOnly
              value={exportOutput}
              rows={4}
              aria-label="Exported CLX package JSON"
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2 font-mono-num text-[10px]"
            />
          )}
        </section>
      )}

      {activeUnit && (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-3">
          {/* Unit List */}
          <section className="cairn-card space-y-2 lg:col-span-1">
            <p className="font-mono-num text-[11px] font-bold uppercase text-[var(--text-2)]">
              Units ({completedCount}/{units.length} complete)
            </p>
            <div className="space-y-1.5">
              {units.map((u) => {
                const done = progress?.completedUnitIds.includes(u.id) ?? false;
                const selected = u.id === activeUnit.id;
                return (
                  <button
                    key={u.id}
                    type="button"
                    onClick={() => {
                      setSelectedUnitId(u.id);
                      setChosenOpt(null);
                    }}
                    className={`flex min-h-[44px] w-full items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-2.5 py-2 text-left ${
                      selected
                        ? 'border-[var(--ember)] bg-[var(--surface)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                    }`}
                  >
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold">{u.title}</p>
                      <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                        {u.durationMinutes} min · {u.exercise.kind.replace(/_/g, ' ')}
                      </p>
                    </div>
                    {done && <Check className="h-4 w-4 shrink-0 text-[var(--ok)]" />}
                  </button>
                );
              })}
            </div>
          </section>

          {/* Active Unit Detail */}
          <section className="cairn-card space-y-3 lg:col-span-2">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div className="min-w-0">
                <h4 className="text-sm font-semibold">{activeUnit.title}</h4>
                <p className="font-mono-num text-[11px] text-[var(--text-3)]">
                  {activePkg.manifest.title} · {activeUnit.durationMinutes} min · License: {activePkg.manifest.license}
                </p>
              </div>
              <button
                type="button"
                onClick={() => toggleClxUnitComplete(activePkg.manifest.packageId, activeUnit.id)}
                className={`min-h-[38px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                  progress?.completedUnitIds.includes(activeUnit.id)
                    ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                    : 'bg-[var(--ember)] text-[var(--on-ember)]'
                }`}
              >
                {progress?.completedUnitIds.includes(activeUnit.id) ? 'Completed' : 'Mark Complete'}
              </button>
            </div>

            {missingPrereqs.length > 0 && (
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-[var(--warn)] bg-[var(--surface-sunken)] p-2.5 text-xs">
                <span className="text-[var(--text)]">
                  Recommended prerequisite not yet completed: <strong className="font-mono-num">{missingPrereqs.join(', ')}</strong>
                </span>
                <button
                  type="button"
                  onClick={() => overrideClxPrereq(activePkg.manifest.packageId, activeUnit.id)}
                  className="min-h-[32px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold"
                >
                  Jump Anyway
                </button>
              </div>
            )}

            <p className="text-xs leading-relaxed text-[var(--text)]">{activeUnit.summaryMarkdown}</p>

            {activeUnit.keyTakeaways.length > 0 && (
              <ul className="cairn-sunken list-disc space-y-1 py-2 pl-6 pr-3 text-xs text-[var(--text-2)]">
                {activeUnit.keyTakeaways.map((kt, idx) => (
                  <li key={`${activeUnit.id}_kt_${idx}`}>{kt}</li>
                ))}
              </ul>
            )}

            {/* Media Slots */}
            {activeUnit.mediaSlots.length > 0 && (
              <div className="space-y-1.5">
                <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-2)]">Media References</p>
                {activeUnit.mediaSlots.map((slot) => (
                  <div key={slot.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs">
                    <div className="min-w-0">
                      <p className="font-medium text-[var(--text)]">{slot.label}</p>
                      <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                        {slot.requiresInternet ? 'Requires Internet' : 'Offline Asset Slot'}
                        {slot.localRef ? ` · ${slot.localRef}` : ''}
                      </p>
                    </div>
                    {slot.requiresInternet && isOfflinePreview ? (
                      <span className="font-mono-num text-[11px] font-semibold text-[var(--warn)]">
                        Unavailable Offline — text summary remains readable
                      </span>
                    ) : slot.externalUrl ? (
                      <a
                        href={slot.externalUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--ember-text)]"
                      >
                        <ExternalLink className="h-3.5 w-3.5" /> Open Link
                      </a>
                    ) : (
                      <span className="font-mono-num text-[10px] text-[var(--text-3)]">Local ref ready</span>
                    )}
                  </div>
                ))}
              </div>
            )}

            {/* Timestamped Notes */}
            <div className="space-y-2 border-t border-[var(--line)] pt-3">
              <div className="flex items-center gap-1.5">
                <Bookmark className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                <p className="text-xs font-semibold">Timestamped Notes (mm:ss → Recall)</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <input
                  type="text"
                  value={tsInput}
                  onChange={(e) => setTsInput(e.target.value)}
                  aria-label="Timestamp mm:ss"
                  placeholder="01:30"
                  className="min-h-[38px] w-20 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                />
                <input
                  type="text"
                  value={noteDraft}
                  onChange={(e) => setNoteDraft(e.target.value)}
                  placeholder="Capture a cue or key moment..."
                  className="min-h-[38px] min-w-[180px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!noteDraft.trim()) return;
                    addClxTimestampNote(
                      activePkg.manifest.packageId,
                      activeUnit.id,
                      parseTimestampToSeconds(tsInput),
                      noteDraft
                    );
                    setNoteDraft('');
                  }}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Save Cue
                </button>
              </div>
              {unitNotes.length > 0 && (
                <div className="space-y-1.5">
                  {unitNotes.map((n) => (
                    <div key={n.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2 text-xs">
                      <div className="min-w-0">
                        <span className="mr-2 font-mono-num font-bold text-[var(--ember-text)]">
                          {formatTimestampMmSs(n.seconds)}
                        </span>
                        <span className="text-[var(--text)]">{n.text}</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => promoteClxNoteToRecall(activePkg.manifest.packageId, n.id)}
                        disabled={Boolean(n.promotedToRecallId)}
                        className="min-h-[32px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold disabled:opacity-60"
                      >
                        {n.promotedToRecallId ? 'In Recall' : 'Save to Recall'}
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Exercise & Self-Rubric */}
            <div className="space-y-2 border-t border-[var(--line)] pt-3">
              <p className="text-xs font-semibold">
                Practice Check ({activeUnit.exercise.kind.replace(/_/g, ' ')})
              </p>
              <p className="text-xs text-[var(--text-2)]">{activeUnit.exercise.prompt}</p>
              {activeUnit.exercise.options && activeUnit.exercise.options.length > 0 ? (
                <div className="space-y-1.5">
                  {activeUnit.exercise.options.map((opt, idx) => (
                    <button
                      key={`${activeUnit.exercise.id}_opt_${idx}`}
                      type="button"
                      onClick={() => setChosenOpt(idx)}
                      className={`flex min-h-[40px] w-full items-center gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-left text-xs ${
                        chosenOpt === idx
                          ? 'border-[var(--ember)] bg-[var(--surface)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                      }`}
                    >
                      <span className="font-mono-num font-bold">{idx + 1}.</span>
                      <span>{opt}</span>
                    </button>
                  ))}
                </div>
              ) : (
                <div className="flex flex-wrap gap-1.5">
                  {(activeUnit.exercise.rubricLevels ?? ['Emerging', 'Practicing', 'Proficient', 'Teachable']).map((lvl, idx) => (
                    <button
                      key={lvl}
                      type="button"
                      onClick={() => setRubricLevel(idx)}
                      className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                        rubricLevel === idx
                          ? 'border-[var(--ember)] bg-[var(--surface)] text-[var(--text)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                      }`}
                    >
                      {lvl}
                    </button>
                  ))}
                </div>
              )}
              <button
                type="button"
                onClick={() =>
                  submitClxExercise(
                    activePkg.manifest.packageId,
                    activeUnit.exercise.id,
                    chosenOpt ?? undefined,
                    rubricLevel
                  )
                }
                className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                Check Answer
              </button>
              {exResult && (
                <div className="cairn-sunken p-2.5 text-xs">
                  <p className={`font-semibold ${exResult.passed ? 'text-[var(--ok)]' : 'text-[var(--warn)]'}`}>
                    {exResult.passed ? 'Passed' : 'Keep practicing'}
                  </p>
                  <p className="mt-0.5 text-[var(--text-2)]">{activeUnit.exercise.explanation}</p>
                </div>
              )}
            </div>
          </section>
        </div>
      )}
    </div>
  );
};
