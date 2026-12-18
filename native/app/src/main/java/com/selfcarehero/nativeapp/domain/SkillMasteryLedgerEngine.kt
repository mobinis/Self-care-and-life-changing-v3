package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class SkillFreshnessState(val badgeLabel: String) {
    MASTERED("Mastered"),
    PRACTICING("Practicing"),
    DUE_RECALL("Due"),
    NEEDS_REVIEW("Needs review"),
    STALE("Stale"),
    NEW("New")
}

data class SkillRelationBadge(
    val nodeId: String,
    val title: String,
    val relationLabel: String
)

data class SkillSyncSummary(
    val linkedTimeBlocks: List<TimeBlockTask> = emptyList(),
    val upcomingTimeBlock: TimeBlockTask? = null,
    val nextTimeBlockLabel: String = "No blocks scheduled",
    val linkedHabits: List<NodeItem> = emptyList(),
    val primaryHabitTitle: String? = null,
    val primaryHabitStreakDays: Int = 0,
    val linkedRoadmapGoals: List<RoadmapGoal> = emptyList(),
    val primaryGoalTitle: String? = null,
    val primaryGoalProgressLabel: String = "Link a roadmap goal",
    val linkedRecallItems: List<LearnedItem> = emptyList(),
    val dueRecallCount: Int = 0,
    val linkedBooks: List<BookResourceItem> = emptyList(),
    val linkedVideos: List<VideoResourceItem> = emptyList(),
    val linkedJournalEntries: List<JournalEntry> = emptyList(),
    val prerequisites: List<SkillRelationBadge> = emptyList(),
    val unlocks: List<SkillRelationBadge> = emptyList()
) {
    val libraryAndJournalCount: Int
        get() = linkedBooks.size + linkedVideos.size + linkedJournalEntries.size

    fun compactSummaryLine(): String {
        val parts = mutableListOf<String>()
        if (linkedTimeBlocks.isNotEmpty()) {
            val w = if (linkedTimeBlocks.size == 1) "block" else "blocks"
            parts += "${linkedTimeBlocks.size} $w"
        }
        if (linkedHabits.isNotEmpty()) {
            val w = if (linkedHabits.size == 1) "habit" else "habits"
            parts += "${linkedHabits.size} $w"
        }
        if (dueRecallCount > 0) {
            parts += "$dueRecallCount recall due"
        } else if (linkedRoadmapGoals.isNotEmpty()) {
            val w = if (linkedRoadmapGoals.size == 1) "goal" else "goals"
            parts += "${linkedRoadmapGoals.size} $w"
        } else if (libraryAndJournalCount > 0) {
            parts += "$libraryAndJournalCount notes"
        }
        return if (parts.isEmpty()) "Ready to link across Cairn" else parts.joinToString(" · ")
    }
}

data class SubSkillLedgerEntry(
    val node: NodeItem,
    val effectiveMastery: Int, // 0..10
    val masteryPercent: Int, // 0..100
    val stageLabel: String,
    val freshness: SkillFreshnessState,
    val statusLabel: String,
    val daysSincePracticed: Int?,
    val practiceMinutes: Int,
    val practiceHoursLabel: String,
    val microDrillPrompt: String,
    val microDrillMinutes: Int,
    val dueRecallCount: Int,
    val isCompletedToday: Boolean
)

data class SkillLedgerEntry(
    val node: NodeItem,
    val pillarId: String,
    val pillarName: String,
    val effectiveMastery: Int, // auto-rolled up if subSkills non-empty, else manual 0..10
    val masteryPercent: Int, // 0..100
    val isAutoRolledUp: Boolean,
    val stageLabel: String,
    val freshness: SkillFreshnessState,
    val daysSincePracticed: Int?,
    val lastPracticedLabel: String,
    val totalPracticeMinutes: Int,
    val practiceHoursLabel: String,
    val subSkills: List<SubSkillLedgerEntry>,
    val sync: SkillSyncSummary
)

data class PillarLedgerGroup(
    val pillar: NodeItem,
    val skills: List<SkillLedgerEntry>,
    val averageMasteryPercent: Int,
    val totalSubSkillsCount: Int,
    val staleOrDueCount: Int
)

data class ActiveSkillFocusRecommendation(
    val targetNodeId: String,
    val workspaceSkillId: String,
    val title: String,
    val subtitle: String,
    val drillPrompt: String,
    val suggestedMinutes: Int,
    val reasonTag: String
)

