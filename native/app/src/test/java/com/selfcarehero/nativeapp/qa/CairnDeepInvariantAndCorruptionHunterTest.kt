package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GrowthScienceEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeAtlasEntry
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.SM2Algorithm
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SM2State
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.WellnessAndNutritionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Random

/**
 * Deep property-based, invariant, boundary, and data-corruption bug-hunter suite.
 * Exercises extreme NaN/Infinity/negative/overflow inputs discovered in our root-cause audit
 * so regressions cannot hide behind happy-path tests.
 */
class CairnDeepInvariantAndCorruptionHunterTest {

    private val fixedClock: Clock = Clock.fixed(
        Instant.parse("2026-12-20T12:00:00Z"),
        ZoneOffset.UTC
    )
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val slotLabelRegex = Regex("^(1[0-2]|[1-9]):[0-5]\\d (AM|PM)$")
    private val time24Regex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    @Test
    fun sm2EnginesHoldInvariantsAcrossHostileValuesAnd500RandomReviews() {
        val hostileEfs = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -10.0, 0.0, 0.5, 1e9)
        val hostileReps = listOf(Int.MIN_VALUE, -5, 0, 1, 100, Int.MAX_VALUE - 1)
        val hostileIntervals = listOf(Int.MIN_VALUE, -30, 0, 1, 365, 999_999, Int.MAX_VALUE)
        val hostileGrades = listOf(-10, 0, 1, 2, 3, 4, 5, 42)

        for (ef in hostileEfs) {
            for (reps in hostileReps) {
                for (interval in hostileIntervals) {
                    for (grade in hostileGrades) {
                        val legacy = SM2Algorithm.calculate(
                            previous = SM2State(repetitions = reps, intervalDays = interval, easeFactor = ef),
                            grade = grade,
                            clock = fixedClock
                        )
                        assertTrue("easeFactor must be finite: $legacy", legacy.easeFactor.isFinite())
                        assertTrue("easeFactor in 1.3..5.0: $legacy", legacy.easeFactor in 1.3..5.0)
                        assertTrue("intervalDays in 1..3650: $legacy", legacy.intervalDays in 1..3650)
                        assertTrue("repetitions >= 0: $legacy", legacy.repetitions >= 0)
                        assertTrue("nextReviewDate must be ISO: ${legacy.nextReviewDate}", isoDateRegex.matches(legacy.nextReviewDate))
                        if (grade.coerceIn(0, 5) < 3) {
                            assertEquals(0, legacy.repetitions)
                            assertEquals(1, legacy.intervalDays)
                        }

                        val modern = SpacedRepetitionEngine.calculateSM2(
                            input = SM2ReviewInput(grade = grade, repetitions = reps, easeFactor = ef, intervalDays = interval),
                            fromDateStr = "2026-12-20",
                            clock = fixedClock
                        )
                        assertTrue("modern easeFactor finite: $modern", modern.easeFactor.isFinite())
                        assertTrue("modern easeFactor in 1.3..5.0: $modern", modern.easeFactor in 1.3..5.0)
                        assertTrue("modern intervalDays in 1..3650: $modern", modern.intervalDays in 1..3650)
                        assertTrue("modern repetitions >= 0: $modern", modern.repetitions >= 0)
                        assertTrue("modern nextReviewDate ISO: ${modern.nextReviewDate}", isoDateRegex.matches(modern.nextReviewDate))
                    }
                }
            }
        }

