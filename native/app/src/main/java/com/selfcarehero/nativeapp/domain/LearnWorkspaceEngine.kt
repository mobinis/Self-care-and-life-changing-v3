package com.selfcarehero.nativeapp.domain

/**
 * Pure Kotlin derivation layer for the reconstructed Learn workspace.
 *
 * Canonical data owners (zero duplicate learning databases or SM-2 queues):
 * - Personal Development & Psychology: PersonalDevelopmentCurriculumCatalog + PersonalDevelopmentEcosystemEngine + AppState.learningEcosystem
 * - English Practice Studio: EnglishFlagshipCurriculumCatalog + EnglishPracticeStudioEngine + AppState.englishPracticeStudio
 * - Financial Literacy curriculum: MoneyPillarCurriculumCatalog + MoneyPillarEngine + AppState.moneyPillar (lessonProgress only; transaction ledger stays in You -> Money)
 * - Courses: CourseAndLearningProgressionEngine + AppState.courses
 * - Books & Videos: LibraryResourceEngine + AppState.bookResources + AppState.videoResources
 * - Universal .clx packs: ClxLearningEngine + AppState.clxLibrary
 * - Spaced Recall & Feynman: SpacedRepetitionEngine + AppState.learnedItems
 * - Explorations: AppState.explorationItems
 *
 * Honesty guarantees:
 * - Never presents an unselected default pathway/lesson as "in progress".
 * - Never fabricates progress, resource records, or mastery percentages.
 * - Reports missing advanced curriculum depth and framework-vs-validated status explicitly.
 */

enum class LearnSection(val id: String, val label: String) {
    OVERVIEW("overview", "Overview"),
    DOMAINS("domains", "Domains"),
    PRACTICE("practice", "Practice"),
    LIBRARY("library", "Library")
}

enum class LearnLibraryTypeFilter(val id: String, val label: String) {
    ALL("all", "All"),
    BOOK("book", "Books"),
    COURSE("course", "Courses"),
    CLX("clx", ".clx Packs"),
    VIDEO("video", "Videos"),
    EXPLORATION("exploration", "Explorations"),
    SAVED("saved", "Saved Notes")
}

enum class LearnCompletionFilter(val id: String, val label: String) {
    ALL("all", "All"),
    IN_PROGRESS("in_progress", "In Progress"),
    NOT_STARTED("not_started", "Not Started"),
    COMPLETED("completed", "Completed")
}

enum class LearnContinueKind(val id: String) {
    PERSONAL_DEV_LESSON("pd_lesson"),
    PERSONAL_DEV_ASSESSMENT("pd_assessment"),
    PERSONAL_DEV_SCENARIO("pd_scenario"),
    ENGLISH_LESSON("english_lesson"),
    MONEY_LESSON("money_lesson"),
    COURSE_LESSON("course_lesson"),
    BOOK("book"),
    CLX_UNIT("clx_unit"),
    DUE_RECALL("due_recall")
}

data class LearnContinueItem(
    val id: String,
    val kind: LearnContinueKind,
    val sourceLabel: String,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val targetDomainId: String? = null,
    val targetLessonId: String? = null,
    val targetScenarioId: String? = null,
    val targetPackageId: String? = null,
    val targetCourseId: String? = null,
    val targetUrl: String? = null
)

data class LearnCategoryEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryKey: String,
    val countLabel: String,
    val targetKind: String, // "pd_domain" | "money_learn" | "english" | "library" | "exploration" | "recall"
    val targetId: String? = null
)

data class LearnCurriculumDepthReport(
    val totalDomains: Int,
    val totalLessons: Int,
    val coreLessons: Int,
    val optionalLessons: Int,
    val totalScenarios: Int,
    val validatedConceptLessons: Int,
    val frameworkLessons: Int,
    val maxDifficultyRank: Int,
    val hasAdvancedContent: Boolean,
    val coverageNote: String
)

data class LearnDomainDetail(
    val snapshot: LearningDomainProgressSnapshot,
    val levelLabel: String,
    val availableStages: List<String>,
    val validatedCount: Int,
    val frameworkCount: Int,
    val needsValidationCount: Int,
    val isAdvancedAvailable: Boolean,
    val inProgressLessonId: String?,
    val evidenceCounts: LearnEvidenceBreakdown
)

