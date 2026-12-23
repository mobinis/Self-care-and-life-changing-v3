package com.selfcarehero.nativeapp.domain

/**
 * Pure Kotlin planning command-center derivation over Cairn's existing canonical stores.
 *
 * Canonical data owners (zero duplicate persistence):
 * - Goals: AppState.connectedGoals, AppState.roadmapGoals (+ roadmapSteps), AppState.measurableTargets, AppState.activeSprint, AppState.antiGoals
 * - Projects (no dedicated Project entity exists in Room v5): derived read-only from multi-step roadmapGoals, connectedGoals with milestones/tasks/sub-goals, transformationCycles, and futureHorizonPlans
 * - Tasks: AppState.connectedTasks (canonical completion status = "done"; legacy "completed" also read as done)
 * - Habits & Routines: AppState.nodes (p != "0", non-archived) + AppState.ev, AppState.routines, AppState.systems
 * - Time Blocks: TimeBlockingEngine.syncTimeBlockingFromAppState(state) + TimeBlockLifecycleEngine
 * - Reviews: AppState.weeklyReviews, AppState.timeBlockingDaySessions, LifeSystem review dates
 */

enum class PlanSection(val id: String, val label: String) {
    OVERVIEW("overview", "Overview"),
    GOALS_PROJECTS("goals_projects", "Goals"),
    TASKS_ROUTINES("tasks_routines", "Tasks"),
    CALENDAR("calendar", "Calendar"),
    REVIEWS("reviews", "Reviews")
}

enum class PlanTaskBucket(val id: String, val label: String) {
    TODAY("today", "Today"),
    UPCOMING("upcoming", "Upcoming"),
    OVERDUE("overdue", "Overdue"),
    UNSCHEDULED("unscheduled", "Unscheduled"),
    PRIORITY("priority", "Priority"),
    COMPLETED("completed", "Completed")
}

enum class PlanInitiativeKind(val id: String, val label: String) {
    ROADMAP_GOAL("roadmap_goal", "Roadmap"),
    GOAL_INITIATIVE("goal_initiative", "Goal Plan"),
    TRANSFORMATION_CYCLE("cycle", "Cycle"),
    HORIZON_PLAN("horizon_plan", "Horizon")
}

data class PlanGoalSummary(
    val goal: ConnectedGoal,
    val horizonLabel: String, // "Long-Term" | "Medium-Term" | "Short-Term" | "Flexible"
    val linkedTasks: List<ConnectedTask>,
    val completedTasksCount: Int,
    val completedMilestonesCount: Int,
    val totalMilestonesCount: Int,
    val childGoalCount: Int,
    val computedProgressPercent: Int,
    val isOverdue: Boolean,
    val nextActionTitle: String?
)

data class PlanInitiativeSummary(
    val id: String,
    val kind: PlanInitiativeKind,
    val title: String,
    val objective: String,
    val status: String,
    val targetDate: String?,
    val completedUnits: Int,
    val totalUnits: Int,
    val progressPercent: Int,
    val linkedTasksCount: Int,
    val isCompletedOrArchived: Boolean,
    val needsAttention: Boolean,
    val attentionReason: String?,
    val nextStepTitle: String?
)

data class PlanTaskBuckets(
    val today: List<ConnectedTask>,
    val upcoming: List<ConnectedTask>,
    val overdue: List<ConnectedTask>,
    val unscheduled: List<ConnectedTask>,
    val priority: List<ConnectedTask>,
    val completed: List<ConnectedTask>
) {
    fun itemsFor(bucket: PlanTaskBucket): List<ConnectedTask> = when (bucket) {
        PlanTaskBucket.TODAY -> today
        PlanTaskBucket.UPCOMING -> upcoming
        PlanTaskBucket.OVERDUE -> overdue
        PlanTaskBucket.UNSCHEDULED -> unscheduled
        PlanTaskBucket.PRIORITY -> priority
        PlanTaskBucket.COMPLETED -> completed
    }
}

data class PlanHabitStatus(
    val node: NodeItem,
    val doneToday: Boolean,
    val scheduleLabel: String
)

data class PlanRoutineStatus(
    val routine: RoutineFlow,
    val doneToday: Boolean,
    val timeLabel: String
)

