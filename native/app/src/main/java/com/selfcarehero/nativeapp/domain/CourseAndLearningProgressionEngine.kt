package com.selfcarehero.nativeapp.domain

import java.time.Instant
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

data class CourseProgressSnapshot(
    val courseId: String,
    val totalLessons: Int,
    val completedLessons: Int,
    val progressPercent: Int,
    val totalMinutesEstimated: Int,
    val remainingMinutesEstimated: Int,
    val loggedMinutes: Int,
    val nextLesson: CourseLesson?,
    val nextModuleTitle: String?,
    val estimatedSessionsLeft: Int
)

data class BookVelocityEta(
    val avgPagesPerSession: Int,
    val remainingPages: Int,
    val estimatedSessionsLeft: Int,
    val paceLabel: String
)

data class LearningHubSummary(
    val totalCourses: Int,
    val activeCourses: Int,
    val completedCourses: Int,
    val totalLessons: Int,
    val completedLessons: Int,
    val totalBooks: Int,
    val completedBooks: Int,
    val totalVideos: Int,
    val completedVideos: Int,
    val queuedCount: Int,
    val courseMinutesLogged: Int,
    val readingMinutesLogged: Int,
    val totalStudyHours: Double,
    val dueRecallCards: Int,
    val learnedCount: Int,
    val weeklyLearningMinutes: Int,
    val bestCourseStreakDays: Int,
    val recommendedNextAction: String
)

object CourseAndLearningProgressionEngine {

    val SEEDED_SAMPLE_COURSE_IDS: Set<String> = setOf(
        "course_focus_systems",
        "course_feynman_mastery"
    )

    fun isSeededSampleCourse(course: CourseItem): Boolean {
        return !course.isCustom && SEEDED_SAMPLE_COURSE_IDS.contains(course.id)
    }

    fun removeSeededSampleCourses(courses: List<CourseItem>): List<CourseItem> {
        return courses.filterNot { isSeededSampleCourse(it) }
    }

