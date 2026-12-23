package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.LearningEcosystemState
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneySelfAssessment
import com.selfcarehero.nativeapp.domain.MoneyTransaction
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.YouWorkspaceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouWorkspaceEngineTest {

    private val today = "2026-12-22"

    @Test
    fun neutralDefaultState_keepsTemplatesUninstalledAndProgrammeUnselected() {
        val snap = YouWorkspaceEngine.buildSnapshot(AppState(), todayStr = today)
        assertFalse(snap.templates.hasFaithPack)
        assertFalse(snap.templates.hasMedReminder)
        assertNull(snap.profile.selectedMoneyProgrammeTitle)
        assertTrue(snap.profile.preferredPersonalDevDomains.isEmpty())
    }

    @Test
    fun profileContent_reflectsPersistedStateWithoutInferredTraits() {
        val state = AppState(
            lowEnergyMode = true,
            mvdModeEnabled = true,
            themePersonalization = ThemePersonalizationSettings(
                activePreset = "warm_parchment",
                layoutDensity = "compact",
                reducedMotion = true
            ),
            learningEcosystem = LearningEcosystemState(
                preferredDomainIds = listOf("dom_psych", "dom_habits")
            ),
            connectedGoals = listOf(
                ConnectedGoal(id = "g1", title = "Sleep consistently", status = "active")
            )
        )
        val snap = YouWorkspaceEngine.buildSnapshot(
            state = state,
            userName = "Alex",
            isDarkModePref = true,
            quietHoursStart = "22:00",
            quietHoursEnd = "06:30",
            todayStr = today
        )
        assertEquals("Alex", snap.profile.displayName)
        assertEquals("Warm Parchment", snap.profile.stylePresetLabel)
        assertEquals("Dark", snap.profile.darkModeLabel)
        assertTrue(snap.profile.lowEnergyMode)
        assertTrue(snap.profile.mvdModeEnabled)
        assertEquals(2, snap.profile.preferredPersonalDevDomains.size)
        assertEquals(1, snap.profile.activeGoalsCount)
        assertEquals("22:00–06:30", snap.profile.quietHoursLabel)
        assertTrue(snap.settings.reducedMotion)
        assertEquals("compact", snap.settings.layoutDensity)
    }

    @Test
    fun moneySummary_keepsPersonalAndBusinessCashStrictlySeparated() {
        val state = AppState(
            moneyPillar = MoneyPillarState(
                primaryCurrencyCode = "USD",
                accounts = listOf(
                    MoneyAccount(
                        id = "a_personal",
                        name = "Personal Checking",
                        scope = MoneyFinanceScope.PERSONAL,
                        currencyCode = "USD",
                        openingBalanceMinor = 500_00L
                    ),
                    MoneyAccount(
                        id = "a_biz",
                        name = "Business Checking",
                        scope = MoneyFinanceScope.BUSINESS,
                        currencyCode = "USD",
                        openingBalanceMinor = 2_000_00L
                    )
                ),
                transactions = listOf(
                    MoneyTransaction(
                        id = "t_biz",
                        scope = MoneyFinanceScope.BUSINESS,
                        direction = MoneyTxDirection.INCOME,
                        status = MoneyTxStatus.RECEIVED,
                        currencyCode = "USD",
                        amountMinor = 1_000_00L,
                        dateStr = today,
                        accountId = "a_biz"
                    )
                ),
                selfAssessment = MoneySelfAssessment(
                    awarenessLevel = 3,
                    budgetingConfidence = 4,
                    earningClarity = 2,
                    riskAwareness = 5,
                    monthlyEssentialExpenseMinor = 250_00L,
                    currencyCode = "USD"
                )
            )
        )
        val snap = YouWorkspaceEngine.buildSnapshot(state, todayStr = today)
        assertEquals(500_00L, snap.moneyOverview.personalPrimaryCashMinor)
        assertEquals(3_000_00L, snap.moneyOverview.businessPrimaryCashMinor)
        assertEquals(1_000_00L, snap.moneyOverview.businessPrimaryNetMinor)
        assertEquals(2.0, snap.moneyOverview.runwayMonthsEstimate ?: 0.0, 0.01)
        assertEquals(3, snap.development.moneySelfReportAwareness)
        assertEquals(4, snap.development.moneySelfReportBudgeting)
        assertEquals(2, snap.development.moneySelfReportEarning)
        assertEquals(5, snap.development.moneySelfReportRisk)
    }

    @Test
    fun lockedReviews_withholdsReviewCountInDevelopmentSummary() {
        val state = AppState(
            pinLockEnabled = true,
            lockReviews = true,
            weeklyReviews = listOf(WeeklyReviewEntry(id = "wr1", winsText = "Private win"))
        )
        val lockedSnap = YouWorkspaceEngine.buildSnapshot(state, isUnlocked = false, todayStr = today)
        assertTrue(lockedSnap.development.isReviewsLocked)
        assertNull(lockedSnap.development.safeWeeklyReviewsCount)
        assertFalse(lockedSnap.toString().contains("Private win"))

        val unlockedSnap = YouWorkspaceEngine.buildSnapshot(state, isUnlocked = true, todayStr = today)
        assertFalse(unlockedSnap.development.isReviewsLocked)
        assertEquals(1, unlockedSnap.development.safeWeeklyReviewsCount)
    }

    @Test
    fun optionalTemplates_areIdempotentAndNeverDuplicateRecords() {
        val (withFaith, firstAdded) = YouWorkspaceEngine.applyOptionalFaithTemplate(AppState())
        assertTrue(firstAdded > 0)
        assertTrue(withFaith.nodes.any { it.id == "faith" })
        val nodeCountAfterFirst = withFaith.nodes.size
        val alertCountAfterFirst = withFaith.rm.size

        val (withFaithAgain, secondAdded) = YouWorkspaceEngine.applyOptionalFaithTemplate(withFaith)
        assertEquals(0, secondAdded)
        assertEquals(nodeCountAfterFirst, withFaithAgain.nodes.size)
        assertEquals(alertCountAfterFirst, withFaithAgain.rm.size)

        val (withMeds, medFirstAdded) = YouWorkspaceEngine.applyOptionalMedicationTemplate(withFaithAgain)
        assertTrue(medFirstAdded > 0)
        assertTrue(withMeds.rm.any { it.id == "r_meds" })
        val medCountAfterFirst = withMeds.rm.size

        val (withMedsAgain, medSecondAdded) = YouWorkspaceEngine.applyOptionalMedicationTemplate(withMeds)
        assertEquals(0, medSecondAdded)
        assertEquals(medCountAfterFirst, withMedsAgain.rm.size)
    }
}
