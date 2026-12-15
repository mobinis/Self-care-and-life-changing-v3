package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookChapter
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.JournalFilterQuery
import com.selfcarehero.nativeapp.domain.JournalFolder
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.VideoProgressStoreSnapshot
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class JournalAndLibraryEngineTest {

    @Test
    fun journalValidationRejectsEmptyOverlongAndNullBytes() {
        assertFalse(JournalHubEngine.validateJournalEntry("   \n\t ", 3).ok)
        assertFalse(JournalHubEngine.validateJournalEntry("hello\u0000world", 3).ok)
        val tooLong = "a".repeat(20_005)
        assertFalse(JournalHubEngine.validateJournalEntry(tooLong, 3).ok)

        val valid = JournalHubEngine.validateJournalEntry("  Café clarity — steady progress! 🚀 ", 9, "  Day 1  ")
        assertTrue(valid.ok)
        assertEquals("Café clarity — steady progress! 🚀", valid.cleanText)
        assertEquals("Day 1", valid.cleanTitle)
        assertEquals(4, valid.clampedMood)
    }

    @Test
    fun journalSearchHandlesUnicodePunctuationAndMultiFacetFolders() {
        val e1 = JournalEntry(id = "jr_1700000001000", d = "2026-12-10", m = 4, t = "Café walk helped resolve anxiety.", g = listOf("#calm"))
        val e2 = JournalEntry(id = "jr_1700000002000", d = "2026-12-12", m = 1, t = "Tough morning focus slump.", g = listOf("#focus"))
        val e3 = JournalEntry(id = "jr_1700000003000", d = "2026-12-12", m = 3, t = "Archived reflection", g = listOf("#review"))
        val e4 = JournalEntry(id = "jr_1700000004000", d = "2026-12-12", m = 2, t = "Trashed scratch", g = emptyList())

        val meta = mapOf(
            "jr_1700000001000" to JournalHubMetadata(
                entryId = "jr_1700000001000",
                title = "Morning Clarity",
                links = listOf(JournalEntityLink("book", "book_carnegie", "How to Win Friends"))
            ),
            "jr_1700000003000" to JournalHubMetadata(entryId = "jr_1700000003000", archived = true),
            "jr_1700000004000" to JournalHubMetadata(entryId = "jr_1700000004000", deletedAtMs = 1700000009000L)
        )

        val hydrated = JournalHubEngine.hydrateJournalHubRecords(listOf(e1, e2, e3, e4), meta)
        // Newest-first check
        assertEquals("jr_1700000004000", hydrated.first().entry.id)

        // Diacritic + punctuation tolerant search excludes archived/trash in RECENT
        val recentCafe = JournalHubEngine.filterJournalRecords(
            hydrated,
            JournalFilterQuery(query = "cafe, walk!", folder = JournalFolder.RECENT)
        )
        assertEquals(listOf("jr_1700000001000"), recentCafe.map { it.entry.id })

        // Linked folder only shows active linked items
        val linkedOnly = JournalHubEngine.filterJournalRecords(
            hydrated,
            JournalFilterQuery(folder = JournalFolder.LINKED)
        )
        assertEquals(listOf("jr_1700000001000"), linkedOnly.map { it.entry.id })

        // Archived & Trash folders isolate properly
        assertEquals(1, JournalHubEngine.filterJournalRecords(hydrated, JournalFilterQuery(folder = JournalFolder.ARCHIVED)).size)
        assertEquals(1, JournalHubEngine.filterJournalRecords(hydrated, JournalFolder.TRASH.let { JournalFilterQuery(folder = it) }).size)

        // Privacy summary never leaks prose, counts only active non-archived non-deleted
        val summary = JournalHubEngine.createPrivacyRedactedHomeSummary(hydrated, todayStr = "2026-12-12")
        assertEquals(1, summary.todayCount)
        assertEquals(2, summary.totalActiveCount)
        assertEquals(1, summary.linkedCount)
        assertTrue(summary.hasMoodToday)
    }

    @Test
    fun journalLinksFallbackCleanlyAndLocalDateKeyRespectsTimezone() {
        val state = AppState(
            connectedGoals = listOf(ConnectedGoal(id = "g1", title = "Read 12 Books"))
        )
        val live = JournalHubEngine.resolveLinkLabel(JournalEntityLink("goal", "g1", "Old Title"), state)
        assertTrue(live.exists)
        assertEquals("Read 12 Books", live.resolvedLabel)

        val deleted = JournalHubEngine.resolveLinkLabel(JournalEntityLink("goal", "missing", "Deleted Goal"), state)
        assertFalse(deleted.exists)
        assertTrue(deleted.resolvedLabel.contains("Linked item removed"))

        // 2026-12-12T01:30:00Z = Dec 11 in Los Angeles, Dec 12 in Tokyo
        val epoch = 1797039000000L // 2026-12-12T01:30:00Z
        assertEquals("2026-12-11", JournalHubEngine.toLocalDateKey(epoch, ZoneId.of("America/Los_Angeles")))
        assertEquals("2026-12-12", JournalHubEngine.toLocalDateKey(epoch, ZoneId.of("Asia/Tokyo")))
    }

    @Test
    fun libraryBookAndVideoValidatorsEnforceBoundsAndRejectUnsafeUrls() {
        assertFalse(LibraryResourceEngine.validateCustomBookInput("", 200, 0).ok)
        assertFalse(LibraryResourceEngine.validateCustomBookInput("Atomic Habits", 200, 250).ok)
        assertFalse(LibraryResourceEngine.validateCustomBookInput("Atomic Habits", 200, 0, "javascript:alert(1)").ok)
        assertTrue(LibraryResourceEngine.validateCustomBookInput("Atomic Habits", 320, 40, "https://example.com/habits").ok)

        assertFalse(LibraryResourceEngine.validateReadingSessionInput(20, 10, 100, 15).ok)
        assertFalse(LibraryResourceEngine.validateReadingSessionInput(90, 120, 100, 15).ok)
        assertTrue(LibraryResourceEngine.validateReadingSessionInput(20, 50, 100, 25).ok)

        assertFalse(LibraryResourceEngine.validateMasterclassInput("Talk", "javascript:alert(1)").ok)
        assertTrue(LibraryResourceEngine.validateMasterclassInput("Deep Focus", "https://youtu.be/abc123").ok)

        assertEquals(50, LibraryResourceEngine.calcReadingPercent(100, 200))
        assertEquals(100, LibraryResourceEngine.calcReadingPercent(250, 200))
        assertEquals(50, LibraryResourceEngine.calcReadingPercent(0, 0, listOf(BookChapter("1", read = true), BookChapter("2", read = false))))

        assertFalse(LibraryResourceEngine.validateBookChapterInput("   ").ok)
        assertFalse(LibraryResourceEngine.validateBookChapterInput("Ch\u00001").ok)
        assertTrue(LibraryResourceEngine.validateBookChapterInput("  Chapter 1: Foundations ", "Core idea").ok)
        val builtChapter = LibraryResourceEngine.buildBookChapter(
            index = 1,
            title = "  Chapter 1: Foundations  ",
            summary = "  Build clarity first  ",
            practicalExercise = "  Write 1 rule today  ",
            keyTakeaways = listOf(" Clarity ", " "),
            timestampMs = 1700000000000L
        )
        assertEquals("ch_1700000000000_1", builtChapter.id)
        assertEquals("Chapter 1: Foundations", builtChapter.title)
        assertEquals("Build clarity first", builtChapter.summary)
        assertEquals("Write 1 rule today", builtChapter.practicalExercise)
        assertEquals(listOf("Clarity"), builtChapter.keyTakeaways)
        assertFalse(builtChapter.read)
    }

    @Test
    fun librarySampleRemovalAndVideoProgressTrackingWorkDeterministically() {
        val books = listOf(
            BookResourceItem(id = "book_carnegie", title = "Sample Book"),
            BookResourceItem(id = "bk_custom_1", title = "My Book", isCustom = true)
        )
        assertEquals(listOf("bk_custom_1"), LibraryResourceEngine.removeSeededSampleBooks(books).map { it.id })

        val videos = listOf(
            VideoResourceItem(id = "vid_breathing", title = "Sample Video"),
            VideoResourceItem(id = "vid_custom_1", title = "My Masterclass", durationLabel = "20:00", isCustom = true)
        )
        assertEquals(listOf("vid_custom_1"), LibraryResourceEngine.removeSeededSampleVideos(videos).map { it.id })

        val v = videos[1]
        assertEquals(0, LibraryResourceEngine.computeVideoProgressPercent(v, null))
        assertEquals(
            50,
            LibraryResourceEngine.computeVideoProgressPercent(
                v,
                VideoPlaybackProgress(videoId = v.id, watchedSeconds = 600, durationSeconds = 1200, completed = false)
            )
        )
        assertEquals(
            100,
            LibraryResourceEngine.computeVideoProgressPercent(
                v,
                VideoPlaybackProgress(videoId = v.id, watchedSeconds = 10, durationSeconds = 1200, completed = true)
            )
        )

        val snap = VideoProgressStoreSnapshot(items = mapOf(v.id to VideoPlaybackProgress(v.id, 600, 1200, true, 1234L)))
        val roundTrip = LibraryResourceEngine.deserializeVideoProgressStore(LibraryResourceEngine.serializeVideoProgressStore(snap))
        assertEquals(snap, roundTrip)

        val jSnap = JournalCompanionStoreSnapshot(
            metadataById = mapOf("jr_1" to JournalHubMetadata("jr_1", "Title", JournalEntryType.STUDY_NOTE.id))
        )
        val jRoundTrip = JournalHubEngine.deserializeStoreSnapshot(JournalHubEngine.serializeStoreSnapshot(jSnap))
        assertEquals(jSnap, jRoundTrip)
    }
}