data class PlanSystemReviewStatus(
    val system: LifeSystem,
    val isDueForReview: Boolean,
    val summary: SystemStatusSummary?
)

data class PlanNextAction(
    val kind: String, // "recovery_block" | "overdue_task" | "active_block" | "priority_task" | "today_task" | "scheduled_block" | "review_due" | "open"
    val title: String,
    val subtitle: String,
    val targetId: String? = null
)

data class PlanWorkspaceSnapshot(
    val todayStr: String,
    val goals: List<PlanGoalSummary>,
    val roadmapGoals: List<RoadmapGoal>,
    val roadmapStepsByGoalId: Map<String, List<RoadmapStep>>,
    val initiatives: List<PlanInitiativeSummary>,
    val activeInitiatives: List<PlanInitiativeSummary>,
    val completedOrArchivedInitiatives: List<PlanInitiativeSummary>,
    val attentionInitiatives: List<PlanInitiativeSummary>,
    val tasks: PlanTaskBuckets,
    val habits: List<PlanHabitStatus>,
    val routines: List<PlanRoutineStatus>,
    val systems: List<PlanSystemReviewStatus>,
    val dayTimeline: HierarchicalDayTimeline,
    val upcomingScheduledBlocks: List<TimeBlockTask>,
    val reviewsSorted: List<WeeklyReviewEntry>,
    val recentDaySessions: List<TimeBlockingDaySession>,
    val systemsDueForReview: List<PlanSystemReviewStatus>,
    val nextAction: PlanNextAction,
    val activeSprint: LifeSprintGoal?,
    val antiGoals: List<AntiGoalItem>,
    val measurableTargets: List<MeasurableTarget>
)

object PlanWorkspaceEngine {

    private val priorityOrder = mapOf(
        "critical" to 0,
        "high" to 1,
        "medium" to 2,
        "low" to 3
    )

    fun isTaskCompleted(task: ConnectedTask): Boolean {
        val status = task.status.trim().lowercase()
        return status == "done" || status == "completed"
    }

    fun isHighPriority(priority: String?): Boolean {
        val norm = priority?.trim()?.lowercase().orEmpty()
        return norm == "critical" || norm == "high"
    }

    fun isGoalCompletedOrArchived(status: String?): Boolean {
        val norm = status?.trim()?.lowercase().orEmpty()
        return norm == "completed" || norm == "done" || norm == "archived" || norm == "cancelled"
    }

