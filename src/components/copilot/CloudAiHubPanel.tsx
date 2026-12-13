import React, { useState, useEffect, useRef } from 'react';
import {
  Cloud,
  RefreshCw,
  ShieldCheck,
  ChevronDown,
  ChevronUp,
  Send,
  X,
  RotateCcw,
  Check,
  Clock,
  Target,
  Puzzle,
  FileEdit,
  EyeOff,
  UserCheck,
  LogOut,
  KeyRound,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { soundManager } from '../../utils/soundHaptics';
import { getSharedPluginStore } from '../../plugins/pluginHostBridge';
import {
  ALWAYS_EXCLUDED_CONTEXT_ITEMS,
  PLATFORM_QUICK_TEMPLATES,
  applyGoalAdjustmentProposal,
  approveAndInstallPluginDraft,
  buildAdvancedReminderFromProposal,
  buildCustomPlatformSpec,
  buildPreflightContextDiff,
  createDefaultCloudAiSession,
  createProposalFromToolCall,
  getPlatformAuthGuidance,
  loadCloudAiSession,
  mergeCatalogWithCustomRegistry,
  saveCloudAiSession,
  switchCloudChatTarget,
  undoLastGoalRoadmapChange,
  type AgentToolProposal,
  type CloudAdapterProtocol,
  type CloudAiHubSessionState,
  type CloudChatMessage,
  type CloudModelSpec,
  type CloudProviderId,
  type CloudProvidersCatalog,
  type CloudProviderSpec,
  type HarnessTraceSummary,
} from '../../utils/cloudAiHubEngine';
import {
  getCurrentAccountIdentity,
  signInWithGoogleAccountOnly,
  signOutGoogleAccount,
  subscribeAccountIdentity,
  type AccountIdentityState,
} from '../../services/accountAuthService';
import { loadJournalHubStore, upsertJournalEntryMetadata } from '../../utils/journalHubEngine';

interface CloudAiHubPanelProps {
  onSwitchToOfflineHelper: () => void;
  onNavigateTab?: (tab: string) => void;
}

const FALLBACK_CATALOG: CloudProvidersCatalog = {
  checkedAtUtc: '',
  serverProxyActive: true,
  supportsGoogleAccountIdentity: true,
  supportsLocalNoKeyEndpoints: true,
  supportsSelfHostedAccountBridge: true,
  supportsAddApiLater: true,
  providers: [
    {
      id: 'google_gemini',
      label: 'Google Gemini (Server Proxy)',
      apiKeyEnvVar: 'GEMINI_API_KEY',
      authModes: ['account_oauth_ready', 'server_env_key', 'self_hosted_bridge', 'add_api_later'],
      noApiKeyHint:
        'Google account login works without an API key. Add GEMINI_API_KEY later on server or register a local Account/OAuth bridge (http://127.0.0.1:8317/v1, NONE).',
      accountLabel: 'Checking server status...',
      configured: false,
      status: 'not_configured',
      statusDetail: 'Querying server /api/ai/providers...',
      models: [
        {
          id: 'gemini-4-hydrogen',
          providerId: 'google_gemini',
          label: 'Gemini 4 Hydrogen',
          supportsToolCalls: true,
          supportsStructuredOutput: true,
          contextWindow: 1000000,
          costHint: 'Standard metered server key',
          available: false,
        },
        {
          id: 'gemini-3.5-flash-lite',
          providerId: 'google_gemini',
          label: 'Gemini 3.5 Flash Lite',
          supportsToolCalls: true,
          supportsStructuredOutput: true,
          contextWindow: 1000000,
          costHint: 'Low-latency lightweight tier',
          available: false,
        },
      ],
    },
  ],
};

export const CloudAiHubPanel: React.FC<CloudAiHubPanelProps> = ({
  onSwitchToOfflineHelper,
}) => {
  const {
    state,
    setState,
    addAdvancedReminder,
    updateJournalEntryContent,
    setActiveTab,
    showToast,
  } = useApp();

  const [session, setSession] = useState<CloudAiHubSessionState>(() =>
    loadCloudAiSession()
  );
  const [catalog, setCatalog] = useState<CloudProvidersCatalog>(FALLBACK_CATALOG);
  const [loadingCatalog, setLoadingCatalog] = useState<boolean>(false);
  const [catalogError, setCatalogError] = useState<string | null>(null);
  const [contextExpanded, setContextExpanded] = useState<boolean>(false);
  const [customRedactInput, setCustomRedactInput] = useState<string>('');
  const [registryOpen, setRegistryOpen] = useState<boolean>(false);
  const [registryTab, setRegistryTab] = useState<'model' | 'platform'>('model');
  const [newModelId, setNewModelId] = useState<string>('');
  const [newModelLabel, setNewModelLabel] = useState<string>('');
  const [newModelCtx, setNewModelCtx] = useState<string>('128000');
  const [newModelNativeTools, setNewModelNativeTools] = useState<boolean>(true);
  const [newPlatLabel, setNewPlatLabel] = useState<string>('');
  const [newPlatProtocol, setNewPlatProtocol] = useState<CloudAdapterProtocol>('openai_compatible');
  const [newPlatBaseUrl, setNewPlatBaseUrl] = useState<string>('');
  const [newPlatEnvVar, setNewPlatEnvVar] = useState<string>('NONE');
  const [newPlatModelId, setNewPlatModelId] = useState<string>('');
  const [newPlatNativeTools, setNewPlatNativeTools] = useState<boolean>(true);
  const [registryError, setRegistryError] = useState<string | null>(null);
  const [pendingSwitchTarget, setPendingSwitchTarget] = useState<{
    providerId: CloudProviderId;
    modelId: string;
    label: string;
  } | null>(null);
  const [accountIdentity, setAccountIdentity] = useState<AccountIdentityState>(() =>
    getCurrentAccountIdentity()
  );
  const [authBusy, setAuthBusy] = useState<boolean>(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const abortControllerRef = useRef<AbortController | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const unsubscribe = subscribeAccountIdentity((nextIdentity) => {
      setAccountIdentity(nextIdentity);
    });
    return unsubscribe;
  }, []);

  useEffect(() => {
    saveCloudAiSession(session);
  }, [session]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [session.messages.length, session.proposals.length]);

  const fetchProvidersCatalog = async () => {
    setLoadingCatalog(true);
    setCatalogError(null);
    try {
      const resp = await fetch('/api/ai/providers', { cache: 'no-store' });
      if (!resp.ok) {
        throw new Error(`Provider catalog HTTP ${resp.status}`);
      }
      const data = (await resp.json()) as CloudProvidersCatalog;
      if (Array.isArray(data?.providers) && data.providers.length > 0) {
        setCatalog(data);
      }
    } catch (err) {
      setCatalogError(
        err instanceof Error
          ? `Server AI gateway unreachable (${err.message}). Local Command Helper remains available offline.`
          : 'Unable to check server AI provider status while offline.'
      );
    } finally {
      setLoadingCatalog(false);
    }
  };

  useEffect(() => {
    void fetchProvidersCatalog();
  }, []);

  const mergedCatalog = mergeCatalogWithCustomRegistry(
    catalog,
    session.customPlatforms || [],
    session.customModels || []
  );

  const currentProvider: CloudProviderSpec =
    mergedCatalog.providers.find((p) => p.id === session.selectedProviderId) ||
    mergedCatalog.providers[0];
  const currentModel: CloudModelSpec =
    currentProvider.models.find((m) => m.id === session.selectedModelId) ||
    currentProvider.models[0];
  const authGuidance = getPlatformAuthGuidance(currentProvider);

  const preflightBundle = buildPreflightContextDiff(state, session.contextPolicy);

  const handleGoogleAccountSignIn = async () => {
    setAuthBusy(true);
    setAuthError(null);
    soundManager.playChime('click');
    try {
      const next = await signInWithGoogleAccountOnly();
      setAccountIdentity(next);
      showToast(
        next.email
          ? `Signed in with Google (${next.email}). No API key required.`
          : 'Signed in with Google account.'
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Google Sign-In did not complete.';
      setAuthError(
        msg.includes('popup-closed')
          ? 'Sign-in window closed before finishing. You can retry anytime or continue without signing in.'
          : msg
      );
    } finally {
      setAuthBusy(false);
    }
  };

  const handleGoogleAccountSignOut = async () => {
    setAuthBusy(true);
    setAuthError(null);
    try {
      await signOutGoogleAccount();
      showToast('Signed out of Google account.');
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'Failed to sign out cleanly.');
    } finally {
      setAuthBusy(false);
    }
  };

  const openBridgePresetInRegistry = (templateId: string) => {
    const tpl =
      PLATFORM_QUICK_TEMPLATES.find((t) => t.id === templateId) ||
      PLATFORM_QUICK_TEMPLATES[0];
    setRegistryOpen(true);
    setRegistryTab('platform');
    setRegistryError(null);
    setNewPlatLabel(tpl.label);
    setNewPlatProtocol(tpl.protocol);
    setNewPlatBaseUrl(tpl.baseUrl);
    setNewPlatEnvVar(tpl.apiKeyEnvVar);
    setNewPlatModelId(tpl.defaultModelId);
    setNewPlatNativeTools(tpl.supportsToolCalls);
  };

  const executeSwitch = (
    nextProviderId: CloudProviderId,
    nextModelId: string,
    nextLabel: string,
    handling: 'cancel_and_switch' | 'finish_first'
  ) => {
    if (handling === 'cancel_and_switch' && abortControllerRef.current) {
      abortControllerRef.current.abort();
      abortControllerRef.current = null;
    }
    const res = switchCloudChatTarget(
      session,
      nextProviderId,
      nextModelId,
      nextLabel,
      { inFlightHandling: handling }
    );
    if (!res.switched && res.blockedReason) {
      setPendingSwitchTarget({
        providerId: nextProviderId,
        modelId: nextModelId,
        label: nextLabel,
      });
      return;
    }
    setPendingSwitchTarget(null);
    setSession(res.session);
    soundManager.playChime('click');
  };

  const handleProviderChange = (providerId: CloudProviderId) => {
    const prov = mergedCatalog.providers.find((p) => p.id === providerId);
    if (!prov || prov.models.length === 0) return;
    const firstModel = prov.models[0];
    executeSwitch(providerId, firstModel.id, firstModel.label, 'finish_first');
  };

  const handleModelChange = (modelId: string) => {
    const mod = currentProvider.models.find((m) => m.id === modelId);
    if (!mod) return;
    executeSwitch(currentProvider.id, mod.id, mod.label, 'finish_first');
  };

  const handleAddCustomModel = (e: React.FormEvent) => {
    e.preventDefault();
    const idClean = newModelId.trim();
    if (!idClean) {
      setRegistryError('Enter a valid model ID (e.g. qwen-max, deepseek-reasoner, or legacy model ID).');
      return;
    }
    const labelClean = newModelLabel.trim() || idClean;
    const ctx = Math.max(2048, Math.min(4_000_000, Number(newModelCtx) || 128000));
    setRegistryError(null);
    setSession((prev) => ({
      ...prev,
      customModels: [
        ...(prev.customModels || []).filter(
          (m) => !(m.providerId === currentProvider.id && m.id === idClean)
        ),
        {
          providerId: currentProvider.id,
          id: idClean,
          label: labelClean,
          supportsToolCalls: newModelNativeTools,
          supportsStructuredOutput: true,
          contextWindow: ctx,
        },
      ],
    }));
    executeSwitch(currentProvider.id, idClean, labelClean, 'finish_first');
    setNewModelId('');
    setNewModelLabel('');
    setRegistryOpen(false);
    showToast(`Added model ${idClean} to ${currentProvider.label}.`);
  };

  const handleAddCustomPlatform = (e: React.FormEvent) => {
    e.preventDefault();
    const built = buildCustomPlatformSpec({
      label: newPlatLabel,
      protocol: newPlatProtocol,
      baseUrl: newPlatBaseUrl,
      apiKeyEnvVar: newPlatEnvVar,
      defaultModelId: newPlatModelId,
      supportsToolCalls: newPlatNativeTools,
    });
    if (!built.ok) {
      setRegistryError(built.error);
      return;
    }
    setRegistryError(null);
    const plat = built.platform;
    setSession((prev) => ({
      ...prev,
      customPlatforms: [
        ...(prev.customPlatforms || []).filter((p) => p.id !== plat.id),
        plat,
      ],
    }));
    executeSwitch(plat.id, plat.defaultModelId, plat.defaultModelId, 'finish_first');
    setNewPlatLabel('');
    setNewPlatBaseUrl('');
    setNewPlatEnvVar('NONE');
    setNewPlatModelId('');
    setRegistryOpen(false);
    showToast(`Registered custom platform ${plat.label}.`);
  };

  const handleSend = async (promptOverride?: string) => {
    const promptText = (promptOverride ?? session.draftPrompt).trim();
    if (!promptText || session.inFlightRequestId) return;

    soundManager.playChime('click');
    const reqId = `req_${Date.now()}`;
    const userMsg: CloudChatMessage = {
      id: `msg_user_${Date.now()}`,
      role: 'user',
      text: promptText,
      timestamp: Date.now(),
      providerId: currentProvider.id,
      modelId: currentModel.id,
    };

    const nextMessages = [...session.messages, userMsg];
    setSession((prev) => ({
      ...prev,
      messages: nextMessages,
      draftPrompt: promptOverride ? prev.draftPrompt : '',
      inFlightRequestId: reqId,
      lastError: null,
    }));

    const ac = new AbortController();
    abortControllerRef.current = ac;

    try {
      const customConfig = currentProvider.isCustom
        ? {
            protocol: currentProvider.protocol || 'openai_compatible',
            baseUrl: currentProvider.baseUrl || '',
            apiKeyEnvVar: currentProvider.apiKeyEnvVar || 'NONE',
          }
        : undefined;

      const resp = await fetch('/api/ai/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        signal: ac.signal,
        body: JSON.stringify({
          providerId: currentProvider.id,
          modelId: currentModel.id,
          supportsToolCalls: currentModel.supportsToolCalls,
          customProviderConfig: customConfig,
          mode: 'chat',
          approvedContextText: preflightBundle.outgoingText,
          messages: nextMessages
            .filter((m) => m.role === 'user' || m.role === 'assistant')
            .map((m) => ({ role: m.role, text: m.text })),
          timeoutMs: 28000,
        }),
      });
      const json = (await resp.json().catch(() => ({}))) as {
        ok?: boolean;
        replyText?: string;
        toolCalls?: Array<{ id?: string; name: string; args: Record<string, unknown> }>;
        harnessTrace?: HarnessTraceSummary;
        code?: string;
        error?: string;
        retryable?: boolean;
      };

      if (!resp.ok || !json.ok) {
        setSession((prev) => ({
          ...prev,
          inFlightRequestId: null,
          lastError: {
            code: json.code || `HTTP_${resp.status}`,
            message:
              json.error ||
              `Provider request failed (HTTP ${resp.status}). Check server integration status.`,
            retryable: json.retryable ?? resp.status >= 500,
            failedPrompt: promptText,
          },
        }));
        return;
      }

      const defaultTz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
      const newProposals: AgentToolProposal[] = (json.toolCalls || []).map((tc) =>
        createProposalFromToolCall(tc, {
          state,
          activeJournalEntryId: null,
          activeJournalBody: '',
          selectionStart: 0,
          selectionEnd: 0,
          providerLabel: `${currentProvider.label} · ${currentModel.label}`,
          defaultTimezone: defaultTz,
        })
      );

      const assistantMsg: CloudChatMessage = {
        id: `msg_ai_${Date.now()}`,
        role: 'assistant',
        text: json.replyText || 'Completed response.',
        timestamp: Date.now(),
        providerId: currentProvider.id,
        modelId: currentModel.id,
        proposalIds: newProposals.map((p) => p.id),
        harnessTrace: json.harnessTrace,
      };

      setSession((prev) => ({
        ...prev,
        inFlightRequestId: null,
        messages: [...prev.messages, assistantMsg],
        proposals: [...newProposals, ...prev.proposals],
        lastError: null,
      }));
      soundManager.playChime('success');
    } catch (err) {
      const aborted = ac.signal.aborted || (err instanceof Error && err.name === 'AbortError');
      setSession((prev) => ({
        ...prev,
        inFlightRequestId: null,
        lastError: {
          code: aborted ? 'CANCELLED' : 'NETWORK_UNREACHABLE',
          message: aborted
            ? 'Request cancelled before completion.'
            : err instanceof Error
              ? `Network error contacting server AI gateway: ${err.message}`
              : 'Network unreachable.',
          retryable: true,
          failedPrompt: promptText,
        },
      }));
    } finally {
      abortControllerRef.current = null;
    }
  };

  const handleCancelInFlight = () => {
    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
      abortControllerRef.current = null;
    }
    setSession((prev) => ({
      ...prev,
      inFlightRequestId: null,
    }));
  };

  const handleApproveProposal = (proposal: AgentToolProposal) => {
    soundManager.playChime('success');
    if (proposal.toolName === 'propose_goal_or_roadmap_adjustment') {
      const res = applyGoalAdjustmentProposal(proposal, state);
      if (!res.ok || !res.undoSnapshot) {
        showToast(res.error || 'Could not apply goal proposal.');
        return;
      }
      setState((prev) => ({
        ...prev,
        connectedGoals: res.nextConnectedGoals,
        roadmapGoals: res.nextRoadmapGoals ?? prev.roadmapGoals,
        roadmapSteps: res.nextRoadmapSteps ?? prev.roadmapSteps,
      }));
      setSession((prev) => ({
        ...prev,
        undoStack: [...prev.undoStack, res.undoSnapshot!],
        proposals: prev.proposals.map((p) =>
          p.id === proposal.id
            ? {
                ...p,
                status: 'approved_applied',
                undoSnapshotId: res.undoSnapshot!.id,
                resultMessage: `Applied: ${res.undoSnapshot!.label}`,
              }
            : p
        ),
      }));
      showToast('Goal adjustment applied (Undo available).');
      return;
    }

    if (proposal.toolName === 'propose_reminder_schedule' && proposal.reminderPreview) {
      const draftReminder = buildAdvancedReminderFromProposal(proposal.reminderPreview);
      const { id: _id, createdAt: _c, updatedAt: _u, snoozeCount: _s, ...reminderInput } =
        draftReminder;
      addAdvancedReminder(reminderInput);
      setSession((prev) => ({
        ...prev,
        proposals: prev.proposals.map((p) =>
          p.id === proposal.id
            ? {
                ...p,
                status: 'approved_applied',
                resultMessage: `Scheduled for ${proposal.reminderPreview!.dateYmd} ${proposal.reminderPreview!.timeHm} (${proposal.reminderPreview!.timezone})`,
              }
            : p
        ),
      }));
      return;
    }

    if (proposal.toolName === 'propose_declarative_plugin_draft') {
      const res = approveAndInstallPluginDraft(proposal, getSharedPluginStore());
      if (!res.ok) {
        setSession((prev) => ({
          ...prev,
          proposals: prev.proposals.map((p) =>
            p.id === proposal.id ? { ...p, status: 'failed', resultMessage: res.error } : p
          ),
        }));
        showToast(res.error || 'Plugin validation blocked install.');
        return;
      }
      setSession((prev) => ({
        ...prev,
        proposals: prev.proposals.map((p) =>
          p.id === proposal.id
            ? {
                ...p,
                status: 'approved_applied',
                resultMessage: `Validated & installed plugin ${res.pluginId} in Plugins Studio.`,
              }
            : p
        ),
      }));
      showToast(`Installed plugin ${res.pluginId} in Plugins Studio.`);
      return;
    }

    if (
      proposal.toolName === 'propose_journal_selection_rewrite' &&
      proposal.journalRewritePreview
    ) {
      const rw = proposal.journalRewritePreview;
      if (rw.entryId) {
        const entry = state.jr.find((e) => e.id === rw.entryId);
        if (entry) {
          const existingMeta = loadJournalHubStore().metadataById[rw.entryId];
          upsertJournalEntryMetadata(rw.entryId, {
            rewriteOriginalBody: existingMeta?.rewriteOriginalBody ?? entry.t,
            rewriteProviderLabel: rw.providerLabel,
          });
          updateJournalEntryContent(rw.entryId, {
            text: rw.mergedFullBody,
            mood: entry.m,
            tags: entry.g,
          });
        }
      }
      setSession((prev) => ({
        ...prev,
        proposals: prev.proposals.map((p) =>
          p.id === proposal.id
            ? {
                ...p,
                status: 'approved_applied',
                resultMessage: 'Selected journal excerpt updated (original preserved).',
              }
            : p
        ),
      }));
      showToast('Approved journal rewrite applied.');
    }
  };

  const handleRejectProposal = (proposalId: string) => {
    soundManager.playChime('click');
    setSession((prev) => ({
      ...prev,
      proposals: prev.proposals.map((p) =>
        p.id === proposalId
          ? { ...p, status: 'rejected', resultMessage: 'Declined by user before execution.' }
          : p
      ),
    }));
  };

  const handleUndoLastGoalChange = () => {
    const res = undoLastGoalRoadmapChange(session);
    if (!res.restored || !res.snapshot) return;
    soundManager.playChime('click');
    setState((prev) => ({
      ...prev,
      connectedGoals: res.snapshot!.connectedGoals,
      roadmapGoals: res.snapshot!.roadmapGoals,
      roadmapSteps: res.snapshot!.roadmapSteps,
    }));
    setSession(res.session);
    showToast(`Reverted: ${res.snapshot.label}`);
  };

  const handleToggleSectionExclusion = (sectionId: string) => {
    setSession((prev) => {
      const existing = new Set(prev.contextPolicy.excludedItemIds);
      if (existing.has(sectionId)) existing.delete(sectionId);
      else existing.add(sectionId);
      return {
        ...prev,
        contextPolicy: {
          ...prev.contextPolicy,
          excludedItemIds: Array.from(existing),
        },
      };
    });
  };

  const handleAddCustomRedaction = () => {
    const clean = customRedactInput.trim();
    if (clean.length < 2) return;
    setSession((prev) => ({
      ...prev,
      contextPolicy: {
        ...prev.contextPolicy,
        customRedactions: Array.from(
          new Set([...prev.contextPolicy.customRedactions, clean])
        ).slice(0, 20),
      },
    }));
    setCustomRedactInput('');
  };

  return (
    <div className="flex-1 flex flex-col overflow-hidden bg-[var(--bg)]">
      {/* Scrollable Workspace */}
      <div className="flex-1 overflow-y-auto p-4 space-y-3">
        {/* 0. Google / Gmail Account Identity & Flexible No-Key / Add-API-Later Strip */}
        <section className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-2 min-w-0">
              <UserCheck className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
              <div className="min-w-0">
                <div className="text-xs font-semibold text-[var(--text)]">
                  Google / Gmail Account Sign-In (Optional · No API Key Needed)
                </div>
                <div className="text-[11px] text-[var(--text-2)]">
                  {accountIdentity.signedIn
                    ? `Signed in as ${accountIdentity.email || accountIdentity.displayName || 'Google user'} · Identity-only (no Workspace API scopes granted unless added later)`
                    : 'Sign in with Gmail/Google for identity, and add cloud server API keys, local Ollama, or an Account OAuth bridge anytime later.'}
                </div>
              </div>
            </div>

            {accountIdentity.signedIn ? (
              <button
                type="button"
                onClick={() => void handleGoogleAccountSignOut()}
                disabled={authBusy}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 shrink-0 disabled:opacity-50"
              >
                <LogOut className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>{authBusy ? 'Signing out...' : 'Sign Out'}</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => void handleGoogleAccountSignIn()}
                disabled={authBusy}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line-strong)] hover:border-[var(--primary)] text-xs font-medium text-[var(--text)] inline-flex items-center gap-2.5 shrink-0 disabled:opacity-50"
              >
                <svg
                  viewBox="0 0 48 48"
                  aria-hidden="true"
                  className="w-[18px] h-[18px] block shrink-0"
                >
                  <path
                    fill="#EA4335"
                    d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
                  />
                  <path
                    fill="#4285F4"
                    d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
                  />
                  <path
                    fill="#FBBC05"
                    d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
                  />
                  <path
                    fill="#34A853"
                    d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
                  />
                  <path fill="none" d="M0 0h48v48H0z" />
                </svg>
                <span>{authBusy ? 'Signing in...' : 'Sign in with Google'}</span>
                <span className="sr-only">Sign in with Google</span>
              </button>
            )}
          </div>

          {authError && (
            <div
              role="alert"
              className="text-[11px] text-[var(--warn)] font-medium pt-0.5"
            >
              {authError}
            </div>
          )}
        </section>

        {/* 1. Provider, Account & Model Capabilities Strip */}
        <section className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-2">
              <Cloud className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
              <span className="text-xs font-semibold text-[var(--text)]">
                Universal AI Platform &amp; Agent Harness
              </span>
            </div>
            <div className="flex items-center gap-1.5 flex-wrap">
              <button
                type="button"
                aria-expanded={registryOpen}
                onClick={() => setRegistryOpen((v) => !v)}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
              >
                {registryOpen ? 'Close Add AI' : '+ Add Platform / Model'}
              </button>
              <button
                type="button"
                onClick={() => void fetchProvidersCatalog()}
                disabled={loadingCatalog}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <RefreshCw
                  className={`w-3.5 h-3.5 stroke-[1.75] ${loadingCatalog ? 'animate-spin' : ''}`}
                />
                <span>Refresh</span>
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            <label className="flex flex-col gap-1 text-[11px] font-medium text-[var(--text-2)]">
              <span>AI Platform ({mergedCatalog.providers.length} available)</span>
              <select
                aria-label="AI Provider"
                value={currentProvider.id}
                onChange={(e) => handleProviderChange(e.target.value as CloudProviderId)}
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                {mergedCatalog.providers.map((prov) => (
                  <option key={prov.id} value={prov.id}>
                    {prov.label} ({prov.configured ? 'Configured' : 'Not configured'})
                  </option>
                ))}
              </select>
            </label>

            <label className="flex flex-col gap-1 text-[11px] font-medium text-[var(--text-2)]">
              <span>Model ({currentProvider.models.length} listed)</span>
              <select
                aria-label="AI Model"
                value={currentModel.id}
                onChange={(e) => handleModelChange(e.target.value)}
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                {currentProvider.models.map((mod) => (
                  <option key={mod.id} value={mod.id}>
                    {mod.label}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {/* Unboxed capability metadata row (Zero-Pill Discipline) */}
          <div className="text-[11px] text-[var(--text-2)] flex flex-wrap items-center gap-x-2 gap-y-1 tabular-nums pt-0.5">
            <span
              className={
                currentProvider.status === 'ready'
                  ? 'text-[var(--ok)] font-medium'
                  : 'text-[var(--warn)] font-medium'
              }
            >
              {currentProvider.status === 'ready' ? 'Ready on server' : 'Not configured on server'}
            </span>
            <span aria-hidden="true">·</span>
            <span>{currentProvider.accountLabel}</span>
            <span aria-hidden="true">·</span>
            <span>
              Tool Harness:{' '}
              {currentModel.supportsToolCalls ? 'Native + Self-Verify' : 'Polyglot XML/JSON Harness'}
            </span>
            <span aria-hidden="true">·</span>
            <span>
              Structured JSON: {currentModel.supportsStructuredOutput ? 'Yes' : 'No'}
            </span>
            <span aria-hidden="true">·</span>
            <span>{(currentModel.contextWindow / 1000).toLocaleString()}k ctx</span>
            <span aria-hidden="true">·</span>
            <span>{currentModel.costHint}</span>
          </div>

          {registryOpen && (
            <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] space-y-2.5 text-xs">
              <div className="flex items-center gap-2 flex-wrap">
                <button
                  type="button"
                  onClick={() => {
                    setRegistryTab('model');
                    setRegistryError(null);
                  }}
                  className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium ${
                    registryTab === 'model'
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)]'
                  }`}
                >
                  Add Model ID to {currentProvider.label.split(' (')[0]}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setRegistryTab('platform');
                    setRegistryError(null);
                  }}
                  className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium ${
                    registryTab === 'platform'
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)]'
                  }`}
                >
                  Register Custom AI Platform
                </button>
              </div>

              {registryError && (
                <div role="alert" className="text-[11px] text-[var(--danger)] font-medium">
                  {registryError}
                </div>
              )}

              {registryTab === 'model' ? (
                <form onSubmit={handleAddCustomModel} className="space-y-2">
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                    <input
                      type="text"
                      value={newModelId}
                      onChange={(e) => setNewModelId(e.target.value)}
                      placeholder="Model ID (e.g. qwen3-coder, deepseek-chat)"
                      aria-label="Custom Model ID"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                    <input
                      type="text"
                      value={newModelLabel}
                      onChange={(e) => setNewModelLabel(e.target.value)}
                      placeholder="Display label (optional)"
                      aria-label="Custom Model Label"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                    <input
                      type="number"
                      value={newModelCtx}
                      onChange={(e) => setNewModelCtx(e.target.value)}
                      placeholder="Context window"
                      aria-label="Context Window Tokens"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                  </div>
                  <div className="flex items-center justify-between gap-2 flex-wrap">
                    <label className="min-h-[44px] flex items-center gap-2 text-[11px] text-[var(--text)] cursor-pointer">
                      <input
                        type="checkbox"
                        checked={newModelNativeTools}
                        onChange={(e) => setNewModelNativeTools(e.target.checked)}
                        className="w-4 h-4"
                      />
                      <span>
                        Supports native tool calls (uncheck for older/reasoning models via Polyglot harness)
                      </span>
                    </label>
                    <button
                      type="submit"
                      className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                    >
                      Save Model
                    </button>
                  </div>
                </form>
              ) : (
                <form onSubmit={handleAddCustomPlatform} className="space-y-2">
                  <div className="flex items-center gap-1.5 flex-wrap text-[11px]">
                    <span className="text-[var(--text-2)]">Quick Templates:</span>
                    {PLATFORM_QUICK_TEMPLATES.map((tpl) => (
                      <button
                        key={tpl.id}
                        type="button"
                        onClick={() => {
                          setNewPlatLabel(tpl.label);
                          setNewPlatProtocol(tpl.protocol);
                          setNewPlatBaseUrl(tpl.baseUrl);
                          setNewPlatEnvVar(tpl.apiKeyEnvVar);
                          setNewPlatModelId(tpl.defaultModelId);
                          setNewPlatNativeTools(tpl.supportsToolCalls);
                          setRegistryError(null);
                        }}
                        className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text)]"
                      >
                        {tpl.label}
                      </button>
                    ))}
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <input
                      type="text"
                      value={newPlatLabel}
                      onChange={(e) => setNewPlatLabel(e.target.value)}
                      placeholder="Platform name (e.g. Custom Qwen Proxy)"
                      aria-label="Custom Platform Name"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                    <select
                      aria-label="Platform Protocol"
                      value={newPlatProtocol}
                      onChange={(e) => setNewPlatProtocol(e.target.value as CloudAdapterProtocol)}
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="openai_compatible">OpenAI-Compatible (Qwen/DeepSeek/vLLM/Ollama)</option>
                      <option value="anthropic_messages">Anthropic Messages API</option>
                      <option value="google_gemini">Google Gemini SDK</option>
                    </select>
                    <input
                      type="url"
                      value={newPlatBaseUrl}
                      onChange={(e) => setNewPlatBaseUrl(e.target.value)}
                      placeholder="Endpoint URL (https://... or http://localhost:1234/v1)"
                      aria-label="Custom Platform Base URL"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                    <input
                      type="text"
                      value={newPlatEnvVar}
                      onChange={(e) => setNewPlatEnvVar(e.target.value)}
                      placeholder="Server Env Var Name (e.g. CUSTOM_AI_KEY or NONE)"
                      aria-label="Server Environment Variable Reference Name"
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                  </div>
                  <div className="flex items-center gap-2 flex-wrap">
                    <input
                      type="text"
                      value={newPlatModelId}
                      onChange={(e) => setNewPlatModelId(e.target.value)}
                      placeholder="Default Model ID (any newer/older model)"
                      aria-label="Default Model ID"
                      className="flex-1 min-w-[200px] min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                    <label className="min-h-[44px] flex items-center gap-1.5 text-[11px] text-[var(--text)] cursor-pointer">
                      <input
                        type="checkbox"
                        checked={newPlatNativeTools}
                        onChange={(e) => setNewPlatNativeTools(e.target.checked)}
                        className="w-4 h-4"
                      />
                      <span>Native tools</span>
                    </label>
                    <button
                      type="submit"
                      className="min-h-[44px] px-3.5 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                    >
                      Register Platform
                    </button>
                  </div>
                  <div className="text-[11px] text-[var(--text-2)]">
                    Secrets stay only in server host environment variables — specify the env var NAME above (never paste raw keys).
                  </div>
                </form>
              )}

              {(session.customPlatforms?.length > 0 || session.customModels?.length > 0) && (
                <div className="pt-2 border-t border-[var(--line)] flex flex-wrap gap-1.5">
                  {(session.customPlatforms || []).map((cp) => (
                    <button
                      key={cp.id}
                      type="button"
                      onClick={() =>
                        setSession((prev) => ({
                          ...prev,
                          customPlatforms: prev.customPlatforms.filter((x) => x.id !== cp.id),
                          selectedProviderId:
                            prev.selectedProviderId === cp.id ? 'google_gemini' : prev.selectedProviderId,
                          selectedModelId:
                            prev.selectedProviderId === cp.id ? 'gemini-4-hydrogen' : prev.selectedModelId,
                        }))
                      }
                      className="min-h-[36px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text)] flex items-center gap-1"
                    >
                      <span>Remove {cp.label}</span>
                      <X className="w-3 h-3" />
                    </button>
                  ))}
                  {(session.customModels || []).map((cm) => (
                    <button
                      key={`${cm.providerId}_${cm.id}`}
                      type="button"
                      onClick={() =>
                        setSession((prev) => ({
                          ...prev,
                          customModels: prev.customModels.filter(
                            (x) => !(x.providerId === cm.providerId && x.id === cm.id)
                          ),
                        }))
                      }
                      className="min-h-[36px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text)] flex items-center gap-1"
                    >
                      <span>Remove model {cm.id}</span>
                      <X className="w-3 h-3" />
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}

          {!currentProvider.configured && (
            <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] text-[var(--text-2)] space-y-2.5">
              <div className="flex items-start gap-2">
                <KeyRound className="w-4 h-4 text-[var(--warn)] shrink-0 mt-0.5" />
                <div className="space-y-1 min-w-0 flex-1">
                  <div className="font-semibold text-[var(--text)]">
                    {authGuidance.headline}
                  </div>
                  <div>{authGuidance.detail}</div>
                </div>
              </div>
              <div className="flex items-center gap-2 flex-wrap">
                <button
                  type="button"
                  onClick={() => openBridgePresetInRegistry('account_oauth_bridge')}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line-strong)] text-xs font-medium text-[var(--text)]"
                >
                  Use Account / OAuth Bridge (No Key)
                </button>
                <button
                  type="button"
                  onClick={() => openBridgePresetInRegistry('ollama_local_direct')}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                >
                  Connect Ollama Local (No Key)
                </button>
                <button
                  type="button"
                  onClick={onSwitchToOfflineHelper}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                >
                  Use Local Command Helper
                </button>
              </div>
            </div>
          )}

          {catalogError && (
            <div
              role="alert"
              className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)] text-[11px] text-[var(--danger)]"
            >
              {catalogError}
            </div>
          )}

          {pendingSwitchTarget && (
            <div
              role="alert"
              className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 flex items-center justify-between gap-2 flex-wrap text-xs"
            >
              <span className="text-[var(--text)] font-medium">
                A request is currently running. Cancel it before switching to{' '}
                {pendingSwitchTarget.label}?
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    executeSwitch(
                      pendingSwitchTarget.providerId,
                      pendingSwitchTarget.modelId,
                      pendingSwitchTarget.label,
                      'cancel_and_switch'
                    )
                  }
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                >
                  Cancel &amp; Switch
                </button>
                <button
                  type="button"
                  onClick={() => setPendingSwitchTarget(null)}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  Keep Waiting
                </button>
              </div>
            </div>
          )}
        </section>

        {/* 2. Pre-flight Context & Redaction Diff Viewer */}
        <section className="rounded-xl bg-[var(--surface)] border border-[var(--line)] overflow-hidden">
          <button
            type="button"
            aria-expanded={contextExpanded}
            onClick={() => setContextExpanded((v) => !v)}
            className="w-full min-h-[44px] px-3.5 py-2.5 flex items-center justify-between gap-2 text-left hover:bg-[var(--surface-sunken)] transition-colors"
          >
            <div className="flex items-center gap-2 min-w-0">
              <ShieldCheck className="w-4 h-4 stroke-[1.75] text-[var(--ok)] shrink-0" />
              <div className="min-w-0">
                <div className="text-xs font-semibold text-[var(--text)]">
                  Pre-flight Context &amp; Redaction Diff
                </div>
                <div className="text-[11px] text-[var(--text-2)] tabular-nums truncate">
                  {preflightBundle.byteSize} B outgoing · {preflightBundle.totalRedactedCount}{' '}
                  redacted · Journal archive &amp; secrets blocked
                </div>
              </div>
            </div>
            {contextExpanded ? (
              <ChevronUp className="w-4 h-4 text-[var(--text-2)] shrink-0" />
            ) : (
              <ChevronDown className="w-4 h-4 text-[var(--text-2)] shrink-0" />
            )}
          </button>

          {contextExpanded && (
            <div className="p-3.5 border-t border-[var(--line)] space-y-3 bg-[var(--surface-sunken)]">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                {[
                  {
                    key: 'includeTodaySummary' as const,
                    label: 'Today Aggregate Summary (no notes)',
                  },
                  {
                    key: 'includeGoalsAndRoadmap' as const,
                    label: 'Active Goals & Roadmap Titles',
                  },
                  {
                    key: 'includeHabitsAndSkills' as const,
                    label: 'Active Habits & Skills',
                  },
                  {
                    key: 'includeTimeBlocks' as const,
                    label: 'Recent Time Blocks Overview',
                  },
                ].map((opt) => (
                  <label
                    key={opt.key}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center gap-2.5 cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={session.contextPolicy[opt.key]}
                      onChange={(e) =>
                        setSession((prev) => ({
                          ...prev,
                          contextPolicy: {
                            ...prev.contextPolicy,
                            [opt.key]: e.target.checked,
                          },
                        }))
                      }
                      className="w-4 h-4"
                    />
                    <span className="text-[var(--text)] font-medium">{opt.label}</span>
                  </label>
                ))}
              </div>

              {/* Custom Redaction Filter */}
              <div className="flex flex-col gap-1.5">
                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    value={customRedactInput}
                    onChange={(e) => setCustomRedactInput(e.target.value)}
                    placeholder="Add sensitive word or name to redact before sending..."
                    aria-label="Term to redact before sending"
                    className="flex-1 min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                  <button
                    type="button"
                    onClick={handleAddCustomRedaction}
                    disabled={customRedactInput.trim().length < 2}
                    className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40"
                  >
                    Add Filter
                  </button>
                </div>

                {session.contextPolicy.customRedactions.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {session.contextPolicy.customRedactions.map((term) => (
                      <button
                        key={term}
                        type="button"
                        onClick={() =>
                          setSession((prev) => ({
                            ...prev,
                            contextPolicy: {
                              ...prev.contextPolicy,
                              customRedactions: prev.contextPolicy.customRedactions.filter(
                                (t) => t !== term
                              ),
                            },
                          }))
                        }
                        className="min-h-[36px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text)] flex items-center gap-1"
                      >
                        <EyeOff className="w-3 h-3 text-[var(--text-2)]" />
                        <span>{term}</span>
                        <X className="w-3 h-3 text-[var(--text-2)]" />
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Per-section diff & outgoing inspector */}
              <div className="space-y-1.5">
                {preflightBundle.entries
                  .filter((e) => !e.id.startsWith('locked_'))
                  .map((entry) => (
                    <div
                      key={entry.id}
                      className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2 flex-wrap text-xs"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="font-medium text-[var(--text)]">{entry.section}</div>
                        <div className="text-[11px] text-[var(--text-2)]">
                          {entry.status.replace(/_/g, ' ')} · {entry.summary}
                        </div>
                      </div>
                      {(entry.status === 'included' ||
                        entry.status === 'redacted' ||
                        (entry.status === 'user_removed' &&
                          session.contextPolicy.excludedItemIds.includes(entry.id))) && (
                        <button
                          type="button"
                          onClick={() => handleToggleSectionExclusion(entry.id)}
                          className="min-h-[40px] px-3 py-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-medium text-[var(--text)]"
                        >
                          {session.contextPolicy.excludedItemIds.includes(entry.id)
                            ? 'Restore'
                            : 'Remove Item'}
                        </button>
                      )}
                    </div>
                  ))}
              </div>

              <div className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] space-y-1.5">
                <div className="text-[11px] font-semibold text-[var(--text-2)]">
                  Exact Outgoing Context Preview ({preflightBundle.byteSize} bytes)
                </div>
                <pre className="text-[11px] font-mono text-[var(--text)] whitespace-pre-wrap max-h-36 overflow-y-auto">
                  {preflightBundle.outgoingText ||
                    '(Minimal metadata-only prompt — zero Cairn context payload attached.)'}
                </pre>
                <div className="text-[10px] text-[var(--text-2)] pt-1 border-t border-[var(--line)]">
                  Blocked by default: {ALWAYS_EXCLUDED_CONTEXT_ITEMS.join(' · ')}
                </div>
              </div>
            </div>
          )}
        </section>

        {/* 3. Allowlisted Agent Tool Proposals (Approval Required) */}
        {session.undoStack.length > 0 && (
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2 flex-wrap">
            <span className="text-xs text-[var(--text)]">
              Last AI goal/roadmap edit: {session.undoStack[session.undoStack.length - 1].label}
            </span>
            <button
              type="button"
              onClick={handleUndoLastGoalChange}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line-strong)] text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Undo Last AI Goal/Roadmap Change</span>
            </button>
          </div>
        )}

        {session.proposals.length > 0 && (
          <section className="space-y-2.5">
            {session.proposals.map((prop) => (
              <div
                key={prop.id}
                className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] space-y-2.5"
              >
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div className="flex items-center gap-2 text-xs font-semibold text-[var(--text)]">
                    {prop.toolName === 'propose_goal_or_roadmap_adjustment' && (
                      <Target className="w-4 h-4 text-[var(--ember-text)]" />
                    )}
                    {prop.toolName === 'propose_reminder_schedule' && (
                      <Clock className="w-4 h-4 text-[var(--ember-text)]" />
                    )}
                    {prop.toolName === 'propose_declarative_plugin_draft' && (
                      <Puzzle className="w-4 h-4 text-[var(--ember-text)]" />
                    )}
                    {prop.toolName === 'propose_journal_selection_rewrite' && (
                      <FileEdit className="w-4 h-4 text-[var(--ember-text)]" />
                    )}
                    <span>{prop.toolName.replace('propose_', '').replace(/_/g, ' ')}</span>
                  </div>
                  <span className="text-[11px] font-medium text-[var(--text-2)]">
                    Status: {prop.status.replace(/_/g, ' ')}
                  </span>
                </div>

                {prop.validationErrors.length > 0 && (
                  <div className="p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs text-[var(--danger)]">
                    {prop.validationErrors.join(' ')}
                  </div>
                )}

                {prop.goalPreview && (
                  <div className="text-xs text-[var(--text)] space-y-1">
                    {prop.goalPreview.beforeTitle && (
                      <div className="text-[var(--text-2)]">
                        Before: {prop.goalPreview.beforeTitle}
                      </div>
                    )}
                    <div className="font-medium">
                      After: {prop.goalPreview.afterTitle} ({prop.goalPreview.targetKind} ·{' '}
                      {prop.goalPreview.priority})
                    </div>
                    {prop.goalPreview.targetDate && (
                      <div className="text-[11px] text-[var(--text-2)]">
                        Target date: {prop.goalPreview.targetDate}
                      </div>
                    )}
                    <div className="text-[11px] text-[var(--text-2)]">
                      {prop.goalPreview.rationale}
                    </div>
                  </div>
                )}

                {prop.reminderPreview && (
                  <div className="text-xs text-[var(--text)] space-y-1 font-mono tabular-nums">
                    <div className="font-sans font-medium">{prop.reminderPreview.title}</div>
                    <div className="text-[11px] text-[var(--text-2)]">
                      Date: {prop.reminderPreview.dateYmd} · Time: {prop.reminderPreview.timeHm} ·
                      TZ: {prop.reminderPreview.timezone} · Mode: {prop.reminderPreview.deliveryMode}
                    </div>
                    <div className="font-sans text-[11px] text-[var(--text-2)]">
                      Schedules via Cairn supported reminder store (never modifies OS alarms directly).
                    </div>
                  </div>
                )}

                {prop.pluginPreview && (
                  <div className="text-xs space-y-2">
                    <div className="font-medium text-[var(--text)]">
                      {prop.pluginPreview.draft.displayName} ({prop.pluginPreview.draft.pluginId} ·
                      Tier {prop.pluginPreview.draft.tier})
                    </div>
                    <div className="text-[11px] text-[var(--text-2)]">
                      {prop.pluginPreview.draft.description}
                    </div>
                    <div className="space-y-1">
                      <div className="text-[11px] font-semibold text-[var(--text-2)]">
                        Requested Sandbox Permissions:
                      </div>
                      {prop.pluginPreview.requestedCapabilities.map((cap) => (
                        <div key={cap.id} className="text-[11px] text-[var(--text)]">
                          · {cap.id}: {cap.plainDescription}
                        </div>
                      ))}
                    </div>
                    <div className="text-[11px] text-[var(--text-2)]">
                      Conformance scenarios ({prop.pluginPreview.simulations.length}):{' '}
                      {prop.pluginPreview.simulations
                        .map(
                          (s) =>
                            `${s.presetLabel}=${s.validationIssues.some((i) => i.severity === 'error') ? 'fail' : 'pass'}`
                        )
                        .join(' · ')}
                    </div>
                  </div>
                )}

                {prop.journalRewritePreview && (
                  <div className="space-y-1 text-xs font-mono">
                    {prop.journalRewritePreview.diffLines.map((line, i) => (
                      <div
                        key={i}
                        className={`px-2 py-0.5 rounded ${
                          line.kind === 'removed'
                            ? 'bg-[var(--surface-sunken)] text-[var(--danger)] line-through'
                            : line.kind === 'added'
                              ? 'bg-[var(--ember-soft)] text-[var(--text)]'
                              : 'text-[var(--text-2)]'
                        }`}
                      >
                        {line.kind === 'removed' ? '- ' : line.kind === 'added' ? '+ ' : '  '}
                        {line.text}
                      </div>
                    ))}
                  </div>
                )}

                {prop.resultMessage && (
                  <div className="text-[11px] text-[var(--ok)] font-medium flex items-center gap-1.5">
                    <span>{prop.resultMessage}</span>
                    {prop.toolName === 'propose_declarative_plugin_draft' &&
                      prop.status === 'approved_applied' && (
                        <button
                          type="button"
                          onClick={() => setActiveTab('plugins')}
                          className="underline text-[var(--ember-text)]"
                        >
                          Open Plugins Studio
                        </button>
                      )}
                  </div>
                )}

                {prop.status === 'pending_approval' && (
                  <div className="flex items-center gap-2 pt-1 flex-wrap">
                    <button
                      type="button"
                      onClick={() => handleApproveProposal(prop)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
                    >
                      <Check className="w-3.5 h-3.5" />
                      <span>
                        {prop.toolName === 'propose_declarative_plugin_draft'
                          ? 'Approve & Install Plugin'
                          : prop.toolName === 'propose_reminder_schedule'
                            ? 'Approve & Schedule'
                            : 'Approve & Apply'}
                      </span>
                    </button>
                    <button
                      type="button"
                      onClick={() => handleRejectProposal(prop.id)}
                      className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                    >
                      Reject
                    </button>
                  </div>
                )}
              </div>
            ))}
          </section>
        )}

        {/* 4. Conversation Transcript */}
        <section className="space-y-2.5">
          {session.messages.length === 0 ? (
            <div className="p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center space-y-2">
              <div className="text-sm font-semibold text-[var(--text)]">
                Cloud AI Hub Ready for Approved Collaboration
              </div>
              <p className="text-xs text-[var(--text-2)] max-w-md mx-auto leading-relaxed">
                Inspect your pre-flight redaction diff above, switch models mid-thread without losing
                visible context, or request structured proposals for goals, timezone-aware reminders,
                or offline plugins. Nothing saves without your approval.
              </p>
            </div>
          ) : (
            session.messages.map((msg) => (
              <div
                key={msg.id}
                className={`p-3 rounded-xl border text-xs leading-relaxed ${
                  msg.role === 'user'
                    ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--text)] ml-6'
                    : msg.role === 'system'
                      ? 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] text-[11px]'
                      : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text)] mr-6'
                }`}
              >
                <div className="text-[10px] font-medium text-[var(--text-2)] mb-1 flex items-center justify-between gap-2 flex-wrap">
                  <span>
                    {msg.role === 'user'
                      ? 'You'
                      : msg.role === 'system'
                        ? 'Session Notice'
                        : `${msg.providerId || currentProvider.label} · ${msg.modelId || currentModel.label}`}
                  </span>
                  {msg.harnessTrace && (
                    <span className="font-mono text-[10px] text-[var(--text-2)]">
                      {msg.harnessTrace.adapterProtocol} · {msg.harnessTrace.toolCallsMode} ·{' '}
                      {msg.harnessTrace.stepsExecuted} step(s)
                      {msg.harnessTrace.latencyMs ? ` · ${msg.harnessTrace.latencyMs}ms` : ''}
                    </span>
                  )}
                </div>
                <div className="whitespace-pre-line">{msg.text}</div>
              </div>
            ))
          )}

          {session.lastError && (
            <div
              role="alert"
              className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--danger)] text-xs text-[var(--danger)] space-y-2"
            >
              <div className="font-semibold">
                {session.lastError.code}: {session.lastError.message}
              </div>
              <div className="flex items-center gap-2 flex-wrap">
                {session.lastError.failedPrompt && (
                  <button
                    type="button"
                    onClick={() => void handleSend(session.lastError!.failedPrompt!)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                  >
                    Retry Request
                  </button>
                )}
                <button
                  type="button"
                  onClick={onSwitchToOfflineHelper}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                >
                  Open Local Command Helper
                </button>
              </div>
            </div>
          )}

          <div ref={messagesEndRef} />
        </section>
      </div>

      {/* 5. Composer Footer */}
      <div className="p-3.5 border-t border-[var(--line)] bg-[var(--surface)] space-y-2">
        <div className="flex items-end gap-2">
          <textarea
            rows={2}
            aria-label="Cloud AI prompt"
            value={session.draftPrompt}
            onChange={(e) =>
              setSession((prev) => ({
                ...prev,
                draftPrompt: e.target.value,
              }))
            }
            placeholder="Ask to plan a goal adjustment, schedule a reminder, or draft a safe .bloomplugin..."
            className="flex-1 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] resize-none outline-hidden focus:border-[var(--primary)]"
          />
          {session.inFlightRequestId ? (
            <button
              type="button"
              onClick={handleCancelInFlight}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)] shrink-0"
            >
              Cancel
            </button>
          ) : (
            <button
              type="button"
              onClick={() => void handleSend()}
              disabled={!session.draftPrompt.trim()}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 flex items-center gap-1.5 shrink-0"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Send</span>
            </button>
          )}
        </div>
        {session.messages.length > 0 && (
          <div className="flex items-center justify-between text-[11px] text-[var(--text-2)]">
            <span>Hidden provider reasoning tokens are never carried across models.</span>
            <button
              type="button"
              onClick={() => {
                setSession(createDefaultCloudAiSession());
                showToast('Cloud AI thread cleared.');
              }}
              className="underline hover:text-[var(--text)]"
            >
              Reset Thread
            </button>
          </div>
        )}
      </div>
    </div>
  );
};
