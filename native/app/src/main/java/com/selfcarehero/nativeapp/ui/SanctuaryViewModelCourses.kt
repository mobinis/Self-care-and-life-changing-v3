package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import kotlin.math.max

fun SanctuaryViewModel.createCustomCourse(
    title: String,
    subtitle: String = "",
    providerOrInstructor: String = "",
    category: String = "Personal Growth",
    difficulty: String = "foundations",
    totalHoursEstimate: Double = 2.0,
    externalUrl: String = "",
    linkedSkillId: String? = null,
    inStudyQueue: Boolean = true,
    firstModuleTitle: String = "",
    firstLessonTitle: String = "",
    firstLessonDurationMinutes: Int = 25
) {
    val check = CourseAndLearningProgressionEngine.validateCourseInput(
        title = title,
        externalUrl = externalUrl,
        totalHoursEstimate = totalHoursEstimate
    )
    if (!check.ok) {
        showToast(check.error ?: "Enter a valid course title.")
        return
    }
    val now = System.currentTimeMillis()
    val cleanTitle = title.trim()
    val cleanMod = firstModuleTitle.trim()
    val cleanLesson = firstLessonTitle.trim()
    val courseId = DateTimeUtils.nextUniqueId("crs", now)
    val initialModules = if (cleanMod.isNotEmpty() || cleanLesson.isNotEmpty()) {
        val modId = "${courseId}_m1"
        val lessons = if (cleanLesson.isNotEmpty()) {
            listOf(
                CourseLesson(
                    id = "${modId}_l1",
                    moduleId = modId,
                    title = cleanLesson,
                    durationMinutes = firstLessonDurationMinutes.coerceIn(5, 300),
                    lessonType = "reading",
                    order = 0
                )
            )
        } else emptyList()
        listOf(
            CourseModule(
                id = modId,
                title = cleanMod.ifEmpty { "Module 1: Foundations" },
                order = 0,
                lessons = lessons
            )
        )
    } else {
        emptyList()
    }

    val safeDifficulty = difficulty.lowercase().takeIf { it in setOf("foundations", "intermediate", "advanced") } ?: "foundations"
    val course = CourseItem(
        id = courseId,
        title = cleanTitle,
        subtitle = subtitle.trim(),
        providerOrInstructor = providerOrInstructor.trim(),
        category = category.trim().ifEmpty { "Personal Growth" },
        icon = "🎓",
        status = if (inStudyQueue) "active" else "planned",
        difficulty = safeDifficulty,
        externalUrl = check.normalizedUrl,
        linkedSkillId = linkedSkillId?.takeIf { it.isNotBlank() },
        modules = initialModules,
        totalHoursEstimate = totalHoursEstimate.coerceIn(0.0, 2000.0),
        inStudyQueue = inStudyQueue,
        isCustom = true,
        createdAt = now,
        updatedAt = now
    )
    updateState(toast = "Added course '$cleanTitle'") { s ->
        s.copy(courses = listOf(course) + s.courses.orEmpty())
    }
}

fun SanctuaryViewModel.updateCourseStatus(courseId: String, status: String) {
    val normalized = status.lowercase().takeIf { it in setOf("planned", "active", "paused", "completed") } ?: return
    val now = System.currentTimeMillis()
    updateState(toast = "Updated course status to ${normalized.replaceFirstChar { it.uppercase() }}") { s ->
        s.copy(
            courses = s.courses.orEmpty().map { c ->
                if (c.id == courseId) c.copy(status = normalized, updatedAt = now) else c
            }
        )
    }
}

fun SanctuaryViewModel.toggleCourseStudyQueue(courseId: String) {
    val target = appState.value.courses.orEmpty().firstOrNull { it.id == courseId } ?: return
    val nextQueued = !target.inStudyQueue
    val now = System.currentTimeMillis()
    updateState(
        toast = if (nextQueued) "Added '${target.title}' to Study Queue" else "Removed '${target.title}' from Study Queue"
    ) { s ->
        s.copy(
            courses = s.courses.orEmpty().map { c ->
                if (c.id == courseId) {
                    c.copy(
                        inStudyQueue = nextQueued,
                        status = if (nextQueued && c.status == "planned") "active" else c.status,
                        updatedAt = now
                    )
                } else c
            }
        )
    }
}

fun SanctuaryViewModel.toggleCourseFavorite(courseId: String) {
    val now = System.currentTimeMillis()
    updateState { s ->
        s.copy(
            courses = s.courses.orEmpty().map { c ->
                if (c.id == courseId) c.copy(isFavorite = !c.isFavorite, updatedAt = now) else c
            }
        )
    }
}

