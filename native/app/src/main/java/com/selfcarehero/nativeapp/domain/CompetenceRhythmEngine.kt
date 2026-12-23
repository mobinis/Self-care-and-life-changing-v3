package com.selfcarehero.nativeapp.domain

import kotlin.math.roundToInt

enum class CompetenceStage(
    val order: Int,
    val label: String,
    val description: String
) {
    EXPOSED(0, "Exposed", "Discovered the domain"),
    RECOGNIZES(1, "Recognizes", "Spotting core patterns"),
    EXPLAINS(2, "Explains", "Completed a lesson or recall"),
    PRACTICED(3, "Practiced", "Passed check or tried action"),
    APPLIED(4, "Applied", "Lesson + check + real action"),
    CONSISTENT(5, "Consistent", "Repeated real-world practice"),
    TEACHABLE(6, "Teachable", "Sustained mastery ready to share")
}

data class DomainCompetenceItem(
    val id: String,
    val label: String,
    val stage: CompetenceStage,
    val lessonsDone: Int,
    val totalLessons: Int,
    val exercisePassed: Boolean,
    val actionsLogged: Int
)

data class CompetenceSummary(
    val items: List<DomainCompetenceItem>,
    val countsByStage: Map<CompetenceStage, Int>,
    val avgStageIndex: Double,
    val appliedOrHigherCount: Int,
    val nextGentleStep: String
)

data class WeeklyRhythmDay(
    val date: String,
    val isActive: Boolean,
    val eventsCount: Int,
    val blocksDone: Int,
    val journalCount: Int
)

data class WeeklyRhythmSummary(
    val days: List<WeeklyRhythmDay>,
    val activeDaysCount: Int,
    val restDaysCount: Int,
    val totalMoments: Int,
    val rhythmLabel: String,
    val guiltFreeMessage: String,
    val recoveryNote: String
)

object CompetenceRhythmEngine {

    fun classifyStage(
        lessonsDone: Int,
        totalLessons: Int,
        exercisePassed: Boolean,
        actionsLogged: Int,
        recallCount: Int = 0
    ): CompetenceStage {
        val safeTotal = totalLessons.coerceAtLeast(1)
        val done = lessonsDone.coerceAtLeast(0)
        val actions = actionsLogged.coerceAtLeast(0)
        val recall = recallCount.coerceAtLeast(0)

        return when {
            done >= safeTotal && exercisePassed && actions >= 5 -> CompetenceStage.TEACHABLE
            done >= safeTotal && exercisePassed && actions >= 3 -> CompetenceStage.CONSISTENT
            done >= 1 && exercisePassed && actions >= 1 -> CompetenceStage.APPLIED
            exercisePassed || actions >= 2 -> CompetenceStage.PRACTICED
            done >= 1 || recall >= 1 -> CompetenceStage.EXPLAINS
            actions >= 1 -> CompetenceStage.RECOGNIZES
            else -> CompetenceStage.EXPOSED
        }
    }

