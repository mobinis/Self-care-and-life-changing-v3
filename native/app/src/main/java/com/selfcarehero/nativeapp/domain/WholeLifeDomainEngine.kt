package com.selfcarehero.nativeapp.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.min
import kotlin.math.roundToInt

enum class WholeLifeBaselineStatus(val id: String, val label: String) {
    NOT_ASSESSED("not_assessed", "Not assessed"),
    SELF_ASSESSED("self_assessed", "Self-assessed"),
    REASSESSED("reassessed", "Reassessed")
}

enum class WholeLifeAssessmentState(val id: String, val label: String) {
    NOT_ASSESSED("not_assessed", "Not assessed"),
    SELF_ASSESSED("self_assessed", "Self-assessed"),
    EVIDENCE_BACKED("evidence_backed", "Evidence-backed"),
    REASSESSED("reassessed", "Reassessed")
}

data class WholeLifeDomainReadiness(
    val domain: WholeLifeDomainSpec,
    val baselineStatus: WholeLifeBaselineStatus,
    val assessmentState: WholeLifeAssessmentState,
    val assessmentStateLabel: String,
    val baselineScoreAvg: Double?,
    val targetScoreAvg: Double?,
    val completedLessons: Int,
    val totalLessons: Int,
    val exercisePassed: Boolean,
    val actionsLogged: Int,
    val creditedActionDays: Int,
    val duplicateActionsFiltered: Int,
    val completedGoalsCount: Int,
    val plannedGoalsCount: Int,
    val completedBlocksCount: Int,
    val plannedBlocksCount: Int,
    val skippedBlocksCount: Int,
    val cancelledBlocksCount: Int,
    val knowledgePts: Int,
    val exercisePts: Int,
    val actionPts: Int,
    val commitmentPts: Int,
    val evidenceIndexPct: Int,
    val evidenceBacked: Boolean,
    val evidenceQualityLabel: String,
    val evidenceRecencyLabel: String,
    val contributedSummary: String,
    val selfReportedSummary: String,
    val completedSummary: String,
    val unknownSummary: String,
    val missingEvidenceItems: List<String>,
    val planningExcludedSummary: String,
    val nextStepHint: String
)

data class WholeLifePortfolioSummary(
    val domains: List<WholeLifeDomainReadiness>,
    val avgEvidenceIndexPct: Int,
    val assessedDomainsCount: Int,
    val evidenceBackedDomainsCount: Int,
    val masteredExercisesCount: Int,
    val completedLessonsCount: Int,
    val totalLessonsCount: Int,
    val strongestDomain: WholeLifeDomainReadiness?,
    val bottleneckDomain: WholeLifeDomainReadiness?
)

data class WholeLifeExerciseResult(
    val nextProgress: WholeLifeProgressState,
    val isCorrect: Boolean,
    val explanation: String
)

object WholeLifeDomainEngine {
    private const val MAX_ACTION_LOGS = 500
    private const val DUPLICATE_ACTION_COOLDOWN_MS = 5 * 60 * 1000L
    private const val YEAR_2000_MS = 946_684_800_000L
    private const val DAY_MS = 86_400_000L
    private val ISO_DATE_RE = Regex("""^\d{4}-\d{2}-\d{2}$""")

    private val validDomainIds = WholeLifeDomainCatalog.DOMAINS.map { it.id }.toSet()
    private val validLessonIds = WholeLifeDomainCatalog.DOMAINS.flatMap { it.lessons }.map { it.id }.toSet()
    private val validExerciseIds = WholeLifeDomainCatalog.DOMAINS.map { it.exercise.id }.toSet()

    private fun toIsoDateOrEmpty(ms: Long): String {
        if (ms <= 0L) return ""
        return runCatching {
            Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
        }.getOrDefault("")
    }

    private fun parseValidIsoDate(raw: String?): LocalDate? {
        val clean = raw?.trim().orEmpty()
        if (!ISO_DATE_RE.matches(clean)) return null
        return runCatching { LocalDate.parse(clean) }.getOrNull()
    }

    private fun normalizeDomainKey(rawId: String?): String {
        return rawId.orEmpty().trim().removePrefix("domain_").removePrefix("dom_")
    }

