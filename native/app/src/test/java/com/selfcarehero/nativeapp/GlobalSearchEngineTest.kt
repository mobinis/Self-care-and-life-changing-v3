package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchFilterCategory
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyAccountKind
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyLead
import com.selfcarehero.nativeapp.domain.MoneyLeadStage
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTransaction
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.domain.MoneyVentureStatus
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentScenariosCatalog
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TransformationCycle
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchEngineTest {

    @Test
    fun relevanceRanking_ordersExactThenPrefixThenTitleThenMetadataRegardlessOfRecency() {
        val state = AppState(
            connectedTasks = listOf(
                ConnectedTask(
                    id = "meta_only",
                    title = "Evening Checklist",
                    description = "Inspect deep work notes",
                    status = "todo",
                    updatedAt = 9_999_999_999_999L
                ),
                ConnectedTask(
                    id = "title_contains",
                    title = "Morning Deep Work Sprint",
                    status = "todo",
                    updatedAt = 8_888_888_888_888L
                ),
                ConnectedTask(
                    id = "prefix",
                    title = "Deep Work Architecture",
                    status = "completed",
                    updatedAt = 2_000L
                ),
                ConnectedTask(
                    id = "exact",
                    title = "Deep Work",
                    status = "completed",
                    updatedAt = 1_000L
                )
            )
        )

        val response = GlobalSearchEngine.search(
            state = state,
            query = "Deep Work",
            selectedFilter = GlobalSearchFilterCategory.TASKS_HABITS
        )

        val titles = response.results.map { it.title }
        assertEquals(
            listOf(
                "Deep Work",
                "Deep Work Architecture",
                "Morning Deep Work Sprint",
                "Evening Checklist"
            ),
            titles
        )
    }

    @Test
    fun allContentTypes_areIndexedAcrossCanonicalStoresAndFilterCategoriesWork() {
        val clx = ClxLearningEngine.defaultLibraryState()
        val firstClx = clx.packages.values.first()
        val pdLesson = PersonalDevelopmentCurriculumCatalog.orderedLessons().first()
        val pdScenario = PersonalDevelopmentScenariosCatalog.SCENARIOS.first()
        val engLesson = EnglishFlagshipCurriculumCatalog.orderedLessons().first()
        val moneyLesson = MoneyPillarCurriculumCatalog.lessons.first()
        val wholeLife = WholeLifeDomainCatalog.DOMAINS.first()

        val state = AppState(
            connectedTasks = listOf(ConnectedTask(id = "t1", title = "Orion Task Plan")),
            timeBlocks = listOf(TimeBlockTask(id = "tb1", title = "Orion Focus Block", date = "2026-12-22", scheduledTime = "09:00")),
            nodes = listOf(
                NodeItem(id = "h1", p = "r1", n = "Orion Habit", e = "✨", nature = "habit"),
                NodeItem(id = "m1", p = "0", n = "Orion Mind Concept", e = "🧠", nature = "pillar")
            ),
            routines = listOf(RoutineFlow(id = "rt1", name = "Orion Routine")),
            systems = listOf(LifeSystem(id = "sys1", name = "Orion Life System")),
            connectedGoals = listOf(ConnectedGoal(id = "g1", title = "Orion Goal")),
            roadmapGoals = listOf(RoadmapGoal(id = "rg1", title = "Orion Roadmap Project")),
            measurableTargets = listOf(MeasurableTarget(id = "mt1", title = "Orion Target")),
            transformationCycles = listOf(TransformationCycle(id = "cy1", startDate = "2026-12-01", endDate = "2026-12-31", reflectionNotes = "Orion Cycle")),
            futureHorizonPlans = listOf(FutureHorizonPlan(id = "hz1", title = "Orion Horizon Plan", startDate = "2027-01-01")),
            bookResources = listOf(BookResourceItem(id = "bk1", title = "Orion Book", author = "Tester")),
            courses = listOf(CourseItem(id = "cr1", title = "Orion Course")),
            clxLibrary = clx,
            videoResources = listOf(VideoResourceItem(id = "vd1", title = "Orion Video")),
            explorationItems = listOf(ExplorationItem(id = "ex1", title = "Orion Exploration")),
            fieldbookGuides = listOf(FieldbookGuide(id = "fb1", title = "Orion Fieldbook Guide")),
            fieldbookCollections = listOf(FieldbookCollection(id = "fc1", name = "Orion Collection")),
            learnedItems = listOf(LearnedItem(id = "li1", title = "Orion Learned Note")),
            lifeAtlasItems = listOf(LifeAtlasItem(id = "la1", title = "Orion Passport", realm = LifeRealm.DOCS_ADMIN.id)),
            moneyPillar = MoneyPillarState(
                privacyMasked = false,
                ventures = listOf(MoneyVenture(id = "mv1", name = "Orion Venture")),
                accounts = listOf(MoneyAccount(id = "ma1", name = "Orion Savings", scope = MoneyFinanceScope.PERSONAL, kind = MoneyAccountKind.BANK)),
                leads = listOf(MoneyLead(id = "ml1", name = "Orion Client Lead", stage = MoneyLeadStage.DISCOVERED)),
                transactions = listOf(MoneyTransaction(id = "tx1", counterparty = "Orion Supplier", amountMinor = 15000L, direction = MoneyTxDirection.EXPENSE))
            ),
            weeklyReviews = listOf(WeeklyReviewEntry(id = "wr1", weekStartDate = "2026-12-15", weekEndDate = "2026-12-21", winsText = "Orion Weekly Wins"))
        )

        val journals = listOf(
            JournalHubRecord(
                entry = JournalEntry(id = "j1", d = "2026-12-22", m = 4, t = "Orion private journal entry"),
                metadata = JournalHubMetadata(entryId = "j1", title = "Orion Reflection")
            )
        )

        val orionResponse = GlobalSearchEngine.search(
            state = state,
            query = "Orion",
            journalRecords = journals,
            isUnlocked = true
        )

        val catsWithHits = GlobalSearchFilterCategory.entries
            .filter { it != GlobalSearchFilterCategory.ALL && it != GlobalSearchFilterCategory.LEARNING }
            .associateWith { cat -> orionResponse.countsByCategory[cat] ?: 0 }

        catsWithHits.forEach { (cat, count) ->
            assertTrue("Expected category $cat to have matches, got $count", count > 0)
        }

        // Verify learning catalogs & .clx pack
        val pdHit = GlobalSearchEngine.search(state, pdLesson.title, GlobalSearchFilterCategory.LEARNING)
        assertTrue(pdHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_PD_LESSON && it.targetId == pdLesson.id })

        val scHit = GlobalSearchEngine.search(state, pdScenario.title, GlobalSearchFilterCategory.LEARNING)
        assertTrue(scHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_PD_SCENARIO && it.targetId == pdScenario.id })

        val engHit = GlobalSearchEngine.search(state, engLesson.title, GlobalSearchFilterCategory.LEARNING)
        assertTrue(engHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_ENGLISH_LESSON && it.targetId == engLesson.id })

        val moneyHit = GlobalSearchEngine.search(state, moneyLesson.title, GlobalSearchFilterCategory.LEARNING)
        assertTrue(moneyHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_MONEY_LESSON && it.targetId == moneyLesson.id })

        val wlHit = GlobalSearchEngine.search(state, wholeLife.title, GlobalSearchFilterCategory.LEARNING)
        assertTrue(wlHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_WHOLE_LIFE_DOMAIN && it.targetId == wholeLife.id })

        val clxHit = GlobalSearchEngine.search(state, firstClx.manifest.title, GlobalSearchFilterCategory.RESOURCES)
        assertTrue(clxHit.results.any { it.actionKind == GlobalSearchActionKind.OPEN_CLX_PACKAGE && it.targetId == firstClx.manifest.packageId })

        val filteredMoney = GlobalSearchEngine.search(
            state = state,
            query = "Orion",
            selectedFilter = GlobalSearchFilterCategory.MONEY,
            journalRecords = journals,
            isUnlocked = true
        )
        assertTrue(filteredMoney.results.all { it.category == GlobalSearchFilterCategory.MONEY })
        assertTrue(filteredMoney.results.any { it.actionKind == GlobalSearchActionKind.OPEN_MONEY_VENTURE })
    }

    @Test
    fun journalAndReviews_lockedStateNeverLeaksContentAndRelockRevokesImmediately() {
        val secretText = "CONFIDENTIAL_DIARY_SECRET_7741"
        val secretReview = "CONFIDENTIAL_REVIEW_FRICTION_8832"
        val state = AppState(
            pinLockEnabled = true,
            lockJournal = true,
            lockReviews = true,
            weeklyReviews = listOf(
                WeeklyReviewEntry(
                    id = "w1",
                    weekStartDate = "2026-12-15",
                    weekEndDate = "2026-12-21",
                    winsText = secretReview
                )
            )
        )
        val journals = listOf(
            JournalHubRecord(
                entry = JournalEntry(id = "j1", d = "2026-12-22", m = 3, t = secretText),
                metadata = JournalHubMetadata(entryId = "j1", title = secretText)
            )
        )

        // 1. Locked -> zero journal or review matches
        val lockedJournalResp = GlobalSearchEngine.search(
            state = state,
            query = secretText,
            journalRecords = journals,
            isUnlocked = false
        )
        assertTrue(lockedJournalResp.journalLocked)
        assertTrue(lockedJournalResp.reviewsLocked)
        assertTrue(lockedJournalResp.results.isEmpty())
        assertFalse(lockedJournalResp.toString().contains(secretText))

        val lockedReviewResp = GlobalSearchEngine.search(
            state = state,
            query = secretReview,
            journalRecords = journals,
            isUnlocked = false
        )
        assertTrue(lockedReviewResp.results.isEmpty())
        assertFalse(lockedReviewResp.toString().contains(secretReview))

        // 2. Unlocked -> entries become searchable
        val unlockedResp = GlobalSearchEngine.search(
            state = state,
            query = secretText,
            journalRecords = journals,
            isUnlocked = true
        )
        assertFalse(unlockedResp.journalLocked)
        assertEquals(1, unlockedResp.results.size)
        assertEquals(GlobalSearchActionKind.OPEN_REFLECT, unlockedResp.results.first().actionKind)

        // 3. Relocked -> immediately hidden again
        val relockedResp = GlobalSearchEngine.search(
            state = state,
            query = secretText,
            journalRecords = journals,
            isUnlocked = false
        )
        assertTrue(relockedResp.journalLocked)
        assertTrue(relockedResp.results.isEmpty())
    }

    @Test
    fun moneyPrivacyMasking_masksAmountsAndWithholdsPrivateNotes() {
        val secretNote = "PRIVATE_ACCOUNT_PIN_HINT_5521"
        val state = AppState(
            moneyPillar = MoneyPillarState(
                privacyMasked = true,
                accounts = listOf(
                    MoneyAccount(
                        id = "acc1",
                        name = "Main Vault Bank",
                        notes = secretNote,
                        currencyCode = "USD"
                    )
                ),
                transactions = listOf(
                    MoneyTransaction(
                        id = "tx1",
                        counterparty = "Acme Retainer",
                        amountMinor = 250000L,
                        currencyCode = "USD",
                        note = secretNote
                    )
                ),
                ventures = listOf(
                    MoneyVenture(
                        id = "v1",
                        name = "Studio Venture",
                        monthlyBudgetMinor = 95000L,
                        currencyCode = "USD"
                    )
                )
            )
        )

        // Searching for the masked private note must NOT match
        val secretNoteSearch = GlobalSearchEngine.search(state, secretNote)
        assertTrue(secretNoteSearch.isMoneyMasked)
        assertTrue(secretNoteSearch.results.isEmpty())

        // Searching by public counterparty/account name masks numeric amounts
        val publicSearch = GlobalSearchEngine.search(state, "Acme Retainer")
        assertEquals(1, publicSearch.results.size)
        val subtitle = publicSearch.results.first().subtitle
        assertFalse("Masked transaction should not reveal raw figure", subtitle.contains("2,500") || subtitle.contains("2500"))
        assertTrue("Masked indicator expected", subtitle.contains("••") || publicSearch.results.first().badge == "Masked")
    }

    @Test
    fun emptyQuery_returnsSuggestionsIncludingQuickAddAndEmptyResultsHandledGracefully() {
        val state = AppState(pinLockEnabled = true, lockJournal = true)
        val emptyResp = GlobalSearchEngine.search(state, "", isUnlocked = false)
        assertTrue(emptyResp.results.isEmpty())
        assertTrue(emptyResp.emptyQuerySuggestions.any { it.actionKind == GlobalSearchActionKind.QUICK_ADD_TASK })
        assertTrue(emptyResp.journalLocked)

        val noResults = GlobalSearchEngine.search(state, "nonexistent_zxqv_98765")
        assertTrue(noResults.results.isEmpty())
        assertEquals(0, noResults.totalMatchCount)
    }

    @Test
    fun scalePerformance_indexesOver1500EntitiesQuickly() {
        val tasks = (1..1500).map { i ->
            ConnectedTask(
                id = "t_$i",
                title = if (i == 1234) "Needle Milestone Task" else "Routine Planning Item #$i",
                description = "Detailed planning metadata for item $i"
            )
        }
        val state = AppState(connectedTasks = tasks)
        val startNs = System.nanoTime()
        val response = GlobalSearchEngine.search(state, "Needle")
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertEquals(1, response.results.size)
        assertEquals("Needle Milestone Task", response.results.first().title)
        assertTrue("Expected search over 1500+ items under 2000ms, took ${elapsedMs}ms", elapsedMs < 2_000L)
    }

    @Test
    fun globalSearchShellContract_isAccessibleFromAllFiveDestinationsAndSecured() {
        val root = File(".").canonicalFile
        val appDir = when {
            File(root, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists() -> root
            File(root, "app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists() -> File(root, "app")
            else -> File(root, "native/app")
        }
        val chromeSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/components/AppShellChrome.kt").readText()
        val overlaySrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/GlobalSearchOverlay.kt").readText()
        val mainSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").readText()

        assertTrue("Global Search trigger must exist in AppShellChrome", chromeSrc.contains("\"Global Search\""))
        assertTrue(
            "Primary destination routes must render header bar search",
            chromeSrc.contains("isPrimaryShellDestination") &&
                chromeSrc.contains("SanctuaryRoute.TODAY") &&
                chromeSrc.contains("SanctuaryRoute.PLAN") &&
                chromeSrc.contains("SanctuaryRoute.LEARN") &&
                chromeSrc.contains("SanctuaryRoute.YOU")
        )
        assertTrue("GlobalSearchOverlay must guard with ScreenSecurityEffect", overlaySrc.contains("ScreenSecurityEffect("))
        assertTrue("GlobalSearchOverlay must respect imePadding", overlaySrc.contains("imePadding()"))
        assertTrue("MainActivity must render GlobalSearchOverlay and wire BackHandler", mainSrc.contains("GlobalSearchOverlay(") && mainSrc.contains("showGlobalSearch ||"))
    }
}
