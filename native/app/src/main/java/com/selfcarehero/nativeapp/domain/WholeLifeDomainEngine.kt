package com.selfcarehero.nativeapp.domain

import kotlin.math.roundToInt

data class WholeLifeDomainReadiness(
    val domain: WholeLifeDomainSpec,
    val baselineScoreAvg: Double,
    val targetScoreAvg: Double,
    val completedLessons: Int,
    val totalLessons: Int,
    val exercisePassed: Boolean,
    val actionsLogged: Int,
    val linkedGoalsCount: Int,
    val linkedBlocksCount: Int,
    val readinessPct: Int,
    val nextStepHint: String
)

data class WholeLifePortfolioSummary(
    val domains: List<WholeLifeDomainReadiness>,
    val avgReadinessPct: Int,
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
    private val validDomainIds = WholeLifeDomainCatalog.DOMAINS.map { it.id }.toSet()
    private val validLessonIds = WholeLifeDomainCatalog.DOMAINS.flatMap { it.lessons }.map { it.id }.toSet()
    private val validExerciseIds = WholeLifeDomainCatalog.DOMAINS.map { it.exercise.id }.toSet()

    fun sanitizeState(raw: WholeLifeProgressState?): WholeLifeProgressState {
        if (raw == null) return WholeLifeProgressState()
        return WholeLifeProgressState(
            activeDomainId = raw.activeDomainId.takeIf { it in validDomainIds } ?: WholeLifeDomainCatalog.DOMAINS.first().id,
            completedLessonIds = raw.completedLessonIds.filter { it in validLessonIds }.distinct(),
            completedExerciseIds = raw.completedExerciseIds.filter { it in validExerciseIds }.distinct(),
            practicalActionCounts = raw.practicalActionCounts
                .filterKeys { it in validDomainIds }
                .mapValues { (_, v) -> v.coerceIn(0, 1000) },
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
        return clean.copy(completedLessonIds = next, updatedAtMs = nowMs)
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
            nextProgress = clean.copy(completedExerciseIds = nextEx, updatedAtMs = nowMs),
            isCorrect = ok,
            explanation = dom.exercise.explanation
        )
    }

    fun incrementPracticalAction(
        progress: WholeLifeProgressState,
        domainId: String,
        nowMs: Long = System.currentTimeMillis()
    ): WholeLifeProgressState {
        if (domainId !in validDomainIds) return sanitizeState(progress)
        val clean = sanitizeState(progress)
        val updatedCounts = clean.practicalActionCounts.toMutableMap()
        updatedCounts[domainId] = ((updatedCounts[domainId] ?: 0) + 1).coerceIn(0, 1000)
        return clean.copy(practicalActionCounts = updatedCounts, updatedAtMs = nowMs)
    }

    fun computeDomainReadiness(
        state: AppState,
        domain: WholeLifeDomainSpec
    ): WholeLifeDomainReadiness {
        val progress = sanitizeState(state.wholeLifeProgress)
        val linkedScorecards = state.connectedDomains.orEmpty().filter { it.key in domain.linkedScorecardKeys }
        val baselineAvg = if (linkedScorecards.isNotEmpty()) {
            linkedScorecards.map { it.baseline.currentScore.toDouble() }.average()
        } else 5.0
        val targetAvg = if (linkedScorecards.isNotEmpty()) {
            linkedScorecards.map { it.baseline.targetScore.toDouble() }.average()
        } else 8.0

        val completedLessons = domain.lessons.count { it.id in progress.completedLessonIds }
        val totalLessons = domain.lessons.size
        val exercisePassed = domain.exercise.id in progress.completedExerciseIds
        val actionsLogged = progress.practicalActionCounts[domain.id] ?: 0

        val scorecardIds = linkedScorecards.map { it.id }.toSet()
        val linkedGoals = state.roadmapGoals.count { g ->
            g.domainId != null && (g.domainId in scorecardIds || g.domainId in domain.linkedScorecardKeys)
        }
        val linkedBlocks = state.timeBlocks.orEmpty().count { b ->
            (b.linkedEntityType == "domain" && b.linkedEntityId in scorecardIds) ||
                (domain.id == "wl_money_ventures" && b.linkedEntityType == "money_pillar")
        }

        val baseRatio = (baselineAvg / 10.0).coerceIn(0.0, 1.0)
        val lessonRatio = if (totalLessons > 0) completedLessons.toDouble() / totalLessons.toDouble() else 0.0
        val checkRatio = if (exercisePassed) 1.0 else 0.0
        val actionRatio = ((actionsLogged + linkedGoals + linkedBlocks).toDouble() / 2.0).coerceIn(0.0, 1.0)
        val readinessPct = (baseRatio * 40.0 + lessonRatio * 30.0 + checkRatio * 20.0 + actionRatio * 10.0).roundToInt()

        val nextStepHint = when {
            completedLessons < totalLessons -> {
                val nextLesson = domain.lessons.firstOrNull { it.id !in progress.completedLessonIds }
                if (nextLesson != null) "Read '${nextLesson.title}' (${nextLesson.durationMinutes}m)"
                else domain.microChallengeTitle
            }
            !exercisePassed -> "Complete ${domain.shortTitle} scenario check"
            actionsLogged == 0 && linkedBlocks == 0 -> domain.microChallengeTitle
            else -> domain.microChallengeTitle
        }

        return WholeLifeDomainReadiness(
            domain = domain,
            baselineScoreAvg = ((baselineAvg * 10.0).roundToInt() / 10.0),
            targetScoreAvg = ((targetAvg * 10.0).roundToInt() / 10.0),
            completedLessons = completedLessons,
            totalLessons = totalLessons,
            exercisePassed = exercisePassed,
            actionsLogged = actionsLogged,
            linkedGoalsCount = linkedGoals,
            linkedBlocksCount = linkedBlocks,
            readinessPct = readinessPct,
            nextStepHint = nextStepHint
        )
    }

    fun computePortfolioSummary(state: AppState): WholeLifePortfolioSummary {
        val domains = WholeLifeDomainCatalog.DOMAINS.map { computeDomainReadiness(state, it) }
        val avgReadiness = if (domains.isNotEmpty()) domains.map { it.readinessPct }.average().roundToInt() else 0
        val masteredExercises = domains.count { it.exercisePassed }
        val completedLessons = domains.sumOf { it.completedLessons }
        val totalLessons = domains.sumOf { it.totalLessons }
        return WholeLifePortfolioSummary(
            domains = domains,
            avgReadinessPct = avgReadiness,
            masteredExercisesCount = masteredExercises,
            completedLessonsCount = completedLessons,
            totalLessonsCount = totalLessons,
            strongestDomain = domains.maxByOrNull { it.readinessPct },
            bottleneckDomain = domains.minByOrNull { it.readinessPct }
        )
    }
}
