package com.selfcarehero.nativeapp.domain

/**
 * Pure Kotlin derivation layer for the reconstructed You workspace.
 *
 * Canonical data owners (zero duplicate stores, zero invented traits):
 * - Profile & preferences: UserPreferencesSnapshot + AppState.lowEnergyMode/mvdModeEnabled/themePersonalization
 *   + LearningEcosystemState.preferredDomainIds + MoneyPillarState.activePathwayId (blank when unset)
 * - Development & self-understanding: WholeLifeDomainEngine.computePortfolioSummary + PersonalDevelopmentEcosystemEngine.computeEcosystemSummary
 *   + MoneySelfAssessment (explicitly labeled self-reported)
 * - Money & Ventures: MoneyPillarEngine.buildOverviewSummary (strictly separates Personal vs Business cash; zero duplicated ledger math)
 * - Body & Practices: AppState.workoutSessions + workoutTemplates + VirtueEngine.buildFranklinWeeklyMatrix + transformationCycles
 * - Application Settings: AppState lock flags + ThemePersonalizationSettings + AppState.rm (alarms/reminders)
 * - Optional starter templates: SeedDataFactory.optionalFaithNodes/optionalFaithAlerts/optionalMedicationAlerts (explicit opt-in only)
 */

enum class YouSection(val id: String, val label: String) {
    OVERVIEW("overview", "Overview"),
    PROFILE("profile", "Profile"),
    DEVELOPMENT("development", "Development"),
    MONEY("money", "Money"),
    BODY("body", "Body"),
    SETTINGS("settings", "Settings")
}

data class YouProfileSummary(
    val displayName: String,
    val stylePresetLabel: String,
    val darkModeLabel: String,
    val lowEnergyMode: Boolean,
    val mvdModeEnabled: Boolean,
    val preferredPersonalDevDomains: List<String>,
    val selectedMoneyProgrammeTitle: String?,
    val activeGoalsCount: Int,
    val quietHoursLabel: String
)

data class YouDevelopmentSummary(
    val wholeLife: WholeLifePortfolioSummary,
    val ecoSummary: LearningEcosystemSummarySnapshot,
    val moneySelfReportAwareness: Int,
    val moneySelfReportBudgeting: Int,
    val moneySelfReportEarning: Int,
    val moneySelfReportRisk: Int,
    val safeWeeklyReviewsCount: Int?,
    val isReviewsLocked: Boolean
)

data class YouBodySummary(
    val workoutSessionsCount: Int,
    val workoutTemplatesCount: Int,
    val weeklyMatrix: FranklinWeeklyMatrix,
    val transformationCyclesCount: Int,
    val activeVirtueLabel: String
)

data class YouSettingsSummary(
    val pinLockEnabled: Boolean,
    val isUnlocked: Boolean,
    val lockJournal: Boolean,
    val lockReviews: Boolean,
    val lockUrges: Boolean,
    val biometricEnabled: Boolean,
    val activeRemindersCount: Int,
    val totalRemindersCount: Int,
    val allowHardAlarms: Boolean,
    val quietHoursLabel: String,
    val reducedMotion: Boolean,
    val layoutDensity: String
)

data class YouOptionalTemplatesStatus(
    val hasFaithPack: Boolean,
    val hasMedReminder: Boolean
)

data class YouWorkspaceSnapshot(
    val todayStr: String,
    val profile: YouProfileSummary,
    val development: YouDevelopmentSummary,
    val moneyOverview: MoneyPillarOverviewSummary,
    val moneyCurrencyCode: String,
    val moneyPrivacyMasked: Boolean,
    val body: YouBodySummary,
    val settings: YouSettingsSummary,
    val templates: YouOptionalTemplatesStatus
)

object YouWorkspaceEngine {

