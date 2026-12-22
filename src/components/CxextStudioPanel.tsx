import React, { useMemo, useState } from 'react';
import { Play, RotateCcw, ShieldAlert, ShieldCheck, Sparkles, Upload } from 'lucide-react';
import {
  CXEXT_NEVER_GRANT_DENYLIST,
  CXEXT_QUOTAS,
  CXEXT_STUDIO_TEMPLATES,
  createDefaultCxextPlatformState,
} from '../engines/cxextPlatformEngine';
import { useAppStore } from '../store/AppStore';

export const CxextStudioPanel: React.FC = () => {
  const {
    state,
    selectCxextExtension,
    installCxextFromTemplate,
    installCxextFromJson,
    runCxextRule,
    toggleCxextStatus,
    resetCxextExtension,
  } = useAppStore();

  const platform = useMemo(
    () => state.cxextState ?? createDefaultCxextPlatformState(),
    [state.cxextState]
  );
  const installedList = useMemo(() => Object.values(platform.extensions), [platform.extensions]);
  const activeExt =
    (platform.activeExtensionId && platform.extensions[platform.activeExtensionId]) || installedList[0];

  const [showJsonImport, setShowJsonImport] = useState(false);
  const [jsonDraft, setJsonDraft] = useState('');
  const [importError, setImportError] = useState<string | null>(null);
  const [showInspector, setShowInspector] = useState(false);

  return (
    <div className="space-y-3 border-t border-[var(--line)] pt-4">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <div className="flex items-center gap-1.5">
              <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
              <h3 className="text-sm font-semibold">.cxext Declarative Studio &amp; Sandbox</h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Pure bounded AST runtime · Max {CXEXT_QUOTAS.maxNodesPerScreen} UI nodes/screen · {CXEXT_QUOTAS.maxOpsPerEval} ops/eval · Auto-quarantine after {CXEXT_QUOTAS.quarantineErrorThreshold} errors.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowJsonImport((v) => !v)}
            className="flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold"
          >
            <Upload className="h-3.5 w-3.5" /> Import .cxext JSON
          </button>
        </div>

        {/* Guided Studio Templates */}
        <div className="space-y-1.5">
          <p className="font-mono-num text-[10px] font-bold uppercase tracking-wider text-[var(--text-3)]">
            Guided Creation Templates
          </p>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-5">
            {CXEXT_STUDIO_TEMPLATES.map((tpl) => (
              <button
                key={tpl.id}
                type="button"
                onClick={() => installCxextFromTemplate(tpl.id)}
                className="min-h-[48px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-left transition-colors hover:border-[var(--ember)]"
              >
                <p className="text-xs font-semibold text-[var(--text)]">{tpl.name}</p>
                <p className="mt-0.5 font-mono-num text-[10px] uppercase text-[var(--ember-text)]">
                  + Create {tpl.templateKind.replace('_', ' ')}
                </p>
              </button>
            ))}
          </div>
        </div>

        {/* Immutable Never-Grant Denylist */}
        <div className="cairn-sunken flex flex-wrap items-center gap-2 p-2.5 text-[11px]">
          <span className="inline-flex items-center gap-1 font-semibold text-[var(--danger)]">
            <ShieldAlert className="h-3.5 w-3.5" /> Never-Grant Denylist:
          </span>
          <span className="font-mono-num text-[var(--text-2)]">
            {CXEXT_NEVER_GRANT_DENYLIST.join(', ')}
          </span>
        </div>
      </section>

      {showJsonImport && (
        <section className="cairn-card space-y-2">
          <textarea
            value={jsonDraft}
            onChange={(e) => {
              setJsonDraft(e.target.value);
              setImportError(null);
            }}
            rows={5}
            placeholder='{"id":"cx.custom.sample","name":"Custom Check","capabilities":["storage.extension_kv"],...}'
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 font-mono-num text-[11px]"
          />
          {importError && <p className="text-xs font-semibold text-[var(--danger)]">{importError}</p>}
          <button
            type="button"
            onClick={() => {
              const res = installCxextFromJson(jsonDraft);
              if (!res.ok) {
                setImportError(res.error);
              } else {
                setImportError(null);
                setJsonDraft('');
                setShowJsonImport(false);
              }
            }}
            className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
          >
            Validate &amp; Install Extension
          </button>
        </section>
      )}

      {/* Installed .cxext Extensions + Linear Runner */}
      <div className="grid grid-cols-1 gap-3 lg:grid-cols-3">
        <section className="cairn-card space-y-2 lg:col-span-1">
          <p className="font-mono-num text-[11px] font-bold uppercase text-[var(--text-2)]">
            Installed ({installedList.length})
          </p>
          <div className="space-y-1.5">
            {installedList.map((ext) => {
              const selected = ext.manifest.id === activeExt?.manifest.id;
              return (
                <button
                  key={ext.manifest.id}
                  type="button"
                  onClick={() => selectCxextExtension(ext.manifest.id)}
                  className={`flex min-h-[48px] w-full items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-2.5 py-2 text-left ${
                    selected
                      ? 'border-[var(--ember)] bg-[var(--surface)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                  }`}
                >
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold">{ext.manifest.name}</p>
                    <p className="font-mono-num text-[10px] text-[var(--text-3)]">
                      {ext.manifest.provenance} · {ext.status}
                    </p>
                  </div>
                  <ShieldCheck
                    className={`h-4 w-4 shrink-0 ${
                      ext.status === 'ACTIVE'
                        ? 'text-[var(--ok)]'
                        : ext.status === 'QUARANTINED'
                          ? 'text-[var(--danger)]'
                          : 'text-[var(--text-3)]'
                    }`}
                  />
                </button>
              );
            })}
          </div>
        </section>

        {activeExt && (
          <section className="cairn-card space-y-3 lg:col-span-2">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <h4 className="text-sm font-semibold">{activeExt.manifest.name}</h4>
                <p className="text-xs text-[var(--text-2)]">{activeExt.manifest.summary}</p>
                <p className="mt-1 font-mono-num text-[10px] text-[var(--text-3)]">
                  Granted: {activeExt.grantedCapabilities.join(', ') || 'none'} · Reminders today: {activeExt.remindersSentToday}/{CXEXT_QUOTAS.maxRemindersPerDay}
                </p>
              </div>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() => toggleCxextStatus(activeExt.manifest.id)}
                  className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold"
                >
                  {activeExt.status === 'ACTIVE' ? 'Pause' : 'Resume'}
                </button>
                <button
                  type="button"
                  onClick={() => resetCxextExtension(activeExt.manifest.id)}
                  className="flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-[11px] font-semibold"
                >
                  <RotateCcw className="h-3 w-3" /> Reset
                </button>
              </div>
            </div>

            {activeExt.status === 'QUARANTINED' && (
              <div className="rounded-[var(--radius-ctrl)] border border-[var(--danger)] bg-[var(--surface-sunken)] p-2.5 text-xs text-[var(--danger)]">
                Quarantined after {activeExt.errorCount} consecutive errors: {activeExt.lastError}. Press Reset to recover.
              </div>
            )}

            {/* Sandboxed State Metrics */}
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
              {Object.entries(activeExt.state).map(([k, v]) => (
                <div key={k} className="cairn-sunken p-2.5">
                  <p className="font-mono-num text-[10px] uppercase text-[var(--text-3)]">{k.replace(/_/g, ' ')}</p>
                  <p className="font-mono-num text-sm font-semibold text-[var(--text)]">{String(v)}</p>
                </div>
              ))}
            </div>

            {/* Linear When -> Then Rule Cards */}
            <div className="space-y-1.5">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-2)]">
                Declarative Rules (Bounded AST)
              </p>
              <div className="flex flex-wrap gap-2">
                {activeExt.manifest.rules.map((r) => (
                  <button
                    key={r.id}
                    type="button"
                    onClick={() => runCxextRule(activeExt.manifest.id, r.id)}
                    className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Play className="h-3 w-3" /> {r.triggerLabel}
                  </button>
                ))}
              </div>
            </div>

            {activeExt.logs.length > 0 && (
              <ul className="cairn-sunken space-y-1 p-2.5 font-mono-num text-[11px] text-[var(--text-2)]">
                {activeExt.logs.slice(-5).reverse().map((l) => (
                  <li key={l.id}>{l.text}</li>
                ))}
              </ul>
            )}

            <button
              type="button"
              onClick={() => setShowInspector((v) => !v)}
              className="text-[11px] font-semibold text-[var(--ember-text)]"
            >
              {showInspector ? 'Hide JSON Inspector' : 'Inspect Declarative JSON'}
            </button>
            {showInspector && (
              <textarea
                readOnly
                rows={6}
                value={JSON.stringify(activeExt.manifest, null, 2)}
                aria-label="CXEXT manifest JSON inspector"
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2 font-mono-num text-[10px]"
              />
            )}
          </section>
        )}
      </div>
    </div>
  );
};
