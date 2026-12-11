import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowRight,
  Check,
  Puzzle,
  Search,
  Shield,
  Sparkles,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import {
  PLUGIN_SLOT_BUDGETS,
  type HostCommandProposal,
  type PluginHostCommandTrigger,
  type PluginSlotId,
} from '../../plugins/pluginSchema';
import {
  buildRedactedTimeBlockSummaryProjection,
  buildRedactedTodaySummaryProjection,
  getSlotContributions,
  queryFederatedPluginSearch,
} from '../../plugins/pluginHostContributions';
import {
  getSharedHostCommandBroker,
  getSharedPluginStore,
  runAndCommitPluginAction,
} from '../../plugins/pluginHostBridge';
import { DateUtils } from '../../utils/dateUtils';
import { soundManager } from '../../utils/soundHaptics';
import { PluginDeclarativeRenderer, type PluginActionOptions } from './PluginDeclarativeRenderer';

interface ErrorBoundaryProps {
  pluginId: string;
  displayName: string;
  onIsolateFailure: (pluginId: string, msg: string) => void;
  children: React.ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
  message: string;
}

class PluginSlotErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  constructor(props: ErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return {
      hasError: true,
      message: error instanceof Error ? error.message : 'Unexpected plugin render error',
    };
  }

  componentDidCatch(error: Error): void {
    this.props.onIsolateFailure(
      this.props.pluginId,
      error instanceof Error ? error.message : 'Unexpected render exception'
    );
  }

  render(): React.ReactNode {
    if (this.state.hasError) {
      return (
        <div
          role="alert"
          className="p-3.5 rounded-xl bg-[var(--danger-soft)] border border-[var(--danger)]/35 space-y-2"
        >
          <div className="flex items-center gap-2 text-xs font-semibold text-[var(--danger)]">
            <AlertTriangle className="w-4 h-4 stroke-[1.75] shrink-0" />
            <span>Isolated fallback: {this.props.displayName}</span>
          </div>
          <p className="text-[11px] text-[var(--text)] leading-relaxed">
            This add-on encountered a local error ({this.state.message}). Your Cairn host screen
            and alarms remain unaffected.
          </p>
        </div>
      );
    }
    return this.props.children;
  }
}

interface IsolatedPluginSlotSectionProps {
  slotId: Exclude<PluginSlotId, 'approved.plugin.detail'>;
  heading?: string;
  compact?: boolean;
}

