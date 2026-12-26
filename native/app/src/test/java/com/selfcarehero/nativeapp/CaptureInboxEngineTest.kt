package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CaptureClass
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.CaptureStatus
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchFilterCategory
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.PrivacyRedactedHomeSummary
import com.selfcarehero.nativeapp.domain.VaultSection
import com.selfcarehero.nativeapp.domain.VaultWorkspaceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CaptureInboxEngineTest {

    private val now = 1_800_000_000_000L
    private val today = "2026-12-18"

    @Test
    fun blankAndOversizedCapturesAreRejectedWithoutMutatingCanonicalState() {
        val start = AppState()

        val blank = CaptureInboxEngine.addCapture(start, "   \n ", nowMs = now)
        assertNull(blank.nextState)
        assertTrue(blank.message.contains("Write a few words"))

        val tooLong = CaptureInboxEngine.addCapture(start, "x".repeat(CaptureInboxEngine.MAX_CAPTURE_LENGTH + 1), nowMs = now)
        assertNull(tooLong.nextState)
        assertTrue(tooLong.message.contains("too long"))

        assertEquals(0, CaptureInboxEngine.captures(start).size)
    }

    @Test
    fun addCapturePersistsTrimmedTextOptionalLabelAndNewestFirstOrdering() {
        val first = CaptureInboxEngine.addCapture(
            AppState(),
            "  Buy a notebook\nCall Sam  ",
            kindHint = "note",
            dateStr = today,
            nowMs = now
        )
        val firstState = first.nextState ?: error("Expected first capture to be saved")
        val firstRecord = CaptureInboxEngine.captures(firstState).single()
        assertEquals("Buy a notebook\nCall Sam", firstRecord.text)
        assertEquals(CaptureClass.NOTE.id, firstRecord.kindHint)
        assertEquals(CaptureStatus.INBOX.id, firstRecord.status)
        assertEquals(today, firstRecord.createdDateStr)
        assertEquals(now, firstRecord.createdAtMs)

        val second = CaptureInboxEngine.addCapture(firstState, "Book dentist", kindHint = "task", nowMs = now + 1_000L)
        val secondState = second.nextState ?: error("Expected second capture to be saved")
        val ordered = CaptureInboxEngine.itemsByStatus(secondState, CaptureStatus.INBOX)
        assertEquals(listOf("Book dentist", "Buy a notebook\nCall Sam"), ordered.map { it.text })
        assertTrue(ordered.first().id != ordered.last().id)

        val unknownLabel = CaptureInboxEngine.addCapture(secondState, "Free-form thought", kindHint = "not_a_class", nowMs = now + 2_000L)
        val unknownState = unknownLabel.nextState ?: error("Expected free-form capture to be saved")
        assertEquals(CaptureClass.UNSORTED.id, CaptureInboxEngine.itemsByStatus(unknownState, CaptureStatus.INBOX).first().kindHint)
    }

    @Test
    fun classifyArchiveRestoreTrashAndPermanentDeletePreserveOriginalText() {
        val secretText = "Remember to ask about the quiet morning routine"
        val created = CaptureInboxEngine.addCapture(AppState(), secretText, nowMs = now)
        var state = created.nextState ?: error("Expected capture to be saved")
        val id = created.captureId ?: error("Expected capture id")

        val classified = CaptureInboxEngine.reclassify(state, id, "idea", nowMs = now + 10L)
        state = classified.nextState ?: error("Expected reclassify to succeed")
        assertEquals(CaptureClass.IDEA.id, CaptureInboxEngine.captures(state).single().kindHint)
        assertNull(CaptureInboxEngine.reclassify(state, id, "idea", nowMs = now + 11L).nextState)

        assertNull(CaptureInboxEngine.deletePermanently(state, id).nextState)

        val archived = CaptureInboxEngine.archive(state, id, nowMs = now + 20L)
        state = archived.nextState ?: error("Expected archive to succeed")
        assertEquals(CaptureStatus.ARCHIVED.id, CaptureInboxEngine.captures(state).single().status)
        assertEquals(secretText, CaptureInboxEngine.captures(state).single().text)
        assertNull(CaptureInboxEngine.archive(state, id, nowMs = now + 21L).nextState)

        val restored = CaptureInboxEngine.restore(state, id, nowMs = now + 30L)
        state = restored.nextState ?: error("Expected restore from archive to succeed")
        assertEquals(CaptureStatus.INBOX.id, CaptureInboxEngine.captures(state).single().status)
        assertNull(CaptureInboxEngine.captures(state).single().archivedAtMs)

        val trashed = CaptureInboxEngine.trash(state, id, nowMs = now + 40L)
        state = trashed.nextState ?: error("Expected trash to succeed")
        assertEquals(CaptureStatus.TRASHED.id, CaptureInboxEngine.captures(state).single().status)
        assertNull(CaptureInboxEngine.trash(state, id, nowMs = now + 41L).nextState)
        assertNull(CaptureInboxEngine.archive(state, id, nowMs = now + 42L).nextState)
        assertNull(CaptureInboxEngine.reclassify(state, id, "task", nowMs = now + 43L).nextState)
        assertNull(CaptureInboxEngine.convertToTask(state, id, nowMs = now + 44L).nextState)

        val fromTrash = CaptureInboxEngine.restore(state, id, nowMs = now + 50L)
        state = fromTrash.nextState ?: error("Expected restore from trash to succeed")
        assertEquals(CaptureStatus.INBOX.id, CaptureInboxEngine.captures(state).single().status)
        assertNull(CaptureInboxEngine.captures(state).single().trashedAtMs)

        state = CaptureInboxEngine.trash(state, id, nowMs = now + 60L).nextState ?: error("Expected second trash to succeed")
        assertEquals(secretText, CaptureInboxEngine.captures(state).single().text)
        state = CaptureInboxEngine.deletePermanently(state, id).nextState ?: error("Expected permanent delete to succeed")
        assertTrue(CaptureInboxEngine.captures(state).isEmpty())
    }

    @Test
    fun conversionsWriteToCanonicalOwnersAndPreserveCaptureLineageIdempotently() {
        val longCapture = "Draft a calm boundary script\nWith a concrete first sentence and a fallback if interrupted"
        val taskCapture = CaptureInboxEngine.addCapture(AppState(), longCapture, kindHint = "task", nowMs = now)
        var state = taskCapture.nextState ?: error("Expected task capture")
        val taskId = taskCapture.captureId ?: error("Expected capture id")

        val toTask = CaptureInboxEngine.convertToTask(state, taskId, dateStr = today, nowMs = now + 1L)
        state = toTask.nextState ?: error("Expected task conversion")
        val createdTask = state.connectedTasks.orEmpty().single()
        assertEquals("Draft a calm boundary script", createdTask.title)
        assertTrue(createdTask.notes.orEmpty().contains(longCapture))
        assertNotNull(toTask.createdRecordId)
        assertEquals(toTask.createdRecordId, createdTask.id)
        val convertedCapture = CaptureInboxEngine.captures(state).single()
        assertEquals(CaptureStatus.CONVERTED.id, convertedCapture.status)
        assertEquals("task", convertedCapture.convertedKind)
        assertEquals(createdTask.id, convertedCapture.convertedRecordId)
        assertEquals(longCapture, convertedCapture.text)

        // Idempotency: converting twice, trashing, or deleting converted history must not mutate state.
        assertNull(CaptureInboxEngine.convertToTask(state, taskId, nowMs = now + 2L).nextState)
        assertNull(CaptureInboxEngine.convertToGoal(state, taskId, nowMs = now + 2L).nextState)
        assertNull(CaptureInboxEngine.trash(state, taskId, nowMs = now + 2L).nextState)
        assertNull(CaptureInboxEngine.deletePermanently(state, taskId).nextState)

        val goalCapture = CaptureInboxEngine.addCapture(state, "Finish the home library shelf", kindHint = "goal", nowMs = now + 10L)
        state = goalCapture.nextState ?: error("Expected goal capture")
        val goalId = goalCapture.captureId ?: error("Expected goal capture id")
        val toGoal = CaptureInboxEngine.convertToGoal(state, goalId, nowMs = now + 11L)
        state = toGoal.nextState ?: error("Expected goal conversion")
        val createdGoal = state.connectedGoals.orEmpty().single()
        assertEquals("Finish the home library shelf", createdGoal.title)
        assertEquals("Finish the home library shelf", createdGoal.description)
        assertEquals(createdGoal.id, toGoal.createdRecordId)

        val noteCapture = CaptureInboxEngine.addCapture(state, "Spaced repetition beats rereading", kindHint = "learning", nowMs = now + 20L)
        state = noteCapture.nextState ?: error("Expected note capture")
        val noteId = noteCapture.captureId ?: error("Expected note capture id")
        val toNote = CaptureInboxEngine.convertToNote(state, noteId, dateStr = today, nowMs = now + 21L)
        state = toNote.nextState ?: error("Expected note conversion")
        val createdNote = state.learnedItems.orEmpty().single()
        assertEquals("Spaced repetition beats rereading", createdNote.title)
        assertEquals("Spaced repetition beats rereading", createdNote.takeaway)
        assertEquals("capture_inbox", createdNote.sourceType)
        assertEquals(createdNote.id, toNote.createdRecordId)
        assertEquals(3, CaptureInboxEngine.itemsByStatus(state, CaptureStatus.CONVERTED).size)
    }

    @Test
    fun vaultSnapshotExposesInboxCountsAndHonestEmptyState() {
        val empty = VaultWorkspaceEngine.buildSnapshot(
            state = AppState(),
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = false,
            todayStr = today
        )
        assertEquals(0, empty.inbox.counts.total)
        assertFalse(empty.hasAnyInboxContent)
        assertTrue(empty.inbox.itemsFor(CaptureStatus.INBOX).isEmpty())

        val created = CaptureInboxEngine.addCapture(AppState(), "Idea for a calmer Sunday", nowMs = now)
        val archived = CaptureInboxEngine.archive(
            created.nextState ?: error("Expected capture"),
            created.captureId ?: error("Expected id"),
            nowMs = now + 1L
        )
        val snap = VaultWorkspaceEngine.buildSnapshot(
            state = archived.nextState ?: error("Expected archived state"),
            journalHomeSummary = PrivacyRedactedHomeSummary(0, 0, 0, false),
            isUnlocked = false,
            todayStr = today
        )
        assertTrue(snap.hasAnyInboxContent)
        assertEquals(1, snap.inbox.counts.archived)
        assertEquals(0, snap.inbox.counts.inbox)
        assertEquals("Idea for a calmer Sunday", snap.inbox.itemsFor(CaptureStatus.ARCHIVED).single().text)
        assertTrue(snap.inbox.itemsFor(CaptureStatus.INBOX).isEmpty())
        assertTrue(VaultSection.INBOX.label == "Inbox")
    }

    @Test
    fun globalSearchFindsInboxCapturesAndRespectsJournalPrivacyAndTrash() {
        val journalSecret = "MY_PRIVATE_JOURNAL_SECRET_6621"
        val added = CaptureInboxEngine.addCapture(
            state = AppState(
                pinLockEnabled = true,
                lockJournal = true,
                jr = listOf(JournalEntry(id = "j1", d = today, m = 3, t = journalSecret))
            ),
            text = "Quiet Sunday reset plan",
            nowMs = now
        )
        var state = added.nextState ?: error("Expected capture")
        val captureId = added.captureId ?: error("Expected capture id")

        val found = GlobalSearchEngine.search(state, "Quiet Sunday", isUnlocked = false)
        assertTrue(found.results.any {
            it.actionKind == GlobalSearchActionKind.OPEN_VAULT_INBOX &&
                it.targetId == captureId &&
                it.category == GlobalSearchFilterCategory.NOTES_VAULT
        })
        val lockedSecret = GlobalSearchEngine.search(state, journalSecret, isUnlocked = false)
        assertTrue(lockedSecret.journalLocked)
        assertTrue(lockedSecret.results.isEmpty())

        state = CaptureInboxEngine.trash(state, captureId, nowMs = now + 1L).nextState ?: error("Expected trash")
        assertTrue(GlobalSearchEngine.search(state, "Quiet Sunday").results.isEmpty())
        assertTrue(
            GlobalSearchEngine.search(AppState(), "")
                .emptyQuerySuggestions
                .any { it.actionKind == GlobalSearchActionKind.OPEN_VAULT_INBOX }
        )
    }

    @Test
    fun globalCaptureInboxIsWiredAcrossCanonicalStateViewModelAndFiveTabVault() {
        val appDir = resolveNativeAppDir()
        val models = File(appDir, "src/main/java/com/selfcarehero/nativeapp/domain/Models.kt").readText()
        val hub = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/VaultHubScreen.kt").readText()
        val views = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/VaultSectionViews.kt").readText()
        val modals = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/components/GlobalModals.kt").readText()
        val vm = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt").readText()

        assertTrue("AppState must own captureInbox", models.contains("val captureInbox: List<CaptureRecord>? = null"))
        assertTrue("VaultHubScreen must render INBOX section", hub.contains("VaultSection.INBOX -> vaultInboxSection("))
        assertTrue("VaultSectionViews must provide inbox triage UI", views.contains("fun LazyListScope.vaultInboxSection("))
        assertTrue("UniversalQuickAddDialog must default to Capture", modals.contains("\"inbox\" to \"Capture\""))
        assertTrue("ViewModel must expose durable capture submission", vm.contains("fun submitCapture("))
        assertTrue("ViewModel must wire capture conversions", vm.contains("fun convertCaptureToTask(") && vm.contains("fun convertCaptureToNote("))
        val todayModals = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayModals.kt").readText()
        val today = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt").readText()
        assertTrue("Today inline Quick Capture must include durable Inbox mode", todayModals.contains("3 to \"Inbox\"") && todayModals.contains("onSaveCapture(name.trim())"))
        assertTrue("TodayScreen must connect inline capture to ViewModel", today.contains("viewModel.submitCapture(text)"))
    }

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }
}
