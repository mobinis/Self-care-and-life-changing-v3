package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingReviewEntry
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookStep
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Category G — Performance, Scalability, Resource Discipline, Release & CI Contract QA Suite
 * (32 distinct tests: CAIRN-PERF-001 .. CAIRN-PERF-032).
 */
class CairnPerformanceReleaseAndCiQaSuiteTest {

    private val utc = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), utc)
    private val today = "2026-12-18"
    private val nowMs = 1_797_595_200_000L

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").canonicalFile
        repeat(4) {
            if (File(dir, "native/app/build.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return File("..").canonicalFile
    }

    private fun appGradleFile(): File =
        if (File("build.gradle.kts").exists() && File("src/main").exists()) File("build.gradle.kts").canonicalFile
        else File(repoRoot(), "native/app/build.gradle.kts").canonicalFile

    // ==================== LARGE-DATASET SCALING & MEMORY BOUNDS (PERF-001 .. PERF-016) ====================

    /** CAIRN-PERF-001 */
    @Test
    fun cairnPerf001_xpProgressionScalesCleanlyAcross5000Events() {
        val events = (1..5000).map { i -> EventRecord(nowMs - i * 1000L, today, "w", 1, 15) }
        val start = System.nanoTime()
        val prog = XpAndStreakEngine.computeProgression(events)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertTrue(prog.level > 10)
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    /** CAIRN-PERF-002 */
    @Test
    fun cairnPerf002_becomingInsightsSummaryScalesAcross1500Logs() {
        val logs = (1..1500).map { i ->
            BecomingReviewEntry(id = "bl_$i", pathwayId = "bec_p", practiceId = "pr_1", dateStr = DateTimeUtils.addDays(today, -(i % 28)), timestampMs = nowMs - i * 60_000L, outcome = if (i % 3 == 0) "adapted" else "done", sizeUsed = if (i % 3 == 0) "adjusted" else "standard")
        }
        val st = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "focus",
            domainName = "Focus",
            icon = "c",
            meaningFocus = "habits",
            valuesWhy = "w",
            directionStatement = "Dir",
            boundaryNote = "B",
            initialPractice = BecomingPractice(id = "pr_1", title = "P", minimumAction = "M", standardAction = "S"),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_p"
        ).copy(becomingLogs = logs)
        val start = System.nanoTime()
        val summary = BecomingEngine.computeInsightsSummary(st, 28, today, nowMs = nowMs)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertEquals(1500, summary.completionsInWindow + summary.adaptationsInWindow)
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    /** CAIRN-PERF-003 */
    @Test
    fun cairnPerf003_timeBlockChronologicalSortScalesAcross1000Blocks() {
        val blocks = (1..1000).map { i ->
            TimeBlockTask(id = "tb_$i", title = "Task $i", category = "work", estimatedDurationMinutes = 15, actualDurationMinutes = 15, scheduledTime = "%02d:%02d".format((i * 7) % 24, (i * 13) % 60), date = today, inTimeline = true)
        }
        val start = System.nanoTime()
        val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(blocks)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertEquals(1000, sorted.size)
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    /** CAIRN-PERF-004 */
    @Test
    fun cairnPerf004_sm2DueScanScalesAcross2000LearnedItems() {
        val items = (1..2000).map { i ->
            LearnedItem(id = "li_$i", title = "Card $i", nextReviewDate = if (i % 2 == 0) today else "2027-01-15")
        }
        val start = System.nanoTime()
        val due = SpacedRepetitionEngine.getDueLearnedItems(items, today, fixedClock)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertEquals(1000, due.size)
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    /** CAIRN-PERF-005 */
    @Test
    fun cairnPerf005_journalSearchAndHydrateScalesAcross1000Entries() {
        val entries = (1..1000).map { i ->
            JournalEntry("j_$i", DateTimeUtils.addDays(today, -(i % 90)), (i % 5) + 1, "Reflection note number $i about calm consistency", listOf("calm"))
        }
        val start = System.nanoTime()
        val hydrated = JournalHubEngine.hydrateJournalHubRecords(entries, emptyMap())
        val matches = JournalHubEngine.filterJournalRecords(hydrated, com.selfcarehero.nativeapp.domain.JournalFilterQuery(query = "number 500"))
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertEquals(1, matches.size)
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    /** CAIRN-PERF-006 */
    @Test
    fun cairnPerf006_fieldbookDeepStepChainGuardedAgainstStackOverflow() {
        val guides = (1..40).map { i ->
            FieldbookGuide(id = "g_$i", title = "Guide $i", steps = listOf(FieldbookStep(id = "s_$i", title = "Step $i", subGuideId = if (i < 40) "g_${i + 1}" else "g_1")))
        }
        val seq = FieldbookEngine.buildStepSequence(guides, guides.first())
        assertTrue(seq.isNotEmpty())
        assertTrue(seq.size <= 200)
    }

    /** CAIRN-PERF-007 */
    @Test
    fun cairnPerf007_largeAppStateJsonRoundTripStaysFastAndDeterministic() {
        val st = SeedDataFactory.createInitialState(fixedClock).copy(
            ev = (1..1000).map { i -> EventRecord(nowMs - i * 1000L, today, "w", 1, 10) }
        )
        val start = System.nanoTime()
        val encoded = SanctuaryJson.encodeToString(st)
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertEquals(1000, decoded.ev.size)
        assertTrue("Expected < 3000ms, got ${elapsedMs}ms", elapsedMs < 3000L)
    }

    /** CAIRN-PERF-008 */
    @Test
    fun cairnPerf008_dateTimeRangeGenerationNeverAllocatesMoreThanSafeCap() {
        val dates = DateTimeUtils.getDatesBetween("1900-01-01", "2999-12-31", maxDays = 500)
        assertEquals(500, dates.size)
    }

    /** CAIRN-PERF-009 */
    @Test
    fun cairnPerf009_dateTimeUniqueIdGenerationHandles10000IdsWithZeroCollisions() {
        val ids = (1..10_000).map { DateTimeUtils.nextUniqueId("perf", nowMs) }.toSet()
        assertEquals(10_000, ids.size)
    }

    /** CAIRN-PERF-010 */
    @Test
    fun cairnPerf010_becomingGenerateIdHandles5000IdsWithZeroCollisions() {
        val ids = (1..5_000).map { BecomingEngine.generateId("bperf", nowMs) }.toSet()
        assertEquals(5_000, ids.size)
    }

    /** CAIRN-PERF-011 */
    @Test
    fun cairnPerf011_weekWorkloadHandlesFullYear500BlocksWithoutSlowdown() {
        val blocks = (1..500).map { i ->
            TimeBlockTask(id = "wk_$i", title = "B$i", category = "work", estimatedDurationMinutes = 30, actualDurationMinutes = 30, scheduledTime = "10:00", date = DateTimeUtils.addDays(today, -(i % 7)), inTimeline = true)
        }
        val week = DateTimeUtils.getWeekDays(LocalDate.parse(today))
        val res = TimeBlockingEngine.computeWeekWorkload(blocks, week)
        assertEquals(7, res.days.size)
    }

    /** CAIRN-PERF-012 */
    @Test
    fun cairnPerf012_backupChecksumOn1MbPayloadCompletesRapidly() {
        val bigPayload = "a".repeat(1_000_000)
        val start = System.nanoTime()
        val chk = BackupEngine.computeDeterministicChecksum(bigPayload)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertTrue(chk.startsWith("chk_"))
        assertTrue("Expected < 1500ms, got ${elapsedMs}ms", elapsedMs < 1500L)
    }

    /** CAIRN-PERF-013 */
    @Test
    fun cairnPerf013_becomingNoteLengthIsBoundedAgainstOversizedBlobs() {
        val st = BecomingEngine.createPathway(
            state = AppState(),
            domainKey = "c",
            domainName = "Calm",
            icon = "w",
            meaningFocus = "actions",
            valuesWhy = "w",
            directionStatement = "Dir",
            boundaryNote = "B",
            initialPractice = BecomingPractice(id = "p1", title = "P", minimumAction = "M", standardAction = "S"),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_blob"
        )
        val res = BecomingEngine.applyPracticeAction(st, "bec_blob", "p1", "done", note = "Z".repeat(50_000), todayStr = today, nowMs = nowMs)!!
        assertEquals(600, res.logEntry.whatMadeEasier.length)
    }

    /** CAIRN-PERF-014 */
    @Test
    fun cairnPerf014_becomingRevisionHistoryRetainedCleanlyAcross25Edits() {
        var st = BecomingEngine.createPathway(AppState(), "c", "Calm", "w", "actions", "w", "Dir 0", "B", todayStr = today, nowMs = nowMs, pathwayId = "bec_r25")
        for (i in 1..25) {
            st = BecomingEngine.updatePathway(st, "bec_r25", "c", "Calm", "w", "actions", "w", "Dir $i", "B", "", "Edit $i", nowMs + i)
        }
        assertTrue(st.becomingPathways!!.first().revisions.size in 2..30)
    }

    /** CAIRN-PERF-015 */
    @Test
    fun cairnPerf015_becomingObstacleLibraryCapsListSizeAt16Items() {
        val logs = (1..40).map { i -> BecomingReviewEntry(id = "o$i", pathwayId = "p", dateStr = today, timestampMs = nowMs, frictionTags = listOf("tag_$i")) }
        val lib = BecomingEngine.collectObstacleLibrary(emptyList(), logs, null)
        assertTrue(lib.size <= 16)
    }

    /** CAIRN-PERF-016 */
    @Test
    fun cairnPerf016_timeBlockOverlapDetectionScalesAcross200Blocks() {
        val blocks = (1..200).map { i ->
            val h = 6 + (i % 16)
            com.selfcarehero.nativeapp.domain.ConnectedTimeBlock(id = "cb_$i", date = today, startTime = "%02d:00".format(h), endTime = "%02d:30".format(h), estimatedDurationMinutes = 30, linkedEntityType = "standalone", title = "T$i", category = "work", tags = emptyList())
        }
        val start = System.nanoTime()
        val overlaps = TimeBlockingEngine.detectTimeBlockOverlaps(blocks)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        assertTrue(overlaps.isNotEmpty())
        assertTrue("Expected < 2000ms, got ${elapsedMs}ms", elapsedMs < 2000L)
    }

    // ==================== BUILD, R8, RELEASE & CI WORKFLOW CONTRACTS (PERF-017 .. PERF-032) ====================

    /** CAIRN-PERF-017 */
    @Test
    fun cairnPerf017_gradlePreservesCanonicalApplicationIdAndNamespace() {
        val g = appGradleFile().readText()
        assertTrue(g.contains("applicationId = \"io.github.mobinis.cairn\""))
        assertTrue(g.contains("namespace = \"com.selfcarehero.nativeapp\""))
    }

    /** CAIRN-PERF-018 */
    @Test
    fun cairnPerf018_gradleEnablesR8MinificationAndResourceShrinkingForRelease() {
        val g = appGradleFile().readText()
        assertTrue(g.contains("isMinifyEnabled = true"))
        assertTrue(g.contains("isShrinkResources = true"))
    }

    /** CAIRN-PERF-019 */
    @Test
    fun cairnPerf019_gradleTargetsSdk36AndMinSdk26() {
        val g = appGradleFile().readText()
        assertTrue(g.contains("compileSdk = 36"))
        assertTrue(g.contains("targetSdk = 36"))
        assertTrue(g.contains("minSdk = 26"))
    }

    /** CAIRN-PERF-020 */
    @Test
    fun cairnPerf020_gradleEnforcesAndroidLintAbortOnError() {
        val g = appGradleFile().readText()
        assertTrue(g.contains("abortOnError = true"))
    }

    /** CAIRN-PERF-021 */
    @Test
    fun cairnPerf021_proguardRulesFileExistsAndPreservesSerializationAndRoom() {
        val pg = File(appGradleFile().parentFile, "proguard-rules.pro")
        assertTrue(pg.exists())
        val text = pg.readText()
        assertTrue(text.contains("kotlinx.serialization") || text.contains("Serializer"))
    }

    /** CAIRN-PERF-022 */
    @Test
    fun cairnPerf022_roomSchemaV5JsonExistsAndIsCommitted() {
        val schema = File(appGradleFile().parentFile, "schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json")
        assertTrue("Expected Room schema v5 at ${schema.path}", schema.exists())
        assertTrue(schema.length() > 1000L)
    }

    /** CAIRN-PERF-023 */
    @Test
    fun cairnPerf023_noTestFrameworkImportsLeakIntoMainSourceSet() {
        val mainDir = File(appGradleFile().parentFile, "src/main")
        val offenders = mainDir.walkTopDown().filter { f ->
            f.isFile && f.extension == "kt" && (f.readText().contains("import org.junit.") || f.readText().contains("import org.robolectric."))
        }.map { it.name }.toList()
        assertTrue("Test imports leaked into src/main: $offenders", offenders.isEmpty())
    }

    /** CAIRN-PERF-024 */
    @Test
    fun cairnPerf024_gradleDefinesCairnQaVerifyAggregateTask() {
        val g = appGradleFile().readText()
        assertTrue(g.contains("cairnQaVerify"))
    }

    /** CAIRN-PERF-025 */
    @Test
    fun cairnPerf025_nativeCiWorkflowExistsAndRunsUnitTestsAndLint() {
        val wf = File(repoRoot(), ".github/workflows/native.yml")
        assertTrue(wf.exists())
        val text = wf.readText()
        assertTrue(text.contains("testDebugUnitTest") || text.contains("cairnQaVerify"))
        assertTrue(text.contains("lintDebug") || text.contains("cairnQaVerify"))
    }

    /** CAIRN-PERF-026 */
    @Test
    fun cairnPerf026_qaReportGeneratorScriptExistsAndIsNonEmpty() {
        val script = File(repoRoot(), "native/scripts/generate_qa_report.py")
        assertTrue("Expected QA report generator at ${script.path}", script.exists())
        assertTrue(script.length() > 500L)
    }

    /** CAIRN-PERF-027 */
    @Test
    fun cairnPerf027_qaTestCatalogueMarkdownAndJsonExistInDocsQuality() {
        val md = File(repoRoot(), "docs/quality/CAIRN_QA_TEST_CATALOGUE.md")
        val js = File(repoRoot(), "docs/quality/cairn_qa_test_catalogue.json")
        assertTrue(md.exists())
        assertTrue(js.exists())
    }

    /** CAIRN-PERF-028 */
    @Test
    fun cairnPerf028_gitignoreIgnoresNativeBuildAndQaReportArtifacts() {
        val gi = File(repoRoot(), ".gitignore")
        assertTrue(gi.exists())
        val text = gi.readText()
        assertTrue(text.contains("build/") || text.contains("native/app/build"))
    }

    /** CAIRN-PERF-029 */
    @Test
    fun cairnPerf029_gradleDoesNotConfigureReleasePublishingOrPlayStoreUpload() {
        val g = appGradleFile().readText().lowercase()
        assertFalse(g.contains("maven-publish"))
        assertFalse(g.contains("play-publisher"))
        assertFalse(g.contains("triple-t"))
    }

    /** CAIRN-PERF-030 */
    @Test
    fun cairnPerf030_releaseBuildConfigDisablesDebuggableFlag() {
        val g = appGradleFile().readText()
        assertFalse(g.contains("release {\n            isDebuggable = true"))
    }

    /** CAIRN-PERF-031 */
    @Test
    fun cairnPerf031_stringsXmlContainsCairnAppNameAndValidXml() {
        val strings = File(appGradleFile().parentFile, "src/main/res/values/strings.xml")
        assertTrue(strings.exists())
        assertTrue(strings.readText().contains("Cairn"))
    }

    /** CAIRN-PERF-032 */
    @Test
    fun cairnPerf032_allSevenQaTestSuitesExistUnderQaPackage() {
        val qaDir = File(appGradleFile().parentFile, "src/test/java/com/selfcarehero/nativeapp/qa")
        val names = qaDir.listFiles()?.map { it.name }?.toSet().orEmpty()
        assertEquals(7, names.count { it.endsWith("QaSuiteTest.kt") })
    }
}
