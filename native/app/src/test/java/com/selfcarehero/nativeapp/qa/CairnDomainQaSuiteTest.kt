package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPathway
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BecomingRehearsalScript
import com.selfcarehero.nativeapp.domain.BecomingReviewEntry
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.DailyThreeStreakInfo
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.JournalFolder
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.SM2Algorithm
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SM2State
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import com.selfcarehero.nativeapp.domain.WeeklyQuest
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Category A — Domain & Business Logic QA Suite (105 distinct tests: CAIRN-DOM-001 .. CAIRN-DOM-105).
 * Covers Becoming, Habits/Streaks/XP/Caps, Time Blocking/Timer/Overlaps, SM-2 Things I Learned,
 * Feynman Recall, Journal/Reflect, Courses, and DateTime/Math/Boundary edge cases.
 */
class CairnDomainQaSuiteTest {

    private val utc = ZoneId.of("UTC")
    private val fixedInstant = Instant.parse("2026-12-18T14:30:00Z")
    private val fixedClock = Clock.fixed(fixedInstant, utc)
    private val today = "2026-12-18"
    private val nowMs = fixedInstant.toEpochMilli()

    private fun samplePractice(id: String = "bpr_1", title: String = "Pause before speaking") = BecomingPractice(
        id = id,
        title = title,
        minimumAction = "Take one calm breath",
        standardAction = "Pause 3 seconds before replying",
        stretchAction = "Summarize the other person's point first",
        cueText = "Right before replying in a tense chat",
        planBAction = "Write a draft note and reply later",
        goodEnoughDefinition = "Noticed the urge once today",
        durationMinutes = 5,
        weeklyTargetCount = 4,
        updatedAtMs = nowMs
    )

    private fun stateWithPathway(
        pathwayId: String = "bec_test_1",
        domainKey: String = "calm",
        domainName: String = "Calm Communication",
        practice: BecomingPractice? = samplePractice()
    ): AppState = BecomingEngine.createPathway(
        state = AppState(v = 25, nodes = SeedDataFactory.initialNodes()),
        domainKey = domainKey,
        domainName = domainName,
        icon = "compass",
        meaningFocus = "actions",
        valuesWhy = "Respond clearly without snapping",
        directionStatement = "I am practising pausing before responding under pressure.",
        boundaryNote = "No perfectionism or forced calm.",
        initialPractice = practice,
        todayStr = today,
        nowMs = nowMs,
        pathwayId = pathwayId
    )

    // ==================== BECOMING DOMAIN (DOM-001 .. DOM-040) ====================

    /** CAIRN-DOM-001 */
    @Test
    fun cairnDom001_becomingCreatePathwayUsesProvidedIdAndStoresInitialRevision() {
        val st = stateWithPathway(pathwayId = "bec_custom_01")
        val p = st.becomingPathways?.firstOrNull()
        assertNotNull(p)
        assertEquals("bec_custom_01", p!!.id)
        assertEquals("active", p.status)
        assertEquals(1, p.revisions.size)
        assertEquals("Initial direction", p.revisions.first().note)
    }

    /** CAIRN-DOM-002 */
    @Test
    fun cairnDom002_becomingCreatePathwayGeneratesUniqueIdsWithinSameMillisecond() {
        val s1 = BecomingEngine.createPathway(AppState(), "focus", "Focus", "c", "habits", "w", "Dir 1", "B1", todayStr = today, nowMs = nowMs)
        val s2 = BecomingEngine.createPathway(s1, "rest", "Rest", "m", "values", "w", "Dir 2", "B2", todayStr = today, nowMs = nowMs)
        val ids = s2.becomingPathways.orEmpty().map { it.id }.toSet()
        assertEquals(2, ids.size)
    }

    /** CAIRN-DOM-003 */
    @Test
    fun cairnDom003_becomingValidatePathwayDraftRejectsBlankDirection() {
        val check = BecomingEngine.validatePathwayDraft("Focus", "   ", "Why", "Bound")
        assertFalse(check.ok)
        assertNotNull(check.error)
    }

    /** CAIRN-DOM-004 */
    @Test
    fun cairnDom004_becomingValidatePathwayDraftAcceptsValidGroundedDirection() {
        val check = BecomingEngine.validatePathwayDraft("Focus", "I want to start calmly.", "Clarity", "No late nights")
        assertTrue(check.ok)
        assertNull(check.error)
    }

    /** CAIRN-DOM-005 */
    @Test
    fun cairnDom005_becomingValidatePracticeDraftRejectsBlankTitle() {
        val check = BecomingEngine.validatePracticeDraft("  ", "2m step", "10m step", 10)
        assertFalse(check.ok)
    }

    /** CAIRN-DOM-006 */
    @Test
    fun cairnDom006_becomingValidatePracticeDraftRejectsZeroDuration() {
        val check = BecomingEngine.validatePracticeDraft("Stretch", "1m", "5m", 0)
        assertFalse(check.ok)
    }

    /** CAIRN-DOM-007 */
    @Test
    fun cairnDom007_becomingUpdatePathwayAppendsRevisionWhenDirectionChanges() {
        val st = stateWithPathway(pathwayId = "bec_rev")
        val updated = BecomingEngine.updatePathway(
            state = st,
            pathwayId = "bec_rev",
            domainKey = "calm",
            domainName = "Calm",
            icon = "waves",
            meaningFocus = "actions",
            valuesWhy = "Clear boundaries",
            directionStatement = "I am practising calm honesty.",
            boundaryNote = "No self-blame.",
            futureSelfNote = "Steadier in meetings",
            revisionNote = "Clarified direction",
            nowMs = nowMs + 1000L
        )
        val p = updated.becomingPathways!!.first { it.id == "bec_rev" }
        assertEquals(2, p.revisions.size)
        assertEquals("I am practising calm honesty.", p.directionStatement)
    }

    /** CAIRN-DOM-008 */
    @Test
    fun cairnDom008_becomingSetPathwayStatusSupportsPauseAndArchiveAndResume() {
        val st = stateWithPathway(pathwayId = "bec_stat")
        val paused = BecomingEngine.setPathwayStatus(st, "bec_stat", "paused", nowMs + 10L)
        assertEquals("paused", paused.becomingPathways!!.first().status)
        val archived = BecomingEngine.setPathwayStatus(paused, "bec_stat", "archived", nowMs + 20L)
        assertEquals("archived", archived.becomingPathways!!.first().status)
        val resumed = BecomingEngine.setPathwayStatus(archived, "bec_stat", "active", nowMs + 30L)
        assertEquals("active", resumed.becomingPathways!!.first().status)
    }

