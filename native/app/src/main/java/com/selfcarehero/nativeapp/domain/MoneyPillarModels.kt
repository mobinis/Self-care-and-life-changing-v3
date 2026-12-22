package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * Money & Venture Pillar data models.
 * Stored as an optional backward-compatible field on AppState (`moneyPillar`).
 * Room schema v5 stays untouched; all data encrypts inside the existing state vault.
 *
 * All monetary amounts use integer minor units (`Long`, e.g., poisha/cents) to avoid
 * floating-point rounding defects. Currencies are NEVER silently summed together.
 */

const val MONEY_NON_ADVISORY_NOTICE =
    "Educational planning & tracking only — not licensed financial, tax, legal, or investment advice. No income or return is guaranteed."

@Serializable
enum class MoneyFinanceScope(val id: String, val label: String) {
    PERSONAL("personal", "Personal"),
    BUSINESS("business", "Business")
}

@Serializable
enum class MoneyAccountKind(val id: String, val label: String, val isLiability: Boolean = false) {
    CASH("cash", "Cash"),
    BANK("bank", "Bank"),
    MOBILE_WALLET("mobile_wallet", "Mobile Wallet"),
    CARD("card", "Credit Card", isLiability = true),
    ASSET("asset", "Asset / Savings"),
    LIABILITY("liability", "Loan / Liability", isLiability = true)
}

@Serializable
enum class MoneyTxDirection(val id: String, val label: String) {
    INCOME("income", "Income"),
    EXPENSE("expense", "Expense"),
    OWNER_DRAW("owner_draw", "Owner Draw"),
    OWNER_CONTRIBUTION("owner_contribution", "Owner Deposit"),
    TRANSFER("transfer", "Transfer")
}

@Serializable
enum class MoneyTxStatus(val id: String, val label: String, val isSettled: Boolean) {
    RECEIVED("received", "Received", true),
    EXPECTED("expected", "Expected", false),
    INVOICED("invoiced", "Invoiced", false),
    PAID("paid", "Paid", true),
    COMMITTED("committed", "Committed", false),
    RECURRING_DUE("recurring_due", "Recurring Due", false),
    CANCELLED("cancelled", "Cancelled", false)
}

@Serializable
enum class MoneyVentureModelKind(val id: String, val label: String, val group: String) {
    EMPLOYMENT_CAREER("employment_career", "Employment & Career", "Career"),
    FREELANCING_SERVICES("freelancing_services", "Freelancing & Services", "Services"),
    AI_AUTOMATION_AGENCY("ai_automation_agency", "AI Automation Agency", "Agencies"),
    SOFTWARE_DEV_AGENCY("software_dev_agency", "Software Dev Agency", "Agencies"),
    SAAS_SUBSCRIPTION("saas_subscription", "SaaS & Subscriptions", "Products"),
    AI_PRODUCT_STARTUP("ai_product_startup", "AI Product & Startup", "Products"),
    DIGITAL_PRODUCTS("digital_products", "Digital Products & Courses", "Products"),
    AFFILIATE_MARKETING("affiliate_marketing", "Affiliate Marketing", "Distribution"),
    ECOMMERCE("ecommerce", "E-Commerce & Selling", "Commerce"),
    CONTENT_MEDIA("content_media", "Content & Audience Asset", "Distribution"),
    INVESTING_EDUCATION("investing_education", "Investing Education", "Wealth")
}

@Serializable
enum class MoneyVentureStatus(val id: String, val label: String, val countsTowardWip: Boolean) {
    EVALUATING("evaluating", "Evaluating", false),
    VALIDATING("validating", "Validating", false),
    ACTIVE("active", "Active", true),
    PAUSED("paused", "Paused", false),
    RETIRED("retired", "Retired", false)
}

@Serializable
enum class MoneyLeadStage(val id: String, val label: String) {
    DISCOVERED("discovered", "Discovered"),
    CONTACTED("contacted", "Contacted"),
    REPLIED("replied", "Replied"),
    CALL("call", "Discovery Call"),
    PROPOSAL_SENT("proposal_sent", "Proposal Sent"),
    WON("won", "Won"),
    LOST("lost", "Lost"),
    PAUSED("paused", "Paused")
}

