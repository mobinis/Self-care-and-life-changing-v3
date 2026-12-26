package com.selfcarehero.nativeapp.domain

import java.util.Locale

/**
 * Pure Kotlin local-first global search & privacy coordinator across Cairn's canonical stores.
 *
 * Architectural guarantees:
 * - Zero duplicate databases or background mirror copies: queries live `AppState`, static catalogs,
 *   and live `journalRecords` + `isUnlocked` directly on demand.
 * - Zero Android framework dependencies (fast JVM unit testing).
 * - Strict Journal & Weekly Review privacy enforcement: when `pinLockEnabled && lockJournal && !isUnlocked`,
 *   journal entries are never scanned, indexed, or previewed; locking immediately revokes search visibility.
 * - Strict Money privacy enforcement: when `moneyPillar.privacyMasked == true`, financial amounts
 *   and sensitive ledger notes are masked and excluded from previews.
 * - Predictable relevance ranking:
 *   Exact title > Title prefix > Title match > Description/metadata match,
 *   using active/open status and recency solely as bounded tie-breakers.
 */

enum class GlobalSearchFilterCategory(val id: String, val label: String) {
    ALL("all", "All"),
    TASKS_HABITS("tasks_habits", "Tasks & Habits"),
    GOALS_PROJECTS("goals_projects", "Goals & Projects"),
    LEARNING("learning", "Lessons"),
    NOTES_VAULT("notes_vault", "Notes & Atlas"),
    RESOURCES("resources", "Resources"),
    MONEY("money", "Money"),
    JOURNAL("journal", "Journal")
}

enum class GlobalSearchActionKind(val id: String) {
    OPEN_PLAN_TASKS("open_plan_tasks"),
    OPEN_TIME_BLOCK("open_time_block"),
    OPEN_PLAN_GOALS("open_plan_goals"),
    OPEN_PLAN_INITIATIVES("open_plan_initiatives"),
    OPEN_SYSTEMS("open_systems"),
    OPEN_MINDMAP("open_mindmap"),
    OPEN_PD_DOMAIN("open_pd_domain"),
    OPEN_PD_LESSON("open_pd_lesson"),
    OPEN_PD_SCENARIO("open_pd_scenario"),
    OPEN_ENGLISH_LESSON("open_english_lesson"),
    OPEN_WHOLE_LIFE_DOMAIN("open_whole_life_domain"),
    OPEN_MONEY_TAB("open_money_tab"),
    OPEN_MONEY_LESSON("open_money_lesson"),
    OPEN_MONEY_VENTURE("open_money_venture"),
    OPEN_FIELDBOOK("open_fieldbook"),
    OPEN_THINGS_LEARNED("open_things_learned"),
    OPEN_LIFE_ATLAS("open_life_atlas"),
    OPEN_LIBRARY("open_library"),
    OPEN_CLX_PACKAGE("open_clx_package"),
    OPEN_EXPLORATION("open_exploration"),
    OPEN_REFLECT("open_reflect"),
    QUICK_ADD_TASK("quick_add_task"),
    OPEN_RESOURCE_CAPTURE("open_resource_capture"),
    OPEN_VAULT_RESOURCES("open_vault_resources"),
    OPEN_VAULT_INBOX("open_vault_inbox")
}

data class GlobalSearchResult(
    val id: String,
    val category: GlobalSearchFilterCategory,
    val typeLabel: String,
    val title: String,
    val subtitle: String,
    val badge: String?,
    val categoryKey: String,
    val score: Int,
    val actionKind: GlobalSearchActionKind,
    val targetId: String? = null,
    val secondaryId: String? = null,
    val isProtectedSensitive: Boolean = false
)

data class GlobalSearchSuggestion(
    val id: String,
    val label: String,
    val subtitle: String,
    val badge: String,
    val categoryKey: String,
    val actionKind: GlobalSearchActionKind,
    val targetId: String? = null
)

data class GlobalSearchResponse(
    val query: String,
    val selectedFilter: GlobalSearchFilterCategory,
    val results: List<GlobalSearchResult>,
    val totalMatchCount: Int,
    val countsByCategory: Map<GlobalSearchFilterCategory, Int>,
    val journalLocked: Boolean,
    val reviewsLocked: Boolean,
    val journalAccessNote: String?,
    val isMoneyMasked: Boolean,
    val emptyQuerySuggestions: List<GlobalSearchSuggestion>
) {
    override fun toString(): String {
        return "GlobalSearchResponse(" +
            "query=<redacted len=${query.length}>, " +
            "selectedFilter=$selectedFilter, " +
            "results=$results, " +
            "totalMatchCount=$totalMatchCount, " +
            "countsByCategory=$countsByCategory, " +
            "journalLocked=$journalLocked, " +
            "reviewsLocked=$reviewsLocked, " +
            "journalAccessNote=$journalAccessNote, " +
            "isMoneyMasked=$isMoneyMasked, " +
            "emptyQuerySuggestions=$emptyQuerySuggestions" +
            ")"
    }
}

object GlobalSearchEngine {

    private val TOKEN_SPLIT_RE = Regex("[^\\p{L}\\p{N}]+")
    private val WORD_BOUNDARY_CACHE_CLEAN_RE = Regex("\\s+")

    private const val TIER_EXACT_TITLE = 1_000_000
    private const val TIER_PREFIX_TITLE = 700_000
    private const val TIER_TITLE_MATCH = 420_000
    private const val TIER_META_MATCH = 150_000

    fun search(
        state: AppState,
        query: String,
        selectedFilter: GlobalSearchFilterCategory = GlobalSearchFilterCategory.ALL,
        journalRecords: List<JournalHubRecord> = emptyList(),
        isUnlocked: Boolean = false,
        maxResults: Int = 80
    ): GlobalSearchResponse {
        val trimmedQuery = query.trim()
        val journalLocked = state.pinLockEnabled && state.lockJournal && !isUnlocked
        val reviewsLocked = state.pinLockEnabled && (state.lockReviews == true) && !isUnlocked
        val moneyMasked = state.moneyPillar?.privacyMasked == true

        val journalNote = if (journalLocked) {
            "Journal entries are excluded from search while App Lock is engaged. Unlock in Journal to include them."
        } else {
            null
        }

        val suggestions = buildEmptyQuerySuggestions(
            state = state,
            journalLocked = journalLocked
        )

        if (trimmedQuery.isEmpty()) {
            return GlobalSearchResponse(
                query = "",
                selectedFilter = selectedFilter,
                results = emptyList(),
                totalMatchCount = 0,
                countsByCategory = emptyMap(),
                journalLocked = journalLocked,
                reviewsLocked = reviewsLocked,
                journalAccessNote = journalNote,
                isMoneyMasked = moneyMasked,
                emptyQuerySuggestions = suggestions
            )
        }

        val normQuery = normalize(trimmedQuery)
        val tokens = tokenize(normQuery)
        if (normQuery.isEmpty() || tokens.isEmpty()) {
            return GlobalSearchResponse(
                query = trimmedQuery,
                selectedFilter = selectedFilter,
                results = emptyList(),
                totalMatchCount = 0,
                countsByCategory = emptyMap(),
                journalLocked = journalLocked,
                reviewsLocked = reviewsLocked,
                journalAccessNote = journalNote,
                isMoneyMasked = moneyMasked,
                emptyQuerySuggestions = suggestions
            )
        }

        val matches = mutableListOf<GlobalSearchResult>()

        fun consider(
            id: String,
            category: GlobalSearchFilterCategory,
            typeLabel: String,
            title: String,
            subtitle: String,
            badge: String?,
            categoryKey: String,
            keywords: String = "",
            activeTieBreak: Int = 0,
            recencyMs: Long = 0L,
            actionKind: GlobalSearchActionKind,
            targetId: String? = null,
            secondaryId: String? = null,
            isProtectedSensitive: Boolean = false
        ) {
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty()) return
            val relevance = scoreMatch(
                normQuery = normQuery,
                tokens = tokens,
                rawTitle = cleanTitle,
                rawMetadata = if (keywords.isBlank()) subtitle else "$subtitle $keywords"
            )
            if (relevance <= 0) return

            val recencyTie = computeBoundedRecencyBonus(recencyMs)
            val totalScore = relevance + activeTieBreak.coerceIn(0, 300) + recencyTie
            matches += GlobalSearchResult(
                id = id,
                category = category,
                typeLabel = typeLabel,
                title = cleanTitle,
                subtitle = subtitle.trim().ifBlank { typeLabel },
                badge = badge,
                categoryKey = categoryKey,
                score = totalScore,
                actionKind = actionKind,
                targetId = targetId,
                secondaryId = secondaryId,
                isProtectedSensitive = isProtectedSensitive
            )
        }

