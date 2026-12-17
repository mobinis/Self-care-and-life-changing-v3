package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin domain engine for Life Atlas — Cairn's unified tracker for 100s–1,000+ IRL,
 * skill, knowledge, financial, home, health, and personal items.
 * Zero Android dependencies so unit tests execute fast and deterministically on JVM.
 */
object LifeAtlasEngine {

    private const val MAX_TITLE_LEN = 120
    private const val MAX_UNIT_LEN = 24
    private const val MAX_NOTE_LEN = 2_000
    private const val MAX_TAG_LEN = 32
    private const val MAX_TAGS = 12
    private const val MAX_LOGS_RETAINED = 10_000

    fun resolveRealm(id: String?): LifeRealm =
        LifeRealm.entries.firstOrNull { it.id == id } ?: LifeRealm.DOCS_ADMIN

    fun resolveTrackerType(id: String?): LifeTrackerType =
        LifeTrackerType.entries.firstOrNull { it.id == id } ?: LifeTrackerType.CHECKLIST

    fun resolveCadence(id: String?): LifeCadence =
        LifeCadence.entries.firstOrNull { it.id == id } ?: LifeCadence.WEEKLY

    fun resolveDirection(id: String?): LifeDirection =
        LifeDirection.entries.firstOrNull { it.id == id } ?: LifeDirection.HIGHER_BETTER

    fun resolvePriority(id: String?): LifePriority =
        LifePriority.entries.firstOrNull { it.id == id } ?: LifePriority.ACTIVE

    fun sanitizeTags(rawTags: List<String>): List<String> =
        rawTags.asSequence()
            .map { it.trim().lowercase(Locale.US).replace(Regex("\\s+"), "-").take(MAX_TAG_LEN) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_TAGS)
            .toList()

