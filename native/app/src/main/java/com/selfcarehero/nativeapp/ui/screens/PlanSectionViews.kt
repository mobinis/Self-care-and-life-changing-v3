package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.PlanGoalSummary
import com.selfcarehero.nativeapp.domain.PlanHabitStatus
import com.selfcarehero.nativeapp.domain.PlanInitiativeKind
import com.selfcarehero.nativeapp.domain.PlanInitiativeSummary
import com.selfcarehero.nativeapp.domain.PlanRoutineStatus
import com.selfcarehero.nativeapp.domain.PlanSection
import com.selfcarehero.nativeapp.domain.PlanSystemReviewStatus
import com.selfcarehero.nativeapp.domain.PlanTaskBucket
import com.selfcarehero.nativeapp.domain.PlanWorkspaceEngine
import com.selfcarehero.nativeapp.domain.PlanWorkspaceSnapshot
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addPlanGoalMilestone
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.createPlanGoal
import com.selfcarehero.nativeapp.ui.createPlanTask
import com.selfcarehero.nativeapp.ui.deleteConnectedGoal
import com.selfcarehero.nativeapp.ui.deletePlanTask
import com.selfcarehero.nativeapp.ui.openEveningShutdown
import com.selfcarehero.nativeapp.ui.openFocusSession
import com.selfcarehero.nativeapp.ui.performDailyShutdown
import com.selfcarehero.nativeapp.ui.reschedulePlanTask
import com.selfcarehero.nativeapp.ui.rescheduleTimeBlock
import com.selfcarehero.nativeapp.ui.schedulePlanTaskAsTimeBlock
import com.selfcarehero.nativeapp.ui.startTimeBlock
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleCompleteTimeBlock
import com.selfcarehero.nativeapp.ui.togglePlanGoalMilestone
import com.selfcarehero.nativeapp.ui.togglePlanTaskComplete
import com.selfcarehero.nativeapp.ui.toggleRoadmapStep
import com.selfcarehero.nativeapp.ui.updatePlanGoalStatus
import com.selfcarehero.nativeapp.ui.updatePlanTask
import com.selfcarehero.nativeapp.ui.updateRoadmapGoalStatus

