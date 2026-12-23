package com.selfcarehero.nativeapp.domain

import java.net.URI
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Pure Kotlin Money & Venture Pillar business logic engine.
 * - Strictly integer minor-unit accounting per currency (zero silent FX blending).
 * - Explicit separation of Personal vs Business, Received vs Expected, Paid vs Committed, Cash vs Net Worth.
 * - Venture WIP portfolio guardrail to prevent premature overextension.
 * - Safe unit economics & realistic scenario forecasting (no NaN/Infinity, no guaranteed return claims).
 * - Cross-system bridges into existing LifeAtlas, TimeBlocks, Goals, Tasks, and Recall (SM-2).
 * - Delete cascades that NEVER erase historical MoneyTransaction ledger records.
 */

data class MoneyCurrencyLedgerSummary(
    val currencyCode: String,
    val scopeFilter: MoneyFinanceScope?,
    val receivedIncomeMinor: Long,
    val expectedIncomeMinor: Long,
    val paidExpenseMinor: Long,
    val committedExpenseMinor: Long,
    val ownerDrawMinor: Long,
    val ownerContributionMinor: Long,
    val realizedNetProfitMinor: Long, // receivedIncome - paidExpense (excludes owner transfers)
    val liquidCashMinor: Long,
    val assetsTotalMinor: Long,
    val liabilitiesTotalMinor: Long,
    val netWorthMinor: Long
)

data class MoneyBudgetStatusRow(
    val cap: MoneyBudgetCap,
    val actualSpentMinor: Long,
    val remainingMinor: Long,
    val ratio: Float,
    val overBudget: Boolean
)

data class MoneyUnitEconomicsResult(
    val contributionMarginMinor: Long,
    val grossMarginPercent: Double?,
    val breakEvenUnits: Double?,
    val cacMinor: Long?,
    val ltvMinor: Long?,
    val ltvToCacRatio: Double?,
    val monthlyNetMinor: Long,
    val note: String
)

data class MoneyForecastMonthRow(
    val monthIndex: Int,
    val conservativeCashMinor: Long,
    val baseCashMinor: Long,
    val stretchCashMinor: Long
)

data class MoneyOpportunityScoreResult(
    val totalScore: Int,      // 0..100 (self-rated attractiveness ONLY)
    val tierLabel: String,
    val recommendation: String
)

data class MoneyCurrencyAmount(
    val currencyCode: String,
    val amountMinor: Long
)

data class MoneyOpportunityEvidenceIssue(
    val evidenceId: String,
    val reasons: List<String>
)

data class MoneyOpportunityEvidenceSummary(
    val totalRecords: Int,
    val validRecords: Int,
    val invalidRecords: Int,
    val unverifiedOrResearchCount: Int,
    val weakSignalCount: Int,
    val moderateCustomerCount: Int,
    val strongCommitmentCount: Int,
    val operationalRecordCount: Int,
    val positiveCustomerObservations: Int,
    val experimentCount: Int,
    val settledLinkedSalesCount: Int,
    val hasLegacyUnverifiedNote: Boolean
)

data class MoneyOpportunityValidationResult(
    val opportunityId: String,
    val selfRatedScore: Int,
    val selfRatedBand: String,
    val selfRatedDemandRating: Int,
    val stage: MoneyValidationStage,
    val stageCriteriaMet: String,
    val summary: MoneyOpportunityEvidenceSummary,
    val validEvidence: List<MoneyOpportunityEvidence>,
    val invalidEvidenceIssues: List<MoneyOpportunityEvidenceIssue>,
    val legacyUnverifiedNote: String,
    val actualRevenueByCurrency: List<MoneyCurrencyAmount>,
    val hypotheticalRevenueByCurrency: List<MoneyCurrencyAmount>,
    val latestExperiment: MoneyOpportunityEvidence?,
    val latestOutcomeSummary: String,
    val missingEvidence: List<String>,
    val nextValidationAction: String,
    val confidenceLimitations: List<String>,
    val recommendation: String
)

data class MoneyLifeAtlasBridgeSnapshot(
    val itemId: String,
    val title: String,
    val statusText: String,
    val unit: String,
    val currentValue: Double,
    val targetValue: Double?
)

sealed class MoneyWipTransitionResult {
    data class Allowed(val updatedState: MoneyPillarState) : MoneyWipTransitionResult()
    data class BlockedByWipLimit(
        val activeCount: Int,
        val maxAllowed: Int,
        val activeVentureNames: List<String>
    ) : MoneyWipTransitionResult()
}

data class MoneyExerciseOutcome(
    val updatedState: MoneyPillarState,
    val attempt: MoneyExerciseAttempt,
    val competencyAdvanced: Boolean
)

data class MoneyPillarOverviewSummary(
    val primaryCurrency: String,
    val currencySummaries: List<MoneyCurrencyLedgerSummary>,
    val activeVenturesCount: Int,
    val maxActiveVentures: Int,
    val activeWeeklyHoursCommitted: Int,
    val evaluatingOrValidatingCount: Int,
    val openLeadsCount: Int,
    val activeDeliveriesCount: Int,
    val dueCommitmentsCount: Int,
    val lessonsCompletedCount: Int,
    val totalLessonsCount: Int,
    val runwayMonthsEstimate: Double?,
    val emergencyFundTargetMinor: Long,
    val actualSavingsRatePercent: Double?,
    val activeProgrammeTitle: String,
    val activeProgrammeDone: Int,
    val activeProgrammeTotal: Int,
    val lifeAtlasMoneyCount: Int,
    val nextSuggestedAction: String,
    val personalPrimaryCashMinor: Long = 0L,
    val businessPrimaryCashMinor: Long = 0L,
    val businessPrimaryNetMinor: Long = 0L,
    val hasSelectedProgramme: Boolean = false
)

object MoneyPillarEngine {

    val validTabs = setOf("overview", "ledger", "learn", "models", "programs", "ventures", "tools")

    fun sanitizeState(raw: MoneyPillarState?): MoneyPillarState {
        val base = raw ?: MoneyPillarState()
        val normCurrency = MoneyCurrencyHelper.normalizeCode(base.primaryCurrencyCode)
        val normTab = base.activeTab.takeIf { it in validTabs } ?: "overview"
        val normMaxWip = base.maxActiveVentures.coerceIn(1, 5)
        val normPathway = base.activePathwayId.takeIf { it.isNotBlank() && MoneyPillarCurriculumCatalog.programmeById(it) != null }
            ?: ""
        val normTrack = base.selectedTrackId.takeIf { MoneyPillarCurriculumCatalog.trackById(it) != null }
            ?: "trk_awareness"
        val normLesson = base.selectedLessonId.takeIf { MoneyPillarCurriculumCatalog.lessonById(it) != null }
            ?: MoneyPillarCurriculumCatalog.lessonsForTrack(normTrack).firstOrNull()?.id
            ?: "ml_awareness_01"
        val normVenture = base.selectedVentureId?.takeIf { id -> base.ventures.any { it.id == id } }
            ?: base.ventures.firstOrNull()?.id
        val cleanAssessment = base.selfAssessment.copy(
            currencyCode = MoneyCurrencyHelper.normalizeCode(base.selfAssessment.currencyCode),
            awarenessLevel = base.selfAssessment.awarenessLevel.coerceIn(1, 5),
            budgetingConfidence = base.selfAssessment.budgetingConfidence.coerceIn(1, 5),
            earningClarity = base.selfAssessment.earningClarity.coerceIn(1, 5),
            riskAwareness = base.selfAssessment.riskAwareness.coerceIn(1, 5),
            emergencyRunwayTargetMonths = base.selfAssessment.emergencyRunwayTargetMonths.coerceIn(1, 36),
            targetSavingsRatePercent = base.selfAssessment.targetSavingsRatePercent.coerceIn(0, 90)
        )
        val cleanEvidence = base.opportunityEvidence.map { sanitizeOpportunityEvidence(it) }
        return base.copy(
            activeTab = normTab,
            primaryCurrencyCode = normCurrency,
            maxActiveVentures = normMaxWip,
            activePathwayId = normPathway,
            selectedTrackId = normTrack,
            selectedLessonId = normLesson,
            selectedVentureId = normVenture,
            opportunityEvidence = cleanEvidence,
            selfAssessment = cleanAssessment
        )
    }

    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /**
     * Strictly validates a real calendar ISO date string (YYYY-MM-DD).
     * When todayStr is supplied as a valid ISO date, rejects future observed dates.
     */
    fun isValidObservedIsoDate(dateStr: String, todayStr: String? = null): Boolean {
        val trimmed = dateStr.trim()
        if (!isoDateRegex.matches(trimmed)) return false
        val parsed = try {
            LocalDate.parse(trimmed)
        } catch (_: Exception) {
            return false
        }
        // Guard against any calendar normalization anomalies
        if (parsed.toString() != trimmed) return false
        if (!todayStr.isNullOrBlank() && isoDateRegex.matches(todayStr.trim())) {
            val todayParsed = try {
                LocalDate.parse(todayStr.trim())
            } catch (_: Exception) {
                null
            }
            if (todayParsed != null && parsed.isAfter(todayParsed)) {
                return false
            }
        }
        return true
    }

