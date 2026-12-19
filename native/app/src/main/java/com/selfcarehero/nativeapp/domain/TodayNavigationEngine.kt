package com.selfcarehero.nativeapp.domain

import java.util.Locale

/**
 * Pure Kotlin Today command-center derivation and navigation-stack policy.
 * Zero Android dependencies so unit tests execute fast on JVM.
 */
enum class BottomNavGroupId(val id: String) {
    TODAY("today"),
    TIME_BLOCK("timeblocking"),
    GROWTH("growth"),
    INSIGHTS("insights")
}

data class NavDestinationRecord(
    val routeId: String,
    val growthHubId: String? = null
)

data class RouteScreenMeta(
    val title: String,
    val subtitle: String,
    val navGroup: BottomNavGroupId,
    val fallbackBack: NavDestinationRecord
)

data class BackNavigationResolution(
    val target: NavDestinationRecord?,
    val nextHistory: List<NavDestinationRecord>,
    val shouldExitApp: Boolean
)

enum class TodayScheduleStatus {
    ACTIVE,
    UPCOMING,
    RECOVERY_ONLY,
    UNSCHEDULED_ONLY,
    ALL_DONE,
    EMPTY
}

data class TodayQuickStats(
    val activeSystems: Int,
    val openBlocks: Int,
    val completedBlocks: Int,
    val skippedBlocks: Int,
    val dueRecall: Int,
    val mindMapNodes: Int,
    val journalTodayCount: Int,
    val pendingAlerts: Int
)

data class TodayCommandCenterState(
    val todayStr: String,
    val lowEnergyMode: Boolean,
    val dayTimeline: HierarchicalDayTimeline,
    val scheduleStatus: TodayScheduleStatus,
    val primaryBlock: TimelineAgendaEntry?,
    val nowBlock: TimelineAgendaEntry?,
    val nextBlock: TimelineAgendaEntry?,
    val plannedBlocks: List<TimelineAgendaEntry>,
    val recoveryBlocks: List<TimelineAgendaEntry>,
    val remainingRecoveryBlocks: List<TimelineAgendaEntry>,
    val unscheduledBlocks: List<UnscheduledAgendaItem>,
    val completedBlocks: List<UnscheduledAgendaItem>,
    val skippedBlocksCount: Int,
    val dueLearnedItems: List<LearnedItem>,
    val dueRecallCount: Int,
    val rememorizeDueCount: Int,
    val primarySystem: LifeSystem?,
    val primarySystemSummary: SystemStatusSummary?,
    val activeSystemsCount: Int,
    val visibleHabits: List<NodeItem>,
    val visibleHabitsCapped: List<NodeItem>,
    val allHabitsCount: Int,
    val activePillars: List<NodeItem>,
    val stateHeadline: String,
    val stateSubcopy: String,
    val quickStats: TodayQuickStats,
    val nextBestStep: NextBestStepRecommendation = NextBestStepRecommendation(
        title = "Plan today's first block",
        subtitle = "Set a meaningful stone aligned with your peak energy window",
        actionType = "plan",
        isEmberHighlight = true,
        badge = "Open Day"
    )
)

data class NextBestStepRecommendation(
    val title: String,
    val subtitle: String,
    val targetBlock: TimeBlockTask? = null,
    val actionType: String = "focus",
    val isEmberHighlight: Boolean = true,
    val badge: String = "Next Best",
    val reason: String = ""
)

object TodayNavigationEngine {

    private const val MAX_NAV_HISTORY = 16
    private val supportedRouteIds = setOf(
        "today", "timeblocking", "growth", "insights", "reflect", "urge",
        "settings", "reminders", "ai_hub", "plugins", "plugin_editor", "plugin_detail"
    )
    private val supportedGrowthHubIds = setOf(
        "domains", "systems", "things_learned", "roadmap", "mindmap", "body",
        "studio", "lab", "recall", "library", "exploration", "compounding", "virtues", "life_atlas"
    )