    fun buildSnapshot(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ): PlanWorkspaceSnapshot {
        val allTasks = state.connectedTasks.orEmpty()
        val taskBuckets = partitionTasks(allTasks, todayStr)

        val allGoals = state.connectedGoals.orEmpty()
        val childCountByParent = allGoals
            .filter { !it.parentGoalId.isNullOrBlank() }
            .groupingBy { it.parentGoalId.orEmpty() }
            .eachCount()

        val goalSummaries = allGoals.map { goal ->
            val linkedIds = goal.taskIds.toSet()
            val linkedTasks = allTasks.filter { t -> t.goalId == goal.id || t.id in linkedIds }
                .distinctBy { it.id }
            val completedTasks = linkedTasks.count(::isTaskCompleted)
            val completedMs = goal.milestones.count { it.isCompleted }
            val totalMs = goal.milestones.size
            val totalUnits = totalMs + linkedTasks.size
            val computedPct = if (totalUnits > 0) {
                (((completedMs + completedTasks).toDouble() / totalUnits.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            } else {
                goal.progressPercent.coerceIn(0, 100)
            }
            val closed = isGoalCompletedOrArchived(goal.status)
            val isOverdue = !closed && !goal.targetDate.isNullOrBlank() && goal.targetDate < todayStr
            val nextActionTitle = linkedTasks.firstOrNull { !isTaskCompleted(it) }?.title
                ?: goal.milestones.firstOrNull { !it.isCompleted }?.title
            PlanGoalSummary(
                goal = goal,
                horizonLabel = classifyHorizon(goal.targetDate, todayStr),
                linkedTasks = linkedTasks,
                completedTasksCount = completedTasks,
                completedMilestonesCount = completedMs,
                totalMilestonesCount = totalMs,
                childGoalCount = childCountByParent[goal.id] ?: 0,
                computedProgressPercent = computedPct,
                isOverdue = isOverdue,
                nextActionTitle = nextActionTitle
            )
        }.sortedWith(
            compareBy<PlanGoalSummary>(
                { isGoalCompletedOrArchived(it.goal.status) },
                { !it.isOverdue },
                { priorityOrder[it.goal.priority.lowercase()] ?: 2 },
                { it.goal.targetDate?.ifBlank { "9999-12-31" } ?: "9999-12-31" }
            )
        )

        val roadmapGoals = state.roadmapGoals
        val roadmapStepsByGoalId = state.roadmapSteps
            .filter { it.isArchived != true }
            .groupBy { it.goalId }
            .mapValues { (_, list) -> list.sortedBy { it.order } }

        val initiatives = buildInitiatives(
            state = state,
            goalSummaries = goalSummaries,
            roadmapStepsByGoalId = roadmapStepsByGoalId,
            todayStr = todayStr
        )
        val activeInitiatives = initiatives.filterNot { it.isCompletedOrArchived }
        val completedOrArchivedInitiatives = initiatives.filter { it.isCompletedOrArchived }
        val attentionInitiatives = activeInitiatives.filter { it.needsAttention }

        val doneEventsToday = state.ev
            .asSequence()
            .filter { it.d == todayStr && it.c > 0 }
            .map { it.n }
            .toSet()
        // Some existing callers log events with default c = 0; treat presence of matching d+n as done.
        val loggedNodeIdsToday = state.ev
            .asSequence()
            .filter { it.d == todayStr }
            .map { it.n }
            .toSet()

        val habits = state.nodes
            .filter { it.p != "0" && it.isArchived != true && it.nature.lowercase() == "habit" }
            .sortedWith(
                compareBy<NodeItem>(
                    { it.id in loggedNodeIdsToday || it.id in doneEventsToday },
                    { priorityOrder[it.importance.lowercase()] ?: 2 },
                    { it.n.lowercase() }
                )
            )
            .map { node ->
                PlanHabitStatus(
                    node = node,
                    doneToday = node.id in loggedNodeIdsToday || node.id in doneEventsToday,
                    scheduleLabel = formatRoutineTimeLabel(node.routineTime)
                )
            }

        val routines = state.routines
            .sortedBy { routineTimeOrder(it.targetTime) }
            .map { routine ->
                PlanRoutineStatus(
                    routine = routine,
                    doneToday = "routine_${routine.id}" in loggedNodeIdsToday,
                    timeLabel = formatRoutineTimeLabel(routine.targetTime)
                )
            }

        val nowTimeStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes)
        val rawSystems = state.systems.orEmpty()
        val systemSummaries = if (rawSystems.isNotEmpty()) {
            LifeSystemEngine.computeAllSystemSummaries(
                systems = rawSystems,
                state = state,
                targetDateStr = todayStr,
                isLowEnergy = state.lowEnergyMode || state.mvdModeEnabled == true,
                isMvd = state.mvdModeEnabled == true,
                currentTime = nowTimeStr
            )
        } else {
            emptyMap()
        }
        val systems = rawSystems.map { sys ->
            val due = sys.status == "active" && !sys.nextReviewDate.isNullOrBlank() && sys.nextReviewDate <= todayStr
            PlanSystemReviewStatus(
                system = sys,
                isDueForReview = due,
                summary = systemSummaries[sys.id]
            )
        }
        val systemsDueForReview = systems.filter { it.isDueForReview }

        val tbTasks = TimeBlockingEngine.syncTimeBlockingFromAppState(state).tasks
        val dayTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = tbTasks,
            selectedDate = todayStr,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            lowEnergyMode = state.lowEnergyMode || state.mvdModeEnabled == true
        )
        val upcomingScheduledBlocks = tbTasks
            .filter {
                it.inTimeline &&
                    !it.completed &&
                    it.outcome != "completed" &&
                    it.status != "skipped" &&
                    it.status != "cancelled" &&
                    it.status != "retired" &&
                    it.date > todayStr
            }
            .sortedWith(compareBy({ it.date }, { it.scheduledTime }))
            .take(10)

        val reviewsSorted = state.weeklyReviews.sortedByDescending { it.completedAt }
        val recentDaySessions = state.timeBlockingDaySessions.orEmpty().values
            .filter { !it.wholeSessionNote.isNullOrBlank() }
            .sortedByDescending { it.date }
            .take(7)

        val nextAction = deriveNextMeaningfulAction(
            taskBuckets = taskBuckets,
            dayTimeline = dayTimeline,
            systemsDueForReview = systemsDueForReview,
            attentionInitiatives = attentionInitiatives
        )

        return PlanWorkspaceSnapshot(
            todayStr = todayStr,
            goals = goalSummaries,
            roadmapGoals = roadmapGoals,
            roadmapStepsByGoalId = roadmapStepsByGoalId,
            initiatives = initiatives,
            activeInitiatives = activeInitiatives,
            completedOrArchivedInitiatives = completedOrArchivedInitiatives,
            attentionInitiatives = attentionInitiatives,
            tasks = taskBuckets,
            habits = habits,
            routines = routines,
            systems = systems,
            dayTimeline = dayTimeline,
            upcomingScheduledBlocks = upcomingScheduledBlocks,
            reviewsSorted = reviewsSorted,
            recentDaySessions = recentDaySessions,
            systemsDueForReview = systemsDueForReview,
            nextAction = nextAction,
            activeSprint = state.activeSprint,
            antiGoals = state.antiGoals,
            measurableTargets = state.measurableTargets
        )
    }

