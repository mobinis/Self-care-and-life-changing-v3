package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.PlanSection
import com.selfcarehero.nativeapp.domain.PlanTaskBucket
import com.selfcarehero.nativeapp.domain.PlanWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Primary Plan command-center route (`plan`), distinct from Time Blocking (`timeblocking`).
 * Coordinates goals, derived projects/initiatives, tasks, habits/routines, calendar snapshot, and reviews
 * without introducing duplicate stores.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanHubScreen(
    viewModel: SanctuaryViewModel,
    onOpenTimeBlocking: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()

    var todayStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var nowMinutes by remember { mutableStateOf(DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())) }
    var activeSectionId by rememberSaveable { mutableStateOf(PlanSection.OVERVIEW.id) }
    var goalsSubTab by rememberSaveable { mutableStateOf("goals") }
    var tasksSubTab by rememberSaveable { mutableStateOf("tasks") }
    var selectedTaskBucketId by rememberSaveable { mutableStateOf(PlanTaskBucket.TODAY.id) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
        nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    }

    val activeSection = PlanSection.entries.firstOrNull { it.id == activeSectionId } ?: PlanSection.OVERVIEW
    val selectedTaskBucket = PlanTaskBucket.entries.firstOrNull { it.id == selectedTaskBucketId } ?: PlanTaskBucket.TODAY

    val snapshot = remember(appState, todayStr, nowMinutes) {
        PlanWorkspaceEngine.buildSnapshot(
            state = appState,
            todayStr = todayStr,
            nowMinutes = nowMinutes
        )
    }

    if (isStateLoading && appState.connectedTasks.isNullOrEmpty() && appState.connectedGoals.isNullOrEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = style.ember)
            Text(
                text = "Loading your plan…",
                style = MaterialTheme.typography.bodyMedium,
                color = style.text2,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "plan_load_error") {
                CairnCard(borderColor = style.danger.copy(alpha = 0.55f)) {
                    Text(
                        text = "State load warning",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.danger
                    )
                    Text(
                        text = stateLoadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        item(key = "plan_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Plan Workspace",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = todayStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlanSection.entries.forEach { section ->
                        CairnSelectChip(
                            label = section.label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            PlanSection.OVERVIEW -> planOverviewSection(
                snapshot = snapshot,
                viewModel = viewModel,
                onSelectSection = { activeSectionId = it.id },
                onSelectTaskBucket = {
                    selectedTaskBucketId = it.id
                    tasksSubTab = "tasks"
                },
                onOpenGoalsSubTab = { goalsSubTab = it },
                onOpenTimeBlocking = onOpenTimeBlocking,
                onNavigateGrowth = onNavigateGrowth
            )
            PlanSection.GOALS_PROJECTS -> planGoalsAndProjectsSection(
                snapshot = snapshot,
                viewModel = viewModel,
                subTab = goalsSubTab,
                onSelectSubTab = { goalsSubTab = it },
                onNavigateGrowth = onNavigateGrowth
            )
            PlanSection.TASKS_ROUTINES -> planTasksAndRoutinesSection(
                snapshot = snapshot,
                viewModel = viewModel,
                subTab = tasksSubTab,
                onSelectSubTab = { tasksSubTab = it },
                selectedBucket = selectedTaskBucket,
                onSelectBucket = { selectedTaskBucketId = it.id },
                onNavigateGrowth = onNavigateGrowth,
                onOpenCalendar = { activeSectionId = PlanSection.CALENDAR.id }
            )
            PlanSection.CALENDAR -> planCalendarSection(
                snapshot = snapshot,
                viewModel = viewModel,
                onOpenTimeBlocking = onOpenTimeBlocking
            )
            PlanSection.REVIEWS -> planReviewsSection(
                snapshot = snapshot,
                viewModel = viewModel,
                onNavigateGrowth = onNavigateGrowth,
                onSelectTaskBucket = {
                    selectedTaskBucketId = it.id
                    tasksSubTab = "tasks"
                },
                onSelectSection = { activeSectionId = it.id }
            )
        }
    }
}
