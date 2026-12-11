import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  Check,
  Clock,
  Info,
  Link2,
  List,
  Search,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import type {
  PluginHostCommandTrigger,
  PluginNodeDef,
  PluginRecordItem,
  PluginRenderResult,
} from '../../plugins/pluginSchema';
import {
  DeterministicRuleDistiller,
  NON_AI_NOTICE,
  PluginTier2SearchEngine,
} from '../../plugins/pluginTier2Engine';

export interface PluginActionOptions {
  targetRecordId?: string | null;
  confirmed?: boolean;
  cancelled?: boolean;
}

interface PluginDeclarativeRendererProps {
  pluginId: string;
  renderResult: PluginRenderResult;
  onExecuteAction: (
    nodeId: string,
    inputs: Record<string, string>,
    options?: PluginActionOptions
  ) => void;
  onStageHostCommand?: (cmd: PluginHostCommandTrigger) => void;
  compact?: boolean;
  resetToken?: number;
}

function themeCardClass(themeToken?: string): string {
  switch (themeToken) {
    case 'primary':
      return 'bg-[var(--surface-raised)] border-[var(--primary)]/50';
    case 'secondary':
      return 'bg-[var(--surface-sunken)] border-[var(--ember)]/40';
    case 'error':
      return 'bg-[var(--surface-sunken)] border-[var(--danger)]/50';
    case 'surfaceVariant':
      return 'bg-[var(--surface-sunken)] border-[var(--line-strong)]';
    default:
      return 'bg-[var(--surface-sunken)] border-[var(--line)]';
  }
}