        val rng = Random(20261220L)
        var state = SM2State()
        repeat(500) {
            val grade = rng.nextInt(6)
            val res = SM2Algorithm.calculate(state, grade, fixedClock)
            assertTrue(res.easeFactor.isFinite() && res.easeFactor in 1.3..5.0)
            assertTrue(res.intervalDays in 1..3650)
            assertTrue(res.repetitions >= 0)
            assertTrue(isoDateRegex.matches(res.nextReviewDate))
            state = SM2State(
                repetitions = res.repetitions,
                intervalDays = res.intervalDays,
                easeFactor = res.easeFactor,
                nextReviewDate = res.nextReviewDate
            )
        }
    }

    @Test
    fun analyticsMultiAxisRadarSurvivesZeroNegativeAndExtremeDayWindows() {
        val emptyState = SeedDataFactory.createInitialState()
        listOf(Int.MIN_VALUE, -365, -1, 0, 1, 7, 30, 365).forEach { days ->
            val radar = AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(emptyState, days = days, clock = fixedClock)
            assertEquals(5, radar.dimensions.size)
            assertTrue("symmetry in 0..100 for days=$days: ${radar.overallSymmetryScore}", radar.overallSymmetryScore in 0..100)
            radar.dimensions.forEach { dim ->
                assertTrue("${dim.key} score in 0..100 for days=$days: ${dim.score}", dim.score in 0..100)
            }
            if (radar.dimensions.all { it.score == 0 }) {
                assertEquals(0, radar.overallSymmetryScore)
            }
        }
    }

    @Test
    fun wellnessSummarySurvivesNaNInfinityAndNegativeTrackerValues() {
        val base = SeedDataFactory.createInitialState()
        val hostileItems = listOf(
            LifeAtlasItem(
                id = "w_hyd",
                title = "Hydration",
                blueprintId = WellnessAndNutritionEngine.BP_WATER,
                targetValue = Double.NaN,
                unit = "glasses"
            ),
            LifeAtlasItem(
                id = "w_pro",
                title = "Protein",
                blueprintId = WellnessAndNutritionEngine.BP_PROTEIN,
                targetValue = Double.POSITIVE_INFINITY,
                unit = "g"
            ),
            LifeAtlasItem(
                id = "w_caf",
                title = "Caffeine",
                blueprintId = WellnessAndNutritionEngine.BP_CAFFEINE,
                targetValue = 0.0,
                unit = "mg"
            ),
            LifeAtlasItem(
                id = "w_home",
                title = "Home-cooked meals",
                blueprintId = WellnessAndNutritionEngine.BP_HOME_COOKED,
                targetValue = Double.NEGATIVE_INFINITY,
                unit = "meals"
            )
        )
        val hostileLogs = listOf(
            LifeAtlasEntry(id = "l1", itemId = "w_hyd", dateStr = "2026-12-20", delta = Double.NaN),
            LifeAtlasEntry(id = "l2", itemId = "w_pro", dateStr = "2026-12-20", delta = Double.POSITIVE_INFINITY),
            LifeAtlasEntry(id = "l3", itemId = "w_caf", dateStr = "2026-12-20", delta = -50.0),
            LifeAtlasEntry(id = "l4", itemId = "w_home", dateStr = "2026-12-20", delta = Double.NaN)
        )
        val summary = WellnessAndNutritionEngine.buildSummary(
            state = base.copy(lifeAtlasItems = hostileItems, lifeAtlasLogs = hostileLogs),
            todayStr = "2026-12-20"
        )
        val pct = summary.wellnessScorePct
        if (pct != null) {
            assertTrue("wellnessScorePct must be in 0..100: $pct", pct in 0..100)
        }
        assertTrue("homeCookedThisWeek >= 0", summary.homeCookedThisWeek >= 0)
        assertTrue("homeCookedTarget >= 1", summary.homeCookedTarget >= 1)
        assertFalse("coachingNudge must never leak NaN: ${summary.coachingNudge}", summary.coachingNudge.contains("NaN"))
        assertFalse("coachingNudge must never leak Infinity: ${summary.coachingNudge}", summary.coachingNudge.contains("Infinity"))
    }

    @Test
    fun growthScienceSurvivesPoisonedMetricsAndNaNEaseFactors() {
        val poisonedMetric = CompoundingMetric(
            id = "cm_bad",
            goalId = "g_bad",
            unit = "pages",
            baselineValue = Double.NaN,
            currentValue = Double.POSITIVE_INFINITY,
            targetValue = Double.NaN,
            cumulativeHistory = listOf(
                CumulativeHistoryPoint(date = "2026-12-20", delta = Double.NEGATIVE_INFINITY, value = Double.NaN)
            )
        )
        val comp = GrowthScienceEngine.computeCompoundingAnalytics(poisonedMetric, "2026-12-20")
        assertTrue(comp.progressPct in 0..100)
        assertTrue(comp.lallyAutomaticityPct in 0..100)

        val items = listOf(
            LearnedItem(
                id = "li_nan",
                title = "Poisoned EF",
                easeFactor = Double.NaN,
                repetitions = -3,
                intervalDays = -10,
                nextReviewDate = "2026-12-01"
            ),
            LearnedItem(
                id = "li_inf",
                title = "Infinity EF",
                easeFactor = Double.POSITIVE_INFINITY,
                repetitions = 4,
                intervalDays = Int.MAX_VALUE,
                nextReviewDate = "2026-12-25",
                masteryLevel = "mastered"
            )
        )
        val mem = GrowthScienceEngine.computeMemoryRetentionScience(items, "2026-12-20")
        assertTrue(mem.meanEaseFactor.isFinite() && mem.meanEaseFactor in 1.3..5.0)
        assertTrue(mem.retentionIndexPct in 0..100)
        assertTrue(mem.retainedRatioPct in 0..100)
    }

    @Test
    fun dateTimeFormattingHoldsStrictInvariantsAcrossHostileInputs() {
        val badSlots = listOf("", " ", "-5:9", "25:125", "00:00", "12:00", "23:59", "abc:xyz", "9:5", "100:-30")
        badSlots.forEach { slot ->
            val label = DateTimeUtils.formatTimeSlotLabel(slot)
            assertTrue("formatTimeSlotLabel('$slot') produced invalid '$label'", slotLabelRegex.matches(label))
        }
        for (mins in -2880..4320 step 17) {
            val formatted = DateTimeUtils.formatMinutesToTime(mins)
            assertTrue("formatMinutesToTime($mins) produced invalid '$formatted'", time24Regex.matches(formatted))
        }
        assertEquals("2024-02-29", DateTimeUtils.addDays("2024-02-28", 1))
        assertEquals("2024-03-01", DateTimeUtils.addDays("2024-02-29", 1))
        assertEquals("2026-03-01", DateTimeUtils.addDays("2026-02-28", 1))
        assertEquals(1, DateTimeUtils.daysBetween("2026-12-31", "2027-01-01"))
    }

    @Test
    fun crossHubTargetProgressCascadeRejectsNaNAndMissingTargetWithoutCrash() {
        val state = SeedDataFactory.createInitialState()
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { badDelta ->
            val res = CrossHubSynergyEngine.applyTargetProgressCascade(
                state = state,
                targetId = "nonexistent",
                deltaValue = badDelta,
                notes = null,
                todayStr = "2026-12-20",
                nowMs = 1000L
            )
            assertEquals(state, res.nextState)
        }
        val missingRes = CrossHubSynergyEngine.applyTargetProgressCascade(
            state = state,
            targetId = "missing_target_id",
            deltaValue = 1.0,
            notes = null,
            todayStr = "2026-12-20",
            nowMs = 1000L
        )
        assertEquals(state, missingRes.nextState)
    }
}