    fun starterCourses(nowMs: Long = System.currentTimeMillis()): List<CourseItem> {
        return listOf(
            CourseItem(
                id = "course_focus_systems",
                title = "Deep Focus & Calm Execution",
                subtitle = "Architect attention blocks, friction resets, and repeatable daily momentum.",
                providerOrInstructor = "Cairn Learning Studio",
                category = "Focus & Systems",
                icon = "🧭",
                description = "A structured practical curriculum connecting circadian rhythms, single-task time blocking, and gentle consistency safeguards.",
                status = "active",
                difficulty = "foundations",
                linkedSkillId = "b1",
                tags = listOf("Focus", "TimeBlocking", "DeepWork"),
                totalHoursEstimate = 2.0,
                inStudyQueue = true,
                isCustom = false,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = "mod_focus_1",
                        title = "Attention Architecture",
                        summary = "Design your environment and protect your highest-clarity morning hours.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "les_focus_1_1",
                                moduleId = "mod_focus_1",
                                title = "Protect One Morning Peak Block",
                                summary = "Claim your first 45 minutes of cognitive peak before reactive inbox checks.",
                                durationMinutes = 20,
                                lessonType = "reading",
                                keyConcept = "Attention residue cuts deep focus when switching rapidly between feeds and hard thinking.",
                                practicalExercise = "Schedule one distraction-free 45-minute block in Time Blocking before noon.",
                                quizQuestion = "Why does checking messages right before deep work hurt clarity?",
                                quizAnswer = "Each quick context switch leaves attention residue that lowers focus depth for 15–20 minutes.",
                                completed = true,
                                completedAtMs = nowMs - 86_400_000L,
                                order = 0
                            ),
                            CourseLesson(
                                id = "les_focus_1_2",
                                moduleId = "mod_focus_1",
                                title = "Two-Minute Friction Entry",
                                summary = "Use tiny starting rituals when motivation feels heavy.",
                                durationMinutes = 15,
                                lessonType = "practice",
                                keyConcept = "Starting energy beats willpower: a concrete 2-minute physical trigger bypasses procrastination.",
                                practicalExercise = "Write an If-Then anchor for your next hard block (e.g., After pouring tea, open chapter 1).",
                                quizQuestion = "What is the role of a 2-minute minimum entry?",
                                quizAnswer = "It lowers activation energy enough to preserve continuity on tired days.",
                                completed = false,
                                order = 1
                            )
                        )
                    ),
                    CourseModule(
                        id = "mod_focus_2",
                        title = "Recovery & Shutdown Rituals",
                        summary = "Close cognitive loops cleanly so rest restores tomorrow's capacity.",
                        order = 1,
                        lessons = listOf(
                            CourseLesson(
                                id = "les_focus_2_1",
                                moduleId = "mod_focus_2",
                                title = "Planned Recovery Windows",
                                summary = "Alternate 45–60 minute focus sprints with intentional somatic resets.",
                                durationMinutes = 20,
                                lessonType = "video",
                                keyConcept = "Deliberate breath and movement resets clear mental fatigue far faster than passive scrolling.",
                                practicalExercise = "Run one 3-minute breath pacer immediately after your afternoon focus sprint.",
                                quizQuestion = "Why pair a recovery buffer after deep work?",
                                quizAnswer = "Unstructured phone scrolling spikes visual load instead of resetting nervous system calm.",
                                completed = false,
                                order = 0
                            ),
                            CourseLesson(
                                id = "les_focus_2_2",
                                moduleId = "mod_focus_2",
                                title = "Evening Shutdown & Rollover",
                                summary = "Park unfinished tasks explicitly so your evening stays peaceful.",
                                durationMinutes = 20,
                                lessonType = "project",
                                keyConcept = "Writing down the exact next step releases unresolved Zeigarnik tension overnight.",
                                practicalExercise = "Run Daily Shutdown Rollover and write one closing reflection line.",
                                quizQuestion = "How does an explicit shutdown note improve sleep calm?",
                                quizAnswer = "Externalizing tomorrow's first step stops the brain from rehearsing open loops at night.",
                                completed = false,
                                order = 1
                            )
                        )
                    )
                )
            ),
            CourseItem(
                id = "course_feynman_mastery",
                title = "Rapid Skill & Memory Architecture",
                subtitle = "Turn reading, lectures, and courses into durable real-world capability.",
                providerOrInstructor = "Cairn Memory Lab",
                category = "Meta-Learning",
                icon = "🧠",
                description = "Combine plain-language teach-backs, spaced repetition, and micro-practice loops to retain what you study.",
                status = "planned",
                difficulty = "intermediate",
                linkedSkillId = "l1",
                tags = listOf("Feynman", "Memory", "DeliberatePractice"),
                totalHoursEstimate = 1.5,
                inStudyQueue = false,
                isCustom = false,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = "mod_feyn_1",
                        title = "Plain-Language Synthesis",
                        summary = "Expose hidden gaps by explaining ideas without jargon.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "les_feyn_1_1",
                                moduleId = "mod_feyn_1",
                                title = "The 60-Second Teach-Back Test",
                                summary = "Summarize any chapter from memory before glancing back at your highlights.",
                                durationMinutes = 20,
                                lessonType = "practice",
                                keyConcept = "Recognition when rereading tricks you into thinking you understand; blank-page recall reveals truth.",
                                practicalExercise = "Save one Feynman Recall card after your very next study session.",
                                quizQuestion = "Why is blank-page recall superior to rereading highlights?",
                                quizAnswer = "Retrieval effort strengthens memory traces and immediately exposes vague mental gaps.",
                                completed = false,
                                order = 0
                            ),
                            CourseLesson(
                                id = "les_feyn_1_2",
                                moduleId = "mod_feyn_1",
                                title = "Spacing & Skill Transfer",
                                summary = "Bridge conceptual notes into short hands-on drills across 1, 3, and 7 days.",
                                durationMinutes = 25,
                                lessonType = "reading",
                                keyConcept = "Short spaced practice sessions spread across days vastly outperform single-night cramming.",
                                practicalExercise = "Convert one takeaway into a scheduled 20-minute skill practice block.",
                                quizQuestion = "What happens when practice is spaced across several days?",
                                quizAnswer = "Each slight forgetting gap forces deeper reconstruction and stronger long-term retention.",
                                completed = false,
                                order = 1
                            )
                        )
                    )
                )
            )
        )
    }

    fun buildCourseTemplate(
        templateKey: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CourseItem {
        val id = DateTimeUtils.nextUniqueId("crs_tpl", nowMs)
        val mod1Id = "${id}_m1"
        val mod2Id = "${id}_m2"
        val due30 = DateTimeUtils.addDays(todayStr, 30)
        return when (templateKey) {
            "habit_architecture" -> CourseItem(
                id = id,
                title = "Habit Architecture & Consistency",
                subtitle = "Design environment cues, low-energy minimums, and resilient streaks.",
                providerOrInstructor = "Self-Guided Track",
                category = "Systems & Habits",
                icon = "⚙️",
                description = "Build durable routines using cue-routine-reward loops and flexible MVD fallbacks.",
                status = "active",
                difficulty = "foundations",
                targetCompletionDate = due30,
                tags = listOf("Habits", "Systems", "Resilience"),
                totalHoursEstimate = 1.5,
                inStudyQueue = true,
                isCustom = true,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = mod1Id,
                        title = "Cue & Environment Design",
                        summary = "Make desired behaviors obvious and low-friction.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "${id}_l1",
                                moduleId = mod1Id,
                                title = "Audit Friction Triggers",
                                summary = "Identify the three biggest blockers before your keystone habit.",
                                durationMinutes = 20,
                                lessonType = "practice",
                                keyConcept = "Subtracting one step of friction often doubles weekly consistency.",
                                practicalExercise = "Stage tomorrow's workspace or training gear tonight.",
                                order = 0
                            ),
                            CourseLesson(
                                id = "${id}_l2",
                                moduleId = mod1Id,
                                title = "Define Minimum & Standard Modes",
                                summary = "Scale effort cleanly for high-energy vs. busy days.",
                                durationMinutes = 25,
                                lessonType = "reading",
                                keyConcept = "Never miss twice: shrink scope cleanly rather than breaking the chain completely.",
                                practicalExercise = "Pair your habit with a 2-minute minimum version inside Life Systems.",
                                order = 1
                            )
                        )
                    ),
                    CourseModule(
                        id = mod2Id,
                        title = "Review & Compounding",
                        summary = "Measure output honestly across 14-day horizons.",
                        order = 1,
                        lessons = listOf(
                            CourseLesson(
                                id = "${id}_l3",
                                moduleId = mod2Id,
                                title = "Weekly Pattern Retrospective",
                                summary = "Inspect where slips clustered and tune timing cues.",
                                durationMinutes = 20,
                                lessonType = "project",
                                keyConcept = "Data without self-judgment reveals structural fixes fast.",
                                practicalExercise = "Complete a weekly check-in inside Reflect & Review.",
                                order = 0
                            )
                        )
                    )
                )
            )
            "communication_mastery" -> CourseItem(
                id = id,
                title = "Clear Communication & Boundaries",
                subtitle = "Lead calm conversations, listen deeply, and uphold clear agreements.",
                providerOrInstructor = "Self-Guided Track",
                category = "Relationships & EQ",
                icon = "💬",
                description = "Practical frameworks for active listening, de-escalation, and assertive clarity.",
                status = "active",
                difficulty = "intermediate",
                targetCompletionDate = due30,
                tags = listOf("Communication", "Boundaries", "EQ"),
                totalHoursEstimate = 1.5,
                inStudyQueue = true,
                isCustom = true,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = mod1Id,
                        title = "Safety & Listening",
                        summary = "Build psychological safety before sharing hard truths.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "${id}_l1",
                                moduleId = mod1Id,
                                title = "Shift vs. Support Responses",
                                summary = "Keep attention on the speaker instead of hijacking the story.",
                                durationMinutes = 20,
                                lessonType = "reading",
                                keyConcept = "Asking one open follow-up question deepens trust more than rushing to fix.",
                                practicalExercise = "Practice one full conversation focusing solely on reflective listening.",
                                order = 0
                            ),
                            CourseLesson(
                                id = "${id}_l2",
                                moduleId = mod1Id,
                                title = "Kind & Firm Boundary Scripts",
                                summary = "Say no clearly without defensiveness or over-explaining.",
                                durationMinutes = 25,
                                lessonType = "practice",
                                keyConcept = "Clarity is kindness; brief, warm boundaries protect long-term respect.",
                                practicalExercise = "Write two clear boundary templates for recurring requests.",
                                order = 1
                            )
                        )
                    )
                )
            )
            "physical_foundations" -> CourseItem(
                id = id,
                title = "Bodyweight Strength & Mobility Path",
                subtitle = "Progressive push, pull, hinge, squat, and recovery mechanics.",
                providerOrInstructor = "Self-Guided Track",
                category = "Health & Movement",
                icon = "💪",
                description = "A progressive movement curriculum engineered to sync cleanly with Body Hub sessions.",
                status = "active",
                difficulty = "foundations",
                targetCompletionDate = due30,
                tags = listOf("Calisthenics", "Mobility", "Strength"),
                totalHoursEstimate = 2.0,
                inStudyQueue = true,
                isCustom = true,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = mod1Id,
                        title = "Movement Quality & Tension",
                        summary = "Establish clean scapular control, brace mechanics, and joint prep.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "${id}_l1",
                                moduleId = mod1Id,
                                title = "Scapular & Core Bracing",
                                summary = "Master hollow-body line and shoulder packing before heavy sets.",
                                durationMinutes = 20,
                                lessonType = "practice",
                                keyConcept = "Full-body tension turns every bodyweight rep into stable strength work.",
                                practicalExercise = "Add 3x30s hollow holds or plank bracing to today's warmup.",
                                order = 0
                            ),
                            CourseLesson(
                                id = "${id}_l2",
                                moduleId = mod1Id,
                                title = "Progressive Overload Scaling",
                                summary = "Progress via tempo, range of motion, and leverage rather than guesswork.",
                                durationMinutes = 25,
                                lessonType = "reading",
                                keyConcept = "Leaving 1–2 crisp reps in reserve sustains steady weekly progression.",
                                practicalExercise = "Log one push/pull session in Body Hub and review volume curve.",
                                order = 1
                            )
                        )
                    )
                )
            )
            else -> CourseItem(
                id = id,
                title = "Technical Mastery Sprint (4 Weeks)",
                subtitle = "Structured study + hands-on mini-projects + spaced recall consolidation.",
                providerOrInstructor = "Self-Guided Track",
                category = "Craft & Engineering",
                icon = "🛠️",
                description = "Turn any technical syllabus into measurable weekly milestones and applied output.",
                status = "active",
                difficulty = "intermediate",
                targetCompletionDate = due30,
                tags = listOf("Craft", "Project", "Recall"),
                totalHoursEstimate = 2.5,
                inStudyQueue = true,
                isCustom = true,
                createdAt = nowMs,
                updatedAt = nowMs,
                modules = listOf(
                    CourseModule(
                        id = mod1Id,
                        title = "Core Mental Models",
                        summary = "Map fundamentals clearly before building.",
                        order = 0,
                        lessons = listOf(
                            CourseLesson(
                                id = "${id}_l1",
                                moduleId = mod1Id,
                                title = "Concept Map & Scope Definition",
                                summary = "Outline the 5 core pillars of the topic you are learning.",
                                durationMinutes = 25,
                                lessonType = "reading",
                                keyConcept = "Decomposing a complex domain into 5 primitives eliminates overwhelm.",
                                practicalExercise = "Sketch or outline the 5 primitives in Mind Map or Journal.",
                                order = 0
                            ),
                            CourseLesson(
                                id = "${id}_l2",
                                moduleId = mod1Id,
                                title = "Ship Small Applied Prototype",
                                summary = "Test understanding by building one working artifact from scratch.",
                                durationMinutes = 40,
                                lessonType = "project",
                                keyConcept = "Building without copy-pasting exposes every conceptual blind spot quickly.",
                                practicalExercise = "Complete a 40-minute hands-on build session and note friction points.",
                                order = 1
                            )
                        )
                    )
                )
            )
        }
    }

    fun validateCourseInput(
        title: String,
        externalUrl: String = "",
        totalHoursEstimate: Double = 0.0
    ): LibraryValidationResult {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a course title.")
        }
        if (clean.length > 140) {
            return LibraryValidationResult(ok = false, error = "Course title cannot exceed 140 characters.")
        }
        if (!totalHoursEstimate.isFinite() || totalHoursEstimate < 0.0 || totalHoursEstimate > 2000.0) {
            return LibraryValidationResult(ok = false, error = "Estimated hours must be between 0 and 2000.")
        }
        if (externalUrl.trim().isNotEmpty()) {
            val urlCheck = LibraryResourceEngine.validateHttpUrl(externalUrl, allowEmpty = false)
            if (!urlCheck.ok) return urlCheck
            return urlCheck
        }
        return LibraryValidationResult(ok = true, normalizedUrl = "")
    }

    fun validateModuleInput(title: String): LibraryValidationResult {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a module title.")
        }
        if (clean.length > 140) {
            return LibraryValidationResult(ok = false, error = "Module title cannot exceed 140 characters.")
        }
        return LibraryValidationResult(ok = true)
    }

    fun validateLessonInput(
        title: String,
        durationMinutes: Int,
        resourceUrl: String = ""
    ): LibraryValidationResult {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a lesson title.")
        }
        if (clean.length > 160) {
            return LibraryValidationResult(ok = false, error = "Lesson title cannot exceed 160 characters.")
        }
        if (durationMinutes < 1 || durationMinutes > 600) {
            return LibraryValidationResult(ok = false, error = "Lesson duration must be between 1 and 600 minutes.")
        }
        if (resourceUrl.trim().isNotEmpty()) {
            val urlCheck = LibraryResourceEngine.validateHttpUrl(resourceUrl, allowEmpty = false)
            if (!urlCheck.ok) return urlCheck
            return urlCheck
        }
        return LibraryValidationResult(ok = true, normalizedUrl = "")
    }

    fun validateCourseSessionInput(durationMinutes: Int): LibraryValidationResult {
        if (durationMinutes < 1 || durationMinutes > 600) {
            return LibraryValidationResult(ok = false, error = "Study duration must be between 1 and 600 minutes.")
        }
        return LibraryValidationResult(ok = true)
    }

    fun computeCourseProgress(course: CourseItem): CourseProgressSnapshot {
        val orderedModules = course.modules.sortedBy { it.order }
        val allLessons = orderedModules.flatMap { mod ->
            mod.lessons.sortedBy { it.order }.map { mod.title to it }
        }
        val totalLessons = allLessons.size
        val completedLessons = allLessons.count { it.second.completed }
        val progressPercent = when {
            totalLessons > 0 -> ((completedLessons.toDouble() / totalLessons.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            course.status == "completed" -> 100
            course.totalHoursEstimate > 0.0 -> ((course.studyMinutesLogged / (course.totalHoursEstimate * 60.0)) * 100.0).roundToInt().coerceIn(0, 100)
            else -> 0
        }
        val totalEstimatedMins = if (totalLessons > 0) {
            allLessons.sumOf { max(5, it.second.durationMinutes) }
        } else {
            (course.totalHoursEstimate * 60.0).roundToInt().coerceAtLeast(0)
        }
        val remainingMinutes = if (totalLessons > 0) {
            allLessons.filterNot { it.second.completed }.sumOf { max(5, it.second.durationMinutes) }
        } else {
            max(0, totalEstimatedMins - course.studyMinutesLogged)
        }
        val nextPair = allLessons.firstOrNull { !it.second.completed }
        val avgLessonDuration = if (totalLessons > 0) max(15, totalEstimatedMins / totalLessons) else 25
        val estSessionsLeft = if (remainingMinutes <= 0) 0 else ceil(remainingMinutes / avgLessonDuration.toDouble()).toInt()
        return CourseProgressSnapshot(
            courseId = course.id,
            totalLessons = totalLessons,
            completedLessons = completedLessons,
            progressPercent = progressPercent,
            totalMinutesEstimated = totalEstimatedMins,
            remainingMinutesEstimated = remainingMinutes,
            loggedMinutes = course.studyMinutesLogged,
            nextLesson = nextPair?.second,
            nextModuleTitle = nextPair?.first,
            estimatedSessionsLeft = estSessionsLeft
        )
    }

    fun estimateBookFinishEta(
        book: BookResourceItem,
        sessions: List<ReadingSessionRecord>
    ): BookVelocityEta {
        val bookSessions = sessions.filter { it.bookId == book.id && it.pagesRead > 0 }
        val avgPages = if (bookSessions.isNotEmpty()) {
            max(1, (bookSessions.sumOf { it.pagesRead }.toDouble() / bookSessions.size).roundToInt())
        } else {
            20
        }
        val remaining = max(0, book.totalPages - book.pagesRead)
        val estSessions = if (remaining <= 0 || book.totalPages <= 0) 0 else ceil(remaining / avgPages.toDouble()).toInt()
        val label = when {
            remaining <= 0 && book.totalPages > 0 -> "Finished"
            bookSessions.isNotEmpty() -> "~$avgPages p/session · ~$estSessions sessions left"
            book.totalPages > 0 -> "$remaining pages remaining"
            else -> "${book.chapters.count { it.read }}/${book.chapters.size} chapters"
        }
        return BookVelocityEta(
            avgPagesPerSession = avgPages,
            remainingPages = remaining,
            estimatedSessionsLeft = estSessions,
            paceLabel = label
        )
    }

    fun computeCombinedLearningSummary(
        state: AppState,
        videoProgressMap: Map<String, VideoPlaybackProgress> = emptyMap(),
        todayStr: String = DateTimeUtils.todayStr()
    ): LearningHubSummary {
        val courses = state.courses.orEmpty()
        val snaps = courses.map { computeCourseProgress(it) }
        val totalCourses = courses.size
        val activeCourses = courses.count { it.status == "active" }
        val completedCourses = courses.count { it.status == "completed" || (it.modules.isNotEmpty() && computeCourseProgress(it).progressPercent == 100) }
        val totalLessons = snaps.sumOf { it.totalLessons }
        val completedLessons = snaps.sumOf { it.completedLessons }
        val completedBooks = state.bookResources.count { it.status == "completed" }
        val completedVideos = state.videoResources.count { videoProgressMap[it.id]?.completed == true }
        val queuedCount = courses.count { it.inStudyQueue && it.status != "completed" } +
            state.bookResources.count { it.inStudyQueue && it.status != "completed" } +
            state.videoResources.count { it.inStudyQueue && videoProgressMap[it.id]?.completed != true }
        val courseMins = max(courses.sumOf { it.studyMinutesLogged }, state.courseSessions.orEmpty().sumOf { it.durationMinutes })
        val readingMins = state.readingSessions.sumOf { it.durationMinutes }
        val totalHours = (((courseMins + readingMins) / 60.0) * 10.0).roundToInt() / 10.0
        val start7 = DateTimeUtils.addDays(todayStr, -7)
        val weeklyLearningMins = state.courseSessions.orEmpty().filter { it.date >= start7 }.sumOf { it.durationMinutes } +
            state.readingSessions.filter { it.date >= start7 }.sumOf { it.durationMinutes }
        val dueRecall = SpacedRepetitionEngine.getDueLearnedItems(state.learnedItems.orEmpty(), todayStr).size
        val bestStreak = courses.maxOfOrNull { it.currentStreakDays } ?: 0

        val nextCourseSnap = courses.firstOrNull { it.status == "active" }?.let { it to computeCourseProgress(it) }
            ?: courses.firstOrNull { it.status != "completed" }?.let { it to computeCourseProgress(it) }
        val nextBook = state.bookResources.firstOrNull { it.inStudyQueue && it.status != "completed" }
            ?: state.bookResources.firstOrNull { it.status == "reading" }
        val nextLesson = nextCourseSnap?.second?.nextLesson
        val recommended = when {
            nextCourseSnap != null && nextLesson != null ->
                "Next lesson: ${nextLesson.title} (${nextCourseSnap.first.title})"
            nextBook != null ->
                "Continue reading ${nextBook.title} (${nextBook.pagesRead}/${nextBook.totalPages}p)"
            dueRecall > 0 ->
                "Review $dueRecall memory card${if (dueRecall == 1) "" else "s"} due today"
            else -> "Add a course, book, or video to start building learning momentum"
        }

        return LearningHubSummary(
            totalCourses = totalCourses,
            activeCourses = activeCourses,
            completedCourses = completedCourses,
            totalLessons = totalLessons,
            completedLessons = completedLessons,
            totalBooks = state.bookResources.size,
            completedBooks = completedBooks,
            totalVideos = state.videoResources.size,
            completedVideos = completedVideos,
            queuedCount = queuedCount,
            courseMinutesLogged = courseMins,
            readingMinutesLogged = readingMins,
            totalStudyHours = totalHours,
            dueRecallCards = dueRecall,
            learnedCount = state.learnedItems.orEmpty().size,
            weeklyLearningMinutes = weeklyLearningMins,
            bestCourseStreakDays = bestStreak,
            recommendedNextAction = recommended
        )
    }

    fun applyCourseLessonToggleCascade(
        state: AppState,
        courseId: String,
        lessonId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val courses = state.courses.orEmpty()
        val course = courses.firstOrNull { it.id == courseId }
            ?: return CascadeMutationResult(state, "Course not found")
        var targetLesson: CourseLesson? = null
        var nextDone = false
        val updatedModules = course.modules.map { mod ->
            mod.copy(lessons = mod.lessons.map { les ->
                if (les.id == lessonId) {
                    nextDone = !les.completed
                    val updated = les.copy(
                        completed = nextDone,
                        completedAtMs = if (nextDone) nowMs else null
                    )
                    targetLesson = updated
                    updated
                } else les
            })
        }
        val lesson = targetLesson ?: return CascadeMutationResult(state, "Lesson not found")
        val tempCourse = course.copy(modules = updatedModules, updatedAt = nowMs)
        val snap = computeCourseProgress(tempCourse)
        val wasCompleted = course.status == "completed"
        val nowCompleted = snap.totalLessons > 0 && snap.completedLessons == snap.totalLessons
        val nextStatus = when {
            nowCompleted -> "completed"
            snap.completedLessons > 0 && (course.status == "planned" || course.status == "completed") -> "active"
            else -> course.status
        }

        val dur = max(5, lesson.durationMinutes)
        val nextMinutes = if (nextDone) {
            course.studyMinutesLogged + dur
        } else {
            max(0, course.studyMinutesLogged - dur)
        }
        val nextStreak = if (nextDone) {
            when {
                course.lastStudiedDate == todayStr -> max(1, course.currentStreakDays)
                course.lastStudiedDate.isNotBlank() && DateTimeUtils.daysBetween(course.lastStudiedDate, todayStr) <= 1 ->
                    course.currentStreakDays + 1
                else -> 1
            }
        } else course.currentStreakDays

        val updatedCourse = tempCourse.copy(
            status = nextStatus,
            studyMinutesLogged = nextMinutes,
            lastStudiedDate = if (nextDone) todayStr else course.lastStudiedDate,
            currentStreakDays = nextStreak
        )
        val nextCourses = courses.map { if (it.id == courseId) updatedCourse else it }
        var current = state.copy(courses = nextCourses)
        val triggered = mutableListOf<String>()
        val lessonKey = "course_lesson_${courseId}_${lessonId}_$todayStr"

        if (nextDone) {
            val lessonReward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.COURSE_LESSON,
                rawXp = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.COURSE_LESSON, dur).baseXp,
                rawCoins = 3,
                eventNodeId = lesson.id,
                idempotencyKey = lessonKey,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
            current = lessonReward.nextState
            var totalXpDelta = lessonReward.xpAwarded
            var totalCoinDelta = lessonReward.coinsAwarded

            if (nowCompleted && !wasCompleted) {
                val completeReward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = current,
                    kind = RewardActionKind.COURSE_COMPLETE,
                    rawXp = 50,
                    rawCoins = 10,
                    eventNodeId = course.id,
                    idempotencyKey = "course_complete_${courseId}",
                    todayStr = todayStr,
                    nowMs = nowMs + 1,
                    emitEventRecord = true
                )
                current = completeReward.nextState
                totalXpDelta += completeReward.xpAwarded
                totalCoinDelta += completeReward.coinsAwarded
                triggered += "Course Completed"
            }

            current = GamificationAndRewardEngine.recordQuestProgress(
                state = current,
                questTypes = setOf("reflect", "consistency"),
                amount = 1,
                todayStr = todayStr
            )

            // Sync measurable targets
            val nextTargets = current.measurableTargets.map { tgt ->
                val directMatch = course.linkedTargetId != null && tgt.id == course.linkedTargetId
                val semanticMatch = tgt.status == "active" && tgt.isReductionTarget != true && (
                    tgt.category.equals("learning", true) ||
                        tgt.category.equals("study", true) ||
                        tgt.title.contains("course", true) ||
                        tgt.title.contains("study", true) ||
                        tgt.title.contains("learn", true)
                    )
                if (directMatch || semanticMatch) {
                    val delta = if (tgt.unit.contains("min", true)) dur.toDouble() else 1.0
                    triggered += "Target: ${tgt.title}"
                    advanceTarget(tgt, delta, nowMs)
                } else tgt
            }

            // Sync compounding metrics
            val nextCompounding = current.compoundingMetrics.orEmpty().map { m ->
                val idMatch = m.goalId == course.id || m.goalId.equals(course.title, true) ||
                    (m.linkedHabitId != null && m.linkedHabitId == course.linkedSkillId)
                val kwMatch = m.goalId.contains("course", true) || m.goalId.contains("study", true) ||
                    m.goalId.contains("learn", true) || m.unit.contains("lesson", true)
                if (idMatch || kwMatch) {
                    val delta = if (m.unit.contains("min", true)) dur.toDouble() else 1.0
                    val nextVal = (if (m.currentValue.isFinite()) m.currentValue else 0.0) + delta
                    triggered += "Compounding: ${m.goalId}"
                    m.copy(
                        currentValue = nextVal,
                        cumulativeHistory = (m.cumulativeHistory + CumulativeHistoryPoint(todayStr, delta, nextVal)).takeLast(365)
                    )
                } else m
            }

            // Sync linked skill practice minutes & parent rollups
            var nextNodes = current.nodes
            if (!course.linkedSkillId.isNullOrBlank()) {
                var matchedSkill = false
                nextNodes = current.nodes.map { n ->
                    if (n.id == course.linkedSkillId) {
                        matchedSkill = true
                        triggered += "Skill: ${n.n}"
                        n.copy(
                            practiceMinutesTotal = (n.practiceMinutesTotal ?: 0) + dur,
                            lastPracticedDate = todayStr
                        )
                    } else n
                }
                if (matchedSkill) {
                    nextNodes = SkillMasteryLedgerEngine.recomputeParentMasteryRollups(nextNodes)
                }
            }

            // Sync matching today time block
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
            var matchedBlock = false
            val nextBlocks = tbState.tasks.map { tb ->
                if (tb.date == todayStr && !tb.completed && (
                        (tb.linkedEntityType in setOf("course", "course_lesson") && (tb.linkedEntityId == courseId || tb.linkedEntityId == lessonId)) ||
                            tb.title.contains(lesson.title, ignoreCase = true)
                        )
                ) {
                    matchedBlock = true
                    triggered += "Time Block"
                    tb.copy(
                        completed = true,
                        completedAt = Instant.ofEpochMilli(nowMs).toString(),
                        outcome = "completed",
                        status = "completed"
                    )
                } else tb
            }
            if (matchedBlock) {
                current = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextBlocks), current, nowMs)
            }

            // Sync matching Roadmap Step if linked
            val nextSteps = if (!course.linkedRoadmapGoalId.isNullOrBlank()) {
                current.roadmapSteps.map { st ->
                    if (st.goalId == course.linkedRoadmapGoalId && !st.isCompleted &&
                        (st.title.equals(lesson.title, true) || st.title.contains(lesson.title, true))
                    ) {
                        triggered += "Roadmap Step"
                        st.copy(isCompleted = true, updatedAt = nowMs)
                    } else st
                }
            } else current.roadmapSteps

            val session = CourseStudySession(
                id = DateTimeUtils.nextUniqueId("cses", nowMs),
                courseId = course.id,
                courseTitle = course.title,
                lessonId = lesson.id,
                lessonTitle = lesson.title,
                date = todayStr,
                timestamp = nowMs,
                durationMinutes = dur,
                xpEarned = totalXpDelta,
                coinsEarned = totalCoinDelta
            )
            val act = ActivityRecord(
                id = DateTimeUtils.nextUniqueId("act_crs", nowMs),
                date = todayStr,
                timestamp = nowMs,
                title = "Lesson: ${lesson.title} (${course.title})",
                domain = "learning",
                targetId = course.linkedTargetId,
                skillId = course.linkedSkillId,
                roadmapGoalId = course.linkedRoadmapGoalId,
                value = dur.toDouble(),
                unit = "min",
                durationMinutes = dur,
                xpEarned = totalXpDelta,
                coinsEarned = totalCoinDelta
            )
            current = current.copy(
                nodes = nextNodes,
                measurableTargets = nextTargets,
                compoundingMetrics = nextCompounding,
                roadmapSteps = nextSteps,
                courseSessions = listOf(session) + current.courseSessions.orEmpty(),
                activityRecords = listOf(act) + current.activityRecords
            )
            val badgeSuffix = if (totalXpDelta > 0 || totalCoinDelta > 0) " (+$totalXpDelta XP, +$totalCoinDelta Coins)" else ""
            val syncSuffix = if (triggered.isNotEmpty()) " • Synced ${triggered.first()}" else ""
            val toast = if (nowCompleted && !wasCompleted) {
                "🎓 Completed course '${course.title}'!$badgeSuffix$syncSuffix"
            } else {
                "✅ Completed '${lesson.title}' (${snap.progressPercent}%)$badgeSuffix$syncSuffix"
            }
            return CascadeMutationResult(
                nextState = current,
                summaryToast = toast,
                triggeredLinks = triggered.distinct(),
                xpDelta = totalXpDelta,
                coinsDelta = totalCoinDelta
            )
        } else {
            val withoutEv = current.copy(
                ev = current.ev.filterNot { it.n == lessonId && it.d == todayStr }
            )
            val reversed = GamificationAndRewardEngine.reverseAwardedAction(
                state = withoutEv,
                kind = RewardActionKind.COURSE_LESSON,
                idempotencyKey = lessonKey,
                todayStr = todayStr
            )
            return CascadeMutationResult(
                nextState = reversed,
                summaryToast = "Marked '${lesson.title}' incomplete (${snap.progressPercent}%)"
            )
        }
    }

    fun applyCourseStudySessionCascade(
        state: AppState,
        courseId: String,
        lessonId: String? = null,
        durationMinutes: Int,
        notes: String? = null,
        recallSummary: String? = null,
        confidenceRating: Int? = null,
        markLessonComplete: Boolean = false,
        saveToRecallCards: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val check = validateCourseSessionInput(durationMinutes)
        if (!check.ok) {
            return CascadeMutationResult(state, check.error ?: "Invalid study duration.")
        }
        val courses = state.courses.orEmpty()
        val course = courses.firstOrNull { it.id == courseId }
            ?: return CascadeMutationResult(state, "Course not found.")
        val targetLesson = lessonId?.let { lid ->
            course.modules.flatMap { it.lessons }.firstOrNull { it.id == lid }
        }
        val cleanNotes = notes?.trim()?.takeIf { it.isNotBlank() }
        val cleanRecall = recallSummary?.trim()?.takeIf { it.isNotBlank() }

        var current = state
        var totalXp = 0
        var totalCoins = 0
        val triggered = mutableListOf<String>()

        if (targetLesson != null && markLessonComplete && !targetLesson.completed) {
            val toggleRes = applyCourseLessonToggleCascade(current, courseId, targetLesson.id, todayStr, nowMs)
            current = toggleRes.nextState
            totalXp += toggleRes.xpDelta
            totalCoins += toggleRes.coinsDelta
            triggered.addAll(toggleRes.triggeredLinks)
        } else {
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.COURSE_LESSON,
                rawXp = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.COURSE_LESSON, durationMinutes).baseXp,
                rawCoins = 3,
                eventNodeId = targetLesson?.id ?: course.id,
                idempotencyKey = null,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
            current = reward.nextState
            totalXp += reward.xpAwarded
            totalCoins += reward.coinsAwarded
            current = GamificationAndRewardEngine.recordQuestProgress(
                state = current,
                questTypes = setOf("reflect", "consistency"),
                amount = 1,
                todayStr = todayStr
            )
        }

        // Update course minutes, notes, streak, status
        val updatedCourses = current.courses.orEmpty().map { c ->
            if (c.id == courseId) {
                val nextStreak = when {
                    c.lastStudiedDate == todayStr -> max(1, c.currentStreakDays)
                    c.lastStudiedDate.isNotBlank() && DateTimeUtils.daysBetween(c.lastStudiedDate, todayStr) <= 1 ->
                        c.currentStreakDays + 1
                    else -> 1
                }
                val nextModules = if (targetLesson != null && cleanNotes != null) {
                    c.modules.map { m ->
                        m.copy(lessons = m.lessons.map { l ->
                            if (l.id == targetLesson.id) {
                                val combined = if (l.notes.isBlank()) cleanNotes else "${l.notes}\n$cleanNotes"
                                l.copy(notes = combined)
                            } else l
                        })
                    }
                } else c.modules
                val targetWasIncomplete = targetLesson != null &&
                    course.modules.flatMap { it.lessons }.firstOrNull { it.id == targetLesson.id }?.completed == false
                val addMins = if (markLessonComplete && targetWasIncomplete) {
                    0 // already added by applyCourseLessonToggleCascade
                } else durationMinutes
                c.copy(
                    status = if (c.status == "planned") "active" else c.status,
                    studyMinutesLogged = c.studyMinutesLogged + addMins,
                    lastStudiedDate = todayStr,
                    currentStreakDays = nextStreak,
                    modules = nextModules,
                    updatedAt = nowMs
                )
            } else c
        }

        var nextLearned = current.learnedItems.orEmpty()
        if ((saveToRecallCards || cleanRecall != null) && (cleanRecall != null || targetLesson != null)) {
            val cardTitle = targetLesson?.title ?: course.title
            val cardTakeaway = cleanRecall ?: targetLesson?.keyConcept?.takeIf { it.isNotBlank() } ?: cleanNotes ?: course.subtitle
            if (cardTakeaway.isNotBlank()) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = todayStr)
                val newCard = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_crs", nowMs),
                    title = cardTitle,
                    pillarId = "learn",
                    category = "Course Study",
                    domain = "learning",
                    takeaway = cardTakeaway,
                    keyTakeaway = cardTakeaway,
                    sourceTitle = course.title,
                    sourceType = "course",
                    tags = (course.tags + "Course").distinct().take(6),
                    recallPrompt = targetLesson?.quizQuestion?.takeIf { it.isNotBlank() }
                        ?: "Explain '${cardTitle}' from ${course.title} in plain language.",
                    recallAnswer = cleanRecall ?: targetLesson?.quizAnswer?.takeIf { it.isNotBlank() } ?: cardTakeaway,
                    repetitions = 1,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    nextReviewDate = sm2.nextReviewDate,
                    masteryLevel = sm2.masteryLevel,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                nextLearned = listOf(newCard) + nextLearned
                triggered += "Memory Card"
            }
        }

        val session = CourseStudySession(
            id = DateTimeUtils.nextUniqueId("cses", nowMs),
            courseId = course.id,
            courseTitle = course.title,
            lessonId = targetLesson?.id,
            lessonTitle = targetLesson?.title,
            date = todayStr,
            timestamp = nowMs,
            durationMinutes = durationMinutes,
            notes = cleanNotes,
            recallSummary = cleanRecall,
            confidenceRating = confidenceRating?.coerceIn(1, 5),
            xpEarned = totalXp,
            coinsEarned = totalCoins
        )
        val act = ActivityRecord(
            id = DateTimeUtils.nextUniqueId("act_cstudy", nowMs),
            date = todayStr,
            timestamp = nowMs,
            title = "Studied ${course.title} (${durationMinutes}m)",
            domain = "learning",
            targetId = course.linkedTargetId,
            skillId = course.linkedSkillId,
            roadmapGoalId = course.linkedRoadmapGoalId,
            value = durationMinutes.toDouble(),
            unit = "min",
            durationMinutes = durationMinutes,
            notes = cleanRecall ?: cleanNotes,
            xpEarned = totalXp,
            coinsEarned = totalCoins
        )

        val nextNodes = if (!course.linkedSkillId.isNullOrBlank() && !(targetLesson != null && markLessonComplete)) {
            SkillMasteryLedgerEngine.recomputeParentMasteryRollups(
                current.nodes.map { n ->
                    if (n.id == course.linkedSkillId) {
                        triggered += "Skill: ${n.n}"
                        n.copy(
                            practiceMinutesTotal = (n.practiceMinutesTotal ?: 0) + durationMinutes,
                            lastPracticedDate = todayStr
                        )
                    } else n
                }
            )
        } else current.nodes

        current = current.copy(
            courses = updatedCourses,
            nodes = nextNodes,
            learnedItems = nextLearned,
            courseSessions = listOf(session) + current.courseSessions.orEmpty(),
            activityRecords = listOf(act) + current.activityRecords
        )
        val cleanSuffix = if (totalXp > 0 || totalCoins > 0) " (+$totalXp XP, +$totalCoins Coins)" else ""
        val syncText = if (triggered.isNotEmpty()) " • Synced ${triggered.distinct().joinToString(", ")}" else ""
        return CascadeMutationResult(
            nextState = current,
            summaryToast = "🎓 Logged ${durationMinutes}m for '${course.title}'$cleanSuffix$syncText",
            triggeredLinks = triggered.distinct(),
            xpDelta = totalXp,
            coinsDelta = totalCoins
        )
    }

    fun convertCourseSyllabusToRoadmap(
        state: AppState,
        courseId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val course = state.courses.orEmpty().firstOrNull { it.id == courseId }
            ?: return CascadeMutationResult(state, "Course not found.")
        val existingGoalId = course.linkedRoadmapGoalId
        if (!existingGoalId.isNullOrBlank() && state.roadmapGoals.any { it.id == existingGoalId }) {
            return CascadeMutationResult(state, "Course syllabus is already synced with Roadmap.")
        }
        val goalId = DateTimeUtils.nextUniqueId("rg_crs", nowMs)
        val due30 = course.targetCompletionDate?.takeIf { it.isNotBlank() } ?: DateTimeUtils.addDays(todayStr, 30)
        val goal = RoadmapGoal(
            id = goalId,
            title = course.title,
            description = course.subtitle.ifBlank { course.description }.ifBlank { "Course progression track" },
            plannedStartDate = todayStr,
            targetCompletionDate = due30,
            priority = "high",
            status = when (course.status) {
                "completed" -> "completed"
                "active" -> "in_progress"
                else -> "planned"
            },
            linkedSkillId = course.linkedSkillId,
            notes = course.providerOrInstructor,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        val orderedLessons = course.modules.sortedBy { it.order }.flatMap { mod ->
            mod.lessons.sortedBy { it.order }.map { mod.title to it }
        }
        val steps = if (orderedLessons.isNotEmpty()) {
            orderedLessons.mapIndexed { idx, (modTitle, lesson) ->
                RoadmapStep(
                    id = "${goalId}_s_${idx + 1}",
                    goalId = goalId,
                    title = lesson.title,
                    description = if (lesson.summary.isNotBlank()) "[$modTitle] ${lesson.summary}" else modTitle,
                    plannedDate = DateTimeUtils.addDays(todayStr, idx * 2),
                    durationMinutes = max(10, lesson.durationMinutes),
                    isCompleted = lesson.completed,
                    order = idx,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            }
        } else {
            listOf(
                RoadmapStep(
                    id = "${goalId}_s_1",
                    goalId = goalId,
                    title = "Complete ${course.title}",
                    plannedDate = due30,
                    durationMinutes = 30,
                    isCompleted = course.status == "completed",
                    order = 0,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        val nextCourses = state.courses.orEmpty().map {
            if (it.id == courseId) it.copy(linkedRoadmapGoalId = goalId, updatedAt = nowMs) else it
        }
        return CascadeMutationResult(
            nextState = state.copy(
                courses = nextCourses,
                roadmapGoals = listOf(goal) + state.roadmapGoals,
                roadmapSteps = state.roadmapSteps + steps
            ),
            summaryToast = "🗺️ Synced '${course.title}' (${steps.size} steps) into Roadmap",
            triggeredLinks = listOf("RoadmapGoal: ${goal.title}")
        )
    }

    fun extractRecallCardFromCourseLesson(
        state: AppState,
        courseId: String,
        lessonId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val course = state.courses.orEmpty().firstOrNull { it.id == courseId }
            ?: return CascadeMutationResult(state, "Course not found.")
        val lesson = course.modules.flatMap { it.lessons }.firstOrNull { it.id == lessonId }
            ?: return CascadeMutationResult(state, "Lesson not found.")
        if (lesson.recallCardCreated && state.learnedItems.orEmpty().any {
                it.title.equals(lesson.title, ignoreCase = true) && it.sourceTitle.equals(course.title, ignoreCase = true)
            }
        ) {
            return CascadeMutationResult(state, "Memory card already exists for '${lesson.title}'.")
        }

        val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = todayStr)
        val takeawayText = lesson.keyConcept.ifBlank { lesson.summary }.ifBlank { lesson.practicalExercise }.ifBlank { course.subtitle }
        val card = LearnedItem(
            id = DateTimeUtils.nextUniqueId("lrn_crs", nowMs),
            title = lesson.title,
            pillarId = "learn",
            category = "Course Study",
            domain = "learning",
            takeaway = takeawayText,
            keyTakeaway = takeawayText,
            sourceTitle = course.title,
            sourceType = "course",
            tags = (course.tags + "Course").distinct().take(6),
            recallPrompt = lesson.quizQuestion.ifBlank { "What is the key idea from '${lesson.title}'?" },
            recallAnswer = lesson.quizAnswer.ifBlank { takeawayText },
            repetitions = 1,
            easeFactor = sm2.easeFactor,
            intervalDays = sm2.intervalDays,
            nextReviewDate = sm2.nextReviewDate,
            masteryLevel = sm2.masteryLevel,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        val nextCourses = state.courses.orEmpty().map { c ->
            if (c.id == courseId) {
                c.copy(
                    modules = c.modules.map { m ->
                        m.copy(lessons = m.lessons.map { l ->
                            if (l.id == lessonId) l.copy(recallCardCreated = true) else l
                        })
                    },
                    updatedAt = nowMs
                )
            } else c
        }
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state.copy(
                courses = nextCourses,
                learnedItems = listOf(card) + state.learnedItems.orEmpty()
            ),
            kind = RewardActionKind.FEYNMAN_CAPTURE,
            rawXp = 10,
            rawCoins = 2,
            eventNodeId = card.id,
            idempotencyKey = "recall_course_${lessonId}_$todayStr",
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        return CascadeMutationResult(
            nextState = reward.nextState,
            summaryToast = "🧠 Saved '${lesson.title}' to Memory Cards ${GamificationAndRewardEngine.formatRewardSuffix(reward)}",
            triggeredLinks = listOf("Feynman Recall"),
            xpDelta = reward.xpAwarded,
            coinsDelta = reward.coinsAwarded
        )
    }

    fun scheduleNextLearningTimeBlock(
        state: AppState,
        entityType: String, // "course" | "book" | "video"
        entityId: String,
        durationMinutes: Int? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(state)
        val (title, resolvedDur, linkedType, linkedId, notes) = when (entityType.lowercase()) {
            "course" -> {
                val course = state.courses.orEmpty().firstOrNull { it.id == entityId }
                    ?: return CascadeMutationResult(state, "Course not found.")
                val snap = computeCourseProgress(course)
                val next = snap.nextLesson
                val dur = (durationMinutes ?: next?.durationMinutes ?: 25).coerceIn(10, 120)
                val blockTitle = if (next != null) "Course: ${next.title}" else "Study: ${course.title}"
                listOf(blockTitle, dur, if (next != null) "course_lesson" else "course", next?.id ?: course.id, course.title)
            }
            "book" -> {
                val book = state.bookResources.firstOrNull { it.id == entityId }
                    ?: return CascadeMutationResult(state, "Book not found.")
                val dur = (durationMinutes ?: 25).coerceIn(10, 120)
                listOf("Read: ${book.title}", dur, "reading", book.id, book.author)
            }
            else -> {
                val video = state.videoResources.firstOrNull { it.id == entityId }
                    ?: return CascadeMutationResult(state, "Video not found.")
                val parsedMins = max(10, LibraryResourceEngine.parseDurationLabelToSeconds(video.durationLabel) / 60)
                val dur = (durationMinutes ?: parsedMins).coerceIn(10, 120)
                listOf("Watch: ${video.title}", dur, "video", video.id, video.category)
            }
        }
        val titleStr = title as String
        val durInt = resolvedDur as Int
        val lType = linkedType as String
        val lId = linkedId as String
        val noteStr = notes as String

        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = todayStr,
            durationMinutes = durInt,
            category = "deep-work",
            config = state.circadianConfig
        )
        val block = TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_learn", nowMs),
            title = titleStr,
            category = "deep-work",
            estimatedDurationMinutes = durInt,
            actualDurationMinutes = durInt,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, durInt),
            date = todayStr,
            inTimeline = true,
            linkedEntityType = lType,
            linkedEntityId = lId,
            notes = noteStr
        )
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState = tbState.copy(tasks = tbState.tasks + block),
            currentAppState = state,
            nowMs = nowMs
        )
        return CascadeMutationResult(
            nextState = synced,
            summaryToast = "⏱️ Scheduled '$titleStr' today at $slotTime ($bandLabel)",
            triggeredLinks = listOf("Time Blocking ($slotTime)")
        )
    }

    private fun advanceTarget(target: MeasurableTarget, delta: Double, nowMs: Long): MeasurableTarget {
        val safeDelta = if (delta.isFinite()) delta else 0.0
        val currentSafe = if (target.currentProgress.isFinite()) target.currentProgress else 0.0
        val nextVal = (currentSafe + safeDelta).coerceAtLeast(0.0)
        val nextMilestones = target.milestones.map { ms ->
            if (!ms.isCompleted && ms.targetValue != null && nextVal >= ms.targetValue) {
                ms.copy(isCompleted = true, completedAt = nowMs)
            } else ms
        }
        return target.copy(
            currentProgress = nextVal,
            milestones = nextMilestones,
            status = if (nextVal >= target.targetValue) "completed" else target.status,
            lastLoggedAt = nowMs,
            updatedAt = nowMs
        )
    }
}