data class LearnEvidenceBreakdown(
    val lessonsCompleted: Int,
    val lessonsTotal: Int,
    val exercisesAttempted: Int,
    val exercisesPassed: Int,
    val scenariosCompleted: Int,
    val scenariosTotal: Int,
    val reflectionsLogged: Int,
    val realWorldApplied: Int,
    val recallItemsResolved: Int
)

data class LearnLibraryResourceEntry(
    val id: String,
    val type: LearnLibraryTypeFilter,
    val title: String,
    val subtitle: String,
    val topic: String,
    val difficulty: String?,
    val completionState: LearnCompletionFilter,
    val progressLabel: String,
    val externalUrl: String?,
    val linkedDomainId: String?,
    val isSeededSample: Boolean
)

data class LearnPracticeSummary(
    val pdDueReviews: Int,
    val pdCappedDueReviews: Int,
    val pdCompletedScenarios: Int,
    val pdTotalScenarios: Int,
    val pdAppliedChallenges: Int,
    val englishDueReviews: Int,
    val englishSpeakingSessions: Int,
    val feynmanDueRecall: Int,
    val feynmanTotalItems: Int,
    val totalDueNow: Int
)

data class LearnWorkspaceSnapshot(
    val todayStr: String,
    val continueItems: List<LearnContinueItem>,
    val hasRealSavedProgress: Boolean,
    val ecoSummary: LearningEcosystemSummarySnapshot,
    val curriculumReport: LearnCurriculumDepthReport,
    val domainDetails: List<LearnDomainDetail>,
    val categories: List<LearnCategoryEntry>,
    val practiceSummary: LearnPracticeSummary,
    val moneyLessonsDone: Int,
    val moneyLessonsTotal: Int,
    val moneyTracksCount: Int,
    val englishLessonTitle: String?,
    val englishCompletedLessons: Int,
    val englishTotalLessons: Int,
    val libraryItems: List<LearnLibraryResourceEntry>,
    val availableTopics: List<String>,
    val availableDifficulties: List<String>,
    val coursesCount: Int,
    val booksCount: Int,
    val clxPackagesCount: Int,
    val videosCount: Int,
    val explorationsCount: Int,
    val savedLearnedCount: Int
)

object LearnWorkspaceEngine {