/**
 * Focused section views rendered inside PlanHubScreen's single flat LazyColumn.
 * All mutations flow strictly through existing SanctuaryViewModel pathways and canonical AppState stores.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.planOverviewSection(
    snapshot: PlanWorkspaceSnapshot,
    viewModel: SanctuaryViewModel,
    onSelectSection: (PlanSection) -> Unit,
    onSelectTaskBucket: (PlanTaskBucket) -> Unit,
    onOpenGoalsSubTab: (String) -> Unit,
    onOpenTimeBlocking: () -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    item(key = "overview_next_action") {
        val style = LocalSanctuaryStyle.current
        val action = snapshot.nextAction
        CairnCard(
            borderColor = if (action.kind == "overdue_task" || action.kind == "recovery_block") {
                style.warn.copy(alpha = 0.55f)
            } else {
                style.ember.copy(alpha = 0.45f)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CairnTagBadge(
                    text = when (action.kind) {
                        "active_block" -> "ACTIVE NOW"
                        "overdue_task" -> "OVERDUE"
                        "recovery_block" -> "RECOVER"
                        "priority_task" -> "TOP PRIORITY"
                        "today_task" -> "NEXT TODAY"
                        "scheduled_block" -> "UP NEXT"
                        "review_due" -> "REVIEW DUE"
                        else -> "OPEN DECK"
                    },
                    isEmber = action.kind != "open"
                )
                Text(
                    text = snapshot.todayStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = action.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (action.kind) {
                    "active_block" -> {
                        action.targetId?.let { blockId ->
                            CairnPrimaryButton(onClick = { viewModel.openFocusSession(blockId) }) {
                                Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Resume Focus")
                            }
                            CairnSecondaryButton(onClick = { viewModel.toggleCompleteTimeBlock(blockId) }) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Complete")
                            }
                        }
                    }
                    "overdue_task", "priority_task", "today_task" -> {
                        action.targetId?.let { taskId ->
                            CairnPrimaryButton(onClick = { viewModel.togglePlanTaskComplete(taskId) }) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mark Done")
                            }
                            CairnSecondaryButton(onClick = {
                                viewModel.schedulePlanTaskAsTimeBlock(taskId, snapshot.todayStr)
                                onSelectSection(PlanSection.CALENDAR)
                            }) {
                                Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Schedule")
                            }
                        }
                    }
                    "recovery_block" -> {
                        action.targetId?.let { blockId ->
                            CairnPrimaryButton(onClick = {
                                viewModel.rescheduleTimeBlock(blockId, RescheduleTarget.Recover15m(todayStr = snapshot.todayStr))
                            }) {
                                Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recover 15m")
                            }
                            CairnSecondaryButton(onClick = onOpenTimeBlocking) {
                                Text("Open Timeline")
                            }
                        }
                    }
                    "scheduled_block" -> {
                        action.targetId?.let { blockId ->
                            CairnPrimaryButton(onClick = { viewModel.startTimeBlock(blockId) }) {
                                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Block")
                            }
                        }
                        CairnSecondaryButton(onClick = onOpenTimeBlocking) {
                            Text("Open Timeline")
                        }
                    }
                    "review_due" -> {
                        CairnPrimaryButton(onClick = { onSelectSection(PlanSection.REVIEWS) }) {
                            Icon(CairnIcons.FileText, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Reviews")
                        }
                    }
                    else -> {
                        CairnPrimaryButton(onClick = {
                            onSelectTaskBucket(PlanTaskBucket.TODAY)
                            onSelectSection(PlanSection.TASKS_ROUTINES)
                        }) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Task")
                        }
                        CairnSecondaryButton(onClick = onOpenTimeBlocking) {
                            Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Time Blocking")
                        }
                    }
                }
            }
        }
    }

    item(key = "overview_attention_summary") {
        val overdueTasks = snapshot.tasks.overdue
        val overdueGoals = snapshot.goals.filter { it.isOverdue }
        val attentionItems = snapshot.attentionInitiatives
        val systemsDue = snapshot.systemsDueForReview
        if (overdueTasks.isNotEmpty() || overdueGoals.isNotEmpty() || attentionItems.isNotEmpty() || systemsDue.isNotEmpty()) {
            val style = LocalSanctuaryStyle.current
            CairnCard(borderColor = style.warn.copy(alpha = 0.4f)) {
                CairnSectionTitle(
                    title = "Needs Attention",
                    subtitle = "Items overdue or waiting for a next step",
                    icon = CairnIcons.AlertTriangle
                )
                if (overdueTasks.isNotEmpty()) {
                    AttentionRow(
                        label = "${overdueTasks.size} overdue task${if (overdueTasks.size == 1) "" else "s"}",
                        detail = overdueTasks.first().title,
                        actionLabel = "Review",
                        onClick = {
                            onSelectTaskBucket(PlanTaskBucket.OVERDUE)
                            onSelectSection(PlanSection.TASKS_ROUTINES)
                        }
                    )
                }
                if (overdueGoals.isNotEmpty()) {
                    AttentionRow(
                        label = "${overdueGoals.size} overdue goal${if (overdueGoals.size == 1) "" else "s"}",
                        detail = overdueGoals.first().goal.title,
                        actionLabel = "Goals",
                        onClick = {
                            onOpenGoalsSubTab("goals")
                            onSelectSection(PlanSection.GOALS_PROJECTS)
                        }
                    )
                }
                if (attentionItems.isNotEmpty()) {
                    val first = attentionItems.first()
                    AttentionRow(
                        label = "${attentionItems.size} initiative${if (attentionItems.size == 1) "" else "s"} flagged",
                        detail = "${first.title} — ${first.attentionReason ?: "Needs review"}",
                        actionLabel = "Open",
                        onClick = {
                            onOpenGoalsSubTab("projects")
                            onSelectSection(PlanSection.GOALS_PROJECTS)
                        }
                    )
                }
                if (systemsDue.isNotEmpty()) {
                    AttentionRow(
                        label = "${systemsDue.size} life system${if (systemsDue.size == 1) "" else "s"} due for review",
                        detail = systemsDue.first().system.name,
                        actionLabel = "Review",
                        onClick = { onSelectSection(PlanSection.REVIEWS) }
                    )
                }
            }
        }
    }

    item(key = "overview_priorities") {
        val style = LocalSanctuaryStyle.current
        val priorityTasks = snapshot.tasks.priority.take(3)
        val activeGoals = snapshot.goals.filterNot { PlanWorkspaceEngine.isGoalCompletedOrArchived(it.goal.status) }.take(3)
        CairnCard {
            CairnSectionTitle(
                title = "Current Priorities",
                subtitle = "High-priority tasks and active goals",
                icon = CairnIcons.Target,
                trailingActionLabel = "All Goals",
                onTrailingAction = {
                    onOpenGoalsSubTab("goals")
                    onSelectSection(PlanSection.GOALS_PROJECTS)
                }
            )
            if (priorityTasks.isEmpty() && activeGoals.isEmpty()) {
                Text(
                    text = "No active priorities yet. Add a high-priority task or goal to focus your plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                priorityTasks.forEach { task ->
                    CompactTaskRow(
                        task = task,
                        onToggle = { viewModel.togglePlanTaskComplete(task.id) },
                        onSchedule = {
                            viewModel.schedulePlanTaskAsTimeBlock(task.id, snapshot.todayStr)
                            onSelectSection(PlanSection.CALENDAR)
                        }
                    )
                }
                if (activeGoals.isNotEmpty()) {
                    if (priorityTasks.isNotEmpty()) {
                        HorizontalDivider(color = style.line)
                    }
                    activeGoals.forEach { gs ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = gs.goal.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${gs.computedProgressPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (gs.isOverdue) style.warn else style.text2
                                )
                            }
                            CairnProgressTrack(
                                progress = gs.computedProgressPercent / 100f,
                                categoryKey = if (gs.isOverdue) "work" else "systems",
                                contentDescriptionText = "${gs.goal.title} progress ${gs.computedProgressPercent} percent"
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "overview_schedule_snapshot") {
        val style = LocalSanctuaryStyle.current
        val todayEntries = snapshot.dayTimeline.timelineEntries
        val dueTodayTasks = snapshot.tasks.today
        val habitsDone = snapshot.habits.count { it.doneToday }
        val routinesDone = snapshot.routines.count { it.doneToday }
        CairnCard {
            CairnSectionTitle(
                title = "Today & Schedule",
                subtitle = "${dueTodayTasks.size} due task(s) · ${todayEntries.size} time block(s) · $habitsDone/${snapshot.habits.size} habits · $routinesDone/${snapshot.routines.size} routines",
                icon = CairnIcons.CalendarCheck,
                trailingActionLabel = "Time Blocking",
                onTrailingAction = onOpenTimeBlocking
            )
            if (dueTodayTasks.isEmpty() && todayEntries.isEmpty()) {
                Text(
                    text = "No tasks or time blocks scheduled for today yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                dueTodayTasks.take(3).forEach { task ->
                    CompactTaskRow(
                        task = task,
                        onToggle = { viewModel.togglePlanTaskComplete(task.id) },
                        onSchedule = {
                            viewModel.schedulePlanTaskAsTimeBlock(task.id, snapshot.todayStr)
                            onSelectSection(PlanSection.CALENDAR)
                        }
                    )
                }
                if (todayEntries.isNotEmpty()) {
                    if (dueTodayTasks.isNotEmpty()) {
                        HorizontalDivider(color = style.line)
                    }
                    todayEntries.take(3).forEach { entry ->
                        CompactBlockSnapshotRow(entry = entry)
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(onClick = { onSelectSection(PlanSection.CALENDAR) }) {
                    Text("View Calendar")
                }
                CairnSecondaryButton(onClick = { onSelectSection(PlanSection.TASKS_ROUTINES) }) {
                    Text("Tasks & Routines")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.ROADMAP) }) {
                    Text("Roadmap")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.SYSTEMS) }) {
                    Text("Life Systems")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.planGoalsAndProjectsSection(
    snapshot: PlanWorkspaceSnapshot,
    viewModel: SanctuaryViewModel,
    subTab: String,
    onSelectSubTab: (String) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    item(key = "goals_subtab_switch") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSelectChip(
                label = "Goals (${snapshot.goals.size})",
                selected = subTab == "goals",
                onClick = { onSelectSubTab("goals") },
                modifier = Modifier.weight(1f),
                isEmberHighlight = true
            )
            CairnSelectChip(
                label = "Projects & Roadmaps (${snapshot.initiatives.size})",
                selected = subTab == "projects",
                onClick = { onSelectSubTab("projects") },
                modifier = Modifier.weight(1f),
                isEmberHighlight = true
            )
        }
    }

    if (subTab == "goals") {
        snapshot.activeSprint?.let { sprint ->
            item(key = "active_sprint_card") {
                val style = LocalSanctuaryStyle.current
                CairnCard(borderColor = style.ember.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnTagBadge(text = "${sprint.totalDays}-DAY SPRINT", isEmber = true)
                        if (sprint.startDateStr.isNotBlank()) {
                            Text(
                                text = "Started ${sprint.startDateStr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                        }
                    }
                    Text(
                        text = sprint.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    if (sprint.identityStatement.isNotBlank()) {
                        Text(
                            text = sprint.identityStatement,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        item(key = "new_goal_composer") {
            NewGoalComposerCard(
                existingGoals = snapshot.goals.map { it.goal },
                todayStr = snapshot.todayStr,
                onCreateGoal = { title, desc, priority, targetDate, parentId ->
                    viewModel.createPlanGoal(
                        title = title,
                        description = desc,
                        priority = priority,
                        targetDate = targetDate,
                        parentGoalId = parentId
                    )
                }
            )
        }

        if (snapshot.goals.isEmpty()) {
            item(key = "goals_empty") {
                PlanEmptyCard(
                    title = "No goals yet",
                    body = "Create a goal above with an optional target date and parent goal to track milestones and linked tasks."
                )
            }
        } else {
            items(snapshot.goals, key = { "goal_${it.goal.id}" }) { summary ->
                GoalPlanCard(
                    summary = summary,
                    onToggleMilestone = { msId -> viewModel.togglePlanGoalMilestone(summary.goal.id, msId) },
                    onAddMilestone = { msTitle -> viewModel.addPlanGoalMilestone(summary.goal.id, msTitle) },
                    onToggleLinkedTask = { taskId -> viewModel.togglePlanTaskComplete(taskId) },
                    onUpdateStatus = { status -> viewModel.updatePlanGoalStatus(summary.goal.id, status) },
                    onDeleteGoal = { viewModel.deleteConnectedGoal(summary.goal.id) }
                )
            }
        }

        if (snapshot.antiGoals.isNotEmpty()) {
            item(key = "anti_goals_card") {
                val style = LocalSanctuaryStyle.current
                CairnCard {
                    CairnSectionTitle(
                        title = "Anti-Goals",
                        subtitle = "Boundaries you are protecting",
                        icon = CairnIcons.Shield
                    )
                    snapshot.antiGoals.forEach { anti ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = anti.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.text,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${anti.cleanStreakDays}d clean",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.ok
                            )
                        }
                    }
                }
            }
        }
    } else {
        item(key = "projects_data_note") {
            val style = LocalSanctuaryStyle.current
            CairnSunkenBox {
                Text(
                    text = "Derived from existing stores",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Cairn currently has no standalone Project table. This view unites Roadmap Goals (with steps), multi-step Connected Goals, Transformation Cycles, and Future Horizon Plans without duplicating records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.ROADMAP) }) {
                    Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Roadmap Editor")
                }
            }
        }

        if (snapshot.initiatives.isEmpty()) {
            item(key = "projects_empty") {
                PlanEmptyCard(
                    title = "No multi-step initiatives yet",
                    body = "Create a goal with milestones or tasks, or add a Roadmap goal to see it tracked here."
                )
            }
        } else {
            if (snapshot.attentionInitiatives.isNotEmpty()) {
                item(key = "projects_attention_hdr") {
                    SectionLabel("Needs Attention (${snapshot.attentionInitiatives.size})")
                }
                items(snapshot.attentionInitiatives, key = { "init_att_${it.kind.id}_${it.id}" }) { init ->
                    InitiativeCard(
                        initiative = init,
                        roadmapGoal = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapGoals.firstOrNull { it.id == init.id } else null,
                        roadmapSteps = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapStepsByGoalId[init.id].orEmpty() else emptyList(),
                        onToggleRoadmapStep = { stepId -> viewModel.toggleRoadmapStep(stepId) },
                        onUpdateRoadmapStatus = { goalId, status -> viewModel.updateRoadmapGoalStatus(goalId, status) },
                        onOpenRoadmap = { onNavigateGrowth(GrowthHub.ROADMAP) }
                    )
                }
            }

            val steadyActive = snapshot.activeInitiatives.filterNot { it.needsAttention }
            if (steadyActive.isNotEmpty()) {
                item(key = "projects_active_hdr") {
                    SectionLabel("Active (${steadyActive.size})")
                }
                items(steadyActive, key = { "init_act_${it.kind.id}_${it.id}" }) { init ->
                    InitiativeCard(
                        initiative = init,
                        roadmapGoal = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapGoals.firstOrNull { it.id == init.id } else null,
                        roadmapSteps = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapStepsByGoalId[init.id].orEmpty() else emptyList(),
                        onToggleRoadmapStep = { stepId -> viewModel.toggleRoadmapStep(stepId) },
                        onUpdateRoadmapStatus = { goalId, status -> viewModel.updateRoadmapGoalStatus(goalId, status) },
                        onOpenRoadmap = { onNavigateGrowth(GrowthHub.ROADMAP) }
                    )
                }
            }

            if (snapshot.completedOrArchivedInitiatives.isNotEmpty()) {
                item(key = "projects_done_hdr") {
                    SectionLabel("Completed & Archived (${snapshot.completedOrArchivedInitiatives.size})")
                }
                items(snapshot.completedOrArchivedInitiatives, key = { "init_done_${it.kind.id}_${it.id}" }) { init ->
                    InitiativeCard(
                        initiative = init,
                        roadmapGoal = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapGoals.firstOrNull { it.id == init.id } else null,
                        roadmapSteps = if (init.kind == PlanInitiativeKind.ROADMAP_GOAL) snapshot.roadmapStepsByGoalId[init.id].orEmpty() else emptyList(),
                        onToggleRoadmapStep = { stepId -> viewModel.toggleRoadmapStep(stepId) },
                        onUpdateRoadmapStatus = { goalId, status -> viewModel.updateRoadmapGoalStatus(goalId, status) },
                        onOpenRoadmap = { onNavigateGrowth(GrowthHub.ROADMAP) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.planTasksAndRoutinesSection(
    snapshot: PlanWorkspaceSnapshot,
    viewModel: SanctuaryViewModel,
    subTab: String,
    onSelectSubTab: (String) -> Unit,
    selectedBucket: PlanTaskBucket,
    onSelectBucket: (PlanTaskBucket) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit,
    onOpenCalendar: () -> Unit
) {
    item(key = "tasks_subtab_switch") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSelectChip(
                label = "Tasks",
                selected = subTab == "tasks",
                onClick = { onSelectSubTab("tasks") },
                modifier = Modifier.weight(1f),
                isEmberHighlight = true
            )
            CairnSelectChip(
                label = "Habits & Routines",
                selected = subTab == "routines",
                onClick = { onSelectSubTab("routines") },
                modifier = Modifier.weight(1f),
                isEmberHighlight = true
            )
        }
    }

    if (subTab == "tasks") {
        item(key = "task_composer") {
            NewTaskComposerCard(
                todayStr = snapshot.todayStr,
                goals = snapshot.goals.map { it.goal },
                onCreateTask = { title, priority, date, duration, goalId ->
                    viewModel.createPlanTask(
                        title = title,
                        priority = priority,
                        scheduledDate = date,
                        estimatedMinutes = duration,
                        goalId = goalId
                    )
                }
            )
        }

        item(key = "task_buckets") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlanTaskBucket.entries.forEach { bucket ->
                    val count = snapshot.tasks.itemsFor(bucket).size
                    CairnSelectChip(
                        label = "${bucket.label} ($count)",
                        selected = selectedBucket == bucket,
                        onClick = { onSelectBucket(bucket) }
                    )
                }
            }
        }

        val bucketItems = snapshot.tasks.itemsFor(selectedBucket)
        if (bucketItems.isEmpty()) {
            item(key = "tasks_empty_${selectedBucket.id}") {
                PlanEmptyCard(
                    title = "No ${selectedBucket.label.lowercase()} tasks",
                    body = when (selectedBucket) {
                        PlanTaskBucket.OVERDUE -> "You are caught up — nothing scheduled before today is unfinished."
                        PlanTaskBucket.UNSCHEDULED -> "Unscheduled tasks wait here until you assign a date or time block."
                        PlanTaskBucket.COMPLETED -> "Tasks marked done appear here and stay synchronized with linked time blocks."
                        else -> "Add a task above to populate ${selectedBucket.label.lowercase()}."
                    }
                )
            }
        } else {
            val goalTitles = snapshot.goals.associate { it.goal.id to it.goal.title }
            items(bucketItems, key = { "task_${selectedBucket.id}_${it.id}" }) { task ->
                EditablePlanTaskCard(
                    task = task,
                    todayStr = snapshot.todayStr,
                    goalTitle = task.goalId?.let { goalTitles[it] },
                    goals = snapshot.goals.map { it.goal },
                    onToggleComplete = { viewModel.togglePlanTaskComplete(task.id) },
                    onSaveEdit = { title, priority, date, duration, notes, goalId ->
                        viewModel.updatePlanTask(
                            taskId = task.id,
                            title = title,
                            priority = priority,
                            scheduledDate = date,
                            estimatedMinutes = duration,
                            notes = notes,
                            goalId = goalId
                        )
                    },
                    onReschedule = { nextDate -> viewModel.reschedulePlanTask(task.id, nextDate) },
                    onScheduleBlock = {
                        viewModel.schedulePlanTaskAsTimeBlock(task.id, snapshot.todayStr)
                        onOpenCalendar()
                    },
                    onDelete = { viewModel.deletePlanTask(task.id) }
                )
            }
        }
    } else {
        item(key = "habits_routines_distinction") {
            val style = LocalSanctuaryStyle.current
            CairnSunkenBox {
                Text(
                    text = "How these differ from Tasks",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Habits repeat automatically. Routines group ordered steps by time of day. One-time tasks live in the Tasks tab, and scheduled time blocks live on Calendar / Time Blocking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }

        item(key = "habits_hdr") {
            SectionLabel("Repeating Habits (${snapshot.habits.count { it.doneToday }}/${snapshot.habits.size} today)")
        }
        if (snapshot.habits.isEmpty()) {
            item(key = "habits_empty") {
                PlanEmptyCard(
                    title = "No active habits",
                    body = "Create repeating habits in Today or Life Systems to track them alongside your plan."
                )
            }
        } else {
            items(snapshot.habits, key = { "habit_${it.node.id}" }) { item ->
                HabitPlanRow(
                    habit = item,
                    onToggle = { viewModel.toggleHabit(item.node.id) }
                )
            }
        }

        item(key = "routines_hdr") {
            SectionLabel("Scheduled Routines (${snapshot.routines.count { it.doneToday }}/${snapshot.routines.size} today)")
        }
        if (snapshot.routines.isEmpty()) {
            item(key = "routines_empty") {
                PlanEmptyCard(
                    title = "No routines configured",
                    body = "Add morning, focus, or evening routines to run repeatable step sequences."
                )
            }
        } else {
            items(snapshot.routines, key = { "routine_${it.routine.id}" }) { item ->
                RoutinePlanRow(
                    routine = item,
                    onComplete = { viewModel.completeRoutine(item.routine) }
                )
            }
        }

        if (snapshot.systems.isNotEmpty()) {
            item(key = "systems_hdr") {
                SectionLabel("Life Systems (${snapshot.systems.size})")
            }
            items(snapshot.systems, key = { "sys_${it.system.id}" }) { sys ->
                SystemSummaryRow(
                    status = sys,
                    onOpenSystems = { onNavigateGrowth(GrowthHub.SYSTEMS) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.planCalendarSection(
    snapshot: PlanWorkspaceSnapshot,
    viewModel: SanctuaryViewModel,
    onOpenTimeBlocking: () -> Unit
) {
    item(key = "calendar_cta_card") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.ember.copy(alpha = 0.4f)) {
            CairnSectionTitle(
                title = "Time Blocking Workspace",
                subtitle = "Drag slots, run focus sessions, edit schedules, and manage alarms.",
                icon = CairnIcons.Clock
            )
            CairnPrimaryButton(
                onClick = onOpenTimeBlocking,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Time Blocking")
            }
        }
    }

    if (snapshot.dayTimeline.recoveryBlocks.isNotEmpty()) {
        item(key = "cal_recovery_hdr") {
            SectionLabel("Earlier Blocks to Recover (${snapshot.dayTimeline.recoveryBlocks.size})")
        }
            items(snapshot.dayTimeline.recoveryBlocks, key = { "cal_rec_${it.block.id}" }) { entry ->
            CalendarBlockRow(
                entry = entry,
                onStart = { viewModel.startTimeBlock(entry.block.id) },
                onFocus = { viewModel.openFocusSession(entry.block.id) },
                onToggleComplete = { viewModel.toggleCompleteTimeBlock(entry.block.id) },
                onRecover = {
                    viewModel.rescheduleTimeBlock(entry.block.id, RescheduleTarget.Recover15m(todayStr = snapshot.todayStr))
                }
            )
        }
    }

    item(key = "cal_today_hdr") {
        SectionLabel("Today's Timeline (${snapshot.dayTimeline.timelineEntries.size})")
    }
    if (snapshot.dayTimeline.timelineEntries.isEmpty()) {
        item(key = "cal_today_empty") {
            PlanEmptyCard(
                title = "No blocks scheduled today",
                body = "Schedule a task from Tasks or open Time Blocking to map your day."
            )
        }
    } else {
        items(snapshot.dayTimeline.timelineEntries, key = { "cal_tb_${it.block.id}" }) { entry ->
            CalendarBlockRow(
                entry = entry,
                onStart = { viewModel.startTimeBlock(entry.block.id) },
                onFocus = { viewModel.openFocusSession(entry.block.id) },
                onToggleComplete = { viewModel.toggleCompleteTimeBlock(entry.block.id) },
                onRecover = {
                    viewModel.rescheduleTimeBlock(entry.block.id, RescheduleTarget.Recover15m(todayStr = snapshot.todayStr))
                }
            )
        }
    }

    if (snapshot.upcomingScheduledBlocks.isNotEmpty()) {
        item(key = "cal_upcoming_hdr") {
            SectionLabel("Upcoming Days (${snapshot.upcomingScheduledBlocks.size})")
        }
        items(snapshot.upcomingScheduledBlocks, key = { "cal_up_${it.id}" }) { block ->
            val style = LocalSanctuaryStyle.current
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = style.text
                        )
                        Text(
                            text = "${block.date} · ${block.scheduledTime.ifBlank { "Unset" }} · ${block.estimatedDurationMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    CairnTagBadge(text = block.category)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.planReviewsSection(
    snapshot: PlanWorkspaceSnapshot,
    viewModel: SanctuaryViewModel,
    onNavigateGrowth: (GrowthHub) -> Unit,
    onSelectTaskBucket: (PlanTaskBucket) -> Unit,
    onSelectSection: (PlanSection) -> Unit
) {
    item(key = "review_daily_closure") {
        val style = LocalSanctuaryStyle.current
        val todaySession = snapshot.recentDaySessions.firstOrNull { it.date == snapshot.todayStr }
        CairnCard {
            CairnSectionTitle(
                title = "Daily Closure & Rollover",
                subtitle = if (todaySession != null) "Today's session note saved" else "Wrap up today and move unfinished blocks cleanly",
                icon = CairnIcons.Moon
            )
            todaySession?.wholeSessionNote?.takeIf { it.isNotBlank() }?.let { note ->
                CairnSunkenBox {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { viewModel.performDailyShutdown(snapshot.todayStr, true) }) {
                    Text("Roll Over Unfinished Blocks")
                }
                CairnSecondaryButton(onClick = { viewModel.openEveningShutdown() }) {
                    Text("Evening Shutdown")
                }
            }
        }
    }

    item(key = "review_unfinished_recovery") {
        val style = LocalSanctuaryStyle.current
        val overdueCount = snapshot.tasks.overdue.size
        val recoveryCount = snapshot.dayTimeline.recoveryBlocks.size
        CairnCard {
            CairnSectionTitle(
                title = "Unfinished-Work Recovery",
                subtitle = "$overdueCount overdue task(s) · $recoveryCount block(s) to recover",
                icon = CairnIcons.RefreshCw
            )
            if (overdueCount == 0 && recoveryCount == 0) {
                Text(
                    text = "No overdue tasks or missed blocks waiting for recovery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (overdueCount > 0) {
                        CairnSecondaryButton(onClick = {
                            onSelectTaskBucket(PlanTaskBucket.OVERDUE)
                            onSelectSection(PlanSection.TASKS_ROUTINES)
                        }) {
                            Text("Review $overdueCount Overdue")
                        }
                    }
                    if (recoveryCount > 0) {
                        CairnSecondaryButton(onClick = { onSelectSection(PlanSection.CALENDAR) }) {
                            Text("Recover $recoveryCount Block(s)")
                        }
                    }
                }
            }
        }
    }

    item(key = "review_wizard_form") {
        ReviewComposerCard(
            onSubmit = { periodType, wins, friction, vitality, commitments ->
                viewModel.submitReviewWizard(
                    periodType = periodType,
                    winsText = wins,
                    frictionTags = emptyList(),
                    frictionNotes = friction,
                    vitalityRating = vitality,
                    commitments = commitments
                )
            }
        )
    }

    if (snapshot.systemsDueForReview.isNotEmpty()) {
        item(key = "review_systems_due_hdr") {
            SectionLabel("Life Systems Due for Review (${snapshot.systemsDueForReview.size})")
        }
        items(snapshot.systemsDueForReview, key = { "rev_sys_${it.system.id}" }) { sys ->
            SystemSummaryRow(
                status = sys,
                onOpenSystems = { onNavigateGrowth(GrowthHub.SYSTEMS) }
            )
        }
    }

    item(key = "review_history_hdr") {
        SectionLabel("Saved Review History (${snapshot.reviewsSorted.size})")
    }
    if (snapshot.reviewsSorted.isEmpty()) {
        item(key = "review_history_empty") {
            PlanEmptyCard(
                title = "No saved reviews yet",
                body = "Submit a weekly or monthly review above to build your real review history."
            )
        }
    } else {
        items(snapshot.reviewsSorted, key = { "rev_${it.id}" }) { entry ->
            SavedReviewCard(entry)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val style = LocalSanctuaryStyle.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = style.text2,
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun PlanEmptyCard(title: String, body: String) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
    }
}

@Composable
private fun AttentionRow(
    label: String,
    detail: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = style.warn
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        CairnSecondaryButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun CompactTaskRow(
    task: ConnectedTask,
    onToggle: () -> Unit,
    onSchedule: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val done = PlanWorkspaceEngine.isTaskCompleted(task)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Checkbox, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (done) CairnIcons.CheckCircle2 else CairnIcons.Target,
                contentDescription = if (done) "Completed ${task.title}" else "Mark ${task.title} complete",
                tint = if (done) style.ok else style.text3,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (done) style.text3 else style.text,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(task.priority.replaceFirstChar { it.uppercase() })
                        task.scheduledDate?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                        append(" · ${task.estimatedDurationMinutes}m")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
        }
        if (onSchedule != null && !done && task.timeBlockId.isNullOrBlank()) {
            IconButton(onClick = onSchedule, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = CairnIcons.Calendar,
                    contentDescription = "Schedule ${task.title} as time block",
                    tint = style.text2,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactBlockSnapshotRow(entry: TimelineAgendaEntry) {
    val style = LocalSanctuaryStyle.current
    val tone = when (entry.derived.canonicalState) {
        CanonicalBlockState.ACTIVE -> CairnStatusTone.ACTIVE
        CanonicalBlockState.COMPLETED -> CairnStatusTone.COMPLETED
        CanonicalBlockState.MISSED -> CairnStatusTone.WARN
        CanonicalBlockState.SKIPPED -> CairnStatusTone.NEUTRAL
        else -> CairnStatusTone.PLANNED
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.block.title,
                style = MaterialTheme.typography.bodyMedium,
                color = style.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.derived.timeRangeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        }
        CairnStatusDot(label = entry.derived.stateLabel, tone = tone)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewGoalComposerCard(
    existingGoals: List<ConnectedGoal>,
    todayStr: String,
    onCreateGoal: (title: String, description: String, priority: String, targetDate: String?, parentGoalId: String?) -> Boolean
) {
    val style = LocalSanctuaryStyle.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("medium") }
    var targetDate by rememberSaveable { mutableStateOf("") }
    var parentGoalId by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    CairnCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                Text(
                    text = "New Goal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse new goal form" else "Expand new goal form",
                tint = style.text2
            )
        }
        if (expanded) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("Goal title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = style.ember,
                    unfocusedBorderColor = style.lineStrong
                )
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Why it matters (optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = style.ember,
                    unfocusedBorderColor = style.lineStrong
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("critical", "high", "medium", "low").forEach { p ->
                    CairnSelectChip(
                        label = p.replaceFirstChar { it.uppercase() },
                        selected = priority == p,
                        onClick = { priority = p }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = "30d",
                    selected = targetDate == DateTimeUtils.addDays(todayStr, 30),
                    onClick = { targetDate = DateTimeUtils.addDays(todayStr, 30) }
                )
                CairnSelectChip(
                    label = "90d",
                    selected = targetDate == DateTimeUtils.addDays(todayStr, 90),
                    onClick = { targetDate = DateTimeUtils.addDays(todayStr, 90) }
                )
                CairnSelectChip(
                    label = "Flexible",
                    selected = targetDate.isBlank(),
                    onClick = { targetDate = "" }
                )
            }
            if (existingGoals.isNotEmpty()) {
                Text(
                    text = "Parent goal (optional)",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(
                        label = "Top-level",
                        selected = parentGoalId.isBlank(),
                        onClick = { parentGoalId = "" }
                    )
                    existingGoals.take(4).forEach { g ->
                        CairnSelectChip(
                            label = g.title.take(18),
                            selected = parentGoalId == g.id,
                            onClick = { parentGoalId = g.id }
                        )
                    }
                }
            }
            errorMsg?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.labelSmall, color = style.danger)
            }
            CairnPrimaryButton(
                onClick = {
                    val ok = onCreateGoal(
                        title,
                        description,
                        priority,
                        targetDate.takeIf { it.isNotBlank() },
                        parentGoalId.takeIf { it.isNotBlank() }
                    )
                    if (ok) {
                        title = ""
                        description = ""
                        priority = "medium"
                        targetDate = ""
                        parentGoalId = ""
                        expanded = false
                    } else {
                        errorMsg = "Enter a goal title."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create Goal")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalPlanCard(
    summary: PlanGoalSummary,
    onToggleMilestone: (String) -> Unit,
    onAddMilestone: (String) -> Boolean,
    onToggleLinkedTask: (String) -> Unit,
    onUpdateStatus: (String) -> Unit,
    onDeleteGoal: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val goal = summary.goal
    var expanded by rememberSaveable(goal.id) { mutableStateOf(false) }
    var newMilestone by rememberSaveable(goal.id) { mutableStateOf("") }

    CairnCard(
        borderColor = if (summary.isOverdue) style.warn.copy(alpha = 0.5f) else style.line
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CairnTagBadge(text = summary.horizonLabel, isEmber = summary.isOverdue)
                    CairnTagBadge(text = goal.status.replaceFirstChar { it.uppercase() })
                    if (summary.childGoalCount > 0) {
                        CairnTagBadge(text = "${summary.childGoalCount} sub-goal(s)")
                    }
                }
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            Text(
                text = "${summary.computedProgressPercent}%",
                style = MaterialTheme.typography.titleSmall,
                color = if (summary.isOverdue) style.warn else style.text2
            )
        }
        CairnProgressTrack(
            progress = summary.computedProgressPercent / 100f,
            categoryKey = if (summary.isOverdue) "work" else "systems",
            contentDescriptionText = "${goal.title} ${summary.computedProgressPercent} percent complete"
        )
        Text(
            text = buildString {
                append("${summary.completedMilestonesCount}/${summary.totalMilestonesCount} milestones")
                append(" · ${summary.completedTasksCount}/${summary.linkedTasks.size} linked tasks")
                goal.targetDate?.takeIf { it.isNotBlank() }?.let { append(" · Target $it") }
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (summary.isOverdue) style.warn else style.text2
        )
        if (expanded) {
            if (goal.description.isNotBlank()) {
                Text(text = goal.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
            if (goal.milestones.isNotEmpty()) {
                HorizontalDivider(color = style.line)
                goal.milestones.forEach { ms ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Checkbox) { onToggleMilestone(ms.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (ms.isCompleted) CairnIcons.CheckCircle2 else CairnIcons.Target,
                            contentDescription = if (ms.isCompleted) "Completed milestone ${ms.title}" else "Complete milestone ${ms.title}",
                            tint = if (ms.isCompleted) style.ok else style.text3,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = ms.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (ms.isCompleted) style.text3 else style.text,
                            textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMilestone,
                    onValueChange = { newMilestone = it },
                    label = { Text("Add milestone") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = style.ember,
                        unfocusedBorderColor = style.lineStrong
                    )
                )
                CairnSecondaryButton(
                    onClick = {
                        if (onAddMilestone(newMilestone)) {
                            newMilestone = ""
                        }
                    }
                ) {
                    Text("Add")
                }
            }
            if (summary.linkedTasks.isNotEmpty()) {
                HorizontalDivider(color = style.line)
                Text("Linked Tasks", style = MaterialTheme.typography.labelSmall, color = style.text3)
                summary.linkedTasks.forEach { task ->
                    CompactTaskRow(
                        task = task,
                        onToggle = { onToggleLinkedTask(task.id) },
                        onSchedule = null
                    )
                }
            }
            HorizontalDivider(color = style.line)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("active", "paused", "completed", "archived").forEach { st ->
                    CairnSelectChip(
                        label = st.replaceFirstChar { it.uppercase() },
                        selected = goal.status.lowercase() == st,
                        onClick = { onUpdateStatus(st) }
                    )
                }
                IconButton(onClick = onDeleteGoal, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = CairnIcons.Trash2,
                        contentDescription = "Delete goal ${goal.title}",
                        tint = style.danger
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InitiativeCard(
    initiative: PlanInitiativeSummary,
    roadmapGoal: RoadmapGoal?,
    roadmapSteps: List<RoadmapStep>,
    onToggleRoadmapStep: (String) -> Unit,
    onUpdateRoadmapStatus: (String, String) -> Unit,
    onOpenRoadmap: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var expanded by rememberSaveable(initiative.id) { mutableStateOf(false) }

    CairnCard(
        borderColor = if (initiative.needsAttention) style.warn.copy(alpha = 0.45f) else style.line
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CairnTagBadge(text = initiative.kind.label)
                    CairnTagBadge(
                        text = initiative.status.replaceFirstChar { it.uppercase() },
                        isEmber = initiative.needsAttention
                    )
                }
                Text(
                    text = initiative.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            Text(
                text = "${initiative.progressPercent}%",
                style = MaterialTheme.typography.titleSmall,
                color = style.text2
            )
        }
        Text(
            text = initiative.objective,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        CairnProgressTrack(
            progress = initiative.progressPercent / 100f,
            categoryKey = if (initiative.needsAttention) "work" else "systems",
            contentDescriptionText = "${initiative.title} progress ${initiative.progressPercent} percent"
        )
        initiative.attentionReason?.let { reason ->
            Text(
                text = "Attention: $reason",
                style = MaterialTheme.typography.labelSmall,
                color = style.warn
            )
        }
        initiative.nextStepTitle?.let { next ->
            Text(
                text = "Next: $next",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        }
        if (expanded && roadmapGoal != null) {
            HorizontalDivider(color = style.line)
            if (roadmapSteps.isEmpty()) {
                Text("No roadmap steps yet.", style = MaterialTheme.typography.bodySmall, color = style.text3)
            } else {
                roadmapSteps.forEach { step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Checkbox) { onToggleRoadmapStep(step.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (step.isCompleted) CairnIcons.CheckCircle2 else CairnIcons.Layers,
                            contentDescription = if (step.isCompleted) "Completed ${step.title}" else "Complete ${step.title}",
                            tint = if (step.isCompleted) style.ok else style.text3,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (step.isCompleted) style.text3 else style.text,
                            textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("planned", "active", "paused", "completed").forEach { st ->
                    CairnSelectChip(
                        label = st.replaceFirstChar { it.uppercase() },
                        selected = roadmapGoal.status.lowercase() == st,
                        onClick = { onUpdateRoadmapStatus(roadmapGoal.id, st) }
                    )
                }
                CairnSecondaryButton(onClick = onOpenRoadmap) {
                    Text("Edit in Roadmap")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewTaskComposerCard(
    todayStr: String,
    goals: List<ConnectedGoal>,
    onCreateTask: (title: String, priority: String, scheduledDate: String?, durationMinutes: Int, goalId: String?) -> Boolean
) {
    val style = LocalSanctuaryStyle.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("medium") }
    var datePreset by rememberSaveable { mutableStateOf("today") }
    var durationText by rememberSaveable { mutableStateOf("30") }
    var goalId by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    CairnCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                Text(
                    text = "Add Task",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse add task form" else "Expand add task form",
                tint = style.text2
            )
        }
        if (expanded) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("Task title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = style.ember,
                    unfocusedBorderColor = style.lineStrong
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("critical", "high", "medium", "low").forEach { p ->
                    CairnSelectChip(
                        label = p.replaceFirstChar { it.uppercase() },
                        selected = priority == p,
                        onClick = { priority = p }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(label = "Today", selected = datePreset == "today", onClick = { datePreset = "today" })
                CairnSelectChip(label = "Tomorrow", selected = datePreset == "tomorrow", onClick = { datePreset = "tomorrow" })
                CairnSelectChip(label = "Unscheduled", selected = datePreset == "unscheduled", onClick = { datePreset = "unscheduled" })
            }
            OutlinedTextField(
                value = durationText,
                onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                label = { Text("Estimated minutes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = style.ember,
                    unfocusedBorderColor = style.lineStrong
                )
            )
            if (goals.isNotEmpty()) {
                Text("Link to goal (optional)", style = MaterialTheme.typography.labelSmall, color = style.text3)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(label = "None", selected = goalId.isBlank(), onClick = { goalId = "" })
                    goals.take(4).forEach { g ->
                        CairnSelectChip(
                            label = g.title.take(18),
                            selected = goalId == g.id,
                            onClick = { goalId = g.id }
                        )
                    }
                }
            }
            errorMsg?.let { Text(text = it, style = MaterialTheme.typography.labelSmall, color = style.danger) }
            CairnPrimaryButton(
                onClick = {
                    val date = when (datePreset) {
                        "today" -> todayStr
                        "tomorrow" -> DateTimeUtils.addDays(todayStr, 1)
                        else -> null
                    }
                    val mins = durationText.toIntOrNull()?.coerceIn(5, 480) ?: 30
                    val ok = onCreateTask(title, priority, date, mins, goalId.takeIf { it.isNotBlank() })
                    if (ok) {
                        title = ""
                        priority = "medium"
                        datePreset = "today"
                        durationText = "30"
                        goalId = ""
                        expanded = false
                    } else {
                        errorMsg = "Enter a task title."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Task")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditablePlanTaskCard(
    task: ConnectedTask,
    todayStr: String,
    goalTitle: String?,
    goals: List<ConnectedGoal>,
    onToggleComplete: () -> Unit,
    onSaveEdit: (title: String, priority: String, date: String?, durationMinutes: Int, notes: String?, goalId: String?) -> Boolean,
    onReschedule: (String?) -> Unit,
    onScheduleBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val done = PlanWorkspaceEngine.isTaskCompleted(task)
    var editing by rememberSaveable(task.id) { mutableStateOf(false) }
    var editTitle by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var editPriority by rememberSaveable(task.id) { mutableStateOf(task.priority) }
    var editDuration by rememberSaveable(task.id) { mutableStateOf(task.estimatedDurationMinutes.toString()) }
    var editNotes by rememberSaveable(task.id) { mutableStateOf(task.notes.orEmpty()) }
    var editGoalId by rememberSaveable(task.id) { mutableStateOf(task.goalId.orEmpty()) }

    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onToggleComplete, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (done) CairnIcons.CheckCircle2 else CairnIcons.Target,
                    contentDescription = if (done) "Reopen ${task.title}" else "Complete ${task.title}",
                    tint = if (done) style.ok else style.text3
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (done) style.text3 else style.text,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CairnTagBadge(
                        text = task.priority.replaceFirstChar { it.uppercase() },
                        isEmber = PlanWorkspaceEngine.isHighPriority(task.priority) && !done
                    )
                    CairnTagBadge(text = task.scheduledDate ?: "Unscheduled")
                    if (!goalTitle.isNullOrBlank()) {
                        CairnTagBadge(text = goalTitle.take(20))
                    }
                    if (!task.timeBlockId.isNullOrBlank()) {
                        CairnTagBadge(text = "Scheduled Block")
                    }
                }
            }
            IconButton(onClick = { editing = !editing }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = CairnIcons.Edit3,
                    contentDescription = "Edit ${task.title}",
                    tint = style.text2,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (editing) {
            HorizontalDivider(color = style.line)
            OutlinedTextField(
                value = editTitle,
                onValueChange = { editTitle = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = editNotes,
                onValueChange = { editNotes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = editDuration,
                onValueChange = { editDuration = it.filter(Char::isDigit).take(3) },
                label = { Text("Minutes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("critical", "high", "medium", "low").forEach { p ->
                    CairnSelectChip(
                        label = p.replaceFirstChar { it.uppercase() },
                        selected = editPriority.lowercase() == p,
                        onClick = { editPriority = p }
                    )
                }
            }
            if (goals.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(label = "No goal", selected = editGoalId.isBlank(), onClick = { editGoalId = "" })
                    goals.take(4).forEach { g ->
                        CairnSelectChip(
                            label = g.title.take(18),
                            selected = editGoalId == g.id,
                            onClick = { editGoalId = g.id }
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSecondaryButton(onClick = { onReschedule(todayStr) }) { Text("Today") }
                CairnSecondaryButton(onClick = { onReschedule(DateTimeUtils.addDays(todayStr, 1)) }) { Text("Tomorrow") }
                CairnSecondaryButton(onClick = { onReschedule(null) }) { Text("Unschedule") }
                CairnSecondaryButton(onClick = onScheduleBlock) { Text("Block Time") }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CairnPrimaryButton(
                    onClick = {
                        val mins = editDuration.toIntOrNull()?.coerceIn(5, 480) ?: task.estimatedDurationMinutes
                        if (onSaveEdit(editTitle, editPriority, task.scheduledDate, mins, editNotes, editGoalId.takeIf { it.isNotBlank() })) {
                            editing = false
                        }
                    }
                ) {
                    Text("Save Changes")
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(CairnIcons.Trash2, contentDescription = "Delete ${task.title}", tint = style.danger)
                }
            }
        }
    }
}

@Composable
private fun HabitPlanRow(
    habit: PlanHabitStatus,
    onToggle: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Checkbox, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (habit.doneToday) CairnIcons.CheckCircle2 else CairnIcons.Sprout,
                contentDescription = if (habit.doneToday) "Completed habit ${habit.node.n}" else "Complete habit ${habit.node.n}",
                tint = if (habit.doneToday) style.ok else style.text2
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.node.n,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (habit.doneToday) style.text3 else style.text,
                    textDecoration = if (habit.doneToday) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "Habit · ${habit.scheduleLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
            CairnTagBadge(text = if (habit.doneToday) "Done" else "Pending")
        }
    }
}

@Composable
private fun RoutinePlanRow(
    routine: PlanRoutineStatus,
    onComplete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = routine.routine.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                Text(
                    text = "${routine.timeLabel} · ${routine.routine.steps.size} step(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
            if (routine.doneToday) {
                CairnTagBadge(text = "Done Today")
            } else {
                CairnSecondaryButton(onClick = onComplete) {
                    Text("Complete")
                }
            }
        }
    }
}

@Composable
private fun SystemSummaryRow(
    status: PlanSystemReviewStatus,
    onOpenSystems: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val sys = status.system
    CairnCard(
        borderColor = if (status.isDueForReview) style.warn.copy(alpha = 0.45f) else style.line
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = sys.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                Text(
                    text = buildString {
                        append("Min: ${sys.minimum.title}")
                        if (status.isDueForReview) {
                            append(" · Review due ${sys.nextReviewDate}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status.isDueForReview) style.warn else style.text3
                )
            }
            CairnSecondaryButton(onClick = onOpenSystems) {
                Text("Open")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarBlockRow(
    entry: TimelineAgendaEntry,
    onStart: () -> Unit,
    onFocus: () -> Unit,
    onToggleComplete: () -> Unit,
    onRecover: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val tone = when (entry.derived.canonicalState) {
        CanonicalBlockState.ACTIVE -> CairnStatusTone.ACTIVE
        CanonicalBlockState.COMPLETED -> CairnStatusTone.COMPLETED
        CanonicalBlockState.MISSED -> CairnStatusTone.WARN
        CanonicalBlockState.SKIPPED -> CairnStatusTone.NEUTRAL
        else -> CairnStatusTone.PLANNED
    }
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.block.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                Text(
                    text = "${entry.derived.timeRangeLabel} · ${entry.derived.durationMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
            CairnStatusDot(label = entry.derived.stateLabel, tone = tone)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (entry.derived.canonicalState) {
                CanonicalBlockState.ACTIVE -> {
                    CairnPrimaryButton(onClick = onFocus) { Text("Focus") }
                    CairnSecondaryButton(onClick = onToggleComplete) { Text("Complete") }
                }
                CanonicalBlockState.MISSED -> {
                    CairnPrimaryButton(onClick = onRecover) { Text("Recover 15m") }
                    CairnSecondaryButton(onClick = onToggleComplete) { Text("Mark Done") }
                }
                CanonicalBlockState.COMPLETED -> {
                    CairnSecondaryButton(onClick = onToggleComplete) { Text("Reopen") }
                }
                else -> {
                    CairnPrimaryButton(onClick = onStart) { Text("Start") }
                    CairnSecondaryButton(onClick = onToggleComplete) { Text("Complete") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewComposerCard(
    onSubmit: (periodType: String, wins: String, friction: String, vitality: Int, commitments: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var periodType by rememberSaveable { mutableStateOf("weekly") }
    var wins by rememberSaveable { mutableStateOf("") }
    var friction by rememberSaveable { mutableStateOf("") }
    var commitments by rememberSaveable { mutableStateOf("") }
    var vitality by rememberSaveable { mutableStateOf(3) }

    CairnCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Log Weekly / Monthly Review",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse review form" else "Expand review form",
                tint = style.text2
            )
        }
        if (expanded) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("weekly", "monthly").forEach { p ->
                    CairnSelectChip(
                        label = p.replaceFirstChar { it.uppercase() },
                        selected = periodType == p,
                        onClick = { periodType = p }
                    )
                }
            }
            OutlinedTextField(
                value = wins,
                onValueChange = { wins = it },
                label = { Text("Wins & what worked") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = friction,
                onValueChange = { friction = it },
                label = { Text("Friction & blockers") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = commitments,
                onValueChange = { commitments = it },
                label = { Text("Next-period commitments") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Energy / vitality (1–5): $vitality", style = MaterialTheme.typography.labelSmall, color = style.text2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { score ->
                    CairnSelectChip(
                        label = "$score",
                        selected = vitality == score,
                        onClick = { vitality = score }
                    )
                }
            }
            CairnPrimaryButton(
                onClick = {
                    onSubmit(periodType, wins.trim(), friction.trim(), vitality, commitments.trim())
                    wins = ""
                    friction = ""
                    commitments = ""
                    expanded = false
                },
                enabled = wins.isNotBlank() || friction.isNotBlank() || commitments.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Review")
            }
        }
    }
}

@Composable
private fun SavedReviewCard(entry: WeeklyReviewEntry) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CairnTagBadge(text = (entry.periodType ?: "weekly").replaceFirstChar { it.uppercase() })
            Text(
                text = "${entry.weekStartDate} – ${entry.weekEndDate}",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        }
        if (entry.winsText.isNotBlank()) {
            Text(text = "Wins: ${entry.winsText}", style = MaterialTheme.typography.bodySmall, color = style.text)
        }
        if (entry.frictionNotes.isNotBlank()) {
            Text(text = "Friction: ${entry.frictionNotes}", style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
        entry.nextPeriodCommitments?.takeIf { it.isNotBlank() }?.let { next ->
            Text(text = "Next: $next", style = MaterialTheme.typography.bodySmall, color = style.emberText)
        }
    }
}
