package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.MONEY_NON_ADVISORY_NOTICE
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyAccountKind
import com.selfcarehero.nativeapp.domain.MoneyBudgetCap
import com.selfcarehero.nativeapp.domain.MoneyClientDelivery
import com.selfcarehero.nativeapp.domain.MoneyCommitment
import com.selfcarehero.nativeapp.domain.MoneyCompetencyStage
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyCurrencyLedgerSummary
import com.selfcarehero.nativeapp.domain.MoneyDeliveryStatus
import com.selfcarehero.nativeapp.domain.MoneyEvidenceOutcome
import com.selfcarehero.nativeapp.domain.MoneyEvidenceStrength
import com.selfcarehero.nativeapp.domain.MoneyEvidenceType
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyForecastInputs
import com.selfcarehero.nativeapp.domain.MoneyFxReferenceRate
import com.selfcarehero.nativeapp.domain.MoneyLead
import com.selfcarehero.nativeapp.domain.MoneyLeadStage
import com.selfcarehero.nativeapp.domain.MoneyOpportunityEvidence
import com.selfcarehero.nativeapp.domain.MoneySelfAssessment
import com.selfcarehero.nativeapp.domain.MoneyOpportunityScorecard
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTransaction
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.MoneyUnitEconomicsInputs
import com.selfcarehero.nativeapp.domain.MoneyValidationStage
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.domain.MoneyVentureModelKind
import com.selfcarehero.nativeapp.domain.MoneyVentureStatus
import com.selfcarehero.nativeapp.domain.MoneyWipTransitionResult
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyPillarEngineTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun catalogIntegrityHasZeroIssuesAndIncludesNonAdvisoryNotice() {
        val issues = MoneyPillarCurriculumCatalog.validateIntegrity()
        assertTrue("Expected zero catalog issues, found: $issues", issues.isEmpty())
        assertTrue(MONEY_NON_ADVISORY_NOTICE.contains("not licensed financial"))
        assertEquals(7, MoneyPillarCurriculumCatalog.tracks.size)
        assertEquals(21, MoneyPillarCurriculumCatalog.lessons.size)
        assertEquals(12, MoneyPillarCurriculumCatalog.competencies.size)
        assertEquals(10, MoneyPillarCurriculumCatalog.businessModelPlaybooks.size)
        assertEquals(10, MoneyPillarCurriculumCatalog.biasChecklist.size)
    }

    @Test
    fun minorUnitParsingAndFormattingAvoidFloatingPointDrift() {
        assertEquals(125050L, MoneyCurrencyHelper.parseToMinorUnits("৳1,250.50", "BDT"))
        assertEquals(20000L, MoneyCurrencyHelper.parseToMinorUnits("$200", "USD"))
        assertEquals(500L, MoneyCurrencyHelper.parseToMinorUnits("¥500.99", "JPY"))
        assertNull(MoneyCurrencyHelper.parseToMinorUnits("abc", "BDT"))
        assertNull(MoneyCurrencyHelper.parseToMinorUnits("", "USD"))
        assertEquals("৳1,250.50", MoneyCurrencyHelper.formatMinor(125050L, "BDT"))
        assertEquals("$••• USD", MoneyCurrencyHelper.formatMinor(20000L, "USD", masked = true, showCode = true))
    }

    @Test
    fun ledgerSeparatesCurrenciesNeverBlendingBdtAndUsd() {
        val state = MoneyPillarState(
            primaryCurrencyCode = "BDT",
            accounts = listOf(
                MoneyAccount(id = "a_bdt", name = "BDT Bank", scope = MoneyFinanceScope.PERSONAL, kind = MoneyAccountKind.BANK, currencyCode = "BDT", openingBalanceMinor = 1_000_000L),
                MoneyAccount(id = "a_usd", name = "USD Payoneer", scope = MoneyFinanceScope.BUSINESS, kind = MoneyAccountKind.BANK, currencyCode = "USD", openingBalanceMinor = 20_000L)
            ),
            transactions = listOf(
                MoneyTransaction(id = "t1", dateStr = "2026-12-05", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 10_000L, currencyCode = "USD", accountId = "a_usd"),
                MoneyTransaction(id = "t2", dateStr = "2026-12-06", scope = MoneyFinanceScope.PERSONAL, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 300_000L, currencyCode = "BDT", accountId = "a_bdt")
            )
        )
        val summaries = MoneyPillarEngine.computeLedgerSummariesByCurrency(state, monthPrefix = "2026-12")
        assertEquals(2, summaries.size)
        val bdt = summaries.first { it.currencyCode == "BDT" }
        val usd = summaries.first { it.currencyCode == "USD" }
        assertEquals(700_000L, bdt.liquidCashMinor)
        assertEquals(300_000L, bdt.paidExpenseMinor)
        assertEquals(0L, bdt.receivedIncomeMinor)
        assertEquals(30_000L, usd.liquidCashMinor)
        assertEquals(10_000L, usd.receivedIncomeMinor)
    }

    @Test
    fun ledgerDistinguishesReceivedVsExpectedPaidVsCommittedAndExcludesOwnerTransfersFromProfit() {
        val bizAcct = MoneyAccount(id = "biz", name = "Biz", scope = MoneyFinanceScope.BUSINESS, kind = MoneyAccountKind.BANK, currencyCode = "BDT", openingBalanceMinor = 0L)
        val state = MoneyPillarState(
            primaryCurrencyCode = "BDT",
            accounts = listOf(bizAcct),
            transactions = listOf(
                MoneyTransaction(id = "t_contrib", dateStr = "2026-12-01", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.OWNER_CONTRIBUTION, status = MoneyTxStatus.PAID, amountMinor = 500_000L, currencyCode = "BDT", toAccountId = "biz"),
                MoneyTransaction(id = "t_inc_rec", dateStr = "2026-12-02", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 1_000_000L, currencyCode = "BDT", accountId = "biz"),
                MoneyTransaction(id = "t_inc_exp", dateStr = "2026-12-03", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.INVOICED, amountMinor = 800_000L, currencyCode = "BDT", accountId = "biz"),
                MoneyTransaction(id = "t_exp_paid", dateStr = "2026-12-04", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 200_000L, currencyCode = "BDT", accountId = "biz"),
                MoneyTransaction(id = "t_exp_com", dateStr = "2026-12-05", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.COMMITTED, amountMinor = 150_000L, currencyCode = "BDT", accountId = "biz"),
                MoneyTransaction(id = "t_draw", dateStr = "2026-12-06", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.OWNER_DRAW, status = MoneyTxStatus.PAID, amountMinor = 100_000L, currencyCode = "BDT", accountId = "biz")
            )
        )
        val biz = MoneyPillarEngine.computeLedgerSummariesByCurrency(state, MoneyFinanceScope.BUSINESS, "2026-12").first()
        assertEquals(1_000_000L, biz.receivedIncomeMinor)
        assertEquals(800_000L, biz.expectedIncomeMinor)
        assertEquals(200_000L, biz.paidExpenseMinor)
        assertEquals(150_000L, biz.committedExpenseMinor)
        assertEquals(500_000L, biz.ownerContributionMinor)
        assertEquals(100_000L, biz.ownerDrawMinor)
        // Profit = received income - paid expense (excludes owner contribution and draw)
        assertEquals(800_000L, biz.realizedNetProfitMinor)
        // Liquid cash = 500k + 1000k - 200k - 100k = 1,200k
        assertEquals(1_200_000L, biz.liquidCashMinor)
    }

    @Test
    fun netWorthSubtractsLiabilitiesAndCreditCards() {
        val state = MoneyPillarState(
            primaryCurrencyCode = "BDT",
            accounts = listOf(
                MoneyAccount(id = "bank", name = "Checking", kind = MoneyAccountKind.BANK, currencyCode = "BDT", openingBalanceMinor = 500_000L),
                MoneyAccount(id = "asset", name = "Savings", kind = MoneyAccountKind.ASSET, currencyCode = "BDT", openingBalanceMinor = 300_000L),
                MoneyAccount(id = "debt", name = "Card", kind = MoneyAccountKind.CARD, currencyCode = "BDT", openingBalanceMinor = 200_000L)
            )
        )
        val summary = MoneyPillarEngine.computeLedgerSummariesByCurrency(state).first()
        assertEquals(500_000L, summary.liquidCashMinor)
        assertEquals(800_000L, summary.assetsTotalMinor)
        assertEquals(200_000L, summary.liabilitiesTotalMinor)
        assertEquals(600_000L, summary.netWorthMinor)
    }

    @Test
    fun optionalFxDisplayConversionUsesLatestDatedUserRateOnly() {
        val rates = listOf(
            MoneyFxReferenceRate(id = "r1", fromCurrency = "USD", toCurrency = "BDT", rate = 110.0, asOfDate = "2026-01-01"),
            MoneyFxReferenceRate(id = "r2", fromCurrency = "USD", toCurrency = "BDT", rate = 120.0, asOfDate = "2026-12-01")
        )
        val converted = MoneyPillarEngine.convertDisplayOnlyWithUserRate(10_000L, "USD", "BDT", rates)
        assertNotNull(converted)
        assertEquals(1_200_000L, converted?.first)
        assertEquals("r2", converted?.second?.id)
        assertNull(MoneyPillarEngine.convertDisplayOnlyWithUserRate(10_000L, "EUR", "BDT", rates))
    }

    @Test
    fun budgetStatusesDetectOverBudgetPerScopeAndCurrency() {
        val state = MoneyPillarState(
            primaryCurrencyCode = "BDT",
            budgetCaps = listOf(MoneyBudgetCap(id = "c1", scope = MoneyFinanceScope.PERSONAL, category = "Food", currencyCode = "BDT", monthlyCapMinor = 100_000L)),
            transactions = listOf(
                MoneyTransaction(id = "t1", dateStr = "2026-12-02", scope = MoneyFinanceScope.PERSONAL, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 125_000L, currencyCode = "BDT", category = "food"),
                MoneyTransaction(id = "t2", dateStr = "2026-12-03", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 90_000L, currencyCode = "BDT", category = "food")
            )
        )
        val row = MoneyPillarEngine.computeBudgetStatuses(state, "2026-12").first()
        assertEquals(125_000L, row.actualSpentMinor)
        assertTrue(row.overBudget)
        assertEquals(-25_000L, row.remainingMinor)
    }

    @Test
    fun unitEconomicsHandlesNormalAndZeroDivisorCasesSafely() {
        val zero = MoneyPillarEngine.computeUnitEconomics(MoneyUnitEconomicsInputs())
        assertNull(zero.grossMarginPercent)
        assertNull(zero.breakEvenUnits)
        assertNull(zero.cacMinor)
        assertNull(zero.ltvToCacRatio)

        val valid = MoneyPillarEngine.computeUnitEconomics(
            MoneyUnitEconomicsInputs(
                currencyCode = "BDT",
                priceMinor = 1_000_000L,
                variableCostMinor = 400_000L,
                monthlyFixedCostMinor = 3_000_000L,
                monthlyMarketingSpendMinor = 1_000_000L,
                newCustomersPerMonth = 10,
                avgCustomerLifespanMonths = 4
            )
        )
        assertEquals(600_000L, valid.contributionMarginMinor)
        assertEquals(60.0, valid.grossMarginPercent ?: 0.0, 0.01)
        assertEquals(100_000L, valid.cacMinor)
        assertEquals(2_400_000L, valid.ltvMinor)
        assertEquals(24.0, valid.ltvToCacRatio ?: 0.0, 0.01)
        assertTrue((valid.breakEvenUnits ?: 0.0) > 6.6 && (valid.breakEvenUnits ?: 0.0) < 6.7)
    }

    @Test
    fun forecastComputesConservativeBaseAndStretchScenariosDeterministically() {
        val rows = MoneyPillarEngine.computeForecast(
            MoneyForecastInputs(
                currencyCode = "BDT",
                startingCashMinor = 1_000_000L,
                monthlyIncomeMinor = 1_000_000L,
                monthlyExpenseMinor = 800_000L,
                conservativeIncomeFactor = 0.75,
                stretchIncomeFactor = 1.25,
                horizonMonths = 12
            )
        )
        assertEquals(12, rows.size)
        val m1 = rows.first()
        assertEquals(950_000L, m1.conservativeCashMinor)
        assertEquals(1_200_000L, m1.baseCashMinor)
        assertEquals(1_450_000L, m1.stretchCashMinor)
    }

    @Test
    fun opportunityScorerTreatsRatingsAndTextNotesAsHypothesisOnly() {
        val lowDemand = MoneyPillarEngine.scoreOpportunity(
            MoneyOpportunityScorecard(problemClarity = 5, demandEvidence = 1, skillFit = 5, timeFeasibility = 5, capitalRiskSafety = 5, marginPotential = 5)
        )
        assertEquals("Hypothesis (Low Demand Rating)", lowDemand.tierLabel)

        val selfRatedOnly = MoneyPillarEngine.scoreOpportunity(
            MoneyOpportunityScorecard(
                problemClarity = 5,
                demandEvidence = 5,
                skillFit = 5,
                timeFeasibility = 5,
                capitalRiskSafety = 5,
                marginPotential = 5,
                evidenceNote = ""
            )
        )
        assertEquals(100, selfRatedOnly.totalScore)
        assertEquals("Hypothesis (Self-Rated)", selfRatedOnly.tierLabel)

        val longNoteStillHypothesis = MoneyPillarEngine.scoreOpportunity(
            MoneyOpportunityScorecard(
                problemClarity = 4,
                demandEvidence = 5,
                skillFit = 4,
                timeFeasibility = 4,
                capitalRiskSafety = 5,
                marginPotential = 4,
                evidenceNote = "3 paid discovery calls and 2 repeat retainers confirmed with detailed context and enthusiastic quotes."
            )
        )
        assertEquals("Hypothesis (Self-Rated)", longNoteStillHypothesis.tierLabel)
        assertTrue(longNoteStillHypothesis.totalScore >= 78)
    }

    @Test
    fun ventureWipLimitBlocksThirdActiveVentureUntilOverriddenOrPaused() {
        val state = MoneyPillarState(
            maxActiveVentures = 2,
            ventures = listOf(
                MoneyVenture(id = "v1", name = "Edit Service", status = MoneyVentureStatus.ACTIVE),
                MoneyVenture(id = "v2", name = "AI Ops", status = MoneyVentureStatus.ACTIVE),
                MoneyVenture(id = "v3", name = "SaaS Idea", status = MoneyVentureStatus.EVALUATING)
            )
        )
        val blocked = MoneyPillarEngine.attemptSetVentureStatus(state, "v3", MoneyVentureStatus.ACTIVE)
        assertTrue(blocked is MoneyWipTransitionResult.BlockedByWipLimit)

        val allowed = MoneyPillarEngine.attemptSetVentureStatus(
            state = state,
            ventureId = "v3",
            targetStatus = MoneyVentureStatus.ACTIVE,
            overrideWipWithReason = "Temporary 2-week paid validation sprint"
        )
        assertTrue(allowed is MoneyWipTransitionResult.Allowed)
        val next = (allowed as MoneyWipTransitionResult.Allowed).updatedState
        assertEquals(3, next.ventures.count { it.status == MoneyVentureStatus.ACTIVE })
    }

    @Test
    fun deletingDeliveryAndVenturePreservesHistoricalLedgerTransactions() {
        val state = MoneyPillarState(
            ventures = listOf(MoneyVenture(id = "v1", name = "Editing", modelKind = MoneyVentureModelKind.FREELANCING_SERVICES)),
            deliveries = listOf(MoneyClientDelivery(id = "d1", ventureId = "v1", clientName = "Ada", projectTitle = "Reel Pack")),
            transactions = listOf(
                MoneyTransaction(id = "tx1", dateStr = "2026-12-10", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 500_000L, currencyCode = "BDT", ventureId = "v1", deliveryId = "d1")
            )
        )
        val afterDelDelivery = MoneyPillarEngine.deleteDeliveryPreservingLedger(state, "d1", nowMs = 100L)
        assertTrue(afterDelDelivery.deliveries.isEmpty())
        assertEquals(1, afterDelDelivery.transactions.size)
        assertNull(afterDelDelivery.transactions.first().deliveryId)
        assertEquals("v1", afterDelDelivery.transactions.first().ventureId)

        val afterDelVenture = MoneyPillarEngine.deleteVenturePreservingLedger(afterDelDelivery, "v1", nowMs = 200L)
        assertTrue(afterDelVenture.ventures.isEmpty())
        assertEquals(1, afterDelVenture.transactions.size)
        assertNull(afterDelVenture.transactions.first().ventureId)
        assertEquals(500_000L, afterDelVenture.transactions.first().amountMinor)
    }

    @Test
    fun exerciseEvaluationAdvancesCompetencyStagesOnlyOnEvidence() {
        val initial = MoneyPillarState()
        val failOutcome = MoneyPillarEngine.evaluateExercise(initial, "ml_awareness_01", selectedOptionIndex = 0, todayStr = "2026-12-10")
        assertNotNull(failOutcome)
        assertFalse(failOutcome!!.attempt.passed)
        assertEquals(MoneyCompetencyStage.CONSUMED.level, failOutcome.updatedState.competencyStages["cmp_money_awareness"])

        val passOutcome = MoneyPillarEngine.evaluateExercise(failOutcome.updatedState, "ml_awareness_01", selectedOptionIndex = 1, todayStr = "2026-12-10")
        assertNotNull(passOutcome)
        assertTrue(passOutcome!!.attempt.passed)
        assertEquals(MoneyCompetencyStage.UNDERSTOOD.level, passOutcome.updatedState.competencyStages["cmp_money_awareness"])

        val calcPass = MoneyPillarEngine.evaluateExercise(passOutcome.updatedState, "ml_biz_01", numericRaw = "5", todayStr = "2026-12-10")
        assertTrue(calcPass!!.attempt.passed)

        val reflFail = MoneyPillarEngine.evaluateExercise(calcPass.updatedState, "ml_awareness_03", reflectionText = "too short", todayStr = "2026-12-10")
        assertFalse(reflFail!!.attempt.passed)
        val reflPass = MoneyPillarEngine.evaluateExercise(reflFail.updatedState, "ml_awareness_03", reflectionText = "Wait 72 hours whenever FOMO hits before buying tools.", todayStr = "2026-12-10")
        assertTrue(reflPass!!.attempt.passed)
        assertEquals(MoneyCompetencyStage.PRACTISED.level, reflPass.updatedState.competencyStages["cmp_money_awareness"])
    }

    @Test
    fun editing90DayProgrammeSupportsM0ToM8AndZeroClientHonestRetro() {
        val prog = MoneyPillarCurriculumCatalog.programmeById("prog_editing_90d")
        assertNotNull(prog)
        assertEquals(9, prog!!.milestones.size)

        var state = MoneyPillarState()
        state = MoneyPillarEngine.toggleProgrammeMilestone(state, "prog_editing_90d", "m0", "Baseline logged", "2026-12-01")
        state = MoneyPillarEngine.toggleProgrammeMilestone(state, "prog_editing_90d", "m8", "Honest retro", "2026-12-20")
        state = MoneyPillarEngine.saveProgrammeRetro(
            state = state,
            programmeId = "prog_editing_90d",
            clientsWon = 0,
            revenueMinor = 0L,
            currencyCode = "BDT",
            lessonsLearned = "Built 4 strong samples; outreach targeting was too broad.",
            nextDecision = "Tighten niche and run 20 more relevant pitches.",
            todayStr = "2026-12-20"
        )
        val saved = state.programmeProgress["prog_editing_90d"]!!
        assertTrue(saved.retroCompleted)
        assertEquals(0, saved.retroClientsWon)
        assertEquals(MoneyCompetencyStage.APPLIED.level, state.competencyStages["cmp_distribution_habits"])
    }

    @Test
    fun crossSystemBridgesLinkTimeBlocksRoadmapGoalsRecallAndLifeAtlas() {
        val appState = AppState(
            lifeAtlasItems = listOf(
                LifeAtlasItem(id = "la_m1", title = "Emergency Fund", realm = LifeRealm.MONEY_ASSETS.id, unit = "months", targetValue = 6.0)
            )
        )
        val atlasSnapshots = MoneyPillarEngine.bridgeLifeAtlasMoneySnapshots(appState, "2026-12-10")
        assertEquals(1, atlasSnapshots.size)
        assertEquals("Emergency Fund", atlasSnapshots.first().title)

        val (withBlock, block) = MoneyPillarEngine.scheduleMoneyTimeBlock(appState, "M1 Editing Practice", 60, "prog_editing_90d:m1", "2026-12-10")
        assertEquals(1, withBlock.timeBlocks.orEmpty().size)
        assertEquals("money_pillar", block.linkedEntityType)

        val (withGoal, goal) = MoneyPillarEngine.createLinkedRoadmapGoal(withBlock, "Build 3-month runway", "Cash resilience", "2027-06-01")
        assertEquals(1, withGoal.roadmapGoals.size)
        assertEquals("money", goal.domainId)

        val (withRecall, recallItem) = MoneyPillarEngine.saveMoneyConceptToRecall(withGoal, "ml_lit_01", "2026-12-10")
        assertNotNull(recallItem)
        assertEquals(1, withRecall.learnedItems.orEmpty().size)
        val (_, dupRecall) = MoneyPillarEngine.saveMoneyConceptToRecall(withRecall, "ml_lit_01", "2026-12-10")
        assertNull(dupRecall)
    }

    @Test
    fun entityRelationRepairClearsDanglingLinksButPreservesMoneyTransactions() {
        val broken = AppState(
            moneyPillar = MoneyPillarState(
                ventures = listOf(MoneyVenture(id = "v1", name = "Studio", linkedGoalId = "gone_goal", linkedSkillId = "gone_skill")),
                leads = listOf(MoneyLead(id = "l1", ventureId = "v1", name = "Sam", linkedContactId = "gone_contact")),
                transactions = listOf(MoneyTransaction(id = "t1", amountMinor = 250_000L, currencyCode = "BDT", accountId = "gone_acct", ventureId = "v1"))
            )
        )
        val repaired = EntityRelationEngine.repairReferentialIntegrity(broken)
        val mp = repaired.moneyPillar!!
        assertNull(mp.ventures.first().linkedGoalId)
        assertNull(mp.ventures.first().linkedSkillId)
        assertNull(mp.leads.first().linkedContactId)
        assertEquals(1, mp.transactions.size)
        assertNull(mp.transactions.first().accountId)
        assertEquals("v1", mp.transactions.first().ventureId)
    }

    @Test
    fun appStateJsonRoundTripPreservesMoneyPillarAndSupportsMissingFieldDefaults() {
        val legacyJson = "{}"
        val decodedLegacy = json.decodeFromString<AppState>(legacyJson)
        assertNull(decodedLegacy.moneyPillar)

        val populated = AppState(
            moneyPillar = MoneyPillarState(
                primaryCurrencyCode = "USD",
                privacyMasked = true,
                ventures = listOf(MoneyVenture(id = "v1", name = "AI Agency", modelKind = MoneyVentureModelKind.AI_AUTOMATION_AGENCY))
            )
        )
        val encoded = json.encodeToString(populated)
        val decoded = json.decodeFromString<AppState>(encoded)
        assertEquals("USD", decoded.moneyPillar?.primaryCurrencyCode)
        assertEquals(true, decoded.moneyPillar?.privacyMasked)
        assertEquals(MoneyVentureModelKind.AI_AUTOMATION_AGENCY, decoded.moneyPillar?.ventures?.first()?.modelKind)
    }

    @Test
    fun runwayHelperHandlesZeroBurnSafely() {
        assertNull(MoneyPillarEngine.computeRunwayMonths(500_000L, 0L))
        assertEquals(4.0, MoneyPillarEngine.computeRunwayMonths(1_200_000L, 300_000L) ?: 0.0, 0.001)
    }

    @Test
    fun resilienceMetricsAndWorkflowConversionsPreserveFinancialIntegrity() {
        val targetMinor = MoneyPillarEngine.computeEmergencyFundTargetMinor(
            MoneySelfAssessment(monthlyEssentialExpenseMinor = 250_000L, emergencyRunwayTargetMonths = 6)
        )
        assertEquals(1_500_000L, targetMinor)

        assertNull(MoneyPillarEngine.computeActualSavingsRatePercent(null))
        val rate = MoneyPillarEngine.computeActualSavingsRatePercent(
            MoneyCurrencyLedgerSummary(
                currencyCode = "BDT",
                scopeFilter = MoneyFinanceScope.PERSONAL,
                receivedIncomeMinor = 1_000_000L,
                expectedIncomeMinor = 0L,
                paidExpenseMinor = 700_000L,
                committedExpenseMinor = 0L,
                ownerDrawMinor = 0L,
                ownerContributionMinor = 0L,
                realizedNetProfitMinor = 300_000L,
                liquidCashMinor = 300_000L,
                assetsTotalMinor = 300_000L,
                liabilitiesTotalMinor = 0L,
                netWorthMinor = 300_000L
            )
        )
        assertEquals(30.0, rate ?: 0.0, 0.01)

        val hrs = MoneyPillarEngine.computeActiveWeeklyVentureHours(
            MoneyPillarState(
                ventures = listOf(
                    MoneyVenture(id = "v1", name = "A", status = MoneyVentureStatus.ACTIVE, weeklyHoursBudget = 12),
                    MoneyVenture(id = "v2", name = "B", status = MoneyVentureStatus.EVALUATING, weeklyHoursBudget = 20),
                    MoneyVenture(id = "v3", name = "C", status = MoneyVentureStatus.ACTIVE, weeklyHoursBudget = 8)
                )
            )
        )
        assertEquals(20, hrs)

        val withCommitment = MoneyPillarState(
            accounts = listOf(MoneyAccount(id = "acc1", name = "Main", currencyCode = "BDT", openingBalanceMinor = 500_000L)),
            commitments = listOf(MoneyCommitment(id = "cm1", title = "Rent", amountMinor = 150_000L, currencyCode = "BDT", cadenceDays = 30, nextDueDateStr = "2026-12-10")),
            leads = listOf(MoneyLead(id = "ld1", ventureId = "v1", name = "Nadia Studio", estimatedValueMinor = 250_000L, currencyCode = "BDT")),
            ventures = listOf(MoneyVenture(id = "v1", name = "Editing"))
        )
        val afterCommitment = MoneyPillarEngine.logCommitmentAsTransaction(withCommitment, "cm1", "acc1", "2026-12-10", 1000L)
        assertEquals(1, afterCommitment.transactions.size)
        assertEquals("2027-01-09", afterCommitment.commitments.first().nextDueDateStr)

        val (afterLead, delivery) = MoneyPillarEngine.convertWonLeadToDelivery(afterCommitment, "ld1", "4 Shorts Pack", "2026-12-10", 2000L)
        assertNotNull(delivery)
        assertEquals(MoneyLeadStage.WON, afterLead.leads.first().stage)
        assertEquals(MoneyDeliveryStatus.SCOPED, delivery!!.status)

        val (afterFee, tx) = MoneyPillarEngine.logDeliveryFeeToLedger(afterLead, delivery.id, MoneyTxStatus.RECEIVED, "acc1", "2026-12-11", 3000L)
        assertNotNull(tx)
        assertEquals(delivery.id, tx!!.deliveryId)
        assertEquals(250_000L, tx.amountMinor)
        assertEquals(2, afterFee.transactions.size)
    }

    @Test
    fun personalRunwayAndSavingsRateStrictlyExcludeBusinessCashAndTransactions() {
        val appState = AppState(
            moneyPillar = MoneyPillarState(
                primaryCurrencyCode = "BDT",
                selfAssessment = MoneySelfAssessment(monthlyEssentialExpenseMinor = 100_000L, emergencyRunwayTargetMonths = 6),
                accounts = listOf(
                    MoneyAccount(id = "p_bank", name = "Personal", scope = MoneyFinanceScope.PERSONAL, currencyCode = "BDT", openingBalanceMinor = 200_000L),
                    MoneyAccount(id = "b_bank", name = "Business", scope = MoneyFinanceScope.BUSINESS, currencyCode = "BDT", openingBalanceMinor = 1_000_000L)
                ),
                transactions = listOf(
                    MoneyTransaction(id = "p_inc", dateStr = "2026-12-01", scope = MoneyFinanceScope.PERSONAL, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 100_000L, currencyCode = "BDT", accountId = "p_bank"),
                    MoneyTransaction(id = "p_exp", dateStr = "2026-12-02", scope = MoneyFinanceScope.PERSONAL, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 80_000L, currencyCode = "BDT", accountId = "p_bank"),
                    MoneyTransaction(id = "b_inc", dateStr = "2026-12-03", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 900_000L, currencyCode = "BDT", accountId = "b_bank")
                )
            )
        )
        val summary = MoneyPillarEngine.buildOverviewSummary(appState, "2026-12-15")
        assertEquals(220_000L, summary.personalPrimaryCashMinor)
        assertEquals(1_900_000L, summary.businessPrimaryCashMinor)
        // Runway = 220,000 / 100,000 = 2.2m (MUST NOT include 1.9M business cash!)
        assertEquals(2.2, summary.runwayMonthsEstimate ?: 0.0, 0.01)
        // Personal savings rate = (100k - 80k) / 100k = 20% (MUST NOT include 900k business income!)
        assertEquals(20.0, summary.actualSavingsRatePercent ?: 0.0, 0.01)
    }

    @Test
    fun defaultActivePathwayIsNeutralAndPreservesExistingSelection() {
        val fresh = MoneyPillarEngine.sanitizeState(MoneyPillarState())
        assertEquals("", fresh.activePathwayId)

        val emptyOverview = MoneyPillarEngine.buildOverviewSummary(AppState(moneyPillar = fresh), "2026-12-15")
        assertFalse(emptyOverview.hasSelectedProgramme)
        assertEquals("No pathway selected", emptyOverview.activeProgrammeTitle)

        val existing = MoneyPillarEngine.sanitizeState(MoneyPillarState(activePathwayId = "prog_editing_90d"))
        assertEquals("prog_editing_90d", existing.activePathwayId)
    }

    @Test
    fun opportunityValidation1To3_highRatingShortNoteAndLongNoteStayHypothesis() {
        val today = "2026-12-20"
        val highRated = MoneyVenture(
            id = "v_hyp",
            name = "Idea",
            scorecard = MoneyOpportunityScorecard(5, 5, 5, 5, 5, 5, evidenceNote = "")
        )
        val resHigh = MoneyPillarEngine.evaluateOpportunityValidation(highRated, emptyList(), todayStr = today)
        assertEquals(100, resHigh.selfRatedScore)
        assertEquals(MoneyValidationStage.HYPOTHESIS, resHigh.stage)

        val shortNote = highRated.copy(
            scorecard = highRated.scorecard.copy(evidenceNote = "10+ buyers!")
        )
        val resShort = MoneyPillarEngine.evaluateOpportunityValidation(shortNote, emptyList(), todayStr = today)
        assertEquals(MoneyValidationStage.HYPOTHESIS, resShort.stage)
        assertTrue(resShort.summary.hasLegacyUnverifiedNote)

        val longNote = highRated.copy(
            scorecard = highRated.scorecard.copy(
                evidenceNote = "I spoke with many friends and everyone loved the concept and said it will definitely sell millions once we launch next quarter."
            )
        )
        val resLong = MoneyPillarEngine.evaluateOpportunityValidation(longNote, emptyList(), todayStr = today)
        assertEquals(MoneyValidationStage.HYPOTHESIS, resLong.stage)
        assertEquals(longNote.scorecard.evidenceNote, resLong.legacyUnverifiedNote)
    }

    @Test
    fun opportunityValidation4_invalidEvidenceRecordsAreSurfacedAndNeverAdvanceStage() {
        val today = "2026-12-20"
        val v = MoneyVenture(id = "v_inv", name = "Test Opp")
        val invalidRecords = listOf(
            MoneyOpportunityEvidence("e1", "v_inv", MoneyEvidenceType.ACTUAL_SALE, "2026-02-31", "Direct", 1, MoneyEvidenceOutcome.POSITIVE, "Impossible date"),
            MoneyOpportunityEvidence("e2", "v_inv", MoneyEvidenceType.PAID_PILOT, "2026-12-25", "DM", 1, MoneyEvidenceOutcome.POSITIVE, "Future date"),
            MoneyOpportunityEvidence("e3", "v_inv", MoneyEvidenceType.CUSTOMER_INTERVIEW, "2026-12-10", "   ", 1, MoneyEvidenceOutcome.POSITIVE, "Blank channel"),
            MoneyOpportunityEvidence("e4", "v_inv", MoneyEvidenceType.PRE_ORDER, "2026-12-10", "Web", 0, MoneyEvidenceOutcome.POSITIVE, "Zero count"),
            MoneyOpportunityEvidence("e5", "v_inv", MoneyEvidenceType.LETTER_OF_INTENT, "2026-12-10", "Email", 1, MoneyEvidenceOutcome.POSITIVE, "Bad url", supportingLink = "javascript:alert(1)"),
            MoneyOpportunityEvidence("e6", "v_inv", MoneyEvidenceType.DIRECT_FEEDBACK, "2026-12-10", "Call", 1, MoneyEvidenceOutcome.POSITIVE, "   ")
        )
        val res = MoneyPillarEngine.evaluateOpportunityValidation(v, invalidRecords, todayStr = today)
        assertEquals(MoneyValidationStage.HYPOTHESIS, res.stage)
        assertEquals(0, res.summary.validRecords)
        assertEquals(6, res.summary.invalidRecords)
        assertEquals(6, res.invalidEvidenceIssues.size)
    }

    @Test
    fun opportunityValidation5_allEvidenceTypesClassifyAndRederiveStrength() {
        val expectedStrength = mapOf(
            MoneyEvidenceType.LEGACY_NOTE to MoneyEvidenceStrength.UNVERIFIED,
            MoneyEvidenceType.DESK_RESEARCH to MoneyEvidenceStrength.UNVERIFIED,
            MoneyEvidenceType.SOCIAL_ENGAGEMENT to MoneyEvidenceStrength.WEAK,
            MoneyEvidenceType.VERBAL_INTEREST to MoneyEvidenceStrength.WEAK,
            MoneyEvidenceType.CUSTOMER_INTERVIEW to MoneyEvidenceStrength.MODERATE,
            MoneyEvidenceType.DIRECT_FEEDBACK to MoneyEvidenceStrength.MODERATE,
            MoneyEvidenceType.QUALIFIED_LEAD to MoneyEvidenceStrength.MODERATE,
            MoneyEvidenceType.WAITLIST_SIGNUP to MoneyEvidenceStrength.MODERATE,
            MoneyEvidenceType.LETTER_OF_INTENT to MoneyEvidenceStrength.STRONG,
            MoneyEvidenceType.EXISTING_COMMITMENT to MoneyEvidenceStrength.STRONG,
            MoneyEvidenceType.PRE_ORDER to MoneyEvidenceStrength.STRONG,
            MoneyEvidenceType.PAID_PILOT to MoneyEvidenceStrength.STRONG,
            MoneyEvidenceType.ACTUAL_SALE to MoneyEvidenceStrength.OPERATIONAL,
            MoneyEvidenceType.REPEAT_PURCHASE to MoneyEvidenceStrength.OPERATIONAL,
            MoneyEvidenceType.RETENTION_USAGE to MoneyEvidenceStrength.OPERATIONAL
        )
        assertEquals(MoneyEvidenceType.entries.size, expectedStrength.size)
        for ((type, strength) in expectedStrength) {
            val forged = MoneyOpportunityEvidence(
                id = "t_${type.id}",
                opportunityId = "v1",
                type = type,
                observedDateStr = "2026-12-10",
                sourceChannel = "Channel",
                observationCount = 1,
                outcome = MoneyEvidenceOutcome.POSITIVE,
                note = "Test note",
                strength = MoneyEvidenceStrength.OPERATIONAL
            )
            val clean = MoneyPillarEngine.sanitizeOpportunityEvidence(forged)
            assertEquals(strength, clean.strength)
        }
    }

    @Test
    fun opportunityValidation6And8_persistenceRoundTripAndLegacyJsonMigration() {
        val legacyVentureJson = """
            {
              "ventures": [{
                "id": "v_old",
                "name": "Legacy Venture",
                "scorecard": {
                  "problemClarity": 5,
                  "demandEvidence": 5,
                  "skillFit": 4,
                  "timeFeasibility": 4,
                  "capitalRiskSafety": 5,
                  "marginPotential": 4,
                  "evidenceNote": "Old free-text claim exceeding ten characters"
                }
              }]
            }
        """.trimIndent()
        val decodedLegacy = json.decodeFromString<MoneyPillarState>(legacyVentureJson)
        val legacySanitized = MoneyPillarEngine.sanitizeState(decodedLegacy)
        assertEquals("v_old", legacySanitized.ventures.first().id)
        assertTrue(legacySanitized.opportunityEvidence.isEmpty())
        val legacyEval = MoneyPillarEngine.evaluateOpportunityValidation(
            legacySanitized.ventures.first(),
            legacySanitized.opportunityEvidence,
            todayStr = "2026-12-20"
        )
        assertEquals(MoneyValidationStage.HYPOTHESIS, legacyEval.stage)
        assertEquals("Old free-text claim exceeding ten characters", legacyEval.legacyUnverifiedNote)

        val ev = MoneyOpportunityEvidence(
            id = "mev_1",
            opportunityId = "v_old",
            type = MoneyEvidenceType.CUSTOMER_INTERVIEW,
            observedDateStr = "2026-12-18",
            sourceChannel = "DM outreach",
            observationCount = 3,
            outcome = MoneyEvidenceOutcome.MIXED,
            note = "3 calls completed; 2 cited turnaround bottleneck.",
            strength = MoneyEvidenceStrength.OPERATIONAL, // forged
            isExperiment = true,
            experimentTitle = "Sample edit test",
            experimentCriteria = "2 paid pilots in 7 days"
        )
        val withEv = MoneyPillarEngine.addOpportunityEvidence(legacySanitized, ev, nowMs = 5000L)
        val encoded = json.encodeToString(withEv)
        val decoded = MoneyPillarEngine.sanitizeState(json.decodeFromString<MoneyPillarState>(encoded))
        val saved = decoded.opportunityEvidence.first()
        assertEquals("2026-12-18", saved.observedDateStr)
        assertEquals(3, saved.observationCount)
        assertEquals(MoneyEvidenceOutcome.MIXED, saved.outcome)
        assertEquals(MoneyEvidenceStrength.MODERATE, saved.strength) // re-derived
        assertTrue(saved.isExperiment)
        assertEquals("Sample edit test", saved.experimentTitle)
    }

    @Test
    fun opportunityValidation7_settledSalesSeparatedFromHypotheticalMultiCurrencyRevenue() {
        val today = "2026-12-20"
        val v = MoneyVenture(id = "v_rev", name = "Studio")
        val txs = listOf(
            MoneyTransaction(id = "t_bdt_ok", dateStr = "2026-12-10", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 100_000L, currencyCode = "BDT", ventureId = "v_rev"),
            MoneyTransaction(id = "t_usd_exp", dateStr = "2026-12-12", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.EXPECTED, amountMinor = 50_000L, currencyCode = "USD", ventureId = "v_rev"),
            MoneyTransaction(id = "t_usd_inv", dateStr = "2026-12-13", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.INVOICED, amountMinor = 25_000L, currencyCode = "USD", ventureId = "v_rev"),
            MoneyTransaction(id = "t_cancelled", dateStr = "2026-12-14", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.CANCELLED, amountMinor = 999_000L, currencyCode = "BDT", ventureId = "v_rev"),
            MoneyTransaction(id = "t_personal", dateStr = "2026-12-15", scope = MoneyFinanceScope.PERSONAL, direction = MoneyTxDirection.INCOME, status = MoneyTxStatus.RECEIVED, amountMinor = 500_000L, currencyCode = "BDT", ventureId = "v_rev")
        )
        val leads = listOf(
            MoneyLead(id = "l1", ventureId = "v_rev", name = "Lead", stage = MoneyLeadStage.PROPOSAL_SENT, estimatedValueMinor = 200_000L, currencyCode = "BDT")
        )
        val onlyHyp = MoneyPillarEngine.evaluateOpportunityValidation(v, emptyList(), txs.filter { it.id != "t_bdt_ok" }, leads, todayStr = today)
        assertEquals(MoneyValidationStage.HYPOTHESIS, onlyHyp.stage)
        assertTrue(onlyHyp.actualRevenueByCurrency.isEmpty())
        assertEquals(200_000L, onlyHyp.hypotheticalRevenueByCurrency.first { it.currencyCode == "BDT" }.amountMinor)
        assertEquals(75_000L, onlyHyp.hypotheticalRevenueByCurrency.first { it.currencyCode == "USD" }.amountMinor)

        val withSettled = MoneyPillarEngine.evaluateOpportunityValidation(v, emptyList(), txs, leads, todayStr = today)
        assertEquals(MoneyValidationStage.OPERATIONALLY_DEMONSTRATED, withSettled.stage)
        assertEquals(100_000L, withSettled.actualRevenueByCurrency.first { it.currencyCode == "BDT" }.amountMinor)
        assertEquals(1, withSettled.summary.settledLinkedSalesCount)
    }

    @Test
    fun opportunityValidation9And10_stageProgressionEditDeleteAndNoPmfClaim() {
        val today = "2026-12-20"
        val v = MoneyVenture(id = "v_prog", name = "Editing Offer")
        var st = MoneyPillarState(
            ventures = listOf(v),
            transactions = listOf(
                MoneyTransaction(id = "tx_keep", dateStr = "2026-12-10", scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.EXPENSE, status = MoneyTxStatus.PAID, amountMinor = 10_000L, currencyCode = "BDT", ventureId = "v_prog")
            )
        )

        // Social likes -> RESEARCHING only
        val likes = MoneyOpportunityEvidence("e_likes", "v_prog", MoneyEvidenceType.SOCIAL_ENGAGEMENT, "2026-12-10", "Shorts", 500, MoneyEvidenceOutcome.POSITIVE, "500 likes on clip")
        st = MoneyPillarEngine.addOpportunityEvidence(st, likes, 1000L)
        assertEquals(MoneyValidationStage.RESEARCHING, MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today).stage)

        // Waitlist signup -> EVIDENCE_COLLECTED only (not purchase/limited test)
        val wait = MoneyOpportunityEvidence("e_wait", "v_prog", MoneyEvidenceType.WAITLIST_SIGNUP, "2026-12-11", "Landing Page", 1, MoneyEvidenceOutcome.POSITIVE, "1 email opt-in")
        st = MoneyPillarEngine.addOpportunityEvidence(st, wait, 1100L)
        assertEquals(MoneyValidationStage.EVIDENCE_COLLECTED, MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today).stage)

        // 1 positive pilot with count=1 -> TESTING first? Wait: wait+pilot gives 2 total positive obs -> VALIDATED_FOR_LIMITED_TEST!
        // Single strong record alone without moderate observation stays TESTING.
        val pilot = MoneyOpportunityEvidence("e_pilot", "v_prog", MoneyEvidenceType.PAID_PILOT, "2026-12-12", "DM", 1, MoneyEvidenceOutcome.POSITIVE, "1 paid trial", isExperiment = true, experimentTitle = "Trial offer")
        assertEquals(MoneyValidationStage.TESTING, MoneyPillarEngine.evaluateOpportunityValidation(v, listOf(pilot), todayStr = today).stage)

        st = MoneyPillarEngine.addOpportunityEvidence(st, pilot, 1200L)
        val limitedRes = MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today)
        assertEquals(MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST, limitedRes.stage)
        assertFalse(limitedRes.stage.label.lowercase().contains("product-market fit"))

        // Actual sale -> OPERATIONALLY_DEMONSTRATED
        val sale = MoneyOpportunityEvidence("e_sale", "v_prog", MoneyEvidenceType.ACTUAL_SALE, "2026-12-15", "Invoice", 1, MoneyEvidenceOutcome.POSITIVE, "Settled retainer")
        st = MoneyPillarEngine.addOpportunityEvidence(st, sale, 1300L)
        assertEquals(MoneyValidationStage.OPERATIONALLY_DEMONSTRATED, MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today).stage)

        // Deleting sale reverts downward safely to VALIDATED_FOR_LIMITED_TEST
        st = MoneyPillarEngine.deleteOpportunityEvidence(st, "e_sale", 1400L)
        assertEquals(MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST, MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today).stage)

        // Editing pilot to invalid date excludes it and drops stage back to EVIDENCE_COLLECTED
        st = MoneyPillarEngine.updateOpportunityEvidence(st, pilot.copy(observedDateStr = "bad-date"), 1500L)
        val afterInvalidEdit = MoneyPillarEngine.evaluateOpportunityValidation(v, st.opportunityEvidence, todayStr = today)
        assertEquals(MoneyValidationStage.EVIDENCE_COLLECTED, afterInvalidEdit.stage)
        assertEquals(1, afterInvalidEdit.summary.invalidRecords)

        // Deleting venture clears draft evidence while preserving ledger transaction
        val afterDelVenture = MoneyPillarEngine.deleteVenturePreservingLedger(st, "v_prog", 1600L)
        assertTrue(afterDelVenture.opportunityEvidence.isEmpty())
        assertEquals(1, afterDelVenture.transactions.size)
        assertNull(afterDelVenture.transactions.first().ventureId)
    }
}