    fun buildSnapshot(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): LearnWorkspaceSnapshot {
        val rawEco = state.learningEcosystem
        val rawEnglish = state.englishPracticeStudio
        val rawMoney = state.moneyPillar
        val ecoSummary = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(state, todayStr)
        val engState = EnglishPracticeStudioEngine.sanitizeState(rawEnglish)
        val engTotal = EnglishFlagshipCurriculumCatalog.orderedLessons().size
        val engDone = engState.lessonProgressById.values.count { it.completed }
        val engDue = EnglishPracticeStudioEngine.getDueReviewItems(engState, todayStr).size
        val engHasRealStart = rawEnglish != null && (
            rawEnglish.lessonProgressById.isNotEmpty() ||
                rawEnglish.speakingHistory.isNotEmpty() ||
                rawEnglish.scenarioProgressById.isNotEmpty() ||
                rawEnglish.lastPracticedDate != null
            )
        val engResumeLesson = if (engHasRealStart) {
            rawEnglish?.activeLessonId?.let { EnglishFlagshipCurriculumCatalog.lessonById(it) }
        } else null

        val moneyState = MoneyPillarEngine.sanitizeState(rawMoney)
        val moneyTotal = MoneyPillarCurriculumCatalog.lessons.size
        val moneyDone = moneyState.lessonProgress.values.count { it.exercisePassed }
        val moneyTracks = MoneyPillarCurriculumCatalog.tracks.size

        val dueLearnedItems = SpacedRepetitionEngine.getDueLearnedItems(state.learnedItems.orEmpty(), todayStr)
        val totalLearnedItems = state.learnedItems.orEmpty().size

        val curriculumReport = buildCurriculumDepthReport()
        val domainDetails = buildDomainDetails(rawEco, ecoSummary)
        val continueItems = buildContinueItems(
            state = state,
            rawEco = rawEco,
            rawEnglish = rawEnglish,
            rawMoney = rawMoney,
            ecoSummary = ecoSummary,
            engDue = engDue,
            feynmanDue = dueLearnedItems.size
        )

        val libraryItems = buildLibraryItems(state)
        val availableTopics = libraryItems.map { it.topic }.filter { it.isNotBlank() }.distinct().sorted()
        val availableDifficulties = libraryItems.mapNotNull { it.difficulty?.takeIf { d -> d.isNotBlank() } }.distinct().sorted()

        val coursesCount = state.courses.orEmpty().size
        val booksCount = state.bookResources.size
        val clxCount = state.clxLibrary?.packages?.size ?: 0
        val videosCount = state.videoResources.size
        val explorationsCount = state.explorationItems.orEmpty().size

        val categories = buildCategories(
            ecoSummary = ecoSummary,
            moneyDone = moneyDone,
            moneyTotal = moneyTotal,
            engDone = engDone,
            engTotal = engTotal,
            explorationsCount = explorationsCount,
            booksCount = booksCount,
            coursesCount = coursesCount
        )

        val practiceSummary = LearnPracticeSummary(
            pdDueReviews = ecoSummary.dueReviewCountTotal,
            pdCappedDueReviews = ecoSummary.cappedDueReviewCount,
            pdCompletedScenarios = ecoSummary.completedScenariosCount,
            pdTotalScenarios = ecoSummary.totalScenariosCount,
            pdAppliedChallenges = ecoSummary.totalAppliedChallenges,
            englishDueReviews = engDue,
            englishSpeakingSessions = engState.speakingHistory.size,
            feynmanDueRecall = dueLearnedItems.size,
            feynmanTotalItems = totalLearnedItems,
            totalDueNow = ecoSummary.dueReviewCountTotal + engDue + dueLearnedItems.size
        )

        val hasRealSavedProgress = continueItems.isNotEmpty() ||
            ecoSummary.completedLessonsCount > 0 ||
            engDone > 0 ||
            moneyDone > 0 ||
            totalLearnedItems > 0

        return LearnWorkspaceSnapshot(
            todayStr = todayStr,
            continueItems = continueItems,
            hasRealSavedProgress = hasRealSavedProgress,
            ecoSummary = ecoSummary,
            curriculumReport = curriculumReport,
            domainDetails = domainDetails,
            categories = categories,
            practiceSummary = practiceSummary,
            moneyLessonsDone = moneyDone,
            moneyLessonsTotal = moneyTotal,
            moneyTracksCount = moneyTracks,
            englishLessonTitle = engResumeLesson?.title,
            englishCompletedLessons = engDone,
            englishTotalLessons = engTotal,
            libraryItems = libraryItems,
            availableTopics = availableTopics,
            availableDifficulties = availableDifficulties,
            coursesCount = coursesCount,
            booksCount = booksCount,
            clxPackagesCount = clxCount,
            videosCount = videosCount,
            explorationsCount = explorationsCount,
            savedLearnedCount = totalLearnedItems
        )
    }

    fun filterLibraryItems(
        items: List<LearnLibraryResourceEntry>,
        typeFilter: LearnLibraryTypeFilter = LearnLibraryTypeFilter.ALL,
        topicFilter: String? = null,
        difficultyFilter: String? = null,
        domainFilter: String? = null,
        completionFilter: LearnCompletionFilter = LearnCompletionFilter.ALL,
        query: String = ""
    ): List<LearnLibraryResourceEntry> {
        val normQuery = query.trim().lowercase()
        val normTopic = topicFilter?.trim()?.takeIf { it.isNotBlank() && it != "all" }?.lowercase()
        val normDiff = difficultyFilter?.trim()?.takeIf { it.isNotBlank() && it != "all" }?.lowercase()
        val normDomain = domainFilter?.trim()?.takeIf { it.isNotBlank() && it != "all" }
        return items.filter { item ->
            val typeOk = typeFilter == LearnLibraryTypeFilter.ALL || item.type == typeFilter
            val topicOk = normTopic == null || item.topic.lowercase() == normTopic
            val diffOk = normDiff == null || item.difficulty?.lowercase() == normDiff
            val domainOk = normDomain == null || item.linkedDomainId == normDomain
            val completionOk = completionFilter == LearnCompletionFilter.ALL || item.completionState == completionFilter
            val queryOk = normQuery.isEmpty() ||
                item.title.lowercase().contains(normQuery) ||
                item.subtitle.lowercase().contains(normQuery) ||
                item.topic.lowercase().contains(normQuery)
            typeOk && topicOk && diffOk && domainOk && completionOk && queryOk
        }
    }

