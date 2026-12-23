package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GoalMilestone
import com.selfcarehero.nativeapp.domain.PlanWorkspaceEngine
import com.selfcarehero.nativeapp.domain.QuickAddGoalParams
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine

/**
 * Canonical ViewModel pathways for the Plan workspace.
 * Every mutation updates existing AppState stores (connectedTasks, connectedGoals, timeBlocks, connectedTimeBlocks)
 * so Today, Time Blocking, Insights, and Plan share one source of truth.
 */
fun SanctuaryViewModel.createPlanTask(
    title: String,
    priority: String = "medium",
    scheduledDate: String? = DateTimeUtils.todayStr(),
    estimatedMinutes: Int = 30,
    goalId: String? = null,
    pillar: String = "build",
    notes: String? = null
): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return false
    val now = System.currentTimeMillis()
    val cleanDate = scheduledDate?.trim()?.takeIf { it.isNotBlank() }
    val cleanGoalId = goalId?.trim()?.takeIf { it.isNotBlank() }
    updateState(toast = "Added task '$cleanTitle'") { s ->
        val (task, _) = RelationshipEngine.createQuickAddTask(
            QuickAddTaskParams(
                title = cleanTitle,
                pillar = pillar,
                priority = priority.lowercase(),
                estimatedDurationMinutes = estimatedMinutes.coerceIn(5, 480),
                scheduledDate = cleanDate,
                goalId = cleanGoalId,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                isBacklog = cleanDate == null
            ),
            nowMs = now
        )
        // createQuickAddTask defaults scheduledDate to today when null; preserve explicit unscheduled tasks.
        val normalizedTask = if (cleanDate == null) {
            task.copy(scheduledDate = null, isBacklog = true)
        } else {
            task
        }
        val nextGoals = if (cleanGoalId != null) {
            s.connectedGoals.orEmpty().map { g ->
                if (g.id == cleanGoalId && normalizedTask.id !in g.taskIds) {
                    g.copy(taskIds = g.taskIds + normalizedTask.id, updatedAt = now)
                } else {
                    g
                }
            }
        } else {
            s.connectedGoals
        }
        s.copy(
            connectedTasks = listOf(normalizedTask) + s.connectedTasks.orEmpty(),
            connectedGoals = nextGoals
        )
    }
    return true
}

fun SanctuaryViewModel.updatePlanTask(
    taskId: String,
    title: String,
    priority: String,
    scheduledDate: String?,
    estimatedMinutes: Int,
    notes: String?,
    goalId: String?
): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return false
    val now = System.currentTimeMillis()
    val cleanDate = scheduledDate?.trim()?.takeIf { it.isNotBlank() }
    val cleanGoalId = goalId?.trim()?.takeIf { it.isNotBlank() }
    updateState(toast = "Updated task '$cleanTitle'") { s ->
        val prev = s.connectedTasks.orEmpty().firstOrNull { it.id == taskId } ?: return@updateState s
        val nextTasks = s.connectedTasks.orEmpty().map { task ->
            if (task.id == taskId) {
                task.copy(
                    title = cleanTitle,
                    priority = priority.lowercase(),
                    scheduledDate = cleanDate,
                    isBacklog = cleanDate == null && task.timeBlockId == null,
                    estimatedDurationMinutes = estimatedMinutes.coerceIn(5, 480),
                    notes = notes?.trim()?.takeIf { it.isNotBlank() },
                    goalId = cleanGoalId,
                    updatedAt = now
                )
            } else {
                task
            }
        }
        val nextGoals = s.connectedGoals?.map { g ->
            when {
                g.id == prev.goalId && g.id != cleanGoalId ->
                    g.copy(taskIds = g.taskIds.filterNot { it == taskId }, updatedAt = now)
                g.id == cleanGoalId && taskId !in g.taskIds ->
                    g.copy(taskIds = g.taskIds + taskId, updatedAt = now)
                else -> g
            }
        }
        s.copy(connectedTasks = nextTasks, connectedGoals = nextGoals)
    }
    return true
}

fun SanctuaryViewModel.togglePlanTaskComplete(taskId: String) {
    val now = System.currentTimeMillis()
    var message: String? = null
    updateState(onCommitted = { _, _ -> message?.let { showToast(it) } }) { s ->
        val prev = s.connectedTasks.orEmpty().firstOrNull { it.id == taskId } ?: return@updateState s
        val willComplete = !PlanWorkspaceEngine.isTaskCompleted(prev)
        message = if (willComplete) "Completed '${prev.title}'" else "Reopened '${prev.title}'"
        PlanWorkspaceEngine.toggleConnectedTaskCompletion(s, taskId, now)
    }
}

fun SanctuaryViewModel.reschedulePlanTask(taskId: String, newDate: String?) {
    val cleanDate = newDate?.trim()?.takeIf { it.isNotBlank() }
    val now = System.currentTimeMillis()
    val toastMsg = if (cleanDate != null) "Rescheduled task to $cleanDate" else "Moved task to unscheduled"
    updateState(toast = toastMsg) { s ->
        s.copy(
            connectedTasks = s.connectedTasks.orEmpty().map { task ->
                if (task.id == taskId) {
                    task.copy(
                        scheduledDate = cleanDate,
                        isBacklog = cleanDate == null && task.timeBlockId == null,
                        updatedAt = now
                    )
                } else {
                    task
                }
            }
        )
    }
}