    fun sanitizeTitle(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(MAX_TITLE_LEN)

    fun sanitizeNote(raw: String): String =
        raw.trim().take(MAX_NOTE_LEN)

    fun sanitizeUnit(raw: String): String =
        raw.trim().take(MAX_UNIT_LEN)

    fun safeFinite(value: Double?, fallback: Double = 0.0): Double =
        if (value != null && value.isFinite()) value else fallback

    fun createItem(
        id: String,
        title: String,
        realm: LifeRealm,
        trackerType: LifeTrackerType,
        cadence: LifeCadence,
        cadenceDays: Int = cadence.defaultDays,
        unit: String = "",
        step: Double = 1.0,
        targetValue: Double? = null,
        direction: LifeDirection = LifeDirection.HIGHER_BETTER,
        priority: LifePriority = LifePriority.ACTIVE,
        tags: List<String> = emptyList(),
        note: String = "",
        pinned: Boolean = false,
        blueprintId: String? = null,
        linkedNodeId: String? = null,
        linkedGoalId: String? = null,
        linkedResourceId: String? = null,
        todayStr: String,
        nowMs: Long
    ): LifeAtlasItem {
        val cleanTitle = sanitizeTitle(title).ifBlank { "Untitled tracker" }
        val cleanCadenceDays = when (cadence) {
            LifeCadence.ANYTIME -> 0
            LifeCadence.CUSTOM_DAYS -> cadenceDays.coerceIn(1, 3650)
            else -> cadence.defaultDays
        }
        val cleanStep = safeFinite(step, 1.0).let { if (it <= 0.0) 1.0 else it }
        val cleanTarget = targetValue?.takeIf { it.isFinite() }
        val initialDue = if (cleanCadenceDays > 0 && trackerType == LifeTrackerType.CADENCE_DUE) {
            todayStr
        } else {
            null
        }
        return LifeAtlasItem(
            id = id,
            title = cleanTitle,
            realm = realm.id,
            trackerType = trackerType.id,
            cadence = cadence.id,
            cadenceDays = cleanCadenceDays,
            unit = sanitizeUnit(unit),
            step = cleanStep,
            targetValue = cleanTarget,
            direction = direction.id,
            priority = priority.id,
            currentValue = 0.0,
            masteryPercent = 0,
            pinned = pinned,
            archived = false,
            tags = sanitizeTags(tags),
            note = sanitizeNote(note),
            blueprintId = blueprintId?.takeIf { it.isNotBlank() },
            linkedNodeId = linkedNodeId?.takeIf { it.isNotBlank() },
            linkedGoalId = linkedGoalId?.takeIf { it.isNotBlank() },
            linkedResourceId = linkedResourceId?.takeIf { it.isNotBlank() },
            lastLoggedDate = null,
            lastLoggedAtMs = null,
            nextDueDate = initialDue,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
    }

    fun instantiateBlueprint(
        blueprint: LifeAtlasBlueprint,
        existingItems: List<LifeAtlasItem>,
        todayStr: String,
        nowMs: Long,
        idSuffix: Int = 0
    ): LifeAtlasItem? {
        val alreadyExists = existingItems.any {
            !it.archived && (it.blueprintId == blueprint.id || it.title.equals(blueprint.title, ignoreCase = true))
        }
        if (alreadyExists) return null
        return createItem(
            id = "atlas_${blueprint.id}_${nowMs}_$idSuffix",
            title = blueprint.title,
            realm = blueprint.realm,
            trackerType = blueprint.trackerType,
            cadence = blueprint.cadence,
            cadenceDays = blueprint.cadenceDays,
            unit = blueprint.unit,
            step = blueprint.step,
            targetValue = blueprint.targetValue,
            direction = blueprint.direction,
            priority = blueprint.priority,
            tags = blueprint.tags,
            note = blueprint.note,
            pinned = blueprint.priority == LifePriority.ESSENTIAL,
            blueprintId = blueprint.id,
            todayStr = todayStr,
            nowMs = nowMs
        )
    }

    fun installStarterPack(
        pack: LifeAtlasStarterPack,
        existingItems: List<LifeAtlasItem>,
        todayStr: String,
        nowMs: Long
    ): List<LifeAtlasItem> {
        val added = mutableListOf<LifeAtlasItem>()
        val working = existingItems.toMutableList()
        pack.blueprintIds.forEachIndexed { idx, bpId ->
            val bp = LifeAtlasCatalog.blueprintById(bpId) ?: return@forEachIndexed
            val item = instantiateBlueprint(bp, working, todayStr, nowMs, idSuffix = idx)
            if (item != null) {
                added += item
                working += item
            }
        }
        return added
    }

    data class LogOutcome(
        val updatedItems: List<LifeAtlasItem>,
        val updatedLogs: List<LifeAtlasEntry>,
        val newEntry: LifeAtlasEntry
    )

    /**
     * Records a progress event for any tracker type:
     * - COUNTER / BUDGET_CAP: adds `delta` (or `item.step`) to today's/current cumulative total.
     * - METRIC: sets `currentValue` to `exactValue` (or increments by `delta`).
     * - MASTERY: updates `masteryPercent` (0..100) via `exactValue` or `delta`.
     * - CHECKLIST / CADENCE_DUE / COLLECTION: records timestamped completion/entry and advances `nextDueDate`.
     */
    fun logProgress(
        items: List<LifeAtlasItem>,
        logs: List<LifeAtlasEntry>,
        itemId: String,
        todayStr: String,
        nowMs: Long,
        delta: Double? = null,
        exactValue: Double? = null,
        rating: Int? = null,
        note: String = ""
    ): LogOutcome? {
        val target = items.firstOrNull { it.id == itemId } ?: return null
        val type = resolveTrackerType(target.trackerType)
        val cleanNote = sanitizeNote(note)
        val cleanRating = rating?.coerceIn(1, 5)
        val effectiveDelta = delta?.takeIf { it.isFinite() }
        val effectiveExact = exactValue?.takeIf { it.isFinite() }

        val (nextCurrent, nextMastery, recordedValue, recordedDelta) = when (type) {
            LifeTrackerType.COUNTER, LifeTrackerType.BUDGET_CAP -> {
                val d = effectiveDelta ?: target.step
                val v = if (effectiveExact != null) effectiveExact else max(0.0, target.currentValue + d)
                Quad(v, target.masteryPercent, v, d)
            }
            LifeTrackerType.METRIC -> {
                val v = effectiveExact ?: (target.currentValue + (effectiveDelta ?: target.step))
                val d = v - target.currentValue
                Quad(v, target.masteryPercent, v, d)
            }
            LifeTrackerType.MASTERY -> {
                val nextPct = if (effectiveExact != null) {
                    effectiveExact.roundToInt().coerceIn(0, 100)
                } else {
                    (target.masteryPercent + (effectiveDelta ?: target.step).roundToInt()).coerceIn(0, 100)
                }
                val d = (nextPct - target.masteryPercent).toDouble()
                Quad(nextPct.toDouble(), nextPct, nextPct.toDouble(), d)
            }
            LifeTrackerType.CHECKLIST, LifeTrackerType.CADENCE_DUE -> {
                val v = effectiveExact ?: (target.currentValue + 1.0)
                Quad(v, target.masteryPercent, v, 1.0)
            }
            LifeTrackerType.COLLECTION -> {
                val v = effectiveExact ?: (target.currentValue + 1.0)
                Quad(v, target.masteryPercent, effectiveExact ?: v, 1.0)
            }
        }

        val nextDue = computeNextDueDate(
            cadence = resolveCadence(target.cadence),
            cadenceDays = target.cadenceDays,
            fromDateStr = todayStr
        )

        val updatedItem = target.copy(
            currentValue = nextCurrent,
            masteryPercent = nextMastery,
            lastLoggedDate = todayStr,
            lastLoggedAtMs = nowMs,
            nextDueDate = nextDue,
            updatedAtMs = nowMs
        )

        val entry = LifeAtlasEntry(
            id = "alog_${itemId}_${nowMs}_${logs.size}",
            itemId = itemId,
            dateStr = todayStr,
            timestampMs = nowMs,
            value = recordedValue,
            delta = recordedDelta,
            rating = cleanRating,
            note = cleanNote
        )

        val updatedItems = items.map { if (it.id == itemId) updatedItem else it }
        val updatedLogs = (listOf(entry) + logs).take(MAX_LOGS_RETAINED)
        return LogOutcome(updatedItems = updatedItems, updatedLogs = updatedLogs, newEntry = entry)
    }

    fun computeNextDueDate(
        cadence: LifeCadence,
        cadenceDays: Int,
        fromDateStr: String
    ): String? {
        val days = when (cadence) {
            LifeCadence.ANYTIME -> 0
            LifeCadence.CUSTOM_DAYS -> cadenceDays.coerceIn(1, 3650)
            else -> cadence.defaultDays
        }
        if (days <= 0) return null
        val base = parseDateSafe(fromDateStr) ?: return null
        return base.plusDays(days.toLong()).toString()
    }

    fun buildSummary(
        appState: AppState,
        todayStr: String,
        realmFilter: LifeRealm? = null,
        viewFilter: LifeAtlasViewFilter = LifeAtlasViewFilter.ALL,
        searchQuery: String = "",
        lowEnergyOnly: Boolean = false
    ): LifeAtlasSummary {
        val allItems = appState.lifeAtlasItems.orEmpty()
        val allLogs = appState.lifeAtlasLogs.orEmpty()
        val logsByItem = allLogs.groupBy { it.itemId }
        val nodesById = appState.nodes.associateBy { it.id }
        val goalsById = appState.roadmapGoals.associateBy { it.id }
        val booksById = appState.bookResources.associateBy { it.id }

        val activeItems = allItems.filter { !it.archived }
        val archivedItems = allItems.filter { it.archived }
        val todayDate = parseDateSafe(todayStr) ?: LocalDate.now()

        val activeSnapshots = activeItems.map { item ->
            buildItemSnapshot(
                item = item,
                itemLogs = logsByItem[item.id].orEmpty(),
                todayStr = todayStr,
                todayDate = todayDate,
                nodesById = nodesById,
                goalsById = goalsById,
                booksById = booksById
            )
        }

        val archivedSnapshots = archivedItems.map { item ->
            buildItemSnapshot(
                item = item,
                itemLogs = logsByItem[item.id].orEmpty(),
                todayStr = todayStr,
                todayDate = todayDate,
                nodesById = nodesById,
                goalsById = goalsById,
                booksById = booksById
            )
        }

        val realmCounts = LifeRealm.entries.associateWith { realm ->
            activeItems.count { it.realm == realm.id }
        }

        val basePool = if (viewFilter == LifeAtlasViewFilter.ARCHIVED) archivedSnapshots else activeSnapshots
        val cleanQuery = searchQuery.trim().lowercase(Locale.US)

        val filtered = basePool.filter { snap ->
            val item = snap.item
            if (lowEnergyOnly && viewFilter != LifeAtlasViewFilter.ARCHIVED &&
                item.priority != LifePriority.ESSENTIAL.id && !item.pinned
            ) {
                return@filter false
            }
            if (realmFilter != null && snap.realm != realmFilter) return@filter false
            val matchesView = when (viewFilter) {
                LifeAtlasViewFilter.ALL, LifeAtlasViewFilter.ARCHIVED -> true
                LifeAtlasViewFilter.DUE -> snap.dueState == LifeAtlasDueState.OVERDUE ||
                    snap.dueState == LifeAtlasDueState.DUE_TODAY ||
                    snap.dueState == LifeAtlasDueState.CAP_EXCEEDED
                LifeAtlasViewFilter.PINNED -> item.pinned
                LifeAtlasViewFilter.ESSENTIAL -> item.priority == LifePriority.ESSENTIAL.id
                LifeAtlasViewFilter.RECENT -> item.lastLoggedDate == todayStr
            }
            if (!matchesView) return@filter false

            if (cleanQuery.isBlank()) return@filter true
            item.title.lowercase(Locale.US).contains(cleanQuery) ||
                item.note.lowercase(Locale.US).contains(cleanQuery) ||
                snap.realm.label.lowercase(Locale.US).contains(cleanQuery) ||
                snap.trackerType.label.lowercase(Locale.US).contains(cleanQuery) ||
                item.unit.lowercase(Locale.US).contains(cleanQuery) ||
                item.tags.any { it.contains(cleanQuery) } ||
                (snap.linkedSummary?.lowercase(Locale.US)?.contains(cleanQuery) == true)
        }.sortedWith(
            compareByDescending<LifeAtlasItemSnapshot> { it.item.pinned }
                .thenBy { dueSortRank(it.dueState) }
                .thenByDescending { it.item.priority == LifePriority.ESSENTIAL.id }
                .thenByDescending { it.item.updatedAtMs }
                .thenBy { it.item.title.lowercase(Locale.US) }
        )

        val attention = activeSnapshots
            .filter {
                it.dueState == LifeAtlasDueState.OVERDUE ||
                    it.dueState == LifeAtlasDueState.CAP_EXCEEDED ||
                    (it.dueState == LifeAtlasDueState.DUE_TODAY && (it.item.pinned || it.item.priority == LifePriority.ESSENTIAL.id))
            }
            .sortedWith(compareBy<LifeAtlasItemSnapshot> { dueSortRank(it.dueState) }.thenByDescending { it.item.pinned })
            .take(6)

        return LifeAtlasSummary(
            totalActive = activeItems.size,
            totalArchived = archivedItems.size,
            dueOrOverdueCount = activeSnapshots.count {
                it.dueState == LifeAtlasDueState.OVERDUE ||
                    it.dueState == LifeAtlasDueState.DUE_TODAY ||
                    it.dueState == LifeAtlasDueState.CAP_EXCEEDED
            },
            loggedTodayCount = activeItems.count { it.lastLoggedDate == todayStr },
            pinnedCount = activeItems.count { it.pinned },
            essentialCount = activeItems.count { it.priority == LifePriority.ESSENTIAL.id },
            realmsCoveredCount = realmCounts.values.count { it > 0 },
            totalCatalogBlueprints = LifeAtlasCatalog.blueprints.size,
            realmCounts = realmCounts,
            snapshots = filtered,
            attentionSnapshots = attention
        )
    }

    private fun buildItemSnapshot(
        item: LifeAtlasItem,
        itemLogs: List<LifeAtlasEntry>,
        todayStr: String,
        todayDate: LocalDate,
        nodesById: Map<String, NodeItem>,
        goalsById: Map<String, RoadmapGoal>,
        booksById: Map<String, BookResourceItem>
    ): LifeAtlasItemSnapshot {
        val realm = resolveRealm(item.realm)
        val type = resolveTrackerType(item.trackerType)
        val cadence = resolveCadence(item.cadence)
        val sortedLogs = itemLogs.sortedByDescending { it.timestampMs }
        val todayLogs = sortedLogs.filter { it.dateStr == todayStr }

        val periodDays = when (cadence) {
            LifeCadence.DAILY -> 1
            LifeCadence.WEEKLY -> 7
            LifeCadence.BIWEEKLY -> 14
            LifeCadence.MONTHLY -> 30
            LifeCadence.QUARTERLY -> 90
            LifeCadence.YEARLY -> 365
            LifeCadence.CUSTOM_DAYS -> item.cadenceDays.coerceIn(1, 3650)
            LifeCadence.ANYTIME -> 36500
        }
        val periodStartDate = todayDate.minusDays(max(0, periodDays - 1).toLong())
        val periodLogs = sortedLogs.filter { entry ->
            val d = parseDateSafe(entry.dateStr)
            d != null && !d.isBefore(periodStartDate) && !d.isAfter(todayDate)
        }

        val todayTotal = todayLogs.sumOf { it.delta ?: it.value ?: 1.0 }
        val periodTotal = periodLogs.sumOf { it.delta ?: it.value ?: 1.0 }
        val streak = computeStreak(sortedLogs, cadence, todayDate)
        val (dueState, dueText) = computeDueState(item, type, cadence, todayStr, todayDate, periodTotal)

        val target = item.targetValue
        val progressRatio = when (type) {
            LifeTrackerType.MASTERY -> (item.masteryPercent / 100f).coerceIn(0f, 1f)
            LifeTrackerType.COUNTER -> {
                val num = if (cadence == LifeCadence.DAILY) todayTotal else periodTotal
                if (target != null && target > 0.0) (num / target).toFloat().coerceIn(0f, 1f)
                else if (num > 0.0) 1f else 0f
            }
            LifeTrackerType.BUDGET_CAP -> {
                val used = if (cadence == LifeCadence.DAILY) todayTotal else periodTotal
                if (target != null && target > 0.0) (used / target).toFloat().coerceIn(0f, 1.5f) else 0f
            }
            LifeTrackerType.METRIC -> {
                if (target != null && target > 0.0) {
                    val dir = resolveDirection(item.direction)
                    if (dir == LifeDirection.LOWER_BETTER) {
                        if (item.currentValue <= target) 1f else (target / item.currentValue.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    } else {
                        (item.currentValue / target).toFloat().coerceIn(0f, 1f)
                    }
                } else if (sortedLogs.isNotEmpty()) 0.65f else 0f
            }
            LifeTrackerType.CHECKLIST, LifeTrackerType.CADENCE_DUE -> {
                if (dueState == LifeAtlasDueState.ON_TRACK) 1f else 0f
            }
            LifeTrackerType.COLLECTION -> {
                if (target != null && target > 0.0) (sortedLogs.size / target).toFloat().coerceIn(0f, 1f)
                else if (sortedLogs.isNotEmpty()) 1f else 0f
            }
        }

        val primaryDisplay = formatPrimaryDisplay(item, type, cadence, todayTotal, periodTotal, sortedLogs.size)
        val sparkline = sortedLogs.take(10).reversed().mapNotNull { it.value ?: it.delta }
        val trendDelta = computeTrendDelta(type, sortedLogs, item.unit)
        val masteryStage = if (type == LifeTrackerType.MASTERY) masteryStageFor(item.masteryPercent) else null

        val links = buildList {
            item.linkedNodeId?.let { nodesById[it]?.n }?.takeIf { it.isNotBlank() }?.let { add("Skill: $it") }
            item.linkedGoalId?.let { goalsById[it]?.title }?.takeIf { it.isNotBlank() }?.let { add("Goal: $it") }
            item.linkedResourceId?.let { booksById[it]?.title }?.takeIf { it.isNotBlank() }?.let { add("Book: $it") }
        }

        return LifeAtlasItemSnapshot(
            item = item,
            realm = realm,
            trackerType = type,
            cadence = cadence,
            dueState = dueState,
            dueBadgeText = dueText,
            primaryDisplayValue = primaryDisplay,
            progressRatio = progressRatio,
            todayTotal = todayTotal,
            periodTotal = periodTotal,
            streakCount = streak,
            totalEntries = sortedLogs.size,
            recentSparkline = sparkline,
            trendDeltaLabel = trendDelta,
            masteryStageLabel = masteryStage,
            linkedSummary = links.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        )
    }

    private fun computeDueState(
        item: LifeAtlasItem,
        type: LifeTrackerType,
        cadence: LifeCadence,
        todayStr: String,
        todayDate: LocalDate,
        periodTotal: Double
    ): Pair<LifeAtlasDueState, String> {
        if (type == LifeTrackerType.BUDGET_CAP) {
            val cap = item.targetValue
            if (cap != null && cap > 0.0 && periodTotal > cap) {
                return LifeAtlasDueState.CAP_EXCEEDED to "Over cap (${formatNumber(periodTotal)}/${formatNumber(cap)})"
            }
            return LifeAtlasDueState.ON_TRACK to "${formatNumber(periodTotal)} / ${formatNumber(cap ?: 0.0)} ${item.unit}".trim()
        }
        if (cadence == LifeCadence.ANYTIME) {
            return LifeAtlasDueState.ANYTIME to (item.lastLoggedDate?.let { "Last $it" } ?: "Open log")
        }
        val nextDue = item.nextDueDate?.let(::parseDateSafe)
        if (nextDue != null) {
            val daysUntil = ChronoUnit.DAYS.between(todayDate, nextDue).toInt()
            return when {
                daysUntil < 0 -> LifeAtlasDueState.OVERDUE to "${abs(daysUntil)}d overdue"
                daysUntil == 0 -> LifeAtlasDueState.DUE_TODAY to "Due today"
                daysUntil <= 3 -> LifeAtlasDueState.UPCOMING to "Due in ${daysUntil}d"
                else -> LifeAtlasDueState.ON_TRACK to "In ${daysUntil}d"
            }
        }
        return when {
            item.lastLoggedDate == todayStr -> LifeAtlasDueState.ON_TRACK to "Logged today"
            cadence == LifeCadence.DAILY -> LifeAtlasDueState.DUE_TODAY to "Due today"
            else -> LifeAtlasDueState.UPCOMING to cadence.label
        }
    }

    private fun computeStreak(
        sortedLogs: List<LifeAtlasEntry>,
        cadence: LifeCadence,
        todayDate: LocalDate
    ): Int {
        if (sortedLogs.isEmpty()) return 0
        val distinctDates = sortedLogs.mapNotNull { parseDateSafe(it.dateStr) }.distinct().sortedDescending()
        if (distinctDates.isEmpty()) return 0
        val stepDays = when (cadence) {
            LifeCadence.DAILY -> 1L
            LifeCadence.WEEKLY -> 7L
            LifeCadence.BIWEEKLY -> 14L
            LifeCadence.MONTHLY -> 31L
            else -> return distinctDates.size
        }
        val firstGap = ChronoUnit.DAYS.between(distinctDates.first(), todayDate)
        if (firstGap > stepDays) return 0
        var count = 1
        for (i in 1 until distinctDates.size) {
            val gap = ChronoUnit.DAYS.between(distinctDates[i], distinctDates[i - 1])
            if (gap <= stepDays) count++ else break
        }
        return count
    }

    private fun computeTrendDelta(
        type: LifeTrackerType,
        sortedLogs: List<LifeAtlasEntry>,
        unit: String
    ): String? {
        if (type != LifeTrackerType.METRIC && type != LifeTrackerType.MASTERY) return null
        val values = sortedLogs.mapNotNull { it.value }
        if (values.size < 2) return null
        val diff = values[0] - values[1]
        if (abs(diff) < 0.001) return "Steady"
        val sign = if (diff > 0) "+" else ""
        val suffix = if (type == LifeTrackerType.MASTERY) "%" else if (unit.isNotBlank()) " $unit" else ""
        return "$sign${formatNumber(diff)}$suffix"
    }

    private fun formatPrimaryDisplay(
        item: LifeAtlasItem,
        type: LifeTrackerType,
        cadence: LifeCadence,
        todayTotal: Double,
        periodTotal: Double,
        entriesCount: Int
    ): String {
        val unitSuffix = if (item.unit.isNotBlank()) " ${item.unit}" else ""
        return when (type) {
            LifeTrackerType.MASTERY -> "${item.masteryPercent}%"
            LifeTrackerType.COUNTER -> {
                val active = if (cadence == LifeCadence.DAILY) todayTotal else periodTotal
                val targetStr = item.targetValue?.let { " / ${formatNumber(it)}" }.orEmpty()
                "${formatNumber(active)}$targetStr$unitSuffix"
            }
            LifeTrackerType.BUDGET_CAP -> {
                val used = if (cadence == LifeCadence.DAILY) todayTotal else periodTotal
                val capStr = item.targetValue?.let { " / ${formatNumber(it)}" }.orEmpty()
                "${formatNumber(used)}$capStr$unitSuffix"
            }
            LifeTrackerType.METRIC -> {
                if (entriesCount == 0 && item.currentValue == 0.0) "No reading yet"
                else "${formatNumber(item.currentValue)}$unitSuffix"
            }
            LifeTrackerType.CHECKLIST -> if (entriesCount > 0) "$entriesCount logged" else "Not done yet"
            LifeTrackerType.CADENCE_DUE -> if (item.lastLoggedDate != null) "Last ${item.lastLoggedDate}" else "Never logged"
            LifeTrackerType.COLLECTION -> if (entriesCount == 1) "1 entry" else "$entriesCount entries"
        }
    }

    fun masteryStageFor(percent: Int): String = when {
        percent >= 85 -> "Mastered"
        percent >= 55 -> "Solid"
        percent >= 20 -> "Building"
        else -> "Seed"
    }

    fun formatNumber(value: Double): String {
        if (!value.isFinite()) return "0"
        val rounded = value.roundToInt().toDouble()
        return if (abs(value - rounded) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    private fun dueSortRank(state: LifeAtlasDueState): Int = when (state) {
        LifeAtlasDueState.OVERDUE -> 0
        LifeAtlasDueState.CAP_EXCEEDED -> 1
        LifeAtlasDueState.DUE_TODAY -> 2
        LifeAtlasDueState.UPCOMING -> 3
        LifeAtlasDueState.ON_TRACK -> 4
        LifeAtlasDueState.ANYTIME -> 5
    }

    fun parseDateSafe(dateStr: String): LocalDate? =
        runCatching { LocalDate.parse(dateStr.trim()) }.getOrNull()

    fun searchCatalog(
        query: String,
        realmFilter: LifeRealm? = null,
        existingItems: List<LifeAtlasItem> = emptyList()
    ): List<Pair<LifeAtlasBlueprint, Boolean>> {
        val clean = query.trim().lowercase(Locale.US)
        val trackedIds = existingItems.filter { !it.archived }.mapNotNull { it.blueprintId }.toSet()
        val trackedTitles = existingItems.filter { !it.archived }.map { it.title.lowercase(Locale.US) }.toSet()
        return LifeAtlasCatalog.blueprints.filter { bp ->
            if (realmFilter != null && bp.realm != realmFilter) return@filter false
            if (clean.isBlank()) return@filter true
            bp.title.lowercase(Locale.US).contains(clean) ||
                bp.note.lowercase(Locale.US).contains(clean) ||
                bp.realm.label.lowercase(Locale.US).contains(clean) ||
                bp.trackerType.label.lowercase(Locale.US).contains(clean) ||
                bp.tags.any { it.contains(clean) }
        }.map { bp ->
            val installed = bp.id in trackedIds || bp.title.lowercase(Locale.US) in trackedTitles
            bp to installed
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