    private fun buildCurriculumDepthReport(): LearnCurriculumDepthReport {
        val lessons = PersonalDevelopmentCurriculumCatalog.orderedLessons()
        val core = lessons.count { !it.isOptional }
        val optional = lessons.count { it.isOptional }
        val validated = lessons.count { it.sourceValidationStatus == "validated_concept" }
        val framework = lessons.count { it.sourceValidationStatus == "framework" }
        val maxRank = lessons.maxOfOrNull { it.difficultyRank } ?: 0
        val hasAdvanced = maxRank >= 7
        val note = if (hasAdvanced) {
            "Includes advanced-level content."
        } else {
            "Current catalogue covers Foundations to Applied (ranks 1–$maxRank across ${PersonalDevelopmentCurriculumCatalog.DOMAINS.size} domains). Advanced/specialist psychology modules are planned, not yet available. Only $validated/${lessons.size} lessons carry validated-concept status; $framework/${lessons.size} are structured frameworks."
        }
        return LearnCurriculumDepthReport(
            totalDomains = PersonalDevelopmentCurriculumCatalog.DOMAINS.size,
            totalLessons = lessons.size,
            coreLessons = core,
            optionalLessons = optional,
            totalScenarios = PersonalDevelopmentCurriculumCatalog.SCENARIOS.size,
            validatedConceptLessons = validated,
            frameworkLessons = framework,
            maxDifficultyRank = maxRank,
            hasAdvancedContent = hasAdvanced,
            coverageNote = note
        )
    }

    private fun buildDomainDetails(
        rawEco: LearningEcosystemState?,
        ecoSummary: LearningEcosystemSummarySnapshot
    ): List<LearnDomainDetail> {
        val progressByLesson = rawEco?.lessonProgressById.orEmpty()
        val progressByScenario = rawEco?.scenarioProgressById.orEmpty()
        val appliedAll = rawEco?.appliedChallenges.orEmpty()
        val reviewsAll = rawEco?.reviewQueue.orEmpty()

        return ecoSummary.domainSnapshots.map { snap ->
            val domainLessons = PersonalDevelopmentCurriculumCatalog.lessonsForDomain(snap.domain.id)
            val validated = domainLessons.count { it.sourceValidationStatus == "validated_concept" }
            val framework = domainLessons.count { it.sourceValidationStatus == "framework" }
            val needsVal = domainLessons.count { it.sourceValidationStatus == "needs_research_validation" }
            val maxRank = domainLessons.maxOfOrNull { it.difficultyRank } ?: 0
            val inProg = domainLessons.firstOrNull { l ->
                val p = progressByLesson[l.id]
                p != null && !p.completed && (p.explored || p.attemptsCount > 0 || p.privateReflectionNote.isNotBlank())
            }?.id

            val exAttempted = domainLessons.sumOf { progressByLesson[it.id]?.attemptsCount ?: 0 }
            val exPassed = domainLessons.sumOf { progressByLesson[it.id]?.exerciseCorrect?.values?.count { ok -> ok } ?: 0 }
            val reflections = domainLessons.count { !progressByLesson[it.id]?.privateReflectionNote.isNullOrBlank() }
            val scDone = PersonalDevelopmentCurriculumCatalog.scenariosForDomain(snap.domain.id)
                .count { progressByScenario[it.id]?.completed == true }
            val applied = appliedAll.count { it.domainId == snap.domain.id }
            val recallResolved = reviewsAll.count { it.domainId == snap.domain.id && it.resolved }

            LearnDomainDetail(
                snapshot = snap,
                levelLabel = if (maxRank >= 7) "Foundations → Advanced" else "Foundations → Applied (No Advanced Yet)",
                availableStages = snap.pathway.stages.map { "${it.title} (${it.levelLabel})" },
                validatedCount = validated,
                frameworkCount = framework,
                needsValidationCount = needsVal,
                isAdvancedAvailable = maxRank >= 7,
                inProgressLessonId = inProg,
                evidenceCounts = LearnEvidenceBreakdown(
                    lessonsCompleted = snap.completedLessons,
                    lessonsTotal = snap.totalLessons,
                    exercisesAttempted = exAttempted,
                    exercisesPassed = exPassed,
                    scenariosCompleted = scDone,
                    scenariosTotal = snap.totalScenarios,
                    reflectionsLogged = reflections,
                    realWorldApplied = applied,
                    recallItemsResolved = recallResolved
                )
            )
        }
    }