fun SanctuaryViewModel.addCourseModule(
    courseId: String,
    title: String,
    summary: String = ""
) {
    val check = CourseAndLearningProgressionEngine.validateModuleInput(title)
    if (!check.ok) {
        showToast(check.error ?: "Enter a module title.")
        return
    }
    val now = System.currentTimeMillis()
    val cleanTitle = title.trim()
    val cleanSummary = summary.trim()
    updateState(toast = "Added module '$cleanTitle'") { s ->
        s.copy(
            courses = s.courses.orEmpty().map { c ->
                if (c.id == courseId) {
                    val mod = CourseModule(
                        id = DateTimeUtils.nextUniqueId("cmod", now),
                        title = cleanTitle,
                        summary = cleanSummary,
                        order = c.modules.size,
                        lessons = emptyList()
                    )
                    c.copy(modules = c.modules + mod, updatedAt = now)
                } else c
            }
        )
    }
}

fun SanctuaryViewModel.addCourseLesson(
    courseId: String,
    moduleId: String?,
    title: String,
    durationMinutes: Int = 20,
    lessonType: String = "video",
    keyConcept: String = "",
    practicalExercise: String = "",
    resourceUrl: String = ""
) {
    val check = CourseAndLearningProgressionEngine.validateLessonInput(title, durationMinutes, resourceUrl)
    if (!check.ok) {
        showToast(check.error ?: "Enter a valid lesson.")
        return
    }
    val now = System.currentTimeMillis()
    val cleanTitle = title.trim()
    val safeType = lessonType.lowercase().takeIf { it in setOf("video", "reading", "practice", "project", "quiz") } ?: "video"
    updateState(toast = "Added lesson '$cleanTitle'") { s ->
        s.copy(
            courses = s.courses.orEmpty().map { c ->
                if (c.id == courseId) {
                    val targetModId = moduleId?.takeIf { mid -> c.modules.any { it.id == mid } }
                        ?: c.modules.firstOrNull()?.id
                        ?: DateTimeUtils.nextUniqueId("cmod", now)
                    val baseModules = if (c.modules.any { it.id == targetModId }) {
                        c.modules
                    } else {
                        c.modules + CourseModule(id = targetModId, title = "Module 1: Core Curriculum", order = 0)
                    }
                    val updatedModules = baseModules.map { m ->
                        if (m.id == targetModId) {
                            val lesson = CourseLesson(
                                id = DateTimeUtils.nextUniqueId("cles", now),
                                moduleId = m.id,
                                title = cleanTitle,
                                durationMinutes = max(1, durationMinutes),
                                lessonType = safeType,
                                resourceUrl = check.normalizedUrl,
                                keyConcept = keyConcept.trim(),
                                practicalExercise = practicalExercise.trim(),
                                order = m.lessons.size
                            )
                            m.copy(lessons = m.lessons + lesson)
                        } else m
                    }
                    c.copy(modules = updatedModules, updatedAt = now)
                } else c
            }
        )
    }
}

