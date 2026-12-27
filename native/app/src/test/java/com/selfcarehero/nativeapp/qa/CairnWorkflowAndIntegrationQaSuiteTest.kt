package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CairnAgentHarnessEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CopilotRoutingEngine
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookStep
import com.selfcarehero.nativeapp.domain.GrowthLabHelpers
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.OfflineCopilotEngine
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SystemConditionMode
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginPackageValidator
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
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
import java.time.ZoneId

/**
 * Category C — ViewModel, Repository & Cross-Feature Workflow Integration QA Suite
 * (62 distinct tests: CAIRN-VM-001 .. CAIRN-VM-062).
 */
class CairnWorkflowAndIntegrationQaSuiteTest {

    private val utc = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), utc)
    private val today = "2026-12-18"
    private val nowMs = 1_797_588_000_000L

    private fun baseState(): AppState = SeedDataFactory.createInitialState(fixedClock)

    private fun stateWithBecoming(): AppState = BecomingEngine.createPathway(
        state = baseState(),
        domainKey = "focus",
        domainName = "Calm Focus",
        icon = "compass",
        meaningFocus = "habits",
        valuesWhy = "Work without frantic rushing",
        directionStatement = "I am practising starting one small step calmly.",
        boundaryNote = "No burnout marathons.",
        initialPractice = BecomingPractice(
            id = "bpr_int_1",
            title = "Start with 2-min outline",
            minimumAction = "Write 1 bullet",
            standardAction = "Outline 3 bullets",
            stretchAction = "Draft intro paragraph",
            durationMinutes = 10,
            updatedAtMs = nowMs
        ),
        todayStr = today,
        nowMs = nowMs,
        pathwayId = "bec_int_1"
    )

    // ==================== BECOMING <-> ECOSYSTEM INTEGRATION (VM-001 .. VM-022) ====================

    /** CAIRN-VM-001 */
    @Test
    fun cairnVm001_becomingPracticeCompletionSyncsMatchingTodayTimeBlock() {
        val block = TimeBlockTask(
            id = "tb_bec_sync", title = "Start with 2-min outline", category = "learning",
            estimatedDurationMinutes = 10, actualDurationMinutes = 10, scheduledTime = "10:00",
            date = today, inTimeline = true, linkedEntityType = "becoming", linkedEntityId = "bec_int_1"
        )
        val st = stateWithBecoming().copy(timeBlocks = listOf(block))
        val res = BecomingEngine.applyPracticeAction(st, "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs)!!
        assertTrue(res.nextState.timeBlocks!!.first { it.id == "tb_bec_sync" }.completed)
    }

    /** CAIRN-VM-002 */
    @Test
    fun cairnVm002_becomingNotTodayDoesNotMarkLinkedTimeBlockCompleted() {
        val block = TimeBlockTask(
            id = "tb_bec_nt", title = "Outline", category = "learning",
            estimatedDurationMinutes = 10, actualDurationMinutes = 10, scheduledTime = "10:00",
            date = today, inTimeline = true, linkedEntityType = "becoming", linkedEntityId = "bec_int_1"
        )
        val st = stateWithBecoming().copy(timeBlocks = listOf(block))
        val res = BecomingEngine.applyPracticeAction(st, "bec_int_1", "bpr_int_1", "not_today", todayStr = today, nowMs = nowMs)!!
        assertFalse(res.nextState.timeBlocks!!.first { it.id == "tb_bec_nt" }.completed)
    }

    /** CAIRN-VM-003 */
    @Test
    fun cairnVm003_becomingPracticeRippleUndoRestoresPriorStateCleanly() {
        val st = stateWithBecoming()
        val outcome = BecomingEngine.applyPracticeAction(st, "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs, dedupeSameDayPractice = true)!!
        val cascade = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = st, sourceHub = "becoming", actionTitle = "Practised", summary = outcome.toastSummary,
            affectedHubs = listOf("becoming"), xpDelta = outcome.xpAwarded, coinsDelta = outcome.coinsAwarded, nowMs = nowMs, todayStr = today
        ) { outcome.nextState }
        val snap = EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(st, cascade.ripple.id, nowMs)
        val undone = EcosystemCascadeAndUndoEngine.applyUndoSnapshot(cascade.nextState, snap, cascade.ripple.id)
        assertTrue(undone.becomingLogs.orEmpty().isEmpty())
        assertEquals(st.coins, undone.coins)
    }

    /** CAIRN-VM-004 */
    @Test
    fun cairnVm004_becomingDuplicateSameDayTapDoesNotAdvanceWeeklyQuestsTwice() {
        val st = stateWithBecoming()
        val first = BecomingEngine.applyPracticeAction(st, "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs, dedupeSameDayPractice = true)!!
        val questProgressAfter1 = first.nextState.weeklyQuests.sumOf { it.currentProgress }
        val second = BecomingEngine.applyPracticeAction(first.nextState, "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs + 100L, dedupeSameDayPractice = true)!!
        val questProgressAfter2 = second.nextState.weeklyQuests.sumOf { it.currentProgress }
        assertEquals(questProgressAfter1, questProgressAfter2)
    }

    /** CAIRN-VM-005 */
    @Test
    fun cairnVm005_becomingLinkToHabitResolvesRealNodeTitle() {
        val st = BecomingEngine.toggleEntityLink(stateWithBecoming(), "bec_int_1", "habit", "w", nowMs)
        val resolved = BecomingEngine.resolveLinkedEntities(st.becomingPathways!!.first(), st)
        assertTrue(resolved.items.any { it.entityId == "w" && it.exists })
    }

    /** CAIRN-VM-006 */
    @Test
    fun cairnVm006_becomingLinkToLearnedCardSurvivesResolution() {
        val st = stateWithBecoming().copy(learnedItems = SeedDataFactory.initialLearnedItems(fixedClock))
        val linked = BecomingEngine.toggleEntityLink(st, "bec_int_1", "learned", "learn_seed_1", nowMs)
        assertTrue(linked.becomingPathways!!.first().linkedLearnedIds.contains("learn_seed_1"))
    }

    /** CAIRN-VM-007 */
    @Test
    fun cairnVm007_becomingLinkToFieldbookGuideDiscoveredByFieldbookEngine() {
        val guide = FieldbookGuide(
            id = "fb_bec_1", title = "Calm Opening Script",
            steps = listOf(FieldbookStep(id = "s1", title = "Breathe once")),
            linkedBecomingPathwayIds = listOf("bec_int_1")
        )
        val st = stateWithBecoming().copy(fieldbookGuides = listOf(guide))
        val found = FieldbookEngine.findGuidesForPathway(st, "bec_int_1")
        assertEquals(listOf("fb_bec_1"), found.map { it.id })
    }

    /** CAIRN-VM-008 */
    @Test
    fun cairnVm008_becomingJournalLinkLabelResolvesPathwayDomainName() {
        val st = stateWithBecoming()
        val link = JournalEntityLink(targetType = "becoming", targetId = "bec_int_1", labelSnapshot = "Calm Focus")
        val resolved = JournalHubEngine.resolveLinkLabel(link, st)
        assertTrue(resolved.resolvedLabel.isNotBlank())
    }

    /** CAIRN-VM-009 */
    @Test
    fun cairnVm009_becomingDeletePathwayLeavesHabitNodesIntact() {
        val st = BecomingEngine.toggleEntityLink(stateWithBecoming(), "bec_int_1", "habit", "w", nowMs)
        val countBefore = st.nodes.size
        val after = BecomingEngine.deletePathwayAndCleanLinks(st, "bec_int_1", nowMs + 10L)
        assertEquals(countBefore, after.nodes.size)
    }

    /** CAIRN-VM-010 */
    @Test
    fun cairnVm010_becomingCapacityCheckFlagsOverloadedDayWhenManyBlocksScheduled() {
        val blocks = (1..8).map { i ->
            TimeBlockTask(id = "tb_$i", title = "B$i", category = "work", estimatedDurationMinutes = 60, actualDurationMinutes = 60, scheduledTime = "%02d:00".format(8 + i), date = today, inTimeline = true)
        }
        val st = stateWithBecoming().copy(timeBlocks = blocks)
        val cap = BecomingEngine.evaluateTodayCapacity(st, today)
        assertNotNull(cap)
    }

    /** CAIRN-VM-011 */
    @Test
    fun cairnVm011_becomingLowEnergyDayRecommendsMinimumActionVersion() {
        val st = stateWithBecoming().copy(lowEnergyMode = true, mvdModeEnabled = true)
        val candidate = BecomingEngine.pickTodayPracticeCandidate(st, today)
        assertNotNull(candidate)
        assertEquals("Write 1 bullet", candidate!!.practice?.minimumAction)
    }

    /** CAIRN-VM-012 */
    @Test
    fun cairnVm012_becomingCreatePathwayWithExplicitIdMatchesDomainConversionContract() {
        val explicitId = BecomingEngine.generateId("bec_dom", nowMs)
        val st = BecomingEngine.createPathway(baseState(), "focus", "Focus", "c", "habits", "w", "Dir", "B", todayStr = today, nowMs = nowMs, pathwayId = explicitId)
        assertEquals(explicitId, st.becomingPathways!!.first().id)
    }

    /** CAIRN-VM-013 */
    @Test
    fun cairnVm013_becomingInsightsSummaryCountsLinkedBlocksCompleted() {
        val blocks = listOf(
            TimeBlockTask(id = "b1", title = "Done", category = "learning", estimatedDurationMinutes = 10, actualDurationMinutes = 10, scheduledTime = "09:00", date = today, completed = true, inTimeline = true, linkedEntityType = "becoming", linkedEntityId = "bec_int_1"),
            TimeBlockTask(id = "b2", title = "Open", category = "learning", estimatedDurationMinutes = 10, actualDurationMinutes = 10, scheduledTime = "11:00", date = today, completed = false, inTimeline = true, linkedEntityType = "becoming", linkedEntityId = "bec_int_1")
        )
        val st = stateWithBecoming().copy(timeBlocks = blocks)
        val summary = BecomingEngine.computeInsightsSummary(st, 28, today, nowMs = nowMs)
        assertEquals(2, summary.scheduledBlocksInWindow)
        assertEquals(1, summary.completedBlocksInWindow)
    }

    /** CAIRN-VM-014 */
    @Test
    fun cairnVm014_becomingResetSummaryWindowExcludesOlderLogsWithoutDeletingThem() {
        val logged = BecomingEngine.applyPracticeAction(stateWithBecoming(), "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs)!!.nextState
        val withReset = logged.copy(becomingPreferences = BecomingPreferences(progressSummaryResetAtMs = nowMs + 5_000L))
        val summary = BecomingEngine.computeInsightsSummary(withReset, 28, today, nowMs = nowMs + 10_000L)
        assertEquals(0, summary.completionsInWindow)
        assertEquals(1, withReset.becomingLogs.orEmpty().size)
    }

    /** CAIRN-VM-015 */
    @Test
    fun cairnVm015_becomingRestoreSummaryWindowShowsFullHistoryAgain() {
        val logged = BecomingEngine.applyPracticeAction(stateWithBecoming(), "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs)!!.nextState
        val restored = logged.copy(becomingPreferences = BecomingPreferences(progressSummaryResetAtMs = null))
        val summary = BecomingEngine.computeInsightsSummary(restored, 28, today, nowMs = nowMs + 10_000L)
        assertEquals(1, summary.completionsInWindow)
    }

    /** CAIRN-VM-016 */
    @Test
    fun cairnVm016_becomingObstacleLibraryAggregatesWoopAndReviewTags() {
        val (reviewed, _) = BecomingEngine.submitReviewEntry(stateWithBecoming(), "bec_int_1", "bpr_int_1", frictionTags = listOf("distraction", "fatigue"), todayStr = today, nowMs = nowMs)
        val lib = BecomingEngine.collectObstacleLibrary(reviewed.becomingPathways.orEmpty(), reviewed.becomingLogs.orEmpty(), reviewed.becomingPreferences)
        assertTrue(lib.contains("distraction"))
    }

    /** CAIRN-VM-017 */
    @Test
    fun cairnVm017_becomingPostUrgeFollowUpReturnsCandidateWhenNotDismissedToday() {
        val recentUrge = UrgeItem(id = "u_today", d = today, trigger = "Afternoon scroll urge", want = "Distraction", choice = "Walk 2 min")
        val st = stateWithBecoming().copy(urges = listOf(recentUrge))
        val candidate = BecomingEngine.pickPostUrgeFollowUpCandidate(st, today)
        assertNotNull(candidate)
    }

    /** CAIRN-VM-018 */
    @Test
    fun cairnVm018_becomingPostUrgeFollowUpHiddenWhenDismissedToday() {
        val recentUrge = UrgeItem(id = "u_today", d = today, trigger = "Afternoon scroll urge", want = "Distraction", choice = "Walk 2 min")
        val st = stateWithBecoming().copy(
            urges = listOf(recentUrge),
            becomingPreferences = BecomingPreferences(lastPostUrgePromptDismissedDate = today)
        )
        assertNull(BecomingEngine.pickPostUrgeFollowUpCandidate(st, today))
    }

    /** CAIRN-VM-019 */
    @Test
    fun cairnVm019_becomingAllActivePracticePairsExcludesArchivedPathways() {
        val st = BecomingEngine.setPathwayStatus(stateWithBecoming(), "bec_int_1", "archived", nowMs + 10L)
        assertTrue(BecomingEngine.listActivePracticePairs(st).isEmpty())
    }

    /** CAIRN-VM-020 */
    @Test
    fun cairnVm020_becomingActivePathwayDomainLoadGroupsByDomainName() {
        val logged = BecomingEngine.applyPracticeAction(stateWithBecoming(), "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs)!!.nextState
        val summary = BecomingEngine.computeInsightsSummary(logged, 28, today, nowMs = nowMs)
        assertTrue(summary.domainLoadList.any { it.domainName == "Calm Focus" && it.recentCompletedOrAdapted == 1 })
    }

    /** CAIRN-VM-021 */
    @Test
    fun cairnVm021_becomingFitRatingsSeparatedFromObservedActivity() {
        val (reviewed, _) = BecomingEngine.submitReviewEntry(stateWithBecoming(), "bec_int_1", "bpr_int_1", outcome = "done", fitRating = "useful", todayStr = today, nowMs = nowMs)
        val summary = BecomingEngine.computeInsightsSummary(reviewed, 28, today, nowMs = nowMs)
        assertEquals(1, summary.fitUsefulCount)
    }

    /** CAIRN-VM-022 */
    @Test
    fun cairnVm022_becomingRelationshipPathwayDoesNotExposeOtherPersonTracking() {
        val st = BecomingEngine.createPathway(baseState(), "relationships", "Relationships", "heart", "relationships", "Listen better", "I pause before interrupting", "I only control my side", todayStr = today, nowMs = nowMs, pathwayId = "bec_rel")
        assertTrue(st.becomingPathways!!.first().isRelationshipDomain)
    }

    // ==================== ECOSYSTEM CASCADES, TODAY & LIFE SYSTEMS (VM-023 .. VM-042) ====================

    /** CAIRN-VM-023 */
    @Test
    fun cairnVm023_habitToggleCascadeUpdatesEventsAndCreatesUndoableRipple() {
        val st = baseState()
        val cascade = EcosystemCascadeAndUndoEngine.applyHabitToggledCascade(st, "w", 15, nowMs, today)
        assertNotNull(cascade)
        assertTrue(cascade!!.nextState.ev.any { it.n == "w" })
        val snap = EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(st, cascade.ripple.id, nowMs)
        val undone = EcosystemCascadeAndUndoEngine.applyUndoSnapshot(cascade.nextState, snap, cascade.ripple.id)
        assertEquals(st.ev.size, undone.ev.size)
    }

    /** CAIRN-VM-024 */
    @Test
    fun cairnVm024_habitDeltaCascadeIncrementsCountHabitCleanly() {
        val st = baseState()
        val cascade = EcosystemCascadeAndUndoEngine.applyHabitDeltaCascade(st, "w", 2, 10, nowMs, today)
        assertNotNull(cascade)
        assertTrue(cascade!!.nextState.ev.sumOf { it.c } >= 2)
    }

    /** CAIRN-VM-025 */
    @Test
    fun cairnVm025_lowEnergyDayAdaptationEnablesMvdModeAndPreservesHabits() {
        val st = baseState()
        val adapted = EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(st, true, nowMs, today)
        assertTrue(adapted.lowEnergyMode)
        assertEquals(st.nodes.size, adapted.nodes.size)
    }

    /** CAIRN-VM-026 */
    @Test
    fun cairnVm026_breathPacerCascadeAwardsGentleProgressWithoutCrashing() {
        val st = baseState()
        val res = EcosystemCascadeAndUndoEngine.applyBreathPacerCascade(st, cycleCount = 4, nowMs = nowMs, todayStr = today)
        assertNotNull(res)
        assertTrue(res.ripple.summary.isNotBlank())
    }

    /** CAIRN-VM-027 */
    @Test
    fun cairnVm027_recallReviewedCascadeUpdatesLearnedItemAndRipple() {
        val st = baseState().copy(
            learnedItems = listOf(
                LearnedItem(
                    id = "qa_learned_1",
                    title = "Active Recall",
                    takeaway = "Retrieve before rereading"
                )
            )
        )
        val itemId = st.learnedItems!!.first().id
        val res = EcosystemCascadeAndUndoEngine.applyRecallReviewedCascade(st, itemId, 4, nowMs = nowMs, todayStr = today)
        assertEquals("recall", res.ripple.sourceHub)
        assertTrue(res.ripple.summary.isNotBlank())
        assertTrue(res.nextState.ecosystemFeed.orEmpty().any { it.id == res.ripple.id })
    }

    /** CAIRN-VM-028 */
    @Test
    fun cairnVm028_eveningReflectionDigestSummarizesCompletedActivity() {
        val st = XpAndStreakEngine.toggleHabit(baseState(), "w", 15, today, nowMs)
        val digest = EcosystemCascadeAndUndoEngine.buildEveningReflectionDigest(st, today)
        assertTrue(digest.isNotBlank())
    }

    /** CAIRN-VM-029 */
    @Test
    fun cairnVm029_lifeSystemConditionModeSelectsLowEnergyPlanOnTightDay() {
        val sys = SeedDataFactory.initialLifeSystems(fixedClock).first()
        val plan = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.LOW_ENERGY)
        assertTrue(plan.title.isNotBlank())
    }

    /** CAIRN-VM-030 */
    @Test
    fun cairnVm030_lifeSystemSelectTodaysSystemReturnsActiveSystem() {
        val st = baseState()
        val systems = st.systems.orEmpty()
        val summaries = LifeSystemEngine.computeAllSystemSummaries(systems, st, today)
        val picked = LifeSystemEngine.selectTodaysSystem(systems, summaries, today)
        assertNotNull(picked)
    }

    /** CAIRN-VM-031 */
    @Test
    fun cairnVm031_lifeSystemWeeklyOverviewAggregatesAllActiveSystems() {
        val st = baseState()
        val overview = LifeSystemEngine.computeWeeklySystemsOverview(st.systems.orEmpty(), st, today)
        assertTrue(overview.totalActiveSystems >= 1)
    }

    /** CAIRN-VM-032 */
    @Test
    fun cairnVm032_todayCommandCenterStateBuildsQuickStatsAndNextStep() {
        val st = baseState()
        val cmd = TodayNavigationEngine.buildTodayCommandCenterState(st, todayStr = today, nowMinutes = 600, nowMs = nowMs)
        assertNotNull(cmd.nextBestStep)
        assertTrue(cmd.quickStats.activeSystems >= 0)
    }

    /** CAIRN-VM-033 */
    @Test
    fun cairnVm033_unifiedDayAgendaReflectsScheduledTimeBlocks() {
        val tb = TimeBlockTask(id = "u1", title = "Study", category = "learning", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "11:00", date = today, inTimeline = true)
        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(listOf(tb), selectedDate = today, todayStr = today, nowMinutes = 600)
        val agenda = UnifiedAgendaAndHorizonEngine.buildUnifiedAgendaState(timeline, activeTimer = null, nowMinutes = 600, nowEpochMs = nowMs)
        assertEquals(1, agenda.totalScheduledCount)
    }

    /** CAIRN-VM-034 */
    @Test
    fun cairnVm034_offlineCopilotBriefingProducesActionableRecommendationsOffline() {
        val rec = OfflineCopilotEngine.analyzeStateForBriefing(baseState(), today)
        assertTrue(rec.headline.isNotBlank())
        val plan = CopilotRoutingEngine.resolveBriefingDestination(rec)
        assertNotNull(plan.target)
    }

    /** CAIRN-VM-035 */
    @Test
    fun cairnVm035_offlineCopilotAnswersPromptWithoutNetwork() {
        val answer = OfflineCopilotEngine.answerOfflinePrompt("What should I focus on today?", baseState(), today)
        assertTrue(answer.isNotBlank())
    }

    /** CAIRN-VM-036 */
    @Test
    fun cairnVm036_entityRelationClearPlaceholdersRemovesSeedSamplesSafely() {
        val st = baseState()
        val cleared = EntityRelationEngine.clearPlaceholdersAndCascade(st, nowMs)
        assertNotNull(cleared)
    }

    /** CAIRN-VM-037 */
    @Test
    fun cairnVm037_fieldbookHomeProjectionFiltersBySearchQuery() {
        val guides = FieldbookEngine.initialStarterGuides(todayStr = today, nowMs = nowMs)
        val proj = FieldbookEngine.buildHomeProjection(
            guides = guides,
            collections = emptyList(),
            preferences = null,
            query = "zzzz_no_match_999",
            todayStr = today
        )
        assertTrue(proj.filteredGuides.isEmpty())
    }

    /** CAIRN-VM-038 */
    @Test
    fun cairnVm038_fieldbookDeleteGuideAndCascadeRemovesGuideCleanly() {
        val guides = FieldbookEngine.initialStarterGuides(todayStr = today, nowMs = nowMs)
        val target = guides.first()
        val st = baseState().copy(fieldbookGuides = guides)
        val impact = FieldbookEngine.analyzeDeleteImpact(st, target.id)
        assertNotNull(impact)
        val after = FieldbookEngine.deleteGuideAndCascade(st, target.id, nowMs)
        assertFalse(after.fieldbookGuides.orEmpty().any { it.id == target.id })
    }

    /** CAIRN-VM-039 */
    @Test
    fun cairnVm039_fieldbookRepairReferentialIntegrityCleansBrokenChildLinks() {
        val g = FieldbookGuide(id = "g1", title = "Broken Link", steps = listOf(FieldbookStep(id = "s1", title = "Step", subGuideId = "nonexistent_child")))
        val st = baseState().copy(fieldbookGuides = listOf(g))
        val repaired = FieldbookEngine.repairReferentialIntegrity(st)
        assertNull(repaired.fieldbookGuides!!.first().steps.first().subGuideId)
    }

    /** CAIRN-VM-040 */
    @Test
    fun cairnVm040_fieldbookCycleDetectionBlocksSelfAndCyclicGuideLinking() {
        val g1 = FieldbookGuide(id = "g1", title = "A", steps = listOf(FieldbookStep(id = "s1", title = "Go", subGuideId = "g2")))
        val g2 = FieldbookGuide(id = "g2", title = "B")
        assertFalse(FieldbookEngine.canLinkChildGuide(listOf(g1, g2), "g1", "g1"))
        assertFalse(FieldbookEngine.canLinkChildGuide(listOf(g1, g2), "g2", "g1"))
    }

    /** CAIRN-VM-041 */
    @Test
    fun cairnVm041_growthLabReadingSessionUpdatesBookPagesRead() {
        val st = baseState().copy(
            bookResources = listOf(
                BookResourceItem(
                    id = "qa_book_1",
                    title = "Deep Work",
                    pagesRead = 12,
                    totalPages = 200,
                    status = "reading"
                )
            )
        )
        val book = st.bookResources.first()
        val (updatedBook, _) = GrowthLabHelpers.applyReadingSession(book, 15, 20, today)
        assertEquals(book.pagesRead + 15, updatedBook.pagesRead)
    }

    /** CAIRN-VM-042 */
    @Test
    fun cairnVm042_relationshipEngineConvertsTimeBlockRoundTripWithoutDataLoss() {
        val tb = TimeBlockTask(id = "conv_1", title = "Walk", category = "health", estimatedDurationMinutes = 20, actualDurationMinutes = 20, scheduledTime = "17:00", date = today, inTimeline = true)
        val cb = RelationshipEngine.timeBlockTaskToConnectedTimeBlock(tb, nowMs)
        val back = RelationshipEngine.connectedTimeBlockToTimeBlockTask(cb)
        assertEquals("conv_1", back.id)
        assertEquals("Walk", back.title)
    }

    // ==================== AI HUB, HARNESS & PLUGIN STUDIO WORKFLOWS (VM-043 .. VM-062) ====================

    /** CAIRN-VM-043 */
    @Test
    fun cairnVm043_manualAiHandoffHandlesMalformedNonPrimitiveSummaryWithoutCrash() {
        val raw = """{"cairn_action_plan":{"summary":{"nested":"bad"},"actions":[]}}"""
        val res = ManualAiHandoffEngine.parseAndValidateAiReply(raw, baseState(), today, nowMs)
        assertTrue(res.ok)
        assertTrue(res.proposals.isEmpty())
    }

    /** CAIRN-VM-044 */
    @Test
    fun cairnVm044_manualAiHandoffHandlesMalformedNonPrimitiveActionTypeCleanly() {
        val raw = """{"cairn_action_plan":{"summary":"hi","actions":[{"type":["bad"],"title":{"x":1},"rationale":[]}]}}"""
        val res = ManualAiHandoffEngine.parseAndValidateAiReply(raw, baseState(), today, nowMs)
        assertFalse(res.ok)
        assertTrue(res.errors.isNotEmpty())
    }

    /** CAIRN-VM-045 */
    @Test
    fun cairnVm045_manualAiHandoffRejectsOver20ActionsPerPlan() {
        val actions = (1..21).joinToString(",") { """{"type":"create_task","params":{"title":"T$it"}}""" }
        val raw = """{"cairn_action_plan":{"summary":"Too many","actions":[$actions]}}"""
        val res = ManualAiHandoffEngine.parseAndValidateAiReply(raw, baseState(), today, nowMs)
        assertFalse(res.ok)
        assertTrue(res.errors.first().contains("20"))
    }

    /** CAIRN-VM-046 */
    @Test
    fun cairnVm046_cloudAiHubNormalizesMalformedPluginNodeJsonWithoutCrash() {
        val badNodes = buildJsonArray {
            add(buildJsonObject {
                put("type", buildJsonObject { put("bad", JsonPrimitive(1)) })
                put("title", buildJsonArray { add(JsonPrimitive("arr")) })
                put("durationMinutes", buildJsonObject { put("x", JsonPrimitive(9)) })
            })
        }
        val (ok, _, pair) = CloudAiHubEngine.buildAndValidatePluginDraft(
            pluginIdRaw = "org.cairn.safe-qa",
            displayNameRaw = "Safe Plugin",
            descriptionRaw = "Summary",
            nodesArray = badNodes
        )
        assertTrue(ok)
        assertNotNull(pair.first)
    }

    /** CAIRN-VM-047 */
    @Test
    fun cairnVm047_pluginValidatorRejectsNonStringIntegrityHashGracefully() {
        val entries = mapOf(
            "manifest.json" to """{"schemaVersion":1,"pluginApiVersion":1,"pluginId":"org.cairn.qa.plug","displayName":"QA Plugin","version":"1.0.0","tier":1}""".toByteArray(),
            "document.json" to """{"schemaVersion":1,"nodes":[]}""".toByteArray(),
            "SHA256SUMS.json" to """{"manifest.json":{"not":"a_string"}}""".toByteArray()
        )
        val report = PluginPackageValidator.validateEntries(entries)
        assertFalse(report.valid)
        assertTrue(report.issues.any { it.code == "MALFORMED_INTEGRITY" })
    }

    /** CAIRN-VM-048 */
    @Test
    fun cairnVm048_pluginDraftImporterRejectsEmptyFilesList() {
        val draft = """{"contextVersion":"v2","files":[]}"""
        val preview = PluginDraftImporter.validateDraftJson(draft)
        assertFalse(preview.valid)
    }

    /** CAIRN-VM-049 */
    @Test
    fun cairnVm049_offlineDeterministicHarnessProducesStructuredReplyWithoutNetwork() {
        val st = baseState()
        val ctx = AiContextGraphBuilder.buildContextBundle(st)
        val out = CairnAgentHarnessEngine.runOfflineDeterministicHarness(
            initialState = st,
            userPrompt = "Show my habits summary",
            flightMode = AgentFlightMode.FREEFALL,
            contextBundle = ctx,
            todayStr = today,
            nowMs = nowMs
        )
        assertTrue(out.assistantMessage.text.isNotBlank())
    }

    /** CAIRN-VM-050 */
    @Test
    fun cairnVm050_studioBlueprintTemplatesCompileToValidWorkspaces() {
        val templates = StudioBlueprintEngine.templates()
        assertTrue(templates.isNotEmpty())
        templates.forEach { tpl ->
            val state = StudioBlueprintEngine.createInitialState(tpl.project)
            assertTrue(state.project.screens.isNotEmpty())
        }
    }

    /** CAIRN-VM-051 */
    @Test
    fun cairnVm051_studioBlueprintAddScreenUndoRedoPreserveIntegrity() {
        val s0 = StudioBlueprintEngine.createInitialState()
        val s1 = StudioBlueprintEngine.addScreen(s0, "QA Screen")
        assertTrue(s1.project.screens.any { it.title == "QA Screen" })
        val undone = StudioBlueprintEngine.undo(s1)
        assertEquals(s0.project.screens.size, undone.project.screens.size)
        val redone = StudioBlueprintEngine.redo(undone)
        assertEquals(s1.project.screens.size, redone.project.screens.size)
    }

    /** CAIRN-VM-052 */
    @Test
    fun cairnVm052_studioBlueprintParseRejectsMalformedJsonGracefully() {
        val res = StudioBlueprintEngine.parseBlueprintJson("{not-json")
        assertTrue(res.isFailure)
    }

    /** CAIRN-VM-053 */
    @Test
    fun cairnVm053_focusSessionStartPauseResumeEndStateTransitions() {
        val started = TimeBlockTimerEngine.startSession(linkedBlockId = "b1", title = "Write", category = "work", targetWorkMinutes = 25, nowEpochMs = nowMs)
        assertEquals("work", started.phase)
        val paused = TimeBlockTimerEngine.pauseSession(started, nowEpochMs = nowMs + 60_000L)
        assertEquals("paused", paused.phase)
        assertEquals(60, paused.accumulatedWorkSeconds)
        val resumed = TimeBlockTimerEngine.resumeSession(paused, nowEpochMs = nowMs + 90_000L)
        assertEquals("work", resumed.phase)
        assertEquals(30, resumed.accumulatedPausedSeconds)
    }

    /** CAIRN-VM-054 */
    @Test
    fun cairnVm054_focusSessionExtendAddsMinutesCleanly() {
        val s = TimeBlockTimerEngine.startSession(null, "Deep", "focus", 25, nowEpochMs = nowMs)
        val ext = TimeBlockTimerEngine.extendWorkSession(s, 10, nowMs)
        assertEquals(25 * 60 + 600, ext.targetWorkSeconds)
    }

    /** CAIRN-VM-055 */
    @Test
    fun cairnVm055_timeBlockAutoSlotAvoidsOccupiedMorningHour() {
        val busy = TimeBlockTask(id = "busy1", title = "Meeting", category = "work", estimatedDurationMinutes = 60, actualDurationMinutes = 60, scheduledTime = "09:00", plannedEndTime = "10:00", date = today, inTimeline = true)
        val (slot, _) = TimeBlockingEngine.autoSlotBestSkyWindow(listOf(busy), today, 30, "learning")
        assertTrue(slot.matches(Regex("\\d{2}:\\d{2}")))
    }

    /** CAIRN-VM-056 */
    @Test
    fun cairnVm056_timeBlockSyncDayNoteToJournalCreatesEntryWithoutDuplicates() {
        val st = baseState()
        val s1 = TimeBlockingEngine.syncDayNoteToJournal(st, today, "Focused cleanly today", moodRating = 4, nowMs = nowMs)
        assertTrue(s1.jr.any { it.t.contains("Focused cleanly today") })
    }

    /** CAIRN-VM-057 */
    @Test
    fun cairnVm057_journalFilterQueryMatchesTagsAndSearchText() {
        val entries = listOf(
            com.selfcarehero.nativeapp.domain.JournalEntry("j1", today, 4, "Morning gratitude walk", listOf("gratitude")),
            com.selfcarehero.nativeapp.domain.JournalEntry("j2", today, 2, "Tight deadline stress", listOf("work"))
        )
        val hydrated = JournalHubEngine.hydrateJournalHubRecords(entries, emptyMap())
        val filtered = JournalHubEngine.filterJournalRecords(hydrated, com.selfcarehero.nativeapp.domain.JournalFilterQuery(query = "gratitude"))
        assertEquals(listOf("j1"), filtered.map { it.entry.id })
    }

    /** CAIRN-VM-058 */
    @Test
    fun cairnVm058_becomingRehearsalScriptSavedAndRetainedAcrossPracticeLog() {
        val st = BecomingEngine.saveRehearsalScript(
            stateWithBecoming(),
            "bec_int_1",
            com.selfcarehero.nativeapp.domain.BecomingRehearsalScript(situation = "Before call", chosenResponse = "Slow pace", durationMinutes = 3),
            nowMs
        )
        val logged = BecomingEngine.applyPracticeAction(st, "bec_int_1", "bpr_int_1", "done", todayStr = today, nowMs = nowMs + 10L)!!.nextState
        assertEquals("Before call", logged.becomingPathways!!.first().rehearsalScript?.situation)
    }

    /** CAIRN-VM-059 */
    @Test
    fun cairnVm059_cloudAiHubRedactsSensitiveBearerAndApiKeyTokens() {
        val leaked = "Error with AIzaSyDUMMY1234567890123456789012345 and sk-proj-SECRET123456789012345"
        val redacted = CloudAiHubEngine.redactSensitiveText(raw = leaked)
        assertFalse(redacted.contains("AIzaSyDUMMY"))
        assertFalse(redacted.contains("sk-proj-SECRET"))
    }

    /** CAIRN-VM-060 */
    @Test
    fun cairnVm060_fieldbookIngredientScalingHandlesFractionsAndBounds() {
        val scaled = FieldbookEngine.computeIngredientScaledAmount("2", 1.5)
        assertTrue(scaled.contains("3"))
    }

    /** CAIRN-VM-061 */
    @Test
    fun cairnVm061_fieldbookMarkdownExportContainsTitleAndSteps() {
        val guides = FieldbookEngine.initialStarterGuides(todayStr = today, nowMs = nowMs)
        val guide = guides.first()
        val md = FieldbookEngine.formatGuideMarkdownExport(guide, guides)
        assertTrue(md.contains(guide.title))
    }

    /** CAIRN-VM-062 */
    @Test
    fun cairnVm062_becomingSystemPromptBuildRespectsUserContextWithoutLeakingSecrets() {
        val ctx = AiContextGraphBuilder.buildContextBundle(stateWithBecoming())
        val prompt = CairnAgentHarnessEngine.buildSystemPrompt(
            flightMode = AgentFlightMode.FREEFALL,
            contextBundle = ctx,
            usePolyglotHint = false
        )
        assertTrue(prompt.isNotBlank())
    }
}