    private fun buildContinueItems(
        state: AppState,
        rawEco: LearningEcosystemState?,
        rawEnglish: EnglishPracticeStudioState?,
        rawMoney: MoneyPillarState?,
        ecoSummary: LearningEcosystemSummarySnapshot,
        engDue: Int,
        feynmanDue: Int
    ): List<LearnContinueItem> {
        val out = mutableListOf<LearnContinueItem>()

        // 1. Personal Development unfinished/explored lesson or in-progress assessment
        if (rawEco != null) {
            val startedLessons = rawEco.lessonProgressById.values
                .filter { !it.completed && (it.explored || it.attemptsCount > 0 || it.exerciseSubmitted.isNotEmpty() || it.privateReflectionNote.isNotBlank()) }
                .sortedByDescending { it.lastTouchedAtMs }
            val activeCandidate = rawEco.activeLessonId
                ?.let { id -> startedLessons.firstOrNull { it.lessonId == id } }
                ?: startedLessons.firstOrNull()
            if (activeCandidate != null) {
                val spec = PersonalDevelopmentCurriculumCatalog.lessonById(activeCandidate.lessonId)
                val pathway = spec?.let { PersonalDevelopmentCurriculumCatalog.pathwayForDomain(it.domainId) }
                if (spec != null) {
                    val hasAssessmentInProgress = activeCandidate.exerciseSubmitted.isNotEmpty() || activeCandidate.attemptsCount > 0
                    out += LearnContinueItem(
                        id = "pd_lesson_${spec.id}",
                        kind = if (hasAssessmentInProgress) LearnContinueKind.PERSONAL_DEV_ASSESSMENT else LearnContinueKind.PERSONAL_DEV_LESSON,
                        sourceLabel = pathway?.title ?: "Personal Development",
                        title = spec.title,
                        subtitle = if (hasAssessmentInProgress) {
                            "Assessment in progress (${activeCandidate.attemptsCount} attempt(s))"
                        } else {
                            "Explored · ~${spec.estimatedMinutes}m"
                        },
                        actionLabel = if (hasAssessmentInProgress) "Resume Assessment" else "Resume Lesson",
                        targetDomainId = spec.domainId,
                        targetLessonId = spec.id
                    )
                }
            }

            // Unfinished Personal Dev scenario
            val activeScenario = rawEco.scenarioProgressById.values
                .filter { !it.completed && it.totalMovesCount > 0 }
                .maxByOrNull { it.lastUpdatedAtMs }
            if (activeScenario != null) {
                val scSpec = PersonalDevelopmentCurriculumCatalog.scenarioById(activeScenario.scenarioId)
                if (scSpec != null) {
                    out += LearnContinueItem(
                        id = "pd_sc_${scSpec.id}",
                        kind = LearnContinueKind.PERSONAL_DEV_SCENARIO,
                        sourceLabel = "Scenario Practice",
                        title = scSpec.title,
                        subtitle = "${activeScenario.totalMovesCount} move(s) completed",
                        actionLabel = "Resume Scenario",
                        targetDomainId = scSpec.domainId,
                        targetScenarioId = scSpec.id
                    )
                }
            }
        }

        // 2. Due recall (aggregate honest counts — never invent due items)
        val totalDue = ecoSummary.dueReviewCountTotal + engDue + feynmanDue
        if (totalDue > 0) {
            out += LearnContinueItem(
                id = "due_recall_summary",
                kind = LearnContinueKind.DUE_RECALL,
                sourceLabel = "Spaced Recall",
                title = "$totalDue item${if (totalDue == 1) "" else "s"} due for review",
                subtitle = buildString {
                    val parts = mutableListOf<String>()
                    if (ecoSummary.dueReviewCountTotal > 0) parts += "Personal Dev: ${ecoSummary.dueReviewCountTotal}"
                    if (engDue > 0) parts += "English: $engDue"
                    if (feynmanDue > 0) parts += "Recall cards: $feynmanDue"
                    append(parts.joinToString(" · "))
                },
                actionLabel = "Open Practice"
            )
        }

        // 3. English Practice Studio (only if genuinely started)
        if (rawEnglish != null) {
            val startedEng = rawEnglish.lessonProgressById.values.any { !it.completed && (it.masteryStatus != "unstarted" || it.attemptsCount > 0) } ||
                rawEnglish.lessonProgressById.isNotEmpty() ||
                rawEnglish.speakingHistory.isNotEmpty()
            if (startedEng && !rawEnglish.activeLessonId.isNullOrBlank()) {
                val engLesson = EnglishFlagshipCurriculumCatalog.lessonById(rawEnglish.activeLessonId)
                if (engLesson != null && rawEnglish.lessonProgressById[engLesson.id]?.completed != true) {
                    out += LearnContinueItem(
                        id = "eng_${engLesson.id}",
                        kind = LearnContinueKind.ENGLISH_LESSON,
                        sourceLabel = "English Practice Studio",
                        title = engLesson.title,
                        subtitle = "Saved speaking lesson",
                        actionLabel = "Resume English",
                        targetLessonId = engLesson.id
                    )
                }
            }
        }

        // 4. Financial literacy lesson (only if explored/started and not yet passed)
        if (rawMoney != null) {
            val inProgMoney = rawMoney.lessonProgress.values
                .filter { it.explored && !it.exercisePassed }
                .maxByOrNull { it.lastAttemptMs }
            if (inProgMoney != null) {
                val mLesson = MoneyPillarCurriculumCatalog.lessons.firstOrNull { it.id == inProgMoney.lessonId }
                if (mLesson != null) {
                    out += LearnContinueItem(
                        id = "money_${mLesson.id}",
                        kind = LearnContinueKind.MONEY_LESSON,
                        sourceLabel = "Financial Literacy",
                        title = mLesson.title,
                        subtitle = "~${mLesson.estimatedMinutes}m · Track lesson",
                        actionLabel = "Resume Lesson",
                        targetLessonId = mLesson.id
                    )
                }
            }
        }

        // 5. In-progress Course
        val activeCourse = state.courses.orEmpty().firstOrNull { c ->
            val prog = CourseAndLearningProgressionEngine.computeCourseProgress(c)
            c.status == "active" && prog.nextLesson != null
        }
        if (activeCourse != null) {
            val prog = CourseAndLearningProgressionEngine.computeCourseProgress(activeCourse)
            val next = prog.nextLesson
            if (next != null) {
                out += LearnContinueItem(
                    id = "course_${activeCourse.id}",
                    kind = LearnContinueKind.COURSE_LESSON,
                    sourceLabel = activeCourse.title,
                    title = next.title,
                    subtitle = "${prog.completedLessons}/${prog.totalLessons} lessons done",
                    actionLabel = "Open Library",
                    targetCourseId = activeCourse.id
                )
            }
        }

        // 6. Book currently reading
        val activeBook = state.bookResources.firstOrNull { it.status == "reading" }
        if (activeBook != null) {
            val pct = LibraryResourceEngine.calcReadingPercent(activeBook.pagesRead, activeBook.totalPages, activeBook.chapters)
            out += LearnContinueItem(
                id = "book_${activeBook.id}",
                kind = LearnContinueKind.BOOK,
                sourceLabel = "Reading",
                title = activeBook.title,
                subtitle = "$pct% read · ${activeBook.author.ifBlank { "Book" }}",
                actionLabel = "Open Library"
            )
        }

        // 7. .clx pack with real progress started
        val clxLib = state.clxLibrary
        if (clxLib != null) {
            val startedEntry = clxLib.progressByPackage.entries.firstOrNull { (pkgId, prog) ->
                pkgId in clxLib.packages && prog.completedUnitIds.isNotEmpty()
            }
            if (startedEntry != null) {
                val pkg = clxLib.packages[startedEntry.key]
                val units = pkg?.let { ClxLearningEngine.listUnits(it) }.orEmpty()
                val nextUnit = units.firstOrNull { it.id !in startedEntry.value.completedUnitIds }
                if (pkg != null && nextUnit != null) {
                    out += LearnContinueItem(
                        id = "clx_${pkg.manifest.packageId}",
                        kind = LearnContinueKind.CLX_UNIT,
                        sourceLabel = ".clx Pack · ${pkg.manifest.title}",
                        title = nextUnit.title,
                        subtitle = "${startedEntry.value.completedUnitIds.size}/${units.size} units done",
                        actionLabel = "Open Library",
                        targetPackageId = pkg.manifest.packageId
                    )
                }
            }
        }

        return out
    }