    /**
     * Strictly allows only http:// or https:// absolute URLs with a non-blank host
     * and no whitespace or ASCII control characters.
     */
    fun isSafeHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Always re-derives strength from type so persisted or tampered payloads cannot forge higher strength.
     * Invalid fields are preserved as-is so validation surfaces them transparently instead of silently hiding them.
     */
    fun sanitizeOpportunityEvidence(ev: MoneyOpportunityEvidence): MoneyOpportunityEvidence {
        return ev.copy(
            opportunityId = ev.opportunityId.trim(),
            observedDateStr = ev.observedDateStr.trim(),
            sourceChannel = ev.sourceChannel.trim(),
            note = ev.note.trim(),
            supportingLink = ev.supportingLink.trim(),
            experimentTitle = ev.experimentTitle.trim(),
            experimentCriteria = ev.experimentCriteria.trim(),
            linkedTransactionId = ev.linkedTransactionId?.trim()?.takeIf { it.isNotEmpty() },
            strength = ev.type.strength
        )
    }

    /**
     * Validates a single structured evidence record and returns explicit issue descriptions.
     * Records with any non-empty issue list are preserved for inspection but NEVER advance validation stage.
     */
    fun validateOpportunityEvidenceRecord(
        ev: MoneyOpportunityEvidence,
        todayStr: String? = null
    ): List<String> {
        val reasons = mutableListOf<String>()
        if (ev.opportunityId.trim().isEmpty()) {
            reasons.add("Missing opportunity ID.")
        }
        val dateRaw = ev.observedDateStr.trim()
        if (dateRaw.isEmpty()) {
            reasons.add("Missing observation date (expected YYYY-MM-DD).")
        } else if (!isoDateRegex.matches(dateRaw)) {
            reasons.add("Observation date must be valid ISO format YYYY-MM-DD.")
        } else if (!isValidObservedIsoDate(dateRaw, null)) {
            reasons.add("Observation date is not a real calendar date.")
        } else if (!isValidObservedIsoDate(dateRaw, todayStr)) {
            reasons.add("Observation date cannot be in the future.")
        }
        if (ev.sourceChannel.trim().isEmpty()) {
            reasons.add("Missing source or channel.")
        }
        if (ev.observationCount < 1 || ev.observationCount > 1_000_000) {
            reasons.add("Observation count must be between 1 and 1,000,000.")
        }
        if (ev.note.trim().isEmpty() && ev.experimentTitle.trim().isEmpty()) {
            reasons.add("Provide a concise observation note or experiment title.")
        }
        if (ev.supportingLink.trim().isNotEmpty() && !isSafeHttpUrl(ev.supportingLink)) {
            reasons.add("Supporting link must be a valid http:// or https:// URL.")
        }
        return reasons
    }

    /**
     * Computes settled balance of a single account in its native currency (minor units).
     */
    fun computeAccountBalanceMinor(
        account: MoneyAccount,
        transactions: List<MoneyTransaction>
    ): Long {
        val acctCurr = MoneyCurrencyHelper.normalizeCode(account.currencyCode)
        var bal = account.openingBalanceMinor
        for (tx in transactions) {
            if (MoneyCurrencyHelper.normalizeCode(tx.currencyCode) != acctCurr) continue
            if (tx.status == MoneyTxStatus.CANCELLED || !tx.status.isSettled) continue
            val amt = tx.amountMinor
            when (tx.direction) {
                MoneyTxDirection.INCOME -> if (tx.accountId == account.id) bal = safeAdd(bal, amt)
                MoneyTxDirection.EXPENSE -> if (tx.accountId == account.id) bal = safeAdd(bal, -amt)
                MoneyTxDirection.OWNER_CONTRIBUTION -> {
                    if (tx.toAccountId == account.id) bal = safeAdd(bal, amt)
                    else if (tx.accountId == account.id) bal = safeAdd(bal, -amt)
                }
                MoneyTxDirection.OWNER_DRAW -> {
                    if (tx.accountId == account.id) bal = safeAdd(bal, -amt)
                    else if (tx.toAccountId == account.id) bal = safeAdd(bal, amt)
                }
                MoneyTxDirection.TRANSFER -> {
                    if (tx.accountId == account.id) bal = safeAdd(bal, -amt)
                    if (tx.toAccountId == account.id) bal = safeAdd(bal, amt)
                }
            }
        }
        return bal
    }

    /**
     * Returns strictly currency-separated summaries (never sums BDT + USD together).
     * Owner draws and owner contributions are tracked separately and excluded from operating revenue/profit.
     */
    fun computeLedgerSummariesByCurrency(
        state: MoneyPillarState,
        scopeFilter: MoneyFinanceScope? = null,
        monthPrefix: String? = null // e.g. "2026-12"
    ): List<MoneyCurrencyLedgerSummary> {
        val currencies = linkedSetOf(MoneyCurrencyHelper.normalizeCode(state.primaryCurrencyCode))
        state.accounts.forEach { if (!it.archived) currencies.add(MoneyCurrencyHelper.normalizeCode(it.currencyCode)) }
        state.transactions.forEach { currencies.add(MoneyCurrencyHelper.normalizeCode(it.currencyCode)) }

        return currencies.map { code ->
            val acctForCurr = state.accounts.filter {
                !it.archived &&
                    MoneyCurrencyHelper.normalizeCode(it.currencyCode) == code &&
                    (scopeFilter == null || it.scope == scopeFilter)
            }
            var liquidCash = 0L
            var assetsTotal = 0L
            var liabilitiesTotal = 0L
            acctForCurr.forEach { acct ->
                val bal = computeAccountBalanceMinor(acct, state.transactions)
                when (acct.kind) {
                    MoneyAccountKind.CASH, MoneyAccountKind.BANK, MoneyAccountKind.MOBILE_WALLET -> {
                        liquidCash = safeAdd(liquidCash, bal)
                        assetsTotal = safeAdd(assetsTotal, bal)
                    }
                    MoneyAccountKind.ASSET -> {
                        assetsTotal = safeAdd(assetsTotal, bal)
                    }
                    MoneyAccountKind.CARD, MoneyAccountKind.LIABILITY -> {
                        val owed = if (bal < 0L) -bal else bal
                        liabilitiesTotal = safeAdd(liabilitiesTotal, owed)
                    }
                }
            }

            var receivedIncome = 0L
            var expectedIncome = 0L
            var paidExpense = 0L
            var committedExpense = 0L
            var ownerDraw = 0L
            var ownerContrib = 0L

            for (tx in state.transactions) {
                if (MoneyCurrencyHelper.normalizeCode(tx.currencyCode) != code) continue
                if (scopeFilter != null && tx.scope != scopeFilter) continue
                if (tx.status == MoneyTxStatus.CANCELLED) continue
                if (!monthPrefix.isNullOrBlank() && !tx.dateStr.startsWith(monthPrefix)) continue

                val amt = abs(tx.amountMinor)
                when (tx.direction) {
                    MoneyTxDirection.INCOME -> {
                        if (tx.status == MoneyTxStatus.RECEIVED || tx.status == MoneyTxStatus.PAID) {
                            receivedIncome = safeAdd(receivedIncome, amt)
                        } else {
                            expectedIncome = safeAdd(expectedIncome, amt)
                        }
                    }
                    MoneyTxDirection.EXPENSE -> {
                        if (tx.status == MoneyTxStatus.PAID || tx.status == MoneyTxStatus.RECEIVED) {
                            paidExpense = safeAdd(paidExpense, amt)
                        } else {
                            committedExpense = safeAdd(committedExpense, amt)
                        }
                    }
                    MoneyTxDirection.OWNER_DRAW -> {
                        if (tx.status.isSettled) ownerDraw = safeAdd(ownerDraw, amt)
                    }
                    MoneyTxDirection.OWNER_CONTRIBUTION -> {
                        if (tx.status.isSettled) ownerContrib = safeAdd(ownerContrib, amt)
                    }
                    MoneyTxDirection.TRANSFER -> { /* neutral */ }
                }
            }

            MoneyCurrencyLedgerSummary(
                currencyCode = code,
                scopeFilter = scopeFilter,
                receivedIncomeMinor = receivedIncome,
                expectedIncomeMinor = expectedIncome,
                paidExpenseMinor = paidExpense,
                committedExpenseMinor = committedExpense,
                ownerDrawMinor = ownerDraw,
                ownerContributionMinor = ownerContrib,
                realizedNetProfitMinor = safeAdd(receivedIncome, -paidExpense),
                liquidCashMinor = liquidCash,
                assetsTotalMinor = assetsTotal,
                liabilitiesTotalMinor = liabilitiesTotal,
                netWorthMinor = safeAdd(assetsTotal, -liabilitiesTotal)
            )
        }
    }

