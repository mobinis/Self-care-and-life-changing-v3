package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class WorkoutPrEvaluationResult(
    val updatedExercises: List<ExerciseItem>,
    val newPrSummaries: List<String>,
    val totalReps: Int,
    val totalVolumeKg: Double
)

data class CascadeMutationResult(
    val nextState: AppState,
    val summaryToast: String,
    val triggeredLinks: List<String> = emptyList(),
    val urgeRiskTriggered: Boolean = false,
    val xpDelta: Int = 0,
    val coinsDelta: Int = 0
)

data class TargetStatusEvaluation(
    val current: Double,
    val target: Double,
    val ratio: Float,
    val pct: Int,
    val isReduction: Boolean,
    val isUnderCeiling: Boolean,
    val isReached: Boolean,
    val statusLabel: String
)

data class TodayCrossHubCommandItem(
    val id: String,
    val categoryLabel: String,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val routeKind: String // "workout_split" | "reading" | "roadmap" | "relationship" | "recall"
)

data class CrossDomainCorrelationInsight(
    val id: String,
    val title: String,
    val summary: String,
    val metricBadge: String,
    val isPositive: Boolean
)

/**
 * Pure deterministic engine powering Personal Best detection, Progression Target math,
 * reusable Roadmap/Target templates, Today cross-hub recommendations, Insights correlations,
 * and automatic cross-hub cascades across the whole Cairn app.
 */
object CrossHubSynergyEngine {

    private val TIMESTAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun formatTimestampNotePrefix(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val local = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDateTime()
        return "[${local.format(TIMESTAMP_FMT)}] "
    }

    fun appendTimestampedNote(
        existing: String,
        addition: String,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val cleanAdd = addition.trim()
        if (cleanAdd.isEmpty()) return existing
        val prefix = formatTimestampNotePrefix(nowMs, zoneId)
        val line = if (cleanAdd.startsWith("[")) cleanAdd else "$prefix$cleanAdd"
        return if (existing.isBlank()) line else "${existing.trimEnd()}\n$line"
    }

    fun computeTargetStatus(target: MeasurableTarget): TargetStatusEvaluation {
        val isReduction = target.isReductionTarget == true || target.type.equals("reduction", ignoreCase = true)
        val safeTarget = max(0.0001, target.targetValue)
        val current = target.currentProgress.coerceAtLeast(0.0)
        val rawRatio = (current / safeTarget).toFloat()
        val clampedRatio = rawRatio.coerceIn(0f, 1f)
        val pct = (clampedRatio * 100f).roundToInt()
        val isUnder = isReduction && current <= target.targetValue
        val isReached = if (isReduction) isUnder && target.status != "paused" else current >= target.targetValue
        val label = when {
            isReduction && current <= target.targetValue -> "Under Ceiling (${current.roundToInt()}/${target.targetValue.roundToInt()} ${target.unit})"
            isReduction -> "Ceiling Exceeded (${current.roundToInt()}/${target.targetValue.roundToInt()} ${target.unit})"
            current >= target.targetValue -> "Target Reached"
            else -> "$pct% of ${target.targetValue.roundToInt()} ${target.unit}"
        }
        return TargetStatusEvaluation(
            current = current,
            target = target.targetValue,
            ratio = clampedRatio,
            pct = pct,
            isReduction = isReduction,
            isUnderCeiling = isUnder,
            isReached = isReached,
            statusLabel = label
        )
    }

    fun evaluateWorkoutPersonalBests(
        exerciseLibrary: List<ExerciseItem>,
        exercises: List<WorkoutExerciseLog>,
        todayStr: String
    ): WorkoutPrEvaluationResult {
        var totalReps = 0
        var totalVolumeKg = 0.0
        val prSummaries = mutableListOf<String>()
        val updatedById = exerciseLibrary.associateBy { it.id }.toMutableMap()

        for (log in exercises) {
            val completedSets = log.sets.filter { it.isCompleted && it.reps > 0 }
            if (completedSets.isEmpty()) continue

            var sessionMaxReps = 0
            var sessionMaxKg = 0.0
            var sessionBestSetVol = 0.0
            for (st in completedSets) {
                totalReps += st.reps
                val setVol = st.reps * st.weightKg
                totalVolumeKg += setVol
                if (st.reps > sessionMaxReps) sessionMaxReps = st.reps
                if (st.weightKg > sessionMaxKg) sessionMaxKg = st.weightKg
                if (setVol > sessionBestSetVol) sessionBestSetVol = setVol
            }

            val existing = updatedById[log.exerciseId] ?: continue
            val prevPb = existing.personalBest
            val prevMaxReps = prevPb?.maxReps ?: 0
            val prevMaxKg = prevPb?.maxWeightKg ?: 0.0
            val prevBestVol = prevPb?.bestVolumeKg ?: 0.0

            val brokeReps = sessionMaxReps > prevMaxReps && sessionMaxReps > 0
            val brokeKg = sessionMaxKg > prevMaxKg && sessionMaxKg > 0.0
            val brokeVol = sessionBestSetVol > prevBestVol && sessionBestSetVol > 0.0

            if (brokeReps || brokeKg || brokeVol) {
                val reasons = buildList {
                    if (brokeReps) add("$sessionMaxReps reps")
                    if (brokeKg) add("${sessionMaxKg} kg")
                }
                val summary = "${existing.name}: ${reasons.ifEmpty { listOf("Volume ${sessionBestSetVol.roundToInt()} kg") }.joinToString(" · ")}"
                prSummaries += summary
            }

            val nextPb = ExercisePersonalBest(
                maxReps = maxOf(prevMaxReps, sessionMaxReps).takeIf { it > 0 },
                maxWeightKg = maxOf(prevMaxKg, sessionMaxKg).takeIf { it > 0.0 },
                bestVolumeKg = maxOf(prevBestVol, sessionBestSetVol).takeIf { it > 0.0 },
                lastPerformedDate = todayStr
            )
            updatedById[existing.id] = existing.copy(personalBest = nextPb)
        }

        val ordered = exerciseLibrary.map { updatedById[it.id] ?: it }
        return WorkoutPrEvaluationResult(
            updatedExercises = ordered,
            newPrSummaries = prSummaries.distinct(),
            totalReps = totalReps,
            totalVolumeKg = ((totalVolumeKg * 10.0).roundToInt() / 10.0)
        )
    }