    private fun buildCategories(
        ecoSummary: LearningEcosystemSummarySnapshot,
        moneyDone: Int,
        moneyTotal: Int,
        engDone: Int,
        engTotal: Int,
        explorationsCount: Int,
        booksCount: Int,
        coursesCount: Int
    ): List<LearnCategoryEntry> {
        fun domCount(domId: String): String {
            val s = ecoSummary.domainSnapshots.firstOrNull { it.domain.id == domId } ?: return "0 lessons"
            return "${s.completedLessons}/${s.totalLessons} lessons"
        }
        return listOf(
            LearnCategoryEntry("cat_psych", "Psychology", "Attention, memory & self-understanding", "learning", domCount("dom_psych"), "pd_domain", "dom_psych"),
            LearnCategoryEntry("cat_social", "Human Behaviour", "Needs, incentives, trust & autonomy", "relationships", domCount("dom_social"), "pd_domain", "dom_social"),
            LearnCategoryEntry("cat_comm", "Communication", "Listening, boundaries & clarity", "relationships", domCount("dom_comm"), "pd_domain", "dom_comm"),
            LearnCategoryEntry("cat_critical", "Critical Thinking", "Evidence, fallacies & trade-offs", "mind", domCount("dom_critical"), "pd_domain", "dom_critical"),
            LearnCategoryEntry("cat_emotion", "Emotional Skills", "Granularity, stress & regulation", "joy", domCount("dom_emotion"), "pd_domain", "dom_emotion"),
            LearnCategoryEntry("cat_habits", "Habits & Effectiveness", "Cues, routines & setback recovery", "body", domCount("dom_habits"), "pd_domain", "dom_habits"),
            LearnCategoryEntry("cat_finlit", "Financial Literacy", "Economics & literacy lessons (ledger stays in You → Money)", "systems", "$moneyDone/$moneyTotal lessons", "money_learn"),
            LearnCategoryEntry("cat_english", "English & Language", "Speaking drills & fluency scenarios", "relationships", "$engDone/$engTotal lessons", "english"),
            LearnCategoryEntry("cat_general", "General Knowledge", "Explorations & open research questions", "joy", "$explorationsCount item(s)", "exploration"),
            LearnCategoryEntry("cat_books_courses", "Books & Courses", "Reading tracker, syllabi & .clx packs", "deep-work", "$booksCount books · $coursesCount courses", "library")
        )
    }

