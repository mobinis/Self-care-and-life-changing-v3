package com.selfcarehero.nativeapp.plugins

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Phase 6 — Safe Host Contributions, Redacted Projections & Confirmed Command Broker.
 *
 * Strictly zero raw Room/Vault/PIN/Keystore/Alarm data exposure:
 * - TodaySummaryProjection exposes ONLY aggregate counts & energy tier.
 * - TimeBlockSummaryProjection exposes ONLY aggregate minutes & next time window.
 * - HostCommandBroker requires explicit user confirmation before queuing suggestions
 *   or navigating to non-sensitive host views, capped at 3 commands / 60s per plugin.
 */

const val HOST_COMMAND_RATE_WINDOW_MS = 60_000L
const val HOST_COMMAND_RATE_MAX = 3

val ALLOWED_HOST_ROUTES_FOR_BROKER: Set<String> = setOf(
    "today",
    "timeblocking",
    "growth",
    "insights",
    "settings"
)

private val SAFE_CATEGORY_LABELS: Map<String, String> = mapOf(
    "deep" to "Deep Focus",
    "focus" to "Focus",
    "body" to "Body Practice",
    "mind" to "Mindfulness",
    "learn" to "Learning",
    "rest" to "Rest & Recovery",
    "people" to "Relationships",
    "admin" to "Admin"
)

@Serializable
data class SlotBudgetSpec(
    val slotId: String,
    val title: String,
    val maxActivePlugins: Int,
    val maxNodesPerPlugin: Int,
    val requiresTier: Int
)

object PluginSlotBudgets {
    val budgets: Map<String, SlotBudgetSpec> = mapOf(
        "approved.plugin.detail" to SlotBudgetSpec("approved.plugin.detail", "Plugin Detail Runner", 16, 250, 1),
        "home.card" to SlotBudgetSpec("home.card", "Today Home Card", 3, 8, 3),
        "quick.action" to SlotBudgetSpec("quick.action", "Today Quick Action", 3, 4, 3),
        "growth.hub" to SlotBudgetSpec("growth.hub", "Growth Hub Contribution", 3, 25, 3),
        "systems.specialist_hub" to SlotBudgetSpec("systems.specialist_hub", "Systems Specialist Hub", 3, 25, 3),
        "insights.tool" to SlotBudgetSpec("insights.tool", "Insights Companion Tool", 3, 12, 3),
        "time_block.companion" to SlotBudgetSpec("time_block.companion", "Time-Block Companion", 2, 8, 3),
        "settings.section" to SlotBudgetSpec("settings.section", "Settings Add-On Section", 2, 12, 3),
        "search.provider" to SlotBudgetSpec("search.provider", "Local Federated Search Provider", 5, 8, 3)
    )

    fun forSlot(slotId: String): SlotBudgetSpec =
        budgets[slotId] ?: SlotBudgetSpec(slotId, slotId, 3, 8, 3)
}

@Serializable
data class TodaySummaryProjection(
    val dateIso: String,
    val totalHabitsCount: Int,
    val completedHabitsCount: Int,
    val activeSystemsCount: Int,
    val energyMode: String, // "low_energy" | "standard"
    val overdueBlocksCount: Int,
    val scheduledBlocksCount: Int
)

@Serializable
data class TimeBlockSummaryProjection(
    val dateIso: String,
    val plannedMinutesTotal: Int,
    val completedMinutesTotal: Int,
    val activeCategoryLabel: String,
    val nextWindowLabel: String,
    val blocksRemainingCount: Int
)

@Serializable
data class HostCommandProposal(
    val proposalId: String,
    val pluginId: String,
    val commandType: String, // "queue_suggestion" | "open_host_route"
    val title: String,
    val summary: String,
    val targetRoute: String? = null,
    val suggestionKind: String? = null, // "reflection_prompt" | "focus_block_draft" | "habit_nudge" | "timeblock"
    val suggestionDurationMin: Int? = null,
    val createdAtEpochMs: Long = 0L
)

data class HostSlotContributionItem(
    val slotId: String,
    val record: InstalledPluginRecord,
    val bundle: PluginPackageBundle,
    val renderResult: PluginRenderResult,
    val budgetExceeded: Boolean = false,
    val errorNotice: String? = null
)

data class HostCommandExecutionOutcome(
    val ok: Boolean,
    val status: String, // "staged" | "applied" | "cancelled" | "rejected" | "rate_limited"
    val message: String,
    val proposal: HostCommandProposal? = null
)