data class SkillMasteryLedgerState(
    val pillars: List<PillarLedgerGroup>,
    val totalActiveSkills: Int,
    val totalSubSkills: Int,
    val staleOrDueCount: Int,
    val activeFocus: ActiveSkillFocusRecommendation?,
    val lowEnergyMode: Boolean
)

data class PracticeLogResult(
    val nextState: AppState,
    val updatedNode: NodeItem,
    val rolledUpParentMastery: Int?,
    val xpAwarded: Int,
    val summaryToast: String
)

/**
 * Pure Kotlin domain engine for the redesigned Skill & Sub-Skill Management System
 * (Option B Mastery Ledger + Option D Skill Workspace) synchronized across the whole app.
 */
object SkillMasteryLedgerEngine {

    private val IMPORTANCE_WEIGHT = mapOf(
        "critical" to 1.4,
        "high" to 1.2,
        "medium" to 1.0,
        "low" to 0.8
    )

    fun formatPracticeHours(totalMinutes: Int): String {
        val safe = max(0, totalMinutes)
        if (safe == 0) return "0m"
        if (safe < 60) return "${safe}m"
        val tenths = ((safe / 60.0) * 10.0).roundToInt()
        val whole = tenths / 10
        val frac = tenths % 10
        return if (frac == 0) "${whole}h" else "${whole}.${frac}h"
    }

    fun daysBetweenSafe(fromDateStr: String?, toDateStr: String): Int? {
        if (fromDateStr.isNullOrBlank()) return null
        return try {
            val from = LocalDate.parse(fromDateStr.take(10))
            val to = LocalDate.parse(toDateStr.take(10))
            ChronoUnit.DAYS.between(from, to).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            null
        }
    }

    fun formatLastPracticedLabel(daysSince: Int?): String {
        return when {
            daysSince == null -> "Not logged yet"
            daysSince == 0 -> "Practiced today"
            daysSince == 1 -> "Last practiced yesterday"
            else -> "Last practiced ${daysSince}d ago"
        }
    }

    /**
     * Computes effective mastery (0..10) for a node:
     * - If it has active direct children (sub-skills), rolls up their mastery via importance-weighted average.
     * - Otherwise uses the node's own masteryLevel (defaulting to 3 if unset).
     */
    fun computeEffectiveMastery(
        node: NodeItem,
        childrenByParent: Map<String, List<NodeItem>>,
        visited: Set<String> = emptySet()
    ): Pair<Int, Boolean> {
        if (node.id in visited) {
            return (node.masteryLevel ?: 3).coerceIn(0, 10) to false
        }
        val activeChildren = childrenByParent[node.id].orEmpty().filter { it.isArchived != true }
        if (activeChildren.isEmpty()) {
            return (node.masteryLevel ?: 3).coerceIn(0, 10) to false
        }
        var weightedSum = 0.0
        var totalWeight = 0.0
        val nextVisited = visited + node.id
        activeChildren.forEach { child ->
            val (childMastery, _) = computeEffectiveMastery(child, childrenByParent, nextVisited)
            val w = IMPORTANCE_WEIGHT[child.importance.lowercase()] ?: 1.0
            weightedSum += childMastery * w
            totalWeight += w
        }
        val rolled = if (totalWeight > 0.0) (weightedSum / totalWeight).roundToInt().coerceIn(0, 10) else 0
        return rolled to true
    }

    /**
     * Bottom-up recalculation of parent skill masteryLevel from sub-skills so every screen
     * in the app reads consistent rolled-up mastery values.
     */
    fun recomputeParentMasteryRollups(nodes: List<NodeItem>): List<NodeItem> {
        val activeByParent = nodes.filter { it.isArchived != true }.groupBy { it.p }
        return nodes.map { node ->
            if (node.p == "0" || node.isArchived == true) {
                node
            } else {
                val (rolled, hasChildren) = computeEffectiveMastery(node, activeByParent)
                if (hasChildren) {
                    val autoStage = when {
                        rolled >= 9 -> "mastered"
                        rolled >= 4 -> "practicing"
                        else -> "learning"
                    }
                    node.copy(
                        masteryLevel = rolled,
                        skillStage = node.skillStage ?: autoStage
                    )
                } else {
                    node
                }
            }
        }
    }

    fun resolveStageLabel(node: NodeItem, effectiveMastery: Int): String {
        val explicit = node.skillStage?.lowercase()?.trim()
        return when (explicit) {
            "mastered" -> "Mastered"
            "practicing" -> "Practicing"
            "learning" -> "Learning"
            else -> when {
                effectiveMastery >= 9 -> "Mastered"
                effectiveMastery >= 4 -> "Practicing"
                else -> "Learning"
            }
        }
    }