    private fun buildLibraryItems(state: AppState): List<LearnLibraryResourceEntry> {
        val out = mutableListOf<LearnLibraryResourceEntry>()

        state.bookResources.forEach { book ->
            val pct = LibraryResourceEngine.calcReadingPercent(book.pagesRead, book.totalPages, book.chapters)
            val comp = when {
                book.status == "completed" || pct >= 100 -> LearnCompletionFilter.COMPLETED
                book.status == "reading" || pct > 0 -> LearnCompletionFilter.IN_PROGRESS
                else -> LearnCompletionFilter.NOT_STARTED
            }
            out += LearnLibraryResourceEntry(
                id = "book_${book.id}",
                type = LearnLibraryTypeFilter.BOOK,
                title = book.title,
                subtitle = book.author.ifBlank { book.subtitle.ifBlank { "Book resource" } },
                topic = book.category.ifBlank { "Books" },
                difficulty = null,
                completionState = comp,
                progressLabel = if (comp == LearnCompletionFilter.COMPLETED) "Completed" else "$pct% read",
                externalUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(book.externalUrl),
                linkedDomainId = book.linkedDomainId,
                isSeededSample = LibraryResourceEngine.isSeededSampleBook(book)
            )
        }

        state.courses.orEmpty().forEach { course ->
            val prog = CourseAndLearningProgressionEngine.computeCourseProgress(course)
            val comp = when {
                course.status == "completed" || (prog.totalLessons > 0 && prog.completedLessons == prog.totalLessons) -> LearnCompletionFilter.COMPLETED
                course.status == "active" || prog.completedLessons > 0 -> LearnCompletionFilter.IN_PROGRESS
                else -> LearnCompletionFilter.NOT_STARTED
            }
            out += LearnLibraryResourceEntry(
                id = "course_${course.id}",
                type = LearnLibraryTypeFilter.COURSE,
                title = course.title,
                subtitle = course.providerOrInstructor.ifBlank { course.subtitle.ifBlank { "Course" } },
                topic = course.category.ifBlank { "Courses" },
                difficulty = course.difficulty.takeIf { it.isNotBlank() },
                completionState = comp,
                progressLabel = "${prog.completedLessons}/${prog.totalLessons} lessons",
                externalUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(course.externalUrl),
                linkedDomainId = course.linkedDomainId,
                isSeededSample = CourseAndLearningProgressionEngine.isSeededSampleCourse(course)
            )
        }

        val clxLib = state.clxLibrary
        clxLib?.packages?.values.orEmpty().forEach { pkg ->
            val units = ClxLearningEngine.listUnits(pkg)
            val doneCount = clxLib?.progressByPackage?.get(pkg.manifest.packageId)?.completedUnitIds?.size ?: 0
            val comp = when {
                units.isNotEmpty() && doneCount >= units.size -> LearnCompletionFilter.COMPLETED
                doneCount > 0 -> LearnCompletionFilter.IN_PROGRESS
                else -> LearnCompletionFilter.NOT_STARTED
            }
            out += LearnLibraryResourceEntry(
                id = "clx_${pkg.manifest.packageId}",
                type = LearnLibraryTypeFilter.CLX,
                title = pkg.manifest.title,
                subtitle = pkg.manifest.subtitle.ifBlank { ".clx learning pack" },
                topic = pkg.manifest.domainTags.firstOrNull().orEmpty().ifBlank { "Learning Pack" },
                difficulty = pkg.manifest.difficultyRange.takeIf { it.isNotBlank() },
                completionState = comp,
                progressLabel = "$doneCount/${units.size} units",
                externalUrl = null,
                linkedDomainId = null,
                isSeededSample = false
            )
        }

        state.videoResources.forEach { vid ->
            val safeUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(vid.url)
            out += LearnLibraryResourceEntry(
                id = "vid_${vid.id}",
                type = LearnLibraryTypeFilter.VIDEO,
                title = vid.title,
                subtitle = vid.durationLabel.ifBlank { if (safeUrl == null) "No link attached" else "External video" },
                topic = vid.category.ifBlank { "Videos" },
                difficulty = null,
                completionState = if ((vid.playCount ?: 0) > 0) LearnCompletionFilter.IN_PROGRESS else LearnCompletionFilter.NOT_STARTED,
                progressLabel = if (safeUrl == null) "Link missing" else "External link",
                externalUrl = safeUrl,
                linkedDomainId = vid.linkedDomainId,
                isSeededSample = LibraryResourceEngine.isSeededSampleVideo(vid)
            )
        }

        state.explorationItems.orEmpty().forEach { exp ->
            val comp = when (exp.status.lowercase()) {
                "completed", "done", "archived" -> LearnCompletionFilter.COMPLETED
                "active", "exploring", "in_progress" -> LearnCompletionFilter.IN_PROGRESS
                else -> LearnCompletionFilter.NOT_STARTED
            }
            val firstSafeUrl = exp.savedResources.firstNotNullOfOrNull { sr ->
                sr.url?.let { SafeExternalLinkPolicy.normalizeSafeHttpUrl(it) }
            }
            out += LearnLibraryResourceEntry(
                id = "exp_${exp.id}",
                type = LearnLibraryTypeFilter.EXPLORATION,
                title = exp.title,
                subtitle = exp.description.ifBlank { "${exp.researchQuestions.size} question(s)" },
                topic = exp.pillar?.takeIf { it.isNotBlank() } ?: exp.type.ifBlank { "Explorations" },
                difficulty = null,
                completionState = comp,
                progressLabel = exp.status.replaceFirstChar { it.uppercase() },
                externalUrl = firstSafeUrl,
                linkedDomainId = null,
                isSeededSample = false
            )
        }

        state.learnedItems.orEmpty().forEach { li ->
            out += LearnLibraryResourceEntry(
                id = "learned_${li.id}",
                type = LearnLibraryTypeFilter.SAVED,
                title = li.title,
                subtitle = li.takeaway.ifBlank { li.keyTakeaway.orEmpty().ifBlank { "Saved learning note" } },
                topic = li.category?.takeIf { it.isNotBlank() } ?: li.domain?.takeIf { it.isNotBlank() } ?: "Saved Notes",
                difficulty = null,
                completionState = LearnCompletionFilter.COMPLETED,
                progressLabel = li.sourceType?.replaceFirstChar { it.uppercase() } ?: "Saved",
                externalUrl = null,
                linkedDomainId = null,
                isSeededSample = false
            )
        }

        return out
    }
}
