import {
  createHostCompatibilityProfile,
  PLUGIN_SLOT_BUDGETS,
  TIER3_CONTRIBUTION_SLOTS,
  type HostBrokerCommandType,
  type HostCommandProposal,
  type HostCompatibilityProfile,
  type InstalledPluginRecord,
  type PluginPackageBundle,
  type PluginRenderResult,
  type PluginSlotId,
  type Tier3ContributionSlotId,
  type TimeBlockSummaryProjection,
  type TodaySummaryProjection,
} from './pluginSchema';
import { renderPluginDocument } from './pluginInterpreter';
import type { IsolatedPluginStore } from './pluginStorage';
import type { AppState, TimeBlockTask } from '../types';
import { PluginTier2SearchEngine } from './pluginTier2Engine';

/**
 * Phase 6 — Safe Host Contributions, Redacted Projections & Confirmed Command Broker.
 *
 * Strictly zero raw Room/Vault/PIN/Keystore/Alarm data exposure:
 * - TodaySummaryProjection exposes ONLY aggregate counts & energy tier.
 * - TimeBlockSummaryProjection exposes ONLY aggregate minutes & next time window.
 * - HostCommandBroker requires explicit user confirmation before queuing suggestions
 *   or navigating to non-sensitive host views, capped at 3 commands / 60s per plugin.
 */

export const HOST_COMMAND_RATE_WINDOW_MS = 60_000;
export const HOST_COMMAND_RATE_MAX = 3;

export const ALLOWED_HOST_ROUTES_FOR_BROKER = new Set<
  'today' | 'timeblocking' | 'growth' | 'insights' | 'settings'
>(['today', 'timeblocking', 'growth', 'insights', 'settings']);

export const PREVIEW_TODAY_PROJECTION: TodaySummaryProjection = {
  dateIso: '2026-12-10',
  totalHabitsCount: 5,
  completedHabitsCount: 3,
  activeSystemsCount: 2,
  energyMode: 'standard',
  overdueBlocksCount: 0,
  scheduledBlocksCount: 4,
};

export const PREVIEW_TIME_BLOCK_PROJECTION: TimeBlockSummaryProjection = {
  dateIso: '2026-12-10',
  plannedMinutesTotal: 90,
  completedMinutesTotal: 45,
  activeCategoryLabel: 'Deep Focus',
  nextWindowLabel: '14:00–14:45 · Deep Focus',
  blocksRemainingCount: 2,
};

const SAFE_CATEGORY_LABELS: Record<string, string> = {
  deep: 'Deep Focus',
  focus: 'Focus',
  body: 'Body Practice',
  mind: 'Mindfulness',
  learn: 'Learning',
  rest: 'Rest & Recovery',
  people: 'Relationships',
  admin: 'Admin',
};

export function buildRedactedTodaySummaryProjection(
  appState:
    | Pick<AppState, 'nodes' | 'ev' | 'systems' | 'timeBlocks' | 'mvdModeEnabled' | 'lowEnergyMode'>
    | null
    | undefined,
  dateIso: string,
  nowMinutes: number = 720
): TodaySummaryProjection {
  const nodes = Array.isArray(appState?.nodes) ? appState.nodes : [];
  const events = Array.isArray(appState?.ev) ? appState.ev : [];
  const completedNodeIds = new Set(events.filter((e) => e.d === dateIso).map((e) => e.n));
  const habits = nodes.filter((n) => n.p !== '0' && !n.isArchived);
  const completedHabits = habits.filter((n) => completedNodeIds.has(n.id));
  const systems = Array.isArray(appState?.systems) ? appState.systems : [];
  const activeSystems = systems.filter((s) => s.status === 'active');
  const blocks = Array.isArray(appState?.timeBlocks) ? appState.timeBlocks : [];
  const todaysBlocks = blocks.filter(
    (b) => b.date === dateIso && b.status !== 'retired' && b.status !== 'cancelled'
  );

  let overdueCount = 0;
  for (const b of todaysBlocks) {
    if (b.completed || b.status === 'done' || b.status === 'skipped') continue;
    if (!b.scheduledTime) continue;
    const endMins =
      parseHmMinutes(b.scheduledTime) + Math.max(5, Number(b.estimatedDurationMinutes || 30));
    if (endMins < nowMinutes) {
      overdueCount++;
    }
  }

  return {
    dateIso,
    totalHabitsCount: habits.length,
    completedHabitsCount: completedHabits.length,
    activeSystemsCount: activeSystems.length,
    energyMode:
      appState?.mvdModeEnabled || appState?.lowEnergyMode ? 'low_energy' : 'standard',
    overdueBlocksCount: overdueCount,
    scheduledBlocksCount: todaysBlocks.length,
  };
}