@Serializable
enum class MoneyDeliveryStatus(val id: String, val label: String) {
    SCOPED("scoped", "Scoped"),
    IN_PROGRESS("in_progress", "In Progress"),
    IN_REVIEW("in_review", "In Review"),
    REVISIONS("revisions", "Revisions"),
    DELIVERED("delivered", "Delivered"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled")
}

@Serializable
enum class MoneyContentStage(val id: String, val label: String) {
    IDEA("idea", "Idea"),
    RESEARCH("research", "Research"),
    SCRIPT("script", "Script"),
    RECORD("record", "Record"),
    EDIT("edit", "Edit"),
    REVIEW("review", "Review"),
    SCHEDULED("scheduled", "Scheduled"),
    PUBLISHED("published", "Published"),
    RETRO("retro", "Retro")
}

@Serializable
enum class MoneyCompetencyStage(val level: Int, val label: String) {
    UNSTARTED(0, "Unstarted"),
    CONSUMED(1, "Consumed"),
    RECALLED(2, "Recalled"),
    UNDERSTOOD(3, "Understood"),
    PRACTISED(4, "Practised"),
    APPLIED(5, "Applied"),
    RETAINED(6, "Retained")
}

@Serializable
enum class MoneyExerciseKind(val id: String, val label: String) {
    MULTIPLE_CHOICE("multiple_choice", "Concept Check"),
    UNIT_ECONOMICS_CALC("unit_economics_calc", "Economics Check"),
    DECISION_CHECK("decision_check", "Decision Check"),
    REFLECTION("reflection", "Applied Reflection")
}

@Serializable
data class MoneyCurrencySpec(
    val code: String,
    val symbol: String,
    val label: String,
    val minorDigits: Int = 2
)

object MoneyCurrencyHelper {
    val supportedCurrencies: List<MoneyCurrencySpec> = listOf(
        MoneyCurrencySpec("BDT", "৳", "Bangladeshi Taka", 2),
        MoneyCurrencySpec("USD", "$", "US Dollar", 2),
        MoneyCurrencySpec("EUR", "€", "Euro", 2),
        MoneyCurrencySpec("GBP", "£", "British Pound", 2),
        MoneyCurrencySpec("INR", "₹", "Indian Rupee", 2),
        MoneyCurrencySpec("CAD", "CA$", "Canadian Dollar", 2),
        MoneyCurrencySpec("AUD", "A$", "Australian Dollar", 2),
        MoneyCurrencySpec("JPY", "¥", "Japanese Yen", 0)
    )

    private val byCode: Map<String, MoneyCurrencySpec> by lazy {
        supportedCurrencies.associateBy { it.code }
    }

    fun normalizeCode(raw: String?): String {
        val cleaned = raw?.trim()?.uppercase().orEmpty()
        return if (cleaned.length == 3 && cleaned.all { it in 'A'..'Z' }) cleaned else "BDT"
    }

    fun specFor(code: String?): MoneyCurrencySpec {
        val norm = normalizeCode(code)
        return byCode[norm] ?: MoneyCurrencySpec(norm, "$norm ", norm, 2)
    }

    fun minorFactor(code: String?): Long {
        val digits = specFor(code).minorDigits.coerceIn(0, 4)
        var factor = 1L
        repeat(digits) { factor *= 10L }
        return factor
    }

