package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import androidx.compose.foundation.selection.toggleable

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
    val style = LocalSanctuaryStyle.current
    val systems = appState.systems.orEmpty()
    val statusPass = style.ok
    val statusWarn = style.warn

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

    if (primary == null) {
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSunkenBox(
                        cornerRadius = style.controlCorner,
                        contentPadding = PaddingValues(8.dp),
                        fillMaxWidth = false
                    ) {
                        CairnMark(
                            size = 28.dp,
                            emberTopStone = true,
                            isDark = style.isDark,
                            description = "Cairn"
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Today's system",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Text(
                            text = "Nothing stacked yet. Add one small stone.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable {
                            editingSystemId = null
                            showComposer = true
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Create System",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.emberText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = "Start with one repeatable Life System so useful action stays calm on busy or low-energy days.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            CairnPrimaryButton(
                onClick = {
                    editingSystemId = null
                    showComposer = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create first Life System", style = MaterialTheme.typography.labelLarge)
            }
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
        val isMinimumFocus = appState.lowEnergyMode || appState.mvdModeEnabled == true ||
            condition == SystemConditionMode.LOW_ENERGY || condition == SystemConditionMode.TIME_PRESSURE
        val (statusLabel, badgeColor) = resolveStatusBadge(primary, summary, statusPass, statusWarn)

        val primaryActionLevel = when {
            condition != SystemConditionMode.NORMAL && summary.status != SystemComputedStatus.PAUSED -> conditionPlan.level
            summary.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "standard"
            summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> "stretch"
            summary.status == SystemComputedStatus.STANDARD_COMPLETED && primary.stretch != null -> "stretch"
            else -> "minimum"
        }
        val primaryActionLabel = when {
            summary.status == SystemComputedStatus.PAUSED -> "Resume"
            condition != SystemConditionMode.NORMAL -> when (conditionPlan.level) {
                "stretch" -> "Choose stretch"
                "standard" -> "Do standard"
                else -> "Do minimum"
            }
            summary.status == SystemComputedStatus.RECOVERY_AVAILABLE -> "Recover"
            summary.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Do standard"
            summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> "Choose stretch"
            summary.status == SystemComputedStatus.STANDARD_COMPLETED -> if (primary.stretch != null) "Choose stretch" else "Do standard"
            else -> "Do minimum"
        }
        val effectivePractice = remember(primary, primaryActionLevel, appState.nodes) {
            LifeSystemEngine.getEffectivePracticeForAction(primary, primaryActionLevel, appState.nodes)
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

        CairnCard {
            // Header row matching TodaysSystemCard.tsx
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .background(style.surfaceSunken),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(primary.icon, fontSize = 22.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Today's system",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text2
                            )
                            if (primary.priority == "essential" || primary.isVisibleToday) {
                                CairnTagBadge(text = "Priority", isEmber = true)
                            }
                            if (isMinimumFocus) {
                                CairnTagBadge(text = "Minimum focus", isEmber = true)
                            }
                        }
                        Text(
                            text = primary.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (primary.purpose.isNotBlank()) {
                            Text(
                                text = primary.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable { onOpenSystemsHub() }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "All Systems",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.emberText,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            CairnIcons.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = style.emberText
                        )
                    }
                }
            }

            // Condition selector strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Condition check",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SystemConditionMode.entries.forEach { mode ->
                        val active = condition == mode
                        CairnSelectChip(
                            label = mode.chipLabel,
                            selected = active,
                            onClick = { conditionId = mode.id },
                            isEmberHighlight = active && (mode == SystemConditionMode.LOW_ENERGY || mode == SystemConditionMode.ILLNESS || mode == SystemConditionMode.EMERGENCY)
                        )
                    }
                }
            }

            // Active action sunken card
            val boxBorder = when {
                summary.status == SystemComputedStatus.PAUSED -> style.warn.copy(alpha = 0.45f)
                summary.status == SystemComputedStatus.STRETCH_AVAILABLE -> style.ember.copy(alpha = 0.45f)
                condition != SystemConditionMode.NORMAL && conditionPlan.recommendPause -> style.warn.copy(alpha = 0.45f)
                else -> style.line
            }
            CairnSunkenBox(borderColor = boxBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = boxHeading.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (summary.status == SystemComputedStatus.STRETCH_AVAILABLE) style.emberText else style.text2
                        )
                        Text(
                            text = boxTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    CairnTagBadge(
                        text = statusLabel,
                        isEmber = summary.status == SystemComputedStatus.STRETCH_AVAILABLE,
                        tint = badgeColor,
                        background = if (badgeColor == statusPass) style.okSoft else style.warnSoft,
                        border = badgeColor.copy(alpha = 0.35f)
                    )
                }

                Text(
                    text = boxGuidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                val anchorText = primary.trigger?.let { "Anchor: $it" }
                    ?: primary.recoveryAction?.let { "Recovery cue: $it" }
                if (anchorText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(13.dp), tint = style.text2)
                        Text(
                            text = anchorText,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }

                if (linkedEntities.reminders.isNotEmpty()) {
                    val rem = linkedEntities.reminders.first()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.Bell, contentDescription = null, modifier = Modifier.size(13.dp), tint = style.text2)
                        Text(
                            text = "Reference: ${rem.title} (${rem.timeLabel.ifBlank { "scheduled" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }

                if (linkedEntities.timeBlocks.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(13.dp), tint = style.ok)
                        Text(
                            text = "Time Block: ${linkedEntities.timeBlocks.first().title} (${linkedEntities.timeBlocks.first().subtitle.ifBlank { "planned" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.ok
                        )
                    }
                }

                if (effectivePractice != null) {
                    Text(
                        text = "Completion record: ${effectivePractice.e} ${effectivePractice.n}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                } else if (summary.status != SystemComputedStatus.PAUSED && !conditionPlan.recommendPause) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.AlertTriangle, contentDescription = null, modifier = Modifier.size(13.dp), tint = style.danger)
                        Text(
                            text = "No practice linked yet — tap Edit system to link an existing practice.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.danger
                        )
                    }
                }

                val linkedFieldbookGuides = remember(appState.fieldbookGuides, primary.id) {
                    appState.fieldbookGuides.orEmpty().filter { !it.archived && primary.id in it.linkedSystemIds }
                }
                if (linkedFieldbookGuides.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        linkedFieldbookGuides.take(2).forEach { guide ->
                            CairnSecondaryButton(
                                onClick = { viewModel.openFieldbook(guide.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Use guide: ${guide.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    CairnSecondaryButton(
                        onClick = { viewModel.openFieldbook() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Use a guide from Fieldbook", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (conditionPlan.recommendPause && summary.status != SystemComputedStatus.PAUSED) {
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.pauseLifeSystem(primary.id, conditionPlan.suggestedPauseReason ?: "rest")
                            conditionId = SystemConditionMode.NORMAL.id
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (condition == SystemConditionMode.ILLNESS) "Pause cleanly · Illness/Pain" else "Pause cleanly · Emergency",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Primary action & footer matching TodaysSystemCard.tsx
            HorizontalDivider(thickness = 1.dp, color = style.line)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${summary.activeDaysThisWeek}/7",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "active this week",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }

                if (summary.status == SystemComputedStatus.PAUSED) {
                    CairnPrimaryButton(
                        onClick = { viewModel.resumeLifeSystem(primary.id) },
                        containerColor = style.ok,
                        contentColor = style.onEmber
                    ) {
                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resume", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    val useEmberFill = summary.status == SystemComputedStatus.STRETCH_AVAILABLE
                    CairnPrimaryButton(
                        onClick = { viewModel.executeLifeSystemAction(primary.id, primaryActionLevel) },
                        enabled = effectivePractice != null,
                        containerColor = if (useEmberFill) style.ember else style.primary,
                        contentColor = if (useEmberFill) style.onEmber else style.onPrimary
                    ) {
                        Icon(CairnIcons.CheckCircle2, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(primaryActionLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (summary.status != SystemComputedStatus.PAUSED && condition == SystemConditionMode.NORMAL && summary.status != SystemComputedStatus.NOT_STARTED) {
                    CairnSecondaryButton(
                        onClick = { viewModel.executeLifeSystemAction(primary.id, "minimum") },
                        enabled = effectivePractice != null,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Do minimum", style = MaterialTheme.typography.labelMedium)
                    }
                }
                CairnSecondaryButton(
                    onClick = { scheduleTargetId = primary.id },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Schedule Block", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = { onLogFriction(primary.id, primary.name) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.AlertTriangle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Review friction", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = {
                        editingSystemId = primary.id
                        showComposer = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit system", style = MaterialTheme.typography.labelMedium)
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
    val style = LocalSanctuaryStyle.current
    val systems = appState.systems.orEmpty()
    val statusPass = style.ok
    val statusWarn = style.warn
    val emberAccent = style.emberText
    val isLowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true

    var statusFilter by rememberSaveable { mutableStateOf("active") }
    var editingSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var scheduleTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var pausePickerSystemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showComposer by rememberSaveable { mutableStateOf(false) }
    var showGuideDialog by rememberSaveable { mutableStateOf(false) }
    var showDailyCheckIn by rememberSaveable { mutableStateOf(false) }
    var showWeeklyReviewDialog by rememberSaveable { mutableStateOf(false) }
    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }

    if (isStateLoading && stateLoadError == null) {
        CairnCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = style.ember)
                Text(
                    text = "Loading Life Systems...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Resolving minimum actions, fallbacks, and weekly review streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
        return
    }

    if (stateLoadError != null) {
        CairnCard(color = style.dangerSoft, borderColor = style.danger) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore Life Systems",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = style.danger,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { viewModel.retryLoadState() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    CairnSecondaryButton(
                        onClick = onOpenBackups,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Backups")
                    }
                }
            }
        }
        return
    }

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
        CairnCard(borderColor = style.danger) {
            Text(
                text = "Life Systems Recovery",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = computedBundleResult.exceptionOrNull()?.message ?: "Could not compute system metrics cleanly.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            CairnPrimaryButton(
                onClick = {
                    statusFilter = "all"
                    recoveryEpoch++
                }
            ) {
                Text("Reset View")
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

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        if (isLowEnergy) {
            CairnCard(color = style.emberSoft, borderColor = style.ember.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            color = style.text
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CairnSecondaryButton(onClick = { viewModel.exitLowEnergyMode() }) {
                        Text("Full Mode", fontSize = 12.sp)
                    }
                }
            }
        }

        SanctuarySectionCard(
            title = "Life Systems",
            subtitle = "Repeatable daily anchors that protect your floor on busy days",
            categoryKey = "systems",
            icon = CairnIcons.Layers,
            actionLabel = "+ New System",
            onAction = {
                editingSystemId = null
                showComposer = true
            }
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill(
                    label = "Active Systems",
                    value = "${systems.count { it.status == "active" }}",
                    modifier = Modifier.weight(1f),
                    categoryKey = "systems",
                    icon = CairnIcons.Layers
                )
                MetricMiniPill(
                    label = "Kept Alive Today",
                    value = "${dailyCheckIn.keptAliveToday}/${dailyCheckIn.totalActiveToday}",
                    modifier = Modifier.weight(1f),
                    categoryKey = "health",
                    icon = CairnIcons.CheckCircle2
                )
                MetricMiniPill(
                    label = "Needs Attention",
                    value = "$needsAttentionCount",
                    modifier = Modifier.weight(1f),
                    categoryKey = if (needsAttentionCount > 0) "deep-work" else "rest",
                    icon = CairnIcons.ShieldCheck
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "active" to "Active (${systems.count { it.status == "active" }})",
                    "needs_attention" to "Needs Attention ($needsAttentionCount)",
                    "all" to "All (${systems.size})",
                    "paused" to "Paused (${systems.count { it.status == "paused" }})",
                    "archived" to "Archived (${systems.count { it.status == "archived" }})"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = statusFilter == id,
                        onClick = { statusFilter = id },
                        categoryKey = when (id) {
                            "active" -> "health"
                            "needs_attention" -> "deep-work"
                            "paused" -> "rest"
                            "all" -> "systems"
                            else -> null
                        },
                        isEmberHighlight = true
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CairnSecondaryButton(onClick = { showDailyCheckIn = true }) {
                    Icon(CairnIcons.CalendarCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Daily Check-In (${dailyCheckIn.remainingCount})", fontSize = 12.sp)
                }
                CairnSecondaryButton(onClick = { showWeeklyReviewDialog = true }) {
                    Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Weekly Review (${weeklyOverview.systemsNeedingAdjustment.size})", fontSize = 12.sp)
                }
                CairnSecondaryButton(onClick = { showGuideDialog = true }) {
                    Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guide", fontSize = 12.sp)
                }
            }
        }

        if (systems.isEmpty()) {
            SanctuarySectionCard(
                title = "Build Your First Life System",
                subtitle = "Keep daily habits resilient even when energy is low",
                categoryKey = "systems",
                icon = CairnIcons.Sprout
            ) {
                Text(
                    "Create a life system with a small minimum action to keep daily habits resilient when energy is low.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnPrimaryButton(
                    onClick = {
                        editingSystemId = null
                        showComposer = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Life System")
                }
            }
        } else if (filtered.isEmpty()) {
            SanctuarySectionCard(
                title = "No Systems in This View",
                categoryKey = "rest",
                icon = CairnIcons.Compass
            ) {
                Text(
                    text = when (statusFilter) {
                        "needs_attention" -> "All active systems look balanced — no attention flags right now."
                        "paused" -> "No paused systems."
                        "archived" -> "No archived systems."
                        else -> "No systems in the \"$statusFilter\" filter."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnSecondaryButton(onClick = { statusFilter = "all" }) {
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
            val (statusLabel, _) = resolveStatusBadge(system, summary, statusPass, statusWarn)

            val actionHeading = when (summary.status) {
                SystemComputedStatus.PAUSED -> LifeSystemEngine.formatPauseReasonLabel(system.pausedReason)
                SystemComputedStatus.RECOVERY_AVAILABLE -> "Recovery Option"
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Next: Standard Version"
                SystemComputedStatus.STRETCH_AVAILABLE -> "Next: Stretch (Optional)"
                SystemComputedStatus.STANDARD_COMPLETED -> "Completed Today"
                else -> "Smallest Useful Action"
            }
            val currentActionText = when (summary.status) {
                SystemComputedStatus.PAUSED -> system.pausedNote ?: system.illnessOrPainPause ?: system.emergencyPlan ?: "System paused gently with history intact."
                SystemComputedStatus.RECOVERY_AVAILABLE -> system.recoveryAction ?: system.minimum.title
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> system.standard.title
                SystemComputedStatus.STRETCH_AVAILABLE -> system.stretch?.title ?: system.standard.title
                SystemComputedStatus.STANDARD_COMPLETED -> system.stretch?.title ?: system.standard.title
                else -> system.minimum.title
            }
            val currentActionSubtext = when (summary.status) {
                SystemComputedStatus.PAUSED -> "Resume whenever you are ready."
                SystemComputedStatus.RECOVERY_AVAILABLE -> "Low-friction recovery to keep momentum alive."
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> system.standard.description
                SystemComputedStatus.STRETCH_AVAILABLE -> system.stretch?.description ?: system.standard.description
                SystemComputedStatus.STANDARD_COMPLETED -> "Completed for today — rhythm kept alive."
                else -> system.minimum.description
            }
            val (primaryLabel, primaryLevel) = when (summary.status) {
                SystemComputedStatus.MINIMUM_KEPT_ALIVE -> "Do standard" to "standard"
                SystemComputedStatus.STRETCH_AVAILABLE -> "Do stretch" to "stretch"
                SystemComputedStatus.STANDARD_COMPLETED -> if (system.stretch != null) "Do stretch" to "stretch" else "Completed" to "standard"
                SystemComputedStatus.RECOVERY_AVAILABLE -> "Recover" to "minimum"
                else -> "Do minimum" to "minimum"
            }

            CairnCard {
                // Top Meta & Status Row (1:1 SystemCard.tsx)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("LIFE SYSTEM")
                            if (system.priority == "essential") append(" · Priority")
                            if (resolved.reminders.isNotEmpty()) append(" · Reminder ref")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = style.text2
                    )
                }

                // System Identity Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CairnSunkenBox(
                        cornerRadius = style.controlCorner,
                        contentPadding = PaddingValues(10.dp),
                        fillMaxWidth = false
                    ) {
                        Icon(
                            imageVector = CairnIcons.forEmojiOrKey(system.icon),
                            contentDescription = system.name,
                            tint = style.emberText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = system.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (system.purpose.isNotBlank()) {
                            Text(
                                text = system.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Smallest Useful Action Sunken Card
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = actionHeading,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = emberAccent
                        )
                        if (system.preferredTime.isNotBlank() && system.preferredTime != "anytime") {
                            Text(
                                text = system.preferredTime.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                    Text(
                        text = currentActionText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = style.text
                    )
                    if (!currentActionSubtext.isNullOrBlank()) {
                        Text(
                            text = currentActionSubtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    system.trigger?.takeIf { it.isNotBlank() }?.let { trig ->
                        HorizontalDivider(color = style.line)
                        Text(
                            text = "Cue: $trig",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }

                // Weekly Rhythm Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${summary.activeDaysThisWeek}/7 active days this week" +
                            if (summary.frictionCount > 0) " · ${summary.frictionCount} friction logged" else "",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = if (summary.frictionCount > 0) statusWarn else style.text2
                    )
                }

                // Primary Action + Open (matching SystemCard.tsx 2-button bar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (system.status == "archived") {
                        CairnPrimaryButton(
                            onClick = { viewModel.restoreLifeSystem(system.id) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore") }
                    } else if (system.status == "paused") {
                        CairnPrimaryButton(
                            onClick = { viewModel.resumeLifeSystem(system.id) },
                            containerColor = style.ok,
                            contentColor = style.onEmber,
                            modifier = Modifier.weight(1f)
                        ) { Text("Resume") }
                    } else {
                        CairnPrimaryButton(
                            onClick = { viewModel.executeLifeSystemAction(system.id, primaryLevel) },
                            enabled = summary.status != SystemComputedStatus.STANDARD_COMPLETED || system.stretch != null,
                            containerColor = if (primaryLevel == "stretch") style.ember else style.primary,
                            contentColor = if (primaryLevel == "stretch") style.onEmber else style.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) { Text(primaryLabel) }
                    }
                    CairnSecondaryButton(
                        onClick = { detailSystemId = system.id }
                    ) { Text("Open") }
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
    val style = LocalSanctuaryStyle.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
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
                Text(
                    text = "Pause ${system.icon} ${system.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Pausing protects your history without streak penalties. Choose why you are stepping back:",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                LIFE_SYSTEM_PAUSE_REASONS.forEach { (id, title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button) { onConfirmPause(id) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                    }
                }
                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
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
    val style = LocalSanctuaryStyle.current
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
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Schedule in Time Blocking",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Creates a linked block for ${system.icon} ${system.name} without altering existing alarms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                Text("Day", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSelectChip(
                        label = "Today",
                        selected = targetDate == today,
                        onClick = { targetDate = today },
                        isEmberHighlight = true
                    )
                    CairnSelectChip(
                        label = "Tomorrow",
                        selected = targetDate == tomorrow,
                        onClick = { targetDate = tomorrow },
                        isEmberHighlight = true
                    )
                }

                Text("Placement", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        QuickPlacement.NEXT_FREE to "Next Free Slot",
                        QuickPlacement.SPECIFIC_TIME to "Specific Time",
                        QuickPlacement.UNSCHEDULED to "Unscheduled Pool"
                    ).forEach { (pl, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = placementId == pl.name,
                            onClick = { placementId = pl.name },
                            isEmberHighlight = true
                        )
                    }
                }

                val timeFormatRegex = remember { Regex("^([01]\\d|2[0-3]):[0-5]\\d$") }
                val isStartTimeValid = placementId != QuickPlacement.SPECIFIC_TIME.name || timeFormatRegex.matches(customStartTime.trim())
                if (placementId == QuickPlacement.SPECIFIC_TIME.name) {
                    OutlinedTextField(
                        value = customStartTime,
                        onValueChange = { customStartTime = it.take(5) },
                        label = { Text("Start time (HH:mm)") },
                        isError = !isStartTimeValid,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isStartTimeValid) {
                        Text(
                            text = "Use 24-hour HH:mm format (e.g. 09:30).",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.danger
                        )
                    }
                }

                Text("Duration", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        CairnSelectChip(
                            label = "${mins}m",
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            isEmberHighlight = true
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            if (!isStartTimeValid) return@CairnPrimaryButton
                            val placement = runCatching { QuickPlacement.valueOf(placementId) }.getOrDefault(QuickPlacement.NEXT_FREE)
                            onSchedule(targetDate, placement, customStartTime.trim(), durationMinutes)
                        },
                        enabled = isStartTimeValid,
                        modifier = Modifier.weight(1f)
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
    val style = LocalSanctuaryStyle.current
    val activeSystems = remember(systems) { systems.filter { it.status == "active" } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Daily Life Systems Check-In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (checkIn.allKeptAlive) {
                        "Every scheduled system is kept alive today (${checkIn.keptAliveToday}/${checkIn.totalActiveToday})."
                    } else {
                        "${checkIn.keptAliveToday}/${checkIn.totalActiveToday} systems kept alive today • ${checkIn.remainingCount} remaining."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checkIn.allKeptAlive) statusPass else style.text2
                )

                CairnSunkenBox(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Energy Capacity Mode", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("Focus purely on tiny minimum actions today.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        CairnSwitch(
                            checked = isLowEnergy,
                            onCheckedChange = { onToggleLowEnergy() },
                            contentDescriptionLabel = "Low-Energy Capacity Mode"
                        )
                    }
                }

                if (activeSystems.isEmpty()) {
                    Text("No active systems yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    activeSystems.forEach { sys ->
                        val summary = summaries[sys.id]
                        val done = summary?.status == SystemComputedStatus.MINIMUM_KEPT_ALIVE ||
                            summary?.status == SystemComputedStatus.STANDARD_COMPLETED ||
                            summary?.status == SystemComputedStatus.STRETCH_AVAILABLE
                        CairnSunkenBox(
                            borderColor = if (done) statusPass.copy(alpha = 0.45f) else statusWarn.copy(alpha = 0.35f),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("${sys.icon} ${sys.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                    Text(
                                        if (isLowEnergy) "Minimum: ${sys.minimum.title}" else "Standard: ${sys.standard.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                                if (done) {
                                    CairnSecondaryButton(
                                        onClick = { onDoAction(sys.id, if (isLowEnergy) "minimum" else "standard") },
                                        isActive = true,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("Done", fontSize = 11.sp)
                                    }
                                } else {
                                    CairnPrimaryButton(
                                        onClick = { onDoAction(sys.id, "minimum") },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("Do Min", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onOpenToday, modifier = Modifier.weight(1f)) {
                        Text("Open Today")
                    }
                    CairnPrimaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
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
    val style = LocalSanctuaryStyle.current
    var winsText by rememberSaveable(today) { mutableStateOf("") }
    var frictionNotes by rememberSaveable(today) { mutableStateOf("") }
    var commitmentsText by rememberSaveable(today) { mutableStateOf("") }
    var promptDraft by rememberSaveable(today) { mutableStateOf("") }
    var showQuestions by rememberSaveable(today) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Weekly Life Systems Review",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Avg active days: ${weeklyOverview.averageActiveDaysThisWeek}/7 • Momentum: ${weeklyOverview.systemsWithMomentumThisWeek}/${weeklyOverview.totalActiveSystems} systems • ${weeklyOverview.pausedSystemsCount} paused",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.emberText
                )

                if (weeklyOverview.systemsNeedingAdjustment.isNotEmpty()) {
                    Text("Suggested Adjustments", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = statusWarn)
                    weeklyOverview.systemsNeedingAdjustment.forEach { item ->
                        CairnSunkenBox(
                            borderColor = statusWarn.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                "${item.system.icon} ${item.system.name} (${item.summary.frictionCount} friction)",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            Text(item.adjustmentNote, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnSecondaryButton(
                                    onClick = { onRefineSystem(item.system) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Refine System", fontSize = 11.sp)
                                }
                                CairnSecondaryButton(
                                    onClick = { onApplySingleReview(item.system.id, promptDraft) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Mark Reviewed", fontSize = 11.sp)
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

                CairnSecondaryButton(
                    onClick = { showQuestions = !showQuestions },
                    isActive = showQuestions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showQuestions) "Hide 7 Reflection Questions" else "View 7 Reflection Questions")
                }

                if (showQuestions) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        LifeSystemEngine.getWeeklySystemReflectionQuestions().forEachIndexed { idx, q ->
                            Text("${idx + 1}. $q", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Close")
                    }
                    CairnPrimaryButton(
                        onClick = { onCompleteSession(winsText, frictionNotes, commitmentsText) },
                        modifier = Modifier.weight(1f)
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
    val style = LocalSanctuaryStyle.current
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

    var lowEnergyPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.lowEnergyPlan ?: "") }
    var badMoodPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.badMoodPlan ?: "") }
    var timePressurePlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.timePressurePlan ?: "") }
    var travelFallback by rememberSaveable(formKey) { mutableStateOf(initialSystem?.travelFallback ?: "") }
    var interruptionPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.interruptionPlan ?: "") }
    var emergencyPlan by rememberSaveable(formKey) { mutableStateOf(initialSystem?.emergencyPlan ?: "") }
    var illnessOrPainPause by rememberSaveable(formKey) { mutableStateOf(initialSystem?.illnessOrPainPause ?: "") }

    val availablePractices = remember(appState.nodes) { appState.nodes.filter { it.p != "0" && it.isArchived != true } }
    var selectedPracticeIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.practiceIds.orEmpty()) }
    var selectedGoalIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedGoalIds.orEmpty()) }
    var selectedRoutineIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedRoutineIds.orEmpty()) }
    var selectedBlockIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedTimeBlockIds.orEmpty()) }
    var selectedReminderIds by rememberSaveable(formKey) { mutableStateOf(initialSystem?.linkedReminderIds.orEmpty()) }

    var showRealLifePlans by rememberSaveable(formKey) { mutableStateOf(false) }
    var showExtraLinks by rememberSaveable(formKey) { mutableStateOf(false) }
    var showAllPractices by rememberSaveable(formKey) { mutableStateOf(false) }
    var showAllReminders by rememberSaveable(formKey) { mutableStateOf(false) }
    var nameError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var minError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var stdError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initialSystem == null) "Compose Life System" else "Edit ${initialSystem.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = icon,
                        onValueChange = { icon = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.width(84.dp)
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
                        modifier = Modifier.weight(1f)
                    )
                }
                nameError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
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
                minError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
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
                stdError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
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
                    CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.35f), contentPadding = PaddingValues(10.dp)) {
                        Text(
                            "Implementation intention: After ${trigger.trim()}, I will do ${minTitle.trim()}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.emberText
                        )
                    }
                }
                OutlinedTextField(
                    value = recoveryAction,
                    onValueChange = { recoveryAction = it },
                    label = { Text("Recovery action if cue is missed") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("essential", "high", "normal", "low").forEach { p ->
                        CairnSelectChip(
                            label = p.replaceFirstChar { it.uppercase() },
                            selected = priority == p,
                            onClick = { priority = p },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Preferred time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("morning", "afternoon", "evening", "anytime").forEach { t ->
                        CairnSelectChip(
                            label = t.replaceFirstChar { it.uppercase() },
                            selected = preferredTime == t,
                            onClick = { preferredTime = t },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Active days (${LifeSystemEngine.formatActiveWeekdaysSummary(selectedWeekdays)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LIFE_SYSTEM_WEEKDAYS.forEach { (dayInt, dayLabel) ->
                        val active = dayInt in selectedWeekdays
                        CairnSelectChip(
                            label = dayLabel,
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
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Review cadence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("weekly" to "Weekly", "monthly" to "Monthly").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = reviewCadence == id,
                            onClick = { reviewCadence = id },
                            isEmberHighlight = true
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show on Today screen", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    CairnSwitch(
                        checked = isVisibleToday,
                        onCheckedChange = { isVisibleToday = it },
                        contentDescriptionLabel = "Show on Today screen"
                    )
                }

                Text("Link existing practices (captures completion):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                val visiblePractices = if (showAllPractices) availablePractices else availablePractices.take(12)
                visiblePractices.forEach { node ->
                    val checked = node.id in selectedPracticeIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { isChecked ->
                                    selectedPracticeIds = if (isChecked) selectedPracticeIds - node.id else selectedPracticeIds + node.id
                                }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = style.ember,
                                checkmarkColor = style.onEmber,
                                uncheckedColor = style.text3
                            )
                        )
                        Text("${node.e} ${node.n}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                    }
                }
                if (availablePractices.size > 12) {
                    CairnSecondaryButton(
                        onClick = { showAllPractices = !showAllPractices },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(if (showAllPractices) "Show fewer practices" else "Show all ${availablePractices.size} practices", style = MaterialTheme.typography.labelSmall)
                    }
                }

                val reminderOptions = remember(appState.rm, appState.multiDayAlarms) {
                    appState.rm.map { it.id to "${it.n} (${it.tm})" } +
                        appState.multiDayAlarms.orEmpty().map { it.id to "${it.label} (${it.times.firstOrNull() ?: ""})" }
                }
                if (reminderOptions.isNotEmpty()) {
                    Text("Reference existing reminders (read-only):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    val visibleReminders = if (showAllReminders) reminderOptions else reminderOptions.take(6)
                    visibleReminders.forEach { (rid, label) ->
                        val checked = rid in selectedReminderIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = checked,
                                    role = Role.Checkbox,
                                    onValueChange = { isChecked ->
                                        selectedReminderIds = if (isChecked) selectedReminderIds - rid else selectedReminderIds + rid
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = style.ember,
                                    checkmarkColor = style.onEmber,
                                    uncheckedColor = style.text3
                                )
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                        }
                    }
                    if (reminderOptions.size > 6) {
                        CairnSecondaryButton(
                            onClick = { showAllReminders = !showAllReminders },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (showAllReminders) "Show fewer reminders" else "Show all ${reminderOptions.size} reminders", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = { showExtraLinks = !showExtraLinks },
                    isActive = showExtraLinks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showExtraLinks) "Hide goals, routines & time block links" else "Link goals, routines & time blocks")
                }

                if (showExtraLinks) {
                    val goalOpts = remember(appState.connectedGoals, appState.roadmapGoals) {
                        (appState.connectedGoals.orEmpty().map { it.id to it.title } +
                            appState.roadmapGoals.map { it.id to it.title }).distinctBy { it.first }
                    }
                    if (goalOpts.isNotEmpty()) {
                        Text("Goals:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                        goalOpts.take(12).forEach { (gid, gTitle) ->
                            val checked = gid in selectedGoalIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { isChecked ->
                                            selectedGoalIds = if (isChecked) selectedGoalIds - gid else selectedGoalIds + gid
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = style.ember, checkmarkColor = style.onEmber, uncheckedColor = style.text3)
                                )
                                Text(gTitle, style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (appState.routines.isNotEmpty()) {
                        Text("Routines:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                        appState.routines.take(12).forEach { rt ->
                            val checked = rt.id in selectedRoutineIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { isChecked ->
                                            selectedRoutineIds = if (isChecked) selectedRoutineIds - rt.id else selectedRoutineIds + rt.id
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = style.ember, checkmarkColor = style.onEmber, uncheckedColor = style.text3)
                                )
                                Text("${rt.icon} ${rt.name}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    val blockOpts = remember(appState.timeBlocks) { appState.timeBlocks.orEmpty().take(12) }
                    if (blockOpts.isNotEmpty()) {
                        Text("Time Blocks:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                        blockOpts.forEach { tb ->
                            val checked = tb.id in selectedBlockIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { isChecked ->
                                            selectedBlockIds = if (isChecked) selectedBlockIds - tb.id else selectedBlockIds + tb.id
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = style.ember, checkmarkColor = style.onEmber, uncheckedColor = style.text3)
                                )
                                Text("${tb.scheduledTime.ifBlank { tb.date }} ${tb.title}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = { showRealLifePlans = !showRealLifePlans },
                    isActive = showRealLifePlans,
                    modifier = Modifier.fillMaxWidth()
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

                HorizontalDivider(color = style.line)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            val check = LifeSystemEngine.validateLifeSystemDraft(name, minTitle, stdTitle)
                            if (!check.valid) {
                                nameError = check.nameError
                                minError = check.minError
                                stdError = check.stdError
                                return@CairnPrimaryButton
                            }
                            val now = System.currentTimeMillis()
                            val linkedList = selectedPracticeIds.distinct()
                            val nextSystem = (initialSystem ?: LifeSystem(
                                id = DateTimeUtils.nextUniqueId("sys", now),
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
                        modifier = Modifier.weight(1f)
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
    val style = LocalSanctuaryStyle.current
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
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${system.icon} ${system.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                if (!system.area.isNullOrBlank()) {
                    CairnTagBadge(text = "Area: ${system.area}", isEmber = true)
                }
                Text(system.purpose.ifBlank { "Purpose not set yet." }, style = MaterialTheme.typography.bodySmall, color = style.text)
                if (!system.whyItMatters.isNullOrBlank()) {
                    Text("Why it matters: ${system.whyItMatters}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                summary?.let { sum ->
                    Text(
                        "Status: ${resolveStatusBadge(system, sum, statusPass, statusWarn).first} • ${sum.activeDaysThisWeek}/7 days this week",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = statusPass
                    )
                }

                CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                    Text("Minimum: ${system.minimum.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text("Standard: ${system.standard.title}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    system.stretch?.let { Text("Optional stretch: ${it.title}", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    system.trigger?.let { Text("Trigger: After $it", style = MaterialTheme.typography.labelSmall, color = style.text2) }
                    system.recoveryAction?.let { Text("Recovery: $it", style = MaterialTheme.typography.labelSmall, color = statusPass) }
                }

                if (system.status == "active") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnPrimaryButton(onClick = { onDoAction("minimum") }) {
                            Text("Do Minimum", fontSize = 12.sp)
                        }
                        CairnSecondaryButton(onClick = { onDoAction("standard") }) {
                            Text("Do Standard", fontSize = 12.sp)
                        }
                        CairnSecondaryButton(onClick = onScheduleBlock) {
                            Text("+ Schedule Block", fontSize = 12.sp)
                        }
                    }
                }

                if (linkedPractices.isNotEmpty()) {
                    Text("Linked practices today", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    linkedPractices.forEach { p ->
                        val done = appState.ev.any { it.n == p.id && it.d == today }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(value = done, role = Role.Checkbox, onValueChange = { onTogglePractice(p.id) }),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${p.e} ${p.n}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                            Checkbox(
                                checked = done,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = style.ember, checkmarkColor = style.onEmber, uncheckedColor = style.text3)
                            )
                        }
                    }
                }

                if (resolved.goals.isNotEmpty()) {
                    Text("Goals: " + resolved.goals.joinToString { it.title }, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                if (resolved.routines.isNotEmpty()) {
                    Text("Routines: " + resolved.routines.joinToString { it.title }, style = MaterialTheme.typography.labelSmall, color = style.text2)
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
                            color = style.text2,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        CairnSecondaryButton(onClick = onOpenTimeBlocking) {
                            Text("Open", fontSize = 11.sp)
                        }
                    }
                }
                if (resolved.reminders.isNotEmpty()) {
                    Text("Reminders (read-only): " + resolved.reminders.joinToString { "${it.title} (${it.timeLabel})" }, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                if (showPauseReasons && system.status == "active") {
                    Text("Pause reason (zero guilt):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                    LIFE_SYSTEM_PAUSE_REASONS.forEach { (reasonId, title, _) ->
                        CairnSecondaryButton(
                            onClick = { onPauseWithReason(reasonId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(title)
                        }
                    }
                }

                if (confirmDelete) {
                    CairnCard(color = style.dangerSoft, borderColor = style.danger, contentPadding = PaddingValues(12.dp)) {
                        Text("Archive or remove ${system.name}?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = style.danger)
                        Text("Archiving hides the system from Today while preserving XP history.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnSecondaryButton(onClick = onArchive, modifier = Modifier.weight(1f)) { Text("Archive") }
                            CairnPrimaryButton(
                                onClick = onDelete,
                                containerColor = style.danger,
                                contentColor = style.onPrimary,
                                modifier = Modifier.weight(1f)
                            ) { Text("Delete") }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (system.status == "paused" || system.status == "archived") {
                        CairnSecondaryButton(onClick = onResume) {
                            Text(if (system.status == "archived") "Restore" else "Resume")
                        }
                    } else {
                        CairnSecondaryButton(onClick = { showPauseReasons = !showPauseReasons }, isActive = showPauseReasons) {
                            Text("Pause")
                        }
                    }
                    CairnSecondaryButton(onClick = { confirmDelete = !confirmDelete }, isActive = confirmDelete) {
                        Text("Remove")
                    }
                    CairnSecondaryButton(onClick = onDismiss) {
                        Text("Close")
                    }
                    CairnPrimaryButton(onClick = onEdit) {
                        Text("Edit system")
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeSystemsGuideDialog(onDismiss: () -> Unit) {
    val style = LocalSanctuaryStyle.current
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
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Life Systems Guide",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    "Educational reference — never alters your reminders, alarms, or history.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                lessons.forEach { (title, body) ->
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                }
                CairnPrimaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Close Guide") }
            }
        }
    }
}