    fun buildSnapshot(
        state: AppState,
        userName: String = "Cairn Explorer",
        stylePreset: String = "ink_ember_default",
        isDarkModePref: Boolean? = null,
        lowEnergyPref: Boolean = false,
        mvdPref: Boolean = false,
        quietHoursStart: String = "22:30",
        quietHoursEnd: String = "07:00",
        allowHardAlarms: Boolean = true,
        biometricPrefsEnabled: Boolean = false,
        isUnlocked: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr()
    ): YouWorkspaceSnapshot {
        val moneyState = MoneyPillarEngine.sanitizeState(state.moneyPillar)
        val moneyOverview = MoneyPillarEngine.buildOverviewSummary(state, todayStr)
        val ecoSummary = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(state, todayStr)
        val wholeLife = WholeLifeDomainEngine.computePortfolioSummary(state)
        val weeklyMatrix = VirtueEngine.buildFranklinWeeklyMatrix(
            records = state.virtueRecords.orEmpty(),
            todayStr = todayStr
        )

        val rawPreferredIds = state.learningEcosystem?.preferredDomainIds.orEmpty()
        val preferredDomainTitles = rawPreferredIds.mapNotNull { domId ->
            PersonalDevelopmentCurriculumCatalog.DOMAINS.firstOrNull { it.id == domId }?.shortTitle
        }

        val theme = state.themePersonalization
        val presetId = theme?.activePreset?.takeIf { it.isNotBlank() } ?: stylePreset
        val darkModeLabel = when (isDarkModePref) {
            true -> "Dark"
            false -> "Light"
            null -> "Follow system"
        }
        val activeGoalsCount = state.connectedGoals.orEmpty().count { it.status != "completed" && it.status != "archived" } +
            state.roadmapGoals.count { it.status != "completed" && it.status != "archived" }

        val quietLabel = if (quietHoursStart.isNotBlank() && quietHoursEnd.isNotBlank()) {
            "$quietHoursStart–$quietHoursEnd"
        } else {
            "Not set"
        }

        val reviewsLocked = state.pinLockEnabled && state.lockReviews == true && !isUnlocked
        val bioEnabled = state.biometricUnlockEnabled == true || biometricPrefsEnabled

        val profile = YouProfileSummary(
            displayName = userName.ifBlank { "Cairn Explorer" },
            stylePresetLabel = formatPresetLabel(presetId),
            darkModeLabel = darkModeLabel,
            lowEnergyMode = state.lowEnergyMode || lowEnergyPref,
            mvdModeEnabled = state.mvdModeEnabled == true || mvdPref,
            preferredPersonalDevDomains = preferredDomainTitles,
            selectedMoneyProgrammeTitle = if (moneyOverview.hasSelectedProgramme) {
                moneyOverview.activeProgrammeTitle
            } else {
                null
            },
            activeGoalsCount = activeGoalsCount,
            quietHoursLabel = quietLabel
        )

        val development = YouDevelopmentSummary(
            wholeLife = wholeLife,
            ecoSummary = ecoSummary,
            moneySelfReportAwareness = moneyState.selfAssessment.awarenessLevel,
            moneySelfReportBudgeting = moneyState.selfAssessment.budgetingConfidence,
            moneySelfReportEarning = moneyState.selfAssessment.earningClarity,
            moneySelfReportRisk = moneyState.selfAssessment.riskAwareness,
            safeWeeklyReviewsCount = if (reviewsLocked) null else state.weeklyReviews.size,
            isReviewsLocked = reviewsLocked
        )

        val body = YouBodySummary(
            workoutSessionsCount = state.workoutSessions.size,
            workoutTemplatesCount = state.workoutTemplates.size,
            weeklyMatrix = weeklyMatrix,
            transformationCyclesCount = state.transformationCycles.orEmpty().size,
            activeVirtueLabel = weeklyMatrix.focusVirtue.virtue.name
        )

        val settings = YouSettingsSummary(
            pinLockEnabled = state.pinLockEnabled,
            isUnlocked = isUnlocked,
            lockJournal = state.lockJournal,
            lockReviews = state.lockReviews == true,
            lockUrges = state.lockUrges,
            biometricEnabled = bioEnabled,
            activeRemindersCount = state.rm.count { it.active == true },
            totalRemindersCount = state.rm.size,
            allowHardAlarms = allowHardAlarms,
            quietHoursLabel = quietLabel,
            reducedMotion = theme?.reducedMotion == true,
            layoutDensity = theme?.layoutDensity?.ifBlank { "comfortable" } ?: "comfortable"
        )

        val templates = YouOptionalTemplatesStatus(
            hasFaithPack = state.nodes.any { it.id == "faith" },
            hasMedReminder = state.rm.any { it.id == "r_meds" }
        )

        return YouWorkspaceSnapshot(
            todayStr = todayStr,
            profile = profile,
            development = development,
            moneyOverview = moneyOverview,
            moneyCurrencyCode = moneyState.primaryCurrencyCode,
            moneyPrivacyMasked = moneyState.privacyMasked,
            body = body,
            settings = settings,
            templates = templates
        )
    }

    /**
     * Pure idempotent helper for adding the optional Faith & Prayer starter template.
     * Never duplicates existing node or reminder IDs.
     */
    fun applyOptionalFaithTemplate(state: AppState): Pair<AppState, Int> {
        val existingNodeIds = state.nodes.map { it.id }.toSet()
        val extraNodes = SeedDataFactory.optionalFaithNodes().filterNot { it.id in existingNodeIds }
        val existingAlertIds = state.rm.map { it.id }.toSet()
        val extraAlerts = SeedDataFactory.optionalFaithAlerts().filterNot { it.id in existingAlertIds }
        val addedCount = extraNodes.size + extraAlerts.size
        if (addedCount == 0) return state to 0
        return state.copy(
            nodes = state.nodes + extraNodes,
            rm = state.rm + extraAlerts
        ) to addedCount
    }

    /**
     * Pure idempotent helper for adding the optional Medication reminder template.
     * Never duplicates existing reminder IDs.
     */
    fun applyOptionalMedicationTemplate(state: AppState): Pair<AppState, Int> {
        val existingAlertIds = state.rm.map { it.id }.toSet()
        val extraAlerts = SeedDataFactory.optionalMedicationAlerts().filterNot { it.id in existingAlertIds }
        if (extraAlerts.isEmpty()) return state to 0
        return state.copy(rm = state.rm + extraAlerts) to extraAlerts.size
    }

    private fun formatPresetLabel(raw: String): String {
        return raw.replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { "Ink Ember Default" }
    }
}
