package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.SystemComputedStatus
import com.selfcarehero.nativeapp.domain.SystemConditionMode
import com.selfcarehero.nativeapp.domain.SystemStatusSummary
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.theme.CairnFocusOrange
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn

private val LIFE_SYSTEM_PAUSE_REASONS = listOf(
    Triple("rest", "Rest & Recovery", "Intentional rest without guilt"),
    Triple("illness", "Illness / Pain", "Physical recovery comes first"),
    Triple("emergency", "Emergency", "Urgent real-world needs take priority"),
    Triple("travel", "Travel", "Away from normal routine or gear")
)

private val LIFE_SYSTEM_WEEKDAYS = listOf(
    0 to "Sun",
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodaysPrimaryLifeSystemCard(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onOpenSystemsHub: () -> Unit,
    onLogFriction: (id: String, name: String) -> Unit,
    onOpenTimeBlocking: () -> Unit = {}
) {
    val systems = appState.systems.orEmpty()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusPass = if (isDark) InkEmberDarkOk else CairnStatusPass
    val statusWarn = if (isDark) InkEmberDarkWarn else CairnStatusWarn

    var conditionId by rememberSaveable { mutableStateOf(SystemConditionMode.NORMAL.id) }
    val condition = remember(conditionId) { SystemConditionMode.fromId(conditionId) }
    var editingSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showComposer by rememberSaveable { mutableStateOf(false) }
    var scheduleTargetId by rememberSaveable { mutableStateOf<String?>(null) }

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
                editingSystemId = null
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
                    isDark = isDark,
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
                    editingSystemId = null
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
            val linkedEntities = remember(primary, appState.rm, appState.advancedReminders, appState.multiDayAlarms, appState.timeBlocks) {
                LifeSystemEngine.resolveLinkedEntitiesSummary(primary, appState)
            }
            val conditionPlan = remember(primary, condition) {
                LifeSystemEngine.selectActionForCondition(primary, condition)
            }

            val (statusLabel, badgeColor) = resolveStatusBadge(primary, summary, statusPass, statusWarn)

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
                        Text(primary.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            primary.purpose.ifBlank { "No purpose stated yet." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Condition selector strip (>= 48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SystemConditionMode.entries.forEach { mode ->
                    val active = condition == mode
                    FilterChip(
                        selected = active,
                        onClick = { conditionId = mode.id },
                        label = { Text(mode.chipLabel, fontSize = 11.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                    )
                }
            }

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
                    Text(boxHeading.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                    if (linkedEntities.timeBlocks.isNotEmpty()) {
                        Text(
                            "Time Block: ${linkedEntities.timeBlocks.first().title} (${linkedEntities.timeBlocks.first().subtitle.ifBlank { "planned" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusPass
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

            // Primary actions row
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { scheduleTargetId = primary.id },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Schedule Block", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onLogFriction(primary.id, primary.name) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Review friction", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        editingSystemId = primary.id
                        showComposer = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit system", fontSize = 12.sp)
                }
            }
        }
    }

    if (showComposer) {
        val editTarget = editingSystemId?.let { id -> systems.firstOrNull { it.id == id } }
        LifeSystemComposerDialog(
            initialSystem = editTarget,
            appState = appState,
            onDismiss = {
                showComposer = false
                editingSystemId = null
            },
            onSave = { updated ->
                viewModel.upsertLifeSystem(updated)
                showComposer = false
                editingSystemId = null
            }
        )
    }

    val resolvedSched = scheduleTargetId?.let { id -> systems.firstOrNull { it.id == id } }
    if (resolvedSched != null) {
        ScheduleLifeSystemBlockDialog(
            system = resolvedSched,
            today = today,
            onDismiss = { scheduleTargetId = null },
            onSchedule = { dateStr, placement, timeOverride, mins ->
                viewModel.scheduleLifeSystemTimeBlock(resolvedSched.id, dateStr, placement, timeOverride, mins)
                scheduleTargetId = null
                onOpenTimeBlocking()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeSystemsHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    isStateLoading: Boolean = false,
    stateLoadError: String? = null,
    onOpenBackups: () -> Unit = { viewModel.setBackupHubOpen(true) },
    onOpenToday: () -> Unit = {},
    onOpenTimeBlocking: () -> Unit = {}
) {
    val systems = appState.systems.orEmpty()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusPass = if (isDark) InkEmberDarkOk else CairnStatusPass
    val statusWarn = if (isDark) InkEmberDarkWarn else CairnStatusWarn
    val emberAccent = if (isDark) InkEmberDarkEmber else CairnFocusOrange
    val isLowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true

    var statusFilter by rememberSaveable { mutableStateOf("active") } // active | needs_attention | paused | archived | all
    var editingSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var scheduleTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var pausePickerSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showComposer by rememberSaveable { mutableStateOf(false) }
    var showGuideDialog by rememberSaveable { mutableStateOf(false) }
    var showDailyCheckIn by rememberSaveable { mutableStateOf(false) }
    var showWeeklyReviewDialog by rememberSaveable { mutableStateOf(false) }
    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }

    // 1. Loading state
    if (isStateLoading && stateLoadError == null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(30.dp))
                Text(
                    text = "Loading Life Systems...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Resolving minimum actions, fallbacks, and weekly review streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // 2. Vault error state
    if (stateLoadError != null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore Life Systems",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.retryLoadState() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    OutlinedButton(
                        onClick = onOpenBackups,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Open Backups")
                    }
                }
            }
        }
        return
    }

    // 3. Safe analytics computation with recovery fallback
    val computedBundleResult = remember(systems, appState.ev, appState.frictionLogs, appState.lowEnergyMode, appState.mvdModeEnabled, today, recoveryEpoch) {
        runCatching {
            val summaries = LifeSystemEngine.computeAllSystemSummaries(
                systems = systems,
                state = appState,
                targetDateStr = today,
                isLowEnergy = appState.lowEnergyMode,
                isMvd = appState.mvdModeEnabled == true
            )
            val weeklyOverview = LifeSystemEngine.computeWeeklySystemsOverview(systems, appState, today)
            val dailyCheckIn = LifeSystemEngine.computeDailySystemsCheckIn(
                systems = systems,
                state = appState,
                todayStr = today,
                isLowEnergy = appState.lowEnergyMode,
                isMvd = appState.mvdModeEnabled == true
            )
            Triple(summaries, weeklyOverview, dailyCheckIn)
        }
    }

    if (computedBundleResult.isFailure) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Life Systems Recovery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = computedBundleResult.exceptionOrNull()?.message ?: "Could not compute system metrics cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        statusFilter = "all"
                        recoveryEpoch++
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset View")
                }
            }
        }
        return
    }

    val (summaries, weeklyOverview, dailyCheckIn) = computedBundleResult.getOrThrow()

    val needsAttentionCount = remember(systems, summaries) {
        systems.count { sys ->
            val st = summaries[sys.id]?.status
            sys.status == "active" && (
                st == SystemComputedStatus.RECOVERY_AVAILABLE ||
                    st == SystemComputedStatus.NEEDS_ADJUSTMENT
                )
        }
    }
    val dueReviewCount = remember(systems, today) {
        systems.count { LifeSystemEngine.isReviewDue(it, today) }
    }

    val filtered = remember(systems, summaries, statusFilter) {
        when (statusFilter) {
            "all" -> systems
            "needs_attention" -> systems.filter { sys ->
                val st = summaries[sys.id]?.status
                sys.status == "active" && (
                    st == SystemComputedStatus.RECOVERY_AVAILABLE ||
                        st == SystemComputedStatus.NEEDS_ADJUSTMENT ||
                        (summaries[sys.id]?.frictionCount ?: 0) > 0
                    )
            }
            else -> systems.filter { it.status == statusFilter }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Low-Energy / MVD calm banner
        if (isLowEnergy) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, emberAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Low-Energy Capacity Mode",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = emberAccent
                        )
                        Text(
                            text = "Minimum actions protect continuity today without streak pressure or guilt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.exitLowEnergyMode() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Full Mode", fontSize = 11.sp)
                    }
                }
            }
        }

        SanctuarySectionCard(
            title = "LIFE SYSTEMS (${systems.count { it.status == "active" }} active)",
            actionLabel = "+ New System",
            onAction = {
                editingSystemId = null
                showComposer = true
            }
        ) {
            Text(
                "Repeatable systems connect Today priorities, Time Blocking sessions, and gentle hard-day recovery.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Today Kept Alive", "${dailyCheckIn.keptAliveToday}/${dailyCheckIn.totalActiveToday}", Modifier.weight(1f))
                MetricMiniPill("Needs Recovery", "$needsAttentionCount", Modifier.weight(1f))
                MetricMiniPill("Reviews Due", "$dueReviewCount", Modifier.weight(1f))
            }

            // Status filter tabs (>= 48.dp + Tab semantics)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "active" to "Active (${systems.count { it.status == "active" }})",
                    "needs_attention" to "Needs Recovery ($needsAttentionCount)",
                    "paused" to "Paused (${systems.count { it.status == "paused" }})",
                    "archived" to "Archived (${systems.count { it.status == "archived" }})",
                    "all" to "All (${systems.size})"
                ).forEach { (id, label) ->
                    val isSelected = statusFilter == id
                    FilterChip(
                        selected = isSelected,
                        onClick = { statusFilter = id },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                    )
                }
            }

            // Daily Review, Weekly Review, Guide, & Quick Links to Today / Time Blocking
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { showDailyCheckIn = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Daily Check-In (${dailyCheckIn.remainingCount} left)", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showWeeklyReviewDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Weekly Review (${weeklyOverview.systemsNeedingAdjustment.size})", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showGuideDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Guide", fontSize = 12.sp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenToday,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Today View", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenTimeBlocking,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Time Blocking", fontSize = 12.sp)
                }
            }
        }

        // First-use empty vs filtered empty
        if (systems.isEmpty()) {
            SanctuarySectionCard(title = "BUILD YOUR FIRST LIFE SYSTEM") {
                Text(
                    "Start with one keystone system (e.g., Movement, Deep Work, or Sleep Wind-Down) with a tiny hard-day minimum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        editingSystemId = null
                        showComposer = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create First Life System")
                }
            }
        } else if (filtered.isEmpty()) {
            SanctuarySectionCard(title = "NO SYSTEMS IN THIS VIEW") {
                Text(
                    text = when (statusFilter) {
                        "needs_attention" -> "All active systems look balanced — no recovery flags right now."
                        "paused" -> "No paused systems."
                        "archived" -> "No archived systems."
                        else -> "No systems in the \"$statusFilter\" filter."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { statusFilter = "all" },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Show All Systems")
                }
            }
        }

        filtered.forEach { system ->
            val summary = summaries[system.id]
                ?: LifeSystemEngine.computeSystemStatusSummary(system, appState, today)
            val resolved = remember(system, appState.rm, appState.advancedReminders, appState.multiDayAlarms, appState.timeBlocks, appState.connectedTimeBlocks) {
                LifeSystemEngine.resolveLinkedEntitiesSummary(system, appState)
            }
            val (statusLabel, badgeColor) = resolveStatusBadge(system, summary, statusPass, statusWarn)
            val reviewDue = LifeSystemEngine.isReviewDue(system, today)
            val scheduleLabel = LifeSystemEngine.formatActiveWeekdaysSummary(system.activeWeekdays)

            SanctuarySectionCard(title = "${system.icon} ${system.name.uppercase()}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (reviewDue) {
                            Text("Review due", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = emberAccent)
                        }
                        Text(
                            text = (if (system.isVisibleToday) "On Today" else "Hidden Today") + " • $scheduleLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    system.purpose.ifBlank { "Define the purpose this system protects." },
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    "This week: ${summary.activeDaysThisWeek}/7 days • Priority: ${system.priority} • Friction (14d): ${summary.frictionCount}" +
                        if (resolved.timeBlocks.isNotEmpty()) " • ${resolved.timeBlocks.size} block(s)" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Next Action & Tiers Box
                val nextHeadline = when (summary.status) {
                    SystemComputedStatus.PAUSED -> LifeSystemEngine.formatPauseReasonLabel(system.pausedReason)
                    SystemComputedStatus.RECOVERY_AVAILABLE -> "Recovery action: ${system.recoveryAction ?: system.minimum.title}"
                    SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Next step: ${system.standard.title}"
                    SystemComputedStatus.STRETCH_AVAILABLE -> "Optional stretch: ${system.stretch?.title ?: system.standard.title}"
                    SystemComputedStatus.STANDARD_COMPLETED -> "Completed today — rhythm kept alive"
                    else -> "Next small step: ${system.minimum.title}"
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(nextHeadline, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = emberAccent)
                        Text("Minimum: ${system.minimum.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Standard: ${system.standard.title}", style = MaterialTheme.typography.bodySmall)
                        system.stretch?.let { st ->
                            Text("Optional stretch: ${st.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        system.trigger?.let { trig ->
                            Text("Anchor cue: After $trig", style = MaterialTheme.typography.labelSmall)
                        }
                        system.recoveryAction?.let { rec ->
                            Text("Recovery plan: $rec", style = MaterialTheme.typography.labelSmall, color = statusPass)
                        }
                    }
                }

                if (resolved.reminders.isNotEmpty()) {
                    Text(
                        "Reminders (read-only): " + resolved.reminders.joinToString { "${it.title} (${it.timeLabel})" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Primary execution buttons (>= 48.dp)
                if (system.status == "archived") {
                    Button(
                        onClick = { viewModel.restoreLifeSystem(system.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore System")
                    }
                } else if (system.status == "paused") {
                    Button(
                        onClick = { viewModel.resumeLifeSystem(system.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resume System")
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.executeLifeSystemAction(system.id, "minimum") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (summary.status == SystemComputedStatus.RECOVERY_AVAILABLE) "Recover" else "Do minimum",
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.executeLifeSystemAction(system.id, "standard") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Do standard", fontSize = 12.sp)
                        }
                    }
                }

                // Management & cross-screen wiring (>= 48.dp everywhere)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { detailSystemId = system.id },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Inspect", fontSize = 11.sp) }

                    OutlinedButton(
                        onClick = {
                            editingSystemId = system.id
                            showComposer = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Edit", fontSize = 11.sp) }

                    if (system.status == "active") {
                        OutlinedButton(
                            onClick = { scheduleTargetId = system.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("+ Schedule Block", fontSize = 11.sp) }

                        OutlinedButton(
                            onClick = { viewModel.toggleLifeSystemVisibleToday(system.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (system.isVisibleToday) "Hide Today" else "Pin Today", fontSize = 11.sp) }

                        OutlinedButton(
                            onClick = { pausePickerSystemId = system.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Pause", fontSize = 11.sp) }
                    }

                    IconButton(
                        onClick = {
                            if (system.status == "archived") viewModel.deleteLifeSystem(system.id)
                            else viewModel.archiveLifeSystem(system.id)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = if (system.status == "archived") "Delete ${system.name} permanently" else "Archive ${system.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    val resolvedDetail = detailSystemId?.let { id -> systems.firstOrNull { it.id == id } }
    if (resolvedDetail != null) {
        LifeSystemDetailDialog(
            system = resolvedDetail,
            summary = summaries[resolvedDetail.id],
            appState = appState,
            today = today,
            statusPass = statusPass,
            statusWarn = statusWarn,
            onDismiss = { detailSystemId = null },
            onTogglePractice = { practiceId -> viewModel.toggleHabit(practiceId) },
            onDoAction = { level -> viewModel.executeLifeSystemAction(resolvedDetail.id, level) },
            onScheduleBlock = {
                detailSystemId = null
                scheduleTargetId = resolvedDetail.id
            },
            onOpenTimeBlocking = {
                detailSystemId = null
                onOpenTimeBlocking()
            },
            onPauseWithReason = { reason ->
                viewModel.pauseLifeSystem(resolvedDetail.id, reason)
                detailSystemId = null
            },
            onResume = {
                viewModel.resumeLifeSystem(resolvedDetail.id)
                detailSystemId = null
            },
            onArchive = {
                viewModel.archiveLifeSystem(resolvedDetail.id)
                detailSystemId = null
            },
            onDelete = {
                viewModel.deleteLifeSystem(resolvedDetail.id)
                detailSystemId = null
            },
            onEdit = {
                editingSystemId = resolvedDetail.id
                detailSystemId = null
                showComposer = true
            }
        )
    }

    val resolvedPauseSystem = pausePickerSystemId?.let { id -> systems.firstOrNull { it.id == id } }
    if (resolvedPauseSystem != null) {
        PauseLifeSystemReasonDialog(
            system = resolvedPauseSystem,
            onDismiss = { pausePickerSystemId = null },
            onConfirmPause = { reason ->
                viewModel.pauseLifeSystem(resolvedPauseSystem.id, reason)
                pausePickerSystemId = null
            }
        )
    }

    val resolvedSchedule = scheduleTargetId?.let { id -> systems.firstOrNull { it.id == id } }
    if (resolvedSchedule != null) {
        ScheduleLifeSystemBlockDialog(
            system = resolvedSchedule,
            today = today,
            onDismiss = { scheduleTargetId = null },
            onSchedule = { dateStr, placement, timeOverride, mins ->
                viewModel.scheduleLifeSystemTimeBlock(resolvedSchedule.id, dateStr, placement, timeOverride, mins)
                scheduleTargetId = null
            }
        )
    }

    if (showDailyCheckIn) {
        DailySystemsCheckInDialog(
            systems = systems,
            summaries = summaries,
            checkIn = dailyCheckIn,
            isLowEnergy = isLowEnergy,
            statusPass = statusPass,
            statusWarn = statusWarn,
            onDismiss = { showDailyCheckIn = false },
            onToggleLowEnergy = { viewModel.toggleMvdMode() },
            onDoAction = { sysId, level -> viewModel.executeLifeSystemAction(sysId, level) },
            onOpenToday = {
                showDailyCheckIn = false
                onOpenToday()
            }
        )
    }

    if (showWeeklyReviewDialog) {
        WeeklySystemsReviewDialog(
            weeklyOverview = weeklyOverview,
            today = today,
            statusWarn = statusWarn,
            onDismiss = { showWeeklyReviewDialog = false },
            onRefineSystem = { sys ->
                editingSystemId = sys.id
                showWeeklyReviewDialog = false
                showComposer = true
            },
            onApplySingleReview = { sysId, prompt ->
                viewModel.recordLifeSystemReview(systemId = sysId, nextPrompt = prompt)
            },
            onCompleteSession = { wins, friction, commitments ->
                viewModel.completeWeeklySystemsReviewSession(
                    reviewedSystemIds = weeklyOverview.items.map { it.system.id },
                    winsText = wins,
                    frictionNotes = friction,
                    commitmentsText = commitments
                )
                showWeeklyReviewDialog = false
            }
        )
    }

    if (showGuideDialog) {
        LifeSystemsGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showComposer) {
        val editTarget = editingSystemId?.let { id -> systems.firstOrNull { it.id == id } }
        LifeSystemComposerDialog(
            initialSystem = editTarget,
            appState = appState,
            onDismiss = {
                showComposer = false
                editingSystemId = null
            },
            onSave = { updated ->
                viewModel.upsertLifeSystem(updated)
                showComposer = false
                editingSystemId = null
            }
        )
    }
}

private fun resolveStatusBadge(
    system: LifeSystem,
    summary: SystemStatusSummary,
    statusPass: Color,
    statusWarn: Color
): Pair<String, Color> {
    return when (summary.status) {
        SystemComputedStatus.NOT_STARTED -> "Not started" to statusWarn
        SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Minimum done" to statusPass
        SystemComputedStatus.STANDARD_COMPLETED -> "Standard done" to statusPass
        SystemComputedStatus.STRETCH_AVAILABLE -> "Stretch ready" to statusPass
        SystemComputedStatus.RECOVERY_AVAILABLE -> "Recovery ready" to statusWarn
        SystemComputedStatus.NEEDS_ADJUSTMENT -> "Needs adjustment" to statusWarn
        SystemComputedStatus.PAUSED -> LifeSystemEngine.formatPauseReasonLabel(system.pausedReason) to statusWarn
    }
}

@Composable
private fun PauseLifeSystemReasonDialog(
    system: LifeSystem,
    onDismiss: () -> Unit,
    onConfirmPause: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pause ${system.icon} ${system.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Pausing protects your history without streak penalties. Choose why you are stepping back:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LIFE_SYSTEM_PAUSE_REASONS.forEach { (id, title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { onConfirmPause(id) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleLifeSystemBlockDialog(
    system: LifeSystem,
    today: String,
    onDismiss: () -> Unit,
    onSchedule: (dateStr: String, placement: QuickPlacement, scheduledTimeOverride: String?, durationMinutes: Int) -> Unit
) {
    val tomorrow = remember(today) { DateTimeUtils.addDays(today, 1) }
    var targetDate by rememberSaveable(system.id) { mutableStateOf(today) }
    var placementId by rememberSaveable(system.id) { mutableStateOf(QuickPlacement.NEXT_FREE.name) }
    var customStartTime by rememberSaveable(system.id) {
        mutableStateOf(
            when (system.preferredTime) {
                "morning" -> "08:30"
                "afternoon" -> "14:00"
                "evening" -> "19:30"
                else -> "09:00"
            }
        )
    }
    var durationMinutes by rememberSaveable(system.id) { mutableIntStateOf(25) }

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
                Text(
                    text = "Schedule in Time Blocking",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Creates a linked block for ${system.icon} ${system.name} without altering existing alarms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Day", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetDate == today,
                        onClick = { targetDate = today },
                        label = { Text("Today") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = targetDate == tomorrow,
                        onClick = { targetDate = tomorrow },
                        label = { Text("Tomorrow") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                Text("Placement", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        QuickPlacement.NEXT_FREE to "Next Free Slot",
                        QuickPlacement.SPECIFIC_TIME to "Specific Time",
                        QuickPlacement.UNSCHEDULED to "Unscheduled Pool"
                    ).forEach { (pl, label) ->
                        FilterChip(
                            selected = placementId == pl.name,
                            onClick = { placementId = pl.name },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (placementId == QuickPlacement.SPECIFIC_TIME.name) {
                    OutlinedTextField(
                        value = customStartTime,
                        onValueChange = { customStartTime = it.take(5) },
                        label = { Text("Start time (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Duration", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val placement = runCatching { QuickPlacement.valueOf(placementId) }.getOrDefault(QuickPlacement.NEXT_FREE)
                            onSchedule(targetDate, placement, customStartTime, durationMinutes)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Schedule")
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySystemsCheckInDialog(
    systems: List<LifeSystem>,
    summaries: Map<String, SystemStatusSummary>,
    checkIn: LifeSystemEngine.DailySystemsCheckInSummary,
    isLowEnergy: Boolean,
    statusPass: Color,
    statusWarn: Color,
    onDismiss: () -> Unit,
    onToggleLowEnergy: () -> Unit,
    onDoAction: (String, String) -> Unit,
    onOpenToday: () -> Unit
) {
    val activeSystems = remember(systems) { systems.filter { it.status == "active" } }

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
                Text(
                    text = "Daily Life Systems Check-In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (checkIn.allKeptAlive) {
                        "Every scheduled system is kept alive today (${checkIn.keptAliveToday}/${checkIn.totalActiveToday})."
                    } else {
                        "${checkIn.keptAliveToday}/${checkIn.totalActiveToday} systems kept alive today • ${checkIn.remainingCount} remaining."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checkIn.allKeptAlive) statusPass else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Energy Capacity Mode", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("Focus purely on tiny minimum actions today.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = isLowEnergy, onCheckedChange = { onToggleLowEnergy() })
                    }
                }

                if (activeSystems.isEmpty()) {
                    Text("No active systems yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    activeSystems.forEach { sys ->
                        val summary = summaries[sys.id]
                        val done = summary?.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE ||
                            summary?.status == SystemComputedStatus.STANDARD_COMPLETED ||
                            summary?.status == SystemComputedStatus.STRETCH_AVAILABLE
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (done) statusPass.copy(alpha = 0.5f) else statusWarn.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sys.icon} ${sys.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (isLowEnergy) "Minimum: ${sys.minimum.title}" else "Standard: ${sys.standard.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onDoAction(sys.id, if (isLowEnergy || !done) "minimum" else "standard") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (done) "Done ✓" else "Do Min", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenToday, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Open Today")
                    }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklySystemsReviewDialog(
    weeklyOverview: com.selfcarehero.nativeapp.domain.WeeklySystemsOverview,
    today: String,
    statusWarn: Color,
    onDismiss: () -> Unit,
    onRefineSystem: (LifeSystem) -> Unit,
    onApplySingleReview: (systemId: String, nextPrompt: String) -> Unit,
    onCompleteSession: (winsText: String, frictionNotes: String, commitmentsText: String) -> Unit
) {
    var winsText by rememberSaveable(today) { mutableStateOf("") }
    var frictionNotes by rememberSaveable(today) { mutableStateOf("") }
    var commitmentsText by rememberSaveable(today) { mutableStateOf("") }
    var promptDraft by rememberSaveable(today) { mutableStateOf("") }
    var showQuestions by rememberSaveable(today) { mutableStateOf(false) }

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
                Text(
                    text = "Weekly Life Systems Review",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Avg active days: ${weeklyOverview.averageActiveDaysThisWeek}/7 • Momentum: ${weeklyOverview.systemsWithMomentumThisWeek}/${weeklyOverview.totalActiveSystems} systems • ${weeklyOverview.pausedSystemsCount} paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (weeklyOverview.systemsNeedingAdjustment.isNotEmpty()) {
                    Text("Suggested Adjustments", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = statusWarn)
                    weeklyOverview.systemsNeedingAdjustment.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, statusWarn.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${item.system.icon} ${item.system.name} (${item.summary.frictionCount} friction)", fontWeight = FontWeight.Bold)
                                Text(item.adjustmentNote, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onRefineSystem(item.system) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("Refine System", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onApplySingleReview(item.system.id, promptDraft) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("Mark Reviewed", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = winsText,
                    onValueChange = { winsText = it },
                    label = { Text("What worked smoothly this week?") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = frictionNotes,
                    onValueChange = { frictionNotes = it },
                    label = { Text("What created friction or hesitation?") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commitmentsText,
                    onValueChange = { commitmentsText = it },
                    label = { Text("One tiny adjustment for next week") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    label = { Text("Optional next weekly focus prompt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showQuestions = !showQuestions },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(if (showQuestions) "Hide 7 Reflection Questions" else "View 7 Reflection Questions")
                }

                if (showQuestions) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LifeSystemEngine.getWeeklySystemReflectionQuestions().forEachIndexed { idx, q ->
                                Text("${idx + 1}. $q", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Close")
                    }
                    Button(
                        onClick = { onCompleteSession(winsText, frictionNotes, commitmentsText) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Finish Review")
                    }
                }
            }
        }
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
    val formKey = initialSystem?.id ?: "new_life_system"
    var name by rememberSaveable(formKey) { mutableStateOf(initialSystem?.name ?: "") }
    var area by rememberSaveable(formKey) { mutableStateOf(initialSystem?.area ?: "") }
    var icon by rememberSaveable(formKey) { mutableStateOf(initialSystem?.icon ?: "⚙️") }
    var purpose by rememberSaveable(formKey) { mutableStateOf(initialSystem?.purpose ?: "") }
    var whyItMatters by rememberSaveable(formKey) { mutableStateOf(initialSystem?.whyItMatters ?: "") }
    var minTitle by rememberSaveable(formKey) { mutableStateOf(initialSystem?.minimum?.title ?: "2 minutes of small steady action") }
    var stdTitle by rememberSaveable(formKey) { mutableStateOf(initialSystem?.standard?.title ?: "15-minute focused practice") }
    var stretchTitle by rememberSaveable(formKey) { mutableStateOf(initialSystem?.stretch?.title ?: "") }
    var trigger by rememberSaveable(formKey) { mutableStateOf(initialSystem?.trigger ?: "") }
    var recoveryAction by rememberSaveable(formKey) { mutableStateOf(initialSystem?.recoveryAction ?: "") }
    var preferredTime by rememberSaveable(formKey) { mutableStateOf(initialSystem?.preferredTime ?: "anytime") }
    var reviewCadence by rememberSaveable(formKey) { mutableStateOf(initialSystem?.reviewCadence ?: "weekly") }
    var priority by rememberSaveable(formKey) { mutableStateOf(initialSystem?.priority ?: "normal") }
    var isVisibleToday by rememberSaveable(formKey) { mutableStateOf(initialSystem?.isVisibleToday ?: true) }
    var selectedWeekdays by rememberSaveable(formKey) {
        mutableStateOf(initialSystem?.activeWeekdays ?: listOf(0, 1, 2, 3, 4, 5, 6))
    }

    // Real-life condition plans
    var lowEnergyPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.lowEnergyPlan ?: "") }
    var badMoodPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.badMoodPlan ?: "") }
    var timePressurePlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.timePressurePlan ?: "") }
    var travelFallback by rememberSaveable(formKey) { mutableStateOf(initialSystem?.travelFallback ?: "") }
    var interruptionPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.interruptionPlan ?: "") }
    var emergencyPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.emergencyPlan ?: "") }
    var illnessOrPainPause by rememberSaveable(formKey) { mutableStateOf(initialSystem?.illnessOrPainPause ?: "") }

    // Links stored as saveable lists
    val availablePractices = remember(appState.nodes) { appState.nodes.filter { it.p != "0" && it.isArchived != true } }
    var selectedPracticeIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.practiceIds.orEmpty()) }
    var selectedGoalIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedGoalIds.orEmpty()) }
    var selectedRoutineIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedRoutineIds.orEmpty()) }
    var selectedBlockIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedTimeBlockIds.orEmpty()) }
    var selectedReminderIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedReminderIds.orEmpty()) }

    var showRealLifePlans by rememberSaveable(formKey) { mutableStateOf(false) }
    var showExtraLinks by rememberSaveable(formKey) { mutableStateOf(false) }
    var nameError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var minError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var stdError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }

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
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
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
                        onValueChange = {
                            name = it
                            nameError = null
                        },
                        label = { Text("System name") },
                        isError = nameError != null,
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
                if (nameError != null) {
                    Text(nameError!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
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
                    value = whyItMatters,
                    onValueChange = { whyItMatters = it },
                    label = { Text("Why this matters (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minTitle,
                    onValueChange = {
                        minTitle = it
                        minError = null
                    },
                    label = { Text("Minimum action (hard-day floor)") },
                    isError = minError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (minError != null) {
                    Text(minError!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                OutlinedTextField(
                    value = stdTitle,
                    onValueChange = {
                        stdTitle = it
                        stdError = null
                    },
                    label = { Text("Standard action (normal day)") },
                    isError = stdError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (stdError != null) {
                    Text(stdError!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("essential", "high", "normal", "low").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Preferred time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("morning", "afternoon", "evening", "anytime").forEach { t ->
                        FilterChip(
                            selected = preferredTime == t,
                            onClick = { preferredTime = t },
                            label = { Text(t.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Active days (${LifeSystemEngine.formatActiveWeekdaysSummary(selectedWeekdays)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LIFE_SYSTEM_WEEKDAYS.forEach { (dayInt, dayLabel) ->
                        val active = dayInt in selectedWeekdays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedWeekdays = if (active && selectedWeekdays.size > 1) {
                                    selectedWeekdays - dayInt
                                } else if (!active) {
                                    (selectedWeekdays + dayInt).sorted()
                                } else {
                                    selectedWeekdays
                                }
                            },
                            label = { Text(dayLabel, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Review cadence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("weekly" to "Weekly", "monthly" to "Monthly").forEach { (id, label) ->
                        FilterChip(
                            selected = reviewCadence == id,
                            onClick = { reviewCadence = id },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show on Today screen", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Switch(checked = isVisibleToday, onCheckedChange = { isVisibleToday = it })
                }

                // Link existing practice
                Text("Link existing practices (captures completion):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                availablePractices.take(12).forEach { node ->
                    val checked = node.id in selectedPracticeIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Checkbox) {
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
                    Text("Reference existing reminders (read-only):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    reminderOptions.take(6).forEach { (rid, label) ->
                        val checked = rid in selectedReminderIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Checkbox) {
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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
                        goalOpts.take(6).forEach { (gid, gTitle) ->
                            val checked = gid in selectedGoalIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Checkbox) {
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
                        appState.routines.take(6).forEach { rt ->
                            val checked = rt.id in selectedRoutineIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Checkbox) {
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Checkbox) {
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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
                            val check = LifeSystemEngine.validateLifeSystemDraft(name, minTitle, stdTitle)
                            if (!check.valid) {
                                nameError = check.nameError
                                minError = check.minError
                                stdError = check.stdError
                                return@Button
                            }
                            val now = System.currentTimeMillis()
                            val linkedList = selectedPracticeIds.distinct()
                            val nextSystem = (initialSystem ?: LifeSystem(
                                id = "sys_$now",
                                createdAt = now
                            )).copy(
                                name = name.trim(),
                                area = area.trim().takeIf { it.isNotEmpty() },
                                icon = icon.ifBlank { "⚙️" },
                                purpose = purpose.trim(),
                                whyItMatters = whyItMatters.trim().takeIf { it.isNotEmpty() },
                                practiceIds = linkedList,
                                linkedGoalIds = selectedGoalIds.distinct(),
                                linkedRoutineIds = selectedRoutineIds.distinct(),
                                linkedTimeBlockIds = selectedBlockIds.distinct(),
                                linkedReminderIds = selectedReminderIds.distinct(),
                                minimum = SystemActionLevel(
                                    level = "minimum",
                                    title = minTitle.trim(),
                                    description = initialSystem?.minimum?.description ?: "",
                                    kind = initialSystem?.minimum?.kind ?: "check",
                                    targetValue = initialSystem?.minimum?.targetValue,
                                    unit = initialSystem?.minimum?.unit,
                                    linkedPracticeIds = linkedList.takeIf { it.isNotEmpty() }
                                ),
                                standard = SystemActionLevel(
                                    level = "standard",
                                    title = stdTitle.trim(),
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
                                activeWeekdays = selectedWeekdays.sorted(),
                                reviewCadence = reviewCadence,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeSystemDetailDialog(
    system: LifeSystem,
    summary: SystemStatusSummary?,
    appState: AppState,
    today: String,
    statusPass: Color,
    statusWarn: Color,
    onDismiss: () -> Unit,
    onTogglePractice: (String) -> Unit,
    onDoAction: (String) -> Unit,
    onScheduleBlock: () -> Unit,
    onOpenTimeBlocking: () -> Unit,
    onPauseWithReason: (String) -> Unit,
    onResume: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val resolved = remember(system, appState.rm, appState.advancedReminders, appState.multiDayAlarms, appState.roadmapGoals, appState.connectedGoals, appState.routines, appState.timeBlocks, appState.connectedTimeBlocks) {
        LifeSystemEngine.resolveLinkedEntitiesSummary(system, appState)
    }
    val linkedPractices = remember(system.practiceIds, appState.nodes) {
        appState.nodes.filter { it.id in system.practiceIds && it.isArchived != true }
    }
    var showPauseReasons by rememberSaveable(system.id) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(system.id) { mutableStateOf(false) }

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
                Text(
                    "${system.icon} ${system.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                if (!system.area.isNullOrBlank()) {
                    Text("Area: ${system.area}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(system.purpose.ifBlank { "Purpose not set yet." }, style = MaterialTheme.typography.bodySmall)
                if (!system.whyItMatters.isNullOrBlank()) {
                    Text("Why it matters: ${system.whyItMatters}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                summary?.let { sum ->
                    Text(
                        "Status: ${resolveStatusBadge(system, sum, statusPass, statusWarn).first} • ${sum.activeDaysThisWeek}/7 days this week",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusPass
                    )
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Minimum: ${system.minimum.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Standard: ${system.standard.title}", style = MaterialTheme.typography.bodySmall)
                        system.stretch?.let { Text("Optional stretch: ${it.title}", style = MaterialTheme.typography.bodySmall) }
                        system.trigger?.let { Text("Trigger: After $it", style = MaterialTheme.typography.labelSmall) }
                        system.recoveryAction?.let { Text("Recovery: $it", style = MaterialTheme.typography.labelSmall, color = statusPass) }
                    }
                }

                if (system.status == "active") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { onDoAction("minimum") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Do Minimum", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onDoAction("standard") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Do Standard", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onScheduleBlock, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("+ Schedule Block", fontSize = 12.sp)
                        }
                    }
                }

                if (linkedPractices.isNotEmpty()) {
                    Text("LINKED PRACTICES TODAY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    linkedPractices.forEach { p ->
                        val done = appState.ev.any { it.n == p.id && it.d == today }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Checkbox) { onTogglePractice(p.id) },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Time blocks: " + resolved.timeBlocks.joinToString { "${it.title} (${it.subtitle})" },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = onOpenTimeBlocking, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Open", fontSize = 11.sp)
                        }
                    }
                }
                if (resolved.reminders.isNotEmpty()) {
                    Text("Reminders (read-only): " + resolved.reminders.joinToString { "${it.title} (${it.timeLabel})" }, style = MaterialTheme.typography.labelSmall)
                }

                if (showPauseReasons && system.status == "active") {
                    Text("Pause reason (zero guilt):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LIFE_SYSTEM_PAUSE_REASONS.forEach { (reasonId, title, _) ->
                        OutlinedButton(
                            onClick = { onPauseWithReason(reasonId) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(title)
                        }
                    }
                }

                if (confirmDelete) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Archive or remove ${system.name}?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("Archiving hides the system from Today while preserving XP history.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onArchive, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Archive") }
                                Button(
                                    onClick = onDelete,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Delete") }
                            }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (system.status == "paused" || system.status == "archived") {
                        OutlinedButton(onClick = onResume, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (system.status == "archived") "Restore" else "Resume")
                        }
                    } else {
                        OutlinedButton(onClick = { showPauseReasons = !showPauseReasons }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Pause")
                        }
                    }
                    OutlinedButton(onClick = { confirmDelete = !confirmDelete }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Remove")
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close")
                    }
                    Button(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Edit system")
                    }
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
            "7. Alarm & Reminder Safety" to "Systems can reference existing reminders read-only; editing or scheduling Time Blocks here never alters your active alarms."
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
                Text(
                    "Life Systems Guide",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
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