    fun partitionTasks(allTasks: List<ConnectedTask>, todayStr: String): PlanTaskBuckets {
        val comparator = compareBy<ConnectedTask>(
            { priorityOrder[it.priority.lowercase()] ?: 2 },
            { it.scheduledDate?.ifBlank { "9999-12-31" } ?: "9999-12-31" },
            { it.title.lowercase() }
        )

        val incomplete = allTasks.filterNot(::isTaskCompleted)
        val completed = allTasks
            .filter(::isTaskCompleted)
            .sortedByDescending { it.completedAt ?: it.updatedAt }

        val overdue = incomplete
            .filter { !it.scheduledDate.isNullOrBlank() && it.scheduledDate < todayStr }
            .sortedWith(comparator)
        val today = incomplete
            .filter { it.scheduledDate == todayStr }
            .sortedWith(comparator)
        val upcoming = incomplete
            .filter { !it.scheduledDate.isNullOrBlank() && it.scheduledDate > todayStr }
            .sortedWith(comparator)
        val unscheduled = incomplete
            .filter { it.scheduledDate.isNullOrBlank() }
            .sortedWith(comparator)
        val priority = incomplete
            .filter { isHighPriority(it.priority) }
            .sortedWith(comparator)

        return PlanTaskBuckets(
            today = today,
            upcoming = upcoming,
            overdue = overdue,
            unscheduled = unscheduled,
            priority = priority,
            completed = completed
        )
    }