    fun sanitizeState(raw: WholeLifeProgressState?): WholeLifeProgressState {
        if (raw == null) return WholeLifeProgressState()
        val seenLogIds = mutableSetOf<String>()
        val cleanLogs = raw.practicalActionLogs
            .filter { it.domainId in validDomainIds }
            .mapNotNull { rec ->
                val safeMs = rec.loggedAtMs.coerceAtLeast(0L)
                val safeDate = rec.dateStr.trim().takeIf { parseValidIsoDate(it) != null }
                    ?: toIsoDateOrEmpty(safeMs)
                val safeId = rec.id.trim().takeIf { it.isNotEmpty() }
                    ?: "${rec.domainId}:${safeMs}:${safeDate}"
                if (!seenLogIds.add(safeId)) return@mapNotNull null
                WholeLifeActionRecord(
                    id = safeId,
                    domainId = rec.domainId,
                    loggedAtMs = safeMs,
                    dateStr = safeDate,
                    note = rec.note.trim().take(240)
                )
            }
            .takeLast(MAX_ACTION_LOGS)

        return WholeLifeProgressState(
            activeDomainId = raw.activeDomainId.takeIf { it in validDomainIds }
                ?: WholeLifeDomainCatalog.DOMAINS.first().id,
            completedLessonIds = raw.completedLessonIds.filter { it in validLessonIds }.distinct(),
            completedExerciseIds = raw.completedExerciseIds.filter { it in validExerciseIds }.distinct(),
            practicalActionCounts = raw.practicalActionCounts
                .filterKeys { it in validDomainIds }
                .mapValues { (_, v) -> v.coerceIn(0, 1000) },
            practicalActionLogs = cleanLogs,
            updatedAtMs = raw.updatedAtMs.coerceAtLeast(0L)
        )
    }

    fun validateCatalogIntegrity(): List<String> {
        val errors = mutableListOf<String>()
        if (WholeLifeDomainCatalog.DOMAINS.size != 16) {
            errors += "Expected 16 domains, found ${WholeLifeDomainCatalog.DOMAINS.size}"
        }
        val seenDom = mutableSetOf<String>()
        val seenLesson = mutableSetOf<String>()
        val seenComp = mutableSetOf<String>()
        val seenEx = mutableSetOf<String>()
        for (dom in WholeLifeDomainCatalog.DOMAINS) {
            if (!seenDom.add(dom.id)) errors += "Duplicate domain id ${dom.id}"
            if (dom.nonClinicalBoundaryNote.isBlank()) errors += "Missing safety boundary for ${dom.id}"
            if (dom.competencies.size < 2) errors += "Expected >=2 competencies for ${dom.id}"
            dom.competencies.forEach { c ->
                if (!seenComp.add(c.id)) errors += "Duplicate competency id ${c.id}"
            }
            if (dom.lessons.size < 2) errors += "Expected >=2 lessons for ${dom.id}"
            dom.lessons.forEach { l ->
                if (!seenLesson.add(l.id)) errors += "Duplicate lesson id ${l.id}"
                if (l.epistemicTag !in PersonalDevelopmentCurriculumCatalog.RESEARCH_TAGS) {
                    errors += "Invalid epistemicTag on ${l.id}: ${l.epistemicTag}"
                }
                if (l.recallPrompt.isBlank() || l.recallAnswer.isBlank()) {
                    errors += "Missing recall prompt/answer on ${l.id}"
                }
            }
            if (!seenEx.add(dom.exercise.id)) errors += "Duplicate exercise id ${dom.exercise.id}"
            if (dom.exercise.correctIndex !in dom.exercise.options.indices) {
                errors += "Invalid exercise correctIndex on ${dom.exercise.id}"
            }
        }
        return errors
    }

    fun toggleLessonCompletion(
        progress: WholeLifeProgressState,
        lessonId: String,
        nowMs: Long = System.currentTimeMillis()
    ): WholeLifeProgressState {
        if (lessonId !in validLessonIds) return sanitizeState(progress)
        val clean = sanitizeState(progress)
        val next = if (lessonId in clean.completedLessonIds) {
            clean.completedLessonIds.filterNot { it == lessonId }
        } else {
            clean.completedLessonIds + lessonId
        }
        return clean.copy(completedLessonIds = next, updatedAtMs = nowMs.coerceAtLeast(0L))
    }

    fun evaluateExercise(
        progress: WholeLifeProgressState,
        domainId: String,
        chosenIndex: Int,
        nowMs: Long = System.currentTimeMillis()
    ): WholeLifeExerciseResult {
        val dom = WholeLifeDomainCatalog.domainById(domainId)
            ?: return WholeLifeExerciseResult(sanitizeState(progress), false, "Unknown domain.")
        val clean = sanitizeState(progress)
        val ok = chosenIndex == dom.exercise.correctIndex
        val nextEx = if (ok && dom.exercise.id !in clean.completedExerciseIds) {
            clean.completedExerciseIds + dom.exercise.id
        } else {
            clean.completedExerciseIds
        }
        return WholeLifeExerciseResult(
            nextProgress = clean.copy(completedExerciseIds = nextEx, updatedAtMs = nowMs.coerceAtLeast(0L)),
            isCorrect = ok,
            explanation = dom.exercise.explanation
        )
    }