    fun normalizeDestination(routeId: String, growthHubId: String? = null): NavDestinationRecord {
        val requestedRoute = routeId.trim().lowercase(Locale.ROOT)
        val canonicalRoute = when (requestedRoute) {
            "timeblock", "time_block" -> "timeblocking"
            "home" -> "today"
            else -> requestedRoute
        }
        val cleanRoute = canonicalRoute.takeIf { it in supportedRouteIds } ?: "today"
        val cleanHub = if (cleanRoute == "growth") {
            growthHubId?.trim()?.lowercase(Locale.ROOT)?.takeIf { it in supportedGrowthHubIds }
        } else {
            null
        }
        return NavDestinationRecord(routeId = cleanRoute, growthHubId = cleanHub)
    }

    fun resolveRouteMeta(routeId: String, growthHubId: String? = null): RouteScreenMeta {
        return when (routeId) {
            "today" -> RouteScreenMeta(
                title = "Cairn",
                subtitle = "Small stones, steady days.",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
            "timeblocking" -> RouteScreenMeta(
                title = "Time Blocking",
                subtitle = "Planned vs actual timeline",
                navGroup = BottomNavGroupId.TIME_BLOCK,
                fallbackBack = NavDestinationRecord("today")
            )
            "growth" -> resolveGrowthHubMeta(growthHubId)
            "insights" -> RouteScreenMeta(
                title = "Insights",
                subtitle = "Progression, balance & adherence",
                navGroup = BottomNavGroupId.INSIGHTS,
                fallbackBack = NavDestinationRecord("today")
            )
            "reflect" -> RouteScreenMeta(
                title = "Reflect & Journal",
                subtitle = "Daily notes, reviews & mood",
                navGroup = BottomNavGroupId.INSIGHTS,
                fallbackBack = NavDestinationRecord("today")
            )
            "urge" -> RouteScreenMeta(
                title = "Urge Surfing",
                subtitle = "Wave timer & calm recovery",
                navGroup = BottomNavGroupId.INSIGHTS,
                fallbackBack = NavDestinationRecord("reflect")
            )
            "reminders" -> RouteScreenMeta(
                title = "Alarms & Reminders",
                subtitle = "Schedules & alarm reliability",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
            "settings" -> RouteScreenMeta(
                title = "Settings",
                subtitle = "Themes, security & backups",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
            "plugins" -> RouteScreenMeta(
                title = "Plugins & Add-ons",
                subtitle = "Offline declarative bundles",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
            "plugin_editor" -> RouteScreenMeta(
                title = "Visual Plugin Builder",
                subtitle = "Drag-and-drop declarative studio",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("plugins")
            )
            "plugin_detail" -> RouteScreenMeta(
                title = "Plugin Runner",
                subtitle = "Isolated offline execution",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("plugins")
            )
            "ai_hub" -> RouteScreenMeta(
                title = "AI Co-Pilot",
                subtitle = "Freefall · OpenSky · Spacedive",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
            else -> RouteScreenMeta(
                title = "Cairn",
                subtitle = "Small stones, steady days.",
                navGroup = BottomNavGroupId.TODAY,
                fallbackBack = NavDestinationRecord("today")
            )
        }
    }

    fun resolveGrowthHubMeta(growthHubId: String?): RouteScreenMeta {
        val (title, subtitle, fallback) = when (growthHubId) {
            "domains" -> Triple(
                "Domains & Skills",
                "Competencies & structured practice",
                NavDestinationRecord("today")
            )
            "systems" -> Triple(
                "Life Systems",
                "Repeatable minimum & recovery plans",
                NavDestinationRecord("today")
            )
            "things_learned" -> Triple(
                "Things I Learned",
                "Wisdom archive & saved notes",
                NavDestinationRecord("growth", "domains")
            )
            "roadmap" -> Triple(
                "Roadmap",
                "Milestones & long-term steps",
                NavDestinationRecord("growth", "domains")
            )
            "mindmap" -> Triple(
                "Mind Map",
                "Pillars, skills & structure",
                NavDestinationRecord("growth", "domains")
            )
            "body" -> Triple(
                "Calisthenics & Body",
                "Workouts, reps & recovery",
                NavDestinationRecord("growth", "domains")
            )
            "studio" -> Triple(
                "Transformation Studio",
                "Long-arc domain cycles",
                NavDestinationRecord("growth", "domains")
            )
            "lab" -> Triple(
                "Progression Lab",
                "Targets & measurable growth",
                NavDestinationRecord("growth", "domains")
            )
            "recall" -> Triple(
                "Feynman Recall",
                "Active recall & teach-back review",
                NavDestinationRecord("today")
            )
            "library" -> Triple(
                "Library",
                "Reading progress & study sessions",
                NavDestinationRecord("growth", "domains")
            )
            "exploration" -> Triple(
                "Explorations",
                "Open questions & sandbox ideas",
                NavDestinationRecord("growth", "domains")
            )
            "compounding" -> Triple(
                "Compounding",
                "Cumulative progress curves",
                NavDestinationRecord("growth", "domains")
            )
            "virtues" -> Triple(
                "Franklin Virtues",
                "13-week focus virtue, golden mean & weekly matrix",
                NavDestinationRecord("growth", "domains")
            )
            "life_atlas" -> Triple(
                "Life Atlas",
                "IRL essentials, metrics, skills & knowledge in one hub",
                NavDestinationRecord("today")
            )
            else -> Triple(
                "Growth",
                "Repeatable systems, skills & recall",
                NavDestinationRecord("today")
            )
        }
        return RouteScreenMeta(
            title = title,
            subtitle = subtitle,
            navGroup = BottomNavGroupId.GROWTH,
            fallbackBack = fallback
        )
    }

    /**
     * Settings and Alarms & Reminders sit outside the 4 primary bottom-nav groups
     * so Home never falsely stays highlighted while browsing settings or alerts.
     */
    fun resolveBottomNavGroup(routeId: String): BottomNavGroupId? {
        val canonicalRoute = normalizeDestination(routeId).routeId
        if (canonicalRoute in setOf("settings", "reminders", "ai_hub", "plugins", "plugin_editor", "plugin_detail")) {
            return null
        }
        return resolveRouteMeta(canonicalRoute, null).navGroup
    }

    fun pushNavHistory(
        history: List<NavDestinationRecord>,
        from: NavDestinationRecord,
        to: NavDestinationRecord
    ): List<NavDestinationRecord> {
        val normFrom = normalizeDestination(from.routeId, from.growthHubId)
        val normTo = normalizeDestination(to.routeId, to.growthHubId)
        if (normFrom == normTo) return history
        if (normTo.routeId == "today") return emptyList()
        val appended = if (history.lastOrNull() == normFrom) history else history + normFrom
        return if (appended.size <= MAX_NAV_HISTORY) appended else appended.takeLast(MAX_NAV_HISTORY)
    }

    fun resolveBackDestination(
        history: List<NavDestinationRecord>,
        current: NavDestinationRecord
    ): BackNavigationResolution {
        val normCurrent = normalizeDestination(current.routeId, current.growthHubId)
        if (normCurrent.routeId == "today") {
            return BackNavigationResolution(
                target = null,
                nextHistory = emptyList(),
                shouldExitApp = true
            )
        }
        val mutable = history.toMutableList()
        while (mutable.isNotEmpty()) {
            val candidate = normalizeDestination(mutable.last().routeId, mutable.last().growthHubId)
            mutable.removeAt(mutable.lastIndex)
            if (candidate != normCurrent) {
                return BackNavigationResolution(
                    target = candidate,
                    nextHistory = mutable.toList(),
                    shouldExitApp = false
                )
            }
        }
        val fallback = resolveRouteMeta(normCurrent.routeId, normCurrent.growthHubId).fallbackBack
        val resolvedFallback = if (fallback != normCurrent) fallback else NavDestinationRecord("today")
        return BackNavigationResolution(
            target = resolvedFallback,
            nextHistory = emptyList(),
            shouldExitApp = false
        )
    }

    fun getBackButtonLabel(target: NavDestinationRecord?): String {
        if (target == null || target.routeId == "today") return "Back to Home"
        val meta = resolveRouteMeta(target.routeId, target.growthHubId)
        return "Back to ${meta.title}"
    }

    fun serializeNavHistory(history: List<NavDestinationRecord>): String {
        return history.joinToString(separator = "\n") { rec ->
            "${rec.routeId}|${rec.growthHubId.orEmpty()}"
        }
    }

    fun deserializeNavHistory(raw: String): List<NavDestinationRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map(String::trim)
            .filter(String::isNotBlank)
            .mapNotNull { line ->
                val separator = line.indexOf('|')
                if (separator != line.lastIndexOf('|')) return@mapNotNull null
                val route = if (separator < 0) line else line.substring(0, separator).trim()
                val hub = if (separator < 0) null else line.substring(separator + 1).trim().ifBlank { null }
                val normalized = normalizeDestination(route, hub)
                val requestedRoute = route.lowercase(Locale.ROOT)
                val isKnownRoute = requestedRoute in supportedRouteIds || requestedRoute in setOf("timeblock", "time_block", "home")
                if (!isKnownRoute || normalized.routeId == "today" && requestedRoute !in setOf("today", "home")) {
                    null
                } else {
                    normalized
                }
            }
            .toList()
            .takeLast(MAX_NAV_HISTORY)
    }

    fun buildTodayCommandCenterState(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        nowMs: Long = System.currentTimeMillis(),
        activeAlertsCount: Int? = null
    ): TodayCommandCenterState {
        val lowEnergyMode = state.lowEnergyMode || state.mvdModeEnabled == true
        val tbTasks = TimeBlockingEngine.syncTimeBlockingFromAppState(state).tasks
        val dayTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = tbTasks,
            selectedDate = todayStr,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            lowEnergyMode = lowEnergyMode
        )

        val focal = dayTimeline.focalBlock
        val recoveryBlocks = dayTimeline.recoveryBlocks
        val unscheduledBlocks = dayTimeline.unscheduledBlocks
        val completedBlocks = dayTimeline.archiveBlocks.filter {
            it.derived.canonicalState == CanonicalBlockState.COMPLETED
        }
        val skippedBlocksCount = dayTimeline.archiveBlocks.count {
            it.derived.canonicalState == CanonicalBlockState.SKIPPED
        }

        val runningTimer = state.activeTimeBlockTimer?.takeIf { it.phase != "ended" }
        val runningTimerBlock = runningTimer?.linkedBlockId?.let { linkedId ->
            dayTimeline.timelineEntries.firstOrNull { it.block.id == linkedId }
                ?: tbTasks.firstOrNull { it.id == linkedId }?.let { rawBlock ->
                    val derived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
                        task = rawBlock,
                        todayStr = todayStr,
                        selectedDate = todayStr,
                        nowMinutes = nowMinutes
                    )
                    TimelineAgendaEntry(
                        block = rawBlock,
                        derived = derived,
                        period = TimeBlockLifecycleEngine.getDayPeriodForMinute(derived.startMinute),
                        gapBeforeMinutes = 0,
                        gapStartTime = null
                    )
                }
        }

        val scheduleStatus: TodayScheduleStatus
        val primaryBlock: TimelineAgendaEntry?

        when {
            runningTimerBlock != null -> {
                scheduleStatus = TodayScheduleStatus.ACTIVE
                primaryBlock = runningTimerBlock
            }
            focal != null && focal.derived.canonicalState == CanonicalBlockState.ACTIVE -> {
                scheduleStatus = TodayScheduleStatus.ACTIVE
                primaryBlock = focal
            }
            focal != null && focal.derived.canonicalState == CanonicalBlockState.SCHEDULED -> {
                scheduleStatus = TodayScheduleStatus.UPCOMING
                primaryBlock = focal
            }
            recoveryBlocks.isNotEmpty() -> {
                scheduleStatus = TodayScheduleStatus.RECOVERY_ONLY
                primaryBlock = recoveryBlocks.first()
            }
            unscheduledBlocks.isNotEmpty() -> {
                scheduleStatus = TodayScheduleStatus.UNSCHEDULED_ONLY
                primaryBlock = null
            }
            dayTimeline.archiveBlocks.isNotEmpty() -> {
                scheduleStatus = TodayScheduleStatus.ALL_DONE
                primaryBlock = null
            }
            else -> {
                scheduleStatus = TodayScheduleStatus.EMPTY
                primaryBlock = null
            }
        }

        val nowBlock: TimelineAgendaEntry? = if (scheduleStatus == TodayScheduleStatus.ACTIVE) {
            primaryBlock
        } else {
            null
        }

        val nextBlock: TimelineAgendaEntry? = when {
            nowBlock != null -> {
                dayTimeline.timelineEntries.firstOrNull { entry ->
                    entry.block.id != nowBlock.block.id &&
                        entry.derived.canonicalState == CanonicalBlockState.SCHEDULED
                }
            }
            scheduleStatus == TodayScheduleStatus.UPCOMING -> primaryBlock
            else -> null
        }

        val excludedIds = buildSet {
            nowBlock?.let { add(it.block.id) }
            nextBlock?.let { add(it.block.id) }
        }
        val plannedBlocks = dayTimeline.timelineEntries.filter { entry ->
            entry.derived.canonicalState == CanonicalBlockState.SCHEDULED &&
                entry.block.id !in excludedIds
        }

        val remainingRecoveryBlocks = if (
            scheduleStatus == TodayScheduleStatus.RECOVERY_ONLY && primaryBlock != null
        ) {
            recoveryBlocks.filterNot { it.block.id == primaryBlock.block.id }
        } else {
            recoveryBlocks
        }

        val dueLearnedItems = SpacedRepetitionEngine.getDueLearnedItems(
            state.learnedItems.orEmpty(),
            todayStr
        )
        val feynmanDeck = FeynmanEngine.buildFeynmanTopicDeck(
            learnedItems = state.learnedItems.orEmpty(),
            learnStack = state.learnStack,
            recallAttempts = state.recallAttempts.orEmpty(),
            localDateStr = todayStr
        )
        val dueRecallCount = feynmanDeck.count { it.isDue }
        val rememorizeDueCount = state.nodes.count {
            it.rememorize?.enabled == true && it.rememorize.nextDue <= nowMs
        }

        val systems = state.systems.orEmpty()
        val nowTimeStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes)
        val summaries = LifeSystemEngine.computeAllSystemSummaries(
            systems = systems,
            state = state,
            targetDateStr = todayStr,
            isLowEnergy = lowEnergyMode,
            isMvd = state.mvdModeEnabled == true,
            currentTime = nowTimeStr
        )
        val primarySystem = LifeSystemEngine.selectTodaysSystemWithPausedFallback(
            systems = systems,
            summaries = summaries,
            targetDateStr = todayStr
        )
        val primarySystemSummary = primarySystem?.let { summaries[it.id] }
        val activeSystemsCount = systems.count { it.status == "active" }

        val activePillars = state.nodes.filter { it.p == "0" && it.isArchived != true }
        val allHabitsCount = state.nodes.count { it.p != "0" && it.isArchived != true }
        val visibleHabits = XpAndStreakEngine.getVisibleHabitsForMode(state)
        val visibleHabitsCapped = if (lowEnergyMode) visibleHabits.take(3) else visibleHabits

        val pendingAdvanced = state.advancedReminders.orEmpty().count { it.status == "pending" }
        val pendingAlerts = if (activeAlertsCount != null) {
            maxOf(activeAlertsCount, pendingAdvanced)
        } else {
            pendingAdvanced
        }
        val journalTodayCount = state.jr.count { it.d == todayStr }
        val mindMapNodes = state.nodes.count { it.isArchived != true }

        val (headline, subcopy) = buildAdaptiveCopy(
            lowEnergyMode = lowEnergyMode,
            scheduleStatus = scheduleStatus,
            nowBlock = nowBlock,
            nextBlock = nextBlock,
            recoveryBlocks = recoveryBlocks,
            unscheduledCount = unscheduledBlocks.size,
            completedCount = completedBlocks.size,
            dueRecallCount = dueRecallCount
        )

        val nextBestStep: NextBestStepRecommendation = when {
            runningTimer != null -> {
                val activeTitle = runningTimerBlock?.block?.title ?: runningTimer.title.ifBlank { "Focus Session" }
                val isPausedTimer = runningTimer.phase == "paused" || runningTimerBlock?.derived?.isPaused == true
                NextBestStepRecommendation(
                    title = activeTitle,
                    subtitle = runningTimerBlock?.let { "Timer active · Window ${it.derived.timeRangeLabel}" }
                        ?: "Persisted focus timer running (${runningTimer.targetWorkSeconds / 60}m)",
                    targetBlock = runningTimerBlock?.block,
                    actionType = if (isPausedTimer) "resume" else "focus",
                    isEmberHighlight = true,
                    badge = if (isPausedTimer) "Paused" else "In Progress",
                    reason = if (isPausedTimer) "Paused gently — resume whenever you're ready." else "Already in motion — keep this stone as your single focus."
                )
            }
            nowBlock != null -> NextBestStepRecommendation(
                title = nowBlock.block.title,
                subtitle = "Current window (${nowBlock.derived.timeRangeLabel}) · ${nowBlock.derived.durationMinutes}m",
                targetBlock = nowBlock.block,
                actionType = if (nowBlock.derived.isPaused) "resume" else "focus",
                isEmberHighlight = true,
                badge = "In Progress",
                reason = if (nowBlock.derived.isPaused) "Paused mid-block — pick back up or adjust cleanly." else "Scheduled right now in your active window."
            )
            recoveryBlocks.isNotEmpty() -> {
                val recBlock = recoveryBlocks.first()
                NextBestStepRecommendation(
                    title = recBlock.block.title,
                    subtitle = "Planned ${recBlock.derived.timeRangeLabel} · Shrink to 15m or move to next slot",
                    targetBlock = recBlock.block,
                    actionType = "recover15m",
                    isEmberHighlight = false,
                    badge = "Recover 15m",
                    reason = "Earlier window passed — calm reset without pushing later blocks."
                )
            }
            nextBlock != null -> NextBestStepRecommendation(
                title = nextBlock.block.title,
                subtitle = "Scheduled for ${nextBlock.block.scheduledTime} (${nextBlock.derived.durationMinutes}m)",
                targetBlock = nextBlock.block,
                actionType = "start",
                isEmberHighlight = true,
                badge = "Next Best",
                reason = if (lowEnergyMode) "Essential anchor ready when you have capacity." else "Next chronological stone aligned with today's flow."
            )
            unscheduledBlocks.isNotEmpty() -> {
                val poolBlock = unscheduledBlocks.first()
                NextBestStepRecommendation(
                    title = poolBlock.block.title,
                    subtitle = "${poolBlock.derived.durationMinutes}m flexible block waiting · Auto-fit to open window",
                    targetBlock = poolBlock.block,
                    actionType = "next_slot",
                    isEmberHighlight = false,
                    badge = "Unscheduled",
                    reason = "Timeline is clear ahead — drop this flexible block into an open gap."
                )
            }
            scheduleStatus == TodayScheduleStatus.ALL_DONE -> NextBestStepRecommendation(
                title = "Day schedule clear",
                subtitle = "All ${completedBlocks.size} planned block${if (completedBlocks.size == 1) "" else "s"} completed · Enjoy open space or add an extra stone",
                targetBlock = null,
                actionType = "plan",
                isEmberHighlight = false,
                badge = "Complete",
                reason = "Every planned block is resolved for today."
            )
            else -> NextBestStepRecommendation(
                title = "Plan today's first block",
                subtitle = "Set a meaningful stone aligned with your peak energy window",
                targetBlock = null,
                actionType = "plan",
                isEmberHighlight = true,
                badge = "Open Day",
                reason = "Your horizon is completely open today."
            )
        }

        return TodayCommandCenterState(
            todayStr = todayStr,
            lowEnergyMode = lowEnergyMode,
            dayTimeline = dayTimeline,
            scheduleStatus = scheduleStatus,
            primaryBlock = primaryBlock,
            nowBlock = nowBlock,
            nextBlock = nextBlock,
            plannedBlocks = plannedBlocks,
            recoveryBlocks = recoveryBlocks,
            remainingRecoveryBlocks = remainingRecoveryBlocks,
            unscheduledBlocks = unscheduledBlocks,
            completedBlocks = completedBlocks,
            skippedBlocksCount = skippedBlocksCount,
            dueLearnedItems = dueLearnedItems,
            dueRecallCount = dueRecallCount,
            rememorizeDueCount = rememorizeDueCount,
            primarySystem = primarySystem,
            primarySystemSummary = primarySystemSummary,
            activeSystemsCount = activeSystemsCount,
            visibleHabits = visibleHabits,
            visibleHabitsCapped = visibleHabitsCapped,
            allHabitsCount = allHabitsCount,
            activePillars = activePillars,
            stateHeadline = headline,
            stateSubcopy = subcopy,
            quickStats = TodayQuickStats(
                activeSystems = activeSystemsCount,
                openBlocks = dayTimeline.counts.totalActionable,
                completedBlocks = completedBlocks.size,
                skippedBlocks = skippedBlocksCount,
                dueRecall = dueRecallCount,
                mindMapNodes = mindMapNodes,
                journalTodayCount = journalTodayCount,
                pendingAlerts = pendingAlerts
            ),
            nextBestStep = nextBestStep
        )
    }

    private fun buildAdaptiveCopy(
        lowEnergyMode: Boolean,
        scheduleStatus: TodayScheduleStatus,
        nowBlock: TimelineAgendaEntry?,
        nextBlock: TimelineAgendaEntry?,
        recoveryBlocks: List<TimelineAgendaEntry>,
        unscheduledCount: Int,
        completedCount: Int,
        dueRecallCount: Int
    ): Pair<String, String> {
        if (lowEnergyMode) {
            val lead = when {
                nowBlock != null -> "Active now: ${nowBlock.block.title}."
                nextBlock != null -> "Next small stone: ${nextBlock.block.title} at ${nextBlock.block.scheduledTime}."
                else -> "Keep today gentle — only essential stones are surfaced."
            }
            return "Low-Energy Mode" to lead
        }

        return when (scheduleStatus) {
            TodayScheduleStatus.ACTIVE -> {
                val range = nowBlock?.derived?.timeRangeLabel.orEmpty()
                val title = nowBlock?.block?.title ?: "Active block"
                "In progress: $title" to if (range.isNotBlank()) "Current block window ($range)." else "Focus on this stone first."
            }
            TodayScheduleStatus.UPCOMING -> {
                val b = nextBlock?.block
                "Up next at ${b?.scheduledTime.orEmpty()}: ${b?.title.orEmpty()}" to
                    if (recoveryBlocks.isNotEmpty()) {
                        "${recoveryBlocks.size} earlier block${if (recoveryBlocks.size == 1) "" else "s"} waiting for a calm reschedule."
                    } else {
                        "Clear next step ready whenever you want to begin."
                    }
            }
            TodayScheduleStatus.RECOVERY_ONLY -> {
                val count = recoveryBlocks.size
                "$count block${if (count == 1) "" else "s"} ready for recovery" to
                    "Shrink to a 15-minute step or drop into your next open slot."
            }
            TodayScheduleStatus.UNSCHEDULED_ONLY -> {
                "$unscheduledCount unscheduled block${if (unscheduledCount == 1) "" else "s"} waiting" to
                    "Place one into your next open slot when capacity opens up."
            }
            TodayScheduleStatus.ALL_DONE -> {
                val recallNote = if (dueRecallCount > 0) " $dueRecallCount recall topic${if (dueRecallCount == 1) "" else "s"} due if you have energy." else ""
                "All $completedCount scheduled block${if (completedCount == 1) "" else "s"} completed" to
                    "Steady day — enjoy the space you earned.$recallNote"
            }
            TodayScheduleStatus.EMPTY -> {
                "Nothing stacked yet" to
                    "Add one small stone — a repeatable system with a minimum step for heavy days"
            }
        }
    }
}