@Serializable
data class FederatedPluginSearchHit(
    val pluginId: String,
    val pluginName: String,
    val collectionId: String,
    val recordId: String,
    val summary: String,
    val snippet: String,
    val relevanceScore: Int
)

object PluginHostContributionsEngine {
    val PREVIEW_TODAY_PROJECTION = TodaySummaryProjection(
        dateIso = "2026-12-10",
        totalHabitsCount = 5,
        completedHabitsCount = 3,
        activeSystemsCount = 2,
        energyMode = "standard",
        overdueBlocksCount = 0,
        scheduledBlocksCount = 4
    )

    val PREVIEW_TIME_BLOCK_PROJECTION = TimeBlockSummaryProjection(
        dateIso = "2026-12-10",
        plannedMinutesTotal = 90,
        completedMinutesTotal = 45,
        activeCategoryLabel = "Deep Focus",
        nextWindowLabel = "14:00–14:45 · Deep Focus",
        blocksRemainingCount = 2
    )

    private val hmRegex = Regex("^\\d{1,2}:\\d{2}$")
    private val todayTokenRegex = Regex("\\{\\{host\\.today\\.[a-zA-Z0-9_]+\\}\\}")
    private val timeBlockTokenRegex = Regex("\\{\\{host\\.timeblock\\.[a-zA-Z0-9_]+\\}\\}")