fun SanctuaryViewModel.deletePlanTask(taskId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Deleted task") { s ->
        val nextTasks = s.connectedTasks.orEmpty().filterNot { it.id == taskId }
        val nextGoals = s.connectedGoals?.map { g ->
            if (taskId in g.taskIds) g.copy(taskIds = g.taskIds.filterNot { it == taskId }, updatedAt = now) else g
        }
        s.copy(connectedTasks = nextTasks, connectedGoals = nextGoals)
    }
}

fun SanctuaryViewModel.schedulePlanTaskAsTimeBlock(
    taskId: String,
    dateStr: String = DateTimeUtils.todayStr(),
    startTime: String? = null
) {
    val now = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    updateState(rescheduleAlarms = true, toast = "Scheduled task on Time Blocking timeline") { s ->
        val task = s.connectedTasks.orEmpty().firstOrNull { it.id == taskId } ?: return@updateState s
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val placement = if (!startTime.isNullOrBlank()) QuickPlacement.SPECIFIC_TIME else QuickPlacement.NEXT_FREE
        val res = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = tbState.tasks,
            input = QuickCreateBlockInput(
                title = task.title,
                date = dateStr.ifBlank { today },
                durationMinutes = task.estimatedDurationMinutes.coerceIn(5, 480),
                placement = placement,
                startTime = startTime?.takeIf { it.isNotBlank() },
                category = "deep-work",
                linkedEntityType = "task",
                linkedEntityId = task.id
            ),
            todayStr = today,
            nowMinutes = nowMinutes,
            nowMs = now
        )
        val createdBlockId = res.created.id
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = res.tasks), s, now)
        synced.copy(
            connectedTasks = synced.connectedTasks.orEmpty().map { t ->
                if (t.id == task.id) {
                    t.copy(
                        scheduledDate = dateStr.ifBlank { today },
                        timeBlockId = createdBlockId,
                        isBacklog = false,
                        updatedAt = now
                    )
                } else {
                    t
                }
            }
        )
    }
}

fun SanctuaryViewModel.createPlanGoal(
    title: String,
    description: String = "",
    priority: String = "medium",
    targetDate: String? = null,
    parentGoalId: String? = null,
    initialMilestones: List<String> = emptyList()
): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return false
    val now = System.currentTimeMillis()
    val cleanTarget = targetDate?.trim()?.takeIf { it.isNotBlank() }
    val cleanParent = parentGoalId?.trim()?.takeIf { it.isNotBlank() }
    updateState(toast = "Created goal '$cleanTitle'") { s ->
        val rawGoal = RelationshipEngine.createQuickAddGoal(
            QuickAddGoalParams(
                title = cleanTitle,
                description = description.trim(),
                priority = priority.lowercase(),
                targetDate = cleanTarget,
                initialMilestones = initialMilestones
            ),
            nowMs = now
        )
        val goal: ConnectedGoal = rawGoal.copy(parentGoalId = cleanParent)
        val nextExisting = if (cleanParent != null) {
            s.connectedGoals.orEmpty().map { g ->
                if (g.id == cleanParent) {
                    g.copy(subGoalIds = g.subGoalIds.orEmpty() + goal.id, updatedAt = now)
                } else {
                    g
                }
            }
        } else {
            s.connectedGoals.orEmpty()
        }
        s.copy(connectedGoals = listOf(goal) + nextExisting)
    }
    return true
}

fun SanctuaryViewModel.addPlanGoalMilestone(goalId: String, title: String, targetDate: String? = null): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return false
    val now = System.currentTimeMillis()
    updateState(toast = "Added milestone '$cleanTitle'") { s ->
        s.copy(
            connectedGoals = s.connectedGoals.orEmpty().map { g ->
                if (g.id != goalId) return@map g
                val ms = GoalMilestone(
                    id = DateTimeUtils.nextUniqueId("ms", now),
                    title = cleanTitle,
                    isCompleted = false,
                    targetDate = targetDate?.trim()?.takeIf { it.isNotBlank() }
                )
                g.copy(milestones = g.milestones + ms, updatedAt = now)
            }
        )
    }
    return true
}

fun SanctuaryViewModel.togglePlanGoalMilestone(goalId: String, milestoneId: String) {
    val now = System.currentTimeMillis()
    updateState { s -> PlanWorkspaceEngine.toggleGoalMilestone(s, goalId, milestoneId, now) }
}

fun SanctuaryViewModel.updatePlanGoalStatus(goalId: String, status: String) {
    val now = System.currentTimeMillis()
    val cleanStatus = status.trim().lowercase()
    updateState(toast = "Goal marked $cleanStatus") { s ->
        s.copy(
            connectedGoals = s.connectedGoals.orEmpty().map { g ->
                if (g.id == goalId) {
                    g.copy(
                        status = cleanStatus,
                        completedAt = if (cleanStatus == "completed") (g.completedAt ?: now) else g.completedAt,
                        progressPercent = if (cleanStatus == "completed") 100 else g.progressPercent,
                        updatedAt = now
                    )
                } else {
                    g
                }
            }
        )
    }
}
