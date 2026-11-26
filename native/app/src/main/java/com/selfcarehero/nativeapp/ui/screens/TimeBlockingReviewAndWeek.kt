package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AllocationSegment
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DayTimeSpentOverview
import com.selfcarehero.nativeapp.domain.MissedBlockAction
import com.selfcarehero.nativeapp.domain.TimeBlockAgendaViewModel
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TimeBlockingState
import com.selfcarehero.nativeapp.domain.WeeklyTimeOverview
import com.selfcarehero.nativeapp.ui.theme.CairnEmberLight
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingTodayAgendaSection(
    agenda: TimeBlockAgendaViewModel,
    appState: AppState,
    categoryMap: Map<String, CategoryTag>,
    backlogQuery: String,
    onBacklogQueryChange: (String) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onCheckIn: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onCreateAtSlot: (String) -> Unit,
    onAutoFitBacklog: (TimeBlockTask) -> Unit,
    onMissedDecision: (blockId: String, action: MissedBlockAction) -> Unit
) {
    val systemMap = remember(appState.systems) { appState.systems.orEmpty().associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Focus Now or Up Next
        val spotlight = agenda.focusNow ?: agenda.upNext
        SanctuarySectionCard(title = if (agenda.focusNow != null) "ACTIVE FOCUS NOW" else "NEXT ON DECK") {
            if (spotlight == null) {
                Text(
                    "Nothing active or upcoming for ${DateTimeUtils.getDayLabel(agenda.selectedDate)}. Place a block or pull one from Backlog below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val cat = categoryMap[spotlight.category]
                val linkedSys = spotlight.linkedSystemId?.let { systemMap[it] }
                Text(
                    "${cat?.icon ?: "📌"} ${spotlight.scheduledTime} • ${spotlight.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "${spotlight.estimatedDurationMinutes}m • ${cat?.name ?: spotlight.category}" +
                        if (linkedSys != null) " • System: ${linkedSys.icon} ${linkedSys.name}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onStartFocus(spotlight) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start Focus", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onCheckIn(spotlight) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Check In", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onEditBlock(spotlight) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Block", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Late Blocks Non-Cascading Recovery
        if (agenda.lateBlocks.isNotEmpty()) {
            SanctuarySectionCard(title = "PAST WINDOW · NON-CASCADING RECOVERY (${agenda.lateBlocks.size})") {
                Text(
                    "Missed windows do not push your whole day automatically. Pick what fits best right now:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                agenda.lateBlocks.forEach { block ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${block.scheduledTime} • ${block.title} (${block.estimatedDurationMinutes}m)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onMissedDecision(block.id, MissedBlockAction.RECOVER) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Recover 15m", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onMissedDecision(block.id, MissedBlockAction.LATER) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Later today", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onMissedDecision(block.id, MissedBlockAction.TOMORROW) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Tomorrow", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onMissedDecision(block.id, MissedBlockAction.PAUSE) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Pause", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onMissedDecision(block.id, MissedBlockAction.SKIP) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Skip", fontSize = 11.sp) }
                                Button(
                                    onClick = { onCheckIn(block) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Did It", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }

        // Open Transition Buffers & Remaining Timeline
        SanctuarySectionCard(title = "REMAINING SCHEDULED (${agenda.remainingScheduled.size}) • DONE (${agenda.completedBlocks.size})") {
            if (agenda.remainingScheduled.isEmpty() && agenda.completedBlocks.isEmpty()) {
                Text("No scheduled blocks in this day yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            agenda.remainingScheduled.forEach { bt ->
                val cat = categoryMap[bt.category]
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onCheckIn(bt) }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cat?.icon ?: "📌"} ${bt.scheduledTime} • ${bt.title}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("${bt.estimatedDurationMinutes}m • ${cat?.name ?: bt.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = { onStartFocus(bt) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Focus", fontSize = 11.sp) }
                }
            }
            if (agenda.openTransitionGaps.isNotEmpty()) {
                HorizontalDivider()
                Text("OPEN TRANSITION WINDOWS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                agenda.openTransitionGaps.take(4).forEach { gap ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onCreateAtSlot(gap.startTime) }.padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${gap.startTime}–${gap.endTime} (${gap.durationMinutes}m open)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+ Place Block", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Unscheduled Backlog Quick Pull
        SanctuarySectionCard(title = "BACKLOG POOL (${agenda.backlogBlocks.size})") {
            OutlinedTextField(
                value = backlogQuery,
                onValueChange = onBacklogQueryChange,
                placeholder = { Text("Filter backlog blocks...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val shown = agenda.backlogBlocks.filter {
                backlogQuery.isBlank() || it.title.contains(backlogQuery, ignoreCase = true)
            }
            if (shown.isEmpty()) {
                Text("No unscheduled backlog blocks right now.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                shown.take(6).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${item.estimatedDurationMinutes}m • ${item.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = { onAutoFitBacklog(item) },
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Auto-Fit", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingReviewTabSection(
    selectedDate: String,
    tbState: TimeBlockingState,
    dayOverview: DayTimeSpentOverview,
    allocationSegments: List<AllocationSegment>,
    dayNoteDraft: String,
    onDayNoteDraftChange: (String) -> Unit,
    onSaveDayNote: () -> Unit,
    onOpenShutdown: () -> Unit,
    onUpdateSettings: (TimeBlockingSettings) -> Unit,
    onAddCategory: (name: String, icon: String, hex: String) -> Unit,
    onRenameCategory: (id: String, name: String) -> Unit,
    onArchiveCategory: (id: String, archived: Boolean) -> Unit
) {
    var selectedSegment by remember(selectedDate) { mutableStateOf<AllocationSegment?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("✨") }
    var renamingCatId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Where Your Day Went (24h Allocation Strip)
        SanctuarySectionCard(title = "WHERE YOUR DAY WENT (24H ALLOCATION)") {
            Text(
                "Tap any band to inspect how sleep, scheduled blocks, unplanned logs, and open windows divide the 24h day.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                allocationSegments.forEach { seg ->
                    val segColor = when (seg.kind) {
                        "sleep" -> MaterialTheme.colorScheme.outlineVariant
                        "free" -> MaterialTheme.colorScheme.surfaceVariant
                        else -> parseHexColorOrNull(seg.color) ?: MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .weight(max(1, seg.minutes).toFloat())
                            .height(28.dp)
                            .background(segColor)
                            .clickable { selectedSegment = seg }
                    )
                }
            }
            if (selectedSegment != null) {
                val seg = selectedSegment!!
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(seg.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("${seg.startTime}–${seg.endTime} (${seg.kind})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${seg.minutes}m (${"%.1f".format(seg.percentOfDay)}%)", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 2. Planned vs Actual Time + Overlap-safe Notice
        SanctuarySectionCard(title = "PLANNED VS ACTUAL TIME") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Planned", formatMinsShort(dayOverview.plannedMinutes), Modifier.weight(1f))
                MetricMiniPill("Actual Planned", formatMinsShort(dayOverview.actualPlannedMinutes), Modifier.weight(1f))
                MetricMiniPill("Unplanned (Net)", formatMinsShort(dayOverview.unplannedMinutesDeduplicated), Modifier.weight(1f))
                MetricMiniPill("Total Spent", formatMinsShort(dayOverview.totalMinutesSpent), Modifier.weight(1f))
            }

            val maxScale = max(60, max(dayOverview.plannedMinutes, dayOverview.totalMinutesSpent)).toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ComparisonBarRow("Planned", dayOverview.plannedMinutes, maxScale, MaterialTheme.colorScheme.outlineStrongOrPrimary())
                ComparisonBarRow("Actual Blocks", dayOverview.actualPlannedMinutes, maxScale, MaterialTheme.colorScheme.primary)
                if (dayOverview.unplannedMinutesDeduplicated > 0) {
                    ComparisonBarRow("Unplanned Net", dayOverview.unplannedMinutesDeduplicated, maxScale, CairnEmberLight)
                }
            }

            if (dayOverview.unplannedMinutesRaw > dayOverview.unplannedMinutesDeduplicated) {
                val deducted = dayOverview.unplannedMinutesRaw - dayOverview.unplannedMinutesDeduplicated
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = CairnStatusWarn)
                        Text(
                            "Overlap-safe deduplication removed ${deducted}m of unplanned time that overlapped completed blocks.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // 3. Category Breakdown Donut + Top Categories + Block Variance Log
        SanctuarySectionCard(title = "CATEGORY BREAKDOWN & BLOCK LOG") {
            if (dayOverview.categoryBreakdown.isEmpty()) {
                Text("No scheduled or logged blocks on this day yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val slices = dayOverview.categoryBreakdown.filter { it.totalSpentMinutes > 0 || it.plannedMinutes > 0 }.take(6)
                val totalForDonut = max(1, slices.sumOf { if (it.totalSpentMinutes > 0) it.totalSpentMinutes else it.plannedMinutes })
                val fallbackPrimary = MaterialTheme.colorScheme.primary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        var startDeg = -90f
                        slices.forEach { cat ->
                            val value = (if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes).toFloat()
                            val sweep = (value / totalForDonut.toFloat()) * 360f
                            val col = parseHexColorOrNull(cat.color) ?: fallbackPrimary
                            drawArc(
                                color = col,
                                startAngle = startDeg,
                                sweepAngle = max(2f, sweep - 2f),
                                useCenter = false,
                                style = Stroke(width = 20f, cap = StrokeCap.Butt)
                            )
                            startDeg += sweep
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        slices.forEach { cat ->
                            val mins = if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColorOrNull(cat.color) ?: MaterialTheme.colorScheme.primary)
                                    )
                                    Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${formatMinsShort(mins)} (${cat.sharePercent}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (dayOverview.blockVariances.isNotEmpty()) {
                HorizontalDivider()
                Text("BLOCK-BY-BLOCK VARIANCE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                dayOverview.blockVariances.take(10).forEach { row ->
                    val varLabel = when {
                        !row.isCompleted -> row.outcome
                        row.varianceMinutes > 0 -> "+${row.varianceMinutes}m over"
                        row.varianceMinutes < 0 -> "${row.varianceMinutes}m under"
                        else -> "exact"
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${row.scheduledTime} ${row.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            "${row.actualMinutes}/${row.plannedMinutes}m ($varLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.isCompleted) CairnStatusPass else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. How Completion Tracks Time + Inline Category Manager
        SanctuarySectionCard(
            title = "TRACKING & CATEGORIES",
            actionLabel = if (showCategoryManager) "Hide Categories" else "Manage Categories",
            onAction = { showCategoryManager = !showCategoryManager }
        ) {
            Text("How block completion captures time:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ask_minutes" to "Ask actual minutes",
                    "auto_planned" to "Use planned time",
                    "timer" to "Focus timer tracks"
                ).forEach { (prefId, label) ->
                    FilterChip(
                        selected = tbState.settings.trackingPreference == prefId,
                        onClick = { onUpdateSettings(tbState.settings.copy(trackingPreference = prefId)) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            if (showCategoryManager) {
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newCatIcon,
                        onValueChange = { newCatIcon = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        label = { Text("New category name") },
                        singleLine = true,
                        modifier = Modifier.weight(0.72f)
                    )
                }
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName.trim(), newCatIcon.ifBlank { "✨" }, "#3D7D62")
                            newCatName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Custom Category")
                }

                tbState.categories.forEach { cat ->
                    if (renamingCatId == cat.id) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (renameDraft.isNotBlank()) {
                                    onRenameCategory(cat.id, renameDraft.trim())
                                }
                                renamingCatId = null
                            }) { Text("Save", fontSize = 11.sp) }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${cat.icon} ${cat.name}" + if (cat.isArchived == true) " (archived)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (cat.isCustom == true) {
                                    IconButton(onClick = {
                                        renamingCatId = cat.id
                                        renameDraft = cat.name
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename Category", modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onArchiveCategory(cat.id, cat.isArchived != true) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text(if (cat.isArchived == true) "Restore" else "Archive", fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Day Reflection & Evening Shutdown
        SanctuarySectionCard(
            title = "DAY REFLECTION & EVENING SHUTDOWN",
            actionLabel = "Save Note",
            onAction = onSaveDayNote
        ) {
            OutlinedTextField(
                value = dayNoteDraft,
                onValueChange = onDayNoteDraftChange,
                placeholder = { Text("What worked today? What created friction? Syncs with Reflect journal") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onOpenShutdown,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Run Evening Shutdown & Rollover")
            }
        }
    }
}

@Composable
fun TimeBlockingWeekTabSection(
    selectedDate: String,
    weeklyOverview: WeeklyTimeOverview,
    onJumpToTodayDate: (String) -> Unit
) {
    var inspectedCellDate by remember { mutableStateOf(selectedDate) }
    val inspectedCell = weeklyOverview.heatmapDays.firstOrNull { it.date == inspectedCellDate }
    val maxDayTotal = max(60, weeklyOverview.weekDays.maxOfOrNull { max(it.plannedMinutes, it.totalMinutesSpent) } ?: 60)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SanctuarySectionCard(title = "WEEKLY OVERVIEW (${weeklyOverview.startDate} – ${weeklyOverview.endDate})") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Week Total", formatMinsShort(weeklyOverview.totalMinutesSpent), Modifier.weight(1f))
                MetricMiniPill("Daily Avg", formatMinsShort(weeklyOverview.avgMinutesPerDay), Modifier.weight(1f))
                MetricMiniPill("Peak Day", weeklyOverview.mostFocusedDay?.takeLast(5) ?: "—", Modifier.weight(1f))
            }

            // 7-day bar chart
            Row(
                modifier = Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyOverview.weekDays.forEach { day ->
                    val actualH = (day.actualCompletedMinutes.toFloat() / maxDayTotal.toFloat()).coerceIn(0f, 1f)
                    val unplannedH = (day.unplannedMinutes.toFloat() / maxDayTotal.toFloat()).coerceIn(0f, 1f - actualH)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onJumpToTodayDate(day.date) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(formatMinsShort(day.totalMinutesSpent), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (unplannedH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * unplannedH).dp)
                                            .background(CairnEmberLight)
                                    )
                                }
                                if (actualH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * actualH).dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(day.dayShort, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (weeklyOverview.categoryBreakdown.isNotEmpty()) {
                HorizontalDivider()
                Text("WEEKLY TIME BY CATEGORY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                weeklyOverview.categoryBreakdown.take(6).forEach { cat ->
                    val valMins = if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.bodySmall)
                        Text("${formatMinsShort(valMins)} (${cat.sharePercent}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive 28-Day Heatmap
        SanctuarySectionCard(title = "28-DAY CONSISTENCY HEATMAP") {
            Text(
                "Tap any day to inspect hours and jump straight into that day's agenda.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeklyOverview.heatmapDays.chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowDays.forEach { cell ->
                            val bg = when (cell.level) {
                                4 -> MaterialTheme.colorScheme.primary
                                3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clickable { inspectedCellDate = cell.date },
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = if (cell.date == inspectedCellDate) BorderStroke(1.5.dp, CairnEmberLight) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cell.date.takeLast(2),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cell.level >= 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (inspectedCell != null) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(inspectedCell.date, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Spent ${formatMinsShort(inspectedCell.totalMinutesSpent)} • Planned ${formatMinsShort(inspectedCell.plannedMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onJumpToTodayDate(inspectedCell.date) },
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Open Day in Today", fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingScheduleSettingsDialog(
    settings: TimeBlockingSettings,
    onDismiss: () -> Unit,
    onSave: (TimeBlockingSettings) -> Unit
) {
    var startHour by remember { mutableIntStateOf(settings.startHour) }
    var endHour by remember { mutableIntStateOf(settings.endHour) }
    var slotInterval by remember { mutableIntStateOf(settings.slotInterval) }
    var trackingPref by remember { mutableStateOf(settings.trackingPreference) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Schedule Window & Tracking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)

                Text("Day Start Hour (${startHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 6, 7, 8, 9).forEach { h ->
                        FilterChip(selected = startHour == h, onClick = { startHour = h }, label = { Text("${h}:00", fontSize = 11.sp) })
                    }
                }

                Text("Day End Hour (${endHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 21, 22, 23, 24).forEach { h ->
                        FilterChip(selected = endHour == h, onClick = { endHour = h }, label = { Text("${h}:00", fontSize = 11.sp) })
                    }
                }

                Text("Timeline Slot Interval", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30-min slots", 60 to "60-min slots").forEach { (mins, lbl) ->
                        FilterChip(selected = slotInterval == mins, onClick = { slotInterval = mins }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                Text("Completion Time Tracking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ask_minutes" to "Ask minutes", "auto_planned" to "Use planned", "timer" to "Focus timer").forEach { (k, lbl) ->
                        FilterChip(selected = trackingPref == k, onClick = { trackingPref = k }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                TimeBlockingSettings(
                                    startHour = startHour,
                                    endHour = max(startHour + 2, endHour),
                                    slotInterval = slotInterval,
                                    trackingPreference = trackingPref
                                )
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    minutes: Int,
    maxScale: Float,
    color: Color
) {
    val ratio = (minutes.toFloat() / maxScale).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(color)
            )
        }
        Text(formatMinsShort(minutes), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
    }
}

@Composable
private fun androidx.compose.material3.ColorScheme.outlineStrongOrPrimary(): Color = outlineVariant

private fun formatMinsShort(mins: Int): String {
    if (mins <= 0) return "0m"
    val h = mins / 60
    val m = mins % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