    private fun buildInitiatives(
        state: AppState,
        goalSummaries: List<PlanGoalSummary>,
        roadmapStepsByGoalId: Map<String, List<RoadmapStep>>,
        todayStr: String
    ): List<PlanInitiativeSummary> {
        val out = mutableListOf<PlanInitiativeSummary>()

        // 1. Roadmap goals (with nested steps)
        state.roadmapGoals.forEach { rg ->
            val steps = roadmapStepsByGoalId[rg.id].orEmpty()
            val doneSteps = steps.count { it.isCompleted }
            val totalSteps = steps.size
            val pct = if (totalSteps > 0) ((doneSteps.toDouble() / totalSteps) * 100.0).toInt().coerceIn(0, 100) else 0
            val closed = isGoalCompletedOrArchived(rg.status)
            val overdue = !closed && !rg.targetCompletionDate.isNullOrBlank() && rg.targetCompletionDate < todayStr
            val overdueStepCount = if (closed) 0 else steps.count { !it.isCompleted && !it.plannedDate.isNullOrBlank() && it.plannedDate < todayStr }
            val reason = when {
                overdue -> "Target date passed (${rg.targetCompletionDate})"
                overdueStepCount > 0 -> "$overdueStepCount overdue step${if (overdueStepCount == 1) "" else "s"}"
                !closed && totalSteps == 0 -> "No steps added yet"
                else -> null
            }
            out += PlanInitiativeSummary(
                id = rg.id,
                kind = PlanInitiativeKind.ROADMAP_GOAL,
                title = rg.title,
                objective = rg.description.ifBlank { "Roadmap milestone track" },
                status = rg.status,
                targetDate = rg.targetCompletionDate,
                completedUnits = doneSteps,
                totalUnits = totalSteps,
                progressPercent = pct,
                linkedTasksCount = 0,
                isCompletedOrArchived = closed,
                needsAttention = reason != null,
                attentionReason = reason,
                nextStepTitle = steps.firstOrNull { !it.isCompleted }?.title
            )
        }

        // 2. Multi-step ConnectedGoals (milestones, linked tasks, or child goals)
        goalSummaries
            .filter { it.totalMilestonesCount > 0 || it.linkedTasks.isNotEmpty() || it.childGoalCount > 0 }
            .forEach { gs ->
                val g = gs.goal
                val closed = isGoalCompletedOrArchived(g.status)
                val openTasks = gs.linkedTasks.count { !isTaskCompleted(it) }
                val reason = when {
                    gs.isOverdue -> "Target date passed (${g.targetDate})"
                    !closed && openTasks == 0 && gs.completedMilestonesCount < gs.totalMilestonesCount -> "No open linked task for next milestone"
                    else -> null
                }
                out += PlanInitiativeSummary(
                    id = g.id,
                    kind = PlanInitiativeKind.GOAL_INITIATIVE,
                    title = g.title,
                    objective = g.description.ifBlank { "${gs.horizonLabel} goal initiative" },
                    status = g.status,
                    targetDate = g.targetDate,
                    completedUnits = gs.completedMilestonesCount + gs.completedTasksCount,
                    totalUnits = gs.totalMilestonesCount + gs.linkedTasks.size,
                    progressPercent = gs.computedProgressPercent,
                    linkedTasksCount = gs.linkedTasks.size,
                    isCompletedOrArchived = closed,
                    needsAttention = reason != null,
                    attentionReason = reason,
                    nextStepTitle = gs.nextActionTitle
                )
            }

        // 3. Transformation Cycles
        state.transformationCycles.orEmpty().forEach { cycle ->
            val closed = isGoalCompletedOrArchived(cycle.status)
            val overdue = !closed && cycle.endDate.isNotBlank() && cycle.endDate < todayStr
            val reason = if (overdue) "Cycle end date passed (${cycle.endDate})" else null
            out += PlanInitiativeSummary(
                id = cycle.id,
                kind = PlanInitiativeKind.TRANSFORMATION_CYCLE,
                title = "Cycle (${cycle.startDate} to ${cycle.endDate})",
                objective = cycle.reflectionNotes?.takeIf { it.isNotBlank() }
                    ?: "${cycle.priorityGoalIds.size} priority goal(s), ${cycle.domainIds.size} domain(s)",
                status = cycle.status,
                targetDate = cycle.endDate.takeIf { it.isNotBlank() },
                completedUnits = if (closed) 1 else 0,
                totalUnits = 1,
                progressPercent = if (closed) 100 else 0,
                linkedTasksCount = cycle.weeklyActionIds.size,
                isCompletedOrArchived = closed,
                needsAttention = reason != null,
                attentionReason = reason,
                nextStepTitle = if (closed) null else "Review active cycle commitments"
            )
        }

        // 4. Future Horizon Plans
        state.futureHorizonPlans.orEmpty().forEach { hp ->
            val closed = isGoalCompletedOrArchived(hp.status)
            val doneItems = hp.checklistItems.count { it.completed }
            val totalItems = hp.checklistItems.size
            val pct = if (totalItems > 0) ((doneItems.toDouble() / totalItems) * 100.0).toInt().coerceIn(0, 100) else 0
            val dueRef = hp.endDate?.takeIf { it.isNotBlank() } ?: hp.startDate.takeIf { it.isNotBlank() }
            val overdue = !closed && !dueRef.isNullOrBlank() && dueRef < todayStr
            val reason = if (overdue) "Planned date passed ($dueRef)" else null
            out += PlanInitiativeSummary(
                id = hp.id,
                kind = PlanInitiativeKind.HORIZON_PLAN,
                title = hp.title,
                objective = hp.description.ifBlank { hp.woopOutcome ?: "Horizon plan" },
                status = hp.status,
                targetDate = dueRef,
                completedUnits = doneItems,
                totalUnits = totalItems,
                progressPercent = pct,
                linkedTasksCount = totalItems,
                isCompletedOrArchived = closed,
                needsAttention = reason != null,
                attentionReason = reason,
                nextStepTitle = hp.checklistItems.firstOrNull { !it.completed }?.text
            )
        }

        return out.sortedWith(
            compareBy<PlanInitiativeSummary>(
                { it.isCompletedOrArchived },
                { !it.needsAttention },
                { it.targetDate?.ifBlank { "9999-12-31" } ?: "9999-12-31" }
            )
        )
    }