    private fun parseHmMinutes(hm: String?): Int {
        val clean = hm?.trim().orEmpty()
        if (!hmRegex.matches(clean)) return 0
        val parts = clean.split(':')
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    private fun formatHm(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        val hh = (clamped / 60).toString().padStart(2, '0')
        val mm = (clamped % 60).toString().padStart(2, '0')
        return "$hh:$mm"
    }

    fun buildRedactedTodaySummaryProjection(
        appState: AppState?,
        dateIso: String,
        nowMinutes: Int = 720
    ): TodaySummaryProjection {
        val nodes = appState?.nodes.orEmpty()
        val events = appState?.ev.orEmpty()
        val completedNodeIds = events.asSequence().filter { it.d == dateIso }.map { it.n }.toSet()
        val habits = nodes.filter { it.p != "0" && it.isArchived != true }
        val completedHabitsCount = habits.count { it.id in completedNodeIds }
        val activeSystemsCount = appState?.systems.orEmpty().count { it.status == "active" }
        val todaysBlocks = appState?.timeBlocks.orEmpty().filter { b ->
            b.date == dateIso && b.status != "retired" && b.status != "cancelled"
        }

        var overdueCount = 0
        for (b in todaysBlocks) {
            if (b.completed || b.status == "done" || b.status == "skipped") continue
            if (b.scheduledTime.isBlank()) continue
            val endMins = parseHmMinutes(b.scheduledTime) + max(5, b.estimatedDurationMinutes)
            if (endMins < nowMinutes) {
                overdueCount++
            }
        }

        val lowEnergy = (appState?.mvdModeEnabled == true) || (appState?.lowEnergyMode == true)
        return TodaySummaryProjection(
            dateIso = dateIso,
            totalHabitsCount = habits.size,
            completedHabitsCount = completedHabitsCount,
            activeSystemsCount = activeSystemsCount,
            energyMode = if (lowEnergy) "low_energy" else "standard",
            overdueBlocksCount = overdueCount,
            scheduledBlocksCount = todaysBlocks.size
        )
    }

    fun buildRedactedTimeBlockSummaryProjection(
        timeBlocks: List<TimeBlockTask>?,
        dateIso: String,
        nowMinutes: Int = 720
    ): TimeBlockSummaryProjection {
        val list = timeBlocks.orEmpty().filter { b ->
            b.date == dateIso && b.status != "retired" && b.status != "cancelled"
        }
        var plannedMinutesTotal = 0
        var completedMinutesTotal = 0
        var activeCategoryLabel = "None"
        var nextUpcoming: TimeBlockTask? = null
        var nextStartMin = Int.MAX_VALUE
        var remaining = 0

        for (b in list) {
            val dur = max(5, b.estimatedDurationMinutes)
            plannedMinutesTotal += dur
            if (b.completed || b.status == "done") {
                completedMinutesTotal += max(dur, b.actualDurationMinutes)
            } else if (b.status != "skipped") {
                remaining++
                val startMin = parseHmMinutes(b.scheduledTime)
                val endMin = startMin + dur
                if (b.scheduledTime.isNotBlank() && startMin <= nowMinutes && nowMinutes < endMin && activeCategoryLabel == "None") {
                    activeCategoryLabel = SAFE_CATEGORY_LABELS[b.category.lowercase()] ?: "Focus"
                }
                if (b.scheduledTime.isNotBlank() && endMin >= nowMinutes && startMin < nextStartMin) {
                    nextStartMin = startMin
                    nextUpcoming = b
                }
            }
        }

        var nextWindowLabel = "No upcoming block"
        if (nextUpcoming != null) {
            val startMin = parseHmMinutes(nextUpcoming.scheduledTime)
            val endMin = startMin + max(5, nextUpcoming.estimatedDurationMinutes)
            val cat = SAFE_CATEGORY_LABELS[nextUpcoming.category.lowercase()] ?: "Focus"
            nextWindowLabel = "${formatHm(startMin)}–${formatHm(endMin)} · $cat"
            if (activeCategoryLabel == "None") {
                activeCategoryLabel = cat
            }
        }

        return TimeBlockSummaryProjection(
            dateIso = dateIso,
            plannedMinutesTotal = plannedMinutesTotal,
            completedMinutesTotal = completedMinutesTotal,
            activeCategoryLabel = activeCategoryLabel,
            nextWindowLabel = nextWindowLabel,
            blocksRemainingCount = remaining
        )
    }

    fun applyRedactedProjectionsToRenderResult(
        renderResult: PluginRenderResult,
        approvedCapabilities: Set<String>,
        todayProj: TodaySummaryProjection? = null,
        timeBlockProj: TimeBlockSummaryProjection? = null
    ): PluginRenderResult {
        if (!renderResult.ok) return renderResult
        val canToday = PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id in approvedCapabilities
        val canTb = PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id in approvedCapabilities

        fun substitute(text: String): String {
            var out = text
            if (out.contains("{{host.today.")) {
                out = if (!canToday || todayProj == null) {
                    todayTokenRegex.replace(out, "[Projection redacted: permission not granted]")
                } else {
                    out.replace("{{host.today.completedCount}}", todayProj.completedHabitsCount.toString())
                        .replace("{{host.today.totalCount}}", todayProj.totalHabitsCount.toString())
                        .replace("{{host.today.activeSystems}}", todayProj.activeSystemsCount.toString())
                        .replace(
                            "{{host.today.energyMode}}",
                            if (todayProj.energyMode == "low_energy") "Low-Energy" else "Standard"
                        )
                        .replace("{{host.today.overdueCount}}", todayProj.overdueBlocksCount.toString())
                        .replace("{{host.today.scheduledCount}}", todayProj.scheduledBlocksCount.toString())
                }
            }
            if (out.contains("{{host.timeblock.")) {
                out = if (!canTb || timeBlockProj == null) {
                    timeBlockTokenRegex.replace(out, "[Projection redacted: permission not granted]")
                } else {
                    out.replace("{{host.timeblock.plannedMinutes}}", timeBlockProj.plannedMinutesTotal.toString())
                        .replace("{{host.timeblock.completedMinutes}}", timeBlockProj.completedMinutesTotal.toString())
                        .replace("{{host.timeblock.nextWindow}}", timeBlockProj.nextWindowLabel)
                        .replace("{{host.timeblock.remainingCount}}", timeBlockProj.blocksRemainingCount.toString())
                        .replace("{{host.timeblock.activeCategory}}", timeBlockProj.activeCategoryLabel)
                }
            }
            return out
        }

        return renderResult.copy(
            visibleNodes = renderResult.visibleNodes.map { vn ->
                val updatedHostCmd = vn.node.hostCommand?.let { cmd ->
                    cmd.copy(
                        label = substitute(cmd.label),
                        title = substitute(cmd.title),
                        summary = substitute(cmd.summary)
                    )
                }
                vn.copy(
                    node = if (updatedHostCmd != null) vn.node.copy(hostCommand = updatedHostCmd) else vn.node,
                    resolvedTitle = substitute(vn.resolvedTitle),
                    resolvedBody = substitute(vn.resolvedBody)
                )
            }
        )
    }

    fun getSlotContributions(
        store: IsolatedPluginStore,
        slotId: String,
        todayProj: TodaySummaryProjection? = null,
        timeBlockProj: TimeBlockSummaryProjection? = null,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): List<HostSlotContributionItem> {
        val budget = PluginSlotBudgets.forSlot(slotId)
        val isTier3Slot = PluginSlotId.fromId(slotId)?.isTier3Contribution == true
        val registry = store.loadRegistrySafe()
        val out = mutableListOf<HostSlotContributionItem>()

        for (record in registry.plugins) {
            if (record.lifecycleState != PluginLifecycleState.ENABLED.id) continue
            if (slotId !in record.targetSlots) continue

            if (isTier3Slot && PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id !in record.approvedCapabilities) {
                out += HostSlotContributionItem(
                    slotId = slotId,
                    record = record,
                    bundle = fallbackBundleForRecord(record),
                    renderResult = PluginRenderResult(
                        ok = false,
                        errorMessage = "Contribution permission (plugin.slot.contribute) was not granted."
                    ),
                    budgetExceeded = false,
                    errorNotice = "Missing plugin.slot.contribute capability grant."
                )
                continue
            }

            val loaded = store.loadActivePackage(record.pluginId, hostProfile)
            if (loaded.isFailure) {
                val errMsg = loaded.exceptionOrNull()?.message ?: "Isolated load error"
                out += HostSlotContributionItem(
                    slotId = slotId,
                    record = record,
                    bundle = fallbackBundleForRecord(record),
                    renderResult = PluginRenderResult(ok = false, errorMessage = errMsg),
                    budgetExceeded = false,
                    errorNotice = errMsg
                )
                continue
            }

            val bundle = loaded.getOrThrow()
            val inst = store.loadInstanceState(record.pluginId, record.installationId)
            val caps = record.approvedCapabilities.toSet()
            val renderedRaw = PluginInterpreter.render(
                manifest = bundle.manifest,
                document = bundle.document,
                instanceState = inst,
                approvedCapabilities = caps,
                hostProfile = hostProfile
            )
            val rendered = applyRedactedProjectionsToRenderResult(
                renderResult = renderedRaw,
                approvedCapabilities = caps,
                todayProj = todayProj,
                timeBlockProj = timeBlockProj
            )
            val budgetExceeded = rendered.visibleNodes.size > budget.maxNodesPerPlugin
            val bounded = if (budgetExceeded) {
                rendered.copy(visibleNodes = rendered.visibleNodes.take(budget.maxNodesPerPlugin))
            } else {
                rendered
            }
            out += HostSlotContributionItem(
                slotId = slotId,
                record = record,
                bundle = bundle,
                renderResult = bounded,
                budgetExceeded = budgetExceeded,
                errorNotice = when {
                    !rendered.ok -> rendered.errorMessage ?: "Isolated render failure"
                    budgetExceeded -> "Clipped to ${budget.maxNodesPerPlugin} blocks for slot '$slotId'."
                    else -> null
                }
            )
            if (out.size >= budget.maxActivePlugins) break
        }
        return out
    }

    private fun fallbackBundleForRecord(record: InstalledPluginRecord): PluginPackageBundle {
        return PluginPackageBundle(
            manifest = PluginManifest(
                pluginId = record.pluginId,
                version = record.activeVersion,
                versionCode = record.activeVersionCode,
                tier = record.tier,
                displayName = record.displayName,
                description = record.description,
                provenance = record.provenance,
                targetSlots = record.targetSlots,
                requestedCapabilities = record.approvedCapabilities,
                dataSchemaVersion = record.dataSchemaVersion
            ),
            document = PluginDocument(),
            manifestSha256 = record.manifestSha256
        )
    }

    fun queryFederatedPluginSearch(
        store: IsolatedPluginStore,
        queryText: String,
        limit: Int = 10
    ): List<FederatedPluginSearchHit> {
        val cleanQuery = queryText.trim()
        if (cleanQuery.isBlank()) return emptyList()

        val registry = store.loadRegistrySafe()
        val allHits = mutableListOf<FederatedPluginSearchHit>()

        for (rec in registry.plugins) {
            if (rec.lifecycleState != PluginLifecycleState.ENABLED.id) continue
            if (PluginSlotId.SEARCH_PROVIDER.id !in rec.targetSlots) continue
            if (PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id !in rec.approvedCapabilities ||
                PluginCapability.PLUGIN_STORAGE.id !in rec.approvedCapabilities
            ) {
                continue
            }
            val inst = store.loadInstanceState(rec.pluginId, rec.installationId)
            val hits = PluginTier2SearchEngine.searchRecords(
                recordsByCollection = inst.records,
                options = SearchQueryOptions(queryText = cleanQuery, limit = 5)
            )
            hits.forEach { h ->
                allHits += FederatedPluginSearchHit(
                    pluginId = rec.pluginId,
                    pluginName = rec.displayName,
                    collectionId = h.collectionId,
                    recordId = h.record.id,
                    summary = h.record.summary,
                    snippet = h.matchSnippet,
                    relevanceScore = h.relevanceScore
                )
            }
        }
        return allHits.sortedByDescending { it.relevanceScore }.take(limit.coerceIn(1, 50))
    }
}

class HostCommandBroker {
    private val lock = Any()
    private val timestampsByPlugin = linkedMapOf<String, MutableList<Long>>()
    private val pendingById = linkedMapOf<String, HostCommandProposal>()
    private val forbiddenBrokerKeywords = Regex("(alarm|directboot|room|keystore|pin_lock|backup|sql)", RegexOption.IGNORE_CASE)

