package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CrossAppBlockIdea
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.HorizonPlanState
import com.selfcarehero.nativeapp.domain.HorizonRowKind
import com.selfcarehero.nativeapp.domain.HorizonTimelineRow
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UnifiedAgendaRow
import com.selfcarehero.nativeapp.domain.UnifiedAgendaState
import com.selfcarehero.nativeapp.domain.UnifiedNextStepActionKind
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Option D — "Unified Agenda" for Time Blocking Now.
 * Single calm flow: Header + Low Energy toggle, context-aware Next Best Step card,
 * compact In Progress strip, Morning / Afternoon / Evening agenda, and Quick Add.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedAgendaNowContent(
    state: UnifiedAgendaState,
    todayStr: String,
    nowMinutes: Int,
    startHour: Int,
    endHour: Int,
    onToggleLowEnergy: () -> Unit,
    onJumpToToday: () -> Unit,
    onStartBlock: (String) -> Unit,
    onPauseBlock: (String) -> Unit,
    onResumeBlock: (String) -> Unit,
    onToggleComplete: (String) -> Unit,
    onRescheduleBlock: (String, RescheduleTarget) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onOpenFullTimer: () -> Unit,
    onQuickCreate: (QuickCreateBlockInput) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onOpenCreateModal: () -> Unit,
    onOpenPastLog: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenFieldbookGuide: ((guideId: String, blockId: String) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val calmAmber = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
    var moveTargetBlock by remember { mutableStateOf<TimeBlockTask?>(null) }
    var showQuickAddDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Calm Header: Today + date + Low energy toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isToday) "Today" else DateTimeUtils.getDayLabel(state.dateStr),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.formattedDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.text2
                    )
                    if (!state.isToday) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable(role = Role.Button) { onJumpToToday() }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Back to Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.emberText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (state.lowEnergyMode) style.emberSoft else style.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.lowEnergyMode) style.ember.copy(alpha = 0.65f) else style.lineStrong
                ),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onToggleLowEnergy() }
                    .semantics {
                        role = Role.Switch
                        selected = state.lowEnergyMode
                        contentDescription = if (state.lowEnergyMode) "Low energy mode on" else "Low energy mode off"
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.Moon,
                        contentDescription = null,
                        tint = if (state.lowEnergyMode) style.emberText else style.text2,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Low energy",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.lowEnergyMode) style.emberText else style.text,
                        fontWeight = if (state.lowEnergyMode) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        // 2. Context-aware "Next best step" ember focal card
        val step = state.nextBestStep
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.emberSoft,
            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.48f)),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(style.ember.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.lowEnergyMode) CairnIcons.Wind else CairnIcons.Flame,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "Next best step",
                            style = MaterialTheme.typography.labelLarge,
                            color = style.emberText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = step.reasonLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.text2
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = {
                            when (step.actionKind) {
                                UnifiedNextStepActionKind.START_BLOCK -> {
                                    step.targetBlock?.let { blk ->
                                        onStartBlock(blk.id)
                                        onStartFocus(blk)
                                    } ?: run { showQuickAddDialog = true }
                                }
                                UnifiedNextStepActionKind.RESUME_TIMER -> {
                                    onResumeTimer()
                                    onOpenFullTimer()
                                }
                                UnifiedNextStepActionKind.START_LOW_ENERGY_RESET -> {
                                    onQuickCreate(
                                        QuickCreateBlockInput(
                                            title = step.title,
                                            date = state.dateStr,
                                            durationMinutes = step.durationMinutes,
                                            placement = QuickPlacement.NOW,
                                            category = "recovery",
                                            energy = "low"
                                        )
                                    )
                                }
                                UnifiedNextStepActionKind.SCHEDULE_UNSCHEDULED -> {
                                    step.targetBlock?.let { blk ->
                                        onRescheduleBlock(
                                            blk.id,
                                            RescheduleTarget.NextFree(
                                                dateStr = state.dateStr,
                                                nowMinutes = nowMinutes,
                                                todayStr = todayStr,
                                                startHour = startHour,
                                                endHour = endHour
                                            )
                                        )
                                        onStartBlock(blk.id)
                                    } ?: run { showQuickAddDialog = true }
                                }
                                UnifiedNextStepActionKind.OPEN_QUICK_ADD -> {
                                    showQuickAddDialog = true
                                }
                            }
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (step.actionKind == UnifiedNextStepActionKind.OPEN_QUICK_ADD) CairnIcons.Plus else CairnIcons.Play,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(step.primaryLabel, style = MaterialTheme.typography.labelLarge)
                    }

                    CairnSecondaryButton(
                        onClick = {
                            if (step.canMove && step.targetBlock != null) {
                                moveTargetBlock = step.targetBlock
                            } else {
                                onOpenPlan()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (step.canMove) CairnIcons.Calendar else CairnIcons.Compass,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(step.secondaryLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3. Compact "In progress" strip (shown whenever a real timer or block is active)
        state.inProgress?.let { active ->
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, style.lineStrong, CircleShape)
                            .clickable {
                                if (active.isTimerBacked) {
                                    if (active.isPaused) onResumeTimer() else onPauseTimer()
                                } else if (active.blockId != null) {
                                    if (active.isPaused) onResumeBlock(active.blockId) else onPauseBlock(active.blockId)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (active.isPaused) CairnIcons.Play else CairnIcons.Pause,
                            contentDescription = if (active.isPaused) "Resume" else "Pause",
                            tint = style.text,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (active.isPaused) "Paused · ${active.title}" else "In progress",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (active.isPaused) active.durationSummary else "${active.title} · ${active.durationSummary}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable {
                                    if (active.isTimerBacked) {
                                        if (active.isPaused) onResumeTimer() else onPauseTimer()
                                    } else if (active.blockId != null) {
                                        if (active.isPaused) onResumeBlock(active.blockId) else onPauseBlock(active.blockId)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (active.isPaused) CairnIcons.Play else CairnIcons.Pause,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (active.isPaused) "Resume" else "Pause",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable { onOpenFullTimer() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = CairnIcons.Target,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Focus",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                        }
                    }
                }
            }
        }

        // 4. Morning / Afternoon / Evening Unified Agenda
        if (state.sections.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Your schedule is open",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Add a single realistic stone below or switch to Plan to place blocks along your energy horizon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        } else {
            state.sections.forEach { section ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2,
                            modifier = Modifier.semantics { heading() }
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = style.line
                        )
                        Text(
                            text = section.summaryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text3
                        )
                    }

                    section.rows.forEach { row ->
                        UnifiedAgendaBlockRow(
                            row = row,
                            calmAmber = calmAmber,
                            onToggleComplete = { onToggleComplete(row.block.id) },
                            onStartOrFocus = {
                                onStartBlock(row.block.id)
                                onStartFocus(row.block)
                            },
                            onMove = { moveTargetBlock = row.block },
                            onEdit = { onEditBlock(row.block) },
                            onOpenFieldbookGuide = onOpenFieldbookGuide
                        )
                    }
                }
            }
        }

        // 5. Full-width Quick Add + quiet Past Log link
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(style.cardCorner))
                .clickable { showQuickAddDialog = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CairnIcons.Plus,
                    contentDescription = null,
                    tint = style.text2,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Quick add",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.totalScheduledCount > 0) {
                    "${state.completedCount} of ${state.totalScheduledCount} done"
                } else {
                    "No blocks scheduled yet"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text3
            )
            Text(
                text = "Log past time",
                style = MaterialTheme.typography.labelMedium,
                color = style.text2,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable { onOpenPastLog() }
                    .padding(horizontal = 8.dp, vertical = 14.dp)
            )
        }
    }

    moveTargetBlock?.let { target ->
        MoveBlockRescheduleDialog(
            block = target,
            dateStr = state.dateStr,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            startHour = startHour,
            endHour = endHour,
            onDismiss = { moveTargetBlock = null },
            onSelectTarget = { rescheduleTarget ->
                onRescheduleBlock(target.id, rescheduleTarget)
                moveTargetBlock = null
            },
            onOpenFullEdit = {
                moveTargetBlock = null
                onEditBlock(target)
            }
        )
    }

    if (showQuickAddDialog) {
        QuickAddAgendaDialog(
            defaultDate = state.dateStr,
            onDismiss = { showQuickAddDialog = false },
            onSubmit = { input ->
                onQuickCreate(input)
                showQuickAddDialog = false
            },
            onOpenFullForm = {
                showQuickAddDialog = false
                onOpenCreateModal()
            }
        )
    }
}