function parseHmMinutes(hm: string | undefined): number {
  if (!hm || !/^\d{1,2}:\d{2}$/.test(hm.trim())) return 0;
  const [hStr, mStr] = hm.trim().split(':');
  return Number(hStr) * 60 + Number(mStr);
}

function formatHm(totalMinutes: number): string {
  const clamped = Math.max(0, Math.min(23 * 60 + 59, Math.round(totalMinutes)));
  const hh = String(Math.floor(clamped / 60)).padStart(2, '0');
  const mm = String(clamped % 60).padStart(2, '0');
  return `${hh}:${mm}`;
}

export function buildRedactedTimeBlockSummaryProjection(
  timeBlocks: ReadonlyArray<TimeBlockTask> | null | undefined,
  dateIso: string,
  nowMinutes: number = 720
): TimeBlockSummaryProjection {
  const list = (timeBlocks || []).filter(
    (b) => b.date === dateIso && b.status !== 'retired' && b.status !== 'cancelled'
  );
  let plannedMinutesTotal = 0;
  let completedMinutesTotal = 0;
  let activeCategoryLabel = 'None';
  let nextUpcoming: TimeBlockTask | null = null;
  let nextStartMin = Number.POSITIVE_INFINITY;
  let remaining = 0;

  for (const b of list) {
    const dur = Math.max(5, Number(b.estimatedDurationMinutes || 30));
    plannedMinutesTotal += dur;
    if (b.completed || b.status === 'done') {
      completedMinutesTotal += Math.max(dur, Number(b.actualDurationMinutes || dur));
    } else if (b.status !== 'skipped') {
      remaining++;
      const startMin = parseHmMinutes(b.scheduledTime);
      const endMin = startMin + dur;
      if (b.scheduledTime && startMin <= nowMinutes && nowMinutes < endMin && activeCategoryLabel === 'None') {
        activeCategoryLabel = SAFE_CATEGORY_LABELS[String(b.category || 'focus').toLowerCase()] || 'Focus';
      }
      if (b.scheduledTime && endMin >= nowMinutes && startMin < nextStartMin) {
        nextStartMin = startMin;
        nextUpcoming = b;
      }
    }
  }

  let nextWindowLabel = 'No upcoming block';
  if (nextUpcoming) {
    const startMin = parseHmMinutes(nextUpcoming.scheduledTime);
    const endMin = startMin + Math.max(5, Number(nextUpcoming.estimatedDurationMinutes || 30));
    const cat = SAFE_CATEGORY_LABELS[String(nextUpcoming.category || 'focus').toLowerCase()] || 'Focus';
    nextWindowLabel = `${formatHm(startMin)}–${formatHm(endMin)} · ${cat}`;
    if (activeCategoryLabel === 'None') {
      activeCategoryLabel = cat;
    }
  }

  return {
    dateIso,
    plannedMinutesTotal,
    completedMinutesTotal,
    activeCategoryLabel,
    nextWindowLabel,
    blocksRemainingCount: remaining,
  };
}