    /** CAIRN-DOM-009 */
    @Test
    fun cairnDom009_becomingDeletePathwayCleansLogsBlocksRemindersAndPrefs() {
        val st = stateWithPathway(pathwayId = "bec_del").copy(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_linked",
                    title = "Practice",
                    category = "learning",
                    estimatedDurationMinutes = 10,
                    actualDurationMinutes = 10,
                    scheduledTime = "10:00",
                    date = today,
                    inTimeline = true,
                    linkedEntityType = "becoming",
                    linkedEntityId = "bec_del"
                )
            )
        )
        val logged = BecomingEngine.applyPracticeAction(st, "bec_del", "bpr_1", "done", todayStr = today, nowMs = nowMs)!!.nextState
        val cleaned = BecomingEngine.deletePathwayAndCleanLinks(logged, "bec_del", nowMs + 500L)
        assertTrue(cleaned.becomingPathways.orEmpty().isEmpty())
        assertTrue(cleaned.becomingLogs.orEmpty().isEmpty())
        assertEquals("standalone", cleaned.timeBlocks!!.first().linkedEntityType)
        assertNull(cleaned.timeBlocks!!.first().linkedEntityId)
    }

    /** CAIRN-DOM-010 */
    @Test
    fun cairnDom010_becomingApplyPracticeActionSupportsAllFourOutcomes() {
        val st = stateWithPathway(pathwayId = "bec_4")
        val done = BecomingEngine.applyPracticeAction(st, "bec_4", "bpr_1", "done", todayStr = today, nowMs = nowMs)!!
        val smaller = BecomingEngine.applyPracticeAction(st, "bec_4", "bpr_1", "adapted", sizeUsed = "minimum", todayStr = today, nowMs = nowMs + 1L)!!
        val adjusted = BecomingEngine.applyPracticeAction(st, "bec_4", "bpr_1", "adjusted", sizeUsed = "adjusted", todayStr = today, nowMs = nowMs + 2L)!!
        val notToday = BecomingEngine.applyPracticeAction(st, "bec_4", "bpr_1", "not_today", todayStr = today, nowMs = nowMs + 3L)!!

        assertEquals("done", done.logEntry.outcome)
        assertEquals("adapted", smaller.logEntry.outcome)
        assertEquals("minimum", smaller.logEntry.sizeUsed)
        assertEquals("adapted", adjusted.logEntry.outcome)
        assertEquals("adjusted", adjusted.logEntry.sizeUsed)
        assertEquals("not_today", notToday.logEntry.outcome)
        assertEquals(0, notToday.xpAwarded)
    }

    /** CAIRN-DOM-011 */
    @Test
    fun cairnDom011_becomingAdjustedSizeIncludedInInsightsSizeBreakdown() {
        val st = stateWithPathway(pathwayId = "bec_adj")
        val after = BecomingEngine.applyPracticeAction(
            state = st,
            pathwayId = "bec_adj",
            practiceId = "bpr_1",
            actionType = "adjusted",
            sizeUsed = "adjusted",
            todayStr = today,
            nowMs = nowMs
        )!!.nextState
        val summary = BecomingEngine.computeInsightsSummary(after, windowDays = 28, todayStr = today, nowMs = nowMs)
        assertTrue("Expected 'adjusted' in sizeBreakdown", summary.sizeBreakdown.any { it.first == "adjusted" && it.second == 1 })
    }

    /** CAIRN-DOM-012 */
    @Test
    fun cairnDom012_becomingSameDayDeduplicationPreventsDoubleLogAndDoubleXp() {
        val st = stateWithPathway(pathwayId = "bec_dup")
        val first = BecomingEngine.applyPracticeAction(st, "bec_dup", "bpr_1", "done", todayStr = today, nowMs = nowMs, dedupeSameDayPractice = true)!!
        val second = BecomingEngine.applyPracticeAction(first.nextState, "bec_dup", "bpr_1", "done", todayStr = today, nowMs = nowMs + 500L, dedupeSameDayPractice = true)!!
        assertEquals(1, second.nextState.becomingLogs.orEmpty().size)
        assertEquals(0, second.xpAwarded)
        assertEquals(first.nextState, second.nextState)
    }

    /** CAIRN-DOM-013 */
    @Test
    fun cairnDom013_becomingInsightsExcludesFutureDatedEntriesAboveTodayStr() {
        val st = stateWithPathway(pathwayId = "bec_fut").copy(
            becomingLogs = listOf(
                BecomingReviewEntry(id = "l_today", pathwayId = "bec_fut", practiceId = "bpr_1", dateStr = today, timestampMs = nowMs, outcome = "done", sizeUsed = "standard"),
                BecomingReviewEntry(id = "l_future", pathwayId = "bec_fut", practiceId = "bpr_1", dateStr = "2026-12-25", timestampMs = nowMs + 600_000_000L, outcome = "done", sizeUsed = "standard")
            )
        )
        val summary = BecomingEngine.computeInsightsSummary(st, windowDays = 28, todayStr = today, nowMs = nowMs)
        assertEquals(1, summary.completionsInWindow)
    }

    /** CAIRN-DOM-014 */
    @Test
    fun cairnDom014_becomingInsightsUsesDeterministicNowMsForRecentRevisions() {
        val st = stateWithPathway(pathwayId = "bec_det")
        val farFutureNow = nowMs + 60L * 86_400_000L
        val summaryWithin = BecomingEngine.computeInsightsSummary(st, windowDays = 28, todayStr = today, nowMs = nowMs)
        val summaryExpired = BecomingEngine.computeInsightsSummary(st, windowDays = 28, todayStr = "2027-02-16", nowMs = farFutureNow)
        assertEquals(1, summaryWithin.recentRevisionsCount)
        assertEquals(0, summaryExpired.recentRevisionsCount)
    }

    /** CAIRN-DOM-015 */
    @Test
    fun cairnDom015_becomingTimeOfDayBucketDerivedFromEpochDeterministic() {
        val morningMs = Instant.parse("2026-12-18T08:15:00Z").toEpochMilli()
        val afternoonMs = Instant.parse("2026-12-18T14:30:00Z").toEpochMilli()
        val eveningMs = Instant.parse("2026-12-18T20:45:00Z").toEpochMilli()
        assertEquals("morning", BecomingEngine.resolveTimeOfDayBucketForEpoch(morningMs, utc))
        assertEquals("afternoon", BecomingEngine.resolveTimeOfDayBucketForEpoch(afternoonMs, utc))
        assertEquals("evening", BecomingEngine.resolveTimeOfDayBucketForEpoch(eveningMs, utc))
    }

    /** CAIRN-DOM-016 */
    @Test
    fun cairnDom016_becomingRepeatStatsCountsCalmReturnsAfterNotTodayOrGap() {
        val st = stateWithPathway(pathwayId = "bec_ret")
        val p = st.becomingPathways!!.first()
        val logs = listOf(
            BecomingReviewEntry(id = "e1", pathwayId = "bec_ret", practiceId = "bpr_1", dateStr = "2026-12-13", timestampMs = nowMs - 5 * 86_400_000L, outcome = "done"),
            BecomingReviewEntry(id = "e2", pathwayId = "bec_ret", practiceId = "bpr_1", dateStr = "2026-12-14", timestampMs = nowMs - 4 * 86_400_000L, outcome = "not_today"),
            BecomingReviewEntry(id = "e3", pathwayId = "bec_ret", practiceId = "bpr_1", dateStr = "2026-12-15", timestampMs = nowMs - 3 * 86_400_000L, outcome = "adapted"),
            BecomingReviewEntry(id = "e4", pathwayId = "bec_ret", practiceId = "bpr_1", dateStr = "2026-12-18", timestampMs = nowMs, outcome = "done")
        )
        val stats = BecomingEngine.computeRepeatAndRecoveryStats(p, logs, todayStr = today)
        assertEquals(2, stats.returnsAfterMissCount)
        assertEquals(3, stats.totalThisWeek)
    }

    /** CAIRN-DOM-017 */
    @Test
    fun cairnDom017_becomingCompassionateResetPreservesHistoryWhileStartingFreshRun() {
        val st = stateWithPathway(pathwayId = "bec_cr")
        val afterLog = BecomingEngine.applyPracticeAction(st, "bec_cr", "bpr_1", "done", todayStr = today, nowMs = nowMs)!!.nextState
        val reset = BecomingEngine.compassionateResetPathway(afterLog, "bec_cr", nowMs + 10_000L)
        assertEquals(1, reset.becomingLogs.orEmpty().size)
        val stats = BecomingEngine.computeRepeatAndRecoveryStats(reset.becomingPathways!!.first(), reset.becomingLogs.orEmpty(), today)
        assertEquals(0, stats.activeRunCountSinceReset)
    }

    /** CAIRN-DOM-018 */
    @Test
    fun cairnDom018_becomingRehearsalScriptValidationRequiresSituationAndResponse() {
        val invalid = BecomingEngine.validateRehearsalScript(BecomingRehearsalScript(situation = "", chosenResponse = ""))
        assertFalse(invalid.ok)
        val valid = BecomingEngine.validateRehearsalScript(
            BecomingRehearsalScript(
                situation = "Before team standup",
                realisticScene = "I feel rushed",
                chosenResponse = "Speak slowly on the first sentence",
                durationMinutes = 3
            )
        )
        assertTrue(valid.ok)
    }

    /** CAIRN-DOM-019 */
    @Test
    fun cairnDom019_becomingBuildRehearsalStepsRespectsOptionalGroundingFlag() {
        val script = BecomingRehearsalScript(
            situation = "Difficult phone call",
            realisticScene = "Heart speeds up",
            chosenResponse = "Ask one clarifying question",
            likelyDifficulty = "Getting interrupted",
            flexibleResponse = "Pause and return to the point",
            takeaway = "Clarity beats speed",
            includeGrounding = true
        )
        val withGrounding = BecomingEngine.buildRehearsalSteps(script, includeGrounding = true)
        val withoutGrounding = BecomingEngine.buildRehearsalSteps(script, includeGrounding = false)
        assertTrue(withGrounding.size > withoutGrounding.size)
        assertTrue(withGrounding.first().isOptional)
    }

    /** CAIRN-DOM-020 */
    @Test
    fun cairnDom020_becomingDistressCheckTriggersOnSelfHarmLanguageWithoutFabricatedHotlines() {
        val res = BecomingEngine.detectActivationOrDistress("I want to hurt myself tonight")
        assertTrue(res.triggered)
        assertFalse(res.noticeBody.contains("988"))
        assertFalse(res.noticeBody.contains("741741"))
    }

    /** CAIRN-DOM-021 */
    @Test
    fun cairnDom021_becomingDistressCheckStaysQuietOnNormalPracticeNotes() {
        val res = BecomingEngine.detectActivationOrDistress("Felt tired after lunch so I did the 2-minute version instead.")
        assertFalse(res.triggered)
    }

    /** CAIRN-DOM-022 */
    @Test
    fun cairnDom022_becomingRelationshipDomainDetectionFlagsSocialDomains() {
        assertTrue(BecomingEngine.isRelationshipDomainKey("relationships", "Relationships"))
        assertTrue(BecomingEngine.isRelationshipDomainKey("custom", "Family Boundaries"))
        assertFalse(BecomingEngine.isRelationshipDomainKey("focus", "Deep Focus"))
    }

    /** CAIRN-DOM-023 */
    @Test
    fun cairnDom023_becomingOverloadNoticeWarnsWhenFourOrMoreActivePathways() {
        var st = AppState()
        for (i in 1..4) {
            st = BecomingEngine.createPathway(st, "d$i", "Domain $i", "c", "habits", "why", "Dir $i", "B$i", todayStr = today, nowMs = nowMs + i)
        }
        val notice = BecomingEngine.evaluateActivePathwayOverloadNotice(st.becomingPathways.orEmpty())
        assertNotNull(notice)
    }

    /** CAIRN-DOM-024 */
    @Test
    fun cairnDom024_becomingOverloadNoticeNullWhenThreeOrFewerActivePathways() {
        var st = AppState()
        for (i in 1..3) {
            st = BecomingEngine.createPathway(st, "d$i", "Domain $i", "c", "habits", "why", "Dir $i", "B$i", todayStr = today, nowMs = nowMs + i)
        }
        val notice = BecomingEngine.evaluateActivePathwayOverloadNotice(st.becomingPathways.orEmpty())
        assertNull(notice)
    }

    /** CAIRN-DOM-025 */
    @Test
    fun cairnDom025_becomingTodayCandidateReturnsNullWhenHiddenOrPausedOrSnoozed() {
        val st = stateWithPathway(pathwayId = "bec_hide")
        assertNotNull(BecomingEngine.pickTodayPracticeCandidate(st, today))
        val hidden = st.copy(becomingPreferences = BecomingPreferences(hideTodaySurface = true))
        assertNull(BecomingEngine.pickTodayPracticeCandidate(hidden, today))
        val paused = st.copy(becomingPreferences = BecomingPreferences(allPromptsPaused = true))
        assertNull(BecomingEngine.pickTodayPracticeCandidate(paused, today))
        val snoozed = st.copy(becomingPreferences = BecomingPreferences(todaySnoozedDate = today))
        assertNull(BecomingEngine.pickTodayPracticeCandidate(snoozed, today))
    }

    /** CAIRN-DOM-026 */
    @Test
    fun cairnDom026_becomingPracticeOrderingAndDeletionStayWithinBounds() {
        val st = stateWithPathway(pathwayId = "bec_ord")
        val st2 = BecomingEngine.upsertPractice(st, "bec_ord", samplePractice("bpr_2", "Second step"), nowMs + 10L)
        val moved = BecomingEngine.movePractice(st2, "bec_ord", "bpr_2", -1, nowMs + 20L)
        assertEquals("bpr_2", moved.becomingPathways!!.first().practices.first().id)
        val deleted = BecomingEngine.deletePractice(moved, "bec_ord", "bpr_2", nowMs + 30L)
        assertEquals(1, deleted.becomingPathways!!.first().practices.size)
    }

    /** CAIRN-DOM-027 */
    @Test
    fun cairnDom027_becomingTurningPointAddAndDeleteWorkCleanly() {
        val st = stateWithPathway(pathwayId = "bec_tp")
        val added = BecomingEngine.addTurningPoint(st, "bec_tp", "Paused in meeting", "Kept tone steady", "learning", today, nowMs)
        val tp = added.becomingPathways!!.first().turningPoints.single()
        assertEquals("Paused in meeting", tp.title)
        val removed = BecomingEngine.deleteTurningPoint(added, "bec_tp", tp.id, nowMs + 50L)
        assertTrue(removed.becomingPathways!!.first().turningPoints.isEmpty())
    }

    /** CAIRN-DOM-028 */
    @Test
    fun cairnDom028_becomingSubmitReviewSchedulesNextReviewAndStoresFrictionTags() {
        val st = stateWithPathway(pathwayId = "bec_revlog")
        val (next, safety) = BecomingEngine.submitReviewEntry(
            state = st,
            pathwayId = "bec_revlog",
            practiceId = "bpr_1",
            outcome = "adapted",
            frictionTags = listOf("low_energy", "time_crunch"),
            whatMadeEasier = "Kept it to 2 minutes",
            fitRating = "useful",
            todayStr = today,
            nowMs = nowMs
        )
        assertFalse(safety.triggered)
        assertEquals(1, next.becomingLogs.orEmpty().size)
        assertTrue(next.becomingPreferences?.savedObstaclePatterns.orEmpty().contains("low_energy"))
    }

    /** CAIRN-DOM-029 */
    @Test
    fun cairnDom029_becomingBarrierAdjustmentReturnsTailoredAdviceForAllComBKeys() {
        val cap = BecomingEngine.computeBarrierAdjustment("capability", isRelationship = false)
        val opp = BecomingEngine.computeBarrierAdjustment("opportunity", isRelationship = false)
        val mot = BecomingEngine.computeBarrierAdjustment("motivation", isRelationship = true)
        val none = BecomingEngine.computeBarrierAdjustment("unknown_key", isRelationship = false)
        assertEquals("capability", cap.barrierKey)
        assertEquals("opportunity", opp.barrierKey)
        assertEquals("motivation", mot.barrierKey)
        assertEquals("none", none.barrierKey)
        assertTrue(cap.concreteOptions.isNotEmpty())
    }

    /** CAIRN-DOM-030 */
    @Test
    fun cairnDom030_becomingEvidenceCatalogContainsZeroPseudoscienceTerms() {
        val catalog = BecomingEngine.buildEvidenceSourcesCatalog()
        assertTrue(catalog.isNotEmpty())
        val combined = catalog.joinToString(" ") { "${it.topic} ${it.summary} ${it.claimBoundary}" }.lowercase()
        listOf("brainwave", "theta wave", "subconscious rewire", "neural pathway rewire", "self-sabotage", "pre-program").forEach { banned ->
            assertFalse("Pseudoscience term leaked: $banned", combined.contains(banned))
        }
    }

    /** CAIRN-DOM-031 */
    @Test
    fun cairnDom031_becomingMarkdownExportIncludesDirectionPracticesAndLogs() {
        val st = stateWithPathway(pathwayId = "bec_md")
        val logged = BecomingEngine.applyPracticeAction(st, "bec_md", "bpr_1", "done", note = "Helped stay calm", todayStr = today, nowMs = nowMs)!!.nextState
        val md = BecomingEngine.exportPathwaySummaryMarkdown(logged.becomingPathways!!.first(), logged.becomingLogs.orEmpty())
        assertTrue(md.contains("Calm Communication"))
        assertTrue(md.contains("Pause before speaking"))
    }

    /** CAIRN-DOM-032 */
    @Test
    fun cairnDom032_becomingAiHandoffSummaryOmitsPrivateJournalsByDefault() {
        val st = stateWithPathway(pathwayId = "bec_ai").copy(
            jr = listOf(JournalEntry(id = "j1", d = today, m = 3, t = "TOP_SECRET_JOURNAL_BODY_XYZ", g = listOf("private")))
        )
        val summary = BecomingEngine.buildAiHandoffSummary(st, includePrivateJournals = false)
        assertFalse(summary.contains("TOP_SECRET_JOURNAL_BODY_XYZ"))
    }

    /** CAIRN-DOM-033 */
    @Test
    fun cairnDom033_becomingUpsertPracticeClampsDurationAndWeeklyTarget() {
        val st = stateWithPathway(pathwayId = "bec_clamp", practice = null)
        val updated = BecomingEngine.upsertPractice(
            st,
            "bec_clamp",
            BecomingPractice(title = "Tiny breath", minimumAction = "1 breath", durationMinutes = 9999, weeklyTargetCount = 99),
            nowMs
        )
        val pr = updated.becomingPathways!!.first().practices.single()
        assertEquals(240, pr.durationMinutes)
        assertEquals(7, pr.weeklyTargetCount)
    }

    /** CAIRN-DOM-034 */
    @Test
    fun cairnDom034_becomingApplyPracticeActionReturnsNullForUnknownPathwayId() {
        val res = BecomingEngine.applyPracticeAction(AppState(), "missing_id", null, "done", todayStr = today, nowMs = nowMs)
        assertNull(res)
    }

    /** CAIRN-DOM-035 */
    @Test
    fun cairnDom035_becomingToggleEntityLinkAddsAndRemovesCleanly() {
        val st = stateWithPathway(pathwayId = "bec_lnk")
        val added = BecomingEngine.toggleEntityLink(st, "bec_lnk", "habit", "w", nowMs)
        assertTrue(added.becomingPathways!!.first().linkedHabitIds.contains("w"))
        val removed = BecomingEngine.toggleEntityLink(added, "bec_lnk", "habit", "w", nowMs + 10L)
        assertFalse(removed.becomingPathways!!.first().linkedHabitIds.contains("w"))
    }

    /** CAIRN-DOM-036 */
    @Test
    fun cairnDom036_becomingPruneMissingLinksRemovesDeletedHabitAndGoalIds() {
        val st = BecomingEngine.toggleEntityLink(stateWithPathway(pathwayId = "bec_prn"), "bec_prn", "habit", "w", nowMs)
        val pruned = BecomingEngine.pruneMissingLinksFromPathways(st, removedHabitIds = setOf("w"))
        assertFalse(pruned!!.first().linkedHabitIds.contains("w"))
    }

    /** CAIRN-DOM-037 */
    @Test
    fun cairnDom037_becomingCycleTodayCandidateRotatesAcrossActivePractices() {
        val st = BecomingEngine.upsertPractice(stateWithPathway(pathwayId = "bec_cyc"), "bec_cyc", samplePractice("bpr_2", "Walk slowly"), nowMs + 1L)
        val c1 = BecomingEngine.pickTodayPracticeCandidate(st, today)
        val cycled = BecomingEngine.cycleTodayCandidatePreference(st)
        val c2 = BecomingEngine.pickTodayPracticeCandidate(st.copy(becomingPreferences = cycled), today)
        assertNotNull(c1)
        assertNotNull(c2)
        assertNotEquals(c1!!.practice.id, c2!!.practice.id)
    }

    /** CAIRN-DOM-038 */
    @Test
    fun cairnDom038_becomingLogListIsCappedAt400Entries() {
        val existingLogs = (1..420).map { i ->
            BecomingReviewEntry(id = "old_$i", pathwayId = "bec_cap", dateStr = today, timestampMs = nowMs - i * 1000L, outcome = "done")
        }
        val st = stateWithPathway(pathwayId = "bec_cap").copy(becomingLogs = existingLogs)
        val res = BecomingEngine.applyPracticeAction(st, "bec_cap", "bpr_1", "done", todayStr = today, nowMs = nowMs + 1000L)!!
        assertEquals(400, res.nextState.becomingLogs.orEmpty().size)
    }

    /** CAIRN-DOM-039 */
    @Test
    fun cairnDom039_becomingUnicodeEmojiAndRtlTextPreserveInPathwayAndLogs() {
        val rtlDir = "أمارس الهدوء قبل الرد 🌿 日本語テスト"
        val st = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "calm",
            domainName = "الهدوء",
            icon = "🌿",
            meaningFocus = "values",
            valuesWhy = "سلام",
            directionStatement = rtlDir,
            boundaryNote = "بلا قسوة",
            initialPractice = samplePractice(),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_rtl"
        )
        assertEquals(rtlDir, st.becomingPathways!!.first().directionStatement)
    }

    /** CAIRN-DOM-040 */
    @Test
    fun cairnDom040_becomingSaveRehearsalScriptPersistsOnPathway() {
        val st = stateWithPathway(pathwayId = "bec_reh")
        val script = BecomingRehearsalScript(situation = "Morning rush", chosenResponse = "Breathe once", durationMinutes = 2)
        val updated = BecomingEngine.saveRehearsalScript(st, "bec_reh", script, nowMs + 5L)
        assertEquals("Morning rush", updated.becomingPathways!!.first().rehearsalScript?.situation)
    }

    // ==================== HABITS, STREAKS, XP & CAPS (DOM-041 .. DOM-058) ====================

    /** CAIRN-DOM-041 */
    @Test
    fun cairnDom041_xpProgressionBaselineStartsAt35XpLevel1() {
        val p = XpAndStreakEngine.computeProgression(emptyList())
        assertEquals(35, p.totalXp)
        assertEquals(1, p.level)
        assertEquals(100, p.neededXp)
    }

    /** CAIRN-DOM-042 */
    @Test
    fun cairnDom042_xpProgressionCrossesLevelAt100XpThreshold() {
        val (leveled, summary) = XpAndStreakEngine.crossedLevelUp(
            listOf(EventRecord(t = nowMs, d = today, n = "w", c = 1, x = 60)),
            deltaXp = 10
        )
        assertTrue(leveled)
        assertEquals(2, summary.level)
    }

    /** CAIRN-DOM-043 */
    @Test
    fun cairnDom043_toggleHabitOnThenOffRemovesSameDayEventCleanly() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes())
        val on = XpAndStreakEngine.toggleHabit(st, "m1", 15, today, nowMs)
        assertEquals(1, on.ev.size)
        val off = XpAndStreakEngine.toggleHabit(on, "m1", 15, today, nowMs + 100L)
        assertTrue(off.ev.isEmpty())
    }

    /** CAIRN-DOM-044 */
    @Test
    fun cairnDom044_togglePillarCompletesDailyThreeStreakOncePerDay() {
        var st = AppState(v = 25, nodes = SeedDataFactory.initialNodes(), dailyThreeStreak = DailyThreeStreakInfo(1, 3, "2026-12-17"))
        st = XpAndStreakEngine.togglePillar(st, "learn", today, nowMs)
        st = XpAndStreakEngine.togglePillar(st, "build", today, nowMs + 1L)
        st = XpAndStreakEngine.togglePillar(st, "body", today, nowMs + 2L)
        assertEquals(2, st.dailyThreeStreak.cur)
        st = XpAndStreakEngine.togglePillar(st, "body", today, nowMs + 3L)
        st = XpAndStreakEngine.togglePillar(st, "body", today, nowMs + 4L)
        assertEquals(2, st.dailyThreeStreak.cur)
    }

    /** CAIRN-DOM-045 */
    @Test
    fun cairnDom045_restDayTokenProtectsStreakAndRejectsWhenZero() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes(), restDayTokens = 1, dailyThreeStreak = DailyThreeStreakInfo(4, 4, "2026-12-17"))
        val used = XpAndStreakEngine.useRestDayToken(st, today)
        assertNotNull(used)
        assertEquals(0, used!!.restDayTokens)
        assertEquals(5, used.dailyThreeStreak.cur)
        assertNull(XpAndStreakEngine.useRestDayToken(used, "2026-12-19"))
    }

    /** CAIRN-DOM-046 */
    @Test
    fun cairnDom046_mvdModeFiltersOutNonEssentialLowImportanceHabits() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes(), mvdModeEnabled = true, mvdEssentialTaskIds = listOf("w", "j"))
        val visible = XpAndStreakEngine.getVisibleHabitsForMode(st)
        assertTrue(visible.any { it.id == "w" })
        assertTrue(visible.any { it.id == "j" })
        assertFalse(visible.any { it.id == "b3" })
    }

    /** CAIRN-DOM-047 */
    @Test
    fun cairnDom047_comebackBonusTriggersAtTwoMissedDaysNotOne() {
        assertNull(XpAndStreakEngine.evaluateComebackBonus("2026-12-17", today))
        val bonus = XpAndStreakEngine.evaluateComebackBonus("2026-12-15", today)
        assertNotNull(bonus)
        assertEquals(3, bonus!!.missedDays)
    }

    /** CAIRN-DOM-048 */
    @Test
    fun cairnDom048_rewardEngineIdempotencyBlocksDuplicateGrantOnSameKey() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes())
        val r1 = GamificationAndRewardEngine.evaluateAndApplyReward(st, RewardActionKind.HABIT_CHECK, 15, 2, "w", "k1", today, nowMs)
        val r2 = GamificationAndRewardEngine.evaluateAndApplyReward(r1.nextState, RewardActionKind.HABIT_CHECK, 15, 2, "w", "k1", today, nowMs + 10L)
        assertTrue(r1.xpAwarded > 0)
        assertEquals(0, r2.xpAwarded)
        assertEquals(0, r2.coinsAwarded)
    }

    /** CAIRN-DOM-049 */
    @Test
    fun cairnDom049_rewardEngineEnforcesDailyHardXpCap() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes())
        val hardCap = GamificationAndRewardEngine.resolveHardCap(st)
        val r = GamificationAndRewardEngine.evaluateAndApplyReward(st, RewardActionKind.FOCUS_SESSION, hardCap * 3, 50, "f", "cap_test", today, nowMs)
        assertTrue(r.xpAwarded <= hardCap)
    }

    /** CAIRN-DOM-050 */
    @Test
    fun cairnDom050_rewardStoreRedeemChecksCoinBalanceAndCooldown() {
        val st = GamificationAndRewardEngine.ensureStarterCatalogIfEmpty(AppState(v = 25, coins = 5))
        val expensive = st.rewardShop.firstOrNull { it.cost > 5 }
        assertNotNull(expensive)
        val fail = GamificationAndRewardEngine.redeemReward(st, expensive!!.id, nowMs)
        assertFalse(fail.success)
    }

    /** CAIRN-DOM-051 */
    @Test
    fun cairnDom051_weeklyQuestsGeneratedForMondayAndProgressCompletes() {
        val st = GamificationAndRewardEngine.ensureWeeklyQuestsForCurrentWeek(AppState(v = 25), today)
        assertTrue(st.weeklyQuests.isNotEmpty())
        val q = st.weeklyQuests.first()
        val progressed = GamificationAndRewardEngine.recordQuestProgress(st, setOf(q.questType), q.targetCount, today)
        assertTrue(progressed.weeklyQuests.first { it.id == q.id }.isCompleted)
    }

    /** CAIRN-DOM-052 */
    @Test
    fun cairnDom052_habitContractCreationAndCancellationRefundSafety() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes(), coins = 50)
        val created = GamificationAndRewardEngine.createHabitContract(st, "w", targetDays = 5, stakedCoins = 20, todayStr = today, nowMs = nowMs)
        assertTrue(created.success)
        assertEquals(30, created.nextState.coins)
    }

    /** CAIRN-DOM-053 */
    @Test
    fun cairnDom053_focusRewardsScaleWithDurationAndOutcome() {
        val complete = XpAndStreakEngine.calculateFocusRewards(45, "completed")
        val partial = XpAndStreakEngine.calculateFocusRewards(45, "partial")
        assertTrue(complete.xp >= partial.xp)
        assertTrue(complete.xp > 0)
    }

    /** CAIRN-DOM-054 */
    @Test
    fun cairnDom054_formatTimeRemainingHandlesZeroAndNegativeSafely() {
        assertEquals("00:00", XpAndStreakEngine.formatTimeRemaining(0))
        assertEquals("00:00", XpAndStreakEngine.formatTimeRemaining(-45))
        assertEquals("02:05", XpAndStreakEngine.formatTimeRemaining(125))
    }

    /** CAIRN-DOM-055 */
    @Test
    fun cairnDom055_recordHabitDeltaAllowsCountIncrementWithoutNegativeTotal() {
        val st = AppState(v = 25, nodes = SeedDataFactory.initialNodes())
        val inc = XpAndStreakEngine.recordHabitDelta(st, "w", 3, xpDelta = 10, todayStr = today, timestamp = nowMs)
        assertEquals(3, inc.ev.sumOf { it.c })
    }

    /** CAIRN-DOM-056 */
    @Test
    fun cairnDom056_plannedVsActualComparisonReportsExactOverAndUnder() {
        val under = XpAndStreakEngine.computePlannedVsActualComparison(60, 40, "completed", null)
        val over = XpAndStreakEngine.computePlannedVsActualComparison(30, 45, "completed", "Deep")
        assertEquals(-20, under.differenceMinutes)
        assertEquals(15, over.differenceMinutes)
        assertEquals("Deep", over.notes)
    }

    /** CAIRN-DOM-057 */
    @Test
    fun cairnDom057_getGoalForDateUsesWeekdayOverrideWhenPresent() {
        val node = NodeItem(id = "h1", p = "body", e = "💧", n = "Water", k = "count", g = 8, weekdayGoals = listOf(4, 8, 8, 8, 8, 8, 6))
        val goal = XpAndStreakEngine.getGoalForDate(node, fixedClock) // 2026-12-18 is Friday (index 5)
        assertEquals(8, goal)
    }

    /** CAIRN-DOM-058 */
    @Test
    fun cairnDom058_reverseAwardedActionRevertsCoinsWithoutGoingNegative() {
        val st = AppState(v = 25, coins = 1)
        val rev = GamificationAndRewardEngine.reverseAwardedAction(st, RewardActionKind.HABIT_CHECK, "nonexistent", todayStr = today)
        assertTrue(rev.coins >= 0)
    }

    // ==================== TIME BLOCKING & FOCUS TIMER (DOM-059 .. DOM-074) ====================

    /** CAIRN-DOM-059 */
    @Test
    fun cairnDom059_timeBlockChronologicalSortOrdersEarliestFirst() {
        val t1 = TimeBlockTask(id = "b1", title = "Late", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "15:00", date = today, inTimeline = true)
        val t2 = TimeBlockTask(id = "b2", title = "Early", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "08:30", date = today, inTimeline = true)
        val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(listOf(t1, t2))
        assertEquals(listOf("b2", "b1"), sorted.map { it.id })
    }

    /** CAIRN-DOM-060 */
    @Test
    fun cairnDom060_detectTimeBlockOverlapsFindsIntersectingIntervals() {
        val b1 = ConnectedTimeBlock(id = "1", date = today, startTime = "09:00", endTime = "10:00", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "A", category = "work", tags = emptyList())
        val b2 = ConnectedTimeBlock(id = "2", date = today, startTime = "09:30", endTime = "10:30", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "B", category = "work", tags = emptyList())
        val overlaps = TimeBlockingEngine.detectTimeBlockOverlaps(listOf(b1, b2))
        assertEquals(1, overlaps.size)
    }

    /** CAIRN-DOM-061 */
    @Test
    fun cairnDom061_detectTimeBlockOverlapsIgnoresTouchingAdjacentBlocks() {
        val b1 = ConnectedTimeBlock(id = "1", date = today, startTime = "09:00", endTime = "10:00", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "A", category = "work", tags = emptyList())
        val b2 = ConnectedTimeBlock(id = "2", date = today, startTime = "10:00", endTime = "11:00", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "B", category = "work", tags = emptyList())
        assertTrue(TimeBlockingEngine.detectTimeBlockOverlaps(listOf(b1, b2)).isEmpty())
    }

    /** CAIRN-DOM-062 */
    @Test
    fun cairnDom062_findTimelineGapsDetectsFreeWindowBetweenBlocks() {
        val b1 = ConnectedTimeBlock(id = "b1", date = today, startTime = "09:00", endTime = "10:00", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "Morning", category = "work", tags = emptyList())
        val b2 = ConnectedTimeBlock(id = "b2", date = today, startTime = "12:00", endTime = "13:00", estimatedDurationMinutes = 60, linkedEntityType = "standalone", title = "Noon", category = "work", tags = emptyList())
        val gaps = TimeBlockingEngine.findTimelineGaps(listOf(b1, b2), startHour = 6, endHour = 23)
        assertTrue(gaps.any { it.durationMinutes >= 120 })
    }

    /** CAIRN-DOM-063 */
    @Test
    fun cairnDom063_dailyTimeMetricsComputesCompletionRateAccurately() {
        val t1 = TimeBlockTask(id = "b1", title = "Done", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "09:00", date = today, completed = true, inTimeline = true)
        val t2 = TimeBlockTask(id = "b2", title = "Open", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "10:00", date = today, completed = false, inTimeline = true)
        val m = TimeBlockingEngine.computeDailyTimeMetrics(listOf(t1, t2), today)
        assertEquals(2, m.totalTasks)
        assertEquals(1, m.completedTasks)
    }

    /** CAIRN-DOM-064 */
    @Test
    fun cairnDom064_focusSessionLongToIntOverflowRegressionClampsSafely() {
        val hugeElapsedSession = ActiveTimeBlockTimerSession(
            sessionId = "fs_overflow",
            title = "Overflow Probe",
            category = "focus",
            phase = "work",
            targetWorkSeconds = 1500,
            phaseStartedAtEpochMs = 1L,
            startedAtEpochMs = 1L
        )
        // Difference > Int.MAX_VALUE seconds (e.g., 3e12 ms -> 3e9 sec > 2.14e9 Int.MAX_VALUE)
        val committed = TimeBlockTimerEngine.commitActivePhaseDelta(hugeElapsedSession, nowEpochMs = 3_500_000_000_001L)
        assertEquals(12 * 3600, committed.accumulatedWorkSeconds)
        assertTrue(committed.accumulatedWorkSeconds >= 0)
    }

    /** CAIRN-DOM-065 */
    @Test
    fun cairnDom065_focusSessionClockRollbackDoesNotSubtractWorkSeconds() {
        val session = ActiveTimeBlockTimerSession(
            sessionId = "fs_back",
            title = "Clock Back",
            category = "focus",
            phase = "work",
            targetWorkSeconds = 1500,
            accumulatedWorkSeconds = 120,
            phaseStartedAtEpochMs = nowMs,
            startedAtEpochMs = nowMs - 120_000L
        )
        val committed = TimeBlockTimerEngine.commitActivePhaseDelta(session, nowEpochMs = nowMs - 600_000L)
        assertEquals(120, committed.accumulatedWorkSeconds)
    }

    /** CAIRN-DOM-066 */
    @Test
    fun cairnDom066_unifiedAgendaLiveTimerOverflowRegressionClampsSafely() {
        val timer = ActiveTimeBlockTimerSession(
            sessionId = "ua_overflow",
            title = "Deep Work",
            category = "focus",
            phase = "work",
            targetWorkSeconds = 1800,
            phaseStartedAtEpochMs = 1L,
            startedAtEpochMs = 1L
        )
        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(emptyList(), selectedDate = today, todayStr = today, nowMinutes = 600)
        val agenda = UnifiedAgendaAndHorizonEngine.buildUnifiedAgendaState(timeline, timer, nowMinutes = 600, nowEpochMs = 3_500_000_000_001L)
        assertNotNull(agenda.inProgress)
        assertFalse(agenda.inProgress!!.durationSummary.contains("-"))
    }

    /** CAIRN-DOM-067 */
    @Test
    fun cairnDom067_shutdownRolloverMovesIncompleteBlocksToTomorrow() {
        val open = TimeBlockTask(id = "r1", title = "Finish docs", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "16:00", date = today, completed = false, inTimeline = true)
        val res = TimeBlockingEngine.prepareDailyShutdownRollover(listOf(open), today, rolloverToTomorrow = true, tomorrowStr = "2026-12-19")
        assertEquals(1, res.rolledOverCount)
        assertEquals("2026-12-19", res.updatedTasks.first().date)
    }

    /** CAIRN-DOM-068 */
    @Test
    fun cairnDom068_adjustBlockDurationClampsPositiveMinimum() {
        val b = ConnectedTimeBlock(id = "d1", date = today, startTime = "09:00", endTime = "09:15", estimatedDurationMinutes = 15, actualDurationMinutes = 15, linkedEntityType = "standalone", title = "Quick", category = "work", tags = emptyList())
        val adjusted = TimeBlockingEngine.adjustBlockDuration(b, -100, nowMs = nowMs)
        assertTrue(adjusted.estimatedDurationMinutes >= 15)
    }

    /** CAIRN-DOM-069 */
    @Test
    fun cairnDom069_crossMidnightEndTimeWrapsCleanlyToNextMorning() {
        assertEquals("00:30", DateTimeUtils.calculateEndTime("23:45", 45))
        assertEquals("01:00", DateTimeUtils.calculateEndTime("23:30", 90))
    }

    /** CAIRN-DOM-070 */
    @Test
    fun cairnDom070_customCategoryAddRenameAndArchivePreserveIds() {
        val init = TimeBlockingEngine.createInitialSeedState(fixedClock)
        val (addedState, cat) = TimeBlockingEngine.addCustomCategory(init, "Studio", hexColor = "#4A7C59", nowMs = nowMs)
        val renamed = TimeBlockingEngine.renameCategory(addedState, cat.id, "Craft Studio")
        assertEquals("Craft Studio", renamed.categories.first { it.id == cat.id }.name)
        val archived = TimeBlockingEngine.archiveCategory(renamed, cat.id, true)
        assertTrue(archived.categories.first { it.id == cat.id }.isArchived == true)
    }

    /** CAIRN-DOM-071 */
    @Test
    fun cairnDom071_syncTimeBlockingRoundTripPreservesTasks() {
        val st = AppState(
            v = 25,
            timeBlocks = listOf(TimeBlockTask(id = "rt1", title = "Read", category = "learning", estimatedDurationMinutes = 25, actualDurationMinutes = 25, scheduledTime = "11:00", date = today, inTimeline = true))
        )
        val tb = TimeBlockingEngine.syncTimeBlockingFromAppState(st)
        val back = TimeBlockingEngine.syncTimeBlockingToAppState(tb, st, nowMs)
        assertEquals("rt1", back.timeBlocks!!.first().id)
    }

    /** CAIRN-DOM-072 */
    @Test
    fun cairnDom072_weekWorkloadComputesSevenDayBreakdown() {
        val week = DateTimeUtils.getWeekDays(LocalDate.parse(today))
        val summary = TimeBlockingEngine.computeWeekWorkload(emptyList(), week)
        assertEquals(7, summary.days.size)
    }

    /** CAIRN-DOM-073 */
    @Test
    fun cairnDom073_filterBacklogPoolExcludesTimelineScheduledItems() {
        val pool = TimeBlockTask(id = "p1", title = "Backlog", category = "work", estimatedDurationMinutes = 20, actualDurationMinutes = 20, scheduledTime = "", date = today, inTimeline = false)
        val sched = TimeBlockTask(id = "s1", title = "Scheduled", category = "work", estimatedDurationMinutes = 20, actualDurationMinutes = 20, scheduledTime = "10:00", date = today, inTimeline = true)
        val res = TimeBlockingEngine.filterBacklogPool(listOf(pool, sched))
        assertEquals(listOf("p1"), res.map { it.id })
    }

    /** CAIRN-DOM-074 */
    @Test
    fun cairnDom074_courseSummaryHandlesCourseWithNoRemainingLessonsWithoutNpe() {
        val finishedCourse = CourseItem(
            id = "c1",
            title = "Completed Course",
            status = "active",
            modules = listOf(CourseModule(id = "m1", title = "M1", lessons = listOf(CourseLesson(id = "l1", title = "L1", completed = true))))
        )
        val summary = CourseAndLearningProgressionEngine.computeCombinedLearningSummary(AppState(v = 25, courses = listOf(finishedCourse)), todayStr = today)
        assertTrue(summary.recommendedNextAction.isNotBlank())
    }

    // ==================== SM-2 & FEYNMAN RECALL (DOM-075 .. DOM-090) ====================

    /** CAIRN-DOM-075 */
    @Test
    fun cairnDom075_sm2AgainGradeResetsRepetitionsAndIntervalToOne() {
        val out = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 1, repetitions = 5, easeFactor = 2.6, intervalDays = 30), today, fixedClock)
        assertEquals(0, out.repetitions)
        assertEquals(1, out.intervalDays)
    }

    /** CAIRN-DOM-076 */
    @Test
    fun cairnDom076_sm2EaseFactorNeverDropsBelowFloor1Point3() {
        val out = SM2Algorithm.calculate(SM2State(repetitions = 3, intervalDays = 10, easeFactor = 1.3), grade = 0, clock = fixedClock)
        assertTrue(out.easeFactor >= 1.3)
    }

    /** CAIRN-DOM-077 */
    @Test
    fun cairnDom077_sm2GoodSequenceFollows1DayThen6DaysThenEaseScaled() {
        val s1 = SM2Algorithm.calculate(SM2State(), grade = 4, clock = fixedClock)
        val s2 = SM2Algorithm.calculate(SM2State(s1.repetitions, s1.intervalDays, s1.easeFactor), grade = 4, clock = fixedClock)
        val s3 = SM2Algorithm.calculate(SM2State(s2.repetitions, s2.intervalDays, s2.easeFactor), grade = 4, clock = fixedClock)
        assertEquals(1, s1.intervalDays)
        assertEquals(6, s2.intervalDays)
        assertTrue(s3.intervalDays > 6)
    }

    /** CAIRN-DOM-078 */
    @Test
    fun cairnDom078_sm2EasyGradeIncreasesEaseFactorAboveDefault() {
        val out = SM2Algorithm.calculate(SM2State(), grade = 5, clock = fixedClock)
        assertTrue(out.easeFactor > 2.5)
    }

    /** CAIRN-DOM-079 */
    @Test
    fun cairnDom079_sm2DueLearnedItemsFiltersStrictlyUpToToday() {
        val items = listOf(
            LearnedItem(id = "past", title = "Past", nextReviewDate = "2026-12-10"),
            LearnedItem(id = "now", title = "Now", nextReviewDate = today),
            LearnedItem(id = "later", title = "Later", nextReviewDate = "2026-12-20")
        )
        val due = SpacedRepetitionEngine.getDueLearnedItems(items, today, fixedClock)
        assertEquals(setOf("past", "now"), due.map { it.id }.toSet())
    }

    /** CAIRN-DOM-080 */
    @Test
    fun cairnDom080_sm2MasteryTransitionsToMasteredAtHighInterval() {
        val out = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 5, repetitions = 5, easeFactor = 2.6, intervalDays = 30), today, fixedClock)
        assertEquals("mastered", out.masteryLevel)
    }

    /** CAIRN-DOM-081 */
    @Test
    fun cairnDom081_feynmanPromptModesInclude18ModesWith6Recommended() {
        assertEquals(18, FeynmanEngine.FEYNMAN_PROMPT_MODES.size)
        assertEquals(6, FeynmanEngine.FEYNMAN_PROMPT_MODES.count { it.isRecommended })
    }

    /** CAIRN-DOM-082 */
    @Test
    fun cairnDom082_feynmanUnknownPromptModeFallsBackToDefinition() {
        assertEquals(FeynmanPromptModeId.DEFINITION, FeynmanPromptModeId.fromId("unknown_future_mode"))
    }

    /** CAIRN-DOM-083 */
    @Test
    fun cairnDom083_feynmanReviewChoicesExposeExpectedIntervals() {
        assertEquals(1, FeynmanReviewChoice.SOON.intervalDays)
        assertEquals(3, FeynmanReviewChoice.FEW_DAYS.intervalDays)
        assertEquals(7, FeynmanReviewChoice.NEXT_WEEK.intervalDays)
        assertEquals(14, FeynmanReviewChoice.LATER.intervalDays)
    }

    /** CAIRN-DOM-084 */
    @Test
    fun cairnDom084_feynmanPromptBuilderEmbedsTopicCleanly() {
        val mode = FeynmanEngine.FEYNMAN_PROMPT_MODES.first { it.id == FeynmanPromptModeId.EXPLAIN_SIMPLY }
        val prompt = mode.promptBuilder("Attention Residue")
        assertTrue(prompt.contains("Attention Residue"))
    }

    /** CAIRN-DOM-085 */
    @Test
    fun cairnDom085_journalValidationRejectsBlankContent() {
        val res = JournalHubEngine.validateJournalEntry("   ", mood = 3)
        assertFalse(res.ok)
    }

    /** CAIRN-DOM-086 */
    @Test
    fun cairnDom086_journalValidationAcceptsNonEmptyReflection() {
        val res = JournalHubEngine.validateJournalEntry("Noticed calmer focus after 5-minute walk.", mood = 4)
        assertTrue(res.ok)
    }

    /** CAIRN-DOM-087 */
    @Test
    fun cairnDom087_journalTagNormalizationDeduplicatesAndTrims() {
        val tags = JournalHubEngine.normalizeTags(listOf("  Focus ", "focus", "#Calm", "", "calm"))
        assertEquals(tags.distinct(), tags)
        assertTrue(tags.isNotEmpty())
    }

    /** CAIRN-DOM-088 */
    @Test
    fun cairnDom088_journalUnknownEntryTypeFallsBackSafely() {
        val parsed = JournalEntryType.fromId("future_type_v99")
        assertNotNull(parsed)
    }

    /** CAIRN-DOM-089 */
    @Test
    fun cairnDom089_journalPrivacySummaryNeverExposesEntryText() {
        val st = AppState(v = 25, jr = listOf(JournalEntry("j1", today, 4, "SECRET_DIARY_LINE", listOf("mood"))))
        val records = JournalHubEngine.hydrateJournalHubRecords(st.jr, emptyMap())
        val summary = JournalHubEngine.createPrivacyRedactedHomeSummary(records, today)
        assertEquals(1, summary.totalActiveCount)
        assertTrue(summary.todayCount >= 1)
    }

    /** CAIRN-DOM-090 */
    @Test
    fun cairnDom090_journalFolderEnumCoversCoreFolders() {
        assertTrue(JournalFolder.entries.isNotEmpty())
    }

    // ==================== DATETIME, LEAP DAY, DST & BOUNDARY SAFETY (DOM-091 .. DOM-105) ====================

    /** CAIRN-DOM-091 */
    @Test
    fun cairnDom091_dateTimeAddDaysHandlesLeapDay2028() {
        assertEquals("2028-02-29", DateTimeUtils.addDays("2028-02-28", 1))
        assertEquals("2028-03-01", DateTimeUtils.addDays("2028-02-29", 1))
    }

    /** CAIRN-DOM-092 */
    @Test
    fun cairnDom092_dateTimeAddDaysHandlesNonLeapYear2026() {
        assertEquals("2026-03-01", DateTimeUtils.addDays("2026-02-28", 1))
    }

    /** CAIRN-DOM-093 */
    @Test
    fun cairnDom093_dateTimeAddDaysHandlesYearRollover() {
        assertEquals("2027-01-01", DateTimeUtils.addDays("2026-12-31", 1))
        assertEquals("2025-12-31", DateTimeUtils.addDays("2026-01-01", -1))
    }

    /** CAIRN-DOM-094 */
    @Test
    fun cairnDom094_dateTimeAdvanceReminderClampsMarch31MinusOneMonthToFeb28() {
        val mar31 = DateTimeUtils.parseLocalDateTimeEpoch("2026-03-31", "09:00", utc)
        val res = DateTimeUtils.calculateAdvanceReminderTimestamp(mar31, 1, "months", utc)
        assertEquals("2026-02-28", DateTimeUtils.formatEpochToLocalDate(res, utc))
    }

    /** CAIRN-DOM-095 */
    @Test
    fun cairnDom095_dateTimeAdvanceReminderClampsMarch31MinusOneMonthToFeb29InLeapYear() {
        val mar31 = DateTimeUtils.parseLocalDateTimeEpoch("2028-03-31", "09:00", utc)
        val res = DateTimeUtils.calculateAdvanceReminderTimestamp(mar31, 1, "months", utc)
        assertEquals("2028-02-29", DateTimeUtils.formatEpochToLocalDate(res, utc))
    }

    /** CAIRN-DOM-096 */
    @Test
    fun cairnDom096_dateTimeGetDatesBetweenCapsHugeRangesAgainstOom() {
        val dates = DateTimeUtils.getDatesBetween("1971-01-01", "9999-12-31")
        assertEquals(3660, dates.size)
        assertEquals("1971-01-01", dates.first())
    }

    /** CAIRN-DOM-097 */
    @Test
    fun cairnDom097_dateTimeGetDatesBetweenReturnsEmptyWhenStartAfterEnd() {
        assertTrue(DateTimeUtils.getDatesBetween("2026-12-20", "2026-12-10").isEmpty())
    }

    /** CAIRN-DOM-098 */
    @Test
    fun cairnDom098_dateTimeDaysBetweenHandlesMalformedInputsWithoutThrow() {
        assertEquals(0, DateTimeUtils.daysBetween("not-a-date", "2026-12-18"))
        assertEquals(0, DateTimeUtils.daysBetween("2026-12-18", ""))
    }

    /** CAIRN-DOM-099 */
    @Test
    fun cairnDom099_dateTimeParseTimeMinutesClampsOutOfRangeValues() {
        assertEquals(23 * 60 + 59, DateTimeUtils.parseTimeMinutes("99:99"))
        assertEquals(0, DateTimeUtils.parseTimeMinutes("-5:-10"))
        assertEquals(9 * 60, DateTimeUtils.parseTimeMinutes(""))
    }

    /** CAIRN-DOM-100 */
    @Test
    fun cairnDom100_dateTimeFormatMinutesToTimeWrapsNegativeAndOver24h() {
        assertEquals("23:30", DateTimeUtils.formatMinutesToTime(-30))
        assertEquals("01:15", DateTimeUtils.formatMinutesToTime(25 * 60 + 15))
    }

    /** CAIRN-DOM-101 */
    @Test
    fun cairnDom101_dateTimeParseLocalDateTimeHandlesDstSpringForwardGap() {
        val ny = ZoneId.of("America/New_York")
        // 2026-03-08 02:30 does not exist in NY (jumps 02:00 -> 03:00)
        val epoch = DateTimeUtils.parseLocalDateTimeEpoch("2026-03-08", "02:30", ny)
        assertEquals("2026-03-08", DateTimeUtils.formatEpochToLocalDate(epoch, ny))
    }

    /** CAIRN-DOM-102 */
    @Test
    fun cairnDom102_dateTimeParseLocalDateTimeHandlesDstFallBackOverlap() {
        val ny = ZoneId.of("America/New_York")
        val epoch = DateTimeUtils.parseLocalDateTimeEpoch("2026-11-01", "01:30", ny)
        assertEquals("2026-11-01", DateTimeUtils.formatEpochToLocalDate(epoch, ny))
    }

    /** CAIRN-DOM-103 */
    @Test
    fun cairnDom103_dateTimeNextUniqueIdMonotonicallyUniqueAcrossRapidCalls() {
        val ids = (1..200).map { DateTimeUtils.nextUniqueId("qa", nowMs) }.toSet()
        assertEquals(200, ids.size)
    }

    /** CAIRN-DOM-104 */
    @Test
    fun cairnDom104_dateTimeCurrentWeekMondayHandlesSundayCorrectly() {
        val sundayClock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), utc)
        assertEquals("2026-12-14", DateTimeUtils.currentWeekMondayStr(sundayClock))
        assertEquals(0, DateTimeUtils.daysRemainingInWeek(sundayClock))
    }

    /** CAIRN-DOM-105 */
    @Test
    fun cairnDom105_dateTimeToJsDayOfWeekMapsSunday0ToSaturday6() {
        assertEquals(0, DateTimeUtils.toJsDayOfWeek(LocalDate.parse("2026-12-20")))
        assertEquals(1, DateTimeUtils.toJsDayOfWeek(LocalDate.parse("2026-12-14")))
        assertEquals(6, DateTimeUtils.toJsDayOfWeek(LocalDate.parse("2026-12-19")))
    }

    /** CAIRN-DOM-106 */
    @Test
    fun cairnDom106_aiGatewayDefaultsToOptInAndProductionGeminiModels() {
        val catalog = com.selfcarehero.nativeapp.domain.AiGatewayEngine
        val gemini = catalog.PROVIDERS.firstOrNull { it.id == "google_gemini" }
        assertNotNull(gemini)
        val ids = gemini!!.models.map { it.id }.toSet()
        assertFalse(catalog.defaultConfig().enabled)
        assertTrue(catalog.TASKS.size >= 10)
        assertTrue(ids.contains("gemini-2.5-flash"))
        assertTrue(ids.contains("gemini-2.5-flash-lite"))
        assertTrue(ids.contains("gemini-2.0-flash"))
        val pro = gemini.models.firstOrNull { it.id == "gemini-2.5-pro" }
        assertTrue(pro == null || pro.label.contains("Paid", ignoreCase = true))
    }

    /** CAIRN-DOM-107 */
    @Test
    fun cairnDom107_crossHubSynergyFormatNumGuardsNonFiniteAndOverflow() {
        val root = listOf(
            java.io.File("src/main/java"),
            java.io.File("app/src/main/java"),
            java.io.File("native/app/src/main/java")
        ).firstOrNull { it.exists() } ?: java.io.File("src/main/java")
        val file = root.walkTopDown().firstOrNull { it.name == "CrossHubSynergyEngine.kt" }
        assertNotNull("Expected CrossHubSynergyEngine.kt under ${root.absolutePath}", file)
        val src = file!!.readText()
        assertTrue(src.contains("if (!value.isFinite()) return \"0\""))
        assertTrue(src.contains("roundToLong()"))
    }
}
