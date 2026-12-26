package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.CaptureStatus
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookPurposeIds
import com.selfcarehero.nativeapp.domain.FieldbookShapeIds
import com.selfcarehero.nativeapp.domain.HabitStackLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PrivacyRedactedHomeSummary
import com.selfcarehero.nativeapp.domain.SavedResource
import com.selfcarehero.nativeapp.domain.VaultResourceType
import com.selfcarehero.nativeapp.domain.VaultWorkspaceEngine
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultWorkspaceEngineTest {

    private val today = "2026-12-22"

    @Test
    fun lockedJournal_withholdsEvenAggregateCountsAndNeverLeaksPrivateText() {
        val secretPhrase = "ULTRA_SECRET_JOURNAL_TEXT_9981"
        val state = AppState(
            pinLockEnabled = true,
            lockJournal = true,
            lockReviews = true,
            lockUrges = true,
            biometricUnlockEnabled = true,
            jr = listOf(
                JournalEntry(
                    id = "j1",
                    d = today,
                    m = 1,
                    t = secretPhrase,
                    g = listOf("private-tag")
                )
            )
        )
        val redacted = PrivacyRedactedHomeSummary(
            todayCount = 1,
            totalActiveCount = 1,
            linkedCount = 0,
            hasMoodToday = true
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = redacted,
            isUnlocked = false,
            todayStr = today
        )

        assertTrue(snap.privacy.isJournalLocked)
        assertTrue(snap.privacy.isReviewsLocked)
        assertTrue(snap.privacy.isUrgesLocked)
        assertTrue(snap.privacy.biometricEnabled)
        assertNull(snap.privacy.safeJournalTotalCount)
        assertNull(snap.privacy.safeJournalTodayCount)
        assertNull(snap.privacy.safeWeeklyReviewsCount)
        assertNull(snap.privacy.hasMoodToday)
        assertFalse(snap.toString().contains(secretPhrase))
        assertFalse(snap.toString().contains("private-tag"))
    }

    @Test
    fun unlockedJournal_exposesOnlySafeAggregateMetadataWithoutBodyText() {
        val secretPhrase = "ANOTHER_PRIVATE_ENTRY_4412"
        val state = AppState(
            pinLockEnabled = true,
            lockJournal = true,
            lockReviews = false,
            jr = listOf(
                JournalEntry(id = "j1", d = today, m = 4, t = secretPhrase, g = listOf("mood-tag"))
            )
        )
        val redacted = PrivacyRedactedHomeSummary(
            todayCount = 1,
            totalActiveCount = 5,
            linkedCount = 2,
            hasMoodToday = true
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = redacted,
            isUnlocked = true,
            todayStr = today
        )

        assertFalse(snap.privacy.isJournalLocked)
        assertEquals(5, snap.privacy.safeJournalTotalCount)
        assertEquals(1, snap.privacy.safeJournalTodayCount)
        assertEquals(2, snap.privacy.safeJournalLinkedCount)
        assertEquals(true, snap.privacy.hasMoodToday)
        assertFalse(snap.toString().contains(secretPhrase))
    }

    @Test
    fun fieldbookAndThingsLearned_remainAccessibleWithLinksPreserved() {
        val state = AppState(
            fieldbookGuides = listOf(
                FieldbookGuide(
                    id = "g1",
                    title = "Difficult Conversation Prep",
                    purpose = FieldbookPurposeIds.DECIDE,
                    shape = FieldbookShapeIds.SITUATION_GUIDE,
                    pinned = true,
                    linkedLearnedItemIds = listOf("li1"),
                    linkedBookIds = listOf("b1")
                ),
                FieldbookGuide(id = "g2", title = "Archived Guide", archived = true)
            ),
            fieldbookCollections = listOf(FieldbookCollection(id = "col1", name = "Work")),
            learnedItems = listOf(
                LearnedItem(id = "li1", title = "Nonviolent Communication", sourceType = "fieldbook", category = "Communication")
            ),
            bookResources = listOf(
                BookResourceItem(id = "b1", title = "Book", favoriteQuotes = listOf("Quote 1", "Quote 2"))
            )
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )

        assertEquals(1, snap.knowledge.fieldbookActiveCount)
        assertEquals(1, snap.knowledge.fieldbookArchivedCount)
        assertEquals(1, snap.knowledge.fieldbookCollectionCount)
        assertEquals(1, snap.knowledge.learnedTotalCount)
        assertEquals(2, snap.knowledge.bookQuotesCount)
        val preview = snap.knowledge.fieldbookPreviews.first()
        assertEquals("g1", preview.id)
        assertEquals(1, preview.linkedLearnedCount)
        assertEquals(1, preview.linkedBookCount)
        assertTrue(preview.pinned)
    }

    @Test
    fun lifeAtlasRecords_onlyExposePopulatedRealmsWithoutFabrication() {
        val state = AppState(
            lifeAtlasItems = listOf(
                LifeAtlasItem(id = "la1", title = "Passport Renewal", realm = LifeRealm.DOCS_ADMIN.id),
                LifeAtlasItem(id = "la2", title = "Car Filter", realm = LifeRealm.HOME_MAINTENANCE.id)
            )
        )
        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )

        assertEquals(2, snap.records.lifeAtlasSummary.totalActive)
        assertEquals(2, snap.records.populatedRealms.size)
        val realmIds = snap.records.populatedRealms.map { it.first }.toSet()
        assertEquals(setOf(LifeRealm.DOCS_ADMIN, LifeRealm.HOME_MAINTENANCE), realmIds)
    }

    @Test
    fun mindMapStructure_preservesHierarchyAndRelationshipCounts() {
        val state = AppState(
            nodes = listOf(
                NodeItem(id = "root1", p = "0", n = "Health", e = "💪"),
                NodeItem(id = "child1", p = "root1", n = "Morning Walk", e = "🚶"),
                NodeItem(id = "child2", p = "root1", n = "Hydrate", e = "💧")
            ),
            habitStacks = listOf(
                HabitStackLink(triggerHabitId = "child1", followUpHabitId = "child2")
            )
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )

        assertEquals(1, snap.structure.stats.rootCount)
        assertEquals(3, snap.structure.stats.activeNodeCount)
        assertEquals(1, snap.structure.relationshipCount)
        val root = snap.structure.rootNodes.first()
        assertEquals("root1", root.id)
        assertEquals(2, root.childCount)
        assertEquals(1, root.relationshipCount)
    }

    @Test
    fun savedResources_reuseCanonicalStoresAndRejectUnsafeUrls() {
        val clx = ClxLearningEngine.defaultLibraryState()
        val state = AppState(
            bookResources = listOf(
                BookResourceItem(id = "b1", title = "Clean Book", externalUrl = "https://example.com/book")
            ),
            courses = listOf(
                CourseItem(id = "c1", title = "Test Course", externalUrl = "https://example.com/course")
            ),
            videoResources = listOf(
                VideoResourceItem(id = "v1", title = "Bad Video", url = "javascript:alert(1)")
            ),
            clxLibrary = clx,
            explorationItems = listOf(
                ExplorationItem(
                    id = "e1",
                    title = "Research",
                    savedResources = listOf(
                        SavedResource(title = "Good Link", url = "https://example.org/paper"),
                        SavedResource(title = "File Link", url = "file:///etc/passwd")
                    )
                )
            )
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )

        val books = VaultWorkspaceEngine.filterResourcesByType(snap.resources, VaultResourceType.BOOK)
        assertEquals(1, books.size)
        assertEquals("https://example.com/book", books.first().externalUrl)

        val badVid = snap.resources.firstOrNull { it.id == "vault_vid_v1" }
        assertNotNull(badVid)
        assertNull(badVid!!.externalUrl)

        val badFile = snap.resources.firstOrNull { it.title == "File Link" }
        assertNotNull(badFile)
        assertNull(badFile!!.externalUrl)

        val goodLink = snap.resources.firstOrNull { it.title == "Good Link" }
        assertEquals("https://example.org/paper", goodLink?.externalUrl)

        val clxItems = VaultWorkspaceEngine.filterResourcesByType(snap.resources, VaultResourceType.CLX)
        assertEquals(clx.packages.size, clxItems.size)
    }

    @Test
    fun emptyState_producesHonestZeroStatesWithoutFabricatingRecords() {
        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = AppState(),
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = false,
            todayStr = today
        )

        assertFalse(snap.hasAnyKnowledgeContent)
        assertFalse(snap.hasAnyRecordsContent)
        assertFalse(snap.hasAnyStructureContent)
        assertFalse(snap.hasAnyResourcesContent)
        assertTrue(snap.records.populatedRealms.isEmpty())
        assertTrue(snap.structure.rootNodes.isEmpty())
        assertTrue(snap.resources.isEmpty())
    }

    @Test
    fun resourceDiscovery_filtersByQueryTopicTypeAndStatusOverCanonicalStore() {
        val state = AppState(
            bookResources = listOf(
                BookResourceItem(id = "b1", title = "Atomic Systems", category = "Habits", status = "reading"),
                BookResourceItem(id = "b2", title = "Deep Calm", category = "Mindset", status = "completed")
            ),
            courses = listOf(
                CourseItem(id = "c1", title = "Systems Engineering", category = "Habits", status = "planned")
            )
        )

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )

        assertTrue(snap.availableResourceTopics.containsAll(listOf("Habits", "Mindset")))

        val habitItems = VaultWorkspaceEngine.filterResources(
            resources = snap.resources,
            topic = "Habits"
        )
        assertEquals(2, habitItems.size)

        val activeBooks = VaultWorkspaceEngine.filterResources(
            resources = snap.resources,
            type = VaultResourceType.BOOK,
            status = com.selfcarehero.nativeapp.domain.VaultResourceStatusFilter.IN_PROGRESS,
            query = "atomic"
        )
        assertEquals(1, activeBooks.size)
        assertEquals("b1", activeBooks.first().canonicalId)

        val completedOnly = VaultWorkspaceEngine.filterResources(
            resources = snap.resources,
            status = com.selfcarehero.nativeapp.domain.VaultResourceStatusFilter.COMPLETED
        )
        assertEquals(listOf("Deep Calm"), completedOnly.map { it.title })
    }

    @Test
    fun inboxSnapshotExposesCanonicalCaptureLifecycleCountsAndHonestEmptyState() {
        val empty = VaultWorkspaceEngine.buildSnapshot(
            state = AppState(),
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )
        assertEquals(0, empty.inbox.counts.total)
        assertFalse(empty.hasAnyInboxContent)
        assertTrue(empty.inbox.itemsFor(CaptureStatus.INBOX).isEmpty())

        var state = AppState()
        val idea = CaptureInboxEngine.addCapture(
            state,
            "Idea for a calmer Sunday",
            kindHint = "idea",
            nowMs = 1_800_000_000_000L
        )
        state = idea.nextState ?: error("Expected idea capture")
        val task = CaptureInboxEngine.addCapture(
            state,
            "Book dentist appointment",
            kindHint = "task",
            nowMs = 1_800_000_000_001L
        )
        state = task.nextState ?: error("Expected task capture")
        val trashable = CaptureInboxEngine.addCapture(
            state,
            "Scratch that idea",
            nowMs = 1_800_000_000_002L
        )
        state = trashable.nextState ?: error("Expected trashable capture")

        val archived = CaptureInboxEngine.archive(
            state,
            trashable.captureId ?: error("Expected capture id"),
            nowMs = 1_800_000_000_003L
        )
        state = archived.nextState ?: error("Expected archive")
        val trashed = CaptureInboxEngine.trash(
            state,
            trashable.captureId ?: error("Expected capture id"),
            nowMs = 1_800_000_000_004L
        )
        state = trashed.nextState ?: error("Expected trash")

        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = state,
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = true,
            todayStr = today
        )
        assertTrue(snap.hasAnyInboxContent)
        assertEquals(2, snap.inbox.counts.inbox)
        assertEquals(0, snap.inbox.counts.archived)
        assertEquals(0, snap.inbox.counts.converted)
        assertEquals(1, snap.inbox.counts.trashed)
        val inboxTexts = snap.inbox.itemsFor(CaptureStatus.INBOX).map { it.text }
        assertEquals(listOf("Book dentist appointment", "Idea for a calmer Sunday"), inboxTexts)
        assertEquals(0, snap.inbox.itemsFor(CaptureStatus.ARCHIVED).size)
        assertEquals(1, snap.inbox.itemsFor(CaptureStatus.TRASHED).size)
    }
}