export function applyRedactedProjectionsToRenderResult(
  renderResult: PluginRenderResult,
  approvedCapabilities: Set<string>,
  todayProj?: TodaySummaryProjection,
  timeBlockProj?: TimeBlockSummaryProjection
): PluginRenderResult {
  if (!renderResult.ok) return renderResult;

  const canToday = approvedCapabilities.has('plugin.projection.todaySummary');
  const canTb = approvedCapabilities.has('plugin.projection.timeBlockSummary');

  const substitute = (text: string): string => {
    let out = text;
    if (out.includes('{{host.today.')) {
      if (!canToday || !todayProj) {
        out = out.replace(/\{\{host\.today\.[a-zA-Z0-9_]+\}\}/g, '[Projection redacted: permission not granted]');
      } else {
        out = out
          .replace(/\{\{host\.today\.completedCount\}\}/g, String(todayProj.completedHabitsCount))
          .replace(/\{\{host\.today\.totalCount\}\}/g, String(todayProj.totalHabitsCount))
          .replace(/\{\{host\.today\.activeSystems\}\}/g, String(todayProj.activeSystemsCount))
          .replace(/\{\{host\.today\.energyMode\}\}/g, todayProj.energyMode === 'low_energy' ? 'Low-Energy' : 'Standard')
          .replace(/\{\{host\.today\.overdueCount\}\}/g, String(todayProj.overdueBlocksCount))
          .replace(/\{\{host\.today\.scheduledCount\}\}/g, String(todayProj.scheduledBlocksCount));
      }
    }
    if (out.includes('{{host.timeblock.')) {
      if (!canTb || !timeBlockProj) {
        out = out.replace(/\{\{host\.timeblock\.[a-zA-Z0-9_]+\}\}/g, '[Projection redacted: permission not granted]');
      } else {
        out = out
          .replace(/\{\{host\.timeblock\.plannedMinutes\}\}/g, String(timeBlockProj.plannedMinutesTotal))
          .replace(/\{\{host\.timeblock\.completedMinutes\}\}/g, String(timeBlockProj.completedMinutesTotal))
          .replace(/\{\{host\.timeblock\.nextWindow\}\}/g, timeBlockProj.nextWindowLabel)
          .replace(/\{\{host\.timeblock\.remainingCount\}\}/g, String(timeBlockProj.blocksRemainingCount))
          .replace(/\{\{host\.timeblock\.activeCategory\}\}/g, timeBlockProj.activeCategoryLabel);
      }
    }
    return out;
  };

  return {
    ...renderResult,
    visibleNodes: renderResult.visibleNodes.map((vn) => ({
      ...vn,
      resolvedTitle: substitute(vn.resolvedTitle),
      resolvedBody: substitute(vn.resolvedBody),
      node: vn.node.hostCommand
        ? {
            ...vn.node,
            hostCommand: {
              ...vn.node.hostCommand,
              label: substitute(vn.node.hostCommand.label),
              title: substitute(vn.node.hostCommand.title),
              summary: substitute(vn.node.hostCommand.summary),
            },
          }
        : vn.node,
    })),
  };
}

export interface HostSlotContributionItem {
  slotId: Tier3ContributionSlotId | PluginSlotId;
  record: InstalledPluginRecord;
  bundle: PluginPackageBundle;
  renderResult: PluginRenderResult;
  budgetExceeded: boolean;
  errorNotice?: string | null;
}

