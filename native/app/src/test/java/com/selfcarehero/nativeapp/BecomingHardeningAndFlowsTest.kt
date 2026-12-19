package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BecomingRehearsalScript
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BecomingHardeningAndFlowsTest {

    private val today = "2026-12-18"
    private val baseMs = 1_797_630_000_000L

    @Test
    fun generateIdPreventsSameMillisecondCollisionsAcrossAllBecomingOperations() {
        var state = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "focus",
            domainName = "Focus",
            icon = "compass",
            meaningFocus = "habits",
            valuesWhy = "Clarity",
            directionStatement = "I'm practising being someone who starts calmly.",
            boundaryNote = "No late-night exhaustion.",
            todayStr = today,
            nowMs = baseMs
        )
        state = BecomingEngine.createPathway(
            state = state,
            domainKey = "rest",
            domainName = "Rest",
            icon = "moon",
            meaningFocus = "values",
            valuesWhy = "Recovery",
            directionStatement = "I want to get better at winding down.",
            boundaryNote = "No rigid bedtime scores.",
            todayStr = today,
            nowMs = baseMs
        )
        val ids = state.becomingPathways!!.map { it.id }.toSet()
        assertEquals(2, ids.size)

        val pid = state.becomingPathways!!.first().id
        state = BecomingEngine.upsertPractice(
            state,
            pid,
            BecomingPractice(title = "Step A", minimumAction = "Open note", standardAction = "Write 1 line"),
            nowMs = baseMs
        )
        state = BecomingEngine.upsertPractice(
            state,
            pid,
            BecomingPractice(title = "Step B", minimumAction = "Pause", standardAction = "Close tabs"),
            nowMs = baseMs
        )
        val practiceIds = state.becomingPathways!!.first { it.id == pid }.practices.map { it.id }.toSet()
        assertEquals(2, practiceIds.size)

        state = BecomingEngine.addTurningPoint(state, pid, "First pause", "Noticed tension", "learning", today, baseMs)
        state = BecomingEngine.addTurningPoint(state, pid, "Second pause", "Stepped back", "return", today, baseMs)
        val tpIds = state.becomingPathways!!.first { it.id == pid }.turningPoints.map { it.id }.toSet()
        assertEquals(2, tpIds.size)

        val firstPrId = state.becomingPathways!!.first { it.id == pid }.practices.first().id
        val log1 = BecomingEngine.applyPracticeAction(state, pid, firstPrId, "done", todayStr = today, nowMs = baseMs)!!
        val log2 = BecomingEngine.applyPracticeAction(log1.nextState, pid, firstPrId, "not_today", todayStr = today, nowMs = baseMs)!!
        assertNotEquals(log1.logEntry.id, log2.logEntry.id)
    }

    @Test
    fun practiceActionFactualLabelsAdjustedOutcomeNoteBoundAndSameDayDeduplication() {
        val state = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "calm",
            domainName = "Calm",
            icon = "waves",
            meaningFocus = "actions",
            valuesWhy = "Steadiness",
            directionStatement = "A quality I want to express is patience.",
            boundaryNote = "No demanding instant calm.",
            initialPractice = BecomingPractice(
                id = "pr_calm_1",
                title = "Pause before replying",
                minimumAction = "Pause 3 seconds",
                standardAction = "Pause and speak plainly",
                planBAction = "Step away for 1 minute",
                goodEnoughDefinition = "Noticed the urge once today"
            ),
            todayStr = today,
            nowMs = baseMs
        )
        val pid = state.becomingPathways!!.first().id

        val longNote = "x".repeat(900)
        val practiced = BecomingEngine.applyPracticeAction(
            state = state,
            pathwayId = pid,
            practiceId = "pr_calm_1",
            actionType = "done",
            note = longNote,
            todayStr = today,
            nowMs = baseMs + 100L
        )!!
        assertEquals("done", practiced.logEntry.outcome)
        assertTrue(practiced.toastSummary.contains("Practised"))
        assertEquals(600, practiced.logEntry.whatMadeEasier.length)

        val deduped = BecomingEngine.applyPracticeAction(
            state = practiced.nextState,
            pathwayId = pid,
            practiceId = "pr_calm_1",
            actionType = "done",
            todayStr = today,
            nowMs = baseMs + 200L,
            dedupeSameDayPractice = true
        )!!
        assertEquals(1, deduped.nextState.becomingLogs!!.size)
        assertEquals(0, deduped.xpAwarded)
        assertTrue(deduped.toastSummary.contains("no duplicate"))

        val smaller = BecomingEngine.applyPracticeAction(
            state = state,
            pathwayId = pid,
            practiceId = "pr_calm_1",
            actionType = "adapted",
            sizeUsed = "minimum",
            todayStr = today,
            nowMs = baseMs + 300L
        )!!
        assertEquals("adapted", smaller.logEntry.outcome)
        assertEquals("minimum", smaller.logEntry.sizeUsed)
        assertTrue(smaller.toastSummary.contains("Tried a smaller version"))

        val adjusted = BecomingEngine.applyPracticeAction(
            state = state,
            pathwayId = pid,
            practiceId = "pr_calm_1",
            actionType = "adjusted",
            sizeUsed = "adjusted",
            todayStr = today,
            nowMs = baseMs + 400L
        )!!
        assertEquals("adapted", adjusted.logEntry.outcome)
        assertEquals("adjusted", adjusted.logEntry.sizeUsed)
        assertTrue(adjusted.toastSummary.contains("Adjusted"))

        val notToday = BecomingEngine.applyPracticeAction(
            state = state,
            pathwayId = pid,
            practiceId = "pr_calm_1",
            actionType = "not_today",
            todayStr = today,
            nowMs = baseMs + 500L
        )!!
        assertEquals("not_today", notToday.logEntry.outcome)
        assertEquals(0, notToday.xpAwarded)
        assertTrue(notToday.toastSummary.contains("zero penalty"))
    }

    @Test
    fun repeatStatsDeduplicateRapidDoubleTapsWithoutInflatingWeeklyCounts() {
        val state = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "movement",
            domainName = "Movement",
            icon = "dumbbell",
            meaningFocus = "habits",
            valuesWhy = "Energy",
            directionStatement = "I'm practising being someone who moves gently.",
            boundaryNote = "No training through pain.",
            initialPractice = BecomingPractice(
                id = "pr_move",
                title = "Walk",
                minimumAction = "5m walk",
                standardAction = "20m walk",
                weeklyTargetCount = 3
            ),
            todayStr = today,
            nowMs = baseMs
        )
        val pid = state.becomingPathways!!.first().id
        val first = BecomingEngine.applyPracticeAction(state, pid, "pr_move", "adapted", "minimum", todayStr = today, nowMs = baseMs + 10L)!!
        val second = BecomingEngine.applyPracticeAction(first.nextState, pid, "pr_move", "done", "standard", todayStr = today, nowMs = baseMs + 20L)!!

        val stats = BecomingEngine.computeRepeatAndRecoveryStats(
            pathway = second.nextState.becomingPathways!!.first(),
            logs = second.nextState.becomingLogs.orEmpty(),
            todayStr = today
        )
        assertEquals(1, stats.completedThisWeek)
        assertEquals(0, stats.adaptedThisWeek)
        assertEquals(1, stats.totalThisWeek)
        assertEquals(1, stats.activeRunCountSinceReset)
    }

    @Test
    fun movePracticeReordersActivePracticesSafelyAndPreservesArchivedItems() {
        val base = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "craft",
            domainName = "Craft",
            icon = "compass",
            meaningFocus = "goals",
            valuesWhy = "Progress",
            directionStatement = "I want to get better at writing clearly.",
            boundaryNote = "",
            todayStr = today,
            nowMs = baseMs
        )
        val pid = base.becomingPathways!!.first().id
        val populated = base.copy(
            becomingPathways = base.becomingPathways!!.map {
                it.copy(
                    practices = listOf(
                        BecomingPractice(id = "p1", title = "One", minimumAction = "1"),
                        BecomingPractice(id = "p2", title = "Two", minimumAction = "2"),
                        BecomingPractice(id = "p3", title = "Three", minimumAction = "3"),
                        BecomingPractice(id = "p_arch", title = "Old", minimumAction = "old", isArchived = true)
                    )
                )
            }
        )

        val movedDown = BecomingEngine.movePractice(populated, pid, "p1", +1, baseMs + 100L)
        assertEquals(listOf("p2", "p1", "p3", "p_arch"), movedDown.becomingPathways!!.first().practices.map { it.id })

        val movedUp = BecomingEngine.movePractice(movedDown, pid, "p3", -2, baseMs + 200L)
        assertEquals(listOf("p3", "p2", "p1", "p_arch"), movedUp.becomingPathways!!.first().practices.map { it.id })

        val clamped = BecomingEngine.movePractice(movedUp, pid, "p3", -5, baseMs + 300L)
        assertEquals(listOf("p3", "p2", "p1", "p_arch"), clamped.becomingPathways!!.first().practices.map { it.id })

        val noop = BecomingEngine.movePractice(clamped, pid, "p1", 0, baseMs + 400L)
        assertEquals(listOf("p3", "p2", "p1", "p_arch"), noop.becomingPathways!!.first().practices.map { it.id })
    }

    @Test
    fun identityTemplatesGoodEnoughDefinitionAndNonLatinEmojiInputsRoundTripSafely() {
        assertTrue(BecomingEngine.IDENTITY_TEMPLATE_STARTERS.any { it.contains("practising", ignoreCase = true) })
        assertTrue(BecomingEngine.IDENTITY_TEMPLATE_STARTERS.any { it.contains("get better at", ignoreCase = true) })
        assertTrue(BecomingEngine.IDENTITY_TEMPLATE_STARTERS.any { it.contains("quality", ignoreCase = true) })

        val unicodeTitle = "静かな散歩 · مشي هادئ 🌿"
        val goodEnough = "Stepping outside once counts as good enough today ✨"
        val created = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "custom",
            domainName = "Exploring Gently",
            icon = "sparkles",
            meaningFocus = "values",
            valuesWhy = "Kindness",
            directionStatement = "I'm not sure yet — exploring gently: $unicodeTitle",
            boundaryNote = "No pressure",
            initialPractice = BecomingPractice(
                id = "pr_uni",
                title = unicodeTitle,
                minimumAction = "2m breathe or look outside",
                standardAction = "10m gentle walk",
                goodEnoughDefinition = goodEnough
            ),
            todayStr = today,
            nowMs = baseMs
        )
        val encoded = SanctuaryJson.encodeToString(created)
        val decoded = SanctuaryJson.decodeFromString<AppState>(encoded)
        val pathway = decoded.becomingPathways!!.first()
        assertEquals(goodEnough, pathway.practices.first().goodEnoughDefinition)
        val md = BecomingEngine.exportPathwaySummaryMarkdown(pathway, emptyList())
        assertTrue(md.contains("Good enough: $goodEnough"))
        assertTrue(md.contains(unicodeTitle))
    }

    @Test
    fun mentalRehearsalScriptValidationBoundsOptionalGroundingAndStepBuilder() {
        val script = BecomingRehearsalScript(
            situation = "Opening my draft at 9 AM",
            realisticScene = "Desk is slightly messy and I feel hesitant.",
            chosenResponse = "Write one rough sentence for two minutes.",
            likelyDifficulty = "Urge to check messages",
            flexibleResponse = "Put phone in drawer until that one sentence exists.",
            takeaway = "Starting small is enough to begin.",
            includeGrounding = false,
            durationMinutes = 3
        )
        assertTrue(BecomingEngine.validateRehearsalScript(script).ok)

        val stepsNoGrounding = BecomingEngine.buildRehearsalSteps(script, includeGrounding = false)
        assertFalse(stepsNoGrounding.any { it.id == "grounding" })
        assertEquals(5, stepsNoGrounding.size)

        val stepsWithGrounding = BecomingEngine.buildRehearsalSteps(script, includeGrounding = true)
        assertTrue(stepsWithGrounding.first().id == "grounding")
        assertTrue(stepsWithGrounding.first().isOptional)
        assertEquals(6, stepsWithGrounding.size)

        val joined = stepsWithGrounding.joinToString(" ") { "${it.title} ${it.prompt} ${it.textContent}" }.lowercase()
        assertFalse(joined.contains("theta"))
        assertFalse(joined.contains("alpha wave"))
        assertFalse(joined.contains("synaptic"))
        assertFalse(joined.contains("cerebellar"))
        assertFalse(joined.contains("rewir"))

        assertFalse(BecomingEngine.validateRehearsalScript(script.copy(durationMinutes = 0)).ok)
        assertFalse(BecomingEngine.validateRehearsalScript(script.copy(durationMinutes = 30)).ok)
        assertFalse(BecomingEngine.validateRehearsalScript(script.copy(situation = "bad\u0000text")).ok)

        val base = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "focus",
            domainName = "Focus",
            icon = "compass",
            meaningFocus = "habits",
            valuesWhy = "Calm",
            directionStatement = "I'm practising starting without perfection.",
            boundaryNote = "",
            todayStr = today,
            nowMs = baseMs
        )
        val pid = base.becomingPathways!!.first().id
        val saved = BecomingEngine.saveRehearsalScript(base, pid, script, baseMs + 50L)
        val exported = BecomingEngine.exportPathwaySummaryMarkdown(saved.becomingPathways!!.first(), emptyList())
        assertTrue(exported.contains("Mental Rehearsal Note"))
        assertTrue(exported.contains("Starting small is enough to begin."))
    }

    @Test
    fun progressSummaryResetWindowPreservesHistoryAndFourWeekInsightsFilterWorks() {
        val base = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "study",
            domainName = "Study",
            icon = "compass",
            meaningFocus = "goals",
            valuesWhy = "Curiosity",
            directionStatement = "I want to get better at reading slowly.",
            boundaryNote = "",
            initialPractice = BecomingPractice(id = "pr_st", title = "Read", minimumAction = "1 page", standardAction = "10 pages"),
            todayStr = "2026-11-28",
            nowMs = baseMs
        )
        val pid = base.becomingPathways!!.first().id
        val olderLog = BecomingEngine.applyPracticeAction(
            base, pid, "pr_st", "done", todayStr = "2026-11-28", nowMs = baseMs + 100L
        )!!.nextState
        val recentLog = BecomingEngine.applyPracticeAction(
            olderLog, pid, "pr_st", "adapted", "minimum", todayStr = today, nowMs = baseMs + 10_000L
        )!!.nextState

        val summary7 = BecomingEngine.computeInsightsSummary(recentLog, windowDays = 7, todayStr = today, sinceMs = null)
        assertEquals(0, summary7.completionsInWindow)
        assertEquals(1, summary7.adaptationsInWindow)

        val summary28 = BecomingEngine.computeInsightsSummary(recentLog, windowDays = 28, todayStr = today, sinceMs = null)
        assertEquals(1, summary28.completionsInWindow)
        assertEquals(1, summary28.adaptationsInWindow)

        val withReset = recentLog.copy(
            becomingPreferences = BecomingPreferences(progressSummaryResetAtMs = baseMs + 5_000L)
        )
        val afterReset = BecomingEngine.computeInsightsSummary(withReset, windowDays = 28, todayStr = today)
        assertEquals(0, afterReset.completionsInWindow)
        assertEquals(1, afterReset.adaptationsInWindow)
        assertEquals(2, withReset.becomingLogs!!.size) // History preserved!

        val restored = withReset.copy(
            becomingPreferences = withReset.becomingPreferences?.copy(progressSummaryResetAtMs = null)
        )
        assertNull(restored.becomingPreferences?.progressSummaryResetAtMs)
        val summaryRestored = BecomingEngine.computeInsightsSummary(restored, windowDays = 28, todayStr = today)
        assertEquals(1, summaryRestored.completionsInWindow)
    }

    @Test
    fun safetyCopyDirectsToTrustedPersonOrEmergencyServicesWithoutInventedHotlines() {
        val result = BecomingEngine.detectActivationOrDistress("I can't go on and haven't slept")
        assertTrue(result.triggered)
        assertTrue(result.pauseEscalationPrompts)
        assertTrue(result.noticeBody.contains("someone you trust", ignoreCase = true))
        assertTrue(result.noticeBody.contains("emergency services", ignoreCase = true))
        assertFalse(Regex("\\b\\d{3,}\\b").containsMatchIn(result.noticeBody))

        val habitReport = HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(emptyList(), "n1", today)
        assertFalse(habitReport.scienceNote.contains("neural pathway", ignoreCase = true))
    }

    @Test
    fun crossHubTimeBlockCompletionDoesNotDoubleLogExistingBecomingPractice() {
        val base = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "focus",
            domainName = "Focus",
            icon = "compass",
            meaningFocus = "habits",
            valuesWhy = "Calm",
            directionStatement = "I'm practising calm starts.",
            boundaryNote = "",
            initialPractice = BecomingPractice(id = "pr_tb", title = "Deep start", minimumAction = "2m", standardAction = "15m"),
            todayStr = today,
            nowMs = baseMs
        )
        val pid = base.becomingPathways!!.first().id
        val block = TimeBlockTask(
            id = "tb_dup_check",
            title = "Deep start",
            date = today,
            scheduledTime = "09:00",
            estimatedDurationMinutes = 15,
            linkedEntityType = "becoming_practice",
            linkedEntityId = "pr_tb"
        )
        val withBlock = base.copy(timeBlocks = listOf(block))
        val logged = BecomingEngine.applyPracticeAction(
            withBlock, pid, "pr_tb", "done", todayStr = today, nowMs = baseMs + 100L
        )!!.nextState
        assertEquals(1, logged.becomingLogs!!.size)

        val cascaded = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(
            state = logged,
            block = block.copy(completed = true),
            todayStr = today,
            nowMs = baseMs + 200L
        )
        assertEquals(1, cascaded.nextState.becomingLogs!!.size)
    }
}