    fun applyWorkoutCompletedCascade(
        state: AppState,
        routineName: String,
        routineId: String?,
        durationMinutes: Int,
        exercises: List<WorkoutExerciseLog>,
        notes: String?,
        overallRpe: Double?,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val eval = evaluateWorkoutPersonalBests(state.exerciseLibrary, exercises, todayStr)
        val rawXp = max(25, durationMinutes + eval.totalReps / 4 + eval.newPrSummaries.size * 10)
        val rawCoins = 5 + eval.newPrSummaries.size * 2
        val actId = "act_wo_$nowMs"
        val matchedTemplate = routineId?.let { id -> state.workoutTemplates.firstOrNull { it.id == id } }
            ?: state.workoutTemplates.firstOrNull { it.name.equals(routineName.trim(), ignoreCase = true) }

        val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = rawXp,
            rawCoins = rawCoins,
            eventNodeId = "workout_$nowMs",
            idempotencyKey = null,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val xp = rewardOutcome.xpAwarded
        val coins = rewardOutcome.coinsAwarded
        var current = GamificationAndRewardEngine.recordQuestProgress(
            state = rewardOutcome.nextState,
            questTypes = setOf("vitality", "consistency"),
            amount = 1,
            todayStr = todayStr
        )

        val session = WorkoutSessionRecord(
            id = DateTimeUtils.nextUniqueId("wo", nowMs),
            date = todayStr,
            timestamp = nowMs,
            routineName = routineName.trim().ifBlank { "Strength Session" },
            routineId = matchedTemplate?.id ?: routineId,
            durationMinutes = max(1, durationMinutes),
            totalVolumeReps = eval.totalReps,
            totalVolumeKg = eval.totalVolumeKg,
            exercises = exercises,
            overallRpe = overallRpe,
            notes = notes?.takeIf { it.isNotBlank() },
            activityRecordId = actId,
            xpEarned = xp,
            coinsEarned = coins,
            newPersonalBests = eval.newPrSummaries.takeIf { it.isNotEmpty() }
        )

        val actRecord = ActivityRecord(
            id = actId,
            date = todayStr,
            timestamp = nowMs,
            title = "${session.routineName} (${eval.totalReps} reps)",
            domain = "fitness",
            targetId = matchedTemplate?.linkedTargetId,
            skillId = matchedTemplate?.linkedSkillId,
            value = eval.totalReps.toDouble(),
            unit = "reps",
            durationMinutes = durationMinutes,
            notes = notes,
            xpEarned = xp,
            coinsEarned = coins
        )

        val triggered = mutableListOf<String>()
        if (eval.newPrSummaries.isNotEmpty()) {
            triggered += "${eval.newPrSummaries.size} New PR"
        }

        // Update linked MeasurableTargets
        val nextTargets = current.measurableTargets.map { target ->
            val directMatch = matchedTemplate?.linkedTargetId == target.id
            val semanticFitnessMatch = target.status == "active" &&
                (target.category.equals("fitness", true) || target.category.equals("body", true)) &&
                target.isReductionTarget != true
            val delta = when {
                directMatch && target.unit.contains("rep", true) -> eval.totalReps.toDouble()
                directMatch && target.unit.contains("min", true) -> durationMinutes.toDouble()
                directMatch -> 1.0
                semanticFitnessMatch && target.unit.contains("rep", true) -> eval.totalReps.toDouble()
                semanticFitnessMatch && (target.unit.contains("session", true) || target.unit.contains("workout", true)) -> 1.0
                else -> 0.0
            }
            if (delta > 0.0) {
                triggered += target.title
                advanceTargetWithDelta(target, delta, nowMs)
            } else target
        }

        // Update linked or strength/rep CompoundingMetrics
        val nextCompounding = advanceMatchingCompoundingMetrics(
            metrics = current.compoundingMetrics.orEmpty(),
            sourceIds = listOfNotNull(matchedTemplate?.id, matchedTemplate?.linkedTargetId, matchedTemplate?.linkedSkillId),
            keywords = listOf("rep", "push", "pull", "workout", "strength", routineName.lowercase()),
            unitHint = "rep",
            deltaReps = eval.totalReps.toDouble(),
            deltaSession = 1.0,
            todayStr = todayStr
        ) { name -> triggered += "Compounding: $name" }

        // Complete matching today TimeBlockTask
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
        var syncedBlockTitle: String? = null
        val updatedBlocks = tbState.tasks.map { tb ->
            val isLinked = tb.date == todayStr && !tb.completed && (
                (matchedTemplate?.id != null && tb.linkedEntityId == matchedTemplate.id) ||
                    tb.title.contains(routineName.trim(), ignoreCase = true) ||
                    (tb.category.equals("health", true) && tb.title.contains("workout", ignoreCase = true))
                )
            if (isLinked) {
                syncedBlockTitle = tb.title
                tb.copy(
                    completed = true,
                    completedAt = Instant.ofEpochMilli(nowMs).toString(),
                    outcome = "completed",
                    actualDurationMinutes = max(1, durationMinutes),
                    status = "completed"
                )
            } else tb
        }
        current = if (syncedBlockTitle != null) {
            triggered += "Block: $syncedBlockTitle"
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updatedBlocks), current, nowMs)
        } else current

        // Mark linked Skill node practiced today (guarded to avoid duplicate skill XP same day)
        val linkedSkill = matchedTemplate?.linkedSkillId?.let { sid -> current.nodes.firstOrNull { it.id == sid } }
        if (linkedSkill != null) {
            triggered += "Skill: ${linkedSkill.n}"
            if (current.ev.none { it.n == linkedSkill.id && it.d == todayStr }) {
                current = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = current,
                    kind = RewardActionKind.HABIT_CHECK,
                    rawXp = 10,
                    rawCoins = 0,
                    eventNodeId = linkedSkill.id,
                    idempotencyKey = "habit_${linkedSkill.id}_$todayStr",
                    todayStr = todayStr,
                    nowMs = nowMs + 1,
                    emitEventRecord = true
                ).nextState
            }
        }

        val prBanner = if (eval.newPrSummaries.isNotEmpty()) " 🏆 PR: ${eval.newPrSummaries.first()}!" else ""
        val cascadeNote = if (triggered.isNotEmpty()) " • Synced ${triggered.distinct().take(2).joinToString(", ")}" else ""

        return CascadeMutationResult(
            nextState = current.copy(
                exerciseLibrary = eval.updatedExercises,
                workoutSessions = listOf(session) + current.workoutSessions,
                measurableTargets = nextTargets,
                compoundingMetrics = nextCompounding,
                activityRecords = listOf(actRecord) + current.activityRecords
            ),
            summaryToast = "💪 Workout saved ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}$prBanner$cascadeNote",
            triggeredLinks = triggered.distinct(),
            xpDelta = xp,
            coinsDelta = coins
        )
    }

    fun applyReadingLoggedCascade(
        state: AppState,
        bookId: String,
        pagesRead: Int,
        durationMinutes: Int,
        quote: String?,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val targetBook = state.bookResources.firstOrNull { it.id == bookId }
            ?: return CascadeMutationResult(state, "Book not found")
        val startPage = targetBook.pagesRead
        val clampedEnd = if (targetBook.totalPages > 0) (startPage + max(0, pagesRead)).coerceAtMost(targetBook.totalPages) else startPage + max(0, pagesRead)
        val actualPagesDelta = max(0, clampedEnd - startPage)
        val safeMins = max(1, durationMinutes)
        val actId = "act_rd_$nowMs"
        val rawXp = max(15, 10 + actualPagesDelta / 2)
        val rawCoins = 3

        val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.READING_LOG,
            rawXp = rawXp,
            rawCoins = rawCoins,
            eventNodeId = "read_$bookId",
            idempotencyKey = null,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val xp = rewardOutcome.xpAwarded
        val coins = rewardOutcome.coinsAwarded
        var current = GamificationAndRewardEngine.recordQuestProgress(
            state = rewardOutcome.nextState,
            questTypes = setOf("reflect"),
            amount = 1,
            todayStr = todayStr
        )

        var addedSession: ReadingSessionRecord? = null
        val nextBooks = current.bookResources.map { b ->
            if (b.id == bookId) {
                val (ub, rs) = GrowthLabHelpers.applyReadingSession(b, actualPagesDelta, safeMins, todayStr, nowMs)
                val pct = LibraryResourceEngine.calcReadingPercent(ub.pagesRead, ub.totalPages, ub.chapters)
                addedSession = rs.copy(
                    favoriteQuote = quote?.takeIf { it.isNotBlank() },
                    activityRecordId = actId,
                    xpEarned = xp,
                    coinsEarned = coins
                )
                val quotes = if (!quote.isNullOrBlank()) (ub.favoriteQuotes.orEmpty() + quote.trim()).distinct() else ub.favoriteQuotes
                ub.copy(readingProgressPercent = pct, favoriteQuotes = quotes)
            } else b
        }

        val triggered = mutableListOf<String>()
        val nextTargets = current.measurableTargets.map { t ->
            val isLearningReadingTarget = t.category.equals("learning", true) &&
                t.linkedRoadmapGoalId.isNullOrBlank() &&
                (t.unit.contains("page", true) || t.unit.contains("book", true) || t.title.contains("read", true))
            val match = t.status == "active" && t.isReductionTarget != true && (
                t.category.equals("reading", true) ||
                    isLearningReadingTarget ||
                    t.title.contains("read", true) ||
                    t.unit.contains("page", true)
                )
            if (match) {
                val delta = when {
                    t.unit.contains("page", true) -> actualPagesDelta.toDouble()
                    t.unit.contains("min", true) -> safeMins.toDouble()
                    else -> 1.0
                }
                if (delta > 0.0) {
                    triggered += t.title
                    advanceTargetWithDelta(t, delta, nowMs)
                } else t
            } else t
        }

        val nextCompounding = advanceMatchingCompoundingMetrics(
            metrics = current.compoundingMetrics.orEmpty(),
            sourceIds = listOfNotNull(targetBook.id, targetBook.linkedSkillId),
            keywords = listOf("page", "read", "book", targetBook.title.lowercase()),
            unitHint = "page",
            deltaReps = max(1, actualPagesDelta).toDouble(),
            deltaSession = 1.0,
            todayStr = todayStr
        ) { name -> triggered += "Compounding: $name" }

        // Auto-log reading habit if present and not completed today
        val readingHabit = current.nodes.firstOrNull { node ->
            (node.p != "0" || node.id == targetBook.linkedSkillId || current.nodes.none { it.p == node.id }) &&
                node.isArchived != true &&
                (node.n.contains("read", ignoreCase = true) || node.id == targetBook.linkedSkillId) &&
                current.ev.none { it.n == node.id && it.d == todayStr }
        }
        if (readingHabit != null) {
            triggered += "Habit: ${readingHabit.n}"
            current = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.HABIT_CHECK,
                rawXp = 10,
                rawCoins = 0,
                eventNodeId = readingHabit.id,
                idempotencyKey = "habit_${readingHabit.id}_$todayStr",
                todayStr = todayStr,
                nowMs = nowMs + 1,
                emitEventRecord = true
            ).nextState
        }

        val actRecord = ActivityRecord(
            id = actId,
            date = todayStr,
            timestamp = nowMs,
            title = "Read ${targetBook.title} (+$actualPagesDelta p)",
            domain = "reading",
            skillId = targetBook.linkedSkillId,
            value = actualPagesDelta.toDouble(),
            unit = "pages",
            durationMinutes = safeMins,
            notes = quote,
            xpEarned = xp,
            coinsEarned = coins
        )

        val cascadeSuffix = if (triggered.isNotEmpty()) " • Synced ${triggered.distinct().take(2).joinToString(", ")}" else ""
        return CascadeMutationResult(
            nextState = current.copy(
                bookResources = nextBooks,
                readingSessions = listOfNotNull(addedSession) + current.readingSessions,
                measurableTargets = nextTargets,
                compoundingMetrics = nextCompounding,
                activityRecords = listOf(actRecord) + current.activityRecords
            ),
            summaryToast = "📖 Logged $actualPagesDelta pages ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}$cascadeSuffix",
            triggeredLinks = triggered.distinct(),
            xpDelta = xp,
            coinsDelta = coins
        )
    }

    fun applyRoadmapStepToggleCascade(
        state: AppState,
        stepId: String,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val targetStep = state.roadmapSteps.firstOrNull { it.id == stepId }
            ?: return CascadeMutationResult(state, "Step not found")
        val nextDone = !targetStep.isCompleted
        val nextSteps = state.roadmapSteps.map { st ->
            if (st.id == stepId) st.copy(isCompleted = nextDone, updatedAt = nowMs) else st
        }
        val goalSteps = nextSteps.filter { it.goalId == targetStep.goalId }
        val allGoalStepsDone = goalSteps.isNotEmpty() && goalSteps.all { it.isCompleted }
        val anyGoalStepsDone = goalSteps.any { it.isCompleted }
        val nextGoals = state.roadmapGoals.map { goal ->
            if (goal.id == targetStep.goalId) {
                val nextStatus = when {
                    allGoalStepsDone -> "completed"
                    anyGoalStepsDone && goal.status == "planned" -> "in_progress"
                    !allGoalStepsDone && goal.status == "completed" -> "in_progress"
                    else -> goal.status
                }
                goal.copy(status = nextStatus, updatedAt = nowMs)
            } else goal
        }

        val triggered = mutableListOf<String>()
        var nextTargets = state.measurableTargets
        var nextActivity = state.activityRecords
        var current = state
        var awardedXp = 0
        val stepKey = "roadmap_step_${stepId}_$todayStr"

        if (nextDone) {
            nextTargets = state.measurableTargets.map { tgt ->
                if (tgt.linkedRoadmapGoalId == targetStep.goalId && tgt.status == "active" && tgt.isReductionTarget != true) {
                    triggered += tgt.title
                    advanceTargetWithDelta(tgt, 1.0, nowMs)
                } else tgt
            }
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
            var matchedBlock = false
            val updatedTb = tbState.tasks.map { tb ->
                if (tb.date == todayStr && !tb.completed && (tb.linkedEntityId == stepId || tb.title.equals(targetStep.title, true))) {
                    matchedBlock = true
                    triggered += "Time Block"
                    tb.copy(completed = true, completedAt = Instant.ofEpochMilli(nowMs).toString(), outcome = "completed", status = "completed")
                } else tb
            }
            if (matchedBlock) {
                current = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updatedTb), current, nowMs)
            }
            val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.ROADMAP_STEP,
                rawXp = 15,
                rawCoins = 0,
                eventNodeId = stepId,
                idempotencyKey = stepKey,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
            awardedXp = rewardOutcome.xpAwarded
            current = rewardOutcome.nextState
            nextActivity = listOf(
                ActivityRecord(
                    id = DateTimeUtils.nextUniqueId("act_rm", nowMs),
                    date = todayStr,
                    timestamp = nowMs,
                    title = "Step: ${targetStep.title}",
                    domain = "learning",
                    roadmapGoalId = targetStep.goalId,
                    value = 1.0,
                    unit = "step",
                    xpEarned = awardedXp
                )
            ) + current.activityRecords
        } else {
            val withoutStepEv = current.copy(
                ev = current.ev.filterNot { it.n == stepId && it.d == todayStr }
            )
            current = GamificationAndRewardEngine.reverseAwardedAction(
                state = withoutStepEv,
                kind = RewardActionKind.ROADMAP_STEP,
                idempotencyKey = stepKey,
                todayStr = todayStr
            )
        }

        val statusMsg = when {
            nextDone && allGoalStepsDone -> "🎯 Prerequisite & Roadmap Goal completed! (+$awardedXp XP)"
            nextDone -> "✅ Step completed (+$awardedXp XP)${if (triggered.isNotEmpty()) " • Synced ${triggered.first()}" else ""}"
            else -> "Step marked open"
        }
        return CascadeMutationResult(
            nextState = current.copy(
                roadmapSteps = nextSteps,
                roadmapGoals = nextGoals,
                measurableTargets = nextTargets,
                activityRecords = nextActivity
            ),
            summaryToast = statusMsg,
            triggeredLinks = triggered.distinct(),
            xpDelta = awardedXp,
            coinsDelta = 0
        )
    }

    fun applyTargetProgressCascade(
        state: AppState,
        targetId: String,
        deltaValue: Double,
        notes: String?,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        if (!deltaValue.isFinite()) return CascadeMutationResult(state, "Invalid progress delta")
        val target = state.measurableTargets.firstOrNull { it.id == targetId }
            ?: return CascadeMutationResult(state, "Target not found")
        val nextTargets = state.measurableTargets.map { t ->
            if (t.id == targetId) advanceTargetWithDelta(t, deltaValue, nowMs) else t
        }
        val updatedTarget = nextTargets.firstOrNull { it.id == targetId }
            ?: return CascadeMutationResult(state, "Target not found")
        val evalAfter = computeTargetStatus(updatedTarget)
        val triggered = mutableListOf<String>()

        val nextCompounding = advanceMatchingCompoundingMetrics(
            metrics = state.compoundingMetrics.orEmpty(),
            sourceIds = listOfNotNull(target.id, target.linkedRoadmapGoalId, target.linkedSkillId),
            keywords = listOf(target.title.lowercase()),
            unitHint = target.unit.lowercase(),
            deltaReps = deltaValue,
            deltaSession = deltaValue,
            todayStr = todayStr
        ) { name -> triggered += "Compounding: $name" }

        val rewardOutcome = if (deltaValue > 0.0) {
            GamificationAndRewardEngine.evaluateAndApplyReward(
                state = state,
                kind = RewardActionKind.TARGET_PROGRESS,
                rawXp = 15,
                rawCoins = 2,
                eventNodeId = targetId,
                idempotencyKey = null,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
        } else {
            RewardGrantOutcome(state, 0, 0, 0, 0, 100, "Calm Pace")
        }
        var current = rewardOutcome.nextState

        val linkedSkill = target.linkedSkillId?.let { sid -> current.nodes.firstOrNull { it.id == sid } }
        if (deltaValue > 0.0 && linkedSkill != null && current.ev.none { it.n == linkedSkill.id && it.d == todayStr }) {
            triggered += "Skill: ${linkedSkill.n}"
            current = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.HABIT_CHECK,
                rawXp = 10,
                rawCoins = 0,
                eventNodeId = linkedSkill.id,
                idempotencyKey = "habit_${linkedSkill.id}_$todayStr",
                todayStr = todayStr,
                nowMs = nowMs + 1,
                emitEventRecord = true
            ).nextState
        }

        val rec = ActivityRecord(
            id = DateTimeUtils.nextUniqueId("act", nowMs),
            date = todayStr,
            timestamp = nowMs,
            title = "${target.title} (+${formatNum(deltaValue)} ${target.unit})",
            domain = target.category,
            targetId = targetId,
            skillId = target.linkedSkillId,
            roadmapGoalId = target.linkedRoadmapGoalId,
            value = deltaValue,
            unit = target.unit,
            notes = notes?.takeIf { it.isNotBlank() },
            tagIds = target.tagIds,
            xpEarned = rewardOutcome.xpAwarded,
            coinsEarned = rewardOutcome.coinsAwarded
        )

        val toastPrefix = when {
            evalAfter.isReduction && !evalAfter.isUnderCeiling -> "⚠️ Ceiling exceeded on ${target.title}"
            evalAfter.isReached && !evalAfter.isReduction -> "🏆 '${target.title}' Target Reached! ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}"
            deltaValue <= 0.0 -> "Adjusted ${target.title} by ${formatNum(deltaValue)} ${target.unit}"
            else -> "🎯 Logged +${formatNum(deltaValue)} ${target.unit} ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}"
        }
        val suffix = if (triggered.isNotEmpty()) " • Synced ${triggered.first()}" else ""

        return CascadeMutationResult(
            nextState = current.copy(
                measurableTargets = nextTargets,
                compoundingMetrics = nextCompounding,
                activityRecords = listOf(rec) + current.activityRecords
            ),
            summaryToast = "$toastPrefix$suffix",
            triggeredLinks = triggered.distinct(),
            xpDelta = rewardOutcome.xpAwarded,
            coinsDelta = rewardOutcome.coinsAwarded
        )
    }

    fun applyDigitalSessionCascade(
        state: AppState,
        appName: String,
        durationMinutes: Int,
        isIntentional: Boolean,
        triggerCue: String?,
        notes: String?,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val cleanApp = appName.trim()
        val mins = durationMinutes.coerceAtLeast(1)
        val matchedApp = state.screenTimeApps.firstOrNull { it.name.equals(cleanApp, ignoreCase = true) }
        val actId = "act_st_$nowMs"
        val session = ScreenTimeSessionRecord(
            id = DateTimeUtils.nextUniqueId("st", nowMs),
            appId = matchedApp?.id,
            appName = cleanApp,
            category = matchedApp?.category ?: "entertainment",
            date = todayStr,
            timestamp = nowMs,
            durationMinutes = mins,
            isIntentional = isIntentional,
            triggerCue = triggerCue?.takeIf { it.isNotBlank() },
            notes = notes?.takeIf { it.isNotBlank() },
            activityRecordId = actId
        )

        val allTodayAppMins = (state.screenTimeSessions.filter {
            it.date == todayStr && it.appName.equals(cleanApp, ignoreCase = true)
        }.sumOf { it.durationMinutes }) + mins
        val ceiling = matchedApp?.dailyCeilingMinutes ?: 30
        val nearCeilingRisk = (matchedApp?.isDoomscrollRisk == true || !isIntentional) && allTodayAppMins >= (ceiling * 0.8)

        val triggered = mutableListOf<String>()
        val nextTargets = state.measurableTargets.map { tgt ->
            val match = tgt.status == "active" && (
                tgt.category.equals("digital", true) ||
                    tgt.title.contains("screen", true) ||
                    tgt.title.contains(cleanApp, true)
                )
            if (match) {
                val delta = if (tgt.unit.contains("min", true)) mins.toDouble() else 1.0
                triggered += tgt.title
                advanceTargetWithDelta(tgt, delta, nowMs)
            } else tgt
        }

        val actRecord = ActivityRecord(
            id = actId,
            date = todayStr,
            timestamp = nowMs,
            title = "$cleanApp (${mins}m ${if (isIntentional) "Intentional" else "Unplanned"})",
            domain = "digital",
            value = mins.toDouble(),
            unit = "min",
            durationMinutes = mins,
            notes = triggerCue ?: notes
        )

        val toast = when {
            nearCeilingRisk -> "⏳ $cleanApp at ${allTodayAppMins}/${ceiling}m ceiling — consider Urge Surfing or Focus lock"
            isIntentional -> "Logged ${mins}m intentional $cleanApp"
            else -> "Logged ${mins}m unplanned $cleanApp awareness"
        }

        return CascadeMutationResult(
            nextState = state.copy(
                screenTimeSessions = listOf(session) + state.screenTimeSessions,
                measurableTargets = nextTargets,
                activityRecords = listOf(actRecord) + state.activityRecords
            ),
            summaryToast = toast,
            triggeredLinks = triggered.distinct(),
            urgeRiskTriggered = nearCeilingRisk
        )
    }

    fun applyRelationshipCheckInCascade(
        state: AppState,
        contactId: String,
        channelUsed: String?,
        note: String?,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val contact = state.relationshipContacts.firstOrNull { it.id == contactId }
            ?: return CascadeMutationResult(state, "Contact not found")
        val resolvedChannel = channelUsed?.takeIf { it.isNotBlank() } ?: contact.preferredChannel
        val actId = "act_rel_$nowMs"
        val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.RELATIONSHIP_CHECKIN,
            rawXp = 15,
            rawCoins = 2,
            eventNodeId = "rel_$contactId",
            idempotencyKey = "rel_${contactId}_$todayStr",
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val afterQuest = GamificationAndRewardEngine.recordQuestProgress(
            state = rewardOutcome.nextState,
            questTypes = setOf("reflect"),
            amount = 1,
            todayStr = todayStr
        )

        val nextContacts = afterQuest.relationshipContacts.map { c ->
            if (c.id == contactId) {
                c.copy(
                    lastCheckInDate = todayStr,
                    totalCheckIns = c.totalCheckIns + 1,
                    preferredChannel = resolvedChannel,
                    notes = note?.takeIf { it.isNotBlank() }?.let { appendTimestampedNote(c.notes.orEmpty(), it, nowMs) } ?: c.notes
                )
            } else c
        }
        val deed = ImpactDeedRecord(
            id = DateTimeUtils.nextUniqueId("imp", nowMs),
            title = "Checked in with ${contact.name} via $resolvedChannel",
            category = "relationship",
            recipientType = contact.relationshipType,
            recipientName = contact.name,
            linkedContactId = contactId,
            date = todayStr,
            timestamp = nowMs,
            notes = note?.takeIf { it.isNotBlank() },
            impactRating = 4,
            activityRecordId = actId,
            xpEarned = rewardOutcome.xpAwarded,
            coinsEarned = rewardOutcome.coinsAwarded
        )
        val triggered = mutableListOf<String>()
        val nextTargets = syncImpactTargets(afterQuest.measurableTargets, nowMs, triggered)
        val actRecord = ActivityRecord(
            id = actId,
            date = todayStr,
            timestamp = nowMs,
            title = deed.title,
            domain = "impact",
            value = 1.0,
            unit = "deeds",
            notes = note,
            xpEarned = rewardOutcome.xpAwarded,
            coinsEarned = rewardOutcome.coinsAwarded
        )
        return CascadeMutationResult(
            nextState = afterQuest.copy(
                relationshipContacts = nextContacts,
                impactDeeds = listOf(deed) + afterQuest.impactDeeds,
                measurableTargets = nextTargets,
                activityRecords = listOf(actRecord) + afterQuest.activityRecords
            ),
            summaryToast = "🤝 Checked in with ${contact.name} ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}${if (triggered.isNotEmpty()) " • Synced ${triggered.first()}" else ""}",
            triggeredLinks = triggered.distinct(),
            xpDelta = rewardOutcome.xpAwarded,
            coinsDelta = rewardOutcome.coinsAwarded
        )
    }

    fun applyGoodDeedCascade(
        state: AppState,
        title: String,
        targetRecipientType: String,
        recipientName: String?,
        notes: String?,
        impactRating: Int,
        todayStr: String,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CascadeMutationResult {
        val cleanTitle = title.trim()
        val timeStr = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
        val actId = "act_gd_$nowMs"
        val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.GOOD_DEED,
            rawXp = 15,
            rawCoins = 2,
            eventNodeId = "good_deed",
            idempotencyKey = null,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val afterQuest = GamificationAndRewardEngine.recordQuestProgress(
            state = rewardOutcome.nextState,
            questTypes = setOf("reflect"),
            amount = 1,
            todayStr = todayStr
        )

        val good = GoodDeedEntry(
            id = DateTimeUtils.nextUniqueId("gd", nowMs),
            d = todayStr,
            tm = timeStr,
            target = targetRecipientType,
            text = cleanTitle
        )
        val imp = ImpactDeedRecord(
            id = DateTimeUtils.nextUniqueId("imp", nowMs),
            title = cleanTitle,
            recipientType = targetRecipientType,
            recipientName = recipientName?.takeIf { it.isNotBlank() },
            date = todayStr,
            timestamp = nowMs,
            notes = notes?.takeIf { it.isNotBlank() },
            impactRating = impactRating.coerceIn(1, 5),
            activityRecordId = actId,
            xpEarned = rewardOutcome.xpAwarded,
            coinsEarned = rewardOutcome.coinsAwarded
        )
        val triggered = mutableListOf<String>()
        val nextTargets = syncImpactTargets(afterQuest.measurableTargets, nowMs, triggered)
        val actRecord = ActivityRecord(
            id = actId,
            date = todayStr,
            timestamp = nowMs,
            title = cleanTitle,
            domain = "impact",
            value = 1.0,
            unit = "deeds",
            notes = notes,
            xpEarned = rewardOutcome.xpAwarded,
            coinsEarned = rewardOutcome.coinsAwarded
        )
        return CascadeMutationResult(
            nextState = afterQuest.copy(
                goodDeeds = listOf(good) + afterQuest.goodDeeds,
                impactDeeds = listOf(imp) + afterQuest.impactDeeds,
                measurableTargets = nextTargets,
                activityRecords = listOf(actRecord) + afterQuest.activityRecords
            ),
            summaryToast = "💛 Kindness deed logged ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}${if (triggered.isNotEmpty()) " • Synced ${triggered.first()}" else ""}",
            triggeredLinks = triggered.distinct(),
            xpDelta = rewardOutcome.xpAwarded,
            coinsDelta = rewardOutcome.coinsAwarded
        )
    }

    fun applyTimeBlockCompletedBackCascade(
        state: AppState,
        block: TimeBlockTask,
        todayStr: String,
        nowMs: Long
    ): CascadeMutationResult {
        val type = block.linkedEntityType?.lowercase().orEmpty()
        val entityId = block.linkedEntityId?.takeIf { it.isNotBlank() }
            ?: block.linkedSystemId?.takeIf { it.isNotBlank() }
            ?: return CascadeMutationResult(state, "")
        val resolvedType = if (type.isBlank() && !block.linkedSystemId.isNullOrBlank()) "system" else type
        var current = state
        val triggered = mutableListOf<String>()

        when (resolvedType) {
            "roadmap_step" -> {
                val step = current.roadmapSteps.firstOrNull { it.id == entityId }
                if (step != null && !step.isCompleted) {
                    val res = applyRoadmapStepToggleCascade(current, step.id, todayStr, nowMs)
                    current = res.nextState
                    triggered += "Step: ${step.title}"
                }
            }
            "target" -> {
                val target = current.measurableTargets.firstOrNull { it.id == entityId }
                if (target != null) {
                    val delta = if (target.unit.contains("min", true)) block.actualDurationMinutes.toDouble() else 1.0
                    val res = applyTargetProgressCascade(current, target.id, delta, "Synced from Time Block '${block.title}'", todayStr, nowMs)
                    current = res.nextState
                    triggered += "Target: ${target.title}"
                }
            }
            "habit", "skill" -> {
                val node = current.nodes.firstOrNull { it.id == entityId }
                if (node != null && current.ev.none { it.n == node.id && it.d == todayStr }) {
                    current = GamificationAndRewardEngine.evaluateAndApplyReward(
                        state = current,
                        kind = RewardActionKind.HABIT_CHECK,
                        rawXp = 10,
                        rawCoins = 1,
                        eventNodeId = node.id,
                        idempotencyKey = "habit_${node.id}_$todayStr",
                        todayStr = todayStr,
                        nowMs = nowMs,
                        emitEventRecord = true
                    ).nextState
                    triggered += "Practice: ${node.n}"
                }
            }
            "relationship" -> {
                val contact = current.relationshipContacts.firstOrNull { it.id == entityId }
                if (contact != null) {
                    val res = applyRelationshipCheckInCascade(current, contact.id, null, "Completed scheduled check-in block", todayStr, nowMs)
                    current = res.nextState
                    triggered += "Check-in: ${contact.name}"
                }
            }
            "exploration" -> {
                val exp = current.explorationItems.orEmpty().firstOrNull { it.id == entityId }
                if (exp != null) {
                    val firstOpenIdx = exp.subtasks.indexOfFirst { !it.completed }
                    val updatedSubtasks = if (firstOpenIdx >= 0) {
                        exp.subtasks.mapIndexed { idx, s -> if (idx == firstOpenIdx) s.copy(completed = true) else s }
                    } else exp.subtasks
                    val nextStatus = if (exp.status == "idea") "active" else exp.status
                    val updatedExpList = current.explorationItems.orEmpty().map {
                        if (it.id == exp.id) it.copy(subtasks = updatedSubtasks, status = nextStatus, updatedAt = nowMs) else it
                    }
                    current = current.copy(explorationItems = updatedExpList)
                    triggered += "Explore: ${exp.title}"
                }
            }
            "fieldbook" -> {
                val guide = current.fieldbookGuides.orEmpty().firstOrNull { it.id == entityId }
                if (guide != null) {
                    val useLog = FieldbookUseLog(
                        id = "fblog_${nowMs}_${guide.id.take(8)}",
                        guideId = guide.id,
                        guideTitleSnapshot = guide.title,
                        dateStr = todayStr,
                        timestampMs = nowMs,
                        outcome = "tried_it",
                        whatWorked = "Practised in Time Block '${block.title}'",
                        linkedTimeBlockId = block.id,
                        durationMinutes = block.actualDurationMinutes.coerceAtLeast(1)
                    )
                    val nextDue = if (guide.reminder.mode == "interval_days") {
                        FieldbookEngine.computeNextDueDate(guide.reminder, todayStr)
                    } else {
                        guide.reminder.nextDueDate
                    }
                    val updatedGuides = current.fieldbookGuides.orEmpty().map { g ->
                        if (g.id == guide.id) {
                            g.copy(
                                useCount = g.useCount + 1,
                                lastUsedAtMs = nowMs,
                                lastUsedDate = todayStr,
                                inProgressStepMode = false,
                                reminder = g.reminder.copy(nextDueDate = nextDue)
                            )
                        } else g
                    }
                    val existingLogs = current.fieldbookUseLogs.orEmpty()
                    val duplicateForBlock = existingLogs.any { it.linkedTimeBlockId == block.id && it.guideId == guide.id }
                    current = current.copy(
                        fieldbookGuides = updatedGuides,
                        fieldbookUseLogs = if (duplicateForBlock) existingLogs else listOf(useLog) + existingLogs
                    )
                    triggered += "Fieldbook: ${guide.title}"
                }
            }
            "workout_template", "workout" -> {
                val tpl = current.workoutTemplates.firstOrNull { it.id == entityId }
                if (tpl != null) {
                    val act = ActivityRecord(
                        id = DateTimeUtils.nextUniqueId("act_tb", nowMs),
                        date = todayStr,
                        timestamp = nowMs,
                        title = tpl.name,
                        domain = "fitness",
                        skillId = tpl.linkedSkillId,
                        targetId = tpl.linkedTargetId,
                        value = 1.0,
                        unit = "session",
                        durationMinutes = block.actualDurationMinutes.coerceAtLeast(10),
                        notes = "Completed via scheduled block"
                    )
                    val linkedTarget = tpl.linkedTargetId?.let { tid -> current.measurableTargets.firstOrNull { it.id == tid } }
                    val nextTargets = if (linkedTarget != null) {
                        val delta = if (linkedTarget.unit.contains("min", true)) block.actualDurationMinutes.toDouble() else 1.0
                        current.measurableTargets.map { t -> if (t.id == linkedTarget.id) advanceTargetWithDelta(t, delta, nowMs) else t }
                    } else current.measurableTargets
                    current = current.copy(
                        activityRecords = listOf(act) + current.activityRecords,
                        measurableTargets = nextTargets
                    )
                    triggered += "Workout: ${tpl.name}"
                }
            }
            "system", "life_system" -> {
                val sys = current.systems.orEmpty().firstOrNull { it.id == entityId }
                if (sys != null) {
                    val level = block.activeScopeVariant ?: "standard"
                    val res = EcosystemCascadeAndUndoEngine.applyLifeSystemActionCascade(current, sys.id, level, nowMs, todayStr)
                    current = res.nextState
                    triggered += "System: ${sys.name}"
                }
            }
            "becoming", "becoming_practice" -> {
                val matchedPathway = current.becomingPathways.orEmpty().firstOrNull { p ->
                    p.id == entityId || p.practices.any { it.id == entityId }
                }
                if (matchedPathway != null) {
                    val practiceId = matchedPathway.practices.firstOrNull { it.id == entityId }?.id
                        ?: matchedPathway.practices.firstOrNull { !it.isArchived }?.id
                    val res = BecomingEngine.applyPracticeAction(
                        state = current,
                        pathwayId = matchedPathway.id,
                        practiceId = practiceId,
                        actionType = "done",
                        sizeUsed = block.activeScopeVariant ?: "standard",
                        note = "Completed scheduled block: ${block.title}",
                        todayStr = todayStr,
                        nowMs = nowMs,
                        dedupeSameDayPractice = true
                    )
                    if (res != null) {
                        current = res.nextState
                        triggered += "Becoming: ${matchedPathway.domainName}"
                    }
                }
            }
            "reading", "book" -> {
                val book = current.bookResources.firstOrNull { it.id == entityId }
                if (book != null) {
                    val mins = block.actualDurationMinutes.coerceAtLeast(10)
                    val estPages = max(5, mins / 2)
                    val res = applyReadingLoggedCascade(current, book.id, estPages, mins, null, todayStr, nowMs)
                    current = res.nextState
                    triggered += "Reading: ${book.title}"
                }
            }
            "course", "course_lesson" -> {
                val courses = current.courses.orEmpty()
                val parentCourse = if (block.linkedEntityType == "course") {
                    courses.firstOrNull { it.id == entityId }
                } else {
                    courses.firstOrNull { c -> c.modules.any { m -> m.lessons.any { it.id == entityId } } }
                }
                if (parentCourse != null) {
                    val lesson = if (block.linkedEntityType == "course_lesson") {
                        parentCourse.modules.flatMap { it.lessons }.firstOrNull { it.id == entityId }
                    } else {
                        CourseAndLearningProgressionEngine.computeCourseProgress(parentCourse).nextLesson
                    }
                    val mins = block.actualDurationMinutes.coerceAtLeast(15)
                    val res = if (lesson != null && !lesson.completed) {
                        CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
                            state = current,
                            courseId = parentCourse.id,
                            lessonId = lesson.id,
                            todayStr = todayStr,
                            nowMs = nowMs
                        )
                    } else {
                        CourseAndLearningProgressionEngine.applyCourseStudySessionCascade(
                            state = current,
                            courseId = parentCourse.id,
                            lessonId = lesson?.id,
                            durationMinutes = mins,
                            notes = "Completed scheduled block: ${block.title}",
                            todayStr = todayStr,
                            nowMs = nowMs
                        )
                    }
                    current = res.nextState
                    triggered += "Course: ${lesson?.title ?: parentCourse.title}"
                }
            }
            "video" -> {
                val video = current.videoResources.firstOrNull { it.id == entityId }
                if (video != null) {
                    val mins = block.actualDurationMinutes.coerceAtLeast(10)
                    val act = ActivityRecord(
                        id = DateTimeUtils.nextUniqueId("act_vid", nowMs),
                        date = todayStr,
                        timestamp = nowMs,
                        title = "Watched: ${video.title}",
                        domain = "learning",
                        value = mins.toDouble(),
                        unit = "min",
                        durationMinutes = mins,
                        notes = "Completed scheduled masterclass block"
                    )
                    current = current.copy(activityRecords = listOf(act) + current.activityRecords)
                    triggered += "Video: ${video.title}"
                }
            }
            "recall", "lesson", "feynman" -> {
                val res = EcosystemCascadeAndUndoEngine.applyRecallReviewedCascade(
                    state = current,
                    topicId = entityId,
                    score = 4,
                    topicTitleOverride = block.title,
                    nowMs = nowMs,
                    todayStr = todayStr
                )
                current = res.nextState
                triggered += "Recall: ${block.title}"
            }
            "virtue" -> {
                val virtueKey = entityId.removePrefix("virtue_")
                val records = current.virtueRecords.orEmpty()
                val existingIdx = records.indexOfFirst { it.date == todayStr }
                val updatedRecords = if (existingIdx >= 0) {
                    records.mapIndexed { i, r ->
                        if (i == existingIdx) r.copy(virtues = r.virtues + (virtueKey to true), timestamp = nowMs) else r
                    }
                } else {
                    records + VirtueRecord(date = todayStr, virtues = mapOf(virtueKey to true), timestamp = nowMs)
                }
                current = current.copy(virtueRecords = updatedRecords)
                triggered += "Virtue Check"
            }
            "domain" -> {
                val domain = current.connectedDomains.orEmpty().firstOrNull {
                    RelationshipEngine.domainsMatch(it.id, entityId) || it.key == entityId
                }
                if (domain != null) {
                    val act = ActivityRecord(
                        id = DateTimeUtils.nextUniqueId("act_dom", nowMs),
                        date = todayStr,
                        timestamp = nowMs,
                        title = block.title,
                        domain = domain.key,
                        durationMinutes = block.actualDurationMinutes.coerceAtLeast(10),
                        notes = "Scheduled domain stone completed"
                    )
                    current = current.copy(activityRecords = listOf(act) + current.activityRecords)
                    triggered += "Domain: ${domain.name}"
                }
            }
        }
        return CascadeMutationResult(
            nextState = current,
            summaryToast = if (triggered.isNotEmpty()) "Synced ${triggered.joinToString(", ")}" else "",
            triggeredLinks = triggered
        )
    }

    fun applyExplorationMultiConvert(
        state: AppState,
        explorationId: String,
        targetKind: String, // "connected_goal" | "roadmap_goal" | "progression_target"
        nowMs: Long,
        todayStr: String
    ): CascadeMutationResult {
        val exp = state.explorationItems.orEmpty().firstOrNull { it.id == explorationId }
            ?: return CascadeMutationResult(state, "Exploration item not found")

        return when (targetKind) {
            "roadmap_goal" -> {
                val goalId = "rg_exp_${exp.id}"
                if (state.roadmapGoals.any { it.id == goalId || it.id == exp.linkedGoalId }) {
                    return CascadeMutationResult(state, "Already converted to a Roadmap Goal")
                }
                val newGoal = RoadmapGoal(
                    id = goalId,
                    title = exp.title,
                    description = exp.description.ifBlank { exp.motivation },
                    plannedStartDate = todayStr,
                    targetCompletionDate = exp.deadline ?: exp.desiredDate,
                    estimatedDurationMinutes = exp.timeEstimateMinutes ?: 30,
                    priority = exp.priority,
                    status = "planned",
                    notes = exp.notes,
                    createdAt = nowMs,
                    updatedAt = nowMs,
                    resourceLinks = exp.savedResources.mapNotNull { sr ->
                        sr.url?.takeIf { it.isNotBlank() }?.let { ResourceLink(sr.title.ifBlank { "Resource" }, it) }
                    }.takeIf { it.isNotEmpty() }
                )
                val stepTitles = buildList {
                    exp.subtasks.forEach { if (it.title.isNotBlank()) add(it.title to it.completed) }
                    exp.checklist.orEmpty().forEach { if (it.title.isNotBlank()) add(it.title to it.isCompleted) }
                    exp.researchQuestions.forEach { if (it.question.isNotBlank()) add("Answer: ${it.question}" to it.resolved) }
                }.distinctBy { it.first }
                val newSteps = stepTitles.mapIndexed { idx, (stTitle, done) ->
                    RoadmapStep(
                        id = "rstep_exp_${exp.id}_$idx",
                        goalId = goalId,
                        title = stTitle,
                        isCompleted = done,
                        order = idx,
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                }
                val updatedExp = state.explorationItems.orEmpty().map {
                    if (it.id == explorationId) it.copy(status = "converted_to_goal", linkedGoalId = goalId, updatedAt = nowMs) else it
                }
                CascadeMutationResult(
                    nextState = state.copy(
                        roadmapGoals = listOf(newGoal) + state.roadmapGoals,
                        roadmapSteps = state.roadmapSteps + newSteps,
                        explorationItems = updatedExp
                    ),
                    summaryToast = "🗺️ Converted '${exp.title}' to Roadmap Goal (${newSteps.size} steps)"
                )
            }
            "progression_target" -> {
                val tgtId = "tgt_exp_${exp.id}"
                if (state.measurableTargets.any { it.id == tgtId }) {
                    return CascadeMutationResult(state, "Already converted to a Progression Target")
                }
                val newTarget = MeasurableTarget(
                    id = tgtId,
                    title = exp.title,
                    description = exp.motivation.ifBlank { exp.description },
                    category = "growth",
                    icon = "🎯",
                    type = "milestone",
                    status = "active",
                    unit = if ((exp.subtasks.size + exp.checklist.orEmpty().size) > 0) "steps" else "sessions",
                    targetValue = max(1, exp.subtasks.size + exp.checklist.orEmpty().size).toDouble(),
                    startDate = todayStr,
                    targetDate = exp.deadline ?: exp.desiredDate,
                    milestones = exp.subtasks.map {
                        TargetMilestone(id = "ms_${it.id}", title = it.title, isCompleted = it.completed)
                    },
                    notes = exp.notes,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                val updatedExp = state.explorationItems.orEmpty().map {
                    if (it.id == explorationId) it.copy(status = "converted_to_goal", linkedGoalId = tgtId, updatedAt = nowMs) else it
                }
                CascadeMutationResult(
                    nextState = state.copy(
                        measurableTargets = listOf(newTarget) + state.measurableTargets,
                        explorationItems = updatedExp
                    ),
                    summaryToast = "🎯 Created Progression Target '${exp.title}'"
                )
            }
            else -> {
                val (nextState, createdGoal) = EntityRelationEngine.convertExplorationToGoalIdempotent(state, explorationId, nowMs)
                CascadeMutationResult(
                    nextState = nextState,
                    summaryToast = if (createdGoal != null) "Converted '${createdGoal.title}' into Connected Goal" else "Exploration is already linked to a goal"
                )
            }
        }
    }

    fun buildRoadmapTemplate(
        templateKey: String,
        nowMs: Long,
        todayStr: String,
        customTitle: String? = null,
        customDescription: String? = null,
        customStepTitles: List<String>? = null
    ): Pair<RoadmapGoal, List<RoadmapStep>> {
        val id = DateTimeUtils.nextUniqueId("rg_tpl", nowMs)
        val due30 = DateTimeUtils.addDays(todayStr, 30)
        val (baseGoal, defaultSteps) = when (templateKey) {
            "book_mastery" -> RoadmapGoal(
                id = id,
                title = "Deep Book Mastery & Action Plan",
                description = "Read intentionally, distill mental models into recall cards, and apply 3 behaviors.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "20:00",
                estimatedDurationMinutes = 25,
                priority = "high",
                status = "in_progress",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "Preview table of contents & set reading target", plannedDate = todayStr, durationMinutes = 15, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Complete Part 1 & save 3 Feynman recall cards", plannedDate = DateTimeUtils.addDays(todayStr, 10), durationMinutes = 30, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Apply core framework for 7 consecutive days", plannedDate = due30, durationMinutes = 25, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
            "calisthenics_foundation" -> RoadmapGoal(
                id = id,
                title = "Calisthenics Strength Foundation",
                description = "Build balanced push/pull/core capacity 3x/week with clean form cues.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "07:30",
                estimatedDurationMinutes = 35,
                priority = "high",
                status = "in_progress",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "Benchmark baseline push-ups, rows, and plank", plannedDate = todayStr, durationMinutes = 20, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Complete 6 balanced push/pull sessions (RPE 7–8)", plannedDate = DateTimeUtils.addDays(todayStr, 14), durationMinutes = 35, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Re-test personal records & progress difficulty", plannedDate = due30, durationMinutes = 30, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
            "career_deep_work" -> RoadmapGoal(
                id = id,
                title = "Career Portfolio & Deep Craft Sprint",
                description = "Ship one flagship work artifact through protected morning focus blocks and weekly feedback.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "09:00",
                estimatedDurationMinutes = 50,
                priority = "high",
                status = "in_progress",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "Define flagship deliverable scope & Done criteria", plannedDate = todayStr, durationMinutes = 25, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Protect 12 deep work sessions before noon", plannedDate = DateTimeUtils.addDays(todayStr, 15), durationMinutes = 50, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Review draft with a trusted mentor & publish", plannedDate = due30, durationMinutes = 40, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
            "relationships_circle" -> RoadmapGoal(
                id = id,
                title = "Meaningful Connection & Inner Circle",
                description = "Nurture close friendships and family through unrushed check-ins and shared presence.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "19:00",
                estimatedDurationMinutes = 30,
                priority = "medium",
                status = "in_progress",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "List 3 people I want to stay warmly connected with", plannedDate = todayStr, durationMinutes = 15, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Send thoughtful voice notes or schedule 2 walks", plannedDate = DateTimeUtils.addDays(todayStr, 10), durationMinutes = 30, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Reflect on energy gained in private journal", plannedDate = due30, durationMinutes = 15, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
            "financial_clarity" -> RoadmapGoal(
                id = id,
                title = "Financial Calm & Monthly Runway",
                description = "Simplify fixed expenses, automate savings buckets, and keep a calm weekly 10-minute money check-in.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "17:30",
                estimatedDurationMinutes = 25,
                priority = "high",
                status = "planned",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "Audit recurring subscriptions & trim 1 unused item", plannedDate = todayStr, durationMinutes = 20, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Set automatic payday transfer to emergency runway", plannedDate = DateTimeUtils.addDays(todayStr, 7), durationMinutes = 15, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Complete 4 Sunday 10-minute cashflow check-ins", plannedDate = due30, durationMinutes = 15, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
            else -> RoadmapGoal(
                id = id,
                title = "Focused Skill Sprint (30 Days)",
                description = "Deliberate practice sessions paired with weekly spaced recall and reflection.",
                plannedStartDate = todayStr,
                targetCompletionDate = due30,
                sessionTime = "18:00",
                estimatedDurationMinutes = 45,
                priority = "medium",
                status = "planned",
                createdAt = nowMs,
                updatedAt = nowMs
            ) to listOf(
                RoadmapStep(id = "${id}_s1", goalId = id, title = "Define clear minimum viable skill deliverable", plannedDate = todayStr, durationMinutes = 20, order = 0, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s2", goalId = id, title = "Practice core sub-skill & log breakdown notes", plannedDate = DateTimeUtils.addDays(todayStr, 12), durationMinutes = 45, order = 1, createdAt = nowMs, updatedAt = nowMs),
                RoadmapStep(id = "${id}_s3", goalId = id, title = "Teach back without notes in Feynman Studio", plannedDate = due30, durationMinutes = 30, order = 2, createdAt = nowMs, updatedAt = nowMs)
            )
        }

        val resolvedGoal = baseGoal.copy(
            title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: baseGoal.title,
            description = customDescription?.trim()?.takeIf { it.isNotBlank() } ?: baseGoal.description
        )
        val cleanCustomSteps = customStepTitles
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
        val resolvedSteps = if (cleanCustomSteps == null) {
            defaultSteps
        } else {
            cleanCustomSteps.mapIndexed { idx, stepTitle ->
                val dayOffset = if (cleanCustomSteps.size <= 1) 0 else (idx * 30) / (cleanCustomSteps.size - 1)
                RoadmapStep(
                    id = "${id}_s${idx + 1}",
                    goalId = id,
                    title = stepTitle,
                    plannedDate = DateTimeUtils.addDays(todayStr, dayOffset),
                    durationMinutes = resolvedGoal.estimatedDurationMinutes,
                    order = idx,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            }
        }
        return resolvedGoal to resolvedSteps
    }

    fun buildTargetPreset(presetKey: String, todayStr: String, nowMs: Long): MeasurableTarget {
        val id = DateTimeUtils.nextUniqueId("tgt_pre", nowMs)
        return when (presetKey) {
            "screen_ceiling" -> MeasurableTarget(
                id = id,
                title = "Unplanned Screen Time Ceiling",
                description = "Keep recreational phone scrolling strictly beneath your daily threshold.",
                category = "digital",
                icon = "📱",
                type = "reduction",
                status = "active",
                unit = "min",
                baselineValue = 90.0,
                targetValue = 45.0,
                currentProgress = 0.0,
                isReductionTarget = true,
                trackingPeriod = "daily",
                startDate = todayStr,
                createdAt = nowMs,
                updatedAt = nowMs
            )
            "daily_reading" -> MeasurableTarget(
                id = id,
                title = "Daily Deep Reading",
                description = "Steady daily pages from books in your Library.",
                category = "reading",
                icon = "📖",
                type = "quantity",
                status = "active",
                unit = "pages",
                baselineValue = 0.0,
                targetValue = 20.0,
                currentProgress = 0.0,
                trackingPeriod = "daily",
                startDate = todayStr,
                milestones = listOf(
                    TargetMilestone("${id}_m1", "First 10 pages logged", 10.0),
                    TargetMilestone("${id}_m2", "Full 20-page daily goal", 20.0)
                ),
                createdAt = nowMs,
                updatedAt = nowMs
            )
            "pushup_volume" -> MeasurableTarget(
                id = id,
                title = "Weekly Strength Volume",
                description = "Accumulate crisp calisthenics reps across the week.",
                category = "fitness",
                icon = "💪",
                type = "quantity",
                status = "active",
                unit = "reps",
                baselineValue = 0.0,
                targetValue = 150.0,
                currentProgress = 0.0,
                trackingPeriod = "weekly",
                startDate = todayStr,
                milestones = listOf(
                    TargetMilestone("${id}_m1", "50 quality reps", 50.0),
                    TargetMilestone("${id}_m2", "100 quality reps", 100.0),
                    TargetMilestone("${id}_m3", "150 weekly target", 150.0)
                ),
                createdAt = nowMs,
                updatedAt = nowMs
            )
            else -> MeasurableTarget(
                id = id,
                title = "Daily Acts of Impact & Kindness",
                description = "Small meaningful gestures or relationship check-ins each day.",
                category = "impact",
                icon = "🌱",
                type = "frequency",
                status = "active",
                unit = "deeds",
                baselineValue = 1.0,
                targetValue = 3.0,
                currentProgress = 0.0,
                trackingPeriod = "daily",
                startDate = todayStr,
                milestones = listOf(
                    TargetMilestone("${id}_m1", "First act of kindness logged", 1.0),
                    TargetMilestone("${id}_m2", "Touchpoint with loved one or friend", 2.0),
                    TargetMilestone("${id}_m3", "3 daily positive contributions", 3.0)
                ),
                createdAt = nowMs,
                updatedAt = nowMs
            )
        }
    }

    fun computeTodayCrossHubActions(state: AppState, todayStr: String): List<TodayCrossHubCommandItem> {
        val items = mutableListOf<TodayCrossHubCommandItem>()
        // 1. Active Workout Split
        val dayName = DateTimeUtils.parseDateISO(todayStr).dayOfWeek.name.take(3).lowercase()
            .replaceFirstChar { it.uppercase() }
        val rawSplit = (state.userSettings?.get("workoutSplit") as? JsonPrimitive)?.content
            ?: state.userSettings?.get("workoutSplit")?.toString()?.removeSurrounding("\"")
        val splitMap = rawSplit
            ?.split(",")
            ?.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }?.toMap().orEmpty()
        val todayPat = splitMap[dayName] ?: "push"
        val trainedToday = state.workoutSessions.any { it.date == todayStr }
        if (!trainedToday && todayPat != "rest") {
            items += TodayCrossHubCommandItem(
                id = "cmd_workout",
                categoryLabel = "CALISTHENICS",
                title = "Today's Split: ${todayPat.replaceFirstChar { it.uppercase() }}",
                subtitle = "Run your scheduled pattern or quick strength session",
                actionLabel = "Start",
                routeKind = "workout_split"
            )
        }

        // 2. Active Book
        val readingBook = state.bookResources.firstOrNull { it.status == "reading" }
            ?: state.bookResources.firstOrNull { it.status != "completed" }
        if (readingBook != null) {
            items += TodayCrossHubCommandItem(
                id = "cmd_read",
                categoryLabel = "LIBRARY",
                title = "Continue ${readingBook.title}",
                subtitle = "${readingBook.pagesRead}/${readingBook.totalPages} pages (${readingBook.readingProgressPercent}%)",
                actionLabel = "Open",
                routeKind = "reading"
            )
        }

        // 2b. Active or Queued Course Next Lesson
        val activeCourse = state.courses.orEmpty().firstOrNull { it.inStudyQueue && it.status != "completed" }
            ?: state.courses.orEmpty().firstOrNull { it.status == "active" }
            ?: state.courses.orEmpty().firstOrNull { it.status != "completed" }
        if (activeCourse != null) {
            val snap = CourseAndLearningProgressionEngine.computeCourseProgress(activeCourse)
            val nextLes = snap.nextLesson
            items += TodayCrossHubCommandItem(
                id = "cmd_course",
                categoryLabel = "COURSES",
                title = if (nextLes != null) "Next lesson: ${nextLes.title}" else "Study ${activeCourse.title}",
                subtitle = "${activeCourse.title} · ${snap.completedLessons}/${snap.totalLessons} lessons (${snap.progressPercent}%)",
                actionLabel = "Study",
                routeKind = "course"
            )
        }

        // 3. Next Open Roadmap Step
        val nextStep = state.roadmapSteps.firstOrNull { !it.isCompleted }
        if (nextStep != null) {
            val goalTitle = state.roadmapGoals.firstOrNull { it.id == nextStep.goalId }?.title ?: "Roadmap"
            items += TodayCrossHubCommandItem(
                id = "cmd_roadmap",
                categoryLabel = "ROADMAP",
                title = nextStep.title,
                subtitle = "Step in $goalTitle",
                actionLabel = "Open",
                routeKind = "roadmap"
            )
        }

        // 4. Overdue Relationship
        val overdueContact = state.relationshipContacts.firstOrNull { c ->
            c.lastCheckInDate.isBlank() ||
                DateTimeUtils.daysBetween(c.lastCheckInDate, todayStr) >= c.targetCadenceDays
        }
        if (overdueContact != null) {
            items += TodayCrossHubCommandItem(
                id = "cmd_rel",
                categoryLabel = "RELATIONSHIPS",
                title = "Check in with ${overdueContact.name}",
                subtitle = "Every ${overdueContact.targetCadenceDays}d via ${overdueContact.preferredChannel}",
                actionLabel = "Connect",
                routeKind = "relationship"
            )
        }

        // 5. Due SM-2 Recall Cards
        val dueRecallCount = state.learnedItems.orEmpty().count { SpacedRepetitionEngine.isLearnedItemDue(it, todayStr) }
        if (dueRecallCount > 0) {
            items += TodayCrossHubCommandItem(
                id = "cmd_recall",
                categoryLabel = "RECALL",
                title = "$dueRecallCount memory cards due today",
                subtitle = "Quick 2-minute spaced review strengthens retention",
                actionLabel = "Review",
                routeKind = "recall"
            )
        }

        // 6. Whole-Self Inner Weather & Closure Synergy Cue (synced from AppState.userSettings)
        val persistedWeather = SanctuaryDepthEngine.readPersistedWeather(state, todayStr)
        val hasCompassionToday = state.jr.any {
            it.d == todayStr && it.g.any { tag -> tag.contains("compassion", true) || tag.contains("reframe", true) }
        }
        val hasClosureToday = state.jr.any {
            it.d == todayStr && it.g.any { tag -> tag.contains("evening-closure", true) }
        }
        if (persistedWeather.suggestLowEnergy && !hasCompassionToday) {
            items += TodayCrossHubCommandItem(
                id = "cmd_compassion",
                categoryLabel = "SELF-CARE",
                title = "Gentle pause for a ${persistedWeather.label.lowercase(java.util.Locale.ROOT)} day",
                subtitle = "3-step self-compassion break or kind thought reframe",
                actionLabel = "Pause",
                routeKind = "compassion"
            )
        } else if (!hasClosureToday && state.timeBlocks.orEmpty().any { it.date == todayStr && !it.completed }) {
            val openCount = state.timeBlocks.orEmpty().count { it.date == todayStr && !it.completed }
            items += TodayCrossHubCommandItem(
                id = "cmd_evening_closure",
                categoryLabel = "CLOSURE",
                title = "Evening closure for $openCount open loop${if (openCount == 1) "" else "s"}",
                subtitle = "Carry forward or release gently so your mind can rest",
                actionLabel = "Close Day",
                routeKind = "evening_closure"
            )
        }
        return items.take(6)
    }

    fun computeCrossDomainCorrelations(state: AppState, todayStr: String): List<CrossDomainCorrelationInsight> {
        val insights = mutableListOf<CrossDomainCorrelationInsight>()
        val recentDates = (0 until 14).map { DateTimeUtils.addDays(todayStr, -it) }

        // 1. Workout days vs non-workout days Mood / Journal correlation
        val workoutDates = state.workoutSessions.map { it.date }.toSet()
        val entriesWithMood = state.jr.filter { it.m in 1..5 && it.d in recentDates }
        val workoutMoods = entriesWithMood.filter { it.d in workoutDates }.map { it.m }
        val restMoods = entriesWithMood.filter { it.d !in workoutDates }.map { it.m }
        val workoutMoodAvg = if (workoutMoods.isNotEmpty()) workoutMoods.average() else null
        val restMoodAvg = if (restMoods.isNotEmpty()) restMoods.average() else null
        if (workoutMoodAvg != null && restMoodAvg != null) {
            val diff = ((workoutMoodAvg - restMoodAvg) * 10.0).roundToInt() / 10.0
            val badge = if (diff >= 0) "+$diff mood" else "$diff mood"
            insights += CrossDomainCorrelationInsight(
                id = "corr_wo_mood",
                title = "Movement & Mood Shift (14d)",
                summary = "Workout days averaged ${((workoutMoodAvg * 10.0).roundToInt() / 10.0)}/5 mood vs ${((restMoodAvg * 10.0).roundToInt() / 10.0)}/5 on non-workout days.",
                metricBadge = badge,
                isPositive = diff >= 0.0
            )
        }

        // 2. Screen Time Ceiling Adherence vs Daily Habits
        val ceilingTotal = state.screenTimeApps.sumOf { it.dailyCeilingMinutes }.coerceAtLeast(30)
        val screenByDay = state.screenTimeSessions.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
        val activeDays = recentDates.filter { d -> state.ev.any { it.d == d } }
        if (activeDays.isNotEmpty()) {
            val lowScreenDays = activeDays.filter { (screenByDay[it] ?: 0) <= ceilingTotal }
            val highScreenDays = activeDays.filter { (screenByDay[it] ?: 0) > ceilingTotal }
            val habitsPerLow = if (lowScreenDays.isNotEmpty()) lowScreenDays.map { d -> state.ev.count { it.d == d } }.average() else Double.NaN
            val habitsPerHigh = if (highScreenDays.isNotEmpty()) highScreenDays.map { d -> state.ev.count { it.d == d } }.average() else Double.NaN
            if (!habitsPerLow.isNaN() && !habitsPerHigh.isNaN()) {
                insights += CrossDomainCorrelationInsight(
                    id = "corr_screen_habits",
                    title = "Screen Guardrails & Follow-Through",
                    summary = "Under-ceiling days averaged ${(habitsPerLow * 10.0).roundToInt() / 10.0} completed actions vs ${(habitsPerHigh * 10.0).roundToInt() / 10.0} on over-ceiling days.",
                    metricBadge = "${lowScreenDays.size} clean days",
                    isPositive = habitsPerLow >= habitsPerHigh
                )
            }
        }

        // 3. Target Velocity & Milestones Completed
        val activeTargets = state.measurableTargets.filter { it.status == "active" || it.status == "completed" }
        if (activeTargets.isNotEmpty()) {
            val reached = activeTargets.count { computeTargetStatus(it).isReached }
            val pct = ((reached.toDouble() / activeTargets.size) * 100.0).roundToInt()
            insights += CrossDomainCorrelationInsight(
                id = "corr_target_rate",
                title = "Target Attainment Velocity",
                summary = "$reached of ${activeTargets.size} tracked Progression targets are currently met or safely under ceiling.",
                metricBadge = "$pct% on track",
                isPositive = pct >= 50
            )
        }

        // 4. Synergy Readout when logs are sparse
        if (insights.isEmpty()) {
            insights += CrossDomainCorrelationInsight(
                id = "corr_baseline",
                title = "Cross-Domain Learning Baseline",
                summary = "Log workouts, screen time guardrails, and daily reflections to unlock 14-day cross-hub correlations.",
                metricBadge = "${state.activityRecords.size} logs",
                isPositive = true
            )
        }
        return insights
    }

    private fun advanceTargetWithDelta(
        target: MeasurableTarget,
        deltaValue: Double,
        nowMs: Long
    ): MeasurableTarget {
        val safeDelta = if (deltaValue.isFinite()) deltaValue else 0.0
        val currentSafe = if (target.currentProgress.isFinite()) target.currentProgress else 0.0
        val isReduction = target.isReductionTarget == true || target.type.equals("reduction", ignoreCase = true)
        val nextVal = (currentSafe + safeDelta).coerceAtLeast(0.0)
        val nextMilestones = target.milestones.map { ms ->
            if (!isReduction && !ms.isCompleted && ms.targetValue != null && nextVal >= ms.targetValue) {
                ms.copy(isCompleted = true, completedAt = nowMs)
            } else ms
        }
        val nextStatus = when {
            isReduction -> target.status
            nextVal >= target.targetValue -> "completed"
            else -> target.status
        }
        return target.copy(
            currentProgress = nextVal,
            milestones = nextMilestones,
            status = nextStatus,
            lastLoggedAt = nowMs,
            updatedAt = nowMs
        )
    }

    private fun advanceMatchingCompoundingMetrics(
        metrics: List<CompoundingMetric>,
        sourceIds: List<String>,
        keywords: List<String>,
        unitHint: String,
        deltaReps: Double,
        deltaSession: Double,
        todayStr: String,
        onMatched: (String) -> Unit
    ): List<CompoundingMetric> {
        return metrics.map { m ->
            val idMatch = m.goalId in sourceIds || (m.linkedHabitId != null && m.linkedHabitId in sourceIds)
            val keywordMatch = keywords.any { kw -> kw.isNotBlank() && m.goalId.contains(kw, ignoreCase = true) }
            val unitMatch = unitHint.isNotBlank() && m.unit.contains(unitHint, ignoreCase = true)
            if (idMatch || keywordMatch || unitMatch) {
                val delta = if (m.unit.contains("session", true) || m.unit.contains("workout", true) || m.unit.contains("day", true)) {
                    deltaSession
                } else {
                    deltaReps
                }
                if (delta.isFinite() && delta > 0.0) {
                    onMatched(m.goalId)
                    val curVal = if (m.currentValue.isFinite()) m.currentValue else 0.0
                    val nextVal = curVal + delta
                    val nextHist = (m.cumulativeHistory + CumulativeHistoryPoint(todayStr, delta, nextVal)).takeLast(365)
                    m.copy(
                        currentValue = nextVal,
                        cumulativeHistory = nextHist
                    )
                } else m
            } else m
        }
    }

    private fun syncImpactTargets(
        targets: List<MeasurableTarget>,
        nowMs: Long,
        triggered: MutableList<String>
    ): List<MeasurableTarget> {
        return targets.map { t ->
            val match = t.status == "active" && t.isReductionTarget != true && (
                t.category.equals("impact", true) ||
                    t.category.equals("relationships", true) ||
                    t.title.contains("kindness", true) ||
                    t.title.contains("impact", true) ||
                    t.unit.contains("deed", true)
                )
            if (match) {
                triggered += t.title
                advanceTargetWithDelta(t, 1.0, nowMs)
            } else t
        }
    }

    private fun formatNum(value: Double): String {
        if (!value.isFinite()) return "0"
        return if (value % 1.0 == 0.0 && value >= Long.MIN_VALUE.toDouble() && value <= Long.MAX_VALUE.toDouble()) {
            value.toLong().toString()
        } else {
            val scaled = value * 10.0
            if (scaled.isFinite() && scaled >= Long.MIN_VALUE.toDouble() && scaled <= Long.MAX_VALUE.toDouble()) {
                (scaled.roundToLong() / 10.0).toString()
            } else {
                value.toString()
            }
        }
    }
}