    fun stageCommandProposal(
        pluginId: String,
        approvedCapabilities: List<String>,
        commandType: String,
        title: String,
        summary: String,
        targetRoute: String? = null,
        suggestionKind: String? = null,
        suggestionDurationMin: Int? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): HostCommandExecutionOutcome = synchronized(lock) {
        if (forbiddenBrokerKeywords.containsMatchIn(title) ||
            forbiddenBrokerKeywords.containsMatchIn(summary) ||
            forbiddenBrokerKeywords.containsMatchIn(targetRoute.orEmpty())
        ) {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rejected",
                message = "Command targets protected subsystem (alarms, security, PIN, or Room) and is permanently blocked."
            )
        }
        if (commandType == "queue_suggestion" && PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id !in approvedCapabilities) {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rejected",
                message = "Capability plugin.command.queueSuggestion not granted."
            )
        }
        if (commandType == "open_host_route") {
            if (PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id !in approvedCapabilities) {
                return@synchronized HostCommandExecutionOutcome(
                    ok = false,
                    status = "rejected",
                    message = "Capability plugin.command.openHostRoute not granted."
                )
            }
            if (targetRoute.isNullOrBlank() || targetRoute !in ALLOWED_HOST_ROUTES_FOR_BROKER) {
                return@synchronized HostCommandExecutionOutcome(
                    ok = false,
                    status = "rejected",
                    message = "Route '$targetRoute' is outside host-approved safe navigation targets."
                )
            }
        }
        if (commandType != "queue_suggestion" && commandType != "open_host_route") {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rejected",
                message = "Unsupported commandType '$commandType'."
            )
        }

        val recent = timestampsByPlugin.getOrPut(pluginId) { mutableListOf() }
            .filter { ts -> nowEpochMs - ts < HOST_COMMAND_RATE_WINDOW_MS }
            .toMutableList()
        timestampsByPlugin[pluginId] = recent
        if (recent.size >= HOST_COMMAND_RATE_MAX) {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rate_limited",
                message = "Rate limit reached ($HOST_COMMAND_RATE_MAX proposals per 60s) for '$pluginId'."
            )
        }

        val cleanTitle = title.trim().take(80)
        val cleanSummary = summary.trim().take(200)
        if (cleanTitle.isBlank()) {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rejected",
                message = "Command proposal requires a non-blank title."
            )
        }

        val proposal = HostCommandProposal(
            proposalId = "cmd_${pluginId}_${nowEpochMs}_${recent.size + 1}",
            pluginId = pluginId,
            commandType = commandType,
            title = cleanTitle,
            summary = cleanSummary,
            targetRoute = targetRoute,
            suggestionKind = suggestionKind ?: "reflection_prompt",
            suggestionDurationMin = suggestionDurationMin?.let { min(90, max(5, it.toDouble().roundToInt())) },
            createdAtEpochMs = nowEpochMs
        )
        recent += nowEpochMs
        pendingById[proposal.proposalId] = proposal
        HostCommandExecutionOutcome(
            ok = true,
            status = "staged",
            message = "Queued for explicit user confirmation.",
            proposal = proposal
        )
    }

    fun confirmProposal(proposalId: String, confirmed: Boolean): HostCommandExecutionOutcome = synchronized(lock) {
        val existing = pendingById.remove(proposalId)
            ?: return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "rejected",
                message = "Proposal not found or already resolved."
            )
        if (!confirmed) {
            return@synchronized HostCommandExecutionOutcome(
                ok = false,
                status = "cancelled",
                message = "User declined host command proposal.",
                proposal = existing
            )
        }
        val msg = if (existing.commandType == "open_host_route") {
            "Confirmed navigation to '${existing.targetRoute}'."
        } else {
            "Confirmed uncommitted suggestion '${existing.title}'."
        }
        HostCommandExecutionOutcome(
            ok = true,
            status = "applied",
            message = msg,
            proposal = existing
        )
    }

    fun listPendingProposals(): List<HostCommandProposal> = synchronized(lock) {
        pendingById.values.toList()
    }
}