export function getSlotContributions(params: {
  store: IsolatedPluginStore;
  slotId: PluginSlotId;
  todayProj?: TodaySummaryProjection;
  timeBlockProj?: TimeBlockSummaryProjection;
  hostProfile?: HostCompatibilityProfile;
}): HostSlotContributionItem[] {
  const {
    store,
    slotId,
    todayProj,
    timeBlockProj,
    hostProfile = createHostCompatibilityProfile(),
  } = params;
  const budget = PLUGIN_SLOT_BUDGETS[slotId];
  const isTier3Slot = (TIER3_CONTRIBUTION_SLOTS as readonly string[]).includes(slotId);
  const registry = store.loadRegistrySafe();
  const out: HostSlotContributionItem[] = [];

  for (const record of registry.plugins) {
    if (record.lifecycleState !== 'enabled') continue;
    if (!record.targetSlots.includes(slotId)) continue;
    if (isTier3Slot && !record.approvedCapabilities.includes('plugin.slot.contribute')) {
      out.push({
        slotId,
        record,
        bundle: {
          manifest: {
            schemaVersion: 1,
            pluginApiVersion: 1,
            pluginId: record.pluginId,
            version: record.activeVersion,
            versionCode: record.activeVersionCode,
            tier: record.tier ?? 3,
            displayName: record.displayName,
            description: record.description,
            author: '',
            license: 'MIT',
            provenance: record.provenance,
            iconName: 'extension',
            minHostVersionCode: 36,
            maxHostVersionCode: 999,
            targetSlots: record.targetSlots,
            requestedCapabilities: record.approvedCapabilities,
            entryDocument: 'document.json',
            integrityFile: 'SHA256SUMS.json',
            localizationKeys: {},
            dataSchemaVersion: record.dataSchemaVersion ?? 1,
            migrations: [],
          },
          document: { schemaVersion: 1, variables: [], nodes: [], connections: [] },
          sha256Sums: {},
          manifestSha256: record.manifestSha256,
        },
        renderResult: {
          ok: false,
          visibleNodes: [],
          resolvedVariables: {},
          recordCollections: {},
          errorMessage: 'Contribution permission (plugin.slot.contribute) was not granted.',
          activeRouteId: 'main',
          availableRoutes: [],
          routeStack: [],
        },
        budgetExceeded: false,
        errorNotice: 'Missing plugin.slot.contribute capability grant.',
      });
      continue;
    }

    const loaded = store.loadActivePackage(record.pluginId, hostProfile);
    if (!loaded.ok) {
      out.push({
        slotId,
        record,
        bundle: {
          manifest: {
            schemaVersion: 1,
            pluginApiVersion: 1,
            pluginId: record.pluginId,
            version: record.activeVersion,
            versionCode: record.activeVersionCode,
            tier: record.tier ?? 3,
            displayName: record.displayName,
            description: record.description,
            author: '',
            license: 'MIT',
            provenance: record.provenance,
            iconName: 'extension',
            minHostVersionCode: 36,
            maxHostVersionCode: 999,
            targetSlots: record.targetSlots,
            requestedCapabilities: record.approvedCapabilities,
            entryDocument: 'document.json',
            integrityFile: 'SHA256SUMS.json',
            localizationKeys: {},
            dataSchemaVersion: record.dataSchemaVersion ?? 1,
            migrations: [],
          },
          document: { schemaVersion: 1, variables: [], nodes: [], connections: [] },
          sha256Sums: {},
          manifestSha256: record.manifestSha256,
        },
        renderResult: {
          ok: false,
          visibleNodes: [],
          resolvedVariables: {},
          recordCollections: {},
          errorMessage: loaded.error,
          activeRouteId: 'main',
          availableRoutes: [],
          routeStack: [],
        },
        budgetExceeded: false,
        errorNotice: loaded.error,
      });
      continue;
    }

    const inst = store.loadInstanceState(record.pluginId, record.installationId);
    const caps = new Set(record.approvedCapabilities);
    const renderedRaw = renderPluginDocument(
      loaded.bundle.manifest,
      loaded.bundle.document,
      inst,
      caps,
      hostProfile
    );
    const rendered = applyRedactedProjectionsToRenderResult(
      renderedRaw,
      caps,
      todayProj,
      timeBlockProj
    );

    const budgetExceeded = rendered.visibleNodes.length > budget.maxNodesPerPlugin;
    const boundedResult: PluginRenderResult = budgetExceeded
      ? {
          ...rendered,
          visibleNodes: rendered.visibleNodes.slice(0, budget.maxNodesPerPlugin),
        }
      : rendered;

    out.push({
      slotId,
      record,
      bundle: loaded.bundle,
      renderResult: boundedResult,
      budgetExceeded,
      errorNotice: !rendered.ok
        ? rendered.errorMessage || 'Isolated render failure'
        : budgetExceeded
          ? `Clipped to ${budget.maxNodesPerPlugin} blocks for slot '${slotId}'.`
          : null,
    });

    if (out.length >= budget.maxActivePlugins) {
      break;
    }
  }

  return out;
}

export interface HostCommandExecutionOutcome {
  ok: boolean;
  status: 'staged' | 'applied' | 'cancelled' | 'rejected' | 'rate_limited';
  message: string;
  proposal?: HostCommandProposal;
}

const FORBIDDEN_BROKER_KEYWORDS = /(alarm|directboot|room|keystore|pin_lock|backup|sql)/i;

export class HostCommandBroker {
  private readonly timestampsByPlugin = new Map<string, number[]>();
  private readonly pendingById = new Map<string, HostCommandProposal>();