        // 1. Tasks & Time Blocks
        state.connectedTasks.orEmpty().forEach { task ->
            val isOpen = task.status != "done" && task.status != "completed" && task.status != "archived"
            val statusLabel = when (task.status) {
                "done", "completed" -> "Done"
                "in_progress" -> "In Progress"
                else -> "To Do"
            }
            val meta = listOfNotNull(
                statusLabel,
                task.priority.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                task.scheduledDate?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            val sub = listOfNotNull(
                meta.takeIf { it.isNotBlank() },
                task.description?.takeIf { it.isNotBlank() }?.take(72)
            ).joinToString(" — ")
            consider(
                id = "task_${task.id}",
                category = GlobalSearchFilterCategory.TASKS_HABITS,
                typeLabel = "Task",
                title = task.title,
                subtitle = sub,
                badge = statusLabel,
                categoryKey = "systems",
                keywords = "${task.pillar} ${task.tags.joinToString(" ")} ${task.notes.orEmpty()}",
                activeTieBreak = if (isOpen) 220 else 20,
                recencyMs = task.updatedAt.coerceAtLeast(task.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_TASKS,
                targetId = task.id
            )
        }

        val seenBlockIds = HashSet<String>()
        state.timeBlocks.orEmpty().forEach { block ->
            if (seenBlockIds.add(block.id)) {
                val isDone = block.completed || block.status == "completed"
                val sub = listOfNotNull(
                    block.date.takeIf { it.isNotBlank() },
                    block.scheduledTime.takeIf { it.isNotBlank() },
                    "${block.estimatedDurationMinutes}m",
                    block.notes?.takeIf { it.isNotBlank() }?.take(60)
                ).joinToString(" · ")
                consider(
                    id = "tb_${block.id}",
                    category = GlobalSearchFilterCategory.TASKS_HABITS,
                    typeLabel = "Time Block",
                    title = block.title,
                    subtitle = sub,
                    badge = if (isDone) "Completed" else "Scheduled",
                    categoryKey = block.category.ifBlank { "deep-work" },
                    keywords = "${block.category} ${block.tags.orEmpty().joinToString(" ")} ${block.actualNotes.orEmpty()}",
                    activeTieBreak = if (!isDone) 200 else 15,
                    actionKind = GlobalSearchActionKind.OPEN_TIME_BLOCK,
                    targetId = block.id
                )
            }
        }
        state.connectedTimeBlocks.orEmpty().forEach { block ->
            if (seenBlockIds.add(block.id)) {
                val isDone = block.isCompleted == true || block.outcome == "completed"
                val sub = listOfNotNull(
                    block.date.takeIf { it.isNotBlank() },
                    block.startTime.takeIf { it.isNotBlank() },
                    "${block.estimatedDurationMinutes}m",
                    block.notes?.takeIf { it.isNotBlank() }?.take(60)
                ).joinToString(" · ")
                consider(
                    id = "ctb_${block.id}",
                    category = GlobalSearchFilterCategory.TASKS_HABITS,
                    typeLabel = "Time Block",
                    title = block.title,
                    subtitle = sub,
                    badge = if (isDone) "Completed" else "Scheduled",
                    categoryKey = block.category.ifBlank { "deep-work" },
                    keywords = "${block.category} ${block.tags.joinToString(" ")}",
                    activeTieBreak = if (!isDone) 190 else 15,
                    recencyMs = block.updatedAt.coerceAtLeast(block.createdAt),
                    actionKind = GlobalSearchActionKind.OPEN_TIME_BLOCK,
                    targetId = block.id
                )
            }
        }

        // 2. Habits, Routines, Life Systems, Mind Map Concepts
        state.nodes.filterNot(MindMapEngine::isArchived).forEach { node ->
            val isHabitOrSkill = node.p != "0" && node.nature in setOf("habit", "skill", "technique")
            if (isHabitOrSkill) {
                val label = when (node.nature) {
                    "skill" -> "Skill Habit"
                    "technique" -> "Technique"
                    else -> "Habit"
                }
                val sub = listOfNotNull(
                    node.routineTime?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                    node.ifThenAnchor?.takeIf { it.isNotBlank() }?.let { "Cue: $it" },
                    node.description?.takeIf { it.isNotBlank() }?.take(70)
                ).joinToString(" · ")
                consider(
                    id = "habit_${node.id}",
                    category = GlobalSearchFilterCategory.TASKS_HABITS,
                    typeLabel = label,
                    title = "${node.e} ${node.n}".trim(),
                    subtitle = sub.ifBlank { "$label · target ${node.g}" },
                    badge = node.priority?.replaceFirstChar { it.uppercase() } ?: "Active",
                    categoryKey = "systems",
                    keywords = "${node.n} ${node.note.orEmpty()} ${node.whyLearn.orEmpty()} ${node.microDrillPrompt.orEmpty()}",
                    activeTieBreak = 180,
                    actionKind = GlobalSearchActionKind.OPEN_PLAN_TASKS,
                    targetId = node.id
                )
            } else {
                val sub = listOfNotNull(
                    if (node.p == "0") "Root Pillar" else "Mind Map Concept",
                    node.description?.takeIf { it.isNotBlank() }?.take(72),
                    node.whyLearn?.takeIf { it.isNotBlank() }?.take(72)
                ).joinToString(" · ")
                consider(
                    id = "node_${node.id}",
                    category = GlobalSearchFilterCategory.NOTES_VAULT,
                    typeLabel = "Mind Map",
                    title = "${node.e} ${node.n}".trim(),
                    subtitle = sub,
                    badge = if (node.p == "0") "Root" else "Concept",
                    categoryKey = "systems",
                    keywords = "${node.n} ${node.note.orEmpty()} ${node.lifeBenefits.orEmpty()}",
                    activeTieBreak = 130,
                    actionKind = GlobalSearchActionKind.OPEN_MINDMAP,
                    targetId = node.id
                )
            }
        }

        state.routines.forEach { routine ->
            val sub = listOfNotNull(
                routine.targetTime.replaceFirstChar { it.uppercase() },
                "${routine.steps.size} step(s)",
                routine.description.takeIf { it.isNotBlank() }?.take(72)
            ).joinToString(" · ")
            consider(
                id = "routine_${routine.id}",
                category = GlobalSearchFilterCategory.TASKS_HABITS,
                typeLabel = "Routine",
                title = "${routine.icon} ${routine.name}".trim(),
                subtitle = sub,
                badge = "Routine",
                categoryKey = "systems",
                keywords = "${routine.name} ${routine.steps.joinToString(" ") { it.name }}",
                activeTieBreak = 170,
                actionKind = GlobalSearchActionKind.OPEN_PLAN_TASKS,
                targetId = routine.id
            )
        }

        state.systems.orEmpty().filterNot { it.status == "archived" }.forEach { sys ->
            val sub = listOfNotNull(
                sys.preferredTime.replaceFirstChar { it.uppercase() },
                sys.area?.takeIf { it.isNotBlank() },
                sys.purpose.takeIf { it.isNotBlank() }?.take(72)
            ).joinToString(" · ")
            consider(
                id = "sys_${sys.id}",
                category = GlobalSearchFilterCategory.TASKS_HABITS,
                typeLabel = "Life System",
                title = "${sys.icon} ${sys.name}".trim(),
                subtitle = sub,
                badge = sys.status.replaceFirstChar { it.uppercase() },
                categoryKey = "systems",
                keywords = "${sys.name} ${sys.whyItMatters.orEmpty()} ${sys.minimum.title} ${sys.standard.title} ${sys.trigger.orEmpty()}",
                activeTieBreak = if (sys.status == "active") 185 else 60,
                recencyMs = sys.updatedAt.coerceAtLeast(sys.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_SYSTEMS,
                targetId = sys.id
            )
        }

        // 3. Goals & Projects / Initiatives
        state.connectedGoals.orEmpty().forEach { goal ->
            val isOpen = goal.status != "completed" && goal.status != "archived"
            val sub = listOfNotNull(
                "${goal.progressPercent}% complete",
                goal.targetDate?.takeIf { it.isNotBlank() }?.let { "Due $it" },
                goal.description.takeIf { it.isNotBlank() }?.take(72)
            ).joinToString(" · ")
            consider(
                id = "goal_${goal.id}",
                category = GlobalSearchFilterCategory.GOALS_PROJECTS,
                typeLabel = "Goal",
                title = goal.title,
                subtitle = sub,
                badge = goal.status.replaceFirstChar { it.uppercase() },
                categoryKey = "deep-work",
                keywords = "${goal.tags.joinToString(" ")} ${goal.notes.orEmpty()} ${goal.milestones.joinToString(" ") { it.title }}",
                activeTieBreak = if (isOpen) 230 else 30,
                recencyMs = goal.updatedAt.coerceAtLeast(goal.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_GOALS,
                targetId = goal.id
            )
        }

        state.roadmapGoals.forEach { rg ->
            val isOpen = rg.status != "completed" && rg.status != "archived"
            val stepCount = state.roadmapSteps.count { it.goalId == rg.id && it.isArchived != true }
            val sub = listOfNotNull(
                rg.status.replaceFirstChar { it.uppercase() },
                if (stepCount > 0) "$stepCount milestone step(s)" else null,
                rg.targetCompletionDate?.takeIf { it.isNotBlank() }?.let { "Target $it" },
                rg.description.takeIf { it.isNotBlank() }?.take(64)
            ).joinToString(" · ")
            consider(
                id = "roadmap_${rg.id}",
                category = GlobalSearchFilterCategory.GOALS_PROJECTS,
                typeLabel = "Roadmap Project",
                title = rg.title,
                subtitle = sub,
                badge = rg.priority.replaceFirstChar { it.uppercase() },
                categoryKey = "deep-work",
                keywords = rg.notes,
                activeTieBreak = if (isOpen) 215 else 25,
                recencyMs = rg.updatedAt.coerceAtLeast(rg.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_INITIATIVES,
                targetId = rg.id
            )
        }

        state.measurableTargets.filterNot { it.status == "archived" }.forEach { target ->
            val sub = "${target.currentProgress}/${target.targetValue} ${target.unit}".trim() +
                if (target.description.isNotBlank()) " · ${target.description.take(60)}" else ""
            consider(
                id = "target_${target.id}",
                category = GlobalSearchFilterCategory.GOALS_PROJECTS,
                typeLabel = "Target",
                title = "${target.icon} ${target.title}".trim(),
                subtitle = sub,
                badge = target.trackingPeriod.replaceFirstChar { it.uppercase() },
                categoryKey = "deep-work",
                keywords = "${target.category} ${target.notes}",
                activeTieBreak = if (target.status == "active") 175 else 30,
                recencyMs = target.updatedAt.coerceAtLeast(target.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_GOALS,
                targetId = target.id
            )
        }

        state.transformationCycles.orEmpty().forEach { cycle ->
            val title = cycle.reflectionNotes?.takeIf { it.isNotBlank() }?.take(64)
                ?: "Transformation Cycle (${cycle.startDate} → ${cycle.endDate})"
            consider(
                id = "cycle_${cycle.id}",
                category = GlobalSearchFilterCategory.GOALS_PROJECTS,
                typeLabel = "Cycle",
                title = title,
                subtitle = "${cycle.status.replaceFirstChar { it.uppercase() }} · ${cycle.startDate} to ${cycle.endDate}",
                badge = "Cycle",
                categoryKey = "deep-work",
                keywords = cycle.reflectionNotes.orEmpty(),
                activeTieBreak = if (cycle.status == "active") 160 else 20,
                recencyMs = cycle.updatedAt.coerceAtLeast(cycle.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_INITIATIVES,
                targetId = cycle.id
            )
        }

        state.futureHorizonPlans.orEmpty().forEach { plan ->
            consider(
                id = "horizon_${plan.id}",
                category = GlobalSearchFilterCategory.GOALS_PROJECTS,
                typeLabel = "Horizon Initiative",
                title = plan.title,
                subtitle = listOfNotNull(
                    plan.startDate.takeIf { it.isNotBlank() },
                    plan.category.replaceFirstChar { it.uppercase() },
                    plan.description.takeIf { it.isNotBlank() }?.take(64)
                ).joinToString(" · "),
                badge = plan.status.replaceFirstChar { it.uppercase() },
                categoryKey = "deep-work",
                keywords = "${plan.notes.orEmpty()} ${plan.woopOutcome.orEmpty()}",
                activeTieBreak = if (plan.status != "completed") 155 else 20,
                recencyMs = plan.updatedAt.coerceAtLeast(plan.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_PLAN_INITIATIVES,
                targetId = plan.id
            )
        }

        // 4. Lessons, Pathways, Scenarios, Whole-Life Domains, Financial Literacy
        val eco = state.learningEcosystem
        PersonalDevelopmentCurriculumCatalog.DOMAINS.forEach { dom ->
            consider(
                id = "pd_dom_${dom.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Pathway Domain",
                title = dom.title,
                subtitle = dom.subtitle,
                badge = "Domain ${dom.code}",
                categoryKey = dom.categoryKey,
                keywords = "${dom.shortTitle} ${dom.whyItMatters} ${dom.competencies.joinToString(" ") { it.title }}",
                activeTieBreak = if (eco?.preferredDomainIds?.contains(dom.id) == true) 160 else 90,
                actionKind = GlobalSearchActionKind.OPEN_PD_DOMAIN,
                targetId = dom.id
            )
        }

        PersonalDevelopmentCurriculumCatalog.orderedLessons().forEach { lesson ->
            val progress = eco?.lessonProgressById?.get(lesson.id)
            val statusBadge = when {
                progress?.completed == true -> "Completed"
                progress?.explored == true -> "In Progress"
                lesson.isOptional -> "Optional"
                else -> "${lesson.estimatedMinutes}m"
            }
            val domainTitle = PersonalDevelopmentCurriculumCatalog.domainById(lesson.domainId)?.shortTitle ?: "Personal Dev"
            consider(
                id = "pd_les_${lesson.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Personal Dev Lesson",
                title = lesson.title,
                subtitle = "$domainTitle · ${lesson.summary}",
                badge = statusBadge,
                categoryKey = "learning",
                keywords = "${lesson.whyItMatters} ${lesson.coreExplanation.take(120)} ${lesson.researchTag}",
                activeTieBreak = if (progress?.explored == true && progress.completed != true) 190 else 85,
                recencyMs = progress?.lastTouchedAtMs ?: 0L,
                actionKind = GlobalSearchActionKind.OPEN_PD_LESSON,
                targetId = lesson.id,
                secondaryId = lesson.domainId
            )
        }

        PersonalDevelopmentScenariosCatalog.SCENARIOS.forEach { sc ->
            val prog = eco?.scenarioProgressById?.get(sc.id)
            val badge = when {
                prog?.completed == true -> "Completed"
                prog != null -> "In Progress"
                else -> "Scenario"
            }
            consider(
                id = "pd_sc_${sc.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Applied Scenario",
                title = sc.title,
                subtitle = sc.subtitle,
                badge = badge,
                categoryKey = "learning",
                keywords = "${sc.learningObjective} ${sc.transferableLesson}",
                activeTieBreak = 80,
                actionKind = GlobalSearchActionKind.OPEN_PD_SCENARIO,
                targetId = sc.id,
                secondaryId = sc.domainId
            )
        }

        val engState = state.englishPracticeStudio
        EnglishFlagshipCurriculumCatalog.orderedLessons().forEach { lesson ->
            val prog = engState?.lessonProgressById?.get(lesson.id)
            val badge = when {
                prog?.completed == true -> "Completed"
                (prog?.attemptsCount ?: 0) > 0 -> "In Progress"
                else -> "English"
            }
            consider(
                id = "eng_les_${lesson.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "English Lesson",
                title = lesson.title,
                subtitle = "${lesson.objective} · Pattern: ${lesson.corePattern}",
                badge = badge,
                categoryKey = "learning",
                keywords = "${lesson.plainExplanation.take(100)} ${lesson.whyItMatters}",
                activeTieBreak = if (engState?.activeLessonId == lesson.id) 150 else 75,
                actionKind = GlobalSearchActionKind.OPEN_ENGLISH_LESSON,
                targetId = lesson.id
            )
        }

        val moneyState = state.moneyPillar
        MoneyPillarCurriculumCatalog.tracks.forEach { trk ->
            consider(
                id = "money_trk_${trk.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Money Track",
                title = trk.title,
                subtitle = trk.subtitle,
                badge = "Track ${trk.order}",
                categoryKey = "systems",
                keywords = trk.domainTag,
                activeTieBreak = 70,
                actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                targetId = "learn"
            )
        }
        MoneyPillarCurriculumCatalog.lessons.forEach { ml ->
            val lp = moneyState?.lessonProgress?.get(ml.id)
            val badge = when {
                lp?.exercisePassed == true -> "Completed"
                lp?.explored == true -> "In Progress"
                else -> "${ml.estimatedMinutes}m"
            }
            consider(
                id = "money_les_${ml.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Money Lesson",
                title = ml.title,
                subtitle = ml.coreConcept,
                badge = badge,
                categoryKey = "systems",
                keywords = "${ml.practicalAction} ${ml.honestCaveat}",
                activeTieBreak = if (lp?.explored == true && lp.exercisePassed != true) 160 else 70,
                recencyMs = lp?.lastAttemptMs ?: 0L,
                actionKind = GlobalSearchActionKind.OPEN_MONEY_LESSON,
                targetId = ml.id,
                secondaryId = ml.trackId
            )
        }

        WholeLifeDomainCatalog.DOMAINS.forEach { wlDom ->
            consider(
                id = "wl_dom_${wlDom.id}",
                category = GlobalSearchFilterCategory.LEARNING,
                typeLabel = "Whole-Life Domain",
                title = wlDom.title,
                subtitle = wlDom.summary,
                badge = wlDom.pillarGroup.replaceFirstChar { it.uppercase() },
                categoryKey = "learning",
                keywords = "${wlDom.shortTitle} ${wlDom.lessons.joinToString(" ") { it.title }}",
                activeTieBreak = 70,
                actionKind = GlobalSearchActionKind.OPEN_WHOLE_LIFE_DOMAIN,
                targetId = wlDom.id
            )
        }

        // 5. Books, Courses, .clx Packs, Videos, Explorations
        state.bookResources.forEach { book ->
            val sub = listOfNotNull(
                book.author.takeIf { it.isNotBlank() },
                book.category.takeIf { it.isNotBlank() },
                book.subtitle.takeIf { it.isNotBlank() }?.take(60)
            ).joinToString(" · ")
            consider(
                id = "res_book_${book.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = "Book",
                title = book.title,
                subtitle = sub.ifBlank { "Saved book" },
                badge = humanResourceStatus(book.status),
                categoryKey = "joy",
                keywords = "${book.keyConcepts.joinToString(" ")} ${book.description.take(100)} ${book.userNotes.take(80)}",
                activeTieBreak = if (book.status == "reading" || book.inStudyQueue) 165 else 90,
                recencyMs = book.lastReadTimestamp ?: 0L,
                actionKind = GlobalSearchActionKind.OPEN_LIBRARY,
                targetId = book.id
            )
        }

        state.courses.orEmpty().forEach { course ->
            val sub = listOfNotNull(
                course.providerOrInstructor.takeIf { it.isNotBlank() },
                course.category.takeIf { it.isNotBlank() },
                course.subtitle.takeIf { it.isNotBlank() }?.take(60)
            ).joinToString(" · ")
            consider(
                id = "res_course_${course.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = "Course",
                title = course.title,
                subtitle = sub.ifBlank { "Saved course" },
                badge = humanResourceStatus(course.status),
                categoryKey = "learning",
                keywords = "${course.tags.joinToString(" ")} ${course.description.take(100)} ${course.notes.take(80)}",
                activeTieBreak = if (course.status == "active" || course.inStudyQueue) 165 else 90,
                recencyMs = course.updatedAt.coerceAtLeast(course.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_LIBRARY,
                targetId = course.id
            )
        }

        state.clxLibrary?.packages?.values.orEmpty().forEach { pkg ->
            val units = ClxLearningEngine.listUnits(pkg)
            val doneCount = state.clxLibrary?.progressByPackage?.get(pkg.manifest.packageId)?.completedUnitIds?.size ?: 0
            val sub = pkg.manifest.subtitle.ifBlank { "${units.size} units · ${pkg.manifest.domainTags.joinToString(", ")}" }
            consider(
                id = "res_clx_${pkg.manifest.packageId}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = ".clx Pack",
                title = pkg.manifest.title,
                subtitle = sub,
                badge = "$doneCount/${units.size} done",
                categoryKey = "learning",
                keywords = "${pkg.manifest.domainTags.joinToString(" ")} ${units.joinToString(" ") { it.title }}",
                activeTieBreak = if (doneCount in 1 until units.size) 150 else 85,
                actionKind = GlobalSearchActionKind.OPEN_CLX_PACKAGE,
                targetId = pkg.manifest.packageId
            )
        }

        state.videoResources.forEach { vid ->
            val sub = listOfNotNull(
                vid.instructor?.takeIf { it.isNotBlank() },
                vid.category.takeIf { it.isNotBlank() },
                vid.durationLabel.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            consider(
                id = "res_vid_${vid.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = "Video",
                title = vid.title,
                subtitle = sub.ifBlank { "Saved video" },
                badge = if (vid.inStudyQueue) "Study Queue" else if (vid.isFavorite) "Favorite" else "Video",
                categoryKey = "joy",
                keywords = "${vid.tags.joinToString(" ")} ${vid.description.take(100)} ${vid.userNotes.orEmpty().take(80)}",
                activeTieBreak = if (vid.inStudyQueue) 140 else 80,
                recencyMs = vid.lastPlayedTimestamp ?: 0L,
                actionKind = GlobalSearchActionKind.OPEN_LIBRARY,
                targetId = vid.id
            )
        }

        state.explorationItems.orEmpty().forEach { exp ->
            consider(
                id = "exp_${exp.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = "Exploration",
                title = exp.title,
                subtitle = listOfNotNull(
                    exp.status.replaceFirstChar { it.uppercase() },
                    exp.pillar?.takeIf { it.isNotBlank() },
                    exp.description.takeIf { it.isNotBlank() }?.take(64)
                ).joinToString(" · "),
                badge = if (exp.savedResources.isNotEmpty()) "${exp.savedResources.size} link(s)" else "Explore",
                categoryKey = "joy",
                keywords = "${exp.notes.take(100)} ${exp.savedResources.joinToString(" ") { it.title }}",
                activeTieBreak = 90,
                recencyMs = exp.updatedAt.coerceAtLeast(exp.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_EXPLORATION,
                targetId = exp.id
            )
        }

        // 5b. Captured Curated Resources & Research Packs (Prompt 6/7 canonical store)
        consider(
            id = "act_resource_capture",
            category = GlobalSearchFilterCategory.RESOURCES,
            typeLabel = "Action",
            title = "Add / Import Resource or Research Pack",
            subtitle = "Capture URL, PDF, Markdown, JSON, CSV, BibTeX or batch links",
            badge = "Capture",
            categoryKey = "learning",
            keywords = "url pdf markdown csv bibtex research pack share import capture add resource",
            activeTieBreak = 240,
            actionKind = GlobalSearchActionKind.OPEN_RESOURCE_CAPTURE
        )

        val curatedLib = state.curatedLibrary
        curatedLib?.resources.orEmpty().filterNot { it.archived }.forEach { res ->
            val domainLabel = res.domainId?.let { id ->
                WholeLifeDomainCatalog.DOMAINS.find { it.id == id }?.shortTitle ?: id.removePrefix("wl_").replace('_', ' ')
            }
            val sub = listOfNotNull(
                res.author?.takeIf { it.isNotBlank() },
                res.publisher?.takeIf { it.isNotBlank() },
                domainLabel,
                res.provenance.replace('_', ' '),
                res.description?.takeIf { it.isNotBlank() }?.take(64)
            ).joinToString(" · ")
            val badgeText = when {
                res.verificationStatus == "broken_link" -> "Broken Link"
                res.classification?.status == "needs_review" -> "Review classification"
                res.status == "reading" -> "Continue learning"
                res.classification?.status == "auto_applied" -> "Auto-Tagged"
                else -> "Open resource"
            }
            val linkKeywords = res.linkedEntities.joinToString(" ") { "${it.type} ${it.label.orEmpty()}" }
            val clsKeywords = "${res.classification?.status.orEmpty()} ${res.classification?.suggestedDomainIds.orEmpty().joinToString(" ")}"
            consider(
                id = "cur_res_${res.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = res.kind.replace('_', ' ').replaceFirstChar { it.uppercase() },
                title = res.title,
                subtitle = sub.ifBlank { res.canonicalUrl ?: res.sourceUrl ?: "Captured resource" },
                badge = badgeText,
                categoryKey = "learning",
                keywords = "${res.tags.joinToString(" ")} ${res.domainId.orEmpty()} ${domainLabel.orEmpty()} ${res.provenance} ${res.verificationStatus} ${res.status} $clsKeywords $linkKeywords ${res.canonicalUrl.orEmpty()}",
                activeTieBreak = if (res.inStudyQueue) 165 else 95,
                recencyMs = res.updatedAtMs.coerceAtLeast(res.createdAtMs),
                actionKind = GlobalSearchActionKind.OPEN_VAULT_RESOURCES,
                targetId = res.id,
                secondaryId = "curated_resource"
            )
        }

        curatedLib?.researchPacks.orEmpty().filterNot { it.archived }.forEach { pack ->
            consider(
                id = "cur_pack_${pack.id}",
                category = GlobalSearchFilterCategory.RESOURCES,
                typeLabel = "Research Pack",
                title = pack.title,
                subtitle = "${pack.references.size} refs · ${pack.claims.size} claims — ${pack.researchQuestion.take(64)}",
                badge = "Open pack",
                categoryKey = "deep-work",
                keywords = "${pack.tags.joinToString(" ")} ${pack.claims.joinToString(" ") { it.statement }} ${pack.synthesis.openQuestions.joinToString(" ")} ${pack.researchQuestion}",
                activeTieBreak = 160,
                recencyMs = pack.updatedAtMs.coerceAtLeast(pack.createdAtMs),
                actionKind = GlobalSearchActionKind.OPEN_VAULT_RESOURCES,
                targetId = pack.id,
                secondaryId = "research_pack"
            )
        }

        // 6. Fieldbook Guides, Things I Learned, Life Atlas
        state.fieldbookGuides.orEmpty().filterNot { it.archived }.forEach { guide ->
            val sub = guide.summary.ifBlank { guide.whenToUse }.ifBlank { "Fieldbook guide" }
            consider(
                id = "fb_${guide.id}",
                category = GlobalSearchFilterCategory.NOTES_VAULT,
                typeLabel = "Fieldbook",
                title = guide.title,
                subtitle = sub.take(100),
                badge = if (guide.pinned) "Pinned" else "Guide",
                categoryKey = "learning",
                keywords = "${guide.tags.joinToString(" ")} ${guide.contextTags.joinToString(" ")} ${guide.referenceNotes.take(100)}",
                activeTieBreak = if (guide.pinned) 200 else 110,
                recencyMs = guide.updatedAtMs.coerceAtLeast(guide.createdAtMs),
                actionKind = GlobalSearchActionKind.OPEN_FIELDBOOK,
                targetId = guide.id
            )
        }

        state.fieldbookCollections.orEmpty().forEach { col ->
            consider(
                id = "fb_col_${col.id}",
                category = GlobalSearchFilterCategory.NOTES_VAULT,
                typeLabel = "Fieldbook Collection",
                title = col.name,
                subtitle = col.description.ifBlank { "Fieldbook collection" },
                badge = "Collection",
                categoryKey = "learning",
                activeTieBreak = 95,
                recencyMs = col.createdAtMs,
                actionKind = GlobalSearchActionKind.OPEN_FIELDBOOK,
                targetId = null
            )
        }

        state.learnedItems.orEmpty().forEach { item ->
            val body = item.keyTakeaway?.takeIf { it.isNotBlank() } ?: item.takeaway
            val sub = listOfNotNull(
                item.domain?.takeIf { it.isNotBlank() } ?: item.category?.takeIf { it.isNotBlank() },
                body.takeIf { it.isNotBlank() }?.take(80)
            ).joinToString(" · ")
            consider(
                id = "learned_${item.id}",
                category = GlobalSearchFilterCategory.NOTES_VAULT,
                typeLabel = "Things Learned",
                title = item.title,
                subtitle = sub,
                badge = item.masteryLevel.replaceFirstChar { it.uppercase() },
                categoryKey = "learning",
                keywords = "${item.tags.joinToString(" ")} ${item.recallPrompt.orEmpty()} ${item.sourceTitle.orEmpty()}",
                activeTieBreak = if (item.isFavorite) 160 else 105,
                recencyMs = item.updatedAt.coerceAtLeast(item.createdAt),
                actionKind = GlobalSearchActionKind.OPEN_THINGS_LEARNED,
                targetId = item.id
            )
        }

        CaptureInboxEngine.captures(state)
            .filterNot { CaptureStatus.fromId(it.status) == CaptureStatus.TRASHED }
            .forEach { capture ->
                val status = CaptureStatus.fromId(capture.status)
                val cls = CaptureClass.fromId(capture.kindHint)
                val sub = listOfNotNull(
                    status.label,
                    cls.label.takeIf { cls != CaptureClass.UNSORTED },
                    capture.createdDateStr.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                consider(
                    id = "capture_${capture.id}",
                    category = GlobalSearchFilterCategory.NOTES_VAULT,
                    typeLabel = if (status == CaptureStatus.CONVERTED) "Converted Capture" else "Inbox Capture",
                    title = CaptureInboxEngine.summaryTitle(capture.text),
                    subtitle = sub,
                    badge = status.label,
                    categoryKey = "systems",
                    keywords = capture.text,
                    activeTieBreak = if (status == CaptureStatus.INBOX) 190 else 60,
                    recencyMs = capture.updatedAtMs.coerceAtLeast(capture.createdAtMs),
                    actionKind = GlobalSearchActionKind.OPEN_VAULT_INBOX,
                    targetId = capture.id
                )
            }

        state.lifeAtlasItems.orEmpty().filterNot { it.archived }.forEach { atlas ->
            val realmLabel = LifeRealm.entries.firstOrNull { it.id == atlas.realm }?.label ?: atlas.realm
            val sub = listOfNotNull(
                realmLabel,
                atlas.nextDueDate?.takeIf { it.isNotBlank() }?.let { "Due $it" },
                atlas.note.takeIf { it.isNotBlank() }?.take(64)
            ).joinToString(" · ")
            consider(
                id = "atlas_${atlas.id}",
                category = GlobalSearchFilterCategory.NOTES_VAULT,
                typeLabel = "Life Record",
                title = atlas.title,
                subtitle = sub,
                badge = if (atlas.pinned) "Pinned" else "Atlas",
                categoryKey = "deep-work",
                keywords = "${atlas.tags.joinToString(" ")} ${atlas.note}",
                activeTieBreak = if (atlas.pinned) 170 else 100,
                recencyMs = atlas.updatedAtMs.coerceAtLeast(atlas.createdAtMs),
                actionKind = GlobalSearchActionKind.OPEN_LIFE_ATLAS,
                targetId = atlas.id
            )
        }

        // 7. Money, Ventures, Leads, Programmes & Self-Assessment (Strict Privacy Masking)
        if (moneyState != null) {
            // Self assessment (always safe educational entry; omits amounts when masked)
            val sa = moneyState.selfAssessment
            val assessmentSub = if (moneyMasked) {
                "Financial awareness & readiness check · Amounts masked"
            } else {
                "Awareness ${sa.awarenessLevel}/5 · Budgeting ${sa.budgetingConfidence}/5 · Runway target ${sa.emergencyRunwayTargetMonths} mo"
            }
            consider(
                id = "money_assessment",
                category = GlobalSearchFilterCategory.MONEY,
                typeLabel = "Money Assessment",
                title = "Money Readiness & Mindset Assessment",
                subtitle = assessmentSub,
                badge = if (sa.updatedDateStr.isNotBlank()) "Assessed" else "Assessment",
                categoryKey = "systems",
                keywords = "money assessment financial awareness risk biases mindset",
                activeTieBreak = 65,
                actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                targetId = "overview",
                isProtectedSensitive = moneyMasked
            )

            moneyState.ventures.forEach { venture ->
                val budgetSuffix = if (moneyMasked) {
                    "Budget masked"
                } else if (venture.monthlyBudgetMinor > 0L) {
                    MoneyCurrencyHelper.formatMinor(venture.monthlyBudgetMinor, venture.currencyCode, masked = false)
                } else null
                val sub = listOfNotNull(
                    venture.modelKind.label,
                    venture.status.label,
                    budgetSuffix,
                    venture.problemStatement.takeIf { it.isNotBlank() }?.take(60)
                ).joinToString(" · ")
                consider(
                    id = "money_venture_${venture.id}",
                    category = GlobalSearchFilterCategory.MONEY,
                    typeLabel = "Venture",
                    title = venture.name,
                    subtitle = sub,
                    badge = venture.status.label,
                    categoryKey = "deep-work",
                    keywords = "${venture.targetAudience} ${venture.distributionChannel}",
                    activeTieBreak = if (venture.status == MoneyVentureStatus.ACTIVE) 170 else 80,
                    recencyMs = venture.updatedAtMs.coerceAtLeast(venture.createdAtMs),
                    actionKind = GlobalSearchActionKind.OPEN_MONEY_VENTURE,
                    targetId = venture.id,
                    isProtectedSensitive = moneyMasked
                )
            }

            moneyState.accounts.filterNot { it.archived }.forEach { acc ->
                val sub = if (moneyMasked) {
                    "${acc.scope.label} · ${acc.kind.label} · Balance masked"
                } else {
                    "${acc.scope.label} · ${acc.kind.label} (${acc.currencyCode})"
                }
                consider(
                    id = "money_acc_${acc.id}",
                    category = GlobalSearchFilterCategory.MONEY,
                    typeLabel = "Account",
                    title = acc.name,
                    subtitle = sub,
                    badge = if (moneyMasked) "Masked" else acc.currencyCode,
                    categoryKey = "systems",
                    keywords = if (moneyMasked) acc.kind.label else "${acc.kind.label} ${acc.notes}",
                    activeTieBreak = 80,
                    recencyMs = acc.updatedAtMs.coerceAtLeast(acc.createdAtMs),
                    actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                    targetId = "ledger",
                    isProtectedSensitive = moneyMasked
                )
            }

            moneyState.leads.forEach { lead ->
                val valueLabel = if (moneyMasked) {
                    MoneyCurrencyHelper.formatMinor(0L, lead.currencyCode, masked = true)
                } else if (lead.estimatedValueMinor > 0L) {
                    MoneyCurrencyHelper.formatMinor(lead.estimatedValueMinor, lead.currencyCode, masked = false)
                } else null
                val sub = listOfNotNull(
                    lead.stage.label,
                    lead.channel,
                    valueLabel
                ).joinToString(" · ")
                consider(
                    id = "money_lead_${lead.id}",
                    category = GlobalSearchFilterCategory.MONEY,
                    typeLabel = "Lead",
                    title = lead.name,
                    subtitle = sub,
                    badge = lead.stage.label,
                    categoryKey = "relationships",
                    keywords = if (moneyMasked) "${lead.stage.label} ${lead.channel}" else "${lead.stage.label} ${lead.note}",
                    activeTieBreak = if (lead.stage != MoneyLeadStage.LOST) 110 else 20,
                    recencyMs = lead.updatedAtMs.coerceAtLeast(lead.createdAtMs),
                    actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                    targetId = "ventures",
                    isProtectedSensitive = moneyMasked
                )
            }

            moneyState.transactions.forEach { tx ->
                val title = tx.counterparty.ifBlank { tx.category.ifBlank { tx.direction.label } }
                val amountStr = MoneyCurrencyHelper.formatMinor(tx.amountMinor, tx.currencyCode, masked = moneyMasked)
                val sub = listOfNotNull(
                    tx.direction.label,
                    tx.category,
                    tx.dateStr.takeIf { it.isNotBlank() },
                    amountStr
                ).joinToString(" · ")
                consider(
                    id = "money_tx_${tx.id}",
                    category = GlobalSearchFilterCategory.MONEY,
                    typeLabel = "Ledger Entry",
                    title = title,
                    subtitle = sub,
                    badge = if (moneyMasked) "Masked" else tx.currencyCode,
                    categoryKey = "systems",
                    keywords = if (moneyMasked) "${tx.category} ${tx.direction.label}" else "${tx.category} ${tx.note}",
                    activeTieBreak = 65,
                    recencyMs = tx.updatedAtMs.coerceAtLeast(tx.createdAtMs),
                    actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                    targetId = "ledger",
                    isProtectedSensitive = moneyMasked
                )
            }

            MoneyPillarCurriculumCatalog.programmes.forEach { prog ->
                consider(
                    id = "money_prog_${prog.id}",
                    category = GlobalSearchFilterCategory.MONEY,
                    typeLabel = "Programme",
                    title = prog.title,
                    subtitle = "${prog.durationLabel} · ${prog.summary}",
                    badge = "Programme",
                    categoryKey = "deep-work",
                    keywords = prog.milestones.joinToString(" ") { it.title },
                    activeTieBreak = if (moneyState.activePathwayId == prog.id) 155 else 70,
                    actionKind = GlobalSearchActionKind.OPEN_MONEY_TAB,
                    targetId = "programs"
                )
            }
        }

        // 8. Private Journal & Weekly Reviews — ONLY searched when unlocked!
        if (!journalLocked) {
            journalRecords
                .asSequence()
                .filter { it.metadata.deletedAtMs == null && !it.metadata.archived }
                .forEach { rec ->
                    val entryType = JournalEntryType.fromId(rec.metadata.entryType).label
                    val displayTitle = rec.metadata.title.trim().ifBlank {
                        val firstLine = rec.entry.t.lineSequence().firstOrNull()?.trim().orEmpty()
                        if (firstLine.isNotBlank()) firstLine.take(56) else "$entryType · ${rec.entry.d}"
                    }
                    val snippet = rec.entry.t.replace(WORD_BOUNDARY_CACHE_CLEAN_RE, " ").trim().take(80)
                    val sub = listOfNotNull(
                        rec.entry.d.takeIf { it.isNotBlank() },
                        entryType,
                        snippet.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    consider(
                        id = "jr_${rec.entry.id}",
                        category = GlobalSearchFilterCategory.JOURNAL,
                        typeLabel = "Journal Entry",
                        title = displayTitle,
                        subtitle = sub,
                        badge = "Private",
                        categoryKey = "rest",
                        keywords = "${rec.entry.t} ${rec.entry.g.joinToString(" ")} ${rec.metadata.links.joinToString(" ") { it.labelSnapshot }}",
                        activeTieBreak = 95,
                        recencyMs = rec.metadata.updatedAtMs.coerceAtLeast(rec.metadata.createdAtMs),
                        actionKind = GlobalSearchActionKind.OPEN_REFLECT,
                        targetId = rec.entry.id,
                        isProtectedSensitive = true
                    )
                }
        }

        if (!reviewsLocked) {
            state.weeklyReviews.forEach { rev ->
                val periodLabel = if (rev.periodType == "monthly") "Monthly Review" else "Weekly Review"
                val sub = listOfNotNull(
                    "${rev.weekStartDate} → ${rev.weekEndDate}",
                    rev.winsText.takeIf { it.isNotBlank() }?.take(70)
                ).joinToString(" · ")
                consider(
                    id = "rev_${rev.id}",
                    category = GlobalSearchFilterCategory.JOURNAL,
                    typeLabel = periodLabel,
                    title = "$periodLabel (${rev.weekStartDate})",
                    subtitle = sub,
                    badge = "Review",
                    categoryKey = "rest",
                    keywords = "${rev.winsText} ${rev.frictionNotes} ${rev.nextPeriodCommitments.orEmpty()}",
                    activeTieBreak = 75,
                    recencyMs = rev.completedAt,
                    actionKind = GlobalSearchActionKind.OPEN_REFLECT,
                    targetId = rev.id,
                    isProtectedSensitive = true
                )
            }
        }

        val sortedAll = matches.sortedWith(
            compareByDescending<GlobalSearchResult> { it.score }
                .thenBy { it.title.lowercase(Locale.ROOT) }
        )

        val countsByCategory = mutableMapOf<GlobalSearchFilterCategory, Int>()
        countsByCategory[GlobalSearchFilterCategory.ALL] = sortedAll.size
        GlobalSearchFilterCategory.entries
            .filter { it != GlobalSearchFilterCategory.ALL }
            .forEach { cat ->
                countsByCategory[cat] = sortedAll.count { it.category == cat }
            }

        val filtered = if (selectedFilter == GlobalSearchFilterCategory.ALL) {
            sortedAll
        } else {
            sortedAll.filter { it.category == selectedFilter }
        }

        return GlobalSearchResponse(
            query = trimmedQuery,
            selectedFilter = selectedFilter,
            results = filtered.take(maxResults.coerceAtLeast(1)),
            totalMatchCount = filtered.size,
            countsByCategory = countsByCategory,
            journalLocked = journalLocked,
            reviewsLocked = reviewsLocked,
            journalAccessNote = journalNote,
            isMoneyMasked = moneyMasked,
            emptyQuerySuggestions = suggestions
        )
    }

    private fun scoreMatch(
        normQuery: String,
        tokens: List<String>,
        rawTitle: String,
        rawMetadata: String
    ): Int {
        val normTitle = normalize(rawTitle)
        if (normTitle == normQuery) {
            return TIER_EXACT_TITLE
        }
        if (normTitle.startsWith(normQuery)) {
            return TIER_PREFIX_TITLE + (500 - (normTitle.length - normQuery.length).coerceAtMost(400))
        }
        if (normTitle.contains(normQuery)) {
            val wordBoundaryBonus = if (hasWordPrefixMatch(normTitle, normQuery)) 60_000 else 0
            return TIER_TITLE_MATCH + 80_000 + wordBoundaryBonus
        }

        val titleWordTokensMatched = tokens.count { tok -> normTitle.contains(tok) }
        if (titleWordTokensMatched == tokens.size) {
            val prefixHits = tokens.count { tok -> hasWordPrefixMatch(normTitle, tok) }
            return TIER_TITLE_MATCH + prefixHits * 15_000
        }

        val normMeta = normalize(rawMetadata)
        val combined = "$normTitle $normMeta"
        val allMatched = tokens.all { tok -> combined.contains(tok) }
        if (!allMatched) {
            return 0
        }

        val titlePartialBonus = titleWordTokensMatched * 25_000
        val exactMetaSubstring = if (normMeta.contains(normQuery)) 40_000 else 0
        return TIER_META_MATCH + titlePartialBonus + exactMetaSubstring
    }

    private fun hasWordPrefixMatch(haystack: String, query: String): Boolean {
        if (haystack.startsWith(query)) return true
        return haystack.contains(" $query")
    }

    private fun normalize(raw: String): String {
        return raw.trim()
            .lowercase(Locale.ROOT)
            .replace(TOKEN_SPLIT_RE, " ")
            .replace(WORD_BOUNDARY_CACHE_CLEAN_RE, " ")
            .trim()
    }

    private fun tokenize(normQuery: String): List<String> {
        if (normQuery.isEmpty()) return emptyList()
        return normQuery.split(' ').filter { it.isNotEmpty() }.distinct()
    }

    private fun computeBoundedRecencyBonus(timestampMs: Long): Int {
        if (timestampMs <= 0L) return 0
        // Deterministic monotonic scale capped strictly at 80 so tie-breakers never cross relevance tiers
        val daysEpoch = (timestampMs / 86_400_000L).coerceIn(0L, 40_000L)
        return ((daysEpoch % 80L)).toInt()
    }

    private fun humanResourceStatus(raw: String): String {
        return when (raw.trim().lowercase(Locale.ROOT)) {
            "reading", "active", "in_progress" -> "In Progress"
            "completed", "done" -> "Completed"
            "paused" -> "Paused"
            "want_to_read", "planned" -> "Saved"
            else -> raw.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Saved" }
        }
    }

    private fun buildEmptyQuerySuggestions(
        state: AppState,
        journalLocked: Boolean
    ): List<GlobalSearchSuggestion> {
        val out = mutableListOf<GlobalSearchSuggestion>()
        out += GlobalSearchSuggestion(
            id = "sug_quick_add",
            label = "Quick Add Task or Block",
            subtitle = "Create a task, habit, or time block right from search",
            badge = "Create",
            categoryKey = "deep-work",
            actionKind = GlobalSearchActionKind.QUICK_ADD_TASK
        )
        out += GlobalSearchSuggestion(
            id = "sug_plan",
            label = "Plan Workspace",
            subtitle = "Goals, projects, tasks & daily schedule",
            badge = "Plan",
            categoryKey = "systems",
            actionKind = GlobalSearchActionKind.OPEN_PLAN_TASKS
        )
        val openLessonId = state.learningEcosystem?.activeLessonId
        if (!openLessonId.isNullOrBlank()) {
            val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(openLessonId)
            if (lesson != null) {
                out += GlobalSearchSuggestion(
                    id = "sug_resume_pd",
                    label = lesson.title,
                    subtitle = "Resume Personal Development lesson",
                    badge = "Resume",
                    categoryKey = "learning",
                    actionKind = GlobalSearchActionKind.OPEN_PD_LESSON,
                    targetId = lesson.id
                )
            }
        }
        out += GlobalSearchSuggestion(
            id = "sug_fieldbook",
            label = "Fieldbook & Notes",
            subtitle = "${state.fieldbookGuides.orEmpty().count { !it.archived }} guides · ${state.learnedItems.orEmpty().size} Things Learned",
            badge = "Vault",
            categoryKey = "learning",
            actionKind = GlobalSearchActionKind.OPEN_FIELDBOOK
        )
        out += GlobalSearchSuggestion(
            id = "sug_vault_inbox",
            label = "Capture Inbox",
            subtitle = "${CaptureInboxEngine.counts(state).inbox} unsorted capture(s) waiting for triage",
            badge = "Inbox",
            categoryKey = "systems",
            actionKind = GlobalSearchActionKind.OPEN_VAULT_INBOX
        )
        out += GlobalSearchSuggestion(
            id = "sug_resource_capture",
            label = "Add / Import Resource",
            subtitle = "Save URL, PDF, Markdown, CSV, BibTeX or Research Pack",
            badge = "Import",
            categoryKey = "learning",
            actionKind = GlobalSearchActionKind.OPEN_RESOURCE_CAPTURE
        )
        out += GlobalSearchSuggestion(
            id = "sug_reflect",
            label = if (journalLocked) "Journal & Reflect (Locked)" else "Journal & Reflect",
            subtitle = if (journalLocked) "Unlock in Journal to search private entries" else "Daily reflections & mood check-ins",
            badge = if (journalLocked) "Locked" else "Reflect",
            categoryKey = "rest",
            actionKind = GlobalSearchActionKind.OPEN_REFLECT
        )
        return out
    }
}
