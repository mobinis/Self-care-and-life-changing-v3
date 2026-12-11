import React, { useEffect, useMemo, useState } from 'react';
import { Check, Sparkles, X } from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { renderPluginDocument } from '../../plugins/pluginInterpreter';
import {
  getSharedHostCommandBroker,
  getSharedPluginStore,
  runAndCommitPluginAction,
} from '../../plugins/pluginHostBridge';
import {
  createHostCompatibilityProfile,
  type HostCommandProposal,
  type PluginHostCommandTrigger,
} from '../../plugins/pluginSchema';
import { soundManager } from '../../utils/soundHaptics';
import { PluginDeclarativeRenderer, type PluginActionOptions } from './PluginDeclarativeRenderer';

export const PluginRunnerView: React.FC = () => {
  const {
    setActiveTab,
    showToast,
    activePluginId,
    pluginRevision,
    notifyPluginsChanged,
    openQuickAdd,
  } = useApp();

  const store = useMemo(() => getSharedPluginStore(), []);
  const broker = useMemo(() => getSharedHostCommandBroker(), []);
  const hostProfile = useMemo(() => createHostCompatibilityProfile(), []);
  const registry = useMemo(() => store.loadRegistrySafe(), [store, pluginRevision]);

  const [pendingProposals, setPendingProposals] = useState<HostCommandProposal[]>(() =>
    broker.listPendingProposals()
  );

  const selectedId =
    activePluginId || registry.plugins.find((p) => p.lifecycleState === 'enabled')?.pluginId;
  const record = registry.plugins.find((p) => p.pluginId === selectedId);
  const loaded =
    record && record.lifecycleState === 'enabled'
      ? store.loadActivePackage(record.pluginId, hostProfile)
      : null;

  useEffect(() => {
    setPendingProposals(broker.listPendingProposals());
  }, [broker, pluginRevision, record?.pluginId]);

  const scopedProposals = useMemo(
    () => (record ? pendingProposals.filter((p) => p.pluginId === record.pluginId) : []),
    [pendingProposals, record]
  );

  const refreshProposals = () => {
    setPendingProposals(broker.listPendingProposals());
    notifyPluginsChanged();
  };

  const handleExecutePluginAction = (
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
      targetRecordId: options?.targetRecordId,
      confirmed: options?.confirmed,
      cancelled: options?.cancelled,
      hostProfile,
    });
    const targetNode = loaded?.ok
      ? loaded.bundle.document.nodes.find((n) => n.nodeId === nodeId)
      : undefined;
    notifyPluginsChanged();
    if (targetNode?.type === 'timer_countdown') {
      if (res.ok) {
        soundManager.playPluginTimerCue(inputs.soundHook);
      }
    } else {
      soundManager.playChime(res.ok ? 'success' : 'click');
    }
    showToast(res.reason);
  };

  const handleStageHostCommand = (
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

  if (!record || !loaded || !loaded.ok) {
    return (
      <div className="space-y-4 pb-12">
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
          <h2 className="text-base font-semibold text-[var(--text)]">Plugin Runner</h2>
          <p className="text-xs text-[var(--text-2)]">
            {record
              ? `${record.displayName} is ${record.lifecycleState}. Enable it in Plugin Studio to run declaratively.`
              : 'Select or enable an installed add-on from Plugin Studio.'}
          </p>
          <button
            type="button"
            onClick={() => setActiveTab('plugins')}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
          >
            Back to Plugin Studio
          </button>
        </div>
      </div>
    );
  }

  const inst = store.loadInstanceState(record.pluginId, record.installationId);
  const renderResult = renderPluginDocument(
    loaded.bundle.manifest,
    loaded.bundle.document,
    inst,
    new Set(record.approvedCapabilities),
    hostProfile
  );

  return (
    <div className="space-y-4 pb-28">
      <section className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="flex items-start justify-between gap-3 flex-wrap">
          <div className="min-w-0 flex-1">
            <div className="text-[11px] font-mono uppercase tracking-wider text-[var(--ember-text)] tabular-nums">
              {record.pluginId} · v{record.activeVersion} · Tier {record.tier ?? 1}
            </div>
            <h2 className="text-base font-semibold text-[var(--text)] mt-0.5">
              {record.displayName}
            </h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5">{record.description}</p>
          </div>
          <button
            type="button"
            onClick={() => setActiveTab('plugins')}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
          >
            Manage Plugins
          </button>
        </div>

        {scopedProposals.map((prop) => (
          <div
            key={prop.proposalId}
            role="region"
            aria-label={`Confirm suggestion: ${prop.title}`}
            className="p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/35 space-y-2"
          >
            <div className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
              <span>Confirm Add-On Suggestion: {prop.title}</span>
            </div>
            <p className="text-[11px] text-[var(--text-2)]">{prop.summary}</p>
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

        <PluginDeclarativeRenderer
          pluginId={record.pluginId}
          renderResult={renderResult}
          onExecuteAction={(nodeId, inputs, opts) =>
            handleExecutePluginAction(record.pluginId, nodeId, inputs, opts)
          }
          onStageHostCommand={(cmd) =>
            handleStageHostCommand(record.pluginId, record.approvedCapabilities, cmd)
          }
        />
      </section>
    </div>
  );
};
