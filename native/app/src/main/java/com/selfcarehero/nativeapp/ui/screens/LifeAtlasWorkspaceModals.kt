package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.LifeAtlasDueState
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasEntry
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeAtlasItemSnapshot
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifeDirection
import com.selfcarehero.nativeapp.domain.LifePriority
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Option D — Item Workspace dialog for deep inspection, rich logging, sparkline history,
 * and cross-app synergy (Time Blocking, Journal, Skills/Mind Map, Roadmap Goals).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeAtlasWorkspaceDialog(
    snapshot: LifeAtlasItemSnapshot,
    entries: List<LifeAtlasEntry>,
    onDismiss: () -> Unit,
    onLogEntry: (delta: Double?, exactValue: Double?, rating: Int?, note: String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteItem: () -> Unit,
    onScheduleTimeBlock: () -> Unit,
    onWriteJournalNote: () -> Unit,
    onJumpToLinkedSkill: (() -> Unit)? = null,
    onJumpToLinkedGoal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val item = snapshot.item
    val type = snapshot.trackerType
    val calmPass = if (style.isDark) InkEmberDarkOk else CairnStatusPass
    val calmWarn = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn

    var valueInput by rememberSaveable(item.id) {
        mutableStateOf(
            when (type) {
                LifeTrackerType.METRIC -> if (snapshot.totalEntries > 0) LifeAtlasEngine.formatNumber(item.currentValue) else ""
                LifeTrackerType.MASTERY -> item.masteryPercent.toString()
                LifeTrackerType.COUNTER, LifeTrackerType.BUDGET_CAP -> LifeAtlasEngine.formatNumber(item.step)
                else -> ""
            }
        )
    }
    var noteInput by rememberSaveable(item.id) { mutableStateOf("") }
    var ratingSelection by rememberSaveable(item.id) { mutableIntStateOf(0) }
    var confirmDelete by rememberSaveable(item.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${snapshot.realm.label.uppercase()} · ${type.label.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (item.note.isNotBlank()) {
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .background(style.surfaceSunken)
                            .border(1.dp, style.line, RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Close Life Atlas workspace"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                // Primary Telemetry Strip + Optional Sparkline
                CairnSunkenBox(
                    borderColor = if (snapshot.dueState == LifeAtlasDueState.OVERDUE || snapshot.dueState == LifeAtlasDueState.CAP_EXCEEDED) {
                        calmWarn.copy(alpha = 0.55f)
                    } else {
                        style.line
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = snapshot.primaryDisplayValue,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = style.text
                            )
                            val metaParts = buildList {
                                add(snapshot.dueBadgeText)
                                if (snapshot.streakCount > 0) add("${snapshot.streakCount} streak")
                                snapshot.masteryStageLabel?.let { add(it) }
                                snapshot.trendDeltaLabel?.let { add(it) }
                            }
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = when (snapshot.dueState) {
                                    LifeAtlasDueState.OVERDUE, LifeAtlasDueState.CAP_EXCEEDED -> calmWarn
                                    LifeAtlasDueState.ON_TRACK -> calmPass
                                    else -> style.text2
                                }
                            )
                        }
                        if (snapshot.recentSparkline.size >= 2) {
                            LifeAtlasSparkline(
                                points = snapshot.recentSparkline,
                                strokeColor = style.ember,
                                modifier = Modifier.size(width = 104.dp, height = 38.dp)
                            )
                        }
                    }

                    if (item.tags.isNotEmpty() || snapshot.linkedSummary != null) {
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            snapshot.linkedSummary?.let {
                                CairnTagBadge(text = it, isEmber = true)
                            }
                            item.tags.forEach { tag ->
                                CairnTagBadge(text = "#$tag")
                            }
                        }
                    }
                }

                // Quick-Log Pad
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Log progress",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )

                    if (type == LifeTrackerType.COUNTER || type == LifeTrackerType.BUDGET_CAP || type == LifeTrackerType.MASTERY) {
                        val stepLabel = LifeAtlasEngine.formatNumber(item.step)
                        val unitLabel = if (type == LifeTrackerType.MASTERY) "%" else item.unit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = {
                                    onLogEntry(-item.step, null, ratingSelection.takeIf { it > 0 }, noteInput)
                                    noteInput = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("-$stepLabel $unitLabel".trim(), fontFamily = CairnMonoFamily)
                            }
                            CairnPrimaryButton(
                                onClick = {
                                    onLogEntry(item.step, null, ratingSelection.takeIf { it > 0 }, noteInput)
                                    noteInput = ""
                                },
                                containerColor = style.ember,
                                contentColor = style.onEmber,
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("+$stepLabel $unitLabel".trim(), fontFamily = CairnMonoFamily, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (type == LifeTrackerType.METRIC || type == LifeTrackerType.COUNTER ||
                        type == LifeTrackerType.BUDGET_CAP || type == LifeTrackerType.MASTERY ||
                        type == LifeTrackerType.COLLECTION
                    ) {
                        val numberLabel = when (type) {
                            LifeTrackerType.METRIC -> "Reading${if (item.unit.isNotBlank()) " (${item.unit})" else ""}"
                            LifeTrackerType.MASTERY -> "Set mastery % (0-100)"
                            LifeTrackerType.COUNTER -> "Add amount${if (item.unit.isNotBlank()) " (${item.unit})" else ""}"
                            LifeTrackerType.BUDGET_CAP -> "Log amount${if (item.unit.isNotBlank()) " (${item.unit})" else ""}"
                            else -> "Optional value${if (item.unit.isNotBlank()) " (${item.unit})" else ""}"
                        }
                        OutlinedTextField(
                            value = valueInput,
                            onValueChange = { valueInput = it },
                            label = { Text(numberLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = {
                            Text(
                                if (type == LifeTrackerType.COLLECTION) "Entry details, quote, or takeaway"
                                else "Optional note or context"
                            )
                        },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Optional 1-5 quality/confidence rating
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quality / Rating",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.text2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..5).forEach { score ->
                                val isSelected = ratingSelection == score
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = if (isSelected) style.emberSoft else style.surfaceSunken,
                                    border = BorderStroke(1.dp, if (isSelected) style.ember else style.line),
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.RadioButton) {
                                            ratingSelection = if (isSelected) 0 else score
                                        }
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = isSelected
                                            contentDescription = "Rating $score of 5"
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$score",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) style.emberText else style.text2
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CairnPrimaryButton(
                        onClick = {
                            val parsed = valueInput.trim().toDoubleOrNull()
                            when (type) {
                                LifeTrackerType.COUNTER, LifeTrackerType.BUDGET_CAP ->
                                    onLogEntry(parsed ?: item.step, null, ratingSelection.takeIf { it > 0 }, noteInput)
                                LifeTrackerType.METRIC, LifeTrackerType.MASTERY ->
                                    onLogEntry(null, parsed, ratingSelection.takeIf { it > 0 }, noteInput)
                                else ->
                                    onLogEntry(null, parsed, ratingSelection.takeIf { it > 0 }, noteInput)
                            }
                            noteInput = ""
                            ratingSelection = 0
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (type) {
                                LifeTrackerType.CHECKLIST -> "Mark Done Today"
                                LifeTrackerType.CADENCE_DUE -> "Log Completed & Reset Due Date"
                                LifeTrackerType.COLLECTION -> "Save Vault Entry"
                                else -> "Save Log Entry"
                            }
                        )
                    }
                }

                HorizontalDivider(color = style.line)

                // Whole-App Synergy Actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Connect with Cairn",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(onClick = onScheduleTimeBlock) {
                            Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Schedule Block", style = MaterialTheme.typography.labelMedium)
                        }
                        CairnSecondaryButton(onClick = onWriteJournalNote) {
                            Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Journal Note", style = MaterialTheme.typography.labelMedium)
                        }
                        if (onJumpToLinkedSkill != null) {
                            CairnSecondaryButton(onClick = onJumpToLinkedSkill) {
                                Icon(CairnIcons.Sprout, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Skill", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (onJumpToLinkedGoal != null) {
                            CairnSecondaryButton(onClick = onJumpToLinkedGoal) {
                                Icon(CairnIcons.Compass, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Goal", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // History Ledger
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RECENT HISTORY (${entries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (entries.isEmpty()) {
                        Text(
                            text = "No entries recorded yet. Log your first reading or note above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        entries.take(12).forEach { entry ->
                            CairnSunkenBox(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val head = buildList {
                                            add(entry.dateStr)
                                            entry.value?.let { v ->
                                                val unitStr = if (item.unit.isNotBlank()) " ${item.unit}" else ""
                                                add("${LifeAtlasEngine.formatNumber(v)}$unitStr")
                                            }
                                            entry.rating?.let { add("$it/5") }
                                        }.joinToString(" · ")
                                        Text(
                                            text = head,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                            color = style.text
                                        )
                                        if (entry.note.isNotBlank()) {
                                            Text(
                                                text = entry.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable(role = Role.Button) { onDeleteEntry(entry.id) }
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = "Delete log entry from ${entry.dateStr}"
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            CairnIcons.Trash2,
                                            contentDescription = null,
                                            tint = style.text3,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = style.line)

                // Manage Controls
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(onClick = onTogglePin, isActive = item.pinned) {
                        Text(if (item.pinned) "Pinned" else "Pin", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnSecondaryButton(onClick = onEdit) {
                        Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnSecondaryButton(onClick = onToggleArchive) {
                        Icon(CairnIcons.Archive, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (item.archived) "Restore" else "Archive", style = MaterialTheme.typography.labelMedium)
                    }
                    if (!confirmDelete) {
                        CairnSecondaryButton(onClick = { confirmDelete = true }) {
                            Icon(CairnIcons.Trash2, contentDescription = null, tint = style.danger, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, color = style.danger)
                        }
                    } else {
                        CairnPrimaryButton(
                            onClick = onDeleteItem,
                            containerColor = style.danger,
                            contentColor = style.onPrimary
                        ) {
                            Text("Confirm Delete", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Create / Edit custom Life Atlas tracker supporting all 12 realms, 7 tracker types,
 * 8 cadences, units, step, target, priority, tags, and links to Cairn Skills & Goals.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeAtlasEditorDialog(
    initialItem: LifeAtlasItem?,
    availableSkills: List<NodeItem>,
    availableGoals: List<RoadmapGoal>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        realm: LifeRealm,
        trackerType: LifeTrackerType,
        cadence: LifeCadence,
        cadenceDays: Int,
        unit: String,
        step: Double,
        targetValue: Double?,
        direction: LifeDirection,
        priority: LifePriority,
        tags: List<String>,
        note: String,
        pinned: Boolean,
        linkedNodeId: String?,
        linkedGoalId: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val titleFocus = remember { FocusRequester() }

    var title by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.title.orEmpty()) }
    var realm by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.resolveRealm(initialItem?.realm))
    }
    var trackerType by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.resolveTrackerType(initialItem?.trackerType))
    }
    var cadence by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.resolveCadence(initialItem?.cadence))
    }
    var customDaysText by rememberSaveable(initialItem?.id) {
        mutableStateOf((initialItem?.cadenceDays ?: 30).coerceAtLeast(1).toString())
    }
    var unit by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.unit.orEmpty()) }
    var stepText by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.formatNumber(initialItem?.step ?: 1.0))
    }
    var targetText by rememberSaveable(initialItem?.id) {
        mutableStateOf(initialItem?.targetValue?.let { LifeAtlasEngine.formatNumber(it) }.orEmpty())
    }
    var direction by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.resolveDirection(initialItem?.direction))
    }
    var priority by rememberSaveable(initialItem?.id) {
        mutableStateOf(LifeAtlasEngine.resolvePriority(initialItem?.priority))
    }
    var tagsText by rememberSaveable(initialItem?.id) {
        mutableStateOf(initialItem?.tags.orEmpty().joinToString(", "))
    }
    var note by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.note.orEmpty()) }
    var pinned by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.pinned == true) }
    var linkedNodeId by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.linkedNodeId) }
    var linkedGoalId by rememberSaveable(initialItem?.id) { mutableStateOf(initialItem?.linkedGoalId) }

    LaunchedEffect(Unit) {
        if (initialItem == null) {
            runCatching { titleFocus.requestFocus() }
        }
    }

    val submitSave: () -> Unit = {
        if (title.trim().isNotEmpty()) {
            onSave(
                initialItem?.id,
                title,
                realm,
                trackerType,
                cadence,
                customDaysText.toIntOrNull() ?: cadence.defaultDays,
                unit,
                stepText.toDoubleOrNull() ?: 1.0,
                targetText.trim().toDoubleOrNull(),
                direction,
                priority,
                tagsText.split(","),
                note,
                pinned,
                linkedNodeId,
                linkedGoalId
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialItem == null) "Track Anything New" else "Edit Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Close tracker editor"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What are you tracking?") },
                    placeholder = { Text("e.g., Car Oil Change, Spanish Vocab, Emergency Fund") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                )

                Text("Life realm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifeRealm.entries.forEach { r ->
                        CairnSelectChip(
                            label = r.shortLabel,
                            selected = realm == r,
                            onClick = { realm = r },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Tracking style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifeTrackerType.entries.forEach { t ->
                        CairnSelectChip(
                            label = t.label,
                            selected = trackerType == t,
                            onClick = { trackerType = t }
                        )
                    }
                }
                Text(trackerType.hint, style = MaterialTheme.typography.bodySmall, color = style.text2)

                Text("Cadence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifeCadence.entries.forEach { c ->
                        CairnSelectChip(
                            label = c.label,
                            selected = cadence == c,
                            onClick = { cadence = c }
                        )
                    }
                }

                if (cadence == LifeCadence.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { customDaysText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Repeat every N days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("kg, $, min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("Target / Cap") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { stepText = it },
                        label = { Text("Step") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                if (trackerType == LifeTrackerType.METRIC) {
                    Text("Direction", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LifeDirection.entries.forEach { d ->
                            CairnSelectChip(
                                label = d.label,
                                selected = direction == d,
                                onClick = { direction = d }
                            )
                        }
                    }
                }

                Text("Priority & home visibility", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifePriority.entries.forEach { p ->
                        CairnSelectChip(
                            label = p.label,
                            selected = priority == p,
                            onClick = { priority = p },
                            isEmberHighlight = p == LifePriority.ESSENTIAL
                        )
                    }
                    CairnSelectChip(
                        label = if (pinned) "Pinned" else "Pin to Top",
                        selected = pinned,
                        onClick = { pinned = !pinned },
                        isEmberHighlight = true
                    )
                }

                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Tags (comma separated)") },
                    placeholder = { Text("irl, finance, health, skill") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes / standard / why this matters") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitSave() }),
                    modifier = Modifier.fillMaxWidth()
                )

                if (availableSkills.isNotEmpty()) {
                    Text("Link to skill / node (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CairnSelectChip(
                            label = "None",
                            selected = linkedNodeId == null,
                            onClick = { linkedNodeId = null }
                        )
                        availableSkills.take(12).forEach { node ->
                            CairnSelectChip(
                                label = node.n,
                                selected = linkedNodeId == node.id,
                                onClick = { linkedNodeId = node.id }
                            )
                        }
                    }
                }

                if (availableGoals.isNotEmpty()) {
                    Text("Link to roadmap goal (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CairnSelectChip(
                            label = "None",
                            selected = linkedGoalId == null,
                            onClick = { linkedGoalId = null }
                        )
                        availableGoals.take(10).forEach { goal ->
                            CairnSelectChip(
                                label = goal.title,
                                selected = linkedGoalId == goal.id,
                                onClick = { linkedGoalId = goal.id }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    CairnPrimaryButton(
                        onClick = submitSave,
                        enabled = title.trim().isNotEmpty(),
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text(if (initialItem == null) "Create Tracker" else "Save Changes")
                    }
                }
            }
        }
    }
}

/**
 * Crisp minimal Ink & Ember sparkline Canvas for numeric trends.
 */
@Composable
fun LifeAtlasSparkline(
    points: List<Double>,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
        val pad = 4.dp.toPx()
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val usableH = (size.height - pad * 2f).coerceAtLeast(1f)

        path.reset()
        points.forEachIndexed { idx, v ->
            val x = pad + (idx.toFloat() / (points.size - 1).toFloat()) * usableW
            val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
            val y = pad + (1f - norm) * usableH
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastX = pad + usableW
        val lastNorm = ((points.last() - minVal) / span).toFloat().coerceIn(0f, 1f)
        val lastY = pad + (1f - lastNorm) * usableH
        drawCircle(color = strokeColor, radius = 3.dp.toPx(), center = Offset(lastX, lastY))
    }
}