export const IsolatedPluginSlotSection: React.FC<IsolatedPluginSlotSectionProps> = ({
  slotId,
  heading,
  compact = false,
}) => {
  const {
    state,
    pluginRevision,
    notifyPluginsChanged,
    setActivePluginId,
    setActiveTab,
    showToast,
    openQuickAdd,
  } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const broker = useMemo(() => getSharedHostCommandBroker(), []);
  const todayStr = DateUtils.todayStr();
  const nowMins = useMemo(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  }, [pluginRevision]);

  const todayProj = useMemo(
    () => buildRedactedTodaySummaryProjection(state, todayStr, nowMins),
    [state, todayStr, nowMins]
  );
  const timeBlockProj = useMemo(
    () => buildRedactedTimeBlockSummaryProjection(state.timeBlocks, todayStr, nowMins),
    [state.timeBlocks, todayStr, nowMins]
  );

  const contributions = useMemo(
    () =>
      getSlotContributions({
        store,
        slotId,
        todayProj,
        timeBlockProj,
      }),
    [store, slotId, todayProj, timeBlockProj, pluginRevision]
  );

  const [pendingProposals, setPendingProposals] = useState<HostCommandProposal[]>(() =>
    broker.listPendingProposals()
  );

  useEffect(() => {
    setPendingProposals(broker.listPendingProposals());
  }, [broker, pluginRevision, contributions.length]);

  const slotPluginIds = useMemo(
    () => new Set(contributions.map((c) => c.record.pluginId)),
    [contributions]
  );

  const scopedProposals = useMemo(
    () => pendingProposals.filter((prop) => slotPluginIds.has(prop.pluginId)),
    [pendingProposals, slotPluginIds]
  );

  const budget = PLUGIN_SLOT_BUDGETS[slotId];

  if (contributions.length === 0 && scopedProposals.length === 0) {
    return null;
  }

  const refreshProposals = () => {
    setPendingProposals(broker.listPendingProposals());
    notifyPluginsChanged();
  };

  const handleAction = (
    pluginId: string,
    nodeId: string,
    inputs: Record<string, string>,
    options?: PluginActionOptions
  ) => {
    const res = runAndCommitPluginAction({
      store,
      pluginId,
      nodeId,
      formInputs: inputs,
      targetRecordId: options?.targetRecordId ?? null,
      confirmed: options?.confirmed ?? false,
      cancelled: options?.cancelled ?? false,
    });
    notifyPluginsChanged();
    if (res.ok) {
      soundManager.playChime('success');
    } else if (res.status === 'rejected') {
      store.recordExecutionFailure(pluginId, res.reason);
      notifyPluginsChanged();
    }
    showToast(res.reason);
  };

  const handleStageSuggestion = (pluginId: string, displayName: string, caps: string[]) => {
    const res = broker.stageCommandProposal({
      pluginId,
      approvedCapabilities: caps,
      commandType: 'queue_suggestion',
      title: `Focus Check from ${displayName}`,
      summary: 'Open Quick Add to review an uncommitted 25m focus block or reflection note.',
      suggestionKind: 'focus_block_draft',
      suggestionDurationMin: 25,
    });
    refreshProposals();
    showToast(res.message);
  };

  const handleStageNavigate = (
    pluginId: string,
    displayName: string,
    caps: string[],
    targetRoute: HostCommandProposal['targetRoute']
  ) => {
    const res = broker.stageCommandProposal({
      pluginId,
      approvedCapabilities: caps,
      commandType: 'open_host_route',
      title: `Open ${targetRoute} from ${displayName}`,
      summary: `Navigate safely to host tab '${targetRoute}'.`,
      targetRoute,
    });
    refreshProposals();
    showToast(res.message);
  };

  const handleStageNodeHostCommand = (
    pluginId: string,
    caps: string[],
    cmd: PluginHostCommandTrigger
  ) => {
    const res = broker.stageCommandProposal({
      pluginId,
      approvedCapabilities: caps,
      commandType: cmd.commandType,
      title: cmd.title,
      summary: cmd.summary,
      targetRoute: cmd.targetRoute,
      suggestionKind: cmd.suggestionKind,
      suggestionDurationMin: cmd.suggestionDurationMin,
    });
    refreshProposals();
    showToast(res.message);
  };

  const handleResolveProposal = (proposal: HostCommandProposal, confirmed: boolean) => {
    const outcome = broker.confirmProposal(proposal.proposalId, confirmed);
    refreshProposals();
    if (outcome.ok && outcome.proposal) {
      soundManager.playChime('success');
      if (outcome.proposal.commandType === 'open_host_route' && outcome.proposal.targetRoute) {
        setActiveTab(outcome.proposal.targetRoute);
      } else if (outcome.proposal.commandType === 'queue_suggestion') {
        openQuickAdd('timeblock');
      }
    }
    showToast(outcome.message);
  };

  return (
    <section
      aria-label={heading || budget.title}
      data-slot-id={slotId}
      className={`${compact ? 'p-3' : 'p-4'} rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3`}
    >
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-2 min-w-0">
          <Puzzle className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
          <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)] truncate">
            {heading || budget.title}
          </h3>
          <span className="text-[11px] font-mono text-[var(--text-2)] tabular-nums">
            ({contributions.length}/{budget.maxActivePlugins})
          </span>
        </div>
        <span className="text-[10px] font-mono text-[var(--text-2)] inline-flex items-center gap-1">
          <Shield className="w-3 h-3 stroke-[1.75]" />
          <span>Redacted Slot · Isolated</span>
        </span>
      </div>

      {/* Host Command Broker Pending Confirmation Cards (Slot-Scoped) */}
      {scopedProposals.map((prop) => (
        <div
          key={prop.proposalId}
          role="region"
          aria-label={`Confirm suggestion: ${prop.title}`}
          className="p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/35 space-y-2"
        >
          <div className="flex items-start justify-between gap-2">
            <div className="min-w-0">
              <div className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5">
                <Sparkles className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                <span>Confirm Add-On Suggestion: {prop.title}</span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] mt-0.5">{prop.summary}</p>
            </div>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => handleResolveProposal(prop, true)}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
            >
              <Check className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Approve &amp; Continue</span>
            </button>
            <button
              type="button"
              onClick={() => handleResolveProposal(prop, false)}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1.5"
            >
              <X className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Decline</span>
            </button>
          </div>
        </div>
      ))}

      <div className="space-y-2.5">
        {contributions.map((item) => {
          const canSuggest = item.record.approvedCapabilities.includes(
            'plugin.command.queueSuggestion'
          );
          const canNavHost = item.record.approvedCapabilities.includes(
            'plugin.command.openHostRoute'
          );

          return (
            <PluginSlotErrorBoundary
              key={`${slotId}_${item.record.pluginId}`}
              pluginId={item.record.pluginId}
              displayName={item.record.displayName}
              onIsolateFailure={(pid, msg) => {
                store.recordExecutionFailure(pid, msg);
                notifyPluginsChanged();
              }}
            >
              <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2.5">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div className="min-w-0">
                    <div className="text-xs font-semibold text-[var(--text)] truncate">
                      {item.record.displayName}
                    </div>
                    <div className="text-[11px] font-mono text-[var(--text-2)]">
                      {item.record.pluginId} · v{item.record.activeVersion}
                    </div>
                  </div>
                  <div className="flex flex-wrap items-center gap-1.5">
                    {canSuggest && (
                      <button
                        type="button"
                        onClick={() =>
                          handleStageSuggestion(
                            item.record.pluginId,
                            item.record.displayName,
                            item.record.approvedCapabilities
                          )
                        }
                        className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                      >
                        Queue Draft
                      </button>
                    )}
                    {canNavHost && (
                      <button
                        type="button"
                        onClick={() =>
                          handleStageNavigate(
                            item.record.pluginId,
                            item.record.displayName,
                            item.record.approvedCapabilities,
                            slotId === 'time_block.companion' ? 'timeblocking' : 'growth'
                          )
                        }
                        className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-1"
                      >
                        <span>Go to Host</span>
                        <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => {
                        setActivePluginId(item.record.pluginId);
                        setActiveTab('plugin_detail');
                      }}
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
                    >
                      Open
                    </button>
                  </div>
                </div>

                {item.errorNotice && (
                  <div className="p-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[11px] text-[var(--text)] flex items-center justify-between gap-2">
                    <span>{item.errorNotice}</span>
                    <button
                      type="button"
                      onClick={() => {
                        store.setPluginEnabled(item.record.pluginId, false);
                        notifyPluginsChanged();
                      }}
                      className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] font-medium text-[var(--danger)] shrink-0"
                    >
                      Disable
                    </button>
                  </div>
                )}

                {item.renderResult.ok && (
                  <PluginDeclarativeRenderer
                    pluginId={item.record.pluginId}
                    renderResult={item.renderResult}
                    onExecuteAction={(nodeId, inputs, opts) =>
                      handleAction(item.record.pluginId, nodeId, inputs, opts)
                    }
                    onStageHostCommand={(cmd) =>
                      handleStageNodeHostCommand(
                        item.record.pluginId,
                        item.record.approvedCapabilities,
                        cmd
                      )
                    }
                  />
                )}
              </div>
            </PluginSlotErrorBoundary>
          );
        })}
      </div>
    </section>
  );
};