    fun incrementPracticalAction(
        progress: WholeLifeProgressState,
        domainId: String,
        nowMs: Long = System.currentTimeMillis(),
        note: String = ""
    ): WholeLifeProgressState {
        if (domainId !in validDomainIds) return sanitizeState(progress)
        val clean = sanitizeState(progress)
        val safeMs = nowMs.coerceAtLeast(0L)
        val updatedCounts = clean.practicalActionCounts.toMutableMap()
        updatedCounts[domainId] = ((updatedCounts[domainId] ?: 0) + 1).coerceIn(0, 1000)

        val dateStr = toIsoDateOrEmpty(safeMs)
        val newRecord = WholeLifeActionRecord(
            id = DateTimeUtils.nextUniqueId("wla", if (safeMs > 0L) safeMs else clean.updatedAtMs + 1L),
            domainId = domainId,
            loggedAtMs = safeMs,
            dateStr = dateStr,
            note = note.trim().take(240)
        )
        val updatedLogs = (clean.practicalActionLogs + newRecord).takeLast(MAX_ACTION_LOGS)
        return clean.copy(
            practicalActionCounts = updatedCounts,
            practicalActionLogs = updatedLogs,
            updatedAtMs = safeMs
        )
    }

    private fun computeCreditedActions(
        domainId: String,
        progress: WholeLifeProgressState
    ): ActionAccounting {
        val rawCount = progress.practicalActionCounts[domainId] ?: 0
        val logs = progress.practicalActionLogs.filter { it.domainId == domainId }
        if (logs.isEmpty()) {
            return if (rawCount > 0) {
                // Legacy un-timestamped counts cannot earn full multi-day credit or inflate with tap count.
                ActionAccounting(
                    rawLoggedCount = rawCount,
                    creditedActionDays = 0,
                    effectiveUnits = 0.5,
                    duplicateActionsFiltered = (rawCount - 1).coerceAtLeast(0),
                    latestReliableTimestampMs = null,
                    hasUnDatedLegacyOnly = true
                )
            } else {
                ActionAccounting(0, 0, 0.0, 0, null, false)
            }
        }

        val sorted = logs.sortedWith(compareBy<WholeLifeActionRecord> { it.loggedAtMs }.thenBy { it.dateStr })
        val acceptedDates = mutableSetOf<String>()
        val acceptedNoteKeys = mutableSetOf<String>()
        var lastTimestampByDay = mutableMapOf<String, Long>()
        var dedupedCount = 0
        var unDatedAccepted = false
        var latestReliableMs: Long? = null

        for (rec in sorted) {
            val dateKey = rec.dateStr.takeIf { parseValidIsoDate(it) != null }
                ?: toIsoDateOrEmpty(rec.loggedAtMs)
            val normNote = rec.note.trim().lowercase()
            if (rec.loggedAtMs >= YEAR_2000_MS) {
                latestReliableMs = maxOf(latestReliableMs ?: 0L, rec.loggedAtMs)
            }
            if (dateKey.isNotEmpty()) {
                val prevTs = lastTimestampByDay[dateKey]
                val isBurstDuplicate = rec.loggedAtMs > 0L && prevTs != null &&
                    (rec.loggedAtMs - prevTs) < DUPLICATE_ACTION_COOLDOWN_MS
                val isNoteDuplicate = normNote.isNotEmpty() && !acceptedNoteKeys.add("$dateKey|$normNote")
                val alreadyCreditedDay = dateKey in acceptedDates

                if (!isBurstDuplicate && !isNoteDuplicate && !alreadyCreditedDay) {
                    acceptedDates += dateKey
                    dedupedCount += 1
                    if (rec.loggedAtMs > 0L) lastTimestampByDay[dateKey] = rec.loggedAtMs
                } else if (!alreadyCreditedDay && !isBurstDuplicate) {
                    acceptedDates += dateKey
                    dedupedCount += 1
                    if (rec.loggedAtMs > 0L) lastTimestampByDay[dateKey] = rec.loggedAtMs
                } else if (rec.loggedAtMs > 0L && prevTs == null) {
                    lastTimestampByDay[dateKey] = rec.loggedAtMs
                }
            } else if (!unDatedAccepted) {
                unDatedAccepted = true
                dedupedCount += 1
            }
        }

        val totalRaw = maxOf(rawCount, logs.size)
        val distinctDays = acceptedDates.size
        val effectiveUnits = when {
            distinctDays > 0 -> min(3.0, distinctDays.toDouble())
            unDatedAccepted -> 0.5
            else -> 0.0
        }
        return ActionAccounting(
            rawLoggedCount = totalRaw,
            creditedActionDays = distinctDays,
            effectiveUnits = effectiveUnits,
            duplicateActionsFiltered = (totalRaw - dedupedCount).coerceAtLeast(0),
            latestReliableTimestampMs = latestReliableMs,
            hasUnDatedLegacyOnly = distinctDays == 0 && unDatedAccepted
        )
    }