@Composable
private fun UnifiedAgendaBlockRow(
    row: UnifiedAgendaRow,
    calmAmber: androidx.compose.ui.graphics.Color,
    onToggleComplete: () -> Unit,
    onStartOrFocus: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onOpenFieldbookGuide: ((guideId: String, blockId: String) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val rowSurface = if (row.isNow) style.surfaceRaised else style.surface

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = rowSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (row.isNow) style.ember.copy(alpha = 0.42f) else style.line
        ),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = row.displayTime,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CairnMonoFamily),
                color = if (row.isNow) style.emberText else style.text2,
                fontWeight = if (row.isNow) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.width(46.dp)
            )

            // Completion checkbox or live Now dot (48dp touch target)
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 40.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable { onToggleComplete() }
                    .semantics {
                        role = Role.Checkbox
                        selected = row.isDone
                        contentDescription = if (row.isDone) "Mark ${row.block.title} incomplete" else "Mark ${row.block.title} done"
                    },
                contentAlignment = Alignment.Center
            ) {
                if (row.isNow && !row.isDone) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(style.ember)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (row.isDone) style.surfaceSunken else style.surface)
                            .border(
                                width = 1.5.dp,
                                color = if (row.isDone) style.text2 else style.lineStrong,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (row.isDone) {
                            Icon(
                                imageVector = CairnIcons.Check,
                                contentDescription = null,
                                tint = style.text,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(row.block),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (row.isNow) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (row.isDone) style.text2 else style.text,
                    textDecoration = if (row.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = row.durationLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                    if (row.isMissedCalm && !row.isDone) {
                        Text(
                            text = "· open to move",
                            style = MaterialTheme.typography.labelSmall,
                            color = calmAmber
                        )
                    } else if (row.isPaused && !row.isDone) {
                        Text(
                            text = "· paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = calmAmber
                        )
                    }
                }
            }

            if (row.block.linkedEntityType == "fieldbook" && !row.block.linkedEntityId.isNullOrBlank() && onOpenFieldbookGuide != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = style.emberSoft,
                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.55f)),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenFieldbookGuide(row.block.linkedEntityId, row.block.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.BookOpen,
                            contentDescription = "Open step guide",
                            tint = style.emberText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Steps",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.emberText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            when {
                row.isDone -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = style.surfaceSunken,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.text3,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                row.isNow -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = style.emberSoft,
                            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.7f)),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onStartOrFocus() }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.emberText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(
                            onClick = onMove,
                            modifier = Modifier.sizeIn(minWidth = 40.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.ChevronDown,
                                contentDescription = "Move ${row.block.title}",
                                tint = style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.lineStrong),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onMove() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Calendar,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Move",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.text
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Option B — "Horizon" for Time Blocking Plan.
 * Restrained Morning-Afternoon-Evening circadian horizon arc aligned directly above
 * the scrollable timeline spine with Focus blocks, Breaks, Open time slots, Find open time, and Flexible tasks.
 */
@Composable
fun HorizonPlanContent(
    horizon: HorizonPlanState,
    todayStr: String,
    tomorrowStr: String,
    nowMinutes: Int,
    allTasks: List<TimeBlockTask>,
    onSelectDate: (String) -> Unit,
    onJumpToNow: () -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onCreateAtSlot: (String) -> Unit,
    onQuickCreateFlexible: (String, Int) -> Unit,
    onPlaceFlexibleInNextSlot: (String) -> Unit,
    onCopyDayPlan: (String, String) -> Unit,
    onOpenSplitRange: () -> Unit,
    onOpenSettings: () -> Unit,
    crossAppIdeas: List<CrossAppBlockIdea> = emptyList(),
    onScheduleCrossAppIdea: (CrossAppBlockIdea) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var showFindTimeSheet by rememberSaveable { mutableStateOf(false) }
    var showFlexibleSheet by rememberSaveable { mutableStateOf(false) }
    var showMoreTools by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header: Plan your day + date + Today | Tomorrow toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Plan your day",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = horizon.formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    IconButton(
                        onClick = { onSelectDate(DateTimeUtils.addDays(horizon.selectedDate, -1)) },
                        modifier = Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    ) {
                        Icon(CairnIcons.ChevronLeft, contentDescription = "Previous day", tint = style.text3, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onSelectDate(DateTimeUtils.addDays(horizon.selectedDate, 1)) },
                        modifier = Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    ) {
                        Icon(CairnIcons.ChevronRight, contentDescription = "Next day", tint = style.text3, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Compact Today | Tomorrow segmented control
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = style.surfaceSunken,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    HorizonDaySegmentButton(
                        label = "Today",
                        selected = horizon.isToday,
                        onClick = { onSelectDate(todayStr) }
                    )
                    HorizonDaySegmentButton(
                        label = "Tomorrow",
                        selected = horizon.isTomorrow,
                        onClick = { onSelectDate(tomorrowStr) }
                    )
                }
            }
        }

        // 2. Restrained secondary Circadian Energy Horizon Band
        HorizonEnergyArcBand(horizon = horizon)

        // 3. Primary Scrollable Timeline Spine
        Column(modifier = Modifier.fillMaxWidth()) {
            horizon.rows.forEachIndexed { idx, row ->
                HorizonTimelineSpineRow(
                    row = row,
                    isFirst = idx == 0,
                    isLast = idx == horizon.rows.lastIndex,
                    onTapBlock = { blk -> onEditBlock(blk) },
                    onTapOpenSlot = { start24 -> onCreateAtSlot(start24) },
                    onTapNowAction = {
                        if (row.block != null) {
                            onStartFocus(row.block)
                        } else {
                            onJumpToNow()
                        }
                    }
                )
            }
        }

        // 4. Bottom Action Cards: Find open time & Flexible
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Card row 1: Find open time
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { showFindTimeSheet = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.Calendar,
                        contentDescription = null,
                        tint = style.text2,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Find open time",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        val slotSubtitle = horizon.nextRecommendedOpenSlot?.let { slot ->
                            "Next open: ${slot.startTime}–${slot.endTime} · ${horizon.openSlotCount} slots"
                        } ?: "Locate available slots for your tasks"
                        Text(
                            text = slotSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = style.surfaceRaised,
                        border = BorderStroke(1.dp, style.lineStrong),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFindTimeSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Target,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Find time",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.text
                            )
                        }
                    }
                }

                HorizontalDivider(color = style.line)

                // Card row 2: Flexible tasks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { showFlexibleSheet = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.Layers,
                        contentDescription = null,
                        tint = style.text2,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Flexible",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = if (horizon.flexibleTasks.isEmpty()) {
                                "Unscheduled tasks and ideas"
                            } else {
                                "${horizon.flexibleTasks.size} unscheduled task(s) ready to place"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    Icon(
                        imageVector = CairnIcons.ChevronRight,
                        contentDescription = "Open flexible tasks",
                        tint = style.text2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 5. Quiet expandable utilities (Copy day, Split range, Window settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Circadian fit · ${horizon.circadianFitPercent}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text3
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button) { showMoreTools = !showMoreTools }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (showMoreTools) "Hide planning tools" else "Planning tools",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.text2
                )
            }
        }

        if (showMoreTools) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = { onCopyDayPlan(horizon.selectedDate, DateTimeUtils.addDays(horizon.selectedDate, 1)) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) { Text("Copy -> Tomorrow", style = MaterialTheme.typography.labelSmall) }
                CairnSecondaryButton(
                    onClick = onOpenSplitRange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) { Text("Split range", style = MaterialTheme.typography.labelSmall) }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(CairnIcons.SlidersHorizontal, contentDescription = "Schedule settings", tint = style.text2, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showFindTimeSheet) {
        FindOpenTimeSheetDialog(
            selectedDate = horizon.selectedDate,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            startHour = horizon.startHour,
            endHour = horizon.endHour,
            allTasks = allTasks,
            onDismiss = { showFindTimeSheet = false },
            onPickSlot = { slotStart ->
                showFindTimeSheet = false
                onCreateAtSlot(slotStart)
            }
        )
    }

    if (showFlexibleSheet) {
        FlexibleTasksSheetDialog(
            flexibleTasks = horizon.flexibleTasks,
            onDismiss = { showFlexibleSheet = false },
            onPlaceTask = { taskId ->
                onPlaceFlexibleInNextSlot(taskId)
            },
            onEditTask = { blk ->
                showFlexibleSheet = false
                onEditBlock(blk)
            },
            onAddFlexible = { title, mins ->
                onQuickCreateFlexible(title, mins)
            },
            crossAppIdeas = crossAppIdeas,
            onScheduleIdea = { idea ->
                onScheduleCrossAppIdea(idea)
                showFlexibleSheet = false
            }
        )
    }
}