    /**
     * Optional user-entered dated FX reference conversion for display approximations ONLY.
     * Returns null if no valid positive finite rate exists.
     */
    fun convertDisplayOnlyWithUserRate(
        amountMinor: Long,
        fromCurrency: String,
        toCurrency: String,
        rates: List<MoneyFxReferenceRate>
    ): Pair<Long, MoneyFxReferenceRate>? {
        val from = MoneyCurrencyHelper.normalizeCode(fromCurrency)
        val to = MoneyCurrencyHelper.normalizeCode(toCurrency)
        if (from == to) return null
        val match = rates
            .filter {
                MoneyCurrencyHelper.normalizeCode(it.fromCurrency) == from &&
                    MoneyCurrencyHelper.normalizeCode(it.toCurrency) == to &&
                    it.rate.isFinite() && it.rate > 0.0
            }
            .maxByOrNull { it.asOfDate } ?: return null
        val fromFactor = MoneyCurrencyHelper.minorFactor(from).toDouble()
        val toFactor = MoneyCurrencyHelper.minorFactor(to).toDouble()
        val convertedMajor = (amountMinor.toDouble() / fromFactor) * match.rate
        if (!convertedMajor.isFinite()) return null
        val convertedMinor = (convertedMajor * toFactor).roundToLong()
        return convertedMinor to match
    }

    fun computeBudgetStatuses(
        state: MoneyPillarState,
        monthPrefix: String
    ): List<MoneyBudgetStatusRow> {
        return state.budgetCaps.map { cap ->
            val capCurr = MoneyCurrencyHelper.normalizeCode(cap.currencyCode)
            val spent = state.transactions
                .filter { tx ->
                    tx.status == MoneyTxStatus.PAID &&
                        tx.direction == MoneyTxDirection.EXPENSE &&
                        tx.scope == cap.scope &&
                        MoneyCurrencyHelper.normalizeCode(tx.currencyCode) == capCurr &&
                        tx.category.equals(cap.category, ignoreCase = true) &&
                        tx.dateStr.startsWith(monthPrefix)
                }
                .fold(0L) { acc, tx -> safeAdd(acc, abs(tx.amountMinor)) }
            val safeCap = cap.monthlyCapMinor.coerceAtLeast(0L)
            val ratio = if (safeCap > 0L) (spent.toDouble() / safeCap.toDouble()).toFloat().coerceIn(0f, 1.5f) else 0f
            MoneyBudgetStatusRow(
                cap = cap,
                actualSpentMinor = spent,
                remainingMinor = safeAdd(safeCap, -spent),
                ratio = ratio,
                overBudget = safeCap > 0L && spent > safeCap
            )
        }
    }

    fun computeRunwayMonths(liquidCashMinor: Long, essentialMonthlyMinor: Long): Double? {
        if (essentialMonthlyMinor <= 0L) return null
        val months = liquidCashMinor.toDouble() / essentialMonthlyMinor.toDouble()
        return if (months.isFinite()) months.coerceAtLeast(0.0) else null
    }

    fun computeEmergencyFundTargetMinor(assessment: MoneySelfAssessment): Long {
        val ess = assessment.monthlyEssentialExpenseMinor.coerceAtLeast(0L)
        val months = assessment.emergencyRunwayTargetMonths.coerceIn(1, 36).toLong()
        return safeMul(ess, months)
    }

    fun computeActualSavingsRatePercent(summary: MoneyCurrencyLedgerSummary?): Double? {
        if (summary == null || summary.receivedIncomeMinor <= 0L) return null
        val saved = safeAdd(summary.receivedIncomeMinor, -summary.paidExpenseMinor)
        val pct = (saved.toDouble() / summary.receivedIncomeMinor.toDouble()) * 100.0
        return if (pct.isFinite()) pct.coerceIn(-500.0, 100.0) else null
    }

    fun computeActiveWeeklyVentureHours(state: MoneyPillarState): Int {
        return state.ventures
            .filter { it.status.countsTowardWip }
            .sumOf { it.weeklyHoursBudget.coerceIn(0, 80) }
    }