  stageCommandProposal(params: {
    pluginId: string;
    approvedCapabilities: ReadonlyArray<string>;
    commandType: HostBrokerCommandType;
    title: string;
    summary: string;
    targetRoute?: HostCommandProposal['targetRoute'];
    suggestionKind?: HostCommandProposal['suggestionKind'];
    suggestionDurationMin?: number;
    nowEpochMs?: number;
  }): HostCommandExecutionOutcome {
    const {
      pluginId,
      approvedCapabilities,
      commandType,
      title,
      summary,
      targetRoute,
      suggestionKind,
      suggestionDurationMin,
      nowEpochMs = Date.now(),
    } = params;

    if (
      FORBIDDEN_BROKER_KEYWORDS.test(title) ||
      FORBIDDEN_BROKER_KEYWORDS.test(summary) ||
      FORBIDDEN_BROKER_KEYWORDS.test(String(targetRoute || ''))
    ) {
      return {
        ok: false,
        status: 'rejected',
        message: 'Command targets protected subsystem (alarms, security, PIN, or Room) and is permanently blocked.',
      };
    }

    if (commandType === 'queue_suggestion' && !approvedCapabilities.includes('plugin.command.queueSuggestion')) {
      return {
        ok: false,
        status: 'rejected',
        message: 'Capability plugin.command.queueSuggestion not granted.',
      };
    }
    if (commandType === 'open_host_route') {
      if (!approvedCapabilities.includes('plugin.command.openHostRoute')) {
        return {
          ok: false,
          status: 'rejected',
          message: 'Capability plugin.command.openHostRoute not granted.',
        };
      }
      if (!targetRoute || !ALLOWED_HOST_ROUTES_FOR_BROKER.has(targetRoute)) {
        return {
          ok: false,
          status: 'rejected',
          message: `Route '${String(targetRoute)}' is outside host-approved safe navigation targets.`,
        };
      }
    }

    const recent = (this.timestampsByPlugin.get(pluginId) || []).filter(
      (ts) => nowEpochMs - ts < HOST_COMMAND_RATE_WINDOW_MS
    );
    if (recent.length >= HOST_COMMAND_RATE_MAX) {
      this.timestampsByPlugin.set(pluginId, recent);
      return {
        ok: false,
        status: 'rate_limited',
        message: `Rate limit reached (${HOST_COMMAND_RATE_MAX} proposals per 60s) for '${pluginId}'.`,
      };
    }

    const cleanTitle = title.trim().slice(0, 80);
    const cleanSummary = summary.trim().slice(0, 200);
    if (!cleanTitle) {
      return {
        ok: false,
        status: 'rejected',
        message: 'Command proposal requires a non-blank title.',
      };
    }

    const proposal: HostCommandProposal = {
      proposalId: `cmd_${pluginId}_${nowEpochMs}_${recent.length + 1}`,
      pluginId,
      commandType,
      title: cleanTitle,
      summary: cleanSummary,
      targetRoute,
      suggestionKind: suggestionKind || 'reflection_prompt',
      suggestionDurationMin:
        suggestionDurationMin !== undefined
          ? Math.max(5, Math.min(90, Math.round(suggestionDurationMin)))
          : undefined,
      createdAtEpochMs: nowEpochMs,
    };

    recent.push(nowEpochMs);
    this.timestampsByPlugin.set(pluginId, recent);
    this.pendingById.set(proposal.proposalId, proposal);

    return {
      ok: true,
      status: 'staged',
      message: 'Queued for explicit user confirmation.',
      proposal,
    };
  }

  confirmProposal(proposalId: string, confirmed: boolean): HostCommandExecutionOutcome {
    const existing = this.pendingById.get(proposalId);
    if (!existing) {
      return {
        ok: false,
        status: 'rejected',
        message: 'Proposal not found or already resolved.',
      };
    }
    this.pendingById.delete(proposalId);
    if (!confirmed) {
      return {
        ok: false,
        status: 'cancelled',
        message: 'User declined host command proposal.',
        proposal: existing,
      };
    }
    return {
      ok: true,
      status: 'applied',
      message:
        existing.commandType === 'open_host_route'
          ? `Confirmed navigation to '${existing.targetRoute}'.`
          : `Confirmed uncommitted suggestion '${existing.title}'.`,
      proposal: existing,
    };
  }

  listPendingProposals(): HostCommandProposal[] {
    return Array.from(this.pendingById.values());
  }
}

export interface FederatedPluginSearchHit {
  pluginId: string;
  pluginName: string;
  collectionId: string;
  recordId: string;
  summary: string;
  snippet: string;
  relevanceScore: number;
}

export function queryFederatedPluginSearch(
  store: IsolatedPluginStore,
  queryText: string,
  limit: number = 10
): FederatedPluginSearchHit[] {
  const cleanQuery = queryText.trim();
  if (!cleanQuery) return [];

  const registry = store.loadRegistrySafe();
  const allHits: FederatedPluginSearchHit[] = [];

  for (const rec of registry.plugins) {
    if (rec.lifecycleState !== 'enabled') continue;
    if (!rec.targetSlots.includes('search.provider')) continue;
    if (
      !rec.approvedCapabilities.includes('plugin.slot.contribute') ||
      !rec.approvedCapabilities.includes('plugin.storage')
    ) {
      continue;
    }
    const inst = store.loadInstanceState(rec.pluginId, rec.installationId);
    const hits = PluginTier2SearchEngine.searchRecords(inst.records, {
      queryText: cleanQuery,
      limit: 5,
    });
    for (const h of hits) {
      allHits.push({
        pluginId: rec.pluginId,
        pluginName: rec.displayName,
        collectionId: h.collectionId,
        recordId: h.record.id,
        summary: h.record.summary,
        snippet: h.matchSnippet,
        relevanceScore: h.relevanceScore,
      });
    }
  }

  return allHits.sort((a, b) => b.relevanceScore - a.relevanceScore).slice(0, limit);
}