export const FederatedPluginSearchBar: React.FC = () => {
  const { pluginRevision, setActivePluginId, setActiveTab } = useApp();
  const store = useMemo(() => getSharedPluginStore(), []);
  const [query, setQuery] = useState('');

  const searchContributions = useMemo(
    () => getSlotContributions({ store, slotId: 'search.provider' }),
    [store, pluginRevision]
  );

  const hits = useMemo(
    () => (query.trim() ? queryFederatedPluginSearch(store, query, 8) : []),
    [store, query, pluginRevision]
  );

  if (searchContributions.length === 0) return null;

  return (
    <section
      aria-label="Add-On Local Search Provider"
      className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5"
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
          <Search className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
          <span>Federated Add-On Search ({searchContributions.length} active)</span>
        </div>
      </div>

      <input
        type="search"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        placeholder="Search private add-on notes & check-ins offline..."
        aria-label="Search add-on notes offline"
        className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--primary)]"
      />

      {query.trim() && hits.length === 0 && (
        <p className="text-xs text-[var(--text-2)]">No matching add-on records found locally.</p>
      )}

      {hits.length > 0 && (
        <div className="space-y-1.5">
          {hits.map((hit) => (
            <button
              key={`${hit.pluginId}_${hit.recordId}`}
              type="button"
              onClick={() => {
                setActivePluginId(hit.pluginId);
                setActiveTab('plugin_detail');
              }}
              className="w-full min-h-[44px] p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-left flex items-center justify-between gap-2 hover:border-[var(--line-strong)]"
            >
              <div className="min-w-0">
                <div className="text-xs font-medium text-[var(--text)] truncate">{hit.summary}</div>
                <div className="text-[11px] text-[var(--text-2)] truncate">
                  {hit.pluginName} · {hit.snippet}
                </div>
              </div>
              <ArrowRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
            </button>
          ))}
        </div>
      )}
    </section>
  );
};