    /**
     * Parses a user-entered decimal string (e.g. "1250.50" or "৳1,200") into Long minor units.
     * Returns null when empty, non-numeric, non-finite, or overflowing.
     */
    fun parseToMinorUnits(raw: String, currencyCode: String): Long? {
        val cleaned = raw.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("৳", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace("₹", "")
            .replace("¥", "")
        if (cleaned.isEmpty()) return null
        val isNeg = cleaned.startsWith("-")
        val unsigned = if (isNeg || cleaned.startsWith("+")) cleaned.substring(1) else cleaned
        if (unsigned.isEmpty()) return null
        val parts = unsigned.split(".")
        if (parts.size > 2) return null
        val wholeStr = parts.getOrNull(0).orEmpty().ifEmpty { "0" }
        val fracStr = parts.getOrNull(1).orEmpty()
        if (!wholeStr.all { it.isDigit() } || !fracStr.all { it.isDigit() }) return null

        val spec = specFor(currencyCode)
        val digits = spec.minorDigits.coerceIn(0, 4)
        val factor = minorFactor(currencyCode)
        val whole = wholeStr.toLongOrNull() ?: return null
        if (whole > Long.MAX_VALUE / factor / 2L) return null

        val paddedFrac = if (digits == 0) {
            "0"
        } else {
            fracStr.take(digits).padEnd(digits, '0')
        }
        val frac = paddedFrac.toLongOrNull() ?: return null
        val magnitude = whole * factor + frac
        return if (isNeg) -magnitude else magnitude
    }

    /**
     * Formats integer minor units with currency symbol and thousands separators.
     */
    fun formatMinor(
        amountMinor: Long,
        currencyCode: String,
        masked: Boolean = false,
        showCode: Boolean = false
    ): String {
        val spec = specFor(currencyCode)
        if (masked) {
            val suffix = if (showCode) " ${spec.code}" else ""
            return "${spec.symbol}•••$suffix"
        }
        val isNeg = amountMinor < 0L
        val absVal = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountMinor)
        val factor = minorFactor(spec.code)
        val whole = absVal / factor
        val frac = absVal % factor
        val wholeFormatted = formatWithCommas(whole)
        val sign = if (isNeg) "-" else ""
        val fracPart = if (spec.minorDigits > 0 && frac != 0L) {
            "." + frac.toString().padStart(spec.minorDigits, '0')
        } else {
            ""
        }
        val suffix = if (showCode) " ${spec.code}" else ""
        return "$sign${spec.symbol}$wholeFormatted$fracPart$suffix"
    }