export const PluginDeclarativeRenderer: React.FC<PluginDeclarativeRendererProps> = ({
  pluginId,
  renderResult,
  onExecuteAction,
  onStageHostCommand,
  compact = false,
  resetToken = 0,
}) => {
  const [formValues, setFormValues] = useState<Record<string, string>>(() => ({
    ...renderResult.resolvedVariables,
  }));
  const [selectedRecordId, setSelectedRecordId] = useState<string>('');

  const prevPluginIdRef = useRef(pluginId);
  const prevResetTokenRef = useRef(resetToken);

  useEffect(() => {
    if (prevPluginIdRef.current !== pluginId || prevResetTokenRef.current !== resetToken) {
      prevPluginIdRef.current = pluginId;
      prevResetTokenRef.current = resetToken;
      setFormValues({ ...renderResult.resolvedVariables });
      return;
    }
    setFormValues((prev) => ({
      ...renderResult.resolvedVariables,
      ...prev,
    }));
  }, [pluginId, resetToken, renderResult.resolvedVariables]);

  const allRecords = useMemo(
    () => Object.values(renderResult.recordCollections || {}).flat(),
    [renderResult.recordCollections]
  );

  useEffect(() => {
    if (allRecords.length === 0) {
      setSelectedRecordId('');
    } else if (!allRecords.some((r) => r.id === selectedRecordId)) {
      setSelectedRecordId(allRecords[0].id);
    }
  }, [allRecords, selectedRecordId]);

  if (!renderResult.ok) {
    return (
      <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)]/50 text-xs text-[var(--danger)]">
        {renderResult.errorMessage || 'Plugin render failed validation bounds.'}
      </div>
    );
  }

  const renderedById = new Map(renderResult.visibleNodes.map((rn) => [rn.node.nodeId, rn]));
  const topLevelNodes = renderResult.visibleNodes.filter(
    ({ node }) => !node.parentId || !renderedById.has(node.parentId)
  );
  const childrenByParent = new Map<string, typeof renderResult.visibleNodes>();
  for (const rn of renderResult.visibleNodes) {
    if (rn.node.parentId && renderedById.has(rn.node.parentId)) {
      const list = childrenByParent.get(rn.node.parentId) ?? [];
      list.push(rn);
      childrenByParent.set(rn.node.parentId, list);
    }
  }

  const renderNode = ({
    node,
    resolvedTitle,
    resolvedBody,
  }: (typeof renderResult.visibleNodes)[number]): React.ReactNode => {
    const childNodes = childrenByParent.get(node.nodeId) ?? [];
    const colKey = node.recordCollection || 'records';
    const records = renderResult.recordCollections[colKey] || [];
    return (
      <PluginNodeCard
        key={node.nodeId}
        node={node}
        resolvedTitle={resolvedTitle}
        resolvedBody={resolvedBody}
        formValues={formValues}
        records={records}
        allCollections={renderResult.recordCollections}
        selectedRecordId={selectedRecordId}
        onSelectRecord={setSelectedRecordId}
        wikiLinkIndex={renderResult.wikiLinkIndex ?? null}
        activeRouteId={renderResult.activeRouteId}
        resetToken={resetToken}
        distillOutput={renderResult.resolvedVariables['distill_output'] ?? ''}
        onFieldChange={(key, val) => setFormValues((prev) => ({ ...prev, [key]: val }))}
        onExecute={(inputs, opts) => onExecuteAction(node.nodeId, inputs, opts)}
        onStageHostCommand={onStageHostCommand}
        compact={compact}
      >
        {childNodes.length > 0 && (
          <div className="flex flex-col gap-2 pt-2">
            {childNodes.map((child) => renderNode(child))}
          </div>
        )}
      </PluginNodeCard>
    );
  };

  return (
    <div className="flex flex-col gap-2.5">
      {/* Tier-2 Multi-Route Header & Sub-Screen Navigation Bar */}
      {renderResult.availableRoutes.length > 1 && (
        <nav
          aria-label="Plugin sub-screens"
          className="flex flex-wrap items-center gap-1.5 pb-1 border-b border-[var(--line)]"
        >
          {renderResult.routeStack.length > 0 && (
            <button
              type="button"
              onClick={() => onExecuteAction('__nav_back__', formValues)}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1"
            >
              <ArrowLeft className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Back</span>
            </button>
          )}
          {renderResult.availableRoutes.map((route) => {
            const isCurrent = route.routeId === renderResult.activeRouteId;
            return (
              <button
                key={route.routeId}
                type="button"
                aria-current={isCurrent ? 'page' : undefined}
                onClick={() => {
                  onExecuteAction('__nav_route__', {
                    ...formValues,
                    targetRouteId: route.routeId,
                  });
                }}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors ${
                  isCurrent
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                }`}
              >
                {route.title}
              </button>
            );
          })}
        </nav>
      )}

      {topLevelNodes.map((rn) => renderNode(rn))}
    </div>
  );
};

interface PluginNodeCardProps {
  node: PluginNodeDef;
  resolvedTitle: string;
  resolvedBody: string;
  formValues: Record<string, string>;
  records: PluginRecordItem[];
  allCollections: Record<string, PluginRecordItem[]>;
  selectedRecordId: string;
  onSelectRecord: (id: string) => void;
  wikiLinkIndex: PluginRenderResult['wikiLinkIndex'];
  activeRouteId: string;
  resetToken: number;
  distillOutput: string;
  onFieldChange: (key: string, val: string) => void;
  onExecute: (inputs: Record<string, string>, options?: PluginActionOptions) => void;
  onStageHostCommand?: (cmd: PluginHostCommandTrigger) => void;
  compact: boolean;
  children?: React.ReactNode;
}

const PluginNodeCard: React.FC<PluginNodeCardProps> = ({
  node,
  resolvedTitle,
  resolvedBody,
  formValues,
  records,
  allCollections,
  selectedRecordId,
  onSelectRecord,
  wikiLinkIndex,
  activeRouteId,
  resetToken,
  distillOutput,
  onFieldChange,
  onExecute,
  onStageHostCommand,
  compact,
  children,
}) => {
  const type = node.type;
  const searchTargetVar = (node.targetVariable || 'search_query').trim() || 'search_query';
  const clampedDebounceMs = Math.min(1000, Math.max(100, node.debounceMs ?? 300));

  const [confirmingDeleteId, setConfirmingDeleteId] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState<string>(() => formValues[searchTargetVar] ?? '');
  const [debouncedQuery, setDebouncedQuery] = useState<string>(
    () => formValues[searchTargetVar] ?? ''
  );
  const [searchPara, setSearchPara] = useState<string>('');
  const [favoritesOnly, setFavoritesOnly] = useState<boolean>(false);
  const [draftsOnly, setDraftsOnly] = useState<boolean>(false);
  const [includeArchived, setIncludeArchived] = useState<boolean>(false);

  const boundedMinutes = Math.min(30, Math.max(1, node.timerMinutes ?? 5));
  const [secondsLeft, setSecondsLeft] = useState<number>(boundedMinutes * 60);
  const [timerRunning, setTimerRunning] = useState<boolean>(false);

  const onFieldChangeRef = useRef(onFieldChange);
  onFieldChangeRef.current = onFieldChange;
  const onExecuteRef = useRef(onExecute);
  onExecuteRef.current = onExecute;
  const formValuesRef = useRef(formValues);
  formValuesRef.current = formValues;
  const prevSearchResetRef = useRef({ nodeId: node.nodeId, resetToken, targetVar: searchTargetVar });
  const lastSyncedSearchRef = useRef<string>(debouncedQuery);
  const timerCompletionFiredRef = useRef<boolean>(false);

  useEffect(() => {
    if (
      prevSearchResetRef.current.nodeId !== node.nodeId ||
      prevSearchResetRef.current.resetToken !== resetToken ||
      prevSearchResetRef.current.targetVar !== searchTargetVar
    ) {
      prevSearchResetRef.current = { nodeId: node.nodeId, resetToken, targetVar: searchTargetVar };
      const initialQ = formValuesRef.current[searchTargetVar] ?? '';
      setSearchQuery(initialQ);
      setDebouncedQuery(initialQ);
      lastSyncedSearchRef.current = initialQ;
    }
  }, [node.nodeId, resetToken, searchTargetVar]);

  useEffect(() => {
    if (type !== 'search_bar') return;
    const handle = setTimeout(() => {
      setDebouncedQuery(searchQuery);
    }, clampedDebounceMs);
    return () => clearTimeout(handle);
  }, [type, searchQuery, clampedDebounceMs]);

  useEffect(() => {
    if (type !== 'search_bar') return;
    if (debouncedQuery !== lastSyncedSearchRef.current) {
      lastSyncedSearchRef.current = debouncedQuery;
      onFieldChangeRef.current(searchTargetVar, debouncedQuery);
    }
  }, [type, debouncedQuery, searchTargetVar]);

  useEffect(() => {
    setSecondsLeft(boundedMinutes * 60);
    setTimerRunning(false);
    timerCompletionFiredRef.current = false;
  }, [boundedMinutes, node.nodeId, resetToken]);

  useEffect(() => {
    if (node.autoPause !== false) {
      setTimerRunning(false);
    }
  }, [activeRouteId, node.autoPause]);

  useEffect(() => {
    if (!timerRunning || node.autoPause === false) return;
    const handleVis = () => {
      if (document.visibilityState === 'hidden') {
        setTimerRunning(false);
      }
    };
    document.addEventListener('visibilitychange', handleVis);
    return () => document.removeEventListener('visibilitychange', handleVis);
  }, [timerRunning, node.autoPause]);

  useEffect(() => {
    if (!timerRunning) return;
    timerCompletionFiredRef.current = false;
    const id = setInterval(() => {
      setSecondsLeft((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => clearInterval(id);
  }, [timerRunning]);

  useEffect(() => {
    if (type !== 'timer_countdown') return;
    if (timerRunning && secondsLeft === 0 && !timerCompletionFiredRef.current) {
      timerCompletionFiredRef.current = true;
      setTimerRunning(false);
      onExecuteRef.current({
        ...formValuesRef.current,
        completed: 'true',
        ...(node.soundHook ? { soundHook: node.soundHook } : {}),
      });
    }
  }, [type, timerRunning, secondsLeft, node.soundHook]);

  const effectiveIncludeArchived = node.excludeArchived ? false : includeArchived;
  const searchResults = useMemo(() => {
    if (type !== 'search_bar') return [];
    return PluginTier2SearchEngine.searchRecords(allCollections, {
      queryText: debouncedQuery,
      collectionId: node.recordCollection || null,
      paraFilter: searchPara || null,
      favoritesOnly,
      draftsOnly,
      includeArchived: effectiveIncludeArchived,
      limit: compact ? 5 : 40,
    });
  }, [
    type,
    allCollections,
    debouncedQuery,
    node.recordCollection,
    searchPara,
    favoritesOnly,
    draftsOnly,
    effectiveIncludeArchived,
    compact,
  ]);

  const distillInputText =
    formValues['source_text'] ?? formValues['body'] ?? formValues['note'] ?? '';
  const distillPreview = useMemo(() => {
    if (type !== 'distill_note' || !distillInputText.trim()) return null;
    return DeterministicRuleDistiller.distill(distillInputText);
  }, [type, distillInputText]);
  const renderedDistillOutput = distillPreview?.structuredMarkdown || distillOutput;

  const deleteTargetRecord =
    records.find((r) => r.id === selectedRecordId) || records[0] || null;

  return (
    <div
      className={`p-3 rounded-xl border flex flex-col gap-2 ${themeCardClass(node.themeToken)}`}
    >
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0 flex-1">
          <div className="text-xs sm:text-sm font-medium text-[var(--text)]">{resolvedTitle}</div>
          {resolvedBody && (
            <p className="text-xs text-[var(--text-2)] mt-0.5 leading-snug whitespace-pre-line">
              {resolvedBody}
            </p>
          )}
        </div>
        {type === 'card' && (
          <Info className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
        {type === 'record_list' && (
          <List className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
        {type === 'search_bar' && (
          <Search className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
        {type === 'timer_countdown' && (
          <Clock className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
        {type === 'distill_note' && (
          <Sparkles className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
        {type === 'wikilink_index' && (
          <Link2 className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />
        )}
      </div>

      {/* Form & State Write Fields */}
      {(type === 'form' || type === 'state_write') &&
        Array.isArray(node.fields) &&
        node.fields.length > 0 && (
          <div className="flex flex-col gap-2.5 pt-1">
            {node.fields.map((field) => {
              const val = formValues[field.targetVariable] ?? '';
              if (field.valueType === 'boolean') {
                const checked = val === 'true';
                return (
                  <label
                    key={field.fieldId}
                    className="min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] cursor-pointer"
                  >
                    <span className="text-xs text-[var(--text)]">{field.label}</span>
                    <input
                      type="checkbox"
                      checked={checked}
                      aria-label={field.label}
                      onChange={(e) =>
                        onFieldChange(field.targetVariable, e.target.checked ? 'true' : 'false')
                      }
                      className="w-4 h-4 accent-[var(--primary)]"
                    />
                  </label>
                );
              }
              if (field.valueType === 'enum' && Array.isArray(field.enumOptions) && field.enumOptions.length > 0) {
                return (
                  <div key={field.fieldId} className="flex flex-col gap-1.5">
                    <span className="text-[11px] font-medium text-[var(--text-2)]">
                      {field.label}
                      {field.required ? ' *' : ''}
                    </span>
                    <div
                      role="radiogroup"
                      aria-label={field.label}
                      className="flex flex-wrap gap-1.5"
                    >
                      {field.enumOptions.map((opt) => {
                        const selected = val === opt;
                        return (
                          <button
                            key={opt}
                            type="button"
                            role="radio"
                            aria-checked={selected}
                            onClick={() => onFieldChange(field.targetVariable, opt)}
                            className={`min-h-[44px] px-3.5 py-2 rounded-lg text-xs font-medium border transition-colors ${
                              selected
                                ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                                : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            {opt}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                );
              }
              const useTextarea = (field.maxLength ?? 0) > 300;
              return (
                <label key={field.fieldId} className="flex flex-col gap-1 text-left">
                  <span className="text-[11px] font-medium text-[var(--text-2)]">
                    {field.label}
                    {field.required ? ' *' : ''}
                    {field.maxLength ? (
                      <span className="ml-1.5 text-[10px] tabular-nums">
                        ({Array.from(val).length}/{field.maxLength})
                      </span>
                    ) : null}
                  </span>
                  {useTextarea ? (
                    <textarea
                      rows={3}
                      value={val}
                      placeholder={field.placeholder || ''}
                      aria-label={field.label}
                      onChange={(e) => onFieldChange(field.targetVariable, e.target.value)}
                      className="w-full px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
                    />
                  ) : (
                    <input
                      type={
                        field.valueType === 'number' || field.valueType === 'duration_minutes'
                          ? 'number'
                          : 'text'
                      }
                      value={val}
                      placeholder={field.placeholder || ''}
                      aria-label={field.label}
                      onChange={(e) => onFieldChange(field.targetVariable, e.target.value)}
                      className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums focus:outline-hidden focus:border-[var(--primary)]"
                    />
                  )}
                </label>
              );
            })}
          </div>
        )}

      {/* Record List */}
      {type === 'record_list' && (
        <div className="flex flex-col gap-1.5 pt-1">
          {records.length === 0 ? (
            <div className="text-[11px] text-[var(--text-2)] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-dashed border-[var(--line)]">
              {node.emptyStateMessage || 'No saved plugin entries yet.'}
            </div>
          ) : (
            (compact ? records.slice(0, 3) : records).map((rec) => {
              const isSelected = rec.id === selectedRecordId;
              return (
                <button
                  key={rec.id}
                  type="button"
                  onClick={() => onSelectRecord(rec.id)}
                  className={`min-h-[44px] w-full text-left px-3 py-2 rounded-lg border transition-colors flex flex-col gap-0.5 ${
                    isSelected
                      ? 'bg-[var(--surface-raised)] border-[var(--primary)]'
                      : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="text-xs font-medium text-[var(--text)] break-words">
                    {rec.summary}
                  </div>
                  <div className="text-[10px] font-mono text-[var(--text-2)] tabular-nums flex flex-wrap gap-2">
                    <span>{new Date(rec.createdAt).toLocaleString()}</span>
                    {rec.isDraft && <span>DRAFT</span>}
                    {rec.tags && rec.tags.length > 0 && <span>#{rec.tags.join(' #')}</span>}
                  </div>
                </button>
              );
            })
          )}
        </div>
      )}

      {/* Confirmed Delete Action */}
      {type === 'delete_record' && (
        <div className="pt-1 space-y-2">
          {records.length === 0 ? (
            <div className="text-[11px] text-[var(--text-2)]">
              No saved entries in &ldquo;{node.recordCollection || 'records'}&rdquo; to delete.
            </div>
          ) : (
            <>
              <label className="flex flex-col gap-1">
                <span className="text-[11px] text-[var(--text-2)]">Selected Record</span>
                <select
                  aria-label="Record to delete"
                  value={deleteTargetRecord?.id || ''}
                  onChange={(e) => {
                    onSelectRecord(e.target.value);
                    setConfirmingDeleteId(null);
                  }}
                  className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  {records.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.summary}
                    </option>
                  ))}
                </select>
              </label>

              {confirmingDeleteId === deleteTargetRecord?.id ? (
                <div className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)]/50 space-y-2">
                  <div className="text-xs text-[var(--danger)] flex items-start gap-1.5">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
                    <span>
                      {node.confirmationPrompt ||
                        'Delete this record from plugin storage? This cannot be undone.'}
                    </span>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        if (deleteTargetRecord) {
                          onExecute(formValues, {
                            targetRecordId: deleteTargetRecord.id,
                            confirmed: true,
                          });
                        }
                        setConfirmingDeleteId(null);
                      }}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--danger)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                    >
                      <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Confirm Delete</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setConfirmingDeleteId(null);
                        onExecute(formValues, {
                          targetRecordId: deleteTargetRecord?.id,
                          confirmed: false,
                          cancelled: true,
                        });
                      }}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                    >
                      Cancel
                    </button>
                  </div>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    if (!deleteTargetRecord) return;
                    if (node.requiresConfirmation === false) {
                      onExecute(formValues, {
                        targetRecordId: deleteTargetRecord.id,
                        confirmed: true,
                      });
                    } else {
                      setConfirmingDeleteId(deleteTargetRecord.id);
                    }
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--danger)]/50 text-xs font-medium text-[var(--danger)] inline-flex items-center gap-1.5"
                >
                  <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>{node.actionLabel || 'Delete Record'}</span>
                </button>
              )}
            </>
          )}
        </div>
      )}

      {/* Offline Search Bar */}
      {type === 'search_bar' && (
        <div className="pt-1 space-y-2">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            <input
              type="search"
              aria-label="Offline plugin search"
              placeholder="Search titles, text, tags..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
            />
            <select
              aria-label="Filter by PARA category"
              value={searchPara}
              onChange={(e) => setSearchPara(e.target.value)}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
            >
              <option value="">All PARA Categories</option>
              <option value="Project">Project</option>
              <option value="Area">Area</option>
              <option value="Resource">Resource</option>
              <option value="Archive">Archive</option>
            </select>
          </div>
          <div className="flex flex-wrap gap-3 text-xs text-[var(--text-2)]">
            <label className="min-h-[44px] inline-flex items-center gap-1.5 cursor-pointer">
              <input
                type="checkbox"
                checked={favoritesOnly}
                onChange={(e) => setFavoritesOnly(e.target.checked)}
                className="w-4 h-4 accent-[var(--primary)]"
              />
              <span>Favorites</span>
            </label>
            <label className="min-h-[44px] inline-flex items-center gap-1.5 cursor-pointer">
              <input
                type="checkbox"
                checked={draftsOnly}
                onChange={(e) => setDraftsOnly(e.target.checked)}
                className="w-4 h-4 accent-[var(--primary)]"
              />
              <span>Drafts</span>
            </label>
            {!node.excludeArchived && (
              <label className="min-h-[44px] inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={includeArchived}
                  onChange={(e) => setIncludeArchived(e.target.checked)}
                  className="w-4 h-4 accent-[var(--primary)]"
                />
                <span>Include Archived</span>
              </label>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <div className="text-[11px] font-mono text-[var(--ember-text)] tabular-nums">
              {searchResults.length} matching entry(ies)
            </div>
            {searchResults.length === 0 ? (
              <div className="text-[11px] text-[var(--text-2)] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-dashed border-[var(--line)]">
                No matching local records.
              </div>
            ) : (
              searchResults.map((res) => (
                <div
                  key={`${res.collectionId}_${res.record.id}`}
                  className="px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs"
                >
                  <div className="font-medium text-[var(--text)]">{res.record.summary}</div>
                  <div className="text-[11px] text-[var(--text-2)] mt-0.5">
                    {res.collectionId} · {res.matchSnippet}
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* Bounded UI Countdown Timer */}
      {type === 'timer_countdown' && (
        <div className="pt-1 flex flex-wrap items-center justify-between gap-2">
          <div className="text-lg font-mono font-semibold text-[var(--text)] tabular-nums">
            {String(Math.floor(secondsLeft / 60)).padStart(2, '0')}:
            {String(secondsLeft % 60).padStart(2, '0')}
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => {
                if (timerRunning) {
                  setTimerRunning(false);
                } else {
                  if (secondsLeft <= 0) {
                    setSecondsLeft(boundedMinutes * 60);
                  }
                  timerCompletionFiredRef.current = false;
                  setTimerRunning(true);
                }
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
            >
              {timerRunning ? 'Pause' : secondsLeft === 0 ? 'Restart' : 'Start Timer'}
            </button>
            <button
              type="button"
              onClick={() => {
                setTimerRunning(false);
                timerCompletionFiredRef.current = false;
                setSecondsLeft(boundedMinutes * 60);
              }}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Reset ({boundedMinutes}m)
            </button>
          </div>
        </div>
      )}

      {/* Deterministic 9-Step Rule Distiller */}
      {type === 'distill_note' && (
        <div className="pt-1 space-y-2">
          <div className="px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] font-medium text-[var(--ember-text)]">
            {NON_AI_NOTICE}
          </div>
          <label className="flex flex-col gap-1">
            <span className="text-[11px] text-[var(--text-2)]">Source text to distill</span>
            <textarea
              rows={3}
              aria-label="Source text to distill"
              placeholder="# Heading&#10;- Bullet point&#10;Action: One small step&#10;Open question?"
              value={distillInputText}
              onChange={(e) => onFieldChange('source_text', e.target.value)}
              className="px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
            />
          </label>
          {renderedDistillOutput && (
            <pre className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] font-mono text-[var(--text)] whitespace-pre-wrap overflow-x-auto">
              {renderedDistillOutput}
            </pre>
          )}
          <button
            type="button"
            onClick={() => onExecute({ ...formValues, source_text: distillInputText })}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
          >
            <Sparkles className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{node.actionLabel || 'Run 9-Step Rule Distillation'}</span>
          </button>
        </div>
      )}

      {/* [[WikiLink]] Backlinks & Dangling Target Creator */}
      {type === 'wikilink_index' && (
        <div className="pt-1 space-y-2">
          {!wikiLinkIndex ? (
            <div className="text-[11px] text-[var(--text-2)]">
              No WikiLink index available yet.
            </div>
          ) : (
            <>
              <div className="text-[11px] text-[var(--text-2)] tabular-nums">
                Indexed notes: {wikiLinkIndex.totalNotes} · Dangling links:{' '}
                {wikiLinkIndex.danglingLinks.length}
                {node.includeBacklinks !== false
                  ? ` · Backlinked targets: ${Object.keys(wikiLinkIndex.backlinksByRecordId).length}`
                  : ''}
              </div>
              {node.allowDanglingCreation !== false && wikiLinkIndex.danglingLinks.length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {wikiLinkIndex.danglingLinks.map((dl) => (
                    <button
                      key={dl.normalizedKey}
                      type="button"
                      onClick={() =>
                        onExecute({
                          ...formValues,
                          create_title: dl.targetTitle,
                          para_category: 'Resource',
                        })
                      }
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--ember)]/40 text-xs font-medium text-[var(--ember-text)]"
                    >
                      Create Note: [[{dl.targetTitle}]] ({dl.referencedByIds.length})
                    </button>
                  ))}
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* Standard Action Buttons (Form, State Write, Variable Set, Navigate Route, Confirmation) */}
      {(type === 'form' ||
        type === 'state_write' ||
        type === 'variable_set' ||
        type === 'navigate_route' ||
        type === 'confirmation') && (
        <div className="flex items-center gap-2 pt-1 flex-wrap">
          <button
            type="button"
            onClick={() =>
              onExecute(formValues, {
                confirmed: type === 'confirmation' ? true : undefined,
              })
            }
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 hover:opacity-95 transition-opacity"
          >
            {type === 'navigate_route' ? (
              <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
            ) : (
              <Check className="w-3.5 h-3.5 stroke-[1.75]" />
            )}
            <span>{node.actionLabel || 'Run Action'}</span>
          </button>

          {type === 'confirmation' && (
            <button
              type="button"
              onClick={() => onExecute(formValues, { confirmed: false, cancelled: true })}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1"
            >
              <X className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Cancel</span>
            </button>
          )}
        </div>
      )}

      {node.hostCommand && onStageHostCommand && (
        <div className="pt-1">
          <button
            type="button"
            onClick={() => onStageHostCommand(node.hostCommand!)}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--ember)]/45 text-xs font-medium text-[var(--ember-text)] inline-flex items-center gap-1.5 hover:border-[var(--ember)] transition-colors"
          >
            <Sparkles className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{node.hostCommand.label || node.hostCommand.title}</span>
          </button>
        </div>
      )}

      {children}
    </div>
  );
};