    private data class ActionAccounting(
        val rawLoggedCount: Int,
        val creditedActionDays: Int,
        val effectiveUnits: Double,
        val duplicateActionsFiltered: Int,
        val latestReliableTimestampMs: Long?,
        val hasUnDatedLegacyOnly: Boolean
    )

    private fun isMeaningfullyCompletedRoadmapGoal(goal: RoadmapGoal): Boolean {
        if (goal.title.isBlank()) return false
        val st = goal.status.trim().lowercase()
        return st == "completed" || st == "achieved"
    }

    private fun isMeaningfullyCompletedConnectedGoal(goal: ConnectedGoal): Boolean {
        if (goal.title.isBlank()) return false
        val st = goal.status.trim().lowercase()
        if (st != "completed" && st != "achieved") return false
        if (goal.milestones.isNotEmpty() && goal.milestones.none { it.isCompleted }) return false
        return true
    }

    private fun isExcludedGoalStatus(status: String): Boolean {
        val st = status.trim().lowercase()
        return st == "archived" || st == "cancelled"
    }

    fun computeDomainReadiness(
        state: AppState,
        domain: WholeLifeDomainSpec,
        referenceNowMs: Long? = null
    ): WholeLifeDomainReadiness {
        val progress = sanitizeState(state.wholeLifeProgress)
        val linkedScorecards = state.connectedDomains.orEmpty().filter { it.key in domain.linkedScorecardKeys }
        val scorecardIds = linkedScorecards.map { it.id }.toSet()
        val linkedScorecardGoalIds = linkedScorecards.flatMap { it.goalIds }.toSet()
        val linkedScorecardBlockIds = linkedScorecards.flatMap { it.timeBlockIds.orEmpty() }.toSet()

        // 1. Baseline Assessment Status (NEVER substitute 5.0 when missing/unmeasured)
        val measuredScorecards = linkedScorecards.filter {
            val st = it.baseline.status.trim().lowercase()
            st == "measured" || st == "reassessed"
        }
        val baselineScoreAvg = if (measuredScorecards.isNotEmpty()) {
            val avg = measuredScorecards.map { it.baseline.currentScore.coerceIn(0, 10).toDouble() }.average()
            (avg * 10.0).roundToInt() / 10.0
        } else {
            null
        }
        val targetScoreAvg = if (measuredScorecards.isNotEmpty()) {
            val avg = measuredScorecards.map { it.baseline.targetScore.coerceIn(0, 10).toDouble() }.average()
            (avg * 10.0).roundToInt() / 10.0
        } else {
            null
        }
        val isReassessed = measuredScorecards.any { sc ->
            val st = sc.baseline.status.trim().lowercase()
            val prevDate = sc.baseline.previousAssessedDate?.trim().orEmpty()
            val currDate = sc.baseline.lastAssessedDate?.trim().orEmpty()
            st == "reassessed" ||
                sc.baseline.assessmentCount >= 2 ||
                (prevDate.isNotEmpty() && currDate.isNotEmpty() && prevDate != currDate)
        }
        val baselineStatus = when {
            measuredScorecards.isEmpty() -> WholeLifeBaselineStatus.NOT_ASSESSED
            isReassessed -> WholeLifeBaselineStatus.REASSESSED
            else -> WholeLifeBaselineStatus.SELF_ASSESSED
        }

        // 2. Knowledge & Exercise
        val completedLessons = domain.lessons.count { it.id in progress.completedLessonIds }
        val totalLessons = domain.lessons.size
        val exercisePassed = domain.exercise.id in progress.completedExerciseIds

        // 3. Practical Actions (deduplicated, distinct-day bounded)
        val actionInfo = computeCreditedActions(domain.id, progress)

        // 4. Goals (deduplicated across RoadmapGoal & ConnectedGoal; planned goals NEVER increase evidence)
        var completedGoalsCount = 0
        var plannedGoalsCount = 0
        val countedGoalIds = mutableSetOf<String>()

        state.roadmapGoals.forEach { g ->
            val gid = g.id.ifBlank { "rg:${g.title.trim().lowercase()}" }
            val normDomain = normalizeDomainKey(g.domainId)
            val matches = (g.domainId != null && (g.domainId in scorecardIds || g.domainId == domain.id || normDomain in domain.linkedScorecardKeys)) ||
                (g.id.isNotBlank() && g.id in linkedScorecardGoalIds)
            if (matches && countedGoalIds.add(gid)) {
                if (isMeaningfullyCompletedRoadmapGoal(g)) {
                    completedGoalsCount += 1
                } else if (!isExcludedGoalStatus(g.status)) {
                    plannedGoalsCount += 1
                }
            }
        }
        state.connectedGoals.orEmpty().forEach { cg ->
            val gid = cg.id.ifBlank { "cg:${cg.title.trim().lowercase()}" }
            val normDomain = normalizeDomainKey(cg.domainId)
            val matches = (cg.domainId != null && (cg.domainId in scorecardIds || cg.domainId == domain.id || normDomain in domain.linkedScorecardKeys)) ||
                (cg.id.isNotBlank() && cg.id in linkedScorecardGoalIds)
            if (matches && countedGoalIds.add(gid)) {
                if (isMeaningfullyCompletedConnectedGoal(cg)) {
                    completedGoalsCount += 1
                } else if (!isExcludedGoalStatus(cg.status)) {
                    plannedGoalsCount += 1
                }
            }
        }

        // 5. Time Blocks (deduplicated by event ID; skipped, cancelled, retired, paused & planned NEVER count as completed)
        var completedBlocksCount = 0
        var plannedBlocksCount = 0
        var skippedBlocksCount = 0
        var cancelledBlocksCount = 0
        val countedBlockIds = mutableSetOf<String>()

        state.timeBlocks.orEmpty().forEach { b ->
            val bid = b.id.ifBlank { "tb:${b.date}:${b.scheduledTime}:${b.title.trim().lowercase()}" }
            val normEntity = normalizeDomainKey(b.linkedEntityId)
            val matches = (b.linkedEntityType == "domain" && b.linkedEntityId != null && (
                b.linkedEntityId in scorecardIds ||
                    b.linkedEntityId == domain.id ||
                    normEntity in domain.linkedScorecardKeys
                )) ||
                (domain.id == "wl_money_ventures" && b.linkedEntityType == "money_pillar") ||
                (b.id.isNotBlank() && b.id in linkedScorecardBlockIds)

            if (matches && countedBlockIds.add(bid)) {
                val st = b.status?.trim()?.lowercase().orEmpty()
                when {
                    st == "skipped" -> skippedBlocksCount += 1
                    st == "cancelled" -> cancelledBlocksCount += 1
                    st == "retired" -> Unit
                    st != "paused" && (b.completed || st == "completed") -> completedBlocksCount += 1
                    else -> plannedBlocksCount += 1
                }
            }
        }

        state.connectedTimeBlocks.orEmpty().forEach { cb ->
            val bid = cb.id.ifBlank { "ctb:${cb.date}:${cb.startTime}:${cb.title.trim().lowercase()}" }
            val domCandidate = cb.linkedDomainId ?: cb.domainId ?: cb.linkedEntityId
            val normEntity = normalizeDomainKey(domCandidate)
            val matches = (domCandidate != null && (
                domCandidate in scorecardIds ||
                    domCandidate == domain.id ||
                    normEntity in domain.linkedScorecardKeys
                )) ||
                (domain.id == "wl_money_ventures" && cb.linkedEntityType == "money_pillar") ||
                (cb.id.isNotBlank() && cb.id in linkedScorecardBlockIds)

            if (matches && countedBlockIds.add(bid)) {
                val st = cb.outcome.trim().lowercase()
                when {
                    st == "skipped" -> skippedBlocksCount += 1
                    st == "cancelled" -> cancelledBlocksCount += 1
                    st == "retired" -> Unit
                    st != "paused" && (cb.isCompleted == true || st == "completed") -> completedBlocksCount += 1
                    else -> plannedBlocksCount += 1
                }
            }
        }

        // 6. Recency (only applied when reliable timestamps AND referenceNowMs exist)
        var recencyMultiplier = 1.0
        var evidenceRecencyLabel = "Unknown (no timestamps)"
        val newestCandidateDates = mutableListOf<LocalDate>()
        measuredScorecards.forEach { sc ->
            parseValidIsoDate(sc.baseline.lastAssessedDate)?.let { newestCandidateDates += it }
        }
        state.timeBlocks.orEmpty().forEach { b ->
            val bid = b.id.ifBlank { "tb:${b.date}:${b.scheduledTime}:${b.title.trim().lowercase()}" }
            if (bid in countedBlockIds) {
                val st = b.status?.trim()?.lowercase().orEmpty()
                if (st !in setOf("skipped", "cancelled", "retired", "paused") && (b.completed || st == "completed")) {
                    parseValidIsoDate(b.date)?.let { newestCandidateDates += it }
                }
            }
        }
        if (referenceNowMs != null && referenceNowMs >= YEAR_2000_MS) {
            val refDate = runCatching {
                Instant.ofEpochMilli(referenceNowMs).atZone(ZoneOffset.UTC).toLocalDate()
            }.getOrNull()
            val actionTs = actionInfo.latestReliableTimestampMs
            var minAgeDays: Long? = null
            if (actionTs != null && actionTs <= referenceNowMs + DAY_MS) {
                minAgeDays = ((referenceNowMs - actionTs).coerceAtLeast(0L) / DAY_MS)
            }
            if (refDate != null && newestCandidateDates.isNotEmpty()) {
                val latestDate = newestCandidateDates.maxOrNull()
                if (latestDate != null && !latestDate.isAfter(refDate.plusDays(1))) {
                    val dateAge = ChronoUnit.DAYS.between(latestDate, refDate).coerceAtLeast(0L)
                    minAgeDays = minAgeDays?.let { min(it, dateAge) } ?: dateAge
                }
            }
            if (minAgeDays != null) {
                when {
                    minAgeDays <= 14L -> {
                        evidenceRecencyLabel = "Recent (${minAgeDays}d ago)"
                    }
                    minAgeDays <= 45L -> {
                        evidenceRecencyLabel = "Aging (${minAgeDays}d ago)"
                    }
                    else -> {
                        evidenceRecencyLabel = "Stale (${minAgeDays}d ago)"
                        if (actionInfo.creditedActionDays > 0 && completedBlocksCount == 0 && completedGoalsCount == 0) {
                            recencyMultiplier = 0.75
                        }
                    }
                }
            }
        } else if (actionInfo.latestReliableTimestampMs != null || newestCandidateDates.isNotEmpty()) {
            evidenceRecencyLabel = "Timestamped"
        }

        // 7. Honest Demonstrated Evidence Index (0..100)
        // Baseline self-report = 0 pts; Planning (open goals, scheduled/skipped/cancelled blocks) = 0 pts.
        val knowledgePts = if (totalLessons > 0) {
            ((completedLessons.toDouble() / totalLessons.toDouble()) * 25.0).roundToInt().coerceIn(0, 25)
        } else 0
        val exercisePts = if (exercisePassed) 25 else 0
        val actionPts = (((actionInfo.effectiveUnits / 3.0) * 25.0) * recencyMultiplier).roundToInt().coerceIn(0, 25)
        val commitmentUnits = min(2.0, completedBlocksCount.toDouble() + completedGoalsCount.toDouble() * 1.5)
        val commitmentPts = ((commitmentUnits / 2.0) * 25.0).roundToInt().coerceIn(0, 25)
        val evidenceIndexPct = (knowledgePts + exercisePts + actionPts + commitmentPts).coerceIn(0, 100)

        // 8. Epistemic / Evidence State
        val evidenceBacked = (exercisePassed && (actionInfo.creditedActionDays >= 1 || completedBlocksCount >= 1 || completedGoalsCount >= 1)) ||
            completedBlocksCount >= 2 ||
            (completedGoalsCount >= 1 && (completedLessons > 0 || actionInfo.creditedActionDays >= 1 || completedBlocksCount >= 1))

        val assessmentState = when {
            baselineStatus == WholeLifeBaselineStatus.REASSESSED -> WholeLifeAssessmentState.REASSESSED
            evidenceBacked -> WholeLifeAssessmentState.EVIDENCE_BACKED
            baselineStatus == WholeLifeBaselineStatus.SELF_ASSESSED -> WholeLifeAssessmentState.SELF_ASSESSED
            else -> WholeLifeAssessmentState.NOT_ASSESSED
        }

        val evidenceQualityLabel = when {
            evidenceIndexPct == 0 && baselineStatus == WholeLifeBaselineStatus.NOT_ASSESSED -> "No evidence yet"
            evidenceIndexPct == 0 -> "Subjective baseline only (no completed evidence)"
            evidenceBacked && (actionInfo.creditedActionDays >= 2 || completedBlocksCount + completedGoalsCount >= 2) ->
                "Strong (multi-day & completed outcomes)"
            evidenceBacked -> "Moderate (mixed exercise & execution)"
            actionInfo.hasUnDatedLegacyOnly && completedLessons == 0 && !exercisePassed ->
                "Low (un-timestamped self-logged rep)"
            else -> "Partial (single signal — unconfirmed)"
        }

        // 9. Human-Readable Breakdown Explanations
        val contributedParts = mutableListOf<String>()
        if (completedLessons > 0) contributedParts += "Lessons $completedLessons/$totalLessons (+$knowledgePts)"
        if (exercisePassed) contributedParts += "Scenario Check (+$exercisePts)"
        if (actionPts > 0) {
            val actionLabel = if (actionInfo.creditedActionDays > 0) {
                "${actionInfo.creditedActionDays} distinct day rep(s) (+$actionPts)"
            } else {
                "Un-timestamped rep (+$actionPts)"
            }
            contributedParts += actionLabel
        }
        if (commitmentPts > 0) {
            val parts = mutableListOf<String>()
            if (completedBlocksCount > 0) parts += "$completedBlocksCount completed block(s)"
            if (completedGoalsCount > 0) parts += "$completedGoalsCount completed goal(s)"
            contributedParts += "${parts.joinToString(", ")} (+$commitmentPts)"
        }
        val contributedSummary = if (contributedParts.isEmpty()) {
            "No demonstrated evidence yet (0/100)"
        } else {
            contributedParts.joinToString(" · ")
        }

        val selfReportedSummary = if (baselineScoreAvg != null) {
            val tag = if (baselineStatus == WholeLifeBaselineStatus.REASSESSED) "reassessed" else "self-reported"
            "$baselineScoreAvg/10 ($tag confidence — excluded from Evidence Index)"
        } else {
            "Not assessed (unknown — no placeholder score substituted)"
        }

        val completedParts = mutableListOf<String>()
        if (completedLessons > 0) completedParts += "$completedLessons/$totalLessons lesson(s)"
        if (exercisePassed) completedParts += "scenario check passed"
        if (actionInfo.creditedActionDays > 0) {
            completedParts += "${actionInfo.creditedActionDays} distinct action day(s)"
        } else if (actionInfo.rawLoggedCount > 0) {
            completedParts += "${actionInfo.rawLoggedCount} un-timestamped rep(s)"
        }
        if (completedBlocksCount > 0) completedParts += "$completedBlocksCount completed block(s)"
        if (completedGoalsCount > 0) completedParts += "$completedGoalsCount completed goal(s)"
        val completedSummary = if (completedParts.isEmpty()) "None yet" else completedParts.joinToString(" · ")

        val unknownParts = mutableListOf<String>()
        if (baselineScoreAvg == null) unknownParts += "baseline self-assessment"
        if (actionInfo.rawLoggedCount > 0 && actionInfo.creditedActionDays == 0) {
            unknownParts += "action timestamps/recency"
        }
        if (!evidenceBacked) unknownParts += "real-world consistency"
        val unknownSummary = if (unknownParts.isEmpty()) "All primary local signals present" else unknownParts.joinToString(", ")

        val missingEvidenceItems = mutableListOf<String>()
        if (baselineScoreAvg == null) missingEvidenceItems += "Self-assessed baseline"
        if (completedLessons < totalLessons) missingEvidenceItems += "${totalLessons - completedLessons} lesson(s)"
        if (!exercisePassed) missingEvidenceItems += "Scenario check"
        if (actionInfo.creditedActionDays < 3) {
            missingEvidenceItems += "${3 - actionInfo.creditedActionDays} distinct action day(s)"
        }
        if (completedBlocksCount == 0 && completedGoalsCount == 0) {
            missingEvidenceItems += "Completed time block or goal"
        }

        val excludedParts = mutableListOf<String>()
        if (plannedGoalsCount > 0) excludedParts += "$plannedGoalsCount open/planned goal(s)"
        if (plannedBlocksCount > 0) excludedParts += "$plannedBlocksCount planned block(s)"
        if (skippedBlocksCount > 0) excludedParts += "$skippedBlocksCount skipped block(s)"
        if (cancelledBlocksCount > 0) excludedParts += "$cancelledBlocksCount cancelled block(s)"
        if (actionInfo.duplicateActionsFiltered > 0) {
            excludedParts += "${actionInfo.duplicateActionsFiltered} duplicate/same-day tap(s)"
        }
        val planningExcludedSummary = if (excludedParts.isEmpty()) {
            "None"
        } else {
            "${excludedParts.joinToString(" · ")} (excluded from Evidence Index)"
        }

        val nextStepHint = when {
            baselineStatus == WholeLifeBaselineStatus.NOT_ASSESSED && evidenceIndexPct == 0 ->
                "Assess your current baseline or read '${domain.lessons.firstOrNull()?.title ?: domain.shortTitle}'"
            completedLessons < totalLessons -> {
                val nextLesson = domain.lessons.firstOrNull { it.id !in progress.completedLessonIds }
                if (nextLesson != null) "Read '${nextLesson.title}' (${nextLesson.durationMinutes}m)"
                else domain.microChallengeTitle
            }
            !exercisePassed -> "Complete ${domain.shortTitle} scenario check"
            completedBlocksCount == 0 && actionInfo.creditedActionDays == 0 -> domain.microChallengeTitle
            !evidenceBacked -> "Complete 1 scheduled block or distinct-day practical rep"
            baselineStatus == WholeLifeBaselineStatus.SELF_ASSESSED ->
                "Reassess ${domain.shortTitle} baseline after practicing"
            else -> domain.microChallengeTitle
        }

        return WholeLifeDomainReadiness(
            domain = domain,
            baselineStatus = baselineStatus,
            assessmentState = assessmentState,
            assessmentStateLabel = assessmentState.label,
            baselineScoreAvg = baselineScoreAvg,
            targetScoreAvg = targetScoreAvg,
            completedLessons = completedLessons,
            totalLessons = totalLessons,
            exercisePassed = exercisePassed,
            actionsLogged = actionInfo.rawLoggedCount,
            creditedActionDays = actionInfo.creditedActionDays,
            duplicateActionsFiltered = actionInfo.duplicateActionsFiltered,
            completedGoalsCount = completedGoalsCount,
            plannedGoalsCount = plannedGoalsCount,
            completedBlocksCount = completedBlocksCount,
            plannedBlocksCount = plannedBlocksCount,
            skippedBlocksCount = skippedBlocksCount,
            cancelledBlocksCount = cancelledBlocksCount,
            knowledgePts = knowledgePts,
            exercisePts = exercisePts,
            actionPts = actionPts,
            commitmentPts = commitmentPts,
            evidenceIndexPct = evidenceIndexPct,
            evidenceBacked = evidenceBacked,
            evidenceQualityLabel = evidenceQualityLabel,
            evidenceRecencyLabel = evidenceRecencyLabel,
            contributedSummary = contributedSummary,
            selfReportedSummary = selfReportedSummary,
            completedSummary = completedSummary,
            unknownSummary = unknownSummary,
            missingEvidenceItems = missingEvidenceItems,
            planningExcludedSummary = planningExcludedSummary,
            nextStepHint = nextStepHint
        )
    }