    /**
     * Logs a recurring commitment occurrence into the transaction ledger and advances its next due date.
     */
    fun logCommitmentAsTransaction(
        state: MoneyPillarState,
        commitmentId: String,
        accountId: String?,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val cm = clean.commitments.firstOrNull { it.id == commitmentId } ?: return clean
        val resolvedStatus = if (cm.direction == MoneyTxDirection.INCOME) MoneyTxStatus.RECEIVED else MoneyTxStatus.PAID
        val resolvedAcct = accountId ?: clean.accounts.firstOrNull {
            !it.archived && it.scope == cm.scope && MoneyCurrencyHelper.normalizeCode(it.currencyCode) == MoneyCurrencyHelper.normalizeCode(cm.currencyCode)
        }?.id ?: clean.accounts.firstOrNull { !it.archived }?.id
        val tx = MoneyTransaction(
            id = DateTimeUtils.nextUniqueId("mtx", nowMs),
            dateStr = todayStr,
            scope = cm.scope,
            direction = cm.direction,
            status = resolvedStatus,
            amountMinor = cm.amountMinor.coerceAtLeast(0L),
            currencyCode = MoneyCurrencyHelper.normalizeCode(cm.currencyCode),
            category = cm.category.ifBlank { "Bills" },
            accountId = resolvedAcct,
            ventureId = cm.ventureId,
            note = "Recurring: ${cm.title}",
            isEssential = cm.isEssential,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        val baseDue = cm.nextDueDateStr.takeIf { it.isNotBlank() && it > todayStr } ?: todayStr
        val nextDue = DateTimeUtils.addDays(baseDue, cm.cadenceDays.coerceIn(1, 365))
        return clean.copy(
            transactions = listOf(tx) + clean.transactions,
            commitments = clean.commitments.map {
                if (it.id == cm.id) it.copy(nextDueDateStr = nextDue) else it
            },
            lastUpdatedMs = nowMs
        )
    }

    /**
     * Marks a lead WON (preserving pipeline trail) and creates a scoped Client Delivery linked to it.
     */
    fun convertWonLeadToDelivery(
        state: MoneyPillarState,
        leadId: String,
        projectTitleOverride: String? = null,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<MoneyPillarState, MoneyClientDelivery?> {
        val clean = sanitizeState(state)
        val lead = clean.leads.firstOrNull { it.id == leadId } ?: return clean to null
        val delivery = MoneyClientDelivery(
            id = DateTimeUtils.nextUniqueId("mdel", nowMs),
            ventureId = lead.ventureId,
            clientName = lead.name,
            projectTitle = projectTitleOverride?.trim().takeUnless { it.isNullOrEmpty() }
                ?: "${lead.name} Pilot Project",
            status = MoneyDeliveryStatus.SCOPED,
            agreedFeeMinor = lead.estimatedValueMinor.coerceAtLeast(0L),
            currencyCode = MoneyCurrencyHelper.normalizeCode(lead.currencyCode),
            deadlineDateStr = DateTimeUtils.addDays(todayStr, 14),
            leadId = lead.id,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        val nextLeads = clean.leads.map {
            if (it.id == lead.id) it.copy(stage = MoneyLeadStage.WON, lastContactDateStr = todayStr, updatedAtMs = nowMs) else it
        }
        return clean.copy(
            leads = nextLeads,
            deliveries = listOf(delivery) + clean.deliveries,
            lastUpdatedMs = nowMs
        ) to delivery
    }

    /**
     * Records an invoice/payment in the ledger linked to a client delivery without altering delivery deletion guarantees.
     */
    fun logDeliveryFeeToLedger(
        state: MoneyPillarState,
        deliveryId: String,
        status: MoneyTxStatus = MoneyTxStatus.RECEIVED,
        accountId: String? = null,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<MoneyPillarState, MoneyTransaction?> {
        val clean = sanitizeState(state)
        val delivery = clean.deliveries.firstOrNull { it.id == deliveryId } ?: return clean to null
        val fee = delivery.agreedFeeMinor.coerceAtLeast(0L)
        if (fee <= 0L) return clean to null
        val curr = MoneyCurrencyHelper.normalizeCode(delivery.currencyCode)
        val resolvedAcct = accountId ?: clean.accounts.firstOrNull {
            !it.archived && it.scope == MoneyFinanceScope.BUSINESS && MoneyCurrencyHelper.normalizeCode(it.currencyCode) == curr
        }?.id ?: clean.accounts.firstOrNull { !it.archived && MoneyCurrencyHelper.normalizeCode(it.currencyCode) == curr }?.id
        val tx = MoneyTransaction(
            id = DateTimeUtils.nextUniqueId("mtx", nowMs),
            dateStr = todayStr,
            scope = MoneyFinanceScope.BUSINESS,
            direction = MoneyTxDirection.INCOME,
            status = status,
            amountMinor = fee,
            currencyCode = curr,
            category = "Client Delivery",
            accountId = resolvedAcct,
            ventureId = delivery.ventureId,
            deliveryId = delivery.id,
            counterparty = delivery.clientName,
            note = delivery.projectTitle,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        return clean.copy(
            transactions = listOf(tx) + clean.transactions,
            lastUpdatedMs = nowMs
        ) to tx
    }

    /**
     * Pure unit-economics calculator with strict div-by-zero & overflow guards.
     */
    fun computeUnitEconomics(inputs: MoneyUnitEconomicsInputs): MoneyUnitEconomicsResult {
        val price = inputs.priceMinor.coerceAtLeast(0L)
        val varCost = inputs.variableCostMinor.coerceAtLeast(0L)
        val fixed = inputs.monthlyFixedCostMinor.coerceAtLeast(0L)
        val marketing = inputs.monthlyMarketingSpendMinor.coerceAtLeast(0L)
        val newCust = inputs.newCustomersPerMonth.coerceAtLeast(0)
        val lifeMonths = inputs.avgCustomerLifespanMonths.coerceAtLeast(1)

        val contrib = safeAdd(price, -varCost)
        val grossMarginPct = if (price > 0L) {
            ((contrib.toDouble() / price.toDouble()) * 100.0).takeIf { it.isFinite() }
        } else null
        val totalMonthlyFixed = safeAdd(fixed, marketing)
        val breakEvenUnits = if (contrib > 0L) {
            (totalMonthlyFixed.toDouble() / contrib.toDouble()).takeIf { it.isFinite() }
        } else null
        val cac = if (newCust > 0) (marketing / newCust.toLong()) else null
        val ltv = if (contrib != 0L) {
            safeMul(contrib, lifeMonths.toLong())
        } else 0L
        val ltvToCac = if (cac != null && cac > 0L && ltv > 0L) {
            (ltv.toDouble() / cac.toDouble()).takeIf { it.isFinite() }
        } else null
        val monthlyNet = safeAdd(safeMul(contrib, newCust.toLong()), -totalMonthlyFixed)

        val note = when {
            price <= 0L -> "Enter a positive offer price to compute margin and break-even."
            contrib <= 0L -> "Contribution margin is non-positive: each sale currently loses or breaks even before overhead."
            ltvToCac != null && ltvToCac < 2.0 -> "Thin acquisition buffer (LTV:CAC < 2x). Improve retention, pricing, or lower marketing cost."
            else -> "Scenario math only — validate real conversion, churn, and hidden fulfillment hours."
        }
        return MoneyUnitEconomicsResult(
            contributionMarginMinor = contrib,
            grossMarginPercent = grossMarginPct,
            breakEvenUnits = breakEvenUnits,
            cacMinor = cac,
            ltvMinor = ltv,
            ltvToCacRatio = ltvToCac,
            monthlyNetMinor = monthlyNet,
            note = note
        )
    }

    /**
     * Deterministic conservative / base / stretch cash projection using ONLY user-entered inputs.
     * Strictly illustrative math — never promises future returns.
     */
    fun computeForecast(inputs: MoneyForecastInputs): List<MoneyForecastMonthRow> {
        val months = inputs.horizonMonths.coerceIn(1, 36)
        val cFactor = inputs.conservativeIncomeFactor.takeIf { it.isFinite() }?.coerceIn(0.0, 2.0) ?: 0.75
        val sFactor = inputs.stretchIncomeFactor.takeIf { it.isFinite() }?.coerceIn(0.5, 3.0) ?: 1.25
        val baseInc = inputs.monthlyIncomeMinor.coerceAtLeast(0L)
        val exp = inputs.monthlyExpenseMinor.coerceAtLeast(0L)
        val consInc = (baseInc.toDouble() * cFactor).roundToLong()
        val strInc = (baseInc.toDouble() * sFactor).roundToLong()

        var cCash = inputs.startingCashMinor
        var bCash = inputs.startingCashMinor
        var sCash = inputs.startingCashMinor
        return (1..months).map { m ->
            cCash = safeAdd(cCash, safeAdd(consInc, -exp))
            bCash = safeAdd(bCash, safeAdd(baseInc, -exp))
            sCash = safeAdd(sCash, safeAdd(strInc, -exp))
            MoneyForecastMonthRow(
                monthIndex = m,
                conservativeCashMinor = cCash,
                baseCashMinor = bCash,
                stretchCashMinor = sCash
            )
        }
    }

    /**
     * Weighted self-rated opportunity rubric ONLY.
     * Text notes (including legacy evidenceNote) NEVER validate market demand or promote an opportunity.
     * Use [evaluateOpportunityValidation] for structured evidence and validation stage evaluation.
     */
    fun scoreOpportunity(card: MoneyOpportunityScorecard): MoneyOpportunityScoreResult {
        val prob = card.problemClarity.coerceIn(1, 5)
        val demand = card.demandEvidence.coerceIn(1, 5)
        val fit = card.skillFit.coerceIn(1, 5)
        val time = card.timeFeasibility.coerceIn(1, 5)
        val riskSafety = card.capitalRiskSafety.coerceIn(1, 5)
        val margin = card.marginPotential.coerceIn(1, 5)
        // Demand rating carries highest weight (25%), others 15% each -> max = 5.0 * 100%
        val weighted = (prob * 15 + demand * 25 + fit * 15 + time * 15 + riskSafety * 15 + margin * 15)
        val total = ((weighted.toDouble() / 5.0)).roundToLong().toInt().coerceIn(0, 100)
        val (tier, rec) = if (demand <= 2) {
            "Hypothesis (Low Demand Rating)" to
                "Self-rated attractiveness is $total/100, not validated demand. Log structured customer evidence before investing heavy time or money."
        } else {
            "Hypothesis (Self-Rated)" to
                "Self-rated attractiveness is $total/100. Written notes and ratings alone do not verify buyer demand; log structured customer evidence, experiments, or settled sales."
        }
        return MoneyOpportunityScoreResult(total, tier, rec)
    }

    /**
     * Evaluates an opportunity's validation stage honestly by separating:
     * 1) Self-rated attractiveness score (rubric only)
     * 2) Legacy unstructured note (preserved as unverified, NEVER advances stage)
     * 3) Structured validated evidence records (invalid records surfaced, NEVER advance stage)
     * 4) Real-world experiments
     * 5) Settled business income transactions vs expected/invoiced/pipeline hypothetical revenue (read-only)
     *
     * Never claims product-market fit.
     */
    fun evaluateOpportunityValidation(
        venture: MoneyVenture,
        allEvidence: List<MoneyOpportunityEvidence>,
        transactions: List<MoneyTransaction> = emptyList(),
        leads: List<MoneyLead> = emptyList(),
        deliveries: List<MoneyClientDelivery> = emptyList(),
        todayStr: String? = null
    ): MoneyOpportunityValidationResult {
        val selfScore = scoreOpportunity(venture.scorecard)
        val selfBand = when {
            selfScore.totalScore >= 78 -> "High Self-Rated Attractiveness"
            selfScore.totalScore >= 58 -> "Moderate Self-Rated Attractiveness"
            else -> "Low Self-Rated Attractiveness"
        }
        val legacyNote = venture.scorecard.evidenceNote.trim()
        val hasLegacyNote = legacyNote.isNotEmpty()

        val oppEvidence = allEvidence
            .filter { it.opportunityId.trim() == venture.id }
            .map { sanitizeOpportunityEvidence(it) }

        val validEvidence = mutableListOf<MoneyOpportunityEvidence>()
        val invalidIssues = mutableListOf<MoneyOpportunityEvidenceIssue>()
        for (ev in oppEvidence) {
            val reasons = validateOpportunityEvidenceRecord(ev, todayStr)
            if (reasons.isEmpty()) {
                validEvidence.add(ev)
            } else {
                invalidIssues.add(MoneyOpportunityEvidenceIssue(evidenceId = ev.id, reasons = reasons))
            }
        }

        // Read-only ledger inspection: strictly separate settled business income from hypothetical revenue
        val actualByCurr = linkedMapOf<String, Long>()
        val hypotheticalByCurr = linkedMapOf<String, Long>()
        val settledTxIds = mutableSetOf<String>()

        for (tx in transactions) {
            if (tx.ventureId != venture.id) continue
            if (tx.scope != MoneyFinanceScope.BUSINESS || tx.direction != MoneyTxDirection.INCOME) continue
            if (tx.status == MoneyTxStatus.CANCELLED) continue
            val amt = abs(tx.amountMinor)
            if (amt <= 0L) continue
            val curr = MoneyCurrencyHelper.normalizeCode(tx.currencyCode)
            val isSettled = (tx.status == MoneyTxStatus.RECEIVED || tx.status == MoneyTxStatus.PAID) &&
                isValidObservedIsoDate(tx.dateStr, todayStr)
            if (isSettled) {
                settledTxIds.add(tx.id)
                actualByCurr[curr] = safeAdd(actualByCurr[curr] ?: 0L, amt)
            } else {
                hypotheticalByCurr[curr] = safeAdd(hypotheticalByCurr[curr] ?: 0L, amt)
            }
        }

        // Pipeline lead values & non-settled delivery fees are hypothetical only — never proof of demand
        for (lead in leads) {
            if (lead.ventureId != venture.id) continue
            if (lead.stage == MoneyLeadStage.LOST) continue
            val amt = lead.estimatedValueMinor.coerceAtLeast(0L)
            if (amt <= 0L) continue
            val curr = MoneyCurrencyHelper.normalizeCode(lead.currencyCode)
            hypotheticalByCurr[curr] = safeAdd(hypotheticalByCurr[curr] ?: 0L, amt)
        }
        val deliveriesWithSettledTx = transactions
            .filter {
                it.ventureId == venture.id &&
                    it.deliveryId != null &&
                    (it.status == MoneyTxStatus.RECEIVED || it.status == MoneyTxStatus.PAID)
            }
            .mapNotNull { it.deliveryId }
            .toSet()
        for (del in deliveries) {
            if (del.ventureId != venture.id) continue
            if (del.status == MoneyDeliveryStatus.CANCELLED) continue
            if (del.id in deliveriesWithSettledTx) continue
            val amt = del.agreedFeeMinor.coerceAtLeast(0L)
            if (amt <= 0L) continue
            val curr = MoneyCurrencyHelper.normalizeCode(del.currencyCode)
            hypotheticalByCurr[curr] = safeAdd(hypotheticalByCurr[curr] ?: 0L, amt)
        }

        val actualRevenue = actualByCurr.entries.map { MoneyCurrencyAmount(it.key, it.value) }
        val hypotheticalRevenue = hypotheticalByCurr.entries.map { MoneyCurrencyAmount(it.key, it.value) }

        // Avoid double counting when an evidence record explicitly links a settled transaction ID
        val unlinkedValidOperationalPositive = validEvidence.any { ev ->
            ev.strength == MoneyEvidenceStrength.OPERATIONAL &&
                ev.outcome == MoneyEvidenceOutcome.POSITIVE &&
                (ev.linkedTransactionId == null || ev.linkedTransactionId !in settledTxIds)
        }
        val hasOperationalEvidence = unlinkedValidOperationalPositive || settledTxIds.isNotEmpty() ||
            validEvidence.any {
                it.strength == MoneyEvidenceStrength.OPERATIONAL && it.outcome == MoneyEvidenceOutcome.POSITIVE
            }

        val unverifiedOrResearchCount = validEvidence.count { it.strength == MoneyEvidenceStrength.UNVERIFIED }
        val weakCount = validEvidence.count { it.strength == MoneyEvidenceStrength.WEAK }
        val moderateCount = validEvidence.count { it.strength == MoneyEvidenceStrength.MODERATE }
        val strongCount = validEvidence.count { it.strength == MoneyEvidenceStrength.STRONG }
        val operationalCount = validEvidence.count { it.strength == MoneyEvidenceStrength.OPERATIONAL }

        val positiveCustomerObs = validEvidence
            .filter {
                it.outcome == MoneyEvidenceOutcome.POSITIVE &&
                    it.strength.rank >= MoneyEvidenceStrength.MODERATE.rank
            }
            .sumOf { it.observationCount.coerceAtLeast(1) }

        val experiments = validEvidence
            .filter { it.isExperiment }
            .sortedWith(compareByDescending<MoneyOpportunityEvidence> { it.observedDateStr }.thenByDescending { it.updatedAtMs })
        val latestExperiment = experiments.firstOrNull()

        val latestValid = validEvidence
            .sortedWith(compareByDescending<MoneyOpportunityEvidence> { it.observedDateStr }.thenByDescending { it.updatedAtMs })
            .firstOrNull()

        val hasPositiveStrongOrHigher = validEvidence.any {
            it.outcome == MoneyEvidenceOutcome.POSITIVE &&
                it.strength.rank >= MoneyEvidenceStrength.STRONG.rank
        }
        val hasPositiveModerate = validEvidence.any {
            it.outcome == MoneyEvidenceOutcome.POSITIVE &&
                it.strength == MoneyEvidenceStrength.MODERATE
        }
        val hasAnyValidStrongOrHigher = validEvidence.any {
            it.strength.rank >= MoneyEvidenceStrength.STRONG.rank
        }
        val hasResearchOrWeakOrNonPositiveObs = validEvidence.any {
            it.type == MoneyEvidenceType.DESK_RESEARCH ||
                it.type == MoneyEvidenceType.SOCIAL_ENGAGEMENT ||
                it.type == MoneyEvidenceType.VERBAL_INTEREST ||
                (it.strength.rank >= MoneyEvidenceStrength.MODERATE.rank && it.outcome != MoneyEvidenceOutcome.POSITIVE)
        }

        // Strict progression rules (highest satisfied stage; never claims PMF)
        val stage = when {
            hasOperationalEvidence -> MoneyValidationStage.OPERATIONALLY_DEMONSTRATED
            hasPositiveStrongOrHigher && positiveCustomerObs >= 2 -> MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST
            experiments.isNotEmpty() || hasAnyValidStrongOrHigher -> MoneyValidationStage.TESTING
            hasPositiveModerate -> MoneyValidationStage.EVIDENCE_COLLECTED
            hasResearchOrWeakOrNonPositiveObs -> MoneyValidationStage.RESEARCHING
            else -> MoneyValidationStage.HYPOTHESIS
        }

        val missingEvidence = mutableListOf<String>()
        if (stage.rank < MoneyValidationStage.RESEARCHING.rank) {
            missingEvidence.add("Structured desk research or initial problem-discovery activity with date and source.")
        }
        if (moderateCount == 0 && strongCount == 0 && operationalCount == 0 && settledTxIds.isEmpty()) {
            missingEvidence.add("Direct positive customer observation (interview, direct feedback, qualified lead, or waitlist).")
        }
        if (experiments.isEmpty()) {
            missingEvidence.add("A defined real-world experiment with explicit success/stop criteria.")
        }
        if (!hasPositiveStrongOrHigher) {
            missingEvidence.add("Commitment proof (LOI, existing commitment, pre-order, or paid pilot).")
        } else if (positiveCustomerObs < 2) {
            missingEvidence.add("At least 2 total positive customer/commitment observations to reduce single-sample bias.")
        }
        if (!hasOperationalEvidence) {
            missingEvidence.add("Observed operational result (settled business sale, repeat purchase, or retention/usage).")
        }

        val limitations = mutableListOf(
            "Validation stage never claims product-market fit; it tracks documented evidence strength only.",
            "Self-rated attractiveness (${selfScore.totalScore}/100) reflects belief and fit, not verified market demand."
        )
        if (hasLegacyNote) {
            limitations.add("Legacy evidence note is preserved as unverified history and does not advance validation.")
        }
        if (invalidIssues.isNotEmpty()) {
            limitations.add("${invalidIssues.size} evidence record(s) have validation issues and are excluded from stage progression.")
        }
        if (weakCount > 0 && positiveCustomerObs == 0) {
            limitations.add("Social engagement and verbal interest do not establish willingness to pay.")
        }
        if (hypotheticalRevenue.isNotEmpty() && actualRevenue.isEmpty()) {
            limitations.add("Expected/invoiced amounts and lead estimates are hypothetical and do not count as actual sales.")
        }
        if (validEvidence.any { it.type == MoneyEvidenceType.WAITLIST_SIGNUP } && !hasPositiveStrongOrHigher && !hasOperationalEvidence) {
            limitations.add("Waitlist signups show opt-in interest, not proven purchase intent.")
        }

        val nextAction = when (stage) {
            MoneyValidationStage.HYPOTHESIS ->
                "Run 2–3 structured buyer problem interviews and log dated observations (source, count, outcome)."
            MoneyValidationStage.RESEARCHING ->
                "Convert desk research or weak signals into at least 1 direct customer interview or offer test."
            MoneyValidationStage.EVIDENCE_COLLECTED ->
                "Design a small time-boxed real-world experiment with explicit success and stop criteria."
            MoneyValidationStage.TESTING ->
                "Record experiment outcome and test real commitment (LOI, deposit/pre-order, or paid pilot)."
            MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST ->
                "Run a limited delivery test and record settled payment or repeat-usage outcome in Ledger."
            MoneyValidationStage.OPERATIONALLY_DEMONSTRATED ->
                "Track retention, repeat purchases, fulfillment margin, and hidden hours before scaling."
        }

        val latestOutcomeSummary = when {
            latestExperiment != null -> {
                val title = latestExperiment.experimentTitle.ifBlank { latestExperiment.type.label }
                "$title — ${latestExperiment.outcome.label} (${latestExperiment.observedDateStr})"
            }
            latestValid != null -> {
                "${latestValid.type.label} — ${latestValid.outcome.label} (${latestValid.observedDateStr})"
            }
            settledTxIds.isNotEmpty() -> {
                "${settledTxIds.size} settled business income transaction(s) recorded in Ledger."
            }
            else -> "No valid observation recorded yet."
        }

        val recommendation = when (stage) {
            MoneyValidationStage.HYPOTHESIS ->
                "Treat this as a hypothesis ($selfBand, ${selfScore.totalScore}/100). Gather real evidence before spending heavily."
            MoneyValidationStage.RESEARCHING ->
                "Early research only — do not treat likes, views, or verbal compliments as buyer demand."
            MoneyValidationStage.EVIDENCE_COLLECTED ->
                "Customer signals exist, but willingness to pay is still unproven. Test with a bounded offer."
            MoneyValidationStage.TESTING ->
                "Active experiment stage — gather stronger commitment before expanding scope or hours."
            MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST ->
                "Meets criteria for a limited operational test only — keep downside capped and verify delivery."
            MoneyValidationStage.OPERATIONALLY_DEMONSTRATED ->
                "Real operational outcomes observed — verify repeatability and unit margin before scaling."
        }

        val summary = MoneyOpportunityEvidenceSummary(
            totalRecords = oppEvidence.size,
            validRecords = validEvidence.size,
            invalidRecords = invalidIssues.size,
            unverifiedOrResearchCount = unverifiedOrResearchCount,
            weakSignalCount = weakCount,
            moderateCustomerCount = moderateCount,
            strongCommitmentCount = strongCount,
            operationalRecordCount = operationalCount,
            positiveCustomerObservations = positiveCustomerObs,
            experimentCount = experiments.size,
            settledLinkedSalesCount = settledTxIds.size,
            hasLegacyUnverifiedNote = hasLegacyNote
        )

        return MoneyOpportunityValidationResult(
            opportunityId = venture.id,
            selfRatedScore = selfScore.totalScore,
            selfRatedBand = selfBand,
            selfRatedDemandRating = venture.scorecard.demandEvidence.coerceIn(1, 5),
            stage = stage,
            stageCriteriaMet = stage.explicitCriteria,
            summary = summary,
            validEvidence = validEvidence.sortedWith(
                compareByDescending<MoneyOpportunityEvidence> { it.observedDateStr }
                    .thenByDescending { it.updatedAtMs }
            ),
            invalidEvidenceIssues = invalidIssues,
            legacyUnverifiedNote = legacyNote,
            actualRevenueByCurrency = actualRevenue,
            hypotheticalRevenueByCurrency = hypotheticalRevenue,
            latestExperiment = latestExperiment,
            latestOutcomeSummary = latestOutcomeSummary,
            missingEvidence = missingEvidence,
            nextValidationAction = nextAction,
            confidenceLimitations = limitations,
            recommendation = recommendation
        )
    }

    fun addOpportunityEvidence(
        state: MoneyPillarState,
        evidence: MoneyOpportunityEvidence,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val normalized = sanitizeOpportunityEvidence(
            evidence.copy(
                id = evidence.id.ifBlank { DateTimeUtils.nextUniqueId("mev", nowMs) },
                createdAtMs = if (evidence.createdAtMs > 0L) evidence.createdAtMs else nowMs,
                updatedAtMs = nowMs
            )
        )
        return clean.copy(
            opportunityEvidence = listOf(normalized) + clean.opportunityEvidence,
            lastUpdatedMs = nowMs
        )
    }

    fun updateOpportunityEvidence(
        state: MoneyPillarState,
        evidence: MoneyOpportunityEvidence,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val normalized = sanitizeOpportunityEvidence(evidence.copy(updatedAtMs = nowMs))
        return clean.copy(
            opportunityEvidence = clean.opportunityEvidence.map {
                if (it.id == normalized.id) normalized else it
            },
            lastUpdatedMs = nowMs
        )
    }

    fun deleteOpportunityEvidence(
        state: MoneyPillarState,
        evidenceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        return clean.copy(
            opportunityEvidence = clean.opportunityEvidence.filterNot { it.id == evidenceId },
            lastUpdatedMs = nowMs
        )
    }

    /**
     * Enforces the portfolio WIP guardrail to prevent spreading focus across too many active ventures.
     */
    fun attemptSetVentureStatus(
        state: MoneyPillarState,
        ventureId: String,
        targetStatus: MoneyVentureStatus,
        overrideWipWithReason: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyWipTransitionResult {
        val clean = sanitizeState(state)
        val target = clean.ventures.firstOrNull { it.id == ventureId }
            ?: return MoneyWipTransitionResult.Allowed(clean)

        if (targetStatus.countsTowardWip && !target.status.countsTowardWip) {
            val activeOthers = clean.ventures.filter { it.id != ventureId && it.status.countsTowardWip }
            if (activeOthers.size >= clean.maxActiveVentures && overrideWipWithReason.isNullOrBlank()) {
                return MoneyWipTransitionResult.BlockedByWipLimit(
                    activeCount = activeOthers.size,
                    maxAllowed = clean.maxActiveVentures,
                    activeVentureNames = activeOthers.map { it.name.ifBlank { "Unnamed Venture" } }
                )
            }
        }

        val updatedVentures = clean.ventures.map { v ->
            if (v.id == ventureId) {
                v.copy(
                    status = targetStatus,
                    pauseOrOverrideReason = overrideWipWithReason?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: v.pauseOrOverrideReason,
                    updatedAtMs = nowMs
                )
            } else v
        }
        return MoneyWipTransitionResult.Allowed(
            clean.copy(ventures = updatedVentures, lastUpdatedMs = nowMs)
        )
    }

    /**
     * Deletes a client delivery WITHOUT deleting historical ledger transactions
     * (transactions are detached so financial history stays permanently intact).
     */
    fun deleteDeliveryPreservingLedger(
        state: MoneyPillarState,
        deliveryId: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        return clean.copy(
            deliveries = clean.deliveries.filterNot { it.id == deliveryId },
            transactions = clean.transactions.map { tx ->
                if (tx.deliveryId == deliveryId) tx.copy(deliveryId = null, updatedAtMs = nowMs) else tx
            },
            lastUpdatedMs = nowMs
        )
    }

    /**
     * Removes a venture and its working draft offers/leads/content, while PRESERVING
     * all historical financial transactions (detached from ventureId).
     */
    fun deleteVenturePreservingLedger(
        state: MoneyPillarState,
        ventureId: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val remainingVentures = clean.ventures.filterNot { it.id == ventureId }
        return clean.copy(
            ventures = remainingVentures,
            opportunityEvidence = clean.opportunityEvidence.filterNot { it.opportunityId == ventureId },
            offers = clean.offers.filterNot { it.ventureId == ventureId },
            leads = clean.leads.filterNot { it.ventureId == ventureId },
            deliveries = clean.deliveries.filterNot { it.ventureId == ventureId },
            portfolioItems = clean.portfolioItems.map {
                if (it.ventureId == ventureId) it.copy(ventureId = null) else it
            },
            contentItems = clean.contentItems.map {
                if (it.ventureId == ventureId) it.copy(ventureId = null, updatedAtMs = nowMs) else it
            },
            milestones = clean.milestones.map {
                if (it.ventureId == ventureId) it.copy(ventureId = null) else it
            },
            transactions = clean.transactions.map { tx ->
                if (tx.ventureId == ventureId) tx.copy(ventureId = null, updatedAtMs = nowMs) else tx
            },
            selectedVentureId = if (clean.selectedVentureId == ventureId) remainingVentures.firstOrNull()?.id else clean.selectedVentureId,
            lastUpdatedMs = nowMs
        )
    }

    /**
     * Evaluates an exercise submission honestly and advances competency stage only on evidence.
     */
    fun evaluateExercise(
        state: MoneyPillarState,
        lessonId: String,
        selectedOptionIndex: Int? = null,
        numericRaw: String = "",
        reflectionText: String = "",
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyExerciseOutcome? {
        val lesson = MoneyPillarCurriculumCatalog.lessonById(lessonId) ?: return null
        val ex = lesson.exercise
        val clean = sanitizeState(state)

        val (passed, feedback) = when (ex.kind) {
            MoneyExerciseKind.MULTIPLE_CHOICE, MoneyExerciseKind.DECISION_CHECK -> {
                val ok = selectedOptionIndex != null && selectedOptionIndex == ex.correctOptionIndex
                ok to if (ok) "Solid reasoning. ${ex.explanation}" else "Not quite — review the core principle: ${ex.explanation}"
            }
            MoneyExerciseKind.UNIT_ECONOMICS_CALC -> {
                val parsed = numericRaw.trim().replace(",", "").replace("৳", "").replace("$", "").toDoubleOrNull()
                val expected = ex.expectedNumericValue ?: 0.0
                val ok = parsed != null && parsed.isFinite() && abs(parsed - expected) <= ex.numericTolerance
                ok to if (ok) {
                    "Accurate calculation. ${ex.explanation}"
                } else {
                    "Recheck the math (${ex.rubricHint}). ${ex.explanation}"
                }
            }
            MoneyExerciseKind.REFLECTION -> {
                val trimmed = reflectionText.trim()
                val ok = trimmed.length >= 20
                ok to if (ok) {
                    "Reflection saved as applied evidence. ${ex.explanation}"
                } else {
                    "Write at least 20 characters so the reflection captures a concrete rule or example."
                }
            }
        }

        val attempt = MoneyExerciseAttempt(
            id = DateTimeUtils.nextUniqueId("mex", nowMs),
            exerciseId = ex.id,
            lessonId = lesson.id,
            selectedOptionIndex = selectedOptionIndex,
            numericAnswer = numericRaw.trim(),
            reflectionText = reflectionText.trim(),
            passed = passed,
            feedback = feedback,
            dateStr = todayStr,
            timestampMs = nowMs
        )

        val prevProgress = clean.lessonProgress[lesson.id] ?: MoneyLessonProgress(lessonId = lesson.id)
        val nextProgress = prevProgress.copy(
            explored = true,
            exercisePassed = prevProgress.exercisePassed || passed,
            reflectionSubmitted = prevProgress.reflectionSubmitted || (ex.kind == MoneyExerciseKind.REFLECTION && passed),
            completedDateStr = if (passed && prevProgress.completedDateStr.isBlank()) todayStr else prevProgress.completedDateStr,
            lastAttemptMs = nowMs
        )

        val prevStage = clean.competencyStages[lesson.competencyId] ?: 0
        val earnedStage = when {
            passed && ex.kind == MoneyExerciseKind.REFLECTION -> max(prevStage, MoneyCompetencyStage.PRACTISED.level)
            passed -> max(prevStage, MoneyCompetencyStage.UNDERSTOOD.level)
            else -> max(prevStage, MoneyCompetencyStage.CONSUMED.level)
        }
        val nextStages = clean.competencyStages.toMutableMap().apply {
            this[lesson.competencyId] = earnedStage
        }
        val nextLessons = clean.lessonProgress.toMutableMap().apply {
            this[lesson.id] = nextProgress
        }

        val updated = clean.copy(
            lessonProgress = nextLessons,
            exerciseAttempts = (listOf(attempt) + clean.exerciseAttempts).take(200),
            competencyStages = nextStages,
            lastUpdatedMs = nowMs
        )
        return MoneyExerciseOutcome(
            updatedState = updated,
            attempt = attempt,
            competencyAdvanced = earnedStage > prevStage
        )
    }

    fun toggleProgrammeMilestone(
        state: MoneyPillarState,
        programmeId: String,
        milestoneId: String,
        note: String? = null,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val prog = MoneyPillarCurriculumCatalog.programmeById(programmeId) ?: return clean
        if (prog.milestones.none { it.id == milestoneId }) return clean

        val current = clean.programmeProgress[programmeId] ?: MoneyProgrammeProgress(
            programmeId = programmeId,
            startedDateStr = todayStr
        )
        val nextCompleted = if (milestoneId in current.completedMilestoneIds) {
            current.completedMilestoneIds.filterNot { it == milestoneId }
        } else {
            current.completedMilestoneIds + milestoneId
        }
        val nextNotes = if (note != null) {
            current.milestoneNotes.toMutableMap().apply { this[milestoneId] = note.trim() }
        } else {
            current.milestoneNotes
        }
        val updatedProg = current.copy(
            startedDateStr = current.startedDateStr.ifBlank { todayStr },
            completedMilestoneIds = nextCompleted,
            milestoneNotes = nextNotes,
            updatedAtMs = nowMs
        )
        return clean.copy(
            programmeProgress = clean.programmeProgress.toMutableMap().apply { this[programmeId] = updatedProg },
            lastUpdatedMs = nowMs
        )
    }

    fun saveProgrammeRetro(
        state: MoneyPillarState,
        programmeId: String,
        clientsWon: Int,
        revenueMinor: Long,
        currencyCode: String,
        lessonsLearned: String,
        nextDecision: String,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPillarState {
        val clean = sanitizeState(state)
        val current = clean.programmeProgress[programmeId] ?: MoneyProgrammeProgress(
            programmeId = programmeId,
            startedDateStr = todayStr
        )
        val updated = current.copy(
            retroCompleted = true,
            retroClientsWon = clientsWon.coerceAtLeast(0),
            retroRevenueMinor = revenueMinor.coerceAtLeast(0L),
            retroCurrencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            retroLessonsLearned = lessonsLearned.trim(),
            retroNextDecision = nextDecision.trim(),
            updatedAtMs = nowMs
        )
        val nextStages = clean.competencyStages.toMutableMap()
        if (programmeId == "prog_editing_90d") {
            val prev = nextStages["cmp_distribution_habits"] ?: 0
            nextStages["cmp_distribution_habits"] = max(prev, MoneyCompetencyStage.APPLIED.level)
        }
        return clean.copy(
            programmeProgress = clean.programmeProgress.toMutableMap().apply { this[programmeId] = updated },
            competencyStages = nextStages,
            lastUpdatedMs = nowMs
        )
    }

    /**
     * Bridges existing LifeAtlas MONEY_ASSETS trackers WITHOUT duplicating or modifying them.
     */
    fun bridgeLifeAtlasMoneySnapshots(appState: AppState, todayStr: String): List<MoneyLifeAtlasBridgeSnapshot> {
        val items = appState.lifeAtlasItems.orEmpty().filter {
            !it.archived && LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS
        }
        if (items.isEmpty()) return emptyList()
        val summary = LifeAtlasEngine.buildSummary(appState = appState, todayStr = todayStr, realmFilter = LifeRealm.MONEY_ASSETS)
        return summary.snapshots.map { snap ->
            MoneyLifeAtlasBridgeSnapshot(
                itemId = snap.item.id,
                title = snap.item.title,
                statusText = snap.dueBadgeText,
                unit = snap.item.unit,
                currentValue = snap.periodTotal,
                targetValue = snap.item.targetValue
            )
        }
    }

    fun scheduleMoneyTimeBlock(
        appState: AppState,
        title: String,
        durationMinutes: Int,
        linkedEntityId: String?,
        todayStr: String,
        scheduledTime: String = DateTimeUtils.getCurrentTimeSlot(),
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AppState, TimeBlockTask> {
        val safeTitle = title.trim().ifBlank { "Money Pillar Focus" }
        val safeMins = durationMinutes.coerceIn(10, 240)
        val block = TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_money", nowMs),
            title = safeTitle,
            category = "deep-work",
            estimatedDurationMinutes = safeMins,
            actualDurationMinutes = safeMins,
            scheduledTime = scheduledTime,
            date = todayStr,
            inTimeline = true,
            linkedEntityType = "money_pillar",
            linkedEntityId = linkedEntityId,
            tags = listOf("money"),
            status = "scheduled"
        )
        return appState.copy(
            timeBlocks = listOf(block) + appState.timeBlocks.orEmpty()
        ) to block
    }

    fun createLinkedRoadmapGoal(
        appState: AppState,
        title: String,
        description: String,
        targetDateStr: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AppState, RoadmapGoal> {
        val goal = RoadmapGoal(
            id = DateTimeUtils.nextUniqueId("rg_money", nowMs),
            title = title.trim().ifBlank { "Money Milestone" },
            description = description.trim(),
            targetCompletionDate = targetDateStr?.takeIf { it.isNotBlank() },
            priority = "medium",
            status = "planned",
            domainId = "money",
            createdAt = nowMs,
            updatedAt = nowMs
        )
        return appState.copy(roadmapGoals = listOf(goal) + appState.roadmapGoals) to goal
    }

    fun saveMoneyConceptToRecall(
        appState: AppState,
        lessonId: String,
        todayStr: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AppState, LearnedItem?> {
        val lesson = MoneyPillarCurriculumCatalog.lessonById(lessonId) ?: return appState to null
        val existing = appState.learnedItems.orEmpty()
        val alreadySaved = existing.any { it.title.equals(lesson.title, ignoreCase = true) && it.domain == "money" }
        if (alreadySaved) return appState to null

        val item = LearnedItem(
            id = DateTimeUtils.nextUniqueId("li_money", nowMs),
            title = lesson.title,
            pillarId = "learn",
            category = "Money & Business",
            domain = "money",
            takeaway = lesson.coreConcept,
            keyTakeaway = lesson.practicalAction,
            sourceTitle = "Cairn Money Pillar",
            sourceType = "lesson",
            tags = listOf("money", lesson.trackId),
            recallPrompt = lesson.recallPrompt,
            recallAnswer = lesson.recallAnswer,
            nextReviewDate = DateTimeUtils.addDays(todayStr, 1),
            masteryLevel = "seedling",
            createdAt = nowMs,
            updatedAt = nowMs
        )
        val money = sanitizeState(appState.moneyPillar)
        val prevStage = money.competencyStages[lesson.competencyId] ?: 0
        val nextStages = money.competencyStages.toMutableMap().apply {
            this[lesson.competencyId] = max(prevStage, MoneyCompetencyStage.RECALLED.level)
        }
        val nextApp = appState.copy(
            learnedItems = listOf(item) + existing,
            moneyPillar = money.copy(competencyStages = nextStages, lastUpdatedMs = nowMs)
        )
        return nextApp to item
    }

    fun buildOverviewSummary(appState: AppState, todayStr: String): MoneyPillarOverviewSummary {
        val money = sanitizeState(appState.moneyPillar)
        val monthPrefix = todayStr.take(7)
        val summaries = computeLedgerSummariesByCurrency(money, scopeFilter = null, monthPrefix = monthPrefix)
        val personalSummaries = computeLedgerSummariesByCurrency(money, scopeFilter = MoneyFinanceScope.PERSONAL, monthPrefix = monthPrefix)
        val businessSummaries = computeLedgerSummariesByCurrency(money, scopeFilter = MoneyFinanceScope.BUSINESS, monthPrefix = monthPrefix)
        val personalPrimary = personalSummaries.firstOrNull { it.currencyCode == money.primaryCurrencyCode }
        val businessPrimary = businessSummaries.firstOrNull { it.currencyCode == money.primaryCurrencyCode }
        val essBurn = money.selfAssessment.monthlyEssentialExpenseMinor
        // Personal emergency runway & savings rate MUST strictly exclude Business cash/transactions.
        val runway = if (personalPrimary != null && essBurn > 0L) {
            computeRunwayMonths(personalPrimary.liquidCashMinor, essBurn)
        } else null
        val emergencyTargetMinor = computeEmergencyFundTargetMinor(money.selfAssessment)
        val actualSavingsRate = computeActualSavingsRatePercent(personalPrimary)
        val activeProg = money.activePathwayId.takeIf { it.isNotBlank() }?.let { MoneyPillarCurriculumCatalog.programmeById(it) }
        val progState = activeProg?.let { money.programmeProgress[it.id] }
        val completedLessons = money.lessonProgress.values.count { it.exercisePassed }
        val activeVentures = money.ventures.count { it.status.countsTowardWip }
        val activeWeeklyHours = computeActiveWeeklyVentureHours(money)
        val evalOrVal = money.ventures.count { it.status == MoneyVentureStatus.EVALUATING || it.status == MoneyVentureStatus.VALIDATING }
        val openLeads = money.leads.count { it.stage != MoneyLeadStage.WON && it.stage != MoneyLeadStage.LOST }
        val activeDeliveries = money.deliveries.count { it.status != MoneyDeliveryStatus.COMPLETED && it.status != MoneyDeliveryStatus.CANCELLED }
        val dueCommitments = money.commitments.count { it.active && (it.nextDueDateStr.isBlank() || it.nextDueDateStr <= todayStr) }
        val atlasCount = bridgeLifeAtlasMoneySnapshots(appState, todayStr).size

        val nextAction = when {
            money.accounts.isEmpty() -> "Add your first account in Ledger to establish an honest baseline."
            dueCommitments > 0 -> "Review $dueCommitments due recurring commitment(s) in Ledger."
            money.selfAssessment.monthlyEssentialExpenseMinor <= 0L -> "Set your monthly essential expense baseline in Learn & Tools."
            completedLessons == 0 -> "Complete Lesson 1 in Learn & Tools to unlock competency tracking."
            money.ventures.isEmpty() -> "Explore Models inside Ventures and evaluate one focused earning pathway."
            activeProg == null -> "Choose a learning or earning pathway in Learn & Tools when you're ready."
            progState == null || progState.completedMilestoneIds.isEmpty() -> "Check off milestone 1 in ${activeProg.title}."
            openLeads > 0 -> "Follow up on your $openLeads open lead(s) in Ventures."
            else -> "Review actual cash vs budget and log one honest progress step today."
        }

        return MoneyPillarOverviewSummary(
            primaryCurrency = money.primaryCurrencyCode,
            currencySummaries = summaries,
            activeVenturesCount = activeVentures,
            maxActiveVentures = money.maxActiveVentures,
            activeWeeklyHoursCommitted = activeWeeklyHours,
            evaluatingOrValidatingCount = evalOrVal,
            openLeadsCount = openLeads,
            activeDeliveriesCount = activeDeliveries,
            dueCommitmentsCount = dueCommitments,
            lessonsCompletedCount = completedLessons,
            totalLessonsCount = MoneyPillarCurriculumCatalog.lessons.size,
            runwayMonthsEstimate = runway,
            emergencyFundTargetMinor = emergencyTargetMinor,
            actualSavingsRatePercent = actualSavingsRate,
            activeProgrammeTitle = activeProg?.title ?: "No pathway selected",
            activeProgrammeDone = progState?.completedMilestoneIds?.size ?: 0,
            activeProgrammeTotal = activeProg?.milestones?.size ?: 0,
            lifeAtlasMoneyCount = atlasCount,
            nextSuggestedAction = nextAction,
            personalPrimaryCashMinor = personalPrimary?.liquidCashMinor ?: 0L,
            businessPrimaryCashMinor = businessPrimary?.liquidCashMinor ?: 0L,
            businessPrimaryNetMinor = businessPrimary?.realizedNetProfitMinor ?: 0L,
            hasSelectedProgramme = activeProg != null
        )
    }

    /**
     * Repairs dangling cross-system foreign links inside moneyPillar WITHOUT ever deleting ledger transactions.
     */
    fun repairReferentialIntegrity(state: AppState): AppState {
        val raw = state.moneyPillar ?: return state
        val connectedGoalIds = state.connectedGoals.orEmpty().map { it.id }.toSet()
        val roadmapGoalIds = state.roadmapGoals.map { it.id }.toSet()
        val validNodeIds = state.nodes.map { it.id }.toSet()
        val blockIds = (state.timeBlocks.orEmpty().map { it.id } + state.connectedTimeBlocks.orEmpty().map { it.id }).toSet()
        val contactIds = state.relationshipContacts.map { it.id }.toSet()
        val accountIds = raw.accounts.map { it.id }.toSet()
        val ventureIds = raw.ventures.map { it.id }.toSet()
        val deliveryIds = raw.deliveries.map { it.id }.toSet()

        val cleanVentures = raw.ventures.map { v ->
            v.copy(
                linkedGoalId = v.linkedGoalId?.takeIf { it in connectedGoalIds },
                linkedRoadmapGoalId = v.linkedRoadmapGoalId?.takeIf { it in roadmapGoalIds },
                linkedSkillId = v.linkedSkillId?.takeIf { it in validNodeIds }
            )
        }
        val cleanLeads = raw.leads.map { l ->
            l.copy(linkedContactId = l.linkedContactId?.takeIf { it in contactIds })
        }
        val cleanDeliveries = raw.deliveries.map { d ->
            d.copy(linkedTimeBlockId = d.linkedTimeBlockId?.takeIf { it in blockIds })
        }
        val cleanContent = raw.contentItems.map { c ->
            c.copy(linkedTimeBlockId = c.linkedTimeBlockId?.takeIf { it in blockIds })
        }
        val cleanMilestones = raw.milestones.map { m ->
            m.copy(
                ventureId = m.ventureId?.takeIf { it in ventureIds },
                linkedGoalId = m.linkedGoalId?.takeIf { it in connectedGoalIds },
                linkedRoadmapGoalId = m.linkedRoadmapGoalId?.takeIf { it in roadmapGoalIds }
            )
        }
        // Historical transactions are NEVER dropped; only broken foreign pointers are cleared.
        val cleanTx = raw.transactions.map { tx ->
            tx.copy(
                accountId = tx.accountId?.takeIf { it in accountIds },
                toAccountId = tx.toAccountId?.takeIf { it in accountIds },
                ventureId = tx.ventureId?.takeIf { it in ventureIds },
                deliveryId = tx.deliveryId?.takeIf { it in deliveryIds }
            )
        }
        val txIds = cleanTx.map { it.id }.toSet()
        val cleanEvidence = raw.opportunityEvidence.map { ev ->
            sanitizeOpportunityEvidence(
                ev.copy(linkedTransactionId = ev.linkedTransactionId?.takeIf { it in txIds })
            )
        }
        return state.copy(
            moneyPillar = raw.copy(
                ventures = cleanVentures,
                opportunityEvidence = cleanEvidence,
                leads = cleanLeads,
                deliveries = cleanDeliveries,
                contentItems = cleanContent,
                milestones = cleanMilestones,
                transactions = cleanTx
            )
        )
    }

    private fun safeAdd(a: Long, b: Long): Long {
        val res = a + b
        if (((a xor res) and (b xor res)) < 0L) {
            return if (a >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
        }
        return res
    }

    private fun safeMul(a: Long, b: Long): Long {
        if (a == 0L || b == 0L) return 0L
        val res = a * b
        if (res / a != b) {
            return if ((a > 0L) == (b > 0L)) Long.MAX_VALUE else Long.MIN_VALUE
        }
        return res
    }
}