@Composable
private fun HorizonDaySegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) style.surfaceRaised else style.surfaceSunken,
        tonalElevation = 0.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable { onClick() }
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) style.text else style.text2
            )
            if (selected) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(2.dp)
                        .background(style.ember, RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

@Composable
private fun HorizonEnergyArcBand(horizon: HorizonPlanState) {
    val style = LocalSanctuaryStyle.current
    val curvePath = remember { Path() }
    val fillPath = remember { Path() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Morning, Afternoon, and Evening circadian energy horizon. Circadian fit ${horizon.circadianFitPercent} percent."
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Morning",
                style = MaterialTheme.typography.labelMedium,
                color = if (horizon.activePhaseLabel == "Morning") style.text else style.text3,
                fontWeight = if (horizon.activePhaseLabel == "Morning") FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = "Afternoon",
                style = MaterialTheme.typography.labelMedium,
                color = if (horizon.activePhaseLabel == "Afternoon") style.text else style.text3,
                fontWeight = if (horizon.activePhaseLabel == "Afternoon") FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = "Evening",
                style = MaterialTheme.typography.labelMedium,
                color = if (horizon.activePhaseLabel == "Evening") style.text else style.text3,
                fontWeight = if (horizon.activePhaseLabel == "Evening") FontWeight.SemiBold else FontWeight.Normal
            )
        }

        val lineColor = style.text3.copy(alpha = 0.72f)
        val fillTopColor = style.text3.copy(alpha = 0.16f)
        val fillBottomColor = style.bg.copy(alpha = 0f)
        val emberColor = style.ember
        val dividerColor = style.line

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val w = size.width
            val h = size.height
            val topPad = 8.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val usableH = (h - topPad - bottomPad).coerceAtLeast(12f)
            val pts = horizon.curvePoints
            if (pts.size < 2) return@Canvas

            curvePath.reset()
            fillPath.reset()

            val coords = pts.map { pt ->
                Offset(
                    x = pt.normalizedX * w,
                    y = topPad + (1f - pt.energyLevel) * usableH
                )
            }

            curvePath.moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val cx = (p0.x + p1.x) / 2f
                curvePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }

            fillPath.addPath(curvePath)
            fillPath.lineTo(w, h)
            fillPath.lineTo(0f, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillTopColor, fillBottomColor))
            )
            drawPath(
                path = curvePath,
                color = lineColor,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Subtle anchor nodes along Morning / Afternoon / Evening
            listOf(2, 4, 6).forEach { idx ->
                coords.getOrNull(idx)?.let { c ->
                    drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = c)
                }
            }

            // Current time marker on Today
            val curNorm = horizon.currentMinuteNormalized
            val curEnergy = horizon.currentEnergyNormalized
            if (curNorm != null && curEnergy != null) {
                val cx = curNorm * w
                val cy = topPad + (1f - curEnergy) * usableH
                drawLine(
                    color = emberColor.copy(alpha = 0.45f),
                    start = Offset(cx, cy),
                    end = Offset(cx, h),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
                drawCircle(color = emberColor, radius = 4.8.dp.toPx(), center = Offset(cx, cy))
            }

            drawLine(
                color = dividerColor,
                start = Offset(0f, h - 1f),
                end = Offset(w, h - 1f),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

@Composable
private fun HorizonTimelineSpineRow(
    row: HorizonTimelineRow,
    isFirst: Boolean,
    isLast: Boolean,
    onTapBlock: (TimeBlockTask) -> Unit,
    onTapOpenSlot: (String) -> Unit,
    onTapNowAction: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val rowBg = if (row.isNow) style.emberSoft.copy(alpha = 0.55f) else style.bg
    val spineLineColor = if (row.isNow) style.ember.copy(alpha = 0.55f) else style.lineStrong
    val dotColor = when {
        row.isNow -> style.ember
        row.kind == HorizonRowKind.OPEN_TIME -> style.text2
        else -> style.text3
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg, RoundedCornerShape(if (row.isNow) style.controlCorner else 0.dp))
            .clickable {
                when {
                    row.block != null -> onTapBlock(row.block)
                    row.openStartTime24h != null -> onTapOpenSlot(row.openStartTime24h)
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left time column
            Text(
                text = row.startLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CairnMonoFamily),
                color = if (row.isNow) style.emberText else style.text2,
                fontWeight = if (row.isNow) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.width(50.dp)
            )

            // Vertical timeline spine + dot/hollow circle
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                    if (!isFirst) {
                        drawLine(
                            color = spineLineColor,
                            start = Offset(cx, 0f),
                            end = Offset(cx, cy - 6.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )
                    }
                    if (!isLast) {
                        drawLine(
                            color = spineLineColor,
                            start = Offset(cx, cy + 6.dp.toPx()),
                            end = Offset(cx, size.height),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )
                    }
                    if (row.kind == HorizonRowKind.OPEN_TIME) {
                        drawCircle(
                            color = dotColor,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = dotColor,
                            radius = if (row.isNow) 5.dp.toPx() else 3.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Primary title & subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (row.kind == HorizonRowKind.OPEN_TIME) FontWeight.Medium else FontWeight.SemiBold,
                    color = if (row.isCompleted) style.text2 else style.text,
                    textDecoration = if (row.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = row.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right column: Until time + optional -> Now pill
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = row.untilLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text3
                )
                if (row.isNow) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = style.ember,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button) { onTapNowAction() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.ArrowRight,
                                contentDescription = null,
                                tint = style.onEmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Now",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.onEmber
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = style.line.copy(alpha = 0.7f))
    }
}

@Composable
private fun MoveBlockRescheduleDialog(
    block: TimeBlockTask,
    dateStr: String,
    todayStr: String,
    nowMinutes: Int,
    startHour: Int,
    endHour: Int,
    onDismiss: () -> Unit,
    onSelectTarget: (RescheduleTarget) -> Unit,
    onOpenFullEdit: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move \"${block.title}\"",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Choose a gentler slot—no penalty or lost history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                val options = listOf(
                    "Next free slot" to RescheduleTarget.NextFree(
                        dateStr = dateStr,
                        nowMinutes = nowMinutes,
                        todayStr = todayStr,
                        startHour = startHour,
                        endHour = endHour
                    ),
                    "Shift +15 min" to RescheduleTarget.OffsetMinutes(15, todayStr),
                    "Shift +30 min" to RescheduleTarget.OffsetMinutes(30, todayStr),
                    "Move to Afternoon (2:00 PM)" to RescheduleTarget.Time(dateStr, "14:00"),
                    "Move to Evening (6:00 PM)" to RescheduleTarget.Time(dateStr, "18:00"),
                    "Move to Tomorrow" to RescheduleTarget.Tomorrow(block.scheduledTime.ifBlank { "09:00" }, dateStr),
                    "Send to Flexible (unscheduled)" to RescheduleTarget.Unscheduled
                )

                options.forEach { (label, target) ->
                    CairnSecondaryButton(
                        onClick = { onSelectTarget(target) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = onOpenFullEdit,
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Edit details", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddAgendaDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onSubmit: (QuickCreateBlockInput) -> Unit,
    onOpenFullForm: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableIntStateOf(25) }
    var placement by rememberSaveable { mutableStateOf("next_free") }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }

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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Quick add block",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("What are you doing?") },
                    isError = titleError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }

                Text("Duration", style = MaterialTheme.typography.labelMedium, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 25, 45, 60, 90).forEach { mins ->
                        CairnSelectChip(
                            label = "${mins}m",
                            selected = duration == mins,
                            onClick = { duration = mins },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Placement", style = MaterialTheme.typography.labelMedium, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "next_free" to "Next open slot",
                        "now" to "Start now",
                        "unscheduled" to "Flexible"
                    ).forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = placement == id,
                            onClick = { placement = id },
                            isEmberHighlight = true
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onOpenFullForm,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Full editor", style = MaterialTheme.typography.labelMedium) }
                    CairnPrimaryButton(
                        onClick = {
                            val clean = title.trim()
                            if (clean.isEmpty()) {
                                titleError = "Enter a block title."
                                return@CairnPrimaryButton
                            }
                            val resolvedPlacement = when (placement) {
                                "now" -> QuickPlacement.NOW
                                "unscheduled" -> QuickPlacement.UNSCHEDULED
                                else -> QuickPlacement.NEXT_FREE
                            }
                            onSubmit(
                                QuickCreateBlockInput(
                                    title = clean,
                                    date = defaultDate,
                                    durationMinutes = duration,
                                    placement = resolvedPlacement
                                )
                            )
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Add block", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FindOpenTimeSheetDialog(
    selectedDate: String,
    todayStr: String,
    nowMinutes: Int,
    startHour: Int,
    endHour: Int,
    allTasks: List<TimeBlockTask>,
    onDismiss: () -> Unit,
    onPickSlot: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var neededMins by rememberSaveable { mutableIntStateOf(30) }
    val dayBlocks = remember(allTasks, selectedDate) {
        allTasks.filter {
            it.date == selectedDate && it.inTimeline && it.scheduledTime.isNotBlank() &&
                it.status != "skipped" && it.status != "cancelled" && it.status != "retired"
        }
    }
    val gaps = remember(dayBlocks, startHour, endHour, neededMins) {
        val connectedDayBlocks = dayBlocks.map { blk ->
            val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(blk)
            com.selfcarehero.nativeapp.domain.ConnectedTimeBlock(
                id = blk.id,
                date = blk.date,
                startTime = blk.scheduledTime,
                endTime = blk.plannedEndTime?.takeIf { it.isNotBlank() }
                    ?: DateTimeUtils.calculateEndTime(blk.scheduledTime, dur),
                estimatedDurationMinutes = dur,
                title = blk.title
            )
        }
        TimeBlockingEngine.findTimelineGaps(connectedDayBlocks, startHour, endHour)
            .filter { it.durationMinutes >= neededMins }
    }
    val nextFree = remember(allTasks, selectedDate, neededMins, todayStr, nowMinutes, startHour, endHour) {
        TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = allTasks,
            selectedDate = selectedDate,
            durationMinutes = neededMins,
            todayStr = todayStr,
            nowMinutes = if (selectedDate == todayStr) nowMinutes else startHour * 60,
            startHour = startHour,
            endHour = endHour
        )
    }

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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Find open time",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Pick how much time you need and tap an open window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 45, 60, 90).forEach { mins ->
                        CairnSelectChip(
                            label = "${mins}m",
                            selected = neededMins == mins,
                            onClick = { neededMins = mins },
                            isEmberHighlight = true
                        )
                    }
                }

                if (nextFree != null) {
                    CairnPrimaryButton(
                        onClick = { onPickSlot(nextFree.startTime) },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Use next open slot (${nextFree.startTime}–${nextFree.endTime})", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (gaps.isEmpty()) {
                    Text(
                        text = "No ${neededMins}m open gaps left in your current window. Try a shorter duration or tomorrow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    gaps.take(6).forEach { gap ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onPickSlot(gap.startTime) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${gap.startTime} – ${gap.endTime}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CairnMonoFamily),
                                    color = style.text
                                )
                                Text(
                                    text = "${gap.durationMinutes}m free · Place",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.emberText,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text("Close", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

@Composable
private fun FlexibleTasksSheetDialog(
    flexibleTasks: List<TimeBlockTask>,
    onDismiss: () -> Unit,
    onPlaceTask: (String) -> Unit,
    onEditTask: (TimeBlockTask) -> Unit,
    onAddFlexible: (String, Int) -> Unit,
    crossAppIdeas: List<CrossAppBlockIdea> = emptyList(),
    onScheduleIdea: (CrossAppBlockIdea) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftError by rememberSaveable { mutableStateOf<String?>(null) }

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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Flexible tasks (${flexibleTasks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = {
                            draftTitle = it
                            draftError = null
                        },
                        label = { Text("Add flexible idea") },
                        isError = draftError != null,
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(1f)
                    )
                    CairnPrimaryButton(
                        onClick = {
                            val clean = draftTitle.trim()
                            if (clean.isEmpty()) {
                                draftError = "Enter a task title."
                                return@CairnPrimaryButton
                            }
                            onAddFlexible(clean, 30)
                            draftTitle = ""
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Add", style = MaterialTheme.typography.labelLarge) }
                }
                draftError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }

                if (flexibleTasks.isEmpty()) {
                    Text(
                        text = "No unscheduled flexible tasks right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    flexibleTasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditTask(task) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${task.estimatedDurationMinutes}m · flexible",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text2
                                    )
                                }
                                CairnSecondaryButton(
                                    onClick = { onPlaceTask(task.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Place", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }

                if (crossAppIdeas.isNotEmpty()) {
                    HorizontalDivider(color = style.line)
                    Text(
                        text = "Becoming & Cross-App Ideas (${crossAppIdeas.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    crossAppIdeas.take(6).forEach { idea ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, if (idea.source == "becoming") style.ember.copy(alpha = 0.45f) else style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = idea.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${idea.suggestedMinutes}m · ${idea.subtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CairnPrimaryButton(
                                    onClick = { onScheduleIdea(idea) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Schedule", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text("Done", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}
