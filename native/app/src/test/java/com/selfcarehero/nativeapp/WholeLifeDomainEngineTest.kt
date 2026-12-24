package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.DomainBaseline
import com.selfcarehero.nativeapp.domain.GoalMilestone
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyAccountKind
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTransaction
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.domain.MoneyVentureModelKind
import com.selfcarehero.nativeapp.domain.MoneyVentureStatus
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.WholeLifeAssessmentState
import com.selfcarehero.nativeapp.domain.WholeLifeBaselineStatus
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.WholeLifeProgressState
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class WholeLifeDomainEngineTest {

    private fun scorecardFor(
        id: String = "domain_fitness_movement",
        key: String = "fitness_movement",
        status: String = "not_measured",
        currentScore: Int = 5,
        targetScore: Int = 8,
        lastAssessedDate: String? = null,
        assessmentCount: Int = 0,
        previousScore: Int? = null,
        previousAssessedDate: String? = null,
        goalIds: List<String> = emptyList(),
        timeBlockIds: List<String> = emptyList()
    ): TransformationDomain = TransformationDomain(
        id = id,
        key = key,
        name = "Health",
        vision = "Vital energy",
        baseline = DomainBaseline(
            status = status,
            currentScore = currentScore,
            targetScore = targetScore,
            lastAssessedDate = lastAssessedDate,
            assessmentCount = assessmentCount,
            previousScore = previousScore,
            previousAssessedDate = previousAssessedDate
        ),
        goalIds = goalIds,
        timeBlockIds = timeBlockIds
    )

    @Test
    fun catalogIntegrityHasZeroErrorsAcross16Domains() {
        val errors = WholeLifeDomainEngine.validateCatalogIntegrity()
        assertTrue("Expected zero catalog errors, found: $errors", errors.isEmpty())
        assertEquals(16, WholeLifeDomainCatalog.DOMAINS.size)
        val totalLessons = WholeLifeDomainCatalog.DOMAINS.sumOf { it.lessons.size }
        val totalCompetencies = WholeLifeDomainCatalog.DOMAINS.sumOf { it.competencies.size }
        assertEquals(32, totalLessons)
        assertTrue(totalCompetencies >= 32)
        WholeLifeDomainCatalog.DOMAINS.forEach { dom ->
            assertTrue(dom.nonClinicalBoundaryNote.isNotBlank())
        }
    }

    @Test
    fun toggleLessonEvaluateExerciseAndComputeEvidenceWorkDeterministically() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val initial = WholeLifeProgressState()

        val afterLesson = WholeLifeDomainEngine.toggleLessonCompletion(initial, dom.lessons.first().id, nowMs = 1000L)
        assertTrue(dom.lessons.first().id in afterLesson.completedLessonIds)

        val toggledOff = WholeLifeDomainEngine.toggleLessonCompletion(afterLesson, dom.lessons.first().id, nowMs = 1100L)
        assertFalse(dom.lessons.first().id in toggledOff.completedLessonIds)

        val wrongIdx = (dom.exercise.correctIndex + 1) % dom.exercise.options.size
        val wrongResult = WholeLifeDomainEngine.evaluateExercise(afterLesson, dom.id, wrongIdx, nowMs = 1200L)
        assertFalse(wrongResult.isCorrect)
        assertFalse(dom.exercise.id in wrongResult.nextProgress.completedExerciseIds)

        val rightResult = WholeLifeDomainEngine.evaluateExercise(afterLesson, dom.id, dom.exercise.correctIndex, nowMs = 1300L)
        assertTrue(rightResult.isCorrect)
        assertTrue(dom.exercise.id in rightResult.nextProgress.completedExerciseIds)

        val day1Ms = Instant.parse("2026-12-10T10:00:00Z").toEpochMilli()
        val afterAction = WholeLifeDomainEngine.incrementPracticalAction(rightResult.nextProgress, dom.id, nowMs = day1Ms)
        assertEquals(1, afterAction.practicalActionCounts[dom.id])
        assertEquals(1, afterAction.practicalActionLogs.size)

        val baseState = AppState()
        val boostedState = baseState.copy(wholeLifeProgress = afterAction)
        val baseReadiness = WholeLifeDomainEngine.computeDomainReadiness(baseState, dom)
        val boostedReadiness = WholeLifeDomainEngine.computeDomainReadiness(boostedState, dom, referenceNowMs = day1Ms)
        assertTrue(boostedReadiness.evidenceIndexPct > baseReadiness.evidenceIndexPct)
        assertTrue(boostedReadiness.exercisePassed)
        assertEquals(25, boostedReadiness.exercisePts)
        assertTrue(boostedReadiness.evidenceBacked)
        assertEquals(WholeLifeAssessmentState.EVIDENCE_BACKED, boostedReadiness.assessmentState)

        val portfolio = WholeLifeDomainEngine.computePortfolioSummary(boostedState, referenceNowMs = day1Ms)
        assertEquals(16, portfolio.domains.size)
        assertEquals(32, portfolio.totalLessonsCount)
        assertEquals(1, portfolio.completedLessonsCount)
        assertEquals(1, portfolio.masteredExercisesCount)
        assertEquals(1, portfolio.evidenceBackedDomainsCount)
        assertNotNull(portfolio.strongestDomain)
        assertNotNull(portfolio.bottleneckDomain)
    }

    @Test
    fun emptyAndMissingBaselineNeverSubstituteDefaultFive() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first() // wl_physical_vitality -> health
        val emptyPortfolio = WholeLifeDomainEngine.computePortfolioSummary(AppState())
        assertEquals(0, emptyPortfolio.avgEvidenceIndexPct)
        assertEquals(0, emptyPortfolio.assessedDomainsCount)
        assertEquals(0, emptyPortfolio.evidenceBackedDomainsCount)
        assertNull(emptyPortfolio.strongestDomain)

        val missingBaselineState = AppState(
            connectedDomains = listOf(scorecardFor(status = "not_measured", currentScore = 5, targetScore = 8))
        )
        val readiness = WholeLifeDomainEngine.computeDomainReadiness(missingBaselineState, dom)
        assertEquals(0, readiness.evidenceIndexPct)
        assertNull(readiness.baselineScoreAvg)
        assertNull(readiness.targetScoreAvg)
        assertEquals(WholeLifeBaselineStatus.NOT_ASSESSED, readiness.baselineStatus)
        assertEquals(WholeLifeAssessmentState.NOT_ASSESSED, readiness.assessmentState)
        assertFalse(readiness.evidenceBacked)
        assertTrue(readiness.selfReportedSummary.contains("Not assessed", ignoreCase = true))
    }

    @Test
    fun selfReportedBaselineOnlyYieldsZeroEvidenceIndex() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val state = AppState(
            connectedDomains = listOf(
                scorecardFor(status = "measured", currentScore = 9, targetScore = 10, lastAssessedDate = "2026-12-18", assessmentCount = 1)
            )
        )
        val readiness = WholeLifeDomainEngine.computeDomainReadiness(state, dom)
        assertEquals(9.0, readiness.baselineScoreAvg ?: -1.0, 0.01)
        assertEquals(10.0, readiness.targetScoreAvg ?: -1.0, 0.01)
        assertEquals(WholeLifeBaselineStatus.SELF_ASSESSED, readiness.baselineStatus)
        assertEquals(WholeLifeAssessmentState.SELF_ASSESSED, readiness.assessmentState)
        assertEquals(0, readiness.evidenceIndexPct)
        assertFalse(readiness.evidenceBacked)
        assertTrue(readiness.selfReportedSummary.contains("excluded from Evidence Index"))
    }

    @Test
    fun uncompletedAndHollowGoalsContributeZeroEvidence() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val state = AppState(
            connectedDomains = listOf(scorecardFor(status = "not_measured")),
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg_plan", title = "Run 5k", domainId = "domain_fitness_movement", status = "planned"),
                RoadmapGoal(id = "rg_active", title = "Strength cycle", domainId = dom.id, status = "active")
            ),
            connectedGoals = listOf(
                ConnectedGoal(
                    id = "cg_hollow",
                    domainId = "domain_fitness_movement",
                    title = "Mobility plan",
                    status = "completed",
                    milestones = listOf(GoalMilestone(id = "m1", title = "Week 1", isCompleted = false))
                )
            )
        )
        val readiness = WholeLifeDomainEngine.computeDomainReadiness(state, dom)
        assertEquals(0, readiness.completedGoalsCount)
        assertEquals(3, readiness.plannedGoalsCount)
        assertEquals(0, readiness.commitmentPts)
        assertEquals(0, readiness.evidenceIndexPct)
        assertTrue(readiness.planningExcludedSummary.contains("3 open/planned goal"))
    }

    @Test
    fun plannedSkippedCancelledAndPausedBlocksContributeZeroEvidence() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val state = AppState(
            connectedDomains = listOf(scorecardFor(status = "not_measured")),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_plan", title = "Planned run", date = "2026-12-18", completed = false, status = "planned", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_skip", title = "Skipped run", date = "2026-12-18", completed = true, status = "skipped", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_cancel", title = "Cancelled run", date = "2026-12-18", completed = true, status = "cancelled", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_pause", title = "Paused run", date = "2026-12-18", completed = true, status = "paused", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement")
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "ctb_plan", title = "Future lift", date = "2026-12-19", isCompleted = false, linkedDomainId = "domain_fitness_movement", outcome = "scheduled"),
                ConnectedTimeBlock(id = "ctb_skip", title = "Skipped lift", date = "2026-12-18", isCompleted = true, linkedDomainId = "domain_fitness_movement", outcome = "skipped"),
                ConnectedTimeBlock(id = "ctb_cancel", title = "Cancelled lift", date = "2026-12-18", isCompleted = true, linkedDomainId = "domain_fitness_movement", outcome = "cancelled")
            )
        )
        val readiness = WholeLifeDomainEngine.computeDomainReadiness(state, dom)
        assertEquals(0, readiness.completedBlocksCount)
        assertEquals(3, readiness.plannedBlocksCount)
        assertEquals(2, readiness.skippedBlocksCount)
        assertEquals(2, readiness.cancelledBlocksCount)
        assertEquals(0, readiness.commitmentPts)
        assertEquals(0, readiness.evidenceIndexPct)
    }

    @Test
    fun completedBlocksAndGoalsIncreaseEvidenceWithoutMultiRelationshipDoubleCounting() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val state = AppState(
            connectedDomains = listOf(
                scorecardFor(
                    status = "not_measured",
                    goalIds = listOf("rg_done", "cg_done"),
                    timeBlockIds = listOf("tb_done")
                )
            ),
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg_done", title = "8 weeks Zone 2", domainId = "domain_fitness_movement", status = "completed")
            ),
            connectedGoals = listOf(
                ConnectedGoal(
                    id = "cg_done",
                    domainId = "domain_fitness_movement",
                    title = "Sleep habit",
                    status = "completed",
                    milestones = listOf(GoalMilestone(id = "m1", title = "14 days", isCompleted = true))
                )
            ),
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_done",
                    title = "Morning Zone 2",
                    date = "2026-12-18",
                    completed = true,
                    status = "completed",
                    linkedEntityType = "domain",
                    linkedEntityId = "domain_fitness_movement"
                )
            )
        )
        val readiness = WholeLifeDomainEngine.computeDomainReadiness(state, dom)
        assertEquals(1, readiness.completedBlocksCount)
        assertEquals(2, readiness.completedGoalsCount)
        assertEquals(25, readiness.commitmentPts)
        assertEquals(25, readiness.evidenceIndexPct)
    }

    @Test
    fun practicalActionsCreditDistinctDaysAndFilterBurstAndSameDayDuplicates() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val d1 = Instant.parse("2026-12-10T08:00:00Z").toEpochMilli()
        val d2 = Instant.parse("2026-12-14T08:00:00Z").toEpochMilli()
        val d3 = Instant.parse("2026-12-18T08:00:00Z").toEpochMilli()

        // 3 distinct days -> full 25 pts
        var distinctProg = WholeLifeProgressState()
        distinctProg = WholeLifeDomainEngine.incrementPracticalAction(distinctProg, dom.id, d1)
        distinctProg = WholeLifeDomainEngine.incrementPracticalAction(distinctProg, dom.id, d2)
        distinctProg = WholeLifeDomainEngine.incrementPracticalAction(distinctProg, dom.id, d3)
        val distinctRes = WholeLifeDomainEngine.computeDomainReadiness(
            AppState(wholeLifeProgress = distinctProg),
            dom,
            referenceNowMs = Instant.parse("2026-12-20T00:00:00Z").toEpochMilli()
        )
        assertEquals(3, distinctRes.actionsLogged)
        assertEquals(3, distinctRes.creditedActionDays)
        assertEquals(0, distinctRes.duplicateActionsFiltered)
        assertEquals(25, distinctRes.actionPts)
        assertTrue(distinctRes.evidenceRecencyLabel.startsWith("Recent"))

        // 6 taps on the same day (burst + hours later) -> must match 1 day only
        var spamProg = WholeLifeDomainEngine.incrementPracticalAction(WholeLifeProgressState(), dom.id, d3)
        val singleDayRes = WholeLifeDomainEngine.computeDomainReadiness(AppState(wholeLifeProgress = spamProg), dom, d3)
        repeat(4) { i ->
            spamProg = WholeLifeDomainEngine.incrementPracticalAction(spamProg, dom.id, d3 + (i + 1) * 30_000L)
        }
        spamProg = WholeLifeDomainEngine.incrementPracticalAction(spamProg, dom.id, d3 + 4 * 3_600_000L)
        val spamRes = WholeLifeDomainEngine.computeDomainReadiness(AppState(wholeLifeProgress = spamProg), dom, d3 + 5 * 3_600_000L)
        assertEquals(6, spamRes.actionsLogged)
        assertEquals(1, spamRes.creditedActionDays)
        assertEquals(5, spamRes.duplicateActionsFiltered)
        assertEquals(singleDayRes.actionPts, spamRes.actionPts)
        assertEquals(8, spamRes.actionPts)
    }

    @Test
    fun mixedEvidenceReassessedStateAndStaleRecencyBehaveHonestly() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val oldDay1 = Instant.parse("2026-10-01T08:00:00Z").toEpochMilli()
        val oldDay2 = Instant.parse("2026-10-02T08:00:00Z").toEpochMilli()
        val oldDay3 = Instant.parse("2026-10-03T08:00:00Z").toEpochMilli()
        val refNow = Instant.parse("2026-12-20T00:00:00Z").toEpochMilli()

        var staleProg = WholeLifeProgressState()
        staleProg = WholeLifeDomainEngine.incrementPracticalAction(staleProg, dom.id, oldDay1)
        staleProg = WholeLifeDomainEngine.incrementPracticalAction(staleProg, dom.id, oldDay2)
        staleProg = WholeLifeDomainEngine.incrementPracticalAction(staleProg, dom.id, oldDay3)

        val staleRes = WholeLifeDomainEngine.computeDomainReadiness(AppState(wholeLifeProgress = staleProg), dom, refNow)
        assertTrue(staleRes.evidenceRecencyLabel.startsWith("Stale"))
        assertEquals(19, staleRes.actionPts) // 25 * 0.75 rounded

        val reassessedState = AppState(
            connectedDomains = listOf(
                scorecardFor(
                    status = "measured",
                    currentScore = 8,
                    targetScore = 9,
                    lastAssessedDate = "2026-12-19",
                    assessmentCount = 2,
                    previousScore = 5,
                    previousAssessedDate = "2026-11-15"
                )
            ),
            wholeLifeProgress = staleProg
        )
        val reassessed = WholeLifeDomainEngine.computeDomainReadiness(reassessedState, dom, refNow)
        assertEquals(WholeLifeBaselineStatus.REASSESSED, reassessed.baselineStatus)
        assertEquals(WholeLifeAssessmentState.REASSESSED, reassessed.assessmentState)
    }

    @Test
    fun legacyUntimestampedCountsAreBoundedAndSanitizeStateFiltersUnknownIds() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val legacyProg = WholeLifeProgressState(
            practicalActionCounts = mapOf(dom.id to 25)
        )
        val legacyReadiness = WholeLifeDomainEngine.computeDomainReadiness(AppState(wholeLifeProgress = legacyProg), dom)
        assertEquals(25, legacyReadiness.actionsLogged)
        assertEquals(0, legacyReadiness.creditedActionDays)
        assertEquals(4, legacyReadiness.actionPts) // capped at 0.5 day unit
        assertTrue(legacyReadiness.evidenceQualityLabel.contains("un-timestamped", ignoreCase = true))

        val dirty = WholeLifeProgressState(
            activeDomainId = "invalid_dom",
            completedLessonIds = listOf("wl_l_01a", "wl_l_01a", "unknown_lesson"),
            completedExerciseIds = listOf("wl_e_01", "unknown_ex"),
            practicalActionCounts = mapOf(
                "wl_physical_vitality" to 99999,
                "wl_sleep_recovery" to -3,
                "unknown_dom" to 50
            ),
            updatedAtMs = -100L
        )
        val clean = WholeLifeDomainEngine.sanitizeState(dirty)
        assertEquals(WholeLifeDomainCatalog.DOMAINS.first().id, clean.activeDomainId)
        assertEquals(listOf("wl_l_01a"), clean.completedLessonIds)
        assertEquals(listOf("wl_e_01"), clean.completedExerciseIds)
        assertEquals(1000, clean.practicalActionCounts["wl_physical_vitality"])
        assertEquals(0, clean.practicalActionCounts["wl_sleep_recovery"])
        assertFalse(clean.practicalActionCounts.containsKey("unknown_dom"))
        assertEquals(0L, clean.updatedAtMs)
    }

    @Test
    fun migrationPreservesWholeLifeProgressWhileKeeping14ConnectedDomainsIntact() {
        val clock = Clock.fixed(Instant.parse("2026-12-20T09:00:00Z"), ZoneOffset.UTC)
        val progress = WholeLifeProgressState(
            activeDomainId = "wl_communication",
            completedLessonIds = listOf("wl_l_09a"),
            completedExerciseIds = listOf("wl_ex_09"),
            practicalActionCounts = mapOf("wl_communication" to 2),
            updatedAtMs = 5000L
        )
        val migrated = BackupEngine.migrateToLatest(
            state = AppState(wholeLifeProgress = progress),
            clock = clock,
            nowMs = clock.millis()
        )
        assertEquals(14, migrated.connectedDomains?.size)
        assertEquals(progress, migrated.wholeLifeProgress)
    }

    @Test
    fun canonicalParityFixtureMatchesWebCalculationsExactly() {
        val dom = WholeLifeDomainCatalog.DOMAINS.first()
        val d1 = Instant.parse("2026-12-15T10:00:00Z").toEpochMilli()
        val d2 = Instant.parse("2026-12-18T10:00:00Z").toEpochMilli()
        val refNow = Instant.parse("2026-12-20T00:00:00Z").toEpochMilli()

        var prog = WholeLifeProgressState()
        prog = WholeLifeDomainEngine.toggleLessonCompletion(prog, dom.lessons.first().id, d1)
        prog = WholeLifeDomainEngine.evaluateExercise(prog, dom.id, dom.exercise.correctIndex, d1).nextProgress
        prog = WholeLifeDomainEngine.incrementPracticalAction(prog, dom.id, d1)
        prog = WholeLifeDomainEngine.incrementPracticalAction(prog, dom.id, d2)
        prog = WholeLifeDomainEngine.incrementPracticalAction(prog, dom.id, d2 + 120_000L) // burst dup

        val state = AppState(
            connectedDomains = listOf(
                scorecardFor(
                    status = "measured",
                    currentScore = 7,
                    targetScore = 9,
                    lastAssessedDate = "2026-12-18",
                    assessmentCount = 1
                )
            ),
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg_open", title = "Run half marathon", domainId = "domain_fitness_movement", status = "active")
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_done", title = "Run", date = "2026-12-18", completed = true, status = "completed", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_plan", title = "Plan", date = "2026-12-21", completed = false, status = "planned", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_skip", title = "Skip", date = "2026-12-16", completed = true, status = "skipped", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement"),
                TimeBlockTask(id = "tb_cancel", title = "Cancel", date = "2026-12-17", completed = true, status = "cancelled", linkedEntityType = "domain", linkedEntityId = "domain_fitness_movement")
            ),
            wholeLifeProgress = prog
        )

        val r = WholeLifeDomainEngine.computeDomainReadiness(state, dom, refNow)
        assertEquals(7.0, r.baselineScoreAvg ?: -1.0, 0.01)
        assertEquals(WholeLifeAssessmentState.EVIDENCE_BACKED, r.assessmentState)
        assertEquals(13, r.knowledgePts)
        assertEquals(25, r.exercisePts)
        assertEquals(17, r.actionPts)
        assertEquals(13, r.commitmentPts)
        assertEquals(68, r.evidenceIndexPct)
        assertEquals(2, r.creditedActionDays)
        assertEquals(1, r.duplicateActionsFiltered)
        assertEquals(1, r.completedBlocksCount)
        assertEquals(1, r.plannedBlocksCount)
        assertEquals(1, r.skippedBlocksCount)
        assertEquals(1, r.cancelledBlocksCount)
        assertEquals(1, r.plannedGoalsCount)
        assertEquals(0, r.completedGoalsCount)
    }

    @Test
    fun aiContextGraphAndWorkspaceSearchIsolateFinancialBalancesAndPrivateJournals() {
        val mp = MoneyPillarState(
            primaryCurrencyCode = "BDT",
            accounts = listOf(
                MoneyAccount(
                    id = "acct_secret",
                    name = "SECRET_BANK_VAULT_4422",
                    scope = MoneyFinanceScope.PERSONAL,
                    kind = MoneyAccountKind.BANK,
                    currencyCode = "BDT",
                    openingBalanceMinor = 987654321L
                )
            ),
            transactions = listOf(
                MoneyTransaction(
                    id = "tx_secret",
                    dateStr = "2026-12-20",
                    scope = MoneyFinanceScope.PERSONAL,
                    direction = MoneyTxDirection.EXPENSE,
                    status = MoneyTxStatus.PAID,
                    amountMinor = 7654321L,
                    currencyCode = "BDT",
                    accountId = "acct_secret",
                    note = "PRIVATE_RENT_MEMO_XYZ"
                )
            ),
            ventures = listOf(
                MoneyVenture(
                    id = "v_clip",
                    name = "Calm Clipper Studio",
                    modelKind = MoneyVentureModelKind.AI_PRODUCT_STARTUP,
                    status = MoneyVentureStatus.VALIDATING,
                    targetAudience = "Educational video creators"
                )
            )
        )
        val state = AppState(
            moneyPillar = mp,
            jr = listOf(
                JournalEntry(
                    id = "jr_private",
                    d = "2026-12-20",
                    t = "SECRET_JOURNAL_CONFESSION_8877",
                    m = 3
                )
            )
        )

        val bundle = AiContextGraphBuilder.buildContextBundle(
            state = state,
            routeId = "growth",
            growthHubId = "domains",
            scope = AiContextScope(
                includeLifeAtlasAndBody = true,
                includeUrgesAndMood = true,
                includeBecoming = true
            ),
            todayStr = "2026-12-20"
        )
        assertFalse(bundle.promptPrefix.contains("SECRET_BANK_VAULT_4422"))
        assertFalse(bundle.promptPrefix.contains("987654321"))
        assertFalse(bundle.promptPrefix.contains("PRIVATE_RENT_MEMO_XYZ"))
        assertFalse(bundle.promptPrefix.contains("SECRET_JOURNAL_CONFESSION_8877"))

        val searchDomain = WholeAppControlRegistry.executeTool(
            state = state,
            toolName = "search_workspace",
            args = buildJsonObject { put("query", "Communication") },
            todayStr = "2026-12-20"
        )
        assertTrue(searchDomain.ok)
        assertTrue(searchDomain.outputJson.toString().contains("wl_communication"))

        val searchVenture = WholeAppControlRegistry.executeTool(
            state = state,
            toolName = "search_workspace",
            args = buildJsonObject { put("query", "Calm Clipper") },
            todayStr = "2026-12-20"
        )
        assertTrue(searchVenture.ok)
        val ventureJson = searchVenture.outputJson.toString()
        assertTrue(ventureJson.contains("Calm Clipper Studio"))
        assertFalse(ventureJson.contains("987654321"))
        assertFalse(ventureJson.contains("SECRET_BANK_VAULT_4422"))
    }
}
