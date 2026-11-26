package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.SystemAdjustment
import com.selfcarehero.nativeapp.domain.SystemComputedStatus
import com.selfcarehero.nativeapp.domain.SystemConditionMode
import androidx.compose.ui.graphics.luminance
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnMark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodaysPrimaryLifeSystemCard(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onOpenSystemsHub: () -> Unit,
    onLogFriction: (id: String, name: String) -> Unit
) {
    val systems = appState.systems.orEmpty()
    var conditionId by rememberSaveable { mutableStateOf(SystemConditionMode.NORMAL.id) }
    val condition = remember(conditionId) { SystemConditionMode.fromId(conditionId) }
    var editingSystem by remember { mutableStateOf<LifeSystem?>(null) }
    var showComposer by remember { mutableStateOf(false) }

    val summaries = remember(systems, appState.ev, appState.frictionLogs, appState.lowEnergyMode, appState.mvdModeEnabled, condition) {
        LifeSystemEngine.computeAllSystemSummaries(
            systems = systems,
            state = appState,
            targetDateStr = today,
            isLowEnergy = appState.lowEnergyMode || condition == SystemConditionMode.LOW_ENERGY,
            isMvd = appState.mvdModeEnabled == true
        )
    }
    val primary = remember(systems, summaries, today) {
        LifeSystemEngine.selectTodaysSystemWithPausedFallback(systems, summaries, today)
    }

    SanctuarySectionCard(
        title = "PRIMARY LIFE SYSTEM",
        actionLabel = if (primary == null) "+ Create System" else "Manage Systems",
        onAction = {
            if (primary == null) {
                editingSystem = null
                showComposer = true
            } else {
                onOpenSystemsHub()
            }
        }
    ) {
        if (primary == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CairnMark(
                    size = 44.dp,
                    emberTopStone = true,
                    isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                    description = "Cairn"
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Nothing stacked yet. Add one small stone.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Start with one repeatable Life System so useful action stays simple on busy or low-energy days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = {
                    editingSystem = null
                    showComposer = true
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create first Life System")
            }
        } else {
            val summary = summaries[primary.id]
                ?: LifeSystemEngine.computeSystemStatusSummary(primary, appState, today)
            val linkedEntities = remember(primary, appState.rm, appState.advancedReminders, appState.multiDayAlarms) {
                LifeSystemEngine.resolveLinkedEntitiesSummary(primary, appState)
            }
            val conditionPlan = remember(primary, condition) {
                LifeSystemEngine.selectActionForCondition(primary, condition)
            }

            val statusLabel = when (summary.status) {
                SystemComputedStatus.NOT_STARTED -> "Not started"
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Minimum done"
                SystemComputedStatus.STANDARD_COMPLETED -> "Standard done"
                SystemComputedStatus.STRETCH_AVAILABLE -> "Standard done · Stretch ready"
                SystemComputedStatus.RECOVERY_AVAILABLE -> "Recovery needed"
                SystemComputedStatus.NEEDS_ADJUSTMENT -> "Needs adjustment"
                SystemComputedStatus.PAUSED -> LifeSystemEngine.formatPauseReasonLabel(primary.pausedReason)
            }

            val primaryActionLabel = when (summary.status) {
                SystemComputedStatus.PAUSED -> "Resume"
                SystemComputedStatus.RECOVERY_AVAILABLE -> "Recover"
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Do standard"
                SystemComputedStatus.STRETCH_AVAILABLE -> "Choose stretch"
                SystemComputedStatus.STANDARD_COMPLETED -> if (primary.stretch != null) "Choose stretch" else "Do standard"
                else -> "Do minimum"
            }

            val primaryActionLevel = when {
                condition != SystemConditionMode.NORMAL && summary.status != SystemComputedStatus.PAUSED -> conditionPlan.level
                summary.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "standard"
                summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> "stretch"
                summary.status == SystemComputedStatus.STANDARD_COMPLETED && primary.stretch != null -> "stretch"
                else -> "minimum"
            }
            val effectivePractice = remember(primary, primaryActionLevel, appState.nodes) {
                LifeSystemEngine.getEffectivePracticeForAction(primary, primaryActionLevel, appState.nodes)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(primary.icon, fontSize = 24.sp)
                    Column {
                        Text(primary.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text(
                            primary.purpose.ifBlank { "No purpose stated yet." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Condition selector strip (normal, low energy, bad mood, time pressure, travel, interrupted, emergency, illness)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SystemConditionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = condition == mode,
                        onClick = { conditionId = mode.id },
                        label = { Text(mode.chipLabel, fontSize = 11.sp) }
                    )
                }
            }

            // Concrete next step box
            val boxHeading = when {
                summary.status == SystemComputedStatus.PAUSED -> LifeSystemEngine.formatPauseReasonLabel(primary.pausedReason)
                condition != SystemConditionMode.NORMAL -> conditionPlan.label
                summary.status == SystemComputedStatus.RECOVERY_AVAILABLE -> "Recovery option"
                summary.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Next: Standard action"
                summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> "Optional: Stretch action"
                else -> "Smallest useful action"
            }
            val boxTitle = when {
                summary.status == SystemComputedStatus.PAUSED ->
                    primary.pausedNote ?: primary.illnessOrPainPause ?: primary.emergencyPlan ?: "System paused without guilt."
                condition != SystemConditionMode.NORMAL -> conditionPlan.title
                summary.status == SystemComputedStatus.RECOVERY_AVAILABLE ->
                    primary.recoveryAction ?: primary.minimum.title
                summary.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE -> primary.standard.title
                summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> primary.stretch?.title ?: primary.standard.title
                else -> primary.minimum.title
            }
            val boxGuidance = when {
                summary.status == SystemComputedStatus.PAUSED -> "Tap Resume whenever capacity returns."
                condition != SystemConditionMode.NORMAL -> conditionPlan.guidance
                summary.status == SystemComputedStatus.RECOVERY_AVAILABLE -> "Rough day? Do the smallest version and keep the trail."
                else -> primary.trigger?.let { "After $it, I will do: $boxTitle" } ?: "Smallest useful step: $boxTitle"
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(boxHeading.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text(boxTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(boxGuidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (effectivePractice != null) {
                        Text(
                            "Completion record: ${effectivePractice.e} ${effectivePractice.n}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Text(
                            "No practice linked yet — tap Edit system to link an existing practice.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    linkedEntities.reminders.firstOrNull()?.let { rem ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Reminder cue: ${rem.title} (${rem.timeLabel.ifBlank { "scheduled" }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Real concrete action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (summary.status == SystemComputedStatus.PAUSED) {
                    Button(
                        onClick = { viewModel.resumeLifeSystem(primary.id) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resume")
                    }
                } else if (conditionPlan.recommendPause) {
                    val pauseBtnLabel = when (condition) {
                        SystemConditionMode.ILLNESS -> "Pause · Illness/Pain"
                        SystemConditionMode.EMERGENCY -> "Pause · Emergency"
                        else -> "Pause safely"
                    }
                    Button(
                        onClick = {
                            viewModel.pauseLifeSystem(primary.id, conditionPlan.suggestedPauseReason ?: "rest")
                            conditionId = SystemConditionMode.NORMAL.id
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(pauseBtnLabel)
                    }
                } else {
                    Button(
                        onClick = { viewModel.executeLifeSystemAction(primary.id, primaryActionLevel) },
                        enabled = effectivePractice != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(primaryActionLabel)
                    }
                }

                if (summary.status != SystemComputedStatus.PAUSED && condition == SystemConditionMode.NORMAL && summary.status != SystemComputedStatus.NOT_STARTED) {
                    OutlinedButton(
                        onClick = { viewModel.executeLifeSystemAction(primary.id, "minimum") },
                        enabled = effectivePractice != null,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Do minimum")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onLogFriction(primary.id, primary.name) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Review friction", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        editingSystem = primary
                        showComposer = true
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit system", fontSize = 12.sp)
                }
            }
        }
    }

    if (showComposer) {
        LifeSystemComposerDialog(
            initialSystem = editingSystem,
            appState = appState,
            onDismiss = {
                showComposer = false
                editingSystem = null
            },
            onSave = { updated ->
                viewModel.upsertLifeSystem(updated)
                showComposer = false
                editingSystem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeSystemsHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel
) {
    val systems = appState.systems.orEmpty()
    var statusFilter by rememberSaveable { mutableStateOf("active") } // active | needs_attention | all | paused | archived
    var editingSystem by remember { mutableStateOf<LifeSystem?>(null) }
    var detailSystem by remember { mutableStateOf<LifeSystem?>(null) }
    var showComposer by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showReviewSheet by rememberSaveable { mutableStateOf(false) }

    val summaries = remember(systems, appState.ev, appState.frictionLogs, appState.lowEnergyMode, appState.mvdModeEnabled) {
        LifeSystemEngine.computeAllSystemSummaries(
            systems = systems,
            state = appState,
            targetDateStr = today,
            isLowEnergy = appState.lowEnergyMode,
            isMvd = appState.mvdModeEnabled == true
        )
    }
    val weeklyOverview = remember(systems, appState.ev, appState.frictionLogs) {
        LifeSystemEngine.computeWeeklySystemsOverview(systems, appState, today)
    }
    val keptAliveTodayCount = remember(systems, summaries) {
        systems.count { sys ->
            val st = summaries[sys.id]?.status
            sys.status == "active" && (
                st == SystemComputedStatus.MINIMUM_KEPT_ALIVE ||
                    st == SystemComputedStatus.STANDARD_COMPLETED ||
                    st == SystemComputedStatus.STRETCH_AVAILABLE
                )
        }
    }
    val needsAttentionCount = remember(systems, summaries) {
        systems.count { sys ->
            val st = summaries[sys.id]?.status
            sys.status == "active" && (
                st == SystemComputedStatus.RECOVERY_AVAILABLE ||
                    st == SystemComputedStatus.NEEDS_ADJUSTMENT
                )
        }
    }
    val filtered = remember(systems, summaries, statusFilter) {
        when (statusFilter) {
            "all" -> systems
            "needs_attention" -> systems.filter { sys ->
                val st = summaries[sys.id]?.status
                sys.status == "active" && (
                    st == SystemComputedStatus.RECOVERY_AVAILABLE ||
                        st == SystemComputedStatus.NEEDS_ADJUSTMENT
                    )
            }
            else -> systems.filter { it.status == statusFilter }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SanctuarySectionCard(
            title = "LIFE SYSTEMS (${systems.count { it.status == "active" }} active)",
            actionLabel = "+ New System",
            onAction = {
                editingSystem = null
                showComposer = true
            }
        ) {
            Text(
                "A Life System makes useful action easier on normal days and protects momentum on difficult days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Active", "${systems.count { it.status == "active" }}", Modifier.weight(1f))
                MetricMiniPill("Kept Alive Today", "$keptAliveTodayCount", Modifier.weight(1f))
                MetricMiniPill("Needs Attention", "$needsAttentionCount", Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "active" to "Active (${systems.count { it.status == "active" }})",
                    "needs_attention" to "Needs Attention ($needsAttentionCount)",
                    "all" to "All (${systems.size})",
                    "paused" to "Paused (${systems.count { it.status == "paused" }})",
                    "archived" to "Archived (${systems.count { it.status == "archived" }})"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = statusFilter == id,
                        onClick = { statusFilter = id },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showReviewSheet = !showReviewSheet },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (showReviewSheet) "Hide Review" else "Weekly Review (${weeklyOverview.systemsNeedingAdjustment.size})", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showGuideDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Learn Systems", fontSize = 12.sp)
                }
            }

            if (showReviewSheet) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Active days avg this week: ${weeklyOverview.averageActiveDaysThisWeek}d • Systems with momentum: ${weeklyOverview.systemsWithMomentumThisWeek}/${weeklyOverview.totalActiveSystems}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        weeklyOverview.systemsNeedingAdjustment.forEach { reviewItem ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${reviewItem.system.icon} ${reviewItem.system.name} (${reviewItem.summary.frictionCount} friction logs)", fontWeight = FontWeight.Bold)
                                    Text(reviewItem.adjustmentNote, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(
                                        onClick = {
                                            editingSystem = reviewItem.system
                                            showComposer = true
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) { Text("Edit system") }
                                }
                            }
                        }
                        Text("Weekly reflection prompts:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        LifeSystemEngine.getWeeklySystemReflectionQuestions().forEach { q ->
                            Text("• $q", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            SanctuarySectionCard(title = "NO SYSTEMS IN THIS VIEW") {
                Text(
                    if (statusFilter == "active") "Create one practical system with a genuinely small minimum action." else "No $statusFilter systems.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        filtered.forEach { system ->
            val summary = summaries[system.id]
                ?: LifeSystemEngine.computeSystemStatusSummary(system, appState, today)
            val resolved = remember(system, appState.rm, appState.advancedReminders, appState.multiDayAlarms) {
                LifeSystemEngine.resolveLinkedEntitiesSummary(system, appState)
            }
            val missingFields = buildList {
                if (system.trigger.isNullOrBlank()) add("Trigger cue")
                if (system.recoveryAction.isNullOrBlank()) add("Recovery plan")
                if (summary.linkedPracticeCount == 0) add("Linked practice")
            }

            SanctuarySectionCard(title = "${system.icon} ${system.name.uppercase()}") {
                Text(system.purpose.ifBlank { "Define the purpose this system protects." }, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Active this week: ${summary.activeDaysThisWeek}d • Priority: ${system.priority} • Friction (14d): ${summary.frictionCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (missingFields.isNotEmpty()) {
                    Text(
                        "Optional fields still blank: ${missingFields.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Minimum / Standard / Stretch summary
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Minimum: ${system.minimum.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Standard: ${system.standard.title}", style = MaterialTheme.typography.bodySmall)
                        system.stretch?.let { st ->
                            Text("Optional stretch: ${st.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        system.trigger?.let { trig ->
                            Text("Trigger: After $trig", style = MaterialTheme.typography.labelSmall)
                        }
                        system.recoveryAction?.let { rec ->
                            Text("Recovery: $rec", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Read-only reminder & linked practice references
                if (resolved.reminders.isNotEmpty()) {
                    Text(
                        "Reminders (read-only): " + resolved.reminders.joinToString { "${it.title} (${it.timeLabel})" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.executeLifeSystemAction(system.id, "minimum") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Do minimum", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { viewModel.executeLifeSystemAction(system.id, "standard") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Do standard", fontSize = 12.sp) }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { detailSystem = system },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) { Text("Inspect", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = {
                            editingSystem = system
                            showComposer = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) { Text("Edit system", fontSize = 11.sp) }

                    if (system.status == "active") {
                        OutlinedButton(
                            onClick = { viewModel.pauseLifeSystem(system.id, "rest") },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("Pause", fontSize = 11.sp) }
                    } else if (system.status == "paused") {
                        OutlinedButton(
                            onClick = { viewModel.resumeLifeSystem(system.id) },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("Resume", fontSize = 11.sp) }
                    }

                    IconButton(onClick = {
                        if (system.status == "archived") viewModel.deleteLifeSystem(system.id)
                        else viewModel.archiveLifeSystem(system.id)
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Archive or delete system", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (detailSystem != null) {
        LifeSystemDetailDialog(
            system = detailSystem!!,
            appState = appState,
            today = today,
            onDismiss = { detailSystem = null },
            onTogglePractice = { practiceId -> viewModel.toggleHabit(practiceId) },
            onEdit = {
                editingSystem = detailSystem
                detailSystem = null
                showComposer = true
            }
        )
    }

    if (showGuideDialog) {
        LifeSystemsGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showComposer) {
        LifeSystemComposerDialog(
            initialSystem = editingSystem,
            appState = appState,
            onDismiss = {
                showComposer = false
                editingSystem = null
            },
            onSave = { updated ->
                viewModel.upsertLifeSystem(updated)
                showComposer = false
                editingSystem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeSystemComposerDialog(
    initialSystem: LifeSystem?,
    appState: AppState,
    onDismiss: () -> Unit,
    onSave: (LifeSystem) -> Unit
) {
    var name by remember { mutableStateOf(initialSystem?.name ?: "") }
    var area by remember { mutableStateOf(initialSystem?.area ?: "") }
    var icon by remember { mutableStateOf(initialSystem?.icon ?: "⚙️") }
    var purpose by remember { mutableStateOf(initialSystem?.purpose ?: "") }
    var minTitle by remember { mutableStateOf(initialSystem?.minimum?.title ?: "2 minutes of small steady action") }
    var stdTitle by remember { mutableStateOf(initialSystem?.standard?.title ?: "15-minute focused practice") }
    var stretchTitle by remember { mutableStateOf(initialSystem?.stretch?.title ?: "") }
    var trigger by remember { mutableStateOf(initialSystem?.trigger ?: "") }
    var recoveryAction by remember { mutableStateOf(initialSystem?.recoveryAction ?: "") }
    var preferredTime by remember { mutableStateOf(initialSystem?.preferredTime ?: "anytime") }
    var priority by remember { mutableStateOf(initialSystem?.priority ?: "normal") }
    var isVisibleToday by remember { mutableStateOf(initialSystem?.isVisibleToday ?: true) }

    // Real-life condition plans
    var lowEnergyPlan by remember { mutableStateOf(initialSystem?.lowEnergyPlan ?: "") }
    var badMoodPlan by remember { mutableStateOf(initialSystem?.badMoodPlan ?: "") }
    var timePressurePlan by remember { mutableStateOf(initialSystem?.timePressurePlan ?: "") }
    var travelFallback by remember { mutableStateOf(initialSystem?.travelFallback ?: "") }
    var interruptionPlan by remember { mutableStateOf(initialSystem?.interruptionPlan ?: "") }
    var emergencyPlan by remember { mutableStateOf(initialSystem?.emergencyPlan ?: "") }
    var illnessOrPainPause by remember { mutableStateOf(initialSystem?.illnessOrPainPause ?: "") }

    // Links to existing practices, goals, routines, time blocks & read-only reminders
    val availablePractices = remember(appState.nodes) { appState.nodes.filter { it.p != "0" && it.isArchived != true } }
    var selectedPracticeIds by remember { mutableStateOf(initialSystem?.practiceIds.orEmpty().toSet()) }
    var selectedGoalIds by remember { mutableStateOf(initialSystem?.linkedGoalIds.orEmpty().toSet()) }
    var selectedRoutineIds by remember { mutableStateOf(initialSystem?.linkedRoutineIds.orEmpty().toSet()) }
    var selectedBlockIds by remember { mutableStateOf(initialSystem?.linkedTimeBlockIds.orEmpty().toSet()) }
    var selectedReminderIds by remember { mutableStateOf(initialSystem?.linkedReminderIds.orEmpty().toSet()) }
    var showRealLifePlans by remember { mutableStateOf(false) }
    var showExtraLinks by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initialSystem == null) "Compose Life System" else "Edit ${initialSystem.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = icon,
                        onValueChange = { icon = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.weight(0.25f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("System name") },
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Life area (e.g. Health, Deep Work, Home)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Purpose / Outcome") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minTitle,
                    onValueChange = { minTitle = it },
                    label = { Text("Minimum action (hard-day floor)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stdTitle,
                    onValueChange = { stdTitle = it },
                    label = { Text("Standard action (normal day)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stretchTitle,
                    onValueChange = { stretchTitle = it },
                    label = { Text("Optional stretch action") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("Trigger cue (After ...)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (trigger.isNotBlank() && minTitle.isNotBlank()) {
                    Text(
                        "Implementation intention: After ${trigger.trim()}, I will do ${minTitle.trim()}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = recoveryAction,
                    onValueChange = { recoveryAction = it },
                    label = { Text("Recovery action if cue is missed") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("essential", "high", "normal", "low").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Preferred time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("morning", "afternoon", "evening", "anytime").forEach { t ->
                        FilterChip(
                            selected = preferredTime == t,
                            onClick = { preferredTime = t },
                            label = { Text(t.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show on Today screen", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Switch(checked = isVisibleToday, onCheckedChange = { isVisibleToday = it })
                }

                // Link existing practice
                Text("Link existing practices (captures completion):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                availablePractices.take(10).forEach { node ->
                    val checked = node.id in selectedPracticeIds
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            selectedPracticeIds = if (checked) selectedPracticeIds - node.id else selectedPracticeIds + node.id
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedPracticeIds = if (checked) selectedPracticeIds - node.id else selectedPracticeIds + node.id
                            }
                        )
                        Text("${node.e} ${node.n}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Read-only link to existing reminders
                val reminderOptions = remember(appState.rm, appState.multiDayAlarms) {
                    appState.rm.map { it.id to "${it.n} (${it.tm})" } +
                        appState.multiDayAlarms.orEmpty().map { it.id to "${it.label} (${it.times.firstOrNull() ?: ""})" }
                }
                if (reminderOptions.isNotEmpty()) {
                    Text("Reference existing reminders (never alters schedules):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    reminderOptions.take(6).forEach { (rid, label) ->
                        val checked = rid in selectedReminderIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedReminderIds = if (checked) selectedReminderIds - rid else selectedReminderIds + rid
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedReminderIds = if (checked) selectedReminderIds - rid else selectedReminderIds + rid
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showExtraLinks = !showExtraLinks },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text(if (showExtraLinks) "Hide goals, routines & time block links" else "Link goals, routines & time blocks")
                }

                if (showExtraLinks) {
                    val goalOpts = remember(appState.connectedGoals, appState.roadmapGoals) {
                        (appState.connectedGoals.orEmpty().map { it.id to it.title } +
                            appState.roadmapGoals.map { it.id to it.title }).distinctBy { it.first }
                    }
                    if (goalOpts.isNotEmpty()) {
                        Text("Goals:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        goalOpts.take(5).forEach { (gid, gTitle) ->
                            val checked = gid in selectedGoalIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedGoalIds = if (checked) selectedGoalIds - gid else selectedGoalIds + gid
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedGoalIds = if (checked) selectedGoalIds - gid else selectedGoalIds + gid
                                })
                                Text(gTitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (appState.routines.isNotEmpty()) {
                        Text("Routines:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        appState.routines.take(5).forEach { rt ->
                            val checked = rt.id in selectedRoutineIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedRoutineIds = if (checked) selectedRoutineIds - rt.id else selectedRoutineIds + rt.id
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedRoutineIds = if (checked) selectedRoutineIds - rt.id else selectedRoutineIds + rt.id
                                })
                                Text("${rt.icon} ${rt.name}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    val blockOpts = remember(appState.timeBlocks) { appState.timeBlocks.orEmpty().take(6) }
                    if (blockOpts.isNotEmpty()) {
                        Text("Time Blocks:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        blockOpts.forEach { tb ->
                            val checked = tb.id in selectedBlockIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedBlockIds = if (checked) selectedBlockIds - tb.id else selectedBlockIds + tb.id
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedBlockIds = if (checked) selectedBlockIds - tb.id else selectedBlockIds + tb.id
                                })
                                Text("${tb.scheduledTime.ifBlank { tb.date }} ${tb.title}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showRealLifePlans = !showRealLifePlans },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text(if (showRealLifePlans) "Hide real-life fallback plans" else "Edit real-life fallback plans (7 conditions)")
                }

                if (showRealLifePlans) {
                    OutlinedTextField(value = lowEnergyPlan, onValueChange = { lowEnergyPlan = it }, label = { Text("Low energy plan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = badMoodPlan, onValueChange = { badMoodPlan = it }, label = { Text("Bad mood plan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timePressurePlan, onValueChange = { timePressurePlan = it }, label = { Text("Time-pressure plan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = travelFallback, onValueChange = { travelFallback = it }, label = { Text("Travel fallback") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = interruptionPlan, onValueChange = { interruptionPlan = it }, label = { Text("Interruption plan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emergencyPlan, onValueChange = { emergencyPlan = it }, label = { Text("Emergency pause rule") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = illnessOrPainPause, onValueChange = { illnessOrPainPause = it }, label = { Text("Illness or pain pause rule") }, modifier = Modifier.fillMaxWidth())
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val now = System.currentTimeMillis()
                            val linkedList = selectedPracticeIds.toList()
                            val nextSystem = (initialSystem ?: LifeSystem(
                                id = "sys_$now",
                                createdAt = now
                            )).copy(
                                name = name.trim().ifBlank { "Untitled system" },
                                area = area.trim().takeIf { it.isNotEmpty() },
                                icon = icon.ifBlank { "⚙️" },
                                purpose = purpose.trim(),
                                practiceIds = linkedList,
                                linkedGoalIds = selectedGoalIds.toList(),
                                linkedRoutineIds = selectedRoutineIds.toList(),
                                linkedTimeBlockIds = selectedBlockIds.toList(),
                                linkedReminderIds = selectedReminderIds.toList(),
                                minimum = SystemActionLevel(
                                    level = "minimum",
                                    title = minTitle.trim().ifBlank { "Smallest useful action" },
                                    description = initialSystem?.minimum?.description ?: "",
                                    kind = initialSystem?.minimum?.kind ?: "check",
                                    targetValue = initialSystem?.minimum?.targetValue,
                                    unit = initialSystem?.minimum?.unit,
                                    linkedPracticeIds = linkedList.takeIf { it.isNotEmpty() }
                                ),
                                standard = SystemActionLevel(
                                    level = "standard",
                                    title = stdTitle.trim().ifBlank { "Normal practice" },
                                    description = initialSystem?.standard?.description ?: "",
                                    kind = initialSystem?.standard?.kind ?: "check",
                                    targetValue = initialSystem?.standard?.targetValue,
                                    unit = initialSystem?.standard?.unit,
                                    linkedPracticeIds = linkedList.takeIf { it.isNotEmpty() }
                                ),
                                stretch = stretchTitle.trim().takeIf { it.isNotEmpty() }?.let { st ->
                                    SystemActionLevel(
                                        level = "stretch",
                                        title = st,
                                        description = initialSystem?.stretch?.description ?: "",
                                        kind = initialSystem?.stretch?.kind ?: "check",
                                        targetValue = initialSystem?.stretch?.targetValue,
                                        unit = initialSystem?.stretch?.unit,
                                        linkedPracticeIds = linkedList.takeIf { it.isNotEmpty() }
                                    )
                                },
                                trigger = trigger.trim().takeIf { it.isNotEmpty() },
                                preferredTime = preferredTime,
                                recoveryAction = recoveryAction.trim().takeIf { it.isNotEmpty() },
                                lowEnergyPlan = lowEnergyPlan.trim().takeIf { it.isNotEmpty() },
                                badMoodPlan = badMoodPlan.trim().takeIf { it.isNotEmpty() },
                                timePressurePlan = timePressurePlan.trim().takeIf { it.isNotEmpty() },
                                travelFallback = travelFallback.trim().takeIf { it.isNotEmpty() },
                                interruptionPlan = interruptionPlan.trim().takeIf { it.isNotEmpty() },
                                emergencyPlan = emergencyPlan.trim().takeIf { it.isNotEmpty() },
                                illnessOrPainPause = illnessOrPainPause.trim().takeIf { it.isNotEmpty() },
                                priority = priority,
                                isVisibleToday = isVisibleToday,
                                updatedAt = now
                            )
                            onSave(nextSystem)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Save system")
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeSystemDetailDialog(
    system: LifeSystem,
    appState: AppState,
    today: String,
    onDismiss: () -> Unit,
    onTogglePractice: (String) -> Unit,
    onEdit: () -> Unit
) {
    val resolved = remember(system, appState.rm, appState.advancedReminders, appState.multiDayAlarms, appState.roadmapGoals, appState.connectedGoals, appState.routines, appState.timeBlocks) {
        LifeSystemEngine.resolveLinkedEntitiesSummary(system, appState)
    }
    val linkedPractices = remember(system.practiceIds, appState.nodes) {
        appState.nodes.filter { it.id in system.practiceIds && it.isArchived != true }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${system.icon} ${system.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                if (!system.area.isNullOrBlank()) {
                    Text("Area: ${system.area}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(system.purpose.ifBlank { "Purpose not set yet." }, style = MaterialTheme.typography.bodySmall)

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Minimum: ${system.minimum.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Standard: ${system.standard.title}", style = MaterialTheme.typography.bodySmall)
                        system.stretch?.let { Text("Optional stretch: ${it.title}", style = MaterialTheme.typography.bodySmall) }
                        system.trigger?.let { Text("Trigger: After $it", style = MaterialTheme.typography.labelSmall) }
                        system.recoveryAction?.let { Text("Recovery: $it", style = MaterialTheme.typography.labelSmall) }
                    }
                }

                if (linkedPractices.isNotEmpty()) {
                    Text("LINKED PRACTICES TODAY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                    linkedPractices.forEach { p ->
                        val done = appState.ev.any { it.n == p.id && it.d == today }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onTogglePractice(p.id) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${p.e} ${p.n}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Checkbox(checked = done, onCheckedChange = { onTogglePractice(p.id) })
                        }
                    }
                }

                if (resolved.goals.isNotEmpty()) {
                    Text("Goals: " + resolved.goals.joinToString { it.title }, style = MaterialTheme.typography.labelSmall)
                }
                if (resolved.routines.isNotEmpty()) {
                    Text("Routines: " + resolved.routines.joinToString { it.title }, style = MaterialTheme.typography.labelSmall)
                }
                if (resolved.timeBlocks.isNotEmpty()) {
                    Text("Time blocks: " + resolved.timeBlocks.joinToString { it.title }, style = MaterialTheme.typography.labelSmall)
                }
                if (resolved.reminders.isNotEmpty()) {
                    Text("Reminders (read-only): " + resolved.reminders.joinToString { "${it.title} (${it.timeLabel})" }, style = MaterialTheme.typography.labelSmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Close") }
                    Button(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Edit system") }
                }
            }
        }
    }
}

@Composable
private fun LifeSystemsGuideDialog(onDismiss: () -> Unit) {
    val lessons = remember {
        listOf(
            "1. Outcome vs Life System" to "Goals define what you want once; a Life System is the repeatable daily method that makes useful action easier even when motivation drops.",
            "2. Minimum, Standard, Stretch" to "Minimum protects the habit on exhausting days without guilt. Standard is your normal day. Stretch is strictly optional.",
            "3. Implementation Intentions" to "Tie action to a real existing cue: 'After [existing cue], I will do [minimum action] in [place]'.",
            "4. Recovery After Missed Cues" to "Missing one cue does not break the system. Keep a calm recovery window later the same day without double-work punishment.",
            "5. Real-Life Hard Days" to "Plan ahead for low energy, bad mood, time pressure, travel, interruptions, emergencies, and illness/pain pauses.",
            "6. Weekly Friction Review" to "Treat repeated misses as system design feedback: shrink the minimum, move the trigger, or pause cleanly.",
            "7. Alarm & Reminder Safety" to "Systems can reference existing reminders read-only; editing or browsing systems never changes or reschedules your alarms."
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Life Systems Guide", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(
                    "Educational reference — never alters your reminders, alarms, or history.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                lessons.forEach { (title, body) ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Close Guide") }
            }
        }
    }
}