    fun computeCompetenceSummary(state: AppState): CompetenceSummary {
        val wl = WholeLifeDomainEngine.sanitizeState(state.wholeLifeProgress)
        val lessonSet = wl.completedLessonIds.toSet()
        val exerciseSet = wl.completedExerciseIds.toSet()

        val items = mutableListOf<DomainCompetenceItem>()
        for (dom in WholeLifeDomainCatalog.DOMAINS) {
            val done = dom.lessons.count { it.id in lessonSet }
            val passed = dom.exercise.id in exerciseSet
            val actions = wl.practicalActionCounts[dom.id] ?: 0
            items += DomainCompetenceItem(
                id = dom.id,
                label = dom.shortTitle,
                stage = classifyStage(
                    lessonsDone = done,
                    totalLessons = dom.lessons.size,
                    exercisePassed = passed,
                    actionsLogged = actions
                ),
                lessonsDone = done,
                totalLessons = dom.lessons.size,
                exercisePassed = passed,
                actionsLogged = actions
            )
        }

        val mp = MoneyPillarEngine.sanitizeState(state.moneyPillar)
        val moneyDone = mp.lessonProgress.values.count { it.explored || it.exercisePassed || it.reflectionSubmitted }
        val moneyActions = mp.transactions.size + mp.ventures.size + mp.deliveries.size + mp.leads.size
        val moneyPassed = mp.exerciseAttempts.any { it.passed }
        items += DomainCompetenceItem(
            id = "pillar_money",
            label = "Money & Ventures",
            stage = classifyStage(
                lessonsDone = moneyDone,
                totalLessons = 6,
                exercisePassed = moneyPassed,
                actionsLogged = moneyActions
            ),
            lessonsDone = moneyDone,
            totalLessons = moneyDone.coerceAtLeast(6),
            exercisePassed = moneyPassed,
            actionsLogged = moneyActions
        )

        state.clxLibrary?.let { lib ->
            lib.packages.values.forEach { pkg ->
                val prog = lib.progressByPackage[pkg.manifest.packageId]
                val totalUnits = pkg.modules.sumOf { it.units.size }.coerceAtLeast(1)
                val doneUnits = prog?.completedUnitIds?.size ?: 0
                val passedChecks = prog?.exerciseResults?.values?.count { it.passed } ?: 0
                val cues = prog?.timestampNotes?.size ?: 0
                if (doneUnits > 0 || passedChecks > 0 || cues > 0) {
                    items += DomainCompetenceItem(
                        id = "clx_${pkg.manifest.packageId}",
                        label = pkg.manifest.title,
                        stage = classifyStage(
                            lessonsDone = doneUnits,
                            totalLessons = totalUnits,
                            exercisePassed = passedChecks > 0,
                            actionsLogged = cues + passedChecks
                        ),
                        lessonsDone = doneUnits,
                        totalLessons = totalUnits,
                        exercisePassed = passedChecks > 0,
                        actionsLogged = cues + passedChecks
                    )
                }
            }
        }

        val counts = linkedMapOf<CompetenceStage, Int>()
        CompetenceStage.entries.forEach { counts[it] = 0 }
        var sumOrder = 0
        var appliedPlus = 0
        items.forEach { item ->
            counts[item.stage] = (counts[item.stage] ?: 0) + 1
            sumOrder += item.stage.order
            if (item.stage.order >= CompetenceStage.APPLIED.order) appliedPlus += 1
        }

        val avgIdx = if (items.isEmpty()) 0.0 else ((sumOrder.toDouble() / items.size) * 10.0).roundToInt() / 10.0
        val firstExplains = items.firstOrNull { it.stage == CompetenceStage.EXPLAINS }
        val firstExposed = items.firstOrNull { it.stage == CompetenceStage.EXPOSED }
        val nextStep = when {
            firstExplains != null -> "Try one quick practice check in ${firstExplains.label} to move from Explains to Practiced."
            firstExposed != null -> "Read one short lesson in ${firstExposed.label} when you have 5 calm minutes."
            else -> "Pick one steady domain to summarize in your own words this week."
        }

        return CompetenceSummary(
            items = items,
            countsByStage = counts,
            avgStageIndex = avgIdx,
            appliedOrHigherCount = appliedPlus,
            nextGentleStep = nextStep
        )
    }

    fun computeWeeklyRhythm(
        state: AppState,
        today: String,
        journalMetadataById: Map<String, JournalHubMetadata> = emptyMap()
    ): WeeklyRhythmSummary {
        val timeBlocks = state.timeBlocks.orEmpty()
        val days = (6 downTo 0).map { offset ->
            val date = DateTimeUtils.addDays(today, -offset)
            val eventsCount = state.ev.count { it.d == date }
            val blocksDone = timeBlocks.count { it.date == date && (it.completed || it.outcome == "completed") }
            val journalCount = state.jr.count { entry ->
                entry.d == date && journalMetadataById[entry.id]?.deletedAtMs == null
            }
            WeeklyRhythmDay(
                date = date,
                isActive = eventsCount > 0 || blocksDone > 0 || journalCount > 0,
                eventsCount = eventsCount,
                blocksDone = blocksDone,
                journalCount = journalCount
            )
        }

        val active = days.count { it.isActive }
        val rest = 7 - active
        val moments = days.sumOf { it.eventsCount + it.blocksDone + it.journalCount }

        val (label, msg, note) = when {
            active == 0 -> Triple(
                "Rest & Recovery Week",
                "Zero check-ins is allowed. Returning whenever you are ready counts as progress.",
                "Start with one gentle 2-minute reflection or anchor whenever energy allows."
            )
            active <= 2 -> Triple(
                "Gentle Spark",
                "$active active day${if (active == 1) "" else "s"} with $rest restorative rest day${if (rest == 1) "" else "s"}. Small returns rebuild momentum cleanly.",
                "No streak debt here — protect your energy and keep one light step in sight."
            )
            active <= 5 -> Triple(
                "Steady Cadence",
                "$active active days balanced with $rest recovery day${if (rest == 1) "" else "s"}. Sustainable rhythm beats burnout.",
                "Rest days consolidate learning and keep consistency calm over months."
            )
            else -> Triple(
                "Full Flow",
                "$active active days this week ($moments logged moments). Leave deliberate breathing room.",
                if (rest == 0) {
                    "Consider protecting one quiet low-demand evening so full flow stays sustainable."
                } else {
                    "Strong cadence with built-in recovery space."
                }
            )
        }

        return WeeklyRhythmSummary(
            days = days,
            activeDaysCount = active,
            restDaysCount = rest,
            totalMoments = moments,
            rhythmLabel = label,
            guiltFreeMessage = msg,
            recoveryNote = note
        )
    }
}
