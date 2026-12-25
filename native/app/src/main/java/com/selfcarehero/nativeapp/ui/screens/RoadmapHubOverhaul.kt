package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.RoadmapTag
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.resolveTagChipColors
import java.time.YearMonth
import kotlin.math.roundToInt
import androidx.compose.foundation.selection.toggleable

private val PRESET_TAG_HEX_COLORS = listOf(
    "#E4572E" to "Ember",
    "#2563EB" to "Cobalt",
    "#16A34A" to "Forest",
    "#9333EA" to "Plum",
    "#D97706" to "Amber",
    "#DB2777" to "Rose",
    "#0D9488" to "Teal",
    "#475569" to "Slate"
)

private data class RoadmapNoteTarget(
    val isStep: Boolean,
    val id: String,
    val title: String,
    val notes: String,
    val goalId: String
)

private data class RoadmapScheduleTarget(
    val title: String,
    val category: String,
    val defaultDate: String,
    val defaultTime: String,
    val defaultDuration: Int,
    val linkedEntityType: String,
    val linkedEntityId: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoadmapHubOverhaulSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    var viewMode by rememberSaveable { mutableStateOf("list") } // list | calendar
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("all") }
    var selectedTagFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedGoalIds by remember {
        mutableStateOf(appState.roadmapGoals.firstOrNull()?.id?.let { setOf(it) } ?: emptySet())
    }

    var editingGoal by remember { mutableStateOf<Pair<Boolean, RoadmapGoal?>?>(null) } // Pair(isNew, initial)
    var addingStepTarget by remember { mutableStateOf<Triple<String, String?, RoadmapStep?>?>(null) } // goalId, parentId, editStep
    var showTagsDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var noteTarget by remember { mutableStateOf<RoadmapNoteTarget?>(null) }
    var scheduleTarget by remember { mutableStateOf<RoadmapScheduleTarget?>(null) }
    var confirmDeleteGoalId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteStepId by remember { mutableStateOf<String?>(null) }

    val tagsById = remember(appState.roadmapTags) { appState.roadmapTags.associateBy { it.id } }
    val skillsById = remember(appState.nodes) { appState.nodes.associateBy { it.id } }

    val filteredGoals = remember(appState.roadmapGoals, appState.roadmapSteps, searchQuery, statusFilter, selectedTagFilter) {
        val q = searchQuery.trim().lowercase()
        appState.roadmapGoals.filter { goal ->
            val matchesStatus = statusFilter == "all" || goal.status.equals(statusFilter, ignoreCase = true)
            val steps = appState.roadmapSteps.filter { it.goalId == goal.id }
            val matchesTag = selectedTagFilter == null ||
                selectedTagFilter in goal.tagIds ||
                steps.any { selectedTagFilter in it.tagIds }
            val matchesQuery = q.isEmpty() ||
                goal.title.lowercase().contains(q) ||
                goal.description.lowercase().contains(q) ||
                steps.any { it.title.lowercase().contains(q) || (it.description ?: "").lowercase().contains(q) }
            matchesStatus && matchesTag && matchesQuery
        }
    }

    val totalGoals = appState.roadmapGoals.size
    val activeGoalsCount = appState.roadmapGoals.count { it.status == "in_progress" }
    val completedStepsCount = appState.roadmapSteps.count { it.isCompleted }
    val totalStepsCount = appState.roadmapSteps.size

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Header + Overview Card
        val learnPal = style.categoryPalette("learning")
        CairnCard(borderColor = learnPal.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    CairnSectionTitle(
                        title = "Personal Learning Roadmap",
                        subtitle = "Break ambitious goals into clear steps & schedule real sessions",
                        categoryKey = "learning",
                        icon = CairnIcons.Compass
                    )
                }
                CairnPrimaryButton(
                    onClick = { editingGoal = true to null },
                    containerColor = learnPal.main,
                    contentColor = style.onEmber,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("+ New Goal", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Active Goals",
                    value = "$activeGoalsCount / $totalGoals",
                    categoryKey = "learning",
                    icon = CairnIcons.Target,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Steps Done",
                    value = "$completedStepsCount / $totalStepsCount",
                    categoryKey = "health",
                    icon = CairnIcons.CheckCircle2,
                    modifier = Modifier.weight(1f)
                )
            }

            CairnSegmentBar(
                items = listOf("list" to "Milestones", "calendar" to "Timeline"),
                selectedValue = viewMode,
                onSelect = { viewMode = it }
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CairnSecondaryButton(
                    onClick = { showTagsDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Tags (${appState.roadmapTags.size})", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = { showTemplatesDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Templates", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Filter Card
        CairnCard {
            CairnSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search goals, topics, prerequisites..."
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "all" to "All",
                    "in_progress" to "In Progress",
                    "planned" to "Planned",
                    "completed" to "Completed"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = statusFilter == id,
                        onClick = { statusFilter = id },
                        categoryKey = when (id) {
                            "in_progress" -> "learning"
                            "planned" -> "deep-work"
                            "completed" -> "health"
                            else -> "systems"
                        },
                        isEmberHighlight = true
                    )
                }
            }
            if (appState.roadmapTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CairnSelectChip(
                        label = "All Tags",
                        selected = selectedTagFilter == null,
                        onClick = { selectedTagFilter = null }
                    )
                    appState.roadmapTags.forEach { tag ->
                        val active = selectedTagFilter == tag.id
                        val (bg, fg) = resolveTagChipColors(tag.color, style.surfaceSunken, style.text2)
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = if (active) bg else style.surfaceSunken,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) bg else style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable(role = Role.Tab) {
                                    selectedTagFilter = if (active) null else tag.id
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "#${tag.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) fg else style.text2
                                )
                            }
                        }
                    }
                }
            }
        }

        if (viewMode == "calendar") {
            RoadmapTimelineCalendarCard(
                goals = filteredGoals,
                steps = appState.roadmapSteps,
                onScheduleStep = { step ->
                    scheduleTarget = RoadmapScheduleTarget(
                        title = step.title,
                        category = "study",
                        defaultDate = step.plannedDate ?: today,
                        defaultTime = step.sessionTime ?: "09:00",
                        defaultDuration = step.durationMinutes ?: 30,
                        linkedEntityType = "roadmap_step",
                        linkedEntityId = step.id
                    )
                },
                onToggleStep = { viewModel.toggleRoadmapStep(it) }
            )
        } else {
            if (filteredGoals.isEmpty()) {
                CairnEmptyState(
                    title = if (appState.roadmapGoals.isEmpty()) "No roadmap goals yet" else "No matching goals",
                    message = if (appState.roadmapGoals.isEmpty()) {
                        "Tap + New Goal or pick a Template to map out your learning arc."
                    } else {
                        "No roadmap goals match your current search or filters."
                    },
                    icon = CairnIcons.Compass,
                    categoryKey = "learning"
                )
            }

            filteredGoals.forEach { goal ->
                val allSteps = appState.roadmapSteps.filter { it.goalId == goal.id }.sortedBy { it.order }
                val rootSteps = allSteps.filter { it.parentId.isNullOrBlank() }
                val doneCount = allSteps.count { it.isCompleted }
                val pct = if (allSteps.isEmpty()) 0 else ((doneCount * 100f) / allSteps.size).roundToInt()
                val isExpanded = goal.id in expandedGoalIds
                val linkedSkill = goal.linkedSkillId?.let { skillsById[it] }

                CairnCard(
                    borderColor = if (goal.status == "completed") style.ok.copy(alpha = 0.45f) else style.line
                ) {
                    // Header row: chevron + title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable {
                                    expandedGoalIds = if (isExpanded) expandedGoalIds - goal.id else expandedGoalIds + goal.id
                                }
                                .semantics {
                                    contentDescription = if (isExpanded) "Collapse ${goal.title}" else "Expand ${goal.title}"
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isExpanded) CairnIcons.ChevronDown else CairnIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val goalStatusTone = when (goal.status) {
                                    "completed" -> CairnStatusTone.COMPLETED
                                    "in_progress" -> CairnStatusTone.ACTIVE
                                    "paused" -> CairnStatusTone.NEUTRAL
                                    else -> CairnStatusTone.PLANNED
                                }
                                val goalStatusLabel = when (goal.status) {
                                    "completed" -> "Completed"
                                    "in_progress" -> "In progress"
                                    "paused" -> "Paused"
                                    else -> "Planned"
                                }
                                CairnStatusDot(
                                    label = goalStatusLabel,
                                    tone = goalStatusTone
                                )
                                CairnTagBadge(
                                    text = goal.priority.uppercase(),
                                    tint = if (goal.priority == "high") style.danger else style.text2,
                                    background = if (goal.priority == "high") style.dangerSoft else style.surfaceSunken
                                )
                                if (linkedSkill != null) {
                                    CairnTagBadge(text = "Skill: ${linkedSkill.n}")
                                }
                            }
                            if (goal.description.isNotBlank()) {
                                Text(
                                    text = goal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }

                    // Dates & Session Time metadata row
                    val hasTiming = !goal.plannedStartDate.isNullOrBlank() ||
                        !goal.targetCompletionDate.isNullOrBlank() ||
                        !goal.sessionTime.isNullOrBlank()
                    if (hasTiming) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            goal.plannedStartDate?.takeIf { it.isNotBlank() }?.let { start ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(CairnIcons.Calendar, contentDescription = null, tint = style.ok, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Start: $start",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                            }
                            goal.targetCompletionDate?.takeIf { it.isNotBlank() }?.let { targetDate ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(CairnIcons.Target, contentDescription = null, tint = style.emberText, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Due: $targetDate",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                            }
                            goal.sessionTime?.takeIf { it.isNotBlank() }?.let { tm ->
                                val dur = goal.estimatedDurationMinutes ?: 30
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(CairnIcons.Clock, contentDescription = null, tint = style.text2, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "$tm (${dur}m)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                            }
                        }
                    }

                    // #Tags strip
                    if (goal.tagIds.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            goal.tagIds.forEach { tid ->
                                val tag = tagsById[tid] ?: return@forEach
                                val (bg, fg) = resolveTagChipColors(tag.color, style.surfaceSunken, style.text2)
                                CairnTagBadge(
                                    text = "#${tag.name}",
                                    background = bg,
                                    tint = fg,
                                    border = bg
                                )
                            }
                        }
                    }

                    // Action Row: Schedule, Notes, Edit, Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSecondaryButton(
                            onClick = {
                                scheduleTarget = RoadmapScheduleTarget(
                                    title = goal.title,
                                    category = "study",
                                    defaultDate = goal.plannedStartDate ?: today,
                                    defaultTime = goal.sessionTime ?: "09:00",
                                    defaultDuration = goal.estimatedDurationMinutes ?: 30,
                                    linkedEntityType = "roadmap_goal",
                                    linkedEntityId = goal.id
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Calendar, contentDescription = null, tint = style.emberText, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Schedule", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                noteTarget = RoadmapNoteTarget(
                                    isStep = false,
                                    id = goal.id,
                                    title = goal.title,
                                    notes = goal.notes,
                                    goalId = goal.id
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (goal.notes.isNotBlank()) "Notes*" else "Notes",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        IconButton(
                            onClick = { editingGoal = false to goal },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .background(style.surfaceSunken)
                                .border(1.dp, style.lineStrong, RoundedCornerShape(style.controlCorner))
                        ) {
                            Icon(CairnIcons.Edit3, contentDescription = "Edit ${goal.title}", tint = style.text, modifier = Modifier.size(16.dp))
                        }
                        if (confirmDeleteGoalId == goal.id) {
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.deleteRoadmapGoal(goal.id)
                                    confirmDeleteGoalId = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("Confirm", color = style.danger, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            IconButton(
                                onClick = { confirmDeleteGoalId = goal.id },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .background(style.surfaceSunken)
                                    .border(1.dp, style.lineStrong, RoundedCornerShape(style.controlCorner))
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = "Delete ${goal.title}", tint = style.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Prerequisites Progress Bar
                    CairnEditorialDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Prerequisites Progress",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.text2
                            )
                            Text(
                                text = "$doneCount/${allSteps.size} steps ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pct == 100 && allSteps.isNotEmpty()) style.ok else style.emberText
                            )
                        }
                        CairnProgressTrack(
                            progress = (pct / 100f).coerceIn(0f, 1f),
                            categoryKey = if (pct == 100 && allSteps.isNotEmpty()) "health" else "learning",
                            height = 7.dp,
                            indicatorColor = if (pct == 100 && allSteps.isNotEmpty()) style.ok else style.ember,
                            contentDescriptionText = "Goal prerequisites progress $pct percent"
                        )
                    }

                    // Expanded Prerequisite Milestones + Nested Sub-Steps
                    if (isExpanded) {
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Prerequisite milestones",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnSecondaryButton(
                                    onClick = { addingStepTarget = Triple(goal.id, null, null) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("+ Add Step", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                }
                            }

                            if (rootSteps.isEmpty()) {
                                Text(
                                    text = "No prerequisite steps yet. Tap + Add Step to sequence this goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            } else {
                                rootSteps.forEachIndexed { idx, step ->
                                    val subSteps = allSteps.filter { it.parentId == step.id }
                                    val isFirstOpen = !step.isCompleted && rootSteps.firstOrNull { !it.isCompleted }?.id == step.id
                                    RoadmapStepTimelineCard(
                                        stepNumber = idx + 1,
                                        step = step,
                                        isActiveUpNext = isFirstOpen,
                                        subSteps = subSteps,
                                        tagsById = tagsById,
                                        confirmDeleteStepId = confirmDeleteStepId,
                                        onToggleStep = { viewModel.toggleRoadmapStep(it) },
                                        onSendToToday = { viewModel.sendRoadmapStepToTodayAgenda(it) },
                                        onScheduleStep = { targetStep ->
                                            scheduleTarget = RoadmapScheduleTarget(
                                                title = targetStep.title,
                                                category = "study",
                                                defaultDate = targetStep.plannedDate ?: today,
                                                defaultTime = targetStep.sessionTime ?: goal.sessionTime ?: "09:00",
                                                defaultDuration = targetStep.durationMinutes ?: 30,
                                                linkedEntityType = "roadmap_step",
                                                linkedEntityId = targetStep.id
                                            )
                                        },
                                        onOpenNotes = { targetStep ->
                                            noteTarget = RoadmapNoteTarget(
                                                isStep = true,
                                                id = targetStep.id,
                                                title = targetStep.title,
                                                notes = targetStep.notes,
                                                goalId = goal.id
                                            )
                                        },
                                        onAddSubStep = { parentStep ->
                                            addingStepTarget = Triple(goal.id, parentStep.id, null)
                                        },
                                        onEditStep = { editStep ->
                                            addingStepTarget = Triple(goal.id, editStep.parentId, editStep)
                                        },
                                        onRequestDelete = { id -> confirmDeleteStepId = id },
                                        onConfirmDelete = { id ->
                                            viewModel.deleteRoadmapStep(id)
                                            confirmDeleteStepId = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    editingGoal?.let { (isNew, initial) ->
        RoadmapGoalEditorDialog(
            initial = initial,
            allTags = appState.roadmapTags,
            skills = appState.nodes.filter { it.p != "0" && it.isArchived != true },
            onDismiss = { editingGoal = null },
            onCreateTag = { tag -> viewModel.saveRoadmapTag(tag) },
            onSave = { goal ->
                viewModel.saveRoadmapGoal(goal)
                if (isNew) expandedGoalIds = expandedGoalIds + goal.id
                editingGoal = null
            }
        )
    }

    addingStepTarget?.let { (goalId, parentId, existingStep) ->
        RoadmapStepEditorDialog(
            goalId = goalId,
            parentId = parentId,
            initial = existingStep,
            allTags = appState.roadmapTags,
            onDismiss = { addingStepTarget = null },
            onSaveNew = { title, desc, date, time, dur, tagIds ->
                viewModel.addRoadmapStep(
                    goalId = goalId,
                    title = title,
                    plannedDate = date,
                    parentId = parentId,
                    description = desc,
                    sessionTime = time,
                    durationMinutes = dur,
                    tagIds = tagIds
                )
                addingStepTarget = null
            },
            onSaveEdit = { updated ->
                viewModel.saveRoadmapStep(updated)
                addingStepTarget = null
            }
        )
    }

    if (showTagsDialog) {
        RoadmapTagsManagerDialog(
            tags = appState.roadmapTags,
            onDismiss = { showTagsDialog = false },
            onSaveTag = { viewModel.saveRoadmapTag(it) },
            onDeleteTag = { viewModel.deleteRoadmapTag(it) }
        )
    }

    if (showTemplatesDialog) {
        RoadmapTemplatesPickerDialog(
            onDismiss = { showTemplatesDialog = false },
            onSelectTemplate = { key, title, desc, steps ->
                viewModel.applyRoadmapTemplate(
                    templateKey = key,
                    customTitle = title,
                    customDescription = desc,
                    customSteps = steps
                )
                showTemplatesDialog = false
            }
        )
    }

    noteTarget?.let { nt ->
        RoadmapTimestampNotesDialog(
            title = nt.title,
            existingNotes = nt.notes,
            onDismiss = { noteTarget = null },
            onAddTimestampedLine = { line ->
                if (nt.isStep) viewModel.appendRoadmapStepTimestampNote(nt.id, line)
                else viewModel.appendRoadmapGoalTimestampNote(nt.id, line)
                noteTarget = nt.copy(notes = CrossHubSynergyEngine.appendTimestampedNote(nt.notes, line))
            },
            onSendToJournal = {
                viewModel.openJournalWithLink(
                    JournalEntityLink("roadmap", nt.goalId, nt.title),
                    JournalEntryType.STUDY_NOTE.id
                )
                noteTarget = null
                onNavigate(SanctuaryRoute.REFLECT)
            }
        )
    }

    scheduleTarget?.let { st ->
        ScheduleEntityBlockDialog(
            title = st.title,
            defaultDate = st.defaultDate,
            defaultTime = st.defaultTime,
            defaultDurationMinutes = st.defaultDuration,
            onDismiss = { scheduleTarget = null },
            onConfirm = { date, time, dur, withReminder ->
                viewModel.scheduleEntityTimeBlockAndReminder(
                    title = st.title,
                    category = st.category,
                    dateStr = date,
                    startTime = time,
                    durationMinutes = dur,
                    linkedEntityType = st.linkedEntityType,
                    linkedEntityId = st.linkedEntityId,
                    createReminder = withReminder
                )
                scheduleTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapStepTimelineCard(
    stepNumber: Int,
    step: RoadmapStep,
    isActiveUpNext: Boolean,
    subSteps: List<RoadmapStep>,
    tagsById: Map<String, RoadmapTag>,
    confirmDeleteStepId: String?,
    onToggleStep: (String) -> Unit,
    onSendToToday: (String) -> Unit,
    onScheduleStep: (RoadmapStep) -> Unit,
    onOpenNotes: (RoadmapStep) -> Unit,
    onAddSubStep: (RoadmapStep) -> Unit,
    onEditStep: (RoadmapStep) -> Unit,
    onRequestDelete: (String) -> Unit,
    onConfirmDelete: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val statusBadge = when {
        step.isCompleted -> "COMPLETED"
        isActiveUpNext -> "IN PROGRESS"
        else -> "UPCOMING"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Timeline step node circle
        Surface(
            shape = CircleShape,
            color = if (step.isCompleted) style.ok else if (isActiveUpNext) style.emberSoft else style.surface,
            border = BorderStroke(
                1.5.dp,
                when {
                    step.isCompleted -> style.ok
                    isActiveUpNext -> style.ember
                    else -> style.lineStrong
                }
            ),
            tonalElevation = 0.dp,
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable { onToggleStep(step.id) }
                .semantics {
                    contentDescription = if (step.isCompleted) "Mark ${step.title} incomplete" else "Complete ${step.title}"
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (step.isCompleted) {
                    Icon(CairnIcons.Check, contentDescription = null, tint = style.onPrimary, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isActiveUpNext) style.emberText else style.text2
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(style.controlCorner),
            color = style.surface,
            border = BorderStroke(1.dp, if (isActiveUpNext) style.ember.copy(alpha = 0.45f) else style.line),
            tonalElevation = 0.dp,
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleStep(step.id) },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (step.isCompleted) style.text2 else style.text,
                        textDecoration = if (step.isCompleted) TextDecoration.LineThrough else null
                    )
                    if (!step.description.isNullOrBlank()) {
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CairnTagBadge(
                            text = statusBadge,
                            tint = when {
                                step.isCompleted -> style.ok
                                isActiveUpNext -> style.emberText
                                else -> style.text2
                            },
                            background = when {
                                step.isCompleted -> style.okSoft
                                isActiveUpNext -> style.emberSoft
                                else -> style.surfaceSunken
                            }
                        )
                        step.plannedDate?.takeIf { it.isNotBlank() }?.let { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        step.durationMinutes?.let { dur ->
                            Text(
                                text = "${dur}m",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text3,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        step.tagIds.forEach { tid ->
                            val tag = tagsById[tid] ?: return@forEach
                            val (bg, fg) = resolveTagChipColors(tag.color, style.surfaceSunken, style.text2)
                            CairnTagBadge(text = "#${tag.name}", background = bg, tint = fg, border = bg)
                        }
                    }
                }

                // 5-action row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { onSendToToday(step.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Target, contentDescription = "Send to Today Agenda", tint = style.ok, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onScheduleStep(step) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Calendar, contentDescription = "Schedule Time Block", tint = style.emberText, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onOpenNotes(step) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            CairnIcons.Clock,
                            contentDescription = "Step Notes",
                            tint = if (step.notes.isNotBlank()) style.emberText else style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { onAddSubStep(step) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = "Add Sub-Step", tint = style.text2, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onEditStep(step) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Edit3, contentDescription = "Edit Step", tint = style.text2, modifier = Modifier.size(16.dp))
                    }
                    if (confirmDeleteStepId == step.id) {
                        CairnSecondaryButton(
                            onClick = { onConfirmDelete(step.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) { Text("Confirm", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                    } else {
                        IconButton(
                            onClick = { onRequestDelete(step.id) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = "Delete Step", tint = style.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Nested Sub-Steps
                if (subSteps.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp)
                            .border(1.dp, style.line, RoundedCornerShape(style.smallCorner))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Sub-steps (${subSteps.count { it.isCompleted }}/${subSteps.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        subSteps.forEach { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = sub.isCompleted,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggleStep(sub.id) }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = sub.isCompleted,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = style.primary,
                                            checkmarkColor = style.onPrimary,
                                            uncheckedColor = style.text2
                                        )
                                    )
                                    Text(
                                        text = sub.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (sub.isCompleted) style.text2 else style.text,
                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null
                                    )
                                }
                                if (confirmDeleteStepId == sub.id) {
                                    CairnSecondaryButton(
                                        onClick = { onConfirmDelete(sub.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) { Text("Confirm", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                                } else {
                                    IconButton(
                                        onClick = { onRequestDelete(sub.id) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Remove Sub-Step", tint = style.text3, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapTimelineCalendarCard(
    goals: List<RoadmapGoal>,
    steps: List<RoadmapStep>,
    onScheduleStep: (RoadmapStep) -> Unit,
    onToggleStep: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val ym = remember { YearMonth.now() }
    var selectedCalendarDate by rememberSaveable { mutableStateOf<String?>(DateTimeUtils.todayStr()) }
    val scheduledDates = remember(goals, steps) {
        (goals.mapNotNull { it.targetCompletionDate } + goals.mapNotNull { it.plannedStartDate } + steps.mapNotNull { it.plannedDate }).toSet()
    }
    CairnCard {
        Text(
            "${ym.month.name} ${ym.year} Milestones",
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleSmall,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        val daysInMonth = ym.lengthOfMonth()
        val leadingBlanks = ym.atDay(1).dayOfWeek.value - 1
        val paddedCells: List<Int?> = List(leadingBlanks) { null } + (1..daysInMonth).toList()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            paddedCells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { d ->
                        if (d == null) {
                            Spacer(Modifier.weight(1f).height(48.dp))
                        } else {
                            val dStr = ym.atDay(d).toString()
                            val hasMilestone = dStr in scheduledDates
                            val isSelected = selectedCalendarDate == dStr
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { selectedCalendarDate = if (isSelected) null else dStr }
                                    .semantics {
                                        contentDescription = "$dStr${if (hasMilestone) ", milestone scheduled" else ""}"
                                    },
                                shape = RoundedCornerShape(style.smallCorner),
                                color = when {
                                    isSelected -> style.primary
                                    hasMilestone -> style.emberSoft
                                    else -> style.surfaceSunken
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> style.primary
                                        hasMilestone -> style.ember.copy(alpha = 0.5f)
                                        else -> style.line
                                    }
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (hasMilestone) "$d•" else "$d",
                                        fontSize = 11.sp,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = if (hasMilestone || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> style.onPrimary
                                            hasMilestone -> style.emberText
                                            else -> style.text2
                                        }
                                    )
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(48.dp)) }
                }
            }
        }
        selectedCalendarDate?.let { pickedDate ->
            val dayGoals = goals.filter { it.targetCompletionDate == pickedDate || it.plannedStartDate == pickedDate }
            val daySteps = steps.filter { it.plannedDate == pickedDate }
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.35f)) {
                Text(
                    text = "Scheduled for $pickedDate",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                if (dayGoals.isEmpty() && daySteps.isEmpty()) {
                    Text("No roadmap targets or steps on this date.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    dayGoals.forEach { g ->
                        Text("Goal: ${g.title} (${g.status.replace('_', ' ')})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                    }
                    daySteps.forEach { st ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).toggleable(value = st.isCompleted, role = Role.Checkbox, onValueChange = { onToggleStep(st.id) }),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = st.isCompleted, onCheckedChange = null)
                                Text(
                                    st.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text,
                                    textDecoration = if (st.isCompleted) TextDecoration.LineThrough else null
                                )
                            }
                            CairnSecondaryButton(
                                onClick = { onScheduleStep(st) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("Block", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapGoalEditorDialog(
    initial: RoadmapGoal?,
    allTags: List<RoadmapTag>,
    skills: List<com.selfcarehero.nativeapp.domain.NodeItem>,
    onDismiss: () -> Unit,
    onCreateTag: (RoadmapTag) -> Unit,
    onSave: (RoadmapGoal) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var startDate by remember { mutableStateOf(initial?.plannedStartDate ?: today) }
    var deadline by remember { mutableStateOf(initial?.targetCompletionDate ?: "") }
    var sessionTime by remember { mutableStateOf(initial?.sessionTime ?: "09:00") }
    var durStr by remember { mutableStateOf((initial?.estimatedDurationMinutes ?: 30).toString()) }
    var priority by remember { mutableStateOf(initial?.priority ?: "high") }
    var status by remember { mutableStateOf(initial?.status ?: "planned") }
    var selectedTagIds by remember { mutableStateOf(initial?.tagIds?.toSet() ?: emptySet()) }
    var linkedSkillId by remember { mutableStateOf(initial?.linkedSkillId) }
    var domainId by remember { mutableStateOf(initial?.domainId) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled == true) }
    var newTagName by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .imePadding()
            ) {
                Text(
                    text = if (initial == null) "New Roadmap Goal" else "Edit Roadmap Goal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier
                        .padding(top = 18.dp, start = 18.dp, end = 18.dp, bottom = 8.dp)
                        .semantics { heading() }
                )
                HorizontalDivider(color = style.line)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = null
                    },
                    label = { Text("Goal Title *") },
                    isError = titleError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Outcome") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sessionTime, onValueChange = { sessionTime = it }, label = { Text("Session HH:MM") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durStr, onValueChange = { durStr = it.filter(Char::isDigit) }, label = { Text("Duration (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Text(
                    "Priority & status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "medium", "high").forEach { p ->
                        CairnSelectChip(label = p.uppercase(), selected = priority == p, onClick = { priority = p }, isEmberHighlight = true)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("planned", "in_progress", "paused", "completed").forEach { st ->
                        CairnSelectChip(label = st.replace('_', ' '), selected = status == st, onClick = { status = st }, isEmberHighlight = true)
                    }
                }

                Text(
                    "Topic tags",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allTags.forEach { tag ->
                        val active = tag.id in selectedTagIds
                        CairnSelectChip(
                            label = "#${tag.name}",
                            selected = active,
                            onClick = {
                                selectedTagIds = if (active) selectedTagIds - tag.id else selectedTagIds + tag.id
                            },
                            isEmberHighlight = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newTagName, onValueChange = { newTagName = it }, label = { Text("Quick new tag") }, singleLine = true, modifier = Modifier.weight(1f))
                    CairnSecondaryButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                val tag = RoadmapTag(
                                    id = DateTimeUtils.nextUniqueId("rtag"),
                                    name = newTagName.trim(),
                                    color = PRESET_TAG_HEX_COLORS[allTags.size % PRESET_TAG_HEX_COLORS.size].first
                                )
                                onCreateTag(tag)
                                selectedTagIds = selectedTagIds + tag.id
                                newTagName = ""
                            }
                        }
                    ) { Text("+ Tag") }
                }

                if (skills.isNotEmpty()) {
                    Text(
                        "Link to skill node",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "None", selected = linkedSkillId == null, onClick = { linkedSkillId = null })
                        skills.take(6).forEach { sk ->
                            CairnSelectChip(label = sk.n, selected = linkedSkillId == sk.id, onClick = { linkedSkillId = sk.id }, isEmberHighlight = true)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Session Reminder", style = MaterialTheme.typography.bodyMedium, color = style.text)
                        Text("Syncs an alert to Reminders Hub at $sessionTime", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSwitch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it }, contentDescriptionLabel = "Toggle roadmap reminder")
                }

                }

                HorizontalDivider(color = style.line)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Enter a goal title."
                            } else {
                                val now = System.currentTimeMillis()
                                val next = (initial ?: RoadmapGoal(id = DateTimeUtils.nextUniqueId("rg", now), createdAt = now)).copy(
                                    title = title.trim(),
                                    description = desc.trim(),
                                    plannedStartDate = startDate.trim().takeIf { it.isNotEmpty() },
                                    targetCompletionDate = deadline.trim().takeIf { it.isNotEmpty() },
                                    sessionTime = sessionTime.trim().takeIf { it.isNotEmpty() },
                                    estimatedDurationMinutes = durStr.toIntOrNull()?.coerceIn(5, 360),
                                    priority = priority,
                                    status = status,
                                    tagIds = selectedTagIds.toList(),
                                    linkedSkillId = linkedSkillId,
                                    domainId = domainId,
                                    reminderEnabled = reminderEnabled,
                                    updatedAt = now
                                )
                                onSave(next)
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (initial == null) "Create" else "Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapStepEditorDialog(
    goalId: String,
    parentId: String?,
    initial: RoadmapStep?,
    allTags: List<RoadmapTag>,
    onDismiss: () -> Unit,
    onSaveNew: (title: String, desc: String?, date: String?, time: String?, duration: Int?, tagIds: List<String>) -> Unit,
    onSaveEdit: (RoadmapStep) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var date by remember { mutableStateOf(initial?.plannedDate ?: DateTimeUtils.todayStr()) }
    var time by remember { mutableStateOf(initial?.sessionTime ?: "") }
    var durStr by remember { mutableStateOf((initial?.durationMinutes ?: 30).toString()) }
    var tagIds by remember { mutableStateOf(initial?.tagIds?.toSet() ?: emptySet()) }
    var stepError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .imePadding()
            ) {
                Text(
                    text = when {
                        initial != null -> "Edit Prerequisite Step"
                        parentId != null -> "Add Sub-Step"
                        else -> "Add Prerequisite Step"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier
                        .padding(top = 18.dp, start = 18.dp, end = 18.dp, bottom = 8.dp)
                        .semantics { heading() }
                )
                HorizontalDivider(color = style.line)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (stepError != null) stepError = null
                    },
                    label = { Text("Step Title *") },
                    isError = stepError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                stepError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details / Acceptance criteria") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time HH:MM") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = durStr, onValueChange = { durStr = it.filter(Char::isDigit) }, label = { Text("Est. Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (allTags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allTags.forEach { tag ->
                            CairnSelectChip(
                                label = "#${tag.name}",
                                selected = tag.id in tagIds,
                                onClick = { tagIds = if (tag.id in tagIds) tagIds - tag.id else tagIds + tag.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }
                }

                HorizontalDivider(color = style.line)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.isBlank()) {
                                stepError = "Enter a step title."
                            } else if (initial != null) {
                                onSaveEdit(
                                    initial.copy(
                                        title = title.trim(),
                                        description = desc.trim().takeIf { it.isNotBlank() },
                                        plannedDate = date.trim().takeIf { it.isNotBlank() },
                                        sessionTime = time.trim().takeIf { it.isNotBlank() },
                                        durationMinutes = durStr.toIntOrNull(),
                                        tagIds = tagIds.toList()
                                    )
                                )
                            } else {
                                onSaveNew(
                                    title.trim(),
                                    desc.trim().takeIf { it.isNotBlank() },
                                    date.trim().takeIf { it.isNotBlank() },
                                    time.trim().takeIf { it.isNotBlank() },
                                    durStr.toIntOrNull(),
                                    tagIds.toList()
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (initial == null) "Add" else "Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapTagsManagerDialog(
    tags: List<RoadmapTag>,
    onDismiss: () -> Unit,
    onSaveTag: (RoadmapTag) -> Unit,
    onDeleteTag: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf(PRESET_TAG_HEX_COLORS.first().first) }
    var nameError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Roadmap Topic Tags",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("Tag Name (e.g. Communication)") },
                    isError = nameError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                nameError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRESET_TAG_HEX_COLORS.forEach { (cHex, label) ->
                        val (bg, fg) = resolveTagChipColors(cHex, style.surfaceSunken, style.text2)
                        val active = hex == cHex
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = bg,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) style.primary else bg),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable { hex = cHex }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(label, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                CairnPrimaryButton(
                    onClick = {
                        if (name.isBlank()) {
                            nameError = "Enter a tag name."
                        } else {
                            onSaveTag(RoadmapTag(id = DateTimeUtils.nextUniqueId("rtag"), name = name.trim(), color = hex))
                            name = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Create Tag") }

                HorizontalDivider(color = style.line)
                if (tags.isEmpty()) {
                    Text("No custom tags created yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    tags.forEach { tag ->
                        val (bg, fg) = resolveTagChipColors(tag.color, style.surfaceSunken, style.text2)
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnTagBadge(text = "#${tag.name}", background = bg, tint = fg, border = bg)
                            IconButton(
                                onClick = { onDeleteTag(tag.id) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = "Delete ${tag.name}", tint = style.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

private data class RoadmapTemplatePresetMeta(
    val key: String,
    val realmLabel: String,
    val categoryKey: String,
    val title: String,
    val description: String,
    val defaultSteps: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapTemplatesPickerDialog(
    onDismiss: () -> Unit,
    onSelectTemplate: (key: String, customTitle: String, customDescription: String, customSteps: List<String>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val presets = remember {
        listOf(
            RoadmapTemplatePresetMeta(
                key = "career_deep_work",
                realmLabel = "Career & Focus",
                categoryKey = "deep-work",
                title = "Career Portfolio & Deep Craft Sprint",
                description = "Ship one flagship artifact with protected morning deep-work blocks and mentor feedback.",
                defaultSteps = listOf(
                    "Define flagship deliverable scope & Done criteria",
                    "Protect 12 deep work sessions before noon",
                    "Review draft with a trusted mentor & publish"
                )
            ),
            RoadmapTemplatePresetMeta(
                key = "relationships_circle",
                realmLabel = "Relationships",
                categoryKey = "relationships",
                title = "Meaningful Connection & Inner Circle",
                description = "Nurture close friendships and family through unrushed check-ins and shared presence.",
                defaultSteps = listOf(
                    "List 3 people I want to stay warmly connected with",
                    "Send thoughtful voice notes or schedule 2 walks",
                    "Reflect on energy gained in private journal"
                )
            ),
            RoadmapTemplatePresetMeta(
                key = "financial_clarity",
                realmLabel = "Finance",
                categoryKey = "systems",
                title = "Financial Calm & Monthly Runway",
                description = "Simplify fixed expenses, automate savings buckets, and keep a calm weekly 10-minute check-in.",
                defaultSteps = listOf(
                    "Audit recurring subscriptions & trim 1 unused item",
                    "Set automatic payday transfer to emergency runway",
                    "Complete 4 Sunday 10-minute cashflow check-ins"
                )
            ),
            RoadmapTemplatePresetMeta(
                key = "calisthenics_foundation",
                realmLabel = "Health & Movement",
                categoryKey = "health",
                title = "Calisthenics Strength Foundation",
                description = "Build balanced push/pull/core capacity 3x/week with clean form cues.",
                defaultSteps = listOf(
                    "Benchmark baseline push-ups, rows, and plank",
                    "Complete 6 balanced push/pull sessions (RPE 7–8)",
                    "Re-test personal records & progress difficulty"
                )
            ),
            RoadmapTemplatePresetMeta(
                key = "book_mastery",
                realmLabel = "Reading & Study",
                categoryKey = "learning",
                title = "Deep Book Mastery & Action Plan",
                description = "Preview chapters, distill 3 SM-2 recall cards, and practice 1 behavior for 7 days.",
                defaultSteps = listOf(
                    "Preview table of contents & set reading target",
                    "Complete Part 1 & save 3 Feynman recall cards",
                    "Apply core framework for 7 consecutive days"
                )
            ),
            RoadmapTemplatePresetMeta(
                key = "skill_sprint",
                realmLabel = "Skill Mastery",
                categoryKey = "joy",
                title = "Focused Skill Sprint (30 Days)",
                description = "Define minimum deliverable, deliberate practice blocks, and Feynman teach-back.",
                defaultSteps = listOf(
                    "Define clear minimum viable skill deliverable",
                    "Practice core sub-skill & log breakdown notes",
                    "Teach back without notes in Feynman Studio"
                )
            )
        )
    }

    var selectedKey by remember { mutableStateOf(presets.first().key) }
    val activePreset = presets.firstOrNull { it.key == selectedKey } ?: presets.first()
    var customTitle by remember(activePreset.key) { mutableStateOf(activePreset.title) }
    var customDescription by remember(activePreset.key) { mutableStateOf(activePreset.description) }
    var step1 by remember(activePreset.key) { mutableStateOf(activePreset.defaultSteps.getOrElse(0) { "" }) }
    var step2 by remember(activePreset.key) { mutableStateOf(activePreset.defaultSteps.getOrElse(1) { "" }) }
    var step3 by remember(activePreset.key) { mutableStateOf(activePreset.defaultSteps.getOrElse(2) { "" }) }
    var titleError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CairnSectionTitle(
                    title = "Goal-Setting Templates",
                    subtitle = "Pick a life realm, customize prompts & steps, then add to your roadmap",
                    categoryKey = activePreset.categoryKey,
                    icon = CairnIcons.Compass,
                    badgeText = "${presets.size} templates"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        CairnSelectChip(
                            label = preset.realmLabel,
                            selected = selectedKey == preset.key,
                            onClick = {
                                selectedKey = preset.key
                                titleError = null
                            },
                            categoryKey = preset.categoryKey
                        )
                    }
                }
                val activePal = style.categoryPalette(activePreset.categoryKey)
                Surface(
                    shape = RoundedCornerShape(style.smallCorner + 2.dp),
                    color = activePal.soft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, activePal.border),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Customize '${activePreset.realmLabel}' Blueprint",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = activePal.ink
                        )
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = {
                                customTitle = it
                                if (titleError != null) titleError = null
                            },
                            label = { Text("Goal Title") },
                            isError = titleError != null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        titleError?.let { err ->
                            Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedTextField(
                            value = customDescription,
                            onValueChange = { customDescription = it },
                            label = { Text("Why this matters / Reflection prompt") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = step1,
                            onValueChange = { step1 = it },
                            label = { Text("Step 1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = step2,
                            onValueChange = { step2 = it },
                            label = { Text("Step 2") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = step3,
                            onValueChange = { step3 = it },
                            label = { Text("Step 3") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (customTitle.isBlank()) {
                                titleError = "Enter a goal title first."
                            } else {
                                onSelectTemplate(
                                    activePreset.key,
                                    customTitle.trim(),
                                    customDescription.trim(),
                                    listOf(step1, step2, step3).map { it.trim() }.filter { it.isNotBlank() }
                                )
                            }
                        },
                        modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)
                    ) { Text("Add Custom Plan") }
                }
            }
        }
    }
}

@Composable
private fun RoadmapTimestampNotesDialog(
    title: String,
    existingNotes: String,
    onDismiss: () -> Unit,
    onAddTimestampedLine: (String) -> Unit,
    onSendToJournal: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draft by remember { mutableStateOf("") }
    var noteError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Timestamped Notes: $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                CairnSunkenBox {
                    Text(
                        text = existingNotes.ifBlank { "No notes recorded yet. Add a stamped observation below." },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = CairnMonoFamily,
                        color = if (existingNotes.isBlank()) style.text3 else style.text
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        if (noteError != null) noteError = null
                    },
                    label = { Text("Add timestamped reflection") },
                    isError = noteError != null,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                noteError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onSendToJournal, modifier = Modifier.weight(1f)) { Text("Send to Journal") }
                    CairnPrimaryButton(
                        onClick = {
                            if (draft.isBlank()) {
                                noteError = "Enter a note first."
                            } else {
                                onAddTimestampedLine(draft.trim())
                                draft = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+ Timestamp") }
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleEntityBlockDialog(
    title: String,
    defaultDate: String,
    defaultTime: String,
    defaultDurationMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (date: String, time: String, durationMinutes: Int, createReminder: Boolean) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var date by remember { mutableStateOf(defaultDate) }
    var time by remember { mutableStateOf(defaultTime) }
    var durStr by remember { mutableStateOf(defaultDurationMinutes.toString()) }
    var withReminder by remember { mutableStateOf(true) }
    var timeError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Schedule Session: $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = time,
                        onValueChange = {
                            time = it
                            if (timeError != null) timeError = null
                        },
                        label = { Text("Start HH:MM") },
                        isError = timeError != null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                timeError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 30, 45, 60).forEach { m ->
                        CairnSelectChip(label = "${m}m", selected = durStr == m.toString(), onClick = { durStr = m.toString() }, isEmberHighlight = true)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = withReminder, role = Role.Checkbox, onValueChange = { withReminder = it }),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = withReminder, onCheckedChange = null)
                    Text("Also create a reminder at $time", style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val cleanTime = time.trim()
                            if (!Regex("""\d{2}:\d{2}""").matches(cleanTime)) {
                                timeError = "Use HH:MM format (e.g. 09:00)."
                            } else {
                                onConfirm(date.trim(), cleanTime, durStr.toIntOrNull() ?: 30, withReminder)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Schedule") }
                }
            }
        }
    }
}
