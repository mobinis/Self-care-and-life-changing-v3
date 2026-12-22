package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AppState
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
import com.selfcarehero.nativeapp.domain.PinSecurityAndBackupEngine
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.WholeLifeProgressState
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class WholeLifeDomainEngineTest {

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
    fun toggleLessonEvaluateExerciseAndComputeReadinessWorkDeterministically() {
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

        val afterAction = WholeLifeDomainEngine.incrementPracticalAction(rightResult.nextProgress, dom.id, nowMs = 1400L)
        assertEquals(1, afterAction.practicalActionCounts[dom.id])

        val baseState = AppState()
        val boostedState = baseState.copy(wholeLifeProgress = afterAction)
        val baseReadiness = WholeLifeDomainEngine.computeDomainReadiness(baseState, dom)
        val boostedReadiness = WholeLifeDomainEngine.computeDomainReadiness(boostedState, dom)
        assertTrue(boostedReadiness.readinessPct > baseReadiness.readinessPct)

        val portfolio = WholeLifeDomainEngine.computePortfolioSummary(boostedState)
        assertEquals(16, portfolio.domains.size)
        assertEquals(32, portfolio.totalLessonsCount)
        assertEquals(1, portfolio.completedLessonsCount)
        assertEquals(1, portfolio.masteredExercisesCount)
        assertNotNull(portfolio.strongestDomain)
        assertNotNull(portfolio.bottleneckDomain)
    }

    @Test
    fun sanitizeStateFiltersUnknownIdsAndClampsCounts() {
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
        val migrated = PinSecurityAndBackupEngine.migrateToLatest(
            state = AppState(wholeLifeProgress = progress),
            clock = clock,
            nowMs = clock.millis()
        )
        assertEquals(14, migrated.connectedDomains?.size)
        assertEquals(progress, migrated.wholeLifeProgress)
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
                    modelType = MoneyVentureModelKind.AI_PRODUCT.id,
                    status = MoneyVentureStatus.VALIDATING.id,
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