    fun collectDescendantIds(
        rootId: String,
        childrenByParent: Map<String, List<NodeItem>>
    ): Set<String> {
        val result = linkedSetOf(rootId)
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            childrenByParent[cur].orEmpty().forEach { child ->
                if (child.isArchived != true && result.add(child.id)) {
                    queue.add(child.id)
                }
            }
        }
        return result
    }

    private fun computeNodePracticeMinutes(
        node: NodeItem,
        eventsByNode: Map<String, List<EventRecord>>,
        blocksByEntityId: Map<String, List<TimeBlockTask>>
    ): Int {
        val explicit = node.practiceMinutesTotal ?: 0
        val completedBlockMins = blocksByEntityId[node.id].orEmpty()
            .filter { it.completed }
            .sumOf { max(0, it.actualDurationMinutes) }
        val eventFallbackMins = if (explicit > 0) {
            0
        } else {
            eventsByNode[node.id].orEmpty().sumOf { max(1, it.c) * 15 }
        }
        return explicit + completedBlockMins + eventFallbackMins
    }

    private fun computeLatestPracticedDate(
        node: NodeItem,
        subtreeIds: Set<String>,
        allNodesById: Map<String, NodeItem>,
        eventsByNode: Map<String, List<EventRecord>>,
        blocksByEntityId: Map<String, List<TimeBlockTask>>
    ): String? {
        val candidates = mutableListOf<String>()
        subtreeIds.forEach { id ->
            allNodesById[id]?.lastPracticedDate?.takeIf { it.length >= 10 }?.let { candidates += it.take(10) }
            eventsByNode[id].orEmpty().forEach { ev ->
                if (ev.d.length >= 10) candidates += ev.d.take(10)
            }
            blocksByEntityId[id].orEmpty().forEach { blk ->
                if (blk.completed && blk.date.length >= 10) candidates += blk.date.take(10)
            }
        }
        return candidates.maxOrNull()
    }

    private fun computeFreshness(
        node: NodeItem,
        effectiveMastery: Int,
        daysSincePracticed: Int?,
        dueRecallCount: Int,
        todayEpochMs: Long
    ): Pair<SkillFreshnessState, String> {
        val rememorizeDue = node.rememorize?.let { cfg ->
            cfg.enabled && cfg.nextDue > 0L && cfg.nextDue <= todayEpochMs
        } == true

        if (dueRecallCount > 0 || rememorizeDue) {
            return SkillFreshnessState.DUE_RECALL to "Due"
        }

        val staleThresholdDays = when {
            effectiveMastery >= 9 -> 21
            effectiveMastery >= 6 -> 10
            else -> 6
        }

        if (daysSincePracticed != null && daysSincePracticed >= staleThresholdDays) {
            return if (effectiveMastery >= 7) {
                SkillFreshnessState.NEEDS_REVIEW to "Needs review · ${daysSincePracticed}d"
            } else {
                SkillFreshnessState.STALE to "Stale · ${daysSincePracticed}d"
            }
        }

        if (effectiveMastery >= 9 || node.skillStage.equals("mastered", ignoreCase = true)) {
            return SkillFreshnessState.MASTERED to "Mastered"
        }

        if (daysSincePracticed == null && effectiveMastery <= 2) {
            val drillMins = (node.microDrillMinutes ?: 15).coerceIn(5, 60)
            return SkillFreshnessState.NEW to "Next drill · ${drillMins}m"
        }

        val stage = resolveStageLabel(node, effectiveMastery)
        return SkillFreshnessState.PRACTICING to stage
    }

    private fun computeHabitStreakDays(
        habitId: String,
        eventsByNode: Map<String, List<EventRecord>>,
        todayStr: String
    ): Int {
        val dates = eventsByNode[habitId].orEmpty()
            .filter { it.c > 0 && it.d.length >= 10 }
            .map { it.d.take(10) }
            .toSet()
        if (dates.isEmpty()) return 0
        var streak = 0
        var cursor = try {
            LocalDate.parse(todayStr.take(10))
        } catch (_: Exception) {
            return 0
        }
        if (cursor.toString() !in dates) {
            cursor = cursor.minusDays(1)
        }
        while (cursor.toString() in dates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun formatUpcomingBlockLabel(block: TimeBlockTask, todayStr: String): String {
        val tomorrowStr = DateTimeUtils.getTomorrowStr(todayStr)
        val dayPrefix = when (block.date) {
            todayStr -> "Today"
            tomorrowStr -> "Tomorrow"
            else -> UnifiedAgendaAndHorizonEngine.formatFriendlyDate(block.date)
        }
        val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(block)
        val timeLabel = if (block.scheduledTime.isNotBlank()) {
            val mins = DateTimeUtils.parseTimeMinutes(block.scheduledTime)
            val h24 = (mins / 60).coerceIn(0, 23)
            val m = mins % 60
            val ampm = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            "$h12:%02d $ampm".format(java.util.Locale.US, m)
        } else {
            "Flexible"
        }
        return "$dayPrefix $timeLabel (${dur}m)"
    }

    private fun matchesSkillKeyword(text: String, keywords: List<String>): Boolean {
        if (text.isBlank() || keywords.isEmpty()) return false
        val lower = text.lowercase()
        return keywords.any { kw -> kw.length >= 4 && lower.contains(kw) }
    }

    private fun buildSyncSummary(
        skill: NodeItem,
        subtreeIds: Set<String>,
        subtreeNodes: List<NodeItem>,
        appState: AppState,
        allTimeBlocks: List<TimeBlockTask>,
        allNodesById: Map<String, NodeItem>,
        eventsByNode: Map<String, List<EventRecord>>,
        todayStr: String
    ): SkillSyncSummary {
        val keywords = subtreeNodes
            .map { it.n.trim().lowercase() }
            .filter { it.length >= 4 }
            .distinct()

        // 1. Linked Time Blocks
        val linkedBlocks = allTimeBlocks.filter { blk ->
            blk.status != "cancelled" && blk.status != "retired" && (
                blk.linkedEntityId in subtreeIds ||
                    blk.id == skill.linkedTimeBlockId ||
                    subtreeNodes.any { it.linkedTimeBlockId == blk.id } ||
                    matchesSkillKeyword(blk.title, keywords)
                )
        }.sortedWith(compareBy<TimeBlockTask> { it.date }.thenBy { it.scheduledTime })

        val upcomingBlock = linkedBlocks.firstOrNull { !it.completed && it.date >= todayStr }
            ?: linkedBlocks.firstOrNull { !it.completed }
        val nextTimeBlockLabel = upcomingBlock?.let { formatUpcomingBlockLabel(it, todayStr) }
            ?: if (linkedBlocks.isNotEmpty()) "${linkedBlocks.size} logged · schedule next" else "No blocks scheduled"

        // 2. Linked Habits (children with nature == "habit" or self if habit)
        val linkedHabits = subtreeNodes.filter { it.nature.equals("habit", ignoreCase = true) }
        val primaryHabit = linkedHabits.firstOrNull()
        val primaryHabitStreak = primaryHabit?.let { computeHabitStreakDays(it.id, eventsByNode, todayStr) } ?: 0

        // 3. Linked Roadmap Goals
        val explicitGoalIds = subtreeNodes.mapNotNull { it.linkedGoalId }.toSet()
        val linkedGoals = appState.roadmapGoals.filter { goal ->
            goal.id in explicitGoalIds ||
                goal.linkedSkillId in subtreeIds ||
                matchesSkillKeyword(goal.title, keywords)
        }
        val primaryGoal = linkedGoals.firstOrNull()
        val primaryGoalProgressLabel = if (primaryGoal != null) {
            val steps = appState.roadmapSteps.filter { it.goalId == primaryGoal.id && it.isArchived != true }
            val done = steps.count { it.isCompleted }
            if (steps.isNotEmpty()) "$done of ${steps.size} milestones" else primaryGoal.status.replaceFirstChar { it.uppercase() }
        } else {
            "Tap to link a goal"
        }

        // 4. Linked Recall Items (Feynman / Things Learned)
        val linkedRecall = appState.learnedItems.orEmpty().filter { item ->
            item.tags.any { tag -> tag in subtreeIds || matchesSkillKeyword(tag, keywords) } ||
                matchesSkillKeyword(item.title, keywords) ||
                matchesSkillKeyword(item.sourceTitle.orEmpty(), keywords)
        }
        val dueRecallCount = linkedRecall.count { item ->
            item.nextReviewDate.isNotBlank() && item.nextReviewDate <= todayStr
        }

        // 5. Linked Library Books, Videos & Journal Entries
        val explicitResourceIds = subtreeNodes.flatMap { it.linkedResourceIds.orEmpty() }.toSet()
        val linkedBooks = appState.bookResources.filter { b ->
            b.id in explicitResourceIds ||
                b.linkedSkillId in subtreeIds ||
                matchesSkillKeyword(b.title, keywords)
        }
        val linkedVideos = appState.videoResources.filter { v ->
            v.id in explicitResourceIds ||
                v.linkedSkillId in subtreeIds ||
                matchesSkillKeyword(v.title, keywords)
        }
        val linkedJournal = appState.jr.filter { j ->
            matchesSkillKeyword(j.t, keywords) || j.g.any { matchesSkillKeyword(it, keywords) }
        }

        // 6. Prerequisites & Unlocks from habitStacks
        val prereqs = appState.habitStacks
            .filter { it.followUpHabitId in subtreeIds && it.triggerHabitId !in subtreeIds }
            .mapNotNull { link ->
                allNodesById[link.triggerHabitId]?.takeIf { it.isArchived != true }?.let { src ->
                    SkillRelationBadge(
                        nodeId = src.id,
                        title = src.n,
                        relationLabel = link.promptMessage.ifBlank { "Builds on" }
                    )
                }
            }
            .distinctBy { it.nodeId }

        val unlocks = appState.habitStacks
            .filter { it.triggerHabitId in subtreeIds && it.followUpHabitId !in subtreeIds }
            .mapNotNull { link ->
                allNodesById[link.followUpHabitId]?.takeIf { it.isArchived != true }?.let { dst ->
                    SkillRelationBadge(
                        nodeId = dst.id,
                        title = dst.n,
                        relationLabel = link.promptMessage.ifBlank { "Unlocks" }
                    )
                }
            }
            .distinctBy { it.nodeId }

        return SkillSyncSummary(
            linkedTimeBlocks = linkedBlocks,
            upcomingTimeBlock = upcomingBlock,
            nextTimeBlockLabel = nextTimeBlockLabel,
            linkedHabits = linkedHabits,
            primaryHabitTitle = primaryHabit?.n,
            primaryHabitStreakDays = primaryHabitStreak,
            linkedRoadmapGoals = linkedGoals,
            primaryGoalTitle = primaryGoal?.title,
            primaryGoalProgressLabel = primaryGoalProgressLabel,
            linkedRecallItems = linkedRecall,
            dueRecallCount = dueRecallCount,
            linkedBooks = linkedBooks,
            linkedVideos = linkedVideos,
            linkedJournalEntries = linkedJournal,
            prerequisites = prereqs,
            unlocks = unlocks
        )
    }

    /**
     * Builds the full Option B Mastery Ledger + Option D Skill Workspace view model from AppState.
     */
    fun buildLedgerState(
        appState: AppState,
        todayStr: String,
        nowEpochMs: Long,
        pillarFilter: String = "all",
        searchQuery: String = "",
        includeArchived: Boolean = false
    ): SkillMasteryLedgerState {
        val visibleNodes = appState.nodes.filter { includeArchived || it.isArchived != true }
        val nodesById = visibleNodes.associateBy { it.id }
        val childrenByParent = visibleNodes.groupBy { it.p }
        val eventsByNode = appState.ev.groupBy { it.n }
        val allTimeBlocks = TimeBlockingEngine.syncTimeBlockingFromAppState(appState).tasks
        val blocksByEntityId = allTimeBlocks
            .filter { !it.linkedEntityId.isNullOrBlank() }
            .groupBy { it.linkedEntityId.orEmpty() }

        val normalizedQuery = searchQuery.trim().lowercase()

        val rootPillars = visibleNodes
            .filter { it.p == "0" }
            .sortedWith(compareBy<NodeItem> { it.order ?: Int.MAX_VALUE }.thenBy { it.n.lowercase() })

        val pillarGroups = rootPillars.mapNotNull { pillar ->
            if (pillarFilter != "all" && pillar.id != pillarFilter) return@mapNotNull null
            val directSkills = childrenByParent[pillar.id].orEmpty()
                .sortedWith(compareBy<NodeItem> { it.order ?: Int.MAX_VALUE }.thenBy { it.n.lowercase() })

            val skillEntries = directSkills.mapNotNull { skill ->
                val directSubNodes = childrenByParent[skill.id].orEmpty()
                    .sortedWith(compareBy<NodeItem> { it.order ?: Int.MAX_VALUE }.thenBy { it.n.lowercase() })

                val matchesQuery = normalizedQuery.isBlank() ||
                    pillar.n.lowercase().contains(normalizedQuery) ||
                    skill.n.lowercase().contains(normalizedQuery) ||
                    skill.note.orEmpty().lowercase().contains(normalizedQuery) ||
                    directSubNodes.any { it.n.lowercase().contains(normalizedQuery) }
                if (!matchesQuery) return@mapNotNull null

                val subtreeIds = collectDescendantIds(skill.id, childrenByParent)
                val subtreeNodes = subtreeIds.mapNotNull { nodesById[it] }
                val sync = buildSyncSummary(
                    skill = skill,
                    subtreeIds = subtreeIds,
                    subtreeNodes = subtreeNodes,
                    appState = appState,
                    allTimeBlocks = allTimeBlocks,
                    allNodesById = nodesById,
                    eventsByNode = eventsByNode,
                    todayStr = todayStr
                )

                val subEntries = directSubNodes.map { sub ->
                    val subSubtreeIds = collectDescendantIds(sub.id, childrenByParent)
                    val (subEffMastery, _) = computeEffectiveMastery(sub, childrenByParent)
                    val subPct = (subEffMastery * 10).coerceIn(0, 100)
                    val subMins = subSubtreeIds.sumOf { id ->
                        nodesById[id]?.let { computeNodePracticeMinutes(it, eventsByNode, blocksByEntityId) } ?: 0
                    }
                    val subLastDate = computeLatestPracticedDate(sub, subSubtreeIds, nodesById, eventsByNode, blocksByEntityId)
                    val subDaysSince = daysBetweenSafe(subLastDate, todayStr)
                    val subRecallDue = appState.learnedItems.orEmpty().count { item ->
                        item.nextReviewDate.isNotBlank() && item.nextReviewDate <= todayStr && (
                            sub.id in item.tags ||
                                (sub.n.length >= 4 && item.title.lowercase().contains(sub.n.lowercase()))
                            )
                    }
                    val (freshness, statusLabel) = computeFreshness(
                        node = sub,
                        effectiveMastery = subEffMastery,
                        daysSincePracticed = subDaysSince,
                        dueRecallCount = subRecallDue,
                        todayEpochMs = nowEpochMs
                    )
                    val isDoneToday = eventsByNode[sub.id].orEmpty().any { it.d == todayStr && it.c > 0 } ||
                        sub.lastPracticedDate == todayStr
                    SubSkillLedgerEntry(
                        node = sub,
                        effectiveMastery = subEffMastery,
                        masteryPercent = subPct,
                        stageLabel = resolveStageLabel(sub, subEffMastery),
                        freshness = freshness,
                        statusLabel = statusLabel,
                        daysSincePracticed = subDaysSince,
                        practiceMinutes = subMins,
                        practiceHoursLabel = formatPracticeHours(subMins),
                        microDrillPrompt = sub.microDrillPrompt?.takeIf { it.isNotBlank() }
                            ?: "15m focused micro-drill on ${sub.n}",
                        microDrillMinutes = (sub.microDrillMinutes ?: 15).coerceIn(5, 90),
                        dueRecallCount = subRecallDue,
                        isCompletedToday = isDoneToday
                    )
                }

                val (effMastery, isAutoRolled) = computeEffectiveMastery(skill, childrenByParent)
                val masteryPct = (effMastery * 10).coerceIn(0, 100)
                val totalMinutes = subtreeIds.sumOf { id ->
                    nodesById[id]?.let { computeNodePracticeMinutes(it, eventsByNode, blocksByEntityId) } ?: 0
                }
                val latestDate = computeLatestPracticedDate(skill, subtreeIds, nodesById, eventsByNode, blocksByEntityId)
                val daysSince = daysBetweenSafe(latestDate, todayStr)
                val (freshness, _) = computeFreshness(
                    node = skill,
                    effectiveMastery = effMastery,
                    daysSincePracticed = daysSince,
                    dueRecallCount = sync.dueRecallCount,
                    todayEpochMs = nowEpochMs
                )

                SkillLedgerEntry(
                    node = skill,
                    pillarId = pillar.id,
                    pillarName = pillar.n,
                    effectiveMastery = effMastery,
                    masteryPercent = masteryPct,
                    isAutoRolledUp = isAutoRolled,
                    stageLabel = resolveStageLabel(skill, effMastery),
                    freshness = freshness,
                    daysSincePracticed = daysSince,
                    lastPracticedLabel = formatLastPracticedLabel(daysSince),
                    totalPracticeMinutes = totalMinutes,
                    practiceHoursLabel = formatPracticeHours(totalMinutes),
                    subSkills = subEntries,
                    sync = sync
                )
            }

            if (normalizedQuery.isNotBlank() && skillEntries.isEmpty() && !pillar.n.lowercase().contains(normalizedQuery)) {
                return@mapNotNull null
            }

            val avgPct = if (skillEntries.isNotEmpty()) {
                skillEntries.map { it.masteryPercent }.average().roundToInt()
            } else {
                0
            }
            val staleOrDue = skillEntries.sumOf { sk ->
                val selfDue = if (sk.freshness in setOf(SkillFreshnessState.DUE_RECALL, SkillFreshnessState.NEEDS_REVIEW, SkillFreshnessState.STALE)) 1 else 0
                val subsDue = sk.subSkills.count { it.freshness in setOf(SkillFreshnessState.DUE_RECALL, SkillFreshnessState.NEEDS_REVIEW, SkillFreshnessState.STALE) }
                max(selfDue, subsDue)
            }

            PillarLedgerGroup(
                pillar = pillar,
                skills = skillEntries,
                averageMasteryPercent = avgPct,
                totalSubSkillsCount = skillEntries.sumOf { it.subSkills.size },
                staleOrDueCount = staleOrDue
            )
        }

        val allSkills = pillarGroups.flatMap { it.skills }
        val activeFocus = pickActiveSkillFocus(allSkills, appState.lowEnergyMode)

        return SkillMasteryLedgerState(
            pillars = pillarGroups,
            totalActiveSkills = allSkills.size,
            totalSubSkills = allSkills.sumOf { it.subSkills.size },
            staleOrDueCount = pillarGroups.sumOf { it.staleOrDueCount },
            activeFocus = activeFocus,
            lowEnergyMode = appState.lowEnergyMode
        )
    }

    private fun pickActiveSkillFocus(
        allSkills: List<SkillLedgerEntry>,
        lowEnergyMode: Boolean
    ): ActiveSkillFocusRecommendation? {
        if (allSkills.isEmpty()) return null

        data class Candidate(
            val score: Int,
            val rec: ActiveSkillFocusRecommendation
        )

        val candidates = mutableListOf<Candidate>()
        allSkills.forEach { skill ->
            if (skill.subSkills.isNotEmpty()) {
                skill.subSkills.forEach { sub ->
                    val freshnessBoost = when (sub.freshness) {
                        SkillFreshnessState.DUE_RECALL -> 50
                        SkillFreshnessState.STALE -> 42
                        SkillFreshnessState.NEEDS_REVIEW -> 36
                        SkillFreshnessState.NEW -> 24
                        SkillFreshnessState.PRACTICING -> 18
                        SkillFreshnessState.MASTERED -> 2
                    }
                    val energyFitBoost = if (lowEnergyMode) {
                        if (sub.microDrillMinutes <= 20) 25 else -12
                    } else {
                        if (sub.effectiveMastery in 3..8) 12 else 4
                    }
                    val impBoost = when (sub.node.importance.lowercase()) {
                        "critical" -> 16
                        "high" -> 10
                        "medium" -> 5
                        else -> 0
                    }
                    val donePenalty = if (sub.isCompletedToday) -28 else 0
                    val suggestedMins = if (lowEnergyMode) sub.microDrillMinutes.coerceAtMost(15) else sub.microDrillMinutes
                    val reason = when {
                        sub.freshness == SkillFreshnessState.DUE_RECALL -> "Recall due · ${suggestedMins}m drill"
                        sub.freshness == SkillFreshnessState.STALE || sub.freshness == SkillFreshnessState.NEEDS_REVIEW ->
                            "Needs refresh · ${suggestedMins}m drill"
                        lowEnergyMode -> "${suggestedMins}m gentle micro-drill"
                        else -> "Next drill · ${suggestedMins}m"
                    }
                    candidates += Candidate(
                        score = freshnessBoost + energyFitBoost + impBoost + donePenalty,
                        rec = ActiveSkillFocusRecommendation(
                            targetNodeId = sub.node.id,
                            workspaceSkillId = skill.node.id,
                            title = "${skill.node.n} — ${sub.node.n}",
                            subtitle = "${skill.pillarName} · ${sub.effectiveMastery}/10 · $reason",
                            drillPrompt = sub.microDrillPrompt,
                            suggestedMinutes = suggestedMins,
                            reasonTag = reason
                        )
                    )
                }
            } else {
                val freshnessBoost = when (skill.freshness) {
                    SkillFreshnessState.DUE_RECALL -> 46
                    SkillFreshnessState.STALE -> 38
                    SkillFreshnessState.NEEDS_REVIEW -> 32
                    SkillFreshnessState.NEW -> 20
                    SkillFreshnessState.PRACTICING -> 15
                    SkillFreshnessState.MASTERED -> 2
                }
                val drillMins = (skill.node.microDrillMinutes ?: if (lowEnergyMode) 15 else 25).coerceIn(5, 60)
                val reason = if (lowEnergyMode) "${drillMins}m calm practice" else "${drillMins}m focused session"
                candidates += Candidate(
                    score = freshnessBoost + (if (skill.sync.dueRecallCount > 0) 14 else 0),
                    rec = ActiveSkillFocusRecommendation(
                        targetNodeId = skill.node.id,
                        workspaceSkillId = skill.node.id,
                        title = skill.node.n,
                        subtitle = "${skill.pillarName} · ${skill.effectiveMastery}/10 · $reason",
                        drillPrompt = skill.node.microDrillPrompt?.takeIf { it.isNotBlank() }
                            ?: "Focused practice on ${skill.node.n}",
                        suggestedMinutes = drillMins,
                        reasonTag = reason
                    )
                )
            }
        }

        return candidates.maxByOrNull { it.score }?.rec
    }

    /**
     * Pure mutation helper: logs a micro-drill or practice session on a skill or sub-skill,
     * appends a real EventRecord, updates practiceMinutesTotal + lastPracticedDate, nudges leaf mastery,
     * and automatically rolls up parent skill mastery.
     */
    fun applyPracticeLog(
        state: AppState,
        nodeId: String,
        minutes: Int,
        todayStr: String,
        nowMs: Long,
        drillNote: String? = null
    ): PracticeLogResult? {
        val target = state.nodes.firstOrNull { it.id == nodeId } ?: return null
        val safeMinutes = minutes.coerceIn(1, 360)
        val hasActiveChildren = state.nodes.any { it.p == nodeId && it.isArchived != true }

        val prevMins = target.practiceMinutesTotal ?: 0
        val nextMins = prevMins + safeMinutes
        val prevMastery = (target.masteryLevel ?: 3).coerceIn(0, 10)
        // Gently bump leaf mastery by +1 when hitting every ~60m milestone (capped at 10)
        val crossedMilestone = !hasActiveChildren && ((nextMins / 60) > (prevMins / 60) || (prevMins == 0 && safeMinutes >= 15))
        val nextLeafMastery = if (crossedMilestone) (prevMastery + 1).coerceAtMost(10) else prevMastery
        val nextStage = when {
            nextLeafMastery >= 9 -> "mastered"
            nextMins > 0 -> "practicing"
            else -> target.skillStage ?: "learning"
        }

        val updatedNote = if (!drillNote.isNullOrBlank()) {
            val prefix = "[$todayStr · ${safeMinutes}m] ${drillNote.trim()}"
            if (target.note.isNullOrBlank()) prefix else "$prefix\n${target.note}"
        } else {
            target.note
        }

        val updatedTarget = target.copy(
            practiceMinutesTotal = nextMins,
            lastPracticedDate = todayStr,
            masteryLevel = if (hasActiveChildren) target.masteryLevel else nextLeafMastery,
            skillStage = if (hasActiveChildren) target.skillStage else nextStage,
            note = updatedNote
        )

        val nodesWithTarget = state.nodes.map { if (it.id == nodeId) updatedTarget else it }
        val rolledUpNodes = recomputeParentMasteryRollups(nodesWithTarget)

        val parentNode = rolledUpNodes.firstOrNull { it.id == target.p && it.p != "0" }
        val xpAward = (safeMinutes / 5).coerceIn(5, 35)
        val eventRecord = EventRecord(
            t = nowMs,
            d = todayStr,
            n = nodeId,
            c = 1,
            x = xpAward
        )

        val nextState = state.copy(
            nodes = rolledUpNodes,
            ev = state.ev + eventRecord
        )

        val toast = if (parentNode != null) {
            "Logged ${safeMinutes}m on '${target.n}' · ${parentNode.n} now ${parentNode.masteryLevel ?: 0}/10"
        } else {
            "Logged ${safeMinutes}m practice on '${target.n}'"
        }

        return PracticeLogResult(
            nextState = nextState,
            updatedNode = rolledUpNodes.firstOrNull { it.id == nodeId } ?: updatedTarget,
            rolledUpParentMastery = parentNode?.masteryLevel,
            xpAwarded = xpAward,
            summaryToast = toast
        )
    }
}
