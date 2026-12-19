package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.CourseStudySession
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.ReadingSessionRecord
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class CourseAndLearningProgressionTest {

    @Test
    fun starterCoursesAndTemplateGeneratorsAreValidAndSampleRemovalWorks() {
        val starters = CourseAndLearningProgressionEngine.starterCourses()
        assertTrue(starters.isNotEmpty())
        assertTrue(starters.any { CourseAndLearningProgressionEngine.isSeededSampleCourse(it) })

        val custom = CourseItem(id = "crs_custom_1", title = "Custom Course", isCustom = true)
        val filtered = CourseAndLearningProgressionEngine.removeSeededSampleCourses(starters + custom)
        assertEquals(listOf(custom), filtered)

        val tplHabit = CourseAndLearningProgressionEngine.buildCourseTemplate("habit_architecture", "2026-12-18")
        assertTrue(tplHabit.isCustom)
        assertEquals("active", tplHabit.status)
        assertTrue(tplHabit.modules.isNotEmpty())
        assertTrue(tplHabit.modules.first().lessons.isNotEmpty())
    }

    @Test
    fun inputValidationCatchesErrorsAndAllowsValidData() {
        val invalidTitle = CourseAndLearningProgressionEngine.validateCourseInput("   ")
        assertFalse(invalidTitle.ok)
        assertNotNull(invalidTitle.error)

        val validCourse = CourseAndLearningProgressionEngine.validateCourseInput(
            title = "Kotlin Multiplatform Mastery",
            externalUrl = "https://kotlinlang.org",
            totalHoursEstimate = 12.5
        )
        assertTrue(validCourse.ok)
        assertEquals("https://kotlinlang.org", validCourse.normalizedUrl)

        val badLesson = CourseAndLearningProgressionEngine.validateLessonInput("Test", 0)
        assertFalse(badLesson.ok)

        val goodLesson = CourseAndLearningProgressionEngine.validateLessonInput("Deep Focus Drill", 25)
        assertTrue(goodLesson.ok)

        val quoteBad = LibraryResourceEngine.validateQuoteInput("")
        assertFalse(quoteBad.ok)

        val quoteGood = LibraryResourceEngine.validateQuoteInput("Simplicity is prerequisite for reliability.")
        assertTrue(quoteGood.ok)
    }

    @Test
    fun progressCalculationsAndVelocityEtaAccuratelyReflectData() {
        val course = CourseItem(
            id = "c1",
            title = "Test Course",
            modules = listOf(
                CourseModule(
                    id = "m1",
                    title = "Mod 1",
                    lessons = listOf(
                        CourseLesson(id = "l1", title = "L1", durationMinutes = 20, completed = true),
                        CourseLesson(id = "l2", title = "L2", durationMinutes = 30, completed = false)
                    )
                )
            )
        )
        val snap = CourseAndLearningProgressionEngine.computeCourseProgress(course)
        assertEquals(2, snap.totalLessons)
        assertEquals(1, snap.completedLessons)
        assertEquals(50, snap.progressPercent)
        assertEquals(50, snap.totalMinutesEstimated)
        assertEquals(30, snap.remainingMinutesEstimated)
        assertEquals("L2", snap.nextLesson?.title)

        val book = BookResourceItem(
            id = "b1",
            title = "Clean Code",
            totalPages = 300,
            pagesRead = 100
        )
        val sessions = listOf(
            ReadingSessionRecord(id = "s1", bookId = "b1", pagesRead = 25, durationMinutes = 30),
            ReadingSessionRecord(id = "s2", bookId = "b1", pagesRead = 25, durationMinutes = 30)
        )
        val eta = CourseAndLearningProgressionEngine.estimateBookFinishEta(book, sessions)
        assertEquals(25, eta.avgPagesPerSession)
        assertEquals(200, eta.remainingPages)
        assertEquals(8, eta.estimatedSessionsLeft)
    }

    @Test
    fun courseLessonToggleCascadeRewardsAndIdempotentlyReverses() {
        val course = CourseItem(
            id = "c1",
            title = "Focus 101",
            status = "active",
            linkedSkillId = "sk_focus",
            modules = listOf(
                CourseModule(
                    id = "m1",
                    title = "Foundation",
                    lessons = listOf(
                        CourseLesson(id = "l1", title = "L1", durationMinutes = 20, completed = false)
                    )
                )
            )
        )
        val skillNode = NodeItem(id = "sk_focus", p = "0", n = "Deep Focus", practiceMinutesTotal = 40)
        val target = MeasurableTarget(id = "tgt_study", title = "Study Minutes", unit = "min", targetValue = 100.0, currentProgress = 0.0)
        val block = TimeBlockTask(id = "tb1", date = "2026-12-18", linkedEntityType = "course_lesson", linkedEntityId = "l1", title = "L1", completed = false)

        val baseState = AppState(
            coins = 10,
            nodes = listOf(skillNode),
            measurableTargets = listOf(target),
            timeBlocks = listOf(block),
            courses = listOf(course.copy(linkedTargetId = target.id))
        )

        // 1. Toggle ON
        val resOn = CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
            state = baseState,
            courseId = "c1",
            lessonId = "l1",
            todayStr = "2026-12-18",
            nowMs = 1000L
        )
        assertTrue(resOn.xpDelta > 0)
        assertTrue(resOn.coinsDelta > 0)
        val stateOn = resOn.nextState
        val updatedCourse = stateOn.courses?.first { it.id == "c1" }
        assertNotNull(updatedCourse)
        assertTrue(updatedCourse?.modules?.first()?.lessons?.first()?.completed == true)
        assertEquals(20, updatedCourse?.studyMinutesLogged)
        assertEquals(60, stateOn.nodes.first { it.id == "sk_focus" }.practiceMinutesTotal)
        assertEquals(20.0, stateOn.measurableTargets.first { it.id == "tgt_study" }.currentProgress, 0.01)
        assertTrue(stateOn.timeBlocks?.first { it.id == "tb1" }?.completed == true)
        assertEquals(1, stateOn.courseSessions.orEmpty().size)

        // 2. Toggle OFF (reversal)
        val resOff = CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
            state = stateOn,
            courseId = "c1",
            lessonId = "l1",
            todayStr = "2026-12-18",
            nowMs = 2000L
        )
        val stateOff = resOff.nextState
        assertFalse(stateOff.courses?.first()?.modules?.first()?.lessons?.first()?.completed == true)
    }

    @Test
    fun syllabusToRoadmapAndRecallCardExtractionWorkSeamlessly() {
        val course = CourseItem(
            id = "c1",
            title = "Algorithms In Depth",
            subtitle = "Master data structures and graphs.",
            modules = listOf(
                CourseModule(
                    id = "m1",
                    title = "Trees & Graphs",
                    lessons = listOf(
                        CourseLesson(id = "l1", title = "Binary Trees", keyConcept = "Recursive sub-trees", durationMinutes = 30)
                    )
                )
            )
        )
        val baseState = AppState(courses = listOf(course))

        // Convert syllabus to roadmap
        val rmapRes = CourseAndLearningProgressionEngine.convertCourseSyllabusToRoadmap(
            state = baseState,
            courseId = "c1",
            todayStr = "2026-12-18",
            nowMs = 1000L
        )
        val stateWithRoadmap = rmapRes.nextState
        assertEquals(1, stateWithRoadmap.roadmapGoals.size)
        assertEquals(1, stateWithRoadmap.roadmapSteps.size)
        assertEquals("Binary Trees", stateWithRoadmap.roadmapSteps.first().title)

        // Extract recall card
        val recallRes = CourseAndLearningProgressionEngine.extractRecallCardFromCourseLesson(
            state = stateWithRoadmap,
            courseId = "c1",
            lessonId = "l1",
            todayStr = "2026-12-18",
            nowMs = 1001L
        )
        val stateWithRecall = recallRes.nextState
        assertEquals(1, stateWithRecall.learnedItems.orEmpty().size)
        assertEquals("Binary Trees", stateWithRecall.learnedItems.orEmpty().first().title)
        assertTrue(stateWithRecall.learnedItems.orEmpty().first().takeaway.contains("Recursive"))
    }

    @Test
    fun deleteCourseAndCascadeCleansDanglingReferences() {
        val course = CourseItem(id = "crs_1", title = "C++ Mastery")
        val block = TimeBlockTask(id = "tb1", linkedEntityType = "course", linkedEntityId = "crs_1", title = "Study C++")
        val state = AppState(
            courses = listOf(course),
            timeBlocks = listOf(block)
        )
        val cleaned = EntityRelationEngine.deleteCourseAndCascade(state, "crs_1")
        assertTrue(cleaned.courses.orEmpty().isEmpty())
        assertEquals("standalone", cleaned.timeBlocks?.first()?.linkedEntityType)
    }

    @Test
    fun libraryResourceEngineQuotesCanBeAddedAndRemoved() {
        val book = BookResourceItem(id = "b1", title = "Atomic Habits")
        val withQuote = LibraryResourceEngine.addQuoteToBook(book, "You do not rise to the level of your goals.")
        assertEquals(1, withQuote.favoriteQuotes.orEmpty().size)

        val withoutQuote = LibraryResourceEngine.removeQuoteFromBook(withQuote, 0)
        assertTrue(withoutQuote.favoriteQuotes.orEmpty().isEmpty())
    }

    @Test
    fun appStateWithCoursesSerializesAndRoundTripsCleanly() {
        val course = CourseItem(
            id = "c_roundtrip",
            title = "Mindful Writing",
            tags = listOf("Writing", "Focus")
        )
        val original = AppState(courses = listOf(course))
        val encoded = SanctuaryJson.encodeToString(AppState.serializer(), original)
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertEquals(1, decoded.courses.orEmpty().size)
        assertEquals("Mindful Writing", decoded.courses.orEmpty().first().title)
    }

    @Test
    fun todayCrossHubActionsSurfacesQueuedCourseNextLesson() {
        val course = CourseItem(
            id = "c_today",
            title = "Systems Design",
            status = "active",
            inStudyQueue = true,
            modules = listOf(
                CourseModule(
                    id = "m1",
                    title = "Core",
                    lessons = listOf(
                        CourseLesson(id = "l1", title = "Partitioning Basics", durationMinutes = 25, completed = false)
                    )
                )
            )
        )
        val actions = CrossHubSynergyEngine.computeTodayCrossHubActions(
            state = AppState(courses = listOf(course)),
            todayStr = "2026-12-18"
        )
        val courseAction = actions.firstOrNull { it.routeKind == "course" }
        assertNotNull(courseAction)
        assertTrue(courseAction!!.title.contains("Partitioning Basics"))
    }

    @Test
    fun timeBlockCompletionCascadesBackIntoCourseLesson() {
        val course = CourseItem(
            id = "c_tb",
            title = "Deep Focus",
            status = "active",
            modules = listOf(
                CourseModule(
                    id = "m1",
                    title = "Module 1",
                    lessons = listOf(
                        CourseLesson(id = "l_tb", title = "Attention Reset", durationMinutes = 20, completed = false)
                    )
                )
            )
        )
        val block = TimeBlockTask(
            id = "tb_course_1",
            date = "2026-12-18",
            title = "Study: Attention Reset",
            linkedEntityType = "course_lesson",
            linkedEntityId = "l_tb",
            actualDurationMinutes = 20,
            completed = true
        )
        val base = AppState(courses = listOf(course), timeBlocks = listOf(block))
        val cascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(
            state = base,
            block = block,
            todayStr = "2026-12-18",
            nowMs = 5_000L
        )
        val updatedLesson = cascade.nextState.courses.orEmpty().first().modules.first().lessons.first()
        assertTrue(updatedLesson.completed)
        assertTrue(cascade.triggeredLinks.any { it.contains("Course:") })
    }

    @Test
    fun pillarRadarReflectsCourseStudySessionsAndJournalResolvesCourseLinks() {
        val fixedClock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneOffset.UTC)
        val course = CourseItem(id = "c_rad", title = "Applied Logic", status = "active")
        val session = CourseStudySession(
            id = "cs_1",
            courseId = "c_rad",
            courseTitle = "Applied Logic",
            date = "2026-12-18",
            durationMinutes = 35
        )
        val state = AppState(courses = listOf(course), courseSessions = listOf(session))
        val radar = AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(state, days = 30, clock = fixedClock)
        val learnDim = radar.dimensions.first { it.key == "learn" }
        assertTrue(learnDim.score > 0)
        assertTrue(learnDim.details.contains("1 lessons (35m)"))

        val resolved = JournalHubEngine.resolveLinkLabel(
            link = JournalEntityLink(targetType = "course", targetId = "c_rad", labelSnapshot = "Applied Logic"),
            state = state
        )
        assertTrue(resolved.exists)
        assertEquals("Applied Logic", resolved.resolvedLabel)
    }
}