    private fun classifyHorizon(targetDate: String?, todayStr: String): String {
        if (targetDate.isNullOrBlank()) return "Flexible"
        val delta = runCatching { DateTimeUtils.daysBetween(todayStr, targetDate) }.getOrNull() ?: return "Flexible"
        return when {
            delta <= 30 -> "Short-Term"
            delta <= 120 -> "Medium-Term"
            else -> "Long-Term"
        }
    }

    private fun formatRoutineTimeLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
        "morning" -> "Morning"
        "afternoon" -> "Afternoon"
        "focus" -> "Focus"
        "evening" -> "Evening"
        else -> "Anytime"
    }

    private fun routineTimeOrder(raw: String?): Int = when (raw?.trim()?.lowercase()) {
        "morning" -> 0
        "focus" -> 1
        "afternoon" -> 2
        "evening" -> 3
        else -> 4
    }

    private fun deriveNextMeaningfulAction(
        taskBuckets: PlanTaskBuckets,
        dayTimeline: HierarchicalDayTimeline,
        systemsDueForReview: List<PlanSystemReviewStatus>,
        attentionInitiatives: List<PlanInitiativeSummary>
    ): PlanNextAction {
        val activeBlock = dayTimeline.focalBlock?.takeIf { it.derived.canonicalState == CanonicalBlockState.ACTIVE }
        if (activeBlock != null) {
            return PlanNextAction(
                kind = "active_block",
                title = activeBlock.block.title,
                subtitle = "Active right now (${activeBlock.derived.timeRangeLabel})",
                targetId = activeBlock.block.id
            )
        }
        val overdueTask = taskBuckets.overdue.firstOrNull()
        if (overdueTask != null) {
            return PlanNextAction(
                kind = "overdue_task",
                title = overdueTask.title,
                subtitle = "Overdue from ${overdueTask.scheduledDate} — complete or reschedule calmly",
                targetId = overdueTask.id
            )
        }
        val recoveryBlock = dayTimeline.recoveryBlocks.firstOrNull()
        if (recoveryBlock != null) {
            return PlanNextAction(
                kind = "recovery_block",
                title = recoveryBlock.block.title,
                subtitle = "Earlier block (${recoveryBlock.derived.timeRangeLabel}) ready to recover",
                targetId = recoveryBlock.block.id
            )
        }
        val highTask = taskBuckets.priority.firstOrNull()
        if (highTask != null) {
            val dueNote = highTask.scheduledDate?.takeIf { it.isNotBlank() }?.let { "Due $it" } ?: "Unscheduled priority"
            return PlanNextAction(
                kind = "priority_task",
                title = highTask.title,
                subtitle = "${highTask.priority.replaceFirstChar { it.uppercase() }} priority · $dueNote",
                targetId = highTask.id
            )
        }
        val todayTask = taskBuckets.today.firstOrNull()
        if (todayTask != null) {
            return PlanNextAction(
                kind = "today_task",
                title = todayTask.title,
                subtitle = "Scheduled for today · ${todayTask.estimatedDurationMinutes}m",
                targetId = todayTask.id
            )
        }
        val nextBlock = dayTimeline.focalBlock?.takeIf { it.derived.canonicalState == CanonicalBlockState.SCHEDULED }
        if (nextBlock != null) {
            return PlanNextAction(
                kind = "scheduled_block",
                title = nextBlock.block.title,
                subtitle = "Next time block at ${nextBlock.block.scheduledTime} (${nextBlock.derived.durationMinutes}m)",
                targetId = nextBlock.block.id
            )
        }
        val sysDue = systemsDueForReview.firstOrNull()
        if (sysDue != null) {
            return PlanNextAction(
                kind = "review_due",
                title = "Review system: ${sysDue.system.name}",
                subtitle = "Due since ${sysDue.system.nextReviewDate}",
                targetId = sysDue.system.id
            )
        }
        val attInit = attentionInitiatives.firstOrNull()
        if (attInit != null) {
            return PlanNextAction(
                kind = "review_due",
                title = attInit.title,
                subtitle = attInit.attentionReason ?: "Needs review",
                targetId = attInit.id
            )
        }
        return PlanNextAction(
            kind = "open",
            title = "Nothing overdue or urgent",
            subtitle = "Add a priority task, link a goal milestone, or plan a block in Time Blocking."
        )
    }

    /**
     * Pure mutation helper to toggle completion on a canonical ConnectedTask
     * using status = "done" (matching AnalyticsAndReviewEngine and TimeBlockingEngine).
     */
    fun toggleConnectedTaskCompletion(
        state: AppState,
        taskId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val currentTask = state.connectedTasks.orEmpty().firstOrNull { it.id == taskId } ?: return state
        val willComplete = !isTaskCompleted(currentTask)
        val nextStatus = if (willComplete) "done" else "todo"
        val nextTasks = state.connectedTasks.orEmpty().map { task ->
            if (task.id == taskId) {
                task.copy(
                    status = nextStatus,
                    completedAt = if (willComplete) nowMs else null,
                    updatedAt = nowMs
                )
            } else {
                task
            }
        }
        val nextTimeBlocks = state.timeBlocks?.map { tb ->
            val matches = tb.id == currentTask.timeBlockId || (tb.linkedEntityType == "task" && tb.linkedEntityId == taskId)
            if (matches) {
                tb.copy(
                    completed = willComplete,
                    outcome = if (willComplete) "completed" else "scheduled",
                    status = if (willComplete) "completed" else "scheduled"
                )
            } else {
                tb
            }
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { cb ->
            val matches = cb.id == currentTask.timeBlockId || (cb.linkedEntityType == "task" && cb.linkedEntityId == taskId)
            if (matches) {
                cb.copy(
                    isCompleted = willComplete,
                    outcome = if (willComplete) "completed" else "scheduled",
                    updatedAt = nowMs
                )
            } else {
                cb
            }
        }
        return state.copy(
            connectedTasks = nextTasks,
            timeBlocks = nextTimeBlocks,
            connectedTimeBlocks = nextConnectedBlocks
        )
    }

    /**
     * Pure mutation helper to toggle a milestone inside a canonical ConnectedGoal and recompute progressPercent.
     */
    fun toggleGoalMilestone(
        state: AppState,
        goalId: String,
        milestoneId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextGoals = state.connectedGoals.orEmpty().map { goal ->
            if (goal.id != goalId) return@map goal
            val nextMilestones = goal.milestones.map { ms ->
                if (ms.id == milestoneId) {
                    val nextDone = !ms.isCompleted
                    ms.copy(
                        isCompleted = nextDone,
                        completedAt = if (nextDone) nowMs else null
                    )
                } else {
                    ms
                }
            }
            val linkedCount = state.connectedTasks.orEmpty().count { it.goalId == goal.id || it.id in goal.taskIds }
            val linkedDone = state.connectedTasks.orEmpty().count { (it.goalId == goal.id || it.id in goal.taskIds) && isTaskCompleted(it) }
            val totalUnits = nextMilestones.size + linkedCount
            val pct = if (totalUnits > 0) {
                (((nextMilestones.count { it.isCompleted } + linkedDone).toDouble() / totalUnits.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            } else {
                goal.progressPercent
            }
            goal.copy(
                milestones = nextMilestones,
                progressPercent = pct,
                updatedAt = nowMs
            )
        }
        return state.copy(connectedGoals = nextGoals)
    }
}