    private fun formatWithCommas(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val sb = StringBuilder()
        var count = 0
        for (i in s.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(s[i])
            count++
        }
        return sb.reverse().toString()
    }
}

@Serializable
data class MoneyFxReferenceRate(
    val id: String = "",
    val fromCurrency: String = "USD",
    val toCurrency: String = "BDT",
    val rate: Double = 0.0,
    val asOfDate: String = "",
    val note: String = ""
)

@Serializable
data class MoneyAccount(
    val id: String = "",
    val name: String = "",
    val scope: MoneyFinanceScope = MoneyFinanceScope.PERSONAL,
    val kind: MoneyAccountKind = MoneyAccountKind.BANK,
    val currencyCode: String = "BDT",
    val openingBalanceMinor: Long = 0L,
    val notes: String = "",
    val archived: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyTransaction(
    val id: String = "",
    val dateStr: String = "",
    val scope: MoneyFinanceScope = MoneyFinanceScope.PERSONAL,
    val direction: MoneyTxDirection = MoneyTxDirection.EXPENSE,
    val status: MoneyTxStatus = MoneyTxStatus.PAID,
    val amountMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val category: String = "General",
    val accountId: String? = null,
    val toAccountId: String? = null,
    val ventureId: String? = null,
    val deliveryId: String? = null,
    val counterparty: String = "",
    val note: String = "",
    val isEssential: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyCommitment(
    val id: String = "",
    val title: String = "",
    val scope: MoneyFinanceScope = MoneyFinanceScope.PERSONAL,
    val direction: MoneyTxDirection = MoneyTxDirection.EXPENSE,
    val amountMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val cadenceDays: Int = 30,
    val nextDueDateStr: String = "",
    val category: String = "Bills",
    val isEssential: Boolean = true,
    val active: Boolean = true,
    val ventureId: String? = null,
    val note: String = "",
    val createdAtMs: Long = 0L
)

@Serializable
data class MoneyBudgetCap(
    val id: String = "",
    val scope: MoneyFinanceScope = MoneyFinanceScope.PERSONAL,
    val category: String = "",
    val currencyCode: String = "BDT",
    val monthlyCapMinor: Long = 0L,
    val note: String = ""
)

@Serializable
data class MoneyOpportunityScorecard(
    val problemClarity: Int = 3,       // 1..5
    val demandEvidence: Int = 2,       // 1..5 (requires observed signal, not guesswork)
    val skillFit: Int = 3,             // 1..5
    val timeFeasibility: Int = 3,      // 1..5
    val capitalRiskSafety: Int = 3,    // 1..5 (5 = very low capital at risk)
    val marginPotential: Int = 3,      // 1..5
    val evidenceNote: String = "",
    val biggestRisk: String = "",
    val nextValidationTest: String = "",
    val evaluatedDateStr: String = ""
)

@Serializable
data class MoneyVenture(
    val id: String = "",
    val name: String = "",
    val modelKind: MoneyVentureModelKind = MoneyVentureModelKind.FREELANCING_SERVICES,
    val status: MoneyVentureStatus = MoneyVentureStatus.EVALUATING,
    val currencyCode: String = "BDT",
    val problemStatement: String = "",
    val targetAudience: String = "",
    val distributionChannel: String = "",
    val weeklyHoursBudget: Int = 5,
    val monthlyBudgetMinor: Long = 0L,
    val systemsAndSopNote: String = "",
    val delegationNote: String = "",
    val pauseOrOverrideReason: String = "",
    val scorecard: MoneyOpportunityScorecard = MoneyOpportunityScorecard(),
    val linkedGoalId: String? = null,
    val linkedRoadmapGoalId: String? = null,
    val linkedSkillId: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyOffer(
    val id: String = "",
    val ventureId: String = "",
    val title: String = "",
    val targetCustomer: String = "",
    val deliverables: String = "",
    val turnaroundDays: Int = 5,
    val revisionLimit: Int = 2,
    val priceMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val estimatedCostMinor: Long = 0L,
    val active: Boolean = true,
    val note: String = "",
    val createdAtMs: Long = 0L
)

@Serializable
data class MoneyLead(
    val id: String = "",
    val ventureId: String = "",
    val name: String = "",
    val channel: String = "DM",
    val stage: MoneyLeadStage = MoneyLeadStage.DISCOVERED,
    val offerId: String? = null,
    val estimatedValueMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val nextFollowUpDateStr: String = "",
    val lastContactDateStr: String = "",
    val note: String = "",
    val linkedContactId: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyClientDelivery(
    val id: String = "",
    val ventureId: String = "",
    val clientName: String = "",
    val projectTitle: String = "",
    val status: MoneyDeliveryStatus = MoneyDeliveryStatus.SCOPED,
    val agreedFeeMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val deadlineDateStr: String = "",
    val deliverablesSummary: String = "",
    val revisionNotes: String = "",
    val leadId: String? = null,
    val linkedTimeBlockId: String? = null,
    val completedDateStr: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyPortfolioItem(
    val id: String = "",
    val ventureId: String? = null,
    val title: String = "",
    val kind: String = "sample", // "sample" | "case_study" | "prototype" | "template"
    val formatOrStack: String = "",
    val urlOrRef: String = "",
    val outcomeNote: String = "",
    val createdDateStr: String = ""
)

@Serializable
data class MoneyContentItem(
    val id: String = "",
    val ventureId: String? = null,
    val title: String = "",
    val platform: String = "YouTube Shorts",
    val stage: MoneyContentStage = MoneyContentStage.IDEA,
    val hookOrAngle: String = "",
    val ctaGoal: String = "",
    val targetDateStr: String = "",
    val metricNote: String = "",
    val linkedTimeBlockId: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyMilestone(
    val id: String = "",
    val title: String = "",
    val category: String = "resilience", // "resilience" | "income" | "venture" | "wealth" | "learning"
    val targetAmountMinor: Long? = null,
    val currentAmountMinor: Long? = null,
    val currencyCode: String = "BDT",
    val targetDateStr: String = "",
    val achieved: Boolean = false,
    val achievedDateStr: String = "",
    val note: String = "",
    val ventureId: String? = null,
    val linkedGoalId: String? = null,
    val linkedRoadmapGoalId: String? = null,
    val createdAtMs: Long = 0L
)

@Serializable
data class MoneySelfAssessment(
    val awarenessLevel: Int = 2,          // 1..5
    val budgetingConfidence: Int = 2,     // 1..5
    val earningClarity: Int = 2,          // 1..5
    val riskAwareness: Int = 3,           // 1..5
    val emergencyRunwayTargetMonths: Int = 6,
    val targetSavingsRatePercent: Int = 20,
    val monthlyEssentialExpenseMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val moneyMindsetNote: String = "",
    val checkedBiases: List<String> = emptyList(),
    val updatedDateStr: String = ""
)

@Serializable
data class MoneyLessonProgress(
    val lessonId: String = "",
    val explored: Boolean = false,
    val exercisePassed: Boolean = false,
    val reflectionSubmitted: Boolean = false,
    val completedDateStr: String = "",
    val lastAttemptMs: Long = 0L
)

@Serializable
data class MoneyExerciseAttempt(
    val id: String = "",
    val exerciseId: String = "",
    val lessonId: String = "",
    val selectedOptionIndex: Int? = null,
    val numericAnswer: String = "",
    val reflectionText: String = "",
    val passed: Boolean = false,
    val feedback: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L
)

@Serializable
data class MoneyProgrammeProgress(
    val programmeId: String = "",
    val startedDateStr: String = "",
    val completedMilestoneIds: List<String> = emptyList(),
    val milestoneNotes: Map<String, String> = emptyMap(),
    val retroCompleted: Boolean = false,
    val retroClientsWon: Int = 0,
    val retroRevenueMinor: Long = 0L,
    val retroCurrencyCode: String = "BDT",
    val retroLessonsLearned: String = "",
    val retroNextDecision: String = "",
    val updatedAtMs: Long = 0L
)

@Serializable
data class MoneyForecastInputs(
    val currencyCode: String = "BDT",
    val startingCashMinor: Long = 0L,
    val monthlyIncomeMinor: Long = 0L,
    val monthlyExpenseMinor: Long = 0L,
    val conservativeIncomeFactor: Double = 0.75,
    val stretchIncomeFactor: Double = 1.25,
    val horizonMonths: Int = 12
)

@Serializable
data class MoneyUnitEconomicsInputs(
    val currencyCode: String = "BDT",
    val priceMinor: Long = 0L,
    val variableCostMinor: Long = 0L,
    val monthlyFixedCostMinor: Long = 0L,
    val monthlyMarketingSpendMinor: Long = 0L,
    val newCustomersPerMonth: Int = 0,
    val avgCustomerLifespanMonths: Int = 1
)

@Serializable
data class MoneyPillarState(
    val activeTab: String = "overview", // "overview" | "ledger" | "learn" | "models" | "programs" | "ventures" | "tools"
    val primaryCurrencyCode: String = "BDT",
    val maxActiveVentures: Int = 2,
    val activePathwayId: String = "prog_editing_90d",
    val privacyMasked: Boolean = false,
    val accounts: List<MoneyAccount> = emptyList(),
    val transactions: List<MoneyTransaction> = emptyList(),
    val commitments: List<MoneyCommitment> = emptyList(),
    val budgetCaps: List<MoneyBudgetCap> = emptyList(),
    val optInFxRates: List<MoneyFxReferenceRate> = emptyList(),
    val ventures: List<MoneyVenture> = emptyList(),
    val offers: List<MoneyOffer> = emptyList(),
    val leads: List<MoneyLead> = emptyList(),
    val deliveries: List<MoneyClientDelivery> = emptyList(),
    val portfolioItems: List<MoneyPortfolioItem> = emptyList(),
    val contentItems: List<MoneyContentItem> = emptyList(),
    val milestones: List<MoneyMilestone> = emptyList(),
    val selfAssessment: MoneySelfAssessment = MoneySelfAssessment(),
    val lessonProgress: Map<String, MoneyLessonProgress> = emptyMap(),
    val exerciseAttempts: List<MoneyExerciseAttempt> = emptyList(),
    val competencyStages: Map<String, Int> = emptyMap(), // competencyId -> 0..6
    val programmeProgress: Map<String, MoneyProgrammeProgress> = emptyMap(),
    val forecastInputs: MoneyForecastInputs = MoneyForecastInputs(),
    val unitEconomicsInputs: MoneyUnitEconomicsInputs = MoneyUnitEconomicsInputs(),
    val selectedTrackId: String = "trk_awareness",
    val selectedLessonId: String = "ml_awareness_01",
    val selectedVentureId: String? = null,
    val lastUpdatedMs: Long = 0L
)