    fun computePortfolioSummary(
        state: AppState,
        referenceNowMs: Long? = null
    ): WholeLifePortfolioSummary {
        val domains = WholeLifeDomainCatalog.DOMAINS.map {
            computeDomainReadiness(state, it, referenceNowMs)
        }
        val avgEvidence = if (domains.isNotEmpty()) {
            domains.map { it.evidenceIndexPct }.average().roundToInt()
        } else 0
        val assessedCount = domains.count { it.baselineStatus != WholeLifeBaselineStatus.NOT_ASSESSED }
        val evidenceBackedCount = domains.count { it.evidenceBacked }
        val masteredExercises = domains.count { it.exercisePassed }
        val completedLessons = domains.sumOf { it.completedLessons }
        val totalLessons = domains.sumOf { it.totalLessons }
        val strongest = domains.filter { it.evidenceIndexPct > 0 }.maxByOrNull { it.evidenceIndexPct }
        val bottleneck = domains.minByOrNull { it.evidenceIndexPct }
        return WholeLifePortfolioSummary(
            domains = domains,
            avgEvidenceIndexPct = avgEvidence,
            assessedDomainsCount = assessedCount,
            evidenceBackedDomainsCount = evidenceBackedCount,
            masteredExercisesCount = masteredExercises,
            completedLessonsCount = completedLessons,
            totalLessonsCount = totalLessons,
            strongestDomain = strongest,
            bottleneckDomain = bottleneck
        )
    }
}