fun SanctuaryViewModel.toggleCourseLesson(courseId: String, lessonId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val course = s.courses.orEmpty().firstOrNull { it.id == courseId } ?: return@updateStateWithRipple null
        val cascade = CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
            state = s,
            courseId = courseId,
            lessonId = lessonId,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Course Lesson: ${course.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.logCourseStudySession(
    courseId: String,
    lessonId: String? = null,
    durationMinutes: Int,
    notes: String? = null,
    recallSummary: String? = null,
    confidenceRating: Int? = null,
    markLessonComplete: Boolean = false,
    saveToRecallCards: Boolean = false
) {
    val check = CourseAndLearningProgressionEngine.validateCourseSessionInput(durationMinutes)
    if (!check.ok) {
        showToast(check.error ?: "Enter a valid study duration.")
        return
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val course = s.courses.orEmpty().firstOrNull { it.id == courseId } ?: return@updateStateWithRipple null
        val cascade = CourseAndLearningProgressionEngine.applyCourseStudySessionCascade(
            state = s,
            courseId = courseId,
            lessonId = lessonId,
            durationMinutes = durationMinutes,
            notes = notes,
            recallSummary = recallSummary,
            confidenceRating = confidenceRating,
            markLessonComplete = markLessonComplete,
            saveToRecallCards = saveToRecallCards,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Study Session: ${course.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.applyCourseTemplate(templateKey: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val created = CourseAndLearningProgressionEngine.buildCourseTemplate(templateKey, today, now)
    if (appState.value.courses.orEmpty().any { it.title.equals(created.title, ignoreCase = true) }) {
        showToast("'${created.title}' is already in your library.")
        return
    }
    updateState(toast = "Added course '${created.title}'") { s ->
        if (s.courses.orEmpty().any { it.title.equals(created.title, ignoreCase = true) }) {
            s
        } else {
            s.copy(courses = listOf(created) + s.courses.orEmpty())
        }
    }
}

fun SanctuaryViewModel.convertCourseSyllabusToRoadmap(courseId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val existingCourse = appState.value.courses.orEmpty().firstOrNull { it.id == courseId } ?: return
    val existingGoalId = existingCourse.linkedRoadmapGoalId
    if (!existingGoalId.isNullOrBlank() && appState.value.roadmapGoals.any { it.id == existingGoalId }) {
        showToast("Course syllabus is already synced with Roadmap.")
        return
    }
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = CourseAndLearningProgressionEngine.convertCourseSyllabusToRoadmap(s, courseId, today, now)
        if (cascade.triggeredLinks.isEmpty()) return@updateStateWithRipple null
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Syllabus to Roadmap: ${existingCourse.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "roadmap"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.extractRecallCardFromCourseLesson(courseId: String, lessonId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val course = appState.value.courses.orEmpty().firstOrNull { it.id == courseId } ?: return
    val lesson = course.modules.flatMap { it.lessons }.firstOrNull { it.id == lessonId } ?: return
    if (lesson.recallCardCreated && appState.value.learnedItems.orEmpty().any {
            it.title.equals(lesson.title, ignoreCase = true) && it.sourceTitle.equals(course.title, ignoreCase = true)
        }
    ) {
        showToast("Memory card already exists for '${lesson.title}'.")
        return
    }
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = CourseAndLearningProgressionEngine.extractRecallCardFromCourseLesson(s, courseId, lessonId, today, now)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Extract Memory Card: ${lesson.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "recall"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.scheduleLearningTimeBlock(
    entityType: String,
    entityId: String,
    durationMinutes: Int? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(rescheduleAlarms = true, nowMs = now) { s ->
        val cascade = CourseAndLearningProgressionEngine.scheduleNextLearningTimeBlock(
            state = s,
            entityType = entityType,
            entityId = entityId,
            durationMinutes = durationMinutes,
            todayStr = today,
            nowMs = now
        )
        if (cascade.triggeredLinks.isEmpty()) return@updateStateWithRipple null
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Schedule Study Block",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "timeblocking"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.deleteCustomCourse(courseId: String) {
    val target = appState.value.courses.orEmpty().firstOrNull { it.id == courseId } ?: return
    if (CourseAndLearningProgressionEngine.isSeededSampleCourse(target)) {
        showToast("Starter sample courses can be removed via 'Remove Samples'.")
        return
    }
    val now = System.currentTimeMillis()
    updateState(toast = "Removed course '${target.title}'") { s ->
        EntityRelationEngine.deleteCourseAndCascade(s, courseId, now)
    }
}

fun SanctuaryViewModel.removeSampleCourses() {
    updateState(toast = "Removed starter sample courses") { s ->
        s.copy(courses = CourseAndLearningProgressionEngine.removeSeededSampleCourses(s.courses.orEmpty()))
    }
}

fun SanctuaryViewModel.toggleBookStudyQueue(bookId: String) {
    val target = appState.value.bookResources.firstOrNull { it.id == bookId } ?: return
    val nextQueued = !target.inStudyQueue
    updateState(
        toast = if (nextQueued) "Added '${target.title}' to Study Queue" else "Removed '${target.title}' from Study Queue"
    ) { s ->
        s.copy(
            bookResources = s.bookResources.map { b ->
                if (b.id == bookId) b.copy(inStudyQueue = nextQueued) else b
            }
        )
    }
}

fun SanctuaryViewModel.toggleVideoStudyQueue(videoId: String) {
    val target = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
    val nextQueued = !target.inStudyQueue
    updateState(
        toast = if (nextQueued) "Added '${target.title}' to Study Queue" else "Removed '${target.title}' from Study Queue"
    ) { s ->
        s.copy(
            videoResources = s.videoResources.map { v ->
                if (v.id == videoId) v.copy(inStudyQueue = nextQueued) else v
            }
        )
    }
}

fun SanctuaryViewModel.addBookQuote(bookId: String, quote: String) {
    val check = LibraryResourceEngine.validateQuoteInput(quote)
    if (!check.ok) {
        showToast(check.error ?: "Enter a quote first.")
        return
    }
    updateState(toast = "Saved quote highlight") { s ->
        s.copy(
            bookResources = s.bookResources.map { b ->
                if (b.id == bookId) LibraryResourceEngine.addQuoteToBook(b, quote) else b
            }
        )
    }
}

fun SanctuaryViewModel.removeBookQuote(bookId: String, quoteIndex: Int) {
    updateState(toast = "Removed quote") { s ->
        s.copy(
            bookResources = s.bookResources.map { b ->
                if (b.id == bookId) LibraryResourceEngine.removeQuoteFromBook(b, quoteIndex) else b
            }
        )
    }
}
